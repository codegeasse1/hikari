package com.hikari.app.net

import androidx.media3.common.MimeTypes
import com.hikari.app.HikariApp
import com.hikari.app.data.StreamSource
import com.hikari.app.web.PrismMediaExtractor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Response
import org.json.JSONObject
import java.io.File
import java.util.concurrent.Callable
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ExecutorCompletionService
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

object StreamProbe {

    /** The resolved form of a stream URL: what to actually play, and the mime
     *  to force (HLS/DASH) or null to let ExoPlayer sniff a normal container. */
    data class Resolved(
        val url: String,
        val mime: String?,
        /** Headers the resolved URL must be played with (embed-page Referer
         *  for tokenized file-host CDNs); null keeps the source's headers. */
        val headers: Map<String, String>? = null,
    )

    private val badUrls = ConcurrentHashMap.newKeySet<String>()

    /** HTML/JSON wrapper URLs that returned a dead page (zero playable candidates). */
    private val deadHtmlUrls = ConcurrentHashMap.newKeySet<String>()

    /** Per-host short cooldown when multiple probe attempts on the same host
     *  hit network errors or JSON/HTML dead-ends in a row. */
    private val deadHostUntil = ConcurrentHashMap<String, Long>()
    private val deadHostStrikes = ConcurrentHashMap<String, Int>()
    private val hostLocks = ConcurrentHashMap<String, Mutex>()
    private const val DEAD_HOST_COOLDOWN_MS = 30_000L

    private fun hostLockFor(host: String): Mutex {
        val h = host.lowercase()
        hostLocks[h]?.let { return it }
        val fresh = Mutex()
        return if (hostLocks.size < 400) hostLocks.putIfAbsent(h, fresh) ?: fresh else fresh
    }

    private fun isDeadHostCooling(url: String): Boolean {
        val h = hostOf(url)?.lowercase() ?: return false
        val until = deadHostUntil[h] ?: return false
        if (System.currentTimeMillis() > until) {
            deadHostUntil.remove(h)
            deadHostStrikes.remove(h)
            return false
        }
        return true
    }

    private fun noteDeadHostStrike(url: String) {
        val h = hostOf(url)?.lowercase() ?: return
        val n = (deadHostStrikes[h] ?: 0) + 1
        deadHostStrikes[h] = n
        if (n >= 2) {
            deadHostUntil[h] = System.currentTimeMillis() + DEAD_HOST_COOLDOWN_MS
            if (deadHostUntil.size > 300) runCatching { deadHostUntil.clear() }
        }
    }

    /** Hosts that answered a probe with 403/428. They are probed before play
     *  (see [needsResolve]) and skipped when the probe confirms the wall,
     *  instead of handing ExoPlayer a host we already know refuses us. */
    private val challengeHosts = ConcurrentHashMap.newKeySet<String>()

    private fun hostOf(url: String): String? =
        url.toHttpUrlOrNull()?.host?.takeIf { it.isNotBlank() }
            ?: runCatching { android.net.Uri.parse(url).host?.takeIf { it.isNotBlank() } }.getOrNull()
            ?: runCatching { java.net.URI(url).host?.takeIf { it.isNotBlank() } }.getOrNull()

    private val cancelGen = java.util.concurrent.atomic.AtomicInteger(0)

    /** Hard stop when the server page/player closes: cancel every in-flight
     *  probe call, warm loop, and release waiters. Nothing may keep probing
     *  behind a closed page. */
    fun cancelAll() {
        cancelGen.incrementAndGet()
        runCatching { bgScope.coroutineContext.cancelChildren() }
        activeCalls.keys.toList().forEach { runCatching { it.cancel() } }
        activeCalls.clear()
        callsByUrl.values.forEach { set -> set.toList().forEach { runCatching { it.cancel() } } }
        callsByUrl.clear()
        inflight.values.toList().forEach { runCatching { it.complete(null) } }
        inflight.clear()
    }

    /** Releases resolved/negative probe caches under memory pressure without
     *  cancelling active work or erasing host cooldown state mid-play. */
    @Synchronized
    fun trimMemory() {
        cache.clear()
        cacheAt.clear()
        badUrls.clear()
        deadHtmlUrls.clear()
        loaded = false
    }

    /** Clears all resolved/bad/dead probe caches on a new Play tap so every play
     *  extracts and validates fresh links instead of reusing stale tokens. */
    fun clearCacheForFreshPlay() {
        cancelAll()
        runCatching { com.hikari.app.web.HeadlessCapture.clearHostCooldowns() }
        runCatching { com.hikari.app.cs3.EmbedFileResolver.clearCooldowns() }
        runCatching { com.hikari.app.cs3.UniversalExtractor.clearCache() }
        runCatching { com.hikari.app.nuvio.NuvioRuntime.clearCooldowns() }
        runCatching { com.hikari.app.providers.StremioAddon.clearAllManifestRetries() }
        runCatching { HlsPlaylistCleaner.clearCapturedManifests() }
        cache.clear()
        cacheAt.clear()
        badUrls.clear()
        deadHtmlUrls.clear()
        deadHostUntil.clear()
        deadHostStrikes.clear()
        challengeHosts.clear()
        runCatching { cacheFile()?.delete() }
    }

    /** Drops the extra blocklists FreshPlay owns (resolved-file pins live
     *  in their own owners). Kept for the player, which re-extracts every
     *  server on a manual refresh. */
    fun clearStaleResolutions(urls: Iterable<String>) {
        for (u in urls) invalidate(u)
    }

    /** True when a probe has already reached [url] and been told it is dead. */
    fun knownBad(url: String): Boolean = url.isNotBlank() && url in badUrls

    /** True when probing [url] returned a plain HTML/JSON/text dead-end page
     *  with zero media links (not a stream). */
    fun knownDeadPage(url: String): Boolean = url.isNotBlank() && url in deadHtmlUrls

    /** True when [url]'s host answered a probe with 403/428. */
    fun knownChallenge(url: String): Boolean {
        if (url.isBlank()) return false
        val host = hostOf(url)?.lowercase() ?: return false
        return host in challengeHosts
    }

