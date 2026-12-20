package com.hikari.app.ui.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavBackStackEntry
import com.hikari.app.i18n.tr
import com.hikari.app.ui.premium.PremiumMotion
import com.hikari.app.ui.premium.rememberPremiumPalette
import kotlin.math.roundToInt

// ───────────────────────── Page transitions ─────────────────────────

private const val PUSH_MS = 400
private const val POP_MS = 340
private const val TAB_IN_MS = 360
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

fun AnimatedContentTransitionScope<NavBackStackEntry>.premiumEnter(): EnterTransition =
    if (isTabSwitch()) {
        fadeIn(tween(TAB_IN_MS, delayMillis = TAB_OUT_MS, easing = PremiumMotion.EaseOut)) +
            scaleIn(tween(TAB_IN_MS, delayMillis = TAB_OUT_MS, easing = PremiumMotion.EaseOut), initialScale = 0.97f) +
            slideInVertically(tween(TAB_IN_MS, delayMillis = TAB_OUT_MS, easing = PremiumMotion.EaseOut)) { it / 16 }
    } else {
        fadeIn(tween(260, easing = PremiumMotion.EaseOut)) +
            slideInVertically(tween(PUSH_MS, easing = PremiumMotion.EaseOut)) { it / 10 } +
            scaleIn(tween(PUSH_MS, easing = PremiumMotion.EaseOut), initialScale = 0.97f)
    }

fun AnimatedContentTransitionScope<NavBackStackEntry>.premiumExit(): ExitTransition =
    if (isTabSwitch()) {
        fadeOut(tween(TAB_OUT_MS, easing = PremiumMotion.EaseInOut)) +
            scaleOut(tween(TAB_OUT_MS, easing = PremiumMotion.EaseInOut), targetScale = 0.985f) +
            slideOutVertically(tween(TAB_OUT_MS, easing = PremiumMotion.EaseInOut)) { -it / 22 }
    } else {
        fadeOut(tween(PUSH_MS, easing = PremiumMotion.EaseInOut)) +
            scaleOut(tween(PUSH_MS, easing = PremiumMotion.EaseOut), targetScale = 0.97f) +
            slideOutVertically(tween(PUSH_MS, easing = PremiumMotion.EaseOut)) { -it / 14 }
    }

fun AnimatedContentTransitionScope<NavBackStackEntry>.premiumPopEnter(): EnterTransition =
    if (isTabSwitch()) {
        premiumEnter()
    } else {
        fadeIn(tween(POP_MS, easing = PremiumMotion.EaseOut)) +
            scaleIn(tween(POP_MS, easing = PremiumMotion.EaseOut), initialScale = 0.98f) +
            slideInVertically(tween(POP_MS, easing = PremiumMotion.EaseOut)) { -it / 14 }
    }

fun AnimatedContentTransitionScope<NavBackStackEntry>.premiumPopExit(): ExitTransition =
    if (isTabSwitch()) {
        premiumExit()
    } else {
        fadeOut(tween(POP_MS - 60, easing = PremiumMotion.EaseInOut)) +
            scaleOut(tween(POP_MS, easing = PremiumMotion.EaseOut), targetScale = 0.96f) +
            slideOutVertically(tween(POP_MS, easing = PremiumMotion.EaseOut)) { it / 10 }
    }

// ───────────────────────── Floating Spatial Dock ─────────────────────────

/** Space pages keep clear at their bottom for the premium dock (capsule + margins). */
val PremiumBarInset: Dp = 116.dp

