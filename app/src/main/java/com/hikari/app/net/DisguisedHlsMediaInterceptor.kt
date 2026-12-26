package com.hikari.app.net

import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.asResponseBody
import okio.Buffer
import okio.ForwardingSource
import okio.Source
import okio.buffer
import java.net.URI
import java.util.concurrent.ConcurrentHashMap

/**
 * Zero-copy ExoPlayer OkHttp interceptor ported from KizaKu's
 * `DisguisedHlsMediaInterceptor`:
 *
 * 1. Adaptive 403/401/400 header self-healing (`ORIGINAL` -> `NO_ORIGIN` ->
 *    `REFERER_ONLY` -> `UA_ONLY` -> `STREAM_ORIGIN`) with per-host winning
 *    strategy cache.
 * 2. Retries `416 Range Not Satisfiable` once without the `Range` header.
 * 3. Strips fake leading PNG/GIF/JPEG/BMP/garbage bytes before a verified
 *    3-packet `0x47` MPEG-TS sync triad (188-byte stride) — fixes mid-seek
 *    `ERROR_CODE_PARSING_CONTAINER_MALFORMED: Cannot find sync byte` in
 *    ExoPlayer without ever falling back to MPV!
 * 4. Fixes BOM/leading-whitespace/duplicate `#EXTM3U` HLS playlists and
 *    extensionless MP4 (`ftyp`) / MKV (EBML) MIME types.
 *
 * Strictly zero-copy (`Okio` `request(PEEK_BYTES)`) — never calls `body.bytes()`.
 */
object DisguisedHlsMediaInterceptor : Interceptor {

    private enum class HeaderStrategy {
        ORIGINAL,
        NO_ORIGIN,
        REFERER_ONLY,
        UA_ONLY,
        STREAM_ORIGIN,
    }

    private const val TS_SYNC_BYTE: Byte = 0x47
    private const val TS_PACKET_SIZE = 188
    private const val MAX_PREFIX_SCAN = 4096
    private const val PEEK_BYTES = 8192L
    private const val MAX_PLAYLIST_DEDUPE_BYTES = 512L * 1024L

    private val HLS_MIME = "application/vnd.apple.mpegurl; charset=utf-8".toMediaType()
    private val TS_MIME = "video/mp2t".toMediaType()
    private val MP4_MIME = "video/mp4".toMediaType()
    private val MKV_MIME = "video/x-matroska".toMediaType()

    private val DISGUISED_EXT_HINT = Regex(
        """\.(jpg|jpeg|png|gif|webp|bmp|ico|html|htm|css|js|txt|woff|woff2|svg|bin|dat|ts|m4s|mp4|mkv)(\?|$)""",
        RegexOption.IGNORE_CASE,
    )
    private val MEDIA_PATH_HINT = Regex(
        """(\.(m3u8|m3u|mpd|ts|m4s|mp4|m4v|mkv|webm|aac|mp3)(\?|$|#)|/(hls|dash|playlist|master|manifest|stream|video|chunk|seg|segment|proxy)/|master\.txt|playlist\.txt)""",
        RegexOption.IGNORE_CASE,
    )

    private val hostStrategyCache = ConcurrentHashMap<String, HeaderStrategy>()

    fun clearHostCache() {
        hostStrategyCache.clear()
    }

