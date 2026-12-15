package com.hikari.app.web

import android.util.Base64
import com.hikari.app.data.SubtitleSource
import com.hikari.app.net.AdBlocker
import com.hikari.app.net.Http
import org.json.JSONArray
import org.json.JSONObject
import org.jsoup.Jsoup
import java.net.URI
import java.net.URLDecoder
import java.util.Locale

/**
 * Prism-derived media sniffer, classifier, family grouper, manifest variant
 * parser and deep HTML/JS extractor. Shared between WebViewActivity (live
 * browser) and Hikari's server extraction pipeline (PlayableResolver /
 * FallbackResolver / WebViewResolver).
 */
object PrismMediaExtractor {

    const val MIN_DIRECT_MEDIA_BYTES: Long = 64L * 1024L

    /** Progressive VIDEO files smaller than this are banner/pre-roll ads
     *  (300x250 creatives are a few hundred KB), never a real episode/movie
     *  file. Audio keeps the small 64 KB floor — real audio is legitimately
     *  small. Manifests (HLS/DASH) are exempt at every size. */
    const val MIN_VIDEO_MEDIA_BYTES: Long = 2_000_000L
    private const val PROBE_BYTES_CAP = 4096
    private const val MANIFEST_BYTES_CAP = 2 * 1024 * 1024

    enum class MediaKind { HLS, DASH, SMOOTH, VIDEO, AUDIO, SUBTITLE, SEGMENT }

    data class MediaItem(
        val key: String,
        val url: String,
        val kind: MediaKind,
        val mime: String? = null,
        val size: Long? = null,
        val quality: String? = null,
        val headers: Map<String, String> = emptyMap(),
        val name: String = "",
        val frameUrl: String? = null,
        /** Every other signed URL of the SAME file (same host + path, other
         *  token/expiry). File hosts (mxcontent/freefile class) rotate
         *  tokens per request, so several URLs exist for one video and only
         *  one of them is valid for the player's session. Kept here so the
         *  picker can show ONE entry while the player still tries them all. */
        val altUrls: List<String> = emptyList(),
        /** True when captured live from a real WebView request (exact
         *  Referer/Origin/Cookie/User-Agent the CDN expects). Static HTML
         *  scrapes produce thin guessed headers that get HTTP 403 on
         *  signed/tokenized file hosts, so live always wins on merge. */
        val live: Boolean = false,
        val ts: Long = System.currentTimeMillis(),
    )

    data class StreamVariant(
        val index: Int,
        val url: String,
        val width: Int? = null,
        val height: Int? = null,
        val bandwidth: Long? = null,
        val codecs: String? = null,
        val label: String,
        val isDash: Boolean = false,
    )

    data class StreamFamily(
        val key: String,
        val ordered: List<MediaItem>,
        val primary: MediaItem,
    )

    data class ExtractedBundle(
        val items: List<MediaItem>,
        val subtitles: List<SubtitleSource>,
        val iframes: List<String>,
    )

    private val HLS_MIMES = setOf(
        "application/vnd.apple.mpegurl",
        "application/x-mpegurl",
        "audio/mpegurl",
        "audio/x-mpegurl",
        "application/mpegurl",
    )
    private val DASH_MIMES = setOf("application/dash+xml")
    private val SMOOTH_MIMES = setOf("application/vnd.ms-sstr+xml")
    private val SEGMENT_MIMES = setOf("video/mp2t", "video/iso.segment", "audio/iso.segment")
    private val SUBTITLE_MIMES = setOf(
        "text/vtt",
        "application/x-subrip",
        "text/srt",
        "text/x-ssa",
        "text/x-ass",
    )
    private val GENERIC_MIMES = setOf(
        "",
        "application/octet-stream",
        "binary/octet-stream",
        "text/plain",
        "application/binary",
        "application/x-www-form-urlencoded",
    )

    private val VIDEO_EXTS = setOf(
        "MP4", "M4V", "WEBM", "MKV", "MOV", "FLV", "AVI", "OGV", "3GP", "WMV", "MPG", "MPEG",
    )
    private val AUDIO_EXTS = setOf(
        "MP3", "M4A", "AAC", "OGG", "OGA", "OPUS", "FLAC", "WAV", "WMA",
    )
    private val SUBTITLE_EXTS = setOf("VTT", "SRT", "ASS", "SSA")
    private val SEGMENT_EXTS = setOf("TS", "M4S", "M4F", "CMFV", "CMFA")

    /** Embed-page IDs dressed as files (/e/<32 hex>.mp4): the real file URL
     *  is tokenized inside the live player session; these guesses 404. */
    private val EMBED_ID_FILE_RE =
        Regex("""/e/[0-9a-f]{32}\.(mp4|m3u8|mpd|webm|mkv|mov|m4v)$""")

    /** Hosts that legitimately serve the real video even though filter lists
     *  often contain them — never ad-filtered by the engine-host check. */
    private val MEDIA_CDN_HINTS = listOf(
        "freefile", "mxcontent", "filemoon", "streamwish", "mixdrop", "mxdrop",
        "vidhide", "streamtape", "dood", "filelions", "vidsrc", "supervideo",
        "mp4upload", "upstream", "cloudflarestorage", "pixeldrain", "hubcloud",
        "storage.googleapis", "googlevideo",
    )

    private val AD_MEDIA_HINTS = listOf(
        "doubleclick.net", "googlesyndication.com", "imasdk.googleapis.com",
        "/vast.xml", "/vast/", "/vmap", "/preroll", "/midroll", "/postroll",
        "/video-ads/", "/video_ads/", "/advideo/", "/ad-video/", "/ad_video/",
        "/jwplayer-ads", "popads.net", "adsterra.com", "exoclick.com",
        "tsyndicate.com", "realsrv.com", "trafficjunky.net", "juicyads.com",
        "trafficfactory.", "ero-advertising.", "exdynsrv.", "magsrv.com",
        "/300x250", "_300x250", "/728x90", "_728x90", "/160x600", "/320x50",
        "/427x240", "/320x180", "/adserver", "/adclick", "/banners/",
        "/mediabook/", "_preview.", "/preview/", "-preview.", "videopreview",
        "thumb_video", "/teaser.",
    )

    private val HTML_PAGE_EXT_RE = Regex("""\.(php|html?|aspx?|jsp)$""", RegexOption.IGNORE_CASE)
    private val STATIC_ASSET_EXTS = setOf("JS", "CSS", "PNG", "JPG", "JPEG", "GIF", "WEBP", "SVG", "WOFF", "WOFF2", "TTF", "ICO")

    fun isHtmlPageUrl(url: String, contentType: String? = null): Boolean {
        val mime = contentType?.substringBefore(';')?.trim()?.lowercase(Locale.ROOT).orEmpty()
        if (mime.startsWith("text/html") || mime.startsWith("application/xhtml")) return true
        val lower = url.trim().lowercase(Locale.ROOT)
        if (lower.contains(".m3u8") || lower.contains(".mpd") ||
            lower.contains(".mp4") || lower.contains(".webm") || lower.contains(".mkv") ||
            lower.contains("m3u8-proxy") || lower.contains("hls-proxy")
        ) return false
        val path = (runCatching { URI(url).path }.getOrNull() ?: lower.substringBefore('?').substringBefore('#'))
            .lowercase(Locale.ROOT)
        if (HTML_PAGE_EXT_RE.containsMatchIn(path)) {
            return mime.isEmpty() || mime.startsWith("text/")
        }
        return false
    }

    fun isIgnoredMediaUrl(url: String): Boolean {
        val u = url.trim()
        if (u.isEmpty()) return true
        val lower = u.lowercase(Locale.ROOT)
        if (!lower.startsWith("http://") && !lower.startsWith("https://")) return true
        val host = runCatching { URI(u).host?.lowercase(Locale.ROOT) }.getOrNull().orEmpty()
        if (host.isEmpty()) return true
        if (host.endsWith("googlevideo.com")) return true
        val pathOnly = lower.substringBefore('?').substringBefore('#')
        if (EMBED_ID_FILE_RE.containsMatchIn(pathOnly)) return true
        return false
    }

    fun looksLikeAdMedia(url: String, pageHost: String? = null): Boolean {
        // A user-whitelisted page or host is never ad media — whitelisting a
        // site must stop the sniffer from discarding its real video.
        AdBlocker.currentEngineOrNull()?.let { eng ->
            if (eng.enabled) {
                val h = runCatching { URI(url).host?.lowercase(Locale.ROOT) }.getOrNull().orEmpty()
                if (eng.isSiteWhitelisted(pageHost) || eng.isHostWhitelisted(h)) return false
                // Ad-network hosts (blocked by the lists) serving "media"
                // are ad creatives (e.g. 300x250 banners), not the video —
                // unless the host is a known media CDN, which lists also
                // contain and whose files must stay playable.
                if (h.isNotEmpty() && eng.isHostBlacklisted(h) &&
                    MEDIA_CDN_HINTS.none { h.contains(it) }
                ) return true
            }
        }
        val lower = url.lowercase(Locale.ROOT)
        if (AD_MEDIA_HINTS.any { lower.contains(it) }) return true
        if (AdBlocker.matchesPatternUrl(url, pageHost, "media")) return true
        return false
    }

