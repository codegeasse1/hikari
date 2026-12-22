package com.hikari.app.customization

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Rect
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.Choreographer
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.webkit.ConsoleMessage
import android.webkit.JavascriptInterface
import android.webkit.JsPromptResult
import android.webkit.JsResult
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.annotation.OptIn
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.dash.DashMediaSource
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.MergingMediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.hikari.app.data.Logs
import com.hikari.app.net.HikariTrailerStreamResolver
import com.hikari.app.net.PlayerHttp
import com.hikari.app.net.ResolvedDirectStream
import kotlinx.coroutines.delay
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.abs
import kotlin.random.Random

/** Applies display refresh-rate cadence hint (60 / 90 / 120 / 144 / 160 Hz).
 *  Passing 0 lets Android pick the default dynamic cadence. */
fun applyRefreshRateHint(activity: Activity, targetHz: Int) {
    runCatching {
        val display = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            activity.display
        } else {
            @Suppress("DEPRECATION")
            activity.windowManager.defaultDisplay
        } ?: return
        val lp = activity.window.attributes
        if (targetHz <= 0) {
            lp.preferredDisplayModeId = 0
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                lp.preferredRefreshRate = 0f
            }
        } else {
            val best = display.supportedModes.minByOrNull { abs(it.refreshRate - targetHz.toFloat()) }
            if (best != null) lp.preferredDisplayModeId = best.modeId
            lp.preferredRefreshRate = targetHz.toFloat()
        }
        activity.window.attributes = lp
    }
}

/** Toggles immersive fullscreen (hides status & navigation bars with swipe reveal). */
fun applyImmersiveFullscreen(activity: Activity, enabled: Boolean) {
    runCatching {
        val ctrl = WindowCompat.getInsetsController(activity.window, activity.window.decorView)
        ctrl.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (enabled) {
            ctrl.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            ctrl.show(WindowInsetsCompat.Type.systemBars())
        }
    }
}

/** Subtle radial ambient halo behind translucent surfaces. Zero draw cost when alpha == 0. */
@Composable
fun AmbientBloomLayer(
    accent: Color,
    intensity: Float,
    modifier: Modifier = Modifier,
) {
    if (intensity <= 0.01f) return
    val clamped = intensity.coerceIn(0f, 1f)
    Box(
        modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        accent.copy(alpha = 0.22f * clamped),
                        accent.copy(alpha = 0.07f * clamped),
                        Color.Transparent,
                    ),
                    center = Offset(300f, 180f),
                    radius = 950f,
                ),
            ),
    )
}

/** Procedural film grain overlay drawn once with deterministic pseudo-random points. */
@Composable
fun FilmGrainOverlay(
    enabled: Boolean,
    alpha: Float,
    modifier: Modifier = Modifier,
) {
    if (!enabled || alpha <= 0f) return
    val points = remember {
        val rng = Random(4207)
        List(700) { Offset(rng.nextFloat(), rng.nextFloat()) to rng.nextBoolean() }
    }
    Canvas(modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val light = Color.White.copy(alpha = alpha.coerceIn(0.01f, 0.14f))
        val dark = Color.Black.copy(alpha = (alpha * 0.85f).coerceIn(0.01f, 0.12f))
        for ((p, isLight) in points) {
            drawCircle(
                color = if (isLight) light else dark,
                radius = 1.25f,
                center = Offset(p.x * w, p.y * h),
            )
        }
    }
}

