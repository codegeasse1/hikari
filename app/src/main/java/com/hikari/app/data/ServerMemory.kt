package com.hikari.app.data

import java.util.concurrent.ConcurrentHashMap

/**
 * A14-1: which servers of a provider actually played (first frame) and which
 * failed — kept across restarts so Play starts on a known-good server instead
 * of retrying a dead one first.
 *
 * List order: played-before first, untried middle, failed last. One failed
 * tap demotes immediately ([failed]); one played frame promotes ([played]).
 * Bounded: 60 providers x 8 server names. Scores decay toward 0 on read so a
 * host fixed server-side recovers by itself.
 */
object ServerMemory {
    private const val MAX_APIS = 60
    private const val MAX_NAMES = 8

    private val scores = ConcurrentHashMap<String, LinkedHashMap<String, Int>>()

    /** Strip quality tags ("Vidplay 1080p" -> "vidplay") for stable identity. */
    fun nameOf(rawName: String, source: String = ""): String {
        val base = rawName.ifBlank { source }
        return base.replace(Regex("""\b\d{3,4}p\b|\[.*?]|\(.*?\)"""), " ")
            .trim().lowercase().ifEmpty { source.lowercase() }
    }

    /** -1 failed before, 0 unknown, +1 played before. */
    fun bucket(api: String, rawName: String, source: String = ""): Int {
        val v = scores[api]?.get(nameOf(rawName, source)) ?: 0
        return v.coerceIn(-1, 1)
    }

    fun played(api: String, rawName: String, source: String = "") =
        bump(api, nameOf(rawName, source), +2)

    fun failed(api: String, rawName: String, source: String = "") =
        bump(api, nameOf(rawName, source), -1)

    fun order(api: String, names: List<String>): List<String> {
        val m = scores[api] ?: return names
        return names.sortedWith(compareBy({ (m[nameOf(it)] ?: 0) < 0 }, { -((m[nameOf(it)] ?: 0)) }))
    }

    @Synchronized
    private fun bump(api: String, name: String, by: Int) {
        if (api.isBlank() || name.isBlank()) return
        val m = scores.getOrPut(api) { LinkedHashMap() }
        val v = ((m.remove(name) ?: 0) + by).coerceIn(-4, 5)
        m[name] = v
        while (m.size > MAX_NAMES) m.remove(m.keys.first())
        while (scores.size > MAX_APIS) {
            scores.keys.firstOrNull { it != api }?.let { scores.remove(it) } ?: break
        }
    }
}
