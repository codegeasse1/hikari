// SPDX-License-Identifier: GPL-3.0-or-later
package com.hikari.app.universal

import com.hikari.core.network.UniversalCookieJar
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import java.net.URI
import java.util.concurrent.ConcurrentHashMap

/**
 * ExoPlayer OkHttp Interceptor that permanently fixes `Stream Playback Error: Source error` on
 * anime and movie CDNs (MegaVid, JWPlayer/JWPLTX, FileMoon, StreamWish, VidHide, RabbitStream, Kwik):
 *
 * 1. **Disguised MPEG-TS Unwrapper**: Strips fake PNG/GIF/JPEG/BMP/zero preambles before the
 *    verified `0x47` 188-byte MPEG-TS sync pattern and rewrites `Content-Type: video/mp2t`.
 * 2. **Disguised HLS Manifest Normalizer**: Detects `#EXTM3U` playlists served as `.txt`, `.jpg`,
 *    `.png`, or `text/plain` (including UTF-8 BOM), strips leading BOM/junk, and forces
 *    `Content-Type: application/vnd.apple.mpegurl; charset=utf-8`.
 * 3. **Adaptive 403 / 401 / 400 / 416 Header Self-Healing + CookieManager Bridge**: Automatically
 *    attaches WebView cookies when missing, retries `416 Range Not Satisfiable` without `Range`,
 *    and retries `403`/`401` CDN rejections across clean fallback header profiles (stripping toxic
 *    `Origin` or cross-site `Referer`, or using stream-host origin) while caching the winning
 *    strategy per CDN host.
 */
class DisguisedHlsMediaInterceptor : Interceptor {

    private enum class HeaderStrategy {
        ORIGINAL,
        REFERER_ONLY,
        UA_ONLY,
        STREAM_ORIGIN
    }

    companion object {
        private const val TS_SYNC_BYTE: Byte = 0x47
        private const val TS_PACKET_SIZE = 188
        private const val MAX_TS_PREAMBLE_SEARCH = 2048
        private const val MAX_BUFFERABLE_MEDIA_BYTES = 14_000_000L
        private const val DEFAULT_UA =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/134.0.0.0 Safari/537.36"

        private val hostStrategyCache = ConcurrentHashMap<String, HeaderStrategy>()
    }

    override fun intercept(chain: Interceptor.Chain): Response {
        val originalReq = chain.request()
        val host = originalReq.url.host.lowercase()
        val cachedStrategy = hostStrategyCache[host]

        val initialReq = applyStrategy(
            baseReq = originalReq,
            strategy = cachedStrategy ?: HeaderStrategy.ORIGINAL,
            stripRange = false
        )
        var resp = chain.proceed(initialReq)

        // Retry 416 Range Not Satisfiable without Range header
        if (resp.code == 416 && !initialReq.header("Range").isNullOrBlank()) {
            resp.close()
            val noRangeReq = applyStrategy(
                baseReq = originalReq,
                strategy = cachedStrategy ?: HeaderStrategy.ORIGINAL,
                stripRange = true
            )
            resp = chain.proceed(noRangeReq)
        }

        // Skip media CDN header retries for Cloudflare/WAF or HTML/JSON API responses so
        // novel/manga/web scrapers don't burn 4x redundant round-trips on a 403 challenge.
        val initialCt = resp.header("Content-Type").orEmpty().lowercase()
        val isWafOrDocument = !resp.header("cf-mitigated").isNullOrBlank() ||
            resp.header("Server").orEmpty().contains("cloudflare", ignoreCase = true) ||
            initialCt.contains("text/html") ||
            initialCt.contains("application/xhtml") ||
            initialCt.contains("application/json")

        // Adaptive CDN header self-healing on 403 / 401 / 400 for media streams only
        if (resp.code in listOf(403, 401, 400) && !isWafOrDocument) {
            val fallbacks = listOf(
                HeaderStrategy.REFERER_ONLY,
                HeaderStrategy.UA_ONLY,
                HeaderStrategy.STREAM_ORIGIN,
                HeaderStrategy.ORIGINAL
            ).filter { it != cachedStrategy }

            for (strategy in fallbacks) {
                val candidateReq = applyStrategy(
                    baseReq = originalReq,
                    strategy = strategy,
                    stripRange = false
                )
                val candidateResp = runCatching { chain.proceed(candidateReq) }.getOrNull()
                if (candidateResp != null) {
                    if (candidateResp.isSuccessful) {
                        resp.close()
                        hostStrategyCache[host] = strategy
                        resp = candidateResp
                        break
                    } else {
                        candidateResp.close()
                    }
                }
            }
        }

        val body = resp.body ?: return resp
        val rawCt = resp.header("Content-Type").orEmpty().lowercase()
        val contentLength = resp.header("Content-Length")?.toLongOrNull() ?: -1L
        val pathLower = originalReq.url.encodedPath.lowercase()

        val looksLikeLargeProgressiveMovie = contentLength > MAX_BUFFERABLE_MEDIA_BYTES &&
            (rawCt.startsWith("video/mp4") || rawCt.startsWith("video/x-matroska") || rawCt.startsWith("video/webm")) &&
            !pathLower.endsWith(".ts") &&
            !pathLower.endsWith(".png") &&
            !pathLower.endsWith(".jpg") &&
            !pathLower.endsWith(".jpeg") &&
            !pathLower.endsWith(".gif") &&
            !pathLower.endsWith(".txt")

        if (looksLikeLargeProgressiveMovie) {
            return resp
        }

        val peekBytes = runCatching { resp.peekBody(4096L).bytes() }.getOrNull() ?: return resp
        if (peekBytes.isEmpty()) return resp

        val headText = String(peekBytes, Charsets.UTF_8)
            .trimStart('\uFEFF', ' ', '\t', '\r', '\n')

        // Case 1: Disguised or BOM-prefixed HLS Manifest (#EXTM3U)
        val isManifest = headText.startsWith("#EXTM3U") ||
            headText.take(256).contains("#EXTM3U") ||
            rawCt.contains("mpegurl")

        if (isManifest && (contentLength <= 4_000_000L)) {
            val fullText = body.string()
            val m3uIndex = fullText.indexOf("#EXTM3U")
            val cleanedText = if (m3uIndex > 0 && m3uIndex < 512) {
                fullText.substring(m3uIndex)
            } else {
                fullText.trimStart('\uFEFF', ' ', '\t', '\r', '\n')
            }
            val newBody = cleanedText.toResponseBody("application/vnd.apple.mpegurl; charset=utf-8".toMediaType())
            return resp.newBuilder()
                .removeHeader("Content-Length")
                .removeHeader("Content-Encoding")
                .header("Content-Type", "application/vnd.apple.mpegurl; charset=utf-8")
                .body(newBody)
                .build()
        }

        // Case 2: Disguised MPEG-TS segment (e.g. fake PNG/GIF/JPEG header or image/* Content-Type)
        val tsOffset = findVerifiedTsSyncOffset(peekBytes)
        val needsTsRewrite = tsOffset > 0 || (
            tsOffset == 0 && (
                rawCt.startsWith("image/") ||
                    rawCt.startsWith("text/") ||
                    rawCt.contains("octet-stream") ||
                    rawCt.isBlank() ||
                    pathLower.endsWith(".png") ||
                    pathLower.endsWith(".jpg") ||
                    pathLower.endsWith(".jpeg") ||
                    pathLower.endsWith(".gif") ||
                    pathLower.endsWith(".webp") ||
                    pathLower.endsWith(".txt") ||
                    pathLower.endsWith(".css") ||
                    pathLower.endsWith(".js")
                )
            )

        if (needsTsRewrite && (contentLength <= MAX_BUFFERABLE_MEDIA_BYTES)) {
            val fullBytes = body.bytes()
            val verifiedOffset = if (tsOffset >= 0) tsOffset else findVerifiedTsSyncOffset(fullBytes)
            val cleanSlice = if (verifiedOffset > 0 && verifiedOffset < fullBytes.size) {
                fullBytes.copyOfRange(verifiedOffset, fullBytes.size)
            } else {
                fullBytes
            }
            val newBody = cleanSlice.toResponseBody("video/mp2t".toMediaType())
            return resp.newBuilder()
                .removeHeader("Content-Length")
                .removeHeader("Content-Encoding")
                .header("Content-Type", "video/mp2t")
                .body(newBody)
                .build()
        }

        return resp
    }

