// SPDX-License-Identifier: GPL-3.0-or-later
package com.hikari.app.universal
import androidx.compose.runtime.LaunchedEffect

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import com.hikari.app.iptv.live.TvModalFocusScope
import com.hikari.app.iptv.live.tvFocusable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

@Composable
internal fun TvUniversalScraperScreen(
    onBack: () -> Unit,
    viewModel: UniversalScraperViewModel,
    onSitesChanged: () -> Unit = {}
) {
    val state by viewModel.uiState.collectAsState()
    LaunchedEffect(viewModel, onSitesChanged) { viewModel.onSitesChanged = onSitesChanged }
    var searchQuery by remember { mutableStateOf("") }
    var selectedChip by remember { mutableStateOf("All") }
    var selectedEngineFilter by remember { mutableStateOf<String?>(null) }
    var showAddSiteDialog by remember { mutableStateOf(false) }
    var configSiteTarget by remember { mutableStateOf<UniversalScraperSite?>(null) }

    val filterChips = remember {
        listOf("All", "Active", "Disabled", "Movie", "Series", "Anime")
    }

    val siteById = remember(state.sites) { state.sites.associateBy { it.id } }

    // Group sites by engineType on the left pane (same Repository-style card list)
    val engineGroups = remember(state.sites, selectedEngineFilter) {
        state.sites
            .groupBy { it.engineType.ifBlank { "Universal Heuristic" } }
            .entries
            .map { (engine, sites) ->
                TvShellRepoCardModel(
                    id = engine,
                    name = engine,
                    subtitleUrl = sites.firstOrNull()?.baseUrl ?: "Adaptive HTML / WP-JSON Scraper",
                    iconUrl = sites.firstOrNull()?.iconUrl,
                    itemCountLabel = "${sites.size} site(s)",
                    versionLabel = "Ad-Free",
                    isRefreshing = sites.any { it.id == state.testingSiteId },
                    isSelected = selectedEngineFilter == engine,
                    canDelete = false
                )
            }
    }

    val queryLower = searchQuery.trim().lowercase(Locale.US)
    val filteredSites = remember(state.sites, selectedEngineFilter, selectedChip, queryLower) {
        state.sites.filter { site ->
            val engine = site.engineType.ifBlank { "Universal Heuristic" }
            val matchesEngine = selectedEngineFilter == null || engine == selectedEngineFilter
            val matchesChip = when (selectedChip) {
                "All" -> true
                "Active" -> site.enabled
                "Disabled" -> !site.enabled
                "Movie" -> site.mediaTypeHint == MediaType.MOVIE
                "Series" -> site.mediaTypeHint == MediaType.TV_SERIES
                "Anime" -> site.mediaTypeHint == MediaType.ANIME
                else -> true
            }
            val matchesQuery = queryLower.isEmpty() ||
                site.name.lowercase(Locale.US).contains(queryLower) ||
                site.baseUrl.lowercase(Locale.US).contains(queryLower) ||
                engine.lowercase(Locale.US).contains(queryLower)
            matchesEngine && matchesChip && matchesQuery
        }
    }

    fun UniversalScraperSite.toShellItem(): TvShellItemModel {
        val testRes = state.testResults[id]
        val langTag = language.uppercase(Locale.US).ifBlank { "EN" }
        val tags = buildList {
            add(mediaTypeHint.name.lowercase(Locale.US).replaceFirstChar { it.uppercase() })
            if (adBlockEnabled) add("AdBlock")
            if (stripRedirects) add("No Redirects")
            add(langTag)
        }
        val statusText = when {
            testRes != null && testRes.ok -> "OK (${testRes.catalogCount} items)"
            testRes != null && !testRes.ok -> "Test Failed"
            enabled -> "Active"
            else -> "Disabled"
        }
        return TvShellItemModel(
            id = id,
            repoId = engineType.ifBlank { "Universal Heuristic" },
            title = name,
            subtitle = baseUrl,
            description = buildString {
                append("Universal web scraper for $baseUrl using $engineType engine.")
                if (adBlockEnabled) append(" Built-in ad & tracker stripping enabled.")
                if (useWpJsonFallback) append(" WordPress JSON fallback active.")
                if (testRes != null) {
                    val summary = testRes.notes.firstOrNull() ?: if (testRes.ok) "Healthy" else "Failed"
                    append("\nLast test: $summary (${testRes.catalogCount} catalog, ${testRes.streamsCount} streams, ${testRes.durationMs}ms)")
                }
            },
            iconUrl = iconUrl,
            tags = tags,
            detailTags = tags + listOf(engineType.ifBlank { "Universal" }),
            typeLabel = mediaTypeHint.name.replace('_', ' '),
            versionLabel = if (useWpJsonFallback) "WP+HTML" else "HTML",
            installedOnLabel = statusText,
            sizeLabel = "${lastItemCount} items",
            repositoryName = engineType.ifBlank { "Universal Heuristic" },
            packageId = baseUrl.removePrefix("https://").removePrefix("http://").trimEnd('/'),
            isInstalled = true,
            isEnabled = enabled,
            hasUpdate = false,
            isBusy = state.testingSiteId == id,
            isLoadingSettings = false,
            supportsSettings = true,
            supportsToggleEnabled = true,
            supportsUninstall = true,
            openButtonLabel = "Settings"
        )
    }

    // Merge discovered domains (as installable rows) + configured sites
    val exploreItems = remember(filteredSites, state.discoveredDomains, state.testingSiteId, state.testResults) {
        val discoveredModels = state.discoveredDomains.map { cand ->
            TvShellItemModel(
                id = "discover_${cand.url}",
                repoId = "Discovered",
                title = cand.title.ifBlank { cand.host.ifBlank { cand.url } },
                subtitle = cand.url,
                description = "Discovered ${cand.platform.ifBlank { "website" }} (HTTP ${cand.statusCode}, ${cand.latencyMs}ms) ready to inspect and add.",
                iconUrl = cand.faviconUrl.takeIf { it.isNotBlank() },
                tags = listOfNotNull("Discovered", cand.platform.takeIf { it.isNotBlank() }, "${cand.latencyMs}ms"),
                typeLabel = "Website",
                versionLabel = "New",
                installedOnLabel = "Not Added",
                sizeLabel = "Live",
                repositoryName = "Domain Discovery",
                packageId = cand.url,
                isInstalled = false,
                isEnabled = false,
                isBusy = state.isInspecting,
                supportsSettings = false
            )
        }
        discoveredModels + filteredSites.map { it.toShellItem() }
    }

    val installedItems = remember(state.sites, queryLower, state.testingSiteId, state.testResults) {
        state.sites.filter { site ->
            queryLower.isEmpty() ||
                site.name.lowercase(Locale.US).contains(queryLower) ||
                site.baseUrl.lowercase(Locale.US).contains(queryLower)
        }.map { it.toShellItem() }
    }

    TvRepositoryPluginsShell(
        title = "Universal Scraper",
        exploreSubtitle = "Scrape any website ad-free inside Hikari TV",
        installedSubtitle = "Manage scraped websites, rules & provider settings",
        headerIcon = Icons.Outlined.Language,
        reposTabLabel = "Engines",
        installedTabLabel = "Websites",
        itemsHeadingLabel = "Scrapers",
        installedHeadingLabel = "Installed Sites",
        addRepoButtonLabel = "Add Website URL",
        searchPlaceholder = "Search scraped websites...",
        repos = engineGroups,
        exploreItems = exploreItems,
        installedItems = installedItems,
        filterChips = filterChips,
        selectedFilterChip = selectedChip,
        searchQuery = searchQuery,
        isRefreshingAll = state.isInspecting || state.isDiscoveringDomains || state.testingSiteId != null,
        bannerMessage = state.bannerMessage,
        bannerIsError = state.bannerIsError,
        initialTab = TvRepoShellTab.REPOSITORIES,
        onBack = onBack,
        onDismissBanner = viewModel::dismissBanner,
        onSearchChanged = { searchQuery = it },
        onSelectFilterChip = { selectedChip = it },
        onSelectRepo = { selectedEngineFilter = it },
        onRefreshAll = {
            state.sites.firstOrNull()?.let { viewModel.testSite(it.id) }
        },
        onUpdateAll = {
            state.sites.forEach { viewModel.testSite(it.id) }
        },
        onUninstallAll = {
            state.sites.forEach { viewModel.deleteSite(it.id) }
        },
        onOpenAddRepoDialog = { showAddSiteDialog = true },
        onRefreshRepo = { engine ->
            state.sites.firstOrNull { it.engineType == engine }?.let { viewModel.testSite(it.id) }
        },
        onInstallAllInRepo = { engine ->
            state.sites.filter { it.engineType == engine }.forEach { viewModel.testSite(it.id) }
        },
        onDeleteRepo = {},
        onInstallOrUpdateItem = { item ->
            if (item.id.startsWith("discover_")) {
                viewModel.inspectAndAdd(item.subtitle)
            } else {
                viewModel.testSite(item.id)
            }
        },
        onOpenItemSettings = { item ->
            siteById[item.id]?.let { configSiteTarget = it }
        },
        onToggleItemEnabled = { item ->
            viewModel.toggleSite(item.id, !item.isEnabled)
        },
        onCheckItemUpdate = { item ->
            viewModel.testSite(item.id)
        },
        onUninstallItem = { item ->
            viewModel.deleteSite(item.id)
        }
    )

    if (showAddSiteDialog) {
        TvShellAddUrlDialog(
            title = "Add Website to Universal Scraper",
            subtitle = "Enter any streaming website URL (or site name to auto-discover its active domain).",
            placeholder = "https://example.com or site name",
            value = state.urlInput,
            confirmLabel = "Inspect & Add",
            isBusy = state.isInspecting || state.isDiscoveringDomains,
            onValueChange = viewModel::onUrlInputChanged,
            onConfirm = {
                viewModel.inspectAndAdd()
                showAddSiteDialog = false
            },
            onDismiss = { showAddSiteDialog = false }
        )
    }

    configSiteTarget?.let { site ->
        TvScraperSiteConfigDialog(
            site = site,
            onSave = { updated ->
                viewModel.saveEditedSite(updated)
                configSiteTarget = null
            },
            onDismiss = { configSiteTarget = null }
        )
    }
}

