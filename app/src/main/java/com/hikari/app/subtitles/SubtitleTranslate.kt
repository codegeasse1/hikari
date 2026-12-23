package com.hikari.app.subtitles

import com.hikari.app.net.Http
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import org.json.JSONArray
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger

/** A language the subtitle can be translated into. [code] is what Google wants. */
class TrLang(val code: String, val name: String)

/** What came out of one translation run. [srt] is null when it failed; [reason] says why. */
class TrOutcome(
    val srt: String?,
    val reason: String = "",
    val cues: Int = 0,
    val untranslated: Int = 0,
)

/**
 * Turns a subtitle file in any language into an SRT in another language.
 *
 * The file (SRT, WebVTT or ASS/SSA) is read into timed lines, the spoken text
 * of every line goes to Google Translate in big batches that run side by side
 * (so a whole film takes seconds, not minutes), and the answers are written
 * back into an SRT with the SAME timings. Lines Google could not translate keep
 * their original text, so a hiccup never leaves a hole in the subtitle.
 */
object SubtitleTranslate {

    val LANGUAGES: List<TrLang> = listOf(
        TrLang("bn", "Bengali"),
        TrLang("hi", "Hindi"),
        TrLang("en", "English"),
        TrLang("ur", "Urdu"),
        TrLang("ar", "Arabic"),
        TrLang("ta", "Tamil"),
        TrLang("te", "Telugu"),
        TrLang("ml", "Malayalam"),
        TrLang("kn", "Kannada"),
        TrLang("mr", "Marathi"),
        TrLang("gu", "Gujarati"),
        TrLang("pa", "Punjabi"),
        TrLang("ne", "Nepali"),
        TrLang("si", "Sinhala"),
        TrLang("fa", "Persian"),
        TrLang("id", "Indonesian"),
        TrLang("ms", "Malay"),
        TrLang("tl", "Filipino"),
        TrLang("th", "Thai"),
        TrLang("vi", "Vietnamese"),
        TrLang("zh-CN", "Chinese (Simplified)"),
        TrLang("zh-TW", "Chinese (Traditional)"),
        TrLang("ja", "Japanese"),
        TrLang("ko", "Korean"),
        TrLang("es", "Spanish"),
        TrLang("fr", "French"),
        TrLang("de", "German"),
        TrLang("it", "Italian"),
        TrLang("pt", "Portuguese"),
        TrLang("ru", "Russian"),
        TrLang("tr", "Turkish"),
        TrLang("pl", "Polish"),
        TrLang("nl", "Dutch"),
        TrLang("uk", "Ukrainian"),
        TrLang("iw", "Hebrew"),
        TrLang("el", "Greek"),
        TrLang("sv", "Swedish"),
        TrLang("da", "Danish"),
        TrLang("fi", "Finnish"),
        TrLang("cs", "Czech"),
        TrLang("ro", "Romanian"),
        TrLang("hu", "Hungarian"),
        TrLang("bg", "Bulgarian"),
        TrLang("sr", "Serbian"),
        TrLang("hr", "Croatian"),
        TrLang("sk", "Slovak"),
        TrLang("sw", "Swahili"),
        TrLang("my", "Burmese"),
        TrLang("km", "Khmer"),
        TrLang("ps", "Pashto"),
        TrLang("ku", "Kurdish"),
    )

    /** The name shown for [code] (falls back to the code itself). */
    fun nameOf(code: String): String =
        LANGUAGES.firstOrNull { it.code.equals(code, ignoreCase = true) }?.name ?: code

    /** The short tag put on the finished track: "zh-CN" becomes "zh", "iw" becomes "he". */
    fun trackLang(code: String): String {
        val base = code.substringBefore('-').lowercase(Locale.ROOT)
        return if (base == "iw") "he" else base
    }

