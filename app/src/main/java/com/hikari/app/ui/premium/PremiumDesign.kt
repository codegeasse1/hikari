package com.hikari.app.ui.premium

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hikari.app.ui.theme.HikariAccent
import com.hikari.app.ui.theme.HikariThemeMode
import com.hikari.app.ui.theme.LocalAccent
import com.hikari.app.ui.theme.LocalThemeMode
import com.hikari.app.ui.theme.inkOn
import kotlin.math.roundToInt

/**
 * Shared design tokens for Premium UI that automatically adapt to the user's
 * selected theme (AMOLED true black vs Glass frosted vs Dark obsidian vs Light porcelain).
 */
/** Spectrum's own fixed role palette — independent of the chosen accent. */
private val SPECTRUM_ROLES = listOf(
    Color(0xFFFF6B6B), // coral
    Color(0xFFB98CFF), // violet
    Color(0xFF2FE0B0), // teal
    Color(0xFFF5C569), // amber
    Color(0xFF3BB2FF), // sky
    Color(0xFFFF7BC5), // pink
    Color(0xFF7BE86B), // green
    Color(0xFFFFB056), // orange
)

@Immutable
data class PremiumPalette(
    val mode: HikariThemeMode,
    val accent: HikariAccent,
    val isAmoled: Boolean,
    val isGlass: Boolean,
    val isLight: Boolean,
    val canvas: Color,
    val cardTop: Color,
    val cardBottom: Color,
    val cardElevatedTop: Color,
    val cardElevatedBottom: Color,
    val rimTop: Color,
    val rimBottom: Color,
    val accentRim: Color,
    val pillBg: Color,
    val pillBorder: Color,
    val dockBg: Color,
    val dockBorder: Color,
    val dockHighlight: Color,
    val sheetTop: Color,
    val sheetBottom: Color,
    val divider: Color,
    val accentStart: Color,
    val accentEnd: Color,
    val onAccent: Color,
    val isSpectrum: Boolean = accent == HikariAccent.SPECTRUM,
    val accentSecondary: Color = accentStart,
    val accentTertiary: Color = accentEnd,
    val accentHighlight: Color = accentEnd,
) {
    /** Stable role colour for a section/title. Solid accents keep their single
     *  colour; Spectrum distributes its four curated hues by seed, so the same
     *  screen always gets the same colour (never random). */
    fun roleFor(seed: String): Color {
        if (!isSpectrum) return accentStart
        // Spectrum is its own designed palette, NOT a re-tint of whatever
        // accent swatch is selected. These are fixed, contrast-checked hues;
        // the accent only owns the primary CTA / active item.
        val roles = SPECTRUM_ROLES
        val i = (seed.hashCode() and Int.MAX_VALUE) % roles.size
        return roles[i]
    }

    val accentBrush: Brush
        get() = Brush.horizontalGradient(listOf(accentStart, accentEnd))

    val cardBrush: Brush
        get() = Brush.verticalGradient(listOf(cardTop, cardBottom))

    val elevatedBrush: Brush
        get() = Brush.verticalGradient(listOf(cardElevatedTop, cardElevatedBottom))

    val sheetBrush: Brush
        get() = Brush.verticalGradient(listOf(sheetTop, sheetBottom))

    val rimBrush: Brush
        get() = Brush.verticalGradient(listOf(rimTop, rimBottom))
}

