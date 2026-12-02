package com.hikari.app.ui.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavBackStackEntry
import com.hikari.app.i18n.tr
import com.hikari.app.ui.premium.PremiumMotion
import com.hikari.app.ui.theme.rememberGlassTokens

// ───────────────────────── Page transitions ─────────────────────────
//
// Pushing a page: the new page rises from the right, growing from 94% to full
// size while it fades in; the page underneath sinks back (scales down, dims,
// drifts left) so the stack reads as depth, not as two sheets sliding.
// Going back is the same motion played in reverse.
// Switching between taskbar tabs is a fade-through: the old tab fades out
// first, then the new one blooms in from slightly smaller, drifting in the
// direction of the tab you tapped.

private const val PUSH_MS = 380
private const val POP_MS = 320
private const val TAB_IN_MS = 380
private const val TAB_OUT_MS = 150

private fun tabIndexOf(entry: NavBackStackEntry): Int {
    val base = Routes.tabBaseOf(entry.destination.route) ?: return -1
    return BottomTabs.indexOfFirst { it.route == base }
}

private fun AnimatedContentTransitionScope<NavBackStackEntry>.isTabSwitch(): Boolean {
    val from = tabIndexOf(initialState)
    val to = tabIndexOf(targetState)
    return from >= 0 && to >= 0 && from != to
}

private fun AnimatedContentTransitionScope<NavBackStackEntry>.tabDir(): Int =
    if (tabIndexOf(targetState) >= tabIndexOf(initialState)) 1 else -1

fun AnimatedContentTransitionScope<NavBackStackEntry>.premiumEnter(): EnterTransition =
    if (isTabSwitch()) {
        val dir = tabDir()
        fadeIn(tween(TAB_IN_MS, delayMillis = TAB_OUT_MS, easing = PremiumMotion.EaseOut)) +
            scaleIn(tween(TAB_IN_MS, delayMillis = TAB_OUT_MS, easing = PremiumMotion.EaseOut), initialScale = 0.94f) +
            slideInHorizontally(tween(TAB_IN_MS, delayMillis = TAB_OUT_MS, easing = PremiumMotion.EaseOut)) { dir * it / 14 }
    } else {
        fadeIn(tween(260, easing = PremiumMotion.EaseOut)) +
            slideInHorizontally(tween(PUSH_MS, easing = PremiumMotion.EaseOut)) { it / 5 } +
            scaleIn(tween(PUSH_MS, easing = PremiumMotion.EaseOut), initialScale = 0.94f)
    }

fun AnimatedContentTransitionScope<NavBackStackEntry>.premiumExit(): ExitTransition =
    if (isTabSwitch()) {
        val dir = tabDir()
        fadeOut(tween(TAB_OUT_MS, easing = PremiumMotion.EaseInOut)) +
            scaleOut(tween(TAB_OUT_MS, easing = PremiumMotion.EaseInOut), targetScale = 0.97f) +
            slideOutHorizontally(tween(TAB_OUT_MS, easing = PremiumMotion.EaseInOut)) { -dir * it / 22 }
    } else {
        fadeOut(tween(PUSH_MS, easing = PremiumMotion.EaseInOut)) +
            scaleOut(tween(PUSH_MS, easing = PremiumMotion.EaseOut), targetScale = 0.94f) +
            slideOutHorizontally(tween(PUSH_MS, easing = PremiumMotion.EaseOut)) { -it / 7 }
    }

fun AnimatedContentTransitionScope<NavBackStackEntry>.premiumPopEnter(): EnterTransition =
    if (isTabSwitch()) {
        premiumEnter()
    } else {
        fadeIn(tween(POP_MS, easing = PremiumMotion.EaseOut)) +
            scaleIn(tween(POP_MS, easing = PremiumMotion.EaseOut), initialScale = 0.94f) +
            slideInHorizontally(tween(POP_MS, easing = PremiumMotion.EaseOut)) { -it / 7 }
    }

