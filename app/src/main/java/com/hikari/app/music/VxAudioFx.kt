package com.hikari.app.music

import android.content.Context
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.os.Build
import com.hikari.app.data.Logs
import kotlin.math.ln
import kotlin.math.roundToInt

/**
 * Android AudioFX layer (VxMusic-style).
 * Combined curve = Studio Master (when clarity is on) + the user's own EQ
 * gains, clamped to ±8 dB (VxMusic's buildCombinedCurve). Applied with
 * DynamicsProcessing on API 28+ (exact 15 band frequencies, input-gain
 * headroom, limiter) with a fallback to the platform Equalizer mapped by
 * log-frequency interpolation. Bit-Perfect releases everything.
 */
object VxAudioFx {
    private const val TAG = "HikariVxFx"
    @Volatile private var eq: Equalizer? = null
    @Volatile private var loud: LoudnessEnhancer? = null
    @Volatile private var sessionId: Int = -1
    @Volatile private var eqSession: Int = -1

    fun attach(ctx: Context, audioSessionId: Int) {
        try {
            Logs.log(TAG, "attach called sid=$audioSessionId current=$sessionId")
            if (audioSessionId == sessionId && (eq != null || VxDynamicsFx.hasInstance() || VxQuality.bitPerfect(ctx))) return
            release()
            sessionId = audioSessionId
            Logs.log(TAG, "attach audio session=$audioSessionId")
            apply(ctx)
        } catch (e: Exception) {
            Logs.log(TAG, "attach failed: " + e.message)
        }
    }

    fun apply(ctx: Context) {
        try {
            val app = ctx.applicationContext
            val sid = sessionId
            if (sid < 0) {
                Logs.log(TAG, "apply skipped: no audio session attached yet (sid=$sid)")
                return
            }
            // Bit-perfect: no EQ, no enhancer, unity gain.
            if (VxQuality.bitPerfect(app)) {
                Logs.log(TAG, "apply: bit-perfect mode on, releasing FX")
                release()
                return
            }
            val userOn = VxSettings.eqEnabled(app)
            val clarityOn = VxQuality.studioClarity(app)
            if (!userOn && !clarityOn) {
                Logs.log(TAG, "apply: user EQ off and Studio Clarity off, nothing to apply")
                runCatching { eq?.enabled = false }
                VxDynamicsFx.disable()
                runCatching { loud?.enabled = false }
                return
            }
            val userGains = VxSettings.eqGains(app)
            Logs.log(TAG, "apply sid=$sid userOn=$userOn clarity=$clarityOn")
            val target = FloatArray(VxSettings.EQ_FREQS.size) { i ->
                val studio = if (clarityOn) VxSettings.STUDIO_MASTER.getOrElse(i) { 0f } else 0f
                val user = if (userOn) userGains.getOrElse(i) { 0f } else 0f
                val combined = studio + user
                if (combined.isFinite()) combined.coerceIn(-8f, 8f) else 0f
            }
            var applied = false
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                applied = VxDynamicsFx.apply(sid, target)
                if (applied) {
                    // Dynamics owns the tone chain now; park the legacy EQ.
                    runCatching { eq?.enabled = false }
                    runCatching { loud?.enabled = false }
                }
            }
            if (!applied) {
                applied = applyLegacy(sid, target, clarityOn)
            }
            if (!applied) {
                Logs.log(TAG, "no tone effect applied on this audio route")
            }
        } catch (e: Exception) {
            Logs.log(TAG, "apply failed: " + e.message)
        }
    }

    private fun hasEqControl(e: Equalizer): Boolean = runCatching { e.hasControl() }.getOrDefault(false)

    private fun applyLegacy(sid: Int, gainsDb: FloatArray, clarityOn: Boolean): Boolean {
        val existing = eq
        if (existing != null && eqSession == sid && hasEqControl(existing)) {
            return finishLegacy(existing, sid, gainsDb, clarityOn, "app-session")
        }
        runCatching { existing?.release() }
        eq = null
        eqSession = -1
        val appEq = runCatching { Equalizer(0, sid) }.getOrNull()
        if (appEq != null && hasEqControl(appEq)) {
            eq = appEq
            eqSession = sid
            return finishLegacy(appEq, sid, gainsDb, clarityOn, "app-session")
        }
        // NOTE: no global-session (0,0) fallback — that would EQ every app's
        // audio on the device, not just Hikari music. If the OEM refuses
        // control on our own session, the log says so and tone stays flat.
        Logs.log(TAG, "legacy Equalizer hasControl=false/unavailable on app session sid=$sid (OEM audio FX gate?)")
        runCatching { appEq?.release() }
        return false
    }

    private fun finishLegacy(
        e: Equalizer,
        effectSession: Int,
        gainsDb: FloatArray,
        clarityOn: Boolean,
        label: String,
    ): Boolean {
        val ok = runCatching {
            val range = e.bandLevelRange
            val minMb = range[0].toInt()
            val maxMb = range[1].toInt()
            val headroomDb = calculateHeadroomDb(gainsDb)
            val bands = e.numberOfBands.toInt()
            for (b in 0 until bands) {
                val centerHz = runCatching { e.getCenterFreq(b.toShort()) }.getOrNull()?.div(1000)
                    ?: runCatching {
                        val r = e.getBandFreqRange(b.toShort())
                        ((r[0] + r[1]) / 2 / 1000).toInt()
                    }.getOrNull()
                    ?: continue
                val gainDb = interpolateCurve(centerHz, gainsDb) + headroomDb
                val mb = (gainDb * 100f).roundToInt().coerceIn(minMb, maxMb)
                runCatching { e.setBandLevel(b.toShort(), mb.toShort()) }
            }
            VxDynamicsFx.disable()
            e.enabled = true
        }.onFailure { Logs.log(TAG, "legacy Equalizer apply failed: " + it.message) }.isSuccess
        if (!ok) return false
        if (clarityOn) {
            if (loud == null) loud = runCatching { LoudnessEnhancer(effectSession) }.getOrNull()
            runCatching { loud?.setTargetGain(150) }
            runCatching { loud?.enabled = true }
        } else {
            runCatching { loud?.enabled = false }
        }
        Logs.log(TAG, "legacy Equalizer applied ($label, bands=" + e.numberOfBands + ")")
        return true
    }

    private fun calculateHeadroomDb(gainsDb: FloatArray): Float {
        val maximumBoost = (gainsDb.maxOrNull() ?: 0f).coerceAtLeast(0f)
        return -(maximumBoost - 1.0f).coerceAtLeast(0f)
    }

    private fun interpolateCurve(hz: Int, gainsDb: FloatArray): Float {
        val freqs = VxSettings.EQ_FREQS
        if (gainsDb.size != freqs.size) return 0f
        if (hz <= freqs.first()) return gainsDb.first()
        if (hz >= freqs.last()) return gainsDb.last()
        for (index in 0 until freqs.lastIndex) {
            val low = freqs[index]
            val high = freqs[index + 1]
            if (hz in low..high) {
                val position = (ln(hz.toFloat()) - ln(low.toFloat())) /
                    (ln(high.toFloat()) - ln(low.toFloat()))
                return gainsDb[index] + (gainsDb[index + 1] - gainsDb[index]) * position
            }
        }
        return 0f
    }

    fun release() {
        runCatching { eq?.release() }
        eq = null
        eqSession = -1
        VxDynamicsFx.release()
        runCatching { loud?.release() }
        loud = null
    }
}