@Composable
private fun TvScraperSiteConfigDialog(
    site: UniversalScraperSite,
    onSave: (UniversalScraperSite) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = UniversalTvTheme.colors
    var name by remember(site.id) { mutableStateOf(site.name) }
    var baseUrl by remember(site.id) { mutableStateOf(site.baseUrl) }
    var adBlock by remember(site.id) { mutableStateOf(site.adBlockEnabled) }
    var stripRedirects by remember(site.id) { mutableStateOf(site.stripRedirects) }
    var wpFallback by remember(site.id) { mutableStateOf(site.useWpJsonFallback) }

    TvModalFocusScope(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.72f)),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = colors.surfaceLow,
                border = BorderStroke(1.dp, colors.borderStrong),
                modifier = Modifier.width(520.dp)
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "${site.name} — Scraper Settings",
                        color = colors.textPrimary,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        singleLine = true,
                        label = { Text("Display Name") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.accent,
                            unfocusedBorderColor = colors.borderStrong,
                            focusedTextColor = colors.textPrimary,
                            unfocusedTextColor = colors.textPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = baseUrl,
                        onValueChange = { baseUrl = it },
                        singleLine = true,
                        label = { Text("Base URL") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.accent,
                            unfocusedBorderColor = colors.borderStrong,
                            focusedTextColor = colors.textPrimary,
                            unfocusedTextColor = colors.textPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    TvScraperToggleRow("Block Ads & Popups", adBlock) { adBlock = it }
                    TvScraperToggleRow("Strip Redirect Trackers", stripRedirects) { stripRedirects = it }
                    TvScraperToggleRow("WordPress JSON Fallback", wpFallback) { wpFallback = it }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Box(
                            modifier = Modifier
                                .tvFocusable(
                                    shape = RoundedCornerShape(12.dp),
                                    focusedBorderColor = colors.accent,
                                    focusedBackground = colors.surfaceHigh,
                                    unfocusedBackground = colors.surface,
                                    onClick = onDismiss
                                )
                                .padding(horizontal = 18.dp, vertical = 10.dp)
                        ) {
                            Text("Cancel", color = colors.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Box(
                            modifier = Modifier
                                .tvFocusable(
                                    shape = RoundedCornerShape(12.dp),
                                    focusedBorderColor = Color.White,
                                    focusedBackground = colors.accent,
                                    unfocusedBackground = colors.accent,
                                    onClick = {
                                        onSave(
                                            site.copy(
                                                name = name.trim().ifBlank { site.name },
                                                baseUrl = baseUrl.trim().ifBlank { site.baseUrl },
                                                adBlockEnabled = adBlock,
                                                stripRedirects = stripRedirects,
                                                useWpJsonFallback = wpFallback
                                            )
                                        )
                                    }
                                )
                                .padding(horizontal = 20.dp, vertical = 10.dp)
                        ) {
                            Text("Save Settings", color = colors.onAccent, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TvScraperToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = UniversalTvTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .tvFocusable(
                shape = RoundedCornerShape(12.dp),
                focusedBorderColor = colors.accent,
                focusedBackground = colors.surfaceHigh,
                unfocusedBackground = colors.surface,
                onClick = { onCheckedChange(!checked) }
            )
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, color = colors.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
