package com.hikari.app.player

import android.content.Context
import android.media.AudioManager
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.Surface
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.TrackGroup
import androidx.media3.common.Tracks
import com.hikari.app.data.Logs
import dev.jdtech.mpv.MPVLib
import okhttp3.OkHttpClient
import java.util.Locale
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * MPV playback engine (libmpv via `dev.jdtech.mpv:libmpv`).
 *
 * One instance backs one playing source, mirroring the ExoPlayer lifecycle:
 * create → options → init → attach surface → loadfile → commands → destroy.
 * All libmpv calls run on a single dedicated thread ([mpvCalls]); state and
 * listener callbacks are posted to the main thread.
 *
 * mpv has no MediaDrm path, so DRM/Telegram/SmoothStreaming sources never
 * reach this engine — the player gates them to Exo before building (see
 * PlayerActivity's mpv fallback). Everything else (progressive, HLS, DASH,
 * torrents-via-URL, local files) plays here, with remote HTTP(S) streams
 * relayed through [MpvHttpProxy] so ExoPlayer's DoH, Cloudflare cookies,
 * CloneHosts, HLS ad-stripping, and disguised-segment unwrapping apply
 * identically to mpv.
 */
class MpvEngine(private val appCtx: Context) {

    data class MpvSubFile(val path: String, val title: String?, val lang: String?)

    data class MpvTrack(
        val mpvId: Int,
        val type: Int,
        val lang: String?,
        val label: String?,
        val codec: String?,
        val width: Int,
        val height: Int,
        val fps: Float,
        val channels: Int,
        val bitrate: Long,
        val selected: Boolean,
        val external: Boolean,
        val isDefault: Boolean = false,
    )

    data class MpvState(
        val posMs: Long = 0L,
        val durMs: Long = 0L,
        val bufferedAheadMs: Long = 0L,
        val playing: Boolean = false,
        val buffering: Boolean = false,
        val seekable: Boolean = true,
        val videoW: Int = 0,
        val videoH: Int = 0,
        val decoder: String? = null,
        val droppedFrames: Long = 0L,
    )

    interface Listener {
        fun onLoaded() {}
        fun onFirstFrame() {}
        fun onReady() {}
        fun onEnded() {}
        fun onError(msg: String) {}
        fun onCue(text: String) {}
        fun onSeek() {}
        fun onPlayingChanged(playing: Boolean) {}
        fun onBuffering(buffering: Boolean) {}
        fun onTracksChanged() {}
        fun onVideoSize(w: Int, h: Int) {}
    }

    data class StartParams(
        val headers: Map<String, String> = emptyMap(),
        val userAgent: String = "",
        val referer: String? = null,
        val subFiles: List<MpvSubFile> = emptyList(),
        val startMs: Long = 0L,
        val title: String = "",
        val speed: Float = 1f,
        val volume01: Float = 1f,
        val volumeBoostOn: Boolean = false,
        /** "auto" | "hw" | "sw" — the player's decoder mode (see DecoderModes). */
        val decoderMode: String = "auto",
        /** Subtitle vertical position 0f (bottom) .. 1f (top). */
        val subPos01: Float = 0f,
        val subFontScale: Float = 1f,
        val hlsMaxBps: Long? = null,
        val glslShaders: List<String> = emptyList(),
        val isM3u8: Boolean = false,
        val isMpd: Boolean = false,
        val httpClient: OkHttpClient? = null,
    )

    private val main = Handler(Looper.getMainLooper())
    private val mpvCalls = Executors.newSingleThreadExecutor { r ->
        Thread(r, "hikari-mpv").also { it.isDaemon = true }
    }

    @Volatile
    var listener: Listener? = null

    @Volatile
    private var created = false
    private var surface: Surface? = null
    private var attachedSurface: Surface? = null
    @Volatile
    private var surfaceWidth: Int = 0
    @Volatile
    private var surfaceHeight: Int = 0
    private var audioManager: AudioManager? = null
    private var audioFocusHeld = false
    private var pausedByFocusLoss = false
    private var wifiLock: WifiManager.WifiLock? = null

    @Volatile
    private var destroyed = false
    @Volatile
    private var loaded = false
    @Volatile
    private var firstFrameFired = false
    @Volatile
    private var readyFired = false
    @Volatile
    private var sawVideoTrack = false
    private var pendingSubs: List<MpvSubFile> = emptyList()
    private var pendingStartMs: Long = 0L
    private var lastCue: String = ""
    private var lastErrorLines: ArrayDeque<String> = ArrayDeque()
    private var proxySessionId: String? = null
    private var lastResizeMode: Int = 0
    private var lastSubDelayMs: Long = 0L

    @Volatile
    private var wantPlaying: Boolean = true
    @Volatile
    private var seekGen: Long = 0L
    @Volatile
    private var lastSeekTargetMs: Long = -1L
    @Volatile
    private var hwFallbackUsed: Boolean = false

    @Volatile
    var state: MpvState = MpvState()
        private set

    @Volatile
    var lastUrl: String = ""
        private set
    @Volatile
    private var lastPlayUrl: String = ""

    private val focusListener = AudioManager.OnAudioFocusChangeListener { change ->
        when (change) {
            AudioManager.AUDIOFOCUS_LOSS, AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                if (state.playing) {
                    pausedByFocusLoss = true
                    pause()
                }
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                if (pausedByFocusLoss) {
                    pausedByFocusLoss = false
                    play()
                }
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> Unit
        }
    }

    private val observer = object : MPVLib.EventObserver {
        override fun event(eventId: Int) {
            when (eventId) {
                MPVLib.MPV_EVENT_FILE_LOADED -> onFileLoaded()
                MPVLib.MPV_EVENT_PLAYBACK_RESTART -> onPlaybackRestart()
                MPVLib.MPV_EVENT_VIDEO_RECONFIG -> onVideoReconfig()
                MPVLib.MPV_EVENT_SEEK -> post { listener?.onSeek() }
                MPVLib.MPV_EVENT_END_FILE -> onEndFile()
            }
        }

        override fun eventProperty(property: String) = Unit

        override fun eventProperty(property: String, value: Long) {
            when (property) {
                "track-list/count", "vid", "aid", "sid" -> {
                    ensureBestVideoTrackAsync()
                    post { listener?.onTracksChanged() }
                }
                "cache-buffering-state" -> {
                    val b = readBuffering()
                    if (state.buffering != b) {
                        state = state.copy(buffering = b)
                        post { listener?.onBuffering(b) }
                    }
                }
                "dwidth", "dheight" -> onVideoReconfig()
                "decoder-frame-drop-count" -> {
                    state = state.copy(droppedFrames = value)
                }
            }
        }

        override fun eventProperty(property: String, value: Double) {
            when (property) {
                "duration" -> {
                    val ms = if (value.isNaN() || value < 0) 0L else (value * 1000).toLong()
                    state = state.copy(durMs = ms)
                }
                "demuxer-cache-duration" -> {
                    val ms = if (value.isNaN() || value < 0) 0L else (value * 1000).toLong()
                    state = state.copy(bufferedAheadMs = ms)
                }
            }
        }

        override fun eventProperty(property: String, value: Boolean) {
            when (property) {
                "pause" -> {
                    state = state.copy(playing = !value)
                    post {
                        listener?.onPlayingChanged(!value)
                        if (!value) listener?.onBuffering(false)
                    }
                }
                "paused-for-cache", "cache-buffering-state", "seeking" -> {
                    val b = readBuffering()
                    state = state.copy(buffering = b)
                    post { listener?.onBuffering(b) }
                }
                "core-idle" -> {
                    if (!value) {
                        val b = readBuffering()
                        if (state.buffering != b) {
                            state = state.copy(buffering = b)
                            post { listener?.onBuffering(b) }
                        }
                    }
                }
                "seekable" -> state = state.copy(seekable = value)
            }
        }

        override fun eventProperty(property: String, value: String) {
            when (property) {
                "sub-text" -> {
                    val t = value.trim()
                    if (t != lastCue) {
                        lastCue = t
                        post { listener?.onCue(t) }
                    }
                }
                "hwdec-current" -> state = state.copy(decoder = value)
            }
        }
    }

