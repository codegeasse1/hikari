package com.hikari.app.reader

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapRegionDecoder
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PointF
import android.graphics.Rect
import android.graphics.RectF
import android.text.StaticLayout
import android.text.TextPaint
import android.util.AttributeSet
import android.util.Base64
import android.view.View
import com.google.android.gms.tasks.Task
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.nl.languageid.LanguageIdentification
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.TranslateRemoteModel
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.Translator
import com.google.mlkit.nl.translate.TranslatorOptions
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.TextRecognizer
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.google.mlkit.vision.text.chinese.ChineseTextRecognizerOptions
import com.google.mlkit.vision.text.devanagari.DevanagariTextRecognizerOptions
import com.google.mlkit.vision.text.japanese.JapaneseTextRecognizerOptions
import com.google.mlkit.vision.text.korean.KoreanTextRecognizerOptions
import com.hikari.app.data.Logs
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.sync.withLock
import org.json.JSONArray
import org.json.JSONObject
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

enum class MangaTranslateEngine(
    val title: String,
    val subtitle: String,
    val isAi: Boolean = false,
    val supportsVision: Boolean = false,
) {
    LOCAL_LLM("On-device AI Models", "LFM 2.5, Qwen 3, Gemma 3 • Offline GGUF"),
    MLKIT("Offline Language Packs", "ML Kit instant offline (~30 MB per language)"),
    GOOGLE("Google Translate", "Online, fast & free"),
    GEMINI("Google Gemini", "Vision + AI translation (API key)", isAi = true, supportsVision = true),
    OPENAI("ChatGPT (OpenAI)", "GPT-4o / GPT-4.1 • Vision & text (API key)", isAi = true, supportsVision = true),
    CLAUDE("Claude (Anthropic)", "Natural dialogue & Vision (API key)", isAi = true, supportsVision = true),
    GROK("Grok (xAI)", "Grok Vision & text (API key)", isAi = true, supportsVision = true),
    CUSTOM("Custom AI API", "DeepSeek, OpenRouter, Groq, Ollama (OpenAI-compatible)", isAi = true, supportsVision = true),
}

/** Source-text language of the page. */
enum class MangaOrigLang(val code: String, val label: String) {
    AUTO("auto", "Auto detect"),
    JA("ja", "Japanese"),
    ZH("zh", "Chinese"),
    KO("ko", "Korean"),
    HI("hi", "Hindi"),
    EN("en", "English"),
    ES("es", "Spanish"),
    FR("fr", "French"),
    DE("de", "German"),
    PT("pt", "Portuguese"),
    IT("it", "Italian"),
    RU("ru", "Russian"),
    AR("ar", "Arabic"),
    TH("th", "Thai"),
    VI("vi", "Vietnamese"),
    ID("id", "Indonesian"),
}

/** Language the page text is translated into. */
enum class MangaTargetLang(val code: String, val label: String) {
    EN("en", "English"),
    JA("ja", "Japanese"),
    KO("ko", "Korean"),
    ZH("zh", "Chinese"),
    HI("hi", "Hindi"),
    BN("bn", "Bengali"),
    UR("ur", "Urdu"),
    TA("ta", "Tamil"),
    TE("te", "Telugu"),
    MR("mr", "Marathi"),
    GU("gu", "Gujarati"),
    KN("kn", "Kannada"),
    ML("ml", "Malayalam"),
    PA("pa", "Punjabi"),
    ID("id", "Indonesian"),
    MS("ms", "Malay"),
    TL("tl", "Tagalog"),
    VI("vi", "Vietnamese"),
    TH("th", "Thai"),
    ES("es", "Spanish"),
    PT("pt", "Portuguese"),
    FR("fr", "French"),
    DE("de", "German"),
    IT("it", "Italian"),
    RU("ru", "Russian"),
    UK("uk", "Ukrainian"),
    PL("pl", "Polish"),
    NL("nl", "Dutch"),
    AR("ar", "Arabic"),
    FA("fa", "Persian"),
    TR("tr", "Turkish"),
}

/** One downloadable on-device ML Kit neural translation model. */
data class OfflineLangModel(
    val code: String,
    val label: String,
    val mlKitTag: String,
    val downloaded: Boolean,
    val downloading: Boolean = false,
)

/** The whole translate surface as one JSON blob (global or per-series). */
data class MangaTranslateSettings(
    val enabled: Boolean = false,
    val orig: MangaOrigLang = MangaOrigLang.AUTO,
    val target: MangaTargetLang = MangaTargetLang.EN,
    val engine: MangaTranslateEngine = MangaTranslateEngine.GOOGLE,
    val geminiKey: String = "",
    val openAiKey: String = "",
    val claudeKey: String = "",
    val grokKey: String = "",
    val customKey: String = "",
    val customBaseUrl: String = "",
    val geminiModel: String = "gemini-2.5-flash",
    val openAiModel: String = "gpt-4o-mini",
    val claudeModel: String = "claude-sonnet-4-20250514",
    val grokModel: String = "grok-3-mini",
    val customModel: String = "deepseek-chat",
    val visionOcr: Boolean = true,
    val overlayScale: Float = 1.0f,
    val adaptiveBubble: Boolean = true,
    val tapPeekOriginal: Boolean = true,
    val localModelId: String = "lfm25_230m",
    val customGgufUrl: String = "",
    val readingPictures: Int = 1,
    val letterFont: Int = 0,
    val letterColor: Int = 0,
    val letterCase: Int = 0,
) {
    fun activeKey(e: MangaTranslateEngine = engine): String = when (e) {
        MangaTranslateEngine.GEMINI -> geminiKey
        MangaTranslateEngine.OPENAI -> openAiKey
        MangaTranslateEngine.CLAUDE -> claudeKey
        MangaTranslateEngine.GROK -> grokKey
        MangaTranslateEngine.CUSTOM -> customKey
        else -> ""
    }

    fun withKey(key: String, e: MangaTranslateEngine = engine): MangaTranslateSettings = when (e) {
        MangaTranslateEngine.GEMINI -> copy(geminiKey = key)
        MangaTranslateEngine.OPENAI -> copy(openAiKey = key)
        MangaTranslateEngine.CLAUDE -> copy(claudeKey = key)
        MangaTranslateEngine.GROK -> copy(grokKey = key)
        MangaTranslateEngine.CUSTOM -> copy(customKey = key)
        else -> this
    }

    fun activeModel(e: MangaTranslateEngine = engine): String = when (e) {
        MangaTranslateEngine.GEMINI -> geminiModel.ifBlank { "gemini-2.5-flash" }
        MangaTranslateEngine.OPENAI -> openAiModel.ifBlank { "gpt-4o-mini" }
        MangaTranslateEngine.CLAUDE -> claudeModel.ifBlank { "claude-sonnet-4-20250514" }
        MangaTranslateEngine.GROK -> grokModel.ifBlank { "grok-3-mini" }
        MangaTranslateEngine.CUSTOM -> customModel.ifBlank { "deepseek-chat" }
        else -> ""
    }

    fun withModel(model: String, e: MangaTranslateEngine = engine): MangaTranslateSettings = when (e) {
        MangaTranslateEngine.GEMINI -> copy(geminiModel = model)
        MangaTranslateEngine.OPENAI -> copy(openAiModel = model)
        MangaTranslateEngine.CLAUDE -> copy(claudeModel = model)
        MangaTranslateEngine.GROK -> copy(grokModel = model)
        MangaTranslateEngine.CUSTOM -> copy(customModel = model)
        else -> this
    }

    fun cacheKeyTag(): String =
        "${orig.name}|${target.name}|${engine.name}|${activeModel()}|${localModelId}|${activeKey().hashCode()}|$visionOcr|$readingPictures|$adaptiveBubble"

    fun toJson(): JSONObject = JSONObject()
        .put("enabled", enabled)
        .put("orig", orig.name)
        .put("target", target.name)
        .put("engine", engine.name)
        .put("geminiKey", geminiKey)
        .put("openAiKey", openAiKey)
        .put("claudeKey", claudeKey)
        .put("grokKey", grokKey)
        .put("customKey", customKey)
        .put("customBaseUrl", customBaseUrl)
        .put("geminiModel", geminiModel)
        .put("openAiModel", openAiModel)
        .put("claudeModel", claudeModel)
        .put("grokModel", grokModel)
        .put("customModel", customModel)
        .put("visionOcr", visionOcr)
        .put("overlayScale", overlayScale.toDouble())
        .put("adaptiveBubble", adaptiveBubble)
        .put("tapPeekOriginal", tapPeekOriginal)
        .put("localModelId", localModelId)
        .put("customGgufUrl", customGgufUrl)
        .put("readingPictures", readingPictures)
        .put("letterFont", letterFont)
        .put("letterColor", letterColor)
        .put("letterCase", letterCase)

    companion object {
        val DEFAULTS = MangaTranslateSettings()

        fun modelPresetsFor(e: MangaTranslateEngine): List<String> = when (e) {
            MangaTranslateEngine.GEMINI -> listOf(
                "gemini-2.5-flash",
                "gemini-2.5-pro",
                "gemini-2.0-flash",
                "gemini-2.5-flash-lite",
            )
            MangaTranslateEngine.OPENAI -> listOf(
                "gpt-4o-mini",
                "gpt-4o",
                "gpt-4.1-mini",
                "gpt-4.1",
            )
            MangaTranslateEngine.CLAUDE -> listOf(
                "claude-sonnet-4-20250514",
                "claude-3-7-sonnet-latest",
                "claude-3-5-haiku-latest",
            )
            MangaTranslateEngine.GROK -> listOf(
                "grok-3-mini",
                "grok-3",
                "grok-2-vision-1212",
            )
            MangaTranslateEngine.CUSTOM -> listOf(
                "deepseek-chat",
                "deepseek-reasoner",
                "google/gemini-2.5-flash",
                "meta-llama/llama-3.3-70b-instruct",
            )
            else -> emptyList()
        }

        fun keyHintFor(e: MangaTranslateEngine): String = when (e) {
            MangaTranslateEngine.GEMINI -> "Gemini API key (AIza...)"
            MangaTranslateEngine.OPENAI -> "OpenAI API key (sk-...)"
            MangaTranslateEngine.CLAUDE -> "Anthropic API key (sk-ant-...)"
            MangaTranslateEngine.GROK -> "xAI Grok API key (xai-...)"
            MangaTranslateEngine.CUSTOM -> "Custom API key (Bearer token)"
            else -> ""
        }

        fun fromJson(raw: String?): MangaTranslateSettings {
            if (raw.isNullOrBlank()) return DEFAULTS
            return try {
                val o = JSONObject(raw)
                DEFAULTS.copy(
                    enabled = o.optBoolean("enabled", false),
                    orig = o.optString("orig").let { n ->
                        MangaOrigLang.entries.firstOrNull { it.name == n } ?: MangaOrigLang.AUTO
                    },
                    target = o.optString("target").let { n ->
                        MangaTargetLang.entries.firstOrNull { it.name == n } ?: MangaTargetLang.EN
                    },
                    engine = o.optString("engine").let { n ->
                        MangaTranslateEngine.entries.firstOrNull { it.name == n }
                            ?: MangaTranslateEngine.GOOGLE
                    },
                    geminiKey = o.optString("geminiKey", ""),
                    openAiKey = o.optString("openAiKey", ""),
                    claudeKey = o.optString("claudeKey", ""),
                    grokKey = o.optString("grokKey", ""),
                    customKey = o.optString("customKey", ""),
                    customBaseUrl = o.optString("customBaseUrl", ""),
                    geminiModel = o.optString("geminiModel", DEFAULTS.geminiModel).ifBlank { DEFAULTS.geminiModel },
                    openAiModel = o.optString("openAiModel", DEFAULTS.openAiModel).ifBlank { DEFAULTS.openAiModel },
                    claudeModel = o.optString("claudeModel", DEFAULTS.claudeModel).ifBlank { DEFAULTS.claudeModel },
                    grokModel = o.optString("grokModel", DEFAULTS.grokModel).ifBlank { DEFAULTS.grokModel },
                    customModel = o.optString("customModel", DEFAULTS.customModel).ifBlank { DEFAULTS.customModel },
                    visionOcr = o.optBoolean("visionOcr", true),
                    overlayScale = o.optDouble("overlayScale", 1.0).toFloat().coerceIn(0.75f, 1.45f),
                    adaptiveBubble = o.optBoolean("adaptiveBubble", true),
                    tapPeekOriginal = o.optBoolean("tapPeekOriginal", true),
                    localModelId = o.optString("localModelId", DEFAULTS.localModelId).ifBlank { DEFAULTS.localModelId },
                    customGgufUrl = o.optString("customGgufUrl", ""),
                    readingPictures = o.optInt("readingPictures", 1).coerceIn(0, 2),
                    letterFont = o.optInt("letterFont", 0).coerceIn(0, 3),
                    letterColor = o.optInt("letterColor", 0).coerceIn(0, 2),
                    letterCase = o.optInt("letterCase", 0).coerceIn(0, 2),
                )
            } catch (e: Exception) {
                DEFAULTS
            }
        }
    }
}

data class MangaTranslateUi(
    val enabled: Boolean,
    val onToggle: () -> Unit,
    val orig: MangaOrigLang,
    val onOrig: (MangaOrigLang) -> Unit,
    val target: MangaTargetLang,
    val onTarget: (MangaTargetLang) -> Unit,
    val engine: MangaTranslateEngine,
    val onEngine: (MangaTranslateEngine) -> Unit,
    val geminiKey: String,
    val onSaveKey: (String) -> Unit,
    val settings: MangaTranslateSettings = MangaTranslateSettings.DEFAULTS,
    val onSaveSettings: (MangaTranslateSettings) -> Unit = {},
    val onRetranslate: () -> Unit = {},
)

/** One translated text block, in full-image pixels. [bl,bt,br,bb] carries the
 *  measured room around the text (for centering in any language);
 *  [art] marks art lettering/SFX (drawn stroked, no box cover);
 *  [dark] marks a dark-filled speech bubble/narration box. */
data class TLBox(
    val l: Float,
    val t: Float,
    val r: Float,
    val b: Float,
    val text: String,
    val trans: String,
    val bl: Float = 0f,
    val bt: Float = 0f,
    val br: Float = 0f,
    val bb: Float = 0f,
    val art: Boolean = false,
    val dark: Boolean = false,
    val maskPts: List<Float>? = null,
)

private data class RawBox(val l: Float, val t: Float, val r: Float, val b: Float, val text: String)

private suspend fun <T> Task<T>.awaitTask(): T = suspendCancellableCoroutine { c ->
    addOnSuccessListener { r -> if (!c.isCompleted) c.resume(r) }
    addOnFailureListener { e -> if (!c.isCompleted) c.resumeWithException(e ?: Exception("mlkit task failed")) }
}

object MangaTranslateRuntime {
    @Volatile
    var settings: MangaTranslateSettings = MangaTranslateSettings.DEFAULTS
        set(v) {
            field = v
            notifyChanged()
        }

    private val listeners = java.util.concurrent.CopyOnWriteArraySet<() -> Unit>()

    /** Visible page holders register here; fired on every settings write. */
    fun addListener(l: () -> Unit) {
        listeners.add(l)
    }

    fun removeListener(l: () -> Unit) {
        listeners.remove(l)
    }

    private fun notifyChanged() {
        for (l in listeners) runCatching { l() }
    }

    private var dir: File? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val inflight = ConcurrentHashMap<String, Deferred<TLPage>>()
    private val _modelRev = MutableStateFlow(0L)
    fun modelRev(): StateFlow<Long> = _modelRev.asStateFlow()
    private val downloadingModels = ConcurrentHashMap.newKeySet<String>()
    private val chapterScriptCache = ConcurrentHashMap<String, Pair<Script, Script?>>()

    /** Force-clear cached translated pages (optionally all pages) and trigger refresh. */
    fun clearCache() {
        runCatching { dir?.listFiles()?.forEach { it.delete() } }
        notifyChanged()
    }

    /** Point at the app's files dir once (the cache lives under it). */
    fun configure(ctx: Context) {
        LocalGgufRuntime.configure(ctx)
        if (dir == null) {
            dir = File(ctx.applicationContext.filesDir, "manga_translate").apply { mkdirs() }
            scope.launchBlock { prune() }
            scope.launchBlock { warmupEngines() }
        }
    }

