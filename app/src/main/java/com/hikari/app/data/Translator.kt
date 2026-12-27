package com.hikari.app.data

import com.google.android.gms.tasks.Task
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.TranslateRemoteModel
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.Translator as MlKitTranslator
import com.google.mlkit.nl.translate.TranslatorOptions
import com.hikari.app.HikariApp
import com.hikari.app.net.Http
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

enum class TranslateMode(val key: String, val label: String, val subtitle: String) {
    ML_AND_GOOGLE("ml_google", "ML Kit + Google", "Offline ML Kit first (if downloaded), fast batched Google fallback"),
    ML_ONLY("ml_only", "ML Kit only", "Offline only — never sends text to Google; requires downloaded pack"),
    GOOGLE_ONLY("google_only", "Google only", "Batched Google HTTP only — 0 MB ML Kit native RAM");

    companion object {
        fun fromKey(key: String?): TranslateMode =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: ML_AND_GOOGLE
    }
}

data class ExtensionTranslateRule(
    val sourceLang: String = "auto",
    val targetLang: String = "",
)

data class OfflineLangModelInfo(
    val code: String,
    val label: String,
    val mlKitTag: String,
    val downloaded: Boolean,
    val downloading: Boolean,
)

object Translator {

    private val lock = Any()
    private val cache = LinkedHashMap<String, String>()
    private val done = HashSet<String>()
    private val enabled = HashSet<String>()
    private val rules = HashMap<String, ExtensionTranslateRule>()
    private val inFlightKeys = ConcurrentHashMap.newKeySet<String>()
    private val bgScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile private var initialized = false
    @Volatile private var lastPersist = 0L
    @Volatile private var storeRef: AppStore? = null

    private const val MAX_CACHE = 3000
    private const val MAX_PERSIST = 2000
    private const val ML_IDLE_CLOSE_MS = 30_000L
    private const val BATCH_MAX_ITEMS = 30
    private const val BATCH_MAX_CHARS = 1500

    // Reactive state observed by Home, Catalog, Search, Detail, and Studio Hub.
    private val _version = MutableStateFlow(0L)
    val version: StateFlow<Long> = _version.asStateFlow()

    private val _modeFlow = MutableStateFlow(TranslateMode.ML_AND_GOOGLE)
    val modeFlow: StateFlow<TranslateMode> = _modeFlow.asStateFlow()

    private val _defaultTargetFlow = MutableStateFlow("en")
    val defaultTargetFlow: StateFlow<String> = _defaultTargetFlow.asStateFlow()

    private val _enabledIdsFlow = MutableStateFlow<Set<String>>(emptySet())
    val enabledIdsFlow: StateFlow<Set<String>> = _enabledIdsFlow.asStateFlow()

    private val _rulesFlow = MutableStateFlow<Map<String, ExtensionTranslateRule>>(emptyMap())
    val rulesFlow: StateFlow<Map<String, ExtensionTranslateRule>> = _rulesFlow.asStateFlow()

    private val _modelRev = MutableStateFlow(0)
    val modelRev: StateFlow<Int> = _modelRev.asStateFlow()

    // Strict single-client ML Kit lifecycle (auto-closed after 30s idle & onTrimMemory).
    private val mlMutex = Mutex()
    @Volatile private var activeMlClient: MlKitTranslator? = null
    @Volatile private var activeMlKey: String? = null
    @Volatile private var idleCloseJob: Job? = null
    @Volatile private var downloadedTagsCache: Set<String> = emptySet()
    @Volatile private var downloadedTagsAt = 0L
    private val downloadingTags = ConcurrentHashMap.newKeySet<String>()