    /** True when [a] and [b] name the same language ("en" / "eng" / "en-US" all match). */
    fun sameLanguage(a: String, b: String): Boolean {
        val x = a.trim().lowercase(Locale.ROOT)
        val y = b.trim().lowercase(Locale.ROOT)
        if (x.isEmpty() || y.isEmpty()) return false
        if (x == y) return true
        val bx = normalize(x)
        val by = normalize(y)
        return bx.isNotEmpty() && bx == by
    }

    private fun normalize(code: String): String {
        val base = code.substringBefore('-').substringBefore('_')
        return when (base) {
            "eng" -> "en"
            "ben" -> "bn"
            "hin" -> "hi"
            "ara" -> "ar"
            "urd" -> "ur"
            "spa" -> "es"
            "fre", "fra" -> "fr"
            "ger", "deu" -> "de"
            "por" -> "pt"
            "rus" -> "ru"
            "jpn" -> "ja"
            "kor" -> "ko"
            "chi", "zho" -> "zh"
            "ita" -> "it"
            "tur" -> "tr"
            "ind" -> "id"
            "iw" -> "he"
            else -> if (base.length > 2) "" else base
        }
    }

    // ───────────────────────── settings of the run ─────────────────────────

    private const val ENDPOINT = "https://translate.googleapis.com/translate_a/single?client=gtx&sl=auto&dt=t"
    private const val FORM = "application/x-www-form-urlencoded; charset=UTF-8"

    /** Lines / characters per request. Big enough to be quick, small enough for Google. */
    private const val BATCH_LINES = 60
    private const val BATCH_CHARS = 2800

    /** Requests that run at the same time. */
    private const val PARALLEL = 8

    /** Share of the lines Google must have answered for the run to count as a success. */
    private const val MIN_SUCCESS_PERCENT = 40

    /** No run goes on for longer than this, whatever the network does. */
    internal const val RUN_LIMIT_MS = 120_000L

    /** Longest encoded text sent in a GET address. */
    private const val GET_LIMIT = 5000

    // ───────────────────────── reading the file ─────────────────────────

    private class Cue(val startMs: Long, val endMs: Long, val parts: List<String>)

    private val TIME = Regex(
        """(?:(\d{1,3}):)?(\d{1,2}):(\d{2})[.,](\d{1,3})\s*-->\s*(?:(\d{1,3}):)?(\d{1,2}):(\d{2})[.,](\d{1,3})"""
    )
    private val ASS_TIME = Regex("""(\d+):(\d{2}):(\d{2})[.:](\d{1,3})""")
    private val BLOCK_SPLIT = Regex("""\n\s*\n""")
    private val ASS_BLOCK = Regex("""\{[^}]*\}""")
    private val ASS_DRAWING = Regex("""\{[^}]*\\p[1-9][^}]*\}""")
    private val TAGS = Regex("""<[^>]*>""")
    private val SPACES = Regex("""[ \t\u00A0]+""")
    private val DASH_LINE = Regex("""^\s*[-–—‐]\s*\S""")

    /** SRT / WebVTT / ASS text into timed lines, or an empty list when it is none of them. */
    private fun parse(raw: String): List<Cue> {
        val text = raw.removePrefix("\uFEFF").replace("\r\n", "\n").replace('\r', '\n')
        val isAss = text.contains("Dialogue:", ignoreCase = true) && !TIME.containsMatchIn(text)
        val cues = if (isAss) parseAss(text) else parseTimed(text)
        return cues.sortedBy { it.startMs }
    }

    private fun parseTimed(text: String): List<Cue> {
        val out = ArrayList<Cue>()
        for (block in text.split(BLOCK_SPLIT)) {
            val lines = block.split('\n')
            val timeIdx = lines.indexOfFirst { it.contains("-->") }
            if (timeIdx < 0) continue
            val m = TIME.find(lines[timeIdx]) ?: continue
            val start = clock(m.groupValues[1], m.groupValues[2], m.groupValues[3], m.groupValues[4])
            val end = clock(m.groupValues[5], m.groupValues[6], m.groupValues[7], m.groupValues[8])
            if (end <= start) continue
            val body = ArrayList<String>()
            for (i in (timeIdx + 1) until lines.size) {
                val line = cleanLine(lines[i])
                if (line.isNotEmpty()) body.add(line)
            }
            if (body.isEmpty()) continue
            out.add(Cue(start, end, partsOf(body)))
        }
        return out
    }

