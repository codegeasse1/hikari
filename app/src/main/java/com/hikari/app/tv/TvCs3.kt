package com.hikari.app.tv

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import com.hikari.app.data.RatingSource
import com.hikari.app.data.TitleRating
import com.hikari.app.ui.Artwork
import com.hikari.app.ui.ExtensionIcons
import com.hikari.app.ui.components.PosterImage

object Cs3 {

    /** Page background: Obsidian Glass deep charcoal-black. */
    val Background: Color = TvObsidian.Background

    /** Card surface: frosted Obsidian Glass card layer. */
    val SurfaceCard: Color = TvObsidian.SurfaceCard

    /** Elevated surface (dialogs, thumbs, sheets). */
    val SurfaceElevated: Color = TvObsidian.SurfaceElevated

    val TextPrimary: Color = TvObsidian.TextPrimary
    val TextMuted: Color = TvObsidian.TextSecondary

    /** Hairline divider/border on the dark surfaces. */
    val Divider: Color = TvObsidian.Divider

    /** Glass hairline for focused cards and floating bars. */
    val Edge: Color = TvObsidian.GlassEdge

    /** Modern Obsidian Glass corner language. */
    val CornerCard = TvObsidian.CornerCard
    val CornerButton = 14.dp
    val CornerPanel = TvObsidian.CornerPanel
    val CornerPill = 999.dp

    /** 2:3 posters and 16:9 stills. */
    const val PosterAspect: Float = 2f / 3f
    const val StillAspect: Float = 16f / 9f

    /** Obsidian Glass electric cyan-blue accent. */
    val Purple: Color = TvObsidian.Accent

    /** The accent on TV (Obsidian Glass electric cyan). */
    val accent: Color
        @Composable get() = TvObsidian.Accent
}

@Composable
fun Modifier.cs3Focus(corner: androidx.compose.ui.unit.Dp = Cs3.CornerCard): Modifier {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(corner)
    return this
        .onFocusChanged { focused = it.hasFocus }
        .border(
            width = 3.5.dp,
            color = if (focused) TvObsidian.AccentGlow.copy(alpha = 0.24f) else Color.Transparent,
            shape = shape,
        )
        .border(
            width = 2.dp,
            color = if (focused) TvObsidian.Accent else Color.Transparent,
            shape = shape,
        )
}

@Composable
fun Cs3BackdropArt(
    model: Any?,
    wide: Boolean,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.background(Cs3.Background)) {
        if (model != null) {
            if (wide) {
                PosterImage(
                    model = model,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.TopCenter,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                // Blurred fill: atmosphere without the crop.
                PosterImage(
                    model = model,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.TopCenter,
                    modifier = Modifier
                        .fillMaxSize()
                        .blur(22.dp, BlurredEdgeTreatment.Unbounded),
                )
                // Readability dim over the blur.
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.35f))
                )
            }
        }
        // Bottom scrim: melts the art into the page.
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.00f to Color.Transparent,
                        0.45f to Color.Transparent,
                        0.70f to Cs3.Background.copy(alpha = 0.55f),
                        0.88f to Cs3.Background.copy(alpha = 0.90f),
                        1.00f to Cs3.Background,
                    )
                )
        )
        // Left vignette: the text column's backdrop.
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.00f to Cs3.Background.copy(alpha = 0.82f),
                        0.30f to Cs3.Background.copy(alpha = 0.55f),
                        0.55f to Cs3.Background.copy(alpha = 0.18f),
                        0.75f to Color.Transparent,
                        1.00f to Color.Transparent,
                    )
                )
        )
    }
}

/** Site colour for a rating badge, the reference's branded-rating colours. */
private fun ratingSiteColor(source: RatingSource): Color = when (source) {
    RatingSource.IMDB -> Color(0xFFF5C518)
    RatingSource.TMDB -> Color(0xFF01B4E4)
    RatingSource.ANILIST -> Color(0xFF02A9FF)
    RatingSource.TOMATOMETER -> Color(0xFFFA320A)
    RatingSource.POPCORN -> Color(0xFFFFB300)
    RatingSource.METACRITIC -> Color(0xFF66CC33)
    RatingSource.LETTERBOXD -> Color(0xFF00C030)
}

private fun ratingSiteLabel(source: RatingSource): String = when (source) {
    RatingSource.IMDB -> "IMDb"
    RatingSource.TMDB -> "TMDB"
    RatingSource.ANILIST -> "AL"
    RatingSource.TOMATOMETER -> "RT"
    RatingSource.POPCORN -> "RT"
    RatingSource.METACRITIC -> "MC"
    RatingSource.LETTERBOXD -> "LB"
}