    private val LETTERS = Regex(
        "[" +
            "A-Za-z" +
            "\\u00C0-\\u024F" +
            "\\u0370-\\u03FF\\u0400-\\u04FF" +
            "\\u0530-\\u058F\\u0590-\\u05FF\\u0700-\\u074F" +
            "\\u0600-\\u06FF\\u0750-\\u077F" +
            "\\u0900-\\u097F\\u0980-\\u09FF\\u0A00-\\u0A7F" +
            "\\u0A80-\\u0AFF\\u0B00-\\u0B7F\\u0B80-\\u0BFF" +
            "\\u0C00-\\u0C7F\\u0C80-\\u0CFF\\u0D00-\\u0D7F" +
            "\\u0D80-\\u0DFF\\u0E00-\\u0E7F\\u0E80-\\u0EFF" +
            "\\u0F00-\\u0FFF\\u1000-\\u109F\\u10A0-\\u10FF" +
            "\\u1100-\\u11FF\\u1200-\\u137F\\u1780-\\u17FF" +
            "\\u3040-\\u30FF\\u3400-\\u9FFF\\uAC00-\\uD7AF\\uF900-\\uFAFF" +
            "\\uFB50-\\uFDFF\\uFE70-\\uFEFF" +
            "]",
    )
    private val PUNCT_ONLY =
        Regex("""^[\d\s.,!?%$#@&*()/\-+='"<>\[\]{}|\\:;_~^`\u00A0]+$""")
    private val ASCII = Regex("""^[\x00-\x7F]+$""")
    private val ASCII_ONLY = Regex("""^[\x20-\x7E]+$""")
    private val EN_STOP = Regex(
        """^(the|and|of|to|in|is|are|was|were|for|with|on|at|by|this|that|these|those|you|your|we|our|they|their|them|it|its|a|an|or|but|as|from|not|be|have|has|had|i|me|my|do|does|did|what|which|who|when|where|why|there|here|can|will|would|should|could|then|than|so|if|up|out|about|just|more|most|all|any|some|also|only|into|over|under|no|yes)$""",
        RegexOption.IGNORE_CASE,
    )

    // Zero-RAM Unicode script detectors for ML Kit source resolution.
    private val HIRAGANA_KATAKANA = Regex("[\\u3040-\\u30FF]")
    private val HANGUL = Regex("[\\uAC00-\\uD7AF\\u1100-\\u11FF]")
    private val CJK = Regex("[\\u3400-\\u9FFF\\uF900-\\uFAFF]")
    private val CYRILLIC = Regex("[\\u0400-\\u04FF]")
    private val ARABIC = Regex("[\\u0600-\\u06FF\\u0750-\\u077F\\uFB50-\\uFDFF\\uFE70-\\uFEFF]")
    private val DEVANAGARI = Regex("[\\u0900-\\u097F]")
    private val BENGALI = Regex("[\\u0980-\\u09FF]")
    private val THAI = Regex("[\\u0E00-\\u0E7F]")
    private val GREEK = Regex("[\\u0370-\\u03FF]")
    private val HEBREW = Regex("[\\u0590-\\u05FF]")

    val LANGUAGES: List<Pair<String, String>> = listOf(
        "en" to "English",
        "zh-CN" to "Chinese (Simplified)",
        "zh-TW" to "Chinese (Traditional)",
        "ja" to "Japanese",
        "ko" to "Korean",
        "es" to "Spanish",
        "fr" to "French",
        "de" to "German",
        "it" to "Italian",
        "pt" to "Portuguese",
        "ru" to "Russian",
        "ar" to "Arabic",
        "hi" to "Hindi",
        "bn" to "Bengali",
        "id" to "Indonesian",
        "th" to "Thai",
        "vi" to "Vietnamese",
        "tr" to "Turkish",
        "pl" to "Polish",
        "nl" to "Dutch",
        "uk" to "Ukrainian",
        "fa" to "Persian",
        "ms" to "Malay",
        "tl" to "Filipino",
    )

    val SOURCE_LANGUAGE_OPTIONS: List<Pair<String, String>> =
        listOf("auto" to "Auto-detect") + LANGUAGES

    private val OFFLINE_CATALOG: List<Pair<String, String>> = listOf(
        "en" to "English",
        "zh" to "Chinese",
        "ja" to "Japanese",
        "ko" to "Korean",
        "hi" to "Hindi",
        "es" to "Spanish",
        "fr" to "French",
        "de" to "German",
        "pt" to "Portuguese",
        "ru" to "Russian",
        "ar" to "Arabic",
        "id" to "Indonesian",
        "th" to "Thai",
        "vi" to "Vietnamese",
        "tr" to "Turkish",
        "it" to "Italian",
        "bn" to "Bengali",
        "uk" to "Ukrainian",
        "fa" to "Persian",
        "nl" to "Dutch",
        "pl" to "Polish",
    )

