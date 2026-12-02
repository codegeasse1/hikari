package com.hikari.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/**
 * Corner-radius scale for the whole app.
 *
 * Hikari used to hard-code a dozen different radii (6, 8, 10, 12, 14 …) and
 * never gave Material a shape scale, so every stock Button / Card / Dialog /
 * Chip / TextField / Menu / Sheet kept Material's defaults. Wiring this into
 * [HikariTheme] restyles all of them at once and gives new code a vocabulary:
 *
 *   xs  8   small tags, tiny thumbnails
 *   sm  12  chips, inputs, small buttons
 *   md  16  list rows, posters, medium cards
 *   lg  22  cards, sheets, panels
 *   xl  28  dialogs, hero panels
 */
object HikariRadius {
    val xs = 8.dp
    val sm = 12.dp
    val md = 16.dp
    val lg = 22.dp
    val xl = 28.dp
}

val HikariShapes = Shapes(
    extraSmall = RoundedCornerShape(HikariRadius.xs),
    small = RoundedCornerShape(HikariRadius.sm),
    medium = RoundedCornerShape(HikariRadius.md),
    large = RoundedCornerShape(HikariRadius.lg),
    extraLarge = RoundedCornerShape(HikariRadius.xl),
)
