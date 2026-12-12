package com.hikari.app.data

private val RX_SUB_DUB = Regex("""\((sub|dub|subbed|dubbed|eng(lish)?|raw)|\[(sub|dub)]""")
private val RX_EP_PREFIX = Regex("""^\s*(ep(isode)?\.?\s*\d+\s*[-:·.]?\s*)""")
private val RX_NON_WORD = Regex("""[^\p{L}\p{N}]+""")

/**
 * A14-3: finds the SAME episode in another version (Sub/Dub) of a title.
 * Never matches by list position: dub lists are often shorter or start
 * later, so "same index" is a different episode. Season missing == season 1.
 */
object EpisodeMatcher {
    data class Ep(val season: Int?, val episode: Int?, val name: String?)

    /** Index of [current] inside [candidates], or -1 when absent. */
    fun match(
        currentSeason: Int?,
        currentEpisode: Int?,
        currentName: String?,
        candidates: List<Ep>,
    ): Int {
        if (candidates.isEmpty()) return -1
        if (currentEpisode != null) {
            val exact = candidates.indexOfFirst {
                it.episode == currentEpisode && sameSeason(it.season, currentSeason)
            }
            if (exact >= 0) return exact
            val byNumber = candidates.withIndex().filter { it.value.episode == currentEpisode }
            if (byNumber.size == 1 &&
                (currentSeason == null || byNumber[0].value.season == null)
            ) return byNumber[0].index
        }
        val key = normalize(currentName)
        if (key.length >= 3) {
            val byName = candidates.indexOfFirst { normalize(it.name) == key }
            if (byName >= 0) return byName
        }
        return -1
    }

    private fun sameSeason(a: Int?, b: Int?) = (a ?: 1) == (b ?: 1)

    internal fun normalize(name: String?): String = name.orEmpty().lowercase()
        .replace(RX_SUB_DUB, " ")
        .replace(RX_EP_PREFIX, " ")
        .replace(RX_NON_WORD, " ").trim()
}