@Composable
fun rememberPremiumPalette(): PremiumPalette {
    val mode = LocalThemeMode.current
    val accent = LocalAccent.current
    val cs = MaterialTheme.colorScheme
    val studioCfg = com.hikari.app.customization.HikariCustomStore.config.collectAsState().value
    return remember(mode, accent, cs.primary, cs.background, studioCfg.paletteSource, studioCfg.customAccentHex, studioCfg.tonalHarmony, studioCfg.oledPitchBlack, studioCfg.pureBlackSurfaces) {
        val useCustom = studioCfg.paletteSource == com.hikari.app.customization.PaletteSourceMode.CUSTOM_HEX ||
            studioCfg.tonalHarmony != com.hikari.app.customization.TonalHarmonyMode.BALANCED
        val start = if (useCustom || mode.isExpressive) cs.primary else if (mode.isLight) accent.light else accent.start
        val end = if (useCustom || mode.isExpressive) lerp(cs.primary, if (mode.isLight) Color.Black else cs.secondary, 0.20f) else if (mode.isLight) lerp(accent.light, accent.end, 0.35f) else accent.end
        val onAcc = if (useCustom || mode.isExpressive) cs.onPrimary else if (mode.isLight) Color.White else inkOn(start)
        val rawPal = when (mode) {
            HikariThemeMode.EXPRESSIVE_LIGHT -> PremiumPalette(
                mode = mode,
                accent = accent,
                isAmoled = false,
                isGlass = false,
                isLight = true,
                canvas = cs.background,
                cardTop = cs.surfaceContainerLow,
                cardBottom = cs.surfaceContainerLow,
                cardElevatedTop = cs.surfaceContainer,
                cardElevatedBottom = cs.surfaceContainer,
                rimTop = Color.Transparent,
                rimBottom = Color.Transparent,
                accentRim = cs.primary.copy(alpha = 0.28f),
                pillBg = cs.surfaceContainer,
                pillBorder = Color.Transparent,
                dockBg = cs.surfaceContainer.copy(alpha = 0.96f),
                dockBorder = Color.Transparent,
                dockHighlight = Color.Transparent,
                sheetTop = cs.surfaceContainerLow,
                sheetBottom = cs.background,
                divider = cs.outlineVariant.copy(alpha = 0.35f),
                accentStart = cs.primary,
                accentEnd = cs.secondary,
                onAccent = cs.onPrimary,
                accentSecondary = cs.secondary,
                accentTertiary = cs.tertiary,
                accentHighlight = cs.primaryContainer,
            )
            HikariThemeMode.EXPRESSIVE_DARK -> PremiumPalette(
                mode = mode,
                accent = accent,
                isAmoled = false,
                isGlass = false,
                isLight = false,
                canvas = cs.background,
                cardTop = cs.surfaceContainerLow,
                cardBottom = cs.surfaceContainerLow,
                cardElevatedTop = cs.surfaceContainer,
                cardElevatedBottom = cs.surfaceContainer,
                rimTop = Color.Transparent,
                rimBottom = Color.Transparent,
                accentRim = cs.primary.copy(alpha = 0.32f),
                pillBg = cs.surfaceContainer,
                pillBorder = Color.Transparent,
                dockBg = cs.surfaceContainer.copy(alpha = 0.96f),
                dockBorder = Color.Transparent,
                dockHighlight = Color.Transparent,
                sheetTop = cs.surfaceContainerLow,
                sheetBottom = cs.background,
                divider = cs.outlineVariant.copy(alpha = 0.35f),
                accentStart = cs.primary,
                accentEnd = cs.secondary,
                onAccent = cs.onPrimary,
                accentSecondary = cs.secondary,
                accentTertiary = cs.tertiary,
                accentHighlight = cs.primaryContainer,
            )
            HikariThemeMode.AMOLED -> PremiumPalette(
                mode = mode,
                accent = accent,
                isAmoled = true,
                isGlass = false,
                isLight = false,
                canvas = Color.Black,
                cardTop = Color(0xFF0C0D12),
                cardBottom = Color(0xFF06070A),
                cardElevatedTop = Color(0xFF13151E),
                cardElevatedBottom = Color(0xFF0A0B10),
                rimTop = Color.White.copy(alpha = 0.22f),
                rimBottom = Color.White.copy(alpha = 0.06f),
                accentRim = start.copy(alpha = 0.42f),
                pillBg = Color(0xFF10121A),
                pillBorder = Color.White.copy(alpha = 0.12f),
                dockBg = Color(0xF507080C),
                dockBorder = Color.White.copy(alpha = 0.11f),
                dockHighlight = Color.White.copy(alpha = 0.26f),
                sheetTop = Color(0xF70C0D14),
                sheetBottom = Color(0xFA06070B),
                divider = Color.White.copy(alpha = 0.08f),
                accentStart = start,
                accentEnd = end,
                onAccent = onAcc,
                accentSecondary = accent.secondary,
                accentTertiary = accent.tertiary,
                accentHighlight = accent.highlight,
            )
            HikariThemeMode.GLASS -> PremiumPalette(
                mode = mode,
                accent = accent,
                isAmoled = false,
                isGlass = true,
                isLight = false,
                canvas = Color.Transparent,
                // Crisp midnight-sapphire frosted glass (eliminates muddy brown wash & invisible sheets)
                cardTop = Color(0xBC101830),
                cardBottom = Color(0xAC090F20),
                cardElevatedTop = Color(0xD815203E),
                cardElevatedBottom = Color(0xCA0C1327),
                rimTop = Color(0x52DCE8FF),
                rimBottom = Color(0x188FA8E0),
                accentRim = start.copy(alpha = 0.58f),
                pillBg = Color(0xBA131D3A),
                pillBorder = Color(0x32CFE0FF),
                dockBg = Color(0xEA0B1124),
                dockBorder = Color(0x2ED6E4FF),
                dockHighlight = Color(0x66E8F0FF),
                sheetTop = Color(0xF20D1429),
                sheetBottom = Color(0xF7070B18),
                divider = Color(0x1ECFE0FF),
                accentStart = start,
                accentEnd = end,
                onAccent = onAcc,
                accentSecondary = accent.secondary,
                accentTertiary = accent.tertiary,
                accentHighlight = accent.highlight,
            )
            HikariThemeMode.LIGHT -> PremiumPalette(
                mode = mode,
                accent = accent,
                isAmoled = false,
                isGlass = false,
                isLight = true,
                canvas = cs.background,
                cardTop = Color.White,
                cardBottom = Color(0xFFFAF9FD),
                cardElevatedTop = Color.White,
                cardElevatedBottom = Color(0xFFF4F3FA),
                rimTop = Color.White,
                rimBottom = Color.Black.copy(alpha = 0.07f),
                accentRim = start.copy(alpha = 0.36f),
                pillBg = Color.Black.copy(alpha = 0.05f),
                pillBorder = Color.Black.copy(alpha = 0.09f),
                dockBg = Color(0xF6FFFFFF),
                dockBorder = Color.Black.copy(alpha = 0.08f),
                dockHighlight = Color.White,
                sheetTop = Color.White,
                sheetBottom = Color(0xFFF6F5FA),
                divider = Color.Black.copy(alpha = 0.07f),
                accentStart = start,
                accentEnd = end,
                onAccent = onAcc,
                accentSecondary = accent.secondary,
                accentTertiary = accent.tertiary,
                accentHighlight = accent.highlight,
            )
            HikariThemeMode.DARK -> PremiumPalette(
                mode = mode,
                accent = accent,
                isAmoled = false,
                isGlass = false,
                isLight = false,
                canvas = cs.background,
                cardTop = Color(0xFF131621),
                cardBottom = Color(0xFF0C0E16),
                cardElevatedTop = Color(0xFF1A1E2C),
                cardElevatedBottom = Color(0xFF121520),
                rimTop = Color.White.copy(alpha = 0.28f),
                rimBottom = Color.White.copy(alpha = 0.07f),
                accentRim = start.copy(alpha = 0.45f),
                pillBg = Color.White.copy(alpha = 0.07f),
                pillBorder = Color.White.copy(alpha = 0.11f),
                dockBg = Color(0xEA0E111B),
                dockBorder = Color.White.copy(alpha = 0.11f),
                dockHighlight = Color.White.copy(alpha = 0.30f),
                sheetTop = Color(0xF5151926),
                sheetBottom = Color(0xFA0B0D14),
                divider = Color.White.copy(alpha = 0.085f),
                accentStart = start,
                accentEnd = end,
                onAccent = onAcc,
                accentSecondary = accent.secondary,
                accentTertiary = accent.tertiary,
                accentHighlight = accent.highlight,
            )
        }
        val withOled = if (studioCfg.oledPitchBlack && !mode.isLight && !mode.isExpressive) {
            rawPal.copy(isAmoled = true, canvas = Color.Black)
        } else rawPal
        if (studioCfg.pureBlackSurfaces && !mode.isLight && !mode.isExpressive) {
            withOled.copy(
                canvas = Color.Black,
                cardTop = Color.Black,
                cardBottom = Color.Black,
                cardElevatedTop = Color(0xFF050507),
                cardElevatedBottom = Color.Black,
                pillBg = Color.Black,
                dockBg = Color.Black,
                sheetTop = Color.Black,
                sheetBottom = Color.Black,
            )
        } else withOled
    }
}

