package com.hikari.app.net

import okhttp3.Interceptor
import okhttp3.MediaType
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import okio.BufferedSource
import okio.ForwardingSource
import okio.buffer
import java.net.URI
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * Removes ad breaks that free streaming hosts splice into HLS media
 * playlists. Those breaks are the "sudden black screen / ad plays mid-video"
 * users see: a run of foreign segments (other CDN, other codec/resolution,
 * often fake image-named .ts files) behind an `#EXT-X-DISCONTINUITY`.
 *
 * Conservative by design:
 *  - only VOD media playlists (live sequence numbers must stay aligned);
 *  - a segment group is an ad when it sits inside a SCTE-35 CUE-OUT..CUE-IN
 *    span, its segment URLs are obvious ad URLs, or it is short (<= 120s)
 *    and served from a different origin than the dominant content group;
 *  - never drops more than 35% of the runtime: if it would, the playlist
 *    is returned untouched.
 */
object HlsPlaylistCleaner {

    const val MAX_AD_GROUP_SECONDS = 120.0
    const val MAX_REMOVED_SHARE = 0.35

    data class Result(val text: String, val removedSegments: Int, val removedSeconds: Double)

    private val AD_URL = Regex(
        """(^|[/._-])(ads?|adv|advert|adjump|preroll|midroll|postroll|vast|vpaid|doubleclick|commercial)([/._-]|\d|$)""",
        RegexOption.IGNORE_CASE,
    )

    private sealed interface Item
    private data class Line(val text: String) : Item
    private data class Seg(
        val tags: List<String>,
        val uri: String,
        val duration: Double,
        val group: Int,
        val inCue: Boolean,
    ) : Item

    private const val CAPTURED_MANIFEST_TTL_MS = 5 * 60_000L
    private const val CAPTURED_MANIFEST_MAX = 32
    private const val CAPTURED_MANIFEST_MAX_BYTES = 512 * 1024

    private data class CapturedManifestEntry(val text: String, val atMs: Long)
    private val capturedManifests = ConcurrentHashMap<String, CapturedManifestEntry>()

    fun putCapturedManifest(url: String, rawText: String) {
        if (url.isBlank() || rawText.length > CAPTURED_MANIFEST_MAX_BYTES) return
        val unwrapped = unwrapManifestText(rawText) ?: return
        val clean = runCatching { clean(unwrapped, url).text }.getOrDefault(unwrapped)
        if (capturedManifests.size >= CAPTURED_MANIFEST_MAX) {
            val now = System.currentTimeMillis()
            capturedManifests.entries.removeIf { now - it.value.atMs > CAPTURED_MANIFEST_TTL_MS }
            if (capturedManifests.size >= CAPTURED_MANIFEST_MAX) {
                capturedManifests.keys.take(8).forEach { capturedManifests.remove(it) }
            }
        }
        capturedManifests[url.substringBefore('#')] = CapturedManifestEntry(clean, System.currentTimeMillis())
    }

    fun getCapturedManifest(url: String): String? {
        if (url.isBlank()) return null
        val key = url.substringBefore('#')
        val entry = capturedManifests[key] ?: return null
        if (System.currentTimeMillis() - entry.atMs > CAPTURED_MANIFEST_TTL_MS) {
            capturedManifests.remove(key)
            return null
        }
        return entry.text
    }

    fun clearCapturedManifests() {
        capturedManifests.clear()
    }

    /**
     * Repairs HLS manifests that servers disguise with UTF-8 BOMs, leading junk,
     * fake image headers before `#EXTM3U`, or missing `#EXTM3U` preamble.
     * Returns null when the payload is an HTML error/challenge page or not HLS.
     */
    fun unwrapManifestText(rawText: String): String? {
        if (rawText.isBlank()) return null
        val noBom = if (rawText.startsWith("\uFEFF")) rawText.substring(1) else rawText
        val probe = noBom.take(4096)
        val probeLower = probe.lowercase(Locale.ROOT)
        // Never treat an HTML error/challenge document as an HLS playlist.
        val htmlAt = listOf("<!doctype html", "<html", "<head>", "<body", "<script")
            .map { probeLower.indexOf(it) }
            .filter { it >= 0 }
            .minOrNull()
        val extIdx = probe.indexOf("#EXTM3U")
        if (extIdx >= 0) {
            if (htmlAt != null && htmlAt < extIdx) return null
            return noBom.substring(extIdx)
        }
        if (htmlAt != null) return null
        val trimmed = noBom.trimStart()
        if (trimmed.startsWith("#EXT-X-VERSION:") ||
            trimmed.startsWith("#EXT-X-TARGETDURATION:") ||
            trimmed.startsWith("#EXT-X-STREAM-INF:") ||
            trimmed.startsWith("#EXT-X-MEDIA:")
        ) {
            return "#EXTM3U\n$trimmed"
        }
        return null
    }

