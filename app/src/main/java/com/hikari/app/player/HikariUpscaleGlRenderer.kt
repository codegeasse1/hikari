package com.hikari.app.player

import android.content.Context
import android.graphics.SurfaceTexture
import android.opengl.GLES11Ext
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import android.os.Handler
import android.os.Looper
import android.view.Surface
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.util.concurrent.atomic.AtomicBoolean
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10

/**
 * KizaKu-style real-time OpenGL ES 2.0 video surface for Hikari's ExoPlayer
 * pipeline (SDR). Routes decoded frames through a direct `SurfaceTexture`
 * -> `GLSurfaceView` fused Anime4K / Ghibli shader pass — NEVER calling
 * Media3 `setVideoEffects()` and NEVER detaching/rebuilding the decoder.
 *
 * All shader controls (`Anime4kState.mode`, `intensityPct`, `compareEnabled`,
 * `compareSplit`) are read live on every frame via `@Volatile` fields, so
 * switching modes or dragging Intensity/Compare updates immediately at 60fps.
 */
@UnstableApi
class HikariUpscaleGlView(context: Context) : GLSurfaceView(context) {

    private val renderer: HikariUpscaleGlRenderer
    private val mainHandler = Handler(Looper.getMainLooper())

    init {
        setEGLContextClientVersion(2)
        setEGLConfigChooser(8, 8, 8, 8, 0, 0)
        preserveEGLContextOnPause = true
        renderer = HikariUpscaleGlRenderer(
            onRequestRender = { requestRender() },
            onSurfaceReady = { surface -> mainHandler.post { onSurfaceReadyCb?.invoke(surface) } },
            onSurfaceDestroyed = { surface -> mainHandler.post { onSurfaceDestroyedCb?.invoke(surface) } },
            onFirstFrame = { mainHandler.post { onFirstFrameCb?.invoke() } },
            onGlError = { err -> mainHandler.post { onGlErrorCb?.invoke(err) } },
        )
        setRenderer(renderer)
        renderMode = RENDERMODE_WHEN_DIRTY
    }

    var onSurfaceReadyCb: ((Surface) -> Unit)? = null
    var onSurfaceDestroyedCb: ((Surface) -> Unit)? = null
    var onFirstFrameCb: (() -> Unit)? = null
    var onGlErrorCb: ((String) -> Unit)? = null

    fun currentSurface(): Surface? = renderer.activeSurface()

    fun updateVideoGeometry(width: Int, height: Int, pixelWidthHeightRatio: Float = 1f) {
        renderer.setVideoGeometry(width, height, pixelWidthHeightRatio)
        requestRender()
    }

    /** 0 = FIT, 1 = CROP, 2 = FILL (matches PlayerActivity.resizeIndex). */
    fun updateResizeMode(resizeIndex: Int) {
        renderer.setResizeMode(resizeIndex)
        requestRender()
    }

    fun releaseResources() {
        val r = renderer
        queueEvent { r.releaseOnGlThread() }
    }

    override fun onDetachedFromWindow() {
        releaseResources()
        super.onDetachedFromWindow()
    }
}