    fun fileExtension(url: String): String {
        val path = runCatching { URI(url).path }.getOrNull()
            ?: url.substringBefore('?').substringBefore('#')
        val last = path.substringAfterLast('/')
        val dot = last.lastIndexOf('.')
        if (dot <= 0 || dot == last.length - 1) return ""
        val ext = last.substring(dot + 1)
        return if (ext.length in 1..10 && ext.all { it.isLetterOrDigit() }) {
            ext.uppercase(Locale.ROOT)
        } else ""
    }

    fun filenameFromUrl(url: String): String {
        val path = runCatching { URI(url).path }.getOrNull()
            ?: url.substringBefore('?').substringBefore('#')
        val last = path.split('/').lastOrNull { it.isNotBlank() }.orEmpty()
        return runCatching { URLDecoder.decode(last, "UTF-8") }.getOrDefault(last)
    }

    fun classifyMedia(
        url: String,
        contentType: String? = null,
        resourceType: String? = null,
    ): MediaKind? {
        // RTSP live sources bypass the http-only sniffer filter: the player
        // (not the WebView) is what plays them, selected by scheme.
        val lowerUrl = url.trim().lowercase(Locale.ROOT)
        if (lowerUrl.startsWith("rtsp://") || lowerUrl.startsWith("rtsps://")) {
            return MediaKind.VIDEO
        }
        if (isIgnoredMediaUrl(url) || isHtmlPageUrl(url, contentType)) return null
        val mime = contentType?.substringBefore(';')?.trim()?.lowercase(Locale.ROOT).orEmpty()
        val ext = fileExtension(url)
        val pathLower = (runCatching { URI(url).path }.getOrNull() ?: url.substringBefore('?'))
            .lowercase(Locale.ROOT)

        if (mime in SUBTITLE_MIMES || ext in SUBTITLE_EXTS) {
            return MediaKind.SUBTITLE
        }
        if (ext in STATIC_ASSET_EXTS || mime.contains("javascript") || mime.contains("css") || mime.startsWith("image/")) {
            return null
        }
        val decodedLower = runCatching { URLDecoder.decode(url, "UTF-8") }.getOrDefault(url).lowercase(Locale.ROOT)
        val hasHlsQueryOrProxy = pathLower.contains("m3u8-proxy") ||
            pathLower.contains("hls-proxy") ||
            ((decodedLower.contains(".m3u8") || decodedLower.contains("master.txt")) &&
                (mime in GENERIC_MIMES || mime.contains("mpegurl") || mime.contains("text/")))
        if (mime in HLS_MIMES ||
            hasHlsQueryOrProxy ||
            ((ext == "M3U8" || pathLower.contains(".m3u8") || pathLower.endsWith("/master.txt") ||
                pathLower.endsWith("/playlist.m3u8")) &&
                (mime in GENERIC_MIMES || mime.contains("mpegurl") || mime.contains("text/")))
        ) {
            return MediaKind.HLS
        }
        if (mime in DASH_MIMES ||
            ((ext == "MPD" || pathLower.contains(".mpd") || decodedLower.contains(".mpd")) &&
                (mime in GENERIC_MIMES || mime.endsWith("xml")))
        ) {
            return MediaKind.DASH
        }
        if (mime in SMOOTH_MIMES || isSmoothStreamingUrl(url)) {
            return MediaKind.SMOOTH
        }
        if (mime in SEGMENT_MIMES || ext in SEGMENT_EXTS) {
            if (mime.startsWith("text/html") || mime.startsWith("image/")) return null
            return MediaKind.SEGMENT
        }
        if (mime.startsWith("video/")) return MediaKind.VIDEO
        if (mime.startsWith("audio/")) return MediaKind.AUDIO
        if (mime in GENERIC_MIMES || (resourceType == "media" && !mime.startsWith("text/"))) {
            if (ext in VIDEO_EXTS) return MediaKind.VIDEO
            if (ext in AUDIO_EXTS) return MediaKind.AUDIO
        }
        return null
    }

    /** SmoothStreaming manifest URL: .ism/.isml file, or a /manifest path
     *  under an .ism/.isml segment (a bare /manifest alone is ambiguous —
     *  HLS/DASH hosts use it too, so it never counts by itself). */
    fun isSmoothStreamingUrl(url: String): Boolean {
        val path = (runCatching { URI(url).path }.getOrNull()
            ?: url.substringBefore('?').substringBefore('#')).lowercase(Locale.ROOT)
        if (path.endsWith(".ism") || path.endsWith(".isml")) return true
        return (path.contains(".ism/") || path.contains(".isml/")) && path.endsWith("/manifest")
    }

    fun shouldProbeUrl(url: String, headers: Map<String, String>? = null): Boolean {
        if (isIgnoredMediaUrl(url)) return false
        val lower = url.lowercase(Locale.ROOT)
        val path = lower.substringBefore('?').substringBefore('#')
        val disguisedManifestHint = lower.contains("/hls/") || lower.contains("playlist") ||
            lower.contains("m3u8") || lower.contains("/manifest")
        if (!disguisedManifestHint && (path.endsWith(".js") || path.endsWith(".css") || path.endsWith(".png") ||
            path.endsWith(".jpg") || path.endsWith(".jpeg") || path.endsWith(".gif") ||
            path.endsWith(".webp") || path.endsWith(".svg") || path.endsWith(".woff") ||
            path.endsWith(".woff2") || path.endsWith(".ttf") || path.endsWith(".ico"))
        ) return false
        if (path.endsWith(".ts") || path.endsWith(".m4s") || path.endsWith(".m4f") ||
            path.endsWith(".cmfv") || path.endsWith(".cmfa") || path.endsWith(".aac") ||
            path.endsWith(".vtt") || path.endsWith(".srt")
        ) return false
        val secDest = headers?.entries
            ?.firstOrNull { it.key.equals("Sec-Fetch-Dest", true) }
            ?.value?.lowercase(Locale.ROOT).orEmpty()
        if (secDest == "image" || secDest == "style" || secDest == "script" || secDest == "font") return false
        if (secDest == "video" || secDest == "audio") return true
        val accept = headers?.entries
            ?.firstOrNull { it.key.equals("Accept", true) }
            ?.value?.lowercase(Locale.ROOT).orEmpty()
        if (accept.contains("video/") || accept.contains("audio/") ||
            accept.contains("mpegurl") || accept.contains("dash+xml") ||
            accept.contains("application/octet-stream")
        ) return true
        if (headers?.any { it.key.equals("Range", true) } == true &&
            (path.contains(".mp4") || path.contains(".m4v") || path.contains(".mkv") ||
                path.contains(".webm") || lower.contains("mime=video") || lower.contains("videoplayback"))
        ) return true
        return path.contains(".m3u8") || path.contains(".mpd") || path.endsWith(".ism") ||
            path.endsWith(".isml") || path.contains(".mp4") ||
            path.contains(".webm") || path.contains(".mkv") || path.contains(".mov") ||
            path.contains(".m4v") || path.endsWith("/master.txt") ||
            lower.contains("videoplayback") || lower.contains("/hls/") ||
            lower.contains("/dash/") || lower.contains("/manifest") ||
            lower.contains("/playlist") || lower.contains("/stream/") ||
            lower.contains("/videos/") || lower.contains("mime=video") ||
            lower.contains("mime=audio")
    }

    fun mediaKey(url: String): String {
        return runCatching {
            val u = URI(url)
            val query = u.rawQuery
            val filteredQuery = if (query.isNullOrBlank()) {
                null
            } else {
                val drop = setOf("range", "bytes", "rn", "rbuf", "bytestart", "byteend", "_")
                query.split('&')
                    .filter { part ->
                        val k = part.substringBefore('=').lowercase(Locale.ROOT)
                        k !in drop
                    }
                    .joinToString("&")
                    .ifBlank { null }
            }
            URI(
                u.scheme,
                u.rawAuthority,
                u.rawPath,
                filteredQuery,
                null,
            ).toString()
        }.getOrDefault(url.substringBefore('#'))
    }

    private val QUALITY_RE = Regex(
        """(?:^|[^0-9])(2160|1440|1080|720|540|480|360|240|144)p?(?:[^0-9]|$)""",
        RegexOption.IGNORE_CASE,
    )
    private val QUALITY_P_RE = Regex(
        """(?:^|[^0-9a-z])([1-9][0-9]{2,3})p(?:[^0-9a-z]|$)""",
        RegexOption.IGNORE_CASE,
    )
    private val UHD_RE = Regex("""(?:^|[^a-z])(4k|uhd)(?:[^a-z]|$)""", RegexOption.IGNORE_CASE)

    fun qualityFromUrl(url: String): String? {
        val decoded = runCatching { URLDecoder.decode(url, "UTF-8") }.getOrDefault(url)
        val m = QUALITY_RE.find(decoded) ?: QUALITY_P_RE.find(decoded)
        if (m != null) return "${m.groupValues[1]}p"
        if (UHD_RE.containsMatchIn(decoded)) return "2160p"
        return null
    }

    fun qualityHeight(q: String?): Int {
        if (q.isNullOrBlank()) return 0
        val m = Regex("""^(\d+)p?$""", RegexOption.IGNORE_CASE).find(q.trim()) ?: return 0
        return m.groupValues[1].toIntOrNull() ?: 0
    }