    /**
     * Detects fake image signatures (PNG / GIF / JPEG / BMP / RIFF-WEBP)
     * prepended to disguised MPEG-TS / fMP4 / WebM media segments and returns
     * `(bytesToSkip, normalizedMimeType)`.
     */
    fun unwrapDisguisedMedia(head: ByteArray, ctLower: String): Pair<Int, String?> {
        if (head.isEmpty()) return 0 to null
        if (head[0] == 0x47.toByte() && (head.size < 189 || head[188] == 0x47.toByte())) {
            return 0 to if (ctLower.startsWith("image/") || ctLower.startsWith("text/")) "video/mp2t" else null
        }
        if (head.size >= 3 && head[0] == 0x49.toByte() && head[1] == 0x44.toByte() && head[2] == 0x33.toByte()) {
            return 0 to if (ctLower.startsWith("image/") || ctLower.startsWith("text/")) "video/mp2t" else null
        }
        if (isMp4BoxAt(head, 0)) {
            return 0 to if (ctLower.startsWith("image/") || ctLower.startsWith("text/")) "video/mp4" else null
        }
        if (head.size >= 4 && head[0] == 0x1A.toByte() && head[1] == 0x45.toByte() &&
            head[2] == 0xDF.toByte() && head[3] == 0xA3.toByte()
        ) {
            return 0 to if (ctLower.startsWith("image/") || ctLower.startsWith("text/")) "video/webm" else null
        }
        val isFakeImg = startsWithFakeImage(head) || ctLower.startsWith("image/")
        if (!isFakeImg) return 0 to null

        val tsLimit = head.size - 189
        for (i in 1..tsLimit) {
            if (head[i] == 0x47.toByte() && head[i + 188] == 0x47.toByte()) {
                if (i + 376 >= head.size || head[i + 376] == 0x47.toByte()) {
                    return i to "video/mp2t"
                }
            }
        }
        val mp4Limit = head.size - 8
        for (i in 1..mp4Limit) {
            if (isMp4BoxAt(head, i)) {
                return i to "video/mp4"
            }
        }
        return 0 to null
    }

    private fun startsWithFakeImage(b: ByteArray): Boolean {
        if (b.size < 4) return false
        if (b[0] == 0x89.toByte() && b[1] == 0x50.toByte() && b[2] == 0x4E.toByte() && b[3] == 0x47.toByte()) return true
        if (b[0] == 0x47.toByte() && b[1] == 0x49.toByte() && b[2] == 0x46.toByte() && b[3] == 0x38.toByte()) return true
        if (b[0] == 0xFF.toByte() && b[1] == 0xD8.toByte() && b[2] == 0xFF.toByte()) return true
        if (b[0] == 0x42.toByte() && b[1] == 0x4D.toByte()) return true
        if (b[0] == 0x52.toByte() && b[1] == 0x49.toByte() && b[2] == 0x46.toByte() && b[3] == 0x46.toByte()) return true
        return false
    }

    private fun isMp4BoxAt(b: ByteArray, offset: Int): Boolean {
        if (offset < 0 || offset + 8 > b.size) return false
        val size = ((b[offset].toInt() and 0xFF) shl 24) or
            ((b[offset + 1].toInt() and 0xFF) shl 16) or
            ((b[offset + 2].toInt() and 0xFF) shl 8) or
            (b[offset + 3].toInt() and 0xFF)
        if (size < 8 || size > 64 * 1024 * 1024) return false
        val t0 = b[offset + 4].toInt().toChar()
        val t1 = b[offset + 5].toInt().toChar()
        val t2 = b[offset + 6].toInt().toChar()
        val t3 = b[offset + 7].toInt().toChar()
        val tag = "$t0$t1$t2$t3"
        return tag == "ftyp" || tag == "styp" || tag == "moof" || tag == "sidx"
    }