    private fun noteChallengeHost(url: String) {
        val host = hostOf(url)?.lowercase() ?: return
        if (host.isBlank()) return
        challengeHosts.add(host)
        if (challengeHosts.size > 300) runCatching { challengeHosts.clear() }
    }

    /** Drops a host's challenge record (called once its clearance is in
     *  hand, so a verified host plays instead of staying skipped). */
    fun clearChallenge(host: String?) {
        val h = host?.lowercase()?.trim() ?: return
        if (h.isBlank()) return
        challengeHosts.remove(h)
    }

    /** Drops every challenge record (fresh-play reset path). */
    fun clearAllChallenges() {
        challengeHosts.clear()
    }

    private const val MAX_DEPTH = 3
    // Fix 4 (don't buffer bodies): 16KB is plenty to sniff #EXTM3U / <MPD /
    // ftyp + mine wrapper-page URLs. The old 128KB × dozens of parallel
    // probes is what filled the 512MB heap and OOM'd in okio.Segment.
    private const val HEAD_BYTES = 16_384
    private const val RANGE_BYTES = "bytes=0-16383"
    private const val OCTET_SNIFF_BYTES = 8_192
    // Fix 2 (lazy probe): warm only the head of the list (origin-first), the
    // rest resolve on tap/failover. The full list still shows — warm only
    // affects pre-play verification, never what the sheet lists.
    private const val WARM_TOP_N = 8
    // Fix 3 (cap fan-out): top-level candidate race + candidate count.
    private const val FOLLOW_TOP_FANOUT = 2
    private const val CANDIDATE_MAX = 5

    /** Probe budgets, scaled up while the Settings "Slow connection mode"
     *  toggle is on (see [NetTuning]). */
    private val RESOLVE_TIMEOUT_MS get() = NetTuning.timeout(6_000L)
    private val SHARED_WAIT_MS get() = NetTuning.timeout(7_500L)
    private const val CACHE_FILE = "stream_probe_cache.json"
    private const val CACHE_MAX = 400
    private const val CACHE_TTL_MS = 5 * 60 * 1000L

    /** Detached scope for [warmAsync] so a caller never waits on warming. */
    private val bgScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** In-flight resolutions, so a source-search warm and the player's own
     *  probe for the same URL share a single network walk instead of racing. */
    private val inflight = ConcurrentHashMap<String, CompletableDeferred<Resolved?>>()

    // Fix 3 (cap fan-out): 4 concurrent resolutions max. Probes share the
    // playback pool; 10 × multi-warm × 4-thread candidate races = 60+ parallel
    // bodies in the crash log. 4 keeps picks fast without the spike.
    private val resolveGate = Semaphore(4)
    // One warm at a time: overlapping warmAsync calls used to run concurrently
    // (search + player + detail each warming 100 URLs). tryLock coalesces them.
    private val warmMutex = Mutex()
    // Fix 5 (cancellable): every in-flight probe Call, so a timeout / low-memory
    // trim can actually unblock the socket instead of leaving the thread parked.
    private val activeCalls = ConcurrentHashMap<okhttp3.Call, Boolean>()
    private val callsByUrl = ConcurrentHashMap<String, MutableSet<okhttp3.Call>>()

    /** Cancel in-flight probe network calls (all, or one URL). Unblocks the
     *  socket reads that withTimeoutOrNull alone cannot interrupt. */
    fun cancelInFlight(url: String? = null) {
        try {
            if (url != null) {
                callsByUrl[url]?.toList()?.forEach { runCatching { it.cancel() } }
            } else {
                activeCalls.keys.toList().forEach { runCatching { it.cancel() } }
            }
        } catch (_: Throwable) { }
    }

    /** url -> resolved form. Shared across the whole app (and read first by the
     *  player, so ANY earlier resolution — source search, a previous play, a
     *  previous session — makes this play start instantly). */
    private val cache = ConcurrentHashMap<String, Resolved>()
    private val cacheAt = ConcurrentHashMap<String, Long>()

    /** OkHttp timeouts are fixed when the client is built, so the client is
     *  rebuilt (from the shared playback pool) whenever the slow-connection
     *  toggle flips — otherwise a client cached for a fast connection would
     *  keep its short 6s/8s budgets after the user enabled slow mode. */
    private val probeDispatcher = okhttp3.Dispatcher().apply {
        maxRequests = 24
        maxRequestsPerHost = 6
    }

    @Volatile
    private var clientCache: OkHttpClient? = null

    private val client: OkHttpClient
        get() = clientCache ?: synchronized(this) {
            clientCache ?: PlayerHttp.client.newBuilder()
                .dispatcher(probeDispatcher)
                .connectTimeout(NetTuning.timeout(4_500L), TimeUnit.MILLISECONDS)
                .readTimeout(NetTuning.timeout(6_000L), TimeUnit.MILLISECONDS)
                .build()
                .also { clientCache = it }
        }

    init {
        NetTuning.onChange { clientCache = null }
    }

    private val tokenRe = Regex("""https?://[^\s"'<>\\]+""")

    @Volatile
    private var loaded = false

    private fun cacheFile(): File? =
        runCatching { File(HikariApp.instance.cacheDir, CACHE_FILE) }.getOrNull()

    /** Loads the on-disk cache once, lazily, so replaying a server the user
     *  played in a previous session needs no network at all. */
    @Synchronized
    private fun ensureLoaded() {
        if (loaded) return
        loaded = true
        runCatching {
            val f = cacheFile() ?: return
            if (!f.exists()) return
            val obj = JSONObject(f.readText())
            obj.keys().forEach { k ->
                val o = obj.optJSONObject(k) ?: return@forEach
                val u = o.optString("u")
                val at = o.optLong("at", 0L)
                if (u.isNotBlank() && at > 0L && System.currentTimeMillis() - at < CACHE_TTL_MS) {
                    if (cache.putIfAbsent(k, Resolved(u, o.optString("m").ifBlank { null })) == null) {
                        cacheAt[k] = at
                    }
                }
            }
        }
    }

    private fun persist() {
        runCatching {
            ensureLoaded()
            val f = cacheFile() ?: return
            val obj = JSONObject()
            cache.entries.toList().takeLast(CACHE_MAX).forEach { (k, v) ->
                obj.put(k, JSONObject().put("u", v.url).put("m", v.mime ?: "")
                    .put("at", cacheAt[k] ?: System.currentTimeMillis()))
            }
            f.writeText(obj.toString())
        }
    }

