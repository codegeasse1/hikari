package com.hikari.app.ui.screens
import com.hikari.app.ui.components.RevealAxis
import com.hikari.app.ui.components.scrollReveal

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hikari.app.customization.ExtensionsUiTemplate
import com.hikari.app.i18n.tr
import com.hikari.app.ui.components.GlassSearchField
import com.hikari.app.ui.navigation.LocalTaskbarInset

data class ExtEngineItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val badge: String,
    val icon: ImageVector,
    val accent: Color,
    val category: String, // "video" or "manga"
    val onClick: () -> Unit,
)

data class ExtToolItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val badge: String,
    val icon: ImageVector,
    val accent: Color,
    val onClick: () -> Unit,
)

/**
 * Five structurally distinct layouts for the Extensions landing hub.
 * Classic remains untouched inside RepoBrowserView in ExtensionsScreen.kt.
 */
@Composable
fun ExtensionsTemplateHome(
    template: ExtensionsUiTemplate,
    query: String,
    onQueryChange: (String) -> Unit,
    installedCount: Int,
    enabledCount: Int,
    repoCount: Int,
    languageCount: Int,
    updateCount: Int,
    autoUpdateOn: Boolean,
    busy: Boolean,
    busyMsg: String,
    installRunning: Boolean,
    installStopping: Boolean,
    successMsg: String?,
    errorMsg: String?,
    onStopInstall: () -> Unit,
    onOpenUpdatePicker: () -> Unit,
    onUpdateAll: () -> Unit,
    onOpenSources: () -> Unit,
    onOpenAllRepos: () -> Unit,
    onOpenInstalled: () -> Unit,
    onCloneSite: () -> Unit,
    onOpenLanguage: () -> Unit,
    engines: List<ExtEngineItem>,
    tools: List<ExtToolItem>,
    showStatsHeader: Boolean = true,
    showCountsBadge: Boolean = true,
    showToolsSection: Boolean = true,
    compactTiles: Boolean = false,
    cardRadiusDp: Int = 16,
    searchResultsScope: LazyListScope.() -> Unit,
    webviewSitesSlot: @Composable () -> Unit,
) {
    when (template) {
        ExtensionsUiTemplate.BENTO_STORE -> ExtBentoStore(
            query, onQueryChange, installedCount, enabledCount, repoCount, languageCount,
            updateCount, autoUpdateOn, busy, busyMsg, installRunning, installStopping,
            successMsg, errorMsg, onStopInstall, onOpenUpdatePicker, onUpdateAll,
            onOpenSources, onOpenAllRepos, onOpenInstalled, onCloneSite, onOpenLanguage,
            engines, tools, showStatsHeader, showCountsBadge, showToolsSection, compactTiles,
            cardRadiusDp, searchResultsScope, webviewSitesSlot,
        )
        ExtensionsUiTemplate.SPLIT_CONSOLE -> ExtSplitConsole(
            query, onQueryChange, installedCount, enabledCount, repoCount, languageCount,
            updateCount, autoUpdateOn, busy, busyMsg, installRunning, installStopping,
            successMsg, errorMsg, onStopInstall, onOpenUpdatePicker, onUpdateAll,
            onOpenSources, onOpenAllRepos, onOpenInstalled, onCloneSite, onOpenLanguage,
            engines, tools, showStatsHeader, showCountsBadge, showToolsSection, compactTiles,
            cardRadiusDp, searchResultsScope, webviewSitesSlot,
        )
        ExtensionsUiTemplate.COMPACT_MATRIX -> ExtCompactMatrix(
            query, onQueryChange, installedCount, enabledCount, repoCount, languageCount,
            updateCount, autoUpdateOn, busy, busyMsg, installRunning, installStopping,
            successMsg, errorMsg, onStopInstall, onOpenUpdatePicker, onUpdateAll,
            onOpenSources, onOpenAllRepos, onOpenInstalled, onCloneSite, onOpenLanguage,
            engines, tools, showStatsHeader, showCountsBadge, showToolsSection, compactTiles,
            cardRadiusDp, searchResultsScope, webviewSitesSlot,
        )
        ExtensionsUiTemplate.DECK_CARDS -> ExtDeckCards(
            query, onQueryChange, installedCount, enabledCount, repoCount, languageCount,
            updateCount, autoUpdateOn, busy, busyMsg, installRunning, installStopping,
            successMsg, errorMsg, onStopInstall, onOpenUpdatePicker, onUpdateAll,
            onOpenSources, onOpenAllRepos, onOpenInstalled, onCloneSite, onOpenLanguage,
            engines, tools, showStatsHeader, showCountsBadge, showToolsSection, compactTiles,
            cardRadiusDp, searchResultsScope, webviewSitesSlot,
        )
        ExtensionsUiTemplate.CATALOG_LIST -> ExtCatalogList(
            query, onQueryChange, installedCount, enabledCount, repoCount, languageCount,
            updateCount, autoUpdateOn, busy, busyMsg, installRunning, installStopping,
            successMsg, errorMsg, onStopInstall, onOpenUpdatePicker, onUpdateAll,
            onOpenSources, onOpenAllRepos, onOpenInstalled, onCloneSite, onOpenLanguage,
            engines, tools, showStatsHeader, showCountsBadge, showToolsSection, compactTiles,
            cardRadiusDp, searchResultsScope, webviewSitesSlot,
        )
        ExtensionsUiTemplate.CLASSIC -> ExtBentoStore(
            query, onQueryChange, installedCount, enabledCount, repoCount, languageCount,
            updateCount, autoUpdateOn, busy, busyMsg, installRunning, installStopping,
            successMsg, errorMsg, onStopInstall, onOpenUpdatePicker, onUpdateAll,
            onOpenSources, onOpenAllRepos, onOpenInstalled, onCloneSite, onOpenLanguage,
            engines, tools, showStatsHeader, showCountsBadge, showToolsSection, compactTiles,
            cardRadiusDp, searchResultsScope, webviewSitesSlot,
        )
    }
}