    fun clean(text: String, playlistUrl: String? = null): Result {
        val unwrapped = unwrapManifestText(text) ?: return Result(text, 0, 0.0)
        val unchanged = Result(unwrapped, 0, 0.0)
        val lines = unwrapped.lines()
        if (lines.any { it.startsWith("#EXT-X-STREAM-INF") }) return unchanged // master
        val vod = lines.any { it.startsWith("#EXT-X-ENDLIST") } ||
            lines.any { it.trim().equals("#EXT-X-PLAYLIST-TYPE:VOD", ignoreCase = true) }
        if (!vod) return unchanged

        // ---- parse into line items and segment blocks --------------------
        val items = ArrayList<Item>()
        var pending = ArrayList<String>()
        var pendingDuration = 0.0
        var group = 0
        var inCue = false
        for (raw in lines) {
            val line = raw.trimEnd('\r')
            when {
                line.startsWith("#EXTINF") -> {
                    pending.add(line)
                    pendingDuration = line.substringAfter(':').substringBefore(',').trim()
                        .toDoubleOrNull() ?: 0.0
                }
                line.startsWith("#EXT-X-DISCONTINUITY") && !line.startsWith("#EXT-X-DISCONTINUITY-SEQUENCE") -> {
                    if (pending.isNotEmpty()) {
                        // Mid-block discontinuity (should not happen): keep order.
                        pending.forEach { items.add(Line(it)) }
                        pending = ArrayList()
                        pendingDuration = 0.0
                    }
                    items.add(Line(line))
                    group++
                }
                line.startsWith("#EXT-X-CUE-OUT") -> {
                    inCue = true
                    if (pending.any { it.startsWith("#EXTINF") }) {
                        pending.add(line)
                    } else {
                        items.add(Line(line))
                        group++ // ad span is its own group even without a discontinuity
                    }
                }
                line.startsWith("#EXT-X-CUE-IN") -> {
                    inCue = false
                    if (pending.any { it.startsWith("#EXTINF") }) {
                        pending.add(line)
                    } else {
                        items.add(Line(line))
                        group++ // content resumes as a fresh group
                    }
                }
                line.startsWith("#") -> {
                    if (pending.any { it.startsWith("#EXTINF") }) pending.add(line) else items.add(Line(line))
                }
                line.isNotBlank() -> {
                    items.add(Seg(pending, line, pendingDuration, group, inCue))
                    pending = ArrayList()
                    pendingDuration = 0.0
                }
                else -> {
                    if (pending.any { it.startsWith("#EXTINF") }) pending.add(line) else items.add(Line(line))
                }
            }
        }
        pending.forEach { items.add(Line(it)) }

        val segs = items.filterIsInstance<Seg>()
        if (segs.isEmpty()) return unchanged
        val totalDuration = segs.sumOf { it.duration }
        if (totalDuration <= 0.0) return unchanged

        // ---- decide ad groups ---------------------------------------------
        val groups = LinkedHashMap<Int, MutableList<Seg>>()
        for (s in segs) groups.getOrPut(s.group) { ArrayList() }.add(s)
        if (groups.size < 2) return unchanged

        val dominantOrigin = dominantOrigin(segs, playlistUrl)
        val groupDurations = groups.mapValues { (_, v) -> v.sumOf { it.duration } }
        val maxGroupDuration = groupDurations.values.maxOrNull() ?: 0.0

        val adGroups = HashSet<Int>()
        var removedSeconds = 0.0
        for ((g, gsegs) in groups) {
            val dur = groupDurations[g] ?: 0.0
            if (dur >= maxGroupDuration) continue // main content group never ad
            val cueDuration = gsegs.filter { it.inCue }.sumOf { it.duration }
            val adUrlDuration = gsegs.filter { AD_URL.containsMatchIn(it.uri) }.sumOf { it.duration }
            val groupOrigin = dominantOrigin(gsegs, playlistUrl)
            val foreignShort = dur > 0.0 && dur <= MAX_AD_GROUP_SECONDS &&
                dominantOrigin != null && groupOrigin != null && groupOrigin != dominantOrigin
            val isAd = (dur > 0.0 && cueDuration > dur * 0.5) ||
                (dur > 0.0 && adUrlDuration > dur * 0.5) ||
                foreignShort
            if (isAd) {
                adGroups.add(g)
                removedSeconds += dur
            }
        }
        if (adGroups.isEmpty() || removedSeconds <= 0.0) return unchanged
        if (removedSeconds / totalDuration > MAX_REMOVED_SHARE) return unchanged

        // ---- rebuild without the ad groups ---------------------------------
        val out = ArrayList<String>()
        var removedSegments = 0
        for (item in items) {
            when (item) {
                is Line -> {
                    // Standalone cue markers belonged to dropped spans.
                    if (item.text.startsWith("#EXT-X-CUE-OUT") || item.text.startsWith("#EXT-X-CUE-IN")) continue
                    out.add(item.text)
                }
                is Seg -> {
                    if (item.group in adGroups) {
                        removedSegments++
                    } else {
                        out.addAll(item.tags)
                        out.add(item.uri)
                    }
                }
            }
        }
        // Collapse leading/consecutive DISCONTINUITY markers left by removal.
        val collapsed = ArrayList<String>(out.size)
        var seenSegment = false
        for (l in out) {
            val isUri = l.isNotBlank() && !l.startsWith("#")
            if (isUri) seenSegment = true
            if (l.startsWith("#EXT-X-DISCONTINUITY") && !l.startsWith("#EXT-X-DISCONTINUITY-SEQUENCE")) {
                if (!seenSegment) continue
                if (collapsed.lastOrNull()?.startsWith("#EXT-X-DISCONTINUITY") == true &&
                    !(collapsed.lastOrNull()?.startsWith("#EXT-X-DISCONTINUITY-SEQUENCE") ?: false)
                ) continue
            }
            collapsed.add(l)
        }
        if (removedSegments == 0) return unchanged
        return Result(collapsed.joinToString("\n") + "\n", removedSegments, removedSeconds)
    }

