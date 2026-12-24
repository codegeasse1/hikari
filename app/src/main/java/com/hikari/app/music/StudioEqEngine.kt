package com.hikari.app.music

import android.content.Context
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.PresetReverb
import androidx.media3.common.C
import com.hikari.app.data.Logs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

data class StudioEqState(
    val eqPreset: EqPreset = EqPreset.FLAT,
    val eqBands: List<EqBandState> = listOf(
        EqBandState(0, 60, 0f),
        EqBandState(1, 230, 0f),
        EqBandState(2, 910, 0f),
        EqBandState(3, 3600, 0f),
        EqBandState(4, 14000, 0f)
    ),
    val bassBoostStrength: Float = 0f,
    val loudnessGainDb: Float = 0f
)

/**
 * Music equalizer engine, ported 1:1 from the upstream playback controller:
 * platform Equalizer (bypassed entirely on FLAT so no limiter colours the
 * signal) + BassBoost + LoudnessEnhancer + PresetReverb, driven by
 * [MusicEqualizerPrefsStore] (10-band studio curves interpolated onto the
 * device's real bands; stereo-widener / 8D depth add loudness gain exactly
 * like upstream; reverb preset follows the mix amount).
 */
object StudioEqEngine {
    private const val TAG = "StudioEq"

    private val _state = MutableStateFlow(StudioEqState())
    val state: StateFlow<StudioEqState> = _state.asStateFlow()

    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var presetReverb: PresetReverb? = null
    private var attachedAudioSessionId: Int = C.AUDIO_SESSION_ID_UNSET

    @Volatile
    private var latestStudioEq: StudioEqualizerPrefs = MusicEqualizerPrefsStore.current

    /** One-tap mastering DSP ("Studio Refine"), ON by default whenever the user has no custom 10-band EQ enabled. */
    @Volatile
    private var studioRefineEnabled: Boolean = true
    @Volatile
    private var studioRefineProfile: String = "Studio Air"

    @Volatile
    private var started = false
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    fun setStudioRefine(enabled: Boolean, profile: String) {
        studioRefineEnabled = enabled
        studioRefineProfile = profile
        applyStudioEqualizerPrefs(latestStudioEq)
    }

    private fun refineCurveFor(profile: String): Triple<List<Float>, Float, Float> = when (profile.lowercase()) {
        "balanced" -> Triple(
            listOf(1.5f, 1.0f, 0.2f, -0.2f, 0.0f, 0.5f, 1.0f, 1.5f, 2.0f, 2.2f),
            0.12f,
            0.6f,
        )
        "warm analog" -> Triple(
            listOf(2.6f, 2.0f, 1.0f, 0.4f, 0.0f, 0.0f, 0.4f, 0.8f, 1.2f, 1.6f),
            0.22f,
            0.8f,
        )
        else -> Triple(
            // Studio Air (default): crisp Apple-like openness, tight sub-bass, clean anti-mud dip
            listOf(1.8f, 1.0f, -0.5f, -0.4f, 0.0f, 0.6f, 1.2f, 2.0f, 2.8f, 3.2f),
            0.16f,
            1.0f,
        )
    }

    fun ensureStarted(ctx: Context) {
        MusicEqualizerPrefsStore.initialize(ctx.applicationContext)
        if (started) return
        synchronized(this) {
            if (started) return
            started = true
            scope.launch {
                MusicEqualizerPrefsStore.state.collect { prefs ->
                    latestStudioEq = prefs
                    applyStudioEqualizerPrefs(prefs)
                }
            }
        }
    }

    fun attach(ctx: Context, sessionId: Int) {
        ensureStarted(ctx)
        attachAudioEffectsIfNeeded(sessionId)
    }

    fun selectEqPreset(preset: EqPreset) {
        val currentBands = _state.value.eqBands
        val updatedBands = currentBands.mapIndexed { idx, band ->
            val offset = preset.bandOffsetsDb.getOrElse(idx) { 0f }
            band.copy(levelDb = offset.coerceIn(band.minDb, band.maxDb))
        }
        _state.update { it.copy(eqPreset = preset, eqBands = updatedBands) }
        applyEqualizerBands(updatedBands, preset)
        val studioBands = expandBandsToTen(updatedBands.map { it.levelDb })
        MusicEqualizerPrefsStore.update(
            latestStudioEq.copy(
                enabled = preset != EqPreset.FLAT,
                activePreset = preset.label,
                bandsDb = studioBands
            )
        )
    }

    fun setEqBandLevel(bandIndex: Int, levelDb: Float) {
        val updated = _state.value.eqBands.map { band ->
            if (band.index == bandIndex) {
                band.copy(levelDb = levelDb.coerceIn(band.minDb, band.maxDb))
            } else band
        }
        _state.update { it.copy(eqPreset = EqPreset.CUSTOM, eqBands = updated) }
        applyEqualizerBands(updated, EqPreset.CUSTOM)
        MusicEqualizerPrefsStore.update(
            latestStudioEq.copy(
                enabled = true,
                activePreset = "Custom",
                bandsDb = expandBandsToTen(updated.map { it.levelDb })
            )
        )
    }

