package com.hikari.app.customization

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Build
import androidx.core.content.ContextCompat
import com.hikari.app.R
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

// ─────────────────────────────────────────────────────────────────────────────
// Enums (every option maps to real runtime behavior on Normal & Premium UI)
// ─────────────────────────────────────────────────────────────────────────────

enum class HomeInterfaceStyle(val label: String, val subtitle: String) {
    DEFAULT("Hikari Default", "Use your selected Hikari hero banner"),
    SPOTLIGHT_SIMPLE("Spotlight Simple", "Centered Spotlight hero layout"),
    AURA_GLASS("Aura Glass", "Full-bleed Immersive 2 hero & action pills"),
    MODERN_HUB("Modern Hub", "Tall cinematic Immersive banner"),
    CLASSIC("Classic", "Compact strip banner without overview text"),
}

enum class HomeUiTemplate(val label: String, val subtitle: String) {
    CLASSIC("Classic Feed", "Default hero banner & horizontal shelves"),
    MAGAZINE_FEED("Magazine", "Wide editorial story cards with synopsis"),
    CINEMA_WALL("Cinema Wall", "Edge-to-edge 3-column tall poster wall"),
    STREAMING_HUB("Streaming Hub", "Top-10 ranked carousel & pill shelves"),
    SPOTLIGHT_DECK("Spotlight Deck", "Split hero card + quick-play poster decks"),
    MINIMAL_INDEX("Minimal Index", "Compact hairline list rows & high density"),
    BENTO_GRID("Bento Grid", "Mixed-span mosaic tiles & featured hero block"),
    REEL_SCROLL("Reel Scroll", "Full-bleed vertical cinematic story cards"),
    CHANNEL_GUIDE("Channel Guide", "Time-column TV guide grid of shelves"),
    CARD_STACK("Card Stack", "Overlapping swipe decks with focus card"),
    SPLIT_TICKER("Split Ticker", "Two-pane index rail & rolling detail feed"),
}

enum class DetailUiTemplate(val label: String, val subtitle: String) {
    CLASSIC("Classic Detail", "Default Hikari detail page layout"),
    CINEMA_THEATER("Cinema Theater", "Centered stage & glowing full Play bar"),
    POSTER_SPLIT("Poster Split", "Left poster + right title & action stack"),
    EDITORIAL_DOSSIER("Editorial", "Magazine masthead, rule & dossier grid"),
    GLASS_SHEET("Glass Sheet", "Backdrop behind floating rounded glass card"),
    COMPACT_STUDIO("Compact Studio", "Play + episodes visible above the fold"),
}

enum class DetailBackdropMode(val label: String, val subtitle: String) {
    TEMPLATE_DEFAULT("Layout default", "Use the selected detail layout's backdrop"),
    WIDE("Wide banner", "16:9 TMDB backdrop fading into the page"),
    SIDE("Art + poster", "Wide backdrop with poster beside it"),
    TALL("Tall cinematic", "Tall 3:4 artwork across the top"),
    POSTER("Poster only", "Centered poster over blurred backdrop"),
    PLAIN("No art", "Start directly at the title"),
}

enum class RatingUiPreset(val label: String, val subtitle: String) {
    CLASSIC_PILLS("Classic Pills", "Wrapping bordered pills — no right-edge clip"),
    STAT_TILES("Stat Tiles", "Equal-width vertical glass score cards"),
    UNIFIED_BAR("Unified Bar", "One segmented capsule with hairline dividers"),
    CIRCULAR_RINGS("Circular Rings", "Gauge arc ring around each score"),
    EDITORIAL_SPLIT("Editorial", "Borderless bold numbers & micro tags"),
    STACKED_METERS("Meter Bars", "2-column compact rows with fill bars"),
}

enum class SeasonUiPreset(val label: String, val subtitle: String) {
    POSTER_CARDS("Poster Cards", "Nuvio-style horizontal 2:3 season posters"),
    COMPACT_CHIPS("Pill Strip", "Rounded horizontal pills with episode counts"),
    BANNER_CARDS("Wide Banner", "16:9 translucent cards with watermark label"),
    SEGMENTED_TABS("Underline Tabs", "Clean editorial tabs with active bottom bar"),
    NUMBER_RAIL("Index Rail", "Compact numbered squares (01, 02, SP)"),
    DROPDOWN_BAR("Dropdown Bar", "Sleek single row with jump-to-season menu"),
}

enum class MangaUiTemplate(val label: String, val subtitle: String) {
    CLASSIC("Classic Manga", "Default browse list & grid"),
    SHELF_DECK("Shelf Deck", "Featured horizontal decks & pills"),
    COVER_GRID("Cover Wall", "Dense 2/3-col cover cards"),
    EDITORIAL_MAG("Editorial", "Masthead & hairline chapter index"),
    GLASS_CARDS("Glass Studio", "Frosted elevated extension cards"),
    COMPACT_INDEX("Compact Index", "High-density minimal list rows"),
}

enum class TelegramUiTemplate(val label: String, val subtitle: String) {
    CLASSIC("Classic Telegram", "Default channel & file lists"),
    CHANNEL_GRID("Channel Grid", "2-column visual channel cards"),
    FEED_STREAM("Feed Stream", "Wide editorial media cards"),
    COMPACT_INBOX("Compact Inbox", "Dense messaging-style rows"),
    MEDIA_MOSAIC("Media Mosaic", "Poster-focused tile browser"),
    GLASS_VAULT("Glass Vault", "Frosted layered channel deck"),
}

enum class MyStuffUiTemplate(val label: String, val subtitle: String) {
    CLASSIC("Classic My Stuff", "Default tabs & library grid"),
    WALL_POSTERS("Poster Wall", "Tight 3-col visual wall"),
    DASHBOARD_CARDS("Dashboard", "Summary stats + horizontal shelves"),
    EDITORIAL_SHELF("Editorial", "Numbered hairline collection rows"),
    COMPACT_LEDGER("Compact Ledger", "Fast high-density list view"),
    GLASS_HUB("Glass Hub", "Frosted rounded cards & pills"),
}

enum class UpcomingUiTemplate(val label: String, val subtitle: String) {
    CLASSIC("Classic Agenda", "Date-grouped poster rows"),
    SPOTLIGHT_DECK("Spotlight Deck", "Hero premiere + next-up rail"),
    POSTER_WALL("Poster Wall", "Dense 3-col artwork wall"),
    TIMELINE_RAIL("Timeline Rail", "Vertical time spine & cards"),
    WEEK_BOARD("Week Board", "Day strip + selected-day board"),
    BROADCAST_BOARD("Broadcast Board", "TV listing rows & time column"),
    MAGAZINE_EDIT("Magazine Edit", "Editorial masthead & feature rows"),
}

enum class SearchUiTemplate(val label: String, val subtitle: String) {
    CLASSIC("Classic Results", "Grouped provider shelves & poster grid"),
    COMMAND_PALETTE("Command Palette", "Spotlight query header & unified result rows"),
    CANVAS_POSTERS("Canvas Posters", "Edge-to-edge 4-column poster mosaic"),
    SPLIT_BROWSER("Split Browser", "Source rail on the left, results on the right"),
    STREAM_CARDS("Stream Cards", "Large 16:9 media cards with metadata"),
    TILE_RAIL("Tile Rails", "Provider tabs & horizontal poster rails"),
}

enum class SearchDiscoveryUiTemplate(val label: String, val subtitle: String) {
    CLASSIC("Classic Discovery", "Try chips, trending row & genre pairs"),
    SPOTLIGHT_HERO("Spotlight Hero", "#1 trending hero card, prompt ticker & genre strips"),
    MAGAZINE_FEED("Editorial Magazine", "Masthead, ranked #1–5 list & wide genre banners"),
    BENTO_BOARD("Bento Board", "Asymmetric featured mosaic & quick genre tiles"),
    MOOD_MOSAIC("Poster Mosaic", "3-col trending wall with floating genre bar"),
    SPLIT_EXPLORE("Split Explorer", "Side genre/prompt rail & live trending feed"),
}

enum class SettingsUiTemplate(val label: String, val subtitle: String) {
    CLASSIC("Classic Settings", "Default Control Center & folder list"),
    IOS_GROUPED("Grouped Cards", "Inset rounded groups with colored badges"),
    BENTO_DASH("Bento Dashboard", "Hero profile card, 2×2 actions & tile grid"),
    SIDE_RAIL("Split Rail", "Left category rail + right folder pane"),
    COMPACT_INDEX("Minimal Index", "Numbered hairline editorial ledger rows"),
    ICON_GRID("App Grid", "3-column visual launcher grid of folders"),
}

enum class ExtensionsUiTemplate(val label: String, val subtitle: String) {
    CLASSIC("Classic Hub", "Default extensions browser & engine list"),
    BENTO_STORE("App Store", "Featured banner, engine carousel & store cards"),
    SPLIT_CONSOLE("Split Console", "Left category rail + right repo/tool pane"),
    COMPACT_MATRIX("Dense Matrix", "2-col compact engine tiles & tool ledger"),
    DECK_CARDS("Layered Decks", "Tabbed category switcher & oversized deck cards"),
    CATALOG_LIST("Editorial Ledger", "KPI masthead, quick pills & numbered rows"),
}