    private fun dominantOrigin(segs: List<Seg>, playlistUrl: String?): String? {
        val byOrigin = HashMap<String, Double>()
        for (s in segs) {
            val o = originOf(s.uri, playlistUrl) ?: continue
            byOrigin[o] = (byOrigin[o] ?: 0.0) + if (s.duration > 0.0) s.duration else 1.0
        }
        return byOrigin.maxByOrNull { it.value }?.key
    }

    private fun originOf(uri: String, playlistUrl: String?): String? {
        val abs = if (!uri.startsWith("http", ignoreCase = true) && playlistUrl != null) {
            runCatching { URI(playlistUrl).resolve(uri).toString() }.getOrNull() ?: uri
        } else uri
        val host = runCatching { URI(abs).host?.lowercase(Locale.ROOT) }.getOrNull() ?: return null
        val port = runCatching { URI(abs).port }.getOrNull() ?: -1
        return if (port > 0) "$host:$port" else host
    }
}

/**
 * Application interceptor for the player client: runs
 * [HlsPlaylistCleaner] over HLS media playlist responses so spliced ad
 * breaks never reach the extractor. Peeks (never consumes) the body and
 * passes anything unusual through untouched.
 */
object HlsAdStripInterceptor : Interceptor {
    private const val MAX_PLAYLIST_BYTES = 4 * 1024 * 1024
    private const val PEEK_SEGMENT_BYTES = 4096L

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val urlStr = request.url.toString()
        val path = urlStr.substringBefore('?').substringBefore('#').lowercase(Locale.ROOT)
        val urlLooksM3u8 = path.endsWith(".m3u8") || path.endsWith("/master.txt") ||
            urlStr.contains("m3u8-proxy", ignoreCase = true) ||
            urlStr.contains("hls-proxy", ignoreCase = true) ||
            urlStr.contains(".m3u8", ignoreCase = true)

        val response = try {
            chain.proceed(request)
        } catch (t: Throwable) {
            val cached = if (urlLooksM3u8) HlsPlaylistCleaner.getCapturedManifest(urlStr) else null
            if (cached != null) {
                return Response.Builder()
                    .request(request)
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .header("Content-Type", "application/vnd.apple.mpegurl")
                    .body(cached.toResponseBody("application/vnd.apple.mpegurl".toMediaTypeOrNull()))
                    .build()
            }
            throw t
        }

        val ct = response.header("Content-Type")?.lowercase(Locale.ROOT).orEmpty()
        if (!response.isSuccessful) {
            val cached = if (urlLooksM3u8 || ct.contains("mpegurl")) {
                HlsPlaylistCleaner.getCapturedManifest(urlStr) ?: HlsPlaylistCleaner.getCapturedManifest(response.request.url.toString())
            } else null
            if (cached != null) {
                runCatching { response.close() }
                return response.newBuilder()
                    .code(200)
                    .message("OK")
                    .header("Content-Type", "application/vnd.apple.mpegurl")
                    .removeHeader("Content-Length")
                    .removeHeader("Content-Encoding")
                    .body(cached.toResponseBody("application/vnd.apple.mpegurl".toMediaTypeOrNull()))
                    .build()
            }
            return response
        }

        val mayBeManifest = ct.contains("mpegurl") ||
            urlLooksM3u8 ||
            ((ct.contains("text/plain") || ct.contains("octet-stream") || ct.startsWith("image/") || ct.isEmpty()) &&
                (path.endsWith(".txt") || path.endsWith(".png") || path.endsWith(".jpg") || path.endsWith(".webp") || urlStr.contains("/hls/", true)))

