package com.hikari.app.ui.theme

import android.content.Context
import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// ─────────────────────────────────────────────────────────────────────────────
// Hikari Expressive Design System (Material 3 Expressive · Light & Dark · Dynamic)
// ─────────────────────────────────────────────────────────────────────────────

/**
 * Synchronous, zero-flicker preferences for Expressive Dynamic themes.
 * Persists wallpaper dynamic-color and softer-background flags locally.
 */
/**
 * Process-wide live mirror of the active Expressive Material 3 palette so
 * View-based screens (Hikari Player, nested player dialogs, Server pages)
 * stay 100% synced with the user's dynamic wallpaper theme.
 */
object ExpressiveRuntimePalette {
    @Volatile var active: Boolean = false
    @Volatile var isDark: Boolean = true
    @Volatile var bg: Int = 0xFF141210.toInt()
    @Volatile var surfaceLow: Int = 0xFF1B1815.toInt()
    @Volatile var surfaceMid: Int = 0xFF211D19.toInt()
    @Volatile var surfaceHigh: Int = 0xFF2A2520.toInt()
    @Volatile var surfaceHighest: Int = 0xFF332D27.toInt()
    @Volatile var primary: Int = 0xFFD9B89C.toInt()
    @Volatile var onPrimary: Int = 0xFF1A140F.toInt()
    @Volatile var primaryContainer: Int = 0xFF4A3728.toInt()
    @Volatile var onPrimaryContainer: Int = 0xFFF5E6D8.toInt()
    @Volatile var onSurface: Int = 0xFFEDE6DF.toInt()
    @Volatile var onSurfaceVariant: Int = 0xFFB8AEA4.toInt()
    @Volatile var outline: Int = 0xFF4A423A.toInt()

    /** Cold-start sync for View-based Activities (e.g. PlayerActivity launched
     *  from PiP/notification/shortcut before MainActivity composes HikariTheme). */
    fun syncFromContext(context: Context, mode: HikariThemeMode) {
        if (!mode.isExpressive) {
            active = false
            return
        }
        ExpressivePrefs.ensureLoaded(context)
        val dyn = ExpressivePrefs.dynamicColor.value
        val softer = ExpressivePrefs.softerBg.value
        val scheme = if (mode.isLight) expressiveLightColorScheme(context, dyn, softer)
                     else expressiveDarkColorScheme(context, dyn, softer)
        sync(true, scheme)
    }

    fun sync(enabled: Boolean, scheme: ColorScheme) {
        active = enabled
        if (!enabled) return
        isDark = scheme.background.luminance() < 0.5f
        bg = scheme.background.toArgb()
        surfaceLow = scheme.surfaceContainerLow.toArgb()
        surfaceMid = scheme.surfaceContainer.toArgb()
        surfaceHigh = scheme.surfaceContainerHigh.toArgb()
        surfaceHighest = scheme.surfaceContainerHighest.toArgb()
        primary = scheme.primary.toArgb()
        onPrimary = scheme.onPrimary.toArgb()
        primaryContainer = scheme.primaryContainer.toArgb()
        onPrimaryContainer = scheme.onPrimaryContainer.toArgb()
        onSurface = scheme.onSurface.toArgb()
        onSurfaceVariant = scheme.onSurfaceVariant.toArgb()
        outline = scheme.outlineVariant.toArgb()
    }

    fun withAlpha(color: Int, alpha: Float): Int {
        val a = (alpha.coerceIn(0f, 1f) * 255f).toInt().coerceIn(0, 255)
        return (color and 0x00FFFFFF) or (a shl 24)
    }

    private fun blendArgb(c1: Int, c2: Int, ratio: Float): Int {
        val r = ratio.coerceIn(0f, 1f)
        val inv = 1f - r
        val a = (((c1 ushr 24) and 0xFF) * inv + ((c2 ushr 24) and 0xFF) * r).toInt().coerceIn(0, 255)
        val red = (((c1 ushr 16) and 0xFF) * inv + ((c2 ushr 16) and 0xFF) * r).toInt().coerceIn(0, 255)
        val g = (((c1 ushr 8) and 0xFF) * inv + ((c2 ushr 8) and 0xFF) * r).toInt().coerceIn(0, 255)
        val b = ((c1 and 0xFF) * inv + (c2 and 0xFF) * r).toInt().coerceIn(0, 255)
        return (a shl 24) or (red shl 16) or (g shl 8) or b
    }

    private fun isLightColor(argb: Int): Boolean {
        val r = ((argb ushr 16) and 0xFF) / 255.0
        val g = ((argb ushr 8) and 0xFF) / 255.0
        val b = (argb and 0xFF) / 255.0
        return (0.2126 * r + 0.7152 * g + 0.0722 * b) > 0.48
    }

