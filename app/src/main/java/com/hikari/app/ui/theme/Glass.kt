package com.hikari.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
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
    return remember(dark) {
        if (dark) {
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
