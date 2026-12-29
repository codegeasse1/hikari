package com.hikari.app.music

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.hikari.app.tv.tvSliderDpadEscape
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Surface
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.util.UnstableApi
import com.hikari.app.ui.components.hikariWobble

/** Full Settings tab beside Library, VxMusic-style rows. */
@OptIn(ExperimentalMaterial3Api::class)
@UnstableApi
@Composable
fun MusicSettingsTab(onMenu: () -> Unit) {
    val mCfg by com.hikari.app.customization.HikariCustomStore.config.collectAsState()
    val customOn = mCfg.musicUiTemplate != com.hikari.app.customization.MusicUiTemplate.CLASSIC
    val mSpec = musicThemeSpec(mCfg)
    Column(Modifier.fillMaxSize()) {
        if (customOn) {
            MusicTopBar(
                title = if (mSpec.mono) "SETTINGS // AUDIO" else "Settings",
                onMenu = onMenu,
            )
            if (mCfg.musicUiTemplate == com.hikari.app.customization.MusicUiTemplate.ARCH_GALLERY ||
                mCfg.musicUiTemplate == com.hikari.app.customization.MusicUiTemplate.OLED_FOCUS ||
                mCfg.musicUiTemplate == com.hikari.app.customization.MusicUiTemplate.CASSETTE_RETRO
            ) {
                HorizontalDivider(color = mSpec.border, thickness = 0.8.dp)
            }
        } else {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = { IconButton(onClick = onMenu) { Icon(Icons.Filled.Menu, contentDescription = "Providers") } },
            )
        }
        MusicSettingsContent()
    }
}

@UnstableApi
@Composable
fun MusicSettingsContent() {
    LazyColumn(Modifier.fillMaxSize().hikariWobble().padding(horizontal = 16.dp)) {
        item {
            VxSettingsInline()
            Spacer(Modifier.height(96.dp))
        }
    }
}

