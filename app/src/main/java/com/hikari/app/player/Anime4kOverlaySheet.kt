package com.hikari.app.player

import android.app.Activity
import android.app.Dialog
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils
import com.hikari.app.ui.AccentStore

/**
 * Bottom-bar Anime4K overlay matching the floating dock layout:
 *  - Tabs: Shaders | Presets | Custom | Visual
 *  - Inline Intensity % slider + Reset / OFF / Close buttons
 *  - Horizontal Anime4K shader cards (Off, Mode A, Mode B, Mode C, Mode A+A, Ghibli Style, Mode B+B, Mode C+A)
 *  - Top-right Compare pill toggle + draggable full-height vertical split divider (Original | Anime4K)
 *
 * Pure Android Views (matching Hikari's EnhanceStudioSheet) so it renders with zero
 * Compose-in-PlayerView overhead and never interrupts playback or detaches the decoder surface.
 */
object Anime4kOverlaySheet {

    interface Callbacks {
        fun onOpenPresetsTab()
        fun onOpenCustomTab()
        fun onOpenVisualTab()
        fun onShaderChanged()
    }

    private fun dp(act: Activity, v: Int): Int =
        (v * act.resources.displayMetrics.density).toInt()

    fun show(
        activity: Activity,
        isMpv: Boolean,
        callbacks: Callbacks,
    ): Dialog {
        Anime4kState.load(activity)
        val fallbackAc = runCatching { AccentStore.app(activity).start.toArgb() }.getOrDefault(Color.parseColor("#38BDF8"))
        val studioHex = runCatching { com.hikari.app.customization.HikariCustomStore.current().playerCustomAccentHex }.getOrNull()
        val accent = when {
            !studioHex.isNullOrBlank() && studioHex != "#00B4DB" -> runCatching { Color.parseColor(studioHex) }.getOrDefault(fallbackAc)
            com.hikari.app.ui.theme.ExpressiveRuntimePalette.active -> com.hikari.app.ui.theme.ExpressiveRuntimePalette.cinemaPrimary()
            else -> fallbackAc
        }
        val dialog = Dialog(activity)
        dialog.window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setDimAmount(0f)
            setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            addFlags(WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN)
        }

        val root = FrameLayout(activity).apply {
            setBackgroundColor(Color.TRANSPARENT)
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
        }

