package com.hikari.app.subtitles

import com.hikari.app.data.MediaItem
import com.hikari.app.data.SubtitleSource
import com.hikari.app.net.Http
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject


/** A language, as a site printed it. */
data class SubLang(val code: String, val label: String)

object SubtitleLang {

    private val ROWS: List<Triple<String, List<String>, String>> = listOf(
        Triple("en", listOf("eng"), "English"),
        Triple("ar", listOf("ara"), "Arabic"),
        Triple("zh", listOf("chi", "zho"), "Chinese (Simplified)"),
        Triple("fa", listOf("per", "fas"), "Persian"),
        Triple("fr", listOf("fre", "fra"), "French"),
        Triple("de", listOf("ger", "deu"), "German"),
        Triple("es", listOf("spa"), "Spanish"),
        Triple("pt", listOf("por"), "Portuguese"),
        Triple("it", listOf("ita"), "Italian"),
        Triple("ru", listOf("rus"), "Russian"),
        Triple("hi", listOf("hin"), "Hindi"),
        Triple("bn", listOf("ben"), "Bengali"),
        Triple("ta", listOf("tam"), "Tamil"),
        Triple("te", listOf("tel"), "Telugu"),
        Triple("ml", listOf("mal"), "Malayalam"),
        Triple("kn", listOf("kan"), "Kannada"),
        Triple("mr", listOf("mar"), "Marathi"),
        Triple("gu", listOf("guj"), "Gujarati"),
        Triple("pa", listOf("pan"), "Punjabi"),
        Triple("ur", listOf("urd"), "Urdu"),
        Triple("ne", listOf("nep"), "Nepali"),
        Triple("si", listOf("sin", "snh"), "Sinhala"),
        Triple("th", listOf("tha"), "Thai"),
        Triple("vi", listOf("vie"), "Vietnamese"),
        Triple("id", listOf("ind"), "Indonesian"),
        Triple("ms", listOf("may", "msa"), "Malay"),
        Triple("tl", listOf("tgl", "fil"), "Filipino"),
        Triple("ja", listOf("jpn"), "Japanese"),
        Triple("ko", listOf("kor"), "Korean"),
        Triple("tr", listOf("tur"), "Turkish"),
        Triple("pl", listOf("pol"), "Polish"),
        Triple("nl", listOf("dut", "nld"), "Dutch"),
        Triple("sv", listOf("swe"), "Swedish"),
        Triple("no", listOf("nor", "nob"), "Norwegian"),
        Triple("da", listOf("dan"), "Danish"),
        Triple("fi", listOf("fin"), "Finnish"),
        Triple("is", listOf("ice", "isl"), "Icelandic"),
        Triple("cs", listOf("cze", "ces"), "Czech"),
        Triple("sk", listOf("slo", "slk"), "Slovak"),
        Triple("hu", listOf("hun"), "Hungarian"),
        Triple("ro", listOf("rum", "ron"), "Romanian"),
        Triple("bg", listOf("bul"), "Bulgarian"),
        Triple("el", listOf("gre", "ell"), "Greek"),
        Triple("he", listOf("heb", "iw"), "Hebrew"),
        Triple("uk", listOf("ukr"), "Ukrainian"),
        Triple("sr", listOf("srp"), "Serbian"),
        Triple("hr", listOf("hrv"), "Croatian"),
        Triple("sl", listOf("slv"), "Slovenian"),
        Triple("bs", listOf("bos"), "Bosnian"),
        Triple("mk", listOf("mac", "mkd"), "Macedonian"),
        Triple("sq", listOf("alb", "sqi"), "Albanian"),
        Triple("hy", listOf("arm", "hye"), "Armenian"),
        Triple("ka", listOf("geo", "kat"), "Georgian"),
        Triple("az", listOf("aze"), "Azerbaijani"),
        Triple("kk", listOf("kaz"), "Kazakh"),
        Triple("uz", listOf("uzb"), "Uzbek"),
        Triple("sw", listOf("swa"), "Swahili"),
        Triple("af", listOf("afr"), "Afrikaans"),
        Triple("am", listOf("amh"), "Amharic"),
        Triple("et", listOf("est"), "Estonian"),
        Triple("lv", listOf("lav"), "Latvian"),
        Triple("lt", listOf("lit"), "Lithuanian"),
        Triple("ca", listOf("cat"), "Catalan"),
        Triple("gl", listOf("glg"), "Galician"),
        Triple("eu", listOf("baq", "eus"), "Basque"),
        Triple("cy", listOf("wel", "cym"), "Welsh"),
        Triple("ga", listOf("gle"), "Irish"),
        Triple("mt", listOf("mlt"), "Maltese"),
        Triple("my", listOf("mya", "bur"), "Burmese"),
        Triple("km", listOf("khm"), "Khmer"),
        Triple("lo", listOf("lao"), "Lao"),
        Triple("mn", listOf("mon"), "Mongolian"),
        Triple("ps", listOf("pus"), "Pashto"),
        Triple("ku", listOf("kur"), "Kurdish"),
        Triple("be", listOf("bel"), "Belarusian"),
        Triple("so", listOf("som"), "Somali"),
        Triple("zu", listOf("zul"), "Zulu"),
        Triple("ha", listOf("hau"), "Hausa"),
        Triple("yo", listOf("yor"), "Yoruba"),
        Triple("ig", listOf("ibo"), "Igbo"),
        Triple("ti", listOf("tir"), "Tigrinya"),
        Triple("eo", listOf("epo"), "Esperanto"),
    )

