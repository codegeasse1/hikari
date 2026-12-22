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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Panorama
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import com.hikari.app.net.DohDns
import com.hikari.app.reader.ReaderBg
import com.hikari.app.reader.ReaderFit
import com.hikari.app.reader.ReaderMode
import com.hikari.app.reader.ReaderOrientation
import com.hikari.app.reader.ReaderSettings
import com.hikari.app.ui.HeaderPrefs
import com.hikari.app.ui.components.HeroStyles
import com.hikari.app.ui.navigation.LocalTaskbarInset
import com.hikari.app.ui.screens.DetailHeroStyles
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
    SERVER("server", "Server Pages", "7 UIs & orientation", Icons.Filled.Layers),
    MANGA("manga", "Manga UI", "Browse, catalog & detail", Icons.Filled.MenuBook),
    TELEGRAM("telegram", "Telegram UI", "6 channel & feed UIs", Icons.Filled.Send),
    MY_STUFF("mystuff", "My Stuff UI", "6 library & hub UIs", Icons.Filled.Favorite),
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
    "server", "servers" -> StudioTab.SERVER
    "manga" -> StudioTab.MANGA
    "telegram", "tg" -> StudioTab.TELEGRAM
    "mystuff", "my_stuff", "library" -> StudioTab.MY_STUFF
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
    val bgColor = if (hubOn && cfg.oledPitchBlack) Color.Black else MaterialTheme.colorScheme.background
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
                    maxLines = 1,
                )
            }
            IconButton(onClick = {
                HikariCustomStore.resetAll()
                (context as? Activity)?.let {
                    applyRefreshRateHint(it, 0)
                    applyImmersiveFullscreen(it, false)
                }
                runCatching { DohDns.invalidate() }
                Toast.makeText(context, "All Studio Hub settings reset", Toast.LENGTH_SHORT).show()
            }) {
                Icon(Icons.Filled.Refresh, contentDescription = "Reset all")
            }
        }

        // Prominent Master ON / OFF Switch Card right at the top (AMOLED premium design)
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 4.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFF050507))
                .border(
                    width = 1.dp,
                    color = if (hubOn) Color.White.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.08f),
                    shape = RoundedCornerShape(18.dp),
                )
                .clickable {
                    val next = !hubOn
                    HikariCustomStore.setStudioHubEnabled(next)
                    (context as? Activity)?.let { act ->
                        applyRefreshRateHint(act, if (next) cfg.preferredRefreshHz else 0)
                        applyImmersiveFullscreen(act, if (next) cfg.immersiveFullscreen else false)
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
                    .background(if (hubOn) Color(0xFF141418) else Color(0xFF0E0E11))
                    .border(
                        1.dp,
                        if (hubOn) Color.White.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.08f),
                        RoundedCornerShape(12.dp),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Filled.Tune,
                    contentDescription = null,
                    tint = if (hubOn) Color.White else Color(0xFF71717A),
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    if (hubOn) "Studio Hub Enabled" else "Studio Hub Disabled",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (hubOn) Color.White else Color(0xFFA1A1AA),
                )
                Text(
                    if (hubOn) "Tap to temporarily revert to stock Hikari"
                    else "All saved settings are kept — toggle ON to re-apply",
                    fontSize = 11.sp,
                    color = Color(0xFF8E8E93),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            Switch(
                checked = hubOn,
                onCheckedChange = { next ->
                    HikariCustomStore.setStudioHubEnabled(next)
                    (context as? Activity)?.let { act ->
                        applyRefreshRateHint(act, if (next) cfg.preferredRefreshHz else 0)
                        applyImmersiveFullscreen(act, if (next) cfg.immersiveFullscreen else false)
                    }
                    runCatching { DohDns.invalidate() }
                },
                colors = androidx.compose.material3.SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = Color(0xFF27272A),
                    checkedBorderColor = Color.White.copy(alpha = 0.28f),
                    uncheckedThumbColor = Color(0xFF71717A),
                    uncheckedTrackColor = Color(0xFF111114),
                    uncheckedBorderColor = Color.White.copy(alpha = 0.12f),
                ),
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
                        .width(118.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            if (selected) accent.copy(alpha = 0.22f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        )
                        .border(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) accent else Color.White.copy(alpha = 0.09f),
                            shape = RoundedCornerShape(16.dp),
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
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                        color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        tab.subtitle,
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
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
                StudioTab.SERVER -> item { ServerPagesSection(cfg) }
                StudioTab.MANGA -> item { MangaUiSection(cfg) }
                StudioTab.TELEGRAM -> item { TelegramUiSection(cfg) }
                StudioTab.MY_STUFF -> item { MyStuffUiSection(cfg) }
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

    val allNative = listOf(
        DetailPageStyle.WIDE to DetailHeroStyles.WIDE,
        DetailPageStyle.SIDE to DetailHeroStyles.SIDE,
        DetailPageStyle.TALL to DetailHeroStyles.TALL,
        DetailPageStyle.POSTER to DetailHeroStyles.POSTER,
        DetailPageStyle.PLAIN to DetailHeroStyles.PLAIN,
    )

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        StudioCard("Details Header (All 5 Styles)", "Synced live with Settings → App Layout → Details header") {
            allNative.forEach { (studioStyle, nativeKey) ->
                val selected = cfg.detailStyle == studioStyle ||
                    (cfg.detailStyle == DetailPageStyle.MODERN && studioStyle == DetailPageStyle.WIDE) ||
                    (cfg.detailStyle == DetailPageStyle.CLASSIC && studioStyle == DetailPageStyle.POSTER)
                StudioRadioCard(
                    title = DetailHeroStyles.label(nativeKey),
                    subtitle = DetailHeroStyles.description(nativeKey),
                    selected = selected,
                    preview = { DetailHeaderNativeMiniPreview(nativeKey, accent, selected) },
                ) {
                    HikariCustomStore.update { it.copy(detailStyle = studioStyle) }
                    if (app != null) scope.launch { runCatching { app.store.setDetailHeroStyle(nativeKey) } }
                }
            }
        }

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
    var themeAccent by remember(cfg.playerCustomAccentHex) { mutableStateOf(cfg.playerCustomAccentHex) }
    val pAccent = remember(cfg.playerCustomAccentHex) { HikariCustomStore.parseHexColor(cfg.playerCustomAccentHex) }
    val swatches = listOf("#B98CFF", "#5AB8FF", "#22E1E8", "#F5C569", "#FF6B6B", "#7BE86B", "#FFFFFF")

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
        StudioToggleRow("Auto-sync subtitles", "Aligns external subtitles to dialogue audio automatically", cfg.playerAutoSubSync) { v -> HikariCustomStore.update { it.copy(playerAutoSubSync = v) } }
        StudioToggleRow("Vertical Edge Swipe", "Swipe edges for brightness & volume", cfg.playerEdgeSwipe) { v -> HikariCustomStore.update { it.copy(playerEdgeSwipe = v) } }
        StudioToggleRow("Hold to Boost Speed", "Press & hold video for fast playback", cfg.playerHoldBoostEnabled) { v -> HikariCustomStore.update { it.copy(playerHoldBoostEnabled = v) } }
        if (cfg.playerHoldBoostEnabled) {
            StudioSliderRow("Hold Boost Speed", "${"%.2f".format(cfg.playerHoldBoostSpeed)}x", cfg.playerHoldBoostSpeed, 1.25f..4.0f) { v ->
                HikariCustomStore.update { it.copy(playerHoldBoostSpeed = v) }
            }
        }
        StudioSliderRow("Double-Tap Seek Jump", "${cfg.playerDoubleTapJumpSec}s", cfg.playerDoubleTapJumpSec.toFloat(), 5f..30f) { v ->
            HikariCustomStore.update { it.copy(playerDoubleTapJumpSec = v.roundToInt()) }
        }
        StudioSliderRow("Intro Skip Jump", "${cfg.playerBurstJumpSec}s", cfg.playerBurstJumpSec.toFloat(), 30f..120f) { v ->
            HikariCustomStore.update { it.copy(playerBurstJumpSec = v.roundToInt()) }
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
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) accent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.55f))
            .border(if (selected) 1.5.dp else 1.dp, if (selected) accent else Color.White.copy(alpha = 0.1f), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        preview()
        Text(title, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
        if (subtitle.isNotBlank()) {
            Text(
                subtitle,
                fontSize = 10.sp,
                lineHeight = 12.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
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
private fun StudioCard(title: String, subtitle: String? = null, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f))
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(20.dp)).padding(16.dp),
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
        Slider(value = value.coerceIn(range.start, range.endInclusive), onValueChange = onValueChange, valueRange = range)
    }
}

@Composable
private fun StudioChip(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val accent = MaterialTheme.colorScheme.primary
    Box(
        modifier.clip(RoundedCornerShape(12.dp)).background(if (selected) accent.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.65f))
            .border(if (selected) 1.5.dp else 1.dp, if (selected) accent else Color.White.copy(alpha = 0.1f), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, fontSize = 11.5.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, color = if (selected) accent else MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(if (selected) accent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.5f))
            .border(if (selected) 1.5.dp else 1.dp, if (selected) accent else Color.White.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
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
