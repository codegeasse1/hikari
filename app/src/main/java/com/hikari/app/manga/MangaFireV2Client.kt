package com.hikari.app.manga

import android.annotation.SuppressLint
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Base64
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import com.hikari.app.HikariApp
import com.hikari.app.data.Episode
import com.hikari.app.data.Logs
import com.hikari.app.data.MediaItem
import com.hikari.app.data.MediaType
import com.hikari.app.data.StreamSource
import com.hikari.app.net.DohDns
import com.hikari.app.net.Http
import com.hikari.app.net.PlayerHttp
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import org.json.JSONArray
import org.json.JSONObject
import org.jsoup.Jsoup
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.zip.Inflater
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Self-healing native MangaFire API v2 client for both installed MangaFire
 * extensions and universal scraping (`mangafire.to`).
 *
 * MangaFire retired `/api/titles` and rotates VM-obfuscated HMAC (`vrf`) and
 * AES-GCM (`x-enc: 1`) keys inside its `polyfill-*.js` module. Rather than
 * hardcoding static keys that expire, this client hooks
 * `SubtleCrypto.prototype.importKey` inside a short-lived headless WebView to
 * extract the live `{ prefix, sign, data }` keys at runtime, caches them across
 * MangaFire language sources, and automatically refreshes and retries on `403`
 * `key_retired` / `invalid_token` / `missing_token` responses.
 */
object MangaFireV2Client {

    const val DEFAULT_BASE_URL = "https://mangafire.to"
    private const val CH_PATH_PREFIX = "/mfv2/chapter/"
    private const val VOL_PATH_PREFIX = "/mfv2/volume/"
    private const val VOLUME_PREFIX = "volume/"

    private const val GCM_IV_SIZE = 12
    private const val MAX_KEY_RETRIES = 2
    private const val KEY_WEBVIEW_TIMEOUT_MS = 12_000L
    private const val CATALOG_CACHE_TTL_MS = 5L * 60_000L
    private const val DETAILS_CACHE_TTL_MS = 2L * 60_000L

    private val POLYFILL_SCRIPT_REGEX = Regex("""(?:https?:|//|/)[^"']*/polyfill-[^"']+\.js""")
    private val BLOCKED_SUBRESOURCE_REGEX = Regex(
        """\.(png|jpe?g|gif|webp|avif|svg|ico|bmp|woff2?|ttf|otf|eot|css)(\?|$|#)|doubleclick\.net|googlesyndication\.com|googletagmanager\.com|google-analytics\.com""",
        RegexOption.IGNORE_CASE,
    )

    private val keyMutex = Mutex()

    @Volatile
    private var cachedKeys: SiteKeys? = null

    @Volatile
    private var cachedWebViewUa: String? = null

    private val catalogCache = ConcurrentHashMap<String, Pair<Long, List<MediaItem>>>()
    private val detailsCache = ConcurrentHashMap<String, Pair<Long, DetailsBundle>>()

