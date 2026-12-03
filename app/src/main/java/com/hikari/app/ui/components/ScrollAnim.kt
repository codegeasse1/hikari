package com.hikari.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalOverscrollConfiguration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.Velocity
import com.hikari.app.tv.TvMode

/**
 * Same rubber-band scroll animation for vertical + horizontal, applied everywhere.
 * Ported from VxMusic wobble (v3): platform overscroll disabled so only ONE
 * overscroll system runs, drag tracked synchronously, spring-back on fling end.
 */
@Composable
fun Modifier.hikariWobble(): Modifier {
    // TV + Premium UI: skip the root rubber-band translation/clip wrapper so
    // scroll inertia stays 120Hz buttery with zero edge distortion or snap lag.
    if (TvMode.current() || com.hikari.app.ui.premium.isPremiumUi()) return this

    val maxTravel = 36f
    val factor = 0.30f
    val settleSpec = spring<Float>(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)
    var rawY by remember { mutableFloatStateOf(0f) }
    var rawX by remember { mutableFloatStateOf(0f) }
    val settleY = remember { Animatable(0f) }
    val settleX = remember { Animatable(0f) }
    val connection = remember(maxTravel, factor) {
        object : NestedScrollConnection {
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (available.y != 0f) rawY = (rawY + available.y * factor).coerceIn(-maxTravel, maxTravel)
                if (available.x != 0f) rawX = (rawX + available.x * factor).coerceIn(-maxTravel, maxTravel)
                return Offset.Zero
            }
            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                if (rawY != 0f) {
                    settleY.snapTo(rawY); rawY = 0f
                    settleY.animateTo(0f, settleSpec)
                }
                if (rawX != 0f) {
                    settleX.snapTo(rawX); rawX = 0f
                    settleX.animateTo(0f, settleSpec)
                }
                return Velocity.Zero
            }
        }
    }
    return this.nestedScroll(connection).graphicsLayer {
        val oy = if (rawY != 0f) rawY else settleY.value
        val ox = if (rawX != 0f) rawX else settleX.value
        translationY = oy
        translationX = ox
        clip = oy != 0f || ox != 0f
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WithoutPlatformOverscroll(content: @Composable () -> Unit) {
    // Premium UI keeps the system's native edge stretch/glow (its own rubber
    // band is switched off above), so every list still answers at the ends.
    if (com.hikari.app.ui.premium.isPremiumUi() && !TvMode.current()) {
        content()
        return
    }
    CompositionLocalProvider(LocalOverscrollConfiguration provides null, content = content)
}