    /** Strict guard: extension translator must NEVER affect Manga/Novel sections. */
    fun isMangaProvider(providerId: String?): Boolean {
        val pid = providerId?.trim()?.lowercase().orEmpty()
        if (pid.isEmpty()) return false
        if (pid.startsWith("manga|") ||
            pid.startsWith("sora-manga|") ||
            pid.startsWith("kotatsu|") ||
            pid.startsWith("lnreader|") ||
            pid.startsWith("anymex_manga|") ||
            pid.startsWith("uni|manga|")
        ) return true
        val cfg = runCatching { HikariApp.instance.providers.byId(providerId)?.config }.getOrNull()
        val type = cfg?.type
        if (cfg != null && com.hikari.app.providers.seanime.SeanimeProvider.isMangaExtension(cfg)) return true
        return type == ProviderType.MANGA ||
            type == ProviderType.ANYMEX_MANGA ||
            type == ProviderType.KOTATSU ||
            type == ProviderType.LNREADER
    }

    /** Loads persisted config + rules + translation cache. Call once at app start. */
    suspend fun init(store: AppStore) {
        storeRef = store
        val pairs = runCatching { store.translateCache() }.getOrDefault(emptyList())
        val enabledSet = runCatching { store.translateProviders() }.getOrDefault(emptySet())
            .filterNot { isMangaProvider(it) }.toSet()
        val mode = TranslateMode.fromKey(runCatching { store.translateMode() }.getOrDefault("ml_google"))
        val defTarget = runCatching { store.translateDefaultTarget() }.getOrDefault("en").ifBlank { "en" }
        val rulesMap = parseRulesJson(runCatching { store.translateRulesJson() }.getOrDefault("{}"))
        synchronized(lock) {
            cache.clear()
            for ((k, v) in pairs.takeLast(MAX_CACHE)) cache[k] = v
            enabled.clear()
            enabled += enabledSet
            rules.clear()
            rules.putAll(rulesMap.filterKeys { !isMangaProvider(it) })
            initialized = true
        }
        _modeFlow.value = mode
        _defaultTargetFlow.value = defTarget
        _enabledIdsFlow.value = enabledSet
        _rulesFlow.value = HashMap(rulesMap.filterKeys { !isMangaProvider(it) })
        bumpVersion()
        bgScope.launch { runCatching { refreshDownloadedTags(force = true) } }
    }

    fun currentMode(): TranslateMode = _modeFlow.value
    fun defaultTargetLang(): String = _defaultTargetFlow.value.ifBlank { "en" }

    fun enabledIds(): Set<String> {
        synchronized(lock) {
            if (initialized) return enabled.toSet()
            return emptySet()
        }
    }

    fun isOn(providerId: String): Boolean {
        if (isMangaProvider(providerId)) return false
        return providerId in enabledIds()
    }

    fun ruleFor(providerId: String): ExtensionTranslateRule {
        val r = synchronized(lock) { rules[providerId] }
        return if (r != null) r else ExtensionTranslateRule("auto", "")
    }

    fun effectiveTargetFor(providerId: String): String {
        val custom = ruleFor(providerId).targetLang.trim()
        return custom.ifBlank { defaultTargetLang() }
    }

    fun effectiveSourceFor(providerId: String): String {
        val src = ruleFor(providerId).sourceLang.trim()
        return src.ifBlank { "auto" }
    }

    fun langLabel(code: String): String =
        if (code.equals("auto", true) || code.isBlank()) "Auto-detect"
        else LANGUAGES.firstOrNull { it.first.equals(code, true) }?.second
            ?: OFFLINE_CATALOG.firstOrNull { it.first.equals(code, true) }?.second
            ?: code

    suspend fun setMode(mode: TranslateMode) {
        _modeFlow.value = mode
        if (mode == TranslateMode.GOOGLE_ONLY) closeMlKit()
        storeRef?.let { runCatching { it.setTranslateMode(mode.key) } }
        bumpVersion()
    }

    suspend fun setDefaultTargetLang(lang: String) {
        val clean = lang.trim().ifBlank { "en" }
        _defaultTargetFlow.value = clean
        synchronized(lock) { done.clear() }
        storeRef?.let { runCatching { it.setTranslateDefaultTarget(clean) } }
        bumpVersion()
    }

