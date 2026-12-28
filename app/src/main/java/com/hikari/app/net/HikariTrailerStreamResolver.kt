package com.hikari.app.net

import android.net.Uri
import com.hikari.app.data.Logs
import com.hikari.app.data.StreamSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.ConnectionPool
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/** Direct playable media stream resolved for native ExoPlayer playback (trailers + YouTube links). */
data class ResolvedDirectStream(
    val sourceKey: String,
    val kind: Kind,
    val videoUrl: String,
    val audioUrl: String? = null,
    val userAgent: String = DEFAULT_STREAM_UA,
    val headers: Map<String, String> = emptyMap(),
    val label: String = "HD",
    val expiresAtMs: Long = System.currentTimeMillis() + DEFAULT_TTL_MS,
) {
    enum class Kind {
        HLS,
        DASH,
        PROGRESSIVE,
        MERGED_VIDEO_AUDIO,
    }

    fun isExpired(nowMs: Long = System.currentTimeMillis()): Boolean = nowMs >= expiresAtMs

    companion object {
        const val DEFAULT_TTL_MS = 20 * 60 * 1000L
        const val DEFAULT_STREAM_UA =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/133.0.0.0 Safari/537.36"
    }
}

/**
 * Ported from KizaKu's `TvTrailerStreamResolver` (adapted to Hikari's OkHttp + `org.json` stack).
 * Resolves direct YouTube HLS / muxed MP4 / adaptive H.264+AAC streams via:
 *  1. Multi-client YouTube InnerTube (`ANDROID_VR`, `IOS`, `TVHTML5_SIMPLY_EMBEDDED_PLAYER`, `ANDROID`)
 *  2. Piped API fallback (`pipedapi.kavin.rocks`, `pipedapi.adminforge.de`)
 *
 * Used by BOTH:
 *  - `DetailBackdropTrailerPlayer` (zero WebView Error 150/153, instant hardware decode!)
 *  - `PlayableResolver` / `YouTubePlayables` (automatic fallback when NewPipe fails!)
 */
