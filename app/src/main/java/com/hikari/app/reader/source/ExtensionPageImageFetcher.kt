package com.hikari.app.reader.source

import coil.ImageLoader
import coil.decode.DataSource
import coil.decode.ImageSource
import coil.fetch.Fetcher
import coil.fetch.FetchResult
import coil.fetch.SourceResult
import coil.request.Options
import coil.key.Keyer
import com.hikari.app.data.Logs
import eu.kanade.tachiyomi.source.model.Page
import eu.kanade.tachiyomi.source.online.HttpSource
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

data class ExtensionPageImage(
    val pageUrl: String,
    val imageUrl: String,
    val source: HttpSource,
)


/** Memory-cache pages by their unique image URL so scrolling the reader doesn't re-fetch them. */
class ExtensionPageImageKeyer : Keyer<ExtensionPageImage> {
    override fun key(data: ExtensionPageImage, options: Options): String = data.imageUrl
}

class ExtensionPageImageFetcherFactory : Fetcher.Factory<ExtensionPageImage> {
    override fun create(
        data: ExtensionPageImage,
        options: Options,
        imageLoader: ImageLoader,
    ): Fetcher? {
        return object : Fetcher {
            override suspend fun fetch(): FetchResult? {
                val page = Page(0, url = data.pageUrl, imageUrl = data.imageUrl)
                val lateDone = kotlinx.coroutines.CompletableDeferred<Response?>()
                HikariPageSource.submitExtImage(lateDone) {
                    var resp: Response? = null
                    try {
                        resp = data.source.getImage(page)
                        if (!lateDone.complete(resp)) {
                            runCatching { resp.body?.close() }
                        }
                    } catch (t: Throwable) {
                        runCatching { resp?.body?.close() }
                        lateDone.completeExceptionally(t)
                    }
                }
                val response = try {
                    withTimeoutOrNull(20_000L) { lateDone.await() }
                        ?: throw IOException("${data.source.name} page load timed out (${data.imageUrl.take(80)})")
                } catch (e: IOException) {
                    throw e
                } catch (e: Exception) {
                    throw IOException("${data.source.name} page load failed (${data.imageUrl.take(80)}): ${e.message}", e)
                }
                if (!response.isSuccessful) {
                    val code = response.code
                    runCatching { response.body?.close() }
                    throw IOException("${data.source.name} page HTTP $code (${data.imageUrl.take(80)})")
                }
                val body = response.body ?: throw IOException("Null response body")
                val ct = body.contentType()?.toString()?.lowercase().orEmpty()
                if (ct.startsWith("text/") || ct.contains("html") || ct.contains("json")) {
                    runCatching { body.close() }
                    throw IOException("${data.source.name} non-image ($ct) for ${data.imageUrl.take(80)}")
                }
                return SourceResult(
                    source = ImageSource(
                        source = body.source(),
                        context = options.context,
                    ),
                    mimeType = body.contentType()?.toString() ?: "image/*",
                    dataSource = DataSource.NETWORK,
                )
            }
        }
    }
}

/** Public handle for evicting idle sockets across all extension cover clients
 *  on memory pressure or background-to-foreground resume. */
object ExtensionCoverPool {
    private val pools = java.util.Collections.newSetFromMap(
        java.util.WeakHashMap<okhttp3.ConnectionPool, Boolean>(),
    )

    internal fun track(pool: okhttp3.ConnectionPool): okhttp3.ConnectionPool {
        synchronized(pools) { pools.add(pool) }
        return pool
    }

    fun evictAllIdleConnections() {
        val snap = synchronized(pools) { pools.toList() }
        snap.forEach { p -> runCatching { p.evictAll() } }
    }
}

data class ExtensionCoverImage(
    val imageUrl: String,
    val source: HttpSource,
)

/** Resolve a cover URL/path an extension handed us. Handles absolute URLs,
 *  protocol-relative (`//cdn...`) and root/relative paths against the source's
 *  base URL — naive `baseUrl + "/" + path` turned `//cdn/x.jpg` into
 *  `https://site//cdn/x.jpg` and dropped covers for extensions that use CDNs. */
