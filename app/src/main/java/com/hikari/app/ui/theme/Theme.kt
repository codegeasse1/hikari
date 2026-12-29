package com.hikari.app.ui.theme

import android.util.DisplayMetrics
import androidx.compose.foundation.LocalIndication
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Density

enum class HikariThemeMode(val key: String, val label: String) {
    DARK("dark", "Hikari Dark"),
    GLASS("glass", "Dark Glass UI"),
    AMOLED("amoled", "AMOLED Black"),
    LIGHT("light", "Hikari Light"),
    EXPRESSIVE_LIGHT("expressive_light", "Expressive Light"),
    EXPRESSIVE_DARK("expressive_dark", "Expressive Dark");

    val isExpressive: Boolean
        get() = this == EXPRESSIVE_LIGHT || this == EXPRESSIVE_DARK

    val isLight: Boolean
        get() = this == LIGHT || this == EXPRESSIVE_LIGHT

    companion object {
        const val DEFAULT_KEY = "expressive_dark"

        /** [DEFAULT_KEY] as the enum value. */
        val DEFAULT: HikariThemeMode = entries.first { it.key == DEFAULT_KEY }

        fun fromKey(key: String?): HikariThemeMode =
            entries.firstOrNull { it.key == key } ?: DEFAULT
    }
}

private fun darkColors(accent: HikariAccent) = darkColorScheme(
    primary = accent.start,
    onPrimary = inkOn(accent.start),
    primaryContainer = HikariSurfaceVariant,
    onPrimaryContainer = HikariText,
    secondary = HikariSecondary,
    onSecondary = HikariOnSecondary,
    tertiary = HikariTertiary,
    background = HikariBg,
    onBackground = HikariText,
    surface = HikariSurface,
    onSurface = HikariText,
    surfaceVariant = HikariSurfaceVariant,
    onSurfaceVariant = HikariMuted,
    error = HikariError,
    outline = HikariMuted,
    outlineVariant = HikariOutlineVariant,
    surfaceContainerLowest = HikariContainerLowest,
    surfaceContainerLow = HikariContainerLow,
    surfaceContainer = HikariContainer,
    surfaceContainerHigh = HikariContainerHigh,
    surfaceContainerHighest = HikariContainerHighest,
    scrim = Color.Black,
)

private fun lightColors(accent: HikariAccent) = lightColorScheme(
    primary = accent.light,
    onPrimary = Color.White,
    primaryContainer = HikariLightSurfaceVariant,
    onPrimaryContainer = HikariLightText,
    secondary = HikariLightSecondary,
    onSecondary = HikariLightOnSecondary,
    tertiary = HikariLightTertiary,
    background = HikariLightBg,
    onBackground = HikariLightText,
    surface = HikariLightSurface,
    onSurface = HikariLightText,
    surfaceVariant = HikariLightSurfaceVariant,
    onSurfaceVariant = HikariLightMuted,
    error = HikariLightError,
    outline = HikariLightMuted,
    outlineVariant = HikariLightOutlineVariant,
    surfaceContainerLowest = HikariLightContainerLowest,
    surfaceContainerLow = HikariLightContainerLow,
    surfaceContainer = HikariLightContainer,
    surfaceContainerHigh = HikariLightContainerHigh,
    surfaceContainerHighest = HikariLightContainerHighest,
    scrim = Color.Black,
)

private fun glassColors(accent: HikariAccent) = darkColorScheme(
    primary = accent.start,
    onPrimary = inkOn(accent.start),
    primaryContainer = GlassSurfaceVariant,
    onPrimaryContainer = HikariText,
    secondary = HikariSecondary,
    onSecondary = HikariOnSecondary,
    tertiary = HikariTertiary,
    background = GlassBackground,
    onBackground = HikariText,
    surface = GlassSurface,
    onSurface = HikariText,
    surfaceVariant = GlassSurfaceVariant,
    onSurfaceVariant = Color(0xFFC9CEE3),
    error = HikariError,
    outline = HikariMuted,
    outlineVariant = Color(0x33FFFFFF),
    surfaceContainerLowest = Color(0x66101528),
    surfaceContainerLow = Color(0x99141A30),
    surfaceContainer = GlassSurface,
    surfaceContainerHigh = Color(0xD91B2340),
    surfaceContainerHighest = Color(0xE6222B4A),
    scrim = GlassScrim,
)