    private val byCode = HashMap<String, SubLang>()
    private val byName = HashMap<String, SubLang>()

    /** Spellings that mean a language the table already carries under another
     *  name — what the odd site actually prints. */
    private val ALIASES: Map<String, String> = mapOf(
        "big5 code" to "zh",
        "big5code" to "zh",
        "chinese traditional" to "zh",
        "traditional chinese" to "zh",
        "cantonese" to "zh",
        "mandarin" to "zh",
        "farsi" to "fa",
        "brazilian portuguese" to "pt",
        "portuguese brazil" to "pt",
        "castilian" to "es",
        "latin american spanish" to "es",
        "flemish" to "nl",
        "valencian" to "ca",
        "serbo croatian" to "sr",
        "sorani" to "ku",
        "kurdish sorani" to "ku",
        "pushto" to "ps",
        "tagalog" to "tl",
        "hindi english" to "hi",
        "arabic english" to "ar",
        "chinese bilingual" to "zh",
    )

    init {
        for ((code, threes, label) in ROWS) {
            val lang = SubLang(code, label)
            byCode[code] = lang
            for (three in threes) byCode[three] = lang
            byName[label.lowercase()] = lang
            byName[label.lowercase().replace(Regex("[^a-z0-9]+"), " ").trim()] = lang
        }
        // A few spellings the table's own label does not produce.
        byName["chinese"] = byCode["zh"]!!
        byName["persian farsi"] = byCode["fa"]!!
        byName["portuguese brazilian"] = SubLang("pt", "Portuguese (BR)")
        byName["brazilian portuguese"] = SubLang("pt", "Portuguese (BR)")
        byName["norwegian bokmal"] = byCode["no"]!!
    }

    /** The language [raw] names — a code, a three-letter code, an English name,
     *  or a name with a country in it. Never null: an unrecognised value keeps
     *  its own spelling as the label, so a site can invent one without the row
     *  going blank. */
    fun of(raw: String?): SubLang {
        val s = raw?.trim().orEmpty()
        if (s.isBlank()) return SubLang("", "Subtitle")
        val low = s.lowercase()
        byCode[low]?.let { return refine(it, low) }
        val base = low.substringBefore('-').substringBefore('_').substringBefore('/')
            .substringBefore(' ').trim()
        byCode[base]?.let { return refine(it, low) }
        val key = low.replace(Regex("[^a-z0-9]+"), " ").trim()
        ALIASES[key]?.let { code -> byCode[code]?.let { return refine(it, low) } }
        byName[key]?.let { return it }
        // Last resort: the site's own spelling, tidied into something printable.
        val label = s.replace('-', ' ').replace('_', ' ')
            .split(' ').filter { it.isNotBlank() }
            .joinToString(" ") { w -> w.replaceFirstChar { it.uppercase() } }
        return SubLang(if (base.length in 2..3) base else "", label)
    }

    /** Country variants the table collapses: `pt-BR` and `zh-TW` are worth
     *  telling apart, `en-US` is not. */
    private fun refine(base: SubLang, low: String): SubLang = when {
        base.code == "pt" && ("br" in low.split('-', '_', ' ') || low.contains("brazil")) ->
            SubLang("pt", "Portuguese (BR)")
        base.code == "zh" && (low.contains("tw") || low.contains("hk") ||
            low.contains("hant") || low.contains("traditional") || low.contains("big")) ->
            SubLang("zh", "Chinese (Traditional)")
        base.code == "es" && (low.contains("419") || low.contains("lat")) ->
            SubLang("es", "Spanish (Latin)")
        else -> base
    }

    fun rank(lang: String, wanted: String): Int {
        val c = lang.lowercase()
        return when {
            c.isBlank() -> 3
            wanted.isNotBlank() && c == wanted -> 0
            wanted.isNotBlank() && c.startsWith(wanted) -> 1
            wanted.isNotBlank() && wanted.startsWith(c) -> 1
            c == "en" -> 2
            else -> 4
        }
    }
}

/** What a subtitle search knows about the title being watched. */
data class SubtitleQuery(
    /** The name to search for — the box's own text, so the user can retype it. */
    val title: String,
    val year: Int? = null,
    /** `tt…` — resolved by the caller ([SubtitleIds]) so every site that wants
     *  one can use it; blank when the title could not be placed. */
    val imdbId: String = "",
    val isSeries: Boolean = false,
    val season: Int = 0,
    val episode: Int = 0,
    /** The app's own language ("ar"): used to order the results. */
    val locale: String = "",
)