    override fun intercept(chain: Interceptor.Chain): Response {
        val originalReq = chain.request()
        val hostLower = originalReq.url.host.lowercase()
        val queryLower = originalReq.url.encodedQuery.orEmpty().lowercase()
        val urlStr = originalReq.url.toString()
        val isGet = originalReq.method.equals("GET", ignoreCase = true)
        val isSignedCloud = hostLower.contains("r2.cloudflarestorage.com") ||
            hostLower.contains("pixeldrain.") ||
            queryLower.contains("x-amz-signature=")
        val isApiLike = !isGet ||
            originalReq.header("Accept").orEmpty().let { a ->
                a.contains("application/json", ignoreCase = true) ||
                    a.contains("text/html", ignoreCase = true)
            } ||
            urlStr.contains("/api/", ignoreCase = true) ||
            urlStr.contains("/ajax/", ignoreCase = true) ||
            urlStr.contains(".json", ignoreCase = true)
        val canProbeHeaders = !isApiLike && (
            originalReq.header("Range") != null ||
                isSignedCloud ||
                MEDIA_PATH_HINT.containsMatchIn(urlStr) ||
                originalReq.header("Referer") != null ||
                originalReq.header("Origin") != null
            )

        val cachedStrategy = if (canProbeHeaders) hostStrategyCache[hostLower] else null
        val startStrategy = when {
            isSignedCloud && isGet -> HeaderStrategy.UA_ONLY
            cachedStrategy != null -> cachedStrategy
            else -> HeaderStrategy.ORIGINAL
        }
        val needsCustomSanitize = originalReq.header("Connection") != null ||
            originalReq.header("Keep-Alive") != null ||
            originalReq.header("Accept-Encoding")?.let { !it.equals("identity", ignoreCase = true) } == true
        val initialReq = if (canProbeHeaders && (startStrategy != HeaderStrategy.ORIGINAL || needsCustomSanitize)) {
            applyStrategy(originalReq, startStrategy, stripRange = false)
        } else {
            originalReq
        }

        var response = chain.proceed(initialReq)

        // Retry 416 Range Not Satisfiable once without Range header
        if (response.code == 416 && isGet && !initialReq.header("Range").isNullOrBlank() && !chain.call().isCanceled()) {
            response.close()
            val noRangeReq = applyStrategy(originalReq, startStrategy, stripRange = true)
            response = chain.proceed(noRangeReq)
        }

        val initialCt = response.header("Content-Type").orEmpty().lowercase()
        val isExplicitCfChallenge = response.header("cf-mitigated").equals("challenge", ignoreCase = true)
        val isJsonApi = initialCt.contains("application/json")
        val isHtmlCfChallenge = (initialCt.contains("text/html") || initialCt.contains("application/xhtml")) &&
            runCatching {
                val peek = response.peekBody(8192L).string().lowercase()
                "cf-turnstile" in peek || "challenge-platform" in peek ||
                    "__cf_chl_opt" in peek || "<title>just a moment" in peek
            }.getOrDefault(false)

        if (canProbeHeaders && response.code in listOf(403, 401, 400) &&
            !isExplicitCfChallenge && !isJsonApi && !isHtmlCfChallenge &&
            !chain.call().isCanceled()
        ) {
            val fallbacks = listOf(
                HeaderStrategy.NO_ORIGIN,
                HeaderStrategy.REFERER_ONLY,
                HeaderStrategy.UA_ONLY,
                HeaderStrategy.STREAM_ORIGIN,
                HeaderStrategy.ORIGINAL,
            ).filter { it != startStrategy }
            for (strategy in fallbacks) {
                if (chain.call().isCanceled()) break
                val candidateReq = applyStrategy(originalReq, strategy, stripRange = false)
                val candidateResp = runCatching { chain.proceed(candidateReq) }.getOrNull() ?: continue
                if (candidateResp.isSuccessful) {
                    response.close()
                    hostStrategyCache[hostLower] = strategy
                    response = candidateResp
                    break
                } else {
                    candidateResp.close()
                }
            }
        }

        if (!response.isSuccessful) return response
        val body = response.body ?: return response
        if (body.contentLength() == 0L) return response

        val rawContentType = response.header("Content-Type").orEmpty().lowercase()
        if (rawContentType.startsWith("audio/") ||
            rawContentType.contains("dash+xml") ||
            rawContentType.contains("application/json") ||
            rawContentType.contains("text/vtt") ||
            rawContentType.contains("application/x-subrip") ||
            hostLower.contains("r2.cloudflarestorage.com") ||
            hostLower.contains("pixeldrain.") ||
            hostLower.contains("r2.dev") ||
            queryLower.contains("x-amz-signature=")
        ) {
            return response
        }

        val isMpegUrlDeclared = rawContentType.contains("mpegurl")
        val isVideoMp2tDeclared = rawContentType.contains("mp2t")
        if (rawContentType.startsWith("video/") && !isVideoMp2tDeclared) {
            return response
        }

        val isHtmlDeclared = rawContentType.contains("text/html") || rawContentType.contains("application/xhtml")
        val mightBeDisguisedMedia =
            isMpegUrlDeclared ||
                isVideoMp2tDeclared ||
                rawContentType.isBlank() ||
                rawContentType.startsWith("image/") ||
                rawContentType.startsWith("text/") ||
                rawContentType.contains("octet-stream") ||
                rawContentType.contains("javascript") ||
                DISGUISED_EXT_HINT.containsMatchIn(urlStr) ||
                (isHtmlDeclared && canProbeHeaders)

        if (!mightBeDisguisedMedia) return response

        return try {
            val source = body.source()
            source.request(PEEK_BYTES)
            val buffered = source.buffer
            val available = minOf(buffered.size, PEEK_BYTES).toInt()
            if (available < 8) return response

            if (isVideoMp2tDeclared && buffered.size > 0L && buffered[0L] == TS_SYNC_BYTE) {
                return response
            }

            val sample = buffered.clone().readByteArray(available.toLong())
            if (isHtmlDeclared && looksLikeHtmlDocument(sample)) {
                return response
            }

            val extM3uOffset = findExtM3uOffset(sample)
            if (extM3uOffset >= 0) {
                if (extM3uOffset > 0) source.skip(extM3uOffset.toLong())
                val origLen = body.contentLength()
                if (hasDuplicateExtM3uHeader(sample, extM3uOffset)) {
                    val exceedsMax = source.request(MAX_PLAYLIST_DEDUPE_BYTES + 1L)
                    if (!exceedsMax && source.buffer.size <= MAX_PLAYLIST_DEDUPE_BYTES) {
                        val cleaned = collapseDuplicateExtM3u(source.readUtf8())
                        val bytes = cleaned.toByteArray(Charsets.UTF_8)
                        return response.newBuilder()
                            .removeHeader("Content-Encoding")
                            .header("Content-Type", "application/vnd.apple.mpegurl; charset=utf-8")
                            .header("Content-Length", bytes.size.toString())
                            .body(Buffer().write(bytes).asResponseBody(HLS_MIME, bytes.size.toLong()))
                            .build()
                    }
                }
                val adjustedLen = if (origLen > extM3uOffset) origLen - extM3uOffset else -1L
                val builder = response.newBuilder()
                    .removeHeader("Content-Encoding")
                    .header("Content-Type", "application/vnd.apple.mpegurl; charset=utf-8")
                if (extM3uOffset > 0) builder.removeHeader("Content-Range")
                if (adjustedLen >= 0L) builder.header("Content-Length", adjustedLen.toString())
                else builder.removeHeader("Content-Length")
                return builder
                    .body(PassThroughSource(source).buffer().asResponseBody(HLS_MIME, adjustedLen))
                    .build()
            }

            if (isMpegUrlDeclared || isHtmlDeclared) return response

            if (looksLikeMp4(sample)) {
                return response.newBuilder()
                    .header("Content-Type", "video/mp4")
                    .body(PassThroughSource(source).buffer().asResponseBody(MP4_MIME, body.contentLength()))
                    .build()
            }

            if (looksLikeEbml(sample)) {
                return response.newBuilder()
                    .header("Content-Type", "video/x-matroska")
                    .body(PassThroughSource(source).buffer().asResponseBody(MKV_MIME, body.contentLength()))
                    .build()
            }

            val tsOffset = findVerifiedTsSyncOffset(sample)
            if (tsOffset >= 0) {
                if (tsOffset > 0) source.skip(tsOffset.toLong())
                val origLen = body.contentLength()
                val adjustedLen = if (origLen > tsOffset) origLen - tsOffset else -1L
                val builder = response.newBuilder()
                    .removeHeader("Content-Encoding")
                    .header("Content-Type", "video/mp2t")
                if (tsOffset > 0) builder.removeHeader("Content-Range")
                if (adjustedLen >= 0L) builder.header("Content-Length", adjustedLen.toString())
                else builder.removeHeader("Content-Length")
                return builder
                    .body(PassThroughSource(source).buffer().asResponseBody(TS_MIME, adjustedLen))
                    .build()
            }

            response
        } catch (_: Throwable) {
            response
        }
    }