    /** The already-known resolution for [url], if any (never hits the network). */
    fun cached(url: String): Resolved? {
        if (url.isBlank()) return null
        ensureLoaded()
        val at = cacheAt[url]
        if (at != null && System.currentTimeMillis() - at < CACHE_TTL_MS) return cache[url]
        cache.remove(url)
        cacheAt.remove(url)
        return null
    }

    /** Drop a resolved wrapper link after a playback failure so the next attempt
     *  asks the provider/extractor for a fresh signed URL rather than replaying
     *  the same dead resolution. */
    fun invalidate(url: String) {
        cache.remove(url)
        cacheAt.remove(url)
        badUrls.remove(url)
        deadHtmlUrls.remove(url)
    }

    /** Drop multiple stale resolutions at once. Kept for the player, which
     *  re-extracts every server on link refresh (see [invalidate]). */
    fun invalidateAll(urls: Iterable<String>) {
        for (u in urls) invalidate(u)
    }

    /** Resolves [url] to its playable form, or null when nothing was found (or
     *  the whole walk exceeded [RESOLVE_TIMEOUT_MS]). Successful results are
     *  cached in memory AND on disk, so the same URL never probes twice.
     *  Concurrent callers for the same URL share one network walk.
     *
     *  When [forceUserAttempt] is true (the user explicitly tapped this server),
     *  negative caches (`badUrls`, `deadHtmlUrls`, host cooldown) and background
     *  yield gates are bypassed so wrapper links like `*.sssrr.org/sora/...`
     *  always get a real resolution attempt (including `yt-dlp`). */
    suspend fun resolve(
        url: String,
        headers: Map<String, String>,
        forceUserAttempt: Boolean = false,
    ): Resolved? =
        withContext(Dispatchers.IO) {
            if (url.isBlank()) return@withContext null
            currentCoroutineContext().ensureActive()
            // Always consult positive cache FIRST so a successful yt-dlp / embed
            // resolution is never shadowed by an earlier HTTP 404 hop entry.
            cached(url)?.let {
                badUrls.remove(url)
                deadHtmlUrls.remove(url)
                return@withContext it
            }
            if (!forceUserAttempt && (knownDeadPage(url) || knownBad(url) || isDeadHostCooling(url))) {
                return@withContext null
            }
            val startGen = cancelGen.get()
            val t0 = System.currentTimeMillis()
            val host = hostOf(url) ?: "-"
            val mine = CompletableDeferred<Resolved?>()
            val existing = inflight.putIfAbsent(url, mine)
            if (existing != null) {
                return@withContext withTimeoutOrNull(if (forceUserAttempt) 12_000L else SHARED_WAIT_MS) { existing.await() }
            }
            com.hikari.app.data.Logs.log("Probe", "resolve start host=$host urlLen=${url.length}" + if (forceUserAttempt) " (forced)" else "")
            try {
                hostLockFor(host).withLock {
                    currentCoroutineContext().ensureActive()
                    cached(url)?.let {
                        badUrls.remove(url)
                        deadHtmlUrls.remove(url)
                        runCatching { mine.complete(it) }
                        return@withContext it
                    }
                    if (!forceUserAttempt && (startGen != cancelGen.get() ||
                        knownDeadPage(url) || knownBad(url) || isDeadHostCooling(url) ||
                        com.hikari.app.data.ContentRepository.playbackYieldingNow())
                    ) {
                        runCatching { mine.complete(null) }
                        return@withContext null
                    }
                    // MixDrop-class embeds and HubCloud pages are not videos: their
                    // playable URL only exists after the page's own script/hop chain
                    // runs. Resolve them under the per-host lock so concurrent links
                    // to the same dead host cannot race past cooldown together.
                    if (com.hikari.app.cs3.EmbedFileResolver.isSupportedPage(url)) {
                        if (com.hikari.app.cs3.EmbedFileResolver.isHostCooling(url)) {
                            badUrls.add(url)
                            noteDeadHostStrike(url)
                            runCatching { mine.complete(null) }
                            return@withContext null
                        }
                        val srcs = runCatching {
                            com.hikari.app.cs3.EmbedFileResolver.resolve(url, headers["Referer"])
                        }.getOrDefault(emptyList())
                        val best = srcs.firstOrNull()
                        if (best != null) {
                            val mime = when {
                                best.isM3u8 -> MimeTypes.APPLICATION_M3U8
                                best.isMpd -> MimeTypes.APPLICATION_MPD
                                else -> null
                            }
                            val res = Resolved(best.url, mime, best.headers)
                            badUrls.remove(url)
                            deadHtmlUrls.remove(url)
                            hostOf(url)?.lowercase()?.let { h ->
                                deadHostUntil.remove(h)
                                deadHostStrikes.remove(h)
                            }
                            cache[url] = res
                            cacheAt[url] = System.currentTimeMillis()
                            persist()
                            runCatching { mine.complete(res) }
                            com.hikari.app.data.Logs.log(
                                "Probe",
                                "embed resolved host=$host -> ${best.name}",
                            )
                            return@withContext res
                        }
                        if (com.hikari.app.cs3.EmbedFileResolver.isHostCooling(url)) {
                            badUrls.add(url)
                            noteDeadHostStrike(url)
                            runCatching { mine.complete(null) }
                            return@withContext null
                        }
                    }
                    val deadline = System.currentTimeMillis() + RESOLVE_TIMEOUT_MS
                    // Fix 5: follow() does blocking socket reads that
                    // withTimeoutOrNull cannot interrupt on its own. Run it as a
                    // child task and cancel its Calls on timeout so the thread is
                    // actually freed instead of parking forever.
                    val task = bgScope.async {
                        resolveGate.withPermit { follow(url, headers, 0, deadline) }
                    }
                    var resolved: Resolved? = null
                    try {
                        resolved = withTimeoutOrNull(RESOLVE_TIMEOUT_MS + 1_500L) { task.await() }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Throwable) { resolved = null }
                    val timedOutFollow = task.isActive
                    if (timedOutFollow) {
                        task.cancel()
                        cancelInFlight(url)
                        if (!isYtDlpCandidate(url)) {
                            badUrls.add(url)
                            noteDeadHostStrike(url)
                        }
                    }
                    currentCoroutineContext().ensureActive()
                    // Allow yt-dlp / page extraction to run on unresolved wrapper URLs
                    // (e.g. *.sssrr.org/sora/...) even if the bare HTTP GET returned 404 —
                    // only abort if the screen closed or we hit a hard Cloudflare/challenge wall.
                    val aborted = if (forceUserAttempt) {
                        false
                    } else {
                        startGen != cancelGen.get() ||
                            !com.hikari.app.data.SearchScope.serverPageOpen ||
                            com.hikari.app.data.ContentRepository.playbackYieldingNow() ||
                            knownDeadPage(url) || knownChallenge(url) ||
                            (knownBad(url) && !isYtDlpCandidate(url)) ||
                            isDeadHostCooling(url)
                    }
                    // Bounded quick fallback for unresolved embed/token hosts so we
                    // never block switching to working servers for 35+ seconds.
                    val ytTimeoutMs = if (forceUserAttempt) 12_000L else 6_000L
                    if (resolved == null && !aborted && isYtDlpCandidate(url)) {
                        val yt = try {
                            withTimeoutOrNull(ytTimeoutMs) { YtDlpExtractor.extractBest(url, headers) }
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Throwable) {
                            null
                        }
                        if (!yt.isNullOrBlank()) {
                            com.hikari.app.data.Logs.log(
                                "Probe",
                                "yt-dlp resolved host=$host in ${System.currentTimeMillis() - t0}ms",
                            )
                            resolved = Resolved(yt, null)
                        }
                    }
                    currentCoroutineContext().ensureActive()
                    // Nothing from the direct walk: this may be an ordinary page
                    // whose player builds the URL in JS. Mine it (and, if needed,
                    // let it run headless once — unless it already proved dead/403).
                    if (resolved == null && !aborted &&
                        (forceUserAttempt ||
                            (!knownDeadPage(url) && !knownBad(url) && !knownChallenge(url) &&
                                !isDeadHostCooling(url) &&
                                !com.hikari.app.data.ContentRepository.playbackYieldingNow())) &&
                        com.hikari.app.cs3.UniversalExtractor.isPage(url)
                    ) {
                        val srcs = try {
                            withTimeoutOrNull(10_000L) {
                                com.hikari.app.cs3.UniversalExtractor.resolve(url, headers["Referer"])
                            }
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Throwable) {
                            null
                        }
                        val best = srcs?.firstOrNull()
                        if (best != null) {
                            val mime = when {
                                best.isM3u8 -> MimeTypes.APPLICATION_M3U8
                                best.isMpd -> MimeTypes.APPLICATION_MPD
                                else -> null
                            }
                            resolved = Resolved(best.url, mime, best.headers)
                            com.hikari.app.data.Logs.log(
                                "Probe",
                                "page resolved host=$host -> ${best.name}",
                            )
                        }
                    }
                    if (resolved != null) {
                        // Clear any earlier 404/cooldown poison so future lookups &
                        // PlayerActivity immediately use the working resolved stream.
                        badUrls.remove(url)
                        deadHtmlUrls.remove(url)
                        hostOf(url)?.lowercase()?.let { h ->
                            deadHostUntil.remove(h)
                            deadHostStrikes.remove(h)
                        }
                        cache[url] = resolved
                        cacheAt[url] = System.currentTimeMillis()
                        persist()
                    } else if (!aborted && !timedOutFollow) {
                        // Only mark dead AFTER embedResolve, yt-dlp, and UniversalExtractor
                        // have all failed on this URL.
                        if (isYtDlpCandidate(url)) {
                            badUrls.add(url)
                            if (badUrls.size > 2000) runCatching { badUrls.clear() }
                        }
                        noteDeadHostStrike(url)
                    }
                    runCatching { mine.complete(resolved) }
                    com.hikari.app.data.Logs.log(
                        "Probe",
                        "resolve end host=$host in ${System.currentTimeMillis() - t0}ms " +
                            "hit=${resolved != null} mime=${resolved?.mime ?: "-"}",
                    )
                    resolved
                }
            } finally {
                inflight.remove(url, mine)
                runCatching { mine.complete(null) }
            }
        }

