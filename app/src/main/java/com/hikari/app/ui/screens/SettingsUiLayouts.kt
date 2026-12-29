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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwitchAccount
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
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
import com.hikari.app.customization.SettingsUiTemplate
import com.hikari.app.i18n.tr
import com.hikari.app.ui.components.GlassSearchField
import com.hikari.app.ui.navigation.LocalTaskbarInset

data class SettingsFolderItem(
    val key: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color,
    val destructive: Boolean = false,
    val badge: String? = null,
    val onClick: () -> Unit,
)

data class SettingsGroupItem(
    val title: String,
    val icon: ImageVector,
    val items: List<SettingsFolderItem>,
)

data class SettingsSearchHitItem(
    val key: String,
    val title: String,
    val path: String,
    val icon: ImageVector,
    val onClick: () -> Unit,
)

/**
 * Five structurally distinct layouts for the Settings main index page.
 * Classic remains untouched inside SettingsScreen.kt.
 */
@Composable
fun SettingsTemplateIndex(
    template: SettingsUiTemplate,
    query: String,
    onQueryChange: (String) -> Unit,
    searchHits: List<SettingsSearchHitItem>,
    themeLabel: String,
    accentLabel: String,
    activeProfileName: String?,
    groups: List<SettingsGroupItem>,
    allItems: List<SettingsFolderItem>,
    onOpenProfiles: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenStudioHub: () -> Unit,
    showQuickControls: Boolean = true,
    showSearchBar: Boolean = true,
    showSubtitles: Boolean = true,
    compactRows: Boolean = false,
    cornerRadiusDp: Int = 18,
    quickControlsContent: @Composable () -> Unit = {},
) {
    when (template) {
        SettingsUiTemplate.IOS_GROUPED -> SettingsIosGrouped(
            query, onQueryChange, searchHits, themeLabel, accentLabel, activeProfileName,
            groups, onOpenProfiles, onOpenStats, onOpenStudioHub,
            showQuickControls, showSearchBar, showSubtitles, compactRows, cornerRadiusDp, quickControlsContent,
        )
        SettingsUiTemplate.BENTO_DASH -> SettingsBentoDash(
            query, onQueryChange, searchHits, themeLabel, accentLabel, activeProfileName,
            groups, onOpenProfiles, onOpenStats, onOpenStudioHub,
            showQuickControls, showSearchBar, showSubtitles, compactRows, cornerRadiusDp, quickControlsContent,
        )
        SettingsUiTemplate.SIDE_RAIL -> SettingsSideRail(
            query, onQueryChange, searchHits, themeLabel, accentLabel, activeProfileName,
            groups, onOpenProfiles, onOpenStats, onOpenStudioHub,
            showQuickControls, showSearchBar, showSubtitles, compactRows, cornerRadiusDp, quickControlsContent,
        )
        SettingsUiTemplate.COMPACT_INDEX -> SettingsCompactIndex(
            query, onQueryChange, searchHits, themeLabel, accentLabel, activeProfileName,
            groups, allItems, onOpenProfiles, onOpenStats, onOpenStudioHub,
            showQuickControls, showSearchBar, showSubtitles, compactRows, quickControlsContent,
        )
        SettingsUiTemplate.ICON_GRID -> SettingsIconGrid(
            query, onQueryChange, searchHits, themeLabel, accentLabel, activeProfileName,
            groups, onOpenProfiles, onOpenStats, onOpenStudioHub,
            showQuickControls, showSearchBar, showSubtitles, cornerRadiusDp, quickControlsContent,
        )
        SettingsUiTemplate.CLASSIC -> SettingsIosGrouped(
            query, onQueryChange, searchHits, themeLabel, accentLabel, activeProfileName,
            groups, onOpenProfiles, onOpenStats, onOpenStudioHub,
            showQuickControls, showSearchBar, showSubtitles, compactRows, cornerRadiusDp, quickControlsContent,
        )
    }
}

