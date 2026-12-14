package com.hikari.app.player

import android.util.Base64
import com.hikari.app.data.Logs
import com.hikari.app.net.HlsPlaylistCleaner
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.URI
import java.nio.charset.StandardCharsets
import java.util.Collections
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger

/**
 * Local loopback HTTP relay for [MpvEngine].
 *
 * ExoPlayer routes every request through [com.hikari.app.net.PlayerHttp.client]
 * (DoH DNS, Cloudflare clearance, cookie jar, CloneHosts, redirect-cookie
 * capture, HLS ad stripping, and extension video interceptors). libmpv/FFmpeg
 * otherwise uses its own C HTTP/DNS stack and misses all of that — and chokes
 * on HLS streams whose segments are disguised as `.jpg`/`.png`/`.webp`/`.html`
 * or carry prepended fake image headers.
 *
 * This lightweight relay binds once on `127.0.0.1` (random port), proxies
 * requests through the session's [OkHttpClient] with byte-exact `Range`
 * forwarding for seeking, cleans and rewrites HLS manifests so every sub-fetch
 * stays on the relay, and unwraps disguised image-prefixed MPEG-TS / fMP4
 * segments on the fly.
 */
object MpvHttpProxy {

    private enum class Kind { ENTRY, PLAYLIST, SEGMENT, GENERIC }

    private class CachedManifest(
        val body: ByteArray,
        val contentType: String,
        val storedAt: Long,
    )

    private class Session(
        val id: String,
        val baseUrl: String,
        val client: OkHttpClient,
        val headers: Map<String, String>,
        val userAgent: String,
        val isM3u8: Boolean,
        val isMpd: Boolean,
    ) {
        @Volatile var lastManifestUrl: String = baseUrl
        val lastHttpError = AtomicInteger(0)
        val inFlight: MutableSet<Call> = Collections.newSetFromMap(ConcurrentHashMap())
        val segmentCalls: MutableSet<Call> = Collections.newSetFromMap(ConcurrentHashMap())
        val manifestCache = ConcurrentHashMap<String, CachedManifest>()
    }

    private const val MANIFEST_CACHE_TTL_MS = 25_000L
    private const val MANIFEST_CACHE_MAX = 64

    private val sessions = ConcurrentHashMap<String, Session>()
    private val serverLock = Any()
    @Volatile private var serverSocket: ServerSocket? = null
    @Volatile private var boundPort: Int = -1
    private val workers = Executors.newCachedThreadPool { r ->
        Thread(r, "hikari-mpv-proxy").apply { isDaemon = true }
    }

    fun isOwnProxyUrl(url: String): Boolean {
        val port = boundPort
        if (port <= 0) return false
        return url.startsWith("http://127.0.0.1:$port/", ignoreCase = true) ||
            url.startsWith("http://localhost:$port/", ignoreCase = true)
    }

    fun lastHttpError(sessionId: String?): Int =
        sessionId?.let { sessions[it]?.lastHttpError?.get() } ?: 0

    fun register(
        url: String,
        client: OkHttpClient,
        headers: Map<String, String>,
        userAgent: String,
        isM3u8: Boolean,
        isMpd: Boolean,
    ): Pair<String, String>? {
        val port = ensureStarted() ?: return null
        val id = UUID.randomUUID().toString().replace("-", "").take(16)
        // Give each MPV proxy session its own Dispatcher headroom so seeks and
        // segment fetches never queue behind PlayerHttp background probes.
        val dedicatedClient = client.newBuilder()
            .dispatcher(
                okhttp3.Dispatcher().apply {
                    maxRequests = 64
                    maxRequestsPerHost = 24
                }
            )
            .build()
        val session = Session(id, url, dedicatedClient, headers, userAgent, isM3u8, isMpd)
        sessions[id] = session
        val name = entryFileName(url, isM3u8, isMpd)
        return id to "http://127.0.0.1:$port/m/$id/$name"
    }

    fun unregister(sessionId: String?) {
        if (sessionId.isNullOrBlank()) return
        val s = sessions.remove(sessionId) ?: return
        for (call in s.inFlight) {
            runCatching { call.cancel() }
        }
        s.inFlight.clear()
        s.segmentCalls.clear()
    }