    private fun applyStrategy(
        baseReq: Request,
        strategy: HeaderStrategy,
        stripRange: Boolean,
    ): Request {
        val builder = baseReq.newBuilder()
        val urlStr = baseReq.url.toString()
        val explicitUa = baseReq.header("User-Agent")?.trim()?.takeIf { it.isNotBlank() }
        val existingRef = baseReq.header("Referer")?.takeIf { it.isNotBlank() }

        builder.removeHeader("Connection")
        builder.removeHeader("Keep-Alive")
        baseReq.header("Accept-Encoding")?.let { enc ->
            if (!enc.equals("identity", ignoreCase = true)) builder.removeHeader("Accept-Encoding")
        }

        builder.header("User-Agent", explicitUa ?: Http.UA)
        if (baseReq.header("Accept").isNullOrBlank()) {
            builder.header("Accept", "*/*")
        }
        if (stripRange) builder.removeHeader("Range")

        when (strategy) {
            HeaderStrategy.ORIGINAL -> Unit
            HeaderStrategy.NO_ORIGIN -> builder.removeHeader("Origin")
            HeaderStrategy.REFERER_ONLY -> {
                builder.removeHeader("Origin")
                if (!existingRef.isNullOrBlank()) builder.header("Referer", existingRef)
            }
            HeaderStrategy.UA_ONLY -> {
                builder.removeHeader("Origin")
                builder.removeHeader("Referer")
            }
            HeaderStrategy.STREAM_ORIGIN -> {
                val streamOrigin = runCatching {
                    val u = URI(urlStr)
                    val p = u.port
                    if (p > 0 && p != 80 && p != 443) "${u.scheme}://${u.host}:$p" else "${u.scheme}://${u.host}"
                }.getOrNull()
                if (!streamOrigin.isNullOrBlank()) {
                    builder.header("Referer", "$streamOrigin/")
                    builder.header("Origin", streamOrigin)
                }
            }
        }
        return builder.build()
    }

