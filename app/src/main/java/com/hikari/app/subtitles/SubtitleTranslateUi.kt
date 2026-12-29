package com.hikari.app.subtitles

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.view.WindowManager
import android.widget.ArrayAdapter
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.Spinner
import android.widget.TextView
import com.hikari.app.i18n.I18n

/** Remembers the language the person translates into, and the "do it by itself" switch. */
object SubtitleTranslatePrefs {
    private fun p(c: Context) = c.getSharedPreferences("sub_translate", Context.MODE_PRIVATE)

    /** The last language chosen; before the first choice, the app's own language (English when it is not offered). */
    fun lang(c: Context): String {
        val saved = p(c).getString("lang", "") ?: ""
        if (saved.isNotBlank()) return saved
        val app = I18n.currentTag
        val hit = SubtitleTranslate.LANGUAGES.firstOrNull { it.code.equals(app, ignoreCase = true) }
            ?: SubtitleTranslate.LANGUAGES.firstOrNull { SubtitleTranslate.sameLanguage(it.code, app) }
        return hit?.code ?: "en"
    }

    /** True when a subtitle the player finds is translated without asking. */
    fun auto(c: Context): Boolean = p(c).getBoolean("auto", false)

    fun save(c: Context, lang: String, auto: Boolean) {
        p(c).edit().putString("lang", lang).putBoolean("auto", auto).apply()
    }
}

/** The running translation as the person sees it: a bar that fills up. */
class TrProgress(
    private val activity: Activity,
    private val dialog: AlertDialog,
    private val bar: ProgressBar,
    private val status: TextView,
) {
    fun update(done: Int, total: Int) {
        if (total <= 0) return
        val pct = (done * 100 / total).coerceIn(0, 100)
        activity.runOnUiThread {
            bar.progress = pct
            status.text = I18n.t("Translating") + "… " + pct + "%"
        }
    }

    fun close() {
        activity.runOnUiThread { runCatching { dialog.dismiss() } }
    }
}

/**
 * "Translate subtitle": which language to translate into (and, when the player
 * holds more than one subtitle, which one to take the lines from), plus a
 * progress box while the translation runs. The video keeps playing underneath.
 */
object SubtitleTranslateUi {

