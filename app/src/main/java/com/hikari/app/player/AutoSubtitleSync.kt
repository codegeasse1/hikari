package com.hikari.app.player

import kotlin.math.abs
import kotlin.math.sqrt

/**
 * Lightweight, zero-dependency automatic subtitle synchronizer.
 *
 * Aligns external subtitle cue timestamps (`.srt`, `.vtt`, `.ass`/`.ssa`)
 * against the live audio RMS energy envelope captured by [VolumeBoostProcessor]
 * using mean-centered normalized cross-correlation over `-30s .. +30s`
 * (100 ms resolution).
 *
 * Honest scope: works best on normal dialogue within ±30 seconds of drift.
 * Silent intros, pure music, or offsets larger than ±30s require a few seconds
 * of active dialogue (or manual fine-tuning in the Sync row).
 */
class AutoSubtitleSync {

    data class Cue(val startMs: Long, val endMs: Long)

    data class SyncResult(
        val offsetMs: Long,
        val confidence: Float,
        val snr: Float,
        val bucketsUsed: Int,
    )

    companion object {
        const val BUCKET_MS = 100L
        const val MAX_OFFSET_MS = 30_000L
        private const val MAX_LAGS = (MAX_OFFSET_MS / BUCKET_MS).toInt() // 300 buckets each way
        private const val MAX_BUCKETS = 3_000 // 5 minutes of 100 ms audio energy
        private const val MIN_AUDIO_BUCKETS = 120 // >= 12s of audio before auto-syncing
        private const val MIN_CONFIDENCE = 0.18f
        private const val MIN_SNR = 1.25f

        private val SRT_VTT_RANGE = Regex(
            """(\d{1,2}:)?(\d{2}):(\d{2})[,.](\d{3})\s*-->\s*(\d{1,2}:)?(\d{2}):(\d{2})[,.](\d{3})""",
        )
        private val ASS_DIALOGUE = Regex(
            """^Dialogue:\s*\d+\s*,\s*(\d+):(\d{2}):(\d{2})\.(\d{2,3})\s*,\s*(\d+):(\d{2}):(\d{2})\.(\d{2,3})""",
            RegexOption.IGNORE_CASE,
        )

        /** Parses `.srt`, `.vtt`, and `.ass`/`.ssa` subtitle text into time ranges. */
        fun parseCues(rawText: String): List<Cue> {
            if (rawText.isBlank()) return emptyList()
            val out = ArrayList<Cue>(256)
            for (rawLine in rawText.lineSequence()) {
                val line = rawLine.trim()
                if (line.isEmpty()) continue
                val m = SRT_VTT_RANGE.find(line)
                if (m != null) {
                    val sH = m.groupValues[1].trimEnd(':').toLongOrNull() ?: 0L
                    val sM = m.groupValues[2].toLongOrNull() ?: continue
                    val sS = m.groupValues[3].toLongOrNull() ?: continue
                    val sMs = m.groupValues[4].toLongOrNull() ?: continue
                    val eH = m.groupValues[5].trimEnd(':').toLongOrNull() ?: 0L
                    val eM = m.groupValues[6].toLongOrNull() ?: continue
                    val eS = m.groupValues[7].toLongOrNull() ?: continue
                    val eMs = m.groupValues[8].toLongOrNull() ?: continue
                    val start = (((sH * 60 + sM) * 60) + sS) * 1000L + sMs
                    val end = (((eH * 60 + eM) * 60) + eS) * 1000L + eMs
                    if (end > start && end - start < 30_000L) out.add(Cue(start, end))
                    continue
                }
                if (line.startsWith("Dialogue:", ignoreCase = true)) {
                    val am = ASS_DIALOGUE.find(line) ?: continue
                    val sH = am.groupValues[1].toLongOrNull() ?: continue
                    val sM = am.groupValues[2].toLongOrNull() ?: continue
                    val sS = am.groupValues[3].toLongOrNull() ?: continue
                    val sFracRaw = am.groupValues[4]
                    val sFrac = (sFracRaw.toLongOrNull() ?: 0L) * if (sFracRaw.length == 2) 10L else 1L
                    val eH = am.groupValues[5].toLongOrNull() ?: continue
                    val eM = am.groupValues[6].toLongOrNull() ?: continue
                    val eS = am.groupValues[7].toLongOrNull() ?: continue
                    val eFracRaw = am.groupValues[8]
                    val eFrac = (eFracRaw.toLongOrNull() ?: 0L) * if (eFracRaw.length == 2) 10L else 1L
                    val start = (((sH * 60 + sM) * 60) + sS) * 1000L + sFrac
                    val end = (((eH * 60 + eM) * 60) + eS) * 1000L + eFrac
                    if (end > start && end - start < 30_000L) out.add(Cue(start, end))
                }
            }
            return out
        }
    }

