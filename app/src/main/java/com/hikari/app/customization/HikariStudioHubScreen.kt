package com.hikari.app.customization

import android.app.Activity
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.hikari.app.net.DohDns
import com.hikari.app.ui.navigation.LocalTaskbarInset
import kotlin.math.roundToInt

private enum class StudioTab(val key: String, val label: String) {
    LAYOUT("layout", "Customize"),
    EDITOR("editor", "Header & Builds"),
    CHROMA("chroma", "Chroma"),
    DOCK("dock", "Dock & Motion"),
    POSTERS("posters", "Posters"),
    DETAIL("detail", "Title Stage"),
    PLAYER("player", "Player"),
    READER("reader", "Reading"),
    SYSTEM("system", "System & Net"),
    VAULT("vault", "Snapshots & Icons"),
}

@Composable
fun HikariStudioHubScreen(
    nav: NavController,
    initialTab: String? = null,
) {
    val context = LocalContext.current
    HikariCustomStore.init(context)
    val cfg by HikariCustomStore.config.collectAsState()
    var activeTab by remember(initialTab) {
        mutableStateOf(
            StudioTab.entries.firstOrNull { it.key == initialTab } ?: StudioTab.LAYOUT,
        )
    }

    val bgColor = if (cfg.oledPitchBlack) Color.Black else MaterialTheme.colorScheme.background
    val accent = MaterialTheme.colorScheme.primary

    Column(
        Modifier
            .fillMaxSize()
            .background(bgColor)
            .statusBarsPadding(),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = { nav.popBackStack() },
                modifier = Modifier
                    .size(40.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f), CircleShape),
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    "Customization Studio",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "Every toggle below is live-wired to Hikari",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(
                onClick = {
                    HikariCustomStore.resetAll()
                    (context as? Activity)?.let { act ->
                        applyRefreshRateHint(act, 0)
                        applyImmersiveFullscreen(act, false)
                    }
                    runCatching { DohDns.invalidate() }
                    Toast.makeText(context, "All customizations reset", Toast.LENGTH_SHORT).show()
                },
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = "Reset all")
            }
        }

        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            StudioTab.entries.forEach { tab ->
                val selected = tab == activeTab
                Box(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (selected) accent
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        )
                        .clickable { activeTab = tab }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                ) {
                    Text(
                        tab.label,
                        fontSize = 12.5.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) MaterialTheme.colorScheme.onPrimary
                        else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 14.dp,
                end = 14.dp,
                top = 8.dp,
                bottom = LocalTaskbarInset.current + 32.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (activeTab) {
                StudioTab.LAYOUT -> item { LayoutAndInterfaceSection(cfg) }
                StudioTab.EDITOR -> item { HeaderAndBuildsSection(cfg) }
                StudioTab.CHROMA -> item { ChromaBackdropSection(cfg) }
                StudioTab.DOCK -> item { DockAndMotionSection(cfg) }
                StudioTab.POSTERS -> item { PosterShowcaseSection(cfg) }
                StudioTab.DETAIL -> item { TitleStageSection(cfg) }
                StudioTab.PLAYER -> item { PlayerSection(cfg) }
                StudioTab.READER -> item { ReadingStudioSection(cfg) }
                StudioTab.SYSTEM -> item { SystemAndNetSection(cfg) }
                StudioTab.VAULT -> item { SnapshotsAndIconsSection(cfg) }
            }
        }
    }
}