/** Real Choreographer-backed FPS counter overlay. Zero work when [enabled] is false. */
@Composable
fun LiveFpsOverlay(
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    if (!enabled) return
    var fps by remember { mutableIntStateOf(0) }
    DisposableEffect(Unit) {
        val choreographer = Choreographer.getInstance()
        var frames = 0
        var windowStartNs = System.nanoTime()
        var active = true
        val callback = object : Choreographer.FrameCallback {
            override fun doFrame(frameTimeNanos: Long) {
                if (!active) return
                frames++
                val elapsed = frameTimeNanos - windowStartNs
                if (elapsed >= 500_000_000L) {
                    fps = ((frames * 1_000_000_000.0) / elapsed).toInt().coerceIn(0, 240)
                    frames = 0
                    windowStartNs = frameTimeNanos
                }
                choreographer.postFrameCallback(this)
            }
        }
        choreographer.postFrameCallback(callback)
        onDispose {
            active = false
            choreographer.removeFrameCallback(callback)
        }
    }
    val badgeColor = when {
        fps >= 90 -> Color(0xFF2FE0B0)
        fps >= 50 -> Color(0xFFF5C569)
        else -> Color(0xFFFF6B6B)
    }
    Box(
        modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(top = 6.dp, end = 10.dp),
        contentAlignment = Alignment.TopEnd,
    ) {
        Text(
            text = "$fps FPS",
            color = badgeColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier
                .background(Color.Black.copy(alpha = 0.72f), RoundedCornerShape(8.dp))
                .padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Hybrid Detail Backdrop Trailer Player (KizaKu-grade):
//   Stage 1: Native ExoPlayer direct stream via InnerTube (4 clients) + Piped (2 hosts)
//   Stage 2: Hardened YouTube IFrame API (YT.Player + NoTouchWebView + JS bridge)
//   Stage 3: Keeps real static backdrop image underneath at all times — zero black box!
// ─────────────────────────────────────────────────────────────────────────────

private const val TRAILER_TAG = "TrailerBackdrop"
private const val TRAILER_JS_BRIDGE = "HikariTrailer"
private const val TRAILER_EMBED_ORIGIN = "https://www.youtube-nocookie.com"
private const val TRAILER_START_TIMEOUT_MS = 14_000L
private const val YT_STATE_ENDED = 0
private const val YT_STATE_PLAYING = 1

private val TRANSPARENT_POSTER: Bitmap by lazy {
    Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
}

/** Backwards-compatible single-key overload. */
@Composable
fun DetailBackdropTrailerPlayer(
    youtubeKey: String,
    heightDp: Int = 280,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    DetailBackdropTrailerPlayer(
        youtubeKeys = listOf(youtubeKey),
        heightDp = heightDp,
        onBack = onBack,
        modifier = modifier,
    )
}

@Composable
fun DetailBackdropTrailerPlayer(
    youtubeKeys: List<String>,
    heightDp: Int = 280,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    backdropContent: @Composable () -> Unit = {},
) {
    val cleanIds = remember(youtubeKeys) {
        youtubeKeys
            .mapNotNull { HikariTrailerStreamResolver.extractYouTubeId(it) }
            .distinct()
            .take(3)
    }

    var muted by remember { mutableStateOf(true) }
    var candidateIdx by remember(cleanIds) { mutableIntStateOf(0) }
    var useWebFallback by remember(cleanIds, candidateIdx) { mutableStateOf(false) }
    var directStream by remember(cleanIds, candidateIdx) { mutableStateOf<ResolvedDirectStream?>(null) }
    var resolveDone by remember(cleanIds, candidateIdx) { mutableStateOf(false) }
    var isPlaying by remember(cleanIds, candidateIdx, useWebFallback) { mutableStateOf(false) }

    val activeId = cleanIds.getOrNull(candidateIdx)
    val videoAlpha by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0f,
        animationSpec = tween(durationMillis = 420),
        label = "trailerAlpha",
    )

    // Stage 1: resolve direct playable YouTube HLS/MP4 via InnerTube/Piped
    LaunchedEffect(activeId) {
        if (activeId == null) return@LaunchedEffect
        resolveDone = false
        directStream = null
        val res = runCatching { HikariTrailerStreamResolver.resolve(activeId) }.getOrNull()
        directStream = res
        resolveDone = true
        if (res == null) {
            Logs.log(TRAILER_TAG, "direct stream unavailable for $activeId — falling back to YT.Player WebView")
            useWebFallback = true
        }
    }

    fun advanceOrGiveUp(reason: String) {
        Logs.log(TRAILER_TAG, "candidate[$candidateIdx]=$activeId failed ($reason)")
        if (!useWebFallback && directStream != null) {
            // Try hardened YT.Player WebView on the same candidate before moving on
            isPlaying = false
            useWebFallback = true
        } else {
            isPlaying = false
            candidateIdx += 1
        }
    }

    Box(modifier.fillMaxWidth()) {
        // Real static backdrop stays underneath at all times — ZERO black box ever!
        backdropContent()

        if (activeId != null) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(heightDp.dp)
                    .alpha(videoAlpha),
            ) {
                val ds = directStream
                if (!useWebFallback && resolveDone && ds != null) {
                    key(activeId, ds.videoUrl) {
                        NativeTrailerExoLayer(
                            stream = ds,
                            muted = muted,
                            onPlayingChanged = { playing -> isPlaying = playing },
                            onError = { msg -> advanceOrGiveUp("exo: $msg") },
                        )
                    }
                } else if (useWebFallback) {
                    key(activeId) {
                        HardenedYouTubeIFrameLayer(
                            videoId = activeId,
                            muted = muted,
                            onPlayingChanged = { playing -> isPlaying = playing },
                            onEnded = { advanceOrGiveUp("ended") },
                            onError = { code -> advanceOrGiveUp("yt-iframe:$code") },
                        )
                    }
                }

                // Bottom fade into the detail content when video is visible
                Box(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height((heightDp * 0.42f).dp)
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color.Transparent,
                                1.0f to Color.Black.copy(alpha = 0.85f),
                            ),
                        ),
                )
            }

            // Show floating back + Mute/Sound toggle only when trailer is actively playing
            if (isPlaying) {
                Row(
                    Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.background(Color.Black.copy(alpha = 0.55f), CircleShape),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White,
                        )
                    }
                    Text(
                        text = if (muted) "Muted · Tap for Sound" else "Sound On",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(50))
                            .clickable { muted = !muted }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
            }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun NativeTrailerExoLayer(
    stream: ResolvedDirectStream,
    muted: Boolean,
    onPlayingChanged: (Boolean) -> Unit,
    onError: (String) -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val latestOnPlaying by rememberUpdatedState(onPlayingChanged)
    val latestOnError by rememberUpdatedState(onError)

    val exo = remember(stream.videoUrl, stream.audioUrl) {
        val fastLoadControl = androidx.media3.exoplayer.DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                /* minBufferMs = */ 12_000,
                /* maxBufferMs = */ 45_000,
                /* bufferForPlaybackMs = */ 450,
                /* bufferForPlaybackAfterRebufferMs = */ 1_200,
            )
            .build()
        ExoPlayer.Builder(context)
            .setLoadControl(fastLoadControl)
            .build()
            .apply {
                repeatMode = Player.REPEAT_MODE_ALL
                volume = if (muted) 0f else 1f
                playWhenReady = true
            val dsFactory = OkHttpDataSource.Factory(PlayerHttp.client).apply {
                setUserAgent(stream.userAgent)
                if (stream.headers.isNotEmpty()) setDefaultRequestProperties(stream.headers)
            }
            val source = when (stream.kind) {
                ResolvedDirectStream.Kind.HLS ->
                    HlsMediaSource.Factory(dsFactory).createMediaSource(MediaItem.fromUri(stream.videoUrl))
                ResolvedDirectStream.Kind.DASH ->
                    DashMediaSource.Factory(dsFactory).createMediaSource(MediaItem.fromUri(stream.videoUrl))
                ResolvedDirectStream.Kind.MERGED_VIDEO_AUDIO -> {
                    val v = ProgressiveMediaSource.Factory(dsFactory).createMediaSource(MediaItem.fromUri(stream.videoUrl))
                    val audio = stream.audioUrl?.takeIf { it.isNotBlank() }
                    if (audio != null) {
                        val a = ProgressiveMediaSource.Factory(dsFactory).createMediaSource(MediaItem.fromUri(audio))
                        MergingMediaSource(v, a)
                    } else v
                }
                ResolvedDirectStream.Kind.PROGRESSIVE ->
                    ProgressiveMediaSource.Factory(dsFactory).createMediaSource(MediaItem.fromUri(stream.videoUrl))
            }
            setMediaSource(source)
            prepare()
        }
    }

    LaunchedEffect(exo, muted) {
        exo.volume = if (muted) 0f else 1f
    }

    DisposableEffect(exo, lifecycleOwner) {
        val listener = object : Player.Listener {
            override fun onRenderedFirstFrame() {
                latestOnPlaying(true)
            }
            override fun onIsPlayingChanged(playing: Boolean) {
                if (playing) latestOnPlaying(true)
            }
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) {
                    // Ensure continuous loop instead of stopping after a short bumper/clip.
                    runCatching { exo.seekTo(0L); exo.play() }
                }
            }
            override fun onPlayerError(error: PlaybackException) {
                latestOnError("${PlaybackException.getErrorCodeName(error.errorCode)}: ${error.message}")
            }
        }
        exo.addListener(listener)
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> runCatching { exo.pause() }
                Lifecycle.Event.ON_RESUME -> runCatching { exo.play() }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            exo.removeListener(listener)
            runCatching { exo.release() }
        }
    }

    AndroidView(
        factory = { ctx ->
            PlayerView(ctx).apply {
                useController = false
                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                setShutterBackgroundColor(android.graphics.Color.TRANSPARENT)
                isClickable = false
                isFocusable = false
                player = exo
            }
        },
        update = { pv -> if (pv.player !== exo) pv.player = exo },
        onRelease = { pv -> pv.player = null },
        modifier = Modifier.fillMaxSize(),
    )
}