    private val logObserver = MPVLib.LogObserver { prefix, level, text ->
        if (level <= MPVLib.MPV_LOG_LEVEL_WARN) {
            val t = text.trim().take(220)
            if (t.isNotEmpty() && !isNoiseLine(t)) {
                synchronized(lastErrorLines) {
                    lastErrorLines.addLast(t)
                    while (lastErrorLines.size > 4) lastErrorLines.removeFirst()
                }
            }
        } else if (prefix == "demux" || prefix == "stream" || prefix == "hls" || prefix == "http") {
            val t = "$prefix: ${text.trim().take(200)}"
            if (t.isNotBlank()) {
                synchronized(demuxLock) {
                    if (demuxHead.size < 60) demuxHead.addLast(t)
                    demuxTail.addLast(t)
                    while (demuxTail.size > 40) demuxTail.removeFirst()
                }
            }
        }
    }

    private val demuxLock = Any()
    private val demuxHead = ArrayDeque<String>()
    private val demuxTail = ArrayDeque<String>()

    /** Demux/stream chatter since load (parse-phase head + recent tail) for
     *  failure diagnosis; consumed (cleared) on read. */
    fun drainDemuxLog(): List<String> {
        synchronized(demuxLock) {
            val out = ArrayList<String>(demuxHead.size + demuxTail.size)
            out.addAll(demuxHead)
            out.addAll(demuxTail)
            demuxHead.clear()
            demuxTail.clear()
            return out
        }
    }

    /** Filter chatter that must never become a failure reason. */
    private fun isNoiseLine(t: String): Boolean {
        if ("vf-remove" in t && "not found" in t) return true
        if ("item label" in t && "not found" in t) return true
        return false
    }

    private fun post(block: () -> Unit) {
        if (!destroyed) main.post { if (!destroyed) runCatching(block) }
    }

    // ---- lifecycle ---------------------------------------------------------

    /** Creates the instance and applies engine options. Surface may be attached later. */
    fun create(params: StartParams): Boolean {
        if (created) return true
        awaitPreviousDestroy()
        if (destroyed) return false
        runCatching { MPVLib.create(appCtx) }.onFailure {
            Logs.log("MpvEngine", "MPVLib.create failed: " + (it.message ?: "?"))
            return false
        }
        created = true
        MPVLib.addObserver(observer)
        MPVLib.addLogObserver(logObserver)
        opt("vo", "gpu")
        opt("gpu-context", "android")
        opt("opengl-es", "yes")
        opt("ao", "audiotrack")
        opt("hwdec", hwdecFor(params.decoderMode))
        opt("ytdl", "no")
        opt("msg-level", "all=warn,demux=v,stream=v")
        opt("sub-auto", "no")
        opt("sub-visibility", "no")
        opt("sub-ass-override", "strip")
        opt("demuxer-lavf-o", "allowed_extensions=ALL,extension_picky=0")
        opt("tls-verify", "no")
        opt("network-timeout", "25")
        opt("vd-lavc-threads", "0")
        opt("vd-lavc-fast", "yes")
        opt("framedrop", "vo")
        opt("hr-seek", "default")
        opt("hr-seek-framedrop", "yes")
        opt("demuxer-seekable-cache", "auto")
        opt("demuxer-lavf-hacks", "yes")
        opt("demuxer-lavf-propagate-opts", "yes")
        opt("audio-fallback-to-null", "yes")
        opt("cache", "yes")
        opt("cache-pause", "yes")
        opt("cache-pause-wait", "0.75")
        opt("cache-secs", "40")
        opt("demuxer-readahead-secs", "24")
        opt("demuxer-max-bytes", "64MiB")
        opt("demuxer-max-back-bytes", "24MiB")
        opt("volume-max", if (params.volumeBoostOn) "200" else "100")
        opt("volume", ((params.volume01.coerceIn(0f, 1f)) * 100f).toInt().coerceIn(0, 200).toString())
        opt("speed", params.speed.toString())
        if (surfaceWidth > 0 && surfaceHeight > 0) {
            opt("android-surface-size", "${surfaceWidth}x${surfaceHeight}")
        }
        params.hlsMaxBps?.takeIf { it > 0 }?.let { opt("hls-bitrate", it.toString()) }
        if (params.glslShaders.isNotEmpty()) {
            opt("glsl-shaders", params.glslShaders.joinToString(":"))
        }
        if (params.httpClient == null) {
            if (params.userAgent.isNotBlank()) opt("user-agent", params.userAgent)
            params.referer?.takeIf { it.isNotBlank() }?.let { opt("referrer", it) }
            val fields = httpHeaderFields(params.headers)
            if (fields.isNotBlank()) opt("http-header-fields", fields)
        }
        runCatching { MPVLib.init() }.onFailure {
            Logs.log("MpvEngine", "init failed: ${it.message}")
            destroy()
            return false
        }
        MPVLib.observeProperty("pause", MPVLib.MPV_FORMAT_FLAG)
        MPVLib.observeProperty("paused-for-cache", MPVLib.MPV_FORMAT_FLAG)
        MPVLib.observeProperty("seeking", MPVLib.MPV_FORMAT_FLAG)
        MPVLib.observeProperty("core-idle", MPVLib.MPV_FORMAT_FLAG)
        MPVLib.observeProperty("cache-buffering-state", MPVLib.MPV_FORMAT_INT64)
        MPVLib.observeProperty("seekable", MPVLib.MPV_FORMAT_FLAG)
        MPVLib.observeProperty("duration", MPVLib.MPV_FORMAT_DOUBLE)
        MPVLib.observeProperty("demuxer-cache-duration", MPVLib.MPV_FORMAT_DOUBLE)
        MPVLib.observeProperty("dwidth", MPVLib.MPV_FORMAT_INT64)
        MPVLib.observeProperty("dheight", MPVLib.MPV_FORMAT_INT64)
        MPVLib.observeProperty("track-list/count", MPVLib.MPV_FORMAT_INT64)
        MPVLib.observeProperty("vid", MPVLib.MPV_FORMAT_INT64)
        MPVLib.observeProperty("aid", MPVLib.MPV_FORMAT_INT64)
        MPVLib.observeProperty("sid", MPVLib.MPV_FORMAT_INT64)
        MPVLib.observeProperty("sub-text", MPVLib.MPV_FORMAT_STRING)
        MPVLib.observeProperty("hwdec-current", MPVLib.MPV_FORMAT_STRING)
        MPVLib.observeProperty("decoder-frame-drop-count", MPVLib.MPV_FORMAT_INT64)
        requestAudioFocus()
        acquireWifiLock()
        startPoller()
        return true
    }

    fun attachSurface(s: Surface?, width: Int = 0, height: Int = 0) {
        surface = s
        if (width > 0 && height > 0) {
            surfaceWidth = width
            surfaceHeight = height
        }
        if (!created || destroyed) return
        val w = if (width > 0) width else surfaceWidth
        val h = if (height > 0) height else surfaceHeight
        mpvCalls.execute {
            runCatching {
                if (s != null) {
                    if (s !== attachedSurface) {
                        MPVLib.attachSurface(s)
                        attachedSurface = s
                    }
                    if (w > 0 && h > 0) {
                        MPVLib.setPropertyString("android-surface-size", "${w}x${h}")
                    }
                    applyResizeModeOnMpvThread(lastResizeMode, w, h)
                } else {
                    if (attachedSurface != null) {
                        MPVLib.detachSurface()
                        attachedSurface = null
                    }
                }
            }.onFailure { Logs.log("MpvEngine", "surface attach failed: ${it.message}") }
        }
    }

