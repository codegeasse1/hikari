package com.hikari.app.player

import android.app.Activity
import android.app.Dialog
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.ClipDrawable
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.graphics.drawable.RippleDrawable
import android.text.Editable
import android.text.TextUtils
import android.text.TextWatcher
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import androidx.core.graphics.ColorUtils
import com.hikari.app.R
import com.hikari.app.ui.AccentStore
import com.hikari.app.ui.AppFonts
import com.hikari.app.i18n.I18n
import kotlin.math.min

/**
 * Floating dark-glass "FX Studio" picture & preset controller shared across
 * every Hikari player skin (`default`, `minimal`, `cinema`, `neon`, `tv`, and
 * `testing`). Docks cleanly into a compact corner/side card without dimming
 * out the video so live colour grading remains clearly visible.
 */
internal object EnhanceStudioSheet {

    enum class Tab { LOOKS, PICTURE, ANIME4K }

    interface Callbacks {
        fun onSelectPresetKey(key: String)
        fun onPreviewDraft(draft: CustomEnhancePreset)
        fun onTemporaryCompareOriginal(showOriginal: Boolean, previewDraftIfAny: CustomEnhancePreset?)
        fun onSaveCustom(draft: CustomEnhancePreset): Boolean
        fun onDeleteCustom(preset: CustomEnhancePreset)
        fun onRestoreKey(previousKey: String)
        fun onUiStateChanged()
        fun onOpenAnime4k() {}
    }

    private data class SliderDef(
        val title: String,
        val min: Int,
        val max: Int,
        val get: (CustomEnhancePreset) -> Int,
        val set: (CustomEnhancePreset, Int) -> CustomEnhancePreset,
    )

    private data class QuickTone(
        val label: String,
        val brightness: Int,
        val saturation: Int,
        val contrast: Int,
        val gamma: Int,
        val hue: Int,
    )

    private val QUICK_TONES = listOf(
        QuickTone("Reset", 0, 0, 0, 0, 0),
        QuickTone("Vivid", 6, 24, 10, 4, 0),
        QuickTone("Cinema", -6, 6, 16, -8, -8),
        QuickTone("Warm", 4, 10, 6, 4, 12),
        QuickTone("Anime", 8, 32, 14, 6, 0),
        QuickTone("Bright", 14, 6, 6, 12, 0),
    )

    fun show(
        activity: Activity,
        skin: String,
        tvMode: Boolean,
        isHdr: Boolean,
        initialTab: Tab,
        initialKey: String,
        initialCustoms: List<CustomEnhancePreset>,
        editingExisting: CustomEnhancePreset?,
        callbacks: Callbacks,
    ): Dialog {
        val density = activity.resources.displayMetrics.density
        fun dp(v: Float): Int = (v * density).toInt()
        fun TextView.dpSize(sp: Float) {
            setTextSize(TypedValue.COMPLEX_UNIT_PX, sp * density)
        }

        val accentSpec = AccentStore.player(activity)
        val studioHex = runCatching { com.hikari.app.customization.HikariCustomStore.current().playerCustomAccentHex }.getOrNull()
        val studioArgb = if (!studioHex.isNullOrBlank() && studioHex != "#00B4DB") {
            argbOf(com.hikari.app.customization.HikariCustomStore.parseHexColor(studioHex, accentSpec.mid))
        } else null
        val exprAccent = if (com.hikari.app.ui.theme.ExpressiveRuntimePalette.active) com.hikari.app.ui.theme.ExpressiveRuntimePalette.cinemaPrimary() else null
        val accentStart = studioArgb ?: exprAccent ?: argbOf(accentSpec.start)
        val accentEnd = studioArgb ?: exprAccent ?: argbOf(accentSpec.end)
        val accentMid = studioArgb ?: exprAccent ?: argbOf(accentSpec.mid)
        val onAccent = if (ColorUtils.calculateLuminance(accentMid) > 0.5) {
            (if (com.hikari.app.ui.theme.ExpressiveRuntimePalette.active) com.hikari.app.ui.theme.ExpressiveRuntimePalette.cinemaOnPrimary() else 0xFF0A0D14.toInt())
        } else {
            0xFFFFFFFF.toInt()
        }

        val normSkin = PlayerSkins.normalize(skin)
        val cardBg = when (normSkin) {
            PlayerSkins.CINEMA -> if (com.hikari.app.ui.theme.ExpressiveRuntimePalette.active) com.hikari.app.ui.theme.ExpressiveRuntimePalette.withAlpha(com.hikari.app.ui.theme.ExpressiveRuntimePalette.cinemaSurfaceLow(), 0.94f) else 0xEE0D0F15.toInt()
            PlayerSkins.MINIMAL -> if (com.hikari.app.ui.theme.ExpressiveRuntimePalette.active) com.hikari.app.ui.theme.ExpressiveRuntimePalette.withAlpha(com.hikari.app.ui.theme.ExpressiveRuntimePalette.cinemaSurfaceLow(), 0.94f) else 0xE612151C.toInt()
            PlayerSkins.NEON -> if (com.hikari.app.ui.theme.ExpressiveRuntimePalette.active) com.hikari.app.ui.theme.ExpressiveRuntimePalette.withAlpha(com.hikari.app.ui.theme.ExpressiveRuntimePalette.cinemaSurfaceLow(), 0.94f) else 0xE8121422.toInt()
            PlayerSkins.TV -> if (com.hikari.app.ui.theme.ExpressiveRuntimePalette.active) com.hikari.app.ui.theme.ExpressiveRuntimePalette.withAlpha(com.hikari.app.ui.theme.ExpressiveRuntimePalette.cinemaSurfaceLow(), 0.96f) else 0xF0131722.toInt()
            PlayerSkins.TESTING -> if (com.hikari.app.ui.theme.ExpressiveRuntimePalette.active) com.hikari.app.ui.theme.ExpressiveRuntimePalette.withAlpha(com.hikari.app.ui.theme.ExpressiveRuntimePalette.cinemaSurfaceLow(), 0.97f) else 0xF712141B.toInt()
            else -> if (com.hikari.app.ui.theme.ExpressiveRuntimePalette.active) com.hikari.app.ui.theme.ExpressiveRuntimePalette.withAlpha(com.hikari.app.ui.theme.ExpressiveRuntimePalette.cinemaSurfaceLow(), 0.94f) else 0xE8141822.toInt()
        }
        val cardBorder = when (normSkin) {
            PlayerSkins.NEON -> ColorUtils.setAlphaComponent(accentMid, 0xBF)
            PlayerSkins.TESTING -> if (com.hikari.app.ui.theme.ExpressiveRuntimePalette.active) com.hikari.app.ui.theme.ExpressiveRuntimePalette.cinemaOutline() else 0x1FFFFFFF
            else -> 0x2FFFFFFF
        }

        val dm = activity.resources.displayMetrics
        val isPortrait = activity.resources.configuration.orientation == Configuration.ORIENTATION_PORTRAIT
        val widthPx = when {
            tvMode -> dp(344f)
            isPortrait -> min(dm.widthPixels - dp(24f), dp(360f))
            else -> min(dp(322f), (dm.widthPixels * 0.44f).toInt())
        }
        val maxHeightPx = when {
            isPortrait -> (dm.heightPixels * 0.60f).toInt()
            else -> (dm.heightPixels * 0.88f).toInt()
        }

        var committedKey = initialKey
        var activeTab = initialTab
        var customs = initialCustoms.toList()
        var currentEditing: CustomEnhancePreset? = editingExisting
        var draft: CustomEnhancePreset = editingExisting?.copy()
            ?: CustomEnhancePreset(id = CustomEnhancePreset.newId(), name = "")
        var hasUnsavedPreview = false

        val dialog = Dialog(activity, android.R.style.Theme_Translucent_NoTitleBar).apply {
            setCanceledOnTouchOutside(true)
        }

        // ---- Card Container -------------------------------------------------
        val card = object : LinearLayout(activity) {
            override fun onMeasure(widthSpec: Int, heightSpec: Int) {
                val hMode = View.MeasureSpec.getMode(heightSpec)
                val hSize = View.MeasureSpec.getSize(heightSpec)
                val cappedH = if (hMode == View.MeasureSpec.UNSPECIFIED) maxHeightPx else min(hSize, maxHeightPx)
                super.onMeasure(
                    View.MeasureSpec.makeMeasureSpec(widthPx, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(cappedH, View.MeasureSpec.AT_MOST),
                )
            }
        }.apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(18f).toFloat()
                setColor(cardBg)
                setStroke(dp(1f), cardBorder)
            }
            elevation = dp(16f).toFloat()
            clipToPadding = false
            setPadding(dp(12f), dp(10f), dp(12f), dp(10f))
            // Keep taps inside card from dismissing outside
            isClickable = true
            isFocusable = false
        }

