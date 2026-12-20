package com.hikari.app.customization

import android.app.Activity
import android.widget.Toast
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
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import com.hikari.app.net.DohDns
import com.hikari.app.ui.navigation.LocalTaskbarInset
import kotlin.math.roundToInt

private enum class StudioTab(val key: String, val label: String) {
    LAYOUT("layout", "Customize"),
    EDITOR("editor", "UI Editor"),
    CHROMA("chroma", "Chroma"),
    DOCK("dock", "Dock & Motion"),
    POSTERS("posters", "Posters"),
    DETAIL("detail", "Title Stage"),
    PLAYER("player", "Cinema Deck"),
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
        // Header bar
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
                    "Live presets, freehand UI editor, themes & wiring",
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
                    Toast.makeText(context, "All studio customizations reset", Toast.LENGTH_SHORT).show()
                },
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = "Reset all")
            }
        }

        // Studio tab strip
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
                StudioTab.EDITOR -> item { FreehandUiEditorSection(cfg) }
                StudioTab.CHROMA -> item { ChromaBackdropSection(cfg) }
                StudioTab.DOCK -> item { DockAndMotionSection(cfg) }
                StudioTab.POSTERS -> item { PosterShowcaseSection(cfg) }
                StudioTab.DETAIL -> item { TitleStageSection(cfg) }
                StudioTab.PLAYER -> item { CinemaDeckSection(cfg) }
                StudioTab.READER -> item { ReadingStudioSection(cfg) }
                StudioTab.SYSTEM -> item { SystemAndNetSection(cfg) }
                StudioTab.VAULT -> item { SnapshotsAndIconsSection(cfg) }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 1. App Customize & Layout (Interface Styles, Detail Style, Hero Size, TV)
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun LayoutAndInterfaceSection(cfg: HikariCustomConfig) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        StudioCard("Liquid Glass UI", "Enable frosted glass panels and dynamic glow accents across screens") {
            StudioToggleRow("Liquid Glass Backdrop", "Translucent blur styling on cards & nav dock", cfg.liquidGlassUi) { v ->
                HikariCustomStore.update { it.copy(liquidGlassUi = v) }
            }
        }

        StudioCard("Interface Style", "Choose how Home and Details screens look") {
            HomeInterfaceStyle.entries.forEach { style ->
                StudioRadioCard(
                    title = style.label,
                    subtitle = style.subtitle,
                    selected = cfg.homeStyle == style,
                    onClick = { HikariCustomStore.update { it.copy(homeStyle = style) } },
                )
            }
        }

        StudioCard("Detail Page Style", "Choose how movie, series & anime detail screens look") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DetailPageStyle.entries.forEach { style ->
                    StudioChoiceTile(
                        title = style.label,
                        subtitle = style.subtitle,
                        selected = cfg.detailStyle == style,
                        modifier = Modifier.weight(1f),
                        onClick = { HikariCustomStore.update { it.copy(detailStyle = style) } },
                    )
                }
            }
        }

        StudioCard("Poster Header Size", "Increase or decrease hero backdrop height on Home & Details") {
            StudioSliderRow(
                label = "Header Height",
                valueText = "${cfg.heroHeaderHeightDp} dp",
                value = cfg.heroHeaderHeightDp.toFloat(),
                range = 340f..680f,
                onValueChange = { v -> HikariCustomStore.update { it.copy(heroHeaderHeightDp = v.roundToInt()) } },
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Compact" to 380, "Standard" to 460, "Large" to 540, "Cinema" to 620).forEach { (lbl, dp) ->
                    StudioChip(lbl, cfg.heroHeaderHeightDp == dp, Modifier.weight(1f)) {
                        HikariCustomStore.update { it.copy(heroHeaderHeightDp = dp) }
                    }
                }
            }
        }

        StudioCard("TV Home Layout (3 Styles)", "Select how Hikari looks and navigates on TV") {
            TvHomeLayoutStyle.entries.forEach { style ->
                StudioRadioCard(
                    title = style.label,
                    subtitle = style.subtitle,
                    selected = cfg.tvHomeLayout == style,
                    onClick = { HikariCustomStore.update { it.copy(tvHomeLayout = style) } },
                )
            }
        }

        StudioCard("TV Interface Options", "Card layout, settings chrome & poster sizing for TV") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TvCardLayoutStyle.entries.forEach { style ->
                    StudioChip(style.label, cfg.tvCardLayout == style, Modifier.weight(1f)) {
                        HikariCustomStore.update { it.copy(tvCardLayout = style) }
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Text("TV Settings Style", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TvSettingsStyle.entries.forEach { style ->
                    StudioChip(style.label, cfg.tvSettingsStyle == style, Modifier.weight(1f)) {
                        HikariCustomStore.update { it.copy(tvSettingsStyle = style) }
                    }
                }
            }
            StudioSliderRow(
                label = "TV Poster Card Size",
                valueText = "${cfg.tvPosterScalePercent}%",
                value = cfg.tvPosterScalePercent.toFloat(),
                range = 75f..145f,
                onValueChange = { v -> HikariCustomStore.update { it.copy(tvPosterScalePercent = v.roundToInt()) } },
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 2. App UI Editor Studio (Freehand Header Canvas + 6 One-Tap Studio Builds)
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun FreehandUiEditorSection(cfg: HikariCustomConfig) {
    val context = LocalContext.current
    val accent = MaterialTheme.colorScheme.primary
    var selectedElementId by remember { mutableStateOf("poster") }
    var titleDraft by remember(cfg.customAppTitle) { mutableStateOf(cfg.customAppTitle) }
    var badgeDraft by remember(cfg.headerBadgeText) { mutableStateOf(cfg.headerBadgeText) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        StudioCard(
            "Freehand Header Canvas",
            "Drag any element to reposition · resize height · crop sides · toggle visibility",
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "H ${cfg.heroHeaderHeightDp}dp · Crop ${(cfg.headerSideCropFraction * 100).roundToInt()}%",
                    fontSize = 11.5.sp,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedButton(
                    onClick = {
                        HikariCustomStore.update {
                            it.copy(
                                headerPlacements = HikariCustomConfig.defaultHeaderPlacements(),
                                headerSideCropFraction = 0f,
                                heroHeaderHeightDp = 520,
                            )
                        }
                    },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text("Reset Pos", fontSize = 12.sp)
                }
            }

            // Live interactive drag canvas
            val canvasHeight = (cfg.heroHeaderHeightDp * 0.56f).coerceIn(210f, 340f).dp
            BoxWithConstraints(
                Modifier
                    .fillMaxWidth()
                    .height(canvasHeight)
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                accent.copy(alpha = 0.25f),
                                Color(0xFF10131C),
                                Color(0xFF07090F),
                            ),
                        ),
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(18.dp)),
            ) {
                val density = LocalDensity.current
                val maxW = with(density) { maxWidth.toPx() }
                val maxH = with(density) { maxHeight.toPx() }
                val cropPx = maxW * cfg.headerSideCropFraction

                // Side crop indicators
                if (cfg.headerSideCropFraction > 0.005f) {
                    Box(
                        Modifier
                            .width((maxWidth * cfg.headerSideCropFraction))
                            .height(maxHeight)
                            .background(Color.Black.copy(alpha = 0.55f)),
                    )
                    Box(
                        Modifier
                            .align(Alignment.CenterEnd)
                            .width((maxWidth * cfg.headerSideCropFraction))
                            .height(maxHeight)
                            .background(Color.Black.copy(alpha = 0.55f)),
                    )
                }

                // Top mini bar preview
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        cfg.customAppTitle,
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        "Providers ▾",
                        color = Color.White.copy(alpha = 0.8f),
                        fontSize = 11.sp,
                        modifier = Modifier
                            .background(Color.White.copy(alpha = 0.12f), RoundedCornerShape(50))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }

                // Draggable elements
                cfg.headerPlacements.filter { it.visible }.forEach { el ->
                    val isSel = el.id == selectedElementId
                    val pxX = (el.xFraction * (maxW - cropPx * 2f) + cropPx).coerceIn(36f, maxW - 36f)
                    val pxY = (el.yFraction * maxH).coerceIn(36f, maxH - 28f)
                    Box(
                        Modifier
                            .offset { IntOffset((pxX - 58f).roundToInt(), (pxY - 18f).roundToInt()) }
                            .clip(RoundedCornerShape(if (el.id == "poster") 14.dp else 10.dp))
                            .background(
                                if (el.id == "cta") accent
                                else Color.White.copy(alpha = if (isSel) 0.22f else 0.12f),
                            )
                            .border(
                                width = if (isSel) 1.5.dp else 1.dp,
                                color = if (isSel) accent else Color.White.copy(alpha = 0.24f),
                                shape = RoundedCornerShape(if (el.id == "poster") 14.dp else 10.dp),
                            )
                            .pointerInput(el.id) {
                                detectDragGestures(
                                    onDragStart = { selectedElementId = el.id },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        HikariCustomStore.update { cur ->
                                            cur.copy(
                                                headerPlacements = cur.headerPlacements.map { item ->
                                                    if (item.id != el.id) item
                                                    else item.copy(
                                                        xFraction = (item.xFraction + dragAmount.x / maxW.coerceAtLeast(1f)).coerceIn(0.08f, 0.92f),
                                                        yFraction = (item.yFraction + dragAmount.y / maxH.coerceAtLeast(1f)).coerceIn(0.14f, 0.92f),
                                                    )
                                                },
                                            )
                                        }
                                    },
                                )
                            }
                            .clickable { selectedElementId = el.id }
                            .padding(horizontal = 12.dp, vertical = if (el.id == "poster") 16.dp else 6.dp),
                    ) {
                        Text(
                            text = when (el.id) {
                                "badge" -> cfg.headerBadgeText
                                "title" -> "Title Preview"
                                "cta" -> "View Details"
                                "poster" -> "POSTER"
                                else -> el.label
                            },
                            color = if (el.id == "cta") MaterialTheme.colorScheme.onPrimary else Color.White,
                            fontSize = (11f * el.scale).coerceIn(9f, 15f).sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                        )
                    }
                }
            }

            // Resize & Crop Sliders
            StudioSliderRow("Header Height", "${cfg.heroHeaderHeightDp}dp", cfg.heroHeaderHeightDp.toFloat(), 340f..680f) { v ->
                HikariCustomStore.update { it.copy(heroHeaderHeightDp = v.roundToInt()) }
            }
            StudioSliderRow("Side Crop", "${(cfg.headerSideCropFraction * 100).roundToInt()}%", cfg.headerSideCropFraction, 0f..0.22f) { v ->
                HikariCustomStore.update { it.copy(headerSideCropFraction = v) }
            }

            // Element visibility + scale controls
            Text("Elements", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            cfg.headerPlacements.forEach { el ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (el.id == selectedElementId) accent.copy(alpha = 0.14f) else Color.Transparent)
                        .clickable { selectedElementId = el.id }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(el.label, modifier = Modifier.weight(1f), fontSize = 13.sp)
                    Text("${(el.scale * 100).roundToInt()}%", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    IconButton(onClick = {
                        HikariCustomStore.update { cur ->
                            cur.copy(
                                headerPlacements = cur.headerPlacements.map {
                                    if (it.id == el.id) it.copy(scale = (it.scale + 0.1f).let { s -> if (s > 1.5f) 0.7f else s })
                                    else it
                                },
                            )
                        }
                    }) {
                        Text("Aa", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    IconButton(onClick = {
                        HikariCustomStore.update { cur ->
                            cur.copy(
                                headerPlacements = cur.headerPlacements.map {
                                    if (it.id == el.id) it.copy(visible = !it.visible) else it
                                },
                            )
                        }
                    }) {
                        Icon(
                            if (el.visible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                            contentDescription = "Toggle visibility",
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            // Editable app title & spotlight badge
            OutlinedTextField(
                value = titleDraft,
                onValueChange = {
                    titleDraft = it
                    if (it.isNotBlank()) HikariCustomStore.update { cur -> cur.copy(customAppTitle = it.trim()) }
                },
                label = { Text("Header Brand Title") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = badgeDraft,
                onValueChange = {
                    badgeDraft = it
                    HikariCustomStore.update { cur -> cur.copy(headerBadgeText = it.trim()) }
                },
                label = { Text("Spotlight Badge Text") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        StudioCard("One-Tap Studio Builds", "Instantly re-style the entire app with curated layouts") {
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
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = {
                    HikariCustomStore.saveSnapshot("Auto · ${cfg.homeStyle.label}")
                    Toast.makeText(context, "Studio UI applied & backed up to Snapshots", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
            ) {
                Text("Apply Studio UI to Entire App", fontWeight = FontWeight.Bold)
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 3. Chroma & Backdrop Atelier
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun ChromaBackdropSection(cfg: HikariCustomConfig) {
    var hexDraft by remember(cfg.customAccentHex) { mutableStateOf(cfg.customAccentHex) }
    val swatches = listOf("#B98CFF", "#5AB8FF", "#22E1E8", "#2FE0B0", "#F5C569", "#FF7BC5", "#FF6B6B", "#7BE86B", "#E6E8F0")

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        StudioCard("Palette & OLED Black", "Customize color source, custom hex accent & pitch black") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PaletteSourceMode.entries.forEach { mode ->
                    StudioChip(mode.label, cfg.paletteSource == mode, Modifier.weight(1f)) {
                        HikariCustomStore.update { it.copy(paletteSource = mode) }
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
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
            StudioToggleRow("True Pitch-Black OLED", "Pure #000000 backgrounds across the app", cfg.oledPitchBlack) { v ->
                HikariCustomStore.update { it.copy(oledPitchBlack = v) }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TonalHarmonyMode.entries.forEach { m ->
                    StudioChip(m.label, cfg.tonalHarmony == m, Modifier.weight(1f)) {
                        HikariCustomStore.update { it.copy(tonalHarmony = m) }
                    }
                }
            }
        }

        StudioCard("Atmosphere, Grain & Blur", "Ambient halo, film grain overlay, logo motion & stage blur") {
            StudioSliderRow("Ambient Bloom", "${(cfg.ambientBloomIntensity * 100).roundToInt()}%", cfg.ambientBloomIntensity, 0f..1f) { v ->
                HikariCustomStore.update { it.copy(ambientBloomIntensity = v) }
            }
            StudioToggleRow("Film Grain Overlay", "Subtle cinema grain texture on top of UI", cfg.filmGrainEnabled) { v ->
                HikariCustomStore.update { it.copy(filmGrainEnabled = v) }
            }
            if (cfg.filmGrainEnabled) {
                StudioSliderRow("Grain Intensity", "${(cfg.filmGrainAlpha * 100).roundToInt()}%", cfg.filmGrainAlpha, 0.01f..0.14f) { v ->
                    HikariCustomStore.update { it.copy(filmGrainAlpha = v) }
                }
            }
            Text("Logo Motion Style", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LogoMotionMode.entries.forEach { m ->
                    StudioChip(m.label, cfg.logoMotionStyle == m, Modifier.weight(1f)) {
                        HikariCustomStore.update { it.copy(logoMotionStyle = m) }
                    }
                }
            }
            StudioSliderRow("Stage Blur", "${cfg.stageBlurAmountPx}px", cfg.stageBlurAmountPx.toFloat(), 0f..48f) { v ->
                HikariCustomStore.update { it.copy(stageBlurAmountPx = v.roundToInt()) }
            }
            StudioSliderRow("Stage Brightness", "${cfg.stageBrightnessPercent}%", cfg.stageBrightnessPercent.toFloat(), 30f..100f) { v ->
                HikariCustomStore.update { it.copy(stageBrightnessPercent = v.roundToInt()) }
            }
            StudioToggleRow("Frosted Stage Glass Cards", "Enable translucent glass cards on backdrops", cfg.stageGlassCards) { v ->
                HikariCustomStore.update { it.copy(stageGlassCards = v) }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 4. Canvas & Dock Workbench
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun DockAndMotionSection(cfg: HikariCustomConfig) {
    val context = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        StudioCard("Navigation Dock", "Reorder tabs, hide optional tabs, adjust scale & bottom margin") {
            StudioToggleRow("Translucent Glass Bar", "Let page artwork show through the floating dock", cfg.navTranslucent) { v ->
                HikariCustomStore.update { it.copy(navTranslucent = v) }
            }
            StudioSliderRow("Bottom Edge Distance", "${cfg.navBottomMarginDp}dp", cfg.navBottomMarginDp.toFloat(), 0f..36f) { v ->
                HikariCustomStore.update { it.copy(navBottomMarginDp = v.roundToInt()) }
            }
            StudioSliderRow("Navigation Bar Scale", "${(cfg.navBarScale * 100).roundToInt()}%", cfg.navBarScale, 0.8f..1.2f) { v ->
                HikariCustomStore.update { it.copy(navBarScale = v) }
            }
            Spacer(Modifier.height(4.dp))
            Text("Tab Order & Visibility", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            cfg.navTabOrder.forEachIndexed { idx, route ->
                val hidden = route in cfg.navHiddenTabs
                val isLocked = route == "home" || route == "settings"
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        route.replace("-", " ").replaceFirstChar { it.uppercase() },
                        modifier = Modifier.weight(1f),
                        fontSize = 13.sp,
                        color = if (hidden) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    )
                    IconButton(
                        enabled = idx > 0,
                        onClick = {
                            val list = cfg.navTabOrder.toMutableList()
                            val tmp = list[idx - 1]; list[idx - 1] = list[idx]; list[idx] = tmp
                            HikariCustomStore.update { it.copy(navTabOrder = list) }
                        },
                    ) { Icon(Icons.Filled.ArrowUpward, "Move up", Modifier.size(18.dp)) }
                    IconButton(
                        enabled = idx < cfg.navTabOrder.lastIndex,
                        onClick = {
                            val list = cfg.navTabOrder.toMutableList()
                            val tmp = list[idx + 1]; list[idx + 1] = list[idx]; list[idx] = tmp
                            HikariCustomStore.update { it.copy(navTabOrder = list) }
                        },
                    ) { Icon(Icons.Filled.ArrowDownward, "Move down", Modifier.size(18.dp)) }
                    IconButton(
                        enabled = !isLocked,
                        onClick = {
                            val next = cfg.navHiddenTabs.toMutableSet()
                            if (hidden) next.remove(route) else next.add(route)
                            HikariCustomStore.update { it.copy(navHiddenTabs = next) }
                        },
                    ) {
                        Icon(
                            if (hidden) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                            contentDescription = "Toggle tab",
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }

        StudioCard("Shelves, Presets & Shapes", "Customize resume cards, carousel style, rows & icons") {
            Text("Continue Watching Style", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ResumeCardPreset.entries.forEach { p ->
                    StudioChip(p.label, cfg.resumeShelfStyle == p) {
                        HikariCustomStore.update { it.copy(resumeShelfStyle = p) }
                    }
                }
            }
            Text("Hero Carousel Style", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CarouselStylePreset.entries.forEach { p ->
                    StudioChip(p.label, cfg.carouselPreset == p) {
                        HikariCustomStore.update { it.copy(carouselPreset = p) }
                    }
                }
            }
            StudioToggleRow("Carousel Motion", "Enable parallax & gentle auto-motion", cfg.carouselMotion) { v ->
                HikariCustomStore.update { it.copy(carouselMotion = v) }
            }
            Text("Settings Tile Style", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SettingsRowPreset.entries.forEach { p ->
                    StudioChip(p.label, cfg.settingsRowStyle == p) {
                        HikariCustomStore.update { it.copy(settingsRowStyle = p) }
                    }
                }
            }
            Text("Icon Frame Shape", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CustomIconShape.entries.forEach { p ->
                    StudioChip(p.label, cfg.iconShape == p, Modifier.weight(1f)) {
                        HikariCustomStore.update { it.copy(iconShape = p) }
                    }
                }
            }
        }

        StudioCard("Global Multipliers & Motion", "Fine-tune glow, corner radius, blur & animations") {
            StudioSliderRow("Card Roundness", "${cfg.cardRoundnessDp}dp", cfg.cardRoundnessDp.toFloat(), 0f..32f) { v ->
                HikariCustomStore.update { it.copy(cardRoundnessDp = v.roundToInt()) }
            }
            StudioSliderRow("Corner Radius Multiplier", "${"%.2f".format(cfg.radiusMultiplier)}x", cfg.radiusMultiplier, 0.5f..1.8f) { v ->
                HikariCustomStore.update { it.copy(radiusMultiplier = v) }
            }
            StudioSliderRow("Glow Intensity", "${"%.2f".format(cfg.glowMultiplier)}x", cfg.glowMultiplier, 0f..2f) { v ->
                HikariCustomStore.update { it.copy(glowMultiplier = v) }
            }
            StudioSliderRow("Blur Multiplier", "${"%.2f".format(cfg.blurMultiplier)}x", cfg.blurMultiplier, 0f..2f) { v ->
                HikariCustomStore.update { it.copy(blurMultiplier = v) }
            }
            StudioSliderRow("Animation Speed", "${"%.2f".format(cfg.animationSpeedMultiplier)}x", cfg.animationSpeedMultiplier, 0.5f..2f) { v ->
                HikariCustomStore.update { it.copy(animationSpeedMultiplier = v) }
            }
            StudioToggleRow("Disable Animations", "Maximum speed on low-end devices", cfg.disableAnimations) { v ->
                HikariCustomStore.update { it.copy(disableAnimations = v) }
            }
            StudioToggleRow("Immersive Fullscreen", "Hide status & navigation bars with swipe reveal", cfg.immersiveFullscreen) { v ->
                HikariCustomStore.update { it.copy(immersiveFullscreen = v) }
                (context as? Activity)?.let { applyImmersiveFullscreen(it, v) }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 5. Poster Showcase Tuner (with live card preview)
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun PosterShowcaseSection(cfg: HikariCustomConfig) {
    val accent = MaterialTheme.colorScheme.primary
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        StudioCard("Live Poster Preview", "See your poster style update immediately") {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                val width = (128f * (cfg.posterScalePercent / 100f)).coerceIn(96f, 180f).dp
                Column(Modifier.width(width), horizontalAlignment = Alignment.CenterHorizontally) {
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
                            Text(
                                "★ 8.9",
                                color = Color.Black,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(6.dp)
                                    .background(Color(0xFFF5C569), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                        if (cfg.showProviderBadge) {
                            Text(
                                "HD",
                                color = Color.White,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(6.dp)
                                    .background(Color.Black.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                    if (cfg.showPosterTitles) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Renegade Immortal (Xian Ni)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = cfg.posterTitleMaxLines,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }

        StudioCard("Poster Card Options", "Ratio, scale, titles, badges & glow") {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PosterCardStylePreset.entries.forEach { p ->
                    StudioChip(p.label, cfg.posterPreset == p) {
                        HikariCustomStore.update { it.copy(posterPreset = p) }
                    }
                }
            }
            StudioSliderRow("Card Scale", "${cfg.posterScalePercent}%", cfg.posterScalePercent.toFloat(), 75f..135f) { v ->
                HikariCustomStore.update { it.copy(posterScalePercent = v.roundToInt()) }
            }
            StudioSliderRow("Title Max Lines", "${cfg.posterTitleMaxLines}", cfg.posterTitleMaxLines.toFloat(), 1f..3f) { v ->
                HikariCustomStore.update { it.copy(posterTitleMaxLines = v.roundToInt()) }
            }
            StudioToggleRow("Show Poster Titles", "Display title text under each card", cfg.showPosterTitles) { v ->
                HikariCustomStore.update { it.copy(showPosterTitles = v) }
            }
            StudioToggleRow("Show Rating Badge", "Display star score chip on cards", cfg.showRatingBadge) { v ->
                HikariCustomStore.update { it.copy(showRatingBadge = v) }
            }
            StudioToggleRow("Show Provider Badge", "Display source badge on cards", cfg.showProviderBadge) { v ->
                HikariCustomStore.update { it.copy(showProviderBadge = v) }
            }
            StudioToggleRow("Poster Rim Glow", "Accent border glow on posters", cfg.posterGlow) { v ->
                HikariCustomStore.update { it.copy(posterGlow = v) }
            }
            StudioToggleRow("Highlighted Carousel", "Scale up focused center poster", cfg.highlightedCarousel) { v ->
                HikariCustomStore.update { it.copy(highlightedCarousel = v) }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 6. Title Stage Studio (Detail Screen Designer)
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun TitleStageSection(cfg: HikariCustomConfig) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        StudioCard("Detail Backdrop & Style", "Tune backdrop blur, brightness, OLED & poster color tint") {
            StudioToggleRow("Pitch-Black Detail OLED", "True #000000 surface behind metadata", cfg.detailOled) { v ->
                HikariCustomStore.update { it.copy(detailOled = v) }
            }
            StudioToggleRow("Tint With Poster Color", "Extract dominant mood tint from cover", cfg.detailUsePosterColor) { v ->
                HikariCustomStore.update { it.copy(detailUsePosterColor = v) }
            }
            StudioSliderRow("Backdrop Blur", "${cfg.detailBlurAmountPx}px", cfg.detailBlurAmountPx.toFloat(), 0f..48f) { v ->
                HikariCustomStore.update { it.copy(detailBlurAmountPx = v.roundToInt()) }
            }
            StudioSliderRow("Backdrop Brightness", "${cfg.detailBackdropBrightness}%", cfg.detailBackdropBrightness.toFloat(), 30f..100f) { v ->
                HikariCustomStore.update { it.copy(detailBackdropBrightness = v.roundToInt()) }
            }
            StudioSliderRow("Action Icon Size", "${cfg.detailActionIconSizeDp}dp", cfg.detailActionIconSizeDp.toFloat(), 16f..32f) { v ->
                HikariCustomStore.update { it.copy(detailActionIconSizeDp = v.roundToInt()) }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CustomIconShape.entries.forEach { s ->
                    StudioChip(s.label, cfg.detailActionIconShape == s, Modifier.weight(1f)) {
                        HikariCustomStore.update { it.copy(detailActionIconShape = s) }
                    }
                }
            }
        }

        StudioCard("Detail Tab Order", "Episodes leads by default whenever episodes are detected") {
            cfg.detailTabOrder.forEachIndexed { idx, tab ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        tab.replaceFirstChar { it.uppercase() },
                        modifier = Modifier.weight(1f),
                        fontSize = 13.5.sp,
                        fontWeight = if (idx == 0) FontWeight.Bold else FontWeight.Normal,
                    )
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

        StudioCard("Detail Section Order & Visibility", "Reorder or hide Metadata, Buttons, Synopsis & Tabs") {
            cfg.detailSectionOrder.forEachIndexed { idx, sec ->
                val hidden = sec in cfg.hiddenDetailSections
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        sec.replace("_", " ").lowercase().replaceFirstChar { it.uppercase() },
                        modifier = Modifier.weight(1f),
                        fontSize = 13.sp,
                        color = if (hidden) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    )
                    IconButton(enabled = idx > 0, onClick = {
                        val list = cfg.detailSectionOrder.toMutableList()
                        val t = list[idx - 1]; list[idx - 1] = list[idx]; list[idx] = t
                        HikariCustomStore.update { it.copy(detailSectionOrder = list) }
                    }) { Icon(Icons.Filled.ArrowUpward, "Up", Modifier.size(18.dp)) }
                    IconButton(enabled = idx < cfg.detailSectionOrder.lastIndex, onClick = {
                        val list = cfg.detailSectionOrder.toMutableList()
                        val t = list[idx + 1]; list[idx + 1] = list[idx]; list[idx] = t
                        HikariCustomStore.update { it.copy(detailSectionOrder = list) }
                    }) { Icon(Icons.Filled.ArrowDownward, "Down", Modifier.size(18.dp)) }
                    IconButton(onClick = {
                        val next = cfg.hiddenDetailSections.toMutableSet()
                        if (hidden) next.remove(sec) else next.add(sec)
                        HikariCustomStore.update { it.copy(hiddenDetailSections = next) }
                    }) {
                        Icon(if (hidden) Icons.Filled.VisibilityOff else Icons.Filled.Visibility, "Toggle", Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 7. Cinema Deck (Player HUD, Gestures, Auto-Skip & Custom JSON Themes)
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun CinemaDeckSection(cfg: HikariCustomConfig) {
    val context = LocalContext.current
    var themeName by remember { mutableStateOf("") }
    var themeAccent by remember(cfg.playerCustomAccentHex) { mutableStateOf(cfg.playerCustomAccentHex) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        StudioCard("HUD Preset & Styles", "Select player overlay style, swipe pill & seek track") {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PlayerHudStylePreset.entries.forEach { p ->
                    StudioChip(p.label, cfg.playerHudPreset == p) {
                        HikariCustomStore.update { it.copy(playerHudPreset = p) }
                    }
                }
            }
            Text("Swipe Indicator Style", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SwipeIndicatorMode.entries.forEach { m ->
                    StudioChip(m.label, cfg.playerSwipeStyle == m) {
                        HikariCustomStore.update { it.copy(playerSwipeStyle = m) }
                    }
                }
            }
            Text("Seek Bar Style", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SeekTrackStyleMode.entries.forEach { m ->
                    StudioChip(m.label, cfg.playerSeekTrackStyle == m) {
                        HikariCustomStore.update { it.copy(playerSeekTrackStyle = m) }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = themeName,
                    onValueChange = { themeName = it },
                    label = { Text("Theme Name") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = themeAccent,
                    onValueChange = { themeAccent = it },
                    label = { Text("Hex") },
                    singleLine = true,
                    modifier = Modifier.width(105.dp),
                )
            }
            Button(
                onClick = {
                    val entry = CustomPlayerThemeEntry(
                        name = themeName.trim().ifBlank { "Custom ${cfg.playerSavedThemes.size + 1}" },
                        accentHex = themeAccent.trim().ifBlank { "#00B4DB" },
                    )
                    HikariCustomStore.update {
                        it.copy(
                            playerCustomAccentHex = entry.accentHex,
                            playerSavedThemes = listOf(entry) + it.playerSavedThemes,
                        )
                    }
                    themeName = ""
                    Toast.makeText(context, "Saved player theme ${entry.name}", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Save Custom Player Theme") }
        }

        StudioCard("Gesture Zones & Speed", "Tune swipe areas, hold-to-boost & skip jump durations") {
            StudioSliderRow("Brightness Zone", "${cfg.playerBrightnessZonePct}%", cfg.playerBrightnessZonePct.toFloat(), 15f..45f) { v ->
                HikariCustomStore.update { it.copy(playerBrightnessZonePct = v.roundToInt()) }
            }
            StudioSliderRow("Volume Zone", "${cfg.playerVolumeZonePct}%", cfg.playerVolumeZonePct.toFloat(), 15f..45f) { v ->
                HikariCustomStore.update { it.copy(playerVolumeZonePct = v.roundToInt()) }
            }
            StudioToggleRow("Vertical Edge Swipe", "Swipe left/right edges for brightness & volume", cfg.playerEdgeSwipe) { v ->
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
            StudioSliderRow("Double-Tap Jump", "${cfg.playerDoubleTapJumpSec}s", cfg.playerDoubleTapJumpSec.toFloat(), 5f..30f) { v ->
                HikariCustomStore.update { it.copy(playerDoubleTapJumpSec = v.roundToInt()) }
            }
            StudioSliderRow("Burst / Intro Skip", "${cfg.playerBurstJumpSec}s", cfg.playerBurstJumpSec.toFloat(), 30f..120f) { v ->
                HikariCustomStore.update { it.copy(playerBurstJumpSec = v.roundToInt()) }
            }
            StudioToggleRow("Timeline Seek Preview", "Show preview card while scrubbing", cfg.playerTimelinePreview) { v ->
                HikariCustomStore.update { it.copy(playerTimelinePreview = v) }
            }
        }

        StudioCard("Smart Chapter & Anime Skip", "Auto-skip intros, outros, recaps & highlight fillers") {
            StudioToggleRow("Smart Chapter Skip", "Enable skip button for OP/ED/Recap", cfg.playerSmartChapterSkip) { v ->
                HikariCustomStore.update { it.copy(playerSmartChapterSkip = v) }
            }
            StudioToggleRow("Auto-Skip Opening", "Automatically skip OP segments", cfg.playerAutoSkipOp) { v ->
                HikariCustomStore.update { it.copy(playerAutoSkipOp = v) }
            }
            StudioToggleRow("Auto-Skip Ending", "Automatically skip ED segments", cfg.playerAutoSkipEd) { v ->
                HikariCustomStore.update { it.copy(playerAutoSkipEd = v) }
            }
            StudioToggleRow("Auto-Skip Recap", "Automatically skip recap segments", cfg.playerAutoSkipRecap) { v ->
                HikariCustomStore.update { it.copy(playerAutoSkipRecap = v) }
            }
            StudioToggleRow("Skip Once Per Episode", "Don't re-skip if you seek back", cfg.playerSkipOncePerEp) { v ->
                HikariCustomStore.update { it.copy(playerSkipOncePerEp = v) }
            }
            StudioToggleRow("Highlight Filler Episodes", "Mark filler episodes on series lists", cfg.playerHighlightFillers) { v ->
                HikariCustomStore.update { it.copy(playerHighlightFillers = v) }
            }
            StudioSliderRow("Completion Threshold", "${cfg.playerCompletionThresholdPct}%", cfg.playerCompletionThresholdPct.toFloat(), 60f..98f) { v ->
                HikariCustomStore.update { it.copy(playerCompletionThresholdPct = v.roundToInt()) }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 8. Reading Studio (Manga Touch Grid, Flow, Auto-Cruise & Novel Typography)
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun ReadingStudioSection(cfg: HikariCustomConfig) {
    val accent = MaterialTheme.colorScheme.primary
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        StudioCard("Manga Canvas & Chrome", "Layout flow, reading axis, spread pairing & image quality") {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReaderChromeMode.entries.forEach { m ->
                    StudioChip(m.label, cfg.readerChromeMode == m) {
                        HikariCustomStore.update { it.copy(readerChromeMode = m) }
                    }
                }
            }
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReaderCanvasFlow.entries.forEach { m ->
                    StudioChip(m.label, cfg.readerCanvasFlow == m) {
                        HikariCustomStore.update { it.copy(readerCanvasFlow = m) }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReaderAxisMode.entries.forEach { m ->
                    StudioChip(m.label, cfg.readerAxis == m, Modifier.weight(1f)) {
                        HikariCustomStore.update { it.copy(readerAxis = m) }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReaderSpreadMode.entries.forEach { m ->
                    StudioChip(m.label, cfg.readerSpread == m, Modifier.weight(1f)) {
                        HikariCustomStore.update { it.copy(readerSpread = m) }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReaderResampleMode.entries.forEach { m ->
                    StudioChip(m.label, cfg.readerResample == m, Modifier.weight(1f)) {
                        HikariCustomStore.update { it.copy(readerResample = m) }
                    }
                }
            }
            StudioToggleRow("Fill Viewport Width", "Stretch narrow pages edge-to-edge", cfg.readerFillViewport) { v ->
                HikariCustomStore.update { it.copy(readerFillViewport = v) }
            }
            StudioToggleRow("Trim Outer Margins", "Crop white margins automatically", cfg.readerTrimMargins) { v ->
                HikariCustomStore.update { it.copy(readerTrimMargins = v) }
            }
            StudioToggleRow("Page Gap Spacing", "Show thin spacing between sheets", cfg.readerGapSpacing) { v ->
                HikariCustomStore.update { it.copy(readerGapSpacing = v) }
            }
            StudioToggleRow("Smart Strip Detection", "Detect long webtoon strips automatically", cfg.readerSmartStrip) { v ->
                HikariCustomStore.update { it.copy(readerSmartStrip = v) }
            }
            StudioToggleRow("Always Show Page Counter", "Keep page X / Y visible while reading", cfg.readerAlwaysPageCounter) { v ->
                HikariCustomStore.update { it.copy(readerAlwaysPageCounter = v) }
            }
            StudioToggleRow("Keep Screen Awake", "Prevent sleep inside reader", cfg.readerKeepAwake) { v ->
                HikariCustomStore.update { it.copy(readerKeepAwake = v) }
            }
            StudioToggleRow("Hands-Free Auto Cruise", "Smooth automatic vertical scrolling", cfg.readerAutoCruise) { v ->
                HikariCustomStore.update { it.copy(readerAutoCruise = v) }
            }
            if (cfg.readerAutoCruise) {
                StudioSliderRow("Cruise Speed", "${"%.2f".format(cfg.readerCruiseSpeed)}x", cfg.readerCruiseSpeed, 0.3f..3.0f) { v ->
                    HikariCustomStore.update { it.copy(readerCruiseSpeed = v) }
                }
            }
            StudioToggleRow("Volume Rocker Page Turn", "Use volume keys to turn pages", cfg.readerVolumeRockerTurn) { v ->
                HikariCustomStore.update { it.copy(readerVolumeRockerTurn = v) }
            }
            StudioToggleRow("Reverse Volume Keys", "Swap up/down direction", cfg.readerReverseRocker) { v ->
                HikariCustomStore.update { it.copy(readerReverseRocker = v) }
            }
        }

        StudioCard("Interactive 3×3 Touch-Zone Grid", "Tap any cell to cycle its command") {
            StudioToggleRow("Enable Custom Tap Grid", "Override default page-turn zones", cfg.readerTouchGridEnabled) { v ->
                HikariCustomStore.update { it.copy(readerTouchGridEnabled = v) }
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (r in 0 until 3) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (c in 0 until 3) {
                            val idx = r * 3 + c
                            val cmd = cfg.readerTouchZones.getOrElse(idx) { TouchCommand.TOGGLE_MENU }
                            Box(
                                Modifier
                                    .weight(1f)
                                    .height(54.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(accent.copy(alpha = if (cmd == TouchCommand.TOGGLE_MENU) 0.25f else 0.12f))
                                    .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                    .clickable {
                                        val all = TouchCommand.entries
                                        val nextCmd = all[(all.indexOf(cmd) + 1) % all.size]
                                        val updated = cfg.readerTouchZones.toMutableList()
                                        updated[idx] = nextCmd
                                        HikariCustomStore.update { it.copy(readerTouchZones = updated) }
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(cmd.label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                            }
                        }
                    }
                }
            }
        }

        StudioCard("Novel Typography & TTS", "Themes, fonts, spacing, paginated mode & voice narration") {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NovelThemePreset.entries.forEach { t ->
                    val bg = Color(t.bgHex)
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(bg)
                            .border(
                                if (cfg.novelTheme == t) 2.dp else 1.dp,
                                if (cfg.novelTheme == t) accent else Color.White.copy(alpha = 0.2f),
                                RoundedCornerShape(12.dp),
                            )
                            .clickable { HikariCustomStore.update { it.copy(novelTheme = t) } }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Text(t.label, color = Color(t.textHex), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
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
            StudioToggleRow("Paginated Book Mode", "Flip pages horizontally instead of scrolling", cfg.novelPaginated) { v ->
                HikariCustomStore.update { it.copy(novelPaginated = v) }
            }
            StudioToggleRow("Show Clock & Battery", "Display reading HUD indicators", cfg.novelShowClockBattery) { v ->
                HikariCustomStore.update { it.copy(novelShowClockBattery = v) }
            }
            StudioToggleRow("Voice Narration (TTS)", "Read chapters aloud automatically", cfg.novelTtsEnabled) { v ->
                HikariCustomStore.update { it.copy(novelTtsEnabled = v) }
            }
            if (cfg.novelTtsEnabled) {
                StudioSliderRow("Narration Pace", "${"%.2f".format(cfg.novelTtsRate)}x", cfg.novelTtsRate, 0.5f..2.5f) { v ->
                    HikariCustomStore.update { it.copy(novelTtsRate = v) }
                }
                StudioSliderRow("Narration Pitch", "${"%.2f".format(cfg.novelTtsPitch)}x", cfg.novelTtsPitch, 0.5f..2.0f) { v ->
                    HikariCustomStore.update { it.copy(novelTtsPitch = v) }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 9. System Telemetry, NetShield & Transfer Vault
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun SystemAndNetSection(cfg: HikariCustomConfig) {
    val context = LocalContext.current
    var customUa by remember(cfg.netCustomUa) { mutableStateOf(cfg.netCustomUa) }
    var customDoh by remember(cfg.netCustomDohUrl) { mutableStateOf(cfg.netCustomDohUrl) }
    var proxyHost by remember(cfg.netProxyHost) { mutableStateOf(cfg.netProxyHost) }
    var proxyPort by remember(cfg.netProxyPort) { mutableStateOf(cfg.netProxyPort.toString()) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        StudioCard("Display & Telemetry", "Live frame-rate HUD & high-refresh-rate mode hint") {
            StudioToggleRow("Live FPS Counter Overlay", "Real Choreographer FPS badge in corner", cfg.liveFpsOverlay) { v ->
                HikariCustomStore.update { it.copy(liveFpsOverlay = v) }
            }
            Text("Preferred Display Refresh Rate", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0 to "Auto", 60 to "60Hz", 90 to "90Hz", 120 to "120Hz", 144 to "144Hz", 160 to "160Hz").forEach { (hz, lbl) ->
                    StudioChip(lbl, cfg.preferredRefreshHz == hz) {
                        HikariCustomStore.update { it.copy(preferredRefreshHz = hz) }
                        (context as? Activity)?.let { applyRefreshRateHint(it, hz) }
                    }
                }
            }
        }

        StudioCard("NetShield (UA, DNS & Proxy)", "User-Agent profiles, strict TLS, DoH & proxy tunnel") {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                UserAgentProfile.entries.forEach { p ->
                    StudioChip(p.label, cfg.netUaProfile == p) {
                        HikariCustomStore.update { it.copy(netUaProfile = p) }
                    }
                }
            }
            if (cfg.netUaProfile == UserAgentProfile.CUSTOM) {
                OutlinedTextField(
                    value = customUa,
                    onValueChange = {
                        customUa = it
                        HikariCustomStore.update { cur -> cur.copy(netCustomUa = it) }
                    },
                    label = { Text("Custom User-Agent") },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            StudioToggleRow("Strict TLS Guard", "Enforce valid HTTPS certificates", cfg.netStrictTls) { v ->
                HikariCustomStore.update { it.copy(netStrictTls = v) }
            }
            StudioToggleRow("Encrypted DNS (DoH)", "Route DNS queries over HTTPS", cfg.netDohEnabled) { v ->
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
                    OutlinedTextField(
                        value = customDoh,
                        onValueChange = {
                            customDoh = it
                            HikariCustomStore.update { cur -> cur.copy(netCustomDohUrl = it.trim()) }
                        },
                        label = { Text("Custom DoH Endpoint URL") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            StudioToggleRow("Proxy Tunnel", "Route requests through HTTP/SOCKS5 proxy", cfg.netProxyEnabled) { v ->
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
                    OutlinedTextField(
                        value = proxyHost,
                        onValueChange = {
                            proxyHost = it
                            HikariCustomStore.update { cur -> cur.copy(netProxyHost = it.trim()) }
                        },
                        label = { Text("Host") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = proxyPort,
                        onValueChange = { txt ->
                            proxyPort = txt
                            txt.toIntOrNull()?.coerceIn(1, 65535)?.let { port ->
                                HikariCustomStore.update { cur -> cur.copy(netProxyPort = port) }
                            }
                        },
                        label = { Text("Port") },
                        singleLine = true,
                        modifier = Modifier.width(96.dp),
                    )
                }
            }
        }

        StudioCard("Transfer Vault (Downloads)", "Control parallel queues, HLS lanes & split streams") {
            StudioSliderRow("Parallel Queue Cap", "${cfg.dlParallelLimit} jobs", cfg.dlParallelLimit.toFloat(), 1f..8f) { v ->
                HikariCustomStore.update { it.copy(dlParallelLimit = v.roundToInt()) }
            }
            StudioSliderRow("HLS Stream Lanes", "${cfg.dlHlsLanes} threads", cfg.dlHlsLanes.toFloat(), 1f..16f) { v ->
                HikariCustomStore.update { it.copy(dlHlsLanes = v.roundToInt()) }
            }
            StudioSliderRow("File Split Streams", "${cfg.dlFileSplitStreams} parts", cfg.dlFileSplitStreams.toFloat(), 1f..16f) { v ->
                HikariCustomStore.update { it.copy(dlFileSplitStreams = v.roundToInt()) }
            }
            StudioToggleRow("Rich Completion Alerts", "Show poster & speed summary when done", cfg.dlRichNotifications) { v ->
                HikariCustomStore.update { it.copy(dlRichNotifications = v) }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 10. Snapshot Archive & Launcher Icon Switcher
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun SnapshotsAndIconsSection(cfg: HikariCustomConfig) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val snapshots by HikariCustomStore.snapshots.collectAsState()
    var snapName by remember { mutableStateOf("") }
    var importJson by remember { mutableStateOf("") }
    var activeIconId by remember { mutableStateOf("default") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        StudioCard("Snapshot Archive", "Save, restore, export & import full JSON UI builds") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = snapName,
                    onValueChange = { snapName = it },
                    label = { Text("Snapshot Name") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                Button(onClick = {
                    val saved = HikariCustomStore.saveSnapshot(snapName)
                    snapName = ""
                    Toast.makeText(context, "Saved \"${saved.name}\"", Toast.LENGTH_SHORT).show()
                }) { Text("Save") }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(HikariCustomStore.exportJson(cfg)))
                        Toast.makeText(context, "Full studio JSON copied", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Filled.ContentCopy, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Copy JSON")
                }
            }
            OutlinedTextField(
                value = importJson,
                onValueChange = { importJson = it },
                label = { Text("Paste JSON to Import") },
                maxLines = 4,
                modifier = Modifier.fillMaxWidth(),
            )
            if (importJson.isNotBlank()) {
                Button(
                    onClick = {
                        val ok = HikariCustomStore.importJson(importJson)
                        Toast.makeText(context, if (ok) "Build imported!" else "Invalid JSON", Toast.LENGTH_SHORT).show()
                        if (ok) importJson = ""
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Import Build JSON") }
            }
            if (snapshots.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                snapshots.forEach { snap ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(snap.name, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                            Text("Tap Apply to restore", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        OutlinedButton(onClick = {
                            HikariCustomStore.loadSnapshot(snap)
                            Toast.makeText(context, "Restored \"${snap.name}\"", Toast.LENGTH_SHORT).show()
                        }) { Text("Apply", fontSize = 12.sp) }
                        IconButton(onClick = { HikariCustomStore.deleteSnapshot(snap.id) }) {
                            Icon(Icons.Filled.Delete, "Delete", Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        StudioCard("Launcher Icon Studio", "Switch between all 13 built-in Hikari launcher icons") {
            Text(
                "Android requires predefined manifest aliases — all 13 existing Hikari icons are ready to switch instantly.",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(6.dp))
            HIKARI_LAUNCHER_ICONS.chunked(3).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { opt ->
                        val selected = activeIconId == opt.id
                        StudioChip(opt.label, selected, Modifier.weight(1f)) {
                            activeIconId = opt.id
                            val ok = HikariCustomStore.switchLauncherIcon(context, opt)
                            Toast.makeText(
                                context,
                                if (ok) "Launcher icon changed to ${opt.label}" else "Could not switch icon",
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                    }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Shared UI primitives
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun StudioCard(
    title: String,
    subtitle: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f))
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(20.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        content()
    }
}

@Composable
private fun StudioToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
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
private fun StudioSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
) {
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Text(valueText, fontSize = 12.sp, fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.primary)
        }
        Slider(value = value.coerceIn(range.start, range.endInclusive), onValueChange = onValueChange, valueRange = range)
    }
}

@Composable
private fun StudioChip(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    Box(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) accent.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.65f))
            .border(if (selected) 1.5.dp else 1.dp, if (selected) accent else Color.White.copy(alpha = 0.1f), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            fontSize = 11.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) accent else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun StudioRadioCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) accent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.5f))
            .border(if (selected) 1.5.dp else 1.dp, if (selected) accent else Color.White.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
            Text(subtitle, fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (selected) {
            Box(Modifier.size(24.dp).background(accent, CircleShape), contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.Check, null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(15.dp))
            }
        }
    }
}

@Composable
private fun StudioChoiceTile(
    title: String,
    subtitle: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    Column(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) accent.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.5f))
            .border(if (selected) 1.5.dp else 1.dp, if (selected) accent else Color.White.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(title, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(subtitle, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 3)
    }
}
