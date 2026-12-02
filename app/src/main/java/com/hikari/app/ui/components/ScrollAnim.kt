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
    // TV FIX: never apply the rubber-band wobble on a television.
    // The wobble translates (and clips) the layout it is attached to - on the app's root
    // that is the WHOLE app including the side rail. With a D-pad, scrolling is driven by
    // focus (bring-into-view), which reports leftover scroll to onPostScroll but never ends
    // with a fling, so the spring-back never ran and the app stayed shifted/cropped
    // (rail cut off, black band, content cut at the edges). A remote has no rubber-band
    // gesture anyway, so on TV this is a plain no-op.
    if (TvMode.current()) return this

    val premium = com.hikari.app.ui.premium.isPremiumUi()
    val maxTravel = if (premium) 48f else 36f
    val factor = if (premium) 0.34f else 0.30f
    val settleSpec = if (premium) {
        spring<Float>(dampingRatio = 0.68f, stiffness = 240f)
    } else {
        spring<Float>(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)
    }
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
    CompositionLocalProvider(LocalOverscrollConfiguration provides null, content = content)
}
