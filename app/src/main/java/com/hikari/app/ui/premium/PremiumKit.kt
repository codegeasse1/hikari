package com.hikari.app.ui.premium

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ─────────────────────────────────────────────────────────────────────────────
// Hikari Premium — layout tokens
//
// One spacing and radius vocabulary for every premium surface. Screens must
// not invent their own numbers: 20dp gutters, 14dp between cards, 30dp
// between sections. The scale is deliberately coarse so rhythm is visible.
// ─────────────────────────────────────────────────────────────────────────────

object PremiumSpace {
    val xxs = 2.dp
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 20.dp
    val xxl = 24.dp
    val xxxl = 32.dp

    /** Vertical gap between two shelves / page sections. */
    val section = 30.dp

    /** The page gutter used by every premium screen and shelf. */
    val gutter = 20.dp

    /** Gap between two poster cards inside a row. */
    val cardGap = 14.dp

    /** Minimum tap target for an icon-only control. */
    val touch = 44.dp
}

object PremiumRadius {
    val tile = 18.dp
    val card = 24.dp
    val panel = 28.dp
    val sheet = 32.dp
    val pill = 50.dp
}

object PremiumType {
    /** Page display title — editorial serif. */
    val display = 30.sp
    /** Editorial section title — editorial serif. */
    val section = 20.sp
    /** Poster title under a card. */
    val posterTitle = 13.sp
    /** Small meta line (year · type · runtime). */
    val meta = 10.5.sp
    /** Uppercase eyebrow above a title. */
    val eyebrow = 10.sp
    /** Numeric emphasis. */
    val stat = 28.sp
}

/** The one display face of the premium system: system serif for titles only,
 *  so structure reads as editorial rather than generated. */
val PremiumDisplayFamily = androidx.compose.ui.text.font.FontFamily.Serif

// ─────────────────────────────────────────────────────────────────────────────
// Surfaces
// ─────────────────────────────────────────────────────────────────────────────

/**
 * The premium panel: sculpted gradient body, 1dp specular rim, 24dp radius and
 * an optional accent lift. Thin wrapper over [PremiumBentoCard] so there is
 * exactly one card implementation in the app.
 */
@Composable
fun PremiumSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(PremiumRadius.card),
    highlighted: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    PremiumBentoCard(
        modifier = modifier,
        shape = shape,
        highlighted = highlighted,
        onClick = onClick,
        content = content,
    )
}

/**
 * Bottom sheet body. Rounded top corners, sheet gradient, a grabber and the
 * user's theme — used by every premium sheet so they all close the same way.
 */
