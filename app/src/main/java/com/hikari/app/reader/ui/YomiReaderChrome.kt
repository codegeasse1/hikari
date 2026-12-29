@file:OptIn(ExperimentalMaterial3Api::class)

package com.hikari.app.reader.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Crop
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.ScreenRotation
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.SkipPrevious
import androidx.compose.material.icons.outlined.ViewComfy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import com.hikari.app.reader.GgufModelStatus
import com.hikari.app.reader.LocalGgufRuntime
import com.hikari.app.reader.MangaOrigLang
import com.hikari.app.reader.MangaTargetLang
import com.hikari.app.reader.MangaTranslateEngine
import com.hikari.app.reader.MangaTranslateRuntime
import com.hikari.app.reader.MangaTranslateSettings
import com.hikari.app.reader.MangaTranslateUi
import com.hikari.app.reader.OfflineLangModel
import com.hikari.app.ui.premium.isPremiumUi
import com.hikari.app.ui.premium.rememberPremiumPalette
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.hikari.app.reader.ReaderChapter
import com.hikari.app.reader.ReaderBg
import com.hikari.app.reader.ReaderFit
import com.hikari.app.reader.ReaderHideThreshold
import com.hikari.app.reader.ReaderMode
import com.hikari.app.reader.ReaderOrientation
import com.hikari.app.reader.TappingInvertMode
import com.hikari.app.reader.WebtoonScaleType
import com.hikari.app.tv.tvAdjust
import com.hikari.app.tv.tvToggle

private data class YomiPalette(
    val chromeBar: Color = Color(0xEA131324),
    val sheet: Color = Color(0xD40C0D16),
    val card: Color = Color(0x160D0F18),
    val rim: Color = Color(0x2EFFFFFF),
    val accent: Color = Color(0xFF9C93FF),
    val onAccent: Color = Color(0xFF141129),
    val onDark: Color = Color(0xFFF3F3FA),
    val muted: Color = Color(0xFFA2A2BC),
)

private val LocalYomiPalette = compositionLocalOf { YomiPalette() }

private val ChromeBarColor: Color @Composable get() = LocalYomiPalette.current.chromeBar
private val SheetColor: Color @Composable get() = LocalYomiPalette.current.sheet
private val CardColor: Color @Composable get() = LocalYomiPalette.current.card
private val RimColor: Color @Composable get() = LocalYomiPalette.current.rim
private val Accent: Color @Composable get() = LocalYomiPalette.current.accent
private val OnAccent: Color @Composable get() = LocalYomiPalette.current.onAccent
private val OnDark: Color @Composable get() = LocalYomiPalette.current.onDark
private val Muted: Color @Composable get() = LocalYomiPalette.current.muted

@Composable
fun YomiReaderChrome(
    visible: Boolean,
    mangaTitle: String,
    chapterTitle: String,
    bookmarked: Boolean,
    onToggleBookmarked: () -> Unit,
    onOpenInWebView: (() -> Unit)?,
    onReloadChapter: () -> Unit,
    onBack: () -> Unit,
    isWebtoon: Boolean,
    autoScroll: Boolean,
    autoScrollSpeedDp: Float,
    onToggleAutoScroll: () -> Unit,
    onAutoScrollSpeedChange: (Float) -> Unit,
    prevEnabled: Boolean,
    onPrevChapter: () -> Unit,
    nextEnabled: Boolean,
    onNextChapter: () -> Unit,
    currentPage: () -> Int,
    totalPages: () -> Int,
    onSeekPage: (Int) -> Unit,
    readerMode: ReaderMode,
    onSelectReaderMode: (ReaderMode) -> Unit,
    readerFit: ReaderFit,
    onSelectReaderFit: (ReaderFit) -> Unit,
    readerOrientation: ReaderOrientation,
    onSelectReaderOrientation: (ReaderOrientation) -> Unit,
    cropBorders: Boolean,
    onToggleCropBorders: () -> Unit,
    cropBordersPaged: Boolean,
    onToggleCropBordersPaged: () -> Unit,
    cropBordersContinuous: Boolean,
    onToggleCropBordersContinuous: () -> Unit,
    doubleTapZoom: Boolean,
    onToggleDoubleTapZoom: () -> Unit,
    pinchToZoom: Boolean,
    onTogglePinchToZoom: () -> Unit,
    tapToChangePages: Boolean,
    onToggleTapToChangePages: () -> Unit,
    webtoonSidePadding: Int,
    onWebtoonSidePaddingChange: (Int) -> Unit,
    webtoonNavigationMode: Int,
    onWebtoonNavigationModeChange: (Int) -> Unit,
    webtoonNavInverted: TappingInvertMode,
    onWebtoonNavInvertedChange: (TappingInvertMode) -> Unit,
    webtoonSmallerTapZone: Boolean,
    onToggleWebtoonSmallerTapZone: () -> Unit,
    webtoonScaleType: WebtoonScaleType,
    onWebtoonScaleTypeChange: (WebtoonScaleType) -> Unit,
    longStripGapSmartScale: Boolean,
    onToggleLongStripGapSmartScale: () -> Unit,
    webtoonDisableZoomOut: Boolean,
    onToggleWebtoonDisableZoomOut: () -> Unit,
    webtoonPageTransitions: Boolean,
    onToggleWebtoonPageTransitions: () -> Unit,
    webtoonSmoothAutoScroll: Boolean,
    onToggleWebtoonSmoothAutoScroll: () -> Unit,
    alwaysDecodeLongStripWithSSIV: Boolean,
    onToggleAlwaysDecodeLongStripWithSSIV: () -> Unit,
    continuousVerticalTappingByPage: Boolean,
    onToggleContinuousVerticalTappingByPage: () -> Unit,
    readerHideThreshold: ReaderHideThreshold,
    onReaderHideThresholdChange: (ReaderHideThreshold) -> Unit,
    doubleTapAnimDuration: Int,
    onDoubleTapAnimDurationChange: (Int) -> Unit,
    showReadingMode: Boolean,
    onToggleShowReadingMode: () -> Unit,
    customBrightness: Boolean,
    onToggleCustomBrightness: () -> Unit,
    customBrightnessValue: Int,
    onCustomBrightnessValueChange: (Int) -> Unit,
    colorFilter: Boolean,
    onToggleColorFilter: () -> Unit,
    colorFilterValue: Int,
    onColorFilterValueChange: (Int) -> Unit,
    colorFilterMode: Int,
    onColorFilterModeChange: (Int) -> Unit,
    grayscale: Boolean,
    onToggleGrayscale: () -> Unit,
    invertedColors: Boolean,
    onToggleInvertedColors: () -> Unit,
    imageEnhance: Boolean,
    onToggleImageEnhance: () -> Unit,
    readerBg: ReaderBg,
    onSelectReaderBg: (ReaderBg) -> Unit,
    showPageNumber: Boolean,
    onToggleShowPageNumber: () -> Unit,
    keepScreenOn: Boolean,
    onToggleKeepScreenOn: () -> Unit,
    webtoonFade: Boolean,
    onToggleWebtoonFade: () -> Unit,
    readerQuality: Int,
    onSelectReaderQuality: (Int) -> Unit,
    onResetSettings: () -> Unit,
    seriesOverrideEnabled: Boolean,
    onToggleSeriesOverride: () -> Unit,
    translateUi: MangaTranslateUi,
    chapters: List<ReaderChapter>,
    activeChapterId: String,
    /** Dedup-aware index of the chapter being read (see MangaReaderScreen):
     *  the sheet opens scrolled to it instead of chapter 1. */
    initialChapterIndex: Int = -1,
    onSelectChapter: (String) -> Unit,
    chapterCoverModel: Any? = null,
    chapterDownloaded: Boolean = false,
    chapterDownloading: Boolean = false,
    onDownloadChapter: (() -> Unit)? = null,
    onSavePage: (() -> Unit)? = null,
    offlineChapterIds: Set<String> = emptySet(),
    volumeKeyNav: Boolean = false,
    onToggleVolumeKeyNav: () -> Unit = {},
    showReadingHud: Boolean = true,
    onToggleShowReadingHud: () -> Unit = {},
    showClockAndBattery: Boolean = true,
    onToggleShowClockAndBattery: () -> Unit = {},
    onApplyColorPreset: (Boolean, Int, Int) -> Unit = { _, _, _ -> },
    modifier: Modifier = Modifier,
) {
    val yomiPal = if (com.hikari.app.ui.theme.isExpressiveUi()) {
        val cs = MaterialTheme.colorScheme
        val isDark = com.hikari.app.ui.theme.ExpressiveRuntimePalette.isDark
        val bar = if (isDark) cs.surfaceContainerLow.copy(alpha = 0.94f) else Color(0xEB151412)
        val sheet = if (isDark) cs.surfaceContainer.copy(alpha = 0.94f) else Color(0xE61C1A18)
        val card = if (isDark) cs.surfaceContainerHigh.copy(alpha = 0.72f) else Color(0x24FFFFFF)
        val rim = if (isDark) cs.outlineVariant.copy(alpha = 0.45f) else Color(0x28FFFFFF)
        val ac = if (isDark) cs.primary else Color(com.hikari.app.ui.theme.ExpressiveRuntimePalette.cinemaPrimary())
        val onAc = if (isDark) cs.onPrimary else Color(com.hikari.app.ui.theme.ExpressiveRuntimePalette.cinemaOnPrimary())
        val onDk = if (isDark) cs.onSurface else Color(0xFFF4F1EE)
        val mut = if (isDark) cs.onSurfaceVariant else Color(0xFFB8B2AC)
        remember(bar, sheet, card, rim, ac, onAc, onDk, mut) {
            YomiPalette(
                chromeBar = bar,
                sheet = sheet,
                card = card,
                rim = rim,
                accent = ac,
                onAccent = onAc,
                onDark = onDk,
                muted = mut,
            )
        }
    } else if (isPremiumUi()) {
        val p = rememberPremiumPalette()
        remember(p.accentStart, p.isAmoled, p.accentRim) {
            YomiPalette(
                chromeBar = if (p.isAmoled) Color(0xEB0A0B12) else Color(0xEA131324),
                sheet = if (p.isAmoled) Color(0xD808090F) else Color(0xD40C0D16),
                card = if (p.isAmoled) Color(0x140A0C14) else Color(0x1810121E),
                rim = Color(0x2EFFFFFF),
                accent = Color(0xFF9C93FF),
                onAccent = Color(0xFF141129),
                onDark = Color(0xFFF3F3FA),
                muted = Color(0xFFA2A2BC),
            )
        }
    } else {
        remember { YomiPalette() }
    }

    var showSettings by remember { mutableStateOf(false) }
    var settingsTab by remember { mutableIntStateOf(0) }
    var showModeDialog by remember { mutableStateOf(false) }
    var showOrientationDialog by remember { mutableStateOf(false) }
    var showChapterList by remember { mutableStateOf(false) }
    var autoScrollExpanded by remember { mutableStateOf(false) }
    LaunchedEffect(visible) {
        if (!visible) autoScrollExpanded = false
    }

    val activeCrop = when (readerMode) {
        ReaderMode.WEBTOON -> cropBorders
        ReaderMode.WEBTOON_GAPS -> cropBordersContinuous
        else -> cropBordersPaged
    }
    val activeToggleCrop = when (readerMode) {
        ReaderMode.WEBTOON -> onToggleCropBorders
        ReaderMode.WEBTOON_GAPS -> onToggleCropBordersContinuous
        else -> onToggleCropBordersPaged
    }

    CompositionLocalProvider(LocalYomiPalette provides yomiPal) {
    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            AnimatedVisibility(
                visible = visible,
                enter = slideInVertically { -it } + fadeIn(),
                exit = slideOutVertically { -it } + fadeOut(),
            ) {
                TopReaderBar(
                    mangaTitle = mangaTitle,
                    chapterTitle = chapterTitle,
                    bookmarked = bookmarked,
                    onToggleBookmarked = onToggleBookmarked,
                    onOpenInWebView = onOpenInWebView,
                    onReloadChapter = onReloadChapter,
                    onBack = onBack,
                    isWebtoon = isWebtoon,
                    autoScroll = autoScroll,
                    autoScrollSpeedDp = autoScrollSpeedDp,
                    onToggleAutoScroll = onToggleAutoScroll,
                    onAutoScrollSpeedChange = onAutoScrollSpeedChange,
                    autoScrollExpanded = autoScrollExpanded,
                    onToggleExpand = { autoScrollExpanded = !autoScrollExpanded },
                    chapterDownloaded = chapterDownloaded,
                    chapterDownloading = chapterDownloading,
                    onDownloadChapter = onDownloadChapter,
                    onSavePage = onSavePage,
                    translateEnabled = translateUi.enabled,
                    onOpenTranslateStudio = {
                        settingsTab = 1
                        showSettings = true
                    },
                    onRetranslate = translateUi.onRetranslate,
                )
            }

            Spacer(Modifier.weight(1f))

            AnimatedVisibility(
                visible = visible,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ChapterNavigatorPill(
                        prevEnabled = prevEnabled,
                        onPrevChapter = onPrevChapter,
                        nextEnabled = nextEnabled,
                        onNextChapter = onNextChapter,
                        currentPage = currentPage,
                        totalPages = totalPages,
                        onSeekPage = onSeekPage,
                        showPageNumber = showPageNumber,
                    )
                    BottomReaderBar(
                        showReadingModeButton = showReadingMode,
                        onClickReadingMode = { showModeDialog = true },
                        onClickOrientation = { showOrientationDialog = true },
                        cropEnabled = activeCrop,
                        onClickCropBorder = activeToggleCrop,
                        translateEnabled = translateUi.enabled,
                        onClickTranslate = translateUi.onToggle,
                        onClickChapterList = { showChapterList = true },
                        enhanceEnabled = imageEnhance,
                        onClickEnhance = onToggleImageEnhance,
                        onClickSettings = { showSettings = true },
                    )
                }
            }
        }

        if (showSettings) {
            ReaderSettingsSheet(
                initialTab = settingsTab,
                onTabChange = { settingsTab = it },
                onDismiss = { showSettings = false },
                readerMode = readerMode,
                onSelectReaderMode = onSelectReaderMode,
                readerFit = readerFit,
                onSelectReaderFit = onSelectReaderFit,
                readerOrientation = readerOrientation,
                onSelectReaderOrientation = onSelectReaderOrientation,
                readerBg = readerBg,
                onSelectReaderBg = onSelectReaderBg,
                showPageNumber = showPageNumber,
                onToggleShowPageNumber = onToggleShowPageNumber,
                keepScreenOn = keepScreenOn,
                onToggleKeepScreenOn = onToggleKeepScreenOn,
                showReadingMode = showReadingMode,
                onToggleShowReadingMode = onToggleShowReadingMode,
                webtoonFade = webtoonFade,
                onToggleWebtoonFade = onToggleWebtoonFade,
                readerQuality = readerQuality,
                onSelectReaderQuality = onSelectReaderQuality,
                cropBorders = cropBorders,
                onToggleCropBorders = onToggleCropBorders,
                cropBordersPaged = cropBordersPaged,
                onToggleCropBordersPaged = onToggleCropBordersPaged,
                cropBordersContinuous = cropBordersContinuous,
                onToggleCropBordersContinuous = onToggleCropBordersContinuous,
                doubleTapZoom = doubleTapZoom,
                onToggleDoubleTapZoom = onToggleDoubleTapZoom,
                pinchToZoom = pinchToZoom,
                onTogglePinchToZoom = onTogglePinchToZoom,
                tapToChangePages = tapToChangePages,
                onToggleTapToChangePages = onToggleTapToChangePages,
                webtoonSidePadding = webtoonSidePadding,
                onWebtoonSidePaddingChange = onWebtoonSidePaddingChange,
                webtoonNavigationMode = webtoonNavigationMode,
                onWebtoonNavigationModeChange = onWebtoonNavigationModeChange,
                webtoonNavInverted = webtoonNavInverted,
                onWebtoonNavInvertedChange = onWebtoonNavInvertedChange,
                webtoonSmallerTapZone = webtoonSmallerTapZone,
                onToggleWebtoonSmallerTapZone = onToggleWebtoonSmallerTapZone,
                webtoonScaleType = webtoonScaleType,
                onWebtoonScaleTypeChange = onWebtoonScaleTypeChange,
                longStripGapSmartScale = longStripGapSmartScale,
                onToggleLongStripGapSmartScale = onToggleLongStripGapSmartScale,
                webtoonDisableZoomOut = webtoonDisableZoomOut,
                onToggleWebtoonDisableZoomOut = onToggleWebtoonDisableZoomOut,
                webtoonPageTransitions = webtoonPageTransitions,
                onToggleWebtoonPageTransitions = onToggleWebtoonPageTransitions,
                webtoonSmoothAutoScroll = webtoonSmoothAutoScroll,
                onToggleWebtoonSmoothAutoScroll = onToggleWebtoonSmoothAutoScroll,
                alwaysDecodeLongStripWithSSIV = alwaysDecodeLongStripWithSSIV,
                onToggleAlwaysDecodeLongStripWithSSIV = onToggleAlwaysDecodeLongStripWithSSIV,
                continuousVerticalTappingByPage = continuousVerticalTappingByPage,
                onToggleContinuousVerticalTappingByPage = onToggleContinuousVerticalTappingByPage,
                readerHideThreshold = readerHideThreshold,
                onReaderHideThresholdChange = onReaderHideThresholdChange,
                doubleTapAnimDuration = doubleTapAnimDuration,
                onDoubleTapAnimDurationChange = onDoubleTapAnimDurationChange,
                customBrightness = customBrightness,
                onToggleCustomBrightness = onToggleCustomBrightness,
                customBrightnessValue = customBrightnessValue,
                onCustomBrightnessValueChange = onCustomBrightnessValueChange,
                colorFilter = colorFilter,
                onToggleColorFilter = onToggleColorFilter,
                colorFilterValue = colorFilterValue,
                onColorFilterValueChange = onColorFilterValueChange,
                colorFilterMode = colorFilterMode,
                onColorFilterModeChange = onColorFilterModeChange,
                grayscale = grayscale,
                onToggleGrayscale = onToggleGrayscale,
                invertedColors = invertedColors,
                onToggleInvertedColors = onToggleInvertedColors,
                autoScroll = autoScroll,
                autoScrollSpeedDp = autoScrollSpeedDp,
                onToggleAutoScroll = onToggleAutoScroll,
                onAutoScrollSpeedChange = onAutoScrollSpeedChange,
                onResetSettings = onResetSettings,
                seriesOverrideEnabled = seriesOverrideEnabled,
                onToggleSeriesOverride = onToggleSeriesOverride,
                translateUi = translateUi,
                volumeKeyNav = volumeKeyNav,
                onToggleVolumeKeyNav = onToggleVolumeKeyNav,
                showReadingHud = showReadingHud,
                onToggleShowReadingHud = onToggleShowReadingHud,
                showClockAndBattery = showClockAndBattery,
                onToggleShowClockAndBattery = onToggleShowClockAndBattery,
                onApplyColorPreset = onApplyColorPreset,
            )
        }

        if (showModeDialog) {
            ReadingModeDialog(
                onDismiss = { showModeDialog = false },
                readerMode = readerMode,
                onSelectReaderMode = onSelectReaderMode,
            )
        }

        if (showOrientationDialog) {
            OrientationDialog(
                onDismiss = { showOrientationDialog = false },
                readerOrientation = readerOrientation,
                onSelectReaderOrientation = onSelectReaderOrientation,
            )
        }

        if (showChapterList) {
            ChapterListSheet(
                onDismiss = { showChapterList = false },
                chapters = chapters,
                activeChapterId = activeChapterId,
                initialChapterIndex = initialChapterIndex,
                onSelectChapter = onSelectChapter,
                chapterCoverModel = chapterCoverModel,
                offlineChapterIds = offlineChapterIds,
            )
        }
    }
    }
}

