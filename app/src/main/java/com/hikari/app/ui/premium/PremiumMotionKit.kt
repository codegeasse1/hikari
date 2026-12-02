package com.hikari.app.ui.premium

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

// ─────────────────────────────────────────────────────────────────────────────
// Hikari Premium — scroll-linked motion
//
// Every effect here is draw-phase only (graphicsLayer / drawWithContent), so a
// scroll frame never triggers recomposition of the page. The whole motion
// vocabulary is capped by [PremiumMotion] so the app moves like one system.
//
// All modifiers are no-ops outside Premium UI and when the system has
// animations disabled, which is the contract every premium animation follows.
// ─────────────────────────────────────────────────────────────────────────────

/**
 * Vertical parallax: content drifts at [factor] × the scroll offset.
 *
 * Use on hero artwork (factor 0.35–0.5) so the image lags the page slightly
 * and the layout feels layered instead of flat. Negative factors move against
 * the scroll.
 */
@Composable
fun Modifier.premiumParallax(
    scroll: ScrollState,
    factor: Float = 0.4f,
): Modifier {
    if (!isPremiumUi() || !rememberAnimationsOn() || factor == 0f) return this
    return this.graphicsLayer {
        translationY = scroll.value * factor
    }
}

/** Lazy-list variant of [premiumParallax]. */
@Composable
fun Modifier.premiumParallax(
    scroll: LazyListState,
    factor: Float = 0.4f,
): Modifier {
    if (!isPremiumUi() || !rememberAnimationsOn() || factor == 0f) return this
    return this.graphicsLayer {
        translationY = scroll.firstVisibleItemScrollOffset * factor
    }
}

/**
 * Header collapse: as the page scrolls, the block fades, shrinks slightly and
 * lifts. [distancePx] is the scroll distance over which the collapse is
 * complete (defaults to a screen-ish 360px).
 */
@Composable
fun Modifier.premiumCollapseHeader(
    scroll: ScrollState,
    distancePx: Int = 360,
    fadeTo: Float = 0.15f,
): Modifier {
    if (!isPremiumUi() || !rememberAnimationsOn()) return this
    return this.graphicsLayer {
        val t = (scroll.value.toFloat() / distancePx.coerceAtLeast(1)).coerceIn(0f, 1f)
        alpha = 1f - t * (1f - fadeTo)
        translationY = -t * 14.dp.toPx()
        val s = 1f - t * 0.05f
        scaleX = s
        scaleY = s
        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 0f)
    }
}

/**
 * Press feedback with depth: the surface springs down and picks up a soft
 * accent halo. Used by poster tiles and bento cards that are not clickable
 * through [androidx.compose.foundation.clickable]'s default indication.
 */
@Composable
fun Modifier.premiumPressGlow(
    interaction: MutableInteractionSource,
    scaleTo: Float = 0.965f,
    glow: Boolean = true,
): Modifier {
    if (!isPremiumUi()) return this
    val pressed by interaction.collectIsPressedAsState()
    val pal = rememberPremiumPalette()
    val scale by animateFloatAsState(
        targetValue = if (pressed) scaleTo else 1f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium),
        label = "press-glow-scale",
    )
    val halo by animateFloatAsState(
        targetValue = if (pressed && glow) 1f else 0f,
        animationSpec = tween(160),
        label = "press-glow-alpha",
    )
    return this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .drawWithContent {
            drawContent()
            if (halo > 0.01f) {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            pal.accentStart.copy(alpha = 0.16f * halo),
                            Color.Transparent,
                        ),
                        center = Offset(size.width / 2f, size.height / 2f),
                        radius = size.maxDimension * 0.75f,
                    )
                )
            }
        }
}

/**
 * Skeleton shimmer. Replaces the flat grey boxes in loading rows: a highlight
 * band sweeps across the placeholder on a 1.4s loop. Draw-phase only.
 */
@Composable
fun Modifier.premiumShimmer(): Modifier {
    if (!isPremiumUi() || !rememberAnimationsOn()) return this
    val t = rememberInfiniteTransition(label = "shimmer")
    val x by t.animateFloat(
        initialValue = -1f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing)),
        label = "shimmer-x",
    )
    return this.drawWithContent {
        drawContent()
        val w = size.width
        val band = w * 0.55f
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.10f), Color.Transparent),
                start = Offset(x * w - band, 0f),
                end = Offset(x * w, size.height),
            )
        )
    }
}

/**
 * Fade-in-on-first-frame for content that swaps (a row that appears after a
 * network round trip). Distinct from [premiumAppear] because it does not
 * translate — it only resolves opacity and a 1.5% scale, which reads as a
 * settle rather than an entrance.
 */
@Composable
fun Modifier.premiumSettle(durationMs: Int = 320): Modifier {
    if (!isPremiumUi() || !rememberAnimationsOn()) return this
    val p = remember { androidx.compose.animation.core.Animatable(0f) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        p.animateTo(1f, tween(durationMs, easing = PremiumMotion.EaseOut))
    }
    return this.graphicsLayer {
        val v = p.value
        alpha = v
        val s = 0.985f + 0.015f * v
        scaleX = s
        scaleY = s
    }
}

/**
 * Page-level entrance used under the NavHost for premium screens that draw
 * their own content instead of a lazy list: a short rise plus fade.
 */
@Composable
fun Modifier.premiumPageEnter(): Modifier = premiumSettle(durationMs = 380)