@Composable
private fun ExtStatusBanners(
    updateCount: Int,
    autoUpdateOn: Boolean,
    busy: Boolean,
    busyMsg: String,
    installRunning: Boolean,
    installStopping: Boolean,
    successMsg: String?,
    errorMsg: String?,
    shape: RoundedCornerShape,
    onStopInstall: () -> Unit,
    onOpenUpdatePicker: () -> Unit,
    onUpdateAll: () -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    val isExpr = com.hikari.app.ui.theme.isExpressiveUi()
    if (updateCount > 0) {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(if (isExpr) RoundedCornerShape(24.dp) else shape)
                .background(if (isExpr) MaterialTheme.colorScheme.primaryContainer else accent.copy(alpha = 0.14f))
                .then(if (isExpr) Modifier else Modifier.border(1.dp, accent.copy(alpha = 0.36f), shape))
                .clickable(onClick = onOpenUpdatePicker)
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                Modifier
                    .size(if (isExpr) 40.dp else 24.dp)
                    .clip(if (isExpr) com.hikari.app.ui.theme.ExpressiveScallopShape else CircleShape)
                    .background(if (isExpr) MaterialTheme.colorScheme.primary else Color.Transparent),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Filled.Refresh,
                    contentDescription = null,
                    tint = if (isExpr) MaterialTheme.colorScheme.onPrimary else accent,
                    modifier = Modifier.size(if (isExpr) 20.dp else 22.dp),
                )
            }
            Column(Modifier.weight(1f)) {
                Text(
                    "$updateCount ${tr("updates available")}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isExpr) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    if (autoUpdateOn) tr("Auto-update is on") else tr("Tap to pick updates"),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isExpr) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f) else accent,
                )
            }
            Button(
                onClick = onUpdateAll,
                enabled = !busy,
                shape = RoundedCornerShape(50),
            ) {
                Text(tr("Update all"), fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
    if (busy) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            LinearProgressIndicator(Modifier.fillMaxWidth())
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(busyMsg, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                if (installRunning) {
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(onClick = onStopInstall, enabled = !installStopping) {
                        Text(if (installStopping) tr("Stopping…") else tr("Stop"), fontSize = 11.sp)
                    }
                }
            }
        }
    }
    successMsg?.let { Text(it, color = accent, style = MaterialTheme.typography.bodySmall) }
    errorMsg?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
}

// ── 1. App Store Showcase: featured banner + horizontal video engine carousel + store cards ──