    private suspend fun warmupEngines() {
        val blank = try {
            Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888).apply { eraseColor(AndroidColor.WHITE) }
        } catch (e: Exception) {
            null
        } ?: return
        try {
            val img = InputImage.fromBitmap(blank, 0)
            val recs = listOf(latinRec, jaRec, koRec, zhRec, hiRec)
            val waits = longArrayOf(0, 10_000, 20_000, 30_000, 60_000, 120_000)
            for (w in waits) {
                if (w > 0) delay(w)
                var ok = 0
                for (r in recs) {
                    try {
                        r.process(img).awaitTask()
                        ok++
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        // Module still downloading — a later pass retries.
                    }
                }
                try {
                    langIdentifier.identifyLanguage("hello").awaitTask()
                    ok++
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                }
                if (ok >= recs.size + 1) return
            }
        } finally {
            try {
                blank.recycle()
            } catch (e: Exception) {
            }
        }
    }

    private fun CoroutineScope.launchBlock(block: suspend () -> Unit) {
        val job = this.async { block() }
        job.invokeOnCompletion { /* fire and forget */ }
    }

    enum class TLStatus { OK, BLANK_PAGE, ALREADY_TARGET, ENGINE_FAILED, OCR_PENDING }

    /** One page's translation result (see [TLStatus]). */
    data class TLPage(val boxes: List<TLBox>, val status: TLStatus, val note: String)

    suspend fun translatePage(
        pageKey: String,
        file: File,
        imgW: Int,
        imgH: Int,
        st: MangaTranslateSettings = settings,
        onStatus: (String) -> Unit = {},
        onPartial: (List<TLBox>) -> Unit = {},
    ): TLPage {
        if (!st.enabled || imgW <= 0 || imgH <= 0) {
            // Enabled but dimension-less is a caller bug, not a blank page:
            // say so instead of stamping "No text found" on it.
            if (st.enabled) Logs.log("Manga", "tl-page skip img=" + imgW + "x" + imgH)
            return TLPage(emptyList(), TLStatus.BLANK_PAGE, "")
        }
        if (st.orig != MangaOrigLang.AUTO && st.orig.code == st.target.code) {
            val note = "Already " + st.target.label
            Logs.log("Manga", "tl-page already-target")
            onStatus(note)
            return TLPage(emptyList(), TLStatus.ALREADY_TARGET, note)
        }
        val d = dir ?: run {
            Logs.log("Manga", "tl-page no-dir")
            return TLPage(emptyList(), TLStatus.ENGINE_FAILED, "")
        }
        Logs.log("Manga", "tl-page start img=" + imgW + "x" + imgH + " orig=" + st.orig.name + " target=" + st.target.name + " engine=" + st.engine.name + " file=" + file.exists() + "/" + runCatching { file.length() }.getOrDefault(-1L))
        // v13: contour-safe oval text fitting + streaming dialogue overlay + target-aware GGUF selection
        val hk = sha1("$pageKey|${st.cacheKeyTag()}|v13")
        val cacheFile = File(d, "$hk.json")
        readCache(cacheFile)?.let {
            Logs.log("Manga", "tl-page cache-hit boxes=" + it.size)
            return TLPage(it, TLStatus.OK, "")
        }
        val def = inflight.getOrPut(hk) { scope.async { runTranslate(pageKey, file, imgW, imgH, st, onStatus, onPartial) } }
        return try {
            val result = def.await()
            if (result.boxes.isNotEmpty()) writeCache(cacheFile, result.boxes)
            result
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Logs.log("Manga", "tl-page error=" + e.javaClass.simpleName)
            TLPage(emptyList(), TLStatus.ENGINE_FAILED, "")
        } finally {
            if (def.isCompleted) inflight.remove(hk, def)
        }
    }

    private suspend fun runTranslate(
        pageKey: String,
        file: File,
        imgW: Int,
        imgH: Int,
        st: MangaTranslateSettings,
        onStatus: (String) -> Unit,
        onPartial: (List<TLBox>) -> Unit = {},
    ): TLPage = withContext(Dispatchers.IO) {
        onStatus("Reading…")
        val seriesKey = if ('/' in pageKey) pageKey.substringBeforeLast('/') else pageKey
        val (raw, downloading) = try {
            ocrPage(seriesKey, file, imgW, imgH, st.orig, onStatus)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Logs.log("Manga", "tl-run error=" + e.javaClass.simpleName)
            return@withContext TLPage(emptyList(), TLStatus.ENGINE_FAILED, "")
        }
        if (raw.isEmpty()) {
            Logs.log("Manga", "tl-page raw=0 downloading=" + downloading)
            return@withContext if (downloading) TLPage(emptyList(), TLStatus.OCR_PENDING, "")
            else {
                onStatus("No text found")
                TLPage(emptyList(), TLStatus.BLANK_PAGE, "No text found")
            }
        }
        // Stacked lines of one bubble become ONE block: translating them
        // together keeps the sentence whole and renders one clean bubble.
        val grouped = groupBubbles(raw)
        if (grouped.isEmpty()) return@withContext TLPage(emptyList(), TLStatus.BLANK_PAGE, "No text found")
        val kept = if (imgW > 0) {
            grouped.filter { (it.b - it.t) >= imgW * 0.012f }
        } else grouped
        if (kept.isEmpty()) {
            Logs.log("Manga", "tl-page raw=" + raw.size + " grouped=" + grouped.size + " kept=0 (tiny-text gate)")
            onStatus("No text found")
            return@withContext TLPage(emptyList(), TLStatus.BLANK_PAGE, "No text found")
        }
        onStatus("Translating 0/${kept.size}…")
        val texts = kept.map { cleanOcr(it.text) }
        Logs.log("Manga", "tl-tr run engine=" + st.engine.name + " orig=" + st.orig.name + " target=" + st.target.code + " boxes=" + texts.size + " vision=" + st.visionOcr)
        val sendTexts = texts.map { normalizeCaps(it) }

        // Detect bubble interiors & contours BEFORE translating so every dialogue can
        // paint onto the page immediately as soon as its translation finishes!
        val bubbles = detectBubbles(file, imgW, imgH, kept)
        val missingRoomIndices = bubbles.indices.filter { bubbles[it].rect == null }
        val partialRooms = if (missingRoomIndices.isNotEmpty()) {
            val subBoxes = missingRoomIndices.map { kept[it] }
            val scanned = measureRooms(file, imgW, imgH, subBoxes)
            val map = HashMap<Int, Room>(missingRoomIndices.size)
            missingRoomIndices.forEachIndexed { j, origIdx -> map[origIdx] = scanned[j] }
            map
        } else emptyMap()

        fun buildBox(i: Int, rawReply: String?): TLBox? {
            val b = kept.getOrNull(i) ?: return null
            val rawTr = rawReply?.trim().orEmpty()
            var t = cleanTrans(rawTr)
            if (t.isBlank() || t.equals(texts.getOrNull(i), ignoreCase = true)) return null
            if (!hasTargetScript(t, st.target)) return null
            if (hasLeftoverSource(t, texts.getOrNull(i).orEmpty(), st.target) &&
                st.engine == MangaTranslateEngine.GOOGLE
            ) {
                val stripped = cleanTrans(stripLeakedWords(t, texts.getOrNull(i).orEmpty()))
                if (stripped.isNotBlank() && hasTargetScript(stripped, st.target)) {
                    t = stripped
                }
            }
            val rm = partialRooms[i]
            val bub = bubbles.getOrNull(i)
            val isDark = bub?.dark ?: (rm?.art == true && b.text.length > 2)
            val bubRect = bub?.rect
            val bubMask = bub?.maskPts
            val isArt = !isDark && (rm?.art == true) && (b.b - b.t) >= imgW * 0.045f
            return if (bubRect != null) TLBox(b.l, b.t, b.r, b.b, b.text, t, bubRect.left, bubRect.top, bubRect.right, bubRect.bottom, false, isDark, bubMask)
            else if (rm?.room != null) {
                val o = rm.room!!
                TLBox(b.l, b.t, b.r, b.b, b.text, t, o.left, o.top, o.right, o.bottom, false, isDark)
            } else if (isArt) TLBox(b.l, b.t, b.r, b.b, b.text, t, art = true, dark = false)
            else TLBox(b.l, b.t, b.r, b.b, b.text, t, dark = isDark)
        }

        val liveBoxes = arrayOfNulls<TLBox>(kept.size)
        val rawReplies = arrayOfNulls<String>(kept.size)
        val publishLock = Any()
        var finishedCalls = 0
        suspend fun onTranslatedItem(i: Int, rawReply: String?) {
            var fixedReply = rawReply
            if (st.engine == MangaTranslateEngine.GOOGLE) {
                val sl = if (st.orig == MangaOrigLang.AUTO) "auto" else st.orig.code
                val t = rawReply?.trim().orEmpty()
                if (t.isNotBlank() && hasLeftoverSource(t, texts.getOrNull(i).orEmpty(), st.target)) {
                    fixedReply = gtxOne(normalizeCaps(texts.getOrNull(i).orEmpty()), sl, st.target.code)
                        ?.trim()?.takeIf { it.isNotEmpty() } ?: rawReply
                }
            }
            val box = buildBox(i, fixedReply)
            var snapshot: List<TLBox>? = null
            var prog = 0
            synchronized(publishLock) {
                rawReplies[i] = fixedReply
                if (box != null) {
                    liveBoxes[i] = box
                    snapshot = liveBoxes.filterNotNull()
                }
                finishedCalls++
                prog = finishedCalls.coerceAtMost(kept.size)
            }
            onStatus("Translating $prog/${kept.size}…")
            snapshot?.let { if (it.isNotEmpty()) onPartial(it) }
        }

        try {
            val useVision = st.visionOcr && st.engine.supportsVision && st.activeKey().isNotBlank()
            if (useVision) {
                onStatus("AI Vision translating ${kept.size}…")
                val vis = translateWithVision(file, imgW, imgH, kept, sendTexts, st)
                if (vis != null) {
                    vis.forEachIndexed { i, tr -> onTranslatedItem(i, tr) }
                } else {
                    translateStreaming(sendTexts, st, ::onTranslatedItem)
                }
            } else {
                translateStreaming(sendTexts, st, ::onTranslatedItem)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return@withContext TLPage(emptyList(), TLStatus.ENGINE_FAILED, "")
        }

        val done = synchronized(publishLock) { liveBoxes.filterNotNull() }
        if (done.isEmpty()) {
            val anyReply = rawReplies.any { !it.isNullOrBlank() }
            Logs.log("Manga", "tl-page raw=" + raw.size + " kept=" + kept.size + " replies=" + rawReplies.count { !it.isNullOrBlank() } + " final=0")
            return@withContext if (anyReply) {
                val note = "Already " + st.target.label
                onStatus(note)
                TLPage(emptyList(), TLStatus.ALREADY_TARGET, note)
            } else {
                TLPage(emptyList(), TLStatus.ENGINE_FAILED, "")
            }
        }
        Logs.log("Manga", "tl-page raw=" + raw.size + " grouped=" + grouped.size + " kept=" + kept.size + " translated=" + rawReplies.count { !it.isNullOrBlank() } + " final=" + done.size)
        return@withContext TLPage(done, TLStatus.OK, "")
    }

    /**
     * Batch text translation with the runtime's settings (also used by the
     * novel reader for plain paragraphs).
     */
    suspend fun translateTexts(texts: List<String>, st: MangaTranslateSettings): List<String?> =
        translateAll(texts, st)

    /** Strip batch-numbering and quote junk the engines echo. */
    private fun cleanTrans(t: String): String {
        var s = t.trim()
        s = s.replace(Regex("""^\s*(?:\d{1,3}[.)]\s*)+"""), "")
        s = s.replace(Regex("""^['"`:;,.\s\-]+"""), "")
        s = s.replace(Regex("""['"`:;,.\s\-]+$"""), "")
        return s.replace(Regex("""\s+"""), " ").trim()
    }

    /** Non-Latin targets should contain at least one native-script char unless purely symbolic/numeric. */
    private fun hasTargetScript(t: String, target: MangaTargetLang): Boolean {
        val hasLetters = t.any { it.isLetter() }
        if (!hasLetters) return true
        val ranges: List<CharRange> = when (target) {
            MangaTargetLang.HI, MangaTargetLang.MR -> listOf('\u0900'..'\u097F')
            MangaTargetLang.BN -> listOf('\u0980'..'\u09FF')
            MangaTargetLang.TA -> listOf('\u0B80'..'\u0BFF')
            MangaTargetLang.TE -> listOf('\u0C00'..'\u0C7F')
            MangaTargetLang.GU -> listOf('\u0A80'..'\u0AFF')
            MangaTargetLang.KN -> listOf('\u0C80'..'\u0CFF')
            MangaTargetLang.ML -> listOf('\u0D00'..'\u0D7F')
            MangaTargetLang.PA -> listOf('\u0A00'..'\u0A7F')
            MangaTargetLang.AR, MangaTargetLang.UR, MangaTargetLang.FA -> listOf('\u0600'..'\u06FF', '\u0750'..'\u077F')
            MangaTargetLang.RU, MangaTargetLang.UK -> listOf('\u0400'..'\u04FF')
            MangaTargetLang.TH -> listOf('\u0E00'..'\u0E7F')
            else -> return true
        }
        return t.any { ch -> ranges.any { ch in it } }
    }


    // ---- OCR ----

    private val latinRec: TextRecognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }
    private val jaRec: TextRecognizer by lazy {
        TextRecognition.getClient(JapaneseTextRecognizerOptions.Builder().build())
    }
    private val koRec: TextRecognizer by lazy {
        TextRecognition.getClient(KoreanTextRecognizerOptions.Builder().build())
    }
    private val zhRec: TextRecognizer by lazy {
        TextRecognition.getClient(ChineseTextRecognizerOptions.Builder().build())
    }
    private val hiRec: TextRecognizer by lazy {
        TextRecognition.getClient(DevanagariTextRecognizerOptions.Builder().build())
    }

    /**
     * A freshly-built client for [script] (same options as the shared one).
     * A recognizer answers one image at a time, so parallel tile OCR gives
     * each lane its own client; the on-device model underneath is shared, so
     * this costs no extra download.
     */
    private fun newRec(script: Script): TextRecognizer = when (script) {
        Script.LATIN -> TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        Script.JA -> TextRecognition.getClient(JapaneseTextRecognizerOptions.Builder().build())
        Script.KO -> TextRecognition.getClient(KoreanTextRecognizerOptions.Builder().build())
        Script.ZH -> TextRecognition.getClient(ChineseTextRecognizerOptions.Builder().build())
        Script.HI -> TextRecognition.getClient(DevanagariTextRecognizerOptions.Builder().build())
    }

    private enum class Script { LATIN, JA, KO, ZH, HI }

    private fun scriptOf(text: String): Script {
        var ja = 0; var ko = 0; var zh = 0; var hi = 0; var latin = 0
        for (ch in text) {
            when (ch) {
                in '\u3040'..'\u30ff', in '\uff00'..'\uffef' -> ja++
                in '\uac00'..'\ud7af', in '\u1100'..'\u11ff' -> ko++
                in '\u0900'..'\u097f' -> hi++
                in '\u4e00'..'\u9fff', in '\u3400'..'\u4dbf' -> zh++
                in 'a'..'z', in 'A'..'Z' -> latin++
            }
        }
        // Kana decides Japanese even with kanji around; otherwise majority wins.
        if (ja > 0) return Script.JA
        if (ko >= zh && ko >= hi && ko >= latin) return if (ko > 0) Script.KO else Script.LATIN
        if (hi >= zh && hi >= latin) return if (hi > 0) Script.HI else Script.LATIN
        if (zh >= latin) return if (zh > 0) Script.ZH else Script.LATIN
        return Script.LATIN
    }

    /**
     * OCR over vertical tiles (a strip can be 15k px tall — never one
     * bitmap). Boxes come back in full-image pixels, one [RawBox] per text
     * block (roughly one bubble).
     *
     * First-use model download is the slow part: calls made while the
     * module downloads FAIL per tile. Those all-failed passes wait and
     * retry (bounded, a few minutes) instead of reporting "no text" — a
     * pass where the engine ANSWERED (zero failures) but saw nothing is a
     * genuinely blank page and returns at once.
     */
    /**
     * OCR over vertical tiles (see [ocrPage] docs for the pass structure).
     * Returns the boxes plus whether the models may still be downloading: a
     * retry can only help while the engines are still answering with
     * failures — a clean empty pass means the page holds no (readable) text.
     */
    private suspend fun ocrPage(seriesKey: String, file: File, imgW: Int, imgH: Int, orig: MangaOrigLang, onStatus: (String) -> Unit): Pair<List<RawBox>, Boolean> {
        val dec: BitmapRegionDecoder? = try {
            BitmapRegionDecoder.newInstance(file.absolutePath, false)
        } catch (e: Exception) {
            null
        }
        if (dec == null) {
            // The region decoder rejects the file (a mid-download partial, or
            // a format it cannot handle while the viewer itself shows it
            // fine). This is never a blank page: log the facts, try a plain
            // full decode, and otherwise mark it retryable so holder backoff
            // re-tries instead of stamping "No text found".
            Logs.log("Manga", "tl-decode region-fail exists=" + file.exists() + " len=" + runCatching { file.length() }.getOrDefault(-1L) + " ext=" + file.name.substringAfterLast('.', ""))
            fullDecodeFallback(file, orig)?.let { return it to false }
            return emptyList<RawBox>() to true
        }
        try {
            val w = if (dec.width > 0) dec.width else imgW
            val h = if (dec.height > 0) dec.height else imgH
            if (w <= 0 || h <= 0) {
                Logs.log("Manga", "tl-decode dims dec=" + runCatching { dec.width }.getOrDefault(-1) + "x" + runCatching { dec.height }.getOrDefault(-1) + " arg=" + imgW + "x" + imgH)
                return emptyList<RawBox>() to true
            }
            val maxWidth = when (settings.readingPictures) {
                0 -> 1150.0
                2 -> 2200.0
                else -> 1600.0
            }
            val sample = max(1, ceil(w / maxWidth).toInt())
            val tileH = 1800
            val overlap = 80
            val fixed = fixedScriptFor(orig)
            // 0s, 5s, 15s, 30s, 60s, 120s between passes (~4 min cover).
            val waits = longArrayOf(0, 5_000, 15_000, 30_000, 60_000, 120_000)
            var scripts: Pair<Script, Script?>? = if (fixed != null) {
                Pair<Script, Script?>(fixed, null)
            } else {
                chapterScriptCache[seriesKey]
            }
            var usedCachedScript = fixed == null && scripts != null
            for (attempt in waits.indices) {
                if (attempt > 0) delay(waits[attempt])
                val tiles = decodeTiles(dec, w, h, sample, tileH, overlap, 24)
                if (tiles.isEmpty()) {
                    Logs.log("Manga", "tl-decode no-tiles w=" + w + " h=" + h + " sample=" + sample)
                    return emptyList<RawBox>() to true
                }
                val resolved = scripts ?: detectScripts(tiles).also {
                    scripts = it
                    if (fixed == null) chapterScriptCache[seriesKey] = it
                }
                var scr = resolved
                var primary = scr.first
                var runner = scr.second
                var (out, failed) = ocrTiles(tiles, primary, sample)
                if (out.isEmpty() && failed == 0 && usedCachedScript) {
                    // Cached script saw nothing on this page — re-probe all 5 scripts once
                    usedCachedScript = false
                    val fresh = detectScripts(tiles).also {
                        scripts = it
                        chapterScriptCache[seriesKey] = it
                    }
                    scr = fresh
                    if (scr.first != primary) {
                        primary = scr.first
                        runner = scr.second
                        val retryRes = ocrTiles(tiles, primary, sample)
                        out = retryRes.first
                        failed = retryRes.second
                    }
                }
                if (out.isNotEmpty()) {
                    recycleTiles(tiles)
                    Logs.log("Manga", "tl-ocr pass=" + attempt + " script=" + primary + " tiles=" + tiles.size + " boxes=" + out.size + " failed=" + failed)
                    return mergeRows(out) to false
                }
                // Primary answered fine but saw nothing: a sparse or mixed
                // page (English art with vertical Japanese SFX, tiny
                // hand-lettering the tile scale smears). Second chance with
                // the runner-up script on the same tiles before blanking.
                if (failed == 0 && runner != null) {
                    val (out2, failed2) = ocrTiles(tiles, runner, sample)
                    if (out2.isNotEmpty()) {
                        recycleTiles(tiles)
                        Logs.log("Manga", "tl-ocr pass=" + attempt + " script=" + primary + "+" + runner + " tiles=" + tiles.size + " boxes=" + out2.size)
                        return mergeRows(out2) to false
                    }
                    if (failed2 > 0) {
                        recycleTiles(tiles)
                        continue
                    }
                }
                if (failed == 0) {
                    // Engine answered fine but saw no text. A truly blank
                    // page returns here — after one full-resolution re-pass,
                    // since tiny text the tile scale smeared is often crisp
                    // at full res.
                    recycleTiles(tiles)
                    onStatus("Reading… (hi-res pass)")
                    val (hiOut, hiFailed) = fullResOcr(dec, w, h, primary, runner)
                    if (hiOut.isNotEmpty()) return hiOut to false
                    if (hiFailed > 0) continue
                    Logs.log("Manga", "tl-ocr script=" + primary + " blank page")
                    return emptyList<RawBox>() to false
                }
                recycleTiles(tiles)
                // Otherwise the model is still downloading — next pass waits.
            }
            return emptyList<RawBox>() to true
        } finally {
            try {
                dec.recycle()
            } catch (e: Exception) {
            }
        }
    }

    /** Fixed recognizer for an explicit source language, null when the
     *  probe must decide (see [detectScripts]). */
    private fun fixedScriptFor(orig: MangaOrigLang): Script? = when (orig) {
        MangaOrigLang.JA -> Script.JA
        MangaOrigLang.KO -> Script.KO
        MangaOrigLang.ZH -> Script.ZH
        MangaOrigLang.HI -> Script.HI
        MangaOrigLang.EN,
        MangaOrigLang.ES,
        MangaOrigLang.FR,
        MangaOrigLang.DE,
        MangaOrigLang.PT,
        MangaOrigLang.IT,
        MangaOrigLang.VI,
        MangaOrigLang.ID -> Script.LATIN
        MangaOrigLang.AUTO,
        MangaOrigLang.RU,
        MangaOrigLang.AR,
        MangaOrigLang.TH -> null
    }

    /**
     * Plain full-bitmap OCR for files the region decoder rejects (see the
     * `dec == null` branch in [ocrPage]): a mid-download partial or a format
     * it cannot handle while the viewer itself shows it fine. The bitmap is
     * downsampled to the same ~1600px width the tiled path uses, then goes
     * through the same probe + primary + runner-up path — boxes come back
     * in full-image pixels exactly like the tiled path. Null when even this
     * cannot read the file (the caller marks the page retryable).
     */
    private suspend fun fullDecodeFallback(file: File, orig: MangaOrigLang): List<RawBox>? {
        val path = file.absolutePath
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        try {
            BitmapFactory.decodeFile(path, bounds)
        } catch (e: Exception) {
            return null
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        val sw = max(1, ceil(bounds.outWidth / 1600.0).toInt())
        val bmp = try {
            BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sw })
        } catch (e: Exception) {
            null
        } ?: return null
        val tiles = arrayListOf(0 to bmp)
        try {
            if (bmp.width <= 0 || bmp.height <= 0) return null
            val fixed = fixedScriptFor(orig)
            val scripts = if (fixed != null) Pair<Script, Script?>(fixed, null) else detectScripts(tiles)
            val (primary, runner) = scripts
            val (out, failed) = ocrTiles(tiles, primary, sw)
            if (out.isNotEmpty()) {
                Logs.log("Manga", "tl-ocr fullbmp script=" + primary + " boxes=" + out.size + " failed=" + failed)
                return mergeRows(out)
            }
            if (failed == 0 && runner != null) {
                val (out2, _) = ocrTiles(tiles, runner, sw)
                if (out2.isNotEmpty()) {
                    Logs.log("Manga", "tl-ocr fullbmp script=" + primary + "+" + runner + " boxes=" + out2.size)
                    return mergeRows(out2)
                }
            }
            return null
        } finally {
            recycleTiles(tiles)
        }
    }

    /** One vertical-tile decode of [dec] (see [ocrPage]). */
    private fun decodeTiles(
        dec: BitmapRegionDecoder,
        w: Int,
        h: Int,
        sample: Int,
        tileH: Int,
        overlap: Int,
        cap: Int,
    ): ArrayList<Pair<Int, Bitmap>> {
        val tiles = ArrayList<Pair<Int, Bitmap>>()
        var y = 0
        while (y * 1L * sample < h) {
            val y0s = y
            val y1s = min(y + tileH, ceil(h.toDouble() / sample).toInt().coerceAtLeast(1))
            val rect = Rect(0, y0s * sample, w, min(h, y1s * sample))
            if (rect.height() <= 0) break
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            val bmp = try {
                dec.decodeRegion(rect, opts)
            } catch (e: Exception) {
                null
            }
            if (bmp != null) tiles.add(y0s to bmp)
            y = y1s - overlap
            if (y1s * 1L * sample >= h) break
            if (tiles.size > cap) break
        }
        return tiles
    }

    /**
     * OCR of decoded tiles, 3 at a time, each lane on its own client (a
     * client answers one image at a time). Order is restored by index so
     * the overlap fold is stable. Returns the boxes plus how many tiles
     * threw (a still-downloading model fails every tile it touches).
     */
    private suspend fun ocrTiles(
        tiles: List<Pair<Int, Bitmap>>,
        script: Script,
        sample: Int,
    ): Pair<List<RawBox>, Int> {
        val sem = Semaphore(3)
        val pool = List(3) { newRec(script) }
        val parts = coroutineScope {
            tiles.mapIndexed { i, (y0s, bmp) ->
                async {
                    sem.withPermit {
                        val rec = pool[i % pool.size]
                        try {
                            Triple(i, ocrTile(rec, bmp, y0s, sample), false)
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            Triple(i, emptyList<RawBox>(), true)
                        }
                    }
                }
            }.awaitAll()
        }.sortedBy { it.first }
        val out = ArrayList<RawBox>()
        var failed = 0
        for ((_, boxes, bad) in parts) {
            if (bad) failed++ else out.addAll(boxes)
        }
        return out to failed
    }

    private fun recycleTiles(tiles: List<Pair<Int, Bitmap>>) {
        for ((_, bmp) in tiles) {
            try {
                if (!bmp.isRecycled) bmp.recycle()
            } catch (e: Exception) {
            }
        }
    }

    /**
     * One full-resolution pass (no downsampling) for pages the fast tile
     * pass blanked: tiny hand-lettering the 1600px scale smears is often
     * crisp at full res. Boxes come back merged; the failure count tells
     * the caller whether a model is still downloading (wait) or the page
     * is truly blank (stop).
     */
    private suspend fun fullResOcr(
        dec: BitmapRegionDecoder,
        w: Int,
        h: Int,
        primary: Script,
        runner: Script?,
    ): Pair<List<RawBox>, Int> {
        val tiles = decodeTiles(dec, w, h, 1, 1200, 80, 40)
        if (tiles.isEmpty()) return emptyList<RawBox>() to 1
        val (out, failed) = ocrTiles(tiles, primary, 1)
        if (out.isNotEmpty()) {
            recycleTiles(tiles)
            Logs.log("Manga", "tl-ocr fullres script=" + primary + " tiles=" + tiles.size + " boxes=" + out.size)
            return mergeRows(out) to 0
        }
        if (failed == 0 && runner != null) {
            val (out2, failed2) = ocrTiles(tiles, runner, 1)
            recycleTiles(tiles)
            if (out2.isNotEmpty()) {
                Logs.log("Manga", "tl-ocr fullres script=" + primary + "+" + runner + " tiles=" + tiles.size + " boxes=" + out2.size)
                return mergeRows(out2) to 0
            }
            return emptyList<RawBox>() to failed2
        }
        recycleTiles(tiles)
        if (failed == 0) Logs.log("Manga", "tl-ocr fullres script=" + primary + " blank page")
        return emptyList<RawBox>() to failed
    }

    /**
     * Up to three tiles (top/middle/bottom) decide the script — a credits
     * strip at the top must not pick the recognizer for the whole page.
     * Latin is tried first (fast path: most scanlations are Latin); when it
     * sees almost nothing — vertical Japanese, clean Korean/Chinese pages,
     * the old "manga never translates" class — every recognizer is asked
     * on the same tiles at once and the one that actually reads something
     * wins. The runner-up comes back too, so a page the winner still
     * blanks gets a second chance with it instead of staying empty.
     * Bounded to this probe, so the common path costs nothing extra.
     */
    /**
     * Multi-script page probe across up to 3 representative tiles (top/mid/bottom).
     * Never aborts on small Latin watermarks/credits ("raw.com", SFX): scores all 5
     * recognizers by their actual script characters so Japanese/Korean/Chinese/Hindi
     * raws are detected accurately even when English credit lines exist on the page.
     */
    private suspend fun detectScripts(tiles: List<Pair<Int, Bitmap>>): Pair<Script, Script?> {
        val first = tiles.firstOrNull()
        val mid = tiles.getOrNull(tiles.size / 2)
        val last = tiles.lastOrNull()
        val probeTiles = listOfNotNull(
            first,
            mid?.takeIf { it.first != first?.first },
            last?.takeIf { it.first != first?.first && it.first != mid?.first },
        ).take(3)

        val scores = coroutineScope {
            listOf(
                async { Script.JA to probeScriptChars(jaRec, probeTiles, Script.JA) },
                async { Script.KO to probeScriptChars(koRec, probeTiles, Script.KO) },
                async { Script.ZH to probeScriptChars(zhRec, probeTiles, Script.ZH) },
                async { Script.HI to probeScriptChars(hiRec, probeTiles, Script.HI) },
                async { Script.LATIN to probeScriptChars(latinRec, probeTiles, Script.LATIN) },
            ).awaitAll()
        }
        // CJK/Hangul/Devanagari glyphs carry 2x weight vs Latin so a 10-char URL watermark
        // never steals a Japanese/Korean page.
        val weighted = scores.map { (sc, cnt) ->
            val w = if (sc == Script.LATIN) cnt else cnt * 2
            Triple(sc, cnt, w)
        }.sortedByDescending { it.third }

        Logs.log(
            "Manga",
            "tl-probe " + weighted.joinToString(" ") { "${it.first.name}=${it.second}(w${it.third})" },
        )
        val best = weighted.firstOrNull { it.second >= 2 } ?: return Script.LATIN to null
        val second = weighted.drop(1).firstOrNull { it.second >= 2 && it.first != best.first }?.first
        return best.first to second
    }

    private suspend fun probeScriptChars(rec: TextRecognizer, tiles: List<Pair<Int, Bitmap>>, expect: Script): Int {
        var total = 0
        for ((_, bmp) in tiles) {
            val txt = try {
                rec.process(InputImage.fromBitmap(bmp, 0)).awaitTask()
                    .textBlocks.joinToString(" ") { it.text.orEmpty() }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                ""
            }
            if (txt.isBlank()) continue
            var hits = 0
            for (ch in txt) {
                val ok = when (expect) {
                    Script.JA -> ch in '\u3040'..'\u30ff' || ch in '\u4e00'..'\u9fff'
                    Script.KO -> ch in '\uac00'..'\ud7af' || ch in '\u1100'..'\u11ff'
                    Script.ZH -> ch in '\u4e00'..'\u9fff' || ch in '\u3400'..'\u4dbf'
                    Script.HI -> ch in '\u0900'..'\u097f'
                    Script.LATIN -> ch in 'a'..'z' || ch in 'A'..'Z'
                }
                if (ok) hits++
            }
            // Also detect pure kana presence on JA vs ZH tie-breaking
            if (expect == Script.JA && txt.any { it in '\u3040'..'\u30ff' }) hits += 6
            total += hits
        }
        return total
    }

    /** How much text [rec] reads across the probe tiles (0 when the model is still down). */
    private suspend fun probeLen(rec: TextRecognizer, tiles: List<Pair<Int, Bitmap>>): Int {
        var total = 0
        for ((_, bmp) in tiles) {
            total += readLen(rec, InputImage.fromBitmap(bmp, 0))
        }
        return total
    }

    /** How much text [rec] reads on [img] (0 when the model is still down). */
    private suspend fun readLen(rec: TextRecognizer, img: InputImage): Int {
        return try {
            rec.process(img).awaitTask().textBlocks.sumOf { it.text?.trim()?.length ?: 0 }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            0
        }
    }

    /** OCR of one vertical tile, in full-image pixels (see [ocrPage]). */
    private suspend fun ocrTile(rec: TextRecognizer, bmp: Bitmap, y0s: Int, sample: Int): List<RawBox> {
        val out = ArrayList<RawBox>()
        val text = rec.process(InputImage.fromBitmap(bmp, 0)).awaitTask()
        for (block in text.textBlocks) {
            val box = block.boundingBox ?: continue
            val t = block.text?.trim().orEmpty()
            if (t.length < 2) continue
            out.add(
                RawBox(
                    l = (box.left + 0) * sample.toFloat(),
                    t = (y0s + box.top) * sample.toFloat(),
                    r = (box.right) * sample.toFloat(),
                    b = (y0s + box.bottom) * sample.toFloat(),
                    text = t,
                )
            )
        }
        return out
    }

    /**
     * Tiles overlap, so a bubble on a seam is seen twice: fold boxes that
     * overlap heavily, keeping the taller read.
     */
    private fun mergeRows(boxes: List<RawBox>): List<RawBox> {
        if (boxes.isEmpty()) return boxes
        val sorted = boxes.sortedWith(compareBy({ it.t }, { it.l }))
        val out = ArrayList<RawBox>()
        for (b in sorted) {
            val last = out.lastOrNull()
            if (last != null && overlaps(last, b)) {
                if (area(b) > area(last)) out[out.lastIndex] = b
            } else {
                out.add(b)
            }
        }
        return out
    }

    private fun overlaps(a: RawBox, b: RawBox): Boolean {
        val ix = min(a.r, b.r) - max(a.l, b.l)
        val iy = min(a.b, b.b) - max(a.t, b.t)
        if (ix <= 0 || iy <= 0) return false
        val ia = ix * iy
        return ia > 0.62f * min(area(a), area(b))
    }

    private fun area(b: RawBox): Float = max(0f, b.r - b.l) * max(0f, b.b - b.t)

    /** White room around one text box + whether it sits on art (SFX). */
    private data class Room(val room: RectF?, val art: Boolean)

    /**
     * Per-box white room, measured with directional scans that stop at ink —
     * never a flood fill, so nothing can leak. The room is the white space
     * holding the text (bubble interior or dialogue panel), used to CENTER
     * the translation in any language. Boxes whose crop border is mostly
     * non-white sit on art (SFX lettering): room null, art true.
     */
    private fun measureRooms(file: File, imgW: Int, imgH: Int, boxes: List<RawBox>): List<Room> {
        if (boxes.isEmpty()) return emptyList()
        val dec = try {
            BitmapRegionDecoder.newInstance(file.absolutePath, false)
        } catch (e: Exception) {
            null
        } ?: return boxes.map { Room(null, false) }
        return try {
            val w = if (dec.width > 0) dec.width else imgW
            val h = if (dec.height > 0) dec.height else imgH
            if (w <= 0 || h <= 0) boxes.map { Room(null, false) }
            else boxes.map { measureOne(dec, w, h, it) }
        } catch (e: Exception) {
            boxes.map { Room(null, false) }
        } finally {
            try {
                dec.recycle()
            } catch (e: Exception) {
            }
        }
    }

    private fun measureOne(dec: BitmapRegionDecoder, w: Int, h: Int, b: RawBox): Room {
        return try {
            val bw = (b.r - b.l).coerceAtLeast(1f)
            val bh = (b.b - b.t).coerceAtLeast(1f)
            val ex = bw * 1.0f
            val ey = bh * 1.0f
            val cl = max(0f, b.l - ex).toInt()
            val ct = max(0f, b.t - ey).toInt()
            val cr = min(w.toFloat(), b.r + ex).toInt()
            val cb = min(h.toFloat(), b.b + ey).toInt()
            val cw = cr - cl
            val ch = cb - ct
            if (cw < 16 || ch < 16) return Room(null, false)
            val scale = min(1f, 160f / max(cw, ch))
            val sw = max(10, (cw * scale).toInt())
            val sh = max(10, (ch * scale).toInt())
            val bmp = dec.decodeRegion(
                Rect(cl, ct, cr, cb),
                BitmapFactory.Options().apply { inSampleSize = max(1, min(cw / sw, ch / sw)) },
            ) ?: return Room(null, false)
            try {
                val dw = bmp.width
                val dh = bmp.height
                if (dw < 10 || dh < 10) return Room(null, false)
                val px = IntArray(dw * dh)
                bmp.getPixels(px, 0, dw, 0, 0, dw, dh)
                val white = BooleanArray(dw * dh)
                for (i in px.indices) {
                    val p = px[i]
                    white[i] = ((p shr 16) and 0xff) > 195 &&
                        ((p shr 8) and 0xff) > 195 && (p and 0xff) > 195
                }
                // Art test: how much of the crop BORDER is white? Bubbles
                // and dialogue panels sit in white; SFX sits on art.
                var border = 0
                var borderWhite = 0
                for (x in 0 until dw) {
                    for (y in intArrayOf(0, dh - 1)) {
                        border++
                        if (white[y * dw + x]) borderWhite++
                    }
                }
                for (y in 1 until dh - 1) {
                    for (x in intArrayOf(0, dw - 1)) {
                        border++
                        if (white[y * dw + x]) borderWhite++
                    }
                }
                // Bubble or SFX? Decided AFTER the room scan below: a found
                // white room is dialogue even on a dark panel (the crop border
                // catches panel art); only a missing room + a clearly dark
                // border (white < 35%, not 50%) + tall glyphs is SFX.
                val borderDark = borderWhite.toFloat() / max(1, border) < 0.35f
                // Text box in crop space.
                val tl = (((b.l - cl).toFloat() / cw * dw).toInt()).coerceIn(0, dw - 1)
                val tr = (((b.r - cl).toFloat() / cw * dw).toInt()).coerceIn(0, dw - 1)
                val tt = (((b.t - ct).toFloat() / ch * dh).toInt()).coerceIn(0, dh - 1)
                val tb = (((b.b - ct).toFloat() / ch * dh).toInt()).coerceIn(0, dh - 1)
                // Directional max reach: 1.5x the text dim each side (stops a
                // gap-leak from running to the page margin).
                val maxX = (1.5f * (tr - tl + 1)).toInt().coerceAtLeast(4)
                val maxY = (1.5f * (tb - tt + 1)).toInt().coerceAtLeast(4)
                // A row/col counts as white when 98%+ white (anti-aliased
                // edges and specks must not stop the scan; real ink does).
                fun colWhite(x: Int, y0: Int, y1: Int): Boolean {
                    var n = 0
                    var wn = 0
                    for (y in y0..y1) {
                        n++
                        if (white[y * dw + x]) wn++
                    }
                    return wn * 100 >= n * 98
                }
                fun rowWhite(y: Int, x0: Int, x1: Int): Boolean {
                    var n = 0
                    var wn = 0
                    for (x in x0..x1) {
                        n++
                        if (white[y * dw + x]) wn++
                    }
                    return wn * 100 >= n * 98
                }
                var lx = tl
                var stepsL = 0
                while (lx > 0 && stepsL < maxX && colWhite(lx - 1, tt, tb)) {
                    lx--
                    stepsL++
                }
                var rx = tr
                var stepsR = 0
                while (rx < dw - 1 && stepsR < maxX && colWhite(rx + 1, tt, tb)) {
                    rx++
                    stepsR++
                }
                var ty = tt
                var stepsT = 0
                while (ty > 0 && stepsT < maxY && rowWhite(ty - 1, lx, rx)) {
                    ty--
                    stepsT++
                }
                var by = tb
                var stepsB = 0
                while (by < dh - 1 && stepsB < maxY && rowWhite(by + 1, lx, rx)) {
                    by++
                    stepsB++
                }
                // A side that runs to its max reach without touching ink never
                // found the bubble wall — it leaked (thin outlines on white
                // pages). A leaked room drags the box off-center, so drop it
                // and let the outline (or the centered source box) decide.
                if (stepsL >= maxX || stepsR >= maxX || stepsT >= maxY || stepsB >= maxY) return Room(null, borderDark)
                // Back to full-image pixels, inset slightly so ink stays out.
                val fl = cl + lx.toFloat() / dw * cw + 1f
                val ft = ct + ty.toFloat() / dh * ch + 1f
                val fr = cl + (rx + 1).toFloat() / dw * cw - 1f
                val fb = ct + (by + 1).toFloat() / dh * ch - 1f
                if (fr - fl < 12 || fb - ft < 12) return Room(null, borderDark)
                Room(RectF(fl, ft, fr, fb), false)
            } finally {
                if (!bmp.isRecycled) bmp.recycle()
            }
        } catch (e: Exception) {
            Room(null, false)
        }
    }

    /**
     * White bubble outline around each text box, in full-image pixels (null
     * when nothing sane is found). The bubble interior is the white connected
     * region holding the text: flood-fill it on a small downscaled crop and
     * take its bounds, inset slightly so the overlay stays inside the ink.
     * Rejects regions touching 3+ crop edges (that's page background, not a
     * bubble) and tiny slivers (a gap between letters, not the bubble).
     */
    private data class BubbleHit(val rect: RectF?, val dark: Boolean, val maskPts: List<Float>? = null)

    /**
     * Light or dark bubble outline around each text box, in full-image pixels.
     * Detects white bubbles (R,G,B > 195) AND dark narration/speech boxes
     * (R,G,B < 78), returning [BubbleHit.dark] so overlays match panel polarity.
     */
    private fun detectBubbles(file: File, imgW: Int, imgH: Int, boxes: List<RawBox>): List<BubbleHit> {
        if (boxes.isEmpty()) return emptyList()
        val dec = try {
            BitmapRegionDecoder.newInstance(file.absolutePath, false)
        } catch (e: Exception) {
            null
        } ?: return boxes.map { BubbleHit(null, false) }
        return try {
            val w = if (dec.width > 0) dec.width else imgW
            val h = if (dec.height > 0) dec.height else imgH
            if (w <= 0 || h <= 0) boxes.map { BubbleHit(null, false) }
            else boxes.map { detectOne(dec, w, h, it) }
        } catch (e: Exception) {
            boxes.map { BubbleHit(null, false) }
        } finally {
            try {
                dec.recycle()
            } catch (e: Exception) {
            }
        }
    }

    private fun detectOne(dec: BitmapRegionDecoder, w: Int, h: Int, b: RawBox): BubbleHit {
        return try {
            val bw = (b.r - b.l).coerceAtLeast(1f)
            val bh = (b.b - b.t).coerceAtLeast(1f)
            val ex = bw * 2.0f
            val ey = bh * 2.0f
            val cl = max(0f, b.l - ex).toInt()
            val ct = max(0f, b.t - ey).toInt()
            val cr = min(w.toFloat(), b.r + ex).toInt()
            val cb = min(h.toFloat(), b.b + ey).toInt()
            val cw = cr - cl
            val ch = cb - ct
            if (cw < 16 || ch < 16) return BubbleHit(null, false)
            val scale = min(1f, 160f / max(cw, ch))
            val sw = max(10, (cw * scale).toInt())
            val sh = max(10, (ch * scale).toInt())
            val sample = max(1, min(cw / sw, ch / sh))
            val bmp = dec.decodeRegion(
                Rect(cl, ct, cr, cb),
                BitmapFactory.Options().apply { inSampleSize = sample },
            ) ?: return BubbleHit(null, false)
            try {
                val dw = bmp.width
                val dh = bmp.height
                if (dw < 10 || dh < 10) return BubbleHit(null, false)
                val px = IntArray(dw * dh)
                bmp.getPixels(px, 0, dw, 0, 0, dw, dh)
                val tl = (((b.l - cl).toFloat() / cw * dw).toInt()).coerceIn(0, dw - 1)
                val tr = (((b.r - cl).toFloat() / cw * dw).toInt()).coerceIn(0, dw - 1)
                val tt = (((b.t - ct).toFloat() / ch * dh).toInt()).coerceIn(0, dh - 1)
                val tb = (((b.b - ct).toFloat() / ch * dh).toInt()).coerceIn(0, dh - 1)

                var darkCount = 0
                var lightCount = 0
                var innerTotal = 0
                val padX = max(1, (tr - tl) / 5)
                val padY = max(1, (tb - tt) / 5)
                for (y in max(0, tt - padY)..min(dh - 1, tb + padY)) {
                    for (x in max(0, tl - padX)..min(dw - 1, tr + padX)) {
                        val p = px[y * dw + x]
                        val r = (p shr 16) and 0xff
                        val g = (p shr 8) and 0xff
                        val bl = p and 0xff
                        val lum = (r * 3 + g * 6 + bl) / 10
                        if (lum < 72) darkCount++
                        else if (lum > 188) lightCount++
                        innerTotal++
                    }
                }
                val isDarkBubble = innerTotal > 0 && darkCount > lightCount && darkCount * 10 >= innerTotal * 4

                val mask = BooleanArray(dw * dh)
                if (isDarkBubble) {
                    for (i in px.indices) {
                        val p = px[i]
                        val r = (p shr 16) and 0xff
                        val g = (p shr 8) and 0xff
                        val bl = p and 0xff
                        mask[i] = (r * 3 + g * 6 + bl) / 10 < 82
                    }
                } else {
                    for (i in px.indices) {
                        val p = px[i]
                        mask[i] = ((p shr 16) and 0xff) > 195 &&
                            ((p shr 8) and 0xff) > 195 && (p and 0xff) > 195
                    }
                }
                val seen = BooleanArray(dw * dh)
                val queue = ArrayDeque<Int>()
                for (y in tt..tb) {
                    for (x in tl..tr) {
                        val i = y * dw + x
                        if (mask[i] && !seen[i]) {
                            seen[i] = true
                            queue.add(i)
                        }
                    }
                }
                if (queue.isEmpty()) {
                    val cx = (tl + tr) / 2
                    val cy = (tt + tb) / 2
                    val i = cy * dw + cx
                    if (!mask[i]) return BubbleHit(null, isDarkBubble)
                    seen[i] = true
                    queue.add(i)
                }
                var minX = dw
                var minY = dh
                var maxX = -1
                var maxY = -1
                var count = 0
                var touchL = false
                var touchR = false
                var touchT = false
                var touchB = false
                val boundL = max(0, tl - max(6, ((tr - tl) * 0.90f).toInt()))
                val boundR = min(dw - 1, tr + max(6, ((tr - tl) * 0.90f).toInt()))
                val boundT = max(0, tt - max(6, ((tb - tt) * 0.90f).toInt()))
                val boundB = min(dh - 1, tb + max(6, ((tb - tt) * 0.90f).toInt()))
                while (queue.isNotEmpty()) {
                    val i = queue.removeFirst()
                    val x = i % dw
                    val y = i / dw
                    count++
                    if (x < minX) minX = x
                    if (x > maxX) maxX = x
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y
                    if (x == 0) touchL = true
                    if (x == dw - 1) touchR = true
                    if (y == 0) touchT = true
                    if (y == dh - 1) touchB = true
                    if (x > boundL && mask[i - 1] && !seen[i - 1]) {
                        seen[i - 1] = true
                        queue.add(i - 1)
                    }
                    if (x < boundR && mask[i + 1] && !seen[i + 1]) {
                        seen[i + 1] = true
                        queue.add(i + 1)
                    }
                    if (y > boundT && mask[i - dw] && !seen[i - dw]) {
                        seen[i - dw] = true
                        queue.add(i - dw)
                    }
                    if (y < boundB && mask[i + dw] && !seen[i + dw]) {
                        seen[i + dw] = true
                        queue.add(i + dw)
                    }
                }
                val touches = (if (touchL) 1 else 0) + (if (touchR) 1 else 0) +
                    (if (touchT) 1 else 0) + (if (touchB) 1 else 0)
                if (touches >= 3) return BubbleHit(null, isDarkBubble)
                if (count > dw * dh * 0.85f) return BubbleHit(null, isDarkBubble)
                if (count < dw * dh * 0.02f) return BubbleHit(null, isDarkBubble)
                if (maxX < minX || maxY < minY) return BubbleHit(null, isDarkBubble)
                val fl = cl + minX.toFloat() / dw * cw
                val ft = ct + minY.toFloat() / dh * ch
                val fr = cl + (maxX + 1).toFloat() / dw * cw
                val fb = ct + (maxY + 1).toFloat() / dh * ch
                val ix = max(2f, (fr - fl) * 0.035f)
                val iy = max(2f, (fb - ft) * 0.035f)
                val out = RectF(fl + ix, ft + iy, fr - ix, fb - iy)
                if (out.right - out.left < bw * 0.5f) return BubbleHit(null, isDarkBubble)
                if (out.bottom - out.top < bh * 0.5f) return BubbleHit(null, isDarkBubble)
                if (out.right - out.left > bw * 6f) return BubbleHit(null, isDarkBubble)
                val steps = 16
                val spanW = max(1, maxX - minX + 1).toFloat()
                val spanH = max(1, maxY - minY)
                val pts = ArrayList<Float>(steps * 2)
                for (s in 0 until steps) {
                    val sy = (minY + (s.toFloat() / (steps - 1)) * spanH).toInt().coerceIn(minY, maxY)
                    var sl = -1
                    var sr = -1
                    for (x in minX..maxX) {
                        if (seen[sy * dw + x]) {
                            if (sl < 0) sl = x
                            sr = x
                        }
                    }
                    if (sl >= 0 && sr >= sl) {
                        val lw = (sr - sl).toFloat()
                        val inset = max(0.8f, lw * 0.035f)
                        val lf = ((sl + inset - minX) / spanW).coerceIn(0.02f, 0.48f)
                        val rf = ((sr - inset - minX) / spanW).coerceIn(0.52f, 0.98f)
                        pts.add(lf)
                        pts.add(rf)
                    } else {
                        pts.add(0.15f)
                        pts.add(0.85f)
                    }
                }
                if (out.left > b.l || out.top > b.t || out.right < b.r || out.bottom < b.b) {
                    return BubbleHit(
                        RectF(b.l - bw * 0.08f, b.t - bh * 0.08f, b.r + bw * 0.08f, b.b + bh * 0.08f),
                        isDarkBubble,
                        null,
                    )
                }
                BubbleHit(out, isDarkBubble, pts)
            } finally {
                if (!bmp.isRecycled) bmp.recycle()
            }
        } catch (e: Exception) {
            BubbleHit(null, false)
        }
    }

    /**
     * Stacked lines (horizontal) AND adjacent vertical CJK columns inside one
     * speech bubble merge into a single coherent sentence block while keeping
     * separate side-by-side bubbles distinct.
     */
    private fun groupBubbles(boxes: List<RawBox>): List<RawBox> {
        if (boxes.size < 2) return boxes
        val sorted = boxes.sortedWith(compareBy({ it.t }, { it.l }))
        val horiz = ArrayList<MutableList<RawBox>>()
        for (b in sorted) {
            val g = horiz.lastOrNull()
            if (g != null && sameBubble(g.last(), b)) g.add(b)
            else horiz.add(mutableListOf(b))
        }
        val pass1 = horiz.map { g ->
            if (g.size == 1) g[0]
            else RawBox(
                l = g.minOf { it.l }, t = g.minOf { it.t },
                r = g.maxOf { it.r }, b = g.maxOf { it.b },
                text = g.joinToString(" ") { it.text },
            )
        }
        // Second pass: vertical CJK columns read right-to-left inside the same bubble
        val vertSorted = pass1.sortedWith(compareByDescending<RawBox> { it.r }.thenBy { it.t })
        val vGroups = ArrayList<MutableList<RawBox>>()
        for (b in vertSorted) {
            val match = vGroups.lastOrNull { g -> sameVerticalBubble(g.last(), b) }
            if (match != null) match.add(b) else vGroups.add(mutableListOf(b))
        }
        return vGroups.map { g ->
            if (g.size == 1) g[0]
            else {
                // Vertical manga columns read right-to-left
                val ordered = g.sortedByDescending { (it.l + it.r) / 2f }
                RawBox(
                    l = ordered.minOf { it.l }, t = ordered.minOf { it.t },
                    r = ordered.maxOf { it.r }, b = ordered.maxOf { it.b },
                    text = ordered.joinToString("") { it.text.trim() },
                )
            }
        }
    }

    private fun isVerticalCjk(b: RawBox): Boolean {
        val w = (b.r - b.l).coerceAtLeast(1f)
        val h = (b.b - b.t).coerceAtLeast(1f)
        return h > w * 1.15f && b.text.any {
            it in '\u3040'..'\u30ff' || it in '\u4e00'..'\u9fff' || it in '\u3400'..'\u4dbf'
        }
    }

    private fun sameVerticalBubble(a: RawBox, b: RawBox): Boolean {
        if (!isVerticalCjk(a) || !isVerticalCjk(b)) return false
        val colW = min(a.r - a.l, b.r - b.l).coerceAtLeast(1f)
        val horizGap = min(abs(a.l - b.r), abs(b.l - a.r))
        val overlapsX = b.r >= a.l && b.l <= a.r
        if (!overlapsX && horizGap > colW * 1.45f) return false
        val yInter = min(a.b, b.b) - max(a.t, b.t)
        val yMinH = min(a.b - a.t, b.b - b.t).coerceAtLeast(1f)
        return yInter >= yMinH * 0.35f
    }

    /** True when [b] reads as the next line inside [a]'s bubble. */
    private fun sameBubble(a: RawBox, b: RawBox): Boolean {
        val lineH = min(a.b - a.t, b.b - b.t).coerceAtLeast(1f)
        // A side-by-side bubble starts way above a's bottom; a SEPARATE joint
        // bubble starts below the outline gap. A next line inside the SAME
        // bubble starts right around a's bottom, well aligned with it.
        if (b.t < a.b - lineH * 0.35f) return false
        if (b.t > a.b + lineH * 1.45f) return false
        val inter = min(a.r, b.r) - max(a.l, b.l)
        if (inter <= 0) return false
        val narrow = min(a.r - a.l, b.r - b.l).coerceAtLeast(1f)
        if (inter < narrow * 0.45f) return false
        // Joint bubbles sit side-by-side / diagonally: their centers drift
        // apart even when the x-ranges touch. Lines of one bubble share a center.
        val ca = (a.l + a.r) / 2f
        val cb = (b.l + b.r) / 2f
        return kotlin.math.abs(cb - ca) <= narrow * 0.65f
    }

    /** OCR joins lines with odd spacing — normalize before translating. */
    /**
     * OCR joins lines with odd spacing — normalize before translating. Also
     * repairs lettering stutters ("O-OBVIOUSLY!", "S-S-SO SCARY", OCR-misread
     * "0-0- ..."): the echoed head letter used to ride into the engine and
     * come back as Latin junk ("0-0- साथ..."), so strip it and send the real
     * word instead. Digit heads (0-/1-) are the same stutter with O/I misread
     * by OCR. Legit dashes ("X-MEN", "20-30") never match: a strip needs the
     * same letter repeated, or a 0/1 head in front of a real word.
     */
    private fun cleanOcr(t: String): String {
        var s = t.replace(Regex("\\s+"), " ")
            .replace(Regex("\\s+([,.!?;:%)\\]])"), "$1")
            .replace(Regex("([(\\[])\\s+"), "$1")
            .trim()
        s = s.replace(Regex("""^([A-Za-z])\s*-\s*(?:\1\s*-\s*)+""", RegexOption.IGNORE_CASE), "")
        s = s.replace(Regex("""^([01])\s*-\s*(?:[01]\s*-\s*)+"""), "")
        s = s.replace(Regex("""^([A-Za-z])\s*-\s*(?=\1[A-Za-z])""", RegexOption.IGNORE_CASE), "")
        s = s.replace(Regex("""^[01]\s*-\s*(?=[A-Za-z]{2})"""), "")
        s = s.replace(Regex("""\b[iIlL]5\b"""), "is")
        return s.trim()
    }

    /**
     * Shout-case ("LET GO! LET ME GO!") makes Google echo words back in
     * Latin ("मैं GO वापस..."). When 70%+ of the letters are uppercase,
     * send sentence case instead — same words, far fuller translation.
     */
    private fun normalizeCaps(t: String): String {
        var letters = 0; var upper = 0
        for (ch in t) {
            if (ch.isLetter()) {
                letters++
                if (ch.isUpperCase()) upper++
            }
        }
        if (letters < 3 || upper * 10 < letters * 7) return t
        // Sentence case without regex: capitalize the first letter and any
        // letter following a sentence-ending mark.
        val lower = t.lowercase()
        val sb = StringBuilder(lower.length)
        var capNext = true
        for (ch in lower) {
            sb.append(if (capNext && ch.isLetter()) ch.uppercaseChar() else ch)
            if (ch == '.' || ch == '!' || ch == '?' || ch == '।' || ch == '。') capNext = true
            else if (ch.isLetter()) capNext = false
        }
        return sb.toString()
    }

    /**
     * True when [trans] for a non-Latin target echoes source Latin words (>=3 letters)
     * verbatim from [src] (so genuine English loanwords / game stats like HP, MP, OK
     * or proper names introduced by the translator are preserved).
     */
    private fun hasLeftoverSource(trans: String, src: String, target: MangaTargetLang): Boolean {
        val needLatinFree = when (target) {
            MangaTargetLang.HI, MangaTargetLang.BN, MangaTargetLang.MR,
            MangaTargetLang.TA, MangaTargetLang.TE, MangaTargetLang.GU,
            MangaTargetLang.KN, MangaTargetLang.ML, MangaTargetLang.PA,
            MangaTargetLang.AR, MangaTargetLang.UR, MangaTargetLang.FA,
            MangaTargetLang.RU, MangaTargetLang.UK -> true
            else -> false
        }
        if (!needLatinFree) return false
        val srcWords = Regex("[A-Za-z]{3,}").findAll(src).map { it.value.lowercase() }.toSet()
        if (srcWords.isEmpty()) return false
        return Regex("[A-Za-z]{3,}").findAll(trans).any { it.value.lowercase() in srcWords }
    }

    /** Remove only verbatim-leaked English source words, never stripping genuine target/game acronyms. */
    private fun stripLeakedWords(t: String, src: String): String {
        val srcWords = Regex("[A-Za-z]{3,}").findAll(src).map { it.value.lowercase() }.toSet()
        if (srcWords.isEmpty()) return t
        return t.replace(Regex("[A-Za-z]{3,}")) { m ->
            if (m.value.lowercase() in srcWords) " " else m.value
        }.replace(Regex("\\s+"), " ").trim()
    }

    // ---- Translation & Offline Models ----

    private fun mlCode(code: String): String =
        TranslateLanguage.fromLanguageTag(code) ?: TranslateLanguage.ENGLISH

    fun offlineModelCatalog(): List<Pair<String, String>> = listOf(
        "en" to "English",
        "ja" to "Japanese",
        "ko" to "Korean",
        "zh" to "Chinese",
        "hi" to "Hindi",
        "bn" to "Bengali",
        "ur" to "Urdu",
        "ta" to "Tamil",
        "te" to "Telugu",
        "mr" to "Marathi",
        "gu" to "Gujarati",
        "kn" to "Kannada",
        "id" to "Indonesian",
        "ms" to "Malay",
        "tl" to "Tagalog",
        "vi" to "Vietnamese",
        "th" to "Thai",
        "es" to "Spanish",
        "pt" to "Portuguese",
        "fr" to "French",
        "de" to "German",
        "it" to "Italian",
        "ru" to "Russian",
        "uk" to "Ukrainian",
        "pl" to "Polish",
        "nl" to "Dutch",
        "ar" to "Arabic",
        "fa" to "Persian",
        "tr" to "Turkish",
    )

    suspend fun listOfflineModels(): List<OfflineLangModel> = withContext(Dispatchers.IO) {
        val mgr = RemoteModelManager.getInstance()
        val downloadedTags = try {
            mgr.getDownloadedModels(TranslateRemoteModel::class.java).awaitTask()
                .map { it.language }
                .toSet()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            emptySet()
        }
        offlineModelCatalog().mapNotNull { (code, label) ->
            val tag = TranslateLanguage.fromLanguageTag(code) ?: return@mapNotNull null
            OfflineLangModel(
                code = code,
                label = label,
                mlKitTag = tag,
                downloaded = tag in downloadedTags,
                downloading = tag in downloadingModels,
            )
        }
    }

    suspend fun downloadOfflineModel(code: String): Result<Unit> = withContext(Dispatchers.IO) {
        val tag = TranslateLanguage.fromLanguageTag(code)
            ?: return@withContext Result.failure(IllegalArgumentException("Unsupported offline model: $code"))
        downloadingModels.add(tag)
        _modelRev.value += 1
        try {
            val model = TranslateRemoteModel.Builder(tag).build()
            RemoteModelManager.getInstance()
                .download(model, DownloadConditions.Builder().build())
                .awaitTask()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            downloadingModels.remove(tag)
            _modelRev.value += 1
        }
    }

    suspend fun downloadMangaPack(targetCode: String): Result<Int> = withContext(Dispatchers.IO) {
        val codes = linkedSetOf("en", "ja", "ko", "zh", targetCode)
        var ok = 0
        var lastErr: Throwable? = null
        for (c in codes) {
            val res = downloadOfflineModel(c)
            if (res.isSuccess) ok++ else lastErr = res.exceptionOrNull()
        }
        if (ok > 0) Result.success(ok)
        else Result.failure(lastErr ?: Exception("Model download failed"))
    }

    suspend fun deleteOfflineModel(code: String): Result<Unit> = withContext(Dispatchers.IO) {
        val tag = TranslateLanguage.fromLanguageTag(code)
            ?: return@withContext Result.failure(IllegalArgumentException("Unsupported model: $code"))
        try {
            val model = TranslateRemoteModel.Builder(tag).build()
            RemoteModelManager.getInstance().deleteDownloadedModel(model).awaitTask()
            _modelRev.value += 1
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private val translators = ConcurrentHashMap<String, Translator>()

    private val trSeen = ConcurrentHashMap.newKeySet<String>()
    private fun trNote(sig: String) {
        if (trSeen.add(sig)) Logs.log("Manga", "tl-tr " + sig)
    }

    private val gtxGate = Mutex()
    private var gtxLastAt = 0L

    private suspend fun translateStreaming(
        texts: List<String>,
        st: MangaTranslateSettings,
        onItem: suspend (index: Int, translated: String?) -> Unit,
    ) {
        when (st.engine) {
            MangaTranslateEngine.LOCAL_LLM -> {
                var anyLocal = false
                LocalGgufRuntime.translateStreaming(texts, st.orig, st.target, st.localModelId) { i, tr ->
                    if (!tr.isNullOrBlank()) anyLocal = true
                    onItem(i, tr)
                }
                if (!anyLocal) {
                    translateMlKitStreaming(texts, st, onItem)
                }
            }
            MangaTranslateEngine.MLKIT -> translateMlKitStreaming(texts, st, onItem)
            MangaTranslateEngine.GOOGLE -> {
                val out = translateGoogle(texts, st)
                out.forEachIndexed { i, tr -> onItem(i, tr) }
            }
            MangaTranslateEngine.GEMINI,
            MangaTranslateEngine.OPENAI,
            MangaTranslateEngine.GROK,
            MangaTranslateEngine.CUSTOM,
            MangaTranslateEngine.CLAUDE -> {
                // Stream in 6-bubble batches so the first dialogues appear immediately while the rest run.
                val chunk = 6
                for (start in texts.indices step chunk) {
                    val end = minOf(start + chunk, texts.size)
                    val sub = texts.subList(start, end)
                    val part = translateAll(sub, st)
                    for (j in sub.indices) {
                        onItem(start + j, part.getOrNull(j))
                    }
                }
            }
        }
    }

    private suspend fun translateMlKitStreaming(
        texts: List<String>,
        st: MangaTranslateSettings,
        onItem: suspend (index: Int, translated: String?) -> Unit,
    ) = withContext(Dispatchers.IO) {
        val src = if (st.orig == MangaOrigLang.AUTO) {
            identifyPageLang(texts) ?: run {
                texts.indices.forEach { onItem(it, null) }
                return@withContext
            }
        } else {
            mlCode(st.orig.code)
        }
        val tgt = mlCode(st.target.code)
        if (src == tgt) {
            texts.forEachIndexed { i, s -> onItem(i, s) }
            return@withContext
        }
        val key = "$src|$tgt"
        val client = translators.getOrPut(key) {
            Translation.getClient(
                TranslatorOptions.Builder().setSourceLanguage(src).setTargetLanguage(tgt).build()
            )
        }
        try {
            client.downloadModelIfNeeded(DownloadConditions.Builder().build()).awaitTask()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            trNote("mlkit-download-" + e.javaClass.simpleName)
            texts.indices.forEach { onItem(it, null) }
            return@withContext
        }
        _modelRev.value += 1
        val sem = Semaphore(4)
        coroutineScope {
            texts.mapIndexed { i, t ->
                async {
                    val tr = if (t.isBlank()) null else sem.withPermit {
                        try {
                            client.translate(t).awaitTask()
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            null
                        }
                    }
                    onItem(i, tr)
                }
            }.awaitAll()
        }
    }

    private suspend fun translateAll(texts: List<String>, st: MangaTranslateSettings): List<String?> {
        return when (st.engine) {
            MangaTranslateEngine.LOCAL_LLM -> translateLocalLlm(texts, st)
            MangaTranslateEngine.MLKIT -> translateMlKit(texts, st)
            MangaTranslateEngine.GOOGLE -> translateGoogle(texts, st)
            MangaTranslateEngine.GEMINI -> translateGemini(texts, st)
            MangaTranslateEngine.OPENAI,
            MangaTranslateEngine.GROK,
            MangaTranslateEngine.CUSTOM -> translateOpenAiCompat(texts, st)
            MangaTranslateEngine.CLAUDE -> translateClaude(texts, st)
        }
    }

    private suspend fun translateLocalLlm(texts: List<String>, st: MangaTranslateSettings): List<String?> {
        val localOut = LocalGgufRuntime.translateBatch(texts, st.orig, st.target, st.localModelId)
        if (localOut.any { !it.isNullOrBlank() }) return localOut
        // Graceful fallback to ML Kit if no GGUF model is downloaded yet or 32-bit device
        return translateMlKit(texts, st)
    }

    private suspend fun translateMlKit(texts: List<String>, st: MangaTranslateSettings): List<String?> =
        withContext(Dispatchers.IO) {
            val src = if (st.orig == MangaOrigLang.AUTO) {
                identifyPageLang(texts) ?: return@withContext texts.map { null }
            } else {
                mlCode(st.orig.code)
            }
            val tgt = mlCode(st.target.code)
            if (src == tgt) return@withContext texts.map { it }
            val key = "$src|$tgt"
            val client = translators.getOrPut(key) {
                Translation.getClient(
                    TranslatorOptions.Builder().setSourceLanguage(src).setTargetLanguage(tgt).build()
                )
            }
            try {
                client.downloadModelIfNeeded(
                    DownloadConditions.Builder().build()
                ).awaitTask()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                trNote("mlkit-download-" + e.javaClass.simpleName)
                return@withContext texts.map { null }
            }
            _modelRev.value += 1
            coroutineScope {
                texts.map { t ->
                    async {
                        if (t.isBlank()) null else try {
                            client.translate(t).awaitTask()
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            null
                        }
                    }
                }.awaitAll()
            }
        }

    /** Multi-box language identification across the page's longest speech blocks. */
    private suspend fun identifyPageLang(texts: List<String>): String? {
        val sample = texts
            .filter { it.isNotBlank() }
            .sortedByDescending { it.length }
            .take(5)
            .joinToString(" ")
            .take(800)
        if (sample.isBlank()) return null
        val detected = identify(sample)
        if (detected != null) return detected
        return when (scriptOf(sample)) {
            Script.JA -> mlCode("ja")
            Script.KO -> mlCode("ko")
            Script.ZH -> mlCode("zh")
            Script.HI -> mlCode("hi")
            Script.LATIN -> mlCode("en")
        }
    }

    private val langIdentifier by lazy { LanguageIdentification.getClient() }

    private suspend fun identify(text: String): String? = withContext(Dispatchers.IO) {
        if (text.isBlank()) return@withContext null
        try {
            val tag = langIdentifier.identifyLanguage(text).awaitTask()
            if (tag == "und") null else mlCode(tag.substringBefore('-'))
        } catch (e: Exception) {
            trNote("mlkit-identify-" + e.javaClass.simpleName)
            null
        }
    }

    private suspend fun translateGoogle(texts: List<String>, st: MangaTranslateSettings): List<String?> =
        withContext(Dispatchers.IO) {
            val sl = if (st.orig == MangaOrigLang.AUTO) "auto" else st.orig.code
            // Sentence-case shouty lines before sending (see normalizeCaps):
            // novel paras ride this same path and shout too.
            val send = texts.map { if (it.isBlank()) it else normalizeCaps(it) }
            val nonBlank = send.mapIndexedNotNull { i, t -> if (t.isBlank()) null else i to t }
            if (nonBlank.isEmpty()) return@withContext texts.map { null }
            // One batched call so the lines are translated with each other as
            // context, like speech in the same scene — then mapped back by number.
            // Long batches are split so the GET URL never blows past the limit
            // (the novel reader's 40-para chunks did exactly that: batch 414s,
            // every per-para retry too long as well, so Google "did nothing").
            val numbered = nonBlank.joinToString("\n") { (i, t) -> "${i + 1}. ${t.replace('\n', ' ')}" }
            val mapped = parseNumbered(gtxChunked(numbered, sl, st.target.code), nonBlank.size)
            // Several gtx calls at once (bounded): a page holds dozens of
            // lines and sequential calls were most of the network wait.
            val gtxSem = Semaphore(4)
            if (mapped != null) {
                val result: MutableList<String?> = texts.map { null }.toMutableList()
                for ((i, _) in nonBlank) result[i] = mapped[i]
                // Lines the batch dropped get one call each.
                val missing = nonBlank.filter { (i, _) -> result[i] == null }
                if (missing.isNotEmpty()) {
                    val filled = coroutineScope {
                        missing.map { (i, t) ->
                            async {
                                gtxSem.withPermit { i to gtxChunked(t, sl, st.target.code) }
                            }
                        }.awaitAll()
                    }
                    for ((i, tr) in filled) result[i] = tr
                }
                Logs.log("Manga", "tl-tr google batch boxes=" + texts.size + " mapped=" + mapped.size + " refetch=" + missing.size + " ok=" + result.count { !it.isNullOrBlank() })
                return@withContext result
            }
            // Fallback: one call per line.
            if (texts.none { it.isNotBlank() }) return@withContext texts.map { null }
            val done = coroutineScope {
                texts.mapIndexed { i, t ->
                    async {
                        if (t.isBlank()) i to null
                        else gtxSem.withPermit { i to gtxChunked(send[i], sl, st.target.code) }
                    }
                }.awaitAll()
            }
            val out = texts.map { null as String? }.toMutableList()
            for ((i, tr) in done) out[i] = tr
            Logs.log("Manga", "tl-tr google lines boxes=" + texts.size + " ok=" + out.count { !it.isNullOrBlank() })
            out
        }

    /** "1. ..." numbered reply -> index map. Null when too few lines survived. */
    private fun parseNumbered(reply: String?, count: Int): Map<Int, String>? {
        if (reply.isNullOrBlank()) return null
        val lineRe = Regex("""^\s*(\d+)[.)]\s?(.*)$""")
        val mapped = HashMap<Int, String>()
        for (line in reply.lines()) {
            val m = lineRe.find(line.trimEnd()) ?: continue
            val n = m.groupValues[1].toIntOrNull() ?: continue
            val v = m.groupValues[2].trim()
            if (v.isNotEmpty()) mapped[n - 1] = v
        }
        return if (mapped.size >= count / 2) mapped else null
    }

    /**
     * One gtx call through the app-wide gate (see [gtxGate]): serialized,
     * paced, and retried with backoff on HTTP 429 (3 retries: 1s/4s/9s plus
     * jitter, each attempt re-entering the gate so the backoff sleep never
     * blocks other pages). 429s are burst-throttles as often as dead IPs, so
     * a few spaced retries turn most of them into translations — and when the
     * IP is truly burned the log still names it (tl-tr gtx-http-429).
     */
    private suspend fun gtxOne(text: String, sl: String, tl: String): String? {
        val q = URLEncoder.encode(text, "UTF-8")
        val url = "https://translate.googleapis.com/translate_a/single?client=gtx&sl=" + sl + "&tl=" + tl + "&dt=t&q=" + q
        var attempt = 0
        while (true) {
            var code = -1
            var raw: String? = null
            var broken = false
            try {
                gtxGate.withLock {
                    val wait = 250 - (System.currentTimeMillis() - gtxLastAt)
                    if (wait > 0) delay(wait)
                    com.hikari.app.net.Http.getQuiet(url).use { resp ->
                        code = resp.code
                        raw = try {
                            resp.body?.string()
                        } catch (e: Exception) {
                            trNote("gtx-body-" + e.javaClass.simpleName)
                            broken = true
                            null
                        }
                    }
                    gtxLastAt = System.currentTimeMillis()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                trNote("gtx-err-" + e.javaClass.simpleName)
                return null
            }
            if (broken) return null
            if (code == 429 && attempt < 3) {
                attempt++
                trNote("gtx-retry429")
                delay(1000L * attempt * attempt + (Math.random() * 500).toLong())
                continue
            }
            if (code !in 200..299) {
                trNote("gtx-http-" + code)
                return null
            }
            val body = raw ?: run {
                trNote("gtx-empty-body")
                return null
            }
            try {
                val root = JSONArray(body)
                val segs = root.optJSONArray(0) ?: run {
                    trNote("gtx-no-segs")
                    return null
                }
                val sb = StringBuilder()
                for (i in 0 until segs.length()) {
                    sb.append(segs.optJSONArray(i)?.optString(0).orEmpty())
                }
                return sb.toString().trim().ifEmpty { null }
            } catch (e: Exception) {
                trNote("gtx-parse")
                return null
            }
        }
    }    /**
     * Long text (novel paragraphs, big batches) blows past the GET URL
     * limit and Google answers 414 — the "Google does nothing" bug. Split
     * on sentence boundaries into ~1200-char pieces, translate each, join.
     */
    // suspend: every piece paces through the app-wide gtx gate (see gtxOne).
    private suspend fun gtxChunked(text: String, sl: String, tl: String): String? {
        if (text.length <= 1500) return gtxOne(text, sl, tl)
        val parts = ArrayList<String>()
        val sb = StringBuilder()
        val sentences = text.split(Regex("(?<=[.!?।。…])\\s+"))
        for (s in sentences) {
            if (sb.length + s.length + 1 > 1200 && sb.isNotEmpty()) {
                parts.add(sb.toString())
                sb.clear()
            }
            if (s.length > 1200) {
                if (sb.isNotEmpty()) {
                    parts.add(sb.toString())
                    sb.clear()
                }
                var k = 0
                while (k < s.length) {
                    parts.add(s.substring(k, min(k + 1200, s.length)))
                    k += 1200
                }
            } else {
                if (sb.isNotEmpty()) sb.append(' ')
                sb.append(s)
            }
        }
        if (sb.isNotEmpty()) parts.add(sb.toString())
        if (parts.isEmpty()) return gtxOne(text, sl, tl)
        val out = StringBuilder()
        for (p in parts) {
            val tr = gtxOne(p, sl, tl) ?: return null
            if (out.isNotEmpty()) out.append(' ')
            out.append(tr)
        }
        return out.toString().trim().ifEmpty { null }
    }

    private fun mangaPrompt(
        nonBlank: List<Pair<Int, String>>,
        st: MangaTranslateSettings,
        withVision: Boolean = false,
        boxes: List<RawBox>? = null,
        imgW: Int = 1,
        imgH: Int = 1,
    ): String {
        val origLabel = if (st.orig == MangaOrigLang.AUTO) "its source language" else st.orig.label
        val lines = nonBlank.joinToString("\n") { (i, t) ->
            val hint = t.replace('\n', ' ')
            val b = boxes?.getOrNull(i)
            if (withVision && b != null && imgW > 0 && imgH > 0) {
                val lPct = ((b.l / imgW) * 100).toInt().coerceIn(0, 100)
                val tPct = ((b.t / imgH) * 100).toInt().coerceIn(0, 100)
                val rPct = ((b.r / imgW) * 100).toInt().coerceIn(0, 100)
                val bPct = ((b.b / imgH) * 100).toInt().coerceIn(0, 100)
                "${i + 1}. [box ${lPct}%-${rPct}% x ${tPct}%-${bPct}%] OCR hint: $hint"
            } else {
                "${i + 1}. $hint"
            }
        }
        val visionNote = if (withVision) {
            "You are looking at the actual manga/manhwa page image. For each numbered [box ...] item below, READ the real artwork text inside that box yourself (correcting any garbled OCR hint, vertical text splits, or missing characters) and translate it accurately in context of the scene and speaker! "
        } else ""
        return "${visionNote}Translate these numbered manga/manhwa speech bubbles from $origLabel to ${st.target.label}. " +
            "Write like an elite official manga localizer: natural spoken dialogue matching emotion, tone, honorific nuance, and panel pacing; " +
            "keep character names, skills, and titles consistent and naturally transliterated into ${st.target.label}; " +
            "preserve punctuation (!, ?, ...). " +
            "Reply with ONLY the final translations, one per numbered line \"1. ...\" with nothing else.\n$lines"
    }

    private fun mapAiReply(
        out: String,
        texts: List<String>,
        nonBlank: List<Pair<Int, String>>,
    ): List<String?> {
        val mapped = parseNumbered(out, nonBlank.size) ?: emptyMap()
        val result: MutableList<String?> = texts.map { null }.toMutableList()
        if (mapped.isNotEmpty()) {
            for ((i, _) in nonBlank) result[i] = mapped[i]?.ifEmpty { null }
        } else {
            val lines = out.lines().map { it.trim() }.filter { it.isNotEmpty() }.takeLast(nonBlank.size)
            nonBlank.forEachIndexed { k, (i, _) -> result[i] = lines.getOrNull(k) }
        }
        return result
    }

    private fun postHttpJson(
        url: String,
        body: String,
        headers: Map<String, String> = emptyMap(),
    ): Pair<Int, String?> {
        return try {
            com.hikari.app.net.Http.post(url, body, headers).use { resp ->
                resp.code to resp.body?.string()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            -1 to e.message
        }
    }

    private fun encodePageJpegBase64(file: File): String? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            val sample = max(1, max(bounds.outWidth / 1280, bounds.outHeight / 2048))
            val bmp = BitmapFactory.decodeFile(
                file.absolutePath,
                BitmapFactory.Options().apply { inSampleSize = sample },
            ) ?: return null
            try {
                val baos = ByteArrayOutputStream()
                bmp.compress(Bitmap.CompressFormat.JPEG, 82, baos)
                Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
            } finally {
                if (!bmp.isRecycled) bmp.recycle()
            }
        } catch (e: Exception) {
            null
        }
    }

    private suspend fun translateGemini(
        texts: List<String>,
        st: MangaTranslateSettings,
        imageB64: String? = null,
        boxes: List<RawBox>? = null,
        imgW: Int = 1,
        imgH: Int = 1,
    ): List<String?> = withContext(Dispatchers.IO) {
        val key = st.geminiKey.trim()
        if (key.isEmpty()) {
            trNote("gemini-no-key")
            return@withContext texts.map { null }
        }
        val nonBlank = texts.mapIndexedNotNull { i, t -> if (t.isBlank()) null else i to t }
        if (nonBlank.isEmpty()) return@withContext texts.map { null }
        val promptText = mangaPrompt(nonBlank, st, withVision = imageB64 != null, boxes = boxes, imgW = imgW, imgH = imgH)
        val parts = JSONArray().apply {
            put(JSONObject().put("text", promptText))
            if (imageB64 != null) {
                put(
                    JSONObject().put(
                        "inlineData",
                        JSONObject().put("mimeType", "image/jpeg").put("data", imageB64),
                    )
                )
            }
        }
        val body = JSONObject()
            .put("contents", JSONArray().put(JSONObject().put("parts", parts)))
            .put("generationConfig", JSONObject().put("temperature", 0.25))
            .toString()
        val model = st.activeModel(MangaTranslateEngine.GEMINI)
        val url = "https://generativelanguage.googleapis.com/v1beta/models/${URLEncoder.encode(model, "UTF-8")}:generateContent?key=${URLEncoder.encode(key, "UTF-8")}"
        val (code, raw) = postHttpJson(url, body)
        if (code !in 200..299 || raw.isNullOrBlank()) {
            trNote("gemini-http-$code")
            return@withContext texts.map { null }
        }
        try {
            val out = JSONObject(raw).optJSONArray("candidates")
                ?.optJSONObject(0)
                ?.optJSONObject("content")
                ?.optJSONArray("parts")
                ?.optJSONObject(0)
                ?.optString("text")
                .orEmpty()
            mapAiReply(out, texts, nonBlank)
        } catch (e: Exception) {
            texts.map { null }
        }
    }

    private fun openAiEndpointFor(st: MangaTranslateSettings): String = when (st.engine) {
        MangaTranslateEngine.GROK -> "https://api.x.ai/v1/chat/completions"
        MangaTranslateEngine.CUSTOM -> {
            val base = st.customBaseUrl.trim().trimEnd('/')
            when {
                base.isEmpty() -> "https://api.deepseek.com/v1/chat/completions"
                base.endsWith("/chat/completions") -> base
                else -> "$base/chat/completions"
            }
        }
        else -> "https://api.openai.com/v1/chat/completions"
    }

    private suspend fun translateOpenAiCompat(
        texts: List<String>,
        st: MangaTranslateSettings,
        imageB64: String? = null,
        boxes: List<RawBox>? = null,
        imgW: Int = 1,
        imgH: Int = 1,
    ): List<String?> = withContext(Dispatchers.IO) {
        val key = st.activeKey().trim()
        if (key.isEmpty()) {
            trNote("${st.engine.name.lowercase()}-no-key")
            return@withContext texts.map { null }
        }
        val nonBlank = texts.mapIndexedNotNull { i, t -> if (t.isBlank()) null else i to t }
        if (nonBlank.isEmpty()) return@withContext texts.map { null }
        val promptText = mangaPrompt(nonBlank, st, withVision = imageB64 != null, boxes = boxes, imgW = imgW, imgH = imgH)
        val userContent: Any = if (imageB64 != null) {
            JSONArray()
                .put(JSONObject().put("type", "text").put("text", promptText))
                .put(
                    JSONObject()
                        .put("type", "image_url")
                        .put("image_url", JSONObject().put("url", "data:image/jpeg;base64,$imageB64")),
                )
        } else promptText
        val body = JSONObject()
            .put("model", st.activeModel())
            .put("temperature", 0.25)
            .put(
                "messages",
                JSONArray().put(
                    JSONObject()
                        .put("role", "user")
                        .put("content", userContent),
                ),
            )
            .toString()
        val url = openAiEndpointFor(st)
        val (code, raw) = postHttpJson(url, body, mapOf("Authorization" to "Bearer $key"))
        if (code !in 200..299 || raw.isNullOrBlank()) {
            trNote("${st.engine.name.lowercase()}-http-$code")
            return@withContext texts.map { null }
        }
        try {
            val out = JSONObject(raw)
                .optJSONArray("choices")
                ?.optJSONObject(0)
                ?.optJSONObject("message")
                ?.optString("content")
                .orEmpty()
            mapAiReply(out, texts, nonBlank)
        } catch (e: Exception) {
            texts.map { null }
        }
    }

    private suspend fun translateClaude(
        texts: List<String>,
        st: MangaTranslateSettings,
        imageB64: String? = null,
        boxes: List<RawBox>? = null,
        imgW: Int = 1,
        imgH: Int = 1,
    ): List<String?> = withContext(Dispatchers.IO) {
        val key = st.claudeKey.trim()
        if (key.isEmpty()) {
            trNote("claude-no-key")
            return@withContext texts.map { null }
        }
        val nonBlank = texts.mapIndexedNotNull { i, t -> if (t.isBlank()) null else i to t }
        if (nonBlank.isEmpty()) return@withContext texts.map { null }
        val promptText = mangaPrompt(nonBlank, st, withVision = imageB64 != null, boxes = boxes, imgW = imgW, imgH = imgH)
        val contentArr = JSONArray().apply {
            if (imageB64 != null) {
                put(
                    JSONObject()
                        .put("type", "image")
                        .put(
                            "source",
                            JSONObject()
                                .put("type", "base64")
                                .put("media_type", "image/jpeg")
                                .put("data", imageB64),
                        ),
                )
            }
            put(JSONObject().put("type", "text").put("text", promptText))
        }
        val body = JSONObject()
            .put("model", st.activeModel(MangaTranslateEngine.CLAUDE))
            .put("max_tokens", 2048)
            .put(
                "messages",
                JSONArray().put(
                    JSONObject().put("role", "user").put("content", contentArr),
                ),
            )
            .toString()
        val (code, raw) = postHttpJson(
            "https://api.anthropic.com/v1/messages",
            body,
            mapOf(
                "x-api-key" to key,
                "anthropic-version" to "2023-06-01",
            ),
        )
        if (code !in 200..299 || raw.isNullOrBlank()) {
            trNote("claude-http-$code")
            return@withContext texts.map { null }
        }
        try {
            val arr = JSONObject(raw).optJSONArray("content")
            val out = buildString {
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val item = arr.optJSONObject(i) ?: continue
                        if (item.optString("type") == "text") append(item.optString("text"))
                    }
                }
            }
            mapAiReply(out, texts, nonBlank)
        } catch (e: Exception) {
            texts.map { null }
        }
    }

    private suspend fun translateWithVision(
        file: File,
        imgW: Int,
        imgH: Int,
        boxes: List<RawBox>,
        texts: List<String>,
        st: MangaTranslateSettings,
    ): List<String?>? = withContext(Dispatchers.IO) {
        val b64 = encodePageJpegBase64(file) ?: return@withContext null
        val out = when (st.engine) {
            MangaTranslateEngine.GEMINI -> translateGemini(texts, st, b64, boxes, imgW, imgH)
            MangaTranslateEngine.CLAUDE -> translateClaude(texts, st, b64, boxes, imgW, imgH)
            MangaTranslateEngine.OPENAI,
            MangaTranslateEngine.GROK,
            MangaTranslateEngine.CUSTOM -> translateOpenAiCompat(texts, st, b64, boxes, imgW, imgH)
            else -> return@withContext null
        }
        out.takeIf { it.any { line -> !line.isNullOrBlank() } }
    }

    /** Live diagnostic test for the currently configured AI engine, key, model, and custom URL. */
    suspend fun testApiConnection(st: MangaTranslateSettings): Result<String> = withContext(Dispatchers.IO) {
        if (!st.engine.isAi) return@withContext Result.success("${st.engine.title} ready")
        val key = st.activeKey().trim()
        if (key.isEmpty()) return@withContext Result.failure(Exception("API key is empty"))
        val probe = listOf("こんにちは")
        val res = when (st.engine) {
            MangaTranslateEngine.GEMINI -> {
                val url = "https://generativelanguage.googleapis.com/v1beta/models/${URLEncoder.encode(st.activeModel(), "UTF-8")}:generateContent?key=${URLEncoder.encode(key, "UTF-8")}"
                val body = JSONObject().put("contents", JSONArray().put(JSONObject().put("parts", JSONArray().put(JSONObject().put("text", "Reply with ONLY: OK"))))).toString()
                val (code, raw) = postHttpJson(url, body)
                if (code in 200..299) Result.success("Connected (${st.activeModel()})")
                else Result.failure(Exception(extractApiError(code, raw)))
            }
            MangaTranslateEngine.CLAUDE -> {
                val body = JSONObject()
                    .put("model", st.activeModel())
                    .put("max_tokens", 16)
                    .put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", "Reply with ONLY: OK")))
                    .toString()
                val (code, raw) = postHttpJson(
                    "https://api.anthropic.com/v1/messages",
                    body,
                    mapOf("x-api-key" to key, "anthropic-version" to "2023-06-01"),
                )
                if (code in 200..299) Result.success("Connected (${st.activeModel()})")
                else Result.failure(Exception(extractApiError(code, raw)))
            }
            MangaTranslateEngine.OPENAI,
            MangaTranslateEngine.GROK,
            MangaTranslateEngine.CUSTOM -> {
                val body = JSONObject()
                    .put("model", st.activeModel())
                    .put("max_tokens", 16)
                    .put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", "Reply with ONLY: OK")))
                    .toString()
                val (code, raw) = postHttpJson(openAiEndpointFor(st), body, mapOf("Authorization" to "Bearer $key"))
                if (code in 200..299) Result.success("Connected (${st.activeModel()})")
                else Result.failure(Exception(extractApiError(code, raw)))
            }
            else -> Result.success(probe.first())
        }
        res
    }

    private fun extractApiError(code: Int, raw: String?): String {
        val msg = try {
            val j = JSONObject(raw.orEmpty())
            j.optJSONObject("error")?.optString("message")?.takeIf { it.isNotBlank() }
                ?: j.optString("message").takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            null
        }
        return if (msg != null) "HTTP $code: ${msg.take(120)}"
        else if (code > 0) "HTTP $code error"
        else "Network error: ${raw?.take(100) ?: "unknown"}"
    }

    // ---- Disk cache ----

    private fun readCache(f: File): List<TLBox>? {
        return try {
            if (!f.exists()) return null
            val o = JSONObject(f.readText())
            val arr = o.optJSONArray("blocks") ?: return null
            ArrayList<TLBox>(arr.length()).also { out ->
                for (i in 0 until arr.length()) {
                    val b = arr.optJSONObject(i) ?: continue
                    val tr = b.optString("trans").ifEmpty { continue }
                    val l = b.optDouble("l").toFloat()
                    val t = b.optDouble("t").toFloat()
                    val r = b.optDouble("r").toFloat()
                    val bb = b.optDouble("b").toFloat()
                    val maskArr = b.optJSONArray("mask")
                    val maskPts = if (maskArr != null && maskArr.length() >= 8) {
                        List(maskArr.length()) { k -> maskArr.optDouble(k).toFloat() }
                    } else null
                    out.add(
                        TLBox(
                            l, t, r, bb,
                            b.optString("text"), tr,
                            b.optDouble("bl", l.toDouble()).toFloat(),
                            b.optDouble("bt", t.toDouble()).toFloat(),
                            b.optDouble("br", r.toDouble()).toFloat(),
                            b.optDouble("bb", bb.toDouble()).toFloat(),
                            b.optBoolean("art", false),
                            b.optBoolean("dark", false),
                            maskPts,
                        )
                    )
                }
            }
        } catch (e: Exception) {
            null
        }
    }

    private fun writeCache(f: File, boxes: List<TLBox>) {
        try {
            val arr = JSONArray()
            for (b in boxes) {
                val obj = JSONObject().put("l", b.l).put("t", b.t).put("r", b.r).put("b", b.b)
                    .put("text", b.text).put("trans", b.trans)
                    .put("bl", b.bl).put("bt", b.bt).put("br", b.br).put("bb", b.bb)
                    .put("art", b.art)
                    .put("dark", b.dark)
                if (!b.maskPts.isNullOrEmpty()) {
                    val ma = JSONArray()
                    for (v in b.maskPts) ma.put(v.toDouble())
                    obj.put("mask", ma)
                }
                arr.put(obj)
            }
            f.writeText(JSONObject().put("blocks", arr).toString())
        } catch (e: Exception) {
        }
    }

    private fun prune() {
        try {
            val d = dir ?: return
            val cutoff = System.currentTimeMillis() - 14L * 24 * 60 * 60 * 1000
            d.listFiles()?.forEach { if (it.lastModified() < cutoff) it.delete() }
        } catch (e: Exception) {
        }
    }

    private fun sha1(s: String): String {
        val md = MessageDigest.getInstance("SHA-1")
        return md.digest(s.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
    }
}

