package com.hikari.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

data class GlassTokens(
    /** Fill at the card's top edge. */
    val fillTop: Color,
    /** Fill at the card's bottom edge — a whisper darker. That tiny falloff is
     *  what makes a flat panel read as glass instead of paint. */
    val fillBottom: Color,
    /** The hairline that separates a card from the page. */
    val border: Color,
    /** True for the dark, glass and AMOLED themes. */
    val dark: Boolean,
    /** Brightest point of the card's rim light (top edge). The rim fades from
     *  this to [border] down the card, which is what gives a surface the feel
     *  of catching light from above. Defaults keep older call sites valid. */
    val highlight: Color = border,
    /** A stronger edge for controls that must stand off the card they sit on
     *  (selected chips, focused inputs). */
    val borderStrong: Color = border,
)

@Composable
fun rememberGlassTokens(): GlassTokens {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val premium = com.hikari.app.ui.premium.isPremiumUi()
    val mode = LocalThemeMode.current
    val customCfg = com.hikari.app.customization.HikariCustomStore.config.collectAsState().value
    val glassBoost = customCfg.liquidGlassUi && customCfg.stageGlassCards
    val forcePure = customCfg.pureBlackSurfaces && dark && !mode.isExpressive
    val forceOled = customCfg.oledPitchBlack && dark && !mode.isExpressive
    val expressiveCard = MaterialTheme.colorScheme.surfaceContainerLow
    val expressiveBorder = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (dark) 0.25f else 0.18f)
    return remember(dark, premium, mode, glassBoost, forceOled, forcePure, expressiveCard, expressiveBorder) {
        if (mode.isExpressive) {
            GlassTokens(
                fillTop = expressiveCard,
                fillBottom = expressiveCard,
                border = expressiveBorder,
                dark = dark,
                highlight = expressiveCard,
                borderStrong = expressiveBorder.copy(alpha = 0.45f),
            )
        } else if (forcePure) {
            GlassTokens(
                fillTop = Color.Black,
                fillBottom = Color.Black,
                border = Color.White.copy(alpha = 0.12f),
                dark = true,
                highlight = Color.White.copy(alpha = 0.18f),
                borderStrong = Color.White.copy(alpha = 0.24f),
            )
        } else if (forceOled || (premium && mode == HikariThemeMode.AMOLED)) {
            // AMOLED + Premium: true black OLED obsidian cards (never milky white glass),
            // with a razor-sharp specular top hairline so cards separate cleanly on #000000.
            GlassTokens(
                fillTop = Color(0xFF0C0D12),
                fillBottom = Color(0xFF06070A),
                border = Color.White.copy(alpha = 0.085f),
                dark = true,
                highlight = Color.White.copy(alpha = 0.24f),
                borderStrong = Color.White.copy(alpha = 0.22f),
            )
        } else if (premium && mode == HikariThemeMode.GLASS) {
            // Dark Glass + Premium: crisp midnight-sapphire frosted panes (readable, zero muddy brown).
            GlassTokens(
                fillTop = Color(0xBC101830),
                fillBottom = Color(0xAC090F20),
                border = Color(0x28CFE0FF),
                dark = true,
                highlight = Color(0x5CE4EEFF),
                borderStrong = Color(0x4ADCE8FF),
            )
        } else if (premium && dark) {
            // Hikari Dark + Premium: deep elevated ink with subtle top rim.
            GlassTokens(
                fillTop = Color.White.copy(alpha = 0.085f),
                fillBottom = Color.White.copy(alpha = 0.032f),
                border = Color.White.copy(alpha = 0.095f),
                dark = true,
                highlight = Color.White.copy(alpha = 0.30f),
                borderStrong = Color.White.copy(alpha = 0.24f),
            )
        } else if (premium) {
            GlassTokens(
                fillTop = Color.White,
                fillBottom = Color(0xFFFAF9FD),
                border = Color.Black.copy(alpha = 0.065f),
                dark = false,
                highlight = Color.White,
                borderStrong = Color.Black.copy(alpha = 0.15f),
            )
        } else if (dark) {
            GlassTokens(
                fillTop = Color.White.copy(alpha = 0.080f),
                fillBottom = Color.White.copy(alpha = 0.038f),
                border = Color.White.copy(alpha = 0.085f),
                dark = true,
                highlight = Color.White.copy(alpha = 0.20f),
                borderStrong = Color.White.copy(alpha = 0.18f),
            )
        } else {
            GlassTokens(
                fillTop = Color.White,
                fillBottom = Color.White,
                border = Color.Black.copy(alpha = 0.07f),
                dark = false,
                highlight = Color.White,
                borderStrong = Color.Black.copy(alpha = 0.14f),
            )
        }
    }
}