    fun mediaName(url: String, kind: MediaKind): String {
        val name = filenameFromUrl(url)
        if (name.isNotBlank()) return if (name.length > 64) name.take(61) + "…" else name
        return when (kind) {
            MediaKind.HLS -> "HLS stream"
            MediaKind.DASH -> "DASH stream"
            MediaKind.AUDIO -> "Audio"
            MediaKind.SUBTITLE -> "Subtitle"
            else -> "Video"
        }
    }

    fun humanSize(bytes: Long?): String {
        if (bytes == null || bytes <= 0L) return ""
        val units = arrayOf("B", "KB", "MB", "GB", "TB")
        var v = bytes.toDouble()
        var i = 0
        while (v >= 1024.0 && i < units.size - 1) {
            v /= 1024.0
            i++
        }
        return if (v >= 100 || i == 0) "${Math.round(v)} ${units[i]}"
        else String.format(Locale.US, "%.1f %s", v, units[i])
    }

    private val MIME_CONTAINERS = mapOf(
        "video/mp4" to "MP4",
        "video/webm" to "WEBM",
        "video/ogg" to "OGV",
        "video/quicktime" to "MOV",
        "video/x-matroska" to "MKV",
        "video/x-flv" to "FLV",
        "audio/mp4" to "M4A",
        "audio/mpeg" to "MP3",
        "audio/webm" to "WEBA",
        "audio/ogg" to "OGG",
        "audio/aac" to "AAC",
        "audio/flac" to "FLAC",
    )

    fun mediaLabel(m: MediaItem): String {
        val ext = fileExtension(m.url)
        val container = ext.ifEmpty { MIME_CONTAINERS[m.mime?.lowercase(Locale.ROOT).orEmpty()].orEmpty() }
        val kindTag = when (m.kind) {
            MediaKind.HLS -> "HLS"
            MediaKind.DASH -> "DASH"
            else -> container.ifEmpty { if (m.kind == MediaKind.AUDIO) "Audio" else "Video" }
        }
        val parts = ArrayList<String>(3)
        parts.add(m.quality ?: when (m.kind) {
            MediaKind.HLS, MediaKind.DASH, MediaKind.SMOOTH -> "Stream"
            MediaKind.AUDIO -> "Audio"
            else -> "Video"
        })
        parts.add(kindTag)
        val sz = humanSize(m.size)
        if (sz.isNotEmpty()) parts.add(sz)
        return parts.joinToString(" · ")
    }

    fun totalSize(status: Int, contentLength: String?, contentRange: String?): Long? {
        if (status == 206 && !contentRange.isNullOrBlank()) {
            val m = Regex("""/(\d+)\s*$""").find(contentRange)
            if (m != null) return m.groupValues[1].toLongOrNull()
        }
        val cl = contentLength?.trim()?.toLongOrNull()
        return if (cl != null && cl > 0L) cl else null
    }

    private val RENDITION_TAIL = Regex("""[-_. ]?(\d{3,4})(?:p|i|k)?$""", RegexOption.IGNORE_CASE)

    private fun isHeight(n: Int): Boolean = n in 120..4320 && n !in 1950..2099

    private fun nameHeight(stem: String): Pair<String, Int> {
        var core = stem
        var height = 0
        while (true) {
            val m = RENDITION_TAIL.find(core) ?: break
            val n = m.groupValues[1].toIntOrNull() ?: break
            if (!isHeight(n)) break
            if (n > height) height = n
            core = core.substring(0, core.length - m.value.length)
        }
        return core to height
    }

    fun streamHeight(m: MediaItem): Int {
        val fromMeta = qualityHeight(m.quality ?: qualityFromUrl(m.url))
        val path = runCatching { URI(m.url).path.orEmpty() }.getOrDefault("")
        val base = path.substringAfterLast('/').lowercase(Locale.ROOT)
        val dot = base.lastIndexOf('.')
        val stem = if (dot > 0) base.substring(0, dot) else base
        return maxOf(fromMeta, nameHeight(stem).second)
    }

    fun familyKeyOf(m: MediaItem): String? {
        val u = runCatching { URI(m.url) }.getOrNull() ?: return null
        val scheme = u.scheme?.lowercase(Locale.ROOT) ?: return null
        if (scheme != "http" && scheme != "https") return null
        val host = u.host?.lowercase(Locale.ROOT).orEmpty()
        val path = u.path.orEmpty()
        val dir = path.substringBeforeLast('/', "")
        if (m.kind == MediaKind.HLS || m.kind == MediaKind.DASH) {
            return "$host|$dir|manifest"
        }
        val base = path.substringAfterLast('/').lowercase(Locale.ROOT)
        val dot = base.lastIndexOf('.')
        val stem = if (dot > 0) base.substring(0, dot) else base
        val (core, h) = nameHeight(stem)
        return "$host|$dir|${m.kind}|${if (h > 0) core else stem}"
    }

    /** Groups related renditions (e.g. 1080p/720p MP4s or manifests) like Prism's popup. */
    fun groupStreams(items: List<MediaItem>): List<StreamFamily> {
        val visible = items.filter { it.kind != MediaKind.SEGMENT && it.kind != MediaKind.SUBTITLE }
        val buckets = LinkedHashMap<String, MutableList<MediaItem>>()
        for (m in visible) {
            val key = familyKeyOf(m) ?: "item|${m.key}"
            buckets.getOrPut(key) { ArrayList() }.add(m)
        }
        return buckets.entries.map { (key, list) ->
            val ordered = list.sortedWith(
                compareByDescending<MediaItem> { kindRank(it.kind) }
                    .thenByDescending { streamHeight(it) }
                    .thenByDescending { it.size ?: 0L }
                    .thenBy { it.ts }
            )
            StreamFamily(key, ordered, ordered.first())
        }.sortedWith(
            compareByDescending<StreamFamily> { kindRank(it.primary.kind) }
                .thenByDescending { streamHeight(it.primary) }
                .thenByDescending { it.primary.size ?: 0L }
        )
    }

    private fun kindRank(k: MediaKind): Int = when (k) {
        MediaKind.HLS -> 3
        MediaKind.DASH -> 3
        MediaKind.SMOOTH -> 3
        MediaKind.VIDEO -> 2
        MediaKind.AUDIO -> 1
        else -> 0
    }

    /** True when both URLs name the same file on the same host (token/query
     *  differences ignored) — used to find a freshly re-signed URL. */
    fun sameFile(a: String, b: String): Boolean = sameHostAndPath(a, b)

    private fun sameHostAndPath(a: String, b: String): Boolean {
        val ua = runCatching { URI(a) }.getOrNull() ?: return false
        val ub = runCatching { URI(b) }.getOrNull() ?: return false
        val ha = ua.host?.lowercase(Locale.ROOT).orEmpty()
        val hb = ub.host?.lowercase(Locale.ROOT).orEmpty()
        if (ha.isEmpty() || ha != hb) return false
        val pa = ua.rawPath.orEmpty()
        val pb = ub.rawPath.orEmpty()
        return pa.isNotEmpty() && pa == pb && pa != "/"
    }

    private fun headerScore(headers: Map<String, String>): Int {
        var s = headers.size
        if (headers.keys.any { it.equals("Cookie", true) }) s += 2
        if (headers.keys.any { it.equals("Referer", true) }) s += 1
        if (headers.keys.any { it.equals("Origin", true) }) s += 1
        if (headers.keys.any { it.equals("User-Agent", true) }) s += 1
        return s
    }

    fun addMedia(list: List<MediaItem>, item: MediaItem, maxItems: Int = 100): List<MediaItem> {
        if (item.kind == MediaKind.SUBTITLE) return list
        val hasManifest = list.any {
            it.kind == MediaKind.HLS || it.kind == MediaKind.DASH || it.kind == MediaKind.SMOOTH
        }
        if (item.kind == MediaKind.SEGMENT && hasManifest) return list
        // Small progressive VIDEO = ad creative, drop it (2 MB floor).
        // AUDIO keeps the 64 KB floor; HLS/DASH are exempt.
        if (item.kind == MediaKind.VIDEO && item.size != null &&
            item.size < MIN_VIDEO_MEDIA_BYTES
        ) {
            return list
        }
        if (item.kind != MediaKind.HLS && item.kind != MediaKind.DASH &&
            item.kind != MediaKind.SMOOTH && item.kind != MediaKind.VIDEO &&
            item.size != null && item.size < MIN_DIRECT_MEDIA_BYTES
        ) {
            return list
        }
        var idx = list.indexOfFirst { it.key == item.key }
        if (idx < 0) {
            // Token-variant dedupe: file hosts (mxcontent/freefile class)
            // sign every request with a fresh token, so the SAME file
            // arrives as a dozen URLs differing only in the query. Same
            // host + same path + same kind = same file: merge into the
            // existing entry (freshest live token wins) instead of
            // accumulating one dead link per sniff.
            idx = list.indexOfFirst { existing ->
                existing.kind == item.kind && sameHostAndPath(existing.url, item.url)
            }
        }
        if (idx >= 0) {
            val prev = list[idx]
            // A live capture's headers are the exact ones the player used;
            // a static scrape's are guesses. Live wins outright, and a
            // richer header set beats a thinner one — never let a scrape
            // that raced in first poison the entry with a wrong Referer.
            val mergedHeaders = when {
                item.live && !prev.live -> item.headers
                prev.live && !item.live -> prev.headers
                headerScore(item.headers) > headerScore(prev.headers) -> item.headers
                else -> prev.headers
            }
            val mergedSize = maxOf(prev.size ?: 0L, item.size ?: 0L).takeIf { it > 0L }
            val mergedQuality = if (item.live) (item.quality ?: prev.quality) else (prev.quality ?: item.quality)
            val mergedMime = prev.mime ?: item.mime
            val mergedLive = prev.live || item.live
            // Freshest token wins the URL slot (identity key stays the
            // first-seen one so dedupe references remain stable).
            val mergedUrl = if (item.live || !prev.live) item.url else prev.url
            // …and every other token of this same file is kept as a retry
            // URL inside the entry (newest first, capped), so one displayed
            // link still carries all the working candidates.
            val mergedAlts = (
                if (item.live || !prev.live) listOf(prev.url) + prev.altUrls
                else listOf(item.url) + item.altUrls + prev.altUrls
                )
                .filter { it.isNotBlank() && it != mergedUrl }
                .distinct()
                .take(8)
            if (mergedSize == prev.size && mergedHeaders == prev.headers &&
                mergedQuality == prev.quality && mergedMime == prev.mime &&
                mergedLive == prev.live && mergedUrl == prev.url && mergedAlts == prev.altUrls
            ) {
                return list
            }
            val next = list.toMutableList()
            next[idx] = prev.copy(
                url = mergedUrl,
                altUrls = mergedAlts,
                size = mergedSize,
                headers = mergedHeaders,
                quality = mergedQuality,
                mime = mergedMime,
                live = mergedLive,
            )
            return next
        }
        var next = list + item
        if (item.kind == MediaKind.HLS || item.kind == MediaKind.DASH) {
            next = next.filter { it.kind != MediaKind.SEGMENT }
        }
        if (next.size > maxItems) {
            next = next.subList(next.size - maxItems, next.size)
        }
        return next
    }