/** Tactile spring press scale that observes touch press/release without intercepting clicks. */
@Composable
fun Modifier.premiumPressScale(pressedScale: Float = 0.965f): Modifier {
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
        label = "p-scale",
    )
    return this
        .pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    when {
                        event.type == PointerEventType.Press -> pressed = true
                        event.type == PointerEventType.Release ||
                            event.type == PointerEventType.Exit ||
                            event.changes.none { it.pressed } -> pressed = false
                    }
                }
            }
        }
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
}

/**
 * Flagship Bento Card: sculpted theme-aware card with specular top rim,
 * optional accent wash/highlight, and smooth entrance animation.
 */
@Composable
fun PremiumBentoCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    highlighted: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val isExpr = com.hikari.app.ui.theme.isExpressiveUi()
    val pal = rememberPremiumPalette()
    if (isExpr) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .clip(shape)
                .background(
                    if (highlighted) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceContainerLow,
                    shape,
                )
                .then(
                    if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
                ),
            content = content,
        )
        return
    }
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed && onClick != null) 0.972f else 1f,
        animationSpec = spring(dampingRatio = 0.58f, stiffness = Spring.StiffnessMedium),
        label = "bento-press",
    )
    val borderBrush = if (highlighted) {
        Brush.verticalGradient(listOf(pal.accentStart.copy(alpha = 0.65f), pal.rimBottom))
    } else {
        pal.rimBrush
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .then(
                if (pal.isLight) Modifier.shadow(6.dp, shape, clip = false)
                else if (highlighted) Modifier.shadow(
                    elevation = 16.dp,
                    shape = shape,
                    clip = false,
                    ambientColor = pal.accentStart.copy(alpha = 0.22f),
                    spotColor = pal.accentStart.copy(alpha = 0.35f),
                ) else Modifier
            )
            .clip(shape)
            .background(if (highlighted) pal.elevatedBrush else pal.cardBrush, shape)
            .border(if (highlighted) 1.4.dp else 0.8.dp, borderBrush, shape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interaction,
                        indication = androidx.compose.foundation.LocalIndication.current,
                        onClick = onClick,
                    )
                } else Modifier
            ),
        content = content,
    )
}

