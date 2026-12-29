package com.hikari.app.ui.screens
import com.hikari.app.ui.components.RevealAxis
import com.hikari.app.ui.components.scrollReveal

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hikari.app.HikariApp
import com.hikari.app.i18n.tr
import com.hikari.app.ui.components.GlassCard
import com.hikari.app.ui.components.LocalHideHelp
import com.hikari.app.ui.components.SettingsPageHeader
import com.hikari.app.ui.navigation.LocalTaskbarInset
import com.hikari.app.tv.tvToggle
import kotlinx.coroutines.launch

@Composable
fun PlayerGesturesPage(app: HikariApp, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    val swipesFlow = remember { app.store.playerSwipesFlow() }
    val swipesOn by swipesFlow.collectAsState(initial = true)
    val slideSeekFlow = remember { app.store.playerSlideSeekFlow() }
    val slideSeekOn by slideSeekFlow.collectAsState(initial = true)
    val pinchZoomFlow = remember { app.store.playerPinchZoomFlow() }
    val pinchZoomOn by pinchZoomFlow.collectAsState(initial = false)
    val decoderModeFlow = remember { app.store.playerDecoderModeFlow() }
    val decoderMode by decoderModeFlow.collectAsState(initial = "auto")
    val engineFlow = remember { app.store.playerEngineFlow() }
    val engine by engineFlow.collectAsState(initial = "exo")
    val mpvPolicyFlow = remember { app.store.mpvFailPolicyFlow() }
    val mpvPolicy by mpvPolicyFlow.collectAsState(initial = "ask")
    // Page position held across visits (see ScrollKeeper).
    val listState = com.hikari.app.ui.components.keptListState("playerGestures")

    BackHandler { onBack() }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 16.dp,
            bottom = LocalTaskbarInset.current + 16.dp,
        ),
    ) {
        item {
            SettingsPageHeader(
                title = tr("Player gestures & decoder"),
                subtitle = tr("Swipes, zoom and the video decoder"),
                onBack = onBack,
            )
        }

        item(key = "gestures") {
            GlassCard(Modifier.fillMaxWidth().scrollReveal(RevealAxis.Vertical).padding(top = 12.dp)) {
                Column(Modifier.padding(14.dp)) {
                    Text(
                        tr("Gestures"),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.height(8.dp))
                    GestureSwitchRow(
                        title = tr("Brightness & volume swipes"),
                        desc = tr("Drag up or down on the video: the left half changes the brightness, the right half the volume. Off means the surface only plays."),
                        checked = swipesOn,
                        onChange = { on ->
                            scope.launch {
                                runCatching { app.store.setPlayerSwipes(on) }
                            }
                        },
                    )
                    Spacer(Modifier.height(10.dp))
                    GestureSwitchRow(
                        title = tr("Slide to seek"),
                        desc = tr("Drag left or right on the video to scrub the timeline, with the landing time previewed. Off means sideways drags do nothing."),
                        checked = slideSeekOn,
                        onChange = { on ->
                            scope.launch {
                                runCatching { app.store.setPlayerSlideSeek(on) }
                            }
                        },
                    )
                    Spacer(Modifier.height(10.dp))
                    GestureSwitchRow(
                        title = tr("Pinch to zoom"),
                        desc = tr("Pinch with two fingers on the video to zoom the picture, up to 4x. Off means pinches do nothing. The zoom resets when the server changes."),
                        checked = pinchZoomOn,
                        onChange = { on ->
                            scope.launch {
                                runCatching { app.store.setPlayerPinchZoom(on) }
                            }
                        },
                    )
                }
            }
        }

        item(key = "video") {
            GlassCard(Modifier.fillMaxWidth().scrollReveal(RevealAxis.Vertical).padding(top = 12.dp)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        tr("Video & Engine"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            tr("Video decoder"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        if (!LocalHideHelp.current) {
                            Text(
                                tr("Best uses hardware first and fixes itself when the picture stutters. Hardware only forbids software decoding; Software only prefers it."),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                Triple("auto", tr("Best (auto)"), tr("Hardware decode with automatic safe fallback")),
                                Triple("hw", tr("Hardware only"), tr("Force MediaCodec hardware decoding")),
                                Triple("sw", tr("Software only"), tr("CPU/FFmpeg decoding for tricky codecs")),
                            ).forEach { (mode, label, desc) ->
                                OptionRadioCard(
                                    title = label,
                                    subtitle = desc,
                                    selected = decoderMode == mode,
                                    onClick = {
                                        scope.launch { runCatching { app.store.setPlayerDecoderMode(mode) } }
                                    },
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            tr("Playback engine"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        if (!LocalHideHelp.current) {
                            Text(
                                tr("MPV decodes more smoothly and supports advanced subtitle rendering. Protected videos always use ExoPlayer."),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                Triple("exo", tr("ExoPlayer (default)"), tr("Native Android player with full DRM & DASH support")),
                                Triple("mpv", tr("MPV (smooth decoding)"), tr("FFmpeg + libass engine for anime, MKV & wide codecs")),
                            ).forEach { (mode, label, desc) ->
                                OptionRadioCard(
                                    title = label,
                                    subtitle = desc,
                                    selected = engine == mode,
                                    onClick = {
                                        scope.launch { runCatching { app.store.setPlayerEngine(mode) } }
                                    },
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            tr("If MPV fails"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        if (!LocalHideHelp.current) {
                            Text(
                                tr("What the player does when MPV cannot play a video."),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                Triple("ask", tr("Ask every time"), tr("Prompt to retry or switch to ExoPlayer")),
                                Triple("always_exo", tr("Always switch to ExoPlayer"), tr("Fall back to ExoPlayer automatically")),
                                Triple("mpv_first", tr("Try MPV first, then ExoPlayer"), tr("Retry MPV silently, then hand off to ExoPlayer")),
                            ).forEach { (policy, label, desc) ->
                                OptionRadioCard(
                                    title = label,
                                    subtitle = desc,
                                    selected = mpvPolicy == policy,
                                    onClick = {
                                        scope.launch { runCatching { app.store.setMpvFailPolicy(policy) } }
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }

        item(key = "footer") {
            Text(
                tr("Changes apply the next time the player opens."),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 20.dp),
            )
        }
    }
}

@Composable
private fun OptionRadioCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val primary = MaterialTheme.colorScheme.primary
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) primary.copy(alpha = 0.14f)
        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f),
        border = BorderStroke(
            width = if (selected) 1.4.dp else 1.dp,
            color = if (selected) primary.copy(alpha = 0.78f)
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(if (selected) primary else MaterialTheme.colorScheme.surface.copy(alpha = 0.25f))
                    .border(
                        width = if (selected) 0.dp else 1.5.dp,
                        color = if (selected) primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                        shape = CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (selected) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(13.dp),
                    )
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) primary else MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 15.sp,
                )
            }
            if (selected) {
                Surface(
                    shape = CircleShape,
                    color = primary.copy(alpha = 0.2f),
                ) {
                    Text(
                        text = tr("Active"),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = primary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun GestureSwitchRow(title: String, desc: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            if (!LocalHideHelp.current) {
            Text(
                desc,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            }
        }
        Spacer(Modifier.width(10.dp))
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            // See [Modifier.tvToggle].
            modifier = Modifier.tvToggle(checked) { onChange(it) },
        )
    }
}
