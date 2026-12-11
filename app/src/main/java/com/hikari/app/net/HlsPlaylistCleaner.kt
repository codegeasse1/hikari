package com.hikari.app.net

import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.Response
import okhttp3.ResponseBody
import java.net.URI
import java.util.Locale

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

    fun clean(text: String, playlistUrl: String? = null): Result {
        val unchanged = Result(text, 0, 0.0)
        if (!text.trimStart().startsWith("#EXTM3U")) return unchanged
        val lines = text.lines()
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
    private const val MAX_PLAYLIST_BYTES = 8 * 1024 * 1024

    override fun intercept(chain: Interceptor.Chain): okhttp3.Response {
        val request = chain.request()
        val response = chain.proceed(request)
        if (!response.isSuccessful) return response
        val urlStr = request.url.toString()
        val ct = response.header("Content-Type")?.lowercase(Locale.ROOT).orEmpty()
        val path = urlStr.substringBefore('?').substringBefore('#').lowercase(Locale.ROOT)
        if (!ct.contains("mpegurl") && !path.endsWith(".m3u8")) return response
        val declared = response.header("Content-Length")?.toLongOrNull()
        if (declared != null && declared > MAX_PLAYLIST_BYTES) return response
        val peeked = runCatching { response.peekBody(MAX_PLAYLIST_BYTES.toLong()) }.getOrNull() ?: return response
        val text = runCatching { peeked.string() }.getOrNull() ?: return response
        val cleaned = runCatching { HlsPlaylistCleaner.clean(text, urlStr) }.getOrNull() ?: return response
        if (cleaned.removedSegments == 0 || cleaned.text == text) return response
        val mime = ct.substringBefore(';').trim().ifBlank { "application/vnd.apple.mpegurl" }
        val newBody = ResponseBody.create(mime.toMediaTypeOrNull(), cleaned.text)
        return response.newBuilder()
            .body(newBody)
            .removeHeader("Content-Length")
            .removeHeader("Content-Encoding")
            .build()
    }
}