    fun setBassBoost(strengthFraction: Float) {
        val clamped = strengthFraction.coerceIn(0f, 1f)
        _state.update { it.copy(bassBoostStrength = clamped) }
        runCatching {
            bassBoost?.enabled = clamped > 0.02f
            bassBoost?.setStrength((clamped * 1000f).roundToInt().toShort())
        }
        MusicEqualizerPrefsStore.update(
            latestStudioEq.copy(
                enabled = latestStudioEq.enabled || clamped > 0.02f,
                bass = (clamped * 12f).roundToInt()
            )
        )
    }

    fun setLoudnessGain(gainDb: Float) {
        val clamped = gainDb.coerceIn(0f, 12f)
        _state.update { it.copy(loudnessGainDb = clamped) }
        runCatching {
            loudnessEnhancer?.enabled = clamped > 0.2f
            loudnessEnhancer?.setTargetGain((clamped * 100f).roundToInt())
        }
    }

    private fun attachAudioEffectsIfNeeded(sessionId: Int) {
        if (sessionId == C.AUDIO_SESSION_ID_UNSET || sessionId == 0 || sessionId == attachedAudioSessionId) return
        attachedAudioSessionId = sessionId
        releaseAudioEffects()
        Logs.log(TAG, "attach audio session=$sessionId preset=${latestStudioEq.activePreset} enabled=${latestStudioEq.enabled}")

        // IMPORTANT FOR AUDIO CLARITY: Keep Equalizer bypassed on FLAT preset so Android's
        // AudioEffect limiter does not compress dynamic range or degrade Hi-Res clarity.
        val isFlat = _state.value.eqPreset == EqPreset.FLAT && _state.value.eqBands.all { kotlin.math.abs(it.levelDb) < 0.1f }

        runCatching {
            val eq = Equalizer(0, sessionId).apply { enabled = !isFlat }
            equalizer = eq
            val numBands = eq.numberOfBands.toInt().coerceAtLeast(1)
            val range = eq.bandLevelRange
            val minDb = (range[0] / 100f)
            val maxDb = (range[1] / 100f)
            val savedBands = _state.value.eqBands
            val realBands = (0 until numBands).map { idx ->
                val centerHz = eq.getCenterFreq(idx.toShort()) / 1000
                val savedDb = savedBands.getOrNull(idx)?.levelDb ?: 0f
                EqBandState(
                    index = idx,
                    centerFreqHz = centerHz,
                    levelDb = savedDb.coerceIn(minDb, maxDb),
                    minDb = minDb,
                    maxDb = maxDb
                )
            }
            _state.update { it.copy(eqBands = realBands) }
            applyEqualizerBands(realBands, _state.value.eqPreset)
        }

        runCatching {
            val bb = BassBoost(0, sessionId)
            val strength = _state.value.bassBoostStrength
            bb.enabled = strength > 0.02f
            if (bb.strengthSupported) {
                bb.setStrength((strength * 1000f).roundToInt().toShort())
            }
            bassBoost = bb
        }

        runCatching {
            val le = LoudnessEnhancer(sessionId)
            val gain = _state.value.loudnessGainDb
            le.enabled = gain > 0.2f
            le.setTargetGain((gain * 100f).roundToInt())
            loudnessEnhancer = le
        }

        runCatching {
            presetReverb = PresetReverb(0, sessionId).apply {
                preset = if (latestStudioEq.progenitorReverbEnabled) {
                    PresetReverb.PRESET_LARGEROOM
                } else {
                    PresetReverb.PRESET_NONE
                }
                enabled = latestStudioEq.enabled && latestStudioEq.progenitorReverbEnabled
            }
        }

        applyStudioEqualizerPrefs(latestStudioEq)
    }

