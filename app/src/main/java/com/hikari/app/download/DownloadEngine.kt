package com.hikari.app.download

import android.content.ContentValues
import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.media.MediaScannerConnection
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.hikari.app.data.Logs
import com.hikari.app.net.Http
import com.hikari.app.net.PlayerHttp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.nio.ByteBuffer
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

/** Thrown when the user pauses/cancels — the partially downloaded work dir is
 *  left intact so a later resume can continue it. */
class DownloadCancelledException : IOException("Download cancelled")

/** The host is throttling parallel connections (429/503): step the part
 *  count down instead of failing. */
private class ThrottledException : IOException("throttled")

/** The host ignored the Range request: the split is impossible, fall back
 *  to the single stream. */
private class RangeUnsupportedException : IOException("range unsupported")

data class DlProgress(
    val doneBytes: Long,
    val totalBytes: Long,
    val durationMs: Long,
    val doneDurationMs: Long,
)

data class DlResult(
    /** On-disk path used for in-app offline playback (null for EXPORT-only). */
    val localPath: String?,
    /** Where an exported copy landed (content:// URI on API 29+, else a path). */
    val savedUri: String?,
)

object DownloadEngine {

    private const val BUFFER = 1 shl 16
    private const val MAX_MEM_SEGMENT = 96L * 1024 * 1024

    private const val SEGMENT_CONCURRENCY = 8

    /** First-contact part count for multi-connection direct downloads (1DM
     *  parity): stepped down per host on throttle signals, remembered after,
     *  so a strong host + fast line runs at the ceiling and a strict host
     *  still runs at the fastest IT allows. */
    private const val MULTI_START_PARTS = 16

    /** Smallest a part may be (a 10 MB file splits into 5, not 16 slivers). */
    private const val PART_MIN_BYTES = 2L * 1024 * 1024

    private const val PART_BUFFER = 1 shl 18

    /** Last-good part count per host (see MULTI_START_PARTS). */
    private val hostParts = ConcurrentHashMap<String, Int>()

    /** Segment fetches are retried this many times (rate-limit aware backoff,
     *  honoring Retry-After) so a transient 5xx/429 on one of the parallel
     *  connections never kills the whole download. */
    private const val SEGMENT_RETRIES = 5

    /** The reference player's UA — the player's own last-resort pass: some
     *  stream CDNs serve the reference app and refuse a browser UA. */
    private const val REFERENCE_UA = "ExoPlayerLib/1.7.1"

    suspend fun run(
        ctx: Context,
        task: DownloadTask,
        workDir: File,
        onProgress: suspend (DlProgress) -> Unit,
        onConverting: suspend () -> Unit = {},
        isCancelled: () -> Boolean,
    ): DlResult = withContext(Dispatchers.IO) {
        if (!task.resumePartial) runCatching { workDir.deleteRecursively() }
        workDir.mkdirs()
        val ua = task.headers["User-Agent"]?.takeIf { it.isNotBlank() } ?: Http.UA
        val headers = task.headers
        val isHls = task.isM3u8 || task.url.substringBefore('?').lowercase().contains(".m3u8")

        if (isHls) {
            val res = downloadHls(
                masterUrl = task.url,
                headers = headers,
                ua = ua,
                workDir = workDir,
                reporter = Reporter(onProgress),
                preferredHeight = task.preferredHeight,
                preferredBandwidth = task.preferredBandwidth,
                preferredAudio = task.preferredAudio,
                isCancelled = isCancelled,
            )
            if (task.kind == DownloadKind.EXPORT) {
                onConverting()
                val saved = exportHls(ctx, task, workDir, res)
                runCatching { workDir.deleteRecursively() }
                DlResult(null, saved)
            } else {
                DlResult(res.entry.absolutePath, null)
            }
        } else {
            val file = downloadDirect(task, headers, ua, workDir, Reporter(onProgress), isCancelled)
            if (task.kind == DownloadKind.EXPORT) {
                onConverting()
                val name = task.episodeStem() + "." + file.extension.ifBlank { "mp4" }
                val saved = writeToDownloads(ctx, file, name, mimeForName(name), task.titleFolder())
                runCatching { workDir.deleteRecursively() }
                DlResult(null, saved)
            } else {
                DlResult(file.absolutePath, null)
            }
        }
    }

    suspend fun hlsQualities(url: String, headers: Map<String, String>): List<Pair<Int, Long>> {
        if (url.isBlank()) return emptyList()
        val ua = headers["User-Agent"]?.takeIf { it.isNotBlank() } ?: Http.UA
        return runCatching {
            val (text, finalUrl) = fetchText(url, headers, ua)
            val top = parsePlaylist(text, finalUrl)
            top.variants
                .map { v -> (v.height.coerceAtLeast(0)) to v.bandwidth }
                .distinct()
                .sortedByDescending { (h, bw) -> if (h > 0) h.toLong() else bw }
        }.getOrDefault(emptyList())
    }

    suspend fun hlsAudios(url: String, headers: Map<String, String>): List<String> {
        if (url.isBlank()) return emptyList()
        val ua = headers["User-Agent"]?.takeIf { it.isNotBlank() } ?: Http.UA
        return runCatching {
            val (text, finalUrl) = fetchText(url, headers, ua)
            val top = parsePlaylist(text, finalUrl)
            top.audios.map { it.name.trim() }.filter { it.isNotBlank() }.distinct()
        }.getOrDefault(emptyList())
    }

    private class Reporter(private val onProgress: suspend (DlProgress) -> Unit) {
        private val lock = Any()
        private var vBytes = 0L
        private var vTotal = -1L
        private var vDurMs = 0L
        private var vTotalDurMs = 0L
        private var aBytes = 0L
        private var aTotal = -1L
        private var aDurMs = 0L
        private var aTotalDurMs = 0L
        private var hasAudio = false

        /** Byte callbacks fire every 64 KiB and from several workers at once;
         *  without this the UI (and the DataStore-backed task list) would be
         *  rewritten hundreds of times per segment. 4 updates/second is plenty
         *  for a progress bar. */
        private var lastEmit = 0L

        fun expectVideoDuration(ms: Long) {
            if (ms <= 0L) return
            synchronized(lock) { if (ms > vTotalDurMs) vTotalDurMs = ms }
        }

        fun expectAudioDuration(ms: Long) {
            if (ms <= 0L) return
            synchronized(lock) {
                hasAudio = true
                aTotalDurMs = ms
            }
        }

        suspend fun video(bytes: Long, total: Long, durMs: Long, totalDurMs: Long) {
            val snap = synchronized(lock) {
                if (bytes > vBytes) vBytes = bytes
                if (total > 0L) vTotal = total
                if (durMs > vDurMs) vDurMs = durMs
                if (totalDurMs > 0L) vTotalDurMs = totalDurMs
                snapshot()
            }
            if (snap != null) onProgress(snap)
        }

        suspend fun audio(bytes: Long, total: Long, durMs: Long, totalDurMs: Long) {
            val snap = synchronized(lock) {
                hasAudio = true
                if (bytes > aBytes) aBytes = bytes
                if (total > 0L) aTotal = total
                if (durMs > aDurMs) aDurMs = durMs
                if (totalDurMs > 0L) aTotalDurMs = totalDurMs
                snapshot()
            }
            if (snap != null) onProgress(snap)
        }