    private val lock = Any()
    private val energyTimes = LongArray(MAX_BUCKETS)
    private val energyVals = FloatArray(MAX_BUCKETS)
    private var energyHead = 0
    private var energyCount = 0
    private var lastBucket = Long.MIN_VALUE

    @Volatile
    private var cues: List<Cue> = emptyList()

    @Volatile
    var activeLabel: String = ""
        private set

    fun hasSubtitle(): Boolean = cues.isNotEmpty()

    fun loadSubtitleText(label: String, rawText: String) {
        activeLabel = label
        cues = parseCues(rawText)
    }

    fun resetAll() {
        synchronized(lock) {
            energyHead = 0
            energyCount = 0
            lastBucket = Long.MIN_VALUE
        }
        cues = emptyList()
        activeLabel = ""
    }

    fun clearEnergy() {
        synchronized(lock) {
            energyHead = 0
            energyCount = 0
            lastBucket = Long.MIN_VALUE
        }
    }

    /** Records one 100 ms RMS audio energy sample (safe to call from audio thread). */
    fun recordEnergy(posMs: Long, rms: Float) {
        if (posMs < 0L || rms.isNaN() || rms.isInfinite()) return
        val bucket = posMs / BUCKET_MS
        synchronized(lock) {
            if (bucket == lastBucket && energyCount > 0) {
                val prevIdx = (energyHead - 1 + MAX_BUCKETS) % MAX_BUCKETS
                // Smooth max/blend within the same 100 ms bucket.
                energyVals[prevIdx] = (energyVals[prevIdx] * 0.6f) + (rms * 0.4f)
                return
            }
            lastBucket = bucket
            energyTimes[energyHead] = bucket
            energyVals[energyHead] = rms
            energyHead = (energyHead + 1) % MAX_BUCKETS
            if (energyCount < MAX_BUCKETS) energyCount++
        }
    }

    /** Number of distinct 100 ms audio buckets currently captured. */
    fun capturedBuckets(): Int = synchronized(lock) { energyCount }