        // Full-height draggable split divider (visible when Compare is ON)
        val compareOverlay = FrameLayout(activity).apply {
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
            visibility = if (Anime4kState.compareEnabled && Anime4kState.isActive()) View.VISIBLE else View.GONE
        }
        val dividerLine = View(activity).apply {
            setBackgroundColor(accent)
            layoutParams = FrameLayout.LayoutParams(dp(activity, 2), ViewGroup.LayoutParams.MATCH_PARENT)
        }
        val handle = TextView(activity).apply {
            text = "⇆"
            textSize = 14f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(if (com.hikari.app.ui.theme.ExpressiveRuntimePalette.active) com.hikari.app.ui.theme.ExpressiveRuntimePalette.withAlpha(com.hikari.app.ui.theme.ExpressiveRuntimePalette.cinemaSurfaceLow(), 0.85f) else Color.parseColor("#CC0D1117"))
                setStroke(dp(activity, 2), accent)
            }
            layoutParams = FrameLayout.LayoutParams(dp(activity, 36), dp(activity, 36))
        }
        val leftLbl = TextView(activity).apply {
            text = "Original"
            textSize = 11f
            setTextColor(Color.WHITE)
            setTypeface(typeface, Typeface.BOLD)
            setPadding(dp(activity, 10), dp(activity, 4), dp(activity, 10), dp(activity, 4))
            background = GradientDrawable().apply {
                cornerRadius = dp(activity, 18).toFloat()
                setColor(if (com.hikari.app.ui.theme.ExpressiveRuntimePalette.active) com.hikari.app.ui.theme.ExpressiveRuntimePalette.withAlpha(com.hikari.app.ui.theme.ExpressiveRuntimePalette.cinemaSurfaceLow(), 0.85f) else 0xCC12141B.toInt())
            }
        }
        val rightLbl = TextView(activity).apply {
            text = Anime4kState.mode.label
            textSize = 11f
            setTextColor(accent)
            setTypeface(typeface, Typeface.BOLD)
            setPadding(dp(activity, 10), dp(activity, 4), dp(activity, 10), dp(activity, 4))
            background = GradientDrawable().apply {
                cornerRadius = dp(activity, 18).toFloat()
                setColor(if (com.hikari.app.ui.theme.ExpressiveRuntimePalette.active) com.hikari.app.ui.theme.ExpressiveRuntimePalette.withAlpha(com.hikari.app.ui.theme.ExpressiveRuntimePalette.cinemaSurfaceLow(), 0.85f) else 0xCC12141B.toInt())
            }
        }

        fun layoutDivider() {
            val w = root.width.coerceAtLeast(1)
            val h = root.height.coerceAtLeast(1)
            val x = (Anime4kState.compareSplit.coerceIn(0.05f, 0.95f) * w).toInt()
            (dividerLine.layoutParams as FrameLayout.LayoutParams).leftMargin = x - dp(activity, 1)
            dividerLine.requestLayout()
            (handle.layoutParams as FrameLayout.LayoutParams).apply {
                leftMargin = x - dp(activity, 18)
                topMargin = (h * 0.42f).toInt()
            }
            handle.requestLayout()
        }

        compareOverlay.addView(dividerLine)
        compareOverlay.addView(handle)
        compareOverlay.addView(
            leftLbl,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.TOP or Gravity.START,
            ).apply {
                topMargin = dp(activity, 20)
                leftMargin = dp(activity, 20)
            },
        )
        compareOverlay.addView(
            rightLbl,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.TOP or Gravity.CENTER_HORIZONTAL,
            ).apply { topMargin = dp(activity, 20) },
        )
        compareOverlay.setOnTouchListener { _, ev ->
            if (ev.action == MotionEvent.ACTION_DOWN || ev.action == MotionEvent.ACTION_MOVE) {
                val w = root.width.coerceAtLeast(1).toFloat()
                Anime4kState.compareSplit = (ev.x / w).coerceIn(0.05f, 0.95f)
                layoutDivider()
                true
            } else false
        }
        root.addView(compareOverlay)

        // Tap outside bottom dock dismisses dialog when compare isn't dragging
        val backdrop = View(activity).apply {
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
            setOnClickListener { runCatching { dialog.dismiss() } }
        }
        root.addView(backdrop, 0)

        // Top-right Compare pill
        val comparePill = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(activity, 12), dp(activity, 4), dp(activity, 8), dp(activity, 4))
            background = GradientDrawable().apply {
                cornerRadius = dp(activity, 26).toFloat()
                setColor(if (com.hikari.app.ui.theme.ExpressiveRuntimePalette.active) com.hikari.app.ui.theme.ExpressiveRuntimePalette.withAlpha(com.hikari.app.ui.theme.ExpressiveRuntimePalette.cinemaSurfaceLow(), 0.97f) else 0xF712141B.toInt())
                setStroke(dp(activity, 1), if (com.hikari.app.ui.theme.ExpressiveRuntimePalette.active) com.hikari.app.ui.theme.ExpressiveRuntimePalette.cinemaOutline() else 0x1FFFFFFF)
            }
        }
        val compareLabel = TextView(activity).apply {
            text = "Compare"
            textSize = 12f
            setTextColor(Color.WHITE)
            setTypeface(typeface, Typeface.BOLD)
            setPadding(0, 0, dp(activity, 6), 0)
        }
        val compareSwitch = Switch(activity).apply {
            isChecked = Anime4kState.compareEnabled
            setOnCheckedChangeListener { _, checked ->
                Anime4kState.compareEnabled = checked
                compareOverlay.visibility = if (checked && Anime4kState.isActive()) View.VISIBLE else View.GONE
                rightLbl.text = Anime4kState.mode.label
                layoutDivider()
                callbacks.onShaderChanged()
            }
        }
        comparePill.addView(compareLabel)
        comparePill.addView(compareSwitch)
        root.addView(
            comparePill,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.TOP or Gravity.END,
            ).apply {
                topMargin = dp(activity, 14)
                rightMargin = dp(activity, 16)
            },
        )

        // Bottom glass dock
        val dock = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(activity, 14), dp(activity, 10), dp(activity, 14), dp(activity, 12))
            background = GradientDrawable().apply {
                cornerRadius = dp(activity, 22).toFloat()
                setColor(if (com.hikari.app.ui.theme.ExpressiveRuntimePalette.active) com.hikari.app.ui.theme.ExpressiveRuntimePalette.withAlpha(com.hikari.app.ui.theme.ExpressiveRuntimePalette.cinemaSurfaceLow(), 0.94f) else Color.parseColor("#EA0C0E14"))
                setStroke(dp(activity, 1), if (com.hikari.app.ui.theme.ExpressiveRuntimePalette.active) com.hikari.app.ui.theme.ExpressiveRuntimePalette.cinemaOutline() else Color.parseColor("#33FFFFFF"))
            }
            isClickable = true
            isFocusable = true
        }

        // Top toolbar row
        val header = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            )
        }
        val titleTv = TextView(activity).apply {
            text = if (isMpv) "✦ Anime4K · MPV" else "✦ Anime4K"
            textSize = 13.5f
            setTextColor(Color.WHITE)
            setTypeface(typeface, Typeface.BOLD)
            setPadding(0, 0, dp(activity, 10), 0)
        }
        header.addView(titleTv)

        fun tabPill(label: String, active: Boolean, onClick: () -> Unit): TextView = TextView(activity).apply {
            text = label
            textSize = 11.5f
            setTypeface(typeface, if (active) Typeface.BOLD else Typeface.NORMAL)
            setTextColor(if (active) (if (com.hikari.app.ui.theme.ExpressiveRuntimePalette.active) com.hikari.app.ui.theme.ExpressiveRuntimePalette.cinemaOnPrimary() else Color.parseColor("#0C0E14")) else (if (com.hikari.app.ui.theme.ExpressiveRuntimePalette.active) com.hikari.app.ui.theme.ExpressiveRuntimePalette.cinemaOnSurfaceVariant() else Color.parseColor("#D4D4D8")))
            setPadding(dp(activity, 11), dp(activity, 5), dp(activity, 11), dp(activity, 5))
            background = GradientDrawable().apply {
                cornerRadius = dp(activity, 18).toFloat()
                if (active) {
                    setColor(if (com.hikari.app.ui.theme.ExpressiveRuntimePalette.active) accent else Color.WHITE)
                } else {
                    setColor(if (com.hikari.app.ui.theme.ExpressiveRuntimePalette.active) com.hikari.app.ui.theme.ExpressiveRuntimePalette.cinemaSurfaceHigh() else Color.parseColor("#22FFFFFF"))
                    setStroke(dp(activity, 1), if (com.hikari.app.ui.theme.ExpressiveRuntimePalette.active) com.hikari.app.ui.theme.ExpressiveRuntimePalette.cinemaOutline() else Color.parseColor("#28FFFFFF"))
                }
            }
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ).apply { rightMargin = dp(activity, 6) }
            setOnClickListener { onClick() }
        }

        header.addView(tabPill("Shaders", true) {})
        header.addView(tabPill("Presets", false) {
            runCatching { dialog.dismiss() }
            callbacks.onOpenPresetsTab()
        })
        header.addView(tabPill("Custom", false) {
            runCatching { dialog.dismiss() }
            callbacks.onOpenCustomTab()
        })
        header.addView(tabPill("Visual", false) {
            runCatching { dialog.dismiss() }
            callbacks.onOpenVisualTab()
        })

        val intensityTv = TextView(activity).apply {
            text = "Intensity ${Anime4kState.intensityPct}%"
            textSize = 11f
            setTextColor(Color.WHITE)
            setTypeface(typeface, Typeface.BOLD)
            setPadding(dp(activity, 8), 0, dp(activity, 6), 0)
        }
        val seek = SeekBar(activity).apply {
            max = 90
            progress = (Anime4kState.intensityPct - 10).coerceIn(0, 90)
            progressTintList = ColorStateList.valueOf(Color.WHITE)
            thumbTintList = ColorStateList.valueOf(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(dp(activity, 120), ViewGroup.LayoutParams.WRAP_CONTENT)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                    val pct = (p + 10).coerceIn(10, 100)
                    intensityTv.text = "Intensity $pct%"
                    if (fromUser) {
                        Anime4kState.setIntensity(activity, pct)
                        callbacks.onShaderChanged()
                    }
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        }
        header.addView(intensityTv)
        header.addView(seek)

        val spacer = View(activity).apply {
            layoutParams = LinearLayout.LayoutParams(0, 1, 1f)
        }
        header.addView(spacer)

        val cardViews = LinkedHashMap<Anime4kMode, LinearLayout>()
        val offBtn = TextView(activity)

        fun refreshCards() {
            val active = Anime4kState.mode
            cardViews.forEach { (m, card) ->
                val sel = m == active
                card.background = GradientDrawable().apply {
                    cornerRadius = dp(activity, 14).toFloat()
                    setColor(if (sel) ColorUtils.setAlphaComponent(accent, 46) else (if (com.hikari.app.ui.theme.ExpressiveRuntimePalette.active) com.hikari.app.ui.theme.ExpressiveRuntimePalette.cinemaSurfaceMid() else Color.parseColor("#FF161922")))
                    setStroke(dp(activity, if (sel) 2 else 1), if (sel) (if (com.hikari.app.ui.theme.ExpressiveRuntimePalette.active) accent else Color.WHITE) else (if (com.hikari.app.ui.theme.ExpressiveRuntimePalette.active) com.hikari.app.ui.theme.ExpressiveRuntimePalette.cinemaOutline() else Color.parseColor("#2AFFFFFF")))
                }
            }
            val masterOn = active != Anime4kMode.OFF
            offBtn.text = if (masterOn) "ON" else "OFF"
            offBtn.setTextColor(if (masterOn) (if (com.hikari.app.ui.theme.ExpressiveRuntimePalette.active) com.hikari.app.ui.theme.ExpressiveRuntimePalette.cinemaOnPrimary() else Color.parseColor("#0C0E14")) else (if (com.hikari.app.ui.theme.ExpressiveRuntimePalette.active) com.hikari.app.ui.theme.ExpressiveRuntimePalette.cinemaOnSurfaceVariant() else Color.parseColor("#A1A1AA")))
            offBtn.background = GradientDrawable().apply {
                cornerRadius = dp(activity, 16).toFloat()
                setColor(if (masterOn) (if (com.hikari.app.ui.theme.ExpressiveRuntimePalette.active) accent else Color.WHITE) else (if (com.hikari.app.ui.theme.ExpressiveRuntimePalette.active) com.hikari.app.ui.theme.ExpressiveRuntimePalette.cinemaSurfaceHigh() else Color.parseColor("#22FFFFFF")))
            }
            compareOverlay.visibility = if (Anime4kState.compareEnabled && masterOn) View.VISIBLE else View.GONE
            rightLbl.text = active.label
            layoutDivider()
        }

        val resetBtn = TextView(activity).apply {
            text = "↻"
            textSize = 15f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(dp(activity, 9), dp(activity, 3), dp(activity, 9), dp(activity, 3))
            setOnClickListener {
                Anime4kState.reset(activity)
                seek.progress = (Anime4kState.intensityPct - 10).coerceIn(0, 90)
                compareSwitch.isChecked = false
                refreshCards()
                callbacks.onShaderChanged()
            }
        }
        offBtn.apply {
            textSize = 11f
            setTypeface(typeface, Typeface.BOLD)
            setPadding(dp(activity, 11), dp(activity, 5), dp(activity, 11), dp(activity, 5))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ).apply { leftMargin = dp(activity, 6); rightMargin = dp(activity, 6) }
            setOnClickListener {
                val next = if (Anime4kState.isActive()) Anime4kMode.OFF else Anime4kMode.MODE_A
                Anime4kState.setMode(activity, next)
                refreshCards()
                callbacks.onShaderChanged()
            }
        }
        val closeBtn = TextView(activity).apply {
            text = "✕"
            textSize = 14f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(dp(activity, 9), dp(activity, 3), dp(activity, 6), dp(activity, 3))
            setOnClickListener { runCatching { dialog.dismiss() } }
        }
        header.addView(resetBtn)
        header.addView(offBtn)
        header.addView(closeBtn)

        val headerScroll = HorizontalScrollView(activity).apply {
            isHorizontalScrollBarEnabled = false
            isFillViewport = true
            addView(header)
        }
        dock.addView(headerScroll)

        // Horizontal shader cards strip
        val cardsRow = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(activity, 10), 0, dp(activity, 2))
        }
        Anime4kMode.entries.forEach { mode ->
            val card = LinearLayout(activity).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(activity, 10), dp(activity, 8), dp(activity, 10), dp(activity, 8))
                layoutParams = LinearLayout.LayoutParams(dp(activity, 134), ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    rightMargin = dp(activity, 8)
                }
                setOnClickListener {
                    Anime4kState.setMode(activity, mode)
                    refreshCards()
                    callbacks.onShaderChanged()
                }
            }
            val swatchColors = when (mode) {
                Anime4kMode.OFF -> intArrayOf(Color.parseColor("#2A2F3D"), Color.parseColor("#1A1E28"))
                Anime4kMode.MODE_A -> intArrayOf(Color.parseColor("#24466B"), Color.parseColor("#152940"))
                Anime4kMode.MODE_B -> intArrayOf(Color.parseColor("#2A5754"), Color.parseColor("#14302E"))
                Anime4kMode.MODE_C -> intArrayOf(Color.parseColor("#4B336B"), Color.parseColor("#281A3D"))
                Anime4kMode.MODE_AA -> intArrayOf(Color.parseColor("#1E4E79"), Color.parseColor("#10273D"))
                Anime4kMode.GHIBLI_STYLE -> intArrayOf(Color.parseColor("#6E5A38"), Color.parseColor("#2E3A2D"))
                Anime4kMode.MODE_BB -> intArrayOf(Color.parseColor("#1E5E59"), Color.parseColor("#103230"))
                Anime4kMode.MODE_CA -> intArrayOf(Color.parseColor("#5A3E6E"), Color.parseColor("#281D38"))
            }
            val preview = FrameLayout(activity).apply {
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    dp(activity, 48),
                )
                background = GradientDrawable(GradientDrawable.Orientation.TL_BR, swatchColors).apply {
                    cornerRadius = dp(activity, 9).toFloat()
                }
            }
            val previewTag = TextView(activity).apply {
                text = when (mode) {
                    Anime4kMode.GHIBLI_STYLE -> "Soft Blur"
                    Anime4kMode.OFF -> "Native"
                    else -> "GLSL"
                }
                textSize = 9.5f
                setTextColor(Color.WHITE)
                setTypeface(typeface, Typeface.BOLD)
                setPadding(dp(activity, 6), dp(activity, 2), dp(activity, 6), dp(activity, 2))
                background = GradientDrawable().apply {
                    cornerRadius = dp(activity, 6).toFloat()
                    setColor(Color.parseColor("#88000000"))
                }
            }
            preview.addView(
                previewTag,
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    Gravity.BOTTOM or Gravity.START,
                ).apply {
                    leftMargin = dp(activity, 6)
                    bottomMargin = dp(activity, 5)
                },
            )
            val nameTv = TextView(activity).apply {
                text = mode.label
                textSize = 12f
                setTextColor(Color.WHITE)
                setTypeface(typeface, Typeface.BOLD)
                setPadding(0, dp(activity, 6), 0, 0)
            }
            val subTv = TextView(activity).apply {
                text = mode.subtitle
                textSize = 10f
                setTextColor(if (com.hikari.app.ui.theme.ExpressiveRuntimePalette.active) com.hikari.app.ui.theme.ExpressiveRuntimePalette.cinemaOnSurfaceVariant() else Color.parseColor("#A1A1AA"))
                maxLines = 2
            }
            card.addView(preview)
            card.addView(nameTv)
            card.addView(subTv)
            cardViews[mode] = card
            cardsRow.addView(card)
        }
        val cardsScroll = HorizontalScrollView(activity).apply {
            isHorizontalScrollBarEnabled = false
            addView(cardsRow)
        }
        dock.addView(cardsScroll)

        root.addView(
            dock,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM,
            ).apply {
                leftMargin = dp(activity, 12)
                rightMargin = dp(activity, 12)
                bottomMargin = dp(activity, 12)
            },
        )

        refreshCards()
        root.post { layoutDivider() }
        dialog.setContentView(root)
        runCatching { dialog.show() }
        return dialog
    }
}
