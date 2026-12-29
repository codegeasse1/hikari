package com.hikari.app.player

import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.app.Activity
import android.content.res.ColorStateList
import android.graphics.Outline
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.view.animation.LinearInterpolator
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.hikari.app.R
import kotlin.math.roundToInt

/**
 * The "Streams list" look of the server page (Settings -> Customize -> Server
 * screen style): a title banner, a refresh button + one chip per extension, a
 * "Finding streams…" skeleton while nothing has landed, then the servers
 * grouped per extension with a live "Fetching…" tag.
 *
 * This class only DRAWS. It owns no player state: [PlayerActivity] feeds it a
 * [State] through [update] and handles every tap through the callbacks, so
 * picking, downloading and backing out behave exactly like the classic page.
 */
internal class ServerStreamsPage(
    private val activity: Activity,
    private val episodeLabel: String,
    private val mainTitle: String,
    private val subTitle: String,
    private val artModel: Any?,
    private val isTv: Boolean,
    private val loadImage: (ImageView, Any) -> Unit,
    private val focusRing: () -> Drawable,
    private val onBack: () -> Unit,
    private val onRefresh: () -> Unit,
    private val onPick: (Int) -> Unit,
    private val onLongPick: (Int) -> Unit,
    private val logoModel: Any? = null,
    private val metaLine: String = "",
    private val uiStyle: String = ServerScreenStyles.current(),
    private val verticalMode: Boolean = ServerLayouts.isVertical(),
    private val onSniff: (() -> Unit)? = null,
) {

    /** One server card. [index] is the position in the player's own source list. */
    data class Item(
        val index: Int,
        val title: String,
        val sub: String,
        val addon: String,
        val selected: Boolean,
    )

    /** One extension: a chip, a section, and whether it is still being asked. */
    data class Addon(val name: String, val fetching: Boolean)

    data class State(
        val items: List<Item>,
        val addons: List<Addon>,
        val searching: Boolean,
        val emptyNote: String?,
        val sniffing: Boolean = false,
        val sniffStatus: String? = null,
    )

    private companion object {
        const val ALL = "All"
        const val BG = 0xFF07090D.toInt()
        const val CARD = 0xFF0E121A.toInt()
        const val CARD_EDGE = 0x24FFFFFF
        const val CARD_ON = 0xFF142436.toInt()
        const val CHIP = 0xFF131823.toInt()
        const val CHIP_ON = 0xFF38BDF8.toInt()
        const val BAR = 0xFF1F2736.toInt()
        const val TEXT = 0xFFF8FAFC.toInt()
        const val TEXT_DIM = 0xFFB8C4D4.toInt()

        // Obsidian Glass TV tokens over cinematic backdrop.
        const val TV_SCRIM = 0xBF07090D.toInt()
        const val TV_PANEL = 0xE60B0F17.toInt()
        const val TV_PANEL_EDGE = 0x2BFFFFFF
        const val TV_CARD = 0xC8131823.toInt()
        const val TV_CARD_ON = 0xE610263A.toInt()
        const val TV_CHIP = 0xC8131823.toInt()
        const val TV_TEXT_DIM = 0xFFB8C4D4.toInt()
        const val TV_OK = 0xFF4ADE80.toInt()
        const val TV_ACCENT = 0xFF38BDF8.toInt()
        const val TV_ON_ACCENT = 0xFF04111D.toInt()
    }

    private val density = activity.resources.displayMetrics.density
    private fun dp(v: Float): Int = (v * density).roundToInt()

    private var state: State? = null
    private var chip = ALL
    private var chipSig = ""
    private var listSig = ""
    private var insetTop = 0
    private var insetBottom = 0

    private val skeletons = ArrayList<View>()
    private var tvColumn: LinearLayout? = null
    private var shimmer: ValueAnimator? = null
    private var spinner: ObjectAnimator? = null
    private var splitSidebar: LinearLayout? = null
    private var dockSheet: LinearLayout? = null
    private var topHeaderBar: LinearLayout? = null

    private val customCfg get() = com.hikari.app.customization.HikariCustomStore.config.value
    private val useOledBg: Boolean get() = customCfg.studioHubEnabled && customCfg.oledPitchBlack
    private val exprActive: Boolean get() = com.hikari.app.ui.theme.ExpressiveRuntimePalette.active
    private val expr get() = com.hikari.app.ui.theme.ExpressiveRuntimePalette
    private val pageBg: Int get() = when {
        useOledBg -> 0xFF000000.toInt()
        exprActive -> expr.cinemaBg()
        else -> BG
    }
    private val cCard: Int get() = if (exprActive) expr.cinemaSurfaceLow() else CARD
    private val cCardEdge: Int get() = if (exprActive) expr.cinemaOutline() else CARD_EDGE
    private val cCardOn: Int get() = if (exprActive) expr.cinemaPrimaryContainer() else CARD_ON
    private val cChip: Int get() = if (exprActive) expr.cinemaSurfaceHigh() else CHIP
    private val cChipOn: Int get() = if (exprActive) expr.cinemaPrimary() else CHIP_ON
    private val cBar: Int get() = if (exprActive) expr.cinemaSurfaceHighest() else BAR
    private val cText: Int get() = if (exprActive) expr.cinemaOnSurface() else TEXT
    private val cTextDim: Int get() = if (exprActive) expr.cinemaOnSurfaceVariant() else TEXT_DIM
    private val cTvScrim: Int get() = if (exprActive) expr.withAlpha(expr.cinemaBg(), 0.78f) else TV_SCRIM
    private val cTvPanel: Int get() = if (exprActive) expr.withAlpha(expr.cinemaSurfaceLow(), 0.92f) else TV_PANEL
    private val cTvPanelEdge: Int get() = if (exprActive) expr.cinemaOutline() else TV_PANEL_EDGE
    private val cTvCard: Int get() = if (exprActive) expr.withAlpha(expr.cinemaSurfaceMid(), 0.88f) else TV_CARD
    private val cTvCardOn: Int get() = if (exprActive) expr.withAlpha(expr.cinemaPrimaryContainer(), 0.92f) else TV_CARD_ON
    private val cTvChip: Int get() = if (exprActive) expr.withAlpha(expr.cinemaSurfaceHigh(), 0.90f) else TV_CHIP
    private val cTvTextDim: Int get() = if (exprActive) expr.cinemaOnSurfaceVariant() else TV_TEXT_DIM
    private val cAccentSoft: Int get() = expr.withAlpha(accentColor, 0.22f)
    private val cAccentLine: Int get() = expr.withAlpha(accentColor, 0.55f)
    private val cAccentRipple: Int get() = expr.withAlpha(accentColor, 0.26f)
    private val cOnAccent: Int get() = if (exprActive) expr.cinemaOnPrimary() else TV_ON_ACCENT
    private val cBadgeTint: Int get() = if (exprActive) expr.cinemaPrimary() else 0xFF7DD3FC.toInt()
    private val accentColor: Int get() {
        val hex = customCfg.playerCustomAccentHex
        if (customCfg.studioHubEnabled && !hex.isNullOrBlank() && hex != "#00B4DB") {
            return runCatching { android.graphics.Color.parseColor(hex) }
                .getOrDefault(if (exprActive) expr.cinemaPrimary() else 0xFF38BDF8.toInt())
        }
        return if (exprActive) expr.cinemaPrimary() else 0xFF38BDF8.toInt()
    }
    private val effectiveStyle: String = if (isTv && uiStyle == ServerScreenStyles.CLASSIC) {
        ServerScreenStyles.SPLIT_CONSOLE
    } else ServerScreenStyles.namespace(uiStyle)

    // ── banner height: tall on a portrait phone, shorter in landscape / on TV ──
    private val heroBaseDp: Float = run {
        val dm = activity.resources.displayMetrics
        val landscape = dm.widthPixels > dm.heightPixels
        if (landscape || isTv) minOf(150f, dm.heightPixels / density * 0.30f) else 200f
    }

    val root = FrameLayout(activity).apply { setBackgroundColor(pageBg) }

    private val heroFrame = FrameLayout(activity)
    private val heroImage = ImageView(activity).apply {
        scaleType = ImageView.ScaleType.CENTER_CROP
        setBackgroundColor(cCard)
    }
    private val heroFade = View(activity).apply {
        background = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(0x00000000, pageBg)
        )
    }
    private val heroText = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
    private val backBtn = FrameLayout(activity)

    private val refreshIcon = ImageView(activity)
    private val refreshBtn = FrameLayout(activity)
    private val chipRow = LinearLayout(activity).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }
    private val chipScroll = HorizontalScrollView(activity).apply {
        isHorizontalScrollBarEnabled = false
        clipToPadding = false
    }
    private val scroll = ScrollView(activity).apply {
        isVerticalScrollBarEnabled = false
    }
    private val list = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }

    init {
        // Banner: art, fade into the page colour, then the text block.
        heroFrame.addView(heroImage, FrameLayout.LayoutParams(-1, -1))
        heroFrame.addView(
            heroFade,
            FrameLayout.LayoutParams(-1, dp(150f)).apply { gravity = Gravity.BOTTOM }
        )

        fun line(text: String, sp: Float, color: Int, bold: Boolean, maxLines: Int): TextView =
            TextView(activity).apply {
                this.text = text
                setTextSize(TypedValue.COMPLEX_UNIT_SP, sp)
                setTextColor(color)
                includeFontPadding = false
                this.maxLines = maxLines
                ellipsize = TextUtils.TruncateAt.END
                if (bold) setTypeface(typeface, Typeface.BOLD)
                setShadowLayer(8f, 0f, 2f, 0x99000000.toInt())
                visibility = if (text.isBlank()) View.GONE else View.VISIBLE
            }
        heroText.addView(line(episodeLabel, 14f, cText, true, 1))
        heroText.addView(
            line(mainTitle, 24f, cText, true, 2),
            LinearLayout.LayoutParams(-2, -2).apply { topMargin = dp(3f) }
        )
        heroText.addView(
            line(subTitle, 14f, cTextDim, false, 1),
            LinearLayout.LayoutParams(-2, -2).apply { topMargin = dp(3f) }
        )
        heroFrame.addView(
            heroText,
            FrameLayout.LayoutParams(-1, -2).apply { gravity = Gravity.BOTTOM or Gravity.START }
        )

        // Back button: dark translucent circle with the arrow.
        backBtn.background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(0x66000000)
        }
        backBtn.addView(
            ImageView(activity).apply {
                setImageResource(R.drawable.ic_back)
                scaleType = ImageView.ScaleType.CENTER
            },
            FrameLayout.LayoutParams(-1, -1)
        )
        backBtn.isClickable = true
        backBtn.contentDescription = "Back"
        backBtn.setOnClickListener { onBack() }
        if (isTv) tvFocusable(backBtn)
        heroFrame.addView(
            backBtn,
            FrameLayout.LayoutParams(dp(40f), dp(40f)).apply { gravity = Gravity.TOP or Gravity.START }
        )

        val art = artModel
        if (art != null) runCatching { loadImage(heroImage, art) }

        // Refresh button (first thing in the chip row, never rebuilt).
        refreshBtn.background = if (isTv) tvChipBg(false, false) else pill(cChip)
        refreshIcon.setImageResource(R.drawable.ic_refresh)
        refreshIcon.scaleType = ImageView.ScaleType.CENTER
        refreshBtn.addView(
            refreshIcon,
            FrameLayout.LayoutParams(dp(24f), dp(24f)).apply { gravity = Gravity.CENTER }
        )
        refreshBtn.isClickable = true
        refreshBtn.contentDescription = "Refresh"
        refreshBtn.setOnClickListener { onRefresh() }
        if (isTv) {
            tvFocusable(refreshBtn)
            // Remote on the refresh button: it turns black so the position is obvious.
            refreshBtn.setOnFocusChangeListener { v, has -> v.background = tvChipBg(has, false) }
        }
        chipRow.addView(
            refreshBtn,
            LinearLayout.LayoutParams(dp(49f), dp(37f)).apply { marginEnd = dp(8f) }
        )
        chipScroll.addView(chipRow, LinearLayout.LayoutParams(-2, -2))
        chipScroll.setPadding(dp(12f), dp(12f), dp(12f), dp(10f))

        if (isTv) list.setPadding(dp(14f), dp(14f), dp(14f), dp(18f))
        else list.setPadding(dp(12f), dp(14f), dp(12f), dp(28f))
        scroll.addView(list, ViewGroup.LayoutParams(-1, -2))

        if (isTv && effectiveStyle == ServerScreenStyles.STREAMS) {
            buildTvLayout()
        } else if (effectiveStyle == ServerScreenStyles.THEATER_DOCK) {
            buildTheaterDockLayout()
        } else if (effectiveStyle == ServerScreenStyles.TIMELINE_RAIL) {
            buildTimelineRailLayout()
        } else if (effectiveStyle == ServerScreenStyles.MATRIX_TILES) {
            buildMatrixTilesLayout()
        } else if (effectiveStyle == ServerScreenStyles.EDITORIAL_SHEET) {
            buildEditorialSheetLayout()
        } else if (effectiveStyle == ServerScreenStyles.SPLIT_CONSOLE) {
            buildSplitConsoleLayout()
        } else {
            val column = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
            column.addView(heroFrame, LinearLayout.LayoutParams(-1, dp(heroBaseDp)))
            column.addView(chipScroll, LinearLayout.LayoutParams(-1, -2))
            column.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
            root.addView(column, FrameLayout.LayoutParams(-1, -1))
        }

        applyInsets()
        rebuildChips(emptyList())
        update(State(emptyList(), emptyList(), true, null))
    }

    /** Parses a crisp quality tag (4K / 1080P / 720P / CAM / HD) from a server item. */
    private fun extractQualityBadge(item: Item): String {
        val hay = "${item.title} ${item.sub}".uppercase()
        return when {
            "2160" in hay || "4K" in hay || "UHD" in hay -> "4K"
            "1440" in hay || "2K" in hay -> "2K"
            "1080" in hay || "FHD" in hay -> "1080P"
            "720" in hay -> "720P"
            "480" in hay -> "480P"
            "CAM" in hay || "TS" in hay || "HDCAM" in hay -> "CAM"
            "HDR" in hay || "DV" in hay -> "HDR"
            else -> "HD"
        }
    }

    private fun detachFromParent(v: View) {
        (v.parent as? ViewGroup)?.removeView(v)
    }

    private fun makeCompactHeader(showArtThumb: Boolean, largeEditorial: Boolean): LinearLayout {
        detachFromParent(backBtn)
        detachFromParent(refreshBtn)
        val bar = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12f), dp(12f), dp(12f), dp(10f))
        }
        bar.addView(backBtn, LinearLayout.LayoutParams(dp(38f), dp(38f)).apply { marginEnd = dp(10f) })
        if (showArtThumb && artModel != null) {
            val thumb = ImageView(activity).apply {
                scaleType = ImageView.ScaleType.CENTER_CROP
                background = GradientDrawable().apply { cornerRadius = dp(8f).toFloat(); setColor(cChip) }
                clipToOutline = true
                outlineProvider = object : ViewOutlineProvider() {
                    override fun getOutline(view: View, outline: Outline) {
                        outline.setRoundRect(0, 0, view.width, view.height, dp(8f).toFloat())
                    }
                }
            }
            artModel?.let { runCatching { loadImage(thumb, it) } }
            bar.addView(thumb, LinearLayout.LayoutParams(dp(38f), dp(52f)).apply { marginEnd = dp(10f) })
        }
        val titleCol = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
        titleCol.addView(TextView(activity).apply {
            text = mainTitle.ifBlank { subTitle.ifBlank { "Servers" } }
            setTextSize(TypedValue.COMPLEX_UNIT_SP, if (largeEditorial) 23f else 17f)
            setTextColor(cText)
            maxLines = if (largeEditorial) 2 else 1
            ellipsize = TextUtils.TruncateAt.END
            setTypeface(typeface, Typeface.BOLD)
            includeFontPadding = false
        })
        val meta = listOf(episodeLabel, subTitle).filter { it.isNotBlank() }.joinToString(" · ")
        if (meta.isNotBlank()) {
            titleCol.addView(TextView(activity).apply {
                text = meta
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                setTextColor(cTextDim)
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                includeFontPadding = false
            }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(2f) })
        }
        bar.addView(titleCol, LinearLayout.LayoutParams(0, -2, 1f))
        bar.addView(refreshBtn, LinearLayout.LayoutParams(dp(42f), dp(36f)).apply { marginStart = dp(8f) })
        topHeaderBar = bar
        return bar
    }

    /** 1) THEATER DOCK: full-bleed artwork + bottom frosted glass dock sheet. */
    private fun buildTheaterDockLayout() {
        root.setBackgroundColor(pageBg)
        val bgImg = ImageView(activity).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            setBackgroundColor(pageBg)
        }
        artModel?.let { runCatching { loadImage(bgImg, it) } }
        root.addView(bgImg, FrameLayout.LayoutParams(-1, -1))
        root.addView(View(activity).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(0x66000000, expr.withAlpha(pageBg, 0.80f), expr.withAlpha(pageBg, 0.96f))
            )
        }, FrameLayout.LayoutParams(-1, -1))

        val hdr = makeCompactHeader(showArtThumb = false, largeEditorial = false)
        root.addView(hdr, FrameLayout.LayoutParams(-1, -2).apply { gravity = Gravity.TOP })

        val sheet = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                val r = dp(26f).toFloat()
                cornerRadii = floatArrayOf(r, r, r, r, 0f, 0f, 0f, 0f)
                setColor(if (useOledBg) 0xEE050608.toInt() else expr.withAlpha(cCard, 0.94f))
                setStroke(dp(1f).coerceAtLeast(1), 0x26FFFFFF)
            }
            setPadding(0, dp(10f), 0, 0)
        }
        sheet.addView(View(activity).apply {
            background = GradientDrawable().apply {
                cornerRadius = dp(4f).toFloat()
                setColor(0x55FFFFFF)
            }
        }, LinearLayout.LayoutParams(dp(42f), dp(4f)).apply {
            gravity = Gravity.CENTER_HORIZONTAL
            bottomMargin = dp(8f)
        })
        sheet.addView(chipScroll, LinearLayout.LayoutParams(-1, -2))
        sheet.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        dockSheet = sheet
        val dockHeightRatio = if (verticalMode) 0.72f else 0.64f
        val dockH = (activity.resources.displayMetrics.heightPixels * dockHeightRatio).toInt()
        root.addView(sheet, FrameLayout.LayoutParams(-1, dockH).apply { gravity = Gravity.BOTTOM })
    }

    /** 2) TIMELINE RAIL: compact top bar + vertical spine with live glowing status dots. */
    private fun buildTimelineRailLayout() {
        root.setBackgroundColor(pageBg)
        val col = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
        col.addView(makeCompactHeader(showArtThumb = true, largeEditorial = false), LinearLayout.LayoutParams(-1, -2))
        col.addView(View(activity).apply { setBackgroundColor(0x1EFFFFFF) }, LinearLayout.LayoutParams(-1, dp(1f).coerceAtLeast(1)))
        col.addView(chipScroll, LinearLayout.LayoutParams(-1, -2))
        col.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(col, FrameLayout.LayoutParams(-1, -1))
    }

    /** 3) MATRIX TILES: compact header + chips + multi-column grid of quality tiles. */
    private fun buildMatrixTilesLayout() {
        root.setBackgroundColor(pageBg)
        val col = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
        col.addView(makeCompactHeader(showArtThumb = true, largeEditorial = false), LinearLayout.LayoutParams(-1, -2))
        col.addView(chipScroll, LinearLayout.LayoutParams(-1, -2))
        col.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(col, FrameLayout.LayoutParams(-1, -1))
    }

    /** 4) EDITORIAL SHEET: magazine typography over subtle art scrim + numbered rows. */
    private fun buildEditorialSheetLayout() {
        root.setBackgroundColor(pageBg)
        val bgImg = ImageView(activity).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            alpha = 0.22f
        }
        artModel?.let { runCatching { loadImage(bgImg, it) } }
        root.addView(bgImg, FrameLayout.LayoutParams(-1, dp(220f)))
        root.addView(View(activity).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(0x33000000, pageBg)
            )
        }, FrameLayout.LayoutParams(-1, dp(220f)))

        val col = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
        col.addView(makeCompactHeader(showArtThumb = false, largeEditorial = true), LinearLayout.LayoutParams(-1, -2))
        col.addView(chipScroll, LinearLayout.LayoutParams(-1, -2))
        col.addView(View(activity).apply { setBackgroundColor(0x22FFFFFF) }, LinearLayout.LayoutParams(-1, dp(1f).coerceAtLeast(1)))
        col.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(col, FrameLayout.LayoutParams(-1, -1))
    }

    /** 5) SPLIT CONSOLE: dual-pane dashboard (left provider rail + right stream pane). */
    private fun buildSplitConsoleLayout() {
        root.setBackgroundColor(pageBg)
        val outer = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
        outer.addView(makeCompactHeader(showArtThumb = false, largeEditorial = false), LinearLayout.LayoutParams(-1, -2))
        outer.addView(View(activity).apply { setBackgroundColor(0x22FFFFFF) }, LinearLayout.LayoutParams(-1, dp(1f).coerceAtLeast(1)))

        val body = LinearLayout(activity).apply { orientation = LinearLayout.HORIZONTAL }
        val sideScroll = ScrollView(activity).apply {
            isVerticalScrollBarEnabled = false
            setBackgroundColor(if (useOledBg) 0xFF040609.toInt() else cCard)
        }
        val sidebar = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(if (isTv) 12f else 6f), dp(12f), dp(if (isTv) 12f else 6f), dp(24f))
        }
        sideScroll.addView(sidebar, ViewGroup.LayoutParams(-1, -2))
        splitSidebar = sidebar

        val sideWidth = if (isTv) dp(220f) else if (verticalMode) dp(98f) else dp(126f)
        body.addView(sideScroll, LinearLayout.LayoutParams(sideWidth, -1))
        body.addView(View(activity).apply { setBackgroundColor(0x22FFFFFF) }, LinearLayout.LayoutParams(dp(1f).coerceAtLeast(1), -1))
        body.addView(scroll, LinearLayout.LayoutParams(0, -1, 1f))
        outer.addView(body, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(outer, FrameLayout.LayoutParams(-1, -1))
    }

    /**
     * Television layout: the title's own backdrop full-bleed under a dark scrim,
     * the title (logo or name) + genres/year on the left, and on the right the
     * refresh button + provider chips above one frosted glass panel holding the
     * stream cards. Only the arrangement differs from the phone page — the
     * chips, cards and callbacks are the same views.
     */
    private fun buildTvLayout() {
        val dm = activity.resources.displayMetrics

        val backdrop = ImageView(activity).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            setBackgroundColor(pageBg)
        }
        val art = artModel
        if (art != null) runCatching { loadImage(backdrop, art) }
        root.addView(backdrop, FrameLayout.LayoutParams(-1, -1))
        root.addView(
            View(activity).apply { setBackgroundColor(cTvScrim) },
            FrameLayout.LayoutParams(-1, -1)
        )

        // ── left: title block ──
        val left = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.START
        }
        val logo = logoModel
        val titleText = subTitle.ifBlank { mainTitle }
        if (logo != null) {
            val logoView = ImageView(activity).apply {
                scaleType = ImageView.ScaleType.FIT_START
                adjustViewBounds = true
                maxHeight = dp(120f)
            }
            runCatching { loadImage(logoView, logo) }
            left.addView(logoView, LinearLayout.LayoutParams(dp(260f), -2))
        } else {
            left.addView(
                TextView(activity).apply {
                    text = titleText
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 30f)
                    setTextColor(cText)
                    includeFontPadding = false
                    maxLines = 3
                    ellipsize = TextUtils.TruncateAt.END
                    setTypeface(typeface, Typeface.BOLD)
                    setShadowLayer(10f, 0f, 2f, 0x99000000.toInt())
                },
                LinearLayout.LayoutParams(-1, -2)
            )
        }
        val episodeLine = if (subTitle.isNotBlank()) {
            listOf(episodeLabel, mainTitle).filter { it.isNotBlank() }.joinToString("  \u2022  ")
        } else episodeLabel
        for (t in listOf(episodeLine, metaLine)) {
            if (t.isBlank()) continue
            left.addView(
                TextView(activity).apply {
                    text = t
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                    setTextColor(0xFFE8ECEF.toInt())
                    includeFontPadding = false
                    maxLines = 2
                    ellipsize = TextUtils.TruncateAt.END
                    setShadowLayer(8f, 0f, 2f, 0x99000000.toInt())
                },
                LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8f) }
            )
        }
        root.addView(
            left,
            FrameLayout.LayoutParams((dm.widthPixels * 0.30f).toInt(), -2).apply {
                gravity = Gravity.CENTER_VERTICAL or Gravity.START
                marginStart = dp(48f)
            }
        )

        // ── right: chips over the glass panel ──
        chipScroll.setPadding(dp(4f), dp(4f), dp(4f), dp(12f))
        val panel = FrameLayout(activity).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(22f).toFloat()
                setColor(cTvPanel)
                setStroke(dp(1f).coerceAtLeast(1), cTvPanelEdge)
            }
            outlineProvider = object : ViewOutlineProvider() {
                override fun getOutline(view: View, outline: Outline) {
                    outline.setRoundRect(0, 0, view.width, view.height, dp(22f).toFloat())
                }
            }
            clipToOutline = true
        }
        panel.addView(scroll, FrameLayout.LayoutParams(-1, -1))

        val column = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
        column.addView(chipScroll, LinearLayout.LayoutParams(-1, -2))
        column.addView(panel, LinearLayout.LayoutParams(-1, 0, 1f))
        tvColumn = column
        root.addView(
            column,
            FrameLayout.LayoutParams((dm.widthPixels * 0.56f).toInt(), -1).apply {
                gravity = Gravity.END
                marginEnd = dp(32f)
                topMargin = dp(22f)
                bottomMargin = dp(26f)
            }
        )
    }

    /** Safe-area insets (display cutout / bars), pushed in by the host window. */
    fun setInsets(top: Int, bottom: Int, left: Int, right: Int) {
        insetTop = top
        insetBottom = bottom
        root.setPadding(left, 0, right, 0)
        applyInsets()
    }

    private fun applyInsets() {
        (heroFrame.layoutParams as? LinearLayout.LayoutParams)?.let {
            it.height = dp(heroBaseDp) + insetTop
            heroFrame.layoutParams = it
        }
        heroText.setPadding(dp(18f), 0, dp(18f), dp(10f))
        (backBtn.layoutParams as? FrameLayout.LayoutParams)?.let {
            it.topMargin = insetTop + dp(12f)
            it.marginStart = dp(13f)
            backBtn.layoutParams = it
        }
        topHeaderBar?.let { hdr ->
            hdr.setPadding(dp(12f), insetTop + dp(10f), dp(12f), dp(10f))
        }
        dockSheet?.let { sheet ->
            sheet.setPadding(0, dp(10f), 0, insetBottom)
        }
        if (isTv) list.setPadding(dp(14f), dp(14f), dp(14f), dp(18f))
        else list.setPadding(dp(12f), dp(14f), dp(12f), dp(28f) + insetBottom)
        if (isTv) tvColumn?.let { c ->
            (c.layoutParams as? FrameLayout.LayoutParams)?.let {
                it.topMargin = insetTop + dp(22f)
                it.bottomMargin = insetBottom + dp(26f)
                c.layoutParams = it
            }
        }
    }

    // ── public drawing entry points ──

    fun update(st: State) {
        state = st
        // A chip whose extension has gone away falls back to All.
        if (chip != ALL && st.addons.none { sameName(it.name, chip) } &&
            st.items.none { sameName(it.addon, chip) }
        ) chip = ALL
        rebuildChips(st.addons.map { it.name })
        renderList(false)
        spin(st.searching)
    }

    fun requestInitialFocus() {
        if (!isTv) return
        // Reopened mid-playback: land on the server that is playing.
        val playing = state?.items?.firstOrNull { it.selected }?.index
        if (playing != null) {
            for (k in 0 until list.childCount) {
                val c = list.getChildAt(k)
                if (c.tag == playing) {
                    c.requestFocus()
                    return
                }
            }
        }
        val firstChipIdx = if (chipRow.getChildAt(0) === refreshBtn) 1 else 0
        (chipRow.getChildAt(firstChipIdx) ?: refreshBtn).requestFocus()
    }

    fun stop() {
        shimmer?.cancel()
        shimmer = null
        spinner?.cancel()
        spinner = null
        refreshIcon.rotation = 0f
    }

    // ── chips ──

    private fun rebuildChips(names: List<String>) {
        val sig = names.joinToString("|") + "#" + chip
        if (sig == chipSig) return
        chipSig = sig
        // TV: the chips are rebuilt on every pick / new provider; hand the remote
        // focus to the same chip afterwards instead of losing it.
        var keepLabel: String? = null
        if (isTv) keepLabel = chipRow.findFocus()?.tag as? String
        val keepFirst = if (chipRow.getChildAt(0) === refreshBtn) 1 else 0
        while (chipRow.childCount > keepFirst) chipRow.removeViewAt(keepFirst)
        val cleanNames = names.filterNot { sameName(it, ALL) }.distinctBy { it.lowercase() }
        val labels = ArrayList<String>(cleanNames.size + 1)
        labels.add(ALL)
        labels.addAll(cleanNames)
        for (label in labels) {
            chipRow.addView(
                makeChip(label, label == chip || (label != ALL && sameName(label, chip))),
                LinearLayout.LayoutParams(-2, dp(37f)).apply { marginEnd = dp(8f) }
            )
        }
        if (keepLabel != null) {
            for (k in keepFirst until chipRow.childCount) {
                val c = chipRow.getChildAt(k)
                if (c.tag == keepLabel) {
                    c.requestFocus()
                    break
                }
            }
        }
    }

    private fun tvChipBg(focused: Boolean, selected: Boolean): GradientDrawable =
        GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 999f
            setColor(
                when {
                    focused -> accentColor
                    selected -> cAccentSoft
                    else -> cTvChip
                }
            )
            setStroke(
                dp(if (focused) 2f else 1f).coerceAtLeast(1),
                when {
                    focused -> cBadgeTint
                    selected -> accentColor
                    else -> cCardEdge
                }
            )
        }

    private fun makeChip(label: String, selected: Boolean): TextView =
        TextView(activity).apply {
            text = label
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
            includeFontPadding = false
            isSingleLine = true
            gravity = Gravity.CENTER
            setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD))
            setTextColor(
                when {
                    isTv && selected -> cBadgeTint
                    selected -> cOnAccent
                    else -> cText
                }
            )
            setPadding(dp(16f), 0, dp(16f), 0)
            background = if (isTv) tvChipBg(false, selected) else pill(if (selected) cChipOn else cChip)
            isClickable = true
            if (isTv) {
                tag = label
                tvFocusable(this)
                setOnFocusChangeListener { v, has ->
                    v.background = tvChipBg(has, selected)
                    (v as TextView).setTextColor(
                        when {
                            has -> cOnAccent
                            selected -> cBadgeTint
                            else -> cText
                        }
                    )
                }
            }
            setOnClickListener {
                if (chip != label) {
                    chip = label
                    chipSig = ""
                    state?.let { st -> rebuildChips(st.addons.map { it.name }) }
                    renderList(true)
                }
            }
        }

    // ── list ──

    private fun sameName(a: String, b: String): Boolean = a.trim().equals(b.trim(), ignoreCase = true)

    private fun renderList(resetScroll: Boolean) {
        val st = state ?: return
        val sig = buildString {
            append(chip).append('|').append(st.searching).append('|').append(st.emptyNote)
            for (a in st.addons) append(a.name).append(if (a.fetching) 'f' else 'd').append(';')
            for (i in st.items) {
                append(i.index).append(if (i.selected) '*' else '.')
                append(i.title.hashCode()).append(i.sub.hashCode()).append(';')
            }
        }
        if (sig == listSig && !resetScroll) return
        listSig = sig

        val keep = scroll.scrollY
        // TV: remember which card the remote was on so the rebuild (a server
        // landing) does not throw the focus back to the top of the list.
        var focusedTag: Int? = null
        if (isTv) {
            var fv: View? = list.findFocus()
            while (fv != null && fv.parent !== list) fv = fv.parent as? View
            focusedTag = fv?.tag as? Int
        }
        list.removeAllViews()
        skeletons.clear()

        val all = chip == ALL
        val shown = if (all) st.items else st.items.filter { sameName(it.addon, chip) }
        val chipFetching = if (all) st.searching
        else st.addons.any { it.fetching && sameName(it.name, chip) }

        if (effectiveStyle == ServerScreenStyles.SPLIT_CONSOLE) {
            renderSplitSidebar(st)
        }

        if (all && onSniff != null) {
            addWebSnifferSection(st)
        }

        if (effectiveStyle == ServerScreenStyles.THEATER_DOCK && !verticalMode && shown.isNotEmpty()) {
            stopShimmer()
            val rail = HorizontalScrollView(activity).apply {
                isHorizontalScrollBarEnabled = false
                clipToPadding = false
                setPadding(dp(4f), dp(6f), dp(4f), dp(10f))
            }
            val row = LinearLayout(activity).apply { orientation = LinearLayout.HORIZONTAL }
            for (item in shown) row.addView(buildTheaterDockCard(item, horizontal = true))
            rail.addView(row, ViewGroup.LayoutParams(-2, -2))
            list.addView(rail, LinearLayout.LayoutParams(-1, -2))
            if (st.searching) addInfo("Checking more addons\u2026", Gravity.CENTER_HORIZONTAL, 10f)
        } else if (effectiveStyle == ServerScreenStyles.MATRIX_TILES && shown.isNotEmpty()) {
            stopShimmer()
            val cols = if (isTv || !verticalMode) 3 else 2
            for (chunk in shown.chunked(cols)) {
                val row = LinearLayout(activity).apply {
                    orientation = LinearLayout.HORIZONTAL
                    setPadding(0, 0, 0, dp(10f))
                }
                chunk.forEachIndexed { idx, item ->
                    row.addView(
                        buildMatrixTile(item),
                        LinearLayout.LayoutParams(0, -2, 1f).apply {
                            if (idx > 0) marginStart = dp(8f)
                        },
                    )
                }
                repeat(cols - chunk.size) {
                    row.addView(View(activity), LinearLayout.LayoutParams(0, 1, 1f).apply { marginStart = dp(8f) })
                }
                list.addView(row, LinearLayout.LayoutParams(-1, -2))
            }
            if (st.searching) addInfo("Checking more addons\u2026", Gravity.CENTER_HORIZONTAL, 12f)
        } else if (effectiveStyle == ServerScreenStyles.EDITORIAL_SHEET && shown.isNotEmpty()) {
            stopShimmer()
            shown.forEachIndexed { idx, item -> addEditorialRow(idx + 1, item, idx < shown.lastIndex) }
            if (st.searching) addInfo("Checking more addons\u2026", Gravity.CENTER_HORIZONTAL, 14f)
        } else if (effectiveStyle == ServerScreenStyles.TIMELINE_RAIL && shown.isNotEmpty()) {
            stopShimmer()
            val names = ArrayList<String>()
            if (all) {
                for (a in st.addons) if (names.none { sameName(it, a.name) }) names.add(a.name)
                for (i in st.items) if (names.none { sameName(it, i.addon) }) names.add(i.addon)
                for (name in names) {
                    val group = st.items.filter { sameName(it.addon, name) }
                    val fetching = st.addons.any { it.fetching && sameName(it.name, name) }
                    if (group.isEmpty() && !fetching) continue
                    addTimelineHeader(name, fetching, group.size)
                    group.forEachIndexed { idx, item -> addTimelineRow(item, idx == group.lastIndex) }
                }
            } else {
                shown.forEachIndexed { idx, item -> addTimelineRow(item, idx == shown.lastIndex) }
            }
            if (st.searching) addInfo("Checking more addons\u2026", Gravity.CENTER_HORIZONTAL, 12f)
        } else if (isTv) {
            // TV: one flat list of cards (the provider name sits on each card),
            // skeleton cards while nothing has landed — no group headings.
            if (shown.isEmpty()) {
                if (chipFetching || (all && st.searching)) {
                    repeat(3) { addSkeleton() }
                    startShimmer()
                } else {
                    stopShimmer()
                    addInfo(st.emptyNote ?: "No streams found.", Gravity.START)
                }
            } else {
                for (item in shown) addCard(item)
                if (chipFetching || st.searching) {
                    addSkeleton()
                    startShimmer()
                } else stopShimmer()
            }
        } else if (shown.isEmpty()) {
            if (chipFetching || (all && st.searching)) {
                addInfo("Finding streams\u2026", Gravity.START)
                repeat(4) { addSkeleton() }
                startShimmer()
            } else {
                stopShimmer()
                addInfo(st.emptyNote ?: "No streams found.", Gravity.START)
            }
        } else {
            stopShimmer()
            if (all) {
                val names = ArrayList<String>()
                for (a in st.addons) if (names.none { sameName(it, a.name) }) names.add(a.name)
                for (i in st.items) if (names.none { sameName(it, i.addon) }) names.add(i.addon)
                for (name in names) {
                    val group = st.items.filter { sameName(it.addon, name) }
                    val fetching = st.addons.any { it.fetching && sameName(it.name, name) }
                    if (group.isEmpty() && !fetching) continue
                    addHeader(name, fetching)
                    for (item in group) {
                        if (effectiveStyle == ServerScreenStyles.THEATER_DOCK) {
                            list.addView(buildTheaterDockCard(item, horizontal = false))
                        } else addCard(item)
                    }
                }
            } else {
                for (item in shown) {
                    if (effectiveStyle == ServerScreenStyles.THEATER_DOCK) {
                        list.addView(buildTheaterDockCard(item, horizontal = false))
                    } else addCard(item)
                }
                if (chipFetching) addInfo("Fetching\u2026", Gravity.CENTER_HORIZONTAL)
            }
            if (st.searching) addInfo("Checking more addons\u2026", Gravity.CENTER_HORIZONTAL, 20f)
        }

        if (resetScroll) scroll.scrollTo(0, 0)
        else if (keep > 0) scroll.post { scroll.scrollTo(0, keep) }
        if (isTv && focusedTag != null && !resetScroll) {
            for (k in 0 until list.childCount) {
                val c = list.getChildAt(k)
                if (c.tag == focusedTag) {
                    c.requestFocus()
                    break
                }
            }
        }
    }

    private fun addWebSnifferSection(st: State) {
        val card = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14f), dp(10f), dp(12f), dp(10f))
            background = GradientDrawable().apply {
                setColor(if (isTv) cTvCard else cCard)
                cornerRadius = dp(if (exprActive) 18f else 12f).toFloat()
                setStroke(dp(1f), if (st.sniffing) accentColor else if (isTv) cTvPanelEdge else cCardEdge)
            }
        }
        val textCol = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
        textCol.addView(
            TextView(activity).apply {
                text = "Web Sniffer"
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
                setTextColor(cText)
                setTypeface(typeface, Typeface.BOLD)
                includeFontPadding = false
            },
        )
        val subText = when {
            st.sniffing -> "Sniffing web page\u2026"
            !st.sniffStatus.isNullOrBlank() -> st.sniffStatus
            else -> "Tap Sniff Web to scan for extra streams"
        }
        textCol.addView(
            TextView(activity).apply {
                text = subText
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
                setTextColor(if (isTv) cTvTextDim else cTextDim)
                includeFontPadding = false
                setPadding(0, dp(2f), 0, 0)
                maxLines = 2
                ellipsize = TextUtils.TruncateAt.END
            },
        )
        card.addView(textCol, LinearLayout.LayoutParams(0, -2, 1f))
        val btn = TextView(activity).apply {
            text = if (st.sniffing) "Sniffing\u2026" else "Sniff Web"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            setTextColor(if (st.sniffing) cTextDim else cOnAccent)
            setTypeface(typeface, Typeface.BOLD)
            includeFontPadding = false
            setPadding(dp(12f), dp(7f), dp(12f), dp(7f))
            background = GradientDrawable().apply {
                setColor(if (st.sniffing) 0x33FFFFFF else accentColor)
                cornerRadius = dp(999f).toFloat()
            }
            isEnabled = !st.sniffing
            isFocusable = true
            setOnClickListener { if (!st.sniffing) onSniff?.invoke() }
        }
        card.addView(btn, LinearLayout.LayoutParams(-2, -2).apply { marginStart = dp(10f) })
        list.addView(
            card,
            LinearLayout.LayoutParams(-1, -2).apply {
                marginStart = dp(4f)
                marginEnd = dp(4f)
                bottomMargin = dp(10f)
            },
        )
    }

    private fun addInfo(text: String, gravity: Int, topDp: Float = 0f) {
        list.addView(
            TextView(activity).apply {
                this.text = text
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                setTextColor(if (isTv) cTvTextDim else cTextDim)
                includeFontPadding = false
                this.gravity = gravity
                setPadding(dp(14f), 0, dp(14f), 0)
            },
            LinearLayout.LayoutParams(-1, -2).apply {
                topMargin = dp(topDp)
                bottomMargin = dp(14f)
            }
        )
    }

    private fun addHeader(name: String, fetching: Boolean) {
        val row = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14f), 0, dp(14f), 0)
        }
        row.addView(
            TextView(activity).apply {
                text = name
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                setTextColor(cText)
                includeFontPadding = false
                isSingleLine = true
                ellipsize = TextUtils.TruncateAt.END
                setTypeface(typeface, Typeface.BOLD)
            },
            LinearLayout.LayoutParams(0, -2, 1f)
        )
        if (fetching) {
            row.addView(
                TextView(activity).apply {
                    text = "Fetching\u2026"
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                    setTextColor(cTextDim)
                    includeFontPadding = false
                },
                LinearLayout.LayoutParams(-2, -2).apply { marginStart = dp(12f) }
            )
        }
        list.addView(
            row,
            LinearLayout.LayoutParams(-1, -2).apply {
                topMargin = dp(2f)
                bottomMargin = dp(10f)
            }
        )
    }

    private fun cardBg(selected: Boolean): GradientDrawable =
        GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(if (exprActive) 18f else 14f).toFloat()
            setColor(if (selected) cCardOn else cCard)
            setStroke(
                if (selected) dp(1.5f).coerceAtLeast(1) else dp(1f).coerceAtLeast(1),
                if (selected) accentColor else cCardEdge
            )
        }

    private fun addTvCard(item: Item) {
        val quality = extractQualityBadge(item)
        val qColor = when (quality) {
            "4K", "HDR", "2K" -> accentColor
            "1080P" -> 0xFF4ADE80.toInt()
            "CAM" -> 0xFFFBBF24.toInt()
            else -> cTextDim
        }
        val card = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = dp(78f)
            setPadding(dp(16f), dp(12f), dp(16f), dp(12f))
            val bg = tvCardBg(item.selected)
            background = RippleDrawable(ColorStateList.valueOf(cAccentRipple), bg, bg)
            isClickable = true
            tag = item.index
            tvFocusable(this)
            setOnFocusChangeListener { v, has ->
                val activeBg = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = dp(16f).toFloat()
                    setColor(if (has) cCardOn else if (item.selected) cTvCardOn else cTvCard)
                    setStroke(
                        dp(if (has) 2f else if (item.selected) 1.6f else 1f).coerceAtLeast(1),
                        when {
                            has -> cBadgeTint
                            item.selected -> accentColor
                            else -> cCardEdge
                        }
                    )
                }
                v.background = RippleDrawable(ColorStateList.valueOf(cAccentRipple), activeBg, activeBg)
            }
            setOnClickListener { onPick(item.index) }
            setOnLongClickListener { onLongPick(item.index); true }
        }

        // Left: quality pill tile (instant visual scan from the couch)
        val qTile = TextView(activity).apply {
            text = quality
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            setTextColor(qColor)
            gravity = Gravity.CENTER
            includeFontPadding = false
            setTypeface(typeface, Typeface.BOLD)
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(10f).toFloat()
                setColor((qColor and 0x00FFFFFF) or 0x26000000)
                setStroke(dp(1f).coerceAtLeast(1), (qColor and 0x00FFFFFF) or 0x66000000)
            }
        }
        card.addView(qTile, LinearLayout.LayoutParams(dp(58f), dp(38f)).apply { marginEnd = dp(14f) })

        // Center: title + metadata details
        val texts = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
        texts.addView(
            TextView(activity).apply {
                text = item.title
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                setTextColor(cText)
                includeFontPadding = false
                maxLines = 2
                ellipsize = TextUtils.TruncateAt.END
                setTypeface(typeface, Typeface.BOLD)
            },
            LinearLayout.LayoutParams(-1, -2)
        )
        if (item.sub.isNotBlank()) {
            texts.addView(
                TextView(activity).apply {
                    text = item.sub
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                    setTextColor(cTvTextDim)
                    includeFontPadding = false
                    maxLines = 2
                    ellipsize = TextUtils.TruncateAt.END
                },
                LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(4f) }
            )
        }
        card.addView(texts, LinearLayout.LayoutParams(0, -2, 1f))

        // Right edge: status badge (Playing / Select) + provider pill
        val side = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.END or Gravity.CENTER_VERTICAL
        }
        if (item.selected) {
            side.addView(
                TextView(activity).apply {
                    text = "● PLAYING"
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 9.5f)
                    setTextColor(TV_OK)
                    setTypeface(typeface, Typeface.BOLD)
                    includeFontPadding = false
                    setPadding(dp(8f), dp(3f), dp(8f), dp(3f))
                    background = GradientDrawable().apply {
                        shape = GradientDrawable.RECTANGLE
                        cornerRadius = 999f
                        setColor(0x264ADE80)
                        setStroke(dp(1f).coerceAtLeast(1), 0x664ADE80)
                    }
                },
                LinearLayout.LayoutParams(-2, -2)
            )
        } else {
            side.addView(
                View(activity).apply {
                    background = GradientDrawable().apply {
                        shape = GradientDrawable.OVAL
                        setColor(0x00000000)
                        setStroke(dp(1.8f).coerceAtLeast(1), cAccentLine)
                    }
                },
                LinearLayout.LayoutParams(dp(16f), dp(16f))
            )
        }
        side.addView(
            TextView(activity).apply {
                text = item.addon
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
                setTextColor(cBadgeTint)
                setTypeface(typeface, Typeface.BOLD)
                includeFontPadding = false
                isSingleLine = true
                ellipsize = TextUtils.TruncateAt.END
                maxWidth = dp(104f)
                setPadding(dp(7f), dp(2f), dp(7f), dp(2f))
                background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = dp(6f).toFloat()
                    setColor(cAccentSoft)
                }
            },
            LinearLayout.LayoutParams(-2, -2).apply { topMargin = dp(5f) }
        )
        card.addView(side, LinearLayout.LayoutParams(-2, -2).apply { marginStart = dp(14f) })
        list.addView(card, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(10f) })
    }

    private fun tvCardBg(selected: Boolean): GradientDrawable =
        GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(16f).toFloat()
            setColor(if (selected) cTvCardOn else cTvCard)
            setStroke(
                dp(if (selected) 1.6f else 1f).coerceAtLeast(1),
                if (selected) accentColor else cCardEdge
            )
        }

    private fun addCard(item: Item) {
        if (isTv) {
            addTvCard(item)
            return
        }
        val card = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = dp(64f)
            setPadding(dp(14f), dp(10f), dp(14f), dp(10f))
            val bg = cardBg(item.selected)
            background = RippleDrawable(ColorStateList.valueOf(0x33FFFFFF), bg, bg)
            isClickable = true
            if (isTv) tvFocusable(this)
            setOnClickListener { onPick(item.index) }
            setOnLongClickListener { onLongPick(item.index); true }
        }
        card.addView(
            TextView(activity).apply {
                text = item.title
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                setTextColor(cText)
                includeFontPadding = false
                maxLines = 2
                ellipsize = TextUtils.TruncateAt.END
                setTypeface(typeface, Typeface.BOLD)
            },
            LinearLayout.LayoutParams(-1, -2)
        )
        if (item.sub.isNotBlank()) {
            card.addView(
                TextView(activity).apply {
                    text = item.sub
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                    setTextColor(cTextDim)
                    includeFontPadding = false
                    maxLines = 2
                    ellipsize = TextUtils.TruncateAt.END
                },
                LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(5f) }
            )
        }
        list.addView(card, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(12f) })
    }

    private fun addTvSkeleton() {
        val dm = activity.resources.displayMetrics
        val panelW = (dm.widthPixels * 0.56f).toInt()
        val card = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = dp(72f)
            setPadding(dp(16f), dp(12f), dp(16f), dp(12f))
            background = tvCardBg(false)
        }
        val bars = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
        bars.addView(
            View(activity).apply { background = tvBar() },
            LinearLayout.LayoutParams((panelW * 0.62f).toInt(), dp(9f))
        )
        bars.addView(
            View(activity).apply { background = tvBar() },
            LinearLayout.LayoutParams((panelW * 0.46f).toInt(), dp(8f)).apply { topMargin = dp(10f) }
        )
        card.addView(bars, LinearLayout.LayoutParams(0, -2, 1f))
        card.addView(
            View(activity).apply { background = tvBar() },
            LinearLayout.LayoutParams(dp(18f), dp(18f))
        )
        list.addView(card, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(10f) })
        skeletons.add(card)
    }

    private fun tvBar(): GradientDrawable =
        GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(5f).toFloat()
            setColor(0x4DFFFFFF)
        }

    private fun addSkeleton() {
        if (isTv) {
            addTvSkeleton()
            return
        }
        val dm = activity.resources.displayMetrics
        val card = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = dp(64f)
            setPadding(dp(14f), dp(10f), dp(14f), dp(10f))
            background = cardBg(false)
        }
        card.addView(
            View(activity).apply { background = bar() },
            LinearLayout.LayoutParams(dp(110f), dp(9f))
        )
        card.addView(
            View(activity).apply { background = bar() },
            LinearLayout.LayoutParams((dm.widthPixels * 0.62f).toInt(), dp(8f)).apply {
                topMargin = dp(10f)
            }
        )
        list.addView(card, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(12f) })
        skeletons.add(card)
    }

    private fun bar(): GradientDrawable =
        GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(5f).toFloat()
            setColor(cBar)
        }

    private fun pill(color: Int): Drawable {
        val bg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 999f
            setColor(color)
        }
        return RippleDrawable(ColorStateList.valueOf(0x33FFFFFF), bg, bg)
    }

    // ── animations ──

    private fun startShimmer() {
        if (shimmer != null) return
        shimmer = ValueAnimator.ofFloat(0.45f, 1f).apply {
            duration = 900L
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.REVERSE
            interpolator = LinearInterpolator()
            addUpdateListener { a ->
                val v = a.animatedValue as Float
                for (s in skeletons) s.alpha = v
            }
            start()
        }
    }

    private fun stopShimmer() {
        shimmer?.cancel()
        shimmer = null
    }

    private fun spin(on: Boolean) {
        if (on) {
            if (spinner != null) return
            spinner = ObjectAnimator.ofFloat(refreshIcon, View.ROTATION, 0f, 360f).apply {
                duration = 1000L
                repeatCount = ValueAnimator.INFINITE
                interpolator = LinearInterpolator()
                start()
            }
        } else {
            spinner?.cancel()
            spinner = null
            refreshIcon.rotation = 0f
        }
    }

    private fun renderSplitSidebar(st: State) {
        val sb = splitSidebar ?: return
        sb.removeAllViews()
        val entries = ArrayList<Triple<String, Int, Boolean>>()
        entries.add(Triple(ALL, st.items.size, st.searching))
        val names = ArrayList<String>()
        for (a in st.addons) if (names.none { sameName(it, a.name) }) names.add(a.name)
        for (i in st.items) if (names.none { sameName(it, i.addon) }) names.add(i.addon)
        for (n in names) {
            val count = st.items.count { sameName(it.addon, n) }
            val busy = st.addons.any { it.fetching && sameName(it.name, n) }
            entries.add(Triple(n, count, busy))
        }
        for ((name, count, busy) in entries) {
            val sel = sameName(chip, name)
            val row = LinearLayout(activity).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(8f), dp(9f), dp(8f), dp(9f))
                background = GradientDrawable().apply {
                    cornerRadius = dp(10f).toFloat()
                    setColor(if (sel) accentColor else 0x14FFFFFF)
                }
                isClickable = true
                if (isTv) tvFocusable(this)
                setOnClickListener {
                    chip = name
                    renderList(true)
                }
            }
            row.addView(TextView(activity).apply {
                text = name
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
                setTextColor(if (sel) cOnAccent else cText)
                setTypeface(typeface, if (sel) Typeface.BOLD else Typeface.NORMAL)
                maxLines = 2
                ellipsize = TextUtils.TruncateAt.END
                includeFontPadding = false
            })
            row.addView(TextView(activity).apply {
                text = if (busy && count == 0) "Loading…" else "$count stream" + if (count == 1) "" else "s"
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
                setTextColor(if (sel) expr.withAlpha(cOnAccent, 0.80f) else cTextDim)
                includeFontPadding = false
            }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(2f) })
            sb.addView(row, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(6f) })
        }
    }

    private fun buildTheaterDockCard(item: Item, horizontal: Boolean): View {
        val quality = extractQualityBadge(item)
        val card = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14f), dp(14f), dp(14f), dp(14f))
            val bg = GradientDrawable().apply {
                cornerRadius = dp(18f).toFloat()
                setColor(if (item.selected) expr.withAlpha(cCardOn, 0.94f) else expr.withAlpha(cCard, 0.90f))
                setStroke(
                    dp(if (item.selected) 1.5f else 1f).coerceAtLeast(1),
                    if (item.selected) accentColor else 0x26FFFFFF,
                )
            }
            background = RippleDrawable(ColorStateList.valueOf(0x33FFFFFF), bg, bg)
            isClickable = true
            tag = item.index
            if (isTv) tvFocusable(this)
            setOnClickListener { onPick(item.index) }
            setOnLongClickListener { onLongPick(item.index); true }
        }
        val topRow = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        topRow.addView(TextView(activity).apply {
            text = quality
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            setTextColor(cOnAccent)
            setTypeface(typeface, Typeface.BOLD)
            setPadding(dp(8f), dp(3f), dp(8f), dp(3f))
            background = GradientDrawable().apply {
                cornerRadius = dp(50f).toFloat()
                setColor(accentColor)
            }
        })
        topRow.addView(TextView(activity).apply {
            text = item.addon
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            setTextColor(cTextDim)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            setPadding(dp(8f), 0, 0, 0)
        }, LinearLayout.LayoutParams(0, -2, 1f))
        card.addView(topRow, LinearLayout.LayoutParams(-1, -2))
        card.addView(TextView(activity).apply {
            text = item.title
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            setTextColor(cText)
            setTypeface(typeface, Typeface.BOLD)
            maxLines = if (horizontal) 2 else 1
            ellipsize = TextUtils.TruncateAt.END
            includeFontPadding = false
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10f) })
        if (item.sub.isNotBlank()) {
            card.addView(TextView(activity).apply {
                text = item.sub
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                setTextColor(cTextDim)
                maxLines = if (horizontal) 3 else 2
                ellipsize = TextUtils.TruncateAt.END
                includeFontPadding = false
            }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(4f) })
        }
        card.layoutParams = if (horizontal) {
            LinearLayout.LayoutParams(dp(230f), -2).apply { marginEnd = dp(10f) }
        } else {
            LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(10f) }
        }
        return card
    }

    private fun buildMatrixTile(item: Item): View {
        val quality = extractQualityBadge(item)
        val tile = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            minimumHeight = dp(112f)
            setPadding(dp(12f), dp(12f), dp(12f), dp(12f))
            val bg = GradientDrawable().apply {
                cornerRadius = dp(16f).toFloat()
                setColor(if (item.selected) cCardOn else cCard)
                setStroke(
                    dp(if (item.selected) 2f else 1f).coerceAtLeast(1),
                    if (item.selected) accentColor else 0x1FFFFFFF,
                )
            }
            background = RippleDrawable(ColorStateList.valueOf(0x33FFFFFF), bg, bg)
            isClickable = true
            tag = item.index
            if (isTv) tvFocusable(this)
            setOnClickListener { onPick(item.index) }
            setOnLongClickListener { onLongPick(item.index); true }
        }
        tile.addView(TextView(activity).apply {
            text = quality
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
            setTextColor(if (item.selected) accentColor else cText)
            setTypeface(typeface, Typeface.BOLD)
            includeFontPadding = false
        })
        tile.addView(TextView(activity).apply {
            text = item.addon
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f)
            setTextColor(accentColor)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            includeFontPadding = false
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(2f) })
        tile.addView(TextView(activity).apply {
            text = item.title
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
            setTextColor(cText)
            maxLines = 2
            ellipsize = TextUtils.TruncateAt.END
            includeFontPadding = false
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8f) })
        if (item.sub.isNotBlank()) {
            tile.addView(TextView(activity).apply {
                text = item.sub
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f)
                setTextColor(cTextDim)
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                includeFontPadding = false
            }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(3f) })
        }
        return tile
    }

    private fun addEditorialRow(num: Int, item: Item, showDivider: Boolean) {
        val row = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12f), dp(14f), dp(12f), dp(14f))
            val bg = GradientDrawable().apply { setColor(if (item.selected) 0x1AFFFFFF else 0x00000000) }
            background = RippleDrawable(ColorStateList.valueOf(0x28FFFFFF), bg, bg)
            isClickable = true
            tag = item.index
            if (isTv) tvFocusable(this)
            setOnClickListener { onPick(item.index) }
            setOnLongClickListener { onLongPick(item.index); true }
        }
        row.addView(TextView(activity).apply {
            text = "%02d".format(num)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            setTextColor(if (item.selected) accentColor else 0x66FFFFFF)
            setTypeface(typeface, Typeface.BOLD)
            includeFontPadding = false
        }, LinearLayout.LayoutParams(dp(34f), -2))
        val col = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
        col.addView(TextView(activity).apply {
            text = item.title
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            setTextColor(cText)
            setTypeface(typeface, Typeface.BOLD)
            maxLines = 2
            ellipsize = TextUtils.TruncateAt.END
            includeFontPadding = false
        })
        val meta = listOf(extractQualityBadge(item), item.addon, item.sub).filter { it.isNotBlank() }.joinToString(" · ")
        col.addView(TextView(activity).apply {
            text = meta
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            setTextColor(cTextDim)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            includeFontPadding = false
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(3f) })
        row.addView(col, LinearLayout.LayoutParams(0, -2, 1f))
        row.addView(TextView(activity).apply {
            text = "▶"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setTextColor(accentColor)
        }, LinearLayout.LayoutParams(-2, -2).apply { marginStart = dp(10f) })
        list.addView(row, LinearLayout.LayoutParams(-1, -2))
        if (showDivider) {
            list.addView(View(activity).apply { setBackgroundColor(0x1CFFFFFF) }, LinearLayout.LayoutParams(-1, dp(1f).coerceAtLeast(1)))
        }
    }

    private fun addTimelineHeader(name: String, fetching: Boolean, count: Int) {
        val row = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(4f), dp(12f), dp(8f), dp(6f))
        }
        row.addView(View(activity).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(if (fetching) 0xFFFFB74D.toInt() else accentColor)
            }
        }, LinearLayout.LayoutParams(dp(10f), dp(10f)).apply { marginEnd = dp(12f) })
        row.addView(TextView(activity).apply {
            text = name
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
            setTextColor(cText)
            setTypeface(typeface, Typeface.BOLD)
            includeFontPadding = false
        }, LinearLayout.LayoutParams(0, -2, 1f))
        row.addView(TextView(activity).apply {
            text = if (fetching) "Fetching…" else "$count"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
            setTextColor(if (fetching) 0xFFFFB74D.toInt() else cTextDim)
            includeFontPadding = false
        })
        list.addView(row, LinearLayout.LayoutParams(-1, -2))
    }

    private fun addTimelineRow(item: Item, isLastInGroup: Boolean) {
        val wrap = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.FILL_VERTICAL
            setPadding(dp(4f), 0, 0, dp(8f))
        }
        val railCol = FrameLayout(activity)
        railCol.addView(View(activity).apply {
            setBackgroundColor(if (isLastInGroup) 0x22FFFFFF else 0x44FFFFFF)
        }, FrameLayout.LayoutParams(dp(2f), -1).apply { gravity = Gravity.CENTER_HORIZONTAL })
        railCol.addView(View(activity).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(if (item.selected) accentColor else cBar)
                setStroke(dp(1.5f).coerceAtLeast(1), accentColor)
            }
        }, FrameLayout.LayoutParams(dp(8f), dp(8f)).apply { gravity = Gravity.CENTER })
        wrap.addView(railCol, LinearLayout.LayoutParams(dp(10f), -1).apply { marginEnd = dp(12f) })

        val card = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12f), dp(10f), dp(12f), dp(10f))
            val bg = GradientDrawable().apply {
                cornerRadius = dp(12f).toFloat()
                setColor(if (item.selected) cCardOn else cCard)
                setStroke(dp(1f).coerceAtLeast(1), if (item.selected) accentColor else 0x1AFFFFFF)
            }
            background = RippleDrawable(ColorStateList.valueOf(0x33FFFFFF), bg, bg)
            isClickable = true
            tag = item.index
            if (isTv) tvFocusable(this)
            setOnClickListener { onPick(item.index) }
            setOnLongClickListener { onLongPick(item.index); true }
        }
        val texts = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
        texts.addView(TextView(activity).apply {
            text = item.title
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setTextColor(cText)
            setTypeface(typeface, Typeface.BOLD)
            maxLines = 2
            ellipsize = TextUtils.TruncateAt.END
            includeFontPadding = false
        })
        if (item.sub.isNotBlank()) {
            texts.addView(TextView(activity).apply {
                text = item.sub
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
                setTextColor(cTextDim)
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                includeFontPadding = false
            }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(2f) })
        }
        card.addView(texts, LinearLayout.LayoutParams(0, -2, 1f))
        card.addView(TextView(activity).apply {
            text = extractQualityBadge(item)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f)
            setTextColor(accentColor)
            setTypeface(typeface, Typeface.BOLD)
            setPadding(dp(7f), dp(3f), dp(7f), dp(3f))
            background = GradientDrawable().apply {
                cornerRadius = dp(6f).toFloat()
                setColor(cAccentSoft)
            }
        }, LinearLayout.LayoutParams(-2, -2).apply { marginStart = dp(8f) })
        wrap.addView(card, LinearLayout.LayoutParams(0, -2, 1f))
        list.addView(wrap, LinearLayout.LayoutParams(-1, -2))
    }

    // ── television remote ──

    private fun tvFocusable(v: View) {
        v.isFocusable = true
        v.isFocusableInTouchMode = true
        v.foreground = focusRing()
    }
}
