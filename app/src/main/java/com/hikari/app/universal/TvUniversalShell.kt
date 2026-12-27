// SPDX-License-Identifier: GPL-3.0-or-later
package com.hikari.app.universal

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PauseCircleOutline
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Update
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.hikari.app.iptv.live.TvModalFocusScope
import com.hikari.app.iptv.live.rememberLiveTvImageRequest
import com.hikari.app.iptv.live.tvFocusable

internal enum class TvRepoShellTab {
    REPOSITORIES,
    INSTALLED
}

@Immutable
internal data class TvShellRepoCardModel(
    val id: String,
    val name: String,
    val subtitleUrl: String,
    val iconUrl: String? = null,
    val itemCountLabel: String,
    val versionLabel: String = "v1.0.0",
    val isRefreshing: Boolean = false,
    val isBusy: Boolean = false,
    val isSelected: Boolean = false,
    val canDelete: Boolean = true
)

@Immutable
internal data class TvShellItemModel(
    val id: String,
    val repoId: String,
    val title: String,
    val subtitle: String,
    val description: String,
    val iconUrl: String? = null,
    val tags: List<String> = emptyList(),
    val detailTags: List<String> = emptyList(),
    val typeLabel: String = "Provider",
    val versionLabel: String = "v1.0.0",
    val installedOnLabel: String = "Installed",
    val sizeLabel: String = "—",
    val repositoryName: String = "Repository",
    val packageId: String = "",
    val isInstalled: Boolean = false,
    val isEnabled: Boolean = true,
    val hasUpdate: Boolean = false,
    val isBusy: Boolean = false,
    val isLoadingSettings: Boolean = false,
    val supportsSettings: Boolean = false,
    val supportsToggleEnabled: Boolean = true,
    val supportsUninstall: Boolean = true,
    val openButtonLabel: String = "Settings"
)

