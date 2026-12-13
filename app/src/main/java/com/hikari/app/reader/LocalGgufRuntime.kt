package com.hikari.app.reader

import android.content.Context
import android.net.Uri
import android.os.Build
import com.hikari.app.data.Logs
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.nehuatl.llamacpp.LlamaAndroid

data class GgufModelSpec(
    val id: String,
    val name: String,
    val subtitle: String,
    val sizeLabel: String,
    val fileName: String,
    val downloadUrl: String,
    val badge: String,
)

data class GgufModelStatus(
    val spec: GgufModelSpec,
    val downloaded: Boolean,
    val downloading: Boolean,
    val progress: Float,
    val sizeBytes: Long,
)

/**
 * On-device GGUF LLM runtime backed by `llamacpp-kotlin` (`org.nehuatl.llamacpp`).
 *
 * Downloads quantized GGUF models (LiquidAI LFM2.5, LFM2-ENJP-MT, Qwen3, Qwen2.5,
 * Gemma 3, or any user-supplied `.gguf` URL) into `filesDir/llm_models/` and runs
 * 100% offline dialogue translation on 64-bit Android devices.
 */
object LocalGgufRuntime {

    val CATALOG: List<GgufModelSpec> = listOf(
        GgufModelSpec(
            id = "lfm25_230m",
            name = "LFM 2.5 · 230M",
            subtitle = "Ultra-fast compact edge model (EN, JA, KO, ZH, AR, ES, FR, DE)",
            sizeLabel = "146 MB",
            fileName = "LFM2.5-230M-Q4_K_M.gguf",
            downloadUrl = "https://huggingface.co/LiquidAI/LFM2.5-230M-GGUF/resolve/main/LFM2.5-230M-Q4_K_M.gguf",
            badge = "Fastest",
        ),
        GgufModelSpec(
            id = "lfm2_enjp_mt",
            name = "LFM2 · 350M EN↔JP",
            subtitle = "Dedicated Japanese ↔ English manga & dialogue translator",
            sizeLabel = "219 MB",
            fileName = "LFM2-350M-ENJP-MT-Q4_K_M.gguf",
            downloadUrl = "https://huggingface.co/LiquidAI/LFM2-350M-ENJP-MT-GGUF/resolve/main/LFM2-350M-ENJP-MT-Q4_K_M.gguf",
            badge = "Manga JP↔EN",
        ),
        GgufModelSpec(
            id = "lfm25_350m",
            name = "LFM 2.5 · 350M",
            subtitle = "Compact multilingual edge model with richer phrasing",
            sizeLabel = "219 MB",
            fileName = "LFM2.5-350M-Q4_K_M.gguf",
            downloadUrl = "https://huggingface.co/LiquidAI/LFM2.5-350M-GGUF/resolve/main/LFM2.5-350M-Q4_K_M.gguf",
            badge = "Balanced",
        ),
        GgufModelSpec(
            id = "qwen3_06b",
            name = "Qwen 3 · 0.6B",
            subtitle = "Strong Korean, Chinese & Japanese nuance on-device",
            sizeLabel = "378 MB",
            fileName = "Qwen3-0.6B-Q4_K_M.gguf",
            downloadUrl = "https://huggingface.co/unsloth/Qwen3-0.6B-GGUF/resolve/main/Qwen3-0.6B-Q4_K_M.gguf",
            badge = "Manhwa / CJK",
        ),
        GgufModelSpec(
            id = "qwen25_05b",
            name = "Qwen 2.5 · 0.5B",
            subtitle = "Consistent structured multilingual dialogue output",
            sizeLabel = "469 MB",
            fileName = "qwen2.5-0.5b-instruct-q4_k_m.gguf",
            downloadUrl = "https://huggingface.co/Qwen/Qwen2.5-0.5B-Instruct-GGUF/resolve/main/qwen2.5-0.5b-instruct-q4_k_m.gguf",
            badge = "Reliable",
        ),
        GgufModelSpec(
            id = "lfm25_12b_jp",
            name = "LFM 2.5 · 1.2B JP",
            subtitle = "High-accuracy Japanese manga & light-novel specialist",
            sizeLabel = "697 MB",
            fileName = "LFM2.5-1.2B-JP-Q4_K_M.gguf",
            downloadUrl = "https://huggingface.co/LiquidAI/LFM2.5-1.2B-JP-GGUF/resolve/main/LFM2.5-1.2B-JP-Q4_K_M.gguf",
            badge = "Pro JP",
        ),
        GgufModelSpec(
            id = "lfm25_12b",
            name = "LFM 2.5 · 1.2B Instruct",
            subtitle = "High-accuracy multilingual Liquid AI instruct model",
            sizeLabel = "697 MB",
            fileName = "LFM2.5-1.2B-Instruct-Q4_K_M.gguf",
            downloadUrl = "https://huggingface.co/LiquidAI/LFM2.5-1.2B-Instruct-GGUF/resolve/main/LFM2.5-1.2B-Instruct-Q4_K_M.gguf",
            badge = "Accurate",
        ),
        GgufModelSpec(
            id = "gemma3_1b",
            name = "Gemma 3 · 1B",
            subtitle = "Best local support for Hindi, Arabic, SEA & 100+ languages",
            sizeLabel = "769 MB",
            fileName = "google_gemma-3-1b-it-Q4_K_M.gguf",
            downloadUrl = "https://huggingface.co/bartowski/google_gemma-3-1b-it-GGUF/resolve/main/google_gemma-3-1b-it-Q4_K_M.gguf",
            badge = "Indic / Multi",
        ),
    )