    fun cinemaBg(): Int = if (isDark) bg else blendArgb(0xFF0E0D0C.toInt(), primary, 0.05f)
    fun cinemaSurfaceLow(): Int = if (isDark) surfaceLow else blendArgb(0xFF151412.toInt(), primary, 0.07f)
    fun cinemaSurfaceMid(): Int = if (isDark) surfaceMid else blendArgb(0xFF1C1A18.toInt(), primary, 0.08f)
    fun cinemaSurfaceHigh(): Int = if (isDark) surfaceHigh else blendArgb(0xFF25221F.toInt(), primary, 0.10f)
    fun cinemaSurfaceHighest(): Int = if (isDark) surfaceHighest else blendArgb(0xFF2F2B27.toInt(), primary, 0.12f)
    fun cinemaPrimary(): Int = if (isDark) primary else blendArgb(primary, 0xFFFFFFFF.toInt(), 0.36f)
    fun cinemaOnPrimary(): Int = if (isLightColor(cinemaPrimary())) 0xFF141210.toInt() else 0xFFFFFFFF.toInt()
    fun cinemaPrimaryContainer(): Int = if (isDark) primaryContainer else blendArgb(0xFF2E2822.toInt(), primary, 0.38f)
    fun cinemaOnPrimaryContainer(): Int = if (isDark) onPrimaryContainer else blendArgb(primary, 0xFFFFFFFF.toInt(), 0.86f)
    fun cinemaOnSurface(): Int = if (isDark) onSurface else 0xFFF4F1EE.toInt()
    fun cinemaOnSurfaceVariant(): Int = if (isDark) onSurfaceVariant else 0xFFB8B2AC.toInt()
    fun cinemaOutline(): Int = if (isDark) withAlpha(outline, 0.55f) else 0x24FFFFFF
}

object ExpressivePrefs {
    private const val PREFS = "hikari_expressive_theme"
    private const val KEY_DYNAMIC = "dynamic_color"
    private const val KEY_SOFTER_BG = "softer_bg"

    @Volatile
    private var loaded = false

    private val _dynamicColor = MutableStateFlow(true)
    val dynamicColor: StateFlow<Boolean> = _dynamicColor.asStateFlow()

    private val _softerBg = MutableStateFlow(false)
    val softerBg: StateFlow<Boolean> = _softerBg.asStateFlow()

    fun ensureLoaded(context: Context) {
        if (loaded) return
        synchronized(this) {
            if (loaded) return
            runCatching {
                val p = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                _dynamicColor.value = p.getBoolean(KEY_DYNAMIC, true)
                _softerBg.value = p.getBoolean(KEY_SOFTER_BG, false)
            }
            loaded = true
        }
    }

    fun setDynamicColor(context: Context, enabled: Boolean) {
        ensureLoaded(context)
        _dynamicColor.value = enabled
        runCatching {
            context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putBoolean(KEY_DYNAMIC, enabled).apply()
        }
    }

    fun setSofterBg(context: Context, enabled: Boolean) {
        ensureLoaded(context)
        _softerBg.value = enabled
        runCatching {
            context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putBoolean(KEY_SOFTER_BG, enabled).apply()
        }
    }
}

val LocalExpressiveUi = compositionLocalOf { false }

@Composable
fun isExpressiveUi(): Boolean = LocalExpressiveUi.current

// ───────────────────────── Sage Pastel Fallback Palette ─────────────────────

private val SageLightBg = Color(0xFFF3F6F2)
private val SageLightBgSoft = Color(0xFFEAEFE9)
private val SageLightSurface = Color(0xFFFFFFFF)
private val SageLightContainerLowest = Color(0xFFFFFFFF)
private val SageLightContainerLow = Color(0xFFEBF1EB)
private val SageLightContainer = Color(0xFFE3ECE4)
private val SageLightContainerHigh = Color(0xFFD9E5DB)
private val SageLightContainerHighest = Color(0xFFCEDCD0)
private val SageLightPrimary = Color(0xFF3A5A4A)
private val SageLightSecondary = Color(0xFF4F6B5C)
private val SageLightTertiary = Color(0xFF3B666B)
private val SageLightInk = Color(0xFF19241E)
private val SageLightMuted = Color(0xFF53635A)
private val SageLightOutline = Color(0xFFC2D0C5)

private val SageDarkBg = Color(0xFF0E1411)
private val SageDarkBgSoft = Color(0xFF121A16)
private val SageDarkSurface = Color(0xFF141D18)
private val SageDarkContainerLowest = Color(0xFF0A0F0C)
private val SageDarkContainerLow = Color(0xFF161F1B)
private val SageDarkContainer = Color(0xFF1B2620)
private val SageDarkContainerHigh = Color(0xFF233029)
private val SageDarkContainerHighest = Color(0xFF2C3B33)
private val SageDarkPrimary = Color(0xFFA7D4BA)
private val SageDarkOnPrimary = Color(0xFF103624)
private val SageDarkSecondary = Color(0xFFB5CCBE)
private val SageDarkTertiary = Color(0xFF9ACDD4)
private val SageDarkInk = Color(0xFFE5EFE9)
private val SageDarkMuted = Color(0xFF9AB0A3)
private val SageDarkOutline = Color(0xFF35453C)

/**
 * Builds the Material 3 Expressive Light color scheme.
 * Uses Android 12+ wallpaper dynamic colors when enabled and available,
 * harmonized into soft tonal surfaces; falls back cleanly to Sage Pastel.
 */
