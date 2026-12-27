package com.hikari.app.cs3

import com.hikari.app.data.Logs
import com.hikari.app.data.StreamSource
import com.hikari.app.data.SubtitleSource
import com.hikari.app.net.Http
import com.hikari.app.net.StreamProbe
import com.hikari.app.web.HeadlessCapture
import com.hikari.app.web.PrismMediaExtractor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

object YouTubePlayables {

    private const val TAG = "YouTube"

    /** 0 = not tried yet, 1 = NewPipe is usable, 2 = it is not (do not retry). */
    @Volatile
    private var state = 0

    private val initLock = Any()

    private fun ensureReady(): Boolean {
        if (state != 0) return state == 1
        return synchronized(initLock) {
            if (state != 0) return@synchronized state == 1
            val ok = runCatching { org.schabi.newpipe.extractor.NewPipe.init(NewPipeHttp) }.isSuccess
            state = if (ok) 1 else 2
            if (!ok) {
                Logs.log(TAG, "✗ NewPipe could not be initialised — YouTube sources will be skipped")
            }
            ok
        }
    }

    private object NewPipeHttp : org.schabi.newpipe.extractor.downloader.Downloader() {

        override fun execute(
            request: org.schabi.newpipe.extractor.downloader.Request,
        ): org.schabi.newpipe.extractor.downloader.Response {
            val url = request.url()
            val headers = LinkedHashMap<String, String>()
            var contentType = "application/json"
            for ((name, values) in request.headers()) {
                val value = values.lastOrNull() ?: continue
                if (name.equals("Content-Type", ignoreCase = true)) contentType = value
                headers[name] = value
            }
            // NewPipe's POSTs are text (YouTube's player request is JSON, its
            // feedback calls are form-encoded), and Http.request takes a String.
            val body = request.dataToSend()?.let { String(it, Charsets.UTF_8) }
            Http.request(request.httpMethod(), url, body, headers, contentType).use { reply ->
                val text = runCatching { reply.body?.string() ?: "" }.getOrDefault("")
                // NewPipe reports a captcha wall as its own exception type, and
                // the caller (and the log) can then say so instead of "empty".
                if (reply.code == 429) {
                    throw org.schabi.newpipe.extractor.exceptions.ReCaptchaException(
                        "reCaptcha Challenge requested",
                        url,
                    )
                }
                return org.schabi.newpipe.extractor.downloader.Response(
                    reply.code,
                    reply.message,
                    reply.headers.toMultimap(),
                    text,
                    reply.request.url.toString(),
                )
            }
        }
    }

