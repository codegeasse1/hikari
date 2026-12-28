package com.hikari.app.sora

import android.content.Context
import com.dokar.quickjs.QuickJs
import com.dokar.quickjs.binding.asyncFunction
import com.dokar.quickjs.binding.function
import com.hikari.app.HikariApp
import com.hikari.app.net.DohDns
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.Call
import okhttp3.Callback
import okhttp3.Dispatcher
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.nio.charset.Charset
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

object SoraRuntime {

    private const val MAX_CONCURRENT = 14
    private const val PERF_CONCURRENT = 8
    private const val TV_CONCURRENT = 3
    private const val FETCH_TIMEOUT_MS = 12_000L
    private const val CALL_TIMEOUT_MS = 30_000L

    private fun effectiveTimeoutMs(providerId: String, fallbackMs: Long): Long =
        runCatching { com.hikari.app.HikariApp.instance.store.serverTimeoutForSync(providerId) }
            .getOrNull()?.let { it * 1000L } ?: fallbackMs
    /** Stream extraction must answer fast — users expect ~3–4s. */
    private const val STREAM_TIMEOUT_MS = 15_000L
    private const val CATALOG_TIMEOUT_MS = 75_000L
    private const val VALIDATE_TIMEOUT_MS = 20_000L
    private const val CALL_GRACE_MS = 20_000L
    private const val TIMER_MAX_WAIT_MS = 1_500L
    private const val ENGINE_MEMORY_LIMIT = 256L * 1024 * 1024

    private val engineMemoryLimit: Long
        get() = com.hikari.app.data.PerfMode.tvEngineMemoryLimit ?: ENGINE_MEMORY_LIMIT

    private val concurrency = Semaphore(MAX_CONCURRENT)
    private val perfConcurrency = Semaphore(PERF_CONCURRENT)
    private val tvConcurrency = Semaphore(TV_CONCURRENT)

    private val gate: Semaphore
        get() = when {
            com.hikari.app.data.PerfMode.tvDevice -> tvConcurrency
            com.hikari.app.data.PerfMode.active -> perfConcurrency
            else -> concurrency
        }

    private val bootJs: String by lazy { readAsset("nuvio/boot.js") }
    private val nuvioHarnessJs: String by lazy { readAsset("nuvio/harness.js") }
    private val soraHarnessJs: String by lazy { readAsset("sora/harness.js") }

    private val bytecodeCache = ConcurrentHashMap<String, ByteArray>()
    private val activeRuns = ConcurrentHashMap<String, Pair<QuickJs, CompletableDeferred<String>>>()
    private val activeHttpCalls = ConcurrentHashMap<Call, Boolean>()

    /** Hard stop when the server page/player closes: cancels all in-flight
     *  HTTP calls and closes active QuickJS runtimes right away. */
    fun cancelAll() {
        activeHttpCalls.keys.toList().forEach { runCatching { it.cancel() } }
        activeHttpCalls.clear()
        activeRuns.entries.toList().forEach { (_, pair) ->
            runCatching { pair.second.complete("{\"ok\":false,\"error\":\"cancelled\"}") }
            runCatching { pair.first.close() }
        }
        activeRuns.clear()
    }

    private fun readAsset(path: String): String =
        runCatching {
            HikariApp.instance.assets.open(path).bufferedReader().readText()
        }.getOrDefault("")