    fun updateSurfaceSize(width: Int, height: Int) {
        if (width <= 0 || height <= 0) return
        surfaceWidth = width
        surfaceHeight = height
        if (!created || destroyed) return
        mpvCalls.execute {
            runCatching {
                MPVLib.setPropertyString("android-surface-size", "${width}x${height}")
                if (lastResizeMode != 0) {
                    applyResizeModeOnMpvThread(lastResizeMode, width, height)
                }
            }.onFailure { Logs.log("MpvEngine", "surface size update failed: ${it.message}") }
        }
    }

    /**
     * Synchronously detaches the native surface before Android destroys the
     * underlying ANativeWindow (rotation, backgrounding, PiP transitions).
     */
    fun detachSurfaceSync(timeoutMs: Long = 1500L) {
        surface = null
        if (!created || destroyed) return
        val latch = CountDownLatch(1)
        val submitted = runCatching {
            mpvCalls.execute {
                try {
                    if (attachedSurface != null) {
                        runCatching { MPVLib.detachSurface() }
                        attachedSurface = null
                    }
                } finally {
                    latch.countDown()
                }
            }
            true
        }.getOrDefault(false)
        if (submitted) {
            runCatching { latch.await(timeoutMs, TimeUnit.MILLISECONDS) }
        }
    }

    fun load(url: String, params: StartParams) {
        if (!created || destroyed) return
        MpvHttpProxy.unregister(proxySessionId)
        proxySessionId = null

        val useProxy = params.httpClient != null &&
            (url.startsWith("http://", ignoreCase = true) || url.startsWith("https://", ignoreCase = true)) &&
            !MpvHttpProxy.isOwnProxyUrl(url)

        val playUrl = if (useProxy) {
            val reg = MpvHttpProxy.register(
                url = url,
                client = params.httpClient!!,
                headers = params.headers,
                userAgent = params.userAgent,
                isM3u8 = params.isM3u8,
                isMpd = params.isMpd,
            )
            if (reg != null) {
                proxySessionId = reg.first
                reg.second
            } else url
        } else url

        lastUrl = url
        lastPlayUrl = playUrl
        loaded = false
        firstFrameFired = false
        readyFired = false
        sawVideoTrack = false
        wantPlaying = true
        seekGen += 1L
        lastSeekTargetMs = -1L
        hwFallbackUsed = false
        lastCue = ""
        synchronized(lastErrorLines) { lastErrorLines.clear() }
        synchronized(demuxLock) { demuxHead.clear(); demuxTail.clear() }
        pendingSubs = params.subFiles
        pendingStartMs = params.startMs
        state = MpvState()
        mpvCalls.execute {
            runCatching {
                runCatching { MPVLib.setPropertyString("start", "none") }
                // Only force-seekable on known VOD/progressive streams so live
                // playlists don't hang inside seeking=true forever.
                MPVLib.setPropertyString(
                    "force-seekable",
                    if (params.isM3u8 || params.isMpd) "no" else "yes",
                )
                MPVLib.setPropertyString(
                    "demuxer-seekable-cache",
                    if (params.isM3u8 || params.isMpd) "auto" else "yes",
                )
                // Critical fix: NEVER run FFmpeg's internal reconnect loop in front
                // of our local loopback MpvHttpProxy (Connection: close): it wedges
                // demux_lavf inside seek() waiting to reconnect a finished socket.
                // OkHttp inside MpvHttpProxy already handles retries, TLS, and DoH.
                MPVLib.setPropertyString(
                    "stream-lavf-o",
                    if (proxySessionId != null) ""
                    else "reconnect=1,reconnect_streamed=1,reconnect_at_eof=0,reconnect_delay_max=3",
                )
                if (proxySessionId != null) {
                    runCatching { MPVLib.command(arrayOf("del", "http-header-fields")) }
                    runCatching { MPVLib.command(arrayOf("del", "referrer")) }
                } else {
                    if (params.userAgent.isNotBlank()) MPVLib.setPropertyString("user-agent", params.userAgent)
                    val ref = params.referer?.takeIf { it.isNotBlank() }
                    if (ref != null) MPVLib.setPropertyString("referrer", ref)
                    else runCatching { MPVLib.command(arrayOf("del", "referrer")) }
                    val fields = httpHeaderFields(params.headers)
                    if (fields.isNotBlank()) MPVLib.setPropertyString("http-header-fields", fields)
                    else runCatching { MPVLib.command(arrayOf("del", "http-header-fields")) }
                }
                MPVLib.setPropertyString("sid", "no")
                MPVLib.setPropertyString("sub-visibility", "no")
                MPVLib.setPropertyDouble("speed", params.speed.toDouble())
                if (lastSubDelayMs != 0L) {
                    MPVLib.setPropertyDouble("sub-delay", lastSubDelayMs / 1000.0)
                }
                if (params.title.isNotBlank()) {
                    runCatching { MPVLib.setPropertyString("force-media-title", params.title) }
                }
                MPVLib.command(arrayOf("loadfile", playUrl, "replace"))
            }.onFailure { e ->
                Logs.log("MpvEngine", "load failed: ${e.message}")
                post { listener?.onError(e.message ?: "mpv load failed") }
            }
        }
    }

    fun destroy() {
        if (destroyed) return
        destroyed = true
        stopPoller()
        abandonAudioFocus()
        releaseWifiLock()
        listener = null
        val wasCreated = created
        created = false
        surface = null
        MpvHttpProxy.unregister(proxySessionId)
        proxySessionId = null
        if (wasCreated) {
            runCatching { MPVLib.removeObserver(observer) }
            runCatching { MPVLib.removeLogObserver(logObserver) }
            val latch = CountDownLatch(1)
            synchronized(nativeLifecycleLock) { pendingDestroyLatch = latch }
            val submitted = runCatching {
                mpvCalls.execute {
                    try {
                        if (attachedSurface != null) {
                            runCatching { MPVLib.detachSurface() }
                            attachedSurface = null
                        }
                        runCatching { MPVLib.destroy() }
                    } finally {
                        latch.countDown()
                    }
                }
                true
            }.getOrDefault(false)
            if (!submitted) latch.countDown()
        }
        mpvCalls.shutdown()
    }

    // ---- transport ----------------------------------------------------------

    fun play() {
        wantPlaying = true
        if (!created || destroyed) return
        mpvCalls.execute { runCatching { MPVLib.setPropertyBoolean("pause", false) } }
    }

    fun pause() {
        wantPlaying = false
        if (!created || destroyed) return
        mpvCalls.execute { runCatching { MPVLib.setPropertyBoolean("pause", true) } }
    }

    fun seekTo(ms: Long) {
        if (!created || destroyed) return
        val targetMs = ms.coerceAtLeast(0L)
        val gen = ++seekGen
        lastSeekTargetMs = targetMs
        state = state.copy(posMs = targetMs, buffering = true)
        post { listener?.onBuffering(true) }
        mpvCalls.execute {
            if (!created || destroyed || gen != seekGen) return@execute
            runCatching {
                // Never leave eof-reached armed from a prior socket close or end-of-buffer.
                MPVLib.setPropertyBoolean("eof-reached", false)
                // Enable seekable once duration is known (handles HLS playlists omitting VOD tag).
                if (state.durMs > 0L) {
                    MPVLib.setPropertyString("force-seekable", "yes")
                }
                MPVLib.command(arrayOf("seek", (targetMs / 1000.0).toString(), "absolute+keyframes"))
                if (wantPlaying && !pausedByFocusLoss) {
                    MPVLib.setPropertyBoolean("pause", false)
                }
            }
        }
        scheduleSeekWatchdog(gen, targetMs, reloadAttempt = 0)
    }