@Composable
private fun HardenedYouTubeIFrameLayer(
    videoId: String,
    muted: Boolean,
    onPlayingChanged: (Boolean) -> Unit,
    onEnded: () -> Unit,
    onError: (Int) -> Unit,
) {
    val latestOnPlaying by rememberUpdatedState(onPlayingChanged)
    val latestOnEnded by rememberUpdatedState(onEnded)
    val latestOnError by rememberUpdatedState(onError)
    var playing by remember(videoId) { mutableStateOf(false) }

    val controller = remember(videoId) { SafeTrailerWebViewController() }
    val bridge = remember(videoId) {
        TrailerJsBridge(
            onStateChanged = { state ->
                when (state) {
                    YT_STATE_PLAYING -> {
                        playing = true
                        latestOnPlaying(true)
                    }
                    YT_STATE_ENDED -> {
                        playing = false
                        latestOnPlaying(false)
                        latestOnEnded()
                    }
                }
            },
            onPlayerError = { code ->
                Logs.log(TRAILER_TAG, "YT.Player error code=$code for $videoId")
                playing = false
                latestOnPlaying(false)
                latestOnError(code)
            },
        )
    }

    // Instant JS mute/unmute without reloading the WebView!
    LaunchedEffect(controller, muted, playing) {
        if (playing) {
            controller.evalJs(if (muted) "setMuted(true)" else "setMuted(false)")
        }
    }

    // Never stall forever if iframe fails silently
    LaunchedEffect(videoId) {
        delay(TRAILER_START_TIMEOUT_MS)
        if (!playing) latestOnError(-99)
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, controller) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> controller.onLifecyclePause()
                Lifecycle.Event.ON_RESUME -> controller.onLifecycleResume()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    AndroidView(
        factory = { ctx -> controller.createView(ctx, videoId, bridge) },
        onRelease = { view -> controller.release(view) },
        modifier = Modifier.fillMaxSize(),
    )
}