@Composable
private fun ExtBentoStore(
    query: String,
    onQueryChange: (String) -> Unit,
    installedCount: Int,
    enabledCount: Int,
    repoCount: Int,
    languageCount: Int,
    updateCount: Int,
    autoUpdateOn: Boolean,
    busy: Boolean,
    busyMsg: String,
    installRunning: Boolean,
    installStopping: Boolean,
    successMsg: String?,
    errorMsg: String?,
    onStopInstall: () -> Unit,
    onOpenUpdatePicker: () -> Unit,
    onUpdateAll: () -> Unit,
    onOpenSources: () -> Unit,
    onOpenAllRepos: () -> Unit,
    onOpenInstalled: () -> Unit,
    onCloneSite: () -> Unit,
    onOpenLanguage: () -> Unit,
    engines: List<ExtEngineItem>,
    tools: List<ExtToolItem>,
    showStatsHeader: Boolean,
    showCountsBadge: Boolean,
    showToolsSection: Boolean,
    compactTiles: Boolean,
    cardRadiusDp: Int,
    searchResultsScope: LazyListScope.() -> Unit,
    webviewSitesSlot: @Composable () -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    val shape = RoundedCornerShape(cardRadiusDp.dp)
    val videoEngines = remember(engines) { engines.filter { it.category == "video" } }
    val mangaEngines = remember(engines) { engines.filter { it.category == "manga" } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 14.dp, bottom = LocalTaskbarInset.current + 26.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "bs-hdr") {
            Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth().scrollReveal(RevealAxis.Vertical), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("EXTENSION STORE", fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 1.6.sp, color = accent)
                        Text(tr("Extensions"), style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Black)
                    }
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                            .clickable(onClick = onOpenLanguage)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Icon(Icons.Filled.Language, contentDescription = null, tint = accent, modifier = Modifier.size(15.dp))
                            Text("$languageCount", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                GlassSearchField(
                    value = query,
                    onValueChange = onQueryChange,
                    placeholder = tr("Search extensions & sources…"),
                    height = 46.dp,
                    modifier = Modifier.fillMaxWidth(),
                )
                ExtStatusBanners(updateCount, autoUpdateOn, busy, busyMsg, installRunning, installStopping, successMsg, errorMsg, shape, onStopInstall, onOpenUpdatePicker, onUpdateAll)
            }
        }
        if (query.isNotBlank()) {
            searchResultsScope()
            return@LazyColumn
        }
        if (showStatsHeader) {
            item(key = "bs-hero") {
                val isExprHero = com.hikari.app.ui.theme.isExpressiveUi()
                val heroShape = RoundedCornerShape(if (isExprHero) 26.dp else (cardRadiusDp + 6).coerceAtMost(28).dp)
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(heroShape)
                        .background(
                            if (isExprHero) Brush.horizontalGradient(listOf(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.primaryContainer))
                            else Brush.horizontalGradient(listOf(accent.copy(alpha = 0.3f), Color(0xFF10131C)))
                        )
                        .then(if (isExprHero) Modifier else Modifier.border(1.dp, accent.copy(alpha = 0.42f), heroShape))
                        .clickable(onClick = onOpenSources)
                        .padding(18.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Box(
                            Modifier.size(54.dp)
                                .clip(if (isExprHero) com.hikari.app.ui.theme.ExpressiveScallopShape else RoundedCornerShape(16.dp))
                                .background(accent),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Filled.Extension, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(28.dp))
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                tr("All sources & management"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Black,
                                color = if (isExprHero) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                "$installedCount ${tr("installed")} · $enabledCount ${tr("active")} · $repoCount ${tr("repos")}",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isExprHero) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = if (isExprHero) MaterialTheme.colorScheme.onPrimaryContainer else accent,
                        )
                    }
                }
            }
        }
        item(key = "bs-pills") {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item { ExtQuickPill(Icons.Filled.Folder, tr("Repos"), if (showCountsBadge) "$repoCount" else null, onOpenAllRepos) }
                item { ExtQuickPill(Icons.Filled.Extension, tr("Installed"), if (showCountsBadge) "$installedCount" else null, onOpenInstalled) }
                item { ExtQuickPill(Icons.Filled.ContentCopy, tr("Clone Site"), null, onCloneSite) }
                item { ExtQuickPill(Icons.Filled.Language, tr("Languages"), if (showCountsBadge) "$languageCount" else null, onOpenLanguage) }
            }
        }
        item(key = "bs-video-carousel") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    tr("Featured Video & Anime"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(videoEngines, key = { "bs-v-${it.id}" }) { eng ->
                        Column(
                            Modifier
                                .width(if (compactTiles) 144.dp else 166.dp)
                                .heightIn(min = if (compactTiles) 122.dp else 136.dp)
                                .scrollReveal(RevealAxis.Horizontal)
                                .clip(if (com.hikari.app.ui.theme.isExpressiveUi()) RoundedCornerShape(24.dp) else shape)
                                .background(
                                    if (com.hikari.app.ui.theme.isExpressiveUi()) Brush.verticalGradient(listOf(MaterialTheme.colorScheme.surfaceContainerLow, MaterialTheme.colorScheme.surfaceContainerLow))
                                    else Brush.verticalGradient(listOf(eng.accent.copy(alpha = 0.24f), MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)))
                                )
                                .then(if (com.hikari.app.ui.theme.isExpressiveUi()) Modifier else Modifier.border(1.dp, eng.accent.copy(alpha = 0.36f), shape))
                                .clickable(onClick = eng.onClick)
                                .padding(14.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    Modifier.size(40.dp)
                                        .clip(if (com.hikari.app.ui.theme.isExpressiveUi()) com.hikari.app.ui.theme.ExpressiveScallopShape else RoundedCornerShape(12.dp))
                                        .background(if (com.hikari.app.ui.theme.isExpressiveUi()) MaterialTheme.colorScheme.primaryContainer else eng.accent.copy(alpha = 0.22f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(eng.icon, contentDescription = null, tint = if (com.hikari.app.ui.theme.isExpressiveUi()) MaterialTheme.colorScheme.onPrimaryContainer else eng.accent, modifier = Modifier.size(20.dp))
                                }
                                Spacer(Modifier.weight(1f))
                                if (showCountsBadge) {
                                    Box(
                                        Modifier.clip(RoundedCornerShape(50)).background(Color.Black.copy(alpha = 0.35f)).padding(horizontal = 7.dp, vertical = 3.dp),
                                    ) {
                                        Text(eng.badge, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = eng.accent)
                                    }
                                }
                            }
                            Text(eng.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Black, maxLines = 2)
                            Text(eng.subtitle, fontSize = 10.5.sp, lineHeight = 13.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 3)
                        }
                    }
                }
            }
        }
        item(key = "bs-manga") {
            Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(tr("Manga & Novels"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                mangaEngines.forEach { eng ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(shape)
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f))
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f), shape)
                            .clickable(onClick = eng.onClick)
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(eng.accent.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(eng.icon, contentDescription = null, tint = eng.accent, modifier = Modifier.size(21.dp))
                        }
                        Column(Modifier.weight(1f)) {
                            Text(eng.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(eng.subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (showCountsBadge) {
                            Box(
                                Modifier.clip(RoundedCornerShape(8.dp)).background(eng.accent.copy(alpha = 0.18f)).padding(horizontal = 9.dp, vertical = 4.dp),
                            ) {
                                Text(eng.badge, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = eng.accent)
                            }
                        }
                    }
                }
            }
        }
        if (showToolsSection) {
            item(key = "bs-tools") {
                Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(tr("Live TV, Scrapers & Web"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    tools.chunked(2).forEach { pair ->
                        Row(
                            Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            pair.forEach { tool ->
                                Column(
                                    Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .clip(shape)
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.38f))
                                        .border(1.dp, tool.accent.copy(alpha = 0.25f), shape)
                                        .clickable(onClick = tool.onClick)
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(tool.icon, contentDescription = null, tint = tool.accent, modifier = Modifier.size(20.dp))
                                    Text(tool.title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, lineHeight = 16.sp, maxLines = 3)
                                    Text(tool.subtitle, fontSize = 10.sp, lineHeight = 13.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, minLines = 2, maxLines = 4)
                                }
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
            item(key = "bs-sites") { webviewSitesSlot() }
        }
    }
}

// ── 2. Split Console: persistent left category rail + right live engine/tool pane ──

@Composable
private fun ExtSplitConsole(
    query: String,
    onQueryChange: (String) -> Unit,
    installedCount: Int,
    enabledCount: Int,
    repoCount: Int,
    languageCount: Int,
    updateCount: Int,
    autoUpdateOn: Boolean,
    busy: Boolean,
    busyMsg: String,
    installRunning: Boolean,
    installStopping: Boolean,
    successMsg: String?,
    errorMsg: String?,
    onStopInstall: () -> Unit,
    onOpenUpdatePicker: () -> Unit,
    onUpdateAll: () -> Unit,
    onOpenSources: () -> Unit,
    onOpenAllRepos: () -> Unit,
    onOpenInstalled: () -> Unit,
    onCloneSite: () -> Unit,
    onOpenLanguage: () -> Unit,
    engines: List<ExtEngineItem>,
    tools: List<ExtToolItem>,
    showStatsHeader: Boolean,
    showCountsBadge: Boolean,
    showToolsSection: Boolean,
    compactTiles: Boolean,
    cardRadiusDp: Int,
    searchResultsScope: LazyListScope.() -> Unit,
    webviewSitesSlot: @Composable () -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    val shape = RoundedCornerShape(cardRadiusDp.dp)
    val videoEngines = remember(engines) { engines.filter { it.category == "video" } }
    val mangaEngines = remember(engines) { engines.filter { it.category == "manga" } }
    val tabs = listOf(
        Triple(tr("All"), engines.size + if (showToolsSection) tools.size else 0, Icons.Filled.Extension),
        Triple(tr("Video"), videoEngines.size, Icons.Filled.Folder),
        Triple(tr("Manga"), mangaEngines.size, Icons.Filled.Language),
        Triple(tr("Tools"), tools.size, Icons.Filled.ContentCopy),
    )
    var picked by remember { mutableIntStateOf(0) }

    Column(Modifier.fillMaxSize()) {
        Column(Modifier.padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 6.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(tr("Extensions Console"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black, modifier = Modifier.weight(1f))
                if (showStatsHeader) {
                    Text("$enabledCount/$installedCount", fontSize = 11.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, color = accent)
                }
            }
            GlassSearchField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = tr("Search extensions & sources…"),
                height = 42.dp,
                modifier = Modifier.fillMaxWidth(),
            )
            ExtStatusBanners(updateCount, autoUpdateOn, busy, busyMsg, installRunning, installStopping, successMsg, errorMsg, shape, onStopInstall, onOpenUpdatePicker, onUpdateAll)
        }
        if (query.isNotBlank()) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = LocalTaskbarInset.current + 20.dp),
            ) {
                searchResultsScope()
            }
            return@Column
        }
        Row(Modifier.weight(1f).fillMaxWidth()) {
            LazyColumn(
                Modifier
                    .width(92.dp)
                    .fillMaxHeight()
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f)),
                contentPadding = PaddingValues(vertical = 10.dp, horizontal = 6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                itemsIndexed(tabs) { idx, (label, count, _) ->
                    val sel = picked == idx
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (sel) accent.copy(alpha = 0.22f) else Color.Transparent)
                            .clickable { picked = idx }
                            .padding(vertical = 10.dp, horizontal = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(label, fontSize = 11.5.sp, fontWeight = if (sel) FontWeight.Black else FontWeight.SemiBold, color = if (sel) accent else MaterialTheme.colorScheme.onSurface)
                        if (showCountsBadge) {
                            Text("$count", fontSize = 9.5.sp, fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                item { HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)) }
                item { ExtRailAction(tr("Sources"), onOpenSources) }
                item { ExtRailAction(tr("Repos"), onOpenAllRepos) }
                item { ExtRailAction(tr("Installed"), onOpenInstalled) }
                item { ExtRailAction(tr("Clone"), onCloneSite) }
                item { ExtRailAction(tr("Lang ($languageCount)"), onOpenLanguage) }
            }
            LazyColumn(
                Modifier.weight(1f).fillMaxHeight(),
                contentPadding = PaddingValues(start = 10.dp, end = 12.dp, top = 8.dp, bottom = LocalTaskbarInset.current + 36.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val showVideo = picked == 0 || picked == 1
                val showManga = picked == 0 || picked == 2
                val showTools = (picked == 0 || picked == 3) && showToolsSection
                if (showVideo) {
                    items(videoEngines, key = { "sc-v-${it.id}" }) { eng ->
                        ExtConsoleRow(eng.title, eng.subtitle, eng.badge, eng.icon, eng.accent, showCountsBadge, compactTiles, shape, eng.onClick)
                    }
                }
                if (showManga) {
                    items(mangaEngines, key = { "sc-m-${it.id}" }) { eng ->
                        ExtConsoleRow(eng.title, eng.subtitle, eng.badge, eng.icon, eng.accent, showCountsBadge, compactTiles, shape, eng.onClick)
                    }
                }
                if (showTools) {
                    items(tools, key = { "sc-t-${it.id}" }) { tool ->
                        ExtConsoleRow(tool.title, tool.subtitle, tool.badge, tool.icon, tool.accent, showCountsBadge, compactTiles, shape, tool.onClick)
                    }
                    item(key = "sc-sites") { webviewSitesSlot() }
                }
            }
        }
    }
}