    private fun applyStrategy(
        baseReq: Request,
        strategy: HeaderStrategy,
        stripRange: Boolean
    ): Request {
        val builder = baseReq.newBuilder()
        val urlStr = baseReq.url.toString()
        val solvedUa = UniversalCookieJar.getUserAgentForHost(urlStr)
        val existingUa = solvedUa
            ?: baseReq.header("User-Agent")?.takeIf { it.isNotBlank() }
            ?: UniversalCookieJar.getEffectiveUserAgent(urlStr)
        val existingRef = baseReq.header("Referer")?.takeIf { it.isNotBlank() }

        builder.header("User-Agent", existingUa)
        if (baseReq.header("Accept").isNullOrBlank()) {
            builder.header("Accept", "*/*")
        }

        if (stripRange) {
            builder.removeHeader("Range")
        }

        when (strategy) {
            HeaderStrategy.ORIGINAL -> {
                // Preserve caller's Referer/Origin as-is
            }
            HeaderStrategy.REFERER_ONLY -> {
                builder.removeHeader("Origin")
                if (!existingRef.isNullOrBlank()) {
                    builder.header("Referer", existingRef)
                }
            }
            HeaderStrategy.UA_ONLY -> {
                builder.removeHeader("Origin")
                builder.removeHeader("Referer")
            }
            HeaderStrategy.STREAM_ORIGIN -> {
                val streamOrigin = runCatching {
                    val u = URI(urlStr)
                    "${u.scheme}://${u.authority}"
                }.getOrNull()
                if (!streamOrigin.isNullOrBlank()) {
                    builder.header("Referer", "$streamOrigin/")
                    builder.header("Origin", streamOrigin)
                }
            }
        }

        return builder.build()
    }

    private fun findVerifiedTsSyncOffset(buf: ByteArray): Int {
        val maxOff = minOf(MAX_TS_PREAMBLE_SEARCH, buf.size - TS_PACKET_SIZE * 2 - 1)
        if (maxOff < 0) return -1
        for (off in 0..maxOff) {
            if (buf[off] == TS_SYNC_BYTE &&
                buf[off + TS_PACKET_SIZE] == TS_SYNC_BYTE &&
                buf[off + TS_PACKET_SIZE * 2] == TS_SYNC_BYTE
            ) {
                return off
            }
        }
        return -1
    }
}