data class SiteTrack(
    val siteId: String,
    val siteName: String,
    /** ISO-639-1 when the site said one, else blank. */
    val lang: String,
    /** "English" — what the row prints. */
    val langLabel: String,
    /** The release/file name the site printed. */
    val release: String,
    val url: String,
    /** "srt" | "zip" | … — only ever a hint; the downloader sniffs the bytes. */
    val format: String = "",
    val downloads: Int = 0,
    val rating: Double = 0.0,
    val hearingImpaired: Boolean = false,
    val trusted: Boolean = false,
    /** Headers this track's download needs (a hot-link-protected host wants the
     *  page it was listed on as its Referer). Empty for the sites that serve
     *  files to anyone. */
    val headers: Map<String, String> = emptyMap(),
)

/** One site Hikari can search. Implementations are stateless and are all
 *  queried concurrently; a failure is simply an empty list. */
interface SubtitleSite {
    val id: String
    val name: String
    suspend fun search(q: SubtitleQuery): List<SiteTrack>
}

/** The registry the player's dialog and the automatic fetch both work from. */
object SubtitleSites {

    val ALL: List<SubtitleSite> = listOf(
        OpenSubtitlesSite,
        OpenSubtitlesOrgSite,
        SubdlSite,
        SubtitleCatSite,
        SubsceneSite,
    )

    fun byId(id: String): SubtitleSite? = ALL.firstOrNull { it.id == id }

    /** A search result as the player's own subtitle pipeline takes it. */
    fun toSource(track: SiteTrack): SubtitleSource = SubtitleSource(
        // The code when the site named one (the player's list groups by it), the
        // printable name otherwise.
        lang = track.lang.ifBlank { track.langLabel },
        url = track.url,
        name = listOf(track.siteName, track.release)
            .filter { it.isNotBlank() }
            .joinToString(" · ")
            .take(120),
        headers = track.headers,
    )
}

object SubtitleIds {

    suspend fun imdb(item: MediaItem?, title: String, year: Int?, isSeries: Boolean): String =
        withContext(Dispatchers.IO) {
            val kind = if (isSeries) "tv" else "movie"
            val known = item?.id.orEmpty().trim()
            if (known.startsWith("tt")) return@withContext known
            val digits = known.takeWhile { it.isDigit() }
            if (digits.isNotEmpty() && item?.rating != null) {
                runCatching { com.hikari.app.data.TmdbBrowse.imdbId(digits, kind) }
                    .getOrNull()?.takeIf { it.startsWith("tt") }?.let { return@withContext it }
            }
            suggest(title, year, isSeries)
        }

    /** IMDb's suggestion endpoint answers `d:[{ l: title, y: year, q: "feature"|
     *  "TV series", id: "tt…" }]` for a name, with no API key. */
    private suspend fun suggest(title: String, year: Int?, isSeries: Boolean): String {
        val name = title.trim()
        if (name.length < 2) return ""
        val q = H.enc(name.lowercase())
        val body = Http.getStringQuiet(
            "https://v3.sg.media-imdb.com/suggestion/h/$q.json",
            mapOf("Accept" to "application/json"),
        ) ?: return ""
        val arr = runCatching { JSONObject(body).optJSONArray("d") }.getOrNull() ?: return ""
        val wanted = name.lowercase()
        var best = ""
        var bestScore = 0
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val id = o.optString("id").trim()
            if (!id.startsWith("tt")) continue
            val label = o.optString("l").lowercase().trim()
            if (label.isBlank()) continue
            var score = 0
            if (label == wanted) score += 50
            else if (wanted.length >= 5 && (label.startsWith(wanted) || wanted.startsWith(label))) score += 20
            else continue
            if (year != null && o.optString("y") == year.toString()) score += 30
            val isTv = o.optString("q").contains("TV", ignoreCase = true)
            if (isTv == isSeries) score += 5
            if (score > bestScore) {
                bestScore = score
                best = id
            }
        }
        return best
    }
}


/** The little bit of HTML handling every scraper here needs. */
private object H {

    fun strip(s: String): String = s.replace(Regex("<[^>]*>"), " ")

    fun unescape(s: String): String {
        if (s.indexOf('&') < 0) return s
        var t = s
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&#039;", "'")
            .replace("&apos;", "'")
            .replace("&hellip;", "…")
        t = Regex("&#x([0-9a-fA-F]+);").replace(t) { m ->
            runCatching { String(Character.toChars(m.groupValues[1].toInt(16))) }.getOrDefault("")
        }
        t = Regex("&#(\\d+);").replace(t) { m ->
            runCatching { String(Character.toChars(m.groupValues[1].toInt())) }.getOrDefault("")
        }
        return t
    }

    /** Tags, entities and runs of whitespace out — a value fit to print. */
    fun clean(s: String?): String =
        unescape(strip(s.orEmpty())).replace(Regex("\\s+"), " ").trim()

    fun enc(s: String): String =
        runCatching { java.net.URLEncoder.encode(s, "UTF-8") }.getOrDefault(s)

    /** For a URL PATH segment: a space must be `%20`, never `+`. */
    fun encPath(s: String): String = enc(s).replace("+", "%20")