private class TrailerJsBridge(
    private val onStateChanged: (Int) -> Unit,
    private val onPlayerError: (Int) -> Unit,
) {
    private val handler = Handler(Looper.getMainLooper())

    @JavascriptInterface
    fun onState(state: Int) {
        handler.post { runCatching { onStateChanged(state) } }
    }

    @JavascriptInterface
    fun onError(code: Int) {
        handler.post { runCatching { onPlayerError(code) } }
    }
}

private class NoTouchWebView(context: Context) : WebView(context) {
    init {
        isFocusable = false
        isFocusableInTouchMode = false
        isClickable = false
        isLongClickable = false
        descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
    }

    override fun onTouchEvent(event: MotionEvent?): Boolean = false
    override fun dispatchTouchEvent(event: MotionEvent?): Boolean = false
    override fun dispatchKeyEvent(event: KeyEvent?): Boolean = false
    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean = false
    override fun onKeyUp(keyCode: Int, event: KeyEvent?): Boolean = false
    override fun requestFocus(direction: Int, previouslyFocusedRect: Rect?): Boolean = false
    override fun hasFocusable(): Boolean = false
}

private class SafeTrailerWebViewController {
    private val released = AtomicBoolean(false)
    private val mainHandler = Handler(Looper.getMainLooper())