/**
 * Editorial section header: a numbered index, a tight title row, an optional
 * count, and a trailing action. The rule/number treatment is the new premium
 * signature — no glowing bars, no floating pills.
 */
@Composable
fun PremiumSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    /** Small, quiet label shown INLINE after the title (one-line headers). */
    caption: String? = null,
    count: Int? = null,
    index: Int? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val pal = rememberPremiumPalette()
    val isExpr = com.hikari.app.ui.theme.isExpressiveUi()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = if (isExpr) 6.dp else 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (isExpr) {
            Box(
                Modifier
                    .size(if (subtitle.isNullOrBlank()) 8.dp else 10.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
            )
            Spacer(Modifier.width(10.dp))
        } else if (index != null) {
            Text(
                text = (index + 1).toString().padStart(2, '0'),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = pal.roleFor(title).copy(alpha = 0.95f),
                modifier = Modifier.width(28.dp),
            )
            Box(
                Modifier
                    .width(1.dp)
                    .height(if (subtitle.isNullOrBlank()) 18.dp else 30.dp)
                    .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f))
            )
            Spacer(Modifier.width(10.dp))
        } else {
            Box(
                Modifier
                    .width(3.dp)
                    .height(if (subtitle.isNullOrBlank()) 18.dp else 26.dp)
                    .clip(RoundedCornerShape(50))
                    .background(pal.roleFor(title))
            )
            Spacer(Modifier.width(11.dp))
        }
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    title,
                    style = if (isExpr) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleMedium,
                    fontWeight = if (isExpr) FontWeight.ExtraBold else FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (!caption.isNullOrBlank()) {
                    Spacer(Modifier.width(7.dp))
                    Text(
                        caption,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                }
                if (count != null) {
                    Spacer(Modifier.width(8.dp))
                    if (isExpr) {
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(50))
                                .background(MaterialTheme.colorScheme.primaryContainer)
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                        ) {
                            Text(
                                count.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    } else {
                        Text(
                            count.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = pal.accentStart,
                        )
                    }
                }
            }
            if (!subtitle.isNullOrBlank()) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            trailing()
        }
    }
}

