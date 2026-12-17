package com.hikari.app.music

import android.media.audiofx.DynamicsProcessing
import android.os.Build
import com.hikari.app.data.Logs

/**
 * DynamicsProcessing tone chain (VxMusic ModernDynamicsEffect), kept in its
 * own class so API 26/27 devices never load the API 28 class. Only ever
 * called when Build.VERSION.SDK_INT >= P.
 */
object VxDynamicsFx {
    private const val TAG = "HikariVxFx"
    @Volatile private var proc: DynamicsProcessing? = null

    fun hasInstance(): Boolean = proc != null

    fun apply(sid: Int, gainsDb: FloatArray): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return false
        val p = proc ?: runCatching {
            val config = DynamicsProcessing.Config.Builder(
                DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,
                2,
                true,
                VxSettings.EQ_FREQS.size,
                false,
                0,
                false,
                0,
                true,
            ).build()
            DynamicsProcessing(0, sid, config)
        }.onFailure { Logs.log(TAG, "DynamicsProcessing create failed: " + it.message) }.getOrNull() ?: return false
        proc = p
        if (!runCatching { p.hasControl() }.getOrDefault(false)) {
            Logs.log(TAG, "DynamicsProcessing hasControl=false on this audio route, falling back to legacy Equalizer")
            runCatching { p.release() }
            proc = null
            return false
        }
        return runCatching {
            val maximumBoost = (gainsDb.maxOrNull() ?: 0f).coerceAtLeast(0f)
            p.setInputGainAllChannelsTo(-(maximumBoost - 1.0f).coerceAtLeast(0f))
            val preEq = DynamicsProcessing.Eq(true, true, VxSettings.EQ_FREQS.size)
            VxSettings.EQ_FREQS.forEachIndexed { index, frequency ->
                preEq.setBand(
                    index,
                    DynamicsProcessing.EqBand(true, frequency.toFloat(), gainsDb.getOrElse(index) { 0f }),
                )
            }
            p.setPreEqAllChannelsTo(preEq)
            p.setLimiterAllChannelsTo(
                DynamicsProcessing.Limiter(true, true, 0, 1.0f, 120.0f, 12.0f, -1.0f, 0.0f),
            )
            p.enabled = true
            Logs.log(TAG, "DynamicsProcessing applied")
        }.onFailure { Logs.log(TAG, "DynamicsProcessing apply failed: " + it.message) }.isSuccess
    }

    fun disable() {
        runCatching { proc?.enabled = false }
    }

    fun release() {
        runCatching { proc?.release() }
        proc = null
    }
}