fun AnimatedContentTransitionScope<NavBackStackEntry>.premiumPopExit(): ExitTransition =
    if (isTabSwitch()) {
        premiumExit()
    } else {
        fadeOut(tween(POP_MS - 60, easing = PremiumMotion.EaseInOut)) +
            scaleOut(tween(POP_MS, easing = PremiumMotion.EaseOut), targetScale = 0.92f) +
            slideOutHorizontally(tween(POP_MS, easing = PremiumMotion.EaseOut)) { it / 4 }
    }

// ───────────────────────── Floating taskbar ─────────────────────────

/** Space pages keep clear at their bottom for the premium bar (pill + margins). */
val PremiumBarInset: Dp = 88.dp

/**
 * The premium taskbar: a floating glass capsule with a coloured glow. The
 * selected tab swells into an accent pill that shows its name; the others stay
 * icon-only. Every width change is a spring, so tapping a tab morphs the pill
 * across the bar instead of jumping. Scrolling down collapses the bar to icons.
 */
@Composable
fun PremiumBottomBar(
    currentRoute: String?,
    hidden: Set<String>,
    expanded: Boolean,
    showLabels: Boolean,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tabs = BottomTabs.filter { it.route !in hidden }.ifEmpty { BottomTabs }
    val accent = MaterialTheme.colorScheme.primary
    val glass = rememberGlassTokens()
    val haptic = LocalHapticFeedback.current
    val selectedIndex = tabs.indexOfFirst { it.route == currentRoute }

    val barHeight by animateDpAsState(
        if (expanded) 66.dp else 56.dp,
        spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow),
        label = "pbar-h",
    )
    val shape = RoundedCornerShape(50)
    val selectedWeight = when {
        tabs.size <= 5 -> 2.2f
        tabs.size <= 7 -> 2.7f
        else -> 3.2f
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(barHeight)
                .shadow(
                    elevation = 22.dp,
                    shape = shape,
                    clip = false,
                    ambientColor = accent.copy(alpha = 0.30f),
                    spotColor = accent.copy(alpha = 0.55f),
                )
                .clip(shape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = if (glass.dark) 0.90f else 0.94f))
                .background(Brush.verticalGradient(listOf(glass.fillTop, glass.fillBottom)))
                .border(1.dp, Brush.verticalGradient(listOf(glass.highlight, glass.border)), shape)
                .padding(5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEachIndexed { index, tab ->
                val selected = index == selectedIndex
                val weight by animateFloatAsState(
                    if (selected && expanded) selectedWeight else 1f,
                    spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
                    label = "pbar-w",
                )
                val interaction = remember { MutableInteractionSource() }
                val pressed by interaction.collectIsPressedAsState()
                val press by animateFloatAsState(
                    if (pressed) 0.90f else 1f,
                    spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium),
                    label = "pbar-press",
                )
                val pop by animateFloatAsState(
                    if (selected) 1.10f else 1f,
                    spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMediumLow),
                    label = "pbar-pop",
                )
                val tint by animateColorAsState(
                    if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    tween(220),
                    label = "pbar-tint",
                )
                val pillAlpha by animateFloatAsState(if (selected) 1f else 0f, tween(260), label = "pbar-pill")
                Box(
                    Modifier
                        .weight(weight.coerceAtLeast(0.01f))
                        .fillMaxHeight()
                        .graphicsLayer {
                            scaleX = press
                            scaleY = press
                        }
                        .clip(shape)
                        .background(
                            Brush.horizontalGradient(
                                listOf(accent.copy(alpha = pillAlpha), accent.copy(alpha = 0.82f * pillAlpha))
                            )
                        )
                        .clickable(
                            interactionSource = interaction,
                            indication = null,
                        ) {
                            if (!selected) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onNavigate(tab.route)
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            tab.icon,
                            contentDescription = tr(tab.label),
                            tint = tint,
                            modifier = Modifier
                                .size(23.dp)
                                .graphicsLayer {
                                    scaleX = pop
                                    scaleY = pop
                                },
                        )
                        AnimatedVisibility(
                            visible = selected && expanded && showLabels,
                            enter = fadeIn(tween(220, delayMillis = 80)) + expandHorizontally(tween(260)),
                            exit = fadeOut(tween(90)) + shrinkHorizontally(tween(200)),
                        ) {
                            Text(
                                tr(tab.label),
                                color = tint,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Clip,
                                modifier = Modifier.padding(start = 6.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
