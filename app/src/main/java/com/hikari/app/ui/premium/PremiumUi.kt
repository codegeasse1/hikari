package com.hikari.app.ui.premium

import android.content.Context
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hikari.app.ui.theme.AmoledBg
import com.hikari.app.ui.theme.HikariThemeMode
import kotlinx.coroutines.launch

/**
 * Premium UI — Settings → Appearance & Theme → "Premium UI".
 *
 * One switch that re-skins the WHOLE app at the root instead of editing every
 * screen one by one, so nothing can be missed and every existing option keeps
 * working:
 *
 *  - colours  : deeper canvas, accent-tinted surfaces ([premiumScheme])
 *  - shapes   : larger, softer corners on every Card / Button / Dialog / Sheet ([PremiumShapes])
 *  - type     : tighter, heavier headings ([premiumTypography])
 *  - touch    : every click in the app gets a spring "press" + soft glow ([PremiumIndication])
 *  - backdrop : slow animated aurora behind every page ([PremiumBackdrop])
 *  - motion   : depth transitions between pages, fade-through between tabs
 *               (PremiumNavMotion), floating taskbar (PremiumBottomBar),
 *               springy scroll reveal on every poster/card
 *
 * The choice is kept in SharedPreferences (same file as the scroll-reveal
 * switch) so it is known before the first frame — no flash of the old look.
 */
object PremiumUi {
    private const val PREFS = "hikari_ui"
    private const val KEY = "premium_ui"

    private var loaded = false

    /** Snapshot state: flipping it recomposes the whole theme immediately. */
    var enabled by mutableStateOf(false)
        private set

    fun ensureLoaded(ctx: Context) {
        if (loaded) return
        loaded = true
        enabled = runCatching {
            ctx.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getBoolean(KEY, false)
        }.getOrDefault(false)
    }

    fun setEnabled(ctx: Context, value: Boolean) {
        ensureLoaded(ctx)
        enabled = value
        runCatching {
            ctx.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putBoolean(KEY, value).apply()
        }
    }
}

/** True while the Premium look is active (never on a television). */
val LocalPremiumUi = compositionLocalOf { false }

@Composable
fun isPremiumUi(): Boolean = LocalPremiumUi.current

/** Shared easing / spring vocabulary so every animation feels like one system. */
object PremiumMotion {
    /** Fast out, long soft landing — used for entrances. */
    val EaseOut = CubicBezierEasing(0.16f, 1f, 0.30f, 1f)
    /** Symmetric, calm — used for fades and cross-fades. */
    val EaseInOut = CubicBezierEasing(0.65f, 0f, 0.35f, 1f)
    /** Editorial decelerate — silky for drawers, modals, and sheets. */
    val ModalOut = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

    const val ENTER_MS = 460
    const val EXIT_MS = 300
    const val FADE_MS = 240
    const val MODAL_IN_MS = 320
    const val MODAL_OUT_MS = 220

    fun <T> bounce() = spring<T>(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow)
    fun <T> snappy() = spring<T>(dampingRatio = 0.80f, stiffness = Spring.StiffnessMedium)
    fun <T> gentle() = spring<T>(dampingRatio = 0.88f, stiffness = Spring.StiffnessLow)
    fun <T> spatial() = spring<T>(dampingRatio = 0.72f, stiffness = 360f)
}

// ───────────────────────── Shapes ─────────────────────────

val PremiumShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp),
)

/** Corner radius for [com.hikari.app.ui.components.GlassCard] in premium. */
val PremiumCardRadius = 18.dp

// ───────────────────────── Colours ─────────────────────────

/**
 * Re-tones the chosen theme's scheme for the premium look while strictly
 * respecting the user's selected theme mode:
 * - AMOLED keeps true #000000 black pixels off and deep obsidian elevated cards
 * - GLASS keeps a translucent canvas so the animated aurora shines through
 * - DARK deepens to midnight ink with subtle accent warmth
 * - LIGHT refines to crisp alabaster porcelain
 */
