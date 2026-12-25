package com.hikari.app.player

import androidx.media3.common.Effect

/** Pure colour-grade parameters shared by both Media3 [ColorGradeEffect] and
 *  Hikari's direct OpenGL [HikariUpscaleGlView] shader pass so visual presets
 *  and custom sliders apply live without reopening the stream or calling
 *  `ExoPlayer.setVideoEffects()`. */
data class ColorGradeParams(
    val hueDeg: Float = 0f,
    val saturationPct: Float = 0f,
    val lightnessPct: Float = 0f,
    val contrastPct: Float = 0f,
    val gammaPct: Float = 0f,
    val brightness: Float = 0f,
    val redScale: Float = 1f,
    val greenScale: Float = 1f,
    val blueScale: Float = 1f,
) {
    val isNeutral: Boolean
        get() = hueDeg == 0f &&
            saturationPct == 0f &&
            lightnessPct == 0f &&
            contrastPct == 0f &&
            gammaPct == 0f &&
            brightness == 0f &&
            redScale == 1f &&
            greenScale == 1f &&
            blueScale == 1f
}

enum class EnhancePreset(
    val key: String,
    val label: String,
    val desc: String,
    /** The effects to hand to `ExoPlayer.setVideoEffects`. Uses our single-pass
     *  HDR-safe [ColorGradeEffect] so both SDR and HDR10/HLG/DV streams run
     *  without throwing `HDR is not yet supported`. */
    private val build: (hdr: Boolean) -> List<Effect>,
) {
    NATURAL(
        "natural",
        "Natural",
        "Nothing applied — the picture exactly as the server sent it",
        { emptyList() },
    ),
    VIBRANT(
        "vibrant",
        "Vibrant",
        "Richer colour and a touch more brightness",
        { listOf(ColorGradeEffect(saturationPct = 22f, lightnessPct = 4f)) },
    ),
    MOVIE(
        "movie",
        "Movie",
        "Deeper, calmer colours for films",
        { listOf(ColorGradeEffect(saturationPct = -6f, lightnessPct = -6f)) },
    ),
    CINEMATIC(
        "cinematic",
        "Cinematic",
        "A cooler film-grade look with a warm tint",
        {
            listOf(
                ColorGradeEffect(
                    hueDeg = -8f,
                    saturationPct = 6f,
                    lightnessPct = -7f,
                    redScale = 1.08f,
                    greenScale = 1f,
                    blueScale = 0.92f,
                )
            )
        },
    ),
    WARM(
        "warm",
        "Warm",
        "Warmer skin tones, softer blues",
        {
            listOf(
                ColorGradeEffect(
                    hueDeg = 6f,
                    saturationPct = 6f,
                    lightnessPct = 4f,
                    redScale = 1.08f,
                    greenScale = 1f,
                    blueScale = 0.92f,
                )
            )
        },
    ),
    COOL(
        "cool",
        "Cool",
        "Cooler, crisper tones",
        {
            listOf(
                ColorGradeEffect(
                    hueDeg = -6f,
                    saturationPct = 4f,
                    lightnessPct = 2f,
                    redScale = 0.92f,
                    greenScale = 1f,
                    blueScale = 1.08f,
                )
            )
        },
    ),
    ANIME(
        "anime",
        "Anime",
        "Bright, punchy, high-saturation animation",
        { listOf(ColorGradeEffect(saturationPct = 32f, lightnessPct = 8f)) },
    ),
    BRIGHT(
        "bright",
        "Bright",
        "Lifts the picture when watching in a bright room",
        { listOf(ColorGradeEffect(saturationPct = 4f, lightnessPct = 14f, brightness = 0.05f)) },
    );

    /** The effects to hand to `ExoPlayer.setVideoEffects`. */
    fun effects(hdr: Boolean): List<Effect> = build(hdr)

    /** Pure shader parameters for Hikari's direct [HikariUpscaleGlView] pass. */
    fun gradeParams(): ColorGradeParams = when (this) {
        NATURAL -> ColorGradeParams()
        VIBRANT -> ColorGradeParams(saturationPct = 22f, lightnessPct = 4f)
        MOVIE -> ColorGradeParams(saturationPct = -6f, lightnessPct = -6f)
        CINEMATIC -> ColorGradeParams(
            hueDeg = -8f,
            saturationPct = 6f,
            lightnessPct = -7f,
            redScale = 1.08f,
            greenScale = 1f,
            blueScale = 0.92f,
        )
        WARM -> ColorGradeParams(
            hueDeg = 6f,
            saturationPct = 6f,
            lightnessPct = 4f,
            redScale = 1.08f,
            greenScale = 1f,
            blueScale = 0.92f,
        )
        COOL -> ColorGradeParams(
            hueDeg = -6f,
            saturationPct = 4f,
            lightnessPct = 2f,
            redScale = 0.92f,
            greenScale = 1f,
            blueScale = 1.08f,
        )
        ANIME -> ColorGradeParams(saturationPct = 32f, lightnessPct = 8f)
        BRIGHT -> ColorGradeParams(saturationPct = 4f, lightnessPct = 14f, brightness = 0.05f)
    }

    companion object {
        val DEFAULT = NATURAL

        fun fromKey(key: String?): EnhancePreset =
            entries.firstOrNull { it.key == key } ?: DEFAULT
    }
}