@Composable
fun Cs3RatingBadges(
    ratings: List<TitleRating>,
    cert: String?,
    onRatingClick: (TitleRating) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (ratings.isEmpty() && cert.isNullOrBlank()) return
    val ts = TvUi.scale() * TvUi.textScale()
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ratings.forEach { r ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.Black.copy(alpha = 0.55f))
                    .border(0.5.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(6.dp))
                    .clickable { onRatingClick(r) }
                    .padding(horizontal = 7.dp, vertical = 3.dp),
            ) {
                Text(
                    text = ratingSiteLabel(r.source),
                    fontSize = 11.sp * ts,
                    fontWeight = FontWeight.ExtraBold,
                    color = ratingSiteColor(r.source),
                )
                Text(
                    text = r.value,
                    fontSize = 12.sp * ts,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                )
            }
        }
        if (!cert.isNullOrBlank()) {
            Box(
                Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.Black.copy(alpha = 0.55f))
                    .border(0.5.dp, Color.White.copy(alpha = 0.30f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 7.dp, vertical = 3.dp),
            ) {
                Text(
                    text = cert,
                    fontSize = 11.sp * ts,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                )
            }
        }
    }
}

/**
 * The reference's primary action: a solid white pill with a dark label —
 * "Watch Now", "Play S2 E1", "Resume S2 E2 • 23m left". Reads across the room.
 */
@Composable
fun Cs3PlayButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Filled.PlayArrow,
) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.White,
            contentColor = Color.Black,
        ),
        shape = RoundedCornerShape(Cs3.CornerButton),
        contentPadding = PaddingValues(horizontal = 22.dp, vertical = 12.dp),
        modifier = modifier.height(48.dp),
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(label, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, maxLines = 1)
    }
}

/**
 * The reference's secondary actions: dark translucent squares with a
 * hairline — library, download, trailer. 52dp, 12dp corners.
 */
@Composable
fun Cs3SquareButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = Color.White,
    highlighted: Boolean = false,
) {
    val accent = Cs3.accent
    Surface(
        onClick = onClick,
        modifier = modifier.size(48.dp),
        shape = RoundedCornerShape(Cs3.CornerButton),
        color = if (highlighted) accent.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.12f),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (highlighted) accent.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.28f),
        ),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (highlighted) accent else tint,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

@Composable
fun Cs3SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    actions: @Composable (() -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = Cs3.TextPrimary,
            modifier = Modifier.weight(1f),
        )
        actions?.invoke()
    }
}

/** Small header action: muted text button, like the reference's right-side links. */
@Composable
fun Cs3HeaderLink(
    label: String,
    onClick: () -> Unit,
    highlighted: Boolean = false,
) {
    val accent = Cs3.accent
    Text(
        text = label,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        color = if (highlighted) accent else Cs3.TextMuted,
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
    )
}

/**
 * The reference's hero dots: a dark pill with dashes, the active one long
 * and white. D-pad safe: each dash is clickable.
 */
