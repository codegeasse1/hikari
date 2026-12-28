package com.hikari.app.music

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Notes
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.hikari.app.ui.theme.opaquePageBackground
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.Canvas
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import kotlin.math.max

private fun fmt(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    return (total / 60).toString() + ":" + (total % 60).toString().padStart(2, '0')
}

// ====================================================================== MINI PLAYER

@UnstableApi
@Composable
fun MusicMiniPlayer(onOpen: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val mctx = LocalContext.current
    val liquidOn = VxSettings.liquidGlass(mctx)
    val wavyOn = VxSettings.wavy(mctx)
    val st by MusicPlayer.state.collectAsState()
    val song = st.song ?: return
    val musicCfg by com.hikari.app.customization.HikariCustomStore.config.collectAsState()
    val likedList by MusicStore.liked.collectAsState()
    var frac by remember { mutableStateOf(0f) }
    LaunchedEffect(st.index, st.playing) {
        while (true) {
            val d = MusicPlayer.duration(song.durationSec)
            frac = if (d > 0) (MusicPlayer.position().toFloat() / d).coerceIn(0f, 1f) else 0f
            delay(500)
        }
    }
    if (musicCfg.musicUiTemplate != com.hikari.app.customization.MusicUiTemplate.CLASSIC) {
        MusicThemedMiniPlayer(
            spec = musicThemeSpec(musicCfg),
            cfg = musicCfg,
            song = song,
            playing = st.playing,
            frac = frac,
            liked = likedList.any { it.id == song.id },
            onOpen = onOpen,
        )
        return
    }
    val expressiveUi = com.hikari.app.ui.theme.isExpressiveUi()
    val miniShape = if (expressiveUi) RoundedCornerShape(24.dp) else RoundedCornerShape(18.dp)
    val miniBg = when {
        expressiveUi -> cs.surfaceContainerLow
        liquidOn -> cs.surfaceVariant.copy(alpha = 0.55f)
        else -> cs.surfaceVariant
    }
    Column(
        Modifier
            .padding(horizontal = if (expressiveUi) 12.dp else 8.dp, vertical = 4.dp)
            .fillMaxWidth()
            .clip(miniShape)
            .background(miniBg)
            .clickable(onClick = onOpen),
    ) {
        Row(Modifier.padding(start = 8.dp, top = 6.dp, bottom = 6.dp, end = if (expressiveUi) 8.dp else 2.dp), verticalAlignment = Alignment.CenterVertically) {
            MusicCover(song.thumb, Modifier.size(44.dp), RoundedCornerShape(if (expressiveUi) 14.dp else 10.dp), 200)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(song.title, color = cs.onSurface, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(song.artist, color = cs.onSurfaceVariant, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (expressiveUi) {
                Box(
                    Modifier
                        .size(40.dp)
                        .clip(com.hikari.app.ui.theme.ExpressiveScallopShape)
                        .background(cs.primary)
                        .clickable { MusicPlayer.togglePlay() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        if (st.playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (st.playing) "Pause" else "Play",
                        tint = cs.onPrimary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            } else {
                IconButton(onClick = { MusicPlayer.togglePlay() }) {
                    Icon(
                        if (st.playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (st.playing) "Pause" else "Play",
                        tint = cs.onSurface,
                    )
                }
            }
            IconButton(onClick = { MusicPlayer.next() }) {
                Icon(Icons.Filled.SkipNext, contentDescription = "Next", tint = cs.onSurface)
            }
        }
        if (wavyOn || expressiveUi) {
            WavyMiniProgress(frac = frac, color = cs.primary, track = cs.onSurface.copy(alpha = 0.12f))
        } else {
            Box(Modifier.fillMaxWidth().height(2.dp).background(cs.onSurface.copy(alpha = 0.12f))) {
                Box(Modifier.fillMaxWidth(frac).fillMaxHeight().background(cs.primary))
            }
        }
    }
}

// ====================================================================== FULL PLAYER

@UnstableApi
@Composable
fun MusicFullPlayer(onClose: () -> Unit) {
    val st by MusicPlayer.state.collectAsState()
    val liked by MusicStore.liked.collectAsState()
    val song = st.song
    if (song == null) {
        LaunchedEffect(Unit) { onClose() }
        return
    }
    val cs = MaterialTheme.colorScheme
    val pctx = LocalContext.current
    val wavyOn = VxSettings.wavy(pctx)
    val liquidOn = VxSettings.liquidGlass(pctx)
    val dynNpOn = VxSettings.dynNowPlaying(pctx)
    val dynColorOn = VxSettings.dynamicColor(pctx)
    val lyricStyle = VxSettings.lyricsAnim(pctx)
    val dynScheme = remember(dynColorOn) {
        if (dynColorOn && Build.VERSION.SDK_INT >= 31) {
            runCatching { androidx.compose.material3.dynamicDarkColorScheme(pctx) }.getOrNull()
        } else null
    }
    val accent = dynScheme?.primary ?: cs.primary
    var mode by remember { mutableStateOf(0) } // 0 artwork, 1 queue, 2 lyrics
    var pos by remember { mutableStateOf(0L) }
    var dur by remember { mutableStateOf(0L) }
    var dragging by remember { mutableStateOf(false) }
    var dragValue by remember { mutableStateOf(0f) }
    var lyrics by remember(song.id) { mutableStateOf<MLyrics?>(null) }
    var lyricsState by remember(song.id) { mutableStateOf(0) } // 0 idle, 1 loading, 2 none

    LaunchedEffect(st.index, st.playing) {
        while (true) {
            if (!dragging) {
                pos = MusicPlayer.position()
                dur = MusicPlayer.duration(song.durationSec)
            }
            delay(400)
        }
    }
    LaunchedEffect(song.id, mode) {
        if (mode == 2 && lyrics == null && lyricsState == 0) {
            lyricsState = 1
            val r = runCatching { MusicApi.lyrics(song) }.getOrNull()
            lyrics = r
            lyricsState = if (r == null) 2 else 0
        }
    }

    val fullMusicCfg by com.hikari.app.customization.HikariCustomStore.config.collectAsState()
    val fullMusicTpl = fullMusicCfg.musicUiTemplate
    // Auto-preload lyrics for Lyric Halo stage preview
    LaunchedEffect(song.id, fullMusicTpl) {
        if (fullMusicTpl == com.hikari.app.customization.MusicUiTemplate.LYRIC_HALO && lyrics == null && lyricsState == 0) {
            lyricsState = 1
            val r = runCatching { MusicApi.lyrics(song) }.getOrNull()
            lyrics = r
            lyricsState = if (r == null) 2 else 0
        }
    }
    if (fullMusicTpl != com.hikari.app.customization.MusicUiTemplate.CLASSIC) {
        val mSpec = musicThemeSpec(fullMusicCfg)
        var showQualityAlt by remember { mutableStateOf(false) }
        var showAllSettingsAlt by remember { mutableStateOf(false) }
        var showStudioEqAlt by remember { mutableStateOf(false) }
        var dlStateAlt by remember(song.id) { mutableStateOf(0) }
        val dlScopeAlt = rememberCoroutineScope()
        val secondaryPane: @Composable () -> Unit = {
            when (if (fullMusicTpl == com.hikari.app.customization.MusicUiTemplate.SPLIT_DECK && mode == 0) 2 else mode) {
                1 -> {
                    val listState = rememberLazyListState()
                    LaunchedEffect(Unit) { listState.scrollToItem(max(0, st.index - 1)) }
                    LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
                        itemsIndexed(st.queue) { i, s ->
                            val current = i == st.index
                            Row(
                                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                                    .background(if (current) mSpec.accent.copy(alpha = 0.22f) else Color.Transparent)
                                    .clickable { MusicPlayer.jumpTo(i) }
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                MusicCover(s.thumb, Modifier.size(42.dp), RoundedCornerShape(8.dp), 180)
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(s.title, color = mSpec.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(s.artist, color = mSpec.textSecondary.copy(alpha = 0.82f), fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                if (!current) {
                                    IconButton(onClick = { MusicPlayer.removeAt(i) }) {
                                        Icon(Icons.Filled.Close, contentDescription = "Remove", tint = mSpec.textSecondary.copy(alpha = 0.78f), modifier = Modifier.size(17.dp))
                                    }
                                }
                            }
                        }
                    }
                }
                2 -> {
                    val l = lyrics
                    val listState = rememberLazyListState()
                    val synced = l?.synced.orEmpty()
                    val active = if (synced.isEmpty()) -1 else synced.indexOfLast { it.ms <= pos }
                    LaunchedEffect(active) {
                        if (active >= 0) listState.animateScrollToItem(max(0, active - 2))
                    }
                    when {
                        lyricsState == 1 -> Text("Loading lyrics…", color = mSpec.textSecondary.copy(alpha = 0.82f))
                        l == null -> Text("No lyrics found for this song", color = mSpec.textSecondary.copy(alpha = 0.82f))
                        synced.isNotEmpty() -> LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
                            itemsIndexed(synced) { i, line ->
                                LyricsLine(
                                    text = line.text.ifBlank { "♪" },
                                    active = i == active,
                                    style = lyricStyle,
                                    accent = mSpec.accent,
                                    activeColor = mSpec.textPrimary,
                                    inactiveColor = mSpec.textSecondary.copy(alpha = 0.52f),
                                    onClick = { MusicPlayer.seekTo(line.ms) },
                                )
                            }
                        }
                        else -> LazyColumn(modifier = Modifier.fillMaxSize()) {
                            itemsIndexed(l.plain.lines()) { _, line ->
                                Text(line, color = mSpec.textPrimary, fontSize = 17.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(vertical = 4.dp))
                            }
                        }
                    }
                }
                3 -> StudioEqPanel(
                    accent = mSpec.accent,
                    onOpenStudio = { showStudioEqAlt = true },
                    textColor = mSpec.textPrimary,
                    mutedColor = mSpec.textSecondary.copy(alpha = 0.78f),
                    chipBg = mSpec.textPrimary.copy(alpha = 0.12f),
                    inactiveTrack = mSpec.textPrimary.copy(alpha = 0.24f),
                    selectedTextColor = com.hikari.app.ui.theme.inkOn(mSpec.accent),
                )
                else -> Unit
            }
        }
        Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.systemBars)) {
            MusicThemedFullPlayer(
                spec = mSpec,
                cfg = fullMusicCfg,
                song = song,
                playing = st.playing,
                buffering = st.buffering,
                shuffle = st.shuffle,
                repeat = st.repeat,
                liked = liked.any { it.id == song.id },
                pos = pos,
                dur = dur,
                sourceLabel = st.sourceLabel.ifBlank { MusicApi.lastSource },
                mode = mode,
                onModeChange = { mode = it },
                lyrics = lyrics,
                dlState = dlStateAlt,
                onDownload = {
                    if (dlStateAlt != 1) {
                        dlStateAlt = 1
                        dlScopeAlt.launch {
                            val res = runCatching { VxDownload.downloadSong(pctx, song) }.getOrNull()
                            val ok = res?.isSuccess == true
                            dlStateAlt = if (ok) 2 else 3
                            val msg = if (ok) "Saved to Music/HikariMusic" else "Download failed: " + (res?.exceptionOrNull()?.message ?: "no stream")
                            android.widget.Toast.makeText(pctx, msg, android.widget.Toast.LENGTH_LONG).show()
                        }
                    }
                },
                onShowQuality = { showQualityAlt = true },
                onSeek = { f ->
                    val target = (f * dur).toLong()
                    MusicPlayer.seekTo(target)
                    pos = target
                },
                onClose = onClose,
                secondaryContent = secondaryPane,
            )
        }
        if (showQualityAlt) VxQualityDialogFull(
            onClose = { showQualityAlt = false },
            onMore = { showQualityAlt = false; showAllSettingsAlt = true },
        )
        if (showAllSettingsAlt) VxSettingsDialog(onClose = { showAllSettingsAlt = false })
        if (showStudioEqAlt) {
            Dialog(onDismissRequest = { showStudioEqAlt = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
                Surface(Modifier.fillMaxSize()) { StudioEqualizerHostPage(onBack = { showStudioEqAlt = false }) }
            }
        }
        return
    }

    Box(Modifier.fillMaxSize().background(if (dynNpOn) Color(0xFF121212) else opaquePageBackground())) {
        if (dynNpOn && Build.VERSION.SDK_INT >= 31 && song.thumb.isNotBlank()) {
            AsyncImage(
                model = MusicApi.hq(song.thumb, 400),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().blur(70.dp),
            )
        }
        Box(
            Modifier.fillMaxSize().background(
                if (dynNpOn) Color.Black.copy(alpha = 0.55f)
                else (if (liquidOn) cs.surface.copy(alpha = 0.55f) else cs.surface.copy(alpha = 0.0f))
            )
        )

        val expressiveFull = com.hikari.app.ui.theme.isExpressiveUi()
        val lightExpressiveCanvas = expressiveFull && !dynNpOn && com.hikari.app.ui.theme.LocalThemeMode.current.isLight
        val ctrlInk = if (lightExpressiveCanvas) cs.onSurface else Color.White
        val skipBg = if (lightExpressiveCanvas) cs.primaryContainer else if (expressiveFull) accent.copy(alpha = 0.26f) else Color.White.copy(alpha = 0.18f)
        val skipInk = if (lightExpressiveCanvas) cs.onPrimaryContainer else Color.White
        val inactiveTrack = if (lightExpressiveCanvas) cs.surfaceContainerHighest else Color.White.copy(alpha = 0.28f)

        Column(
            Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.systemBars).padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onClose) {
                    Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Close", tint = ctrlInk, modifier = Modifier.size(32.dp))
                }
                Text(
                    "Now Playing",
                    color = ctrlInk,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(48.dp))
            }

            var showStudioEq by remember { mutableStateOf(false) }
            Box(Modifier.weight(1f).fillMaxWidth().padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                when (mode) {
                    1 -> {
                        val listState = rememberLazyListState()
                        LaunchedEffect(Unit) { listState.scrollToItem(max(0, st.index - 1)) }
                        LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
                            itemsIndexed(st.queue) { i, s ->
                                val current = i == st.index
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (current) accent.copy(alpha = 0.22f) else if (liquidOn) Color.White.copy(alpha = 0.06f) else Color.Transparent)
                                        .clickable { MusicPlayer.jumpTo(i) }
                                        .padding(start = 8.dp, top = 6.dp, bottom = 6.dp, end = 0.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    MusicCover(s.thumb, Modifier.size(44.dp), RoundedCornerShape(8.dp), 200)
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(s.title, color = ctrlInk, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(s.artist, color = ctrlInk.copy(alpha = 0.7f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    if (!current) {
                                        IconButton(onClick = { MusicPlayer.removeAt(i) }) {
                                            Icon(Icons.Filled.Close, contentDescription = "Remove", tint = ctrlInk.copy(alpha = 0.7f), modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                    2 -> {
                        val l = lyrics
                        val listState = rememberLazyListState()
                        val synced = l?.synced.orEmpty()
                        val active = if (synced.isEmpty()) -1 else synced.indexOfLast { it.ms <= pos }
                        LaunchedEffect(active) {
                            if (active >= 0) listState.animateScrollToItem(max(0, active - 2))
                        }
                        when {
                            lyricsState == 1 -> Text("Loading lyrics…", color = ctrlInk.copy(alpha = 0.7f))
                            l == null -> Text("No lyrics found for this song", color = ctrlInk.copy(alpha = 0.7f))
                            synced.isNotEmpty() -> LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
                                itemsIndexed(synced) { i, line ->
                                    LyricsLine(
                                        text = line.text.ifBlank { "♪" },
                                        active = i == active,
                                        style = lyricStyle,
                                        accent = accent,
                                        activeColor = ctrlInk,
                                        inactiveColor = ctrlInk.copy(alpha = 0.48f),
                                        onClick = { MusicPlayer.seekTo(line.ms) },
                                    )
                                }
                            }
                            else -> LazyColumn(modifier = Modifier.fillMaxSize()) {
                                itemsIndexed(l.plain.lines()) { _, line ->
                                    Text(line, color = ctrlInk, fontSize = 18.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(vertical = 4.dp))
                                }
                            }
                        }
                    }
                    3 -> {
                        StudioEqPanel(
                            accent = accent,
                            onOpenStudio = { showStudioEq = true },
                            textColor = ctrlInk,
                            mutedColor = ctrlInk.copy(alpha = 0.7f),
                            chipBg = if (lightExpressiveCanvas) cs.surfaceContainerHigh else Color.White.copy(alpha = 0.14f),
                            inactiveTrack = inactiveTrack,
                            selectedTextColor = com.hikari.app.ui.theme.inkOn(accent),
                        )
                    }
                    else -> {
                        MusicCover(
                            song.thumb,
                            Modifier.fillMaxWidth().aspectRatio(1f),
                            RoundedCornerShape(16.dp),
                            800,
                        )
                    }
                }
            }

            val ctxQ = androidx.compose.ui.platform.LocalContext.current
            var showQuality by remember { mutableStateOf(false) }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(song.title, color = ctrlInk, fontWeight = FontWeight.Bold, fontSize = 22.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(song.artist, color = ctrlInk.copy(alpha = 0.75f), fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val actual = st.sourceLabel.ifBlank { MusicApi.lastSource }
                    val qLabel = actual + " • tap for quality"
                    Text(
                        qLabel,
                        color = ctrlInk.copy(alpha = 0.6f), fontSize = 12.sp, maxLines = 1,
                        modifier = Modifier.clickable { showQuality = true }.padding(vertical = 2.dp),
                    )
                }
                val isLiked = liked.any { it.id == song.id }
                var dlState by remember(song.id) { mutableStateOf(0) } // 0 idle 1 busy 2 done 3 failed
                val dlscope = rememberCoroutineScope()
                androidx.compose.foundation.layout.Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(skipBg)
                            .clickable {
                                if (dlState == 1) return@clickable
                                dlState = 1
                                dlscope.launch {
                                    val res = runCatching { VxDownload.downloadSong(pctx, song) }.getOrNull()
                                    val ok = res?.isSuccess == true
                                    dlState = if (ok) 2 else 3
                                    val msg = if (ok) "Saved to Music/HikariMusic"
                                        else "Download failed: " + (res?.exceptionOrNull()?.message ?: "no stream")
                                    android.widget.Toast.makeText(pctx, msg, android.widget.Toast.LENGTH_LONG).show()
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        when (dlState) {
                            1 -> CircularProgressIndicator(color = skipInk, strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
                            2 -> Icon(Icons.Filled.Check, contentDescription = "Downloaded", tint = skipInk)
                            else -> Icon(Icons.Filled.Download, contentDescription = "Download", tint = skipInk)
                        }
                    }
                    Box(
                        Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(if (lightExpressiveCanvas) cs.primary else Color.White)
                            .clickable { MusicStore.toggleLike(song) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            if (isLiked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = "Like",
                            tint = if (lightExpressiveCanvas) cs.onPrimary else Color.Black,
                        )
                    }
                }
            }

            val frac = if (dur > 0) (pos.toFloat() / dur).coerceIn(0f, 1f) else 0f
            if (expressiveFull) {
                com.hikari.app.ui.theme.ExpressiveWavyProgress(
                    progress = if (dragging) dragValue else frac,
                    isPlaying = st.playing,
                    activeColor = accent,
                    trackColor = inactiveTrack,
                    onSeek = { f ->
                        dragging = true
                        dragValue = f
                        MusicPlayer.seekTo((f * dur).toLong())
                        pos = (f * dur).toLong()
                        dragging = false
                    },
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                )
            } else if (wavyOn) {
                WavySeekbar(
                    frac = if (dragging) dragValue else frac,
                    accent = accent,
                    onSeek = { f ->
                        dragging = true
                        dragValue = f
                        MusicPlayer.seekTo((f * dur).toLong())
                        pos = (f * dur).toLong()
                        dragging = false
                    },
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                )
            } else {
                Slider(
                    value = if (dragging) dragValue else frac,
                    onValueChange = {
                        dragging = true
                        dragValue = it
                    },
                    onValueChangeFinished = {
                        MusicPlayer.seekTo((dragValue * dur).toLong())
                        pos = (dragValue * dur).toLong()
                        dragging = false
                    },
                    colors = SliderDefaults.colors(
                        thumbColor = ctrlInk,
                        activeTrackColor = accent,
                        inactiveTrackColor = inactiveTrack,
                    ),
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(fmt(if (dragging) (dragValue * dur).toLong() else pos), color = ctrlInk.copy(alpha = 0.8f), fontSize = 12.sp)
                Text(if (st.buffering) "Loading…" else fmt(dur), color = ctrlInk.copy(alpha = 0.8f), fontSize = 12.sp)
            }

            Row(
                Modifier.fillMaxWidth().padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { MusicPlayer.toggleShuffle() }) {
                    Icon(Icons.Filled.Shuffle, contentDescription = "Shuffle", tint = if (st.shuffle) accent else ctrlInk.copy(alpha = 0.85f))
                }
                Box(
                    Modifier
                        .size(64.dp)
                        .clip(if (expressiveFull) RoundedCornerShape(22.dp) else CircleShape)
                        .background(skipBg)
                        .clickable { MusicPlayer.previous() },
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Filled.SkipPrevious, contentDescription = "Previous", tint = skipInk, modifier = Modifier.size(30.dp)) }
                Box(
                    Modifier
                        .size(width = if (expressiveFull) 96.dp else 84.dp, height = if (expressiveFull) 76.dp else 84.dp)
                        .clip(RoundedCornerShape(if (expressiveFull) 38.dp else 30.dp))
                        .background(if (expressiveFull) accent else Color.White)
                        .clickable { MusicPlayer.togglePlay() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        if (st.playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (st.playing) "Pause" else "Play",
                        tint = if (expressiveFull) com.hikari.app.ui.theme.inkOn(accent) else Color.Black,
                        modifier = Modifier.size(40.dp),
                    )
                }
                Box(
                    Modifier
                        .size(64.dp)
                        .clip(if (expressiveFull) RoundedCornerShape(22.dp) else CircleShape)
                        .background(skipBg)
                        .clickable { MusicPlayer.next() },
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Filled.SkipNext, contentDescription = "Next", tint = skipInk, modifier = Modifier.size(30.dp)) }
                IconButton(onClick = { MusicPlayer.cycleRepeat() }) {
                    Icon(
                        if (st.repeat == Player.REPEAT_MODE_ONE) Icons.Filled.RepeatOne else Icons.Filled.Repeat,
                        contentDescription = "Repeat",
                        tint = if (st.repeat == Player.REPEAT_MODE_OFF) ctrlInk.copy(alpha = 0.85f) else accent,
                    )
                }
            }

            var showAllSettings by remember { mutableStateOf(false) }
            if (showQuality) VxQualityDialogFull(
                onClose = { showQuality = false },
                onMore = { showQuality = false; showAllSettings = true },
            )
            if (showAllSettings) VxSettingsDialog(onClose = { showAllSettings = false })
            if (showStudioEq) {
                Dialog(
                    onDismissRequest = { showStudioEq = false },
                    properties = DialogProperties(usePlatformDefaultWidth = false),
                ) {
                    Surface(Modifier.fillMaxSize()) {
                        StudioEqualizerHostPage(onBack = { showStudioEq = false })
                    }
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                IconButton(onClick = { mode = 0 }) {
                    Icon(Icons.Filled.MusicNote, contentDescription = "Artwork", tint = if (mode == 0) accent else ctrlInk.copy(alpha = 0.85f))
                }
                IconButton(onClick = { mode = if (mode == 1) 0 else 1 }) {
                    Icon(Icons.Filled.QueueMusic, contentDescription = "Queue", tint = if (mode == 1) accent else ctrlInk.copy(alpha = 0.85f))
                }
                IconButton(onClick = { mode = if (mode == 2) 0 else 2 }) {
                    Icon(Icons.Filled.Notes, contentDescription = "Lyrics", tint = if (mode == 2) accent else ctrlInk.copy(alpha = 0.85f))
                }
                IconButton(onClick = { mode = if (mode == 3) 0 else 3 }) {
                    Icon(Icons.Filled.GraphicEq, contentDescription = "Equalizer", tint = if (mode == 3) accent else ctrlInk.copy(alpha = 0.85f))
                }
            }
        }
    }
}

// ================================================================== WIRED EXTRAS

@Composable
private fun WavyMiniProgress(frac: Float, color: Color, track: Color) {
    Canvas(Modifier.fillMaxWidth().height(6.dp)) {
        val w = size.width
        val h = size.height
        drawLine(track, Offset(0f, h / 2f), Offset(w, h / 2f), strokeWidth = 3f)
        val n = 48
        var prev: Offset? = null
        for (i in 0..n) {
            val x = w * i / n
            val env = (1f - (i.toFloat() / n)) * frac
            val y = h / 2f + kotlin.math.sin(i * 0.55f) * 2.2f * env
            val p = Offset(x, y)
            if (prev != null && x / w <= frac + 0.001f) drawLine(color, prev, p, strokeWidth = 4f)
            prev = p
        }
    }
}

@Composable
private fun WavySeekbar(
    frac: Float,
    accent: Color,
    onSeek: (Float) -> Unit,
    modifier: Modifier = Modifier,
    trackColor: Color = Color.White.copy(alpha = 0.25f),
    thumbColor: Color = Color.White,
) {
    var phase by remember { mutableStateOf(0f) }
    LaunchedEffect(Unit) {
        while (true) {
            phase += 0.12f
            kotlinx.coroutines.delay(50)
        }
    }
    Canvas(
        modifier
            .height(36.dp)
            .pointerInput(Unit) {
                detectTapGestures { off -> onSeek((off.x / size.width).coerceIn(0f, 1f)) }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    onSeek((change.position.x / size.width.toFloat()).coerceIn(0f, 1f))
                }
            }
    ) {
        val w = size.width
        val h = size.height
        val mid = h / 2f
        drawLine(trackColor, Offset(0f, mid), Offset(w, mid), strokeWidth = 4f)
        for (layer in 0..2) {
            val alpha = when (layer) {
                0 -> 0.30f
                1 -> 0.55f
                else -> 1f
            }
            val amp = 5f - layer * 1.4f
            val n = 64
            var prev: Offset? = null
            val upto = (w * frac).coerceIn(0f, w)
            for (i in 0..n) {
                val x = upto * i / n
                val y = mid + kotlin.math.sin(i * 0.35f + phase + layer * 1.3f) * amp
                val p = Offset(x, y)
                if (prev != null) drawLine(accent.copy(alpha = alpha), prev, p, strokeWidth = 5f - layer * 1.2f)
                prev = p
            }
        }
        val cx = (w * frac).coerceIn(0f, w)
        drawCircle(thumbColor, radius = 9f, center = Offset(cx, mid))
        drawCircle(accent, radius = 5f, center = Offset(cx, mid))
    }
}

@Composable
private fun LyricsLine(
    text: String,
    active: Boolean,
    style: String,
    accent: Color,
    activeColor: Color = Color.White,
    inactiveColor: Color = Color.White.copy(alpha = 0.45f),
    onClick: () -> Unit,
) {
    val s = style.lowercase()
    when {
        s.contains("karaoke") -> Text(
            text, color = if (active) accent else inactiveColor,
            fontSize = if (active) 26.sp else 20.sp, fontWeight = FontWeight.Black,
            modifier = Modifier.fillMaxWidth().graphicsLayer {
                val v = if (active) 1.06f else 1f
                scaleX = v; scaleY = v; alpha = if (active) 1f else 0.75f
            }.clickable(onClick = onClick).padding(vertical = 8.dp),
        )
        s.contains("kinetic") || s.contains("slide") -> Text(
            text, color = if (active) activeColor else inactiveColor,
            fontSize = if (active) 24.sp else 20.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.fillMaxWidth().graphicsLayer {
                translationX = if (active) 12f else 0f
                alpha = if (active) 1f else 0.7f
            }.clickable(onClick = onClick).padding(vertical = 8.dp),
        )
        s.contains("cinematic") || s.contains("focus") -> Text(
            text, color = if (active) activeColor else inactiveColor,
            fontSize = if (active) 24.sp else 19.sp, fontWeight = FontWeight.Medium,
            modifier = Modifier.fillMaxWidth().graphicsLayer { alpha = if (active) 1f else 0.55f }
                .clickable(onClick = onClick).padding(vertical = 10.dp),
        )
        s.contains("lossless") || s.contains("glow") -> Text(
            text, color = if (active) accent else inactiveColor,
            fontSize = if (active) 25.sp else 20.sp, fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.fillMaxWidth()
                .background(if (active) accent.copy(alpha = 0.14f) else Color.Transparent, RoundedCornerShape(10.dp))
                .clickable(onClick = onClick).padding(vertical = 8.dp, horizontal = if (active) 8.dp else 0.dp),
        )
        s.contains("glass") || s.contains("elevation") -> Text(
            text, color = if (active) activeColor else inactiveColor,
            fontSize = if (active) 22.sp else 19.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.fillMaxWidth()
                .background(
                    if (active) activeColor.copy(alpha = 0.12f) else activeColor.copy(alpha = 0.04f),
                    RoundedCornerShape(14.dp),
                )
                .clickable(onClick = onClick).padding(vertical = 10.dp, horizontal = 12.dp),
        )
        s.contains("dynamic") || s.contains("zoom") -> Text(
            text, color = if (active) activeColor else inactiveColor,
            fontSize = if (active) 28.sp else 18.sp, fontWeight = FontWeight.Black,
            modifier = Modifier.fillMaxWidth().graphicsLayer {
                val v = if (active) 1.04f else 0.98f
                scaleX = v; scaleY = v
            }.clickable(onClick = onClick).padding(vertical = 8.dp),
        )
        s.contains("minimal") || s.contains("clean") -> Text(
            text, color = if (active) activeColor else inactiveColor,
            fontSize = 18.sp, fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
            modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 5.dp),
        )
        s.contains("classic") -> Text(
            text, color = if (active) activeColor else inactiveColor,
            fontSize = 18.sp, fontWeight = FontWeight.Normal,
            modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 4.dp),
        )
        else -> Text(
            text, color = if (active) activeColor else inactiveColor,
            fontSize = if (active) 24.sp else 20.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.fillMaxWidth().graphicsLayer {
                val v = if (active) 1.03f else 1f
                scaleX = v; scaleY = v
            }.clickable(onClick = onClick).padding(vertical = 8.dp),
        )
    }
}