    suspend fun resolve(ytId: String): List<StreamSource> {
        if (ytId.isBlank()) return emptyList()
        return try {
            withContext(Dispatchers.IO) {
                if (!ensureReady()) return@withContext emptyList()
                val info = org.schabi.newpipe.extractor.stream.StreamInfo.getInfo(
                    "https://www.youtube.com/watch?v=" + ytId
                )
                val subs = info.subtitles.orEmpty().mapNotNull { s ->
                    val u = s.url
                    if (u.isNullOrBlank()) null
                    else SubtitleSource(
                        lang = s.displayLanguageName ?: s.languageTag ?: "Unknown",
                        url = u,
                    )
                }.distinctBy { it.url }

                val headers = mapOf("User-Agent" to Http.UA)
                val out = mutableListOf<StreamSource>()
                // `videoStreams` is the MUXED list: each entry already carries
                // its audio, which is the only kind this player can play.
                for (v in info.videoStreams.orEmpty()) {
                    val delivery = v.deliveryMethod
                    val u = when (delivery) {
                        org.schabi.newpipe.extractor.stream.DeliveryMethod.PROGRESSIVE_HTTP ->
                            v.url ?: v.content
                        org.schabi.newpipe.extractor.stream.DeliveryMethod.HLS ->
                            v.url ?: v.manifestUrl
                        else -> null
                    }
                    if (u.isNullOrBlank()) continue
                    val res = v.resolution.orEmpty()
                        .ifBlank { if (v.height > 0) "${v.height}p" else "" }
                    val resLabel = if (res.isBlank()) "" else " $res"
                    out += StreamSource(
                        name = "YouTube$resLabel",
                        url = u,
                        headers = headers,
                        subtitles = subs,
                        isM3u8 = delivery == org.schabi.newpipe.extractor.stream.DeliveryMethod.HLS ||
                            u.contains(".m3u8", true),
                    )
                }
                // A live stream has no progressive rendition at all — its one
                // address is the HLS manifest.
                if (out.isEmpty() && !info.hlsUrl.isNullOrBlank()) {
                    out += StreamSource(
                        name = "YouTube Live",
                        url = info.hlsUrl!!,
                        headers = headers,
                        subtitles = subs,
                        isM3u8 = true,
                    )
                }
                // DASH carries video+audio adaptations (ExoPlayer merges them), so always
                // offer it when present: 720p+ VP9/AV1 progressive links are video-only
                // (silence) and muxed videoStreams tops out at low res. Added even when
                // muxed rows exist so HD has an audio path.
                if (!info.dashMpdUrl.isNullOrBlank() && out.none { it.url == info.dashMpdUrl }) {
                    out += StreamSource(
                        name = "YouTube DASH",
                        url = info.dashMpdUrl!!,
                        headers = headers,
                        subtitles = subs,
                        isMpd = true,
                    )
                }
                if (out.isEmpty()) {
                    // KizaKu 3-tier YouTube fallback: InnerTube 4-client → Piped 2-host
                    val fb = com.hikari.app.net.HikariTrailerStreamResolver.resolveAsStreamSources(ytId)
                    if (fb.isNotEmpty()) {
                        Logs.log(TAG, "$ytId → fallback resolved ${fb.size} format(s) via InnerTube/Piped")
                        return@withContext fb
                    }
                    Logs.log(
                        TAG,
                        "no muxed format for $ytId (NewPipe + InnerTube + Piped returned none)",
                    )
                } else {
                    Logs.log(TAG, "$ytId → ${out.size} playable format(s): " + out.joinToString(", ") { it.name })
                }
                out
            }
        } catch (t: Throwable) {
            Logs.log(TAG, "✗ $ytId: ${t.javaClass.simpleName}: ${t.message} — trying InnerTube/Piped fallback")
            runCatching {
                com.hikari.app.net.HikariTrailerStreamResolver.resolveAsStreamSources(ytId)
            }.getOrDefault(emptyList())
        }
    }
}

object PlayableResolver {

    private const val MAX_ROWS = 6

    private const val PER_ROW_MS = 12_000L

    private const val BUDGET_MS = 20_000L

    /** How many link rows may be resolved at once in the background. An addon
     *  answers with a handful, so this is generous; the cap is only there so a
     *  pathological list cannot fire hundreds of network walks at the phone. */
    private const val BG_PARALLEL = 3

    private val resolvedOk = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()

    private val claimed = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()

    /** Successful generic extractions, so a page opened again (or warmed and
     *  then tapped) does not re-walk the network. Keyed by page URL. */
    private val resolvedCache =
        java.util.concurrent.ConcurrentHashMap<String, List<StreamSource>>()

    private val MEDIA_CAPTURE = Regex(
        """(?i)(\.m3u8|\.mpd|master\.txt|\.mp4|\.m4v|\.webm|\.mkv|\.mov)(\?|#|$)"""
    )

    private val MEDIA_EXTENSIONS = listOf(
        ".mp4", ".webm", ".mkv", ".flv", ".avi", ".mov", ".m4v", ".m4s",
        ".ts", ".mp3", ".aac", ".ogg", ".ogv", ".m4a", ".wav", ".flac",
        ".3gp", ".mpg", ".mpeg", ".opus", ".wmv", ".m3u", ".zip", ".rar", ".7z",
    )

