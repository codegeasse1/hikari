// SPDX-License-Identifier: GPL-3.0-or-later
package com.hikari.app.iptv.kestrel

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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material.icons.outlined.PlaylistAdd
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.collectAsState
import coil.compose.AsyncImage

private const val PHONE_IPTV_ALL = "__ALL__"
private const val PHONE_IPTV_FAVORITES = "__FAV__"
private const val PHONE_IPTV_RECENT = "__RECENT__"
private const val PHONE_IPTV_PAGE_SIZE = 60

/**
 * Brand-New Modern Phone IPTV UI:
 * - Obsidian glass header with Back button (when opened from Profile), Live count badge,
 *   Refresh, quick Add Playlist (+), and Manage Playlists button
 * - Floating glass Search Bar + Horizontal Category Pills (All, Favorites, Recent, and all Groups)
 * - Compact Recently Watched horizontal live carousel
 * - 2-Column modern live channel grid with channel number, crisp logo stage, LIVE dot, and one-tap favorite star
 */
@Composable
fun IptvScreen(
    viewModel: IptvViewModel,
    onOpenChannel: (String) -> Unit,
    onOpenManage: () -> Unit,
    onBack: (() -> Unit)? = null
) {
    val colors = KestrelIptvColors
    val navClearance = kestrelNavClearance()
    val state by viewModel.uiState.collectAsState()

    var selectedCategory by remember { mutableStateOf(PHONE_IPTV_ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var visibleLimit by remember { mutableIntStateOf(PHONE_IPTV_PAGE_SIZE) }
    var showAddPlaylistDialog by remember { mutableStateOf(false) }

    val gridState = rememberLazyGridState()

    val filteredChannels: List<IptvChannel> = remember(
        selectedCategory,
        searchQuery,
        state.visibleChannels,
        state.channelsByGroup,
        state.favoriteChannelIds,
        state.recentlyWatched
    ) {
        val base = when (selectedCategory) {
            PHONE_IPTV_ALL -> state.visibleChannels
            PHONE_IPTV_FAVORITES -> state.visibleChannels.filter { it.id in state.favoriteChannelIds }
            PHONE_IPTV_RECENT -> state.recentlyWatched
            else -> state.channelsByGroup[selectedCategory].orEmpty()
        }
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) base
        else base.filter { ch ->
            ch.name.lowercase().contains(q) ||
                ch.groupTitle.lowercase().contains(q) ||
                ch.number.toString().contains(q)
        }
    }

    LaunchedEffect(selectedCategory, searchQuery) {
        visibleLimit = PHONE_IPTV_PAGE_SIZE
        gridState.scrollToItem(0)
    }

    val displayedChannels = remember(filteredChannels, visibleLimit) {
        if (filteredChannels.size <= visibleLimit) filteredChannels
        else filteredChannels.take(visibleLimit)
    }

    val lastVisibleIndex = gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
    LaunchedEffect(lastVisibleIndex, filteredChannels.size, visibleLimit) {
        if (visibleLimit < filteredChannels.size && lastVisibleIndex >= visibleLimit - 10) {
            visibleLimit = (visibleLimit + PHONE_IPTV_PAGE_SIZE).coerceAtMost(filteredChannels.size)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0B0D14),
                        Color(0xFF07080D),
                        Color(0xFF050609)
                    )
                )
            )
            .statusBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 1. Sleek Top Header Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (onBack != null) {
                        PhoneIptvIconPill(
                            icon = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            onClick = onBack
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "IPTV",
                                fontSize = 24.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                            Row(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Color(0x33EF4444))
                                    .border(1.dp, Color(0x66EF4444), CircleShape)
                                    .padding(horizontal = 8.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFEF4444))
                                )
                                Text(
                                    text = "${state.totalChannelsCount} LIVE",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFFCA5A5),
                                    letterSpacing = 0.5.sp
                                )
                            }
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PhoneIptvIconPill(
                        icon = Icons.Outlined.Refresh,
                        contentDescription = "Refresh Channels",
                        onClick = { viewModel.refreshNow() }
                    )
                    PhoneIptvIconPill(
                        icon = Icons.Outlined.Add,
                        contentDescription = "Add M3U Playlist",
                        onClick = { showAddPlaylistDialog = true }
                    )
                    PhoneIptvIconPill(
                        icon = Icons.Outlined.Tune,
                        contentDescription = "Manage Playlists",
                        onClick = onOpenManage
                    )
                }
            }

            // 2. Floating Glass Search Field
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(46.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF131621))
                    .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.56f),
                    modifier = Modifier.size(19.dp)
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
                    modifier = Modifier.weight(1f),
                    decorationBox = { inner ->
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "Search live channels, sports, news...",
                                color = Color.White.copy(alpha = 0.42f),
                                fontSize = 14.sp
                            )
                        }
                        inner()
                    }
                )
                if (searchQuery.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.10f))
                            .clickable { searchQuery = "" },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Clear search",
                            tint = Color.White,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 3. Horizontal Category Filter Chips
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                item(key = "chip_all") {
                    PhoneIptvCategoryChip(
                        label = "All",
                        count = state.visibleChannels.size,
                        selected = selectedCategory == PHONE_IPTV_ALL,
                        onClick = { selectedCategory = PHONE_IPTV_ALL }
                    )
                }
                item(key = "chip_fav") {
                    PhoneIptvCategoryChip(
                        label = "Favorites",
                        count = state.favoriteChannelIds.size,
                        selected = selectedCategory == PHONE_IPTV_FAVORITES,
                        leadingStar = true,
                        onClick = { selectedCategory = PHONE_IPTV_FAVORITES }
                    )
                }
                if (state.recentlyWatched.isNotEmpty()) {
                    item(key = "chip_recent") {
                        PhoneIptvCategoryChip(
                            label = "Recent",
                            count = state.recentlyWatched.size,
                            selected = selectedCategory == PHONE_IPTV_RECENT,
                            onClick = { selectedCategory = PHONE_IPTV_RECENT }
                        )
                    }
                }
                items(state.groups, key = { "chip_${it.originalName}" }) { grp ->
                    PhoneIptvCategoryChip(
                        label = grp.displayName,
                        count = grp.channelCount,
                        selected = selectedCategory == grp.originalName,
                        onClick = { selectedCategory = grp.originalName }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 4. Main Content Grid (Loading / Empty / Recent Strip + 2-Column Channel Cards)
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
                                color = colors.accent,
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(34.dp)
                            )
                            Text(
                                text = "Syncing IPTV playlists...",
                                color = Color.White.copy(alpha = 0.72f),
                                fontSize = 14.sp
                            )
                        }
                    }
                }

                displayedChannels.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(Color(0xFF151824))
                                    .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(20.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (selectedCategory == PHONE_IPTV_FAVORITES) {
                                        Icons.Outlined.StarOutline
                                    } else {
                                        Icons.Outlined.PlaylistAdd
                                    },
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.75f),
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                            Text(
                                text = when {
                                    searchQuery.isNotBlank() -> "No matching channels"
                                    selectedCategory == PHONE_IPTV_FAVORITES -> "No favorite channels yet"
                                    else -> "No IPTV channels loaded"
                                },
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = if (selectedCategory == PHONE_IPTV_FAVORITES) {
                                    "Tap the star on any live channel card to save it here."
                                } else {
                                    "Add an M3U playlist URL or refresh your IPTV sources."
                                },
                                fontSize = 13.sp,
                                color = Color.White.copy(alpha = 0.56f)
                            )
                            if (selectedCategory != PHONE_IPTV_FAVORITES && searchQuery.isBlank()) {
                                Row(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(Color.White)
                                        .clickable { showAddPlaylistDialog = true }
                                        .padding(horizontal = 20.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Add,
                                        contentDescription = null,
                                        tint = Color.Black,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Add M3U Playlist",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.Black
                                    )
                                }
                            }
                        }
                    }
                }

                else -> {
                    LazyVerticalGrid(
                        state = gridState,
                        columns = GridCells.Fixed(2),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 4.dp,
                            bottom = navClearance + 28.dp
                        ),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        // Recently Watched Quick Resume Strip (when browsing All & not searching)
                        if (selectedCategory == PHONE_IPTV_ALL &&
                            searchQuery.isBlank() &&
                            state.recentlyWatched.isNotEmpty()
                        ) {
                            item(key = "recent_strip", span = { GridItemSpan(2) }) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.padding(bottom = 6.dp)
                                ) {
                                    Text(
                                        text = "Jump Back In",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White.copy(alpha = 0.88f)
                                    )
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        items(
                                            items = state.recentlyWatched.take(12),
                                            key = { "rec_${it.id}" }
                                        ) { ch ->
                                            PhoneIptvRecentPillCard(
                                                channel = ch,
                                                onClick = {
                                                    viewModel.recordRecentlyWatched(ch.id)
                                                    onOpenChannel(ch.id)
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Section Header
                        item(key = "channels_header", span = { GridItemSpan(2) }) {
                            val sectionTitle = when (selectedCategory) {
                                PHONE_IPTV_ALL -> "Live Channels"
                                PHONE_IPTV_FAVORITES -> "Your Favorites"
                                PHONE_IPTV_RECENT -> "Recently Watched"
                                else -> state.groups.firstOrNull { it.originalName == selectedCategory }?.displayName
                                    ?: selectedCategory
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = sectionTitle,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text(
                                    text = "${filteredChannels.size} channels",
                                    fontSize = 12.sp,
                                    color = Color.White.copy(alpha = 0.52f)
                                )
                            }
                        }

                        // 2-Column Live Channel Cards
                        items(
                            items = displayedChannels,
                            key = { "ch_${it.id}" }
                        ) { channel ->
                            val isFav = channel.id in state.favoriteChannelIds
                            PhoneIptvChannelGridCard(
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

    if (showAddPlaylistDialog) {
        PhoneAddIptvPlaylistDialog(
            onDismiss = { showAddPlaylistDialog = false },
            onAdd = { name, url ->
                viewModel.addPlaylist(name = name, url = url)
                showAddPlaylistDialog = false
            }
        )
    }
}

@Composable
private fun PhoneIptvIconPill(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(Color(0xFF151824))
            .border(1.dp, Color.White.copy(alpha = 0.12f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size(19.dp)
        )
    }
}

@Composable
private fun PhoneIptvCategoryChip(
    label: String,
    count: Int,
    selected: Boolean,
    leadingStar: Boolean = false,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (selected) Color.White else Color(0xFF141722))
            .border(
                width = 1.dp,
                color = if (selected) Color.White else Color.White.copy(alpha = 0.10f),
                shape = CircleShape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (leadingStar) {
            Icon(
                imageVector = Icons.Rounded.Star,
                contentDescription = null,
                tint = if (selected) Color(0xFFD97706) else Color(0xFFF59E0B),
                modifier = Modifier.size(14.dp)
            )
        }
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) Color.Black else Color.White.copy(alpha = 0.86f),
            maxLines = 1
        )
        if (count > 0) {
            Text(
                text = "$count",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (selected) Color.Black.copy(alpha = 0.56f) else Color.White.copy(alpha = 0.44f)
            )
        }
    }
}

@Composable
private fun PhoneIptvRecentPillCard(
    channel: IptvChannel,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .width(196.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF141723))
            .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF0A0C12))
                .padding(5.dp),
            contentAlignment = Alignment.Center
        ) {
            val req = rememberKestrelImageRequest(channel.logoUrl, emptyMap(), 120, 120)
            if (req != null) {
                AsyncImage(
                    model = req,
                    contentDescription = channel.name,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(
                    imageVector = Icons.Outlined.LiveTv,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.65f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = channel.name,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFEF4444))
                )
                Text(
                    text = "LIVE • #${channel.number}",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White.copy(alpha = 0.56f),
                    maxLines = 1
                )
            }
        }
        Icon(
            imageVector = Icons.Rounded.PlayArrow,
            contentDescription = "Play",
            tint = Color.White.copy(alpha = 0.85f),
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun PhoneIptvChannelGridCard(
    channel: IptvChannel,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF131621))
            .border(1.dp, Color.White.copy(alpha = 0.09f), RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(11.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Top Row: Channel Number Pill + One-Tap Favorite Star
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.07f))
                    .padding(horizontal = 8.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFEF4444))
                )
                Text(
                    text = "#${channel.number}",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White.copy(alpha = 0.80f)
                )
            }

            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(
                        if (isFavorite) Color(0x2AF59E0B) else Color.White.copy(alpha = 0.05f)
                    )
                    .clickable(onClick = onToggleFavorite),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Rounded.Star else Icons.Outlined.StarOutline,
                    contentDescription = if (isFavorite) "Remove favorite" else "Add favorite",
                    tint = if (isFavorite) Color(0xFFF59E0B) else Color.White.copy(alpha = 0.50f),
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        // Center Logo Stage
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(74.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF0A0C12))
                .border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(12.dp))
                .padding(10.dp),
            contentAlignment = Alignment.Center
        ) {
            val req = rememberKestrelImageRequest(channel.logoUrl, emptyMap(), 220, 140)
            if (req != null) {
                AsyncImage(
                    model = req,
                    contentDescription = channel.name,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Text(
                    text = channel.name.take(3).uppercase(),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White.copy(alpha = 0.72f)
                )
            }
        }

        // Bottom Channel Title & Category
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = channel.name,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = channel.groupTitle.ifBlank { "Live TV" },
                fontSize = 11.sp,
                color = Color.White.copy(alpha = 0.54f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PhoneAddIptvPlaylistDialog(
    onDismiss: () -> Unit,
    onAdd: (name: String, url: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF151824),
        title = {
            Text(
                text = "Add M3U Playlist",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Playlist Name") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = Color.White,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.24f),
                        focusedLabelColor = Color.White,
                        unfocusedLabelColor = Color.White.copy(alpha = 0.6f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("M3U / M3U8 URL") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = Color.White,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.24f),
                        focusedLabelColor = Color.White,
                        unfocusedLabelColor = Color.White.copy(alpha = 0.6f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = url.isNotBlank(),
                onClick = {
                    val cleanUrl = url.trim()
                    val cleanName = name.trim().ifBlank { "Custom IPTV" }
                    onAdd(cleanName, cleanUrl)
                }
            ) {
                Text("Add", color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = Color.White.copy(alpha = 0.72f))
            }
        }
    )
}
