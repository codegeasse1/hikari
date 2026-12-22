package com.hikari.app.reader.source

import com.hikari.app.net.Http
import eu.kanade.tachiyomi.source.model.Page
import eu.kanade.tachiyomi.source.online.HttpSource
import java.io.File
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.ConnectionPool
import okhttp3.Dispatcher
import okhttp3.OkHttpClient
import okhttp3.Request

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
    private fun fastClientFor(ext: HttpSource): OkHttpClient =
        fastClients.getOrPut(ext) {
            ext.client.newBuilder()
                .connectionPool(ConnectionPool(16, 5, TimeUnit.MINUTES))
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
            val ok = runCatching {
                client.newCall(rb.build()).execute().use { resp ->
                    if (!resp.isSuccessful) return@use false
                    val body = resp.body ?: return@use false
                    val ct = resp.header("Content-Type").orEmpty().lowercase()
                    if (ct.startsWith("text/html")) return@use false
                    target.parentFile?.mkdirs()
                    body.byteStream().use { input ->
                        target.outputStream().use { out -> input.copyTo(out) }
                    }
                    target.length() > 16L
                }
            }.getOrDefault(false)
            if (ok) return true
            target.delete()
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
            val spage = Page(0, url = page.pageUrl, imageUrl = page.imageUrl)
            val response = ext.getImage(spage)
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

    /** The fallback for a source with no `HttpSource` behind it: the URL and the
     *  headers the source itself gave us, through the app's own client (with
     *  non-ASCII header sanitization + one quick retry on slow CDNs). */
    private fun downloadPlain(page: MangaSource.PageDescriptor, target: File): File {
        target.parentFile?.mkdirs()
        val rawHdr = headers[page.imageUrl].orEmpty()
        val safeHdr = rawHdr.mapValues { (_, v) -> sanitizeHeader(v) }
        var ok = Http.downloadTo(page.imageUrl, target, safeHdr)
        if (!ok) {
            target.delete()
            // Retry once with pageUrl as Referer in case the first CDN edge timed out or rejected
            val retryHdr = LinkedHashMap<String, String>(safeHdr)
            if (page.pageUrl.startsWith("http", true)) {
                retryHdr["Referer"] = sanitizeHeader(page.pageUrl)
            }
            ok = Http.downloadTo(page.imageUrl, target, retryHdr)
        }
        if (!ok) {
            target.delete()
            throw IOException("Couldn't fetch the page image (${page.imageUrl.take(80)})")
        }
        return target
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