    /** Drop in-memory catalog and detail memos. */
    fun clearMemory() {
        catalogCache.clear()
        detailsCache.clear()
    }

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .cookieJar(PlayerHttp.cookieJar)
            .dns(DohDns)
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(10, TimeUnit.SECONDS)
            .callTimeout(20, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    data class DetailsBundle(
        val meta: MediaItem,
        val episodes: List<Episode>,
        val chapters: List<MangaChapter>,
    )

    private class SiteKeys(
        val prefix: String,
        val signBytes: ByteArray,
        val dataBytes: ByteArray,
    )

    fun isMangaFire(url: String?, name: String? = null): Boolean {
        val host = url?.trim()?.toHttpUrlOrNull()?.host?.lowercase(Locale.US).orEmpty()
        if (host == "mangafire.to" || host.endsWith(".mangafire.to")) return true
        val lowerUrl = url?.lowercase(Locale.US).orEmpty()
        if (lowerUrl.contains("://mangafire.to") || lowerUrl.contains(".mangafire.to/")) return true
        return name?.trim()?.equals("MangaFire", ignoreCase = true) == true
    }

    fun isV2ChapterId(rawUrl: String): Boolean {
        val u = rawUrl.trim()
        if (u.isBlank()) return false
        if (u.contains(CH_PATH_PREFIX, ignoreCase = true) || u.contains(VOL_PATH_PREFIX, ignoreCase = true)) {
            return true
        }
        if (u.startsWith(VOLUME_PREFIX, ignoreCase = true)) return true
        return !u.contains('/') && !u.startsWith("http", ignoreCase = true)
    }

    private fun normalizeBaseUrl(raw: String?): String =
        raw?.trim()?.trimEnd('/')?.takeIf {
            it.startsWith("http://", true) || it.startsWith("https://", true)
        } ?: DEFAULT_BASE_URL

    private fun normalizeLang(raw: String?): String =
        when (raw.orEmpty().trim().lowercase(Locale.US)) {
            "es-419", "es-la" -> "es-la"
            "pt-br" -> "pt-br"
            "all", "multi", "" -> "en"
            else -> raw.orEmpty().trim().lowercase(Locale.US)
        }

    private fun effectiveUa(): String {
        val appUa = runCatching { HikariApp.instance.effectiveWebViewUa() }
            .getOrNull()?.trim()?.takeIf { it.isNotBlank() }
        return appUa ?: cachedWebViewUa?.takeIf { it.isNotBlank() } ?: Http.UA
    }

    private fun imageHeaders(baseUrl: String): Map<String, String> = mapOf(
        "User-Agent" to effectiveUa(),
        "Referer" to "${baseUrl.trimEnd('/')}/",
    )

    suspend fun fetchCatalog(
        providerId: String,
        providerName: String,
        baseUrl: String?,
        lang: String?,
        latest: Boolean,
        page: Int,
    ): List<MediaItem> = withContext(Dispatchers.IO) {
        val origin = normalizeBaseUrl(baseUrl)
        val langCode = normalizeLang(lang)
        val p = page.coerceAtLeast(1)
        val mode = if (latest) "lat" else "pop"
        val cacheKey = "$mode:$providerId:$langCode:$p"
        getCachedCatalog(cacheKey)?.let { return@withContext it }

        val orderKey = if (latest) "order[chapter_updated_at]" else "order[views_30d]"
        val url = "$origin/api/v2/titles".toHttpUrl().newBuilder()
            .addQueryParameter(orderKey, "desc")
            .addQueryParameter("languages[]", langCode)
            .addQueryParameter("page", p.toString())
            .addQueryParameter("limit", "50")
            .build()
        val body = executeSignedGet(origin, url)
        val items = parseMangaList(body, origin, providerId)
        if (items.isNotEmpty()) {
            putCachedCatalog(cacheKey, items)
            Logs.log("MangaFire", "$providerName v2 $mode p$p -> ${items.size} title(s)")
        }
        items
    }

    suspend fun search(
        providerId: String,
        providerName: String,
        baseUrl: String?,
        lang: String?,
        query: String,
        page: Int,
    ): List<MediaItem> = withContext(Dispatchers.IO) {
        val origin = normalizeBaseUrl(baseUrl)
        val langCode = normalizeLang(lang)
        val trimmed = query.trim()
        val p = page.coerceAtLeast(1)
        val cacheKey = "search:$providerId:$langCode:$p:${trimmed.lowercase(Locale.US)}"
        getCachedCatalog(cacheKey)?.let { return@withContext it }

        val url = "$origin/api/v2/titles".toHttpUrl().newBuilder().apply {
            if (trimmed.isNotBlank()) addQueryParameter("keyword", trimmed)
            addQueryParameter("languages[]", langCode)
            addQueryParameter("page", p.toString())
            addQueryParameter("limit", "50")
        }.build()
        val body = executeSignedGet(origin, url)
        val items = parseMangaList(body, origin, providerId)
        if (items.isNotEmpty()) {
            putCachedCatalog(cacheKey, items)
            Logs.log("MangaFire", "$providerName v2 search '$trimmed' p$p -> ${items.size} title(s)")
        }
        items
    }

    suspend fun fetchDetails(
        item: MediaItem,
        providerName: String,
        baseUrl: String?,
        lang: String?,
    ): DetailsBundle = withContext(Dispatchers.IO) {
        val origin = normalizeBaseUrl(baseUrl)
        val langCode = normalizeLang(lang)
        val hid = extractHid(item.id)
        if (hid.isBlank()) throw IOException("Invalid MangaFire title URL: ${item.id}")
        val detailKey = "${item.providerId}:$langCode:$hid"
        getCachedDetails(detailKey)?.let { return@withContext it }

        val detailsUrl = "$origin/api/v2/titles/$hid".toHttpUrl()
        val (detailJson, chapters) = coroutineScope {
            val detailJob = async { executeSignedGet(origin, detailsUrl) }
            val chapterJob = async {
                runCatching { fetchAllChaptersRaw(origin, langCode, hid) }.getOrDefault(emptyList())
            }
            detailJob.await() to chapterJob.await()
        }
        val bundle = parseDetailsBundle(detailJson, item, origin, chapters)
        if (bundle.chapters.isNotEmpty()) {
            runCatching {
                MangaStore.putChapters(item.providerId + "|" + item.id, bundle.chapters)
                if (bundle.meta.id != item.id) {
                    MangaStore.putChapters(item.providerId + "|" + bundle.meta.id, bundle.chapters)
                }
            }
        }
        putCachedDetails(detailKey, bundle)
        Logs.log("MangaFire", "$providerName v2 details $hid -> ${bundle.episodes.size} chapter(s)")
        bundle
    }

    suspend fun fetchChapters(
        item: MediaItem,
        providerName: String,
        baseUrl: String?,
        lang: String?,
    ): List<Episode> = withContext(Dispatchers.IO) {
        val origin = normalizeBaseUrl(baseUrl)
        val langCode = normalizeLang(lang)
        val hid = extractHid(item.id)
        if (hid.isBlank()) throw IOException("Invalid MangaFire title URL: ${item.id}")
        val detailKey = "${item.providerId}:$langCode:$hid"
        getCachedDetails(detailKey)?.takeIf { it.episodes.isNotEmpty() }?.let { return@withContext it.episodes }

        val rawChapters = fetchAllChaptersRaw(origin, langCode, hid)
        val sorted = rawChapters.sortedBy { if (it.number >= 0f) it.number else Float.MAX_VALUE }
        val episodes = sorted.mapIndexed { idx, ch ->
            Episode(
                number = ch.number.toInt().takeIf { it > 0 } ?: (idx + 1),
                id = ch.url,
                name = ch.name.ifBlank { "Ch. ${formatChapterNumber(ch.number)}" },
                image = null,
                season = 1,
            )
        }
        if (sorted.isNotEmpty()) {
            runCatching { MangaStore.putChapters(item.providerId + "|" + item.id, sorted) }
            Logs.log("MangaFire", "$providerName v2 chapters $hid -> ${episodes.size} chapter(s)")
        }
        episodes
    }

    suspend fun fetchPages(
        chapter: Episode,
        providerId: String,
        providerName: String,
        providerGroupLabel: String,
        baseUrl: String?,
        lang: String?,
    ): List<StreamSource> = withContext(Dispatchers.IO) {
        val origin = normalizeBaseUrl(baseUrl)
        val langCode = normalizeLang(lang)
        val endpoint = extractChapterEndpoint(chapter.id)
            ?: run {
                detailsCache.keys.removeAll { it.startsWith("$providerId:$langCode:") }
                throw IllegalStateException("Refresh Chapter List")
            }
        val url = "$origin/api/v2/$endpoint".toHttpUrl()
        val body = executeSignedGet(origin, url)
        val root = JSONObject(body)
        val data = root.optJSONObject("data") ?: run {
            detailsCache.keys.removeAll { it.startsWith("$providerId:$langCode:") }
            throw IllegalStateException("Refresh Chapter List")
        }
        val pagesObj = data.optJSONObject("pages") ?: run {
            detailsCache.keys.removeAll { it.startsWith("$providerId:$langCode:") }
            throw IllegalStateException("Refresh Chapter List")
        }
        val items = pagesObj.optJSONArray("items") ?: JSONArray()
        val hdrs = imageHeaders(origin)
        val out = ArrayList<StreamSource>(items.length())
        for (i in 0 until items.length()) {
            val item = items.optJSONObject(i) ?: continue
            val imgUrl = item.optString("url").trim()
            if (imgUrl.isBlank() || imgUrl == "null") continue
            val resolved = resolveMediaUrl(origin, imgUrl)
            out.add(
                StreamSource(
                    name = "Page ${out.size + 1}",
                    url = resolved,
                    headers = hdrs,
                    pageUrl = chapter.id,
                    provider = providerGroupLabel,
                    providerId = providerId,
                    providerName = providerName,
                ),
            )
        }
        if (out.isEmpty()) {
            throw IllegalStateException("No pages returned for ${chapter.name ?: chapter.id}")
        }
        Logs.log("MangaFire", "$providerName v2 pages $endpoint -> ${out.size} page(s)")
        out
    }

    private suspend fun fetchAllChaptersRaw(
        origin: String,
        langCode: String,
        hid: String,
    ): List<MangaChapter> {
        val chapters = fetchAllChapterPages(origin, langCode, "$origin/api/v2/titles/$hid/chapters") { arr ->
            parseChaptersArray(origin, arr, isVolume = false)
        }
        if (chapters.isNotEmpty()) return chapters
        return fetchAllChapterPages(origin, langCode, "$origin/api/v2/titles/$hid/volumes") { arr ->
            parseChaptersArray(origin, arr, isVolume = true)
        }
    }

    private suspend fun fetchAllChapterPages(
        origin: String,
        langCode: String,
        endpoint: String,
        parseItems: (JSONArray) -> List<MangaChapter>,
    ): List<MangaChapter> = coroutineScope {
        fun pageUrl(page: Int): HttpUrl = endpoint.toHttpUrl().newBuilder()
            .addQueryParameter("language", langCode)
            .addQueryParameter("order", "desc")
            .addQueryParameter("page", page.toString())
            .addQueryParameter("limit", "200")
            .addQueryParameter("with_total", "1")
            .build()

        val firstJson = JSONObject(executeSignedGet(origin, pageUrl(1)))
        val firstItems = firstJson.optJSONArray("data")?.let(parseItems).orEmpty()
        val lastPage = firstJson.optJSONObject("meta")?.optInt("last_page", 1)?.coerceIn(1, 30) ?: 1
        if (lastPage <= 1) return@coroutineScope firstItems

        val semaphore = Semaphore(3)
        val rest = (2..lastPage).map { p ->
            async {
                semaphore.withPermit {
                    val pageJson = JSONObject(executeSignedGet(origin, pageUrl(p)))
                    pageJson.optJSONArray("data")?.let(parseItems).orEmpty()
                }
            }
        }.awaitAll().flatten()

        firstItems + rest
    }

    private fun parseChaptersArray(
        origin: String,
        arr: JSONArray,
        isVolume: Boolean,
    ): List<MangaChapter> {
        val out = ArrayList<MangaChapter>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val id = obj.optString("id").trim()
            if (id.isBlank() || id == "null") continue
            val number = obj.optDouble("number", 0.0).toFloat()
            val numberText = formatChapterNumber(number)
            val title = obj.optString("name").trim().takeIf { it != "null" }.orEmpty()
            val labelPrefix = if (isVolume) "Vol." else "Ch."
            val displayName = if (title.isBlank()) "$labelPrefix $numberText" else "$labelPrefix $numberText - $title"
            val createdAt = obj.optLong("created_at", 0L).let {
                if (it > 0L && it < 10_000_000_000L) it * 1000L else it
            }
            val scanlator = if (isVolume) null else obj.optString("type").trim().ifBlank { null }?.takeIf { it != "null" }
            val syntheticUrl = origin + (if (isVolume) VOL_PATH_PREFIX else CH_PATH_PREFIX) + id
            out.add(
                MangaChapter(
                    url = syntheticUrl,
                    name = displayName,
                    number = number,
                    dateUpload = createdAt,
                    scanlator = scanlator,
                ),
            )
        }
        return out
    }