    /** Fire-and-forget [warm] on a process-wide scope, so callers (the source
     *  search, the detail screen, the player) can start resolving the servers
     *  they just discovered without waiting on the network. */
    fun warmAsync(sources: List<StreamSource>) {
        if (sources.isEmpty() ||
            !com.hikari.app.data.SearchScope.serverPageOpen ||
            com.hikari.app.data.ContentRepository.playbackYieldingNow()
        ) return
        // Fix 3+6: coalesce overlapping warms — if one is already running,
        // skip instead of piling a second 100-URL storm on top of it.
        if (!warmMutex.tryLock()) return
        val startGen = cancelGen.get()
        bgScope.launch {
            try {
                if (startGen == cancelGen.get() &&
                    com.hikari.app.data.SearchScope.serverPageOpen &&
                    !com.hikari.app.data.ContentRepository.playbackYieldingNow()
                ) {
                    runCatching { warm(sources, startGen) }
                }
            } finally {
                runCatching { warmMutex.unlock() }
            }
        }
    }

    /** Extension-local proxy URLs are never probed: their ?url= tokens are
     *  single-use — a probe burns the token the play needs. */
    private fun isLoopbackUrl(url: String): Boolean = hostOf(url)?.lowercase()
        ?.let { it == "localhost" || it == "127.0.0.1" || it == "::1" || it == "[::1]" } == true

    /** Hosts whose links are files even without a media extension
     *  (signed downloads, API downloads, presigned object URLs). */
    private val FILE_HOSTS = listOf(
        "pixeldrain", "cloudflarestorage", "r2.dev", "amazonaws",
        "googleusercontent", "fsl", "hubcdn", "mxcontent",
    )

