package com.hikari.app.ui.screens
import com.hikari.app.ui.components.RevealAxis
import com.hikari.app.ui.components.scrollReveal

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.hikari.app.customization.SearchDiscoveryUiTemplate
import com.hikari.app.data.MediaItem
import com.hikari.app.i18n.tr
import com.hikari.app.ui.Artwork
import com.hikari.app.ui.PosterLoader
import com.hikari.app.ui.navigation.LocalTaskbarInset

/**
 * Five structurally distinct layouts for the idle / discovery Search screen
 * (shown before a query is typed). Classic remains untouched in SearchScreen.kt.
 */
@Composable
fun SearchDiscoveryTemplateLanding(
    template: SearchDiscoveryUiTemplate,
    trending: List<MediaItem>,
    trySearching: List<String>,
    genreArt: Map<String, List<MediaItem>>,
    showTryChips: Boolean = true,
    showTrending: Boolean = true,
    showGenres: Boolean = true,
    onTrySearch: (String) -> Unit,
    onOpenItem: (MediaItem) -> Unit,
    onExploreGenre: (String) -> Unit,
) {
    when (template) {
        SearchDiscoveryUiTemplate.SPOTLIGHT_HERO -> SearchDiscSpotlightHero(
            trending = trending,
            trySearching = trySearching,
            genreArt = genreArt,
            showTryChips = showTryChips,
            showTrending = showTrending,
            showGenres = showGenres,
            onTrySearch = onTrySearch,
            onOpenItem = onOpenItem,
            onExploreGenre = onExploreGenre,
        )
        SearchDiscoveryUiTemplate.MAGAZINE_FEED -> SearchDiscMagazineFeed(
            trending = trending,
            trySearching = trySearching,
            genreArt = genreArt,
            showTryChips = showTryChips,
            showTrending = showTrending,
            showGenres = showGenres,
            onTrySearch = onTrySearch,
            onOpenItem = onOpenItem,
            onExploreGenre = onExploreGenre,
        )
        SearchDiscoveryUiTemplate.BENTO_BOARD -> SearchDiscBentoBoard(
            trending = trending,
            trySearching = trySearching,
            genreArt = genreArt,
            showTryChips = showTryChips,
            showTrending = showTrending,
            showGenres = showGenres,
            onTrySearch = onTrySearch,
            onOpenItem = onOpenItem,
            onExploreGenre = onExploreGenre,
        )
        SearchDiscoveryUiTemplate.MOOD_MOSAIC -> SearchDiscMoodMosaic(
            trending = trending,
            trySearching = trySearching,
            genreArt = genreArt,
            showTryChips = showTryChips,
            showTrending = showTrending,
            showGenres = showGenres,
            onTrySearch = onTrySearch,
            onOpenItem = onOpenItem,
            onExploreGenre = onExploreGenre,
        )
        SearchDiscoveryUiTemplate.SPLIT_EXPLORE -> SearchDiscSplitExplore(
            trending = trending,
            trySearching = trySearching,
            genreArt = genreArt,
            showTryChips = showTryChips,
            showTrending = showTrending,
            showGenres = showGenres,
            onTrySearch = onTrySearch,
            onOpenItem = onOpenItem,
            onExploreGenre = onExploreGenre,
        )
        SearchDiscoveryUiTemplate.CLASSIC -> SearchDiscSpotlightHero(
            trending = trending,
            trySearching = trySearching,
            genreArt = genreArt,
            showTryChips = showTryChips,
            showTrending = showTrending,
            showGenres = showGenres,
            onTrySearch = onTrySearch,
            onOpenItem = onOpenItem,
            onExploreGenre = onExploreGenre,
        )
    }
}

// ── 1. Spotlight Hero: full-bleed #1 trending hero card, horizontal ticker & genre strips ──

