package com.hikari.app.ui.premium

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/** True unless the system "remove animations" setting is on. */
@androidx.compose.runtime.Composable
fun rememberAnimationsOn(): Boolean {
    val ctx = LocalContext.current
    return remember {
        runCatching {
            android.provider.Settings.Global.getFloat(
                ctx.contentResolver,
                android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f,
            ) != 0f
        }.getOrDefault(true)
    }
}

/**
 * Premium entrance: the element rises ~28dp while fading and settling from a
 * slightly smaller size. No-op outside Premium UI or with system animations
 * off. Draw-phase only (graphicsLayer), so it never triggers recomposition.
 */
fun Modifier.premiumAppear(delayMs: Int = 0): Modifier = composed {
    if (!isPremiumUi() || !rememberAnimationsOn()) return@composed this
    val p = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        if (delayMs > 0) delay(delayMs.toLong())
        p.animateTo(1f, tween(PremiumMotion.ENTER_MS, easing = PremiumMotion.EaseOut))
    }
    graphicsLayer {
        val v = p.value
        alpha = v
        translationY = (1f - v) * 28.dp.toPx()
        val s = 0.96f + 0.04f * v
        scaleX = s
        scaleY = s
    }
}

/** Capped staggered entrance for grid/list items in Premium UI. Only the
 *  first screenful animates: scrolling a 700-item list must never re-run an
 *  entrance animation for every row (that was a real source of scroll jank). */
fun Modifier.premiumStagger(index: Int, stepMs: Int = 32): Modifier =
    if (index > 9) this else premiumAppear(delayMs = index * stepMs)

/** Modal / overlay entrance: crisp vertical glide + slight zoom settle. */
fun Modifier.premiumSheetEnter(): Modifier = composed {
    if (!isPremiumUi() || !rememberAnimationsOn()) return@composed this
    val p = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        p.animateTo(1f, tween(PremiumMotion.MODAL_IN_MS, easing = PremiumMotion.ModalOut))
    }
    graphicsLayer {
        val v = p.value
        alpha = v
        translationY = (1f - v) * 36.dp.toPx()
        val s = 0.94f + 0.06f * v
        scaleX = s
        scaleY = s
    }
}

/** Wraps one lazy-list row so it rises into place when it scrolls in (premium only). */
@androidx.compose.runtime.Composable
fun PremiumItem(content: @androidx.compose.runtime.Composable () -> Unit) {
    // Deliberately no entrance animation per row: a long list must scroll at
    // native speed, and the screen-level transition already carries the motion.
    androidx.compose.foundation.layout.Box { content() }
}

/**
 * Hero parallax for a screen's first list item: the art drifts down at ~45% of
 * the scroll speed (so it seems to sit further back) and fades out as it
 * leaves. Reads the list state in the draw phase only — no recomposition.
 */
fun Modifier.premiumParallax(
    state: androidx.compose.foundation.lazy.LazyListState,
    factor: Float = 0.45f,
): Modifier = composed {
    if (!isPremiumUi()) return@composed this
    graphicsLayer {
        if (state.firstVisibleItemIndex == 0) {
            val off = state.firstVisibleItemScrollOffset.toFloat()
            translationY = off * factor
            alpha = (1f - (off / size.height.coerceAtLeast(1f)) * 0.85f).coerceIn(0f, 1f)
        }
    }
}

/** The colour pages fade into under the floating taskbar (opaque canvas, ~92%). */
@androidx.compose.runtime.Composable
fun premiumScrimColor(): androidx.compose.ui.graphics.Color {
    val pal = rememberPremiumPalette()
    val base = if (pal.canvas.alpha >= 0.99f) pal.canvas else androidx.compose.ui.graphics.Color(0xFF07080D)
    return base.copy(alpha = 0.94f)
}
