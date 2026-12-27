package com.hikari.app.tv

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Obsidian Glass design system tokens for Hikari TV.
 * Deep charcoal-black canvas, frosted translucent glass surfaces, crisp white
 * hairlines, and electric cyan-blue (#38BDF8) focus/accent cues.
 */
object TvObsidian {
    // Canvas & Layered Surfaces
    val Background: Color = Color(0xFF07090D)
    val BackgroundDeep: Color = Color(0xFF040609)
    val SurfaceCard: Color = Color(0xFF0E121A)
    val SurfaceElevated: Color = Color(0xFF131823)
    val SurfaceHigh: Color = Color(0xFF1B2231)
    val SurfaceGlass: Color = Color(0xCC0E121A)
    val SurfaceGlassStrong: Color = Color(0xE60B0F17)
    val SurfaceNavCapsule: Color = Color(0xD90E121A)
    val SurfacePanel: Color = Color(0xD90B0F17)

    // Borders & Hairlines
    val GlassEdge: Color = Color.White.copy(alpha = 0.13f)
    val GlassEdgeStrong: Color = Color.White.copy(alpha = 0.22f)
    val Divider: Color = Color(0xFF1F2736)

    // Brand Accent: Electric Cyan-Blue
    val Accent: Color = Color(0xFF38BDF8)
    val AccentGlow: Color = Color(0xFF7DD3FC)
    val AccentSoft: Color = Color(0xFF38BDF8).copy(alpha = 0.18f)
    val AccentMuted: Color = Color(0xFF38BDF8).copy(alpha = 0.34f)
    val OnAccent: Color = Color(0xFF04111D)

    // Text Hierarchy (4.5:1+ contrast on dark Obsidian surfaces)
    val TextPrimary: Color = Color(0xFFF8FAFC)
    val TextSecondary: Color = Color(0xFFB8C4D4)
    val TextMuted: Color = Color(0xFF7B879A)

    // Semantic Status
    val Success: Color = Color(0xFF4ADE80)
    val Warning: Color = Color(0xFFFBBF24)
    val Error: Color = Color(0xFFF87171)

    // Corner Language
    val CornerCard: Dp = 14.dp
    val CornerLarge: Dp = 18.dp
    val CornerPanel: Dp = 22.dp
    val CornerPill: Dp = 999.dp

    // Safe Overscan & Spacing Scale
    val OverscanH: Dp = 32.dp
    val OverscanV: Dp = 20.dp
    val SpaceXS: Dp = 8.dp
    val SpaceS: Dp = 12.dp
    val SpaceM: Dp = 16.dp
    val SpaceL: Dp = 20.dp
    val SpaceXL: Dp = 24.dp

    // Integer ARGB constants for View-based PlayerActivity drawables
    val ARGB_PANEL_BG: Int = 0xE60B0F17.toInt()
    val ARGB_CARD_BG: Int = 0xB3131823.toInt()
    val ARGB_CARD_ELEVATED: Int = 0xD91B2231.toInt()
    const val ARGB_EDGE: Int = 0x24FFFFFF
    const val ARGB_EDGE_STRONG: Int = 0x38FFFFFF
    val ARGB_ACCENT: Int = 0xFF38BDF8.toInt()
    val ARGB_ACCENT_GLOW: Int = 0xFF7DD3FC.toInt()
    val ARGB_ON_ACCENT: Int = 0xFF04111D.toInt()
    val ARGB_SCRIM_DEEP: Int = 0xD907090D.toInt()

    val TopBarGradient: Brush
        get() = Brush.verticalGradient(
            0f to BackgroundDeep.copy(alpha = 0.88f),
            0.6f to Background.copy(alpha = 0.45f),
            1f to Color.Transparent,
        )

    val PanelGradient: Brush
        get() = Brush.verticalGradient(
            0f to Color(0xEC111722),
            1f to Color(0xE80A0E15),
        )
}

/** Frosted Obsidian Glass card/panel surface with crisp white hairline border. */
fun Modifier.tvObsidianGlass(
    corner: Dp = TvObsidian.CornerPanel,
    strong: Boolean = false,
): Modifier {
    val shape = RoundedCornerShape(corner)
    return this
        .clip(shape)
        .background(if (strong) TvObsidian.SurfaceGlassStrong else TvObsidian.SurfaceGlass)
        .border(
            width = 1.dp,
            color = if (strong) TvObsidian.GlassEdgeStrong else TvObsidian.GlassEdge,
            shape = shape,
        )
}

/**
 * Obsidian Glass D-pad focus effect: smooth spring lift + crisp electric cyan
 * border + subtle outer glow rim so the focused control pops on any artwork.
 */
@Composable
fun Modifier.tvObsidianFocus(
    corner: Dp = TvObsidian.CornerCard,
    scaleOnFocus: Float = 1.045f,
    ringWidth: Dp = 2.dp,
): Modifier {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (focused) scaleOnFocus else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "tvObsidianFocusScale",
    )
    val glow by animateFloatAsState(
        targetValue = if (focused) 1f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "tvObsidianFocusGlow",
    )
    val shape = RoundedCornerShape(corner)
    return this
        .onFocusChanged { focused = it.hasFocus }
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .border(
            width = ringWidth + 2.dp,
            color = TvObsidian.AccentGlow.copy(alpha = 0.24f * glow),
            shape = shape,
        )
        .border(
            width = ringWidth,
            color = TvObsidian.Accent.copy(alpha = 0.95f * glow),
            shape = shape,
        )
}
