// SPDX-License-Identifier: GPL-3.0-or-later
package com.hikari.app.iptv.live

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.AspectRatio
import androidx.compose.material.icons.outlined.Audiotrack
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ClosedCaption
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Forward10
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.PeopleOutline
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Replay10
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import com.hikari.app.tv.tvSliderDpadEscape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.runtime.collectAsState
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.HighQuality
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Search
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.IntOffset
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

private enum class DrawerTab {
    CHANNELS,
    GUIDE
}

private const val IPTV_DEFAULT_UA =
    "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@OptIn(UnstableApi::class)
@Composable
fun IptvPlayerScreen(
    initialChannelId: String,
    viewModel: IptvViewModel,
    appDeviceMode: AppDeviceMode = AppDeviceMode.AUTO,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val colors = LiveIptvColors
    val isTv = rememberIsTvLayout(appDeviceMode)
    val state by viewModel.uiState.collectAsState()
    val config = LocalConfiguration.current
    val isLandscape = config.screenWidthDp >= config.screenHeightDp

    var activeChannelId by remember(initialChannelId) { mutableStateOf(initialChannelId) }
    val activeChannel = remember(activeChannelId, state.visibleChannels, state.allChannelsForManage) {
        viewModel.findChannelById(activeChannelId)
    }

    var drawerVisible by remember { mutableStateOf(false) }
    var drawerTab by remember { mutableStateOf(DrawerTab.CHANNELS) }
    var selectedDrawerGroup by remember(activeChannel?.groupTitle) {
        mutableStateOf(activeChannel?.groupTitle ?: RECENT_GROUP_KEY)
    }

    var controlsVisible by remember { mutableStateOf(true) }
    var isLocked by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(true) }
    var isBuffering by remember { mutableStateOf(true) }
    var playerError by remember { mutableStateOf<String?>(null) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var bufferedPosMs by remember { mutableLongStateOf(0L) }
    var resizeMode by remember { mutableIntStateOf(AspectRatioFrameLayout.RESIZE_MODE_FIT) }
    var playbackSpeed by remember { mutableFloatStateOf(1f) }
    var showTracksDialog by remember { mutableStateOf(false) }
    var showSpeedDialog by remember { mutableStateOf(false) }
    var retryCounter by remember { mutableIntStateOf(0) }
    var currentTracks by remember { mutableStateOf(Tracks.EMPTY) }

    // Keep immersive landscape & screen awake during IPTV playback
    val appFullscreenOff by remember { com.hikari.app.HikariApp.instance.store.fullscreenOffFlow() }.collectAsState(initial = com.hikari.app.HikariApp.fullscreenOffCached)
    val fullscreenOffLatest by rememberUpdatedState(appFullscreenOff)
    DisposableEffect(context, isTv) {
        val activity = context.findActivity()
        val prevOrientation = activity?.requestedOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        if (activity != null) {
            if (!isTv) {
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            }
            activity.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            WindowCompat.getInsetsController(activity.window, activity.window.decorView).apply {
                hide(WindowInsetsCompat.Type.systemBars())
                systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
        }
        onDispose {
            if (activity != null) {
                activity.window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                if (!isTv) {
                    activity.requestedOrientation = prevOrientation
                }
                val ctrl = WindowCompat.getInsetsController(activity.window, activity.window.decorView)
                if (fullscreenOffLatest && !isTv) ctrl.show(WindowInsetsCompat.Type.systemBars())
                else ctrl.hide(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    BackHandler(enabled = drawerVisible || isLocked) {
        when {
            isLocked -> controlsVisible = true
            drawerVisible -> drawerVisible = false
        }
    }

    val trackSelector = remember {
        DefaultTrackSelector(context).apply {
            parameters = buildUponParameters()
                .setExceedAudioConstraintsIfNecessary(true)
                .setExceedRendererCapabilitiesIfNecessary(true)
                .setAllowAudioMixedMimeTypeAdaptiveness(true)
                .setAllowAudioMixedSampleRateAdaptiveness(true)
                .build()
        }
    }

    val okHttpFactory = remember(viewModel.okHttpClient) {
        OkHttpDataSource.Factory(viewModel.okHttpClient)
            .setUserAgent(IPTV_DEFAULT_UA)
    }

    val exoPlayer = remember {
        val renderers = DefaultRenderersFactory(context)
            .setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER)
            .setEnableDecoderFallback(true)
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(10_000, 35_000, 1_500, 3_000)
            .build()
        val audioAttrs = AudioAttributes.Builder()
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .setUsage(C.USAGE_MEDIA)
            .build()

        ExoPlayer.Builder(context, renderers)
            .setTrackSelector(trackSelector)
            .setMediaSourceFactory(DefaultMediaSourceFactory(okHttpFactory))
            .setLoadControl(loadControl)
            .setAudioAttributes(audioAttrs, true)
            .build()
            .apply {
                volume = 1f
            }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_READY) {
                    playerError = null
                }
            }

            override fun onTracksChanged(tracks: Tracks) {
                currentTracks = tracks
            }

            override fun onPlayerError(error: PlaybackException) {
                isBuffering = false
                playerError = error.localizedMessage ?: "Stream unavailable or offline"
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    // Load or zap channel cleanly on the single ExoPlayer instance
    LaunchedEffect(activeChannel?.id, retryCounter) {
        val channel = activeChannel ?: return@LaunchedEffect
        viewModel.recordRecentlyWatched(channel.id)
        playerError = null
        isBuffering = true

        val headers = buildMap {
            channel.referrer?.takeIf { it.isNotBlank() }?.let { put("Referer", it) }
        }
        okHttpFactory.setUserAgent(channel.userAgent?.takeIf { it.isNotBlank() } ?: IPTV_DEFAULT_UA)
        okHttpFactory.setDefaultRequestProperties(headers)

        val lowerUrl = channel.streamUrl.lowercase()
        val mime = when {
            ".m3u8" in lowerUrl -> MimeTypes.APPLICATION_M3U8
            ".mpd" in lowerUrl -> MimeTypes.APPLICATION_MPD
            else -> null
        }
        val itemBuilder = MediaItem.Builder().setUri(channel.streamUrl)
        if (mime != null) itemBuilder.setMimeType(mime)
        exoPlayer.setMediaItem(itemBuilder.build())
        exoPlayer.prepare()
        exoPlayer.playWhenReady = true
    }

    LaunchedEffect(playbackSpeed) {
        exoPlayer.setPlaybackSpeed(playbackSpeed)
    }

    // Poll playback position cleanly
    LaunchedEffect(exoPlayer, activeChannel?.id) {
        while (true) {
            positionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            durationMs = exoPlayer.duration.coerceAtLeast(0L)
            bufferedPosMs = exoPlayer.bufferedPosition.coerceAtLeast(0L)
            delay(500L)
        }
    }

    // Auto-hide HUD after 4.5s unless drawer is open
    LaunchedEffect(controlsVisible, drawerVisible, isPlaying, isLocked) {
        if (controlsVisible && !drawerVisible && isPlaying && !isLocked) {
            delay(4_500L)
            controlsVisible = false
        }
    }

    val zapToChannel: (IptvChannel) -> Unit = { ch ->
        activeChannelId = ch.id
        controlsVisible = true
    }

    val zapNext: () -> Unit = {
        val current = activeChannel
        if (current != null) {
            viewModel.nextChannelAfter(current.id)?.let(zapToChannel)
        }
    }

    val zapPrev: () -> Unit = {
        val current = activeChannel
        if (current != null) {
            viewModel.prevChannelBefore(current.id)?.let(zapToChannel)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .onPreviewKeyEvent { ev ->
                if (ev.type == KeyEventType.KeyDown) {
                    when (ev.key) {
                        Key.ChannelUp, Key.PageUp -> {
                            zapNext()
                            true
                        }
                        Key.ChannelDown, Key.PageDown -> {
                            zapPrev()
                            true
                        }
                        Key.DirectionCenter, Key.Enter -> {
                            if (isTv && !controlsVisible && !drawerVisible) {
                                controlsVisible = true
                                true
                            } else false
                        }
                        Key.DirectionRight -> {
                            if (!drawerVisible && !controlsVisible) {
                                controlsVisible = true
                                drawerVisible = true
                                true
                            } else false
                        }
                        Key.Menu, Key.Info -> {
                            controlsVisible = true
                            drawerVisible = !drawerVisible
                            true
                        }
                        else -> false
                    }
                } else {
                    false
                }
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                if (drawerVisible) {
                    drawerVisible = false
                } else {
                    controlsVisible = !controlsVisible
                }
            }
    ) {
        // Fullscreen ExoPlayer Video Surface
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    useController = false
                    player = exoPlayer
                    this.resizeMode = resizeMode
                    setKeepContentOnPlayerReset(true)
                }
            },
            update = { view ->
                if (view.player !== exoPlayer) view.player = exoPlayer
                if (view.resizeMode != resizeMode) view.resizeMode = resizeMode
            },
            modifier = Modifier.fillMaxSize()
        )

        // Buffering Spinner
        if (isBuffering && playerError == null) {
            CircularProgressIndicator(
                color = Color.White,
                strokeWidth = 3.dp,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(46.dp)
            )
        }

        // Error overlay with Retry
        if (playerError != null) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xD914161A))
                    .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(18.dp))
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.ErrorOutline,
                    contentDescription = null,
                    tint = Color(0xFFFF6B6B),
                    modifier = Modifier.size(34.dp)
                )
                Text(
                    text = playerError ?: "Channel stream offline",
                    color = Color.White,
                    fontSize = 14.sp,
                    maxLines = 2
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TextButton(onClick = { retryCounter++ }) {
                        Icon(Icons.Outlined.Refresh, contentDescription = null, tint = colors.accent)
                        Spacer(Modifier.width(6.dp))
                        Text("Retry", color = colors.accent, fontWeight = FontWeight.Bold)
                    }
                    TextButton(onClick = { drawerVisible = true }) {
                        Text("Switch Channel", color = Color.White, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // Lock-only indicator when screen lock is enabled
        AnimatedVisibility(
            visible = isLocked && controlsVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color(0xB8101216))
                    .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                    .clickable { isLocked = false }
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Outlined.LockOpen, contentDescription = "Unlock", tint = Color.White, modifier = Modifier.size(18.dp))
                Text("Unlock", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        // Android TV Glass IPTV Player HUD + Right-Side Channel Drawer
        if (isTv) {
            TvIptvPlayerHudAndDrawer(
                controlsVisible = controlsVisible,
                drawerVisible = drawerVisible,
                activeChannel = activeChannel,
                isPlaying = isPlaying,
                positionMs = positionMs,
                durationMs = durationMs,
                state = state,
                onTogglePlayPause = {
                    if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                    controlsVisible = true
                },
                onChannelUp = zapNext,
                onChannelDown = zapPrev,
                onOpenTracks = { showTracksDialog = true },
                onOpenDrawer = {
                    controlsVisible = true
                    drawerVisible = true
                },
                onCloseDrawer = { drawerVisible = false },
                onSelectChannel = { ch ->
                    zapToChannel(ch)
                    drawerVisible = false
                },
                onUserInteraction = { controlsVisible = true }
            )
        }

        // Main Phone Player HUD
        AnimatedVisibility(
            visible = !isTv && controlsVisible && !isLocked && !drawerVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.45f),
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.65f)
                            )
                        )
                    )
            ) {
                // Top-Right Controls: Switch Channels | Group/Audio | Lock | Back <-
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { drawerVisible = true }) {
                        Icon(
                            imageVector = Icons.Outlined.SwapHoriz,
                            contentDescription = "Channels drawer",
                            tint = Color.White
                        )
                    }
                    IconButton(onClick = { showTracksDialog = true }) {
                        Icon(
                            imageVector = Icons.Outlined.PeopleOutline,
                            contentDescription = "Streams and tracks",
                            tint = Color.White
                        )
                    }
                    IconButton(onClick = { isLocked = true }) {
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = "Lock controls",
                            tint = Color.White
                        )
                    }
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }
                }

                // Center Controls: -10s | Play/Pause | +10s
                Row(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalArrangement = Arrangement.spacedBy(42.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            exoPlayer.seekTo((exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L))
                        },
                        modifier = Modifier.size(54.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Replay10,
                            contentDescription = "Rewind 10s",
                            tint = Color.White,
                            modifier = Modifier.size(34.dp)
                        )
                    }

                    IconButton(
                        onClick = {
                            if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                        },
                        modifier = Modifier.size(66.dp)
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = Color.White,
                            modifier = Modifier.size(48.dp)
                        )
                    }

                    IconButton(
                        onClick = {
                            val target = exoPlayer.currentPosition + 10_000L
                            val clamped = if (durationMs > 0L) target.coerceAtMost(durationMs) else target
                            exoPlayer.seekTo(clamped)
                        },
                        modifier = Modifier.size(54.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Forward10,
                            contentDescription = "Forward 10s",
                            tint = Color.White,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }

                // Right-Edge "Channels" pill (Screenshot 4)
                Row(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 18.dp)
                        .clip(CircleShape)
                        .background(Color(0x99121418))
                        .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                        .then(
                            if (isTv) {
                                Modifier.tvFocusable(
                                    shape = CircleShape,
                                    focusedBorderColor = Color.White,
                                    focusedBackground = Color.White.copy(alpha = 0.22f),
                                    unfocusedBackground = Color.Transparent,
                                    onClick = { drawerVisible = true }
                                )
                            } else {
                                Modifier.clickable { drawerVisible = true }
                            }
                        )
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.LiveTv,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Channels",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                // Bottom Bar: Title, Progress/Live Slider, Bottom Utility Icons + Timestamp
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 24.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = activeChannel?.name ?: "Live Channel",
                        color = Color.White,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    val isLiveStream = durationMs <= 0L || exoPlayer.isCurrentMediaItemLive
                    val sliderValue = if (!isLiveStream && durationMs > 0L) {
                        (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                    } else {
                        1f
                    }
                    Slider(
                        value = sliderValue,
                        modifier = Modifier.fillMaxWidth().tvSliderDpadEscape(),
                        onValueChange = { fraction ->
                            if (!isLiveStream && durationMs > 0L) {
                                exoPlayer.seekTo((fraction * durationMs).toLong())
                            }
                        },
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = Color.White,
                            inactiveTrackColor = Color.White.copy(alpha = 0.35f)
                        ),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            IconButton(onClick = { showTracksDialog = true }) {
                                Icon(Icons.Outlined.ClosedCaption, contentDescription = "Subtitles", tint = Color.White)
                            }
                            IconButton(onClick = { showTracksDialog = true }) {
                                Icon(Icons.Outlined.Audiotrack, contentDescription = "Audio track", tint = Color.White)
                            }
                            IconButton(onClick = { retryCounter++ }) {
                                Icon(Icons.Outlined.Dns, contentDescription = "Reload stream", tint = Color.White)
                            }
                            IconButton(onClick = { showSpeedDialog = true }) {
                                Icon(Icons.Outlined.Speed, contentDescription = "Playback speed", tint = Color.White)
                            }
                            IconButton(
                                onClick = {
                                    resizeMode = when (resizeMode) {
                                        AspectRatioFrameLayout.RESIZE_MODE_FIT -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                                        AspectRatioFrameLayout.RESIZE_MODE_FILL -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                                        else -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                                    }
                                }
                            ) {
                                Icon(Icons.Outlined.AspectRatio, contentDescription = "Resize video", tint = Color.White)
                            }
                            IconButton(onClick = zapNext) {
                                Icon(Icons.Outlined.ChevronRight, contentDescription = "Next channel", tint = Color.White)
                            }
                        }

                        val timeText = if (isLiveStream) {
                            "${formatDurationMs(positionMs)} / LIVE"
                        } else {
                            "${formatDurationMs(positionMs)} / ${formatDurationMs(durationMs)}"
                        }
                        Text(
                            text = timeText,
                            color = Color.White.copy(alpha = 0.9f),
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        // Phone Right-Side Translucent Overlay Drawer
        AnimatedVisibility(
            visible = !isTv && drawerVisible,
            enter = slideInHorizontally(initialOffsetX = { it }) + fadeIn(),
            exit = slideOutHorizontally(targetOffsetX = { it }) + fadeOut(),
            modifier = Modifier.align(Alignment.CenterEnd)
        ) {
            val drawerWidthModifier = if (isLandscape || isTv) {
                Modifier.fillMaxWidth(0.46f).widthIn(min = 320.dp, max = 470.dp)
            } else {
                Modifier.fillMaxWidth(0.86f)
            }

            Column(
                modifier = drawerWidthModifier
                    .fillMaxHeight()
                    .background(
                        Color(0xDD101115),
                        shape = RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp)
                    )
                    .border(
                        width = 1.dp,
                        color = Color.White.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp)
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Top Group Filter Pills + Circular Close "X"
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LazyRow(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        item(key = "pill_recent") {
                            DrawerGroupPill(
                                label = "Recently watched",
                                selected = selectedDrawerGroup == RECENT_GROUP_KEY,
                                onClick = { selectedDrawerGroup = RECENT_GROUP_KEY }
                            )
                        }
                        items(state.groups, key = { "pill_${it.originalName}" }) { grp ->
                            DrawerGroupPill(
                                label = grp.displayName,
                                selected = selectedDrawerGroup == grp.originalName,
                                onClick = { selectedDrawerGroup = grp.originalName }
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.10f))
                            .border(1.dp, Color.White.copy(alpha = 0.2f), CircleShape)
                            .clickable { drawerVisible = false },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Close drawer",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Segmented "Channels" | "Guide" Tabs (Screenshot 5 & 6)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .padding(3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DrawerSegmentButton(
                        label = "Channels",
                        selected = drawerTab == DrawerTab.CHANNELS,
                        modifier = Modifier.weight(1f),
                        onClick = { drawerTab = DrawerTab.CHANNELS }
                    )
                    DrawerSegmentButton(
                        label = "Guide",
                        selected = drawerTab == DrawerTab.GUIDE,
                        modifier = Modifier.weight(1f),
                        onClick = { drawerTab = DrawerTab.GUIDE }
                    )
                }

                // Drawer Channel / Guide List
                val drawerChannels = remember(selectedDrawerGroup, state.recentlyWatched, state.channelsByGroup) {
                    if (selectedDrawerGroup == RECENT_GROUP_KEY) state.recentlyWatched
                    else state.channelsByGroup[selectedDrawerGroup].orEmpty()
                }

                WithoutPlatformOverscroll {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (drawerTab == DrawerTab.CHANNELS) {
                            items(
                                items = drawerChannels,
                                key = { ch -> "drawer_ch_${selectedDrawerGroup}_${ch.id}" }
                            ) { ch ->
                                val isCurrent = ch.id == activeChannel?.id
                                DrawerChannelRow(
                                    channel = ch,
                                    isSelected = isCurrent,
                                    isTv = isTv,
                                    onClick = { zapToChannel(ch) }
                                )
                            }
                        } else {
                            items(
                                items = drawerChannels,
                                key = { ch -> "drawer_guide_${selectedDrawerGroup}_${ch.id}" }
                            ) { ch ->
                                val isCurrent = ch.id == activeChannel?.id
                                DrawerGuideRow(
                                    channel = ch,
                                    isSelected = isCurrent,
                                    isTv = isTv,
                                    onClick = { zapToChannel(ch) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showTracksDialog) {
        IptvTracksDialog(
            tracks = currentTracks,
            trackSelector = trackSelector,
            onDismiss = { showTracksDialog = false }
        )
    }

    if (showSpeedDialog) {
        val speeds = remember { listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f) }
        AlertDialog(
            onDismissRequest = { showSpeedDialog = false },
            containerColor = Color(0xFF1A1C21),
            title = { Text("Playback Speed", color = Color.White, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    speeds.forEach { spd ->
                        val active = spd == playbackSpeed
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) colors.accent.copy(alpha = 0.22f) else Color.Transparent)
                                .clickable {
                                    playbackSpeed = spd
                                    showSpeedDialog = false
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("${spd}x", color = Color.White, fontWeight = if (active) FontWeight.Bold else FontWeight.Normal)
                            if (active) Text("Selected", color = colors.accent, fontSize = 12.sp)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSpeedDialog = false }) {
                    Text("Close", color = Color.White)
                }
            }
        )
    }
}

@Composable
private fun DrawerGroupPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (selected) Color.White else Color.Transparent)
            .border(
                width = 1.dp,
                color = if (selected) Color.White else Color.White.copy(alpha = 0.24f),
                shape = CircleShape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) Color.Black else Color.White,
            maxLines = 1
        )
    }
}