    /** Bounded safe probe: reads at most 4 KB via Range request (never calls `.bytes()`
     *  on an unbounded 200 OK video stream). */
    fun probeStreamSafe(url: String, headers: Map<String, String>): MediaItem? {
        if (isIgnoredMediaUrl(url) || isHtmlPageUrl(url, contentType)) return null
        val probeHeaders = LinkedHashMap<String, String>()
        headers.forEach { (k, v) -> if (v.isNotBlank()) probeHeaders[k] = v }
        if (!probeHeaders.keys.any { it.equals("User-Agent", true) }) {
            probeHeaders["User-Agent"] = Http.UA
        }
        probeHeaders["Range"] = "bytes=0-${PROBE_BYTES_CAP - 1}"

        // Hard 8s call timeout: the shared client's 20s/30s socket timeouts
        // kept dead/slow candidates alive for 30-45s (a coroutine
        // withTimeoutOrNull cannot interrupt a blocking socket read).
        val resp = runCatching { Http.getQuietTimed(url, probeHeaders, 8) }.getOrNull() ?: return null
        return resp.use { r ->
            if (!r.isSuccessful) return@use null
            val finalUrl = r.request.url.toString()
            val ct = r.header("Content-Type")?.substringBefore(';')?.trim()?.lowercase(Locale.ROOT).orEmpty()
            if (ct.startsWith("text/html") || ct.startsWith("image/") ||
                ct.contains("javascript") || ct.startsWith("text/css")
            ) {
                return@use null
            }
            val size = totalSize(r.code, r.header("Content-Length"), r.header("Content-Range"))
            val src = r.body?.source() ?: return@use null
            val buf = ByteArray(PROBE_BYTES_CAP)
            var read = 0
            while (read < PROBE_BYTES_CAP) {
                val n = runCatching { src.read(buf, read, PROBE_BYTES_CAP - read) }.getOrDefault(-1)
                if (n <= 0) break
                read += n
            }
            if (read <= 0) return@use null
            val headBytes = if (read == buf.size) buf else buf.copyOf(read)
            val headText = String(headBytes, Charsets.ISO_8859_1)
            val headTrim = headText.trimStart()
            val headLower = headTrim.lowercase(Locale.ROOT)

            val kind = when {
                headTrim.startsWith("#EXTM3U") || headTrim.contains("#EXT-X-") -> MediaKind.HLS
                ct in HLS_MIMES -> MediaKind.HLS
                ct in DASH_MIMES || headLower.contains("<mpd") -> MediaKind.DASH
                ct in SMOOTH_MIMES || headLower.contains("<smoothstreamingmedia") -> MediaKind.SMOOTH
                headTrim.startsWith("WEBVTT") || ct in SUBTITLE_MIMES -> MediaKind.SUBTITLE
                ct.startsWith("video/") -> MediaKind.VIDEO
                ct.startsWith("audio/") -> MediaKind.AUDIO
                looksLikeVideoContainer(headBytes) -> MediaKind.VIDEO
                looksLikeAudioContainer(headBytes) -> MediaKind.AUDIO
                else -> classifyMedia(finalUrl, ct, "media")
            } ?: return@use null

            if (kind == MediaKind.VIDEO) {
                if (size != null && size < MIN_VIDEO_MEDIA_BYTES) return@use null
            } else if (kind != MediaKind.HLS && kind != MediaKind.DASH &&
                kind != MediaKind.SMOOTH && kind != MediaKind.SUBTITLE
            ) {
                if (size != null && size < MIN_DIRECT_MEDIA_BYTES) return@use null
            }

            val cleanHeaders = LinkedHashMap<String, String>()
            headers.forEach { (k, v) -> if (v.isNotBlank()) cleanHeaders[k] = v }

            MediaItem(
                key = mediaKey(finalUrl),
                url = finalUrl,
                kind = kind,
                mime = ct.ifBlank { null },
                size = if (kind == MediaKind.HLS || kind == MediaKind.DASH || kind == MediaKind.SMOOTH) null else size,
                quality = qualityFromUrl(finalUrl),
                headers = cleanHeaders,
                name = mediaName(finalUrl, kind),
            )
        }
    }

    private fun looksLikeVideoContainer(b: ByteArray): Boolean {
        if (b.size < 12) return false
        // MP4 / ISO BMFF: [4-byte size]['ftyp'|'moov'|'mdat'|'styp']
        val box = String(b, 4, 4, Charsets.ISO_8859_1)
        if (box == "ftyp" || box == "moov" || box == "mdat" || box == "styp") return true
        // EBML (WebM / Matroska): 1A 45 DF A3
        if (b[0] == 0x1A.toByte() && b[1] == 0x45.toByte() && b[2] == 0xDF.toByte() && b[3] == 0xA3.toByte()) return true
        // FLV
        if (b[0] == 'F'.code.toByte() && b[1] == 'L'.code.toByte() && b[2] == 'V'.code.toByte()) return true
        // AVI: RIFF....AVI
        if (b[0] == 'R'.code.toByte() && b[1] == 'I'.code.toByte() && b[2] == 'F'.code.toByte() && b[3] == 'F'.code.toByte() &&
            b[8] == 'A'.code.toByte() && b[9] == 'V'.code.toByte() && b[10] == 'I'.code.toByte()
        ) return true
        // Ogg
        if (b[0] == 'O'.code.toByte() && b[1] == 'g'.code.toByte() && b[2] == 'g'.code.toByte() && b[3] == 'S'.code.toByte()) return true
        return false
    }

    private fun looksLikeAudioContainer(b: ByteArray): Boolean {
        if (b.size < 4) return false
        if (b[0] == 'I'.code.toByte() && b[1] == 'D'.code.toByte() && b[2] == '3'.code.toByte()) return true
        if (b[0] == 'f'.code.toByte() && b[1] == 'L'.code.toByte() && b[2] == 'a'.code.toByte() && b[3] == 'C'.code.toByte()) return true
        return false
    }

    /** Expands an HLS master playlist or DASH MPD into quality variants. */
    fun expandManifestVariants(item: MediaItem): List<StreamVariant> {
        if (item.kind != MediaKind.HLS && item.kind != MediaKind.DASH) return emptyList()
        val headers = LinkedHashMap<String, String>(item.headers)
        if (!headers.keys.any { it.equals("User-Agent", true) }) headers["User-Agent"] = Http.UA
        val text = runCatching {
            Http.getQuietTimed(item.url, headers, 10).use { r ->
                if (!r.isSuccessful) return@use null
                val src = r.body?.source() ?: return@use null
                val bytes = ByteArray(MANIFEST_BYTES_CAP)
                var total = 0
                while (total < MANIFEST_BYTES_CAP) {
                    val n = src.read(bytes, total, MANIFEST_BYTES_CAP - total)
                    if (n <= 0) break
                    total += n
                }
                String(bytes, 0, total, Charsets.UTF_8) to r.request.url.toString()
            }
        }.getOrNull() ?: return emptyList()

        val (body, finalUrl) = text
        return if (item.kind == MediaKind.HLS) {
            parseHlsMasterVariants(body, finalUrl)
        } else {
            parseDashVariants(body, finalUrl)
        }
    }