    /** A comparison form of a title: case, punctuation and spacing removed, so
     *  "Moana (2016)" and "moana-2016" are the same thing. */
    fun key(s: String): String =
        s.lowercase().replace(Regex("[^a-z0-9]+"), " ").trim()

    fun fileExt(url: String): String {
        val last = url.substringAfterLast('/').substringBefore('?')
        return last.substringAfterLast('.', "").lowercase().takeIf { it.length in 2..4 } ?: ""
    }
}


/** OpenSubtitles' own catalogue, through the public mirror the Stremio
 *  subtitle addon uses. It answers only for a `tt…` id, and it hands back a
 *  download URL per track — so one request searches and downloads in one go. */
private object OpenSubtitlesSite : SubtitleSite {
    override val id = "opensubtitles"
    override val name = "OpenSubtitles"
    private const val BASE = "https://opensubtitles-v3.strem.io"

    override suspend fun search(q: SubtitleQuery): List<SiteTrack> = withContext(Dispatchers.IO) {
        val imdb = q.imdbId.trim()
        if (!imdb.startsWith("tt")) return@withContext emptyList()
        val seg = if (q.isSeries) "series" else "movie"
        val mediaId = if (q.isSeries && q.season > 0 && q.episode > 0) {
            "$imdb:${q.season}:${q.episode}"
        } else imdb
        val body = Http.getStringQuiet(
            "$BASE/subtitles/$seg/$mediaId.json",
            mapOf("Accept" to "application/json"),
        ) ?: return@withContext emptyList()
        val arr = runCatching { JSONObject(body).optJSONArray("subtitles") }.getOrNull()
            ?: return@withContext emptyList()
        val out = ArrayList<SiteTrack>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val url = o.optString("url").trim()
            if (url.isBlank()) continue
            val lang = SubtitleLang.of(o.optString("lang"))
            val fileName = o.optString("subtitleFileName").trim()
            val release = fileName.ifBlank { o.optString("movieReleaseName").trim() }
            if (q.isSeries && q.episode > 0 && EpisodeMatch.isMismatch(release, q)) continue
            out += SiteTrack(
                siteId = id,
                siteName = name,
                lang = lang.code,
                langLabel = lang.label,
                release = release,
                url = url,
                format = H.fileExt(fileName).ifBlank { "srt" },
                downloads = o.optString("g").toIntOrNull() ?: 0,
                headers = mapOf("Referer" to "$BASE/"),
            )
        }
        out.take(60)
    }
}

/** opensubtitles.org's search API — the one that answers by NAME, and that
 *  reports each track's download count and rating. Its file URLs are served by
 *  the same public mirror, keyed by the file id it returns. */
private object OpenSubtitlesOrgSite : SubtitleSite {
    override val id = "opensubtitles-org"
    override val name = "OpenSubtitles search"
    private const val BASE = "https://rest.opensubtitles.org"
    private const val FILES = "https://subs5.strem.io/en/download/subencoding-stremio-utf8/src-api/file/"

    override suspend fun search(q: SubtitleQuery): List<SiteTrack> = withContext(Dispatchers.IO) {
        val imdb = q.imdbId.trim()
        val criteria = ArrayList<String>(3)
        if (q.isSeries && q.season > 0 && q.episode > 0) {
            criteria += "episode-" + q.episode
            criteria += "season-" + q.season
        }
        if (imdb.startsWith("tt")) {
            criteria += "imdbid-" + imdb.removePrefix("tt")
        } else {
            // No id: fall back to the full-text search by name, which is the
            // half of this site that OpenSubtitles' id endpoint cannot do.
            val name = q.title.trim()
            if (name.length < 2) return@withContext emptyList()
            criteria += "query-" + H.encPath(name)
        }
        val body = Http.getStringQuiet(
            "$BASE/search/" + criteria.joinToString("/"),
            mapOf("Accept" to "application/json"),
        ) ?: return@withContext emptyList()
        val arr = runCatching { JSONArray(body) }.getOrNull() ?: return@withContext emptyList()
        val usedTextSearch = !imdb.startsWith("tt")
        val out = ArrayList<SiteTrack>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            if (o.optString("SubBad") == "1") continue
            val fileId = o.optString("IDSubtitleFile").trim()
            if (fileId.isBlank() || fileId == "0") continue
            val fileName = o.optString("SubFileName").trim()
            val release = fileName.ifBlank { o.optString("MovieReleaseName").trim() }
            val showName = o.optString("MovieName").trim()
            // When falling back to full-text search (no IMDb id), enforce title match
            // so unrelated shows/movies never slip through.
            if (usedTextSearch && !TitleMatch.matches(showName.ifBlank { release }, q.title)) continue
            if (q.isSeries && q.episode > 0) {
                val subSeason = o.optString("SeriesSeason").toIntOrNull() ?: 0
                val subEp = o.optString("SeriesEpisode").toIntOrNull() ?: 0
                if (subEp > 0 && subEp != q.episode) continue
                if (q.season > 0 && subSeason > 0 && subSeason != q.season) continue
                if (subEp <= 0 && EpisodeMatch.isMismatch(release, q)) continue
            }
            val langRaw = o.optString("ISO639").ifBlank { o.optString("SubLanguageID") }
            val lang = SubtitleLang.of(langRaw.ifBlank { o.optString("LanguageName") })
            out += SiteTrack(
                siteId = id,
                siteName = name,
                lang = lang.code,
                langLabel = lang.label.ifBlank { o.optString("LanguageName").trim() },
                release = release,
                url = FILES + fileId,
                format = o.optString("SubFormat").trim().ifBlank { H.fileExt(fileName).ifBlank { "srt" } },
                downloads = o.optString("SubDownloadsCnt").toIntOrNull() ?: 0,
                rating = o.optString("SubRating").toDoubleOrNull() ?: 0.0,
                hearingImpaired = o.optString("SubHearingImpaired") == "1",
                trusted = o.optString("SubFromTrusted") == "1",
                headers = mapOf("Referer" to "https://www.opensubtitles.org/"),
            )
        }
        out.sortedByDescending { it.downloads }.take(60)
    }
}


