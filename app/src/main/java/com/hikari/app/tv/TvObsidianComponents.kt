package com.hikari.app.tv

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Reusable Obsidian Glass structural TV components shared across ALL 5 TV redesign
 * batches (Extensions/Repos/Clone/Scraper, Settings & sub-folders, Detail/Episodes,
 * Search/Catalog/Library/Calendar/Profiles, and Player overlays).
 */

@Composable
fun TvObsidianGlassPanel(
    modifier: Modifier = Modifier,
    corner: Dp = TvObsidian.CornerPanel,
    strong: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(corner)
    Column(
        modifier = modifier
            .clip(shape)
            .background(
                if (strong) TvObsidian.SurfaceGlassStrong else TvObsidian.SurfaceGlass
            )
            .border(
                width = 1.dp,
                color = if (strong) TvObsidian.GlassEdgeStrong else TvObsidian.GlassEdge,
                shape = shape,
            )
            .padding(contentPadding),
        content = content,
    )
}

@Composable
fun TvObsidianBannerHeader(
    eyebrow: String,
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    stats: List<Pair<String, String>> = emptyList(),
    actions: @Composable RowScope.() -> Unit = {},
) {
    val shape = RoundedCornerShape(TvObsidian.CornerPanel)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        Color(0xFF0F1926),
                        TvObsidian.SurfaceCard,
                        Color(0xFF0B1018),
                    )
                )
            )
            .border(1.dp, TvObsidian.GlassEdgeStrong, shape)
            .padding(horizontal = 24.dp, vertical = 18.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 18.dp, height = 3.dp)
                            .clip(RoundedCornerShape(99.dp))
                            .background(TvObsidian.Accent)
                    )
                    Text(
                        text = eyebrow.uppercase(),
                        color = TvObsidian.AccentGlow,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.4.sp,
                        maxLines = 1,
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = title,
                    color = TvObsidian.TextPrimary,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!subtitle.isNullOrBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = subtitle,
                        color = TvObsidian.TextSecondary,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (stats.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        stats.forEach { (label, value) ->
                            TvObsidianStatBadge(label = label, value = value)
                        }
                    }
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                content = actions,
            )
        }
    }
}

@Composable
fun TvObsidianStatBadge(
    label: String,
    value: String,
    accent: Color = TvObsidian.Accent,
) {
    val shape = RoundedCornerShape(999.dp)
    Row(
        modifier = Modifier
            .clip(shape)
            .background(TvObsidian.SurfaceHigh)
            .border(1.dp, accent.copy(alpha = 0.35f), shape)
            .padding(horizontal = 12.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = value,
            color = accent,
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
        )
        Text(
            text = label,
            color = TvObsidian.TextSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
        )
    }
}