    @Volatile
    private var webView: WebView? = null

    fun createView(context: Context, videoId: String, bridge: TrailerJsBridge): View {
        released.set(false)
        val hasWv = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) WebView.getCurrentWebViewPackage() != null else true
        }.getOrDefault(false)
        if (!hasWv) {
            bridge.onError(-10)
            return View(context)
        }
        val created = runCatching {
            createTrailerWebView(context, videoId, bridge) {
                released.set(true)
                webView = null
            }
        }.getOrNull()
        if (created == null) {
            bridge.onError(-11)
            return View(context)
        }
        webView = created
        return created
    }

    fun evalJs(script: String) {
        if (released.get()) return
        val wv = webView ?: return
        mainHandler.post {
            if (released.get() || webView !== wv) return@post
            runCatching { wv.evaluateJavascript(script, null) }
        }
    }

    fun onLifecyclePause() {
        if (released.get()) return
        val wv = webView ?: return
        mainHandler.post {
            if (released.get() || webView !== wv) return@post
            runCatching {
                wv.evaluateJavascript("pauseV()", null)
                wv.onPause()
            }
        }
    }

    fun onLifecycleResume() {
        if (released.get()) return
        val wv = webView ?: return
        mainHandler.post {
            if (released.get() || webView !== wv) return@post
            runCatching {
                wv.onResume()
                wv.evaluateJavascript("playV()", null)
            }
        }
    }

    fun release(view: View) {
        if (!released.compareAndSet(false, true)) return
        val wv = (view as? WebView) ?: webView
        webView = null
        if (wv == null) return
        runCatching {
            wv.stopLoading()
            wv.onPause()
            wv.visibility = View.GONE
        }
        mainHandler.post {
            runCatching {
                wv.removeJavascriptInterface(TRAILER_JS_BRIDGE)
                wv.webChromeClient = null
                wv.webViewClient = WebViewClient()
                wv.loadUrl("about:blank")
                wv.clearHistory()
                wv.removeAllViews()
                wv.destroy()
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled", "ClickableViewAccessibility")
private fun createTrailerWebView(
    context: Context,
    videoId: String,
    bridge: TrailerJsBridge,
    onRenderDied: () -> Unit,
): WebView {
    val view = NoTouchWebView(context)
    view.setBackgroundColor(android.graphics.Color.TRANSPARENT)
    view.isVerticalScrollBarEnabled = false
    view.isHorizontalScrollBarEnabled = false
    view.overScrollMode = View.OVER_SCROLL_NEVER
    view.layoutParams = ViewGroup.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.MATCH_PARENT,
    )
    view.settings.apply {
        javaScriptEnabled = true
        domStorageEnabled = true
        mediaPlaybackRequiresUserGesture = false
        javaScriptCanOpenWindowsAutomatically = false
        cacheMode = WebSettings.LOAD_DEFAULT
        mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
        allowFileAccess = false
        allowContentAccess = false
        setSupportZoom(false)
        builtInZoomControls = false
        displayZoomControls = false
        useWideViewPort = true
        loadWithOverviewMode = true
    }
    view.webChromeClient = object : WebChromeClient() {
        override fun getDefaultVideoPoster(): Bitmap = TRANSPARENT_POSTER
        override fun onConsoleMessage(consoleMessage: ConsoleMessage?): Boolean = true
        override fun onJsAlert(v: WebView?, url: String?, message: String?, result: JsResult?): Boolean {
            result?.cancel()
            return true
        }
        override fun onJsConfirm(v: WebView?, url: String?, message: String?, result: JsResult?): Boolean {
            result?.cancel()
            return true
        }
        override fun onJsPrompt(
            v: WebView?,
            url: String?,
            message: String?,
            defaultValue: String?,
            result: JsPromptResult?,
        ): Boolean {
            result?.cancel()
            return true
        }
    }
    view.webViewClient = object : WebViewClient() {
        override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
            if (request == null || !request.isForMainFrame) return false
            val url = request.url?.toString().orEmpty()
            if (url == "about:blank") return false
            val host = request.url?.host.orEmpty()
            return !(host.endsWith("youtube.com") || host.endsWith("youtube-nocookie.com"))
        }

        override fun onReceivedError(
            view: WebView?,
            request: WebResourceRequest?,
            error: WebResourceError?,
        ) {
            if (request?.isForMainFrame == true) {
                Logs.log(TRAILER_TAG, "WebView error=${error?.errorCode} desc=${error?.description}")
                bridge.onError(-20)
            }
        }

        override fun onRenderProcessGone(view: WebView?, detail: RenderProcessGoneDetail?): Boolean {
            onRenderDied()
            bridge.onError(-21)
            return true
        }
    }
    view.addJavascriptInterface(bridge, TRAILER_JS_BRIDGE)
    val safeId = videoId.filter { it.isLetterOrDigit() || it == '_' || it == '-' }
    view.loadDataWithBaseURL(
        TRAILER_EMBED_ORIGIN,
        TRAILER_PLAYER_HTML.replace("__VIDEO_ID__", safeId),
        "text/html",
        "utf-8",
        null,
    )
    return view
}

private const val TRAILER_PLAYER_HTML = """<!DOCTYPE html>
<html><head>
<meta name="viewport" content="width=device-width, initial-scale=1, maximum-scale=1, user-scalable=no">
<style>
html,body{margin:0;padding:0;width:100%;height:100%;background:transparent;overflow:hidden}
#wrap{position:absolute;left:50%;top:50%;width:max(100vw,177.78vh);height:max(100vh,56.25vw);transform:translate(-50%,-50%)}
#p,iframe{position:absolute;left:0;top:0;width:100%;height:100%;border:0;pointer-events:none}
</style></head>
<body><div id="wrap"><div id="p"></div></div>
<script>
var player=null;
function setMuted(m){try{if(!player||!player.mute)return;if(m){player.mute();}else{player.unMute();player.setVolume(100);}}catch(e){}}
function playV(){try{if(player&&player.playVideo)player.playVideo();}catch(e){}}
function pauseV(){try{if(player&&player.pauseVideo)player.pauseVideo();}catch(e){}}
function onYouTubeIframeAPIReady(){
  try{
    player=new YT.Player('p',{
      host:'https://www.youtube-nocookie.com',
      videoId:'__VIDEO_ID__',
      playerVars:{autoplay:1,mute:1,controls:0,playsinline:1,rel:0,modestbranding:1,iv_load_policy:3,fs:0,disablekb:1,enablejsapi:1,origin:'https://www.youtube-nocookie.com'},
      events:{
        onReady:function(e){try{e.target.mute();e.target.playVideo();}catch(x){}},
        onStateChange:function(e){try{HikariTrailer.onState(e.data);}catch(x){}},
        onError:function(e){try{HikariTrailer.onError(e.data);}catch(x){}}
      }
    });
  }catch(x){try{HikariTrailer.onError(-2);}catch(y){}}
}
var t=document.createElement('script');t.src='https://www.youtube.com/iframe_api';t.onerror=function(){try{HikariTrailer.onError(-1);}catch(x){}};
document.head.appendChild(t);
</script></body></html>"""