@Composable
private fun DrawerSegmentButton(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(11.dp))
            .background(if (selected) Color(0xFF191B20) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 14.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) Color.White else Color.White.copy(alpha = 0.6f)
        )
    }
}

@Composable
private fun DrawerChannelRow(
    channel: IptvChannel,
    isSelected: Boolean,
    isTv: Boolean,
    onClick: () -> Unit
) {
    val logoReq = rememberLiveImageRequest(url = channel.logoUrl, headers = emptyMap(), width = 120, height = 76)
    val rowShape = RoundedCornerShape(14.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isTv) {
                    Modifier.tvFocusable(
                        shape = rowShape,
                        focusedScale = 1.02f,
                        focusedBorderColor = Color.White,
                        unfocusedBorderColor = if (isSelected) Color.White else Color.White.copy(alpha = 0.08f),
                        focusedBackground = Color.White.copy(alpha = 0.24f),
                        unfocusedBackground = if (isSelected) Color.White.copy(alpha = 0.22f) else Color(0xFF191B20),
                        onClick = onClick
                    )
                } else {
                    Modifier
                        .clip(rowShape)
                        .background(if (isSelected) Color.White.copy(alpha = 0.22f) else Color(0xFF191B20))
                        .border(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) Color.White else Color.White.copy(alpha = 0.08f),
                            shape = rowShape
                        )
                        .clickable(onClick = onClick)
                }
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .width(58.dp)
                .height(36.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF0A0B0E)),
            contentAlignment = Alignment.Center
        ) {
            if (logoReq != null) {
                AsyncImage(
                    model = logoReq,
                    contentDescription = channel.name,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(3.dp)
                )
            } else {
                Text(
                    text = channel.name.take(3).uppercase(),
                    color = Color.White.copy(alpha = 0.65f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Text(
            text = "${channel.number}  ${channel.name}",
            fontSize = 14.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun DrawerGuideRow(
    channel: IptvChannel,
    isSelected: Boolean,
    isTv: Boolean,
    onClick: () -> Unit
) {
    val rowShape = RoundedCornerShape(14.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isTv) {
                    Modifier.tvFocusable(
                        shape = rowShape,
                        focusedBorderColor = Color.White,
                        unfocusedBorderColor = if (isSelected) Color.White else Color.White.copy(alpha = 0.08f),
                        focusedBackground = Color.White.copy(alpha = 0.24f),
                        unfocusedBackground = if (isSelected) Color.White.copy(alpha = 0.22f) else Color(0xFF191B20),
                        onClick = onClick
                    )
                } else {
                    Modifier
                        .clip(rowShape)
                        .background(if (isSelected) Color.White.copy(alpha = 0.22f) else Color(0xFF191B20))
                        .border(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) Color.White else Color.White.copy(alpha = 0.08f),
                            shape = rowShape
                        )
                        .clickable(onClick = onClick)
                }
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = "${channel.number}  ${channel.name}",
            color = Color.White,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = "LIVE NOW • ${channel.groupTitle} Broadcast",
            color = Color(0xFF2EE59D),
            fontSize = 12.sp,
            maxLines = 1
        )
        Text(
            text = "Next • ${channel.name} Showcase",
            color = Color.White.copy(alpha = 0.6f),
            fontSize = 11.5.sp,
            maxLines = 1
        )
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun IptvTracksDialog(
    tracks: Tracks,
    trackSelector: DefaultTrackSelector,
    onDismiss: () -> Unit
) {
    val audioGroups = remember(tracks) {
        tracks.groups.filter { it.type == C.TRACK_TYPE_AUDIO }
    }
    val textGroups = remember(tracks) {
        tracks.groups.filter { it.type == C.TRACK_TYPE_TEXT }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF1A1C21),
        title = { Text("Audio & Subtitles", color = Color.White, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Audio Tracks", color = Color.White.copy(alpha = 0.72f), fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                if (audioGroups.isEmpty()) {
                    Text("Default Audio", color = Color.White, fontSize = 14.sp)
                } else {
                    audioGroups.forEachIndexed { gIdx, group ->
                        for (tIdx in 0 until group.length) {
                            val fmt = group.getTrackFormat(tIdx)
                            val label = fmt.label ?: fmt.language ?: "Audio ${gIdx + 1}"
                            val selected = group.isTrackSelected(tIdx)
                            Text(
                                text = if (selected) "✓ $label" else label,
                                color = if (selected) Color(0xFF2EE59D) else Color.White,
                                fontSize = 14.sp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        trackSelector.parameters = trackSelector.buildUponParameters()
                                            .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, tIdx))
                                            .build()
                                        onDismiss()
                                    }
                                    .padding(vertical = 8.dp, horizontal = 6.dp)
                            )
                        }
                    }
                }

                Text("Subtitles (CC)", color = Color.White.copy(alpha = 0.72f), fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                if (textGroups.isEmpty()) {
                    Text("No closed captions available", color = Color.White.copy(alpha = 0.55f), fontSize = 13.5.sp)
                } else {
                    Text(
                        text = "Disable Subtitles",
                        color = Color.White,
                        fontSize = 14.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                trackSelector.parameters = trackSelector.buildUponParameters()
                                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                                    .build()
                                onDismiss()
                            }
                            .padding(vertical = 6.dp, horizontal = 6.dp)
                    )
                    textGroups.forEachIndexed { gIdx, group ->
                        for (tIdx in 0 until group.length) {
                            val fmt = group.getTrackFormat(tIdx)
                            val label = fmt.label ?: fmt.language ?: "Subtitles ${gIdx + 1}"
                            val selected = group.isTrackSelected(tIdx)
                            Text(
                                text = if (selected) "✓ $label" else label,
                                color = if (selected) Color(0xFF2EE59D) else Color.White,
                                fontSize = 14.sp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        trackSelector.parameters = trackSelector.buildUponParameters()
                                            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                                            .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, tIdx))
                                            .build()
                                        onDismiss()
                                    }
                                    .padding(vertical = 6.dp, horizontal = 6.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done", color = Color.White)
            }
        }
    )
}

private fun formatDurationMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val hrs = totalSec / 3600L
    val mins = (totalSec % 3600L) / 60L
    val secs = totalSec % 60L
    return if (hrs > 0L) "%02d:%02d:%02d".format(hrs, mins, secs) else "%02d:%02d".format(mins, secs)
}


