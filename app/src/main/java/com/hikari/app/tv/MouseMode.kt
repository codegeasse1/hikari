package com.hikari.app.tv

import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.InputDevice
import android.view.MotionEvent
import android.view.View
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hikari.app.i18n.tr
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

object MouseMode {
    var enabled by mutableStateOf(false)
    var xFrac by mutableStateOf(0.5f)
    var yFrac by mutableStateOf(0.5f)
    var clickPulse by mutableIntStateOf(0)

    private const val MIN_STEP = 0.012f
    private const val MAX_STEP = 0.042f
    const val STEP = MIN_STEP

    private var lastDirCode: Int = -1
    private var holdCount: Int = 0
    private val mainHandler = Handler(Looper.getMainLooper())

    fun toggle() {
        enabled = !enabled
        resetAccel()
        if (enabled) {
            xFrac = 0.5f
            yFrac = 0.42f
        }
    }

    fun exit() {
        enabled = false
        resetAccel()
    }

    fun resetAccel() {
        lastDirCode = -1
        holdCount = 0
    }

    /** Smoothly accelerates from pinpoint taps (MIN_STEP) to fast travel (MAX_STEP) while held. */
    fun nextStep(dirCode: Int, repeatCount: Int): Float {
        if (repeatCount == 0 || dirCode != lastDirCode) {
            lastDirCode = dirCode
            holdCount = 0
            return MIN_STEP
        }
        holdCount = (holdCount + 1).coerceAtMost(14)
        return (MIN_STEP + (MAX_STEP - MIN_STEP) * (holdCount / 14f)).coerceIn(MIN_STEP, MAX_STEP)
    }

    fun move(dx: Float, dy: Float) {
        xFrac = (xFrac + dx).coerceIn(0.01f, 0.99f)
        yFrac = (yFrac + dy).coerceIn(0.01f, 0.98f)
    }

    /** Dispatches a real SOURCE_TOUCHSCREEN click using rootView coordinates and uptimeMillis. */
    fun clickAt(view: View) {
        val target = view.rootView ?: view
        val w = view.width
        val h = view.height
        if (w <= 0 || h <= 0) return

        val viewLoc = IntArray(2)
        val rootLoc = IntArray(2)
        view.getLocationOnScreen(viewLoc)
        target.getLocationOnScreen(rootLoc)

        val x = (xFrac * w) + (viewLoc[0] - rootLoc[0])
        val y = (yFrac * h) + (viewLoc[1] - rootLoc[1])
        val downTime = SystemClock.uptimeMillis()

        clickPulse++

        val down = MotionEvent.obtain(downTime, downTime, MotionEvent.ACTION_DOWN, x, y, 0).apply {
            source = InputDevice.SOURCE_TOUCHSCREEN
        }
        runCatching { target.dispatchTouchEvent(down) }
        down.recycle()

        mainHandler.postDelayed({
            val upTime = SystemClock.uptimeMillis()
            val up = MotionEvent.obtain(downTime, upTime, MotionEvent.ACTION_UP, x, y, 0).apply {
                source = InputDevice.SOURCE_TOUCHSCREEN
            }
            runCatching { target.dispatchTouchEvent(up) }
            up.recycle()
        }, 45L)
    }
}

@Composable
fun TvMouseCursorOverlay(modifier: Modifier = Modifier) {
    if (!MouseMode.enabled) return
    val density = LocalDensity.current
    var showHint by remember { mutableStateOf(true) }
    val ripple = remember { Animatable(0f) }

    LaunchedEffect(MouseMode.enabled) {
        showHint = true
        delay(4500L)
        showHint = false
    }

    LaunchedEffect(MouseMode.clickPulse) {
        if (MouseMode.clickPulse > 0) {
            ripple.snapTo(0f)
            ripple.animateTo(1f, animationSpec = tween(durationMillis = 280))
        }
    }

    Box(modifier.fillMaxSize()) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val px = with(density) { (maxWidth * MouseMode.xFrac).toPx() }
            val py = with(density) { (maxHeight * MouseMode.yFrac).toPx() }
            val rippleProgress = ripple.value

            // Crisp click ripple centered directly at the arrow tip hotspot.
            if (rippleProgress > 0f && rippleProgress < 1f) {
                Canvas(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                (px - with(density) { 24.dp.toPx() }).roundToInt(),
                                (py - with(density) { 24.dp.toPx() }).roundToInt(),
                            )
                        }
                        .size(48.dp)
                ) {
                    drawCircle(
                        color = TvObsidian.AccentGlow.copy(alpha = (1f - rippleProgress) * 0.75f),
                        radius = size.minDimension * 0.45f * rippleProgress,
                        center = Offset(size.width / 2f, size.height / 2f),
                        style = Stroke(width = with(density) { 2.5.dp.toPx() }),
                    )
                }
            }

            // Crisp real mouse arrow pointer whose tip sits at exact (px, py).
            Canvas(
                modifier = Modifier
                    .offset { IntOffset(px.roundToInt(), py.roundToInt()) }
                    .size(28.dp)
            ) {
                val sx = size.width / 24f
                val sy = size.height / 24f
                val arrow = Path().apply {
                    moveTo(1.5f * sx, 1.5f * sy)
                    lineTo(1.5f * sx, 20.5f * sy)
                    lineTo(6.8f * sx, 15.6f * sy)
                    lineTo(10.6f * sx, 22.4f * sy)
                    lineTo(13.6f * sx, 20.8f * sy)
                    lineTo(9.9f * sx, 14.0f * sy)
                    lineTo(16.8f * sx, 14.0f * sy)
                    close()
                }
                // Dark outer outline so the arrow pops on both dark and bright video/web pages.
                drawPath(
                    path = arrow,
                    color = Color(0xEE07090D),
                    style = Stroke(
                        width = 3.2f * sx,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    ),
                )
                drawPath(
                    path = arrow,
                    color = Color.White,
                )
            }

            AnimatedVisibility(
                visible = showHint,
                enter = fadeIn(tween(200)),
                exit = fadeOut(tween(400)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 28.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = TvObsidian.SurfaceNavCapsule,
                    border = androidx.compose.foundation.BorderStroke(1.dp, TvObsidian.GlassEdgeStrong),
                ) {
                    Text(
                        tr("Arrows: move  ·  OK: click  ·  Back: exit"),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TvObsidian.TextPrimary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp),
                    )
                }
            }
        }
    }
}