    /** Aborts in-flight segment fetches (e.g. when seeking far ahead) so the
     *  new segment at the seek target does not wait behind stale ones. */
    fun cancelSegments(sessionId: String?) {
        if (sessionId.isNullOrBlank()) return
        val s = sessions[sessionId] ?: return
        for (call in s.segmentCalls) {
            runCatching { call.cancel() }
        }
    }

    private fun ensureStarted(): Int? {
        val existing = boundPort
        if (existing > 0 && serverSocket?.isClosed == false) return existing
        synchronized(serverLock) {
            if (boundPort > 0 && serverSocket?.isClosed == false) return boundPort
            return runCatching {
                val ss = ServerSocket(0, 64, InetAddress.getByName("127.0.0.1"))
                serverSocket = ss
                boundPort = ss.localPort
                val acceptThread = Thread({
                    while (!ss.isClosed) {
                        val sock = runCatching { ss.accept() }.getOrNull() ?: break
                        workers.execute { handleSocket(sock) }
                    }
                }, "hikari-mpv-proxy-accept").apply { isDaemon = true }
                acceptThread.start()
                boundPort
            }.onFailure {
                Logs.log("MpvProxy", "bind failed: ${it.message}")
            }.getOrNull()
        }
    }

    private fun entryFileName(url: String, isM3u8: Boolean, isMpd: Boolean): String {
        val path = url.substringBefore('?').substringBefore('#').lowercase(Locale.ROOT)
        return when {
            isM3u8 || path.endsWith(".m3u8") -> "master.m3u8"
            isMpd || path.endsWith(".mpd") -> "manifest.mpd"
            path.endsWith(".mp4") -> "stream.mp4"
            path.endsWith(".mkv") -> "stream.mkv"
            path.endsWith(".webm") -> "stream.webm"
            path.endsWith(".ts") -> "stream.ts"
            path.endsWith(".m4s") -> "stream.m4s"
            path.endsWith(".avi") -> "stream.avi"
            path.endsWith(".mov") -> "stream.mov"
            path.endsWith(".flv") -> "stream.flv"
            path.endsWith(".aac") -> "stream.aac"
            path.endsWith(".mp3") -> "stream.mp3"
            else -> "stream"
        }
    }