// ── 3. Dense Matrix: 2-column compact matrix tiles + hairline tool ledger ──

@Composable
private fun ExtCompactMatrix(
    query: String,
    onQueryChange: (String) -> Unit,
    installedCount: Int,
    enabledCount: Int,
    repoCount: Int,
    languageCount: Int,
    updateCount: Int,
    autoUpdateOn: Boolean,
    busy: Boolean,
    busyMsg: String,
    installRunning: Boolean,
    installStopping: Boolean,
    successMsg: String?,
    errorMsg: String?,
    onStopInstall: () -> Unit,
    onOpenUpdatePicker: () -> Unit,
    onUpdateAll: () -> Unit,
    onOpenSources: () -> Unit,
    onOpenAllRepos: () -> Unit,
    onOpenInstalled: () -> Unit,
    onCloneSite: () -> Unit,
    onOpenLanguage: () -> Unit,
    engines: List<ExtEngineItem>,
    tools: List<ExtToolItem>,
    showStatsHeader: Boolean,
    showCountsBadge: Boolean,
    showToolsSection: Boolean,
    compactTiles: Boolean,
    cardRadiusDp: Int,
    searchResultsScope: LazyListScope.() -> Unit,
    webviewSitesSlot: @Composable () -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    val isExpr = com.hikari.app.ui.theme.isExpressiveUi()
    val shape = if (isExpr) RoundedCornerShape(24.dp) else RoundedCornerShape(cardRadiusDp.dp)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 12.dp,
            end = 12.dp,
            top = 12.dp,
            bottom = LocalTaskbarInset.current + 36.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "mx-hdr") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(tr("Extensions"), style = if (isExpr) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black, maxLines = 1, modifier = Modifier.weight(1f))
                    if (showStatsHeader) {
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            ExtMiniStat("$installedCount", "INST", accent)
                            ExtMiniStat("$enabledCount", "ON", if (isExpr) MaterialTheme.colorScheme.secondary else Color(0xFF10B981))
                            ExtMiniStat("$repoCount", "REPO", if (isExpr) MaterialTheme.colorScheme.tertiary else Color(0xFF38BDF8))
                        }
                    }
                }
                GlassSearchField(
                    value = query,
                    onValueChange = onQueryChange,
                    placeholder = tr("Filter engines & repos…"),
                    height = 42.dp,
                    modifier = Modifier.fillMaxWidth(),
                )
                ExtStatusBanners(updateCount, autoUpdateOn, busy, busyMsg, installRunning, installStopping, successMsg, errorMsg, shape, onStopInstall, onOpenUpdatePicker, onUpdateAll)
            }
        }
        if (query.isNotBlank()) {
            searchResultsScope()
            return@LazyColumn
        }
        item(key = "mx-bar") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ExtMatrixAction(tr("Manage"), Modifier.weight(1f), accent, onOpenSources)
                ExtMatrixAction(tr("Repos"), Modifier.weight(1f), MaterialTheme.colorScheme.onSurface, onOpenAllRepos)
                ExtMatrixAction(tr("Installed"), Modifier.weight(1f), MaterialTheme.colorScheme.onSurface, onOpenInstalled)
                ExtMatrixAction(tr("Clone"), Modifier.weight(1f), MaterialTheme.colorScheme.onSurface, onCloneSite)
            }
        }
        engines.chunked(2).forEachIndexed { rIdx, pair ->
            item(key = "mx-row-$rIdx") {
                Row(
                    Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    pair.forEach { eng ->
                        Row(
                            Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(shape)
                                .background(if (isExpr) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f))
                                .then(if (isExpr) Modifier else Modifier.border(1.dp, eng.accent.copy(alpha = 0.25f), shape))
                                .clickable(onClick = eng.onClick)
                                .padding(horizontal = 12.dp, vertical = if (isExpr) 13.dp else if (compactTiles) 8.dp else 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                Modifier
                                    .size(if (isExpr) 40.dp else 30.dp)
                                    .clip(if (isExpr) com.hikari.app.ui.theme.ExpressiveScallopShape else RoundedCornerShape(8.dp))
                                    .background(if (isExpr) MaterialTheme.colorScheme.primaryContainer else eng.accent.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    eng.icon,
                                    contentDescription = null,
                                    tint = if (isExpr) MaterialTheme.colorScheme.onPrimaryContainer else eng.accent,
                                    modifier = Modifier.size(if (isExpr) 20.dp else 16.dp),
                                )
                            }
                            Column(Modifier.weight(1f)) {
                                Text(
                                    eng.title,
                                    fontSize = if (isExpr) 13.sp else 12.sp,
                                    lineHeight = 16.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (showCountsBadge) {
                                    Text(
                                        eng.badge,
                                        fontSize = 10.sp,
                                        color = if (isExpr) MaterialTheme.colorScheme.onSurfaceVariant else eng.accent,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
        item(key = "mx-lang") {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.34f))
                    .clickable(onClick = onOpenLanguage)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(Icons.Filled.Language, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                Text(tr("Source language"), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Text("$languageCount", fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = accent)
            }
        }
        if (showToolsSection) {
            item(key = "mx-tools") {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.34f))
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f), shape),
                ) {
                    tools.forEachIndexed { idx, tool ->
                        if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f), thickness = 0.5.dp)
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable(onClick = tool.onClick)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(tool.icon, contentDescription = null, tint = tool.accent, modifier = Modifier.size(18.dp))
                            Text(tool.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            if (showCountsBadge && tool.badge.isNotBlank()) {
                                Text(tool.badge, fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            item(key = "mx-sites") { webviewSitesSlot() }
        }
    }
}

// ── 4. Layered Decks: segmented category tabs + oversized deck cards ──

@Composable
private fun ExtDeckCards(
    query: String,
    onQueryChange: (String) -> Unit,
    installedCount: Int,
    enabledCount: Int,
    repoCount: Int,
    languageCount: Int,
    updateCount: Int,
    autoUpdateOn: Boolean,
    busy: Boolean,
    busyMsg: String,
    installRunning: Boolean,
    installStopping: Boolean,
    successMsg: String?,
    errorMsg: String?,
    onStopInstall: () -> Unit,
    onOpenUpdatePicker: () -> Unit,
    onUpdateAll: () -> Unit,
    onOpenSources: () -> Unit,
    onOpenAllRepos: () -> Unit,
    onOpenInstalled: () -> Unit,
    onCloneSite: () -> Unit,
    onOpenLanguage: () -> Unit,
    engines: List<ExtEngineItem>,
    tools: List<ExtToolItem>,
    showStatsHeader: Boolean,
    showCountsBadge: Boolean,
    showToolsSection: Boolean,
    compactTiles: Boolean,
    cardRadiusDp: Int,
    searchResultsScope: LazyListScope.() -> Unit,
    webviewSitesSlot: @Composable () -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    val shape = RoundedCornerShape((cardRadiusDp + 4).coerceAtMost(26).dp)
    val categories = if (showToolsSection) listOf(tr("Video & Anime"), tr("Manga & Novels"), tr("Tools & Web"))
    else listOf(tr("Video & Anime"), tr("Manga & Novels"))
    var activeTab by remember { mutableIntStateOf(0) }
    val safeTab = activeTab.coerceIn(0, categories.lastIndex)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 14.dp,
            bottom = LocalTaskbarInset.current + 26.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "dk-hdr") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(tr("Source Decks"), style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Black)
                if (showStatsHeader) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ExtDeckKpi("$installedCount", tr("Installed"), Modifier.weight(1f), accent, onOpenInstalled)
                        ExtDeckKpi("$enabledCount", tr("Active"), Modifier.weight(1f), Color(0xFF10B981), onOpenSources)
                        ExtDeckKpi("$repoCount", tr("Repos"), Modifier.weight(1f), Color(0xFF38BDF8), onOpenAllRepos)
                    }
                }
                GlassSearchField(
                    value = query,
                    onValueChange = onQueryChange,
                    placeholder = tr("Search extensions & sources…"),
                    height = 46.dp,
                    modifier = Modifier.fillMaxWidth(),
                )
                ExtStatusBanners(updateCount, autoUpdateOn, busy, busyMsg, installRunning, installStopping, successMsg, errorMsg, shape, onStopInstall, onOpenUpdatePicker, onUpdateAll)
            }
        }
        if (query.isNotBlank()) {
            searchResultsScope()
            return@LazyColumn
        }
        item(key = "dk-tabs") {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(if (com.hikari.app.ui.theme.isExpressiveUi()) RoundedCornerShape(50) else RoundedCornerShape(14.dp))
                    .background(if (com.hikari.app.ui.theme.isExpressiveUi()) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                categories.forEachIndexed { idx, label ->
                    val sel = idx == safeTab
                    Box(
                        Modifier
                            .weight(1f)
                            .clip(if (com.hikari.app.ui.theme.isExpressiveUi()) RoundedCornerShape(50) else RoundedCornerShape(11.dp))
                            .background(
                                if (sel) (if (com.hikari.app.ui.theme.isExpressiveUi()) MaterialTheme.colorScheme.primaryContainer else accent)
                                else Color.Transparent
                            )
                            .clickable { activeTab = idx }
                            .padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            label,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (sel) (if (com.hikari.app.ui.theme.isExpressiveUi()) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onPrimary)
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
        if (safeTab == 0 || safeTab == 1) {
            val shown = engines.filter { it.category == if (safeTab == 0) "video" else "manga" }
            items(shown, key = { "dk-e-${it.id}" }) { eng ->
                val isExprDk = com.hikari.app.ui.theme.isExpressiveUi()
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(if (isExprDk) RoundedCornerShape(24.dp) else shape)
                        .background(
                            if (isExprDk) Brush.horizontalGradient(listOf(MaterialTheme.colorScheme.surfaceContainerLow, MaterialTheme.colorScheme.surfaceContainerLow))
                            else Brush.horizontalGradient(listOf(eng.accent.copy(alpha = 0.22f), MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)))
                        )
                        .then(if (isExprDk) Modifier else Modifier.border(1.dp, eng.accent.copy(alpha = 0.32f), shape))
                        .clickable(onClick = eng.onClick)
                        .padding(if (compactTiles) 14.dp else 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        Modifier.size(48.dp)
                            .clip(if (isExprDk) com.hikari.app.ui.theme.ExpressiveScallopShape else RoundedCornerShape(15.dp))
                            .background(if (isExprDk) MaterialTheme.colorScheme.primaryContainer else eng.accent.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(eng.icon, contentDescription = null, tint = eng.accent, modifier = Modifier.size(25.dp))
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(eng.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
                        Text(eng.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (showCountsBadge) {
                        Box(
                            Modifier.clip(RoundedCornerShape(50)).background(Color.Black.copy(alpha = 0.32f)).padding(horizontal = 10.dp, vertical = 5.dp),
                        ) {
                            Text(eng.badge, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = eng.accent)
                        }
                    }
                }
            }
        } else {
            item(key = "dk-actions") {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExtQuickPill(Icons.Filled.ContentCopy, tr("Clone Site"), null, onCloneSite)
                    ExtQuickPill(Icons.Filled.Language, tr("Languages"), "$languageCount", onOpenLanguage)
                }
            }
            items(tools, key = { "dk-t-${it.id}" }) { tool ->
                ExtConsoleRow(tool.title, tool.subtitle, tool.badge, tool.icon, tool.accent, showCountsBadge, compactTiles, shape, tool.onClick)
            }
            item(key = "dk-sites") { webviewSitesSlot() }
        }
    }
}

// ── 5. Editorial Ledger: KPI masthead + quick pills + numbered hairline rows ──

@Composable
private fun ExtCatalogList(
    query: String,
    onQueryChange: (String) -> Unit,
    installedCount: Int,
    enabledCount: Int,
    repoCount: Int,
    languageCount: Int,
    updateCount: Int,
    autoUpdateOn: Boolean,
    busy: Boolean,
    busyMsg: String,
    installRunning: Boolean,
    installStopping: Boolean,
    successMsg: String?,
    errorMsg: String?,
    onStopInstall: () -> Unit,
    onOpenUpdatePicker: () -> Unit,
    onUpdateAll: () -> Unit,
    onOpenSources: () -> Unit,
    onOpenAllRepos: () -> Unit,
    onOpenInstalled: () -> Unit,
    onCloneSite: () -> Unit,
    onOpenLanguage: () -> Unit,
    engines: List<ExtEngineItem>,
    tools: List<ExtToolItem>,
    showStatsHeader: Boolean,
    showCountsBadge: Boolean,
    showToolsSection: Boolean,
    compactTiles: Boolean,
    cardRadiusDp: Int,
    searchResultsScope: LazyListScope.() -> Unit,
    webviewSitesSlot: @Composable () -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    val shape = RoundedCornerShape(cardRadiusDp.dp)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 16.dp,
            bottom = LocalTaskbarInset.current + 26.dp,
        ),
    ) {
        item(key = "cl-hdr") {
            Column(Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
                Text("EXTENSIONS // CATALOG", fontSize = 9.5.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, letterSpacing = 1.8.sp, color = accent)
                if (showStatsHeader) {
                    Row(Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        ExtLedgerStat("$installedCount", "INSTALLED")
                        ExtLedgerStat("$enabledCount", "ENABLED")
                        ExtLedgerStat("$repoCount", "REPOS")
                        ExtLedgerStat("$languageCount", "LANGS")
                    }
                }
                HorizontalDivider(color = accent, thickness = 1.5.dp)
                Spacer(Modifier.height(10.dp))
                GlassSearchField(
                    value = query,
                    onValueChange = onQueryChange,
                    placeholder = tr("Search catalog…"),
                    height = 42.dp,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                ExtStatusBanners(updateCount, autoUpdateOn, busy, busyMsg, installRunning, installStopping, successMsg, errorMsg, shape, onStopInstall, onOpenUpdatePicker, onUpdateAll)
            }
        }
        if (query.isNotBlank()) {
            searchResultsScope()
            return@LazyColumn
        }
        item(key = "cl-quick") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 10.dp)) {
                item { ExtQuickPill(Icons.Filled.Extension, tr("Manage All"), null, onOpenSources) }
                item { ExtQuickPill(Icons.Filled.Folder, tr("Repos"), null, onOpenAllRepos) }
                item { ExtQuickPill(Icons.Filled.Extension, tr("Installed"), null, onOpenInstalled) }
                item { ExtQuickPill(Icons.Filled.ContentCopy, tr("Clone"), null, onCloneSite) }
                item { ExtQuickPill(Icons.Filled.Language, tr("Language"), null, onOpenLanguage) }
            }
        }
        item(key = "cl-ehdr") {
            Text("— ENGINES", fontSize = 9.5.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp, bottom = 4.dp))
        }
        itemsIndexed(engines, key = { _, it -> "cl-e-${it.id}" }) { idx, eng ->
            Column(Modifier.fillMaxWidth().clickable(onClick = eng.onClick)) {
                Row(
                    Modifier.fillMaxWidth().padding(vertical = if (compactTiles) 8.dp else 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text("%02d".format(idx + 1), fontSize = 12.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black, color = eng.accent, modifier = Modifier.width(24.dp))
                    Column(Modifier.weight(1f)) {
                        Text(eng.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(eng.subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 3)
                    }
                    if (showCountsBadge) {
                        Text(eng.badge, fontSize = 10.5.sp, fontFamily = FontFamily.Monospace, color = accent)
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f), thickness = 0.5.dp)
            }
        }
        if (showToolsSection) {
            item(key = "cl-thdr") {
                Text("— TOOLS & WEB", fontSize = 9.5.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 14.dp, bottom = 4.dp))
            }
            itemsIndexed(tools, key = { _, it -> "cl-t-${it.id}" }) { idx, tool ->
                Column(Modifier.fillMaxWidth().clickable(onClick = tool.onClick)) {
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = if (compactTiles) 8.dp else 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text("T${idx + 1}", fontSize = 11.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, color = tool.accent, modifier = Modifier.width(24.dp))
                        Column(Modifier.weight(1f)) {
                            Text(tool.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                            Text(tool.subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 3)
                        }
                        Text("→", fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.22f), thickness = 0.5.dp)
                }
            }
            item(key = "cl-sites") {
                Spacer(Modifier.height(10.dp))
                webviewSitesSlot()
            }
        }
    }
}

