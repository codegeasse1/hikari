package com.hikari.app.data

/** A14 D12-D14: catalog/search fan-out caps so search stays fast.
 *  Max 6 providers at once, 12s per provider, 20s total budget,
 *  slow-extension quarantine (3 slow runs -> last), working-set first. */
object SearchTuning {
    const val MAX_PROVIDER_FANOUT = 6
    const val PER_PROVIDER_MS = 12_000L
    const val TOTAL_BUDGET_MS = 20_000L
    const val SLOW_RUNS_QUARANTINE = 3
    private val slowRuns = java.util.concurrent.ConcurrentHashMap<String, Int>()
    private val workingSet = java.util.Collections.newSetFromMap(java.util.concurrent.ConcurrentHashMap<String, Boolean>())
    fun markSlow(id: String) { slowRuns[id] = (slowRuns[id] ?: 0) + 1 }
    fun markFast(id: String) { slowRuns.remove(id); if (workingSet.size < 40) workingSet.add(id) }
    fun quarantined(id: String) = (slowRuns[id] ?: 0) >= SLOW_RUNS_QUARANTINE
    fun order(ids: List<String>): List<String> = ids.sortedWith(compareBy({ quarantined(it) }, { it !in workingSet }))
}