    const val CUSTOM_MODEL_ID = "custom_gguf"
    const val CUSTOM_FILE_NAME = "custom_translate_model.gguf"

    @Volatile
    private var appCtx: Context? = null

    private var modelsDir: File? = null
    private val _rev = MutableStateFlow(0L)
    fun rev(): StateFlow<Long> = _rev.asStateFlow()

    private val progressMap = ConcurrentHashMap<String, Float>()
    private val downloadingSet = ConcurrentHashMap.newKeySet<String>()

    private val loadMutex = Mutex()
    private var llama: LlamaAndroid? = null
    private var loadedModelId: String? = null
    private var loadedCtxId: Int? = null
    private val generatedBuf = StringBuilder()
    @Volatile
    private var stopRequested = false

    private val dlHttp by lazy {
        OkHttpClient.Builder()
            .followRedirects(true)
            .followSslRedirects(true)
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(120, TimeUnit.SECONDS)
            .build()
    }

    fun configure(ctx: Context) {
        val c = ctx.applicationContext
        if (appCtx == null) {
            appCtx = c
            modelsDir = File(c.filesDir, "llm_models").apply { mkdirs() }
        }
    }

    fun isSupported64Bit(): Boolean =
        Build.SUPPORTED_ABIS.firstOrNull().let { it == "arm64-v8a" || it == "x86_64" }

    fun specFor(id: String): GgufModelSpec? = CATALOG.firstOrNull { it.id == id }

    fun modelFileFor(id: String): File? {
        val dir = modelsDir ?: return null
        val fn = if (id == CUSTOM_MODEL_ID) CUSTOM_FILE_NAME else specFor(id)?.fileName ?: return null
        return File(dir, fn)
    }

    fun isModelDownloaded(id: String): Boolean {
        val f = modelFileFor(id) ?: return false
        return f.isFile && f.length() > 1_000_000L && hasGgufMagic(f)
    }

    fun anyDownloadedId(preferredId: String): String? {
        if (isModelDownloaded(preferredId)) return preferredId
        for (s in CATALOG) {
            if (isModelDownloaded(s.id)) return s.id
        }
        if (isModelDownloaded(CUSTOM_MODEL_ID)) return CUSTOM_MODEL_ID
        return null
    }

