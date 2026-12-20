package com.hikari.app.customization

import android.app.Activity
import android.os.Build
import android.view.Choreographer
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
