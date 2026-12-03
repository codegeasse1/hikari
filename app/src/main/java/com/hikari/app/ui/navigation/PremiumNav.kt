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
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
import com.hikari.app.ui.premium.PremiumGlyphTile
import com.hikari.app.ui.premium.PremiumListRow
import com.hikari.app.ui.premium.PremiumShelfTitle
import com.hikari.app.ui.premium.PremiumSheetSurface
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

private fun AnimatedContentTransitionScope<NavBackStackEntry>.tabDir(): Int =
    if (tabIndexOf(targetState) >= tabIndexOf(initialState)) 1 else -1

fun AnimatedContentTransitionScope<NavBackStackEntry>.premiumEnter(): EnterTransition =
    if (isTabSwitch()) {
        val dir = tabDir()
        fadeIn(tween(TAB_IN_MS, delayMillis = TAB_OUT_MS, easing = PremiumMotion.EaseOut)) +
            scaleIn(tween(TAB_IN_MS, delayMillis = TAB_OUT_MS, easing = PremiumMotion.EaseOut), initialScale = 0.945f) +
            slideInHorizontally(tween(TAB_IN_MS, delayMillis = TAB_OUT_MS, easing = PremiumMotion.EaseOut)) { dir * it / 12 }
    } else {
        fadeIn(tween(280, easing = PremiumMotion.EaseOut)) +
            slideInHorizontally(tween(PUSH_MS, easing = PremiumMotion.EaseOut)) { it / 4 } +
            scaleIn(tween(PUSH_MS, easing = PremiumMotion.EaseOut), initialScale = 0.94f)
    }

