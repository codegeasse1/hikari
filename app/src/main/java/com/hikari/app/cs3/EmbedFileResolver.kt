package com.hikari.app.cs3

import com.hikari.app.data.Logs
import com.hikari.app.data.StreamSource
import com.hikari.app.net.Http
import com.hikari.app.web.PrismMediaExtractor
import java.net.URI
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * Page-to-file resolvers for the two embed families where the playable URL is
 * NOT the page URL:
 *
 *  - **MixDrop class** (mixdrop / mxdrop / mdy mirrors, files delivered from
 *    `*.mxcontent.net`): the embed page `/e/<id>` runs a packed player script
 *    that assigns `MDCore.wurl = "https://…mxcontent.net/v2/<id>.mp4?s=…"`.
 *    That signed URL is only accepted when the request carries the embed
 *    host as Referer — which is why handing ExoPlayer the bare URL (or the
 *    page URL) answers 403.
 *
 *  - **HubCloud class** (hubcloud / hubcdn / hubdrive): the page carries a
 *    `#download` button (or `var url = '…'`) that opens a second page listing
 *    the real mirrors (pixeldrain, fsl, r2.cloudflarestorage, hubcdn, .mkv).
 *    The page URL itself is never a video, so playing it fails with a
 *    container/parse error.
 *
 * Both are ordinary HTTP jobs with the site's own UA/Referer, written fresh
 * here rather than delegated to a plugin.
 */
object EmbedFileResolver {

    /** File ids already refreshed once this session: a second refresh for
     *  the same id mints another signed URL for the same file, so it must
     *  not run again (this was the unending refresh loop). */
    private val refreshedIds = ConcurrentHashMap.newKeySet<String>()
    private val hostCooldownUntil = ConcurrentHashMap<String, Long>()
    private val hostStrikes = ConcurrentHashMap<String, Int>()
    private const val HOST_COOLDOWN_MS = 2 * 60_000L

    fun isHostCooling(url: String): Boolean {
        val h = hostOf(url) ?: return false
        val until = hostCooldownUntil[h] ?: return false
        if (System.currentTimeMillis() > until) {
            hostCooldownUntil.remove(h)
            hostStrikes.remove(h)
            return false
        }
        return true
    }

    private fun noteHostFailure(url: String) {
        val h = hostOf(url) ?: return
        val n = (hostStrikes[h] ?: 0) + 1
        hostStrikes[h] = n
        if (n >= 2) {
            hostCooldownUntil[h] = System.currentTimeMillis() + HOST_COOLDOWN_MS
            if (hostCooldownUntil.size > 300) runCatching { hostCooldownUntil.clear() }
        }
    }

    private fun noteHostSuccess(url: String) {
        val h = hostOf(url) ?: return
        hostStrikes.remove(h)
        hostCooldownUntil.remove(h)
    }

    fun clearCooldowns() {
        refreshedIds.clear()
        hostCooldownUntil.clear()
        hostStrikes.clear()
    }

    private val DESKTOP_UA = Http.UA

    private val MIXDROP_HINTS = listOf(
        "mixdrop", "mxdrop", "mdy.", "mixdrop.co", "mxcontent",
    )

    private val HUBCLOUD_HINTS = listOf("hubcloud", "hubcdn", "hubdrive", "hubstream", "hubcloud.php")

    private val VIDEO_EXT = listOf(
        ".mp4", ".mkv", ".webm", ".m4v", ".mov", ".avi", ".m3u8", ".mpd",
    )

    fun hostOf(url: String?): String? = runCatching {
        URI(url ?: return@runCatching null).host?.lowercase(Locale.ROOT)
    }.getOrNull()

    private fun pathOf(url: String): String = runCatching {
        URI(url).path.orEmpty().lowercase(Locale.ROOT)
    }.getOrDefault(url.lowercase(Locale.ROOT))

    /** A MixDrop-style page (or a bare mxcontent file we should re-resolve). */
    fun isMixDropLink(url: String): Boolean {
        val h = hostOf(url) ?: return false
        if (MIXDROP_HINTS.any { h.contains(it) }) return true
        return false
    }

    fun isHubCloudLink(url: String): Boolean {
        val h = hostOf(url) ?: return false
        if (!HUBCLOUD_HINTS.any { h.contains(it) }) return false
        // A direct media file on the same host is already playable.
        val path = pathOf(url)
        return VIDEO_EXT.none { path.endsWith(it) }
    }

    fun isSupportedPage(url: String): Boolean = isMixDropLink(url) || isHubCloudLink(url)

