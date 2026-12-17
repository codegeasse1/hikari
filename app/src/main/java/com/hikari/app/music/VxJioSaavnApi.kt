package com.hikari.app.music

import com.hikari.app.data.Logs
import com.hikari.app.net.Http
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.text.Normalizer
import java.util.Locale
import javax.crypto.Cipher
import javax.crypto.spec.SecretKeySpec

/** JioSaavn 320k fallback with strict title, artist, script, and duration verification. */
object VxJioSaavnApi {
    private const val TAG = "HikariVxJio"
    private const val BASE = "https://www.jiosaavn.com/api.php"
    private const val DES_KEY = "38346591"

    private val STOP_WORDS = setOf(
        "the", "and", "feat", "ft", "featuring", "with", "dj", "official",
        "music", "records", "topic", "vevo", "studio", "prod", "by", "song",
    )

    data class JioStream(val url: String, val bitrateKbps: Int = 320)

    private class JioPick(val enc: String, val has320: Boolean, val dur: Int)

    fun resolveBlocking(title: String, artist: String, durationSec: Int?, slackSec: Int = 6): JioStream? {
        return try {
            if (title.isBlank() || artist.isBlank()) return null
            // Both query orders: "title artist" finds most tracks, but some
            // pages only surface under "artist title". Each search is a hard
            // 8 s timed call so a dead host cannot stall the resolve chain.
            val queries = listOf(
                (title + " " + artist).trim(),
                (artist + " " + title).trim(),
            ).distinct()
            var picked: JioPick? = null
            for (q in queries) {
                val arr = searchArr(q) ?: continue
                // Strict pass first (exact title + artist overlap + duration);
                // only if nothing strict exists, a relaxed pass locked to a
                // near-exact duration. Wrong-variant risk stays low because
                // the relaxed pass still needs ~full title-token overlap.
                picked = pickFrom(arr, title, artist, durationSec, slackSec, relaxed = false)
                    ?: pickFrom(arr, title, artist, durationSec, slackSec, relaxed = true)
                if (picked != null) break
            }
            val chosen = picked ?: run {
                Logs.log(TAG, "jio: no exact match for \"" + title + " " + artist + "\"")
                return null
            }
            val dec = decrypt(chosen.enc) ?: return null
            val httpsDec = dec.replace("http://", "https://")
            val expectedDur = (durationSec ?: chosen.dur).takeIf { it > 0 } ?: 0
            val candidates = LinkedHashMap<String, Int>()
            val u320 = httpsDec.replace(Regex("""_(?:48|96|160)(?:_p)?\.mp4"""), "_320.mp4")
            val u160 = httpsDec.replace(Regex("""_(?:48|96|320)(?:_p)?\.mp4"""), "_160.mp4")
            if (chosen.has320 || !u320.contains("_p.mp4", true)) candidates[u320] = 320
            if (!u160.contains("_p.mp4", true)) candidates.putIfAbsent(u160, 160)
            if (!httpsDec.contains("_p.mp4", true)) candidates.putIfAbsent(httpsDec, if ("_320" in httpsDec) 320 else 160)
            for ((candUrl, kbps) in candidates) {
                if (verifyFullJioStream(candUrl, expectedDur)) {
                    return JioStream(candUrl, kbps)
                }
            }
            Logs.log(TAG, "jio: rejected preview/unreachable stream for \"" + title + " " + artist + "\"")
            null
        } catch (e: Exception) {
            Logs.log(TAG, "jio failed: " + e.message)
            null
        }
    }

    private fun searchArr(q: String): JSONArray? {
        val url = BASE + "?__call=search.getResults&_format=json&_marker=0&ctx=wap6dot0&p=0&n=10&q=" + URLEncoder.encode(q, "UTF-8")
        val text = Http.getStringQuietTimed(
            url,
            mapOf("User-Agent" to "Mozilla/5.0 (Windows NT 10.0; Win64; x64) Chrome/120"),
            8,
        ) ?: return null
        val root = runCatching { JSONObject(text) }.getOrNull() ?: return null
        return root.optJSONArray("results")
    }

