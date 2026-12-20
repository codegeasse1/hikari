package com.hikari.app.customization

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

// ─────────────────────────────────────────────────────────────────────────────
// Enums & Presets
// ─────────────────────────────────────────────────────────────────────────────

enum class HomeInterfaceStyle(val label: String, val subtitle: String) {
    DEFAULT("Hikari Default", "Keep Hikari's standard home layout"),
    SPOTLIGHT_SIMPLE("Spotlight Simple", "Clean centered spotlight carousel, zero clutter"),
    AURA_GLASS("Aura Glass", "Full-bleed hero backdrop & floating glass dock"),
    MODERN_HUB("Modern Hub", "Tall cinematic hero banner & translucent cards"),
    CLASSIC("Classic", "Compact banner & traditional catalog rows"),
}

enum class DetailPageStyle(val label: String, val subtitle: String) {
    MODERN("Modern Detail", "Full-bleed dynamic backdrop & floating action pills"),
    CLASSIC("Classic Detail", "Compact hero banner with traditional detail card"),
}

enum class TvHomeLayoutStyle(val label: String, val subtitle: String) {
    MODERN("Modern View", "Collapsible left sidebar rail, ambient hero & hubs"),
    CLASSIC("Classic View", "Floating top nav bar, billboard & expand-on-focus"),
    GRID("Grid View", "High-density multi-column catalog grid with rail"),
}

enum class TvCardLayoutStyle(val label: String) {
    LANDSCAPE_16_9("Landscape (16:9)"),
    POSTER_2_3("Poster (2:3)"),
}

enum class TvSettingsStyle(val label: String) {
    DEFAULT("Default"),
    MINIMAL("Minimal"),
    TOP_BAR("Top Bar"),
}

enum class PaletteSourceMode(val label: String) {
    DEFAULT("App Accent"),
    CUSTOM_HEX("Custom Hex"),
    WALLPAPER("Wallpaper Tint"),
}

enum class TonalHarmonyMode(val label: String) {
    BALANCED("Balanced"),
    VIBRANT("Vibrant"),
    MUTED("Muted"),
    MONOCHROME("Monochrome"),
}

enum class LogoMotionMode(val label: String) {
    NONE("Static"),
    ORBIT_PULSE("Orbit Pulse"),
    RISING_TIDE("Rising Tide"),
    SHIMMER("Shimmer"),
}

enum class CustomIconShape(val label: String) {
    CIRCLE("Circle"),
    SQUIRCLE("Squircle"),
    ROUNDED("Rounded"),
    SQUARE("Square"),
}

enum class ResumeCardPreset(val label: String) {
    CLASSIC_STRIP("Classic Strip"),
    WIDE_GLASS("Wide Glass"),
    COMPACT_CHIP("Compact Chip"),
    CINEMA_CARD("Cinema Card"),
}

enum class CarouselStylePreset(val label: String) {
    AIR_PARALLAX("Air Parallax"),
    ANGLED_FAN("Angled Fan"),
    STACKED_DECK("Stacked Deck"),
    FLAT_BANNER("Flat Banner"),
}

enum class SettingsRowPreset(val label: String) {
    FROSTED_STACK("Frosted Stack"),
    FLAT_OUTLINE("Flat Outline"),
    ELEVATED_CARD("Elevated Card"),
    MINIMAL_LIST("Minimal List"),
}

enum class PosterCardStylePreset(val label: String, val ratio: Float) {
    GALLERY_CLASSIC("Gallery 2:3", 2f / 3f),
    TALL_CINEMA("Tall 3:5", 3f / 5f),
    EDITORIAL_3_4("Editorial 3:4", 3f / 4f),
    WIDE_STILL("Wide 16:9", 16f / 9f),
    SQUARE_ART("Square 1:1", 1f),
}

enum class PlayerHudStylePreset(val label: String) {
    HIKARI_CORE("Hikari Core"),
    AURA_AIR("Aura Air"),
    CINEMA_DARK("Cinema Dark"),
    MINIMAL_GLASS("Minimal Glass"),
    NEON_PULSE("Neon Pulse"),
}

enum class SwipeIndicatorMode(val label: String) {
    GLASS_PILL("Glass Pill"),
    VERTICAL_BAR("Vertical Bar"),
    CIRCLE_DIAL("Circle Dial"),
    MINIMAL_TEXT("Minimal Text"),
}

enum class SeekTrackStyleMode(val label: String) {
    CAPSULE_BAR("Capsule Bar"),
    SLIM_GLOW("Slim Glow"),
    ROUNDED_CHUNK("Chunky Bar"),
    PLAIN_LINE("Plain Line"),
}

enum class ReaderChromeMode(val label: String) {
    CORE("Core"),
    MINIMAL("Minimal"),
    FLOATING_GLASS("Floating Glass"),
    INK_FLAT("Ink Flat"),
}

enum class ReaderCanvasFlow(val label: String) {
    ENDLESS_ROLL("Continuous Webtoon"),
    PAGED_FOLIO("Paged"),
    HYBRID("Hybrid"),
}

enum class ReaderAxisMode(val label: String) {
    TOP_TO_BOTTOM("Vertical"),
    LEFT_TO_RIGHT("Left to Right"),
    RIGHT_TO_LEFT("Right to Left"),
}

enum class ReaderSpreadMode(val label: String) {
    SINGLE("Single Page"),
    DOUBLE_PAGE("Double Spread"),
    AUTO_LANDSCAPE("Auto (Landscape)"),
}

enum class ReaderResampleMode(val label: String) {
    BALANCED("Balanced"),
    SHARP("Crisp / High-Res"),
    LOW_MEMORY("Low Memory"),
}

enum class ReaderDensityMode(val label: String) {
    SLIM("Slim"),
    COMFORT("Comfort"),
    THUMBNAIL("Thumbnail"),
}

enum class NovelThemePreset(
    val label: String,
    val bgHex: Long,
    val textHex: Long,
    val surfaceHex: Long,
) {
    SYSTEM("System", 0xFF0E1016L, 0xFFF2F4F8L, 0xFF191D28L),
    AMOLED("AMOLED", 0xFF000000L, 0xFFEAECEFL, 0xFF0E1015L),
    SEPIA("Sepia", 0xFFF4ECD8L, 0xFF3E3122L, 0xFFEAE0C8L),
    PAPER("Paper", 0xFFFAF9F6L, 0xFF1C1C1EL, 0xFFF0EEE9L),
    SLATE("Slate", 0xFF1A202CL, 0xFFE2E8F0L, 0xFF252D3DL),
    FOREST("Forest", 0xFF121C16L, 0xFFD9E8DCL, 0xFF1B2A21L),
}

enum class NovelFontPreset(val label: String) {
    SYSTEM("Device Default"),
    SERIF("Serif"),
    SANS("Sans Serif"),
    MONO("Monospace"),
}

enum class TouchCommand(val label: String) {
    NONE("None"),
    PREV_PAGE("Prev Page"),
    NEXT_PAGE("Next Page"),
    TOGGLE_MENU("Toggle Menu"),
    NEXT_CHAPTER("Next Chapter"),
    PREV_CHAPTER("Prev Chapter"),
    AUTO_SCROLL("Auto Scroll"),
    BOOKMARK("Bookmark"),
}

