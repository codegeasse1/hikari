package com.hikari.app.player

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.systemGestures
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.toSize
import com.hikari.app.ui.AccentStore
import com.hikari.app.ui.theme.inkOn
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

/** One selectable row in the Testing panel. [key] goes back to the
 *  activity, which knows what every key means. */
data class TOption(
    val label: String,
    val sub: String?,
    val badge: String?,
    val selected: Boolean,
    val key: Int,
)

data class TServer(
    val name: String,
    val detail: String?,
    val quality: String?,
    val selected: Boolean,
    val index: Int,
)

data class TEpisode(
    val id: String,
    val number: Int,
    val season: Int,
    val title: String,
    val image: String?,
    val subtitle: String?,
    val current: Boolean,
    val index: Int,
)

enum class TTab { EPISODES, SOURCES, QUALITY, AUDIO, SUBTITLES, SPEED, MORE }

data class TSubStyle(
    val sizePct: Int,
    val colorArgb: Int,
    val bold: Boolean,
)

/** Everything the Testing overlay shows. Built fresh by the activity, so the
 *  overlay itself holds no player state — only which tab is open. */
data class TState(
    val title: String,
    val serverLine: String,
    val badge: String?,
    val posMs: Long,
    val durMs: Long,
    val endsAt: String,
    val playing: Boolean,
    val buffering: Boolean = false,
    val locked: Boolean,
    val captionsOn: Boolean,
    val servers: List<TServer>,
    val qualities: List<TOption>,
    val audioCurrent: TOption?,
    val audioTracks: List<TOption>,
    val audioOthers: List<TOption>,
    val soundRows: List<TOption>,
    val subOff: TOption,
    val subAuto: TOption,
    val subTracks: List<TOption>,
    val subStyle: TSubStyle,
    val subBgArgb: Int,
    val subEdge: Int,
    val subItalic: Boolean,
    val subGenActive: Boolean,
    val hasUserSubs: Boolean,
    val autoSitesOn: Boolean,
    val subPosPct: Int,
    val subOffsetMs: Long = 0L,
    val captionSummary: String,
    val speeds: List<TOption>,
    val aspects: List<TOption>,
    val zoomPct: Int,
    val enhance: List<TOption>,
    val statsOn: Boolean,
    val bufferedMs: Long = 0L,
    val scrubTargetMs: Long? = null,
    val scrubDeltaMs: Long = 0L,
    val flashSeekTargetMs: Long? = null,
    val flashSeekDeltaMs: Long = 0L,
    val flashSeekSeq: Int = 0,
    val isSeries: Boolean = false,
    val hasPrevEpisode: Boolean = false,
    val hasNextEpisode: Boolean = false,
    val episodes: List<TEpisode> = emptyList(),
)

/** Every action the Testing overlay can take, wired by the activity to the
 *  same functions the classic sheets call. */
class TActions(
    val back: () -> Unit,
    val collapse: () -> Unit,
    val toggleLock: () -> Unit,
    val togglePlay: () -> Unit,
    val back10: () -> Unit,
    val fwd10: () -> Unit,
    val toggleControls: () -> Unit,
    val seekTo: (Long) -> Unit,
    val selectServer: (Int) -> Unit,
    val selectQuality: (Int) -> Unit,
    val selectAudio: (Int) -> Unit,
    val toggleSound: (Int) -> Unit,
    val subOff: () -> Unit,
    val subAuto: () -> Unit,
    val selectSub: (Int) -> Unit,
    val openSubSearch: () -> Unit,
    val openSubTranslate: () -> Unit,
    val openSubAdd: () -> Unit,
    val openSubStyle: () -> Unit,
    val genSub: () -> Unit,
    val removeSubs: () -> Unit,
    val toggleAutoSites: () -> Unit,
    val subSyncMinus: () -> Unit,
    val subSyncPlus: () -> Unit,
    val subSyncReset: () -> Unit,
    val subSizeMinus: () -> Unit,
    val subSizePlus: () -> Unit,
    val subPosMinus: () -> Unit,
    val subPosPlus: () -> Unit,
    val subColor: (Int) -> Unit,
    val subBold: () -> Unit,
    val subItalicToggle: () -> Unit,
    val subBgCycle: () -> Unit,
    val subEdgeCycle: () -> Unit,
    val selectSpeed: (Int) -> Unit,
    val selectAspect: (Int) -> Unit,
    val zoomMinus: () -> Unit,
    val zoomPlus: () -> Unit,
    val selectEnhance: (Int) -> Unit,
    val pip: () -> Unit,
    val rotate: () -> Unit,
    val toggleCaptions: () -> Unit,
    val toggleStats: () -> Unit,
    val openDecoder: () -> Unit,
    val registerRefresher: ((() -> Unit)?) -> Unit = {},
    val onScrubPreview: (Long?) -> Unit = {},
    val prevEpisode: () -> Unit = {},
    val nextEpisode: () -> Unit = {},
    val selectEpisode: (Int) -> Unit = {},
    val loadEpisodes: () -> Unit = {},
    val onPinchZoom: (Float) -> Unit = {},
    val onPinchActive: (Boolean) -> Unit = {},
    val onSheetOpenChanged: (Boolean) -> Unit = {},
)

private val TSheetBg: Color
    get() = if (com.hikari.app.ui.theme.ExpressiveRuntimePalette.active)
        Color(com.hikari.app.ui.theme.ExpressiveRuntimePalette.withAlpha(com.hikari.app.ui.theme.ExpressiveRuntimePalette.cinemaSurfaceLow(), 0.96f))
    else Color(0xF5101219)
private val TRowBg: Color
    get() = if (com.hikari.app.ui.theme.ExpressiveRuntimePalette.active)
        Color(com.hikari.app.ui.theme.ExpressiveRuntimePalette.cinemaSurfaceMid())
    else Color(0xFF191B24)
private val TRowBorder: Color
    get() = if (com.hikari.app.ui.theme.ExpressiveRuntimePalette.active)
        Color(com.hikari.app.ui.theme.ExpressiveRuntimePalette.cinemaOutline())
    else Color(0x12FFFFFF)
private val TMuted: Color
    get() = if (com.hikari.app.ui.theme.ExpressiveRuntimePalette.active)
        Color(com.hikari.app.ui.theme.ExpressiveRuntimePalette.cinemaOnSurfaceVariant())
    else Color(0xFF9EA5B8)
private val TPillBg: Color
    get() = if (com.hikari.app.ui.theme.ExpressiveRuntimePalette.active)
        Color(com.hikari.app.ui.theme.ExpressiveRuntimePalette.withAlpha(com.hikari.app.ui.theme.ExpressiveRuntimePalette.cinemaSurfaceLow(), 0.88f))
    else Color(0xD811131B)
private val TCardBorder: Color
    get() = if (com.hikari.app.ui.theme.ExpressiveRuntimePalette.active)
        Color(com.hikari.app.ui.theme.ExpressiveRuntimePalette.cinemaOutline())
    else Color(0x1FFFFFFF)
private val TCircleBg: Color
    get() = if (com.hikari.app.ui.theme.ExpressiveRuntimePalette.active)
        Color(com.hikari.app.ui.theme.ExpressiveRuntimePalette.withAlpha(com.hikari.app.ui.theme.ExpressiveRuntimePalette.cinemaSurfaceLow(), 0.72f))
    else Color(0xA6101118)
private val TCircleDimBg: Color
    get() = if (com.hikari.app.ui.theme.ExpressiveRuntimePalette.active)
        Color(com.hikari.app.ui.theme.ExpressiveRuntimePalette.withAlpha(com.hikari.app.ui.theme.ExpressiveRuntimePalette.cinemaSurfaceLow(), 0.36f))
    else Color(0x4D101118)
private val TShadow = Shadow(color = Color(0xCC000000), offset = Offset(0f, 2f), blurRadius = 6f)

private const val RAIL_PREFS = "hikari_rail"
private fun loadRailRight(ctx: Context): Boolean =
    runCatching {
        ctx.getSharedPreferences(RAIL_PREFS, Context.MODE_PRIVATE).getBoolean("right", true)
    }.getOrDefault(true)

private fun loadRailFrac(ctx: Context): Float =
    runCatching {
        ctx.getSharedPreferences(RAIL_PREFS, Context.MODE_PRIVATE).getFloat("y", 0.5f)
    }.getOrDefault(0.5f).coerceIn(0f, 1f)