/**
 * Animated sliding-pill segmented tab bar — replaces static flat pill rows
 * with a liquid spring-driven capsule indicator.
 */
@Composable
fun PremiumSegmentedBar(
    labels: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    icons: List<ImageVector?> = emptyList(),
) {
    if (labels.isEmpty()) return
    val isExpr = com.hikari.app.ui.theme.isExpressiveUi()
    val pal = rememberPremiumPalette()
    val cs = MaterialTheme.colorScheme
    val safeIndex = selectedIndex.coerceIn(0, labels.lastIndex)
    // Spectrum: each segmented bar gets its own stable role colour instead of
    // every tab in the app being rose. Solid accents keep accentStart.
    val pillColor = if (isExpr) cs.primaryContainer else pal.roleFor(labels.joinToString("|"))
    val slideIdx by animateFloatAsState(
        targetValue = safeIndex.toFloat(),
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
        label = "seg-slide",
    )
    // A true liquid capsule, matching the provider pill and the circular
    // top-bar controls — not a rounded rectangle.
    val barShape = RoundedCornerShape(50)
    if (labels.size >= 4) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .height(46.dp)
                .clip(barShape)
                .then(
                    if (isExpr) Modifier.background(cs.surfaceContainerLow)
                    else Modifier.background(pal.cardBrush).border(1.dp, pal.rimBrush, barShape),
                )
                .padding(4.dp)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val pillShape = RoundedCornerShape(50)
            labels.forEachIndexed { idx, label ->
                val selected = idx == safeIndex
                val fg by animateColorAsState(
                    targetValue = if (selected) {
                        if (isExpr) cs.onPrimaryContainer
                        else if (pal.isSpectrum) com.hikari.app.ui.theme.inkOn(pillColor)
                        else pal.onAccent
                    } else cs.onSurfaceVariant,
                    animationSpec = tween(200),
                    label = "seg-fg-scroll",
                )
                val bg by animateColorAsState(
                    targetValue = if (selected) pillColor else Color.Transparent,
                    animationSpec = tween(200),
                    label = "seg-bg-scroll",
                )
                val icon = icons.getOrNull(idx)
                Row(
                    Modifier
                        .fillMaxHeight()
                        .clip(pillShape)
                        .background(bg)
                        .then(
                            if (selected && !isExpr) Modifier.border(0.8.dp, pillColor.copy(alpha = 0.5f), pillShape)
                            else Modifier,
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { onSelect(idx) }
                        .padding(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (icon != null) {
                        Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(
                        label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = fg,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
        return
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(46.dp)
            .clip(barShape)
            .then(
                if (isExpr) Modifier.background(cs.surfaceContainerLow)
                else Modifier.background(pal.cardBrush).border(1.dp, pal.rimBrush, barShape),
            )
            .padding(4.dp),
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val slotW = maxWidth / labels.size
            val pillShape = RoundedCornerShape(50)
            Box(
                Modifier
                    .offset {
                        IntOffset((slotW.toPx() * slideIdx).roundToInt(), 0)
                    }
                    .width(slotW)
                    .fillMaxHeight()
                    .clip(pillShape)
                    .background(pillColor)
                    .then(
                        if (!isExpr) Modifier.border(0.8.dp, pillColor.copy(alpha = 0.5f), pillShape)
                        else Modifier,
                    )
            )
            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                labels.forEachIndexed { idx, label ->
                    val selected = idx == safeIndex
                    val fg by animateColorAsState(
                        targetValue = if (selected) {
                            if (isExpr) cs.onPrimaryContainer
                            else if (pal.isSpectrum) com.hikari.app.ui.theme.inkOn(pillColor)
                            else pal.onAccent
                        } else cs.onSurfaceVariant,
                        animationSpec = tween(200),
                        label = "seg-fg",
                    )
                    val icon = icons.getOrNull(idx)
                    Row(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(pillShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) { onSelect(idx) },
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (icon != null) {
                            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                        }
                        Text(
                            label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = fg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

/** Tactile gradient/frosted action pill button. */
@Composable
fun PremiumActionPill(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    primary: Boolean = true,
    enabled: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
) {
    val isExpr = com.hikari.app.ui.theme.isExpressiveUi()
    val pal = rememberPremiumPalette()
    val shape = RoundedCornerShape(50)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
        label = "pill-press",
    )
    val alpha = if (enabled) 1f else 0.45f
    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                this.alpha = alpha
            }
            .clip(shape)
            .then(
                when {
                    isExpr && primary -> Modifier.background(MaterialTheme.colorScheme.primaryContainer)
                    isExpr -> Modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    primary -> Modifier.background(pal.accentStart)
                    else -> Modifier.background(pal.pillBg)
                }
            )
            .then(
                if (isExpr) Modifier
                else Modifier.border(
                    width = 0.8.dp,
                    color = if (primary) pal.accentEnd.copy(alpha = 0.5f) else pal.pillBorder,
                    shape = shape,
                )
            )
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
            )
            .padding(contentPadding),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (icon != null) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = when {
                        isExpr && primary -> MaterialTheme.colorScheme.onPrimaryContainer
                        isExpr -> MaterialTheme.colorScheme.onSurface
                        primary -> pal.onAccent
                        else -> MaterialTheme.colorScheme.onSurface
                    },
                    modifier = Modifier.size(17.dp),
                )
                Spacer(Modifier.width(6.dp))
            }
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = when {
                    isExpr && primary -> MaterialTheme.colorScheme.onPrimaryContainer
                    isExpr -> MaterialTheme.colorScheme.onSurface
                    primary -> pal.onAccent
                    else -> MaterialTheme.colorScheme.onSurface
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Sculpted circular/squircle icon pill button. */
@Composable
fun PremiumIconPill(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    highlighted: Boolean = false,
    tint: Color? = null,
) {
    val isExpr = com.hikari.app.ui.theme.isExpressiveUi()
    val pal = rememberPremiumPalette()
    // Full circle, like the provider pill / dock. The old 40% radius made the
    // top bar read as a row of rounded rectangles beside a pill.
    val shape = CircleShape
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium),
        label = "icon-pill-press",
    )
    val iconColor = tint ?: when {
        isExpr && highlighted -> MaterialTheme.colorScheme.onPrimaryContainer
        isExpr -> MaterialTheme.colorScheme.onSurface
        highlighted -> pal.accentStart
        else -> MaterialTheme.colorScheme.onSurface
    }
    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(
                when {
                    isExpr && highlighted -> MaterialTheme.colorScheme.primaryContainer
                    isExpr -> MaterialTheme.colorScheme.surfaceContainerLow
                    highlighted -> pal.accentStart.copy(alpha = 0.16f)
                    else -> pal.pillBg
                }
            )
            .then(
                if (isExpr) Modifier
                else Modifier.border(
                    1.dp,
                    if (highlighted) pal.accentRim else pal.pillBorder,
                    shape,
                )
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon,
            contentDescription = contentDescription,
            tint = iconColor,
            modifier = Modifier.size(size * 0.48f),
        )
    }
}

/** Sculpted top sub-page header with floating back pill, title, subtitle, and trailing slot. */
@Composable
fun PremiumSubPageHeader(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    badge: String? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
) {
    val pal = rememberPremiumPalette()
    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PremiumIconPill(
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                onClick = onBack,
                size = 42.dp,
            )
            Spacer(Modifier.width(12.dp))
            // Two-line masthead. Putting title + subtitle + badge on ONE row
            // squeezed every long header to "SkyS...", "Code...", "Network
            // a..." — the title now owns the width and the subtitle sits
            // underneath, so it truncates instead of the title.
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (!badge.isNullOrBlank()) {
                        Spacer(Modifier.width(8.dp))
                        val isExprBadge = com.hikari.app.ui.theme.isExpressiveUi()
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (isExprBadge) MaterialTheme.colorScheme.primaryContainer
                                    else pal.roleFor(title).copy(alpha = 0.15f)
                                )
                                .then(
                                    if (isExprBadge) Modifier
                                    else Modifier.border(0.8.dp, pal.accentRim, RoundedCornerShape(50))
                                )
                                .padding(horizontal = 9.dp, vertical = 3.dp),
                        ) {
                            Text(
                                badge,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isExprBadge) MaterialTheme.colorScheme.onPrimaryContainer
                                else pal.roleFor(title),
                                maxLines = 1,
                            )
                        }
                    }
                }
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (trailing != null) {
                Spacer(Modifier.width(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    content = trailing,
                )
            }
        }
    }
}