    /** Turns per-extension translation on/off and persists the choice. */
    suspend fun enable(providerId: String, on: Boolean) {
        if (isMangaProvider(providerId)) return
        storeRef?.let { runCatching { it.setTranslateProvider(providerId, on) } }
        val snap: Set<String>
        synchronized(lock) {
            if (on) enabled.add(providerId) else enabled.remove(providerId)
            snap = enabled.toSet()
        }
        _enabledIdsFlow.value = snap
        bumpVersion()
    }

    /** Saves a per-extension source/target rule (empty targetLang = follow defaultTargetLang). */
    suspend fun setRule(providerId: String, sourceLang: String, targetLang: String, enabledOn: Boolean = true) {
        if (isMangaProvider(providerId)) return
        val clean = ExtensionTranslateRule(
            sourceLang = sourceLang.trim().ifBlank { "auto" },
            targetLang = targetLang.trim(),
        )
        val rulesJson: String
        val enabledSnap: Set<String>
        val rulesSnap: Map<String, ExtensionTranslateRule>
        synchronized(lock) {
            rules[providerId] = clean
            if (enabledOn) enabled.add(providerId) else enabled.remove(providerId)
            done.clear()
            rulesSnap = HashMap(rules)
            enabledSnap = enabled.toSet()
            rulesJson = encodeRulesJson(rulesSnap)
        }
        storeRef?.let { st ->
            runCatching { st.setTranslateRulesJson(rulesJson) }
            runCatching { st.setTranslateProvider(providerId, enabledOn) }
        }
        _rulesFlow.value = rulesSnap
        _enabledIdsFlow.value = enabledSnap
        bumpVersion()
    }

    suspend fun removeRule(providerId: String) {
        val rulesJson: String
        val enabledSnap: Set<String>
        val rulesSnap: Map<String, ExtensionTranslateRule>
        synchronized(lock) {
            rules.remove(providerId)
            enabled.remove(providerId)
            rulesSnap = HashMap(rules)
            enabledSnap = enabled.toSet()
            rulesJson = encodeRulesJson(rulesSnap)
        }
        storeRef?.let { st ->
            runCatching { st.setTranslateRulesJson(rulesJson) }
            runCatching { st.setTranslateProvider(providerId, false) }
        }
        _rulesFlow.value = rulesSnap
        _enabledIdsFlow.value = enabledSnap
        bumpVersion()
    }

    private fun cacheKey(targetLang: String, sourceLang: String, text: String): String {
        val tl = targetLang.trim().lowercase().ifBlank { "en" }
        val sl = sourceLang.trim().lowercase().ifBlank { "auto" }
        return if (tl == "en" && sl == "auto") text else "$sl>$tl|$text"
    }

    private fun lookupCache(targetLang: String, sourceLang: String, text: String): String? {
        synchronized(lock) {
            cache[cacheKey(targetLang, sourceLang, text)]?.let { return it }
            if (targetLang.equals("en", true)) cache[text]?.let { return it }
            return null
        }
    }

    private fun storeCache(targetLang: String, sourceLang: String, text: String, translated: String) {
        val k = cacheKey(targetLang, sourceLang, text)
        synchronized(lock) {
            cache[k] = translated
            while (cache.size > MAX_CACHE) {
                val it = cache.entries.iterator()
                it.next()
                it.remove()
            }
        }
    }

    /** True when [text] should be sent to the translator. */
    fun shouldTranslate(text: String, targetLang: String = "en", sourceLang: String = "auto"): Boolean {
        if (text.isBlank()) return false
        val t = text.trim()
        if (t.length < 2) return false
        if (!LETTERS.containsMatchIn(t)) return false
        if (PUNCT_ONLY.matches(t)) return false
        val k = cacheKey(targetLang, sourceLang, t)
        synchronized(lock) {
            if (cache.containsKey(k)) return true
            if (targetLang.equals("en", true) && cache.containsKey(t)) return true
            if (done.contains(k)) return false
        }
        if (targetLang.equals("en", true) && sourceLang.equals("auto", true) && ASCII.matches(t) && looksEnglish(t)) {
            synchronized(lock) { done.add(k) }
            return false
        }
        return true
    }

    /** Synchronous frame-0 overlay for UI screens — returns cached translation or raw text. */
    fun cachedOrRaw(providerId: String?, text: String): String {
        if (providerId.isNullOrBlank() || text.isBlank() || !isOn(providerId)) return text
        val tl = effectiveTargetFor(providerId)
        val sl = effectiveSourceFor(providerId)
        return lookupCache(tl, sl, text) ?: text
    }