/** Title matcher shared by text-search subtitle scrapers so unrelated
 *  shows/movies (e.g. "Shaolin Kung Fu Movie ... martial arts master" for
 *  "Martial Master") are never attached. */
private object TitleMatch {
    private val STOP_WORDS = setOf("the", "a", "an", "of", "in", "on", "at", "to", "for", "and", "or")
    private val POSSESSIVE_RX = Regex("""['’]s\b""", RegexOption.IGNORE_CASE)

    private fun normKey(s: String): String =
        H.key(s.replace(POSSESSIVE_RX, "s"))

    private fun significantTokens(norm: String): List<String> =
        norm.split(' ').filter { it.length >= 2 && it !in STOP_WORDS }

    fun matches(candidate: String, wantedTitle: String): Boolean {
        val wantKey = normKey(wantedTitle)
        val candKey = normKey(candidate)
        if (wantKey.length < 2 || candKey.isBlank()) return false
        val wantWords = wantKey.split(' ').filter { it.isNotBlank() }
        val sigWant = significantTokens(wantKey)
        if (sigWant.isEmpty()) {
            return candKey == wantKey || candKey.startsWith("$wantKey ")
        }
        val candWordSet = candKey.split(' ').filter { it.isNotBlank() }.toSet()
        val hits = sigWant.count { it in candWordSet }
        val required = if (sigWant.size <= 3) sigWant.size else ((sigWant.size * 3 + 3) / 4)
        if (hits < required) return false
        // Short titles (<= 2 significant words) must also appear as a contiguous
        // whole-word phrase (using significant words so dropped "The"/"A" still
        // matches) so spammy long titles cannot match scattered words.
        if (wantWords.size <= 2 || sigWant.size <= 2) {
            val phrase = sigWant.joinToString(" ")
            val candSig = significantTokens(candKey).joinToString(" ")
            if (!" $candSig ".contains(" $phrase ")) return false
        }
        return true
    }

    /** Picks the best matching title entry, or null when nothing matches
     *  (never falls back blindly to the first unrelated search hit). */
    fun <T> pickBest(entries: List<T>, wantedTitle: String, nameOf: (T) -> String): T? {
        val want = normKey(wantedTitle)
        return entries.firstOrNull { normKey(nameOf(it).substringBefore('(')) == want }
            ?: entries.firstOrNull {
                val k = normKey(nameOf(it).substringBefore('('))
                k.startsWith("$want ") || k == want
            }
            ?: entries.firstOrNull { matches(nameOf(it), wantedTitle) }
    }
}


/** Episode/season matcher shared by HTML scrapers that search by title only
 *  (SubDL, SubtitleCat, Subscene) so e.g. Episode 08 subs are never attached
 *  to Episode 96 of a series or donghua. */
private object EpisodeMatch {
    private val RX_SXE = Regex(
        """(?<![A-Za-z0-9])S(\d{1,3})[ ._-]?E(\d{1,4})(?:\s*[-–~]\s*E?(\d{1,4}))?(?![0-9])""",
        RegexOption.IGNORE_CASE,
    )
    private val RX_NXN = Regex(
        """(?<![A-Za-z0-9])(\d{1,2})x(\d{1,4})(?:\s*[-–~]\s*(\d{1,4}))?(?![0-9])""",
        RegexOption.IGNORE_CASE,
    )
    private val RX_EP_WORD = Regex(
        """(?<![A-Za-z0-9])(?:episodes?|ep\.?|eps\.?)[ ._-]*(\d{1,4})(?:\s*[-–~]\s*(\d{1,4}))?(?![0-9])""",
        RegexOption.IGNORE_CASE,
    )
    private val RX_E_PREFIX = Regex(
        """(?:^|[\s\[\(\-–_.])(?:E|EP)(\d{1,4})(?:v\d)?(?=[\s\]\)\-–_.]|$)""",
        RegexOption.IGNORE_CASE,
    )
    private val RX_DASH_EP = Regex(
        """[-–]\s*(\d{1,4})(?:v\d)?(?=\s*(?:[\[\(\.\-–_]|sub|eng|1080|720|480|2160|4k|web|bluray|bd|dvd|hevc|x264|x265|aac|flac|srt|ass|$))""",
        RegexOption.IGNORE_CASE,
    )
    private val RX_SEASON_WORD = Regex(
        """(?<![A-Za-z0-9])(?:season[ ._-]*(\d{1,3})|S(\d{1,3})(?![0-9A-Za-z]))""",
        RegexOption.IGNORE_CASE,
    )
    private val RESOLUTIONS = setOf(480, 720, 1080, 1440, 2160, 4320)