    private fun scheduleSeekWatchdog(gen: Long, targetMs: Long, reloadAttempt: Int) {
        val initialDelay = if (reloadAttempt > 0) 3200L else 1800L
        poller.postDelayed({
            if (destroyed || !created || gen != seekGen || !wantPlaying || pausedByFocusLoss) return@postDelayed
            if (!loaded && reloadAttempt == 0) return@postDelayed
            mpvCalls.execute {
                if (destroyed || !created || gen != seekGen || !wantPlaying || pausedByFocusLoss) return@execute
                runCatching {
                    val seeking = MPVLib.getPropertyBoolean("seeking") == true
                    val pausedForCache = MPVLib.getPropertyBoolean("paused-for-cache") == true
                    val paused = MPVLib.getPropertyBoolean("pause") == true
                    val coreIdle = MPVLib.getPropertyBoolean("core-idle") == true
                    val posBefore = MPVLib.getPropertyDouble("time-pos") ?: -1.0
                    val cacheBefore = MPVLib.getPropertyDouble("demuxer-cache-duration") ?: 0.0
                    if (paused) {
                        MPVLib.setPropertyBoolean("pause", false)
                    }
                    if (!loaded || seeking || pausedForCache || coreIdle) {
                        // Allow 2.2s more for remote segment fetch, then if still wedged
                        // (no position progress AND no cache growth), reload cleanly at targetMs.
                        poller.postDelayed({
                            if (destroyed || !created || gen != seekGen || !wantPlaying || pausedByFocusLoss) return@postDelayed
                            mpvCalls.execute {
                                if (destroyed || !created || gen != seekGen) return@execute
                                val stillSeeking = MPVLib.getPropertyBoolean("seeking") == true
                                val stillCaching = MPVLib.getPropertyBoolean("paused-for-cache") == true
                                val stillIdle = MPVLib.getPropertyBoolean("core-idle") == true
                                val posAfter = MPVLib.getPropertyDouble("time-pos") ?: -1.0
                                val cacheAfter = MPVLib.getPropertyDouble("demuxer-cache-duration") ?: 0.0
                                val moved = posBefore >= 0.0 && posAfter >= 0.0 &&
                                    kotlin.math.abs(posAfter - posBefore) >= 0.20
                                val cacheGrew = cacheAfter > cacheBefore + 0.5 && posAfter >= 0.0 &&
                                    kotlin.math.abs(posAfter * 1000.0 - targetMs) < 30_000.0
                                if ((!loaded || stillSeeking || stillCaching || stillIdle) && !moved && !cacheGrew) {
                                    reloadSeekOnMpvThread(gen, targetMs, reloadAttempt + 1)
                                }
                            }
                        }, 2200L)
                    } else {
                        // Decoder claims ready — verify frames actually advance.
                        poller.postDelayed({
                            if (destroyed || !created || !loaded || gen != seekGen || !wantPlaying || pausedByFocusLoss) return@postDelayed
                            mpvCalls.execute {
                                if (destroyed || !created || !loaded || gen != seekGen) return@execute
                                val pausedNow = MPVLib.getPropertyBoolean("pause") == true
                                val seekingNow = MPVLib.getPropertyBoolean("seeking") == true
                                val cacheNow = MPVLib.getPropertyBoolean("paused-for-cache") == true
                                val posAfter = MPVLib.getPropertyDouble("time-pos") ?: -1.0
                                if (!pausedNow && !seekingNow && !cacheNow &&
                                    posBefore >= 0.0 && posAfter >= 0.0 &&
                                    kotlin.math.abs(posAfter - posBefore) < 0.08
                                ) {
                                    reloadSeekOnMpvThread(gen, targetMs, reloadAttempt + 1)
                                }
                            }
                        }, 1500L)
                    }
                }
            }
        }, initialDelay)
    }

    private fun reloadSeekOnMpvThread(gen: Long, targetMs: Long, nextAttempt: Int) {
        if (destroyed || !created || gen != seekGen || !wantPlaying || pausedByFocusLoss) return
        if (nextAttempt > 3) {
            Logs.log("MpvEngine", "seek recovery exhausted after 3 attempts at ${targetMs / 1000}s — releasing buffering spinner")
            state = state.copy(buffering = false)
            post { listener?.onBuffering(false) }
            return
        }
        // Attempt 1: clean reload keeping hwdec + fresh manifest (bypass cache).
        // Attempt 2: switch to software decoding (avoids MediaTek mediacodec-copy seek flush deadlocks).
        // Attempt 3: clean reload without start= property, then explicit seek after start.
        val curHw = MPVLib.getPropertyString("hwdec-current").orEmpty()
        if (nextAttempt == 2) {
            if (!hwFallbackUsed && curHw.isNotEmpty() && curHw != "no") {
                hwFallbackUsed = true
                Logs.log("MpvEngine", "seek wedged after reload with hwdec=$curHw; retrying at ${targetMs / 1000}s on sw")
                runCatching { MPVLib.setPropertyString("hwdec", "no") }
            } else {
                Logs.log("MpvEngine", "seek stalled again; clean reload #2 at ${targetMs / 1000}s")
            }
        } else if (nextAttempt == 3) {
            Logs.log("MpvEngine", "seek recovery #3 (no start= prop, mute muxed subs) at ${targetMs / 1000}s")
            runCatching { MPVLib.setPropertyString("sid", "no") }
        } else {
            Logs.log("MpvEngine", "seek stalled; clean stream reload at ${targetMs / 1000}s")
        }
        val url = lastPlayUrl
        val rawUpstream = lastUrl
        if (url.isNotBlank()) {
            MpvHttpProxy.clearManifestCache(proxySessionId)
            MpvHttpProxy.cancelSegments(proxySessionId)
            loaded = false
            pendingStartMs = targetMs
            val secStr = String.format(Locale.US, "%.3f", targetMs / 1000.0)
            // Attempt 3 bypasses MpvHttpProxy and loads the direct URL if the
            // local loopback proxy itself stalled during seek on this host.
            val targetUrl = if (nextAttempt == 3 && rawUpstream.isNotBlank() &&
                MpvHttpProxy.isOwnProxyUrl(url) && rawUpstream.startsWith("http", true)
            ) {
                Logs.log("MpvEngine", "seek recovery #3: bypassing local proxy to direct stream at ${targetMs / 1000}s")
                runCatching { MPVLib.setPropertyString("stream-lavf-o", "reconnect=1,reconnect_streamed=1,reconnect_at_eof=0,reconnect_delay_max=2") }
                rawUpstream
            } else url
            runCatching {
                MPVLib.setPropertyBoolean("eof-reached", false)
                MPVLib.setPropertyString("start", if (nextAttempt == 3) "none" else secStr)
                MPVLib.setPropertyBoolean("pause", false)
                MPVLib.command(arrayOf("loadfile", targetUrl, "replace"))
            }
            state = state.copy(posMs = targetMs, buffering = true, playing = true)
            post {
                listener?.onPlayingChanged(true)
                listener?.onBuffering(true)
            }
            if (nextAttempt < 3) {
                scheduleSeekWatchdog(gen, targetMs, reloadAttempt = nextAttempt)
            }
            return
        }
        runCatching {
            MPVLib.command(arrayOf("seek", (targetMs / 1000.0).toString(), "absolute+keyframes"))
            MPVLib.setPropertyBoolean("pause", false)
        }
    }

    fun setSpeed(speed: Float) {
        if (!created || destroyed) return
        mpvCalls.execute { runCatching { MPVLib.setPropertyDouble("speed", speed.toDouble()) } }
    }

    fun setVolume01(v: Float) {
        if (!created || destroyed) return
        val pct = (v.coerceIn(0f, 1f) * 100f).toInt()
        mpvCalls.execute { runCatching { MPVLib.setPropertyInt("volume", pct) } }
    }