    private fun handleSocket(socket: Socket) {
        try {
            socket.soTimeout = 30_000
            val input = BufferedInputStream(socket.getInputStream(), 16 * 1024)
            val output = socket.getOutputStream()

            val requestLine = readAsciiLine(input) ?: return
            val parts = requestLine.split(' ')
            if (parts.size < 2) return
            val method = parts[0].uppercase(Locale.ROOT)
            val target = parts[1]

            val reqHeaders = HashMap<String, String>()
            while (true) {
                val line = readAsciiLine(input) ?: break
                if (line.isEmpty()) break
                val colon = line.indexOf(':')
                if (colon > 0) {
                    val k = line.substring(0, colon).trim()
                    val v = line.substring(colon + 1).trim()
                    reqHeaders[k.lowercase(Locale.ROOT)] = v
                }
            }

            if (method != "GET" && method != "HEAD") {
                sendSimple(output, 405, "Method Not Allowed")
                return
            }

            val resolved = resolveTarget(target)
            if (resolved == null) {
                sendSimple(output, 404, "Not Found")
                return
            }
            val (session, upstreamUrl, kind) = resolved

            val rangeHeader = reqHeaders["range"]
            val ifRangeHeader = reqHeaders["if-range"]
            val rangeFromZeroInitial = rangeHeader.isNullOrBlank() ||
                rangeHeader.trim().equals("bytes=0-", ignoreCase = true)
            if (method == "GET" && rangeFromZeroInitial && (kind == Kind.PLAYLIST || (kind == Kind.ENTRY && (session.isM3u8 || session.isMpd)))) {
                val cached = session.manifestCache[upstreamUrl]
                if (cached != null && System.currentTimeMillis() - cached.storedAt < MANIFEST_CACHE_TTL_MS) {
                    writeHeaders(
                        output,
                        200,
                        "OK",
                        cached.contentType,
                        cached.body.size.toLong(),
                        null,
                        null,
                    )
                    output.write(cached.body)
                    output.flush()
                    return
                }
            }
            val reqBuilder = Request.Builder().url(upstreamUrl)
            if (method == "HEAD") reqBuilder.head() else reqBuilder.get()

            var hasUa = false
            for ((k, v) in session.headers) {
                val lower = k.lowercase(Locale.ROOT)
                if (lower == "host" || lower == "connection" || lower == "content-length" ||
                    lower == "range" || lower == "if-range" || lower == "accept-encoding"
                ) continue
                if (lower == "user-agent") hasUa = true
                runCatching { reqBuilder.header(k, v) }
            }
            if (!hasUa && session.userAgent.isNotBlank()) {
                runCatching { reqBuilder.header("User-Agent", session.userAgent) }
            }
            if (!rangeHeader.isNullOrBlank()) {
                reqBuilder.header("Range", rangeHeader)
            }
            if (!ifRangeHeader.isNullOrBlank()) {
                reqBuilder.header("If-Range", ifRangeHeader)
            }
            // Request raw bytes when byte-ranges or media segments are fetched so
            // Content-Length and Content-Range remain exact.
            if (!rangeHeader.isNullOrBlank() || kind == Kind.SEGMENT || kind == Kind.GENERIC) {
                reqBuilder.header("Accept-Encoding", "identity")
            }

            val call = session.client.newCall(reqBuilder.build())
            session.inFlight.add(call)
            if (kind == Kind.SEGMENT || (kind == Kind.ENTRY && (!rangeHeader.isNullOrBlank() || (!session.isM3u8 && !session.isMpd)))) {
                session.segmentCalls.add(call)
            }
            try {
                call.execute().use { resp ->
                    val code = resp.code
                    val msg = resp.message.ifBlank { statusText(code) }
                    val ctHeader = resp.header("Content-Type")
                    val ctLower = ctHeader?.lowercase(Locale.ROOT).orEmpty()
                    val contentRange = resp.header("Content-Range")
                    val rawAcceptRanges = resp.header("Accept-Ranges")
                    val acceptRanges = when {
                        !rawAcceptRanges.isNullOrBlank() -> rawAcceptRanges
                        code == 206 || !contentRange.isNullOrBlank() -> "bytes"
                        else -> null
                    }
                    val contentLength = resp.header("Content-Length")?.toLongOrNull()

                    if (!resp.isSuccessful && code != 206) {
                        session.lastHttpError.set(code)
                        val errBody = runCatching {
                            resp.body?.byteStream()?.use { readAtMost(it, 2048) }
                        }.getOrNull() ?: ByteArray(0)
                        writeHeaders(
                            output,
                            code,
                            msg,
                            ctHeader ?: "text/plain",
                            errBody.size.toLong(),
                            null,
                            null,
                        )
                        if (method != "HEAD" && errBody.isNotEmpty()) output.write(errBody)
                        output.flush()
                        return
                    }

                    if (method == "HEAD") {
                        val safeCt = if (ctLower.startsWith("image/") && kind == Kind.SEGMENT) {
                            "video/mp2t"
                        } else ctHeader
                        writeHeaders(output, code, msg, safeCt, contentLength, acceptRanges, contentRange)
                        output.flush()
                        return
                    }

                    val body = resp.body
                    if (body == null) {
                        writeHeaders(output, code, msg, ctHeader, 0L, acceptRanges, contentRange)
                        output.flush()
                        return
                    }

                    val finalUrl = resp.request.url.toString()
                    val rangeFromZero = rangeHeader.isNullOrBlank() ||
                        rangeHeader.trim().equals("bytes=0-", ignoreCase = true)

                    val maybePlaylist = rangeFromZero && (
                        kind == Kind.PLAYLIST ||
                            (kind == Kind.ENTRY && (session.isM3u8 || ctLower.contains("mpegurl") ||
                                ctLower.contains("m3u8") ||
                                finalUrl.substringBefore('?').endsWith(".m3u8", ignoreCase = true) ||
                                finalUrl.contains("/hls/", ignoreCase = true) ||
                                ctLower.contains("octet-stream") ||
                                ctLower.startsWith("text/") || ctLower.isEmpty())) ||
                            (kind == Kind.SEGMENT && (ctLower.contains("mpegurl") || ctLower.contains("m3u8")))
                        )

                    val maybeDash = rangeFromZero && kind == Kind.ENTRY && (
                        session.isMpd || ctLower.contains("dash+xml") ||
                            finalUrl.substringBefore('?').endsWith(".mpd", ignoreCase = true)
                        )

                    val bodyStream = body.byteStream()
                    if (maybePlaylist || maybeDash || kind == Kind.SEGMENT ||
                        (kind == Kind.ENTRY && rangeFromZero && ctLower.startsWith("image/"))
                    ) {
                        val head = readAtMost(bodyStream, 4096)
                        if (maybePlaylist && looksLikeM3u8(head)) {
                            val rest = readAtMost(bodyStream, 8 * 1024 * 1024 - head.size)
                            val full = ByteArray(head.size + rest.size)
                            System.arraycopy(head, 0, full, 0, head.size)
                            System.arraycopy(rest, 0, full, head.size, rest.size)
                            val rawText = String(full, StandardCharsets.UTF_8)
                            val cleaned = runCatching {
                                HlsPlaylistCleaner.clean(rawText, finalUrl).text
                            }.getOrDefault(rawText)
                            session.lastManifestUrl = finalUrl
                            val rewritten = rewriteM3u8(cleaned, finalUrl, session.id)
                            val outBytes = rewritten.toByteArray(StandardCharsets.UTF_8)
                            if (session.manifestCache.size >= MANIFEST_CACHE_MAX) {
                                session.manifestCache.clear()
                            }
                            session.manifestCache[upstreamUrl] = CachedManifest(
                                outBytes,
                                "application/vnd.apple.mpegurl",
                                System.currentTimeMillis(),
                            )
                            writeHeaders(
                                output,
                                200,
                                "OK",
                                "application/vnd.apple.mpegurl",
                                outBytes.size.toLong(),
                                null,
                                null,
                            )
                            output.write(outBytes)
                            output.flush()
                            return
                        }

                        if (maybeDash && looksLikeXml(head)) {
                            val rest = readAtMost(bodyStream, 4 * 1024 * 1024 - head.size)
                            val full = ByteArray(head.size + rest.size)
                            System.arraycopy(head, 0, full, 0, head.size)
                            System.arraycopy(rest, 0, full, head.size, rest.size)
                            val rawText = String(full, StandardCharsets.UTF_8)
                            session.lastManifestUrl = finalUrl
                            val rewritten = rewriteMpdBaseUrls(rawText, finalUrl, session.id)
                            val outBytes = rewritten.toByteArray(StandardCharsets.UTF_8)
                            if (session.manifestCache.size >= MANIFEST_CACHE_MAX) {
                                session.manifestCache.clear()
                            }
                            session.manifestCache[upstreamUrl] = CachedManifest(
                                outBytes,
                                "application/dash+xml",
                                System.currentTimeMillis(),
                            )
                            writeHeaders(
                                output,
                                200,
                                "OK",
                                "application/dash+xml",
                                outBytes.size.toLong(),
                                null,
                                null,
                            )
                            output.write(outBytes)
                            output.flush()
                            return
                        }

                        // Binary stream (segment or progressive). Check for disguised
                        // image-wrapped TS / fMP4 segments before writing headers.
                        val (skip, sniffedMime) = if (kind == Kind.SEGMENT || ctLower.startsWith("image/")) {
                            unwrapDisguisedMedia(head, ctLower)
                        } else {
                            0 to null
                        }
                        val outCt = sniffedMime ?: if (ctLower.startsWith("image/")) {
                            "application/octet-stream"
                        } else ctHeader
                        val outLen = contentLength?.let { (it - skip).coerceAtLeast(0L) }
                        val outRange = if (skip == 0) contentRange else null
                        writeHeaders(output, code, msg, outCt, outLen, acceptRanges, outRange)
                        if (head.size > skip) {
                            output.write(head, skip, head.size - skip)
                        }
                        copyStream(bodyStream, output)
                        output.flush()
                        return
                    }

                    // Fast zero-probe streaming path (progressive MP4/MKV seeks, keys, etc.)
                    writeHeaders(output, code, msg, ctHeader, contentLength, acceptRanges, contentRange)
                    copyStream(bodyStream, output)
                    output.flush()
                }
            } finally {
                session.inFlight.remove(call)
                session.segmentCalls.remove(call)
            }
        } catch (_: IOException) {
            // Client closed socket (seek/stop) or upstream dropped.
        } catch (t: Throwable) {
            Logs.log("MpvProxy", "serve error: ${t.message}")
        } finally {
            runCatching { socket.close() }
        }
    }