    /**
     * [sourceNames] are the subtitles the player has; the first choice in the
     * list is always "Auto" (the subtitle on screen, or the best one found).
     * [onStart] gets the language code and the index of the chosen subtitle
     * (0 = Auto, 1 = the first of [sourceNames], ...).
     */
    fun pick(
        activity: Activity,
        sourceNames: List<String>,
        sourceLangs: List<String>,
        accent: Int = if (com.hikari.app.ui.theme.ExpressiveRuntimePalette.active) com.hikari.app.ui.theme.ExpressiveRuntimePalette.cinemaPrimary() else 0xFFE6C39A.toInt(),
        onStart: (String, Int) -> Unit,
    ) {
        val d = activity.resources.displayMetrics.density
        fun pad(v: Int) = (v * d).toInt()

        fun label(text: String) = TextView(activity).apply {
            this.text = text
            textSize = 11.5f
            setTextColor((if (com.hikari.app.ui.theme.ExpressiveRuntimePalette.active) com.hikari.app.ui.theme.ExpressiveRuntimePalette.cinemaOnSurfaceVariant() else 0xFF9EA5B8.toInt()))
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            setPadding(pad(2), pad(12), 0, pad(4))
        }
        fun darkAdapter(items: List<String>) = object : ArrayAdapter<String>(activity, android.R.layout.simple_spinner_dropdown_item, items) {
            override fun getView(position: Int, convertView: android.view.View?, parent: android.view.ViewGroup): android.view.View {
                val v = super.getView(position, convertView, parent) as TextView
                v.setTextColor(0xFFEAEFF8.toInt())
                v.textSize = 13f
                return v
            }
            override fun getDropDownView(position: Int, convertView: android.view.View?, parent: android.view.ViewGroup): android.view.View {
                val v = super.getDropDownView(position, convertView, parent) as TextView
                v.setTextColor(0xFFEAEFF8.toInt())
                v.setBackgroundColor(if (com.hikari.app.ui.theme.ExpressiveRuntimePalette.active) com.hikari.app.ui.theme.ExpressiveRuntimePalette.cinemaSurfaceMid() else 0xFF171922.toInt())
                v.textSize = 13f
                v.setPadding(pad(14), pad(12), pad(14), pad(12))
                return v
            }
        }
        fun spinner(items: List<String>, selected: Int) = Spinner(activity).apply {
            adapter = darkAdapter(items)
            setPopupBackgroundDrawable(android.graphics.drawable.GradientDrawable().apply {
                shape = android.graphics.drawable.GradientDrawable.RECTANGLE
                cornerRadius = 16f * d
                setColor(if (com.hikari.app.ui.theme.ExpressiveRuntimePalette.active) com.hikari.app.ui.theme.ExpressiveRuntimePalette.cinemaSurfaceMid() else 0xFF171922.toInt())
                setStroke((1f * d).toInt().coerceAtLeast(1), (if (com.hikari.app.ui.theme.ExpressiveRuntimePalette.active) com.hikari.app.ui.theme.ExpressiveRuntimePalette.cinemaOutline() else 0x1FFFFFFF))
            })
            background = android.graphics.drawable.GradientDrawable().apply {
                shape = android.graphics.drawable.GradientDrawable.RECTANGLE
                cornerRadius = 16f * d
                setColor(if (com.hikari.app.ui.theme.ExpressiveRuntimePalette.active) com.hikari.app.ui.theme.ExpressiveRuntimePalette.cinemaSurfaceHigh() else 0xFF1A1C26.toInt())
                setStroke((1f * d).toInt().coerceAtLeast(1), (if (com.hikari.app.ui.theme.ExpressiveRuntimePalette.active) com.hikari.app.ui.theme.ExpressiveRuntimePalette.cinemaOutline() else 0x1FFFFFFF))
            }
            setPadding(pad(10), pad(8), pad(10), pad(8))
            setSelection(selected.coerceIn(0, (items.size - 1).coerceAtLeast(0)))
        }
        fun langLabel(raw: String): String {
            val clean = raw.trim()
            if (clean.isBlank()) return ""
            val known = SubtitleTranslate.LANGUAGES.firstOrNull {
                it.code.equals(clean, ignoreCase = true) ||
                    SubtitleTranslate.sameLanguage(it.code, clean)
            }
            return if (known != null) known.name else clean.replaceFirstChar { it.uppercase() }
        }

        val root = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad(20), pad(8), pad(20), 0)
        }
        root.addView(
            TextView(activity).apply {
                textSize = 12.5f
                setTextColor(0xFFD0D5E2.toInt())
                setPadding(0, pad(6), 0, pad(8))
                text = I18n.t("Pick the subtitle's source language and the language to translate it into. Any language can be translated to any other, with the same timing, and the translated subtitle appears on screen as it is built.")
            }
        )

        // Distinct source languages actually present among the candidates.
        val sourceLangValues = ArrayList<String>()
        val sourceLangNames = ArrayList<String>()
        sourceLangNames.add(I18n.t("Any language / Auto"))
        sourceLangValues.add("")
        for (i in sourceNames.indices) {
            val raw = sourceLangs.getOrNull(i).orEmpty().trim()
            if (raw.isBlank()) continue
            val matches = sourceLangValues.indices.any { idx ->
                idx > 0 && SubtitleTranslate.sameLanguage(sourceLangValues[idx], raw)
            }
            if (matches) continue
            sourceLangValues.add(raw)
            sourceLangNames.add(langLabel(raw))
        }

        var sourceSpinner: Spinner? = null
        var currentSourceIndices: List<Int> = emptyList()
        fun filteredIndices(langRaw: String): List<Int> =
            sourceNames.indices.filter { idx ->
                langRaw.isBlank() ||
                    SubtitleTranslate.sameLanguage(sourceLangs.getOrNull(idx).orEmpty(), langRaw)
            }
        fun refreshSourceSpinner(langRaw: String) {
            val sp = sourceSpinner ?: return
            currentSourceIndices = filteredIndices(langRaw)
            val items = ArrayList<String>()
            items.add(I18n.t("Auto (best one)"))
            for (idx in currentSourceIndices) items.add(sourceNames[idx])
            sp.adapter = darkAdapter(items)
            sp.setSelection(0)
        }

        if (sourceNames.isNotEmpty()) {
            root.addView(label(I18n.t("From language (source)")))
            val srcLangSpinner = spinner(sourceLangNames, 0)
            root.addView(srcLangSpinner)
            root.addView(label(I18n.t("Subtitle to translate")))
            val s = spinner(listOf(I18n.t("Auto (best one)")) + sourceNames, 0)
            sourceSpinner = s
            currentSourceIndices = sourceNames.indices.toList()
            root.addView(s)
            srcLangSpinner.setOnItemSelectedListener(object : android.widget.AdapterView.OnItemSelectedListener {
                override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: android.view.View?, position: Int, id: Long) {
                    refreshSourceSpinner(sourceLangValues.getOrElse(position) { "" })
                }
                override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {}
            })
            refreshSourceSpinner("")
        }

        val langs = SubtitleTranslate.LANGUAGES
        val saved = SubtitleTranslatePrefs.lang(activity)
        root.addView(label(I18n.t("To language (target)")))
        val langSpinner = spinner(
            langs.map { I18n.t(it.name) },
            langs.indexOfFirst { it.code.equals(saved, ignoreCase = true) }.coerceAtLeast(0),
        )
        root.addView(langSpinner)

        val autoBox = CheckBox(activity).apply {
            text = I18n.t("Translate by itself whenever a subtitle is found")
            textSize = 12.5f
            setTextColor(0xFFE6EAF3.toInt())
            buttonTintList = android.content.res.ColorStateList.valueOf(accent)
            isChecked = SubtitleTranslatePrefs.auto(activity)
            setPadding(0, pad(10), 0, pad(4))
        }
        root.addView(autoBox)

        val trDlg = AlertDialog.Builder(activity, android.R.style.Theme_DeviceDefault_Dialog_Alert)
            .setTitle(I18n.t("Translate subtitle"))
            .setView(root)
            .setNegativeButton(I18n.t("Close"), null)
            .setPositiveButton(I18n.t("Translate")) { _, _ ->
                val code = langs[langSpinner.selectedItemPosition.coerceIn(0, langs.size - 1)].code
                val pos = sourceSpinner?.selectedItemPosition ?: 0
                val pickedIdx = if (pos > 0) currentSourceIndices.getOrNull(pos - 1) ?: -1 else -1
                val index = if (pickedIdx >= 0) pickedIdx + 1 else 0
                SubtitleTranslatePrefs.save(activity, code, autoBox.isChecked)
                onStart(code, index.coerceAtLeast(0))
            }
            .create()
        trDlg.window?.setBackgroundDrawable(android.graphics.drawable.GradientDrawable().apply {
            shape = android.graphics.drawable.GradientDrawable.RECTANGLE
            cornerRadius = 26f * d
            setColor(if (com.hikari.app.ui.theme.ExpressiveRuntimePalette.active) com.hikari.app.ui.theme.ExpressiveRuntimePalette.withAlpha(com.hikari.app.ui.theme.ExpressiveRuntimePalette.cinemaSurfaceLow(), 0.97f) else 0xF712141B.toInt())
            setStroke((1f * d).toInt().coerceAtLeast(1), (if (com.hikari.app.ui.theme.ExpressiveRuntimePalette.active) com.hikari.app.ui.theme.ExpressiveRuntimePalette.cinemaOutline() else 0x1FFFFFFF))
        })
        trDlg.window?.setDimAmount(0.58f)
        trDlg.show()
        trDlg.findViewById<TextView>(android.R.id.title)?.setTextColor(0xFFFFFFFF.toInt())
        trDlg.getButton(android.app.AlertDialog.BUTTON_POSITIVE)?.setTextColor(accent)
        trDlg.getButton(android.app.AlertDialog.BUTTON_NEGATIVE)?.setTextColor((if (com.hikari.app.ui.theme.ExpressiveRuntimePalette.active) com.hikari.app.ui.theme.ExpressiveRuntimePalette.cinemaOnSurfaceVariant() else 0xFF9EA5B8.toInt()))
    }

    /** Opens the progress box. [onCancel] runs when the person taps Cancel. */
    fun progress(activity: Activity, title: String, accent: Int = if (com.hikari.app.ui.theme.ExpressiveRuntimePalette.active) com.hikari.app.ui.theme.ExpressiveRuntimePalette.cinemaPrimary() else 0xFFE6C39A.toInt(), onCancel: () -> Unit): TrProgress {
        val d = activity.resources.displayMetrics.density
        fun pad(v: Int) = (v * d).toInt()

        val status = TextView(activity).apply {
            textSize = 13f
            setTextColor(0xFFE6EAF3.toInt())
            text = I18n.t("Translating") + "…"
        }
        val bar = ProgressBar(activity, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            isIndeterminate = false
            progressTintList = android.content.res.ColorStateList.valueOf(accent)
            progressBackgroundTintList = android.content.res.ColorStateList.valueOf(0x22FFFFFF)
            setPadding(0, pad(12), 0, 0)
        }
        val box = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad(20), pad(12), pad(20), pad(4))
            addView(status)
            addView(bar)
        }
        val dlg = AlertDialog.Builder(activity, android.R.style.Theme_DeviceDefault_Dialog_Alert)
            .setTitle(title)
            .setView(box)
            .setCancelable(false)
            .setNegativeButton(I18n.t("Cancel")) { _, _ -> onCancel() }
            .setNeutralButton(I18n.t("Hide"), null)
            .create()
        dlg.window?.setBackgroundDrawable(android.graphics.drawable.GradientDrawable().apply {
            shape = android.graphics.drawable.GradientDrawable.RECTANGLE
            cornerRadius = 26f * d
            setColor(if (com.hikari.app.ui.theme.ExpressiveRuntimePalette.active) com.hikari.app.ui.theme.ExpressiveRuntimePalette.withAlpha(com.hikari.app.ui.theme.ExpressiveRuntimePalette.cinemaSurfaceLow(), 0.97f) else 0xF712141B.toInt())
            setStroke((1f * d).toInt().coerceAtLeast(1), (if (com.hikari.app.ui.theme.ExpressiveRuntimePalette.active) com.hikari.app.ui.theme.ExpressiveRuntimePalette.cinemaOutline() else 0x1FFFFFFF))
        })
        dlg.window?.setDimAmount(0.58f)
        dlg.show()
        dlg.findViewById<TextView>(android.R.id.title)?.setTextColor(0xFFFFFFFF.toInt())
        dlg.getButton(android.app.AlertDialog.BUTTON_NEGATIVE)?.setTextColor((if (com.hikari.app.ui.theme.ExpressiveRuntimePalette.active) com.hikari.app.ui.theme.ExpressiveRuntimePalette.cinemaOnSurfaceVariant() else 0xFF9EA5B8.toInt()))
        dlg.getButton(android.app.AlertDialog.BUTTON_NEUTRAL)?.setTextColor(0xFFD0D5E2.toInt())
        // Keep the screen awake while the lines are being translated.
        dlg.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        return TrProgress(activity, dlg, bar, status)
    }
}
