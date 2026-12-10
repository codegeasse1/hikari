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
import kotlin.math.cos
import kotlin.math.sin

/**
 * Single-pass colour grading [GlEffect] supporting BOTH SDR (`useHdr = false`)
 * and HDR (`useHdr = true`, PQ/HLG/BT.2020) without throwing Media3's
 * `IllegalArgumentException: HDR is not yet supported` from `HslAdjustment`.
 */
@UnstableApi
data class ColorGradeEffect(
    val hueDeg: Float = 0f,
    val saturationPct: Float = 0f,
    val lightnessPct: Float = 0f,
    val contrastPct: Float = 0f,
    val gammaPct: Float = 0f,
    val brightness: Float = 0f,
    val redScale: Float = 1f,
    val greenScale: Float = 1f,
    val blueScale: Float = 1f,
) : GlEffect {

    fun isNeutral(): Boolean =
        hueDeg == 0f &&
            saturationPct == 0f &&
            lightnessPct == 0f &&
            contrastPct == 0f &&
            gammaPct == 0f &&
            brightness == 0f &&
            redScale == 1f &&
            greenScale == 1f &&
            blueScale == 1f

    override fun toGlShaderProgram(context: Context, useHdr: Boolean): GlShaderProgram =
        ColorGradeShaderProgram(useHdr = useHdr, spec = this)

    override fun isNoOp(inputWidth: Int, inputHeight: Int): Boolean =
        inputWidth <= 0 || inputHeight <= 0 || isNeutral()
}

@UnstableApi
private class ColorGradeShaderProgram(
    useHdr: Boolean,
    spec: ColorGradeEffect,
) : BaseGlShaderProgram(useHdr, /* texturePoolCapacity= */ 1) {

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

        val rad = Math.toRadians(spec.hueDeg.toDouble())
        glProgram.setFloatUniform("uHueCos", cos(rad).toFloat())
        glProgram.setFloatUniform("uHueSin", sin(rad).toFloat())
        glProgram.setFloatUniform(
            "uSaturation",
            (1f + spec.saturationPct / 100f).coerceIn(0f, 3f),
        )
        glProgram.setFloatUniform(
            "uContrast",
            (1f + spec.contrastPct / 100f).coerceIn(0.2f, 2.5f),
        )
        val lift = (spec.lightnessPct / 100f * 0.5f + spec.brightness).coerceIn(-0.6f, 0.6f)
        glProgram.setFloatUniform("uLift", lift)
        // Positive gamma lifts midtones (< 1.0 exponent); negative deepens them.
        val gammaExp = (1f - (spec.gammaPct / 100f) * 0.45f).coerceIn(0.35f, 2.2f)
        glProgram.setFloatUniform("uGamma", gammaExp)
        glProgram.setFloatsUniform(
            "uRgbScale",
            floatArrayOf(spec.redScale, spec.greenScale, spec.blueScale),
        )
        glProgram.setFloatUniform("uHdr", if (useHdr) 1f else 0f)
    }

    override fun configure(inputWidth: Int, inputHeight: Int): Size =
        Size(inputWidth.coerceAtLeast(1), inputHeight.coerceAtLeast(1))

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
precision highp float;
uniform sampler2D uTexSampler;
uniform float uHueCos;
uniform float uHueSin;
uniform float uSaturation;
uniform float uContrast;
uniform float uLift;
uniform float uGamma;
uniform vec3 uRgbScale;
uniform float uHdr;
varying vec2 vTexSamplingCoord;

vec3 rotateHue(vec3 col, float cosA, float sinA) {
  const vec3 k = vec3(0.57735027, 0.57735027, 0.57735027);
  return col * cosA + cross(k, col) * sinA + k * dot(k, col) * (1.0 - cosA);
}

void main() {
  vec4 c = texture2D(uTexSampler, vTexSamplingCoord);
  vec3 rgb = max(c.rgb, vec3(0.0));
  if (abs(uHueSin) > 0.0001 || uHueCos < 0.9999) {
    rgb = rotateHue(rgb, uHueCos, uHueSin);
  }
  float luma = dot(rgb, vec3(0.2126, 0.7152, 0.0722));
  rgb = mix(vec3(luma), rgb, uSaturation);
  rgb *= uRgbScale;
  float pivot = mix(0.5, 0.18, uHdr);
  rgb = (rgb - pivot) * uContrast + pivot;
  rgb += vec3(uLift * mix(1.0, 0.35, uHdr));
  rgb = max(rgb, vec3(0.0001));
  if (abs(uGamma - 1.0) > 0.001) {
    rgb = pow(rgb, vec3(uGamma));
  }
  rgb = uHdr > 0.5 ? max(rgb, vec3(0.0)) : clamp(rgb, 0.0, 1.0);
  gl_FragColor = vec4(rgb, c.a);
}
"""
    }
}
