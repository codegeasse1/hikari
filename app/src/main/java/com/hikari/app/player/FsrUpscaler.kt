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
 * This is the light, in-playback upscaler — the same family of technique the
 * anime-upscaling players use: a GPU bilinear upscale followed by a contrast
 * adaptive sharpening pass (RCAS-like), clamped to the local neighbourhood so
 * it sharpens edges without the white halos ordinary unsharp-mask produces.
 *
 * It does NOT invent new detail (that needs an offline neural super-resolution
 * pass). It reconstructs edges and removes the softness a low-resolution
 * source has when the display stretches it to a bigger panel, which is what
 * makes 480p/720p anime read as clean on a 1080p/4K screen.
 *
 * HDR is safe: it runs in the same linear working space media3 hands the
 * effects chain, and only touches luminance relationships, never transfer
 * curves.
 */
@UnstableApi
enum class FsrMode(val key: String) {
    OFF("off"),
    AUTO("auto"),
    ALWAYS("always");

    companion object {
        fun fromKey(key: String?): FsrMode =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: AUTO
    }
}

@UnstableApi
enum class FsrStrength(val key: String, val amount: Float, val label: String) {
    LIGHT("light", 0.30f, "Light"),
    MEDIUM("medium", 0.60f, "Medium"),
    STRONG("strong", 0.95f, "Strong");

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

    override fun toGlShaderProgram(context: Context, useHdr: Boolean): GlShaderProgram =
        FsrShaderProgram(
            useHdr = useHdr,
            targetWidth = config.targetWidth,
            targetHeight = config.targetHeight,
            sharpness = config.strength.amount,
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
    }

    override fun configure(inputWidth: Int, inputHeight: Int): Size {
        this.inputWidth = inputWidth.coerceAtLeast(1)
        this.inputHeight = inputHeight.coerceAtLeast(1)
        // The target was computed with the source's aspect ratio. Guard against
        // an impossible/oversized request so a bad display metric can never
        // allocate a gigantic texture, and respect the GPU's own texture limit
        // (a 4K target on a GLES2 chip that tops out at 2048 would simply fail).
        val maxTexture = IntArray(1)
        GLES20.glGetIntegerv(GLES20.GL_MAX_TEXTURE_SIZE, maxTexture, 0)
        val gpuCap = if (maxTexture[0] in 512..16384) maxTexture[0] else 4096
        val tw = maxOf(this.inputWidth, targetWidth).coerceAtMost(minOf(7680, gpuCap))
        val th = maxOf(this.inputHeight, targetHeight).coerceAtMost(minOf(4320, gpuCap))
        glProgram.setFloatsUniform(
            "uInputSize",
            floatArrayOf(this.inputWidth.toFloat(), this.inputHeight.toFloat()),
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
            // Nothing to do on teardown; the context is going away anyway.
        }
    }

    private companion object {
        const val VERTEX_SHADER = """
#version 100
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
         * Bilinear upscale (the GPU does that while sampling) plus an RCAS-like
         * adaptive sharpen. The five-tap cross is high-passed, then clamped to
         * the local min/max — the clamp is what stops harsh overshoot on
         * subtitles, hard edges and film grain.
         */
        const val FRAGMENT_SHADER = """
#version 100
precision highp float;
uniform sampler2D uTexSampler;
uniform vec2 uInputSize;
uniform float uSharpness;
varying vec2 vTexSamplingCoord;
void main() {
  vec4 c = texture2D(uTexSampler, vTexSamplingCoord);
  vec2 t = 1.0 / max(uInputSize, vec2(1.0, 1.0));
  vec4 n = texture2D(uTexSampler, vTexSamplingCoord + vec2(0.0, -t.y));
  vec4 s = texture2D(uTexSampler, vTexSamplingCoord + vec2(0.0,  t.y));
  vec4 e = texture2D(uTexSampler, vTexSamplingCoord + vec2( t.x, 0.0));
  vec4 w = texture2D(uTexSampler, vTexSamplingCoord + vec2(-t.x, 0.0));
  vec3 mn = min(c.rgb, min(min(n.rgb, s.rgb), min(e.rgb, w.rgb)));
  vec3 mx = max(c.rgb, max(max(n.rgb, s.rgb), max(e.rgb, w.rgb)));
  vec3 blur = (n.rgb + s.rgb + e.rgb + w.rgb) * 0.25;
  vec3 sharp = c.rgb + (c.rgb - blur) * uSharpness;
  gl_FragColor = vec4(clamp(sharp, mn, mx), c.a);
}
"""
    }
}