    /** Schedules an async deduplicated batch translation for [providerId]'s visible texts.
     *  When results arrive, [version] increments so open Compose screens repaint instantly. */
    fun ensureTranslated(providerId: String?, texts: List<String>) {
        if (providerId.isNullOrBlank() || texts.isEmpty() || !isOn(providerId)) return
        val tl = effectiveTargetFor(providerId)
        val sl = effectiveSourceFor(providerId)
        val pending = ArrayList<String>()
        val seen = HashSet<String>()
        for (raw in texts) {
            val t = raw.trim()
            if (t.length < 2 || !seen.add(t)) continue
            if (!shouldTranslate(t, tl, sl)) continue
            if (lookupCache(tl, sl, t) != null) continue
            val key = cacheKey(tl, sl, t)
            if (inFlightKeys.add(key)) pending.add(t)
        }
        if (pending.isEmpty()) return
        bgScope.launch {
            try {
                val changed = translateBatchInternal(pending, tl, sl)
                if (changed) bumpVersion()
            } finally {
                for (t in pending) inFlightKeys.remove(cacheKey(tl, sl, t))
            }
        }
    }

    /** Translates one string for [providerId] (or default target if null) using active mode. */
    suspend fun translate(text: String, providerId: String? = null): String {
        if (providerId != null && isMangaProvider(providerId)) return text
        val tl = if (providerId != null) effectiveTargetFor(providerId) else defaultTargetLang()
        val sl = if (providerId != null) effectiveSourceFor(providerId) else "auto"
        return translatePair(text, tl, sl)
    }

    suspend fun translatePair(text: String, targetLang: String, sourceLang: String = "auto"): String {
        if (!shouldTranslate(text, targetLang, sourceLang)) return text
        lookupCache(targetLang, sourceLang, text)?.let { return it }
        val res = translateBatchInternalWithOut(listOf(text), targetLang, sourceLang)
        return res.firstOrNull() ?: text
    }

    /** Translates many strings with ML Kit offline first (if downloaded & allowed)
     *  and batched Google HTTP fallback (25-30 lines per request). */
    suspend fun translateAll(texts: List<String>, providerId: String? = null): List<String> {
        if (texts.isEmpty()) return texts
        if (providerId != null && isMangaProvider(providerId)) return texts
        val tl = if (providerId != null) effectiveTargetFor(providerId) else defaultTargetLang()
        val sl = if (providerId != null) effectiveSourceFor(providerId) else "auto"
        return translateBatchInternalWithOut(texts, tl, sl)
    }

    private suspend fun translateBatchInternal(
        texts: List<String>,
        targetLang: String,
        sourceLang: String,
    ): Boolean {
        val before = synchronized(lock) { cache.size }
        var anyNew = false
        val uniques = texts.distinct().filter { shouldTranslate(it, targetLang, sourceLang) && lookupCache(targetLang, sourceLang, it) == null }
        if (uniques.isEmpty()) return false
        val mode = _modeFlow.value
        val allowMl = mode != TranslateMode.GOOGLE_ONLY
        val allowGoogle = mode != TranslateMode.ML_ONLY
        val remaining = ArrayList<String>()

        if (allowMl) {
            val tags = runCatching { getDownloadedTagsCached() }.getOrDefault(emptySet())
            val tgtTag = toMlKitTag(targetLang)
            if (tgtTag != null && tgtTag in tags) {
                for (t in uniques) {
                    val srcTag = toMlKitTag(if (sourceLang.equals("auto", true)) detectScriptLang(t) else sourceLang)
                    if (srcTag != null && srcTag != tgtTag && srcTag in tags) {
                        val out = runCatching { translateViaMlKit(t, srcTag, tgtTag) }.getOrNull()
                        if (!out.isNullOrBlank()) {
                            if (out == t) {
                                synchronized(lock) { done.add(cacheKey(targetLang, sourceLang, t)) }
                            } else {
                                storeCache(targetLang, sourceLang, t, out)
                                anyNew = true
                            }
                            continue
                        }
                    }
                    remaining.add(t)
                }
            } else {
                remaining.addAll(uniques)
            }
        } else {
            remaining.addAll(uniques)
        }

        if (allowGoogle && remaining.isNotEmpty()) {
            val chunks = buildBatchChunks(remaining)
            val gate = Semaphore(3)
            coroutineScope {
                chunks.map { chunk ->
                    async(Dispatchers.IO) {
                        gate.withPermit {
                            val translated = runCatching { fetchBatch(chunk, targetLang, sourceLang) }.getOrNull()
                            if (translated != null && translated.size == chunk.size) {
                                for (i in chunk.indices) {
                                    val src = chunk[i]
                                    val dst = translated[i].trim()
                                    if (dst.isBlank()) continue
                                    if (dst == src.trim()) {
                                        synchronized(lock) { done.add(cacheKey(targetLang, sourceLang, src)) }
                                    } else {
                                        storeCache(targetLang, sourceLang, src, dst)
                                        anyNew = true
                                    }
                                }
                            } else {
                                // Fallback: line-by-line only when batch delimiter count mismatched
                                for (src in chunk) {
                                    val dst = runCatching { fetchTo(src, targetLang, sourceLang) }.getOrDefault("").trim()
                                    if (dst.isBlank()) continue
                                    if (dst == src.trim()) {
                                        synchronized(lock) { done.add(cacheKey(targetLang, sourceLang, src)) }
                                    } else {
                                        storeCache(targetLang, sourceLang, src, dst)
                                        anyNew = true
                                    }
                                }
                            }
                        }
                    }
                }.awaitAll()
            }
        }
        val after = synchronized(lock) { cache.size }
        if (anyNew || after > before) maybePersist()
        return anyNew
    }