@Composable
fun Cs3HeroDots(
    count: Int,
    active: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (count < 2) return
    Row(
        modifier = modifier
            .background(Color.Black.copy(alpha = 0.35f), RoundedCornerShape(Cs3.CornerButton))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(count) { i ->
            val selected = i == active
            Box(
                Modifier
                    .width(if (selected) 28.dp else 10.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(
                        if (selected) Color.White
                        else Color.White.copy(alpha = 0.30f)
                    )
                    .clickable { onSelect(i) }
            )
        }
    }
}

@Composable
fun Cs3EpisodeCard(
    art: Any?,
    fallbackBlur: Any?,
    code: String,
    title: String,
    desc: String,
    duration: String?,
    dateText: String?,
    siteLabel: String?,
    rating10: Double?,
    progress: Float,
    watched: Boolean,
    hideSpoilers: Boolean,
    onPlay: () -> Unit,
    onDownload: (() -> Unit)?,
    modifier: Modifier = Modifier,
    /** Detail side-panel cards are narrow (0.37 of the hero): their text
     *  rides at 0.85 so the 19.5sp title doesn't crowd the still. */
    textScale: Float = 1f,
) {
    val ts = TvUi.scale() * textScale.coerceIn(0.5f, 1.5f) * TvUi.textScale()
    val cardShape = RoundedCornerShape(18.dp)
    // NEW STRUCTURAL LAYOUT: Split Cinema Episode Card — clean full-bleed top
    // 16:9 thumbnail stage + dedicated Obsidian metadata deck BELOW the image
    // (no cluttered synopsis piled over the artwork).
    Column(
        modifier = modifier
            .clip(cardShape)
            .background(TvObsidian.SurfaceCard)
            .border(1.dp, TvObsidian.GlassEdgeStrong, cardShape)
            .clickable(onClick = onPlay)
            .tvObsidianFocus(corner = 18.dp, scaleOnFocus = 1.04f),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(TvObsidian.SurfaceElevated),
        ) {
            if (art != null) {
                PosterImage(
                    model = art,
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    alignment = Artwork.CINEMA_ALIGNMENT,
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (hideSpoilers) Modifier.blur(14.dp) else Modifier),
                )
            } else if (fallbackBlur != null) {
                PosterImage(
                    model = fallbackBlur,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            if (hideSpoilers) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    TvObsidianTag(text = "SPOILER HIDDEN", color = TvObsidian.Warning)
                }
            }
            if (rating10 != null && rating10 > 0.0 && !hideSpoilers) {
                val siteColor = when (siteLabel) {
                    "IMDb" -> Color(0xFFF5C518)
                    "TMDB" -> Color(0xFF01B4E4)
                    "MAL" -> Color(0xFF02A9FF)
                    else -> TvObsidian.AccentGlow
                }
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xD907090D))
                        .border(1.dp, TvObsidian.GlassEdgeStrong, RoundedCornerShape(8.dp))
                        .padding(horizontal = 7.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (!siteLabel.isNullOrBlank()) {
                        Text(siteLabel, fontSize = 10.sp * ts, fontWeight = FontWeight.ExtraBold, color = siteColor)
                    }
                    Text(String.format(java.util.Locale.US, "%.1f", rating10), fontSize = 10.5.sp * ts, fontWeight = FontWeight.Bold, color = TvObsidian.TextPrimary)
                }
            }
            if (watched) {
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(TvObsidian.Accent)
                        .border(1.dp, TvObsidian.AccentGlow, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.Check, contentDescription = null, tint = TvObsidian.OnAccent, modifier = Modifier.size(15.dp))
                }
            }
            if (duration != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xD907090D))
                        .padding(horizontal = 7.dp, vertical = 2.5.dp),
                ) {
                    Text(duration, fontSize = 10.5.sp * ts, fontWeight = FontWeight.Bold, color = TvObsidian.TextPrimary)
                }
            }
            if (progress > 0f) {
                Box(
                    Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .height(4.dp)
                        .background(Color(0x6607090D)),
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth(progress.coerceIn(0f, 1f))
                            .fillMaxHeight()
                            .background(Brush.horizontalGradient(listOf(TvObsidian.Accent, TvObsidian.AccentGlow))),
                    )
                }
            }
        }
        // Dedicated Obsidian metadata deck BELOW the thumbnail
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TvObsidianTag(text = code, color = TvObsidian.Accent)
                if (dateText != null) {
                    Text(
                        text = dateText,
                        fontSize = 11.sp * ts,
                        color = TvObsidian.TextMuted,
                        maxLines = 1,
                    )
                }
            }
            Text(
                text = if (hideSpoilers) "Episode title hidden" else title,
                fontSize = 15.sp * ts,
                fontWeight = FontWeight.ExtraBold,
                color = TvObsidian.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.then(if (hideSpoilers) Modifier.blur(2.dp) else Modifier),
            )
            Text(
                text = when {
                    hideSpoilers -> "Description hidden."
                    desc.isNotBlank() -> desc
                    else -> "No description available."
                },
                fontSize = 12.sp * ts,
                lineHeight = 16.sp * ts,
                color = TvObsidian.TextSecondary,
                minLines = 2,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.then(if (hideSpoilers && desc.isNotBlank()) Modifier.blur(5.dp) else Modifier),
            )
        }
    }
}