private const val TV_DRAWER_FAV_KEY = "__TV_FAV__"

@Composable
private fun TvIptvPlayerHudAndDrawer(
    controlsVisible: Boolean,
    drawerVisible: Boolean,
    activeChannel: IptvChannel?,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    state: IptvUiState,
    onTogglePlayPause: () -> Unit,
    onChannelUp: () -> Unit,
    onChannelDown: () -> Unit,
    onOpenTracks: () -> Unit,
    onOpenDrawer: () -> Unit,
    onCloseDrawer: () -> Unit,
    onSelectChannel: (IptvChannel) -> Unit,
    onUserInteraction: () -> Unit
) {
    val playPauseFocus = remember { FocusRequester() }
    val drawerFirstFocus = remember { FocusRequester() }
    val searchFocus = remember { FocusRequester() }

    var selectedTabKey by remember(activeChannel?.groupTitle, state.groups) {
        mutableStateOf(
            activeChannel?.groupTitle?.takeIf { it.isNotBlank() }
                ?: state.groups.firstOrNull()?.originalName
                ?: TV_DRAWER_FAV_KEY
        )
    }
    var drawerSearchOpen by remember { mutableStateOf(false) }
    var drawerSearchQuery by remember { mutableStateOf("") }
    var onlyHdFilter by remember { mutableStateOf(false) }

    // Live 12h clock (e.g. "8:36 PM")
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(controlsVisible || drawerVisible) {
        if (controlsVisible || drawerVisible) {
            nowMs = System.currentTimeMillis()
            while (true) {
                delay(15_000L)
                nowMs = System.currentTimeMillis()
            }
        }
    }
    val clockFmt = remember { SimpleDateFormat("h:mm a", Locale.US) }
    val clockText = remember(nowMs) { clockFmt.format(Date(nowMs)) }

    LaunchedEffect(controlsVisible, drawerVisible) {
        if (controlsVisible && !drawerVisible) {
            delay(50L)
            runCatching { playPauseFocus.requestFocus() }
        }
    }

    LaunchedEffect(drawerSearchOpen) {
        if (drawerSearchOpen) {
            delay(50L)
            runCatching { searchFocus.requestFocus() }
        }
    }

    val textShadow = remember {
        Shadow(
            color = Color.Black.copy(alpha = 0.72f),
            offset = Offset(0f, 2f),
            blurRadius = 10f
        )
    }

    val guideByChannelId = remember(state.guideRows) {
        state.guideRows.associateBy { it.channel.id }
    }

    val drawerChannels: List<IptvChannel> = remember(
        selectedTabKey,
        drawerSearchQuery,
        onlyHdFilter,
        state.visibleChannels,
        state.channelsByGroup,
        state.favoriteChannelIds
    ) {
        val base = when (selectedTabKey) {
            TV_DRAWER_FAV_KEY -> {
                val favs = state.visibleChannels.filter { it.id in state.favoriteChannelIds }
                if (favs.isNotEmpty()) favs else state.recentlyWatched.ifEmpty { state.visibleChannels }
            }
            else -> state.channelsByGroup[selectedTabKey].orEmpty().ifEmpty { state.visibleChannels }
        }
        val q = drawerSearchQuery.trim().lowercase()
        base.filter { ch ->
            val matchesQuery = q.isEmpty() ||
                ch.name.lowercase().contains(q) ||
                ch.number.toString().contains(q)
            val matchesHd = !onlyHdFilter ||
                ch.name.contains("1080", ignoreCase = true) ||
                ch.name.contains("720", ignoreCase = true) ||
                ch.name.contains("HD", ignoreCase = true) ||
                ch.name.contains("4K", ignoreCase = true)
            matchesQuery && matchesHd
        }
    }

    val isLiveStream = durationMs <= 0L || durationMs == C.TIME_UNSET
    val liveProgress = if (isLiveStream) {
        0.58f
    } else {
        (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // 1. TOP-LEFT CHANNEL INFO + TOP-RIGHT CLOCK (visible whenever controlsVisible OR drawerVisible)
        AnimatedVisibility(
            visible = controlsVisible || drawerVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Soft top vignette
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .height(124.dp)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Black.copy(alpha = 0.68f), Color.Transparent)
                            )
                        )
                )

                // TOP-LEFT: White Logo Badge + "1095 • Bajo Techo TV (1080p)" + [• LIVE] + subtitle
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .fillMaxWidth(if (drawerVisible) 0.52f else 0.78f)
                        .padding(start = 28.dp, top = 24.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // White rounded logo tile
                    Box(
                        modifier = Modifier
                            .width(52.dp)
                            .height(34.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(Color.White)
                            .padding(horizontal = 4.dp, vertical = 3.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val logoReq = rememberLiveTvImageRequest(
                            url = activeChannel?.logoUrl,
                            headers = emptyMap(),
                            width = 120,
                            height = 80,
                            fastScroll = false
                        )
                        if (logoReq != null) {
                            AsyncImage(
                                model = logoReq,
                                contentDescription = activeChannel?.name,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Text(
                                text = activeChannel?.name?.take(3)?.uppercase() ?: "TV",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF111827),
                                maxLines = 1
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = activeChannel?.let { "${it.number} • ${it.name}" } ?: "Live TV",
                                style = TextStyle(
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    shadow = textShadow
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            // Red LIVE badge
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xFFDC2626))
                                    .padding(horizontal = 7.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(5.dp)
                                        .clip(CircleShape)
                                        .background(Color.White)
                                )
                                Text(
                                    text = "LIVE",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White,
                                    letterSpacing = 0.5.sp
                                )
                            }
                        }

                        val subInfo = activeChannel?.let { ch ->
                            guideByChannelId[ch.id]?.nowProgram?.title?.takeIf { it.isNotBlank() }
                                ?: ch.groupTitle
                        }.orEmpty()
                        if (subInfo.isNotBlank()) {
                            Text(
                                text = subInfo,
                                style = TextStyle(
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color.White.copy(alpha = 0.80f),
                                    shadow = textShadow
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // TOP-RIGHT CLOCK (hidden when right drawer shows its own clock inside the drawer header)
                if (!drawerVisible) {
                    Text(
                        text = clockText,
                        style = TextStyle(
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White.copy(alpha = 0.92f),
                            shadow = textShadow
                        ),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 26.dp, end = 30.dp)
                    )
                }

                // 2. BOTTOM FROSTED GLASS CONTROL BAR
                // Full-width when drawer is closed; compact bottom-left beside drawer when drawer is open!
                val barShape = RoundedCornerShape(22.dp)
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth(if (drawerVisible) 0.525f else 1f)
                        .padding(
                            start = 24.dp,
                            end = if (drawerVisible) 10.dp else 24.dp,
                            bottom = 22.dp
                        )
                        .clip(barShape)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0xA623262E), Color(0xD412151C))
                            )
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.24f), barShape)
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Row 1: Sleek Live Scrubber + "00:00 / • LIVE"
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        BoxWithConstraints(
                            modifier = Modifier
                                .weight(1f)
                                .height(16.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.26f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(liveProgress)
                                        .height(5.dp)
                                        .clip(CircleShape)
                                        .background(Color.White)
                                )
                            }
                            if (!drawerVisible) {
                                val thumbSize = 13.dp
                                val maxPx = (
                                    constraints.maxWidth - with(LocalDensity.current) { thumbSize.toPx() }
                                ).coerceAtLeast(0f)
                                Box(
                                    modifier = Modifier
                                        .offset { IntOffset((maxPx * liveProgress).roundToInt(), 0) }
                                        .size(thumbSize)
                                        .clip(CircleShape)
                                        .background(Color.White)
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "${formatDurationMs(positionMs)} /",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.White.copy(alpha = 0.86f)
                            )
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(if (drawerVisible) Color(0xFFDC2626) else Color.Transparent)
                                    .padding(horizontal = if (drawerVisible) 6.dp else 0.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(if (drawerVisible) Color.White else Color(0xFFEF4444))
                                )
                                Text(
                                    text = "LIVE",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (drawerVisible) Color.White else Color(0xFFEF4444)
                                )
                            }
                        }
                    }

                    // Row 2: Left [Channel Up | Solid White Play/Pause | Channel Down]  |  Right [Channels | HD]
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            TvIptvControlButton(
                                icon = Icons.Outlined.KeyboardArrowUp,
                                contentDescription = "Channel Up",
                                solidWhite = false,
                                onFocused = onUserInteraction,
                                onClick = onChannelUp
                            )

                            TvIptvControlButton(
                                icon = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                solidWhite = true,
                                focusRequester = if (!drawerVisible) playPauseFocus else null,
                                onFocused = onUserInteraction,
                                onClick = onTogglePlayPause
                            )

                            TvIptvControlButton(
                                icon = Icons.Outlined.KeyboardArrowDown,
                                contentDescription = "Channel Down",
                                solidWhite = false,
                                onFocused = onUserInteraction,
                                onClick = onChannelDown
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (!drawerVisible) {
                                TvIptvControlButton(
                                    icon = Icons.Outlined.LiveTv,
                                    contentDescription = "Channels List",
                                    solidWhite = false,
                                    onFocused = onUserInteraction,
                                    onClick = onOpenDrawer
                                )
                            }
                            TvIptvControlButton(
                                icon = Icons.Outlined.HighQuality,
                                contentDescription = "Quality & Tracks",
                                solidWhite = false,
                                onFocused = onUserInteraction,
                                onClick = onOpenTracks
                            )
                        }
                    }
                }
            }
        }

        // 3. RIGHT-SIDE FROSTED GLASS CHANNEL DRAWER OVERLAY (matches Screenshot 1797259043854)
        AnimatedVisibility(
            visible = drawerVisible,
            enter = slideInHorizontally(initialOffsetX = { it / 2 }) + fadeIn(),
            exit = slideOutHorizontally(targetOffsetX = { it / 2 }) + fadeOut(),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxWidth(0.45f)
                .fillMaxHeight()
                .padding(top = 18.dp, bottom = 18.dp, end = 20.dp)
        ) {
            TvModalFocusScope(
                modifier = Modifier.fillMaxSize(),
                initialFocus = drawerFirstFocus,
                onDismissRequest = onCloseDrawer,
                useDialogWindow = false
            ) {
                val drawerShape = RoundedCornerShape(22.dp)
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(drawerShape)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0xEB1A1D26), Color(0xF210131A))
                            )
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.20f), drawerShape)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Drawer Header: Clock + Circular X Close button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.End
                    ) {
                        Text(
                            text = clockText,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White.copy(alpha = 0.90f)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        var closeFocused by remember { mutableStateOf(false) }
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .onFocusChanged { closeFocused = it.isFocused || it.hasFocus }
                                .tvFocusable(
                                    shape = CircleShape,
                                    focusedScale = 1.08f,
                                    focusedBorderColor = Color.White,
                                    unfocusedBorderColor = Color.White.copy(alpha = 0.22f),
                                    focusedBackground = Color.White,
                                    unfocusedBackground = Color.White.copy(alpha = 0.08f),
                                    onClick = onCloseDrawer
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Close Drawer",
                                tint = if (closeFocused) Color.Black else Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // Category Tabs Capsule + Search & Filter Icons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LazyRow(
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.06f))
                                .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            item(key = "tv_tab_fav") {
                                TvDrawerTabChip(
                                    label = "Favorites",
                                    selected = selectedTabKey == TV_DRAWER_FAV_KEY,
                                    onClick = { selectedTabKey = TV_DRAWER_FAV_KEY }
                                )
                            }
                            items(state.groups, key = { "tv_tab_${it.originalName}" }) { grp ->
                                TvDrawerTabChip(
                                    label = grp.displayName,
                                    selected = selectedTabKey == grp.originalName,
                                    onClick = { selectedTabKey = grp.originalName }
                                )
                            }
                        }

                        TvDrawerMiniIconButton(
                            icon = Icons.Outlined.Search,
                            contentDescription = "Search Channels",
                            active = drawerSearchOpen,
                            onClick = {
                                drawerSearchOpen = !drawerSearchOpen
                                if (!drawerSearchOpen) drawerSearchQuery = ""
                            }
                        )

                        TvDrawerMiniIconButton(
                            icon = Icons.Outlined.FilterList,
                            contentDescription = "Filter HD",
                            active = onlyHdFilter,
                            onClick = { onlyHdFilter = !onlyHdFilter }
                        )
                    }

                    // Optional Inline Drawer Search Bar
                    if (drawerSearchOpen) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White.copy(alpha = 0.08f))
                                .border(1.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(10.dp))
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            BasicTextField(
                                value = drawerSearchQuery,
                                onValueChange = { drawerSearchQuery = it },
                                singleLine = true,
                                textStyle = TextStyle(color = Color.White, fontSize = 13.sp),
                                cursorBrush = SolidColor(Color.White),
                                modifier = Modifier
                                    .weight(1f)
                                    .focusRequester(searchFocus),
                                decorationBox = { inner ->
                                    if (drawerSearchQuery.isEmpty()) {
                                        Text(
                                            text = "Filter channels...",
                                            color = Color.White.copy(alpha = 0.45f),
                                            fontSize = 13.sp
                                        )
                                    }
                                    inner()
                                }
                            )
                        }
                    }

                    // Channel Cards List
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(
                            items = drawerChannels.take(120),
                            key = { _, ch -> "tv_dr_${ch.id}" }
                        ) { idx, ch ->
                            val isActive = ch.id == activeChannel?.id
                            val guide = guideByChannelId[ch.id]
                            val programTitle = guide?.nowProgram?.title?.takeIf { it.isNotBlank() }
                                ?: "${ch.groupTitle} • Live Broadcast"
                            val epgProgress = guide?.nowProgram?.let { prog ->
                                val span = (prog.endTimeMs - prog.startTimeMs).coerceAtLeast(1L)
                                ((nowMs - prog.startTimeMs).toFloat() / span.toFloat()).coerceIn(0.08f, 0.95f)
                            } ?: 0.35f
                            val focusTarget = if (isActive || (activeChannel == null && idx == 0) ||
                                (drawerChannels.none { it.id == activeChannel?.id } && idx == 0)
                            ) {
                                drawerFirstFocus
                            } else {
                                null
                            }

                            TvDrawerChannelCard(
                                channel = ch,
                                programTitle = programTitle,
                                epgProgress = epgProgress,
                                isActive = isActive,
                                focusRequester = focusTarget,
                                onClick = { onSelectChannel(ch) }
                            )
                        }
                    }

                    // Bottom Remote Hints Bar
                    Text(
                        text = "Navigate   •   Select   •   Groups",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White.copy(alpha = 0.56f),
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                }
            }
        }
    }
}