data class CustomEnhancePreset(
    val id: String,
    val name: String,
    val brightness: Int = 0,
    val saturation: Int = 0,
    val contrast: Int = 0,
    val gamma: Int = 0,
    val hue: Int = 0,
) {
    fun key(): String = PREFIX + id

    fun displayName(): String = name.trim().ifBlank { "Custom" }

    fun isNeutral(): Boolean =
        brightness == 0 && saturation == 0 && contrast == 0 && gamma == 0 && hue == 0

    fun gradeParams(): ColorGradeParams {
        if (isNeutral()) return ColorGradeParams()
        return ColorGradeParams(
            hueDeg = hue.toFloat(),
            saturationPct = saturation.toFloat(),
            lightnessPct = (brightness * 0.12f).coerceIn(-100f, 100f),
            contrastPct = contrast.toFloat(),
            gammaPct = gamma.toFloat(),
            brightness = (brightness / 100f * 0.28f).coerceIn(-0.4f, 0.4f),
        )
    }

    fun effects(hdr: Boolean): List<Effect> {
        if (isNeutral()) return emptyList()
        return listOf(
            ColorGradeEffect(
                hueDeg = hue.toFloat(),
                saturationPct = saturation.toFloat(),
                lightnessPct = (brightness * 0.12f).coerceIn(-100f, 100f),
                contrastPct = contrast.toFloat(),
                gammaPct = gamma.toFloat(),
                brightness = (brightness / 100f * 0.28f).coerceIn(-0.4f, 0.4f),
            )
        )
    }

    fun summary(): String =
        "B $brightness · S $saturation · C $contrast · G $gamma · H $hue"

    fun toJson(): org.json.JSONObject = org.json.JSONObject()
        .put("id", id)
        .put("name", name)
        .put("b", brightness)
        .put("s", saturation)
        .put("c", contrast)
        .put("g", gamma)
        .put("h", hue)

    companion object {
        const val PREFIX = "custom:"
        private const val MAX_PRESETS = 12
        private const val MAX_NAME = 24

        fun isCustomKey(key: String?): Boolean =
            key != null && key.startsWith(PREFIX) && key.length > PREFIX.length

        fun idOf(key: String): String = key.removePrefix(PREFIX)

        fun newId(): String =
            "c" + System.currentTimeMillis().toString(36) +
                System.nanoTime().toString(36).takeLast(3)

        fun cleanName(name: String): String =
            name.trim().replace(Regex("\\s+"), " ").take(MAX_NAME)

        fun fromJson(o: org.json.JSONObject): CustomEnhancePreset? {
            val id = o.optString("id").trim().ifBlank { return null }
            return CustomEnhancePreset(
                id = id,
                name = cleanName(o.optString("name")).ifBlank { "Custom" },
                brightness = o.optInt("b").coerceIn(-100, 100),
                saturation = o.optInt("s").coerceIn(-100, 100),
                contrast = o.optInt("c").coerceIn(-100, 100),
                gamma = o.optInt("g").coerceIn(-100, 100),
                hue = o.optInt("h").coerceIn(-180, 180),
            )
        }

        fun listFromJson(raw: String?): List<CustomEnhancePreset> {
            if (raw.isNullOrBlank()) return emptyList()
            return runCatching {
                val arr = org.json.JSONArray(raw)
                (0 until minOf(arr.length(), MAX_PRESETS)).mapNotNull { i ->
                    arr.optJSONObject(i)?.let { fromJson(it) }
                }.distinctBy { it.id }
            }.getOrDefault(emptyList())
        }

        fun listToJson(list: List<CustomEnhancePreset>): String {
            val arr = org.json.JSONArray()
            list.take(MAX_PRESETS).forEach { arr.put(it.toJson()) }
            return arr.toString()
        }
    }
}
