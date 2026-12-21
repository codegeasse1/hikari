package com.hikari.app.net

import android.net.Uri
import android.os.SystemClock
import com.hikari.app.data.Logs
import java.util.concurrent.ConcurrentHashMap

/**
 * Ported from KizaKu's `TvServerManager`: tracks real-time TTFF (time to first frame),
 * rebuffer/stall bursts, fatal errors, and temporary quarantine windows per server URL
 * and per CDN host so Hikari's failover skips slow/broken servers automatically.
 */
object ServerHealthTracker {
    private const val TAG = "ServerHealth"
    private const val FATAL_QUARANTINE_MS = 3 * 60_000L
    private const val STALL_QUARANTINE_MS = 90_000L
    private const val STALL_WINDOW_MS = 60_000L

    private class Record(
        var score: Int = 78,
        var lastTtffMs: Long = -1L,
        var fatalErrors: Int = 0,
        var quarantinedUntilMs: Long = 0L,
        val recentStalls: ArrayDeque<Long> = ArrayDeque(),
    )

    private val urlRecords = ConcurrentHashMap<String, Record>()
    private val hostRecords = ConcurrentHashMap<String, Record>()
    private val startTimes = ConcurrentHashMap<String, Long>()

    private fun hostOf(url: String): String =
        runCatching { Uri.parse(url).host.orEmpty().lowercase() }.getOrDefault("")

    fun recordStart(url: String) {
        if (url.isBlank()) return
        startTimes[url] = SystemClock.elapsedRealtime()
    }

    fun recordFirstFrame(url: String) {
        if (url.isBlank()) return
        val started = startTimes.remove(url) ?: return
        val ttffMs = (SystemClock.elapsedRealtime() - started).coerceAtLeast(1L)
        val bonus = when {
            ttffMs < 2_000L -> 14
            ttffMs < 4_500L -> 8
            ttffMs > 10_000L -> -4
            else -> 4
        }
        val rec = urlRecords.getOrPut(url) { Record() }
        synchronized(rec) {
            rec.lastTtffMs = ttffMs
            rec.fatalErrors = 0
            rec.quarantinedUntilMs = 0L
            rec.recentStalls.clear()
            rec.score = (rec.score + bonus).coerceIn(15, 100)
        }
        val h = hostOf(url)
        if (h.isNotEmpty()) {
            val hr = hostRecords.getOrPut(h) { Record() }
            synchronized(hr) {
                hr.lastTtffMs = ttffMs
                hr.score = (hr.score + 6).coerceIn(20, 100)
            }
        }
        Logs.log(TAG, "first frame ${ttffMs}ms host=$h score=${rec.score}")
    }

    fun recordRebuffer(url: String): Boolean {
        if (url.isBlank()) return false
        val now = SystemClock.elapsedRealtime()
        val rec = urlRecords.getOrPut(url) { Record() }
        var shouldSwitch = false
        synchronized(rec) {
            while (rec.recentStalls.isNotEmpty() && now - rec.recentStalls.first() > STALL_WINDOW_MS) {
                rec.recentStalls.removeFirst()
            }
            rec.recentStalls.addLast(now)
            rec.score = (rec.score - 6).coerceIn(10, 100)
            if (rec.recentStalls.size >= 5) {
                rec.quarantinedUntilMs = now + STALL_QUARANTINE_MS
                shouldSwitch = true
            }
        }
        if (shouldSwitch) {
            Logs.log(TAG, "quarantined stalling stream host=${hostOf(url)} for ${STALL_QUARANTINE_MS / 1000}s")
        }
        return shouldSwitch
    }

    fun recordFatalError(url: String) {
        if (url.isBlank()) return
        val now = SystemClock.elapsedRealtime()
        val rec = urlRecords.getOrPut(url) { Record() }
        synchronized(rec) {
            rec.fatalErrors += 1
            rec.score = (rec.score - 28).coerceIn(0, 100)
            rec.quarantinedUntilMs = now + FATAL_QUARANTINE_MS
        }
        val h = hostOf(url)
        if (h.isNotEmpty()) {
            val hr = hostRecords.getOrPut(h) { Record() }
            synchronized(hr) {
                hr.score = (hr.score - 6).coerceIn(15, 100)
            }
        }
    }

    fun isQuarantined(url: String): Boolean {
        if (url.isBlank()) return false
        val rec = urlRecords[url] ?: return false
        val now = SystemClock.elapsedRealtime()
        return synchronized(rec) { now < rec.quarantinedUntilMs }
    }

    fun score(url: String): Int {
        if (url.isBlank()) return 50
        val now = SystemClock.elapsedRealtime()
        val uRec = urlRecords[url]
        val h = hostOf(url)
        val hRec = if (h.isNotEmpty()) hostRecords[h] else null
        val uScore = uRec?.let { r ->
            synchronized(r) {
                if (now < r.quarantinedUntilMs) -100 else r.score
            }
        } ?: 78
        val hScore = hRec?.let { r -> synchronized(r) { r.score } } ?: 78
        return if (uScore < 0) -100 else ((uScore * 7 + hScore * 3) / 10)
    }

    fun clearAll() {
        urlRecords.clear()
        hostRecords.clear()
        startTimes.clear()
    }
}