@Composable
private fun TvIptvControlButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    solidWhite: Boolean,
    focusRequester: FocusRequester? = null,
    onFocused: () -> Unit,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val size = if (solidWhite) 46.dp else 40.dp
    Box(
        modifier = Modifier
            .size(size)
            .onFocusChanged {
                focused = it.isFocused || it.hasFocus
                if (focused) onFocused()
            }
            .tvFocusable(
                shape = CircleShape,
                focusedScale = 1.09f,
                focusedBorderColor = Color.White,
                unfocusedBorderColor = if (solidWhite) Color.White else Color.White.copy(alpha = 0.28f),
                focusedBorderWidth = 2.dp,
                unfocusedBorderWidth = 1.dp,
                focusedBackground = Color.White,
                unfocusedBackground = if (solidWhite) Color.White else Color.White.copy(alpha = 0.12f),
                focusRequester = focusRequester,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (focused || solidWhite) Color.Black else Color.White,
            modifier = Modifier.size(if (solidWhite) 24.dp else 20.dp)
        )
    }
}

@Composable
private fun TvDrawerTabChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .onFocusChanged { focused = it.isFocused || it.hasFocus }
            .tvFocusable(
                shape = CircleShape,
                focusedScale = 1.04f,
                focusedBorderColor = Color.White,
                unfocusedBorderColor = if (selected) Color.White.copy(alpha = 0.45f) else Color.Transparent,
                focusedBackground = Color.White,
                unfocusedBackground = if (selected) Color.White.copy(alpha = 0.18f) else Color.Transparent,
                onClick = onClick
            )
            .padding(horizontal = 12.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = if (selected || focused) FontWeight.Bold else FontWeight.Medium,
            color = when {
                focused -> Color.Black
                selected -> Color.White
                else -> Color.White.copy(alpha = 0.72f)
            },
            maxLines = 1
        )
    }
}

