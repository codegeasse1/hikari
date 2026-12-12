package com.hikari.app.data

private val YEAR_RX = Regex("""(?<![0-9])(19[0-9]{2}|20[0-9]{2})(?![0-9])""")
private val BRACKETS_RX = Regex("""[[(\[{【][^\])}】]*[\])}】]""")
private val NOISE_RX = Regex(
    """\b(2160p|1080p|720p|480p|360p|4k|uhd|fhd|hdr10|hdr|10bit|x26[45]|h\.?26[45]|hevc|avc|""" +
        """web[ ._-]?dl|web[ ._-]?rip|webrip|hdrip|brrip|bluray|blu[ ._-]?ray|dvdrip|hdtc|hdcam|camrip|hdts|pre[ ._-]?dvd|""" +
        """dual[ ._-]?audio|multi[ ._-]?audio|hindi[ ._-]?dubbed|dubbed|dub|subbed|esubs?|msubs?|""" +
        """full[ ._-]?movie|watch[ ._-]?online|free[ ._-]?download)\b""",
    RegexOption.IGNORE_CASE,
)
private val NOT_WORD_RX = Regex("""[^\p{L}\p{N}]+""")

/**
 * A14-2+8: title identity across providers. A title is its name minus release
 * noise (quality, rip, audio, brackets) plus its year. Years must not
 * contradict (missing year matches any); film vs series never merge. Single
 * generic words ("Dark") never match by text alone — caller must also match
 * year/type or TMDB id.
 */
object TitleMatch {
    data class Key(val base: String, val year: Int?, val series: Boolean?)

    fun key(name: String, type: String?): Key {
        val year = YEAR_RX.findAll(name).lastOrNull()?.value?.toIntOrNull()
        var s = BRACKETS_RX.replace(name, " ")
        s = YEAR_RX.replace(s, " ")
        s = NOISE_RX.replace(s, " ")
        s = NOT_WORD_RX.replace(s.lowercase(), " ").trim()
        if (s.isEmpty()) s = "\u0000" + name.lowercase()
        return Key(s, year, seriesOf(type))
    }

    private fun seriesOf(type: String?): Boolean? = when (type?.lowercase()) {
        null, "" -> null
        "movie", "animemovie", "torrent" -> false
        "tvseries", "anime", "ova", "asiandrama", "cartoon", "documentary" -> true
        else -> null
    }

    /** 0..100: exact > prefix > contains > all-words > some-words. */
    fun score(query: String, title: String): Int {
        val q = norm(query); val t = norm(title)
        if (q.isEmpty() || t.isEmpty()) return 0
        if (t == q) return 100
        if (t.startsWith("$q ") || t.startsWith(q)) return 85
        val qt = q.split(' ').filter { it.isNotEmpty() }
        if (qt.isEmpty()) return 0
        val set = t.split(' ').toSet()
        val hits = qt.count { w -> w in set || set.any { it.startsWith(w) && w.length >= 3 } }
        if (t.contains(q)) return 70
        if (hits == qt.size) return 60
        return (hits * 40) / qt.size
    }

    private fun norm(s: String): String =
        NOT_WORD_RX.replace(s.lowercase(), " ").trim()

    /** True when [a] and [b] may be the same title (years/series compatible). */
    fun compatible(a: Key, b: Key, singleWordOk: Boolean = false): Boolean {
        if (a.base != b.base) return false
        if (a.year != null && b.year != null && a.year != b.year) return false
        if (a.series != null && b.series != null && a.series != b.series) return false
        if (!singleWordOk && a.base.length < 5 && a.year == null && b.year == null) return false
        return true
    }
}