    fun parseHlsMasterVariants(text: String, baseUrl: String): List<StreamVariant> {
        if (!text.contains("#EXT-X-STREAM-INF")) return emptyList()
        val out = ArrayList<StreamVariant>()
        val lines = text.lines()
        val baseUri = runCatching { URI(baseUrl) }.getOrNull()
        var i = 0
        var idx = 0
        while (i < lines.size) {
            val line = lines[i].trim()
            if (line.startsWith("#EXT-X-STREAM-INF:")) {
                val attrs = line.substringAfter("#EXT-X-STREAM-INF:")
                var j = i + 1
                var uriLine: String? = null
                while (j < lines.size) {
                    val next = lines[j].trim()
                    if (next.isNotEmpty() && !next.startsWith("#")) {
                        uriLine = next
                        break
                    }
                    j++
                }
                if (uriLine != null) {
                    val resolved = runCatching {
                        baseUri?.resolve(uriLine)?.toString() ?: uriLine
                    }.getOrDefault(uriLine)
                    val resMatch = Regex("""RESOLUTION=(\d+)x(\d+)""", RegexOption.IGNORE_CASE).find(attrs)
                    val w = resMatch?.groupValues?.get(1)?.toIntOrNull()
                    val h = resMatch?.groupValues?.get(2)?.toIntOrNull()
                    val bw = Regex("""BANDWIDTH=(\d+)""", RegexOption.IGNORE_CASE).find(attrs)
                        ?.groupValues?.get(1)?.toLongOrNull()
                    val codecs = Regex("""CODECS="([^"]+)"""", RegexOption.IGNORE_CASE).find(attrs)
                        ?.groupValues?.get(1)
                    val label = buildVariantLabel(w, h, bw, "HLS")
                    out.add(
                        StreamVariant(
                            index = idx++,
                            url = resolved,
                            width = w,
                            height = h,
                            bandwidth = bw,
                            codecs = codecs,
                            label = label,
                            isDash = false,
                        )
                    )
                    i = j
                }
            }
            i++
        }
        return out.sortedWith(
            compareByDescending<StreamVariant> { shortSide(it) }
                .thenByDescending { it.bandwidth ?: 0L }
        )
    }

    fun parseDashVariants(text: String, mpdUrl: String): List<StreamVariant> {
        val out = ArrayList<StreamVariant>()
        val repRe = Regex("""<Representation\b([^>]*)>""", RegexOption.IGNORE_CASE)
        var idx = 0
        for (m in repRe.findAll(text)) {
            val attrs = m.groupValues[1]
            val mime = Regex("""mimeType=["']([^"']+)["']""", RegexOption.IGNORE_CASE).find(attrs)
                ?.groupValues?.get(1)?.lowercase(Locale.ROOT).orEmpty()
            if (mime.startsWith("audio/")) continue
            val w = Regex("""\bwidth=["'](\d+)["']""", RegexOption.IGNORE_CASE).find(attrs)
                ?.groupValues?.get(1)?.toIntOrNull()
            val h = Regex("""\bheight=["'](\d+)["']""", RegexOption.IGNORE_CASE).find(attrs)
                ?.groupValues?.get(1)?.toIntOrNull()
            if (w == null && h == null && !mime.startsWith("video/")) continue
            val bw = Regex("""\bbandwidth=["'](\d+)["']""", RegexOption.IGNORE_CASE).find(attrs)
                ?.groupValues?.get(1)?.toLongOrNull()
            val codecs = Regex("""\bcodecs=["']([^"']+)["']""", RegexOption.IGNORE_CASE).find(attrs)
                ?.groupValues?.get(1)
            val label = buildVariantLabel(w, h, bw, "DASH")
            out.add(
                StreamVariant(
                    index = idx++,
                    url = mpdUrl,
                    width = w,
                    height = h,
                    bandwidth = bw,
                    codecs = codecs,
                    label = label,
                    isDash = true,
                )
            )
        }
        return out.distinctBy { "${it.width}x${it.height}:${it.bandwidth}" }
            .sortedWith(
                compareByDescending<StreamVariant> { shortSide(it) }
                    .thenByDescending { it.bandwidth ?: 0L }
            )
    }

    private fun shortSide(v: StreamVariant): Int {
        val w = v.width
        val h = v.height
        return if (w != null && h != null) minOf(w, h) else (h ?: 0)
    }

    private fun buildVariantLabel(w: Int?, h: Int?, bw: Long?, kind: String): String {
        val side = if (w != null && h != null) minOf(w, h) else (h ?: 0)
        val q = when {
            side > 0 -> "${side}p"
            bw != null -> "${bw / 1000} kbps"
            else -> "Stream"
        }
        val extra = if (side > 0 && bw != null) " · ${bw / 1000} kbps" else ""
        return "$q · $kind$extra"
    }

    // ---- Deep HTML / Packed JS / Config / Base64 / Iframe Extractor ----

    private val PACKED_RE = Regex(
        """eval\s*\(\s*function\s*\(\s*p\s*,\s*a\s*,\s*c\s*,\s*k\s*,\s*e\s*,\s*[dr]\s*\)\s*\{[\s\S]*?return p\}\s*\(\s*(['"])([\s\S]*?)\1\s*,\s*(\d+)\s*,\s*(\d+)\s*,\s*(['"])([\s\S]*?)\5\.split\s*\(\s*['"]\|['"]\s*\)\s*(?:,\s*0\s*,\s*\{\}\s*)?\)\s*\)""",
        RegexOption.IGNORE_CASE,
    )
    private val M3U8_RE = Regex("""https?://[^\s"'<>\\]+?(?:\.m3u8|/master\.txt)[^\s"'<>\\]*""", RegexOption.IGNORE_CASE)
    private val MPD_RE = Regex("""https?://[^\s"'<>\\]+?\.mpd[^\s"'<>\\]*""", RegexOption.IGNORE_CASE)
    private val DIRECT_RE = Regex("""https?://[^\s"'<>\\]+?\.(?:mp4|m4v|webm|mkv|mov)[^\s"'<>\\]*""", RegexOption.IGNORE_CASE)
    private val QUOTED_MEDIA_RE = Regex(
        """(?:file|src|url|source|hls|hls_url|dash|video_url|stream_url|playlist_url|mp4|m3u8|mpd|hls\d?)\s*[:=]\s*["']([^"'\s<>]+?)["']""",
        RegexOption.IGNORE_CASE,
    )
    private val SUB_RE = Regex(
        """(?:file|src|url)\s*[:=]\s*["']([^"'\s<>]+\.(?:vtt|srt|ass|ssa)[^"'\s<>]*)["']""",
        RegexOption.IGNORE_CASE,
    )
    private val ATOB_RE = Regex("""atob\s*\(\s*["']([A-Za-z0-9+/=]{12,})["']\s*\)""")
    private val ALNUM62 = "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ"

    fun unpackAllPacked(input: String): String {
        val sb = StringBuilder(input)
        var count = 0
        for (m in PACKED_RE.findAll(input)) {
            if (count++ >= 12) break
            val p = m.groupValues[2]
            val radix = m.groupValues[3].toIntOrNull()?.coerceIn(2, 62) ?: 36
            val keys = m.groupValues[6].split('|')
            if (keys.isEmpty()) continue
            val unpacked = unpackOne(p, radix, keys)
            if (unpacked.isNotBlank()) {
                sb.append('\n').append(unpacked)
            }
        }
        return sb.toString()
    }

    private fun unpackOne(p: String, a: Int, k: List<String>): String {
        fun encodeBase(c: Int): String {
            val div = c / a
            val rem = c % a
            val digit = if (a <= 36) {
                if (rem > 35) (rem + 29).toChar().toString() else rem.toString(36)
            } else {
                ALNUM62.getOrElse(rem) { '0' }
            }
            return (if (div == 0) "" else encodeBase(div)) + digit
        }

        var out = p
        for (i in k.indices.reversed()) {
            val word = k[i]
            if (word.isEmpty()) continue
            val sym = encodeBase(i)
            out = out.replace(Regex("""\b""" + Regex.escape(sym) + """\b"""), Regex.escapeReplacement(word))
        }
        return out
    }

    fun normalizeEscapedText(raw: String): String {
        var text = raw.replace("\\/", "/").replace("&amp;", "&")
        text = runCatching {
            Regex("""\\u([0-9a-fA-F]{4})""").replace(text) { m ->
                val code = m.groupValues[1].toIntOrNull(16) ?: return@replace m.value
                code.toChar().toString()
            }
        }.getOrDefault(text)
        return text
    }

    fun extractFromHtml(html: String, baseUrl: String, referer: String? = null): ExtractedBundle {
        val ref = referer ?: baseUrl
        val origin = runCatching {
            val u = URI(ref)
            "${u.scheme}://${u.authority}"
        }.getOrNull()
        val defaultHeaders = buildMap {
            put("Referer", ref)
            if (!origin.isNullOrBlank()) put("Origin", origin)
            put("User-Agent", Http.UA)
        }
        val pageHost = runCatching { URI(baseUrl).host }.getOrNull()

        val normalized = normalizeEscapedText(unpackAllPacked(html))
        val textWithBase64 = StringBuilder(normalized)
        for (m in ATOB_RE.findAll(normalized)) {
            runCatching {
                val decoded = String(Base64.decode(m.groupValues[1], Base64.DEFAULT), Charsets.UTF_8)
                if (decoded.contains("http", true) || decoded.contains(".m3u8", true) ||
                    decoded.contains(".mp4", true) || decoded.contains(".mpd", true)
                ) {
                    textWithBase64.append('\n').append(normalizeEscapedText(decoded))
                }
            }
        }
        val fullText = textWithBase64.toString()

        val items = LinkedHashMap<String, MediaItem>()
        val subs = LinkedHashMap<String, SubtitleSource>()
        val iframes = LinkedHashSet<String>()

        fun addCandidate(rawUrl: String, hintKind: MediaKind? = null, hintMime: String? = null) {
            val resolved = resolveUrl(rawUrl, baseUrl) ?: return
            if (isIgnoredMediaUrl(resolved) || looksLikeAdMedia(resolved, pageHost)) return
            val kind = classifyMedia(resolved, hintMime, "media") ?: hintKind ?: return
            if (kind == MediaKind.SUBTITLE) {
                subs.putIfAbsent(resolved, SubtitleSource("Sub", resolved, headers = defaultHeaders))
                return
            }
            if (kind == MediaKind.SEGMENT) return
            val key = mediaKey(resolved)
            items.putIfAbsent(
                key,
                MediaItem(
                    key = key,
                    url = resolved,
                    kind = kind,
                    mime = hintMime,
                    quality = qualityFromUrl(resolved),
                    headers = defaultHeaders,
                    name = mediaName(resolved, kind),
                    frameUrl = baseUrl,
                ),
            )
        }

        // 1. Regex scan over unpacked + unescaped HTML/JS
        for (m in M3U8_RE.findAll(fullText)) addCandidate(m.value, MediaKind.HLS)
        for (m in MPD_RE.findAll(fullText)) addCandidate(m.value, MediaKind.DASH)
        for (m in DIRECT_RE.findAll(fullText)) addCandidate(m.value, MediaKind.VIDEO)
        for (m in QUOTED_MEDIA_RE.findAll(fullText)) {
            val cand = m.groupValues[1]
            val k = classifyMedia(resolveUrl(cand, baseUrl).orEmpty(), null, "media")
            if (k != null) addCandidate(cand, k)
        }
        for (m in SUB_RE.findAll(fullText)) {
            val u = resolveUrl(m.groupValues[1], baseUrl) ?: continue
            subs.putIfAbsent(u, SubtitleSource("Sub", u, headers = defaultHeaders))
        }

        // 2. DOM scan via Jsoup (video, source, track, data-sources, meta og:video, ld+json, iframes)
        runCatching {
            val doc = Jsoup.parse(html, baseUrl)
            doc.select("video, audio").forEach { el ->
                el.attr("src").takeIf { it.isNotBlank() }?.let { addCandidate(it, MediaKind.VIDEO) }
                el.attr("data-src").takeIf { it.isNotBlank() }?.let { addCandidate(it, MediaKind.VIDEO) }
                el.attr("data-video").takeIf { it.isNotBlank() }?.let { addCandidate(it, MediaKind.VIDEO) }
                val ds = el.attr("data-sources")
                if (ds.isNotBlank()) {
                    runCatching {
                        val arr = JSONArray(ds)
                        for (i in 0 until arr.length()) {
                            val obj = arr.optJSONObject(i) ?: continue
                            val src = obj.optString("src").ifBlank { obj.optString("file") }
                            val type = obj.optString("type").ifBlank { null }
                            if (src.isNotBlank()) addCandidate(src, MediaKind.VIDEO, type)
                        }
                    }
                }
            }
            doc.select("video source, audio source, source").forEach { s ->
                val src = s.attr("src").ifBlank { s.attr("data-src") }
                val type = s.attr("type").ifBlank { null }
                if (src.isNotBlank()) addCandidate(src, MediaKind.VIDEO, type)
            }
            doc.select("track[src]").forEach { tr ->
                val kindAttr = tr.attr("kind").lowercase(Locale.ROOT)
                if (kindAttr.isEmpty() || kindAttr == "subtitles" || kindAttr == "captions") {
                    val u = resolveUrl(tr.attr("src"), baseUrl) ?: return@forEach
                    val label = tr.attr("label").ifBlank { tr.attr("srclang") }.ifBlank { "Sub" }
                    subs.putIfAbsent(u, SubtitleSource(label, u, headers = defaultHeaders))
                }
            }
            doc.select("meta[property^=og:video], meta[name=twitter:player:stream]").forEach { meta ->
                val c = meta.attr("content")
                if (c.isNotBlank()) {
                    val u = resolveUrl(c, baseUrl) ?: return@forEach
                    val k = classifyMedia(u, null, "media")
                    if (k != null) addCandidate(u, k)
                }
            }
            doc.select("script[type=application/ld+json]").forEach { sc ->
                val rawJson = sc.data()
                if (rawJson.contains("contentUrl", true)) {
                    runCatching {
                        val j = JSONObject(rawJson)
                        val cu = j.optString("contentUrl")
                        if (cu.isNotBlank()) addCandidate(cu, MediaKind.VIDEO)
                    }
                }
            }
            doc.select("iframe[src], iframe[data-src]").forEach { fr ->
                val rawSrc = fr.attr("src").ifBlank { fr.attr("data-src") }
                val u = resolveUrl(rawSrc, baseUrl) ?: return@forEach
                if (!AdBlocker.matchesPatternUrl(u, pageHost, "subdocument") &&
                    !looksLikeAdMedia(u, pageHost)
                ) {
                    iframes.add(u)
                }
            }
        }

        return ExtractedBundle(
            items = items.values.toList(),
            subtitles = subs.values.toList(),
            iframes = iframes.toList(),
        )
    }

    fun resolveUrl(raw: String, baseUrl: String): String? {
        val clean = raw.replace("\\/", "/").replace("\\u002F", "/")
            .trim().trimEnd('"', '\'', ',', ';', ')', '}')
        if (clean.isEmpty() || clean.startsWith("blob:", true) ||
            clean.startsWith("data:", true) || clean.startsWith("javascript:", true)
        ) {
            return null
        }
        return runCatching {
            val resolved = URI(baseUrl).resolve(clean).toString()
            if (resolved.startsWith("http://", true) || resolved.startsWith("https://", true)) resolved
            else null
        }.getOrElse {
            when {
                clean.startsWith("//") -> "https:$clean"
                clean.startsWith("http://", true) || clean.startsWith("https://", true) -> clean
                else -> null
            }
        }
    }

    private val YT_ID_RE = Regex("""^[A-Za-z0-9_-]{11}$""")

    fun extractYouTubeId(url: String?): String? {
        if (url.isNullOrBlank()) return null
        val u = runCatching { URI(url) }.getOrNull() ?: return null
        val host = u.host?.lowercase(Locale.ROOT).orEmpty()
        if (host == "youtu.be" || host.endsWith(".youtu.be")) {
            val id = u.path.trim('/').substringBefore('/')
            return id.takeIf { YT_ID_RE.matches(it) }
        }
        if (host.endsWith("youtube.com") || host.endsWith("youtube-nocookie.com")) {
            val path = u.path.orEmpty()
            if (path.startsWith("/shorts/") || path.startsWith("/embed/") || path.startsWith("/live/")) {
                val id = path.trim('/').substringAfter('/').substringBefore('/')
                return id.takeIf { YT_ID_RE.matches(it) }
            }
            val query = u.rawQuery.orEmpty()
            for (part in query.split('&')) {
                val k = part.substringBefore('=')
                if (k == "v") {
                    val v = runCatching { URLDecoder.decode(part.substringAfter('=', ""), "UTF-8") }
                        .getOrDefault(part.substringAfter('=', ""))
                    if (YT_ID_RE.matches(v)) return v
                }
            }
        }
        return null
    }

    /**
     * Injected into WebView pages (document-start and document-end) to hook
     * fetch, XMLHttpRequest, HTMLMediaElement, and common web players
     * (jwplayer, video.js, hls.js, plyr, artplayer, clappr) just like Prism's
     * extension sniffer + content script.
     */
    val PRISM_SNIFFER_JS = """
        (function(){
          if(window.__hikariPrismSniffer)return;
          window.__hikariPrismSniffer=true;
          var seen=Object.create(null);
          function absUrl(u){
            try{return new URL(String(u).trim(),location.href).href;}catch(e){return '';}
          }
          function isAdElement(el){
            try{
              if(!el||!el.closest)return false;
              if(el.closest('[class*="ad-"],[class*="_ad"],[id*="ad-"],[id*="_ad"],.ads,.ad,.preroll,.vast,.adsby,.video-ad,.ad-container,.sponsor,.promo,a[target="_blank"]'))return true;
            }catch(e){}
            return false;
          }
          function isNonMediaPageUrl(u,mime){
            var m=(mime||'').toLowerCase();
            if(m.indexOf('text/html')===0||m.indexOf('application/xhtml')===0)return true;
            if(/(?:m3u8-proxy|hls-proxy)/i.test(u))return false;
            var low=(u||'').toLowerCase().split('?')[0].split('#')[0];
            if(/\.(php|html?|aspx?|jsp)$/.test(low)&&!/\.(m3u8|mpd|mp4|m4v|webm|mkv|mov)/i.test(u)&&m.indexOf('video/')!==0&&m.indexOf('mpegurl')<0)return true;
            return false;
          }
          function sendMedia(url,mime,size,headers,meta){
            try{
              var u=absUrl(url);
              if(!u||u.indexOf('http')!==0)return;
              if(u.indexOf('googlevideo.com')>=0)return;
              if(isNonMediaPageUrl(u,mime))return;
              var key=u+'|'+(mime||'');
              if(seen[key])return;
              seen[key]=true;
              if(window.HikariBridge&&window.HikariBridge.onPrismMedia){
                var m=meta||{};
                window.HikariBridge.onPrismMedia(JSON.stringify({
                  url:u,
                  mime:mime||'',
                  size:size||0,
                  vw:m.vw||0,
                  vh:m.vh||0,
                  dur:m.dur||0,
                  adEl:!!m.adEl,
                  headers:headers||{},
                  frameUrl:location.href
                }));
              }
            }catch(e){}
          }
          function sendSub(url,lang){
            try{
              var u=absUrl(url);
              if(!u||u.indexOf('http')!==0)return;
              if(window.HikariBridge&&window.HikariBridge.onPrismSubtitle){
                window.HikariBridge.onPrismSubtitle(u,lang||'Sub');
              }
            }catch(e){}
          }
          function sendIframe(url){
            try{
              var u=absUrl(url);
              if(!u||u.indexOf('http')!==0)return;
              if(window.HikariBridge&&window.HikariBridge.onPrismIframe){
                window.HikariBridge.onPrismIframe(u);
              }
            }catch(e){}
          }
          function sendManifest(url,txt){
            try{
              var u=absUrl(url);
              if(!u||u.indexOf('http')!==0||!txt||txt.length>262144)return;
              var low=txt.toLowerCase();
              var hIdx=Math.min(
                low.indexOf('<!doctype')>=0?low.indexOf('<!doctype'):999999,
                low.indexOf('<html')>=0?low.indexOf('<html'):999999
              );
              var mIdx=txt.indexOf('#EXTM3U');
              if(mIdx<0||mIdx>4096||(hIdx<mIdx))return;
              if(window.HikariBridge&&window.HikariBridge.onPrismManifest){
                window.HikariBridge.onPrismManifest(u,txt.slice(mIdx));
              }
            }catch(e){}
          }
          function looksMediaText(url,ct,text){
            var u=(url||'').toLowerCase();
            var c=(ct||'').toLowerCase();
            if(c.indexOf('mpegurl')>=0||c.indexOf('dash+xml')>=0||c.indexOf('video/')===0||c.indexOf('audio/')===0)return true;
            if(/\.(m3u8|mpd|mp4|m4v|webm|mkv|mov)(\?|#|$)/i.test(u))return true;
            if(/(?:m3u8-proxy|hls-proxy|[?&](?:url|src|file)=[^&#]+\.(?:m3u8|mpd|mp4))/i.test(u)&&!/\.(js|css|html?|png|jpe?g|webp|svg)(\?|#|$)/i.test(u))return true;
            if(text){
              var t=text.trim().slice(0,512);
              var tLow=t.toLowerCase();
              if(tLow.indexOf('<html')<0&&tLow.indexOf('<!doctype')<0){
                if(t.indexOf('#EXTM3U')>=0||t.indexOf('#EXT-X-STREAM-INF:')>=0||t.indexOf('#EXT-X-TARGETDURATION:')>=0||t.indexOf('<MPD')>=0||t.indexOf('<mpd')>=0)return true;
              }
            }
            return false;
          }
          function walkApiJson(node,baseUrl,depth){
            if(!node||depth>5)return;
            if(Array.isArray(node)){
              for(var i=0;i<Math.min(node.length,40);i++)walkApiJson(node[i],baseUrl,depth+1);
              return;
            }
            if(typeof node!=='object')return;
            var u=node.url||node.file||node.src||node.hls||node.stream||'';
            if(typeof u==='string'&&u.length>6){
              var low=u.toLowerCase();
              var k=(node.kind||node.type||'').toLowerCase();
              if(k==='captions'||k==='subtitles'||/\.(vtt|srt|ass)(\?|$)/i.test(low)){
                sendSub(u,node.label||node.lang||'Sub');
              }else if(node.isM3U8===true||node.isM3u8===true||k==='hls'||
                       /\.(m3u8|mpd|mp4|webm|mkv|mov)(\?|#|$)/i.test(low)||
                       low.indexOf('m3u8-proxy')>=0||low.indexOf('hls-proxy')>=0){
                var resolved=u;
                try{resolved=new URL(u,baseUrl||location.href).href;}catch(e){}
                var mimeHint=(node.isM3U8||k==='hls'||low.indexOf('.m3u8')>=0||low.indexOf('m3u8-proxy')>=0)?'application/vnd.apple.mpegurl':(node.type||'');
                sendMedia(resolved,mimeHint,0,{Referer:baseUrl||location.href});
              }
            }
            var keys=Object.keys(node);
            for(var j=0;j<keys.length;j++){
              var val=node[keys[j]];
              if(val&&typeof val==='object')walkApiJson(val,baseUrl,depth+1);
            }
          }
          function scanTextForUrls(text,baseUrl){
            if(!text||text.length>350000)return;
            try{
              var tTrim=text.trim();
              if(tTrim&&(tTrim[0]==='{'||tTrim[0]==='[')){
                try{walkApiJson(JSON.parse(tTrim),baseUrl,0);}catch(e){}
              }
              var clean=text.replace(/\\\//g,'/').replace(/\\u002F/gi,'/');
              var re=/https?:\/\/[^\s"'<>\\]+?\.(?:m3u8|mpd|mp4|webm|mkv|mov)(?:[^\s"'<>\\]*)/gi;
              var m;
              while((m=re.exec(clean))!==null){sendMedia(m[0],'',0,{Referer:baseUrl||location.href});}
              var pre=/(?:https?:\/\/[^\s"'<>\\]+|\/)[^\s"'<>\\]*?(?:m3u8-proxy|hls-proxy)[^\s"'<>\\]*/gi;
              while((m=pre.exec(clean))!==null){
                try{sendMedia(new URL(m[0],baseUrl||location.href).href,'application/vnd.apple.mpegurl',0,{Referer:baseUrl||location.href});}catch(e){}
              }
              var sre=/https?:\/\/[^\s"'<>\\]+?\.(?:vtt|srt)(?:[^\s"'<>\\]*)/gi;
              while((m=sre.exec(clean))!==null){sendSub(m[0],'Sub');}
            }catch(e){}
          }
          function checkChunkBytes(u,ct,cl,bytes){
            if(!bytes||bytes.length<4)return;
            var s='';
            var n=Math.min(bytes.length,512);
            for(var i=0;i<n;i++)s+=String.fromCharCode(bytes[i]);
            var trim=s.trim();
            var tLow=trim.toLowerCase();
            if(tLow.indexOf('<html')<0&&tLow.indexOf('<!doctype')<0&&
               (trim.indexOf('#EXTM3U')>=0||trim.indexOf('#EXT-X-')>=0)){
              sendMedia(u,ct||'application/vnd.apple.mpegurl',cl,{Referer:location.href,Origin:location.origin});
              return;
            }
            if(trim.indexOf('<MPD')>=0||trim.indexOf('<mpd')>=0){
              sendMedia(u,ct||'application/dash+xml',cl,{Referer:location.href,Origin:location.origin});
              return;
            }
            if(bytes.length>=12){
              var box=String.fromCharCode(bytes[4],bytes[5],bytes[6],bytes[7]);
              if(box==='ftyp'&&(!cl||cl>=2000000)){
                sendMedia(u,ct||'video/mp4',cl,{Referer:location.href,Origin:location.origin});
                return;
              }
              if(bytes[0]===0x1A&&bytes[1]===0x45&&bytes[2]===0xDF&&bytes[3]===0xA3&&(!cl||cl>=2000000)){
                sendMedia(u,ct||'video/webm',cl,{Referer:location.href,Origin:location.origin});
                return;
              }
            }
          }
          try{
            var origFetch=window.fetch;
            if(origFetch){
              window.fetch=function(input,init){
                var reqUrl=(typeof input==='string')?input:(input&&input.url?input.url:'');
                var p=origFetch.apply(this,arguments);
                p.then(function(res){
                  try{
                    var u=res.url||reqUrl;
                    var ct=(res.headers&&res.headers.get('content-type')||'').toLowerCase();
                    var cl=parseInt((res.headers&&res.headers.get('content-length'))||'0',10)||0;
                    if(looksMediaText(u,ct,'')){
                      sendMedia(u,ct,cl,{Referer:location.href,Origin:location.origin});
                      if(ct.indexOf('mpegurl')>=0||ct.indexOf('text/')>=0||/\.m3u8|master\.txt/i.test(u)){
                        res.clone().text().then(function(txt){sendManifest(u,txt);}).catch(function(){});
                      }
                    }else if(ct.indexOf('json')>=0||ct.indexOf('text/plain')>=0||ct.indexOf('mpegurl')>=0){
                      res.clone().text().then(function(txt){
                        if(looksMediaText(u,ct,txt)){
                          sendMedia(u,ct,cl,{Referer:location.href,Origin:location.origin});
                          sendManifest(u,txt);
                        }
                        else if(txt&&(txt.indexOf('.m3u8')>=0||txt.indexOf('.mpd')>=0||txt.indexOf('.mp4')>=0||
                                txt.indexOf('m3u8-proxy')>=0||txt.indexOf('hls-proxy')>=0||
                                txt.indexOf('"sources"')>=0||txt.indexOf('"streams"')>=0||txt.indexOf('"hls"')>=0)){
                          scanTextForUrls(txt,u);
                        }
                      }).catch(function(){});
                    }else if(res.body&&res.body.getReader&&ct.indexOf('html')<0&&ct.indexOf('image/')<0&&ct.indexOf('javascript')<0&&ct.indexOf('css')<0&&ct.indexOf('font')<0){
                      var cloned=res.clone();
                      if(cloned.body&&cloned.body.getReader){
                        var reader=cloned.body.getReader();
                        reader.read().then(function(r){
                          try{reader.cancel();}catch(e){}
                          if(r&&r.value&&r.value.length)checkChunkBytes(u,ct,cl,r.value);
                        }).catch(function(){try{reader.cancel();}catch(e){}});
                      }
                    }
                  }catch(e){}
                }).catch(function(){});
                return p;
              };
            }
          }catch(e){}
          try{
            var origOpen=XMLHttpRequest.prototype.open;
            var origSend=XMLHttpRequest.prototype.send;
            var origSetHdr=XMLHttpRequest.prototype.setRequestHeader;
            XMLHttpRequest.prototype.open=function(method,url){
              this.__hkUrl=url;
              this.__hkHdrs={Referer:location.href,Origin:location.origin};
              return origOpen.apply(this,arguments);
            };
            XMLHttpRequest.prototype.setRequestHeader=function(k,v){
              try{if(this.__hkHdrs&&k&&v)this.__hkHdrs[k]=v;}catch(e){}
              return origSetHdr.apply(this,arguments);
            };
            XMLHttpRequest.prototype.send=function(){
              var xhr=this;
              xhr.addEventListener('load',function(){
                try{
                  var u=xhr.responseURL||xhr.__hkUrl||'';
                  var ct=xhr.getResponseHeader('content-type')||'';
                  var cl=parseInt(xhr.getResponseHeader('content-length')||'0',10)||0;
                  if(xhr.responseType==='arraybuffer'&&xhr.response){
                    var ab=new Uint8Array(xhr.response.slice(0,512));
                    checkChunkBytes(u,ct,cl||xhr.response.byteLength||0,ab);
                  }else{
                    var txt=(!xhr.responseType||xhr.responseType==='text')?(xhr.responseText||''):'';
                    if(looksMediaText(u,ct,txt)){
                      sendMedia(u,ct,cl,xhr.__hkHdrs||{Referer:location.href});
                      sendManifest(u,txt);
                    }else if(txt&&(txt.indexOf('.m3u8')>=0||txt.indexOf('.mpd')>=0||txt.indexOf('.mp4')>=0||
                             txt.indexOf('m3u8-proxy')>=0||txt.indexOf('hls-proxy')>=0||
                             txt.indexOf('"sources"')>=0||txt.indexOf('"streams"')>=0||txt.indexOf('"hls"')>=0)){
                      scanTextForUrls(txt,u);
                    }
                  }
                }catch(e){}
              });
              return origSend.apply(this,arguments);
            };
          }catch(e){}
          try{
            var proto=window.HTMLMediaElement&&HTMLMediaElement.prototype;
            if(proto){
              var desc=Object.getOwnPropertyDescriptor(proto,'src');
              if(desc&&desc.set){
                Object.defineProperty(proto,'src',{
                  configurable:true,
                  get:desc.get,
                  set:function(val){
                    if(val&&String(val).indexOf('blob:')!==0){
                      sendMedia(val,'',0,{Referer:location.href},{
                        vw:this.videoWidth||0,vh:this.videoHeight||0,
                        dur:(isFinite(this.duration)?this.duration:0),adEl:isAdElement(this)
                      });
                    }
                    return desc.set.call(this,val);
                  }
                });
              }
              var origSetAttr=Element.prototype.setAttribute;
              Element.prototype.setAttribute=function(k,v){
                try{
                  if((this.tagName==='VIDEO'||this.tagName==='AUDIO'||this.tagName==='SOURCE')&&
                     (k==='src'||k==='data-src')&&v&&String(v).indexOf('blob:')!==0){
                    sendMedia(v,this.getAttribute('type')||'',0,{Referer:location.href},{adEl:isAdElement(this)});
                  }
                }catch(e){}
                return origSetAttr.apply(this,arguments);
              };
            }
          }catch(e){}
          function scanDom(){
            if(document.hidden&&!window.__hikariHeadless)return;
            try{
              var vids=document.querySelectorAll('video,audio');
              for(var i=0;i<vids.length;i++){
                var v=vids[i];
                var adEl=isAdElement(v);
                var vm={vw:v.videoWidth||0,vh:v.videoHeight||0,dur:(isFinite(v.duration)?v.duration:0),adEl:adEl};
                var s=v.currentSrc||v.src||v.getAttribute('src')||v.getAttribute('data-src')||v.getAttribute('data-video')||'';
                if(s&&s.indexOf('blob:')!==0)sendMedia(s,'',0,{Referer:location.href},vm);
                var ds=v.getAttribute('data-sources');
                if(ds){
                  try{
                    var arr=JSON.parse(ds);
                    if(Array.isArray(arr))arr.forEach(function(o){
                      if(o&&(o.src||o.file))sendMedia(o.src||o.file,o.type||'',0,{Referer:location.href},vm);
                    });
                  }catch(e){}
                }
              }
              var srcs=document.querySelectorAll('video source,audio source,source');
              for(var i=0;i<srcs.length;i++){
                var el=srcs[i];
                var u=el.src||el.getAttribute('src')||el.getAttribute('data-src')||'';
                if(u&&u.indexOf('blob:')!==0)sendMedia(u,el.type||'',0,{Referer:location.href},{adEl:isAdElement(el)});
              }
              var tracks=document.querySelectorAll('track[src]');
              for(var i=0;i<tracks.length;i++){
                var t=tracks[i];
                if(!t.kind||t.kind==='subtitles'||t.kind==='captions'){
                  sendSub(t.src||t.getAttribute('src'),t.label||t.srclang||'Sub');
                }
              }
              var metas=document.querySelectorAll('meta[property^="og:video"],meta[name="twitter:player:stream"]');
              for(var i=0;i<metas.length;i++){
                var c=metas[i].getAttribute('content')||'';
                if(c&&/\.(m3u8|mpd|mp4|webm)/i.test(c))sendMedia(c,'',0,{Referer:location.href});
              }
              var iframes=document.querySelectorAll('iframe[src],iframe[data-src],iframe[data-lazy-src],iframe[data-url]');
              for(var i=0;i<iframes.length;i++){
                var fu=iframes[i].src||iframes[i].getAttribute('data-src')||iframes[i].getAttribute('data-lazy-src')||iframes[i].getAttribute('data-url')||'';
                try{if(fu)fu=new URL(fu,location.href).href;}catch(e){}
                if(fu&&fu.indexOf('http')===0)sendIframe(fu);
              }
              var scripts=document.querySelectorAll('script');
              for(var i=0;i<scripts.length;i++){
                var rawTxt=scripts[i].textContent||'';
                if(!rawTxt||rawTxt.length>220000)continue;
                if(rawTxt.indexOf('.m3u8')>=0||rawTxt.indexOf('.mp4')>=0||rawTxt.indexOf('.mpd')>=0){
                  var cleanTxt=rawTxt.replace(/\\\//g,'/').replace(/\\u002F/gi,'/');
                  var matches=cleanTxt.match(/https?:\/\/[^"'\s<>\\]+\.(?:m3u8|mpd|mp4|webm|mov)(?:\?[^"'\s<>\\]*)?/gi);
                  if(matches){
                    for(var m=0;m<Math.min(matches.length,16);m++){
                      sendMedia(matches[m],'',0,{Referer:location.href});
                    }
                  }
                }
              }
              if(typeof window.jwplayer==='function'){
                try{
                  var jw=window.jwplayer();
                  var pl=jw&&jw.getPlaylist&&jw.getPlaylist();
                  if(Array.isArray(pl))pl.forEach(function(item){
                    (item.sources||[]).forEach(function(src){
                      if(src&&src.file)sendMedia(src.file,src.type||'',0,{Referer:location.href});
                    });
                    if(item&&item.file)sendMedia(item.file,'',0,{Referer:location.href});
                    (item.tracks||[]).forEach(function(tr){
                      if(tr&&tr.file&&/\.(vtt|srt)/i.test(tr.file))sendSub(tr.file,tr.label||'Sub');
                    });
                  });
                }catch(e){}
              }
              if(window.videojs&&typeof window.videojs.getPlayers==='function'){
                try{
                  var pls=window.videojs.getPlayers()||{};
                  Object.keys(pls).forEach(function(k){
                    var p=pls[k];
                    if(p&&typeof p.currentSrc==='function'){
                      var cs=p.currentSrc();
                      if(cs&&cs.indexOf('blob:')!==0)sendMedia(cs,'',0,{Referer:location.href});
                    }
                  });
                }catch(e){}
              }
              try{
                if(window.art&&window.art.url)sendMedia(window.art.url,'',0,{Referer:location.href});
                if(window.plyr&&window.plyr.source)sendMedia(window.plyr.source,'',0,{Referer:location.href});
              }catch(e){}
            }catch(e){}
          }
          window.__hikariPrismScan=scanDom;
          setTimeout(scanDom,800);
          setTimeout(scanDom,2200);
          setInterval(scanDom,2500);
          if(document.readyState==='loading'){
            document.addEventListener('DOMContentLoaded',scanDom);
          }else{
            scanDom();
          }
        })();
    """.trimIndent()
}