@UnstableApi
@Composable
fun VxSettingsInline() {
    val ctx = LocalContext.current
    var prefer by remember { mutableStateOf(VxQuality.preferLossless(ctx)) }
    var streamQ by remember { mutableStateOf(VxQuality.streamQuality(ctx)) }
    var dlQ by remember { mutableStateOf(VxQuality.downloadQuality(ctx)) }
    var studioRefine by remember { mutableStateOf(VxSettings.studioRefine(ctx)) }
    var refineProfile by remember { mutableStateOf(VxSettings.studioRefineProfile(ctx)) }
    var instantHiRes by remember { mutableStateOf(VxSettings.instantHiRes(ctx)) }
    var wavy by remember { mutableStateOf(VxSettings.wavy(ctx)) }
    var xfade by remember { mutableStateOf(VxSettings.crossfade(ctx)) }
    var xsecs by remember { mutableStateOf(VxSettings.xfadeSecs(ctx).toFloat()) }
    var lyricAnim by remember { mutableStateOf(VxSettings.lyricsAnim(ctx)) }
    var showLyricPick by remember { mutableStateOf(false) }
    var amoled by remember { mutableStateOf(VxSettings.amoled(ctx)) }
    var liquid by remember { mutableStateOf(VxSettings.liquidGlass(ctx)) }
    var dynC by remember { mutableStateOf(VxSettings.dynamicColor(ctx)) }
    var dynNp by remember { mutableStateOf(VxSettings.dynNowPlaying(ctx)) }
    var appFont by remember { mutableStateOf(VxSettings.appFont(ctx)) }
    var accent by remember { mutableStateOf(VxSettings.accent(ctx)) }
    var showStudioEq by remember { mutableStateOf(false) }
    val mCfg by com.hikari.app.customization.HikariCustomStore.config.collectAsState()
    val customOn = mCfg.musicUiTemplate != com.hikari.app.customization.MusicUiTemplate.CLASSIC
    val mSpec = musicThemeSpec(mCfg)
    val grpShape = RoundedCornerShape(
        if (!customOn) 16.dp
        else if (mCfg.musicUiTemplate == com.hikari.app.customization.MusicUiTemplate.CASSETTE_RETRO || mCfg.musicUiTemplate == com.hikari.app.customization.MusicUiTemplate.OLED_FOCUS) 4.dp
        else mCfg.musicRoundnessDp.coerceIn(8, 24).dp,
    )
    val grpMod: Modifier = if (!customOn) Modifier.fillMaxWidth()
    else if (mCfg.musicUiTemplate == com.hikari.app.customization.MusicUiTemplate.OLED_FOCUS) Modifier.fillMaxWidth()
    else Modifier.fillMaxWidth().padding(vertical = 6.dp).clip(grpShape).background(mSpec.surface).border(1.dp, mSpec.border, grpShape).padding(horizontal = 14.dp, vertical = 10.dp)
    val hdrColor = if (customOn) mSpec.accent else MaterialTheme.colorScheme.onSurface
    val subColor = if (customOn) mSpec.textPrimary else MaterialTheme.colorScheme.onSurface
    val ff = if (customOn && mSpec.mono) FontFamily.Monospace else FontFamily.Default
    Column(verticalArrangement = Arrangement.spacedBy(if (customOn) 6.dp else 0.dp)) {
        Column(grpMod) {
        Text(if (customOn && mSpec.mono) "01 // EXPERIMENTAL" else "Experimental", style = MaterialTheme.typography.labelLarge, color = hdrColor, fontWeight = FontWeight.Bold, fontFamily = ff)
        VxRow("Liquid Glass", "iOS-style translucent materials", liquid) {
            liquid = it; VxSettings.setLiquidGlass(ctx, it)
        }
        VxRow("Lyrics Animation", lyricAnim, null, true) { showLyricPick = true }
        VxRow("Music Equalizer", "10-band studio EQ, 8D spatial & presets", null, true) { showStudioEq = true }
        VxRow("Wavy Seekbar", "Multi-layer fluid wavy progress slider", wavy) { wavy = it; VxSettings.setWavy(ctx, it) }
        }
        Spacer(Modifier.height(if (customOn) 4.dp else 8.dp))
        Column(grpMod) {
        Text(if (customOn && mSpec.mono) "02 // AUDIO & STREAMING" else "Audio & Streaming", style = MaterialTheme.typography.labelLarge, color = hdrColor, fontWeight = FontWeight.Bold, fontFamily = ff)
        Text("Streaming", style = MaterialTheme.typography.bodyMedium, color = subColor, fontFamily = ff)
        VxQuality.STREAM_OPTIONS.forEach { q ->
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().clickable { streamQ = q; VxQuality.setStreamQuality(ctx, q) }.padding(vertical = 2.dp)) {
                RadioButton(selected = streamQ == q, onClick = { streamQ = q; VxQuality.setStreamQuality(ctx, q) })
                Spacer(Modifier.width(8.dp))
                Text(if (q == -1) "YouTube (Opus/AAC) • JioSaavn 320k fallback" else VxQuality.labelFor(q), color = subColor, fontFamily = ff)
            }
        }
        Text("Downloads", style = MaterialTheme.typography.bodyMedium, color = subColor, fontFamily = ff)
        VxQuality.DOWNLOAD_OPTIONS.forEach { q ->
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().clickable { dlQ = q; VxQuality.setDownloadQuality(ctx, q) }.padding(vertical = 2.dp)) {
                RadioButton(selected = dlQ == q, onClick = { dlQ = q; VxQuality.setDownloadQuality(ctx, q) })
                Spacer(Modifier.width(8.dp))
                Text(if (q == -1) "YouTube (Opus/AAC)" else VxQuality.labelFor(q), color = subColor, fontFamily = ff)
            }
        }
        VxRow("Studio Refine (Hi-Res Audio)", "On-device mastering DSP for clearer, wider sound (0 ms delay)", studioRefine) {
            studioRefine = it; VxSettings.setStudioRefine(ctx, it)
        }
        if (studioRefine) {
            Row(
                Modifier.fillMaxWidth().padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                VxSettings.REFINE_PROFILES.forEach { prof ->
                    val sel = refineProfile == prof
                    val pillShape = RoundedCornerShape(50)
                    Box(
                        Modifier
                            .clip(pillShape)
                            .background(
                                if (sel) (if (customOn) mSpec.accent else MaterialTheme.colorScheme.primary)
                                else (if (customOn) mSpec.surfaceAlt else MaterialTheme.colorScheme.surfaceVariant),
                            )
                            .border(
                                1.dp,
                                if (sel) (if (customOn) mSpec.accent else MaterialTheme.colorScheme.primary)
                                else (if (customOn) mSpec.border else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                                pillShape,
                            )
                            .clickable { refineProfile = prof; VxSettings.setStudioRefineProfile(ctx, prof) }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            prof,
                            fontSize = 12.sp,
                            fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                            color = if (sel) (if (customOn) mSpec.onAccent else MaterialTheme.colorScheme.onPrimary) else subColor,
                            fontFamily = ff,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
        VxRow("Instant-Start FLAC Upgrade", "Start YouTube instantly, then silently upgrade to verified full-length FLAC", instantHiRes) {
            instantHiRes = it; VxSettings.setInstantHiRes(ctx, it)
        }
        VxRow("Prefer lossless (FLAC)", "Falls back to YouTube/JioSaavn for remixes", prefer) { prefer = it; VxQuality.setPreferLossless(ctx, it) }
        VxRow("Crossfade", "Blend end of track into next (" + xsecs.toInt() + "s)", xfade) { xfade = it; VxSettings.setCrossfade(ctx, it) }
        if (xfade) {
            androidx.compose.material3.Slider(value = xsecs, onValueChange = { xsecs = it }, onValueChangeFinished = { VxSettings.setXfadeSecs(ctx, xsecs.toInt()) }, valueRange = 1f..12f, steps = 10, modifier = Modifier.fillMaxWidth().tvSliderDpadEscape())
        }
        }
        Spacer(Modifier.height(if (customOn) 4.dp else 8.dp))
        Column(grpMod) {
        Text(if (customOn && mSpec.mono) "03 // APPEARANCE" else "Appearance", style = MaterialTheme.typography.labelLarge, color = hdrColor, fontWeight = FontWeight.Bold, fontFamily = ff)
        VxRow("AMOLED Mode", "Pure black background", amoled) { amoled = it; VxSettings.setAmoled(ctx, it) }
        VxRow("Dynamic Color", "Use wallpaper colors", dynC) { dynC = it; VxSettings.setDynamicColor(ctx, it) }
        VxRow("Dynamic Now Playing", "Match player artwork", dynNp) { dynNp = it; VxSettings.setDynNowPlaying(ctx, it) }
        VxRow("Use Application Font", "Custom look across app", appFont) { appFont = it; VxSettings.setAppFont(ctx, it) }
        Text("Accent: " + accent, style = MaterialTheme.typography.bodyMedium, color = subColor, fontFamily = ff)
        VxSettings.ACCENTS.chunked(4).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { a ->
                    TextButton(onClick = { accent = a; VxSettings.setAccent(ctx, a) }) {
                        Text(if (a == accent) "• " + a else a, color = if (a == accent) hdrColor else subColor, fontFamily = ff)
                    }
                }
            }
        }
        Text(
            "Applies live: theme + accent + font change the whole app, player rows apply to the Now Playing screen.",
            style = MaterialTheme.typography.bodySmall,
            color = if (customOn) mSpec.textSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        }
    }
    if (showLyricPick) {
        AlertDialog(
            shape = if (com.hikari.app.ui.theme.isExpressiveUi()) androidx.compose.foundation.shape.RoundedCornerShape(28.dp) else androidx.compose.material3.AlertDialogDefaults.shape,
            containerColor = if (com.hikari.app.ui.theme.isExpressiveUi()) androidx.compose.material3.MaterialTheme.colorScheme.surfaceContainerLow else androidx.compose.material3.AlertDialogDefaults.containerColor,
            onDismissRequest = { showLyricPick = false },
            title = { Text("Lyrics Animation") },
            text = {
                Column {
                    VxSettings.LYRIC_ANIMS.forEach { a ->
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().clickable {
                            lyricAnim = a; VxSettings.setLyricsAnim(ctx, a); showLyricPick = false
                        }.padding(vertical = 4.dp)) {
                            RadioButton(selected = lyricAnim == a, onClick = {
                                lyricAnim = a; VxSettings.setLyricsAnim(ctx, a); showLyricPick = false
                            })
                            Spacer(Modifier.width(8.dp))
                            Text(a)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showLyricPick = false }) { Text("Close") } },
        )
    }
    // Full-screen bounded dialog: the EQ page has its own LazyColumn and
    // must never be measured inside the settings LazyColumn item
    // (infinite-height crash on open).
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
}

@Composable
private fun VxRow(title: String, subtitle: String, checked: Boolean, onCheck: (Boolean) -> Unit) {
    val mCfg by com.hikari.app.customization.HikariCustomStore.config.collectAsState()
    val customOn = mCfg.musicUiTemplate != com.hikari.app.customization.MusicUiTemplate.CLASSIC
    val mSpec = musicThemeSpec(mCfg)
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = if (customOn) mSpec.textPrimary else MaterialTheme.colorScheme.onSurface, fontFamily = if (customOn && mSpec.mono) FontFamily.Monospace else FontFamily.Default)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = if (customOn) mSpec.textSecondary else MaterialTheme.colorScheme.onSurfaceVariant)
        }
        androidx.compose.material3.Switch(checked = checked, onCheckedChange = onCheck)
    }
}

@Composable
private fun VxRow(title: String, subtitle: String, checked: Nothing?, arrow: Boolean, onOpen: () -> Unit) {
    val mCfg by com.hikari.app.customization.HikariCustomStore.config.collectAsState()
    val customOn = mCfg.musicUiTemplate != com.hikari.app.customization.MusicUiTemplate.CLASSIC
    val mSpec = musicThemeSpec(mCfg)
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().clickable(onClick = onOpen).padding(vertical = 8.dp)) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = if (customOn) mSpec.textPrimary else MaterialTheme.colorScheme.onSurface, fontFamily = if (customOn && mSpec.mono) FontFamily.Monospace else FontFamily.Default)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = if (customOn) mSpec.textSecondary else MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(">", color = if (customOn) mSpec.accent else MaterialTheme.colorScheme.onSurface)
    }
}