@Composable
fun Cs3PosterCard(
    model: Any?,
    title: String,
    rating10: Double?,
    progress: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = Cs3.accent
    Column(
        modifier
            .clickable(onClick = onClick)
            .cs3Focus(Cs3.CornerCard),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(Cs3.PosterAspect)
                .clip(RoundedCornerShape(Cs3.CornerCard))
                .background(Cs3.SurfaceElevated)
                .border(0.5.dp, Cs3.Edge, RoundedCornerShape(Cs3.CornerCard)),
        ) {
            if (model != null) {
                PosterImage(
                    model = model,
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            if (rating10 != null && rating10 > 0.0) {
                Box(
                    Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.Black.copy(alpha = 0.72f))
                        .padding(horizontal = 5.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = "★ " + String.format(java.util.Locale.US, "%.1f", rating10),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFFD700),
                    )
                }
            }
            if (progress > 0f) {
                Box(
                    Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(Color.White.copy(alpha = 0.22f)),
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth(progress.coerceIn(0f, 1f))
                            .fillMaxHeight()
                            .background(accent),
                    )
                }
            }
        }
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = Cs3.TextPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            lineHeight = 16.sp,
            modifier = Modifier.padding(start = 2.dp, top = 6.dp, end = 2.dp),
        )
    }
}

/**
 * A cast/character tile: profile art with 8dp corners, name in white and the
 * character (or voice) in muted below — the reference's Cast & Crew row.
 */
@Composable
fun Cs3PersonCard(
    model: Any?,
    name: String,
    sub: String?,
    modifier: Modifier = Modifier,
) {
    Column(modifier.width(104.dp)) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(0.78f)
                .clip(RoundedCornerShape(Cs3.CornerCard))
                .background(Cs3.SurfaceElevated)
                .border(0.5.dp, Cs3.Edge, RoundedCornerShape(Cs3.CornerCard)),
        ) {
            if (model != null) {
                PosterImage(
                    model = model,
                    contentDescription = name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        Text(
            text = name,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = Cs3.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 2.dp, top = 6.dp, end = 2.dp),
        )
        if (!sub.isNullOrBlank()) {
            Text(
                text = sub,
                style = MaterialTheme.typography.labelSmall,
                color = Cs3.TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 2.dp, end = 2.dp),
            )
        }
    }
}

@Composable
fun Cs3DialogPanel(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(Cs3.CornerPanel),
        color = Cs3.SurfaceElevated,
        border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
        shadowElevation = 24.dp,
    ) {
        content()
    }
}

