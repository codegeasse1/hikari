package com.hikari.app.cs3

import com.hikari.app.HikariApp
import com.hikari.app.data.Logs
import com.hikari.app.data.StreamSource
import com.hikari.app.net.Http
import com.hikari.app.web.HeadlessCapture
import com.hikari.app.web.PrismMediaExtractor
import java.net.URI
import android.util.Base64
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * Site-agnostic page → video extraction.
 *
 * Most "server failed" cases are a page whose player builds the file URL at
 * runtime. Rather than a per-site parser, this does what every good extractor
 * ends up doing:
 *
 *  1. fetch the page as a browser document,
 *  2. unpack/unescape its JavaScript (Dean-Edwards packers, `\/`, `\u002F`,
 *     `atob(...)` base64) and mine EVERY URL form the page can carry
 *     (manifests, files, `file:`/`src:`/`source:` keys, `data-*` attributes,
 *     JW/VideoJS/ArtPlayer/Clappr/Plyr shapes),
 *  3. if nothing survives, let the page run in a headless WebView and take the
 *     request its own player makes (this is what makes streamtape/streamwish/
 *     voe-class sites work, where the URL is assembled at runtime),
 *  4. validate candidates with a bounded Range probe and return the real ones.
 *
 * It never claims a URL works without probing it, so a caller only
 * ever receives sources that answered.
 */
object UniversalExtractor {

    /** File URLs already mined from a page: never treated as pages again. */
    private val resolvedFiles = ConcurrentHashMap.newKeySet<String>()
    private val emptyUrls = ConcurrentHashMap<String, Long>()
    private val failedHostStrikes = ConcurrentHashMap<String, Int>()
    private val failedHostUntil = ConcurrentHashMap<String, Long>()
    private const val EMPTY_TTL_MS = 2 * 60_000L
    private const val HOST_COOLDOWN_MS = 3 * 60_000L

    fun isKnownEmptyOrCooling(url: String): Boolean {
        val now = System.currentTimeMillis()
        val emptyUntil = emptyUrls[url]
        if (emptyUntil != null) {
            if (now < emptyUntil) return true
            emptyUrls.remove(url)
        }
        val host = runCatching { URI(url).host?.lowercase(Locale.ROOT) }.getOrNull() ?: return false
        val hostUntil = failedHostUntil[host] ?: return false
        if (now < hostUntil) return true
        failedHostUntil.remove(host)
        failedHostStrikes.remove(host)
        return false
    }

    fun clearCache() {
        emptyUrls.clear()
        failedHostStrikes.clear()
        failedHostUntil.clear()
    }

    private fun noteEmpty(url: String, host: String) {
        val now = System.currentTimeMillis()
        if (emptyUrls.size > 400) emptyUrls.clear()
        emptyUrls[url] = now + EMPTY_TTL_MS
        val strikes = (failedHostStrikes[host] ?: 0) + 1
        failedHostStrikes[host] = strikes
        if (strikes >= 2) {
            if (failedHostUntil.size > 300) failedHostUntil.clear()
            failedHostUntil[host] = now + HOST_COOLDOWN_MS
        }
    }

    private fun noteFound(url: String, host: String) {
        emptyUrls.remove(url)
        failedHostStrikes.remove(host)
        failedHostUntil.remove(host)
    }

    /** Marks [url] as a known playable file (skips future page walks). */
    fun markFile(url: String) {
        if (url.startsWith("http", true)) {
            resolvedFiles.add(url)
            if (resolvedFiles.size > 2000) runCatching { resolvedFiles.clear() }
        }
    }

    /** True when [url] was mined as a playable file before. */
    fun isResolvedFile(url: String): Boolean = url in resolvedFiles

    /** Hosts whose links are files even without a media extension
     *  (signed downloads, API downloads, presigned object URLs). */
    private val FILE_HOSTS = listOf(
        "pixeldrain", "cloudflarestorage", "r2.dev", "amazonaws",
        "googleusercontent", "fsl", "hubcdn", "mxcontent",
    )

    /** Path signals that a URL is a player/embed page worth mining. */
    private val PAGE_SIGNALS = listOf(
        "/e/", "/embed", "/player", "/watch", "/v/", "/video/",
        ".html", ".php", "hubcloud.php", "gpdl.php", "hubdrive", "gdlink",
    )

    private val DOC_HEADERS = mapOf(
        "User-Agent" to Http.UA,
        "Accept" to "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8",
        "Accept-Language" to "en-US,en;q=0.9",
    )

    private val MEDIA_EXT = Regex(
        """\.(m3u8|mpd|mp4|webm|mkv|m4v|mov|flv|ts)(\?[^"'\\\s<>]*)?$""",
        RegexOption.IGNORE_CASE,
    )

    private val URL_IN_TEXT = Regex(
        """https?:\\?/\\?/[^\s"'<>\\]+""",
        RegexOption.IGNORE_CASE,
    )