    /** True when [url] is a confident direct-file link: a media extension,
     *  a manifest/query marker, or a file-host download/API/presigned URL.
     *  Such links play instantly (no probe wait); the player's own error
     *  ladder still retries headers when the host refuses. */
    fun isConfidentFile(url: String): Boolean {
        if (url.isBlank()) return false
        val lower = url.lowercase()
        if (lower.contains(".m3u8") || lower.contains(".mpd")) return true
        if (hasMediaExtension(url)) return true
        if (lower.contains("videoplayback") || lower.contains("mime=video")) return true
        if (lower.contains("/api/file")) return true
        return FILE_HOSTS.any { lower.contains(it) } &&
            (lower.contains("/api/") || lower.contains("download") ||
                lower.contains("token") || lower.contains("sig") ||
                lower.contains("expires") || lower.contains("x-amz-") ||
                lower.contains("videoplayback") || lower.contains("mime=video"))
    }

    /** True when a source URL needs probing: an http(s) non-torrent that isn't
     *  already flagged HLS/DASH and has no media extension ExoPlayer's own
     *  extractors could sniff. */
    fun needsResolve(
        url: String,
        isTorrent: Boolean = false,
        isM3u8: Boolean = false,
        isMpd: Boolean = false,
    ): Boolean {
        if (isTorrent) return false
        if (isLoopbackUrl(url)) return false
        if (!url.startsWith("http://") && !url.startsWith("https://")) return false
        // A host that already answered 403/428 is probed before playback even
        // when the URL looks like a plain media file or an HLS/DASH manifest.
        if (knownChallenge(url)) return true
        if (isM3u8 || isMpd) return false
        if (url.contains(".m3u8", true) || url.contains(".mpd", true)) return false
        if (url.contains("master.txt", true)) return false
        // Confident file links (API/presigned/signed downloads, media
        // extensions) go straight to the player with no probe wait.
        if (isConfidentFile(url)) return false
        return !hasMediaExtension(url)
    }

    private val MEDIA_EXTENSIONS = listOf(
        ".mp4", ".webm", ".mkv", ".flv", ".avi", ".mov", ".m4v", ".m4s", ".ism", ".isml",
        ".ts", ".mp3", ".aac", ".ogg", ".ogv", ".m4a", ".wav", ".flac",
        ".3gp", ".mpg", ".mpeg", ".opus", ".wmv",
    )

    private val ARCHIVE_EXTENSIONS = listOf(".zip", ".rar", ".7z", ".tar", ".gz", ".001")

    /** True when a URL points at an ARCHIVE of a video rather than a video:
     *  hubcloud hands out `.mkv.zip` links in quality mode, and no player can
     *  play one directly. Such a source is kept (it is real content, just
     *  wrapped) but must never be the server playback STARTS on — ExoPlayer can
     *  only fail on it, which used to burn a whole prepare+error cycle before
     *  the failover got to a real video. */
    fun isArchive(url: String): Boolean {
        if (url.isBlank()) return false
        val path = url.substringBefore('?').substringBefore('#').lowercase()
        return ARCHIVE_EXTENSIONS.any { path.endsWith(it) }
    }

    private fun hasMediaExtension(url: String): Boolean {
        val clean = url.substringBefore('?').substringBefore('#')
        return MEDIA_EXTENSIONS.any { clean.endsWith(it, ignoreCase = true) }
    }

    /** Returns [src] rewritten to its resolved URL/mime — or [src] unchanged
     *  when [resolved] adds nothing. */
    fun apply(src: StreamSource, resolved: Resolved): StreamSource {
        val m3u8 = resolved.mime == MimeTypes.APPLICATION_M3U8
        val mpd = resolved.mime == MimeTypes.APPLICATION_MPD
        val ss = resolved.mime == "application/vnd.ms-sstr+xml" ||
            PrismMediaExtractor.isSmoothStreamingUrl(resolved.url)
        if (resolved.url == src.url && src.isM3u8 == m3u8 && src.isMpd == mpd && src.isSs == ss &&
            resolved.headers == null
        ) return src
        return src.copy(
            url = resolved.url,
            isM3u8 = m3u8,
            isMpd = mpd,
            isSs = ss,
            headers = resolved.headers ?: src.headers,
        )
    }

    /** Warms the cache for every source that needs resolution, a few at a time,
     *  so a server pick (or an auto-failover) is usually already cached. */
    suspend fun warm(sources: List<StreamSource>, startGen: Int = cancelGen.get()) {
        if (startGen != cancelGen.get() ||
            !com.hikari.app.data.SearchScope.serverPageOpen ||
            com.hikari.app.data.ContentRepository.playbackYieldingNow()
        ) return
        val targets = sources
            .filter {
                it.url.isNotBlank() &&
                    !knownBad(it.url) &&
                    !knownDeadPage(it.url) &&
                    !isDeadHostCooling(it.url) &&
                    needsResolve(it.url, it.isTorrent, it.isM3u8, it.isMpd)
            }
        if (targets.isEmpty()) return
        ensureLoaded()
        // Fix 2: verify only the head of the list (origin-first); the tail
        // resolves on tap/failover. Full list still shows — this never filters.
        val pending = targets.filter { cache[it.url] == null }.take(WARM_TOP_N)
        if (pending.isEmpty()) return
        val sem = Semaphore(3)
        coroutineScope {
            pending.map { s ->
                async(Dispatchers.IO) {
                    sem.withPermit {
                        ensureActive()
                        if (startGen != cancelGen.get() ||
                            !com.hikari.app.data.SearchScope.serverPageOpen ||
                            com.hikari.app.data.ContentRepository.playbackYieldingNow() ||
                            isDeadHostCooling(s.url)
                        ) {
                            return@withPermit null
                        }
                        runCatching { resolve(s.url, s.headers) }.getOrNull()
                    }
                }
            }.awaitAll()
        }
    }

    // ---- internals -------------------------------------------------------