private fun amoledColors(accent: HikariAccent) = darkColorScheme(
    primary = accent.start,
    onPrimary = inkOn(accent.start),
    primaryContainer = AmoledSurfaceVariant,
    onPrimaryContainer = HikariText,
    secondary = HikariSecondary,
    onSecondary = HikariOnSecondary,
    tertiary = HikariTertiary,
    background = AmoledBg,
    onBackground = HikariText,
    surface = AmoledSurface,
    onSurface = HikariText,
    surfaceVariant = AmoledSurfaceVariant,
    onSurfaceVariant = HikariMuted,
    error = HikariError,
    outline = HikariMuted,
    outlineVariant = AmoledOutlineVariant,
    surfaceContainerLowest = AmoledContainerLowest,
    surfaceContainerLow = AmoledContainerLow,
    surfaceContainer = AmoledContainer,
    surfaceContainerHigh = AmoledContainerHigh,
    surfaceContainerHighest = AmoledContainerHighest,
    scrim = Color.Black,
)

val LocalThemeMode = compositionLocalOf { HikariThemeMode.DEFAULT }
val LocalAccent = compositionLocalOf { HikariAccent.DEFAULT_APP }

@Composable
fun pageBackground(): Color {
    val bg = MaterialTheme.colorScheme.background
    val mode = LocalThemeMode.current
    return when {
        bg.alpha >= 0.99f -> bg
        mode == HikariThemeMode.AMOLED -> AmoledBg
        // Glass: the page must stay see-through so the root gradient / aurora
        // behind every screen is visible. Returning an opaque navy here was
        // what made Glass look like plain black once Home painted its surface.
        mode == HikariThemeMode.GLASS -> Color.Transparent
        // See-through page colour over a light theme (custom background picture).
        bg.luminance() > 0.5f -> HikariLightBg
        else -> HikariBg
    }
}

/** Opaque canvas for full-screen layers sitting over another Scaffold (such as
 *  Hikari Music in Glass theme) so underlying pages never bleed through. */
@Composable
fun opaquePageBackground(): Color {
    val bg = MaterialTheme.colorScheme.background
    val mode = LocalThemeMode.current
    return when {
        bg.alpha >= 0.99f -> bg
        mode == HikariThemeMode.AMOLED -> AmoledBg
        mode == HikariThemeMode.GLASS -> Color(0xFF0B0E18)
        bg.luminance() > 0.5f -> HikariLightBg
        else -> HikariBg
    }
}