    private fun isPlausibleEpisode(n: Int): Boolean = n in 1..2500 && n !in RESOLUTIONS && n !in 1900..2099

    private data class Parsed(
        val explicitSeasons: Set<Int>,
        val episodeRanges: List<Triple<Int?, Int, Int>>, // (seasonOrNull, startEp, endEp)
    )

    private fun parse(rawName: String): Parsed {
        // Normalize underscores/dots inside release tokens while keeping separators readable.
        val name = rawName.replace('_', ' ')
        val seasons = LinkedHashSet<Int>()
        val ranges = ArrayList<Triple<Int?, Int, Int>>()

        RX_SXE.findAll(name).forEach { m ->
            val s = m.groupValues[1].toIntOrNull()
            val e1 = m.groupValues[2].toIntOrNull() ?: return@forEach
            val e2 = m.groupValues[3].toIntOrNull() ?: e1
            if (s != null && s in 0..99) seasons += s
            if (e1 in 0..2500 && e2 >= e1) ranges += Triple(s, e1, e2)
        }
        if (ranges.isEmpty()) {
            RX_NXN.findAll(name).forEach { m ->
                val s = m.groupValues[1].toIntOrNull()
                val e1 = m.groupValues[2].toIntOrNull() ?: return@forEach
                val e2 = m.groupValues[3].toIntOrNull() ?: e1
                if (s != null && s in 0..99) seasons += s
                if (e1 in 0..2500 && e2 >= e1) ranges += Triple(s, e1, e2)
            }
        }
        RX_EP_WORD.findAll(name).forEach { m ->
            val e1 = m.groupValues[1].toIntOrNull() ?: return@forEach
            val e2 = m.groupValues[2].toIntOrNull() ?: e1
            if (e1 in 0..2500 && e2 >= e1) ranges += Triple(null, e1, e2)
        }
        if (ranges.isEmpty()) {
            RX_E_PREFIX.findAll(name).forEach { m ->
                val e = m.groupValues[1].toIntOrNull() ?: return@forEach
                if (isPlausibleEpisode(e)) ranges += Triple(null, e, e)
            }
        }
        if (ranges.isEmpty()) {
            RX_DASH_EP.findAll(name).forEach { m ->
                val e = m.groupValues[1].toIntOrNull() ?: return@forEach
                if (isPlausibleEpisode(e)) ranges += Triple(null, e, e)
            }
        }
        RX_SEASON_WORD.findAll(name).forEach { m ->
            val s = (m.groupValues[1].ifBlank { m.groupValues[2] }).toIntOrNull()
            if (s != null && s in 1..99) seasons += s
        }
        return Parsed(seasons, ranges)
    }

    /** True when [releaseName] explicitly names the requested episode (and does
     *  not conflict with the requested season when both are present). */
    fun matches(releaseName: String, q: SubtitleQuery): Boolean {
        if (!q.isSeries || q.episode <= 0) return true
        val p = parse(releaseName)
        if (p.episodeRanges.isEmpty()) return false
        return p.episodeRanges.any { (s, e1, e2) ->
            q.episode in e1..e2 && (q.season <= 0 || s == null || s == q.season)
        }
    }

    /** True when [releaseName] explicitly names a DIFFERENT episode or season
     *  than requested — such rows must be dropped. */
    fun isMismatch(releaseName: String, q: SubtitleQuery): Boolean {
        if (!q.isSeries || q.episode <= 0) return false
        val p = parse(releaseName)
        if (p.episodeRanges.isNotEmpty()) {
            val anyHit = p.episodeRanges.any { (s, e1, e2) ->
                q.episode in e1..e2 && (q.season <= 0 || s == null || s == q.season)
            }
            return !anyHit
        }
        // No explicit episode token (e.g. season pack): reject only when a
        // different season is explicitly named.
        if (q.season > 0 && p.explicitSeasons.isNotEmpty() && q.season !in p.explicitSeasons) {
            return true
        }
        return false
    }

    /** For zip-pack sites (SubDL / Subscene): drop wrong episodes/seasons, and
     *  put exact episode matches first ahead of full-season packs. */
    fun filterPackTracks(tracks: List<SiteTrack>, q: SubtitleQuery): List<SiteTrack> {
        if (!q.isSeries || q.episode <= 0) return tracks
        val valid = tracks.filterNot { isMismatch(it.release, q) }
        val exact = valid.filter { matches(it.release, q) }
        return if (exact.isNotEmpty()) exact + valid.filterNot { matches(it.release, q) } else valid
    }
}


