package com.hikari.app.net

import com.hikari.app.HikariApp
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import okhttp3.Call
import okhttp3.Callback
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.io.IOException
import java.util.concurrent.TimeUnit

object Http {

    const val UA =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/149.0.0.0 Safari/537.36"

    const val NUVIO_UA = "NuvioTV/1.0"

    /** Same current-Chrome fingerprint the WebView uses so probes and the site
     *  agree on what browser is "visiting" (Cloudflare checks consistency). */
    const val WEBVIEW_UA = UA

    /** Shared base client (internal: HikariPageSource derives its plain
     *  timeout-tuned client from it). Initialized by [init] at app start. */
    internal lateinit var client: OkHttpClient

    /** Same tuning, WITHOUT the Cloudflare interceptor — see [getQuiet]. */
    private lateinit var quietClient: OkHttpClient

    /** Evict idle pooled sockets from both HTTP clients on memory pressure. */
    fun evictIdleConnections() {
        if (::client.isInitialized) runCatching { client.connectionPool.evictAll() }
        if (::quietClient.isInitialized) runCatching { quietClient.connectionPool.evictAll() }
    }

    fun init() {
        // Bulk manga downloads (and provider races) need more than OkHttp's
        // default 5 connections per host; otherwise dozens of parallel page
        // requests (and manga images on one CDN host) just queue.
        val dispatcher = okhttp3.Dispatcher().apply {
            maxRequests = 192
            maxRequestsPerHost = 48
        }
        client = OkHttpClient.Builder()
            .dispatcher(dispatcher)
            .followRedirects(true)
            .followSslRedirects(true)
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val customUa = runCatching { com.hikari.app.customization.HikariCustomStore.effectiveUserAgent() }.getOrNull()
                val req = if (!customUa.isNullOrBlank()) {
                    chain.request().newBuilder().header("User-Agent", customUa).build()
                } else chain.request()
                chain.proceed(req)
            }
            .addInterceptor { chain -> CloudflareVerifier.intercept(chain) }
            .proxySelector(object : java.net.ProxySelector() {
                override fun select(uri: java.net.URI?): List<java.net.Proxy> {
                    val c = runCatching { com.hikari.app.customization.HikariCustomStore.current() }.getOrNull()
                    if (c != null && c.netProxyEnabled && c.netProxyHost.isNotBlank()) {
                        val type = if (c.netProxyProtocol == com.hikari.app.customization.ProxyProtocolMode.SOCKS5) {
                            java.net.Proxy.Type.SOCKS
                        } else java.net.Proxy.Type.HTTP
                        return listOf(java.net.Proxy(type, java.net.InetSocketAddress(c.netProxyHost, c.netProxyPort)))
                    }
                    return listOf(java.net.Proxy.NO_PROXY)
                }
                override fun connectFailed(uri: java.net.URI?, sa: java.net.SocketAddress?, ioe: java.io.IOException?) {}
            })
            .proxyAuthenticator { _, response ->
                val c = runCatching { com.hikari.app.customization.HikariCustomStore.current() }.getOrNull()
                if (c != null && c.netProxyEnabled && c.netProxyUser.isNotBlank()) {
                    val cred = okhttp3.Credentials.basic(c.netProxyUser, c.netProxyPass)
                    response.request.newBuilder().header("Proxy-Authorization", cred).build()
                } else null
            }
            .dns(DohDns)
            .build()
        quietClient = OkHttpClient.Builder()
            .dispatcher(okhttp3.Dispatcher().apply {
                maxRequests = 192
                maxRequestsPerHost = 48
            })
            .followRedirects(true)
            .followSslRedirects(true)
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .dns(DohDns)
            .build()
    }

    /** Reads a text body with clone mirroring: HTML fetched from a clone's
     *  new host reads as the old host, so extensions whose parse patterns
     *  name the old domain keep matching (see CloneHosts). */
    private fun mirroredText(originalUrl: String, resp: Response): String? {
        val text = resp.body?.string() ?: return null
        return com.hikari.app.data.CloneHosts.mirrorResponseBody(
            originalUrl,
            resp.request.url.toString(),
            resp.header("Content-Type"),
            text,
        )
    }

    private fun buildQuietRequest(url: String, headers: Map<String, String>): Request {
        // Clone-site host moves (see CloneHosts): scrape the new host.
        val eff = com.hikari.app.data.CloneHosts.rewriteGlobal(url) ?: url
        val builder = Request.Builder().url(eff).header("User-Agent", UA)
        headers.forEach { (k, v) -> builder.header(k, v) }
        // Prmovies 403 fix: probes and the safety-net fallback use getQuiet,
        // which bypassed the Cloudflare interceptor — so they never sent the
        // cf_clearance the Verify WebView earned. Attach it here too, under the
        // WebView UA the clearance was minted for (wrong UA gets rejected).
        if (builder.build().header("Cookie") == null) {
            runCatching { CloudflareVerifier.clearanceFor(eff) }
                .getOrNull()?.let {
                    builder.header("Cookie", it)
                    if (it.contains("cf_clearance")) {
                        val ua = runCatching { HikariApp.instance.effectiveWebViewUa() }
                            .getOrNull()?.takeIf { u -> u.isNotBlank() } ?: WEBVIEW_UA
                        builder.header("User-Agent", ua)
                    }
                }
        }
        return builder.build()
    }

    fun getQuiet(url: String, headers: Map<String, String> = emptyMap()): Response =
        quietClient.newCall(buildQuietRequest(url, headers)).execute()

    /** [getQuiet] with a HARD whole-call timeout. Probes of dead/slow hosts
     *  otherwise block a thread for the full 20s connect + 30s read socket
     *  timeouts (coroutine withTimeoutOrNull cannot interrupt a blocking
     *  read), which is what made server resolution hang 30-45s. */
    fun getQuietTimed(url: String, headers: Map<String, String> = emptyMap(), timeoutSec: Int = 8): Response {
        val t = timeoutSec.coerceIn(3, 30)
        val timed = quietClient.newBuilder()
            .connectTimeout(minOf(10, t).toLong(), TimeUnit.SECONDS)
            .readTimeout(t.toLong(), TimeUnit.SECONDS)
            .callTimeout(t.toLong(), TimeUnit.SECONDS)
            .writeTimeout(t.toLong(), TimeUnit.SECONDS)
            .build()
        return timed.newCall(buildQuietRequest(url, headers)).execute()
    }

    /** [getQuiet] as text, null for any non-2xx (so a guessed page URL that
     *  does not exist is simply "nothing found"). */
    fun getStringQuiet(url: String, headers: Map<String, String> = emptyMap()): String? =
        try {
            getQuiet(url, headers).use { if (it.isSuccessful) mirroredText(url, it) else null }
        } catch (e: Exception) {
            null
        }

    fun getStringQuietTimed(
        url: String,
        headers: Map<String, String> = emptyMap(),
        timeoutSec: Int = 8,
    ): String? =
        try {
            getQuietTimed(url, headers, timeoutSec).use {
                if (it.isSuccessful) mirroredText(url, it) else null
            }
        } catch (e: Exception) {
            null
        }

    /** Like [getStringQuietTimed], but also returns the FINAL url after
     *  redirects — how a site that moved domains (old .farm answering at the
     *  new .institute) is detected and learned. */
    fun getStringQuietTimedFinal(
        url: String,
        headers: Map<String, String> = emptyMap(),
        timeoutSec: Int = 8,
    ): Pair<String, String?>? =
        try {
            getQuietTimed(url, headers, timeoutSec).use {
                if (it.isSuccessful) {
                    val finalUrl = it.request.url.toString()
                    mirroredText(url, it)?.let { text -> text to finalUrl }
                } else null
            }
        } catch (e: Exception) {
            null
        }

    fun get(url: String, headers: Map<String, String> = emptyMap()): Response {
        // Clone-site host moves (see CloneHosts): scrape the new host.
        val eff = com.hikari.app.data.CloneHosts.rewriteGlobal(url) ?: url
        val builder = Request.Builder().url(eff).header("User-Agent", UA)
        headers.forEach { (k, v) -> builder.header(k, v) }
        return client.newCall(builder.build()).execute()
    }

    fun post(
        url: String,
        body: String,
        headers: Map<String, String> = emptyMap(),
        contentType: String = "application/json; charset=utf-8",
    ): Response {
        val eff = com.hikari.app.data.CloneHosts.rewriteGlobal(url) ?: url
        val builder = Request.Builder()
            .url(eff)
            .header("User-Agent", UA)
            .post(body.toRequestBody(contentType.toMediaType()))
        headers.forEach { (k, v) -> builder.header(k, v) }
        return client.newCall(builder.build()).execute()
    }

    fun request(
        method: String,
        url: String,
        body: String? = null,
        headers: Map<String, String> = emptyMap(),
        contentType: String = "application/json; charset=utf-8",
    ): Response {
        if (method.equals("GET", ignoreCase = true) && body == null) return get(url, headers)
        val eff = com.hikari.app.data.CloneHosts.rewriteGlobal(url) ?: url
        val builder = Request.Builder().url(eff).header("User-Agent", UA)
        builder.method(
            method,
            (body ?: "").toRequestBody(contentType.toMediaType()),
        )
        headers.forEach { (k, v) -> builder.header(k, v) }
        return client.newCall(builder.build()).execute()
    }

    fun postString(
        url: String,
        body: String,
        headers: Map<String, String> = emptyMap(),
        contentType: String = "application/json; charset=utf-8",
    ): String? = try {
        post(url, body, headers, contentType).use { if (it.isSuccessful) mirroredText(url, it) else null }
    } catch (e: Exception) {
        null
    }

    fun postStringQuiet(
        url: String,
        body: String,
        headers: Map<String, String> = emptyMap(),
        contentType: String = "application/json; charset=utf-8",
    ): String? = try {
        val eff = com.hikari.app.data.CloneHosts.rewriteGlobal(url) ?: url
        val builder = Request.Builder()
            .url(eff)
            .header("User-Agent", UA)
            .post(body.toRequestBody(contentType.toMediaType()))
        headers.forEach { (k, v) -> builder.header(k, v) }
        quietClient.newCall(builder.build()).execute()
            .use { if (it.isSuccessful) mirroredText(url, it) else null }
    } catch (e: Exception) {
        null
    }

    fun getString(url: String, headers: Map<String, String> = emptyMap()): String? =
        try {
            get(url, headers).use { if (it.isSuccessful) mirroredText(url, it) else null }
        } catch (e: Exception) {
            null
        }

    fun getBytes(url: String, headers: Map<String, String> = emptyMap()): ByteArray? =
        try {
            get(url, headers).use { if (it.isSuccessful) it.body?.bytes() else null }
        } catch (e: Exception) {
            null
        }

    /**
     * Streams a download to [dest], reporting (downloadedBytes, totalBytes) through
     * [onProgress] on each chunk. totalBytes is -1 when unknown. Returns true on success.
     */
    fun downloadTo(
        url: String,
        dest: java.io.File,
        headers: Map<String, String> = emptyMap(),
        onProgress: ((Long, Long) -> Unit)? = null,
    ): Boolean = try {
        get(url, headers).use { resp ->
            if (!resp.isSuccessful) return false
            val body = resp.body ?: return false
            val total = body.contentLength()
            dest.parentFile?.mkdirs()
            body.byteStream().use { input ->
                dest.outputStream().use { output ->
                    val buf = ByteArray(64 * 1024)
                    var done = 0L
                    while (true) {
                        val n = input.read(buf)
                        if (n < 0) break
                        output.write(buf, 0, n)
                        done += n
                        onProgress?.invoke(done, total)
                    }
                }
            }
            true
        }
    } catch (e: Exception) {
        dest.delete()
        false
    }

    fun getStringStrict(
        url: String,
        headers: Map<String, String> = emptyMap(),
        readTimeoutSec: Long = 30,
    ): Result<String> =
        try {
            val call = clientFor(readTimeoutSec)
            // Clone-site host moves (see CloneHosts): scrape the new host.
            val eff = com.hikari.app.data.CloneHosts.rewriteGlobal(url) ?: url
            val builder = Request.Builder().url(eff).header("User-Agent", UA)
            headers.forEach { (k, v) -> builder.header(k, v) }
            call.newCall(builder.build()).execute().use { r ->
                if (r.isSuccessful) Result.success(mirroredText(url, r) ?: "")
                else Result.failure(Exception("HTTP ${r.code} for $url"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }

    private fun clientFor(readTimeoutSec: Long): OkHttpClient =
        if (readTimeoutSec <= 30) client
        else client.newBuilder().readTimeout(readTimeoutSec, TimeUnit.SECONDS).build()

    private val GITHUB_RAW =
        Regex("^https://raw\\.githubusercontent\\.com/([^/]+)/([^/]+)/([^/]+)/(.+)$")

    /**
     * URL + a jsDelivr CDN mirror (global CDN, reachable where GitHub raw often isn't),
     * each retried once. Returns the first success or the last failure.
     */
    private fun urlVariants(url: String): List<String> {
        val variants = mutableListOf(url)
        GITHUB_RAW.matchEntire(url)?.let { m ->
            val user = m.groupValues[1]
            val repo = m.groupValues[2]
            val branch = m.groupValues[3]
            val path = m.groupValues[4]
            variants.add("https://cdn.jsdelivr.net/gh/$user/$repo@$branch/$path")
        }
        return variants
    }

    fun fetchStringRobust(
        url: String,
        headers: Map<String, String> = emptyMap(),
        readTimeoutSec: Long = 30,
    ): Result<String> {
        var last: Throwable = Exception("Failed to fetch $url")
        for (u in urlVariants(url)) {
            for (attempt in 0 until 2) {
                val r = getStringStrict(u, headers, readTimeoutSec)
                if (r.isSuccess) return r
                r.exceptionOrNull()?.let { last = it }
                try {
                    Thread.sleep(300L)
                } catch (e: InterruptedException) {
                    break
                }
            }
        }
        return Result.failure(last)
    }

    fun fetchBytesRobust(url: String, headers: Map<String, String> = emptyMap()): ByteArray? {
        for (u in urlVariants(url)) {
            for (attempt in 0 until 2) {
                val b = getBytes(u, headers)
                if (b != null) return b
                try {
                    Thread.sleep(300L)
                } catch (e: InterruptedException) {
                    break
                }
            }
        }
        return null
    }

    suspend fun fetchBytesCancellable(
        url: String,
        headers: Map<String, String> = emptyMap(),
        readTimeoutSec: Long = 30,
        callTimeoutSec: Long = 300,
    ): ByteArray? {
        for (variant in urlVariants(url)) {
            for (attempt in 0 until 2) {
                val outcome = downloadCancellableOne(variant, headers, readTimeoutSec, callTimeoutSec)
                outcome.getOrNull()?.let { return it }
                delay(300L)
            }
        }
        return null
    }

    suspend fun downloadBytesCancellable(
        url: String,
        headers: Map<String, String> = emptyMap(),
        readTimeoutSec: Long = 60,
        callTimeoutSec: Long = 300,
    ): Result<ByteArray> {
        var last: Throwable = Exception("the file could not be downloaded")
        for (variant in urlVariants(url)) {
            for (attempt in 0 until 2) {
                val outcome = downloadCancellableOne(variant, headers, readTimeoutSec, callTimeoutSec)
                outcome.getOrNull()?.let { return Result.success(it) }
                outcome.exceptionOrNull()?.let { last = it }
                // A failed attempt against a wrong spelling is worth retrying once;
                // a failure that is already a described HTTP status is not.
                if (outcome.exceptionOrNull()?.message?.startsWith("HTTP ") == true) break
                delay(300L)
            }
        }
        return Result.failure(last)
    }

    /** One enqueued download, cancelled if the coroutine is. */
    private suspend fun downloadCancellableOne(
        url: String,
        headers: Map<String, String>,
        readTimeoutSec: Long,
        callTimeoutSec: Long,
    ): Result<ByteArray> = suspendCancellableCoroutine { cont ->
        val perCall = client.newBuilder()
            .readTimeout(readTimeoutSec, TimeUnit.SECONDS)
            .callTimeout(callTimeoutSec, TimeUnit.SECONDS)
            .build()
        val builder = Request.Builder().url(url).header("User-Agent", UA)
        headers.forEach { (k, v) -> builder.header(k, v) }
        val call = perCall.newCall(builder.build())
        // Cancelling the coroutine cancels the HTTP CALL: an install that hits its
        // 20-second cap stops downloading rather than running on in the background.
        cont.invokeOnCancellation { runCatching { call.cancel() } }
        call.enqueue(object : Callback {
            override fun onFailure(c: Call, e: IOException) {
                runCatching { cont.resumeWith(Result.failure(e)) }
            }

            override fun onResponse(c: Call, resp: Response) {
                val outcome = runCatching {
                    resp.use {
                        if (!it.isSuccessful) throw Exception(describeFailure(url, it.code, false))
                        it.body?.bytes() ?: throw Exception("the server sent an empty file")
                    }
                }
                val bytes = outcome.getOrNull()
                if (bytes != null) {
                    runCatching { cont.resume(Result.success(bytes)) }
                } else {
                    val cause = outcome.exceptionOrNull() ?: Exception("the file could not be downloaded")
                    runCatching { cont.resumeWith(Result.failure(cause)) }
                }
            }
        })
    }

    fun downloadBytes(
        url: String,
        headers: Map<String, String> = emptyMap(),
        readTimeoutSec: Long = 60,
        callTimeoutSec: Long = 300,
    ): Result<ByteArray> {
        var last: Throwable = Exception("the file could not be downloaded")
        for (variant in urlVariants(url)) {
            val attempt = runCatching {
                val perCall = client.newBuilder()
                    .readTimeout(readTimeoutSec, TimeUnit.SECONDS)
                    .callTimeout(callTimeoutSec, TimeUnit.SECONDS)
                    .build()
                val builder = Request.Builder().url(variant).header("User-Agent", UA)
                headers.forEach { (k, v) -> builder.header(k, v) }
                perCall.newCall(builder.build()).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        throw Exception(describeFailure(variant, resp.code, variant != url))
                    }
                    resp.body?.bytes() ?: throw Exception("the server sent an empty file")
                }
            }
            attempt.getOrNull()?.let { return Result.success(it) }
            attempt.exceptionOrNull()?.let { last = it }
            try {
                Thread.sleep(300L)
            } catch (e: InterruptedException) {
                break
            }
        }
        return Result.failure(last)
    }

    /** One line the user can act on, for a download that did not happen. */
    private fun describeFailure(url: String, code: Int, mirrored: Boolean): String = when {
        code == 404 -> "the file is not there (HTTP 404 at ${url.substringAfter("://")})" +
            if (mirrored) " or at its jsDelivr mirror" else ""
        code == 403 -> "the host refused the request (HTTP 403)"
        code == 429 -> "the host is rate-limiting downloads right now (HTTP 429) — try again in a minute"
        code in 500..599 -> "the host failed to serve the file (HTTP $code) — try again in a minute"
        else -> "the host answered HTTP $code"
    }

    fun normalizeDriveUrl(url: String): String {
        val u = url.trim().trim('"', '\'')
        if (u.isBlank()) return u
        val id = Regex("""drive\.google\.com/(?:uc|open)\?(?:.*&)?id=([^&\s"']+)""")
            .find(u)?.groupValues?.get(1)
            ?: Regex("""drive\.google\.com/file/d/([^/\s"']+)""")
                .find(u)?.groupValues?.get(1)
        return if (id != null) {
            "https://drive.usercontent.google.com/download?id=$id&export=download&confirm=t"
        } else u
    }
}
