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
            background = Color(0xFFF6F5FA),
            surface = lerp(Color.White, accent, 0.025f),
            surfaceVariant = lerp(Color(0xFFEFEEF5), accent, 0.065f),
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = lerp(Color(0xFFFAFAFC), accent, 0.02f),
            surfaceContainer = lerp(Color(0xFFF3F2F8), accent, 0.035f),
            surfaceContainerHigh = lerp(Color(0xFFECEBF3), accent, 0.055f),
            surfaceContainerHighest = lerp(Color(0xFFE4E3EE), accent, 0.075f),
            outlineVariant = lerp(Color(0xFFD8D6E4), accent, 0.12f),
            primaryContainer = lerp(Color(0xFFEDECF6), accent, 0.14f),
        )
        mode == HikariThemeMode.AMOLED -> base.copy(
            background = AmoledBg,
            surface = Color(0xFF07080C),
            surfaceVariant = lerp(Color(0xFF11131B), accent, 0.05f),
            surfaceContainerLowest = AmoledBg,
            surfaceContainerLow = Color(0xFF050609),
            surfaceContainer = lerp(Color(0xFF0A0B10), accent, 0.03f),
            surfaceContainerHigh = lerp(Color(0xFF10121A), accent, 0.05f),
            surfaceContainerHighest = lerp(Color(0xFF171A24), accent, 0.07f),
            outlineVariant = lerp(Color(0xFF1D202C), accent, 0.14f),
            primaryContainer = lerp(Color(0xFF10121A), accent, 0.18f),
            scrim = Color.Black,
        )
        mode == HikariThemeMode.GLASS || base.background.alpha < 0.99f -> base.copy(
            background = Color.Transparent,
            surface = lerp(Color(0xBA11162B), accent, 0.07f),
            surfaceVariant = lerp(Color(0xAE19213E), accent, 0.10f),
            surfaceContainerLowest = Color(0x700B1020),
            surfaceContainerLow = lerp(Color(0x9810162B), accent, 0.05f),
            surfaceContainer = lerp(Color(0xBA141B34), accent, 0.07f),
            surfaceContainerHigh = lerp(Color(0xD21B2342), accent, 0.09f),
            surfaceContainerHighest = lerp(Color(0xE6222C4F), accent, 0.11f),
            outlineVariant = Color.White.copy(alpha = 0.18f),
            primaryContainer = lerp(Color(0xCC1B2444), accent, 0.22f),
        )
        else -> base.copy(
            background = Color(0xFF06070C),
            surface = lerp(Color(0xFF0D0F17), accent, 0.04f),
            surfaceVariant = lerp(Color(0xFF161925), accent, 0.07f),
            surfaceContainerLowest = Color(0xFF040509),
            surfaceContainerLow = lerp(Color(0xFF0A0C13), accent, 0.025f),
            surfaceContainer = lerp(Color(0xFF10131C), accent, 0.045f),
            surfaceContainerHigh = lerp(Color(0xFF171B27), accent, 0.065f),
            surfaceContainerHighest = lerp(Color(0xFF1F2433), accent, 0.085f),
            outlineVariant = lerp(Color(0xFF282D3E), accent, 0.12f),
            primaryContainer = lerp(Color(0xFF171A26), accent, 0.18f),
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
fun PremiumBackdrop(
    accent: Color,
    secondary: Color,
    dark: Boolean,
    strengthScale: Float = 1f,
) {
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
    val strength = (if (dark) 1f else 0.55f) * strengthScale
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
                            colors = listOf(color.copy(alpha = (alpha * strength).coerceIn(0f, 0.65f)), Color.Transparent),
                            center = Offset(cx, cy),
                            radius = radius,
                        )
                    )
                }
                pool(accent, w * (0.15f + 0.55f * a), h * (0.04f + 0.14f * b), r * 0.62f, 0.28f)
                pool(secondary, w * (0.95f - 0.50f * b), h * (0.38f + 0.18f * c), r * 0.55f, 0.16f)
                pool(accent, w * (0.20f + 0.40f * c), h * (0.92f - 0.16f * a), r * 0.60f, 0.15f)
            }
    )
}