    private fun looksDirectMedia(s: StreamSource): Boolean {
        if (s.isM3u8 || s.isMpd) return true
        val path = s.url.substringBefore('?').substringBefore('#').lowercase()
        if (path.contains(".m3u8") || path.contains(".mpd") || path.contains("master.txt")) return true
        return MEDIA_EXTENSIONS.any { path.endsWith(it) }
    }

    /** Application-scoped, so a resolution outlives the screen that started it
     *  (the player is usually already open when it finishes). */
    private val bgScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val bgGate = Semaphore(BG_PARALLEL)

    private val resolveGen = java.util.concurrent.atomic.AtomicInteger(0)

    /** Hard stop when the server page/player closes: no extraction may keep
     *  walking pages in the background. */
    fun cancelAll() {
        resolveGen.incrementAndGet()
        runCatching { bgScope.coroutineContext.cancelChildren() }
        claimed.clear()
    }

    /** Drop all cached generic extractions. Kept for the player, which
     *  clears it on link refresh (see [resolvedCache]). */
    fun clearCache() {
        resolvedCache.clear()
        resolvedOk.clear()
        claimed.clear()
    }

    /** The identity of a link row, for [resolvedOk]/[claimed]. */
    private fun linkKey(s: StreamSource): String =
        s.ytId?.let { "yt:$it" } ?: ("ext:" + s.url.trim().lowercase())

    private fun isLinkRow(s: StreamSource): Boolean {
        if (s.ytId != null) return true
        if (s.isTorrent || s.drm != null) return false
        if (!s.url.startsWith("http")) return false
        // A direct/HLS/DASH link already plays — never walk it as a page.
        if (looksDirectMedia(s)) return false
        // Everything else from any provider/extension is a candidate: a marked
        // externalUrl, or an unmarked page/embed the provider forgot to flag.
        return true
    }

    /** URL shapes that are a player page rather than an arbitrary CDN/API
     *  endpoint. Used only for rows the provider did NOT mark externalUrl, so
     *  an extensionless signed media URL is never pre-probed/burned just to
     *  discover it was a video all along. */
    private val EMBED_PATH = Regex(
        """/(embed|e|v|d|player|play|watch|stream|file|hls|video)/|[?&](id|v|file|code|embed|url)=|\.html?(?:[?#]|$)""",
        RegexOption.IGNORE_CASE,
    )

    private val EMBED_HOSTS = listOf(
        "dood", "playmogo", "ds2play", "doood", "d000", "doods", "myvidplay", "vide0",
        "dsvplay", "fastream", "rumble", "luluvdo", "lulustream", "lulucdn", "kinoger",
        "streamhg", "streamgg", "hgcloud", "vidhide", "cavanhabg", "tryzendm", "hqq",
        "playhq", "megaplay", "megacloud", "rapid-cloud", "vidplay", "vidtube", "vidwish",
        "mikora", "watching.onl", "shiora", "filemoon", "mixdrop", "streamtape", "vtube",
        "voe", "upcloud", "streamwish", "mp4upload", "ok.ru", "dailymotion", "yourupload",
        "hubcloud", "gpdl", "hubcdn", "gdlink", "hubdrive", "pixel", "pixelserver",
    )

    private fun looksEmbedish(url: String): Boolean {
        if (EMBED_PATH.containsMatchIn(url)) return true
        return EMBED_HOSTS.any { url.contains(it, ignoreCase = true) }
    }