@Composable
fun PremiumSheetSurface(
    modifier: Modifier = Modifier,
    showGrabber: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val pal = rememberPremiumPalette()
    val shape = RoundedCornerShape(topStart = PremiumRadius.sheet, topEnd = PremiumRadius.sheet)
    Column(
        modifier
            .fillMaxWidth()
            .shadow(
                elevation = 28.dp,
                shape = shape,
                clip = false,
                ambientColor = Color.Black.copy(alpha = 0.45f),
                spotColor = Color.Black.copy(alpha = 0.55f),
            )
            .clip(shape)
            .background(pal.sheetBrush)
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(listOf(pal.rimTop, Color.Transparent)),
                shape = shape,
            )
    ) {
        if (showGrabber) {
            Box(
                Modifier
                    .padding(top = 10.dp)
                    .align(Alignment.CenterHorizontally)
                    .width(38.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(pal.divider)
            )
        }
        content()
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Section header
// ─────────────────────────────────────────────────────────────────────────────

/**
 * The single section header used by every premium shelf.
 *
 * One accent tick, one serif title, a quiet count and one trailing action.
 * Replaces the two competing header implementations that shipped before
 * (chevron pill vs bare text).
 */
@Composable
fun PremiumShelfTitle(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    count: Int? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val pal = rememberPremiumPalette()
    Row(
        modifier
            .fillMaxWidth()
            .padding(start = PremiumSpace.gutter, end = PremiumSpace.lg, bottom = PremiumSpace.md),
        verticalAlignment = Alignment.Bottom,
    ) {
        Column(Modifier.weight(1f)) {
            if (!subtitle.isNullOrBlank()) {
                Text(
                    subtitle.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = PremiumType.eyebrow,
                        letterSpacing = 1.5.sp,
                    ),
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(3.dp))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(width = 14.dp, height = 3.dp)
                        .clip(RoundedCornerShape(PremiumRadius.pill))
                        .background(pal.accentStart)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = PremiumDisplayFamily,
                        fontSize = PremiumType.section,
                        letterSpacing = (-0.2).sp,
                    ),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (count != null && count > 0) {
                    Spacer(Modifier.width(PremiumSpace.sm))
                    Text(
                        count.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(PremiumSpace.sm))
            trailing()
        }
    }
}

/** Ghost "Show all" pill: accent text, hairline rim, chevron. One per section. */
@Composable
fun PremiumShowAll(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pal = rememberPremiumPalette()
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
        label = "showall-press",
    )
    Row(
        modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(PremiumRadius.pill))
            .background(pal.pillBg)
            .border(0.8.dp, pal.pillBorder, RoundedCornerShape(PremiumRadius.pill))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(start = 12.dp, end = 7.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = pal.accentStart,
            maxLines = 1,
        )
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = pal.accentStart,
            modifier = Modifier.size(15.dp),
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Chips and badges
// ─────────────────────────────────────────────────────────────────────────────

/**
 * The one chip in the system. Selected = filled accent capsule; unselected =
 * tonal surface with a hairline rim. Same grammar for filters, genres, tabs
 * and category pickers — the app used to have five different selected states.
 */
@Composable
fun PremiumChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    compact: Boolean = false,
) {
    val pal = rememberPremiumPalette()
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
        label = "chip-press",
    )
    val bg by animateColorAsState(
        targetValue = if (selected) pal.accentStart.copy(alpha = 0.17f) else pal.pillBg,
        animationSpec = tween(180),
        label = "chip-bg",
    )
    val border by animateColorAsState(
        targetValue = if (selected) pal.accentStart.copy(alpha = 0.55f) else pal.pillBorder,
        animationSpec = tween(180),
        label = "chip-border",
    )
    val fg by animateColorAsState(
        targetValue = if (selected) pal.accentStart else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(180),
        label = "chip-fg",
    )
    val shape = RoundedCornerShape(PremiumRadius.pill)
    Row(
        modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(bg)
            .border(0.9.dp, border, shape)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(
                horizontal = if (compact) 10.dp else 14.dp,
                vertical = if (compact) 5.dp else 8.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(
            label,
            style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Tiny numeric/label tag (counts, quality, language). Never a button. */
@Composable
fun PremiumBadge(
    text: String,
    modifier: Modifier = Modifier,
    tint: Color? = null,
) {
    val pal = rememberPremiumPalette()
    val c = tint ?: pal.accentStart
    Box(
        modifier
            .clip(RoundedCornerShape(PremiumRadius.pill))
            .background(c.copy(alpha = 0.16f))
            .border(0.8.dp, c.copy(alpha = 0.34f), RoundedCornerShape(PremiumRadius.pill))
            .padding(horizontal = 8.dp, vertical = 2.dp),
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = c,
            maxLines = 1,
        )
    }
}

/** Quality / type tag drawn on artwork: solid dark capsule, high contrast. */
@Composable
fun PremiumArtBadge(
    text: String,
    modifier: Modifier = Modifier,
    accent: Boolean = false,
) {
    val pal = rememberPremiumPalette()
    val shape = RoundedCornerShape(7.dp)
    Box(
        modifier
            .clip(shape)
            .background(
                if (accent) pal.accentStart.copy(alpha = 0.92f)
                else Color.Black.copy(alpha = 0.62f)
            )
            .border(
                0.7.dp,
                if (accent) Color.White.copy(alpha = 0.30f) else Color.White.copy(alpha = 0.18f),
                shape,
            )
            .padding(horizontal = 7.dp, vertical = 3.dp),
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.3.sp,
            color = if (accent) pal.onAccent else Color.White,
            maxLines = 1,
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Metadata
// ─────────────────────────────────────────────────────────────────────────────

/**
 * Two-line metadata block that replaces the six stacked grey lines the old
 * detail page rendered. Line 1 is the emphasis row (year · runtime · cert),
 * line 2 absorbs everything else, dot-separated.
 */
@Composable
fun PremiumMetaBlock(
    headline: String?,
    secondary: String?,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            if (!headline.isNullOrBlank()) {
                Text(
                    headline,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (!secondary.isNullOrBlank()) {
                Spacer(Modifier.height(3.dp))
                Text(
                    secondary,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(PremiumSpace.md))
            trailing()
        }
    }
}

/** JetBrains-style key/value line used on detail pages and settings. */
@Composable
fun PremiumKeyValue(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(104.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.width(PremiumSpace.sm))
        Text(
            value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Rows
// ─────────────────────────────────────────────────────────────────────────────

/**
 * The standard premium list row: leading tile, two-line label, trailing slot.
 * Used by Manga engines, extensions, library lists and most settings pages so
 * they stop being three different row heights.
 */
@Composable
fun PremiumListRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    highlighted: Boolean = false,
    minHeight: Dp = 68.dp,
) {
    val pal = rememberPremiumPalette()
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressedBg by animateColorAsState(
        targetValue = if (pressed) pal.accentStart.copy(alpha = 0.07f) else Color.Transparent,
        animationSpec = tween(120),
        label = "row-press",
    )
    val shape = RoundedCornerShape(PremiumRadius.tile)
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = minHeight)
            .clip(shape)
            .background(if (highlighted) pal.accentStart.copy(alpha = 0.10f) else pressedBg)
            .then(
                if (highlighted) Modifier.border(1.dp, pal.accentRim, shape) else Modifier
            )
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interaction,
                        indication = null,
                        onClick = onClick,
                    )
                } else Modifier
            )
            .padding(horizontal = PremiumSpace.md, vertical = PremiumSpace.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leading != null) {
            leading()
            Spacer(Modifier.width(PremiumSpace.md))
        }
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(PremiumSpace.sm))
            trailing()
        }
    }
}