/**
 * Unified Two-Pane TV Repository & Plugins UI Shell.
 * Shared across TV Plugins, Add-ons, Manga & Novel, and Universal Scraper so all four
 * sections render the exact same polished two-pane Repositories + Installed Detail experience
 * with full D-pad navigation and direct Provider Settings access.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TvRepositoryPluginsShell(
    title: String,
    exploreSubtitle: String,
    installedSubtitle: String,
    headerIcon: ImageVector = Icons.Outlined.Extension,
    reposTabLabel: String = "Repositories",
    installedTabLabel: String = "Plugins",
    itemsHeadingLabel: String = "Plugins",
    installedHeadingLabel: String = "Installed Plugins",
    addRepoButtonLabel: String = "Add Repository",
    searchPlaceholder: String = "Search plugins...",
    repos: List<TvShellRepoCardModel>,
    exploreItems: List<TvShellItemModel>,
    installedItems: List<TvShellItemModel>,
    filterChips: List<String>,
    selectedFilterChip: String,
    searchQuery: String,
    isRefreshingAll: Boolean = false,
    bannerMessage: String? = null,
    bannerIsError: Boolean = false,
    initialTab: TvRepoShellTab = TvRepoShellTab.REPOSITORIES,
    onBack: () -> Unit,
    onDismissBanner: () -> Unit,
    onSearchChanged: (String) -> Unit,
    onSelectFilterChip: (String) -> Unit,
    onSelectRepo: (String?) -> Unit,
    onRefreshAll: () -> Unit,
    onUpdateAll: () -> Unit,
    onUninstallAll: () -> Unit,
    onOpenAddRepoDialog: () -> Unit,
    onRefreshRepo: (String) -> Unit,
    onInstallAllInRepo: (String) -> Unit,
    onDeleteRepo: (String) -> Unit,
    onInstallOrUpdateItem: (TvShellItemModel) -> Unit,
    onOpenItemSettings: (TvShellItemModel) -> Unit,
    onToggleItemEnabled: (TvShellItemModel) -> Unit,
    onCheckItemUpdate: (TvShellItemModel) -> Unit,
    onUninstallItem: (TvShellItemModel) -> Unit
) {
    val colors = UniversalTvTheme.colors
    var activeTab by remember { mutableStateOf(initialTab) }
    var selectedInstalledId by remember(installedItems.map { it.id }) {
        mutableStateOf(installedItems.firstOrNull()?.id)
    }
    var repoActionMenuTarget by remember { mutableStateOf<TvShellRepoCardModel?>(null) }

    val searchFocusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    val selectedInstalledItem = remember(installedItems, selectedInstalledId) {
        installedItems.firstOrNull { it.id == selectedInstalledId } ?: installedItems.firstOrNull()
    }
    val updatesAvailableCount = remember(installedItems) {
        installedItems.count { it.hasUpdate }
    }

    val panelBg = colors.surfaceLow.copy(alpha = 0.94f)
    val cardBg = colors.surface.copy(alpha = 0.92f)
    val cardFocusedBg = colors.surfaceHigh
    val pillBg = colors.surfaceHigh.copy(alpha = 0.85f)

    LaunchedEffect(bannerMessage, bannerIsError) {
        if (!bannerMessage.isNullOrBlank() && !bannerIsError) {
            kotlinx.coroutines.delay(3_200L)
            onDismissBanner()
        }
    }

    BackHandler {
        when {
            repoActionMenuTarget != null -> repoActionMenuTarget = null
            activeTab == TvRepoShellTab.INSTALLED && initialTab == TvRepoShellTab.REPOSITORIES -> {
                activeTab = TvRepoShellTab.REPOSITORIES
            }
            else -> onBack()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .padding(horizontal = 20.dp, vertical = 8.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // ── COMPACT TOP BAR (Maximizes vertical room so Repositories & Plugins lists start high) ──
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .tvFocusable(
                                shape = CircleShape,
                                focusedScale = 1.06f,
                                focusedBorderColor = colors.accent,
                                unfocusedBorderColor = colors.borderSubtle,
                                focusedBackground = cardFocusedBg,
                                unfocusedBackground = cardBg,
                                onClick = onBack
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Back",
                            tint = colors.textPrimary,
                            modifier = Modifier.size(17.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(colors.accent)
                            .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(13.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = headerIcon,
                            contentDescription = null,
                            tint = colors.onAccent,
                            modifier = Modifier.size(21.dp)
                        )
                    }

                    Column {
                        Text(
                            text = title,
                            color = colors.textPrimary,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.3.sp,
                            maxLines = 1
                        )
                        Text(
                            text = if (activeTab == TvRepoShellTab.REPOSITORIES) exploreSubtitle else installedSubtitle,
                            color = colors.accent,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }

                // Center Segmented Switcher: Repositories | Plugins (floating Obsidian capsule)
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(panelBg)
                        .border(1.dp, colors.borderStrong, RoundedCornerShape(999.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TvShellTabButton(
                        label = reposTabLabel,
                        selected = activeTab == TvRepoShellTab.REPOSITORIES,
                        onClick = { activeTab = TvRepoShellTab.REPOSITORIES }
                    )
                    TvShellTabButton(
                        label = installedTabLabel,
                        selected = activeTab == TvRepoShellTab.INSTALLED,
                        onClick = { activeTab = TvRepoShellTab.INSTALLED }
                    )
                }

                // Right Search + Filter / Refresh Actions
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .tvFocusable(
                                shape = RoundedCornerShape(12.dp),
                                focusedScale = 1.06f,
                                focusedBorderColor = colors.accent,
                                unfocusedBorderColor = colors.borderSubtle,
                                focusedBackground = cardFocusedBg,
                                unfocusedBackground = cardBg,
                                onClick = {
                                    activeTab = TvRepoShellTab.REPOSITORIES
                                    runCatching { searchFocusRequester.requestFocus() }
                                    keyboardController?.show()
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = "Search",
                            tint = colors.textPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Row(
                        modifier = Modifier
                            .tvFocusable(
                                shape = RoundedCornerShape(12.dp),
                                focusedScale = 1.04f,
                                focusedBorderColor = colors.accent,
                                unfocusedBorderColor = colors.borderSubtle,
                                focusedBackground = cardFocusedBg,
                                unfocusedBackground = cardBg,
                                onClick = {
                                    val nextIdx = (filterChips.indexOf(selectedFilterChip) + 1) % filterChips.size.coerceAtLeast(1)
                                    filterChips.getOrNull(nextIdx)?.let(onSelectFilterChip)
                                }
                            )
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.FilterList,
                            contentDescription = "Filter",
                            tint = colors.textPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Filter",
                            color = colors.textPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // Status messages float cleanly at BottomCenter so they never push the lists down.

            // ── MAIN TWO-PANE BODY ──
            if (activeTab == TvRepoShellTab.REPOSITORIES) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // LEFT PANE (35%): Stats + 3 Actions + Repositories List + Add Repository
                    Column(
                        modifier = Modifier
                            .weight(0.35f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(22.dp))
                            .background(panelBg)
                            .border(1.dp, colors.borderSubtle, RoundedCornerShape(22.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Dual Stats Header
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(cardBg)
                                .border(1.dp, colors.borderSubtle, RoundedCornerShape(14.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TvShellStatTile(
                                icon = Icons.Outlined.Download,
                                count = repos.size,
                                label = reposTabLabel,
                                modifier = Modifier.weight(1f)
                            )
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(34.dp)
                                    .background(colors.borderSubtle)
                            )
                            TvShellStatTile(
                                icon = headerIcon,
                                count = installedItems.size,
                                label = installedHeadingLabel,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // 3 Quick Actions: Refresh | Update All | Uninstall All
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TvShellCompactActionButton(
                                icon = Icons.Outlined.Refresh,
                                label = "Refresh",
                                isLoading = isRefreshingAll,
                                onClick = onRefreshAll,
                                modifier = Modifier.weight(1f)
                            )
                            TvShellCompactActionButton(
                                icon = Icons.Outlined.Download,
                                label = "Update All",
                                onClick = onUpdateAll,
                                modifier = Modifier.weight(1f)
                            )
                            TvShellCompactActionButton(
                                icon = Icons.Outlined.DeleteOutline,
                                label = "Uninstall All",
                                tint = colors.statusError,
                                onClick = onUninstallAll,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // Repositories Section Heading
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Layers,
                                    contentDescription = null,
                                    tint = colors.accent,
                                    modifier = Modifier.size(17.dp)
                                )
                                Text(
                                    text = reposTabLabel,
                                    color = colors.textPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (repos.any { it.isSelected }) {
                                Box(
                                    modifier = Modifier
                                        .tvFocusable(
                                            shape = CircleShape,
                                            focusedBorderColor = colors.accent,
                                            focusedBackground = cardFocusedBg,
                                            unfocusedBackground = pillBg,
                                            onClick = { onSelectRepo(null) }
                                        )
                                        .padding(horizontal = 10.dp, vertical = 3.dp)
                                ) {
                                    Text("Show All", color = colors.accent, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }

                        // Scrollable Repositories List
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (repos.isEmpty()) {
                                item(key = "empty_repos") {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(cardBg)
                                            .padding(18.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "No repositories added yet.",
                                            color = colors.textSecondary,
                                            fontSize = 12.5.sp
                                        )
                                    }
                                }
                            } else {
                                items(repos, key = { "repo_${it.id}" }) { repo ->
                                    TvShellRepoCard(
                                        repo = repo,
                                        onClick = {
                                            onSelectRepo(if (repo.isSelected) null else repo.id)
                                        },
                                        onOpenMenu = { repoActionMenuTarget = repo }
                                    )
                                }
                            }
                        }

                        // + Add Repository Bottom Button
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .tvFocusable(
                                    shape = RoundedCornerShape(14.dp),
                                    focusedScale = 1.02f,
                                    focusedBorderColor = colors.accent,
                                    unfocusedBorderColor = colors.borderStrong,
                                    focusedBackground = colors.accentDim,
                                    unfocusedBackground = cardBg,
                                    onClick = onOpenAddRepoDialog
                                )
                                .padding(vertical = 12.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = null,
                                tint = colors.textPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = addRepoButtonLabel,
                                color = colors.textPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // RIGHT PANE (65%): Plugins Header + Search + Category Filter Chips + Scrollable Rows
                    Column(
                        modifier = Modifier
                            .weight(0.65f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(22.dp))
                            .background(panelBg)
                            .border(1.dp, colors.borderSubtle, RoundedCornerShape(22.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Header: Icon + Plugins + Count Pill
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = headerIcon,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = itemsHeadingLabel,
                                color = colors.textPrimary,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(pillBg)
                                    .padding(horizontal = 9.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = exploreItems.size.toString(),
                                    color = colors.textSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        // Search Bar + Tune Icon
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(cardBg)
                                    .border(1.dp, colors.borderSubtle, RoundedCornerShape(14.dp))
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Search,
                                    contentDescription = null,
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Box(modifier = Modifier.weight(1f)) {
                                    if (searchQuery.isEmpty()) {
                                        Text(
                                            text = searchPlaceholder,
                                            color = colors.textMuted,
                                            fontSize = 13.5.sp
                                        )
                                    }
                                    BasicTextField(
                                        value = searchQuery,
                                        onValueChange = onSearchChanged,
                                        singleLine = true,
                                        textStyle = TextStyle(color = colors.textPrimary, fontSize = 13.5.sp),
                                        cursorBrush = SolidColor(colors.accent),
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                        keyboardActions = KeyboardActions(onSearch = { keyboardController?.hide() }),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .focusRequester(searchFocusRequester)
                                    )
                                }
                                if (searchQuery.isNotEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .tvFocusable(
                                                shape = CircleShape,
                                                focusedBorderColor = colors.accent,
                                                onClick = { onSearchChanged("") }
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Outlined.Close, contentDescription = "Clear", tint = colors.textSecondary, modifier = Modifier.size(15.dp))
                                    }
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .tvFocusable(
                                        shape = RoundedCornerShape(12.dp),
                                        focusedScale = 1.05f,
                                        focusedBorderColor = colors.accent,
                                        unfocusedBorderColor = colors.borderSubtle,
                                        focusedBackground = cardFocusedBg,
                                        unfocusedBackground = cardBg,
                                        onClick = { activeTab = TvRepoShellTab.INSTALLED }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Tune,
                                    contentDescription = "Manage Installed",
                                    tint = colors.textPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        // Filter Chips Row (All | Providers | Extensions | Movie | Series | Anime)
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(end = 8.dp)
                        ) {
                            items(filterChips, key = { "chip_$it" }) { chip ->
                                val selected = chip == selectedFilterChip
                                Box(
                                    modifier = Modifier
                                        .tvFocusable(
                                            shape = CircleShape,
                                            focusedScale = 1.04f,
                                            focusedBorderColor = colors.accent,
                                            unfocusedBorderColor = if (selected) colors.accent else colors.borderSubtle,
                                            focusedBackground = if (selected) colors.accent else cardFocusedBg,
                                            unfocusedBackground = if (selected) colors.accent else cardBg,
                                            onClick = { onSelectFilterChip(chip) }
                                        )
                                        .padding(horizontal = 15.dp, vertical = 7.dp)
                                ) {
                                    Text(
                                        text = chip,
                                        color = if (selected) colors.onAccent else colors.textPrimary,
                                        fontSize = 12.5.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            }
                        }

                        // Scrollable Explore Plugin Rows
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(bottom = 8.dp)
                        ) {
                            if (exploreItems.isEmpty()) {
                                item(key = "explore_empty") {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(cardBg)
                                            .padding(32.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "No matching items found. Try another filter or add a repository.",
                                            color = colors.textSecondary,
                                            fontSize = 13.5.sp
                                        )
                                    }
                                }
                            } else {
                                items(exploreItems, key = { "exp_${it.id}" }) { item ->
                                    TvShellExploreItemRow(
                                        item = item,
                                        onPrimaryClick = { onInstallOrUpdateItem(item) },
                                        onSettingsClick = { onOpenItemSettings(item) },
                                        onInspectInstalled = {
                                            if (item.isInstalled) {
                                                selectedInstalledId = item.id
                                                activeTab = TvRepoShellTab.INSTALLED
                                            } else {
                                                onInstallOrUpdateItem(item)
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                // ── TAB 2: INSTALLED PLUGINS TWO-PANE DETAIL VIEW (Matching Image 3) ──
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // LEFT PANE (33%): Installed List + Bottom Stats Footer
                    Column(
                        modifier = Modifier
                            .weight(0.33f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(20.dp))
                            .background(panelBg)
                            .border(1.dp, colors.borderSubtle, RoundedCornerShape(20.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = headerIcon,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(19.dp)
                            )
                            Text(
                                text = installedHeadingLabel,
                                color = colors.textPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(colors.accent)
                                    .padding(horizontal = 9.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = installedItems.size.toString(),
                                    color = colors.onAccent,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (installedItems.isEmpty()) {
                                item(key = "no_installed") {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(cardBg)
                                            .padding(20.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "Nothing installed yet. Switch to $reposTabLabel to install.",
                                            color = colors.textSecondary,
                                            fontSize = 12.5.sp
                                        )
                                    }
                                }
                            } else {
                                items(installedItems, key = { "inst_${it.id}" }) { item ->
                                    val isSelected = selectedInstalledItem?.id == item.id
                                    TvShellInstalledListCard(
                                        item = item,
                                        selected = isSelected,
                                        onClick = { selectedInstalledId = item.id }
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = colors.borderSubtle)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = colors.accent, modifier = Modifier.size(14.dp))
                                Text(
                                    text = "${installedItems.size} Installed",
                                    color = colors.textPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(16.dp)
                                    .background(colors.borderSubtle)
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(Icons.Outlined.Update, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(14.dp))
                                Text(
                                    text = "$updatesAvailableCount Updates Available",
                                    color = colors.textSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }

                    // RIGHT PANE (67%): Full Detail Inspector + Direct Provider Settings Access
                    Box(
                        modifier = Modifier
                            .weight(0.67f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(20.dp))
                            .background(panelBg)
                            .border(1.dp, colors.borderSubtle, RoundedCornerShape(20.dp))
                            .padding(20.dp)
                    ) {
                        val detail = selectedInstalledItem
                        if (detail == null) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text(
                                    text = "Select an installed item on the left to inspect or configure settings.",
                                    color = colors.textSecondary,
                                    fontSize = 14.sp
                                )
                            }
                        } else {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                // Hero Header Row
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    TvShellIconBox(
                                        iconUrl = detail.iconUrl,
                                        title = detail.title,
                                        sizeDp = 76
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Text(
                                            text = detail.title,
                                            color = colors.textPrimary,
                                            fontSize = 24.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = detail.subtitle,
                                            color = colors.textSecondary,
                                            fontSize = 13.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (detail.tags.isNotEmpty()) {
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                detail.tags.take(6).forEach { tag ->
                                                    TvShellSmallTag(text = tag)
                                                }
                                            }
                                        }
                                    }

                                    // Status Badge (✓ Installed / Disabled)
                                    Row(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(
                                                if (detail.isEnabled) colors.statusSuccess.copy(alpha = 0.16f)
                                                else colors.surfaceHigh
                                            )
                                            .border(
                                                1.dp,
                                                if (detail.isEnabled) colors.statusSuccess.copy(alpha = 0.45f)
                                                else colors.borderSubtle,
                                                CircleShape
                                            )
                                            .padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (detail.isEnabled) Icons.Filled.CheckCircle else Icons.Outlined.PauseCircleOutline,
                                            contentDescription = null,
                                            tint = if (detail.isEnabled) colors.statusSuccess else colors.textSecondary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = if (detail.isEnabled) "Installed" else "Disabled",
                                            color = if (detail.isEnabled) colors.statusSuccess else colors.textSecondary,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                // 4-Button Action Bar: Settings/Open | Disable/Enable | Check Updates | Uninstall
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    // Primary Accent Button: Provider Settings / Open
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .tvFocusable(
                                                shape = RoundedCornerShape(14.dp),
                                                focusedScale = 1.03f,
                                                focusedBorderColor = Color.White,
                                                unfocusedBorderColor = colors.accent,
                                                focusedBackground = colors.accent,
                                                unfocusedBackground = colors.accent.copy(alpha = 0.9f),
                                                onClick = { onOpenItemSettings(detail) }
                                            )
                                            .padding(horizontal = 12.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (detail.isLoadingSettings) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                strokeWidth = 2.dp,
                                                color = colors.onAccent
                                            )
                                        } else {
                                            Icon(
                                                imageVector = if (detail.supportsSettings) Icons.Outlined.Settings else Icons.Outlined.PlayCircleOutline,
                                                contentDescription = null,
                                                tint = colors.onAccent,
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = detail.openButtonLabel,
                                            color = colors.onAccent,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )
                                    }

                                    if (detail.supportsToggleEnabled) {
                                        TvShellDetailActionButton(
                                            icon = if (detail.isEnabled) Icons.Outlined.PauseCircleOutline else Icons.Outlined.PlayArrow,
                                            label = if (detail.isEnabled) "Disable" else "Enable",
                                            onClick = { onToggleItemEnabled(detail) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }

                                    TvShellDetailActionButton(
                                        icon = Icons.Outlined.Refresh,
                                        label = if (detail.hasUpdate) "Update" else "Check Updates",
                                        isLoading = detail.isBusy,
                                        onClick = { onCheckItemUpdate(detail) },
                                        modifier = Modifier.weight(1.15f)
                                    )

                                    if (detail.supportsUninstall) {
                                        TvShellDetailActionButton(
                                            icon = Icons.Outlined.DeleteOutline,
                                            label = "Uninstall",
                                            tint = colors.statusError,
                                            onClick = { onUninstallItem(detail) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }

                                // Description Box
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(cardBg)
                                        .border(1.dp, colors.borderSubtle, RoundedCornerShape(16.dp))
                                        .padding(16.dp)
                                ) {
                                    Text(
                                        text = detail.description.ifBlank {
                                            "${detail.title} provider integrated into Hikari TV for fast, reliable discovery and playback."
                                        },
                                        color = colors.textPrimary.copy(alpha = 0.9f),
                                        fontSize = 13.5.sp,
                                        lineHeight = 20.sp
                                    )
                                }

                                // 4-Column Metadata Grid (Type | Version | Status/Installed On | Size)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(cardBg)
                                        .border(1.dp, colors.borderSubtle, RoundedCornerShape(16.dp))
                                        .padding(horizontal = 14.dp, vertical = 14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    TvShellMetadataCell(
                                        icon = Icons.Outlined.Category,
                                        label = "Type",
                                        value = detail.typeLabel,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TvShellMetadataCell(
                                        icon = Icons.Outlined.Tag,
                                        label = "Version",
                                        value = detail.versionLabel,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TvShellMetadataCell(
                                        icon = Icons.Outlined.CalendarToday,
                                        label = "Status",
                                        value = detail.installedOnLabel,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TvShellMetadataCell(
                                        icon = Icons.Outlined.Storage,
                                        label = "Size",
                                        value = detail.sizeLabel,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                // Tag Section
                                val tagList = detail.detailTags.ifEmpty { detail.tags }
                                if (tagList.isNotEmpty()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(
                                            text = "Tag",
                                            color = colors.textPrimary,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            tagList.forEach { tag ->
                                                Row(
                                                    modifier = Modifier
                                                        .clip(CircleShape)
                                                        .background(cardBg)
                                                        .border(1.dp, colors.borderSubtle, CircleShape)
                                                        .padding(horizontal = 13.dp, vertical = 7.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.Tag,
                                                        contentDescription = null,
                                                        tint = colors.accent,
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                    Text(
                                                        text = tag,
                                                        color = colors.textPrimary,
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                // Bottom Footer: Repository + Package
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(cardBg)
                                        .border(1.dp, colors.borderSubtle, RoundedCornerShape(14.dp))
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Outlined.Layers, contentDescription = null, tint = colors.accent, modifier = Modifier.size(16.dp))
                                        Text("Repository:", color = colors.textSecondary, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            text = detail.repositoryName,
                                            color = colors.textPrimary,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Outlined.Inventory2, contentDescription = null, tint = colors.accent, modifier = Modifier.size(16.dp))
                                        Text("Package:", color = colors.textSecondary, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            text = detail.packageId.ifBlank { detail.id },
                                            color = colors.textPrimary,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Floating Status Toast (0dp vertical layout cost — never pushes repositories/plugins lists down!)
        if (!bannerMessage.isNullOrBlank()) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 10.dp, start = 24.dp, end = 24.dp)
                    .clip(CircleShape)
                    .background(
                        if (bannerIsError) colors.statusError.copy(alpha = 0.94f)
                        else colors.surfaceHigh.copy(alpha = 0.96f)
                    )
                    .border(
                        1.dp,
                        if (bannerIsError) Color.White.copy(alpha = 0.45f) else colors.accent.copy(alpha = 0.6f),
                        CircleShape
                    )
                    .padding(horizontal = 16.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = bannerMessage,
                    color = if (bannerIsError) Color.White else colors.textPrimary,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .tvFocusable(
                            shape = CircleShape,
                            focusedBorderColor = Color.White,
                            onClick = onDismissBanner
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Dismiss",
                        tint = if (bannerIsError) Color.White else colors.textSecondary,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }

        // Repository ⋮ Quick Actions Modal Dialog
        repoActionMenuTarget?.let { targetRepo ->
            TvModalFocusScope(onDismissRequest = { repoActionMenuTarget = null }) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.65f)),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = colors.surfaceLow,
                        border = BorderStroke(1.dp, colors.borderStrong),
                        modifier = Modifier.width(420.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = targetRepo.name,
                                color = colors.textPrimary,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = targetRepo.subtitleUrl,
                                color = colors.textSecondary,
                                fontSize = 12.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            TvShellModalActionRow(
                                icon = Icons.Outlined.Refresh,
                                label = "Refresh Repository",
                                onClick = {
                                    repoActionMenuTarget = null
                                    onRefreshRepo(targetRepo.id)
                                }
                            )
                            TvShellModalActionRow(
                                icon = Icons.Outlined.Download,
                                label = "Install All From Repository",
                                onClick = {
                                    repoActionMenuTarget = null
                                    onInstallAllInRepo(targetRepo.id)
                                }
                            )
                            if (targetRepo.canDelete) {
                                TvShellModalActionRow(
                                    icon = Icons.Outlined.DeleteOutline,
                                    label = "Remove Repository",
                                    tint = colors.statusError,
                                    onClick = {
                                        repoActionMenuTarget = null
                                        onDeleteRepo(targetRepo.id)
                                    }
                                )
                            }
                            TvShellModalActionRow(
                                icon = Icons.Outlined.Close,
                                label = "Cancel",
                                onClick = { repoActionMenuTarget = null }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TvShellTabButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = UniversalTvTheme.colors
    Box(
        modifier = Modifier
            .tvFocusable(
                shape = RoundedCornerShape(12.dp),
                focusedScale = 1.03f,
                focusedBorderColor = if (selected) Color.White else colors.accent,
                unfocusedBorderColor = Color.Transparent,
                focusedBackground = if (selected) colors.accent else colors.surfaceHigh,
                unfocusedBackground = if (selected) colors.accent else Color.Transparent,
                onClick = onClick
            )
            .padding(horizontal = 20.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) colors.onAccent else colors.textPrimary,
            fontSize = 13.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
        )
    }
}

@Composable
private fun TvShellStatTile(
    icon: ImageVector,
    count: Int,
    label: String,
    modifier: Modifier = Modifier
) {
    val colors = UniversalTvTheme.colors
    Row(
        modifier = modifier.padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(colors.surfaceHigh),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = colors.accent, modifier = Modifier.size(19.dp))
        }
        Column {
            Text(
                text = count.toString(),
                color = colors.textPrimary,
                fontSize = 19.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = label,
                color = colors.textSecondary,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TvShellCompactActionButton(
    icon: ImageVector,
    label: String,
    tint: Color? = null,
    isLoading: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = UniversalTvTheme.colors
    val iconColor = tint ?: colors.textPrimary
    Row(
        modifier = modifier
            .tvFocusable(
                shape = RoundedCornerShape(12.dp),
                focusedScale = 1.03f,
                focusedBorderColor = colors.accent,
                unfocusedBorderColor = colors.borderSubtle,
                focusedBackground = colors.surfaceHigh,
                unfocusedBackground = colors.surface,
                onClick = onClick
            )
            .padding(horizontal = 6.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isLoading) {
            CircularProgressIndicator(modifier = Modifier.size(13.dp), strokeWidth = 2.dp, color = colors.accent)
        } else {
            Icon(icon, contentDescription = label, tint = iconColor, modifier = Modifier.size(14.dp))
        }
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            color = iconColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun TvShellRepoCard(
    repo: TvShellRepoCardModel,
    onClick: () -> Unit,
    onOpenMenu: () -> Unit
) {
    val colors = UniversalTvTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .tvFocusable(
                    shape = RoundedCornerShape(15.dp),
                    focusedScale = 1.015f,
                    focusedBorderColor = colors.accent,
                    unfocusedBorderColor = if (repo.isSelected) colors.accent else colors.borderSubtle,
                    focusedBackground = colors.surfaceHigh,
                    unfocusedBackground = if (repo.isSelected) colors.accentDim.copy(alpha = 0.45f) else colors.surface,
                    onClick = onClick
                )
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TvShellIconBox(iconUrl = repo.iconUrl, title = repo.name, sizeDp = 42)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = repo.name,
                    color = colors.textPrimary,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = repo.subtitleUrl,
                    color = colors.textSecondary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TvShellSmallTag(text = repo.itemCountLabel)
                    TvShellSmallTag(text = repo.versionLabel)
                }
            }
        }

        Box(
            modifier = Modifier
                .size(34.dp)
                .tvFocusable(
                    shape = CircleShape,
                    focusedScale = 1.08f,
                    focusedBorderColor = colors.accent,
                    unfocusedBorderColor = colors.borderSubtle,
                    focusedBackground = colors.surfaceHigh,
                    unfocusedBackground = colors.surface,
                    onClick = onOpenMenu
                ),
            contentAlignment = Alignment.Center
        ) {
            if (repo.isRefreshing || repo.isBusy) {
                CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = colors.accent)
            } else {
                Icon(Icons.Outlined.MoreVert, contentDescription = "Repository Actions", tint = colors.textSecondary, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TvShellExploreItemRow(
    item: TvShellItemModel,
    onPrimaryClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onInspectInstalled: () -> Unit
) {
    val colors = UniversalTvTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.surface)
            .border(1.dp, colors.borderSubtle, RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .tvFocusable(
                    shape = RoundedCornerShape(12.dp),
                    focusedScale = 1.01f,
                    focusedBorderColor = colors.accent,
                    unfocusedBorderColor = Color.Transparent,
                    focusedBackground = colors.surfaceHigh,
                    unfocusedBackground = Color.Transparent,
                    onClick = onInspectInstalled
                )
                .padding(4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            TvShellIconBox(iconUrl = item.iconUrl, title = item.title, sizeDp = 50)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = item.title,
                    color = colors.textPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (item.subtitle.isNotBlank()) {
                    Text(
                        text = item.subtitle,
                        color = colors.textSecondary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (item.tags.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        item.tags.take(5).forEach { tag ->
                            TvShellSmallTag(text = tag)
                        }
                    }
                }
            }
        }

        // Direct TV Provider Settings button on installed items
        if (item.isInstalled && item.supportsSettings) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .tvFocusable(
                        shape = RoundedCornerShape(12.dp),
                        focusedScale = 1.06f,
                        focusedBorderColor = colors.accent,
                        unfocusedBorderColor = colors.borderSubtle,
                        focusedBackground = colors.accentDim,
                        unfocusedBackground = colors.surfaceHigh,
                        onClick = onSettingsClick
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (item.isLoadingSettings) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = colors.accent)
                } else {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = "Provider Settings",
                        tint = colors.accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Install / Update / Installed Pill Button
        val actionLabel = when {
            item.hasUpdate -> "Update"
            item.isInstalled -> "Installed"
            else -> "Install"
        }
        val actionBg = when {
            item.hasUpdate -> colors.accent
            item.isInstalled -> colors.statusSuccess.copy(alpha = 0.16f)
            else -> colors.surfaceHigh
        }
        val actionFg = when {
            item.hasUpdate -> colors.onAccent
            item.isInstalled -> colors.statusSuccess
            else -> colors.textPrimary
        }

        Row(
            modifier = Modifier
                .width(106.dp)
                .tvFocusable(
                    shape = RoundedCornerShape(12.dp),
                    focusedScale = 1.04f,
                    focusedBorderColor = colors.accent,
                    unfocusedBorderColor = if (item.isInstalled && !item.hasUpdate) colors.statusSuccess.copy(alpha = 0.4f) else colors.borderStrong,
                    focusedBackground = if (item.hasUpdate) colors.accent else colors.accentDim,
                    unfocusedBackground = actionBg,
                    onClick = {
                        if (item.isInstalled && !item.hasUpdate) onInspectInstalled()
                        else onPrimaryClick()
                    }
                )
                .padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (item.isBusy) {
                CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 2.dp, color = colors.accent)
            } else {
                Icon(
                    imageVector = if (item.isInstalled && !item.hasUpdate) Icons.Outlined.Check else Icons.Outlined.Download,
                    contentDescription = null,
                    tint = actionFg,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = actionLabel,
                    color = actionFg,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun TvShellInstalledListCard(
    item: TvShellItemModel,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = UniversalTvTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .tvFocusable(
                shape = RoundedCornerShape(15.dp),
                focusedScale = 1.015f,
                focusedBorderColor = colors.accent,
                unfocusedBorderColor = if (selected) colors.accent else colors.borderSubtle,
                focusedBackground = colors.surfaceHigh,
                unfocusedBackground = if (selected) colors.accentDim.copy(alpha = 0.45f) else colors.surface,
                onClick = onClick
            )
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        TvShellIconBox(iconUrl = item.iconUrl, title = item.title, sizeDp = 42)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = item.title,
                color = colors.textPrimary,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = item.subtitle.ifBlank { item.repositoryName },
                color = colors.textSecondary,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            TvShellSmallTag(text = item.versionLabel)
        }
        Icon(
            imageVector = Icons.Filled.CheckCircle,
            contentDescription = null,
            tint = if (item.isEnabled) colors.accent else colors.textMuted,
            modifier = Modifier.size(19.dp)
        )
    }
}

@Composable
private fun TvShellDetailActionButton(
    icon: ImageVector,
    label: String,
    tint: Color? = null,
    isLoading: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = UniversalTvTheme.colors
    val fg = tint ?: colors.textPrimary
    Row(
        modifier = modifier
            .tvFocusable(
                shape = RoundedCornerShape(14.dp),
                focusedScale = 1.03f,
                focusedBorderColor = colors.accent,
                unfocusedBorderColor = colors.borderSubtle,
                focusedBackground = colors.surfaceHigh,
                unfocusedBackground = colors.surface,
                onClick = onClick
            )
            .padding(horizontal = 10.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isLoading) {
            CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 2.dp, color = colors.accent)
        } else {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(16.dp))
        }
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            color = fg,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun TvShellMetadataCell(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val colors = UniversalTvTheme.colors
    Row(
        modifier = modifier.padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(colors.accentDim),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = colors.accent, modifier = Modifier.size(17.dp))
        }
        Column {
            Text(text = label, color = colors.textSecondary, fontSize = 11.sp)
            Text(
                text = value,
                color = colors.textPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TvShellSmallTag(text: String) {
    val colors = UniversalTvTheme.colors
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(colors.surfaceHigh.copy(alpha = 0.85f))
            .border(0.5.dp, colors.borderSubtle, CircleShape)
            .padding(horizontal = 8.dp, vertical = 2.dp)
    ) {
        Text(
            text = text,
            color = colors.textSecondary,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
private fun TvShellIconBox(
    iconUrl: String?,
    title: String,
    sizeDp: Int
) {
    val colors = UniversalTvTheme.colors
    val req = rememberLiveTvImageRequest(iconUrl)
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(RoundedCornerShape((sizeDp / 4).dp))
            .background(colors.surfaceHigh)
            .border(1.dp, colors.borderSubtle, RoundedCornerShape((sizeDp / 4).dp)),
        contentAlignment = Alignment.Center
    ) {
        if (req != null) {
            AsyncImage(
                model = req,
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = title.trim().take(2).uppercase().ifBlank { "K" },
                color = colors.accent,
                fontSize = (sizeDp / 3).sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

@Composable
private fun TvShellModalActionRow(
    icon: ImageVector,
    label: String,
    tint: Color? = null,
    onClick: () -> Unit
) {
    val colors = UniversalTvTheme.colors
    val fg = tint ?: colors.textPrimary
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .tvFocusable(
                shape = RoundedCornerShape(14.dp),
                focusedScale = 1.02f,
                focusedBorderColor = colors.accent,
                unfocusedBorderColor = colors.borderSubtle,
                focusedBackground = colors.surfaceHigh,
                unfocusedBackground = colors.surface,
                onClick = onClick
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
        Text(text = label, color = fg, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}

/**
 * Reusable TV D-pad Modal Dialog for adding a Repository URL / Add-on Manifest / Website URL.
 */