    private fun parseMangaList(body: String, origin: String, providerId: String): List<MediaItem> {
        val root = JSONObject(body)
        val arr = root.optJSONArray("data") ?: JSONArray()
        val items = ArrayList<MediaItem>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val id = obj.optString("id").trim()
            val title = obj.optString("title").trim()
            if (id.isBlank() || id == "null" || title.isBlank() || title == "null") continue
            val slug = obj.optString("slug").trim().takeIf { it.isNotBlank() && it != "null" }
            val url = if (slug != null) "/title/$id-$slug" else "/title/$id"
            val cover = pickPoster(obj.optJSONObject("poster"))?.let { resolveMediaUrl(origin, it) }
            items.add(
                MediaItem(
                    providerId = providerId,
                    id = url,
                    title = title,
                    type = MediaType.SERIES,
                    posterUrl = cover,
                    rawType = "manga",
                ),
            )
        }
        return items
    }

    private fun parseDetailsBundle(
        body: String,
        fallback: MediaItem,
        origin: String,
        rawChapters: List<MangaChapter>,
    ): DetailsBundle {
        val sortedChapters = rawChapters.sortedBy { if (it.number >= 0f) it.number else Float.MAX_VALUE }
        val episodes = sortedChapters.mapIndexed { idx, ch ->
            Episode(
                number = ch.number.toInt().takeIf { it > 0 } ?: (idx + 1),
                id = ch.url,
                name = ch.name.ifBlank { "Ch. ${formatChapterNumber(ch.number)}" },
                image = null,
                season = 1,
            )
        }
        val data = JSONObject(body).optJSONObject("data")
            ?: return DetailsBundle(fallback, episodes, sortedChapters)
        val id = data.optString("id").trim().takeIf { it.isNotBlank() && it != "null" } ?: extractHid(fallback.id)
        val slug = data.optString("slug").trim().takeIf { it.isNotBlank() && it != "null" }
        val url = if (id.isNotBlank()) {
            if (slug != null) "/title/$id-$slug" else "/title/$id"
        } else {
            fallback.id
        }
        val title = data.optString("title").trim().takeIf { it.isNotBlank() && it != "null" } ?: fallback.title
        val cover = pickPoster(data.optJSONObject("poster"))?.let { resolveMediaUrl(origin, it) } ?: fallback.posterUrl
        val ratingObj = data.optJSONObject("rating")
        val rating = ratingObj?.takeIf { it.optInt("count", 0) > 0 }?.optDouble("average", 0.0)
            ?.takeIf { it > 0.0 }
        val synopsisHtml = data.optString("synopsis_html").trim().takeIf { it.isNotBlank() && it != "null" }
        val synopsisText = synopsisHtml?.let { Jsoup.parseBodyFragment(it).text().trim() }
            ?.ifBlank { null }
            ?: fallback.overview
        val genres = buildList {
            data.optString("type").trim().takeIf { it.isNotBlank() && it != "null" }?.let { t ->
                add(t.replaceFirstChar { it.uppercaseChar() })
            }
            addAll(listNames(data.optJSONArray("genres")))
            addAll(listNames(data.optJSONArray("demographics")))
            addAll(listNames(data.optJSONArray("themes")))
        }.distinct()

        val meta = fallback.copy(
            id = url,
            title = title,
            type = MediaType.SERIES,
            posterUrl = cover,
            overview = synopsisText,
            genres = genres.ifEmpty { fallback.genres },
            rating = rating ?: fallback.rating,
            rawType = "manga",
        )
        return DetailsBundle(meta, episodes, sortedChapters)
    }

    private suspend fun executeSignedGet(origin: String, url: HttpUrl): String {
        var keys = getOrLoadSiteKeys(origin, forceRefresh = false)
        for (attempt in 0..MAX_KEY_RETRIES) {
            val request = signRequest(origin, url, keys)
            var shouldRetryWithFreshKeys = false
            client.newCall(request).execute().use { resp ->
                if (resp.isSuccessful) {
                    return decodeResponseBody(resp, keys.dataBytes)
                }
                val errBody = runCatching { resp.peekBody(4096L).string() }.getOrDefault("")
                if (resp.code == 403 && isKeyOrTokenError(errBody) && attempt < MAX_KEY_RETRIES) {
                    shouldRetryWithFreshKeys = true
                } else if (resp.code == 403 && errBody.contains("captcha_required", ignoreCase = true)) {
                    throw IOException("MangaFire requested captcha verification. Open MangaFire in WebView once to solve it, then retry.")
                } else if (resp.code == 403 && isKeyOrTokenError(errBody)) {
                    throw IOException("MangaFire API token was rejected (HTTP 403). Please retry in a moment.")
                } else {
                    throw IOException("MangaFire HTTP ${resp.code}")
                }
            }
            if (shouldRetryWithFreshKeys) {
                invalidateKeys(keys)
                keys = getOrLoadSiteKeys(origin, forceRefresh = true)
            }
        }
        throw IOException("MangaFire API request failed after key refresh")
    }

    private fun signRequest(origin: String, url: HttpUrl, keys: SiteKeys): Request {
        val period = (System.currentTimeMillis() / 1000L / 600L).toString(36)
        val query = url.encodedQuery
        val target = url.encodedPath + if (!query.isNullOrEmpty()) "?$query" else ""
        val mac = hmacSha256(keys.signBytes, "$period\n$target".toByteArray(Charsets.UTF_8))
        val sig = Base64.encodeToString(mac, Base64.URL_SAFE or Base64.NO_WRAP).take(16)
        val vrf = "${keys.prefix}.$period.$sig"
        val signedUrl = url.newBuilder().addQueryParameter("vrf", vrf).build()
        return Request.Builder()
            .url(signedUrl)
            .header("Accept", "application/json")
            .header("Referer", "${origin.trimEnd('/')}/")
            .header("X-Requested-With", "XMLHttpRequest")
            .header("User-Agent", effectiveUa())
            .get()
            .build()
    }

    private fun decodeResponseBody(response: Response, dataKey: ByteArray): String {
        if (response.header("x-enc") != "1") {
            return response.body?.string().orEmpty()
        }
        val body = response.body?.bytes() ?: return ""
        if (body.size <= GCM_IV_SIZE) {
            throw IOException("MangaFire returned truncated encrypted payload")
        }
        val iv = body.copyOfRange(0, GCM_IV_SIZE)
        val cipherBytes = body.copyOfRange(GCM_IV_SIZE, body.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(dataKey, "AES"), GCMParameterSpec(128, iv))
        val deflated = cipher.doFinal(cipherBytes)
        return inflateRaw(deflated)
    }

    private fun inflateRaw(input: ByteArray): String {
        val inflater = Inflater(true)
        return try {
            inflater.setInput(input)
            val buffer = ByteArray(8192)
            val out = ByteArrayOutputStream(input.size * 2)
            while (!inflater.finished()) {
                val count = inflater.inflate(buffer)
                if (count > 0) {
                    out.write(buffer, 0, count)
                } else if (inflater.needsInput() || inflater.needsDictionary()) {
                    break
                }
            }
            out.toString(Charsets.UTF_8.name())
        } finally {
            inflater.end()
        }
    }

    private suspend fun getOrLoadSiteKeys(origin: String, forceRefresh: Boolean): SiteKeys {
        if (!forceRefresh) {
            cachedKeys?.let { return it }
        }
        return keyMutex.withLock {
            if (!forceRefresh) {
                cachedKeys?.let { return@withLock it }
            }
            val loaded = fetchSiteKeys(origin)
            cachedKeys = loaded
            loaded
        }
    }

    private fun invalidateKeys(stale: SiteKeys) {
        synchronized(this) {
            if (cachedKeys === stale) {
                cachedKeys = null
            }
        }
    }

    private suspend fun fetchSiteKeys(origin: String): SiteKeys {
        val homeHtml = client.newCall(
            Request.Builder()
                .url("$origin/")
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                .header("User-Agent", effectiveUa())
                .get()
                .build(),
        ).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw IOException("Failed to fetch MangaFire homepage (HTTP ${resp.code})")
            }
            resp.body?.string().orEmpty()
        }
        val scriptUrl = POLYFILL_SCRIPT_REGEX.find(homeHtml)?.value?.let { resolveMediaUrl(origin, it) }
            ?: throw IOException("MangaFire security script not found on homepage")
        val ctx = resolveWebViewContext()
            ?: throw IOException("WebView unavailable to load MangaFire security keys")
        return withTimeoutOrNull(KEY_WEBVIEW_TIMEOUT_MS) {
            extractKeysViaWebView(ctx, origin, scriptUrl)
        } ?: throw IOException("Timed out extracting MangaFire API keys")
    }

    @SuppressLint("SetJavaScriptEnabled")
    private suspend fun extractKeysViaWebView(
        context: Context,
        origin: String,
        scriptUrl: String,
    ): SiteKeys = withContext(Dispatchers.Main) {
        val deferred = CompletableDeferred<SiteKeys>()
        val mainHandler = Handler(Looper.getMainLooper())
        var webView: WebView? = null
        var destroyed = false
        try {
            val cm = runCatching { CookieManager.getInstance() }.getOrNull()
            runCatching { cm?.setAcceptCookie(true) }
            val bridge = object {
                @JavascriptInterface
                fun onKeys(payload: String) {
                    if (destroyed || deferred.isCompleted) return
                    runCatching {
                        val json = JSONObject(payload)
                        val prefix = json.optString("prefix").trim()
                        val signHex = json.optString("sign").trim()
                        val dataHex = json.optString("data").trim()
                        if (prefix.isNotBlank() && signHex.length >= 32 && dataHex.length >= 32) {
                            deferred.complete(
                                SiteKeys(
                                    prefix = prefix,
                                    signBytes = hexToBytes(signHex),
                                    dataBytes = hexToBytes(dataHex),
                                ),
                            )
                        } else {
                            deferred.completeExceptionally(IOException("Incomplete MangaFire keys extracted"))
                        }
                    }.onFailure { err ->
                        deferred.completeExceptionally(err)
                    }
                }

                @JavascriptInterface
                fun onError(message: String) {
                    if (!destroyed && !deferred.isCompleted) {
                        deferred.completeExceptionally(IOException("MangaFire key loader error: $message"))
                    }
                }
            }
            webView = WebView(context).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.loadsImagesAutomatically = false
                settings.blockNetworkImage = true
                settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                runCatching {
                    val realUa = settings.userAgentString
                    if (!realUa.isNullOrBlank()) cachedWebViewUa = realUa
                }
                addJavascriptInterface(bridge, "HikariMFBridge")
                webViewClient = object : WebViewClient() {
                    override fun shouldInterceptRequest(
                        view: WebView?,
                        request: WebResourceRequest?,
                    ): WebResourceResponse? {
                        val u = request?.url?.toString().orEmpty()
                        if (request?.isForMainFrame != true && BLOCKED_SUBRESOURCE_REGEX.containsMatchIn(u)) {
                            return WebResourceResponse(
                                "text/plain",
                                "utf-8",
                                204,
                                "No Content",
                                emptyMap(),
                                ByteArrayInputStream(ByteArray(0)),
                            )
                        }
                        return super.shouldInterceptRequest(view, request)
                    }
                }
            }
            val html = buildKeysExtractionHtml(scriptUrl)
            webView.loadDataWithBaseURL("$origin/", html, "text/html", "UTF-8", null)
            deferred.await()
        } finally {
            destroyed = true
            mainHandler.removeCallbacksAndMessages(null)
            runCatching {
                webView?.removeJavascriptInterface("HikariMFBridge")
                webView?.stopLoading()
                webView?.destroy()
            }
        }
    }

    private fun buildKeysExtractionHtml(scriptUrl: String): String {
        val safeUrl = JSONObject.quote(scriptUrl)
        return """
            <!doctype html>
            <html>
            <head><meta charset="utf-8"></head>
            <body>
            <script type="module">
              (async () => {
                try {
                  const keys = {};
                  const origImportKey = SubtleCrypto.prototype.importKey;
                  SubtleCrypto.prototype.importKey = function(format, key, algorithm) {
                    try {
                      const algoName = (algorithm && algorithm.name) ? algorithm.name : String(algorithm);
                      const bytes = ArrayBuffer.isView(key)
                        ? new Uint8Array(key.buffer, key.byteOffset, key.byteLength)
                        : new Uint8Array(key);
                      if (bytes.length > 0) {
                        keys[algoName] = Array.from(bytes, (b) => b.toString(16).padStart(2, '0')).join('');
                      }
                    } catch (_) {}
                    return origImportKey.apply(this, arguments);
                  };
                  const site = await import($safeUrl);
                  const candidates = Object.values(site).filter((v) => typeof v === 'function' && v.length === 2);
                  let prefix = '';
                  for (const fn of candidates) {
                    try {
                      const res = await fn({ url: location.origin + '/api/v2/me' }, (cfg) => cfg.url);
                      const outUrl = res && typeof res.url === 'string' ? res.url : '';
                      const vrf = outUrl ? new URL(outUrl, location.origin).searchParams.get('vrf') : null;
                      if (vrf && vrf.includes('.')) {
                        prefix = vrf.split('.')[0];
                        break;
                      }
                    } catch (_) {}
                  }
                  if (prefix && keys['HMAC'] && keys['AES-GCM']) {
                    window.HikariMFBridge.onKeys(JSON.stringify({
                      prefix,
                      sign: keys['HMAC'],
                      data: keys['AES-GCM']
                    }));
                  } else {
                    window.HikariMFBridge.onError(
                      'Missing keys (prefix=' + prefix + ', hmac=' + !!keys['HMAC'] + ', aes=' + !!keys['AES-GCM'] + ')'
                    );
                  }
                } catch (err) {
                  window.HikariMFBridge.onError(String(err && err.message ? err.message : err));
                }
              })();
            </script>
            </body>
            </html>
        """.trimIndent()
    }

    private fun resolveWebViewContext(): Context? {
        val activity = HikariApp.mainActivity
        if (activity != null && !activity.isFinishing && !activity.isDestroyed) {
            return activity
        }
        return runCatching { HikariApp.instance.applicationContext }.getOrNull()
    }

    private fun resolveMediaUrl(origin: String, raw: String): String {
        val trimmed = raw.trim()
        return when {
            trimmed.startsWith("http://", true) || trimmed.startsWith("https://", true) -> trimmed
            trimmed.startsWith("//") -> "https:$trimmed"
            trimmed.startsWith("/") -> "${origin.trimEnd('/')}$trimmed"
            else -> "${origin.trimEnd('/')}/$trimmed"
        }
    }

    private fun pickPoster(poster: JSONObject?): String? {
        if (poster == null) return null
        return listOf("large", "medium", "small")
            .map { poster.optString(it).trim() }
            .firstOrNull { it.isNotBlank() && it != "null" }
    }

    private fun listNames(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        val out = ArrayList<String>(arr.length())
        for (i in 0 until arr.length()) {
            val name = arr.optJSONObject(i)?.optString("name")?.trim().orEmpty()
            if (name.isNotBlank() && name != "null") out.add(name)
        }
        return out
    }

    private fun extractHid(url: String): String {
        val clean = url.substringBefore('?').substringBefore('#').trimEnd('/')
        val readIdx = clean.indexOf("/read/", ignoreCase = true)
        val segment = if (readIdx >= 0) {
            clean.substring(readIdx + "/read/".length).substringBefore('/')
        } else {
            clean.substringAfterLast('/')
        }
        return when {
            '.' in segment -> segment.substringAfterLast('.')
            '-' in segment -> segment.substringBefore('-')
            else -> segment
        }.trim()
    }

    private fun extractChapterEndpoint(rawUrl: String): String? {
        val u = rawUrl.trim()
        if (u.isBlank()) return null
        val chIdx = u.indexOf(CH_PATH_PREFIX, ignoreCase = true)
        if (chIdx >= 0) {
            val id = u.substring(chIdx + CH_PATH_PREFIX.length).substringBefore('?').substringBefore('#').trim('/')
            return if (id.isNotBlank()) "chapters/$id" else null
        }
        val volIdx = u.indexOf(VOL_PATH_PREFIX, ignoreCase = true)
        if (volIdx >= 0) {
            val id = u.substring(volIdx + VOL_PATH_PREFIX.length).substringBefore('?').substringBefore('#').trim('/')
            return if (id.isNotBlank()) "volumes/$id" else null
        }
        if (u.startsWith(VOLUME_PREFIX, ignoreCase = true)) {
            val id = u.removePrefix(VOLUME_PREFIX).trim('/')
            return if (id.isNotBlank()) "volumes/$id" else null
        }
        if (!u.startsWith("http", ignoreCase = true) && !u.startsWith("/")) {
            return "chapters/${u.trim('/')}"
        }
        return null
    }

    private fun formatChapterNumber(number: Float): String {
        val text = number.toString()
        return if (text.endsWith(".0")) text.removeSuffix(".0") else text
    }

    private fun isKeyOrTokenError(body: String): Boolean {
        val lower = body.lowercase(Locale.US)
        return "key_retired" in lower || "invalid_token" in lower || "missing_token" in lower
    }

    private fun hmacSha256(key: ByteArray, data: ByteArray): ByteArray {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(key, "HmacSHA256"))
        return mac.doFinal(data)
    }

    private fun hexToBytes(hex: String): ByteArray {
        val clean = hex.trim()
        val out = ByteArray(clean.length / 2)
        var i = 0
        while (i + 1 < clean.length) {
            out[i / 2] = clean.substring(i, i + 2).toInt(16).toByte()
            i += 2
        }
        return out
    }

    private fun getCachedCatalog(key: String): List<MediaItem>? {
        val entry = catalogCache[key] ?: return null
        if (System.currentTimeMillis() - entry.first > CATALOG_CACHE_TTL_MS) {
            catalogCache.remove(key)
            return null
        }
        return entry.second
    }

    private fun putCachedCatalog(key: String, items: List<MediaItem>) {
        if (items.isNotEmpty()) {
            if (catalogCache.size > 40) catalogCache.clear()
            catalogCache[key] = System.currentTimeMillis() to items
        }
    }

    private fun getCachedDetails(key: String): DetailsBundle? {
        val entry = detailsCache[key] ?: return null
        if (System.currentTimeMillis() - entry.first > DETAILS_CACHE_TTL_MS) {
            detailsCache.remove(key)
            return null
        }
        return entry.second
    }

    private fun putCachedDetails(key: String, bundle: DetailsBundle) {
        if (detailsCache.size > 40) detailsCache.clear()
        detailsCache[key] = System.currentTimeMillis() to bundle
    }
}
