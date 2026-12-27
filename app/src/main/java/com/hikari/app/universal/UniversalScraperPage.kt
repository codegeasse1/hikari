// SPDX-License-Identifier: GPL-3.0-or-later
package com.hikari.app.universal
import androidx.compose.runtime.LaunchedEffect

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import com.hikari.app.iptv.live.WithoutPlatformOverscroll
import com.hikari.app.iptv.live.liveNavClearance
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.net.URI

@Composable
fun UniversalScraperPage(
    onBack: () -> Unit,
    viewModel: UniversalScraperViewModel,
    onSitesChanged: () -> Unit = {}
) {
    val state by viewModel.uiState.collectAsState()
    LaunchedEffect(viewModel, onSitesChanged) { viewModel.onSitesChanged = onSitesChanged }
    val style = rememberAuraResolvedStyle()
    val accent = style.accent
    val onAccent = style.onAccent
    val blur = style.blurSettings
    val navClearance = liveNavClearance()
    var editingSiteId by remember { mutableStateOf<String?>(null) }
    var selectedSiteForInfo by remember { mutableStateOf<UniversalScraperSite?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        if (!style.isInsideAuraHost) {
            AnisuAmbientCirclesBackground(settings = style.settings)
        }

        WithoutPlatformOverscroll {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 92.dp,
                    bottom = navClearance + 28.dp
                ),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                flingBehavior = rememberUniversalFling()
            ) {
                if (!state.bannerMessage.isNullOrBlank()) {
                    item(key = "banner") {
                        val tone = if (state.bannerIsError) Color(0xFFFB7185) else accent
                        AnisuFrostedCard(
                            blurSettings = blur,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, tone.copy(alpha = 0.5f), RoundedCornerShape(22.dp))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = state.bannerMessage.orEmpty(),
                                    fontSize = 13.sp,
                                    color = if (state.bannerIsError) Color(0xFFFCA5A5) else Color.White,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = viewModel::dismissBanner,
                                    modifier = Modifier.size(26.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = "Dismiss",
                                        tint = style.textSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "add_website_card") {
                    AuraSectionLabel("ADD CUSTOM STREAMING SOURCE")
                    AnisuFrostedCard(blurSettings = blur, modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                AuraCircleIconBadge(
                                    icon = Icons.Outlined.Language,
                                    accent = accent,
                                    size = 38.dp
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Add Website by Link",
                                        color = Color.White,
                                        fontSize = 15.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Scrape any site inside Hikari with ads and redirects stripped",
                                        color = style.textSecondary,
                                        fontSize = 12.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = state.urlInput,
                                onValueChange = viewModel::onUrlInputChanged,
                                placeholder = {
                                    Text(
                                        text = "Site name (e.g. animepahe) or full link",
                                        color = style.textMuted,
                                        fontSize = 13.5.sp
                                    )
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Uri,
                                    imeAction = ImeAction.Done
                                ),
                                keyboardActions = KeyboardActions(onDone = { viewModel.inspectAndAdd() }),
                                shape = RoundedCornerShape(14.dp),
                                colors = auraTextFieldColors(accent),
                                modifier = Modifier.fillMaxWidth()
                            )

                            OutlinedTextField(
                                value = state.userAgentInput,
                                onValueChange = viewModel::onUserAgentChanged,
                                placeholder = {
                                    Text(
                                        text = "Optional User-Agent override",
                                        color = style.textMuted,
                                        fontSize = 13.5.sp
                                    )
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = auraTextFieldColors(accent),
                                modifier = Modifier.fillMaxWidth()
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val kindOptions: List<Pair<String, MediaType?>> = listOf(
                                    "Auto" to null,
                                    "Video" to MediaType.MOVIE,
                                    "Manga" to MediaType.MANGA,
                                    "Novel" to MediaType.NOVEL,
                                )
                                kindOptions.forEach { (label, kindValue) ->
                                    val selected = state.selectedKind == kindValue
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (selected) accent else Color.White.copy(alpha = 0.06f))
                                            .border(
                                                width = 0.9.dp,
                                                color = if (selected) accent else Color.White.copy(alpha = 0.14f),
                                                shape = RoundedCornerShape(12.dp)
                                            )
                                            .clickable { viewModel.onKindSelected(kindValue) }
                                            .padding(vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = label,
                                            fontSize = 12.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) onAccent else Color.White,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { viewModel.discoverDomains() },
                                    enabled = !state.isDiscoveringDomains && !state.isInspecting && state.urlInput.isNotBlank(),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .weight(0.44f)
                                        .height(46.dp)
                                ) {
                                    if (state.isDiscoveringDomains) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(15.dp),
                                            strokeWidth = 2.dp,
                                            color = accent
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text("Finding...", fontSize = 12.5.sp, maxLines = 1)
                                    } else {
                                        Icon(
                                            Icons.Outlined.Language,
                                            contentDescription = null,
                                            tint = accent,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text("Find Domain", fontSize = 12.5.sp, maxLines = 1)
                                    }
                                }

                                Button(
                                    onClick = { viewModel.inspectAndAdd() },
                                    enabled = !state.isInspecting && !state.isDiscoveringDomains && state.urlInput.isNotBlank(),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = accent,
                                        contentColor = onAccent
                                    ),
                                    modifier = Modifier
                                        .weight(0.56f)
                                        .height(46.dp)
                                ) {
                                    if (state.isInspecting) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                            color = onAccent
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text("Inspecting...", fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                    } else {
                                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(17.dp))
                                        Spacer(Modifier.width(5.dp))
                                        Text("Auto-Detect & Add", fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                    }
                                }
                            }

                            if (state.discoveredDomains.isNotEmpty()) {
                                HorizontalDivider(color = style.divider)
                                Text(
                                    text = "DISCOVERED MIRRORS (${state.discoveredDomains.size})",
                                    color = style.textMuted,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp
                                )
                                state.discoveredDomains.forEach { cand ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(Color.White.copy(alpha = 0.05f))
                                            .border(0.75.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(14.dp))
                                            .clickable(enabled = !state.isInspecting) {
                                                viewModel.inspectAndAdd(cand.url)
                                            }
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        RepoAvatarBadge(
                                            name = cand.host,
                                            iconUrl = cand.faviconUrl,
                                            tint = accent,
                                            size = 32.dp
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = cand.host,
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${cand.platform} · HTTP ${cand.statusCode} · ${cand.latencyMs}ms",
                                                fontSize = 11.5.sp,
                                                color = style.textSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Text(
                                            text = "Use",
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = accent
                                        )
                                    }
                                }
                            }

                    }
                }

                }
                item(key = "configured_header") {
                    AuraSectionLabel("CONFIGURED SCRAPER SOURCES (${state.sites.size})")
                }

                if (state.sites.isEmpty()) {
                    item(key = "empty_sites") {
                        AnisuFrostedCard(blurSettings = blur, modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "No websites added yet. Paste any website link above to integrate its catalog, search, details, and clean ad-free streams into Hikari.",
                                fontSize = 13.5.sp,
                                lineHeight = 20.sp,
                                color = style.textSecondary,
                                modifier = Modifier.padding(18.dp)
                            )
                        }
                    }
                } else {
                    items(state.sites, key = { it.id }) { site ->
                        ScraperSiteCard(
                            site = site,
                            isTesting = state.testingSiteId == site.id,
                            testResult = state.testResults[site.id],
                            isEditing = editingSiteId == site.id,
                            onOpenInfo = { selectedSiteForInfo = site },
                            onToggleEnabled = { enabled -> viewModel.toggleSite(site.id, enabled) },
                            onTest = { viewModel.testSite(site.id) },
                            onToggleEdit = {
                                editingSiteId = if (editingSiteId == site.id) null else site.id
                            },
                            onSaveEdit = { updated ->
                                viewModel.saveEditedSite(updated)
                                editingSiteId = null
                            },
                            onDelete = { viewModel.deleteSite(site.id) }
                        )
                    }
                }
            }
        }

        AnisuFrostedTopBar(
            title = "Universal Scraper",
            onBack = onBack,
            blurSettings = blur
        )

        val liveInfoSite = selectedSiteForInfo?.let { target ->
            state.sites.firstOrNull { it.id == target.id } ?: target
        }
        if (liveInfoSite != null) {
            val testRes = state.testResults[liveInfoSite.id]
            val logoUrl = liveInfoSite.iconUrl?.takeIf { it.isNotBlank() } ?: resolveFallbackFavicon(liveInfoSite.baseUrl)
            AuraPluginInfoOverlay(
                info = AuraPluginInfoModel(
                    name = liveInfoSite.name,
                    ecosystem = "Universal Scraper",
                    version = liveInfoSite.engineType,
                    tags = liveInfoSite.categories.map { it.name }.ifEmpty { listOf("Web Scraper", liveInfoSite.engineType) },
                    language = "MULTI",
                    description = "Custom web scraper connected to ${liveInfoSite.baseUrl}. Strips redirects and ad scripts automatically while integrating catalog rows and streams directly into Hikari.",
                    repoName = liveInfoSite.baseUrl,
                    sourceUrl = liveInfoSite.baseUrl,
                    iconUrl = logoUrl
                ),
                isBusy = state.testingSiteId == liveInfoSite.id,
                isInstalled = true,
                onDismiss = { selectedSiteForInfo = null },
                onPrimaryAction = {
                    selectedSiteForInfo = null
                    viewModel.deleteSite(liveInfoSite.id)
                },
                onTest = { viewModel.testSite(liveInfoSite.id) },
                testStatusText = testRes?.let {
                    if (it.ok) {
                        "Verified: ${it.catalogCount} catalog · ${it.searchCount} search · ${it.streamsCount} streams (${it.durationMs}ms)"
                    } else {
                        "Scrape needs selector adjustment (${it.durationMs}ms)"
                    }
                },
                testPassed = testRes?.ok
            )
        }
    }
}