enum class UserAgentProfile(val label: String, val ua: String?) {
    DEFAULT("Stock WebView", null),
    CHROME_MOBILE(
        "Chrome Mobile",
        "Mozilla/5.0 (Linux; Android 14; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/133.0.0.0 Mobile Safari/537.36",
    ),
    CHROME_DESKTOP(
        "Chrome Desktop",
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/133.0.0.0 Safari/537.36",
    ),
    FIREFOX(
        "Firefox",
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64; rv:135.0) Gecko/20100101 Firefox/135.0",
    ),
    SAFARI(
        "Safari iOS",
        "Mozilla/5.0 (iPhone; CPU iPhone OS 18_2 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/18.2 Mobile/15E148 Safari/604.1",
    ),
    CUSTOM("Custom UA", null),
}

enum class DohProviderPreset(val label: String, val endpoint: String) {
    CLOUDFLARE("Cloudflare", "https://cloudflare-dns.com/dns-query"),
    GOOGLE("Google", "https://dns.google/dns-query"),
    QUAD9("Quad9", "https://dns.quad9.net/dns-query"),
    ADGUARD("AdGuard", "https://dns.adguard-dns.com/dns-query"),
    CUSTOM("Custom URL", ""),
}

enum class ProxyProtocolMode(val label: String) {
    HTTP("HTTP"),
    SOCKS5("SOCKS5"),
}

// ─────────────────────────────────────────────────────────────────────────────
// Data models
// ─────────────────────────────────────────────────────────────────────────────

data class HeaderElementPlacement(
    val id: String,
    val label: String,
    val xFraction: Float,
    val yFraction: Float,
    val scale: Float = 1f,
    val visible: Boolean = true,
)

data class CustomPlayerThemeEntry(
    val id: String = UUID.randomUUID().toString().take(8),
    val name: String,
    val accentHex: String = "#B98CFF",
    val surfaceHex: String = "#141821",
    val rawJson: String = "",
)

data class StudioSnapshot(
    val id: String = UUID.randomUUID().toString().take(8),
    val name: String,
    val savedAtMs: Long = System.currentTimeMillis(),
    val configJson: String,
)

enum class StudioBuildPreset(
    val id: String,
    val title: String,
    val subtitle: String,
    val accentHex: String,
) {
    CINEMA_SPOTLIGHT("cinema_spotlight", "Cinema Spotlight", "Large hero, 2:3 cards, warm glow", "#F5C569"),
    ANGLED_FAN("angled_fan", "Angled Fan", "Tilted fan carousel & rounded glass", "#B98CFF"),
    AURA_GLASS("aura_glass", "Aura Glass", "Full-bleed blur, frosted dock & pills", "#5AB8FF"),
    OLED_MINIMAL("oled_minimal", "OLED Minimal", "Pitch-black #000000 & clean flat UI", "#E6E8F0"),
    NEON_CYBER("neon_cyber", "Neon Cyber", "Vivid cyan/violet glow & grain", "#22E1E8"),
    CLASSIC_CLEAN("classic_clean", "Classic Clean", "Compact header & fast zero-blur UI", "#7BE86B"),
}