/** SubDL. `/search/<title>` finds the title page, and the title page lists
 *  every language as its own block with a direct `.zip` per release — so two
 *  requests answer with the whole shelf, languages and all. */
private object SubdlSite : SubtitleSite {
    override val id = "subdl"
    override val name = "SubDL"
    private const val BASE = "https://subdl.com"

    override suspend fun search(q: SubtitleQuery): List<SiteTrack> = withContext(Dispatchers.IO) {
        val title = q.title.trim()
        if (title.length < 2) return@withContext emptyList()
        val search = Http.getStringQuiet("$BASE/search/" + H.encPath(H.key(title).replace(' ', '-')))
            ?: return@withContext emptyList()
        // Each result is `<a href="/subtitle/sd2456/moana"> … <img alt="Moana">`.
        val found = Regex("href=\"(/subtitle/(sd\\d+)/[^\"]*)\"[\\s\\S]{0,700}?alt=\"([^\"]*)\"")
            .findAll(search)
            .map { it.groupValues[1] to H.clean(it.groupValues[3]) }
            .distinctBy { it.first }
            .toList()
        if (found.isEmpty()) return@withContext emptyList()
        val pick = TitleMatch.pickBest(found, title) { it.second }
            ?: return@withContext emptyList()
        val page = Http.getStringQuiet(BASE + pick.first) ?: return@withContext emptyList()
        EpisodeMatch.filterPackTracks(parse(page), q).take(70)
    }

    /** One track per release row of the title page, grouped by language. The
     *  page announces each group with `data-language`/`data-language-name`, and
     *  every row inside it carries its download count, its release name and a
     *  `dl.subdl.com/subtitle/<id>.zip` link. */
    private fun parse(page: String): List<SiteTrack> {
        val out = ArrayList<SiteTrack>()
        val langAt = Regex("data-language=\"([a-z0-9\\-]+)\"\\s+data-language-name=\"([^\"]*)\"")
            .findAll(page)
            .map { Triple(it.range.first, it.groupValues[1], H.clean(it.groupValues[2])) }
            .toList()
        for ((n, span) in langAt.withIndex()) {
            val end = langAt.getOrNull(n + 1)?.first ?: page.length
            val block = page.substring(span.first, minOf(end, page.length))
            val lang = SubtitleLang.of(span.third.ifBlank { span.second })
            for (row in block.split("<li").drop(1)) {
                val tag = row.substringBefore('>')
                val downloads = Regex("data-downloads=\"(\\d+)\"").find(tag)?.groupValues?.get(1)
                    ?.toIntOrNull() ?: 0
                val rowId = Regex("data-id=\"(\\d+)\"").find(tag)?.groupValues?.get(1) ?: ""
                val release = H.clean(Regex("<h4[^>]*>([\\s\\S]*?)</h4>").find(row)?.groupValues?.get(1))
                val url = Regex("href=\"(https://dl\\.subdl\\.com/[^\"]+)\"").find(row)
                    ?.groupValues?.get(1) ?: continue
                if (release.isBlank() && rowId.isBlank()) continue
                out += SiteTrack(
                    siteId = id,
                    siteName = name,
                    lang = lang.code,
                    langLabel = lang.label,
                    release = release,
                    url = url,
                    format = "zip",
                    downloads = downloads,
                    hearingImpaired = tag.contains("data-hi"),
                )
            }
        }
        return out.distinctBy { it.url }.sortedByDescending { it.downloads }
    }
}


private object SubtitleCatSite : SubtitleSite {
    override val id = "subtitlecat"
    override val name = "SubtitleCat"
    private const val BASE = "https://subtitlecat.com"

    private val ROW_RX = Regex(
        "<tr>\\s*<td>\\s*<a href=\"(subs/[^\"]+\\.html)\"[^>]*>([\\s\\S]*?)</a>([\\s\\S]*?)</tr>",
    )
    private val DL_RX = Regex("Downloads</span><span class=\"sub-table__metric-value\">(\\d+)")

    private fun parseRows(html: String): List<Triple<String, String, Int>> =
        ROW_RX.findAll(html).map { m ->
            val downloads = DL_RX.find(m.groupValues[3])?.groupValues?.get(1)?.toIntOrNull() ?: 0
            Triple(m.groupValues[1], H.clean(m.groupValues[2]), downloads)
        }.toList()

