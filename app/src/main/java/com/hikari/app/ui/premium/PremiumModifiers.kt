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

/** Capped staggered entrance for grid/list items in Premium UI. */
fun Modifier.premiumStagger(index: Int, stepMs: Int = 32): Modifier =
    premiumAppear(delayMs = (index.coerceIn(0, 8)) * stepMs)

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
    androidx.compose.foundation.layout.Box(Modifier.premiumAppear()) { content() }
}