    private suspend fun translateBatchInternalWithOut(
        texts: List<String>,
        targetLang: String,
        sourceLang: String,
    ): List<String> {
        translateBatchInternal(texts, targetLang, sourceLang)
        return texts.map { lookupCache(targetLang, sourceLang, it) ?: it }
    }

    private fun buildBatchChunks(items: List<String>): List<List<String>> {
        val out = ArrayList<List<String>>()
        var cur = ArrayList<String>()
        var chars = 0
        for (item in items) {
            val clean = item.replace('\n', ' ').trim()
            if (clean.isEmpty()) continue
            if (cur.isNotEmpty() && (cur.size >= BATCH_MAX_ITEMS || chars + clean.length + 1 > BATCH_MAX_CHARS)) {
                out.add(cur)
                cur = ArrayList()
                chars = 0
            }
            cur.add(item)
            chars += clean.length + 1
        }
        if (cur.isNotEmpty()) out.add(cur)
        return out
    }

    private fun fetchBatch(chunk: List<String>, targetLang: String, sourceLang: String): List<String>? {
        if (chunk.isEmpty()) return emptyList()
        if (chunk.size == 1) {
            val single = fetchTo(chunk[0], targetLang, sourceLang)
            return if (single.isBlank()) null else listOf(single)
        }
        val joined = chunk.joinToString("\n") { it.replace('\n', ' ').trim() }
        val result = fetchTo(joined, targetLang, sourceLang)
        if (result.isBlank()) return null
        val lines = result.split('\n')
        return if (lines.size == chunk.size) lines else null
    }

    // ---- RAM-safe ML Kit client (max 1 open, auto-closes after 30s idle & onTrimMemory) ----

    private suspend fun translateViaMlKit(text: String, srcTag: String, tgtTag: String): String =
        mlMutex.withLock {
            val key = "$srcTag->$tgtTag"
            val client = if (activeMlKey == key && activeMlClient != null) {
                activeMlClient!!
            } else {
                runCatching { activeMlClient?.close() }
                activeMlClient = null
                activeMlKey = null
                val opts = TranslatorOptions.Builder()
                    .setSourceLanguage(srcTag)
                    .setTargetLanguage(tgtTag)
                    .build()
                val created = Translation.getClient(opts)
                activeMlClient = created
                activeMlKey = key
                created
            }
            scheduleMlIdleClose()
            client.translate(text).awaitTask()
        }

    private fun scheduleMlIdleClose() {
        idleCloseJob?.cancel()
        idleCloseJob = bgScope.launch {
            delay(ML_IDLE_CLOSE_MS)
            closeMlKit()
        }
    }