@Composable
private fun ScraperSiteCard(
    site: UniversalScraperSite,
    isTesting: Boolean,
    testResult: UniversalScraperTestResult?,
    isEditing: Boolean,
    onOpenInfo: () -> Unit,
    onToggleEnabled: (Boolean) -> Unit,
    onTest: () -> Unit,
    onToggleEdit: () -> Unit,
    onSaveEdit: (UniversalScraperSite) -> Unit,
    onDelete: () -> Unit
) {
    val style = rememberAuraResolvedStyle()
    val accent = style.accent
    val blur = style.blurSettings
    val logoUrl = remember(site.iconUrl, site.baseUrl) {
        site.iconUrl?.takeIf { it.isNotBlank() } ?: resolveFallbackFavicon(site.baseUrl)
    }

    AnisuFrostedCard(
        blurSettings = blur,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenInfo)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                RepoAvatarBadge(
                    name = site.name,
                    iconUrl = logoUrl,
                    tint = accent,
                    size = 42.dp
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = site.name,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${site.baseUrl} • ${site.engineType}",
                        fontSize = 12.sp,
                        color = style.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Shield,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = buildString {
                                append(if (site.adBlockEnabled) "Ads blocked" else "Ad-block off")
                                if (site.categories.isNotEmpty()) {
                                    append(" • ${site.categories.size} genres")
                                }
                                if (site.lastItemCount > 0) {
                                    append(" • ${site.lastItemCount} items")
                                }
                            },
                            fontSize = 11.5.sp,
                            color = style.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                AuraToggleSwitch(
                    checked = site.enabled,
                    onCheckedChange = onToggleEnabled,
                    accent = accent
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(accent.copy(alpha = 0.14f))
                        .border(0.85.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                        .clickable(enabled = !isTesting, onClick = onTest),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (isTesting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 2.dp,
                                color = accent
                            )
                            Text("Testing...", color = accent, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                        } else {
                            Icon(Icons.Outlined.Science, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                            Text("Test Scrape", color = accent, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(0.75.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(12.dp))
                        .clickable(onClick = onToggleEdit),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Outlined.Tune, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Text(
                            text = if (isEditing) "Hide Rules" else "Selectors",
                            color = Color.White,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.06f))
                        .border(0.75.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                        .clickable(onClick = onDelete),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Delete",
                        tint = Color(0xFFFB7185),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (testResult != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.05f))
                        .border(0.75.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(14.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = if (testResult.ok) {
                            "Verified: ${testResult.catalogCount} catalog · ${testResult.searchCount} search · ${testResult.streamsCount} streams (${testResult.durationMs}ms)"
                        } else {
                            "Scrape needs selector adjustment (${testResult.durationMs}ms)"
                        },
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (testResult.ok) Color(0xFF4ADE80) else Color(0xFFFBBF24)
                    )
                    testResult.notes.forEach { note ->
                        Text(
                            text = note,
                            fontSize = 12.sp,
                            color = style.textSecondary
                        )
                    }
                }
            }

            if (isEditing) {
                SelectorEditorBlock(site = site, onSave = onSaveEdit)
            }
        }
    }
}

@Composable
private fun SelectorEditorBlock(
    site: UniversalScraperSite,
    onSave: (UniversalScraperSite) -> Unit
) {
    val style = rememberAuraResolvedStyle()
    val accent = style.accent
    val onAccent = style.onAccent
    var name by remember(site) { mutableStateOf(site.name) }
    var iconUrl by remember(site) { mutableStateOf(site.iconUrl.orEmpty()) }
    var searchTemplate by remember(site) { mutableStateOf(site.searchUrlTemplate) }
    var cardSelector by remember(site) { mutableStateOf(site.selectors.cardSelector) }
    var titleSelector by remember(site) { mutableStateOf(site.selectors.titleSelector) }
    var posterSelector by remember(site) { mutableStateOf(site.selectors.posterSelector) }
    var episodeSelector by remember(site) { mutableStateOf(site.selectors.episodeSelector) }
    var adBlockEnabled by remember(site) { mutableStateOf(site.adBlockEnabled) }
    var stripRedirects by remember(site) { mutableStateOf(site.stripRedirects) }
    var mediaTypeHint by remember(site) { mutableStateOf(site.mediaTypeHint) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.04f))
            .border(0.85.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Site Type", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = style.textSecondary)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("Video" to MediaType.MOVIE, "Manga" to MediaType.MANGA, "Novel" to MediaType.NOVEL).forEach { (label, kindVal) ->
                val selected = when (kindVal) {
                    MediaType.MANGA -> mediaTypeHint == MediaType.MANGA
                    MediaType.NOVEL -> mediaTypeHint == MediaType.NOVEL
                    else -> mediaTypeHint != MediaType.MANGA && mediaTypeHint != MediaType.NOVEL
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(11.dp))
                        .background(if (selected) accent else Color.White.copy(alpha = 0.06f))
                        .border(0.9.dp, if (selected) accent else Color.White.copy(alpha = 0.14f), RoundedCornerShape(11.dp))
                        .clickable { mediaTypeHint = kindVal }
                        .padding(vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        fontSize = 12.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) onAccent else Color.White,
                        maxLines = 1
                    )
                }
            }
        }
        ScraperField("Display Name", name, accent) { name = it }
        ScraperField("Website Logo URL", iconUrl, accent) { iconUrl = it }
        ScraperField("Search URL ({query})", searchTemplate, accent) { searchTemplate = it }
        ScraperField("Card CSS Selector", cardSelector, accent) { cardSelector = it }
        ScraperField("Title CSS Selector", titleSelector, accent) { titleSelector = it }
        ScraperField("Poster CSS Selector", posterSelector, accent) { posterSelector = it }
        ScraperField("Episode / Mirror CSS Selector", episodeSelector, accent) { episodeSelector = it }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Block Ad Scripts & Popups", fontSize = 13.sp, color = Color.White)
            AuraToggleSwitch(
                checked = adBlockEnabled,
                onCheckedChange = { adBlockEnabled = it },
                accent = accent
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Strip Redirect Wrappers", fontSize = 13.sp, color = Color.White)
            AuraToggleSwitch(
                checked = stripRedirects,
                onCheckedChange = { stripRedirects = it },
                accent = accent
            )
        }

        Spacer(Modifier.height(2.dp))
        Button(
            onClick = {
                onSave(
                    site.copy(
                        name = name.trim().ifBlank { site.name },
                        iconUrl = iconUrl.trim().takeIf { it.isNotBlank() },
                        searchUrlTemplate = searchTemplate.trim(),
                        mediaTypeHint = mediaTypeHint,
                        adBlockEnabled = adBlockEnabled,
                        stripRedirects = stripRedirects,
                        selectors = site.selectors.copy(
                            cardSelector = cardSelector.trim(),
                            titleSelector = titleSelector.trim(),
                            posterSelector = posterSelector.trim(),
                            episodeSelector = episodeSelector.trim()
                        )
                    )
                )
            },
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent),
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
        ) {
            Text("Save Scraper Rules", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun ScraperField(
    label: String,
    value: String,
    accent: Color,
    onValueChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, fontSize = 12.sp) },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        colors = auraTextFieldColors(accent),
        modifier = Modifier.fillMaxWidth()
    )
}

private fun resolveFallbackFavicon(rawUrl: String): String? {
    val host = runCatching {
        val normalized = if (rawUrl.startsWith("http://", true) || rawUrl.startsWith("https://", true)) {
            rawUrl
        } else {
            "https://$rawUrl"
        }
        URI(normalized).host?.lowercase()?.trim()
    }.getOrNull()?.takeIf { it.isNotBlank() } ?: return null
    return "https://www.google.com/s2/favicons?sz=128&domain=$host"
}