@Composable
fun HikariTheme(
    mode: HikariThemeMode = HikariThemeMode.DEFAULT,
    accent: HikariAccent = HikariAccent.DEFAULT_APP,
    uiScaleEnabled: Boolean = false,
    uiScale: Float = 1f,
    /** The app-wide font (Settings → Appearance & Theme → App font); null keeps the stock
     *  Material scale, which is what "System default" means. */
    fontFamily: FontFamily? = null,
    content: @Composable () -> Unit,
) {
    val base = LocalDensity.current
    val context = LocalContext.current
    val density = remember(base, context, uiScaleEnabled, uiScale) {
        if (!uiScaleEnabled) {
            base
        } else {
            val stable = runCatching { DisplayMetrics.DENSITY_DEVICE_STABLE / 160f }
                .getOrDefault(0f)
            val unit = if (stable > 0f) stable else base.density
            Density(
                density = unit * uiScale.coerceIn(0.7f, 1.3f),
                fontScale = 1f,
            )
        }
    }
    ExpressivePrefs.ensureLoaded(context)
    val dynamicEnabled = ExpressivePrefs.dynamicColor.collectAsState().value
    val softerBg = ExpressivePrefs.softerBg.collectAsState().value
    val isExpressive = mode.isExpressive
    val scheme = when (mode) {
        HikariThemeMode.DARK -> darkColors(accent)
        HikariThemeMode.LIGHT -> lightColors(accent)
        HikariThemeMode.GLASS -> glassColors(accent)
        HikariThemeMode.AMOLED -> amoledColors(accent)
        HikariThemeMode.EXPRESSIVE_LIGHT -> expressiveLightColorScheme(context, dynamicEnabled, softerBg)
        HikariThemeMode.EXPRESSIVE_DARK -> expressiveDarkColorScheme(context, dynamicEnabled, softerBg)
    }
    // While the user has a picture set as the app background (Settings ->
    // Customize -> Custom background) every page must let it show through. The
    // scheme's page colour is made see-through for that (the Dark Glass theme
    // already works this way), and the real colour is kept in
    // LocalPageScrim for the darkness layer that sits over the picture.
    val hasPicture = com.hikari.app.ui.CustomBackground.image != null
    // Settings → Appearance & Theme → Premium UI. Re-skins the whole app from
    // here (colours, shapes, type, press feedback); never on a television,
    // which has its own layout.
    com.hikari.app.ui.premium.PremiumUi.ensureLoaded(context)
    val premium = com.hikari.app.ui.premium.PremiumUi.enabled &&
        !com.hikari.app.tv.TvMode.current() &&
        !isExpressive
    val baseScheme = if (premium) {
        val premiumBase = com.hikari.app.ui.premium.premiumScheme(scheme, accent.mid, mode)
        // Spectrum feeds Material's secondary/tertiary too, so components that
        // use those roles join the curated mix instead of staying neutral.
        if (accent == HikariAccent.SPECTRUM) {
            premiumBase.copy(
                secondary = accent.secondary,
                tertiary = accent.tertiary,
            )
        } else premiumBase
    } else {
        scheme
    }
    com.hikari.app.customization.HikariCustomStore.init(context)
    val customCfg = com.hikari.app.customization.HikariCustomStore.config.collectAsState().value
    val customTintedScheme = if (customCfg.paletteSource == com.hikari.app.customization.PaletteSourceMode.CUSTOM_HEX) {
        val hexColor = com.hikari.app.customization.HikariCustomStore.parseHexColor(
            customCfg.customAccentHex,
            baseScheme.primary,
        )
        baseScheme.copy(
            primary = hexColor,
            onPrimary = inkOn(hexColor),
        )
    } else {
        baseScheme
    }
    val harmonizedScheme = when (customCfg.tonalHarmony) {
        com.hikari.app.customization.TonalHarmonyMode.MONOCHROME -> {
            val gray = androidx.compose.ui.graphics.lerp(customTintedScheme.primary, Color(0xFFCCCCCC), 0.72f)
            customTintedScheme.copy(primary = gray, secondary = gray, tertiary = gray, onPrimary = inkOn(gray))
        }
        com.hikari.app.customization.TonalHarmonyMode.MUTED -> customTintedScheme.copy(
            primary = androidx.compose.ui.graphics.lerp(customTintedScheme.primary, customTintedScheme.onSurface, 0.25f),
        )
        com.hikari.app.customization.TonalHarmonyMode.VIBRANT -> customTintedScheme.copy(
            primary = androidx.compose.ui.graphics.lerp(customTintedScheme.primary, Color.White, 0.14f),
        )
        com.hikari.app.customization.TonalHarmonyMode.BALANCED -> customTintedScheme
    }
    val oledScheme = if (customCfg.oledPitchBlack && !mode.isLight && !isExpressive) {
        harmonizedScheme.copy(
            background = Color.Black,
            surface = Color(0xFF07080B),
            surfaceContainerLowest = Color.Black,
            surfaceContainerLow = Color(0xFF07080B),
            surfaceContainer = Color(0xFF0C0E13),
        )
    } else {
        harmonizedScheme
    }
    val pureScheme = if (customCfg.pureBlackSurfaces && !mode.isLight && !isExpressive) {
        oledScheme.copy(
            background = Color.Black,
            surface = Color.Black,
            surfaceVariant = Color(0xFF050507),
            surfaceContainerLowest = Color.Black,
            surfaceContainerLow = Color.Black,
            surfaceContainer = Color.Black,
            surfaceContainerHigh = Color(0xFF050507),
            surfaceContainerHighest = Color(0xFF0A0A0D),
        )
    } else oledScheme
    ExpressiveRuntimePalette.sync(isExpressive, pureScheme)
    val shownScheme = if (hasPicture) {
        pureScheme.copy(background = pureScheme.background.copy(alpha = 0f))
    } else {
        pureScheme
    }
    CompositionLocalProvider(
        LocalDensity provides density,
        LocalContentColor provides pureScheme.onBackground,
        com.hikari.app.ui.LocalPageScrim provides pureScheme.background,
        com.hikari.app.ui.premium.LocalPremiumUi provides premium,
        LocalExpressiveUi provides isExpressive,
        LocalThemeMode provides mode,
        LocalAccent provides accent,
    ) {
        MaterialTheme(
            colorScheme = shownScheme,
            typography = typographyWith(fontFamily).let {
                when {
                    isExpressive -> expressiveTypography(it)
                    premium -> com.hikari.app.ui.premium.premiumTypography(it)
                    else -> it
                }
            },
            shapes = when {
                isExpressive -> ExpressiveShapes
                premium -> com.hikari.app.ui.premium.PremiumShapes
                else -> HikariShapes
            },
        ) {
            // Inside MaterialTheme on purpose: Material 3 installs its own ripple
            // as LocalIndication, and this has to be the one that wins.
            if (premium) {
                CompositionLocalProvider(
                    LocalIndication provides com.hikari.app.ui.premium.PremiumIndication,
                    content = content,
                )
            } else {
                content()
            }
        }
    }
}
