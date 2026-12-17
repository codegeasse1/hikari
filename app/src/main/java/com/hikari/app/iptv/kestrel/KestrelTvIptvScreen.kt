// SPDX-License-Identifier: GPL-3.0-or-later
package com.hikari.app.iptv.kestrel

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.PlaylistAdd
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.SportsSoccer
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.TheaterComedy
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.collectAsState
import coil.compose.AsyncImage
import kotlinx.coroutines.delay

private const val TV_IPTV_ALL_KEY = "__ALL__"
private const val TV_IPTV_FAV_KEY = "__FAVORITES__"
private const val TV_IPTV_PAGE_STEP = 60

/**
 * Android TV IPTV Home Screen:
 * - Deep obsidian canvas (#0D0D13)
 * - Left tall rounded dark-glass panel split into:
 *     1) Narrow far-left mini rail: Back/Sidebar (<) at top, Live TV & Favorites circles in center
 *     2) "Live TV's" category list with rounded icon badges & glowing white active/focus outline
 * - Right content area:
 *     - Top-right Search & Manage/Playlists circular controls (inline TV search bar when toggled)
 *     - 2-column grid of large horizontal channel cards with signature vertical white left-edge
 *       focus bar, dark square logo box, channel title, subtitle, and bottom-right favorite star
 */