    fun warmLinks(sources: List<StreamSource>, onResolved: suspend (List<StreamSource>) -> Unit) {
        if (!com.hikari.app.data.SearchScope.serverPageOpen) return
        val links = sources.filter { isLinkRow(it) }
        if (links.isEmpty()) return
        for (s in links) {
            val key = linkKey(s)
            if (key in resolvedOk || !claimed.add(key)) continue
            bgScope.launch {
                if (!com.hikari.app.data.SearchScope.serverPageOpen) {
                    claimed.remove(key)
                    return@launch
                }
                val found = runCatching {
                    bgGate.withPermit { withTimeoutOrNull(PER_ROW_MS) { resolveOne(s) } }
                }.getOrNull().orEmpty()
                if (found.isEmpty()) {
                    claimed.remove(key)
                    return@launch
                }
                resolvedOk.add(key)
                val out = relabel(s, found)
                Logs.log(
                    "Search",
                    "\"${s.name}\" → ${found.size} playable source(s) as it arrived " +
                        "(resolved from a ${if (s.ytId != null) "YouTube" else "external"} link)",
                )
                runCatching { onResolved(out) }
            }
        }
    }

    /** The addon's own identity, kept on the servers a link row was resolved
     *  into, so the chooser still groups and orders them by provider. */
    private fun relabel(s: StreamSource, found: List<StreamSource>): List<StreamSource> =
        found.map { f ->
            f.copy(
                name = if (s.name.isBlank() || f.name.contains(s.name, ignoreCase = true)) f.name
                else "${f.name} · ${s.name}",
                provider = s.provider,
                providerId = s.providerId,
                providerName = s.providerName,
            )
        }

    suspend fun resolve(sources: List<StreamSource>): List<StreamSource> {
        Logs.log("PlayableResolver", "resolve called with ${sources.size} sources")
        if (sources.none { isLinkRow(it) }) {
            Logs.log("PlayableResolver", "No link rows found, returning original")
            return sources
        }
        val deadline = System.currentTimeMillis() + BUDGET_MS
        val out = ArrayList<StreamSource>(sources.size)
        var tried = 0
        // played-first / failed-last so Play starts on a known-good server (A14-A2).
        val apiId = sources.firstOrNull()?.providerId ?: sources.firstOrNull()?.providerName ?: ""
        val ordered = runCatching {
            sources.sortedWith(compareBy(
                { com.hikari.app.data.ServerMemory.bucket(apiId, it.name, it.url) < 0 },
                { -com.hikari.app.data.ServerMemory.bucket(apiId, it.name, it.url) },
            ))
        }.getOrDefault(sources)
        val startGen = resolveGen.get()
        for (s in ordered) {
            currentCoroutineContext().ensureActive()
            if (startGen != resolveGen.get() ||
                !com.hikari.app.data.SearchScope.serverPageOpen ||
                com.hikari.app.data.ContentRepository.playbackYieldingNow()
            ) {
                Logs.log("PlayableResolver", "Cancelled/closed — stopping resolve loop early")
                break
            }
            if (!isLinkRow(s)) {
                Logs.log("PlayableResolver", "Skipping non-link row: ${s.name.take(30)}")
                out += s
                continue
            }
            // Not an embed page: it is a direct/CDN URL the player's own probe
            // handles. Do not spend a resolution slot on it.
            if (s.ytId == null && !s.externalUrl && !looksEmbedish(s.url)) {
                Logs.log("PlayableResolver", "Not embedish: ${s.url.take(80)}")
                out += s
                continue
            }
            if (tried >= MAX_ROWS || System.currentTimeMillis() >= deadline) {
                Logs.log("PlayableResolver", "Budget exceeded, skipping rest")
                out += s
                continue
            }
            tried++
            Logs.log("PlayableResolver", "Resolving: ${s.name.take(30)} url=${s.url.take(80)}")
            val resolved = withTimeoutOrNull(PER_ROW_MS) { resolveOne(s) }.orEmpty()
            if (resolved.isEmpty()) {
                Logs.log("PlayableResolver", "No resolved sources")
                out += s
                continue
            }
            resolvedOk.add(linkKey(s))
            Logs.log(
                "Search",
                "\"${s.name}\" → ${resolved.size} playable source(s) " +
                    "(resolved from a ${if (s.ytId != null) "YouTube" else "external"} link)",
            )
            out += relabel(s, resolved)
        }
        Logs.log("PlayableResolver", "Returning ${out.size} sources (${tried} resolved)")
        return out
    }