    fun setVolumeBoost(on: Boolean) {
        if (!created || destroyed) return
        mpvCalls.execute {
            runCatching {
                MPVLib.setPropertyString("volume-max", if (on) "200" else "100")
            }
        }
    }

    // ---- tracks ---------------------------------------------------------------

    fun selectVideo(mpvId: Int?) {
        if (!created || destroyed) return
        mpvCalls.execute {
            runCatching {
                if (mpvId == null) MPVLib.command(arrayOf("set", "vid", "auto"))
                else MPVLib.setPropertyInt("vid", mpvId)
            }
        }
    }

    fun selectAudio(mpvId: Int?) {
        if (!created || destroyed) return
        mpvCalls.execute {
            runCatching {
                if (mpvId == null) MPVLib.command(arrayOf("set", "aid", "auto"))
                else MPVLib.setPropertyInt("aid", mpvId)
            }
        }
    }

    fun selectSub(mpvId: Int?, bitmap: Boolean = false) {
        if (!created || destroyed) return
        mpvCalls.execute {
            runCatching {
                if (mpvId == null) {
                    MPVLib.setPropertyString("sid", "no")
                    MPVLib.setPropertyString("sub-visibility", "no")
                    lastCue = ""
                    post { listener?.onCue("") }
                } else {
                    MPVLib.setPropertyInt("sid", mpvId)
                    MPVLib.setPropertyString("sub-visibility", if (bitmap) "yes" else "no")
                    if (bitmap) {
                        lastCue = ""
                        post { listener?.onCue("") }
                    }
                }
            }
        }
    }

    fun setSubDelayMs(offsetMs: Long) {
        lastSubDelayMs = offsetMs
        if (!created || destroyed) return
        mpvCalls.execute {
            runCatching { MPVLib.setPropertyDouble("sub-delay", offsetMs / 1000.0) }
        }
    }

    private fun ensureBestVideoTrackAsync() {
        if (!created || destroyed) return
        mpvCalls.execute {
            if (ensureBestVideoTrackOnMpvThread()) {
                post { listener?.onTracksChanged() }
            }
        }
    }

    /**
     * If mpv auto-selected a poster/thumbnail (mjpeg, -1x-1) instead of the
     * feature, switch to the largest real video track. Must run on [mpvCalls].
     */
    private fun ensureBestVideoTrackOnMpvThread(): Boolean {
        if (!created || destroyed) return false
        return runCatching {
            val ts = tracks()
            val vids = ts.filter { it.type == C.TRACK_TYPE_VIDEO }
            if (vids.size == 1 && !isImageCodec(vids[0].codec) && vids[0].selected) return false
            if (!badVideoSelection(ts)) return false
            val best = bestVideoId(ts) ?: return false
            val cur = ts.firstOrNull { it.type == C.TRACK_TYPE_VIDEO && it.selected }?.mpvId
            if (cur != null && cur == best) return false
            MPVLib.setPropertyInt("vid", best)
            Logs.log("MpvEngine", "vid auto-fix: ${cur ?: "-"} -> $best")
            true
        }.getOrDefault(false)
    }

    fun setSubPos01(fraction: Float) {
        if (!created || destroyed) return
        mpvCalls.execute {
            runCatching { MPVLib.setPropertyDouble("sub-pos", (fraction.coerceIn(0f, 1f) * 100.0)) }
        }
    }

    fun setSubFontScale(scale: Float) {
        if (!created || destroyed) return
        mpvCalls.execute {
            runCatching { MPVLib.setPropertyDouble("sub-font-size", 55.0 * scale.coerceIn(0.4f, 3f).toDouble()) }
        }
    }

    fun setHwdec(mode: String) {
        if (!created || destroyed) return
        mpvCalls.execute {
            runCatching { MPVLib.setPropertyString("hwdec", hwdecFor(mode)) }
        }
    }

    /** 0 = fit, 1 = fill (stretch), 2 = zoom (crop). */
    fun setResizeMode(mode: Int, surfaceW: Int = 0, surfaceH: Int = 0) {
        lastResizeMode = mode
        if (!created || destroyed) return
        val w = if (surfaceW > 0) surfaceW else surfaceWidth
        val h = if (surfaceH > 0) surfaceH else surfaceHeight
        mpvCalls.execute {
            runCatching { applyResizeModeOnMpvThread(mode, w, h) }
        }
    }

    private fun applyResizeModeOnMpvThread(mode: Int, surfaceW: Int, surfaceH: Int) {
        when (mode) {
            1 -> {
                MPVLib.setPropertyString("keepaspect", "no")
                MPVLib.setPropertyDouble("panscan", 0.0)
                if (surfaceW > 0 && surfaceH > 0) {
                    MPVLib.setPropertyString("video-aspect-override", "$surfaceW:$surfaceH")
                } else {
                    runCatching { MPVLib.command(arrayOf("del", "video-aspect-override")) }
                }
            }
            2 -> {
                MPVLib.setPropertyString("keepaspect", "yes")
                runCatching { MPVLib.command(arrayOf("del", "video-aspect-override")) }
                MPVLib.setPropertyDouble("panscan", 1.0)
            }
            else -> {
                MPVLib.setPropertyString("keepaspect", "yes")
                runCatching { MPVLib.command(arrayOf("del", "video-aspect-override")) }
                MPVLib.setPropertyDouble("panscan", 0.0)
            }
        }
    }

    fun setHlsMaxBitrate(bps: Long?) {
        if (!created || destroyed) return
        mpvCalls.execute {
            runCatching {
                if (bps == null || bps <= 0) MPVLib.setPropertyString("hls-bitrate", "no")
                else MPVLib.setPropertyString("hls-bitrate", bps.toString())
            }
        }
    }

    fun setGlslShaders(files: List<String>) {
        if (!created || destroyed) return
        mpvCalls.execute {
            runCatching {
                MPVLib.command(arrayOf("change-list", "glsl-shaders", "clr", ""))
                if (files.isNotEmpty()) {
                    MPVLib.setPropertyString("glsl-shaders", files.joinToString(":"))
                }
            }.onFailure {
                runCatching {
                    if (files.isEmpty()) MPVLib.command(arrayOf("del", "glsl-shaders"))
                    else MPVLib.setPropertyString("glsl-shaders", files.joinToString(":"))
                }
            }
        }
    }

    /** Removes one side-loaded subtitle track (see [addSubFile]). */
    fun removeSubFile(mpvId: Int) {
        if (!created || destroyed) return
        mpvCalls.execute {
            runCatching { MPVLib.command(arrayOf("sub-remove", mpvId.toString())) }
                .onFailure { Logs.log("MpvEngine", "sub-remove failed: ${it.message}") }
            main.postDelayed({
                if (!destroyed) post { listener?.onTracksChanged() }
            }, 800L)
        }
    }

    /**
     * Hardware-shader colour grading on `vo=gpu` (brightness/contrast/
     * saturation/gamma/hue in -100..100). Runs directly in the GPU output
     * pass without breaking zero-copy `mediacodec` or forcing CPU `vf=eq`.
     */
    fun setColorGrade(
        brightness: Int = 0,
        contrast: Int = 0,
        saturation: Int = 0,
        gamma: Int = 0,
        hue: Int = 0,
    ) {
        if (!created || destroyed) return
        mpvCalls.execute {
            runCatching {
                MPVLib.setPropertyInt("brightness", brightness.coerceIn(-100, 100))
                MPVLib.setPropertyInt("contrast", contrast.coerceIn(-100, 100))
                MPVLib.setPropertyInt("saturation", saturation.coerceIn(-100, 100))
                MPVLib.setPropertyInt("gamma", gamma.coerceIn(-100, 100))
                MPVLib.setPropertyInt("hue", hue.coerceIn(-100, 100))
            }.onFailure { Logs.log("MpvEngine", "color grade failed: ${it.message}") }
        }
    }

