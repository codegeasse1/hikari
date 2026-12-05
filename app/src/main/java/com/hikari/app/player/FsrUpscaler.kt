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

/**
 * FSR-style real-time upscaling for the media3 effect pipeline.
 *
 * This is the light, in-playback upscaler: a GPU bilinear upscale followed by
 * a contrast-adaptive sharpening pass. It does NOT invent new detail (that
 * needs an offline neural super-resolution pass). It reconstructs edges and
 * removes the softness a low-resolution source has when the display stretches
 * it to a bigger panel, which is what makes 480p/720p read as clean on a
 * 1080p/4K screen.
 *
 * The previous revision clamped the sharpened value to the local min/max of a
 * five-tap cross. On real footage that clamp cancelled most of the boost —
 * especially at the Light strength — so the feature looked like it did
 * nothing. This revision uses an RCAS-style limit relative to the local
 * contrast (with headroom), so edges are visibly sharpened while halos stay
 * bounded.
 *
 * HDR is safe: it runs in the same working space media3 hands the effects
 * chain.
 */
@UnstableApi
enum class FsrMode(val key: String) {
    OFF("off"),
    AUTO("auto"),
    ALWAYS("always");

    companion object {
        fun fromKey(key: String?): FsrMode =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: OFF
    }
}

@UnstableApi
enum class FsrStrength(val key: String, val amount: Float, val label: String) {
    // Amounts are shader multipliers. They are deliberately noticeable:
    // 0.8 is already a clear crispening, not a placebo.
    LIGHT("light", 0.8f, "Light"),
    MEDIUM("medium", 1.5f, "Medium"),
    STRONG("strong", 2.4f, "Strong"),
    CINEMATIC("cinematic", 2.1f, "Cinematic");

    companion object {
        fun fromIndex(index: Int): FsrStrength = entries.getOrElse(index) { MEDIUM }

        fun fromKey(key: String?): FsrStrength =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: MEDIUM
    }
}

/** A resolved upscale request: the output size to render at, plus strength. */
data class FsrConfig(
    val targetWidth: Int,
    val targetHeight: Int,
    val strength: FsrStrength,
)

/**
 * One [GlEffect] that both upscales (by rendering into the supplied target
 * size) and sharpens in the same fragment pass.
 */
@UnstableApi
class FsrUpscaler(private val config: FsrConfig) : GlEffect {

    init {
        com.hikari.app.data.Logs.log(
            "FsrUpscaler",
            "created ${config.targetWidth}x${config.targetHeight} strength=${config.strength.key}",
        )
    }

    override fun toGlShaderProgram(context: Context, useHdr: Boolean): GlShaderProgram =
        FsrShaderProgram(
            useHdr = useHdr,
            targetWidth = config.targetWidth,
            targetHeight = config.targetHeight,
            sharpness = config.strength.amount,
            // The colour grade is part of the upscale now, not a separate
            // "Cinematic" strength: it scales with the chosen strength so the
            // picture visibly changes at every setting.
            grade = (config.strength.amount / 2.4f).coerceIn(0f, 1f),
        )

    override fun isNoOp(inputWidth: Int, inputHeight: Int): Boolean =
        inputWidth <= 0 || inputHeight <= 0
}

