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
import androidx.compose.material.icons.filled.MenuBook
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

        // Prominent Master ON / OFF Switch Card right at the top
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 4.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(
                    if (hubOn) accent.copy(alpha = 0.16f)
                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                )
                .border(
                    width = if (hubOn) 1.5.dp else 1.dp,
                    color = if (hubOn) accent.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.1f),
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
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (hubOn) accent else MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = if (hubOn) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    if (hubOn) "Studio Hub Enabled" else "Studio Hub Disabled",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    if (hubOn) "Tap to temporarily revert to stock Hikari"
                    else "All saved settings are kept — toggle ON to re-apply",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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

// ────────────────────