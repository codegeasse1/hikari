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
    fun pick(activity: Activity, sourceNames: List<String>, onStart: (String, Int) -> Unit) {
        val d = activity.resources.displayMetrics.density
        fun pad(v: Int) = (v * d).toInt()

        fun label(text: String) = TextView(activity).apply {
            this.text = text
            textSize = 12f
            setPadding(0, pad(12), 0, pad(2))
        }
        fun spinner(items: List<String>, selected: Int) = Spinner(activity).apply {
            adapter = ArrayAdapter(activity, android.R.layout.simple_spinner_dropdown_item, items)
            setSelection(selected.coerceIn(0, (items.size - 1).coerceAtLeast(0)))
        }

        val root = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad(20), pad(8), pad(20), 0)
        }
        root.addView(
            TextView(activity).apply {
                textSize = 13f
                setPadding(0, pad(8), 0, pad(8))
                text = I18n.t("Takes a subtitle in any language and turns it into the language you pick, with the same timing. It takes only a few seconds, and the new subtitle is switched on by itself.")
            }
        )

        var sourceSpinner: Spinner? = null
        if (sourceNames.size > 1) {
            root.addView(label(I18n.t("Subtitle to translate")))
            val items = listOf(I18n.t("Auto (best one)")) + sourceNames
            val s = spinner(items, 0)
            sourceSpinner = s
            root.addView(s)
        }

        val langs = SubtitleTranslate.LANGUAGES
        val saved = SubtitleTranslatePrefs.lang(activity)
        root.addView(label(I18n.t("Translate into")))
        val langSpinner = spinner(
            langs.map { I18n.t(it.name) },
            langs.indexOfFirst { it.code.equals(saved, ignoreCase = true) }.coerceAtLeast(0),
        )
        root.addView(langSpinner)

        val autoBox = CheckBox(activity).apply {
            text = I18n.t("Translate by itself whenever a subtitle is found")
            textSize = 13f
            isChecked = SubtitleTranslatePrefs.auto(activity)
            setPadding(0, pad(10), 0, pad(4))
        }
        root.addView(autoBox)

        AlertDialog.Builder(activity, android.R.style.Theme_DeviceDefault_Dialog_Alert)
            .setTitle(I18n.t("Translate subtitle"))
            .setView(root)
            .setNegativeButton(I18n.t("Close"), null)
            .setPositiveButton(I18n.t("Translate")) { _, _ ->
                val code = langs[langSpinner.selectedItemPosition.coerceIn(0, langs.size - 1)].code
                val index = sourceSpinner?.selectedItemPosition ?: 0
                SubtitleTranslatePrefs.save(activity, code, autoBox.isChecked)
                onStart(code, index.coerceAtLeast(0))
            }
            .show()
    }

    /** Opens the progress box. [onCancel] runs when the person taps Cancel. */
    fun progress(activity: Activity, title: String, onCancel: () -> Unit): TrProgress {
        val d = activity.resources.displayMetrics.density
        fun pad(v: Int) = (v * d).toInt()

        val status = TextView(activity).apply {
            textSize = 13f
            text = I18n.t("Translating") + "…"
        }
        val bar = ProgressBar(activity, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            isIndeterminate = false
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
        dlg.show()
        // Keep the screen awake while the lines are being translated.
        dlg.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        return TrProgress(activity, dlg, bar, status)
    }
}
