package com.hikari.app.music

import android.content.Context
import com.hikari.app.HikariApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Full VxMusic-style settings, login-free. Backed by SharedPrefs so no DataStore/Hilt needed.
 *  Appearance rows are bridged into Hikari's real theme store so they visibly apply:
 *  AMOLED -> AppStore theme, Accent -> app+player accent, App Font -> AppStore font.
 *  Liquid Glass switches the app to the Glass theme; music screens paint an
 *  opaque pageBackground backing so stacked catalogue art never shows through.
 *  Player-local rows (wavy, crossfade, lyrics anim, dynamic color/now-playing) are read live
 *  by MusicPlayerUi, so they apply without restart. */
object VxSettings {
    private const val PREFS = "hikari_music_vx"
    private fun p(ctx: Context) = ctx.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private val io = CoroutineScope(Dispatchers.IO + SupervisorJob())

    // 15 ISO bands like VxMusic
    val EQ_FREQS = intArrayOf(25, 40, 63, 100, 160, 250, 400, 630, 1000, 1600, 2500, 4000, 6300, 10000, 16000)
    fun eqLabel(hz: Int): String = if (hz >= 1000) (hz / 1000).toString() + "K" else hz.toString()
    val STUDIO_MASTER = listOf(2.6f, 2.8f, 2.2f, 0.6f, -1.8f, -2.6f, -1.2f, 0.0f, 1.2f, 2.4f, 3.6f, 4.0f, 4.2f, 4.5f, 4.8f)

    fun eqEnabled(ctx: Context) = runCatching { p(ctx).getBoolean("eq_enabled", false) }.getOrDefault(false)
    fun setEqEnabled(ctx: Context, v: Boolean) {
        runCatching { p(ctx).edit().putBoolean("eq_enabled", v).apply() }
        VxAudioFx.apply(ctx)
    }
    fun eqGains(ctx: Context): List<Float> {
        val s = runCatching { p(ctx).getString("eq_gains", null) }.getOrNull() ?: return List(15) { 0f }
        val parts = s.split(",").mapNotNull { it.toFloatOrNull() }
        if (parts.size != 15) return List(15) { 0f }
        return parts.map { it.coerceIn(-8f, 8f) }
    }
    fun setEqGains(ctx: Context, gains: List<Float>) {
        runCatching {
            p(ctx).edit()
                .putString("eq_gains", gains.joinToString(","))
                .putString("eq_preset_name", presetNameFor(ctx, gains))
                .apply()
        }
        VxAudioFx.apply(ctx)
    }
    fun setEqPreset(ctx: Context, gains: List<Float>) {
        setEqGains(ctx, gains)
        runCatching { p(ctx).edit().putBoolean("eq_enabled", true).apply() }
        VxAudioFx.apply(ctx)
    }

    // VxMusic EqualizerPresets: curated 15-band curves (same values/order).
    data class EqPreset(val name: String, val gainsDb: List<Float>)