    private suspend fun resolveOne(s: StreamSource): List<StreamSource> {
        currentCoroutineContext().ensureActive()
        s.ytId?.let { return YouTubePlayables.resolve(it) }
        if (!s.url.startsWith("http") || !isLinkRow(s)) return emptyList()
        // Unmarked rows are only walked when the URL really looks like a player
        // page; a bare CDN/file endpoint is left to the player's own probe.
        if (!s.externalUrl && !looksEmbedish(s.url)) return emptyList()
        if (StreamProbe.knownBad(s.url) ||
            StreamProbe.knownDeadPage(s.url) ||
            UniversalExtractor.isKnownEmptyOrCooling(s.url)
        ) return emptyList()
        resolvedCache[s.url]?.let { return it }
        if (!looksLikeHtmlPage(s.url, s.headers)) return emptyList()
        currentCoroutineContext().ensureActive()
        val referer = s.headers.entries
            .firstOrNull { it.key.equals("Referer", ignoreCase = true) }?.value
        var found = FallbackResolver.resolveEmbedUrl(s.url, referer = referer)
        currentCoroutineContext().ensureActive()
        if (false && found.isEmpty() &&
            com.hikari.app.data.SearchScope.serverPageOpen &&
            !StreamProbe.knownDeadPage(s.url) &&
            !StreamProbe.knownBad(s.url) &&
            !StreamProbe.knownChallenge(s.url) &&
            !HeadlessCapture.isHostCoolingDown(s.url)
        ) {
            found = webViewFallback(s)
        }
        if (found.isNotEmpty()) {
            resolvedCache[s.url] = found
            com.hikari.app.data.Logs.log(
                "Search",
                "universal extractor: \"${s.name}\" ${s.url.take(80)} → ${found.size} source(s)",
            )
        }
        return found
    }