@Composable
private fun ExtQuickPill(icon: ImageVector, label: String, badge: String?, onClick: () -> Unit) {
    val accent = MaterialTheme.colorScheme.primary
    val isExpr = com.hikari.app.ui.theme.isExpressiveUi()
    Row(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(if (isExpr) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            .then(if (isExpr) Modifier else Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f), RoundedCornerShape(50)))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(15.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 1)
        if (!badge.isNullOrBlank()) {
            Text(badge, fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = accent)
        }
    }
}

@Composable
private fun ExtRailAction(label: String, onClick: () -> Unit) {
    Text(
        label,
        fontSize = 10.sp,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        maxLines = 2,
        lineHeight = 12.sp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 7.dp, horizontal = 4.dp),
    )
}

@Composable
private fun ExtConsoleRow(
    title: String,
    subtitle: String,
    badge: String,
    icon: ImageVector,
    accent: Color,
    showCountsBadge: Boolean,
    compactTiles: Boolean,
    shape: RoundedCornerShape,
    onClick: () -> Unit,
) {
    val isExpr = com.hikari.app.ui.theme.isExpressiveUi()
    val rowShape = if (isExpr) RoundedCornerShape(22.dp) else shape
    Row(
        Modifier
            .fillMaxWidth()
            .clip(rowShape)
            .background(if (isExpr) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
            .then(if (isExpr) Modifier else Modifier.border(1.dp, accent.copy(alpha = 0.22f), rowShape))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = if (compactTiles) 9.dp else 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            Modifier.size(36.dp)
                .clip(if (isExpr) com.hikari.app.ui.theme.ExpressiveScallopShape else RoundedCornerShape(10.dp))
                .background(if (isExpr) MaterialTheme.colorScheme.primaryContainer else accent.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (isExpr) MaterialTheme.colorScheme.onPrimaryContainer else accent,
                modifier = Modifier.size(18.dp),
            )
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, lineHeight = 16.sp, maxLines = 3)
            Text(subtitle, fontSize = 10.sp, lineHeight = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 4)
        }
        if (showCountsBadge && badge.isNotBlank()) {
            Box(
                Modifier.clip(RoundedCornerShape(6.dp)).background(accent.copy(alpha = 0.16f)).padding(horizontal = 7.dp, vertical = 3.dp),
            ) {
                Text(badge, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = accent, maxLines = 1)
            }
        }
    }
}

