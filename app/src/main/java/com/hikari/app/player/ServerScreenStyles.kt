package com.hikari.app.player

/**
 * Which look the server list page uses (Studio Hub → Server Pages, or
 * Settings → Customize → Server screen style).
 *
 * Includes the 2 original styles plus 5 genuinely distinct redesigned layouts.
 */
object ServerScreenStyles {

    const val CLASSIC = "classic"
    const val STREAMS = "streams"
    const val THEATER_DOCK = "theater_dock"
    const val TIMELINE_RAIL = "timeline_rail"
    const val MATRIX_TILES = "matrix_tiles"
    const val EDITORIAL_SHEET = "editorial_sheet"
    const val SPLIT_CONSOLE = "split_console"

    val ALL = listOf(
        CLASSIC,
        STREAMS,
        THEATER_DOCK,
        TIMELINE_RAIL,
        MATRIX_TILES,
        EDITORIAL_SHEET,
        SPLIT_CONSOLE,
    )

    @Volatile
    private var current: String = TIMELINE_RAIL

    fun namespace(raw: String?): String = when (raw?.trim()?.lowercase()) {
        STREAMS -> STREAMS
        THEATER_DOCK, "theater", "dock" -> THEATER_DOCK
        TIMELINE_RAIL, "timeline", "rail" -> TIMELINE_RAIL
        MATRIX_TILES, "matrix", "tiles", "grid" -> MATRIX_TILES
        EDITORIAL_SHEET, "editorial", "magazine" -> EDITORIAL_SHEET
        SPLIT_CONSOLE, "split", "console" -> SPLIT_CONSOLE
        else -> CLASSIC
    }

    fun setCurrent(raw: String?) {
        current = namespace(raw)
    }

    fun current(): String = current

    /** True when using the original "Streams list" page or any of the 5 new redesigned layouts. */
    fun isStreams(): Boolean = current != CLASSIC

    fun isCustomPage(): Boolean = current != CLASSIC
}
