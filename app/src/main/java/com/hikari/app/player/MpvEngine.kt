package com.hikari.app.player

import android.app.ActivityManager
import android.app.ApplicationExitInfo
import android.content.Context
import android.media.AudioManager
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.SystemClock
import android.system.Os
import android.view.Surface
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.TrackGroup
import androidx.media3.common.Tracks
import com.hikari.app.HikariApp
import com.hikari.app.data.Logs
import com.hikari.app.net.CloudflareVerifier
import com.hikari.app.net.Http
import `is`.xyz.mpv.MPV
import `is`.xyz.mpv.MPVNode
import `is`.xyz.mpv.Utils
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import java.io.File
import java.util.Collections
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

/**
 * MPV playback engine built on `io.github.abdallahmehiz:mpv-android-lib:0.2.2`
 * (instance-based `is.xyz.mpv.MPV` + FFmpeg 8 / LIBAVCODEC_63 + libass + libplacebo).
 *
 * Preserves Hikari's complete public API for [MpvPlayerBridge], [MpvSelectionBridge],
 * and [PlayerActivity] with hardened playback stability:
 *  - `vo=null` & `vid=no` until a valid Surface attaches (prevents double MediaCodec open hangs)
 *  - Surface handoff lock (`MpvSurfaceHandoff`) to prevent EGL_BAD_ALLOC when switching streams
 *  - Native crash-loop marker (`MpvCrashGuard`) so a native crash falls back to Exo for that URL
 *  - `fonts.conf` caching + `osc=no` / `load-console=no` / `load-stats-overlay=no` / `load-auto-profiles=no`
 *  - `ao=audiotrack,opensles` + full `hwdec-codecs` list + `opengl-es=yes`
 *  - Structured `MPVNode.ArrayNode` `http-header-fields` (fixes commas in headers/cookies)
 *    with shared OkHttp cookie jar + Cloudflare `cf_clearance` merging
 *  - Hardware-accelerated GPU `glsl-shaders` (Anime4K) + colour grading (`brightness`/`contrast`/
 *    `saturation`/`gamma`/`hue`) + `demuxer-lavf-o=allowed_extensions=ALL,extension_picky=0`
 *  - Direct HTTP first (avoids loopback proxy overhead on standard CDNs) with automatic
 *    `MpvHttpProxy` fallback & seek-wedge recovery (attempts 1→3 incl. `hwdec=no` fallback).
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
        /** Optional separate audio track URLs (DASH/merged sources). */
        val audioFiles: List<String> = emptyList(),
        /** Network socket/read timeout passed to libmpv (`network-timeout`). */
        val networkTimeoutSecs: Int = 25,
    )

    private val app = appCtx.applicationContext
    private val main = Handler(Looper.getMainLooper())
    private val poller = Handler(Looper.getMainLooper())
    private val mpvCalls = Executors.newSingleThreadExecutor { r ->
        Thread(r, "hikari-mpv").also { it.isDaemon = true }
    }

    @Volatile
    var listener: Listener? = null

    @Volatile
    private var mpv: MPV? = null
    @Volatile
    private var created = false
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
    @Volatile
    private var voConfigured = false
    @Volatile
    private var videoOffForNoSurface = false
    @Volatile
    private var eofReached = false
    @Volatile
    private var seekingFlag = false
    @Volatile
    private var pausedForCacheFlag = false
    @Volatile
    private var coreIdleFlag = false
    @Volatile
    private var pauseFlag = false
    @Volatile
    private var cachePercent = 100
    @Volatile
    private var hwdecCurrent = ""
    @Volatile
    private var timePosS = 0.0
    @Volatile
    private var lastEndErrorCode = 0
    @Volatile
    private var lastEndReason: String? = null
    @Volatile
    private var cachedTracks: List<MpvTrack> = emptyList()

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

    private var pendingSubs: List<MpvSubFile> = emptyList()
    private var pendingStartMs: Long = 0L
    private var lastCue: String = ""
    private val lastErrorLines = ArrayDeque<String>()
    private val demuxLock = Any()
    private val demuxHead = ArrayDeque<String>()
    private val demuxTail = ArrayDeque<String>()

    private var proxySessionId: String? = null
    private var lastParams: StartParams? = null
    private var lastResizeMode: Int = 0
    private var lastSubDelayMs: Long = 0L
    @Volatile
    private var lastSubLook: Map<String, String> = emptyMap()
    private var lastVideoZoom: Float = 1f
    private var lastShaders: List<String> = emptyList()
    private var lastDecoderMode: String = "auto"
    @Volatile private var proxyFallbackUsed = false
    @Volatile private var imageProxyRetryQueued = false
    @Volatile private var imageProxyFailFired = false

    @Volatile
    private var wantPlaying: Boolean = true
    @Volatile
    private var seekGen: Long = 0L
    @Volatile
    private var lastSeekTargetMs: Long = -1L
    @Volatile
    private var hwFallbackUsed: Boolean = false
    @Volatile
    private var lastFileLoadMs: Long = 0L
    @Volatile
    private var lastColorGrade = intArrayOf(0, 0, 0, 0, 0)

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

    private val stallCheck = object : Runnable {
        override fun run() {
            if (destroyed || !created || !loaded) return
            val inSw = hwFallbackUsed || lastDecoderMode == "sw" || hwdecCurrent == "no"
            if (firstFrameFired || timePosS >= 0.25 || inSw) return
            if (!wantPlaying || pausedByFocusLoss || pausedForCacheFlag || surface == null) {
                main.postDelayed(this, HW_STALL_MS)
                return
            }
            hwFallbackUsed = true
            Logs.log("MpvEngine", "no frame from hwdec=$hwdecCurrent after ${HW_STALL_MS}ms; switching to sw")
            logLine("hwdec stall ($hwdecCurrent) -> sw")
            mpvCalls.execute {
                runCatching { mpv?.setPropertyString("hwdec", "no") }
            }
        }
    }

    private val observer = object : MPV.EventObserver {
        override fun eventProperty(property: String) = Unit

        override fun eventProperty(property: String, value: Long) {
            when (property) {
                "width", "dwidth" -> {
                    val w = value.toInt()
                    if (w > 0 && w != state.videoW) {
                        state = state.copy(videoW = w)
                        if (state.videoH > 0) {
                            post { listener?.onVideoSize(state.videoW, state.videoH) }
                        }
                        maybeFireFirstFrame()
                    }
                }
                "height", "dheight" -> {
                    val h = value.toInt()
                    if (h > 0 && h != state.videoH) {
                        state = state.copy(videoH = h)
                        if (state.videoW > 0) {
                            post { listener?.onVideoSize(state.videoW, state.videoH) }
                        }
                        maybeFireFirstFrame()
                    }
                }
                "cache-buffering-state" -> {
                    cachePercent = value.toInt().coerceIn(0, 100)
                    updateBufferingState()
                }
                "decoder-frame-drop-count" -> {
                    state = state.copy(droppedFrames = value.coerceAtLeast(0L))
                }
                "vid", "aid", "sid" -> {
                    post { listener?.onTracksChanged() }
                }
            }
        }

        override fun eventProperty(property: String, value: Double) {
            if (value.isNaN() || value < 0.0) return
            when (property) {
                "time-pos" -> {
                    timePosS = value
                    val ms = (value * 1000.0).toLong()
                    state = state.copy(posMs = ms)
                    if (ms > 50L) {
                        maybeFireFirstFrame()
                        maybeFireReady()
                    }
                }
                "duration" -> {
                    val ms = (value * 1000.0).toLong()
                    state = state.copy(durMs = ms)
                }
                "demuxer-cache-time", "demuxer-cache-duration" -> {
                    val ms = (value * 1000.0).toLong()
                    state = state.copy(bufferedAheadMs = ms)
                }
            }
        }

        override fun eventProperty(property: String, value: Boolean) {
            when (property) {
                "pause" -> {
                    pauseFlag = value
                    val playing = !value
                    if (state.playing != playing) {
                        state = state.copy(playing = playing)
                        post {
                            listener?.onPlayingChanged(playing)
                            if (playing && !pausedForCacheFlag && !seekingFlag) {
                                listener?.onBuffering(false)
                            }
                        }
                    }
                }
                "paused-for-cache" -> {
                    pausedForCacheFlag = value
                    logLine("paused-for-cache=$value")
                    updateBufferingState()
                }
                "seeking" -> {
                    seekingFlag = value
                    logLine("seeking=$value")
                    if (value) post { listener?.onSeek() }
                    updateBufferingState()
                }
                "core-idle" -> {
                    coreIdleFlag = value
                    updateBufferingState()
                }
                "eof-reached" -> {
                    eofReached = value
                    if (value) logLine("eof-reached=true")
                }
                "seekable" -> {
                    state = state.copy(seekable = value)
                }
                "vo-configured" -> {
                    voConfigured = value
                    logLine("vo-configured=$value")
                    if (value) maybeFireFirstFrame()
                }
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
                "hwdec-current" -> {
                    if (value != hwdecCurrent) logLine("hwdec-current=$value")
                    hwdecCurrent = value
                    state = state.copy(decoder = value)
                }
            }
        }

        override fun eventProperty(property: String, value: MPVNode) {
            if (property == "track-list") {
                val parsed = parseTracksNode(value)
                cachedTracks = parsed
                if (parsed.any { it.type == C.TRACK_TYPE_VIDEO && !isImageCodec(it.codec) }) {
                    sawVideoTrack = true
                }
                if (loaded && !firstFrameFired && maybeRetryImageOnlyTrackViaProxy(parsed)) {
                    return
                }
                ensureBestVideoTrackAsync(parsed)
                post { listener?.onTracksChanged() }
                maybeFireFirstFrame()
            }
        }

        override fun event(eventId: Int, data: MPVNode) {
            when (eventId) {
                MPV.mpvEvent.MPV_EVENT_FILE_LOADED -> onFileLoaded()
                MPV.mpvEvent.MPV_EVENT_END_FILE -> {
                    val reason = parseEndReason(data)
                    val err = parseEndError(data)
                    lastEndReason = reason
                    lastEndErrorCode = err
                    onEndFile(reason, err)
                }
            }
        }
    }

    private fun logLine(text: String) {
        val t = text.trim().take(220)
        if (t.isEmpty() || isNoiseLine(t)) return
        synchronized(demuxLock) {
            if (demuxHead.size < 60) demuxHead.addLast(t)
            demuxTail.addLast(t)
            while (demuxTail.size > 40) demuxTail.removeFirst()
        }
    }

    private fun recordError(text: String) {
        val t = text.trim().take(220)
        if (t.isEmpty() || isNoiseLine(t)) return
        synchronized(lastErrorLines) {
            lastErrorLines.addLast(t)
            while (lastErrorLines.size > 6) lastErrorLines.removeFirst()
        }
        logLine(t)
    }

    /** Demux/stream chatter since load for failure diagnosis; consumed on read. */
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

    /** Full live MPV state snapshot for stall/error logs (never logs cookie/token values). */
    fun diagnosticSnapshot(): String {
        val host = runCatching { lastUrl.toHttpUrlOrNull()?.host }.getOrNull() ?: "-"
        val playHost = runCatching { lastPlayUrl.toHttpUrlOrNull()?.host }.getOrNull() ?: "-"
        val st = state
        val tracks = cachedTracks.joinToString(",") { t ->
            val kind = when (t.type) {
                C.TRACK_TYPE_VIDEO -> "v"
                C.TRACK_TYPE_AUDIO -> "a"
                else -> "s"
            }
            "${t.mpvId}:$kind=${t.codec ?: "?"}${if (t.selected) "*" else ""}"
        }.ifBlank { "none" }
        val errs = synchronized(lastErrorLines) { lastErrorLines.joinToString(" ;; ") }.ifBlank { "-" }
        return "host=$host playHost=$playHost proxy=$proxyFallbackUsed created=$created loaded=$loaded " +
            "firstFrame=$firstFrameFired ready=$readyFired vo=$voConfigured sawVideo=$sawVideoTrack " +
            "pos=${st.posMs}ms dur=${st.durMs}ms ahead=${st.bufferedAheadMs}ms cache=${cachePercent}% " +
            "pausedForCache=$pausedForCacheFlag coreIdle=$coreIdleFlag seeking=$seekingFlag eof=$eofReached " +
            "hwdec=${hwdecCurrent.ifBlank { "-" }} surf=${surfaceWidth}x${surfaceHeight} " +
            "endReason=${lastEndReason ?: "-"} endCode=$lastEndErrorCode tracks=[$tracks] lastErr=$errs"
    }

    private fun isNoiseLine(t: String): Boolean {
        if ("vf-remove" in t && "not found" in t) return true
        if ("item label" in t && "not found" in t) return true
        return false
    }

    private fun post(block: () -> Unit) {
        if (!destroyed) main.post { if (!destroyed) runCatching(block) }
    }

    private fun updateBufferingState() {
        val b = pausedForCacheFlag || seekingFlag || (coreIdleFlag && cachePercent < 100 && loaded)
        if (state.buffering != b) {
            state = state.copy(buffering = b)
            post { listener?.onBuffering(b) }
        }
    }

    // ---- lifecycle ---------------------------------------------------------

    /** Creates the instance and applies engine options. Surface may be attached later. */
    fun create(params: StartParams): Boolean {
        if (created) return true
        if (destroyed) return false
        if (nativeLoadFailed) {
            val why = nativeLoadError ?: "native libmpv unavailable"
            Logs.log("MpvEngine", "MPV skipped (previous native load failure): $why")
            recordError("MPV init failed: $why")
            return false
        }
        lastParams = params
        lastDecoderMode = params.decoderMode
        lastShaders = params.glslShaders

        // Arm crash guard + synchronous breadcrumbs BEFORE touching libmpv so
        // any native SIGSEGV/SIGABRT during startup is caught on the next run
        // (stopping crash loops) and records the exact crashing call.
        MpvCrashGuard.playing(app, MpvCrashGuard.INIT_MARKER)
        MpvCrashGuard.recordStep(app, "create:start")

        val createdInstance = runCatching {
            // Unpack libmpv's cacert.pem + fonts.conf assets and point fontconfig
            // at the cache-backed config BEFORE MPV starts libass (avoids 4s font scan).
            MpvCrashGuard.recordStep(app, "create:copyAssets")
            runCatching { Utils.copyAssets(app) }
            val fontsConf = File(app.filesDir, "fonts.conf")
            if (fontsConf.isFile) {
                MpvCrashGuard.recordStep(app, "create:setenv_fontconfig")
                runCatching { Os.setenv("FONTCONFIG_FILE", fontsConf.path, true) }
            }
            val cfgDir = File(app.filesDir, "mpv").apply { mkdirs() }
            val cacheDir = File(app.cacheDir, "mpv").apply { mkdirs() }
            MpvCrashGuard.recordStep(app, "create:before_MPV_ctor")
            val m = MPV(app, cfgDir.path, cacheDir.path)
            MpvCrashGuard.recordStep(app, "create:after_MPV_ctor")

            // Start with vo=null until a real Surface is attached so
            // MediaCodec never opens twice against a missing ANativeWindow.
            val lowEnd = isLowEndDevice(app)
            val initOpts = linkedMapOf(
                "vo" to "null",
                "gpu-context" to "android",
                "opengl-es" to "yes",
                "ao" to "audiotrack,opensles",
                "audio-set-media-role" to "yes",
                "audio-fallback-to-null" to "yes",
                "hwdec" to hwdecFor(params.decoderMode),
                "hwdec-codecs" to "h264,hevc,mpeg4,mpeg2video,vp8,vp9,av1",
                "idle" to "yes",
                "keep-open" to "no",
                "save-position-on-quit" to "no",
                "input-default-bindings" to "no",
                // Disable libmpv's built-in Lua/OSC scripts (prevents startup font scan stall).
                "osc" to "no",
                "ytdl" to "no",
                "load-stats-overlay" to "no",
                "load-console" to "no",
                "load-auto-profiles" to "no",
                // Subtitles: libass handles SRT/VTT/TTML/ASS/SSA cleanly.
                "sub-ass" to "yes",
                "sub-auto" to "no",
                // libmpv owns subtitle rendering (libass) directly so SRT/VTT/ASS/PGS/DVD
                // all render identically without relying on sub-text callbacks while hidden.
                "sub-visibility" to "no",
                "sub-ass-override" to "strip",
                "subs-with-matching-audio" to "yes",
                // Hikari strengths: disguised HLS segments (.jpg/.png/.txt), self-signed mirrors.
                "demuxer-lavf-o" to "allowed_extensions=ALL,extension_picky=0",
                "demuxer-lavf-hacks" to "yes",
                "demuxer-lavf-propagate-opts" to "yes",
                "tls-verify" to "no",
                "network-timeout" to params.networkTimeoutSecs.coerceIn(5, 180).toString(),
                "vd-lavc-threads" to "0",
                "vd-lavc-fast" to "yes",
                "framedrop" to "vo",
                "hr-seek" to "default",
                "hr-seek-framedrop" to "yes",
                "demuxer-seekable-cache" to "auto",
                "cache" to "yes",
                "cache-pause" to "yes",
                "cache-pause-wait" to "0.75",
                "cache-secs" to "40",
                "demuxer-readahead-secs" to "24",
                "demuxer-max-bytes" to if (lowEnd) "48MiB" else "96MiB",
                "demuxer-max-back-bytes" to if (lowEnd) "16MiB" else "32MiB",
                "volume-max" to if (params.volumeBoostOn) "200" else "100",
                "volume" to ((params.volume01.coerceIn(0f, 1f)) * 100f).toInt().coerceIn(0, 200).toString(),
                "speed" to params.speed.toString(),
            )
            MpvCrashGuard.recordStep(app, "create:before_initOpts")
            initOpts.forEach { (k, v) -> opt(m, k, v) }
            if (surfaceWidth > 0 && surfaceHeight > 0) {
                opt(m, "android-surface-size", "${surfaceWidth}x${surfaceHeight}")
            }
            params.hlsMaxBps?.takeIf { it > 0 }?.let { opt(m, "hls-bitrate", it.toString()) }
            if (params.glslShaders.isNotEmpty()) {
                opt(m, "glsl-shaders", params.glslShaders.joinToString(":"))
            }
            MpvCrashGuard.recordStep(app, "create:before_addObserver")
            m.addObserver(observer)
            OBSERVED.forEach { (name, fmt) ->
                MpvCrashGuard.recordStep(app, "create:observe:$name")
                runCatching { m.observeProperty(name, fmt) }
            }
            MpvCrashGuard.recordStep(app, "create:done")
            m
        }.onFailure {
            val detail = it.message ?: it.javaClass.simpleName
            if (isNativeLoadFailure(it)) {
                nativeLoadFailed = true
                nativeLoadError = detail
            }
            MpvCrashGuard.recordStep(app, "create:exception:${it.javaClass.simpleName}")
            MpvCrashGuard.stopped(app)
            Logs.log("MpvEngine", "MPV create failed: $detail")
            recordError("MPV init failed: $detail")
        }.getOrNull() ?: return false

        mpv = createdInstance
        created = true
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
            val m = mpv ?: return@execute
            runCatching {
                if (s != null) {
                    if (s !== attachedSurface) {
                        val waited = MpvSurfaceHandoff.awaitFree()
                        if (waited > 5L) Logs.log("MpvEngine", "surface handoff waited ${waited}ms")
                        MpvCrashGuard.recordStep(app, "attachSurface:before_attach")
                        m.attachSurface(s)
                        attachedSurface = s
                        MpvCrashGuard.recordStep(app, "attachSurface:after_attach")
                    }
                    runCatching { m.setOptionString("force-window", "yes") }
                    runCatching { m.setPropertyString("vo", "gpu") }
                    MpvCrashGuard.recordStep(app, "attachSurface:after_vo_gpu")
                    if (w > 0 && h > 0) {
                        runCatching { m.setPropertyString("android-surface-size", "${w}x${h}") }
                    }
                    if (videoOffForNoSurface) {
                        videoOffForNoSurface = false
                        runCatching { m.setPropertyString("vid", "auto") }
                    }
                    applyResizeModeOnMpvThread(m, lastResizeMode, w, h)
                    if (lastShaders.isNotEmpty()) {
                        applyShadersOnMpvThread(m, lastShaders)
                    }
                    applyColorGradeOnMpvThread(m, lastColorGrade)
                    if (lastVideoZoom > 1.001f) {
                        val log2Zoom = kotlin.math.ln(lastVideoZoom.toDouble()) / kotlin.math.ln(2.0)
                        runCatching { m.setPropertyDouble("video-zoom", log2Zoom) }
                    }
                } else {
                    if (attachedSurface != null) {
                        videoOffForNoSurface = true
                        runCatching { m.setPropertyString("vid", "no") }
                        runCatching { m.setPropertyString("vo", "null") }
                        runCatching { m.setOptionString("force-window", "no") }
                        runCatching { m.detachSurface() }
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
            val m = mpv ?: return@execute
            runCatching {
                m.setPropertyString("android-surface-size", "${width}x${height}")
                if (lastResizeMode != 0) {
                    applyResizeModeOnMpvThread(m, lastResizeMode, width, height)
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
        val latch = java.util.concurrent.CountDownLatch(1)
        val submitted = runCatching {
            mpvCalls.execute {
                try {
                    val m = mpv
                    if (m != null && attachedSurface != null) {
                        videoOffForNoSurface = true
                        runCatching { m.setPropertyString("vid", "no") }
                        runCatching { m.setPropertyString("vo", "null") }
                        runCatching { m.setOptionString("force-window", "no") }
                        runCatching { m.detachSurface() }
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
        lastParams = params
        lastDecoderMode = params.decoderMode
        lastShaders = params.glslShaders
        MpvHttpProxy.unregister(proxySessionId)
        proxySessionId = null
        proxyFallbackUsed = false
        imageProxyRetryQueued = false
        imageProxyFailFired = false

        // Pass direct HTTP URL with structured MPVNode.ArrayNode headers
        // & shared cookies first (avoids loopback proxy overhead on standard CDNs).
        // MpvHttpProxy stays ready as an automatic fallback for seek-wedge / HTTP-blocked hosts.
        val isHttp = url.startsWith("http://", true) || url.startsWith("https://", true)
        val playUrl = url

        lastUrl = url
        lastPlayUrl = playUrl
        loaded = false
        firstFrameFired = false
        readyFired = false
        sawVideoTrack = false
        voConfigured = false
        eofReached = false
        seekingFlag = false
        pausedForCacheFlag = false
        coreIdleFlag = false
        cachePercent = 100
        timePosS = 0.0
        lastEndErrorCode = 0
        lastEndReason = null
        cachedTracks = emptyList()
        wantPlaying = true
        seekGen += 1L
        lastSeekTargetMs = -1L
        hwFallbackUsed = params.decoderMode == "sw"
        lastCue = ""
        lastFileLoadMs = SystemClock.uptimeMillis()
        synchronized(lastErrorLines) { lastErrorLines.clear() }
        synchronized(demuxLock) { demuxHead.clear(); demuxTail.clear() }
        pendingSubs = params.subFiles
        pendingStartMs = params.startMs
        state = MpvState()
        main.removeCallbacks(stallCheck)

        mpvCalls.execute {
            val m = mpv ?: return@execute
            loadOnMpvThread(m, playUrl, params, useProxy = false, startOverrideMs = params.startMs, isHttp = isHttp)
        }
    }

    private fun loadOnMpvThread(
        m: MPV,
        rawUrl: String,
        params: StartParams,
        useProxy: Boolean,
        startOverrideMs: Long,
        isHttp: Boolean,
    ) {
        runCatching {
            val targetUrl = if (useProxy && isHttp && params.httpClient != null && !MpvHttpProxy.isOwnProxyUrl(rawUrl)) {
                val reg = MpvHttpProxy.register(
                    url = rawUrl,
                    client = params.httpClient,
                    headers = params.headers,
                    userAgent = params.userAgent,
                    isM3u8 = params.isM3u8,
                    isMpd = params.isMpd,
                )
                if (reg != null) {
                    proxySessionId = reg.first
                    proxyFallbackUsed = true
                    reg.second
                } else {
                    if (imageProxyRetryQueued && !imageProxyFailFired) {
                        imageProxyFailFired = true
                        Logs.log("MpvEngine", "image-only stream fallback aborted: MpvHttpProxy.register returned null")
                        post { listener?.onError("image-only stream (proxy unavailable)") }
                        return@runCatching
                    }
                    rawUrl
                }
            } else {
                rawUrl
            }
            lastPlayUrl = targetUrl

            val startSec = if (startOverrideMs > 0L) seconds(startOverrideMs) else "none"
            m.setPropertyString("start", startSec)
            m.setPropertyString("force-seekable", if (params.isM3u8 || params.isMpd) "no" else "yes")
            m.setPropertyString("demuxer-seekable-cache", if (params.isM3u8 || params.isMpd) "auto" else "yes")
            m.setPropertyString("hwdec", if (hwFallbackUsed) "no" else hwdecFor(params.decoderMode))

            // NEVER run FFmpeg reconnect loop in front of local MpvHttpProxy (Connection: close).
            m.setPropertyString(
                "stream-lavf-o",
                if (useProxy && proxySessionId != null) ""
                else "reconnect=1,reconnect_streamed=1,reconnect_at_eof=0,reconnect_delay_max=3",
            )

            if (useProxy && proxySessionId != null) {
                runCatching { m.command("del", "http-header-fields") }
                runCatching { m.command("del", "referrer") }
            } else {
                val (mergedHeaders, effectiveUa) = mergeCookiesAndUa(rawUrl, params.headers, params.userAgent, params.referer)
                m.setPropertyString("user-agent", effectiveUa)
                val ref = mergedHeaders.entries.firstOrNull { it.key.equals("Referer", true) }?.value
                    ?: params.referer?.takeIf { it.isNotBlank() }
                if (!ref.isNullOrBlank()) m.setPropertyString("referrer", ref)
                else runCatching { m.command("del", "referrer") }

                val fields = mergedHeaders.entries
                    .filter { (k, v) ->
                        k.isNotBlank() && v.isNotBlank() &&
                            !k.equals("User-Agent", true) &&
                            !k.equals("Referer", true) &&
                            '\n' !in v && '\r' !in v
                    }
                    .map { (k, v) -> "${k.trim()}: ${v.trim()}" }
                m.setPropertyNode(
                    "http-header-fields",
                    MPVNode.ArrayNode(fields.map { MPVNode.StringNode(it) }.toTypedArray()),
                )
            }

            if (params.audioFiles.isNotEmpty()) {
                runCatching {
                    m.setPropertyNode(
                        "audio-files",
                        MPVNode.ArrayNode(params.audioFiles.distinct().map { MPVNode.StringNode(it) }.toTypedArray()),
                    )
                }
            }

            m.setPropertyString("sid", "no")
            m.setPropertyString("sub-visibility", "no")
            m.setPropertyDouble("speed", params.speed.toDouble())
            m.setPropertyDouble("sub-pos", (params.subPos01.coerceIn(0f, 1f) * 100.0))
            m.setPropertyDouble("sub-font-size", 55.0 * params.subFontScale.coerceIn(0.4f, 3f).toDouble())
            lastSubLook.forEach { (k, v) -> runCatching { m.setPropertyString(k, v) } }
            if (lastSubDelayMs != 0L) {
                m.setPropertyDouble("sub-delay", lastSubDelayMs / 1000.0)
            }
            if (params.title.isNotBlank()) {
                runCatching { m.setPropertyString("force-media-title", params.title) }
            }
            if (params.glslShaders.isNotEmpty()) {
                applyShadersOnMpvThread(m, params.glslShaders)
            }
            applyColorGradeOnMpvThread(m, lastColorGrade)
            if (lastVideoZoom > 1.001f) {
                val log2Zoom = kotlin.math.ln(lastVideoZoom.toDouble()) / kotlin.math.ln(2.0)
                runCatching { m.setPropertyDouble("video-zoom", log2Zoom) }
            }

            val hasSurface = surface != null
            if (hasSurface && attachedSurface != null) {
                runCatching { m.setOptionString("force-window", "yes") }
                runCatching { m.setPropertyString("vo", "gpu") }
                videoOffForNoSurface = false
                runCatching { m.setPropertyString("vid", "auto") }
            } else {
                videoOffForNoSurface = true
                runCatching { m.setPropertyString("vid", "no") }
            }

            MpvCrashGuard.playing(app, rawUrl)
            MpvCrashGuard.recordStep(app, "load:before_loadfile")
            m.setPropertyBoolean("pause", !wantPlaying || pausedByFocusLoss)
            m.command("loadfile", targetUrl, "replace")
            MpvCrashGuard.recordStep(app, "load:after_loadfile")
            val loadHost = runCatching { rawUrl.toHttpUrlOrNull()?.host }.getOrNull() ?: "-"
            val refHost = runCatching {
                (params.headers.entries.firstOrNull { it.key.equals("Referer", true) }?.value ?: params.referer)
                    ?.toHttpUrlOrNull()?.host
            }.getOrNull() ?: "-"
            val hdrKeys = params.headers.keys.filter { it.isNotBlank() }.joinToString(",").ifBlank { "-" }
            logLine(
                "loadfile ${if (useProxy && proxySessionId != null) "[proxy]" else "[direct]"} " +
                    "host=$loadHost refHost=$refHost m3u8=${params.isM3u8} mpd=${params.isMpd} " +
                    "netTimeout=${params.networkTimeoutSecs}s hwdec=${if (hwFallbackUsed) "no" else hwdecFor(params.decoderMode)} " +
                    "hasSurface=$hasSurface hdrKeys=[$hdrKeys] audioFiles=${params.audioFiles.size}",
            )
        }.onFailure { e ->
            Logs.log("MpvEngine", "load failed: ${e.message}")
            recordError(e.message ?: "mpv load failed")
            post { listener?.onError(e.message ?: "mpv load failed") }
        }
    }

    fun destroy() {
        if (destroyed) return
        destroyed = true
        main.removeCallbacks(stallCheck)
        stopPoller()
        abandonAudioFocus()
        releaseWifiLock()
        listener = null
        val m = mpv
        mpv = null
        val wasCreated = created
        created = false
        surface = null
        MpvHttpProxy.unregister(proxySessionId)
        proxySessionId = null
        if (wasCreated && m != null) {
            MpvSurfaceHandoff.releasing()
            val queued = runCatching {
                mpvCalls.execute {
                    try {
                        runCatching { m.removeObserver(observer) }
                        // Unload file BEFORE vo=null so libmpv doesn't rebuild MediaCodec with no surface.
                        runCatching { m.command("stop") }
                        runCatching { m.setPropertyString("vo", "null") }
                        runCatching { m.setOptionString("force-window", "no") }
                        if (attachedSurface != null) {
                            runCatching { m.detachSurface() }
                            attachedSurface = null
                        }
                        runCatching { m.close() }
                        MpvCrashGuard.stopped(app)
                    } finally {
                        MpvSurfaceHandoff.released()
                    }
                }
                true
            }.getOrDefault(false)
            if (!queued) MpvSurfaceHandoff.released()
        }
        mpvCalls.shutdown()
    }

    // ---- transport ----------------------------------------------------------

    fun play() {
        wantPlaying = true
        if (!created || destroyed) return
        mpvCalls.execute { runCatching { mpv?.setPropertyBoolean("pause", false) } }
    }

    fun pause() {
        wantPlaying = false
        if (!created || destroyed) return
        mpvCalls.execute { runCatching { mpv?.setPropertyBoolean("pause", true) } }
    }

    fun seekTo(ms: Long) {
        if (!created || destroyed) return
        val targetMs = ms.coerceAtLeast(0L)
        val gen = ++seekGen
        lastSeekTargetMs = targetMs
        state = state.copy(posMs = targetMs, buffering = true)
        post { listener?.onBuffering(true) }
        mpvCalls.execute {
            val m = mpv ?: return@execute
            if (!created || destroyed || gen != seekGen) return@execute
            runCatching {
                m.setPropertyBoolean("eof-reached", false)
                eofReached = false
                if (state.durMs > 0L) {
                    m.setPropertyString("force-seekable", "yes")
                }
                m.command("seek", seconds(targetMs), "absolute+keyframes")
                if (wantPlaying && !pausedByFocusLoss) {
                    m.setPropertyBoolean("pause", false)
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
            val posBefore = timePosS
            val cacheBefore = state.bufferedAheadMs / 1000.0
            mpvCalls.execute {
                if (destroyed || !created || gen != seekGen || !wantPlaying || pausedByFocusLoss) return@execute
                val m = mpv ?: return@execute
                if (pauseFlag) runCatching { m.setPropertyBoolean("pause", false) }
                if (!loaded || seekingFlag || pausedForCacheFlag || coreIdleFlag) {
                    poller.postDelayed({
                        if (destroyed || !created || gen != seekGen || !wantPlaying || pausedByFocusLoss) return@postDelayed
                        val posAfter = timePosS
                        val cacheAfter = state.bufferedAheadMs / 1000.0
                        val moved = posBefore >= 0.0 && posAfter >= 0.0 && kotlin.math.abs(posAfter - posBefore) >= 0.20
                        val cacheGrew = cacheAfter > cacheBefore + 0.5 && posAfter >= 0.0 &&
                            kotlin.math.abs(posAfter * 1000.0 - targetMs) < 30_000.0
                        if ((!loaded || seekingFlag || pausedForCacheFlag || coreIdleFlag) && !moved && !cacheGrew) {
                            mpvCalls.execute { reloadSeekOnMpvThread(gen, targetMs, reloadAttempt + 1) }
                        }
                    }, 2200L)
                } else {
                    poller.postDelayed({
                        if (destroyed || !created || !loaded || gen != seekGen || !wantPlaying || pausedByFocusLoss) return@postDelayed
                        val posAfter = timePosS
                        if (!pauseFlag && !seekingFlag && !pausedForCacheFlag &&
                            posBefore >= 0.0 && posAfter >= 0.0 &&
                            kotlin.math.abs(posAfter - posBefore) < 0.08
                        ) {
                            mpvCalls.execute { reloadSeekOnMpvThread(gen, targetMs, reloadAttempt + 1) }
                        }
                    }, 1500L)
                }
            }
        }, initialDelay)
    }

    private fun reloadSeekOnMpvThread(gen: Long, targetMs: Long, nextAttempt: Int) {
        if (destroyed || !created || gen != seekGen || !wantPlaying || pausedByFocusLoss) return
        val m = mpv ?: return
        val params = lastParams ?: return
        if (nextAttempt > 3) {
            Logs.log("MpvEngine", "seek recovery exhausted after 3 attempts at ${targetMs / 1000}s")
            state = state.copy(buffering = false)
            post { listener?.onBuffering(false) }
            return
        }
        val rawUpstream = lastUrl
        val isHttp = rawUpstream.startsWith("http://", true) || rawUpstream.startsWith("https://", true)
        when (nextAttempt) {
            1 -> Logs.log("MpvEngine", "seek stalled; clean reload #1 at ${targetMs / 1000}s")
            2 -> {
                if (!hwFallbackUsed && hwdecCurrent.isNotEmpty() && hwdecCurrent != "no") {
                    hwFallbackUsed = true
                    Logs.log("MpvEngine", "seek wedged with hwdec=$hwdecCurrent; switching to sw at ${targetMs / 1000}s")
                } else {
                    Logs.log("MpvEngine", "seek stalled; clean reload #2 at ${targetMs / 1000}s")
                }
            }
            3 -> {
                Logs.log("MpvEngine", "seek recovery #3 (toggle proxy, mute subs) at ${targetMs / 1000}s")
                runCatching { m.setPropertyString("sid", "no") }
            }
        }
        MpvHttpProxy.clearManifestCache(proxySessionId)
        MpvHttpProxy.cancelSegments(proxySessionId)
        loaded = false
        pendingStartMs = targetMs
        // Attempt 3 swaps between direct <-> MpvHttpProxy if httpClient is available.
        val wantProxy = if (nextAttempt == 3 && isHttp && params.httpClient != null) !proxyFallbackUsed else proxyFallbackUsed
        if (!wantProxy && proxySessionId != null) {
            MpvHttpProxy.unregister(proxySessionId)
            proxySessionId = null
            proxyFallbackUsed = false
        }
        loadOnMpvThread(
            m = m,
            rawUrl = rawUpstream,
            params = params,
            useProxy = wantProxy,
            startOverrideMs = if (nextAttempt == 3) 0L else targetMs,
            isHttp = isHttp,
        )
        state = state.copy(posMs = targetMs, buffering = true, playing = true)
        post {
            listener?.onPlayingChanged(true)
            listener?.onBuffering(true)
        }
        if (nextAttempt < 3) {
            scheduleSeekWatchdog(gen, targetMs, reloadAttempt = nextAttempt)
        }
    }

    fun setSpeed(speed: Float) {
        if (!created || destroyed) return
        mpvCalls.execute { runCatching { mpv?.setPropertyDouble("speed", speed.toDouble()) } }
    }

    fun setVolume01(v: Float) {
        if (!created || destroyed) return
        val pct = (v.coerceIn(0f, 1f) * 100.0)
        mpvCalls.execute { runCatching { mpv?.setPropertyDouble("volume", pct) } }
    }

    fun setVolumeBoost(on: Boolean) {
        if (!created || destroyed) return
        mpvCalls.execute {
            runCatching { mpv?.setPropertyString("volume-max", if (on) "200" else "100") }
        }
    }

    // ---- tracks ---------------------------------------------------------------

    fun selectVideo(mpvId: Int?) {
        if (!created || destroyed) return
        mpvCalls.execute {
            runCatching { mpv?.setPropertyString("vid", mpvId?.toString() ?: "auto") }
        }
    }

    fun selectAudio(mpvId: Int?) {
        if (!created || destroyed) return
        mpvCalls.execute {
            runCatching { mpv?.setPropertyString("aid", mpvId?.toString() ?: "auto") }
        }
    }

    fun selectSub(mpvId: Int?, bitmap: Boolean = false, external: Boolean = false) {
        if (!created || destroyed) return
        mpvCalls.execute {
            val m = mpv ?: return@execute
            runCatching {
                if (mpvId == null) {
                    m.setPropertyString("sid", "no")
                    m.setPropertyString("sub-visibility", "no")
                    lastCue = ""
                    post { listener?.onCue("") }
                } else {
                    m.setPropertyString("sid", mpvId.toString())
                    // Render all selected subtitles (text + bitmap) via libmpv/libass directly so
                    // tracks never disappear when sub-text fails to emit while sub-visibility=no.
                    // PlayerActivity suppresses SubtitleView draw on MPV so nothing double-renders.
                    m.setPropertyString("sub-visibility", "yes")
                    m.setPropertyDouble("sub-delay", if (external) 0.0 else lastSubDelayMs / 1000.0)
                    lastSubLook.forEach { (k, v) -> runCatching { m.setPropertyString(k, v) } }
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
            runCatching { mpv?.setPropertyDouble("sub-delay", offsetMs / 1000.0) }
        }
    }

    private fun ensureBestVideoTrackAsync(ts: List<MpvTrack>) {
        if (!created || destroyed || videoOffForNoSurface) return
        val vids = ts.filter { it.type == C.TRACK_TYPE_VIDEO }
        if (vids.size == 1 && !isImageCodec(vids[0].codec) && vids[0].selected) return
        if (!badVideoSelection(ts)) return
        val best = bestVideoId(ts) ?: return
        val cur = vids.firstOrNull { it.selected }?.mpvId
        if (cur != null && cur == best) return
        mpvCalls.execute {
            runCatching {
                mpv?.setPropertyString("vid", best.toString())
                Logs.log("MpvEngine", "vid auto-fix: ${cur ?: "-"} -> $best")
            }
        }
    }

    fun setSubPos01(fraction: Float) {
        if (!created || destroyed) return
        mpvCalls.execute {
            runCatching { mpv?.setPropertyDouble("sub-pos", fraction.coerceIn(0f, 1f) * 100.0) }
        }
    }

    fun setSubFontScale(scale: Float) {
        if (!created || destroyed) return
        mpvCalls.execute {
            runCatching { mpv?.setPropertyDouble("sub-font-size", 55.0 * scale.coerceIn(0.4f, 3f).toDouble()) }
        }
    }

    /** Applies Hikari's [SubtitleStyle] directly onto libmpv's libass properties. */
    fun setSubtitleLook(
        enabled: Boolean,
        textColorArgb: Int,
        edge: Int,
        edgeColorArgb: Int,
        backgroundArgb: Int,
        bold: Boolean,
        italic: Boolean,
        fontFamily: String?,
        lift01: Float,
        scale: Float,
    ) {
        fun hex(c: Int) = String.format(Locale.US, "#%08X", c)
        val hasBox = ((backgroundArgb ushr 24) and 0xFF) > 0
        val cleanFont = fontFamily
            ?.replace(Regex("""[,=\r\n"]"""), " ")
            ?.trim()
            ?.takeIf { it.isNotEmpty() && !it.startsWith("file:") }
        val props = if (!enabled) {
            linkedMapOf(
                "sub-ass-override" to "no",
                "sub-pos" to ((1f - lift01.coerceIn(0f, 1f)) * 100f).toInt().toString(),
                "sub-font-size" to (55.0 * scale.coerceIn(0.4f, 3f)).toInt().toString(),
            )
        } else {
            linkedMapOf(
                "sub-color" to hex(textColorArgb),
                "sub-border-color" to hex(edgeColorArgb),
                "sub-back-color" to if (hasBox) hex(backgroundArgb) else "#00000000",
                "sub-border-style" to if (hasBox) "background-box" else "outline-and-shadow",
                "sub-border-size" to when {
                    hasBox -> "2"
                    edge == SubtitleStyle.EDGE_OUTLINE -> "3"
                    else -> "0"
                },
                "sub-shadow-offset" to if (edge == SubtitleStyle.EDGE_SHADOW) "2" else "0",
                "sub-bold" to if (bold) "yes" else "no",
                "sub-italic" to if (italic) "yes" else "no",
                "sub-font" to (cleanFont ?: "sans-serif"),
                "sub-ass-style-overrides" to (cleanFont?.let { "FontName=$it" } ?: ""),
                "sub-ass-override" to "force",
                "sub-pos" to ((1f - lift01.coerceIn(0f, 1f)) * 100f).toInt().toString(),
                "sub-font-size" to (55.0 * scale.coerceIn(0.4f, 3f)).toInt().toString(),
            )
        }
        lastSubLook = props
        if (!created || destroyed) return
        mpvCalls.execute {
            val m = mpv ?: return@execute
            props.forEach { (k, v) -> runCatching { m.setPropertyString(k, v) } }
        }
    }

    fun setHwdec(mode: String) {
        lastDecoderMode = mode
        hwFallbackUsed = mode == "sw"
        if (!created || destroyed) return
        mpvCalls.execute {
            runCatching { mpv?.setPropertyString("hwdec", hwdecFor(mode)) }
        }
    }

    /** 0 = fit, 1 = fill (stretch), 2 = zoom (crop). */
    fun setResizeMode(mode: Int, surfaceW: Int = 0, surfaceH: Int = 0) {
        lastResizeMode = mode
        if (!created || destroyed) return
        val w = if (surfaceW > 0) surfaceW else surfaceWidth
        val h = if (surfaceH > 0) surfaceH else surfaceHeight
        mpvCalls.execute {
            val m = mpv ?: return@execute
            runCatching { applyResizeModeOnMpvThread(m, mode, w, h) }
        }
    }

    private fun applyResizeModeOnMpvThread(m: MPV, mode: Int, surfaceW: Int, surfaceH: Int) {
        when (mode) {
            1 -> {
                m.setPropertyString("keepaspect", "no")
                m.setPropertyDouble("panscan", 0.0)
                if (surfaceW > 0 && surfaceH > 0) {
                    m.setPropertyString("video-aspect-override", "$surfaceW:$surfaceH")
                } else {
                    runCatching { m.command("del", "video-aspect-override") }
                }
            }
            2 -> {
                m.setPropertyString("keepaspect", "yes")
                runCatching { m.command("del", "video-aspect-override") }
                m.setPropertyDouble("panscan", 1.0)
            }
            else -> {
                m.setPropertyString("keepaspect", "yes")
                runCatching { m.command("del", "video-aspect-override") }
                m.setPropertyDouble("panscan", 0.0)
            }
        }
    }

    /** Sets picture zoom factor (1.0 = unzoomed, 2.0 = 2×, 4.0 = 4×) via MPV's
     *  logarithmic `video-zoom` property (`log2(scale)`). */
    fun setVideoZoom(zoom: Float) {
        val z = zoom.toDouble().coerceIn(1.0, 4.0)
        lastVideoZoom = z.toFloat()
        if (!created || destroyed) return
        val log2Zoom = if (z <= 1.001) 0.0 else kotlin.math.ln(z) / kotlin.math.ln(2.0)
        mpvCalls.execute {
            runCatching { mpv?.setPropertyDouble("video-zoom", log2Zoom) }
        }
    }

    fun setHlsMaxBitrate(bps: Long?) {
        if (!created || destroyed) return
        mpvCalls.execute {
            runCatching {
                mpv?.setPropertyString("hls-bitrate", if (bps == null || bps <= 0) "no" else bps.toString())
            }
        }
    }

    fun setGlslShaders(files: List<String>) {
        lastShaders = files
        if (!created || destroyed) return
        mpvCalls.execute {
            val m = mpv ?: return@execute
            applyShadersOnMpvThread(m, files)
        }
    }

    private fun applyShadersOnMpvThread(m: MPV, files: List<String>) {
        runCatching {
            m.command("change-list", "glsl-shaders", "clr", "")
            if (files.isNotEmpty()) {
                m.setPropertyString("glsl-shaders", files.joinToString(":"))
            }
        }.onFailure {
            runCatching {
                if (files.isEmpty()) m.command("del", "glsl-shaders")
                else m.setPropertyString("glsl-shaders", files.joinToString(":"))
            }
        }
    }

    /** Removes one side-loaded subtitle track. */
    fun removeSubFile(mpvId: Int) {
        if (!created || destroyed) return
        mpvCalls.execute {
            runCatching { mpv?.command("sub-remove", mpvId.toString()) }
                .onFailure { Logs.log("MpvEngine", "sub-remove failed: ${it.message}") }
            main.postDelayed({ if (!destroyed) post { listener?.onTracksChanged() } }, 500L)
        }
    }

    /**
     * Hardware-shader colour grading on `vo=gpu` (brightness/contrast/
     * saturation/gamma/hue in -100..100). Runs directly in the GPU output
     * pass without forcing CPU `vf=eq`.
     */
    fun setColorGrade(
        brightness: Int = 0,
        contrast: Int = 0,
        saturation: Int = 0,
        gamma: Int = 0,
        hue: Int = 0,
    ) {
        val b = brightness.coerceIn(-100, 100)
        val c = contrast.coerceIn(-100, 100)
        val s = saturation.coerceIn(-100, 100)
        val g = gamma.coerceIn(-100, 100)
        val h = hue.coerceIn(-100, 100)
        lastColorGrade = intArrayOf(b, c, s, g, h)
        if (!created || destroyed) return
        mpvCalls.execute {
            val m = mpv ?: return@execute
            applyColorGradeOnMpvThread(m, lastColorGrade)
        }
    }

    private fun applyColorGradeOnMpvThread(m: MPV, v: IntArray) {
        runCatching {
            m.setPropertyDouble("brightness", v[0].toDouble())
            m.setPropertyDouble("contrast", v[1].toDouble())
            m.setPropertyDouble("saturation", v[2].toDouble())
            m.setPropertyDouble("gamma", v[3].toDouble())
            m.setPropertyDouble("hue", v[4].toDouble())
        }.onFailure { Logs.log("MpvEngine", "color grade failed: ${it.message}") }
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

    /** Side-loads one more subtitle file into the running file. */
    fun addSubFile(path: String, title: String?, lang: String?, select: Boolean) {
        if (!created || destroyed || path.isBlank()) return
        mpvCalls.execute {
            val m = mpv ?: return@execute
            runCatching {
                m.command("sub-add", path, if (select) "select" else "auto", title.orEmpty(), lang.orEmpty())
                if (select) {
                    m.setPropertyString("sub-visibility", "yes")
                    m.setPropertyDouble("sub-delay", 0.0)
                    lastSubLook.forEach { (k, v) -> runCatching { m.setPropertyString(k, v) } }
                }
            }.onFailure { Logs.log("MpvEngine", "sub-add failed: ${it.message}") }
            main.postDelayed({ if (!destroyed) post { listener?.onTracksChanged() } }, 250L)
            main.postDelayed({ if (!destroyed) post { listener?.onTracksChanged() } }, 900L)
        }
    }

    /** Atomically removes stale external subtitle tracks, side-loads [files],
     *  and selects [selectLabel] (or [selectLang]) with `sub-visibility=yes`
     *  so `sub-remove` and `sub-add` never race on separate queued jobs. */
    fun replaceExternalSubs(
        removeIds: List<Int>,
        files: List<MpvSubFile>,
        selectLabel: String?,
        selectLang: String?,
    ) {
        if (!created || destroyed) return
        mpvCalls.execute {
            val m = mpv ?: return@execute
            for (id in removeIds) {
                runCatching { m.command("sub-remove", id.toString()) }
                    .onFailure { Logs.log("MpvEngine", "sub-remove($id) failed: ${it.message}") }
            }
            val wantLbl = selectLabel?.trim()?.takeIf { it.isNotEmpty() }
            val wantLang = selectLang?.trim()?.takeIf { it.isNotEmpty() }
            var selectedOne = false
            for (f in files) {
                if (f.path.isBlank()) continue
                val lblMatch = wantLbl != null && f.title?.trim().equals(wantLbl, ignoreCase = true)
                val langMatch = !selectedOne && wantLbl == null && wantLang != null &&
                    f.lang?.trim().equals(wantLang, ignoreCase = true)
                val want = lblMatch || langMatch
                if (want) selectedOne = true
                runCatching {
                    m.command("sub-add", f.path, if (want) "select" else "auto", f.title.orEmpty(), f.lang.orEmpty())
                }.onFailure { Logs.log("MpvEngine", "sub-add(${f.title}) failed: ${it.message}") }
            }
            if (selectedOne) {
                runCatching {
                    m.setPropertyString("sub-visibility", "yes")
                    m.setPropertyDouble("sub-delay", 0.0)
                    lastSubLook.forEach { (k, v) -> runCatching { m.setPropertyString(k, v) } }
                    lastCue = ""
                    post { listener?.onCue("") }
                }
            }
            main.postDelayed({ if (!destroyed) post { listener?.onTracksChanged() } }, 250L)
            main.postDelayed({ if (!destroyed) post { listener?.onTracksChanged() } }, 900L)
        }
    }

    /** Snapshot of the current mpv track list (maintained reactively via `track-list` MPVNode). */
    fun tracks(): List<MpvTrack> = cachedTracks

    /** Builds the media3 [Tracks] view of [tracks] so every existing track sheet keeps working. */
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

    private fun opt(m: MPV, name: String, value: String) {
        val rc = runCatching { m.setOptionString(name, value) }.getOrDefault(-1)
        if (rc != 0) Logs.log("MpvEngine", "option $name=$value rejected ($rc)")
    }

    private fun hwdecFor(mode: String): String = when (mode) {
        "hw" -> "mediacodec-copy,mediacodec"
        "sw" -> "no"
        else -> "mediacodec-copy"
    }

    private fun maybeFireFirstFrame() {
        if (firstFrameFired || !loaded || destroyed) return
        if (!voConfigured || surface == null) return
        val w = state.videoW
        val h = state.videoH
        if (w <= 0 || h <= 0) return
        val sel = cachedTracks.firstOrNull { it.type == C.TRACK_TYPE_VIDEO && it.selected }
        if (sel != null && isImageCodec(sel.codec)) return
        if (timePosS <= 0.0) return
        firstFrameFired = true
        main.removeCallbacks(stallCheck)
        val vidSummary = cachedTracks
            .filter { it.type == C.TRACK_TYPE_VIDEO }
            .joinToString(",") { t ->
                val star = if (t.selected) "*" else ""
                "${t.codec ?: "?"}/${t.width}x${t.height}$star"
            }.ifBlank { "none" }
        val audSummary = cachedTracks
            .filter { it.type == C.TRACK_TYPE_AUDIO }
            .joinToString(",") { t ->
                val star = if (t.selected) "*" else ""
                "${t.codec ?: "?"}/${t.channels}ch/${t.lang ?: "-"}$star"
            }.ifBlank { "none" }
        Logs.log(
            "MpvEngine",
            "playing \"${lastParams?.title ?: "?"}\" video=[$vidSummary] ${w}x$h audio=[$audSummary] proxy=$proxyFallbackUsed",
        )
        post {
            listener?.onVideoSize(w, h)
            listener?.onFirstFrame()
        }
    }

    private fun maybeFireReady() {
        if (readyFired || !loaded || destroyed) return
        readyFired = true
        val playing = !pauseFlag
        state = state.copy(playing = playing, buffering = false)
        post {
            listener?.onPlayingChanged(playing)
            listener?.onBuffering(false)
            listener?.onReady()
        }
    }

    private fun maybeRetryImageOnlyTrackViaProxy(tracks: List<MpvTrack>): Boolean {
        if (firstFrameFired || sawVideoTrack || !created || destroyed) return false
        val params = lastParams ?: return false
        val vids = tracks.filter { it.type == C.TRACK_TYPE_VIDEO }
        val auds = tracks.filter { it.type == C.TRACK_TYPE_AUDIO }
        if (vids.isEmpty() || !vids.all { isImageCodec(it.codec) }) return false
        // Progressive audio files can legitimately carry mjpeg album art; only
        // treat image+audio as a disguised probe frame on HLS/DASH manifests.
        if (auds.isNotEmpty() && !params.isM3u8 && !params.isMpd) return false
        val imgCodecs = vids.joinToString(",") { "${it.codec ?: "?"}:${it.width}x${it.height}" }
        if (imageProxyRetryQueued) {
            if (!imageProxyFailFired) {
                imageProxyFailFired = true
                Logs.log("MpvEngine", "still image-only after MpvHttpProxy retry [$imgCodecs]; failing to fallback")
                logLine("image-only after proxy [$imgCodecs] -> fallback")
                post { listener?.onError("image-only stream after proxy [$imgCodecs]") }
            }
            return true
        }
        if (proxyFallbackUsed || params.httpClient == null) return false
        if (!lastUrl.startsWith("http://", true) && !lastUrl.startsWith("https://", true)) return false
        imageProxyRetryQueued = true
        loaded = false
        sawVideoTrack = false
        Logs.log("MpvEngine", "direct mpv saw only image track(s) [$imgCodecs] (auds=${auds.size}); retrying via MpvHttpProxy")
        logLine("image-only track [$imgCodecs] -> MpvHttpProxy fallback")
        mpvCalls.execute {
            val m = mpv ?: return@execute
            if (!created || destroyed) return@execute
            loadOnMpvThread(
                m,
                lastUrl,
                params,
                useProxy = true,
                startOverrideMs = pendingStartMs.coerceAtLeast(0L),
                isHttp = true,
            )
        }
        return true
    }

    private fun onFileLoaded() {
        loaded = true
        main.removeCallbacks(stallCheck)
        main.postDelayed(stallCheck, HW_STALL_MS)
        if (!created || destroyed) return
        if (maybeRetryImageOnlyTrackViaProxy(cachedTracks)) return
        mpvCalls.execute {
            val m = mpv ?: return@execute
            runCatching {
                runCatching { m.setPropertyString("start", "none") }
                for (s in pendingSubs) {
                    runCatching {
                        m.command("sub-add", s.path, "auto", s.title.orEmpty(), s.lang.orEmpty())
                    }
                }
                pendingSubs = emptyList()
                if (lastVideoZoom > 1.001f) {
                    val log2Zoom = kotlin.math.ln(lastVideoZoom.toDouble()) / kotlin.math.ln(2.0)
                    runCatching { m.setPropertyDouble("video-zoom", log2Zoom) }
                }
                val start = pendingStartMs
                if (start > 2000L && state.seekable && kotlin.math.abs(timePosS * 1000.0 - start) > 5000.0) {
                    pendingStartMs = 0L
                    runCatching { m.command("seek", seconds(start), "absolute+keyframes") }
                } else {
                    pendingStartMs = 0L
                }
            }
            post {
                listener?.onLoaded()
                maybeFireReady()
                maybeFireFirstFrame()
            }
        }
    }

    private fun onEndFile(reason: String?, errCode: Int) {
        main.removeCallbacks(stallCheck)
        val httpErr = MpvHttpProxy.lastHttpError(proxySessionId)
        val isError = reason == "error" || errCode < 0
        val audioOnlyFinished = !sawVideoTrack && readyFired && state.posMs > 2_000L && httpErr < 400 && !isError
        // Auto-retry once through MpvHttpProxy if direct HTTP failed early (e.g. Cloudflare/TLS/DoH host).
        val params = lastParams
        val canProxyRetry = !proxyFallbackUsed &&
            !firstFrameFired &&
            isError &&
            params?.httpClient != null &&
            (lastUrl.startsWith("http://", true) || lastUrl.startsWith("https://", true))
        if (canProxyRetry && params != null && created && !destroyed) {
            Logs.log("MpvEngine", "direct mpv failed (reason=$reason err=$errCode); retrying via MpvHttpProxy")
            logLine("direct failed ($errCode) -> MpvHttpProxy fallback")
            mpvCalls.execute {
                val m = mpv ?: return@execute
                loadOnMpvThread(m, lastUrl, params, useProxy = true, startOverrideMs = pendingStartMs.coerceAtLeast(0L), isHttp = true)
            }
            return
        }
        if (isError || (!firstFrameFired && !audioOnlyFinished && reason != "stop" && reason != "quit") || (!readyFired && httpErr >= 400)) {
            val lines = synchronized(lastErrorLines) { lastErrorLines.filterNot { isNoiseLine(it) } }
            val baseMsg = lines.joinToString(" | ").take(260)
            val errHint = if (errCode != 0) "mpv error $errCode" else reason.orEmpty()
            val msg = when {
                httpErr >= 400 && baseMsg.isNotBlank() -> "HTTP $httpErr ($baseMsg)"
                httpErr >= 400 -> "HTTP $httpErr"
                baseMsg.isNotBlank() -> baseMsg
                errHint.isNotBlank() -> "mpv could not play this file ($errHint)"
                else -> "mpv could not open this source"
            }
            post { listener?.onError(msg) }
        } else if (reason == "eof" || firstFrameFired || audioOnlyFinished) {
            post { listener?.onEnded() }
        }
    }

    private fun mergeCookiesAndUa(
        rawUrl: String,
        headers: Map<String, String>,
        userAgent: String,
        referer: String?,
    ): Pair<Map<String, String>, String> {
        val out = LinkedHashMap<String, String>()
        headers.forEach { (k, v) -> if (k.isNotBlank() && v.isNotBlank()) out[k.trim()] = v.trim() }
        if (!referer.isNullOrBlank() && out.keys.none { it.equals("Referer", true) }) {
            out["Referer"] = referer.trim()
        }
        var ua = userAgent.ifBlank {
            out.entries.firstOrNull { it.key.equals("User-Agent", true) }?.value.orEmpty()
        }
        // Merge shared OkHttp cookie jar + Cloudflare clearance without clobbering source cookies.
        val httpUrl = rawUrl.toHttpUrlOrNull()
        val cookieKey = out.keys.firstOrNull { it.equals("Cookie", true) }
        val own = LinkedHashMap<String, String>()
        cookieKey?.let { out[it] }.orEmpty().split(';').forEach { part ->
            val n = part.substringBefore('=').trim()
            if (n.isNotEmpty()) own[n] = part.substringAfter('=', "").trim()
        }
        val extra = LinkedHashMap<String, String>()
        if (httpUrl != null) {
            runCatching {
                Http.client.cookieJar.loadForRequest(httpUrl).forEach { c ->
                    if (c.name !in own) extra[c.name] = c.value
                }
            }
        }
        val cf = runCatching { CloudflareVerifier.clearanceFor(rawUrl) }.getOrNull()
        var usedCf = false
        if (!cf.isNullOrBlank() && "cf_clearance" !in own) {
            cf.split(';').forEach { part ->
                val n = part.substringBefore('=').trim()
                if (n.isNotEmpty() && n !in own) {
                    extra[n] = part.substringAfter('=', "").trim()
                    if (n == "cf_clearance") usedCf = true
                }
            }
        }
        if (extra.isNotEmpty()) {
            val merged = LinkedHashMap<String, String>(own)
            merged.putAll(extra)
            if (cookieKey != null) out.remove(cookieKey)
            out["Cookie"] = merged.entries.joinToString("; ") { "${it.key}=${it.value}" }
        }
        if (usedCf) {
            val wvUa = runCatching { HikariApp.instance.effectiveWebViewUa() }.getOrNull()?.takeIf { it.isNotBlank() }
            if (wvUa != null) ua = wvUa
        }
        if (ua.isBlank()) ua = DEFAULT_UA
        return out to ua
    }

    // ---- lightweight state poller (backup for duration/pause/stall) --------

    private var pollerRunning = false
    private val pollTask = object : Runnable {
        override fun run() {
            if (!pollerRunning || destroyed) return
            if (created && loaded && wantPlaying && !pausedByFocusLoss && pauseFlag) {
                mpvCalls.execute { runCatching { mpv?.setPropertyBoolean("pause", false) } }
            }
            if (created && loaded && !firstFrameFired) {
                maybeFireFirstFrame()
            }
            poller.postDelayed(this, 700L)
        }
    }

    private fun startPoller() {
        if (pollerRunning) return
        pollerRunning = true
        poller.postDelayed(pollTask, 700L)
    }

    private fun stopPoller() {
        pollerRunning = false
        poller.removeCallbacks(pollTask)
    }

    // ---- audio focus + wifi lock ------------------------------------------

    private fun requestAudioFocus() {
        val am = app.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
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
            val wm = app.getSystemService(Context.WIFI_SERVICE) as? WifiManager ?: return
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

    // ---- Surface handoff & native crash guard -----------------------------

    private object MpvSurfaceHandoff {
        private const val WAIT_MS = 3_000L
        private val lock = ReentrantLock()
        private val free = lock.newCondition()
        private var pending = 0

        fun releasing() = lock.withLock { pending++ }

        fun released() = lock.withLock {
            pending = maxOf(0, pending - 1)
            free.signalAll()
        }

        fun awaitFree(timeoutMs: Long = WAIT_MS): Long {
            val t0 = SystemClock.uptimeMillis()
            lock.withLock {
                var left = TimeUnit.MILLISECONDS.toNanos(timeoutMs)
                while (pending > 0 && left > 0) left = free.awaitNanos(left)
            }
            return SystemClock.uptimeMillis() - t0
        }
    }

    object MpvCrashGuard {
        const val INIT_MARKER = "<mpv-init>"
        private const val FILE = "mpv_playing"
        private const val STEP_FILE = "mpv_step.txt"
        private val blocked = Collections.synchronizedSet(mutableSetOf<String>())
        @Volatile private var checked = false
        @Volatile private var pendingNotice: String? = null
        @Volatile var initCrashedThisRun: Boolean = false
            private set

        private val CRASH_REASONS = if (Build.VERSION.SDK_INT >= 30) setOf(
            ApplicationExitInfo.REASON_CRASH_NATIVE,
            ApplicationExitInfo.REASON_CRASH,
            ApplicationExitInfo.REASON_SIGNALED,
            ApplicationExitInfo.REASON_ANR,
        ) else emptySet()

        fun playing(context: Context, address: String) {
            runCatching { File(context.filesDir, FILE).writeText("${Process.myPid()}\n$address") }
        }

        fun recordStep(context: Context, step: String) {
            runCatching { android.util.Log.i("MpvStep", step) }
            runCatching { File(context.filesDir, STEP_FILE).writeText("${Process.myPid()}|$step") }
        }

        fun stopped(context: Context) {
            runCatching { File(context.filesDir, FILE).delete() }
            runCatching { File(context.filesDir, STEP_FILE).delete() }
        }

        fun isInitBlocked(context: Context): Boolean {
            if (!checked) check(context)
            return initCrashedThisRun
        }

        fun isBlocked(context: Context, address: String?): Boolean {
            if (!checked) check(context)
            if (initCrashedThisRun) return true
            if (address.isNullOrBlank()) return false
            return address in blocked
        }

        fun takeNotice(): String? = pendingNotice.also { pendingNotice = null }

        @Synchronized
        private fun check(context: Context) {
            if (checked) return
            try {
                val f = File(context.filesDir, FILE)
                val lines = runCatching { if (f.exists()) f.readLines() else null }.getOrNull() ?: return
                val pid = lines.getOrNull(0)?.trim()?.toIntOrNull()
                val address = lines.getOrNull(1)?.trim().orEmpty()
                val step = runCatching {
                    val sf = File(context.filesDir, STEP_FILE)
                    if (sf.exists()) sf.readText().trim() else ""
                }.getOrDefault("")
                val exitWasCrash: Boolean? = if (Build.VERSION.SDK_INT >= 30 && pid != null) {
                    runCatching {
                        context.getSystemService(ActivityManager::class.java)
                            ?.getHistoricalProcessExitReasons(context.packageName, pid, 1)
                            ?.firstOrNull()?.let { it.reason in CRASH_REASONS }
                    }.getOrNull()
                } else null
                if (pid != null && pid != Process.myPid() && exitWasCrash != false && address.isNotEmpty()) {
                    if (address == INIT_MARKER) {
                        initCrashedThisRun = true
                        pendingNotice = INIT_MARKER
                        Logs.log("MpvCrashGuard", "last run died during MPV startup (step=${step.ifBlank { "?" }}); using Exo this run")
                    } else {
                        blocked += address
                        pendingNotice = address
                        Logs.log("MpvCrashGuard", "last run died inside mpv on ${address.take(80)} (step=${step.ifBlank { "?" }}); preferring Exo this run")
                    }
                }
                if (pid != Process.myPid()) runCatching { f.delete() }
            } finally {
                checked = true
            }
        }
    }

    companion object {
        /** Set once if libmpv fails native load (dlopen / missing symbol) so
         *  subsequent sources skip MPV creation immediately and go straight to Exo. */
        @Volatile
        var nativeLoadFailed: Boolean = false
            private set

        @Volatile
        var nativeLoadError: String? = null
            private set

        private fun isNativeLoadFailure(t: Throwable): Boolean {
            var cur: Throwable? = t
            while (cur != null) {
                if (cur is LinkageError) return true
                val msg = cur.message.orEmpty()
                if (msg.contains("dlopen failed", ignoreCase = true) ||
                    msg.contains("cannot locate symbol", ignoreCase = true) ||
                    (msg.contains("libmpv", ignoreCase = true) && msg.contains("not found", ignoreCase = true))
                ) return true
                cur = cur.cause
            }
            return false
        }

        private const val HW_STALL_MS = 6_000L
        private const val DEFAULT_UA =
            "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0 Mobile Safari/537.36"

        private val OBSERVED = listOf(
            "time-pos" to MPV.mpvFormat.MPV_FORMAT_DOUBLE,
            "duration" to MPV.mpvFormat.MPV_FORMAT_DOUBLE,
            "demuxer-cache-time" to MPV.mpvFormat.MPV_FORMAT_DOUBLE,
            "demuxer-cache-duration" to MPV.mpvFormat.MPV_FORMAT_DOUBLE,
            "cache-buffering-state" to MPV.mpvFormat.MPV_FORMAT_INT64,
            "paused-for-cache" to MPV.mpvFormat.MPV_FORMAT_FLAG,
            "pause" to MPV.mpvFormat.MPV_FORMAT_FLAG,
            "seeking" to MPV.mpvFormat.MPV_FORMAT_FLAG,
            "core-idle" to MPV.mpvFormat.MPV_FORMAT_FLAG,
            "eof-reached" to MPV.mpvFormat.MPV_FORMAT_FLAG,
            "seekable" to MPV.mpvFormat.MPV_FORMAT_FLAG,
            "width" to MPV.mpvFormat.MPV_FORMAT_INT64,
            "height" to MPV.mpvFormat.MPV_FORMAT_INT64,
            "dwidth" to MPV.mpvFormat.MPV_FORMAT_INT64,
            "dheight" to MPV.mpvFormat.MPV_FORMAT_INT64,
            "track-list" to MPV.mpvFormat.MPV_FORMAT_NODE,
            "vo-configured" to MPV.mpvFormat.MPV_FORMAT_FLAG,
            "hwdec-current" to MPV.mpvFormat.MPV_FORMAT_STRING,
            "sub-text" to MPV.mpvFormat.MPV_FORMAT_STRING,
            "decoder-frame-drop-count" to MPV.mpvFormat.MPV_FORMAT_INT64,
            "vid" to MPV.mpvFormat.MPV_FORMAT_INT64,
            "aid" to MPV.mpvFormat.MPV_FORMAT_INT64,
            "sid" to MPV.mpvFormat.MPV_FORMAT_INT64,
        )

        private fun isLowEndDevice(context: Context): Boolean = runCatching {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return@runCatching false
            val mi = ActivityManager.MemoryInfo()
            am.getMemoryInfo(mi)
            val totalMb = mi.totalMem / (1024L * 1024L)
            am.isLowRamDevice || am.memoryClass <= 192 || (totalMb in 1..4200L)
        }.getOrDefault(false)

        private fun seconds(ms: Long): String = String.format(Locale.US, "%.3f", ms / 1000.0)

        private fun parseTracksNode(node: MPVNode): List<MpvTrack> =
            node.asArray().orEmpty().mapNotNull { t ->
                val id = t["id"]?.asInt()?.toInt() ?: return@mapNotNull null
                val typeStr = t["type"]?.asString() ?: return@mapNotNull null
                val type = when (typeStr) {
                    "video" -> C.TRACK_TYPE_VIDEO
                    "audio" -> C.TRACK_TYPE_AUDIO
                    "sub" -> C.TRACK_TYPE_TEXT
                    else -> return@mapNotNull null
                }
                MpvTrack(
                    mpvId = id,
                    type = type,
                    lang = t["lang"]?.asString()?.takeIf { it.isNotBlank() && it != "und" },
                    label = t["title"]?.asString()?.takeIf { it.isNotBlank() },
                    codec = t["codec"]?.asString(),
                    width = t["demux-w"]?.asInt()?.toInt() ?: 0,
                    height = t["demux-h"]?.asInt()?.toInt() ?: 0,
                    fps = 0f,
                    channels = t["demux-channel-count"]?.asInt()?.toInt() ?: 0,
                    bitrate = 0L,
                    selected = t["selected"]?.asBoolean() == true,
                    external = t["external"]?.asBoolean() == true,
                    isDefault = t["default"]?.asBoolean() == true,
                )
            }

        private fun parseEndReason(data: MPVNode): String? = data["reason"]?.let { r ->
            r.asString() ?: when (r.asInt()?.toInt()) {
                0 -> "eof"
                2 -> "stop"
                3 -> "quit"
                4 -> "error"
                5 -> "redirect"
                else -> null
            }
        }

        private fun parseEndError(data: MPVNode): Int =
            data["error"]?.asInt()?.toInt() ?: data["file_error"]?.asInt()?.toInt() ?: 0

        fun httpHeaderFields(headers: Map<String, String>): String {
            val out = ArrayList<String>(headers.size)
            for ((k, v) in headers) {
                val name = k.trim()
                val value = v.trim().replace('\n', ' ').replace('\r', ' ')
                if (name.isEmpty() || value.isEmpty()) continue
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

        fun normalizeLang(lang: String?): String? {
            if (lang.isNullOrBlank() || lang == "und") return null
            val l = lang.trim().lowercase()
            if (l.length == 2) return l
            if (l.length == 3) return ISO3_TO_ISO1[l] ?: l
            return l
        }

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
            return c == "mjpeg" || c == "mjpg" || c == "png" || c == "apng" ||
                c == "bmp" || c == "webp" || c == "gif" || c == "tiff" ||
                c == "ico" || c == "svg" || "mjpeg" in c || "apng" in c
        }

        fun isBitmapSubCodec(codec: String?): Boolean {
            if (codec.isNullOrBlank()) return false
            val c = codec.lowercase()
            return "pgs" in c || "dvd_subtitle" in c || "vobsub" in c || "dvb" in c || "xsub" in c
        }

        fun bestVideoId(tracks: List<MpvTrack>): Int? {
            val vids = tracks.filter { it.type == C.TRACK_TYPE_VIDEO }
            if (vids.isEmpty()) return null
            val real = vids.filter { !isImageCodec(it.codec) && it.width > 0 && it.height > 0 }
            val pool = if (real.isNotEmpty()) real else vids.filter { !isImageCodec(it.codec) }
            if (pool.isEmpty()) return null
            return pool.maxWithOrNull(compareBy({ it.width.toLong() * it.height.toLong() }, { it.bitrate }))?.mpvId
        }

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