@Composable
fun Cs3ShelfHeader(
    title: String,
    itemCount: Int,
    scroll: LazyListState? = null,
    onViewAll: (() -> Unit)? = null,
    leadingExtra: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = Cs3.TextPrimary,
            modifier = Modifier.weight(1f, fill = false),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.width(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (leadingExtra != null) {
                leadingExtra()
                Spacer(modifier = Modifier.width(8.dp))
            }
            if (onViewAll != null) {
                Surface(
                    onClick = onViewAll,
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                ) {
                    Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                        Text(
                            "View All",
                            color = Cs3.accent,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
            if (scroll != null) {
                Spacer(modifier = Modifier.width(8.dp))
                Cs3Chevron(
                    enabled = scroll.canScrollBackward,
                    onClick = {
                        scope.launch {
                            val target = (scroll.firstVisibleItemIndex - 4).coerceAtLeast(0)
                            scroll.animateScrollToItem(target)
                        }
                    },
                    icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Cs3Chevron(
                    enabled = scroll.canScrollForward,
                    onClick = {
                        scope.launch {
                            val last = (scroll.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0) + 4
                            scroll.animateScrollToItem(last.coerceAtMost((itemCount - 1).coerceAtLeast(0)))
                        }
                    },
                    icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                )
            }
        }
    }
}

@Composable
private fun Cs3Chevron(
    enabled: Boolean,
    onClick: () -> Unit,
    icon: ImageVector,
) {
    val alpha = if (enabled) 0.6f else 0.25f
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .padding(horizontal = 2.dp)
            .size(38.dp),
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = alpha),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (enabled) Color.White.copy(alpha = 0.1f) else Color.White.copy(alpha = 0.04f),
        ),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (enabled) Cs3.TextPrimary else Cs3.TextPrimary.copy(alpha = 0.3f),
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
fun Cs3PluginCard(
    name: String,
    version: String,
    sizeLabel: String?,
    repoName: String,
    onRepoClick: (() -> Unit)?,
    flagCode: String?,
    tvTypes: List<String>,
    iconUrl: String?,
    description: String?,
    isInstalled: Boolean,
    installStatus: String,
    isInstalling: Boolean,
    onInstallClick: () -> Unit,
    onUninstallClick: (() -> Unit)?,
    showSettings: Boolean,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cardFocus = remember { FocusRequester() }
    val settingsFocus = remember { FocusRequester() }
    val actionFocus = remember { FocusRequester() }
    // What a press of the WHOLE card does: the same thing the card's own
    // action button does — install, update, or uninstall.
    val cardAction: () -> Unit = if (!isInstalled || installStatus == "Update available") onInstallClick else (onUninstallClick ?: {})
    val firstCardAction = if (showSettings) settingsFocus else actionFocus
    val hasUpdate = installStatus == "Update available"
    val cardShape = RoundedCornerShape(18.dp)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 188.dp)
            .focusGroup()
            .focusRequester(cardFocus)
            .focusProperties {
                down = firstCardAction
            }
            .tvObsidianFocus(corner = 18.dp, scaleOnFocus = 1.025f)
            .tvPress(previewPass = false, onClick = cardAction),
        shape = cardShape,
        color = when {
            hasUpdate -> Color(0xFF0E1B28)
            isInstalled -> Color(0xFF0D161E)
            else -> TvObsidian.SurfaceGlass
        },
        border = androidx.compose.foundation.BorderStroke(
            width = 1.dp,
            color = when {
                hasUpdate -> TvObsidian.Accent.copy(alpha = 0.52f)
                isInstalled -> TvObsidian.Success.copy(alpha = 0.35f)
                else -> TvObsidian.GlassEdgeStrong
            },
        ),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(TvObsidian.SurfaceHigh)
                        .border(1.dp, TvObsidian.GlassEdgeStrong, RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Cs3PluginIcon(iconUrl = iconUrl, name = name)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = name,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.titleMedium,
                            color = TvObsidian.TextPrimary,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (!flagCode.isNullOrBlank()) {
                            com.hikari.app.ui.FlagIcon(code = flagCode, size = 19.dp)
                        }
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        TvObsidianTag(
                            text = "v$version" + if (!sizeLabel.isNullOrBlank()) " · $sizeLabel" else "",
                            color = TvObsidian.AccentGlow,
                        )
                        if (onRepoClick != null) {
                            Surface(
                                onClick = onRepoClick,
                                shape = RoundedCornerShape(8.dp),
                                color = TvObsidian.AccentSoft,
                                border = androidx.compose.foundation.BorderStroke(1.dp, TvObsidian.Accent.copy(alpha = 0.35f)),
                                modifier = Modifier.weight(1f, fill = false),
                            ) {
                                Text(
                                    text = "$repoName ↗",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TvObsidian.TextPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                )
                            }
                        } else {
                            Text(
                                text = repoName,
                                style = MaterialTheme.typography.bodySmall,
                                color = TvObsidian.TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                        }
                    }
                }
                // Status indicator pill in top-right corner
                if (hasUpdate || isInstalled || isInstalling) {
                    Spacer(modifier = Modifier.width(8.dp))
                    TvObsidianTag(
                        text = when {
                            isInstalling -> "Installing"
                            hasUpdate -> "Update"
                            else -> "Installed"
                        },
                        color = when {
                            isInstalling -> TvObsidian.AccentGlow
                            hasUpdate -> TvObsidian.Warning
                            else -> TvObsidian.Success
                        },
                    )
                }
            }
            if (!description.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = TvObsidian.TextSecondary,
                    maxLines = 2,
                    lineHeight = 16.sp,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (isInstalling) {
                Spacer(modifier = Modifier.height(10.dp))
                TvObsidianProgressStrip(progress = 0.6f, height = 4.dp)
            }
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    tvTypes.take(3).forEach { type ->
                        val isTorrent = type.contains("Torrent", ignoreCase = true)
                        TvObsidianTag(
                            text = if (isTorrent) "⚡ $type" else type,
                            color = if (isTorrent) TvObsidian.Warning else TvObsidian.TextSecondary,
                        )
                    }
                }
                if (showSettings) {
                    IconButton(
                        onClick = onSettingsClick,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(TvObsidian.SurfaceHigh)
                            .border(1.dp, TvObsidian.GlassEdgeStrong, CircleShape)
                            .focusRequester(settingsFocus)
                            .focusProperties {
                                left = cardFocus
                                up = cardFocus
                                right = actionFocus
                            }
                            .tvObsidianFocus(corner = 999.dp, scaleOnFocus = 1.06f)
                            .tvPress(previewPass = true, onClick = onSettingsClick),
                    ) {
                        Icon(
                            Icons.Filled.Settings,
                            contentDescription = "Plugin settings",
                            tint = TvObsidian.TextPrimary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                if (onUninstallClick != null && isInstalled) {
                    TvObsidianActionButton(
                        text = "Uninstall",
                        onClick = onUninstallClick,
                        destructive = true,
                        modifier = Modifier
                            .focusRequester(actionFocus)
                            .focusProperties {
                                left = if (showSettings) settingsFocus else cardFocus
                                up = cardFocus
                            },
                    )
                } else if (isInstalled && !hasUpdate) {
                    TvObsidianTag(text = "Installed ✓", color = TvObsidian.Success)
                } else {
                    TvObsidianActionButton(
                        text = when {
                            isInstalling -> "Installing…"
                            hasUpdate -> "Update"
                            else -> "Install"
                        },
                        onClick = { if (!isInstalling) onInstallClick() },
                        primary = true,
                        modifier = Modifier
                            .focusRequester(actionFocus)
                            .focusProperties {
                                left = if (showSettings) settingsFocus else cardFocus
                                up = cardFocus
                            },
                    )
                }
            }
        }
    }
}