    /** Immediately releases ML Kit native translator RAM back to 0 MB. */
    fun closeMlKit() {
        idleCloseJob?.cancel()
        idleCloseJob = null
        val old = activeMlClient
        activeMlClient = null
        activeMlKey = null
        if (old != null) runCatching { old.close() }
    }

    private suspend fun getDownloadedTagsCached(force: Boolean = false): Set<String> {
        val now = System.currentTimeMillis()
        if (!force && downloadedTagsAt > 0L && now - downloadedTagsAt < 30_000L) {
            return downloadedTagsCache
        }
        return refreshDownloadedTags(force = true)
    }

    private suspend fun refreshDownloadedTags(force: Boolean = false): Set<String> = withContext(Dispatchers.IO) {
        val tags = try {
            RemoteModelManager.getInstance()
                .getDownloadedModels(TranslateRemoteModel::class.java)
                .awaitTask()
                .map { it.language }
                .toSet()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            if (force) emptySet() else downloadedTagsCache
        }
        downloadedTagsCache = tags
        downloadedTagsAt = System.currentTimeMillis()
        tags
    }

    suspend fun listOfflineModels(): List<OfflineLangModelInfo> = withContext(Dispatchers.IO) {
        val tags = refreshDownloadedTags(force = true)
        OFFLINE_CATALOG.mapNotNull { (code, label) ->
            val tag = TranslateLanguage.fromLanguageTag(code) ?: return@mapNotNull null
            OfflineLangModelInfo(
                code = code,
                label = label,
                mlKitTag = tag,
                downloaded = tag in tags,
                downloading = tag in downloadingTags,
            )
        }
    }

    suspend fun downloadOfflineModel(code: String): Result<Unit> = withContext(Dispatchers.IO) {
        val tag = TranslateLanguage.fromLanguageTag(code)
            ?: return@withContext Result.failure(IllegalArgumentException("Unsupported model: $code"))
        downloadingTags.add(tag)
        _modelRev.value += 1
        try {
            val model = TranslateRemoteModel.Builder(tag).build()
            RemoteModelManager.getInstance()
                .download(model, DownloadConditions.Builder().build())
                .awaitTask()
            refreshDownloadedTags(force = true)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            Result.failure(t)
        } finally {
            downloadingTags.remove(tag)
            _modelRev.value += 1
            bumpVersion()
        }
    }

    suspend fun deleteOfflineModel(code: String): Result<Unit> = withContext(Dispatchers.IO) {
        val tag = TranslateLanguage.fromLanguageTag(code)
            ?: return@withContext Result.failure(IllegalArgumentException("Unsupported model: $code"))
        try {
            if (activeMlKey?.contains(tag) == true) closeMlKit()
            val model = TranslateRemoteModel.Builder(tag).build()
            RemoteModelManager.getInstance()
                .deleteDownloadedModel(model)
                .awaitTask()
            refreshDownloadedTags(force = true)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            Result.failure(t)
        } finally {
            _modelRev.value += 1
            bumpVersion()
        }
    }

    private fun toMlKitTag(code: String?): String? {
        val c = code?.trim()?.lowercase().orEmpty()
        if (c.isEmpty() || c == "auto") return null
        val norm = when {
            c.startsWith("zh") -> "zh"
            c == "tl" -> "tl"
            else -> c.substringBefore('-')
        }
        return TranslateLanguage.fromLanguageTag(norm)
    }

    private fun detectScriptLang(text: String): String = when {
        HIRAGANA_KATAKANA.containsMatchIn(text) -> "ja"
        HANGUL.containsMatchIn(text) -> "ko"
        CJK.containsMatchIn(text) -> "zh"
        CYRILLIC.containsMatchIn(text) -> "ru"
        ARABIC.containsMatchIn(text) -> "ar"
        DEVANAGARI.containsMatchIn(text) -> "hi"
        BENGALI.containsMatchIn(text) -> "bn"
        THAI.containsMatchIn(text) -> "th"
        GREEK.containsMatchIn(text) -> "el"
        HEBREW.containsMatchIn(text) -> "he"
        else -> ""
    }

    private fun looksEnglish(t: String): Boolean {
        for (m in Regex("[A-Za-z]+").findAll(t)) {
            if (EN_STOP.matches(m.value)) return true
        }
        return false
    }