@Composable
fun TvIptvScreen(
    viewModel: IptvViewModel,
    onOpenChannel: (String) -> Unit,
    onOpenManage: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val openSidebar = LocalTvOpenSidebar.current

    var favoritesOnlyRail by remember { mutableStateOf(false) }
    var selectedGroupKey by remember { mutableStateOf<String?>(null) }
    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var visibleLimit by remember { mutableIntStateOf(TV_IPTV_PAGE_STEP) }

    val firstCategoryFocus = remember { FocusRequester() }
    val searchInputFocus = remember { FocusRequester() }
    val gridState = rememberLazyGridState()

    // Default to first available group (e.g. Movies/General) once loaded
    LaunchedEffect(state.groups) {
        if (selectedGroupKey == null && state.groups.isNotEmpty()) {
            selectedGroupKey = state.groups.first().originalName
        }
    }

    LaunchedEffect(Unit) {
        delay(80L)
        runCatching { firstCategoryFocus.requestFocus() }
    }

    LaunchedEffect(searchOpen) {
        if (searchOpen) {
            delay(60L)
            runCatching { searchInputFocus.requestFocus() }
        }
    }

    BackHandler(enabled = searchOpen) {
        searchOpen = false
        searchQuery = ""
    }

    val activeChannels: List<IptvChannel> = remember(
        favoritesOnlyRail,
        selectedGroupKey,
        searchQuery,
        state.visibleChannels,
        state.channelsByGroup,
        state.favoriteChannelIds
    ) {
        val base = when {
            favoritesOnlyRail || selectedGroupKey == TV_IPTV_FAV_KEY ->
                state.visibleChannels.filter { it.id in state.favoriteChannelIds }
            selectedGroupKey == null || selectedGroupKey == TV_IPTV_ALL_KEY ->
                state.visibleChannels
            else ->
                state.channelsByGroup[selectedGroupKey].orEmpty()
        }
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) base
        else base.filter { ch ->
            ch.name.lowercase().contains(q) ||
                ch.groupTitle.lowercase().contains(q) ||
                ch.number.toString().contains(q)
        }
    }

    LaunchedEffect(favoritesOnlyRail, selectedGroupKey, searchQuery) {
        visibleLimit = TV_IPTV_PAGE_STEP
        gridState.scrollToItem(0)
    }

    val displayedChannels = remember(activeChannels, visibleLimit) {
        if (activeChannels.size <= visibleLimit) activeChannels
        else activeChannels.take(visibleLimit)
    }

    // Automatically extend pagination as user scrolls near bottom
    val lastVisibleIndex = gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
    LaunchedEffect(lastVisibleIndex, activeChannels.size, visibleLimit) {
        if (visibleLimit < activeChannels.size && lastVisibleIndex >= visibleLimit - 12) {
            visibleLimit = (visibleLimit + TV_IPTV_PAGE_STEP).coerceAtMost(activeChannels.size)
        }
    }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0D0D13))
            .padding(horizontal = 24.dp, vertical = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        // LEFT TALL ROUNDED PANEL: Far-left mini icon rail + "Live TV's" category list
        Row(
            modifier = Modifier
                .width(308.dp)
                .fillMaxHeight()
                .clip(RoundedCornerShape(22.dp))
                .background(Color(0xFF161620))
                .border(1.dp, Color.White.copy(alpha = 0.09f), RoundedCornerShape(22.dp))
        ) {
            // Far-left narrow vertical mini-rail (< back at top, Live TV & Star Favorites in center)
            Column(
                modifier = Modifier
                    .width(64.dp)
                    .fillMaxHeight()
                    .background(Color(0xFF13131C))
                    .padding(vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top Back / Open TV Sidebar button (<)
                TvIptvRailCircleButton(
                    icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    contentDescription = "Open Menu",
                    active = false,
                    onClick = { openSidebar?.invoke() }
                )

                // Center Mini Rail Icons: Live TV & Favorites Star
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    TvIptvRailCircleButton(
                        icon = Icons.Outlined.Tv,
                        contentDescription = "Live TV Categories",
                        active = !favoritesOnlyRail,
                        onClick = {
                            favoritesOnlyRail = false
                            if (selectedGroupKey == TV_IPTV_FAV_KEY) {
                                selectedGroupKey = state.groups.firstOrNull()?.originalName ?: TV_IPTV_ALL_KEY
                            }
                        }
                    )

                    TvIptvRailCircleButton(
                        icon = Icons.Rounded.Star,
                        contentDescription = "Favorite Channels",
                        active = favoritesOnlyRail,
                        onClick = {
                            favoritesOnlyRail = true
                            selectedGroupKey = TV_IPTV_FAV_KEY
                        }
                    )
                }

                // Bottom Refresh action
                TvIptvRailCircleButton(
                    icon = Icons.Outlined.Refresh,
                    contentDescription = "Refresh Playlists",
                    active = false,
                    onClick = { viewModel.refreshNow() }
                )
            }

            // Hairline vertical divider between mini-rail and category list
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .fillMaxHeight()
                    .background(Color.White.copy(alpha = 0.07f))
            )

            // Inner "Live TV's" Category List
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(horizontal = 14.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = if (favoritesOnlyRail) "Favorites" else "Live TV's",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 6.dp)
                )

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 16.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    if (state.groups.isEmpty() && !state.isLoading) {
                        item(key = "cat_all_fallback") {
                            TvIptvCategoryRow(
                                label = "All Channels",
                                icon = Icons.Outlined.LiveTv,
                                selected = !favoritesOnlyRail,
                                focusRequester = firstCategoryFocus,
                                onClick = {
                                    favoritesOnlyRail = false
                                    selectedGroupKey = TV_IPTV_ALL_KEY
                                }
                            )
                        }
                    } else {
                        itemsIndexed(
                            items = state.groups,
                            key = { _, grp -> "grp_${grp.originalName}" }
                        ) { idx, grp ->
                            val isSelected = !favoritesOnlyRail && selectedGroupKey == grp.originalName
                            TvIptvCategoryRow(
                                label = grp.displayName,
                                icon = resolveCategoryIcon(grp.displayName),
                                selected = isSelected,
                                focusRequester = if (idx == 0) firstCategoryFocus else null,
                                onClick = {
                                    favoritesOnlyRail = false
                                    selectedGroupKey = grp.originalName
                                }
                            )
                        }
                        item(key = "cat_all_channels") {
                            val isAllSelected = !favoritesOnlyRail && selectedGroupKey == TV_IPTV_ALL_KEY
                            TvIptvCategoryRow(
                                label = "All Channels",
                                icon = Icons.Outlined.LiveTv,
                                selected = isAllSelected,
                                onClick = {
                                    favoritesOnlyRail = false
                                    selectedGroupKey = TV_IPTV_ALL_KEY
                                }
                            )
                        }
                    }
                }
            }
        }

        // RIGHT AREA: Top Search + Manage/Profile controls & 2-Column Channel Cards Grid
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Top Header Row: Optional Inline Search Bar + Right Search & Manage Circle Buttons
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End
            ) {
                if (searchOpen) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF1A1A25))
                            .border(1.dp, Color.White.copy(alpha = 0.24f), CircleShape)
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.72f),
                            modifier = Modifier.size(18.dp)
                        )
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            textStyle = TextStyle(
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            cursorBrush = SolidColor(Color.White),
                            modifier = Modifier
                                .weight(1f)
                                .focusRequester(searchInputFocus),
                            decorationBox = { inner ->
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = "Search channels by name or number...",
                                        color = Color.White.copy(alpha = 0.45f),
                                        fontSize = 14.sp
                                    )
                                }
                                inner()
                            }
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                }

                // Circular Search Toggle Button
                TvIptvTopActionCircle(
                    icon = if (searchOpen) Icons.Rounded.Close else Icons.Outlined.Search,
                    contentDescription = if (searchOpen) "Close Search" else "Search Channels",
                    accentFill = false,
                    onClick = {
                        if (searchOpen) {
                            searchOpen = false
                            searchQuery = ""
                        } else {
                            searchOpen = true
                        }
                    }
                )

                Spacer(modifier = Modifier.width(12.dp))

                // Circular Playlist / Manage Action Badge (top-right circular badge)
                TvIptvTopActionCircle(
                    icon = Icons.Outlined.Tune,
                    contentDescription = "Manage IPTV Playlists",
                    accentFill = true,
                    onClick = onOpenManage
                )
            }

            // Main 2-Column Channel Cards Grid
            when {
                state.isLoading && state.visibleChannels.isEmpty() -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(34.dp)
                            )
                            Text(
                                text = "Loading Live TV channels...",
                                fontSize = 14.sp,
                                color = Color.White.copy(alpha = 0.72f)
                            )
                        }
                    }
                }

                displayedChannels.isEmpty() -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = if (favoritesOnlyRail) Icons.Outlined.StarOutline else Icons.Outlined.PlaylistAdd,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.45f),
                                modifier = Modifier.size(44.dp)
                            )
                            Text(
                                text = when {
                                    searchQuery.isNotBlank() -> "No channels match \"$searchQuery\""
                                    favoritesOnlyRail -> "No favorite channels yet"
                                    else -> "No IPTV channels available"
                                },
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                            Text(
                                text = if (favoritesOnlyRail) {
                                    "Press Menu on any channel card to star it"
                                } else {
                                    "Open Manage Playlists in the top-right to add an M3U playlist"
                                },
                                fontSize = 13.sp,
                                color = Color.White.copy(alpha = 0.55f)
                            )
                        }
                    }
                }

                else -> {
                    LazyVerticalGrid(
                        state = gridState,
                        columns = GridCells.Fixed(2),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        contentPadding = PaddingValues(start = 6.dp, end = 4.dp, bottom = 24.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        itemsIndexed(
                            items = displayedChannels,
                            key = { _, ch -> ch.id }
                        ) { _, channel ->
                            val isFav = channel.id in state.favoriteChannelIds
                            TvIptvChannelCard(
                                channel = channel,
                                isFavorite = isFav,
                                onClick = {
                                    viewModel.recordRecentlyWatched(channel.id)
                                    onOpenChannel(channel.id)
                                },
                                onToggleFavorite = {
                                    viewModel.toggleChannelFavorite(channel.id)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TvIptvRailCircleButton(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .size(40.dp)
            .onFocusChanged { focused = it.isFocused || it.hasFocus }
            .tvFocusable(
                shape = CircleShape,
                focusedScale = 1.08f,
                focusedBorderColor = Color.White,
                unfocusedBorderColor = if (active) Color.White.copy(alpha = 0.38f) else Color.White.copy(alpha = 0.12f),
                focusedBackground = Color.White,
                unfocusedBackground = if (active) Color.White.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.08f),
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = when {
                focused -> Color.Black
                active -> Color.White
                else -> Color.White.copy(alpha = 0.68f)
            },
            modifier = Modifier.size(19.dp)
        )
    }
}

@Composable
private fun TvIptvTopActionCircle(
    icon: ImageVector,
    contentDescription: String,
    accentFill: Boolean,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .size(42.dp)
            .onFocusChanged { focused = it.isFocused || it.hasFocus }
            .tvFocusable(
                shape = CircleShape,
                focusedScale = 1.08f,
                focusedBorderColor = Color.White,
                unfocusedBorderColor = if (accentFill) Color.White.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.14f),
                focusedBackground = Color.White,
                unfocusedBackground = if (accentFill) Color(0xFFDC2626) else Color(0xFF1C1C28),
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (focused) Color.Black else Color.White,
            modifier = Modifier.size(19.dp)
        )
    }
}

@Composable
private fun TvIptvCategoryRow(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    focusRequester: FocusRequester? = null,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .onFocusChanged { focused = it.isFocused || it.hasFocus }
            .tvFocusable(
                shape = shape,
                focusedScale = 1.02f,
                focusedBorderColor = Color.White,
                unfocusedBorderColor = if (selected) Color.White.copy(alpha = 0.42f) else Color.Transparent,
                focusedBorderWidth = 1.6.dp,
                unfocusedBorderWidth = 1.dp,
                focusedBackground = Color(0xFF282838),
                unfocusedBackground = if (selected) Color(0xFF232332) else Color.Transparent,
                focusRequester = focusRequester,
                onClick = onClick
            )
    ) {
        // Left vertical white indicator bar on focused/selected category
        if (focused || selected) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .width(3.dp)
                    .height(24.dp)
                    .clip(RoundedCornerShape(topEnd = 3.dp, bottomEnd = 3.dp))
                    .background(Color.White)
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(
                        if (focused || selected) Color.White.copy(alpha = 0.16f)
                        else Color.White.copy(alpha = 0.06f)
                    )
                    .border(
                        width = 1.dp,
                        color = Color.White.copy(alpha = if (focused || selected) 0.28f else 0.10f),
                        shape = RoundedCornerShape(9.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (focused || selected) Color.White else Color.White.copy(alpha = 0.70f),
                    modifier = Modifier.size(18.dp)
                )
            }

            Text(
                text = label,
                fontSize = 14.sp,
                fontWeight = if (focused || selected) FontWeight.Bold else FontWeight.Medium,
                color = if (focused || selected) Color.White else Color.White.copy(alpha = 0.72f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun TvIptvChannelCard(
    channel: IptvChannel,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val cardShape = RoundedCornerShape(10.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(148.dp)
            .onPreviewKeyEvent { ev ->
                if (ev.type == KeyEventType.KeyDown &&
                    (ev.key == Key.Menu || ev.key == Key.Bookmark || ev.key == Key.Info)
                ) {
                    onToggleFavorite()
                    true
                } else {
                    false
                }
            }
    ) {
        // Main Horizontal Channel Card
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 6.dp)
                .onFocusChanged { focused = it.isFocused || it.hasFocus }
                .tvFocusable(
                    shape = cardShape,
                    focusedScale = 1.02f,
                    focusedBorderColor = Color.White.copy(alpha = 0.55f),
                    unfocusedBorderColor = Color.White.copy(alpha = 0.09f),
                    focusedBorderWidth = 1.2.dp,
                    unfocusedBorderWidth = 1.dp,
                    focusedBackground = Color(0xFF262433),
                    unfocusedBackground = Color(0xFF191823),
                    onClick = onClick
                )
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Left Dark Square Channel Logo Box
            Box(
                modifier = Modifier
                    .size(116.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF0E0E15))
                    .border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(8.dp))
                    .padding(12.dp),
                contentAlignment = Alignment.Center
            ) {
                val logoReq = rememberKestrelTvImageRequest(
                    url = channel.logoUrl,
                    headers = emptyMap(),
                    width = 220,
                    height = 220,
                    fastScroll = false
                )
                if (logoReq != null) {
                    AsyncImage(
                        model = logoReq,
                        contentDescription = channel.name,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text(
                        text = channel.name.take(3).uppercase(),
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White.copy(alpha = 0.78f),
                        maxLines = 1
                    )
                }
            }

            // Right Metadata + Bottom-Right Favorite Star
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(vertical = 4.dp)
            ) {
                Column(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = channel.name,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    val subtitle = buildString {
                        append("CH ${channel.number}")
                        if (channel.groupTitle.isNotBlank()) {
                            append(" • ${channel.groupTitle}")
                        }
                        if (!channel.country.isNullOrBlank()) {
                            append(" • ${channel.country}")
                        }
                    }
                    Text(
                        text = subtitle,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Normal,
                        color = Color.White.copy(alpha = 0.54f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Bottom-Right Star Indicator (Orange when favorited, outlined when not)
                Icon(
                    imageVector = if (isFavorite) Icons.Rounded.Star else Icons.Outlined.StarOutline,
                    contentDescription = if (isFavorite) "Favorited" else "Favorite",
                    tint = if (isFavorite) Color(0xFFF59E0B) else Color.White.copy(alpha = 0.42f),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(20.dp)
                )
            }
        }

        // Signature Vertical White Left-Edge Focus Bar (matches reference Nat Geo Wild HD card)
        if (focused) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .width(4.dp)
                    .height(86.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color.White)
            )
        }
    }
}

private fun resolveCategoryIcon(name: String): ImageVector {
    val n = name.lowercase()
    return when {
        n.contains("movie") || n.contains("cinema") || n.contains("film") -> Icons.Outlined.Movie
        n.contains("sport") || n.contains("football") || n.contains("cricket") -> Icons.Outlined.SportsSoccer
        n.contains("music") || n.contains("radio") -> Icons.Outlined.MusicNote
        n.contains("news") -> Icons.Outlined.Newspaper
        n.contains("shop") -> Icons.Outlined.ShoppingBag
        n.contains("entertain") || n.contains("comedy") || n.contains("general") -> Icons.Outlined.TheaterComedy
        else -> Icons.Outlined.Category
    }
}
