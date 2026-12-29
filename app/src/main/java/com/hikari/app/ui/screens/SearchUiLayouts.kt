package com.hikari.app.ui.screens
import com.hikari.app.ui.components.RevealAxis
import com.hikari.app.ui.components.scrollReveal

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.hikari.app.customization.SearchUiTemplate
import com.hikari.app.data.CollectionsRepository
import com.hikari.app.data.MediaItem
import com.hikari.app.i18n.tr
import com.hikari.app.ui.Artwork
import com.hikari.app.ui.navigation.LocalTaskbarInset

/**
 * The five non-classic Search result layouts (Classic stays in SearchScreen).
 * They share the same live result state (visible items, engine filter, query,
 * collection hits) but arrange it in genuinely different structures.
 */
@Composable
fun SearchTemplateResults(
    template: SearchUiTemplate,
    query: String,
    visible: List<MediaItem>,
    totalResults: Int,
    engineCounts: Map<String, Int>,
    activeEngine: String,
    onEngine: (String) -> Unit,
    namesById: Map<String, String>,
    typesById: Map<String, String>,
    onOpen: (MediaItem) -> Unit,
    collectionHits: List<CollectionsRepository.CollectionHit>,
    onOpenCollection: (CollectionsRepository.CollectionHit) -> Unit,
) {
    when (template) {
        SearchUiTemplate.CANVAS_POSTERS -> SearchCanvasPosters(
            visible = visible, engineCounts = engineCounts, activeEngine = activeEngine,
            onEngine = onEngine, onOpen = onOpen, collectionHits = collectionHits,
            onOpenCollection = onOpenCollection,
        )
        SearchUiTemplate.SPLIT_BROWSER -> SearchSplitBrowser(
            query = query, visible = visible, totalResults = totalResults,
            engineCounts = engineCounts, activeEngine = activeEngine, onEngine = onEngine,
            namesById = namesById, typesById = typesById, onOpen = onOpen,
        )
        SearchUiTemplate.STREAM_CARDS -> SearchStreamCards(
            query = query, visible = visible, totalResults = totalResults,
            engineCounts = engineCounts, activeEngine = activeEngine, onEngine = onEngine,
            namesById = namesById, typesById = typesById, onOpen = onOpen,
            collectionHits = collectionHits, onOpenCollection = onOpenCollection,
        )
        SearchUiTemplate.TILE_RAIL -> SearchTileRails(
            visible = visible, engineCounts = engineCounts, activeEngine = activeEngine,
            onEngine = onEngine, namesById = namesById, onOpen = onOpen,
            collectionHits = collectionHits, onOpenCollection = onOpenCollection,
        )
        else -> SearchCommandPalette(
            query = query, visible = visible, totalResults = totalResults,
            engineCounts = engineCounts, activeEngine = activeEngine, onEngine = onEngine,
            namesById = namesById, typesById = typesById, onOpen = onOpen,
            collectionHits = collectionHits, onOpenCollection = onOpenCollection,
        )
    }
}

@Composable
private fun SearchTplEngineChips(
    engineCounts: Map<String, Int>,
    activeEngine: String,
    total: Int,
    onEngine: (String) -> Unit,
) {
    if (engineCounts.isEmpty()) return
    LazyRow(
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        item {
            SearchTplChip(
                label = tr("All") + " · " + total,
                selected = activeEngine.isBlank(),
                onClick = { onEngine("") },
            )
        }
        items(engineCounts.entries.toList(), key = { "eng-${it.key}" }) { entry ->
            SearchTplChip(
                label = entry.key + " · " + entry.value,
                selected = activeEngine == entry.key,
                onClick = { onEngine(if (activeEngine == entry.key) "" else entry.key) },
            )
        }
    }
}