    private fun pickFrom(
        arr: JSONArray,
        title: String,
        artist: String,
        durationSec: Int?,
        slackSec: Int,
        relaxed: Boolean,
    ): JioPick? {
        var bestEnc: String? = null
        var bestHas320 = false
        var bestDur = 0
        var bestScore = -1
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val song = o.optString("song").replace("&amp;", "&")
            val pa = o.optString("primary_artists").replace("&amp;", "&")
            val enc = o.optString("encrypted_media_url")
            if (enc.isBlank()) continue
            val cdur = o.optString("duration").toIntOrNull() ?: 0
            val score = if (relaxed) {
                relaxedScore(title, artist, durationSec, song, pa, cdur.takeIf { it > 0 })
            } else {
                score(title, artist, durationSec, song, pa, cdur.takeIf { it > 0 }, slackSec)
            }
            if (score != null && score > bestScore) {
                bestScore = score
                bestEnc = enc
                bestHas320 = o.optString("320kbps").equals("true", true) || o.optBoolean("320kbps", false)
                bestDur = cdur
            }
        }
        val enc = bestEnc ?: return null
        return JioPick(enc, bestHas320, bestDur)
    }

    private fun stripNoise(s: String): String =
        s.replace(Regex("""\s*[\[(][^\]\)]*[\])]"""), " ")
            .replace(Regex("""(?i)\s*[-–—|]\s*(official|music|audio|video|lyrics?|mv|topic).*$"""), " ")
            .trim()

    private fun norm(s: String): String =
        Normalizer.normalize(stripNoise(s).lowercase(Locale.ROOT), Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "")
            .replace(Regex("[^\\p{L}\\p{N}]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

    private fun tokens(s: String): Set<String> =
        norm(s).split(' ').filter { it.length >= 2 && it !in STOP_WORDS }.toSet()

    private fun hasCyrillic(s: String): Boolean = s.any { it in '\u0400'..'\u04FF' }

    private fun score(t: String, a: String, dur: Int?, cs: String, ca: String, cdur: Int?, slackSec: Int): Int? {
        // Never match a Cyrillic (Russian) title against a non-Cyrillic track.
        if (hasCyrillic(t) != hasCyrillic(cs)) return null

        val tt = norm(t)
        val ct = norm(cs)
        if (tt.isBlank() || ct.isBlank()) return null

        // Require exact normalized title equality (no loose substring matches).
        if (tt != ct) return null

        // Require non-blank artists with genuine non-stopword overlap.
        val na = tokens(a)
        val nca = tokens(ca)
        if (na.isEmpty() || nca.isEmpty()) return null
        val shared = na.intersect(nca)
        if (shared.isEmpty()) return null

        if (dur != null && dur > 0) {
            if (cdur == null || cdur <= 0 || kotlin.math.abs(dur - cdur) > slackSec) return null
        } else {
            // Without duration metadata, require full artist token match.
            if (!na.containsAll(nca) && !nca.containsAll(na)) return null
        }

        return 1500 + shared.size * 100
    }

    /**
     * Second-chance match used only when no strict match exists anywhere in
     * the results: title token overlap of at least 80% of the smaller title,
     * a genuinely shared artist token, and duration within 4 s. The tight
     * duration lock is what keeps a different song/cover from slipping in.
     */
    private fun relaxedScore(t: String, a: String, dur: Int?, cs: String, ca: String, cdur: Int?): Int? {
        if (hasCyrillic(t) != hasCyrillic(cs)) return null
        if (dur == null || dur <= 0 || cdur == null || cdur <= 0) return null
        if (kotlin.math.abs(dur - cdur) > 4) return null
        val tt = tokens(t)
        val ct = tokens(cs)
        if (tt.isEmpty() || ct.isEmpty()) return null
        val overlap = tt.intersect(ct).size
        if (overlap.toFloat() / minOf(tt.size, ct.size).toFloat() < 0.8f) return null
        val na = tokens(a)
        val nca = tokens(ca)
        if (na.isEmpty() || nca.isEmpty()) return null
        val shared = na.intersect(nca)
        if (shared.isEmpty()) return null
        return 1000 + overlap * 100 + shared.size * 10
    }

    private fun verifyFullJioStream(url: String, expectedDurSec: Int): Boolean {
        if (url.contains("_p.mp4", true) || url.contains("/preview", true)) return false
        return try {
            Http.getQuietTimed(
                url,
                mapOf("User-Agent" to "Mozilla/5.0 (Windows NT 10.0; Win64; x64) Chrome/120", "Range" to "bytes=0-1"),
                8,
            ).use { r ->
                val ct = r.header("Content-Type").orEmpty().lowercase(Locale.ROOT)
                if (!r.isSuccessful || ct.startsWith("text/") || ct.contains("html") || ct.contains("json")) {
                    return false
                }
                val totalBytes = r.header("Content-Range")
                    ?.substringAfterLast('/')
                    ?.trim()
                    ?.toLongOrNull()
                    ?.takeIf { it > 0L }
                    ?: (if (r.code == 200) r.header("Content-Length")?.trim()?.toLongOrNull()?.takeIf { it > 0L } else null)
                    ?: -1L
                if (totalBytes > 0L && expectedDurSec >= 75 && expectedDurSec < 10_000) {
                    val minBytes = (expectedDurSec * 11_000L).coerceAtMost(2_400_000L).coerceAtLeast(1_100_000L)
                    if (totalBytes < minBytes) {
                        Logs.log(TAG, "jio: rejected short clip ($totalBytes < $minBytes bytes, dur=${expectedDurSec}s)")
                        return false
                    }
                }
                true
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun decrypt(enc: String): String? {
        return try {
            val c = Cipher.getInstance("DES/ECB/PKCS5Padding")
            c.init(Cipher.DECRYPT_MODE, SecretKeySpec(DES_KEY.toByteArray(Charsets.UTF_8), "DES"))
            val raw = runCatching { java.util.Base64.getDecoder().decode(enc.trim()) }.getOrNull()
                ?: runCatching { android.util.Base64.decode(enc.trim(), android.util.Base64.DEFAULT) }.getOrNull()
                ?: return null
            String(c.doFinal(raw), Charsets.UTF_8).trim()
        } catch (e: Exception) { null }
    }
}