@Composable
private fun SettingsSearchResultsList(
    hits: List<SettingsSearchHitItem>,
    cornerRadiusDp: Int,
) {
    val shape = RoundedCornerShape(cornerRadiusDp.dp)
    if (hits.isEmpty()) {
        Text(
            tr("No settings match that search"),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 14.dp),
        )
        return
    }
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f), shape),
    ) {
        hits.forEachIndexed { i, hit ->
            if (i > 0) {
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f),
                    modifier = Modifier.padding(start = 54.dp, end = 12.dp),
                )
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable(onClick = hit.onClick)
                    .padding(horizontal = 12.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(hit.icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(17.dp))
                }
                Column(Modifier.weight(1f)) {
                    Text(tr(hit.title), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 2)
                    Text(tr(hit.path), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                }
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

// ── 1. iOS-style Inset Grouped Cards ──

@Composable
private fun SettingsIosGrouped(
    query: String,
    onQueryChange: (String) -> Unit,
    searchHits: List<SettingsSearchHitItem>,
    themeLabel: String,
    accentLabel: String,
    activeProfileName: String?,
    groups: List<SettingsGroupItem>,
    onOpenProfiles: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenStudioHub: () -> Unit,
    showQuickControls: Boolean,
    showSearchBar: Boolean,
    showSubtitles: Boolean,
    compactRows: Boolean,
    cornerRadiusDp: Int,
    quickControlsContent: @Composable () -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    val shape = RoundedCornerShape(cornerRadiusDp.dp)
    val rowPadV = if (compactRows) 9.dp else 13.dp

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 16.dp,
            bottom = LocalTaskbarInset.current + 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "ios-hdr") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    tr("Settings"),
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold,
                )
                if (showSearchBar) {
                    GlassSearchField(
                        value = query,
                        onValueChange = onQueryChange,
                        placeholder = tr("Search settings"),
                        height = 46.dp,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
        if (query.isNotBlank()) {
            item(key = "ios-search") { SettingsSearchResultsList(searchHits, cornerRadiusDp) }
        } else {
            // Profile & quick pill card
            item(key = "ios-profile") {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f), shape)
                        .clickable(onClick = onOpenProfiles)
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(accent, accent.copy(alpha = 0.55f)))),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            (activeProfileName ?: "H").take(1).uppercase(),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            activeProfileName ?: tr("Default Profile"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            "$themeLabel · $accentLabel",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (showQuickControls) {
                item(key = "ios-quick") { quickControlsContent() }
            }
            groups.forEachIndexed { gIdx, group ->
                item(key = "ios-g-$gIdx") {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            tr(group.title).uppercase(),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.9.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 6.dp),
                        )
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .clip(shape)
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f))
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f), shape),
                        ) {
                            group.items.forEachIndexed { idx, item ->
                                if (idx > 0) {
                                    HorizontalDivider(
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f),
                                        modifier = Modifier.padding(start = 58.dp),
                                    )
                                }
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .clickable(onClick = item.onClick)
                                        .padding(horizontal = 14.dp, vertical = rowPadV),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Box(
                                        Modifier
                                            .size(32.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (item.destructive) Color(0xFFEF4444) else item.accent),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(item.icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                    }
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            tr(item.title),
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.Medium,
                                            color = if (item.destructive) Color(0xFFEF4444) else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 2,
                                        )
                                        if (showSubtitles && item.subtitle.isNotBlank()) {
                                            Text(
                                                tr(item.subtitle),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 3,
                                            )
                                        }
                                    }
                                    item.badge?.let { b ->
                                        Text(b, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))
                                }
                            }
                        }
                    }
                }
            }
            // Extra shortcuts footer
            item(key = "ios-extra") {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SettingsPillShortcut(Icons.Filled.BarChart, tr("Stats"), Modifier.weight(1f), onOpenStats)
                    SettingsPillShortcut(Icons.Filled.Tune, tr("Studio Hub"), Modifier.weight(1f), onOpenStudioHub)
                }
            }
        }
    }
}

// ── 2. Bento Dashboard: hero card + 2×2 action tiles + 2-column category cards ──