    /** Legacy helper kept for compatibility — parses `eq` args onto GPU properties. */
    fun setEqFilter(eqArgs: String?, hueDeg: Float?) {
        if (eqArgs.isNullOrBlank() && (hueDeg == null || hueDeg == 0f)) {
            setColorGrade(0, 0, 0, 0, 0)
            return
        }
        var bri = 0
        var con = 0
        var sat = 0
        var gam = 0
        eqArgs?.split(':')?.forEach { pair ->
            val k = pair.substringBefore('=').trim()
            val v = pair.substringAfter('=', "").toFloatOrNull() ?: return@forEach
            when (k) {
                "brightness" -> bri = (v * 100f).toInt()
                "contrast" -> con = ((v - 1f) * 100f).toInt()
                "saturation" -> sat = ((v - 1f) * 100f).toInt()
                "gamma" -> gam = ((v - 1f) * 100f).toInt()
            }
        }
        val hue = ((hueDeg ?: 0f) / 180f * 100f).toInt()
        setColorGrade(bri, con, sat, gam, hue)
    }

    /** Side-loads one more subtitle file into the RUNNING file. */
    fun addSubFile(path: String, title: String?, lang: String?, select: Boolean) {
        if (!created || destroyed) return
        if (path.isBlank()) return
        mpvCalls.execute {
            runCatching {
                val cmd = if (select) {
                    arrayOf("sub-add", path, "select", title.orEmpty(), lang.orEmpty())
                } else {
                    arrayOf("sub-add", path, "auto", title.orEmpty(), lang.orEmpty())
                }
                MPVLib.command(cmd)
            }.onFailure { Logs.log("MpvEngine", "sub-add failed: ${it.message}") }
            main.postDelayed({
                if (!destroyed) post { listener?.onTracksChanged() }
            }, 800L)
        }
    }

    /** Snapshot of the current mpv track list (empty until the file loads). */
    fun tracks(): List<MpvTrack> {
        if (!created || destroyed) return emptyList()
        return runCatching {
            val n = MPVLib.getPropertyInt("track-list/count") ?: return emptyList()
            val vid = MPVLib.getPropertyInt("vid")
            val aid = MPVLib.getPropertyInt("aid")
            val sid = MPVLib.getPropertyInt("sid")
            (0 until n.coerceAtMost(200)).mapNotNull { i ->
                val p = "track-list/$i"
                val id = MPVLib.getPropertyInt("$p/id") ?: return@mapNotNull null
                val typeStr = MPVLib.getPropertyString("$p/type") ?: return@mapNotNull null
                val type = when (typeStr) {
                    "video" -> C.TRACK_TYPE_VIDEO
                    "audio" -> C.TRACK_TYPE_AUDIO
                    "sub" -> C.TRACK_TYPE_TEXT
                    else -> return@mapNotNull null
                }
                val selected = when (type) {
                    C.TRACK_TYPE_VIDEO -> vid == id
                    C.TRACK_TYPE_AUDIO -> aid == id
                    else -> sid == id
                }
                MpvTrack(
                    mpvId = id,
                    type = type,
                    lang = MPVLib.getPropertyString("$p/lang")?.takeIf { it.isNotBlank() && it != "und" },
                    label = MPVLib.getPropertyString("$p/title")?.takeIf { it.isNotBlank() },
                    codec = MPVLib.getPropertyString("$p/codec"),
                    width = MPVLib.getPropertyInt("$p/demux-w") ?: 0,
                    height = MPVLib.getPropertyInt("$p/demux-h") ?: 0,
                    fps = MPVLib.getPropertyString("$p/demux-fps")?.toFloatOrNull() ?: 0f,
                    channels = MPVLib.getPropertyInt("$p/demux-channel-count") ?: 0,
                    bitrate = MPVLib.getPropertyInt("$p/demux-bitrate")?.toLong() ?: 0L,
                    selected = selected,
                    external = MPVLib.getPropertyString("$p/external") == "yes",
                    isDefault = MPVLib.getPropertyString("$p/default") == "yes",
                )
            }
        }.getOrDefault(emptyList())
    }

    /** Builds the media3 [Tracks] view of [tracks] so every existing track
     *  sheet, sticky pick, default-audio and dub-plan helper keeps working
     *  unchanged on the mpv engine (the mpv id rides in [Format.id]). */
    fun syntheticTracks(tracks: List<MpvTrack>): Tracks {
        fun fmt(t: MpvTrack): Format {
            val b = Format.Builder()
                .setId(t.mpvId.toString())
                .setLanguage(normalizeLang(t.lang))
            t.label?.let { b.setLabel(it) }
            when (t.type) {
                C.TRACK_TYPE_VIDEO -> {
                    b.setSampleMimeType(videoMimeFor(t.codec))
                    if (t.width > 0 && t.height > 0) b.setWidth(t.width).setHeight(t.height)
                    if (t.fps > 0f) b.setFrameRate(t.fps)
                    if (t.bitrate > 0) b.setPeakBitrate(t.bitrate.toInt().coerceAtMost(Int.MAX_VALUE))
                    t.codec?.let { b.setCodecs(it) }
                }
                C.TRACK_TYPE_AUDIO -> {
                    b.setSampleMimeType(audioMimeFor(t.codec))
                    if (t.channels > 0) b.setChannelCount(t.channels)
                    if (t.bitrate > 0) b.setPeakBitrate(t.bitrate.toInt().coerceAtMost(Int.MAX_VALUE))
                    t.codec?.let { b.setCodecs(it) }
                }
                else -> {
                    b.setSampleMimeType(subMimeFor(t.codec))
                    t.codec?.let { b.setCodecs(it) }
                }
            }
            return b.build()
        }
        val groups = ArrayList<Tracks.Group>()
        fun groupOf(type: Int): Tracks.Group? {
            val ts = tracks.filter { it.type == type }
            if (ts.isEmpty()) return null
            val tg = TrackGroup(*ts.map { fmt(it) }.toTypedArray())
            val support = IntArray(ts.size) { C.FORMAT_HANDLED }
            val selected = BooleanArray(ts.size) { i -> ts[i].selected }
            return Tracks.Group(tg, type == C.TRACK_TYPE_VIDEO && ts.size > 1, support, selected)
        }
        groupOf(C.TRACK_TYPE_VIDEO)?.let { groups += it }
        groupOf(C.TRACK_TYPE_AUDIO)?.let { groups += it }
        groupOf(C.TRACK_TYPE_TEXT)?.let { groups += it }
        return Tracks(groups)
    }

    // ---- internals ------------------------------------------------------------

    private fun opt(name: String, value: String) {
        if (!created) return
        val rc = runCatching { MPVLib.setOptionString(name, value) }.getOrDefault(-1)
        if (rc != 0) Logs.log("MpvEngine", "option $name=$value rejected ($rc)")
    }

    private fun hwdecFor(mode: String): String = when (mode) {
        "hw" -> "mediacodec-copy,mediacodec"
        "sw" -> "no"
        else -> "mediacodec-copy,auto-safe"
    }

    /**
     * 0.4.1 delivers no end-file reason with MPV_EVENT_END_FILE, so a clean
     * EOF and a fatal error look the same here. If a video source never drew
     * a real non-image video frame (e.g. stuck on `mjpeg` 0:01) or the relay
     * saw an HTTP >= 400 status, report failure so failover/fallback runs.
     */
    private fun onEndFile() {
        val httpErr = MpvHttpProxy.lastHttpError(proxySessionId)
        val audioOnlyFinished = !sawVideoTrack && readyFired && state.posMs > 2_000L && httpErr < 400
        if ((!firstFrameFired && !audioOnlyFinished) || (!readyFired && httpErr >= 400)) {
            val lines = synchronized(lastErrorLines) { lastErrorLines.filterNot { isNoiseLine(it) } }
            val baseMsg = lines.joinToString(" | ").take(260)
            val msg = when {
                httpErr >= 400 && baseMsg.isNotBlank() -> "HTTP $httpErr ($baseMsg)"
                httpErr >= 400 -> "HTTP $httpErr"
                baseMsg.isNotBlank() -> baseMsg
                else -> "mpv could not open this source"
            }
            post { listener?.onError(msg) }
        } else {
            post { listener?.onEnded() }
        }
    }