@Composable
private fun Cs3PluginIcon(iconUrl: String?, name: String) {
    val safeIcon = iconUrl
        ?.replace("%exact_size%", "64")
        ?.replace("%size%", "64")
        ?.let { ExtensionIcons.absolute(it, null) }
    var iconDead by remember(iconUrl) { mutableStateOf(false) }
    if (safeIcon.isNullOrBlank() || iconDead) {
        Box(
            modifier = Modifier.size(46.dp).clip(RoundedCornerShape(12.dp)).background(Cs3.SurfaceElevated),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = name.trim().firstOrNull()?.uppercase() ?: "?",
                color = Cs3.TextPrimary,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        }
    } else {
        PosterImage(
            model = safeIcon,
            contentDescription = name,
            contentScale = ContentScale.Crop,
            onFinalError = { iconDead = true },
            modifier = Modifier.size(46.dp).clip(RoundedCornerShape(12.dp)).background(Cs3.SurfaceElevated),
        )
    }
}

/**
 * The reference's provider pick box: icon + flag + name + supporting line,
 * the purple ring + check when selected — the Select Provider grid cell.
 */
@Composable
fun Cs3ProviderBox(
    name: String,
    supporting: String?,
    selected: Boolean,
    iconUrl: String?,
    flagCode: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(8.dp)
    Row(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (selected) Cs3.accent.copy(alpha = 0.22f) else Cs3.SurfaceCard)
            .border(1.5.dp, if (selected) Cs3.accent else Cs3.Edge, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Cs3PluginIcon(iconUrl = iconUrl, name = name)
        if (!flagCode.isNullOrBlank()) {
            Spacer(modifier = Modifier.width(8.dp))
            com.hikari.app.ui.FlagIcon(code = flagCode, size = 20.dp)
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                name,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                color = Cs3.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!supporting.isNullOrBlank()) {
                Text(
                    supporting,
                    style = MaterialTheme.typography.labelSmall,
                    color = Cs3.TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (selected) {
            Spacer(modifier = Modifier.width(6.dp))
            Icon(Icons.Filled.Check, contentDescription = null, tint = Cs3.accent, modifier = Modifier.size(18.dp))
        }
    }
}

/**
 * Section header with the reference's count pill ("Screenshots 6",
 * "Videos & Trailers 1") — title in titleLarge bold plus the purple pill.
 */
@Composable
fun Cs3CountHeader(
    title: String,
    count: Int,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = Cs3.TextPrimary,
        )
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Cs3.accent.copy(alpha = 0.18f),
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = Cs3.accent,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
            )
        }
    }
}