    suspend fun translateTo(text: String, targetLang: String): String {
        if (text.isBlank() || targetLang.isBlank()) return text
        return withContext(Dispatchers.IO) {
            val src = text.trim()
            val first = runCatching { fetchTo(src, targetLang) }.getOrDefault("")
            if (first.isNotBlank() && first.trim() != src) return@withContext first
            if (ASCII_ONLY.matches(src)) {
                val forced = runCatching { fetchTo(src, targetLang, "en") }.getOrDefault("")
                if (forced.isNotBlank() && forced.trim() != src) return@withContext forced
            }
            text
        }
    }

    suspend fun detectLang(text: String): String = withContext(Dispatchers.IO) {
        if (text.isBlank()) return@withContext ""
        val script = detectScriptLang(text)
        if (script.isNotEmpty()) return@withContext script
        runCatching {
            val url = "https://translate.googleapis.com/translate_a/single?client=gtx" +
                "&sl=auto&tl=en&dt=t&q=" + java.net.URLEncoder.encode(text, "UTF-8")
            val body = Http.get(url).use { it.body?.string() } ?: return@runCatching ""
            JSONArray(body).optString(2)
        }.getOrDefault("")
    }

    private fun fetchTo(text: String, targetLang: String, sourceLang: String = "auto"): String {
        val url = "https://translate.googleapis.com/translate_a/single?client=gtx" +
            "&sl=" + java.net.URLEncoder.encode(sourceLang, "UTF-8") +
            "&tl=" + java.net.URLEncoder.encode(targetLang, "UTF-8") +
            "&dt=t&q=" + java.net.URLEncoder.encode(text, "UTF-8")
        val body = Http.get(url).use { it.body?.string() } ?: return ""
        val arr = JSONArray(body).optJSONArray(0) ?: return ""
        val sb = StringBuilder()
        for (i in 0 until arr.length()) {
            sb.append(arr.optJSONArray(i)?.optString(0).orEmpty())
        }
        return sb.toString()
    }

    private fun maybePersist() {
        val now = System.currentTimeMillis()
        if (now - lastPersist < 8_000) return
        lastPersist = now
        val store = storeRef ?: return
        val snapshot = synchronized(lock) { cache.entries.toList().takeLast(MAX_PERSIST).map { it.key to it.value } }
        bgScope.launch { runCatching { store.setTranslateCache(snapshot) } }
    }

    private fun bumpVersion() {
        _version.value = _version.value + 1L
    }

    private fun encodeRulesJson(map: Map<String, ExtensionTranslateRule>): String {
        val root = JSONObject()
        for ((pid, rule) in map) {
            root.put(
                pid,
                JSONObject()
                    .put("s", rule.sourceLang)
                    .put("t", rule.targetLang),
            )
        }
        return root.toString()
    }

    private fun parseRulesJson(raw: String): Map<String, ExtensionTranslateRule> {
        if (raw.isBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            val out = HashMap<String, ExtensionTranslateRule>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val r = obj.optJSONObject(k) ?: continue
                out[k] = ExtensionTranslateRule(
                    sourceLang = r.optString("s", "auto").ifBlank { "auto" },
                    targetLang = r.optString("t", ""),
                )
            }
            out
        }.getOrDefault(emptyMap())
    }

    fun uiCached(lang: String, text: String): String? {
        val t = text.trim()
        if (t.isBlank() || lang.isBlank()) return null
        return synchronized(lock) { cache[uiKey(lang, t)] }
    }

    fun rememberUi(lang: String, text: String, translated: String) {
        val t = text.trim()
        if (t.isBlank() || lang.isBlank() || translated.isBlank()) return
        synchronized(lock) { cache[uiKey(lang, t)] = translated }
        maybePersist()
    }

    suspend fun translateUi(text: String, targetLang: String): String {
        val out = translateTo(text, targetLang)
        val before = Regex("%[sd]").findAll(text).count()
        val after = Regex("%[sd]").findAll(out).count()
        return if (before == after) out else text
    }

    private fun uiKey(lang: String, text: String) = "ui|" + lang.trim().lowercase() + "|" + text

    private suspend fun <T> Task<T>.awaitTask(): T = suspendCancellableCoroutine { c ->
        addOnSuccessListener { r -> if (!c.isCompleted) c.resume(r) }
        addOnFailureListener { e -> if (!c.isCompleted) c.resumeWithException(e ?: Exception("mlkit task failed")) }
    }
}