    private fun parseAss(text: String): List<Cue> {
        var startIdx = 1
        var endIdx = 2
        var textIdx = 9
        var cols = 10
        val out = ArrayList<Cue>()
        for (rawLine in text.split('\n')) {
            val line = rawLine.trim()
            if (line.startsWith("Format:", ignoreCase = true)) {
                val names = line.substringAfter(':').split(',').map { it.trim().lowercase(Locale.ROOT) }
                val s = names.indexOf("start")
                val e = names.indexOf("end")
                val x = names.indexOf("text")
                if (s >= 0 && e >= 0 && x >= 0) {
                    startIdx = s
                    endIdx = e
                    textIdx = x
                    cols = names.size
                }
                continue
            }
            if (!line.startsWith("Dialogue:", ignoreCase = true)) continue
            val fields = line.substringAfter(':').trimStart().split(',', limit = cols)
            if (fields.size <= textIdx || fields.size <= startIdx || fields.size <= endIdx) continue
            val a = ASS_TIME.find(fields[startIdx].trim()) ?: continue
            val b = ASS_TIME.find(fields[endIdx].trim()) ?: continue
            val start = clock(a.groupValues[1], a.groupValues[2], a.groupValues[3], a.groupValues[4])
            val end = clock(b.groupValues[1], b.groupValues[2], b.groupValues[3], b.groupValues[4])
            if (end <= start) continue
            val body = fields[textIdx]
            // Vector drawings (signs, karaoke shapes) are not speech.
            if (ASS_DRAWING.containsMatchIn(body)) continue
            val flat = body.replace("\\N", " ").replace("\\n", " ").replace("\\h", " ")
            val cleaned = cleanLine(flat)
            if (cleaned.isEmpty()) continue
            out.add(Cue(start, end, listOf(cleaned)))
        }
        return out
    }

    /** One line of subtitle text without styling marks, ASS blocks or HTML entities. */
    private fun cleanLine(line: String): String {
        var t = ASS_BLOCK.replace(line, " ")
        t = TAGS.replace(t, "")
        t = t.replace("&nbsp;", " ")
        t = decodeEntities(t)
        t = SPACES.replace(t, " ")
        return t.trim()
    }

    private fun decodeEntities(s: String): String {
        if (s.indexOf('&') < 0) return s
        return s.replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
    }

    /**
     * A cue of "- Hi / - Hello" keeps its lines apart (two speakers); any other
     * cue is read as ONE sentence that the subtitle only broke across lines.
     */
    private fun partsOf(body: List<String>): List<String> {
        if (body.size > 1 && body.all { DASH_LINE.containsMatchIn(it) }) return body
        return listOf(body.joinToString(" "))
    }

    private fun clock(h: String, m: String, s: String, frac: String): Long {
        val hours = h.toLongOrNull() ?: 0L
        val millis = frac.padEnd(3, '0').take(3).toLong()
        return ((hours * 60L + m.toLong()) * 60L + s.toLong()) * 1000L + millis
    }

    /** Only lines that contain something to read are sent to Google. */
    private fun worthTranslating(part: String): Boolean {
        if (part.length < 2) return false
        return part.any { it.isLetter() }
    }

    // ───────────────────────── the translation ─────────────────────────

    private class Stats {
        val ioErrors = AtomicInteger(0)
        val okBatches = AtomicInteger(0)
        private val deadline = System.currentTimeMillis() + SubtitleTranslate.RUN_LIMIT_MS

        /** Stop asking: the network is clearly down (many failures, not one answer) or time ran out. */
        fun dead(): Boolean =
            (okBatches.get() == 0 && ioErrors.get() >= 6) || System.currentTimeMillis() > deadline
    }