@Composable
internal fun TvShellAddUrlDialog(
    title: String,
    subtitle: String,
    placeholder: String,
    value: String,
    confirmLabel: String = "Add",
    isBusy: Boolean = false,
    onValueChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = UniversalTvTheme.colors
    val inputFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        runCatching { inputFocus.requestFocus() }
    }

    TvModalFocusScope(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.7f)),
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
                        text = title,
                        color = colors.textPrimary,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = subtitle,
                        color = colors.textSecondary,
                        fontSize = 13.sp
                    )
                    OutlinedTextField(
                        value = value,
                        onValueChange = onValueChange,
                        singleLine = true,
                        placeholder = { Text(placeholder, color = colors.textMuted) },
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.accent,
                            unfocusedBorderColor = colors.borderStrong,
                            focusedTextColor = colors.textPrimary,
                            unfocusedTextColor = colors.textPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(inputFocus)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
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
                        Row(
                            modifier = Modifier
                                .tvFocusable(
                                    shape = RoundedCornerShape(12.dp),
                                    focusedBorderColor = Color.White,
                                    focusedBackground = colors.accent,
                                    unfocusedBackground = colors.accent,
                                    onClick = { if (!isBusy) onConfirm() }
                                )
                                .padding(horizontal = 20.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (isBusy) {
                                CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = colors.onAccent)
                            }
                            Text(confirmLabel, color = colors.onAccent, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