    val EQ_PRESETS: List<EqPreset> = listOf(
        EqPreset("Default", List(15) { 0f }),
        EqPreset("Studio Master", STUDIO_MASTER),
        EqPreset("Acoustic", listOf(3.0f, 2.5f, 2.0f, 1.5f, 0.5f, 1.0f, 1.5f, 2.0f, 2.0f, 1.5f, 1.0f, 1.0f, 1.0f, 1.5f, 1.5f)),
        EqPreset("Vocal Clarity", listOf(-1.5f, -1.0f, -0.5f, 0f, 0.5f, 1.0f, 2.0f, 3.0f, 3.5f, 3.0f, 2.5f, 2.0f, 1.5f, 1.5f, 1.0f)),
        EqPreset("Classical", listOf(3.0f, 2.5f, 2.0f, 1.5f, 0.5f, 0f, 0f, 0f, 0.5f, 1.0f, 1.5f, 2.0f, 2.5f, 3.0f, 3.0f)),
        EqPreset("Jazz", listOf(2.5f, 2.0f, 1.5f, 1.0f, 0f, -0.5f, 0f, 0.5f, 1.0f, 1.5f, 2.0f, 2.0f, 2.5f, 2.5f, 2.5f)),
        EqPreset("Rock", listOf(4.0f, 3.5f, 3.0f, 1.5f, 0f, -1.0f, -1.0f, -0.5f, 0.5f, 1.5f, 2.5f, 3.0f, 3.5f, 4.0f, 4.0f)),
        EqPreset("Pop", listOf(-1.0f, -0.5f, 0.0f, 1.0f, 1.5f, 2.0f, 2.0f, 1.5f, 1.0f, 0.5f, 0.5f, 1.0f, 1.5f, 2.0f, 2.5f)),
        EqPreset("Treble Air", listOf(0f, 0f, 0f, -0.5f, -0.5f, -0.5f, 0f, 0.5f, 1.0f, 1.5f, 2.0f, 3.0f, 3.5f, 4.5f, 5.0f)),
        EqPreset("Deep Bass Clean", listOf(5.0f, 4.5f, 3.5f, 2.5f, 1.0f, 0f, -0.5f, -0.5f, 0f, 0f, 0f, 0.5f, 0.5f, 0.5f)),
        EqPreset("Electronic", listOf(4.5f, 4.0f, 3.0f, 2.0f, 0.5f, -0.5f, 0f, 1.0f, 2.0f, 2.5f, 2.5f, 2.5f, 3.0f, 3.5f, 4.0f)),
        EqPreset("R&B", listOf(5.0f, 4.5f, 3.5f, 2.0f, 1.0f, -0.5f, -1.0f, -0.5f, 0f, 0f, 0f, 0f, 0.5f, 0.5f, 0.5f)),
    )

    const val EQ_PRESET_CUSTOM = "Custom"

    /** Name shown for the current gains: stored name when it still matches, else inferred (VxMusic Custom on manual edits). */
    fun eqPresetName(ctx: Context): String {
        val gains = eqGains(ctx)
        val stored = runCatching { p(ctx).getString("eq_preset_name", null) }.getOrNull()
        if (stored == EQ_PRESET_CUSTOM) return EQ_PRESET_CUSTOM
        if (stored != null && EQ_PRESETS.any { it.name == stored && gainsMatch(it.gainsDb, gains) }) return stored
        return presetNameFor(ctx, gains)
    }

    fun setEqPresetByName(ctx: Context, preset: EqPreset) {
        setEqGains(ctx, preset.gainsDb)
        runCatching {
            p(ctx).edit()
                .putString("eq_preset_name", preset.name)
                .putBoolean("eq_enabled", true)
                .apply()
        }
        VxAudioFx.apply(ctx)
    }

    private fun gainsMatch(a: List<Float>, b: List<Float>): Boolean =
        a.size == b.size && a.indices.all { kotlin.math.abs(a[it] - b[it]) < 0.05f }

    private fun presetNameFor(ctx: Context, gains: List<Float>): String {
        // Manual band edits (setEqGains from sliders) land here: like VxMusic,
        // anything that is not exactly a named preset reads as "Custom".
        EQ_PRESETS.firstOrNull { gainsMatch(it.gainsDb, gains) }?.let { return it.name }
        val stored = runCatching { p(ctx).getString("eq_preset_name", null) }.getOrNull()
        return if (stored == EQ_PRESET_CUSTOM || stored == null) EQ_PRESET_CUSTOM else stored
    }

    fun wavy(ctx: Context) = runCatching { p(ctx).getBoolean("wavy", true) }.getOrDefault(true)
    fun setWavy(ctx: Context, v: Boolean) { runCatching { p(ctx).edit().putBoolean("wavy", v).apply() } }

    fun crossfade(ctx: Context) = runCatching { p(ctx).getBoolean("xfade", false) }.getOrDefault(false)
    fun setCrossfade(ctx: Context, v: Boolean) { runCatching { p(ctx).edit().putBoolean("xfade", v).apply() } }
    fun xfadeSecs(ctx: Context) = runCatching { p(ctx).getInt("xfade_secs", 5) }.getOrDefault(5).coerceIn(1, 12)
    fun setXfadeSecs(ctx: Context, v: Int) { runCatching { p(ctx).edit().putInt("xfade_secs", v.coerceIn(1, 12)).apply() } }