    private val KEYED_URL = Regex(
        """["'](?:file|src|source|url|link|playlist|hls|dash|video_url|videoUrl|stream|streamUrl|contentUrl|mp4|qualities)["']\s*:\s*["']([^"']{8,})["']""",
        RegexOption.IGNORE_CASE,
    )

    private val MDCORE = Regex("""MDCore\.wurl\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE)
    private val ATTR_SRC = Regex(
        """(?:data-src|data-video|data-file|data-url|src)=["']([^"']{8,})["']""",
        RegexOption.IGNORE_CASE,
    )
    private val AT_BOB = Regex("""atob\(\s*["']([A-Za-z0-9+/=]{16,})["']\s*\)""")

    /** True when this URL is a page, not a media file (the only case worth mining).
     *  File hosts (signed/API/presigned downloads) are files even without a
     *  media extension, so they never enter the page walk. */
    fun isPage(url: String): Boolean {
        if (!url.startsWith("http", true)) return false
        if (isResolvedFile(url)) return false
        val path = runCatching { URI(url).path.orEmpty() }.getOrDefault("")
        if (MEDIA_EXT.containsMatchIn(path)) return false
        if (url.contains("m3u8", true) || url.contains(".mpd", true)) return false
        val lower = url.lowercase(Locale.ROOT)
        if (FILE_HOSTS.any { lower.contains(it) }) {
            if (lower.contains("/api/") || lower.contains("videoplayback") ||
                lower.contains("mime=video") || lower.contains("download") ||
                lower.contains("token") || lower.contains("sig") ||
                lower.contains("expires") || lower.contains("x-amz-")
            ) return false
            if (PAGE_SIGNALS.none { lower.contains(it) }) return false
        }
        return true
    }

    suspend fun resolve(pageUrl: String, referer: String? = null, allowHeadless: Boolean = true): List<StreamSource> {
        currentCoroutineContext().ensureActive()
        if (isResolvedFile(pageUrl)) return emptyList()
        if (!isPage(pageUrl)) return emptyList()
        if (isKnownEmptyOrCooling(pageUrl)) return emptyList()
        if (com.hikari.app.net.StreamProbe.knownDeadPage(pageUrl) ||
            com.hikari.app.net.StreamProbe.knownBad(pageUrl)
        ) return emptyList()
        val host = runCatching { URI(pageUrl).host?.lowercase(Locale.ROOT) }.getOrNull() ?: return emptyList()
        val ref = referer?.takeIf { it.isNotBlank() } ?: "${originOf(pageUrl) ?: ""}/"
        val headers = LinkedHashMap<String, String>(DOC_HEADERS)
        if (ref.isNotBlank()) headers["Referer"] = ref

        val html = try {
            Http.getStringQuiet(pageUrl, headers)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            null
        }
        currentCoroutineContext().ensureActive()
        val trimmedHtml = html?.trimStart().orEmpty()
        val isJsonOrEmptyDeadEnd = trimmedHtml.startsWith("{") || trimmedHtml.startsWith("[")
        val mined = if (html.isNullOrBlank()) emptyList() else mine(html, pageUrl)
        val verified = probeAll(mined, pageUrl, ref)
        if (verified.isNotEmpty()) {
            noteFound(pageUrl, host)
            Logs.log("Extract", "universal: ${verified.size} verified from $host (html)")
            return verified
        }

        // The page assembles its URL in JavaScript — run it once, bounded.
        if (false && allowHeadless &&
            !isJsonOrEmptyDeadEnd &&
            !com.hikari.app.net.StreamProbe.knownChallenge(pageUrl) &&
            !HeadlessCapture.isHostCoolingDown(pageUrl) &&
            com.hikari.app.data.SearchScope.serverPageOpen
        ) {
            val captured = try {
                HeadlessCapture.capture(HikariApp.instance, pageUrl, referer, timeoutMs = 8_500L)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                null
            }
            val u = captured?.url?.takeIf { it.startsWith("http", true) }
            if (u != null) {
                markFile(u)
                noteFound(pageUrl, host)
                Logs.log("Extract", "universal: headless capture $host -> ${runCatching { URI(u).host }.getOrDefault("?")}")
                val hdrs = LinkedHashMap<String, String>()
                captured.headers.forEach { (k, v) -> if (k.isNotBlank() && v.isNotBlank()) hdrs[k] = v }
                if (hdrs.keys.none { it.equals("Referer", true) } && ref.isNotBlank()) hdrs["Referer"] = ref
                if (hdrs.keys.none { it.equals("User-Agent", true) }) hdrs["User-Agent"] = Http.UA
                return listOf(
                    StreamSource(
                        name = nameOf(u),
                        url = u,
                        headers = hdrs,
                        isM3u8 = captured.isM3u8 || u.contains(".m3u8", true),
                        isMpd = captured.isMpd || u.contains(".mpd", true),
                    ),
                )
            }
        }
        noteEmpty(pageUrl, host)
        Logs.log("Extract", "universal: nothing playable on $host")
        return emptyList()
    }

    /** Pulls every plausible media URL out of a page's HTML + JS. */
    fun mine(html: String, pageUrl: String): List<String> {
        val unpacked = runCatching {
            PrismMediaExtractor.normalizeEscapedText(PrismMediaExtractor.unpackAllPacked(html))
        }.getOrDefault(html)
        val text = unpacked + "\n" + PrismMediaExtractor.normalizeEscapedText(html)
        val out = LinkedHashSet<String>()

        fun add(raw: String?) {
            var u = (raw ?: return).trim().replace("\\/", "/").replace("\\u002F", "/")
            if (u.startsWith("//")) u = "https:$u"
            if (!u.startsWith("http", true)) return
            // Strip trailing JS punctuation.
            u = u.trimEnd('"', '\'', ',', ';', ')', '}', ']')
            if (u.length < 12) return
            val interesting = MEDIA_EXT.containsMatchIn(u.substringBefore('?')) ||
                u.contains(".m3u8", true) || u.contains(".mpd", true) ||
                u.contains("videoplayback", true) || u.contains("mime=video", true)
            if (!interesting) return
            out += u
        }

        URL_IN_TEXT.findAll(text).forEach { m -> add(m.value) }
        KEYED_URL.findAll(text).forEach { m -> add(m.groupValues[1]) }
        MDCORE.findAll(text).forEach { m -> add(m.groupValues[1]) }
        ATTR_SRC.findAll(text).forEach { m -> add(m.groupValues[1]) }
        AT_BOB.findAll(text).forEach { m ->
            val decoded = runCatching {
                String(Base64.decode(m.groupValues[1], Base64.DEFAULT))
            }.getOrNull()
            if (decoded != null) add(decoded)
        }
        // Relative media paths resolve against the page (some players use them).
        Regex("""["'](/[^"']{8,}\.(?:m3u8|mpd|mp4|webm|mkv|m4v|mov)[^"']*)["']""", RegexOption.IGNORE_CASE)
            .findAll(text)
            .forEach { m -> add(originOf(pageUrl) + m.groupValues[1]) }
        return out.toList()
    }

    private suspend fun probeAll(urls: List<String>, pageUrl: String, referer: String): List<StreamSource> {
        if (urls.isEmpty()) return emptyList()
        val out = ArrayList<StreamSource>()
        val origin = "${originOf(pageUrl) ?: ""}/"
        withTimeoutOrNull(4_500L) {
            for (u in urls.take(6)) {
                currentCoroutineContext().ensureActive()
                val host = runCatching { URI(u).host?.lowercase(Locale.ROOT) }.getOrNull().orEmpty()
                if (host.isBlank() || host == "localhost") continue
                if (!looksPlayableHost(u)) continue
                val headers = LinkedHashMap<String, String>()
                headers["User-Agent"] = Http.UA
                headers["Referer"] = if (host == runCatching { URI(pageUrl).host }.getOrNull()) origin else referer
                val probed = withTimeoutOrNull(1_800L) {
                    runCatching { PrismMediaExtractor.probeStreamSafe(u, headers) }.getOrNull()
                } ?: continue
                if (probed.kind == PrismMediaExtractor.MediaKind.SEGMENT) continue
                out += StreamSource(
                    name = nameOf(probed.url),
                    url = probed.url,
                    headers = headers,
                    isM3u8 = probed.kind == PrismMediaExtractor.MediaKind.HLS,
                    isMpd = probed.kind == PrismMediaExtractor.MediaKind.DASH,
                )
                markFile(probed.url)
                if (out.size >= 4) break
            }
        }
        return out
    }

    private fun looksPlayableHost(url: String): Boolean {
        val l = url.lowercase(Locale.ROOT)
        if (l.contains("doubleclick") || l.contains("googlesyndication") ||
            l.contains("/ads/") || l.contains("adserver") || l.contains("vast")
        ) return false
        return true
    }

    private fun originOf(url: String): String? = runCatching {
        val u = URI(url)
        if (u.scheme == null || u.authority == null) null else "${u.scheme}://${u.authority}"
    }.getOrNull()

    private fun nameOf(url: String): String {
        val host = runCatching { URI(url).host?.lowercase(Locale.ROOT) }.getOrNull() ?: return "Video"
        val ext = when {
            url.contains(".m3u8", true) -> "HLS"
            url.contains(".mpd", true) -> "DASH"
            url.contains(".mkv", true) -> "MKV"
            url.contains(".webm", true) -> "WebM"
            else -> "MP4"
        }
        return "$host $ext"
    }
}
