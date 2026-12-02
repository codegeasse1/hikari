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

    const val ENTER_MS = 460
    const val EXIT_MS = 300
    const val FADE_MS = 240

    fun <T> bounce() = spring<T>(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow)
    fun <T> snappy() = spring<T>(dampingRatio = 0.80f, stiffness = Spring.StiffnessMedium)
}

// ───────────────────────── Shapes ─────────────────────────

val PremiumShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp),
)

/** Corner radius for [com.hikari.app.ui.components.GlassCard] in premium. */
val PremiumCardRadius = 28.dp

// ───────────────────────── Colours ─────────────────────────

/**
 * Re-tones the chosen theme's scheme for the premium look. The theme the user
 * picked (Dark / Glass / AMOLED / Light) and the accent stay in charge — this
 * only deepens the canvas and washes a little accent into the surfaces, which
 * is what gives the "lit from within" feel.
 */
fun premiumScheme(base: ColorScheme, accent: Color): ColorScheme {
    val light = base.onBackground.luminance() < 0.5f
    val seeThrough = base.background.alpha < 0.99f // Glass theme / custom picture
    return if (light) {
        base.copy(
            surface = lerp(Color.White, accent, 0.03f),
            surfaceVariant = lerp(Color(0xFFF1F0F5), accent, 0.07f),
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = lerp(Color(0xFFFAFAFC), accent, 0.025f),
            surfaceContainer = lerp(Color(0xFFF4F3F8), accent, 0.04f),
            surfaceContainerHigh = lerp(Color(0xFFEEEDF4), accent, 0.06f),
            surfaceContainerHighest = lerp(Color(0xFFE7E6EF), accent, 0.08f),
            outlineVariant = lerp(Color(0xFFD9D8E2), accent, 0.10f),
        )
    } else {
        val canvas = if (seeThrough) base.background else Color(0xFF05060B)
        base.copy(
            background = canvas,
            surface = if (seeThrough) base.surface else lerp(Color(0xFF0C0E16), accent, 0.04f),
            surfaceVariant = if (seeThrough) base.surfaceVariant else lerp(Color(0xFF171A25), accent, 0.07f),
            surfaceContainerLowest = Color(0xFF030409),
            surfaceContainerLow = lerp(Color(0xFF090B12), accent, 0.025f),
            surfaceContainer = lerp(Color(0xFF0F1119), accent, 0.04f),
            surfaceContainerHigh = lerp(Color(0xFF161925), accent, 0.06f),
            surfaceContainerHighest = lerp(Color(0xFF1E2230), accent, 0.08f),
            outlineVariant = lerp(Color(0xFF2A2E3F), accent, 0.12f),
            primaryContainer = lerp(Color(0xFF171A25), accent, 0.16f),
        )
    }
}

// ───────────────────────── Typography ─────────────────────────

/** Same families as the stock scale, with a more editorial weight/tracking. */
fun premiumTypography(base: Typography): Typography = base.copy(
    displayLarge = base.displayLarge.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = (-1.4).sp),
    displayMedium = base.displayMedium.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = (-1.1).sp),
    displaySmall = base.displaySmall.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.8).sp),
    headlineLarge = base.headlineLarge.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.8).sp),
    headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.5).sp),
    headlineSmall = base.headlineSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.4).sp),
    titleLarge = base.titleLarge.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.3).sp),
    titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold, letterSpacing = (-0.1).sp),
    titleSmall = base.titleSmall.copy(fontWeight = FontWeight.SemiBold),
    labelLarge = base.labelLarge.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.1.sp),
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
fun PremiumBackdrop(accent: Color, secondary: Color, dark: Boolean) {
    val t = rememberInfiniteTransition(label = "premium-aurora")
    val a by t.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(23000, easing = LinearEasing), RepeatMode.Reverse),
        label = "aurora-a",
    )
    val b by t.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(31000, easing = LinearEasing), RepeatMode.Reverse),
        label = "aurora-b",
    )
    val c by t.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(37000, easing = LinearEasing), RepeatMode.Reverse),
        label = "aurora-c",
    )
    val strength = if (dark) 1f else 0.55f
    Box(
        Modifier
            .fillMaxSize()
            .drawBehind {
                val w = size.width
                val h = size.height
                val r = maxOf(w, h)
                fun pool(color: Color, cx: Float, cy: Float, radius: Float, alpha: Float) {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(color.copy(alpha = alpha * strength), Color.Transparent),
                            center = Offset(cx, cy),
                            radius = radius,
                        )
                    )
                }
                pool(accent, w * (0.15f + 0.55f * a), h * (0.04f + 0.14f * b), r * 0.62f, 0.26f)
                pool(secondary, w * (0.95f - 0.50f * b), h * (0.38f + 0.18f * c), r * 0.55f, 0.15f)
                pool(accent, w * (0.20f + 0.40f * c), h * (0.92f - 0.16f * a), r * 0.60f, 0.14f)
            }
    )
}