private fun resolveExtensionCoverUrl(raw: String, baseUrl: String): String? {
    val u = raw.trim()
    if (u.isEmpty()) return null
    val safe = u.replace(" ", "%20")
    if (safe.startsWith("http://") || safe.startsWith("https://")) return safe
    if (safe.startsWith("//")) return "https:$safe"
    val b = baseUrl.trim()
    if (b.isBlank()) return null
    val base = when {
        b.startsWith("http://") || b.startsWith("https://") -> b
        b.startsWith("//") -> "https:$b"
        else -> "https://$b"
    }
    if (safe.startsWith("/")) {
        val origin = runCatching {
            val uri = java.net.URI(base)
            val scheme = uri.scheme ?: "https"
            val authority = uri.rawAuthority ?: return@runCatching base.trimEnd('/')
            "$scheme://$authority"
        }.getOrDefault(base.trimEnd('/'))
        return origin + safe
    }
    return base.trimEnd('/') + "/" + safe
}

/** Stable memory-cache key for covers (source + url), so a cover loads once and is reused. */
class ExtensionCoverImageKeyer : Keyer<ExtensionCoverImage> {
    override fun key(data: ExtensionCoverImage, options: Options): String =
        "cover:" + data.source.toString() + "|" + data.imageUrl
}

private const val COVER_TIMEOUT_MS = 25_000L
private const val COVER_TAG = "ExtensionCover"
private const val IMAGE_ACCEPT =
    "image/avif,image/webp,image/apng,image/svg+xml,image/*,*/*;q=0.8"

/**
 * Shared cover pipeline for real extensions (keiyoushi/Mihon `.ext` sources).
 *
 * A cover is NOT always a plain GET any more:
 * - newer `KeiSource` extensions build a browser-shaped client and put `Referer`/auth
 *   headers on `source.headers`; their `getImage` also applies source overrides and
 *   browser fetch metadata;
 * - older extensions still fetch covers through `HttpSource.getImage`;
 * - some CDNs answer an extension client with a Cloudflare/HTML interstitial instead
 *   of an image, which the app's own client (WebView cookies/UA) can load.
 *
 * So we try, in order: the extension's own `getImage`, a direct isolated client GET
 * with the source's headers (`Cache-Control: no-store` opts KeiSource into cover /
 * image fetch mode), and finally the app's plain HTTP client. Each body is verified
 * to be an image-ish response (not an HTML/JSON challenge page) before handing it
 * to Coil, and every failure is logged once per source/host so a blank cover is
 * diagnosable from the next log without flooding app.log.
 */
private object ExtensionCoverLoader {

    private val coverClients = ConcurrentHashMap<HttpSource, OkHttpClient>()
    private val loggedKeys: MutableSet<String> = ConcurrentHashMap.newKeySet()
    private val SKIP_PLAIN_HEADERS = setOf(
        "host", "content-length", "connection", "transfer-encoding",
        "accept-encoding", "content-type", "cache-control", "cookie",
    )

    fun note(key: String, message: String) {
        Logs.trace(COVER_TAG, message)
        if (loggedKeys.size > 512) loggedKeys.clear()
        if (loggedKeys.add(key)) Logs.log(COVER_TAG, message)
    }

    private fun coverClient(source: HttpSource): OkHttpClient =
        coverClients.getOrPut(source) {
            source.client.newBuilder()
                .connectionPool(ExtensionCoverPool.track(okhttp3.ConnectionPool(16, 5, TimeUnit.MINUTES)))
                .dispatcher(
                    okhttp3.Dispatcher().apply {
                        maxRequests = 64
                        maxRequestsPerHost = 16
                    }
                )
                .connectTimeout(7, TimeUnit.SECONDS)
                .readTimeout(15, TimeUnit.SECONDS)
                .callTimeout(20, TimeUnit.SECONDS)
                .retryOnConnectionFailure(true)
                .build()
        }

    private fun baseUrlOf(source: HttpSource): String {
        val b = source.baseUrl.trim()
        return when {
            b.isBlank() -> ""
            b.startsWith("http://") || b.startsWith("https://") -> b
            b.startsWith("//") -> "https:$b"
            else -> "https://$b"
        }
    }

    /** Percent-encodes non-ASCII / control characters (e.g. curly apostrophe 0x2019 in
     *  ManhuaTop URLs) so OkHttp header validation never throws IllegalArgumentException. */
    private fun sanitizeHeaderValue(raw: String): String {
        val sb = StringBuilder(raw.length)
        for (ch in raw) {
            val code = ch.code
            if (code in 0x20..0x7E) {
                sb.append(ch)
            } else if (code != 0x0A && code != 0x0D) {
                val bytes = ch.toString().toByteArray(Charsets.UTF_8)
                for (b in bytes) {
                    sb.append('%')
                    sb.append("0123456789ABCDEF"[(b.toInt() ushr 4) and 0xF])
                    sb.append("0123456789ABCDEF"[b.toInt() and 0xF])
                }
            }
        }
        return sb.toString()
    }