@Composable
private fun SearchTplChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val accent = MaterialTheme.colorScheme.primary
    Box(
        Modifier.clip(RoundedCornerShape(50))
            .background(if (selected) accent.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            .border(if (selected) 1.5.dp else 1.dp, if (selected) accent else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.38f), RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SearchTplTag(text: String) {
    Box(
        Modifier.clip(RoundedCornerShape(6.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
            .padding(horizontal = 6.dp, vertical = 2.dp),
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SearchTplCollectionRail(
    hits: List<CollectionsRepository.CollectionHit>,
    onOpen: (CollectionsRepository.CollectionHit) -> Unit,
) {
    if (hits.isEmpty()) return
    Column(Modifier.fillMaxWidth().padding(top = 4.dp)) {
        Text(
            tr("From your collections"),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(hits.distinctBy { it.item.uniqueId + "|" + it.label }, key = { "ch-${it.item.uniqueId}-${it.label}" }) { hit ->
                Row(
                    Modifier.width(196.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                        .clickable { onOpen(hit) }
                        .padding(7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(Modifier.width(36.dp).aspectRatio(2f / 3f).clip(RoundedCornerShape(6.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh)) {
                        AsyncImage(
                            model = Artwork.model(hit.item),
                            contentDescription = hit.item.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    Column(Modifier.weight(1f)) {
                        Text(hit.item.title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, maxLines = 2, minLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(hit.label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, maxLines = 1, minLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

// ── 1. Command Palette: spotlight header + numbered unified single-line rows ──

@Composable
private fun SearchCommandPalette(
    query: String,
    visible: List<MediaItem>,
    totalResults: Int,
    engineCounts: Map<String, Int>,
    activeEngine: String,
    onEngine: (String) -> Unit,
    namesById: Map<String, String>,
    typesById: Map<String, String>,
    onOpen: (MediaItem) -> Unit,
    collectionHits: List<CollectionsRepository.CollectionHit>,
    onOpenCollection: (CollectionsRepository.CollectionHit) -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    Column(Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Brush.horizontalGradient(listOf(Color(0xFF111827), accent.copy(alpha = 0.16f))))
                .border(1.dp, accent.copy(alpha = 0.30f), RoundedCornerShape(18.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text("COMMAND RESULTS", fontSize = 8.5.sp, fontWeight = FontWeight.Black, color = accent, letterSpacing = 1.5.sp)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "“$query”",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Black,
                    maxLines = 2,
                    modifier = Modifier.weight(1f),
                )
                Box(
                    Modifier.clip(RoundedCornerShape(50)).background(accent)
                        .padding(horizontal = 9.dp, vertical = 4.dp),
                ) {
                    Text("${visible.size} / $totalResults", fontSize = 10.sp, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onPrimary)
                }
            }
        }
        SearchTplEngineChips(engineCounts, activeEngine, totalResults, onEngine)
        SearchTplCollectionRail(collectionHits, onOpenCollection)
        LazyColumn(
            Modifier.fillMaxWidth().weight(1f),
            contentPadding = PaddingValues(top = 4.dp, bottom = LocalTaskbarInset.current + 16.dp),
        ) {
            itemsIndexed(visible, key = { _, it -> "cmd-${it.uniqueId}" }) { idx, item ->
                val provider = namesById[item.providerId] ?: item.providerId
                Row(
                    Modifier.fillMaxWidth().scrollReveal(RevealAxis.Vertical).padding(horizontal = 14.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.36f))
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.38f), RoundedCornerShape(14.dp))
                        .clickable { onOpen(item) }
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(11.dp),
                ) {
                    Text(
                        "%02d".format(idx + 1),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Black,
                        color = accent,
                        modifier = Modifier.width(26.dp),
                    )
                    Box(Modifier.width(46.dp).aspectRatio(2f / 3f).clip(RoundedCornerShape(8.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh)) {
                        AsyncImage(model = Artwork.model(item), contentDescription = item.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(item.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 2, minLines = 2, overflow = TextOverflow.Ellipsis)
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (provider.isNotBlank()) SearchTplTag(provider)
                            typesById[item.providerId]?.takeIf { it.isNotBlank() }?.let { SearchTplTag(it) }
                            item.year?.let { SearchTplTag(it.toString()) }
                        }
                    }
                }
            }
            if (visible.isEmpty()) {
                item {
                    Text(
                        tr("Nothing matches the active engine or filters."),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                    )
                }
            }
        }
    }
}

// ── 2. Canvas Posters: full-bleed tight 4-column poster mosaic ──

@Composable
private fun SearchCanvasPosters(
    visible: List<MediaItem>,
    engineCounts: Map<String, Int>,
    activeEngine: String,
    onEngine: (String) -> Unit,
    onOpen: (MediaItem) -> Unit,
    collectionHits: List<CollectionsRepository.CollectionHit>,
    onOpenCollection: (CollectionsRepository.CollectionHit) -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        SearchTplEngineChips(engineCounts, activeEngine, visible.size, onEngine)
        SearchTplCollectionRail(collectionHits, onOpenCollection)
        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            modifier = Modifier.fillMaxWidth().weight(1f),
            contentPadding = PaddingValues(
                start = 3.dp, end = 3.dp, top = 4.dp,
                bottom = LocalTaskbarInset.current + 12.dp,
            ),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            gridItems(visible, key = { "canvas-${it.uniqueId}" }) { item ->
                Box(
                    Modifier.fillMaxWidth().aspectRatio(2f / 3f)
                        .clip(RoundedCornerShape(4.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .clickable { onOpen(item) },
                ) {
                    AsyncImage(model = Artwork.model(item), contentDescription = item.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.55f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.86f))))
                    Text(
                        item.title,
                        fontSize = 8.sp,
                        lineHeight = 9.5.sp,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.align(Alignment.BottomStart).padding(4.dp),
                    )
                }
            }
        }
    }
}

// ── 3. Split Browser: provider rail on the left + result list on the right ──

@Composable
private fun SearchSplitBrowser(
    query: String,
    visible: List<MediaItem>,
    totalResults: Int,
    engineCounts: Map<String, Int>,
    activeEngine: String,
    onEngine: (String) -> Unit,
    namesById: Map<String, String>,
    typesById: Map<String, String>,
    onOpen: (MediaItem) -> Unit,
) {
    var pickedProvider by remember(visible) { mutableStateOf<String?>(null) }
    val grouped = visible.groupBy { it.providerId }
    val shown = pickedProvider?.let { pid -> grouped[pid].orEmpty() } ?: visible
    Row(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.width(112.dp).fillMaxHeight()
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.30f)),
            contentPadding = PaddingValues(vertical = 8.dp),
        ) {
            item {
                SearchTplSideRow(
                    label = tr("All"),
                    count = visible.size,
                    selected = pickedProvider == null,
                    onClick = { pickedProvider = null },
                )
            }
            items(grouped.entries.toList(), key = { "side-${it.key}" }) { entry ->
                SearchTplSideRow(
                    label = namesById[entry.key] ?: entry.key,
                    count = entry.value.size,
                    selected = pickedProvider == entry.key,
                    onClick = { pickedProvider = if (pickedProvider == entry.key) null else entry.key },
                )
            }
        }
        Column(Modifier.weight(1f).fillMaxHeight()) {
            Column(Modifier.padding(start = 12.dp, end = 10.dp, top = 8.dp, bottom = 2.dp)) {
                Text(
                    query.ifBlank { tr("Browse") },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Black,
                    maxLines = 2,
                )
                Text(
                    "${shown.size} / $totalResults",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            SearchTplEngineChips(engineCounts, activeEngine, totalResults, onEngine)
            LazyColumn(
                Modifier.fillMaxWidth().weight(1f),
                contentPadding = PaddingValues(start = 10.dp, end = 10.dp, bottom = LocalTaskbarInset.current + 14.dp),
            ) {
                items(shown, key = { "split-${it.uniqueId}" }) { item ->
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 4.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.32f))
                            .clickable { onOpen(item) }
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                    ) {
                        Box(Modifier.width(54.dp).aspectRatio(2f / 3f).clip(RoundedCornerShape(8.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh)) {
                            AsyncImage(model = Artwork.model(item), contentDescription = item.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(item.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 2, minLines = 2, overflow = TextOverflow.Ellipsis)
                            (namesById[item.providerId] ?: item.providerId).takeIf { it.isNotBlank() }?.let {
                                Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                                typesById[item.providerId]?.takeIf { it.isNotBlank() }?.let { SearchTplTag(it) }
                                item.year?.let { SearchTplTag(it.toString()) }
                            }
                        }
                    }
                }
                if (shown.isEmpty()) {
                    item {
                        Text(
                            tr("Nothing matches the active engine or filters."),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 16.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchTplSideRow(label: String, count: Int, selected: Boolean, onClick: () -> Unit) {
    val accent = MaterialTheme.colorScheme.primary
    Column(
        Modifier.fillMaxWidth()
            .background(if (selected) accent.copy(alpha = 0.18f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Black else FontWeight.SemiBold,
            color = if (selected) accent else MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            "$count",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

// ── 4. Stream Cards: large 16:9 media cards with metadata ──

@Composable
private fun SearchStreamCards(
    query: String,
    visible: List<MediaItem>,
    totalResults: Int,
    engineCounts: Map<String, Int>,
    activeEngine: String,
    onEngine: (String) -> Unit,
    namesById: Map<String, String>,
    typesById: Map<String, String>,
    onOpen: (MediaItem) -> Unit,
    collectionHits: List<CollectionsRepository.CollectionHit>,
    onOpenCollection: (CollectionsRepository.CollectionHit) -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = LocalTaskbarInset.current + 16.dp),
    ) {
        item {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Column(Modifier.weight(1f)) {
                    Text("STREAMING RESULTS", fontSize = 8.5.sp, fontWeight = FontWeight.Black, color = accent, letterSpacing = 1.4.sp)
                    Text(
                        query.ifBlank { tr("Search") },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Black,
                        maxLines = 2,
                    )
                }
                Box(
                    Modifier.clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                        .padding(horizontal = 9.dp, vertical = 5.dp),
                ) {
                    Text("${visible.size} / $totalResults", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }
            }
        }
        item { SearchTplEngineChips(engineCounts, activeEngine, totalResults, onEngine) }
        if (collectionHits.isNotEmpty()) {
            item { SearchTplCollectionRail(collectionHits, onOpenCollection) }
        }
        items(visible, key = { "stream-${it.uniqueId}" }) { item ->
            val provider = namesById[item.providerId] ?: item.providerId
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 7.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.38f))
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.38f), RoundedCornerShape(18.dp))
                    .clickable { onOpen(item) },
            ) {
                Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(18.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh)) {
                    AsyncImage(
                        model = Artwork.tvHeroModel(item).first ?: Artwork.model(item),
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.45f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.82f))))
                    if (provider.isNotBlank()) {
                        Box(
                            Modifier.align(Alignment.BottomStart).padding(10.dp).clip(RoundedCornerShape(50))
                                .background(Color.Black.copy(alpha = 0.62f)).padding(horizontal = 9.dp, vertical = 4.dp),
                        ) { Text(provider, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1) }
                    }
                    item.rating?.takeIf { it > 0.0 }?.let { r ->
                        Box(
                            Modifier.align(Alignment.TopEnd).padding(10.dp).clip(RoundedCornerShape(50))
                                .background(accent).padding(horizontal = 9.dp, vertical = 4.dp),
                        ) { Text("★ %.1f".format(r), fontSize = 10.sp, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onPrimary) }
                    }
                }
                Row(
                    Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(item.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, maxLines = 2, minLines = 2, overflow = TextOverflow.Ellipsis)
                        val meta = listOfNotNull(
                            item.year?.toString(),
                            typesById[item.providerId]?.takeIf { it.isNotBlank() },
                            item.rawType?.uppercase()?.takeIf { it.isNotBlank() },
                        ).joinToString(" · ")
                        if (meta.isNotEmpty()) {
                            Text(meta, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Box(Modifier.size(38.dp).clip(CircleShape).background(accent), contentAlignment = Alignment.Center) {
                        Text("▶", fontSize = 13.sp, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onPrimary)
                    }
                }
            }
        }
    }
}

// ── 5. Tile Rails: provider tab strip + horizontal poster rails per provider ──

@Composable
private fun SearchTileRails(
    visible: List<MediaItem>,
    engineCounts: Map<String, Int>,
    activeEngine: String,
    onEngine: (String) -> Unit,
    namesById: Map<String, String>,
    onOpen: (MediaItem) -> Unit,
    collectionHits: List<CollectionsRepository.CollectionHit>,
    onOpenCollection: (CollectionsRepository.CollectionHit) -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    val byProvider = visible.groupBy { it.providerId }
    val tabs = listOf("" to visible.size) + byProvider.map { it.key to it.value.size }
    var pickedTab by remember(visible) { mutableStateOf("") }
    val activeTab = if (pickedTab.isBlank() || !byProvider.containsKey(pickedTab)) "" else pickedTab
    val groups = if (activeTab.isBlank()) byProvider else mapOf(activeTab to byProvider.getValue(activeTab))
    Column(Modifier.fillMaxSize()) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(tabs, key = { "tab-${it.first}" }) { (pid, count) ->
                val selected = activeTab == pid
                Box(
                    Modifier.clip(RoundedCornerShape(12.dp))
                        .background(if (selected) accent.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.46f))
                        .border(if (selected) 1.5.dp else 1.dp, if (selected) accent else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.38f), RoundedCornerShape(12.dp))
                        .clickable { pickedTab = pid }
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                ) {
                    Text(
                        (if (pid.isBlank()) tr("All") else namesById[pid] ?: pid) + " · $count",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selected) FontWeight.Black else FontWeight.SemiBold,
                        color = if (selected) accent else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        SearchTplEngineChips(engineCounts, activeEngine, visible.size, onEngine)
        SearchTplCollectionRail(collectionHits, onOpenCollection)
        LazyColumn(
            Modifier.fillMaxWidth().weight(1f),
            contentPadding = PaddingValues(bottom = LocalTaskbarInset.current + 14.dp),
        ) {
            groups.forEach { (pid, hits) ->
                item(key = "rail-hdr-$pid") {
                    Row(
                        Modifier.fillMaxWidth().padding(start = 16.dp, end = 12.dp, top = 10.dp, bottom = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(Modifier.width(4.dp).height(16.dp).clip(RoundedCornerShape(2.dp)).background(accent))
                        Text(
                            namesById[pid] ?: pid,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            "${hits.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                item(key = "rail-row-$pid") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 3.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(hits, key = { "rail-item-$pid-${it.uniqueId}" }) { item ->
                            Column(Modifier.width(116.dp).clickable { onOpen(item) }) {
                                Box(
                                    Modifier.fillMaxWidth().aspectRatio(2f / 3f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.38f), RoundedCornerShape(12.dp)),
                                ) {
                                    AsyncImage(model = Artwork.model(item), contentDescription = item.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                    item.rating?.takeIf { it > 0.0 }?.let { r ->
                                        Box(
                                            Modifier.align(Alignment.TopEnd).padding(4.dp).clip(RoundedCornerShape(5.dp))
                                                .background(Color.Black.copy(alpha = 0.68f)).padding(horizontal = 4.dp, vertical = 1.5.dp),
                                        ) { Text("%.1f".format(r), fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFFD54F)) }
                                    }
                                }
                                Text(
                                    item.title,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 2,
                                    minLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(top = 4.dp),
                                )
                            }
                        }
                    }
                }
            }
            if (groups.isEmpty()) {
                item {
                    Text(
                        tr("Nothing matches the active engine or filters."),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                    )
                }
            }
        }
    }
}
