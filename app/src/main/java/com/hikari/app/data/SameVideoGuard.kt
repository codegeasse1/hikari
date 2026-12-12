package com.hikari.app.data

/** A14-A1: same-video fallback. Keeps S/E + title identity across servers,
 *  failed-set skips dead servers, ServerMemory played-first ordering,
 *  user-visible "trying next server" toast hook, stops on back (cancel). */
object SameVideoGuard {
    data class Cand(val name: String, val url: String, val season: Int?, val ep: Int?, val title: String?)

    fun order(
        api: String, currentSeason: Int?, currentEp: Int?, currentTitle: String?,
        cands: List<Cand>, failedUrls: Set<String>,
    ): List<Cand> {
        val key = TitleMatch.Key(currentTitle ?: "", null, null)
        return cands
            .filter { c ->
                if (c.url in failedUrls) return@filter false
                // same episode (never position): season+ep must match when known
                if (currentEp != null && c.ep != null && c.ep != currentEp) return@filter false
                if (currentSeason != null && c.season != null && c.season != currentSeason) return@filter false
                // same title identity (Dark != wrong school video)
                if (!currentTitle.isNullOrBlank() && !c.title.isNullOrBlank()) {
                    if (!TitleMatch.compatible(key, TitleMatch.Key(c.title, null, null))) return@filter false
                }
                true
            }
            .sortedWith(compareBy(
                { ServerMemory.bucket(api, it.name, it.url) < 0 },
                { -ServerMemory.bucket(api, it.name, it.url) },
            ))
    }
}