@Composable
fun TvObsidianTag(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = TvObsidian.Accent,
) {
    val shape = RoundedCornerShape(8.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(color.copy(alpha = 0.16f))
            .border(1.dp, color.copy(alpha = 0.42f), shape)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = color,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun TvObsidianSectionLabel(
    title: String,
    count: Int? = null,
    modifier: Modifier = Modifier,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 14.dp, bottom = 8.dp, start = 4.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(width = 3.5.dp, height = 16.dp)
                .clip(RoundedCornerShape(99.dp))
                .background(TvObsidian.Accent)
        )
        Text(
            text = title.uppercase(),
            color = TvObsidian.TextSecondary,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 1.2.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        if (count != null) {
            TvObsidianTag(text = count.toString(), color = TvObsidian.AccentGlow)
        }
        Spacer(Modifier.weight(1f))
        trailing()
    }
}

@Composable
fun TvObsidianRailItem(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    badge: String? = null,
    selected: Boolean = false,
    accent: Color = TvObsidian.Accent,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (focused) 1.03f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "railScale",
    )
    val bgColor by animateColorAsState(
        targetValue = when {
            focused -> accent.copy(alpha = 0.22f)
            selected -> accent.copy(alpha = 0.14f)
            else -> TvObsidian.SurfaceElevated.copy(alpha = 0.65f)
        },
        label = "railBg",
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            focused -> TvObsidian.AccentGlow
            selected -> accent.copy(alpha = 0.55f)
            else -> TvObsidian.GlassEdge
        },
        label = "railBorder",
    )
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .onFocusChanged { focused = it.hasFocus }
            .clip(shape)
            .background(bgColor)
            .border(if (focused) 2.dp else 1.dp, borderColor, shape)
            .clickable(onClick = onClick)
            .tvPress(previewPass = true, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (selected || focused) {
            Box(
                modifier = Modifier
                    .width(3.5.dp)
                    .height(26.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(if (focused) TvObsidian.AccentGlow else accent)
            )
            Spacer(Modifier.width(9.dp))
        }
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(
                    if (selected || focused) accent.copy(alpha = 0.22f)
                    else TvObsidian.SurfaceHigh
                )
                .border(
                    1.dp,
                    if (selected || focused) accent.copy(alpha = 0.45f) else TvObsidian.GlassEdge,
                    RoundedCornerShape(11.dp),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected || focused) TvObsidian.AccentGlow else TvObsidian.TextSecondary,
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = if (focused || selected) TvObsidian.TextPrimary else TvObsidian.TextSecondary,
                fontSize = 14.sp,
                fontWeight = if (focused || selected) FontWeight.Bold else FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    color = TvObsidian.TextMuted,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (!badge.isNullOrBlank()) {
            TvObsidianTag(text = badge, color = if (selected || focused) TvObsidian.AccentGlow else accent)
            Spacer(Modifier.width(6.dp))
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = if (focused || selected) TvObsidian.AccentGlow else TvObsidian.TextMuted,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
fun TvObsidianToggleCard(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (focused) 1.02f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "toggleScale",
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 3.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "thumbOffset",
    )
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (enabled) 1f else 0.5f
            }
            .onFocusChanged { focused = it.hasFocus }
            .clip(shape)
            .background(
                when {
                    focused -> TvObsidian.SurfaceHigh
                    checked -> Color(0xFF0E1B28)
                    else -> TvObsidian.SurfaceElevated
                }
            )
            .border(
                width = if (focused) 2.dp else 1.dp,
                color = when {
                    focused -> TvObsidian.AccentGlow
                    checked -> TvObsidian.Accent.copy(alpha = 0.42f)
                    else -> TvObsidian.GlassEdge
                },
                shape = shape,
            )
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .tvPress(previewPass = true, onClick = { if (enabled) onCheckedChange(!checked) })
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(if (checked) TvObsidian.AccentSoft else TvObsidian.SurfaceHigh)
                    .border(
                        1.dp,
                        if (checked) TvObsidian.Accent.copy(alpha = 0.4f) else TvObsidian.GlassEdge,
                        RoundedCornerShape(11.dp),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (checked) TvObsidian.AccentGlow else TvObsidian.TextSecondary,
                    modifier = Modifier.size(19.dp),
                )
            }
            Spacer(Modifier.width(14.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = TvObsidian.TextPrimary,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = TvObsidian.TextSecondary,
                    fontSize = 12.sp,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.width(14.dp))
        // Custom high-contrast TV Obsidian pill switch
        Box(
            modifier = Modifier
                .width(48.dp)
                .height(27.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(if (checked) TvObsidian.Accent else Color(0xFF273142))
                .border(
                    1.dp,
                    if (checked) TvObsidian.AccentGlow else TvObsidian.GlassEdgeStrong,
                    RoundedCornerShape(999.dp),
                ),
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                modifier = Modifier
                    .padding(start = thumbOffset)
                    .size(21.dp)
                    .clip(CircleShape)
                    .background(if (checked) TvObsidian.OnAccent else TvObsidian.TextPrimary)
            )
        }
    }
}

@Composable
fun TvObsidianSliderCard(
    title: String,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    steps: Int = 0,
    onValueChangeFinished: (() -> Unit)? = null,
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .onFocusChanged { focused = it.hasFocus }
            .clip(shape)
            .background(if (focused) TvObsidian.SurfaceHigh else TvObsidian.SurfaceElevated)
            .border(
                width = if (focused) 2.dp else 1.dp,
                color = if (focused) TvObsidian.AccentGlow else TvObsidian.GlassEdge,
                shape = shape,
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = TvObsidian.TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        color = TvObsidian.TextMuted,
                        fontSize = 11.5.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            TvObsidianTag(text = valueLabel, color = TvObsidian.AccentGlow)
        }
        Spacer(Modifier.height(6.dp))
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps,
            onValueChangeFinished = onValueChangeFinished,
            colors = SliderDefaults.colors(
                thumbColor = TvObsidian.AccentGlow,
                activeTrackColor = TvObsidian.Accent,
                inactiveTrackColor = Color(0xFF273142),
            ),
        )
    }
}