@Composable
private fun LayoutAndInterfaceSection(cfg: HikariCustomConfig) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        StudioCard("Liquid Glass UI", "Applies frosted glass styling across cards & posters") {
            StudioToggleRow("Liquid Glass Cards", "Enable glass sheen on poster cards & chrome", cfg.liquidGlassUi) { v ->
                HikariCustomStore.update { it.copy(liquidGlassUi = v) }
            }
        }
        StudioCard("Interface Style", "Immediately switches Home hero banner layout") {
            HomeInterfaceStyle.entries.forEach { style ->
                StudioRadioCard(style.label, style.subtitle, cfg.homeStyle == style) {
                    HikariCustomStore.update { it.copy(homeStyle = style) }
                }
            }
        }
        StudioCard("Detail Page Style", "Switches between full-bleed & compact side-card layout") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DetailPageStyle.entries.forEach { style ->
                    StudioChoiceTile(style.label, style.subtitle, cfg.detailStyle == style, Modifier.weight(1f)) {
                        HikariCustomStore.update { it.copy(detailStyle = style) }
                    }
                }
            }
        }
        StudioCard("Poster Header Size", "Scales the Home hero banner height live") {
            StudioSliderRow("Header Height", "${cfg.heroHeaderHeightDp} dp", cfg.heroHeaderHeightDp.toFloat(), 340f..680f) { v ->
                HikariCustomStore.update { it.copy(heroHeaderHeightDp = v.roundToInt()) }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Compact" to 380, "Standard" to 460, "Large" to 540, "Cinema" to 620).forEach { (lbl, dp) ->
                    StudioChip(lbl, cfg.heroHeaderHeightDp == dp, Modifier.weight(1f)) {
                        HikariCustomStore.update { it.copy(heroHeaderHeightDp = dp) }
                    }
                }
            }
        }
        StudioCard("TV Card Options", "Applies live to TV Home cards") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TvCardLayoutStyle.entries.forEach { style ->
                    StudioChip(style.label, cfg.tvCardLayout == style, Modifier.weight(1f)) {
                        HikariCustomStore.update { it.copy(tvCardLayout = style) }
                    }
                }
            }
            StudioSliderRow("TV Poster Card Size", "${cfg.tvPosterScalePercent}%", cfg.tvPosterScalePercent.toFloat(), 75f..145f) { v ->
                HikariCustomStore.update { it.copy(tvPosterScalePercent = v.roundToInt()) }
            }
        }
    }
}

