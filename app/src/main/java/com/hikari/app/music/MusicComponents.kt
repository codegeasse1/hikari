package com.hikari.app.music

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.hikari.app.ui.components.GlassDialog
import com.hikari.app.ui.components.RevealAxis
import com.hikari.app.ui.components.scrollReveal
import com.hikari.app.ui.premium.PremiumActionPill
import com.hikari.app.ui.premium.isPremiumUi
import com.hikari.app.ui.premium.premiumPressScale
import com.hikari.app.ui.premium.rememberPremiumPalette

/** Square artwork with a quiet placeholder. */
@Composable
fun MusicCover(
    url: String,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(10.dp),
    px: Int = 400,
) {
    val cs = MaterialTheme.colorScheme
    Box(
        modifier.clip(shape).background(cs.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        if (url.isBlank()) {
            Icon(Icons.Filled.MusicNote, contentDescription = null, tint = cs.onSurfaceVariant.copy(alpha = 0.6f))
        } else {
            AsyncImage(
                model = MusicApi.hq(url, px),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
fun MusicPill(text: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val mCfg by com.hikari.app.customization.HikariCustomStore.config.collectAsState()
    val mSpec = musicThemeSpec(mCfg)
    val customOn = mCfg.musicUiTemplate != com.hikari.app.customization.MusicUiTemplate.CLASSIC
    val isExprMusic = com.hikari.app.ui.theme.isExpressiveUi()
    val prem = isPremiumUi()
    val pal = if (prem) rememberPremiumPalette() else null
    val pillShape = if (customOn && mCfg.musicUiTemplate == com.hikari.app.customization.MusicUiTemplate.CASSETTE_RETRO) RoundedCornerShape(4.dp) else RoundedCornerShape(50)
    Box(
        modifier
            .then(if (prem) Modifier.premiumPressScale() else Modifier)
            .clip(pillShape)
            .then(
                if (customOn) {
                    if (selected) Modifier.background(mSpec.accent)
                    else Modifier.background(mSpec.surfaceAlt).border(1.dp, mSpec.border, pillShape)
                } else if (isExprMusic) {
                    Modifier.background(if (selected) cs.primaryContainer else cs.surfaceContainerHigh)
                } else if (prem && pal != null) {
                    if (selected) Modifier.background(pal.accentBrush)
                    else Modifier.background(pal.pillBg).border(1.dp, pal.pillBorder, RoundedCornerShape(50))
                } else {
                    Modifier.background(if (selected) cs.primary else cs.surfaceVariant)
                }
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            color = if (customOn) {
                if (selected) mSpec.onAccent else mSpec.textSecondary
            } else if (isExprMusic) {
                if (selected) cs.onPrimaryContainer else cs.onSurfaceVariant
            } else if (prem && pal != null) {
                if (selected) pal.onAccent else cs.onSurfaceVariant
            } else {
                if (selected) cs.onPrimary else cs.onSurfaceVariant
            },
            fontFamily = if (customOn && mSpec.mono) androidx.compose.ui.text.font.FontFamily.Monospace else androidx.compose.ui.text.font.FontFamily.Default,
            fontSize = 14.sp,
            fontWeight = if ((prem || customOn) && selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
        )
    }
}

/** A pill with an icon, used for Play / Shuffle / Save. */
@Composable
fun MusicActionPill(
    icon: ImageVector,
    text: String,
    filled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val isExprBtn = com.hikari.app.ui.theme.isExpressiveUi()
    val prem = isPremiumUi()
    val pal = if (prem) rememberPremiumPalette() else null
    val shape = RoundedCornerShape(50)
    Row(
        modifier
            .then(if (prem) Modifier.premiumPressScale() else Modifier)
            .clip(shape)
            .then(
                if (isExprBtn) {
                    Modifier.background(if (filled) cs.primaryContainer else cs.surfaceContainerHigh)
                } else if (prem && pal != null) {
                    if (filled) Modifier.background(pal.accentBrush)
                    else Modifier.background(pal.pillBg).border(1.dp, pal.pillBorder, shape)
                } else {
                    if (filled) Modifier.background(cs.primary) else Modifier.border(1.dp, cs.outline, shape)
                }
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        val fg = when {
            isExprBtn -> if (filled) cs.onPrimaryContainer else cs.onSurface
            prem && pal != null -> if (filled) pal.onAccent else cs.onSurface
            else -> if (filled) cs.onPrimary else cs.onSurface
        }
        Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(text, color = fg, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
fun MusicTopBar(title: String, onMenu: () -> Unit, actions: @Composable RowScope.() -> Unit = {}) {
    val mCfg by com.hikari.app.customization.HikariCustomStore.config.collectAsState()
    val mSpec = musicThemeSpec(mCfg)
    val customOn = mCfg.musicUiTemplate != com.hikari.app.customization.MusicUiTemplate.CLASSIC
    Row(
        Modifier.fillMaxWidth().padding(start = 4.dp, end = 8.dp, top = 8.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onMenu) {
            Icon(Icons.Filled.Menu, contentDescription = "Select provider", tint = if (customOn) mSpec.textPrimary else MaterialTheme.colorScheme.onBackground)
        }
        Text(
            if (customOn && mSpec.mono) title.uppercase() else title,
            modifier = Modifier.weight(1f).padding(start = 4.dp),
            style = MaterialTheme.typography.headlineSmall,
            fontFamily = if (customOn && mSpec.mono) androidx.compose.ui.text.font.FontFamily.Monospace else androidx.compose.ui.text.font.FontFamily.Default,
            fontWeight = if (customOn) FontWeight.Black else FontWeight.Bold,
            color = if (customOn) mSpec.textPrimary else MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        actions()
    }
}

@Composable
fun MusicSectionHeader(title: String, onPlayAll: (() -> Unit)? = null) {
    val cs = MaterialTheme.colorScheme
    val mCfg by com.hikari.app.customization.HikariCustomStore.config.collectAsState()
    val mSpec = musicThemeSpec(mCfg)
    val customOn = mCfg.musicUiTemplate != com.hikari.app.customization.MusicUiTemplate.CLASSIC
    Row(
        Modifier.fillMaxWidth().padding(start = 20.dp, end = 16.dp, top = 20.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (customOn && mCfg.musicUiTemplate != com.hikari.app.customization.MusicUiTemplate.OLED_FOCUS) {
            Box(Modifier.width(3.dp).height(14.dp).clip(RoundedCornerShape(2.dp)).background(mSpec.accent))
            Spacer(Modifier.width(8.dp))
        }
        Text(
            title.uppercase(),
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleSmall,
            fontFamily = if (customOn && mSpec.mono) androidx.compose.ui.text.font.FontFamily.Monospace else androidx.compose.ui.text.font.FontFamily.Default,
            fontWeight = FontWeight.Bold,
            color = if (customOn) mSpec.textSecondary else cs.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (onPlayAll != null) {
            val shape = if (customOn && mCfg.musicUiTemplate == com.hikari.app.customization.MusicUiTemplate.CASSETTE_RETRO) RoundedCornerShape(4.dp) else RoundedCornerShape(50)
            Box(
                Modifier
                    .clip(shape)
                    .border(1.dp, if (customOn) mSpec.border else cs.outline, shape)
                    .background(if (customOn) mSpec.surfaceAlt else Color.Transparent)
                    .clickable(onClick = onPlayAll)
                    .padding(horizontal = 14.dp, vertical = 6.dp),
            ) {
                Text("Play all", fontSize = 13.sp, color = if (customOn) mSpec.textPrimary else cs.onSurface)
            }
        }
    }
}

/** Echo-style rounded block whose rows are separated by thin gaps. */
@Composable
fun MusicListGroup(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(RoundedCornerShape(24.dp)),
        verticalArrangement = Arrangement.spacedBy(2.dp),
        content = content,
    )
}

@Composable
fun MusicSongRow(
    song: MSong,
    modifier: Modifier = Modifier,
    background: Color = Color.Transparent,
    playlistId: String? = null,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val mCfg by com.hikari.app.customization.HikariCustomStore.config.collectAsState()
    val mSpec = musicThemeSpec(mCfg)
    val customOn = mCfg.musicUiTemplate != com.hikari.app.customization.MusicUiTemplate.CLASSIC
    val st by MusicPlayer.state.collectAsState()
    val current = st.song?.id == song.id
    val rowBg = if (customOn) {
        when (mCfg.musicUiTemplate) {
            com.hikari.app.customization.MusicUiTemplate.CLICKWHEEL_POD -> if (current) mSpec.surfaceAlt else Color.Transparent
            com.hikari.app.customization.MusicUiTemplate.OLED_FOCUS -> Color.Transparent
            com.hikari.app.customization.MusicUiTemplate.ARCH_GALLERY -> if (current) mSpec.surface else Color.Transparent
            com.hikari.app.customization.MusicUiTemplate.CASSETTE_RETRO -> mSpec.surface.copy(alpha = if (current) 0.96f else 0.72f)
            else -> if (current) mSpec.accent.copy(alpha = 0.14f) else background
        }
    } else background
    val coverShape = when {
        !customOn -> RoundedCornerShape(8.dp)
        mCfg.musicUiTemplate == com.hikari.app.customization.MusicUiTemplate.ORBITAL_ARC ||
            mCfg.musicUiTemplate == com.hikari.app.customization.MusicUiTemplate.VINYL_STUDIO ||
            mCfg.musicUiTemplate == com.hikari.app.customization.MusicUiTemplate.LYRIC_HALO -> CircleShape
        mCfg.musicUiTemplate == com.hikari.app.customization.MusicUiTemplate.CASSETTE_RETRO ||
            mCfg.musicUiTemplate == com.hikari.app.customization.MusicUiTemplate.OLED_FOCUS -> RoundedCornerShape(3.dp)
        else -> RoundedCornerShape((mCfg.musicRoundnessDp / 2).coerceIn(6, 16).dp)
    }
    Row(
        modifier
            .fillMaxWidth()
            .background(rowBg)
            .clickable(onClick = onClick)
            .padding(start = 12.dp, top = if (customOn && mCfg.musicCompactRows) 5.dp else 8.dp, bottom = if (customOn && mCfg.musicCompactRows) 5.dp else 8.dp, end = 4.dp)
            .scrollReveal(RevealAxis.Vertical),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MusicCover(song.thumb, Modifier.size(if (customOn && mCfg.musicCompactRows) 44.dp else 52.dp), coverShape, 200)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                song.title,
                fontWeight = FontWeight.SemiBold,
                fontFamily = if (customOn && mSpec.mono) androidx.compose.ui.text.font.FontFamily.Monospace else androidx.compose.ui.text.font.FontFamily.Default,
                fontSize = 15.sp,
                color = if (current) (if (customOn) mSpec.accent else cs.primary) else (if (customOn) mSpec.textPrimary else cs.onSurface),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                song.artist,
                fontSize = 13.sp,
                fontFamily = if (customOn && mSpec.mono) androidx.compose.ui.text.font.FontFamily.Monospace else androidx.compose.ui.text.font.FontFamily.Default,
                color = if (customOn) mSpec.textSecondary else cs.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        MusicSongMenu(song, playlistId)
    }
}

@Composable
fun MusicItemRow(item: MItem, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val label = when (item.kind) {
        MKind.ALBUM -> "Album"
        MKind.PLAYLIST -> "Playlist"
        MKind.ARTIST -> "Artist"
        MKind.VIDEO -> "Video"
        MKind.SONG -> ""
    }
    val sub = if (item.subtitle.isBlank()) label else if (label.isBlank()) item.subtitle else "$label • ${item.subtitle}"
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 8.dp).scrollReveal(RevealAxis.Vertical),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MusicCover(
            item.thumb,
            Modifier.size(52.dp),
            if (item.kind == MKind.ARTIST) CircleShape else RoundedCornerShape(8.dp),
            200,
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(item.title, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = cs.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(sub, fontSize = 13.sp, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun MusicItemCard(item: MItem, size: Dp = 144.dp, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val mCfg by com.hikari.app.customization.HikariCustomStore.config.collectAsState()
    val mSpec = musicThemeSpec(mCfg)
    val customOn = mCfg.musicUiTemplate != com.hikari.app.customization.MusicUiTemplate.CLASSIC
    val cardShape = when {
        !customOn -> if (item.kind == MKind.ARTIST) CircleShape else RoundedCornerShape(14.dp)
        item.kind == MKind.ARTIST || mCfg.musicUiTemplate == com.hikari.app.customization.MusicUiTemplate.ORBITAL_ARC || mCfg.musicUiTemplate == com.hikari.app.customization.MusicUiTemplate.VINYL_STUDIO -> CircleShape
        mCfg.musicUiTemplate == com.hikari.app.customization.MusicUiTemplate.CASSETTE_RETRO || mCfg.musicUiTemplate == com.hikari.app.customization.MusicUiTemplate.OLED_FOCUS -> RoundedCornerShape(4.dp)
        else -> RoundedCornerShape(mCfg.musicRoundnessDp.coerceIn(6, 24).dp)
    }
    Column(
        Modifier.width(size).clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(bottom = 4.dp).scrollReveal(RevealAxis.Horizontal),
    ) {
        MusicCover(
            item.thumb,
            Modifier.size(size),
            cardShape,
            400,
        )
        Spacer(Modifier.size(6.dp))
        Text(
            item.title,
            fontWeight = FontWeight.SemiBold,
            fontFamily = if (customOn && mSpec.mono) androidx.compose.ui.text.font.FontFamily.Monospace else androidx.compose.ui.text.font.FontFamily.Default,
            fontSize = 13.sp,
            color = if (customOn) mSpec.textPrimary else cs.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (item.subtitle.isNotBlank()) {
            Text(
                item.subtitle,
                fontSize = 12.sp,
                color = if (customOn) mSpec.textSecondary else cs.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** The big rounded feature card at the top of Home. */
@Composable
fun MusicHeroCard(item: MItem, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val mCfg by com.hikari.app.customization.HikariCustomStore.config.collectAsState()
    val mSpec = musicThemeSpec(mCfg)
    val customOn = mCfg.musicUiTemplate != com.hikari.app.customization.MusicUiTemplate.CLASSIC
    val shape = when {
        !customOn -> RoundedCornerShape(32.dp)
        mCfg.musicUiTemplate == com.hikari.app.customization.MusicUiTemplate.ORBITAL_ARC ||
            mCfg.musicUiTemplate == com.hikari.app.customization.MusicUiTemplate.LYRIC_HALO -> CircleShape
        mCfg.musicUiTemplate == com.hikari.app.customization.MusicUiTemplate.ARCH_GALLERY -> RoundedCornerShape(bottomStartPercent = 50, bottomEndPercent = 50, topStartPercent = 8, topEndPercent = 8)
        mCfg.musicUiTemplate == com.hikari.app.customization.MusicUiTemplate.CASSETTE_RETRO ||
            mCfg.musicUiTemplate == com.hikari.app.customization.MusicUiTemplate.OLED_FOCUS -> RoundedCornerShape(4.dp)
        else -> RoundedCornerShape(mCfg.musicRoundnessDp.coerceIn(10, 34).dp)
    }
    Box(
        modifier
            .aspectRatio(if (customOn && mCfg.musicUiTemplate == com.hikari.app.customization.MusicUiTemplate.SCULPTED_SHEET) 0.92f else 1.05f)
            .clip(shape)
            .then(if (customOn && mCfg.musicShowArtGlow) Modifier.border(1.5.dp, mSpec.accent.copy(alpha = 0.45f), shape) else Modifier)
            .clickable(onClick = onClick),
    ) {
        MusicCover(item.thumb, Modifier.fillMaxSize(), RoundedCornerShape(0.dp), 800)
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(0.48f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.84f)),
            ),
        )
        Column(
            Modifier.align(if (customOn && (mCfg.musicUiTemplate == com.hikari.app.customization.MusicUiTemplate.ORBITAL_ARC || mCfg.musicUiTemplate == com.hikari.app.customization.MusicUiTemplate.ARCH_GALLERY)) Alignment.BottomCenter else Alignment.BottomStart)
                .padding(20.dp),
            horizontalAlignment = if (customOn && (mCfg.musicUiTemplate == com.hikari.app.customization.MusicUiTemplate.ORBITAL_ARC || mCfg.musicUiTemplate == com.hikari.app.customization.MusicUiTemplate.ARCH_GALLERY)) Alignment.CenterHorizontally else Alignment.Start,
        ) {
            Text(
                item.title,
                color = Color.White,
                fontFamily = if (customOn && mSpec.mono) androidx.compose.ui.text.font.FontFamily.Monospace else androidx.compose.ui.text.font.FontFamily.Default,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (item.subtitle.isNotBlank()) {
                Text(item.subtitle, color = Color.White.copy(alpha = 0.8f), fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

// ---------------------------------------------------------------------- song menu

@Composable
fun MusicSongMenu(song: MSong, playlistId: String? = null) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val liked by MusicStore.liked.collectAsState()
    var open by remember { mutableStateOf(false) }
    var pick by remember { mutableStateOf(false) }
    // 0 idle, 1 downloading, 2 saved, 3 failed
    var dlState by remember(song.id) { mutableStateOf(0) }
    val isLiked = liked.any { it.id == song.id }
    fun startDownload() {
        if (dlState == 1) return
        dlState = 1
        scope.launch {
            val res = runCatching { VxDownload.downloadSong(ctx, song) }.getOrNull()
            val ok = res?.isSuccess == true
            dlState = if (ok) 2 else 3
            val msg = if (ok) "Saved to Music/HikariMusic (" + VxQuality.shortLabelFor(VxQuality.downloadQuality(ctx)) + ")"
                else "Download failed: " + (res?.exceptionOrNull()?.message ?: "no stream")
            android.widget.Toast.makeText(ctx, msg, android.widget.Toast.LENGTH_LONG).show()
        }
    }
    Box {
        IconButton(onClick = { open = true }) {
            Icon(Icons.Filled.MoreVert, contentDescription = "More", tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(text = { Text("Play next") }, onClick = {
                open = false
                MusicPlayer.playNext(ctx, song)
            })
            DropdownMenuItem(text = { Text("Add to queue") }, onClick = {
                open = false
                MusicPlayer.addToQueue(ctx, song)
            })
            DropdownMenuItem(text = { Text(if (isLiked) "Remove from liked" else "Add to liked") }, onClick = {
                open = false
                MusicStore.toggleLike(song)
            })
            DropdownMenuItem(text = { Text("Add to playlist") }, onClick = {
                open = false
                pick = true
            })
            DropdownMenuItem(
                text = {
                    Text(
                        when (dlState) {
                            1 -> "Downloading…"
                            2 -> "Downloaded ✓"
                            3 -> "Retry download"
                            else -> "Download (" + VxQuality.shortLabelFor(VxQuality.downloadQuality(ctx)) + ")"
                        }
                    )
                },
                leadingIcon = { Icon(Icons.Filled.Download, contentDescription = null) },
                onClick = {
                    open = false
                    startDownload()
                },
            )
            if (playlistId != null) {
                DropdownMenuItem(text = { Text("Remove from this playlist") }, onClick = {
                    open = false
                    MusicStore.removeFromPlaylist(playlistId, song.id)
                })
            }
        }
    }
    if (pick) MusicPlaylistPicker(song) { pick = false }
}

@Composable
fun MusicPlaylistPicker(song: MSong, onDismiss: () -> Unit) {
    val playlists by MusicStore.playlists.collectAsState()
    var creating by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    if (isPremiumUi() || com.hikari.app.ui.theme.isExpressiveUi()) {
        GlassDialog(onDismiss = onDismiss, title = "Add to playlist") {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (creating) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        singleLine = true,
                        label = { Text("Playlist name") },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    Text(
                        "+ New playlist",
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.fillMaxWidth().clickable { creating = true }.padding(vertical = 12.dp),
                    )
                    playlists.forEach { pl ->
                        Text(
                            pl.name + "  (" + pl.songs.size + ")",
                            modifier = Modifier.fillMaxWidth().clickable {
                                MusicStore.addToPlaylist(pl.id, song)
                                onDismiss()
                            }.padding(vertical = 12.dp),
                        )
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)) {
                PremiumActionPill(label = "Close", primary = false, onClick = onDismiss)
                if (creating) {
                    PremiumActionPill(label = "Create", primary = true, onClick = {
                        val id = MusicStore.createPlaylist(name)
                        MusicStore.addToPlaylist(id, song)
                        onDismiss()
                    })
                }
            }
        }
        return
    }
    AlertDialog(
        shape = if (com.hikari.app.ui.theme.isExpressiveUi()) androidx.compose.foundation.shape.RoundedCornerShape(28.dp) else androidx.compose.material3.AlertDialogDefaults.shape,
        containerColor = if (com.hikari.app.ui.theme.isExpressiveUi()) androidx.compose.material3.MaterialTheme.colorScheme.surfaceContainerLow else androidx.compose.material3.AlertDialogDefaults.containerColor,
        onDismissRequest = onDismiss,
        title = { Text("Add to playlist") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (creating) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        singleLine = true,
                        label = { Text("Playlist name") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    Text(
                        "+ New playlist",
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.fillMaxWidth().clickable { creating = true }.padding(vertical = 12.dp),
                    )
                    playlists.forEach { pl ->
                        Text(
                            pl.name + "  (" + pl.songs.size + ")",
                            modifier = Modifier.fillMaxWidth().clickable {
                                MusicStore.addToPlaylist(pl.id, song)
                                onDismiss()
                            }.padding(vertical = 12.dp),
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (creating) {
                TextButton(onClick = {
                    val id = MusicStore.createPlaylist(name)
                    MusicStore.addToPlaylist(id, song)
                    onDismiss()
                }) { Text("Create") }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}

@Composable
fun MusicNameDialog(title: String, initial: String, confirm: String, onDismiss: () -> Unit, onDone: (String) -> Unit) {
    var name by remember { mutableStateOf(initial) }
    if (isPremiumUi() || com.hikari.app.ui.theme.isExpressiveUi()) {
        GlassDialog(onDismiss = onDismiss, title = title) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                singleLine = true,
                label = { Text("Playlist name") },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)) {
                PremiumActionPill(label = "Cancel", primary = false, onClick = onDismiss)
                PremiumActionPill(label = confirm, primary = true, onClick = { onDone(name); onDismiss() })
            }
        }
        return
    }
    AlertDialog(
        shape = if (com.hikari.app.ui.theme.isExpressiveUi()) androidx.compose.foundation.shape.RoundedCornerShape(28.dp) else androidx.compose.material3.AlertDialogDefaults.shape,
        containerColor = if (com.hikari.app.ui.theme.isExpressiveUi()) androidx.compose.material3.MaterialTheme.colorScheme.surfaceContainerLow else androidx.compose.material3.AlertDialogDefaults.containerColor,
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                singleLine = true,
                label = { Text("Playlist name") },
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = { TextButton(onClick = { onDone(name); onDismiss() }) { Text(confirm) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