private fun saveRail(ctx: Context, right: Boolean, frac: Float) {
    runCatching {
        ctx.getSharedPreferences(RAIL_PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean("right", right).putFloat("y", frac.coerceIn(0f, 1f)).apply()
    }
}

@Composable
private fun tAccent(): Color {
    val fallback = AccentStore.player(LocalContext.current).mid
    val studioHex = runCatching { com.hikari.app.customization.HikariCustomStore.current().playerCustomAccentHex }.getOrNull()
    if (!studioHex.isNullOrBlank() && studioHex != "#00B4DB") {
        return com.hikari.app.customization.HikariCustomStore.parseHexColor(studioHex, fallback)
    }
    return if (com.hikari.app.ui.theme.ExpressiveRuntimePalette.active) {
        Color(com.hikari.app.ui.theme.ExpressiveRuntimePalette.cinemaPrimary())
    } else fallback
}

@Composable
private fun tOnAccent(): Color = inkOn(tAccent())

@Composable
private fun tSelBg(): Color = tAccent().copy(alpha = 0.22f)

private fun endsAtFor(posMs: Long, durMs: Long): String {
    if (durMs <= 0L) return "--:--"
    val remainMs = (durMs - posMs).coerceAtLeast(0L)
    return runCatching {
        SimpleDateFormat("h:mm a", Locale.getDefault())
            .format(Date(System.currentTimeMillis() + remainMs))
    }.getOrDefault("--:--")
}

/**
 * Flagship Hikari Player overlay: crisp ambient scrims, unified glass seek
 * feedback capsule (zero play-button collision), bespoke 60fps seek bar synced
 * with horizontal screen-slide gestures, draggable side tool rail, and opaque
 * obsidian drawer panels with hairline borders.
 */
@Composable
fun TestingPlayerOverlay(get: () -> TState, act: TActions) {
    var tick by remember { mutableIntStateOf(0) }
    DisposableEffect(act) {
        act.registerRefresher { tick++ }
        onDispose { act.registerRefresher(null) }
    }
    val s = remember(tick) { get() }
    var tab by remember { mutableStateOf<TTab?>(null) }
    var subAppearance by remember { mutableStateOf(false) }
    // Keep PlayerActivity's controller timeout paused while ANY option sheet is
    // open so Subtitles/Audio/Sources never auto-hide and pop back up.
    LaunchedEffect(tab) {
        act.onSheetOpenChanged(tab != null)
    }
    DisposableEffect(Unit) {
        onDispose { act.onSheetOpenChanged(false) }
    }

    // Live interactive scrub state inside Compose (both timeline drag and
    // horizontal screen-drag while controls are visible).
    var barDragFrac by remember { mutableStateOf<Float?>(null) }
    var screenScrubBaseMs by remember { mutableStateOf(0L) }
    var screenScrubTargetMs by remember { mutableStateOf<Long?>(null) }
    var screenScrubAccumDx by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        while (true) {
            val interactive = tab != null || barDragFrac != null || screenScrubTargetMs != null
            delay(if (interactive) 250L else 600L)
            tick++
        }
    }

    // Short flash capsule for -10s / +10s double-tap / button seeks.
    var visibleFlashSeq by remember { mutableIntStateOf(0) }
    var showFlashSeek by remember { mutableStateOf(false) }
    LaunchedEffect(s.flashSeekSeq) {
        if (s.flashSeekSeq > 0 && s.flashSeekSeq != visibleFlashSeq) {
            visibleFlashSeq = s.flashSeekSeq
            showFlashSeek = true
            delay(650)
            showFlashSeek = false
        }
    }

    // Tool-rail dock: edge side + vertical fraction, remembered across plays.
    val railCtx = LocalContext.current
    var railRight by remember { mutableStateOf(loadRailRight(railCtx)) }
    var railFrac by remember { mutableFloatStateOf(loadRailFrac(railCtx)) }
    var railWpx by remember { mutableIntStateOf(0) }
    var railHpx by remember { mutableIntStateOf(0) }
    var railDragging by remember { mutableStateOf(false) }
    var railDx by remember { mutableFloatStateOf(0f) }
    var railDy by remember { mutableFloatStateOf(0f) }

    var headerRect by remember { mutableStateOf(Rect.Zero) }
    var centerRect by remember { mutableStateOf(Rect.Zero) }
    var seekRect by remember { mutableStateOf(Rect.Zero) }
    val railHaptic = LocalHapticFeedback.current

    BackHandler(enabled = tab != null) {
        if (subAppearance) subAppearance = false else tab = null
    }

    val barScrubMs = barDragFrac?.let { f ->
        if (s.durMs > 0L) (f * s.durMs).toLong().coerceIn(0L, s.durMs) else null
    }
    // Effective timeline position shown on seek bar & clocks: local drag wins,
    // then screen horizontal swipe, then Activity external scrub, then live player pos.
    val activeScrubMs = barScrubMs ?: screenScrubTargetMs ?: s.scrubTargetMs
    val shownPosMs = activeScrubMs ?: s.posMs
    val shownEndsAt = if (activeScrubMs != null && s.durMs > 0L) {
        endsAtFor(activeScrubMs, s.durMs)
    } else {
        s.endsAt
    }

    var rootWpx by remember { mutableIntStateOf(0) }
    var rootHpx by remember { mutableIntStateOf(0) }
    val ac = tAccent()
    val drawerOpen = tab != null
    val livePosMs by rememberUpdatedState(s.posMs)
    val liveDurMs by rememberUpdatedState(s.durMs)
    val liveLocked by rememberUpdatedState(s.locked)
    val gestureScope = rememberCoroutineScope()
    val viewConfig = LocalViewConfiguration.current
    val density = LocalDensity.current
    val hostView = LocalView.current
    val statusTopPx = WindowInsets.statusBars.getTop(density)
    val navBottomPx = WindowInsets.navigationBars.getBottom(density)
    val sysGestureLeftPx = WindowInsets.systemGestures.getLeft(density, androidx.compose.ui.unit.LayoutDirection.Ltr)
    val sysGestureRightPx = WindowInsets.systemGestures.getRight(density, androidx.compose.ui.unit.LayoutDirection.Ltr)
    val sysGestureTopPx = WindowInsets.systemGestures.getTop(density)
    val sysGestureBottomPx = WindowInsets.systemGestures.getBottom(density)
    val cutoutTopPx = WindowInsets.displayCutout.getTop(density)
    val cutoutBottomPx = WindowInsets.displayCutout.getBottom(density)
    val cutoutLeftPx = WindowInsets.displayCutout.getLeft(density, androidx.compose.ui.unit.LayoutDirection.Ltr)
    val cutoutRightPx = WindowInsets.displayCutout.getRight(density, androidx.compose.ui.unit.LayoutDirection.Ltr)
    val edgeTopPx = maxOf(maxOf(statusTopPx, sysGestureTopPx, cutoutTopPx) + with(density) { 16.dp.roundToPx() }, with(density) { 48.dp.roundToPx() })
    val edgeBottomPx = maxOf(maxOf(navBottomPx, sysGestureBottomPx, cutoutBottomPx) + with(density) { 12.dp.roundToPx() }, with(density) { 32.dp.roundToPx() })
    val edgeSidePx = with(density) { 24.dp.roundToPx() }
    val edgeLeftPx = maxOf(sysGestureLeftPx, cutoutLeftPx) + edgeSidePx
    val edgeRightPx = maxOf(sysGestureRightPx, cutoutRightPx) + edgeSidePx
    val liveEdgeTopPx by rememberUpdatedState(edgeTopPx)
    val liveEdgeBottomPx by rememberUpdatedState(edgeBottomPx)
    val liveEdgeLeftPx by rememberUpdatedState(edgeLeftPx)
    val liveEdgeRightPx by rememberUpdatedState(edgeRightPx)
    val doubleTapDistPx = with(density) { 48.dp.toPx() }
    var lastTapUpTimeMs by remember { mutableStateOf(0L) }
    var lastTapPos by remember { mutableStateOf(Offset.Zero) }
    var pendingSingleTapJob by remember { mutableStateOf<Job?>(null) }
    DisposableEffect(Unit) {
        onDispose {
            pendingSingleTapJob?.cancel()
            pendingSingleTapJob = null
            act.onPinchActive(false)
        }
    }

    Box(Modifier.fillMaxSize()) {
        // Unified background gesture surface: single coordinated handler eliminates
        // races between staggered 2-finger pinch and horizontal seek, and ignores
        // touches starting in status-bar / nav-bar / side system-gesture zones.
        if (!drawerOpen) {
            Box(
                Modifier
                    .fillMaxSize()
                    .onGloballyPositioned {
                        rootWpx = it.size.width
                        rootHpx = it.size.height
                    }
                    .pointerInput(Unit) {
                        val slop = viewConfig.touchSlop
                        val doubleTapMs = viewConfig.doubleTapTimeoutMillis
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val wNow = if (rootWpx > 0) rootWpx else hostView.width
                            val hNow = if (rootHpx > 0) rootHpx else hostView.height
                            // Exclude system-owned edges (status bar pull-down, bottom home/recents, side back).
                            val inSystemZone = (wNow > 0 && hNow > 0) && (
                                down.position.y < liveEdgeTopPx ||
                                    down.position.y > hNow - liveEdgeBottomPx ||
                                    down.position.x < liveEdgeLeftPx ||
                                    down.position.x > wNow - liveEdgeRightPx
                                )
                            if (inSystemZone) {
                                // Ignore the entire gesture until every pointer lifts so
                                // pulling down the notification shade never seeks or taps.
                                while (awaitPointerEvent().changes.any { it.pressed }) {
                                    // pass through untouched
                                }
                                return@awaitEachGesture
                            }

                            val downPos = down.position
                            val downTime = down.uptimeMillis
                            var lastPos = downPos
                            var lastUpTime = downTime
                            var maxMove = 0f
                            var didPinch = false
                            var draggingSeek = false
                            var verticalRejected = false
                            var pinchReported = false

                            try {
                                var anyPressed = true
                                while (anyPressed) {
                                    val event = awaitPointerEvent()
                                    val changes = event.changes
                                    val pressedCount = changes.count { it.pressed }

                                    if (pressedCount >= 2) {
                                        // Two fingers always belong to pinch-to-zoom: cancel any
                                        // pending tap or staggered horizontal seek immediately.
                                        pendingSingleTapJob?.cancel()
                                        pendingSingleTapJob = null
                                        if (draggingSeek) {
                                            draggingSeek = false
                                            screenScrubTargetMs = null
                                            act.onScrubPreview(null)
                                        }
                                        if (!liveLocked) {
                                            didPinch = true
                                            if (!pinchReported) {
                                                pinchReported = true
                                                act.onPinchActive(true)
                                            }
                                            val zoom = event.calculateZoom()
                                            if (zoom.isFinite() && zoom > 0f && abs(zoom - 1f) >= 0.002f) {
                                                act.onPinchZoom(zoom)
                                            }
                                            changes.forEach { it.consume() }
                                        }
                                    } else if (didPinch) {
                                        // Eat tail events of the remaining finger so lifting
                                        // after a pinch never toggles controls or seeks.
                                        changes.forEach { it.consume() }
                                    } else {
                                        val primary = changes.firstOrNull { it.id == down.id } ?: changes.firstOrNull()
                                        if (primary != null) {
                                            if (primary.pressed) {
                                                lastPos = primary.position
                                                val dx = primary.position.x - downPos.x
                                                val dy = primary.position.y - downPos.y
                                                val dist = hypot(dx, dy)
                                                if (dist > maxMove) maxMove = dist

                                                if (!draggingSeek && !verticalRejected && !liveLocked && liveDurMs > 0L && wNow > 0) {
                                                    if (abs(dy) > slop && abs(dy) > abs(dx) * 1.25f) {
                                                        // Vertical drag (e.g. pulling down shade) must never seek.
                                                        verticalRejected = true
                                                    } else if (abs(dx) > slop && abs(dx) > abs(dy) * 1.25f) {
                                                        pendingSingleTapJob?.cancel()
                                                        pendingSingleTapJob = null
                                                        draggingSeek = true
                                                        screenScrubBaseMs = livePosMs
                                                        screenScrubTargetMs = livePosMs
                                                        screenScrubAccumDx = dx
                                                        act.onScrubPreview(livePosMs)
                                                        primary.consume()
                                                    }
                                                } else if (draggingSeek && !liveLocked && liveDurMs > 0L && wNow > 0) {
                                                    primary.consume()
                                                    val deltaX = primary.position.x - primary.previousPosition.x
                                                    screenScrubAccumDx += deltaX
                                                    val durNow = liveDurMs
                                                    val target = (screenScrubBaseMs +
                                                        (screenScrubAccumDx / wNow.toFloat()) * durNow * 1.4f)
                                                        .toLong()
                                                        .coerceIn(0L, durNow)
                                                    screenScrubTargetMs = target
                                                    act.onScrubPreview(target)
                                                }
                                            } else {
                                                lastUpTime = primary.uptimeMillis
                                                lastPos = primary.position
                                            }
                                        }
                                    }

                                    if (pressedCount == 0) {
                                        val wasCanceled = changes.any { it.isConsumed && !draggingSeek && !didPinch }
                                        if (draggingSeek) {
                                            val target = screenScrubTargetMs
                                            screenScrubTargetMs = null
                                            act.onScrubPreview(null)
                                            if (target != null && !liveLocked) {
                                                act.seekTo(target)
                                            }
                                        } else if (!didPinch && !verticalRejected && !wasCanceled &&
                                            maxMove <= slop && (lastUpTime - downTime) < 400L
                                        ) {
                                            val isDouble = !liveLocked &&
                                                lastTapUpTimeMs > 0L &&
                                                (lastUpTime - lastTapUpTimeMs) in 1L..doubleTapMs &&
                                                hypot(lastPos.x - lastTapPos.x, lastPos.y - lastTapPos.y) <= doubleTapDistPx
                                            if (isDouble) {
                                                pendingSingleTapJob?.cancel()
                                                pendingSingleTapJob = null
                                                lastTapUpTimeMs = 0L
                                                val third = wNow / 3f
                                                when {
                                                    lastPos.x < third -> act.back10()
                                                    lastPos.x > third * 2f -> act.fwd10()
                                                    else -> act.togglePlay()
                                                }
                                            } else {
                                                lastTapUpTimeMs = lastUpTime
                                                lastTapPos = lastPos
                                                pendingSingleTapJob?.cancel()
                                                if (liveLocked) {
                                                    act.toggleControls()
                                                } else {
                                                    pendingSingleTapJob = gestureScope.launch {
                                                        delay(doubleTapMs)
                                                        act.toggleControls()
                                                    }
                                                }
                                            }
                                        }
                                        anyPressed = false
                                    }
                                }
                            } finally {
                                if (pinchReported) act.onPinchActive(false)
                                if (draggingSeek) {
                                    screenScrubTargetMs = null
                                    act.onScrubPreview(null)
                                }
                            }
                        }
                    }
            )
        }

        // Top & bottom subtle gradient scrims so chrome always reads cleanly.
        if (!drawerOpen) {
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(104.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xB8000000), Color.Transparent)
                        )
                    )
            )
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(116.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color(0xCC000000))
                        )
                    )
            )
        }

        // Chrome (Header, Center Cluster, Seek Row, Side Tool Rail) — hidden while drawer is open
        // so nothing ghosts faintly underneath the drawer cards.
        if (!drawerOpen) {
            // Header
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 10.dp, top = 10.dp)
                    .padding(horizontal = 4.dp, vertical = 4.dp)
                    .onGloballyPositioned { headerRect = Rect(it.positionInRoot(), it.size.toSize()) },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(TPillBg)
                        .border(1.dp, TCardBorder, CircleShape)
                        .clickable(onClick = act.back),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(6.dp))
                Box(
                    Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(TPillBg)
                        .border(1.dp, TCardBorder, CircleShape)
                        .clickable(onClick = act.collapse),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.ExpandMore, contentDescription = "Collapse", tint = Color.White, modifier = Modifier.size(22.dp))
                }
                Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                    Text(
                        s.title,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(shadow = TShadow),
                    )
                    Text(
                        s.serverLine,
                        color = Color.White.copy(alpha = 0.78f),
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(shadow = TShadow),
                    )
                }
                if (s.badge != null) {
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(ac.copy(alpha = 0.18f))
                            .border(0.8.dp, ac.copy(alpha = 0.58f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    ) {
                        Text(s.badge, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1)
                    }
                    Spacer(Modifier.width(8.dp))
                }
                Box(
                    Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(if (s.locked) ac.copy(alpha = 0.25f) else TPillBg)
                        .border(1.dp, if (s.locked) ac else TCardBorder, CircleShape)
                        .clickable(onClick = act.toggleLock),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Filled.Lock,
                        contentDescription = "Lock",
                        tint = if (s.locked) ac else Color.White,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }

            // Sleek upper-center seek feedback capsule (never overlaps Play/Pause disc!)
            val pillTarget = barScrubMs
                ?: screenScrubTargetMs
                ?: s.scrubTargetMs
                ?: (if (showFlashSeek) s.flashSeekTargetMs else null)
            val pillDelta = when {
                barScrubMs != null -> barScrubMs - s.posMs
                screenScrubTargetMs != null -> screenScrubTargetMs!! - screenScrubBaseMs
                s.scrubTargetMs != null -> s.scrubDeltaMs
                showFlashSeek -> s.flashSeekDeltaMs
                else -> 0L
            }
            if (pillTarget != null) {
                TSeekPill(
                    targetMs = pillTarget,
                    deltaMs = pillDelta,
                    accent = ac,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 62.dp),
                )
            }

            // Centre play cluster: translucent obsidian side chips around glowing accent disc.
            Row(
                Modifier
                    .align(Alignment.Center)
                    .onGloballyPositioned { centerRect = Rect(it.positionInRoot(), it.size.toSize()) },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(28.dp),
            ) {
                if (s.isSeries) {
                    Box(
                        Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(if (s.hasPrevEpisode) TCircleBg else TCircleDimBg)
                            .border(1.dp, Color(if (s.hasPrevEpisode) 0x28FFFFFF else 0x12FFFFFF), CircleShape)
                            .clickable(enabled = s.hasPrevEpisode, onClick = act.prevEpisode),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Filled.SkipPrevious,
                            contentDescription = "Previous episode",
                            tint = Color.White.copy(alpha = if (s.hasPrevEpisode) 1f else 0.35f),
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
                Box(
                    Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .background(TCircleBg)
                        .border(1.dp, Color(0x28FFFFFF), CircleShape)
                        .clickable(onClick = act.back10),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.Replay10, contentDescription = "-10s", tint = Color.White, modifier = Modifier.size(26.dp))
                }
                Box(
                    Modifier
                        .size(80.dp)
                        .clip(CircleShape)
                        .background(ac.copy(alpha = 0.22f))
                        .padding(4.dp)
                        .clip(CircleShape)
                        .background(ac)
                        .clickable(onClick = act.togglePlay),
                    contentAlignment = Alignment.Center,
                ) {
                    if (s.buffering) {
                        CircularProgressIndicator(
                            color = tOnAccent(),
                            strokeWidth = 3.5.dp,
                            modifier = Modifier.size(34.dp),
                        )
                    } else {
                        Icon(
                            if (s.playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = "Play",
                            tint = tOnAccent(),
                            modifier = Modifier.size(40.dp),
                        )
                    }
                }
                Box(
                    Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .background(TCircleBg)
                        .border(1.dp, Color(0x28FFFFFF), CircleShape)
                        .clickable(onClick = act.fwd10),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.Forward10, contentDescription = "+10s", tint = Color.White, modifier = Modifier.size(26.dp))
                }
                if (s.isSeries) {
                    Box(
                        Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(if (s.hasNextEpisode) TCircleBg else TCircleDimBg)
                            .border(1.dp, Color(if (s.hasNextEpisode) 0x28FFFFFF else 0x12FFFFFF), CircleShape)
                            .clickable(enabled = s.hasNextEpisode, onClick = act.nextEpisode),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Filled.SkipNext,
                            contentDescription = "Next episode",
                            tint = Color.White.copy(alpha = if (s.hasNextEpisode) 1f else 0.35f),
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            }

            // Bottom seek row: time + Ends + duration + premium synced capsule seekbar
            Column(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(
                        start = if (railRight) 20.dp else 86.dp,
                        end = if (railRight) 86.dp else 20.dp,
                        bottom = 14.dp,
                    )
                    .onGloballyPositioned { seekRect = Rect(it.positionInRoot(), it.size.toSize()) },
            ) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        fmtT(shownPosMs),
                        color = if (activeScrubMs != null) ac else Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        maxLines = 1,
                        style = TextStyle(shadow = TShadow),
                    )
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        Text(
                            "Ends $shownEndsAt",
                            color = Color.White.copy(alpha = 0.78f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            style = TextStyle(shadow = TShadow),
                        )
                    }
                    Text(
                        fmtT(s.durMs),
                        color = Color.White.copy(alpha = 0.90f),
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp,
                        maxLines = 1,
                        style = TextStyle(shadow = TShadow),
                    )
                }
                Spacer(Modifier.height(4.dp))
                val frac = if (s.durMs > 0L) (shownPosMs.toFloat() / s.durMs.toFloat()).coerceIn(0f, 1f) else 0f
                val bufFrac = if (s.durMs > 0L) (s.bufferedMs.toFloat() / s.durMs.toFloat()).coerceIn(0f, 1f) else 0f
                HSeekBar(
                    fraction = frac,
                    bufferedFraction = bufFrac,
                    durMs = s.durMs,
                    externalScrubbing = activeScrubMs != null && barDragFrac == null,
                    accent = ac,
                    onScrubStart = { f ->
                        barDragFrac = f
                        val target = (f * s.durMs).toLong().coerceIn(0L, s.durMs)
                        act.onScrubPreview(target)
                    },
                    onScrubMove = { f ->
                        barDragFrac = f
                        val target = (f * s.durMs).toLong().coerceIn(0L, s.durMs)
                        act.onScrubPreview(target)
                    },
                    onScrubCommit = { f ->
                        barDragFrac = null
                        act.onScrubPreview(null)
                        if (s.durMs > 0L) {
                            act.seekTo((f * s.durMs).toLong().coerceIn(0L, s.durMs))
                        }
                    },
                    onScrubCancel = {
                        barDragFrac = null
                        act.onScrubPreview(null)
                    },
                )
            }

            // Draggable side tool rail
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val density = LocalDensity.current
                val maxWpx = with(density) { maxWidth.toPx() }
                val maxHpx = with(density) { maxHeight.toPx() }
                val marginPx = with(density) { 12.dp.toPx() }
                val freeHpx = (maxHpx - railHpx).coerceAtLeast(0f)
                val dockedTopPx = railFrac * freeHpx
                val dockedLeftPx = if (railRight) maxWpx - railWpx - marginPx else marginPx
                Column(
                    Modifier
                        .align(Alignment.TopStart)
                        .offset {
                            IntOffset(
                                (dockedLeftPx + railDx).roundToInt(),
                                (dockedTopPx + railDy).roundToInt(),
                            )
                        }
                        .onGloballyPositioned { railWpx = it.size.width; railHpx = it.size.height }
                        .graphicsLayer {
                            val z = if (railDragging) 1.07f else 1f
                            scaleX = z; scaleY = z
                        }
                        .clip(RoundedCornerShape(22.dp))
                        .background(if (railDragging) TSheetBg else TPillBg)
                        .border(1.dp, if (railDragging) ac.copy(alpha = 0.7f) else TCardBorder, RoundedCornerShape(22.dp))
                        .pointerInput(Unit) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = {
                                    railHaptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    railDragging = true; railDx = 0f; railDy = 0f
                                },
                                onDrag = { change, amount ->
                                    change.consume(); railDx += amount.x; railDy += amount.y
                                },
                                onDragEnd = {
                                    railDragging = false
                                    val dropCx = dockedLeftPx + railDx + railWpx / 2f
                                    railRight = dropCx >= maxWpx / 2f
                                    val dropLeft = if (railRight) maxWpx - railWpx - marginPx else marginPx
                                    var top = (dockedTopPx + railDy).coerceIn(0f, freeHpx)
                                    var guard = 0
                                    while (guard++ < 6) {
                                        val hit = listOf(headerRect, centerRect, seekRect)
                                            .filter { r ->
                                                r.width > 0f && r.height > 0f &&
                                                    dropLeft < r.right && dropLeft + railWpx > r.left &&
                                                    top < r.bottom && top + railHpx > r.top
                                            }
                                            .minByOrNull { it.top } ?: break
                                        top = hit.bottom + marginPx
                                    }
                                    railFrac = if (freeHpx > 0f) {
                                        top.coerceIn(0f, freeHpx) / freeHpx
                                    } else 0.5f
                                    railDx = 0f; railDy = 0f
                                    saveRail(railCtx, railRight, railFrac)
                                },
                                onDragCancel = { railDragging = false; railDx = 0f; railDy = 0f },
                            )
                        }
                        .padding(horizontal = 6.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    if (s.isSeries) {
                        TPillIcon(Icons.Filled.VideoLibrary, "Episodes", s.episodes.isNotEmpty(), onClick = {
                            if (s.episodes.isEmpty()) act.loadEpisodes()
                            tab = TTab.EPISODES
                        })
                    }
                    TPillCc(on = s.captionsOn, onClick = act.toggleCaptions)
                    TPillIcon(Icons.Filled.GraphicEq, "Audio", s.audioOthers.isNotEmpty(), onClick = { tab = TTab.AUDIO })
                    TPillIcon(Icons.Filled.Tune, "More", false, onClick = { tab = TTab.MORE })
                    TPillIcon(Icons.Filled.Smartphone, "Rotate", false, onClick = act.rotate)
                    TPillCc(on = false, text = "PiP", onClick = act.pip)
                }
            }
        }

        // Option drawer: crisp obsidian surface with hairline border, separated
        // header + close button, and padded list content (never clipped!).
        if (tab != null) {
            val t = tab!!
            val cfg = LocalConfiguration.current
            // Use actual viewport aspect ratio rather than raw orientation flag so
            // landscape playback NEVER flashes the portrait bottom sheet.
            val isPortrait = cfg.screenHeightDp > cfg.screenWidthDp && cfg.screenWidthDp < 600
            val tabTitle = when (t) {
                TTab.EPISODES -> "Episodes" + if (s.episodes.isNotEmpty()) " (${s.episodes.size})" else ""
                TTab.SOURCES -> "Sources"
                TTab.QUALITY -> "Quality"
                TTab.AUDIO -> "Audio"
                TTab.SUBTITLES -> "Subtitles"
                TTab.SPEED -> "Speed"
                TTab.MORE -> "More"
            }
            val close = { tab = null; subAppearance = false }
            val headerContent: @Composable () -> Unit = {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 10.dp, top = 4.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        tabTitle,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.5.sp,
                        letterSpacing = (-0.2).sp,
                        modifier = Modifier.weight(1f),
                    )
                    Box(
                        Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color(0x18FFFFFF))
                            .border(0.8.dp, Color(0x1EFFFFFF), CircleShape)
                            .clickable(onClick = close),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Close", tint = Color.White, modifier = Modifier.size(14.dp))
                    }
                }
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(0.8.dp)
                        .background(Color(0x12FFFFFF))
                )
            }

            if (isPortrait) {
                Box(Modifier.fillMaxSize()) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.60f))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) { close() },
                    )
                    val shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
                    Column(
                        Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .fillMaxHeight(0.70f)
                            .clip(shape)
                            .background(TSheetBg)
                            .border(1.dp, TCardBorder, shape)
                            .padding(top = 12.dp),
                    ) {
                        Row(Modifier.weight(1f).fillMaxWidth()) {
                            TRail(t, onPick = { tab = it; subAppearance = false })
                            Box(Modifier.width(1.dp).fillMaxHeight().background(Color(0x12FFFFFF)))
                            Column(Modifier.weight(1f).fillMaxHeight()) {
                                headerContent()
                                TTabContent(t, s, act, subAppearance, onAppearance = { subAppearance = it }, onCloseSheet = close)
                            }
                        }
                    }
                }
            } else {
                Row(Modifier.fillMaxSize()) {
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(Color.Black.copy(alpha = 0.60f))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) { close() },
                    )
                    val shape = RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp)
                    Column(
                        Modifier
                            .fillMaxWidth(0.56f)
                            .fillMaxSize()
                            .clip(shape)
                            .background(TSheetBg)
                            .border(0.8.dp, TCardBorder, shape)
                            .padding(top = 10.dp),
                    ) {
                        Row(Modifier.weight(1f).fillMaxWidth()) {
                            TRail(t, onPick = { tab = it; subAppearance = false })
                            Box(Modifier.width(1.dp).fillMaxHeight().background(Color(0x12FFFFFF)))
                            Column(Modifier.weight(1f).fillMaxHeight()) {
                                headerContent()
                                TTabContent(t, s, act, subAppearance, onAppearance = { subAppearance = it }, onCloseSheet = close)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TSeekPill(
    targetMs: Long,
    deltaMs: Long,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val absS = abs(deltaMs) / 1000L
    val sign = if (deltaMs >= 0L) "+" else "−"
    Row(
        modifier
            .clip(RoundedCornerShape(24.dp))
            .background(TSheetBg)
            .border(1.dp, accent.copy(alpha = 0.50f), RoundedCornerShape(24.dp))
            .padding(horizontal = 16.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            if (deltaMs >= 0L) Icons.Filled.FastForward else Icons.Filled.FastRewind,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(20.dp),
        )
        Text(
            fmtT(targetMs),
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            maxLines = 1,
        )
        Box(
            Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(accent.copy(alpha = 0.18f))
                .padding(horizontal = 8.dp, vertical = 3.dp),
        ) {
            Text(
                "$sign${absS}s",
                color = accent,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                maxLines = 1,
            )
        }
    }
}

/**
 * Custom responsive timeline scrubber with smooth drag-and-tap tracking,
 * buffered indicator, glowing accent fill, expanding track + luminous thumb,
 * and floating time tooltip bubble above the thumb while sliding.
 */
@Composable
private fun HSeekBar(
    fraction: Float,
    bufferedFraction: Float,
    durMs: Long,
    externalScrubbing: Boolean,
    accent: Color,
    onScrubStart: (Float) -> Unit,
    onScrubMove: (Float) -> Unit,
    onScrubCommit: (Float) -> Unit,
    onScrubCancel: () -> Unit,
) {
    var dragging by remember { mutableStateOf(false) }
    var dragFracState by remember { mutableFloatStateOf(0f) }
    var barWidthPx by remember { mutableFloatStateOf(1f) }
    var tooltipWidthPx by remember { mutableIntStateOf(0) }
    val active = dragging || externalScrubbing

    val trackH by animateDpAsState(targetValue = if (active) 7.dp else 4.dp, label = "trackH")
    val thumbR by animateDpAsState(targetValue = if (active) 9.dp else 6.5.dp, label = "thumbR")
    val clamped = (if (dragging) dragFracState else fraction).coerceIn(0f, 1f)
    val clampedBuf = bufferedFraction.coerceIn(clamped, 1f)

    Box(Modifier.fillMaxWidth()) {
        // Floating time bubble directly above the thumb while dragging
        if (active && durMs > 0L) {
            val bubbleTarget = (clamped * durMs).toLong().coerceIn(0L, durMs)
            Box(
                Modifier
                    .offset {
                        val thumbCenterPx = (clamped * barWidthPx).roundToInt()
                        val rawX = thumbCenterPx - tooltipWidthPx / 2
                        val maxX = (barWidthPx.roundToInt() - tooltipWidthPx).coerceAtLeast(0)
                        IntOffset(rawX.coerceIn(0, maxX), (-34).dp.roundToPx())
                    }
                    .onGloballyPositioned { tooltipWidthPx = it.size.width }
                    .clip(RoundedCornerShape(10.dp))
                    .background(TSheetBg)
                    .border(1.dp, accent.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 9.dp, vertical = 4.dp),
            ) {
                Text(
                    fmtT(bubbleTarget),
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    maxLines = 1,
                )
            }
        }

        Box(
            Modifier
                .fillMaxWidth()
                .height(28.dp)
                .onGloballyPositioned { barWidthPx = it.size.width.toFloat().coerceAtLeast(1f) }
                .pointerInput(durMs) {
                    detectTapGestures { offset ->
                        if (durMs > 0L) {
                            val f = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                            onScrubCommit(f)
                        }
                    }
                }
                .pointerInput(durMs) {
                    detectHorizontalDragGestures(
                        onDragStart = { start ->
                            if (durMs > 0L) {
                                val f = (start.x / size.width.toFloat()).coerceIn(0f, 1f)
                                dragFracState = f
                                dragging = true
                                onScrubStart(f)
                            }
                        },
                        onHorizontalDrag = { change, _ ->
                            if (durMs > 0L) {
                                change.consume()
                                val f = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                                dragFracState = f
                                onScrubMove(f)
                            }
                        },
                        onDragEnd = {
                            if (dragging) {
                                val commitF = dragFracState
                                dragging = false
                                onScrubCommit(commitF)
                            }
                        },
                        onDragCancel = {
                            if (dragging) {
                                dragging = false
                                onScrubCancel()
                            }
                        },
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.fillMaxWidth().height(28.dp)) {
                val h = trackH.toPx()
                val cy = size.height / 2f
                val top = cy - h / 2f
                val radius = CornerRadius(h / 2f, h / 2f)

                // Inactive track
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.22f),
                    topLeft = Offset(0f, top),
                    size = Size(size.width, h),
                    cornerRadius = radius,
                )
                // Buffered track
                val bufW = size.width * clampedBuf
                if (bufW > 0f) {
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.36f),
                        topLeft = Offset(0f, top),
                        size = Size(bufW, h),
                        cornerRadius = radius,
                    )
                }
                // Active played/scrubbed progress
                val activeW = (size.width * clamped).coerceAtLeast(if (clamped > 0f) h else 0f)
                if (activeW > 0f) {
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            listOf(accent, Color.White.copy(alpha = 0.92f)),
                            startX = 0f,
                            endX = activeW.coerceAtLeast(1f),
                        ),
                        topLeft = Offset(0f, top),
                        size = Size(activeW, h),
                        cornerRadius = radius,
                    )
                }
                // Thumb halo + crisp center dot
                val cx = (size.width * clamped).coerceIn(0f, size.width)
                val r = thumbR.toPx()
                drawCircle(
                    color = accent.copy(alpha = if (active) 0.36f else 0.22f),
                    radius = r * 1.75f,
                    center = Offset(cx, cy),
                )
                drawCircle(
                    color = Color.White,
                    radius = r,
                    center = Offset(cx, cy),
                )
            }
        }
    }
}

