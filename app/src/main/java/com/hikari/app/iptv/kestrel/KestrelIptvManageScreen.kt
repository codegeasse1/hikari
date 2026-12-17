// SPDX-License-Identifier: GPL-3.0-or-later
package com.hikari.app.iptv.kestrel

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DragHandle
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.compose.runtime.collectAsState
import coil.compose.AsyncImage

private enum class ManageModeTab {
    GROUPS,
    CHANNELS
}

@Composable
fun IptvManageScreen(
    viewModel: IptvViewModel,
    onBack: () -> Unit
) {
    val colors = KestrelIptvColors
    val state by viewModel.uiState.collectAsState()
    var activeTab by remember { mutableStateOf(ManageModeTab.GROUPS) }
    var renameTarget by remember { mutableStateOf<IptvGroupUi?>(null) }
    var renameDraft by remember { mutableStateOf("") }
    var channelFilter by remember { mutableStateOf("") }

    var draggingIndex by remember { mutableIntStateOf(-1) }
    var dragAccumulatedPx by remember { mutableFloatStateOf(0f) }
    val density = LocalDensity.current
    val rowHeightPx = with(density) { 80.dp.toPx() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0B0D))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Header Row ("<- Manage" + top-right edit pencil)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }
                Text(
                    text = "Manage",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
            IconButton(
                onClick = {
                    val firstVisible = state.allGroupsForManage.firstOrNull()
                    if (firstVisible != null) {
                        renameTarget = firstVisible
                        renameDraft = firstVisible.displayName
                    }
                }
            ) {
                Icon(
                    imageVector = Icons.Outlined.Edit,
                    contentDescription = "Rename group",
                    tint = Color.White
                )
            }
        }

        // Groups | Channels Pill Toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ManagePillTab(
                label = "Groups",
                selected = activeTab == ManageModeTab.GROUPS,
                onClick = { activeTab = ManageModeTab.GROUPS }
            )
            ManagePillTab(
                label = "Channels",
                selected = activeTab == ManageModeTab.CHANNELS,
                onClick = { activeTab = ManageModeTab.CHANNELS }
            )
        }

        Text(
            text = if (activeTab == ManageModeTab.GROUPS) {
                "Drag the handle to reorder. The eye shows or hides. Tap a group to rename it."
            } else {
                "Tap the eye to show or hide a channel, or the star to mark favorites."
            },
            fontSize = 13.5.sp,
            color = Color.White.copy(alpha = 0.65f),
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )

        if (activeTab == ManageModeTab.CHANNELS) {
            OutlinedTextField(
                value = channelFilter,
                onValueChange = { channelFilter = it },
                singleLine = true,
                placeholder = { Text("Filter channels...", color = Color.White.copy(alpha = 0.45f)) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.6f)
                    )
                },
                trailingIcon = {
                    if (channelFilter.isNotEmpty()) {
                        IconButton(onClick = { channelFilter = "" }) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Clear",
                                tint = Color.White.copy(alpha = 0.6f)
                            )
                        }
                    }
                },
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.accent,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.14f),
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }

        WithoutPlatformOverscroll {
            if (activeTab == ManageModeTab.GROUPS) {
                val groups = state.allGroupsForManage
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    itemsIndexed(
                        items = groups,
                        key = { _, g -> g.originalName }
                    ) { index, group ->
                        val isDragging = draggingIndex == index
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .zIndex(if (isDragging) 2f else 0f)
                                .graphicsLayer {
                                    if (isDragging) {
                                        translationY = dragAccumulatedPx
                                        scaleX = 1.015f
                                        scaleY = 1.015f
                                    }
                                }
                                .clip(RoundedCornerShape(18.dp))
                                .background(
                                    if (group.isHidden) Color(0xFF101114)
                                    else Color(0xFF17181C)
                                )
                                .border(
                                    width = if (isDragging) 1.4.dp else 1.dp,
                                    color = if (isDragging) Color.White.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.06f),
                                    shape = RoundedCornerShape(18.dp)
                                )
                                .clickable {
                                    renameTarget = group
                                    renameDraft = group.displayName
                                }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = group.displayName,
                                    fontSize = 16.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (group.isHidden) Color.White.copy(alpha = 0.42f) else Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${group.channelCount} channels",
                                    fontSize = 13.5.sp,
                                    color = Color.White.copy(alpha = 0.56f)
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                IconButton(
                                    onClick = { viewModel.toggleGroupHidden(group.originalName) }
                                ) {
                                    Icon(
                                        imageVector = if (group.isHidden) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                        contentDescription = if (group.isHidden) "Show group" else "Hide group",
                                        tint = if (group.isHidden) Color.White.copy(alpha = 0.42f) else Color.White
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .pointerInput(group.originalName, groups.size) {
                                            detectDragGesturesAfterLongPress(
                                                onDragStart = {
                                                    draggingIndex = index
                                                    dragAccumulatedPx = 0f
                                                },
                                                onDragEnd = {
                                                    draggingIndex = -1
                                                    dragAccumulatedPx = 0f
                                                },
                                                onDragCancel = {
                                                    draggingIndex = -1
                                                    dragAccumulatedPx = 0f
                                                },
                                                onDrag = { change, dragAmount ->
                                                    change.consume()
                                                    dragAccumulatedPx += dragAmount.y
                                                    val currentIdx = draggingIndex
                                                    if (currentIdx >= 0) {
                                                        if (dragAccumulatedPx > rowHeightPx * 0.7f && currentIdx < groups.lastIndex) {
                                                            viewModel.moveGroup(currentIdx, currentIdx + 1)
                                                            draggingIndex = currentIdx + 1
                                                            dragAccumulatedPx -= rowHeightPx
                                                        } else if (dragAccumulatedPx < -rowHeightPx * 0.7f && currentIdx > 0) {
                                                            viewModel.moveGroup(currentIdx, currentIdx - 1)
                                                            draggingIndex = currentIdx - 1
                                                            dragAccumulatedPx += rowHeightPx
                                                        }
                                                    }
                                                }
                                            )
                                        }
                                        .clickable {
                                            if (index > 0) viewModel.moveGroup(index, index - 1)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DragHandle,
                                        contentDescription = "Reorder group",
                                        tint = Color.White.copy(alpha = 0.72f),
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                val filteredChannels = remember(state.allChannelsForManage, channelFilter) {
                    val q = channelFilter.trim()
                    if (q.isEmpty()) state.allChannelsForManage.take(250)
                    else state.allChannelsForManage.filter {
                        it.name.contains(q, ignoreCase = true) || it.groupTitle.contains(q, ignoreCase = true)
                    }.take(300)
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(
                        items = filteredChannels,
                        key = { ch -> ch.id }
                    ) { channel ->
                        val isHidden = channel.id in state.hiddenChannelIds
                        val isFav = channel.id in state.favoriteChannelIds
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (isHidden) Color(0xFF101114) else Color(0xFF17181C))
                                .border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(16.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ManageChannelLogo(logoUrl = channel.logoUrl, name = channel.name)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${channel.number}  ${channel.name}",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isHidden) Color.White.copy(alpha = 0.42f) else Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = channel.groupTitle,
                                    fontSize = 12.5.sp,
                                    color = Color.White.copy(alpha = 0.56f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = { viewModel.toggleChannelFavorite(channel.id) }) {
                                Icon(
                                    imageVector = if (isFav) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                    contentDescription = "Favorite channel",
                                    tint = if (isFav) Color(0xFFFFC107) else Color.White.copy(alpha = 0.65f)
                                )
                            }
                            IconButton(onClick = { viewModel.toggleChannelHidden(channel.id) }) {
                                Icon(
                                    imageVector = if (isHidden) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription = if (isHidden) "Show channel" else "Hide channel",
                                    tint = if (isHidden) Color.White.copy(alpha = 0.42f) else Color.White
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val groupBeingRenamed = renameTarget
    if (groupBeingRenamed != null) {
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            containerColor = Color(0xFF1B1D22),
            title = {
                Text("Rename group", color = Color.White, fontWeight = FontWeight.Bold)
            },
            text = {
                OutlinedTextField(
                    value = renameDraft,
                    onValueChange = { renameDraft = it },
                    singleLine = true,
                    placeholder = { Text("Group name", color = Color.White.copy(alpha = 0.45f)) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.accent,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.24f),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.renameGroup(groupBeingRenamed.originalName, renameDraft)
                        renameTarget = null
                    }
                ) {
                    Text("Save", color = colors.accent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) {
                    Text("Cancel", color = Color.White.copy(alpha = 0.72f))
                }
            }
        )
    }
}

@Composable
private fun ManagePillTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) Color(0xFF282A30) else Color.Transparent)
            .border(
                width = 1.dp,
                color = if (selected) Color.White.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.16f),
                shape = RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 14.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) Color.White else Color.White.copy(alpha = 0.72f)
        )
    }
}

@Composable
private fun ManageChannelLogo(
    logoUrl: String?,
    name: String
) {
    val req = rememberKestrelImageRequest(url = logoUrl, headers = emptyMap(), width = 128, height = 84)
    Box(
        modifier = Modifier
            .width(58.dp)
            .height(38.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF0B0C0F)),
        contentAlignment = Alignment.Center
    ) {
        if (req != null) {
            AsyncImage(
                model = req,
                contentDescription = name,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(4.dp)
            )
        } else {
            Text(
                text = name.trim().take(2).uppercase(),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White.copy(alpha = 0.65f)
            )
        }
    }
}