enum class MusicUiTemplate(val label: String, val subtitle: String) {
    CLASSIC("Classic Hikari", "Default Hikari Music layout"),
    ORBITAL_ARC("Orbital Arc", "Circular cover, curved arc seekbar & mood gradient"),
    CLICKWHEEL_POD("Clickwheel Pod", "Matte graphite iPod wheel & recessed track rows"),
    SCULPTED_SHEET("Sculpted Sheet", "Big rounded-bottom art, dark dock & Lyrics drawer"),
    ARCH_GALLERY("Arch Gallery", "Light gallery U-arch cover & curved semi-circle scrub"),
    LYRIC_HALO("Lyric Halo", "Ambient halo, inline 3-line lyrics & lime play ring"),
    VINYL_STUDIO("Vinyl Turntable", "Spinning grooved disc, crate shelves & analog bar"),
    CASSETTE_RETRO("Cassette Tape", "Walkman dual-reel deck & boxy monospace UI"),
    SPLIT_DECK("Split Studio", "Vertical left nav rail & split-pane player"),
    OLED_FOCUS("AMOLED Mono", "Pure #000000 minimal rows & hairline lines"),
}

enum class DetailPageStyle(val label: String, val subtitle: String) {
    MODERN("Modern Detail", "Full-bleed wide dynamic backdrop hero"),
    CLASSIC("Classic Detail", "Compact centered poster card hero"),
    WIDE("Wide banner", "A 16:9 banner that fades into the page"),
    SIDE("Art + poster", "Wide art with the poster standing beside it"),
    TALL("Tall cinematic", "Tall 3:4 artwork owns the top of the page"),
    POSTER("Poster only", "Just the poster, on a blurred copy of itself"),
    PLAIN("No art", "No header art — the page starts at the title"),
}

enum class EpisodeUiPreset(val label: String, val subtitle: String, val legacyMode: Int) {
    LIST("List", "Thumbnail row with title & duration", 0),
    GRID_3("Poster Grid", "3-column episode thumbnail grid", 1),
    BIG_CAROUSEL("Big Rail", "Large horizontal scrolling cards", 2),
    COMPACT_NUM("Compact", "Dense numbered rows for long series", 0),
    MINIMAL_TEXT("Minimal", "Clean text-only rows with dividers", 0),
    CINEMA_WIDE("Cinema Wide", "Full-width 16:9 episode banners", 2),
}

enum class EpisodeRangeUiStyle(val label: String, val subtitle: String, val legacyStyle: Int) {
    DROPDOWN("Dropdown", "Single button opening range menu", 0),
    CHIPS_SOLID("Solid Chips", "Accent-filled scrollable range chips", 1),
    OUTLINED_PILLS("Outlined Pills", "Rounded pills with accent border", 1),
    SEGMENTED_BAR("Segmented", "Connected capsule strip", 1),
    MINIMAL_TEXT("Minimal Text", "Clean underlined range numbers", 1),
}

enum class ServerPageUiPreset(val key: String, val label: String, val subtitle: String) {
    CLASSIC("classic", "Classic", "Default Hikari server chooser"),
    STREAMS("streams", "Streams", "Hero banner, chips & grouped list"),
    THEATER_DOCK("theater_dock", "Theater Dock", "Full backdrop + bottom dock sheet"),
    TIMELINE_RAIL("timeline_rail", "Timeline Rail", "Vertical spine & live status dots"),
    MATRIX_TILES("matrix_tiles", "Matrix Tiles", "Multi-column grid of quality tiles"),
    EDITORIAL_SHEET("editorial_sheet", "Editorial", "Magazine header & numbered rows"),
    SPLIT_CONSOLE("split_console", "Split Console", "Side extension rail + live list"),
}

enum class ServerPageOrientation(val key: String, val label: String, val subtitle: String) {
    HORIZONTAL("horizontal", "Horizontal", "Wide full-bleed landscape layout"),
    VERTICAL("vertical", "Vertical", "Compact portrait stacked layout"),
}

enum class TvHomeLayoutStyle(val label: String, val subtitle: String) {
    MODERN("Modern View", "Ambient hero backdrop & sleek focus rails"),
    CLASSIC("Classic View", "Billboard header & expand-on-focus cards"),
    GRID("Grid View", "Compact high-density poster browsing"),
}

enum class TvCardLayoutStyle(val label: String) {
    LANDSCAPE_16_9("Landscape (16:9)"),
    POSTER_2_3("Poster (2:3)"),
}

enum class TvSettingsStyle(val label: String, val subtitle: String) {
    DEFAULT("Default", "Standard layout with cards"),
    MINIMAL("Minimal", "Simple, flat layout"),
    TOP_BAR("Top Bar", "Compact top strip style"),
}

enum class PaletteSourceMode(val label: String) {
    DEFAULT("App Accent"),
    CUSTOM_HEX("Custom Hex"),
}

enum class TonalHarmonyMode(val label: String) {
    BALANCED("Balanced"),
    VIBRANT("Vibrant"),
    MUTED("Muted"),
    MONOCHROME("Monochrome"),
}

enum class NavBarStylePreset(val label: String, val subtitle: String) {
    HIKARI("Floating Dock", "Balanced pill dock with slim active indicator"),
    AURA_GLASS("Prism Lens", "Sliding translucent glass rim over active tab"),
    DYNAMIC_CAPSULE("Expand Capsule", "Active tab smoothly widens with pill label"),
    EDGE_DOCK("Notch Tray", "Full-width bottom tray with top glowing notch"),
    ORBIT_ORB("Orbit Orb", "Raised floating circular orb above slim bar"),
    AURORA_CREST("Aurora Crest", "Animated Bezier wave glow curving above tab"),
    SPLIT_DOCK("Split Dual Pill", "Main tabs pill + detached action pill"),
}

enum class DockChromeStyle(val label: String, val subtitle: String) {
    FLOATING_CAPSULE("Floating Capsule", "Detached pill hovering above content"),
    CLASSIC_RAIL("Classic Rail", "Anchored full-width bottom rail"),
}

enum class NavIconFrameShape(val label: String) {
    NONE("None"),
    CIRCLE("Circle"),
    SQUIRCLE("Squircle"),
    ROUNDED("Rounded"),
    DIAMOND("Diamond"),
    PILL_H("Wide Pill"),
    PILL_V("Tall Pill"),
    CUT("Bevel"),
}

fun navFrameShapeOf(kind: NavIconFrameShape): Shape = when (kind) {
    NavIconFrameShape.NONE -> RoundedCornerShape(0.dp)
    NavIconFrameShape.CIRCLE -> CircleShape
    NavIconFrameShape.SQUIRCLE -> RoundedCornerShape(32)
    NavIconFrameShape.ROUNDED -> RoundedCornerShape(10.dp)
    NavIconFrameShape.DIAMOND -> CutCornerShape(50)
    NavIconFrameShape.PILL_H -> RoundedCornerShape(50)
    NavIconFrameShape.PILL_V -> RoundedCornerShape(14.dp)
    NavIconFrameShape.CUT -> CutCornerShape(8.dp)
}

enum class ResumeCardPreset(val label: String) {
    CLASSIC_STRIP("12 Items"),
    WIDE_GLASS("10 Items"),
    CINEMA_CARD("8 Items"),
    COMPACT_CHIP("6 Items"),
}

enum class CarouselStylePreset(val label: String) {
    AIR_PARALLAX("Default"),
    ANGLED_FAN("Showcase"),
    STACKED_DECK("Spotlight"),
    FLAT_BANNER("Compact"),
}

enum class PosterCardStylePreset(val label: String, val ratio: Float) {
    GALLERY_CLASSIC("Poster 2:3", 2f / 3f),
    WIDE_STILL("Cinema 16:9", 16f / 9f),
}

enum class NovelThemePreset(val label: String, val bgHex: Long, val textHex: Long) {
    SYSTEM("System", 0xFF121212L, 0xFFE8E8E8L),
    AMOLED("AMOLED", 0xFF000000L, 0xFFEAECEFL),
    SEPIA("Sepia", 0xFFF4ECD8L, 0xFF3E3122L),
    PAPER("Paper", 0xFFFAF9F6L, 0xFF1C1C1EL),
    SLATE("Slate", 0xFF1A202CL, 0xFFE2E8F0L),
    FOREST("Forest", 0xFF121C16L, 0xFFD9E8DCL),
}