fun premiumScheme(
    base: ColorScheme,
    accent: Color,
    mode: HikariThemeMode = HikariThemeMode.DARK,
): ColorScheme {
    val light = mode == HikariThemeMode.LIGHT || base.onBackground.luminance() < 0.5f
    return when {
        light -> base.copy(
            background = Color(0xFFF3EFE7),
            surface = lerp(Color(0xFFFBF8F2), accent, 0.035f),
            surfaceVariant = lerp(Color(0xFFE9E2D5), accent, 0.08f),
            surfaceContainerLowest = Color(0xFFFFFCF6),
            surfaceContainerLow = lerp(Color(0xFFF7F3EA), accent, 0.03f),
            surfaceContainer = lerp(Color(0xFFEFEAE0), accent, 0.05f),
            surfaceContainerHigh = lerp(Color(0xFFE6DFD2), accent, 0.07f),
            surfaceContainerHighest = lerp(Color(0xFFDCD3C3), accent, 0.09f),
            outlineVariant = lerp(Color(0xFFCFC5B3), accent, 0.14f),
            primaryContainer = lerp(Color(0xFFE7DED0), accent, 0.16f),
        )
        mode == HikariThemeMode.AMOLED -> base.copy(
            background = AmoledBg,
            surface = Color(0xFF0A0907),
            surfaceVariant = lerp(Color(0xFF16130F), accent, 0.06f),
            surfaceContainerLowest = AmoledBg,
            surfaceContainerLow = Color(0xFF080705),
            surfaceContainer = lerp(Color(0xFF0F0D0A), accent, 0.04f),
            surfaceContainerHigh = lerp(Color(0xFF191510), accent, 0.06f),
            surfaceContainerHighest = lerp(Color(0xFF221C15), accent, 0.08f),
            outlineVariant = lerp(Color(0xFF2C251C), accent, 0.16f),
            primaryContainer = lerp(Color(0xFF191510), accent, 0.20f),
            scrim = Color.Black,
        )
        mode == HikariThemeMode.GLASS || base.background.alpha < 0.99f -> base.copy(
            background = Color.Transparent,
            surface = Color(0xD90B0A08),
            surfaceVariant = Color(0xCC16130F),
            surfaceContainerLowest = Color(0xA6080705),
            surfaceContainerLow = Color(0xC20D0B08),
            surfaceContainer = Color(0xD6110E0A),
            surfaceContainerHigh = Color(0xEA191510),
            surfaceContainerHighest = Color(0xF2221C15),
            outlineVariant = Color(0x33E8D9C0),
            primaryContainer = lerp(Color(0xD917130E), accent, 0.20f),
        )
        else -> base.copy(
            background = Color(0xFF0B0A08),
            surface = lerp(Color(0xFF12100C), accent, 0.05f),
            surfaceVariant = lerp(Color(0xFF1B1712), accent, 0.08f),
            surfaceContainerLowest = Color(0xFF070604),
            surfaceContainerLow = lerp(Color(0xFF0E0C09), accent, 0.03f),
            surfaceContainer = lerp(Color(0xFF14110D), accent, 0.05f),
            surfaceContainerHigh = lerp(Color(0xFF1E1913), accent, 0.07f),
            surfaceContainerHighest = lerp(Color(0xFF282119), accent, 0.09f),
            outlineVariant = lerp(Color(0xFF332B21), accent, 0.14f),
            primaryContainer = lerp(Color(0xFF1D1812), accent, 0.20f),
        )
    }
}

// ───────────────────────── Typography ─────────────────────────

/** Same families as the stock scale, with a more editorial weight/tracking. */
fun premiumTypography(base: Typography): Typography = base.copy(
    displayLarge = base.displayLarge.copy(fontWeight = FontWeight.Black, letterSpacing = (-2.0).sp),
    displayMedium = base.displayMedium.copy(fontWeight = FontWeight.Black, letterSpacing = (-1.6).sp),
    displaySmall = base.displaySmall.copy(fontWeight = FontWeight.Black, letterSpacing = (-1.2).sp),
    headlineLarge = base.headlineLarge.copy(fontWeight = FontWeight.Black, letterSpacing = (-1.0).sp),
    headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.7).sp),
    headlineSmall = base.headlineSmall.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.5).sp),
    titleLarge = base.titleLarge.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.4).sp),
    titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold, letterSpacing = (-0.15).sp),
    titleSmall = base.titleSmall.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.1.sp),
    labelLarge = base.labelLarge.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.7.sp),
    labelMedium = base.labelMedium.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.6.sp),
    labelSmall = base.labelSmall.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.7.sp),
)