    private fun headersOf(source: HttpSource, direct: Boolean): okhttp3.Headers {
        val builder = source.headers.newBuilder()
        val base = baseUrlOf(source)
        if (builder.get("Referer").isNullOrBlank() && base.isNotBlank()) {
            builder.set("Referer", sanitizeHeaderValue(base.trimEnd('/') + "/"))
        } else {
            builder.get("Referer")?.let { builder.set("Referer", sanitizeHeaderValue(it)) }
        }
        if (builder.get("Accept").isNullOrBlank()) {
            builder.set("Accept", IMAGE_ACCEPT)
        }
        if (direct) {
            // Keiyoushi's BrowserCallInterceptor treats a GET carrying exactly
            // `Cache-Control: no-store` as an app cover request and adds the
            // browser's image headers (Accept, Sec-Fetch-*, client hints).
            // Always set it on the direct path — the source may already ship a
            // different Cache-Control that would suppress that cover mode.
            builder.set("Cache-Control", "no-store")
        }
        return builder.build()
    }

    private fun headLooksImage(b: ByteArray): Boolean {
        if (b.size < 12) return false
        fun at(i: Int) = b[i].toInt() and 0xFF
        if (at(0) == 0xFF && at(1) == 0xD8) return true
        if (at(0) == 0x89 && at(1) == 0x50 && at(2) == 0x4E && at(3) == 0x47) return true
        if (at(0) == 0x47 && at(1) == 0x49 && at(2) == 0x46) return true
        if (at(0) == 0x42 && at(1) == 0x4D) return true
        if (at(0) == 0x52 && at(1) == 0x49 && at(2) == 0x46 && at(3) == 0x46 &&
            at(8) == 0x57 && at(9) == 0x45 && at(10) == 0x42 && at(11) == 0x50
        ) return true
        if (at(4) == 0x66 && at(5) == 0x74 && at(6) == 0x79 && at(7) == 0x70) return true
        if (at(0) == 0x00 && at(1) == 0x00 && at(2) == 0x01 && at(3) == 0x00) return true
        return false
    }

    private fun looksLikeSvgHead(head: String): Boolean {
        val h = head.trimStart().lowercase()
        return h.startsWith("<svg") || (h.startsWith("<?xml") && h.contains("<svg"))
    }

    /** Null when [response] carries a usable image, otherwise a short reason. */
    private fun rejectReason(response: Response): String? {
        if (!response.isSuccessful) return "http=${response.code}"
        val body = response.body ?: return "no-body"
        val ct = body.contentType()
        val type = ct?.type?.lowercase().orEmpty()
        val subtype = ct?.subtype?.lowercase().orEmpty()
        val headBytes = runCatching { response.peekBody(256L).bytes() }.getOrNull() ?: ByteArray(0)
        if (headBytes.isEmpty()) return "empty-body"
        val headText = runCatching { String(headBytes, Charsets.UTF_8) }.getOrDefault("")
        val svg = looksLikeSvgHead(headText)
        val headStart = headText.trimStart().lowercase()
        if (!svg) {
            val htmlType = (type == "text" &&
                (subtype == "html" || subtype == "xml" || subtype == "javascript")) ||
                (type == "application" &&
                    (subtype.contains("html") || subtype.contains("xml") || subtype.contains("json")))
            if (htmlType) return "html-type=$type/$subtype"
            if (headStart.startsWith("<!doctype html") || headStart.startsWith("<html") ||
                headStart.contains("<head") || headStart.contains("<body")
            ) {
                return "html-body"
            }
        }
        if (type == "image") return null
        if (svg) return null
        if (headLooksImage(headBytes)) return null
        return "not-image type=${if (type.isBlank()) "<none>" else "$type/$subtype"}"
    }

    private fun sourceResult(response: Response, options: Options): SourceResult {
        val body = response.body ?: throw IOException("Null cover body")
        return SourceResult(
            source = ImageSource(
                source = body.source(),
                context = options.context,
            ),
            mimeType = body.contentType()?.toString() ?: "image/*",
            dataSource = DataSource.NETWORK,
        )
    }