    /**
     * A signed `*.mxcontent.net/v2/<id>.mp4?s=…` URL cannot be refreshed on
     * its own: the signature is minted by the embed page `/e/<id>`, which is
     * where the player script writes `MDCore.wurl`. This rebuilds those embed
     * candidates from the file URL (using the page that referred it plus the
     * known mirrors) and resolves them. Returns empty when the embed page
     * refuses us too.
     */
    suspend fun resolveMixDropFile(fileUrl: String, referer: String?): List<StreamSource> {
        if (!fileUrl.contains("mxcontent", true)) return emptyList()
        val id = fileIdOf(fileUrl) ?: return emptyList()
        // One refresh per file id per session: each refresh mints a NEW
        // signed URL for the SAME file, and re-refreshing that URL loops.
        if (!refreshedIds.add(id)) return emptyList()
        val hosts = LinkedHashSet<String>()
        runCatching { URI(referer ?: "").host?.lowercase(Locale.ROOT) }.getOrNull()
            ?.takeIf { it.isNotBlank() }?.let { hosts += it }
        hosts += listOf("mxdrop.click", "miixdrop.net", "mixdrop.co", "mixdrop.to")
        for (h in hosts) {
            val page = "https://$h/e/$id"
            val got = runCatching { resolveMixDrop(page, referer) }.getOrDefault(emptyList())
            if (got.isNotEmpty()) {
                Logs.log("Embed", "mixdrop: refreshed via $page (${got.size})")
                return got
            }
        }
        Logs.log("Embed", "mixdrop: embed refresh failed for id=$id")
        return emptyList()
    }

    /** `/v2/<id>.mp4` (and `/e/<id>`) → `id`. */
    fun fileIdOf(url: String): String? {
        val path = runCatching { URI(url).path }.getOrNull() ?: return null
        val seg = path.split('/').lastOrNull { it.isNotBlank() } ?: return null
        val id = seg.substringBefore('.')
        return id.takeIf { it.length >= 6 && it.all { c -> c.isLetterOrDigit() || c == '-' || c == '_' } }
    }

    /**
     * Resolves [url] (a page) into playable sources. [referer] is the page
     * that embedded it; used only for the site's own fetch, never as the
     * media Referer (that must be the embed host root).
     */
    suspend fun resolve(url: String, referer: String?): List<StreamSource> {
        if (!url.startsWith("http", true)) return emptyList()
        if (isHostCooling(url)) return emptyList()
        return when {
            isMixDropLink(url) -> resolveMixDrop(url, referer)
            isHubCloudLink(url) -> resolveHubCloud(url, referer)
            else -> emptyList()
        }
    }

    // ---- MixDrop -------------------------------------------------------

    private suspend fun resolveMixDrop(url: String, referer: String?): List<StreamSource> {
        // Fetch the EMBED page exactly like a browser document: the player
        // script is served only to a document-style request.
        val pageHeaders = mapOf(
            "User-Agent" to DESKTOP_UA,
            "Accept" to "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8",
            "Accept-Language" to "en-US,en;q=0.9",
            "Referer" to (originOf(url) ?: referer ?: "").ifBlank { originOf(url).orEmpty() },
        ).filterValues { it.isNotBlank() }

        val html = runCatching { Http.getStringQuiet(url, pageHeaders) }.getOrNull()
        if (html.isNullOrBlank()) {
            noteHostFailure(url)
            Logs.log("Embed", "mixdrop: page fetch failed ${hostOf(url) ?: "?"}")
            return emptyList()
        }
        noteHostSuccess(url)

        val unpacked = runCatching {
            PrismMediaExtractor.normalizeEscapedText(PrismMediaExtractor.unpackAllPacked(html))
        }.getOrDefault(html)

        val candidates = LinkedHashSet<String>()
        Regex("""MDCore\.wurl\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE)
            .findAll(unpacked).forEach { candidates += it.groupValues[1] }
        Regex("""wurl\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE)
            .findAll(unpacked).forEach { candidates += it.groupValues[1] }
        Regex("""https?://[^\s"'<>\\]+mxcontent\.net[^\s"'<>\\]*""", RegexOption.IGNORE_CASE)
            .findAll(unpacked).forEach { candidates += it.value }

        val origin = originRootOf(url)
        val out = ArrayList<StreamSource>()
        for (raw in candidates) {
            var u = raw.trim().replace("\\/", "/")
            if (u.startsWith("//")) u = "https:$u"
            if (!u.startsWith("http", true)) continue
            if (!u.contains("mxcontent", true) && !u.contains(".mp4", true)) continue
            if (out.any { it.url == u }) continue
            val headers = LinkedHashMap<String, String>()
            if (!origin.isNullOrBlank()) headers["Referer"] = origin
            headers["User-Agent"] = DESKTOP_UA
            out += StreamSource(
                name = streamName(u),
                url = u,
                headers = headers,
                isM3u8 = u.contains(".m3u8", true),
                isMpd = u.contains(".mpd", true),
            )
        }
        Logs.log(
            "Embed",
            "mixdrop: ${out.size} candidate(s) from ${hostOf(url) ?: "?"}",
        )
        return out
    }

