package com.hikari.app.customization

import android.app.Activity
import android.os.Build
import android.view.Choreographer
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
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


/** Plays a muted, looping YouTube embed trailer directly inside the Detail screen hero backdrop.
 *  Falls back cleanly when disabled or when no trailer key is available. */
@android.annotation.SuppressLint("SetJavaScriptEnabled")
@androidx.compose.runtime.Composable
fun DetailBackdropTrailerPlayer(
    youtubeKey: String,
    heightDp: Int = 280,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var muted by remember { mutableStateOf(true) }
    val safeKey = remember(youtubeKey) { youtubeKey.replace(Regex("""[^A-Za-z0-9_-]"""), "") }
    val embedHtml = remember(safeKey, muted) {
        val m = if (muted) 1 else 0
        """
        <!DOCTYPE html>
        <html>
        <head>
          <meta name="viewport" content="width=device-width,initial-scale=1,maximum-scale=1,user-scalable=no">
          <style>
            html,body{margin:0;padding:0;width:100%;height:100%;background:#000;overflow:hidden;}
            iframe{position:absolute;top:0;left:0;width:100%;height:100%;border:0;}
          </style>
        </head>
        <body>
          <iframe
            src="https://www.youtube-nocookie.com/embed/$safeKey?autoplay=1&mute=$m&controls=0&loop=1&playlist=$safeKey&playsinline=1&modestbranding=1&rel=0"
            allow="autoplay; encrypted-media; picture-in-picture"
            allowfullscreen></iframe>
        </body>
        </html>
        """.trimIndent()
    }
    Box(
        modifier
            .fillMaxWidth()
            .height(heightDp.dp)
            .background(Color.Black),
    ) {
        androidx.compose.ui.viewinterop.AndroidView(
            factory = { ctx ->
                android.webkit.WebView(ctx).apply {
                    tag = muted
                    setBackgroundColor(android.graphics.Color.BLACK)
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.mediaPlaybackRequiresUserGesture = false
                    settings.loadWithOverviewMode = true
                    settings.useWideViewPort = true
                    webChromeClient = android.webkit.WebChromeClient()
                    webViewClient = android.webkit.WebViewClient()
                    loadDataWithBaseURL("https://www.youtube-nocookie.com", embedHtml, "text/html", "utf-8", null)
                }
            },
            update = { wv ->
                if (wv.tag != muted) {
                    wv.tag = muted
                    wv.loadDataWithBaseURL("https://www.youtube-nocookie.com", embedHtml, "text/html", "utf-8", null)
                }
            },
            onRelease = { wv ->
                runCatching {
                    wv.stopLoading()
                    wv.destroy()
                }
            },
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
        )
        // Subtle bottom fade into the detail page content
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height((heightDp * 0.45f).dp)
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        1.0f to Color.Black.copy(alpha = 0.88f),
                    ),
                ),
        )
        // Top-left back button + top-right Mute/Unmute toggle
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