    suspend fun fetchViaExtension(source: HttpSource, coverUrl: String, options: Options): SourceResult? {
        val page = Page(0, url = coverUrl, imageUrl = coverUrl)
        val response = try {
            withTimeoutOrNull(COVER_TIMEOUT_MS) { source.getImage(page) }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Throwable) {
            note(
                "ext-fail|${source.name}|${Logs.safeHost(coverUrl)}",
                "${source.name}: extension cover fetch failed url=${Logs.safeUrl(coverUrl)} " +
                    "err=${e.javaClass.simpleName}: ${e.message?.take(140)}",
            )
            return null
        }
        if (response == null) {
            note(
                "ext-timeout|${source.name}|${Logs.safeHost(coverUrl)}",
                "${source.name}: extension cover fetch timed out url=${Logs.safeUrl(coverUrl)}",
            )
            return null
        }
        val why = rejectReason(response)
        if (why != null) {
            val code = response.code
            response.close()
            note(
                "ext-bad|${source.name}|${Logs.safeHost(coverUrl)}|$why",
                "${source.name}: extension cover rejected code=$code $why url=${Logs.safeUrl(coverUrl)}",
            )
            return null
        }
        return sourceResult(response, options)
    }

    fun fetchDirect(source: HttpSource, coverUrl: String, options: Options): SourceResult? {
        val request = try {
            Request.Builder()
                .url(coverUrl)
                .headers(headersOf(source, direct = true))
                .build()
        } catch (e: Throwable) {
            note(
                "direct-url|${source.name}",
                "${source.name}: bad cover url=${Logs.safeUrl(coverUrl)} err=${e.message?.take(120)}",
            )
            return null
        }
        val response = try {
            coverClient(source).newCall(request).execute()
        } catch (e: Throwable) {
            note(
                "direct-fail|${source.name}|${Logs.safeHost(coverUrl)}",
                "${source.name}: direct cover fetch failed url=${Logs.safeUrl(coverUrl)} " +
                    "err=${e.javaClass.simpleName}: ${e.message?.take(140)}",
            )
            return null
        }
        val why = rejectReason(response)
        if (why != null) {
            val code = response.code
            response.close()
            note(
                "direct-bad|${source.name}|${Logs.safeHost(coverUrl)}|$why",
                "${source.name}: direct cover rejected code=$code $why url=${Logs.safeUrl(coverUrl)}",
            )
            return null
        }
        return sourceResult(response, options)
    }

    fun fetchPlain(
        url: String,
        providerLabel: String,
        source: HttpSource?,
        options: Options,
    ): SourceResult? {
        val absolute = when {
            url.startsWith("http://") || url.startsWith("https://") -> url
            url.startsWith("//") -> "https:$url"
            else -> "https://${url.trimStart('/')}"
        }
        val parsed = runCatching { android.net.Uri.parse(absolute) }.getOrNull()
        val host = parsed?.host
        if (host.isNullOrBlank()) {
            note("plain-url|$providerLabel", "$providerLabel: bad plain cover url=${Logs.safeUrl(url)}")
            return null
        }
        val referer = "${parsed.scheme ?: "https"}://$host/"
        val headers = LinkedHashMap<String, String>()
        val sourceHeaders = source?.let {
            runCatching { headersOf(it, direct = false).toMultimap() }.getOrNull()
        }
        if (sourceHeaders != null) {
            for ((name, values) in sourceHeaders) {
                val low = name.lowercase()
                if (low in SKIP_PLAIN_HEADERS) continue
                val v = values.firstOrNull().orEmpty()
                if (v.isNotBlank()) headers[name] = v
            }
        }
        if (headers.keys.none { it.equals("Referer", ignoreCase = true) }) headers["Referer"] = sanitizeHeaderValue(referer)
        else {
            val rk = headers.keys.first { it.equals("Referer", ignoreCase = true) }
            headers[rk] = sanitizeHeaderValue(headers[rk].orEmpty())
        }
        if (headers.keys.none { it.equals("Accept", ignoreCase = true) }) headers["Accept"] = IMAGE_ACCEPT
        headers["Cache-Control"] = "no-store"
        val response = try {
            com.hikari.app.net.Http.get(absolute, headers)
        } catch (e: Throwable) {
            note(
                "plain-fail|$providerLabel|${host.lowercase()}",
                "$providerLabel: plain cover fetch failed url=${Logs.safeUrl(absolute)} " +
                    "err=${e.javaClass.simpleName}: ${e.message?.take(140)}",
            )
            return null
        }
        val why = rejectReason(response)
        if (why != null) {
            val code = response.code
            response.close()
            note(
                "plain-bad|$providerLabel|${host.lowercase()}|$why",
                "$providerLabel: plain cover rejected code=$code $why url=${Logs.safeUrl(absolute)}",
            )
            return null
        }
        note(
            "plain-ok|$providerLabel|${host.lowercase()}",
            "$providerLabel: cover loaded via plain fallback host=${host.lowercase()}",
        )
        return sourceResult(response, options)
    }
}

