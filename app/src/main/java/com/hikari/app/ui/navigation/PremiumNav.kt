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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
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
    if (dockCfg.studioHubEnabled) {
        val orderedTabs = remember(dockCfg.navTabOrder) {
            val byRoute = BottomTabs.associateBy { it.route }
            buildList {
                for (r in dockCfg.navTabOrder) byRoute[r]?.let { add(it) }
                for (t in BottomTabs) if (none { it.route == t.route }) add(t)
            }
        }
        val effectiveHidden = hidden + dockCfg.navHiddenTabs
        val tabs = orderedTabs.filter { it.route !in effectiveHidden }.ifEmpty { orderedTabs }
        StudioCustomNavBar(
            tabs = tabs,
            currentRoute = currentRoute,
            preset = dockCfg.navBarPreset,
            dockCfg = dockCfg,
            expanded = expanded,
            showLabels = showLabels,
            onNavigate = onNavigate,
            modifier = modifier,
        )
        return
    }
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

/**
 * Seven genuinely distinct, original Navigation Bar UIs shared by both Normal
 * and Premium navigation shells when Studio Hub is enabled:
 * - [NavBarStylePreset.HIKARI]: Balanced floating dock + slim active bar
 * - [NavBarStylePreset.AURA_GLASS]: Sliding translucent prism glass lens
 * - [NavBarStylePreset.DYNAMIC_CAPSULE]: Active tab expands horizontally with label
 * - [NavBarStylePreset.EDGE_DOCK]: Full-width bottom tray with top glowing notch
 * - [NavBarStylePreset.ORBIT_ORB]: Slim pill with raised floating circular orb
 * - [NavBarStylePreset.AURORA_CREST]: Bezier wave crest curving softly behind active tab
 * - [NavBarStylePreset.SPLIT_DOCK]: Main tabs pill + detached trailing action pod
 */