@Composable
private fun TvDrawerMiniIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    active: Boolean,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .size(32.dp)
            .onFocusChanged { focused = it.isFocused || it.hasFocus }
            .tvFocusable(
                shape = RoundedCornerShape(9.dp),
                focusedScale = 1.06f,
                focusedBorderColor = Color.White,
                unfocusedBorderColor = if (active) Color.White.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.16f),
                focusedBackground = Color.White,
                unfocusedBackground = if (active) Color.White.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.06f),
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (focused) Color.Black else Color.White,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun TvDrawerChannelCard(
    channel: IptvChannel,
    programTitle: String,
    epgProgress: Float,
    isActive: Boolean,
    focusRequester: FocusRequester?,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(14.dp)
    val highlighted = focused || isActive
    val pct = (epgProgress * 100f).roundToInt()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .onFocusChanged { focused = it.isFocused || it.hasFocus }
            .tvFocusable(
                shape = shape,
                focusedScale = 1.015f,
                focusedBorderColor = Color(0xFF93C5FD),
                unfocusedBorderColor = if (isActive) Color(0xFF93C5FD).copy(alpha = 0.65f) else Color.White.copy(alpha = 0.10f),
                focusedBorderWidth = 1.8.dp,
                unfocusedBorderWidth = 1.dp,
                focusedBackground = Color(0x3693C5FD),
                unfocusedBackground = if (isActive) Color(0x2460A5FA) else Color.White.copy(alpha = 0.05f),
                focusRequester = focusRequester,
                onClick = onClick
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = channel.number.toString(),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White.copy(alpha = if (highlighted) 0.94f else 0.64f),
                modifier = Modifier.width(38.dp)
            )

            // Channel Logo
            Box(
                modifier = Modifier
                    .width(44.dp)
                    .height(26.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(if (highlighted) Color.White else Color.White.copy(alpha = 0.10f))
                    .padding(horizontal = 3.dp, vertical = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                val logoReq = rememberLiveTvImageRequest(
                    url = channel.logoUrl,
                    headers = emptyMap(),
                    width = 100,
                    height = 60,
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
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (highlighted) Color.Black else Color.White,
                        maxLines = 1
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = channel.name,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (highlighted) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .background(Color(0xFFDC2626))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "LIVE • HD",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                        }
                    }
                }
                Text(
                    text = programTitle,
                    fontSize = 11.sp,
                    color = Color.White.copy(alpha = 0.66f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // EPG Progress Bar + %
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 96.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(3.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.16f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(epgProgress)
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(if (highlighted) Color.White else Color.White.copy(alpha = 0.56f))
                )
            }
            if (highlighted) {
                Text(
                    text = "$pct%",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White.copy(alpha = 0.78f)
                )
            }
        }
    }
}