    private fun quote(s: String): String = JSONObject.quote(s)

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .followRedirects(true)
            .followSslRedirects(true)
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .dispatcher(
                Dispatcher().apply {
                    maxRequests = 64
                    maxRequestsPerHost = 12
                }
            )
            .dns(DohDns)
            // Clone-site mirroring (see CloneHosts): extension requests move
            // to the clone's host and HTML answers mirror back, on any site.
            .addInterceptor(com.hikari.app.data.CloneHosts.mirrorInterceptor())
            .build()
    }

    private val noRedirectClient: OkHttpClient by lazy {
        client.newBuilder()
            .followRedirects(false)
            .followSslRedirects(false)
            .build()
    }

    private fun clientFor(followRedirects: Boolean): OkHttpClient =
        if (followRedirects) client else noRedirectClient

    // ---- engine ----

    private suspend fun createEngine(
        deferred: CompletableDeferred<String>,
        inFlight: AtomicInteger,
        providerId: String = "",
        callTimeoutMs: Long = CALL_TIMEOUT_MS,
    ): QuickJs {
        val qjs = QuickJs.create(jobDispatcher = Dispatchers.Default)
        qjs.evaluationTimeoutMillis = callTimeoutMs
        qjs.memoryLimit = engineMemoryLimit

        qjs.asyncFunction("__hikariFetch") { args ->
            val url = args.getOrNull(0)?.toString() ?: ""
            val method = args.getOrNull(1)?.toString() ?: "GET"
            val headersJson = args.getOrNull(2)?.toString() ?: "{}"
            val body = args.getOrNull(3)?.toString() ?: ""
            val followRedirects = args.getOrNull(4) as? Boolean ?: true
            inFlight.incrementAndGet()
            try {
                bridgeFetchAsync(url, method, headersJson, body, followRedirects, providerId)
            } finally {
                inFlight.decrementAndGet()
            }
        }
        qjs.function("__soraDone") { args ->
            val payload = args.getOrNull(0)?.toString() ?: ""
            deferred.complete(payload)
            ""
        }
        qjs.function("__soraLog") { args ->
            val msg = args.getOrNull(0)?.toString() ?: ""
            android.util.Log.d("Sora", msg)
            ""
        }

        qjs.evaluateCached("boot.js", bootJs)
        qjs.evaluateCached("nuvio-harness.js", nuvioHarnessJs)
        qjs.evaluate<Any?>(
            "globalThis.__nuvioFetchImpl = function (url, method, headersJson, body, followRedirects) {" +
                "  return globalThis.__hikariFetch(String(url), String(method || 'GET'), headersJson || '{}', body == null ? '' : String(body), followRedirects !== false);" +
                "};" +
                "globalThis.__nuvioBridgeStub = {" +
                "  onGetStreamsDone: function () {}," +
                "  onSettingsDone: function () {}," +
                "  fetch: null," +
                "  log: function (m) { if (typeof globalThis.__soraLog === 'function') globalThis.__soraLog(String(m)); }" +
                "};",
            "sora-register.js",
            false,
        )
        qjs.evaluateCached("sora-harness.js", soraHarnessJs)
        return qjs
    }

    private suspend fun QuickJs.evaluateCached(name: String, source: String) {
        if (source.isBlank()) return
        val compiled = bytecodeCache[name]
            ?: runCatching { compile(source, name, false) }
                .getOrNull()
                ?.also { bytecodeCache[name] = it }
        if (compiled != null && runCatching { evaluate<Any?>(compiled) }.isSuccess) return
        evaluate<Any?>(source, name, false)
    }

    private suspend fun run(
        moduleFile: File,
        providerId: String,
        fnName: String,
        argsJson: String,
        budgetMs: Long,
    ): String {
        if (!moduleFile.exists()) {
            return "{\"ok\":false,\"error\":${quote("this module has no script file — reinstall it")}}"
        }
        val source = runCatching { moduleFile.readText() }.getOrNull()
        if (source.isNullOrBlank()) {
            return "{\"ok\":false,\"error\":${quote("module script is empty — reinstall it")}}"
        }
        val started = System.currentTimeMillis()
        val inFlight = AtomicInteger(0)
        val effBudgetMs = effectiveTimeoutMs(providerId, budgetMs)
        return gate.withPermit {
            withTimeoutOrNull(effBudgetMs + CALL_GRACE_MS) {
                withContext(Dispatchers.Default) {
                    val deferred = CompletableDeferred<String>()
                    val runKey = java.util.UUID.randomUUID().toString()
                    var qjs: QuickJs? = null
                    try {
                        qjs = createEngine(deferred, inFlight, providerId = providerId, callTimeoutMs = effBudgetMs)
                        activeRuns[runKey] = qjs to deferred
                        runCatching {
                            val settingsJson = readModuleSettings(moduleFile).toString()
                            qjs.evaluate<Any?>(
                                "globalThis.__soraSettings = " + JSONObject.quote(settingsJson) + ";" +
                                    "globalThis.getSetting = function (k, d) { try { var o = JSON.parse(globalThis.__soraSettings || '{}'); var v = o[k]; return (v === undefined || v === null) ? d : v; } catch (e) { return d; } };",
                                "sora-settings.js",
                                false,
                            )
                        }
                        qjs.evaluateCached(
                            "sora/v2/$providerId/${source.hashCode()}",
                            source,
                        )
                        qjs.evaluate<Any?>(
                            "__soraCall(${quote(fnName)}, ${quote(argsJson)});\n;void 0;",
                            "sora-call.js",
                            false,
                        )
                        val deadline = System.currentTimeMillis() + effBudgetMs
                        var idleRounds = 0
                        var idleBail = false
                        while (!deferred.isCompleted && System.currentTimeMillis() < deadline) {
                            val next = qjs.evaluate<Any?>("__soraFireTimer()", "sora-timer.js", false)
                            if (deferred.isCompleted) break
                            val wait = (next as? Number)?.toLong() ?: -1L
                            val busy = inFlight.get() > 0
                            when {
                                busy -> {
                                    idleRounds = 0
                                    delay(if (wait >= 1 && wait <= 40) wait else 8)
                                }
                                wait > 0 -> {
                                    idleRounds = 0
                                    delay(wait.coerceAtMost(TIMER_MAX_WAIT_MS))
                                }
                                wait == 0L -> {
                                    idleRounds = 0
                                    delay(1)
                                }
                                else -> {
                                    idleRounds++
                                    if (idleRounds >= 6) {
                                        idleBail = true
                                        break
                                    }
                                    delay(12)
                                }
                            }
                        }
                        if (deferred.isCompleted) deferred.await()
                        else if (idleBail) {
                            "{\"ok\":false,\"error\":${quote("the module stopped responding before it could finish")}}"
                        } else {
                            "{\"ok\":false,\"error\":${quote("timed out after ${effBudgetMs / 1000}s")}}"
                        }
                    } catch (e: Throwable) {
                        if (deferred.isCompleted) deferred.await()
                        else "{\"ok\":false,\"error\":${quote(e.message ?: e.javaClass.simpleName)}}"
                    } finally {
                        activeRuns.remove(runKey)
                        runCatching { qjs?.close() }
                    }
                }
            } ?: "{\"ok\":false,\"error\":${quote("timed out after ${effBudgetMs / 1000}s")}}"
        }
    }

    // ---- public API ----

    // AnymeX parity: SoraSourceMethods calls searchResults(query, page, filters).
    // Modules that read the page/filters args misbehave under a 1-arg call.
    suspend fun search(moduleFile: File, providerId: String, keyword: String, page: Int = 1): String =
        run(moduleFile, providerId, "searchResults", "[" + JSONObject.quote(keyword) + ", " + page.coerceAtLeast(1) + ", []]", CATALOG_TIMEOUT_MS)

    suspend fun details(moduleFile: File, providerId: String, url: String): String =
        run(moduleFile, providerId, "extractDetails", "[${quote(url)}]", CATALOG_TIMEOUT_MS)

    suspend fun episodes(moduleFile: File, providerId: String, url: String): String =
        run(moduleFile, providerId, "extractEpisodes", "[${quote(url)}]", CATALOG_TIMEOUT_MS)

    suspend fun streams(moduleFile: File, providerId: String, url: String): String =
        run(moduleFile, providerId, "extractStreamUrl", "[${quote(url)}]", STREAM_TIMEOUT_MS)

    suspend fun moduleSettings(moduleFile: File): String = withContext(Dispatchers.Default) {
        if (!moduleFile.exists()) return@withContext "[]"
        val source = runCatching { moduleFile.readText() }.getOrNull()
        if (source.isNullOrBlank()) return@withContext "[]"
        var qjs: QuickJs? = null
        try {
            val deferred = CompletableDeferred<String>()
            qjs = createEngine(deferred, AtomicInteger(0))
            qjs.evaluationTimeoutMillis = VALIDATE_TIMEOUT_MS
            qjs.evaluate<Any?>(source, "sora-settings-src.js", false)
            val raw = qjs.evaluate<Any?>(
                "(function () {" +
                    " try {" +
                    "  if (typeof globalThis.getSettings === 'function') return JSON.stringify(globalThis.getSettings() || []);" +
                    "  if (globalThis.settings && typeof globalThis.settings === 'object') return JSON.stringify(globalThis.settings);" +
                    "  return '[]';" +
                    " } catch (e) { return '[]'; } })();",
                "sora-settings-list.js",
                false,
            )?.toString() ?: "[]"
            normalizeSettings(raw, moduleFile)
        } catch (e: Throwable) {
            "[]"
        } finally {
            runCatching { qjs?.close() }
        }
    }

    private fun normalizeSettings(raw: String, moduleFile: File): String {
        val stored = readModuleSettings(moduleFile)
        val arr = runCatching { JSONArray(raw) }.getOrNull()
        if (arr != null) {
            val out = JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val key = o.optString("key").trim()
                if (key.isEmpty()) continue
                val d = JSONObject(o.toString())
                if (d.optString("type").isBlank()) d.put("type", "edit_text")
                applyStored(d, key, stored)
                out.put(d)
            }
            return out.toString()
        }
        val obj = runCatching { JSONObject(raw) }.getOrNull() ?: return "[]"
        val out = JSONArray()
        val keyIter = obj.keys()
        while (keyIter.hasNext()) {
            val key = keyIter.next()
            val v = obj.opt(key) ?: continue
            val d = if (v is JSONObject) JSONObject(v.toString()) else JSONObject()
            d.put("key", key)
            if (d.optString("type").isBlank()) {
                val kind = if (v is Boolean) "switch" else if (v is JSONArray) "multi_select" else "edit_text"
                d.put("type", kind)
            }
            applyStored(d, key, stored)
            out.put(d)
        }
        return out.toString()
    }

    private fun applyStored(d: JSONObject, key: String, stored: JSONObject) {
        if (!stored.has(key)) return
        when (d.optString("type")) {
            "switch", "checkBox" -> d.put("value", stored.optBoolean(key, d.optBoolean("value", false)))
            "multi_select" -> d.put("values", stored.optJSONArray(key) ?: d.optJSONArray("values") ?: JSONArray())
            else -> d.put("value", stored.optString(key, d.optString("value")))
        }
    }

    fun readModuleSettings(moduleFile: File): JSONObject = runCatching {
        JSONObject(File(moduleFile.parentFile, "kv.json").takeIf { it.exists() }?.readText() ?: "{}")
    }.getOrDefault(JSONObject())

    fun setModuleSetting(moduleFile: File, key: String, rawJson: String) {
        if (key.isBlank()) return
        val file = File(moduleFile.parentFile, "kv.json")
        val obj = readModuleSettings(moduleFile)
        runCatching {
            if (rawJson.isEmpty()) obj.remove(key)
            else obj.put(key, org.json.JSONTokener(rawJson).nextValue())
        }
        runCatching {
            file.parentFile?.mkdirs()
            file.writeText(obj.toString())
        }
    }

    fun warm(moduleFile: File, providerId: String) {
        val src = runCatching { moduleFile.takeIf { it.exists() }?.readText() }.getOrNull()
        if (src.isNullOrBlank()) return
        val key = "sora/v2/" + providerId + "/" + src.hashCode()
        if (bytecodeCache.containsKey(key)) return
        runCatching {
            val qjs = QuickJs.create(jobDispatcher = Dispatchers.Default)
            try {
                qjs.evaluationTimeoutMillis = VALIDATE_TIMEOUT_MS
                runCatching { qjs.compile(src, key, false) }.getOrNull()?.also { bytecodeCache[key] = it }
            } finally {
                runCatching { qjs.close() }
            }
        }
    }

    /** First fn that answers OK wins (manga + novel modules rename entry
     *  points across builds). */
    private suspend fun runFirstOk(
        moduleFile: File,
        providerId: String,
        names: List<String>,
        arg: String,
        budgetMs: Long,
    ): String {
        var last = ""
        for (n in names) {
            val payload = run(moduleFile, providerId, n, "[" + quote(arg) + "]", budgetMs)
            if (runCatching { org.json.JSONObject(payload) }.getOrNull()?.optBoolean("ok", false) == true) return payload
            last = payload
        }
        return last.ifBlank { "{\"ok\":false,\"error\":\"no entry point\"}" }
    }

    /** Manga chapters: kanzen {en: [[num, [{id, title, chapter}]]]}. */
    suspend fun mangaChapters(moduleFile: File, providerId: String, url: String): String =
        runFirstOk(moduleFile, providerId, listOf("extractChapters", "getChapters"), url, CATALOG_TIMEOUT_MS)

    /** Manga pages: raw [imageUrl, ...]. */
    suspend fun mangaImages(moduleFile: File, providerId: String, chapterUrl: String): String =
        runFirstOk(moduleFile, providerId, listOf("extractImages", "getChapterImages"), chapterUrl, CATALOG_TIMEOUT_MS)

    /** Novel chapter HTML. */
    suspend fun novelText(moduleFile: File, providerId: String, url: String): String =
        run(moduleFile, providerId, "extractText", "[" + quote(url) + "]", CATALOG_TIMEOUT_MS)

    suspend fun validate(context: Context, source: String): String =
        withContext(Dispatchers.Default) {
            var qjs: QuickJs? = null
            try {
                val deferred = CompletableDeferred<String>()
                qjs = createEngine(deferred, AtomicInteger(0))
                qjs.evaluationTimeoutMillis = VALIDATE_TIMEOUT_MS
                qjs.evaluate<Any?>(source, "sora-validate-src.js", false)
                val verdict = qjs.evaluate<Any?>(
                    "(function () {" +
                        " var f = ['searchResults','extractDetails','extractEpisodes','extractStreamUrl'];" +
" var mg = ['searchResults','extractDetails','extractChapters','extractImages'];" +
" var nv = ['searchResults','extractDetails','extractChapters','extractText'];" +
" function hasAll(a) { for (var j = 0; j < a.length; j++) {" +
"  if (typeof globalThis[a[j]] !== 'function') return false; } return true; }" +
                        " if (hasAll(f) || hasAll(mg) || hasAll(nv)) return 'OK';" +
                        "  for (var i = 0; i < f.length; i++) {" +
                        "  if (typeof globalThis[f[i]] !== 'function') return 'NO'; }" +
                        " return 'OK'; })();",
                    "sora-validate.js",
                    false,
                )?.toString()?.trim()
                verdict?.takeIf { it.isNotBlank() } ?: "NO"
            } catch (e: Throwable) {
                "ERR: ${e.message ?: e.javaClass.simpleName}".take(300)
            } finally {
                runCatching { qjs?.close() }
            }
        }

    // ---- fetch bridge ----

    private sealed class Fetched {
        class Ok(
            val status: Int,
            val message: String,
            val finalUrl: String,
            val headers: Map<String, String>,
            val bytes: ByteArray,
        ) : Fetched()

        class Failure(val reason: String) : Fetched()
    }

    suspend fun bridgeFetchAsync(
        url: String,
        method: String,
        headersJson: String,
        body: String,
        followRedirects: Boolean,
        providerId: String = "",
    ): String {
        val started = System.currentTimeMillis()
        val m = method.uppercase()
        val request = try {
            buildFetchRequest(url, m, headersJson, body)
        } catch (t: Throwable) {
            return failureJson(url, t.message ?: "bad request")
        }
        val fetchTimeoutMs = effectiveTimeoutMs(providerId, FETCH_TIMEOUT_MS)
        val fetched = withTimeoutOrNull(fetchTimeoutMs) { executeFetch(request, followRedirects) }
        if (fetched == null) {
            return failureJson(url, "fetch timed out")
        }
        return when (fetched) {
            is Fetched.Ok -> okFetchJson(url, m, started, fetched)
            is Fetched.Failure -> failureJson(url, fetched.reason)
        }
    }

    private suspend fun executeFetch(request: Request, followRedirects: Boolean): Fetched =
        suspendCancellableCoroutine { cont ->
            val call = clientFor(followRedirects).newCall(request)
            activeHttpCalls[call] = true
            cont.invokeOnCancellation {
                activeHttpCalls.remove(call)
                runCatching { call.cancel() }
            }
            runCatching {
                call.enqueue(object : Callback {
                    override fun onFailure(call: Call, e: IOException) {
                        activeHttpCalls.remove(call)
                        if (!cont.isCancelled) cont.resume(Fetched.Failure(e.message ?: e.javaClass.simpleName))
                    }

                    override fun onResponse(call: Call, response: Response) {
                        activeHttpCalls.remove(call)
                        val outcome = try {
                            val bytes = response.body?.bytes() ?: ByteArray(0)
                            Fetched.Ok(
                                status = response.code,
                                message = response.message,
                                finalUrl = response.request.url.toString(),
                                headers = lowerHeaders(response.headers),
                                bytes = bytes,
                            )
                        } catch (t: Throwable) {
                            Fetched.Failure(t.message ?: t.javaClass.simpleName)
                        } finally {
                            runCatching { response.close() }
                        }
                        if (!cont.isCancelled) cont.resume(outcome)
                    }
                })
            }.onFailure { t ->
                activeHttpCalls.remove(call)
                if (!cont.isCancelled) cont.resume(Fetched.Failure(t.message ?: t.javaClass.simpleName))
            }
        }

    private fun lowerHeaders(headers: okhttp3.Headers): Map<String, String> {
        val out = LinkedHashMap<String, String>()
        for (name in headers.names()) {
            val key = name.lowercase()
            if (out.containsKey(key)) continue
            out[key] = headers.values(name).joinToString(", ")
        }
        return out
    }

    private fun buildFetchRequest(
        url: String,
        method: String,
        headersJson: String,
        body: String,
    ): Request {
        val builder = Request.Builder().url(url).header("User-Agent", com.hikari.app.net.Http.UA)
        val h = runCatching { JSONObject(headersJson) }.getOrNull()
        if (h != null) {
            h.keys().forEach { k ->
                if (k.equals("Accept-Encoding", ignoreCase = true)) return@forEach
                val v = runCatching { h.getString(k) }.getOrNull() ?: return@forEach
                if (v.isBlank()) return@forEach
                runCatching { builder.header(k, v) }
            }
        }
        if (body.isNotEmpty() && (method == "POST" || method == "PUT" || method == "PATCH")) {
            val type = if (h != null && h.has("Content-Type")) h.getString("Content-Type")
            else "application/x-www-form-urlencoded; charset=utf-8"
            builder.method(method, okhttp3.RequestBody.create(type.toMediaTypeOrNull(), body))
        } else {
            builder.method(if (method == "HEAD") "HEAD" else "GET", null)
        }
        return builder.build()
    }

    private fun okFetchJson(url: String, method: String, started: Long, ok: Fetched.Ok): String {
        val out = JSONObject()
        out.put("ok", ok.status in 200..299)
        out.put("status", ok.status)
        out.put("statusText", ok.message)
        out.put("url", ok.finalUrl)
        val hdrs = JSONObject()
        ok.headers.forEach { (k, v) -> runCatching { hdrs.put(k, v) } }
        out.put("headers", hdrs)
        val charset = runCatching {
            val enc = (ok.headers["content-type"] ?: "").substringAfter("charset=", "").trim().trim('"')
            if (enc.isEmpty()) Charsets.UTF_8 else Charset.forName(enc)
        }.getOrNull() ?: Charsets.UTF_8
        out.put("body", String(ok.bytes, charset))
        out.put("bodyBase64", android.util.Base64.encodeToString(ok.bytes, android.util.Base64.NO_WRAP))
        out.put("ms", System.currentTimeMillis() - started)
        return out.toString()
    }

    private fun failureJson(url: String, reason: String): String =
        "{\"ok\":false,\"status\":0,\"statusText\":" + quote(reason) +
            ",\"url\":" + quote(url) +
            ",\"headers\":{},\"body\":\"\",\"bodyBase64\":\"\"}"

    fun bridgeFetch(
        url: String,
        method: String,
        headersJson: String,
        body: String,
        followRedirects: Boolean,
    ): String = runBlocking { bridgeFetchAsync(url, method, headersJson, body, followRedirects) }

    private fun hostOf(url: String): String =
        runCatching { java.net.URI(url).host ?: url.take(48) }.getOrDefault(url.take(48))
}