@UnstableApi
private class HikariUpscaleGlRenderer(
    private val onRequestRender: () -> Unit,
    private val onSurfaceReady: (Surface) -> Unit,
    private val onSurfaceDestroyed: (Surface) -> Unit,
    private val onFirstFrame: () -> Unit,
    private val onGlError: (String) -> Unit,
) : GLSurfaceView.Renderer {

    private var oesTexId = 0
    private var surfaceTexture: SurfaceTexture? = null
    @Volatile private var videoSurface: Surface? = null
    private var programId = 0

    // Locations
    private var aPosLoc = -1
    private var aUvLoc = -1
    private var uTexMatrixLoc = -1
    private var uVertexScaleLoc = -1
    private var uTexLoc = -1
    private var uTexelLoc = -1
    private var uStyleModeLoc = -1
    private var uReachLoc = -1
    private var uRestoreLoc = -1
    private var uDenoiseLoc = -1
    private var uLineDarkLoc = -1
    private var uCompareSplitLoc = -1
    private var uGradeOnLoc = -1
    private var uHueCosLoc = -1
    private var uHueSinLoc = -1
    private var uSaturationLoc = -1
    private var uContrastLoc = -1
    private var uLiftLoc = -1
    private var uGammaLoc = -1
    private var uRgbScaleLoc = -1

    private val texMatrix = FloatArray(16)
    private val frameAvailable = AtomicBoolean(false)
    private val firstFrameReported = AtomicBoolean(false)

    @Volatile private var viewW = 1
    @Volatile private var viewH = 1
    @Volatile private var videoW = 1920
    @Volatile private var videoH = 816
    @Volatile private var par = 1f
    @Volatile private var resizeIdx = 0

    private val vertexBuf: FloatBuffer = ByteBuffer
        .allocateDirect(QUAD_VERTS.size * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
        .apply {
            put(QUAD_VERTS)
            position(0)
        }

    private val uvBuf: FloatBuffer = ByteBuffer
        .allocateDirect(QUAD_UVS.size * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
        .apply {
            put(QUAD_UVS)
            position(0)
        }

    fun activeSurface(): Surface? = videoSurface?.takeIf { it.isValid }

    fun setVideoGeometry(w: Int, h: Int, pixelAspect: Float) {
        if (w > 0 && h > 0) {
            videoW = w
            videoH = h
            par = if (pixelAspect > 0f && pixelAspect.isFinite()) pixelAspect else 1f
        }
    }

    fun setResizeMode(idx: Int) {
        resizeIdx = idx.coerceIn(0, 2)
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        runCatching {
            Matrix.setIdentityM(texMatrix, 0)
            programId = buildProgram(VERTEX_SHADER, FRAGMENT_SHADER)
            aPosLoc = GLES20.glGetAttribLocation(programId, "aPosition")
            aUvLoc = GLES20.glGetAttribLocation(programId, "aTexCoord")
            uTexMatrixLoc = GLES20.glGetUniformLocation(programId, "uTexMatrix")
            uVertexScaleLoc = GLES20.glGetUniformLocation(programId, "uVertexScale")
            uTexLoc = GLES20.glGetUniformLocation(programId, "uOesTex")
            uTexelLoc = GLES20.glGetUniformLocation(programId, "uTexelSize")
            uStyleModeLoc = GLES20.glGetUniformLocation(programId, "uStyleMode")
            uReachLoc = GLES20.glGetUniformLocation(programId, "uReachScale")
            uRestoreLoc = GLES20.glGetUniformLocation(programId, "uRestoreStrength")
            uDenoiseLoc = GLES20.glGetUniformLocation(programId, "uDenoiseStrength")
            uLineDarkLoc = GLES20.glGetUniformLocation(programId, "uLineDarkening")
            uCompareSplitLoc = GLES20.glGetUniformLocation(programId, "uCompareSplit")
            uGradeOnLoc = GLES20.glGetUniformLocation(programId, "uGradeOn")
            uHueCosLoc = GLES20.glGetUniformLocation(programId, "uHueCos")
            uHueSinLoc = GLES20.glGetUniformLocation(programId, "uHueSin")
            uSaturationLoc = GLES20.glGetUniformLocation(programId, "uSaturation")
            uContrastLoc = GLES20.glGetUniformLocation(programId, "uContrast")
            uLiftLoc = GLES20.glGetUniformLocation(programId, "uLift")
            uGammaLoc = GLES20.glGetUniformLocation(programId, "uGamma")
            uRgbScaleLoc = GLES20.glGetUniformLocation(programId, "uRgbScale")

            val tex = IntArray(1)
            GLES20.glGenTextures(1, tex, 0)
            oesTexId = tex[0]
            GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, oesTexId)
            GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
            GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
            GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
            GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)

            val st = SurfaceTexture(oesTexId).apply {
                setOnFrameAvailableListener {
                    frameAvailable.set(true)
                    onRequestRender()
                }
            }
            surfaceTexture = st
            val surf = Surface(st)
            videoSurface = surf
            firstFrameReported.set(false)
            onSurfaceReady(surf)
        }.onFailure { t ->
            onGlError("GL_INIT: ${t.message ?: t.javaClass.simpleName}")
        }
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        viewW = width.coerceAtLeast(1)
        viewH = height.coerceAtLeast(1)
        GLES20.glViewport(0, 0, viewW, viewH)
    }

    override fun onDrawFrame(gl: GL10?) {
        val st = surfaceTexture ?: return
        if (programId == 0 || oesTexId == 0) return

        if (frameAvailable.compareAndSet(true, false)) {
            runCatching {
                st.updateTexImage()
                st.getTransformMatrix(texMatrix)
                if (firstFrameReported.compareAndSet(false, true)) {
                    onFirstFrame()
                }
            }.onFailure {
                onGlError("GL_TEX: ${it.message ?: it.javaClass.simpleName}")
                return
            }
        }

        GLES20.glClearColor(0f, 0f, 0f, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)
        GLES20.glUseProgram(programId)

        // Aspect scaling matching FIT (0), CROP (1), FILL (2)
        val scale = computeVertexScale(viewW, viewH, videoW, videoH, par, resizeIdx)
        GLES20.glUniform2f(uVertexScaleLoc, scale[0], scale[1])
        GLES20.glUniformMatrix4fv(uTexMatrixLoc, 1, false, texMatrix, 0)

        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, oesTexId)
        GLES20.glUniform1i(uTexLoc, 0)

        val tw = 1f / videoW.coerceAtLeast(320).toFloat()
        val th = 1f / videoH.coerceAtLeast(240).toFloat()
        GLES20.glUniform2f(uTexelLoc, tw, th)

        val mode = Anime4kState.mode
        val k = (Anime4kState.intensityPct / 100f).coerceIn(0f, 1f)
        val styleMode: Int
        val reach: Float
        val restore: Float
        val denoise: Float
        val lineDark: Float

        when (mode) {
            Anime4kMode.OFF -> {
                styleMode = -1; reach = 1f; restore = 0f; denoise = 0f; lineDark = 0f
            }
            Anime4kMode.MODE_A -> {
                styleMode = 0; reach = 1.15f; restore = 0.90f * k; denoise = 0.20f * k; lineDark = 0.34f * k
            }
            Anime4kMode.MODE_B -> {
                styleMode = 1; reach = 1.15f; restore = 0.92f * k; denoise = 0.20f * k; lineDark = 0.14f * k
            }
            Anime4kMode.MODE_C -> {
                styleMode = 2; reach = 1.15f; restore = 0.85f * k; denoise = 0.85f * k; lineDark = 0.12f * k
            }
            Anime4kMode.MODE_AA -> {
                styleMode = 0; reach = 1.40f; restore = 1.25f * k; denoise = 0.22f * k; lineDark = 0.45f * k
            }
            Anime4kMode.GHIBLI_STYLE -> {
                styleMode = 3; reach = 1.75f; restore = 1.00f * k; denoise = 0.0f; lineDark = 0.16f * k
            }
            Anime4kMode.MODE_BB -> {
                styleMode = 1; reach = 1.45f; restore = 1.22f * k; denoise = 0.25f * k; lineDark = 0.16f * k
            }
            Anime4kMode.MODE_CA -> {
                styleMode = 2; reach = 1.25f; restore = 1.05f * k; denoise = 0.80f * k; lineDark = 0.36f * k
            }
        }

        val grade = Anime4kState.colorGrade
        val gradeOn = !grade.isNeutral
        val split = if (Anime4kState.compareEnabled && (mode != Anime4kMode.OFF || gradeOn)) {
            Anime4kState.compareSplit.coerceIn(0.05f, 0.95f)
        } else {
            -1f
        }

        GLES20.glUniform1i(uStyleModeLoc, styleMode)
        GLES20.glUniform1f(uReachLoc, reach)
        GLES20.glUniform1f(uRestoreLoc, restore)
        GLES20.glUniform1f(uDenoiseLoc, denoise)
        GLES20.glUniform1f(uLineDarkLoc, lineDark)
        GLES20.glUniform1f(uCompareSplitLoc, split)
        GLES20.glUniform1i(uGradeOnLoc, if (gradeOn) 1 else 0)
        val hueRad = Math.toRadians(grade.hueDeg.toDouble())
        GLES20.glUniform1f(uHueCosLoc, kotlin.math.cos(hueRad).toFloat())
        GLES20.glUniform1f(uHueSinLoc, kotlin.math.sin(hueRad).toFloat())
        GLES20.glUniform1f(uSaturationLoc, (1f + grade.saturationPct / 100f).coerceIn(0f, 3f))
        GLES20.glUniform1f(uContrastLoc, (1f + grade.contrastPct / 100f).coerceIn(0.2f, 2.5f))
        val lift = (grade.lightnessPct / 100f * 0.5f + grade.brightness).coerceIn(-0.6f, 0.6f)
        GLES20.glUniform1f(uLiftLoc, lift)
        val gammaExp = (1f - (grade.gammaPct / 100f) * 0.45f).coerceIn(0.35f, 2.2f)
        GLES20.glUniform1f(uGammaLoc, gammaExp)
        GLES20.glUniform3f(uRgbScaleLoc, grade.redScale, grade.greenScale, grade.blueScale)

        vertexBuf.position(0)
        GLES20.glEnableVertexAttribArray(aPosLoc)
        GLES20.glVertexAttribPointer(aPosLoc, 2, GLES20.GL_FLOAT, false, 0, vertexBuf)

        uvBuf.position(0)
        GLES20.glEnableVertexAttribArray(aUvLoc)
        GLES20.glVertexAttribPointer(aUvLoc, 2, GLES20.GL_FLOAT, false, 0, uvBuf)

        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)

        GLES20.glDisableVertexAttribArray(aPosLoc)
        GLES20.glDisableVertexAttribArray(aUvLoc)
    }

    fun releaseOnGlThread() {
        val oldSurf = videoSurface
        videoSurface = null
        if (oldSurf != null) {
            onSurfaceDestroyed(oldSurf)
            runCatching { oldSurf.release() }
        }
        runCatching { surfaceTexture?.setOnFrameAvailableListener(null) }
        runCatching { surfaceTexture?.release() }
        surfaceTexture = null
        if (oesTexId != 0) {
            GLES20.glDeleteTextures(1, intArrayOf(oesTexId), 0)
            oesTexId = 0
        }
        if (programId != 0) {
            GLES20.glDeleteProgram(programId)
            programId = 0
        }
    }

    private fun computeVertexScale(
        vw: Int,
        vh: Int,
        srcW: Int,
        srcH: Int,
        pixelRatio: Float,
        mode: Int,
    ): FloatArray {
        if (mode == 2 || vw <= 0 || vh <= 0 || srcW <= 0 || srcH <= 0) return floatArrayOf(1f, 1f)
        val viewAspect = vw.toFloat() / vh.toFloat()
        val videoAspect = (srcW.toFloat() * pixelRatio) / srcH.toFloat()
        return if (mode == 1) {
            // CROP / ZOOM
            if (videoAspect > viewAspect) floatArrayOf(videoAspect / viewAspect, 1f)
            else floatArrayOf(1f, viewAspect / videoAspect)
        } else {
            // FIT
            if (videoAspect > viewAspect) floatArrayOf(1f, viewAspect / videoAspect)
            else floatArrayOf(videoAspect / viewAspect, 1f)
        }
    }

    private fun buildProgram(vsSrc: String, fsSrc: String): Int {
        val vs = compileShader(GLES20.GL_VERTEX_SHADER, vsSrc)
        val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, fsSrc)
        val prog = GLES20.glCreateProgram()
        GLES20.glAttachShader(prog, vs)
        GLES20.glAttachShader(prog, fs)
        GLES20.glLinkProgram(prog)
        val linkStatus = IntArray(1)
        GLES20.glGetProgramiv(prog, GLES20.GL_LINK_STATUS, linkStatus, 0)
        GLES20.glDeleteShader(vs)
        GLES20.glDeleteShader(fs)
        if (linkStatus[0] == 0) {
            val info = GLES20.glGetProgramInfoLog(prog)
            GLES20.glDeleteProgram(prog)
            throw RuntimeException("GL link failed: $info")
        }
        return prog
    }

    private fun compileShader(type: Int, src: String): Int {
        val sh = GLES20.glCreateShader(type)
        GLES20.glShaderSource(sh, src)
        GLES20.glCompileShader(sh)
        val status = IntArray(1)
        GLES20.glGetShaderiv(sh, GLES20.GL_COMPILE_STATUS, status, 0)
        if (status[0] == 0) {
            val info = GLES20.glGetShaderInfoLog(sh)
            GLES20.glDeleteShader(sh)
            throw RuntimeException("GL shader compile failed: $info")
        }
        return sh
    }

    private companion object {
        val QUAD_VERTS = floatArrayOf(
            -1f, -1f,
             1f, -1f,
            -1f,  1f,
             1f,  1f,
        )
        val QUAD_UVS = floatArrayOf(
            0f, 0f,
            1f, 0f,
            0f, 1f,
            1f, 1f,
        )

        const val VERTEX_SHADER = """
precision highp float;
attribute vec2 aPosition;
attribute vec2 aTexCoord;
uniform mat4 uTexMatrix;
uniform vec2 uVertexScale;
varying highp vec2 vScreenUv;
varying highp vec2 vUv;
void main() {
    vScreenUv = aTexCoord;
    vUv = (uTexMatrix * vec4(aTexCoord, 0.0, 1.0)).xy;
    gl_Position = vec4(aPosition * uVertexScale, 0.0, 1.0);
}
"""

        const val FRAGMENT_SHADER = """
#extension GL_OES_EGL_image_external : require
precision highp float;
varying highp vec2 vScreenUv;
varying highp vec2 vUv;
uniform samplerExternalOES uOesTex;
uniform vec2 uTexelSize;
uniform float uReachScale;
uniform float uRestoreStrength;
uniform float uDenoiseStrength;
uniform float uLineDarkening;
uniform float uCompareSplit;
uniform int uStyleMode; // -1 = Off, 0 = Crisp Restore (A/A+A), 1 = Deblur (B/B+B), 2 = Denoise+Restore (C/C+A), 3 = Ghibli Soft Blur
uniform int uGradeOn;
uniform float uHueCos;
uniform float uHueSin;
uniform float uSaturation;
uniform float uContrast;
uniform float uLift;
uniform float uGamma;
uniform vec3 uRgbScale;

float luma(vec3 c) {
    return dot(c, vec3(0.2126, 0.7152, 0.0722));
}

vec3 rotateHue(vec3 col, float cosA, float sinA) {
    const vec3 k = vec3(0.57735027, 0.57735027, 0.57735027);
    return col * cosA + cross(k, col) * sinA + k * dot(k, col) * (1.0 - cosA);
}

vec3 applyGrade(vec3 rgb) {
    if (uGradeOn == 0) return rgb;
    rgb = max(rgb, vec3(0.0));
    if (abs(uHueSin) > 0.0001 || uHueCos < 0.9999) {
        rgb = rotateHue(rgb, uHueCos, uHueSin);
    }
    float lum = luma(rgb);
    rgb = mix(vec3(lum), rgb, uSaturation);
    rgb *= uRgbScale;
    rgb = (rgb - 0.5) * uContrast + 0.5;
    rgb += vec3(uLift);
    rgb = max(rgb, vec3(0.0001));
    if (abs(uGamma - 1.0) > 0.001) {
        rgb = pow(rgb, vec3(uGamma));
    }
    return clamp(rgb, 0.0, 1.0);
}

void main() {
    vec4 src = texture2D(uOesTex, clamp(vUv, 0.0, 1.0));
    vec3 c = src.rgb;

    // Divider line for Compare split screen
    if (uCompareSplit >= 0.0 && abs(vScreenUv.x - uCompareSplit) < uTexelSize.x * 3.0) {
        gl_FragColor = vec4(0.22, 0.74, 0.97, 1.0);
        return;
    }

    // Original (left) side of Compare split bypasses both Anime4K and Visual grade
    if (uCompareSplit >= 0.0 && vScreenUv.x < uCompareSplit) {
        gl_FragColor = vec4(c, 1.0);
        return;
    }

    // Anime4K off: run Visual / Custom colour grade only (or pure passthrough)
    if (uStyleMode < 0 || uRestoreStrength <= 0.01) {
        gl_FragColor = vec4(applyGrade(c), 1.0);
        return;
    }

    vec2 step = uTexelSize * uReachScale;
    vec3 n  = texture2D(uOesTex, clamp(vUv + vec2(0.0, -step.y), 0.0, 1.0)).rgb;
    vec3 s  = texture2D(uOesTex, clamp(vUv + vec2(0.0,  step.y), 0.0, 1.0)).rgb;
    vec3 e  = texture2D(uOesTex, clamp(vUv + vec2( step.x, 0.0), 0.0, 1.0)).rgb;
    vec3 w  = texture2D(uOesTex, clamp(vUv + vec2(-step.x, 0.0), 0.0, 1.0)).rgb;
    vec3 nw = texture2D(uOesTex, clamp(vUv + vec2(-step.x, -step.y), 0.0, 1.0)).rgb;
    vec3 ne = texture2D(uOesTex, clamp(vUv + vec2( step.x, -step.y), 0.0, 1.0)).rgb;
    vec3 sw = texture2D(uOesTex, clamp(vUv + vec2(-step.x,  step.y), 0.0, 1.0)).rgb;
    vec3 se = texture2D(uOesTex, clamp(vUv + vec2( step.x,  step.y), 0.0, 1.0)).rgb;

    vec3 avgCross = (n + s + e + w) * 0.25;
    vec3 avgDiag = (nw + ne + sw + se) * 0.25;
    vec3 avgAll = (avgCross * 2.0 + avgDiag) / 3.0;
    vec3 minC = min(c, min(min(min(n, s), min(e, w)), min(min(nw, ne), min(sw, se))));
    vec3 maxC = max(c, max(max(max(n, s), max(e, w)), max(max(nw, ne), max(sw, se))));

    float gx = -luma(nw) - 2.0 * luma(w) - luma(sw) + luma(ne) + 2.0 * luma(e) + luma(se);
    float gy = -luma(nw) - 2.0 * luma(n) - luma(ne) + luma(sw) + 2.0 * luma(s) + luma(se);
    float gradMag = sqrt(gx * gx + gy * gy) * 0.25;
    float edgeMask = smoothstep(0.05, 0.24, gradMag);

    // Ghibli Style: Silky Painterly Soft Blur + Sunlit Highlight Bloom
    if (uStyleMode == 3) {
        vec2 bStep = step * 2.2;
        vec3 wideSoft = (
            texture2D(uOesTex, clamp(vUv + vec2(0.0, -bStep.y), 0.0, 1.0)).rgb +
            texture2D(uOesTex, clamp(vUv + vec2(0.0,  bStep.y), 0.0, 1.0)).rgb +
            texture2D(uOesTex, clamp(vUv + vec2( bStep.x, 0.0), 0.0, 1.0)).rgb +
            texture2D(uOesTex, clamp(vUv + vec2(-bStep.x, 0.0), 0.0, 1.0)).rgb
        ) * 0.25;
        vec3 painterly = c * 0.20 + avgCross * 0.34 + avgDiag * 0.22 + wideSoft * 0.24;
        vec3 ghibli = mix(painterly, c, smoothstep(0.12, 0.45, gradMag) * 0.28);
        vec3 bloom = max(wideSoft - vec3(0.48), vec3(0.0)) * (0.48 * clamp(uRestoreStrength, 0.2, 1.0));
        float lum = luma(ghibli);
        vec3 boosted = mix(vec3(lum), ghibli, 1.18) * vec3(1.03, 1.02, 0.97) + bloom;
        vec3 outColor = mix(c, boosted, clamp(uRestoreStrength * 0.95, 0.15, 0.96));
        if (uLineDarkening > 0.01) {
            float valley = max(0.0, luma(avgAll) - luma(outColor));
            outColor *= (1.0 - clamp(valley * uLineDarkening * 1.4, 0.0, 0.24));
        }
        gl_FragColor = vec4(applyGrade(clamp(outColor, 0.0, 1.0)), 1.0);
        return;
    }

    vec3 result = c;
    if (uDenoiseStrength > 0.01) {
        float inv2Sig = 1.0 / (2.0 * 0.09 * 0.09);
        vec3 bSum = c;
        float wSum = 1.0;
        float wn = exp(-dot(n - c, n - c) * inv2Sig); bSum += n * wn; wSum += wn;
        float ws = exp(-dot(s - c, s - c) * inv2Sig); bSum += s * ws; wSum += ws;
        float we = exp(-dot(e - c, e - c) * inv2Sig); bSum += e * we; wSum += we;
        float ww = exp(-dot(w - c, w - c) * inv2Sig); bSum += w * ww; wSum += ww;
        result = mix(result, bSum / wSum, uDenoiseStrength * (1.0 - edgeMask * 0.65));
    }

    if (uStyleMode == 0) {
        vec3 detail = result - avgAll;
        result = clamp(result + detail * (uRestoreStrength * (0.90 + 1.40 * edgeMask)), minC - 0.04, maxC + 0.04);
    } else if (uStyleMode == 1) {
        vec2 wStep = step * 2.1;
        vec3 wideBlur = (
            texture2D(uOesTex, clamp(vUv + vec2(0.0, -wStep.y), 0.0, 1.0)).rgb +
            texture2D(uOesTex, clamp(vUv + vec2(0.0,  wStep.y), 0.0, 1.0)).rgb +
            texture2D(uOesTex, clamp(vUv + vec2( wStep.x, 0.0), 0.0, 1.0)).rgb +
            texture2D(uOesTex, clamp(vUv + vec2(-wStep.x, 0.0), 0.0, 1.0)).rgb
        ) * 0.25;
        vec3 deblur = (result - avgAll) * 0.75 + (result - wideBlur) * 0.75;
        result = clamp(result + deblur * (uRestoreStrength * (1.05 + 1.45 * edgeMask)), minC - 0.06, maxC + 0.06);
    } else {
        vec3 detail = result - avgAll;
        result = clamp(result + detail * (uRestoreStrength * (0.55 + 1.35 * edgeMask)), minC - 0.03, maxC + 0.03);
    }

    if (uLineDarkening > 0.01) {
        float valley = max(0.0, luma(avgAll) - luma(result));
        result *= (1.0 - clamp(valley * uLineDarkening * 1.8, 0.0, 0.28));
    }

    gl_FragColor = vec4(applyGrade(clamp(result, 0.0, 1.0)), 1.0);
}
"""
    }
}