@Composable
private fun TopReaderBar(
    mangaTitle: String,
    chapterTitle: String,
    bookmarked: Boolean,
    onToggleBookmarked: () -> Unit,
    onOpenInWebView: (() -> Unit)?,
    onReloadChapter: () -> Unit,
    onBack: () -> Unit,
    isWebtoon: Boolean,
    autoScroll: Boolean,
    autoScrollSpeedDp: Float,
    onToggleAutoScroll: () -> Unit,
    onAutoScrollSpeedChange: (Float) -> Unit,
    autoScrollExpanded: Boolean,
    onToggleExpand: () -> Unit,
    chapterDownloaded: Boolean,
    chapterDownloading: Boolean,
    onDownloadChapter: (() -> Unit)?,
    onSavePage: (() -> Unit)?,
    translateEnabled: Boolean,
    onOpenTranslateStudio: () -> Unit,
    onRetranslate: () -> Unit,
) {
    Surface(
        color = ChromeBarColor,
        contentColor = OnDark,
        shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp),
        border = BorderStroke(0.8.dp, RimColor),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("reader_back_button"),
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = OnDark)
                }
                Column(Modifier.weight(1f).padding(end = 6.dp)) {
                    Text(
                        text = mangaTitle,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = OnDark,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = chapterTitle,
                        style = MaterialTheme.typography.bodySmall.copy(color = Muted),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                // Sleek pill toggle for Translation Studio without cramping the title
                Surface(
                    onClick = onOpenTranslateStudio,
                    shape = CircleShape,
                    color = if (translateEnabled) Accent.copy(alpha = 0.26f) else Color.White.copy(alpha = 0.06f),
                    border = BorderStroke(
                        1.dp,
                        if (translateEnabled) Accent.copy(alpha = 0.85f) else RimColor,
                    ),
                    modifier = Modifier.padding(end = 4.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            Icons.Filled.Translate,
                            contentDescription = "Translation studio",
                            tint = if (translateEnabled) Accent else OnDark,
                            modifier = Modifier.size(15.dp),
                        )
                        if (translateEnabled) {
                            Text(
                                text = "ON",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = Accent,
                                ),
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
                if (onDownloadChapter != null) {
                    IconButton(onClick = onDownloadChapter) {
                        if (chapterDownloading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = Accent,
                            )
                        } else {
                            Icon(
                                imageVector = if (chapterDownloaded) Icons.Filled.DownloadDone else Icons.Filled.Download,
                                contentDescription = if (chapterDownloaded) "Downloaded" else "Download chapter",
                                tint = if (chapterDownloaded) Accent else OnDark,
                            )
                        }
                    }
                }
                IconButton(onClick = onToggleBookmarked) {
                    Icon(
                        imageVector = if (bookmarked) Icons.Outlined.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = if (bookmarked) "Remove bookmark" else "Bookmark",
                        tint = if (bookmarked) Accent else OnDark,
                    )
                }
                var overflowOpen by remember { mutableStateOf(false) }
                Box {
                    IconButton(onClick = { overflowOpen = true }) {
                        Icon(Icons.Filled.MoreVert, contentDescription = "More", tint = OnDark)
                    }
                    DropdownMenu(expanded = overflowOpen, onDismissRequest = { overflowOpen = false }) {
                        onSavePage?.let { save ->
                            DropdownMenuItem(
                                text = { Text("Save current page") },
                                leadingIcon = { Icon(Icons.Filled.SaveAlt, contentDescription = null) },
                                onClick = {
                                    overflowOpen = false
                                    save()
                                },
                            )
                        }
                        if (translateEnabled) {
                            DropdownMenuItem(
                                text = { Text("Re-translate chapter") },
                                leadingIcon = { Icon(Icons.Filled.Translate, contentDescription = null) },
                                onClick = {
                                    overflowOpen = false
                                    onRetranslate()
                                },
                            )
                        }
                        onOpenInWebView?.let { open ->
                            DropdownMenuItem(
                                text = { Text("Open in WebView") },
                                leadingIcon = { Icon(Icons.Outlined.Public, contentDescription = null) },
                                onClick = {
                                    overflowOpen = false
                                    open()
                                },
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Reload chapter") },
                            leadingIcon = { Icon(Icons.Outlined.Refresh, contentDescription = null) },
                            onClick = {
                                overflowOpen = false
                                onReloadChapter()
                            },
                        )
                    }
                }
            }

            if (isWebtoon) {
                AnimatedVisibility(
                    visible = autoScrollExpanded,
                    enter = expandVertically() + slideInVertically { -it / 2 },
                    exit = shrinkVertically() + slideOutVertically { -it / 2 },
                ) {
                    AutoScrollControlsPanel(
                        autoScroll = autoScroll,
                        autoScrollSpeedDp = autoScrollSpeedDp,
                        onToggleAutoScroll = onToggleAutoScroll,
                        onAutoScrollSpeedChange = onAutoScrollSpeedChange,
                    )
                }
                Box(
                    modifier = Modifier.fillMaxWidth().height(26.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    IconButton(onClick = onToggleExpand, modifier = Modifier.size(26.dp)) {
                        Icon(
                            imageVector = if (autoScrollExpanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                            contentDescription = if (autoScrollExpanded) "Collapse auto-scroll" else "Expand auto-scroll",
                            tint = OnDark.copy(alpha = 0.7f),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AutoScrollControlsPanel(
    autoScroll: Boolean,
    autoScrollSpeedDp: Float,
    onToggleAutoScroll: () -> Unit,
    onAutoScrollSpeedChange: (Float) -> Unit,
) {
    // Nekoread stores the speed in dp/s (20..200); the slider shows yomi's 1..100 scale.
    val sliderValue = remember(autoScrollSpeedDp) {
        ((autoScrollSpeedDp - 20f) / 180f * 99f + 1f).coerceIn(1f, 100f)
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Auto-scroll speed",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold, color = Accent),
            )
            Text(
                text = "${autoScrollSpeedDp.toInt()} dp/s",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold, color = OnDark),
                modifier = Modifier
                    .clip(CircleShape)
                    .background(OnDark.copy(alpha = 0.10f))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }

        Slider(
            value = sliderValue,
            onValueChange = { v -> onAutoScrollSpeedChange((v - 1f) / 99f * 180f + 20f) },
            valueRange = 1f..100f,
            colors = sliderAccentColors(),
            modifier = Modifier
                .fillMaxWidth()
                .tvAdjust { delta ->
                    // One 99th of the range per press — see [Modifier.tvAdjust].
                    val nv = (sliderValue + delta).coerceIn(1f, 100f)
                    onAutoScrollSpeedChange((nv - 1f) / 99f * 180f + 20f)
                },
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(if (autoScroll) Accent else Accent.copy(alpha = 0.18f))
                .clickable { onToggleAutoScroll() }
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = if (autoScroll) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                contentDescription = null,
                tint = if (autoScroll) OnAccent else Accent,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (autoScroll) "Pause" else "Start",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.SemiBold,
                    color = if (autoScroll) OnAccent else Accent,
                ),
            )
        }
    }
}

@Composable
private fun ChapterNavigatorPill(
    prevEnabled: Boolean,
    onPrevChapter: () -> Unit,
    nextEnabled: Boolean,
    onNextChapter: () -> Unit,
    currentPage: () -> Int,
    totalPages: () -> Int,
    onSeekPage: (Int) -> Unit,
    showPageNumber: Boolean,
) {
    // Read the page state ONCE here, inside this composable's own scope: a page change then
    // invalidates only this pill (the enclosing chrome and the whole reader screen stay put).
    val curPage = currentPage()
    val pageCount = totalPages().coerceAtLeast(1)
    // The page the user just picked. A tap or drag on the slider only ASKS the reader to go
    // there — the reader reports the new page back once its scroll has settled, so the knob used
    // to stay on the old page (and "sync" only after the next manual scroll). Holding the chosen
    // page until the reader reports it makes the bar land under the finger instantly; the timer
    // gives up after a moment in case the reader settles on a different page (a webtoon jumping
    // to a nearby one), so the bar can never lie for long.
    var pendingPage by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(curPage, pendingPage) {
        val target = pendingPage
        if (target != null && curPage == target) pendingPage = null
    }
    LaunchedEffect(pendingPage) {
        if (pendingPage != null) {
            delay(900)
            pendingPage = null
        }
    }
    val shownPage = (pendingPage ?: curPage).coerceIn(1, pageCount)
    val buttonColors = IconButtonDefaults.filledIconButtonColors(
        containerColor = ChromeBarColor,
        disabledContainerColor = ChromeBarColor.copy(alpha = 0.72f),
        contentColor = OnDark,
        disabledContentColor = Muted.copy(alpha = 0.45f),
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .wrapContentWidth(Alignment.CenterHorizontally)
            .height(52.dp)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FilledIconButton(
            onClick = onPrevChapter,
            enabled = prevEnabled,
            colors = buttonColors,
            modifier = Modifier
                .size(46.dp)
                .border(0.8.dp, RimColor, CircleShape),
        ) {
            Icon(Icons.Outlined.SkipPrevious, contentDescription = "Previous chapter")
        }
        Row(
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .clip(CircleShape)
                .background(ChromeBarColor)
                .border(0.8.dp, RimColor, CircleShape)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (showPageNumber) {
                Box(contentAlignment = Alignment.CenterEnd) {
                    Text(
                        text = "$curPage",
                        style = MaterialTheme.typography.bodyMedium.copy(color = OnDark),
                    )
                    // Occupies the space of the total count so the slider doesn't shift as the
                    // current page length changes.
                    Text(
                        text = "$pageCount",
                        color = Color.Transparent,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            Slider(
                value = shownPage.toFloat(),
                onValueChange = { v ->
                    val page = v.toInt().coerceIn(1, pageCount)
                    pendingPage = page
                    onSeekPage(page - 1)
                },
                valueRange = 1f..pageCount.toFloat(),
                colors = sliderAccentColors(),
                // One tick dot per page (yomi-style), so tapping/dragging shows exactly how far
                // the chapter's pages stretch and how much a jump skips.
                steps = (pageCount - 2).coerceAtLeast(0),
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 6.dp)
                    .testTag("reader_page_slider")
                    .tvAdjust { delta ->
                        // One page per press of the D-pad, through the same call
                        // a drag makes — see [Modifier.tvAdjust].
                        val page = (shownPage + delta).coerceIn(1, pageCount)
                        pendingPage = page
                        onSeekPage(page - 1)
                    },
            )
            if (showPageNumber) {
                Text(
                    text = "$pageCount",
                    style = MaterialTheme.typography.bodyMedium.copy(color = OnDark),
                )
            }
        }
        FilledIconButton(
            onClick = onNextChapter,
            enabled = nextEnabled,
            colors = buttonColors,
            modifier = Modifier
                .size(46.dp)
                .border(0.8.dp, RimColor, CircleShape),
        ) {
            Icon(Icons.Outlined.SkipNext, contentDescription = "Next chapter")
        }
    }
}

@Composable
private fun BottomReaderBar(
    showReadingModeButton: Boolean,
    onClickReadingMode: () -> Unit,
    onClickOrientation: () -> Unit,
    cropEnabled: Boolean,
    onClickCropBorder: () -> Unit,
    translateEnabled: Boolean,
    onClickTranslate: () -> Unit,
    onClickChapterList: () -> Unit,
    enhanceEnabled: Boolean,
    onClickEnhance: () -> Unit,
    onClickSettings: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                color = ChromeBarColor,
                shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
            )
            .border(
                width = 0.8.dp,
                color = RimColor,
                shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
            )
            .padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (showReadingModeButton) {
            IconButton(onClick = onClickReadingMode) {
                Icon(Icons.Outlined.ViewComfy, contentDescription = "Reading mode", tint = OnDark)
            }
        }
        IconButton(onClick = onClickOrientation) {
            Icon(Icons.Outlined.ScreenRotation, contentDescription = "Orientation", tint = OnDark)
        }
        IconButton(onClick = onClickCropBorder) {
            Icon(
                Icons.Outlined.Crop,
                contentDescription = "Crop borders",
                tint = if (cropEnabled) Accent else OnDark,
            )
        }
        IconButton(onClick = onClickTranslate) {
            Icon(
                Icons.Filled.Translate,
                contentDescription = "Toggle translate",
                tint = if (translateEnabled) Accent else OnDark,
            )
        }
        IconButton(onClick = onClickChapterList) {
            Icon(Icons.AutoMirrored.Filled.ViewList, contentDescription = "Chapter list", tint = OnDark)
        }
        IconButton(onClick = onClickEnhance) {
            Icon(
                Icons.Default.AutoAwesome,
                contentDescription = "Enhance image",
                tint = if (enhanceEnabled) Accent else OnDark,
            )
        }
        IconButton(onClick = onClickSettings) {
            Icon(Icons.Outlined.Settings, contentDescription = "Settings", tint = OnDark)
        }
    }
}

@Composable
private fun ReaderSettingsSheet(
    initialTab: Int = 0,
    onTabChange: (Int) -> Unit = {},
    onDismiss: () -> Unit,
    readerMode: ReaderMode,
    onSelectReaderMode: (ReaderMode) -> Unit,
    readerFit: ReaderFit,
    onSelectReaderFit: (ReaderFit) -> Unit,
    readerOrientation: ReaderOrientation,
    onSelectReaderOrientation: (ReaderOrientation) -> Unit,
    readerBg: ReaderBg,
    onSelectReaderBg: (ReaderBg) -> Unit,
    showPageNumber: Boolean,
    onToggleShowPageNumber: () -> Unit,
    keepScreenOn: Boolean,
    onToggleKeepScreenOn: () -> Unit,
    showReadingMode: Boolean,
    onToggleShowReadingMode: () -> Unit,
    webtoonFade: Boolean,
    onToggleWebtoonFade: () -> Unit,
    readerQuality: Int,
    onSelectReaderQuality: (Int) -> Unit,
    cropBorders: Boolean,
    onToggleCropBorders: () -> Unit,
    cropBordersPaged: Boolean,
    onToggleCropBordersPaged: () -> Unit,
    cropBordersContinuous: Boolean,
    onToggleCropBordersContinuous: () -> Unit,
    doubleTapZoom: Boolean,
    onToggleDoubleTapZoom: () -> Unit,
    pinchToZoom: Boolean,
    onTogglePinchToZoom: () -> Unit,
    tapToChangePages: Boolean,
    onToggleTapToChangePages: () -> Unit,
    webtoonSidePadding: Int,
    onWebtoonSidePaddingChange: (Int) -> Unit,
    webtoonNavigationMode: Int,
    onWebtoonNavigationModeChange: (Int) -> Unit,
    webtoonNavInverted: TappingInvertMode,
    onWebtoonNavInvertedChange: (TappingInvertMode) -> Unit,
    webtoonSmallerTapZone: Boolean,
    onToggleWebtoonSmallerTapZone: () -> Unit,
    webtoonScaleType: WebtoonScaleType,
    onWebtoonScaleTypeChange: (WebtoonScaleType) -> Unit,
    longStripGapSmartScale: Boolean,
    onToggleLongStripGapSmartScale: () -> Unit,
    webtoonDisableZoomOut: Boolean,
    onToggleWebtoonDisableZoomOut: () -> Unit,
    webtoonPageTransitions: Boolean,
    onToggleWebtoonPageTransitions: () -> Unit,
    webtoonSmoothAutoScroll: Boolean,
    onToggleWebtoonSmoothAutoScroll: () -> Unit,
    alwaysDecodeLongStripWithSSIV: Boolean,
    onToggleAlwaysDecodeLongStripWithSSIV: () -> Unit,
    continuousVerticalTappingByPage: Boolean,
    onToggleContinuousVerticalTappingByPage: () -> Unit,
    readerHideThreshold: ReaderHideThreshold,
    onReaderHideThresholdChange: (ReaderHideThreshold) -> Unit,
    doubleTapAnimDuration: Int,
    onDoubleTapAnimDurationChange: (Int) -> Unit,
    customBrightness: Boolean,
    onToggleCustomBrightness: () -> Unit,
    customBrightnessValue: Int,
    onCustomBrightnessValueChange: (Int) -> Unit,
    colorFilter: Boolean,
    onToggleColorFilter: () -> Unit,
    colorFilterValue: Int,
    onColorFilterValueChange: (Int) -> Unit,
    colorFilterMode: Int,
    onColorFilterModeChange: (Int) -> Unit,
    grayscale: Boolean,
    onToggleGrayscale: () -> Unit,
    invertedColors: Boolean,
    onToggleInvertedColors: () -> Unit,
    autoScroll: Boolean,
    autoScrollSpeedDp: Float,
    onToggleAutoScroll: () -> Unit,
    onAutoScrollSpeedChange: (Float) -> Unit,
    onResetSettings: () -> Unit,
    seriesOverrideEnabled: Boolean,
    onToggleSeriesOverride: () -> Unit,
    translateUi: MangaTranslateUi,
    volumeKeyNav: Boolean = false,
    onToggleVolumeKeyNav: () -> Unit = {},
    showReadingHud: Boolean = true,
    onToggleShowReadingHud: () -> Unit = {},
    showClockAndBattery: Boolean = true,
    onToggleShowClockAndBattery: () -> Unit = {},
    onApplyColorPreset: (Boolean, Int, Int) -> Unit = { _, _, _ -> },
) {
    var tab by remember(initialTab) { mutableStateOf(initialTab.coerceIn(0, 3)) }
    val tabs = listOf(
        "Reader" to 0.95f,
        "Translate" to 1.25f,
        "Color" to 0.85f,
        "Controls" to 1.1f,
    )
    val sheetMaxHeight = (LocalConfiguration.current.screenHeightDp * 0.66f).dp

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SheetColor,
        contentColor = OnDark,
        scrimColor = Color(0x66000000),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        // Enclosed rounded-pill segmented tab switcher with generous width so NO label truncates
        Surface(
            shape = CircleShape,
            color = Color.White.copy(alpha = 0.04f),
            border = BorderStroke(1.dp, RimColor),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                tabs.forEachIndexed { index, (title, w) ->
                    val selected = tab == index
                    Surface(
                        onClick = { tab = index; onTabChange(index) },
                        shape = CircleShape,
                        color = if (selected) Accent.copy(alpha = 0.28f) else Color.Transparent,
                        border = if (selected) BorderStroke(1.dp, Accent.copy(alpha = 0.45f)) else null,
                        modifier = Modifier.weight(w),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 9.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = title,
                                maxLines = 1,
                                softWrap = false,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = 12.5.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) OnDark else Muted,
                                ),
                            )
                        }
                    }
                }
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = sheetMaxHeight)
                .padding(top = 8.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            when (tab) {
                0 -> SettingsReadingModeTab(
                    readerMode = readerMode,
                    onSelectReaderMode = onSelectReaderMode,
                    readerFit = readerFit,
                    onSelectReaderFit = onSelectReaderFit,
                    seriesOverrideEnabled = seriesOverrideEnabled,
                    onToggleSeriesOverride = onToggleSeriesOverride,
                    cropBorders = cropBorders,
                    onToggleCropBorders = onToggleCropBorders,
                    cropBordersPaged = cropBordersPaged,
                    onToggleCropBordersPaged = onToggleCropBordersPaged,
                    cropBordersContinuous = cropBordersContinuous,
                    onToggleCropBordersContinuous = onToggleCropBordersContinuous,
                    doubleTapZoom = doubleTapZoom,
                    onToggleDoubleTapZoom = onToggleDoubleTapZoom,
                    pinchToZoom = pinchToZoom,
                    onTogglePinchToZoom = onTogglePinchToZoom,
                    tapToChangePages = tapToChangePages,
                    onToggleTapToChangePages = onToggleTapToChangePages,
                    webtoonSidePadding = webtoonSidePadding,
                    onWebtoonSidePaddingChange = onWebtoonSidePaddingChange,
                    webtoonNavigationMode = webtoonNavigationMode,
                    onWebtoonNavigationModeChange = onWebtoonNavigationModeChange,
                    webtoonNavInverted = webtoonNavInverted,
                    onWebtoonNavInvertedChange = onWebtoonNavInvertedChange,
                    webtoonSmallerTapZone = webtoonSmallerTapZone,
                    onToggleWebtoonSmallerTapZone = onToggleWebtoonSmallerTapZone,
                    webtoonScaleType = webtoonScaleType,
                    onWebtoonScaleTypeChange = onWebtoonScaleTypeChange,
                    longStripGapSmartScale = longStripGapSmartScale,
                    onToggleLongStripGapSmartScale = onToggleLongStripGapSmartScale,
                    webtoonDisableZoomOut = webtoonDisableZoomOut,
                    onToggleWebtoonDisableZoomOut = onToggleWebtoonDisableZoomOut,
                    webtoonPageTransitions = webtoonPageTransitions,
                    onToggleWebtoonPageTransitions = onToggleWebtoonPageTransitions,
                    webtoonSmoothAutoScroll = webtoonSmoothAutoScroll,
                    onToggleWebtoonSmoothAutoScroll = onToggleWebtoonSmoothAutoScroll,
                    alwaysDecodeLongStripWithSSIV = alwaysDecodeLongStripWithSSIV,
                    onToggleAlwaysDecodeLongStripWithSSIV = onToggleAlwaysDecodeLongStripWithSSIV,
                    continuousVerticalTappingByPage = continuousVerticalTappingByPage,
                    onToggleContinuousVerticalTappingByPage = onToggleContinuousVerticalTappingByPage,
                )
                1 -> TranslateDubSection(translateUi)
                2 -> SettingsColorTab(
                    readerBg = readerBg,
                    onSelectReaderBg = onSelectReaderBg,
                    customBrightness = customBrightness,
                    onToggleCustomBrightness = onToggleCustomBrightness,
                    customBrightnessValue = customBrightnessValue,
                    onCustomBrightnessValueChange = onCustomBrightnessValueChange,
                    colorFilter = colorFilter,
                    onToggleColorFilter = onToggleColorFilter,
                    colorFilterValue = colorFilterValue,
                    onColorFilterValueChange = onColorFilterValueChange,
                    colorFilterMode = colorFilterMode,
                    onColorFilterModeChange = onColorFilterModeChange,
                    grayscale = grayscale,
                    onToggleGrayscale = onToggleGrayscale,
                    invertedColors = invertedColors,
                    onToggleInvertedColors = onToggleInvertedColors,
                    onApplyColorPreset = onApplyColorPreset,
                )
                3 -> SettingsGeneralTab(
                    readerBg = readerBg,
                    onSelectReaderBg = onSelectReaderBg,
                    showPageNumber = showPageNumber,
                    onToggleShowPageNumber = onToggleShowPageNumber,
                    keepScreenOn = keepScreenOn,
                    onToggleKeepScreenOn = onToggleKeepScreenOn,
                    showReadingMode = showReadingMode,
                    onToggleShowReadingMode = onToggleShowReadingMode,
                    webtoonFade = webtoonFade,
                    onToggleWebtoonFade = onToggleWebtoonFade,
                    readerQuality = readerQuality,
                    onSelectReaderQuality = onSelectReaderQuality,
                    cropBorders = cropBorders,
                    onToggleCropBorders = onToggleCropBorders,
                    doubleTapZoom = doubleTapZoom,
                    onToggleDoubleTapZoom = onToggleDoubleTapZoom,
                    tapToChangePages = tapToChangePages,
                    onToggleTapToChangePages = onToggleTapToChangePages,
                    readerHideThreshold = readerHideThreshold,
                    onReaderHideThresholdChange = onReaderHideThresholdChange,
                    doubleTapAnimDuration = doubleTapAnimDuration,
                    onDoubleTapAnimDurationChange = onDoubleTapAnimDurationChange,
                    autoScroll = autoScroll,
                    autoScrollSpeedDp = autoScrollSpeedDp,
                    onToggleAutoScroll = onToggleAutoScroll,
                    onAutoScrollSpeedChange = onAutoScrollSpeedChange,
                    volumeKeyNav = volumeKeyNav,
                    onToggleVolumeKeyNav = onToggleVolumeKeyNav,
                    showReadingHud = showReadingHud,
                    onToggleShowReadingHud = onToggleShowReadingHud,
                    showClockAndBattery = showClockAndBattery,
                    onToggleShowClockAndBattery = onToggleShowClockAndBattery,
                )
            }
            Spacer(Modifier.height(14.dp))
        }
        HorizontalDivider(color = RimColor)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                onClick = onResetSettings,
                shape = CircleShape,
                color = Color.Transparent,
                border = BorderStroke(1.dp, RimColor),
            ) {
                Text(
                    text = "Reset defaults",
                    style = MaterialTheme.typography.labelMedium.copy(color = Accent, fontWeight = FontWeight.SemiBold),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                )
            }
            Surface(
                onClick = onDismiss,
                shape = CircleShape,
                color = Accent,
            ) {
                Text(
                    text = "Done",
                    style = MaterialTheme.typography.labelMedium.copy(color = OnAccent, fontWeight = FontWeight.Bold),
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 9.dp),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun ColumnScope.SettingsReadingModeTab(
    readerMode: ReaderMode,
    onSelectReaderMode: (ReaderMode) -> Unit,
    readerFit: ReaderFit,
    onSelectReaderFit: (ReaderFit) -> Unit,
    seriesOverrideEnabled: Boolean,
    onToggleSeriesOverride: () -> Unit,
    cropBorders: Boolean,
    onToggleCropBorders: () -> Unit,
    cropBordersPaged: Boolean,
    onToggleCropBordersPaged: () -> Unit,
    cropBordersContinuous: Boolean,
    onToggleCropBordersContinuous: () -> Unit,
    doubleTapZoom: Boolean,
    onToggleDoubleTapZoom: () -> Unit,
    pinchToZoom: Boolean,
    onTogglePinchToZoom: () -> Unit,
    tapToChangePages: Boolean,
    onToggleTapToChangePages: () -> Unit,
    webtoonSidePadding: Int,
    onWebtoonSidePaddingChange: (Int) -> Unit,
    webtoonNavigationMode: Int,
    onWebtoonNavigationModeChange: (Int) -> Unit,
    webtoonNavInverted: TappingInvertMode,
    onWebtoonNavInvertedChange: (TappingInvertMode) -> Unit,
    webtoonSmallerTapZone: Boolean,
    onToggleWebtoonSmallerTapZone: () -> Unit,
    webtoonScaleType: WebtoonScaleType,
    onWebtoonScaleTypeChange: (WebtoonScaleType) -> Unit,
    longStripGapSmartScale: Boolean,
    onToggleLongStripGapSmartScale: () -> Unit,
    webtoonDisableZoomOut: Boolean,
    onToggleWebtoonDisableZoomOut: () -> Unit,
    webtoonPageTransitions: Boolean,
    onToggleWebtoonPageTransitions: () -> Unit,
    webtoonSmoothAutoScroll: Boolean,
    onToggleWebtoonSmoothAutoScroll: () -> Unit,
    alwaysDecodeLongStripWithSSIV: Boolean,
    onToggleAlwaysDecodeLongStripWithSSIV: () -> Unit,
    continuousVerticalTappingByPage: Boolean,
    onToggleContinuousVerticalTappingByPage: () -> Unit,
) {
    SectionCard("For this series") {
        ToggleRow(
            label = "Apply to this manga only",
            subtitle = if (seriesOverrideEnabled) {
                "Editing settings for this series"
            } else {
                "Changes apply to every series"
            },
            checked = seriesOverrideEnabled,
            onCheckedChange = { onToggleSeriesOverride() },
        )
    }
    SectionCard("Reading mode") {
        val modes = listOf(
            "Paged left-to-right" to ReaderMode.LEFT_TO_RIGHT,
            "Paged right-to-left" to ReaderMode.RIGHT_TO_LEFT,
            "Paged vertical" to ReaderMode.VERTICAL,
            "Long strip" to ReaderMode.WEBTOON,
            "Long strip with gaps" to ReaderMode.WEBTOON_GAPS,
        )
        modes.chunked(2).forEach { rowModes ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 3.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                rowModes.forEach { (label, mode) ->
                    ModeCard(
                        selected = mode == readerMode,
                        label = label,
                        onClick = { onSelectReaderMode(mode) },
                        modifier = Modifier.weight(1f),
                    )
                }
                if (rowModes.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
    SectionCard("Page fit") {
        val fits = listOf(
            "Fit Screen" to ReaderFit.FIT,
            "Stretch" to ReaderFit.STRETCH,
            "Fit Width" to ReaderFit.FIT_WIDTH,
            "Fit Height" to ReaderFit.FIT_HEIGHT,
            "Original Size" to ReaderFit.ORIGINAL_SIZE,
            "Smart Fit" to ReaderFit.SMART_FIT,
        )
        fits.chunked(3).forEach { rowFits ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 3.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                rowFits.forEach { (label, fit) ->
                    ChoiceChip(
                        label = label,
                        selected = fit == readerFit,
                        onClick = { onSelectReaderFit(fit) },
                        modifier = Modifier.weight(1f),
                    )
                }
                repeat(3 - rowFits.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
    if (readerMode == ReaderMode.WEBTOON) {
        WebtoonSettingsSection(
            cropBorders = cropBorders,
            onToggleCropBorders = onToggleCropBorders,
            doubleTapZoom = doubleTapZoom,
            onToggleDoubleTapZoom = onToggleDoubleTapZoom,
            pinchToZoom = pinchToZoom,
            onTogglePinchToZoom = onTogglePinchToZoom,
            webtoonSidePadding = webtoonSidePadding,
            onWebtoonSidePaddingChange = onWebtoonSidePaddingChange,
            webtoonNavigationMode = webtoonNavigationMode,
            onWebtoonNavigationModeChange = onWebtoonNavigationModeChange,
            webtoonNavInverted = webtoonNavInverted,
            onWebtoonNavInvertedChange = onWebtoonNavInvertedChange,
            webtoonSmallerTapZone = webtoonSmallerTapZone,
            onToggleWebtoonSmallerTapZone = onToggleWebtoonSmallerTapZone,
            webtoonScaleType = webtoonScaleType,
            onWebtoonScaleTypeChange = onWebtoonScaleTypeChange,
            longStripGapSmartScale = longStripGapSmartScale,
            onToggleLongStripGapSmartScale = onToggleLongStripGapSmartScale,
            webtoonDisableZoomOut = webtoonDisableZoomOut,
            onToggleWebtoonDisableZoomOut = onToggleWebtoonDisableZoomOut,
            webtoonPageTransitions = webtoonPageTransitions,
            onToggleWebtoonPageTransitions = onToggleWebtoonPageTransitions,
            webtoonSmoothAutoScroll = webtoonSmoothAutoScroll,
            onToggleWebtoonSmoothAutoScroll = onToggleWebtoonSmoothAutoScroll,
            alwaysDecodeLongStripWithSSIV = alwaysDecodeLongStripWithSSIV,
            onToggleAlwaysDecodeLongStripWithSSIV = onToggleAlwaysDecodeLongStripWithSSIV,
        )
    }
    if (readerMode == ReaderMode.WEBTOON_GAPS) {
        SectionCard("Gaps") {
            ToggleRow(
                label = "Crop borders",
                checked = cropBordersContinuous,
                onCheckedChange = { onToggleCropBordersContinuous() },
            )
            ToggleRow(
                label = "Tap to change pages",
                subtitle = "Tap zones flip a page instead of scrolling",
                checked = continuousVerticalTappingByPage,
                onCheckedChange = { onToggleContinuousVerticalTappingByPage() },
            )
        }
    }
    if (readerMode == ReaderMode.LEFT_TO_RIGHT || readerMode == ReaderMode.RIGHT_TO_LEFT || readerMode == ReaderMode.VERTICAL) {
        SectionCard("Paged") {
            ToggleRow(
                label = "Crop borders",
                checked = cropBordersPaged,
                onCheckedChange = { onToggleCropBordersPaged() },
            )
            ToggleRow(
                label = "Tap to change pages",
                checked = tapToChangePages,
                onCheckedChange = { onToggleTapToChangePages() },
            )
        }
    }
}

@Composable
private fun ColumnScope.TranslateDubSection(t: MangaTranslateUi) {
    val scope = rememberCoroutineScope()
    var showOrig by remember { mutableStateOf(false) }
    var showTarget by remember { mutableStateOf(false) }
    var showOfflineModels by remember { mutableStateOf(false) }
    val st = t.settings
    val modelRev by MangaTranslateRuntime.modelRev().collectAsState()
    val ggufRev by LocalGgufRuntime.rev().collectAsState()
    var downloadedMlCount by remember { mutableIntStateOf(0) }
    LaunchedEffect(modelRev) {
        downloadedMlCount = runCatching {
            MangaTranslateRuntime.listOfflineModels().count { it.downloaded }
        }.getOrDefault(0)
    }
    val ggufStatuses = remember(ggufRev, st.customGgufUrl) {
        LocalGgufRuntime.listStatuses(st.customGgufUrl)
    }
    val activeGguf = remember(ggufStatuses, st.localModelId) {
        ggufStatuses.firstOrNull { it.spec.id == st.localModelId } ?: ggufStatuses.firstOrNull()
    }
    val modeIndex = when (t.engine) {
        MangaTranslateEngine.GOOGLE -> 0
        MangaTranslateEngine.LOCAL_LLM, MangaTranslateEngine.MLKIT -> 1
        else -> 2
    }

    SectionCard("Translate") {
        ToggleRow(
            label = "Translate manga pages",
            subtitle = "Auto-detect speech bubbles & translate on page",
            checked = t.enabled,
            onCheckedChange = { t.onToggle() },
        )

        // From <-> To capsule pickers
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                onClick = { showOrig = true },
                shape = RoundedCornerShape(16.dp),
                color = Color.White.copy(alpha = 0.05f),
                border = BorderStroke(1.dp, RimColor),
                modifier = Modifier.weight(1f),
            ) {
                Column(Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                    Text("From", style = MaterialTheme.typography.labelSmall.copy(color = Muted))
                    Text(
                        text = t.orig.label,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodyMedium.copy(color = OnDark, fontWeight = FontWeight.SemiBold),
                    )
                }
            }
            Surface(
                onClick = {
                    val matchedOrig = MangaOrigLang.entries.firstOrNull { it.code == t.target.code }
                    val matchedTarget = MangaTargetLang.entries.firstOrNull { it.code == t.orig.code }
                    if (matchedOrig != null && matchedTarget != null) {
                        t.onSaveSettings(st.copy(orig = matchedOrig, target = matchedTarget))
                    }
                },
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.07f),
                border = BorderStroke(1.dp, RimColor),
                modifier = Modifier.size(36.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("⇄", color = OnDark, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            }
            Surface(
                onClick = { showTarget = true },
                shape = RoundedCornerShape(16.dp),
                color = Color.White.copy(alpha = 0.05f),
                border = BorderStroke(1.dp, RimColor),
                modifier = Modifier.weight(1f),
            ) {
                Column(Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                    Text("To", style = MaterialTheme.typography.labelSmall.copy(color = Muted))
                    Text(
                        text = t.target.label,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodyMedium.copy(color = OnDark, fontWeight = FontWeight.SemiBold),
                    )
                }
            }
        }

        Text(
            text = "Translate with",
            style = MaterialTheme.typography.bodySmall.copy(color = Muted),
            modifier = Modifier.padding(start = 16.dp, top = 6.dp, bottom = 6.dp),
        )
        // 3-mode pill switcher: Online | On device | My AI key
        Surface(
            shape = CircleShape,
            color = Color.White.copy(alpha = 0.04f),
            border = BorderStroke(1.dp, RimColor),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                listOf("Online", "On device", "My AI key").forEachIndexed { idx, label ->
                    val sel = modeIndex == idx
                    Surface(
                        onClick = {
                            val nextEngine = when (idx) {
                                0 -> MangaTranslateEngine.GOOGLE
                                1 -> if (t.engine == MangaTranslateEngine.MLKIT) MangaTranslateEngine.MLKIT else MangaTranslateEngine.LOCAL_LLM
                                else -> if (t.engine.isAi) t.engine else MangaTranslateEngine.GEMINI
                            }
                            t.onEngine(nextEngine)
                        },
                        shape = CircleShape,
                        color = if (sel) Accent else Color.Transparent,
                        modifier = Modifier.weight(1f),
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 9.dp, horizontal = 6.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = label,
                                maxLines = 1,
                                softWrap = false,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                    color = if (sel) OnAccent else OnDark,
                                ),
                            )
                        }
                    }
                }
            }
        }

        if (modeIndex == 1) {
            Spacer(Modifier.height(10.dp))
            // Active On-device model card with "Change" button
            Surface(
                onClick = { showOfflineModels = true },
                shape = RoundedCornerShape(16.dp),
                color = Color.White.copy(alpha = 0.05f),
                border = BorderStroke(1.dp, RimColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        val headline = if (t.engine == MangaTranslateEngine.LOCAL_LLM) {
                            activeGguf?.spec?.name ?: "LFM 2.5 · 230M"
                        } else {
                            "ML Kit Language Packs ($downloadedMlCount ready)"
                        }
                        val detail = when {
                            t.engine == MangaTranslateEngine.LOCAL_LLM && !LocalGgufRuntime.isSupported64Bit() ->
                                "64-bit ARM64 needed for GGUF — tap Change for ML Kit"
                            t.engine == MangaTranslateEngine.LOCAL_LLM && activeGguf?.downloading == true ->
                                "Downloading… ${(activeGguf.progress * 100).toInt()}%"
                            t.engine == MangaTranslateEngine.LOCAL_LLM && activeGguf?.downloaded == true ->
                                "Runs on this phone. Nothing is sent anywhere."
                            t.engine == MangaTranslateEngine.LOCAL_LLM ->
                                "Tap Change to download LFM 2.5 / Qwen / Gemma (~146 MB+)"
                            else -> "Instant offline packs (~30 MB per language)"
                        }
                        Text(
                            text = headline,
                            style = MaterialTheme.typography.titleSmall.copy(color = OnDark, fontWeight = FontWeight.Bold),
                        )
                        Text(
                            text = detail,
                            style = MaterialTheme.typography.bodySmall.copy(color = Muted),
                        )
                        if (t.engine == MangaTranslateEngine.LOCAL_LLM && activeGguf?.downloading == true) {
                            Spacer(Modifier.height(4.dp))
                            LinearProgressIndicator(
                                progress = { activeGguf.progress },
                                color = Accent,
                                trackColor = Muted.copy(alpha = 0.25f),
                                modifier = Modifier.fillMaxWidth().height(4.dp).clip(CircleShape),
                            )
                        }
                    }
                    Surface(
                        onClick = { showOfflineModels = true },
                        shape = CircleShape,
                        color = Accent.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, Accent.copy(alpha = 0.5f)),
                    ) {
                        Text(
                            text = "Change",
                            style = MaterialTheme.typography.labelMedium.copy(color = Accent, fontWeight = FontWeight.Bold),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        )
                    }
                }
            }
        }

        if (t.enabled) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    onClick = { t.onRetranslate() },
                    shape = CircleShape,
                    color = Accent.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, Accent.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(Icons.Outlined.Refresh, contentDescription = null, tint = Accent, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "Re-translate current page",
                            style = MaterialTheme.typography.labelMedium.copy(color = Accent, fontWeight = FontWeight.Bold),
                        )
                    }
                }
            }
        }
    }

    if (modeIndex == 2) {
        val currentKey = st.activeKey(t.engine)
        val currentModel = st.activeModel(t.engine)
        var keyText by remember(t.engine, currentKey) { mutableStateOf(currentKey) }
        var showSecret by remember { mutableStateOf(false) }
        var modelText by remember(t.engine, currentModel) { mutableStateOf(currentModel) }
        var baseUrlText by remember(t.engine, st.customBaseUrl) { mutableStateOf(st.customBaseUrl) }
        var testing by remember(t.engine) { mutableStateOf(false) }
        var testStatus by remember(t.engine) { mutableStateOf<Pair<Boolean, String>?>(null) }

        SectionCard("AI Provider & Key") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                listOf(
                    MangaTranslateEngine.GEMINI to "Gemini",
                    MangaTranslateEngine.OPENAI to "ChatGPT",
                    MangaTranslateEngine.CLAUDE to "Claude",
                    MangaTranslateEngine.GROK to "Grok",
                    MangaTranslateEngine.CUSTOM to "Custom",
                ).forEach { (eng, label) ->
                    QualityChip(label, t.engine == eng) { t.onEngine(eng) }
                }
            }
            if (t.engine == MangaTranslateEngine.CUSTOM) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf(
                        Triple("DeepSeek", "https://api.deepseek.com/v1", "deepseek-chat"),
                        Triple("OpenRouter", "https://openrouter.ai/api/v1", "google/gemini-2.5-flash"),
                        Triple("Groq", "https://api.groq.com/openai/v1", "llama-3.3-70b-versatile"),
                    ).forEach { (name, url, mdl) ->
                        QualityChip(name, baseUrlText.startsWith(url)) {
                            baseUrlText = url
                            modelText = mdl
                            t.onSaveSettings(st.copy(customBaseUrl = url, customModel = mdl))
                        }
                    }
                }
                OutlinedTextField(
                    value = baseUrlText,
                    onValueChange = { baseUrlText = it },
                    label = { Text("Base URL (e.g. https://api.deepseek.com/v1)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = keyText,
                    onValueChange = { keyText = it },
                    label = { Text(MangaTranslateSettings.keyHintFor(t.engine)) },
                    singleLine = true,
                    visualTransformation = if (showSecret) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        IconButton(onClick = { showSecret = !showSecret }) {
                            Icon(
                                if (showSecret) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = "Toggle visibility",
                                tint = Muted,
                            )
                        }
                    },
                    modifier = Modifier.weight(1f),
                )
            }

            val presets = MangaTranslateSettings.modelPresetsFor(t.engine)
            if (presets.isNotEmpty()) {
                Text(
                    text = "Model preset",
                    style = MaterialTheme.typography.bodySmall.copy(color = Muted),
                    modifier = Modifier.padding(start = 16.dp, top = 6.dp, bottom = 4.dp),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    presets.forEach { preset ->
                        QualityChip(preset, modelText == preset) {
                            modelText = preset
                            t.onSaveSettings(
                                st.withKey(keyText.trim())
                                    .withModel(preset)
                                    .let { if (t.engine == MangaTranslateEngine.CUSTOM) it.copy(customBaseUrl = baseUrlText.trim()) else it }
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = modelText,
                onValueChange = { modelText = it },
                label = { Text("Model ID (editable)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = {
                        val saved = st.withKey(keyText.trim())
                            .withModel(modelText.trim().ifBlank { st.activeModel(t.engine) })
                            .let { if (t.engine == MangaTranslateEngine.CUSTOM) it.copy(customBaseUrl = baseUrlText.trim()) else it }
                        t.onSaveSettings(saved)
                        if (t.engine == MangaTranslateEngine.GEMINI) t.onSaveKey(keyText.trim())
                        testStatus = true to "Saved configuration"
                    },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Accent),
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Save key & model", maxLines = 1)
                }
                OutlinedButton(
                    enabled = !testing,
                    onClick = {
                        val candidate = st.withKey(keyText.trim())
                            .withModel(modelText.trim().ifBlank { st.activeModel(t.engine) })
                            .let { if (t.engine == MangaTranslateEngine.CUSTOM) it.copy(customBaseUrl = baseUrlText.trim()) else it }
                        t.onSaveSettings(candidate)
                        testing = true
                        testStatus = null
                        scope.launch {
                            val r = MangaTranslateRuntime.testApiConnection(candidate)
                            testing = false
                            testStatus = r.fold(
                                onSuccess = { msg -> true to msg },
                                onFailure = { err -> false to (err.message ?: "Connection failed") },
                            )
                        }
                    },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = OnDark),
                    modifier = Modifier.weight(1f),
                ) {
                    if (testing) {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = Accent)
                        Spacer(Modifier.width(6.dp))
                    }
                    Text("Test API", maxLines = 1)
                }
            }

            testStatus?.let { (ok, msg) ->
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = if (ok) Color(0xFF4ADE80) else Color(0xFFFF6B6B),
                        fontWeight = FontWeight.Medium,
                    ),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
                )
            }

            if (t.engine.supportsVision) {
                ToggleRow(
                    label = "AI Vision page reading",
                    subtitle = "Sends page image directly to Vision AI to read kanji, hangul & stylized bubbles accurately",
                    checked = st.visionOcr,
                    onCheckedChange = { t.onSaveSettings(st.copy(visionOcr = it)) },
                )
            }
        }
    }

    SectionCard("Pictures & Lettering") {
        Text(
            text = "Reading pictures",
            style = MaterialTheme.typography.bodySmall.copy(color = Muted),
            modifier = Modifier.padding(start = 16.dp, top = 4.dp, bottom = 4.dp),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf("Fast" to 0, "Balanced" to 1, "Quality" to 2).forEach { (lbl, modeVal) ->
                ChoiceChip(
                    label = lbl,
                    selected = st.readingPictures == modeVal,
                    onClick = { t.onSaveSettings(st.copy(readingPictures = modeVal)) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
        Text(
            text = when (st.readingPictures) {
                0 -> "Quick single scan for crisp digital webtoons."
                2 -> "High-resolution scan catches fine Japanese/Korean furigana."
                else -> "Balanced scan for English, Chinese, Korean & Japanese."
            },
            style = MaterialTheme.typography.labelSmall.copy(color = Muted),
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        )

        Text(
            text = "Lettering font",
            style = MaterialTheme.typography.bodySmall.copy(color = Muted),
            modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 4.dp),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf("Default (Bold)" to 0, "Comic" to 1, "Clean Sans" to 2, "Serif" to 3).forEach { (lbl, valId) ->
                QualityChip(lbl, st.letterFont == valId) {
                    t.onSaveSettings(st.copy(letterFont = valId))
                }
            }
        }

        Text(
            text = "Lettering colour",
            style = MaterialTheme.typography.bodySmall.copy(color = Muted),
            modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 4.dp),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf("Auto" to 0, "Black ink" to 1, "White ink" to 2).forEach { (lbl, valId) ->
                ChoiceChip(
                    label = lbl,
                    selected = st.letterColor == valId,
                    onClick = { t.onSaveSettings(st.copy(letterColor = valId)) },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        Text(
            text = "Letter case",
            style = MaterialTheme.typography.bodySmall.copy(color = Muted),
            modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 4.dp),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf("Smart" to 0, "ALL CAPS" to 1, "Sentence" to 2).forEach { (lbl, valId) ->
                ChoiceChip(
                    label = lbl,
                    selected = st.letterCase == valId,
                    onClick = { t.onSaveSettings(st.copy(letterCase = valId)) },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        Text(
            text = "Lettering size: ${(st.overlayScale * 100).toInt()}%",
            style = MaterialTheme.typography.bodySmall.copy(color = Muted),
            modifier = Modifier.padding(start = 16.dp, top = 10.dp),
        )
        Slider(
            value = st.overlayScale,
            onValueChange = { t.onSaveSettings(st.copy(overlayScale = it)) },
            valueRange = 0.75f..1.45f,
            colors = sliderAccentColors(),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
        )
        ToggleRow(
            label = "Adaptive dark/light bubbles",
            subtitle = "Matches dark & black narration panels automatically",
            checked = st.adaptiveBubble,
            onCheckedChange = { t.onSaveSettings(st.copy(adaptiveBubble = it)) },
        )
        ToggleRow(
            label = "Tap bubble to peek original",
            subtitle = "Hold/tap a translated bubble to compare original text",
            checked = st.tapPeekOriginal,
            onCheckedChange = { t.onSaveSettings(st.copy(tapPeekOriginal = it)) },
        )
    }

    if (showOrig) {
        TranslatePickDialog(
            title = "Original language",
            options = MangaOrigLang.entries.map { it.label },
            selected = MangaOrigLang.entries.indexOf(t.orig),
            onDismiss = { showOrig = false },
            onPick = { t.onOrig(MangaOrigLang.entries[it]); showOrig = false },
        )
    }
    if (showTarget) {
        TranslatePickDialog(
            title = "Translate to",
            options = MangaTargetLang.entries.map { it.label },
            selected = MangaTargetLang.entries.indexOf(t.target),
            onDismiss = { showTarget = false },
            onPick = { t.onTarget(MangaTargetLang.entries[it]); showTarget = false },
        )
    }
    if (showOfflineModels) {
        OfflineModelsDialog(
            targetLang = t.target,
            settings = st,
            onSelectLocalAi = { modelId ->
                t.onSaveSettings(st.copy(engine = MangaTranslateEngine.LOCAL_LLM, localModelId = modelId))
            },
            onSelectMlKit = {
                t.onSaveSettings(st.copy(engine = MangaTranslateEngine.MLKIT))
            },
            onSaveCustomUrl = { url ->
                t.onSaveSettings(st.copy(customGgufUrl = url))
            },
            onDismiss = { showOfflineModels = false },
        )
    }
}

@Composable
private fun OfflineModelsDialog(
    targetLang: MangaTargetLang,
    settings: MangaTranslateSettings,
    onSelectLocalAi: (String) -> Unit,
    onSelectMlKit: () -> Unit,
    onSaveCustomUrl: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var innerTab by remember { mutableIntStateOf(if (settings.engine == MangaTranslateEngine.MLKIT) 1 else 0) }
    val modelRev by MangaTranslateRuntime.modelRev().collectAsState()
    val ggufRev by LocalGgufRuntime.rev().collectAsState()
    var mlModels by remember { mutableStateOf<List<OfflineLangModel>>(emptyList()) }
    var search by remember { mutableStateOf("") }
    var packing by remember { mutableStateOf(false) }
    var statusMsg by remember { mutableStateOf<String?>(null) }
    var customUrl by remember { mutableStateOf(settings.customGgufUrl) }

    LaunchedEffect(modelRev) {
        mlModels = MangaTranslateRuntime.listOfflineModels()
    }
    val ggufModels = remember(ggufRev, settings.customGgufUrl) {
        LocalGgufRuntime.listStatuses(settings.customGgufUrl)
    }

    val downloadedCount = mlModels.count { it.downloaded }
    val filteredMl = remember(mlModels, search) {
        val q = search.trim().lowercase()
        if (q.isEmpty()) mlModels else mlModels.filter {
            it.label.lowercase().contains(q) || it.code.lowercase().contains(q)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SheetColor,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("On-Device Models", fontWeight = FontWeight.Bold, color = OnDark)
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.05f),
                    border = BorderStroke(1.dp, RimColor),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(Modifier.padding(3.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        listOf("AI LLMs (GGUF)", "Language Packs").forEachIndexed { idx, label ->
                            val sel = innerTab == idx
                            Surface(
                                onClick = { innerTab = idx },
                                shape = CircleShape,
                                color = if (sel) Accent else Color.Transparent,
                                modifier = Modifier.weight(1f),
                            ) {
                                Box(Modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                                    Text(
                                        text = label,
                                        maxLines = 1,
                                        softWrap = false,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                            color = if (sel) OnAccent else OnDark,
                                        ),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                statusMsg?.let { msg ->
                    Text(msg, style = MaterialTheme.typography.labelSmall.copy(color = Accent))
                }
                if (innerTab == 0) {
                    if (!LocalGgufRuntime.isSupported64Bit()) {
                        Text(
                            text = "GGUF LLMs require a 64-bit (arm64-v8a) device. Use Language Packs tab on this device.",
                            style = MaterialTheme.typography.labelSmall.copy(color = Color(0xFFFFB74D)),
                        )
                    }
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 310.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(ggufModels, key = { it.spec.id }) { item ->
                            val active = settings.engine == MangaTranslateEngine.LOCAL_LLM &&
                                settings.localModelId == item.spec.id &&
                                item.downloaded
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (active) Accent.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.04f),
                                border = BorderStroke(1.dp, if (active) Accent else RimColor),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = item.spec.name,
                                            style = MaterialTheme.typography.titleSmall.copy(color = OnDark, fontWeight = FontWeight.Bold),
                                            modifier = Modifier.weight(1f),
                                        )
                                        Surface(
                                            shape = CircleShape,
                                            color = Accent.copy(alpha = 0.18f),
                                        ) {
                                            Text(
                                                text = "${item.spec.badge} • ${item.spec.sizeLabel}",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Accent,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                            )
                                        }
                                    }
                                    Text(
                                        text = item.spec.subtitle,
                                        style = MaterialTheme.typography.labelSmall.copy(color = Muted),
                                    )
                                    if (!LocalGgufRuntime.supportsTarget(item.spec.id, settings.target)) {
                                        Text(
                                            text = "Not trained for ${settings.target.label} — use Gemma 3 · 1B or ML Kit",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = Color(0xFFFFB74D),
                                                fontWeight = FontWeight.SemiBold,
                                            ),
                                        )
                                    }
                                    if (item.downloading) {
                                        Spacer(Modifier.height(2.dp))
                                        LinearProgressIndicator(
                                            progress = { item.progress },
                                            color = Accent,
                                            trackColor = Muted.copy(alpha = 0.25f),
                                            modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
                                        )
                                        Text(
                                            text = "Downloading… ${(item.progress * 100).toInt()}%",
                                            style = MaterialTheme.typography.labelSmall.copy(color = Accent),
                                        )
                                    } else {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            if (item.downloaded) {
                                                Surface(
                                                    onClick = { onSelectLocalAi(item.spec.id) },
                                                    shape = CircleShape,
                                                    color = if (active) Accent else Color.White.copy(alpha = 0.10f),
                                                ) {
                                                    Text(
                                                        text = if (active) "Selected" else "Use model",
                                                        style = MaterialTheme.typography.labelMedium.copy(
                                                            color = if (active) OnAccent else OnDark,
                                                            fontWeight = FontWeight.Bold,
                                                        ),
                                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                                    )
                                                }
                                                Spacer(Modifier.weight(1f))
                                                IconButton(
                                                    onClick = { scope.launch { LocalGgufRuntime.deleteModel(item.spec.id) } },
                                                    modifier = Modifier.size(30.dp),
                                                ) {
                                                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete model", tint = Muted, modifier = Modifier.size(18.dp))
                                                }
                                            } else {
                                                Surface(
                                                    onClick = {
                                                        statusMsg = "Starting ${item.spec.name} download…"
                                                        scope.launch {
                                                            val res = LocalGgufRuntime.downloadModel(item.spec.id)
                                                            res.onSuccess {
                                                                onSelectLocalAi(item.spec.id)
                                                                statusMsg = "${item.spec.name} ready offline!"
                                                            }.onFailure { err ->
                                                                statusMsg = err.message ?: "Download failed"
                                                            }
                                                        }
                                                    },
                                                    shape = CircleShape,
                                                    color = Accent,
                                                ) {
                                                    Text(
                                                        text = "Download",
                                                        style = MaterialTheme.typography.labelMedium.copy(color = OnAccent, fontWeight = FontWeight.Bold),
                                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        item(key = "custom_gguf_adder") {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = Color.White.copy(alpha = 0.04f),
                                border = BorderStroke(1.dp, RimColor),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        "Custom GGUF URL",
                                        style = MaterialTheme.typography.labelLarge.copy(color = Accent, fontWeight = FontWeight.Bold),
                                    )
                                    OutlinedTextField(
                                        value = customUrl,
                                        onValueChange = { customUrl = it },
                                        placeholder = { Text("https://huggingface.co/.../model.gguf") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    Surface(
                                        onClick = {
                                            val u = customUrl.trim()
                                            if (u.startsWith("http")) {
                                                onSaveCustomUrl(u)
                                                statusMsg = "Downloading custom GGUF…"
                                                scope.launch {
                                                    val res = LocalGgufRuntime.downloadModel(LocalGgufRuntime.CUSTOM_MODEL_ID, u)
                                                    res.onSuccess {
                                                        onSelectLocalAi(LocalGgufRuntime.CUSTOM_MODEL_ID)
                                                        statusMsg = "Custom GGUF ready!"
                                                    }.onFailure { err ->
                                                        statusMsg = err.message ?: "Download failed"
                                                    }
                                                }
                                            } else {
                                                statusMsg = "Enter a direct https:// .gguf link"
                                            }
                                        },
                                        shape = CircleShape,
                                        color = Accent.copy(alpha = 0.18f),
                                        border = BorderStroke(1.dp, Accent.copy(alpha = 0.5f)),
                                    ) {
                                        Text(
                                            "Download & Use Custom GGUF",
                                            style = MaterialTheme.typography.labelMedium.copy(color = Accent, fontWeight = FontWeight.Bold),
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Text(
                        "$downloadedCount / ${mlModels.size} language packs ready (~30 MB each)",
                        style = MaterialTheme.typography.labelSmall.copy(color = Muted),
                    )
                    Surface(
                        onClick = {
                            onSelectMlKit()
                            if (!packing) {
                                packing = true
                                statusMsg = "Downloading Japanese, Korean, Chinese, English & ${targetLang.label}…"
                                scope.launch {
                                    val res = MangaTranslateRuntime.downloadMangaPack(targetLang.code)
                                    packing = false
                                    statusMsg = res.fold(
                                        onSuccess = { n -> "Ready: $n core manga packs downloaded" },
                                        onFailure = { e -> e.message ?: "Download failed" },
                                    )
                                }
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = Accent.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, Accent.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (packing) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Accent)
                            } else {
                                Icon(Icons.Filled.Download, contentDescription = null, tint = Accent, modifier = Modifier.size(18.dp))
                            }
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "1-Tap Manga Pack + Use ML Kit",
                                    style = MaterialTheme.typography.labelLarge.copy(color = Accent, fontWeight = FontWeight.Bold),
                                )
                                Text(
                                    "JA + KO + ZH + EN + ${targetLang.label}",
                                    style = MaterialTheme.typography.labelSmall.copy(color = Muted),
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = { Text("Search languages…") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = Muted) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    LazyColumn(modifier = Modifier.heightIn(max = 220.dp)) {
                        items(filteredMl, key = { it.code }) { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = item.label,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            color = OnDark,
                                            fontWeight = if (item.downloaded) FontWeight.SemiBold else FontWeight.Normal,
                                        ),
                                    )
                                    Text(
                                        text = when {
                                            item.downloading -> "Downloading…"
                                            item.downloaded -> "Ready offline"
                                            else -> "Not downloaded (${item.code.uppercase()})"
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = if (item.downloaded) Color(0xFF4ADE80) else Muted,
                                        ),
                                    )
                                }
                                if (item.downloading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = Accent,
                                    )
                                } else if (item.downloaded) {
                                    IconButton(
                                        onClick = { scope.launch { MangaTranslateRuntime.deleteOfflineModel(item.code) } },
                                        modifier = Modifier.size(32.dp),
                                    ) {
                                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Remove model", tint = Muted, modifier = Modifier.size(18.dp))
                                    }
                                } else {
                                    TextButton(
                                        onClick = {
                                            scope.launch {
                                                val r = MangaTranslateRuntime.downloadOfflineModel(item.code)
                                                if (r.isFailure) statusMsg = r.exceptionOrNull()?.message ?: "Download failed"
                                            }
                                        },
                                        colors = ButtonDefaults.textButtonColors(contentColor = Accent),
                                    ) {
                                        Text("Get")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (innerTab == 1) {
                    TextButton(
                        onClick = { onSelectMlKit(); onDismiss() },
                        colors = ButtonDefaults.textButtonColors(contentColor = Accent),
                    ) { Text("Use ML Kit") }
                }
                Surface(
                    onClick = onDismiss,
                    shape = CircleShape,
                    color = Accent,
                ) {
                    Text(
                        "Done",
                        style = MaterialTheme.typography.labelMedium.copy(color = OnAccent, fontWeight = FontWeight.Bold),
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
                    )
                }
            }
        },
    )
}

@Composable
private fun TranslateRow(
    label: String,
    value: String,
    subtitle: String? = null,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(color = OnDark),
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(color = Muted),
                )
            }
        }
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(color = Accent),
        )
        Icon(
            Icons.Filled.KeyboardArrowDown,
            contentDescription = null,
            tint = Muted,
        )
    }
}

@Composable
private fun TranslatePickDialog(
    title: String,
    options: List<String>,
    selected: Int,
    onDismiss: () -> Unit,
    onPick: (Int) -> Unit,
    subtitles: List<String>? = null,
) {
    var search by remember { mutableStateOf("") }
    val indexed = remember(options, search) {
        val q = search.trim().lowercase()
        options.mapIndexedNotNull { idx, label ->
            val sub = subtitles?.getOrNull(idx)
            if (q.isEmpty() || label.lowercase().contains(q) || (sub?.lowercase()?.contains(q) == true)) {
                idx to label
            } else null
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SheetColor,
        title = {
            Text(
                text = title,
                fontWeight = FontWeight.Bold,
                color = OnDark,
            )
        },
        text = {
            Column {
                if (options.size > 7) {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = { Text("Search…") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = Muted) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                    )
                }
                Column(
                    Modifier
                        .heightIn(max = 340.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    indexed.forEach { (i, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onPick(i) }
                                .padding(vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        color = if (i == selected) Accent else OnDark,
                                        fontWeight = if (i == selected) FontWeight.SemiBold else FontWeight.Normal,
                                    ),
                                )
                                subtitles?.getOrNull(i)?.let { sub ->
                                    Text(
                                        text = sub,
                                        style = MaterialTheme.typography.bodySmall.copy(color = Muted),
                                    )
                                }
                            }
                            if (i == selected) {
                                Icon(Icons.Filled.Check, contentDescription = null, tint = Accent)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                colors = ButtonDefaults.textButtonColors(contentColor = Accent),
            ) {
                Text("Done")
            }
        },
    )
}

@Composable
private fun ColumnScope.WebtoonSettingsSection(
    cropBorders: Boolean,
    onToggleCropBorders: () -> Unit,
    doubleTapZoom: Boolean,
    onToggleDoubleTapZoom: () -> Unit,
    pinchToZoom: Boolean,
    onTogglePinchToZoom: () -> Unit,
    webtoonSidePadding: Int,
    onWebtoonSidePaddingChange: (Int) -> Unit,
    webtoonNavigationMode: Int,
    onWebtoonNavigationModeChange: (Int) -> Unit,
    webtoonNavInverted: TappingInvertMode,
    onWebtoonNavInvertedChange: (TappingInvertMode) -> Unit,
    webtoonSmallerTapZone: Boolean,
    onToggleWebtoonSmallerTapZone: () -> Unit,
    webtoonScaleType: WebtoonScaleType,
    onWebtoonScaleTypeChange: (WebtoonScaleType) -> Unit,
    longStripGapSmartScale: Boolean,
    onToggleLongStripGapSmartScale: () -> Unit,
    webtoonDisableZoomOut: Boolean,
    onToggleWebtoonDisableZoomOut: () -> Unit,
    webtoonPageTransitions: Boolean,
    onToggleWebtoonPageTransitions: () -> Unit,
    webtoonSmoothAutoScroll: Boolean,
    onToggleWebtoonSmoothAutoScroll: () -> Unit,
    alwaysDecodeLongStripWithSSIV: Boolean,
    onToggleAlwaysDecodeLongStripWithSSIV: () -> Unit,
) {
    SectionCard("Webtoon") {
        Text(
            text = "Tap zones",
            style = MaterialTheme.typography.bodySmall.copy(color = Muted),
            modifier = Modifier.padding(start = 16.dp, top = 4.dp, bottom = 4.dp),
        )
        val zones = listOf(
            "Default" to 0,
            "L" to 1,
            "Kindle" to 2,
            "Edge" to 3,
            "Right & Left" to 4,
            "Disabled" to 5,
        )
        zones.chunked(3).forEach { rowZones ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                rowZones.forEach { (label, value) ->
                    ChoiceChip(
                        label = label,
                        selected = webtoonNavigationMode == value,
                        onClick = { onWebtoonNavigationModeChange(value) },
                        modifier = Modifier.weight(1f),
                    )
                }
                repeat(3 - rowZones.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        Text(
            text = "Invert tap zones",
            style = MaterialTheme.typography.bodySmall.copy(color = Muted),
            modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 4.dp),
        )
        val inverts = listOf(
            "Default" to TappingInvertMode.NONE,
            "Horizontal" to TappingInvertMode.HORIZONTAL,
            "Vertical" to TappingInvertMode.VERTICAL,
            "Both" to TappingInvertMode.BOTH,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            inverts.forEach { (label, value) ->
                ChoiceChip(
                    label = label,
                    selected = webtoonNavInverted == value,
                    onClick = { onWebtoonNavInvertedChange(value) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
        ToggleRow(
            label = "Smaller tap zones",
            subtitle = "25% zones instead of 33%",
            checked = webtoonSmallerTapZone,
            onCheckedChange = { onToggleWebtoonSmallerTapZone() },
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Webtoon scale type",
            style = MaterialTheme.typography.bodySmall.copy(color = Muted),
            modifier = Modifier.padding(start = 16.dp, bottom = 4.dp),
        )
        val scales = listOf(
            "Fit" to WebtoonScaleType.FIT,
            "4:3" to WebtoonScaleType.R4_3,
            "3:2" to WebtoonScaleType.R3_2,
            "16:9" to WebtoonScaleType.R16_9,
            "20:9" to WebtoonScaleType.R20_9,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            scales.forEach { (label, value) ->
                ChoiceChip(
                    label = label,
                    selected = webtoonScaleType == value,
                    onClick = { onWebtoonScaleTypeChange(value) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
        ToggleRow(
            label = "Smart scale in gaps mode",
            subtitle = "Sizes each page to the chosen scale type",
            checked = longStripGapSmartScale,
            onCheckedChange = { onToggleLongStripGapSmartScale() },
        )
        ToggleRow(
            label = "Crop borders",
            checked = cropBorders,
            onCheckedChange = { onToggleCropBorders() },
        )
        ToggleRow(
            label = "Pinch to zoom",
            checked = pinchToZoom,
            onCheckedChange = { onTogglePinchToZoom() },
        )
        ToggleRow(
            label = "Double tap to zoom",
            checked = doubleTapZoom,
            onCheckedChange = { onToggleDoubleTapZoom() },
        )
        ToggleRow(
            label = "Disable zoom out",
            subtitle = "Stops zooming below the page's fit width",
            checked = webtoonDisableZoomOut,
            onCheckedChange = { onToggleWebtoonDisableZoomOut() },
        )
        ToggleRow(
            label = "Page transitions",
            subtitle = "Smoothly animate tap-zone scrolling",
            checked = webtoonPageTransitions,
            onCheckedChange = { onToggleWebtoonPageTransitions() },
        )
        ToggleRow(
            label = "Smooth auto-scroll",
            checked = webtoonSmoothAutoScroll,
            onCheckedChange = { onToggleWebtoonSmoothAutoScroll() },
        )
        ToggleRow(
            label = "Always use subsampling view",
            subtitle = "Region-decode every page (heavier, smoother on very tall strips)",
            checked = alwaysDecodeLongStripWithSSIV,
            onCheckedChange = { onToggleAlwaysDecodeLongStripWithSSIV() },
        )
        Text(
            text = "Side padding",
            style = MaterialTheme.typography.bodySmall.copy(color = Muted),
            modifier = Modifier.padding(start = 16.dp, top = 8.dp),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Slider(
                value = webtoonSidePadding.toFloat(),
                onValueChange = { onWebtoonSidePaddingChange(it.toInt()) },
                valueRange = 0f..25f,
                colors = sliderAccentColors(),
                modifier = Modifier.weight(1f).tvAdjust { delta ->
                    // One percent per press — see [Modifier.tvAdjust].
                    onWebtoonSidePaddingChange((webtoonSidePadding + delta).coerceIn(0, 25))
                },
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "$webtoonSidePadding%",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold, color = OnDark),
            )
        }
    }
}

@Composable
private fun ColumnScope.SettingsGeneralTab(
    readerBg: ReaderBg,
    onSelectReaderBg: (ReaderBg) -> Unit,
    showPageNumber: Boolean,
    onToggleShowPageNumber: () -> Unit,
    keepScreenOn: Boolean,
    onToggleKeepScreenOn: () -> Unit,
    showReadingMode: Boolean,
    onToggleShowReadingMode: () -> Unit,
    webtoonFade: Boolean,
    onToggleWebtoonFade: () -> Unit,
    readerQuality: Int,
    onSelectReaderQuality: (Int) -> Unit,
    cropBorders: Boolean,
    onToggleCropBorders: () -> Unit,
    doubleTapZoom: Boolean,
    onToggleDoubleTapZoom: () -> Unit,
    tapToChangePages: Boolean,
    onToggleTapToChangePages: () -> Unit,
    readerHideThreshold: ReaderHideThreshold,
    onReaderHideThresholdChange: (ReaderHideThreshold) -> Unit,
    doubleTapAnimDuration: Int,
    onDoubleTapAnimDurationChange: (Int) -> Unit,
    autoScroll: Boolean,
    autoScrollSpeedDp: Float,
    onToggleAutoScroll: () -> Unit,
    onAutoScrollSpeedChange: (Float) -> Unit,
    volumeKeyNav: Boolean = false,
    onToggleVolumeKeyNav: () -> Unit = {},
    showReadingHud: Boolean = true,
    onToggleShowReadingHud: () -> Unit = {},
    showClockAndBattery: Boolean = true,
    onToggleShowClockAndBattery: () -> Unit = {},
) {
    SectionCard("Display") {
        ToggleRow(
            label = "Show page number",
            checked = showPageNumber,
            onCheckedChange = { onToggleShowPageNumber() },
        )
        ToggleRow(
            label = "Keep screen on",
            checked = keepScreenOn,
            onCheckedChange = { onToggleKeepScreenOn() },
        )
        ToggleRow(
            label = "Show reading mode",
            subtitle = "Show the reading mode button in the bottom bar",
            checked = showReadingMode,
            onCheckedChange = { onToggleShowReadingMode() },
        )
    }
    SectionCard("Long strip") {
        ToggleRow(
            label = "Fade pages in",
            checked = webtoonFade,
            onCheckedChange = { onToggleWebtoonFade() },
        )
        ToggleRow(
            label = "Crop borders",
            checked = cropBorders,
            onCheckedChange = { onToggleCropBorders() },
        )
        ToggleRow(
            label = "Auto-scroll",
            checked = autoScroll,
            onCheckedChange = { onToggleAutoScroll() },
        )
        if (autoScroll) {
            Text(
                text = "Auto-scroll speed: ${autoScrollSpeedDp.toInt()} dp/s",
                style = MaterialTheme.typography.bodySmall.copy(color = Muted),
                modifier = Modifier.padding(start = 16.dp, top = 4.dp),
            )
            val sliderValue = remember(autoScrollSpeedDp) {
                ((autoScrollSpeedDp - 20f) / 180f * 99f + 1f).coerceIn(1f, 100f)
            }
            Slider(
                value = sliderValue,
                onValueChange = { v -> onAutoScrollSpeedChange((v - 1f) / 99f * 180f + 20f) },
                valueRange = 1f..100f,
                colors = sliderAccentColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .tvAdjust { delta ->
                        // One 99th of the range per press — see
                        // [Modifier.tvAdjust].
                        val nv = (sliderValue + delta).coerceIn(1f, 100f)
                        onAutoScrollSpeedChange((nv - 1f) / 99f * 180f + 20f)
                    },
            )
        }
        Text(
            text = "Image quality",
            style = MaterialTheme.typography.bodySmall.copy(color = Muted),
            modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 4.dp),
        )
        Row(
            modifier = Modifier.padding(start = 16.dp).horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            QualityChip("Low (fast)", readerQuality == 50) { onSelectReaderQuality(50) }
            QualityChip("Medium", readerQuality == 75) { onSelectReaderQuality(75) }
            QualityChip("High (sharp)", readerQuality == 100) { onSelectReaderQuality(100) }
            QualityChip("Ultra", readerQuality == 150) { onSelectReaderQuality(150) }
            QualityChip("4K", readerQuality == 200) { onSelectReaderQuality(200) }
        }
    }
    SectionCard("Gestures") {
        ToggleRow(
            label = "Double tap to zoom",
            checked = doubleTapZoom,
            onCheckedChange = { onToggleDoubleTapZoom() },
        )
        ToggleRow(
            label = "Tap to change pages",
            checked = tapToChangePages,
            onCheckedChange = { onToggleTapToChangePages() },
        )
        ToggleRow(
            label = "Volume key navigation",
            subtitle = "Use Volume Up / Down to turn pages or scroll",
            checked = volumeKeyNav,
            onCheckedChange = { onToggleVolumeKeyNav() },
        )
        ToggleRow(
            label = "Minimal reading HUD",
            subtitle = "Show subtle corner page % pill while reading",
            checked = showReadingHud,
            onCheckedChange = { onToggleShowReadingHud() },
        )
        if (showReadingHud) {
            ToggleRow(
                label = "Show time & battery in HUD",
                checked = showClockAndBattery,
                onCheckedChange = { onToggleShowClockAndBattery() },
            )
        }
        Text(
            text = "Double-tap animation speed",
            style = MaterialTheme.typography.bodySmall.copy(color = Muted),
            modifier = Modifier.padding(start = 16.dp, top = 8.dp),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Slider(
                value = doubleTapAnimDuration.toFloat(),
                onValueChange = { onDoubleTapAnimDurationChange(it.toInt()) },
                valueRange = 100f..1000f,
                colors = sliderAccentColors(),
                modifier = Modifier.weight(1f).tvAdjust { delta ->
                    // 50ms per press — see [Modifier.tvAdjust].
                    onDoubleTapAnimDurationChange(
                        (doubleTapAnimDuration + delta * 50).coerceIn(100, 1000)
                    )
                },
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "${doubleTapAnimDuration}ms",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold, color = OnDark),
            )
        }
    }
    SectionCard("Reader menu") {
        Text(
            text = "Hide menu after scrolling",
            style = MaterialTheme.typography.bodySmall.copy(color = Muted),
            modifier = Modifier.padding(start = 16.dp, top = 4.dp, bottom = 4.dp),
        )
        val thresholds = listOf(
            "Very fast" to ReaderHideThreshold.HIGHEST,
            "Fast" to ReaderHideThreshold.HIGH,
            "Normal" to ReaderHideThreshold.LOW,
            "Slow" to ReaderHideThreshold.LOWEST,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            thresholds.forEach { (label, value) ->
                ChoiceChip(
                    label = label,
                    selected = readerHideThreshold == value,
                    onClick = { onReaderHideThresholdChange(value) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun ColumnScope.SettingsColorTab(
    readerBg: ReaderBg,
    onSelectReaderBg: (ReaderBg) -> Unit,
    customBrightness: Boolean,
    onToggleCustomBrightness: () -> Unit,
    customBrightnessValue: Int,
    onCustomBrightnessValueChange: (Int) -> Unit,
    colorFilter: Boolean,
    onToggleColorFilter: () -> Unit,
    colorFilterValue: Int,
    onColorFilterValueChange: (Int) -> Unit,
    colorFilterMode: Int,
    onColorFilterModeChange: (Int) -> Unit,
    grayscale: Boolean,
    onToggleGrayscale: () -> Unit,
    invertedColors: Boolean,
    onToggleInvertedColors: () -> Unit,
    onApplyColorPreset: (Boolean, Int, Int) -> Unit = { _, _, _ -> },
) {
    SectionCard("Color preview & backdrop") {
        SamplePanelPreviewCard(
            readerBg = readerBg,
            customBrightness = customBrightness,
            customBrightnessValue = customBrightnessValue,
            colorFilter = colorFilter,
            colorFilterValue = colorFilterValue,
            grayscale = grayscale,
            invertedColors = invertedColors,
        )
        Spacer(Modifier.height(10.dp))
        // Segmented pill capsule bar matching reference UI
        Surface(
            shape = CircleShape,
            color = Color.White.copy(alpha = 0.04f),
            border = BorderStroke(1.dp, RimColor),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                BgChip("Black", Color.Black, readerBg == ReaderBg.PURE_BLACK, Modifier.weight(1f)) {
                    onSelectReaderBg(ReaderBg.PURE_BLACK)
                }
                BgChip("Gray", Color(0xFF1E202B), readerBg == ReaderBg.DARK_GRAY, Modifier.weight(1f)) {
                    onSelectReaderBg(ReaderBg.DARK_GRAY)
                }
                BgChip("Cream", Color(0xFFFBF0D9), readerBg == ReaderBg.CREAM, Modifier.weight(1f)) {
                    onSelectReaderBg(ReaderBg.CREAM)
                }
                BgChip("White", Color.White, readerBg == ReaderBg.WHITE, Modifier.weight(1f)) {
                    onSelectReaderBg(ReaderBg.WHITE)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Reader background doubles as the canvas and page backdrop.",
            style = MaterialTheme.typography.bodySmall.copy(color = Muted),
            modifier = Modifier.padding(horizontal = 16.dp),
        )
    }
    SectionCard("Eye-care & tint presets") {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            QualityChip("Natural", !colorFilter) { onApplyColorPreset(false, colorFilterValue, 0) }
            QualityChip("Warm Paper", colorFilter && colorFilterValue == 0x26F5DEB3.toInt()) {
                onApplyColorPreset(true, 0x26F5DEB3.toInt(), 1)
            }
            QualityChip("Amber Night", colorFilter && colorFilterValue == 0x38FF9E40.toInt()) {
                onApplyColorPreset(true, 0x38FF9E40.toInt(), 1)
            }
            QualityChip("E-Ink Mint", colorFilter && colorFilterValue == 0x22CBE6CF.toInt()) {
                onApplyColorPreset(true, 0x22CBE6CF.toInt(), 1)
            }
        }
    }
    SectionCard("Custom brightness") {
        ToggleRow(
            label = "Custom brightness",
            subtitle = "Negative dims the screen, positive brightens it",
            checked = customBrightness,
            onCheckedChange = { onToggleCustomBrightness() },
        )
        if (customBrightness) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Slider(
                    value = customBrightnessValue.toFloat(),
                    onValueChange = { onCustomBrightnessValueChange(it.toInt()) },
                    valueRange = -75f..100f,
                    colors = sliderAccentColors(),
                    modifier = Modifier.weight(1f).tvAdjust { delta ->
                        // 5% per press — see [Modifier.tvAdjust].
                        onCustomBrightnessValueChange(
                            (customBrightnessValue + delta * 5).coerceIn(-75, 100)
                        )
                    },
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "$customBrightnessValue%",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold, color = OnDark),
                )
            }
        }
    }
    SectionCard("Color filter") {
        ToggleRow(
            label = "Color filter",
            subtitle = "Tint the page with a blend-mode color",
            checked = colorFilter,
            onCheckedChange = { onToggleColorFilter() },
        )
        if (colorFilter) {
            val a = (colorFilterValue ushr 24) and 0xFF
            val r = (colorFilterValue ushr 16) and 0xFF
            val g = (colorFilterValue ushr 8) and 0xFF
            val b = colorFilterValue and 0xFF
            ColorChannelSlider("R", r) { nv ->
                onColorFilterValueChange((a shl 24) or (nv shl 16) or (g shl 8) or b)
            }
            ColorChannelSlider("G", g) { nv ->
                onColorFilterValueChange((a shl 24) or (r shl 16) or (nv shl 8) or b)
            }
            ColorChannelSlider("B", b) { nv ->
                onColorFilterValueChange((a shl 24) or (r shl 16) or (g shl 8) or nv)
            }
            ColorChannelSlider("A", a) { nv ->
                onColorFilterValueChange((nv shl 24) or (r shl 16) or (g shl 8) or b)
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Blend mode",
                style = MaterialTheme.typography.bodySmall.copy(color = Muted),
                modifier = Modifier.padding(start = 16.dp, bottom = 4.dp),
            )
            val modes = listOf("Normal", "Multiply", "Screen", "Overlay", "Lighten", "Darken")
            modes.chunked(3).forEach { rowModes ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    rowModes.forEachIndexed { i, label ->
                        val value = modes.indexOf(label)
                        ChoiceChip(
                            label = label,
                            selected = colorFilterMode == value,
                            onClick = { onColorFilterModeChange(value) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    repeat(3 - rowModes.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
    SectionCard("Grayscale & invert") {
        ToggleRow(
            label = "Grayscale",
            subtitle = "Renders pages in black & white",
            checked = grayscale,
            onCheckedChange = { onToggleGrayscale() },
        )
        ToggleRow(
            label = "Inverted colors",
            subtitle = "Light becomes dark and vice versa",
            checked = invertedColors,
            onCheckedChange = { onToggleInvertedColors() },
        )
    }
}

@Composable
private fun ReadingModeDialog(
    onDismiss: () -> Unit,
    readerMode: ReaderMode,
    onSelectReaderMode: (ReaderMode) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SheetColor,
        title = {
            Text(
                text = "Reading mode",
                fontWeight = FontWeight.Bold,
                color = OnDark,
            )
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                val modes = listOf(
                    "Paged left-to-right" to ReaderMode.LEFT_TO_RIGHT,
                    "Paged right-to-left" to ReaderMode.RIGHT_TO_LEFT,
                    "Paged vertical" to ReaderMode.VERTICAL,
                    "Long strip" to ReaderMode.WEBTOON,
                    "Long strip with gaps" to ReaderMode.WEBTOON_GAPS,
                )
                modes.chunked(2).forEach { rowModes ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 3.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        rowModes.forEach { (label, mode) ->
                            ModeCard(
                                selected = mode == readerMode,
                                label = label,
                                onClick = { onSelectReaderMode(mode); onDismiss() },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (rowModes.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Long strip renders the whole chapter as one continuous scroll.",
                    style = MaterialTheme.typography.bodySmall.copy(color = Muted),
                    textAlign = TextAlign.Center,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                colors = ButtonDefaults.textButtonColors(contentColor = Accent),
            ) {
                Text("Done")
            }
        },
    )
}

@Composable
private fun OrientationDialog(
    onDismiss: () -> Unit,
    readerOrientation: ReaderOrientation,
    onSelectReaderOrientation: (ReaderOrientation) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SheetColor,
        title = {
            Text(
                text = "Orientation",
                fontWeight = FontWeight.Bold,
                color = OnDark,
            )
        },
        text = {
            Column {
                OptionRow(
                    label = "Auto (follow system)",
                    selected = readerOrientation == ReaderOrientation.AUTO,
                    onClick = { onSelectReaderOrientation(ReaderOrientation.AUTO) },
                )
                OptionRow(
                    label = "Portrait",
                    selected = readerOrientation == ReaderOrientation.PORTRAIT,
                    onClick = { onSelectReaderOrientation(ReaderOrientation.PORTRAIT) },
                )
                OptionRow(
                    label = "Landscape",
                    selected = readerOrientation == ReaderOrientation.LANDSCAPE,
                    onClick = { onSelectReaderOrientation(ReaderOrientation.LANDSCAPE) },
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                colors = ButtonDefaults.textButtonColors(contentColor = Accent),
            ) {
                Text("Done")
            }
        },
    )
}

@Composable
private fun ChapterListSheet(
    onDismiss: () -> Unit,
    chapters: List<ReaderChapter>,
    activeChapterId: String,
    initialChapterIndex: Int = -1,
    onSelectChapter: (String) -> Unit,
    chapterCoverModel: Any? = null,
    offlineChapterIds: Set<String> = emptySet(),
) {
    val ctx = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var search by remember { mutableStateOf("") }
    var reverseOrder by remember { mutableStateOf(false) }

    val orderedChapters = remember(chapters, reverseOrder) {
        if (reverseOrder) chapters.asReversed() else chapters
    }
    val filteredChapters = remember(orderedChapters, search) {
        val q = search.trim().lowercase()
        if (q.isEmpty()) orderedChapters else orderedChapters.filter {
            it.name.lowercase().contains(q)
        }
    }

    fun resolveIndex(): Int =
        filteredChapters.indexOfFirst { it.id == activeChapterId }.takeIf { it >= 0 }
            ?: initialChapterIndex.takeIf { it in filteredChapters.indices && search.isBlank() && !reverseOrder }
            ?: 0

    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = (resolveIndex() - 1).coerceAtLeast(0),
    )
    LaunchedEffect(activeChapterId, chapters, initialChapterIndex) {
        val at = resolveIndex()
        listState.scrollToItem((at - 1).coerceAtLeast(0))
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SheetColor,
        contentColor = OnDark,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = "Chapters (${chapters.size})",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = OnDark),
                )
                if (offlineChapterIds.isNotEmpty()) {
                    Text(
                        text = "${offlineChapterIds.size} saved offline",
                        style = MaterialTheme.typography.labelSmall.copy(color = Accent),
                    )
                }
            }
            IconButton(onClick = { reverseOrder = !reverseOrder }) {
                Icon(
                    Icons.Filled.SwapVert,
                    contentDescription = "Reverse order",
                    tint = if (reverseOrder) Accent else Muted,
                )
            }
        }
        if (chapters.size > 6) {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Search chapter…") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = Muted) },
                trailingIcon = {
                    if (search.isNotEmpty()) {
                        IconButton(onClick = { search = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear", tint = Muted)
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
            )
        }
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 460.dp),
        ) {
            items(filteredChapters.size, key = { i -> filteredChapters[i].id + "#" + i }) { i ->
                val ch = filteredChapters[i]
                val active = ch.id == activeChapterId
                val isOffline = ch.id in offlineChapterIds
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (active) Accent.copy(alpha = 0.18f) else Color.Transparent)
                        .clickable {
                            onSelectChapter(ch.id)
                            onDismiss()
                        }
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (chapterCoverModel != null) {
                        Box(
                            modifier = Modifier
                                .size(width = 44.dp, height = 60.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(CardColor)
                        ) {
                            AsyncImage(
                                model = ImageRequest.Builder(ctx).data(chapterCoverModel).crossfade(true).build(),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = ch.name,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = if (active) Accent else OnDark,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = if (ch.read) "Read" else "Unread",
                            style = MaterialTheme.typography.bodySmall.copy(color = Muted),
                        )
                    }
                    if (isOffline) {
                        Icon(
                            Icons.Filled.DownloadDone,
                            contentDescription = "Downloaded",
                            tint = Color(0xFF4ADE80),
                            modifier = Modifier
                                .padding(horizontal = 6.dp)
                                .size(17.dp),
                        )
                    }
                    if (active) {
                        Icon(Icons.Filled.Check, contentDescription = null, tint = Accent)
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(CardColor)
            .border(1.dp, RimColor, RoundedCornerShape(22.dp))
            .padding(vertical = 12.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.SemiBold,
                color = Accent,
            ),
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        )
        content()
        Spacer(Modifier.height(4.dp))
    }
}

@Composable
private fun ToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    subtitle: String? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(color = OnDark),
            )
            if (subtitle != null) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(color = Muted),
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = OnAccent,
                checkedTrackColor = Accent,
                checkedBorderColor = Accent,
                uncheckedThumbColor = Muted,
                uncheckedTrackColor = Color(0x40121420),
                uncheckedBorderColor = RimColor,
            ),
            modifier = Modifier.tvToggle(checked, onValueChange = onCheckedChange),
        )
    }
}

@Composable
private fun ModeCard(
    selected: Boolean,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(if (selected) Accent.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.04f))
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) Accent else RimColor,
                shape = RoundedCornerShape(18.dp),
            )
            .clickable { onClick() }
            .padding(vertical = 14.dp, horizontal = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = Icons.Outlined.ViewComfy,
            contentDescription = null,
            tint = if (selected) Accent else Muted,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) OnDark else Muted,
                textAlign = TextAlign.Center,
            ),
            maxLines = 2,
        )
    }
}

@Composable
private fun OptionRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = if (selected) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (selected) Accent else Muted,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(color = OnDark),
        )
    }
}

@Composable
private fun BgChip(
    label: String,
    color: Color,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(if (selected) Accent else Color.Transparent)
            .clickable { onClick() }
            .padding(horizontal = 8.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
                .border(1.dp, if (selected) OnAccent.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.4f), CircleShape),
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            maxLines = 1,
            softWrap = false,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) OnAccent else OnDark,
            ),
        )
    }
}

@Composable
private fun QualityChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Text(
        text = label,
        maxLines = 1,
        softWrap = false,
        style = MaterialTheme.typography.labelMedium.copy(
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) OnAccent else OnDark,
        ),
        modifier = Modifier
            .clip(CircleShape)
            .background(if (selected) Accent else Color.White.copy(alpha = 0.06f))
            .border(0.8.dp, if (selected) Accent else RimColor, CircleShape)
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 9.dp),
    )
}

@Composable
private fun ChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Text(
        text = label,
        maxLines = 1,
        softWrap = false,
        style = MaterialTheme.typography.labelMedium.copy(
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) OnAccent else OnDark,
            textAlign = TextAlign.Center,
        ),
        modifier = modifier
            .clip(CircleShape)
            .background(if (selected) Accent else Color.White.copy(alpha = 0.06f))
            .border(
                width = if (selected) 1.dp else 0.8.dp,
                color = if (selected) Accent else RimColor,
                shape = CircleShape,
            )
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 9.dp),
    )
}

@Composable
private fun SamplePanelPreviewCard(
    readerBg: ReaderBg,
    customBrightness: Boolean,
    customBrightnessValue: Int,
    colorFilter: Boolean,
    colorFilterValue: Int,
    grayscale: Boolean,
    invertedColors: Boolean,
) {
    val bg = when (readerBg) {
        ReaderBg.PURE_BLACK -> Color.Black
        ReaderBg.DARK_GRAY -> Color(0xFF1A1C24)
        ReaderBg.CREAM -> Color(0xFFFBF0D9)
        ReaderBg.WHITE -> Color.White
    }
    val matrix = remember(grayscale, invertedColors) {
        val m = ColorMatrix()
        if (grayscale) m.setToSaturation(0f)
        if (invertedColors) {
            val inv = ColorMatrix(
                floatArrayOf(
                    -1f, 0f, 0f, 0f, 255f,
                    0f, -1f, 0f, 0f, 255f,
                    0f, 0f, -1f, 0f, 255f,
                    0f, 0f, 0f, 1f, 0f,
                )
            )
            m.timesAssign(inv)
        }
        m
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
            .height(152.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(bg)
            .border(1.dp, RimColor, RoundedCornerShape(18.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
        ) {
            val w = size.width
            val h = size.height
            // Panel sky/horizon backdrop
            drawRoundRect(
                color = if (invertedColors) Color(0xFF181B24) else Color(0xFFE7ECF5),
                topLeft = Offset.Zero,
                size = Size(w, h),
                cornerRadius = CornerRadius(14f, 14f),
                colorFilter = ColorFilter.colorMatrix(matrix),
            )
            // Dramatic comic horizon & silhouette
            val hill = Path().apply {
                moveTo(0f, h * 0.72f)
                lineTo(w * 0.28f, h * 0.56f)
                lineTo(w * 0.55f, h * 0.68f)
                lineTo(w * 0.82f, h * 0.50f)
                lineTo(w, h * 0.64f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(
                path = hill,
                color = Color(0xFF282E42),
                colorFilter = ColorFilter.colorMatrix(matrix),
            )
            // Comic speed lines
            for (i in 0..7) {
                val x = w * (0.08f + i * 0.12f)
                drawLine(
                    color = Color(0x406A78A0),
                    start = Offset(x, 0f),
                    end = Offset(x - 18f, h * 0.45f),
                    strokeWidth = 1.6f,
                    colorFilter = ColorFilter.colorMatrix(matrix),
                )
            }
            // Panel border
            drawRoundRect(
                color = Color(0xFF1A1E2B),
                topLeft = Offset.Zero,
                size = Size(w, h),
                cornerRadius = CornerRadius(14f, 14f),
                style = Stroke(width = 3f),
                colorFilter = ColorFilter.colorMatrix(matrix),
            )
        }
        // Live speech bubble inside preview
        Surface(
            shape = CircleShape,
            color = if (invertedColors) Color(0xFF1A1C24) else Color.White,
            border = BorderStroke(1.5.dp, if (invertedColors) Color.White else Color(0xFF1A1E2B)),
        ) {
            Text(
                text = "SAMPLE PANEL",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    color = if (invertedColors) Color.White else Color(0xFF11131C),
                ),
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
            )
        }
        // Color tint overlay
        if (colorFilter) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(colorFilterValue)),
            )
        }
        // Custom brightness overlay preview
        if (customBrightness && customBrightnessValue != 0) {
            val alpha = (kotlin.math.abs(customBrightnessValue) / 100f * 0.72f).coerceIn(0f, 0.72f)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(if (customBrightnessValue < 0) Color.Black.copy(alpha = alpha) else Color.White.copy(alpha = alpha)),
            )
        }
    }
}

@Composable
private fun ColorChannelSlider(
    name: String,
    value: Int,
    onValue: (Int) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = name,
            style = MaterialTheme.typography.labelMedium.copy(color = Muted),
            modifier = Modifier.width(16.dp),
        )
        Slider(
            value = value.toFloat(),
            onValueChange = { onValue(it.toInt()) },
            valueRange = 0f..255f,
            colors = sliderAccentColors(),
            modifier = Modifier.weight(1f).tvAdjust { delta ->
                // One step of 8 per press: a 0-255 channel on a remote has to
                // move visibly. See [Modifier.tvAdjust].
                onValue((value + delta * 8).coerceIn(0, 255))
            },
        )
        Text(
            text = "$value",
            style = MaterialTheme.typography.labelMedium.copy(color = OnDark),
            modifier = Modifier.width(34.dp),
            textAlign = TextAlign.End,
        )
    }
}

@Composable
private fun sliderAccentColors() = SliderDefaults.colors(
    thumbColor = Accent,
    activeTrackColor = Accent,
    inactiveTrackColor = Muted.copy(alpha = 0.25f),
)