    private fun resolveTarget(target: String): Triple<Session, String, Kind>? {
        val clean = target.removePrefix("/")
        val segs = clean.split('/', limit = 3)
        if (segs.size < 3) return null
        val prefix = segs[0]
        val sid = segs[1]
        val rest = segs[2]
        val session = sessions[sid] ?: return null
        return when (prefix) {
            "m" -> {
                val entryName = entryFileName(session.baseUrl, session.isM3u8, session.isMpd)
                val restNoQuery = rest.substringBefore('?')
                if (restNoQuery == entryName) {
                    Triple(session, session.baseUrl, Kind.ENTRY)
                } else {
                    val base = session.lastManifestUrl.ifBlank { session.baseUrl }
                    val abs = runCatching { URI(base).resolve(rest).toString() }.getOrNull() ?: return null
                    Triple(session, abs, Kind.GENERIC)
                }
            }
            "p", "s", "k" -> {
                val slash = rest.indexOf('/')
                val headPart = if (slash >= 0) rest.substring(0, slash) else rest
                val tailPart = if (slash >= 0) rest.substring(slash + 1) else ""
                val b64 = headPart.substringBefore('?').substringBefore('.')
                val baseDecoded = decodeUrl(b64) ?: return null
                val url = if (tailPart.isNotEmpty()) {
                    runCatching { URI(baseDecoded).resolve(tailPart).toString() }.getOrNull() ?: return null
                } else {
                    baseDecoded
                }
                val kind = when (prefix) {
                    "p" -> Kind.PLAYLIST
                    "s" -> Kind.SEGMENT
                    else -> Kind.GENERIC
                }
                Triple(session, url, kind)
            }
            else -> null
        }
    }