    private class Reply(val lines: List<String>?, val ioFailed: Boolean)

    /**
     * Translates [raw] (a subtitle in any language) into [target].
     * [onProgress] is called from background threads with (lines done, lines total).
     */
    suspend fun translate(
        raw: String,
        target: String,
        onPartial: ((String) -> Unit)? = null,
        onProgress: (Int, Int) -> Unit,
    ): TrOutcome {
        val cues = parse(raw)
        if (cues.isEmpty()) return TrOutcome(null, "format")

        // Every different line once: films repeat "Yeah." and "What?" hundreds of times.
        val unique = LinkedHashSet<String>()
        for (c in cues) for (p in c.parts) if (worthTranslating(p)) unique.add(p)
        val units = unique.toList()
        val total = units.size
        if (total == 0) return TrOutcome(null, "format")

        val batches = pack(units)
        val stats = Stats()
        val done = AtomicInteger(0)
        val partialMap = java.util.concurrent.ConcurrentHashMap<String, String>()
        val lastPartialAt = java.util.concurrent.atomic.AtomicLong(0L)

        val results = coroutineScope {
            val gate = Semaphore(PARALLEL)
            batches.map { batch ->
                async(Dispatchers.IO) {
                    gate.withPermit {
                        ensureActive()
                        val answer = solve(batch, target, stats)
                        onProgress(done.addAndGet(batch.size).coerceAtMost(total), total)
                        if (onPartial != null) {
                            for (j in batch.indices) {
                                val t = answer.getOrNull(j)
                                if (!t.isNullOrBlank()) partialMap[batch[j]] = tidy(t)
                            }
                            val now = System.currentTimeMillis()
                            val last = lastPartialAt.get()
                            if (now - last >= 250L || done.get() >= total) {
                                if (lastPartialAt.compareAndSet(last, now)) {
                                    runCatching { onPartial(buildSrt(cues, partialMap)) }
                                }
                            }
                        }
                        answer
                    }
                }
            }.awaitAll()
        }

        val map = HashMap<String, String>(total * 2)
        var failed = 0
        for (i in batches.indices) {
            val batch = batches[i]
            val answer = results[i]
            for (j in batch.indices) {
                val t = answer.getOrNull(j)
                if (t.isNullOrBlank()) {
                    failed++
                } else {
                    // A line given back unchanged (a name, a number, text already in the
                    // target language) is an answer too, not a failure.
                    map[batch[j]] = tidy(t)
                }
            }
        }
        val okPercent = (total - failed) * 100 / total
        if (okPercent < MIN_SUCCESS_PERCENT) {
            return TrOutcome(null, "network", cues.size, failed)
        }

        return TrOutcome(buildSrt(cues, map), "", cues.size, failed)
    }

    /** Rebuilds an SRT from the cues, falling back to the original text for
     *  lines that have not arrived yet — this is the live preview subtitle. */
    private fun buildSrt(cues: List<Cue>, map: Map<String, String>): String {
        val sb = StringBuilder(cues.size * 64)
        var n = 1
        for (c in cues) {
            val text = c.parts.joinToString("\n") { map[it] ?: it }
            sb.append(n).append('\n')
                .append(srtClock(c.startMs)).append(" --> ").append(srtClock(c.endMs)).append('\n')
                .append(text).append("\n\n")
            n++
        }
        return sb.toString()
    }

    /** Groups the lines into requests that stay under the line and character limits. */
    private fun pack(units: List<String>): List<List<String>> {
        val batches = ArrayList<List<String>>()
        var cur = ArrayList<String>()
        var chars = 0
        for (u in units) {
            if (cur.isNotEmpty() && (cur.size >= BATCH_LINES || chars + u.length > BATCH_CHARS)) {
                batches.add(cur)
                cur = ArrayList()
                chars = 0
            }
            cur.add(u)
            chars += u.length + 1
        }
        if (cur.isNotEmpty()) batches.add(cur)
        return batches
    }