    /** Fetches [url] and classifies the head of the response; on a wrapper page
     *  digs out the embedded media URLs and follows the most promising one. At
     *  the TOP level the candidates are raced in parallel, so one dead/slow
     *  candidate no longer serializes the walk behind its own timeout; deeper
     *  hops stay sequential so the thread fan-out can't explode. Returns null —
     *  never throws — on any failure. */
    private fun follow(
        url: String,
        headers: Map<String, String>,
        depth: Int,
        deadline: Long,
    ): Resolved? {
        if (depth > MAX_DEPTH) return null
        // Deadline (not a coroutine timeout): the socket reads below are
        // blocking, so the walk self-limits by checking the clock before each
        // hop instead of relying on cancellation.
        if (System.currentTimeMillis() > deadline) return null
        val response = get(url, headers) ?: run {
            if (depth == 0 && !isYtDlpCandidate(url)) badUrls.add(url)
            noteDeadHostStrike(url)
            com.hikari.app.data.Logs.log("Probe", "net-err host=${hostOf(url) ?: "-"}")
            return null
        }
        response.use { r ->
            if (!r.isSuccessful) {
                com.hikari.app.data.Logs.log("Probe", "hop ${r.code} host=${hostOf(url) ?: "-"}")
                // A Cloudflare answer (403/503 from CF, or a block page) is not
                // a dead URL — it needs the user's own verification. Record the
                // host so every later attempt on it (probe, WebView resolver,
                // source search) is skipped instead of waiting out a timeout,
                // and do NOT remember the URL as bad.
                if (CloudflareVerifier.isCloudflareChallenge(r)) {
                    CloudflareVerifier.markBlocked(url)
                    return null
                }
                // 403/428 without a Cloudflare interstitial is still a refused
                // host: record it so the player probes before playing and
                // skips it once the probe confirms the wall.
                if (r.code == 403 || r.code == 428) noteChallengeHost(url)
                // Remember a terminal answer (server error, gone) so the player
                // can skip truly dead direct links without burning a prepare
                // cycle. Wrapper/embed candidates (like *.sssrr.org/sora/...)
                // often 404 on bare GET yet resolve cleanly via embedResolve or
                // yt-dlp — so defer badUrls marking until those fallbacks fail.
                if ((r.code >= 500 || r.code == 404 || r.code == 410) && !isYtDlpCandidate(url)) {
                    badUrls.add(url)
                    if (badUrls.size > 2000) runCatching { badUrls.clear() }
                }
                // Generalized embed resolution: file-host URLs often point at
                // an embed PAGE (or a guessed file URL that 404s), while the
                // real tokenized file URL lives in the page's packed JS.
                // Fetch the page, unpack, and follow its media candidates.
                if (depth == 0) {
                    val viaEmbed = embedResolve(url, headers, deadline)
                    if (viaEmbed != null) return viaEmbed
                }
                return null
            }
            val ct = r.headers["Content-Type"]?.lowercase() ?: ""
            // Fix 4: never buffer a body just to classify it. Playable types
            // return on headers alone; only wrapper pages pay for a sniff.
            if (ct.contains("mpegurl") || ct.contains("m3u8")) {
                return Resolved(url, MimeTypes.APPLICATION_M3U8)
            }
            if (ct.contains("dash+xml") || ct.contains("mpd")) {
                return Resolved(url, MimeTypes.APPLICATION_MPD)
            }
            if (ct.startsWith("video/") || ct.startsWith("audio/")) {
                return Resolved(url, null)
            }
            val body = r.body ?: return null
            // octet-stream is often a direct MKV/WebM/MP4 file (R2 / Pixeldrain / Workers)
            // or a binary/zip dead-end: sniff 8KB for container magic bytes.
            val sniffLen = if ("octet-stream" in ct) OCTET_SNIFF_BYTES else HEAD_BYTES
            val rawBytes: ByteArray = try {
                val buf = ByteArray(sniffLen)
                val input = body.byteStream()
                var read = 0
                while (read < buf.size) {
                    if (System.currentTimeMillis() > deadline) break
                    val n = input.read(buf, read, buf.size - read)
                    if (n < 0) break
                    read += n
                }
                buf.copyOf(read)
            } catch (t: Throwable) {
                return null
            }
            // ISO-8859-1 keeps the raw bytes, so text/magic checks stay exact.
            val head: String = String(rawBytes, Charsets.ISO_8859_1)
            val trimmed = head.trimStart()
            // A managed Cloudflare challenge is often served as a HTTP 200
            // carrying the interstitial HTML — nothing on it is playable, and
            // the host now needs the user's own verification. Record it and
            // stop the walk here rather than mining the page for URLs.
            if (CloudflareVerifier.isCloudflareChallenge(r, head.lowercase())) {
                CloudflareVerifier.markBlocked(url)
                return null
            }
            if (trimmed.startsWith("#EXTM3U") || ct.contains("mpegurl") || ct.contains("m3u8")) {
                return Resolved(url, MimeTypes.APPLICATION_M3U8)
            }
            if ((trimmed.startsWith("<?xml") && head.contains("<MPD")) || ct.contains("dash+xml")) {
                return Resolved(url, MimeTypes.APPLICATION_MPD)
            }
            // Images, fonts and stylesheets are never video: a CDN pixel or
            // webfont must not be handed to the player as a "video".
            if (MediaSniff.isImageOrFont(r.headers["Content-Type"], rawBytes)) {
                deadHtmlUrls.add(url)
                if (deadHtmlUrls.size > 2000) runCatching { deadHtmlUrls.clear() }
                return null
            }
            val looksDirectBinaryVideo =
                ct.startsWith("video/") || ct.startsWith("audio/") ||
                    trimmed.startsWith("ftyp") || trimmed.startsWith("\u0000\u0000\u0000\u0018ftyp") ||
                    (rawBytes.size >= 8 && rawBytes[4] == 'f'.code.toByte() && rawBytes[5] == 't'.code.toByte() &&
                        rawBytes[6] == 'y'.code.toByte() && rawBytes[7] == 'p'.code.toByte()) ||
                    // EBML header -> MKV / WebM
                    (rawBytes.size >= 4 && rawBytes[0] == 0x1A.toByte() && rawBytes[1] == 0x45.toByte() &&
                        rawBytes[2] == 0xDF.toByte() && rawBytes[3] == 0xA3.toByte()) ||
                    // FLV
                    (rawBytes.size >= 3 && rawBytes[0] == 'F'.code.toByte() &&
                        rawBytes[1] == 'L'.code.toByte() && rawBytes[2] == 'V'.code.toByte()) ||
                    // Ogg / OGV / Opus
                    (rawBytes.size >= 4 && rawBytes[0] == 'O'.code.toByte() && rawBytes[1] == 'g'.code.toByte() &&
                        rawBytes[2] == 'g'.code.toByte() && rawBytes[3] == 'S'.code.toByte()) ||
                    // AVI (RIFF....AVI )
                    (rawBytes.size >= 12 && rawBytes[0] == 'R'.code.toByte() && rawBytes[1] == 'I'.code.toByte() &&
                        rawBytes[2] == 'F'.code.toByte() && rawBytes[3] == 'F'.code.toByte() &&
                        rawBytes[8] == 'A'.code.toByte() && rawBytes[9] == 'V'.code.toByte() &&
                        rawBytes[10] == 'I'.code.toByte()) ||
                    // MPEG-TS sync packets (0x47 every 188 bytes)
                    (rawBytes.size >= 189 && rawBytes[0] == 0x47.toByte() && rawBytes[188] == 0x47.toByte()) ||
                    // Extended content sniff (MP4 boxes, audio frames, MPEG-PS).
                    MediaSniff.isMediaBytes(rawBytes)
            if (looksDirectBinaryVideo) {
                return Resolved(url, null)
            }
            // Binary downloads on CDNs like Cloudflare R2 / Pixeldrain often serve
            // large MP4/MKV streams as `application/octet-stream` whose opening bytes
            // start with custom metadata or padding instead of `ftyp` at byte 4.
            val cdLower = (r.headers["Content-Disposition"] ?: "").lowercase()
            val cdIsArchive = ARCHIVE_EXTENSIONS.any { cdLower.contains(it) }
            val cdHasVideoExt = MEDIA_EXTENSIONS.any { cdLower.contains(it) }
            val crTotal = r.headers["Content-Range"]?.substringAfterLast('/')?.trim()?.toLongOrNull() ?: 0L
            val clTotal = r.headers["Content-Length"]?.trim()?.toLongOrNull() ?: 0L
            val looksArchiveMagic =
                (rawBytes.size >= 2 && rawBytes[0] == 'P'.code.toByte() && rawBytes[1] == 'K'.code.toByte()) ||
                    trimmed.startsWith("Rar!") ||
                    (rawBytes.size >= 2 && rawBytes[0] == 0x37.toByte() && rawBytes[1] == 0x7A.toByte())
            val headLow = trimmed.lowercase()
            val looksTextOrHtml = headLow.startsWith("<!doctype") || headLow.startsWith("<html") ||
                headLow.startsWith("{") || headLow.startsWith("[") || headLow.startsWith("<?xml")
            if (("octet-stream" in ct || ct.startsWith("binary/") || cdHasVideoExt) &&
                !cdIsArchive && !looksArchiveMagic && !looksTextOrHtml &&
                (cdHasVideoExt || crTotal >= 512_000L || clTotal >= 512_000L)
            ) {
                return Resolved(url, null)
            }
            val candidates = candidates(head, url)
            if (candidates.isEmpty()) {
                if (ct.contains("text/") || ct.contains("json") || ct.contains("html") || looksTextOrHtml) {
                    deadHtmlUrls.add(url)
                    noteDeadHostStrike(url)
                    if (deadHtmlUrls.size > 2000) runCatching { deadHtmlUrls.clear() }
                }
                com.hikari.app.data.Logs.log(
                    "Probe",
                    "dead-end host=${hostOf(url) ?: "-"} " +
                        "ct=${r.headers["Content-Type"] ?: "-"}",
                )
                // The head-sniff found no candidates (packed JS with the real
                // URL may sit past HEAD_BYTES): one full-page embed attempt.
                if (depth == 0) {
                    val viaEmbed = embedResolve(url, headers, deadline)
                    if (viaEmbed != null) return viaEmbed
                }
                return null
            }
            if (depth == 0 && candidates.size > 1) {
                // Fix 3: at most a 2-way race. 4-way x 4-6 concurrent probes
                // was 16-24 threads per warm before deeper hops.
                val pool = Executors.newFixedThreadPool(minOf(candidates.size, FOLLOW_TOP_FANOUT)) { runnable ->
                    Thread(runnable, "hikari-probe").apply { isDaemon = true }
                }
                try {
                    val done = ExecutorCompletionService<Resolved?>(pool)
                    candidates.forEach { c ->
                        done.submit(Callable { follow(c, headers, depth + 1, deadline) })
                    }
                    repeat(candidates.size) {
                        val res = runCatching { done.take().get() }.getOrNull()
                        if (res != null) return res
                    }
                } finally {
                    pool.shutdownNow()
                }
                return null
            }
            for (c in candidates) {
                val res = follow(c, headers, depth + 1, deadline)
                if (res != null) return res
            }
            return null
        }
    }