enum class NovelFontPreset(val label: String) {
    SYSTEM("System"),
    SERIF("Serif"),
    SANS("Sans"),
    MONO("Mono"),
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

data class HeaderElementPlacement(
    val id: String,
    val label: String,
    val xFraction: Float,
    val yFraction: Float,
    val scale: Float = 1f,
    val visible: Boolean = true,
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
    CINEMA_SPOTLIGHT("cinema_spotlight", "Cinema Spotlight", "Spotlight hero, glow & warm amber", "#F5C569"),
    AURA_GLASS("aura_glass", "Aura Glass", "Full-bleed Immersive 2 & frosted dock", "#5AB8FF"),
    MODERN_HUB("modern_hub", "Modern Hub", "Tall Immersive hero & violet accent", "#B98CFF"),
    OLED_MINIMAL("oled_minimal", "OLED Minimal", "Pure #000000 bg + surfaces, compact hero", "#E6E8F0"),
    NEON_CYBER("neon_cyber", "Neon Cyber", "OLED + cyan glow + subtle film grain", "#22E1E8"),
    CLASSIC_CLEAN("classic_clean", "Classic Clean", "Fast zero-grain, compact detail card", "#7BE86B"),
}

// ─────────────────────────────────────────────────────────────────────────────
// Every single field below is live-wired in BOTH Normal & Premium UI
// ─────────────────────────────────────────────────────────────────────────────

data class HikariCustomConfig(
    // 0. Master switch: OFF instantly restores stock Hikari without losing saved settings
    val studioHubEnabled: Boolean = true,

    // 1. Interface & Layout (Phone + TV)
    val homeStyle: HomeInterfaceStyle = HomeInterfaceStyle.DEFAULT,
    val detailStyle: DetailPageStyle = DetailPageStyle.MODERN,
    val homeUiTemplate: HomeUiTemplate = HomeUiTemplate.CLASSIC,
    val searchUiTemplate: SearchUiTemplate = SearchUiTemplate.TILE_RAIL,
    val searchDiscoveryTemplate: SearchDiscoveryUiTemplate = SearchDiscoveryUiTemplate.CLASSIC,
    val searchShowTryChips: Boolean = true,
    val searchShowTrending: Boolean = false,
    val searchShowGenres: Boolean = true,
    val settingsUiTemplate: SettingsUiTemplate = SettingsUiTemplate.CLASSIC,
    val settingsShowQuickControls: Boolean = true,
    val settingsShowSearchBar: Boolean = true,
    val settingsShowSubtitles: Boolean = true,
    val settingsCompactRows: Boolean = false,
    val settingsCornerRadiusDp: Int = 18,
    val extensionsUiTemplate: ExtensionsUiTemplate = ExtensionsUiTemplate.COMPACT_MATRIX,
    val extensionsShowStatsHeader: Boolean = true,
    val extensionsShowCountsBadge: Boolean = true,
    val extensionsShowToolsSection: Boolean = true,
    val extensionsCompactTiles: Boolean = false,
    val extensionsCardRadiusDp: Int = 16,
    val musicUiTemplate: MusicUiTemplate = MusicUiTemplate.VINYL_STUDIO,
    val musicShowMoodChips: Boolean = true,
    val musicShowRecentlyPlayed: Boolean = true,
    val musicShowMiniProgress: Boolean = true,
    val musicShowMiniThumb: Boolean = true,
    val musicShowArtGlow: Boolean = true,
    val musicShowNavLabels: Boolean = true,
    val musicShowQualityHint: Boolean = true,
    val musicCompactRows: Boolean = false,
    val musicRoundnessDp: Int = 18,
    val detailUiTemplate: DetailUiTemplate = DetailUiTemplate.CINEMA_THEATER,
    val detailBackdropMode: DetailBackdropMode = DetailBackdropMode.SIDE,
    val detailRatingUiPreset: RatingUiPreset = RatingUiPreset.STAT_TILES,
    val detailSeasonUiPreset: SeasonUiPreset = SeasonUiPreset.POSTER_CARDS,
    val mangaUiTemplate: MangaUiTemplate = MangaUiTemplate.COVER_GRID,
    val telegramUiTemplate: TelegramUiTemplate = TelegramUiTemplate.CHANNEL_GRID,
    val myStuffUiTemplate: MyStuffUiTemplate = MyStuffUiTemplate.WALL_POSTERS,
    val upcomingUiTemplate: UpcomingUiTemplate = UpcomingUiTemplate.TIMELINE_RAIL,
    val heroHeaderHeightDp: Int = 460,
    val liquidGlassUi: Boolean = false,
    val tvHomeLayout: TvHomeLayoutStyle = TvHomeLayoutStyle.MODERN,
    val tvCardLayout: TvCardLayoutStyle = TvCardLayoutStyle.LANDSCAPE_16_9,
    val tvSettingsStyle: TvSettingsStyle = TvSettingsStyle.DEFAULT,
    val tvPosterScalePercent: Int = 100,
    val tvNetflixStyleHome: Boolean = true,
    val showWatchlistOnHome: Boolean = true,
    val fullscreenHeroBackdrop: Boolean = true,

    // 2. Home Header & Freehand Editor
    val customAppTitle: String = "Hikari",
    val headerBadgeText: String = "SPOTLIGHT",
    val headerSideCropFraction: Float = 0f,
    val headerPlacements: List<HeaderElementPlacement> = defaultHeaderPlacements(),

    // 3. Chroma, OLED & Atmosphere
    val paletteSource: PaletteSourceMode = PaletteSourceMode.DEFAULT,
    val customAccentHex: String = "#B98CFF",
    val oledPitchBlack: Boolean = false,
    val pureBlackSurfaces: Boolean = false,
    val tonalHarmony: TonalHarmonyMode = TonalHarmonyMode.BALANCED,
    val ambientBloomIntensity: Float = 0.0f,
    val filmGrainEnabled: Boolean = false,
    val filmGrainAlpha: Float = 0.04f,
    val stageGlassCards: Boolean = true,

    // 4. Dock, Shelves & Multipliers
    val navTabOrder: List<String> = DEFAULT_NAV_ORDER,
    val navHiddenTabs: Set<String> = emptySet(),
    val navBarScale: Float = 1.0f,
    val navBottomMarginDp: Int = 12,
    val navTranslucent: Boolean = true,
    val navBarPreset: NavBarStylePreset = NavBarStylePreset.HIKARI,
    val dockChromeStyle: DockChromeStyle = DockChromeStyle.FLOATING_CAPSULE,
    val navOpacityPercent: Int = 88,
    val navCompactMode: Boolean = false,
    val navIconFrameShape: NavIconFrameShape = NavIconFrameShape.CIRCLE,
    val resumeShelfStyle: ResumeCardPreset = ResumeCardPreset.CLASSIC_STRIP,
    val carouselPreset: CarouselStylePreset = CarouselStylePreset.AIR_PARALLAX,
    val glowMultiplier: Float = 1.25f,
    val radiusMultiplier: Float = 1.2f,
    val blurMultiplier: Float = 1.0f,
    val cardRoundnessDp: Int = 22,
    val immersiveFullscreen: Boolean = false,

    // 5. Poster Showcase
    val posterPreset: PosterCardStylePreset = PosterCardStylePreset.GALLERY_CLASSIC,
    val showPosterTitles: Boolean = true,
    val showRatingBadge: Boolean = true,
    val showProviderBadge: Boolean = false,
    val posterGlow: Boolean = false,
    val highlightedCarousel: Boolean = false,

    // 6. Title Stage (Detail Screen)
    val detailTabOrder: List<String> = DEFAULT_DETAIL_TABS,
    val hiddenDetailSections: Set<String> = emptySet(),
    val detailBackdropBrightness: Int = 78,
    val detailOled: Boolean = false,
    val detailBackdropPlayTrailer: Boolean = false,
    val episodeUiPreset: EpisodeUiPreset = EpisodeUiPreset.LIST,
    val episodeRangeUiStyle: EpisodeRangeUiStyle = EpisodeRangeUiStyle.OUTLINED_PILLS,
    val episodeRangeBlockSize: Int = 30,
    val serverPageUiPreset: ServerPageUiPreset = ServerPageUiPreset.TIMELINE_RAIL,
    val serverPageOrientation: ServerPageOrientation = ServerPageOrientation.VERTICAL,

    // 7. Player
    val playerCustomAccentHex: String = "#00B4DB",
    val playerHoldBoostEnabled: Boolean = true,
    val playerAutoSubSync: Boolean = false,
    val playerAutoFindSubs: Boolean = true,
    val playerAutoApplySubs: Boolean = true,
    val playerSubSyncStepMs: Int = 500,
    val playerSubScalePercent: Int = 100,
    val playerSubPositionPercent: Int = 14,
    val playerSubStyleEnabled: Boolean = false,
    val playerSubTextColor: Int = 0xFFFFFFFF.toInt(),
    val playerSubEdge: Int = 1,
    val playerSubEdgeColor: Int = 0xFF000000.toInt(),
    val playerSubBackground: Int = 0,
    val playerSubBold: Boolean = false,
    val playerSubItalic: Boolean = false,
    val playerSubFont: String = "",
    val playerHoldBoostSpeed: Float = 2.0f,
    val playerDoubleTapJumpSec: Int = 10,
    val playerBurstJumpSec: Int = 85,
    val playerEdgeSwipe: Boolean = true,
    val playerSeekDragEnabled: Boolean = true,
    val playerSeekDragSeconds: Int = 90,

    // 8. Reading (Manga & Novel)
    val readerGapSpacing: Boolean = false,
    val readerKeepAwake: Boolean = true,
    val readerAutoCruise: Boolean = false,
    val readerCruiseSpeed: Float = 1.0f,
    val novelTheme: NovelThemePreset = NovelThemePreset.SYSTEM,
    val novelFont: NovelFontPreset = NovelFontPreset.SYSTEM,
    val novelFontSizeSp: Float = 16f,
    val novelLineLeading: Float = 1.6f,
    val novelLetterSpacing: Float = 0f,
    val novelParagraphGapDp: Float = 14f,

    // 9. System, Network & Downloads
    val liveFpsOverlay: Boolean = false,
    val preferredRefreshHz: Int = 0,
    val netUaProfile: UserAgentProfile = UserAgentProfile.DEFAULT,
    val netCustomUa: String = "",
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
) {
    companion object {
        val DEFAULT_NAV_ORDER = listOf(
            "home", "anime-calendar", "search", "library",
            "manga", "iptv", "stats", "telegram", "extensions", "settings",
        )
        val DEFAULT_DETAIL_TABS = listOf(
            "episodes", "details", "cast", "production", "trailer",
        )

        fun defaultHeaderPlacements(): List<HeaderElementPlacement> = listOf(
            HeaderElementPlacement("title", "Brand Title", 0.14f, 0.25f, 1.0f, true),
            HeaderElementPlacement("badge", "Badge Pill", 0.45f, 0.25f, 1.0f, true),
            HeaderElementPlacement("hero", "Hero Banner", 0.50f, 0.62f, 1.0f, true),
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Switchable launcher icons (exact AndroidManifest.xml aliases + real icon loader)
// ─────────────────────────────────────────────────────────────────────────────

data class LauncherIconOption(
    val id: String,
    val label: String,
    val aliasClass: String,
    val mipmapRes: Int,
)

val HIKARI_LAUNCHER_ICONS: List<LauncherIconOption> = listOf(
    LauncherIconOption("default", "Classic", "com.hikari.app.icon.Classic", R.mipmap.ic_launcher),
    LauncherIconOption("cine", "Cine", "com.hikari.app.icon.Cine", R.mipmap.ic_launcher_v2),
    LauncherIconOption("orbit", "Orbit Play", "com.hikari.app.icon.OrbitPlay", R.mipmap.ic_launcher_v3),
    LauncherIconOption("moonstar", "Moon Star", "com.hikari.app.icon.MoonStar", R.mipmap.ic_launcher_v4),
    LauncherIconOption("redplay", "Red Play", "com.hikari.app.icon.RedPlay", R.mipmap.ic_launcher_v5),
    LauncherIconOption("sakura", "Sakura", "com.hikari.app.icon.Sakura", R.mipmap.ic_launcher_v6),
    LauncherIconOption("enso", "Enso Play", "com.hikari.app.icon.EnsoPlay", R.mipmap.ic_launcher_v7),
    LauncherIconOption("silverh", "Silver H", "com.hikari.app.icon.SilverH", R.mipmap.ic_launcher_v8),
    LauncherIconOption("violet", "Violet Play", "com.hikari.app.icon.VioletPlay", R.mipmap.ic_launcher_v9),
    LauncherIconOption("horizon", "Horizon", "com.hikari.app.icon.Horizon", R.mipmap.ic_launcher_v10),
    LauncherIconOption("nekomoon", "Neko Moon", "com.hikari.app.icon.NekoMoon", R.mipmap.ic_launcher_v11),
    LauncherIconOption("toriimoon", "Torii Moon", "com.hikari.app.icon.ToriiMoon", R.mipmap.ic_launcher_v12),
    LauncherIconOption("sakuramoon", "Sakura Moon", "com.hikari.app.icon.SakuraMoon", R.mipmap.ic_launcher_v13),
)

/** Safely renders any adaptive/vector/PNG launcher icon into a crisp ImageBitmap preview,
 *  even when its activity-alias is currently disabled (fixes 12/13 blank icons). */
fun loadLauncherIconBitmap(context: Context, opt: LauncherIconOption, sizePx: Int = 128): ImageBitmap? = runCatching {
    val drawable = ContextCompat.getDrawable(context, opt.mipmapRes) ?: run {
        val pm = context.packageManager
        val cn = ComponentName(context.packageName, opt.aliasClass)
        val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getActivityInfo(cn, PackageManager.ComponentInfoFlags.of(PackageManager.MATCH_DISABLED_COMPONENTS.toLong()))
        } else {
            @Suppress("DEPRECATION")
            pm.getActivityInfo(cn, PackageManager.MATCH_DISABLED_COMPONENTS)
        }
        info.loadIcon(pm)
    }
    val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    drawable.setBounds(0, 0, sizePx, sizePx)
    drawable.draw(canvas)
    bmp.asImageBitmap()
}.getOrNull()

fun loadLauncherIconBitmap(context: Context, aliasClass: String, sizePx: Int = 128): ImageBitmap? {
    val opt = HIKARI_LAUNCHER_ICONS.firstOrNull { it.aliasClass == aliasClass } ?: return null
    return loadLauncherIconBitmap(context, opt, sizePx)
}

object HikariCustomStore {
    private const val FILE_NAME = "hikari_custom_config_v1.json"
    private const val SNAPSHOTS_FILE = "hikari_custom_snapshots_v1.json"
    private const val MIGRATION_PREFS = "hikari_studio_defaults_migration"
    private const val MIGRATION_KEY = "studio_preset_version"
    private const val STUDIO_PRESET_VERSION = 1

    @Volatile
    private var initialized = false
    private var configFile: File? = null
    private var snapshotsFile: File? = null

    /** The user's persisted Studio Hub configuration (always kept intact when toggled OFF). */
    private val _savedConfig = MutableStateFlow(HikariCustomConfig())
    val savedConfig: StateFlow<HikariCustomConfig> = _savedConfig.asStateFlow()

    /** The effective runtime config consumed across the app: returns exact stock defaults
     *  whenever [HikariCustomConfig.studioHubEnabled] is false. */
    private val _config = MutableStateFlow(HikariCustomConfig())
    val config: StateFlow<HikariCustomConfig> = _config.asStateFlow()

    private val _snapshots = MutableStateFlow<List<StudioSnapshot>>(emptyList())
    val snapshots: StateFlow<List<StudioSnapshot>> = _snapshots.asStateFlow()

    private fun disabledDefaults(): HikariCustomConfig = HikariCustomConfig(
        studioHubEnabled = false,
        homeStyle = HomeInterfaceStyle.DEFAULT,
        detailStyle = DetailPageStyle.WIDE,
        homeUiTemplate = HomeUiTemplate.CLASSIC,
        searchUiTemplate = SearchUiTemplate.CLASSIC,
        searchDiscoveryTemplate = SearchDiscoveryUiTemplate.CLASSIC,
        searchShowTryChips = true,
        searchShowTrending = true,
        searchShowGenres = true,
        settingsUiTemplate = SettingsUiTemplate.CLASSIC,
        settingsShowQuickControls = true,
        settingsShowSearchBar = true,
        settingsShowSubtitles = true,
        settingsCompactRows = false,
        settingsCornerRadiusDp = 18,
        extensionsUiTemplate = ExtensionsUiTemplate.CLASSIC,
        extensionsShowStatsHeader = true,
        extensionsShowCountsBadge = true,
        extensionsShowToolsSection = true,
        extensionsCompactTiles = false,
        extensionsCardRadiusDp = 16,
        musicUiTemplate = MusicUiTemplate.CLASSIC,
        musicShowMoodChips = true,
        musicShowRecentlyPlayed = true,
        musicShowMiniProgress = true,
        musicShowMiniThumb = true,
        musicShowArtGlow = true,
        musicShowNavLabels = true,
        musicShowQualityHint = true,
        musicCompactRows = false,
        musicRoundnessDp = 18,
        detailUiTemplate = DetailUiTemplate.CLASSIC,
        detailBackdropMode = DetailBackdropMode.TEMPLATE_DEFAULT,
        detailRatingUiPreset = RatingUiPreset.CLASSIC_PILLS,
        detailSeasonUiPreset = SeasonUiPreset.POSTER_CARDS,
        mangaUiTemplate = MangaUiTemplate.CLASSIC,
        telegramUiTemplate = TelegramUiTemplate.CLASSIC,
        myStuffUiTemplate = MyStuffUiTemplate.CLASSIC,
        upcomingUiTemplate = UpcomingUiTemplate.CLASSIC,
        heroHeaderHeightDp = 520,
        liquidGlassUi = false,
        tvHomeLayout = TvHomeLayoutStyle.MODERN,
        tvCardLayout = TvCardLayoutStyle.LANDSCAPE_16_9,
        tvSettingsStyle = TvSettingsStyle.DEFAULT,
        tvPosterScalePercent = 100,
        tvNetflixStyleHome = true,
        showWatchlistOnHome = true,
        fullscreenHeroBackdrop = false,
        customAppTitle = "Hikari",
        headerBadgeText = "",
        headerSideCropFraction = 0f,
        headerPlacements = HikariCustomConfig.defaultHeaderPlacements(),
        paletteSource = PaletteSourceMode.DEFAULT,
        oledPitchBlack = false,
        pureBlackSurfaces = false,
        tonalHarmony = TonalHarmonyMode.BALANCED,
        ambientBloomIntensity = 0f,
        filmGrainEnabled = false,
        stageGlassCards = true,
        navTabOrder = HikariCustomConfig.DEFAULT_NAV_ORDER,
        navHiddenTabs = emptySet(),
        navBarScale = 1.0f,
        navBottomMarginDp = 12,
        navTranslucent = true,
        navBarPreset = NavBarStylePreset.HIKARI,
        dockChromeStyle = DockChromeStyle.FLOATING_CAPSULE,
        navOpacityPercent = 88,
        navCompactMode = false,
        navIconFrameShape = NavIconFrameShape.NONE,
        resumeShelfStyle = ResumeCardPreset.CLASSIC_STRIP,
        carouselPreset = CarouselStylePreset.AIR_PARALLAX,
        glowMultiplier = 1.0f,
        radiusMultiplier = 1.0f,
        blurMultiplier = 1.0f,
        cardRoundnessDp = 14,
        immersiveFullscreen = false,
        posterPreset = PosterCardStylePreset.GALLERY_CLASSIC,
        showPosterTitles = true,
        showRatingBadge = true,
        showProviderBadge = true,
        posterGlow = false,
        highlightedCarousel = false,
        detailTabOrder = HikariCustomConfig.DEFAULT_DETAIL_TABS,
        hiddenDetailSections = emptySet(),
        detailBackdropBrightness = 100,
        detailOled = false,
        detailBackdropPlayTrailer = false,
        episodeUiPreset = EpisodeUiPreset.LIST,
        episodeRangeUiStyle = EpisodeRangeUiStyle.DROPDOWN,
        episodeRangeBlockSize = 30,
        serverPageUiPreset = ServerPageUiPreset.CLASSIC,
        serverPageOrientation = ServerPageOrientation.HORIZONTAL,
        playerHoldBoostEnabled = false,
        playerAutoSubSync = false,
        playerAutoFindSubs = true,
        playerAutoApplySubs = true,
        playerSubSyncStepMs = 500,
        playerSubScalePercent = 100,
        playerSubPositionPercent = 14,
        playerSubStyleEnabled = false,
        playerSubTextColor = 0xFFFFFFFF.toInt(),
        playerSubEdge = 1,
        playerSubEdgeColor = 0xFF000000.toInt(),
        playerSubBackground = 0,
        playerSubBold = false,
        playerSubItalic = false,
        playerSubFont = "",
        playerEdgeSwipe = true,
        readerGapSpacing = false,
        readerKeepAwake = true,
        readerAutoCruise = false,
        liveFpsOverlay = false,
        preferredRefreshHz = 0,
        netUaProfile = UserAgentProfile.DEFAULT,
        netDohEnabled = false,
        netProxyEnabled = false,
    )

    private fun publish() {
        val s = _savedConfig.value
        _config.value = if (s.studioHubEnabled) s else disabledDefaults()
    }

    fun current(): HikariCustomConfig = _config.value

    fun currentSaved(): HikariCustomConfig = _savedConfig.value

    fun init(context: Context) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            val dir = File(context.applicationContext.filesDir, "customization").apply { mkdirs() }
            configFile = File(dir, FILE_NAME)
            snapshotsFile = File(dir, SNAPSHOTS_FILE)
            runCatching {
                val raw = configFile?.takeIf { it.exists() }?.readText()
                if (!raw.isNullOrBlank()) _savedConfig.value = fromJson(raw)
            }
            applyPresetMigrationIfNeeded(context.applicationContext)
            publish()
            runCatching {
                val raw = snapshotsFile?.takeIf { it.exists() }?.readText()
                if (!raw.isNullOrBlank()) _snapshots.value = parseSnapshots(raw)
            }
            initialized = true
        }
    }

    /** One-time migration applying the curated Studio Hub screenshot settings
     *  for existing updaters without wiping any setting not shown in the preset. */
    private fun applyPresetMigrationIfNeeded(appCtx: Context) {
        val prefs = runCatching {
            appCtx.getSharedPreferences(MIGRATION_PREFS, Context.MODE_PRIVATE)
        }.getOrNull() ?: return
        if (prefs.getInt(MIGRATION_KEY, 0) >= STUDIO_PRESET_VERSION) return
        val next = _savedConfig.value.copy(
            studioHubEnabled = true,
            homeUiTemplate = HomeUiTemplate.CLASSIC,
            homeStyle = HomeInterfaceStyle.DEFAULT,
            carouselPreset = CarouselStylePreset.AIR_PARALLAX,
            heroHeaderHeightDp = 460,
            showRatingBadge = true,
            showWatchlistOnHome = true,
            detailUiTemplate = DetailUiTemplate.CINEMA_THEATER,
            detailBackdropMode = DetailBackdropMode.SIDE,
            episodeUiPreset = EpisodeUiPreset.LIST,
            episodeRangeUiStyle = EpisodeRangeUiStyle.OUTLINED_PILLS,
            episodeRangeBlockSize = 30,
            navBarPreset = NavBarStylePreset.HIKARI,
            dockChromeStyle = DockChromeStyle.FLOATING_CAPSULE,
            navIconFrameShape = NavIconFrameShape.CIRCLE,
            navCompactMode = false,
            navTranslucent = true,
            posterPreset = PosterCardStylePreset.GALLERY_CLASSIC,
            cardRoundnessDp = 22,
            radiusMultiplier = 1.2f,
            glowMultiplier = 1.25f,
            blurMultiplier = 1.0f,
            showPosterTitles = true,
            serverPageOrientation = ServerPageOrientation.VERTICAL,
            serverPageUiPreset = ServerPageUiPreset.TIMELINE_RAIL,
            mangaUiTemplate = MangaUiTemplate.COVER_GRID,
            telegramUiTemplate = TelegramUiTemplate.CHANNEL_GRID,
            myStuffUiTemplate = MyStuffUiTemplate.WALL_POSTERS,
            upcomingUiTemplate = UpcomingUiTemplate.TIMELINE_RAIL,
            searchDiscoveryTemplate = SearchDiscoveryUiTemplate.CLASSIC,
            searchShowTryChips = true,
            searchShowTrending = false,
            searchShowGenres = true,
            searchUiTemplate = SearchUiTemplate.TILE_RAIL,
            settingsUiTemplate = SettingsUiTemplate.CLASSIC,
            extensionsUiTemplate = ExtensionsUiTemplate.COMPACT_MATRIX,
            musicUiTemplate = MusicUiTemplate.VINYL_STUDIO,
            readerGapSpacing = false,
            readerKeepAwake = true,
            readerAutoCruise = false,
            novelTheme = NovelThemePreset.SYSTEM,
            novelFont = NovelFontPreset.SYSTEM,
            novelFontSizeSp = 16f,
            novelLineLeading = 1.6f,
            novelLetterSpacing = 0f,
            liveFpsOverlay = false,
            preferredRefreshHz = 0,
            netUaProfile = UserAgentProfile.DEFAULT,
            netDohEnabled = false,
            netProxyEnabled = false,
            dlParallelLimit = 2,
        )
        _savedConfig.value = next
        persist(next)
        runCatching { prefs.edit().putInt(MIGRATION_KEY, STUDIO_PRESET_VERSION).apply() }
    }

    fun update(transform: (HikariCustomConfig) -> HikariCustomConfig) {
        val next = transform(_savedConfig.value)
        _savedConfig.value = next
        publish()
        persist(next)
    }

    fun setStudioHubEnabled(enabled: Boolean) {
        update { it.copy(studioHubEnabled = enabled) }
    }

    fun resetAll() {
        val fresh = HikariCustomConfig()
        _savedConfig.value = fresh
        publish()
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
                    pureBlackSurfaces = false,
                    ambientBloomIntensity = 0.35f,
                    posterGlow = true,
                    highlightedCarousel = true,
                    cardRoundnessDp = 18,
                    glowMultiplier = 1.25f,
                )
                StudioBuildPreset.AURA_GLASS -> c.copy(
                    homeStyle = HomeInterfaceStyle.AURA_GLASS,
                    detailStyle = DetailPageStyle.MODERN,
                    heroHeaderHeightDp = 580,
                    liquidGlassUi = true,
                    paletteSource = PaletteSourceMode.CUSTOM_HEX,
                    customAccentHex = preset.accentHex,
                    ambientBloomIntensity = 0.45f,
                    navTranslucent = true,
                    stageGlassCards = true,
                    posterGlow = true,
                )
                StudioBuildPreset.MODERN_HUB -> c.copy(
                    homeStyle = HomeInterfaceStyle.MODERN_HUB,
                    detailStyle = DetailPageStyle.MODERN,
                    heroHeaderHeightDp = 540,
                    liquidGlassUi = true,
                    paletteSource = PaletteSourceMode.CUSTOM_HEX,
                    customAccentHex = preset.accentHex,
                    cardRoundnessDp = 22,
                    radiusMultiplier = 1.2f,
                )
                StudioBuildPreset.OLED_MINIMAL -> c.copy(
                    homeStyle = HomeInterfaceStyle.CLASSIC,
                    detailStyle = DetailPageStyle.CLASSIC,
                    heroHeaderHeightDp = 420,
                    liquidGlassUi = false,
                    paletteSource = PaletteSourceMode.CUSTOM_HEX,
                    customAccentHex = preset.accentHex,
                    oledPitchBlack = true,
                    pureBlackSurfaces = true,
                    detailOled = true,
                    ambientBloomIntensity = 0f,
                    filmGrainEnabled = false,
                    posterGlow = false,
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
                    pureBlackSurfaces = false,
                    ambientBloomIntensity = 0.6f,
                    filmGrainEnabled = true,
                    filmGrainAlpha = 0.055f,
                    posterGlow = true,
                    glowMultiplier = 1.5f,
                )
                StudioBuildPreset.CLASSIC_CLEAN -> c.copy(
                    homeStyle = HomeInterfaceStyle.DEFAULT,
                    detailStyle = DetailPageStyle.CLASSIC,
                    heroHeaderHeightDp = 440,
                    liquidGlassUi = false,
                    paletteSource = PaletteSourceMode.DEFAULT,
                    oledPitchBlack = false,
                    pureBlackSurfaces = false,
                    detailOled = false,
                    filmGrainEnabled = false,
                    ambientBloomIntensity = 0f,
                    posterGlow = false,
                    cardRoundnessDp = 14,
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

    fun loadSnapshot(snapshot: StudioSnapshot) { importJson(snapshot.configJson) }

    fun deleteSnapshot(id: String) {
        val next = _snapshots.value.filterNot { it.id == id }
        _snapshots.value = next
        persistSnapshots(next)
    }

    fun exportJson(cfg: HikariCustomConfig = _savedConfig.value): String = JSONObject().apply {
        put("studioHubEnabled", cfg.studioHubEnabled)
        put("homeStyle", cfg.homeStyle.name)
        put("detailStyle", cfg.detailStyle.name)
        put("homeUiTemplate", cfg.homeUiTemplate.name)
        put("searchUiTemplate", cfg.searchUiTemplate.name)
        put("searchDiscoveryTemplate", cfg.searchDiscoveryTemplate.name)
        put("searchShowTryChips", cfg.searchShowTryChips)
        put("searchShowTrending", cfg.searchShowTrending)
        put("searchShowGenres", cfg.searchShowGenres)
        put("settingsUiTemplate", cfg.settingsUiTemplate.name)
        put("settingsShowQuickControls", cfg.settingsShowQuickControls)
        put("settingsShowSearchBar", cfg.settingsShowSearchBar)
        put("settingsShowSubtitles", cfg.settingsShowSubtitles)
        put("settingsCompactRows", cfg.settingsCompactRows)
        put("settingsCornerRadiusDp", cfg.settingsCornerRadiusDp)
        put("extensionsUiTemplate", cfg.extensionsUiTemplate.name)
        put("extensionsShowStatsHeader", cfg.extensionsShowStatsHeader)
        put("extensionsShowCountsBadge", cfg.extensionsShowCountsBadge)
        put("extensionsShowToolsSection", cfg.extensionsShowToolsSection)
        put("extensionsCompactTiles", cfg.extensionsCompactTiles)
        put("extensionsCardRadiusDp", cfg.extensionsCardRadiusDp)
        put("musicUiTemplate", cfg.musicUiTemplate.name)
        put("musicShowMoodChips", cfg.musicShowMoodChips)
        put("musicShowRecentlyPlayed", cfg.musicShowRecentlyPlayed)
        put("musicShowMiniProgress", cfg.musicShowMiniProgress)
        put("musicShowMiniThumb", cfg.musicShowMiniThumb)
        put("musicShowArtGlow", cfg.musicShowArtGlow)
        put("musicShowNavLabels", cfg.musicShowNavLabels)
        put("musicShowQualityHint", cfg.musicShowQualityHint)
        put("musicCompactRows", cfg.musicCompactRows)
        put("musicRoundnessDp", cfg.musicRoundnessDp)
        put("detailUiTemplate", cfg.detailUiTemplate.name)
        put("detailBackdropMode", cfg.detailBackdropMode.name)
        put("mangaUiTemplate", cfg.mangaUiTemplate.name)
        put("telegramUiTemplate", cfg.telegramUiTemplate.name)
        put("myStuffUiTemplate", cfg.myStuffUiTemplate.name)
        put("upcomingUiTemplate", cfg.upcomingUiTemplate.name)
        put("heroHeaderHeightDp", cfg.heroHeaderHeightDp)
        put("liquidGlassUi", cfg.liquidGlassUi)
        put("tvHomeLayout", cfg.tvHomeLayout.name)
        put("tvCardLayout", cfg.tvCardLayout.name)
        put("tvSettingsStyle", cfg.tvSettingsStyle.name)
        put("tvPosterScalePercent", cfg.tvPosterScalePercent)
        put("tvNetflixStyleHome", cfg.tvNetflixStyleHome)
        put("showWatchlistOnHome", cfg.showWatchlistOnHome)
        put("fullscreenHeroBackdrop", cfg.fullscreenHeroBackdrop)
        put("customAppTitle", cfg.customAppTitle)
        put("headerBadgeText", cfg.headerBadgeText)
        put("headerSideCropFraction", cfg.headerSideCropFraction.toDouble())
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
        put("paletteSource", cfg.paletteSource.name)
        put("customAccentHex", cfg.customAccentHex)
        put("oledPitchBlack", cfg.oledPitchBlack)
        put("pureBlackSurfaces", cfg.pureBlackSurfaces)
        put("tonalHarmony", cfg.tonalHarmony.name)
        put("ambientBloomIntensity", cfg.ambientBloomIntensity.toDouble())
        put("filmGrainEnabled", cfg.filmGrainEnabled)
        put("filmGrainAlpha", cfg.filmGrainAlpha.toDouble())
        put("stageGlassCards", cfg.stageGlassCards)
        put("navTabOrder", JSONArray(cfg.navTabOrder))
        put("navHiddenTabs", JSONArray(cfg.navHiddenTabs.toList()))
        put("navBarScale", cfg.navBarScale.toDouble())
        put("navBottomMarginDp", cfg.navBottomMarginDp)
        put("navTranslucent", cfg.navTranslucent)
        put("navBarPreset", cfg.navBarPreset.name)
        put("dockChromeStyle", cfg.dockChromeStyle.name)
        put("navOpacityPercent", cfg.navOpacityPercent)
        put("navCompactMode", cfg.navCompactMode)
        put("navIconFrameShape", cfg.navIconFrameShape.name)
        put("resumeShelfStyle", cfg.resumeShelfStyle.name)
        put("carouselPreset", cfg.carouselPreset.name)
        put("glowMultiplier", cfg.glowMultiplier.toDouble())
        put("radiusMultiplier", cfg.radiusMultiplier.toDouble())
        put("blurMultiplier", cfg.blurMultiplier.toDouble())
        put("cardRoundnessDp", cfg.cardRoundnessDp)
        put("immersiveFullscreen", cfg.immersiveFullscreen)
        put("posterPreset", cfg.posterPreset.name)
        put("showPosterTitles", cfg.showPosterTitles)
        put("showRatingBadge", cfg.showRatingBadge)
        put("showProviderBadge", cfg.showProviderBadge)
        put("posterGlow", cfg.posterGlow)
        put("highlightedCarousel", cfg.highlightedCarousel)
        put("detailTabOrder", JSONArray(cfg.detailTabOrder))
        put("hiddenDetailSections", JSONArray(cfg.hiddenDetailSections.toList()))
        put("detailBackdropBrightness", cfg.detailBackdropBrightness)
        put("detailRatingUiPreset", cfg.detailRatingUiPreset.name)
        put("detailSeasonUiPreset", cfg.detailSeasonUiPreset.name)
        put("detailOled", cfg.detailOled)
        put("detailBackdropPlayTrailer", cfg.detailBackdropPlayTrailer)
        put("episodeUiPreset", cfg.episodeUiPreset.name)
        put("episodeRangeUiStyle", cfg.episodeRangeUiStyle.name)
        put("episodeRangeBlockSize", cfg.episodeRangeBlockSize)
        put("serverPageUiPreset", cfg.serverPageUiPreset.name)
        put("serverPageOrientation", cfg.serverPageOrientation.name)
        put("playerCustomAccentHex", cfg.playerCustomAccentHex)
        put("playerHoldBoostEnabled", cfg.playerHoldBoostEnabled)
        put("playerAutoSubSync", cfg.playerAutoSubSync)
        put("playerAutoFindSubs", cfg.playerAutoFindSubs)
        put("playerAutoApplySubs", cfg.playerAutoApplySubs)
        put("playerSubSyncStepMs", cfg.playerSubSyncStepMs)
        put("playerSubScalePercent", cfg.playerSubScalePercent)
        put("playerSubPositionPercent", cfg.playerSubPositionPercent)
        put("playerSubStyleEnabled", cfg.playerSubStyleEnabled)
        put("playerSubTextColor", cfg.playerSubTextColor)
        put("playerSubEdge", cfg.playerSubEdge)
        put("playerSubEdgeColor", cfg.playerSubEdgeColor)
        put("playerSubBackground", cfg.playerSubBackground)
        put("playerSubBold", cfg.playerSubBold)
        put("playerSubItalic", cfg.playerSubItalic)
        put("playerSubFont", cfg.playerSubFont)
        put("playerHoldBoostSpeed", cfg.playerHoldBoostSpeed.toDouble())
        put("playerDoubleTapJumpSec", cfg.playerDoubleTapJumpSec)
        put("playerBurstJumpSec", cfg.playerBurstJumpSec)
        put("playerEdgeSwipe", cfg.playerEdgeSwipe)
        put("playerSeekDragEnabled", cfg.playerSeekDragEnabled)
        put("playerSeekDragSeconds", cfg.playerSeekDragSeconds)
        put("readerGapSpacing", cfg.readerGapSpacing)
        put("readerKeepAwake", cfg.readerKeepAwake)
        put("readerAutoCruise", cfg.readerAutoCruise)
        put("readerCruiseSpeed", cfg.readerCruiseSpeed.toDouble())
        put("novelTheme", cfg.novelTheme.name)
        put("novelFont", cfg.novelFont.name)
        put("novelFontSizeSp", cfg.novelFontSizeSp.toDouble())
        put("novelLineLeading", cfg.novelLineLeading.toDouble())
        put("novelLetterSpacing", cfg.novelLetterSpacing.toDouble())
        put("novelParagraphGapDp", cfg.novelParagraphGapDp.toDouble())
        put("liveFpsOverlay", cfg.liveFpsOverlay)
        put("preferredRefreshHz", cfg.preferredRefreshHz)
        put("netUaProfile", cfg.netUaProfile.name)
        put("netCustomUa", cfg.netCustomUa)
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
    }.toString(2)

    fun importJson(raw: String): Boolean = runCatching {
        val next = fromJson(raw)
        _savedConfig.value = next
        publish()
        persist(next)
        true
    }.getOrDefault(false)

    private inline fun <reified E : Enum<E>> JSONObject.optEnum(key: String, def: E): E =
        runCatching { enumValueOf<E>(optString(key, def.name)) }.getOrDefault(def)

    private fun JSONObject.optStringList(key: String, def: List<String>): List<String> {
        val arr = optJSONArray(key) ?: return def
        return (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { s -> s.isNotBlank() } }.ifEmpty { def }
    }

    private fun fromJson(raw: String): HikariCustomConfig {
        val o = JSONObject(raw)
        val d = HikariCustomConfig()
        val pArr = o.optJSONArray("headerPlacements")
        val placements = if (pArr != null && pArr.length() > 0) {
            (0 until pArr.length()).mapNotNull { i ->
                val p = pArr.optJSONObject(i) ?: return@mapNotNull null
                HeaderElementPlacement(
                    id = p.optString("id"),
                    label = p.optString("label"),
                    xFraction = p.optDouble("x", 0.5).toFloat().coerceIn(0f, 1f),
                    yFraction = p.optDouble("y", 0.5).toFloat().coerceIn(0f, 1f),
                    scale = p.optDouble("scale", 1.0).toFloat().coerceIn(0.6f, 1.6f),
                    visible = p.optBoolean("visible", true),
                )
            }.ifEmpty { HikariCustomConfig.defaultHeaderPlacements() }
        } else HikariCustomConfig.defaultHeaderPlacements()

        return HikariCustomConfig(
            studioHubEnabled = o.optBoolean("studioHubEnabled", d.studioHubEnabled),
            homeStyle = o.optEnum("homeStyle", d.homeStyle),
            detailStyle = o.optEnum("detailStyle", d.detailStyle),
            homeUiTemplate = o.optEnum("homeUiTemplate", d.homeUiTemplate),
            searchUiTemplate = o.optEnum("searchUiTemplate", d.searchUiTemplate),
            searchDiscoveryTemplate = o.optEnum("searchDiscoveryTemplate", d.searchDiscoveryTemplate),
            searchShowTryChips = o.optBoolean("searchShowTryChips", d.searchShowTryChips),
            searchShowTrending = o.optBoolean("searchShowTrending", d.searchShowTrending),
            searchShowGenres = o.optBoolean("searchShowGenres", d.searchShowGenres),
            settingsUiTemplate = o.optEnum("settingsUiTemplate", d.settingsUiTemplate),
            settingsShowQuickControls = o.optBoolean("settingsShowQuickControls", d.settingsShowQuickControls),
            settingsShowSearchBar = o.optBoolean("settingsShowSearchBar", d.settingsShowSearchBar),
            settingsShowSubtitles = o.optBoolean("settingsShowSubtitles", d.settingsShowSubtitles),
            settingsCompactRows = o.optBoolean("settingsCompactRows", d.settingsCompactRows),
            settingsCornerRadiusDp = o.optInt("settingsCornerRadiusDp", d.settingsCornerRadiusDp).coerceIn(6, 28),
            extensionsUiTemplate = o.optEnum("extensionsUiTemplate", d.extensionsUiTemplate),
            extensionsShowStatsHeader = o.optBoolean("extensionsShowStatsHeader", d.extensionsShowStatsHeader),
            extensionsShowCountsBadge = o.optBoolean("extensionsShowCountsBadge", d.extensionsShowCountsBadge),
            extensionsShowToolsSection = o.optBoolean("extensionsShowToolsSection", d.extensionsShowToolsSection),
            extensionsCompactTiles = o.optBoolean("extensionsCompactTiles", d.extensionsCompactTiles),
            extensionsCardRadiusDp = o.optInt("extensionsCardRadiusDp", d.extensionsCardRadiusDp).coerceIn(6, 28),
            musicUiTemplate = o.optEnum("musicUiTemplate", d.musicUiTemplate),
            musicShowMoodChips = o.optBoolean("musicShowMoodChips", d.musicShowMoodChips),
            musicShowRecentlyPlayed = o.optBoolean("musicShowRecentlyPlayed", d.musicShowRecentlyPlayed),
            musicShowMiniProgress = o.optBoolean("musicShowMiniProgress", d.musicShowMiniProgress),
            musicShowMiniThumb = o.optBoolean("musicShowMiniThumb", d.musicShowMiniThumb),
            musicShowArtGlow = o.optBoolean("musicShowArtGlow", d.musicShowArtGlow),
            musicShowNavLabels = o.optBoolean("musicShowNavLabels", d.musicShowNavLabels),
            musicShowQualityHint = o.optBoolean("musicShowQualityHint", d.musicShowQualityHint),
            musicCompactRows = o.optBoolean("musicCompactRows", d.musicCompactRows),
            musicRoundnessDp = o.optInt("musicRoundnessDp", d.musicRoundnessDp).coerceIn(2, 36),
            detailUiTemplate = o.optEnum("detailUiTemplate", d.detailUiTemplate),
            detailBackdropMode = o.optEnum("detailBackdropMode", d.detailBackdropMode),
            mangaUiTemplate = o.optEnum("mangaUiTemplate", d.mangaUiTemplate),
            telegramUiTemplate = o.optEnum("telegramUiTemplate", d.telegramUiTemplate),
            myStuffUiTemplate = o.optEnum("myStuffUiTemplate", d.myStuffUiTemplate),
            upcomingUiTemplate = o.optEnum("upcomingUiTemplate", d.upcomingUiTemplate),
            heroHeaderHeightDp = o.optInt("heroHeaderHeightDp", d.heroHeaderHeightDp).coerceIn(320, 700),
            liquidGlassUi = o.optBoolean("liquidGlassUi", d.liquidGlassUi),
            tvHomeLayout = o.optEnum("tvHomeLayout", d.tvHomeLayout),
            tvCardLayout = o.optEnum("tvCardLayout", d.tvCardLayout),
            tvSettingsStyle = o.optEnum("tvSettingsStyle", d.tvSettingsStyle),
            tvPosterScalePercent = o.optInt("tvPosterScalePercent", d.tvPosterScalePercent).coerceIn(75, 145),
            tvNetflixStyleHome = o.optBoolean("tvNetflixStyleHome", d.tvNetflixStyleHome),
            showWatchlistOnHome = o.optBoolean("showWatchlistOnHome", d.showWatchlistOnHome),
            fullscreenHeroBackdrop = o.optBoolean("fullscreenHeroBackdrop", d.fullscreenHeroBackdrop),
            customAppTitle = o.optString("customAppTitle", d.customAppTitle).ifBlank { "Hikari" },
            headerBadgeText = o.optString("headerBadgeText", d.headerBadgeText),
            headerSideCropFraction = o.optDouble("headerSideCropFraction", d.headerSideCropFraction.toDouble()).toFloat().coerceIn(0f, 0.22f),
            headerPlacements = placements,
            paletteSource = o.optEnum("paletteSource", d.paletteSource),
            customAccentHex = o.optString("customAccentHex", d.customAccentHex),
            oledPitchBlack = o.optBoolean("oledPitchBlack", d.oledPitchBlack),
            pureBlackSurfaces = o.optBoolean("pureBlackSurfaces", d.pureBlackSurfaces),
            tonalHarmony = o.optEnum("tonalHarmony", d.tonalHarmony),
            ambientBloomIntensity = o.optDouble("ambientBloomIntensity", d.ambientBloomIntensity.toDouble()).toFloat().coerceIn(0f, 1f),
            filmGrainEnabled = o.optBoolean("filmGrainEnabled", d.filmGrainEnabled),
            filmGrainAlpha = o.optDouble("filmGrainAlpha", d.filmGrainAlpha.toDouble()).toFloat().coerceIn(0.01f, 0.14f),
            stageGlassCards = o.optBoolean("stageGlassCards", d.stageGlassCards),
            navTabOrder = o.optStringList("navTabOrder", d.navTabOrder),
            navHiddenTabs = o.optStringList("navHiddenTabs", emptyList()).toSet(),
            navBarScale = o.optDouble("navBarScale", d.navBarScale.toDouble()).toFloat().coerceIn(0.8f, 1.2f),
            navBottomMarginDp = o.optInt("navBottomMarginDp", d.navBottomMarginDp).coerceIn(0, 36),
            navTranslucent = o.optBoolean("navTranslucent", d.navTranslucent),
            navBarPreset = o.optEnum("navBarPreset", d.navBarPreset),
            dockChromeStyle = o.optEnum("dockChromeStyle", d.dockChromeStyle),
            navOpacityPercent = o.optInt("navOpacityPercent", d.navOpacityPercent).coerceIn(35, 100),
            navCompactMode = o.optBoolean("navCompactMode", d.navCompactMode),
            navIconFrameShape = o.optEnum("navIconFrameShape", d.navIconFrameShape),
            resumeShelfStyle = o.optEnum("resumeShelfStyle", d.resumeShelfStyle),
            carouselPreset = o.optEnum("carouselPreset", d.carouselPreset),
            glowMultiplier = o.optDouble("glowMultiplier", d.glowMultiplier.toDouble()).toFloat().coerceIn(0f, 2f),
            radiusMultiplier = o.optDouble("radiusMultiplier", d.radiusMultiplier.toDouble()).toFloat().coerceIn(0.5f, 1.8f),
            blurMultiplier = o.optDouble("blurMultiplier", d.blurMultiplier.toDouble()).toFloat().coerceIn(0f, 2f),
            cardRoundnessDp = o.optInt("cardRoundnessDp", d.cardRoundnessDp).coerceIn(0, 32),
            immersiveFullscreen = o.optBoolean("immersiveFullscreen", d.immersiveFullscreen),
            posterPreset = o.optEnum("posterPreset", d.posterPreset),
            showPosterTitles = o.optBoolean("showPosterTitles", d.showPosterTitles),
            showRatingBadge = o.optBoolean("showRatingBadge", d.showRatingBadge),
            showProviderBadge = o.optBoolean("showProviderBadge", d.showProviderBadge),
            posterGlow = o.optBoolean("posterGlow", d.posterGlow),
            highlightedCarousel = o.optBoolean("highlightedCarousel", d.highlightedCarousel),
            detailTabOrder = o.optStringList("detailTabOrder", d.detailTabOrder),
            hiddenDetailSections = o.optStringList("hiddenDetailSections", emptyList()).toSet(),
            detailBackdropBrightness = o.optInt("detailBackdropBrightness", d.detailBackdropBrightness).coerceIn(22, 100),
            detailRatingUiPreset = o.optEnum("detailRatingUiPreset", d.detailRatingUiPreset),
            detailSeasonUiPreset = o.optEnum("detailSeasonUiPreset", d.detailSeasonUiPreset),
            detailOled = o.optBoolean("detailOled", d.detailOled),
            detailBackdropPlayTrailer = o.optBoolean("detailBackdropPlayTrailer", d.detailBackdropPlayTrailer),
            episodeUiPreset = o.optEnum("episodeUiPreset", d.episodeUiPreset),
            episodeRangeUiStyle = o.optEnum("episodeRangeUiStyle", d.episodeRangeUiStyle),
            episodeRangeBlockSize = o.optInt("episodeRangeBlockSize", d.episodeRangeBlockSize).coerceIn(10, 200),
            serverPageUiPreset = o.optEnum("serverPageUiPreset", d.serverPageUiPreset),
            serverPageOrientation = o.optEnum("serverPageOrientation", d.serverPageOrientation),
            playerCustomAccentHex = o.optString("playerCustomAccentHex", d.playerCustomAccentHex),
            playerHoldBoostEnabled = o.optBoolean("playerHoldBoostEnabled", d.playerHoldBoostEnabled),
            playerAutoSubSync = o.optBoolean("playerAutoSubSync", d.playerAutoSubSync),
            playerAutoFindSubs = o.optBoolean("playerAutoFindSubs", d.playerAutoFindSubs),
            playerAutoApplySubs = o.optBoolean("playerAutoApplySubs", d.playerAutoApplySubs),
            playerSubSyncStepMs = o.optInt("playerSubSyncStepMs", d.playerSubSyncStepMs).coerceIn(100, 2000),
            playerSubScalePercent = o.optInt("playerSubScalePercent", d.playerSubScalePercent).coerceIn(50, 250),
            playerSubPositionPercent = o.optInt("playerSubPositionPercent", d.playerSubPositionPercent).coerceIn(2, 60),
            playerSubStyleEnabled = o.optBoolean("playerSubStyleEnabled", d.playerSubStyleEnabled),
            playerSubTextColor = o.optInt("playerSubTextColor", d.playerSubTextColor),
            playerSubEdge = o.optInt("playerSubEdge", d.playerSubEdge).coerceIn(0, 2),
            playerSubEdgeColor = o.optInt("playerSubEdgeColor", d.playerSubEdgeColor),
            playerSubBackground = o.optInt("playerSubBackground", d.playerSubBackground),
            playerSubBold = o.optBoolean("playerSubBold", d.playerSubBold),
            playerSubItalic = o.optBoolean("playerSubItalic", d.playerSubItalic),
            playerSubFont = o.optString("playerSubFont", d.playerSubFont),
            playerHoldBoostSpeed = o.optDouble("playerHoldBoostSpeed", d.playerHoldBoostSpeed.toDouble()).toFloat().coerceIn(1.25f, 4.0f),
            playerDoubleTapJumpSec = o.optInt("playerDoubleTapJumpSec", d.playerDoubleTapJumpSec).coerceIn(5, 30),
            playerBurstJumpSec = o.optInt("playerBurstJumpSec", d.playerBurstJumpSec).coerceIn(30, 120),
            playerEdgeSwipe = o.optBoolean("playerEdgeSwipe", d.playerEdgeSwipe),
            playerSeekDragEnabled = o.optBoolean("playerSeekDragEnabled", d.playerSeekDragEnabled),
            playerSeekDragSeconds = o.optInt("playerSeekDragSeconds", d.playerSeekDragSeconds).coerceIn(15, 600),
            readerGapSpacing = o.optBoolean("readerGapSpacing", d.readerGapSpacing),
            readerKeepAwake = o.optBoolean("readerKeepAwake", d.readerKeepAwake),
            readerAutoCruise = o.optBoolean("readerAutoCruise", d.readerAutoCruise),
            readerCruiseSpeed = o.optDouble("readerCruiseSpeed", d.readerCruiseSpeed.toDouble()).toFloat().coerceIn(0.3f, 3.0f),
            novelTheme = o.optEnum("novelTheme", d.novelTheme),
            novelFont = o.optEnum("novelFont", d.novelFont),
            novelFontSizeSp = o.optDouble("novelFontSizeSp", d.novelFontSizeSp.toDouble()).toFloat().coerceIn(11f, 32f),
            novelLineLeading = o.optDouble("novelLineLeading", d.novelLineLeading.toDouble()).toFloat().coerceIn(1.1f, 2.4f),
            novelLetterSpacing = o.optDouble("novelLetterSpacing", d.novelLetterSpacing.toDouble()).toFloat().coerceIn(-0.5f, 4f),
            novelParagraphGapDp = o.optDouble("novelParagraphGapDp", d.novelParagraphGapDp.toDouble()).toFloat().coerceIn(4f, 40f),
            liveFpsOverlay = o.optBoolean("liveFpsOverlay", d.liveFpsOverlay),
            preferredRefreshHz = o.optInt("preferredRefreshHz", d.preferredRefreshHz),
            netUaProfile = o.optEnum("netUaProfile", d.netUaProfile),
            netCustomUa = o.optString("netCustomUa", d.netCustomUa),
            netDohEnabled = o.optBoolean("netDohEnabled", d.netDohEnabled),
            netDohProvider = o.optEnum("netDohProvider", d.netDohProvider),
            netCustomDohUrl = o.optString("netCustomDohUrl", d.netCustomDohUrl),
            netProxyEnabled = o.optBoolean("netProxyEnabled", d.netProxyEnabled),
            netProxyProtocol = o.optEnum("netProxyProtocol", d.netProxyProtocol),
            netProxyHost = o.optString("netProxyHost", d.netProxyHost),
            netProxyPort = o.optInt("netProxyPort", d.netProxyPort).coerceIn(1, 65535),
            netProxyUser = o.optString("netProxyUser", d.netProxyUser),
            netProxyPass = o.optString("netProxyPass", d.netProxyPass),
            dlParallelLimit = o.optInt("dlParallelLimit", d.dlParallelLimit).coerceIn(1, 10),
            dlHlsLanes = o.optInt("dlHlsLanes", d.dlHlsLanes).coerceIn(1, 16),
            dlFileSplitStreams = o.optInt("dlFileSplitStreams", d.dlFileSplitStreams).coerceIn(1, 16),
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
        configFile?.let { runCatching { it.writeText(exportJson(cfg)) } }
    }

    private fun persistSnapshots(list: List<StudioSnapshot>) {
        snapshotsFile?.let { f ->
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
}