    private fun encodeProxyUrl(prefix: String, sessionId: String, absUrl: String, extHint: String): String {
        val b64 = Base64.encodeToString(
            absUrl.toByteArray(StandardCharsets.UTF_8),
            Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING,
        )
        return "http://127.0.0.1:$boundPort/$prefix/$sessionId/$b64$extHint"
    }

    private fun decodeUrl(b64: String): String? = runCatching {
        val bytes = Base64.decode(b64, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
        val s = String(bytes, StandardCharsets.UTF_8)
        if (s.startsWith("http://", true) || s.startsWith("https://", true)) s else null
    }.getOrNull()

    private val ATTR_URI_REGEX = Regex("URI=\"([^\"]+)\"")
    private val MPD_BASE_URL_REGEX = Regex("<BaseURL>([^<]+)</BaseURL>", RegexOption.IGNORE_CASE)

    private fun rewriteM3u8(text: String, baseUrl: String, sessionId: String): String {
        val baseUri = runCatching { URI(baseUrl) }.getOrNull()
        val lines = text.lines()
        val out = StringBuilder(text.length + 1024)
        var nextIsVariantPlaylist = false
        for (i in lines.indices) {
            val raw = lines[i].trimEnd('\r')
            if (raw.isBlank()) {
                if (i < lines.lastIndex) out.append('\n')
                continue
            }
            if (raw.startsWith("#")) {
                if (raw.startsWith("#EXT-X-STREAM-INF", ignoreCase = true)) {
                    nextIsVariantPlaylist = true
                }
                val isPlaylistAttrTag = raw.startsWith("#EXT-X-MEDIA", ignoreCase = true) ||
                    raw.startsWith("#EXT-X-I-FRAME-STREAM-INF", ignoreCase = true) ||
                    raw.startsWith("#EXT-X-RENDITION-REPORT", ignoreCase = true)
                val isKeyOrMap = raw.startsWith("#EXT-X-KEY", ignoreCase = true) ||
                    raw.startsWith("#EXT-X-SESSION-KEY", ignoreCase = true) ||
                    raw.startsWith("#EXT-X-MAP", ignoreCase = true)
                val rewrittenLine = if (raw.contains("URI=\"")) {
                    ATTR_URI_REGEX.replace(raw) { m ->
                        val rel = m.groupValues[1]
                        val abs = resolveAgainst(baseUri, rel)
                        if (abs == null) {
                            m.value
                        } else if (isPlaylistAttrTag) {
                            "URI=\"" + encodeProxyUrl("p", sessionId, abs, ".m3u8") + "\""
                        } else if (isKeyOrMap) {
                            "URI=\"" + encodeProxyUrl("k", sessionId, abs, "") + "\""
                        } else {
                            "URI=\"" + encodeProxyUrl("s", sessionId, abs, segmentExt(abs)) + "\""
                        }
                    }
                } else raw
                out.append(rewrittenLine)
            } else {
                val abs = resolveAgainst(baseUri, raw.trim())
                if (abs != null) {
                    if (nextIsVariantPlaylist) {
                        out.append(encodeProxyUrl("p", sessionId, abs, ".m3u8"))
                    } else {
                        out.append(encodeProxyUrl("s", sessionId, abs, segmentExt(abs)))
                    }
                } else {
                    out.append(raw)
                }
                nextIsVariantPlaylist = false
            }
            if (i < lines.lastIndex) out.append('\n')
        }
        return out.toString()
    }

    private fun rewriteMpdBaseUrls(text: String, baseUrl: String, sessionId: String): String {
        val baseUri = runCatching { URI(baseUrl) }.getOrNull()
        return MPD_BASE_URL_REGEX.replace(text) { m ->
            val raw = m.groupValues[1].trim()
            val abs = resolveAgainst(baseUri, raw) ?: return@replace m.value
            val suffix = if (abs.endsWith("/")) "/" else ""
            "<BaseURL>${encodeProxyUrl("k", sessionId, abs, suffix)}</BaseURL>"
        }
    }

    private fun resolveAgainst(baseUri: URI?, raw: String): String? {
        if (raw.isBlank()) return null
        if (raw.startsWith("http://", true) || raw.startsWith("https://", true)) return raw
        if (raw.startsWith("data:", true) || raw.startsWith("skd:", true)) return null
        return runCatching { baseUri?.resolve(raw)?.toString() }.getOrNull()
            ?.takeIf { it.startsWith("http://", true) || it.startsWith("https://", true) }
    }

    private fun segmentExt(url: String): String {
        val path = url.substringBefore('?').substringBefore('#').lowercase(Locale.ROOT)
        return when {
            path.endsWith(".m4s") -> ".m4s"
            path.endsWith(".mp4") -> ".mp4"
            path.endsWith(".aac") -> ".aac"
            path.endsWith(".vtt") -> ".vtt"
            path.endsWith(".m3u8") -> ".m3u8"
            else -> ".ts"
        }
    }

    private fun looksLikeM3u8(head: ByteArray): Boolean {
        if (head.isEmpty()) return false
        var idx = 0
        if (head.size >= 3 && head[0] == 0xEF.toByte() && head[1] == 0xBB.toByte() && head[2] == 0xBF.toByte()) {
            idx = 3
        }
        while (idx < head.size && (head[idx] == ' '.code.toByte() || head[idx] == '\t'.code.toByte() ||
                head[idx] == '\r'.code.toByte() || head[idx] == '\n'.code.toByte())
        ) {
            idx++
        }
        if (idx + 7 > head.size) return false
        return head[idx] == '#'.code.toByte() &&
            head[idx + 1] == 'E'.code.toByte() &&
            head[idx + 2] == 'X'.code.toByte() &&
            head[idx + 3] == 'T'.code.toByte() &&
            head[idx + 4] == 'M'.code.toByte() &&
            head[idx + 5] == '3'.code.toByte() &&
            head[idx + 6] == 'U'.code.toByte()
    }

    private fun looksLikeXml(head: ByteArray): Boolean {
        if (head.isEmpty()) return false
        var idx = 0
        while (idx < head.size && (head[idx] == ' '.code.toByte() || head[idx] == '\t'.code.toByte() ||
                head[idx] == '\r'.code.toByte() || head[idx] == '\n'.code.toByte())
        ) {
            idx++
        }
        return idx < head.size && head[idx] == '<'.code.toByte()
    }

    /**
     * Detects and strips fake image headers prepended to disguised HLS media
     * segments, and returns a normalized media MIME type when the server
     * labeled video bytes as `image/...`.
     */
    private fun unwrapDisguisedMedia(head: ByteArray, ctLower: String): Pair<Int, String?> {
        if (head.isEmpty()) return 0 to null
        // Already starts with MPEG-TS sync byte (0x47 every 188 bytes)
        if (head[0] == 0x47.toByte() && (head.size < 189 || head[188] == 0x47.toByte())) {
            return 0 to if (ctLower.startsWith("image/") || ctLower.startsWith("text/")) "video/mp2t" else null
        }
        // ID3 timed metadata prefix commonly starting HLS AAC/TS segments
        if (head.size >= 3 && head[0] == 0x49.toByte() && head[1] == 0x44.toByte() && head[2] == 0x33.toByte()) {
            return 0 to if (ctLower.startsWith("image/") || ctLower.startsWith("text/")) "video/mp2t" else null
        }
        // fMP4 box at offset 0 (ftyp / styp / moof / sidx)
        if (isMp4BoxAt(head, 0)) {
            return 0 to if (ctLower.startsWith("image/") || ctLower.startsWith("text/")) "video/mp4" else null
        }
        // EBML (MKV / WebM)
        if (head.size >= 4 && head[0] == 0x1A.toByte() && head[1] == 0x45.toByte() &&
            head[2] == 0xDF.toByte() && head[3] == 0xA3.toByte()
        ) {
            return 0 to if (ctLower.startsWith("image/") || ctLower.startsWith("text/")) "video/webm" else null
        }
        // Fake image signature (PNG / GIF / JPEG / BMP / RIFF-WEBP): scan first 4KB
        // for real MPEG-TS sync packets or an fMP4 box header.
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
        // PNG: 89 50 4E 47
        if (b[0] == 0x89.toByte() && b[1] == 0x50.toByte() && b[2] == 0x4E.toByte() && b[3] == 0x47.toByte()) return true
        // GIF: 47 49 46 38
        if (b[0] == 0x47.toByte() && b[1] == 0x49.toByte() && b[2] == 0x46.toByte() && b[3] == 0x38.toByte()) return true
        // JPEG: FF D8 FF
        if (b[0] == 0xFF.toByte() && b[1] == 0xD8.toByte() && b[2] == 0xFF.toByte()) return true
        // BMP: 42 4D
        if (b[0] == 0x42.toByte() && b[1] == 0x4D.toByte()) return true
        // RIFF/WEBP: 52 49 46 46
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

    private fun readAsciiLine(input: InputStream): String? {
        val sb = StringBuilder(128)
        var count = 0
        while (count < 8192) {
            val ch = input.read()
            if (ch == -1) return if (sb.isEmpty()) null else sb.toString()
            if (ch == '\n'.code) {
                val len = sb.length
                if (len > 0 && sb[len - 1] == '\r') sb.setLength(len - 1)
                return sb.toString()
            }
            sb.append(ch.toChar())
            count++
        }
        return sb.toString()
    }

    private fun readAtMost(input: InputStream, maxBytes: Int): ByteArray {
        val out = ByteArrayOutputStream(minOf(maxBytes, 8192))
        val buf = ByteArray(minOf(maxBytes, 8192))
        var total = 0
        while (total < maxBytes) {
            val want = minOf(buf.size, maxBytes - total)
            val n = input.read(buf, 0, want)
            if (n <= 0) break
            out.write(buf, 0, n)
            total += n
        }
        return out.toByteArray()
    }

    private fun copyStream(input: InputStream, output: OutputStream) {
        val buf = ByteArray(32 * 1024)
        while (true) {
            val n = input.read(buf)
            if (n <= 0) break
            output.write(buf, 0, n)
        }
    }

    private fun writeHeaders(
        output: OutputStream,
        code: Int,
        msg: String,
        contentType: String?,
        contentLength: Long?,
        acceptRanges: String?,
        contentRange: String?,
    ) {
        val sb = StringBuilder(256)
        sb.append("HTTP/1.1 ").append(code).append(' ').append(msg).append("\r\n")
        sb.append("Connection: close\r\n")
        if (!contentType.isNullOrBlank()) {
            sb.append("Content-Type: ").append(contentType).append("\r\n")
        }
        if (contentLength != null && contentLength >= 0L) {
            sb.append("Content-Length: ").append(contentLength).append("\r\n")
        }
        if (!acceptRanges.isNullOrBlank()) {
            sb.append("Accept-Ranges: ").append(acceptRanges).append("\r\n")
        }
        if (!contentRange.isNullOrBlank()) {
            sb.append("Content-Range: ").append(contentRange).append("\r\n")
        }
        sb.append("\r\n")
        output.write(sb.toString().toByteArray(StandardCharsets.US_ASCII))
    }

    private fun sendSimple(output: OutputStream, code: Int, msg: String) {
        writeHeaders(output, code, msg, "text/plain", 0L, null, null)
        output.flush()
    }

    private fun statusText(code: Int): String = when (code) {
        200 -> "OK"
        206 -> "Partial Content"
        403 -> "Forbidden"
        404 -> "Not Found"
        405 -> "Method Not Allowed"
        502 -> "Bad Gateway"
        else -> "Status $code"
    }
}