@Composable
private fun SearchDiscSpotlightHero(
    trending: List<MediaItem>,
    trySearching: List<String>,
    genreArt: Map<String, List<MediaItem>>,
    showTryChips: Boolean,
    showTrending: Boolean,
    showGenres: Boolean,
    onTrySearch: (String) -> Unit,
    onOpenItem: (MediaItem) -> Unit,
    onExploreGenre: (String) -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    val hero = trending.firstOrNull()
    val restTrending = if (trending.size > 1) trending.drop(1) else emptyList()
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 8.dp, bottom = LocalTaskbarInset.current + 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (showTrending && hero != null) {
            item(key = "spot-hero") {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp)
                        .height(250.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .border(1.dp, accent.copy(alpha = 0.28f), RoundedCornerShape(24.dp))
                        .clickable { onOpenItem(hero) },
                ) {
                    AsyncImage(
                        model = Artwork.tvHeroModel(hero).first ?: Artwork.model(hero),
                        contentDescription = hero.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0.0f to Color.Black.copy(alpha = 0.15f),
                                    0.45f to Color.Transparent,
                                    1.0f to Color.Black.copy(alpha = 0.92f),
                                ),
                            ),
                    )
                    Row(
                        Modifier
                            .align(Alignment.TopStart)
                            .padding(12.dp)
                            .clip(RoundedCornerShape(50))
                            .background(accent)
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            Icons.Filled.LocalFireDepartment,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            "#1 ${tr("TRENDING")}",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.8.sp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    }
                    hero.rating?.takeIf { it > 0.0 }?.let { r ->
                        Row(
                            Modifier
                                .align(Alignment.TopEnd)
                                .padding(12.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Color.Black.copy(alpha = 0.68f))
                                .padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(Icons.Filled.Star, contentDescription = null, tint = Color(0xFFFFD54F), modifier = Modifier.size(12.dp))
                            Text("%.1f".format(r), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                    Column(
                        Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            hero.title,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Black,
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val meta = listOfNotNull(
                            hero.year?.toString(),
                            hero.genres.take(2).joinToString(" · ").takeIf { it.isNotBlank() },
                        ).joinToString(" · ")
                        if (meta.isNotBlank()) {
                            Text(
                                meta,
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.82f),
                                maxLines = 2,
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                            Box(
                                Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(Color.White)
                                    .padding(horizontal = 14.dp, vertical = 7.dp),
                            ) {
                                Text(tr("Open title"), fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                            }
                            Box(
                                Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(Color.White.copy(alpha = 0.18f))
                                    .border(1.dp, Color.White.copy(alpha = 0.3f), RoundedCornerShape(50))
                                    .clickable { onTrySearch(hero.title) }
                                    .padding(horizontal = 14.dp, vertical = 7.dp),
                            ) {
                                Text(tr("Search"), fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                            }
                        }
                    }
                }
            }
        }
        if (showTryChips && trySearching.isNotEmpty()) {
            item(key = "spot-ticker") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        tr("Quick search"),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(trySearching, key = { "stk-$it" }) { chip ->
                            Row(
                                Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                                    .border(1.dp, accent.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
                                    .clickable { onTrySearch(chip) }
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(Icons.Filled.Search, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
                                Text(chip, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
        if (showGenres) {
            item(key = "spot-genres") {
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        tr("Explore genres"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 2.dp),
                    )
                    SearchDiscovery.EXPLORE_GENRES.forEach { genre ->
                        val cover = genreArt[genre]?.firstOrNull()
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .height(64.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f))
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.38f), RoundedCornerShape(16.dp))
                                .clickable { onExploreGenre(genre) },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                Modifier
                                    .width(108.dp)
                                    .fillMaxHeight()
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                            ) {
                                if (cover != null) {
                                    AsyncImage(
                                        model = PosterLoader.coverModel(cover.backdropUrl ?: cover.posterUrl, cover.providerId),
                                        contentDescription = genre,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                } else {
                                    Box(Modifier.fillMaxSize().background(accent.copy(alpha = 0.2f)))
                                }
                            }
                            Text(
                                genre,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f).padding(horizontal = 14.dp),
                                maxLines = 2,
                            )
                            Icon(
                                Icons.Filled.ArrowForward,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.padding(end = 14.dp).size(18.dp),
                            )
                        }
                    }
                }
            }
        }
        if (showTrending && restTrending.isNotEmpty()) {
            item(key = "spot-more") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        tr("More trending today"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(restTrending, key = { "sm-${it.uniqueId}" }) { item ->
                            Column(
                                Modifier
                                    .width(164.dp)
                                    .clickable { onOpenItem(item) },
                                verticalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Box(
                                    Modifier
                                        .fillMaxWidth().scrollReveal(RevealAxis.Vertical)
                                        .aspectRatio(16f / 9f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                ) {
                                    AsyncImage(
                                        model = Artwork.tvHeroModel(item).first ?: Artwork.model(item),
                                        contentDescription = item.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                                Text(
                                    item.title,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 2,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ── 2. Editorial Magazine: masthead, numbered #1–5 ranking list & wide genre banners ──

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SearchDiscMagazineFeed(
    trending: List<MediaItem>,
    trySearching: List<String>,
    genreArt: Map<String, List<MediaItem>>,
    showTryChips: Boolean,
    showTrending: Boolean,
    showGenres: Boolean,
    onTrySearch: (String) -> Unit,
    onOpenItem: (MediaItem) -> Unit,
    onExploreGenre: (String) -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 6.dp, bottom = LocalTaskbarInset.current + 18.dp),
    ) {
        item(key = "mag-masthead") {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
                Text(
                    "DISCOVER / INDEX",
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 2.sp,
                    color = accent,
                )
                Text(
                    tr("Trending & Topics"),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Black,
                )
                Spacer(Modifier.height(8.dp))
                HorizontalDivider(color = accent.copy(alpha = 0.5f), thickness = 1.5.dp)
            }
        }
        if (showTryChips && trySearching.isNotEmpty()) {
            item(key = "mag-topics") {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        tr("SUGGESTED QUERIES"),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.4.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        trySearching.forEach { term ->
                            Text(
                                "# $term",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = accent,
                                modifier = Modifier.clickable { onTrySearch(term) },
                            )
                        }
                    }
                }
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
        }
        if (showTrending && trending.isNotEmpty()) {
            item(key = "mag-rank-hdr") {
                Text(
                    tr("TOP TRENDING CHART"),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.4.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
                )
            }
            itemsIndexed(trending.take(8), key = { _, it -> "mag-t-${it.uniqueId}" }) { idx, item ->
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clickable { onOpenItem(item) }
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            "%02d".format(idx + 1),
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = FontFamily.Monospace,
                            color = if (idx < 3) accent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.width(34.dp),
                        )
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                item.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val meta = listOfNotNull(
                                item.year?.toString(),
                                item.genres.firstOrNull(),
                                item.rating?.takeIf { it > 0.0 }?.let { "★ %.1f".format(it) },
                            ).joinToString(" · ")
                            if (meta.isNotBlank()) {
                                Text(
                                    meta,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                )
                            }
                        }
                        Box(
                            Modifier
                                .width(48.dp)
                                .aspectRatio(2f / 3f)
                                .clip(RoundedCornerShape(6.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                        ) {
                            AsyncImage(
                                model = Artwork.model(item),
                                contentDescription = item.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                }
            }
        }
        if (showGenres) {
            item(key = "mag-genres") {
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        tr("CURATED GENRES"),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.4.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    SearchDiscovery.EXPLORE_GENRES.forEach { genre ->
                        val art = genreArt[genre]?.firstOrNull()
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(86.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .clickable { onExploreGenre(genre) },
                        ) {
                            if (art != null) {
                                AsyncImage(
                                    model = PosterLoader.coverModel(art.backdropUrl ?: art.posterUrl, art.providerId),
                                    contentDescription = genre,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(Color.Black.copy(alpha = 0.88f), Color.Black.copy(alpha = 0.25f)),
                                        ),
                                    ),
                            )
                            Row(
                                Modifier.fillMaxSize().padding(horizontal = 18.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    genre.uppercase(),
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 1.6.sp,
                                    color = Color.White,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    tr("EXPLORE →"),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.2.sp,
                                    color = accent,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ── 3. Bento Board: asymmetric featured mosaic + stacked prompt pills + square genre tiles ──

@Composable
private fun SearchDiscBentoBoard(
    trending: List<MediaItem>,
    trySearching: List<String>,
    genreArt: Map<String, List<MediaItem>>,
    showTryChips: Boolean,
    showTrending: Boolean,
    showGenres: Boolean,
    onTrySearch: (String) -> Unit,
    onOpenItem: (MediaItem) -> Unit,
    onExploreGenre: (String) -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (showTrending && trending.isNotEmpty()) {
            item(key = "bento-top") {
                val lead = trending.first()
                val side = trending.drop(1).take(2)
                Row(
                    Modifier.fillMaxWidth().height(216.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        Modifier
                            .weight(1.35f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(22.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .clickable { onOpenItem(lead) },
                    ) {
                        AsyncImage(
                            model = Artwork.model(lead),
                            contentDescription = lead.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Box(
                            Modifier
                                .fillMaxSize()
                                .background(Brush.verticalGradient(0.45f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.88f))),
                        )
                        Column(Modifier.align(Alignment.BottomStart).padding(12.dp)) {
                            Text(tr("HOT NOW"), fontSize = 8.5.sp, fontWeight = FontWeight.Black, color = accent, letterSpacing = 1.sp)
                            Text(lead.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    if (side.isNotEmpty()) {
                        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            side.forEach { item ->
                                Box(
                                    Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                        .clickable { onOpenItem(item) },
                                ) {
                                    AsyncImage(
                                        model = Artwork.tvHeroModel(item).first ?: Artwork.model(item),
                                        contentDescription = item.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                    Box(
                                        Modifier
                                            .fillMaxSize()
                                            .background(Brush.verticalGradient(0.35f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.85f))),
                                    )
                                    Text(
                                        item.title,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        maxLines = 2,
                                        modifier = Modifier.align(Alignment.BottomStart).padding(8.dp),
                                    )
                                }
                            }
                            if (side.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
        if (showGenres) {
            item(key = "bento-genres") {
                val genres = SearchDiscovery.EXPLORE_GENRES
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    genres.take(4).forEach { genre ->
                        val cover = genreArt[genre]?.firstOrNull()
                        Box(
                            Modifier
                                .weight(1f)
                                .aspectRatio(0.95f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                .border(1.dp, accent.copy(alpha = 0.22f), RoundedCornerShape(16.dp))
                                .clickable { onExploreGenre(genre) },
                        ) {
                            if (cover != null) {
                                AsyncImage(
                                    model = Artwork.model(cover),
                                    contentDescription = genre,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .background(Brush.verticalGradient(0.25f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.86f))),
                            )
                            Text(
                                genre,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                color = Color.White,
                                maxLines = 2,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.align(Alignment.BottomCenter).padding(6.dp),
                            )
                        }
                    }
                }
            }
        }
        if (showTryChips && trySearching.isNotEmpty()) {
            item(key = "bento-chips") {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.36f))
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.38f), RoundedCornerShape(20.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(tr("Try searching"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                    trySearching.chunked(2).forEach { pair ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            pair.forEach { term ->
                                Row(
                                    Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.65f))
                                        .clickable { onTrySearch(term) }
                                        .padding(horizontal = 10.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Box(Modifier.size(6.dp).clip(CircleShape).background(accent))
                                    Text(term, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, maxLines = 2)
                                }
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
        if (showTrending && trending.size > 3) {
            item(key = "bento-rest") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(tr("Trending picks"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                    trending.drop(3).chunked(3).forEach { row ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            row.forEach { item ->
                                Box(
                                    Modifier
                                        .weight(1f)
                                        .aspectRatio(2f / 3f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                        .clickable { onOpenItem(item) },
                                ) {
                                    AsyncImage(
                                        model = Artwork.model(item),
                                        contentDescription = item.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                    Box(
                                        Modifier.fillMaxSize().background(Brush.verticalGradient(0.55f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.85f))),
                                    )
                                    Text(
                                        item.title,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.align(Alignment.BottomStart).padding(6.dp),
                                    )
                                }
                            }
                            repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }
        }
        item(key = "bento-pad") { Spacer(Modifier.height(LocalTaskbarInset.current + 10.dp)) }
    }
}

// ── 4. Poster Mosaic: edge-to-edge 3-col trending wall with floating pill header ──

@Composable
private fun SearchDiscMoodMosaic(
    trending: List<MediaItem>,
    trySearching: List<String>,
    genreArt: Map<String, List<MediaItem>>,
    showTryChips: Boolean,
    showTrending: Boolean,
    showGenres: Boolean,
    onTrySearch: (String) -> Unit,
    onOpenItem: (MediaItem) -> Unit,
    onExploreGenre: (String) -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 4.dp,
            end = 4.dp,
            top = 6.dp,
            bottom = LocalTaskbarInset.current + 16.dp,
        ),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (showGenres) {
            item(span = { GridItemSpan(3) }, key = "mosaic-genres") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(SearchDiscovery.EXPLORE_GENRES, key = { "mg-$it" }) { genre ->
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(50))
                                .background(accent.copy(alpha = 0.16f))
                                .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(50))
                                .clickable { onExploreGenre(genre) }
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                        ) {
                            Text(genre, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = accent)
                        }
                    }
                }
            }
        }
        if (showTryChips && trySearching.isNotEmpty()) {
            item(span = { GridItemSpan(3) }, key = "mosaic-prompts") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(trySearching, key = { "mp-$it" }) { term ->
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                                .clickable { onTrySearch(term) }
                                .padding(horizontal = 11.dp, vertical = 6.dp),
                        ) {
                            Text(term, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Medium, maxLines = 1)
                        }
                    }
                }
            }
        }
        if (showTrending) {
            if (trending.isEmpty()) {
                item(span = { GridItemSpan(3) }, key = "mosaic-empty") {
                    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(Modifier.size(26.dp), strokeWidth = 2.dp)
                    }
                }
            } else {
                gridItems(trending, key = { "mos-${it.uniqueId}" }) { item ->
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .aspectRatio(2f / 3f)
                            .clip(RoundedCornerShape(6.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .clickable { onOpenItem(item) },
                    ) {
                        AsyncImage(
                            model = Artwork.model(item),
                            contentDescription = item.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Box(
                            Modifier.fillMaxSize().background(Brush.verticalGradient(0.58f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.9f))),
                        )
                        item.rating?.takeIf { it > 0.0 }?.let { r ->
                            Box(
                                Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(5.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color.Black.copy(alpha = 0.72f))
                                    .padding(horizontal = 4.dp, vertical = 1.5.dp),
                            ) {
                                Text("%.1f".format(r), fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFFD54F))
                            }
                        }
                        Text(
                            item.title,
                            fontSize = 9.5.sp,
                            lineHeight = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.align(Alignment.BottomStart).padding(6.dp),
                        )
                    }
                }
            }
        }
    }
}

// ── 5. Split Explorer: persistent left genre/prompt rail + right vertical trending cards ──

@Composable
private fun SearchDiscSplitExplore(
    trending: List<MediaItem>,
    trySearching: List<String>,
    genreArt: Map<String, List<MediaItem>>,
    showTryChips: Boolean,
    showTrending: Boolean,
    showGenres: Boolean,
    onTrySearch: (String) -> Unit,
    onOpenItem: (MediaItem) -> Unit,
    onExploreGenre: (String) -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    var selectedGenre by remember { mutableStateOf("") }
    val rightItems = if (selectedGenre.isBlank()) trending else genreArt[selectedGenre].orEmpty().ifEmpty { trending }

    Row(Modifier.fillMaxSize().padding(top = 6.dp)) {
        // Left navigation rail: Genres + Quick Searches
        LazyColumn(
            Modifier
                .width(116.dp)
                .fillMaxHeight()
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f)),
            contentPadding = PaddingValues(vertical = 8.dp, horizontal = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (showGenres) {
                item(key = "sr-hdr-g") {
                    Text(
                        tr("GENRES"),
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.2.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
                item(key = "sr-all") {
                    SplitRailTile(
                        label = tr("Trending"),
                        selected = selectedGenre.isBlank(),
                        onClick = { selectedGenre = "" },
                    )
                }
                items(SearchDiscovery.EXPLORE_GENRES, key = { "sr-g-$it" }) { genre ->
                    SplitRailTile(
                        label = genre,
                        selected = selectedGenre == genre,
                        onClick = { selectedGenre = if (selectedGenre == genre) "" else genre },
                    )
                }
            }
            if (showTryChips && trySearching.isNotEmpty()) {
                item(key = "sr-hdr-q") {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        tr("TRY"),
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.2.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
                items(trySearching, key = { "sr-q-$it" }) { term ->
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.5f))
                            .clickable { onTrySearch(term) }
                            .padding(horizontal = 8.dp, vertical = 7.dp),
                    ) {
                        Text(term, fontSize = 11.sp, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
        // Right showcase pane
        LazyColumn(
            Modifier.weight(1f).fillMaxHeight(),
            contentPadding = PaddingValues(
                start = 12.dp,
                end = 12.dp,
                top = 4.dp,
                bottom = LocalTaskbarInset.current + 18.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "sr-right-hdr") {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (selectedGenre.isBlank()) tr("Trending today") else selectedGenre,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier.weight(1f),
                    )
                    if (selectedGenre.isNotBlank()) {
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(50))
                                .background(accent)
                                .clickable { onExploreGenre(selectedGenre) }
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                        ) {
                            Text(tr("Browse all"), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimary)
                        }
                    }
                }
            }
            if (showTrending) {
                items(rightItems, key = { "sr-item-${selectedGenre}-${it.uniqueId}" }) { item ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f))
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.38f), RoundedCornerShape(14.dp))
                            .clickable { onOpenItem(item) }
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            Modifier
                                .width(58.dp)
                                .aspectRatio(2f / 3f)
                                .clip(RoundedCornerShape(9.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                        ) {
                            AsyncImage(
                                model = Artwork.model(item),
                                contentDescription = item.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                item.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val meta = listOfNotNull(
                                item.year?.toString(),
                                item.rating?.takeIf { it > 0.0 }?.let { "★ %.1f".format(it) },
                            ).joinToString(" · ")
                            if (meta.isNotBlank()) {
                                Text(meta, style = MaterialTheme.typography.labelSmall, color = accent)
                            }
                            item.overview?.takeIf { it.isNotBlank() }?.let { ov ->
                                Text(
                                    ov,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SplitRailTile(label: String, selected: Boolean, onClick: () -> Unit) {
    val accent = MaterialTheme.colorScheme.primary
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) accent.copy(alpha = 0.2f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (selected) {
            Box(Modifier.width(3.dp).height(14.dp).clip(RoundedCornerShape(2.dp)).background(accent))
        }
        Text(
            label,
            fontSize = 11.5.sp,
            fontWeight = if (selected) FontWeight.Black else FontWeight.SemiBold,
            color = if (selected) accent else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