private fun fmtT(ms: Long): String {
    if (ms < 0) return "0:00"
    val s = ms / 1000
    val h = s / 3600
    val m = (s % 3600) / 60
    val sec = s % 60
    return if (h > 0) "$h:${m.toString().padStart(2, '0')}:${sec.toString().padStart(2, '0')}"
    else "$m:${sec.toString().padStart(2, '0')}"
}

@Composable
private fun TPillCc(on: Boolean, onClick: () -> Unit, text: String = "CC") {
    val ac = tAccent()
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(if (on) ac.copy(alpha = 0.24f) else Color.Transparent)
                .then(if (on) Modifier.border(1.dp, ac.copy(alpha = 0.65f), RoundedCornerShape(8.dp)) else Modifier)
                .clickable(onClick = onClick)
                .padding(horizontal = 10.dp, vertical = 7.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(text, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        }
        Box(
            Modifier
                .padding(top = 2.dp)
                .size(4.dp)
                .clip(CircleShape)
                .background(if (on) ac else Color.Transparent)
        )
    }
}

@Composable
private fun TPillIcon(icon: androidx.compose.ui.graphics.vector.ImageVector, desc: String, dot: Boolean, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(onClick = onClick, modifier = Modifier.size(38.dp)) {
            Icon(icon, contentDescription = desc, tint = Color.White, modifier = Modifier.size(21.dp))
        }
        Box(
            Modifier
                .size(4.dp)
                .clip(CircleShape)
                .background(if (dot) tAccent() else Color.Transparent)
        )
    }
}