/**
 * In-place overlay: white bubble boxes with the translated text, drawn over
 * the page. Positioned by [locator] (full-image px -> this view's px), so it
 * stays glued under zoom and pan; it never touches input.
 */
class TranslationOverlayView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs) {
    private var imgW = 1f
    private var imgH = 1f
    private var boxes: List<TLBox> = emptyList()

    /** Full-image pixel -> this view's pixel. Null when the image isn't laid out yet. */
    var locator: ((Float, Float) -> PointF?)? = null

    private val boxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.WHITE
        alpha = 255
        style = Paint.Style.FILL
    }
    private val darkBoxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF13161E.toInt()
        alpha = 248
        style = Paint.Style.FILL
    }
    private val darkBoxRimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x44FFFFFF
        style = Paint.Style.STROKE
        strokeWidth = 1.5f
    }
    private val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.BLACK
        typeface = android.graphics.Typeface.DEFAULT_BOLD
        // MUST stay LEFT: line centering comes from StaticLayout's own
        // ALIGN_CENTER. A CENTER textAlign here double-shifts every line.
        textAlign = Paint.Align.LEFT
    }
    private val darkTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFF4F6FA.toInt()
        typeface = android.graphics.Typeface.DEFAULT_BOLD
        textAlign = Paint.Align.LEFT
    }

    private val sfxFillPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.WHITE
        typeface = android.graphics.Typeface.DEFAULT_BOLD
        // Same as textPaint: StaticLayout centers, paint must not.
        textAlign = Paint.Align.LEFT
    }

    private val sfxStrokePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.BLACK
        typeface = android.graphics.Typeface.DEFAULT_BOLD
        // Same as textPaint: StaticLayout centers, paint must not.
        textAlign = Paint.Align.LEFT
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
    }

    private data class Fitted(val x: Float, val y: Float, val layout: StaticLayout)

    /** Fill + outline layouts for one art-lettering translation. */
    private data class Stroked(val fill: Fitted, val stroke: Fitted)
    private val fitted = HashMap<Int, Pair<String, Fitted>>()

    private var loopOn = false
    private val loop = object : Runnable {
        override fun run() {
            if (!loopOn || !isAttachedToWindow) return
            invalidate()
            postOnAnimation(this)
        }
    }

    init {
        isClickable = false
        isFocusable = false
    }

    fun setContent(w: Float, h: Float, list: List<TLBox>, loc: (Float, Float) -> PointF?) {
        val sizeChanged = w != imgW || h != imgH || list.size < boxes.size
        imgW = if (w > 0) w else 1f
        imgH = if (h > 0) h else 1f
        boxes = list
        locator = loc
        if (sizeChanged) fitted.clear()
        if (!loopOn && list.isNotEmpty()) {
            loopOn = true
            postOnAnimation(loop)
        }
        invalidate()
    }

    fun clearContent() {
        boxes = emptyList()
        fitted.clear()
        loopOn = false
        removeCallbacks(loop)
        invalidate()
    }

    override fun onDetachedFromWindow() {
        loopOn = false
        removeCallbacks(loop)
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val loc = locator ?: return
        if (imgW <= 0 || imgH <= 0) return
        // A drawing bug must NEVER take the app down (the 0.12.44
        // coerceIn crash): each box draws defensively, so one bad box is
        // skipped and the rest still paint.
        for ((index, b) in boxes.withIndex()) {
            try {
                drawOne(canvas, loc, index, b)
            } catch (e: Exception) {
            }
        }
    }

    private fun drawOne(canvas: Canvas, loc: (Float, Float) -> PointF?, index: Int, b: TLBox) {
            val p1 = try {
                loc(b.l, b.t)
            } catch (e: Exception) {
                null
            } ?: return
            val p2 = try {
                loc(b.r, b.b)
            } catch (e: Exception) {
                null
            } ?: return
            val l = min(p1.x, p2.x); val t = min(p1.y, p2.y)
            val r = max(p1.x, p2.x); val btm = max(p1.y, p2.y)
            val w = r - l; val h = btm - t
            if (w < 8 || h < 8) return
            if (r < 0 || l > width || btm < 0 || t > height) return
            // Hide the source first, then the translation: a white RECT over
            // the source glyphs (proportional pad — no old lettering shows
            // through), then the translation in a softly rounded box that
            // never leaves the source neighbourhood (width fixed, 1.35x
            // height cap, font shrinks to fit).
            // Hide pass: covers every source pixel plus margin.
            // Hide pass: covers every source pixel plus margin (dialogue
            // only - art lettering below skips the cover on purpose).
            // Page bounds in this view's px: nothing (cover or translation) may
            // ever be drawn outside the page itself (the old "text runs off the
            // left edge" bug) - every rect below is clamped into these.
            val pg0 = try { loc(0f, 0f) } catch (e: Exception) { null }
            val pg1 = try { loc(imgW, imgH) } catch (e: Exception) { null }
            val pgL = if (pg0 != null && pg1 != null) max(0f, min(pg0.x, pg1.x)) else 0f
            val pgT = if (pg0 != null && pg1 != null) max(0f, min(pg0.y, pg1.y)) else 0f
            val pgR = if (pg0 != null && pg1 != null) min(width.toFloat(), max(pg0.x, pg1.x)) else width.toFloat()
            val pgB = if (pg0 != null && pg1 != null) min(height.toFloat(), max(pg0.y, pg1.y)) else height.toFloat()
            val curSettings = MangaTranslateRuntime.settings
            val useDark = when (curSettings.letterColor) {
                1 -> false
                2 -> true
                else -> b.dark && curSettings.adaptiveBubble
            }
            val activeBoxPaint = if (useDark) darkBoxPaint else boxPaint
            val activeTextPaint = TextPaint(if (useDark) darkTextPaint else textPaint).apply {
                typeface = when (curSettings.letterFont) {
                    1 -> android.graphics.Typeface.create("casual", android.graphics.Typeface.BOLD)
                    2 -> android.graphics.Typeface.create(android.graphics.Typeface.SANS_SERIF, android.graphics.Typeface.BOLD)
                    3 -> android.graphics.Typeface.create(android.graphics.Typeface.SERIF, android.graphics.Typeface.BOLD)
                    else -> android.graphics.Typeface.DEFAULT_BOLD
                }
            }
            val displayTrans = when (curSettings.letterCase) {
                1 -> b.trans.uppercase()
                2 -> b.trans.lowercase().replaceFirstChar { it.uppercaseChar() }
                else -> b.trans
            }
            val scaleFactor = curSettings.overlayScale.coerceIn(0.75f, 1.45f)

            val pad = max(3f, min(w, h) * 0.04f)
            val el = l - pad; val et = t - pad
            val er = r + pad; val eb = btm + pad
            val srcW = er - el
            val srcH = eb - et
            if (b.art) {
                val st = fitStroked(displayTrans, srcW * 1.25f, srcH * 1.5f, min(srcW * 0.35f, srcH * 0.60f).coerceAtLeast(10f) * scaleFactor)
                    ?: return
                val acx = (el + er) / 2f
                val acy = (et + eb) / 2f
                val akey = "sfx" + (srcW / 6).toInt().toString() + "x" + (srcH / 6).toInt().toString() + "|" + displayTrans.hashCode().toString()
                fitted[index] = akey to st.fill
                canvas.save()
                canvas.translate(acx - st.fill.layout.width / 2f, acy - st.fill.layout.height / 2f)
                st.stroke.layout.draw(canvas)
                st.fill.layout.draw(canvas)
                canvas.restore()
                return
            }
            var roomW = 0f
            var roomH = 0f
            var roomL = 0f
            var roomT = 0f
            var roomR = 0f
            var roomB = 0f
            var hasRoom = false
            if (b.br > b.bl && b.bb > b.bt) {
                try {
                    val q1 = loc(b.bl, b.bt)
                    val q2 = loc(b.br, b.bb)
                    if (q1 != null && q2 != null) {
                        val nl = Math.min(q1.x, q2.x)
                        val nt = Math.min(q1.y, q2.y)
                        val nr = Math.max(q1.x, q2.x)
                        val nb = Math.max(q1.y, q2.y)
                        if (nr - nl >= 12 && nb - nt >= 12 && nr - nl <= srcW * 4f && nb - nt <= srcH * 4f) {
                            roomW = nr - nl
                            roomH = nb - nt
                            roomL = nl
                            roomT = nt
                            roomR = nr
                            roomB = nb
                            hasRoom = true
                        }
                    }
                } catch (e: Exception) {
                }
            }

            // Contour-accurate erasure: paint ONLY the exact eroded interior of the
            // speech bubble so black outlines, spikes, and tails remain crisp!
            val mask = b.maskPts
            var contourPath: Path? = null
            var safeBoxW = if (hasRoom) min(roomW, srcW * 2.0f).coerceAtLeast(16f) else srcW
            var safeBoxH = if (hasRoom) min(roomH, srcH * 2.1f).coerceAtLeast(16f) else srcH
            var cx = if (hasRoom) (roomL + roomR) / 2f else (el + er) / 2f
            var cy = if (hasRoom) (roomT + roomB) / 2f else (et + eb) / 2f
            val spanW = if (hasRoom) (roomR - roomL).coerceAtLeast(1f) else 1f
            val spanH = if (hasRoom) (roomB - roomT).coerceAtLeast(1f) else 1f

            fun contourEdgesAtY(y: Float): Pair<Float, Float>? {
                val m = mask ?: return null
                if (!hasRoom || m.size < 8) return null
                val steps = m.size / 2
                val frac = ((y - roomT) / spanH).coerceIn(0f, 1f) * (steps - 1)
                val s0 = frac.toInt().coerceIn(0, steps - 1)
                val s1 = (s0 + 1).coerceIn(0, steps - 1)
                val tFrac = frac - s0
                val lf = m[s0 * 2] * (1f - tFrac) + m[s1 * 2] * tFrac
                val rf = m[s0 * 2 + 1] * (1f - tFrac) + m[s1 * 2 + 1] * tFrac
                return (roomL + lf * spanW) to (roomL + rf * spanW)
            }

            if (hasRoom && mask != null && mask.size >= 8) {
                val steps = mask.size / 2
                val path = Path()
                var coreSumL = 0f
                var coreSumR = 0f
                var coreMinW = Float.MAX_VALUE
                var coreCount = 0
                val sLo = (steps * 0.20f).toInt().coerceAtLeast(1)
                val sHi = (steps * 0.80f).toInt().coerceAtMost(steps - 2)
                for (s in 0 until steps) {
                    val y = roomT + (s.toFloat() / (steps - 1)) * spanH
                    val lx = roomL + mask[s * 2] * spanW
                    val rx = roomL + mask[s * 2 + 1] * spanW
                    if (s == 0) path.moveTo(lx, y) else path.lineTo(lx, y)
                    if (s in sLo..sHi) {
                        coreSumL += lx
                        coreSumR += rx
                        coreMinW = min(coreMinW, (rx - lx).coerceAtLeast(12f))
                        coreCount++
                    }
                }
                for (s in (steps - 1) downTo 0) {
                    val y = roomT + (s.toFloat() / (steps - 1)) * spanH
                    val rx = roomL + mask[s * 2 + 1] * spanW
                    path.lineTo(rx, y)
                }
                path.close()
                contourPath = path
                if (coreCount > 0) {
                    val avgL = coreSumL / coreCount
                    val avgR = coreSumR / coreCount
                    cx = (avgL + avgR) / 2f
                    val avgW = (avgR - avgL).coerceAtLeast(16f)
                    // Account for both center width and tapered oval ends so top/bottom lines never clip.
                    val blendedW = min(avgW * 0.82f, coreMinW * 0.96f)
                    safeBoxW = blendedW.coerceIn(16f, srcW * 2.0f)
                    safeBoxH = (spanH * 0.74f).coerceIn(16f, srcH * 2.1f)
                }
            }

            // Erase source lettering smoothly without clipping bubble outline spikes
            if (contourPath != null) {
                canvas.save()
                canvas.clipRect(pgL, pgT, pgR, pgB)
                canvas.drawPath(contourPath, activeBoxPaint)
                canvas.restore()
            } else {
                val pillL = max(el, pgL)
                val pillT = max(et, pgT)
                val pillR = min(er, pgR)
                val pillB = min(eb, pgB)
                val pr = min(pillR - pillL, pillB - pillT) * 0.44f
                canvas.drawRoundRect(RectF(pillL, pillT, pillR, pillB), pr, pr, activeBoxPaint)
            }

            var f = fit(displayTrans, safeBoxW, safeBoxH, activeTextPaint, scaleFactor) ?: return
            val needH = f.layout.height + 6f
            if (needH > safeBoxH) {
                safeBoxH = if (hasRoom) min(roomH * 0.82f, srcH * 2.15f).coerceAtLeast(16f) else min(needH, srcH * 1.35f)
                fit(displayTrans, safeBoxW, safeBoxH, activeTextPaint, scaleFactor)?.let { f = it }
            }
            if (f.layout.height > safeBoxH * 0.94f) {
                f = shrinkToFit(displayTrans, safeBoxW, safeBoxH * 0.94f, activeTextPaint) ?: return
            }

            // Contour wall check per rendered line: if any top/bottom line protrudes past the
            // curved bubble wall (or twin-bubble seam), shrink safeBoxW and re-fit cleanly so
            // canvas.clipPath(contourPath) never slices off characters!
            if (contourPath != null) {
                val wallPad = max(4f, min(roomW, roomH) * 0.03f)
                for (attempt in 0 until 4) {
                    val topY = cy - f.layout.height / 2f
                    var maxAllowedW = Float.MAX_VALUE
                    var minLineWallL = Float.NEGATIVE_INFINITY
                    var maxLineWallR = Float.POSITIVE_INFINITY
                    var anyOverflow = false
                    for (ln in 0 until f.layout.lineCount) {
                        val lt = topY + f.layout.getLineTop(ln)
                        val lb = topY + f.layout.getLineBottom(ln)
                        val lm = (lt + lb) * 0.5f
                        val eTop = contourEdgesAtY(lt)
                        val eMid = contourEdgesAtY(lm)
                        val eBot = contourEdgesAtY(lb)
                        val wL = maxOf(eTop?.first ?: roomL, eMid?.first ?: roomL, eBot?.first ?: roomL) + wallPad
                        val wR = minOf(eTop?.second ?: roomR, eMid?.second ?: roomR, eBot?.second ?: roomR) - wallPad
                        if (wL < wR) {
                            minLineWallL = max(minLineWallL, wL)
                            maxLineWallR = min(maxLineWallR, wR)
                            maxAllowedW = min(maxAllowedW, wR - wL)
                            val lineTextW = (f.layout.getLineRight(ln) - f.layout.getLineLeft(ln)).coerceAtLeast(0f)
                            val drawL = cx - lineTextW / 2f
                            val drawR = cx + lineTextW / 2f
                            if (drawL < wL - 0.5f || drawR > wR + 0.5f) {
                                anyOverflow = true
                            }
                        }
                    }
                    if (minLineWallL < maxLineWallR && maxLineWallLCheckValid(minLineWallL, maxLineWallR)) {
                        val textMaxW = (0 until f.layout.lineCount).maxOfOrNull { ln ->
                            f.layout.getLineRight(ln) - f.layout.getLineLeft(ln)
                        } ?: 0f
                        val halfMax = textMaxW / 2f
                        if (minLineWallL + halfMax <= maxLineWallR - halfMax) {
                            cx = cx.coerceIn(minLineWallL + halfMax, maxLineWallR - halfMax)
                        } else {
                            cx = (minLineWallL + maxLineWallR) * 0.5f
                        }
                    }
                    if (!anyOverflow) break
                    val nextW = if (maxAllowedW < Float.MAX_VALUE) {
                        min(safeBoxW * 0.85f, maxAllowedW * 0.94f)
                    } else {
                        safeBoxW * 0.85f
                    }.coerceAtLeast(16f)
                    if (nextW >= safeBoxW - 1f) break
                    safeBoxW = nextW
                    f = fit(displayTrans, safeBoxW, safeBoxH * 0.94f, activeTextPaint, scaleFactor)
                        ?: shrinkToFit(displayTrans, safeBoxW, safeBoxH * 0.94f, activeTextPaint)
                        ?: break
                }
            } else if (hasRoom) {
                val minCx = roomL + safeBoxW / 2f
                val maxCx = roomR - safeBoxW / 2f
                if (minCx <= maxCx) cx = cx.coerceIn(minCx, maxCx) else cx = (roomL + roomR) / 2f
                val minCy = roomT + safeBoxH / 2f
                val maxCy = roomB - safeBoxH / 2f
                if (minCy <= maxCy) cy = cy.coerceIn(minCy, maxCy) else cy = (roomT + roomB) / 2f
            }
            val pageW = pgR - pgL
            val pageH = pgB - pgT
            if (pageW > 8f && pageH > 8f) {
                val hw = min(safeBoxW, pageW) / 2f
                val hh = min(safeBoxH, pageH) / 2f
                val loX = pgL + hw
                val hiX = pgR - hw
                cx = if (loX <= hiX) cx.coerceIn(loX, hiX) else (pgL + pgR) / 2f
                val loY = pgT + hh
                val hiY = pgB - hh
                cy = if (loY <= hiY) cy.coerceIn(loY, hiY) else (pgT + pgB) / 2f
            }
            val key = "${(safeBoxW / 6).toInt()}x${(safeBoxH / 6).toInt()}|${curSettings.letterFont}|${curSettings.letterColor}|${displayTrans.hashCode()}"
            fitted[index] = key to f
            canvas.save()
            if (contourPath != null) {
                canvas.clipPath(contourPath)
            } else {
                val rad = min(safeBoxW, safeBoxH) * 0.38f
                val cover = RectF(cx - safeBoxW / 2f, cy - safeBoxH / 2f, cx + safeBoxW / 2f, cy + safeBoxH / 2f)
                canvas.drawRoundRect(cover, rad, rad, activeBoxPaint)
                if (useDark) canvas.drawRoundRect(cover, rad, rad, darkBoxRimPaint)
                canvas.clipPath(Path().apply { addRoundRect(cover, rad, rad, Path.Direction.CW) })
            }
            canvas.translate(cx - f.layout.width / 2f, cy - f.layout.height / 2f)
            f.layout.draw(canvas)
            canvas.restore()
        }

    private fun maxLineWallLCheckValid(l: Float, r: Float): Boolean =
        l.isFinite() && r.isFinite() && l < r

    /** True when most of the text is Devanagari (Hindi): taller glyph metrics. */
    private fun isDevanagari(t: String): Boolean {
        var dev = 0
        var total = 0
        for (ch in t) {
            if (ch.isWhitespace()) continue
            total++
            if (ch in '\u0900'..'\u097F') dev++
        }
        return total > 0 && dev * 2 >= total
    }

    /**
     * Grow-to-fill centered layout for one bubble: start big, shrink until it
     * fits — but short labels ("THIS IS.."-class, one or two Hindi words) keep
     * a high floor so they render BIG like the original lettering instead of a
     * tiny speck, and the final pass always returns a layout (the caller grows
     * the oval cover when even the floor overflows) instead of dropping the box.
     */
    private fun fit(
        text: String,
        w: Float,
        h: Float,
        basePaint: TextPaint = textPaint,
        scale: Float = 1.0f,
    ): Fitted? {
        if (text.isBlank() || w <= 14 || h <= 14) return null
        val dev = isDevanagari(text)
        val short = text.length <= 26
        val floor = when {
            short -> max(11f, min(w, h) * 0.16f).coerceAtMost(26f)
            dev -> 10.5f
            else -> 10f
        }
        val startRaw = min(h * 0.55f, w * 0.30f) * scale
        var size = (if (dev) startRaw * 0.80f else startRaw).coerceIn(floor, 140f)
        val availW = (w * if (dev) 0.86f else 0.94f).coerceAtLeast(8f)
        val availH = (h * if (dev) 0.88f else 0.92f).coerceAtLeast(8f)
        val paint = TextPaint(basePaint)
        var last: StaticLayout? = null
        while (true) {
            paint.textSize = size
            val builder = StaticLayout.Builder.obtain(text, 0, text.length, paint, availW.toInt())
                .setAlignment(android.text.Layout.Alignment.ALIGN_CENTER)
                .setIncludePad(false)
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
                builder.setBreakStrategy(android.text.Layout.BREAK_STRATEGY_HIGH_QUALITY)
                builder.setHyphenationFrequency(android.text.Layout.HYPHENATION_FREQUENCY_NONE)
            }
            val layout = builder.build()
            last = layout
            if (layout.height <= availH) {
                return Fitted(-layout.width / 2f, 0f, layout)
            }
            if (size <= floor + 0.5f) break
            size = max(floor, size * 0.90f)
        }
        // The floor itself overflows (Hindi runs long): shrink on down to a
        // 6px hard floor so the words stay INSIDE the bubble. The cover never
        // grows past the room (see drawOne) and the draw is clipped to it, so
        // shrinking — not spilling — is the only way out.
        var small: StaticLayout? = last
        var tiny = floor
        while (small != null && small.height > availH && tiny > 6.5f) {
            tiny = max(6f, tiny - 1f)
            small = buildCentered(text, tiny, availW, basePaint)
            if (small.height <= availH) {
                return Fitted(-small.width / 2f, 0f, small)
            }
        }
        last = small
        // Even 6px overflows: hand back the smallest layout — drawOne clips it
        // to the cover, so nothing spills down the page.
        return last?.let { Fitted(-it.width / 2f, 0f, it) }
    }

    /** One centered layout at [size]px: the shared builder for the hard-floor
     *  shrink pass (see [fit]). Fresh paint per layout — StaticLayout draws
     *  with its paint live, so a shared paint resized for the next box would
     *  corrupt this one. */
    private fun buildCentered(text: String, size: Float, availW: Float, basePaint: TextPaint = textPaint): StaticLayout {
        val paint = TextPaint(basePaint)
        paint.textSize = size
        val builder = StaticLayout.Builder.obtain(text, 0, text.length, paint, availW.toInt())
            .setAlignment(android.text.Layout.Alignment.ALIGN_CENTER)
            .setIncludePad(false)
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
            builder.setBreakStrategy(android.text.Layout.BREAK_STRATEGY_HIGH_QUALITY)
            builder.setHyphenationFrequency(android.text.Layout.HYPHENATION_FREQUENCY_NONE)
        }
        return builder.build()
    }

    /**
     * Art-lettering fit (SFX on the art): white fill + black outline,
     * sized to the original glyphs. Starts at the source height and only
     * shrinks (down to 8px) - never a white box, never a spill.
     */
    private fun fitStroked(text: String, w: Float, h: Float, startSize: Float): Stroked? {
        if (text.isBlank() || w < 16 || h < 16) return null
        var size = startSize.coerceIn(8f, 160f)
        val availW = (w * 0.96f).coerceAtLeast(8f)
        val availH = h.coerceAtLeast(8f)
        val fill = TextPaint(sfxFillPaint)
        val stroke = TextPaint(sfxStrokePaint)
        var lastFill: StaticLayout? = null
        var lastStroke: StaticLayout? = null
        while (true) {
            fill.textSize = size
            stroke.textSize = size
            stroke.strokeWidth = Math.max(1.5f, size * 0.14f)
            val fb = StaticLayout.Builder.obtain(text, 0, text.length, fill, availW.toInt())
                .setAlignment(android.text.Layout.Alignment.ALIGN_CENTER)
                .setIncludePad(false)
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
                fb.setBreakStrategy(android.text.Layout.BREAK_STRATEGY_HIGH_QUALITY)
                fb.setHyphenationFrequency(android.text.Layout.HYPHENATION_FREQUENCY_NONE)
            }
            val fl = fb.build()
            val sb = StaticLayout.Builder.obtain(text, 0, text.length, stroke, availW.toInt())
                .setAlignment(android.text.Layout.Alignment.ALIGN_CENTER)
                .setIncludePad(false)
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
                sb.setBreakStrategy(android.text.Layout.BREAK_STRATEGY_HIGH_QUALITY)
                sb.setHyphenationFrequency(android.text.Layout.HYPHENATION_FREQUENCY_NONE)
            }
            val sl = sb.build()
            lastFill = fl
            lastStroke = sl
            if (fl.height <= availH) {
                return Stroked(Fitted(-fl.width / 2f, 0f, fl), Fitted(-sl.width / 2f, 0f, sl))
            }
            if (size <= 8.5f) break
            size = Math.max(8f, size - 1f)
        }
        return if (lastFill != null && lastStroke != null) {
            Stroked(Fitted(-lastFill.width / 2f, 0f, lastFill), Fitted(-lastStroke.width / 2f, 0f, lastStroke))
        } else null
    }

    /**
     * Last-resort shrink below the readable floor (down to 6px): guarantees
     * the words fit a capped box vertically so nothing spills up/down. Only
     * reached when even the floor layout stands taller than the 1.35x cap.
     */
    private fun shrinkToFit(text: String, w: Float, h: Float, basePaint: TextPaint = textPaint): Fitted? {
        if (text.isBlank() || w < 16 || h < 16) return null
        var size = 11f
        val availW = (w * 0.94f).coerceAtLeast(8f)
        val availH = h.coerceAtLeast(8f)
        val paint = TextPaint(basePaint)
        var last: StaticLayout? = null
        while (true) {
            paint.textSize = size
            val builder = StaticLayout.Builder.obtain(text, 0, text.length, paint, availW.toInt())
                .setAlignment(android.text.Layout.Alignment.ALIGN_CENTER)
                .setIncludePad(false)
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
                builder.setBreakStrategy(android.text.Layout.BREAK_STRATEGY_HIGH_QUALITY)
                builder.setHyphenationFrequency(android.text.Layout.HYPHENATION_FREQUENCY_NONE)
            }
            val layout = builder.build()
            last = layout
            if (layout.height <= availH) {
                return Fitted(-layout.width / 2f, 0f, layout)
            }
            if (size <= 6.5f) break
            size = max(6f, size - 1f)
        }
        return last?.let { Fitted(-it.width / 2f, 0f, it) }
    }

    /**
     * Shrink-to-fit INSIDE a known bubble outline: start big, shrink until
     * the words fit — down to an 8px floor, never past the outline. Long
     * translations get smaller words that stay inside the bubble instead of
     * an oval bursting through the edge onto the art.
     */
    private fun fitBubble(text: String, w: Float, h: Float): Fitted? {
        if (text.isBlank() || w < 16 || h < 16) return null
        var size = min(h * 0.52f, w * 0.30f).coerceIn(8f, 140f)
        val availW = (w * 0.96f).coerceAtLeast(8f)
        val availH = (h * 0.94f).coerceAtLeast(8f)
        // Fresh paint per layout: StaticLayout draws with its paint live, so a
        // shared paint resized for the next box would corrupt this one.
        val paint = TextPaint(textPaint)
        var last: StaticLayout? = null
        while (true) {
            paint.textSize = size
            val builder = StaticLayout.Builder.obtain(text, 0, text.length, paint, availW.toInt())
                .setAlignment(android.text.Layout.Alignment.ALIGN_CENTER)
                .setIncludePad(false)
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
                builder.setBreakStrategy(android.text.Layout.BREAK_STRATEGY_HIGH_QUALITY)
                builder.setHyphenationFrequency(android.text.Layout.HYPHENATION_FREQUENCY_NONE)
            }
            val layout = builder.build()
            last = layout
            if (layout.height <= availH) {
                return Fitted(-layout.width / 2f, 0f, layout)
            }
            if (size <= 8.5f) break
            size = max(8f, size * 0.90f)
        }
        // Even 8px overflows (extreme): hand it back anyway — clamped oval,
        // centered, still inside the outline.
        return last?.let { Fitted(-it.width / 2f, 0f, it) }
    }
}
