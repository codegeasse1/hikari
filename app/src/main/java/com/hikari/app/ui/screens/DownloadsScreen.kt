package com.hikari.app.ui.screens
import com.hikari.app.ui.components.RevealAxis
import com.hikari.app.ui.components.scrollReveal
import com.hikari.app.i18n.tr

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.Brush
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
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import coil.compose.AsyncImage
import com.hikari.app.data.MediaType
import com.hikari.app.download.DownloadKind
import com.hikari.app.download.DownloadStatus
import com.hikari.app.download.DownloadTask
import com.hikari.app.download.DownloadsRepository
import com.hikari.app.player.PlayerActivity
import com.hikari.app.ui.PosterLoader
import com.hikari.app.ui.components.EmptyState
import com.hikari.app.ui.navigation.LocalTaskbarInset
import com.hikari.app.ui.navigation.Routes
import com.hikari.app.ui.premium.PremiumBentoCard
import com.hikari.app.ui.premium.PremiumSectionHeader
import com.hikari.app.ui.premium.isPremiumUi
import org.json.JSONArray
import org.json.JSONObject

@Composable
fun DownloadsScreen(nav: NavHostController, embedded: Boolean = false) {
    val context = LocalContext.current
    val tasks by DownloadsRepository.tasks.collectAsState()
    LaunchedEffect(Unit) { DownloadsRepository.ensureLoaded(context) }

    val active = tasks.filter { it.status != DownloadStatus.DONE }
    val done = tasks.filter { it.status == DownloadStatus.DONE }
    // Untitled-task fallback, read here in the @Composable body: tr() can't
    // run inside LazyColumn's content lambda or groupBy {} below.
    val blankTitle = tr("Video")

    val msDlCfg = com.hikari.app.customization.HikariCustomStore.config.collectAsState().value
    val msDlTpl = if (msDlCfg.studioHubEnabled && !com.hikari.app.tv.TvMode.current()) {
        msDlCfg.myStuffUiTemplate
    } else com.hikari.app.customization.MyStuffUiTemplate.CLASSIC
    val contentMod = when (msDlTpl) {
        com.hikari.app.customization.MyStuffUiTemplate.EDITORIAL_SHELF -> Modifier.fillMaxSize().padding(horizontal = 4.dp)
        com.hikari.app.customization.MyStuffUiTemplate.COMPACT_LEDGER -> Modifier.fillMaxSize()
        else -> Modifier.fillMaxSize()
    }
    LazyColumn(
        // Downloads position held across visits (see ScrollKeeper).
        state = com.hikari.app.ui.components.keptListState("downloads"),
        modifier = contentMod,
        contentPadding = PaddingValues(
            start = if (msDlTpl == com.hikari.app.customization.MyStuffUiTemplate.COMPACT_LEDGER) 10.dp else 16.dp,
            end = if (msDlTpl == com.hikari.app.customization.MyStuffUiTemplate.COMPACT_LEDGER) 10.dp else 16.dp,
            top = 12.dp,
            // Clear of the floating taskbar (0 when there is no bar).
            bottom = LocalTaskbarInset.current + 36.dp,
        )
    ) {
        // Inside the merged My Stuff tab the strip names the section, so the
        // page title is only drawn when this screen stands on its own.
        if (!embedded) {
            item {
                Text(
                    tr("OFFLINE").uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    tr("Downloads"),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Black,
                    letterSpacing = (-0.5).sp,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
            }
        }
        if (tasks.isEmpty()) {
            item {
                EmptyState(
                    title = tr("No downloads yet"),                    subtitle = tr("Tap the Download button while watching a video to save it for " + "offline viewing inside Hikari, or into your phone's Downloads folder."),
                    actionLabel = tr("Browse"),
                    action = { Routes.navigateTab(nav, Routes.HOME) }
                )
            }
        } else {
            if (active.isNotEmpty()) {
                item {
                    if ((isPremiumUi() || com.hikari.app.ui.theme.isExpressiveUi()) && !com.hikari.app.tv.TvMode.current()) {
                        PremiumSectionHeader(tr("In progress"), modifier = Modifier.padding(bottom = 4.dp))
                    } else {
                        Text(
                            tr("In progress"),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }
                }
                val activeGroups = active.distinctBy { it.id }
                    .groupBy { it.title.ifBlank { blankTitle } }
                for ((folder, folderTasks) in activeGroups) {
                    item(key = "active-folder-$folder") {
                        Text(
                            folder,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
                        )
                    }
                    items(folderTasks, key = { "active-" + it.id }) { t ->
                        DownloadRow(t, onDelete = { DownloadsRepository.remove(context, t.id) })
                    }
                }
            }
            if (done.isNotEmpty()) {
                item {
                    if ((isPremiumUi() || com.hikari.app.ui.theme.isExpressiveUi()) && !com.hikari.app.tv.TvMode.current()) {
                        PremiumSectionHeader(
                            tr("Completed"),
                            modifier = Modifier.padding(
                                top = if (active.isEmpty()) 0.dp else 16.dp,
                                bottom = 4.dp,
                            ),
                        )
                    } else {
                        Text(
                            tr("Completed"),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(
                                top = if (active.isEmpty()) 0.dp else 16.dp,
                                bottom = 4.dp
                            )
                        )
                    }
                }
                val doneGroups = done.distinctBy { it.id }
                    .groupBy { it.title.ifBlank { blankTitle } }
                for ((folder, folderTasks) in doneGroups) {
                    item(key = "done-folder-$folder") {
                        Text(
                            folder,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
                        )
                    }
                    items(folderTasks, key = { "done-" + it.id }) { t ->
                        DownloadRow(t, onDelete = { DownloadsRepository.remove(context, t.id) })
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun DownloadRow(t: DownloadTask, onDelete: () -> Unit) {
    val context = LocalContext.current
    // Television rows read white/muted on the black page (desktop language).
    val tvDl = com.hikari.app.tv.TvMode.current()
    val premDl = !tvDl && (isPremiumUi() || com.hikari.app.ui.theme.isExpressiveUi())
    val dlCfg = com.hikari.app.customization.HikariCustomStore.config.collectAsState().value
    val dlTpl = if (dlCfg.studioHubEnabled && !tvDl) dlCfg.myStuffUiTemplate
        else com.hikari.app.customization.MyStuffUiTemplate.CLASSIC
    if (dlTpl == com.hikari.app.customization.MyStuffUiTemplate.EDITORIAL_SHELF) {
        Column(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                val poster = PosterLoader.model(t.poster)
                if (poster != null) AsyncImage(model = poster, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.size(44.dp, 60.dp).clip(RoundedCornerShape(6.dp)))
                Column(Modifier.weight(1f)) {
                    Text(t.episodeLabel.ifBlank { t.title }, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(t.status.name.lowercase().replaceFirstChar { it.uppercase() }, fontSize = 11.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                }
                IconButton(onClick = onDelete) { Icon(Icons.Filled.Delete, contentDescription = tr("Delete"), modifier = Modifier.size(18.dp)) }
            }
            androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
        }
        return
    }
    if (dlTpl == com.hikari.app.customization.MyStuffUiTemplate.COMPACT_LEDGER) {
        Row(
            Modifier.fillMaxWidth().padding(vertical = 3.dp).clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.7f))
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val poster = PosterLoader.model(t.poster)
            if (poster != null) AsyncImage(model = poster, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.size(30.dp, 40.dp).clip(RoundedCornerShape(4.dp)))
            Text(t.episodeLabel.ifBlank { t.title }, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Text(t.status.name.take(4), fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) { Icon(Icons.Filled.Delete, contentDescription = tr("Delete"), modifier = Modifier.size(16.dp)) }
        }
        return
    }
    if (dlTpl == com.hikari.app.customization.MyStuffUiTemplate.GLASS_HUB) {
        val accent = MaterialTheme.colorScheme.primary
        Box(
            Modifier.fillMaxWidth().scrollReveal(RevealAxis.Vertical).padding(vertical = 4.dp).clip(RoundedCornerShape(22.dp))
                .background(Brush.horizontalGradient(listOf(accent.copy(alpha = 0.14f), MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f))))
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.38f), RoundedCornerShape(22.dp))
                .padding(10.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                val poster = PosterLoader.model(t.poster)
                if (poster != null) AsyncImage(model = poster, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.size(54.dp).clip(RoundedCornerShape(14.dp)))
                Column(Modifier.weight(1f)) {
                    Text(t.episodeLabel.ifBlank { t.title }, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(t.status.name.lowercase().replaceFirstChar { it.uppercase() }, fontSize = 11.sp, color = accent, fontWeight = FontWeight.SemiBold)
                }
                IconButton(onClick = onDelete) { Icon(Icons.Filled.Delete, contentDescription = tr("Delete")) }
            }
        }
        return
    }
    if (dlTpl == com.hikari.app.customization.MyStuffUiTemplate.DASHBOARD_CARDS ||
        dlTpl == com.hikari.app.customization.MyStuffUiTemplate.WALL_POSTERS
    ) {
        val accent = MaterialTheme.colorScheme.primary
        Row(
            Modifier.fillMaxWidth().scrollReveal(RevealAxis.Vertical).padding(vertical = 4.dp).clip(RoundedCornerShape(if (dlTpl == com.hikari.app.customization.MyStuffUiTemplate.WALL_POSTERS) 10.dp else 18.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .border(1.dp, accent.copy(alpha = 0.22f), RoundedCornerShape(if (dlTpl == com.hikari.app.customization.MyStuffUiTemplate.WALL_POSTERS) 10.dp else 18.dp))
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val poster = PosterLoader.model(t.poster)
            if (poster != null) AsyncImage(model = poster, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.size(if (dlTpl == com.hikari.app.customization.MyStuffUiTemplate.WALL_POSTERS) 56.dp else 74.dp, 54.dp).clip(RoundedCornerShape(8.dp)))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(t.episodeLabel.ifBlank { t.title }, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Box(Modifier.clip(RoundedCornerShape(50)).background(accent.copy(alpha = 0.18f)).padding(horizontal = 8.dp, vertical = 2.dp)) {
                    Text(t.status.name.lowercase().replaceFirstChar { it.uppercase() }, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = accent)
                }
            }
            IconButton(onClick = onDelete) { Icon(Icons.Filled.Delete, contentDescription = tr("Delete")) }
        }
        return
    }
    val content: @Composable () -> Unit = {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = if (premDl) 12.dp else 0.dp, vertical = if (premDl) 10.dp else 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val poster = PosterLoader.model(t.poster)
            if (poster != null) {
                AsyncImage(
                    model = poster,
                    contentDescription = null,
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(if (premDl) 12.dp else 8.dp)),
                    contentScale = ContentScale.Crop
                )
            } else {
                Box(
                    Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(if (premDl) 12.dp else 8.dp))
                        .background(
                            if (tvDl) com.hikari.app.tv.TvDesktop.SurfaceElevated
                            else MaterialTheme.colorScheme.surfaceVariant
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.Download,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    t.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (tvDl) com.hikari.app.tv.TvDesktop.TextPrimary else Color.Unspecified,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val subtitle = buildString {
                    if (t.episodeLabel.isNotBlank()) append(t.episodeLabel).append("  ·  ")
                    append(t.sourceName.ifBlank { "Server" })
                }
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (tvDl) com.hikari.app.tv.TvDesktop.TextMuted
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    statusLine(t),
                    style = MaterialTheme.typography.labelSmall,
                    color = when (t.status) {
                        DownloadStatus.FAILED -> MaterialTheme.colorScheme.error
                        DownloadStatus.DONE -> MaterialTheme.colorScheme.primary
                        else -> if (tvDl) com.hikari.app.tv.TvDesktop.TextMuted
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (t.status == DownloadStatus.RUNNING ||
                    t.status == DownloadStatus.CONVERTING ||
                    t.status == DownloadStatus.QUEUED ||
                    t.status == DownloadStatus.PAUSED
                ) {
                    Spacer(Modifier.height(6.dp))
                    if (t.status == DownloadStatus.CONVERTING) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    } else if (t.progress > 0f) {
                        LinearProgressIndicator(
                            progress = { t.progress },
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                }
            }
            Spacer(Modifier.width(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                when (t.status) {
                    DownloadStatus.RUNNING, DownloadStatus.QUEUED -> {
                        IconButton(onClick = { DownloadsRepository.pause(context, t.id) }) {
                            Icon(Icons.Filled.Pause, contentDescription = tr("Pause"))
                        }
                    }
                    DownloadStatus.CONVERTING -> {
                        Box(
                            Modifier.size(40.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.dp
                            )
                        }
                    }
                    DownloadStatus.PAUSED -> {
                        IconButton(onClick = { DownloadsRepository.resume(context, t.id) }) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = tr("Resume"))
                        }
                    }
                    DownloadStatus.FAILED -> {
                        IconButton(onClick = { DownloadsRepository.resume(context, t.id) }) {
                            Icon(Icons.Filled.Refresh, contentDescription = tr("Retry"))
                        }
                    }
                    DownloadStatus.DONE -> {
                        if (t.playableOffline) {
                            IconButton(onClick = { playOffline(context, t) }) {
                                Icon(
                                    Icons.Filled.PlayArrow,
                                    contentDescription = tr("Play offline"),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        } else if (t.playableSaved) {
                            IconButton(onClick = { playSaved(context, t) }) {
                                Icon(
                                    Icons.Filled.PlayArrow,
                                    contentDescription = tr("Play"),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        } else {
                            Icon(
                                Icons.Filled.DownloadDone,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            )
                        }
                    }
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Filled.Delete,
                        contentDescription = tr("Delete"),
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
    if (premDl) {
        PremiumBentoCard(
            modifier = Modifier
                .fillMaxWidth()
                .scrollReveal(RevealAxis.Vertical)
                .padding(vertical = 4.dp),
            shape = RoundedCornerShape(18.dp),
        ) {
            content()
        }
    } else {
        content()
    }
}

private fun statusLine(t: DownloadTask): String {
    val pct = (t.progress * 100).toInt()
    return when (t.status) {
        DownloadStatus.QUEUED -> "Queued"
        DownloadStatus.RUNNING -> buildString {
            append("Downloading")
            if (t.progress > 0f) append(" · $pct%")
            if (t.bytesDone > 0 && t.bytesTotal > 0) {
                append(" · ").append(fmtBytes(t.bytesDone)).append(" / ").append(fmtBytes(t.bytesTotal))
            }
            if (t.bytesPerSec > 0L) append(" · ").append(fmtSpeed(t.bytesPerSec))
            if (t.kind == DownloadKind.EXPORT) append("  →  phone storage")
        }
        DownloadStatus.CONVERTING -> buildString {
            append("Converting")
            if (t.kind == DownloadKind.EXPORT) append("  →  phone storage")
        }
        DownloadStatus.PAUSED -> "Paused" + if (t.progress > 0f) " · $pct%" else ""
        DownloadStatus.FAILED -> "Failed" + (t.error?.let { " · $it" } ?: "")
        DownloadStatus.DONE -> when {
            t.kind == DownloadKind.EXPORT && t.playableOffline -> "Saved to Downloads · also available offline"
            t.kind == DownloadKind.EXPORT ->
                "Saved to phone storage (Downloads/Hikari) — tap ▶ to play"
            else -> "Available offline"
        }
    }
}

private fun fmtBytes(b: Long): String {
    if (b <= 0) return "0 B"
    val units = arrayOf("B", "KB", "MB", "GB")
    var v = b.toDouble()
    var i = 0
    while (v >= 1024 && i < units.size - 1) {
        v /= 1024
        i++
    }
    return if (i == 0) "${b} ${units[0]}"
    else String.format(java.util.Locale.US, "%.1f %s", v, units[i])
}

private fun fmtSpeed(bps: Long): String =
    if (bps <= 0L) "" else fmtBytes(bps) + "/s"

private fun parseDownloadSeasonEp(label: String): Pair<Int, Int> {
    val s = label.trim()
    if (s.isBlank()) return 0 to 0
    Regex("(?i)\\bS(\\d{1,3})\\s*E(\\d{1,4})\\b").find(s)?.let { m ->
        return (m.groupValues[1].toIntOrNull() ?: 1) to (m.groupValues[2].toIntOrNull() ?: 0)
    }
    Regex("(?i)\\bseason\\s*(\\d{1,3})\\D{0,10}?(?:episode|ep)\\.?\\s*(\\d{1,4})\\b").find(s)?.let { m ->
        return (m.groupValues[1].toIntOrNull() ?: 1) to (m.groupValues[2].toIntOrNull() ?: 0)
    }
    Regex("(?i)(?:episode|ep\\.?|\\bE)\\s*(\\d{1,4})\\b").find(s)?.let { m ->
        return 1 to (m.groupValues[1].toIntOrNull() ?: 0)
    }
    Regex("^(\\d{1,4})\\b").find(s)?.let { m ->
        return 1 to (m.groupValues[1].toIntOrNull() ?: 0)
    }
    return 0 to 0
}

private fun putDownloadHistoryExtras(intent: Intent, t: DownloadTask) {
    val (season, epNum) = parseDownloadSeasonEp(t.episodeLabel)
    val looksSeries = epNum > 0 || t.episodeId.isNotBlank() || t.episodeLabel.isNotBlank()
    intent.putExtra("isOfflineDownload", true)
    intent.putExtra("histTitle", t.title)
    if (t.providerId.isNotBlank()) intent.putExtra("histProviderId", t.providerId)
    if (t.mediaId.isNotBlank()) intent.putExtra("histMediaId", t.mediaId)
    intent.putExtra("histType", if (looksSeries) MediaType.SERIES.name else MediaType.UNKNOWN.name)
    intent.putExtra("histPoster", PosterLoader.tokenize(t.poster).orEmpty())
    intent.putExtra("histEpisodeId", t.episodeId)
    intent.putExtra("histEpisodeName", t.episodeLabel)
    if (epNum > 0) {
        intent.putExtra("histEpisodeSeason", season.coerceAtLeast(1))
        intent.putExtra("histEpisodeNumber", epNum)
    }
}

private fun playOffline(context: Context, t: DownloadTask) {
    val path = t.localPath ?: return
    val file = java.io.File(path)
    if (!file.exists()) return
    val src = JSONObject()
        .put("name", t.sourceName.ifBlank { "Download" })
        .put("url", Uri.fromFile(file).toString())
        .put("headers", JSONObject())
        .put("isM3u8", path.endsWith(".m3u8", ignoreCase = true))
        .put("isMpd", false)
        .put("isTorrent", false)
        .put("local", true)
        .put("subtitles", JSONArray())
    val payload = JSONArray().put(src).toString()
    val intent = Intent(context, PlayerActivity::class.java).apply {
        putExtra("title", t.title)
        putExtra("sources", payload)
        putExtra("showLoadingBanner", false)
        putDownloadHistoryExtras(this, t)
    }
    runCatching { context.startActivity(intent) }
}

/** Plays an EXPORTED file (a MediaStore content:// URI, or a plain path on
 *  pre-Q) through Hikari's own player, which ships software audio decoders. */
private fun playSaved(context: Context, t: DownloadTask) {
    val saved = t.savedUri ?: return
    if (saved.isBlank()) return
    val uri = when {
        saved.startsWith("content:") || saved.startsWith("file:") -> Uri.parse(saved)
        else -> Uri.fromFile(java.io.File(saved))
    }
    val src = JSONObject()
        .put("name", t.sourceName.ifBlank { "Download" })
        .put("url", uri.toString())
        .put("headers", JSONObject())
        .put("isM3u8", false)
        .put("isMpd", false)
        .put("isTorrent", false)
        .put("local", true)
        .put("subtitles", JSONArray())
    val payload = JSONArray().put(src).toString()
    val intent = Intent(context, PlayerActivity::class.java).apply {
        putExtra("title", t.title)
        putExtra("sources", payload)
        putExtra("showLoadingBanner", false)
        putDownloadHistoryExtras(this, t)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    runCatching { context.startActivity(intent) }
}