fun expressiveLightColorScheme(
    context: Context,
    dynamicEnabled: Boolean,
    softerBg: Boolean = false,
): ColorScheme {
    val sys = if (dynamicEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        runCatching { dynamicLightColorScheme(context) }.getOrNull()
    } else null
    if (sys != null) {
        val bgBase = if (softerBg) lerp(sys.surfaceContainer, sys.primary, 0.04f)
        else lerp(sys.background, sys.surfaceContainerLow, 0.35f)
        val cLow = lerp(sys.surfaceContainerLow, sys.primary, 0.045f)
        val cMid = lerp(sys.surfaceContainer, sys.primary, 0.06f)
        val cHigh = lerp(sys.surfaceContainerHigh, sys.primary, 0.08f)
        val cHighest = lerp(sys.surfaceContainerHighest, sys.primary, 0.10f)
        val pContainer = lerp(sys.primaryContainer, sys.primary, 0.18f)
        return sys.copy(
            background = bgBase,
            surface = bgBase,
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = cLow,
            surfaceContainer = cMid,
            surfaceContainerHigh = cHigh,
            surfaceContainerHighest = cHighest,
            surfaceVariant = cMid,
            primaryContainer = pContainer,
            onPrimaryContainer = lerp(sys.onSurface, sys.primary, 0.35f),
            secondaryContainer = lerp(cHigh, pContainer, 0.38f),
            outlineVariant = lerp(sys.outlineVariant, sys.background, 0.25f),
        )
    }
    val bg = if (softerBg) SageLightBgSoft else SageLightBg
    return lightColorScheme(
        primary = SageLightPrimary,
        onPrimary = Color.White,
        primaryContainer = Color(0xFFD5E8DA),
        onPrimaryContainer = SageLightInk,
        secondary = SageLightSecondary,
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFD7E6DB),
        onSecondaryContainer = SageLightInk,
        tertiary = SageLightTertiary,
        onTertiary = Color.White,
        background = bg,
        onBackground = SageLightInk,
        surface = bg,
        onSurface = SageLightInk,
        surfaceVariant = SageLightContainer,
        onSurfaceVariant = SageLightMuted,
        error = Color(0xFFBA1A1A),
        outline = SageLightMuted,
        outlineVariant = SageLightOutline,
        surfaceContainerLowest = SageLightContainerLowest,
        surfaceContainerLow = SageLightContainerLow,
        surfaceContainer = SageLightContainer,
        surfaceContainerHigh = SageLightContainerHigh,
        surfaceContainerHighest = SageLightContainerHighest,
        scrim = Color.Black,
    )
}

/**
 * Builds the Material 3 Expressive Dark color scheme.
 * Uses Android 12+ wallpaper dynamic colors when enabled and available;
 * falls back cleanly to Deep Sage.
 */
fun expressiveDarkColorScheme(
    context: Context,
    dynamicEnabled: Boolean,
    softerBg: Boolean = false,
): ColorScheme {
    val sys = if (dynamicEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        runCatching { dynamicDarkColorScheme(context) }.getOrNull()
    } else null
    if (sys != null) {
        // Harmonize primary/containers from one tonal family so buttons never
        // clash bright blue against warm neutral/brown cards.
        val unifiedPrimary = lerp(sys.primary, sys.primaryContainer, 0.40f)
        val bgBase = if (softerBg) lerp(sys.surfaceContainerLow, sys.background, 0.3f)
        else sys.background
        val cLow = lerp(sys.surfaceContainerLow, unifiedPrimary, 0.045f)
        val cMid = lerp(sys.surfaceContainer, unifiedPrimary, 0.065f)
        val cHigh = lerp(sys.surfaceContainerHigh, unifiedPrimary, 0.085f)
        val cHighest = lerp(sys.surfaceContainerHighest, unifiedPrimary, 0.11f)
        val pContainer = lerp(cHigh, unifiedPrimary, 0.28f)
        return sys.copy(
            primary = unifiedPrimary,
            onPrimary = if (unifiedPrimary.luminance() > 0.42f) Color(0xFF14161A) else Color.White,
            primaryContainer = pContainer,
            onPrimaryContainer = lerp(Color.White, unifiedPrimary, 0.18f),
            secondaryContainer = lerp(cHigh, unifiedPrimary, 0.16f),
            onSecondaryContainer = lerp(Color.White, unifiedPrimary, 0.12f),
            tertiary = lerp(sys.tertiary, unifiedPrimary, 0.35f),
            background = bgBase,
            surface = bgBase,
            surfaceContainerLowest = lerp(bgBase, Color.Black, 0.28f),
            surfaceContainerLow = cLow,
            surfaceContainer = cMid,
            surfaceContainerHigh = cHigh,
            surfaceContainerHighest = cHighest,
            surfaceVariant = cMid,
        )
    }
    val bg = if (softerBg) SageDarkBgSoft else SageDarkBg
    return darkColorScheme(
        primary = SageDarkPrimary,
        onPrimary = SageDarkOnPrimary,
        primaryContainer = Color(0xFF244333),
        onPrimaryContainer = Color(0xFFC5EBD4),
        secondary = SageDarkSecondary,
        onSecondary = Color(0xFF1F3529),
        secondaryContainer = Color(0xFF263B30),
        onSecondaryContainer = SageDarkInk,
        tertiary = SageDarkTertiary,
        onTertiary = Color(0xFF0A363B),
        background = bg,
        onBackground = SageDarkInk,
        surface = SageDarkSurface,
        onSurface = SageDarkInk,
        surfaceVariant = SageDarkContainer,
        onSurfaceVariant = SageDarkMuted,
        error = Color(0xFFFFB4AB),
        outline = SageDarkMuted,
        outlineVariant = SageDarkOutline,
        surfaceContainerLowest = SageDarkContainerLowest,
        surfaceContainerLow = SageDarkContainerLow,
        surfaceContainer = SageDarkContainer,
        surfaceContainerHigh = SageDarkContainerHigh,
        surfaceContainerHighest = SageDarkContainerHighest,
        scrim = Color.Black,
    )
}

// ───────────────────────── Expressive Shapes & Type ─────────────────────────