object HikariTrailerStreamResolver {
    private const val TAG = "TrailerResolver"
    private const val INNERTUBE_PLAYER_URL = "https://www.youtube.com/youtubei/v1/player?prettyPrint=false"
    private const val NEGATIVE_CACHE_TTL_MS = 20_000L
    private const val MAX_CACHE_ENTRIES = 120
    private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    private val racePool by lazy {
        java.util.concurrent.Executors.newFixedThreadPool(6) { r ->
            Thread(r, "hikari-trailer-race").apply { isDaemon = true }
        }
    }

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .dns(DohDns)
            .connectionPool(ConnectionPool(12, 5, TimeUnit.MINUTES))
            .connectTimeout(4, TimeUnit.SECONDS)
            .readTimeout(6, TimeUnit.SECONDS)
            .writeTimeout(4, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    private data class CacheEntry(
        val stream: ResolvedDirectStream?,
        val expiresAtMs: Long,
    )

    private val streamCache = ConcurrentHashMap<String, CacheEntry>()
    private val inFlight = ConcurrentHashMap<String, CompletableDeferred<ResolvedDirectStream?>>()

    /** Drop in-memory resolved trailer URL memos. */
    fun clearMemory() {
        streamCache.clear()
    }

    private data class InnerTubeClientProfile(
        val clientName: String,
        val clientVersion: String,
        val clientIdHeader: String,
        val userAgent: String,
        val osName: String,
        val osVersion: String,
        val deviceMake: String? = null,
        val deviceModel: String? = null,
        val androidSdkVersion: Int? = null,
        val embedUrl: String? = null,
    )

    private val innerTubeProfiles = listOf(
        InnerTubeClientProfile(
            clientName = "ANDROID_VR",
            clientVersion = "1.60.19",
            clientIdHeader = "28",
            userAgent = "com.google.android.apps.youtube.vr.oculus/1.60.19 (Linux; U; Android 12L; eureka-user Build/SQ3A.220605.009.A1) gzip",
            osName = "Android",
            osVersion = "12L",
            deviceMake = "Oculus",
            deviceModel = "Quest 3",
            androidSdkVersion = 32,
        ),
        InnerTubeClientProfile(
            clientName = "IOS",
            clientVersion = "20.10.4",
            clientIdHeader = "5",
            userAgent = "com.google.ios.youtube/20.10.4 (iPhone16,2; U; CPU iOS 18_3_2 like Mac OS X;)",
            osName = "iPhone",
            osVersion = "18.3.2.22D82",
            deviceMake = "Apple",
            deviceModel = "iPhone16,2",
        ),
        InnerTubeClientProfile(
            clientName = "TVHTML5_SIMPLY_EMBEDDED_PLAYER",
            clientVersion = "2.0",
            clientIdHeader = "85",
            userAgent = "Mozilla/5.0 (SMART-TV; Linux; Tizen 6.5) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/94.0.4606.31 TV Safari/537.36",
            osName = "Tizen",
            osVersion = "6.5",
            embedUrl = "https://www.youtube.com",
        ),
        InnerTubeClientProfile(
            clientName = "ANDROID",
            clientVersion = "20.10.38",
            clientIdHeader = "3",
            userAgent = "com.google.android.youtube/20.10.38 (Linux; U; Android 14) gzip",
            osName = "Android",
            osVersion = "14",
            androidSdkVersion = 34,
        ),
    )

    private val pipedFallbackHosts = listOf(
        "https://pipedapi.kavin.rocks",
        "https://pipedapi.adminforge.de",
    )

    suspend fun resolve(rawUrlOrId: String): ResolvedDirectStream? {
        val trimmed = rawUrlOrId.trim()
        if (trimmed.isEmpty()) return null

        classifyDirectStream(trimmed)?.let { return it }

        val videoId = extractYouTubeId(trimmed) ?: return null
        val cacheKey = "yt:$videoId"
        val now = System.currentTimeMillis()

        streamCache[cacheKey]?.let { entry ->
            if (now < entry.expiresAtMs) {
                val cached = entry.stream
                if (cached == null || !cached.isExpired(now)) return cached
            } else {
                streamCache.remove(cacheKey, entry)
            }
        }

        val created = CompletableDeferred<ResolvedDirectStream?>()
        val existing = inFlight.putIfAbsent(cacheKey, created)
        if (existing != null) return existing.await()

        return try {
            val resolved = withContext(Dispatchers.IO) { resolveYouTubeStreamIo(videoId) }
            pruneCacheIfNeeded()
            val expiry = resolved?.expiresAtMs ?: (System.currentTimeMillis() + NEGATIVE_CACHE_TTL_MS)
            streamCache[cacheKey] = CacheEntry(stream = resolved, expiresAtMs = expiry)
            created.complete(resolved)
            resolved
        } catch (ce: CancellationException) {
            created.cancel(ce)
            throw ce
        } catch (t: Throwable) {
            Logs.log(TAG, "resolve error yt=$videoId: ${t.javaClass.simpleName}: ${t.message}")
            created.complete(null)
            null
        } finally {
            inFlight.remove(cacheKey, created)
        }
    }

    /** Convenience adapter for `PlayableResolver` / `YouTubePlayables` when NewPipe fails. */
    suspend fun resolveAsStreamSources(rawUrlOrId: String): List<StreamSource> {
        val resolved = resolve(rawUrlOrId) ?: return emptyList()
        if (resolved.kind == ResolvedDirectStream.Kind.MERGED_VIDEO_AUDIO) {
            // Single-URL players can't attach separate audio here; prefer HLS/progressive if returned.
            return emptyList()
        }
        val headers = LinkedHashMap<String, String>(resolved.headers)
        headers.putIfAbsent("User-Agent", resolved.userAgent)
        return listOf(
            StreamSource(
                name = "YouTube (${resolved.label})",
                url = resolved.videoUrl,
                headers = headers,
                isM3u8 = resolved.kind == ResolvedDirectStream.Kind.HLS,
                isMpd = resolved.kind == ResolvedDirectStream.Kind.DASH,
            ),
        )
    }

    fun invalidate(rawUrlOrId: String) {
        val videoId = extractYouTubeId(rawUrlOrId) ?: return
        streamCache.remove("yt:$videoId")
    }

    private fun classifyDirectStream(url: String): ResolvedDirectStream? {
        if (!url.startsWith("http://", true) && !url.startsWith("https://", true)) return null
        val low = url.lowercase()
        val host = runCatching { Uri.parse(url).host.orEmpty().lowercase() }.getOrDefault("")
        if (host.contains("youtube.com") || host.contains("youtu.be") || host.contains("youtube-nocookie.com")) {
            return null
        }
        val kind = when {
            low.contains(".m3u8") -> ResolvedDirectStream.Kind.HLS
            low.contains(".mpd") -> ResolvedDirectStream.Kind.DASH
            low.contains(".mp4") || low.contains(".mkv") || low.contains(".webm") -> ResolvedDirectStream.Kind.PROGRESSIVE
            else -> return null
        }
        return ResolvedDirectStream(sourceKey = "direct:$url", kind = kind, videoUrl = url, label = "Direct")
    }

    private fun resolveYouTubeStreamIo(videoId: String): ResolvedDirectStream? {
        // Race ALL InnerTube clients concurrently so the fastest healthy client
        // returns immediately (~400-900ms instead of 10-25s sequential retries).
        val cs = java.util.concurrent.ExecutorCompletionService<ResolvedDirectStream?>(racePool)
        val futures = innerTubeProfiles.map { profile ->
            cs.submit {
                runCatching { fetchFromInnerTube(videoId, profile) }.getOrNull()
                    ?.also { res -> Logs.log(TAG, "raced yt=$videoId won=${profile.clientName} (${res.kind})") }
            }
        }
        var best: ResolvedDirectStream? = null
        val deadline = System.currentTimeMillis() + 6_500L
        for (i in futures.indices) {
            val left = (deadline - System.currentTimeMillis()).coerceAtLeast(150L)
            val f = runCatching { cs.poll(left, TimeUnit.MILLISECONDS) }.getOrNull() ?: break
            val res = runCatching { f.get() }.getOrNull()
            if (res != null) {
                best = res
                // Prefer HLS immediately (never throttled after 5-6s by YouTube CDN).
                if (res.kind == ResolvedDirectStream.Kind.HLS) break
                // Otherwise wait up to 450ms for an HLS winner before accepting MP4/DASH.
                val graceEnd = System.currentTimeMillis() + 450L
                while (System.currentTimeMillis() < graceEnd && i + 1 < futures.size) {
                    val f2 = runCatching { cs.poll((graceEnd - System.currentTimeMillis()).coerceAtLeast(1L), TimeUnit.MILLISECONDS) }.getOrNull() ?: break
                    val r2 = runCatching { f2.get() }.getOrNull()
                    if (r2 != null && r2.kind == ResolvedDirectStream.Kind.HLS) {
                        best = r2
                        break
                    }
                }
                break
            }
        }
        futures.forEach { it.cancel(true) }
        if (best != null) return best

        // Race Piped fallback hosts in parallel if InnerTube yielded nothing.
        val pipedCs = java.util.concurrent.ExecutorCompletionService<ResolvedDirectStream?>(racePool)
        val pipedFutures = pipedFallbackHosts.map { host ->
            pipedCs.submit {
                runCatching { fetchFromPiped(videoId, host) }.getOrNull()
                    ?.also { res -> Logs.log(TAG, "resolved yt=$videoId via Piped $host (${res.kind})") }
            }
        }
        for (i in pipedFutures.indices) {
            val f = runCatching { pipedCs.poll(4_500L, TimeUnit.MILLISECONDS) }.getOrNull() ?: break
            val res = runCatching { f.get() }.getOrNull()
            if (res != null) {
                pipedFutures.forEach { it.cancel(true) }
                return res
            }
        }
        pipedFutures.forEach { it.cancel(true) }
        Logs.log(TAG, "no direct stream for yt=$videoId (all raced InnerTube + Piped failed)")
        return null
    }

    private fun fetchFromInnerTube(
        videoId: String,
        profile: InnerTubeClientProfile,
    ): ResolvedDirectStream? {
        val clientObj = JSONObject().apply {
            put("clientName", profile.clientName)
            put("clientVersion", profile.clientVersion)
            put("hl", "en")
            put("gl", "US")
            put("osName", profile.osName)
            put("osVersion", profile.osVersion)
            profile.deviceMake?.let { put("deviceMake", it) }
            profile.deviceModel?.let { put("deviceModel", it) }
            profile.androidSdkVersion?.let { put("androidSdkVersion", it) }
        }
        val ctxObj = JSONObject().apply {
            put("client", clientObj)
            profile.embedUrl?.let { embed ->
                put("thirdParty", JSONObject().put("embedUrl", embed))
            }
        }
        val payload = JSONObject().apply {
            put("videoId", videoId)
            put("contentCheckOk", true)
            put("racyCheckOk", true)
            put("context", ctxObj)
        }

        val req = Request.Builder()
            .url(INNERTUBE_PLAYER_URL)
            .header("User-Agent", profile.userAgent)
            .header("Content-Type", "application/json")
            .header("X-YouTube-Client-Name", profile.clientIdHeader)
            .header("X-YouTube-Client-Version", profile.clientVersion)
            .header("Origin", "https://www.youtube.com")
            .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
            .build()

        val bodyText = httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            resp.body?.string() ?: return null
        }

        val root = runCatching { JSONObject(bodyText) }.getOrNull() ?: return null
        val status = root.optJSONObject("playabilityStatus")?.optString("status").orEmpty()
        if (status.isNotEmpty() && status != "OK") return null
        val streamingData = root.optJSONObject("streamingData") ?: return null

        // 1. Prefer muxed progressive H.264 480p-720p (single connection, A/V built-in)
        val muxed = parseFormats(streamingData.optJSONArray("formats"))
        val bestMuxedHd = muxed
            .filter { it.height in 480..720 && it.isAvc }
            .maxByOrNull { it.height * 10_000 + it.bitrate }
        if (bestMuxedHd != null) {
            return ResolvedDirectStream(
                sourceKey = "yt:$videoId",
                kind = ResolvedDirectStream.Kind.PROGRESSIVE,
                videoUrl = bestMuxedHd.url,
                userAgent = profile.userAgent,
                label = "${bestMuxedHd.height}p",
                expiresAtMs = parseStreamExpiryMs(bestMuxedHd.url),
            )
        }

        // 2. Native HLS manifest (IOS client — adaptive, muxed A/V, instant start)
        val hlsUrl = streamingData.optString("hlsManifestUrl").takeIf { it.startsWith("http") }
        if (hlsUrl != null) {
            return ResolvedDirectStream(
                sourceKey = "yt:$videoId",
                kind = ResolvedDirectStream.Kind.HLS,
                videoUrl = hlsUrl,
                userAgent = profile.userAgent,
                label = "HLS",
                expiresAtMs = parseStreamExpiryMs(hlsUrl),
            )
        }

        // 3. Adaptive H.264 video + AAC audio for ExoPlayer MergingMediaSource
        val adaptive = parseFormats(streamingData.optJSONArray("adaptiveFormats"))
        val bestAudio = adaptive
            .filter { it.mimeType.startsWith("audio/mp4") || it.mimeType.startsWith("audio/aac") }
            .maxByOrNull { it.bitrate }
        val bestVideo = adaptive
            .filter { it.mimeType.startsWith("video/mp4") && it.isAvc && it.height in 360..720 }
            .maxByOrNull { it.height * 10_000 + it.bitrate }
        if (bestVideo != null && bestAudio != null) {
            return ResolvedDirectStream(
                sourceKey = "yt:$videoId",
                kind = ResolvedDirectStream.Kind.MERGED_VIDEO_AUDIO,
                videoUrl = bestVideo.url,
                audioUrl = bestAudio.url,
                userAgent = profile.userAgent,
                label = "${bestVideo.height}p",
                expiresAtMs = minOf(parseStreamExpiryMs(bestVideo.url), parseStreamExpiryMs(bestAudio.url)),
            )
        }

        // 4. Fallback muxed SD (itag 18 = 360p MP4 — single connection, ultra-reliable)
        val fallbackMuxed = muxed
            .filter { it.height in 240..720 }
            .maxByOrNull { it.height * 10_000 + it.bitrate }
        if (fallbackMuxed != null) {
            return ResolvedDirectStream(
                sourceKey = "yt:$videoId",
                kind = ResolvedDirectStream.Kind.PROGRESSIVE,
                videoUrl = fallbackMuxed.url,
                userAgent = profile.userAgent,
                label = "${fallbackMuxed.height}p",
                expiresAtMs = parseStreamExpiryMs(fallbackMuxed.url),
            )
        }
        return null
    }