        /** The progress reading, or null when this call falls inside the emit
         *  throttle window. Must be called while holding [lock]. */
        private fun snapshot(): DlProgress? {
            val now = System.currentTimeMillis()
            if (now - lastEmit < 250L) return null
            lastEmit = now
            val done = vBytes + aBytes
            val total = when {
                hasAudio && aTotal > 0 -> vTotal + aTotal
                hasAudio -> -1L
                else -> vTotal
            }
            return DlProgress(done, total, vTotalDurMs + aTotalDurMs, vDurMs + aDurMs)
        }
    }

    // ------------------------------------------------------------------ HLS --

    private class Rendition(
        val playlistName: String,
        val durationMs: Long,
        val fmp4: Boolean,
        val parts: List<File>,
    )

    private class HlsResult(
        val entry: File,
        val videoParts: List<File>,
        val audioParts: List<File>,
        val initPart: File?,
        val audioInitPart: File?,
        val fmp4: Boolean,
        val durationMs: Long,
    )

    private suspend fun downloadHls(
        masterUrl: String,
        headers: Map<String, String>,
        ua: String,
        workDir: File,
        reporter: Reporter,
        preferredHeight: Int,
        preferredBandwidth: Long,
        preferredAudio: String = "",
        isCancelled: () -> Boolean,
    ): HlsResult {
        val (text, finalUrl) = fetchText(masterUrl, headers, ua)
        if (looksLikeWebPage(text)) throw IOException("Server returned a web page, not a stream")
        val top = parsePlaylist(text, finalUrl)

        val videoUrl: String
        var audioUrl: String? = null
        if (top.isMaster) {
            val variants = top.variants.ifEmpty { throw IOException("HLS master has no variants") }
            val best = pickVariant(variants, preferredHeight, preferredBandwidth)
            videoUrl = best.url
            best.audioGroup
                ?.let { g -> top.audios.filter { it.group == g } }
                ?.let { cands ->
                    if (preferredAudio.isNotBlank()) {
                        cands.firstOrNull { it.name.equals(preferredAudio, ignoreCase = true) }
                            ?: cands.firstOrNull { it.name.contains("multi", ignoreCase = true) }
                            ?: cands.firstOrNull { it.name.contains("english", ignoreCase = true) }
                            ?: cands.firstOrNull()
                    } else cands.firstOrNull()
                }
                ?.let { audioUrl = it.url }
        } else {
            videoUrl = finalUrl
        }

        // Learn both renditions' lengths up front (two tiny playlist fetches)
        // so the task-wide progress reading is monotonic from the first byte.
        peekDurationMs(videoUrl, headers, ua)
            .takeIf { it > 0L }
            ?.let { reporter.expectVideoDuration(it) }
        val expectedAudioDurMs = if (audioUrl != null) peekDurationMs(audioUrl, headers, ua) else 0L
        if (expectedAudioDurMs > 0L) reporter.expectAudioDuration(expectedAudioDurMs)

        if (isCancelled()) throw DownloadCancelledException()
        val (video, audio) = coroutineScope {
            val vDeferred = async {
                downloadRendition("v", videoUrl, headers, ua, workDir, reporter, true, isCancelled)
            }
            val aDeferred = audioUrl?.let { url ->
                async {
                    downloadRendition("a", url, headers, ua, workDir, reporter, false, isCancelled)
                }
            }
            vDeferred.await() to aDeferred?.await()
        }

        val bandwidth = top.variants.maxByOrNull { it.bandwidth }?.bandwidth ?: 0L
        val sb = StringBuilder()
        sb.append("#EXTM3U\n#EXT-X-VERSION:3\n")
        if (audio != null) {
            sb.append("#EXT-X-MEDIA:TYPE=AUDIO,GROUP-ID=\"aud\",NAME=\"audio\",")
                .append("DEFAULT=YES,AUTOSELECT=YES,URI=\"")
                .append(audio.playlistName).append("\"\n")
        }
        sb.append("#EXT-X-STREAM-INF:BANDWIDTH=").append(if (bandwidth > 0) bandwidth else 2_000_000L)
        if (audio != null) sb.append(",AUDIO=\"aud\"")
        sb.append('\n').append(video.playlistName).append('\n')
        val entry = File(workDir, "index.m3u8")
        entry.writeText(sb.toString())

        val initPart = workDir.listFiles()?.firstOrNull { it.name == "init_v" + extFor(video.fmp4) }
        val audioInitPart = audio?.let {
            workDir.listFiles()?.firstOrNull { f -> f.name == "init_a" + extFor(it.fmp4) }
        }
        return HlsResult(
            entry = entry,
            videoParts = video.parts,
            audioParts = audio?.parts.orEmpty(),
            initPart = initPart,
            audioInitPart = audioInitPart,
            fmp4 = video.fmp4,
            durationMs = maxOf(video.durationMs, audio?.durationMs ?: 0L),
        )
    }

    private fun pickVariant(
        variants: List<Variant>,
        preferredHeight: Int,
        preferredBandwidth: Long,
    ): Variant {
        if (preferredHeight <= 0 && preferredBandwidth <= 0L) {
            return variants.maxByOrNull { it.bandwidth } ?: variants.first()
        }
        if (preferredHeight > 0) {
            val withHeight = variants.filter { it.height > 0 }
            withHeight.firstOrNull { it.height == preferredHeight }?.let { return it }
            if (withHeight.isNotEmpty()) {
                // Step DOWN before stepping up: a smaller file that exists
                // beats a bigger guess that doesn't (the batch auto-shifts
                // 1080p to 720p this way; nearest-either-way sometimes jumped
                // up to a rendition the server only half-supports).
                withHeight.filter { it.height < preferredHeight }.maxByOrNull { it.height }?.let { return it }
                withHeight.filter { it.height > preferredHeight }.minByOrNull { it.height }?.let { return it }
            }
        }
        if (preferredBandwidth > 0L) {
            variants.firstOrNull { it.bandwidth == preferredBandwidth }?.let { return it }
            variants.minByOrNull { kotlin.math.abs(it.bandwidth - preferredBandwidth) }?.let { return it }
        }
        return variants.maxByOrNull { it.bandwidth } ?: variants.first()
    }

    /** Fetches a (possibly nested) media playlist and returns its total duration
     *  in ms, or 0 if it can't be determined. Cheap: no segments are fetched. */
    private suspend fun peekDurationMs(
        playlistUrl: String,
        headers: Map<String, String>,
        ua: String,
    ): Long = try {
        val (text, finalUrl) = fetchText(playlistUrl, headers, ua)
        if (looksLikeWebPage(text)) throw IOException("Server returned a web page, not a stream")
        var pl = parsePlaylist(text, finalUrl)
        if (pl.isMaster) {
            val best = pl.variants.maxByOrNull { it.bandwidth }
            if (best != null) {
                val (t2, u2) = fetchText(best.url, headers, ua)
                pl = parsePlaylist(t2, u2)
            }
        }
        (pl.segments.sumOf { it.duration } * 1000.0).toLong()
    } catch (t: Throwable) {
        0L
    }