        if (mayBeManifest) {
            val declared = response.header("Content-Length")?.toLongOrNull()
            if (declared == null || declared <= MAX_PLAYLIST_BYTES) {
                val peeked = runCatching { response.peekBody(MAX_PLAYLIST_BYTES.toLong()) }.getOrNull()
                if (peeked != null) {
                    val text = runCatching { peeked.string() }.getOrNull()
                    if (text != null) {
                        val unwrapped = HlsPlaylistCleaner.unwrapManifestText(text)
                        if (unwrapped != null) {
                            val cleaned = runCatching { HlsPlaylistCleaner.clean(unwrapped, response.request.url.toString()) }.getOrNull()
                            val effectiveText = cleaned?.text ?: unwrapped
                            if (effectiveText != text || !ct.contains("mpegurl")) {
                                val mime = ct.substringBefore(';').trim()
                                    .takeIf { it.contains("mpegurl") }
                                    ?: "application/vnd.apple.mpegurl"
                                val newBody = effectiveText.toResponseBody(mime.toMediaTypeOrNull())
                                runCatching { response.close() }
                                return response.newBuilder()
                                    .header("Content-Type", mime)
                                    .body(newBody)
                                    .removeHeader("Content-Length")
                                    .removeHeader("Content-Encoding")
                                    .build()
                            }
                            return response
                        }
                    }
                }
            }
            val cached = HlsPlaylistCleaner.getCapturedManifest(urlStr)
                ?: HlsPlaylistCleaner.getCapturedManifest(response.request.url.toString())
            if (cached != null) {
                runCatching { response.close() }
                return response.newBuilder()
                    .header("Content-Type", "application/vnd.apple.mpegurl")
                    .body(cached.toResponseBody("application/vnd.apple.mpegurl".toMediaTypeOrNull()))
                    .removeHeader("Content-Length")
                    .removeHeader("Content-Encoding")
                    .build()
            }
        }

        // Disguised segment / stream unwrapping (fake PNG/GIF/JPEG/BMP/WEBP header
        // prepended to MPEG-TS or fMP4 bytes) for ExoPlayer streams.
        val rangeReq = request.header("Range")?.trim().orEmpty()
        val isFromZero = rangeReq.isEmpty() || rangeReq.equals("bytes=0-", ignoreCase = true)
        val suspectSegment = isFromZero && (
            ct.startsWith("image/") ||
                path.endsWith(".png") || path.endsWith(".jpg") || path.endsWith(".jpeg") ||
                path.endsWith(".gif") || path.endsWith(".webp") || path.endsWith(".bmp") ||
                path.endsWith(".ts") || path.endsWith(".m4s") || path.endsWith(".js") || path.endsWith(".css") ||
                ct.contains("octet-stream")
            )
        if (suspectSegment) {
            val headBytes = runCatching { response.peekBody(PEEK_SEGMENT_BYTES).bytes() }.getOrNull()
            if (headBytes != null && headBytes.isNotEmpty()) {
                val (skip, sniffedMime) = HlsPlaylistCleaner.unwrapDisguisedMedia(headBytes, ct)
                if (skip > 0 || sniffedMime != null) {
                    val origBody = response.body ?: return response
                    val outMime = sniffedMime?.toMediaTypeOrNull() ?: origBody.contentType()
                    val origLen = origBody.contentLength()
                    val outLen = if (origLen >= 0L && skip > 0) (origLen - skip).coerceAtLeast(0L) else origLen
                    val builder = response.newBuilder()
                        .body(OffsetSkippingResponseBody(origBody, skip.toLong(), outMime, outLen))
                    if (sniffedMime != null) builder.header("Content-Type", sniffedMime)
                    if (skip > 0) {
                        builder.removeHeader("Content-Length")
                        if (outLen >= 0L) builder.header("Content-Length", outLen.toString())
                    }
                    return builder.build()
                }
            }
        }
        return response
    }

    private class OffsetSkippingResponseBody(
        private val delegate: ResponseBody,
        private val skipBytes: Long,
        private val overrideType: MediaType?,
        private val overrideLength: Long,
    ) : ResponseBody() {
        private val skippedSource: BufferedSource by lazy {
            val raw = delegate.source()
            if (skipBytes <= 0L) raw
            else object : ForwardingSource(raw) {
                private var skipped = false
                override fun read(sink: Buffer, byteCount: Long): Long {
                    if (!skipped) {
                        skipped = true
                        raw.skip(skipBytes)
                    }
                    return super.read(sink, byteCount)
                }
            }.buffer()
        }

        override fun contentType(): MediaType? = overrideType ?: delegate.contentType()
        override fun contentLength(): Long = overrideLength
        override fun source(): BufferedSource = skippedSource
        override fun close() { delegate.close() }
    }
}