    private fun fetchFromPiped(videoId: String, host: String): ResolvedDirectStream? {
        val req = Request.Builder()
            .url("${host.trimEnd('/')}/streams/$videoId")
            .header("User-Agent", ResolvedDirectStream.DEFAULT_STREAM_UA)
            .build()
        val bodyText = httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            resp.body?.string() ?: return null
        }
        val root = runCatching { JSONObject(bodyText) }.getOrNull() ?: return null
        val hls = root.optString("hls").takeIf { it.startsWith("http") }
        if (hls != null) {
            return ResolvedDirectStream(
                sourceKey = "yt:$videoId",
                kind = ResolvedDirectStream.Kind.HLS,
                videoUrl = hls,
                label = "Piped HLS",
                expiresAtMs = parseStreamExpiryMs(hls),
            )
        }
        val vArr = root.optJSONArray("videoStreams") ?: return null
        var bestUrl: String? = null
        var bestHeight = 0
        for (i in 0 until vArr.length()) {
            val o = vArr.optJSONObject(i) ?: continue
            if (o.optBoolean("videoOnly", true)) continue
            val u = o.optString("url")
            if (!u.startsWith("http")) continue
            val h = o.optInt("height", 0)
            if (h in 360..720 && h >= bestHeight) {
                bestHeight = h
                bestUrl = u
            }
        }
        if (bestUrl != null) {
            return ResolvedDirectStream(
                sourceKey = "yt:$videoId",
                kind = ResolvedDirectStream.Kind.PROGRESSIVE,
                videoUrl = bestUrl,
                label = "Piped ${bestHeight}p",
                expiresAtMs = parseStreamExpiryMs(bestUrl),
            )
        }
        return null
    }

    private data class FormatCandidate(
        val url: String,
        val mimeType: String,
        val height: Int,
        val bitrate: Int,
        val isAvc: Boolean,
    )

    private fun parseFormats(arr: JSONArray?): List<FormatCandidate> {
        if (arr == null) return emptyList()
        val out = ArrayList<FormatCandidate>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val u = o.optString("url")
            if (!u.startsWith("http")) continue
            val mime = o.optString("mimeType").lowercase()
            val h = o.optInt("height", 0)
            val br = o.optInt("bitrate", 0)
            val isAvc = mime.contains("avc1") || mime.startsWith("video/mp4")
            out.add(FormatCandidate(u, mime, h, br, isAvc))
        }
        return out
    }

    private fun parseStreamExpiryMs(url: String): Long {
        val m = Regex("[?&]expire=(\\d{9,12})").find(url)
        val expSec = m?.groupValues?.getOrNull(1)?.toLongOrNull()
        val now = System.currentTimeMillis()
        return if (expSec != null) {
            (expSec * 1000L - 60_000L).coerceAtLeast(now + 60_000L)
        } else {
            now + ResolvedDirectStream.DEFAULT_TTL_MS
        }
    }

    private fun pruneCacheIfNeeded() {
        if (streamCache.size <= MAX_CACHE_ENTRIES) return
        val now = System.currentTimeMillis()
        streamCache.entries.removeIf { now >= it.value.expiresAtMs }
        if (streamCache.size > MAX_CACHE_ENTRIES) {
            val iter = streamCache.keys.iterator()
            var drop = streamCache.size - MAX_CACHE_ENTRIES
            while (drop > 0 && iter.hasNext()) {
                iter.next()
                iter.remove()
                drop--
            }
        }
    }

    fun extractYouTubeId(raw: String?): String? {
        val v = raw?.trim().orEmpty()
        if (v.isEmpty()) return null
        val fromUrl = Regex("(?:v=|youtu\\.be/|embed/|shorts/)([A-Za-z0-9_-]{6,20})").find(v)?.groupValues?.get(1)
        if (fromUrl != null && v.contains("youtu", ignoreCase = true)) return fromUrl
        return v.takeIf { Regex("^[A-Za-z0-9_-]{6,20}$").matches(it) }
    }
}