    private fun applyStudioEqualizerPrefs(prefs: StudioEqualizerPrefs) {
        val eq = equalizer
        val studioEnabled = prefs.enabled
        val useRefine = !studioEnabled && studioRefineEnabled
        val (refineTen, refineBass, refineGain) = refineCurveFor(studioRefineProfile)
        if (eq != null) {
            runCatching {
                val numBands = eq.numberOfBands.toInt().coerceAtLeast(1)
                val range = eq.bandLevelRange
                val minDb = range[0] / 100f
                val maxDb = range[1] / 100f
                val sourceTen = if (useRefine) refineTen else normalizeStudioBands(prefs.bandsDb)
                val mappedBands = (0 until numBands).map { idx ->
                    val centerHz = eq.getCenterFreq(idx.toShort()) / 1000
                    val mappedDb = interpolateTenBandDb(sourceTen, idx, numBands)
                        .coerceIn(minDb, maxDb)
                    EqBandState(
                        index = idx,
                        centerFreqHz = centerHz,
                        levelDb = if (studioEnabled || useRefine) mappedDb else 0f,
                        minDb = minDb,
                        maxDb = maxDb
                    )
                }
                val presetEnum = if (useRefine) {
                    EqPreset.FLAT
                } else {
                    EqPreset.entries.firstOrNull {
                        it.label.equals(prefs.activePreset, ignoreCase = true)
                    } ?: if (studioEnabled) EqPreset.CUSTOM else EqPreset.FLAT
                }
                _state.update { it.copy(eqPreset = presetEnum, eqBands = mappedBands) }
                val active = useRefine || (studioEnabled && (prefs.activePreset != "Flat" || mappedBands.any { kotlin.math.abs(it.levelDb) >= 0.1f }))
                eq.enabled = active
                if (active) {
                    mappedBands.forEach { b ->
                        eq.setBandLevel(b.index.toShort(), (b.levelDb * 100f).roundToInt().toShort())
                    }
                }
            }
        }
        runCatching {
            val boostStrength = when {
                studioEnabled -> _state.value.bassBoostStrength.coerceAtLeast((prefs.bass.coerceAtLeast(0) / 12f).coerceIn(0f, 1f))
                useRefine -> refineBass
                else -> 0f
            }
            bassBoost?.enabled = boostStrength > 0.02f
            if (bassBoost?.strengthSupported == true) {
                bassBoost?.setStrength((boostStrength * 1000f).roundToInt().toShort())
            }
        }
        runCatching {
            val extraGain = when {
                studioEnabled && prefs.stereoWidenerEnabled -> prefs.stereoWidenerAmount * 4.5f
                studioEnabled && prefs.spatial8dEnabled -> prefs.spatial8dDepth * 3.5f
                useRefine -> refineGain
                else -> 0f
            }
            val totalGain = (_state.value.loudnessGainDb + extraGain).coerceIn(0f, 12f)
            loudnessEnhancer?.enabled = totalGain > 0.2f
            loudnessEnhancer?.setTargetGain((totalGain * 100f).roundToInt())
        }
        runCatching {
            presetReverb?.let { rev ->
                val active = studioEnabled && prefs.progenitorReverbEnabled
                rev.preset = if (active) {
                    if (prefs.reverbMix >= 0.55f) PresetReverb.PRESET_LARGEHALL else PresetReverb.PRESET_MEDIUMROOM
                } else {
                    PresetReverb.PRESET_NONE
                }
                rev.enabled = active
            }
        }
    }

    private fun normalizeStudioBands(raw: List<Float>): List<Float> {
        if (raw.isEmpty()) return List(10) { 0f }
        // Default signature baseline had +10dB average offset; keep actual -12..12 curves directly.
        val avg = raw.average().toFloat()
        val shifted = if (avg > 8.0f && raw.all { it > 6.5f }) {
            raw.map { (it - 8.5f).coerceIn(-12f, 12f) }
        } else {
            raw.map { it.coerceIn(-12f, 12f) }
        }
        return if (shifted.size >= 10) shifted.take(10) else shifted + List(10 - shifted.size) { shifted.last() }
    }

    private fun interpolateTenBandDb(tenBands: List<Float>, bandIndex: Int, numBands: Int): Float {
        if (numBands <= 1) return tenBands.average().toFloat()
        val pos = bandIndex.toFloat() / (numBands - 1).toFloat() * (tenBands.size - 1).toFloat()
        val lo = pos.toInt().coerceIn(0, tenBands.lastIndex)
        val hi = (lo + 1).coerceIn(0, tenBands.lastIndex)
        val frac = pos - lo
        return tenBands[lo] * (1f - frac) + tenBands[hi] * frac
    }

    private fun expandBandsToTen(bands: List<Float>): List<Float> {
        if (bands.isEmpty()) return List(10) { 0f }
        if (bands.size >= 10) return bands.take(10)
        return List(10) { idx ->
            val pos = idx.toFloat() / 9f * (bands.size - 1).toFloat()
            val lo = pos.toInt().coerceIn(0, bands.lastIndex)
            val hi = (lo + 1).coerceIn(0, bands.lastIndex)
            val frac = pos - lo
            bands[lo] * (1f - frac) + bands[hi] * frac
        }
    }

    private fun applyEqualizerBands(bands: List<EqBandState>, preset: EqPreset) {
        val eq = equalizer ?: return
        runCatching {
            val active = preset != EqPreset.FLAT || bands.any { kotlin.math.abs(it.levelDb) >= 0.1f }
            eq.enabled = active
            if (active) {
                bands.forEach { b ->
                    val mb = (b.levelDb * 100f).roundToInt().toShort()
                    eq.setBandLevel(b.index.toShort(), mb)
                }
            }
        }
    }

    private fun releaseAudioEffects() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { loudnessEnhancer?.release() }
        runCatching { presetReverb?.release() }
        equalizer = null
        bassBoost = null
        loudnessEnhancer = null
        presetReverb = null
    }

    fun release() {
        synchronized(this) { started = false }
        releaseAudioEffects()
        attachedAudioSessionId = C.AUDIO_SESSION_ID_UNSET
    }
}