    fun listStatuses(customUrl: String = ""): List<GgufModelStatus> {
        val out = ArrayList<GgufModelStatus>(CATALOG.size + 1)
        for (s in CATALOG) {
            val f = modelFileFor(s.id)
            val ok = f != null && f.isFile && f.length() > 1_000_000L
            out += GgufModelStatus(
                spec = s,
                downloaded = ok,
                downloading = s.id in downloadingSet,
                progress = progressMap[s.id] ?: 0f,
                sizeBytes = if (ok) f!!.length() else 0L,
            )
        }
        val cf = modelFileFor(CUSTOM_MODEL_ID)
        val cOk = cf != null && cf.isFile && cf.length() > 1_000_000L
        if (cOk || CUSTOM_MODEL_ID in downloadingSet || customUrl.isNotBlank()) {
            val customSpec = GgufModelSpec(
                id = CUSTOM_MODEL_ID,
                name = "Custom GGUF Model",
                subtitle = customUrl.substringAfterLast('/').ifBlank { "Custom user-downloaded .gguf" },
                sizeLabel = if (cOk) "${cf!!.length() / (1024 * 1024)} MB" else "Custom",
                fileName = CUSTOM_FILE_NAME,
                downloadUrl = customUrl,
                badge = "Custom",
            )
            out += GgufModelStatus(
                spec = customSpec,
                downloaded = cOk,
                downloading = CUSTOM_MODEL_ID in downloadingSet,
                progress = progressMap[CUSTOM_MODEL_ID] ?: 0f,
                sizeBytes = if (cOk) cf!!.length() else 0L,
            )
        }
        return out
    }