@Composable
fun TvObsidianActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    primary: Boolean = false,
    destructive: Boolean = false,
) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (focused) 1.045f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "btnScale",
    )
    val bg = when {
        destructive && focused -> TvObsidian.Error
        destructive -> TvObsidian.Error.copy(alpha = 0.16f)
        primary && focused -> TvObsidian.AccentGlow
        primary -> TvObsidian.Accent
        focused -> TvObsidian.SurfaceHigh
        else -> TvObsidian.SurfaceGlass
    }
    val fg = when {
        destructive && focused -> TvObsidian.OnAccent
        destructive -> TvObsidian.Error
        primary -> TvObsidian.OnAccent
        else -> TvObsidian.TextPrimary
    }
    val borderColor = when {
        destructive -> TvObsidian.Error.copy(alpha = if (focused) 1f else 0.45f)
        primary -> TvObsidian.AccentGlow.copy(alpha = if (focused) 1f else 0.65f)
        focused -> TvObsidian.AccentGlow
        else -> TvObsidian.GlassEdgeStrong
    }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = bg,
        border = BorderStroke(if (focused) 2.dp else 1.dp, borderColor),
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .onFocusChanged { focused = it.hasFocus }
            .tvPress(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
            }
            Text(
                text = text,
                color = fg,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun TvObsidianProgressStrip(
    progress: Float?,
    modifier: Modifier = Modifier,
    height: Dp = 4.dp,
    color: Color = TvObsidian.Accent,
) {
    val shape = RoundedCornerShape(999.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(shape)
            .background(Color(0xFF1E2736)),
    ) {
        val frac = (progress ?: 0.35f).coerceIn(0.05f, 1f)
        Box(
            modifier = Modifier
                .fillMaxWidth(frac)
                .fillMaxHeight()
                .clip(shape)
                .background(
                    Brush.horizontalGradient(
                        listOf(color, TvObsidian.AccentGlow)
                    )
                )
        )
    }
}

@Composable
fun TvObsidianEmptyCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    TvObsidianGlassPanel(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 28.dp, vertical = 36.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(TvObsidian.AccentSoft)
                    .border(1.dp, TvObsidian.Accent.copy(alpha = 0.4f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = TvObsidian.AccentGlow,
                    modifier = Modifier.size(28.dp),
                )
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = title,
                color = TvObsidian.TextPrimary,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = subtitle,
                color = TvObsidian.TextSecondary,
                style = MaterialTheme.typography.bodyMedium,
            )
            if (!actionLabel.isNullOrBlank() && onAction != null) {
                Spacer(Modifier.height(18.dp))
                TvObsidianActionButton(text = actionLabel, onClick = onAction, primary = true)
            }
        }
    }
}

/**
 * Brand-new Obsidian Glass TV media card for Search Results, Discovery Browse,
 * and Catalog grids (distinct structural layout with floating metadata pills,
 * gradient scrim, provider tag, and spring cyan focus halo).
 */