    /** Fetches [url] for probing. Sends a Range header so hosts stream just the
     *  opening bytes instead of holding the connection for the whole file, and
     *  closes the body right after reading the head. Returns null — never
     *  throws — on any failure. */
    private fun get(url: String, headers: Map<String, String>, sendRange: Boolean = true): Response? {
        fun buildReq(withRange: Boolean): okhttp3.Request {
            val b = okhttp3.Request.Builder().url(url)
                .header("User-Agent", Http.UA)
            if (withRange) b.header("Range", RANGE_BYTES)
            headers.forEach { (k, v) -> if (!k.equals("Range", ignoreCase = true)) b.header(k, v) }
            if (!headers.keys.any { it.equals("Origin", ignoreCase = true) }) {
                val ref = headers.entries.firstOrNull { it.key.equals("Referer", ignoreCase = true) }?.value
                if (!ref.isNullOrBlank()) {
                    runCatching {
                        val u = java.net.URI(ref)
                        if (!u.scheme.isNullOrBlank() && !u.authority.isNullOrBlank()) {
                            b.header("Origin", "${u.scheme}://${u.authority}")
                        }
                    }
                }
            }
            return b.build()
        }
        fun exec(req: okhttp3.Request): Response? {
            val call = client.newCall(req)
            activeCalls[call] = true
            callsByUrl.computeIfAbsent(url) { ConcurrentHashMap.newKeySet() }.add(call)
            return try {
                call.execute()
            } catch (_: Throwable) {
                null
            } finally {
                activeCalls.remove(call)
                runCatching { callsByUrl[url]?.remove(call) }
            }
        }
        val first = exec(buildReq(sendRange)) ?: return null
        if (!first.isSuccessful && sendRange && (first.code == 403 || first.code == 405 || first.code == 416)) {
            runCatching { first.close() }
            return exec(buildReq(false))
        }
        // A refused media request is as often a header problem as a dead
        // link: retry once with no Referer/Origin before condemning the
        // URL (bounded, single retry, no walk here).
        if (!first.isSuccessful && (first.code == 401 || first.code == 403 || first.code == 428) &&
            headers.keys.any { it.equals("Referer", ignoreCase = true) || it.equals("Origin", ignoreCase = true) }
        ) {
            runCatching { first.close() }
            val b2 = okhttp3.Request.Builder().url(url).header("User-Agent", Http.UA)
            if (sendRange) b2.header("Range", RANGE_BYTES)
            headers.forEach { (k, v) ->
                if (!k.equals("Referer", ignoreCase = true) && !k.equals("Origin", ignoreCase = true) &&
                    !k.equals("Range", ignoreCase = true)
                ) b2.header(k, v)
            }
            return exec(b2.build())
        }
        return first
    }

