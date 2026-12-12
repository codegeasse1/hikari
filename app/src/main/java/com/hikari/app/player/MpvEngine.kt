package com.hikari.app.player

import android.content.Context
import android.media.AudioManager
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.Surface
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.TrackGroup
import androidx.media3.common.Tracks
import com.hikari.app.data.Logs
import dev.jdtech.mpv.MPVLib
import java.util.Locale
import java.util.concurrent.Executors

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
 * torrents-via-URL, local files) plays here with Bearer/UA/Referer/Origin/
 * Cookie/Authorization/x-* headers applied per file.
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
    )

    private val main = Handler(Looper.getMainLooper())
    private val mpvCalls = Executors.newSingleThreadExecutor { r ->
        Thread(r, "hikari-mpv").also { it.isDaemon = true }
    }

    @Volatile
    var listener: Listener? = null

    private var created = false
    private var surface: Surface? = null
    private var audioManager: AudioManager? = null
    private var audioFocusHeld = false
    private var pausedByFocusLoss = false
    private var wifiLock: WifiManager.WifiLock? = null

    @Volatile
    private var destroyed = false
    private var loaded = false
    private var firstFrameFired = false
    private var readyFired = false
    private var pendingSubs: List<MpvSubFile> = emptyList()
    private var pendingStartMs: Long = 0L
    private var lastCue: String? = null
    private var lastErrorLines: ArrayDeque<String> = ArrayDeque()
    /** True once a grade filter was ever added: plain removes on a fresh
     *  instance only produce "item label not found" warnings. */
    private var gradeFilterArmed = false

    @Volatile
    var state: MpvState = MpvState()
        private set

    @Volatile
    var lastUrl: String = ""
        private set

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
                "track-list/count", "vid", "aid", "sid" -> post { listener?.onTracksChanged() }
                "dwidth", "dheight" -> onVideoReconfig()
                "decoder-frame-drop-count" -> {
                    state = state.copy(droppedFrames = value)
                }
            }
        }

        override fun eventProperty(property: String, value: Double) {
            if (property == "duration") {
                val ms = if (value.isNaN() || value < 0) 0L else (value * 1000).toLong()
                state = state.copy(durMs = ms)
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
                "paused-for-cache", "cache-buffering-state" -> {
                    val b = readBuffering()
                    state = state.copy(buffering = b)
                    post { listener?.onBuffering(b) }
                }
                "seekable" -> state = state.copy(seekable = value)
            }
        }

        override fun eventProperty(property: String, value: String) {
            when (property) {
                "sub-text" -> {
                    val t = value.trim()
                    if (t.isNotEmpty() && t != lastCue) {
                        lastCue = t
                        post { listener?.onCue(t) }
                    }
                }
                "hwdec-current" -> state = state.copy(decoder = value)
            }
        }
    }

    private val logObserver = MPVLib.LogObserver { _, level, text ->
        if (level <= MPVLib.MPV_LOG_LEVEL_WARN) {
            val t = text.trim().take(220)
            if (t.isNotEmpty() && !isNoiseLine(t)) {
                lastErrorLines.addLast(t)
                while (lastErrorLines.size > 4) lastErrorLines.removeFirst()
            }
        }
    }

    /** Filter chatter that must never become a failure reason (the
     *  "MPV reported: vf-remove ..." dialog over a healthy link). */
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
        opt("hwdec", when (params.decoderMode) {
            "hw" -> "mediacodec-copy"
            "sw" -> "no"
            else -> "auto"
        })
        opt("ytdl", "no")
        opt("msg-level", "all=warn")
        opt("sub-auto", "no")
        opt("cache-secs", "30")
        opt("demuxer-max-bytes", "32MiB")
        opt("volume-max", if (params.volumeBoostOn) "200" else "100")
        opt("volume", ((params.volume01.coerceIn(0f, 1f)) * 100f).toInt().coerceIn(0, 200).toString())
        opt("speed", params.speed.toString())
        params.hlsMaxBps?.takeIf { it > 0 }?.let { opt("hls-bitrate", it.toString()) }
        if (params.glslShaders.isNotEmpty()) {
            opt("glsl-shaders", params.glslShaders.joinToString(":"))
        }
        if (params.userAgent.isNotBlank()) opt("user-agent", params.userAgent)
        params.referer?.takeIf { it.isNotBlank() }?.let { opt("referrer", it) }
        val fields = httpHeaderFields(params.headers)
        if (fields.isNotBlank()) opt("http-header-fields", fields)
        runCatching { MPVLib.init() }.onFailure {
            Logs.log("MpvEngine", "init failed: ${it.message}")
            destroy()
            return false
        }
        MPVLib.observeProperty("pause", MPVLib.MPV_FORMAT_FLAG)
        MPVLib.observeProperty("paused-for-cache", MPVLib.MPV_FORMAT_FLAG)
        MPVLib.observeProperty("cache-buffering-state", MPVLib.MPV_FORMAT_INT64)
        MPVLib.observeProperty("seekable", MPVLib.MPV_FORMAT_FLAG)
        MPVLib.observeProperty("duration", MPVLib.MPV_FORMAT_DOUBLE)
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

    fun attachSurface(s: Surface?) {
        surface = s
        if (!created) return
        mpvCalls.execute {
            runCatching {
                if (s != null) MPVLib.attachSurface(s) else MPVLib.detachSurface()
            }.onFailure { Logs.log("MpvEngine", "surface attach failed: ${it.message}") }
        }
    }

    fun load(url: String, params: StartParams) {
        if (!created) return
        lastUrl = url
        loaded = false
        firstFrameFired = false
        readyFired = false
        lastCue = null
        lastErrorLines.clear()
        pendingSubs = params.subFiles
        pendingStartMs = params.startMs
        state = MpvState()
        mpvCalls.execute {
            runCatching {
                // Per-file headers win over anything earlier: set them right
                // before this file opens (one file plays at a time, so a
                // global set here is exactly per-file in practice).
                if (params.userAgent.isNotBlank()) MPVLib.setPropertyString("user-agent", params.userAgent)
                params.referer?.takeIf { it.isNotBlank() }?.let { MPVLib.setPropertyString("referrer", it) }
                val fields = httpHeaderFields(params.headers)
                if (fields.isNotBlank()) MPVLib.setPropertyString("http-header-fields", fields)
                MPVLib.setPropertyString("sid", "no")
                MPVLib.setPropertyDouble("speed", params.speed.toDouble())
                if (params.title.isNotBlank()) runCatching { MPVLib.setPropertyString("force-media-title", params.title) }
                MPVLib.command(arrayOf("loadfile", url, "replace"))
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
        created = false
        surface = null
        runCatching { MPVLib.removeObserver(observer) }
        runCatching { MPVLib.removeLogObserver(logObserver) }
        mpvCalls.execute {
            runCatching { MPVLib.detachSurface() }
            runCatching { MPVLib.destroy() }
        }
        mpvCalls.shutdown()
    }

    // ---- transport ----------------------------------------------------------

    fun play() {
        if (!created) return
        mpvCalls.execute { runCatching { MPVLib.setPropertyBoolean("pause", false) } }
    }

    fun pause() {
        if (!created) return
        mpvCalls.execute { runCatching { MPVLib.setPropertyBoolean("pause", true) } }
    }

    fun seekTo(ms: Long) {
        if (!created) return
        mpvCalls.execute {
            runCatching { MPVLib.command(arrayOf("seek", (ms / 1000.0).toString(), "absolute+exact")) }
        }
    }

    fun setSpeed(speed: Float) {
        if (!created) return
        mpvCalls.execute { runCatching { MPVLib.setPropertyDouble("speed", speed.toDouble()) } }
    }

    fun setVolume01(v: Float) {
        if (!created) return
        val pct = (v.coerceIn(0f, 1f) * 100f).toInt()
        mpvCalls.execute { runCatching { MPVLib.setPropertyInt("volume", pct) } }
    }

    fun setVolumeBoost(on: Boolean) {
        if (!created) return
        mpvCalls.execute {
            runCatching {
                MPVLib.setPropertyString("volume-max", if (on) "200" else "100")
            }
        }
    }

    // ---- tracks ---------------------------------------------------------------

    fun selectVideo(mpvId: Int?) {
        if (!created) return
        mpvCalls.execute {
            runCatching {
                if (mpvId == null) MPVLib.command(arrayOf("set", "vid", "auto"))
                else MPVLib.setPropertyInt("vid", mpvId)
            }
        }
    }

    fun selectAudio(mpvId: Int?) {
        if (!created) return
        mpvCalls.execute {
            runCatching {
                if (mpvId == null) MPVLib.command(arrayOf("set", "aid", "auto"))
                else MPVLib.setPropertyInt("aid", mpvId)
            }
        }
    }

    fun selectSub(mpvId: Int?) {
        if (!created) return
        mpvCalls.execute {
            runCatching {
                if (mpvId == null) MPVLib.setPropertyString("sid", "no")
                else MPVLib.setPropertyInt("sid", mpvId)
            }
        }
    }

    /**
     * If mpv auto-selected a poster/thumbnail (mjpeg, -1x-1) instead of the
     * feature (the Nebula HLS class: Exo plays avc1 1080p while mpv sits on
     * mjpeg), switch to the largest real video track. Returns true when it switched.
     */
    fun ensureBestVideoTrack(): Boolean {
        if (!created) return false
        return runCatching {
            val ts = tracks()
            if (!badVideoSelection(ts)) return false
            val best = bestVideoId(ts) ?: return false
            val cur = ts.firstOrNull { it.type == C.TRACK_TYPE_VIDEO && it.selected }?.mpvId
            if (cur != null && cur == best) return false
            runCatching { MPVLib.setPropertyInt("vid", best) }
            Logs.log("MpvEngine", "vid auto-fix: ${cur ?: "-"} -> $best")
            true
        }.getOrDefault(false)
    }

    fun setSubPos01(fraction: Float) {
        if (!created) return
        mpvCalls.execute {
            runCatching { MPVLib.setPropertyDouble("sub-pos", (fraction.coerceIn(0f, 1f) * 100.0)) }
        }
    }

    fun setSubFontScale(scale: Float) {
        if (!created) return
        mpvCalls.execute {
            runCatching { MPVLib.setPropertyDouble("sub-font-size", 55.0 * scale.coerceIn(0.4f, 3f).toDouble()) }
        }
    }

    fun setHwdec(mode: String) {
        if (!created) return
        mpvCalls.execute {
            runCatching {
                MPVLib.setPropertyString("hwdec", when (mode) {
                    "hw" -> "mediacodec-copy"
                    "sw" -> "no"
                    else -> "auto"
                })
            }
        }
    }

    /** 0 = fit, 1 = fill, 2 = zoom(crop). */
    fun setResizeMode(mode: Int, surfaceW: Int = 0, surfaceH: Int = 0) {
        if (!created) return
        mpvCalls.execute {
            runCatching {
                when (mode) {
                    1 -> {
                        MPVLib.setPropertyDouble("panscan", 0.0)
                        if (surfaceW > 0 && surfaceH > 0) {
                            MPVLib.setPropertyString("video-aspect-override", "$surfaceW:$surfaceH")
                        } else {
                            MPVLib.command(arrayOf("del", "video-aspect-override"))
                        }
                    }
                    2 -> {
                        MPVLib.command(arrayOf("del", "video-aspect-override"))
                        MPVLib.setPropertyDouble("panscan", 1.0)
                    }
                    else -> {
                        MPVLib.command(arrayOf("del", "video-aspect-override"))
                        MPVLib.setPropertyDouble("panscan", 0.0)
                    }
                }
            }
        }
    }

    fun setHlsMaxBitrate(bps: Long?) {
        if (!created) return
        mpvCalls.execute {
            runCatching {
                if (bps == null || bps <= 0) MPVLib.setPropertyString("hls-bitrate", "no")
                else MPVLib.setPropertyString("hls-bitrate", bps.toString())
            }
        }
    }

    fun setGlslShaders(files: List<String>) {
        if (!created) return
        mpvCalls.execute {
            runCatching {
                if (files.isEmpty()) MPVLib.command(arrayOf("del", "glsl-shaders"))
                else MPVLib.setPropertyString("glsl-shaders", files.joinToString(":"))
            }
        }
    }

    /** Removes one side-loaded subtitle track (see [addSubFile]). */
    fun removeSubFile(mpvId: Int) {
        if (!created) return
        mpvCalls.execute {
            runCatching { MPVLib.command(arrayOf("sub-remove", mpvId.toString())) }
                .onFailure { Logs.log("MpvEngine", "sub-remove failed: ${it.message}") }
            // Same delayed refresh as the add path (see [addSubFile]).
            main.postDelayed({
                if (!destroyed) post { listener?.onTracksChanged() }
            }, 800L)
        }
    }

    /** Colour-grade filter for the enhance presets (see PlayerActivity's
     *  grade mapping): a single `eq` video filter plus an optional `hue`
     *  filter, both under stable names so re-applying replaces instead of
     *  stacking. Null/blank clears the grade back to the untouched picture. */
    fun setEqFilter(eqArgs: String?, hueDeg: Float?) {
        if (!created) return
        // Fresh instance with no grade ever applied: plain remove commands
        // only produce "item label not found" warnings that later pollute
        // the failure dialog — skip them entirely.
        if (eqArgs.isNullOrBlank() && (hueDeg == null || hueDeg == 0f) && !gradeFilterArmed) return
        mpvCalls.execute {
            runCatching {
                if (eqArgs.isNullOrBlank()) {
                    if (gradeFilterArmed) runCatching { MPVLib.command(arrayOf("vf", "remove", "@hikari_grade")) }
                } else {
                    // add@name fails when the label exists; remove-then-add
                    // makes every apply idempotent.
                    runCatching { MPVLib.command(arrayOf("vf", "remove", "@hikari_grade")) }
                    MPVLib.command(arrayOf("vf", "add", "@hikari_grade", "eq=$eqArgs"))
                    gradeFilterArmed = true
                }
                if (hueDeg == null || hueDeg == 0f) {
                    if (gradeFilterArmed) runCatching { MPVLib.command(arrayOf("vf", "remove", "@hikari_hue")) }
                } else {
                    runCatching { MPVLib.command(arrayOf("vf", "remove", "@hikari_hue")) }
                    MPVLib.command(arrayOf("vf", "add", "@hikari_hue", "hue=h=$hueDeg"))
                    gradeFilterArmed = true
                }
                // Scrub stale filter-label noise so END_FILE reports the real cause.
                while (lastErrorLines.isNotEmpty() && isNoiseLine(lastErrorLines.last())) lastErrorLines.removeLast()
            }.onFailure { Logs.log("MpvEngine", "grade filter failed: ${it.message}") }
        }
    }

    /** Side-loads one more subtitle file into the RUNNING file (provider
     *  tracks that finished validating after the load, Sync results, user
     *  picks): `select` shows it at once, otherwise it just joins the list
     *  and the track list below is refreshed so the sheets see it. */
    fun addSubFile(path: String, title: String?, lang: String?, select: Boolean) {
        if (!created) return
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
            // mpv publishes the new track a moment later; refresh then so
            // the sheets and sticky picks see it.
            main.postDelayed({
                if (!destroyed) post { listener?.onTracksChanged() }
            }, 800L)
        }
    }

    /** Snapshot of the current mpv track list (empty until the file loads). */
    fun tracks(): List<MpvTrack> {
        if (!created) return emptyList()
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

    /**
     * 0.4.1 delivers no end-file reason with MPV_EVENT_END_FILE, so a clean
     * EOF and a fatal error look the same here. If playback never reached
     * READY it is a load failure (fail over); otherwise it is a real end.
     * A source that produces no event at all is caught by the player's
     * buffering watchdog, which is armed for every source. */
    private fun onEndFile() {
        if (!readyFired && !firstFrameFired) {
            val msg = lastErrorLines.filterNot { isNoiseLine(it) }.joinToString(" | ").take(300).ifBlank { "mpv could not open this source" }
            post { listener?.onError(msg) }
        } else {
            post { listener?.onEnded() }
        }
    }

    private fun onFileLoaded() {
        loaded = true
        if (!created) return
        mpvCalls.execute {
            runCatching {
                // External subtitles ride on this file (added, not selected —
                // the selection bridge below applies the sticky/default pick).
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
        if (!created) return
        state = state.copy(
            playing = !(MPVLib.getPropertyBoolean("pause") ?: true),
            buffering = false,
            seekable = MPVLib.getPropertyBoolean("seekable") ?: true,
        )
        // Deferred start position (live/unseekable sources ignore it).
        val start = pendingStartMs
        if (start > 2000L) {
            pendingStartMs = 0L
            if (state.seekable) seekTo(start)
        }
        post {
            listener?.onPlayingChanged(state.playing)
            listener?.onBuffering(false)
            if (!readyFired) {
                readyFired = true
                listener?.onReady()
            }
        }
        // First frame ≈ first restart with an advancing clock.
        if (!firstFrameFired) {
            firstFrameFired = true
            poller.post {
                val pos = if (created) MPVLib.getPropertyDouble("time-pos") else null
                if (pos != null && !pos.isNaN() && pos > 0.0) {
                    post { listener?.onFirstFrame() }
                } else {
                    // Clock not advancing yet (slow open): retry briefly.
                    main.postDelayed({
                        val p2 = if (!destroyed && created) MPVLib.getPropertyDouble("time-pos") else null
                        if (p2 != null && !p2.isNaN() && p2 >= 0.0) post { listener?.onFirstFrame() }
                    }, 1500L)
                }
            }
        }
    }

    private fun onVideoReconfig() {
        if (!created) return
        val w = MPVLib.getPropertyInt("dwidth") ?: 0
        val h = MPVLib.getPropertyInt("dheight") ?: 0
        if (w > 0 && h > 0) {
            state = state.copy(videoW = w, videoH = h)
            post { listener?.onVideoSize(w, h) }
        }
    }

    private fun readBuffering(): Boolean {
        if (!created) return false
        if (MPVLib.getPropertyBoolean("paused-for-cache") == true) return true
        return (MPVLib.getPropertyInt("cache-buffering-state") ?: 100) < 100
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
                // Blocking getProperty calls must never run on the UI thread:
                // under load they stall the main looper into an ANR (black
                // freeze with no Java stack). Read on the mpv thread, publish on main.
                mpvCalls.execute {
                    val snap = runCatching {
                        val pos = MPVLib.getPropertyDouble("time-pos")
                        val dur = MPVLib.getPropertyDouble("duration")
                        val paused = MPVLib.getPropertyBoolean("pause")
                        var s = state
                        if (pos != null && !pos.isNaN() && pos >= 0) {
                            s = s.copy(posMs = (pos * 1000).toLong())
                        }
                        if (dur != null && !dur.isNaN() && dur >= 0) {
                            s = s.copy(durMs = (dur * 1000).toLong())
                        }
                        if (paused != null) s = s.copy(playing = !paused)
                        s
                    }.getOrNull()
                    if (snap != null) {
                        state = snap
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
        /** mpv http-header-fields value from the player's header map: the same
         *  UA/Referer/Origin/Cookie/Authorization/x-* set Exo sends (already
         *  filtered by [CapturedHeaders] upstream). Commas are vanishingly
         *  rare in these values; mpv splits list items on commas, so a value
         *  carrying one is dropped rather than sent mangled. */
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

        /** mpv reports ISO-639-2 ("eng"); the player matches ISO-639-1
         *  ("en"). Normalize so default/sticky picks keep working. */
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
            return c == "mjpeg" || c == "mjpg" || c == "png" || c == "bmp" || "mjpeg" in c
        }

        /** Best playable video id: largest non-image track with real dimensions, else null. */
        fun bestVideoId(tracks: List<MpvTrack>): Int? {
            val vids = tracks.filter { it.type == C.TRACK_TYPE_VIDEO }
            if (vids.isEmpty()) return null
            val real = vids.filter { !isImageCodec(it.codec) && it.width > 0 && it.height > 0 }
            val pool = if (real.isNotEmpty()) real else vids.filter { it.width > 0 && it.height > 0 }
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
            // A tiny image track selected while a full-size rendition exists.
            val best = bestVideoId(tracks)
            if (best != null && best != sel.mpvId) {
                val b = tracks.firstOrNull { it.mpvId == best }
                if (b != null && b.width * b.height > (sel.width * sel.height * 4)) return true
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