// ───────────────────────── Press feedback ─────────────────────────

/**
 * Replaces the stock ripple for the whole app while premium is on: the pressed
 * element springs down a few percent and picks up a soft light wash, then
 * springs back with a little overshoot on release. Draw-phase only — pressing
 * never recomposes anything.
 */
object PremiumIndication : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode =
        PremiumIndicationNode(interactionSource)

    override fun hashCode(): Int = -7391
    override fun equals(other: Any?): Boolean = other === this
}

private class PremiumIndicationNode(
    private val interactionSource: InteractionSource,
) : Modifier.Node(), DrawModifierNode {

    private val scale = Animatable(1f)
    private val wash = Animatable(0f)

    override fun onAttach() {
        coroutineScope.launch {
            interactionSource.interactions.collect { interaction ->
                when (interaction) {
                    is PressInteraction.Press -> {
                        launch { scale.animateTo(0.965f, tween(110, easing = PremiumMotion.EaseOut)) }
                        launch { wash.animateTo(1f, tween(110)) }
                    }
                    is PressInteraction.Release, is PressInteraction.Cancel -> {
                        launch {
                            scale.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium))
                        }
                        launch { wash.animateTo(0f, tween(320)) }
                    }
                    else -> Unit
                }
            }
        }
    }

    override fun ContentDrawScope.draw() {
        val s = scale.value
        if (s == 1f && wash.value == 0f) {
            drawContent()
            return
        }
        withTransform({ scale(s, s, pivot = center) }) {
            this@draw.drawContent()
            val a = wash.value * 0.10f
            if (a > 0.002f) {
                drawRect(Color.White.copy(alpha = a))
            }
        }
    }
}

// ───────────────────────── Backdrop ─────────────────────────

/**
 * The page behind every screen: a slow aurora — three accent-tinted light
 * pools drifting on long, offset loops. Drawn in the draw phase from one
 * infinite transition, so it costs a few gradient fills per frame and never
 * recomposes the pages above it.
 */
@Composable
fun PremiumBackdrop(
    accent: Color,
    secondary: Color,
    dark: Boolean,
    strengthScale: Float = 1f,
) {
    val t = rememberInfiniteTransition(label = "premium-ember")
    val a by t.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(26000, easing = LinearEasing), RepeatMode.Reverse),
        label = "ember-a",
    )
    val b by t.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(34000, easing = LinearEasing), RepeatMode.Reverse),
        label = "ember-b",
    )
    val strength = (if (dark) 1f else 0.45f) * strengthScale
    Box(
        Modifier
            .fillMaxSize()
            .drawBehind {
                val w = size.width
                val h = size.height
                val r = maxOf(w, h)
                // Technical grid: the app sits on a measured surface, not a blur.
                val step = r / 34f
                val line = if (dark) Color.White.copy(alpha = 0.028f * strength)
                else Color.Black.copy(alpha = 0.035f * strength)
                var x = 0f
                while (x <= w) {
                    drawRect(line, topLeft = Offset(x, 0f), size = androidx.compose.ui.geometry.Size(1f, h))
                    x += step
                }
                var y = 0f
                while (y <= h) {
                    drawRect(line, topLeft = Offset(0f, y), size = androidx.compose.ui.geometry.Size(w, 1f))
                    y += step
                }
                fun pool(color: Color, cx: Float, cy: Float, radius: Float, alpha: Float) {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(color.copy(alpha = (alpha * strength).coerceIn(0f, 0.55f)), Color.Transparent),
                            center = Offset(cx, cy),
                            radius = radius,
                        )
                    )
                }
                pool(lerp(accent, Color(0xFFFF6A3D), 0.35f), w * (0.14f + 0.20f * a), h * (0.02f + 0.10f * b), r * 0.46f, 0.14f)
                pool(secondary, w * (0.92f - 0.18f * b), h * (0.52f + 0.12f * a), r * 0.40f, 0.09f)
            }
    )
}
