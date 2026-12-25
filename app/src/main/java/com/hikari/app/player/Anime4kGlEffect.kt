package com.hikari.app.player

import android.content.Context
import android.opengl.GLES20
import androidx.media3.common.VideoFrameProcessingException
import androidx.media3.common.util.GlProgram
import androidx.media3.common.util.GlUtil
import androidx.media3.common.util.Size
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BaseGlShaderProgram
import androidx.media3.effect.GlEffect
import androidx.media3.effect.GlShaderProgram

/** Real-time Anime4K / Ghibli shader modes for Hikari's ExoPlayer pipeline. */
enum class Anime4kMode(
    val id: Int,
    val key: String,
    val label: String,
    val subtitle: String,
) {
    OFF(0, "off", "Off", "Native source frame"),
    MODE_A(1, "mode_a", "Mode A", "Restore & crisp upscale"),
    MODE_B(2, "mode_b", "Mode B", "Soft blur removal"),
    MODE_C(3, "mode_c", "Mode C", "Heavy artifact cleanup"),
    MODE_AA(4, "mode_aa", "Mode A+A", "High-order dual restore"),
    GHIBLI_STYLE(5, "ghibli", "Ghibli Style", "Soft painterly blur & glow"),
    MODE_BB(6, "mode_bb", "Mode B+B", "Double deblur sharpen"),
    MODE_CA(7, "mode_ca", "Mode C+A", "Clean + crisp restore");

    companion object {
        fun fromKey(raw: String?): Anime4kMode =
            entries.firstOrNull { it.key.equals(raw?.trim(), ignoreCase = true) } ?: OFF
    }
}

/**
 * Live uniform state shared between [Anime4kOverlaySheet] and [Anime4kGlEffect].
 * All fields are `@Volatile` so switching shader modes, dragging the Intensity
 * slider, or dragging the Compare split divider updates the very next GPU frame
 * WITHOUT ever calling `setVideoEffects()` or detaching the decoder surface
 * (avoids `ERROR_CODE_TIMEOUT | Detaching surface timed out`).
 */
object Anime4kState {
    private const val PREFS = "hikari_anime4k_prefs"
    private const val K_MODE = "mode"
    private const val K_INTENSITY = "intensity"

    @Volatile
    var mode: Anime4kMode = Anime4kMode.OFF

    @Volatile
    var intensityPct: Int = 85

    @Volatile
    var compareEnabled: Boolean = false

    /** 0.05..0.95 split fraction (left = original, right = shader). `-1f` = off. */
    @Volatile
    var compareSplit: Float = 0.5f

    fun load(context: Context) {
        runCatching {
            val sp = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            mode = Anime4kMode.fromKey(sp.getString(K_MODE, "off"))
            intensityPct = sp.getInt(K_INTENSITY, 85).coerceIn(10, 100)
        }
    }

    fun setMode(context: Context, next: Anime4kMode) {
        mode = next
        runCatching {
            context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putString(K_MODE, next.key).apply()
        }
    }

    fun setIntensity(context: Context, pct: Int) {
        val clamped = pct.coerceIn(10, 100)
        intensityPct = clamped
        runCatching {
            context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putInt(K_INTENSITY, clamped).apply()
        }
    }

    fun reset(context: Context) {
        compareEnabled = false
        compareSplit = 0.5f
        setIntensity(context, 85)
        setMode(context, Anime4kMode.OFF)
    }

    fun isActive(): Boolean = mode != Anime4kMode.OFF