@Composable
private fun HeaderAndBuildsSection(cfg: HikariCustomConfig) {
    val context = LocalContext.current
    var titleDraft by remember(cfg.customAppTitle) { mutableStateOf(cfg.customAppTitle) }
    var badgeDraft by remember(cfg.headerBadgeText) { mutableStateOf(cfg.headerBadgeText) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        StudioCard("Live Home Header Controls", "Updates your real Home header & hero banner immediately") {
            OutlinedTextField(
                value = titleDraft,
                onValueChange = {
                    titleDraft = it
                    if (it.isNotBlank()) HikariCustomStore.update { cur -> cur.copy(customAppTitle = it.trim()) }
                },
                label = { Text("Home Brand Title") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = badgeDraft,
                onValueChange = {
                    badgeDraft = it
                    HikariCustomStore.update { cur -> cur.copy(headerBadgeText = it.trim()) }
                },
                label = { Text("Brand Badge Tag (shown next to title)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            StudioSliderRow("Hero Side Crop", "${(cfg.headerSideCropFraction * 100).roundToInt()}%", cfg.headerSideCropFraction, 0f..0.22f) { v ->
                HikariCustomStore.update { it.copy(headerSideCropFraction = v) }
            }
        }
        StudioCard("One-Tap Studio Builds", "Apply curated full-app presets instantly") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(StudioBuildPreset.entries, key = { it.id }) { preset ->
                    val swatch = HikariCustomStore.parseHexColor(preset.accentHex)
                    Column(
                        Modifier
                            .width(156.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                            .border(1.dp, swatch.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                            .clickable {
                                HikariCustomStore.applyBuildPreset(preset)
                                Toast.makeText(context, "Applied ${preset.title}", Toast.LENGTH_SHORT).show()
                            }
                            .padding(12.dp),
                    ) {
                        Box(Modifier.size(22.dp).background(swatch, CircleShape))
                        Spacer(Modifier.height(8.dp))
                        Text(preset.title, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, maxLines = 1)
                        Text(preset.subtitle, fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                    }
                }
            }
        }
    }
}

@Composable
private fun ChromaBackdropSection(cfg: HikariCustomConfig) {
    var hexDraft by remember(cfg.customAccentHex) { mutableStateOf(cfg.customAccentHex) }
    val swatches = listOf("#B98CFF", "#5AB8FF", "#22E1E8", "#2FE0B0", "#F5C569", "#FF7BC5", "#FF6B6B", "#7BE86B", "#E6E8F0")

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        StudioCard("Palette, Harmony & OLED Black", "Live theme tinting across the entire app") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PaletteSourceMode.entries.forEach { mode ->
                    StudioChip(mode.label, cfg.paletteSource == mode, Modifier.weight(1f)) {
                        HikariCustomStore.update { it.copy(paletteSource = mode) }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                swatches.forEach { hex ->
                    val col = HikariCustomStore.parseHexColor(hex)
                    val selected = cfg.customAccentHex.equals(hex, ignoreCase = true)
                    Box(
                        Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(col)
                            .border(if (selected) 2.5.dp else 1.dp, if (selected) Color.White else Color.Transparent, CircleShape)
                            .clickable {
                                hexDraft = hex
                                HikariCustomStore.update {
                                    it.copy(paletteSource = PaletteSourceMode.CUSTOM_HEX, customAccentHex = hex)
                                }
                            },
                    )
                }
            }
            OutlinedTextField(
                value = hexDraft,
                onValueChange = {
                    hexDraft = it
                    if (it.matches(Regex("^#[0-9A-Fa-f]{6,8}$"))) {
                        HikariCustomStore.update { cur ->
                            cur.copy(paletteSource = PaletteSourceMode.CUSTOM_HEX, customAccentHex = it.uppercase())
                        }
                    }
                },
                label = { Text("Custom Accent Hex (#RRGGBB)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            StudioToggleRow("True Pitch-Black OLED", "Pure #000000 backgrounds", cfg.oledPitchBlack) { v ->
                HikariCustomStore.update { it.copy(oledPitchBlack = v) }
            }
            StudioToggleRow("OLED Glass Card Mode", "Deep obsidian glass cards", cfg.stageGlassCards) { v ->
                HikariCustomStore.update { it.copy(stageGlassCards = v) }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TonalHarmonyMode.entries.forEach { m ->
                    StudioChip(m.label, cfg.tonalHarmony == m, Modifier.weight(1f)) {
                        HikariCustomStore.update { it.copy(tonalHarmony = m) }
                    }
                }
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

@Composable
private fun DockAndMotionSection(cfg: HikariCustomConfig) {
    val context = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        StudioCard("Navigation Dock", "Reorder/hide tabs, scale bar & adjust bottom margin") {
            StudioToggleRow("Translucent Glass Bar", "Lower bar opacity so artwork shows behind", cfg.navTranslucent) { v ->
                HikariCustomStore.update { it.copy(navTranslucent = v) }
            }
            StudioSliderRow("Bottom Edge Distance", "${cfg.navBottomMarginDp}dp", cfg.navBottomMarginDp.toFloat(), 0f..36f) { v ->
                HikariCustomStore.update { it.copy(navBottomMarginDp = v.roundToInt()) }
            }
            StudioSliderRow("Navigation Bar Scale", "${(cfg.navBarScale * 100).roundToInt()}%", cfg.navBarScale, 0.8f..1.2f) { v ->
                HikariCustomStore.update { it.copy(navBarScale = v) }
            }
            cfg.navTabOrder.forEachIndexed { idx, route ->
                val hidden = route in cfg.navHiddenTabs
                val isLocked = route == "home" || route == "settings"
                Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(route.replace("-", " ").replaceFirstChar { it.uppercase() }, Modifier.weight(1f), fontSize = 13.sp)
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
                        val next = cfg.navHiddenTabs.toMutableSet()
                        if (hidden) next.remove(route) else next.add(route)
                        HikariCustomStore.update { it.copy(navHiddenTabs = next) }
                    }) { Icon(if (hidden) Icons.Filled.VisibilityOff else Icons.Filled.Visibility, "Toggle", Modifier.size(18.dp)) }
                }
            }
        }
        StudioCard("Shelves & Global Multipliers", "Continue count, hero preset, roundness, glow, blur & fullscreen") {
            Text("Continue Watching Count", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ResumeCardPreset.entries.forEach { p ->
                    StudioChip(p.label, cfg.resumeShelfStyle == p) {
                        HikariCustomStore.update { it.copy(resumeShelfStyle = p) }
                    }
                }
            }
            Text("Hero Carousel Preset (when Home = Default)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CarouselStylePreset.entries.forEach { p ->
                    StudioChip(p.label, cfg.carouselPreset == p) {
                        HikariCustomStore.update { it.copy(carouselPreset = p) }
                    }
                }
            }
            StudioSliderRow("Card Roundness", "${cfg.cardRoundnessDp}dp", cfg.cardRoundnessDp.toFloat(), 0f..32f) { v ->
                HikariCustomStore.update { it.copy(cardRoundnessDp = v.roundToInt()) }
            }
            StudioSliderRow("Corner Radius Multiplier", "${"%.2f".format(cfg.radiusMultiplier)}x", cfg.radiusMultiplier, 0.5f..1.8f) { v ->
                HikariCustomStore.update { it.copy(radiusMultiplier = v) }
            }
            StudioSliderRow("Glow Multiplier", "${"%.2f".format(cfg.glowMultiplier)}x", cfg.glowMultiplier, 0f..2f) { v ->
                HikariCustomStore.update { it.copy(glowMultiplier = v) }
            }
            StudioSliderRow("Blur Multiplier", "${"%.2f".format(cfg.blurMultiplier)}x", cfg.blurMultiplier, 0f..2f) { v ->
                HikariCustomStore.update { it.copy(blurMultiplier = v) }
            }
            StudioToggleRow("Immersive Fullscreen", "Hide status & navigation bars", cfg.immersiveFullscreen) { v ->
                HikariCustomStore.update { it.copy(immersiveFullscreen = v) }
                (context as? Activity)?.let { applyImmersiveFullscreen(it, v) }
            }
        }
    }
}

@Composable
private fun PosterShowcaseSection(cfg: HikariCustomConfig) {
    val accent = MaterialTheme.colorScheme.primary
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        StudioCard("Live Poster Preview", "Matches your real poster card styling") {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(Modifier.width(132.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .aspectRatio(cfg.posterPreset.ratio)
                            .clip(RoundedCornerShape(cfg.cardRoundnessDp.dp))
                            .background(Brush.linearGradient(listOf(accent.copy(alpha = 0.55f), Color(0xFF141824))))
                            .then(
                                if (cfg.posterGlow) Modifier.border(1.5.dp, accent.copy(alpha = 0.85f), RoundedCornerShape(cfg.cardRoundnessDp.dp))
                                else Modifier.border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(cfg.cardRoundnessDp.dp)),
                            ),
                    ) {
                        if (cfg.showRatingBadge) {
                            Text("★ 8.9", color = Color.Black, fontSize = 10.sp, fontWeight = FontWeight.Bold,
                                modifier = Modifier.align(Alignment.TopEnd).padding(6.dp).background(Color(0xFFF5C569), RoundedCornerShape(6.dp)).padding(horizontal = 6.dp, vertical = 2.dp))
                        }
                        if (cfg.showProviderBadge) {
                            Text("HD", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold,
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
        StudioCard("Poster Options", "Applies live to Home, Search & Catalog cards") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PosterCardStylePreset.entries.forEach { p ->
                    StudioChip(p.label, cfg.posterPreset == p, Modifier.weight(1f)) {
                        HikariCustomStore.update { it.copy(posterPreset = p) }
                    }
                }
            }
            StudioToggleRow("Show Poster Titles", "Display title text below cards", cfg.showPosterTitles) { v ->
                HikariCustomStore.update { it.copy(showPosterTitles = v) }
            }
            StudioToggleRow("Show Rating Badge", "Display star score chip on cards & hero", cfg.showRatingBadge) { v ->
                HikariCustomStore.update { it.copy(showRatingBadge = v) }
            }
            StudioToggleRow("Show Quality Badge", "Show quality/source pill on posters", cfg.showProviderBadge) { v ->
                HikariCustomStore.update { it.copy(showProviderBadge = v) }
            }
            StudioToggleRow("Poster Aura Glow", "Add accent aura ring around posters", cfg.posterGlow) { v ->
                HikariCustomStore.update { it.copy(posterGlow = v) }
            }
            StudioToggleRow("Highlight Hero Banner", "Boost featured banner size by +8%", cfg.highlightedCarousel) { v ->
                HikariCustomStore.update { it.copy(highlightedCarousel = v) }
            }
        }
    }
}

@Composable
private fun TitleStageSection(cfg: HikariCustomConfig) {
    val tabsHidden = "TABS" in cfg.hiddenDetailSections
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        StudioCard("Detail Screen Backdrop", "Applies live when viewing any title") {
            StudioToggleRow("Pitch-Black Detail OLED", "Force pure #000000 page background", cfg.detailOled) { v ->
                HikariCustomStore.update { it.copy(detailOled = v) }
            }
            StudioSliderRow("Backdrop Brightness", "${cfg.detailBackdropBrightness}%", cfg.detailBackdropBrightness.toFloat(), 22f..100f) { v ->
                HikariCustomStore.update { it.copy(detailBackdropBrightness = v.roundToInt()) }
            }
            StudioToggleRow("Show Detail Tab Bar", "Toggle Episodes / Details / Cast / Production / Trailer pills", !tabsHidden) { show ->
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

@Composable
private fun PlayerSection(cfg: HikariCustomConfig) {
    var themeAccent by remember(cfg.playerCustomAccentHex) { mutableStateOf(cfg.playerCustomAccentHex) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        StudioCard("Player Accent & Gestures", "Every control applies live inside PlayerActivity") {
            OutlinedTextField(
                value = themeAccent,
                onValueChange = {
                    themeAccent = it
                    if (it.matches(Regex("^#[0-9A-Fa-f]{6,8}$"))) {
                        HikariCustomStore.update { cur -> cur.copy(playerCustomAccentHex = it.uppercase()) }
                    }
                },
                label = { Text("Player Accent Hex (#RRGGBB)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            StudioToggleRow("Vertical Edge Swipe", "Swipe left/right for brightness & volume", cfg.playerEdgeSwipe) { v ->
                HikariCustomStore.update { it.copy(playerEdgeSwipe = v) }
            }
            StudioToggleRow("Hold to Boost Speed", "Press & hold video for fast playback", cfg.playerHoldBoostEnabled) { v ->
                HikariCustomStore.update { it.copy(playerHoldBoostEnabled = v) }
            }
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
}

@Composable
private fun ReadingStudioSection(cfg: HikariCustomConfig) {
    val accent = MaterialTheme.colorScheme.primary
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        StudioCard("Manga Reader", "Applies live inside MangaReaderScreen") {
            StudioToggleRow("Page Gap Spacing", "Show spacing between webtoon pages", cfg.readerGapSpacing) { v ->
                HikariCustomStore.update { it.copy(readerGapSpacing = v) }
            }
            StudioToggleRow("Keep Screen Awake", "Prevent sleep while reading manga", cfg.readerKeepAwake) { v ->
                HikariCustomStore.update { it.copy(readerKeepAwake = v) }
            }
            StudioToggleRow("Hands-Free Auto Cruise", "Auto-scroll chapters smoothly", cfg.readerAutoCruise) { v ->
                HikariCustomStore.update { it.copy(readerAutoCruise = v) }
            }
            if (cfg.readerAutoCruise) {
                StudioSliderRow("Cruise Speed", "${"%.2f".format(cfg.readerCruiseSpeed)}x", cfg.readerCruiseSpeed, 0.3f..3.0f) { v ->
                    HikariCustomStore.update { it.copy(readerCruiseSpeed = v) }
                }
            }
        }
        StudioCard("Novel Reader Typography & Theme", "Applies live inside NovelReaderScreen") {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NovelThemePreset.entries.forEach { t ->
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(t.bgHex))
                            .border(if (cfg.novelTheme == t) 2.dp else 1.dp, if (cfg.novelTheme == t) accent else Color.White.copy(alpha = 0.2f), RoundedCornerShape(12.dp))
                            .clickable { HikariCustomStore.update { it.copy(novelTheme = t) } }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    ) { Text(t.label, color = Color(t.textHex), fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NovelFontPreset.entries.forEach { f ->
                    StudioChip(f.label, cfg.novelFont == f, Modifier.weight(1f)) {
                        HikariCustomStore.update { it.copy(novelFont = f) }
                    }
                }
            }
            StudioSliderRow("Font Size", "${cfg.novelFontSizeSp.roundToInt()} sp", cfg.novelFontSizeSp, 11f..32f) { v ->
                HikariCustomStore.update { it.copy(novelFontSizeSp = v) }
            }
            StudioSliderRow("Line Leading", "${"%.2f".format(cfg.novelLineLeading)}x", cfg.novelLineLeading, 1.1f..2.4f) { v ->
                HikariCustomStore.update { it.copy(novelLineLeading = v) }
            }
            StudioSliderRow("Letter Spacing", "${"%.1f".format(cfg.novelLetterSpacing)} sp", cfg.novelLetterSpacing, -0.5f..4f) { v ->
                HikariCustomStore.update { it.copy(novelLetterSpacing = v) }
            }
            StudioSliderRow("Paragraph Gap", "${cfg.novelParagraphGapDp.roundToInt()} dp", cfg.novelParagraphGapDp, 4f..40f) { v ->
                HikariCustomStore.update { it.copy(novelParagraphGapDp = v) }
            }
        }
    }
}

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
            StudioToggleRow("Live FPS Counter Overlay", "Show real FPS badge in top-right corner", cfg.liveFpsOverlay) { v ->
                HikariCustomStore.update { it.copy(liveFpsOverlay = v) }
            }
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0 to "Auto", 60 to "60Hz", 90 to "90Hz", 120 to "120Hz", 144 to "144Hz", 160 to "160Hz").forEach { (hz, lbl) ->
                    StudioChip(lbl, cfg.preferredRefreshHz == hz) {
                        HikariCustomStore.update { it.copy(preferredRefreshHz = hz) }
                        (context as? Activity)?.let { applyRefreshRateHint(it, hz) }
                    }
                }
            }
        }
        StudioCard("NetShield (User-Agent, DoH & Proxy)", "Wired directly into Http.kt & DohDns.kt") {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                UserAgentProfile.entries.forEach { p ->
                    StudioChip(p.label, cfg.netUaProfile == p) {
                        HikariCustomStore.update { it.copy(netUaProfile = p) }
                    }
                }
            }
            if (cfg.netUaProfile == UserAgentProfile.CUSTOM) {
                OutlinedTextField(value = customUa, onValueChange = {
                    customUa = it
                    HikariCustomStore.update { cur -> cur.copy(netCustomUa = it) }
                }, label = { Text("Custom User-Agent") }, modifier = Modifier.fillMaxWidth())
            }
            StudioToggleRow("Encrypted DNS (DoH)", "Override DNS via DohDns", cfg.netDohEnabled) { v ->
                HikariCustomStore.update { it.copy(netDohEnabled = v) }
                runCatching { DohDns.invalidate() }
            }
            if (cfg.netDohEnabled) {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DohProviderPreset.entries.forEach { p ->
                        StudioChip(p.label, cfg.netDohProvider == p) {
                            HikariCustomStore.update { it.copy(netDohProvider = p) }
                            runCatching { DohDns.invalidate() }
                        }
                    }
                }
                if (cfg.netDohProvider == DohProviderPreset.CUSTOM) {
                    OutlinedTextField(value = customDoh, onValueChange = {
                        customDoh = it
                        HikariCustomStore.update { cur -> cur.copy(netCustomDohUrl = it.trim()) }
                    }, label = { Text("Custom DoH URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            }
            StudioToggleRow("Proxy Tunnel", "HTTP / SOCKS5 proxy via OkHttp ProxySelector", cfg.netProxyEnabled) { v ->
                HikariCustomStore.update { it.copy(netProxyEnabled = v) }
            }
            if (cfg.netProxyEnabled) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ProxyProtocolMode.entries.forEach { p ->
                        StudioChip(p.label, cfg.netProxyProtocol == p, Modifier.weight(1f)) {
                            HikariCustomStore.update { it.copy(netProxyProtocol = p) }
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = proxyHost, onValueChange = {
                        proxyHost = it
                        HikariCustomStore.update { cur -> cur.copy(netProxyHost = it.trim()) }
                    }, label = { Text("Host") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = proxyPort, onValueChange = { txt ->
                        proxyPort = txt
                        txt.toIntOrNull()?.coerceIn(1, 65535)?.let { port ->
                            HikariCustomStore.update { cur -> cur.copy(netProxyPort = port) }
                        }
                    }, label = { Text("Port") }, singleLine = true, modifier = Modifier.width(96.dp))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = proxyUser, onValueChange = {
                        proxyUser = it
                        HikariCustomStore.update { cur -> cur.copy(netProxyUser = it) }
                    }, label = { Text("User (optional)") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = proxyPass, onValueChange = {
                        proxyPass = it
                        HikariCustomStore.update { cur -> cur.copy(netProxyPass = it) }
                    }, label = { Text("Password") }, singleLine = true, modifier = Modifier.weight(1f))
                }
            }
        }
        StudioCard("Downloads (Transfer Vault)", "Wired live into DownloadsRepository & DownloadEngine") {
            StudioSliderRow("Parallel Queue Cap", "${cfg.dlParallelLimit} jobs", cfg.dlParallelLimit.toFloat(), 1f..10f) { v ->
                HikariCustomStore.update { it.copy(dlParallelLimit = v.roundToInt()) }
            }
            StudioSliderRow("HLS Stream Lanes", "${cfg.dlHlsLanes} threads", cfg.dlHlsLanes.toFloat(), 1f..16f) { v ->
                HikariCustomStore.update { it.copy(dlHlsLanes = v.roundToInt()) }
            }
            StudioSliderRow("File Split Streams", "${cfg.dlFileSplitStreams} parts", cfg.dlFileSplitStreams.toFloat(), 1f..16f) { v ->
                HikariCustomStore.update { it.copy(dlFileSplitStreams = v.roundToInt()) }
            }
        }
    }
}

@Composable
private fun SnapshotsAndIconsSection(cfg: HikariCustomConfig) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val snapshots by HikariCustomStore.snapshots.collectAsState()
    var snapName by remember { mutableStateOf("") }
    var importJson by remember { mutableStateOf("") }
    var activeIconId by remember { mutableStateOf("default") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                    OutlinedButton(onClick = {
                        HikariCustomStore.loadSnapshot(snap)
                        Toast.makeText(context, "Restored \"${snap.name}\"", Toast.LENGTH_SHORT).show()
                    }) { Text("Apply", fontSize = 12.sp) }
                    IconButton(onClick = { HikariCustomStore.deleteSnapshot(snap.id) }) { Icon(Icons.Filled.Delete, "Delete", Modifier.size(18.dp)) }
                }
            }
        }
        StudioCard("Launcher Icon Studio", "Switch between all 13 built-in Hikari icons") {
            HIKARI_LAUNCHER_ICONS.chunked(3).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { opt ->
                        StudioChip(opt.label, activeIconId == opt.id, Modifier.weight(1f)) {
                            activeIconId = opt.id
                            val ok = HikariCustomStore.switchLauncherIcon(context, opt)
                            Toast.makeText(context, if (ok) "Icon changed to ${opt.label}" else "Could not switch icon", Toast.LENGTH_SHORT).show()
                        }
                    }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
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
private fun StudioRadioCard(title: String, subtitle: String, selected: Boolean, onClick: () -> Unit) {
    val accent = MaterialTheme.colorScheme.primary
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(if (selected) accent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.5f))
            .border(if (selected) 1.5.dp else 1.dp, if (selected) accent else Color.White.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
            Text(subtitle, fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (selected) Box(Modifier.size(24.dp).background(accent, CircleShape), contentAlignment = Alignment.Center) {
            Icon(Icons.Filled.Check, null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(15.dp))
        }
    }
}

@Composable
private fun StudioChoiceTile(title: String, subtitle: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val accent = MaterialTheme.colorScheme.primary
    Column(
        modifier.clip(RoundedCornerShape(14.dp)).background(if (selected) accent.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.5f))
            .border(if (selected) 1.5.dp else 1.dp, if (selected) accent else Color.White.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(title, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(subtitle, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 3)
    }
}