@Composable
private fun ExtMiniStat(value: String, label: String, color: Color) {
    val isExpr = com.hikari.app.ui.theme.isExpressiveUi()
    Column(
        Modifier
            .clip(RoundedCornerShape(if (isExpr) 14.dp else 8.dp))
            .background(if (isExpr) MaterialTheme.colorScheme.surfaceContainerLow else color.copy(alpha = 0.15f))
            .padding(horizontal = if (isExpr) 9.dp else 7.dp, vertical = if (isExpr) 5.dp else 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            value,
            fontSize = 11.sp,
            fontWeight = FontWeight.Black,
            fontFamily = if (isExpr) FontFamily.Default else FontFamily.Monospace,
            color = if (isExpr) MaterialTheme.colorScheme.primary else color,
            maxLines = 1,
            softWrap = false,
        )
        Text(
            label,
            fontSize = 7.5.sp,
            fontWeight = FontWeight.Bold,
            color = if (isExpr) MaterialTheme.colorScheme.onSurfaceVariant else color.copy(alpha = 0.8f),
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
private fun ExtMatrixAction(label: String, modifier: Modifier, color: Color, onClick: () -> Unit) {
    val isExpr = com.hikari.app.ui.theme.isExpressiveUi()
    val isAccent = color == MaterialTheme.colorScheme.primary
    Box(
        modifier
            .clip(if (isExpr) RoundedCornerShape(50) else RoundedCornerShape(10.dp))
            .background(
                when {
                    isExpr && isAccent -> MaterialTheme.colorScheme.primaryContainer
                    isExpr -> MaterialTheme.colorScheme.surfaceContainerLow
                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f)
                }
            )
            .clickable(onClick = onClick)
            .padding(vertical = if (isExpr) 10.dp else 8.dp, horizontal = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            fontSize = if (isExpr) 11.5.sp else 10.5.sp,
            fontWeight = FontWeight.Bold,
            color = if (isExpr && isAccent) MaterialTheme.colorScheme.onPrimaryContainer else if (isExpr) MaterialTheme.colorScheme.onSurface else color,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ExtDeckKpi(value: String, label: String, modifier: Modifier, color: Color, onClick: () -> Unit) {
    val isExpr = com.hikari.app.ui.theme.isExpressiveUi()
    Column(
        modifier
            .clip(RoundedCornerShape(if (isExpr) 22.dp else 14.dp))
            .background(if (isExpr) MaterialTheme.colorScheme.surfaceContainerLow else color.copy(alpha = 0.14f))
            .then(if (isExpr) Modifier else Modifier.border(1.dp, color.copy(alpha = 0.32f), RoundedCornerShape(14.dp)))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black, color = if (isExpr) MaterialTheme.colorScheme.primary else color)
        Text(label, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ExtLedgerStat(value: String, label: String) {
    Column {
        Text(value, fontSize = 22.sp, fontWeight = FontWeight.Black, fontFamily = FontFamily.Monospace)
        Text(label, fontSize = 8.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/**
 * Shared structural card shell applied to ALL Extensions sub-pages
 * (CloudStream repos, plugin lists, installed extensions, auto sites, webview sites)
 * so picking any Extensions UI template transforms the entire section end-to-end.
 */
@Composable
fun ExtSubPageCard(
    template: ExtensionsUiTemplate,
    cardRadiusDp: Int,
    compact: Boolean,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    val clickMod = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
    if (com.hikari.app.ui.theme.isExpressiveUi()) {
        val shape = RoundedCornerShape(24.dp)
        Column(
            modifier
                .clip(shape)
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .then(clickMod),
            content = content,
        )
        return
    }
    when (template) {
        ExtensionsUiTemplate.BENTO_STORE -> {
            val shape = RoundedCornerShape(cardRadiusDp.dp)
            Column(
                modifier
                    .clip(shape)
                    .background(
                        Brush.verticalGradient(
                            listOf(accent.copy(alpha = 0.11f), MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)),
                        ),
                    )
                    .border(1.dp, accent.copy(alpha = 0.28f), shape)
                    .then(clickMod),
                content = content,
            )
        }
        ExtensionsUiTemplate.SPLIT_CONSOLE -> {
            val shape = RoundedCornerShape((cardRadiusDp / 2).coerceAtLeast(6).dp)
            Row(
                modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
                    .clip(shape)
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.34f))
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f), shape)
                    .then(clickMod),
            ) {
                Box(Modifier.width(3.5.dp).fillMaxHeight().background(accent.copy(alpha = 0.85f)))
                Column(Modifier.weight(1f), content = content)
            }
        }
        ExtensionsUiTemplate.COMPACT_MATRIX -> {
            val shape = RoundedCornerShape(6.dp)
            Column(
                modifier
                    .clip(shape)
                    .background(Color(0xFF0B0E14).copy(alpha = 0.85f))
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f), shape)
                    .then(clickMod)
                    .padding(vertical = if (compact) 0.dp else 1.dp),
                content = content,
            )
        }
        ExtensionsUiTemplate.DECK_CARDS -> {
            val shape = RoundedCornerShape((cardRadiusDp + 6).coerceAtMost(26).dp)
            Column(
                modifier
                    .clip(shape)
                    .background(
                        Brush.horizontalGradient(
                            listOf(accent.copy(alpha = 0.16f), MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.40f)),
                        ),
                    )
                    .border(1.2.dp, accent.copy(alpha = 0.34f), shape)
                    .then(clickMod),
            ) {
                content()
                Box(Modifier.fillMaxWidth().height(2.5.dp).background(Brush.horizontalGradient(listOf(accent.copy(alpha = 0.7f), Color.Transparent))))
            }
        }
        ExtensionsUiTemplate.CATALOG_LIST -> {
            Column(
                modifier
                    .fillMaxWidth()
                    .then(clickMod),
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.width(2.dp).height(26.dp).background(accent.copy(alpha = 0.75f)))
                    Column(Modifier.weight(1f), content = content)
                }
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f),
                    thickness = 0.6.dp,
                )
            }
        }
        ExtensionsUiTemplate.CLASSIC -> {
            val shape = RoundedCornerShape(cardRadiusDp.dp)
            Column(
                modifier
                    .clip(shape)
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f))
                    .then(clickMod),
                content = content,
            )
        }
    }
}