    private fun onFileLoaded() {
        loaded = true
        if (!created || destroyed) return
        mpvCalls.execute {
            runCatching {
                runCatching { MPVLib.setPropertyString("start", "none") }
                ensureBestVideoTrackOnMpvThread()
                for (s in pendingSubs) {
                    runCatching {
                        val cmd = arrayOf(
                            "sub-add", s.path, "auto",
                            s.title.orEmpty(), s.lang.orEmpty(),
                        )
                        MPVLib.command(cmd)
                    }
                }
                pendingSubs = emptyList()
            }
            post { listener?.onLoaded() }
        }
    }

    private fun onPlaybackRestart() {
        if (!created || destroyed) return
        mpvCalls.execute {
            runCatching {
                ensureBestVideoTrackOnMpvThread()
                if (wantPlaying && !pausedByFocusLoss && MPVLib.getPropertyBoolean("pause") == true) {
                    runCatching { MPVLib.setPropertyBoolean("pause", false) }
                }
                val playing = !(MPVLib.getPropertyBoolean("pause") ?: !wantPlaying)
                val seekable = MPVLib.getPropertyBoolean("seekable") ?: true
                val pos = MPVLib.getPropertyDouble("time-pos")
                val posMs = if (pos != null && !pos.isNaN() && pos >= 0) (pos * 1000).toLong() else state.posMs
                state = state.copy(
                    posMs = posMs,
                    playing = playing,
                    buffering = false,
                    seekable = seekable,
                )
                val start = pendingStartMs
                if (start > 2000L) {
                    pendingStartMs = 0L
                    if (seekable && kotlin.math.abs(posMs - start) > 5000L) {
                        runCatching { MPVLib.command(arrayOf("seek", (start / 1000.0).toString(), "absolute+keyframes")) }
                    }
                }
                post {
                    listener?.onPlayingChanged(state.playing)
                    listener?.onBuffering(false)
                    if (!readyFired) {
                        readyFired = true
                        listener?.onReady()
                    }
                }
                checkFirstFrameOnMpvThread()
            }
        }
    }

    private fun checkFirstFrameOnMpvThread() {
        if (!created || destroyed || !loaded || firstFrameFired) return
        val ts = tracks()
        val vids = ts.filter { it.type == C.TRACK_TYPE_VIDEO }
        if (vids.isNotEmpty()) {
            sawVideoTrack = true
            if (badVideoSelection(ts)) {
                if (ensureBestVideoTrackOnMpvThread()) {
                    post { listener?.onTracksChanged() }
                }
                return
            }
            val sel = vids.firstOrNull { it.selected } ?: return
            if (isImageCodec(sel.codec)) return
            val dw = MPVLib.getPropertyInt("dwidth") ?: 0
            val dh = MPVLib.getPropertyInt("dheight") ?: 0
            val pos = MPVLib.getPropertyDouble("time-pos") ?: -1.0
            val vfFps = MPVLib.getPropertyDouble("estimated-vf-fps") ?: 0.0
            if (dw > 0 && dh > 0 && ((!pos.isNaN() && pos > 0.05) || (!vfFps.isNaN() && vfFps > 0.0))) {
                firstFrameFired = true
                state = state.copy(videoW = dw, videoH = dh)
                post {
                    listener?.onVideoSize(dw, dh)
                    listener?.onFirstFrame()
                }
            }
        }
    }

    private fun onVideoReconfig() {
        if (!created || destroyed) return
        val w = MPVLib.getPropertyInt("dwidth") ?: 0
        val h = MPVLib.getPropertyInt("dheight") ?: 0
        if (w > 0 && h > 0) {
            state = state.copy(videoW = w, videoH = h)
            post { listener?.onVideoSize(w, h) }
            Logs.log("MpvEngine", "video size ${w}x$h")
        }
        if (!firstFrameFired && loaded) {
            mpvCalls.execute { checkFirstFrameOnMpvThread() }
        }
    }

    private fun readBuffering(): Boolean {
        if (!created || destroyed) return false
        if (MPVLib.getPropertyBoolean("paused-for-cache") == true) return true
        if (MPVLib.getPropertyBoolean("seeking") == true) return true
        val coreIdle = MPVLib.getPropertyBoolean("core-idle") == true
        return coreIdle && (MPVLib.getPropertyInt("cache-buffering-state") ?: 100) < 100
    }

    // -- 500ms state poller (time-pos/duration are too chatty to observe) ------

    private val poller = Handler(Looper.getMainLooper())
    private var pollerRunning = false
    private val pollTask = object : Runnable {
        override fun run() {
            if (!pollerRunning || destroyed) {
                return
            }
            if (created && loaded) {
                mpvCalls.execute {
                    val prevBuffering = state.buffering
                    val prevPlaying = state.playing
                    val snap = runCatching {
                        if (wantPlaying && !pausedByFocusLoss && MPVLib.getPropertyBoolean("pause") == true) {
                            runCatching { MPVLib.setPropertyBoolean("pause", false) }
                        }
                        val pos = MPVLib.getPropertyDouble("time-pos")
                        val dur = MPVLib.getPropertyDouble("duration")
                        val cacheDur = MPVLib.getPropertyDouble("demuxer-cache-duration")
                        val paused = MPVLib.getPropertyBoolean("pause")
                        val buf = readBuffering()
                        var s = state.copy(buffering = buf)
                        if (pos != null && !pos.isNaN() && pos >= 0) {
                            s = s.copy(posMs = (pos * 1000).toLong())
                        }
                        if (dur != null && !dur.isNaN() && dur >= 0) {
                            s = s.copy(durMs = (dur * 1000).toLong())
                        }
                        if (cacheDur != null && !cacheDur.isNaN() && cacheDur >= 0) {
                            s = s.copy(bufferedAheadMs = (cacheDur * 1000).toLong())
                        }
                        if (paused != null) s = s.copy(playing = !paused)
                        s
                    }.getOrNull()
                    if (snap != null) {
                        state = snap
                        if (snap.buffering != prevBuffering) {
                            post { listener?.onBuffering(snap.buffering) }
                        }
                        if (snap.playing != prevPlaying) {
                            post { listener?.onPlayingChanged(snap.playing) }
                        }
                    }
                    if (!firstFrameFired) {
                        checkFirstFrameOnMpvThread()
                    }
                }
            }
            poller.postDelayed(this, 500L)
        }
    }

    private fun startPoller() {
        if (pollerRunning) return
        pollerRunning = true
        poller.postDelayed(pollTask, 500L)
    }

    private fun stopPoller() {
        pollerRunning = false
        poller.removeCallbacks(pollTask)
    }

    // -- audio focus + wifi lock (what Exo's wake/focus modes do for Exo) -------