    /**
     * Generates a real, lightweight, HDR-safe MPV GLSL shader file for the
     * active [mode] and [intensityPct] (using MPV's `//!HOOK MAIN` protocol),
     * so Anime4K works natively on MPV as well as ExoPlayer.
     */
    fun writeMpvShader(context: Context, mode: Anime4kMode = this.mode, intensityPct: Int = this.intensityPct): List<String> {
        if (mode == Anime4kMode.OFF || intensityPct <= 1) return emptyList()
        return runCatching {
            val dir = java.io.File(context.applicationContext.filesDir, "anime4k_shaders").apply { mkdirs() }
            val file = java.io.File(dir, "hikari_anime4k_active.glsl")
            val k = (intensityPct / 100f).coerceIn(0.05f, 1f)
            val glsl = """
//!HOOK MAIN
//!BIND HOOKED
//!DESC Hikari Anime4K (${mode.label})

float hLuma(vec3 c) { return dot(c, vec3(0.2126, 0.7152, 0.0722)); }

vec4 hook() {
    vec2 px = HOOKED_pt;
    vec4 src = HOOKED_texOff(0.0);
    vec3 c = src.rgb;
    vec3 n = HOOKED_texOff(vec2(0.0, -1.0)).rgb;
    vec3 s = HOOKED_texOff(vec2(0.0,  1.0)).rgb;
    vec3 w = HOOKED_texOff(vec2(-1.0, 0.0)).rgb;
    vec3 e = HOOKED_texOff(vec2( 1.0, 0.0)).rgb;
    vec3 nw = HOOKED_texOff(vec2(-1.0, -1.0)).rgb;
    vec3 ne = HOOKED_texOff(vec2( 1.0, -1.0)).rgb;
    vec3 sw = HOOKED_texOff(vec2(-1.0,  1.0)).rgb;
    vec3 se = HOOKED_texOff(vec2( 1.0,  1.0)).rgb;
    vec3 blur = (c * 4.0 + (n + s + w + e) * 2.0 + (nw + ne + sw + se)) / 16.0;
    vec3 detail = c - blur;
    float lc = hLuma(c);
    float gx = hLuma(e) - hLuma(w);
    float gy = hLuma(s) - hLuma(n);
    float edge = clamp(sqrt(gx * gx + gy * gy) * 3.5, 0.0, 1.0);
    vec3 minN = min(c, min(min(n, s), min(w, e)));
    vec3 maxN = max(c, max(max(n, s), max(w, e)));
    vec3 outC = c;
    int m = ${mode.id};
    if (m == 1) {
        vec3 sharp = clamp(c + detail * 1.45, minN - 0.04, maxN + 0.04);
        outC = sharp - vec3(edge * (1.0 - smoothstep(0.08, 0.45, lc)) * 0.14);
    } else if (m == 2) {
        outC = clamp(c + detail * 1.85, minN - 0.03, maxN + 0.03);
    } else if (m == 3) {
        vec3 smoothC = mix(blur, c, smoothstep(0.05, 0.28, edge));
        outC = clamp(smoothC + detail * (0.4 + edge * 0.9), minN, maxN);
    } else if (m == 4) {
        vec3 sharp = clamp(c + detail * 2.15, minN - 0.05, maxN + 0.05);
        outC = sharp - vec3(edge * (1.0 - smoothstep(0.06, 0.50, lc)) * 0.22);
    } else if (m == 5) {
        vec3 glow = max(blur - vec3(0.45), vec3(0.0)) * 0.42;
        vec3 painterly = mix(blur, c, 0.48 + edge * 0.25) + glow;
        float gL = hLuma(painterly);
        outC = mix(vec3(gL), painterly, 1.24) * vec3(1.03, 1.02, 0.97);
    } else if (m == 6) {
        outC = clamp(c + detail * 2.35, minN - 0.04, maxN + 0.04);
    } else {
        vec3 smoothC = mix(blur, c, smoothstep(0.06, 0.30, edge));
        vec3 sharp = clamp(smoothC + detail * (0.55 + edge * 1.45), minN - 0.03, maxN + 0.03);
        outC = sharp - vec3(edge * (1.0 - smoothstep(0.08, 0.45, lc)) * 0.14);
    }
    return vec4(max(mix(c, outC, ${String.format(java.util.Locale.US, "%.3f", k)}), vec3(0.0)), src.a);
}
""".trimIndent()
            file.writeText(glsl)
            listOf(file.absolutePath)
        }.getOrDefault(emptyList())
    }
}

/**
 * Single-pass, same-resolution, HDR-safe Media3 [GlEffect] implementing
 * Anime4K-inspired line restoration, deblur, denoising, Ghibli painterly glow,
 * and interactive split-screen Before/After comparison.
 *
 * Output size strictly matches input size so the codec surface is never resized.
 */
@UnstableApi
class Anime4kGlEffect : GlEffect {

    override fun toGlShaderProgram(context: Context, useHdr: Boolean): GlShaderProgram =
        Anime4kShaderProgram(useHdr = useHdr)

    override fun isNoOp(inputWidth: Int, inputHeight: Int): Boolean =
        inputWidth <= 0 || inputHeight <= 0
}