@Composable
fun Cs3ScreenshotsMosaic(
    screenshots: List<String>,
    onShotClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (screenshots.isEmpty()) return
    val gap = 6.dp
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val halfWidth = (maxWidth - gap) / 2
        val mosaicHeight = halfWidth * (9f / 16f)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(mosaicHeight)
                .clip(RoundedCornerShape(14.dp)),
            horizontalArrangement = Arrangement.spacedBy(gap),
        ) {
            Cs3MosaicCell(
                url = screenshots[0],
                onClick = { onShotClick(0) },
                modifier = Modifier.width(halfWidth).fillMaxHeight(),
            )
            if (screenshots.size > 1) {
                val rightItems = screenshots.drop(1).take(3)
                val remainder = screenshots.size - 1 - rightItems.size
                Column(
                    modifier = Modifier.width(halfWidth).fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(gap),
                ) {
                    Row(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(gap),
                    ) {
                        Cs3MosaicCell(
                            url = rightItems.getOrNull(0).orEmpty(),
                            onClick = { onShotClick(1) },
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                        if (rightItems.size >= 2) {
                            Cs3MosaicCell(
                                url = rightItems[1],
                                onClick = { onShotClick(2) },
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                            )
                        }
                    }
                    if (rightItems.size >= 3) {
                        Row(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(gap),
                        ) {
                            Cs3MosaicCell(
                                url = rightItems[2],
                                onClick = { onShotClick(3) },
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                            )
                            if (remainder > 0) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .clickable { onShotClick(4) },
                                ) {
                                    if (screenshots.size > 4) {
                                        PosterImage(
                                            model = screenshots[4],
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(Color.Black.copy(alpha = 0.68f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(2.dp),
                                        ) {
                                            Text(
                                                text = "+${remainder + 1}",
                                                style = MaterialTheme.typography.titleLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                                fontSize = 22.sp,
                                            )
                                            Text(
                                                text = "more",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Medium,
                                                color = Color.White.copy(alpha = 0.75f),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Cs3MosaicCell(
    url: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (url.isBlank()) return
    Box(modifier = modifier.clickable(onClick = onClick)) {
        PosterImage(
            model = url,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

/**
 * The reference's trailer card: 320dp 16:9, OFFICIAL + TYPE badges, center
 * play button, title below — over the card's dark scrim.
 */
@Composable
fun Cs3TrailerCard(
    name: String,
    type: String,
    isOfficial: Boolean,
    thumbnailUrl: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // NEW STRUCTURAL LAYOUT: Cinema Screening Trailer Card — clean 16:9 frame
    // with centered glowing cyan Play disc + dedicated Obsidian title strip BELOW.
    Column(
        modifier = modifier
            .width(320.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(TvObsidian.SurfaceCard)
            .border(1.dp, TvObsidian.GlassEdgeStrong, RoundedCornerShape(18.dp))
            .tvObsidianFocus(corner = 18.dp, scaleOnFocus = 1.045f)
            .clickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(TvObsidian.SurfaceElevated),
        ) {
            if (!thumbnailUrl.isNullOrBlank()) {
                PosterImage(
                    model = thumbnailUrl,
                    contentDescription = name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (isOfficial) {
                    TvObsidianTag(text = "OFFICIAL", color = TvObsidian.Accent)
                } else {
                    Spacer(modifier = Modifier.size(1.dp))
                }
                TvObsidianTag(text = type.uppercase(), color = TvObsidian.TextPrimary)
            }
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(TvObsidian.Accent)
                    .border(2.dp, TvObsidian.AccentGlow, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = TvObsidian.OnAccent, modifier = Modifier.size(30.dp))
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(width = 3.dp, height = 18.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(TvObsidian.Accent)
            )
            Text(
                text = name,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = TvObsidian.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/**
 * The reference's cast header: "Cast & Crew" + the purple "View All →"
 * text button on the right.
 */
@Composable
fun Cs3CastHeader(
    title: String,
    showViewAll: Boolean,
    onViewAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(width = 3.5.dp, height = 18.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(TvObsidian.Accent)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = TvObsidian.TextPrimary,
            )
        }
        if (showViewAll) {
            TvObsidianActionButton(
                text = "View All",
                onClick = onViewAll,
                icon = Icons.AutoMirrored.Filled.ArrowForward,
            )
        }
    }
}

@Composable
fun Cs3ActorCard(
    imageUrl: String?,
    cornerUrl: String?,
    name: String,
    sub: String?,
    roleBadge: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // NEW STRUCTURAL LAYOUT: Editorial Spotlight Cast Card — framed portrait
    // inside a unified Obsidian Glass card + dedicated bottom identity plate.
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(TvObsidian.SurfaceCard)
            .border(1.dp, TvObsidian.GlassEdgeStrong, shape)
            .tvObsidianFocus(corner = 18.dp, scaleOnFocus = 1.045f)
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .background(TvObsidian.SurfaceElevated),
        ) {
            if (!imageUrl.isNullOrBlank()) {
                PosterImage(
                    model = imageUrl,
                    contentDescription = name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            if (!roleBadge.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .padding(8.dp)
                        .align(Alignment.TopStart),
                ) {
                    TvObsidianTag(text = roleBadge.uppercase(), color = TvObsidian.Accent)
                }
            }
            if (!cornerUrl.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .align(Alignment.BottomEnd)
                        .padding(6.dp)
                        .clip(CircleShape)
                        .background(TvObsidian.Accent)
                        .padding(2.dp)
                        .clip(CircleShape),
                ) {
                    PosterImage(
                        model = cornerUrl,
                        contentDescription = sub,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().clip(CircleShape),
                    )
                }
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(TvObsidian.SurfaceCard)
                .padding(horizontal = 10.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Box(
                modifier = Modifier
                    .width(20.dp)
                    .height(2.5.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(TvObsidian.Accent)
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = name,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = TvObsidian.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(),
            )
            if (!sub.isNullOrBlank()) {
                Text(
                    text = sub,
                    fontSize = 11.sp,
                    color = TvObsidian.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
fun Cs3ViewAllCastCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.clickable(onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(14.dp))
                .background(Cs3.SurfaceElevated.copy(alpha = 0.5f))
                .border(1.dp, Cs3.Edge, RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(12.dp)) {
                Surface(shape = CircleShape, color = Cs3.accent.copy(alpha = 0.2f), modifier = Modifier.size(44.dp)) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = Cs3.accent, modifier = Modifier.size(20.dp))
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text("View All", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = Cs3.TextPrimary)
                Text("Cast & Crew", style = MaterialTheme.typography.labelSmall, color = Cs3.TextMuted)
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Full Roster",
            fontSize = 11.5.sp,
            color = Cs3.TextMuted.copy(alpha = 0.65f),
            maxLines = 1,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
fun Cs3ShowDetails(
    rows: List<Pair<String, String>>,
    studioLogos: List<String>,
    networkLogos: List<String>,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = "Show Details",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = Cs3.TextPrimary,
        )
        Spacer(modifier = Modifier.height(8.dp))
        if (rows.isNotEmpty()) {
            val half = (rows.size + 1) / 2
            val left = rows.take(half)
            val right = rows.drop(half)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(48.dp)) {
                Column(modifier = Modifier.weight(1f)) {
                    left.forEachIndexed { i, (label, value) ->
                        Cs3DetailRow(label, value)
                        if (i < left.lastIndex) {
                            androidx.compose.material3.HorizontalDivider(color = Color.White.copy(alpha = 0.08f), thickness = 0.5.dp)
                        }
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    right.forEachIndexed { i, (label, value) ->
                        Cs3DetailRow(label, value)
                        if (i < right.lastIndex) {
                            androidx.compose.material3.HorizontalDivider(color = Color.White.copy(alpha = 0.08f), thickness = 0.5.dp)
                        }
                    }
                }
            }
        }
        if (studioLogos.isNotEmpty()) {
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "PRODUCTION STUDIOS",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp,
                color = Cs3.TextMuted,
            )
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(studioLogos, key = { "st-$it" }) { url -> Cs3LogoChip(url) }
            }
        }
        if (networkLogos.isNotEmpty()) {
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "BROADCAST NETWORKS",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp,
                color = Cs3.TextMuted,
            )
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(networkLogos, key = { "nw-$it" }) { url -> Cs3LogoChip(url) }
            }
        }
    }
}

@Composable
private fun Cs3DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = label, fontSize = 14.sp, color = Color.White.copy(alpha = 0.65f))
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun Cs3LogoChip(url: String) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = Color.White,
        modifier = Modifier.height(44.dp),
    ) {
        PosterImage(
            model = url,
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
}

/**
 * The reference's anti-spoiler pill: label + switch in one 40dp surface
 * row, purple when on.
 */
@Composable
fun Cs3AntiSpoilerPill(
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.1f)),
        modifier = modifier.height(40.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.clickable { onChange(!checked) }.padding(horizontal = 12.dp),
        ) {
            Text(
                text = "Anti-spoiler",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = if (checked) FontWeight.Bold else FontWeight.Medium,
                color = if (checked) Cs3.accent else Cs3.TextPrimary.copy(alpha = 0.85f),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Switch(
                checked = checked,
                onCheckedChange = onChange,
                modifier = Modifier.scale(0.8f),
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Cs3.accent,
                    checkedTrackColor = Cs3.accent.copy(alpha = 0.4f),
                ),
            )
        }
    }
}

/**
 * The reference's "Sort ▼" chip.
 */
@Composable
fun Cs3SortChip(
    ascending: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
        modifier = modifier,
    ) {
        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            Text(
                text = if (ascending) "Sort ▼" else "Sort ▲",
                color = Cs3.TextPrimary,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}
