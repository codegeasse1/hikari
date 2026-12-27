package com.hikari.app.tv

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

object TvDesktop {

    /** Page background: Obsidian Glass deep charcoal-black. */
    val Background: Color = TvObsidian.Background

    /** Card surface: frosted Obsidian Glass card layer. */
    val SurfaceCard: Color = TvObsidian.SurfaceCard

    /** Elevated surface: Obsidian Glass elevated panel/dialog layer. */
    val SurfaceElevated: Color = TvObsidian.SurfaceElevated

    val TextPrimary: Color = TvObsidian.TextPrimary
    val TextMuted: Color = TvObsidian.TextSecondary

    /** Hairline divider/border. */
    val Divider: Color = TvObsidian.Divider

    /** Glass hairline for floating bars and lit cards. */
    val GlassEdge: Color = TvObsidian.GlassEdge

    /** Modern Obsidian Glass corner language. */
    val CornerCard: Dp = TvObsidian.CornerCard
    val CornerLarge: Dp = TvObsidian.CornerLarge
    val CornerPill: Dp = TvObsidian.CornerPill

    /** The spacing scale. */
    val SpaceXS: Dp = 8.dp
    val SpaceS: Dp = 12.dp
    val SpaceM: Dp = 16.dp
    val SpaceL: Dp = 20.dp
    val SpaceXL: Dp = 24.dp

    /** 2:3 poster geometry. */
    const val PosterAspect: Float = 2f / 3f

    /** Obsidian Glass electric cyan-blue accent. */
    val Purple: Color = TvObsidian.Accent

    /** The accent on TV (Obsidian Glass electric cyan). */
    val accent: Color
        @Composable get() = TvObsidian.Accent
}

@Composable
fun Modifier.tvFocusGlow(corner: Dp = TvDesktop.CornerCard): Modifier {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (focused) 1.045f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "tvFocusScale",
    )
    val ring by animateFloatAsState(
        targetValue = if (focused) 1f else 0f,
        label = "tvFocusRing",
    )
    val shape = RoundedCornerShape(corner)
    return this
        .onFocusChanged { focused = it.hasFocus }
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .border(
            width = 4.dp,
            color = TvObsidian.AccentGlow.copy(alpha = 0.22f * ring),
            shape = shape,
        )
        .border(
            width = 2.dp,
            color = TvObsidian.Accent.copy(alpha = 0.95f * ring),
            shape = shape,
        )
}