    suspend fun downloadModel(id: String, overrideUrl: String? = null): Result<Unit> = withContext(Dispatchers.IO) {
        val targetFile = modelFileFor(id)
            ?: return@withContext Result.failure(IllegalArgumentException("Unknown model: $id"))
        val url = overrideUrl?.trim()?.takeIf { it.isNotBlank() }
            ?: specFor(id)?.downloadUrl
            ?: return@withContext Result.failure(IllegalArgumentException("Missing model URL"))

        if (!downloadingSet.add(id)) {
            return@withContext Result.failure(IllegalStateException("Already downloading"))
        }
        progressMap[id] = 0f
        _rev.value += 1

        val tmpFile = File(targetFile.parentFile, "${targetFile.name}.part")
        try {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "Hikari/1.0")
                .build()
            dlHttp.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(Exception("HTTP ${resp.code} downloading model"))
                }
                val body = resp.body ?: return@withContext Result.failure(Exception("Empty download body"))
                val total = body.contentLength()
                var done = 0L
                var lastTick = 0L
                val buf = ByteArray(64 * 1024)
                body.byteStream().use { input ->
                    FileOutputStream(tmpFile).use { out ->
                        while (true) {
                            val n = input.read(buf)
                            if (n <= 0) break
                            out.write(buf, 0, n)
                            done += n
                            val now = System.currentTimeMillis()
                            if (now - lastTick > 250L) {
                                lastTick = now
                                progressMap[id] = if (total > 0L) (done.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
                                _rev.value += 1
                            }
                        }
                    }
                }
            }
            if (!hasGgufMagic(tmpFile)) {
                tmpFile.delete()
                return@withContext Result.failure(Exception("Downloaded file is not a valid GGUF model"))
            }
            if (targetFile.exists()) targetFile.delete()
            if (!tmpFile.renameTo(targetFile)) {
                tmpFile.copyTo(targetFile, overwrite = true)
                tmpFile.delete()
            }
            Logs.log("LocalAI", "downloaded $id (${targetFile.length() / (1024 * 1024)} MB)")
            Result.success(Unit)
        } catch (e: CancellationException) {
            runCatching { tmpFile.delete() }
            throw e
        } catch (t: Throwable) {
            runCatching { tmpFile.delete() }
            Logs.log("LocalAI", "download $id failed: ${t.message}")
            Result.failure(t)
        } finally {
            downloadingSet.remove(id)
            progressMap.remove(id)
            _rev.value += 1
        }
    }

    suspend fun deleteModel(id: String): Result<Unit> = withContext(Dispatchers.IO) {
        loadMutex.withLock {
            if (loadedModelId == id) releaseLocked()
        }
        val f = modelFileFor(id)
        val part = f?.let { File(it.parentFile, "${it.name}.part") }
        runCatching { part?.delete() }
        runCatching { f?.delete() }
        _rev.value += 1
        Result.success(Unit)
    }

    suspend fun translateBatch(
        texts: List<String>,
        orig: MangaOrigLang,
        target: MangaTargetLang,
        preferredModelId: String,
    ): List<String?> = withContext(Dispatchers.IO) {
        if (texts.isEmpty() || !isSupported64Bit()) return@withContext texts.map { null }
        val activeId = anyDownloadedId(preferredModelId) ?: return@withContext texts.map { null }
        val ctx = appCtx ?: return@withContext texts.map { null }
        val modelFile = modelFileFor(activeId) ?: return@withContext texts.map { null }
        if (!modelFile.isFile || !hasGgufMagic(modelFile)) return@withContext texts.map { null }

        loadMutex.withLock {
            val ctxId = ensureContextLocked(ctx, activeId, modelFile)
                ?: return@withLock texts.map { null }
            val engine = llama ?: return@withLock texts.map { null }

            // Special fine-tuned EN<->JP MT model translates cleanly bubble-by-bubble
            // with LiquidAI's required system prompt; fast 230M/350M models are also crisp
            // per-line or small chunks so numbered lines never misalign.
            val useSingleLines = activeId == "lfm2_enjp_mt" || texts.size <= 3
            if (useSingleLines) {
                return@withLock texts.map { src ->
                    currentCoroutineContext().ensureActive()
                    if (src.isBlank()) null else translateOneLocked(engine, ctxId, activeId, src, orig, target)
                }
            }

            // Small numbered chunks (up to 5 lines per call) preserve context cleanly without
            // overflowing small-model output budgets.
            val results = arrayOfNulls<String>(texts.size)
            val chunkSize = 5
            for (start in texts.indices step chunkSize) {
                currentCoroutineContext().ensureActive()
                val end = minOf(start + chunkSize, texts.size)
                val sub = texts.subList(start, end)
                val numbered = sub.mapIndexed { idx, s -> "[${idx + 1}] $s" }.joinToString("\n")
                val sys = buildBatchSystemPrompt(activeId, orig, target)
                val reply = runPromptLocked(engine, ctxId, activeId, sys, numbered, maxTokens = 180)
                val parsed = parseNumberedLines(reply, sub.size)
                var missing = false
                for (i in sub.indices) {
                    val v = parsed.getOrNull(i)?.trim()
                    if (!v.isNullOrBlank()) results[start + i] = v
                    else missing = true
                }
                if (missing) {
                    for (i in sub.indices) {
                        currentCoroutineContext().ensureActive()
                        if (results[start + i].isNullOrBlank() && sub[i].isNotBlank()) {
                            results[start + i] = translateOneLocked(engine, ctxId, activeId, sub[i], orig, target)
                        }
                    }
                }
            }
            results.toList()
        }
    }

    private suspend fun translateOneLocked(
        engine: LlamaAndroid,
        ctxId: Int,
        modelId: String,
        src: String,
        orig: MangaOrigLang,
        target: MangaTargetLang,
    ): String? {
        val sys = when (modelId) {
            "lfm2_enjp_mt" -> if (target == MangaTargetLang.JA) "Translate to Japanese." else "Translate to English."
            else -> buildSingleSystemPrompt(modelId, orig, target)
        }
        return runPromptLocked(engine, ctxId, modelId, sys, src, maxTokens = 96)
    }

    private suspend fun runPromptLocked(
        engine: LlamaAndroid,
        ctxId: Int,
        modelId: String,
        systemPrompt: String,
        userPrompt: String,
        maxTokens: Int,
    ): String? {
        val t0 = System.currentTimeMillis()
        return try {
            // Gemma / general instruct models handle single-user turn reliably without system-role
            // Jinja issues; LFM2-ENJP-MT specifically requires separate system+user messages.
            val msgs = if (modelId == "lfm2_enjp_mt") {
                listOf(
                    mapOf<String, Any>("role" to "system", "content" to systemPrompt),
                    mapOf<String, Any>("role" to "user", "content" to userPrompt),
                )
            } else {
                listOf(
                    mapOf<String, Any>("role" to "user", "content" to "$systemPrompt\n\n$userPrompt"),
                )
            }
            val formatted = runCatching {
                engine.getFormattedChat(ctxId, msgs, "").firstOrNull()
            }.getOrNull()?.takeIf { it.isNotBlank() }
                ?: fallbackPromptFor(modelId, systemPrompt, userPrompt)

            // 4 threads keeps ARM big.LITTLE performance cores active without A55 barrier stalls.
            val threads = Runtime.getRuntime().availableProcessors().coerceIn(2, 4)
            synchronized(generatedBuf) {
                generatedBuf.setLength(0)
                stopRequested = false
            }
            val params = mapOf<String, Any>(
                "prompt" to formatted,
                "n_predict" to maxTokens,
                "n_threads" to threads,
                "temperature" to if (modelId == "lfm2_enjp_mt") 0.3 else 0.2,
                "top_k" to 40,
                "top_p" to 0.92,
                "min_p" to 0.08,
                "penalty_repeat" to 1.08,
                "emit_partial_completion" to true,
                "stop" to listOf("<|im_end|>", "<|endoftext|>", "<end_of_turn>", "<|eot_id|>", "</s>"),
            )
            // Native jni.cpp delivers tokens ONLY through the tokenCallback (launchCompletion returns an empty map).
            engine.launchCompletion(ctxId, params)
            val rawText = synchronized(generatedBuf) { generatedBuf.toString() }
            val cleaned = cleanLlmTranslation(rawText)
            Logs.log("LocalAI", "$modelId -> ${cleaned?.length ?: 0}ch in ${System.currentTimeMillis() - t0}ms")
            cleaned
        } catch (e: CancellationException) {
            withContext(NonCancellable) {
                runCatching { engine.stopCompletion(ctxId) }
            }
            throw e
        } catch (t: Throwable) {
            Logs.log("LocalAI", "inference error: ${t.message}")
            null
        }
    }

    private fun ensureContextLocked(ctx: Context, modelId: String, modelFile: File): Int? {
        if (loadedModelId == modelId && loadedCtxId != null) return loadedCtxId
        releaseLocked()
        return try {
            val engine = llama ?: LlamaAndroid(ctx.contentResolver).also { llama = it }
            val pfd = ctx.contentResolver.openFileDescriptor(Uri.fromFile(modelFile), "r")
                ?: return null
            val fd = pfd.detachFd()
            val threads = Runtime.getRuntime().availableProcessors().coerceIn(2, 4)
            val cfg = mapOf<String, Any>(
                "model" to Uri.fromFile(modelFile).toString(),
                "model_fd" to fd,
                "use_mmap" to true,
                "use_mlock" to false,
                "n_ctx" to 512,
                "n_batch" to 256,
                "n_threads" to threads,
                "n_gpu_layers" to 0,
                "embedding" to false,
                "vocab_only" to false,
            )
            val res = engine.startEngine(cfg) { tok ->
                if (tok.isEmpty()) return@startEngine
                var shouldStop = false
                synchronized(generatedBuf) {
                    generatedBuf.append(tok)
                    if (!stopRequested) {
                        val cur = generatedBuf.toString()
                        if ("<|im_end|>" in cur || "<end_of_turn>" in cur || "<|endoftext|>" in cur || "</s>" in cur) {
                            stopRequested = true
                            shouldStop = true
                        }
                    }
                }
                if (shouldStop) {
                    val curId = loadedCtxId
                    if (curId != null) {
                        CoroutineScope(Dispatchers.IO).launch {
                            runCatching { engine.stopCompletion(curId) }
                        }
                    }
                }
            } ?: return null
            val id = (res["contextId"] as? Number)?.toInt() ?: return null
            loadedCtxId = id
            loadedModelId = modelId
            Logs.log("LocalAI", "loaded $modelId ctx=$id threads=$threads")
            id
        } catch (t: Throwable) {
            Logs.log("LocalAI", "load failed ($modelId): ${t.message}")
            null
        }
    }

    private fun releaseLocked() {
        val id = loadedCtxId
        loadedCtxId = null
        loadedModelId = null
        if (id != null) {
            runCatching { llama?.releaseContext(id) }
        }
    }

    private fun buildSingleSystemPrompt(modelId: String, orig: MangaOrigLang, target: MangaTargetLang): String {
        val from = if (orig == MangaOrigLang.AUTO) "the source language" else orig.label
        val noThink = if (modelId.startsWith("qwen3")) " /no_think" else ""
        return "You are a manga translator. Translate the speech bubble accurately from $from into natural ${target.label}. Output ONLY the translated line, with no notes or explanations.$noThink"
    }

    private fun buildBatchSystemPrompt(modelId: String, orig: MangaOrigLang, target: MangaTargetLang): String {
        val from = if (orig == MangaOrigLang.AUTO) "the source language" else orig.label
        val noThink = if (modelId.startsWith("qwen3")) " /no_think" else ""
        return "Translate each numbered manga speech bubble from $from to natural ${target.label}. Return ONLY numbered lines in the exact format [1] ..., [2] ... with no extra text.$noThink"
    }

    private fun fallbackPromptFor(modelId: String, sys: String, usr: String): String =
        if (modelId.contains("gemma")) {
            "<start_of_turn>user\n$sys\n\n$usr<end_of_turn>\n<start_of_turn>model\n"
        } else {
            "<|im_start|>system\n$sys<|im_end|>\n<|im_start|>user\n$usr<|im_end|>\n<|im_start|>assistant\n"
        }

    private fun cleanLlmTranslation(raw: String): String? {
        var s = raw.replace(Regex("<think>[\\s\\S]*?</think>", RegexOption.IGNORE_CASE), "")
        for (tok in listOf("<|im_end|>", "<|endoftext|>", "<end_of_turn>", "<|eot_id|>", "</s>")) {
            val idx = s.indexOf(tok)
            if (idx >= 0) s = s.substring(0, idx)
        }
        s = s.trim().removePrefix("\"").removeSuffix("\"").trim()
        return s.takeIf { it.isNotBlank() }
    }

    private fun parseNumberedLines(reply: String?, expected: Int): List<String?> {
        if (reply.isNullOrBlank()) return emptyList()
        val out = arrayOfNulls<String>(expected)
        val pat = Regex("""^\s*(?:\[(\d+)]|(\d+)[.):])\s*(.+)$""")
        for (line in reply.lines()) {
            val m = pat.find(line) ?: continue
            val idxStr = m.groupValues[1].ifBlank { m.groupValues[2] }
            val idx = idxStr.toIntOrNull()?.minus(1) ?: continue
            if (idx in 0 until expected) {
                out[idx] = m.groupValues[3].trim()
            }
        }
        return out.toList()
    }

    private fun hasGgufMagic(f: File): Boolean {
        return runCatching {
            f.inputStream().use { ins ->
                val b = ByteArray(4)
                ins.read(b) == 4 &&
                    b[0] == 'G'.code.toByte() &&
                    b[1] == 'G'.code.toByte() &&
                    b[2] == 'U'.code.toByte() &&
                    b[3] == 'F'.code.toByte()
            }
        }.getOrDefault(false)
    }
}