class ExtensionCoverImageFetcherFactory : Fetcher.Factory<ExtensionCoverImage> {

    override fun create(
        data: ExtensionCoverImage,
        options: Options,
        imageLoader: ImageLoader,
    ): Fetcher? {
        return object : Fetcher {
            override suspend fun fetch(): FetchResult? {
                // Some extensions return relative cover paths (e.g. "/uploads/x.jpg"); resolve them
                // against the source's own base URL or the request will fail outright.
                val coverUrl = resolveExtensionCoverUrl(data.imageUrl, data.source.baseUrl)
                if (coverUrl == null) {
                    ExtensionCoverLoader.note(
                        "url|${data.source.name}",
                        "${data.source.name}: unresolved cover path url=${Logs.safeUrl(data.imageUrl)} " +
                            "base=${Logs.safeUrl(data.source.baseUrl)}",
                    )
                    ExtensionCoverLoader.fetchPlain(
                        data.imageUrl, data.source.name, null, options,
                    )?.let { return it }
                    throw IOException("Bad cover URL ${Logs.safeUrl(data.imageUrl)}")
                }
                ExtensionCoverLoader.fetchViaExtension(data.source, coverUrl, options)?.let { return it }
                ExtensionCoverLoader.fetchDirect(data.source, coverUrl, options)?.let { return it }
                ExtensionCoverLoader.fetchPlain(
                    coverUrl, data.source.name, data.source, options,
                )?.let { return it }
                throw IOException("${data.source.name} cover load failed (${Logs.safeUrl(data.imageUrl)})")
            }
        }
    }
}

data class ExtensionCoverRef(
    val imageUrl: String,
    val providerId: String,
)

/** Cache key for [ExtensionCoverRef]: stable per (provider, url). */
class ExtensionCoverRefKeyer : Keyer<ExtensionCoverRef> {
    override fun key(data: ExtensionCoverRef, options: Options): String =
        "extcover:" + data.providerId + "|" + data.imageUrl
}

class ExtensionCoverRefFetcherFactory : Fetcher.Factory<ExtensionCoverRef> {

    override fun create(
        data: ExtensionCoverRef,
        options: Options,
        imageLoader: ImageLoader,
    ): Fetcher? {
        return object : Fetcher {
            override suspend fun fetch(): FetchResult? {
                val label = data.providerId
                val source = try {
                    resolve(data.providerId)
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (e: Throwable) {
                    ExtensionCoverLoader.note(
                        "resolve|$label",
                        "provider=$label: cover source resolve failed url=${Logs.safeUrl(data.imageUrl)} " +
                            "err=${e.javaClass.simpleName}: ${e.message?.take(140)}",
                    )
                    null
                }
                if (source != null) {
                    val coverUrl = resolveExtensionCoverUrl(data.imageUrl, source.baseUrl)
                    if (coverUrl != null) {
                        ExtensionCoverLoader.fetchViaExtension(source, coverUrl, options)?.let { return it }
                        ExtensionCoverLoader.fetchDirect(source, coverUrl, options)?.let { return it }
                        ExtensionCoverLoader.fetchPlain(coverUrl, label, source, options)?.let { return it }
                    } else {
                        ExtensionCoverLoader.note(
                            "url|$label",
                            "provider=$label: unresolved cover path url=${Logs.safeUrl(data.imageUrl)} " +
                                "base=${Logs.safeUrl(source.baseUrl)}",
                        )
                    }
                }
                // Last resort: the bare URL through the app's own client, which is what
                // a cover had before ExtensionCoverRef existed.
                ExtensionCoverLoader.fetchPlain(data.imageUrl, label, null, options)?.let { return it }
                throw IOException("Couldn't load cover for $label (${Logs.safeUrl(data.imageUrl)})")
            }
        }
    }

    private suspend fun resolve(providerId: String): HttpSource {
        val ctx = com.hikari.app.HikariApp.instance
        val config = ctx.store.providers().firstOrNull { it.id == providerId }
            ?: throw IOException("No provider config for $providerId")
        return com.hikari.app.manga.MangaExtensionManager.sourceOf(ctx, config) as? HttpSource
            ?: throw IOException("Extension for $providerId is not an HTTP source")
    }
}