        // ---- Header Row: FX Studio + Compare + Reset + Close ----------------
        val statusBadge = TextView(activity).apply {
            dpSize(10f)
            includeFontPadding = false
            typeface = Typeface.DEFAULT_BOLD
            setTextColor((if (com.hikari.app.ui.theme.ExpressiveRuntimePalette.active) com.hikari.app.ui.theme.ExpressiveRuntimePalette.cinemaOnSurfaceVariant() else 0xFF94A3B8.toInt()))
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }

        fun updateHeaderStatus(comparingOriginal: Boolean = false) {
            if (comparingOriginal) {
                statusBadge.text = I18n.t("Original")
                statusBadge.setTextColor(accentStart)
                return
            }
            if (activeTab == Tab.PICTURE && hasUnsavedPreview) {
                statusBadge.text = I18n.t("Live preview")
                statusBadge.setTextColor(accentStart)
                return
            }
            val label = if (CustomEnhancePreset.isCustomKey(committedKey)) {
                customs.firstOrNull { it.key() == committedKey }?.displayName() ?: I18n.t("Custom")
            } else {
                val p = EnhancePreset.fromKey(committedKey)
                if (p == EnhancePreset.NATURAL) I18n.t("Original") else I18n.t(p.label)
            }
            statusBadge.text = label
            statusBadge.setTextColor(
                if (committedKey == EnhancePreset.NATURAL.key) (if (com.hikari.app.ui.theme.ExpressiveRuntimePalette.active) com.hikari.app.ui.theme.ExpressiveRuntimePalette.cinemaOnSurfaceVariant() else 0xFF94A3B8.toInt()) else accentStart
            )
        }