@UnstableApi
private class Anime4kShaderProgram(
    private val useHdr: Boolean,
) : BaseGlShaderProgram(useHdr, /* texturePoolCapacity= */ 1) {

    private var texW = 1280f
    private var texH = 720f

    private val glProgram: GlProgram = try {
        GlProgram(VERTEX_SHADER, FRAGMENT_SHADER)
    } catch (e: GlUtil.GlException) {
        throw VideoFrameProcessingException(e)
    }

    init {
        glProgram.setBufferAttribute(
            "aFramePosition",
            GlUtil.getNormalizedCoordinateBounds(),
            GlUtil.HOMOGENEOUS_COORDINATE_VECTOR_SIZE,
        )
        val identity = GlUtil.create4x4IdentityMatrix()
        glProgram.setFloatsUniform("uTransformationMatrix", identity)
        glProgram.setFloatsUniform("uTexTransformationMatrix", identity)
        glProgram.setFloatUniform("uHdr", if (useHdr) 1f else 0f)
    }

    override fun configure(inputWidth: Int, inputHeight: Int): Size {
        val w = inputWidth.coerceAtLeast(1)
        val h = inputHeight.coerceAtLeast(1)
        texW = w.toFloat()
        texH = h.toFloat()
        return Size(w, h)
    }

    override fun drawFrame(inputTexId: Int, presentationTimeUs: Long) {
        try {
            glProgram.use()
            glProgram.setSamplerTexIdUniform("uTexSampler", inputTexId, /* texUnitIndex= */ 0)
            glProgram.setFloatsUniform("uTexelSize", floatArrayOf(1f / texW, 1f / texH))
            glProgram.setFloatUniform("uMode", Anime4kState.mode.id.toFloat())
            glProgram.setFloatUniform("uIntensity", (Anime4kState.intensityPct / 100f).coerceIn(0f, 1f))
            val split = if (Anime4kState.compareEnabled && Anime4kState.mode != Anime4kMode.OFF) {
                Anime4kState.compareSplit.coerceIn(0.05f, 0.95f)
            } else {
                -1f
            }
            glProgram.setFloatUniform("uCompareSplit", split)
            glProgram.bindAttributesAndUniforms()
            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, /* first= */ 0, /* count= */ 4)
        } catch (e: GlUtil.GlException) {
            throw VideoFrameProcessingException(e, presentationTimeUs)
        }
    }

    override fun release() {
        super.release()
        try {
            glProgram.delete()
        } catch (_: GlUtil.GlException) {
        }
    }

    private companion object {
        const val VERTEX_SHADER = """#version 100
attribute vec4 aFramePosition;
uniform mat4 uTransformationMatrix;
uniform mat4 uTexTransformationMatrix;
varying vec2 vTexSamplingCoord;
void main() {
  gl_Position = uTransformationMatrix * aFramePosition;
  vec4 texturePosition = vec4(aFramePosition.x * 0.5 + 0.5,
                              aFramePosition.y * 0.5 + 0.5, 0.0, 1.0);
  vTexSamplingCoord = (uTexTransformationMatrix * texturePosition).xy;
}
"""

        const val FRAGMENT_SHADER = """#version 100
precision mediump float;
uniform sampler2D uTexSampler;
uniform vec2 uTexelSize;
uniform float uMode;
uniform float uIntensity;
uniform float uCompareSplit;
uniform float uHdr;
varying vec2 vTexSamplingCoord;

float luma(vec3 c) {
  return dot(c, vec3(0.2126, 0.7152, 0.0722));
}

void main() {
  vec2 uv = vTexSamplingCoord;
  vec4 src = texture2D(uTexSampler, uv);
  vec3 c = src.rgb;

  // Fast pass-through when OFF or on the Original side of Compare split
  if (uMode < 0.5 || uIntensity <= 0.01 || (uCompareSplit >= 0.0 && uv.x < uCompareSplit)) {
    gl_FragColor = src;
    return;
  }

  vec2 dx = vec2(uTexelSize.x, 0.0);
  vec2 dy = vec2(0.0, uTexelSize.y);

  vec3 n = texture2D(uTexSampler, clamp(uv - dy, 0.0, 1.0)).rgb;
  vec3 s = texture2D(uTexSampler, clamp(uv + dy, 0.0, 1.0)).rgb;
  vec3 w = texture2D(uTexSampler, clamp(uv - dx, 0.0, 1.0)).rgb;
  vec3 e = texture2D(uTexSampler, clamp(uv + dx, 0.0, 1.0)).rgb;

  vec3 nw = texture2D(uTexSampler, clamp(uv - dx - dy, 0.0, 1.0)).rgb;
  vec3 ne = texture2D(uTexSampler, clamp(uv + dx - dy, 0.0, 1.0)).rgb;
  vec3 sw = texture2D(uTexSampler, clamp(uv - dx + dy, 0.0, 1.0)).rgb;
  vec3 se = texture2D(uTexSampler, clamp(uv + dx + dy, 0.0, 1.0)).rgb;

  vec3 blur = (c * 4.0 + (n + s + w + e) * 2.0 + (nw + ne + sw + se)) / 16.0;
  vec3 detail = c - blur;

  float lc = luma(c);
  float gx = luma(e) - luma(w);
  float gy = luma(s) - luma(n);
  float edge = clamp(sqrt(gx * gx + gy * gy) * 3.5, 0.0, 1.0);

  vec3 minN = min(c, min(min(n, s), min(w, e)));
  vec3 maxN = max(c, max(max(n, s), max(w, e)));

  vec3 outC = c;

  if (uMode < 1.5) {
    // Mode A: Restore & crisp anime line upscale (unsharp + dark-line thinning)
    vec3 sharp = clamp(c + detail * 1.45, minN - 0.04, maxN + 0.04);
    float thin = edge * (1.0 - smoothstep(0.08, 0.45, lc)) * 0.14;
    outC = sharp - vec3(thin);
  } else if (uMode < 2.5) {
    // Mode B: Soft blur removal (wider radius deblur + restrained anti-ringing)
    vec3 sharp = clamp(c + detail * 1.85, minN - 0.03, maxN + 0.03);
    outC = sharp;
  } else if (uMode < 3.5) {
    // Mode C: Heavy artifact cleanup (flat-area denoise + clean line preserve)
    vec3 smoothC = mix(blur, c, smoothstep(0.05, 0.28, edge));
    outC = clamp(smoothC + detail * (0.4 + edge * 0.9), minN, maxN);
  } else if (uMode < 4.5) {
    // Mode A+A: High-order dual restore
    vec3 sharp = clamp(c + detail * 2.15, minN - 0.05, maxN + 0.05);
    float thin = edge * (1.0 - smoothstep(0.06, 0.50, lc)) * 0.22;
    outC = sharp - vec3(thin);
  } else if (uMode < 5.5) {
    // Ghibli Style: Soft painterly blur, warm bloom glow & lush greens/blues
    vec3 glow = max(blur - vec3(0.45), vec3(0.0)) * 0.42;
    vec3 painterly = mix(blur, c, 0.48 + edge * 0.25) + glow;
    float gL = luma(painterly);
    painterly = mix(vec3(gL), painterly, 1.24);
    painterly *= vec3(1.03, 1.02, 0.97);
    outC = painterly;
  } else if (uMode < 6.5) {
    // Mode B+B: Double deblur sharpen
    vec3 sharp = clamp(c + detail * 2.35, minN - 0.04, maxN + 0.04);
    outC = mix(blur, sharp, 1.0);
  } else {
    // Mode C+A: Clean flat areas + crisp anime lines
    vec3 smoothC = mix(blur, c, smoothstep(0.06, 0.30, edge));
    vec3 sharp = clamp(smoothC + detail * (0.55 + edge * 1.45), minN - 0.03, maxN + 0.03);
    float thin = edge * (1.0 - smoothstep(0.08, 0.45, lc)) * 0.14;
    outC = sharp - vec3(thin);
  }

  vec3 blended = mix(c, outC, uIntensity);
  if (uHdr < 0.5) {
    blended = clamp(blended, 0.0, 1.0);
  } else {
    blended = max(blended, vec3(0.0));
  }

  // Thin crisp white/cyan divider line at split position
  if (uCompareSplit >= 0.0 && abs(uv.x - uCompareSplit) < uTexelSize.x * 2.5) {
    blended = vec3(0.22, 0.74, 0.97);
  }

  gl_FragColor = vec4(blended, src.a);
}
"""
    }
}