    private suspend fun downloadRendition(
        prefix: String,
        playlistUrl: String,
        headers: Map<String, String>,
        ua: String,
        workDir: File,
        reporter: Reporter,
        isVideo: Boolean,
        isCancelled: () -> Boolean,
    ): Rendition {
        val (text, finalUrl) = fetchText(playlistUrl, headers, ua)
        if (looksLikeWebPage(text)) throw IOException("Server returned a web page, not a stream")
        var pl = parsePlaylist(text, finalUrl)
        if (pl.isMaster) {
            val best = pl.variants.maxByOrNull { it.bandwidth } ?: pl.variants.firstOrNull()
                ?: throw IOException("HLS master has no variants")
            val (t2, u2) = fetchText(best.url, headers, ua)
            pl = parsePlaylist(t2, u2)
        }
        val segs = pl.segments
        if (segs.isEmpty()) throw IOException("HLS playlist has no segments")

        val fmp4 = segs.any { it.mapUrl != null }
        val ext = extFor(fmp4)
        val totalDurMs = (segs.sumOf { it.duration } * 1000.0).toLong()

        // fMP4 init segment (#EXT-X-MAP) — required before any fragment.
        var initFile: File? = null
        segs.firstOrNull { it.mapUrl != null }?.mapUrl?.let { mapUrl ->
            val f = File(workDir, "init_$prefix$ext")
            if (!(f.exists() && f.length() > 0)) {
                downloadToFile(mapUrl, headers, ua, f, null, false, { _, _ -> }, isCancelled)
            }
            initFile = f
        }

        val keyCache = ConcurrentHashMap<String, ByteArray>()
        val names = ArrayList<String>(segs.size)
        val parts = ArrayList<File>(segs.size)
        segs.forEachIndexed { i, _ ->
            names.add(prefix + "_" + i.toString().padStart(5, '0') + ext)
            parts.add(File(workDir, names[i]))
        }

        // Pull the segments in PARALLEL (see SEGMENT_CONCURRENCY): [bytesAcc]/
        // [doneDurMsAcc] are the shared running totals the reporter reads.
        val bytesAcc = AtomicLong(0L)
        val doneDurMsAcc = AtomicLong(0L)
        val nextSeg = AtomicInteger(0)
        val hlsCap = runCatching { com.hikari.app.customization.HikariCustomStore.current().dlHlsLanes }.getOrDefault(SEGMENT_CONCURRENCY).coerceIn(1, 16)
        val workers = minOf(hlsCap, segs.size)
        coroutineScope {
            repeat(workers) {
                launch {
                    while (true) {
                        if (isCancelled()) throw DownloadCancelledException()
                        val i = nextSeg.getAndIncrement()
                        if (i >= segs.size) break
                        val seg = segs[i]
                        val f = parts[i]
                        if (!(f.exists() && f.length() > 0)) {
                            val credited = longArrayOf(0L)
                            var attempt = 0
                            while (true) {
                                try {
                                    val key = seg.key
                                    val method = key?.method.orEmpty()
                                    if (method.isBlank() || method.equals("NONE", true)) {
                                        downloadToFile(
                                            seg.url, headers, ua, f, seg.byteRange, false,
                                            onBytes = { done, _ ->
                                                val delta = done - credited[0]
                                                if (delta != 0L) {
                                                    credited[0] = done
                                                    reportRendition(
                                                        reporter, isVideo, bytesAcc.addAndGet(delta),
                                                        doneDurMsAcc.get(), totalDurMs,
                                                    )
                                                }
                                            },
                                            isCancelled = isCancelled,
                                        )
                                    } else if (method.equals("AES-128", true)) {
                                        val k = key ?: throw IOException("Encrypted segment without a key")
                                        val keyBytes = keyCache[k.uri]
                                            ?: fetchBytes(k.uri, headers, ua)
                                                .also { keyCache[k.uri] = it }
                                        val enc = fetchBytes(seg.url, headers, ua, seg.byteRange)
                                        val iv = k.iv ?: ivFor(pl.mediaSequence + i)
                                        f.writeBytes(decryptAes128(enc, keyBytes, iv))
                                        val len = f.length()
                                        val delta = len - credited[0]
                                        credited[0] = len
                                        if (delta != 0L) {
                                            reportRendition(
                                                reporter, isVideo, bytesAcc.addAndGet(delta),
                                                doneDurMsAcc.get(), totalDurMs,
                                            )
                                        }
                                    } else {
                                        throw IOException("Unsupported HLS encryption: $method")
                                    }
                                    break
                                } catch (c: DownloadCancelledException) {
                                    throw c
                                } catch (t: Throwable) {
                                    if (isCancelled()) throw DownloadCancelledException()
                                    if (credited[0] != 0L) {
                                        bytesAcc.addAndGet(-credited[0])
                                        credited[0] = 0L
                                    }
                                    if (++attempt >= SEGMENT_RETRIES) throw t
                                    // Rate-limited: back off hard (2s/4s/8s…),
                                    // else a short nudge. fetchBytes already
                                    // honored Retry-After per attempt; this
                                    // spaces the next attempt out.
                                    if (t.message.orEmpty().contains("429")) {
                                        delay((2000L shl (attempt - 1).coerceAtMost(3)).coerceAtMost(10000L))
                                    } else {
                                        delay(350L * attempt)
                                    }
                                }
                            }
                        }
                        // Progress is driven by the playlist's DURATIONS (byte
                        // totals are unknown for HLS) — see DownloadTask.progress.
                        val acc = doneDurMsAcc.addAndGet((seg.duration * 1000.0).toLong())
                        reportRendition(reporter, isVideo, bytesAcc.get(), acc, totalDurMs)
                    }
                }
            }
        }

        val playlistName = prefix + "_0.m3u8"
        val sb = StringBuilder()
        sb.append("#EXTM3U\n")
        sb.append("#EXT-X-VERSION:3\n")
        sb.append("#EXT-X-TARGETDURATION:").append(targetDuration(segs, pl.targetDuration)).append('\n')
        sb.append("#EXT-X-MEDIA-SEQUENCE:0\n")
        sb.append("#EXT-X-PLAYLIST-TYPE:VOD\n")
        initFile?.let { sb.append("#EXT-X-MAP:URI=\"").append(it.name).append("\"\n") }
        segs.forEachIndexed { i, seg ->
            sb.append("#EXTINF:").append(fmtDuration(seg.duration)).append(",\n")
            sb.append(names[i]).append('\n')
        }
        sb.append("#EXT-X-ENDLIST\n")
        File(workDir, playlistName).writeText(sb.toString())

        return Rendition(playlistName, totalDurMs, fmp4, parts)
    }

    private suspend fun reportRendition(
        reporter: Reporter,
        isVideo: Boolean,
        bytes: Long,
        doneDurMs: Long,
        totalDurMs: Long,
    ) {
        if (isVideo) reporter.video(bytes, -1L, doneDurMs, totalDurMs)
        else reporter.audio(bytes, -1L, doneDurMs, totalDurMs)
    }