    /**
     * Runs normalized cross-correlation between captured audio RMS energy and
     * active subtitle cue timing. Returns null when there is not yet enough
     * dialogue or no lag clears the confidence & SNR thresholds.
     *
     * Sign convention matches Hikari's `subtitleOffsetMs`:
     *   positive offsetMs => delays subtitles (adds to cue start/end times).
     */
    fun computeBestOffset(requireStrict: Boolean = true): SyncResult? {
        val localCues = cues
        if (localCues.size < 3) return null

        val n: Int
        val times: LongArray
        val vals: FloatArray
        synchronized(lock) {
            n = energyCount
            if (n < (if (requireStrict) MIN_AUDIO_BUCKETS else 50)) return null
            times = LongArray(n)
            vals = FloatArray(n)
            val start = (energyHead - n + MAX_BUCKETS) % MAX_BUCKETS
            for (i in 0 until n) {
                val idx = (start + i) % MAX_BUCKETS
                times[i] = energyTimes[idx]
                vals[i] = energyVals[idx]
            }
        }

        // Convert sparse (bucket, rms) into a contiguous map window around captured span.
        var minB = Long.MAX_VALUE
        var maxB = Long.MIN_VALUE
        for (i in 0 until n) {
            if (times[i] < minB) minB = times[i]
            if (times[i] > maxB) maxB = times[i]
        }
        val span = (maxB - minB + 1L).toInt()
        if (span < 40 || span > 12_000) return null

        // Build mean-centered audio energy array + soft presence mask.
        val audio = FloatArray(span)
        val present = BooleanArray(span)
        var sumA = 0.0
        var countA = 0
        for (i in 0 until n) {
            val pos = (times[i] - minB).toInt()
            if (pos in 0 until span) {
                audio[pos] = vals[i]
                present[pos] = true
                sumA += vals[i]
                countA++
            }
        }
        if (countA < 40) return null
        val meanA = (sumA / countA).toFloat()
        var varA = 0.0
        for (i in 0 until span) {
            if (present[i]) {
                val d = audio[i] - meanA
                audio[i] = d
                varA += d * d
            }
        }
        val normA = sqrt(varA)
        if (normA < 1e-4) return null // pure silence

        // Build subtitle binary speech-activity vector padded by ±MAX_LAGS.
        val subStartB = minB - MAX_LAGS
        val subEndB = maxB + MAX_LAGS
        val subLen = (subEndB - subStartB + 1L).toInt()
        val sub = FloatArray(subLen)
        var activeSubCount = 0
        for (c in localCues) {
            val cs = c.startMs / BUCKET_MS
            val ce = c.endMs / BUCKET_MS
            if (ce < subStartB || cs > subEndB) continue
            val lo = (cs - subStartB).coerceAtLeast(0L).toInt()
            val hi = (ce - subStartB).coerceAtMost((subLen - 1).toLong()).toInt()
            for (k in lo..hi) {
                if (sub[k] == 0f) {
                    sub[k] = 1f
                    activeSubCount++
                }
            }
        }
        if (activeSubCount < 8) return null // too little subtitle text in this window

        // Cross-correlate: lag L means shifting subtitle cues by +L buckets
        // so cue at (t - L) aligns with audio at t.
        var bestLag = 0
        var bestCorr = -1f
        val corrs = FloatArray(MAX_LAGS * 2 + 1)
        for (lag in -MAX_LAGS..MAX_LAGS) {
            var dot = 0.0
            var sumS = 0.0
            var sumS2 = 0.0
            val baseOffset = MAX_LAGS - lag
            for (i in 0 until span) {
                if (!present[i]) continue
                val s = sub[baseOffset + i]
                if (s > 0f) {
                    dot += audio[i] * s
                    sumS += s
                    sumS2 += s * s
                }
            }
            val meanS = sumS / countA
            val varS = (sumS2 - countA * meanS * meanS).coerceAtLeast(0.0)
            val denom = normA * sqrt(varS)
            val c = if (denom > 1e-6) (dot / denom).toFloat() else 0f
            corrs[lag + MAX_LAGS] = c
            if (c > bestCorr) {
                bestCorr = c
                bestLag = lag
            }
        }

        // Compute SNR against best peak at least 1.5s away from bestLag.
        var secondBest = 0.05f
        for (lag in -MAX_LAGS..MAX_LAGS) {
            if (abs(lag - bestLag) < 15) continue
            val v = corrs[lag + MAX_LAGS]
            if (v > secondBest) secondBest = v
        }
        val snr = bestCorr / secondBest.coerceAtLeast(0.05f)
        val minConf = if (requireStrict) MIN_CONFIDENCE else 0.12f
        val minSnr = if (requireStrict) MIN_SNR else 1.12f
        if (bestCorr < minConf || snr < minSnr) return null

        val offsetMs = (bestLag * BUCKET_MS).coerceIn(-MAX_OFFSET_MS, MAX_OFFSET_MS)
        return SyncResult(offsetMs, bestCorr, snr, countA)
    }
}
