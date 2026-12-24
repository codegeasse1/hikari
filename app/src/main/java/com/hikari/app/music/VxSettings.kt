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

    /** On-device mastering DSP ("Studio Refine") — ON by default for cleaner, wider, airier audio with 0 ms delay. */
    fun studioRefine(ctx: Context) = runCatching { p(ctx).getBoolean("studio_refine", true) }.getOrDefault(true)
    fun setStudioRefine(ctx: Context, v: Boolean) {
        runCatching { p(ctx).edit().putBoolean("studio_refine", v).apply() }
        runCatching { StudioEqEngine.setStudioRefine(v, studioRefineProfile(ctx)) }
    }
    fun studioRefineProfile(ctx: Context) = runCatching { p(ctx).getString("studio_refine_profile", "Studio Air") }.getOrDefault("Studio Air")!!
    fun setStudioRefineProfile(ctx: Context, v: String) {
        runCatching { p(ctx).edit().putString("studio_refine_profile", v).apply() }
        runCatching { StudioEqEngine.setStudioRefine(studioRefine(ctx), v) }
    }
    val REFINE_PROFILES = listOf("Balanced", "Studio Air", "Warm Analog")

    /** Instant-start playback: start YouTube immediately (~1s), then silently upgrade to verified full-length FLAC in the background. ON by default. */
    fun instantHiRes(ctx: Context) = runCatching { p(ctx).getBoolean("instant_hires", true) }.getOrDefault(true)
    fun setInstantHiRes(ctx: Context, v: Boolean) {
        runCatching { p(ctx).edit().putBoolean("instant_hires", v).apply() }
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
