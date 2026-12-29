package com.hikari.app.customization

import android.app.Activity
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Panorama
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import com.hikari.app.tv.tvSliderDpadEscape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.hikari.app.HikariApp
import com.hikari.app.data.ProviderType
import com.hikari.app.net.DohDns
import com.hikari.app.player.CustomEnhancePreset
import com.hikari.app.player.DefaultPlayback
import com.hikari.app.player.ElementStyle
import com.hikari.app.player.EnhancePreset
import com.hikari.app.player.PlayerButtonShape
import com.hikari.app.player.PlayerControl
import com.hikari.app.player.PlayerControlSlot
import com.hikari.app.player.PlayerControlsConfig
import com.hikari.app.player.PlayerElements
import com.hikari.app.player.PlayerSkins
import com.hikari.app.player.PlayerUiPresets
import com.hikari.app.player.PlayerUiStyle
import com.hikari.app.player.SubtitleFonts
import com.hikari.app.player.SubtitleStyle
import com.hikari.app.subtitles.SubtitleTranslatePrefs
import com.hikari.app.reader.ReaderBg
import com.hikari.app.reader.ReaderFit
import com.hikari.app.reader.ReaderMode
import com.hikari.app.reader.ReaderOrientation
import com.hikari.app.reader.ReaderSettings
import com.hikari.app.ui.AuraColors
import com.hikari.app.ui.HeaderPrefs
import com.hikari.app.ui.LoadingEffects
import com.hikari.app.ui.LoadingStyles
import com.hikari.app.ui.components.ChoiceItem
import com.hikari.app.ui.components.HeroStyles
import com.hikari.app.ui.components.MultiChoiceDialog
import com.hikari.app.ui.navigation.LocalTaskbarInset
import com.hikari.app.music.StudioEqualizerHostPage
import com.hikari.app.music.VxQuality
import com.hikari.app.music.VxSettings
import com.hikari.app.ui.screens.DetailHeroStyles
import com.hikari.app.ui.theme.HikariThemeMode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private enum class StudioTab(
    val key: String,
    val label: String,
    val subtitle: String,
    val icon: ImageVector,
) {
    HOME("home", "Home & Hero", "6 banners & size", Icons.Filled.ViewCarousel),
    DETAIL("detail", "Details Header", "5 headers & trailer", Icons.Filled.Panorama),
    TV("tv", "TV & Display", "3 TV layouts", Icons.Filled.Tv),
    EDITOR("editor", "UI Editor", "Drag canvas & builds", Icons.Filled.Tune),
    CHROMA("chroma", "Chroma & Glass", "Colors & OLED", Icons.Filled.Palette),
    DOCK("dock", "Navigation Dock", "Tabs & bar style", Icons.Filled.Dashboard),
    POSTERS("posters", "Posters", "Ratio, corners & glow", Icons.Filled.AutoAwesome),
    PLAYER("player", "Player", "Accent & gestures", Icons.Filled.PlayArrow),
    SUBTITLES("subtitles", "Subtitles", "Find, sync & captions", Icons.Filled.ClosedCaption),
    SERVER("server", "Server Pages", "7 UIs & orientation", Icons.Filled.Layers),
    SERVER_TIME("server_time", "Server Time", "Timeouts & MPV wait", Icons.Filled.Timer),
    MANGA("manga", "Manga UI", "Browse, catalog & detail", Icons.Filled.MenuBook),
    TELEGRAM("telegram", "Telegram UI", "6 channel & feed UIs", Icons.Filled.Send),
    MY_STUFF("mystuff", "My Stuff UI", "6 library & hub UIs", Icons.Filled.Favorite),
    UPCOMING("upcoming", "Upcoming UI", "7 layouts + classic", Icons.Filled.CalendarMonth),
    SEARCH("search", "Search UI", "6 result + 6 discovery", Icons.Filled.Search),
    SETTINGS("settings", "Settings UI", "6 layouts & controls", Icons.Filled.Settings),
    EXTENSIONS("extensions", "Extensions UI", "6 hub layouts", Icons.Filled.Extension),
    MUSIC("music", "Music UI", "10 full redesigns & audio", Icons.Filled.MusicNote),
    TRANSLATOR("translator", "Extension Translator", "ML Kit & Google", Icons.Filled.Translate),
    READER("reader", "Reading", "Manga & Novel", Icons.Filled.MenuBook),
    SYSTEM("system", "System & Net", "FPS, DoH & proxy", Icons.Filled.Public),
    VAULT("vault", "Icons & Backup", "13 icons & JSON", Icons.Filled.Apps),
}

private fun resolveInitialTab(key: String?): StudioTab = when (key?.lowercase()) {
    "layout", "home" -> StudioTab.HOME
    "detail", "stage" -> StudioTab.DETAIL
    "tv" -> StudioTab.TV
    "editor" -> StudioTab.EDITOR
    "chroma" -> StudioTab.CHROMA
    "dock" -> StudioTab.DOCK
    "posters" -> StudioTab.POSTERS
    "player" -> StudioTab.PLAYER
    "subtitles", "subs", "captions", "subtitle" -> StudioTab.SUBTITLES
    "search", "search_ui", "searchui" -> StudioTab.SEARCH
    "settings", "settings_ui", "settingsui" -> StudioTab.SETTINGS
    "extensions", "extensions_ui", "ext", "sources" -> StudioTab.EXTENSIONS
    "music", "music_ui", "musicui", "hikari_music" -> StudioTab.MUSIC
    "server", "servers" -> StudioTab.SERVER
    "server_time", "servertime", "timeout", "timeouts", "time" -> StudioTab.SERVER_TIME
    "manga" -> StudioTab.MANGA
    "telegram", "tg" -> StudioTab.TELEGRAM
    "mystuff", "my_stuff", "library" -> StudioTab.MY_STUFF
    "upcoming", "calendar", "schedule" -> StudioTab.UPCOMING
    "translator", "translate", "translation", "ext_translator" -> StudioTab.TRANSLATOR
    "reader" -> StudioTab.READER
    "system" -> StudioTab.SYSTEM
    "vault", "icons" -> StudioTab.VAULT
    else -> StudioTab.HOME
}

@Composable
fun HikariStudioHubScreen(
    nav: NavController,
    initialTab: String? = null,
) {
    val context = LocalContext.current
    HikariCustomStore.init(context)
    // Always edit savedConfig so toggling Studio Hub OFF doesn't wipe the user's choices.
    val cfg by HikariCustomStore.savedConfig.collectAsState()
    var activeTab by remember(initialTab) { mutableStateOf(resolveInitialTab(initialTab)) }

    val hubOn = cfg.studioHubEnabled
    val isExpr = com.hikari.app.ui.theme.isExpressiveUi()
    val isLightMode = com.hikari.app.ui.theme.LocalThemeMode.current.isLight
    val bgColor = if (hubOn && cfg.oledPitchBlack && !isLightMode && !isExpr) Color.Black else MaterialTheme.colorScheme.background
    val accent = MaterialTheme.colorScheme.primary

    Column(
        Modifier
            .fillMaxSize()
            .background(bgColor)
            .statusBarsPadding(),
    ) {
        // Top header bar
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = { nav.popBackStack() },
                modifier = Modifier.size(40.dp).background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f), CircleShape),
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Studio Hub", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    if (hubOn) "All customizations active · Normal & Premium UI"
                    else "Studio Hub OFF · Showing default Hikari",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (hubOn) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                )
            }
            IconButton(onClick = {
                HikariCustomStore.resetAll()
                com.hikari.app.HikariApp.fullscreenOffCached = false
                com.hikari.app.HikariApp.instance.appScope.launch {
                    runCatching { com.hikari.app.HikariApp.instance.store.setFullscreenOff(false) }
                }
                (context as? Activity)?.let {
                    applyRefreshRateHint(it, 0)
                    applyImmersiveFullscreen(it, true)
                }
                runCatching { DohDns.invalidate() }
                Toast.makeText(context, "All Studio Hub settings reset", Toast.LENGTH_SHORT).show()
            }) {
                Icon(Icons.Filled.Refresh, contentDescription = "Reset all")
            }
        }

        // Prominent Master ON / OFF Switch Card right at the top (adapts cleanly to Light & Expressive)
        val masterCardBg = if (isExpr || isLightMode) MaterialTheme.colorScheme.surfaceContainerLow else Color(0xFF050507)
        val masterBorder = if (isExpr) Color.Transparent else if (isLightMode) MaterialTheme.colorScheme.outlineVariant else if (hubOn) Color.White.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.08f)
        val masterIconBg = if (isExpr || isLightMode) {
            if (hubOn) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh
        } else {
            if (hubOn) Color(0xFF141418) else Color(0xFF0E0E11)
        }
        val masterIconTint = if (isExpr || isLightMode) {
            if (hubOn) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
        } else {
            if (hubOn) Color.White else Color(0xFF71717A)
        }
        val masterTitleColor = if (isExpr || isLightMode) {
            if (hubOn) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
        } else {
            if (hubOn) Color.White else Color(0xFFA1A1AA)
        }
        val masterSubColor = if (isExpr || isLightMode) MaterialTheme.colorScheme.onSurfaceVariant else Color(0xFF8E8E93)
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 4.dp)
                .clip(RoundedCornerShape(if (isExpr) 24.dp else 18.dp))
                .background(masterCardBg)
                .then(
                    if (isExpr) Modifier
                    else Modifier.border(width = 1.dp, color = masterBorder, shape = RoundedCornerShape(18.dp))
                )
                .clickable {
                    val next = !hubOn
                    HikariCustomStore.setStudioHubEnabled(next)
                    (context as? Activity)?.let { act ->
                        applyRefreshRateHint(act, if (next) cfg.preferredRefreshHz else 0)
                    }
                    runCatching { DohDns.invalidate() }
                    Toast.makeText(
                        context,
                        if (next) "Studio Hub ON — all customizations applied" else "Studio Hub OFF — restored default Hikari",
                        Toast.LENGTH_SHORT,
                    ).show()
                }
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(masterIconBg)
                    .then(
                        if (isExpr || isLightMode) Modifier
                        else Modifier.border(
                            1.dp,
                            if (hubOn) Color.White.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.08f),
                            RoundedCornerShape(12.dp),
                        )
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Filled.Tune,
                    contentDescription = null,
                    tint = masterIconTint,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    if (hubOn) "Studio Hub Enabled" else "Studio Hub Disabled",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = masterTitleColor,
                )
                Text(
                    if (hubOn) "Tap to temporarily revert to stock Hikari"
                    else "All saved settings are kept — toggle ON to re-apply",
                    fontSize = 11.sp,
                    color = masterSubColor,
                    maxLines = 2,
                )
            }
            Spacer(Modifier.width(8.dp))
            Switch(
                checked = hubOn,
                onCheckedChange = { next ->
                    HikariCustomStore.setStudioHubEnabled(next)
                    (context as? Activity)?.let { act ->
                        applyRefreshRateHint(act, if (next) cfg.preferredRefreshHz else 0)
                    }
                    runCatching { DohDns.invalidate() }
                },
                colors = if (isExpr || isLightMode) {
                    androidx.compose.material3.SwitchDefaults.colors(
                        checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                        checkedTrackColor = MaterialTheme.colorScheme.primary,
                        checkedBorderColor = MaterialTheme.colorScheme.primary,
                        uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                        uncheckedTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        uncheckedBorderColor = MaterialTheme.colorScheme.outline,
                    )
                } else {
                    androidx.compose.material3.SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = Color(0xFF27272A),
                        checkedBorderColor = Color.White.copy(alpha = 0.28f),
                        uncheckedThumbColor = Color(0xFF71717A),
                        uncheckedTrackColor = Color(0xFF111114),
                        uncheckedBorderColor = Color.White.copy(alpha = 0.12f),
                    )
                },
            )
        }

        // Real Horizontal Folder Cards Bar (easy to discover & navigate)
        LazyRow(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 6.dp),
            contentPadding = PaddingValues(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(StudioTab.entries, key = { it.key }) { tab ->
                val selected = tab == activeTab
                Column(
                    Modifier
                        .width(136.dp)
                        .clip(RoundedCornerShape(if (isExpr) 20.dp else 16.dp))
                        .background(
                            when {
                                selected && isExpr -> MaterialTheme.colorScheme.primaryContainer
                                selected -> accent.copy(alpha = 0.22f)
                                isExpr -> MaterialTheme.colorScheme.surfaceContainerLow
                                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            },
                        )
                        .then(
                            if (isExpr && !selected) Modifier
                            else Modifier.border(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) accent else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(if (isExpr) 20.dp else 16.dp),
                            )
                        )
                        .clickable { activeTab = tab }
                        .padding(horizontal = 10.dp, vertical = 9.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (selected) accent else MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                tab.icon,
                                contentDescription = null,
                                tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                        if (selected) {
                            Box(Modifier.size(7.dp).clip(CircleShape).background(accent))
                        }
                    }
                    Text(
                        tab.label,
                        fontSize = 12.sp,
                        lineHeight = 14.5.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                        color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f),
                        maxLines = 2,
                    )
                    Text(
                        tab.subtitle,
                        fontSize = 10.sp,
                        lineHeight = 12.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                    )
                }
            }
        }

        // Folder body (slightly dimmed when master switch is OFF, still editable!)
        LazyColumn(
            modifier = Modifier.fillMaxSize().alpha(if (hubOn) 1f else 0.72f),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 6.dp, bottom = LocalTaskbarInset.current + 36.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (activeTab) {
                StudioTab.HOME -> item { HomeAndHeroSection(cfg) }
                StudioTab.DETAIL -> item { DetailsHeaderSection(cfg) }
                StudioTab.TV -> item { TvAndDisplaySection(cfg) }
                StudioTab.EDITOR -> item { UiEditorCanvasSection(cfg) }
                StudioTab.CHROMA -> item { ChromaBackdropSection(cfg) }
                StudioTab.DOCK -> item { DockAndMotionSection(cfg) }
                StudioTab.POSTERS -> item { PosterShowcaseSection(cfg) }
                StudioTab.PLAYER -> item { PlayerSection(cfg) }
                StudioTab.SUBTITLES -> item { SubtitlesUiSection(cfg) }
                StudioTab.SERVER -> item { ServerPagesSection(cfg) }
                StudioTab.SERVER_TIME -> item { ServerTimeSection() }
                StudioTab.MANGA -> item { MangaUiSection(cfg) }
                StudioTab.TELEGRAM -> item { TelegramUiSection(cfg) }
                StudioTab.MY_STUFF -> item { MyStuffUiSection(cfg) }
                StudioTab.UPCOMING -> item { UpcomingUiSection(cfg) }
                StudioTab.SEARCH -> item { SearchUiSection(cfg) }
                StudioTab.SETTINGS -> item { SettingsUiSection(cfg) }
                StudioTab.EXTENSIONS -> item { ExtensionsUiSection(cfg) }
                StudioTab.MUSIC -> item { MusicUiSection(cfg) }
                StudioTab.TRANSLATOR -> item { ExtensionTranslatorSection() }
                StudioTab.READER -> item { ReadingStudioSection(cfg) }
                StudioTab.SYSTEM -> item { SystemAndNetSection(cfg) }
                StudioTab.VAULT -> item { IconsAndSnapshotsSection(cfg) }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 1. Home & Hero (ALL 6 native Featured banners + size + height + toggles!)
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun HomeAndHeroSection(cfg: HikariCustomConfig) {
    val context = LocalContext.current
    val app = context.applicationContext as? HikariApp
    val scope = rememberCoroutineScope()
    val accent = MaterialTheme.colorScheme.primary

    val heroStyleFlow = remember(app) { app?.store?.heroStyleFlow() }
    val nativeHeroStyle by (heroStyleFlow?.collectAsState(initial = HeroStyles.CAROUSEL) ?: remember { mutableStateOf(HeroStyles.CAROUSEL) })
    val heroScaleFlow = remember(app) { app?.store?.heroScaleFlow() }
    val nativeHeroScale by (heroScaleFlow?.collectAsState(initial = 100) ?: remember { mutableStateOf(100) })
    val overviewFlow = remember(app) { app?.store?.heroOverviewFlow() }
    val showOverview by (overviewFlow?.collectAsState(initial = true) ?: remember { mutableStateOf(true) })
    val ratingFlow = remember(app) { app?.store?.heroRatingFlow() }
    val showRating by (ratingFlow?.collectAsState(initial = true) ?: remember { mutableStateOf(true) })
    val metaFlow = remember(app) { app?.store?.heroMetaFlow() }

    SectionCard("Home Screen Layout", "Choose a complete full-page Home screen layout") {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            HomeUiTemplate.entries.chunked(2).forEach { pair ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEach { tpl ->
                        val sel = cfg.homeUiTemplate == tpl
                        val hi = if (sel) accent else Color.White.copy(alpha = 0.28f)
                        PreviewOptionCard(
                            title = tpl.label,
                            subtitle = tpl.subtitle,
                            selected = sel,
                            modifier = Modifier.weight(1f),
                            preview = {
                                Box(
                                    Modifier.fillMaxWidth().height(64.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFF0C1016))
                                        .border(1.dp, hi.copy(alpha = 0.42f), RoundedCornerShape(8.dp))
                                        .padding(6.dp),
                                ) {
                                    when (tpl) {
                                        HomeUiTemplate.CLASSIC -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Box(Modifier.fillMaxWidth().height(24.dp).clip(RoundedCornerShape(4.dp)).background(Brush.verticalGradient(listOf(hi.copy(alpha = 0.55f), hi.copy(alpha = 0.14f)))))
                                            Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                repeat(4) { Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(3.dp)).background(hi.copy(alpha = 0.26f))) }
                                            }
                                        }
                                        HomeUiTemplate.MAGAZINE_FEED -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Box(Modifier.fillMaxWidth().height(22.dp).clip(RoundedCornerShape(4.dp)).background(hi.copy(alpha = 0.55f)))
                                            Box(Modifier.width(58.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(hi.copy(alpha = 0.7f)))
                                            Box(Modifier.fillMaxWidth().height(16.dp).clip(RoundedCornerShape(4.dp)).background(hi.copy(alpha = 0.24f)))
                                        }
                                        HomeUiTemplate.CINEMA_WALL -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            repeat(2) {
                                                Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                    repeat(3) { Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(3.dp)).background(hi.copy(alpha = if (it == 1) 0.48f else 0.26f))) }
                                                }
                                            }
                                        }
                                        HomeUiTemplate.STREAMING_HUB -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                repeat(3) { Box(Modifier.width(22.dp).height(7.dp).clip(RoundedCornerShape(50)).background(hi.copy(alpha = if (it == 0) 0.85f else 0.25f))) }
                                            }
                                            Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.Bottom) {
                                                repeat(3) { i ->
                                                    Row(Modifier.weight(1f).fillMaxHeight(), verticalAlignment = Alignment.Bottom) {
                                                        Text("${i + 1}", fontSize = 16.sp, fontWeight = FontWeight.Black, color = hi)
                                                        Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(3.dp)).background(hi.copy(alpha = 0.30f)))
                                                    }
                                                }
                                            }
                                        }
                                        HomeUiTemplate.SPOTLIGHT_DECK -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Row(Modifier.fillMaxWidth().height(28.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                                Box(Modifier.width(20.dp).fillMaxHeight().clip(RoundedCornerShape(3.dp)).background(hi.copy(alpha = 0.65f)))
                                                Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.SpaceBetween) {
                                                    Box(Modifier.fillMaxWidth(0.85f).height(5.dp).clip(RoundedCornerShape(2.dp)).background(hi.copy(alpha = 0.55f)))
                                                    Box(Modifier.fillMaxWidth(0.6f).height(4.dp).clip(RoundedCornerShape(2.dp)).background(hi.copy(alpha = 0.25f)))
                                                    Box(Modifier.width(28.dp).height(8.dp).clip(RoundedCornerShape(50)).background(hi))
                                                }
                                            }
                                            Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                repeat(4) { Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(3.dp)).background(hi.copy(alpha = 0.22f))) }
                                            }
                                        }
                                        HomeUiTemplate.MINIMAL_INDEX -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            repeat(3) {
                                                Row(Modifier.fillMaxWidth().weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    Box(Modifier.size(16.dp, 12.dp).clip(RoundedCornerShape(2.dp)).background(hi.copy(alpha = 0.45f)))
                                                    Box(Modifier.weight(1f).height(4.dp).clip(RoundedCornerShape(2.dp)).background(hi.copy(alpha = 0.30f)))
                                                }
                                            }
                                        }
                                        HomeUiTemplate.BENTO_GRID -> Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Box(Modifier.weight(1.6f).fillMaxHeight().clip(RoundedCornerShape(5.dp)).background(hi.copy(alpha = 0.55f)))
                                            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(4.dp)).background(hi.copy(alpha = 0.34f)))
                                                Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    repeat(2) { Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(4.dp)).background(hi.copy(alpha = 0.24f))) }
                                                }
                                            }
                                        }
                                        HomeUiTemplate.REEL_SCROLL -> Box(Modifier.fillMaxSize().clip(RoundedCornerShape(6.dp)).background(hi.copy(alpha = 0.42f))) {
                                            Column(Modifier.align(Alignment.BottomStart).padding(5.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                Box(Modifier.width(42.dp).height(5.dp).clip(RoundedCornerShape(2.dp)).background(hi))
                                                Box(Modifier.width(28.dp).height(3.dp).clip(RoundedCornerShape(2.dp)).background(hi.copy(alpha = 0.55f)))
                                            }
                                            Box(Modifier.align(Alignment.TopEnd).padding(4.dp).size(14.dp).clip(CircleShape).background(hi.copy(alpha = 0.8f)))
                                        }
                                        HomeUiTemplate.CHANNEL_GUIDE -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Row(Modifier.fillMaxWidth().height(9.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                Box(Modifier.width(14.dp).fillMaxHeight().background(hi.copy(alpha = 0.55f)))
                                                repeat(3) { Box(Modifier.weight(1f).fillMaxHeight().background(hi.copy(alpha = 0.28f))) }
                                            }
                                            repeat(2) {
                                                Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                    Box(Modifier.width(14.dp).fillMaxHeight().background(hi.copy(alpha = 0.45f)))
                                                    repeat(3) { Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(2.dp)).background(hi.copy(alpha = 0.26f))) }
                                                }
                                            }
                                        }
                                        HomeUiTemplate.CARD_STACK -> Box(Modifier.fillMaxSize()) {
                                            Box(Modifier.align(Alignment.CenterStart).offset(x = 28.dp, y = 5.dp).fillMaxWidth(0.62f).fillMaxHeight(0.76f).clip(RoundedCornerShape(6.dp)).background(hi.copy(alpha = 0.22f)))
                                            Box(Modifier.align(Alignment.CenterStart).offset(x = 14.dp, y = 2.dp).fillMaxWidth(0.62f).fillMaxHeight(0.84f).clip(RoundedCornerShape(6.dp)).background(hi.copy(alpha = 0.38f)))
                                            Box(Modifier.align(Alignment.CenterStart).fillMaxWidth(0.62f).fillMaxHeight(0.92f).clip(RoundedCornerShape(6.dp)).background(hi.copy(alpha = 0.62f)))
                                            Column(Modifier.align(Alignment.CenterEnd).padding(end = 4.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                repeat(3) { Box(Modifier.size(6.dp).clip(CircleShape).background(hi.copy(alpha = if (it == 0) 0.9f else 0.3f))) }
                                            }
                                        }
                                        HomeUiTemplate.SPLIT_TICKER -> Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Column(Modifier.width(22.dp).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                repeat(3) { Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(3.dp)).background(hi.copy(alpha = if (it == 0) 0.75f else 0.26f))) }
                                            }
                                            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                repeat(2) {
                                                    Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                        repeat(3) { Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(3.dp)).background(hi.copy(alpha = 0.34f))) }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            },
                        ) {
                            HikariCustomStore.update { it.copy(homeUiTemplate = tpl) }
                        }
                    }
                }
            }
        }
    }

    Spacer(Modifier.height(14.dp))
    val showMeta by (metaFlow?.collectAsState(initial = true) ?: remember { mutableStateOf(true) })
    var headerHeightPct by remember { mutableStateOf(HeaderPrefs.heightPercent.toFloat()) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        StudioCard("Featured Banner (All 6 Styles)", "Synced live with Settings → App Layout → Featured banner") {
            HeroStyles.ALL.forEach { key ->
                val selected = cfg.homeStyle == HomeInterfaceStyle.DEFAULT &&
                    cfg.carouselPreset == CarouselStylePreset.AIR_PARALLAX &&
                    nativeHeroStyle == key
                StudioRadioCard(
                    title = HeroStyles.label(key),
                    subtitle = HeroStyles.description(key),
                    selected = selected,
                    preview = { NativeHeroMiniPreview(key, accent, selected) },
                ) {
                    HikariCustomStore.update {
                        it.copy(
                            homeStyle = HomeInterfaceStyle.DEFAULT,
                            carouselPreset = CarouselStylePreset.AIR_PARALLAX,
                        )
                    }
                    if (app != null) scope.launch { runCatching { app.store.setHeroStyle(key) } }
                }
            }
        }

        StudioCard("Header Size, Height & Info Toggles", "All native Featured banner controls") {
            StudioSliderRow("Header Size", "${nativeHeroScale}%", nativeHeroScale.toFloat(), 50f..150f) { v ->
                val pct = v.roundToInt().coerceIn(50, 150)
                if (app != null) scope.launch { runCatching { app.store.setHeroScale(pct) } }
            }
            StudioSliderRow("Header Height (Image Only)", "${headerHeightPct.roundToInt()}%", headerHeightPct, 50f..150f) { v ->
                val pct = v.roundToInt().coerceIn(50, 150)
                headerHeightPct = pct.toFloat()
                HeaderPrefs.setHeightPercent(pct)
            }
            StudioSliderRow("Studio Hero Height (dp)", "${cfg.heroHeaderHeightDp} dp", cfg.heroHeaderHeightDp.toFloat(), 340f..680f) { v ->
                HikariCustomStore.update { it.copy(heroHeaderHeightDp = v.roundToInt()) }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Compact" to 380, "Standard" to 460, "Large" to 540, "Cinema" to 620).forEach { (lbl, dp) ->
                    StudioChip(lbl, cfg.heroHeaderHeightDp == dp, Modifier.weight(1f)) {
                        HikariCustomStore.update { it.copy(heroHeaderHeightDp = dp) }
                    }
                }
            }
            StudioToggleRow("Plot line", "A two-line summary under the title", showOverview) { on ->
                if (app != null) scope.launch { runCatching { app.store.setHeroOverview(on) } }
            }
            StudioToggleRow("Score badge", "The rating chip on the artwork", showRating) { on ->
                if (app != null) scope.launch { runCatching { app.store.setHeroRating(on) } }
                HikariCustomStore.update { it.copy(showRatingBadge = on) }
            }
            StudioToggleRow("Metadata", "Year, runtime, seasons and genres", showMeta) { on ->
                if (app != null) scope.launch { runCatching { app.store.setHeroMeta(on) } }
            }
            StudioToggleRow("Show Watchlist on Home", "Continue Watching & watchlist row at top of Home", cfg.showWatchlistOnHome) { v ->
                HikariCustomStore.update { it.copy(showWatchlistOnHome = v) }
            }
            StudioToggleRow("Fullscreen Hero Backdrop", "Expand hero edge-to-edge on Home & TV", cfg.fullscreenHeroBackdrop) { v ->
                HikariCustomStore.update { it.copy(fullscreenHeroBackdrop = v) }
            }
            StudioToggleRow("Highlight Hero Banner", "Boost featured banner size by +8%", cfg.highlightedCarousel) { v ->
                HikariCustomStore.update { it.copy(highlightedCarousel = v) }
            }
        }

        StudioCard("Studio Home Interface Overrides", "Extra preset looks on top of Normal & Premium UI") {
            HomeInterfaceStyle.entries.forEach { style ->
                StudioRadioCard(
                    title = style.label,
                    subtitle = style.subtitle,
                    selected = cfg.homeStyle == style,
                    preview = { HomeStyleMiniPreview(style, accent, cfg.homeStyle == style) },
                ) {
                    HikariCustomStore.update { it.copy(homeStyle = style) }
                }
            }
            Text("Continue Watching Count", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ResumeCardPreset.entries.forEach { p ->
                    val sel = cfg.resumeShelfStyle == p
                    val dots = when (p) {
                        ResumeCardPreset.CLASSIC_STRIP -> 6
                        ResumeCardPreset.WIDE_GLASS -> 5
                        ResumeCardPreset.CINEMA_CARD -> 4
                        ResumeCardPreset.COMPACT_CHIP -> 3
                    }
                    StudioPreviewChoiceTile(
                        title = p.label,
                        subtitle = "",
                        selected = sel,
                        modifier = Modifier.width(86.dp),
                        preview = {
                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                repeat(dots) {
                                    Box(Modifier.size(width = 8.dp, height = 12.dp).clip(RoundedCornerShape(2.dp)).background((if (sel) accent else Color.White).copy(alpha = 0.45f)))
                                }
                            }
                        },
                    ) { HikariCustomStore.update { it.copy(resumeShelfStyle = p) } }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 2. Details Header (ALL 5 native styles + logo + logo size + trailer + tabs!)
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun DetailsHeaderSection(cfg: HikariCustomConfig) {
    val context = LocalContext.current
    val app = context.applicationContext as? HikariApp
    val scope = rememberCoroutineScope()
    val accent = MaterialTheme.colorScheme.primary
    val tabsHidden = "TABS" in cfg.hiddenDetailSections

    val logoOnFlow = remember(app) { app?.store?.detailLogoEnabledFlow() }
    val logoOn by (logoOnFlow?.collectAsState(initial = true) ?: remember { mutableStateOf(true) })
    val logoSizeFlow = remember(app) { app?.store?.detailLogoSizeFlow() }
    val logoSize by (logoSizeFlow?.collectAsState(initial = 100) ?: remember { mutableStateOf(100) })

    SectionCard("Detail Screen Layout", "Choose a complete full-page Detail screen layout") {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            DetailUiTemplate.entries.chunked(2).forEach { pair ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEach { tpl ->
                        val sel = cfg.detailUiTemplate == tpl
                        val hi = if (sel) accent else Color.White.copy(alpha = 0.28f)
                        PreviewOptionCard(
                            title = tpl.label,
                            subtitle = tpl.subtitle,
                            selected = sel,
                            modifier = Modifier.weight(1f),
                            preview = {
                                Box(
                                    Modifier.fillMaxWidth().height(64.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFF0C1016))
                                        .border(1.dp, hi.copy(alpha = 0.42f), RoundedCornerShape(8.dp))
                                        .padding(6.dp),
                                ) {
                                    when (tpl) {
                                        DetailUiTemplate.CLASSIC -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Box(Modifier.fillMaxWidth().height(24.dp).clip(RoundedCornerShape(4.dp)).background(hi.copy(alpha = 0.38f)))
                                            Box(Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(50)).background(hi.copy(alpha = 0.7f)))
                                            Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                repeat(3) { Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(3.dp)).background(hi.copy(alpha = 0.22f))) }
                                            }
                                        }
                                        DetailUiTemplate.CINEMA_THEATER -> Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Box(Modifier.fillMaxWidth().height(32.dp).clip(RoundedCornerShape(4.dp)).background(Brush.verticalGradient(listOf(hi.copy(alpha = 0.55f), Color.Transparent))))
                                            Box(Modifier.width(44.dp).height(5.dp).clip(RoundedCornerShape(2.dp)).background(hi.copy(alpha = 0.75f)))
                                            Box(Modifier.fillMaxWidth(0.9f).height(11.dp).clip(RoundedCornerShape(50)).background(hi))
                                        }
                                        DetailUiTemplate.POSTER_SPLIT -> Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Box(Modifier.width(26.dp).fillMaxHeight().clip(RoundedCornerShape(5.dp)).background(hi.copy(alpha = 0.6f)))
                                            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Box(Modifier.fillMaxWidth(0.9f).height(7.dp).clip(RoundedCornerShape(2.dp)).background(hi.copy(alpha = 0.7f)))
                                                Box(Modifier.fillMaxWidth(0.65f).height(5.dp).clip(RoundedCornerShape(2.dp)).background(hi.copy(alpha = 0.28f)))
                                                Spacer(Modifier.weight(1f))
                                                Box(Modifier.fillMaxWidth().height(12.dp).clip(RoundedCornerShape(50)).background(hi))
                                            }
                                        }
                                        DetailUiTemplate.EDITORIAL_DOSSIER -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Box(Modifier.width(52.dp).height(8.dp).clip(RoundedCornerShape(2.dp)).background(hi.copy(alpha = 0.75f)))
                                            Box(Modifier.fillMaxWidth().height(1.dp).background(hi.copy(alpha = 0.35f)))
                                            Row(Modifier.fillMaxWidth().height(14.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                repeat(3) { Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(3.dp)).background(hi.copy(alpha = 0.24f))) }
                                            }
                                            Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(4.dp)).background(hi.copy(alpha = 0.20f)))
                                        }
                                        DetailUiTemplate.GLASS_SHEET -> Box(Modifier.fillMaxSize()) {
                                            Box(Modifier.fillMaxWidth().height(34.dp).clip(RoundedCornerShape(4.dp)).background(hi.copy(alpha = 0.38f)))
                                            Column(
                                                Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(34.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(Color(0xFF1A202B))
                                                    .border(1.dp, hi.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                                                    .padding(4.dp),
                                                verticalArrangement = Arrangement.spacedBy(3.dp),
                                            ) {
                                                Box(Modifier.fillMaxWidth(0.6f).height(5.dp).clip(RoundedCornerShape(2.dp)).background(hi.copy(alpha = 0.7f)))
                                                Box(Modifier.fillMaxWidth().height(9.dp).clip(RoundedCornerShape(50)).background(hi))
                                            }
                                        }
                                        DetailUiTemplate.COMPACT_STUDIO -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Row(Modifier.fillMaxWidth().height(16.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                                Box(Modifier.size(16.dp).clip(RoundedCornerShape(3.dp)).background(hi.copy(alpha = 0.65f)))
                                                Box(Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(2.dp)).background(hi.copy(alpha = 0.4f)))
                                                Box(Modifier.size(24.dp, 12.dp).clip(RoundedCornerShape(50)).background(hi))
                                            }
                                            repeat(3) { Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(3.dp)).background(hi.copy(alpha = 0.24f))) }
                                        }
                                    }
                                }
                            },
                        ) {
                            HikariCustomStore.update { it.copy(detailUiTemplate = tpl) }
                        }
                    }
                }
            }
        }
    }

    Spacer(Modifier.height(14.dp))

    SectionCard("Backdrop Style Override", "Override the selected layout's backdrop (uses real TMDB art)") {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            DetailBackdropMode.entries.forEach { mode ->
                val sel = cfg.detailBackdropMode == mode
                StudioRadioCard(
                    title = mode.label,
                    subtitle = mode.subtitle,
                    selected = sel,
                    preview = {
                        DetailHeaderNativeMiniPreview(
                            key = when (mode) {
                                DetailBackdropMode.TEMPLATE_DEFAULT -> DetailHeroStyles.WIDE
                                DetailBackdropMode.WIDE -> DetailHeroStyles.WIDE
                                DetailBackdropMode.SIDE -> DetailHeroStyles.SIDE
                                DetailBackdropMode.TALL -> DetailHeroStyles.TALL
                                DetailBackdropMode.POSTER -> DetailHeroStyles.POSTER
                                DetailBackdropMode.PLAIN -> DetailHeroStyles.PLAIN
                            },
                            accent = accent,
                            selected = sel,
                        )
                    },
                ) {
                    HikariCustomStore.update { it.copy(detailBackdropMode = mode) }
                    if (mode != DetailBackdropMode.TEMPLATE_DEFAULT) {
                        val mapped = when (mode) {
                            DetailBackdropMode.WIDE -> DetailHeroStyles.WIDE
                            DetailBackdropMode.SIDE -> DetailHeroStyles.SIDE
                            DetailBackdropMode.TALL -> DetailHeroStyles.TALL
                            DetailBackdropMode.POSTER -> DetailHeroStyles.POSTER
                            DetailBackdropMode.PLAIN -> DetailHeroStyles.PLAIN
                            else -> DetailHeroStyles.WIDE
                        }
                        scope.launch { app?.store?.setDetailHeroStyle(mapped) }
                    }
                }
            }
        }
    }

    Spacer(Modifier.height(14.dp))

    SectionCard("Rating Pill UI", "Choose how IMDb, RT, Metacritic, Letterboxd, AniList & TMDB ratings appear across all Detail layouts") {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            RatingUiPreset.entries.chunked(2).forEach { pair ->
                Row(
                    Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    pair.forEach { preset ->
                        val sel = cfg.detailRatingUiPreset == preset
                        val hi = if (sel) accent else Color.White.copy(alpha = 0.28f)
                        PreviewOptionCard(
                            title = preset.label,
                            subtitle = preset.subtitle,
                            selected = sel,
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            preview = {
                                RatingUiPresetPreview(preset = preset, accent = hi, selected = sel)
                            },
                        ) {
                            HikariCustomStore.update { it.copy(detailRatingUiPreset = preset) }
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }

    Spacer(Modifier.height(14.dp))

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        StudioCard("Title Artwork & Backdrop Trailer", "Every native Details header control + trailer video") {
            StudioToggleRow(
                "Title artwork",
                if (logoOn) "Show the title logo over the header & pinned bar" else "Show the title as plain text",
                logoOn,
            ) { on ->
                if (app != null) scope.launch { runCatching { app.store.setDetailLogoEnabled(on) } }
            }
            if (logoOn) {
                StudioSliderRow("Title logo size", "${logoSize}%", logoSize.toFloat(), 50f..160f) { v ->
                    val pct = v.roundToInt().coerceIn(50, 160)
                    if (app != null) scope.launch { runCatching { app.store.setDetailLogoSize(pct) } }
                }
            }

            // Live Backdrop Trailer vs Static Image preview
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(82.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        if (cfg.detailBackdropPlayTrailer) {
                            Brush.linearGradient(listOf(Color(0xFF1A1026), accent.copy(alpha = 0.4f), Color(0xFF06070B)))
                        } else {
                            Brush.verticalGradient(listOf(accent.copy(alpha = 0.28f * (cfg.detailBackdropBrightness / 100f)), Color(0xFF0B0E16)))
                        },
                    )
                    .border(1.dp, (if (cfg.detailBackdropPlayTrailer) accent else Color.White).copy(alpha = 0.28f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center,
            ) {
                if (cfg.detailBackdropPlayTrailer) {
                    Row(
                        Modifier.clip(RoundedCornerShape(50)).background(Color.Black.copy(alpha = 0.55f)).padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Filled.PlayArrow, null, tint = accent, modifier = Modifier.size(18.dp))
                        Text("Trailer Playing in Backdrop (Muted Loop)", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                    Text(
                        "Muted · Tap for Sound",
                        fontSize = 9.sp,
                        color = Color.White,
                        modifier = Modifier.align(Alignment.TopEnd).padding(8.dp).background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(50)).padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                } else {
                    Text(
                        "Static Backdrop Image (${cfg.detailBackdropBrightness}% Brightness)",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White.copy(alpha = 0.85f),
                    )
                }
            }

            StudioToggleRow(
                "Detail Backdrop Play Trailer",
                "Play muted looping YouTube trailer in hero backdrop when available (OFF = static image)",
                cfg.detailBackdropPlayTrailer,
            ) { v -> HikariCustomStore.update { it.copy(detailBackdropPlayTrailer = v) } }

            StudioToggleRow("Pitch-Black Detail OLED", "Force pure #000000 page background", cfg.detailOled) { v -> HikariCustomStore.update { it.copy(detailOled = v) } }
            StudioSliderRow("Backdrop Brightness", "${cfg.detailBackdropBrightness}%", cfg.detailBackdropBrightness.toFloat(), 22f..100f) { v ->
                HikariCustomStore.update { it.copy(detailBackdropBrightness = v.roundToInt()) }
            }
            StudioToggleRow("Show Detail Tab Bar", "Show Episodes / Details / Cast / Production / Trailer pills", !tabsHidden) { show ->
                val next = cfg.hiddenDetailSections.toMutableSet()
                if (show) next.remove("TABS") else next.add("TABS")
                HikariCustomStore.update { it.copy(hiddenDetailSections = next) }
            }
        }

        StudioCard("Season UI (6 Layouts)", "Choose how Seasons appear above the episodes list") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SeasonUiPreset.entries.chunked(2).forEach { pair ->
                    Row(
                        Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        pair.forEach { preset ->
                            val sel = cfg.detailSeasonUiPreset == preset
                            val hi = if (sel) accent else Color.White.copy(alpha = 0.28f)
                            PreviewOptionCard(
                                title = preset.label,
                                subtitle = preset.subtitle,
                                selected = sel,
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                                preview = {
                                    SeasonUiPresetPreview(preset = preset, accent = hi, selected = sel)
                                },
                            ) {
                                HikariCustomStore.update { it.copy(detailSeasonUiPreset = preset) }
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }

        StudioCard("Episode UI (6 Layouts)", "Change how episodes look right from Studio Hub") {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                EpisodeUiPreset.entries.forEach { preset ->
                    val sel = cfg.episodeUiPreset == preset
                    StudioPreviewChoiceTile(
                        title = preset.label,
                        subtitle = "",
                        selected = sel,
                        modifier = Modifier.width(88.dp),
                        preview = {
                            Column(
                                Modifier.fillMaxWidth().height(38.dp).clip(RoundedCornerShape(6.dp)).background(Color(0xFF0A0D14)).padding(4.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                val hi = if (sel) accent else Color.White.copy(alpha = 0.4f)
                                when (preset) {
                                    EpisodeUiPreset.LIST -> repeat(2) {
                                        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Box(Modifier.width(18.dp).fillMaxHeight().clip(RoundedCornerShape(2.dp)).background(hi.copy(alpha = 0.55f)))
                                            Box(Modifier.weight(1f).height(4.dp).clip(RoundedCornerShape(2.dp)).background(Color.White.copy(alpha = 0.45f)))
                                        }
                                    }
                                    EpisodeUiPreset.GRID_3 -> repeat(2) {
                                        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                            repeat(3) { Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(2.dp)).background(hi.copy(alpha = 0.45f))) }
                                        }
                                    }
                                    EpisodeUiPreset.BIG_CAROUSEL -> Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Box(Modifier.weight(1.4f).fillMaxHeight().clip(RoundedCornerShape(3.dp)).background(hi.copy(alpha = 0.55f)))
                                        Box(Modifier.weight(0.5f).fillMaxHeight().clip(RoundedCornerShape(3.dp)).background(Color.White.copy(alpha = 0.2f)))
                                    }
                                    EpisodeUiPreset.COMPACT_NUM -> repeat(2) {
                                        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                            repeat(5) { Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(2.dp)).background(hi.copy(alpha = 0.45f))) }
                                        }
                                    }
                                    EpisodeUiPreset.MINIMAL_TEXT -> repeat(3) {
                                        Box(Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)).background(hi.copy(alpha = 0.5f)))
                                    }
                                    EpisodeUiPreset.CINEMA_WIDE -> Box(Modifier.fillMaxSize().clip(RoundedCornerShape(3.dp)).background(Brush.verticalGradient(listOf(hi.copy(alpha = 0.6f), hi.copy(alpha = 0.15f)))))
                                }
                            }
                        },
                    ) {
                        HikariCustomStore.update { it.copy(episodeUiPreset = preset) }
                        if (app != null) scope.launch { runCatching { app.store.setEpisodeViewMode(preset.legacyMode) } }
                    }
                }
            }
        }

        StudioCard("Episode Range Bar (1–30, 31–60…)", "5 different styles + configurable block size") {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                EpisodeRangeUiStyle.entries.forEach { rs ->
                    val sel = cfg.episodeRangeUiStyle == rs
                    StudioPreviewChoiceTile(
                        title = rs.label,
                        subtitle = "",
                        selected = sel,
                        modifier = Modifier.width(88.dp),
                        preview = {
                            val hi = if (sel) accent else Color.White.copy(alpha = 0.35f)
                            Box(Modifier.fillMaxWidth().height(26.dp).clip(RoundedCornerShape(6.dp)).background(Color(0xFF0A0D14)).padding(4.dp), contentAlignment = Alignment.Center) {
                                when (rs) {
                                    EpisodeRangeUiStyle.DROPDOWN -> Box(Modifier.width(42.dp).height(12.dp).clip(RoundedCornerShape(4.dp)).border(1.dp, hi, RoundedCornerShape(4.dp)))
                                    EpisodeRangeUiStyle.CHIPS_SOLID -> Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Box(Modifier.size(18.dp, 12.dp).clip(RoundedCornerShape(3.dp)).background(hi))
                                        Box(Modifier.size(18.dp, 12.dp).clip(RoundedCornerShape(3.dp)).background(Color.White.copy(alpha = 0.2f)))
                                    }
                                    EpisodeRangeUiStyle.OUTLINED_PILLS -> Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Box(Modifier.size(18.dp, 12.dp).clip(RoundedCornerShape(50)).border(1.dp, hi, RoundedCornerShape(50)))
                                        Box(Modifier.size(18.dp, 12.dp).clip(RoundedCornerShape(50)).border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(50)))
                                    }
                                    EpisodeRangeUiStyle.SEGMENTED_BAR -> Row(Modifier.clip(RoundedCornerShape(4.dp))) {
                                        Box(Modifier.size(18.dp, 12.dp).background(hi))
                                        Box(Modifier.size(18.dp, 12.dp).background(Color.White.copy(alpha = 0.2f)))
                                    }
                                    EpisodeRangeUiStyle.MINIMAL_TEXT -> Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Box(Modifier.width(24.dp).height(4.dp).background(hi.copy(alpha = 0.6f)))
                                        Box(Modifier.width(20.dp).height(2.dp).background(hi))
                                    }
                                }
                            }
                        },
                    ) {
                        HikariCustomStore.update { it.copy(episodeRangeUiStyle = rs) }
                        if (app != null) scope.launch { runCatching { app.store.setEpisodeRangeStyle(rs.legacyStyle) } }
                    }
                }
            }
            Text("Episodes Per Range Block", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(15, 20, 30, 50, 100).forEach { sz ->
                    StudioChip("$sz", cfg.episodeRangeBlockSize == sz, Modifier.weight(1f)) {
                        HikariCustomStore.update { it.copy(episodeRangeBlockSize = sz) }
                    }
                }
            }
        }

        StudioCard("Detail Tab Order", "Episodes leads by default when detected") {
            cfg.detailTabOrder.forEachIndexed { idx, tab ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(tab.replaceFirstChar { it.uppercase() }, Modifier.weight(1f), fontSize = 13.5.sp, fontWeight = if (idx == 0) FontWeight.Bold else FontWeight.Normal)
                    IconButton(enabled = idx > 0, onClick = {
                        val list = cfg.detailTabOrder.toMutableList()
                        val t = list[idx - 1]; list[idx - 1] = list[idx]; list[idx] = t
                        HikariCustomStore.update { it.copy(detailTabOrder = list) }
                    }) { Icon(Icons.Filled.ArrowUpward, "Up", Modifier.size(18.dp)) }
                    IconButton(enabled = idx < cfg.detailTabOrder.lastIndex, onClick = {
                        val list = cfg.detailTabOrder.toMutableList()
                        val t = list[idx + 1]; list[idx + 1] = list[idx]; list[idx] = t
                        HikariCustomStore.update { it.copy(detailTabOrder = list) }
                    }) { Icon(Icons.Filled.ArrowDownward, "Down", Modifier.size(18.dp)) }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 3. TV & Display
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun TvAndDisplaySection(cfg: HikariCustomConfig) {
    val accent = MaterialTheme.colorScheme.primary
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        StudioCard("TV Home Layout (3 Styles)", "Select how Hikari looks & navigates on TV") {
            TvHomeLayoutStyle.entries.forEach { style ->
                StudioRadioCard(
                    title = style.label,
                    subtitle = style.subtitle,
                    selected = cfg.tvHomeLayout == style,
                    preview = { TvLayoutMiniPreview(style, accent, cfg.tvHomeLayout == style) },
                ) {
                    HikariCustomStore.update { it.copy(tvHomeLayout = style) }
                }
            }
        }

        StudioCard("TV & Display Options", "Card layout, settings style, focus & OLED") {
            Text("Card Layout", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TvCardLayoutStyle.entries.forEach { style ->
                    val sel = cfg.tvCardLayout == style
                    StudioPreviewChoiceTile(
                        title = style.label,
                        subtitle = if (style == TvCardLayoutStyle.LANDSCAPE_16_9) "Wide TV tiles" else "Tall posters",
                        selected = sel,
                        modifier = Modifier.weight(1f),
                        preview = {
                            Box(Modifier.fillMaxWidth().height(42.dp), contentAlignment = Alignment.Center) {
                                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                                    repeat(if (style == TvCardLayoutStyle.LANDSCAPE_16_9) 2 else 3) {
                                        Box(
                                            Modifier
                                                .width(if (style == TvCardLayoutStyle.LANDSCAPE_16_9) 46.dp else 22.dp)
                                                .height(if (style == TvCardLayoutStyle.LANDSCAPE_16_9) 26.dp else 33.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background((if (sel) accent else Color.White).copy(alpha = if (sel) 0.45f else 0.18f))
                                                .border(1.dp, (if (sel) accent else Color.White).copy(alpha = 0.35f), RoundedCornerShape(4.dp)),
                                        )
                                    }
                                }
                            }
                        },
                    ) {
                        HikariCustomStore.update { it.copy(tvCardLayout = style) }
                    }
                }
            }
            Text("TV Settings Style", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TvSettingsStyle.entries.forEach { style ->
                    StudioPreviewChoiceTile(
                        title = style.label,
                        subtitle = style.subtitle,
                        selected = cfg.tvSettingsStyle == style,
                        modifier = Modifier.weight(1f),
                        preview = { SettingsStyleMiniPreview(style, accent, cfg.tvSettingsStyle == style) },
                    ) {
                        HikariCustomStore.update { it.copy(tvSettingsStyle = style) }
                    }
                }
            }
            StudioSliderRow("TV Poster Card Size", "${cfg.tvPosterScalePercent}%", cfg.tvPosterScalePercent.toFloat(), 75f..145f) { v ->
                HikariCustomStore.update { it.copy(tvPosterScalePercent = v.roundToInt()) }
            }
            StudioToggleRow("Netflix-Style Home", "TV: expand focused card into wide landscape billboard", cfg.tvNetflixStyleHome) { v ->
                HikariCustomStore.update { it.copy(tvNetflixStyleHome = v) }
            }
            StudioToggleRow("Fullscreen Hero Backdrop", "Expand hero backdrop edge-to-edge on Home & TV", cfg.fullscreenHeroBackdrop) { v ->
                HikariCustomStore.update { it.copy(fullscreenHeroBackdrop = v) }
            }
            StudioToggleRow("OLED Black Background", "Pure #000000 app background (Normal + Premium + TV)", cfg.oledPitchBlack) { v ->
                HikariCustomStore.update { it.copy(oledPitchBlack = v) }
            }
            StudioToggleRow("Pure Black Surfaces", "Make cards, panels, dock & sheets pure #000000", cfg.pureBlackSurfaces) { v ->
                HikariCustomStore.update { it.copy(pureBlackSurfaces = v) }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 4. Freehand UI Editor Studio Canvas + One-Tap Studio Builds
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun UiEditorCanvasSection(cfg: HikariCustomConfig) {
    val context = LocalContext.current
    val accent = MaterialTheme.colorScheme.primary
    var selectedId by remember { mutableStateOf("title") }
    var titleDraft by remember(cfg.customAppTitle) { mutableStateOf(cfg.customAppTitle) }
    var badgeDraft by remember(cfg.headerBadgeText) { mutableStateOf(cfg.headerBadgeText) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        StudioCard("Freehand Header Canvas", "Drag items, toggle visibility & scale — applies live on Home") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("H ${cfg.heroHeaderHeightDp}dp · Crop ${(cfg.headerSideCropFraction * 100).roundToInt()}%", fontSize = 11.5.sp, fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedButton(onClick = {
                    HikariCustomStore.update {
                        it.copy(
                            headerPlacements = HikariCustomConfig.defaultHeaderPlacements(),
                            headerSideCropFraction = 0f,
                            heroHeaderHeightDp = 520,
                        )
                    }
                }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                    Text("Reset Pos", fontSize = 12.sp)
                }
            }

            val canvasHeight = (cfg.heroHeaderHeightDp * 0.45f).coerceIn(190f, 290f).dp
            BoxWithConstraints(
                Modifier
                    .fillMaxWidth()
                    .height(canvasHeight)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Brush.verticalGradient(listOf(accent.copy(alpha = 0.25f), Color(0xFF10131C), Color(0xFF07090F))))
                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(18.dp)),
            ) {
                val density = LocalDensity.current
                val maxW = with(density) { maxWidth.toPx() }
                val maxH = with(density) { maxHeight.toPx() }

                if (cfg.headerSideCropFraction > 0.005f) {
                    Box(Modifier.width(maxWidth * cfg.headerSideCropFraction).height(maxHeight).background(Color.Black.copy(alpha = 0.55f)))
                    Box(Modifier.align(Alignment.CenterEnd).width(maxWidth * cfg.headerSideCropFraction).height(maxHeight).background(Color.Black.copy(alpha = 0.55f)))
                }

                cfg.headerPlacements.filter { it.visible }.forEach { el ->
                    val isSel = el.id == selectedId
                    val pxX = (el.xFraction * maxW).coerceIn(48f, maxW - 48f)
                    val pxY = (el.yFraction * maxH).coerceIn(28f, maxH - 28f)
                    Box(
                        Modifier
                            .offset { IntOffset((pxX - 54f).roundToInt(), (pxY - 18f).roundToInt()) }
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (el.id == "hero") accent.copy(alpha = 0.28f) else Color.White.copy(alpha = if (isSel) 0.24f else 0.12f))
                            .border(if (isSel) 1.5.dp else 1.dp, if (isSel) accent else Color.White.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                            .pointerInput(el.id) {
                                detectDragGestures(
                                    onDragStart = { selectedId = el.id },
                                    onDrag = { change, drag ->
                                        change.consume()
                                        HikariCustomStore.update { cur ->
                                            cur.copy(
                                                headerPlacements = cur.headerPlacements.map { item ->
                                                    if (item.id != el.id) item
                                                    else item.copy(
                                                        xFraction = (item.xFraction + drag.x / maxW.coerceAtLeast(1f)).coerceIn(0.08f, 0.92f),
                                                        yFraction = (item.yFraction + drag.y / maxH.coerceAtLeast(1f)).coerceIn(0.14f, 0.88f),
                                                    )
                                                },
                                            )
                                        }
                                    },
                                )
                            }
                            .clickable { selectedId = el.id }
                            .padding(horizontal = 12.dp, vertical = if (el.id == "hero") 18.dp else 6.dp),
                    ) {
                        Text(
                            when (el.id) {
                                "title" -> cfg.customAppTitle
                                "badge" -> cfg.headerBadgeText.ifBlank { "BADGE" }
                                else -> "Hero Banner"
                            },
                            color = Color.White,
                            fontSize = (11.5f * el.scale).coerceIn(9f, 16f).sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                    }
                }
            }

            StudioSliderRow("Header Height", "${cfg.heroHeaderHeightDp}dp", cfg.heroHeaderHeightDp.toFloat(), 340f..680f) { v ->
                HikariCustomStore.update { it.copy(heroHeaderHeightDp = v.roundToInt()) }
            }
            StudioSliderRow("Hero Side Crop", "${(cfg.headerSideCropFraction * 100).roundToInt()}%", cfg.headerSideCropFraction, 0f..0.22f) { v ->
                HikariCustomStore.update { it.copy(headerSideCropFraction = v) }
            }

            cfg.headerPlacements.forEach { el ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                        .background(if (el.id == selectedId) accent.copy(alpha = 0.14f) else Color.Transparent)
                        .clickable { selectedId = el.id }.padding(horizontal = 8.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(el.label, Modifier.weight(1f), fontSize = 13.sp)
                    Text("${(el.scale * 100).roundToInt()}%", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    IconButton(onClick = {
                        HikariCustomStore.update { cur ->
                            cur.copy(headerPlacements = cur.headerPlacements.map {
                                if (it.id == el.id) it.copy(scale = if (it.scale >= 1.45f) 0.75f else it.scale + 0.1f) else it
                            })
                        }
                    }) { Text("Aa", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                    IconButton(onClick = {
                        HikariCustomStore.update { cur ->
                            cur.copy(headerPlacements = cur.headerPlacements.map {
                                if (it.id == el.id) it.copy(visible = !it.visible) else it
                            })
                        }
                    }) { Icon(if (el.visible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff, "Toggle", Modifier.size(18.dp)) }
                }
            }

            OutlinedTextField(value = titleDraft, onValueChange = {
                titleDraft = it
                if (it.isNotBlank()) HikariCustomStore.update { cur -> cur.copy(customAppTitle = it.trim()) }
            }, label = { Text("Home Brand Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())

            OutlinedTextField(value = badgeDraft, onValueChange = {
                badgeDraft = it
                HikariCustomStore.update { cur -> cur.copy(headerBadgeText = it.trim()) }
            }, label = { Text("Badge Pill Text") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        }

        StudioCard("One-Tap Studio Builds", "Preview each phone look before applying") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(StudioBuildPreset.entries, key = { it.id }) { preset ->
                    val swatch = HikariCustomStore.parseHexColor(preset.accentHex)
                    val isOled = preset == StudioBuildPreset.OLED_MINIMAL || preset == StudioBuildPreset.NEON_CYBER
                    Column(
                        Modifier.width(142.dp).clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                            .border(1.dp, swatch.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                            .clickable {
                                HikariCustomStore.applyBuildPreset(preset)
                                Toast.makeText(context, "Applied ${preset.title}", Toast.LENGTH_SHORT).show()
                            }.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        Column(
                            Modifier.fillMaxWidth().height(86.dp).clip(RoundedCornerShape(10.dp))
                                .background(if (isOled) Color.Black else Color(0xFF10131C))
                                .border(1.dp, swatch.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                .padding(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Box(
                                Modifier.fillMaxWidth().weight(1.3f).clip(RoundedCornerShape(5.dp))
                                    .background(Brush.verticalGradient(listOf(swatch.copy(alpha = 0.65f), swatch.copy(alpha = 0.14f)))),
                            ) {
                                Box(Modifier.align(Alignment.BottomStart).padding(3.dp).width(28.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(Color.White.copy(alpha = 0.85f)))
                            }
                            Row(Modifier.fillMaxWidth().weight(0.7f), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                repeat(3) {
                                    Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(3.dp)).background(if (isOled) Color(0xFF1A1A1A) else Color.White.copy(alpha = 0.16f)))
                                }
                            }
                            Box(Modifier.align(Alignment.CenterHorizontally).fillMaxWidth(0.72f).height(6.dp).clip(RoundedCornerShape(3.dp)).background(swatch.copy(alpha = 0.4f)))
                        }
                        Text(preset.title, fontWeight = FontWeight.Bold, fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(preset.subtitle, fontSize = 10.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                    }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 5. Chroma & Glass
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun ChromaBackdropSection(cfg: HikariCustomConfig) {
    var hexDraft by remember(cfg.customAccentHex) { mutableStateOf(cfg.customAccentHex) }
    val swatches = listOf("#B98CFF", "#5AB8FF", "#22E1E8", "#2FE0B0", "#F5C569", "#FF7BC5", "#FF6B6B", "#7BE86B", "#E6E8F0")
    val baseAccent = HikariCustomStore.parseHexColor(cfg.customAccentHex)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        StudioCard("Liquid Glass & Palette", "Works in BOTH Normal & Premium UI") {
            StudioToggleRow("Liquid Glass UI", "Enable translucent frosted glass styling", cfg.liquidGlassUi) { v ->
                HikariCustomStore.update { it.copy(liquidGlassUi = v) }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PaletteSourceMode.entries.forEach { mode ->
                    val sel = cfg.paletteSource == mode
                    StudioPreviewChoiceTile(
                        title = mode.label,
                        subtitle = if (mode == PaletteSourceMode.DEFAULT) "Follows app theme" else cfg.customAccentHex,
                        selected = sel,
                        modifier = Modifier.weight(1f),
                        preview = {
                            Row(Modifier.fillMaxWidth().height(16.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                val cols = if (mode == PaletteSourceMode.DEFAULT) {
                                    listOf(Color(0xFF7B61FF), Color(0xFFB98CFF), Color(0xFF3A3460))
                                } else {
                                    listOf(baseAccent, baseAccent.copy(alpha = 0.65f), baseAccent.copy(alpha = 0.3f))
                                }
                                cols.forEach { c ->
                                    Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(4.dp)).background(c))
                                }
                            }
                        },
                    ) {
                        HikariCustomStore.update { it.copy(paletteSource = mode) }
                    }
                }
            }
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                swatches.forEach { hex ->
                    val col = HikariCustomStore.parseHexColor(hex)
                    val sel = cfg.customAccentHex.equals(hex, ignoreCase = true)
                    Box(Modifier.size(30.dp).clip(CircleShape).background(col).border(if (sel) 2.5.dp else 1.dp, if (sel) Color.White else Color.Transparent, CircleShape)
                        .clickable {
                            hexDraft = hex
                            HikariCustomStore.update { it.copy(paletteSource = PaletteSourceMode.CUSTOM_HEX, customAccentHex = hex) }
                        })
                }
            }
            OutlinedTextField(value = hexDraft, onValueChange = {
                hexDraft = it
                if (it.matches(Regex("^#[0-9A-Fa-f]{6,8}$"))) {
                    HikariCustomStore.update { cur -> cur.copy(paletteSource = PaletteSourceMode.CUSTOM_HEX, customAccentHex = it.uppercase()) }
                }
            }, label = { Text("Custom Accent Hex (#RRGGBB)") }, singleLine = true, modifier = Modifier.fillMaxWidth())

            Text("Tonal Harmony", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TonalHarmonyMode.entries.forEach { m ->
                    val sel = cfg.tonalHarmony == m
                    val dots = when (m) {
                        TonalHarmonyMode.BALANCED -> listOf(baseAccent, baseAccent.copy(alpha = 0.68f), Color(0xFF424A5C))
                        TonalHarmonyMode.VIBRANT -> listOf(baseAccent, Color(0xFFFF6B9E), Color(0xFF22E1E8))
                        TonalHarmonyMode.MUTED -> listOf(baseAccent.copy(alpha = 0.65f), Color(0xFF6A7080), Color(0xFF3E4452))
                        TonalHarmonyMode.MONOCHROME -> listOf(Color.White, Color(0xFF9EA4B0), Color(0xFF4A4E57))
                    }
                    StudioPreviewChoiceTile(
                        title = m.label,
                        subtitle = "",
                        selected = sel,
                        modifier = Modifier.weight(1f),
                        preview = {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally)) {
                                dots.forEach { c ->
                                    Box(Modifier.size(12.dp).clip(CircleShape).background(c))
                                }
                            }
                        },
                    ) {
                        HikariCustomStore.update { it.copy(tonalHarmony = m) }
                    }
                }
            }
            StudioToggleRow("OLED Black Background", "Pure #000000 canvas everywhere", cfg.oledPitchBlack) { v ->
                HikariCustomStore.update { it.copy(oledPitchBlack = v) }
            }
            StudioToggleRow("Pure Black Surfaces", "Make cards, panels, sheets & dock #000000", cfg.pureBlackSurfaces) { v ->
                HikariCustomStore.update { it.copy(pureBlackSurfaces = v) }
            }
            StudioToggleRow("Glass Card Styling", "Translucent sheen on dark cards", cfg.stageGlassCards) { v ->
                HikariCustomStore.update { it.copy(stageGlassCards = v) }
            }
        }
        StudioCard("Atmosphere & Film Grain", "Live overlays rendered above the app") {
            StudioSliderRow("Ambient Bloom", "${(cfg.ambientBloomIntensity * 100).roundToInt()}%", cfg.ambientBloomIntensity, 0f..1f) { v ->
                HikariCustomStore.update { it.copy(ambientBloomIntensity = v) }
            }
            StudioToggleRow("Film Grain Overlay", "Subtle cinema grain texture", cfg.filmGrainEnabled) { v ->
                HikariCustomStore.update { it.copy(filmGrainEnabled = v) }
            }
            if (cfg.filmGrainEnabled) {
                StudioSliderRow("Grain Intensity", "${(cfg.filmGrainAlpha * 100).roundToInt()}%", cfg.filmGrainAlpha, 0.01f..0.14f) { v ->
                    HikariCustomStore.update { it.copy(filmGrainAlpha = v) }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 6. Navigation Dock
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun DockAndMotionSection(cfg: HikariCustomConfig) {
    val context = LocalContext.current
    val app = context.applicationContext as? HikariApp
    val scope = rememberCoroutineScope()
    val accent = MaterialTheme.colorScheme.primary
    // Live two-way sync with normal Settings -> App Layout -> Taskbar & My Stuff
    val labelsFlow = remember(app) { app?.store?.tabLabelsFlow() }
    val showTabLabels by (labelsFlow?.collectAsState(initial = true) ?: remember { mutableStateOf(true) })
    val mangaFlow = remember(app) { app?.store?.mangaTabFlow() }
    val mangaOn by (mangaFlow?.collectAsState(initial = true) ?: remember { mutableStateOf(true) })
    val iptvFlow = remember(app) { app?.store?.iptvTabFlow() }
    val iptvOn by (iptvFlow?.collectAsState(initial = true) ?: remember { mutableStateOf(true) })
    val statsFlow = remember(app) { app?.store?.statsTabFlow() }
    val statsOn by (statsFlow?.collectAsState(initial = true) ?: remember { mutableStateOf(true) })
    val tgFlow = remember(app) { app?.store?.telegramTabFlow() }
    val tgOn by (tgFlow?.collectAsState(initial = true) ?: remember { mutableStateOf(true) })
    val msLibFlow = remember(app) { app?.store?.myStuffSectionFlow("library") }
    val msLibOn by (msLibFlow?.collectAsState(initial = true) ?: remember { mutableStateOf(true) })
    val msHistFlow = remember(app) { app?.store?.myStuffSectionFlow("history") }
    val msHistOn by (msHistFlow?.collectAsState(initial = true) ?: remember { mutableStateOf(true) })
    val msDlFlow = remember(app) { app?.store?.myStuffSectionFlow("downloads") }
    val msDlOn by (msDlFlow?.collectAsState(initial = true) ?: remember { mutableStateOf(true) })
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        StudioCard("Navigation Dock", "Applies live to BOTH Normal & Premium bottom bar!") {
            val prevEdge = cfg.navBarPreset == NavBarStylePreset.EDGE_DOCK || cfg.dockChromeStyle == DockChromeStyle.CLASSIC_RAIL
            val prevAlpha = (cfg.navOpacityPercent / 100f).coerceIn(0.35f, 1f).let { if (cfg.navTranslucent) (it * 0.85f).coerceIn(0.35f, 0.96f) else 0.98f }
            val prevShape = if (prevEdge) RoundedCornerShape(0.dp) else RoundedCornerShape(26.dp)
            val prevItemShape = navFrameShapeOf(cfg.navIconFrameShape)
            Box(
                Modifier.fillMaxWidth().padding(horizontal = if (prevEdge) 0.dp else 10.dp)
                    .height((if (cfg.navCompactMode) 44f else 54f).dp)
                    .clip(prevShape)
                    .background((if (cfg.pureBlackSurfaces) Color.Black else MaterialTheme.colorScheme.surface).copy(alpha = prevAlpha))
                    .border(1.dp, Color.White.copy(alpha = 0.14f), prevShape)
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                    val previewRoutes = cfg.navTabOrder.filter { it !in cfg.navHiddenTabs }.take(5)
                    previewRoutes.forEachIndexed { idx, r ->
                        val active = idx == 0
                        Box(
                            Modifier
                                .clip(prevItemShape)
                                .background(if (active && cfg.navIconFrameShape != NavIconFrameShape.NONE) accent.copy(alpha = 0.25f) else Color.Transparent)
                                .border(if (active && cfg.navIconFrameShape != NavIconFrameShape.NONE) 1.dp else 0.dp, if (active) accent else Color.Transparent, prevItemShape)
                                .padding(horizontal = if (active && cfg.navBarPreset == NavBarStylePreset.DYNAMIC_CAPSULE) 12.dp else 8.dp, vertical = 6.dp),
                        ) {
                            Text(
                                r.replace("-", " ").replaceFirstChar { it.uppercase() }.take(if (active && !cfg.navCompactMode) 10 else 1),
                                fontSize = 11.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
            Text("Navigation Bar Style", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            NavBarStylePreset.entries.forEach { preset ->
                StudioRadioCard(
                    title = preset.label,
                    subtitle = preset.subtitle,
                    selected = cfg.navBarPreset == preset,
                    preview = { NavBarStyleMiniPreview(preset, accent, cfg.navBarPreset == preset) },
                ) {
                    HikariCustomStore.update { it.copy(navBarPreset = preset) }
                }
            }
            Text("Dock Chrome Style", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DockChromeStyle.entries.forEach { ch ->
                    val sel = cfg.dockChromeStyle == ch
                    StudioPreviewChoiceTile(
                        title = ch.label,
                        subtitle = ch.subtitle,
                        selected = sel,
                        modifier = Modifier.weight(1f),
                        preview = {
                            val isRail = ch == DockChromeStyle.CLASSIC_RAIL
                            Box(Modifier.fillMaxWidth().height(28.dp).clip(RoundedCornerShape(6.dp)).background(Color(0xFF0A0D14)), contentAlignment = Alignment.BottomCenter) {
                                Box(
                                    Modifier.fillMaxWidth(if (isRail) 1f else 0.78f)
                                        .padding(bottom = if (isRail) 0.dp else 4.dp)
                                        .height(11.dp)
                                        .clip(if (isRail) RoundedCornerShape(0.dp) else RoundedCornerShape(50))
                                        .background((if (sel) accent else Color.White).copy(alpha = if (sel) 0.45f else 0.22f)),
                                )
                            }
                        },
                    ) {
                        HikariCustomStore.update { it.copy(dockChromeStyle = ch) }
                    }
                }
            }
            Text("Icon Frame Shape", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NavIconFrameShape.entries.forEach { shp ->
                    val sel = cfg.navIconFrameShape == shp
                    val shapeObj = navFrameShapeOf(shp)
                    Column(
                        Modifier
                            .width(66.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (sel) accent.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.55f))
                            .border(if (sel) 1.5.dp else 1.dp, if (sel) accent else Color.White.copy(alpha = 0.1f), RoundedCornerShape(12.dp))
                            .clickable { HikariCustomStore.update { it.copy(navIconFrameShape = shp) } }
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Box(
                            Modifier
                                .size(width = if (shp == NavIconFrameShape.PILL_H) 34.dp else 24.dp, height = if (shp == NavIconFrameShape.PILL_V) 28.dp else 24.dp)
                                .clip(shapeObj)
                                .background(if (shp == NavIconFrameShape.NONE) Color.Transparent else (if (sel) accent else Color.White).copy(alpha = 0.35f))
                                .border(1.dp, if (sel) accent else Color.White.copy(alpha = 0.3f), shapeObj),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(Modifier.size(6.dp).clip(CircleShape).background(if (sel) Color.White else Color.White.copy(alpha = 0.7f)))
                        }
                        Text(shp.label, fontSize = 10.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            StudioToggleRow("Show Text on Taskbar Buttons", "Synced live with Settings → Taskbar buttons", showTabLabels) { v ->
                scope.launch { app?.store?.setTabLabels(v) }
            }
            StudioToggleRow("Compact Icon-Only Mode", "Shrink dock height and hide tab labels", cfg.navCompactMode) { v ->
                HikariCustomStore.update { it.copy(navCompactMode = v) }
            }
            StudioToggleRow("Translucent Glass Bar", "Let artwork show through the floating dock", cfg.navTranslucent) { v ->
                HikariCustomStore.update { it.copy(navTranslucent = v) }
            }
            StudioSliderRow("Dock Opacity", "${cfg.navOpacityPercent}%", cfg.navOpacityPercent.toFloat(), 35f..100f) { v ->
                HikariCustomStore.update { it.copy(navOpacityPercent = v.roundToInt()) }
            }
            StudioSliderRow("Bottom Edge Distance", "${cfg.navBottomMarginDp}dp", cfg.navBottomMarginDp.toFloat(), 0f..36f) { v ->
                HikariCustomStore.update { it.copy(navBottomMarginDp = v.roundToInt()) }
            }
            StudioSliderRow("Navigation Bar Scale", "${(cfg.navBarScale * 100).roundToInt()}%", cfg.navBarScale, 0.8f..1.2f) { v ->
                HikariCustomStore.update { it.copy(navBarScale = v) }
            }
            cfg.navTabOrder.forEachIndexed { idx, route ->
                val storeHidden = when (route) {
                    "manga" -> !mangaOn
                    "iptv" -> !iptvOn
                    "stats" -> !statsOn
                    "telegram" -> !tgOn
                    else -> false
                }
                val hidden = storeHidden || (route in cfg.navHiddenTabs)
                val isLocked = route == "home" || route == "settings"
                Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(route.replace("-", " ").replaceFirstChar { it.uppercase() }, Modifier.weight(1f), fontSize = 13.sp,
                        color = if (hidden) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface)
                    IconButton(enabled = idx > 0, onClick = {
                        val list = cfg.navTabOrder.toMutableList()
                        val t = list[idx - 1]; list[idx - 1] = list[idx]; list[idx] = t
                        HikariCustomStore.update { it.copy(navTabOrder = list) }
                    }) { Icon(Icons.Filled.ArrowUpward, "Up", Modifier.size(18.dp)) }
                    IconButton(enabled = idx < cfg.navTabOrder.lastIndex, onClick = {
                        val list = cfg.navTabOrder.toMutableList()
                        val t = list[idx + 1]; list[idx + 1] = list[idx]; list[idx] = t
                        HikariCustomStore.update { it.copy(navTabOrder = list) }
                    }) { Icon(Icons.Filled.ArrowDownward, "Down", Modifier.size(18.dp)) }
                    IconButton(enabled = !isLocked, onClick = {
                        val nextShow = hidden
                        when (route) {
                            "manga" -> scope.launch { app?.store?.setMangaTab(nextShow) }
                            "iptv" -> scope.launch { app?.store?.setIptvTab(nextShow) }
                            "stats" -> scope.launch { app?.store?.setStatsTab(nextShow) }
                            "telegram" -> scope.launch { app?.store?.setTelegramTab(nextShow) }
                        }
                        val next = cfg.navHiddenTabs.toMutableSet()
                        if (nextShow) next.remove(route) else next.add(route)
                        HikariCustomStore.update { it.copy(navHiddenTabs = next) }
                    }) { Icon(if (hidden) Icons.Filled.VisibilityOff else Icons.Filled.Visibility, "Toggle", Modifier.size(18.dp)) }
                }
            }
        }
        StudioCard("My Stuff Sections", "Synced live with Settings → My Stuff") {
            StudioToggleRow("Library Tab", "Show saved Library inside My Stuff", msLibOn) { v ->
                scope.launch { app?.store?.setMyStuffSection("library", v) }
            }
            StudioToggleRow("History Tab", "Show Watch History inside My Stuff", msHistOn) { v ->
                scope.launch { app?.store?.setMyStuffSection("history", v) }
            }
            StudioToggleRow("Downloads Tab", "Show Offline Downloads inside My Stuff", msDlOn) { v ->
                scope.launch { app?.store?.setMyStuffSection("downloads", v) }
            }
        }
        StudioCard("Immersive & Carousel Preset", "Hide system bars or pick carousel style") {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CarouselStylePreset.entries.forEach { p ->
                    val sel = cfg.carouselPreset == p
                    StudioPreviewChoiceTile(
                        title = p.label,
                        subtitle = "",
                        selected = sel,
                        modifier = Modifier.width(90.dp),
                        preview = { CarouselMiniPreview(p, accent, sel) },
                    ) { HikariCustomStore.update { it.copy(carouselPreset = p) } }
                }
            }
            StudioToggleRow("Immersive Fullscreen", "Hide status & navigation bars", cfg.immersiveFullscreen) { v ->
                HikariCustomStore.update { it.copy(immersiveFullscreen = v) }
                com.hikari.app.HikariApp.fullscreenOffCached = !v
                com.hikari.app.HikariApp.instance.appScope.launch {
                    runCatching { com.hikari.app.HikariApp.instance.store.setFullscreenOff(!v) }
                }
                (context as? Activity)?.let { applyImmersiveFullscreen(it, v) }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 7. Poster Showcase
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun PosterShowcaseSection(cfg: HikariCustomConfig) {
    val accent = MaterialTheme.colorScheme.primary
    val effectiveCorner = (cfg.cardRoundnessDp * cfg.radiusMultiplier).toInt().coerceIn(0, 32)
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        StudioCard("Live Poster Preview", "Corner: ${effectiveCorner}dp · Ratio: ${cfg.posterPreset.label}") {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(Modifier.width(if (cfg.posterPreset == PosterCardStylePreset.WIDE_STILL) 200.dp else 136.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .aspectRatio(cfg.posterPreset.ratio)
                            .clip(RoundedCornerShape(effectiveCorner.dp))
                            .background(Brush.linearGradient(listOf(accent.copy(alpha = 0.55f), Color(0xFF141824))))
                            .then(
                                if (cfg.posterGlow) Modifier.border(2.dp, accent.copy(alpha = (0.55f * cfg.glowMultiplier).coerceIn(0.2f, 1f)), RoundedCornerShape(effectiveCorner.dp))
                                else Modifier.border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(effectiveCorner.dp)),
                            ),
                    ) {
                        if (cfg.liquidGlassUi) {
                            Box(
                                Modifier.fillMaxSize().background(
                                    Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.22f), Color.Transparent, Color.White.copy(alpha = 0.06f))),
                                ),
                            )
                        }
                        if (cfg.showRatingBadge) {
                            Text("★ 8.9", color = Color.Black, fontSize = 10.sp, fontWeight = FontWeight.Bold,
                                modifier = Modifier.align(Alignment.TopEnd).padding(6.dp).background(Color(0xFFF5C569), RoundedCornerShape(6.dp)).padding(horizontal = 6.dp, vertical = 2.dp))
                        }
                        if (cfg.showProviderBadge) {
                            Text("1080p", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold,
                                modifier = Modifier.align(Alignment.TopStart).padding(6.dp).background(Color.Black.copy(alpha = 0.7f), RoundedCornerShape(6.dp)).padding(horizontal = 6.dp, vertical = 2.dp))
                        }
                    }
                    if (cfg.showPosterTitles) {
                        Spacer(Modifier.height(6.dp))
                        Text("Renegade Immortal", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
        StudioCard("Poster Shape, Rounding & Effects", "All live-wired into PosterStyle.kt") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PosterCardStylePreset.entries.forEach { p ->
                    val sel = cfg.posterPreset == p
                    StudioPreviewChoiceTile(
                        title = p.label,
                        subtitle = if (p == PosterCardStylePreset.WIDE_STILL) "Landscape card" else "Classic vertical",
                        selected = sel,
                        modifier = Modifier.weight(1f),
                        preview = {
                            Box(Modifier.fillMaxWidth().height(36.dp), contentAlignment = Alignment.Center) {
                                Box(
                                    Modifier
                                        .size(
                                            width = if (p == PosterCardStylePreset.WIDE_STILL) 54.dp else 22.dp,
                                            height = if (p == PosterCardStylePreset.WIDE_STILL) 30.dp else 33.dp,
                                        )
                                        .clip(RoundedCornerShape(6.dp))
                                        .background((if (sel) accent else Color.White).copy(alpha = if (sel) 0.5f else 0.2f))
                                        .border(1.dp, (if (sel) accent else Color.White).copy(alpha = 0.4f), RoundedCornerShape(6.dp)),
                                )
                            }
                        },
                    ) { HikariCustomStore.update { it.copy(posterPreset = p) } }
                }
            }
            StudioSliderRow("Corner Roundness", "${cfg.cardRoundnessDp}dp", cfg.cardRoundnessDp.toFloat(), 0f..32f) { v ->
                HikariCustomStore.update { it.copy(cardRoundnessDp = v.roundToInt()) }
            }
            StudioSliderRow("Radius Multiplier", "${"%.2f".format(cfg.radiusMultiplier)}x", cfg.radiusMultiplier, 0.5f..1.8f) { v ->
                HikariCustomStore.update { it.copy(radiusMultiplier = v) }
            }
            StudioSliderRow("Glow Strength", "${"%.2f".format(cfg.glowMultiplier)}x", cfg.glowMultiplier, 0f..2f) { v ->
                HikariCustomStore.update { it.copy(glowMultiplier = v) }
            }
            StudioSliderRow("Blur Multiplier", "${"%.2f".format(cfg.blurMultiplier)}x", cfg.blurMultiplier, 0f..2f) { v ->
                HikariCustomStore.update { it.copy(blurMultiplier = v) }
            }
            StudioToggleRow("Show Poster Titles", "Display title text under cards", cfg.showPosterTitles) { v -> HikariCustomStore.update { it.copy(showPosterTitles = v) } }
            StudioToggleRow("Show Rating Badge", "Display star score chip on cards & hero", cfg.showRatingBadge) { v -> HikariCustomStore.update { it.copy(showRatingBadge = v) } }
            StudioToggleRow("Show Quality Badge", "Display quality/source pill on posters", cfg.showProviderBadge) { v -> HikariCustomStore.update { it.copy(showProviderBadge = v) } }
            StudioToggleRow("Poster Aura Glow", "Add accent aura ring around posters", cfg.posterGlow) { v -> HikariCustomStore.update { it.copy(posterGlow = v) } }
            StudioToggleRow("Liquid Glass Sheen", "Add frosted sheen on poster cards", cfg.liquidGlassUi) { v -> HikariCustomStore.update { it.copy(liquidGlassUi = v) } }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 8. Player
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun PlayerSection(cfg: HikariCustomConfig) {
    val app = LocalContext.current.applicationContext as? HikariApp
    val scope = rememberCoroutineScope()
    var themeAccent by remember(cfg.playerCustomAccentHex) { mutableStateOf(cfg.playerCustomAccentHex) }
    val pAccent = remember(cfg.playerCustomAccentHex) { HikariCustomStore.parseHexColor(cfg.playerCustomAccentHex) }
    val swatches = listOf("#B98CFF", "#5AB8FF", "#22E1E8", "#F5C569", "#FF6B6B", "#7BE86B", "#FFFFFF")

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    StudioCard("Player Accent & Gestures", "Wired live into PlayerActivity") {
        Box(
            Modifier.fillMaxWidth().height(92.dp).clip(RoundedCornerShape(14.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF141824), Color.Black)))
                .border(1.dp, pAccent.copy(alpha = 0.3f), RoundedCornerShape(14.dp))
                .padding(12.dp),
        ) {
            if (cfg.playerEdgeSwipe) {
                Box(Modifier.align(Alignment.CenterStart).width(3.dp).height(44.dp).clip(RoundedCornerShape(2.dp)).background(pAccent.copy(alpha = 0.65f)))
                Box(Modifier.align(Alignment.CenterEnd).width(3.dp).height(44.dp).clip(RoundedCornerShape(2.dp)).background(pAccent.copy(alpha = 0.65f)))
            }
            if (cfg.playerHoldBoostEnabled) {
                Text(
                    "Hold ${"%.2f".format(cfg.playerHoldBoostSpeed)}x",
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black,
                    modifier = Modifier.align(Alignment.TopCenter).background(pAccent, RoundedCornerShape(50)).padding(horizontal = 8.dp, vertical = 2.dp),
                )
            }
            Row(Modifier.align(Alignment.Center), horizontalArrangement = Arrangement.spacedBy(18.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("-${cfg.playerDoubleTapJumpSec}s", fontSize = 11.sp, color = Color.White.copy(alpha = 0.8f), fontWeight = FontWeight.SemiBold)
                Box(Modifier.size(30.dp).clip(CircleShape).background(pAccent), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.PlayArrow, null, tint = Color.Black, modifier = Modifier.size(18.dp))
                }
                Text("+${cfg.playerDoubleTapJumpSec}s", fontSize = 11.sp, color = Color.White.copy(alpha = 0.8f), fontWeight = FontWeight.SemiBold)
            }
            Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)).background(Color.White.copy(alpha = 0.2f))) {
                Box(Modifier.fillMaxWidth(0.52f).fillMaxHeight().clip(RoundedCornerShape(3.dp)).background(pAccent))
            }
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            swatches.forEach { hex ->
                val c = HikariCustomStore.parseHexColor(hex)
                val sel = cfg.playerCustomAccentHex.equals(hex, ignoreCase = true)
                Box(
                    Modifier.size(28.dp).clip(CircleShape).background(c)
                        .border(if (sel) 2.5.dp else 1.dp, if (sel) Color.White else Color.Transparent, CircleShape)
                        .clickable {
                            themeAccent = hex
                            HikariCustomStore.update { it.copy(playerCustomAccentHex = hex) }
                        },
                )
            }
        }
        OutlinedTextField(value = themeAccent, onValueChange = {
            themeAccent = it
            if (it.matches(Regex("^#[0-9A-Fa-f]{6,8}$"))) {
                HikariCustomStore.update { cur -> cur.copy(playerCustomAccentHex = it.uppercase()) }
            }
        }, label = { Text("Player Accent Hex (#RRGGBB)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        StudioToggleRow("Auto-sync subtitles", "Off by default — aligns external subs to dialogue when enabled", cfg.playerAutoSubSync) { v -> HikariCustomStore.update { it.copy(playerAutoSubSync = v) } }
        StudioToggleRow("Vertical Edge Swipe", "Swipe edges for brightness & volume", cfg.playerEdgeSwipe) { v -> HikariCustomStore.update { it.copy(playerEdgeSwipe = v) } }
        StudioToggleRow("Seek to Skip (Drag)", "Drag left/right on the video to scrub and skip", cfg.playerSeekDragEnabled) { v ->
            HikariCustomStore.update { it.copy(playerSeekDragEnabled = v) }
            app?.let { a -> scope.launch { runCatching { a.store.setPlayerSlideSeek(v) } } }
        }
        if (cfg.playerSeekDragEnabled) {
            val per10 = (cfg.playerSeekDragSeconds / 10.0)
            val per10Label = if (per10 >= 10.0) "${per10.roundToInt()}s" else "${"%.1f".format(per10)}s"
            StudioSliderRow(
                "Drag Seek Sensitivity",
                "${cfg.playerSeekDragSeconds}s / full swipe (~$per10Label per 10%)",
                cfg.playerSeekDragSeconds.toFloat(),
                15f..600f,
            ) { v ->
                val snapped = ((v / 5f).roundToInt() * 5).coerceIn(15, 600)
                HikariCustomStore.update { it.copy(playerSeekDragSeconds = snapped) }
            }
        }
        StudioToggleRow("Hold to Boost Speed", "Press & hold video for fast playback", cfg.playerHoldBoostEnabled) { v -> HikariCustomStore.update { it.copy(playerHoldBoostEnabled = v) } }
        if (cfg.playerHoldBoostEnabled) {
            StudioSliderRow("Hold Boost Speed", "${"%.2f".format(cfg.playerHoldBoostSpeed)}x", cfg.playerHoldBoostSpeed, 1.25f..4.0f) { v ->
                HikariCustomStore.update { it.copy(playerHoldBoostSpeed = v) }
                app?.let { a -> scope.launch { runCatching { a.store.setPlayerHoldSpeed(v) } } }
            }
        }
        StudioSliderRow("Double-Tap Seek Jump", "${cfg.playerDoubleTapJumpSec}s", cfg.playerDoubleTapJumpSec.toFloat(), 5f..30f) { v ->
            HikariCustomStore.update { it.copy(playerDoubleTapJumpSec = v.roundToInt()) }
        }
        StudioSliderRow("Intro Skip Jump", "${cfg.playerBurstJumpSec}s", cfg.playerBurstJumpSec.toFloat(), 30f..120f) { v ->
            HikariCustomStore.update { it.copy(playerBurstJumpSec = v.roundToInt()) }
        }
    }
    if (app != null) {
        PlayerStoreSection(app = app, cfg = cfg)
    }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 9. Reading (ALL real Hikari Manga ReaderSettings + Studio Quick + Live Novel)
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun ServerPagesSection(cfg: HikariCustomConfig) {
    val context = LocalContext.current
    val app = context.applicationContext as? HikariApp
    val scope = rememberCoroutineScope()
    val accent = MaterialTheme.colorScheme.primary

    SectionCard("Server Page Orientation", "Applies to Classic & all redesigned server screens") {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ServerPageOrientation.entries.forEach { orient ->
                val sel = cfg.serverPageOrientation == orient
                val hi = if (sel) accent else Color.White.copy(alpha = 0.25f)
                PreviewOptionCard(
                    title = orient.label,
                    subtitle = orient.subtitle,
                    selected = sel,
                    modifier = Modifier.weight(1f),
                    preview = {
                        Box(
                            Modifier.fillMaxWidth().height(54.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF0E1218))
                                .border(1.dp, hi.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                                .padding(6.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (orient == ServerPageOrientation.HORIZONTAL) {
                                Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Box(Modifier.weight(0.42f).fillMaxHeight().clip(RoundedCornerShape(4.dp)).background(hi.copy(alpha = 0.38f)))
                                    Column(Modifier.weight(0.58f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        repeat(3) { Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(3.dp)).background(hi.copy(alpha = 0.25f))) }
                                    }
                                }
                            } else {
                                Column(Modifier.width(34.dp).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Box(Modifier.fillMaxWidth().height(12.dp).clip(RoundedCornerShape(3.dp)).background(hi.copy(alpha = 0.45f)))
                                    repeat(3) { Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(2.dp)).background(hi.copy(alpha = 0.25f))) }
                                }
                            }
                        }
                    },
                ) {
                    HikariCustomStore.update { it.copy(serverPageOrientation = orient) }
                    com.hikari.app.player.ServerLayouts.setCurrent(orient.key)
                    if (app != null) scope.launch { runCatching { app.store.setServerLayout(orient.key) } }
                }
            }
        }
    }

    Spacer(Modifier.height(14.dp))

    SectionCard("Server Page UI (7 Layouts)", "Distinct structural designs — not color swaps") {
        val presets = ServerPageUiPreset.entries
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            presets.chunked(2).forEach { pair ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEach { preset ->
                        val sel = cfg.serverPageUiPreset == preset
                        val hi = if (sel) accent else Color.White.copy(alpha = 0.28f)
                        PreviewOptionCard(
                            title = preset.label,
                            subtitle = preset.subtitle,
                            selected = sel,
                            modifier = Modifier.weight(1f),
                            preview = {
                                Box(
                                    Modifier.fillMaxWidth().height(64.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFF0C1016))
                                        .border(1.dp, hi.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                                        .padding(6.dp),
                                ) {
                                    when (preset) {
                                        ServerPageUiPreset.CLASSIC -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Row(Modifier.fillMaxWidth().height(12.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                repeat(3) { Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(3.dp)).background(hi.copy(alpha = 0.35f))) }
                                            }
                                            repeat(3) { Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(3.dp)).background(hi.copy(alpha = 0.22f))) }
                                        }
                                        ServerPageUiPreset.STREAMS -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Box(Modifier.fillMaxWidth().height(20.dp).clip(RoundedCornerShape(4.dp)).background(Brush.verticalGradient(listOf(hi.copy(alpha = 0.5f), Color.Transparent))))
                                            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                repeat(4) { Box(Modifier.width(18.dp).height(6.dp).clip(RoundedCornerShape(50)).background(hi.copy(alpha = if (it == 0) 0.85f else 0.25f))) }
                                            }
                                            repeat(2) { Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(4.dp)).background(hi.copy(alpha = 0.24f))) }
                                        }
                                        ServerPageUiPreset.THEATER_DOCK -> Box(Modifier.fillMaxSize()) {
                                            Box(Modifier.fillMaxSize().clip(RoundedCornerShape(4.dp)).background(Brush.verticalGradient(listOf(hi.copy(alpha = 0.32f), Color(0xFF0A0D12)))))
                                            Column(
                                                Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(34.dp)
                                                    .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                                                    .background(Color(0xFF1A202C))
                                                    .padding(4.dp),
                                                verticalArrangement = Arrangement.spacedBy(3.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                            ) {
                                                Box(Modifier.width(20.dp).height(2.dp).clip(RoundedCornerShape(2.dp)).background(hi.copy(alpha = 0.6f)))
                                                Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                    repeat(3) { Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(4.dp)).background(hi.copy(alpha = if (it == 0) 0.55f else 0.25f))) }
                                                }
                                            }
                                        }
                                        ServerPageUiPreset.TIMELINE_RAIL -> Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Column(Modifier.width(10.dp).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceEvenly) {
                                                repeat(3) { Box(Modifier.size(6.dp).clip(CircleShape).background(if (it == 0) hi else hi.copy(alpha = 0.35f))) }
                                            }
                                            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                repeat(3) { Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(4.dp)).background(hi.copy(alpha = 0.25f))) }
                                            }
                                        }
                                        ServerPageUiPreset.MATRIX_TILES -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            repeat(2) {
                                                Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    repeat(3) { c -> Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(4.dp)).background(hi.copy(alpha = if (c == 0) 0.45f else 0.22f))) }
                                                }
                                            }
                                        }
                                        ServerPageUiPreset.EDITORIAL_SHEET -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Box(Modifier.width(56.dp).height(10.dp).clip(RoundedCornerShape(2.dp)).background(hi.copy(alpha = 0.6f)))
                                            Box(Modifier.fillMaxWidth().height(1.dp).background(hi.copy(alpha = 0.3f)))
                                            repeat(3) { idx ->
                                                Row(Modifier.fillMaxWidth().weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    Box(Modifier.size(10.dp, 6.dp).clip(RoundedCornerShape(2.dp)).background(hi.copy(alpha = if (idx == 0) 0.8f else 0.3f)))
                                                    Box(Modifier.weight(1f).height(5.dp).clip(RoundedCornerShape(2.dp)).background(hi.copy(alpha = 0.22f)))
                                                }
                                            }
                                        }
                                        ServerPageUiPreset.SPLIT_CONSOLE -> Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Column(Modifier.weight(0.32f).fillMaxHeight().clip(RoundedCornerShape(4.dp)).background(Color(0xFF151B24)).padding(3.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                repeat(3) { Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(2.dp)).background(hi.copy(alpha = if (it == 0) 0.7f else 0.25f))) }
                                            }
                                            Column(Modifier.weight(0.68f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                repeat(4) { Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(3.dp)).background(hi.copy(alpha = 0.24f))) }
                                            }
                                        }
                                    }
                                }
                            },
                        ) {
                            HikariCustomStore.update { it.copy(serverPageUiPreset = preset) }
                            com.hikari.app.player.ServerScreenStyles.setCurrent(preset.key)
                            if (app != null) scope.launch { runCatching { app.store.setServerScreenStyle(preset.key) } }
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }

    if (app != null) {
        Spacer(Modifier.height(2.dp))
        ServerStoreSections(app)
    }
}

@Composable
private fun ReadingStudioSection(cfg: HikariCustomConfig) {
    val context = LocalContext.current
    val app = context.applicationContext as? HikariApp
    val scope = rememberCoroutineScope()
    val accent = MaterialTheme.colorScheme.primary

    var rs by remember { mutableStateOf(ReaderSettings.DEFAULTS) }
    LaunchedEffect(app) {
        if (app != null) {
            val raw = runCatching { app.store.mangaReaderSettingsJsonFlow().first() }.getOrNull()
            rs = ReaderSettings.fromJson(raw)
        }
    }
    fun updateReader(transform: (ReaderSettings) -> ReaderSettings) {
        val next = transform(rs)
        rs = next
        if (app != null) {
            scope.launch {
                runCatching { app.store.setMangaReaderSettingsJson(next.toJson().toString()) }
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        StudioCard("Hikari Manga Reader (All Settings)", "Synced live with MangaReaderScreen via AppStore") {
            Text("Reading Mode", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReaderMode.entries.forEach { m ->
                    val sel = rs.mode == m
                    val lbl = when (m) {
                        ReaderMode.WEBTOON -> "Webtoon"
                        ReaderMode.WEBTOON_GAPS -> "Gaps"
                        ReaderMode.LEFT_TO_RIGHT -> "LTR"
                        ReaderMode.RIGHT_TO_LEFT -> "RTL"
                        ReaderMode.VERTICAL -> "Vertical"
                    }
                    StudioPreviewChoiceTile(
                        title = lbl,
                        subtitle = "",
                        selected = sel,
                        modifier = Modifier.width(86.dp),
                        preview = { ReaderModeMiniPreview(m, accent, sel) },
                    ) {
                        updateReader { it.copy(mode = m) }
                    }
                }
            }

            Text("Page Background", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReaderBg.entries.forEach { bg ->
                    val (col, fg, label) = when (bg) {
                        ReaderBg.PURE_BLACK -> Triple(Color.Black, Color.White, "Black")
                        ReaderBg.DARK_GRAY -> Triple(Color(0xFF1F1F1F), Color.White, "Gray")
                        ReaderBg.CREAM -> Triple(Color(0xFFF5E6C8), Color(0xFF3E3122), "Cream")
                        ReaderBg.WHITE -> Triple(Color.White, Color(0xFF1A1A1A), "White")
                    }
                    val sel = rs.bg == bg
                    Column(
                        Modifier.weight(1f).clip(RoundedCornerShape(12.dp))
                            .background(col)
                            .border(if (sel) 2.dp else 1.dp, if (sel) accent else Color.White.copy(alpha = 0.22f), RoundedCornerShape(12.dp))
                            .clickable { updateReader { it.copy(bg = bg) } }
                            .padding(vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text("Aa", color = fg, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text(label, color = fg.copy(alpha = 0.85f), fontSize = 10.sp, maxLines = 1)
                    }
                }
            }

            Text("Image Fit", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReaderFit.entries.forEach { fit ->
                    val sel = rs.fit == fit
                    val lbl = when (fit) {
                        ReaderFit.FIT -> "Fit"
                        ReaderFit.STRETCH -> "Stretch"
                        ReaderFit.FIT_WIDTH -> "Fit W"
                        ReaderFit.FIT_HEIGHT -> "Fit H"
                        ReaderFit.ORIGINAL_SIZE -> "1:1"
                        ReaderFit.SMART_FIT -> "Smart"
                    }
                    StudioPreviewChoiceTile(
                        title = lbl,
                        subtitle = "",
                        selected = sel,
                        modifier = Modifier.width(74.dp),
                        preview = { ReaderFitMiniPreview(fit, accent, sel) },
                    ) { updateReader { it.copy(fit = fit) } }
                }
            }

            Text("Screen Orientation", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReaderOrientation.entries.forEach { o ->
                    val sel = rs.orientation == o
                    val lbl = when (o) {
                        ReaderOrientation.AUTO -> "Auto"
                        ReaderOrientation.PORTRAIT -> "Portrait"
                        ReaderOrientation.LANDSCAPE -> "Landscape"
                    }
                    StudioPreviewChoiceTile(
                        title = lbl,
                        subtitle = "",
                        selected = sel,
                        modifier = Modifier.weight(1f),
                        preview = {
                            Box(Modifier.fillMaxWidth().height(26.dp), contentAlignment = Alignment.Center) {
                                when (o) {
                                    ReaderOrientation.PORTRAIT -> Box(Modifier.size(14.dp, 22.dp).clip(RoundedCornerShape(3.dp)).border(1.5.dp, if (sel) accent else Color.White.copy(alpha = 0.6f), RoundedCornerShape(3.dp)))
                                    ReaderOrientation.LANDSCAPE -> Box(Modifier.size(26.dp, 16.dp).clip(RoundedCornerShape(3.dp)).border(1.5.dp, if (sel) accent else Color.White.copy(alpha = 0.6f), RoundedCornerShape(3.dp)))
                                    ReaderOrientation.AUTO -> Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Box(Modifier.size(11.dp, 18.dp).clip(RoundedCornerShape(2.dp)).border(1.dp, if (sel) accent else Color.White.copy(alpha = 0.55f), RoundedCornerShape(2.dp)))
                                        Box(Modifier.size(18.dp, 11.dp).clip(RoundedCornerShape(2.dp)).border(1.dp, if (sel) accent else Color.White.copy(alpha = 0.55f), RoundedCornerShape(2.dp)))
                                    }
                                }
                            }
                        },
                    ) { updateReader { it.copy(orientation = o) } }
                }
            }

            StudioSliderRow("Webtoon Side Padding", "${rs.webtoonSidePadding} dp", rs.webtoonSidePadding.toFloat(), 0f..48f) { v ->
                updateReader { it.copy(webtoonSidePadding = v.roundToInt()) }
            }
            StudioToggleRow("Keep Screen On", "Prevent screen timeout while reading", rs.keepScreenOn) { v -> updateReader { it.copy(keepScreenOn = v) } }
            StudioToggleRow("Show Page Number", "Pin current/total page badge", rs.showPageNumber) { v -> updateReader { it.copy(showPageNumber = v) } }
            StudioToggleRow("Crop White Borders", "Trim blank margins automatically", rs.cropBorders) { v -> updateReader { it.copy(cropBorders = v) } }
            StudioToggleRow("Double-Tap Zoom", "Zoom panel on double tap", rs.doubleTapZoom) { v -> updateReader { it.copy(doubleTapZoom = v) } }
            StudioToggleRow("Pinch to Zoom", "Enable two-finger zoom", rs.pinchToZoom) { v -> updateReader { it.copy(pinchToZoom = v) } }
            StudioToggleRow("Tap to Turn Pages", "Tap left/right zones to navigate", rs.tapToChangePages) { v -> updateReader { it.copy(tapToChangePages = v) } }
            StudioToggleRow("Grayscale Filter", "Render pages in black & white", rs.grayscale) { v -> updateReader { it.copy(grayscale = v) } }
            StudioToggleRow("Invert Colors", "Flip light pages to dark mode", rs.invertedColors) { v -> updateReader { it.copy(invertedColors = v) } }
            StudioToggleRow("Image Enhance", "Boost contrast & sharpness", rs.imageEnhance) { v -> updateReader { it.copy(imageEnhance = v) } }
            StudioToggleRow("Volume Key Navigation", "Flip pages using hardware volume buttons", rs.volumeKeyNav) { v -> updateReader { it.copy(volumeKeyNav = v) } }
            StudioToggleRow("Show Reading HUD", "Display chapter title & progress strip", rs.showReadingHud) { v -> updateReader { it.copy(showReadingHud = v) } }
            StudioToggleRow("Clock & Battery Overlay", "Show time & battery while reading", rs.showClockAndBattery) { v -> updateReader { it.copy(showClockAndBattery = v) } }
            StudioToggleRow("Auto-Scroll Reader", "Hands-free continuous scrolling", rs.autoScroll) { v -> updateReader { it.copy(autoScroll = v) } }
            if (rs.autoScroll) {
                StudioSliderRow("Auto-Scroll Speed", "${rs.autoScrollSpeedDp.roundToInt()} dp/s", rs.autoScrollSpeedDp, 15f..180f) { v ->
                    updateReader { it.copy(autoScrollSpeedDp = v) }
                }
            }
        }

        StudioCard("Studio Quick Manga Overrides", "Instant toggles applied directly on MangaReaderScreen") {
            StudioToggleRow("Page Gap Spacing", "Show spacing between webtoon pages", cfg.readerGapSpacing) { v -> HikariCustomStore.update { it.copy(readerGapSpacing = v) } }
            StudioToggleRow("Force Keep Screen Awake", "Override wake lock while reading", cfg.readerKeepAwake) { v -> HikariCustomStore.update { it.copy(readerKeepAwake = v) } }
            StudioToggleRow("Hands-Free Auto Cruise", "Studio smooth auto-scroll multiplier", cfg.readerAutoCruise) { v -> HikariCustomStore.update { it.copy(readerAutoCruise = v) } }
            if (cfg.readerAutoCruise) {
                StudioSliderRow("Cruise Speed", "${"%.2f".format(cfg.readerCruiseSpeed)}x", cfg.readerCruiseSpeed, 0.3f..3.0f) { v ->
                    HikariCustomStore.update { it.copy(readerCruiseSpeed = v) }
                }
            }
        }

        StudioCard("Novel Reader Typography & Theme", "Live preview — wired into NovelReaderScreen") {
            val previewFamily = when (cfg.novelFont) {
                NovelFontPreset.SERIF -> FontFamily.Serif
                NovelFontPreset.SANS -> FontFamily.SansSerif
                NovelFontPreset.MONO -> FontFamily.Monospace
                NovelFontPreset.SYSTEM -> FontFamily.Default
            }
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                    .background(Color(cfg.novelTheme.bgHex))
                    .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(14.dp))
                    .padding(14.dp),
            ) {
                Text(
                    "The lantern flickered above the quiet harbor as distant bells counted midnight.",
                    color = Color(cfg.novelTheme.textHex),
                    fontFamily = previewFamily,
                    fontSize = cfg.novelFontSizeSp.coerceIn(11f, 24f).sp,
                    lineHeight = (cfg.novelFontSizeSp.coerceIn(11f, 24f) * cfg.novelLineLeading).sp,
                    letterSpacing = cfg.novelLetterSpacing.sp,
                )
                Spacer(Modifier.height(cfg.novelParagraphGapDp.coerceIn(4f, 28f).dp))
                Text(
                    "She turned the page and stepped into the story.",
                    color = Color(cfg.novelTheme.textHex).copy(alpha = 0.85f),
                    fontFamily = previewFamily,
                    fontSize = cfg.novelFontSizeSp.coerceIn(11f, 24f).sp,
                    lineHeight = (cfg.novelFontSizeSp.coerceIn(11f, 24f) * cfg.novelLineLeading).sp,
                    letterSpacing = cfg.novelLetterSpacing.sp,
                )
            }
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NovelThemePreset.entries.forEach { t ->
                    Box(Modifier.clip(RoundedCornerShape(12.dp)).background(Color(t.bgHex))
                        .border(if (cfg.novelTheme == t) 2.dp else 1.dp, if (cfg.novelTheme == t) accent else Color.White.copy(alpha = 0.2f), RoundedCornerShape(12.dp))
                        .clickable { HikariCustomStore.update { it.copy(novelTheme = t) } }.padding(horizontal = 12.dp, vertical = 8.dp)) {
                        Text(t.label, color = Color(t.textHex), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NovelFontPreset.entries.forEach { f ->
                    val fam = when (f) {
                        NovelFontPreset.SERIF -> FontFamily.Serif
                        NovelFontPreset.SANS -> FontFamily.SansSerif
                        NovelFontPreset.MONO -> FontFamily.Monospace
                        NovelFontPreset.SYSTEM -> FontFamily.Default
                    }
                    val sel = cfg.novelFont == f
                    Column(
                        Modifier.weight(1f).clip(RoundedCornerShape(12.dp))
                            .background(if (sel) accent.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.65f))
                            .border(if (sel) 1.5.dp else 1.dp, if (sel) accent else Color.White.copy(alpha = 0.1f), RoundedCornerShape(12.dp))
                            .clickable { HikariCustomStore.update { it.copy(novelFont = f) } }
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text("Aa", fontFamily = fam, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = if (sel) accent else MaterialTheme.colorScheme.onSurface)
                        Text(f.label, fontSize = 10.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    }
                }
            }
            StudioSliderRow("Font Size", "${cfg.novelFontSizeSp.roundToInt()} sp", cfg.novelFontSizeSp, 11f..32f) { v -> HikariCustomStore.update { it.copy(novelFontSizeSp = v) } }
            StudioSliderRow("Line Leading", "${"%.2f".format(cfg.novelLineLeading)}x", cfg.novelLineLeading, 1.1f..2.4f) { v -> HikariCustomStore.update { it.copy(novelLineLeading = v) } }
            StudioSliderRow("Letter Spacing", "${"%.1f".format(cfg.novelLetterSpacing)} sp", cfg.novelLetterSpacing, -0.5f..4f) { v -> HikariCustomStore.update { it.copy(novelLetterSpacing = v) } }
            StudioSliderRow("Paragraph Gap", "${cfg.novelParagraphGapDp.roundToInt()} dp", cfg.novelParagraphGapDp, 4f..40f) { v -> HikariCustomStore.update { it.copy(novelParagraphGapDp = v) } }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 10. System & Net
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun SystemAndNetSection(cfg: HikariCustomConfig) {
    val context = LocalContext.current
    var customUa by remember(cfg.netCustomUa) { mutableStateOf(cfg.netCustomUa) }
    var customDoh by remember(cfg.netCustomDohUrl) { mutableStateOf(cfg.netCustomDohUrl) }
    var proxyHost by remember(cfg.netProxyHost) { mutableStateOf(cfg.netProxyHost) }
    var proxyPort by remember(cfg.netProxyPort) { mutableStateOf(cfg.netProxyPort.toString()) }
    var proxyUser by remember(cfg.netProxyUser) { mutableStateOf(cfg.netProxyUser) }
    var proxyPass by remember(cfg.netProxyPass) { mutableStateOf(cfg.netProxyPass) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        StudioCard("Display & Telemetry", "Live Choreographer FPS & refresh rate mode") {
            StudioToggleRow("Live FPS Counter Overlay", "Show real FPS badge in corner", cfg.liveFpsOverlay) { v -> HikariCustomStore.update { it.copy(liveFpsOverlay = v) } }
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0 to "Auto", 60 to "60Hz", 90 to "90Hz", 120 to "120Hz", 144 to "144Hz", 160 to "160Hz").forEach { (hz, lbl) ->
                    StudioChip(lbl, cfg.preferredRefreshHz == hz) {
                        HikariCustomStore.update { it.copy(preferredRefreshHz = hz) }
                        if (cfg.studioHubEnabled) (context as? Activity)?.let { applyRefreshRateHint(it, hz) }
                    }
                }
            }
        }
        StudioCard("NetShield (User-Agent, DoH & Proxy)", "Wired live into Http.kt & DohDns.kt") {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                UserAgentProfile.entries.forEach { p -> StudioChip(p.label, cfg.netUaProfile == p) { HikariCustomStore.update { it.copy(netUaProfile = p) } } }
            }
            if (cfg.netUaProfile == UserAgentProfile.CUSTOM) {
                OutlinedTextField(value = customUa, onValueChange = { customUa = it; HikariCustomStore.update { cur -> cur.copy(netCustomUa = it) } }, label = { Text("Custom User-Agent") }, modifier = Modifier.fillMaxWidth())
            }
            StudioToggleRow("Encrypted DNS (DoH)", "Override DNS via DohDns", cfg.netDohEnabled) { v ->
                HikariCustomStore.update { it.copy(netDohEnabled = v) }; runCatching { DohDns.invalidate() }
            }
            if (cfg.netDohEnabled) {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DohProviderPreset.entries.forEach { p ->
                        StudioChip(p.label, cfg.netDohProvider == p) { HikariCustomStore.update { it.copy(netDohProvider = p) }; runCatching { DohDns.invalidate() } }
                    }
                }
                if (cfg.netDohProvider == DohProviderPreset.CUSTOM) {
                    OutlinedTextField(value = customDoh, onValueChange = { customDoh = it; HikariCustomStore.update { cur -> cur.copy(netCustomDohUrl = it.trim()) } }, label = { Text("Custom DoH URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            }
            StudioToggleRow("Proxy Tunnel", "HTTP / SOCKS5 proxy via OkHttp ProxySelector", cfg.netProxyEnabled) { v -> HikariCustomStore.update { it.copy(netProxyEnabled = v) } }
            if (cfg.netProxyEnabled) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ProxyProtocolMode.entries.forEach { p -> StudioChip(p.label, cfg.netProxyProtocol == p, Modifier.weight(1f)) { HikariCustomStore.update { it.copy(netProxyProtocol = p) } } }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = proxyHost, onValueChange = { proxyHost = it; HikariCustomStore.update { cur -> cur.copy(netProxyHost = it.trim()) } }, label = { Text("Host") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = proxyPort, onValueChange = { txt -> proxyPort = txt; txt.toIntOrNull()?.coerceIn(1, 65535)?.let { port -> HikariCustomStore.update { cur -> cur.copy(netProxyPort = port) } } }, label = { Text("Port") }, singleLine = true, modifier = Modifier.width(96.dp))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = proxyUser, onValueChange = { proxyUser = it; HikariCustomStore.update { cur -> cur.copy(netProxyUser = it) } }, label = { Text("User (optional)") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = proxyPass, onValueChange = { proxyPass = it; HikariCustomStore.update { cur -> cur.copy(netProxyPass = it) } }, label = { Text("Password") }, singleLine = true, modifier = Modifier.weight(1f))
                }
            }
        }
        StudioCard("Downloads (Transfer Vault)", "Wired live into DownloadsRepository & DownloadEngine") {
            StudioSliderRow("Parallel Queue Cap", "${cfg.dlParallelLimit} jobs", cfg.dlParallelLimit.toFloat(), 1f..10f) { v -> HikariCustomStore.update { it.copy(dlParallelLimit = v.roundToInt()) } }
            StudioSliderRow("HLS Stream Lanes", "${cfg.dlHlsLanes} threads", cfg.dlHlsLanes.toFloat(), 1f..16f) { v -> HikariCustomStore.update { it.copy(dlHlsLanes = v.roundToInt()) } }
            StudioSliderRow("File Split Streams", "${cfg.dlFileSplitStreams} parts", cfg.dlFileSplitStreams.toFloat(), 1f..16f) { v -> HikariCustomStore.update { it.copy(dlFileSplitStreams = v.roundToInt()) } }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 11. ALL 13 REAL Launcher Icon Previews (fixed disabled aliases!) + Snapshots
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun IconsAndSnapshotsSection(cfg: HikariCustomConfig) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val snapshots by HikariCustomStore.snapshots.collectAsState()
    var snapName by remember { mutableStateOf("") }
    var importJson by remember { mutableStateOf("") }
    var activeIconId by remember {
        mutableStateOf(
            HIKARI_LAUNCHER_ICONS.firstOrNull { opt ->
                runCatching {
                    val state = context.packageManager.getComponentEnabledSetting(
                        android.content.ComponentName(context.packageName, opt.aliasClass),
                    )
                    state == android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                }.getOrDefault(false)
            }?.id ?: "sakura",
        )
    }
    val accent = MaterialTheme.colorScheme.primary

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        StudioCard("Launcher Icon Picker (13 Icons)", "All 13 icons loaded directly from app mipmaps") {
            HIKARI_LAUNCHER_ICONS.chunked(3).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { opt ->
                        val selected = activeIconId == opt.id
                        val iconBmp = remember(opt.mipmapRes) { loadLauncherIconBitmap(context, opt, 144) }
                        Column(
                            Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (selected) accent.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.55f))
                                .border(if (selected) 2.dp else 1.dp, if (selected) accent else Color.White.copy(alpha = 0.1f), RoundedCornerShape(16.dp))
                                .clickable {
                                    activeIconId = opt.id
                                    val ok = HikariCustomStore.switchLauncherIcon(context, opt)
                                    Toast.makeText(context, if (ok) "Icon changed to ${opt.label}" else "Could not switch icon", Toast.LENGTH_SHORT).show()
                                }
                                .padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            if (iconBmp != null) {
                                Image(
                                    bitmap = iconBmp,
                                    contentDescription = opt.label,
                                    modifier = Modifier.size(56.dp).clip(RoundedCornerShape(14.dp)),
                                )
                            } else {
                                Box(Modifier.size(56.dp).clip(RoundedCornerShape(14.dp)).background(accent.copy(alpha = 0.25f)), contentAlignment = Alignment.Center) {
                                    Text(opt.label.take(1), fontWeight = FontWeight.Black, fontSize = 20.sp)
                                }
                            }
                            Text(opt.label, fontSize = 11.5.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, maxLines = 1, textAlign = TextAlign.Center, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
        StudioCard("Snapshot Archive", "Save, restore, copy & import full config JSON") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(value = snapName, onValueChange = { snapName = it }, label = { Text("Snapshot Name") }, singleLine = true, modifier = Modifier.weight(1f))
                Button(onClick = {
                    val saved = HikariCustomStore.saveSnapshot(snapName)
                    snapName = ""
                    Toast.makeText(context, "Saved \"${saved.name}\"", Toast.LENGTH_SHORT).show()
                }) { Text("Save") }
            }
            OutlinedButton(onClick = {
                clipboard.setText(AnnotatedString(HikariCustomStore.exportJson(cfg)))
                Toast.makeText(context, "Studio JSON copied", Toast.LENGTH_SHORT).show()
            }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.ContentCopy, null, Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Copy JSON")
            }
            OutlinedTextField(value = importJson, onValueChange = { importJson = it }, label = { Text("Paste JSON to Import") }, maxLines = 4, modifier = Modifier.fillMaxWidth())
            if (importJson.isNotBlank()) {
                Button(onClick = {
                    val ok = HikariCustomStore.importJson(importJson)
                    Toast.makeText(context, if (ok) "Build imported!" else "Invalid JSON", Toast.LENGTH_SHORT).show()
                    if (ok) importJson = ""
                }, modifier = Modifier.fillMaxWidth()) { Text("Import Build JSON") }
            }
            snapshots.forEach { snap ->
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)).padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(snap.name, modifier = Modifier.weight(1f), fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                    OutlinedButton(onClick = { HikariCustomStore.loadSnapshot(snap); Toast.makeText(context, "Restored \"${snap.name}\"", Toast.LENGTH_SHORT).show() }) { Text("Apply", fontSize = 12.sp) }
                    IconButton(onClick = { HikariCustomStore.deleteSnapshot(snap.id) }) { Icon(Icons.Filled.Delete, "Delete", Modifier.size(18.dp)) }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Wireframe Mini-Previews
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun NativeHeroMiniPreview(key: String, accent: Color, selected: Boolean) {
    val hi = if (selected) accent else Color.White.copy(alpha = 0.35f)
    Box(
        Modifier.size(width = 66.dp, height = 46.dp).clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF0A0D14))
            .border(1.dp, hi.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
            .padding(4.dp),
        contentAlignment = Alignment.Center,
    ) {
        when (key) {
            HeroStyles.IMMERSIVE2 -> Box(Modifier.fillMaxSize().clip(RoundedCornerShape(4.dp)).background(Brush.verticalGradient(listOf(hi.copy(alpha = 0.55f), Color.Transparent))), contentAlignment = Alignment.BottomCenter) {
                Row(Modifier.padding(bottom = 3.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    Box(Modifier.size(18.dp, 6.dp).clip(RoundedCornerShape(50)).background(hi))
                    Box(Modifier.size(6.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.4f)))
                    Box(Modifier.size(6.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.4f)))
                }
            }
            HeroStyles.IMMERSIVE -> Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                Box(Modifier.width(30.dp).height(5.dp).clip(RoundedCornerShape(2.dp)).background(Color.White.copy(alpha = 0.75f)))
                Spacer(Modifier.height(3.dp))
                Box(Modifier.width(20.dp).height(6.dp).clip(RoundedCornerShape(50)).background(hi))
                Spacer(Modifier.height(3.dp))
            }
            HeroStyles.CAROUSEL -> Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.width(8.dp).fillMaxHeight(0.8f).clip(RoundedCornerShape(2.dp)).background(Color.White.copy(alpha = 0.2f)))
                Box(Modifier.weight(1f).fillMaxHeight(0.9f).clip(RoundedCornerShape(4.dp)).background(hi.copy(alpha = 0.5f)))
                Box(Modifier.width(8.dp).fillMaxHeight(0.8f).clip(RoundedCornerShape(2.dp)).background(Color.White.copy(alpha = 0.2f)))
            }
            HeroStyles.SPOTLIGHT -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(3.dp)).background(hi.copy(alpha = 0.5f)))
                Box(Modifier.fillMaxWidth(0.7f).height(3.dp).clip(RoundedCornerShape(2.dp)).background(Color.White.copy(alpha = 0.6f)))
                Box(Modifier.fillMaxWidth(0.9f).height(3.dp).clip(RoundedCornerShape(2.dp)).background(Color.White.copy(alpha = 0.25f)))
            }
            HeroStyles.COMPACT -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Box(Modifier.fillMaxWidth().height(12.dp).clip(RoundedCornerShape(3.dp)).background(hi.copy(alpha = 0.55f)))
                Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    repeat(3) { Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(2.dp)).background(Color.White.copy(alpha = 0.2f))) }
                }
            }
            else -> Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.width(18.dp).fillMaxHeight(0.9f).clip(RoundedCornerShape(3.dp)).background(hi.copy(alpha = 0.6f)))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Box(Modifier.fillMaxWidth(0.9f).height(4.dp).clip(RoundedCornerShape(2.dp)).background(Color.White.copy(alpha = 0.7f)))
                    Box(Modifier.fillMaxWidth(0.6f).height(3.dp).clip(RoundedCornerShape(2.dp)).background(Color.White.copy(alpha = 0.35f)))
                    Box(Modifier.width(18.dp).height(5.dp).clip(RoundedCornerShape(50)).background(hi))
                }
            }
        }
    }
}

@Composable
private fun DetailHeaderNativeMiniPreview(key: String, accent: Color, selected: Boolean) {
    val hi = if (selected) accent else Color.White.copy(alpha = 0.35f)
    Column(
        Modifier.size(width = 66.dp, height = 46.dp).clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF0A0D14))
            .border(1.dp, hi.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
            .padding(4.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        when (key) {
            DetailHeroStyles.WIDE -> {
                Box(Modifier.fillMaxWidth().weight(1.3f).clip(RoundedCornerShape(3.dp)).background(Brush.verticalGradient(listOf(hi.copy(alpha = 0.6f), Color.Transparent))))
                Box(Modifier.fillMaxWidth(0.55f).height(4.dp).clip(RoundedCornerShape(2.dp)).background(Color.White.copy(alpha = 0.7f)))
                Box(Modifier.width(22.dp).height(5.dp).clip(RoundedCornerShape(50)).background(hi))
            }
            DetailHeroStyles.SIDE -> Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.width(18.dp).fillMaxHeight(0.9f).clip(RoundedCornerShape(3.dp)).background(hi.copy(alpha = 0.6f)))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Box(Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)).background(Color.White.copy(alpha = 0.65f)))
                    Box(Modifier.fillMaxWidth(0.7f).height(3.dp).clip(RoundedCornerShape(2.dp)).background(Color.White.copy(alpha = 0.3f)))
                    Box(Modifier.width(20.dp).height(5.dp).clip(RoundedCornerShape(50)).background(hi))
                }
            }
            DetailHeroStyles.TALL -> {
                Box(Modifier.fillMaxWidth().weight(1.9f).clip(RoundedCornerShape(4.dp)).background(Brush.verticalGradient(listOf(hi.copy(alpha = 0.65f), hi.copy(alpha = 0.1f)))))
                Box(Modifier.fillMaxWidth(0.5f).height(4.dp).clip(RoundedCornerShape(2.dp)).background(Color.White.copy(alpha = 0.7f)))
            }
            DetailHeroStyles.POSTER -> Box(Modifier.fillMaxSize().clip(RoundedCornerShape(4.dp)).background(hi.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
                Box(Modifier.size(18.dp, 26.dp).clip(RoundedCornerShape(3.dp)).background(hi.copy(alpha = 0.7f)).border(1.dp, Color.White.copy(alpha = 0.4f), RoundedCornerShape(3.dp)))
            }
            else -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
                Box(Modifier.fillMaxWidth(0.75f).height(6.dp).clip(RoundedCornerShape(2.dp)).background(Color.White.copy(alpha = 0.8f)))
                Spacer(Modifier.height(4.dp))
                Box(Modifier.fillMaxWidth(0.5f).height(4.dp).clip(RoundedCornerShape(2.dp)).background(Color.White.copy(alpha = 0.35f)))
                Spacer(Modifier.height(4.dp))
                Box(Modifier.width(24.dp).height(6.dp).clip(RoundedCornerShape(50)).background(hi))
            }
        }
    }
}

@Composable
private fun HomeStyleMiniPreview(style: HomeInterfaceStyle, accent: Color, selected: Boolean) {
    val hi = if (selected) accent else Color.White.copy(alpha = 0.35f)
    Column(
        Modifier.size(width = 62.dp, height = 44.dp).clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF0A0D14))
            .border(1.dp, hi.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
            .padding(4.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        when (style) {
            HomeInterfaceStyle.DEFAULT -> {
                Box(Modifier.fillMaxWidth().weight(1.2f).clip(RoundedCornerShape(3.dp)).background(hi.copy(alpha = 0.35f)))
                Row(Modifier.fillMaxWidth().weight(0.8f), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    repeat(3) { Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(2.dp)).background(Color.White.copy(alpha = 0.2f))) }
                }
            }
            HomeInterfaceStyle.SPOTLIGHT_SIMPLE -> {
                Box(Modifier.fillMaxWidth().weight(1.4f), contentAlignment = Alignment.Center) {
                    Box(Modifier.size(width = 24.dp, height = 22.dp).clip(RoundedCornerShape(3.dp)).background(hi.copy(alpha = 0.55f)))
                }
                Box(Modifier.align(Alignment.CenterHorizontally).width(30.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(Color.White.copy(alpha = 0.45f)))
            }
            HomeInterfaceStyle.AURA_GLASS -> {
                Box(Modifier.fillMaxWidth().weight(1.5f).clip(RoundedCornerShape(4.dp)).background(Brush.verticalGradient(listOf(hi.copy(alpha = 0.5f), Color.Transparent))), contentAlignment = Alignment.BottomCenter) {
                    Row(Modifier.padding(bottom = 3.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        Box(Modifier.size(16.dp, 5.dp).clip(RoundedCornerShape(50)).background(hi))
                        Box(Modifier.size(10.dp, 5.dp).clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.35f)))
                    }
                }
            }
            HomeInterfaceStyle.MODERN_HUB -> {
                Box(Modifier.fillMaxWidth().weight(1.6f).clip(RoundedCornerShape(4.dp)).background(Brush.verticalGradient(listOf(hi.copy(alpha = 0.6f), hi.copy(alpha = 0.12f)))))
                Row(Modifier.fillMaxWidth().height(7.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    repeat(3) { Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(2.dp)).background(Color.White.copy(alpha = 0.25f))) }
                }
            }
            HomeInterfaceStyle.CLASSIC -> {
                Box(Modifier.fillMaxWidth().height(11.dp).clip(RoundedCornerShape(3.dp)).background(hi.copy(alpha = 0.42f)))
                Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    repeat(3) { Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(2.dp)).background(Color.White.copy(alpha = 0.22f))) }
                }
            }
        }
    }
}

@Composable
private fun TvLayoutMiniPreview(style: TvHomeLayoutStyle, accent: Color, selected: Boolean) {
    val hi = if (selected) accent else Color.White.copy(alpha = 0.32f)
    Box(
        Modifier.size(width = 68.dp, height = 44.dp).clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF0A0D14))
            .border(1.dp, hi.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
            .padding(4.dp),
    ) {
        when (style) {
            TvHomeLayoutStyle.MODERN -> {
                Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    Column(Modifier.width(8.dp).fillMaxHeight(), verticalArrangement = Arrangement.SpaceEvenly, horizontalAlignment = Alignment.CenterHorizontally) {
                        repeat(4) { Box(Modifier.size(4.dp).clip(CircleShape).background(if (it == 0) hi else Color.White.copy(alpha = 0.3f))) }
                    }
                    Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Box(Modifier.fillMaxWidth().weight(1.2f).clip(RoundedCornerShape(3.dp)).background(hi.copy(alpha = 0.42f)))
                        Row(Modifier.fillMaxWidth().weight(0.8f), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            repeat(3) { Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(2.dp)).background(Color.White.copy(alpha = 0.22f))) }
                        }
                    }
                }
            }
            TvHomeLayoutStyle.CLASSIC -> {
                Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Box(Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(2.dp)).background(Color.White.copy(alpha = 0.22f)))
                    Box(Modifier.fillMaxWidth().weight(1.1f).clip(RoundedCornerShape(3.dp)).background(hi.copy(alpha = 0.35f)))
                    Row(Modifier.fillMaxWidth().weight(0.8f), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        repeat(3) { Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(2.dp)).background(Color.White.copy(alpha = 0.22f))) }
                    }
                }
            }
            TvHomeLayoutStyle.GRID -> {
                Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    Box(Modifier.width(8.dp).fillMaxHeight().clip(RoundedCornerShape(2.dp)).background(Color.White.copy(alpha = 0.16f)))
                    Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        repeat(2) {
                            Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                repeat(4) { Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(2.dp)).background(hi.copy(alpha = 0.3f))) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsStyleMiniPreview(style: TvSettingsStyle, accent: Color, selected: Boolean) {
    val hi = if (selected) accent else Color.White.copy(alpha = 0.35f)
    Column(
        Modifier.fillMaxWidth().height(34.dp).clip(RoundedCornerShape(6.dp))
            .background(Color(0xFF0A0D14))
            .padding(4.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        when (style) {
            TvSettingsStyle.DEFAULT -> repeat(2) {
                Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(3.dp)).background(hi.copy(alpha = 0.24f)).border(0.5.dp, hi.copy(alpha = 0.45f), RoundedCornerShape(3.dp)))
            }
            TvSettingsStyle.MINIMAL -> repeat(3) {
                Box(Modifier.fillMaxWidth().height(2.dp).background(Color.White.copy(alpha = 0.35f)))
            }
            TvSettingsStyle.TOP_BAR -> {
                Box(Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)).background(hi))
                Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(3.dp)).background(Color.White.copy(alpha = 0.14f)))
            }
        }
    }
}

@Composable
private fun NavBarStyleMiniPreview(preset: NavBarStylePreset, accent: Color, selected: Boolean) {
    val hi = if (selected) accent else Color.White.copy(alpha = 0.42f)
    Box(
        Modifier.size(width = 76.dp, height = 34.dp).clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF0A0D14))
            .padding(horizontal = if (preset == NavBarStylePreset.EDGE_DOCK) 0.dp else 4.dp, vertical = 4.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        when (preset) {
            NavBarStylePreset.HIKARI -> Row(
                Modifier.fillMaxWidth().height(16.dp).clip(RoundedCornerShape(50)).background(Color(0xFF1A1F2C)).padding(horizontal = 5.dp),
                horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(5.dp).clip(CircleShape).background(hi))
                    Box(Modifier.width(8.dp).height(1.5.dp).background(hi))
                }
                repeat(3) { Box(Modifier.size(4.5.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.35f))) }
            }
            NavBarStylePreset.AURA_GLASS -> Row(
                Modifier.fillMaxWidth().height(18.dp).clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.10f)).border(0.8.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(50)).padding(horizontal = 3.dp),
                horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(14.dp, 12.dp).clip(RoundedCornerShape(50)).background(hi.copy(alpha = 0.35f)).border(0.8.dp, hi, RoundedCornerShape(50)))
                repeat(3) { Box(Modifier.size(4.5.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.35f))) }
            }
            NavBarStylePreset.DYNAMIC_CAPSULE -> Row(
                Modifier.fillMaxWidth().height(17.dp).clip(RoundedCornerShape(50)).background(Color(0xFF1A1F2C)).padding(horizontal = 3.dp),
                horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(20.dp, 10.dp).clip(RoundedCornerShape(50)).background(hi))
                repeat(3) { Box(Modifier.size(4.5.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.35f))) }
            }
            NavBarStylePreset.EDGE_DOCK -> Column(Modifier.fillMaxWidth().background(Color(0xFF161B26))) {
                Box(Modifier.fillMaxWidth().height(2.dp).padding(start = 6.dp)) {
                    Box(Modifier.width(14.dp).height(2.dp).background(hi))
                }
                Row(Modifier.fillMaxWidth().height(15.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(5.dp).clip(CircleShape).background(hi))
                    repeat(3) { Box(Modifier.size(4.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.35f))) }
                }
            }
            NavBarStylePreset.ORBIT_ORB -> Box(Modifier.fillMaxWidth().height(24.dp), contentAlignment = Alignment.BottomCenter) {
                Row(
                    Modifier.fillMaxWidth().height(15.dp).clip(RoundedCornerShape(50)).background(Color(0xFF1A1F2C)).padding(horizontal = 6.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically,
                ) {
                    Spacer(Modifier.size(10.dp))
                    repeat(3) { Box(Modifier.size(4.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.35f))) }
                }
                Box(
                    Modifier.align(Alignment.TopStart).padding(start = 7.dp).size(13.dp).clip(CircleShape).background(hi).border(1.5.dp, Color(0xFF0A0D14), CircleShape),
                )
            }
            NavBarStylePreset.AURORA_CREST -> Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(4.dp).clip(CircleShape).background(hi))
                Box(Modifier.fillMaxWidth().height(15.dp).clip(RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp, bottomStart = 6.dp, bottomEnd = 6.dp)).background(Color(0xFF1A1F2C)).border(0.8.dp, hi.copy(alpha = 0.5f), RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp, bottomStart = 6.dp, bottomEnd = 6.dp))) {
                    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(5.dp).clip(CircleShape).background(hi))
                        repeat(3) { Box(Modifier.size(4.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.35f))) }
                    }
                }
            }
            NavBarStylePreset.SPLIT_DOCK -> Row(Modifier.fillMaxWidth().height(16.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(
                    Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(50)).background(Color(0xFF1A1F2C)).padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(8.dp, 8.dp).clip(CircleShape).background(hi))
                    repeat(2) { Box(Modifier.size(4.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.35f))) }
                }
                Box(Modifier.size(16.dp).clip(CircleShape).background(Color(0xFF1A1F2C)).border(0.8.dp, hi, CircleShape))
            }
        }
    }
}

@Composable
private fun CarouselMiniPreview(preset: CarouselStylePreset, accent: Color, selected: Boolean) {
    val hi = if (selected) accent else Color.White.copy(alpha = 0.35f)
    Row(
        Modifier.fillMaxWidth().height(26.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        when (preset) {
            CarouselStylePreset.AIR_PARALLAX -> Box(Modifier.size(48.dp, 20.dp).clip(RoundedCornerShape(4.dp)).background(hi.copy(alpha = 0.45f)))
            CarouselStylePreset.ANGLED_FAN -> {
                Box(Modifier.size(12.dp, 16.dp).clip(RoundedCornerShape(3.dp)).background(Color.White.copy(alpha = 0.25f)))
                Box(Modifier.size(20.dp, 22.dp).clip(RoundedCornerShape(4.dp)).background(hi.copy(alpha = 0.6f)))
                Box(Modifier.size(12.dp, 16.dp).clip(RoundedCornerShape(3.dp)).background(Color.White.copy(alpha = 0.25f)))
            }
            CarouselStylePreset.STACKED_DECK -> Box(Modifier.size(34.dp, 22.dp).clip(RoundedCornerShape(4.dp)).background(hi.copy(alpha = 0.55f)).border(1.dp, Color.White.copy(alpha = 0.3f), RoundedCornerShape(4.dp)))
            CarouselStylePreset.FLAT_BANNER -> Box(Modifier.size(52.dp, 12.dp).clip(RoundedCornerShape(3.dp)).background(hi.copy(alpha = 0.4f)))
        }
    }
}

@Composable
private fun ReaderModeMiniPreview(mode: ReaderMode, accent: Color, selected: Boolean) {
    val hi = if (selected) accent else Color.White.copy(alpha = 0.38f)
    Box(
        Modifier.fillMaxWidth().height(34.dp).clip(RoundedCornerShape(6.dp))
            .background(Color(0xFF0A0D14))
            .padding(4.dp),
        contentAlignment = Alignment.Center,
    ) {
        when (mode) {
            ReaderMode.WEBTOON -> Column(Modifier.width(20.dp).fillMaxHeight()) {
                Box(Modifier.fillMaxWidth().weight(1f).background(hi.copy(alpha = 0.5f)))
                Box(Modifier.fillMaxWidth().weight(1f).background(hi.copy(alpha = 0.3f)))
            }
            ReaderMode.WEBTOON_GAPS -> Column(Modifier.width(20.dp).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Box(Modifier.fillMaxWidth().weight(1f).background(hi.copy(alpha = 0.55f)))
                Box(Modifier.fillMaxWidth().weight(1f).background(hi.copy(alpha = 0.4f)))
            }
            ReaderMode.LEFT_TO_RIGHT -> Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(16.dp, 24.dp).clip(RoundedCornerShape(2.dp)).background(hi.copy(alpha = 0.55f)))
                Text("→", fontSize = 10.sp, color = hi, fontWeight = FontWeight.Bold)
                Box(Modifier.size(14.dp, 20.dp).clip(RoundedCornerShape(2.dp)).background(Color.White.copy(alpha = 0.2f)))
            }
            ReaderMode.RIGHT_TO_LEFT -> Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(14.dp, 20.dp).clip(RoundedCornerShape(2.dp)).background(Color.White.copy(alpha = 0.2f)))
                Text("←", fontSize = 10.sp, color = hi, fontWeight = FontWeight.Bold)
                Box(Modifier.size(16.dp, 24.dp).clip(RoundedCornerShape(2.dp)).background(hi.copy(alpha = 0.55f)))
            }
            ReaderMode.VERTICAL -> Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Box(Modifier.size(20.dp, 10.dp).clip(RoundedCornerShape(2.dp)).background(hi.copy(alpha = 0.55f)))
                Box(Modifier.size(20.dp, 10.dp).clip(RoundedCornerShape(2.dp)).background(Color.White.copy(alpha = 0.24f)))
            }
        }
    }
}

@Composable
private fun ReaderFitMiniPreview(fit: ReaderFit, accent: Color, selected: Boolean) {
    val hi = if (selected) accent else Color.White.copy(alpha = 0.42f)
    Box(
        Modifier.size(width = 36.dp, height = 26.dp).clip(RoundedCornerShape(4.dp))
            .background(Color(0xFF0A0D14))
            .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(4.dp)),
        contentAlignment = Alignment.Center,
    ) {
        when (fit) {
            ReaderFit.FIT -> Box(Modifier.size(16.dp, 20.dp).background(hi.copy(alpha = 0.55f)))
            ReaderFit.STRETCH -> Box(Modifier.fillMaxSize().background(hi.copy(alpha = 0.45f)))
            ReaderFit.FIT_WIDTH -> Box(Modifier.fillMaxWidth().height(16.dp).background(hi.copy(alpha = 0.55f)))
            ReaderFit.FIT_HEIGHT -> Box(Modifier.width(14.dp).fillMaxHeight().background(hi.copy(alpha = 0.55f)))
            ReaderFit.ORIGINAL_SIZE -> Box(Modifier.size(10.dp, 10.dp).background(hi.copy(alpha = 0.65f)))
            ReaderFit.SMART_FIT -> Box(Modifier.size(22.dp, 18.dp).border(1.dp, hi, RoundedCornerShape(2.dp)).padding(2.dp).background(hi.copy(alpha = 0.4f)))
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Shared Studio UI primitives
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun SectionCard(title: String, subtitle: String? = null, content: @Composable ColumnScope.() -> Unit) {
    StudioCard(title = title, subtitle = subtitle, content = content)
}

@Composable
private fun PreviewOptionCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    preview: @Composable () -> Unit,
    onClick: () -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    val isExpr = com.hikari.app.ui.theme.isExpressiveUi()
    val cardBorder = if (selected) accent else if (isExpr) Color.Transparent else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    Column(
        modifier
            .clip(RoundedCornerShape(if (isExpr) 20.dp else 16.dp))
            .background(if (selected) accent.copy(alpha = 0.16f) else if (isExpr) MaterialTheme.colorScheme.surfaceContainer else MaterialTheme.colorScheme.surface.copy(alpha = 0.55f))
            .border(if (selected) 1.5.dp else 1.dp, cardBorder, RoundedCornerShape(if (isExpr) 20.dp else 16.dp))
            .clickable(onClick = onClick)
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        preview()
        Text(title, fontWeight = FontWeight.Bold, fontSize = 12.sp, lineHeight = 15.sp, maxLines = 2, textAlign = TextAlign.Center)
        if (subtitle.isNotBlank()) {
            Text(
                subtitle,
                fontSize = 10.sp,
                lineHeight = 12.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 4,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun MangaUiSection(cfg: HikariCustomConfig) {
    val accent = MaterialTheme.colorScheme.primary
    SectionCard("Manga UI (Browse, Catalog & Detail)", "Applies across extensions list, Popular/Latest catalog & chapters") {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            MangaUiTemplate.entries.chunked(2).forEach { pair ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEach { tpl ->
                        val sel = cfg.mangaUiTemplate == tpl
                        val hi = if (sel) accent else Color.White.copy(alpha = 0.32f)
                        PreviewOptionCard(
                            title = tpl.label,
                            subtitle = tpl.subtitle,
                            selected = sel,
                            modifier = Modifier.weight(1f),
                            preview = {
                                Box(Modifier.fillMaxWidth().height(56.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFF0C1016)).padding(5.dp)) {
                                    when (tpl) {
                                        MangaUiTemplate.COVER_GRID -> Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                            repeat(3) { Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(4.dp)).background(hi.copy(alpha = 0.45f))) }
                                        }
                                        MangaUiTemplate.SHELF_DECK -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                repeat(3) { Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(5.dp)).background(hi.copy(alpha = 0.55f))) }
                                            }
                                            Box(Modifier.fillMaxWidth().height(12.dp).clip(RoundedCornerShape(50)).background(hi.copy(alpha = 0.25f)))
                                        }
                                        MangaUiTemplate.EDITORIAL_MAG -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            repeat(3) {
                                                Row(Modifier.fillMaxWidth().weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    Box(Modifier.size(10.dp, 12.dp).background(hi.copy(alpha = 0.7f)))
                                                    Box(Modifier.weight(1f).height(4.dp).background(hi.copy(alpha = 0.32f)))
                                                }
                                            }
                                        }
                                        MangaUiTemplate.GLASS_CARDS -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            repeat(2) { Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(8.dp)).background(hi.copy(alpha = 0.2f)).border(0.8.dp, hi.copy(alpha = 0.6f), RoundedCornerShape(8.dp))) }
                                        }
                                        MangaUiTemplate.COMPACT_INDEX -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            repeat(4) { Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(3.dp)).background(hi.copy(alpha = 0.28f))) }
                                        }
                                        MangaUiTemplate.CLASSIC -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            repeat(2) {
                                                Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    Box(Modifier.size(18.dp).clip(RoundedCornerShape(4.dp)).background(hi.copy(alpha = 0.55f)))
                                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                        Box(Modifier.fillMaxWidth(0.7f).height(4.dp).background(hi.copy(alpha = 0.5f)))
                                                        Box(Modifier.fillMaxWidth(0.45f).height(4.dp).background(hi.copy(alpha = 0.25f)))
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            },
                        ) { HikariCustomStore.update { it.copy(mangaUiTemplate = tpl) } }
                    }
                }
            }
        }
    }
}

@Composable
private fun TelegramUiSection(cfg: HikariCustomConfig) {
    val accent = MaterialTheme.colorScheme.primary
    SectionCard("Telegram UI (6 Layouts)", "Transforms chats & public channel lists") {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            TelegramUiTemplate.entries.chunked(2).forEach { pair ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEach { tpl ->
                        val sel = cfg.telegramUiTemplate == tpl
                        val hi = if (sel) accent else Color.White.copy(alpha = 0.32f)
                        PreviewOptionCard(
                            title = tpl.label,
                            subtitle = tpl.subtitle,
                            selected = sel,
                            modifier = Modifier.weight(1f),
                            preview = {
                                Box(Modifier.fillMaxWidth().height(56.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFF0C1016)).padding(5.dp)) {
                                    when (tpl) {
                                        TelegramUiTemplate.CHANNEL_GRID,
                                        TelegramUiTemplate.MEDIA_MOSAIC -> Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            repeat(2) { Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(if (tpl == TelegramUiTemplate.MEDIA_MOSAIC) 3.dp else 10.dp)).background(hi.copy(alpha = 0.38f))) }
                                        }
                                        TelegramUiTemplate.FEED_STREAM -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Box(Modifier.fillMaxWidth().weight(1.3f).clip(RoundedCornerShape(6.dp)).background(hi.copy(alpha = 0.45f)))
                                            Box(Modifier.fillMaxWidth(0.75f).height(5.dp).clip(RoundedCornerShape(3.dp)).background(hi.copy(alpha = 0.65f)))
                                        }
                                        TelegramUiTemplate.COMPACT_INBOX -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            repeat(4) { Box(Modifier.fillMaxWidth().weight(1f).background(hi.copy(alpha = 0.25f))) }
                                        }
                                        TelegramUiTemplate.GLASS_VAULT -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            repeat(2) { Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(10.dp)).background(hi.copy(alpha = 0.22f)).border(0.8.dp, hi.copy(alpha = 0.6f), RoundedCornerShape(10.dp))) }
                                        }
                                        TelegramUiTemplate.CLASSIC -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            repeat(3) {
                                                Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                                    Box(Modifier.size(10.dp).clip(CircleShape).background(hi.copy(alpha = 0.6f)))
                                                    Box(Modifier.weight(1f).height(4.dp).background(hi.copy(alpha = 0.32f)))
                                                }
                                            }
                                        }
                                    }
                                }
                            },
                        ) { HikariCustomStore.update { it.copy(telegramUiTemplate = tpl) } }
                    }
                }
            }
        }
    }
}

@Composable
private fun MyStuffUiSection(cfg: HikariCustomConfig) {
    val accent = MaterialTheme.colorScheme.primary
    SectionCard("My Stuff UI (6 Layouts)", "Library, History & Downloads tab chrome") {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            MyStuffUiTemplate.entries.chunked(2).forEach { pair ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEach { tpl ->
                        val sel = cfg.myStuffUiTemplate == tpl
                        val hi = if (sel) accent else Color.White.copy(alpha = 0.32f)
                        PreviewOptionCard(
                            title = tpl.label,
                            subtitle = tpl.subtitle,
                            selected = sel,
                            modifier = Modifier.weight(1f),
                            preview = {
                                Box(Modifier.fillMaxWidth().height(56.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFF0C1016)).padding(5.dp)) {
                                    when (tpl) {
                                        MyStuffUiTemplate.DASHBOARD_CARDS -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Row(Modifier.fillMaxWidth().height(16.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                repeat(3) { Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(4.dp)).background(hi.copy(alpha = 0.48f))) }
                                            }
                                            Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(4.dp)).background(hi.copy(alpha = 0.2f)))
                                        }
                                        MyStuffUiTemplate.WALL_POSTERS -> Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                            repeat(3) { Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(3.dp)).background(hi.copy(alpha = 0.45f))) }
                                        }
                                        MyStuffUiTemplate.EDITORIAL_SHELF -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Box(Modifier.width(34.dp).height(6.dp).background(hi.copy(alpha = 0.8f)))
                                            Box(Modifier.fillMaxWidth().height(1.dp).background(hi.copy(alpha = 0.35f)))
                                            Box(Modifier.fillMaxWidth().weight(1f).background(hi.copy(alpha = 0.2f)))
                                        }
                                        MyStuffUiTemplate.COMPACT_LEDGER -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Box(Modifier.fillMaxWidth(0.7f).height(6.dp).background(hi.copy(alpha = 0.45f)))
                                            repeat(3) { Box(Modifier.fillMaxWidth().weight(1f).background(hi.copy(alpha = 0.22f))) }
                                        }
                                        MyStuffUiTemplate.GLASS_HUB -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Box(Modifier.fillMaxWidth().height(14.dp).clip(RoundedCornerShape(50)).background(hi.copy(alpha = 0.25f)).border(0.8.dp, hi, RoundedCornerShape(50)))
                                            Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(8.dp)).background(hi.copy(alpha = 0.16f)))
                                        }
                                        MyStuffUiTemplate.CLASSIC -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Box(Modifier.fillMaxWidth().height(11.dp).clip(RoundedCornerShape(50)).background(hi.copy(alpha = 0.4f)))
                                            Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                repeat(2) { Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(4.dp)).background(hi.copy(alpha = 0.25f))) }
                                            }
                                        }
                                    }
                                }
                            },
                        ) { HikariCustomStore.update { it.copy(myStuffUiTemplate = tpl) } }
                    }
                }
            }
        }
    }
}


@Composable
private fun UpcomingUiSection(cfg: HikariCustomConfig) {
    val accent = MaterialTheme.colorScheme.primary
    SectionCard("Upcoming UI (6 Redesigns + Classic)", "Applies to the Upcoming tab — Anime, Movies & Series calendars") {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            UpcomingUiTemplate.entries.chunked(2).forEach { pair ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEach { tpl ->
                        val sel = cfg.upcomingUiTemplate == tpl
                        val hi = if (sel) accent else Color.White.copy(alpha = 0.32f)
                        PreviewOptionCard(
                            title = tpl.label,
                            subtitle = tpl.subtitle,
                            selected = sel,
                            modifier = Modifier.weight(1f),
                            preview = {
                                Box(Modifier.fillMaxWidth().height(58.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFF0C1016)).padding(5.dp)) {
                                    when (tpl) {
                                        UpcomingUiTemplate.SPOTLIGHT_DECK -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Box(Modifier.fillMaxWidth().weight(1.4f).clip(RoundedCornerShape(6.dp)).background(hi.copy(alpha = 0.5f))) {
                                                Box(Modifier.align(Alignment.BottomStart).padding(4.dp).width(30.dp).height(4.dp).background(hi.copy(alpha = 0.95f)))
                                            }
                                            Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                repeat(4) { Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(3.dp)).background(hi.copy(alpha = 0.26f))) }
                                            }
                                        }
                                        UpcomingUiTemplate.POSTER_WALL -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            repeat(2) {
                                                Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                    repeat(3) { Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(3.dp)).background(hi.copy(alpha = 0.42f))) }
                                                }
                                            }
                                        }
                                        UpcomingUiTemplate.TIMELINE_RAIL -> Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                            Box(Modifier.width(3.dp).fillMaxHeight().padding(vertical = 2.dp).background(hi.copy(alpha = 0.55f)))
                                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                repeat(3) {
                                                    Row(Modifier.fillMaxWidth().weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                        Box(Modifier.size(6.dp).clip(CircleShape).background(hi.copy(alpha = 0.85f)))
                                                        Box(Modifier.weight(1f).height(9.dp).clip(RoundedCornerShape(3.dp)).background(hi.copy(alpha = 0.3f)))
                                                    }
                                                }
                                            }
                                        }
                                        UpcomingUiTemplate.WEEK_BOARD -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Row(Modifier.fillMaxWidth().height(12.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                                repeat(7) { idx -> Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(2.dp)).background(hi.copy(alpha = if (idx == 2) 0.85f else 0.28f))) }
                                            }
                                            Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                repeat(2) { Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(5.dp)).background(hi.copy(alpha = 0.38f))) }
                                            }
                                        }
                                        UpcomingUiTemplate.BROADCAST_BOARD -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            repeat(3) {
                                                Row(Modifier.fillMaxWidth().weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    Box(Modifier.width(15.dp).fillMaxHeight().clip(RoundedCornerShape(2.dp)).background(hi.copy(alpha = 0.65f)))
                                                    Box(Modifier.weight(1f).height(10.dp).clip(RoundedCornerShape(2.dp)).background(hi.copy(alpha = 0.28f)))
                                                }
                                            }
                                        }
                                        UpcomingUiTemplate.MAGAZINE_EDIT -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Row(Modifier.fillMaxWidth().height(9.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Box(Modifier.width(12.dp).height(8.dp).background(hi.copy(alpha = 0.85f)))
                                                Box(Modifier.weight(1f).height(2.dp).background(hi.copy(alpha = 0.45f)))
                                            }
                                            Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(3.dp)).background(hi.copy(alpha = 0.34f)))
                                            Box(Modifier.fillMaxWidth().height(1.dp).background(hi.copy(alpha = 0.45f)))
                                        }
                                        UpcomingUiTemplate.CLASSIC -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            repeat(2) {
                                                Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                                    Box(Modifier.size(16.dp, 22.dp).clip(RoundedCornerShape(3.dp)).background(hi.copy(alpha = 0.55f)))
                                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                        Box(Modifier.fillMaxWidth(0.75f).height(4.dp).background(hi.copy(alpha = 0.5f)))
                                                        Box(Modifier.fillMaxWidth(0.45f).height(4.dp).background(hi.copy(alpha = 0.25f)))
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            },
                        ) { HikariCustomStore.update { it.copy(upcomingUiTemplate = tpl) } }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun SearchUiSection(cfg: HikariCustomConfig) {
    val accent = MaterialTheme.colorScheme.primary
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionCard("Search Discovery Page (6 Layouts)", "Empty / idle Search screen before typing — structurally distinct layouts, not colour swaps") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SearchDiscoveryUiTemplate.entries.chunked(2).forEach { pair ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        pair.forEach { tpl ->
                            val sel = cfg.searchDiscoveryTemplate == tpl
                            val hi = if (sel) accent else Color.White.copy(alpha = 0.32f)
                            PreviewOptionCard(
                                title = tpl.label,
                                subtitle = tpl.subtitle,
                                selected = sel,
                                modifier = Modifier.weight(1f),
                                preview = {
                                    Box(
                                        Modifier.fillMaxWidth().height(68.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color(0xFF0C1016))
                                            .border(1.dp, hi.copy(alpha = 0.42f), RoundedCornerShape(8.dp))
                                            .padding(6.dp),
                                    ) {
                                        when (tpl) {
                                            SearchDiscoveryUiTemplate.CLASSIC -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Row(Modifier.fillMaxWidth().height(8.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                    repeat(3) { Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(50)).background(hi.copy(alpha = 0.32f))) }
                                                }
                                                Row(Modifier.fillMaxWidth().weight(1.2f), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                    repeat(3) { Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(3.dp)).background(hi.copy(alpha = 0.42f))) }
                                                }
                                                Row(Modifier.fillMaxWidth().height(12.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                    repeat(2) { Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(4.dp)).background(hi.copy(alpha = 0.28f))) }
                                                }
                                            }
                                            SearchDiscoveryUiTemplate.SPOTLIGHT_HERO -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                Box(Modifier.fillMaxWidth().weight(1.8f).clip(RoundedCornerShape(6.dp)).background(hi.copy(alpha = 0.52f))) {
                                                    Box(Modifier.align(Alignment.TopStart).padding(3.dp).size(18.dp, 5.dp).clip(RoundedCornerShape(50)).background(hi))
                                                    Box(Modifier.align(Alignment.BottomStart).padding(3.dp).fillMaxWidth(0.55f).height(5.dp).clip(RoundedCornerShape(2.dp)).background(Color.White.copy(alpha = 0.72f)))
                                                }
                                                Row(Modifier.fillMaxWidth().height(7.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                    repeat(3) { Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(4.dp)).background(hi.copy(alpha = 0.26f))) }
                                                }
                                                Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(3.dp)).background(hi.copy(alpha = 0.34f)))
                                            }
                                            SearchDiscoveryUiTemplate.MAGAZINE_FEED -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                Box(Modifier.fillMaxWidth(0.62f).height(6.dp).clip(RoundedCornerShape(2.dp)).background(hi.copy(alpha = 0.8f)))
                                                Box(Modifier.fillMaxWidth().height(1.dp).background(hi.copy(alpha = 0.5f)))
                                                repeat(3) { idx ->
                                                    Row(Modifier.fillMaxWidth().weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                        Box(Modifier.size(9.dp, 8.dp).clip(RoundedCornerShape(2.dp)).background(hi.copy(alpha = if (idx == 0) 0.88f else 0.36f)))
                                                        Box(Modifier.weight(1f).height(4.dp).clip(RoundedCornerShape(2.dp)).background(hi.copy(alpha = 0.3f)))
                                                        Box(Modifier.size(10.dp, 12.dp).clip(RoundedCornerShape(2.dp)).background(hi.copy(alpha = 0.48f)))
                                                    }
                                                }
                                            }
                                            SearchDiscoveryUiTemplate.BENTO_BOARD -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                Row(Modifier.fillMaxWidth().weight(1.6f), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                    Box(Modifier.weight(1.3f).fillMaxHeight().clip(RoundedCornerShape(5.dp)).background(hi.copy(alpha = 0.52f)))
                                                    Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                        Box(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(4.dp)).background(hi.copy(alpha = 0.34f)))
                                                        Box(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(4.dp)).background(hi.copy(alpha = 0.28f)))
                                                    }
                                                }
                                                Row(Modifier.fillMaxWidth().height(12.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    repeat(4) { Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(3.dp)).background(hi.copy(alpha = 0.36f))) }
                                                }
                                            }
                                            SearchDiscoveryUiTemplate.MOOD_MOSAIC -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                Row(Modifier.fillMaxWidth().height(7.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    repeat(4) { Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(50)).background(hi.copy(alpha = if (it == 0) 0.72f else 0.28f))) }
                                                }
                                                repeat(2) {
                                                    Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                                        repeat(3) { Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(2.dp)).background(hi.copy(alpha = if (it == 1) 0.52f else 0.32f))) }
                                                    }
                                                }
                                            }
                                            SearchDiscoveryUiTemplate.SPLIT_EXPLORE -> Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Column(Modifier.width(24.dp).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                    repeat(4) { Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(2.dp)).background(hi.copy(alpha = if (it == 0) 0.78f else 0.22f))) }
                                                }
                                                Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                    repeat(3) {
                                                        Row(Modifier.fillMaxWidth().weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                            Box(Modifier.size(11.dp, 13.dp).clip(RoundedCornerShape(2.dp)).background(hi.copy(alpha = 0.45f)))
                                                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                                Box(Modifier.fillMaxWidth(0.8f).height(3.5.dp).clip(RoundedCornerShape(2.dp)).background(hi.copy(alpha = 0.48f)))
                                                                Box(Modifier.fillMaxWidth(0.5f).height(3.dp).clip(RoundedCornerShape(2.dp)).background(hi.copy(alpha = 0.24f)))
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                },
                            ) { HikariCustomStore.update { it.copy(searchDiscoveryTemplate = tpl) } }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
        SectionCard("Discovery Page Sections", "Toggle what appears on the empty Search page across all 6 layouts") {
            StudioToggleRow("Show Try searching chips", "Daily trending prompt chips above the feed", cfg.searchShowTryChips) { v ->
                HikariCustomStore.update { it.copy(searchShowTryChips = v) }
            }
            StudioToggleRow("Show Trending today", "TMDB daily trending poster / hero showcase", cfg.searchShowTrending) { v ->
                HikariCustomStore.update { it.copy(searchShowTrending = v) }
            }
            StudioToggleRow("Show Explore genres", "Action, Comedy, Drama & Sci-Fi browse cards", cfg.searchShowGenres) { v ->
                HikariCustomStore.update { it.copy(searchShowGenres = v) }
            }
        }
        SectionCard("Search Results UI (6 Layouts)", "Transforms Search results on phone — structurally distinct layouts, not colour swaps") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SearchUiTemplate.entries.chunked(2).forEach { pair ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        pair.forEach { tpl ->
                            val sel = cfg.searchUiTemplate == tpl
                            val hi = if (sel) accent else Color.White.copy(alpha = 0.32f)
                            PreviewOptionCard(
                                title = tpl.label,
                                subtitle = tpl.subtitle,
                                selected = sel,
                                modifier = Modifier.weight(1f),
                                preview = {
                                    Box(
                                        Modifier.fillMaxWidth().height(62.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color(0xFF0C1016))
                                            .border(1.dp, hi.copy(alpha = 0.42f), RoundedCornerShape(8.dp))
                                            .padding(6.dp),
                                    ) {
                                        when (tpl) {
                                            SearchUiTemplate.CLASSIC -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Row(Modifier.fillMaxWidth().height(8.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                    Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(50)).background(hi.copy(alpha = 0.25f)))
                                                    Box(Modifier.width(22.dp).fillMaxHeight().clip(RoundedCornerShape(50)).background(hi.copy(alpha = 0.55f)))
                                                }
                                                Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                    repeat(4) { Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(3.dp)).background(hi.copy(alpha = 0.30f))) }
                                                }
                                            }
                                            SearchUiTemplate.COMMAND_PALETTE -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                Box(Modifier.fillMaxWidth().height(11.dp).clip(RoundedCornerShape(50)).background(hi.copy(alpha = 0.48f)))
                                                repeat(3) {
                                                    Row(Modifier.fillMaxWidth().weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                        Box(Modifier.size(12.dp, 10.dp).clip(RoundedCornerShape(2.dp)).background(hi.copy(alpha = 0.52f)))
                                                        Box(Modifier.weight(1f).height(4.dp).clip(RoundedCornerShape(2.dp)).background(hi.copy(alpha = if (it == 0) 0.55f else 0.28f)))
                                                        Box(Modifier.width(9.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(hi.copy(alpha = 0.65f)))
                                                    }
                                                }
                                            }
                                            SearchUiTemplate.CANVAS_POSTERS -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                repeat(2) {
                                                    Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                                        repeat(4) { Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(2.dp)).background(hi.copy(alpha = if (it == 1) 0.52f else 0.30f))) }
                                                    }
                                                }
                                            }
                                            SearchUiTemplate.SPLIT_BROWSER -> Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Column(Modifier.width(24.dp).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                    repeat(4) { Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(2.dp)).background(hi.copy(alpha = if (it == 0) 0.72f else 0.24f))) }
                                                }
                                                Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    repeat(3) {
                                                        Row(Modifier.fillMaxWidth().weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                            Box(Modifier.size(14.dp, 10.dp).clip(RoundedCornerShape(2.dp)).background(hi.copy(alpha = 0.42f)))
                                                            Box(Modifier.weight(1f).height(4.dp).clip(RoundedCornerShape(2.dp)).background(hi.copy(alpha = 0.28f)))
                                                        }
                                                    }
                                                }
                                            }
                                            SearchUiTemplate.STREAM_CARDS -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                Box(Modifier.fillMaxWidth().weight(1.4f).clip(RoundedCornerShape(5.dp)).background(hi.copy(alpha = 0.42f)))
                                                Row(Modifier.fillMaxWidth().weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                        Box(Modifier.fillMaxWidth(0.75f).height(4.dp).clip(RoundedCornerShape(2.dp)).background(hi.copy(alpha = 0.55f)))
                                                        Box(Modifier.fillMaxWidth(0.45f).height(3.dp).clip(RoundedCornerShape(2.dp)).background(hi.copy(alpha = 0.28f)))
                                                    }
                                                    Box(Modifier.size(11.dp).clip(CircleShape).background(hi.copy(alpha = 0.8f)))
                                                }
                                            }
                                            SearchUiTemplate.TILE_RAIL -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Row(Modifier.fillMaxWidth().height(8.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                    repeat(3) { Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(50)).background(hi.copy(alpha = if (it == 0) 0.8f else 0.25f))) }
                                                }
                                                Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    repeat(4) { Box(Modifier.width(22.dp).fillMaxHeight().clip(RoundedCornerShape(3.dp)).background(hi.copy(alpha = 0.34f))) }
                                                }
                                                Box(Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)).background(hi.copy(alpha = 0.22f)))
                                            }
                                        }
                                    }
                                },
                            ) { HikariCustomStore.update { it.copy(searchUiTemplate = tpl) } }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsUiSection(cfg: HikariCustomConfig) {
    val context = LocalContext.current
    val app = context.applicationContext as? HikariApp
    val scope = rememberCoroutineScope()
    val accent = MaterialTheme.colorScheme.primary

    val autoplayFlow = remember(app) { app?.store?.autoplayNextFlow() }
    val autoplay by (autoplayFlow?.collectAsState(initial = false) ?: remember { mutableStateOf(false) })
    val historyPausedFlow = remember(app) { app?.store?.historyPausedFlow() }
    val historyPaused by (historyPausedFlow?.collectAsState(initial = false) ?: remember { mutableStateOf(false) })
    val hideContinueFlow = remember(app) { app?.store?.hideContinueFlow() }
    val hideContinue by (hideContinueFlow?.collectAsState(initial = false) ?: remember { mutableStateOf(false) })
    val themeFlow = remember(app) { app?.store?.themeFlow() }
    val themeKey by (themeFlow?.collectAsState(initial = HikariThemeMode.DEFAULT_KEY) ?: remember { mutableStateOf(HikariThemeMode.DEFAULT_KEY) })
    val uiScaleOnFlow = remember(app) { app?.store?.uiScaleEnabledFlow() }
    val uiScaleOn by (uiScaleOnFlow?.collectAsState(initial = false) ?: remember { mutableStateOf(false) })
    val uiScaleFlow = remember(app) { app?.store?.uiScaleFlow() }
    val uiScale by (uiScaleFlow?.collectAsState(initial = 1f) ?: remember { mutableStateOf(1f) })

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionCard("Settings UI (6 Layouts)", "Full-page structural layouts for the Settings index — not colour swaps") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SettingsUiTemplate.entries.chunked(2).forEach { pair ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        pair.forEach { tpl ->
                            val sel = cfg.settingsUiTemplate == tpl
                            val hi = if (sel) accent else Color.White.copy(alpha = 0.32f)
                            PreviewOptionCard(
                                title = tpl.label,
                                subtitle = tpl.subtitle,
                                selected = sel,
                                modifier = Modifier.weight(1f),
                                preview = {
                                    Box(
                                        Modifier.fillMaxWidth().height(68.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color(0xFF0C1016))
                                            .border(1.dp, hi.copy(alpha = 0.42f), RoundedCornerShape(8.dp))
                                            .padding(6.dp),
                                    ) {
                                        when (tpl) {
                                            SettingsUiTemplate.CLASSIC -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                Box(Modifier.fillMaxWidth(0.5f).height(6.dp).clip(RoundedCornerShape(2.dp)).background(hi.copy(alpha = 0.7f)))
                                                Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(hi.copy(alpha = 0.25f)))
                                                repeat(3) { Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(4.dp)).background(hi.copy(alpha = 0.34f))) }
                                            }
                                            SettingsUiTemplate.IOS_GROUPED -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Row(Modifier.fillMaxWidth().height(12.dp).clip(RoundedCornerShape(5.dp)).background(hi.copy(alpha = 0.36f)).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    Box(Modifier.size(8.dp).clip(CircleShape).background(hi))
                                                    Box(Modifier.weight(1f).height(3.5.dp).clip(RoundedCornerShape(2.dp)).background(hi.copy(alpha = 0.55f)))
                                                }
                                                Column(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(6.dp)).background(hi.copy(alpha = 0.18f)).padding(3.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    repeat(3) {
                                                        Row(Modifier.fillMaxWidth().weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                            Box(Modifier.size(7.dp).clip(RoundedCornerShape(2.dp)).background(hi.copy(alpha = 0.75f)))
                                                            Box(Modifier.weight(1f).height(3.dp).background(hi.copy(alpha = 0.35f)))
                                                        }
                                                    }
                                                }
                                            }
                                            SettingsUiTemplate.BENTO_DASH -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                Box(Modifier.fillMaxWidth().height(16.dp).clip(RoundedCornerShape(5.dp)).background(hi.copy(alpha = 0.52f)))
                                                repeat(2) {
                                                    Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                        repeat(2) { Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(4.dp)).background(hi.copy(alpha = if (it == 0) 0.36f else 0.24f))) }
                                                    }
                                                }
                                            }
                                            SettingsUiTemplate.SIDE_RAIL -> Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Column(Modifier.width(20.dp).fillMaxHeight().clip(RoundedCornerShape(4.dp)).background(hi.copy(alpha = 0.14f)).padding(2.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                    repeat(4) { Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(3.dp)).background(hi.copy(alpha = if (it == 0) 0.85f else 0.24f))) }
                                                }
                                                Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                    Box(Modifier.fillMaxWidth(0.6f).height(6.dp).clip(RoundedCornerShape(2.dp)).background(hi.copy(alpha = 0.6f)))
                                                    repeat(3) { Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(4.dp)).background(hi.copy(alpha = 0.3f))) }
                                                }
                                            }
                                            SettingsUiTemplate.COMPACT_INDEX -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                Box(Modifier.fillMaxWidth().height(1.5.dp).background(hi))
                                                repeat(4) { idx ->
                                                    Row(Modifier.fillMaxWidth().weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                        Box(Modifier.size(8.dp, 4.dp).background(hi.copy(alpha = 0.8f)))
                                                        Box(Modifier.weight(1f).height(3.dp).background(hi.copy(alpha = if (idx % 2 == 0) 0.45f else 0.26f)))
                                                    }
                                                    Box(Modifier.fillMaxWidth().height(0.5.dp).background(hi.copy(alpha = 0.2f)))
                                                }
                                            }
                                            SettingsUiTemplate.ICON_GRID -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                Row(Modifier.fillMaxWidth().height(7.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                    repeat(3) { Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(50)).background(hi.copy(alpha = 0.3f))) }
                                                }
                                                repeat(2) {
                                                    Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                        repeat(3) {
                                                            Column(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(4.dp)).background(hi.copy(alpha = 0.2f)), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                                                                Box(Modifier.size(9.dp).clip(CircleShape).background(hi.copy(alpha = 0.72f)))
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                },
                            ) { HikariCustomStore.update { it.copy(settingsUiTemplate = tpl) } }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
        SectionCard("Settings Layout & Chrome", "Customize spacing, corners and elements across all 6 Settings layouts") {
            StudioToggleRow("Show Quick Controls card", "Autoplay, pause history & theme toggle on index", cfg.settingsShowQuickControls) { v ->
                HikariCustomStore.update { it.copy(settingsShowQuickControls = v) }
            }
            StudioToggleRow("Show Search bar", "Filter every setting folder from the top of Settings", cfg.settingsShowSearchBar) { v ->
                HikariCustomStore.update { it.copy(settingsShowSearchBar = v) }
            }
            StudioToggleRow("Show subtitles & badges", "Folder descriptions and installed counts", cfg.settingsShowSubtitles) { v ->
                HikariCustomStore.update { it.copy(settingsShowSubtitles = v) }
            }
            StudioToggleRow("Compact rows", "Tighter vertical padding for more items on screen", cfg.settingsCompactRows) { v ->
                HikariCustomStore.update { it.copy(settingsCompactRows = v) }
            }
            StudioSliderRow(
                label = "Card corner radius",
                valueText = "${cfg.settingsCornerRadiusDp} dp",
                value = cfg.settingsCornerRadiusDp.toFloat(),
                range = 6f..28f,
                onValueChange = { v -> HikariCustomStore.update { it.copy(settingsCornerRadiusDp = v.roundToInt()) } },
            )
        }
        SectionCard("App Settings (Synced Live)", "Mirrored directly from Hikari Settings DataStore") {
            StudioToggleRow("Autoplay next episode", "Automatically advance playback after an episode finishes", autoplay) { on ->
                scope.launch { app?.store?.let { runCatching { it.setAutoplayNext(on) } } }
            }
            StudioToggleRow("Pause watch history", "Nothing new is recorded while enabled", historyPaused) { on ->
                scope.launch { app?.store?.let { runCatching { it.setHistoryPaused(on) } } }
            }
            StudioToggleRow("Hide Continue Watching", "Remove the Continue Watching shelf from Home", hideContinue) { on ->
                scope.launch { app?.store?.let { runCatching { it.setHideContinue(on) } } }
            }
            Text("App Theme", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 4.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(HikariThemeMode.entries, key = { "thm-${it.key}" }) { mode ->
                    StudioChip(label = mode.label, selected = themeKey == mode.key) {
                        scope.launch { app?.store?.let { runCatching { it.setTheme(mode.key) } } }
                    }
                }
            }
            com.hikari.app.ui.theme.ExpressivePrefs.ensureLoaded(context)
            val expDyn by com.hikari.app.ui.theme.ExpressivePrefs.dynamicColor.collectAsState()
            val expSoft by com.hikari.app.ui.theme.ExpressivePrefs.softerBg.collectAsState()
            StudioToggleRow("Expressive Dynamic Color", "Match Android 12+ wallpaper (Sage Pastel fallback)", expDyn) { on ->
                com.hikari.app.ui.theme.ExpressivePrefs.setDynamicColor(context, on)
            }
            StudioToggleRow("Expressive Softer Background", "Slightly deeper tinted surface in Expressive themes", expSoft) { on ->
                com.hikari.app.ui.theme.ExpressivePrefs.setSofterBg(context, on)
            }
            StudioToggleRow("Force in-app UI scale", "Override your phone's system font/display size", uiScaleOn) { on ->
                scope.launch { app?.store?.let { runCatching { it.setUiScaleEnabled(on) } } }
            }
            if (uiScaleOn) {
                StudioSliderRow(
                    label = "UI scale percent",
                    valueText = "${(uiScale * 100f).roundToInt()}%",
                    value = (uiScale * 100f).coerceIn(70f, 130f),
                    range = 70f..130f,
                    onValueChange = { v ->
                        val pct = v.roundToInt().coerceIn(70, 130)
                        scope.launch { app?.store?.let { runCatching { it.setUiScale(pct) } } }
                    },
                )
            }
        }
    }
}

@Composable
private fun ExtensionsUiSection(cfg: HikariCustomConfig) {
    val context = LocalContext.current
    val app = context.applicationContext as? HikariApp
    val scope = rememberCoroutineScope()
    val accent = MaterialTheme.colorScheme.primary

    val autoUpdateFlow = remember(app) { app?.store?.autoUpdateExtensionsFlow() }
    val autoUpdate by (autoUpdateFlow?.collectAsState(initial = true) ?: remember { mutableStateOf(true) })
    val wifiOnlyFlow = remember(app) { app?.store?.autoUpdateWifiOnlyFlow() }
    val wifiOnly by (wifiOnlyFlow?.collectAsState(initial = false) ?: remember { mutableStateOf(false) })
    val appAutoUpdateFlow = remember(app) { app?.store?.appAutoUpdateFlow() }
    val appAutoUpdate by (appAutoUpdateFlow?.collectAsState(initial = true) ?: remember { mutableStateOf(true) })
    val appWifiOnlyFlow = remember(app) { app?.store?.appAutoUpdateWifiOnlyFlow() }
    val appWifiOnly by (appWifiOnlyFlow?.collectAsState(initial = true) ?: remember { mutableStateOf(true) })
    var verifyAllowed by remember { mutableStateOf(false) }
    LaunchedEffect(app) {
        if (app != null) verifyAllowed = runCatching { app.store.extensionVerifyWebview() }.getOrDefault(false)
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionCard("Extensions UI (6 Layouts)", "Full-page structural layouts for the Extensions hub — not colour swaps") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ExtensionsUiTemplate.entries.chunked(2).forEach { pair ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        pair.forEach { tpl ->
                            val sel = cfg.extensionsUiTemplate == tpl
                            val hi = if (sel) accent else Color.White.copy(alpha = 0.32f)
                            PreviewOptionCard(
                                title = tpl.label,
                                subtitle = tpl.subtitle,
                                selected = sel,
                                modifier = Modifier.weight(1f),
                                preview = {
                                    Box(
                                        Modifier.fillMaxWidth().height(68.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color(0xFF0C1016))
                                            .border(1.dp, hi.copy(alpha = 0.42f), RoundedCornerShape(8.dp))
                                            .padding(6.dp),
                                    ) {
                                        when (tpl) {
                                            ExtensionsUiTemplate.CLASSIC -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                Box(Modifier.fillMaxWidth().height(12.dp).clip(RoundedCornerShape(5.dp)).background(hi.copy(alpha = 0.4f)))
                                                Row(Modifier.fillMaxWidth().height(9.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                    repeat(3) { Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(4.dp)).background(hi.copy(alpha = 0.28f))) }
                                                }
                                                repeat(2) {
                                                    Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                        repeat(2) { Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(4.dp)).background(hi.copy(alpha = 0.32f))) }
                                                    }
                                                }
                                            }
                                            ExtensionsUiTemplate.BENTO_STORE -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                Box(Modifier.fillMaxWidth().height(16.dp).clip(RoundedCornerShape(6.dp)).background(hi.copy(alpha = 0.54f)))
                                                Row(Modifier.fillMaxWidth().height(6.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                    repeat(4) { Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(50)).background(hi.copy(alpha = 0.3f))) }
                                                }
                                                Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                    repeat(3) { Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(5.dp)).background(hi.copy(alpha = if (it == 0) 0.48f else 0.28f))) }
                                                }
                                            }
                                            ExtensionsUiTemplate.SPLIT_CONSOLE -> Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Column(Modifier.width(22.dp).fillMaxHeight().clip(RoundedCornerShape(4.dp)).background(hi.copy(alpha = 0.14f)).padding(2.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                    repeat(4) { Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(3.dp)).background(hi.copy(alpha = if (it == 0) 0.85f else 0.24f))) }
                                                }
                                                Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                    repeat(4) { Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(3.dp)).background(hi.copy(alpha = 0.32f))) }
                                                }
                                            }
                                            ExtensionsUiTemplate.COMPACT_MATRIX -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                Row(Modifier.fillMaxWidth().height(8.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    repeat(4) { Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(3.dp)).background(hi.copy(alpha = 0.35f))) }
                                                }
                                                repeat(3) {
                                                    Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                        repeat(2) { Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(3.dp)).background(hi.copy(alpha = 0.3f))) }
                                                    }
                                                }
                                            }
                                            ExtensionsUiTemplate.DECK_CARDS -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Row(Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(4.dp)).background(hi.copy(alpha = 0.16f)).padding(2.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    repeat(3) { Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(3.dp)).background(hi.copy(alpha = if (it == 0) 0.85f else 0.18f))) }
                                                }
                                                Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(6.dp)).background(hi.copy(alpha = 0.44f)))
                                                Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(6.dp)).background(hi.copy(alpha = 0.28f)))
                                            }
                                            ExtensionsUiTemplate.CATALOG_LIST -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                Row(Modifier.fillMaxWidth().height(10.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    repeat(4) { Box(Modifier.weight(1f).fillMaxHeight().background(hi.copy(alpha = 0.42f))) }
                                                }
                                                Box(Modifier.fillMaxWidth().height(1.dp).background(hi))
                                                repeat(3) {
                                                    Row(Modifier.fillMaxWidth().weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                        Box(Modifier.size(8.dp, 4.dp).background(hi.copy(alpha = 0.82f)))
                                                        Box(Modifier.weight(1f).height(3.dp).background(hi.copy(alpha = 0.3f)))
                                                    }
                                                }
                                            }
                                        }
                                    }
                                },
                            ) { HikariCustomStore.update { it.copy(extensionsUiTemplate = tpl) } }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
        SectionCard("Extensions Hub Controls", "Customize layout density, badges and sections across all 6 Extensions UIs") {
            StudioToggleRow("Show stats header", "Installed, active and repo counters at the top", cfg.extensionsShowStatsHeader) { v ->
                HikariCustomStore.update { it.copy(extensionsShowStatsHeader = v) }
            }
            StudioToggleRow("Show count badges", "Per-engine repo & addon counts", cfg.extensionsShowCountsBadge) { v ->
                HikariCustomStore.update { it.copy(extensionsShowCountsBadge = v) }
            }
            StudioToggleRow("Show tools & web section", "Auto extensions, IPTV, scrapers & webview sites", cfg.extensionsShowToolsSection) { v ->
                HikariCustomStore.update { it.copy(extensionsShowToolsSection = v) }
            }
            StudioToggleRow("Compact tiles", "Denser rows & engine cards", cfg.extensionsCompactTiles) { v ->
                HikariCustomStore.update { it.copy(extensionsCompactTiles = v) }
            }
            StudioSliderRow(
                label = "Card corner radius",
                valueText = "${cfg.extensionsCardRadiusDp} dp",
                value = cfg.extensionsCardRadiusDp.toFloat(),
                range = 6f..28f,
                onValueChange = { v -> HikariCustomStore.update { it.copy(extensionsCardRadiusDp = v.roundToInt()) } },
            )
        }
        SectionCard("Extension Settings (Synced Live)", "Mirrored directly from Settings → Sources & Extensions") {
            StudioToggleRow("Auto-update extensions", "Silently update CloudStream, Nuvio & Aniyomi repos", autoUpdate) { on ->
                scope.launch { app?.store?.let { runCatching { it.setAutoUpdateExtensions(on) } } }
            }
            StudioToggleRow("Extensions Wi-Fi only", "Never download extension updates over mobile data", wifiOnly) { on ->
                scope.launch { app?.store?.let { runCatching { it.setAutoUpdateWifiOnly(on) } } }
            }
            StudioToggleRow("Auto-update Hikari app", "Check GitHub daily for newer app builds", appAutoUpdate) { on ->
                scope.launch { app?.store?.let { runCatching { it.setAppAutoUpdate(on) } } }
            }
            if (appAutoUpdate) {
                StudioToggleRow("App updates Wi-Fi only", "Never download app updates over mobile data", appWifiOnly) { on ->
                    scope.launch { app?.store?.let { runCatching { it.setAppAutoUpdateWifiOnly(on) } } }
                }
            }
            StudioToggleRow("Open verification pages", "Allow extensions to open Cloudflare verification WebViews", verifyAllowed) { on ->
                verifyAllowed = on
                scope.launch { app?.store?.let { runCatching { it.setExtensionVerifyWebview(on) } } }
            }
        }
    }
}

@Composable
private fun MusicUiSection(cfg: HikariCustomConfig) {
    val ctx = LocalContext.current
    val accent = MaterialTheme.colorScheme.primary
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
    var amoled by remember { mutableStateOf(VxSettings.amoled(ctx)) }
    var liquid by remember { mutableStateOf(VxSettings.liquidGlass(ctx)) }
    var dynC by remember { mutableStateOf(VxSettings.dynamicColor(ctx)) }
    var dynNp by remember { mutableStateOf(VxSettings.dynNowPlaying(ctx)) }
    var appFont by remember { mutableStateOf(VxSettings.appFont(ctx)) }
    var musicAccent by remember { mutableStateOf(VxSettings.accent(ctx)) }
    var showStudioEq by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionCard(
            "Hikari Music UI (10 Full Redesigns)",
            "Transforms Home, Search, Library, Detail, Mini Player, Full Player, Nav Bar & Music Settings — not colour swaps",
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                MusicUiTemplate.entries.chunked(2).forEach { pair ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        pair.forEach { tpl ->
                            val sel = cfg.musicUiTemplate == tpl
                            val hi = if (sel) accent else Color.White.copy(alpha = 0.34f)
                            PreviewOptionCard(
                                title = tpl.label,
                                subtitle = tpl.subtitle,
                                selected = sel,
                                modifier = Modifier.weight(1f),
                                preview = {
                                    Box(
                                        Modifier.fillMaxWidth().height(76.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(
                                                when (tpl) {
                                                    MusicUiTemplate.ARCH_GALLERY -> Color(0xFFF2E6CE)
                                                    MusicUiTemplate.ORBITAL_ARC -> Color(0xFF283C39)
                                                    MusicUiTemplate.CLICKWHEEL_POD -> Color(0xFF1F1F22)
                                                    MusicUiTemplate.LYRIC_HALO -> Color(0xFF191614)
                                                    MusicUiTemplate.VINYL_STUDIO -> Color(0xFF1B120D)
                                                    MusicUiTemplate.OLED_FOCUS -> Color.Black
                                                    else -> Color(0xFF0C1016)
                                                },
                                            )
                                            .border(1.dp, hi.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                            .padding(6.dp),
                                    ) {
                                        when (tpl) {
                                            MusicUiTemplate.CLASSIC -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                Box(Modifier.fillMaxWidth().weight(1.3f).clip(RoundedCornerShape(6.dp)).background(hi.copy(alpha = 0.4f)))
                                                Box(Modifier.fillMaxWidth(0.7f).height(4.dp).background(hi.copy(alpha = 0.55f)))
                                                Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(hi.copy(alpha = 0.28f)))
                                            }
                                            MusicUiTemplate.ORBITAL_ARC -> Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceBetween) {
                                                Box(Modifier.fillMaxWidth(0.55f).height(4.dp).clip(RoundedCornerShape(2.dp)).background(Color(0xFFE7B87D)))
                                                Box(Modifier.size(34.dp).clip(CircleShape).border(2.dp, Color(0xFFE7B87D), CircleShape).padding(3.dp).clip(CircleShape).background(Color(0xFF5D7A74)))
                                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                                    Box(Modifier.size(6.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.5f)))
                                                    Box(Modifier.size(12.dp).clip(CircleShape).background(Color.White))
                                                    Box(Modifier.size(6.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.5f)))
                                                }
                                            }
                                            MusicUiTemplate.CLICKWHEEL_POD -> Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceBetween) {
                                                Box(Modifier.fillMaxWidth(0.82f).height(24.dp).clip(RoundedCornerShape(5.dp)).background(Color(0xFF34343A)).border(0.8.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(5.dp)))
                                                Box(Modifier.fillMaxWidth(0.82f).height(2.dp).background(Color(0xFF7B7D85)))
                                                Box(Modifier.size(28.dp).clip(CircleShape).background(Color(0xFF2B2B30)).border(1.dp, Color.White.copy(alpha = 0.2f), CircleShape), contentAlignment = Alignment.Center) {
                                                    Box(Modifier.size(10.dp).clip(CircleShape).background(Color(0xFF141416)))
                                                }
                                            }
                                            MusicUiTemplate.SCULPTED_SHEET -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Box(Modifier.fillMaxWidth().weight(1.6f).clip(RoundedCornerShape(bottomStart = 10.dp, bottomEnd = 10.dp, topStart = 5.dp, topEnd = 5.dp)).background(Color(0xFFFF5A1F).copy(alpha = 0.65f)))
                                                Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(6.dp)).background(Color(0xFF1C1C22)).padding(horizontal = 6.dp), contentAlignment = Alignment.Center) {
                                                    Box(Modifier.width(18.dp).height(7.dp).clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.72f)))
                                                }
                                                Box(Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(3.dp)).background(Color(0xFF26262E)))
                                            }
                                            MusicUiTemplate.ARCH_GALLERY -> Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceBetween) {
                                                Box(Modifier.fillMaxWidth(0.68f).height(34.dp).clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 999.dp, bottomEnd = 999.dp)).background(Color(0xFF3A281A)))
                                                Box(Modifier.fillMaxWidth(0.54f).height(2.dp).background(Color(0xFF7A4420)))
                                                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                                                    Box(Modifier.size(6.dp).clip(CircleShape).background(Color(0xFF8B7157)))
                                                    Box(Modifier.size(14.dp).clip(CircleShape).background(Color(0xFF2E2014)))
                                                    Box(Modifier.size(6.dp).clip(CircleShape).background(Color(0xFF8B7157)))
                                                }
                                            }
                                            MusicUiTemplate.LYRIC_HALO -> Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceBetween) {
                                                Box(Modifier.size(26.dp).clip(CircleShape).background(Color(0xFFC5E84C).copy(alpha = 0.55f)))
                                                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    Box(Modifier.fillMaxWidth(0.5f).height(2.5.dp).background(Color.White.copy(alpha = 0.3f)))
                                                    Box(Modifier.fillMaxWidth(0.75f).height(3.dp).background(Color.White))
                                                    Box(Modifier.fillMaxWidth(0.45f).height(2.5.dp).background(Color.White.copy(alpha = 0.3f)))
                                                }
                                                Box(Modifier.size(14.dp).clip(CircleShape).background(Color(0xFFC5E84C)))
                                            }
                                            MusicUiTemplate.VINYL_STUDIO -> Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceBetween) {
                                                Box(Modifier.size(38.dp).clip(CircleShape).background(Color.Black).border(1.5.dp, Color(0xFFD99152).copy(alpha = 0.6f), CircleShape), contentAlignment = Alignment.Center) {
                                                    Box(Modifier.size(14.dp).clip(CircleShape).background(Color(0xFFD99152)))
                                                }
                                                Box(Modifier.fillMaxWidth(0.7f).height(3.dp).background(Color(0xFFD99152).copy(alpha = 0.65f)))
                                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    repeat(3) { Box(Modifier.size(10.dp).clip(CircleShape).background(if (it == 1) Color(0xFFD99152) else Color.White.copy(alpha = 0.35f))) }
                                                }
                                            }
                                            MusicUiTemplate.CASSETTE_RETRO -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                                                Row(Modifier.fillMaxWidth().weight(1.4f).border(1.dp, Color(0xFF38BDF8).copy(alpha = 0.6f), RoundedCornerShape(3.dp)).padding(4.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                                                    Box(Modifier.size(13.dp).clip(CircleShape).border(1.5.dp, Color(0xFF38BDF8), CircleShape))
                                                    Box(Modifier.size(16.dp, 13.dp).background(Color(0xFF38BDF8).copy(alpha = 0.4f)))
                                                    Box(Modifier.size(13.dp).clip(CircleShape).border(1.5.dp, Color(0xFF38BDF8), CircleShape))
                                                }
                                                Row(Modifier.fillMaxWidth().height(12.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                    repeat(3) { Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(2.dp)).background(if (it == 1) Color(0xFF38BDF8) else Color.White.copy(alpha = 0.22f))) }
                                                }
                                            }
                                            MusicUiTemplate.SPLIT_DECK -> Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Column(Modifier.width(12.dp).fillMaxHeight().clip(RoundedCornerShape(3.dp)).background(hi.copy(alpha = 0.24f)).padding(2.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                    repeat(4) { Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(2.dp)).background(if (it == 0) hi else hi.copy(alpha = 0.28f))) }
                                                }
                                                Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                    Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                        Box(Modifier.size(22.dp).clip(RoundedCornerShape(4.dp)).background(hi.copy(alpha = 0.55f)))
                                                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                            Box(Modifier.fillMaxWidth().height(4.dp).background(hi.copy(alpha = 0.65f)))
                                                            Box(Modifier.fillMaxWidth(0.6f).height(3.dp).background(hi.copy(alpha = 0.3f)))
                                                        }
                                                    }
                                                    Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(4.dp)).background(hi.copy(alpha = 0.2f)))
                                                }
                                            }
                                            MusicUiTemplate.OLED_FOCUS -> Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceBetween) {
                                                Box(Modifier.size(30.dp).background(Color.White.copy(alpha = 0.22f)).border(0.6.dp, Color.White.copy(alpha = 0.65f)))
                                                Box(Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.75f)))
                                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    repeat(3) { Box(Modifier.size(if (it == 1) 8.dp else 5.dp).clip(CircleShape).background(Color.White)) }
                                                }
                                            }
                                        }
                                    }
                                },
                            ) { HikariCustomStore.update { it.copy(musicUiTemplate = tpl) } }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }

        SectionCard("Music Chrome & Extra Features", "Applies across Home, Search, Library, Detail, Mini Player & Now Playing") {
            StudioToggleRow("Show mood chips on Home", "Mood filter chip row at top of Music Home", cfg.musicShowMoodChips) { v ->
                HikariCustomStore.update { it.copy(musicShowMoodChips = v) }
            }
            StudioToggleRow("Show Recently Played", "Quick replay list inside Music Home", cfg.musicShowRecentlyPlayed) { v ->
                HikariCustomStore.update { it.copy(musicShowRecentlyPlayed = v) }
            }
            StudioToggleRow("Show Mini Player progress bar", "Thin playback bar along the bottom of mini player", cfg.musicShowMiniProgress) { v ->
                HikariCustomStore.update { it.copy(musicShowMiniProgress = v) }
            }
            StudioToggleRow("Show Mini Player artwork", "Display album thumbnail in mini player", cfg.musicShowMiniThumb) { v ->
                HikariCustomStore.update { it.copy(musicShowMiniThumb = v) }
            }
            StudioToggleRow("Ambient artwork glow rim", "Subtle accent border glow around hero artwork", cfg.musicShowArtGlow) { v ->
                HikariCustomStore.update { it.copy(musicShowArtGlow = v) }
            }
            StudioToggleRow("Show navigation bar labels", "Labels below icons in Music bottom/side nav", cfg.musicShowNavLabels) { v ->
                HikariCustomStore.update { it.copy(musicShowNavLabels = v) }
            }
            StudioToggleRow("Show stream quality hint", "Codec/source badge in Now Playing player", cfg.musicShowQualityHint) { v ->
                HikariCustomStore.update { it.copy(musicShowQualityHint = v) }
            }
            StudioToggleRow("Compact song rows", "Tighter vertical density for playlists & search", cfg.musicCompactRows) { v ->
                HikariCustomStore.update { it.copy(musicCompactRows = v) }
            }
            StudioSliderRow(
                label = "Artwork & card corner radius",
                valueText = "${cfg.musicRoundnessDp} dp",
                value = cfg.musicRoundnessDp.toFloat(),
                range = 2f..36f,
                onValueChange = { v -> HikariCustomStore.update { it.copy(musicRoundnessDp = v.roundToInt()) } },
            )
        }

        SectionCard("Audio, Playback & Equalizer", "Synced live with Hikari Music VxSettings & VxQuality") {
            Button(onClick = { showStudioEq = true }, modifier = Modifier.fillMaxWidth()) {
                Text("Open 10-Band Studio Equalizer & 8D Spatial")
            }
            StudioToggleRow("Wavy Seekbar", "Multi-layer fluid wavy progress slider", wavy) {
                wavy = it; VxSettings.setWavy(ctx, it)
            }
            StudioToggleRow("Studio Refine (Hi-Res Audio)", "On-device mastering DSP for clearer, wider sound (0 ms delay)", studioRefine) {
                studioRefine = it; VxSettings.setStudioRefine(ctx, it)
            }
            if (studioRefine) {
                Text("Refine Profile", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 2.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(VxSettings.REFINE_PROFILES, key = { "srp-$it" }) { prof ->
                        StudioChip(label = prof, selected = refineProfile == prof) {
                            refineProfile = prof; VxSettings.setStudioRefineProfile(ctx, prof)
                        }
                    }
                }
            }
            StudioToggleRow("Instant-Start FLAC Upgrade", "Start YouTube instantly, then silently upgrade to verified full-length FLAC", instantHiRes) {
                instantHiRes = it; VxSettings.setInstantHiRes(ctx, it)
            }
            StudioToggleRow("Prefer lossless (FLAC)", "Falls back to YouTube / JioSaavn when unavailable", prefer) {
                prefer = it; VxQuality.setPreferLossless(ctx, it)
            }
            StudioToggleRow("Crossfade tracks", "Blend end of track into the next (${xsecs.toInt()}s)", xfade) {
                xfade = it; VxSettings.setCrossfade(ctx, it)
            }
            if (xfade) {
                StudioSliderRow(
                    label = "Crossfade duration",
                    valueText = "${xsecs.toInt()}s",
                    value = xsecs,
                    range = 1f..12f,
                    onValueChange = {
                        xsecs = it
                        VxSettings.setXfadeSecs(ctx, it.roundToInt())
                    },
                )
            }
            Text("Streaming Quality", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 4.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(VxQuality.STREAM_OPTIONS, key = { "msq-$it" }) { q ->
                    StudioChip(
                        label = if (q == -1) "YouTube / 320k" else VxQuality.shortLabelFor(q),
                        selected = streamQ == q,
                    ) { streamQ = q; VxQuality.setStreamQuality(ctx, q) }
                }
            }
            Text("Download Quality", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 4.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(VxQuality.DOWNLOAD_OPTIONS, key = { "mdq-$it" }) { q ->
                    StudioChip(
                        label = if (q == -1) "YouTube Opus" else VxQuality.shortLabelFor(q),
                        selected = dlQ == q,
                    ) { dlQ = q; VxQuality.setDownloadQuality(ctx, q) }
                }
            }
            Text("Lyrics Animation", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 4.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(VxSettings.LYRIC_ANIMS, key = { "mla-$it" }) { anim ->
                    StudioChip(label = anim, selected = lyricAnim == anim) {
                        lyricAnim = anim; VxSettings.setLyricsAnim(ctx, anim)
                    }
                }
            }
        }

        SectionCard("Music Appearance (Synced Live)", "Mirrored directly from Hikari Music → Settings → Appearance") {
            StudioToggleRow("Liquid Glass", "iOS-style translucent materials across Music", liquid) {
                liquid = it; VxSettings.setLiquidGlass(ctx, it)
            }
            StudioToggleRow("AMOLED Mode", "Pure black background for Music", amoled) {
                amoled = it; VxSettings.setAmoled(ctx, it)
            }
            StudioToggleRow("Dynamic Color", "Adapt Music accent from wallpaper colors", dynC) {
                dynC = it; VxSettings.setDynamicColor(ctx, it)
            }
            StudioToggleRow("Dynamic Now Playing", "Match player backdrop blur to artwork", dynNp) {
                dynNp = it; VxSettings.setDynNowPlaying(ctx, it)
            }
            StudioToggleRow("Use Application Font", "Apply bundled custom font across Music", appFont) {
                appFont = it; VxSettings.setAppFont(ctx, it)
            }
            Text("Music Accent", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 4.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(VxSettings.ACCENTS, key = { "mac-$it" }) { name ->
                    StudioChip(label = name, selected = musicAccent == name) {
                        musicAccent = name; VxSettings.setAccent(ctx, name)
                    }
                }
            }
        }
    }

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
private fun SubtitlesUiSection(cfg: HikariCustomConfig) {
    val context = LocalContext.current
    val app = context.applicationContext as? HikariApp
    val scope = rememberCoroutineScope()
    val accent = MaterialTheme.colorScheme.primary
    val subsDefaultFlow = remember(app) { app?.store?.subsDefaultOnFlow() }
    val subsDefault by (subsDefaultFlow?.collectAsState(initial = true) ?: remember { mutableStateOf(true) })
    var autoTranslate by remember { mutableStateOf(SubtitleTranslatePrefs.auto(context)) }
    val translateLang = remember { SubtitleTranslatePrefs.lang(context) }

    fun applyStyle(
        enabled: Boolean? = null,
        text: Int? = null,
        edge: Int? = null,
        edgeColor: Int? = null,
        bg: Int? = null,
        bold: Boolean? = null,
        italic: Boolean? = null,
        font: String? = null,
    ) {
        HikariCustomStore.update { cur ->
            cur.copy(
                playerSubStyleEnabled = enabled ?: cur.playerSubStyleEnabled,
                playerSubTextColor = text ?: cur.playerSubTextColor,
                playerSubEdge = edge ?: cur.playerSubEdge,
                playerSubEdgeColor = edgeColor ?: cur.playerSubEdgeColor,
                playerSubBackground = bg ?: cur.playerSubBackground,
                playerSubBold = bold ?: cur.playerSubBold,
                playerSubItalic = italic ?: cur.playerSubItalic,
                playerSubFont = font ?: cur.playerSubFont,
            )
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        StudioCard("Automatic Subtitles", "Player auto-find, auto-apply and auto-sync") {
            Box(
                Modifier.fillMaxWidth().height(74.dp).clip(RoundedCornerShape(14.dp))
                    .background(Brush.horizontalGradient(listOf(Color(0xFF111827), accent.copy(alpha = 0.18f))))
                    .border(1.dp, accent.copy(alpha = 0.28f), RoundedCornerShape(14.dp)).padding(10.dp),
            ) {
                Column(Modifier.align(Alignment.CenterStart)) {
                    Text("AUTO SUBTITLES", fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = accent, letterSpacing = 1.2.sp)
                    Text(
                        if (cfg.playerAutoFindSubs && cfg.playerAutoApplySubs) "Find on sites + addons and apply automatically"
                        else if (cfg.playerAutoFindSubs) "Find subtitles automatically"
                        else "Automatic subtitle search off",
                        fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = Color.White,
                    )
                }
                Text(
                    "CC",
                    fontSize = 13.sp, fontWeight = FontWeight.Black, color = Color.Black,
                    modifier = Modifier.align(Alignment.CenterEnd).background(accent, RoundedCornerShape(6.dp)).padding(horizontal = 8.dp, vertical = 5.dp),
                )
            }
            StudioToggleRow("Auto-find subtitles", "Search subtitle sites and installed addons when a video starts", cfg.playerAutoFindSubs) { v ->
                HikariCustomStore.update { it.copy(playerAutoFindSubs = v) }
            }
            StudioToggleRow("Auto-apply found subtitle", "Select the best match automatically without opening the picker", cfg.playerAutoApplySubs) { v ->
                HikariCustomStore.update { it.copy(playerAutoApplySubs = v) }
            }
            StudioToggleRow("Auto-sync subtitles", "Off by default — aligns external subs to dialogue when enabled", cfg.playerAutoSubSync) { v ->
                HikariCustomStore.update { it.copy(playerAutoSubSync = v) }
            }
            StudioToggleRow("Subtitles on by default", "Show subtitles automatically when a video opens", subsDefault) { on ->
                scope.launch { runCatching { app?.store?.setSubsDefaultOn(on) } }
            }
        }

        StudioCard("Sync Controls", "Manual offset buttons in the Player follow this step") {
            StudioSliderRow(
                "Sync step",
                "±${"%.2f".format(cfg.playerSubSyncStepMs / 1000f)}s",
                cfg.playerSubSyncStepMs.toFloat(),
                100f..2000f,
            ) { v ->
                val step = (v / 50f).roundToInt() * 50
                HikariCustomStore.update { it.copy(playerSubSyncStepMs = step.coerceIn(100, 2000)) }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(250, 500, 1000, 1500, 2000).forEach { ms ->
                    StudioChip("${ms} ms", cfg.playerSubSyncStepMs == ms, Modifier.weight(1f)) {
                        HikariCustomStore.update { it.copy(playerSubSyncStepMs = ms) }
                    }
                }
            }
            Text(
                "The Player shows the current offset in seconds, percent of the ±30s range, and forward/back direction.",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        StudioCard("Caption Size & Position", "Live-wired into the Player subtitle view") {
            StudioSliderRow(
                "Subtitle size",
                "${cfg.playerSubScalePercent}%",
                cfg.playerSubScalePercent.toFloat(),
                50f..250f,
            ) { v ->
                HikariCustomStore.update { it.copy(playerSubScalePercent = v.roundToInt().coerceIn(50, 250)) }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Small" to 80, "Normal" to 100, "Large" to 135, "Giant" to 175).forEach { (lbl, pct) ->
                    StudioChip(lbl, cfg.playerSubScalePercent == pct, Modifier.weight(1f)) {
                        HikariCustomStore.update { it.copy(playerSubScalePercent = pct) }
                    }
                }
            }
            StudioSliderRow(
                "Subtitle position",
                "${cfg.playerSubPositionPercent}% up",
                cfg.playerSubPositionPercent.toFloat(),
                2f..60f,
            ) { v ->
                HikariCustomStore.update { it.copy(playerSubPositionPercent = v.roundToInt().coerceIn(2, 60)) }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Low" to 8, "Lifted" to 14, "High" to 26, "Top" to 42).forEach { (lbl, pct) ->
                    StudioChip(lbl, cfg.playerSubPositionPercent == pct, Modifier.weight(1f)) {
                        HikariCustomStore.update { it.copy(playerSubPositionPercent = pct) }
                    }
                }
            }
        }

        StudioCard("Caption Style", "Presets, colours, edge, weight and font") {
            StudioToggleRow(
                "Custom caption style",
                if (cfg.playerSubStyleEnabled) "Overrides the subtitle file's own styling" else "Uses the stream / subtitle file's own styling",
                cfg.playerSubStyleEnabled,
            ) { on -> HikariCustomStore.update { it.copy(playerSubStyleEnabled = on) } }

            Text("Presets", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            val presets = listOf(
                "Classic" to intArrayOf(0xFFFFFFFF.toInt(), SubtitleStyle.EDGE_OUTLINE, 0xFF000000.toInt(), 0, 0, 0, 0),
                "Cinema" to intArrayOf(0xFFFFEB3B.toInt(), SubtitleStyle.EDGE_SHADOW, 0xFF000000.toInt(), 0, 0, 0, 0),
                "Boxed" to intArrayOf(0xFFFFFFFF.toInt(), SubtitleStyle.EDGE_NONE, 0xFF000000.toInt(), 0xCC000000.toInt(), 0, 0, 0),
                "Mono" to intArrayOf(0xFFE6EAF3.toInt(), SubtitleStyle.EDGE_OUTLINE, 0xFF000000.toInt(), 0, 1, 0, 0),
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                presets.take(2).forEach { (name, p) ->
                    StudioChip(name, cfg.playerSubStyleEnabled && cfg.playerSubTextColor == p[0] && cfg.playerSubEdge == p[1] && cfg.playerSubBackground == p[3], Modifier.weight(1f)) {
                        applyStyle(enabled = true, text = p[0], edge = p[1], edgeColor = p[2], bg = p[3], bold = p[4] == 1, italic = p[5] == 1)
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                presets.drop(2).forEach { (name, p) ->
                    StudioChip(name, cfg.playerSubStyleEnabled && cfg.playerSubTextColor == p[0] && cfg.playerSubEdge == p[1] && cfg.playerSubBackground == p[3], Modifier.weight(1f)) {
                        applyStyle(enabled = true, text = p[0], edge = p[1], edgeColor = p[2], bg = p[3], bold = p[4] == 1, italic = p[5] == 1)
                    }
                }
            }

            Text("Text colour", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0xFFFFFFFF, 0xFFFFEB3B, 0xFF00E5FF, 0xFF7BE86B, 0xFFFF6B6B, 0xFFE6EAF3).forEach { c ->
                    val argb = c.toInt()
                    val sel = cfg.playerSubStyleEnabled && cfg.playerSubTextColor == argb
                    Box(
                        Modifier.size(28.dp).clip(CircleShape).background(Color(c))
                            .border(if (sel) 2.5.dp else 1.dp, if (sel) accent else Color.White.copy(alpha = 0.25f), CircleShape)
                            .clickable { applyStyle(enabled = true, text = argb) },
                    )
                }
            }

            Text("Edge", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("None" to SubtitleStyle.EDGE_NONE, "Outline" to SubtitleStyle.EDGE_OUTLINE, "Shadow" to SubtitleStyle.EDGE_SHADOW).forEach { (lbl, kind) ->
                    StudioChip(lbl, cfg.playerSubEdge == kind, Modifier.weight(1f)) {
                        applyStyle(enabled = true, edge = kind)
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StudioChip("Bold", cfg.playerSubBold, Modifier.weight(1f)) {
                    applyStyle(enabled = true, bold = !cfg.playerSubBold)
                }
                StudioChip("Italic", cfg.playerSubItalic, Modifier.weight(1f)) {
                    applyStyle(enabled = true, italic = !cfg.playerSubItalic)
                }
            }

            Text("Edge colour & background", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Edge", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(38.dp))
                Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0xFF000000, 0xFFFFFFFF, 0xFF1A1A1A, 0xFF2B5CFF).forEach { c ->
                        val argb = c.toInt()
                        val sel = cfg.playerSubStyleEnabled && cfg.playerSubEdgeColor == argb
                        Box(
                            Modifier.size(24.dp).clip(CircleShape).background(Color(c))
                                .border(if (sel) 2.5.dp else 1.dp, if (sel) accent else Color.White.copy(alpha = 0.25f), CircleShape)
                                .clickable { applyStyle(enabled = true, edgeColor = argb) },
                        )
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Box", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(38.dp))
                Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0x00000000, 0x99000000, 0xCC000000, 0xFF101624).forEach { c ->
                        val argb = c.toInt()
                        val sel = cfg.playerSubStyleEnabled && cfg.playerSubBackground == argb
                        Box(
                            Modifier.size(24.dp).clip(CircleShape).background(Color(c))
                                .border(if (sel) 2.5.dp else 1.dp, if (sel) accent else Color.White.copy(alpha = 0.25f), CircleShape)
                                .clickable { applyStyle(enabled = true, bg = argb) },
                        )
                    }
                }
            }

            Text("Font", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SubtitleFonts.FAMILIES.forEach { key ->
                    StudioChip(SubtitleFonts.label(key), cfg.playerSubFont == key) {
                        applyStyle(enabled = true, font = key)
                    }
                }
            }
        }

        StudioCard("Subtitles & Translation Extras", "Additional subtitle automation from the Player") {
            StudioToggleRow(
                "Auto-translate found subtitles",
                if (autoTranslate) "Translate into ${SubtitleTranslatePrefs.lang(context)} automatically"
                else "Ask before translating a found subtitle",
                autoTranslate,
            ) { on ->
                autoTranslate = on
                SubtitleTranslatePrefs.save(context, translateLang, on)
            }
            Text(
                "TIP: in the Player, open Subtitles → Load from internet to search all sites and addons, or Caption style to fine-tune fonts, colours and background.",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun StudioCard(title: String, subtitle: String? = null, content: @Composable ColumnScope.() -> Unit) {
    val isExpr = com.hikari.app.ui.theme.isExpressiveUi()
    Column(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(if (isExpr) 24.dp else 20.dp))
            .background(if (isExpr) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f))
            .then(
                if (isExpr) Modifier
                else Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
            )
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            if (!subtitle.isNullOrBlank()) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        content()
    }
}

@Composable
private fun StudioToggleRow(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun StudioSliderRow(label: String, valueText: String, value: Float, range: ClosedFloatingPointRange<Float>, onValueChange: (Float) -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Text(valueText, fontSize = 12.sp, fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.primary)
        }
        Slider(value = value.coerceIn(range.start, range.endInclusive), onValueChange = onValueChange, valueRange = range, modifier = Modifier.fillMaxWidth().tvSliderDpadEscape())
    }
}

@Composable
private fun StudioChip(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val accent = MaterialTheme.colorScheme.primary
    val isExpr = com.hikari.app.ui.theme.isExpressiveUi()
    val chipBg = when {
        selected && isExpr -> MaterialTheme.colorScheme.primaryContainer
        selected -> accent.copy(alpha = 0.22f)
        isExpr -> MaterialTheme.colorScheme.surfaceContainerHigh
        else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.65f)
    }
    val chipInk = when {
        selected && isExpr -> MaterialTheme.colorScheme.onPrimaryContainer
        selected -> accent
        else -> MaterialTheme.colorScheme.onSurface
    }
    val shape = if (isExpr) RoundedCornerShape(50) else RoundedCornerShape(12.dp)
    Box(
        modifier.clip(shape).background(chipBg)
            .then(
                if (isExpr) Modifier
                else Modifier.border(if (selected) 1.5.dp else 1.dp, if (selected) accent else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f), shape)
            )
            .clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, fontSize = 11.5.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, color = chipInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun StudioRadioCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    preview: (@Composable () -> Unit)? = null,
    onClick: () -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    val isExpr = com.hikari.app.ui.theme.isExpressiveUi()
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(if (isExpr) 20.dp else 14.dp))
            .background(if (selected) (if (isExpr) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f) else accent.copy(alpha = 0.16f)) else if (isExpr) MaterialTheme.colorScheme.surfaceContainer else MaterialTheme.colorScheme.surface.copy(alpha = 0.5f))
            .then(
                if (isExpr && !selected) Modifier
                else Modifier.border(if (selected) 1.5.dp else 1.dp, if (selected) accent else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f), RoundedCornerShape(if (isExpr) 20.dp else 14.dp))
            )
            .clickable(onClick = onClick).padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (preview != null) preview()
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
            Text(subtitle, fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (selected) Box(Modifier.size(22.dp).background(accent, CircleShape), contentAlignment = Alignment.Center) {
            Icon(Icons.Filled.Check, null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(14.dp))
        }
    }
}

@Composable
private fun StudioPreviewChoiceTile(
    title: String,
    subtitle: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    preview: @Composable () -> Unit,
    onClick: () -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    Column(
        modifier.clip(RoundedCornerShape(14.dp)).background(if (selected) accent.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.5f))
            .border(if (selected) 1.5.dp else 1.dp, if (selected) accent else Color.White.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick).padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        preview()
        Text(title, fontWeight = FontWeight.Bold, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
        if (subtitle.isNotBlank()) {
            Text(subtitle, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, textAlign = TextAlign.Center)
        }
    }
}

// ═════════════════════════════════════════════════════════════════════════════
// Player tab — AppStore-backed extras (synced with Settings → Player / Customize)
// ═════════════════════════════════════════════════════════════════════════════

@Composable
private fun PlayerStoreSection(app: HikariApp, cfg: HikariCustomConfig) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        VideoEnhanceStudioCard(app)
        PlayerSkinStudioCard(app)
        DefaultPlaybackStudioCard(app)
        PlayerControlOptionsStudioCard(app)
        PlayerAudioSubtitleStudioCard(app)
        LoadingScreenStudioCard(app)
        PlayerStyleStudioCard(app)
        PlayerGesturesStudioCard(app)
    }
}

@Composable
private fun VideoEnhanceStudioCard(app: HikariApp) {
    val scope = rememberCoroutineScope()
    val accent = MaterialTheme.colorScheme.primary
    val presetKey by remember { app.store.enhancePresetFlow() }.collectAsState(initial = EnhancePreset.DEFAULT.key)
    val customs by remember { app.store.customEnhanceFlow() }.collectAsState(initial = emptyList())
    val qualityKey by remember { app.store.playerQualityModeFlow() }.collectAsState(initial = "auto")
    var editorOpen by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<CustomEnhancePreset?>(null) }
    val activeCustom = customs.firstOrNull { it.key() == presetKey }
    val preset = EnhancePreset.fromKey(presetKey)
    val currentLabel = activeCustom?.displayName() ?: preset.label
    val currentDesc = activeCustom?.summary() ?: preset.desc

    StudioCard("Video Enhance & Playback Quality", "Synced live with Settings → Player → Video enhance") {
        val tint = when (preset) {
            EnhancePreset.NATURAL -> Color(0xFF8EA8C9)
            EnhancePreset.VIBRANT -> Color(0xFFFF6FB5)
            EnhancePreset.MOVIE -> Color(0xFFE0A45C)
            EnhancePreset.CINEMATIC -> Color(0xFF4BA3E3)
            EnhancePreset.WARM -> Color(0xFFFFB36B)
            EnhancePreset.COOL -> Color(0xFF64D2FF)
            EnhancePreset.ANIME -> Color(0xFFFF7AE0)
            EnhancePreset.BRIGHT -> Color(0xFFFFE082)
        }
        Box(
            Modifier.fillMaxWidth().height(76.dp).clip(RoundedCornerShape(14.dp))
                .background(Brush.horizontalGradient(listOf(Color(0xFF0B101B), tint.copy(alpha = 0.55f), Color(0xFF04060B))))
                .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                .padding(10.dp),
        ) {
            Column(Modifier.align(Alignment.CenterStart)) {
                Text("VIDEO ENHANCE PREVIEW", fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = Color.White.copy(alpha = 0.65f), letterSpacing = 1.sp)
                Text(currentLabel, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                Text(currentDesc, fontSize = 9.5.sp, color = Color.White.copy(alpha = 0.78f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text(
                if (qualityKey == "original") "Force original" else "Auto quality",
                fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.Black,
                modifier = Modifier.align(Alignment.TopEnd).background(accent, RoundedCornerShape(50)).padding(horizontal = 8.dp, vertical = 3.dp),
            )
        }

        Text("Preset", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            EnhancePreset.entries.forEach { p ->
                StudioChip(p.label, selected = presetKey == p.key) {
                    scope.launch {
                        runCatching {
                            app.store.setEnhancePreset(p.key)
                            app.store.setEnhanceChosen(true)
                        }
                    }
                }
            }
            customs.forEach { c ->
                StudioChip(c.displayName(), selected = presetKey == c.key()) {
                    scope.launch {
                        runCatching {
                            app.store.setEnhancePreset(c.key())
                            app.store.setEnhanceChosen(true)
                        }
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (customs.size < 12) {
                OutlinedButton(
                    onClick = { editing = null; editorOpen = true },
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                ) { Text("New custom preset", fontSize = 11.5.sp, maxLines = 1) }
            }
            if (activeCustom != null) {
                OutlinedButton(
                    onClick = { editing = activeCustom; editorOpen = true },
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                ) { Text("Edit custom preset", fontSize = 11.5.sp, maxLines = 1) }
            }
        }
        if (editorOpen) {
            val old = editing
            key(old?.id ?: "new") {
                CustomEnhanceEditorStudioCard(
                    existing = old,
                    onCancel = { editorOpen = false },
                    onSave = { p ->
                        val list = customs.toMutableList()
                        val at = list.indexOfFirst { it.id == p.id }
                        if (at >= 0) list[at] = p else list += p
                        scope.launch {
                            runCatching {
                                app.store.setCustomEnhanceList(list)
                                app.store.setEnhancePreset(p.key())
                                app.store.setEnhanceChosen(true)
                            }
                        }
                        editorOpen = false
                    },
                    onDelete = if (old != null) {
                        {
                            scope.launch {
                                runCatching {
                                    app.store.setCustomEnhanceList(customs.filterNot { it.id == old.id })
                                    if (presetKey == old.key()) app.store.setEnhancePreset(EnhancePreset.NATURAL.key)
                                }
                            }
                            editorOpen = false
                        }
                    } else null,
                )
            }
        }

        Text("Playback quality", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                "auto" to ("Auto (smooth)" to "Highest quality the phone's decoder supports"),
                "original" to ("Force original" to "Source quality even if the phone stutters"),
            ).forEach { (qKey, info) ->
                val sel = qualityKey == qKey
                val hi = if (sel) accent else Color.White.copy(alpha = 0.35f)
                PreviewOptionCard(
                    title = info.first,
                    subtitle = info.second,
                    selected = sel,
                    modifier = Modifier.weight(1f),
                    preview = {
                        Box(
                            Modifier.fillMaxWidth().height(42.dp).clip(RoundedCornerShape(8.dp))
                                .background(Brush.horizontalGradient(listOf(Color(0xFF0C1016), if (qKey == "auto") hi.copy(alpha = 0.30f) else hi.copy(alpha = 0.55f))))
                                .border(1.dp, hi.copy(alpha = 0.4f), RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(if (qKey == "auto") "AUTO" else "SOURCE", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = hi)
                        }
                    },
                ) { scope.launch { runCatching { app.store.setPlayerQualityMode(qKey) } } }
            }
        }
    }
}

@Composable
private fun CustomEnhanceEditorStudioCard(
    existing: CustomEnhancePreset?,
    onCancel: () -> Unit,
    onSave: (CustomEnhancePreset) -> Unit,
    onDelete: (() -> Unit)?,
) {
    var name by remember(existing?.id) { mutableStateOf(existing?.name ?: "") }
    var brightness by remember(existing?.id) { mutableStateOf(existing?.brightness ?: 0) }
    var saturation by remember(existing?.id) { mutableStateOf(existing?.saturation ?: 0) }
    var contrast by remember(existing?.id) { mutableStateOf(existing?.contrast ?: 0) }
    var gamma by remember(existing?.id) { mutableStateOf(existing?.gamma ?: 0) }
    var hue by remember(existing?.id) { mutableStateOf(existing?.hue ?: 0) }

    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.55f))
            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(14.dp)).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(if (existing == null) "New custom preset" else "Edit custom preset", fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
        OutlinedTextField(
            value = name,
            onValueChange = { name = it.take(24) },
            label = { Text("Preset name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        StudioSliderRow("Brightness", "$brightness", brightness.toFloat(), -100f..100f) { brightness = it.roundToInt().coerceIn(-100, 100) }
        StudioSliderRow("Saturation", "$saturation", saturation.toFloat(), -100f..100f) { saturation = it.roundToInt().coerceIn(-100, 100) }
        StudioSliderRow("Contrast", "$contrast", contrast.toFloat(), -100f..100f) { contrast = it.roundToInt().coerceIn(-100, 100) }
        StudioSliderRow("Gamma", "$gamma", gamma.toFloat(), -100f..100f) { gamma = it.roundToInt().coerceIn(-100, 100) }
        StudioSliderRow("Hue", "$hue", hue.toFloat(), -180f..180f) { hue = it.roundToInt().coerceIn(-180, 180) }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    val clean = CustomEnhancePreset.cleanName(name).ifBlank { "Custom" }
                    val base = existing ?: CustomEnhancePreset(id = CustomEnhancePreset.newId(), name = clean)
                    onSave(
                        base.copy(
                            name = clean,
                            brightness = brightness,
                            saturation = saturation,
                            contrast = contrast,
                            gamma = gamma,
                            hue = hue,
                        )
                    )
                },
                modifier = Modifier.weight(1f),
            ) { Text("Save", fontSize = 12.sp) }
            OutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f)) { Text("Cancel", fontSize = 12.sp) }
        }
        if (onDelete != null) {
            TextButton(onClick = onDelete) { Text("Delete this preset", fontSize = 12.sp) }
        }
    }
}

@Composable
private fun PlayerSkinStudioCard(app: HikariApp) {
    val scope = rememberCoroutineScope()
    val accent = MaterialTheme.colorScheme.primary
    val skin by remember { app.store.playerSkinFlow() }.collectAsState(initial = PlayerSkins.TESTING)

    StudioCard("Player UI Skin", "6 shells with live mini-previews · applies to the next video you open") {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PlayerSkins.ALL.chunked(2).forEach { pair ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    pair.forEach { skinKey ->
                        val sel = skin == skinKey
                        PreviewOptionCard(
                            title = PlayerSkins.label(skinKey),
                            subtitle = PlayerSkins.description(skinKey),
                            selected = sel,
                            modifier = Modifier.weight(1f),
                            preview = { PlayerSkinMiniPreview(skinKey, accent, sel) },
                        ) {
                            PlayerSkins.setCurrent(skinKey)
                            scope.launch { runCatching { app.store.setPlayerSkin(skinKey) } }
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun PlayerSkinMiniPreview(skinKey: String, accent: Color, selected: Boolean) {
    val norm = PlayerSkins.normalize(skinKey)
    val hi = if (selected) accent else Color.White.copy(alpha = 0.55f)
    Box(
        Modifier.fillMaxWidth().height(64.dp).clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF0B0F17))
            .border(1.dp, hi.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
            .padding(5.dp),
    ) {
        // Top bar strip
        val topColor = when (norm) {
            PlayerSkins.CINEMA -> Color.Black
            PlayerSkins.NEON -> Color(0xFF1B1630)
            PlayerSkins.TESTING -> accent.copy(alpha = 0.25f)
            PlayerSkins.MINIMAL -> Color.Transparent
            else -> Color.White.copy(alpha = 0.10f)
        }
        val topShape = if (norm == PlayerSkins.NEON) RoundedCornerShape(6.dp) else if (norm == PlayerSkins.CINEMA) RoundedCornerShape(1.dp) else RoundedCornerShape(3.dp)
        if (topColor != Color.Transparent) {
            Box(Modifier.fillMaxWidth().height(11.dp).clip(topShape).background(topColor))
        }
        Row(Modifier.align(Alignment.TopStart).padding(3.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(4.dp).clip(CircleShape).background(hi))
            Spacer(Modifier.width(3.dp))
            Box(Modifier.width(20.dp).height(3.dp).clip(RoundedCornerShape(2.dp)).background(Color.White.copy(alpha = 0.55f)))
        }

        // Centre play button
        val playShape = when (norm) {
            PlayerSkins.CINEMA, PlayerSkins.TESTING -> RoundedCornerShape(4.dp)
            else -> CircleShape
        }
        val playSide = if (norm == PlayerSkins.TV || norm == PlayerSkins.TESTING) 20.dp else 17.dp
        val playFill = when (norm) {
            PlayerSkins.TESTING -> Color.White
            PlayerSkins.NEON -> accent.copy(alpha = 0.28f)
            PlayerSkins.CINEMA -> accent
            else -> accent
        }
        Box(
            Modifier.align(Alignment.Center).size(playSide).clip(playShape).background(playFill)
                .border(1.dp, if (norm == PlayerSkins.NEON) accent else Color.Transparent, playShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Filled.PlayArrow, null, tint = Color.Black, modifier = Modifier.size(10.dp))
        }

        // Bottom deck or floating dots
        if (norm == PlayerSkins.MINIMAL) {
            Row(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(4) { i -> Box(Modifier.size(5.dp).clip(CircleShape).background(if (i == 0) accent else Color.White.copy(alpha = 0.35f))) }
            }
        } else {
            val deckColor = when (norm) {
                PlayerSkins.CINEMA -> Color.Black
                PlayerSkins.NEON -> Color(0xFF19142B)
                PlayerSkins.TESTING -> accent.copy(alpha = 0.22f)
                else -> Color.White.copy(alpha = 0.10f)
            }
            val deckShape = when (norm) {
                PlayerSkins.NEON -> RoundedCornerShape(7.dp)
                PlayerSkins.CINEMA -> RoundedCornerShape(1.dp)
                else -> RoundedCornerShape(4.dp)
            }
            Row(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(13.dp).clip(deckShape)
                    .background(deckColor)
                    .border(1.dp, if (norm == PlayerSkins.NEON) accent.copy(alpha = 0.65f) else Color.Transparent, deckShape)
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(3) { i ->
                    Box(
                        Modifier.height(4.dp).weight(1f)
                            .clip(if (norm == PlayerSkins.CINEMA) RoundedCornerShape(1.dp) else RoundedCornerShape(50))
                            .background(if (i == 0) accent.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.33f))
                    )
                }
            }
        }
    }
}

@Composable
private fun DefaultPlaybackStudioCard(app: HikariApp) {
    val scope = rememberCoroutineScope()
    val accent = MaterialTheme.colorScheme.primary
    val quality by remember { app.store.playerDefaultQualityFlow() }.collectAsState(initial = 0)
    val audio by remember { app.store.playerDefaultAudioFlow() }.collectAsState(initial = "")
    val audio2 by remember { app.store.playerDefaultAudio2Flow() }.collectAsState(initial = "")
    val langs = remember { listOf("" to "Stream default") + DefaultPlayback.AUDIO_LANGS }

    StudioCard("Default Quality & Audio", "Synced live with Settings → Player → Default quality & audio") {
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                .background(Brush.horizontalGradient(listOf(Color(0xFF101624), accent.copy(alpha = 0.22f))))
                .border(1.dp, accent.copy(alpha = 0.25f), RoundedCornerShape(12.dp)).padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(
                "Quality" to DefaultPlayback.qualityLabel(quality),
                "Audio" to DefaultPlayback.audioLabel(audio),
                "Fallback" to DefaultPlayback.audioLabel(audio2),
            ).forEach { (label, value) ->
                Column(Modifier.weight(1f)) {
                    Text(label.uppercase(), fontSize = 8.sp, fontWeight = FontWeight.Bold, color = accent)
                    Text(value, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        Text("Quality", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            DefaultPlayback.QUALITIES.forEach { q ->
                StudioChip(DefaultPlayback.qualityLabel(q), selected = quality == q) {
                    scope.launch { runCatching { app.store.setPlayerDefaultQuality(q) } }
                }
            }
        }

        Text("Audio language", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            langs.forEach { (code, label) ->
                StudioChip(label, selected = audio == code) {
                    scope.launch { runCatching { app.store.setPlayerDefaultAudio(code) } }
                }
            }
        }

        Text("If not found (fallback audio)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            langs.forEach { (code, label) ->
                StudioChip(label, selected = audio2 == code) {
                    scope.launch { runCatching { app.store.setPlayerDefaultAudio2(code) } }
                }
            }
        }
        Text(
            "Every video starts on this quality and voice. If the stream does not offer them, the player moves to the next closest one.",
            fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun PlayerControlOptionsStudioCard(app: HikariApp) {
    val scope = rememberCoroutineScope()
    val accent = MaterialTheme.colorScheme.primary
    val holdBadge by remember { app.store.playerShowHoldSpeedFlow() }.collectAsState(initial = true)
    val iconOnly by remember { app.store.playerIconOnlyFlow() }.collectAsState(initial = true)
    val iconSize by remember { app.store.playerIconSizeFlow() }.collectAsState(initial = 24)
    val topIconSize by remember { app.store.playerTopIconSizeFlow() }.collectAsState(initial = 24)
    val external by remember { app.store.playerExternalButtonFlow() }.collectAsState(initial = true)
    val tvPanels by remember { app.store.playerTvPanelsFlow() }.collectAsState(initial = true)

    StudioCard("Player Controls, Labels & Panels", "Synced live with Settings → Player → Button labels / External player / TV panels") {
        // Live preview of the two control bars
        Box(
            Modifier.fillMaxWidth().height(82.dp).clip(RoundedCornerShape(14.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF162033), Color(0xFF070A12))))
                .border(1.dp, accent.copy(alpha = 0.25f), RoundedCornerShape(14.dp)).padding(9.dp),
        ) {
            if (holdBadge) {
                Text(
                    "2x",
                    fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.Black,
                    modifier = Modifier.align(Alignment.TopCenter).background(accent, RoundedCornerShape(50)).padding(horizontal = 7.dp, vertical = 2.dp),
                )
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                val topDot = (topIconSize / 44f * 18f).coerceIn(8f, 18f).dp
                Box(Modifier.size(topDot).clip(CircleShape).background(Color.White.copy(alpha = 0.22f)), contentAlignment = Alignment.Center) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = Color.White, modifier = Modifier.size((topDot.value * 0.58f).dp))
                }
                Spacer(Modifier.width(7.dp))
                Text("Player preview", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.weight(1f))
                repeat(3) {
                    Box(Modifier.padding(start = 4.dp).size(topDot * 0.72f).clip(CircleShape).background(Color.White.copy(alpha = 0.22f)))
                }
            }
            Row(
                Modifier.align(Alignment.BottomStart).fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val bottomDot = (iconSize / 44f * 20f).coerceIn(8f, 20f).dp
                listOf("Source", "Audio", "Subs", "Speed").forEachIndexed { index, label ->
                    if (iconOnly) {
                        Box(Modifier.size(bottomDot).clip(CircleShape).background(if (index == 0) accent else Color.White.copy(alpha = 0.22f)))
                    } else {
                        Row(
                            Modifier.clip(RoundedCornerShape(50)).background(if (index == 0) accent else Color.White.copy(alpha = 0.16f))
                                .padding(horizontal = 7.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(Modifier.size(5.dp).clip(CircleShape).background(if (index == 0) Color.Black else Color.White))
                            Spacer(Modifier.width(4.dp))
                            Text(label, fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = if (index == 0) Color.Black else Color.White)
                        }
                    }
                }
            }
        }

        StudioToggleRow(
            "Show speed badge while holding",
            "Small badge (like 2x) beside the video while press-and-hold fast-play is active",
            holdBadge,
        ) { on -> scope.launch { runCatching { app.store.setPlayerShowHoldSpeed(on) } } }

        StudioToggleRow(
            "Show icons only",
            "Hide names such as Source, Audio and Subtitles while keeping their icons",
            iconOnly,
        ) { on -> scope.launch { runCatching { app.store.setPlayerIconOnly(on) } } }

        if (iconOnly) {
            StudioCommitSliderRow(
                label = "Bottom icon size",
                value = iconSize.toFloat(),
                range = 20f..44f,
                steps = 5,
                valueText = { "${it.roundToInt()} dp" },
            ) { v ->
                scope.launch { runCatching { app.store.setPlayerIconSize(v.roundToInt().coerceIn(20, 44)) } }
            }
        }
        StudioCommitSliderRow(
            label = "Top icon size",
            value = topIconSize.toFloat(),
            range = 20f..44f,
            steps = 5,
            valueText = { "${it.roundToInt()} dp" },
        ) { v ->
            scope.launch { runCatching { app.store.setPlayerTopIconSize(v.roundToInt().coerceIn(20, 44)) } }
        }
        Text(
            "Top size applies to back, favourite, download, PiP, options and lock above the video.",
            fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        StudioToggleRow(
            "External player row",
            "Offer the video to VLC and other installed players from the player options menu",
            external,
        ) { on -> scope.launch { runCatching { app.store.setPlayerExternalButton(on) } } }

        StudioToggleRow(
            "TV player panels",
            "Use large left-side panels on TV; D-pad navigation stays enabled",
            tvPanels,
        ) { on -> scope.launch { runCatching { app.store.setPlayerTvPanels(on) } } }
    }
}

@Composable
private fun PlayerAudioSubtitleStudioCard(app: HikariApp) {
    val scope = rememberCoroutineScope()
    val accent = MaterialTheme.colorScheme.primary
    val volumeBoost by remember { app.store.volumeBoostFlow() }.collectAsState(initial = false)
    val subsDefault by remember { app.store.subsDefaultOnFlow() }.collectAsState(initial = true)

    StudioCard("Volume & Subtitles", "Synced live with Settings → Player → Volume booster / Subtitles") {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                Modifier.weight(1f).height(54.dp).clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF0C1018))
                    .border(1.dp, if (volumeBoost) accent else Color.White.copy(alpha = 0.12f), RoundedCornerShape(10.dp))
                    .padding(8.dp),
            ) {
                Column(Modifier.align(Alignment.CenterStart)) {
                    Text(if (volumeBoost) "200%" else "100%", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = if (volumeBoost) accent else Color.White)
                    Text("Volume", fontSize = 9.sp, color = Color.White.copy(alpha = 0.6f))
                }
                Row(Modifier.align(Alignment.BottomEnd), horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.Bottom) {
                    repeat(5) { i ->
                        val active = volumeBoost || i < 3
                        Box(Modifier.width(4.dp).height((6 + i * 3).dp).clip(RoundedCornerShape(1.dp)).background(if (active) accent else Color.White.copy(alpha = 0.2f)))
                    }
                }
            }
            Box(
                Modifier.weight(1f).height(54.dp).clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF0C1018))
                    .border(1.dp, if (subsDefault) accent else Color.White.copy(alpha = 0.12f), RoundedCornerShape(10.dp))
                    .padding(8.dp),
            ) {
                Text(
                    "CC",
                    fontSize = 13.sp, fontWeight = FontWeight.Bold, color = if (subsDefault) Color.Black else Color.White.copy(alpha = 0.5f),
                    modifier = Modifier.align(Alignment.CenterStart).background(if (subsDefault) accent else Color.White.copy(alpha = 0.14f), RoundedCornerShape(4.dp)).padding(horizontal = 7.dp, vertical = 4.dp),
                )
                Text(
                    if (subsDefault) "Captions ON" else "Captions OFF",
                    fontSize = 9.sp, color = Color.White.copy(alpha = 0.65f),
                    modifier = Modifier.align(Alignment.BottomEnd),
                )
            }
        }

        StudioToggleRow(
            "Volume booster",
            "Boost quiet audio up to 200% for films with quiet dialogue — applies to the next video you open",
            volumeBoost,
        ) { on -> scope.launch { runCatching { app.store.setVolumeBoost(on) } } }

        StudioToggleRow(
            "Subtitles on by default",
            "Automatically show subtitles when a video opens; off starts with captions hidden",
            subsDefault,
        ) { on -> scope.launch { runCatching { app.store.setSubsDefaultOn(on) } } }
    }
}

@Composable
private fun LoadingScreenStudioCard(app: HikariApp) {
    val scope = rememberCoroutineScope()
    val accent = MaterialTheme.colorScheme.primary
    val showBanner by remember { app.store.showLoadingBannerFlow() }.collectAsState(initial = true)
    val styleKey by remember { app.store.loadingStyleFlow() }.collectAsState(initial = LoadingStyles.POSTER)
    val effects by remember { app.store.loadingEffectsFlow() }.collectAsState(initial = emptySet())
    val logoOn by remember { app.store.loadingLogoFlow() }.collectAsState(initial = true)
    val logoSize by remember { app.store.loadingLogoSizeFlow() }.collectAsState(initial = 100)
    val auraKey by remember { app.store.loadingAuraColorFlow() }.collectAsState(initial = AuraColors.THEME)

    StudioCard("Loading Screen", "Synced live with Settings → Player → Loading screen") {
        StudioToggleRow(
            "Title artwork while loading",
            "Artwork and name until video starts; off shows a plain loading icon instead",
            showBanner,
        ) { on -> scope.launch { runCatching { app.store.setShowLoadingBanner(on) } } }

        if (showBanner) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LoadingStyles.ALL.chunked(2).forEach { pair ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        pair.forEach { s ->
                            val sel = styleKey == s
                            PreviewOptionCard(
                                title = LoadingStyles.label(s),
                                subtitle = LoadingStyles.description(s),
                                selected = sel,
                                modifier = Modifier.weight(1f),
                                preview = { LoadingStyleMiniPreview(s, effects, logoOn, logoSize, auraKey, accent, sel) },
                            ) { scope.launch { runCatching { app.store.setLoadingStyle(s) } } }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }

            Text("Loading effects (combine any)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                StudioChip("None", selected = effects.isEmpty()) {
                    scope.launch { runCatching { app.store.setLoadingEffects(emptySet()) } }
                }
                LoadingEffects.ALL.filter { it != LoadingEffects.NONE }.forEach { effect ->
                    StudioChip(LoadingEffects.label(effect), selected = effect in effects) {
                        val next = effects.toMutableSet()
                        if (!next.add(effect)) next.remove(effect)
                        scope.launch { runCatching { app.store.setLoadingEffects(next) } }
                    }
                }
            }

            if (LoadingEffects.AURA in effects) {
                Text("Aura ring colour", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AuraColors.ALL.forEach { key ->
                        val sel = key == AuraColors.normalize(auraKey)
                        val col = AuraColors.color(key, accent)
                        Column(
                            Modifier.clip(RoundedCornerShape(10.dp)).clickable {
                                scope.launch { runCatching { app.store.setLoadingAuraColor(key) } }
                            }.padding(horizontal = 2.dp, vertical = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(
                                Modifier.size(30.dp).clip(CircleShape).background(col)
                                    .border(if (sel) 2.5.dp else 1.dp, if (sel) Color.White else Color.White.copy(alpha = 0.2f), CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (sel) Icon(Icons.Filled.Check, null, tint = Color.Black, modifier = Modifier.size(14.dp))
                            }
                            Text(AuraColors.label(key), fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                        }
                    }
                }
            }

            StudioToggleRow(
                "Title logo",
                if (logoOn) "Draw the title's own wordmark, like the detail header" else "Draw the title as plain text",
                logoOn,
            ) { on -> scope.launch { runCatching { app.store.setLoadingLogo(on) } } }

            if (logoOn) {
                StudioCommitSliderRow(
                    label = "Title logo size",
                    value = logoSize.toFloat(),
                    range = 50f..160f,
                    steps = 109,
                    valueText = { "${it.roundToInt()}%" },
                ) { v ->
                    scope.launch { runCatching { app.store.setLoadingLogoSize(v.roundToInt().coerceIn(50, 160)) } }
                }
            }
            Text("Applies to the next video you open.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun LoadingStyleMiniPreview(
    styleKey: String,
    effects: Set<String>,
    logoOn: Boolean,
    logoSize: Int,
    auraKey: String,
    accent: Color,
    selected: Boolean,
) {
    val norm = LoadingStyles.normalize(styleKey)
    val aura = AuraColors.color(auraKey, accent)
    val edge = when {
        selected -> accent
        LoadingEffects.AURA in effects -> aura
        else -> Color.White.copy(alpha = 0.25f)
    }
    Box(
        Modifier.fillMaxWidth().height(66.dp).clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF090C12))
            .border(if (LoadingEffects.AURA in effects) 1.5.dp else 1.dp, edge, RoundedCornerShape(8.dp)),
    ) {
        when (norm) {
            LoadingStyles.CINEMATIC -> Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF243653), Color(0xFF06080D)))))
            LoadingStyles.POSTER -> Box(
                Modifier.align(Alignment.Center).fillMaxHeight().width(28.dp).padding(vertical = 6.dp)
                    .clip(RoundedCornerShape(4.dp)).background(Brush.verticalGradient(listOf(accent.copy(alpha = 0.75f), Color(0xFF151B28)))),
            )
            LoadingStyles.SPOTLIGHT -> Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF0A0D14), accent.copy(alpha = 0.38f), Color(0xFF0A0D14)))))
            else -> {}
        }
        when (norm) {
            LoadingStyles.MINIMAL -> Row(Modifier.align(Alignment.Center), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(13.dp).clip(CircleShape).border(1.5.dp, accent, CircleShape))
                Spacer(Modifier.width(5.dp))
                Box(Modifier.width(26.dp).height(3.dp).clip(RoundedCornerShape(2.dp)).background(Color.White.copy(alpha = 0.45f)))
            }
            LoadingStyles.POSTER -> Column(Modifier.align(Alignment.BottomCenter).padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                LoadingLogoMark(logoOn, logoSize, Color.White, center = true)
                Spacer(Modifier.height(3.dp))
                Box(Modifier.width(28.dp).height(2.dp).clip(RoundedCornerShape(1.dp)).background(accent))
            }
            else -> Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                LoadingLogoMark(logoOn, logoSize, Color.White, center = true)
                Spacer(Modifier.height(4.dp))
                Box(Modifier.width(28.dp).height(2.dp).clip(RoundedCornerShape(1.dp)).background(Color.White.copy(alpha = 0.35f)))
            }
        }
        if (LoadingEffects.SHEEN in effects) {
            Box(Modifier.align(Alignment.TopCenter).fillMaxWidth().height(22.dp).background(Brush.horizontalGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.25f), Color.Transparent))))
        }
        if (LoadingEffects.GLOW in effects) {
            Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(20.dp).background(Brush.verticalGradient(listOf(Color.Transparent, accent.copy(alpha = 0.45f)))))
        }
        if (LoadingEffects.FRAME in effects) {
            Box(Modifier.fillMaxSize().padding(4.dp).border(1.dp, Color.White.copy(alpha = 0.55f), RoundedCornerShape(5.dp)))
        }
    }
}

@Composable
private fun LoadingLogoMark(logoOn: Boolean, logoSize: Int, color: Color, center: Boolean) {
    if (logoOn) {
        val w = (36f * (logoSize.coerceIn(50, 160) / 100f)).coerceIn(16f, 52f).dp
        Box(Modifier.width(w).height(6.dp).clip(RoundedCornerShape(2.dp)).background(color))
    } else {
        Text(
            "Title",
            color = color,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = if (center) TextAlign.Center else TextAlign.Start,
        )
    }
}

@Composable
private fun PlayerGesturesStudioCard(app: HikariApp) {
    val scope = rememberCoroutineScope()
    val accent = MaterialTheme.colorScheme.primary
    val swipes by remember { app.store.playerSwipesFlow() }.collectAsState(initial = true)
    val slideSeek by remember { app.store.playerSlideSeekFlow() }.collectAsState(initial = true)
    val pinchZoom by remember { app.store.playerPinchZoomFlow() }.collectAsState(initial = false)
    val decoderMode by remember { app.store.playerDecoderModeFlow() }.collectAsState(initial = "auto")
    val engine by remember { app.store.playerEngineFlow() }.collectAsState(initial = "exo")
    val mpvPolicy by remember { app.store.mpvFailPolicyFlow() }.collectAsState(initial = "ask")

    StudioCard("Player Gestures & Decoder", "Synced live with Customize → Player gestures & decoder") {
        Box(
            Modifier.fillMaxWidth().height(60.dp).clip(RoundedCornerShape(12.dp))
                .background(Brush.horizontalGradient(listOf(Color(0xFF0A0E18), Color(0xFF172236), Color(0xFF0A0E18))))
                .border(1.dp, accent.copy(alpha = 0.25f), RoundedCornerShape(12.dp)).padding(8.dp),
        ) {
            if (swipes) {
                Column(Modifier.align(Alignment.CenterStart), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.width(4.dp).height(38.dp).clip(RoundedCornerShape(2.dp)).background(accent.copy(alpha = 0.65f)))
                    Text("Bri", fontSize = 8.sp, color = Color.White.copy(alpha = 0.65f), modifier = Modifier.padding(top = 2.dp))
                }
                Column(Modifier.align(Alignment.CenterEnd), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.width(4.dp).height(38.dp).clip(RoundedCornerShape(2.dp)).background(accent.copy(alpha = 0.65f)))
                    Text("Vol", fontSize = 8.sp, color = Color.White.copy(alpha = 0.65f), modifier = Modifier.padding(top = 2.dp))
                }
            }
            Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    if (slideSeek) "⇄ Slide to seek" else "Seek gesture off",
                    fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (slideSeek) Color.White else Color.White.copy(alpha = 0.45f),
                )
                Text(
                    if (pinchZoom) "Pinch to zoom up to 4x" else "Pinch zoom off",
                    fontSize = 9.sp, color = if (pinchZoom) accent else Color.White.copy(alpha = 0.45f),
                )
            }
        }

        StudioToggleRow(
            "Brightness & volume swipes",
            "Drag up/down on the video: left half changes brightness, right half changes volume",
            swipes,
        ) { on -> scope.launch { runCatching { app.store.setPlayerSwipes(on) } } }

        StudioToggleRow(
            "Slide to seek",
            "Drag left/right on the video to scrub the timeline with a landing-time preview",
            slideSeek,
        ) { on ->
            HikariCustomStore.update { it.copy(playerSeekDragEnabled = on) }
            scope.launch { runCatching { app.store.setPlayerSlideSeek(on) } }
        }
        val studioSeekCfg by HikariCustomStore.config.collectAsState()
        if (slideSeek && studioSeekCfg.playerSeekDragEnabled) {
            val per10 = (studioSeekCfg.playerSeekDragSeconds / 10.0)
            val per10Label = if (per10 >= 10.0) "${per10.roundToInt()}s" else "${"%.1f".format(per10)}s"
            StudioSliderRow(
                "Drag seek sensitivity",
                "${studioSeekCfg.playerSeekDragSeconds}s / full swipe (~$per10Label per 10%)",
                studioSeekCfg.playerSeekDragSeconds.toFloat(),
                15f..600f,
            ) { v ->
                val snapped = ((v / 5f).roundToInt() * 5).coerceIn(15, 600)
                HikariCustomStore.update { it.copy(playerSeekDragSeconds = snapped) }
            }
        }

        StudioToggleRow(
            "Pinch to zoom (up to 4x)",
            "Pinch with two fingers to zoom the picture; resets when the server changes",
            pinchZoom,
        ) { on -> scope.launch { runCatching { app.store.setPlayerPinchZoom(on) } } }

        Text("Video decoder", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        StudioRadioCard("Best (auto)", "Hardware decode with automatic safe fallback", decoderMode == "auto") {
            scope.launch { runCatching { app.store.setPlayerDecoderMode("auto") } }
        }
        StudioRadioCard("Hardware only", "Force MediaCodec hardware decoding", decoderMode == "hw") {
            scope.launch { runCatching { app.store.setPlayerDecoderMode("hw") } }
        }
        StudioRadioCard("Software only", "CPU/FFmpeg decoding for tricky codecs", decoderMode == "sw") {
            scope.launch { runCatching { app.store.setPlayerDecoderMode("sw") } }
        }

        Text("Playback engine", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        StudioRadioCard("ExoPlayer (default)", "Native Android player with full DRM & DASH support", engine == "exo") {
            scope.launch { runCatching { app.store.setPlayerEngine("exo") } }
        }
        StudioRadioCard("MPV (smooth decoding)", "FFmpeg + libass engine for anime, MKV & wide codecs", engine == "mpv") {
            scope.launch { runCatching { app.store.setPlayerEngine("mpv") } }
        }

        Text("If MPV fails", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        StudioRadioCard("Ask every time", "Prompt to retry or switch to ExoPlayer", mpvPolicy == "ask") {
            scope.launch { runCatching { app.store.setMpvFailPolicy("ask") } }
        }
        StudioRadioCard("Always switch to ExoPlayer", "Fall back to ExoPlayer automatically", mpvPolicy == "always_exo") {
            scope.launch { runCatching { app.store.setMpvFailPolicy("always_exo") } }
        }
        StudioRadioCard("Try MPV first, then ExoPlayer", "Retry MPV silently, then hand off to ExoPlayer", mpvPolicy == "mpv_first") {
            scope.launch { runCatching { app.store.setMpvFailPolicy("mpv_first") } }
        }
        Text("Changes apply the next time the player opens.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private val STUDIO_PLAYER_ICON_COLORS: List<Long> = listOf(
    0xFFFFFFFFL, 0xFFFFD600L, 0xFFFF9800L, 0xFFF44336L, 0xFFE91E63L,
    0xFF9C27B0L, 0xFF2196F3L, 0xFF00E5FFL, 0xFF4CAF50L, 0xFF000000L,
)

private val STUDIO_PLAYER_BUTTON_COLORS: List<Long> = listOf(
    0xB3000000L, 0xB3FFFFFFL, 0xB3FFD600L, 0xB3FF9800L, 0xB3F44336L,
    0xB3E91E63L, 0xB39C27B0L, 0xB32196F3L, 0xB300BCD4L, 0xB34CAF50L,
)

private fun studioPlayerShape(shape: PlayerButtonShape): Shape = when (shape) {
    PlayerButtonShape.DEFAULT -> RoundedCornerShape(50)
    PlayerButtonShape.CIRCLE -> CircleShape
    PlayerButtonShape.ROUNDED -> RoundedCornerShape(12.dp)
    PlayerButtonShape.SQUARE -> RoundedCornerShape(3.dp)
}

private val PlayerButtonShape.studioLabel: String
    get() = when (this) {
        PlayerButtonShape.DEFAULT -> "Default"
        PlayerButtonShape.CIRCLE -> "Circle"
        PlayerButtonShape.ROUNDED -> "Rounded"
        PlayerButtonShape.SQUARE -> "Square"
    }

private fun studioStyleTint(st: ElementStyle): Color = if (st.color != 0) Color(st.color) else Color.White

private fun studioStyleFill(st: ElementStyle, fallback: Color = Color(0x66000000)): Color =
    if (st.bgColor != 0) Color(st.bgColor) else fallback

private fun studioStyleAlpha(st: ElementStyle): Float = if (st.alphaPct > 0) st.alphaPct / 100f else 1f

@Composable
private fun PlayerStyleStudioCard(app: HikariApp) {
    val scope = rememberCoroutineScope()
    val accent = MaterialTheme.colorScheme.primary
    val styleJson by remember { app.store.playerUiStyleFlow() }.collectAsState(initial = "")
    val slotJson by remember { app.store.playerControlsFlow() }.collectAsState(initial = "")
    var style by remember { mutableStateOf(PlayerUiStyle()) }
    var layout by remember { mutableStateOf(PlayerControlsConfig.defaults()) }
    var selectedKey by remember { mutableStateOf(PlayerElements.ALL) }
    LaunchedEffect(styleJson) { style = PlayerUiStyle.decode(styleJson) }
    LaunchedEffect(slotJson) { layout = PlayerControlsConfig.decode(slotJson) }

    fun saveStyle(next: PlayerUiStyle) {
        style = next
        scope.launch { runCatching { app.store.setPlayerUiStyle(PlayerUiStyle.encode(next)) } }
    }
    fun saveSlot(control: PlayerControl, slot: PlayerControlSlot) {
        val next = layout.toMutableMap()
        next[control] = slot
        layout = next
        scope.launch { runCatching { app.store.setPlayerControls(PlayerControlsConfig.encode(next)) } }
    }

    StudioCard("Player UI Style Editor", "Live preview · move, resize, shape & recolour every player button") {
        StudioPlayerStylePreview(style, layout, accent)

        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Quick looks", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            TextButton(onClick = { saveStyle(PlayerUiStyle()) }) { Text("Reset all", fontSize = 11.5.sp) }
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            PlayerUiPresets.list.forEach { p ->
                StudioChip(p.label, selected = style == p.style) { saveStyle(p.style) }
            }
        }

        var gapDraft by remember(style.gapDp) { mutableStateOf(if (style.gapDp < 0) -1f else style.gapDp.toFloat()) }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Gap between buttons", fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Text(if (style.gapDp < 0) "Default" else "${style.gapDp} dp", fontSize = 12.sp, fontFamily = FontFamily.Monospace, color = accent)
        }
        Slider(
            value = gapDraft,
            modifier = Modifier.fillMaxWidth().tvSliderDpadEscape(),
            onValueChange = { gapDraft = it },
            onValueChangeFinished = {
                val v = gapDraft.roundToInt()
                val g = if (v < PlayerUiStyle.GAP_MIN) -1 else v.coerceAtMost(PlayerUiStyle.GAP_MAX)
                gapDraft = if (g < 0) -1f else g.toFloat()
                saveStyle(style.copy(gapDp = g))
            },
            valueRange = -1f..PlayerUiStyle.GAP_MAX.toFloat(),
            steps = PlayerUiStyle.GAP_MAX,
        )

        Text("Tap an element to edit it", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            PlayerElements.list.forEach { info ->
                val edited = !style.get(info.key).isDefault
                StudioChip(if (edited) info.label + " •" else info.label, selected = selectedKey == info.key) {
                    selectedKey = info.key
                }
            }
        }
        Text(
            "\"All buttons\" changes every button at once; an element's own settings win over it. Changes apply the next time the player opens.",
            fontSize = 10.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        PlayerStyleElementEditor(
            elementKey = selectedKey,
            style = style,
            layout = layout,
            onChange = { next -> saveStyle(style.withElement(selectedKey, next)) },
            onSlotChange = { control, slot -> saveSlot(control, slot) },
        )
    }
}

@Composable
private fun PlayerStyleElementEditor(
    elementKey: String,
    style: PlayerUiStyle,
    layout: Map<PlayerControl, PlayerControlSlot>,
    onChange: (ElementStyle) -> Unit,
    onSlotChange: (PlayerControl, PlayerControlSlot) -> Unit,
) {
    val info = PlayerElements.info(elementKey) ?: PlayerElements.list.first()
    val st = style.get(info.key)
    val accent = MaterialTheme.colorScheme.primary

    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.45f))
            .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(14.dp)).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(info.label, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            if (!st.isDefault) {
                TextButton(onClick = { onChange(ElementStyle()) }) { Text("Reset", fontSize = 11.sp) }
            }
        }

        val control = info.control
        if (control != null) {
            val slot = layout[control] ?: control.defaultSlot
            Text("Where it sits", fontSize = 12.sp, fontWeight = FontWeight.Medium)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PlayerControlSlot.entries.forEach { option ->
                    StudioChip(option.label, selected = slot == option) { onSlotChange(control, option) }
                }
            }
        }

        if (PlayerElements.hasSize(info.kind)) {
            val min = PlayerElements.sizeMin(info.kind)
            val max = PlayerElements.sizeMax(info.kind)
            val off = (min - 1).toFloat()
            StudioCommitSliderRow(
                label = PlayerElements.sizeLabel(info.kind),
                value = if (st.sizeDp <= 0) off else st.sizeDp.toFloat(),
                range = off..max.toFloat(),
                steps = max - min,
                valueText = { v ->
                    val n = v.roundToInt()
                    if (n < min) "Default" else "$n"
                },
            ) { v ->
                val n = v.roundToInt()
                val size = if (n < min) 0 else n.coerceAtMost(max)
                onChange(st.copy(sizeDp = size))
            }
        }

        if (PlayerElements.hasShape(info.kind)) {
            Text("Shape", fontSize = 12.sp, fontWeight = FontWeight.Medium)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PlayerButtonShape.entries.forEach { shape ->
                    StudioShapeChoice(
                        shape = shape,
                        selected = st.shape == shape,
                        modifier = Modifier.weight(1f),
                    ) { onChange(st.copy(shape = shape)) }
                }
            }
        }

        Text(PlayerElements.colorLabel(info.kind), fontSize = 12.sp, fontWeight = FontWeight.Medium)
        StudioSwatchRow(STUDIO_PLAYER_ICON_COLORS, st.color) { argb -> onChange(st.copy(color = argb)) }

        if (PlayerElements.hasShape(info.kind)) {
            Text("Button colour", fontSize = 12.sp, fontWeight = FontWeight.Medium)
            StudioSwatchRow(STUDIO_PLAYER_BUTTON_COLORS, st.bgColor) { argb -> onChange(st.copy(bgColor = argb)) }
        }

        val aMin = PlayerElements.ALPHA_MIN
        val aMax = PlayerElements.ALPHA_MAX
        val aOff = (aMin - 1).toFloat()
        StudioCommitSliderRow(
            label = "Opacity",
            value = if (st.alphaPct <= 0) aOff else st.alphaPct.toFloat(),
            range = aOff..aMax.toFloat(),
            steps = aMax - aMin,
            valueText = { v ->
                val n = v.roundToInt()
                if (n < aMin) "Default" else "$n%"
            },
        ) { v ->
            val n = v.roundToInt()
            val pct = if (n < aMin) 0 else n.coerceAtMost(aMax)
            onChange(st.copy(alphaPct = pct))
        }

        if (info.key != PlayerElements.ALL) {
            val nudge = PlayerElements.NUDGE_MAX
            StudioCommitSliderRow(
                label = "Move left / right",
                value = st.dx.toFloat(),
                range = -nudge.toFloat()..nudge.toFloat(),
                steps = nudge * 2 - 1,
                valueText = { "${it.roundToInt()} dp" },
            ) { v -> onChange(st.copy(dx = v.roundToInt().coerceIn(-nudge, nudge))) }
            StudioCommitSliderRow(
                label = "Move up / down",
                value = st.dy.toFloat(),
                range = -nudge.toFloat()..nudge.toFloat(),
                steps = nudge * 2 - 1,
                valueText = { "${it.roundToInt()} dp" },
            ) { v -> onChange(st.copy(dy = v.roundToInt().coerceIn(-nudge, nudge))) }
        }
    }
}

@Composable
private fun StudioShapeChoice(
    shape: PlayerButtonShape,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    Column(
        modifier.clip(RoundedCornerShape(10.dp))
            .border(if (selected) 2.dp else 1.dp, if (selected) accent else Color.White.copy(alpha = 0.14f), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick).padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(22.dp).clip(studioPlayerShape(shape)).background(if (selected) accent else Color.White.copy(alpha = 0.35f)))
        Spacer(Modifier.height(4.dp))
        Text(
            shape.studioLabel,
            fontSize = 9.sp,
            maxLines = 1,
            color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun StudioSwatchRow(colors: List<Long>, selected: Int, onPick: (Int) -> Unit) {
    val accent = MaterialTheme.colorScheme.primary
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(28.dp).clip(CircleShape)
                .border(if (selected == 0) 2.dp else 1.dp, if (selected == 0) accent else Color.White.copy(alpha = 0.3f), CircleShape)
                .clickable { onPick(0) },
            contentAlignment = Alignment.Center,
        ) { Text("Auto", fontSize = 8.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        colors.forEach { c ->
            val argb = c.toInt()
            val sel = selected == argb
            Box(
                Modifier.size(28.dp).clip(CircleShape).background(Color(c))
                    .border(if (sel) 3.dp else 1.dp, if (sel) accent else Color.White.copy(alpha = 0.3f), CircleShape)
                    .clickable { onPick(argb) },
            )
        }
    }
}

@Composable
private fun StudioPlayerStylePreview(
    style: PlayerUiStyle,
    layout: Map<PlayerControl, PlayerControlSlot>,
    accent: Color,
) {
    val gap = if (style.gapDp >= 0) style.gapDp else 4
    Box(
        Modifier.fillMaxWidth().height(200.dp).clip(RoundedCornerShape(14.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF1B2335), Color(0xFF070A14))))
            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(14.dp)).padding(9.dp),
    ) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                StudioPreviewIconButton(PlayerElements.BACK, Icons.AutoMirrored.Filled.ArrowBack, style, accent, 24)
                Spacer(Modifier.width(6.dp))
                val t = style.get(PlayerElements.TITLE)
                Text(
                    "Mirzapur: The Movie",
                    color = studioStyleTint(t),
                    fontSize = (if (t.sizeDp > 0) t.sizeDp.coerceIn(8, 20) else 10).sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).offset(t.dx.dp, t.dy.dp).alpha(studioStyleAlpha(t)),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(gap.dp), verticalAlignment = Alignment.CenterVertically) {
                    PlayerControl.entries
                        .filter { (layout[it] ?: it.defaultSlot) == PlayerControlSlot.TOP_BAR }
                        .forEach { c ->
                            StudioPreviewPill(style.resolved(PlayerElements.pillKey(c)), c.label.take(1))
                        }
                }
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                StudioPreviewIconButton(PlayerElements.PREV, Icons.Filled.SkipPrevious, style, accent, 26)
                Spacer(Modifier.width(5.dp))
                StudioPreviewTextButton(PlayerElements.REWIND, "10", style, accent, 26)
                Spacer(Modifier.width(5.dp))
                StudioPreviewIconButton(PlayerElements.PLAY, Icons.Filled.PlayArrow, style, accent, 42, accentFill = true)
                Spacer(Modifier.width(5.dp))
                StudioPreviewTextButton(PlayerElements.FORWARD, "10", style, accent, 26)
                Spacer(Modifier.width(5.dp))
                StudioPreviewIconButton(PlayerElements.NEXT, Icons.Filled.SkipNext, style, accent, 26)
            }

            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    val pos = style.get(PlayerElements.POSITION)
                    Text(
                        "00:14",
                        color = studioStyleTint(pos),
                        fontSize = (if (pos.sizeDp > 0) pos.sizeDp.coerceIn(8, 18) else 9).sp,
                        modifier = Modifier.offset(pos.dx.dp, pos.dy.dp).alpha(studioStyleAlpha(pos)),
                    )
                    val bar = style.get(PlayerElements.PROGRESS)
                    val played = if (bar.color != 0) Color(bar.color) else accent
                    Box(
                        Modifier.weight(1f).padding(horizontal = 6.dp).offset(bar.dx.dp, bar.dy.dp)
                            .alpha(studioStyleAlpha(bar)).height(12.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Box(Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)).background(Color.White.copy(alpha = 0.25f))) {
                            Box(Modifier.fillMaxWidth(0.34f).height(4.dp).clip(RoundedCornerShape(2.dp)).background(played))
                        }
                    }
                    val dur = style.get(PlayerElements.DURATION)
                    Text(
                        "1:20:00",
                        color = studioStyleTint(dur),
                        fontSize = (if (dur.sizeDp > 0) dur.sizeDp.coerceIn(8, 18) else 9).sp,
                        modifier = Modifier.offset(dur.dx.dp, dur.dy.dp).alpha(studioStyleAlpha(dur)),
                    )
                }
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(gap.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PlayerControl.entries
                        .filter {
                            val s = layout[it] ?: it.defaultSlot
                            s == PlayerControlSlot.BOTTOM_LEFT || s == PlayerControlSlot.BOTTOM_RIGHT
                        }
                        .forEach { c ->
                            StudioPreviewPill(style.resolved(PlayerElements.pillKey(c)), c.label.take(1))
                        }
                }
                val hidden = PlayerControl.entries.filter { (layout[it] ?: it.defaultSlot) == PlayerControlSlot.HIDDEN }
                if (hidden.isNotEmpty()) {
                    Text(
                        "Hidden: " + hidden.joinToString(", ") { it.label },
                        fontSize = 8.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun StudioPreviewIconButton(
    key: String,
    icon: ImageVector,
    style: PlayerUiStyle,
    accent: Color,
    defaultDp: Int,
    accentFill: Boolean = false,
) {
    val st = style.resolved(key)
    val side = (if (st.sizeDp > 0) st.sizeDp else defaultDp).coerceIn(18, 56).dp
    val shape = studioPlayerShape(st.shape)
    val fill = when {
        st.bgColor != 0 -> Color(st.bgColor)
        accentFill -> accent
        else -> Color(0x66000000)
    }
    val tint = when {
        st.color != 0 -> Color(st.color)
        accentFill && st.bgColor == 0 -> Color.Black
        else -> Color.White
    }
    Box(
        Modifier.offset(st.dx.dp, st.dy.dp).alpha(studioStyleAlpha(st)).size(side).clip(shape).background(fill),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size((side.value * 0.55f).dp))
    }
}

@Composable
private fun StudioPreviewTextButton(
    key: String,
    text: String,
    style: PlayerUiStyle,
    accent: Color,
    defaultDp: Int,
) {
    val st = style.resolved(key)
    val side = (if (st.sizeDp > 0) st.sizeDp else defaultDp).coerceIn(18, 50).dp
    val shape = studioPlayerShape(st.shape)
    val fill = studioStyleFill(st)
    val tint = studioStyleTint(st)
    Box(
        Modifier.offset(st.dx.dp, st.dy.dp).alpha(studioStyleAlpha(st)).size(side).clip(shape).background(fill),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = tint, fontSize = (side.value * 0.34f).sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
private fun StudioPreviewPill(st: ElementStyle, letter: String) {
    val side = (if (st.sizeDp > 0) st.sizeDp else 22).coerceIn(14, 42).dp
    val shape = studioPlayerShape(st.shape)
    val fill = studioStyleFill(st)
    val tint = studioStyleTint(st)
    Box(
        Modifier.offset(st.dx.dp, st.dy.dp).alpha(studioStyleAlpha(st)).size(side).clip(shape).background(fill),
        contentAlignment = Alignment.Center,
    ) {
        Text(letter, color = tint, fontSize = (side.value * 0.34f).sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

// ═════════════════════════════════════════════════════════════════════════════
// Server tab — AppStore-backed extras (synced with Settings → Playback & Servers)
// ═════════════════════════════════════════════════════════════════════════════

@Composable
private fun StudioCommitSliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int,
    valueText: (Float) -> String,
    onCommit: (Float) -> Unit,
) {
    var draft by remember(value, range, steps) {
        mutableStateOf(value.coerceIn(range.start, range.endInclusive))
    }
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Text(
                valueText(draft),
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Slider(
            value = draft,
            modifier = Modifier.fillMaxWidth().tvSliderDpadEscape(),
            onValueChange = { draft = it },
            onValueChangeFinished = { onCommit(draft) },
            valueRange = range,
            steps = steps.coerceAtLeast(0),
        )
    }
}

@Composable
private fun StudioPickerRow(
    value: String,
    supporting: String,
    modifier: Modifier = Modifier,
    title: String? = null,
    onClick: () -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.5f))
            .border(1.dp, Color.White.copy(alpha = 0.09f), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick).padding(horizontal = 11.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            if (title != null) {
                Text(title, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text(value, fontSize = 12.sp, fontWeight = if (title == null) FontWeight.SemiBold else FontWeight.Medium, color = accent, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(supporting, fontSize = 10.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Text("›", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = accent)
    }
}

@Composable
private fun ServerStoreSections(app: HikariApp) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ServerSearchStudioCard(app)
        TrackerServersStudioCard(app)
        StudioCard("Server Time", "Global, per-extension (5–180s) & MPV start wait (16s)") {
            Text(
                "Managed in the dedicated Server Time tab above (synced live with Settings → Server search time).",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        PlaybackStartStudioCard(app)
        RecommendationsStudioCard(app)
    }
}

private val ProviderType.studioFamilyEngine: Boolean
    get() = this != ProviderType.NUVIO && this != ProviderType.STREMIO &&
        this != ProviderType.IPTV && this != ProviderType.MANGA

@Composable
private fun StudioFamilyChoiceRow(
    groupLabel: String,
    engineIds: Set<String>,
    familyOn: Boolean,
    pickedIds: Set<String>,
    onOpen: () -> Unit,
) {
    val kept = if (familyOn) engineIds else pickedIds.intersect(engineIds)
    StudioPickerRow(
        value = when {
            engineIds.isEmpty() -> "No $groupLabel extensions installed"
            kept.isEmpty() -> "Choose $groupLabel extensions"
            familyOn -> "All $groupLabel extensions (${engineIds.size})"
            else -> "${kept.size} $groupLabel"
        },
        supporting = "Tap to choose individual $groupLabel extensions",
        onClick = onOpen,
    )
}

@Composable
private fun ServerSearchStudioCard(app: HikariApp) {
    val scope = rememberCoroutineScope()
    val accent = MaterialTheme.colorScheme.primary
    val searchAll by remember { app.store.searchAllExtensionsFlow() }.collectAsState(initial = false)
    val families by remember { app.store.engineFamiliesFlow() }.collectAsState(initial = setOf("NUVIO", "STREMIO"))
    val nuvioAll by remember { app.store.nuvioSearchAllFlow() }.collectAsState(initial = true)
    val stremioAll by remember { app.store.stremioSearchAllFlow() }.collectAsState(initial = true)
    val nuvioIds by remember { app.store.searchNuvioIdsFlow() }.collectAsState(initial = emptySet())
    val stremioIds by remember { app.store.searchStremioIdsFlow() }.collectAsState(initial = emptySet())
    val familyIds by remember { app.store.searchFamilyIdsFlow() }.collectAsState(initial = emptySet())
    val exceptionOn by remember { app.store.searchExceptionOnFlow() }.collectAsState(initial = false)
    val exceptionIds by remember { app.store.searchExceptionIdsFlow() }.collectAsState(initial = emptySet())
    val exceptionTypes by remember { app.store.searchExceptionTypesFlow() }.collectAsState(initial = emptySet())
    val exceptionExcludes by remember { app.store.searchExceptionExcludesFlow() }.collectAsState(initial = emptySet())
    val effectiveIds by remember { app.store.activeSearchExceptionsFlow() }.collectAsState(initial = emptySet())
    val installed by app.providers.providers.collectAsState()
    val installedEnabled = installed.filter { it.config.enabled }
    val enginesHere = remember(installedEnabled) {
        installedEnabled.map { it.config.type }.distinct().sortedBy { it.groupLabel }
    }
    val chosenHere = installedEnabled.filter { it.config.id in exceptionIds }
    var pickerEngine by remember { mutableStateOf<ProviderType?>(null) }
    var exceptionPickerOpen by remember { mutableStateOf(false) }
    var engineFilter by remember { mutableStateOf<String?>(null) }

    StudioCard("Server Search", "Synced live with Settings → Server search · applies from the next search") {
        // Live scope map
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                .background(Brush.horizontalGradient(listOf(Color(0xFF101624), accent.copy(alpha = 0.20f))))
                .border(1.dp, accent.copy(alpha = 0.25f), RoundedCornerShape(12.dp)).padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text("SEARCH SCOPE", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = accent, letterSpacing = 1.sp)
                Text(
                    when {
                        searchAll -> "All installed extensions, every title"
                        else -> "Opened extension only + your switches below"
                    },
                    fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            val scopeCount = if (searchAll) installedEnabled.size else installedEnabled.count { p ->
                when (p.config.type) {
                    ProviderType.NUVIO -> nuvioAll || p.config.id in nuvioIds
                    ProviderType.STREMIO -> stremioAll || p.config.id in stremioIds
                    else -> p.config.type.name in families || p.config.id in familyIds
                } || (exceptionOn && p.config.id in effectiveIds)
            }
            Text(
                "$scopeCount/${installedEnabled.size}",
                fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.Black,
                modifier = Modifier.background(accent, RoundedCornerShape(50)).padding(horizontal = 8.dp, vertical = 3.dp),
            )
        }

        StudioToggleRow(
            "Search all installed extensions",
            if (searchAll) "Every installed extension is asked for servers, for every title"
            else "Only the extension the title was opened from",
            searchAll,
        ) { on -> scope.launch { runCatching { app.store.setSearchAllExtensions(on) } } }

        Text("Per-engine family search", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        StudioToggleRow(
            "Search every Nuvio provider",
            if (nuvioAll) "A Nuvio title is also searched in your other Nuvio providers"
            else "A Nuvio title plays from that provider alone",
            nuvioAll,
        ) { on -> scope.launch { runCatching { app.store.setNuvioSearchAll(on) } } }
        StudioFamilyChoiceRow(
            groupLabel = ProviderType.NUVIO.groupLabel,
            engineIds = installedEnabled.filter { it.config.type == ProviderType.NUVIO }.map { it.config.id }.toSet(),
            familyOn = nuvioAll,
            pickedIds = nuvioIds,
            onOpen = { pickerEngine = ProviderType.NUVIO },
        )

        StudioToggleRow(
            "Search every Stremio addon",
            if (stremioAll) "A Stremio title is also searched in your other Stremio addons"
            else "A Stremio title plays from that addon alone",
            stremioAll,
        ) { on -> scope.launch { runCatching { app.store.setStremioSearchAll(on) } } }
        StudioFamilyChoiceRow(
            groupLabel = ProviderType.STREMIO.groupLabel,
            engineIds = installedEnabled.filter { it.config.type == ProviderType.STREMIO }.map { it.config.id }.toSet(),
            familyOn = stremioAll,
            pickedIds = stremioIds,
            onOpen = { pickerEngine = ProviderType.STREMIO },
        )

        enginesHere.filter { it.studioFamilyEngine }.forEach { type ->
            val on = type.name in families
            StudioToggleRow(
                "Search every ${type.groupLabel}",
                if (on) "A title from one of them is also searched in your other ${type.groupLabel}"
                else "A title plays from the ${type.groupLabel} repo you opened it from",
                on,
            ) { value -> scope.launch { runCatching { app.store.setEngineFamily(type, value) } } }
            StudioFamilyChoiceRow(
                groupLabel = type.groupLabel,
                engineIds = installedEnabled.filter { it.config.type == type }.map { it.config.id }.toSet(),
                familyOn = on,
                pickedIds = familyIds,
                onOpen = { pickerEngine = type },
            )
        }

        StudioToggleRow(
            "Exception extensions",
            "These repos are always searched, whichever extension you opened",
            exceptionOn,
        ) { on -> scope.launch { runCatching { app.store.setSearchExceptionOn(on) } } }

        if (exceptionOn) {
            val markedEngines = enginesHere.filter { it.name in exceptionTypes }
            StudioPickerRow(
                value = when {
                    effectiveIds.isEmpty() -> "Choose extensions or engines"
                    effectiveIds.size == 1 -> installedEnabled
                        .firstOrNull { it.config.id in effectiveIds }
                        ?.config?.name?.takeIf { it.isNotBlank() }
                        ?: "1 extension chosen"
                    else -> "${effectiveIds.size} extensions chosen"
                },
                supporting = when {
                    markedEngines.isNotEmpty() -> buildString {
                        append("Whole engines: ")
                        append(markedEngines.joinToString(", ") { it.groupLabel })
                        if (exceptionExcludes.isNotEmpty()) append(" · ${exceptionExcludes.size} left out")
                        if (chosenHere.isNotEmpty()) append(" · ${chosenHere.size} picked by name")
                    }
                    effectiveIds.isEmpty() -> "Tap to pick whole engines (every CloudStream repo), or single extensions"
                    else -> chosenHere.joinToString(" · ") { it.config.name.ifBlank { it.config.id } }
                },
                onClick = { exceptionPickerOpen = true },
            )
            Text(
                "Any title you play from another extension is also searched through the repos you pick here — even with the switch above off — and their servers join the same list.",
                fontSize = 10.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text("Applies from the next search you start.", fontSize = 10.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }

    if (exceptionPickerOpen) {
        val listed = if (engineFilter == null) installedEnabled
        else installedEnabled.filter { it.config.type.name == engineFilter }
        MultiChoiceDialog(
            title = "Exception extensions",
            items = listed
                .sortedWith(
                    compareBy(
                        { it.config.name.ifBlank { it.config.id }.lowercase() },
                        { it.config.id },
                    )
                )
                .map {
                    val byEngine = it.config.type.name in exceptionTypes
                    val optedOut = it.config.id in exceptionExcludes
                    ChoiceItem(
                        key = it.config.id,
                        label = it.config.name.ifBlank { it.config.id },
                        supporting = buildString {
                            append(it.config.type.groupLabel)
                            if (byEngine) {
                                append(" · ")
                                append(if (optedOut) "left out of its engine" else "from its engine chip")
                            }
                        },
                    )
                },
            selectedKeys = effectiveIds,
            onToggle = { id ->
                val type = installedEnabled.firstOrNull { it.config.id == id }?.config?.type
                val byEngine = type != null && type.name in exceptionTypes
                if (id in effectiveIds) {
                    if (byEngine) {
                        scope.launch { runCatching { app.store.setSearchExceptionExcludes(exceptionExcludes + id) } }
                    } else {
                        scope.launch { runCatching { app.store.setSearchExceptionIds(exceptionIds - id) } }
                    }
                } else {
                    scope.launch {
                        runCatching { app.store.setSearchExceptionExcludes(exceptionExcludes - id) }
                        if (!byEngine) runCatching { app.store.setSearchExceptionIds(exceptionIds + id) }
                    }
                }
            },
            onDismiss = { exceptionPickerOpen = false },
            searchable = true,
            searchPlaceholder = "Search extensions",
            footnote = "Tap an engine to see only its extensions and mark all of them — then tap whichever ones you do NOT want. They are always searched for titles you open elsewhere, and never searched sideways when you are inside them.",
            headerContent = {
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    StudioChip(
                        label = "All engines",
                        selected = enginesHere.isNotEmpty() && enginesHere.all { it.name in exceptionTypes },
                    ) {
                        engineFilter = null
                        val all = enginesHere.map { it.name }.toSet()
                        val next = if (exceptionTypes.containsAll(all) && all.isNotEmpty()) exceptionTypes - all else exceptionTypes + all
                        scope.launch {
                            runCatching { app.store.setSearchExceptionTypes(next) }
                            runCatching { app.store.setSearchExceptionExcludes(emptySet()) }
                        }
                    }
                    enginesHere.forEach { engine ->
                        val on = engine.name in exceptionTypes
                        val isListed = engineFilter == engine.name
                        StudioChip(
                            label = if (isListed) engine.groupLabel + " •" else engine.groupLabel,
                            selected = on,
                        ) {
                            val marking = !isListed || !on
                            engineFilter = if (isListed) null else engine.name
                            val next = exceptionTypes.toMutableSet().apply {
                                if (marking) add(engine.name) else remove(engine.name)
                            }
                            scope.launch {
                                runCatching { app.store.setSearchExceptionTypes(next) }
                                val ids = installedEnabled
                                    .filter { it.config.type.name == engine.name }
                                    .map { it.config.id }
                                    .toSet()
                                runCatching { app.store.setSearchExceptionExcludes(exceptionExcludes - ids) }
                            }
                        }
                    }
                }
            },
        )
    }

    val spe = pickerEngine
    if (spe != null) {
        val list = installedEnabled.filter { it.config.type == spe }
            .sortedBy { it.config.name.ifBlank { it.config.id }.lowercase() }
        val ids = list.map { it.config.id }.toSet()
        val on = when (spe) {
            ProviderType.NUVIO -> nuvioAll
            ProviderType.STREMIO -> stremioAll
            else -> spe.name in families
        }
        val selected = if (on) ids else when (spe) {
            ProviderType.NUVIO -> nuvioIds.intersect(ids)
            ProviderType.STREMIO -> stremioIds.intersect(ids)
            else -> familyIds.intersect(ids)
        }
        MultiChoiceDialog(
            title = "${spe.groupLabel} servers",
            items = list.map { ChoiceItem(key = it.config.id, label = it.config.name.ifBlank { it.config.id }, supporting = it.config.type.groupLabel) },
            selectedKeys = selected,
            onToggle = { id ->
                scope.launch {
                    val next = selected.toMutableSet()
                    if (!next.add(id)) next.remove(id)
                    val allPicked = next.size == ids.size && ids.isNotEmpty()
                    when (spe) {
                        ProviderType.NUVIO -> {
                            runCatching { app.store.setNuvioSearchAll(allPicked) }
                            runCatching {
                                app.store.setSearchNuvioIds(if (allPicked) nuvioIds - ids else (nuvioIds - ids) + next)
                            }
                        }
                        ProviderType.STREMIO -> {
                            runCatching { app.store.setStremioSearchAll(allPicked) }
                            runCatching {
                                app.store.setSearchStremioIds(if (allPicked) stremioIds - ids else (stremioIds - ids) + next)
                            }
                        }
                        else -> {
                            runCatching { app.store.setEngineFamily(spe, allPicked) }
                            runCatching {
                                app.store.setSearchFamilyIds(if (allPicked) familyIds - ids else (familyIds - ids) + next)
                            }
                        }
                    }
                }
            },
            onDismiss = { pickerEngine = null },
            searchable = true,
            searchPlaceholder = "Search ${spe.groupLabel} extensions",
            footnote = "Scrollable list — tap again to unselect. Only the extensions you keep selected are searched when the family switch above is off.",
        )
    }
}

@Composable
private fun TrackerServersStudioCard(app: HikariApp) {
    val scope = rememberCoroutineScope()
    val accent = MaterialTheme.colorScheme.primary
    val trackerAll by remember { app.store.trackerServerSearchAllFlow() }.collectAsState(initial = true)
    val trackerNuvioAll by remember { app.store.trackerNuvioSearchAllFlow() }.collectAsState(initial = true)
    val trackerStremioAll by remember { app.store.trackerStremioSearchAllFlow() }.collectAsState(initial = true)
    val trackerFamilies by remember { app.store.trackerEngineFamiliesFlow() }.collectAsState(initial = setOf(ProviderType.NUVIO.name, ProviderType.STREMIO.name))
    val trackerProviderIds by remember { app.store.trackerProviderIdsFlow() }.collectAsState(initial = emptySet())
    val installed by app.providers.providers.collectAsState()
    val enabled = installed.filter { it.config.enabled }
    val engines = remember(enabled) {
        enabled.filterNot {
            com.hikari.app.providers.seanime.SeanimeProvider.isMangaExtension(it.config)
        }.map { it.config.type }.distinct()
            .filter { it != ProviderType.IPTV && it != ProviderType.MANGA && it != ProviderType.ANYMEX_MANGA }
            .sortedBy { it.groupLabel }
    }
    var pickerEngine by remember { mutableStateOf<ProviderType?>(null) }

    fun familyOn(t: ProviderType): Boolean = when (t) {
        ProviderType.NUVIO -> trackerNuvioAll
        ProviderType.STREMIO -> trackerStremioAll
        else -> t.name in trackerFamilies
    }

    StudioCard("Tracker Servers", "Tracker-only source choices · existing server-search options above stay unchanged") {
        Box(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                .background(Brush.horizontalGradient(listOf(Color(0xFF101624), accent.copy(alpha = 0.18f))))
                .border(1.dp, accent.copy(alpha = 0.25f), RoundedCornerShape(12.dp)).padding(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f)) {
                    Text("TRACKER ROUTING", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = accent, letterSpacing = 1.sp)
                    Text(
                        if (trackerAll) "Uses the tracker-only source choices below" else "Off — normal server search is used",
                        fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = Color.White,
                    )
                }
                Text(
                    if (trackerAll) "${enabled.count { p -> familyOn(p.config.type) || p.config.id in trackerProviderIds }}/${enabled.size}" else "OFF",
                    fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.Black,
                    modifier = Modifier.background(accent, RoundedCornerShape(50)).padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
        }
        StudioToggleRow(
            "Search tracker servers",
            "Use the tracker-only source choices below",
            trackerAll,
        ) { on -> scope.launch { runCatching { app.store.setTrackerServerSearchAll(on) } } }

        if (trackerAll) {
            if (engines.isEmpty()) {
                Text("No tracker-capable engines installed yet.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            engines.forEach { t ->
                val ids = enabled.filter { it.config.type == t }.map { it.config.id }.toSet()
                val on = familyOn(t)
                StudioToggleRow(
                    "Search every ${t.groupLabel}",
                    "Use every installed ${t.groupLabel} for tracker titles",
                    on,
                ) { v ->
                    scope.launch {
                        runCatching {
                            when (t) {
                                ProviderType.NUVIO -> app.store.setTrackerNuvioSearchAll(v)
                                ProviderType.STREMIO -> app.store.setTrackerStremioSearchAll(v)
                                else -> app.store.setTrackerEngineFamily(t, v)
                            }
                        }
                    }
                }
                StudioFamilyChoiceRow(
                    groupLabel = t.groupLabel,
                    engineIds = ids,
                    familyOn = on,
                    pickedIds = trackerProviderIds,
                    onOpen = { pickerEngine = t },
                )
            }
            Text("These source choices apply only to titles opened from tracker libraries.", fontSize = 10.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }

    val pe = pickerEngine
    if (pe != null) {
        val list = enabled.filter { it.config.type == pe }
            .sortedBy { it.config.name.ifBlank { it.config.id }.lowercase() }
        val ids = list.map { it.config.id }.toSet()
        val on = familyOn(pe)
        val selected = if (on) ids else trackerProviderIds.intersect(ids)
        MultiChoiceDialog(
            title = "${pe.groupLabel} tracker servers",
            items = list.map { ChoiceItem(key = it.config.id, label = it.config.name.ifBlank { it.config.id }, supporting = it.config.type.groupLabel) },
            selectedKeys = selected,
            onToggle = { id ->
                scope.launch {
                    val next = selected.toMutableSet()
                    if (!next.add(id)) next.remove(id)
                    val allPicked = next.size == ids.size && ids.isNotEmpty()
                    when (pe) {
                        ProviderType.NUVIO -> runCatching { app.store.setTrackerNuvioSearchAll(allPicked) }
                        ProviderType.STREMIO -> runCatching { app.store.setTrackerStremioSearchAll(allPicked) }
                        else -> runCatching { app.store.setTrackerEngineFamily(pe, allPicked) }
                    }
                    runCatching {
                        app.store.setTrackerProviderIds(if (allPicked) trackerProviderIds - ids else (trackerProviderIds - ids) + next)
                    }
                }
            },
            onDismiss = { pickerEngine = null },
            searchable = true,
            searchPlaceholder = "Search ${pe.groupLabel} extensions",
            footnote = "Scrollable list — tap again to unselect. Select only the extensions you want tracker titles to search.",
        )
    }
}

@Composable
private fun ServerTimeSection() {
    val app = HikariApp.instance
    val scope = rememberCoroutineScope()
    val accent = MaterialTheme.colorScheme.primary
    val allSecs by remember { app.store.serverTimeoutAllFlow() }.collectAsState(initial = 0)
    val overrides by remember { app.store.serverTimeoutsFlow() }.collectAsState(initial = emptyMap())
    val mpvSecs by remember { app.store.mpvStartTimeoutFlow() }.collectAsState(
        initial = com.hikari.app.data.ServerTimeDefaults.MPV_START_DEFAULT_SECS,
    )
    val masterOn = allSecs in com.hikari.app.data.ServerTimeDefaults.MIN_SECS..com.hikari.app.data.ServerTimeDefaults.MAX_SECS

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Live summary banner
        Row(
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Brush.horizontalGradient(listOf(Color(0xFF0E1626), accent.copy(alpha = 0.22f))))
                .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("SERVER TIME & PLAYBACK WAIT", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = accent, letterSpacing = 1.sp)
                Text(
                    "Priority: Per-extension > All extensions > Default",
                    fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = Color.White,
                )
                Text(
                    "All: ${if (masterOn) "${allSecs}s" else "Auto"} · MPV: ${mpvSecs}s · Custom: ${overrides.size}",
                    fontSize = 10.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                "${mpvSecs}s",
                fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.Black,
                modifier = Modifier.background(accent, RoundedCornerShape(50)).padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }

        // Dedicated MPV start timeout card (default 16s)
        StudioCard("MPV Playback Start Wait", "How long MPV waits before reporting a slow/dead server · default 16s") {
            StudioCommitSliderRow(
                label = "MPV start wait",
                value = mpvSecs.toFloat(),
                range = com.hikari.app.data.ServerTimeDefaults.MPV_START_MIN_SECS.toFloat()..com.hikari.app.data.ServerTimeDefaults.MPV_START_MAX_SECS.toFloat(),
                steps = com.hikari.app.data.ServerTimeDefaults.MPV_START_MAX_SECS - com.hikari.app.data.ServerTimeDefaults.MPV_START_MIN_SECS - 1,
                valueText = { "${it.roundToInt()}s" },
            ) { v ->
                scope.launch { runCatching { app.store.setMpvStartTimeout(v.roundToInt()) } }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(-5, -1, 1, 5).forEach { delta ->
                    OutlinedButton(
                        onClick = { scope.launch { runCatching { app.store.setMpvStartTimeout(mpvSecs + delta) } } },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.weight(1f).height(34.dp),
                    ) {
                        Text(if (delta > 0) "+${delta}s" else "${delta}s", fontSize = 11.sp, maxLines = 1)
                    }
                }
                TextButton(
                    onClick = {
                        scope.launch {
                            runCatching { app.store.setMpvStartTimeout(com.hikari.app.data.ServerTimeDefaults.MPV_START_DEFAULT_SECS) }
                        }
                    },
                    modifier = Modifier.height(34.dp),
                ) { Text("16s", fontSize = 11.sp) }
            }
            Text(
                "Per-extension overrides below also override this wait for that extension. If a server stalls or fails, full MPV diagnostics & demux logs are dumped to app.log.",
                fontSize = 10.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        // Global + per-extension controls (reuses the upgraded card synced with Settings)
        ServerTimeoutStudioCard(app)
    }
}

@Composable
private fun ServerTimeoutStudioCard(app: HikariApp) {
    val scope = rememberCoroutineScope()
    val accent = MaterialTheme.colorScheme.primary
    val allSecs by remember { app.store.serverTimeoutAllFlow() }.collectAsState(initial = 0)
    val overrides by remember { app.store.serverTimeoutsFlow() }.collectAsState(initial = emptyMap())
    val installed by app.providers.providers.collectAsState()
    val installedEnabled = installed.filter { it.config.enabled }
    var query by remember { mutableStateOf("") }
    val filteredEnabled = remember(installedEnabled, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) installedEnabled
        else installedEnabled.filter {
            it.config.name.lowercase().contains(q) ||
                it.config.id.lowercase().contains(q) ||
                it.config.type.groupLabel.lowercase().contains(q)
        }
    }
    val enginesHere = remember(filteredEnabled) {
        filteredEnabled.map { it.config.type }.distinct().sortedBy { it.groupLabel }
    }
    var openEngines by remember { mutableStateOf(setOf<String>()) }
    val minS = com.hikari.app.data.ServerTimeDefaults.MIN_SECS
    val maxS = com.hikari.app.data.ServerTimeDefaults.MAX_SECS
    val masterOn = allSecs in minS..maxS

    StudioCard("Server Time (All & Per-Extension)", "Synced with Settings · applies to scraping, meta, episodes & playback start (5–180s)") {
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                .background(Brush.horizontalGradient(listOf(Color(0xFF101624), accent.copy(alpha = 0.18f))))
                .border(1.dp, accent.copy(alpha = 0.25f), RoundedCornerShape(12.dp)).padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text("SERVER WAIT", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = accent, letterSpacing = 1.sp)
                Text(
                    if (masterOn) "All non-custom extensions wait up to ${allSecs}s"
                    else "Default built-in wait (${overrides.size} custom)",
                    fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = Color.White,
                )
            }
            Text(
                if (masterOn) "${allSecs}s" else "AUTO",
                fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.Black,
                modifier = Modifier.background(accent, RoundedCornerShape(50)).padding(horizontal = 8.dp, vertical = 3.dp),
            )
        }

        StudioToggleRow(
            "Same time limit for all extensions",
            if (masterOn) "Every extension without a custom override waits up to ${allSecs}s"
            else "Off — each extension uses its built-in default unless customized below",
            masterOn,
        ) { on -> scope.launch { runCatching { app.store.setServerTimeoutAll(if (on) 30 else 0) } } }

        if (masterOn) {
            StudioCommitSliderRow(
                label = "All extensions limit",
                value = allSecs.toFloat(),
                range = minS.toFloat()..maxS.toFloat(),
                steps = maxS - minS - 1,
                valueText = { "${it.roundToInt()}s" },
            ) { v ->
                scope.launch { runCatching { app.store.setServerTimeoutAll(v.roundToInt().coerceIn(minS, maxS)) } }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(-10, -5, 5, 10).forEach { delta ->
                    OutlinedButton(
                        onClick = { scope.launch { runCatching { app.store.setServerTimeoutAll((allSecs + delta).coerceIn(minS, maxS)) } } },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.weight(1f).height(34.dp),
                    ) {
                        Text(if (delta > 0) "+${delta}s" else "${delta}s", fontSize = 11.sp, maxLines = 1)
                    }
                }
            }
        }
        Text(
            "Per-extension overrides ALWAYS win over the All switch. Raise time for slow sites/mirrors (e.g. 51CG), or lower it to skip dead extensions faster.",
            fontSize = 10.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text("Search extensions (e.g. 51CG, Anime4i)") },
            singleLine = true,
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            modifier = Modifier.fillMaxWidth(),
        )

        if (filteredEnabled.isEmpty()) {
            Text(
                if (installedEnabled.isEmpty()) "No extensions installed yet." else "No extension matches \"$query\".",
                fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        enginesHere.forEach { type ->
            val exts = filteredEnabled.filter { it.config.type == type }
                .sortedBy { it.config.name.ifBlank { it.config.id }.lowercase() }
            val custom = exts.count { it.config.id in overrides }
            val open = query.isNotBlank() || type.name in openEngines
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(type.groupLabel, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = accent)
                    Text(
                        "${exts.size} extensions" + if (custom > 0) " · $custom custom" else "",
                        fontSize = 10.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TextButton(onClick = {
                    openEngines = if (open) openEngines - type.name else openEngines + type.name
                }) { Text(if (open) "Hide" else "Show", fontSize = 11.5.sp) }
            }
            if (open) {
                exts.forEach { holder ->
                    val id = holder.config.id
                    val label = holder.config.name.ifBlank { id }
                    val current = overrides[id]
                    val shown = current ?: if (masterOn) allSecs else 20
                    Column(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.35f))
                            .padding(horizontal = 9.dp, vertical = 6.dp),
                    ) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                label,
                                fontSize = 11.5.sp, fontWeight = FontWeight.Medium,
                                modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis,
                            )
                            if (current != null) {
                                TextButton(onClick = {
                                    scope.launch { runCatching { app.store.setServerTimeout(id, null) } }
                                }) { Text("Reset", fontSize = 11.sp) }
                            } else {
                                Text(
                                    if (masterOn) "all: ${allSecs}s" else "default",
                                    fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(end = 6.dp),
                                )
                            }
                        }
                        StudioCommitSliderRow(
                            label = "Time limit",
                            value = shown.toFloat(),
                            range = minS.toFloat()..maxS.toFloat(),
                            steps = maxS - minS - 1,
                            valueText = { "${it.roundToInt()}s" },
                        ) { v ->
                            scope.launch { runCatching { app.store.setServerTimeout(id, v.roundToInt().coerceIn(minS, maxS)) } }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(-5, -1, 1, 5).forEach { delta ->
                                OutlinedButton(
                                    onClick = {
                                        val next = (shown + delta).coerceIn(minS, maxS)
                                        scope.launch { runCatching { app.store.setServerTimeout(id, next) } }
                                    },
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                    modifier = Modifier.weight(1f).height(30.dp),
                                ) {
                                    Text(if (delta > 0) "+${delta}s" else "${delta}s", fontSize = 10.5.sp, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaybackStartStudioCard(app: HikariApp) {
    val scope = rememberCoroutineScope()
    val accent = MaterialTheme.colorScheme.primary
    val waitServers by remember { app.store.playWaitServersFlow() }.collectAsState(initial = false)
    val minServers by remember { app.store.playMinServersFlow() }.collectAsState(initial = 2)
    val askServer by remember { app.store.askServerOnPlayFlow() }.collectAsState(initial = false)
    val failoverAsk by remember { app.store.failoverAskOnFailureFlow() }.collectAsState(initial = true)
    val scopeAsk by remember { app.store.playScopeAskFlow() }.collectAsState(initial = false)

    val mode = when {
        askServer -> "list"
        waitServers -> "wait"
        else -> "first"
    }

    fun choose(next: String) {
        scope.launch {
            runCatching {
                when (next) {
                    "list" -> app.store.setAskServerOnPlay(true)
                    "wait" -> {
                        app.store.setAskServerOnPlay(false)
                        app.store.setPlayWaitServers(true)
                    }
                    else -> {
                        app.store.setAskServerOnPlay(false)
                        app.store.setPlayWaitServers(false)
                    }
                }
            }
        }
    }

    StudioCard("Playback Start", "Synced live with Settings → Playback start") {
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                Triple("first", "Play first", "Instant — falls back if dead"),
                Triple("wait", "Wait for servers", "Wait for $minServers servers, or when all finish"),
                Triple("list", "Server list", "Always open the list"), 
            ).forEach { (key, title, sub) ->
                val sel = mode == key
                PreviewOptionCard(
                    title = title,
                    subtitle = sub,
                    selected = sel,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    preview = { PlaybackStartMiniPreview(key, accent, sel) },
                ) { choose(key) }
            }
        }

        if (mode == "wait") {
            StudioCommitSliderRow(
                label = "Servers to wait for",
                value = minServers.toFloat(),
                range = 1f..5f,
                steps = 3,
                valueText = { "${it.roundToInt()}" },
            ) { v ->
                scope.launch { runCatching { app.store.setPlayMinServers(v.roundToInt().coerceIn(1, 5)) } }
            }
            Text("Fewer found? Playback starts anyway.", fontSize = 10.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        if (mode != "list") {
            StudioToggleRow(
                "Ask when my server fails",
                if (failoverAsk) "Offer the next one instead of switching automatically"
                else "Switch to the next server automatically",
                failoverAsk,
            ) { on -> scope.launch { runCatching { app.store.setFailoverAskOnFailure(on) } } }
        }

        StudioToggleRow(
            "Ask where to play",
            if (scopeAsk) "On — Play asks: this extension or my selected servers"
            else "Off — Play uses your server-search choices directly",
            scopeAsk,
        ) { on -> scope.launch { runCatching { app.store.setPlayScopeAsk(on) } } }
    }
}

@Composable
private fun PlaybackStartMiniPreview(modeKey: String, accent: Color, selected: Boolean) {
    val hi = if (selected) accent else Color.White.copy(alpha = 0.55f)
    Box(
        Modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF0B0F17))
            .border(1.dp, hi.copy(alpha = 0.35f), RoundedCornerShape(8.dp)).padding(5.dp),
    ) {
        when (modeKey) {
            "first" -> {
                Box(
                    Modifier.align(Alignment.CenterStart).size(18.dp).clip(CircleShape).background(hi),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Filled.PlayArrow, null, tint = Color.Black, modifier = Modifier.size(11.dp)) }
                Row(
                    Modifier.align(Alignment.CenterEnd).width(38.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    repeat(3) { i -> Box(Modifier.weight(1f).height(if (i == 0) 15.dp else 9.dp).clip(RoundedCornerShape(2.dp)).background(hi.copy(alpha = if (i == 0) 0.85f else 0.3f))) }
                }
            }
            "wait" -> {
                Row(Modifier.align(Alignment.Center), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    repeat(3) { i -> Box(Modifier.size(if (i == 0) 12.dp else 8.dp).clip(CircleShape).background(hi.copy(alpha = if (i == 0) 0.85f else 0.35f))) }
                    Text("2+", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = hi)
                }
            }
            else -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                repeat(3) { i ->
                    Row(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(2.dp)).background(hi.copy(alpha = if (i == 0) 0.30f else 0.14f)), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.padding(start = 4.dp).width(if (i == 0) 24.dp else 16.dp).height(3.dp).clip(RoundedCornerShape(2.dp)).background(hi))
                    }
                }
            }
        }
    }
}

@Composable
private fun RecommendationsStudioCard(app: HikariApp) {
    val scope = rememberCoroutineScope()
    val accent = MaterialTheme.colorScheme.primary
    val source by remember { app.store.cs3RecommendationsSourceFlow() }.collectAsState(initial = "both")

    StudioCard("Recommendations Source", "Extension titles on the detail page · synced live with Settings → Customize") {
        Box(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                .background(Brush.horizontalGradient(listOf(Color(0xFF101624), accent.copy(alpha = 0.18f))))
                .border(1.dp, accent.copy(alpha = 0.25f), RoundedCornerShape(12.dp)).padding(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f)) {
                    Text("DETAIL PAGE ROWS", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = accent, letterSpacing = 1.sp)
                    Text(
                        when (source) {
                            "tmdb" -> "TMDB Related + Similar"
                            "plugin" -> "The extension's own recommendations"
                            else -> "TMDB Related + Similar + plugin Recommended"
                        },
                        fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = Color.White,
                    )
                }
                Text(
                    when (source) { "tmdb" -> "TMDB"; "plugin" -> "PLUGIN"; else -> "BOTH" },
                    fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.Black,
                    modifier = Modifier.background(accent, RoundedCornerShape(50)).padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
        }
        StudioRadioCard(
            title = "Original plugin (default)",
            subtitle = "Show the recommendations the extension itself returns, from the same extension only. TMDB is used only when the extension has none.",
            selected = source == "plugin",
            preview = {
                Box(Modifier.size(34.dp, 26.dp).clip(RoundedCornerShape(6.dp)).background(Color(0xFF121A2A)).border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(6.dp))) {
                    Row(Modifier.align(Alignment.Center), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        repeat(3) { Box(Modifier.size(6.dp, 9.dp).clip(RoundedCornerShape(1.dp)).background(accent.copy(alpha = 0.75f))) }
                    }
                }
            },
        ) { scope.launch { runCatching { app.store.setCs3RecommendationsSource("plugin") } } }
        StudioRadioCard(
            title = "TMDB",
            subtitle = "Always show TMDB's Related and Similar lists.",
            selected = source == "tmdb",
            preview = {
                Box(Modifier.size(34.dp, 26.dp).clip(RoundedCornerShape(6.dp)).background(Color(0xFF121A2A)).border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(6.dp))) {
                    Column(Modifier.align(Alignment.Center), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Box(Modifier.width(18.dp).height(3.dp).clip(RoundedCornerShape(2.dp)).background(accent))
                        Box(Modifier.width(12.dp).height(3.dp).clip(RoundedCornerShape(2.dp)).background(accent.copy(alpha = 0.45f)))
                    }
                }
            },
        ) { scope.launch { runCatching { app.store.setCs3RecommendationsSource("tmdb") } } }
        StudioRadioCard(
            title = "TMDB + plugin",
            subtitle = "Show TMDB's Related and Similar plus a Recommended row with the plugin's own list.",
            selected = source == "both",
            preview = {
                Box(Modifier.size(34.dp, 26.dp).clip(RoundedCornerShape(6.dp)).background(Color(0xFF121A2A)).border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(6.dp))) {
                    Column(Modifier.align(Alignment.Center), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Box(Modifier.width(20.dp).height(3.dp).clip(RoundedCornerShape(2.dp)).background(accent))
                        Box(Modifier.width(16.dp).height(3.dp).clip(RoundedCornerShape(2.dp)).background(accent.copy(alpha = 0.65f)))
                        Box(Modifier.width(12.dp).height(3.dp).clip(RoundedCornerShape(2.dp)).background(accent.copy(alpha = 0.35f)))
                    }
                }
            },
        ) { scope.launch { runCatching { app.store.setCs3RecommendationsSource("both") } } }
    }
}

@Composable
private fun RatingUiPresetPreview(
    preset: RatingUiPreset,
    accent: Color,
    selected: Boolean,
) {
    val imdb = Color(0xFFF5C518)
    val rt = Color(0xFFFA320A)
    val tmdb = Color(0xFF01B4E4)
    val meta = Color(0xFF66CC33)
    val borderColor = if (selected) accent.copy(alpha = 0.52f) else Color.White.copy(alpha = 0.14f)

    Box(
        Modifier
            .fillMaxWidth()
            .height(64.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF0C1016))
            .border(1.dp, borderColor, RoundedCornerShape(8.dp))
            .padding(horizontal = 6.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        when (preset) {
            RatingUiPreset.CLASSIC_PILLS -> {
                Column(
                    Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("IMDb 6.9" to imdb, "RT 39%" to rt).forEach { (txt, c) ->
                            Box(
                                Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(c.copy(alpha = 0.16f))
                                    .border(1.dp, c.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 5.dp, vertical = 2.dp),
                            ) {
                                Text(txt, color = c, fontSize = 7.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("M 38" to meta, "TMDB 6.8" to tmdb).forEach { (txt, c) ->
                            Box(
                                Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(c.copy(alpha = 0.16f))
                                    .border(1.dp, c.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 5.dp, vertical = 2.dp),
                            ) {
                                Text(txt, color = c, fontSize = 7.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }
                    }
                }
            }
            RatingUiPreset.STAT_TILES -> {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    listOf(
                        Triple("IMDb", "6.9", imdb),
                        Triple("RT", "39%", rt),
                        Triple("M", "38", meta),
                        Triple("TMDB", "6.8", tmdb),
                    ).forEach { (lbl, valTxt, c) ->
                        Column(
                            Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(6.dp))
                                .background(c.copy(alpha = 0.16f))
                                .padding(vertical = 5.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(1.dp),
                        ) {
                            Text(lbl, color = c.copy(alpha = 0.85f), fontSize = 6.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            Text(valTxt, color = c, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                        }
                    }
                }
            }
            RatingUiPreset.UNIFIED_BAR -> {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(10.dp))
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    listOf(
                        Triple("IMDb", "6.9", imdb),
                        Triple("RT", "39%", rt),
                        Triple("M", "38", meta),
                        Triple("TMDB", "6.8", tmdb),
                    ).forEachIndexed { idx, (lbl, valTxt, c) ->
                        if (idx > 0) {
                            Box(Modifier.width(1.dp).height(20.dp).background(Color.White.copy(alpha = 0.18f)))
                        }
                        Column(
                            Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(1.dp),
                        ) {
                            Text(lbl, color = c.copy(alpha = 0.8f), fontSize = 5.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            Text(valTxt, color = c, fontSize = 8.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            }
            RatingUiPreset.CIRCULAR_RINGS -> {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    listOf(
                        Triple("6.9", 0.69f, imdb) to "IMDb",
                        Triple("39%", 0.39f, rt) to "RT",
                        Triple("6.8", 0.68f, tmdb) to "TMDB",
                    ).forEach { (data, lbl) ->
                        val (txt, frac, c) = data
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Box(Modifier.size(28.dp), contentAlignment = Alignment.Center) {
                                androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                                    val sw = 2.6.dp.toPx()
                                    val inset = sw / 2f
                                    val sz = androidx.compose.ui.geometry.Size(size.width - sw, size.height - sw)
                                    val tl = androidx.compose.ui.geometry.Offset(inset, inset)
                                    drawArc(
                                        color = c.copy(alpha = 0.22f),
                                        startAngle = 0f,
                                        sweepAngle = 360f,
                                        useCenter = false,
                                        topLeft = tl,
                                        size = sz,
                                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = sw),
                                    )
                                    drawArc(
                                        color = c,
                                        startAngle = -90f,
                                        sweepAngle = 360f * frac,
                                        useCenter = false,
                                        topLeft = tl,
                                        size = sz,
                                        style = androidx.compose.ui.graphics.drawscope.Stroke(
                                            width = sw,
                                            cap = androidx.compose.ui.graphics.StrokeCap.Round,
                                        ),
                                    )
                                }
                                Text(txt, color = Color.White, fontSize = 6.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                            Text(lbl, color = c, fontSize = 5.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            }
            RatingUiPreset.EDITORIAL_SPLIT -> {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.Bottom,
                ) {
                    listOf(
                        Triple("6.9", "IMDb", imdb),
                        Triple("39%", "RT", rt),
                        Triple("6.8", "TMDB", tmdb),
                    ).forEach { (valTxt, lbl, c) ->
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(valTxt, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Black, maxLines = 1)
                            Column(Modifier.padding(bottom = 2.dp), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Box(Modifier.size(3.5.dp).clip(CircleShape).background(c))
                                Text(lbl, color = c, fontSize = 5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }
                    }
                }
            }
            RatingUiPreset.STACKED_METERS -> {
                Column(
                    Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    listOf(
                        listOf(Triple("IMDb", 0.69f, imdb), Triple("RT", 0.39f, rt)),
                        listOf(Triple("M", 0.38f, meta), Triple("TMDB", 0.68f, tmdb)),
                    ).forEach { rowItems ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            rowItems.forEach { (lbl, frac, c) ->
                                Column(
                                    Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color.White.copy(alpha = 0.06f))
                                        .padding(horizontal = 4.dp, vertical = 3.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(lbl, color = c, fontSize = 5.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                    Box(
                                        Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)).background(c.copy(alpha = 0.2f)),
                                    ) {
                                        Box(
                                            Modifier.fillMaxWidth(frac).fillMaxHeight().clip(RoundedCornerShape(2.dp)).background(c),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SeasonUiPresetPreview(
    preset: SeasonUiPreset,
    accent: Color,
    selected: Boolean,
) {
    val borderColor = if (selected) accent.copy(alpha = 0.56f) else Color.White.copy(alpha = 0.14f)
    val ink = if (selected) accent else Color.White.copy(alpha = 0.85f)
    val dim = Color.White.copy(alpha = 0.22f)

    Box(
        Modifier
            .fillMaxWidth()
            .height(64.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF0C1016))
            .border(1.dp, borderColor, RoundedCornerShape(8.dp))
            .padding(horizontal = 6.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        when (preset) {
            SeasonUiPreset.POSTER_CARDS -> {
                Row(
                    Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    listOf("S1" to false, "S2" to true, "SP" to false).forEach { (lbl, act) ->
                        Column(
                            Modifier.weight(1f).fillMaxHeight(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(if (act) accent.copy(alpha = 0.32f) else Color.White.copy(alpha = 0.08f))
                                    .border(if (act) 1.5.dp else 0.7.dp, if (act) accent else dim, RoundedCornerShape(4.dp)),
                            ) {
                                Text(
                                    lbl,
                                    color = if (act) Color.White else Color.White.copy(alpha = 0.5f),
                                    fontSize = 6.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.align(Alignment.Center),
                                )
                            }
                            Text(
                                if (lbl == "SP") "Spec" else lbl,
                                color = if (act) ink else Color.White.copy(alpha = 0.5f),
                                fontSize = 5.5.sp,
                                fontWeight = if (act) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
            SeasonUiPreset.COMPACT_CHIPS -> {
                Column(
                    Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("S1 · 26" to false, "S2 · 24" to true).forEach { (txt, act) ->
                            Box(
                                Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (act) accent else Color.White.copy(alpha = 0.1f))
                                    .padding(horizontal = 7.dp, vertical = 3.dp),
                            ) {
                                Text(
                                    txt,
                                    color = if (act) Color(0xFF0A0E14) else Color.White.copy(alpha = 0.78f),
                                    fontSize = 7.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color.White.copy(alpha = 0.08f))
                            .padding(horizontal = 7.dp, vertical = 2.5.dp),
                    ) {
                        Text("Specials · 12", color = Color.White.copy(alpha = 0.65f), fontSize = 6.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                }
            }
            SeasonUiPreset.BANNER_CARDS -> {
                Row(
                    Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    listOf(Triple("01", "Season 1", false), Triple("02", "Season 2", true)).forEach { (num, lbl, act) ->
                        Box(
                            Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(7.dp))
                                .background(
                                    Brush.linearGradient(
                                        if (act) listOf(accent.copy(alpha = 0.42f), Color(0xFF141B26))
                                        else listOf(Color.White.copy(alpha = 0.1f), Color(0xFF10151E)),
                                    ),
                                )
                                .border(1.dp, if (act) accent else dim, RoundedCornerShape(7.dp))
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                        ) {
                            Text(
                                num,
                                color = if (act) accent.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.16f),
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Black,
                                modifier = Modifier.align(Alignment.TopEnd),
                            )
                            Column(Modifier.align(Alignment.BottomStart)) {
                                Text(lbl, color = Color.White, fontSize = 7.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                Text("26 eps", color = Color.White.copy(alpha = 0.65f), fontSize = 5.5.sp, maxLines = 1)
                            }
                        }
                    }
                }
            }
            SeasonUiPreset.SEGMENTED_TABS -> {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.Bottom) {
                    Row(
                        Modifier.fillMaxWidth().padding(bottom = 5.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        listOf("S1" to false, "S2" to true, "S3" to false, "SP" to false).forEach { (lbl, act) ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    lbl,
                                    color = if (act) Color.White else Color.White.copy(alpha = 0.48f),
                                    fontSize = 8.sp,
                                    fontWeight = if (act) FontWeight.ExtraBold else FontWeight.Medium,
                                    maxLines = 1,
                                )
                                Box(
                                    Modifier
                                        .width(20.dp)
                                        .height(2.5.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(if (act) accent else Color.Transparent),
                                )
                            }
                        }
                    }
                    Box(Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.16f)))
                }
            }
            SeasonUiPreset.NUMBER_RAIL -> {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    listOf(
                        Triple("01", "26", false),
                        Triple("02", "24", true),
                        Triple("03", "18", false),
                        Triple("SP", "12", false),
                    ).forEach { (num, cnt, act) ->
                        Column(
                            Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (act) accent else Color.White.copy(alpha = 0.09f))
                                .border(0.8.dp, if (act) accent else dim, RoundedCornerShape(6.dp))
                                .padding(vertical = 5.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(1.dp),
                        ) {
                            Text(
                                num,
                                color = if (act) Color(0xFF0A0E14) else Color.White,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                            )
                            Text(
                                cnt,
                                color = if (act) Color(0xFF0A0E14).copy(alpha = 0.72f) else Color.White.copy(alpha = 0.55f),
                                fontSize = 5.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
            SeasonUiPreset.DROPDOWN_BAR -> {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White.copy(alpha = 0.09f))
                        .border(1.dp, borderColor, RoundedCornerShape(10.dp))
                        .padding(horizontal = 7.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        Modifier
                            .size(width = 18.dp, height = 24.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(accent.copy(alpha = 0.35f)),
                    )
                    Column(Modifier.weight(1f)) {
                        Text("Season 2", color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        Text("24 episodes", color = Color.White.copy(alpha = 0.6f), fontSize = 5.5.sp, maxLines = 1)
                    }
                    Text("▾", color = ink, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Extension Translator (ML Kit Offline + Batched Google — independent of Manga)
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun ExtensionTranslatorSection() {
    val context = LocalContext.current
    val app = context.applicationContext as? HikariApp
    val scope = rememberCoroutineScope()
    val accent = MaterialTheme.colorScheme.primary

    val mode by com.hikari.app.data.Translator.modeFlow.collectAsState()
    val defaultTarget by com.hikari.app.data.Translator.defaultTargetFlow.collectAsState()
    val enabledIds by com.hikari.app.data.Translator.enabledIdsFlow.collectAsState()
    val rules by com.hikari.app.data.Translator.rulesFlow.collectAsState()
    val modelRev by com.hikari.app.data.Translator.modelRev.collectAsState()

    val allProviders = remember(app) {
        app?.providers?.providers?.value.orEmpty()
            .filter { !com.hikari.app.data.Translator.isMangaProvider(it.config.id) }
            .sortedBy { it.config.name.lowercase() }
    }
    var models by remember { mutableStateOf<List<com.hikari.app.data.OfflineLangModelInfo>>(emptyList()) }
    var modelsLoading by remember { mutableStateOf(true) }
    var statusMsg by remember { mutableStateOf<String?>(null) }

    var showDefaultTargetPicker by remember { mutableStateOf(false) }
    var showAddExtPicker by remember { mutableStateOf(false) }
    var editSrcPid by remember { mutableStateOf<String?>(null) }
    var editTgtPid by remember { mutableStateOf<String?>(null) }
    var extQuery by remember { mutableStateOf("") }

    LaunchedEffect(modelRev) {
        modelsLoading = true
        models = runCatching { com.hikari.app.data.Translator.listOfflineModels() }.getOrDefault(emptyList())
        modelsLoading = false
    }

    val activeRuleIds = remember(enabledIds, rules) {
        (enabledIds + rules.keys)
            .filterNot { com.hikari.app.data.Translator.isMangaProvider(it) }
            .sortedBy { pid -> allProviders.firstOrNull { it.config.id == pid }?.config?.name?.lowercase() ?: pid }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionCard(
            "Translation Engine Mode",
            "Video/anime/series extensions only — Manga & Novel translation stays 100% independent",
        ) {
            com.hikari.app.data.TranslateMode.entries.forEach { m ->
                StudioRadioCard(
                    title = m.label,
                    subtitle = m.subtitle,
                    selected = mode == m,
                ) {
                    scope.launch { com.hikari.app.data.Translator.setMode(m) }
                }
            }
            Spacer(Modifier.height(4.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = {
                        com.hikari.app.data.Translator.closeMlKit()
                        statusMsg = "Released active ML Kit native memory"
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Release ML Kit RAM", maxLines = 1, fontSize = 12.sp)
                }
            }
            statusMsg?.let { msg ->
                Text(msg, fontSize = 11.5.sp, color = accent)
            }
        }

        SectionCard(
            "Default Target Language",
            "Used whenever you tap Translate on an extension in Home (unless overridden below)",
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                    .clickable { showDefaultTargetPicker = true }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Always translate extensions to", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        com.hikari.app.data.Translator.langLabel(defaultTarget) + " ($defaultTarget)",
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Text("Change", color = accent, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        SectionCard(
            "Per-Extension Rules (${activeRuleIds.size})",
            "Choose which language each extension translates FROM → TO. Updates Home, Catalog, Search & Detail instantly.",
        ) {
            OutlinedButton(
                onClick = { extQuery = ""; showAddExtPicker = true },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("+ Add extension rule")
            }
            if (activeRuleIds.isEmpty()) {
                Text(
                    "No extensions enabled yet. Tap Translate on Home or add a rule above.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                activeRuleIds.forEach { pid ->
                    val pName = allProviders.firstOrNull { it.config.id == pid }?.config?.name ?: pid
                    val isOn = pid in enabledIds
                    val rule = rules[pid] ?: com.hikari.app.data.ExtensionTranslateRule()
                    val srcLbl = com.hikari.app.data.Translator.langLabel(rule.sourceLang)
                    val tgtLbl = if (rule.targetLang.isBlank()) {
                        "Default (${com.hikari.app.data.Translator.langLabel(defaultTarget)})"
                    } else {
                        com.hikari.app.data.Translator.langLabel(rule.targetLang)
                    }
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.18f), RoundedCornerShape(12.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(pName, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp, maxLines = 1)
                                Text("$srcLbl → $tgtLbl", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            androidx.compose.material3.Switch(
                                checked = isOn,
                                onCheckedChange = { on ->
                                    scope.launch { com.hikari.app.data.Translator.enable(pid, on) }
                                },
                            )
                        }
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OutlinedButton(
                                onClick = { editSrcPid = pid },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                            ) {
                                Text("From: $srcLbl", fontSize = 11.sp, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { editTgtPid = pid },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                            ) {
                                Text("To: $tgtLbl", fontSize = 11.sp, maxLines = 1)
                            }
                            androidx.compose.material3.IconButton(
                                onClick = { scope.launch { com.hikari.app.data.Translator.removeRule(pid) } },
                            ) {
                                Icon(Icons.Filled.Delete, contentDescription = "Remove rule", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }

        SectionCard(
            "Offline ML Kit Language Packs",
            "Optional (~30 MB each). Shared with Manga Reader on disk (no double download). Max 1 model open at a time, auto-closes after 30s idle.",
        ) {
            if (modelsLoading && models.isEmpty()) {
                Text("Loading offline language packs…", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                models.forEach { m ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(m.label, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            Text(
                                when {
                                    m.downloading -> "Downloading…"
                                    m.downloaded -> "Offline ready (${m.code})"
                                    else -> "Not downloaded (${m.code})"
                                },
                                fontSize = 11.sp,
                                color = if (m.downloaded) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (m.downloaded) {
                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        val r = com.hikari.app.data.Translator.deleteOfflineModel(m.code)
                                        statusMsg = if (r.isSuccess) "Deleted ${m.label} pack" else "Delete failed: ${r.exceptionOrNull()?.message}"
                                    }
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            ) {
                                Text("Delete", fontSize = 11.sp)
                            }
                        } else {
                            OutlinedButton(
                                enabled = !m.downloading,
                                onClick = {
                                    scope.launch {
                                        statusMsg = "Downloading ${m.label}…"
                                        val r = com.hikari.app.data.Translator.downloadOfflineModel(m.code)
                                        statusMsg = if (r.isSuccess) "${m.label} pack ready offline" else "Download failed: ${r.exceptionOrNull()?.message}"
                                    }
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            ) {
                                Text(if (m.downloading) "Wait…" else "Download", fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDefaultTargetPicker) {
        androidx.compose.material3.AlertDialog(
            shape = if (com.hikari.app.ui.theme.isExpressiveUi()) androidx.compose.foundation.shape.RoundedCornerShape(28.dp) else androidx.compose.material3.AlertDialogDefaults.shape,
            containerColor = if (com.hikari.app.ui.theme.isExpressiveUi()) androidx.compose.material3.MaterialTheme.colorScheme.surfaceContainerLow else androidx.compose.material3.AlertDialogDefaults.containerColor,
            onDismissRequest = { showDefaultTargetPicker = false },
            title = { Text("Default target language") },
            text = {
                androidx.compose.foundation.lazy.LazyColumn(Modifier.height(340.dp)) {
                    items(com.hikari.app.data.Translator.LANGUAGES) { (code, label) ->
                        val sel = defaultTarget.equals(code, true)
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable {
                                    showDefaultTargetPicker = false
                                    scope.launch { com.hikari.app.data.Translator.setDefaultTargetLang(code) }
                                }
                                .padding(vertical = 10.dp, horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("$label ($code)", modifier = Modifier.weight(1f), fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal)
                            if (sel) Icon(Icons.Filled.Check, contentDescription = null, tint = accent)
                        }
                    }
                }
            },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = { showDefaultTargetPicker = false }) { Text("Close") }
            },
        )
    }

    if (showAddExtPicker) {
        val filtered = allProviders.filter {
            extQuery.isBlank() || it.config.name.contains(extQuery, ignoreCase = true)
        }
        androidx.compose.material3.AlertDialog(
            shape = if (com.hikari.app.ui.theme.isExpressiveUi()) androidx.compose.foundation.shape.RoundedCornerShape(28.dp) else androidx.compose.material3.AlertDialogDefaults.shape,
            containerColor = if (com.hikari.app.ui.theme.isExpressiveUi()) androidx.compose.material3.MaterialTheme.colorScheme.surfaceContainerLow else androidx.compose.material3.AlertDialogDefaults.containerColor,
            onDismissRequest = { showAddExtPicker = false },
            title = { Text("Pick extension (non-manga)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = extQuery,
                        onValueChange = { extQuery = it },
                        placeholder = { Text("Search extensions…") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    androidx.compose.foundation.lazy.LazyColumn(Modifier.height(280.dp)) {
                        items(filtered, key = { it.config.id }) { p ->
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        showAddExtPicker = false
                                        val cur = com.hikari.app.data.Translator.ruleFor(p.config.id)
                                        scope.launch {
                                            com.hikari.app.data.Translator.setRule(p.config.id, cur.sourceLang, cur.targetLang, enabledOn = true)
                                        }
                                    }
                                    .padding(vertical = 10.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(p.config.name, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                    Text(p.config.type.groupLabel, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (p.config.id in enabledIds) Icon(Icons.Filled.Check, contentDescription = null, tint = accent)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = { showAddExtPicker = false }) { Text("Close") }
            },
        )
    }

    editSrcPid?.let { pid ->
        val cur = com.hikari.app.data.Translator.ruleFor(pid)
        androidx.compose.material3.AlertDialog(
            shape = if (com.hikari.app.ui.theme.isExpressiveUi()) androidx.compose.foundation.shape.RoundedCornerShape(28.dp) else androidx.compose.material3.AlertDialogDefaults.shape,
            containerColor = if (com.hikari.app.ui.theme.isExpressiveUi()) androidx.compose.material3.MaterialTheme.colorScheme.surfaceContainerLow else androidx.compose.material3.AlertDialogDefaults.containerColor,
            onDismissRequest = { editSrcPid = null },
            title = { Text("Translate from") },
            text = {
                androidx.compose.foundation.lazy.LazyColumn(Modifier.height(340.dp)) {
                    items(com.hikari.app.data.Translator.SOURCE_LANGUAGE_OPTIONS) { (code, label) ->
                        val sel = cur.sourceLang.equals(code, true)
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable {
                                    editSrcPid = null
                                    scope.launch {
                                        com.hikari.app.data.Translator.setRule(pid, code, cur.targetLang, enabledOn = true)
                                    }
                                }
                                .padding(vertical = 10.dp, horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("$label ($code)", modifier = Modifier.weight(1f), fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal)
                            if (sel) Icon(Icons.Filled.Check, contentDescription = null, tint = accent)
                        }
                    }
                }
            },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = { editSrcPid = null }) { Text("Close") }
            },
        )
    }

    editTgtPid?.let { pid ->
        val cur = com.hikari.app.data.Translator.ruleFor(pid)
        val options = listOf("" to "Follow default (${com.hikari.app.data.Translator.langLabel(defaultTarget)})") +
            com.hikari.app.data.Translator.LANGUAGES
        androidx.compose.material3.AlertDialog(
            shape = if (com.hikari.app.ui.theme.isExpressiveUi()) androidx.compose.foundation.shape.RoundedCornerShape(28.dp) else androidx.compose.material3.AlertDialogDefaults.shape,
            containerColor = if (com.hikari.app.ui.theme.isExpressiveUi()) androidx.compose.material3.MaterialTheme.colorScheme.surfaceContainerLow else androidx.compose.material3.AlertDialogDefaults.containerColor,
            onDismissRequest = { editTgtPid = null },
            title = { Text("Translate to") },
            text = {
                androidx.compose.foundation.lazy.LazyColumn(Modifier.height(340.dp)) {
                    items(options) { (code, label) ->
                        val sel = cur.targetLang.equals(code, true)
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable {
                                    editTgtPid = null
                                    scope.launch {
                                        com.hikari.app.data.Translator.setRule(pid, cur.sourceLang, code, enabledOn = true)
                                    }
                                }
                                .padding(vertical = 10.dp, horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(if (code.isBlank()) label else "$label ($code)", modifier = Modifier.weight(1f), fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal)
                            if (sel) Icon(Icons.Filled.Check, contentDescription = null, tint = accent)
                        }
                    }
                }
            },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = { editTgtPid = null }) { Text("Close") }
            },
        )
    }
}