    // --------------------------------------------------------------- Direct --

    /** Direct-file downloads go multi-connection (1DM parity): the file is
     *  split into Range parts fetched in parallel, so the speed is the
     *  server's total allowance instead of one connection's share. Falls
     *  back to the single stream when the size is unknown, ranges are
     *  refused, or the host throttles all the way down to 1. */
    private suspend fun downloadDirect(
        task: DownloadTask,
        headers: Map<String, String>,
        ua: String,
        workDir: File,
        reporter: Reporter,
        isCancelled: () -> Boolean,
    ): File {
        val rawPath = task.url.substringBefore('?').substringBefore('#')
        val ext = rawPath.substringAfterLast('.', "")
            .takeIf { it.length in 1..4 && it.all { c -> c.isLetterOrDigit() } }
            ?: "mp4"
        val file = File(workDir, "video.$ext")
        val single = suspend {
            downloadToFile(
                task.url, headers, ua, file, null, resume = true,
                onBytes = { done, total -> reporter.video(done, total, 0L, 0L) },
                isCancelled = isCancelled,
            )
            file
        }
        val total = runCatching { probeLength(task.url, headers, ua) }.getOrDefault(-1L)
        if (total <= 0L) return single()
        val host = runCatching { java.net.URI(task.url).host ?: "?" }.getOrDefault("?")
        val splitCap = runCatching { com.hikari.app.customization.HikariCustomStore.current().dlFileSplitStreams }.getOrDefault(MULTI_START_PARTS).coerceIn(1, 16)
        var parts = (hostParts[host] ?: splitCap)
            .coerceAtMost(maxOf(1, (total / PART_MIN_BYTES).toInt()))
        if (parts <= 1) return single()
        var resumeParts = task.resumePartial
        while (true) {
            try {
                Logs.log("Download", "multi $host ${total / 1048576}MB x$parts")
                return fetchPartsMulti(
                    task.url, headers, ua, workDir, file, total, parts,
                    reporter, resumeParts, isCancelled,
                ).also {
                    hostParts[host] = parts
                    Logs.log("Download", "multi done $host x$parts")
                }
            } catch (u: RangeUnsupportedException) {
                Logs.log("Download", "multi fallback single $host — ${u.message}")
                return single()
            } catch (t: ThrottledException) {
                if (isCancelled()) throw DownloadCancelledException()
                val next = when {
                    parts > 8 -> 8
                    parts > 4 -> 4
                    parts > 1 -> 1
                    else -> throw IOException("Server is throttling downloads (429) — try again later")
                }
                Logs.log("Download", "multi throttled $host x$parts → x$next")
                if (next <= 1) {
                    hostParts.remove(host)
                    return single()
                }
                hostParts[host] = next
                parts = next
                resumeParts = true
            }
        }
    }

    /** Total file size when the server honors Range requests, else -1 (the
     *  split is impossible without it — the single stream takes over). */
    private suspend fun probeLength(url: String, headers: Map<String, String>, ua: String): Long =
        withContext(Dispatchers.IO) {
            val req = Request.Builder().url(url)
            applyHeaders(req, headers, ua)
            req.header("Range", "bytes=0-0")
            PlayerHttp.client.newCall(req.build()).execute().use { resp ->
                if (resp.code != 206) return@withContext -1L
                val cr = resp.header("Content-Range") ?: return@withContext -1L
                cr.substringAfter('/').trim().toLongOrNull()?.takeIf { it > 0L } ?: -1L
            }
        }

    private suspend fun fetchPartsMulti(
        url: String,
        headers: Map<String, String>,
        ua: String,
        workDir: File,
        out: File,
        total: Long,
        n: Int,
        reporter: Reporter,
        resumeParts: Boolean,
        isCancelled: () -> Boolean,
    ): File = coroutineScope {
        if (out.exists()) runCatching { out.delete() }
        val base = total / n
        val doneAcc = AtomicLong(0L)
        suspend fun emit() {
            reporter.video(doneAcc.get(), total, 0L, 0L)
        }
        val parts = (0 until n).map { i ->
            val start = i * base
            val end = if (i == n - 1) total - 1 else (i + 1) * base - 1
            File(workDir, "part_" + i.toString().padStart(5, '0') + ".tmp") to (start to end)
        }
        parts.map { (part, range) ->
            async {
                fetchRangePart(
                    url, headers, ua, part, range.first, range.second, resumeParts,
                    onBytes = { delta -> emitFor(doneAcc, delta, reporter, total) },
                    isCancelled = isCancelled,
                )
            }
        }.awaitAll()
        parts.forEachIndexed { i, (part, range) ->
            val want = range.second - range.first + 1
            if (!part.exists() || part.length() != want) {
                throw IOException("Part ${i + 1}/${parts.size} incomplete")
            }
        }
        FileOutputStream(out).use { os ->
            parts.forEach { (part, _) -> part.inputStream().use { it.copyTo(os, BUFFER) } }
        }
        parts.forEach { (part, _) -> runCatching { part.delete() } }
        out
    }

    private suspend fun emitFor(doneAcc: AtomicLong, delta: Long, reporter: Reporter, total: Long) {
        if (delta == 0L) return
        val g = doneAcc.addAndGet(delta)
        reporter.video(g, total, 0L, 0L)
    }

    private suspend fun fetchRangePart(
        url: String,
        headers: Map<String, String>,
        ua: String,
        file: File,
        start: Long,
        end: Long,
        resume: Boolean,
        onBytes: suspend (Long) -> Unit,
        isCancelled: () -> Boolean,
    ) {
        val expected = end - start + 1
        var have = if (resume && file.exists()) file.length().coerceIn(0L, expected) else 0L
        if (have >= expected) {
            if (have > 0L) onBytes(have)
            return
        }
        var attempt = 0
        while (true) {
            if (isCancelled()) throw DownloadCancelledException()
            val req = Request.Builder().url(url)
            applyHeaders(req, headers, ua)
            req.header("Range", "bytes=${start + have}-$end")
            try {
                PlayerHttp.client.newCall(req.build()).execute().use { resp ->
                    val code = resp.code
                    if (code == 429 || code == 503) throw ThrottledException()
                    if (code == 200) throw RangeUnsupportedException()
                    if (code != 206) throw IOException("HTTP $code")
                    val ct = resp.header("Content-Type").orEmpty()
                    if (ct.contains("text/html", ignoreCase = true)) {
                        throw IOException("Server returned a web page, not a video file")
                    }
                    val body = resp.body ?: throw IOException("Empty response body")
                    FileOutputStream(file, have > 0L).use { out ->
                        body.byteStream().use { input ->
                            val buf = ByteArray(PART_BUFFER)
                            while (true) {
                                if (isCancelled()) throw DownloadCancelledException()
                                val room = (expected - have).coerceAtMost(buf.size.toLong()).toInt()
                                if (room <= 0) break
                                val r = input.read(buf, 0, room)
                                if (r < 0) break
                                out.write(buf, 0, r)
                                have += r
                                onBytes(r.toLong())
                            }
                        }
                    }
                }
                if (have >= expected) return
                if (++attempt > 2) throw IOException("Part incomplete ($have/$expected bytes)")
                delay(400L * attempt)
            } catch (t: ThrottledException) {
                throw t
            } catch (r: RangeUnsupportedException) {
                throw r
            } catch (c: DownloadCancelledException) {
                throw c
            } catch (e: IOException) {
                if (isCancelled()) throw DownloadCancelledException()
                if (++attempt > 2) throw e
                delay(500L * attempt)
            }
        }
    }

