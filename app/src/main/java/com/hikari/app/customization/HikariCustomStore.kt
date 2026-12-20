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
// Live Enums (every value maps directly to real Hikari runtime code)
// ─────────────────────────────────────────────────────────────────────────────

enum class HomeInterfaceStyle(val label: String, val subtitle: String) {
    DEFAULT("Hikari Default", "Use your selected Hikari hero banner"),
    SPOTLIGHT_SIMPLE("Spotlight Simple", "Centered Spotlight hero layout"),
    AURA_GLASS("Aura Glass", "Full-bleed Immersive 2 hero & action pills"),
    MODERN_HUB("Modern Hub", "Tall cinematic Immersive banner"),
    CLASSIC("Classic", "Compact strip banner without overview text"),
}

enum class DetailPageStyle(val label: String, val subtitle: String) {
    MODERN("Modern Detail", "Full-bleed backdrop hero layout"),
    CLASSIC("Classic Detail", "Compact side-card hero layout"),
}

enum class TvCardLayoutStyle(val label: String) {
    LANDSCAPE_16_9("Landscape (16:9)"),
    POSTER_2_3("Poster (2:3)"),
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

enum class NovelThemePreset(
    val label: String,
    val bgHex: Long,
    val textHex: Long,
) {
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
    OLED_MINIMAL("oled_minimal", "OLED Minimal", "Pure #000000, compact hero & zero bloom", "#E6E8F0"),
    NEON_CYBER("neon_cyber", "Neon Cyber", "OLED + cyan glow + subtle film grain", "#22E1E8"),
    CLASSIC_CLEAN("classic_clean", "Classic Clean", "Fast zero-grain, stock Hikari style", "#7BE86B"),
}

// ─────────────────────────────────────────────────────────────────────────────
// Every single field below is 100% read & applied by real runtime code.
// Zero dead / show-off fields.
// ─────────────────────────────────────────────────────────────────────────────

data class HikariCustomConfig(
    // 1. Interface & Layout
    val homeStyle: HomeInterfaceStyle = HomeInterfaceStyle.DEFAULT,
    val detailStyle: DetailPageStyle = DetailPageStyle.MODERN,
    val heroHeaderHeightDp: Int = 520,
    val liquidGlassUi: Boolean = false,
    val tvCardLayout: TvCardLayoutStyle = TvCardLayoutStyle.LANDSCAPE_16_9,
    val tvPosterScalePercent: Int = 100,

    // 2. Home Header & Chroma
    val customAppTitle: String = "Hikari",
    val headerBadgeText: String = "SPOTLIGHT",
    val headerSideCropFraction: Float = 0f,
    val paletteSource: PaletteSourceMode = PaletteSourceMode.DEFAULT,
    val customAccentHex: String = "#B98CFF",
    val oledPitchBlack: Boolean = false,
    val tonalHarmony: TonalHarmonyMode = TonalHarmonyMode.BALANCED,
    val ambientBloomIntensity: Float = 0.0f,
    val filmGrainEnabled: Boolean = false,
    val filmGrainAlpha: Float = 0.04f,
    val stageGlassCards: Boolean = true,

    // 3. Dock, Shelves & Multipliers
    val navTabOrder: List<String> = DEFAULT_NAV_ORDER,
    val navHiddenTabs: Set<String> = emptySet(),
    val navBarScale: Float = 1.0f,
    val navBottomMarginDp: Int = 12,
    val navTranslucent: Boolean = true,
    val resumeShelfStyle: ResumeCardPreset = ResumeCardPreset.CLASSIC_STRIP,
    val carouselPreset: CarouselStylePreset = CarouselStylePreset.AIR_PARALLAX,
    val glowMultiplier: Float = 1.0f,
    val radiusMultiplier: Float = 1.0f,
    val blurMultiplier: Float = 1.0f,
    val cardRoundnessDp: Int = 16,
    val immersiveFullscreen: Boolean = false,

    // 4. Poster Showcase
    val posterPreset: PosterCardStylePreset = PosterCardStylePreset.GALLERY_CLASSIC,
    val showPosterTitles: Boolean = true,
    val showRatingBadge: Boolean = true,
    val showProviderBadge: Boolean = false,
    val posterGlow: Boolean = false,
    val highlightedCarousel: Boolean = false,

    // 5. Title Stage (Detail Screen)
    val detailTabOrder: List<String> = DEFAULT_DETAIL_TABS,
    val hiddenDetailSections: Set<String> = emptySet(),
    val detailBackdropBrightness: Int = 78,
    val detailOled: Boolean = false,

    // 6. Player (Cinema Deck)
    val playerCustomAccentHex: String = "#00B4DB",
    val playerHoldBoostEnabled: Boolean = true,
    val playerHoldBoostSpeed: Float = 2.0f,
    val playerDoubleTapJumpSec: Int = 10,
    val playerBurstJumpSec: Int = 85,
    val playerEdgeSwipe: Boolean = true,

    // 7. Reader (Manga & Novel)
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

    // 8. System, Network & Downloads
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
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Switchable launcher icons (exact AndroidManifest.xml aliases)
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

    fun exportJson(cfg: HikariCustomConfig = _config.value): String = JSONObject().apply {
        put("homeStyle", cfg.homeStyle.name)
        put("detailStyle", cfg.detailStyle.name)
        put("heroHeaderHeightDp", cfg.heroHeaderHeightDp)
        put("liquidGlassUi", cfg.liquidGlassUi)
        put("tvCardLayout", cfg.tvCardLayout.name)
        put("tvPosterScalePercent", cfg.tvPosterScalePercent)
        put("customAppTitle", cfg.customAppTitle)
        put("headerBadgeText", cfg.headerBadgeText)
        put("headerSideCropFraction", cfg.headerSideCropFraction.toDouble())
        put("paletteSource", cfg.paletteSource.name)
        put("customAccentHex", cfg.customAccentHex)
        put("oledPitchBlack", cfg.oledPitchBlack)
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
        put("detailOled", cfg.detailOled)
        put("playerCustomAccentHex", cfg.playerCustomAccentHex)
        put("playerHoldBoostEnabled", cfg.playerHoldBoostEnabled)
        put("playerHoldBoostSpeed", cfg.playerHoldBoostSpeed.toDouble())
        put("playerDoubleTapJumpSec", cfg.playerDoubleTapJumpSec)
        put("playerBurstJumpSec", cfg.playerBurstJumpSec)
        put("playerEdgeSwipe", cfg.playerEdgeSwipe)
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
        _config.value = next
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
        return HikariCustomConfig(
            homeStyle = o.optEnum("homeStyle", d.homeStyle),
            detailStyle = o.optEnum("detailStyle", d.detailStyle),
            heroHeaderHeightDp = o.optInt("heroHeaderHeightDp", d.heroHeaderHeightDp).coerceIn(320, 700),
            liquidGlassUi = o.optBoolean("liquidGlassUi", d.liquidGlassUi),
            tvCardLayout = o.optEnum("tvCardLayout", d.tvCardLayout),
            tvPosterScalePercent = o.optInt("tvPosterScalePercent", d.tvPosterScalePercent).coerceIn(75, 145),
            customAppTitle = o.optString("customAppTitle", d.customAppTitle).ifBlank { "Hikari" },
            headerBadgeText = o.optString("headerBadgeText", d.headerBadgeText),
            headerSideCropFraction = o.optDouble("headerSideCropFraction", d.headerSideCropFraction.toDouble()).toFloat().coerceIn(0f, 0.22f),
            paletteSource = o.optEnum("paletteSource", d.paletteSource),
            customAccentHex = o.optString("customAccentHex", d.customAccentHex),
            oledPitchBlack = o.optBoolean("oledPitchBlack", d.oledPitchBlack),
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
            detailOled = o.optBoolean("detailOled", d.detailOled),
            playerCustomAccentHex = o.optString("playerCustomAccentHex", d.playerCustomAccentHex),
            playerHoldBoostEnabled = o.optBoolean("playerHoldBoostEnabled", d.playerHoldBoostEnabled),
            playerHoldBoostSpeed = o.optDouble("playerHoldBoostSpeed", d.playerHoldBoostSpeed.toDouble()).toFloat().coerceIn(1.25f, 4.0f),
            playerDoubleTapJumpSec = o.optInt("playerDoubleTapJumpSec", d.playerDoubleTapJumpSec).coerceIn(5, 30),
            playerBurstJumpSec = o.optInt("playerBurstJumpSec", d.playerBurstJumpSec).coerceIn(30, 120),
            playerEdgeSwipe = o.optBoolean("playerEdgeSwipe", d.playerEdgeSwipe),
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