    fun lyricsAnim(ctx: Context) = runCatching { p(ctx).getString("lyrics_anim", "Modern") }.getOrDefault("Modern")!!
    fun setLyricsAnim(ctx: Context, v: String) { runCatching { p(ctx).edit().putString("lyrics_anim", v).apply() } }
    val LYRIC_ANIMS = listOf("Apple Fluid", "Karaoke Pulse", "Kinetic Slide", "Cinematic Focus", "Lossless Glow", "Glass Elevation", "Dynamic Zoom", "Minimal Clean", "Classic")

    fun liquidGlass(ctx: Context) = runCatching { p(ctx).getBoolean("liquid_glass", false) }.getOrDefault(false)
    fun setLiquidGlass(ctx: Context, v: Boolean) {
        runCatching { p(ctx).edit().putBoolean("liquid_glass", v).apply() }
        pushTheme(ctx)
    }
    fun amoled(ctx: Context) = runCatching { p(ctx).getBoolean("amoled", false) }.getOrDefault(false)
    fun setAmoled(ctx: Context, v: Boolean) {
        runCatching { p(ctx).edit().putBoolean("amoled", v).apply() }
        pushTheme(ctx)
    }
    fun dynamicColor(ctx: Context) = runCatching { p(ctx).getBoolean("dyn_color", false) }.getOrDefault(false)
    fun setDynamicColor(ctx: Context, v: Boolean) { runCatching { p(ctx).edit().putBoolean("dyn_color", v).apply() } }
    fun dynNowPlaying(ctx: Context) = runCatching { p(ctx).getBoolean("dyn_np", false) }.getOrDefault(false)
    fun setDynNowPlaying(ctx: Context, v: Boolean) { runCatching { p(ctx).edit().putBoolean("dyn_np", v).apply() } }
    fun appFont(ctx: Context) = runCatching { p(ctx).getBoolean("app_font", true) }.getOrDefault(true)
    fun setAppFont(ctx: Context, v: Boolean) {
        runCatching { p(ctx).edit().putBoolean("app_font", v).apply() }
        pushFont(ctx, v)
    }
    fun accent(ctx: Context) = runCatching { p(ctx).getString("accent", "Crimson") }.getOrDefault("Crimson")!!
    fun setAccent(ctx: Context, v: String) {
        runCatching { p(ctx).edit().putString("accent", v).apply() }
        pushAccent(v)
    }
    val ACCENTS = listOf("Crimson", "Violet", "Ocean", "Sage", "Amber", "Rose", "Mono", "Custom")

    /** Music accent names -> real HikariAccent keys (see Accents.kt). */
    fun accentAppKey(name: String): String = when (name.trim().lowercase()) {
        "crimson" -> "red"
        "violet" -> "violet"
        "ocean" -> "blue"
        "sage" -> "teal"
        "amber" -> "amber"
        "rose" -> "pink"
        "mono" -> "mono"
        "custom" -> "purple"
        else -> "red"
    }

    /** Liquid Glass wins over AMOLED, else plain dark. Music screens paint an
     *  opaque backing (see MusicRoot / MusicFullPlayer), so the catalogue
     *  never bleeds through behind them. Runs off the UI thread. */
    private fun pushTheme(ctx: Context) {
        val app = ctx.applicationContext
        val liquid = runCatching { p(app).getBoolean("liquid_glass", false) }.getOrDefault(false)
        val amoled = runCatching { p(app).getBoolean("amoled", false) }.getOrDefault(false)
        val key = when {
            liquid -> "glass"
            amoled -> "amoled"
            else -> "dark"
        }
        io.launch { runCatching { HikariApp.instance.store.setTheme(key) } }
    }

    private fun pushAccent(name: String) {
        val key = accentAppKey(name)
        io.launch {
            runCatching {
                val s = HikariApp.instance.store
                s.setAppAccent(key)
                s.setPlayerAccent(key)
                s.setThemeLinked(true)
            }
        }
    }

    private fun pushFont(ctx: Context, on: Boolean) {
        // ON = bundled custom look, OFF = device system font.
        val key = if (on) "sans-medium" else "system"
        io.launch { runCatching { HikariApp.instance.store.setAppFont(key) } }
        // Keep the synchronous mirror warm so a cold start picks it up instantly.
        runCatching { com.hikari.app.ui.AppFonts.sync(ctx.applicationContext, key, "") }
    }
}
