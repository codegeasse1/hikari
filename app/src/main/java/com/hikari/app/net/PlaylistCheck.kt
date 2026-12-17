package com.hikari.app.net

import android.webkit.CookieManager
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap

/**
 * Looks inside a sniffed HLS link before it is offered to the player.
 *
 * The player used to hand every `.m3u8` URL straight to ExoPlayer. Some sites
 * serve an HTML page, an expired token, or a JSON wrapper at that address, and
 * ExoPlayer then reported
 * `ERROR_CODE_PARSING_MANIFEST_MALFORMED: Input does not start with the #EXTM3U
 * header` — the "server failed" screen. A verdict here is what stops that: a
 * link that is not a playlist is either unwrapped to the real media URL or
 * skipped in favour of the next server.
 */
object PlaylistCheck {

    enum class Verdict { OK, SHORT, BROKEN }

    /** A finished (VOD) playlist shorter than this is treated as a likely ad. */
    private const val SHORT_SECONDS = 75.0
    private const val MAX_BYTES = 512 * 1024
    private const val CACHE_MS = 90_000L

    private class Entry(val verdict: Verdict, val until: Long, val body: String)

    private val cache = ConcurrentHashMap<String, Entry>()

    /** Anything that cannot be judged (timeout, 5xx) stays OK. A status-code
     *  refusal (401/403/404/410) on this probe is NOT a verdict either: the
     *  probe carries no WebView session, so cookie/Cloudflare-gated CDNs 403
     *  it while playing perfectly in the browser and in ExoPlayer with the
     *  captured headers. Only the body of a 200 answer can prove a link is
     *  not a playlist. */
    fun inspect(url: String, headers: Map<String, String>): Verdict {
        cached(url)?.let { return it.verdict }
        val fetched = fetch(url, headers) ?: return Verdict.OK
        val (finalUrl, code, raw) = fetched
        if (code != 200) return Verdict.OK
        var verdict = judge(finalUrl, headers, raw)
        if (verdict != Verdict.BROKEN && looksLikeWrapper(raw)) {
            // A JSON/JSONP/HTML answer can still carry the real playlist; only
            // call it broken when no media URL is inside it.
            if (sniffFrom(raw) == null) verdict = Verdict.BROKEN
        }
        remember(url, verdict, raw)
        return verdict
    }

    /**
     * The media URL hidden inside a non-playlist answer (a JSON wrapper, a JS
     * player config, a redirect page). Null when the body has nothing usable.
     */
    fun sniffRealUrl(url: String, headers: Map<String, String>): String? {
        val entry = cache[url]
        val body = if (entry != null) entry.body else fetch(url, headers)?.third ?: return null
        return sniffFrom(body)?.takeIf { it != url }
    }

    /** Records a verdict learned elsewhere (e.g. the player just found a 403). */
    fun markBroken(url: String) = remember(url, Verdict.BROKEN, "")

    private fun cached(url: String): Entry? {
        val e = cache[url] ?: return null
        if (e.until > System.currentTimeMillis()) return e
        cache.remove(url)
        return null
    }

    private fun remember(url: String, verdict: Verdict, body: String) {
        if (cache.size > 300) cache.clear()
        cache[url] = Entry(verdict, System.currentTimeMillis() + CACHE_MS, body)
    }

    private fun judge(finalUrl: String, headers: Map<String, String>, raw: String): Verdict {
        if (HlsPlaylistCleaner.getCapturedManifest(finalUrl) != null) return Verdict.OK
        var text = HlsPlaylistCleaner.unwrapManifestText(raw) ?: return Verdict.BROKEN
        if (text.contains("#EXT-X-STREAM-INF")) {
            val variant = text.lineSequence()
                .dropWhile { !it.startsWith("#EXT-X-STREAM-INF") }
                .map { it.trim() }
                .firstOrNull { it.isNotEmpty() && !it.startsWith("#") }
                ?: return Verdict.OK
            val child = fetch(URL(URL(finalUrl), variant).toString(), headers) ?: return Verdict.OK
            if (child.second != 200) return Verdict.OK
            text = HlsPlaylistCleaner.unwrapManifestText(child.third) ?: return Verdict.BROKEN
        }
        if (!text.contains("#EXT-X-ENDLIST")) return Verdict.OK
        val seconds = text.lineSequence()
            .filter { it.startsWith("#EXTINF:") }
            .sumOf { it.substringAfter(':').substringBefore(',').trim().toDoubleOrNull() ?: 0.0 }
        return if (seconds > 0.0 && seconds < SHORT_SECONDS) Verdict.SHORT else Verdict.OK
    }

    private fun looksLikeWrapper(raw: String): Boolean {
        val head = raw.trimStart().take(256).lowercase()
        return head.startsWith("{") || head.startsWith("[") || head.startsWith("<!doctype") ||
            head.startsWith("<html") || head.startsWith("<") || head.startsWith("var ") ||
            head.startsWith("window.")
    }

    private val MEDIA_IN_TEXT = Regex(
        """https?://[^"'\s<>\\]+?\.(?:m3u8|mpd|mp4|webm|mkv|m4v)(?:\?[^"'\s<>\\]*)?""",
        RegexOption.IGNORE_CASE,
    )

    private fun sniffFrom(raw: String): String? {
        if (raw.isBlank()) return null
        // Packed player configs escape slashes and dots; restore the common
        // forms before looking for a URL.
        val text = raw.replace("\\/", "/")
            .replace("\\u002F", "/", ignoreCase = true)
            .replace("\\u002E", ".", ignoreCase = true)
            .replace("\\u0026", "&", ignoreCase = true)
            .replace("&amp;", "&")
        val found = MEDIA_IN_TEXT.findAll(text).map { it.value.trim().trimEnd('\\', '"', '\'', ',') }
            .filter { it.length in 12..4000 }
            .toList()
        if (found.isEmpty()) return null
        return found.firstOrNull { it.contains(".m3u8", true) }
            ?: found.firstOrNull { it.contains(".mpd", true) }
            ?: found.first()
    }

    /** Returns (finalUrl, code, body) or null when the request itself failed. */
    private fun fetch(url: String, headers: Map<String, String>): Triple<String, Int, String>? {
        val conn = try {
            URL(url).openConnection() as HttpURLConnection
        } catch (t: Throwable) {
            return null
        }
        return try {
            conn.connectTimeout = 2_500
            conn.readTimeout = 2_500
            headers.forEach { (k, v) ->
                runCatching { conn.setRequestProperty(k, v) }
            }
            // The probe runs outside the WebView, but the CDN it checks may
            // only answer with the browser session's cookies (cf_clearance
            // and friends). Present them when the captured headers lack any.
            if (headers.keys.none { it.equals("Cookie", true) }) {
                runCatching { CookieManager.getInstance().getCookie(url) }.getOrNull()
                    ?.takeIf { it.isNotBlank() }
                    ?.let { conn.setRequestProperty("Cookie", it) }
            }
            if (headers.keys.none { it.equals("User-Agent", true) }) {
                conn.setRequestProperty("User-Agent", Http.UA)
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val out = java.io.ByteArrayOutputStream()
            stream?.use { input ->
                val buf = ByteArray(8192)
                while (out.size() < MAX_BYTES) {
                    val n = input.read(buf)
                    if (n < 0) break
                    out.write(buf, 0, n)
                }
            }
            Triple(conn.url.toString(), code, out.toString("UTF-8"))
        } catch (t: Throwable) {
            null
        } finally {
            conn.disconnect()
        }
    }
}