data class HikariCustomConfig(
    // 1. Interface & Layout
    val homeStyle: HomeInterfaceStyle = HomeInterfaceStyle.DEFAULT,
    val detailStyle: DetailPageStyle = DetailPageStyle.MODERN,
    val heroHeaderHeightDp: Int = 520,
    val liquidGlassUi: Boolean = false,
    val tvHomeLayout: TvHomeLayoutStyle = TvHomeLayoutStyle.MODERN,
    val tvCardLayout: TvCardLayoutStyle = TvCardLayoutStyle.LANDSCAPE_16_9,
    val tvSettingsStyle: TvSettingsStyle = TvSettingsStyle.DEFAULT,
    val tvPosterScalePercent: Int = 100,

    // 2. Chroma & Backdrop Atelier
    val paletteSource: PaletteSourceMode = PaletteSourceMode.DEFAULT,
    val customAccentHex: String = "#B98CFF",
    val oledPitchBlack: Boolean = false,
    val tonalHarmony: TonalHarmonyMode = TonalHarmonyMode.BALANCED,
    val ambientBloomIntensity: Float = 0.35f,
    val filmGrainEnabled: Boolean = false,
    val filmGrainAlpha: Float = 0.045f,
    val logoMotionStyle: LogoMotionMode = LogoMotionMode.ORBIT_PULSE,
    val customAppTitle: String = "Hikari",
    val stageBlurAmountPx: Int = 20,
    val stageBrightnessPercent: Int = 80,
    val stageGlassCards: Boolean = true,

    // 3. Canvas & Dock Workbench
    val navTabOrder: List<String> = DEFAULT_NAV_ORDER,
    val navHiddenTabs: Set<String> = emptySet(),
    val navBarScale: Float = 1.0f,
    val navBottomMarginDp: Int = 12,
    val navTranslucent: Boolean = true,
    val resumeShelfStyle: ResumeCardPreset = ResumeCardPreset.CLASSIC_STRIP,
    val carouselPreset: CarouselStylePreset = CarouselStylePreset.AIR_PARALLAX,
    val carouselMotion: Boolean = true,
    val settingsRowStyle: SettingsRowPreset = SettingsRowPreset.FROSTED_STACK,
    val iconShape: CustomIconShape = CustomIconShape.SQUIRCLE,
    val glowMultiplier: Float = 1.0f,
    val radiusMultiplier: Float = 1.0f,
    val blurMultiplier: Float = 1.0f,
    val cardRoundnessDp: Int = 16,
    val animationSpeedMultiplier: Float = 1.0f,
    val disableAnimations: Boolean = false,
    val immersiveFullscreen: Boolean = false,

    // 4. Poster Showcase Tuner
    val posterPreset: PosterCardStylePreset = PosterCardStylePreset.GALLERY_CLASSIC,
    val posterScalePercent: Int = 100,
    val posterTitleMaxLines: Int = 2,
    val showPosterTitles: Boolean = true,
    val showRatingBadge: Boolean = true,
    val showProviderBadge: Boolean = false,
    val posterGlow: Boolean = false,
    val highlightedCarousel: Boolean = false,

    // 5. Title Stage Studio (Detail Screen)
    val detailSectionOrder: List<String> = DEFAULT_DETAIL_SECTIONS,
    val hiddenDetailSections: Set<String> = emptySet(),
    val detailTabOrder: List<String> = DEFAULT_DETAIL_TABS,
    val detailBlurAmountPx: Int = 18,
    val detailBackdropBrightness: Int = 78,
    val detailOled: Boolean = false,
    val detailUsePosterColor: Boolean = false,
    val detailActionIconSizeDp: Int = 22,
    val detailActionIconShape: CustomIconShape = CustomIconShape.CIRCLE,

    // 6. Freehand Header Canvas
    val headerSideCropFraction: Float = 0f,
    val headerBadgeText: String = "SPOTLIGHT",
    val headerPlacements: List<HeaderElementPlacement> = defaultHeaderPlacements(),

    // 7. Cinema Deck (Player HUD & Gestures)
    val playerHudPreset: PlayerHudStylePreset = PlayerHudStylePreset.HIKARI_CORE,
    val playerCustomAccentHex: String = "#00B4DB",
    val playerSavedThemes: List<CustomPlayerThemeEntry> = emptyList(),
    val playerSwipeStyle: SwipeIndicatorMode = SwipeIndicatorMode.GLASS_PILL,
    val playerSeekTrackStyle: SeekTrackStyleMode = SeekTrackStyleMode.CAPSULE_BAR,
    val playerBrightnessZonePct: Int = 35,
    val playerCenterZonePct: Int = 30,
    val playerVolumeZonePct: Int = 35,
    val playerEdgeSwipe: Boolean = true,
    val playerHoldBoostEnabled: Boolean = true,
    val playerHoldBoostSpeed: Float = 2.0f,
    val playerDoubleTapJumpSec: Int = 10,
    val playerBurstJumpSec: Int = 85,
    val playerTimelinePreview: Boolean = true,
    val playerSmartChapterSkip: Boolean = true,
    val playerAutoSkipOp: Boolean = false,
    val playerAutoSkipEd: Boolean = false,
    val playerAutoSkipRecap: Boolean = false,
    val playerSkipOncePerEp: Boolean = true,
    val playerHighlightFillers: Boolean = true,
    val playerCompletionThresholdPct: Int = 85,

    // 8. Reading Studio (Manga & Novel)
    val readerChromeMode: ReaderChromeMode = ReaderChromeMode.CORE,
    val readerTouchGridEnabled: Boolean = true,
    val readerTouchZones: List<TouchCommand> = defaultTouchZones(),
    val readerCanvasFlow: ReaderCanvasFlow = ReaderCanvasFlow.ENDLESS_ROLL,
    val readerAxis: ReaderAxisMode = ReaderAxisMode.TOP_TO_BOTTOM,
    val readerSpread: ReaderSpreadMode = ReaderSpreadMode.SINGLE,
    val readerSmartStrip: Boolean = false,
    val readerResample: ReaderResampleMode = ReaderResampleMode.BALANCED,
    val readerFillViewport: Boolean = false,
    val readerTrimMargins: Boolean = false,
    val readerGapSpacing: Boolean = true,
    val readerIssueDensity: ReaderDensityMode = ReaderDensityMode.COMFORT,
    val readerAlwaysPageCounter: Boolean = false,
    val readerSeamlessDivider: Boolean = true,
    val readerKeepAwake: Boolean = true,
    val readerEdgePullSwitch: Boolean = true,
    val readerLongPressMenu: Boolean = true,
    val readerAutoCruise: Boolean = false,
    val readerCruiseSpeed: Float = 1.0f,
    val readerVolumeRockerTurn: Boolean = false,
    val readerReverseRocker: Boolean = false,
    val novelTheme: NovelThemePreset = NovelThemePreset.SYSTEM,
    val novelFont: NovelFontPreset = NovelFontPreset.SYSTEM,
    val novelFontSizeSp: Float = 16f,
    val novelLineLeading: Float = 1.6f,
    val novelLetterSpacing: Float = 0f,
    val novelWordSpacing: Float = 0f,
    val novelParagraphGapDp: Float = 16f,
    val novelPaginated: Boolean = false,
    val novelShowProgress: Boolean = true,
    val novelShowClockBattery: Boolean = true,
    val novelTtsEnabled: Boolean = false,
    val novelTtsRate: Float = 1.0f,
    val novelTtsPitch: Float = 1.0f,

    // 9. System / NetShield / Transfer Vault
    val liveFpsOverlay: Boolean = false,
    val preferredRefreshHz: Int = 0, // 0 = auto, or 60/90/120/144/160
    val netUaProfile: UserAgentProfile = UserAgentProfile.DEFAULT,
    val netCustomUa: String = "",
    val netStrictTls: Boolean = true,
    val netDohEnabled: Boolean = false,
    val netDohProvider: DohProviderPreset = DohProviderPreset.CLOUDFLARE,
    val netCustomDohUrl: String = "",
    val netProxyEnabled: Boolean = false,
    val netProxyProtocol: ProxyProtocolMode = ProxyProtocolMode.HTTP,
    val netProxyHost: String = "",
    val netProxyPort: Int = 8080,
    val netProxyUser: String = "",
    val netProxyPass: String = "",
    val dlParallelLimit: Int = 2,
    val dlHlsLanes: Int = 8,
    val dlFileSplitStreams: Int = 6,
    val dlRichNotifications: Boolean = true,
) {
    companion object {
        val DEFAULT_NAV_ORDER = listOf(
            "home", "anime-calendar", "search", "library",
            "manga", "iptv", "stats", "telegram", "extensions", "settings",
        )
        val DEFAULT_DETAIL_SECTIONS = listOf(
            "METADATA", "PRIMARY_CTAS", "UTILITY_BAR", "SYNOPSIS", "TABS",
        )
        val DEFAULT_DETAIL_TABS = listOf(
            "episodes", "details", "cast", "production", "trailer",
        )

        fun defaultHeaderPlacements(): List<HeaderElementPlacement> = listOf(
            HeaderElementPlacement("poster", "Poster Card", 0.50f, 0.24f, 1.0f, true),
            HeaderElementPlacement("badge", "Spotlight Badge", 0.50f, 0.52f, 1.0f, true),
            HeaderElementPlacement("title", "Title Block", 0.50f, 0.62f, 1.0f, true),
            HeaderElementPlacement("overview", "Synopsis Line", 0.50f, 0.74f, 1.0f, true),
            HeaderElementPlacement("cta", "Action Buttons", 0.50f, 0.86f, 1.0f, true),
        )

        fun defaultTouchZones(): List<TouchCommand> = listOf(
            TouchCommand.PREV_PAGE, TouchCommand.PREV_PAGE, TouchCommand.NEXT_PAGE,
            TouchCommand.PREV_PAGE, TouchCommand.TOGGLE_MENU, TouchCommand.NEXT_PAGE,
            TouchCommand.PREV_PAGE, TouchCommand.NEXT_PAGE, TouchCommand.NEXT_PAGE,
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Switchable launcher icons (matched directly to AndroidManifest.xml aliases)
// ─────────────────────────────────────────────────────────────────────────────

data class LauncherIconOption(val id: String, val label: String, val aliasClass: String)

val HIKARI_LAUNCHER_ICONS: List<LauncherIconOption> = listOf(
    LauncherIconOption("default", "Classic", "com.hikari.app.icon.Classic"),
    LauncherIconOption("cine", "Cine", "com.hikari.app.icon.Cine"),
    LauncherIconOption("orbit", "Orbit Play", "com.hikari.app.icon.OrbitPlay"),
    LauncherIconOption("moonstar", "Moon Star", "com.hikari.app.icon.MoonStar"),
    LauncherIconOption("redplay", "Red Play", "com.hikari.app.icon.RedPlay"),
    LauncherIconOption("sakura", "Sakura", "com.hikari.app.icon.Sakura"),
    LauncherIconOption("enso", "Enso Play", "com.hikari.app.icon.EnsoPlay"),
    LauncherIconOption("silverh", "Silver H", "com.hikari.app.icon.SilverH"),
    LauncherIconOption("violet", "Violet Play", "com.hikari.app.icon.VioletPlay"),
    LauncherIconOption("horizon", "Horizon", "com.hikari.app.icon.Horizon"),
    LauncherIconOption("nekomoon", "Neko Moon", "com.hikari.app.icon.NekoMoon"),
    LauncherIconOption("toriimoon", "Torii Moon", "com.hikari.app.icon.ToriiMoon"),
    LauncherIconOption("sakuramoon", "Sakura Moon", "com.hikari.app.icon.SakuraMoon"),
)

// ─────────────────────────────────────────────────────────────────────────────
// Persistent Store
// ─────────────────────────────────────────────────────────────────────────────

object HikariCustomStore {
    private const val FILE_NAME = "hikari_custom_config_v1.json"
    private const val SNAPSHOTS_FILE = "hikari_custom_snapshots_v1.json"

    @Volatile
    private var initialized = false
    private var configFile: File? = null
    private var snapshotsFile: File? = null

    private val _config = MutableStateFlow(HikariCustomConfig())
    val config: StateFlow<HikariCustomConfig> = _config.asStateFlow()

    private val _snapshots = MutableStateFlow<List<StudioSnapshot>>(emptyList())
    val snapshots: StateFlow<List<StudioSnapshot>> = _snapshots.asStateFlow()

    fun current(): HikariCustomConfig = _config.value

    fun init(context: Context) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            val dir = File(context.applicationContext.filesDir, "customization").apply { mkdirs() }
            configFile = File(dir, FILE_NAME)
            snapshotsFile = File(dir, SNAPSHOTS_FILE)
            runCatching {
                val raw = configFile?.takeIf { it.exists() }?.readText()
                if (!raw.isNullOrBlank()) _config.value = fromJson(raw)
            }
            runCatching {
                val raw = snapshotsFile?.takeIf { it.exists() }?.readText()
                if (!raw.isNullOrBlank()) _snapshots.value = parseSnapshots(raw)
            }
            initialized = true
        }
    }

    fun update(transform: (HikariCustomConfig) -> HikariCustomConfig) {
        val next = transform(_config.value)
        _config.value = next
        persist(next)
    }

    fun resetAll() {
        val fresh = HikariCustomConfig()
        _config.value = fresh
        persist(fresh)
    }

    fun applyBuildPreset(preset: StudioBuildPreset) {
        update { c ->
            when (preset) {
                StudioBuildPreset.CINEMA_SPOTLIGHT -> c.copy(
                    homeStyle = HomeInterfaceStyle.SPOTLIGHT_SIMPLE,
                    detailStyle = DetailPageStyle.MODERN,
                    heroHeaderHeightDp = 560,
                    liquidGlassUi = true,
                    paletteSource = PaletteSourceMode.CUSTOM_HEX,
                    customAccentHex = preset.accentHex,
                    oledPitchBlack = false,
                    ambientBloomIntensity = 0.45f,
                    posterPreset = PosterCardStylePreset.GALLERY_CLASSIC,
                    posterGlow = true,
                    highlightedCarousel = true,
                    carouselPreset = CarouselStylePreset.AIR_PARALLAX,
                    cardRoundnessDp = 18,
                    glowMultiplier = 1.2f,
                )
                StudioBuildPreset.ANGLED_FAN -> c.copy(
                    homeStyle = HomeInterfaceStyle.MODERN_HUB,
                    detailStyle = DetailPageStyle.MODERN,
                    heroHeaderHeightDp = 520,
                    liquidGlassUi = true,
                    paletteSource = PaletteSourceMode.CUSTOM_HEX,
                    customAccentHex = preset.accentHex,
                    carouselPreset = CarouselStylePreset.ANGLED_FAN,
                    cardRoundnessDp = 22,
                    radiusMultiplier = 1.2f,
                    posterPreset = PosterCardStylePreset.EDITORIAL_3_4,
                )
                StudioBuildPreset.AURA_GLASS -> c.copy(
                    homeStyle = HomeInterfaceStyle.AURA_GLASS,
                    detailStyle = DetailPageStyle.MODERN,
                    heroHeaderHeightDp = 580,
                    liquidGlassUi = true,
                    paletteSource = PaletteSourceMode.CUSTOM_HEX,
                    customAccentHex = preset.accentHex,
                    ambientBloomIntensity = 0.55f,
                    navTranslucent = true,
                    stageGlassCards = true,
                    stageBlurAmountPx = 28,
                    blurMultiplier = 1.25f,
                    posterGlow = true,
                )
                StudioBuildPreset.OLED_MINIMAL -> c.copy(
                    homeStyle = HomeInterfaceStyle.CLASSIC,
                    detailStyle = DetailPageStyle.CLASSIC,
                    heroHeaderHeightDp = 420,
                    liquidGlassUi = false,
                    paletteSource = PaletteSourceMode.CUSTOM_HEX,
                    customAccentHex = preset.accentHex,
                    oledPitchBlack = true,
                    detailOled = true,
                    ambientBloomIntensity = 0f,
                    filmGrainEnabled = false,
                    posterGlow = false,
                    settingsRowStyle = SettingsRowPreset.MINIMAL_LIST,
                    cardRoundnessDp = 10,
                )
                StudioBuildPreset.NEON_CYBER -> c.copy(
                    homeStyle = HomeInterfaceStyle.MODERN_HUB,
                    detailStyle = DetailPageStyle.MODERN,
                    heroHeaderHeightDp = 540,
                    liquidGlassUi = true,
                    paletteSource = PaletteSourceMode.CUSTOM_HEX,
                    customAccentHex = preset.accentHex,
                    oledPitchBlack = true,
                    ambientBloomIntensity = 0.7f,
                    filmGrainEnabled = true,
                    filmGrainAlpha = 0.06f,
                    posterGlow = true,
                    glowMultiplier = 1.6f,
                    logoMotionStyle = LogoMotionMode.SHIMMER,
                )
                StudioBuildPreset.CLASSIC_CLEAN -> c.copy(
                    homeStyle = HomeInterfaceStyle.DEFAULT,
                    detailStyle = DetailPageStyle.CLASSIC,
                    heroHeaderHeightDp = 400,
                    liquidGlassUi = false,
                    paletteSource = PaletteSourceMode.DEFAULT,
                    oledPitchBlack = false,
                    filmGrainEnabled = false,
                    ambientBloomIntensity = 0f,
                    blurMultiplier = 0f,
                    posterGlow = false,
                    cardRoundnessDp = 12,
                )
            }
        }
    }

    fun effectiveUserAgent(): String? {
        val c = _config.value
        return when (c.netUaProfile) {
            UserAgentProfile.DEFAULT -> null
            UserAgentProfile.CUSTOM -> c.netCustomUa.trim().takeIf { it.isNotBlank() }
            else -> c.netUaProfile.ua
        }
    }

    fun parseHexColor(hex: String, fallback: Color = Color(0xFFB98CFF)): Color = runCatching {
        val clean = hex.trim().removePrefix("#")
        val value = when (clean.length) {
            6 -> 0xFF000000L or clean.toLong(16)
            8 -> clean.toLong(16)
            else -> return fallback
        }
        Color(value)
    }.getOrDefault(fallback)

    fun switchLauncherIcon(context: Context, selected: LauncherIconOption): Boolean = runCatching {
        val pm = context.packageManager
        val pkg = context.packageName
        // Enable selected alias first so the launcher always sees an active entry
        pm.setComponentEnabledSetting(
            ComponentName(pkg, selected.aliasClass),
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
            PackageManager.DONT_KILL_APP,
        )
        for (opt in HIKARI_LAUNCHER_ICONS) {
            if (opt.aliasClass == selected.aliasClass) continue
            pm.setComponentEnabledSetting(
                ComponentName(pkg, opt.aliasClass),
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.DONT_KILL_APP,
            )
        }
        true
    }.getOrDefault(false)

    // ── Snapshots ────────────────────────────────────────────────────────────

    fun saveSnapshot(name: String): StudioSnapshot {
        val snap = StudioSnapshot(
            name = name.trim().ifBlank { "Build ${_snapshots.value.size + 1}" },
            configJson = exportJson(),
        )
        val next = listOf(snap) + _snapshots.value
        _snapshots.value = next
        persistSnapshots(next)
        return snap
    }

    fun loadSnapshot(snapshot: StudioSnapshot) {
        importJson(snapshot.configJson)
    }

    fun deleteSnapshot(id: String) {
        val next = _snapshots.value.filterNot { it.id == id }
        _snapshots.value = next
        persistSnapshots(next)
    }

    // ── JSON Persistence ─────────────────────────────────────────────────────

    fun exportJson(cfg: HikariCustomConfig = _config.value): String = JSONObject().apply {
        put("homeStyle", cfg.homeStyle.name)
        put("detailStyle", cfg.detailStyle.name)
        put("heroHeaderHeightDp", cfg.heroHeaderHeightDp)
        put("liquidGlassUi", cfg.liquidGlassUi)
        put("tvHomeLayout", cfg.tvHomeLayout.name)
        put("tvCardLayout", cfg.tvCardLayout.name)
        put("tvSettingsStyle", cfg.tvSettingsStyle.name)
        put("tvPosterScalePercent", cfg.tvPosterScalePercent)

        put("paletteSource", cfg.paletteSource.name)
        put("customAccentHex", cfg.customAccentHex)
        put("oledPitchBlack", cfg.oledPitchBlack)
        put("tonalHarmony", cfg.tonalHarmony.name)
        put("ambientBloomIntensity", cfg.ambientBloomIntensity.toDouble())
        put("filmGrainEnabled", cfg.filmGrainEnabled)
        put("filmGrainAlpha", cfg.filmGrainAlpha.toDouble())
        put("logoMotionStyle", cfg.logoMotionStyle.name)
        put("customAppTitle", cfg.customAppTitle)
        put("stageBlurAmountPx", cfg.stageBlurAmountPx)
        put("stageBrightnessPercent", cfg.stageBrightnessPercent)
        put("stageGlassCards", cfg.stageGlassCards)

        put("navTabOrder", JSONArray(cfg.navTabOrder))
        put("navHiddenTabs", JSONArray(cfg.navHiddenTabs.toList()))
        put("navBarScale", cfg.navBarScale.toDouble())
        put("navBottomMarginDp", cfg.navBottomMarginDp)
        put("navTranslucent", cfg.navTranslucent)
        put("resumeShelfStyle", cfg.resumeShelfStyle.name)
        put("carouselPreset", cfg.carouselPreset.name)
        put("carouselMotion", cfg.carouselMotion)
        put("settingsRowStyle", cfg.settingsRowStyle.name)
        put("iconShape", cfg.iconShape.name)
        put("glowMultiplier", cfg.glowMultiplier.toDouble())
        put("radiusMultiplier", cfg.radiusMultiplier.toDouble())
        put("blurMultiplier", cfg.blurMultiplier.toDouble())
        put("cardRoundnessDp", cfg.cardRoundnessDp)
        put("animationSpeedMultiplier", cfg.animationSpeedMultiplier.toDouble())
        put("disableAnimations", cfg.disableAnimations)
        put("immersiveFullscreen", cfg.immersiveFullscreen)

        put("posterPreset", cfg.posterPreset.name)
        put("posterScalePercent", cfg.posterScalePercent)
        put("posterTitleMaxLines", cfg.posterTitleMaxLines)
        put("showPosterTitles", cfg.showPosterTitles)
        put("showRatingBadge", cfg.showRatingBadge)
        put("showProviderBadge", cfg.showProviderBadge)
        put("posterGlow", cfg.posterGlow)
        put("highlightedCarousel", cfg.highlightedCarousel)

        put("detailSectionOrder", JSONArray(cfg.detailSectionOrder))
        put("hiddenDetailSections", JSONArray(cfg.hiddenDetailSections.toList()))
        put("detailTabOrder", JSONArray(cfg.detailTabOrder))
        put("detailBlurAmountPx", cfg.detailBlurAmountPx)
        put("detailBackdropBrightness", cfg.detailBackdropBrightness)
        put("detailOled", cfg.detailOled)
        put("detailUsePosterColor", cfg.detailUsePosterColor)
        put("detailActionIconSizeDp", cfg.detailActionIconSizeDp)
        put("detailActionIconShape", cfg.detailActionIconShape.name)

        put("headerSideCropFraction", cfg.headerSideCropFraction.toDouble())
        put("headerBadgeText", cfg.headerBadgeText)
        put("headerPlacements", JSONArray().apply {
            cfg.headerPlacements.forEach { p ->
                put(JSONObject().apply {
                    put("id", p.id)
                    put("label", p.label)
                    put("x", p.xFraction.toDouble())
                    put("y", p.yFraction.toDouble())
                    put("scale", p.scale.toDouble())
                    put("visible", p.visible)
                })
            }
        })

        put("playerHudPreset", cfg.playerHudPreset.name)
        put("playerCustomAccentHex", cfg.playerCustomAccentHex)
        put("playerSavedThemes", JSONArray().apply {
            cfg.playerSavedThemes.forEach { t ->
                put(JSONObject().apply {
                    put("id", t.id)
                    put("name", t.name)
                    put("accentHex", t.accentHex)
                    put("surfaceHex", t.surfaceHex)
                    put("rawJson", t.rawJson)
                })
            }
        })
        put("playerSwipeStyle", cfg.playerSwipeStyle.name)
        put("playerSeekTrackStyle", cfg.playerSeekTrackStyle.name)
        put("playerBrightnessZonePct", cfg.playerBrightnessZonePct)
        put("playerCenterZonePct", cfg.playerCenterZonePct)
        put("playerVolumeZonePct", cfg.playerVolumeZonePct)
        put("playerEdgeSwipe", cfg.playerEdgeSwipe)
        put("playerHoldBoostEnabled", cfg.playerHoldBoostEnabled)
        put("playerHoldBoostSpeed", cfg.playerHoldBoostSpeed.toDouble())
        put("playerDoubleTapJumpSec", cfg.playerDoubleTapJumpSec)
        put("playerBurstJumpSec", cfg.playerBurstJumpSec)
        put("playerTimelinePreview", cfg.playerTimelinePreview)
        put("playerSmartChapterSkip", cfg.playerSmartChapterSkip)
        put("playerAutoSkipOp", cfg.playerAutoSkipOp)
        put("playerAutoSkipEd", cfg.playerAutoSkipEd)
        put("playerAutoSkipRecap", cfg.playerAutoSkipRecap)
        put("playerSkipOncePerEp", cfg.playerSkipOncePerEp)
        put("playerHighlightFillers", cfg.playerHighlightFillers)
        put("playerCompletionThresholdPct", cfg.playerCompletionThresholdPct)

        put("readerChromeMode", cfg.readerChromeMode.name)
        put("readerTouchGridEnabled", cfg.readerTouchGridEnabled)
        put("readerTouchZones", JSONArray(cfg.readerTouchZones.map { it.name }))
        put("readerCanvasFlow", cfg.readerCanvasFlow.name)
        put("readerAxis", cfg.readerAxis.name)
        put("readerSpread", cfg.readerSpread.name)
        put("readerSmartStrip", cfg.readerSmartStrip)
        put("readerResample", cfg.readerResample.name)
        put("readerFillViewport", cfg.readerFillViewport)
        put("readerTrimMargins", cfg.readerTrimMargins)
        put("readerGapSpacing", cfg.readerGapSpacing)
        put("readerIssueDensity", cfg.readerIssueDensity.name)
        put("readerAlwaysPageCounter", cfg.readerAlwaysPageCounter)
        put("readerSeamlessDivider", cfg.readerSeamlessDivider)
        put("readerKeepAwake", cfg.readerKeepAwake)
        put("readerEdgePullSwitch", cfg.readerEdgePullSwitch)
        put("readerLongPressMenu", cfg.readerLongPressMenu)
        put("readerAutoCruise", cfg.readerAutoCruise)
        put("readerCruiseSpeed", cfg.readerCruiseSpeed.toDouble())
        put("readerVolumeRockerTurn", cfg.readerVolumeRockerTurn)
        put("readerReverseRocker", cfg.readerReverseRocker)
        put("novelTheme", cfg.novelTheme.name)
        put("novelFont", cfg.novelFont.name)
        put("novelFontSizeSp", cfg.novelFontSizeSp.toDouble())
        put("novelLineLeading", cfg.novelLineLeading.toDouble())
        put("novelLetterSpacing", cfg.novelLetterSpacing.toDouble())
        put("novelWordSpacing", cfg.novelWordSpacing.toDouble())
        put("novelParagraphGapDp", cfg.novelParagraphGapDp.toDouble())
        put("novelPaginated", cfg.novelPaginated)
        put("novelShowProgress", cfg.novelShowProgress)
        put("novelShowClockBattery", cfg.novelShowClockBattery)
        put("novelTtsEnabled", cfg.novelTtsEnabled)
        put("novelTtsRate", cfg.novelTtsRate.toDouble())
        put("novelTtsPitch", cfg.novelTtsPitch.toDouble())

        put("liveFpsOverlay", cfg.liveFpsOverlay)
        put("preferredRefreshHz", cfg.preferredRefreshHz)
        put("netUaProfile", cfg.netUaProfile.name)
        put("netCustomUa", cfg.netCustomUa)
        put("netStrictTls", cfg.netStrictTls)
        put("netDohEnabled", cfg.netDohEnabled)
        put("netDohProvider", cfg.netDohProvider.name)
        put("netCustomDohUrl", cfg.netCustomDohUrl)
        put("netProxyEnabled", cfg.netProxyEnabled)
        put("netProxyProtocol", cfg.netProxyProtocol.name)
        put("netProxyHost", cfg.netProxyHost)
        put("netProxyPort", cfg.netProxyPort)
        put("netProxyUser", cfg.netProxyUser)
        put("netProxyPass", cfg.netProxyPass)
        put("dlParallelLimit", cfg.dlParallelLimit)
        put("dlHlsLanes", cfg.dlHlsLanes)
        put("dlFileSplitStreams", cfg.dlFileSplitStreams)
        put("dlRichNotifications", cfg.dlRichNotifications)
    }.toString(2)

    fun importJson(raw: String): Boolean = runCatching {
        val next = fromJson(raw)
        _config.value = next
        persist(next)
        true
    }.getOrDefault(false)

    private inline fun <reified E : Enum<E>> JSONObject.optEnum(key: String, def: E): E =
        runCatching { enumValueOf<E>(optString(key, def.name)) }.getOrDefault(def)

    private fun JSONObject.optStringList(key: String, def: List<String>): List<String> {
        val arr = optJSONArray(key) ?: return def
        return (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { s -> s.isNotBlank() } }
            .ifEmpty { def }
    }

    private fun fromJson(raw: String): HikariCustomConfig {
        val o = JSONObject(raw)
        val d = HikariCustomConfig()
        val placementsArr = o.optJSONArray("headerPlacements")
        val placements = if (placementsArr != null && placementsArr.length() > 0) {
            (0 until placementsArr.length()).mapNotNull { i ->
                val p = placementsArr.optJSONObject(i) ?: return@mapNotNull null
                HeaderElementPlacement(
                    id = p.optString("id"),
                    label = p.optString("label"),
                    xFraction = p.optDouble("x", 0.5).toFloat().coerceIn(0f, 1f),
                    yFraction = p.optDouble("y", 0.5).toFloat().coerceIn(0f, 1f),
                    scale = p.optDouble("scale", 1.0).toFloat().coerceIn(0.6f, 1.6f),
                    visible = p.optBoolean("visible", true),
                )
            }.ifEmpty { HikariCustomConfig.defaultHeaderPlacements() }
        } else {
            HikariCustomConfig.defaultHeaderPlacements()
        }
        val themesArr = o.optJSONArray("playerSavedThemes")
        val themes = if (themesArr != null) {
            (0 until themesArr.length()).mapNotNull { i ->
                val t = themesArr.optJSONObject(i) ?: return@mapNotNull null
                CustomPlayerThemeEntry(
                    id = t.optString("id").ifBlank { UUID.randomUUID().toString().take(8) },
                    name = t.optString("name", "Custom Theme"),
                    accentHex = t.optString("accentHex", "#B98CFF"),
                    surfaceHex = t.optString("surfaceHex", "#141821"),
                    rawJson = t.optString("rawJson", ""),
                )
            }
        } else emptyList()
        val zonesArr = o.optJSONArray("readerTouchZones")
        val zones = if (zonesArr != null && zonesArr.length() == 9) {
            (0 until 9).map { i ->
                runCatching { TouchCommand.valueOf(zonesArr.optString(i)) }.getOrDefault(TouchCommand.TOGGLE_MENU)
            }
        } else HikariCustomConfig.defaultTouchZones()

        return HikariCustomConfig(
            homeStyle = o.optEnum("homeStyle", d.homeStyle),
            detailStyle = o.optEnum("detailStyle", d.detailStyle),
            heroHeaderHeightDp = o.optInt("heroHeaderHeightDp", d.heroHeaderHeightDp).coerceIn(320, 720),
            liquidGlassUi = o.optBoolean("liquidGlassUi", d.liquidGlassUi),
            tvHomeLayout = o.optEnum("tvHomeLayout", d.tvHomeLayout),
            tvCardLayout = o.optEnum("tvCardLayout", d.tvCardLayout),
            tvSettingsStyle = o.optEnum("tvSettingsStyle", d.tvSettingsStyle),
            tvPosterScalePercent = o.optInt("tvPosterScalePercent", d.tvPosterScalePercent).coerceIn(70, 150),

            paletteSource = o.optEnum("paletteSource", d.paletteSource),
            customAccentHex = o.optString("customAccentHex", d.customAccentHex),
            oledPitchBlack = o.optBoolean("oledPitchBlack", d.oledPitchBlack),
            tonalHarmony = o.optEnum("tonalHarmony", d.tonalHarmony),
            ambientBloomIntensity = o.optDouble("ambientBloomIntensity", d.ambientBloomIntensity.toDouble()).toFloat().coerceIn(0f, 1f),
            filmGrainEnabled = o.optBoolean("filmGrainEnabled", d.filmGrainEnabled),
            filmGrainAlpha = o.optDouble("filmGrainAlpha", d.filmGrainAlpha.toDouble()).toFloat().coerceIn(0.01f, 0.15f),
            logoMotionStyle = o.optEnum("logoMotionStyle", d.logoMotionStyle),
            customAppTitle = o.optString("customAppTitle", d.customAppTitle).ifBlank { "Hikari" },
            stageBlurAmountPx = o.optInt("stageBlurAmountPx", d.stageBlurAmountPx).coerceIn(0, 48),
            stageBrightnessPercent = o.optInt("stageBrightnessPercent", d.stageBrightnessPercent).coerceIn(30, 100),
            stageGlassCards = o.optBoolean("stageGlassCards", d.stageGlassCards),

            navTabOrder = o.optStringList("navTabOrder", d.navTabOrder),
            navHiddenTabs = o.optStringList("navHiddenTabs", emptyList()).toSet(),
            navBarScale = o.optDouble("navBarScale", d.navBarScale.toDouble()).toFloat().coerceIn(0.8f, 1.2f),
            navBottomMarginDp = o.optInt("navBottomMarginDp", d.navBottomMarginDp).coerceIn(0, 40),
            navTranslucent = o.optBoolean("navTranslucent", d.navTranslucent),
            resumeShelfStyle = o.optEnum("resumeShelfStyle", d.resumeShelfStyle),
            carouselPreset = o.optEnum("carouselPreset", d.carouselPreset),
            carouselMotion = o.optBoolean("carouselMotion", d.carouselMotion),
            settingsRowStyle = o.optEnum("settingsRowStyle", d.settingsRowStyle),
            iconShape = o.optEnum("iconShape", d.iconShape),
            glowMultiplier = o.optDouble("glowMultiplier", d.glowMultiplier.toDouble()).toFloat().coerceIn(0f, 2f),
            radiusMultiplier = o.optDouble("radiusMultiplier", d.radiusMultiplier.toDouble()).toFloat().coerceIn(0.5f, 1.8f),
            blurMultiplier = o.optDouble("blurMultiplier", d.blurMultiplier.toDouble()).toFloat().coerceIn(0f, 2f),
            cardRoundnessDp = o.optInt("cardRoundnessDp", d.cardRoundnessDp).coerceIn(0, 32),
            animationSpeedMultiplier = o.optDouble("animationSpeedMultiplier", d.animationSpeedMultiplier.toDouble()).toFloat().coerceIn(0.5f, 2f),
            disableAnimations = o.optBoolean("disableAnimations", d.disableAnimations),
            immersiveFullscreen = o.optBoolean("immersiveFullscreen", d.immersiveFullscreen),

            posterPreset = o.optEnum("posterPreset", d.posterPreset),
            posterScalePercent = o.optInt("posterScalePercent", d.posterScalePercent).coerceIn(75, 135),
            posterTitleMaxLines = o.optInt("posterTitleMaxLines", d.posterTitleMaxLines).coerceIn(1, 3),
            showPosterTitles = o.optBoolean("showPosterTitles", d.showPosterTitles),
            showRatingBadge = o.optBoolean("showRatingBadge", d.showRatingBadge),
            showProviderBadge = o.optBoolean("showProviderBadge", d.showProviderBadge),
            posterGlow = o.optBoolean("posterGlow", d.posterGlow),
            highlightedCarousel = o.optBoolean("highlightedCarousel", d.highlightedCarousel),

            detailSectionOrder = o.optStringList("detailSectionOrder", d.detailSectionOrder),
            hiddenDetailSections = o.optStringList("hiddenDetailSections", emptyList()).toSet(),
            detailTabOrder = o.optStringList("detailTabOrder", d.detailTabOrder),
            detailBlurAmountPx = o.optInt("detailBlurAmountPx", d.detailBlurAmountPx).coerceIn(0, 48),
            detailBackdropBrightness = o.optInt("detailBackdropBrightness", d.detailBackdropBrightness).coerceIn(30, 100),
            detailOled = o.optBoolean("detailOled", d.detailOled),
            detailUsePosterColor = o.optBoolean("detailUsePosterColor", d.detailUsePosterColor),
            detailActionIconSizeDp = o.optInt("detailActionIconSizeDp", d.detailActionIconSizeDp).coerceIn(16, 32),
            detailActionIconShape = o.optEnum("detailActionIconShape", d.detailActionIconShape),

            headerSideCropFraction = o.optDouble("headerSideCropFraction", d.headerSideCropFraction.toDouble()).toFloat().coerceIn(0f, 0.25f),
            headerBadgeText = o.optString("headerBadgeText", d.headerBadgeText),
            headerPlacements = placements,

            playerHudPreset = o.optEnum("playerHudPreset", d.playerHudPreset),
            playerCustomAccentHex = o.optString("playerCustomAccentHex", d.playerCustomAccentHex),
            playerSavedThemes = themes,
            playerSwipeStyle = o.optEnum("playerSwipeStyle", d.playerSwipeStyle),
            playerSeekTrackStyle = o.optEnum("playerSeekTrackStyle", d.playerSeekTrackStyle),
            playerBrightnessZonePct = o.optInt("playerBrightnessZonePct", d.playerBrightnessZonePct).coerceIn(15, 45),
            playerCenterZonePct = o.optInt("playerCenterZonePct", d.playerCenterZonePct).coerceIn(10, 60),
            playerVolumeZonePct = o.optInt("playerVolumeZonePct", d.playerVolumeZonePct).coerceIn(15, 45),
            playerEdgeSwipe = o.optBoolean("playerEdgeSwipe", d.playerEdgeSwipe),
            playerHoldBoostEnabled = o.optBoolean("playerHoldBoostEnabled", d.playerHoldBoostEnabled),
            playerHoldBoostSpeed = o.optDouble("playerHoldBoostSpeed", d.playerHoldBoostSpeed.toDouble()).toFloat().coerceIn(1.25f, 4.0f),
            playerDoubleTapJumpSec = o.optInt("playerDoubleTapJumpSec", d.playerDoubleTapJumpSec).coerceIn(5, 30),
            playerBurstJumpSec = o.optInt("playerBurstJumpSec", d.playerBurstJumpSec).coerceIn(30, 120),
            playerTimelinePreview = o.optBoolean("playerTimelinePreview", d.playerTimelinePreview),
            playerSmartChapterSkip = o.optBoolean("playerSmartChapterSkip", d.playerSmartChapterSkip),
            playerAutoSkipOp = o.optBoolean("playerAutoSkipOp", d.playerAutoSkipOp),
            playerAutoSkipEd = o.optBoolean("playerAutoSkipEd", d.playerAutoSkipEd),
            playerAutoSkipRecap = o.optBoolean("playerAutoSkipRecap", d.playerAutoSkipRecap),
            playerSkipOncePerEp = o.optBoolean("playerSkipOncePerEp", d.playerSkipOncePerEp),
            playerHighlightFillers = o.optBoolean("playerHighlightFillers", d.playerHighlightFillers),
            playerCompletionThresholdPct = o.optInt("playerCompletionThresholdPct", d.playerCompletionThresholdPct).coerceIn(60, 98),

            readerChromeMode = o.optEnum("readerChromeMode", d.readerChromeMode),
            readerTouchGridEnabled = o.optBoolean("readerTouchGridEnabled", d.readerTouchGridEnabled),
            readerTouchZones = zones,
            readerCanvasFlow = o.optEnum("readerCanvasFlow", d.readerCanvasFlow),
            readerAxis = o.optEnum("readerAxis", d.readerAxis),
            readerSpread = o.optEnum("readerSpread", d.readerSpread),
            readerSmartStrip = o.optBoolean("readerSmartStrip", d.readerSmartStrip),
            readerResample = o.optEnum("readerResample", d.readerResample),
            readerFillViewport = o.optBoolean("readerFillViewport", d.readerFillViewport),
            readerTrimMargins = o.optBoolean("readerTrimMargins", d.readerTrimMargins),
            readerGapSpacing = o.optBoolean("readerGapSpacing", d.readerGapSpacing),
            readerIssueDensity = o.optEnum("readerIssueDensity", d.readerIssueDensity),
            readerAlwaysPageCounter = o.optBoolean("readerAlwaysPageCounter", d.readerAlwaysPageCounter),
            readerSeamlessDivider = o.optBoolean("readerSeamlessDivider", d.readerSeamlessDivider),
            readerKeepAwake = o.optBoolean("readerKeepAwake", d.readerKeepAwake),
            readerEdgePullSwitch = o.optBoolean("readerEdgePullSwitch", d.readerEdgePullSwitch),
            readerLongPressMenu = o.optBoolean("readerLongPressMenu", d.readerLongPressMenu),
            readerAutoCruise = o.optBoolean("readerAutoCruise", d.readerAutoCruise),
            readerCruiseSpeed = o.optDouble("readerCruiseSpeed", d.readerCruiseSpeed.toDouble()).toFloat().coerceIn(0.3f, 3.0f),
            readerVolumeRockerTurn = o.optBoolean("readerVolumeRockerTurn", d.readerVolumeRockerTurn),
            readerReverseRocker = o.optBoolean("readerReverseRocker", d.readerReverseRocker),
            novelTheme = o.optEnum("novelTheme", d.novelTheme),
            novelFont = o.optEnum("novelFont", d.novelFont),
            novelFontSizeSp = o.optDouble("novelFontSizeSp", d.novelFontSizeSp.toDouble()).toFloat().coerceIn(11f, 32f),
            novelLineLeading = o.optDouble("novelLineLeading", d.novelLineLeading.toDouble()).toFloat().coerceIn(1.1f, 2.4f),
            novelLetterSpacing = o.optDouble("novelLetterSpacing", d.novelLetterSpacing.toDouble()).toFloat().coerceIn(-0.5f, 4f),
            novelWordSpacing = o.optDouble("novelWordSpacing", d.novelWordSpacing.toDouble()).toFloat().coerceIn(0f, 8f),
            novelParagraphGapDp = o.optDouble("novelParagraphGapDp", d.novelParagraphGapDp.toDouble()).toFloat().coerceIn(4f, 40f),
            novelPaginated = o.optBoolean("novelPaginated", d.novelPaginated),
            novelShowProgress = o.optBoolean("novelShowProgress", d.novelShowProgress),
            novelShowClockBattery = o.optBoolean("novelShowClockBattery", d.novelShowClockBattery),
            novelTtsEnabled = o.optBoolean("novelTtsEnabled", d.novelTtsEnabled),
            novelTtsRate = o.optDouble("novelTtsRate", d.novelTtsRate.toDouble()).toFloat().coerceIn(0.5f, 2.5f),
            novelTtsPitch = o.optDouble("novelTtsPitch", d.novelTtsPitch.toDouble()).toFloat().coerceIn(0.5f, 2.0f),

            liveFpsOverlay = o.optBoolean("liveFpsOverlay", d.liveFpsOverlay),
            preferredRefreshHz = o.optInt("preferredRefreshHz", d.preferredRefreshHz),
            netUaProfile = o.optEnum("netUaProfile", d.netUaProfile),
            netCustomUa = o.optString("netCustomUa", d.netCustomUa),
            netStrictTls = o.optBoolean("netStrictTls", d.netStrictTls),
            netDohEnabled = o.optBoolean("netDohEnabled", d.netDohEnabled),
            netDohProvider = o.optEnum("netDohProvider", d.netDohProvider),
            netCustomDohUrl = o.optString("netCustomDohUrl", d.netCustomDohUrl),
            netProxyEnabled = o.optBoolean("netProxyEnabled", d.netProxyEnabled),
            netProxyProtocol = o.optEnum("netProxyProtocol", d.netProxyProtocol),
            netProxyHost = o.optString("netProxyHost", d.netProxyHost),
            netProxyPort = o.optInt("netProxyPort", d.netProxyPort).coerceIn(1, 65535),
            netProxyUser = o.optString("netProxyUser", d.netProxyUser),
            netProxyPass = o.optString("netProxyPass", d.netProxyPass),
            dlParallelLimit = o.optInt("dlParallelLimit", d.dlParallelLimit).coerceIn(1, 8),
            dlHlsLanes = o.optInt("dlHlsLanes", d.dlHlsLanes).coerceIn(1, 16),
            dlFileSplitStreams = o.optInt("dlFileSplitStreams", d.dlFileSplitStreams).coerceIn(1, 16),
            dlRichNotifications = o.optBoolean("dlRichNotifications", d.dlRichNotifications),
        )
    }

    private fun parseSnapshots(raw: String): List<StudioSnapshot> = runCatching {
        val arr = JSONArray(raw)
        (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            StudioSnapshot(
                id = o.optString("id").ifBlank { UUID.randomUUID().toString().take(8) },
                name = o.optString("name", "Saved Build"),
                savedAtMs = o.optLong("savedAtMs", System.currentTimeMillis()),
                configJson = o.optString("configJson", ""),
            )
        }.filter { it.configJson.isNotBlank() }
    }.getOrDefault(emptyList())

    private fun persist(cfg: HikariCustomConfig) {
        val f = configFile ?: return
        runCatching { f.writeText(exportJson(cfg)) }
    }

    private fun persistSnapshots(list: List<StudioSnapshot>) {
        val f = snapshotsFile ?: return
        runCatching {
            val arr = JSONArray()
            list.forEach { s ->
                arr.put(JSONObject().apply {
                    put("id", s.id)
                    put("name", s.name)
                    put("savedAtMs", s.savedAtMs)
                    put("configJson", s.configJson)
                })
            }
            f.writeText(arr.toString())
        }
    }
}