/** Breathing halo emblem for empty states or hero cards. */
@Composable
fun PremiumBreathingEmblem(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    size: Dp = 84.dp,
) {
    val isExpr = com.hikari.app.ui.theme.isExpressiveUi()
    val cs = MaterialTheme.colorScheme
    val pal = rememberPremiumPalette()
    val pulse = rememberInfiniteTransition(label = "emblem-pulse")
    val halo by pulse.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(2400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "emblem-halo",
    )
    val tile = RoundedCornerShape(size * 0.38f)
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = halo
                    scaleY = halo
                }
                .background(
                    Brush.radialGradient(
                        listOf(
                            (if (isExpr) cs.primary else pal.accentStart).copy(alpha = if (isExpr) 0.16f else 0.24f),
                            Color.Transparent,
                        )
                    ),
                    CircleShape,
                )
        )
        Box(
            Modifier
                .size(size * 0.80f)
                .clip(tile)
                .then(
                    if (isExpr) Modifier.background(cs.primaryContainer)
                    else Modifier
                        .background(pal.elevatedBrush)
                        .border(1.dp, Brush.verticalGradient(listOf(pal.accentRim, pal.rimBottom)), tile),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (isExpr) cs.onPrimaryContainer else pal.accentStart,
                modifier = Modifier.size(size * 0.38f),
            )
        }
    }
}

/** Smooth spring-eased AnimatedVisibility for expandable cards, sections, and banners. */
@Composable
fun PremiumReveal(
    visible: Boolean,
    modifier: Modifier = Modifier,
    enter: EnterTransition = fadeIn(tween(260, easing = PremiumMotion.EaseOut)) +
        expandVertically(spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow)),
    exit: ExitTransition = fadeOut(tween(180, easing = PremiumMotion.EaseInOut)) +
        shrinkVertically(spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessMedium)),
    content: @Composable () -> Unit,
) {
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = enter,
        exit = exit,
    ) {
        content()
    }
}
