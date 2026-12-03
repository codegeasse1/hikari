package com.hikari.app.ui.premium

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hikari.app.data.MediaItem
import com.hikari.app.data.MediaType
import com.hikari.app.i18n.tr
import com.hikari.app.ui.Artwork
import com.hikari.app.ui.components.HeroArtwork
import kotlinx.coroutines.delay

/**
 * Premium featured hero.
 *
 * A single edge-to-edge image, three layers of gradient (status-bar shade,
 * clear middle, deep floor), and a left-aligned editorial block: uppercase
 * eyebrow, serif title, two-line synopsis and exactly one primary action.
 * Nothing is centred and nothing floats over the artwork without a scrim.
 */
@Composable
fun PremiumHero(
    items: List<MediaItem>,
    onOpen: (MediaItem) -> Unit,
    modifier: Modifier = Modifier,
    onPlay: ((MediaItem) -> Unit)? = null,
    isFavorite: ((MediaItem) -> Boolean)? = null,
    onToggleFavorite: ((MediaItem) -> Unit)? = null,
) {
    if (items.isEmpty()) return
    val pager = rememberPagerState { items.size }
    val animations = rememberAnimationsOn()
    LaunchedEffect(pager, items.size) {
        if (!animations || items.size <= 1) return@LaunchedEffect
        while (true) {
            delay(7000)
            if (!pager.isScrollInProgress) {
                pager.animateScrollToPage((pager.currentPage + 1) % items.size)
            }
        }
    }
    val screenW = LocalConfiguration.current.screenWidthDp.toFloat()
    val heroHeight = (screenW * 1.14f).coerceIn(380f, 560f).dp
    val pal = rememberPremiumPalette()

    Column(modifier.fillMaxWidth()) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(heroHeight)
        ) {
            HorizontalPager(
                state = pager,
                modifier = Modifier.fillMaxSize(),
                pageSpacing = 0.dp,
            ) { page ->
                val item = items[page]
                val hero = remember(item) { Artwork.heroModel(item) }
                Box(
                    Modifier
                        .fillMaxSize()
                        .clickable { onOpen(item) }
                ) {
                    HeroArtwork(
                        model = hero.first,
                        wide = hero.second,
                        contentDescription = item.title,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                val off = ((page - pager.currentPage) - pager.currentPageOffsetFraction)
                                    .coerceIn(-1f, 1f)
                                alpha = 1f - 0.35f * kotlin.math.abs(off)
                            },
                        onFinalError = null,
                    )
                    // Three-stop scrim: readable status bar, untouched artwork
                    // in the middle, a deep floor for the copy.
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0f to Color.Black.copy(alpha = 0.52f),
                                    0.30f to Color.Transparent,
                                    0.55f to Color.Black.copy(alpha = 0.12f),
                                    0.78f to Color.Black.copy(alpha = 0.62f),
                                    1f to Color.Black.copy(alpha = 0.94f),
                                )
                            )
                    )
                    Column(
                        Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 20.dp, bottom = 22.dp)
                    ) {
                        val eyebrow = buildList {
                            add(tr("Featured"))
                            when (item.type) {
                                MediaType.MOVIE -> add(tr("Movie"))
                                MediaType.SERIES -> add(tr("Series"))
                                else -> Unit
                            }
                            item.year?.let { add(it.toString()) }
                            item.genres.firstOrNull()?.let { add(it) }
                        }.joinToString("  ·  ")
                        Text(
                            eyebrow.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                letterSpacing = 1.7.sp,
                            ),
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White.copy(alpha = 0.78f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            item.title,
                            style = MaterialTheme.typography.headlineLarge.copy(
                                fontFamily = PremiumDisplayFamily,
                                fontSize = (if (item.title.length > 26) 27 else 33).sp,
                                lineHeight = (if (item.title.length > 26) 30 else 36).sp,
                                letterSpacing = (-0.6).sp,
                            ),
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val synopsis = item.overview?.trim().orEmpty()
                        if (synopsis.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                synopsis,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 13.sp,
                                    lineHeight = 18.sp,
                                ),
                                color = Color.White.copy(alpha = 0.74f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(Modifier.height(16.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            // One solid action. On artwork, white reads as the
                            // primary and keeps the accent for the dock.
                            HeroPill(
                                label = tr("Play"),
                                icon = Icons.Filled.PlayArrow,
                                primary = true,
                                onClick = { (onPlay ?: onOpen)(item) },
                            )
                            Spacer(Modifier.width(10.dp))
                            HeroPill(
                                label = tr("Details"),
                                icon = null,
                                primary = false,
                                onClick = { onOpen(item) },
                            )
                            Spacer(Modifier.weight(1f))
                            if (onToggleFavorite != null && isFavorite != null) {
                                val fav = isFavorite(item)
                                Box(
                                    Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.46f))
                                        .border(1.dp, Color.White.copy(alpha = 0.30f), CircleShape)
                                        .clickable { onToggleFavorite(item) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        if (fav) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                        contentDescription = tr(if (fav) "In your library" else "Add to library"),
                                        tint = Color.White,
                                        modifier = Modifier.size(19.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Page rule: short bars, not dots. Sits clear of the copy.
            if (items.size > 1) {
                Row(
                    Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 20.dp, bottom = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    repeat(items.size) { i ->
                        val active = i == pager.currentPage
                        Box(
                            Modifier
                                .height(2.dp)
                                .width(if (active) 22.dp else 8.dp)
                                .clip(RoundedCornerShape(PremiumRadius.pill))
                                .background(
                                    if (active) pal.accentStart
                                    else Color.White.copy(alpha = 0.34f)
                                )
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(18.dp))
    }
}

@Composable
private fun HeroPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector?,
    primary: Boolean,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (pressed) 0.95f else 1f,
        animationSpec = PremiumMotion.snappy(),
        label = "hero-pill",
    )
    val shape = RoundedCornerShape(PremiumRadius.pill)
    Row(
        Modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(shape)
            .background(if (primary) Color.White else Color.Black.copy(alpha = 0.42f))
            .border(
                1.dp,
                if (primary) Color.White.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.30f),
                shape,
            )
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(
                PaddingValues(horizontal = if (primary) 20.dp else 16.dp, vertical = 11.dp)
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(
                icon,
                contentDescription = null,
                tint = Color.Black,
                modifier = Modifier.size(17.dp),
            )
            Spacer(Modifier.width(6.dp))
        }
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = if (primary) Color.Black else Color.White,
            maxLines = 1,
        )
    }
}