val ExpressiveShapes = Shapes(
    extraSmall = RoundedCornerShape(12.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

/** Smooth organic scalloped/cookie badge shape matching Material 3 Expressive icon tiles. */
fun ScallopBadgeShape(lobes: Int = 10, depth: Float = 0.078f): Shape = GenericShape { size, _ ->
    val cx = size.width / 2f
    val cy = size.height / 2f
    val baseR = minOf(cx, cy) * (1f - depth)
    val amp = minOf(cx, cy) * depth
    val steps = lobes * 12
    val path = Path()
    for (i in 0..steps) {
        val theta = (2.0 * PI * i) / steps
        val r = baseR + amp * cos(lobes * theta).toFloat()
        val x = cx + r * cos(theta).toFloat()
        val y = cy + r * sin(theta).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    addPath(path)
}

val ExpressiveScallopShape: Shape = ScallopBadgeShape(lobes = 10, depth = 0.078f)
val ExpressiveSoftScallopShape: Shape = ScallopBadgeShape(lobes = 8, depth = 0.062f)

fun expressiveTypography(base: Typography): Typography = base.copy(
    displayLarge = base.displayLarge.copy(fontWeight = FontWeight.Black, letterSpacing = (-1.4).sp),
    displayMedium = base.displayMedium.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = (-1.0).sp),
    displaySmall = base.displaySmall.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.7).sp),
    headlineLarge = base.headlineLarge.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.6).sp),
    headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.4).sp),
    headlineSmall = base.headlineSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.3).sp),
    titleLarge = base.titleLarge.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.25).sp),
    titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold),
    labelLarge = base.labelLarge.copy(fontWeight = FontWeight.Bold),
)

@Immutable
data class ExpressivePalette(
    val isLight: Boolean,
    val bg: Color,
    val card: Color,
    val cardStrong: Color,
    val cardSoft: Color,
    val ink: Color,
    val inkMuted: Color,
    val accent: Color,
    val onAccent: Color,
    val accentSoft: Color,
    val dockBg: Color,
    val dockActivePill: Color,
    val artLight: Color,
    val artMid: Color,
    val artDeep: Color,
)

@Composable
fun rememberExpressivePalette(): ExpressivePalette {
    val cs = MaterialTheme.colorScheme
    val isLight = cs.background.luminance() > 0.5f
    return ExpressivePalette(
        isLight = isLight,
        bg = cs.background,
        card = if (isLight) cs.surfaceContainerLow else cs.surfaceContainerLow,
        cardStrong = if (isLight) cs.primaryContainer else cs.primaryContainer,
        cardSoft = if (isLight) cs.surfaceContainer else cs.surfaceContainer,
        ink = cs.onSurface,
        inkMuted = cs.onSurfaceVariant,
        accent = cs.primary,
        onAccent = cs.onPrimary,
        accentSoft = if (isLight) cs.secondaryContainer else cs.secondaryContainer,
        dockBg = if (isLight) cs.surfaceContainer.copy(alpha = 0.96f) else cs.surfaceContainer.copy(alpha = 0.96f),
        dockActivePill = if (isLight) lerp(cs.primaryContainer, cs.primary, 0.22f) else cs.primaryContainer,
        artLight = if (isLight) lerp(cs.primaryContainer, Color.White, 0.35f) else lerp(cs.primaryContainer, cs.surfaceContainerHigh, 0.45f),
        artMid = if (isLight) lerp(cs.primary, cs.surfaceContainerHigh, 0.52f) else lerp(cs.primary, cs.surfaceContainerHighest, 0.48f),
        artDeep = if (isLight) lerp(cs.primary, cs.onSurface, 0.30f) else lerp(cs.primary, cs.primaryContainer, 0.25f),
    )
}

// ───────────────────────── Reusable Expressive Widgets ──────────────────────

/**
 * Animated wavy/squiggly progress bar (flattens gently when paused, supports tap & drag seeking).
 */
@Composable
fun ExpressiveWavyProgress(
    progress: Float,
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    activeColor: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    onSeek: ((Float) -> Unit)? = null,
) {
    val clamped = progress.coerceIn(0f, 1f)
    val ampTarget = if (isPlaying) 1f else 0f
    val amp by animateFloatAsState(
        targetValue = ampTarget,
        animationSpec = tween(320, easing = FastOutSlowInEasing),
        label = "waveAmp",
    )
    val inf = rememberInfiniteTransition(label = "wavePhase")
    val phase by inf.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(1700, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "wavePhaseVal",
    )
    val gestureMod = if (onSeek != null) {
        Modifier
            .pointerInput(onSeek) {
                detectTapGestures { off ->
                    if (size.width > 0) onSeek((off.x / size.width.toFloat()).coerceIn(0f, 1f))
                }
            }
            .pointerInput(onSeek) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    if (size.width > 0) onSeek((change.position.x / size.width.toFloat()).coerceIn(0f, 1f))
                }
            }
    } else Modifier

    Canvas(modifier.height(28.dp).then(gestureMod)) {
        val midY = size.height / 2f
        val thumbW = 4.dp.toPx()
        val thumbH = 16.dp.toPx()
        val activeEnd = (size.width * clamped).coerceIn(0f, size.width)
        val strokeW = 3.5.dp.toPx()

        // Inactive flat track
        if (activeEnd < size.width - 4.dp.toPx()) {
            drawLine(
                color = trackColor,
                start = Offset(activeEnd + 5.dp.toPx(), midY),
                end = Offset(size.width, midY),
                strokeWidth = strokeW,
                cap = StrokeCap.Round,
            )
        }

        // Active wavy segment
        if (activeEnd > 2f) {
            val wavePath = Path()
            val waveAmpPx = 3.6.dp.toPx() * amp
            val wavelengthPx = 28.dp.toPx()
            val step = 3.dp.toPx()
            var x = 0f
            var first = true
            while (x <= activeEnd) {
                val y = midY + sin((x / wavelengthPx) * (2f * PI).toFloat() + phase) * waveAmpPx
                if (first) {
                    wavePath.moveTo(x, y)
                    first = false
                } else {
                    wavePath.lineTo(x, y)
                }
                x += step
            }
            if (x - step < activeEnd) {
                val y = midY + sin((activeEnd / wavelengthPx) * (2f * PI).toFloat() + phase) * waveAmpPx
                wavePath.lineTo(activeEnd, y)
            }
            drawPath(
                path = wavePath,
                color = activeColor,
                style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }

        // Vertical capsule thumb (signature M3 Expressive playhead)
        drawRoundRect(
            color = activeColor,
            topLeft = Offset((activeEnd - thumbW / 2f).coerceIn(0f, size.width - thumbW), midY - thumbH / 2f),
            size = Size(thumbW, thumbH),
            cornerRadius = CornerRadius(thumbW / 2f, thumbW / 2f),
        )
    }
}