    private suspend fun downloadToFile(
        url: String,
        headers: Map<String, String>,
        ua: String,
        file: File,
        byteRange: Pair<Long, Long>?,
        resume: Boolean,
        onBytes: suspend (Long, Long) -> Unit,
        isCancelled: () -> Boolean,
    ) {
        val startAt = if (resume && byteRange == null && file.exists()) file.length() else 0L
        var triedFresh = false
        var rateAttempts = 0
        var headerStep = 0
        var effHeaders = headers
        var effUa = ua
        var rangeStart: Long? = if (byteRange != null) null else if (startAt > 0L) startAt else null
        // byteRange requests keep their exact range; resume requests may drop it.
        while (true) {
            val req = Request.Builder().url(url)
            applyHeaders(req, effHeaders, effUa)
            if (byteRange != null) {
                req.header("Range", "bytes=${byteRange.first}-${byteRange.second}")
            } else if (rangeStart != null && rangeStart!! > 0L) {
                req.header("Range", "bytes=$rangeStart-")
            }
            var code = -1
            var retryAfter: String? = null
            try {
                PlayerHttp.client.newCall(req.build()).execute().use { resp ->
                    code = resp.code
                    if (code == 429) {
                        retryAfter = resp.header("Retry-After")
                        return@use
                    }
                    if (code == 428 && !triedFresh && byteRange == null && rangeStart != null) {
                        // Fall through to the fresh retry below.
                        return@use
                    }
                    if (!resp.isSuccessful) throw IOException("HTTP ${resp.code}")
                    // A wrapper/landing page saved as video.mp4 is exactly the
                    // fake instant DONE ("Available offline" with nothing on
                    // disk): reject non-media answers loudly instead.
                    val ctype = resp.header("Content-Type").orEmpty()
                    if (ctype.contains("text/html", ignoreCase = true)) {
                        throw IOException("Server returned a web page (content-type text/html), not a video file")
                    }
                    if (ctype.contains("dash+xml", ignoreCase = true)) {
                        throw IOException("Server gave a DASH stream — DASH downloads are not supported yet")
                    }
                    val body = resp.body ?: throw IOException("Empty response body")
                    val append = byteRange == null && rangeStart != null && rangeStart!! > 0L && resp.code == 206
                    if (!append && byteRange == null && file.exists()) file.delete()
                    val avail = body.contentLength()
                    val total = when {
                        byteRange != null -> byteRange.second - byteRange.first + 1
                        avail > 0 && append -> rangeStart!! + avail
                        avail > 0 -> avail
                        else -> -1L
                    }
                    val cap = if (byteRange != null) byteRange.second - byteRange.first + 1 else Long.MAX_VALUE
                    var written = if (append) rangeStart!! else 0L
                    FileOutputStream(file, append).use { out ->
                        body.byteStream().use { input ->
                            val buf = ByteArray(BUFFER)
                            while (true) {
                                if (isCancelled()) throw DownloadCancelledException()
                                val room = (cap - written).coerceAtMost(buf.size.toLong()).toInt()
                                if (room <= 0) break
                                val n = input.read(buf, 0, room)
                                if (n < 0) break
                                out.write(buf, 0, n)
                                written += n
                                onBytes(written, total)
                            }
                        }
                    }
                    // Zero bytes is never a video: without this a 200 with an
                    // empty body becomes the same fake instant DONE as a page.
                    if (file.length() == 0L) throw IOException("Server returned an empty file")
                }
            } catch (e: IOException) {
                // A thrown 428 (via fetch paths that throw) also falls through.
                // A thrown 403 joins the header walk below while steps remain.
                val m = e.message.orEmpty()
                val walkable = m.contains("428") || m.contains("403")
                if (!walkable || byteRange != null || (triedFresh && headerStep >= 3)) throw e
                code = if (m.contains("403")) 403 else 428
            }
            if (code == 429) {
                if (rateAttempts >= 4) throw IOException("HTTP 429")
                val secs = runCatching { retryAfter?.trim()?.toLongOrNull()?.coerceIn(1, 60) }.getOrNull()
                    ?: minOf((2L shl rateAttempts.coerceAtMost(3)), 10L)
                rateAttempts++
                kotlinx.coroutines.delay(secs * 1000)
                continue
            }
            if (code == 428 && !triedFresh && byteRange == null) {
                triedFresh = true
                rangeStart = null
                runCatching { if (file.exists()) file.delete() } // fresh, not resumed
                kotlinx.coroutines.delay(400)
                continue
            }
            if ((code == 428 || code == 403) && headerStep < 3 && byteRange == null) {
                headerStep++
                if (headerStep == 1) {
                    effHeaders = effHeaders.filterKeys { !it.equals("Referer", ignoreCase = true) }
                } else if (headerStep == 2) {
                    effHeaders = effHeaders.filterKeys { it.equals("User-Agent", ignoreCase = true) }
                } else {
                    effHeaders = effHeaders.filterKeys { it.equals("User-Agent", ignoreCase = true) }
                    effUa = REFERENCE_UA
                }
                triedFresh = true
                rangeStart = null
                runCatching { if (file.exists()) file.delete() } // fresh, not resumed
                kotlinx.coroutines.delay(400)
                continue
            }
            return
        }
    }

    // --------------------------------------------------------------- Export --

    private fun exportHls(ctx: Context, task: DownloadTask, workDir: File, res: HlsResult): String {
        // Exports live under the title folder: Downloads/Hikari/<Title>/<ep>.mp4.
        val base = task.episodeStem()
        val hasSeparateAudio = res.audioParts.isNotEmpty()

        if (!hasSeparateAudio) {
            return if (!res.fmp4) {
                val out = File(workDir, "export.ts")
                concat(res.videoParts, out)
                writeToDownloads(ctx, out, "$base.ts", "video/mp2t", task.titleFolder())
            } else {
                val out = File(workDir, "export.mp4")
                concat(listOfNotNull(res.initPart) + res.videoParts, out)
                writeToDownloads(ctx, out, "$base.mp4", "video/mp4", task.titleFolder())
            }
        }

        try {
            val vFile = File(workDir, "v_mux" + if (res.fmp4) ".mp4" else ".ts")
            concat(listOfNotNull(res.initPart) + res.videoParts, vFile)
            val aFile = File(workDir, "a_mux" + if (res.audioInitPart != null) ".mp4" else ".ts")
            concat(listOfNotNull(res.audioInitPart) + res.audioParts, aFile)
            val out = File(workDir, "export.mp4")
            muxTracks(vFile, aFile, out)
            vFile.delete()
            aFile.delete()
            return writeToDownloads(ctx, out, "$base.mp4", "video/mp4", task.titleFolder())
        } catch (t: Throwable) {
            // Last resort: keep every byte on disk as the local bundle folder so
            // nothing is lost, even though it won't be a single playable file.
            listOf("v_mux", "a_mux").forEach { stem ->
                runCatching { File(workDir, "$stem.mp4").delete() }
                runCatching { File(workDir, "$stem.ts").delete() }
            }
            runCatching { File(workDir, "export.mp4").delete() }
            return exportBundle(ctx, base, workDir, task.titleFolder())
        }
    }