/**
 * Premium Spatial Dock:
 * - Adapts completely to the active theme: pure obsidian #07080C with sharp rim on AMOLED,
 *   frosted translucent glass with luminous rim on Glass, deep graphite on Dark, porcelain on Light.
 * - Selected tab blooms into a gradient capsule with its label + tiny glowing dot indicator;
 *   scrolling down contracts the dock into a sleek minimal floating pill, scrolling up expands it.
 * - Supports horizontal drag-scrubbing across tabs with haptic feedback.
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
    val dockCfg = com.hikari.app.customization.HikariCustomStore.config.collectAsState().value
    val orderedBottomTabs = remember(dockCfg.navTabOrder) {
        val byRoute = BottomTabs.associateBy { it.route }
        buildList {
            for (r in dockCfg.navTabOrder) byRoute[r]?.let { add(it) }
            for (t in BottomTabs) if (none { it.route == t.route }) add(t)
        }
    }
    val effectiveHidden = hidden + dockCfg.navHiddenTabs
    val tabs = orderedBottomTabs.filter { it.route !in effectiveHidden }.ifEmpty { orderedBottomTabs }
    val pal = rememberPremiumPalette()
    val haptic = LocalHapticFeedback.current
    val selectedIndex = tabs.indexOfFirst { it.route == currentRoute }

    val isEdgeRail = dockCfg.navBarPreset == com.hikari.app.customization.NavBarStylePreset.EDGE_DOCK ||
        dockCfg.dockChromeStyle == com.hikari.app.customization.DockChromeStyle.CLASSIC_RAIL
    val isDynamicCapsule = dockCfg.navBarPreset == com.hikari.app.customization.NavBarStylePreset.DYNAMIC_CAPSULE && !isEdgeRail
    val isCompact = dockCfg.navCompactMode || !expanded
    val barHeight by animateDpAsState(
        targetValue = if (isCompact) 48.dp else 58.dp,
        animationSpec = spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessMediumLow),
        label = "pbar-h",
    )
    val horizontalInset by animateDpAsState(
        targetValue = when {
            isEdgeRail -> 0.dp
            isCompact -> 36.dp
            tabs.size >= 7 -> 10.dp
            else -> 14.dp
        },
        animationSpec = spring(dampingRatio = 0.76f, stiffness = Spring.StiffnessMediumLow),
        label = "pbar-pad",
    )
    val shape = if (isEdgeRail) RoundedCornerShape(0.dp) else RoundedCornerShape(26.dp)
    val itemShape = com.hikari.app.customization.navFrameShapeOf(dockCfg.navIconFrameShape)
    val showFrame = dockCfg.navIconFrameShape != com.hikari.app.customization.NavIconFrameShape.NONE
    val selectedWeight = when {
        isDynamicCapsule -> if (tabs.size <= 6) 2.65f else 2.25f
        dockCfg.navBarPreset == com.hikari.app.customization.NavBarStylePreset.HIKARI -> 1.0f
        tabs.size <= 4 -> 2.15f
        tabs.size <= 6 -> 2.35f
        else -> 1.85f
    }

    var dragHoverIdx by remember { mutableStateOf<Int?>(null) }
    val tabsNow by rememberUpdatedState(tabs)
    val selectedNow by rememberUpdatedState(selectedIndex)
    val navigateNow by rememberUpdatedState(onNavigate)
    val activeIdx = dragHoverIdx ?: selectedIndex

    val studioScale = if (isEdgeRail) 1f else dockCfg.navBarScale.coerceIn(0.8f, 1.2f)
    val studioMargin = if (isEdgeRail) 0.dp else dockCfg.navBottomMarginDp.dp
    val effAlpha = (dockCfg.navOpacityPercent / 100f).coerceIn(0.35f, 1f).let {
        if (dockCfg.navTranslucent) (it * 0.85f).coerceIn(0.35f, 0.96f) else 0.98f
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = horizontalInset, vertical = studioMargin),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            Modifier
                .fillMaxWidth(studioScale.coerceAtMost(1f))
                .height((barHeight.value * studioScale.coerceIn(0.85f, 1.15f)).dp)
                .shadow(
                    elevation = if (pal.isAmoled) 8.dp else 14.dp,
                    shape = shape,
                    clip = false,
                    ambientColor = pal.accentStart.copy(alpha = 0.10f),
                    spotColor = pal.accentStart.copy(alpha = 0.16f),
                )
                .clip(shape)
                .background(
                    if (dockCfg.pureBlackSurfaces) Color.Black.copy(alpha = effAlpha)
                    else pal.dockBg.copy(alpha = effAlpha),
                )
                .border(
                    width = 0.8.dp,
                    brush = Brush.verticalGradient(listOf(pal.dockBorder, pal.dockHighlight.copy(alpha = 0.35f))),
                    shape = shape,
                )
                .pointerInput(tabs.size) {
                    val slop = viewConfiguration.touchSlop
                    awaitEachGesture {
                        val down = awaitFirstDown(
                            requireUnconsumed = false,
                            pass = PointerEventPass.Initial,
                        )
                        val count = tabsNow.size.coerceAtLeast(1)
                        val slotPx = (size.width / count.toFloat()).coerceAtLeast(1f)
                        var dragged = false
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            if (!dragged && (change.position - down.position).getDistance() > slop) {
                                dragged = true
                            }
                            if (dragged) {
                                val nextIdx = (change.position.x / slotPx).toInt().coerceIn(0, count - 1)
                                if (dragHoverIdx != nextIdx) {
                                    dragHoverIdx = nextIdx
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            }
                        }
                        val target = dragHoverIdx
                        dragHoverIdx = null
                        if (dragged && target != null && target != selectedNow) {
                            navigateNow(tabsNow[target].route)
                        }
                    }
                }
                .padding(5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEachIndexed { index, tab ->
                val selected = index == activeIdx
                val weight by animateFloatAsState(
                    targetValue = if (selected && expanded) selectedWeight else 1f,
                    animationSpec = spring(dampingRatio = 0.74f, stiffness = 380f),
                    label = "pbar-w",
                )
                val interaction = remember { MutableInteractionSource() }
                val pressed by interaction.collectIsPressedAsState()
                val press by animateFloatAsState(
                    targetValue = if (pressed) 0.88f else 1f,
                    animationSpec = spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium),
                    label = "pbar-press",
                )
                val pop by animateFloatAsState(
                    targetValue = if (selected) 1.12f else 1f,
                    animationSpec = spring(dampingRatio = 0.48f, stiffness = Spring.StiffnessMediumLow),
                    label = "pbar-pop",
                )
                val tint by animateColorAsState(
                    targetValue = if (selected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    animationSpec = tween(220),
                    label = "pbar-tint",
                )
                val pillAlpha by animateFloatAsState(
                    targetValue = if (selected) 1f else 0f,
                    animationSpec = tween(240),
                    label = "pbar-pill",
                )

                Box(
                    Modifier
                        .weight(weight.coerceAtLeast(0.01f))
                        .fillMaxHeight()
                        .graphicsLayer {
                            scaleX = press
                            scaleY = press
                        }
                        .clip(itemShape)
                        .background(
                            if (selected && showFrame) {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f * pillAlpha)
                            } else {
                                Color.Transparent
                            }
                        )
                        .then(
                            if (selected && showFrame) {
                                Modifier.border(
                                    width = 0.9.dp,
                                    color = pal.accentStart.copy(alpha = 0.55f * pillAlpha),
                                    shape = itemShape,
                                )
                            } else Modifier
                        )
                        .clickable(
                            interactionSource = interaction,
                            indication = null,
                        ) {
                            if (index != selectedIndex) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onNavigate(tab.route)
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    ) {
                        Icon(
                            tab.icon,
                            contentDescription = tr(tab.label),
                            tint = tint,
                            modifier = Modifier
                                .size(if (expanded) 22.dp else 20.dp)
                                .graphicsLayer {
                                    scaleX = pop
                                    scaleY = pop
                                },
                        )
                        AnimatedVisibility(
                            visible = selected && !isCompact && (showLabels || isDynamicCapsule),
                            enter = fadeIn(tween(200, delayMillis = 60)) +
                                expandHorizontally(spring(dampingRatio = 0.8f, stiffness = 420f)),
                            exit = fadeOut(tween(90)) + shrinkHorizontally(tween(180)),
                        ) {
                            Column(Modifier.padding(start = 6.dp)) {
                                Text(
                                    tr(tab.label),
                                    color = tint,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Clip,
                                )
                            }
                        }
                    }
                    if (selected && (!expanded || !showLabels)) {
                        Box(
                            Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 3.dp)
                                .size(4.dp)
                                .clip(CircleShape)
                                .background(tint.copy(alpha = 0.85f))
                        )
                    }
                }
            }
        }
    }
}