    // ---- HubCloud ------------------------------------------------------

    private suspend fun resolveHubCloud(url: String, referer: String?): List<StreamSource> {
        val pageHeaders = mapOf(
            "User-Agent" to DESKTOP_UA,
            "Accept" to "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8",
            "Accept-Language" to "en-US,en;q=0.9",
        ) + listOfNotNull(referer?.takeIf { it.isNotBlank() }?.let { "Referer" to it }).toMap()

        val first = runCatching { Http.getStringQuiet(url, pageHeaders) }.getOrNull()
        if (first.isNullOrBlank()) {
            noteHostFailure(url)
            Logs.log("Embed", "hubcloud: page fetch failed ${hostOf(url) ?: "?"}")
            return emptyList()
        }
        noteHostSuccess(url)

        // The page either IS the link list, or carries the "download" hop.
        val hops = LinkedHashSet<String>()
        if (url.contains("hubcloud.php", true)) hops += url
        Regex("""id=["']download["'][^>]*href=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
            .findAll(first).forEach { hops += it.groupValues[1] }
        Regex("""href=["']([^"']+)["'][^>]*id=["']download["']""", RegexOption.IGNORE_CASE)
            .findAll(first).forEach { hops += it.groupValues[1] }
        Regex("""var\s+url\s*=\s*['"]([^'"]+)['"]""")
            .findAll(first).forEach { hops += it.groupValues[1] }

        val base = originRootOf(url).orEmpty()
        val pages = ArrayList<String>()
        for (h in hops) {
            var full = h.trim().replace("\\/", "/")
            if (full.startsWith("//")) full = "https:$full"
            if (full.startsWith("/")) full = base.trimEnd('/') + full
            if (!full.startsWith("http", true)) continue
            if (full == url) continue
            pages += full
        }

        val candidates = LinkedHashSet<String>()
        fun considerMine(raw: String) {
            var u = raw.trim().replace("\\/", "/")
            if (u.startsWith("//")) u = "https:$u"
            if (u.startsWith("/")) u = base.trimEnd('/') + u
            if (!u.startsWith("http", true)) return
            val l = u.lowercase(Locale.ROOT)
            val fileHost = l.contains("pixeldrain") || l.contains("fsl") ||
                l.contains("cloudflarestorage") || l.contains("hubcdn") ||
                l.contains("googleusercontent") || l.contains("pixel") ||
                l.contains("r2.dev") || l.contains("amazonaws") ||
                l.contains("googlevideo") || l.contains("hubdrive") ||
                l.contains("mxcontent")
            if (!fileHost && VIDEO_EXT.none { l.substringBefore('?').endsWith(it) }) return
            candidates += u
        }
        fun scan(text: String) {
            Regex("""href=["']([^"']+)["']""", RegexOption.IGNORE_CASE).findAll(text).forEach { m ->
                var u = m.groupValues[1].trim().replace("\\/", "/")
                if (u.startsWith("//")) u = "https:$u"
                if (u.startsWith("/")) u = base.trimEnd('/') + u
                if (!u.startsWith("http", true)) return@forEach
                val l = u.lowercase(Locale.ROOT)
                val interesting = l.contains("pixeldrain") || l.contains("fsl") ||
                    l.contains("cloudflarestorage") || l.contains("hubcdn") ||
                    l.contains("googleusercontent") || l.contains("pixel") ||
                    l.contains("r2.dev") || l.contains("amazonaws") ||
                    l.contains("googlevideo") || l.contains("hubdrive") ||
                    VIDEO_EXT.any { l.substringBefore('?').endsWith(it) }
                if (interesting) candidates += u
            }
        }

        scan(first)
        if (candidates.isEmpty()) {
            // Newer gpdl templates carry neither id="download" nor var url:
            // the file host (pixel.*) hides in packed JS or data-* attrs.
            val unpacked = runCatching {
                PrismMediaExtractor.normalizeEscapedText(PrismMediaExtractor.unpackAllPacked(first))
            }.getOrDefault(first)
            if (!unpacked.isBlank()) {
                for (u in UniversalExtractor.mine(unpacked, url)) considerMine(u)
                Regex("""data-(?:href|link|url|src)\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE)
                    .findAll(unpacked).forEach { m -> considerMine(m.groupValues[1]) }
            }
            Regex("""data-(?:href|link|url)\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE)
                .findAll(first).forEach { m -> considerMine(m.groupValues[1]) }
            // A token POST form that reveals the mirror list on submit.
            val formRx = Regex("""<form([^>]*)>(.*?)</form>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
            val inRx1 = Regex("""<input[^>]*name\s*=\s*["']([^"']+)["'][^>]*value\s*=\s*["']([^"']*)["']""", RegexOption.IGNORE_CASE)
            val inRx2 = Regex("""<input[^>]*value\s*=\s*["']([^"']*)["'][^>]*name\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE)
            for (fm in formRx.findAll(first).take(2)) {
                if (candidates.isNotEmpty()) break
                var action = Regex("""action\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE)
                    .find(fm.groupValues[1])?.groupValues?.get(1).orEmpty()
                if (action.startsWith("//")) action = "https:$action"
                if (action.startsWith("/")) action = base.trimEnd('/') + action
                if (action.isBlank()) action = url
                if (!action.startsWith("http", true)) continue
                val params = LinkedHashMap<String, String>()
                inRx1.findAll(fm.groupValues[2]).forEach { params[it.groupValues[1]] = it.groupValues[2] }
                inRx2.findAll(fm.groupValues[2]).forEach { params[it.groupValues[2]] = it.groupValues[1] }
                if (params.isEmpty()) continue
                val formBody = params.entries.joinToString("&") { (k, v) ->
                    java.net.URLEncoder.encode(k, "UTF-8") + "=" + java.net.URLEncoder.encode(v, "UTF-8")
                }
                val posted = runCatching {
                    Http.post(action, formBody, pageHeaders, "application/x-www-form-urlencoded").use { r ->
                        if (r.isSuccessful) r.body?.string() else null
                    }
                }.getOrNull()
                if (posted.isNullOrBlank()) continue
                for (u in UniversalExtractor.mine(posted, action)) considerMine(u)
                scan(posted)
            }
        }
        for (p in pages.take(2)) {
            val body = runCatching { Http.getStringQuiet(p, pageHeaders) }.getOrNull() ?: continue
            scan(body)
            // A second hop ("hubcloud.php?…") may hold the list itself.
            if (candidates.isEmpty()) {
                Regex("""id=["']download["'][^>]*href=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
                    .findAll(body).forEach { m ->
                        var f = m.groupValues[1].trim()
                        if (f.startsWith("/")) f = base.trimEnd('/') + f
                        if (f.startsWith("http", true)) {
                            runCatching { Http.getStringQuiet(f, pageHeaders) }.getOrNull()?.let { scan(it) }
                        }
                    }
            }
        }

        val out = ArrayList<StreamSource>()
        for (raw in candidates) {
            val u = normalizeMirror(raw)
            if (out.any { it.url == u }) continue
            val headers = LinkedHashMap<String, String>()
            headers["Referer"] = url
            headers["User-Agent"] = DESKTOP_UA
            out += StreamSource(
                name = streamName(u),
                url = u,
                headers = headers,
                isM3u8 = u.contains(".m3u8", true),
                isMpd = u.contains(".mpd", true),
            )
            if (out.size >= 6) break
        }
        Logs.log("Embed", "hubcloud: ${out.size} candidate(s) from ${hostOf(url) ?: "?"}")
        return out
    }

    /** pixeldrain /u/<id> and /file/<id> become the direct API download. */
    private fun normalizeMirror(url: String): String {
        val l = url.lowercase(Locale.ROOT)
        if (l.contains("pixeldrain") && !l.contains("/api/")) {
            val id = runCatching { URI(url).path.substringAfterLast('/') }.getOrNull().orEmpty()
            if (id.isNotBlank()) {
                val host = if (l.contains("pixeldrain.dev")) "https://pixeldrain.dev" else "https://pixeldrain.com"
                return "$host/api/file/$id?download"
            }
        }
        return url
    }

    private fun streamName(url: String): String {
        val h = hostOf(url) ?: return "File"
        val host = when {
            h.contains("pixeldrain") -> "PixelDrain"
            h.contains("cloudflarestorage") -> "Cloudflare R2"
            h.contains("fsl") -> "FSL"
            h.contains("mxcontent") -> "MixDrop"
            h.contains("hubcdn") -> "HubCDN"
            h.contains("hubcloud") -> "HubCloud"
            else -> h
        }
        return "$host ${if (url.contains(".mkv", true)) "MKV" else if (url.contains(".mp4", true)) "MP4" else "File"}"
    }

    private fun originOf(url: String): String? = runCatching {
        val u = URI(url)
        if (u.scheme == null || u.authority == null) null else "${u.scheme}://${u.authority}"
    }.getOrNull()

    private fun originRootOf(url: String): String? = originOf(url)?.let { "$it/" }
}