    /** Cheap classification so a direct binary is never downloaded as if it
     *  were an HTML page. Reads at most 8 KB with a Range request. */
    private suspend fun looksLikeHtmlPage(
        url: String,
        headers: Map<String, String>,
    ): Boolean = withContext(Dispatchers.IO) {
        val probeHeaders = LinkedHashMap(headers)
        probeHeaders["Range"] = "bytes=0-8191"
        var bytes: ByteArray? = null
        var needPlainRetry = false
        var terminalHttp = false
        var nonHtmlCt = false
        try {
            Http.get(url, probeHeaders).use { r ->
                val ct = r.headers["Content-Type"]?.lowercase().orEmpty()
                if (ct.contains("json") || ct.contains("zip") || ct.startsWith("video/") || ct.startsWith("audio/")) {
                    nonHtmlCt = true
                } else if (r.isSuccessful) {
                    bytes = r.body?.source()?.readByteArray(8 * 1024)
                } else if (r.code == 404 || r.code == 410 || r.code >= 500) {
                    terminalHttp = true
                } else if (r.code == 403 || r.code == 405 || r.code == 416) {
                    needPlainRetry = true
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) { }
        if (terminalHttp || nonHtmlCt) return@withContext false
        if (needPlainRetry) {
            val plainHeaders = LinkedHashMap(headers).apply { keys.removeAll { it.equals("Range", true) } }
            try {
                Http.get(url, plainHeaders).use { r ->
                    val ct = r.headers["Content-Type"]?.lowercase().orEmpty()
                    if (ct.contains("json") || ct.contains("zip") || ct.startsWith("video/") || ct.startsWith("audio/")) {
                        nonHtmlCt = true
                    } else if (r.isSuccessful) {
                        bytes = r.body?.source()?.readByteArray(8 * 1024)
                    } else if (r.code == 404 || r.code == 410 || r.code >= 500) {
                        terminalHttp = true
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) { }
            if (terminalHttp || nonHtmlCt) return@withContext false
        }
        // Nothing readable: let the normal walker try (it has its own timeouts
        // and error handling), rather than declaring the row dead here.
        val sample = bytes
        if (sample == null || sample.isEmpty()) return@withContext true
        val head = String(sample, Charsets.ISO_8859_1).trimStart()
        val lower = head.lowercase()
        when {
            lower.startsWith("#extm3u") -> false
            lower.contains("<mpd") -> false
            sample.size >= 8 && sample[4] == 'f'.code.toByte() && sample[5] == 't'.code.toByte() &&
                sample[6] == 'y'.code.toByte() && sample[7] == 'p'.code.toByte() -> false
            sample.size >= 4 && sample[0] == 0x1A.toByte() && sample[1] == 0x45.toByte() &&
                sample[2] == 0xDF.toByte() && sample[3] == 0xA3.toByte() -> false
            head.startsWith("\u0000") -> false
            else -> lower.contains("<html") || lower.contains("<!doctype") ||
                lower.contains("<head") || lower.contains("<script") ||
                lower.contains("<iframe") || lower.contains("<video") ||
                lower.contains("eval(") || lower.contains("player")
        }
    }

    /** Last resort: run the page in a real WebView (with Prism's fetch/XHR/DOM
     *  sniffer + uBlock ad-blocking) and capture the media request its JS
     *  fires (Cloudflare/JS-only/extensionless embeds). */
    private suspend fun webViewFallback(s: StreamSource): List<StreamSource> {
        currentCoroutineContext().ensureActive()
        val found = try {
            com.hikari.ext.HikariNet.resolveWithWebView(
                s.url,
                capture = MEDIA_CAPTURE,
                additional = listOf(
                    Regex("""(?i)\.m3u8"""),
                    Regex("""(?i)\.mpd"""),
                    Regex("""(?i)master\.txt"""),
                    Regex("""(?i)\.(mp4|m4v|webm|mkv|mov)(\?|#|$)"""),
                    Regex("""(?i)videoplayback"""),
                ),
                timeoutMs = 15_000L,
            )
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            emptyList()
        }
        val pageHost = runCatching { java.net.URI(s.url).host }.getOrNull()
        val filtered = found
            .distinctBy { it.url }
            .filterNot { PrismMediaExtractor.isIgnoredMediaUrl(it.url) || PrismMediaExtractor.looksLikeAdMedia(it.url, pageHost) }
        return filtered.mapNotNull { hit ->
            val headers = LinkedHashMap<String, String>(hit.headers)
            if (!headers.keys.any { it.equals("User-Agent", true) }) {
                headers["User-Agent"] = Http.UA
            }
            if (!headers.keys.any { it.equals("Referer", true) }) {
                headers["Referer"] = s.url
            }
            var isM3u8 = hit.url.contains(".m3u8", true) || hit.url.contains("master.txt", true)
            var isMpd = hit.url.contains(".mpd", true)
            var qLabel = PrismMediaExtractor.qualityFromUrl(hit.url)
            if (!isM3u8 && !isMpd && PrismMediaExtractor.fileExtension(hit.url).isEmpty()) {
                val probed = runCatching { PrismMediaExtractor.probeStreamSafe(hit.url, headers) }.getOrNull()
                if (probed != null) {
                    isM3u8 = probed.kind == PrismMediaExtractor.MediaKind.HLS
                    isMpd = probed.kind == PrismMediaExtractor.MediaKind.DASH
                    if (qLabel == null) qLabel = probed.quality
                }
            }
            val baseName = s.name.ifBlank { "Hikari Auto" }
            val fullName = if (qLabel != null && !baseName.contains(qLabel, true)) "$baseName $qLabel" else baseName
            StreamSource(
                name = fullName,
                url = hit.url,
                headers = headers,
                isM3u8 = isM3u8,
                isMpd = isMpd,
                provider = s.provider,
                providerId = s.providerId,
                providerName = s.providerName,
            )
        }
    }
}