        val headerRow = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val fxBadge = TextView(activity).apply {
            text = "FX"
            dpSize(9.5f)
            typeface = Typeface.DEFAULT_BOLD
            includeFontPadding = false
            gravity = Gravity.CENTER
            setTextColor(onAccent)
            setPadding(dp(6f), dp(3f), dp(6f), dp(3f))
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(accentStart, accentEnd),
            ).apply {
                cornerRadius = dp(6f).toFloat()
            }
        }
        headerRow.addView(fxBadge, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { marginEnd = dp(7f) })

        val titleCol = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
        }
        titleCol.addView(TextView(activity).apply {
            text = I18n.t("Studio")
            dpSize(13.5f)
            typeface = Typeface.DEFAULT_BOLD
            includeFontPadding = false
            setTextColor(0xFFFFFFFF.toInt())
        })
        titleCol.addView(statusBadge)
        headerRow.addView(titleCol, LinearLayout.LayoutParams(
            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f
        ))

        fun iconBtn(drawable: Drawable, contentDesc: String): ImageView =
            ImageView(activity).apply {
                setImageDrawable(drawable)
                contentDescription = contentDesc
                scaleType = ImageView.ScaleType.CENTER
                val size = dp(28f)
                layoutParams = LinearLayout.LayoutParams(size, size).apply {
                    marginStart = dp(5f)
                }
                background = pillRipple(0x16FFFFFF, 0x33FFFFFF, dp(9f).toFloat(), 0x1EFFFFFF)
                isClickable = true
                isFocusable = true
            }

        val compareBtn = iconBtn(SplitCompareDrawable(density), I18n.t("Hold to compare"))
        compareBtn.setOnTouchListener { v, ev ->
            when (ev.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    v.isPressed = true
                    updateHeaderStatus(comparingOriginal = true)
                    callbacks.onTemporaryCompareOriginal(true, null)
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    v.isPressed = false
                    updateHeaderStatus(comparingOriginal = false)
                    val activeDraft = if (activeTab == Tab.PICTURE && hasUnsavedPreview) draft else null
                    callbacks.onTemporaryCompareOriginal(false, activeDraft)
                    true
                }
                else -> false
            }
        }
        headerRow.addView(compareBtn)

        val resetBtn = iconBtn(ResetGlyphDrawable(density), I18n.t("Reset"))
        headerRow.addView(resetBtn)

        val closeBtn = iconBtn(CloseGlyphDrawable(density), I18n.t("Close"))
        closeBtn.setOnClickListener { dialog.dismiss() }
        headerRow.addView(closeBtn)

        card.addView(headerRow, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(9f) })

        // ---- Segmented Pill Tabs: Looks | Picture ---------------------------
        val tabBar = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(3f), dp(3f), dp(3f), dp(3f))
            background = GradientDrawable().apply {
                cornerRadius = dp(11f).toFloat()
                setColor(0x14FFFFFF)
                setStroke(dp(0.8f), 0x1FFFFFFF)
            }
        }

        fun makeTabBtn(icon: Drawable, title: String): LinearLayout {
            val pill = LinearLayout(activity).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
                setPadding(dp(10f), dp(6f), dp(10f), dp(6f))
                isClickable = true
                isFocusable = true
            }
            pill.addView(ImageView(activity).apply {
                setImageDrawable(icon)
                layoutParams = LinearLayout.LayoutParams(dp(14f), dp(14f)).apply {
                    marginEnd = dp(5f)
                }
            })
            pill.addView(TextView(activity).apply {
                text = title
                dpSize(11.5f)
                typeface = Typeface.DEFAULT_BOLD
                includeFontPadding = false
                maxLines = 1
            })
            return pill
        }

        val looksTabBtn = makeTabBtn(PaletteGlyphDrawable(density), I18n.t("Looks"))
        val pictureTabBtn = makeTabBtn(SlidersGlyphDrawable(density), I18n.t("Picture"))
        val anime4kTabBtn = makeTabBtn(SplitCompareDrawable(density), I18n.t("Anime4K"))
        tabBar.addView(looksTabBtn, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        tabBar.addView(pictureTabBtn, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        tabBar.addView(anime4kTabBtn, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        card.addView(tabBar, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(10f) })

        // ---- Body Container (Looks Pane / Picture Pane) ---------------------
        val bodyFlipper = FrameLayout(activity)
        val looksPane = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
        val pictureScroll = ScrollView(activity).apply {
            isVerticalScrollBarEnabled = false
            isFillViewport = true
        }
        val picturePane = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
        pictureScroll.addView(picturePane)
        bodyFlipper.addView(looksPane)
        bodyFlipper.addView(pictureScroll)
        card.addView(bodyFlipper, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 1f
        ))

        // Forward references for cross-tab refreshes
        var syncLooksCards: () -> Unit = {}
        var loadDraftIntoPictureUi: (CustomEnhancePreset, CustomEnhancePreset?) -> Unit = { _, _ -> }
        var switchTab: (Tab) -> Unit = {}

        // ---- Build Looks Pane ----------------------------------------------
        val swatchStrip = HorizontalScrollView(activity).apply {
            isHorizontalScrollBarEnabled = false
            clipToPadding = false
        }
        val swatchRow = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        swatchStrip.addView(swatchRow)
        looksPane.addView(swatchStrip, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ))

        val lookHint = TextView(activity).apply {
            dpSize(10.5f)
            includeFontPadding = false
            setTextColor((if (com.hikari.app.ui.theme.ExpressiveRuntimePalette.active) com.hikari.app.ui.theme.ExpressiveRuntimePalette.cinemaOnSurfaceVariant() else 0xFF94A3B8.toInt()))
            maxLines = 2
            ellipsize = TextUtils.TruncateAt.END
        }
        looksPane.addView(lookHint, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(7f); bottomMargin = dp(9f) })

        // Bottom quick-action strip in Looks
        val looksFooter = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val createOrEditPill = TextView(activity).apply {
            dpSize(11.5f)
            typeface = Typeface.DEFAULT_BOLD
            includeFontPadding = false
            gravity = Gravity.CENTER
            setTextColor(0xFFFFFFFF.toInt())
            setPadding(dp(12f), dp(8f), dp(12f), dp(8f))
            isClickable = true
            isFocusable = true
        }
        looksFooter.addView(createOrEditPill, LinearLayout.LayoutParams(
            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f
        ))

        if (isHdr) {
            val hdrChip = TextView(activity).apply {
                text = "HDR Safe"
                dpSize(10f)
                typeface = Typeface.DEFAULT_BOLD
                includeFontPadding = false
                setTextColor(accentStart)
                setPadding(dp(8f), dp(5f), dp(8f), dp(5f))
                background = GradientDrawable().apply {
                    cornerRadius = dp(8f).toFloat()
                    setColor(ColorUtils.setAlphaComponent(accentMid, 0x26))
                    setStroke(dp(0.8f), ColorUtils.setAlphaComponent(accentMid, 0x66))
                }
            }
            looksFooter.addView(hdrChip, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { marginStart = dp(7f) })
        }
        looksPane.addView(looksFooter)

        syncLooksCards = {
            swatchRow.removeAllViews()
            val builtIns = EnhancePreset.entries

            fun buildCard(
                key: String,
                label: String,
                isCustom: Boolean,
                colors: IntArray,
                onTap: () -> Unit,
                onEditTap: (() -> Unit)? = null,
            ): LinearLayout {
                val selected = key == committedKey
                val holder = LinearLayout(activity).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER_HORIZONTAL
                    layoutParams = LinearLayout.LayoutParams(dp(64f), ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                        marginEnd = dp(8f)
                    }
                    isClickable = true
                    isFocusable = true
                    setOnClickListener { onTap() }
                    if (onEditTap != null) {
                        setOnLongClickListener { onEditTap(); true }
                    }
                }
                val thumbBox = FrameLayout(activity).apply {
                    background = GradientDrawable().apply {
                        cornerRadius = dp(11f).toFloat()
                        setColor(if (com.hikari.app.ui.theme.ExpressiveRuntimePalette.active) com.hikari.app.ui.theme.ExpressiveRuntimePalette.cinemaBg() else 0xFF0A0D13.toInt())
                        setStroke(
                            if (selected) dp(2f) else dp(1f),
                            if (selected) accentStart else 0x2EFFFFFF,
                        )
                    }
                    setPadding(dp(2.5f), dp(2.5f), dp(2.5f), dp(2.5f))
                }
                val preview = View(activity).apply {
                    background = GradientDrawable(
                        GradientDrawable.Orientation.TL_BR,
                        colors,
                    ).apply {
                        cornerRadius = dp(8.5f).toFloat()
                    }
                }
                thumbBox.addView(preview, FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
                ))
                if (isCustom) {
                    val badge = TextView(activity).apply {
                        text = "★"
                        dpSize(9f)
                        includeFontPadding = false
                        setTextColor(0xFFFFFFFF.toInt())
                        gravity = Gravity.CENTER
                        background = GradientDrawable().apply {
                            shape = GradientDrawable.OVAL
                            setColor(0x88000000.toInt())
                        }
                    }
                    thumbBox.addView(badge, FrameLayout.LayoutParams(dp(16f), dp(16f)).apply {
                        gravity = Gravity.TOP or Gravity.END
                        topMargin = dp(3f)
                        marginEnd = dp(3f)
                    })
                }
                holder.addView(thumbBox, LinearLayout.LayoutParams(dp(64f), dp(44f)))

                holder.addView(TextView(activity).apply {
                    text = label
                    dpSize(10.5f)
                    includeFontPadding = false
                    typeface = if (selected) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                    setTextColor(if (selected) accentStart else 0xFFCBD5E1.toInt())
                    maxLines = 1
                    ellipsize = TextUtils.TruncateAt.END
                    gravity = Gravity.CENTER
                }, LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = dp(5f) })

                return holder
            }

            for (ep in builtIns) {
                val label = if (ep == EnhancePreset.NATURAL) I18n.t("Original") else I18n.t(ep.label)
                swatchRow.addView(
                    buildCard(
                        key = ep.key,
                        label = label,
                        isCustom = false,
                        colors = presetSwatchColors(ep),
                        onTap = {
                            if (hasUnsavedPreview) {
                                hasUnsavedPreview = false
                            }
                            committedKey = ep.key
                            callbacks.onSelectPresetKey(ep.key)
                            callbacks.onUiStateChanged()
                            syncLooksCards()
                            updateHeaderStatus()
                        },
                    )
                )
            }

            for (c in customs) {
                swatchRow.addView(
                    buildCard(
                        key = c.key(),
                        label = c.displayName(),
                        isCustom = true,
                        colors = customSwatchColors(c, accentStart, accentEnd),
                        onTap = {
                            if (committedKey == c.key()) {
                                loadDraftIntoPictureUi(c.copy(), c)
                                switchTab(Tab.PICTURE)
                            } else {
                                hasUnsavedPreview = false
                                committedKey = c.key()
                                callbacks.onSelectPresetKey(c.key())
                                callbacks.onUiStateChanged()
                                syncLooksCards()
                                updateHeaderStatus()
                            }
                        },
                        onEditTap = {
                            loadDraftIntoPictureUi(c.copy(), c)
                            switchTab(Tab.PICTURE)
                        },
                    )
                )
            }

            val activeCustom = if (CustomEnhancePreset.isCustomKey(committedKey)) {
                customs.firstOrNull { it.key() == committedKey }
            } else null

            lookHint.text = when {
                activeCustom != null -> "${activeCustom.summary()}  ·  ${I18n.t("Tap card again to edit")}"
                else -> I18n.t(EnhancePreset.fromKey(committedKey).desc)
            }

            if (activeCustom != null) {
                createOrEditPill.text = I18n.t("Edit \"%s\"").replace("%s", activeCustom.displayName())
                createOrEditPill.setTextColor(onAccent)
                createOrEditPill.background = pillRipple(
                    accentMid, accentStart, dp(10f).toFloat(), 0x33FFFFFF
                )
                createOrEditPill.setOnClickListener {
                    loadDraftIntoPictureUi(activeCustom.copy(), activeCustom)
                    switchTab(Tab.PICTURE)
                }
            } else {
                createOrEditPill.text = "+ " + I18n.t("Create custom preset")
                createOrEditPill.setTextColor(0xFFFFFFFF.toInt())
                createOrEditPill.background = pillRipple(
                    ColorUtils.setAlphaComponent(accentMid, 0x38),
                    ColorUtils.setAlphaComponent(accentStart, 0x80),
                    dp(10f).toFloat(),
                    0x2AFFFFFF,
                )
                createOrEditPill.setOnClickListener {
                    loadDraftIntoPictureUi(
                        CustomEnhancePreset(id = CustomEnhancePreset.newId(), name = ""),
                        null,
                    )
                    switchTab(Tab.PICTURE)
                }
            }
            AppFonts.applyToViewTree(swatchRow, AppFonts.appTypeface(activity))
        }

        // ---- Build Picture Pane (Quick Chips + Name + 5 Sleek Sliders + Pills) ----
        val quickStrip = HorizontalScrollView(activity).apply {
            isHorizontalScrollBarEnabled = false
        }
        val quickRow = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        quickStrip.addView(quickRow)
        picturePane.addView(quickStrip, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(8f) })

        val nameRow = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = GradientDrawable().apply {
                cornerRadius = dp(10f).toFloat()
                setColor(0x16FFFFFF)
                setStroke(dp(0.9f), 0x2FFFFFFF)
            }
            setPadding(dp(10f), dp(5f), dp(8f), dp(5f))
        }
        val clearNameBtn = TextView(activity).apply {
            text = "✕"
            dpSize(11f)
            includeFontPadding = false
            gravity = Gravity.CENTER
            setTextColor((if (com.hikari.app.ui.theme.ExpressiveRuntimePalette.active) com.hikari.app.ui.theme.ExpressiveRuntimePalette.cinemaOnSurfaceVariant() else 0xFF94A3B8.toInt()))
            visibility = View.GONE
            setPadding(dp(6f), dp(2f), dp(4f), dp(2f))
            isClickable = true
            isFocusable = true
        }
        val nameInput = EditText(activity).apply {
            hint = I18n.t("Preset name")
            setText(draft.name)
            setTextColor(0xFFFFFFFF.toInt())
            setHintTextColor(0xFF7D8798.toInt())
            background = ColorDrawable(0x00000000)
            isSingleLine = true
            imeOptions = EditorInfo.IME_ACTION_DONE
            dpSize(12.5f)
            setPadding(0, dp(2f), 0, dp(2f))
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, st: Int, c: Int, a: Int) {}
                override fun onTextChanged(s: CharSequence?, st: Int, b: Int, c: Int) {}
                override fun afterTextChanged(s: Editable?) {
                    clearNameBtn.visibility = if (s.isNullOrEmpty()) View.GONE else View.VISIBLE
                }
            })
        }
        clearNameBtn.setOnClickListener { nameInput.setText("") }
        nameRow.addView(nameInput, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        nameRow.addView(clearNameBtn)
        picturePane.addView(nameRow, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(8f) })

        val sliderDefs = listOf(
            SliderDef(I18n.t("Brightness"), -100, 100, { it.brightness }) { p, v -> p.copy(brightness = v) },
            SliderDef(I18n.t("Saturation"), -100, 100, { it.saturation }) { p, v -> p.copy(saturation = v) },
            SliderDef(I18n.t("Contrast"), -100, 100, { it.contrast }) { p, v -> p.copy(contrast = v) },
            SliderDef(I18n.t("Gamma"), -100, 100, { it.gamma }) { p, v -> p.copy(gamma = v) },
            SliderDef(I18n.t("Hue"), -180, 180, { it.hue }) { p, v -> p.copy(hue = v) },
        )

        val sliderBars = ArrayList<SeekBar>(sliderDefs.size)
        val sliderValues = ArrayList<TextView>(sliderDefs.size)

        fun formatVal(v: Int): String = (if (v > 0) "+" else "") + v.toString()

        fun refreshSliderViews() {
            for (i in sliderDefs.indices) {
                val def = sliderDefs[i]
                val v = def.get(draft)
                sliderBars[i].progress = v - def.min
                val valView = sliderValues[i]
                valView.text = formatVal(v)
                valView.setTextColor(if (v != 0) accentStart else 0xFF8C97AA.toInt())
            }
        }

        for (def in sliderDefs) {
            val row = LinearLayout(activity).apply {
                orientation = LinearLayout.VERTICAL
            }
            val head = LinearLayout(activity).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            head.addView(TextView(activity).apply {
                text = def.title
                dpSize(11.5f)
                includeFontPadding = false
                setTextColor(0xFFE5EAF3.toInt())
            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

            val valText = TextView(activity).apply {
                dpSize(11.5f)
                typeface = Typeface.DEFAULT_BOLD
                includeFontPadding = false
                setPadding(dp(6f), dp(1f), dp(2f), dp(1f))
                isClickable = true
                isFocusable = true
            }
            head.addView(valText)
            row.addView(head)

            val bar = SeekBar(activity).apply {
                max = def.max - def.min
                progress = def.get(draft) - def.min
                splitTrack = false
                progressDrawable = buildSliderTrack(density, accentStart)
                thumb = buildSliderThumb(density, accentStart)
                thumbOffset = dp(6f)
                setPadding(dp(7f), dp(3f), dp(7f), dp(3f))
                minHeight = dp(20f)
            }
            valText.setOnClickListener {
                draft = def.set(draft, 0)
                hasUnsavedPreview = true
                refreshSliderViews()
                updateHeaderStatus()
                callbacks.onPreviewDraft(draft)
            }
            bar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                    if (!fromUser) return
                    val v = (progress + def.min).coerceIn(def.min, def.max)
                    draft = def.set(draft, v)
                    valText.text = formatVal(v)
                    valText.setTextColor(if (v != 0) accentStart else 0xFF8C97AA.toInt())
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {
                    hasUnsavedPreview = true
                    updateHeaderStatus()
                    callbacks.onPreviewDraft(draft)
                }
            })
            row.addView(bar, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(1f)
                bottomMargin = dp(5f)
            })
            sliderBars.add(bar)
            sliderValues.add(valText)
            picturePane.addView(row)
        }

        for (qt in QUICK_TONES) {
            val chip = TextView(activity).apply {
                text = I18n.t(qt.label)
                dpSize(10.5f)
                typeface = Typeface.DEFAULT_BOLD
                includeFontPadding = false
                setTextColor(0xFFDDE3EE.toInt())
                setPadding(dp(10f), dp(5f), dp(10f), dp(5f))
                background = pillRipple(0x18FFFFFF, 0x30FFFFFF, dp(8f).toFloat(), 0x26FFFFFF)
                isClickable = true
                isFocusable = true
                setOnClickListener {
                    draft = draft.copy(
                        brightness = qt.brightness,
                        saturation = qt.saturation,
                        contrast = qt.contrast,
                        gamma = qt.gamma,
                        hue = qt.hue,
                    )
                    if (nameInput.text.isNullOrBlank() && qt.label != "Reset") {
                        nameInput.setText(qt.label)
                        nameInput.setSelection(nameInput.text?.length ?: 0)
                    }
                    hasUnsavedPreview = true
                    refreshSliderViews()
                    updateHeaderStatus()
                    callbacks.onPreviewDraft(draft)
                }
            }
            quickRow.addView(chip, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { marginEnd = dp(6f) })
        }

        val actionBar = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        fun actionPill(
            label: String,
            fillColor: Int,
            strokeColor: Int,
            textColor: Int,
            onClick: () -> Unit,
        ): TextView = TextView(activity).apply {
            text = label
            dpSize(12f)
            typeface = Typeface.DEFAULT_BOLD
            includeFontPadding = false
            gravity = Gravity.CENTER
            setTextColor(textColor)
            setPadding(dp(10f), dp(9f), dp(10f), dp(9f))
            background = pillRipple(fillColor, strokeColor, dp(10f).toFloat(), 0x2EFFFFFF)
            isClickable = true
            isFocusable = true
            setOnClickListener { onClick() }
        }

        val deleteBtn = actionPill(
            I18n.t("Delete"),
            0x2CEF4444,
            0x66EF4444,
            0xFFFCA5A5.toInt(),
        ) {
            val target = currentEditing ?: return@actionPill
            hasUnsavedPreview = false
            callbacks.onDeleteCustom(target)
            customs = customs.filterNot { it.id == target.id }
            if (committedKey == target.key()) {
                committedKey = EnhancePreset.NATURAL.key
            }
            currentEditing = null
            callbacks.onUiStateChanged()
            if (initialTab == Tab.PICTURE) {
                dialog.dismiss()
            } else {
                syncLooksCards()
                updateHeaderStatus()
                switchTab(Tab.LOOKS)
            }
        }

        val cancelBtn = actionPill(
            I18n.t("Cancel"),
            0x18FFFFFF,
            0x2EFFFFFF,
            0xFFE2E8F0.toInt(),
        ) {
            if (hasUnsavedPreview) {
                hasUnsavedPreview = false
                callbacks.onRestoreKey(committedKey)
            }
            if (initialTab == Tab.PICTURE) dialog.dismiss() else switchTab(Tab.LOOKS)
        }

        val saveBtn = actionPill(
            I18n.t("Save"),
            accentMid,
            accentStart,
            onAccent,
        ) {
            val clean = CustomEnhancePreset.cleanName(nameInput.text?.toString().orEmpty())
            val finalDraft = draft.copy(name = clean.ifBlank { I18n.t("Custom") })
            if (callbacks.onSaveCustom(finalDraft)) {
                hasUnsavedPreview = false
                val idx = customs.indexOfFirst { it.id == finalDraft.id }
                customs = if (idx >= 0) {
                    customs.toMutableList().apply { set(idx, finalDraft) }
                } else {
                    customs + finalDraft
                }
                committedKey = finalDraft.key()
                currentEditing = finalDraft
                callbacks.onUiStateChanged()
                syncLooksCards()
                updateHeaderStatus()
                switchTab(Tab.LOOKS)
            }
        }

        actionBar.addView(deleteBtn, LinearLayout.LayoutParams(
            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f
        ).apply { marginEnd = dp(6f) })
        actionBar.addView(cancelBtn, LinearLayout.LayoutParams(
            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f
        ).apply { marginEnd = dp(6f) })
        actionBar.addView(saveBtn, LinearLayout.LayoutParams(
            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.15f
        ))
        picturePane.addView(actionBar, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(4f) })

        loadDraftIntoPictureUi = { newDraft, editing ->
            draft = newDraft
            currentEditing = editing
            nameInput.setText(newDraft.name)
            clearNameBtn.visibility = if (newDraft.name.isEmpty()) View.GONE else View.VISIBLE
            deleteBtn.visibility = if (editing != null) View.VISIBLE else View.GONE
            hasUnsavedPreview = editing == null && !newDraft.isNeutral()
            refreshSliderViews()
        }

        switchTab = { tab ->
            activeTab = tab
            val looksOn = tab == Tab.LOOKS
            looksPane.visibility = if (looksOn) View.VISIBLE else View.GONE
            pictureScroll.visibility = if (!looksOn) View.VISIBLE else View.GONE

            fun styleTab(pill: LinearLayout, active: Boolean) {
                pill.background = if (active) {
                    GradientDrawable(
                        GradientDrawable.Orientation.LEFT_RIGHT,
                        intArrayOf(accentStart, accentMid),
                    ).apply { cornerRadius = dp(8.5f).toFloat() }
                } else {
                    null
                }
                val txt = pill.getChildAt(1) as TextView
                val ico = pill.getChildAt(0) as ImageView
                txt.setTextColor(if (active) onAccent else 0xFF9AA6B8.toInt())
                (ico.drawable as? TintedGlyphDrawable)?.glyphTint = if (active) onAccent else 0xFF9AA6B8.toInt()
                ico.invalidate()
            }

            styleTab(looksTabBtn, looksOn)
            styleTab(pictureTabBtn, !looksOn && tab != Tab.ANIME4K)
            styleTab(anime4kTabBtn, tab == Tab.ANIME4K)
            updateHeaderStatus()
        }

        anime4kTabBtn.setOnClickListener {
            if (hasUnsavedPreview) {
                hasUnsavedPreview = false
                callbacks.onRestoreKey(committedKey)
            }
            dialog.dismiss()
            callbacks.onOpenAnime4k()
        }

        looksTabBtn.setOnClickListener {
            if (activeTab == Tab.PICTURE && hasUnsavedPreview) {
                hasUnsavedPreview = false
                callbacks.onRestoreKey(committedKey)
            }
            switchTab(Tab.LOOKS)
        }
        pictureTabBtn.setOnClickListener {
            if (activeTab != Tab.PICTURE) {
                val activeCustom = if (CustomEnhancePreset.isCustomKey(committedKey)) {
                    customs.firstOrNull { it.key() == committedKey }
                } else null
                if (activeCustom != null) {
                    loadDraftIntoPictureUi(activeCustom.copy(), activeCustom)
                } else {
                    loadDraftIntoPictureUi(
                        CustomEnhancePreset(id = CustomEnhancePreset.newId(), name = ""),
                        null,
                    )
                }
                switchTab(Tab.PICTURE)
            }
        }

        resetBtn.setOnClickListener {
            if (activeTab == Tab.PICTURE) {
                draft = draft.copy(brightness = 0, saturation = 0, contrast = 0, gamma = 0, hue = 0)
                hasUnsavedPreview = true
                refreshSliderViews()
                updateHeaderStatus()
                callbacks.onPreviewDraft(draft)
            } else {
                hasUnsavedPreview = false
                committedKey = EnhancePreset.NATURAL.key
                callbacks.onSelectPresetKey(EnhancePreset.NATURAL.key)
                callbacks.onUiStateChanged()
                syncLooksCards()
                updateHeaderStatus()
            }
        }

        // Initial hydration
        loadDraftIntoPictureUi(draft, currentEditing)
        syncLooksCards()
        switchTab(initialTab)
        AppFonts.applyToViewTree(card, AppFonts.appTypeface(activity))

        // Mount card cleanly inside a corner-anchored window (zero fullscreen dim)
        val host = FrameLayout(activity)
        val cardLp = FrameLayout.LayoutParams(widthPx, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            when {
                tvMode -> {
                    gravity = Gravity.END or Gravity.CENTER_VERTICAL
                    marginEnd = dp(18f)
                }
                isPortrait -> {
                    gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
                    bottomMargin = dp(18f)
                }
                else -> {
                    gravity = Gravity.TOP or Gravity.START
                    topMargin = dp(14f)
                    marginStart = dp(14f)
                }
            }
        }
        // Tapping unobstructed video outside the Studio card closes cleanly
        host.setOnClickListener { dialog.dismiss() }
        host.addView(card, cardLp)

        dialog.setContentView(
            host,
            ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            ),
        )
        dialog.window?.apply {
            setBackgroundDrawable(ColorDrawable(0x00000000))
            setDimAmount(0f)
            clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT)
            setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_PAN)
        }

        val restoreIfNeeded = {
            if (hasUnsavedPreview) {
                hasUnsavedPreview = false
                callbacks.onRestoreKey(committedKey)
            }
        }
        dialog.setOnCancelListener { restoreIfNeeded() }
        dialog.setOnDismissListener { restoreIfNeeded() }

        dialog.show()
        card.alpha = 0f
        card.scaleX = 0.96f
        card.scaleY = 0.96f
        card.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(170L).start()
        return dialog
    }

    private fun argbOf(c: androidx.compose.ui.graphics.Color): Int {
        val r = (c.red * 255f + 0.5f).toInt().coerceIn(0, 255)
        val g = (c.green * 255f + 0.5f).toInt().coerceIn(0, 255)
        val b = (c.blue * 255f + 0.5f).toInt().coerceIn(0, 255)
        val a = (c.alpha * 255f + 0.5f).toInt().coerceIn(0, 255)
        return (a shl 24) or (r shl 16) or (g shl 8) or b
    }

    private fun presetSwatchColors(p: EnhancePreset): IntArray = when (p) {
        EnhancePreset.NATURAL -> intArrayOf(0xFF1A202C.toInt(), 0xFF0F131A.toInt())
        EnhancePreset.VIBRANT -> intArrayOf(0xFF0EA5E9.toInt(), 0xFF7C3AED.toInt())
        EnhancePreset.MOVIE -> intArrayOf(0xFF1E293B.toInt(), 0xFF0B1120.toInt())
        EnhancePreset.CINEMATIC -> intArrayOf(0xFF0F766E.toInt(), 0xFFB45309.toInt())
        EnhancePreset.WARM -> intArrayOf(0xFFEA580C.toInt(), 0xFF7C2D12.toInt())
        EnhancePreset.COOL -> intArrayOf(0xFF2563EB.toInt(), 0xFF0E7490.toInt())
        EnhancePreset.ANIME -> intArrayOf(0xFFEC4899.toInt(), 0xFF6366F1.toInt())
        EnhancePreset.BRIGHT -> intArrayOf(0xFF38BDF8.toInt(), 0xFF93C5FD.toInt())
    }

    private fun customSwatchColors(c: CustomEnhancePreset, accentA: Int, accentB: Int): IntArray {
        val baseA = ColorUtils.blendARGB(accentA, 0xFF1F2937.toInt(), 0.35f)
        val baseB = ColorUtils.blendARGB(accentB, 0xFF0F172A.toInt(), if (c.brightness < 0) 0.65f else 0.30f)
        return intArrayOf(baseA, baseB)
    }

    private fun pillRipple(fill: Int, stroke: Int, radius: Float, rippleColor: Int): Drawable {
        val bg = GradientDrawable().apply {
            cornerRadius = radius
            setColor(fill)
            setStroke(2, stroke)
        }
        return RippleDrawable(ColorStateList.valueOf(rippleColor), bg, bg)
    }

    private fun buildSliderTrack(density: Float, accent: Int): Drawable {
        val h = (4f * density).toInt().coerceAtLeast(4)
        val r = h / 2f
        val bg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = r
            setColor(0x2DFFFFFF)
            setSize(-1, h)
        }
        val fg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = r
            setColor(accent)
            setSize(-1, h)
        }
        val clip = ClipDrawable(fg, Gravity.START, ClipDrawable.HORIZONTAL)
        return LayerDrawable(arrayOf(bg, clip)).apply {
            setId(0, android.R.id.background)
            setId(1, android.R.id.progress)
        }
    }

    private fun buildSliderThumb(density: Float, accent: Int): Drawable {
        val d = (13f * density).toInt().coerceAtLeast(14)
        return GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setSize(d, d)
            setColor(0xFFFFFFFF.toInt())
            setStroke((2f * density).toInt().coerceAtLeast(2), accent)
        }
    }

    private abstract class TintedGlyphDrawable(protected val density: Float) : Drawable() {
        var glyphTint: Int = 0xFFE2E8F0.toInt()
        protected val p = Paint(Paint.ANTI_ALIAS_FLAG)
        override fun getIntrinsicWidth(): Int = (16f * density).toInt()
        override fun getIntrinsicHeight(): Int = (16f * density).toInt()
        override fun setAlpha(alpha: Int) { p.alpha = alpha }
        override fun setColorFilter(cf: ColorFilter?) { p.colorFilter = cf }
        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
    }

    private class CloseGlyphDrawable(density: Float) : TintedGlyphDrawable(density) {
        override fun draw(canvas: Canvas) {
            val b = bounds
            val cx = b.exactCenterX()
            val cy = b.exactCenterY()
            val r = 4.2f * density
            p.color = glyphTint
            p.style = Paint.Style.STROKE
            p.strokeWidth = 1.6f * density
            p.strokeCap = Paint.Cap.ROUND
            canvas.drawLine(cx - r, cy - r, cx + r, cy + r, p)
            canvas.drawLine(cx + r, cy - r, cx - r, cy + r, p)
        }
    }

    private class ResetGlyphDrawable(density: Float) : TintedGlyphDrawable(density) {
        override fun draw(canvas: Canvas) {
            val b = bounds
            val cx = b.exactCenterX()
            val cy = b.exactCenterY()
            val r = 5.2f * density
            p.color = glyphTint
            p.style = Paint.Style.STROKE
            p.strokeWidth = 1.5f * density
            p.strokeCap = Paint.Cap.ROUND
            val rect = RectF(cx - r, cy - r, cx + r, cy + r)
            canvas.drawArc(rect, -45f, 270f, false, p)
            // Small arrowhead at top-left
            val ax = cx - r * 0.72f
            val ay = cy - r * 0.65f
            canvas.drawLine(ax, ay, ax, ay + 2.8f * density, p)
            canvas.drawLine(ax, ay, ax + 2.8f * density, ay, p)
        }
    }

    private class SplitCompareDrawable(density: Float) : TintedGlyphDrawable(density) {
        override fun draw(canvas: Canvas) {
            val b = bounds
            val cx = b.exactCenterX()
            val cy = b.exactCenterY()
            val hw = 5.5f * density
            val hh = 4.4f * density
            p.color = glyphTint
            p.style = Paint.Style.STROKE
            p.strokeWidth = 1.4f * density
            p.strokeCap = Paint.Cap.ROUND
            canvas.drawRoundRect(RectF(cx - hw, cy - hh, cx + hw, cy + hh), 2f * density, 2f * density, p)
            canvas.drawLine(cx, cy - hh - 1.8f * density, cx, cy + hh + 1.8f * density, p)
        }
    }

    private class PaletteGlyphDrawable(density: Float) : TintedGlyphDrawable(density) {
        override fun draw(canvas: Canvas) {
            val b = bounds
            val cx = b.exactCenterX()
            val cy = b.exactCenterY()
            val r = 5f * density
            p.color = glyphTint
            p.style = Paint.Style.STROKE
            p.strokeWidth = 1.4f * density
            canvas.drawCircle(cx, cy, r, p)
            p.style = Paint.Style.FILL
            canvas.drawCircle(cx - 1.8f * density, cy - 1.2f * density, 1f * density, p)
            canvas.drawCircle(cx + 1.7f * density, cy - 1.2f * density, 1f * density, p)
            canvas.drawCircle(cx + 1.4f * density, cy + 1.7f * density, 1f * density, p)
        }
    }

    private class SlidersGlyphDrawable(density: Float) : TintedGlyphDrawable(density) {
        override fun draw(canvas: Canvas) {
            val b = bounds
            val cx = b.exactCenterX()
            val cy = b.exactCenterY()
            val hw = 5f * density
            val dy = 3.2f * density
            p.color = glyphTint
            p.style = Paint.Style.STROKE
            p.strokeWidth = 1.35f * density
            p.strokeCap = Paint.Cap.ROUND
            canvas.drawLine(cx - hw, cy - dy, cx + hw, cy - dy, p)
            canvas.drawLine(cx - hw, cy + dy, cx + hw, cy + dy, p)
            p.style = Paint.Style.FILL
            canvas.drawCircle(cx - 1.6f * density, cy - dy, 1.8f * density, p)
            canvas.drawCircle(cx + 1.8f * density, cy + dy, 1.8f * density, p)
        }
    }
}