    private fun looksLikeHtmlDocument(bytes: ByteArray): Boolean {
        val head = String(bytes, 0, minOf(bytes.size, 256), Charsets.UTF_8).trimStart().lowercase()
        return head.startsWith("<!doctype html") ||
            head.startsWith("<html") ||
            head.startsWith("<head") ||
            head.startsWith("<body") ||
            head.startsWith("<script")
    }

    private fun hasDuplicateExtM3uHeader(bytes: ByteArray, firstOffset: Int): Boolean {
        val sub = String(bytes, firstOffset, minOf(bytes.size - firstOffset, 128), Charsets.UTF_8)
        return Regex("""^#EXTM3U(?:\s+#EXTM3U)+""").containsMatchIn(sub)
    }

    private fun collapseDuplicateExtM3u(playlist: String): String {
        val trimmed = playlist.trimStart('\uFEFF', ' ', '\t', '\r', '\n')
        return trimmed.replace(Regex("""^#EXTM3U(?:\s*[\r\n]+\s*#EXTM3U)+"""), "#EXTM3U")
    }

    private fun findExtM3uOffset(bytes: ByteArray): Int {
        var i = 0
        if (bytes.size >= 3 &&
            bytes[0] == 0xEF.toByte() &&
            bytes[1] == 0xBB.toByte() &&
            bytes[2] == 0xBF.toByte()
        ) {
            i = 3
        }
        val limit = minOf(bytes.size - 7, 512)
        if (limit < i) return -1
        for (pos in i..limit) {
            if (bytes[pos] == '#'.code.toByte() &&
                bytes[pos + 1] == 'E'.code.toByte() &&
                bytes[pos + 2] == 'X'.code.toByte() &&
                bytes[pos + 3] == 'T'.code.toByte() &&
                bytes[pos + 4] == 'M'.code.toByte() &&
                bytes[pos + 5] == '3'.code.toByte() &&
                bytes[pos + 6] == 'U'.code.toByte()
            ) {
                return pos
            }
        }
        return -1
    }

    private fun looksLikeMp4(bytes: ByteArray): Boolean {
        if (bytes.size < 12) return false
        return bytes[4] == 'f'.code.toByte() &&
            bytes[5] == 't'.code.toByte() &&
            bytes[6] == 'y'.code.toByte() &&
            bytes[7] == 'p'.code.toByte()
    }

    private fun looksLikeEbml(bytes: ByteArray): Boolean {
        if (bytes.size < 4) return false
        return bytes[0] == 0x1A.toByte() &&
            bytes[1] == 0x45.toByte() &&
            bytes[2] == 0xDF.toByte() &&
            bytes[3] == 0xA3.toByte()
    }

    private fun findVerifiedTsSyncOffset(bytes: ByteArray): Int {
        val maxOff = minOf(MAX_PREFIX_SCAN, bytes.size - TS_PACKET_SIZE * 2 - 1)
        if (maxOff < 0) return -1
        for (off in 0..maxOff) {
            if (bytes[off] == TS_SYNC_BYTE &&
                bytes[off + TS_PACKET_SIZE] == TS_SYNC_BYTE &&
                bytes[off + TS_PACKET_SIZE * 2] == TS_SYNC_BYTE
            ) {
                return off
            }
        }
        return -1
    }

    private class PassThroughSource(delegate: Source) : ForwardingSource(delegate) {
        override fun read(sink: Buffer, byteCount: Long): Long = super.read(sink, byteCount)
    }
}