fun AnimatedContentTransitionScope<NavBackStackEntry>.premiumExit(): ExitTransition =
    if (isTabSwitch()) {
        val dir = tabDir()
        fadeOut(tween(TAB_OUT_MS, easing = PremiumMotion.EaseInOut)) +
            scaleOut(tween(TAB_OUT_MS, easing = PremiumMotion.EaseInOut), targetScale = 0.965f) +
            slideOutHorizontally(tween(TAB_OUT_MS, easing = PremiumMotion.EaseInOut)) { -dir * it / 20 }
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

// ───────────────────────── Floating Spatial Dock ─────────────────────────

/** Space pages keep clear at their bottom for the premium dock (capsule + margins). */
val PremiumBarInset: Dp = 92.dp

/**
 * Premium Spatial Dock:
 * - Adapts completely to the active theme: pure obsidian #07080C with sharp rim on AMOLED,
 *   frosted translucent glass with luminous rim on Glass, deep graphite on Dark, porcelain on Light.
 * - Selected tab blooms into a gradient capsule with its label + tiny glowing dot indicator;
 *   scrolling down contracts the dock into a sleek minimal floating pill, scrolling up expands it.
 * - Supports horizontal drag-scrubbing across tabs with haptic feedback.
 */
private const val MORE_ROUTE = "__premium_more__"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PremiumBottomBar(
    currentRoute: String?,
    hidden: Set<String>,
    expanded: Boolean,
    showLabels: Boolean,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val allTabs = BottomTabs.filter { it.route !in hidden }.ifEmpty { BottomTabs }
    // Five destinations, not nine. Everything past the fourth lives behind
    // "More" — a nav bar where every page is equally important is a toolbar,
    // and nothing reads as primary.
    val hasOverflow = allTabs.size > 5
    val overflow = if (hasOverflow) allTabs.drop(4) else emptyList()
    val tabs = if (hasOverflow) {
        allTabs.take(4) + BottomTab(MORE_ROUTE, "More", Icons.Filled.MoreHoriz)
    } else {
        allTabs
    }
    var moreOpen by remember { mutableStateOf(false) }
    val pal = rememberPremiumPalette()
    val haptic = LocalHapticFeedback.current
    val selectedIndex = tabs.indexOfFirst { it.route == currentRoute }.let { idx ->
        // A page opened from More keeps the More cell lit, so the dock never
        // shows an empty selection.
        if (idx < 0 && overflow.any { it.route == currentRoute }) tabs.lastIndex else idx
    }

    val barHeight by animateDpAsState(
        targetValue = if (expanded) 68.dp else 54.dp,
        animationSpec = spring(dampingRatio = 0.74f, stiffness = Spring.StiffnessMediumLow),
        label = "pbar-h",
    )
    val horizontalInset by animateDpAsState(
        targetValue = if (!expanded) 24.dp else 16.dp,
        animationSpec = spring(dampingRatio = 0.76f, stiffness = Spring.StiffnessMediumLow),
        label = "pbar-pad",
    )
    val shape = RoundedCornerShape(50)

    var dragHoverIdx by remember { mutableStateOf<Int?>(null) }
    val tabsNow by rememberUpdatedState(tabs)
    val selectedNow by rememberUpdatedState(selectedIndex)
    val navigateNow by rememberUpdatedState(onNavigate)
    val activeIdx = dragHoverIdx ?: selectedIndex

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = horizontalInset, vertical = 12.dp)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(barHeight)
                .shadow(
                    elevation = if (pal.isAmoled) 16.dp else 24.dp,
                    shape = shape,
                    clip = false,
                    ambientColor = pal.accentStart.copy(alpha = if (pal.isAmoled) 0.18f else 0.28f),
                    spotColor = pal.accentStart.copy(alpha = if (pal.isAmoled) 0.30f else 0.50f),
                )
                .clip(shape)
                .background(pal.dockBg)
                .then(
                    if (pal.isGlass) {
                        Modifier.background(
                            Brush.verticalGradient(
                                listOf(Color.White.copy(alpha = 0.14f), Color.White.copy(alpha = 0.03f))
                            )
                        )
                    } else if (pal.isAmoled) {
                        Modifier.background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF0E1017), Color(0xFF050609))
                            )
                        )
                    } else Modifier
                )
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(listOf(pal.dockHighlight, pal.dockBorder)),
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
                        if (dragged && target != null && target != selectedNow &&
                            tabsNow[target].route != MORE_ROUTE
                        ) {
                            navigateNow(tabsNow[target].route)
                        }
                    }
                }
                .padding(5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEachIndexed { index, tab ->
                val selected = index == activeIdx
                val interaction = remember { MutableInteractionSource() }
                val pressed by interaction.collectIsPressedAsState()
                val press by animateFloatAsState(
                    targetValue = if (pressed) 0.90f else 1f,
                    animationSpec = spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium),
                    label = "pbar-press",
                )
                val tint by animateColorAsState(
                    targetValue = if (selected) pal.accentStart
                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                    animationSpec = tween(200),
                    label = "pbar-tint",
                )
                val pillAlpha by animateFloatAsState(
                    targetValue = if (selected) 1f else 0f,
                    animationSpec = tween(220),
                    label = "pbar-pill",
                )
                val dotAlpha by animateFloatAsState(
                    targetValue = if (selected) 1f else 0f,
                    animationSpec = tween(200),
                    label = "pbar-dot",
                )

                // Equal widths. No cell ever grows: a nav bar is a set of
                // peers, and an active item that swells to twice the size of
                // its neighbours reads as a button, not a tab.
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .graphicsLayer {
                            scaleX = press
                            scaleY = press
                        }
                        .padding(horizontal = 1.5.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (pal.isLight) Color.Black.copy(alpha = 0.055f * pillAlpha)
                            else Color.White.copy(alpha = 0.075f * pillAlpha)
                        )
                        .clickable(
                            interactionSource = interaction,
                            indication = null,
                        ) {
                            if (tab.route == MORE_ROUTE) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                moreOpen = true
                            } else if (index != selectedIndex) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onNavigate(tab.route)
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            tab.icon,
                            contentDescription = tr(tab.label),
                            tint = tint,
                            modifier = Modifier.size(if (expanded) 21.dp else 20.dp),
                        )
                        if (expanded && showLabels) {
                            Spacer(Modifier.height(3.dp))
                            Text(
                                tr(tab.label),
                                color = tint,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.5.sp,
                                    letterSpacing = 0.1.sp,
                                ),
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Box(
                            Modifier
                                .padding(top = 3.dp)
                                .size(width = 14.dp, height = 2.dp)
                                .clip(CircleShape)
                                .background(pal.accentStart.copy(alpha = dotAlpha))
                        )
                    }
                }
            }
        }
        if (moreOpen) {
            ModalBottomSheet(
                onDismissRequest = { moreOpen = false },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                containerColor = pal.sheetTop,
                contentColor = MaterialTheme.colorScheme.onSurface,
                scrimColor = Color.Black.copy(alpha = 0.76f),
                dragHandle = null,
                tonalElevation = 0.dp,
            ) {
                PremiumSheetSurface {
                    Column(Modifier.fillMaxWidth().padding(bottom = 14.dp)) {
                        PremiumShelfTitle(
                            title = tr("More"),
                            subtitle = tr("Everything else, one tap away"),
                            modifier = Modifier.padding(top = 6.dp, bottom = 10.dp),
                        )
                        overflow.forEach { tab ->
                            PremiumListRow(
                                title = tr(tab.label),
                                leading = { PremiumGlyphTile(icon = tab.icon) },
                                trailing = {
                                    Icon(
                                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                },
                                onClick = {
                                    moreOpen = false
                                    onNavigate(tab.route)
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}