@Composable
fun TvObsidianMediaCard(
    title: String,
    artModel: Any?,
    modifier: Modifier = Modifier,
    wide: Boolean = false,
    rating: Double? = null,
    year: Int? = null,
    badgeLabel: String? = null,
    subtitle: String? = null,
    onClick: () -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (focused) 1.045f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "mediaCardScale",
    )
    val glow by animateFloatAsState(
        targetValue = if (focused) 1f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "mediaCardGlow",
    )
    val shape = RoundedCornerShape(18.dp)
    val aspect = if (wide) 16f / 9f else 2f / 3f

    Column(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .onFocusChanged { focused = it.hasFocus }
            .clickable(onClick = onClick)
            .tvPress(previewPass = true, onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(aspect)
                .clip(shape)
                .background(TvObsidian.SurfaceCard)
                .border(
                    width = 4.dp,
                    color = TvObsidian.AccentGlow.copy(alpha = 0.24f * glow),
                    shape = shape,
                )
                .border(
                    width = if (focused) 2.2.dp else 1.dp,
                    color = if (focused) TvObsidian.Accent else TvObsidian.GlassEdgeStrong,
                    shape = shape,
                ),
        ) {
            if (artModel != null) {
                com.hikari.app.ui.components.PosterImage(
                    model = artModel,
                    contentDescription = title,
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                    alignment = if (wide) com.hikari.app.ui.Artwork.CINEMA_ALIGNMENT else Alignment.Center,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            // Bottom cinematic scrim for clean badge/text contrast
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(if (wide) 0.56f else 0.42f)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Transparent,
                            1f to Color(0xE607090D),
                        )
                    )
            )
            // Top-left rating badge
            if (rating != null && rating > 0.0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xCC07090D))
                        .border(1.dp, TvObsidian.GlassEdgeStrong, RoundedCornerShape(8.dp))
                        .padding(horizontal = 7.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = "★ " + String.format(java.util.Locale.US, "%.1f", rating),
                        color = Color(0xFFFBBF24),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                    )
                }
            }
            // Top-right year or type pill
            val topRight = badgeLabel?.takeIf { it.isNotBlank() } ?: year?.toString()
            if (!topRight.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (focused) TvObsidian.Accent else Color(0xCC0E121A))
                        .border(
                            1.dp,
                            if (focused) TvObsidian.AccentGlow else TvObsidian.GlassEdge,
                            RoundedCornerShape(8.dp),
                        )
                        .padding(horizontal = 7.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = topRight,
                        color = if (focused) TvObsidian.OnAccent else TvObsidian.TextPrimary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
            }
            // Inside-bottom title for wide cinema cards
            if (wide) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    Text(
                        text = title,
                        color = TvObsidian.TextPrimary,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            color = if (focused) TvObsidian.AccentGlow else TvObsidian.TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
        // Clean metadata shelf beneath portrait poster cards
        if (!wide) {
            Spacer(Modifier.height(7.dp))
            Text(
                text = title,
                color = if (focused) TvObsidian.AccentGlow else TvObsidian.TextPrimary,
                fontSize = 13.sp,
                fontWeight = if (focused) FontWeight.ExtraBold else FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 2.dp),
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    color = TvObsidian.TextMuted,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 2.dp, vertical = 1.dp),
                )
            }
        }
    }
}

/**
 * Horizontal frosted Obsidian Glass segmented capsule tab switcher for TV
 * (Catalog Popular/Latest, Calendar Anime/Movies/Series, Search views).
 */
@Composable
fun TvObsidianSegmentedTabs(
    labels: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val capsule = RoundedCornerShape(999.dp)
    Row(
        modifier = modifier
            .clip(capsule)
            .background(TvObsidian.SurfaceNavCapsule)
            .border(1.dp, TvObsidian.GlassEdgeStrong, capsule)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        labels.forEachIndexed { idx, label ->
            val selected = idx == selectedIndex
            var focused by remember { mutableStateOf(false) }
            val shape = RoundedCornerShape(999.dp)
            Box(
                modifier = Modifier
                    .onFocusChanged { focused = it.hasFocus }
                    .clip(shape)
                    .background(
                        when {
                            focused -> TvObsidian.AccentGlow
                            selected -> TvObsidian.Accent
                            else -> Color.Transparent
                        }
                    )
                    .border(
                        1.dp,
                        if (focused) Color.White.copy(alpha = 0.7f) else Color.Transparent,
                        shape,
                    )
                    .clickable { onSelect(idx) }
                    .tvPress(onClick = { onSelect(idx) })
                    .padding(horizontal = 18.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    color = if (selected || focused) TvObsidian.OnAccent else TvObsidian.TextSecondary,
                    fontSize = 13.sp,
                    fontWeight = if (selected || focused) FontWeight.ExtraBold else FontWeight.SemiBold,
                    maxLines = 1,
                )
            }
        }
    }
}