/** Pill segmented control with animated active capsule. */
@Composable
fun ExpressivePillSegmented(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(50))
            .background(cs.surfaceContainerLow)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEachIndexed { idx, label ->
            val sel = idx == selectedIndex
            val bg by animateColorAsState(
                targetValue = if (sel) cs.primary else Color.Transparent,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "segBg",
            )
            val fg by animateColorAsState(
                targetValue = if (sel) cs.onPrimary else cs.onSurfaceVariant,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "segFg",
            )
            val radius by animateDpAsState(
                targetValue = if (sel) 24.dp else 14.dp,
                label = "segRad",
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(radius))
                    .background(bg)
                    .clickable { onSelect(idx) }
                    .padding(vertical = 10.dp, horizontal = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    color = fg,
                    fontSize = 13.sp,
                    fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** Rounded vertical pill bar chart for Listening/Watching statistics. */
@Composable
fun ExpressiveStatBars(
    values: List<Float>,
    labels: List<String>,
    highlightIndex: Int = values.indices.lastOrNull() ?: 0,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val maxVal = (values.maxOrNull() ?: 1f).coerceAtLeast(1f)
    val gap = when {
        values.size > 16 -> 3.dp
        values.size > 10 -> 5.dp
        else -> 10.dp
    }
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().height(148.dp),
            horizontalArrangement = Arrangement.spacedBy(gap),
            verticalAlignment = Alignment.Bottom,
        ) {
            values.forEachIndexed { idx, v ->
                val frac = (v / maxVal).coerceIn(0.06f, 1f)
                val hi = idx == highlightIndex
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(frac)
                        .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp, bottomStart = 6.dp, bottomEnd = 6.dp))
                        .background(if (hi) cs.primary else cs.primaryContainer),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        if (values.size <= 10) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(gap),
            ) {
                values.indices.forEach { idx ->
                    val hi = idx == highlightIndex
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        Text(
                            labels.getOrNull(idx).orEmpty(),
                            fontSize = 10.5.sp,
                            fontWeight = if (hi) FontWeight.Bold else FontWeight.Normal,
                            color = if (hi) cs.onSurface else cs.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
        } else {
            val sparseLabels = labels.filter { it.isNotBlank() }
            if (sparseLabels.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    sparseLabels.forEachIndexed { sIdx, lbl ->
                        val isLast = sIdx == sparseLabels.lastIndex
                        Text(
                            lbl,
                            fontSize = 10.sp,
                            fontWeight = if (isLast) FontWeight.Bold else FontWeight.Normal,
                            color = if (isLast) cs.onSurface else cs.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
        }
    }
}

/** Smooth decorative frequency-response EQ curve + glowing band nodes (interactive preview / header). */
@Composable
fun ExpressiveEqCurve(
    bandValues: List<Float>,
    modifier: Modifier = Modifier,
) {
    val pal = rememberExpressivePalette()
    Canvas(modifier.fillMaxWidth().height(110.dp)) {
        if (bandValues.isEmpty()) return@Canvas
        val w = size.width
        val h = size.height
        val padX = 16.dp.toPx()
        val usableW = (w - padX * 2).coerceAtLeast(1f)
        val step = if (bandValues.size > 1) usableW / (bandValues.size - 1) else 0f
        val pts = bandValues.mapIndexed { i, v ->
            val norm = v.coerceIn(-1f, 1f)
            Offset(padX + i * step, h * (0.50f - norm * 0.34f))
        }
        val curve = Path().apply {
            moveTo(pts.first().x, pts.first().y)
            for (i in 0 until pts.size - 1) {
                val p0 = pts[i]
                val p1 = pts[i + 1]
                val midX = (p0.x + p1.x) / 2f
                cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
            }
        }
        val fill = Path().apply {
            addPath(curve)
            lineTo(pts.last().x, h)
            lineTo(pts.first().x, h)
            close()
        }
        drawPath(
            path = fill,
            brush = Brush.verticalGradient(listOf(pal.accent.copy(alpha = 0.28f), pal.accent.copy(alpha = 0.02f))),
        )
        drawPath(
            path = curve,
            color = pal.accent,
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
        )
        pts.forEach { p ->
            drawCircle(color = pal.bg, radius = 6.dp.toPx(), center = p)
            drawCircle(color = pal.accent, radius = 4.dp.toPx(), center = p)
        }
    }
}

// ───────────────────────── Monochrome Bento Artwork ─────────────────────────

enum class ExpressiveArtKind {
    THEME_WAVES,
    APPEARANCE_SWATCH,
    HOME_LAYOUT,
    PLAYBACK_WAVEFORM,
    EQUALIZER_BARS,
    AI_CURATOR,
    INTEGRATIONS,
    DEBRID_CLOUD,
    EXTENSIONS,
    CATALOG_GRID,
    DOWNLOADS,
    NET_SHIELD,
}

/** Duotone vector-style Canvas illustrations for the Expressive Settings Bento grid. */
@Composable
fun ExpressiveBentoArt(
    kind: ExpressiveArtKind,
    modifier: Modifier = Modifier,
) {
    val pal = rememberExpressivePalette()
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        when (kind) {
            ExpressiveArtKind.THEME_WAVES -> {
                // Layered rolling organic hills + sparkles
                val p1 = Path().apply {
                    moveTo(w * 0.16f, h)
                    cubicTo(w * 0.28f, h * 0.50f, w * 0.44f, h * 0.15f, w * 0.62f, 0f)
                    lineTo(w, 0f); lineTo(w, h); close()
                }
                val p2 = Path().apply {
                    moveTo(w * 0.30f, h)
                    cubicTo(w * 0.42f, h * 0.58f, w * 0.56f, h * 0.22f, w * 0.78f, 0f)
                    lineTo(w, 0f); lineTo(w, h); close()
                }
                val p3 = Path().apply {
                    moveTo(w * 0.50f, h)
                    cubicTo(w * 0.64f, h * 0.60f, w * 0.76f, h * 0.26f, w * 0.94f, 0f)
                    lineTo(w, 0f); lineTo(w, h); close()
                }
                drawPath(p1, pal.artLight.copy(alpha = 0.78f))
                drawPath(p2, pal.artMid.copy(alpha = 0.72f))
                drawPath(p3, pal.artDeep.copy(alpha = 0.85f))
                drawSparkle(Offset(w * 0.48f, h * 0.30f), 7.dp.toPx(), pal.artDeep.copy(alpha = 0.72f))
                drawSparkle(Offset(w * 0.59f, h * 0.18f), 4.5.dp.toPx(), pal.artLight.copy(alpha = 0.95f))
                drawSparkle(Offset(w * 0.39f, h * 0.46f), 4.dp.toPx(), pal.artDeep.copy(alpha = 0.55f))
                drawSparkle(Offset(w * 0.82f, h * 0.22f), 5.dp.toPx(), Color.White.copy(alpha = 0.72f))
            }
            ExpressiveArtKind.APPEARANCE_SWATCH -> {
                // Fanned color swatches + mini phone silhouette
                drawCircle(pal.artLight, radius = h * 0.62f, center = Offset(w * 0.12f, h * 0.10f))
                val sw = listOf(pal.artLight, pal.artMid, pal.artDeep.copy(alpha = 0.65f))
                sw.forEachIndexed { idx, col ->
                    drawRoundRect(
                        color = col,
                        topLeft = Offset(w * (0.20f + idx * 0.08f), h * (0.34f - idx * 0.06f)),
                        size = Size(w * 0.14f, h * 0.56f),
                        cornerRadius = CornerRadius(6.dp.toPx()),
                    )
                }
                drawRoundRect(
                    color = pal.artDeep.copy(alpha = 0.85f),
                    topLeft = Offset(w * 0.50f, h * 0.10f),
                    size = Size(w * 0.40f, h * 0.86f),
                    cornerRadius = CornerRadius(10.dp.toPx()),
                )
                drawRoundRect(
                    color = pal.bg.copy(alpha = 0.92f),
                    topLeft = Offset(w * 0.54f, h * 0.18f),
                    size = Size(w * 0.32f, h * 0.70f),
                    cornerRadius = CornerRadius(7.dp.toPx()),
                )
                drawCircle(pal.artMid, radius = h * 0.14f, center = Offset(w * 0.70f, h * 0.44f))
            }
            ExpressiveArtKind.HOME_LAYOUT -> {
                // Rounded mini bento squares + phone preview
                drawRoundRect(pal.artDeep.copy(alpha = 0.78f), Offset(w * 0.08f, h * 0.18f), Size(w * 0.20f, h * 0.36f), CornerRadius(6.dp.toPx()))
                drawRoundRect(pal.artMid.copy(alpha = 0.7f), Offset(w * 0.14f, h * 0.58f), Size(w * 0.20f, h * 0.30f), CornerRadius(6.dp.toPx()))
                drawRoundRect(pal.artLight, Offset(w * 0.42f, h * 0.08f), Size(w * 0.52f, h * 0.86f), CornerRadius(10.dp.toPx()))
                drawRoundRect(pal.artMid.copy(alpha = 0.65f), Offset(w * 0.48f, h * 0.24f), Size(w * 0.18f, h * 0.28f), CornerRadius(5.dp.toPx()))
                drawRoundRect(pal.artDeep.copy(alpha = 0.55f), Offset(w * 0.70f, h * 0.24f), Size(w * 0.18f, h * 0.28f), CornerRadius(5.dp.toPx()))
                drawRoundRect(pal.artDeep.copy(alpha = 0.45f), Offset(w * 0.48f, h * 0.58f), Size(w * 0.40f, h * 0.24f), CornerRadius(5.dp.toPx()))
            }
            ExpressiveArtKind.PLAYBACK_WAVEFORM -> {
                val heights = listOf(0.28f, 0.46f, 0.34f, 0.62f, 0.50f, 0.78f, 0.40f, 0.86f, 0.56f, 0.74f, 0.44f, 0.60f, 0.32f, 0.42f)
                val barW = (w / (heights.size * 1.95f)).coerceAtMost(5.5.dp.toPx())
                val gap = (w - barW * heights.size) / (heights.size - 1).coerceAtLeast(1)
                val midY = h / 2f
                heights.forEachIndexed { idx, f ->
                    val bh = h * f * 0.80f
                    val x = idx * (barW + gap)
                    val col = if (idx == 7) pal.artDeep else pal.artDeep.copy(alpha = 0.78f)
                    drawRoundRect(
                        color = col,
                        topLeft = Offset(x, midY - bh / 2f),
                        size = Size(barW, bh),
                        cornerRadius = CornerRadius(barW / 2f),
                    )
                }
                val headX = 7 * (barW + gap) + barW / 2f
                drawCircle(pal.ink, radius = 4.dp.toPx(), center = Offset(headX, midY - h * 0.42f))
                drawCircle(pal.ink, radius = 2.dp.toPx(), center = Offset(headX, midY))
            }
            ExpressiveArtKind.EQUALIZER_BARS -> {
                val wave = Path().apply {
                    moveTo(0f, h * 0.52f)
                    cubicTo(w * 0.22f, h * 0.14f, w * 0.42f, h * 0.90f, w * 0.68f, h * 0.34f)
                    cubicTo(w * 0.82f, h * 0.12f, w * 0.92f, h * 0.66f, w, h * 0.46f)
                }
                drawPath(wave, pal.artMid.copy(alpha = 0.65f), style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round))
                val levels = listOf(0.50f, 0.72f, 0.44f, 0.80f, 0.58f, 0.66f)
                val bw = 6.dp.toPx()
                val startX = w * 0.22f
                val span = w * 0.68f
                val g = span / (levels.size - 1).coerceAtLeast(1)
                levels.forEachIndexed { i, f ->
                    val bh = h * f * 0.72f
                    val x = startX + i * g
                    drawRoundRect(
                        color = if (i == 4) pal.artDeep else pal.artMid,
                        topLeft = Offset(x - bw / 2f, h * 0.84f - bh),
                        size = Size(bw, bh),
                        cornerRadius = CornerRadius(bw / 2f),
                    )
                    if (i == 4) {
                        drawRoundRect(
                            color = pal.artDeep,
                            topLeft = Offset(x - 6.dp.toPx(), h * 0.84f - bh * 0.75f),
                            size = Size(12.dp.toPx(), 4.dp.toPx()),
                            cornerRadius = CornerRadius(2.dp.toPx()),
                        )
                    }
                }
            }
            ExpressiveArtKind.AI_CURATOR -> {
                drawSparkle(Offset(w * 0.28f, h * 0.36f), 8.dp.toPx(), pal.artMid)
                drawSparkle(Offset(w * 0.46f, h * 0.22f), 5.dp.toPx(), pal.artDeep.copy(alpha = 0.6f))
                drawSparkle(Offset(w * 0.84f, h * 0.72f), 4.5.dp.toPx(), pal.artDeep.copy(alpha = 0.65f))
                // Dual vinyl discs
                drawCircle(pal.artDeep.copy(alpha = 0.85f), radius = h * 0.26f, center = Offset(w * 0.64f, h * 0.56f))
                drawCircle(pal.card, radius = h * 0.08f, center = Offset(w * 0.64f, h * 0.56f))
                drawCircle(pal.artMid.copy(alpha = 0.85f), radius = h * 0.18f, center = Offset(w * 0.80f, h * 0.26f))
                drawCircle(pal.card, radius = h * 0.055f, center = Offset(w * 0.80f, h * 0.26f))
            }
            ExpressiveArtKind.INTEGRATIONS -> {
                val c1 = Offset(w * 0.52f, h * 0.44f)
                val c2 = Offset(w * 0.26f, h * 0.24f)
                val c3 = Offset(w * 0.78f, h * 0.26f)
                val c4 = Offset(w * 0.32f, h * 0.74f)
                val c5 = Offset(w * 0.68f, h * 0.70f)
                listOf(c2, c3, c4, c5).forEach {
                    drawLine(pal.artMid.copy(alpha = 0.65f), c1, it, strokeWidth = 2.dp.toPx())
                }
                drawCircle(pal.artLight, radius = h * 0.24f, center = c1)
                drawCircle(pal.artDeep, radius = h * 0.24f, center = c1, style = Stroke(2.dp.toPx()))
                drawCircle(pal.artDeep.copy(alpha = 0.75f), radius = h * 0.09f, center = Offset(c1.x, c1.y - h * 0.05f))
                listOf(c2, c3, c4, c5).forEach {
                    drawCircle(pal.artMid.copy(alpha = 0.8f), radius = h * 0.13f, center = it)
                    drawCircle(pal.card, radius = h * 0.045f, center = Offset(it.x, it.y - h * 0.02f))
                }
            }
            ExpressiveArtKind.DEBRID_CLOUD -> {
                drawLine(pal.artMid.copy(alpha = 0.45f), Offset(0f, h * 0.56f), Offset(w, h * 0.56f), strokeWidth = 1.6.dp.toPx())
                drawLine(pal.artMid.copy(alpha = 0.32f), Offset(w * 0.08f, h * 0.72f), Offset(w * 0.92f, h * 0.72f), strokeWidth = 1.4.dp.toPx())
                drawCircle(pal.artLight, radius = h * 0.28f, center = Offset(w * 0.46f, h * 0.48f))
                drawCircle(pal.artMid.copy(alpha = 0.8f), radius = h * 0.32f, center = Offset(w * 0.62f, h * 0.44f))
                drawCircle(pal.artLight, radius = h * 0.22f, center = Offset(w * 0.78f, h * 0.54f))
                drawRoundRect(
                    color = pal.artMid.copy(alpha = 0.82f),
                    topLeft = Offset(w * 0.34f, h * 0.50f),
                    size = Size(w * 0.50f, h * 0.26f),
                    cornerRadius = CornerRadius(h * 0.13f),
                )
            }
            ExpressiveArtKind.EXTENSIONS -> {
                drawRoundRect(pal.artLight, Offset(w * 0.28f, h * 0.16f), Size(w * 0.28f, h * 0.42f), CornerRadius(8.dp.toPx()))
                drawRoundRect(pal.artDeep.copy(alpha = 0.65f), Offset(w * 0.28f, h * 0.16f), Size(w * 0.28f, h * 0.42f), CornerRadius(8.dp.toPx()), style = Stroke(1.6.dp.toPx()))
                drawRoundRect(pal.artMid.copy(alpha = 0.82f), Offset(w * 0.54f, h * 0.38f), Size(w * 0.28f, h * 0.44f), CornerRadius(8.dp.toPx()))
                drawCircle(pal.artMid.copy(alpha = 0.9f), radius = h * 0.10f, center = Offset(w * 0.56f, h * 0.52f))
                drawSparkle(Offset(w * 0.22f, h * 0.70f), 5.dp.toPx(), pal.artDeep.copy(alpha = 0.55f))
            }
            ExpressiveArtKind.CATALOG_GRID -> {
                val cols = 4
                val tileW = (w - 18.dp.toPx()) / cols
                val tileH = h * 0.36f
                for (r in 0..1) {
                    for (c in 0 until cols) {
                        val shade = when ((r + c) % 3) {
                            0 -> pal.artDeep.copy(alpha = 0.72f)
                            1 -> pal.artMid.copy(alpha = 0.68f)
                            else -> pal.artLight
                        }
                        drawRoundRect(
                            color = shade,
                            topLeft = Offset(c * (tileW + 5.dp.toPx()), h * 0.08f + r * (tileH + 5.dp.toPx())),
                            size = Size(tileW, tileH),
                            cornerRadius = CornerRadius(5.dp.toPx()),
                        )
                    }
                }
            }
            ExpressiveArtKind.DOWNLOADS -> {
                val arrow = Path().apply {
                    moveTo(w * 0.28f, h * 0.08f)
                    cubicTo(w * 0.42f, h * 0.24f, w * 0.48f, h * 0.38f, w * 0.48f, h * 0.64f)
                    lineTo(w * 0.38f, h * 0.54f)
                    lineTo(w * 0.52f, h * 0.78f)
                    lineTo(w * 0.66f, h * 0.54f)
                    lineTo(w * 0.56f, h * 0.64f)
                    cubicTo(w * 0.56f, h * 0.34f, w * 0.50f, h * 0.16f, w * 0.38f, h * 0.02f)
                    close()
                }
                drawPath(arrow, pal.artMid.copy(alpha = 0.85f))
                drawRoundRect(pal.artDeep.copy(alpha = 0.75f), Offset(w * 0.28f, h * 0.82f), Size(w * 0.52f, h * 0.12f), CornerRadius(6.dp.toPx()))
            }
            ExpressiveArtKind.NET_SHIELD -> {
                val cx = w * 0.66f
                val cy = h * 0.50f
                drawCircle(pal.artLight.copy(alpha = 0.7f), radius = h * 0.44f, center = Offset(cx, cy), style = Stroke(1.5.dp.toPx()))
                drawCircle(pal.artMid.copy(alpha = 0.5f), radius = h * 0.34f, center = Offset(cx, cy), style = Stroke(1.5.dp.toPx()))
                val shield = Path().apply {
                    moveTo(cx, cy - h * 0.30f)
                    lineTo(cx + h * 0.24f, cy - h * 0.18f)
                    cubicTo(cx + h * 0.24f, cy + h * 0.10f, cx + h * 0.12f, cy + h * 0.26f, cx, cy + h * 0.34f)
                    cubicTo(cx - h * 0.12f, cy + h * 0.26f, cx - h * 0.24f, cy + h * 0.10f, cx - h * 0.24f, cy - h * 0.18f)
                    close()
                }
                drawPath(shield, pal.artMid.copy(alpha = 0.88f))
                drawPath(shield, pal.artDeep.copy(alpha = 0.85f), style = Stroke(2.dp.toPx()))
            }
        }
    }
}

private fun DrawScope.drawSparkle(center: Offset, r: Float, color: Color) {
    val p = Path().apply {
        moveTo(center.x, center.y - r)
        quadraticBezierTo(center.x, center.y, center.x + r, center.y)
        quadraticBezierTo(center.x, center.y, center.x, center.y + r)
        quadraticBezierTo(center.x, center.y, center.x - r, center.y)
        quadraticBezierTo(center.x, center.y, center.x, center.y - r)
        close()
    }
    drawPath(p, color)
}