    override suspend fun search(q: SubtitleQuery): List<SiteTrack> = withContext(Dispatchers.IO) {
        val title = q.title.trim()
        if (title.length < 2) return@withContext emptyList()
        val seriesEp = q.isSeries && q.episode > 0
        val queries = if (seriesEp) {
            buildList {
                if (q.season > 0) {
                    val s2 = q.season.toString().padStart(2, '0')
                    val e2 = q.episode.toString().padStart(2, '0')
                    add("$title S${s2}E${e2}")
                }
                add("$title ${q.episode}")
                add("$title Episode ${q.episode}")
                add(title)
            }.distinct()
        } else {
            listOf(title)
        }

        val candidates = LinkedHashMap<String, Triple<String, String, Int>>()
        for (queryStr in queries) {
            val html = Http.getStringQuiet("$BASE/index.php?search=" + H.enc(queryStr)) ?: continue
            for (row in parseRows(html)) {
                if (!TitleMatch.matches(row.second, title)) continue
                if (seriesEp && !EpisodeMatch.matches(row.second, q)) continue
                val prev = candidates[row.first]
                if (prev == null || row.third > prev.third) candidates[row.first] = row
            }
            // Stop once we already have strong exact matches for the episode.
            if (seriesEp && candidates.size >= 3) break
        }

        // For series episodes, NEVER fall back to an unmatched episode (e.g. Ep 08 on Ep 96).
        val releases = candidates.values
            .sortedByDescending { it.third }
            .take(3)
        if (releases.isEmpty()) return@withContext emptyList()
        val perRelease = coroutineScope {
            releases.map { (href, releaseName, downloads) ->
                async {
                    val page = Http.getStringQuiet("$BASE/" + href.trimStart('/')) ?: return@async emptyList<SiteTrack>()
                    val tracks = ArrayList<SiteTrack>()
                    for (m in Regex("<a id=\"download_([A-Za-z\\-]+)\"[^>]*href=\"([^\"]+)\"")
                        .findAll(page)) {
                        val code = m.groupValues[1]
                        val url = m.groupValues[2].let {
                            if (it.startsWith("http")) it else BASE + "/" + it.trimStart('/')
                        }
                        if (!url.contains(".srt", true) && !url.contains(".ass", true)) continue
                        val lang = SubtitleLang.of(code)
                        tracks += SiteTrack(
                            siteId = id,
                            siteName = name,
                            lang = lang.code,
                            langLabel = lang.label,
                            release = releaseName,
                            url = url,
                            format = H.fileExt(url).ifBlank { "srt" },
                            downloads = downloads,
                            headers = mapOf("Referer" to "$BASE/" + href.trimStart('/')),
                        )
                    }
                    tracks
                }
            }.awaitAll().flatten()
        }
        // One row per language: the list is a language menu, not a wall of the
        // same film's rips.
        perRelease
            .sortedByDescending { it.downloads }
            .distinctBy { it.langLabel }
            .take(60)
    }
}


private object SubsceneSite : SubtitleSite {
    override val id = "subscene"
    override val name = "Subscene"
    private const val BASE = "https://subscene.best"

    override suspend fun search(q: SubtitleQuery): List<SiteTrack> = withContext(Dispatchers.IO) {
        val title = q.title.trim()
        if (title.length < 2) return@withContext emptyList()
        val search = Http.getStringQuiet("$BASE/search?query=" + H.enc(title))
            ?: return@withContext emptyList()
        val entries = Regex("<div class=\"title\">\\s*<a href=\"/subscene/(\\d+)\">([\\s\\S]*?)</a>")
            .findAll(search)
            .map { it.groupValues[1] to H.clean(it.groupValues[2]) }
            .toList()
        if (entries.isEmpty()) return@withContext emptyList()
        val pick = TitleMatch.pickBest(entries, title) { it.second }
            ?: return@withContext emptyList()
        val page = Http.getStringQuiet("$BASE/subscene/" + pick.first) ?: return@withContext emptyList()
        EpisodeMatch.filterPackTracks(parse(page), q).take(80)
    }

    /** The title page is one `<table>` whose rows are
     *  `<td class="a1"><a href="/subtitle/123"><div><span class="l r …">Arabic</span>
     *  <span class="new">Release.Name</span></div></a></td>` followed by the
     *  file count, the H.I. cell and the uploader. */
    private fun parse(page: String): List<SiteTrack> {
        val out = ArrayList<SiteTrack>()
        for (chunk in page.split("<td class=\"a1\"").drop(1)) {
            val head = chunk.take(1400)
            val subId = Regex("<a href=\"/subtitle/(\\d+)\"").find(head)?.groupValues?.get(1) ?: continue
            val langName = H.clean(
                Regex("<span class=\"[^\"]*\">\\s*([^<]*?)\\s*</span>").find(head)?.groupValues?.get(1)
            )
            val release = H.clean(
                Regex("<span class=\"new\">\\s*([\\s\\S]*?)\\s*</span>").find(head)?.groupValues?.get(1)
            )
            if (langName.isBlank()) continue
            val hiCell = Regex("<td class=\"a40\"[^>]*>([\\s\\S]{0,60}?)</td>").find(chunk)
                ?.groupValues?.get(1)
            val lang = SubtitleLang.of(langName)
            out += SiteTrack(
                siteId = id,
                siteName = name,
                lang = lang.code,
                langLabel = lang.label,
                release = release,
                url = "$BASE/download/$subId",
                format = "zip",
                hearingImpaired = hiCell != null && !hiCell.contains("nbsp") && H.clean(hiCell).isNotBlank(),
            )
        }
        return out.distinctBy { it.url }
    }
}