@Composable
internal fun StudioCustomNavBar(
    tabs: List<BottomTab>,
    currentRoute: String?,
    preset: com.hikari.app.customization.NavBarStylePreset,
    dockCfg: com.hikari.app.customization.HikariCustomConfig,
    expanded: Boolean,
    showLabels: Boolean,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pal = rememberPremiumPalette()
    val isExpressive = com.hikari.app.ui.theme.isExpressiveUi()
    val haptic = LocalHapticFeedback.current
    val accent = MaterialTheme.colorScheme.primary
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val activeInk = if (isExpressive) MaterialTheme.colorScheme.onPrimaryContainer else com.hikari.app.ui.theme.inkOn(accent)
    val selectedIndex = tabs.indexOfFirst { it.route == currentRoute }.coerceAtLeast(0)
    var hoverIdx by remember { mutableStateOf<Int?>(null) }
    val activeIndex = hoverIdx ?: selectedIndex
    val tabsNow by rememberUpdatedState(tabs)
    val selectedNow by rememberUpdatedState(selectedIndex)
    val navigateNow by rememberUpdatedState(onNavigate)
    val isCompact = dockCfg.navCompactMode || !expanded
    val scale = dockCfg.navBarScale.coerceIn(0.8f, 1.2f)
    val effAlpha = (dockCfg.navOpacityPercent / 100f).coerceIn(0.35f, 1f).let {
        if (dockCfg.navTranslucent) (it * 0.88f).coerceIn(0.40f, 0.96f) else 0.98f
    }
    val baseBg = when {
        isExpressive -> MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.97f)
        dockCfg.pureBlackSurfaces -> Color.Black.copy(alpha = effAlpha)
        else -> pal.dockBg.copy(alpha = effAlpha)
    }
    val itemShape = com.hikari.app.customization.navFrameShapeOf(dockCfg.navIconFrameShape)
    val showFrame = dockCfg.navIconFrameShape != com.hikari.app.customization.NavIconFrameShape.NONE
    val effectivePreset = when {
        dockCfg.dockChromeStyle == com.hikari.app.customization.DockChromeStyle.CLASSIC_RAIL &&
            preset == com.hikari.app.customization.NavBarStylePreset.HIKARI ->
            com.hikari.app.customization.NavBarStylePreset.EDGE_DOCK
        isExpressive && preset == com.hikari.app.customization.NavBarStylePreset.HIKARI ->
            com.hikari.app.customization.NavBarStylePreset.DYNAMIC_CAPSULE
        else -> preset
    }
    val bottomMargin = if (effectivePreset == com.hikari.app.customization.NavBarStylePreset.EDGE_DOCK) 0.dp
        else dockCfg.navBottomMarginDp.coerceIn(0, 36).dp
    // Only Expand Capsule keeps its wide labeled capsule open when expanded;
    // all bars collapse compact on scroll-down (!expanded) and expand smoothly on scroll-up.
    val showText = showLabels && !isCompact
    val barHeight by animateDpAsState(
        targetValue = ((if (isCompact) 44f else 60f) * scale.coerceIn(0.84f, 1.16f)).dp,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
        label = "studioBarH",
    )
    val compactHPad by animateDpAsState(
        targetValue = when {
            effectivePreset == com.hikari.app.customization.NavBarStylePreset.EDGE_DOCK -> 0.dp
            isCompact -> 32.dp
            effectivePreset == com.hikari.app.customization.NavBarStylePreset.AURORA_CREST -> 8.dp
            else -> 12.dp
        },
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
        label = "studioBarPad",
    )
    val iconSize by animateDpAsState(
        targetValue = if (isCompact) 18.dp else 21.dp,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
        label = "studioIconSz",
    )

    fun Modifier.navSlide(): Modifier = this.pointerInput(tabs.size) {
        val slop = viewConfiguration.touchSlop
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            val count = tabsNow.size.coerceAtLeast(1)
            val slotPx = (size.width / count.toFloat()).coerceAtLeast(1f)
            var dragged = false
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                if (!change.pressed) break
                if (!dragged && (change.position - down.position).getDistance() > slop) dragged = true
                if (dragged) {
                    val idx = (change.position.x / slotPx).toInt().coerceIn(0, count - 1)
                    if (hoverIdx != idx) {
                        hoverIdx = idx
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                }
            }
            val target = hoverIdx
            hoverIdx = null
            if (dragged && target != null && target != selectedNow) {
                navigateNow(tabsNow[target].route)
            }
        }
    }

    fun tapTab(route: String) {
        if (route != currentRoute) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onNavigate(route)
        }
    }

    when (effectivePreset) {
        // 1. Floating Dock — clean equal-width pill with crisp bottom active dash
        com.hikari.app.customization.NavBarStylePreset.HIKARI -> {
            val pillShape = RoundedCornerShape(if (isExpressive) 30.dp else 28.dp)
            val expCapsule = MaterialTheme.colorScheme.primaryContainer
            val expInk = MaterialTheme.colorScheme.onPrimaryContainer
            Box(
                modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = compactHPad, vertical = bottomMargin),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    Modifier
                        .fillMaxWidth(scale.coerceAtMost(1f))
                        .height(barHeight)
                        .shadow(if (pal.isAmoled || isExpressive) 4.dp else 12.dp, pillShape, clip = false, spotColor = accent.copy(alpha = 0.14f))
                        .clip(pillShape)
                        .background(baseBg)
                        .then(
                            if (isExpressive) Modifier
                            else Modifier.border(0.9.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.18f), Color.White.copy(alpha = 0.04f))), pillShape)
                        )
                        .navSlide()
                        .padding(horizontal = 6.dp, vertical = if (isExpressive) 5.dp else 0.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    tabs.forEachIndexed { idx, tab ->
                        val selected = idx == activeIndex
                        val tint by animateColorAsState(
                            if (selected) (if (isExpressive) expInk else accent) else muted,
                            tween(180),
                            label = "hkTint",
                        )
                        val activeBg = when {
                            selected && isExpressive -> expCapsule
                            selected && showFrame -> accent.copy(alpha = 0.14f)
                            else -> Color.Transparent
                        }
                        val slotShape = if (isExpressive) RoundedCornerShape(50) else itemShape
                        Column(
                            Modifier.weight(1f).fillMaxHeight().clip(slotShape)
                                .background(activeBg)
                                .clickable(interactionSource = remember(tab.route) { MutableInteractionSource() }, indication = null) { tapTab(tab.route) },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Icon(tab.icon, tr(tab.label), tint = tint, modifier = Modifier.size(iconSize))
                            if (showText) {
                                Text(tr(tab.label), fontSize = 9.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Clip, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, color = tint, modifier = Modifier.padding(top = 1.dp))
                            }
                            if (!isExpressive) {
                                Spacer(Modifier.height(if (showText) 2.dp else 3.dp))
                                Box(
                                    Modifier.width(if (selected) 16.dp else 0.dp).height(2.5.dp)
                                        .clip(RoundedCornerShape(50)).background(if (selected) accent else Color.Transparent),
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. Prism Lens — sliding translucent glass lens behind active icon
        com.hikari.app.customization.NavBarStylePreset.AURA_GLASS -> {
            val pillShape = RoundedCornerShape(30.dp)
            val lensPos by animateFloatAsState(
                targetValue = activeIndex.toFloat(),
                animationSpec = spring(dampingRatio = 0.68f, stiffness = 360f),
                label = "prismIdx",
            )
            Box(
                modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = compactHPad, vertical = bottomMargin),
                contentAlignment = Alignment.Center,
            ) {
                BoxWithConstraints(
                    Modifier
                        .fillMaxWidth(scale.coerceAtMost(1f))
                        .height(barHeight)
                        .shadow(14.dp, pillShape, clip = false, spotColor = accent.copy(alpha = 0.22f))
                        .clip(pillShape)
                        .background(Brush.verticalGradient(listOf(baseBg.copy(alpha = (effAlpha + 0.06f).coerceAtMost(0.98f)), baseBg)))
                        .then(
                            if (isExpressive) Modifier
                            else Modifier.border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.28f), accent.copy(alpha = 0.16f))), pillShape)
                        )
                        .navSlide()
                        .padding(5.dp),
                ) {
                    val count = tabs.size.coerceAtLeast(1)
                    val slotW = maxWidth / count
                    val density = LocalDensity.current
                    val slotPx = with(density) { slotW.toPx() }
                    Box(
                        Modifier
                            .offset { IntOffset((lensPos * slotPx).roundToInt(), 0) }
                            .width(slotW)
                            .fillMaxHeight()
                            .clip(if (showFrame) itemShape else RoundedCornerShape(24.dp))
                            .background(
                                if (isExpressive) Brush.verticalGradient(listOf(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.primaryContainer))
                                else Brush.verticalGradient(listOf(accent.copy(alpha = 0.34f), accent.copy(alpha = 0.14f)))
                            )
                            .then(
                                if (isExpressive) Modifier
                                else Modifier.border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.42f), accent.copy(alpha = 0.25f))), if (showFrame) itemShape else RoundedCornerShape(24.dp))
                            ),
                    )
                    Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                        tabs.forEachIndexed { idx, tab ->
                            val selected = idx == activeIndex
                            val tint by animateColorAsState(if (selected) (if (isExpressive) activeInk else Color.White) else muted, tween(180), label = "prismTint")
                            Column(
                                Modifier.weight(1f).fillMaxHeight()
                                    .clickable(interactionSource = remember(tab.route) { MutableInteractionSource() }, indication = null) { tapTab(tab.route) },
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Icon(tab.icon, tr(tab.label), tint = tint, modifier = Modifier.size(if (selected) iconSize + 1.dp else iconSize - 1.dp))
                                if (showText) {
                                    Text(tr(tab.label), fontSize = 8.5.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Clip, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal, color = tint)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Expand Capsule — active tab expands to show FULL label when Show Text is ON,
        // and stays a compact icon-only pill when Show Text is OFF.
        com.hikari.app.customization.NavBarStylePreset.DYNAMIC_CAPSULE -> {
            val pillShape = RoundedCornerShape(32.dp)
            val isLightExpr = isExpressive && MaterialTheme.colorScheme.background.luminance() > 0.5f
            val capsuleBg = if (isExpressive) {
                if (isLightExpr) MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.98f)
                else MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.97f)
            } else baseBg
            val showActiveLabel = showText || (isExpressive && !isCompact)
            Box(
                modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = if (isCompact) 24.dp else 12.dp, vertical = bottomMargin),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    Modifier
                        .fillMaxWidth(scale.coerceAtMost(1f))
                        .height(if (isExpressive) 62.dp else barHeight)
                        .shadow(
                            elevation = if (isExpressive) (if (isLightExpr) 10.dp else 8.dp) else 14.dp,
                            shape = pillShape,
                            clip = false,
                            spotColor = if (isExpressive) Color.Black.copy(alpha = 0.22f) else accent.copy(alpha = 0.18f),
                        )
                        .clip(pillShape)
                        .background(capsuleBg)
                        .then(
                            if (isExpressive) Modifier
                            else Modifier.border(0.9.dp, Color.White.copy(alpha = 0.14f), pillShape)
                        )
                        .navSlide()
                        .padding(horizontal = if (isCompact) 4.dp else 6.dp, vertical = if (isCompact) 4.dp else 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    tabs.forEachIndexed { idx, tab ->
                        val selected = idx == activeIndex
                        val fullLabel = tr(tab.label)
                        val capsuleWeight = when {
                            !selected || isCompact -> 1f
                            !showActiveLabel -> 1.55f
                            else -> (2.0f + fullLabel.length * 0.26f).coerceIn(2.8f, 4.4f)
                        }
                        val w by animateFloatAsState(
                            targetValue = capsuleWeight,
                            animationSpec = spring(dampingRatio = 0.72f, stiffness = 380f),
                            label = "capW",
                        )
                        Box(
                            Modifier.weight(w).fillMaxHeight()
                                .clip(RoundedCornerShape(50))
                                .background(if (selected) (if (isExpressive) MaterialTheme.colorScheme.primaryContainer else accent) else Color.Transparent)
                                .clickable(interactionSource = remember(tab.route) { MutableInteractionSource() }, indication = null) { tapTab(tab.route) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = if (selected && showActiveLabel) 8.dp else 2.dp),
                            ) {
                                Icon(
                                    tab.icon,
                                    fullLabel,
                                    tint = if (selected) activeInk else muted,
                                    modifier = Modifier.size(if (tabs.size >= 8) (iconSize - 2.dp).coerceAtLeast(16.dp) else iconSize),
                                )
                                AnimatedVisibility(
                                    visible = selected && showActiveLabel,
                                    enter = fadeIn(tween(180)) + expandHorizontally(),
                                    exit = fadeOut(tween(80)) + shrinkHorizontally(),
                                ) {
                                    Text(
                                        fullLabel,
                                        color = activeInk,
                                        fontSize = if (tabs.size >= 8) 10.sp else 11.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Visible,
                                        modifier = Modifier.padding(start = 5.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Notch Tray — full-width bottom rail with glowing top notch bar
        com.hikari.app.customization.NavBarStylePreset.EDGE_DOCK -> {
            val notchPos by animateFloatAsState(
                targetValue = activeIndex.toFloat(),
                animationSpec = spring(dampingRatio = 0.74f, stiffness = 420f),
                label = "notchIdx",
            )
            Column(
                modifier.fillMaxWidth().background(baseBg).windowInsetsPadding(WindowInsets.navigationBars),
            ) {
                BoxWithConstraints(Modifier.fillMaxWidth().height(3.dp)) {
                    val count = tabs.size.coerceAtLeast(1)
                    val slotW = maxWidth / count
                    val notchW = (slotW * 0.56f).coerceIn(22.dp, 54.dp)
                    val density = LocalDensity.current
                    val slotPx = with(density) { slotW.toPx() }
                    val offsetPx = with(density) { ((slotW - notchW) / 2f).toPx() }
                    Box(Modifier.fillMaxSize().background(if (isExpressive) MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f) else Color.White.copy(alpha = 0.08f)))
                    Box(
                        Modifier
                            .offset { IntOffset((notchPos * slotPx + offsetPx).roundToInt(), 0) }
                            .width(notchW)
                            .height(3.dp)
                            .clip(RoundedCornerShape(bottomStart = 4.dp, bottomEnd = 4.dp))
                            .background(Brush.horizontalGradient(listOf(accent.copy(alpha = 0.7f), accent, accent.copy(alpha = 0.7f)))),
                    )
                }
                Row(
                    Modifier.fillMaxWidth().height(barHeight).navSlide().padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    tabs.forEachIndexed { idx, tab ->
                        val selected = idx == activeIndex
                        val tint by animateColorAsState(if (selected) accent else muted, tween(160), label = "edgeTint")
                        Column(
                            Modifier.weight(1f).fillMaxHeight()
                                .background(
                                    if (selected) Brush.verticalGradient(listOf(accent.copy(alpha = 0.14f), Color.Transparent))
                                    else Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent)),
                                )
                                .clickable(interactionSource = remember(tab.route) { MutableInteractionSource() }, indication = null) { tapTab(tab.route) },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Icon(tab.icon, tr(tab.label), tint = tint, modifier = Modifier.size(iconSize))
                            if (showText) {
                                Text(tr(tab.label), fontSize = 9.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Clip, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, color = tint, modifier = Modifier.padding(top = 2.dp))
                            }
                        }
                    }
                }
            }
        }

        // 5. Orbit Orb — slim pill dock with elevated floating circular orb for active tab
        com.hikari.app.customization.NavBarStylePreset.ORBIT_ORB -> {
            val pillShape = RoundedCornerShape(24.dp)
            val orbPos by animateFloatAsState(
                targetValue = activeIndex.toFloat(),
                animationSpec = spring(dampingRatio = 0.62f, stiffness = 340f),
                label = "orbIdx",
            )
            val orbSize by animateDpAsState(if (isCompact) 38.dp else 48.dp, spring(dampingRatio = 0.72f, stiffness = 360f), label = "orbSz")
            val slimHeight = (barHeight - 4.dp).coerceAtLeast(42.dp)
            Box(
                modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = compactHPad, vertical = bottomMargin),
                contentAlignment = Alignment.BottomCenter,
            ) {
                BoxWithConstraints(
                    Modifier.fillMaxWidth(scale.coerceAtMost(1f)).height(slimHeight + if (isCompact) 12.dp else 18.dp).navSlide(),
                ) {
                    val count = tabs.size.coerceAtLeast(1)
                    val slotW = maxWidth / count
                    val density = LocalDensity.current
                    val slotPx = with(density) { slotW.toPx() }
                    val orbCenterOff = with(density) { ((slotW - orbSize) / 2f).toPx() }
                    Box(
                        Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(slimHeight)
                            .shadow(if (isExpressive) 6.dp else 12.dp, pillShape, clip = false, spotColor = accent.copy(alpha = 0.16f))
                            .clip(pillShape)
                            .background(baseBg)
                            .then(
                                if (isExpressive) Modifier
                                else Modifier.border(0.9.dp, Color.White.copy(alpha = 0.16f), pillShape)
                            ),
                    )
                    val activeTab = tabs.getOrNull(activeIndex)
                    if (activeTab != null) {
                        Box(
                            Modifier
                                .offset { IntOffset((orbPos * slotPx + orbCenterOff).roundToInt(), 0) }
                                .size(orbSize)
                                .shadow(14.dp, CircleShape, clip = false, spotColor = accent.copy(alpha = 0.55f))
                                .clip(CircleShape)
                                .background(
                                    if (isExpressive) Brush.verticalGradient(listOf(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.primaryContainer))
                                    else Brush.verticalGradient(listOf(accent, accent.copy(alpha = 0.85f)))
                                )
                                .border(2.5.dp, if (!isExpressive && dockCfg.pureBlackSurfaces) Color.Black else MaterialTheme.colorScheme.background, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(activeTab.icon, tr(activeTab.label), tint = activeInk, modifier = Modifier.size(iconSize))
                        }
                    }
                    Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(slimHeight), verticalAlignment = Alignment.CenterVertically) {
                        tabs.forEachIndexed { idx, tab ->
                            val selected = idx == activeIndex
                            Column(
                                Modifier.weight(1f).fillMaxHeight()
                                    .clickable(interactionSource = remember(tab.route) { MutableInteractionSource() }, indication = null) { tapTab(tab.route) },
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = if (selected && showText) Arrangement.Bottom else Arrangement.Center,
                            ) {
                                if (!selected) {
                                    Icon(tab.icon, tr(tab.label), tint = muted, modifier = Modifier.size(iconSize - 1.dp))
                                }
                                if (showText) {
                                    Text(
                                        tr(tab.label),
                                        fontSize = 8.5.sp,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Clip,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) accent else muted,
                                        modifier = Modifier.padding(top = if (selected) 0.dp else 1.dp, bottom = if (selected) 5.dp else 0.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 6. Aurora Crest — custom Canvas Bezier wave curving smoothly behind active tab
        com.hikari.app.customization.NavBarStylePreset.AURORA_CREST -> {
            val wavePos by animateFloatAsState(
                targetValue = activeIndex.toFloat(),
                animationSpec = spring(dampingRatio = 0.7f, stiffness = 320f),
                label = "waveIdx",
            )
            val crestH by animateDpAsState(if (isCompact) 9.dp else 14.dp, spring(dampingRatio = 0.72f, stiffness = 360f), label = "crestH")
            Box(
                modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = compactHPad, vertical = bottomMargin),
                contentAlignment = Alignment.BottomCenter,
            ) {
                Box(Modifier.fillMaxWidth(scale.coerceAtMost(1f)).height(barHeight + crestH).navSlide()) {
                    Canvas(Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        val topY = crestH.toPx()
                        val count = tabs.size.coerceAtLeast(1)
                        val slotW = w / count
                        val cx = (wavePos + 0.5f) * slotW
                        val spread = (slotW * 0.85f).coerceIn(48f, 110f)
                        val corner = 24.dp.toPx()
                        val path = Path().apply {
                            moveTo(0f, topY + corner)
                            quadraticTo(0f, topY, corner, topY)
                            val leftStart = (cx - spread).coerceAtLeast(corner)
                            val rightEnd = (cx + spread).coerceAtMost(w - corner)
                            lineTo(leftStart, topY)
                            cubicTo(cx - spread * 0.45f, topY, cx - spread * 0.35f, 2f, cx, 2f)
                            cubicTo(cx + spread * 0.35f, 2f, cx + spread * 0.45f, topY, rightEnd, topY)
                            lineTo(w - corner, topY)
                            quadraticTo(w, topY, w, topY + corner)
                            lineTo(w, h - corner)
                            quadraticTo(w, h, w - corner, h)
                            lineTo(corner, h)
                            quadraticTo(0f, h, 0f, h - corner)
                            close()
                        }
                        drawPath(path, color = baseBg)
                        drawPath(
                            path,
                            brush = Brush.horizontalGradient(
                                if (isExpressive) listOf(Color.Transparent, accent.copy(alpha = 0.55f), Color.Transparent)
                                else listOf(Color.White.copy(alpha = 0.08f), accent.copy(alpha = 0.72f), Color.White.copy(alpha = 0.08f)),
                                startX = (cx - spread).coerceAtLeast(0f),
                                endX = (cx + spread).coerceAtMost(w),
                            ),
                            style = Stroke(width = 1.6.dp.toPx()),
                        )
                        drawCircle(color = accent, radius = 3.2.dp.toPx(), center = Offset(cx, 7.dp.toPx()))
                    }
                    Row(
                        Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(barHeight).padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        tabs.forEachIndexed { idx, tab ->
                            val selected = idx == activeIndex
                            val lift by animateDpAsState(if (selected) (if (isCompact) (-3).dp else (-6).dp) else 0.dp, spring(dampingRatio = 0.6f, stiffness = 380f), label = "waveLift")
                            val tint by animateColorAsState(if (selected) accent else muted, tween(180), label = "waveTint")
                            Column(
                                Modifier.weight(1f).fillMaxHeight().offset(y = lift)
                                    .clickable(interactionSource = remember(tab.route) { MutableInteractionSource() }, indication = null) { tapTab(tab.route) },
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Icon(tab.icon, tr(tab.label), tint = tint, modifier = Modifier.size(if (selected) iconSize + 2.dp else iconSize - 1.dp))
                                if (showText) {
                                    Text(tr(tab.label), fontSize = 8.5.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Clip, fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium, color = tint, modifier = Modifier.padding(top = 1.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // 7. Split Dual Pill — main tabs in left pill + trailing tab in detached circular pod
        com.hikari.app.customization.NavBarStylePreset.SPLIT_DOCK -> {
            val mainTabs = if (tabs.size >= 3) tabs.dropLast(1) else tabs
            val trailingTab = if (tabs.size >= 3) tabs.last() else null
            val pillShape = RoundedCornerShape(30.dp)
            val activeRoute = tabs.getOrNull(activeIndex)?.route ?: currentRoute
            Box(
                modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = compactHPad, vertical = bottomMargin),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    Modifier.fillMaxWidth(scale.coerceAtMost(1f)).height(barHeight).navSlide(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (isCompact) 6.dp else 10.dp),
                ) {
                    Row(
                        Modifier.weight(1f).fillMaxHeight()
                            .shadow(if (isExpressive) 6.dp else 12.dp, pillShape, clip = false, spotColor = accent.copy(alpha = 0.14f))
                            .clip(pillShape)
                            .background(baseBg)
                            .then(
                                if (isExpressive) Modifier
                                else Modifier.border(0.9.dp, Color.White.copy(alpha = 0.16f), pillShape)
                            )
                            .padding(horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        mainTabs.forEach { tab ->
                            val selected = tab.route == activeRoute
                            val tint by animateColorAsState(if (selected) activeInk else muted, tween(180), label = "splitTint")
                            Column(
                                Modifier.weight(1f).fillMaxHeight().padding(vertical = if (isCompact) 4.dp else 6.dp)
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(if (selected) (if (isExpressive) MaterialTheme.colorScheme.primaryContainer else accent) else Color.Transparent)
                                    .clickable(interactionSource = remember(tab.route) { MutableInteractionSource() }, indication = null) { tapTab(tab.route) },
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Icon(tab.icon, tr(tab.label), tint = tint, modifier = Modifier.size(iconSize - 1.dp))
                                if (showText) {
                                    Text(tr(tab.label), fontSize = 8.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Clip, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, color = tint)
                                }
                            }
                        }
                    }
                    if (trailingTab != null) {
                        val trailSelected = trailingTab.route == activeRoute
                        Box(
                            Modifier.size(barHeight)
                                .shadow(if (isExpressive) 6.dp else 12.dp, CircleShape, clip = false, spotColor = accent.copy(alpha = 0.22f))
                                .clip(CircleShape)
                                .background(if (trailSelected) (if (isExpressive) MaterialTheme.colorScheme.primaryContainer else accent) else baseBg)
                                .then(
                                    if (isExpressive) Modifier
                                    else Modifier.border(1.dp, if (trailSelected) accent else Color.White.copy(alpha = 0.22f), CircleShape)
                                )
                                .clickable(interactionSource = remember(trailingTab.route) { MutableInteractionSource() }, indication = null) { tapTab(trailingTab.route) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(trailingTab.icon, tr(trailingTab.label), tint = if (trailSelected) activeInk else accent, modifier = Modifier.size(iconSize + 1.dp))
                        }
                    }
                }
            }
        }
    }
}