    /** Fallback export: copy the whole local bundle (playlists + parts) into a
     *  title-scoped folder inside Downloads/Hikari: <Title>/<ep>/… */
    private fun exportBundle(ctx: Context, base: String, workDir: File, titleFolder: String): String {
        val folder = sanitizeFile(base).ifBlank { "hikari-video" }
        var entryUri = ""
        workDir.listFiles().orEmpty().sortedBy { it.name }.forEach { f ->
            if (f.isFile) {
                val uri = writeToDownloads(ctx, f, f.name, mimeForName(f.name), "$titleFolder/$folder")
                if (f.name == "index.m3u8") entryUri = uri
            }
        }
        return entryUri.ifBlank { "Downloads/Hikari/$titleFolder/$folder/index.m3u8" }
    }

    private fun concat(parts: List<File>, out: File) {
        FileOutputStream(out).use { os ->
            parts.forEach { p -> p.inputStream().use { it.copyTo(os, BUFFER) } }
        }
    }

    private fun muxTracks(videoFile: File, audioFile: File, out: File) {
        val vEx = MediaExtractor()
        val aEx = MediaExtractor()
        var muxer: MediaMuxer? = null
        try {
            vEx.setDataSource(videoFile.absolutePath)
            val vSrc = firstTrackOfType(vEx, "video/")
                ?: throw IOException("No video track in the downloaded stream")
            aEx.setDataSource(audioFile.absolutePath)
            val aSrc = firstTrackOfType(aEx, "audio/")
                ?: throw IOException("No audio track in the downloaded stream")

            val vFormat = vEx.getTrackFormat(vSrc)
            val aFormat = aEx.getTrackFormat(aSrc)
            // MediaMuxer builds the `esds`/`avcC` box from the format's codec
            // data; if the extractor didn't expose it as `csd-0`, harvest it
            // from the first codec-config sample so the muxed audio is actually
            // decodable (a config-less AAC track plays as silence).
            ensureCodecConfig(vEx, vSrc, vFormat)
            ensureCodecConfig(aEx, aSrc, aFormat)

            val m = MediaMuxer(out.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            muxer = m
            val vDst = m.addTrack(vFormat)
            val aDst = m.addTrack(aFormat)
            m.start()

            vEx.selectTrack(vSrc)
            aEx.selectTrack(aSrc)
            val bufV = ByteBuffer.allocate(maxOf(vFormat.maxInputOr(0), 8 shl 20))
            val bufA = ByteBuffer.allocate(maxOf(aFormat.maxInputOr(0), 1 shl 20))

            var v = readNextSample(vEx, bufV)
            var a = readNextSample(aEx, bufA)
            while (v != null || a != null) {
                val takeVideo = when {
                    v == null -> false
                    a == null -> true
                    else -> v!!.timeUs <= a!!.timeUs
                }
                if (takeVideo) {
                    writePending(m, vDst, bufV, v!!)
                    v = readNextSample(vEx, bufV)
                } else {
                    writePending(m, aDst, bufA, a!!)
                    a = readNextSample(aEx, bufA)
                }
            }
            m.stop()
        } finally {
            runCatching { muxer?.release() }
            runCatching { vEx.release() }
            runCatching { aEx.release() }
        }
    }

    /** Makes sure [format] carries its codec setup (`csd-0`) before it goes to
     *  MediaMuxer, harvesting it from the stream's first codec-config sample
     *  when the extractor didn't put it in the format. Leaves the extractor
     *  rewound to the start. */
    private fun ensureCodecConfig(ex: MediaExtractor, track: Int, format: MediaFormat) {
        if (format.containsKey("csd-0")) return
        ex.selectTrack(track)
        val buf = ByteBuffer.allocate(maxOf(format.maxInputOr(0), 1 shl 20))
        while (true) {
            val size = ex.readSampleData(buf, 0)
            if (size < 0) break
            if (ex.sampleFlags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0) {
                buf.position(0)
                buf.limit(size)
                val bytes = ByteArray(size)
                buf.get(bytes)
                format.setByteBuffer("csd-0", ByteBuffer.wrap(bytes))
                break
            }
            ex.advance()
        }
        runCatching { ex.seekTo(0, MediaExtractor.SEEK_TO_CLOSEST_SYNC) }
    }

    /** One sample already sitting in the caller's [ByteBuffer], plus the
     *  metadata needed to write it — the extractor has already been advanced
     *  past it, so the metadata can't be queried later. */
    private class Pending(val size: Int, val timeUs: Long, val flags: Int)

    private fun readNextSample(ex: MediaExtractor, buf: ByteBuffer): Pending? {
        while (true) {
            val size = ex.readSampleData(buf, 0)
            if (size < 0) return null
            val timeUs = ex.sampleTime
            val flags = ex.sampleFlags
            ex.advance()
            if (flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0) continue
            return Pending(size, timeUs, flags)
        }
    }

    private fun writePending(muxer: MediaMuxer, dstTrack: Int, buf: ByteBuffer, p: Pending) {
        buf.position(0)
        buf.limit(p.size)
        val info = MediaCodec.BufferInfo()
        info.set(0, p.size, p.timeUs, p.flags)
        muxer.writeSampleData(dstTrack, buf, info)
    }

    private fun firstTrackOfType(ex: MediaExtractor, mimePrefix: String): Int? {
        for (i in 0 until ex.trackCount) {
            val mime = ex.getTrackFormat(i).getString(MediaFormat.KEY_MIME) ?: continue
            if (mime.startsWith(mimePrefix)) return i
        }
        return null
    }

    private fun MediaFormat.maxInputOr(fallback: Int): Int =
        if (containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) getInteger(MediaFormat.KEY_MAX_INPUT_SIZE) else fallback

    private fun writeToDownloads(
        ctx: Context,
        src: File,
        displayName: String,
        mime: String,
        subPath: String,
    ): String {
        if (Build.VERSION.SDK_INT >= 29) {
            val rel = buildString {
                append(Environment.DIRECTORY_DOWNLOADS).append("/Hikari")
                if (subPath.isNotBlank()) append('/').append(subPath)
            }
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
                put(MediaStore.MediaColumns.MIME_TYPE, mime)
                put(MediaStore.MediaColumns.RELATIVE_PATH, rel)
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val uri = ctx.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: throw IOException("Could not create Downloads entry")
            ctx.contentResolver.openOutputStream(uri)?.use { out ->
                src.inputStream().use { it.copyTo(out, BUFFER) }
            } ?: throw IOException("Could not open Downloads entry")
            values.clear()
            values.put(MediaStore.MediaColumns.IS_PENDING, 0)
            ctx.contentResolver.update(uri, values, null, null)
            return uri.toString()
        }
        val dir = File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
            if (subPath.isBlank()) "Hikari" else "Hikari/$subPath",
        ).apply { mkdirs() }
        val dest = uniqueFile(dir, displayName)
        src.inputStream().use { input -> dest.outputStream().use { input.copyTo(it, BUFFER) } }
        runCatching { MediaScannerConnection.scanFile(ctx, arrayOf(dest.absolutePath), arrayOf(mime), null) }
        return dest.absolutePath
    }