    /**
     * One batch. When Google's answer does not line up with what was sent (it
     * merged two lines, say) the batch is cut in half and each half is asked
     * again, down to single lines, so every line still gets its own answer.
     */
    private suspend fun solve(lines: List<String>, target: String, stats: Stats): List<String?> {
        if (lines.isEmpty()) return emptyList()
        if (stats.dead()) return lines.map { null }
        val viaPost = ask(lines, target, stats, post = true)
        val a = viaPost.lines
        if (a != null) return a
        if (viaPost.ioFailed && fitsInUrl(lines, target)) {
            // The form POST did not get through: the plain GET form of the same service.
            val viaGet = ask(lines, target, stats, post = false)
            val b = viaGet.lines
            if (b != null) return b
        }
        if (lines.size == 1) return listOf(null)
        val mid = lines.size / 2
        val left = solve(lines.subList(0, mid), target, stats)
        val right = solve(lines.subList(mid, lines.size), target, stats)
        return left + right
    }

    private fun fitsInUrl(lines: List<String>, target: String): Boolean {
        val q = URLEncoder.encode(lines.joinToString("\n"), "UTF-8")
        return q.length + target.length <= GET_LIMIT
    }

    private suspend fun ask(lines: List<String>, target: String, stats: Stats, post: Boolean): Reply {
        for (attempt in 0 until 3) {
            val body = request(lines, target, post)
            if (body != null) {
                val parsed = parseAnswer(body, lines.size)
                if (parsed != null) {
                    stats.okBatches.incrementAndGet()
                    return Reply(parsed, false)
                }
                // A real answer that does not line up: asking again gives the same one.
                return Reply(null, false)
            }
            if (attempt == 0) delay(400)
            if (attempt == 1) delay(1000)
        }
        stats.ioErrors.incrementAndGet()
        return Reply(null, true)
    }

    private fun request(lines: List<String>, target: String, post: Boolean): String? {
        val joined = lines.joinToString("\n")
        val tl = URLEncoder.encode(target, "UTF-8")
        val q = URLEncoder.encode(joined, "UTF-8")
        return if (post) {
            Http.postStringQuiet("$ENDPOINT&tl=$tl", "q=$q", emptyMap(), FORM)
        } else {
            Http.getStringQuiet("$ENDPOINT&tl=$tl&q=$q")
        }
    }

    /**
     * Google answers a newline-separated text as pieces; glued together and cut
     * at the newlines they give back one translation per line sent. Anything
     * else (a count that does not match) is treated as "not usable".
     */
    private fun parseAnswer(body: String, expected: Int): List<String>? {
        val root = try {
            JSONArray(body)
        } catch (e: Exception) {
            return null
        }
        val segments = root.optJSONArray(0) ?: return null
        val sb = StringBuilder()
        for (i in 0 until segments.length()) {
            val seg = segments.optJSONArray(i) ?: continue
            if (seg.isNull(0)) continue
            sb.append(seg.optString(0))
        }
        val whole = sb.toString()
        if (whole.isBlank()) return null
        if (expected == 1) return listOf(whole.replace('\n', ' ').trim())
        val pieces = whole.split('\n').map { it.trim() }
        val fixed = if (pieces.size == expected + 1 && pieces.last().isEmpty()) pieces.dropLast(1) else pieces
        return if (fixed.size == expected) fixed else null
    }

    private fun tidy(s: String): String {
        var t = decodeEntities(s.replace('\r', ' ').replace('\n', ' '))
        t = SPACES.replace(t, " ")
        return t.trim()
    }

    private fun srtClock(ms: Long): String {
        val v = if (ms < 0L) 0L else ms
        return String.format(
            Locale.US, "%02d:%02d:%02d,%03d",
            v / 3_600_000L, (v % 3_600_000L) / 60_000L, (v % 60_000L) / 1000L, v % 1000L,
        )
    }
}