/**
 * Sub-page accent banner strip injected at the top of Extensions sub-screens
 * (repos list, plugin list, installed list, sources overview) when a non-classic
 * Extensions UI template is active.
 */
@Composable
fun ExtSubPageStyleStrip(
    template: ExtensionsUiTemplate,
    title: String,
    badge: String = "",
) {
    if (template == ExtensionsUiTemplate.CLASSIC) return
    val accent = MaterialTheme.colorScheme.primary
    when (template) {
        ExtensionsUiTemplate.BENTO_STORE -> Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 2.dp)
                .clip(RoundedCornerShape(50))
                .background(accent.copy(alpha = 0.12f))
                .border(1.dp, accent.copy(alpha = 0.28f), RoundedCornerShape(50))
                .padding(horizontal = 12.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("STORE // ${title.uppercase()}", fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 1.2.sp, color = accent, maxLines = 2, modifier = Modifier.weight(1f))
            if (badge.isNotBlank()) Text(badge, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = accent)
        }
        ExtensionsUiTemplate.SPLIT_CONSOLE -> Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 2.dp)
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f))
                .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("CONSOLE > ${title.uppercase()}", fontSize = 9.5.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, color = accent, maxLines = 2, modifier = Modifier.weight(1f))
            if (badge.isNotBlank()) Text("[$badge]", fontSize = 9.sp, fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        ExtensionsUiTemplate.COMPACT_MATRIX -> Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(Modifier.size(6.dp).background(accent))
            Text(title.uppercase(), fontSize = 9.5.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, modifier = Modifier.weight(1f))
            if (badge.isNotBlank()) Text(badge, fontSize = 9.sp, fontFamily = FontFamily.Monospace, color = accent)
        }
        ExtensionsUiTemplate.DECK_CARDS -> Box(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 3.dp)
                .height(3.dp)
                .clip(RoundedCornerShape(50))
                .background(Brush.horizontalGradient(listOf(accent, accent.copy(alpha = 0.2f), Color.Transparent))),
        )
        ExtensionsUiTemplate.CATALOG_LIST -> Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 2.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("// ${title.uppercase()}", fontSize = 9.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp, color = accent, maxLines = 2, modifier = Modifier.weight(1f))
                if (badge.isNotBlank()) Text(badge, fontSize = 9.sp, fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(3.dp))
            HorizontalDivider(color = accent, thickness = 1.dp)
        }
        ExtensionsUiTemplate.CLASSIC -> Unit
    }
}