    private fun uniqueFile(dir: File, name: String): File {
        var f = File(dir, name)
        if (!f.exists()) return f
        val dot = name.lastIndexOf('.')
        val stem = if (dot > 0) name.substring(0, dot) else name
        val ext = if (dot > 0) name.substring(dot) else ""
        var i = 1
        while (f.exists() && i < 500) {
            f = File(dir, "$stem ($i)$ext")
            i++
        }
        return f
    }

    private fun mimeForName(name: String): String = when {
        name.endsWith(".m3u8", true) -> "application/vnd.apple.mpegurl"
        name.endsWith(".ts", true) -> "video/mp2t"
        name.endsWith(".mp4", true) || name.endsWith(".m4s", true) -> "video/mp4"
        name.endsWith(".vtt", true) -> "text/vtt"
        else -> "application/octet-stream"
    }

    // -------------------------------------------------------------- Playlist --

    private class Variant(val url: String, val bandwidth: Long, val audioGroup: String?, val height: Int)
    private class AudioRendition(val group: String, val name: String, val url: String)
    private class KeyInfo(val method: String, val uri: String, val iv: ByteArray?)
    private class Segment(
        val url: String,
        val duration: Double,
        val byteRange: Pair<Long, Long>?,
        val key: KeyInfo?,
        val mapUrl: String?,
    )
    private class Playlist(
        val isMaster: Boolean,
        val variants: List<Variant>,
        val audios: List<AudioRendition>,
        val segments: List<Segment>,
        val targetDuration: Int,
        val mediaSequence: Int,
    )

    private fun parsePlaylist(text: String, baseUrl: String): Playlist {
        // Same ad-break stripping as playback: saved files must not contain
        // the spliced foreign ad groups either. Masters pass through untouched.
        val effectiveText = com.hikari.app.net.HlsPlaylistCleaner.clean(text, baseUrl).text
        val lines = effectiveText.split('\n').map { it.trim() }.filter { it.isNotEmpty() }
        val variants = ArrayList<Variant>()
        val audios = ArrayList<AudioRendition>()
        val segments = ArrayList<Segment>()
        var sawMasterTag = false
        var targetDur = 0
        var mediaSeq = 0
        var pendingStreamInf: Map<String, String>? = null
        var pendingKey: KeyInfo? = null
        var pendingMap: String? = null
        var pendingByteRange: Pair<Long, Long>? = null
        var pendingDur = 0.0
        var byteRangeCursor = 0L

        for (line in lines) {
            when {
                line.startsWith("#EXT-X-STREAM-INF") -> {
                    sawMasterTag = true
                    pendingStreamInf = parseAttrs(line.substringAfter(':', ""))
                }
                line.startsWith("#EXT-X-MEDIA:") -> {
                    val a = parseAttrs(line.substringAfter(':', ""))
                    val uri = a["URI"]
                    if (a["TYPE"].equals("AUDIO", true) && !uri.isNullOrBlank()) {
                        audios.add(AudioRendition(a["GROUP-ID"].orEmpty(), a["NAME"].orEmpty(), resolve(baseUrl, uri)))
                    }
                }
                line.startsWith("#EXT-X-TARGETDURATION") ->
                    targetDur = line.substringAfter(':').trim().toIntOrNull() ?: 0
                line.startsWith("#EXT-X-MEDIA-SEQUENCE") ->
                    mediaSeq = line.substringAfter(':').trim().toIntOrNull() ?: 0
                line.startsWith("#EXTINF") ->
                    pendingDur = line.substringAfter(':').substringBefore(',').trim().toDoubleOrNull() ?: 0.0
                line.startsWith("#EXT-X-BYTERANGE") -> {
                    val v = line.substringAfter(':').trim()
                    val len = v.substringBefore('@').toLongOrNull() ?: 0L
                    // No explicit offset = continue right after the previous
                    // range (RFC 8216).
                    val off = if (v.contains('@')) {
                        v.substringAfter('@').toLongOrNull() ?: byteRangeCursor
                    } else {
                        byteRangeCursor
                    }
                    if (len > 0) {
                        pendingByteRange = off to (off + len - 1)
                        byteRangeCursor = off + len
                    }
                }
                line.startsWith("#EXT-X-KEY") -> {
                    val a = parseAttrs(line.substringAfter(':', ""))
                    val method = a["METHOD"].orEmpty()
                    pendingKey = if (method.isBlank() || method.equals("NONE", true)) {
                        null
                    } else {
                        KeyInfo(method, resolve(baseUrl, a["URI"].orEmpty()), parseIv(a["IV"]))
                    }
                }
                line.startsWith("#EXT-X-MAP") -> {
                    val a = parseAttrs(line.substringAfter(':', ""))
                    pendingMap = a["URI"]?.let { resolve(baseUrl, it) }
                }
                line.startsWith("#") -> {}
                else -> {
                    val si = pendingStreamInf
                    if (si != null) {
                        val bw = si["BANDWIDTH"]?.toLongOrNull()
                            ?: si["AVERAGE-BANDWIDTH"]?.toLongOrNull() ?: 0L
                        val height = si["RESOLUTION"]?.substringAfterLast('x')?.toIntOrNull() ?: 0
                        variants.add(Variant(resolve(baseUrl, line), bw, si["AUDIO"], height))
                        pendingStreamInf = null
                    } else {
                        segments.add(Segment(resolve(baseUrl, line), pendingDur, pendingByteRange, pendingKey, pendingMap))
                        pendingDur = 0.0
                        pendingByteRange = null
                    }
                }
            }
        }
        return Playlist(
            isMaster = sawMasterTag && segments.isEmpty(),
            variants = variants,
            audios = audios,
            segments = segments,
            targetDuration = targetDur,
            mediaSequence = mediaSeq,
        )
    }

    /** A playlist fetch that answered with a web page (wrapper/landing URL
     *  queued by mistake, or an expired signed link bouncing to a login
     *  wall): fail loudly instead of parsing HTML lines as segments. */
    private fun looksLikeWebPage(text: String): Boolean {
        val t = text.trimStart()
        if (t.length < 16) return false
        return t.startsWith("<!DOCTYPE", ignoreCase = true) || t.startsWith("<html", ignoreCase = true)
    }