/** Rounded-square glyph tile that heads a list row. */
@Composable
fun PremiumGlyphTile(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    accent: Boolean = false,
) {
    val pal = rememberPremiumPalette()
    val shape = RoundedCornerShape(size * 0.30f)
    Box(
        modifier
            .size(size)
            .clip(shape)
            .background(
                if (accent) SolidColor(pal.accentStart.copy(alpha = 0.16f)) else pal.cardBrush
            )
            .border(
                0.9.dp,
                if (accent) pal.accentRim else pal.pillBorder,
                shape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = if (accent) pal.accentStart else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(size * 0.46f),
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Search
// ─────────────────────────────────────────────────────────────────────────────

/**
 * Premium search field: one pill, accent focus ring, inline leading icon and
 * an optional trailing action slot. Focus state animates the rim only, never
 * the layout.
 */
@Composable
fun PremiumSearchBar(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
    onSubmit: (() -> Unit)? = null,
) {
    val pal = rememberPremiumPalette()
    val shape = RoundedCornerShape(PremiumRadius.pill)
    val focused = remember { androidx.compose.runtime.mutableStateOf(false) }
    val rim by animateColorAsState(
        targetValue = if (focused.value) pal.accentStart.copy(alpha = 0.30f) else pal.pillBorder,
        animationSpec = tween(200),
        label = "search-rim",
    )
    Row(
        modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(shape)
            .background(pal.cardBrush)
            .border(1.dp, rim, shape)
            .padding(horizontal = PremiumSpace.lg),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            Icons.Filled.Search,
            contentDescription = null,
            tint = if (focused.value) pal.accentStart else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(19.dp),
        )
        Spacer(Modifier.width(PremiumSpace.md))
        Box(Modifier.weight(1f)) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = LocalTextStyle.current.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 15.sp,
                ),
                cursorBrush = SolidColor(pal.accentStart),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSubmit?.invoke() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { focused.value = it.isFocused },
                decorationBox = { inner ->
                    if (value.isEmpty()) {
                        Text(
                            placeholder,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    inner()
                },
            )
        }
        if (trailing != null) {
            Spacer(Modifier.width(PremiumSpace.sm))
            trailing()
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Misc
// ─────────────────────────────────────────────────────────────────────────────

/** Stat tile used by Home / Stats: big number, quiet label. */
@Composable
fun PremiumStatTile(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
) {
    val pal = rememberPremiumPalette()
    PremiumSurface(modifier = modifier) {
        Column(Modifier.padding(PremiumSpace.lg)) {
            if (icon != null) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = pal.accentStart,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.height(PremiumSpace.sm))
            }
            Text(
                value,
                style = MaterialTheme.typography.titleLarge.copy(fontSize = PremiumType.stat),
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Hairline divider that respects the theme's rim colour. */
@Composable
fun PremiumDivider(modifier: Modifier = Modifier) {
    val pal = rememberPremiumPalette()
    Box(
        modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(pal.divider)
    )
}

/**
 * Bottom scrim for artwork, so titles and badges always read regardless of
 * how bright the poster is. Drawn as a gradient, not a solid band.
 */
@Composable
fun PremiumArtScrim(
    modifier: Modifier = Modifier,
    strength: Float = 0.92f,
) {
    Box(
        modifier.fillMaxSize().background(
            Brush.verticalGradient(
                0.45f to Color.Transparent,
                0.74f to Color.Black.copy(alpha = 0.28f * strength),
                1f to Color.Black.copy(alpha = 0.82f * strength),
            )
        )
    )
}

/** Circular/rounded icon button with the system's press spring. */
@Composable
fun PremiumIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = PremiumSpace.touch,
    highlighted: Boolean = false,
    tint: Color? = null,
) = PremiumIconPill(
    icon = icon,
    contentDescription = contentDescription,
    onClick = onClick,
    modifier = modifier,
    size = size,
    highlighted = highlighted,
    tint = tint,
)

// ─────────────────────────────────────────────────────────────────────────────
// Editorial page system
//
// The premium app is laid out like a printed page: a small uppercase eyebrow,
// a serif display line, a hairline rule, then content. Nothing is centred. The
// accent is a 14dp tick, not a wash. These four primitives are what every
// rebuilt screen composes from.
// ─────────────────────────────────────────────────────────────────────────────

/** Small uppercase label that sits above a title. */
@Composable
fun PremiumEyebrow(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    Text(
        text.uppercase(),
        modifier = modifier,
        style = MaterialTheme.typography.labelSmall.copy(
            fontSize = PremiumType.eyebrow,
            letterSpacing = 1.6.sp,
        ),
        fontWeight = FontWeight.SemiBold,
        color = color.copy(alpha = 0.82f),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

/** Large editorial title (system serif). */
@Composable
fun PremiumDisplayTitle(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onBackground,
    maxLines: Int = 2,
) {
    Text(
        text,
        modifier = modifier,
        style = MaterialTheme.typography.headlineMedium.copy(
            fontFamily = PremiumDisplayFamily,
            fontSize = PremiumType.display,
            lineHeight = (PremiumType.display.value * 1.08f).sp,
            letterSpacing = (-0.6).sp,
        ),
        fontWeight = FontWeight.Bold,
        color = color,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
    )
}

/**
 * Top-of-page header: eyebrow, one serif display line, optional trailing slot
 * and a hairline rule. Deliberately has no card and no background, so it reads
 * as a masthead rather than a toolbar.
 */
@Composable
fun PremiumPageHeader(
    title: String,
    modifier: Modifier = Modifier,
    eyebrow: String? = null,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    horizontalPadding: Dp = PremiumSpace.gutter,
) {
    val pal = rememberPremiumPalette()
    Column(
        modifier
            .fillMaxWidth()
            .padding(start = horizontalPadding, end = horizontalPadding, top = PremiumSpace.lg, bottom = PremiumSpace.md)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                if (!eyebrow.isNullOrBlank()) {
                    PremiumEyebrow(eyebrow)
                    Spacer(Modifier.height(4.dp))
                }
                PremiumDisplayTitle(title)
                if (!subtitle.isNullOrBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (trailing != null) {
                Spacer(Modifier.width(PremiumSpace.md))
                trailing()
            }
        }
        Spacer(Modifier.height(PremiumSpace.lg))
        Box(
            Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(pal.divider)
        )
    }
}

/**
 * The premium empty state: left-aligned, no card, one thin-ringed glyph and at
 * most two actions. Context comes from [icon], [eyebrow] and [title] — three
 * screens must never share this text.
 */
@Composable
fun PremiumEmptyState(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Filled.Movie,
    eyebrow: String? = null,
    detail: String? = null,
    actionLabel: String? = null,
    action: (() -> Unit)? = null,
    action2Label: String? = null,
    action2: (() -> Unit)? = null,
) {
    val pal = rememberPremiumPalette()
    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = PremiumSpace.gutter, vertical = 40.dp),
        horizontalAlignment = Alignment.Start,
    ) {
        Box(
            Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(PremiumRadius.tile))
                .background(pal.cardBrush)
                .border(1.dp, pal.rimBrush, RoundedCornerShape(PremiumRadius.tile)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp),
            )
        }
        Spacer(Modifier.height(PremiumSpace.xxl))
        if (!eyebrow.isNullOrBlank()) {
            PremiumEyebrow(eyebrow)
            Spacer(Modifier.height(6.dp))
        }
        PremiumDisplayTitle(title, maxLines = 3)
        Spacer(Modifier.height(PremiumSpace.sm))
        Text(
            subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 4,
            overflow = TextOverflow.Ellipsis,
        )
        if (!detail.isNullOrBlank()) {
            Spacer(Modifier.height(PremiumSpace.sm))
            Text(
                detail,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (actionLabel != null && action != null) {
            Spacer(Modifier.height(PremiumSpace.xxl))
            Row(verticalAlignment = Alignment.CenterVertically) {
                PremiumActionPill(
                    label = actionLabel,
                    onClick = action,
                    primary = true,
                    contentPadding = PaddingValues(horizontal = 22.dp, vertical = 12.dp),
                )
                if (action2Label != null && action2 != null) {
                    Spacer(Modifier.width(PremiumSpace.sm))
                    PremiumActionPill(
                        label = action2Label,
                        onClick = action2,
                        primary = false,
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                    )
                }
            }
        }
    }
}

/** Skeleton block used by premium loading states. */
@Composable
fun PremiumSkeleton(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(PremiumRadius.tile),
    shimmer: Boolean = true,
) {
    val pal = rememberPremiumPalette()
    Box(
        modifier
            .clip(shape)
            .background(pal.cardBrush)
            .then(if (shimmer) Modifier.premiumShimmer() else Modifier)
    )
}
