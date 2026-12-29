package com.hikari.app.ui.screens
import com.hikari.app.ui.components.RevealAxis
import com.hikari.app.ui.components.scrollReveal
import com.hikari.app.i18n.tr

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.sp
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import coil.compose.AsyncImage
import com.hikari.app.HikariApp
import com.hikari.app.data.HistoryEntry
import com.hikari.app.ui.PosterLoader
import com.hikari.app.ui.components.EmptyState
import com.hikari.app.ui.navigation.LocalTaskbarInset
import com.hikari.app.ui.navigation.Routes
import com.hikari.app.ui.premium.PremiumActionPill
import com.hikari.app.ui.premium.PremiumBentoCard
import com.hikari.app.ui.premium.isPremiumUi
import com.hikari.app.tv.tvToggle
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun HistoryScreen(nav: NavHostController, embedded: Boolean = false) {
    val context = LocalContext.current
    val app = context.applicationContext as HikariApp
    val scope = rememberCoroutineScope()

    // Flows must be remembered, not rebuilt inline — a fresh Flow per
    // recomposition makes collectAsState reset to `initial` every time.
    val historyFlow = remember { app.store.historyFlow() }
    val pausedFlow = remember { app.store.historyPausedFlow() }
    val entries by historyFlow.collectAsState(initial = emptyList())
    // Defensive dedupe — a legacy/racing write could leave a duplicate
    // uniqueKey, which would crash this LazyColumn on a duplicate Compose key.
    val shownEntries = remember(entries) { entries.distinctBy { it.uniqueKey } }
    val paused by pausedFlow.collectAsState(initial = false)
    // Manga reading counts as history too (see the shelf below). Read through
    // the manga store's revision so a chapter read elsewhere appears instantly.
    val mangaRev = rememberMangaRevision()
    val hasMangaProgress = remember(mangaRev) { com.hikari.app.manga.MangaStore.progress().isNotEmpty() }

    val msHistCfg = com.hikari.app.customization.HikariCustomStore.config.collectAsState().value
    val msHistTpl = if (msHistCfg.studioHubEnabled && !com.hikari.app.tv.TvMode.current()) {
        msHistCfg.myStuffUiTemplate
    } else com.hikari.app.customization.MyStuffUiTemplate.CLASSIC
    LazyColumn(
        // History position held across visits (see ScrollKeeper).
        state = com.hikari.app.ui.components.keptListState("history"),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 16.dp,
            // Clear of the floating taskbar (0 when there is no bar).
            bottom = LocalTaskbarInset.current + 36.dp,
        )
    ) {
        item {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Inside the merged My Stuff tab the strip already says
                // "History", so only the pause switch stays on this row.
                if (!embedded) {
                    Text(
                        tr("History"),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    Spacer(Modifier.weight(1f))
                }
                Text(
                    tr("Pause history"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Switch(
                    checked = paused,
                    onCheckedChange = { scope.launch { app.store.setHistoryPaused(it) } },
                    // A remote cannot land on a bare Switch at the end of a row
                    // — see [Modifier.tvToggle].
                    modifier = Modifier
                        .padding(start = 8.dp)
                        .tvToggle(paused) { scope.launch { app.store.setHistoryPaused(it) } },
                )
            }
            if (paused) {
                Text(
                    tr("History is paused — new videos won't be added."),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }
            Spacer(Modifier.height(8.dp))
        }
        if (hasMangaProgress) {
            item(key = "history-manga") {
                MangaContinueShelf(nav)
                Spacer(Modifier.height(12.dp))
            }
        }
        if (shownEntries.isEmpty()) {
            item {
                EmptyState(
                    title = tr("No watch history yet"),
                    subtitle = tr("Videos you play will show up here so you can pick up where you left off. ") +
                        (if (paused) "History is currently paused — flip the switch above to start tracking." else "Tap any entry to resume it."),
                    actionLabel = tr("Browse"),
                    action = { Routes.navigateTab(nav, Routes.HOME) }
                )
            }
        } else {
            item {
                if (com.hikari.app.ui.theme.isExpressiveUi() && !com.hikari.app.tv.TvMode.current()) {
                    Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.End) {
                        Row(
                            Modifier
                                .clip(RoundedCornerShape(50))
                                .background(MaterialTheme.colorScheme.errorContainer)
                                .clickable { scope.launch { app.store.clearHistory() } }
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Filled.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.size(16.dp))
                            Text(tr("Clear history"), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onErrorContainer)
                        }
                    }
                } else if (isPremiumUi() && !com.hikari.app.tv.TvMode.current()) {
                    Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.End) {
                        PremiumActionPill(
                            label = tr("Clear history"),
                            icon = Icons.Filled.Delete,
                            primary = false,
                            onClick = { scope.launch { app.store.clearHistory() } },
                        )
                    }
                } else {
                    TextButton(
                        onClick = { scope.launch { app.store.clearHistory() } },
                        modifier = Modifier.padding(bottom = 4.dp)
                    ) {
                        Text(tr("Clear history"), color = MaterialTheme.colorScheme.error)
                    }
                }
            }
            val openHist: (HistoryEntry) -> Unit = { h ->
                Routes.safeNavigate(
                    nav,
                    Routes.detail(
                        providerId = h.providerId,
                        type = h.type,
                        mediaId = h.mediaId,
                        title = h.title,
                        posterUrl = h.posterUrl,
                        episodeId = h.episodeId,
                        startPositionMs = h.positionMs,
                    )
                )
            }
            if (msHistTpl == com.hikari.app.customization.MyStuffUiTemplate.WALL_POSTERS) {
                items(shownEntries.chunked(3), key = { "hp3-" + it.first().uniqueKey }) { trio ->
                    Row(Modifier.fillMaxWidth().padding(bottom = 5.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        trio.forEach { h ->
                            val poster = com.hikari.app.ui.PosterLoader.coverModel(h.posterUrl, h.providerId)
                            Box(Modifier.weight(1f).aspectRatio(0.67f).clip(RoundedCornerShape(8.dp)).background(MaterialTheme.colorScheme.surfaceVariant).clickable { openHist(h) }) {
                                if (poster != null) AsyncImage(model = poster, contentDescription = h.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.88f)))))
                                Text(h.title, fontSize = 9.5.sp, lineHeight = 11.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.align(Alignment.BottomStart).padding(5.dp))
                            }
                        }
                        repeat(3 - trio.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            } else {
            items(shownEntries, key = { it.uniqueKey }) { h ->
                val accent = MaterialTheme.colorScheme.primary
                val poster = com.hikari.app.ui.PosterLoader.coverModel(h.posterUrl, h.providerId)
                when (msHistTpl) {
                    com.hikari.app.customization.MyStuffUiTemplate.EDITORIAL_SHELF -> {
                        Column(Modifier.fillMaxWidth().clickable { openHist(h) }) {
                            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                if (poster != null) AsyncImage(model = poster, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.size(46.dp, 64.dp).clip(RoundedCornerShape(6.dp)))
                                Column(Modifier.weight(1f)) {
                                    Text(h.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    if (h.episodeName.isNotBlank()) Text(h.episodeName, fontSize = 11.sp, color = accent, maxLines = 1)
                                }
                                Text("›", fontSize = 20.sp, color = accent)
                            }
                            androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
                        }
                    }
                    com.hikari.app.customization.MyStuffUiTemplate.COMPACT_LEDGER -> {
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 3.dp).clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.7f))
                                .clickable { openHist(h) }
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (poster != null) AsyncImage(model = poster, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.size(32.dp, 42.dp).clip(RoundedCornerShape(5.dp)))
                            Text(h.title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            if (h.episodeName.isNotBlank()) Text(h.episodeName.take(12), fontSize = 9.5.sp, color = accent, maxLines = 1)
                        }
                    }
                    com.hikari.app.customization.MyStuffUiTemplate.DASHBOARD_CARDS -> {
                        Box(
                            Modifier.fillMaxWidth().padding(vertical = 5.dp).height(106.dp).clip(RoundedCornerShape(18.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .border(1.dp, accent.copy(alpha = 0.24f), RoundedCornerShape(18.dp))
                                .clickable { openHist(h) },
                        ) {
                            if (poster != null) AsyncImage(model = poster, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                            Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(listOf(Color.Black.copy(alpha = 0.88f), Color.Black.copy(alpha = 0.35f)))))
                            Column(Modifier.align(Alignment.CenterStart).padding(14.dp)) {
                                Text(h.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (h.episodeName.isNotBlank()) Text(h.episodeName, style = MaterialTheme.typography.labelSmall, color = accent, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    com.hikari.app.customization.MyStuffUiTemplate.GLASS_HUB -> {
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(22.dp))
                                .background(Brush.horizontalGradient(listOf(accent.copy(alpha = 0.14f), MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f))))
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.38f), RoundedCornerShape(22.dp))
                                .clickable { openHist(h) }
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            if (poster != null) AsyncImage(model = poster, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.size(54.dp, 54.dp).clip(RoundedCornerShape(14.dp)))
                            Column(Modifier.weight(1f)) {
                                Text(h.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (h.episodeName.isNotBlank()) Text(h.episodeName, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                            }
                        }
                    }
                    else -> HistoryRow(
                        h = h,
                        onClick = { openHist(h) },
                        onDelete = { scope.launch { app.store.removeHistory(h.uniqueKey) } },
                    )
                }
            }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun HistoryRow(h: HistoryEntry, onClick: () -> Unit, onDelete: () -> Unit) {
    val prem = (isPremiumUi() || com.hikari.app.ui.theme.isExpressiveUi()) && !com.hikari.app.tv.TvMode.current()
    val inner: @Composable () -> Unit = {
        Row(
            Modifier
                .fillMaxWidth()
                .then(if (!prem) Modifier.clickable(onClick = onClick) else Modifier)
                .padding(horizontal = if (prem) 12.dp else 0.dp, vertical = if (prem) 10.dp else 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val poster = com.hikari.app.ui.PosterLoader.coverModel(h.posterUrl, h.providerId)
            if (poster != null) {
                AsyncImage(
                    model = poster,
                    contentDescription = null,
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(if (prem) 12.dp else 8.dp)),
                    contentScale = ContentScale.Crop
                )
            } else {
                Box(
                    Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(if (prem) 12.dp else 8.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.History,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    h.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val subtitle = buildString {
                    if (h.episodeName.isNotBlank() || h.episodeId.isNotBlank()) {
                        append(h.episodeName.ifBlank { "Episode" })
                        append("  ·  ")
                    }
                    append(progressLine(h))
                }
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    relativeTime(h.watchedAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Filled.Delete,
                    contentDescription = tr("Delete from history"),
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(20.dp)
                )
            }
            Icon(
                Icons.Filled.PlayArrow,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
    if (prem) {
        PremiumBentoCard(
            modifier = Modifier
                .fillMaxWidth()
                .scrollReveal(RevealAxis.Vertical)
                .padding(vertical = 4.dp),
            shape = RoundedCornerShape(18.dp),
            onClick = onClick,
        ) {
            inner()
        }
    } else {
        inner()
    }
}

private fun progressLine(h: HistoryEntry): String {
    if (h.durationMs <= 0L) return "Watched"
    val pct = (h.positionMs * 100 / h.durationMs).coerceIn(0, 100)
    return "${fmtMs(h.positionMs)} / ${fmtMs(h.durationMs)}  ·  $pct%"
}

private fun fmtMs(ms: Long): String {
    val s = ms / 1000
    return String.format(Locale.US, "%d:%02d:%02d", s / 3600, (s % 3600) / 60, s % 60)
}

private fun relativeTime(at: Long): String {
    if (at <= 0L) return ""
    val diff = System.currentTimeMillis() - at
    return when {
        diff < 60_000L -> "just now"
        diff < 3_600_000L -> "${diff / 60_000L} min ago"
        diff < 86_400_000L -> "${diff / 3_600_000L} hr ago"
        else -> "${diff / 86_400_000L} d ago"
    }
}