@UnstableApi
private class FsrShaderProgram(
    useHdr: Boolean,
    private val targetWidth: Int,
    private val targetHeight: Int,
    private val sharpness: Float,
    private val grade: Float,
) : BaseGlShaderProgram(useHdr, /* texturePoolCapacity= */ 1) {

    private val glProgram: GlProgram = try {
        GlProgram(VERTEX_SHADER, FRAGMENT_SHADER)
    } catch (e: GlUtil.GlException) {
        throw VideoFrameProcessingException(e)
    }

    private var inputWidth = 0
    private var inputHeight = 0

    init {
        glProgram.setBufferAttribute(
            "aFramePosition",
            GlUtil.getNormalizedCoordinateBounds(),
            GlUtil.HOMOGENEOUS_COORDINATE_VECTOR_SIZE,
        )
        val identity = GlUtil.create4x4IdentityMatrix()
        glProgram.setFloatsUniform("uTransformationMatrix", identity)
        glProgram.setFloatsUniform("uTexTransformationMatrix", identity)
        glProgram.setFloatUniform("uSharpness", sharpness)
        glProgram.setFloatUniform("uGrade", grade)
    }

    override fun configure(inputWidth: Int, inputHeight: Int): Size {
        this.inputWidth = inputWidth.coerceAtLeast(1)
        this.inputHeight = inputHeight.coerceAtLeast(1)
        // Respect the GPU's own texture limit; a 4K target on a chip that
        // tops out at 2048 would simply fail.
        val maxTexture = IntArray(1)
        GLES20.glGetIntegerv(GLES20.GL_MAX_TEXTURE_SIZE, maxTexture, 0)
        val gpuCap = if (maxTexture[0] in 512..16384) maxTexture[0] else 4096
        val tw = maxOf(this.inputWidth, targetWidth).coerceAtMost(minOf(7680, gpuCap))
        val th = maxOf(this.inputHeight, targetHeight).coerceAtMost(minOf(4320, gpuCap))
        glProgram.setFloatsUniform(
            "uInputSize",
            floatArrayOf(this.inputWidth.toFloat(), this.inputHeight.toFloat()),
        )
        com.hikari.app.data.Logs.log(
            "FsrUpscaler",
            "configure ${inputWidth}x${inputHeight} → ${tw}x${th} sharp=$sharpness",
        )
        return Size(tw, th)
    }

    override fun drawFrame(inputTexId: Int, presentationTimeUs: Long) {
        try {
            glProgram.use()
            glProgram.setSamplerTexIdUniform("uTexSampler", inputTexId, /* texUnitIndex= */ 0)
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
            // The context is going away anyway.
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

        /**
         * Bilinear upscale (the GPU does that while sampling) plus an
         * RCAS-style adaptive sharpen.
         *
         * The high-pass is (center - 4-neighbour blur). Its magnitude is
         * limited relative to the local contrast [mx-mn] with 75% headroom, so
         * a hard edge gets a real boost without white halos, while a flat area
         * (contrast ≈ 0) stays untouched — that is what stops grain and
         * subtitles from sparkling. The 1.6 multiplier keeps the effect
         * visible at the Light strength; the clamp is the safety net, not the
         * main term.
         */
        const val FRAGMENT_SHADER = """#version 100
precision highp float;
uniform sampler2D uTexSampler;
uniform vec2 uInputSize;
uniform float uSharpness;
uniform float uGrade;
varying vec2 vTexSamplingCoord;
void main() {
  vec4 c = texture2D(uTexSampler, vTexSamplingCoord);
  vec2 t = 1.0 / max(uInputSize, vec2(1.0, 1.0));
  vec3 n = texture2D(uTexSampler, vTexSamplingCoord + vec2(0.0, -t.y)).rgb;
  vec3 s = texture2D(uTexSampler, vTexSamplingCoord + vec2(0.0,  t.y)).rgb;
  vec3 e = texture2D(uTexSampler, vTexSamplingCoord + vec2( t.x, 0.0)).rgb;
  vec3 w = texture2D(uTexSampler, vTexSamplingCoord + vec2(-t.x, 0.0)).rgb;
  vec3 mn = min(c.rgb, min(min(n, s), min(e, w)));
  vec3 mx = max(c.rgb, max(max(n, s), max(e, w)));
  vec3 blur = (n + s + e + w) * 0.25;
  vec3 hp = (c.rgb - blur) * uSharpness * 1.6;
  vec3 limit = max(mx - mn, vec3(0.004)) * 0.75;
  vec3 sharp = c.rgb + clamp(hp, -limit, limit);

  // Filmic colour grade that runs WITH the upscale: richer saturation,
  // a little more contrast, warm highlights and cool shadows. It scales
  // with the strength slider so the difference is visible on real footage
  // instead of a barely-there 6% tint.
  float l = dot(sharp, vec3(0.2126, 0.7152, 0.0722));
  float sat = 1.10 + 0.20 * uGrade;
  vec3 graded = mix(vec3(l), sharp, sat);
  float contrast = 1.02 + 0.07 * uGrade;
  graded = (graded - 0.5) * contrast + 0.5;
  // Warm the highlights, cool the shadows: the classic cinematic split.
  float hi = smoothstep(0.35, 1.0, l);
  float lo = 1.0 - smoothstep(0.0, 0.55, l);
  graded.r += 0.035 * uGrade * hi;
  graded.b += 0.025 * uGrade * lo;
  // Lift the deepest blacks a touch so the grade does not crush detail.
  graded += vec3(0.010 * uGrade) * lo;

  // Subtle dither stops the extra contrast banding in flat skies.
  float d = fract(sin(dot(vTexSamplingCoord * vec2(1234.5, 9876.5),
                          vec2(12.9898, 78.233))) * 43758.5453);
  graded += (d - 0.5) / 255.0;
  gl_FragColor = vec4(clamp(graded, 0.0, 1.0), c.a);
}
"""
    }
}