@Composable
private fun TSection(label: String) {
    Text(
        label,
        color = TMuted,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.8.sp,
        modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 4.dp),
    )
}

private fun tabIcon(tt: TTab): androidx.compose.ui.graphics.vector.ImageVector = when (tt) {
    TTab.EPISODES -> Icons.Filled.VideoLibrary
    TTab.SOURCES -> Icons.Filled.Layers
    TTab.QUALITY -> Icons.Filled.HighQuality
    TTab.AUDIO -> Icons.Filled.GraphicEq
    TTab.SUBTITLES -> Icons.Filled.ClosedCaption
    TTab.SPEED -> Icons.Filled.Speed
    TTab.MORE -> Icons.Filled.MoreVert
}

@Composable
private fun TRail(sel: TTab, onPick: (TTab) -> Unit) {
    val ac = tAccent()
    Column(
        Modifier.width(58.dp).padding(top = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        for (tt in TTab.entries) {
            val on = tt == sel
            Box(
                Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (on) ac else Color(0x14FFFFFF))
                    .then(if (on) Modifier else Modifier.border(1.dp, Color(0x14FFFFFF), RoundedCornerShape(14.dp)))
                    .clickable { onPick(tt) },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    tabIcon(tt),
                    contentDescription = tt.name,
                    tint = if (on) tOnAccent() else Color.White,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

@Composable
private fun TTabContent(
    t: TTab,
    s: TState,
    act: TActions,
    appearance: Boolean,
    onAppearance: (Boolean) -> Unit,
    onCloseSheet: () -> Unit,
) {
    when (t) {
        TTab.EPISODES -> TEpisodeList(s, act, onCloseSheet)
        TTab.SOURCES -> TSourceList(s, act)
        TTab.QUALITY -> TQualityList(s, act)
        TTab.AUDIO -> TAudioList(s, act)
        TTab.SUBTITLES -> TSubList(s, act, appearance, onAppearance = onAppearance)
        TTab.SPEED -> TSpeedList(s, act)
        TTab.MORE -> TMoreList(s, act, onCloseSheet)
    }
}

@Composable
private fun TEpisodeList(s: TState, act: TActions, onCloseSheet: () -> Unit) {
    val ac = tAccent()
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    val curIdx = remember(s.episodes) { s.episodes.indexOfFirst { it.current }.coerceAtLeast(0) }
    LaunchedEffect(s.episodes.size, curIdx) {
        if (s.episodes.isNotEmpty()) {
            runCatching { listState.scrollToItem((curIdx - 1).coerceAtLeast(0)) }
        }
    }
    if (s.episodes.isEmpty()) {
        Box(
            Modifier.fillMaxSize().padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                CircularProgressIndicator(color = ac, strokeWidth = 2.5.dp, modifier = Modifier.size(28.dp))
                Text("Loading episodes…", color = TMuted, fontSize = 13.sp)
            }
        }
        return
    }
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(s.episodes, key = { "tep-${it.index}-${it.id}" }) { ep ->
            val shape = RoundedCornerShape(14.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(if (ep.current) ac.copy(alpha = 0.16f) else TRowBg)
                    .border(
                        width = if (ep.current) 1.5.dp else 1.dp,
                        color = if (ep.current) ac else TRowBorder,
                        shape = shape,
                    )
                    .clickable {
                        onCloseSheet()
                        act.selectEpisode(ep.index)
                    }
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    Modifier
                        .size(width = 112.dp, height = 64.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (com.hikari.app.ui.theme.ExpressiveRuntimePalette.active) Color(com.hikari.app.ui.theme.ExpressiveRuntimePalette.cinemaBg()) else Color(0xFF0A0C12)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (!ep.image.isNullOrBlank()) {
                        coil.compose.AsyncImage(
                            model = ep.image,
                            contentDescription = ep.title,
                            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Text(
                            "E${ep.number}",
                            color = ac,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.5.sp,
                        )
                    }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        ep.title,
                        color = if (ep.current) Color.White else Color.White.copy(alpha = 0.92f),
                        fontWeight = if (ep.current) FontWeight.Bold else FontWeight.SemiBold,
                        fontSize = 13.5.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!ep.subtitle.isNullOrBlank()) {
                        Text(
                            ep.subtitle,
                            color = if (ep.current) ac else TMuted,
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TRow(opt: TOption, onClick: (Int) -> Unit, chevron: Boolean = false) {
    val sel = opt.selected
    val ac = tAccent()
    val shape = RoundedCornerShape(13.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 3.5.dp)
            .clip(shape)
            .background(if (sel) tSelBg() else TRowBg)
            .border(1.dp, if (sel) ac.copy(alpha = 0.85f) else TRowBorder, shape)
            .clickable { onClick(opt.key) }
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (!chevron) {
            Box(
                Modifier
                    .size(17.dp)
                    .clip(CircleShape)
                    .border(1.6.dp, if (sel) ac else TMuted.copy(alpha = 0.7f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                if (sel) {
                    Box(
                        Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(ac),
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(opt.label, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (opt.sub != null) {
                Spacer(Modifier.height(1.dp))
                Text(opt.sub, color = TMuted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (opt.badge != null) {
            Box(
                Modifier
                    .padding(start = 6.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(ac.copy(alpha = 0.14f))
                    .border(0.7.dp, ac.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            ) {
                Text(opt.badge, color = ac, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            }
        }
        if (chevron) {
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = TMuted, modifier = Modifier.size(15.dp).padding(start = 3.dp))
        }
    }
}

@Composable
private fun TSourceList(s: TState, act: TActions) {
    val ac = tAccent()
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(top = 6.dp, bottom = 22.dp)) {
        item { TSection("IN YOUR ORDER") }
        items(s.servers.size, key = { s.servers[it].index }) { i ->
            val v = s.servers[i]
            val shape = RoundedCornerShape(12.dp)
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 2.5.dp)
                    .clip(shape)
                    .background(if (v.selected) tSelBg() else TRowBg)
                    .border(0.8.dp, if (v.selected) ac.copy(alpha = 0.80f) else TRowBorder, shape)
                    .clickable { act.selectServer(v.index) }
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("${i + 1}", color = ac, fontWeight = FontWeight.Bold, fontSize = 12.5.sp, modifier = Modifier.width(20.dp))
                Column(Modifier.weight(1f)) {
                    Text(v.name, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (v.detail != null) {
                        Spacer(Modifier.height(1.dp))
                        Text(v.detail, color = TMuted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                if (v.quality != null) {
                    Box(
                        Modifier
                            .padding(start = 6.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0x16FFFFFF))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    ) {
                        Text(v.quality, color = Color.White.copy(alpha = 0.92f), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun TQualityList(s: TState, act: TActions) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(top = 8.dp, bottom = 22.dp)) {
        items(s.qualities.size, key = { it }) { i ->
            TRow(s.qualities[i], onClick = act.selectQuality)
        }
    }
}

@Composable
private fun TAudioList(s: TState, act: TActions) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(top = 6.dp, bottom = 22.dp)) {
        if (s.audioTracks.isNotEmpty()) {
            item { TSection("THIS STREAM") }
            items(s.audioTracks.size, key = { "t${s.audioTracks[it].key}" }) { i ->
                TRow(s.audioTracks[i], onClick = act.selectAudio)
            }
        } else if (s.audioCurrent != null) {
            item { TSection("THIS STREAM") }
            item { TRow(s.audioCurrent, onClick = act.selectAudio) }
        }
        if (s.audioOthers.isNotEmpty()) {
            item { TSection("ON ANOTHER SERVER") }
            items(s.audioOthers.size, key = { "a${s.audioOthers[it].key}" }) { i ->
                TRow(s.audioOthers[i], onClick = act.selectAudio, chevron = true)
            }
        }
        if (s.soundRows.isNotEmpty()) {
            item { TSection("SOUND") }
            items(s.soundRows.size, key = { "s${s.soundRows[it].key}" }) { i ->
                TRow(s.soundRows[i], onClick = act.toggleSound)
            }
        }
    }
}

@Composable
private fun TSubList(s: TState, act: TActions, appearance: Boolean, onAppearance: (Boolean) -> Unit) {
    val ac = tAccent()
    Column(Modifier.fillMaxSize()) {
        Spacer(Modifier.height(8.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(TRowBg)
                .border(1.dp, TRowBorder, RoundedCornerShape(13.dp))
                .padding(4.dp),
        ) {
            for ((label, sel, fn) in listOf(
                Triple("Tracks", !appearance, { onAppearance(false) }),
                Triple("Appearance", appearance, { onAppearance(true) }),
            )) {
                Box(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (sel) tSelBg() else Color.Transparent)
                        .then(if (sel) Modifier.border(1.dp, ac.copy(alpha = 0.65f), RoundedCornerShape(10.dp)) else Modifier)
                        .clickable(onClick = fn)
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(label, color = if (sel) Color.White else TMuted, fontSize = 13.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium)
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        if (!appearance) {
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(top = 4.dp, bottom = 22.dp)) {
                item {
                    val shape = RoundedCornerShape(13.dp)
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 3.5.dp)
                            .clip(shape)
                            .background(TRowBg)
                            .border(1.dp, TRowBorder, shape)
                            .clickable(onClick = act.openSubSearch)
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Filled.Search, contentDescription = null, tint = ac, modifier = Modifier.size(19.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Load from internet", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                            Text("Search every subtitle site and addon", color = TMuted, fontSize = 12.sp)
                        }
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = ac, modifier = Modifier.size(18.dp))
                    }
                }
                item {
                    val shape = RoundedCornerShape(13.dp)
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 3.5.dp)
                            .clip(shape)
                            .background(TRowBg)
                            .border(1.dp, TRowBorder, shape)
                            .clickable(onClick = act.openSubTranslate)
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Filled.Translate, contentDescription = null, tint = ac, modifier = Modifier.size(19.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Translate subtitle", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                            Text("Any language to any language, live on screen", color = TMuted, fontSize = 12.sp)
                        }
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = ac, modifier = Modifier.size(18.dp))
                    }
                }
                item {
                    val shape = RoundedCornerShape(13.dp)
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 3.5.dp)
                            .clip(shape)
                            .background(TRowBg)
                            .border(1.dp, TRowBorder, shape)
                            .clickable { onAppearance(true) }
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Subtitle sync & position", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp, modifier = Modifier.weight(1f))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = ac, modifier = Modifier.size(18.dp))
                    }
                }
                item { TRow(s.subOff, onClick = { act.subOff() }) }
                item { TRow(s.subAuto, onClick = { act.subAuto() }) }
                items(s.subTracks.size, key = { "t${s.subTracks[it].key}" }) { i ->
                    TRow(s.subTracks[i], onClick = act.selectSub, chevron = true)
                }
                item {
                    val shape = RoundedCornerShape(13.dp)
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 3.5.dp)
                            .clip(shape)
                            .background(TRowBg)
                            .border(1.dp, TRowBorder, shape)
                            .clickable(onClick = act.openSubAdd)
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, tint = TMuted, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(10.dp))
                        Text("Add external subtitle", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                    }
                }
                item {
                    TRow(
                        TOption(
                            label = if (s.subGenActive) "Stop writing subtitle" else "Make subtitle from voice",
                            sub = "Listen to the video's sound and write the subtitle",
                            badge = null,
                            selected = s.subGenActive,
                            key = -20,
                        ),
                        onClick = { act.genSub() },
                    )
                }
                if (s.hasUserSubs) {
                    item {
                        TRow(
                            TOption(
                                label = "Remove added subtitles",
                                sub = "Delete files added from this device",
                                badge = null,
                                selected = false,
                                key = -21,
                            ),
                            onClick = { act.removeSubs() },
                        )
                    }
                }
            }
        } else {
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(top = 4.dp, bottom = 22.dp)) {
                item {
                    val shape = RoundedCornerShape(13.dp)
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 3.5.dp)
                            .clip(shape)
                            .background(TRowBg)
                            .border(1.dp, TRowBorder, shape)
                            .clickable(onClick = act.openSubStyle)
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Caption style", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                            Text(s.captionSummary, color = TMuted, fontSize = 12.sp, maxLines = 1)
                        }
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = ac, modifier = Modifier.size(18.dp))
                    }
                }
                item {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Text size", color = Color.White, fontWeight = FontWeight.Medium, fontSize = 13.5.sp, modifier = Modifier.weight(1f))
                        TCircleBtn(Icons.Filled.Remove, act.subSizeMinus)
                        Text("${s.subStyle.sizePct}%", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.padding(horizontal = 12.dp))
                        TCircleBtn(Icons.Filled.Add, act.subSizePlus)
                    }
                }
                item {
                    Text("Colour", color = TMuted, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 16.dp, top = 4.dp))
                    Row(Modifier.padding(start = 16.dp, top = 8.dp, bottom = 4.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        for (c in listOf(0xFFFFFFFF.toInt(), 0xFFFFFF00.toInt(), 0xFF4DD8FF.toInt(), 0xFF5DFF7A.toInt(), 0xFFFF7AC0.toInt())) {
                            val sel = s.subStyle.colorArgb == c
                            Box(
                                Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(Color(c))
                                    .then(if (sel) Modifier.border(2.dp, ac, CircleShape) else Modifier.border(1.dp, Color(0x44FFFFFF), CircleShape))
                                    .clickable { act.subColor(c) },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (sel) Icon(Icons.Filled.Check, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
                item {
                    val shape = RoundedCornerShape(13.dp)
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                            .clip(shape)
                            .background(if (s.subStyle.bold) tSelBg() else TRowBg)
                            .border(1.dp, if (s.subStyle.bold) ac.copy(alpha = 0.85f) else TRowBorder, shape)
                            .clickable(onClick = act.subBold)
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Bold", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp, modifier = Modifier.weight(1f))
                        if (s.subStyle.bold) Icon(Icons.Filled.Check, contentDescription = null, tint = ac, modifier = Modifier.size(18.dp))
                    }
                }
                item {
                    val shape = RoundedCornerShape(13.dp)
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                            .clip(shape)
                            .background(if (s.subItalic) tSelBg() else TRowBg)
                            .border(1.dp, if (s.subItalic) ac.copy(alpha = 0.85f) else TRowBorder, shape)
                            .clickable(onClick = act.subItalicToggle)
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Italic", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp, modifier = Modifier.weight(1f))
                        if (s.subItalic) Icon(Icons.Filled.Check, contentDescription = null, tint = ac, modifier = Modifier.size(18.dp))
                    }
                }
                item {
                    TRow(
                        TOption(
                            label = "Background",
                            sub = if (s.subBgArgb == 0) "Transparent" else "Dark",
                            badge = null,
                            selected = false,
                            key = -23,
                        ),
                        onClick = { act.subBgCycle() },
                        chevron = true,
                    )
                }
                item {
                    TRow(
                        TOption(
                            label = "Edge",
                            sub = when (s.subEdge) {
                                2 -> "Shadow"
                                1 -> "Outline"
                                else -> "Plain"
                            },
                            badge = null,
                            selected = false,
                            key = -24,
                        ),
                        onClick = { act.subEdgeCycle() },
                        chevron = true,
                    )
                }
                item {
                    val shape = RoundedCornerShape(13.dp)
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 3.5.dp)
                            .clip(shape)
                            .background(TRowBg)
                            .border(1.dp, TRowBorder, shape)
                            .clickable(onClick = act.openSubTranslate)
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Filled.Translate, contentDescription = null, tint = ac, modifier = Modifier.size(19.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Translate subtitle", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                            Text("Pick source & target language · live translated captions", color = TMuted, fontSize = 12.sp)
                        }
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = ac, modifier = Modifier.size(18.dp))
                    }
                }
                item {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val syncOffset = s.subOffsetMs
                        val syncValue = if (syncOffset == 0L) {
                            "0.0s · 0.0% · in sync"
                        } else {
                            String.format(
                                "%+.1fs · %+.1f%% %s",
                                syncOffset / 1000.0,
                                syncOffset * 100.0 / 30000.0,
                                if (syncOffset > 0) "forward" else "back",
                            )
                        }
                        Column(Modifier.weight(1f)) {
                            Text("Sync", color = Color.White, fontWeight = FontWeight.Medium, fontSize = 13.5.sp)
                            Text(syncValue, color = ac, fontWeight = FontWeight.SemiBold, fontSize = 10.sp, maxLines = 2)
                        }
                        TCircleBtn(Icons.Filled.Remove, act.subSyncMinus)
                        Spacer(Modifier.width(8.dp))
                        TCircleBtn(Icons.Filled.Add, act.subSyncPlus)
                        Spacer(Modifier.width(10.dp))
                        Text("Reset", color = ac, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, modifier = Modifier.clickable(onClick = act.subSyncReset))
                    }
                }
                item {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Position", color = Color.White, fontWeight = FontWeight.Medium, fontSize = 13.5.sp, modifier = Modifier.weight(1f))
                        TCircleBtn(Icons.Filled.Remove, act.subPosMinus)
                        Text("${s.subPosPct}%", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.padding(horizontal = 12.dp))
                        TCircleBtn(Icons.Filled.Add, act.subPosPlus)
                    }
                }
                item {
                    TRow(
                        TOption(
                            label = "Find subtitles automatically",
                            sub = if (s.autoSitesOn) "On — searches subtitle sites when playback starts" else "Off",
                            badge = if (s.autoSitesOn) "On" else "Off",
                            selected = s.autoSitesOn,
                            key = -22,
                        ),
                        onClick = { act.toggleAutoSites() },
                    )
                }
            }
        }
    }
}

@Composable
private fun TCircleBtn(icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Box(
        Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(if (com.hikari.app.ui.theme.ExpressiveRuntimePalette.active) Color(com.hikari.app.ui.theme.ExpressiveRuntimePalette.cinemaSurfaceHighest()) else Color(0xFF282A36))
            .border(1.dp, Color(0x1EFFFFFF), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun TSpeedList(s: TState, act: TActions) {
    val ac = tAccent()
    val cur = s.speeds.firstOrNull { it.selected }
    Column(Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp), verticalAlignment = Alignment.Bottom) {
            Text(
                (cur?.label ?: "1×").trimEnd('×') + "×",
                color = Color.White,
                fontWeight = FontWeight.Black,
                fontSize = 40.sp,
                modifier = Modifier.weight(1f),
            )
            Text("Ends ${s.endsAt}", color = TMuted, fontSize = 12.sp)
        }
        val rows = s.speeds.chunked(6)
        for (row in rows) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 3.5.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(TRowBg)
                    .border(1.dp, TRowBorder, RoundedCornerShape(13.dp))
                    .padding(4.dp)
            ) {
                for (o in row) {
                    Box(
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (o.selected) tSelBg() else Color.Transparent)
                            .then(if (o.selected) Modifier.border(1.dp, ac.copy(alpha = 0.7f), RoundedCornerShape(9.dp)) else Modifier)
                            .clickable { act.selectSpeed(o.key) }
                            .padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(o.label, color = if (o.selected) Color.White else TMuted, fontSize = 13.sp, fontWeight = if (o.selected) FontWeight.Bold else FontWeight.Medium)
                    }
                }
                repeat(6 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun TMoreList(s: TState, act: TActions, onCloseSheet: () -> Unit) {
    val ac = tAccent()
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(top = 6.dp, bottom = 22.dp)) {
        item { TSection("PICTURE") }
        item {
            Text("Aspect ratio", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, modifier = Modifier.padding(start = 16.dp, top = 4.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(TRowBg)
                    .border(1.dp, TRowBorder, RoundedCornerShape(13.dp))
                    .padding(4.dp),
            ) {
                for (o in s.aspects) {
                    Box(
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (o.selected) tSelBg() else Color.Transparent)
                            .then(if (o.selected) Modifier.border(1.dp, ac.copy(alpha = 0.7f), RoundedCornerShape(9.dp)) else Modifier)
                            .clickable { act.selectAspect(o.key) }
                            .padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(o.label, color = if (o.selected) Color.White else TMuted, fontSize = 13.sp, fontWeight = if (o.selected) FontWeight.Bold else FontWeight.Medium)
                    }
                }
            }
        }
        item {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Zoom", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                    Text("Crop the black bars, or shrink the picture", color = TMuted, fontSize = 12.sp)
                }
                TCircleBtn(Icons.Filled.Remove, act.zoomMinus)
                Text("${s.zoomPct}%", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.padding(horizontal = 12.dp))
                TCircleBtn(Icons.Filled.Add, act.zoomPlus)
            }
        }
        if (s.enhance.isNotEmpty()) {
            item { TSection("VIDEO ENHANCE") }
            item {
                val a4kMode = Anime4kState.mode
                val a4kLabel = if (a4kMode == Anime4kMode.OFF) "Off" else "${a4kMode.label} (${Anime4kState.intensityPct}%)"
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(tSelBg())
                        .border(1.dp, ac.copy(alpha = if (a4kMode != Anime4kMode.OFF) 0.85f else 0.45f), RoundedCornerShape(14.dp))
                        .clickable {
                            onCloseSheet()
                            act.selectEnhance(-3)
                        }
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = ac, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Anime4K Upscale", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                        Text(
                            "Shader: $a4kLabel · Restore, Deblur, Ghibli & Compare",
                            color = TMuted,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (a4kMode != Anime4kMode.OFF) ac else Color(0x33FFFFFF))
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    ) {
                        Text(
                            if (a4kMode != Anime4kMode.OFF) "On" else "Open",
                            color = if (a4kMode != Anime4kMode.OFF) tOnAccent() else Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
            item {
                val activeLabel = s.enhance.firstOrNull { it.selected }?.label ?: "Natural"
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(tSelBg())
                        .border(1.dp, ac.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                        .clickable {
                            onCloseSheet()
                            act.selectEnhance(-2)
                        }
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Filled.Tune, contentDescription = null, tint = ac, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text("FX Studio", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                        Text(
                            "Active: $activeLabel · Visual looks, compare & sliders",
                            color = TMuted,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .background(ac)
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    ) {
                        Text("Open", color = tOnAccent(), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            items(s.enhance.size, key = { "e${s.enhance[it].key}" }) { i ->
                val opt = s.enhance[i]
                TRow(opt, onClick = { k ->
                    if (k == -1 || (opt.selected && opt.badge != null)) {
                        onCloseSheet()
                    }
                    act.selectEnhance(k)
                })
            }
        }
        item { TSection("PLAYBACK") }
        item {
            TRow(
                TOption(
                    label = "Captions",
                    sub = if (s.captionsOn) "On" else "Off",
                    badge = if (s.captionsOn) "On" else "Off",
                    selected = s.captionsOn,
                    key = -30,
                ),
                onClick = { act.toggleCaptions() },
            )
        }
        item {
            TRow(
                TOption(
                    label = "Picture in picture",
                    sub = "Pop the video out over other apps",
                    badge = null,
                    selected = false,
                    key = -31,
                ),
                onClick = { act.pip() },
                chevron = true,
            )
        }
        item {
            TRow(
                TOption(
                    label = "Rotate",
                    sub = "Cycle screen orientation",
                    badge = null,
                    selected = false,
                    key = -32,
                ),
                onClick = { act.rotate() },
                chevron = true,
            )
        }
        item {
            TRow(
                TOption(
                    label = "Stats",
                    sub = if (s.statsOn) "On — codec readout on the picture" else "Codec and buffer readout",
                    badge = if (s.statsOn) "On" else "Off",
                    selected = s.statsOn,
                    key = -33,
                ),
                onClick = { act.toggleStats() },
            )
        }
        item {
            TRow(
                TOption(
                    label = "Decoder",
                    sub = "Software / hardware decoder options",
                    badge = null,
                    selected = false,
                    key = -34,
                ),
                onClick = { act.openDecoder() },
                chevron = true,
            )
        }
    }
}
