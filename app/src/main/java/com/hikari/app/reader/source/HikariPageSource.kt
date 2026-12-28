package com.hikari.app.reader.source

import android.util.Base64
import android.webkit.CookieManager
import android.webkit.WebSettings
import android.webkit.WebView
import com.hikari.app.HikariApp
import com.hikari.app.data.Logs
import com.hikari.app.net.Http
import eu.kanade.tachiyomi.source.model.Page
import eu.kanade.tachiyomi.source.online.HttpSource
import java.io.File
import java.io.IOException
import java.net.URI
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.ConnectionPool
import okhttp3.Dispatcher
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import kotlin.coroutines.resume

class HikariPageSource(
    override val id: String,
    override val name: String,
) : MangaSource {

    @Volatile
    var httpSource: HttpSource? = null

    private val fastClients = ConcurrentHashMap<HttpSource, OkHttpClient>()

    /** Clones the extension's own OkHttpClient (preserving ALL cookies, Cloudflare
     *  clearance, auth headers & image descrambler interceptors!) while lifting
     *  OkHttp's default 5-per-host socket cap to 16 for fast parallel chapter loading. */
    companion object {
        private val allFastPools = java.util.Collections.newSetFromMap(
            java.util.WeakHashMap<okhttp3.ConnectionPool, Boolean>(),
        )
        private val webViewFetchGate = kotlinx.coroutines.sync.Semaphore(2)
        private val extImgCounter = java.util.concurrent.atomic.AtomicInteger(0)
        private val extImgPool = java.util.concurrent.ThreadPoolExecutor(
            4,
            10,
            30L,
            TimeUnit.SECONDS,
            java.util.concurrent.LinkedBlockingQueue<Runnable>(24),
            java.util.concurrent.ThreadFactory { r ->
                Thread(r, "hikari-ext-img-${extImgCounter.incrementAndGet()}").apply { isDaemon = true }
            },
        ).apply { allowCoreThreadTimeOut(true) }

        /** Run a blocking third-party `source.getImage()` call on a shared bounded
         *  daemon pool so stalled CDNs cannot spawn unbounded OS threads. */
        internal fun submitExtImage(
            deferred: kotlinx.coroutines.CompletableDeferred<okhttp3.Response?>,
            block: suspend () -> Unit,
        ) {
            try {
                extImgPool.execute { kotlinx.coroutines.runBlocking { block() } }
            } catch (t: Throwable) {
                deferred.completeExceptionally(IOException("Extension image loader busy — try again", t))
            }
        }

        /** Evicts idle (and potentially dead post-background) sockets from every
         *  extension fastClient pool, not just Http.client/quietClient. */
        fun evictAllIdleConnections() {
            val pools = synchronized(allFastPools) { allFastPools.toList() }
            pools.forEach { pool -> runCatching { pool.evictAll() } }
        }
    }

    private fun fastClientFor(ext: HttpSource): OkHttpClient =
        fastClients.getOrPut(ext) {
            val pool = ConnectionPool(16, 5, TimeUnit.MINUTES)
            synchronized(allFastPools) { allFastPools.add(pool) }
            ext.client.newBuilder()
                .connectionPool(pool)
                .dispatcher(
                    Dispatcher().apply {
                        maxRequests = 64
                        maxRequestsPerHost = 16
                    }
                )
                .connectTimeout(7, TimeUnit.SECONDS)
                .readTimeout(14, TimeUnit.SECONDS)
                .callTimeout(20, TimeUnit.SECONDS)
                .retryOnConnectionFailure(true)
                .build()
        }

    private fun downloadFastViaExtension(
        ext: HttpSource,
        page: MangaSource.PageDescriptor,
        target: File,
    ): Boolean {
        val client = fastClientFor(ext)
        val merged = LinkedHashMap<String, String>()
        runCatching {
            ext.headers.toMultimap().forEach { (k, vals) ->
                val v = vals.firstOrNull().orEmpty()
                if (k.isNotBlank() && v.isNotBlank()) merged[k] = sanitizeHeader(v)
            }
        }
        headers[page.imageUrl].orEmpty().forEach { (k, v) ->
            if (k.isNotBlank() && v.isNotBlank()) merged[k] = sanitizeHeader(v)
        }
        if (merged.keys.none { it.equals("Referer", ignoreCase = true) }) {
            val ref = page.pageUrl.takeIf { it.startsWith("http", true) }
                ?: runCatching { ext.baseUrl.trimEnd('/') + "/" }.getOrNull()
            if (!ref.isNullOrBlank()) merged["Referer"] = sanitizeHeader(ref)
        }
        var lastReason = "unknown"
        for (attempt in 0 until 2) {
            val rb = Request.Builder().url(page.imageUrl)
            merged.forEach { (k, v) ->
                if (!k.equals("Host", true) && !k.equals("Content-Length", true)) {
                    runCatching { rb.header(k, v) }
                }
            }
            if (attempt == 1 && page.pageUrl.startsWith("http", true)) {
                runCatching { rb.header("Referer", sanitizeHeader(page.pageUrl)) }
            }
            val res = try {
                client.newCall(rb.build()).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        return@use false to "HTTP ${resp.code}"
                    }
                    val body = resp.body ?: return@use false to "empty body (HTTP ${resp.code})"
                    val ct = resp.header("Content-Type").orEmpty().lowercase()
                    if (ct.startsWith("text/") || ct.contains("json") || ct.contains("html")) {
                        return@use false to "non-image ($ct, HTTP ${resp.code})"
                    }
                    target.parentFile?.mkdirs()
                    body.byteStream().use { input ->
                        target.outputStream().use { out -> input.copyTo(out) }
                    }
                    if (!looksLikeImageFile(target)) {
                        val sz = target.length()
                        target.delete()
                        false to "invalid image bytes (${sz}B, ct=${ct.ifBlank { "-" }})"
                    } else {
                        true to "OK"
                    }
                }
            } catch (t: Throwable) {
                false to "${t.javaClass.simpleName}: ${t.message?.take(60)}"
            }
            if (res.first) return true
            lastReason = res.second
            target.delete()
        }
        Logs.traceSampledEvery("MangaPage", "fast-fail:${originOf(page.imageUrl).orEmpty()}", 8L) {
            "fast extension fetch failed ($lastReason) url=${Logs.safeUrl(page.imageUrl)}"
        }
        return false
    }

    override suspend fun downloadPageImage(page: MangaSource.PageDescriptor, target: File): File =
        withContext(Dispatchers.IO) {
            // Offline chapters carry the local file as the image URL (see
            // MangaOffline): serve it straight from disk, no network.
            val local = File(page.imageUrl)
            if (!page.imageUrl.startsWith("http") && local.isFile) {
                target.parentFile?.mkdirs()
                local.copyTo(target, overwrite = true)
                return@withContext target
            }
            val ext = httpSource
            if (ext == null) return@withContext downloadPlain(page, target)
            // Fast path: 16-per-host pooled client preserving all extension interceptors.
            if (downloadFastViaExtension(ext, page, target)) return@withContext target
            // Fallback: extension's own getImage() for sources needing custom per-page request signing.
            // Run via a cancellable deferred so a hung third-party client cannot block the reader
            // coroutine forever, and close any late response body safely.
            val spage = Page(0, url = page.pageUrl, imageUrl = page.imageUrl)
            val lateDone = kotlinx.coroutines.CompletableDeferred<okhttp3.Response?>()
            submitExtImage(lateDone) {
                var resp: okhttp3.Response? = null
                try {
                    resp = ext.getImage(spage)
                    if (!lateDone.complete(resp)) {
                        runCatching { resp.body?.close() }
                    }
                } catch (t: Throwable) {
                    runCatching { resp?.body?.close() }
                    lateDone.completeExceptionally(t)
                }
            }
            val response = withTimeoutOrNull(20_000L) { lateDone.await() }
                ?: throw IOException("Timed out fetching page image for ${page.imageUrl.take(80)}")
            val body = response.body
                ?: throw IOException("Empty image body for ${page.imageUrl.take(80)}")
            try {
                if (!response.isSuccessful) {
                    throw IOException("HTTP ${response.code} for ${page.imageUrl.take(80)}")
                }
                target.parentFile?.mkdirs()
                body.byteStream().use { input ->
                    target.outputStream().use { out -> input.copyTo(out) }
                }
                if (!looksLikeImageFile(target)) {
                    val sz = target.length()
                    target.delete()
                    throw IOException("Invalid image bytes (${sz}B) for ${page.imageUrl.take(80)}")
                }
            } finally {
                body.close()
            }
            target
        }

    private fun sanitizeHeader(raw: String): String {
        val sb = StringBuilder(raw.length)
        for (ch in raw) {
            val code = ch.code
            if (code in 0x20..0x7E) sb.append(ch)
            else if (code != 0x0A && code != 0x0D) {
                for (b in ch.toString().toByteArray(Charsets.UTF_8)) {
                    sb.append('%')
                    sb.append("0123456789ABCDEF"[(b.toInt() ushr 4) and 0xF])
                    sb.append("0123456789ABCDEF"[b.toInt() and 0xF])
                }
            }
        }
        return sb.toString()
    }

    private val plainClient: OkHttpClient by lazy {
        Http.client.newBuilder()
            .followRedirects(true)
            .followSslRedirects(true)
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .callTimeout(30, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }

    private fun originOf(url: String): String? = runCatching {
        val u = URI(url)
        val scheme = u.scheme?.takeIf { it.isNotBlank() } ?: return@runCatching null
        val host = u.host?.takeIf { it.isNotBlank() } ?: return@runCatching null
        val port = if (u.port > 0 && u.port != 80 && u.port != 443) ":${u.port}" else ""
        "$scheme://$host$port"
    }.getOrNull()

    private fun mergeWebViewCookies(existing: String?, vararg urls: String?): String? {
        val jar = LinkedHashMap<String, String>()
        fun addRaw(raw: String?) {
            if (raw.isNullOrBlank()) return
            for (part in raw.split(';')) {
                val p = part.trim()
                val eq = p.indexOf('=')
                if (eq > 0) jar[p.substring(0, eq).trim()] = p.substring(eq + 1).trim()
            }
        }
        addRaw(existing)
        val cm = runCatching { CookieManager.getInstance() }.getOrNull()
        if (cm != null) {
            for (u in urls) {
                if (u.isNullOrBlank()) continue
                addRaw(runCatching { cm.getCookie(u) }.getOrNull())
            }
        }
        return if (jar.isEmpty()) null else jar.entries.joinToString("; ") { "${it.key}=${it.value}" }
    }

    private fun looksLikeImageFile(file: File): Boolean {
        if (!file.isFile || file.length() < 16L) return false
        val head = ByteArray(16)
        val n = runCatching { file.inputStream().use { it.read(head) } }.getOrDefault(0)
        if (n < 4) return false
        val b0 = head[0].toInt() and 0xFF
        val b1 = head[1].toInt() and 0xFF
        val b2 = head[2].toInt() and 0xFF
        val b3 = head[3].toInt() and 0xFF
        if (b0 == 0xFF && b1 == 0xD8 && b2 == 0xFF) return true // JPEG
        if (b0 == 0x89 && b1 == 0x50 && b2 == 0x4E && b3 == 0x47) return true // PNG
        if (b0 == 0x47 && b1 == 0x49 && b2 == 0x46) return true // GIF
        if (b0 == 0x42 && b1 == 0x4D) return true // BMP
        if (b0 == 0xFF && b1 == 0x0A) return true // JXL bare codestream
        if (n >= 12 &&
            head[0] == 'R'.code.toByte() && head[1] == 'I'.code.toByte() &&
            head[2] == 'F'.code.toByte() && head[3] == 'F'.code.toByte() &&
            head[8] == 'W'.code.toByte() && head[9] == 'E'.code.toByte() &&
            head[10] == 'B'.code.toByte() && head[11] == 'P'.code.toByte()
        ) return true // WebP
        if (n >= 12 &&
            head[4] == 'f'.code.toByte() && head[5] == 't'.code.toByte() &&
            head[6] == 'y'.code.toByte() && head[7] == 'p'.code.toByte()
        ) {
            val brand = String(head, 8, 4, Charsets.US_ASCII).lowercase()
            if (brand in setOf("avif", "avis", "heic", "heix", "hevc", "heim", "mif1", "msf1", "jxl ")) {
                return true
            }
        }
        // Reject obvious HTML/JSON/XML error payloads saved with HTTP 200
        val txt = String(head, 0, n, Charsets.ISO_8859_1).trimStart().lowercase()
        if (txt.startsWith("<!do") || txt.startsWith("<htm") || txt.startsWith("<xml") ||
            txt.startsWith("{") || txt.startsWith("[") || txt.startsWith("erro")
        ) return false
        return false
    }

    private fun tryDownloadViaOkHttp(
        url: String,
        target: File,
        hdrs: Map<String, String>,
    ): Pair<Boolean, String> {
        val rb = Request.Builder().url(url)
        hdrs.forEach { (k, v) ->
            if (!k.equals("Host", true) && !k.equals("Content-Length", true) && v.isNotBlank()) {
                runCatching { rb.header(k, sanitizeHeader(v)) }
            }
        }
        return try {
            plainClient.newCall(rb.build()).execute().use { resp ->
                val code = resp.code
                val ct = resp.header("Content-Type").orEmpty().lowercase()
                if (!resp.isSuccessful) {
                    return false to "HTTP $code"
                }
                if (ct.startsWith("text/") || ct.contains("json") || ct.contains("html")) {
                    return false to "non-image ($ct, HTTP $code)"
                }
                val body = resp.body ?: return false to "empty body (HTTP $code)"
                target.parentFile?.mkdirs()
                body.byteStream().use { input ->
                    target.outputStream().use { out -> input.copyTo(out) }
                }
                if (!looksLikeImageFile(target)) {
                    val sz = target.length()
                    target.delete()
                    return false to "invalid image bytes (${sz}B, ct=${ct.ifBlank { "-" }})"
                }
                true to "OK"
            }
        } catch (t: Throwable) {
            target.delete()
            false to (t.message?.take(80) ?: t.javaClass.simpleName)
        }
    }

    /** Last-resort fetch through an ephemeral WebView so hotlink/TLS/cookie-gated
     *  CDN URLs (such as extensionless image proxies) use the exact browser
     *  cookies, TLS fingerprint, and Referer context. */
    private suspend fun tryDownloadViaWebView(
        url: String,
        pageUrl: String,
        target: File,
    ): Boolean {
        val ctx = runCatching { HikariApp.instance.applicationContext }.getOrNull() ?: return false
        val origin = pageUrl.takeIf { it.startsWith("http", true) }?.let { originOf(it) }
            ?: originOf(url)
            ?: return false
        if (!webViewFetchGate.tryAcquire()) {
            // Never queue dozens of ephemeral WebViews on the main thread when a CDN blocks a whole chapter.
            return false
        }
        val b64 = try {
            withTimeoutOrNull(12_000L) {
                withContext(Dispatchers.Main) {
                    suspendCancellableCoroutine<String?> { cont ->
                    var done = false
                    var wv: WebView? = null
                    fun finish(v: String?) {
                        if (done) return
                        done = true
                        runCatching {
                            wv?.stopLoading()
                            wv?.loadUrl("about:blank")
                            wv?.destroy()
                        }
                        wv = null
                        if (cont.isActive) cont.resume(v)
                    }
                    cont.invokeOnCancellation {
                        runCatching {
                            wv?.stopLoading()
                            wv?.destroy()
                        }
                        wv = null
                    }
                    runCatching {
                        val view = WebView(ctx).apply {
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                            settings.blockNetworkImage = false
                        }
                        wv = view
                        CookieManager.getInstance().setAcceptCookie(true)
                        CookieManager.getInstance().setAcceptThirdPartyCookies(view, true)
                        val quotedUrl = JSONObject.quote(url)
                        val quotedRef = JSONObject.quote(pageUrl.takeIf { it.startsWith("http", true) } ?: "$origin/")
                        val html = """
                            <!doctype html><html><body><script>
                            (async () => {
                              try {
                                const r = await fetch($quotedUrl, { credentials: 'include', referrer: $quotedRef });
                                if (!r.ok) { window.__hikImg = 'ERR:' + r.status; return; }
                                const b = await r.blob();
                                const fr = new FileReader();
                                fr.onloadend = () => { window.__hikImg = String(fr.result || ''); };
                                fr.onerror = () => { window.__hikImg = 'ERR:read'; };
                                fr.readAsDataURL(b);
                              } catch (e) { window.__hikImg = 'ERR:' + e; }
                            })();
                            </script></body></html>
                        """.trimIndent()
                        view.loadDataWithBaseURL("$origin/", html, "text/html", "utf-8", null)
                        val handler = android.os.Handler(android.os.Looper.getMainLooper())
                        var tries = 0
                        val poll = object : Runnable {
                            override fun run() {
                                if (done) return
                                tries++
                                view.evaluateJavascript("window.__hikImg || ''") { raw ->
                                    if (done) return@evaluateJavascript
                                    val s = raw?.trim()?.let {
                                        if (it.length >= 2 && it.startsWith("\"") && it.endsWith("\"")) {
                                            runCatching { org.json.JSONTokener(it).nextValue().toString() }.getOrDefault("")
                                        } else ""
                                    }.orEmpty()
                                    if (s.startsWith("data:") && s.contains(";base64,")) {
                                        finish(s.substringAfter(";base64,"))
                                    } else if (s.startsWith("ERR:") || tries >= 40) {
                                        finish(null)
                                    } else {
                                        handler.postDelayed(this, 250L)
                                    }
                                }
                            }
                        }
                        handler.postDelayed(poll, 350L)
                    }.onFailure { finish(null) }
                    }
                }
            }
        } finally {
            webViewFetchGate.release()
        }
        if (b64 == null) return false
        return runCatching {
            val bytes = Base64.decode(b64, Base64.DEFAULT)
            target.parentFile?.mkdirs()
            target.writeBytes(bytes)
            val ok = looksLikeImageFile(target)
            if (!ok) target.delete()
            ok
        }.getOrDefault(false)
    }

    /** The fallback for a source with no `HttpSource` behind it (e.g. Universal
     *  Scraper manga sites): sends harvested WebView cookies, browser image
     *  headers, Origin + Referer, validates real image magic bytes, surfaces the
     *  actual HTTP/network error, and tries a WebView fetch fallback for
     *  hotlink- or TLS-gated extensionless image URLs. */
    private suspend fun downloadPlain(page: MangaSource.PageDescriptor, target: File): File {
        target.parentFile?.mkdirs()
        val rawHdr = headers[page.imageUrl].orEmpty()
        val baseHdr = LinkedHashMap<String, String>()
        rawHdr.forEach { (k, v) ->
            if (k.isNotBlank() && v.isNotBlank()) baseHdr[k] = sanitizeHeader(v)
        }
        val refFromPage = page.pageUrl.takeIf { it.startsWith("http", true) }
        val imgOrigin = originOf(page.imageUrl)
        val refOrigin = refFromPage?.let { originOf(it) }
        val defaultUa = runCatching { WebSettings.getDefaultUserAgent(HikariApp.instance.applicationContext) }
            .getOrNull()
            ?.takeIf { it.isNotBlank() }
            ?: "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"

        if (baseHdr.keys.none { it.equals("User-Agent", true) }) baseHdr["User-Agent"] = defaultUa
        if (baseHdr.keys.none { it.equals("Accept", true) }) {
            baseHdr["Accept"] = "image/avif,image/webp,image/apng,image/svg+xml,image/*,*/*;q=0.8"
        }
        val existingCookieKey = baseHdr.keys.firstOrNull { it.equals("Cookie", true) }
        val mergedCookies = mergeWebViewCookies(
            existingCookieKey?.let { baseHdr[it] },
            page.imageUrl,
            refFromPage,
            imgOrigin,
            refOrigin,
        )
        if (!mergedCookies.isNullOrBlank()) {
            if (existingCookieKey != null) baseHdr.remove(existingCookieKey)
            baseHdr["Cookie"] = mergedCookies
        }
        if (baseHdr.keys.none { it.equals("Referer", true) } && !refFromPage.isNullOrBlank()) {
            baseHdr["Referer"] = sanitizeHeader(refFromPage)
        }
        if (baseHdr.keys.none { it.equals("Origin", true) }) {
            (refOrigin ?: imgOrigin)?.let { baseHdr["Origin"] = sanitizeHeader(it) }
        }

        // Attempt 1: full headers + WebView cookies + Referer/Origin
        var (ok, reason) = tryDownloadViaOkHttp(page.imageUrl, target, baseHdr)
        if (ok) return target

        // Attempt 2: switch Referer/Origin to image host itself (some proxies reject cross-site Referer)
        if (!imgOrigin.isNullOrBlank()) {
            val h2 = LinkedHashMap<String, String>(baseHdr)
            h2["Referer"] = "$imgOrigin/"
            h2["Origin"] = imgOrigin
            val (ok2, reason2) = tryDownloadViaOkHttp(page.imageUrl, target, h2)
            if (ok2) return target
            reason = reason2
        }

        // Attempt 3: drop Referer/Origin completely (hotlink-stripper CDNs)
        val h3 = LinkedHashMap<String, String>()
        baseHdr.forEach { (k, v) ->
            if (!k.equals("Referer", true) && !k.equals("Origin", true)) h3[k] = v
        }
        val (ok3, reason3) = tryDownloadViaOkHttp(page.imageUrl, target, h3)
        if (ok3) return target
        reason = reason3

        // Attempt 4: WebView credentialed fetch fallback for JS/TLS-gated URLs
        if (tryDownloadViaWebView(page.imageUrl, page.pageUrl, target)) {
            Logs.log("MangaPage", "WebView fallback recovered ${page.imageUrl.take(90)}")
            return target
        }

        target.delete()
        Logs.log("MangaPage", "downloadPlain failed ($reason) url=${page.imageUrl.take(120)}")
        throw IOException("Couldn't fetch page image: $reason (${page.imageUrl.take(72)})")
    }

    /** image URL -> the headers the source asked for that page, used only by
     *  [downloadPlain]. */
    @Volatile
    private var headers: Map<String, Map<String, String>> = emptyMap()

    /** Replaces the known page headers — called when the reader's chapters change. */
    fun setHeaders(byImageUrl: Map<String, Map<String, String>>) {
        headers = byImageUrl
    }

    override fun coverImageModel(coverUrl: String): Any =
        httpSource?.let { ExtensionCoverImage(coverUrl, it) } ?: coverUrl
}
