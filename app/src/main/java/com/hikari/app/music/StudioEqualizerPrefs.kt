package com.hikari.app.music

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

/** 10-band studio equalizer presets (player panel + controller mapping). */
enum class EqPreset(val label: String, val bandOffsetsDb: List<Float>) {
    FLAT("Flat", listOf(0f, 0f, 0f, 0f, 0f)),
    BASS_BOOST("Bass Boost", listOf(6f, 4f, 0f, 1f, 2f)),
    POP("Pop", listOf(-1f, 2f, 4f, 3f, -1f)),
    ROCK("Rock", listOf(4f, 2f, -1f, 3f, 5f)),
    JAZZ("Jazz", listOf(3f, 1f, -1f, 2f, 4f)),
    VOCAL("Vocal Clarity", listOf(-2f, 0f, 4f, 5f, 2f)),
    ELECTRONIC("Electronic", listOf(5f, 3f, 0f, 2f, 5f)),
    CUSTOM("Custom", listOf(0f, 0f, 0f, 0f, 0f))
}

data class EqBandState(
    val index: Int,
    val centerFreqHz: Int,
    val levelDb: Float,
    val minDb: Float = -12f,
    val maxDb: Float = 12f
) {
    val freqLabel: String
        get() = if (centerFreqHz >= 1000) {
            "${centerFreqHz / 1000}kHz"
        } else {
            "${centerFreqHz}Hz"
        }
}

data class StudioEqualizerPrefs(
    val enabled: Boolean = true,
    val mode: String = "simple",
    val mids: Int = 2,
    val treble: Int = 8,
    val bass: Int = 2,
    val bandsDb: List<Float> = listOf(11.4f, 10.4f, 10.7f, 11.3f, 11.5f, 11.5f, 9.2f, 8.8f, 9.6f, 10.1f),
    val activePreset: String = "Signature",
    val autoEqProfile: String? = null,
    val progenitorReverbEnabled: Boolean = false,
    val reverbMix: Float = 0.25f,
    val spatial8dEnabled: Boolean = false,
    val spatial8dSpeed: Float = 0.45f,
    val spatial8dDepth: Float = 0.72f,
    val stereoWidenerEnabled: Boolean = false,
    val stereoWidenerAmount: Float = 0.4f
)

/**
 * Persistent studio-equalizer prefs (SharedPreferences + org.json; Hikari has
 * no kotlinx-serialization plugin, so the JSON codec is hand-rolled here).
 * Logic mirrors the upstream store 1:1: StateFlow state + initialize/update.
 */
object MusicEqualizerPrefsStore {
    private const val PREFS_NAME = "hikari_music_eq_prefs"
    private const val KEY_JSON = "studio_eq_json_v1"

    @Volatile
    private var prefs: android.content.SharedPreferences? = null

    private val _state = MutableStateFlow(StudioEqualizerPrefs())
    val state: StateFlow<StudioEqualizerPrefs> = _state.asStateFlow()

    val current: StudioEqualizerPrefs
        get() = _state.value

    fun initialize(context: Context) {
        if (prefs != null) return
        synchronized(this) {
            if (prefs != null) return
            val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs = sp
            sp.getString(KEY_JSON, null)?.takeIf { it.isNotBlank() }?.let { raw ->
                runCatching { decode(raw) }
                    .getOrNull()
                    ?.let { _state.value = it }
            }
        }
    }

    fun update(next: StudioEqualizerPrefs) {
        _state.value = next
        runCatching { encode(next) }.getOrNull()?.let { encoded ->
            prefs?.edit()?.putString(KEY_JSON, encoded)?.apply()
        }
    }

    private fun encode(p: StudioEqualizerPrefs): String {
        val o = JSONObject()
        o.put("enabled", p.enabled)
        o.put("mode", p.mode)
        o.put("mids", p.mids)
        o.put("treble", p.treble)
        o.put("bass", p.bass)
        val arr = JSONArray()
        p.bandsDb.forEach { arr.put(it.toDouble()) }
        o.put("bandsDb", arr)
        o.put("activePreset", p.activePreset)
        if (p.autoEqProfile != null) o.put("autoEqProfile", p.autoEqProfile)
        o.put("progenitorReverbEnabled", p.progenitorReverbEnabled)
        o.put("reverbMix", p.reverbMix.toDouble())
        o.put("spatial8dEnabled", p.spatial8dEnabled)
        o.put("spatial8dSpeed", p.spatial8dSpeed.toDouble())
        o.put("spatial8dDepth", p.spatial8dDepth.toDouble())
        o.put("stereoWidenerEnabled", p.stereoWidenerEnabled)
        o.put("stereoWidenerAmount", p.stereoWidenerAmount.toDouble())
        return o.toString()
    }

    private fun decode(raw: String): StudioEqualizerPrefs {
        val d = StudioEqualizerPrefs()
        val o = JSONObject(raw)
        val arr = o.optJSONArray("bandsDb")
        val bands = if (arr == null) d.bandsDb else List(arr.length()) { arr.optDouble(it).toFloat() }
        return StudioEqualizerPrefs(
            enabled = o.optBoolean("enabled", d.enabled),
            mode = o.optString("mode", d.mode),
            mids = o.optInt("mids", d.mids),
            treble = o.optInt("treble", d.treble),
            bass = o.optInt("bass", d.bass),
            bandsDb = bands,
            activePreset = o.optString("activePreset", d.activePreset),
            autoEqProfile = if (o.has("autoEqProfile") && !o.isNull("autoEqProfile")) o.optString("autoEqProfile") else null,
            progenitorReverbEnabled = o.optBoolean("progenitorReverbEnabled", d.progenitorReverbEnabled),
            reverbMix = o.optDouble("reverbMix", d.reverbMix.toDouble()).toFloat(),
            spatial8dEnabled = o.optBoolean("spatial8dEnabled", d.spatial8dEnabled),
            spatial8dSpeed = o.optDouble("spatial8dSpeed", d.spatial8dSpeed.toDouble()).toFloat(),
            spatial8dDepth = o.optDouble("spatial8dDepth", d.spatial8dDepth.toDouble()).toFloat(),
            stereoWidenerEnabled = o.optBoolean("stereoWidenerEnabled", d.stereoWidenerEnabled),
            stereoWidenerAmount = o.optDouble("stereoWidenerAmount", d.stereoWidenerAmount.toDouble()).toFloat()
        )
    }
}