    private fun requestAudioFocus() {
        val am = appCtx.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        audioManager = am
        val granted = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = android.media.AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                    .setOnAudioFocusChangeListener(focusListener, main)
                    .setAudioAttributes(
                        android.media.AudioAttributes.Builder()
                            .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                            .setContentType(android.media.AudioAttributes.CONTENT_TYPE_MOVIE)
                            .build(),
                    )
                    .build()
                am.requestAudioFocus(req) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
            } else {
                @Suppress("DEPRECATION")
                am.requestAudioFocus(
                    focusListener,
                    AudioManager.STREAM_MUSIC,
                    AudioManager.AUDIOFOCUS_GAIN,
                ) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
            }
        }.getOrDefault(false)
        audioFocusHeld = granted
    }

    private fun abandonAudioFocus() {
        if (!audioFocusHeld) return
        audioFocusHeld = false
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = android.media.AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                    .setOnAudioFocusChangeListener(focusListener, main)
                    .build()
                audioManager?.abandonAudioFocusRequest(req)
            } else {
                @Suppress("DEPRECATION")
                audioManager?.abandonAudioFocus(focusListener)
            }
        }
    }

    private fun acquireWifiLock() {
        runCatching {
            val wm = appCtx.getSystemService(Context.WIFI_SERVICE) as? WifiManager ?: return
            val lock = wm.createWifiLock(WifiManager.WIFI_MODE_FULL_HIGH_PERF, "hikari:mpv")
            wifiLock = lock
            if (!lock.isHeld) lock.acquire()
        }
    }

    private fun releaseWifiLock() {
        runCatching {
            wifiLock?.let { if (it.isHeld) it.release() }
            wifiLock = null
        }
    }

    companion object {
        private val nativeLifecycleLock = Any()
        @Volatile
        private var pendingDestroyLatch: CountDownLatch? = null

        private fun awaitPreviousDestroy() {
            val latch = synchronized(nativeLifecycleLock) { pendingDestroyLatch } ?: return
            runCatching { latch.await(3000L, TimeUnit.MILLISECONDS) }
            synchronized(nativeLifecycleLock) {
                if (pendingDestroyLatch === latch) pendingDestroyLatch = null
            }
        }

        fun httpHeaderFields(headers: Map<String, String>): String {
            val out = ArrayList<String>(headers.size)
            for ((k, v) in headers) {
                val name = k.trim()
                val value = v.trim().replace('\n', ' ').replace('\r', ' ')
                if (name.isEmpty() || value.isEmpty()) continue
                if (',' in value) continue
                out += "$name: $value"
            }
            return out.joinToString(",")
        }

        private val ISO3_TO_ISO1: Map<String, String> by lazy {
            val m = HashMap<String, String>()
            for (code in Locale.getISOLanguages()) {
                runCatching {
                    val iso3 = Locale(code).isO3Language.lowercase()
                    m.putIfAbsent(iso3, code.lowercase())
                }
            }
            m["alb"] = "sq"; m["arm"] = "hy"; m["baq"] = "eu"; m["bur"] = "my"
            m["chi"] = "zh"; m["cze"] = "cs"; m["dut"] = "nl"; m["fre"] = "fr"
            m["geo"] = "ka"; m["ger"] = "de"; m["gre"] = "el"; m["ice"] = "is"
            m["mac"] = "mk"; m["mao"] = "mi"; m["may"] = "ms"; m["per"] = "fa"
            m["rum"] = "ro"; m["slo"] = "sk"; m["tib"] = "bo"; m["wel"] = "cy"
            m["yid"] = "yi"
            m
        }

        /** mpv reports ISO-639-2 ("eng"); the player matches ISO-639-1 ("en"). */
        fun normalizeLang(lang: String?): String? {
            if (lang.isNullOrBlank() || lang == "und") return null
            val l = lang.trim().lowercase()
            if (l.length == 2) return l
            if (l.length == 3) return ISO3_TO_ISO1[l] ?: l
            return l
        }

        /** Strip mpv filter-label noise from a failure reason so the dialog shows the real cause. */
        fun cleanMpvError(msg: String): String {
            if (msg.isBlank()) return "mpv could not open this source"
            val parts = msg.split("|").map { it.trim() }.filter {
                it.isNotEmpty() && !("vf-remove" in it && "not found" in it) && !("item label" in it && "not found" in it)
            }
            return parts.joinToString(" | ").take(300).ifBlank { "mpv could not open this source" }
        }

        fun isImageCodec(codec: String?): Boolean {
            if (codec.isNullOrBlank()) return false
            val c = codec.lowercase()
            return c == "mjpeg" || c == "mjpg" || c == "png" || c == "bmp" || c == "webp" || c == "gif" || "mjpeg" in c
        }

        fun isBitmapSubCodec(codec: String?): Boolean {
            if (codec.isNullOrBlank()) return false
            val c = codec.lowercase()
            return "pgs" in c || "dvd_subtitle" in c || "vobsub" in c || "dvb" in c || "xsub" in c
        }

        /** Best playable video id: largest non-image track with real dimensions, else null. */
        fun bestVideoId(tracks: List<MpvTrack>): Int? {
            val vids = tracks.filter { it.type == C.TRACK_TYPE_VIDEO }
            if (vids.isEmpty()) return null
            val real = vids.filter { !isImageCodec(it.codec) && it.width > 0 && it.height > 0 }
            val pool = if (real.isNotEmpty()) real else vids.filter { !isImageCodec(it.codec) }
            if (pool.isEmpty()) return null
            return pool.maxWithOrNull(compareBy({ it.width.toLong() * it.height.toLong() }, { it.bitrate }))?.mpvId
        }

        /** True when the current selection is a poster/thumbnail instead of the feature. */
        fun badVideoSelection(tracks: List<MpvTrack>): Boolean {
            val vids = tracks.filter { it.type == C.TRACK_TYPE_VIDEO }
            if (vids.isEmpty()) return false
            val sel = vids.firstOrNull { it.selected } ?: return true
            if (isImageCodec(sel.codec)) return true
            if (sel.width <= 0 || sel.height <= 0) return true
            val best = bestVideoId(tracks)
            if (best != null && best != sel.mpvId) {
                val b = tracks.firstOrNull { it.mpvId == best }
                if (b != null && b.width > 0 && b.height > 0 &&
                    b.width.toLong() * b.height.toLong() > sel.width.toLong() * sel.height.toLong() * 4L
                ) return true
            }
            return false
        }

        private fun videoMimeFor(codec: String?): String? = when {
            codec.isNullOrBlank() -> null
            "av1" in codec -> "video/av01"
            "hevc" in codec || "h265" in codec -> "video/hevc"
            "h264" in codec || codec == "avc" -> "video/avc"
            "vp9" in codec -> "video/x-vnd.on2.vp9"
            "vp8" in codec -> "video/x-vnd.on2.vp8"
            "mpeg4" in codec || "mp4v" in codec -> "video/mp4v-es"
            "mpeg2" in codec -> "video/mpeg2"
            "mpeg1" in codec -> "video/mpeg"
            "theora" in codec -> "video/theora"
            else -> "video/x-unknown"
        }

        private fun audioMimeFor(codec: String?): String? = when {
            codec.isNullOrBlank() -> null
            "aac" in codec || "mp4a" in codec -> "audio/mp4a-latm"
            "ac-3" in codec || codec == "ac3" -> "audio/ac3"
            "eac3" in codec || "ec-3" in codec -> "audio/eac3"
            "opus" in codec -> "audio/opus"
            "vorbis" in codec -> "audio/vorbis"
            "flac" in codec -> "audio/flac"
            "mp3" in codec -> "audio/mpeg"
            "dts" in codec -> "audio/vnd.dts"
            "truehd" in codec || "mlp" in codec -> "audio/true-hd"
            "pcm" in codec -> "audio/raw"
            else -> "audio/x-unknown"
        }

        private fun subMimeFor(codec: String?): String? = when {
            codec.isNullOrBlank() -> null
            "pgs" in codec -> "application/pgs"
            "dvb" in codec -> "application/dvbsubs"
            "dvd_subtitle" in codec || "vobsub" in codec -> "application/vobsub"
            "xsub" in codec -> "application/x-xsub"
            "webvtt" in codec || codec == "vtt" -> "text/vtt"
            "ass" in codec || codec == "ssa" -> "application/x-ass"
            "subrip" in codec || codec == "srt" -> "application/x-subrip"
            "mov_text" in codec || "mp4vtt" in codec -> "application/x-mp4-vtt"
            "ttml" in codec -> "application/ttml+xml"
            else -> "application/x-subrip"
        }
    }
}