@Composable
private fun SettingsBentoDash(
    query: String,
    onQueryChange: (String) -> Unit,
    searchHits: List<SettingsSearchHitItem>,
    themeLabel: String,
    accentLabel: String,
    activeProfileName: String?,
    groups: List<SettingsGroupItem>,
    onOpenProfiles: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenStudioHub: () -> Unit,
    showQuickControls: Boolean,
    showSearchBar: Boolean,
    showSubtitles: Boolean,
    compactRows: Boolean,
    cornerRadiusDp: Int,
    quickControlsContent: @Composable () -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    val shape = RoundedCornerShape(cornerRadiusDp.dp)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 14.dp,
            end = 14.dp,
            top = 14.dp,
            bottom = LocalTaskbarInset.current + 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "bento-s-hero") {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape((cornerRadiusDp + 6).coerceAtMost(28).dp))
                    .background(Brush.linearGradient(listOf(accent.copy(alpha = 0.28f), MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))))
                    .border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape((cornerRadiusDp + 6).coerceAtMost(28).dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("HIKARI CONTROL", fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 1.6.sp, color = accent)
                        Text(tr("Control Hub"), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black)
                        Text("$themeLabel · $accentLabel", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .background(accent)
                            .clickable(onClick = onOpenStudioHub)
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                    ) {
                        Text(tr("Studio"), fontSize = 11.5.sp, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onPrimary)
                    }
                }
                if (showSearchBar) {
                    GlassSearchField(
                        value = query,
                        onValueChange = onQueryChange,
                        placeholder = tr("Search settings…"),
                        height = 44.dp,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
        if (query.isNotBlank()) {
            item(key = "bento-s-search") { SettingsSearchResultsList(searchHits, cornerRadiusDp) }
        } else {
            item(key = "bento-s-actions") {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SettingsBentoStatTile(Icons.Filled.SwitchAccount, tr("Profile"), activeProfileName ?: tr("Default"), accent, shape, Modifier.weight(1f), onOpenProfiles)
                    SettingsBentoStatTile(Icons.Filled.BarChart, tr("Stats"), tr("Watch time"), Color(0xFF10B981), shape, Modifier.weight(1f), onOpenStats)
                }
            }
            if (showQuickControls) {
                item(key = "bento-s-quick") { quickControlsContent() }
            }
            groups.forEachIndexed { gIdx, group ->
                item(key = "bento-sg-$gIdx") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            Icon(group.icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                            Text(tr(group.title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                            Spacer(Modifier.weight(1f))
                            Text("${group.items.size}", fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        group.items.chunked(2).forEach { pair ->
                            Row(
                                Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                pair.forEach { item ->
                                    Column(
                                        Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .clip(shape)
                                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f))
                                            .border(1.dp, if (item.destructive) Color(0xFFEF4444).copy(alpha = 0.3f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f), shape)
                                            .clickable(onClick = item.onClick)
                                            .padding(if (compactRows) 11.dp else 14.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Box(
                                            Modifier
                                                .size(34.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background((if (item.destructive) Color(0xFFEF4444) else item.accent).copy(alpha = 0.2f)),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(item.icon, contentDescription = null, tint = if (item.destructive) Color(0xFFEF4444) else item.accent, modifier = Modifier.size(18.dp))
                                        }
                                        Text(
                                            tr(item.title),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            lineHeight = 16.sp,
                                            minLines = 1,
                                            maxLines = 3,
                                        )
                                        if (showSubtitles) {
                                            Text(
                                                tr(item.subtitle),
                                                fontSize = 10.5.sp,
                                                lineHeight = 13.5.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                minLines = 2,
                                                maxLines = 4,
                                            )
                                        }
                                    }
                                }
                                if (pair.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

// ── 3. Split Rail: persistent left category rail + right scrollable folder pane ──

@Composable
private fun SettingsSideRail(
    query: String,
    onQueryChange: (String) -> Unit,
    searchHits: List<SettingsSearchHitItem>,
    themeLabel: String,
    accentLabel: String,
    activeProfileName: String?,
    groups: List<SettingsGroupItem>,
    onOpenProfiles: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenStudioHub: () -> Unit,
    showQuickControls: Boolean,
    showSearchBar: Boolean,
    showSubtitles: Boolean,
    compactRows: Boolean,
    cornerRadiusDp: Int,
    quickControlsContent: @Composable () -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    val shape = RoundedCornerShape(cornerRadiusDp.dp)
    var activeGroup by remember { mutableIntStateOf(0) }
    val safeIdx = activeGroup.coerceIn(0, (groups.size - 1).coerceAtLeast(0))
    val current = groups.getOrNull(safeIdx)

    Row(Modifier.fillMaxSize()) {
        // Left vertical category rail
        LazyColumn(
            Modifier
                .width(86.dp)
                .fillMaxHeight()
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f)),
            contentPadding = PaddingValues(top = 16.dp, bottom = LocalTaskbarInset.current + 16.dp, start = 6.dp, end = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            itemsIndexed(groups, key = { idx, g -> "sr-g-$idx-${g.title}" }) { idx, group ->
                val sel = idx == safeIdx
                Column(
                    Modifier
                        .fillMaxWidth().scrollReveal(RevealAxis.Vertical)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (sel) accent.copy(alpha = 0.2f) else Color.Transparent)
                        .border(if (sel) 1.dp else 0.dp, if (sel) accent.copy(alpha = 0.45f) else Color.Transparent, RoundedCornerShape(14.dp))
                        .clickable { activeGroup = idx }
                        .padding(vertical = 10.dp, horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        group.icon,
                        contentDescription = null,
                        tint = if (sel) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        tr(group.title).substringBefore(" ").substringBefore("&").trim(),
                        fontSize = 9.5.sp,
                        fontWeight = if (sel) FontWeight.Black else FontWeight.Medium,
                        color = if (sel) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        lineHeight = 11.5.sp,
                        textAlign = TextAlign.Center,
                    )
                }
            }
            item(key = "sr-stats-btn") {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onOpenStats)
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(Icons.Filled.BarChart, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                    Text(tr("Stats"), fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            item(key = "sr-prof-btn") {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onOpenProfiles)
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(Icons.Filled.SwitchAccount, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                    Text(activeProfileName ?: tr("Profile"), fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, textAlign = TextAlign.Center)
                }
            }
        }
        // Right detail pane
        LazyColumn(
            Modifier.weight(1f).fillMaxHeight(),
            contentPadding = PaddingValues(
                start = 12.dp,
                end = 14.dp,
                top = 16.dp,
                bottom = LocalTaskbarInset.current + 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "sr-hdr") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                current?.let { tr(it.title) } ?: tr("Settings"),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Black,
                                maxLines = 2,
                            )
                            Text(
                                "$themeLabel · $accentLabel",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(accent.copy(alpha = 0.16f))
                                .clickable(onClick = onOpenStudioHub)
                                .padding(horizontal = 9.dp, vertical = 6.dp),
                        ) {
                            Icon(Icons.Filled.Tune, contentDescription = tr("Studio Hub"), tint = accent, modifier = Modifier.size(16.dp))
                        }
                    }
                    if (showSearchBar) {
                        GlassSearchField(
                            value = query,
                            onValueChange = onQueryChange,
                            placeholder = tr("Search all…"),
                            height = 42.dp,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
            if (query.isNotBlank()) {
                item(key = "sr-search") { SettingsSearchResultsList(searchHits, cornerRadiusDp) }
            } else {
                if (showQuickControls && safeIdx == 0) {
                    item(key = "sr-quick") { quickControlsContent() }
                }
                current?.let { grp ->
                    items(grp.items, key = { "sr-i-${it.key}" }) { item ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(shape)
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f), shape)
                                .clickable(onClick = item.onClick)
                                .padding(horizontal = 12.dp, vertical = if (compactRows) 10.dp else 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background((if (item.destructive) Color(0xFFEF4444) else item.accent).copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(item.icon, contentDescription = null, tint = if (item.destructive) Color(0xFFEF4444) else item.accent, modifier = Modifier.size(19.dp))
                            }
                            Column(Modifier.weight(1f)) {
                                Text(
                                    tr(item.title),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (item.destructive) Color(0xFFEF4444) else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 3,
                                )
                                if (showSubtitles && item.subtitle.isNotBlank()) {
                                    Text(
                                        tr(item.subtitle),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 4,
                                    )
                                }
                            }
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

// ── 4. Minimal Index: editorial numbered hairline ledger rows ──

@Composable
private fun SettingsCompactIndex(
    query: String,
    onQueryChange: (String) -> Unit,
    searchHits: List<SettingsSearchHitItem>,
    themeLabel: String,
    accentLabel: String,
    activeProfileName: String?,
    groups: List<SettingsGroupItem>,
    allItems: List<SettingsFolderItem>,
    onOpenProfiles: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenStudioHub: () -> Unit,
    showQuickControls: Boolean,
    showSearchBar: Boolean,
    showSubtitles: Boolean,
    compactRows: Boolean,
    quickControlsContent: @Composable () -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 18.dp,
            bottom = LocalTaskbarInset.current + 24.dp,
        ),
    ) {
        item(key = "idx-hdr") {
            Column(Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
                Text(
                    "SYSTEM // ${allItems.size} MODULES",
                    fontSize = 9.5.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.6.sp,
                    color = accent,
                )
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                    Text(tr("Index"), style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Black, modifier = Modifier.weight(1f))
                    Text("$themeLabel / $accentLabel", fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = accent, thickness = 1.5.dp)
                if (showSearchBar) {
                    Spacer(Modifier.height(10.dp))
                    GlassSearchField(
                        value = query,
                        onValueChange = onQueryChange,
                        placeholder = tr("Filter index…"),
                        height = 42.dp,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
        if (query.isNotBlank()) {
            item(key = "idx-search") { SettingsSearchResultsList(searchHits, 8) }
        } else {
            item(key = "idx-links") {
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Text("[${tr("STUDIO")}]", fontSize = 11.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, color = accent, modifier = Modifier.clickable(onClick = onOpenStudioHub))
                    Text("[${tr("STATS")}]", fontSize = 11.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, color = accent, modifier = Modifier.clickable(onClick = onOpenStats))
                    Text("[${(activeProfileName ?: tr("PROFILE")).uppercase()}]", fontSize = 11.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, color = accent, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.clickable(onClick = onOpenProfiles))
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
            }
            if (showQuickControls) {
                item(key = "idx-quick") {
                    Spacer(Modifier.height(8.dp))
                    quickControlsContent()
                    Spacer(Modifier.height(8.dp))
                }
            }
            var counter = 0
            groups.forEachIndexed { gIdx, group ->
                item(key = "idx-gh-$gIdx") {
                    Text(
                        "— ${tr(group.title).uppercase()}",
                        fontSize = 9.5.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.4.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 14.dp, bottom = 4.dp),
                    )
                }
                group.items.forEach { item ->
                    val num = ++counter
                    item(key = "idx-r-${item.key}") {
                        Column(Modifier.fillMaxWidth().clickable(onClick = item.onClick)) {
                            Row(
                                Modifier.fillMaxWidth().padding(vertical = if (compactRows) 8.dp else 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Text(
                                    "%02d".format(num),
                                    fontSize = 12.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    color = if (item.destructive) Color(0xFFEF4444) else accent,
                                    modifier = Modifier.width(24.dp),
                                )
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        tr(item.title),
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (item.destructive) Color(0xFFEF4444) else MaterialTheme.colorScheme.onSurface,
                                    )
                                    if (showSubtitles && item.subtitle.isNotBlank()) {
                                        Text(
                                            tr(item.subtitle),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 3,
                                        )
                                    }
                                }
                                Text(
                                    "→",
                                    fontSize = 14.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.22f), thickness = 0.5.dp)
                        }
                    }
                }
            }
        }
    }
}

// ── 5. App Grid: 3-column visual launcher grid with utility pill strip ──

@Composable
private fun SettingsIconGrid(
    query: String,
    onQueryChange: (String) -> Unit,
    searchHits: List<SettingsSearchHitItem>,
    themeLabel: String,
    accentLabel: String,
    activeProfileName: String?,
    groups: List<SettingsGroupItem>,
    onOpenProfiles: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenStudioHub: () -> Unit,
    showQuickControls: Boolean,
    showSearchBar: Boolean,
    showSubtitles: Boolean,
    cornerRadiusDp: Int,
    quickControlsContent: @Composable () -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    var searchOpen by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 14.dp,
            end = 14.dp,
            top = 16.dp,
            bottom = LocalTaskbarInset.current + 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "grid-hdr") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(tr("Preferences"), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black)
                        Text("$themeLabel · $accentLabel", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (showSearchBar) {
                        Box(
                            Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(if (searchOpen) accent else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                                .clickable { searchOpen = !searchOpen },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Filled.Search, contentDescription = tr("Search"), tint = if (searchOpen) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(19.dp))
                        }
                    }
                }
                if (showSearchBar && (searchOpen || query.isNotBlank())) {
                    GlassSearchField(
                        value = query,
                        onValueChange = onQueryChange,
                        placeholder = tr("Search settings…"),
                        height = 44.dp,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item { SettingsGridChip(Icons.Filled.Tune, tr("Studio Hub"), onOpenStudioHub) }
                    item { SettingsGridChip(Icons.Filled.BarChart, tr("Stats"), onOpenStats) }
                    item { SettingsGridChip(Icons.Filled.SwitchAccount, activeProfileName ?: tr("Profiles"), onOpenProfiles) }
                }
            }
        }
        if (query.isNotBlank()) {
            item(key = "grid-search") { SettingsSearchResultsList(searchHits, cornerRadiusDp) }
        } else {
            if (showQuickControls) {
                item(key = "grid-quick") { quickControlsContent() }
            }
            groups.forEachIndexed { gIdx, group ->
                item(key = "grid-g-$gIdx") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            tr(group.title),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 4.dp),
                        )
                        group.items.chunked(3).forEach { trio ->
                            Row(
                                Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                trio.forEach { item ->
                                    val tint = if (item.destructive) Color(0xFFEF4444) else item.accent
                                    Column(
                                        Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(cornerRadiusDp.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.36f))
                                            .border(1.dp, tint.copy(alpha = 0.24f), RoundedCornerShape(cornerRadiusDp.dp))
                                            .clickable(onClick = item.onClick)
                                            .padding(horizontal = 8.dp, vertical = 14.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Box(
                                            Modifier
                                                .size(46.dp)
                                                .clip(CircleShape)
                                                .background(tint.copy(alpha = 0.18f))
                                                .border(1.dp, tint.copy(alpha = 0.38f), CircleShape),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(item.icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
                                        }
                                        Text(
                                            tr(item.title),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            minLines = 2,
                                            maxLines = 3,
                                            lineHeight = 13.5.sp,
                                            textAlign = TextAlign.Center,
                                        )
                                        if (showSubtitles) {
                                            Text(
                                                item.badge ?: "",
                                                fontSize = 9.5.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }
                                repeat(3 - trio.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsPillShortcut(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Row(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 2)
    }
}

@Composable
private fun SettingsBentoStatTile(
    icon: ImageVector,
    label: String,
    value: String,
    tint: Color,
    shape: RoundedCornerShape,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val isExpr = com.hikari.app.ui.theme.isExpressiveUi()
    val tileShape = if (isExpr) RoundedCornerShape(22.dp) else shape
    Row(
        modifier
            .clip(tileShape)
            .background(if (isExpr) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f))
            .then(if (isExpr) Modifier else Modifier.border(1.dp, tint.copy(alpha = 0.28f), tileShape))
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            Modifier.size(36.dp)
                .clip(if (isExpr) com.hikari.app.ui.theme.ExpressiveScallopShape else RoundedCornerShape(10.dp))
                .background(if (isExpr) MaterialTheme.colorScheme.primaryContainer else tint.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (isExpr) MaterialTheme.colorScheme.onPrimaryContainer else tint,
                modifier = Modifier.size(19.dp),
            )
        }
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 2)
        }
    }
}

@Composable
private fun SettingsGridChip(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    val isExpr = com.hikari.app.ui.theme.isExpressiveUi()
    Row(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(if (isExpr) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            .then(if (isExpr) Modifier else Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f), RoundedCornerShape(50)))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(15.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

/**
 * Shared card wrapper for EVERY Settings folder, sub-folder & option card
 * when a non-classic Settings UI template is active in Studio Hub.
 */
@Composable
fun SettingsSubPageCard(
    template: SettingsUiTemplate,
    cornerRadiusDp: Int,
    pureBlack: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    if (com.hikari.app.ui.theme.isExpressiveUi()) {
        val shape = RoundedCornerShape(24.dp)
        Column(
            modifier
                .clip(shape)
                .background(MaterialTheme.colorScheme.surfaceContainerLow),
            content = content,
        )
        return
    }
    val bgBase = if (pureBlack) Color.Black else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
    when (template) {
        SettingsUiTemplate.IOS_GROUPED -> {
            val shape = RoundedCornerShape(cornerRadiusDp.dp)
            Column(
                modifier
                    .clip(shape)
                    .background(bgBase)
                    .border(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f), shape),
                content = content,
            )
        }
        SettingsUiTemplate.BENTO_DASH -> {
            val shape = RoundedCornerShape(cornerRadiusDp.dp)
            Column(
                modifier
                    .clip(shape)
                    .background(
                        Brush.verticalGradient(
                            listOf(accent.copy(alpha = 0.12f), if (pureBlack) Color.Black else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.44f)),
                        ),
                    )
                    .border(1.dp, accent.copy(alpha = 0.30f), shape),
                content = content,
            )
        }
        SettingsUiTemplate.SIDE_RAIL -> {
            val shape = RoundedCornerShape((cornerRadiusDp / 2).coerceAtLeast(8).dp)
            Row(
                modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
                    .clip(shape)
                    .background(if (pureBlack) Color.Black else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.36f))
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f), shape),
            ) {
                Box(Modifier.width(3.5.dp).fillMaxHeight().background(accent.copy(alpha = 0.85f)))
                Column(Modifier.weight(1f), content = content)
            }
        }
        SettingsUiTemplate.COMPACT_INDEX -> {
            Column(
                modifier
                    .fillMaxWidth()
                    .background(if (pureBlack) Color.Black else Color.Transparent)
                    .padding(horizontal = 2.dp),
            ) {
                content()
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.32f),
                    thickness = 0.6.dp,
                )
            }
        }
        SettingsUiTemplate.ICON_GRID -> {
            val shape = RoundedCornerShape(cornerRadiusDp.dp)
            Column(
                modifier
                    .clip(shape)
                    .background(if (pureBlack) Color.Black else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.34f))
                    .border(1.2.dp, accent.copy(alpha = 0.28f), shape),
                content = content,
            )
        }
        SettingsUiTemplate.CLASSIC -> Column(modifier, content = content)
    }
}

/**
 * Shared sub-page header chrome for ALL Settings folders & sub-folders when a
 * non-classic Settings UI template is active.
 */
@Composable
fun SettingsSubPageStyledHeader(
    template: SettingsUiTemplate,
    title: String,
    subtitle: String,
    icon: ImageVector,
    breadcrumb: String?,
    cornerRadiusDp: Int,
    onBack: () -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    when (template) {
        SettingsUiTemplate.IOS_GROUPED -> Column(Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
            Row(Modifier.fillMaxWidth().clickable(onClick = onBack).padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("‹ ${breadcrumb?.removeSuffix("›")?.trim() ?: tr("Settings")}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = accent)
            }
            Text(title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            if (subtitle.isNotBlank()) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        SettingsUiTemplate.BENTO_DASH -> Row(
            Modifier.fillMaxWidth().padding(bottom = 10.dp)
                .clip(RoundedCornerShape(cornerRadiusDp.dp))
                .background(Brush.horizontalGradient(listOf(accent.copy(alpha = 0.26f), MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))))
                .border(1.dp, accent.copy(alpha = 0.38f), RoundedCornerShape(cornerRadiusDp.dp))
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(accent.copy(alpha = 0.2f)).clickable(onClick = onBack), contentAlignment = Alignment.Center) {
                Text("←", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = accent)
            }
            Column(Modifier.weight(1f)) {
                if (!breadcrumb.isNullOrBlank()) Text(breadcrumb.uppercase(), fontSize = 8.5.sp, fontWeight = FontWeight.Black, letterSpacing = 1.2.sp, color = accent)
                Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black, maxLines = 2)
                if (subtitle.isNotBlank()) Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 3)
            }
            Box(Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(accent.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            }
        }
        SettingsUiTemplate.SIDE_RAIL -> Row(
            Modifier.fillMaxWidth().padding(bottom = 10.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.34f))
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(Modifier.width(4.dp).height(38.dp).clip(RoundedCornerShape(2.dp)).background(accent))
            Column(Modifier.weight(1f).clickable(onClick = onBack)) {
                Text(if (!breadcrumb.isNullOrBlank()) "← $breadcrumb" else "← ${tr("Back")}", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = accent)
                Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black, maxLines = 2)
            }
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
        }
        SettingsUiTemplate.COMPACT_INDEX -> Column(Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
            Text(
                "[← ${(breadcrumb?.removeSuffix("›")?.trim() ?: tr("INDEX")).uppercase()}]",
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                color = accent,
                modifier = Modifier.clickable(onClick = onBack).padding(vertical = 4.dp),
            )
            Text(title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black)
            if (subtitle.isNotBlank()) Text(subtitle, style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            HorizontalDivider(color = accent, thickness = 1.5.dp)
        }
        SettingsUiTemplate.ICON_GRID -> Column(
            Modifier.fillMaxWidth().padding(bottom = 10.dp).clickable(onClick = onBack),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                Modifier.size(48.dp).clip(CircleShape).background(accent.copy(alpha = 0.18f)).border(1.5.dp, accent.copy(alpha = 0.45f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(24.dp))
            }
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
            if (subtitle.isNotBlank()) Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            Text("← ${breadcrumb?.removeSuffix("›")?.trim() ?: tr("Back")}", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = accent)
        }
        SettingsUiTemplate.CLASSIC -> Unit
    }
}