    /** `KEY=VAL,KEY2="quoted, with comma"` → map. */
    private fun parseAttrs(s: String): Map<String, String> {
        val out = HashMap<String, String>()
        var i = 0
        val n = s.length
        while (i < n) {
            val eq = s.indexOf('=', i)
            if (eq < 0) break
            val key = s.substring(i, eq).trim()
            var j = eq + 1
            val value: String
            if (j < n && s[j] == '"') {
                val end = s.indexOf('"', j + 1)
                if (end < 0) {
                    value = s.substring(j + 1)
                    i = n
                } else {
                    value = s.substring(j + 1, end)
                    i = end + 1
                }
            } else {
                var end = s.indexOf(',', j)
                if (end < 0) end = n
                value = s.substring(j, end).trim()
                i = end
            }
            if (key.isNotEmpty()) out[key] = value
            if (i < n && s[i] == ',') i++
        }
        return out
    }

    private fun resolve(base: String, ref: String): String {
        if (ref.startsWith("http://") || ref.startsWith("https://")) return ref
        return base.toHttpUrlOrNull()?.resolve(ref)?.toString() ?: ref
    }

    private fun parseIv(s: String?): ByteArray? {
        if (s.isNullOrBlank()) return null
        val hex = s.removePrefix("0x").removePrefix("0X")
        if (hex.isEmpty() || hex.length % 2 != 0) return null
        return runCatching {
            ByteArray(hex.length / 2) {
                ((hex[it * 2].digitToInt(16) shl 4) or hex[it * 2 + 1].digitToInt(16)).toByte()
            }
        }.getOrNull()
    }

    /** Default AES-128 IV per RFC 8216: the segment's media sequence number as
     *  a 16-byte big-endian integer. */
    private fun ivFor(seq: Int): ByteArray {
        val iv = ByteArray(16)
        var v = seq.toLong()
        for (i in 15 downTo 0) {
            iv[i] = (v and 0xFF).toByte()
            v = v shr 8
        }
        return iv
    }

    private fun decryptAes128(data: ByteArray, key: ByteArray, iv: ByteArray): ByteArray {
        val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
        cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"), IvParameterSpec(iv))
        return cipher.doFinal(data)
    }

    // ----------------------------------------------------------------- HTTP --

    private fun applyHeaders(req: Request.Builder, headers: Map<String, String>, ua: String) {
        headers.forEach { (k, v) ->
            if (k.isNotBlank() && v.isNotBlank() && !k.equals("User-Agent", true)) req.header(k, v)
        }
        req.header("User-Agent", ua)
    }

    /** Backoff for HTTP 429 (rate-limited): honors Retry-After seconds when the
     *  server sent one, else exponential 2s/4s/8s. Returns the slept ms. */
    private fun backoff429(retryAfter: String?, attempt: Int): Long {
        val fromHeader = runCatching { retryAfter?.trim()?.toLongOrNull()?.coerceIn(1, 60) }.getOrNull()
        val secs = fromHeader ?: minOf((2L shl attempt.coerceAtMost(3)), 10L)
        try { Thread.sleep(secs * 1000) } catch (_: Throwable) { }
        return secs * 1000
    }

    private fun fetchText(
        url: String,
        headers: Map<String, String>,
        ua: String,
    ): Pair<String, String> {
        // 428 once → tiny backoff + one retry; 429 → honor Retry-After with
        // exponential backoff (up to 4 tries) instead of "Failed - HTTP 429".
        var last: IOException? = null
        repeat(5) { attempt ->
            try {
                val req = Request.Builder().url(url)
                applyHeaders(req, headers, ua)
                PlayerHttp.client.newCall(req.build()).execute().use { resp ->
                    if (resp.code == 429) {
                        val ra = resp.header("Retry-After")
                        resp.close()
                        backoff429(ra, attempt)
                        throw IOException("HTTP 429")
                    }
                    if (!resp.isSuccessful) throw IOException("HTTP ${resp.code}")
                    val body = resp.body?.string() ?: throw IOException("Empty response body")
                    return body to resp.request.url.toString()
                }
            } catch (e: IOException) {
                last = e
                val msg = e.message.orEmpty()
                if (msg.contains("429")) {
                    if (attempt >= 4) throw e
                    // backoff already slept above; small extra jitter here.
                    try { Thread.sleep(300) } catch (_: Throwable) { }
                    return@repeat
                }
                if (!msg.contains("428") || attempt > 0) throw e
                try { Thread.sleep(400) } catch (_: Throwable) { }
            }
        }
        throw last ?: IOException("Empty response body")
    }

    private fun fetchBytes(
        url: String,
        headers: Map<String, String>,
        ua: String,
        byteRange: Pair<Long, Long>? = null,
    ): ByteArray {
        // Byte-range 428 → retry once WITHOUT Range (server refused precondition).
        // 429 → backoff + retry (up to 4), honoring Retry-After.
        var attempt = 0
        while (true) {
            val req = Request.Builder().url(url)
            applyHeaders(req, headers, ua)
            if (byteRange != null) req.header("Range", "bytes=${byteRange.first}-${byteRange.second}")
            PlayerHttp.client.newCall(req.build()).execute().use { resp ->
                if (resp.code == 429) {
                    val ra = resp.header("Retry-After")
                    resp.close()
                    if (attempt >= 4) throw IOException("HTTP 429")
                    backoff429(ra, attempt++)
                    return@use
                }
                if (resp.code == 428 && byteRange != null) {
                    resp.close()
                    val fresh = Request.Builder().url(url)
                    applyHeaders(fresh, headers, ua)
                    PlayerHttp.client.newCall(fresh.build()).execute().use { r2 ->
                        if (r2.code == 429) {
                            val ra = r2.header("Retry-After")
                            r2.close()
                            if (attempt >= 4) throw IOException("HTTP 429")
                            backoff429(ra, attempt++)
                            return@use
                        }
                        if (!r2.isSuccessful) throw IOException("HTTP ${r2.code}")
                        val body = r2.body ?: throw IOException("Empty response body")
                        return body.bytes()
                    }
                    return@use
                }
                if (!resp.isSuccessful) throw IOException("HTTP ${resp.code}")
                val body = resp.body ?: throw IOException("Empty response body")
                val len = body.contentLength()
                if (len > MAX_MEM_SEGMENT) throw IOException("Segment too large to buffer")
                val bytes = body.bytes()
                return if (byteRange != null && resp.code == 206) {
                    val want = (byteRange.second - byteRange.first + 1).toInt()
                    if (bytes.size > want) bytes.copyOf(want) else bytes
                } else {
                    bytes
                }
            }
        }
    }

    // --------------------------------------------------------------- Helpers --

    private fun extFor(fmp4: Boolean): String = if (fmp4) ".m4s" else ".ts"

    private fun targetDuration(segs: List<Segment>, declared: Int): Int {
        val max = segs.maxOfOrNull { it.duration } ?: 0.0
        return maxOf(declared, kotlin.math.ceil(max).toInt(), 1)
    }

    private fun fmtDuration(d: Double): String {
        val rounded = kotlin.math.round(d * 1000.0).toLong()
        return if (rounded % 1000 == 0L) (rounded / 1000).toString()
        else String.format(java.util.Locale.US, "%.3f", d)
    }
}