    /** True when [url] looks like a wrapper/embed/token link that may 404 on a
     *  bare HTTP GET yet still extract cleanly via `yt-dlp` or embed mining. */
    fun isWrapperCandidate(url: String): Boolean = isYtDlpCandidate(url)

    private fun isYtDlpCandidate(url: String): Boolean {
        if (!url.startsWith("http://") && !url.startsWith("https://")) return false
        if (isLoopbackUrl(url)) return false
        if (url.contains("/embed", ignoreCase = true) || url.contains("/e/", ignoreCase = true)) return true
        return !hasMediaExtension(url)
    }

    /** The embed-page form of a file-host URL: same URL with query/fragment
     *  and any trailing media extension stripped (/e/<id>.mp4 -> /e/<id>). */
    private fun embedPageGuess(url: String): String {
        var u = url.substringBefore('?').substringBefore('#')
        val exts = listOf(".m3u8", ".mpd", ".html") + MEDIA_EXTENSIONS
        val ext = exts.firstOrNull { u.endsWith(it, ignoreCase = true) }
        if (ext != null) u = u.dropLast(ext.length)
        return u
    }

    private fun fetchPageText(pageUrl: String, headers: Map<String, String>, deadline: Long): String? {
        val resp = get(pageUrl, headers, sendRange = false) ?: return null
        resp.use { r ->
            if (!r.isSuccessful) return null
            val body = r.body ?: return null
            val cap = 1_500_000
            val buf = ByteArray(cap)
            var read = 0
            try {
                val input = body.byteStream()
                while (read < buf.size) {
                    if (System.currentTimeMillis() > deadline) break
                    val n = input.read(buf, read, buf.size - read)
                    if (n < 0) break
                    read += n
                }
            } catch (_: Throwable) {
                return null
            }
            if (read == 0) return null
            return String(buf, 0, read, Charsets.UTF_8)
        }
    }

    /** Generalized embed resolution (all file-host style servers, not one
     *  brand): fetch the embed page full-text, unpack packed JS and scrape
     *  every media candidate, then follow each candidate with the normal
     *  walk. Depth-0 only, deadline-bound, never throws. */
    private fun embedResolve(url: String, headers: Map<String, String>, deadline: Long): Resolved? {
        val pageUrls = LinkedHashSet<String>()
        pageUrls.add(embedPageGuess(url))
        pageUrls.add(url)
        for (pageUrl in pageUrls) {
            if (System.currentTimeMillis() > deadline) return null
            val html = fetchPageText(pageUrl, headers, deadline) ?: continue
            if (html.isBlank()) continue
            val cands = LinkedHashSet<String>()
            runCatching {
                PrismMediaExtractor.extractFromHtml(html, pageUrl, headers["Referer"])
                    .items.forEach { cands.add(it.url) }
            }
            cands.addAll(candidates(html, pageUrl))
            // The real file request is made by the embed page's player, so
            // its Referer is the embed page — tokenized CDNs check exactly
            // that. Carry it into both the verification fetch and playback.
            val candHeaders = headers.filterKeys { !it.equals("Referer", ignoreCase = true) } +
                ("Referer" to pageUrl)
            for (c in cands) {
                if (c == url || c == pageUrl) continue
                if (System.currentTimeMillis() > deadline) return null
                val res = follow(c, candHeaders, 1, deadline)
                if (res != null) {
                    com.hikari.app.data.Logs.log(
                        "Probe",
                        "embed-resolve hit from=${hostOf(pageUrl) ?: "-"} to=${hostOf(c) ?: "-"}",
                    )
                    return Resolved(res.url, res.mime, candHeaders)
                }
            }
        }
        return null
    }

    /** Finds the media-looking URLs inside a wrapper page's head and ranks them
     *  (m3u8 > mpd > direct video > player paths) so the walk follows the most
     *  promising one first. */
    private fun candidates(head: String, pageUrl: String): List<String> {
        val scored = LinkedHashMap<String, Int>()
        for (m in tokenRe.findAll(head)) {
            val u = m.value.trimEnd(')', ']', '}', ',', ';', '.', '"', '\'')
            if (!u.startsWith("http")) continue
            if (u == pageUrl) continue
            val lower = u.lowercase()
            val score = when {
                "m3u8" in lower -> 100
                "mpd" in lower || "manifest" in lower -> 90
                lower.contains(".mp4") || lower.contains(".webm") || lower.contains(".mkv") ||
                    lower.contains(".m4s") -> 80
                "/get" in lower || "/stream" in lower || "/play" in lower || "/hls" in lower ||
                    "master" in lower || "/video" in lower -> 60
                "video" in lower || "media" in lower || "/embed" in lower -> 40
                else -> 10
            }
            if (score >= 40) scored.putIfAbsent(u, score)
        }
        return scored.entries.sortedByDescending { it.value }.take(CANDIDATE_MAX).map { it.key }
    }
}
