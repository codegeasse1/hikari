// SPDX-License-Identifier: GPL-3.0-or-later
package com.hikari.app.universal

import android.webkit.CookieManager
import com.hikari.app.data.Logs
import com.lagradost.cloudstream3.utils.loadExtractor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import okhttp3.FormBody
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element
import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.Collections
import java.util.Locale
import java.util.concurrent.TimeUnit

class UniversalHtmlHeuristicEngine constructor(
    private val okHttpClient: OkHttpClient,
    private val json: Json,
    private val webViewSniffer: UniversalWebViewSniffer
) {

    companion object {
        private const val MOBILE_UA =
            "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/134.0.0.0 Mobile Safari/537.36"
        private const val DESKTOP_UA =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/134.0.0.0 Safari/537.36"
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    }

    private data class PatternPreset(
        val name: String,
        val cardSelector: String,
        val titleSelector: String,
        val linkSelector: String,
        val posterSelector: String,
        val yearSelector: String,
        val qualitySelector: String
    )

    private val knownPatterns = listOf(
        PatternPreset(
            name = "ToroPlay / AnimeSalt",
            cardSelector = "ul.post-lst li, article.post.dfx, .MovieList .TPostMv, .TPost, .post-lst article",
            titleSelector = "h2.entry-title, .Title, .entry-title, h3, h2, a[title]",
            linkSelector = "a.lnk-blk[href], a[href]",
            posterSelector = "img, picture source, figure img, .post-thumbnail img",
            yearSelector = ".Year, .year, .date, .num-epi, span",
            qualitySelector = ".Qlty, .quality, .typez, .badge"
        ),
        PatternPreset(
            name = "DooPlay / ZetaFlix / MKVKing",
            cardSelector = ".items .item, article.item, .ml-item, .module .content .items article, .owl-item article, .gmr-box-content, article.item-infinite, .site-main article",
            titleSelector = ".data h3, .data h3 a, .mli-info h2, h2.entry-title, .item-title, h3, h2, a[title]",
            linkSelector = "a[href]",
            posterSelector = ".poster img, .content-thumbnail img, img, picture source",
            yearSelector = ".data span, .year, .date, .gmr-duration-item",
            qualitySelector = ".quality, .mli-quality, .gmr-quality-item, .rating"
        ),
        PatternPreset(
            name = "WordPress Streaming Hub",
            cardSelector = "article.latestPost, .post-cards article, .post-cards .post, .movie-card, .recent-movies article, .grid-container article, article.post, .blog-posts article, .post-item",
            titleSelector = "h2.title, h2.entry-title, h3.entry-title, .post-title, h2, h3, a[title]",
            linkSelector = "a[href]",
            posterSelector = "img, picture source, .featured-thumbnail img, .post-thumb img",
            yearSelector = ".post-date, .year, time",
            qualitySelector = ".quality, .badge, .tag, .label"
        ),
        PatternPreset(
            name = "Themesia / AnimeStream",
            cardSelector = ".listupd .bs, .listupd article, .bsx, .uta, .excstf article, .releases article, .anime-card",
            titleSelector = ".tt, .eggtitle, h2[itemprop='headline'], h3, h2, a[title]",
            linkSelector = "a[href]",
            posterSelector = "img, picture source, .limit img",
            yearSelector = ".epx, .year, .sb",
            qualitySelector = ".typez, .status, .eggtype"
        ),
        PatternPreset(
            name = "HiAnime / AniRex / FlixHQ Grid",
            cardSelector = ".film_list-wrap .flw-item, .flw-item, .swiper-slide .item, .film-list .item, .anime-list .item, .movie-list .item",
            titleSelector = ".film-name a, .film-name, h3.film-name, .title, h3, h2, a[title]",
            linkSelector = ".film-poster a[href], .film-name a[href], a[href]",
            posterSelector = ".film-poster img, img, picture source",
            yearSelector = ".fdi-item, .year",
            qualitySelector = ".tick-item, .tick-quality, .film-poster-quality"
        ),
        PatternPreset(
            name = "WordPress HAZ (HindiAnimeZone)",
            cardSelector = ".haz-card, .haz-grid > article, .haz-grid > div",
            titleSelector = ".haz-card-title, h2, h3, a[title]",
            linkSelector = "a.haz-card-link[href], a[href]",
            posterSelector = "img[data-src], img, picture source",
            yearSelector = ".haz-card-year, .year, span",
            qualitySelector = ".haz-card-badge, .badge, .quality"
        ),
        PatternPreset(
            name = "DooPlay Child (MovieLandBD)",
            cardSelector = ".mp-movie-card, .mp-grid > article, .mp-grid > div",
            titleSelector = ".mp-movie-title, h2, h3, a[title]",
            linkSelector = "a.mp-movie-link[href], a[href]",
            posterSelector = ".mp-movie-poster img, img, picture source",
            yearSelector = ".mp-movie-year, .year, span",
            qualitySelector = ".mp-movie-quality, .quality, .badge"
        ),
        PatternPreset(
            name = "WordPress Kadence Grid",
            cardSelector = "article.loop-entry, article.entry, .content-wrap article.post",
            titleSelector = "h2.entry-title a, h2.entry-title, h3.entry-title, a[title]",
            linkSelector = "a.post-thumbnail[href], h2.entry-title a[href], a[href]",
            posterSelector = ".post-thumbnail img, img, picture source",
            yearSelector = "time, .posted-on",
            qualitySelector = ".entry-taxonomies a, .badge"
        ),
        PatternPreset(
            name = "Blogger Post Grid",
            cardSelector = ".blog-posts .post-outer, .post-outer-container, article.post-outer, .blog-post",
            titleSelector = "h3.post-title a, h2.post-title a, .post-title, h3, h2",
            linkSelector = "h3.post-title a[href], h2.post-title a[href], a[href]",
            posterSelector = ".post-thumbnail img, .post-body img, img",
            yearSelector = ".published, time",
            qualitySelector = ".post-labels a, .label"
        ),
        PatternPreset(
            name = "GogoAnime / Classic List",
            cardSelector = "ul.items li, .last_episodes .items li, .anime_list_body li, .video-list li, .episode-wrap, a.card, .card",
            titleSelector = "p.name a, .name a, .name, .episode-title a, .card-title, h3, h2, a[title]",
            linkSelector = "a[href]",
            posterSelector = ".img img, .episode-snapshot img, img, picture source",
            yearSelector = "p.episode, p.released, .year, .card-meta",
            qualitySelector = ".type, .ic-SUB, .ic-DUB, .card-badge"
        ),
        PatternPreset(
            name = "Modern SPA / Tailwind Card Grid",
            cardSelector = ".grid > a, .grid > div, .grid > article, .movies-grid > div, [class*='grid'] > article, [class*='grid'] > a, [class*='card'], main article, section article, .swiper-slide",
            titleSelector = "h1, h2, h3, h4, .title, [class*='title'], [class*='name'], p, a[title]",
            linkSelector = "a[href]",
            posterSelector = "img, picture source, [data-bg], [style*='background']",
            yearSelector = "[class*='year'], time, span",
            qualitySelector = "[class*='quality'], [class*='res'], [class*='badge']"
        )
    )

    private val navBlacklist = listOf(
        "/category/", "/tag/", "/genre/", "/author/", "/page/",
        "/wp-login", "/wp-admin", "/privacy", "/dmca", "/terms",
        "/contact", "/about", "/how-to-download", "/guide", "/tutorial", "save-player-old", "streaming.html", "/telegram",
        "/disclaimer", "/request", "/faq", "/login", "/register",
        "/signup", "/account", "/profile", "/feed", "/comments",
        "/sitemap", "/cookie", "/advertise", "/#", "/provider/",
        "/network/", "/platform/", "/service/", "/ott/"
    )

    private val categoryBlacklist = listOf(
        "home", "login", "sign in", "sign up", "register", "dmca",
        "privacy", "terms", "contact", "about", "disclaimer", "faq",
        "telegram", "whatsapp", "discord", "twitter", "facebook",
        "instagram", "youtube", "request", "how to", "download app",
        "apk", "vpn", "menu", "search", "close", "next", "prev",
        "previous", "account", "profile", "bookmarks", "history",
        "report", "join", "support", "donate", "shop", "store",
        "advertise", "sitemap", "rss", "feed", "comment", "filter",
        "a-z", "az list", "schedule", "random", "all", "all type",
        "all genres", "all years", "all countries", "all qualities",
        "by index", "order", "select"
    )

    private val directStreamHostHints = listOf(
        "hubcloud", "vcloud", "gamerxyt", "hubdrive", "hubcdn", "hblinks",
        "gadgetsweb", "greenmotors", "cryptonewz", "r2.cloudflarestorage.com",
        "cloudflarestorage.com", "video-downloads.googleusercontent.com",
        "gdflix", "filepress", "fastdl",
        "fxlinks", "nexdrive", "gdirect", "pixeldrain", "buzzheavier",
        "gofile", "streamwish", "vidhide", "filemoon", "filelions",
        "lulustream", "earnvids", "vidguard", "streamtape", "dood",
        "ds2play", "d000d", "d0o0d", "voe.sx", "mixdrop", "mp4upload",
        "vidmoly", "streamhub", "vtube", "abyss.to", "as-cdn", "zephyrflick",
        "watchx", "rpmhub", "upns", "p2pplay", "streamp2p", "ok.ru",
        "dailymotion", "vimeo", "sibnet", "sendvid", "uqload", "vidoza",
        "streamsb", "upstream", "wolfstream", "supervideo", "dropload",
        "goodstream", "embedrise", "embedwish", "wishembed", "alions",
        "vidplay", "megacloud", "rapid-cloud", "rabbitstream", "mcloud",
        "hydrax", "fembed", "gcloud", "drive.google", "mega.nz", "mediafire",
        "krakenfiles", "1fichier", "send.cm", "usersdrive", "racaty",
        "kwik", "pahe", "gogo", "embtaku", "s3taku", "awish", "dwish",
        "swish", "strwish", "flaswish", "mwish", "hlswish", "playerwish",
        "cybervynx", "dhtpre", "peytonepre", "vidhideplus", "vidhidepro",
        "vidhidevip", "movearnpre", "dingtezuni", "mivalyo", "ryderjet",
        "vidsrc", "embed.su", "2embed", "autoembed", "multiembed", "superembed",
        "vidlink", "vidbinge", "embedder", "player.", "embed."
    )

    private data class FetchedPage(
        val finalUrl: String,
        val statusCode: Int,
        val contentType: String,
        val body: String
    )

    // =========================================================================
    //  HTTP LAYER + AUTOMATIC CLOUDFLARE / SPA WEBVIEW HYDRATION
    // =========================================================================

    private fun fetchUrl(
        rawUrl: String,
        customHeaders: Map<String, String> = emptyMap(),
        referer: String? = null,
        timeoutMs: Long = 12_000L,
        preferDesktopUa: Boolean = false,
        followMetaRefresh: Boolean = true
    ): FetchedPage {
        val normalized = normalizeInputUrl(rawUrl)
        var page = executeGet(normalized, customHeaders, referer, timeoutMs, preferDesktopUa)

        if (!preferDesktopUa && customHeaders["User-Agent"].isNullOrBlank() &&
            (page.statusCode in listOf(403, 406, 429, 503) || page.body.length < 400)
        ) {
            runCatching {
                val desktopPage = executeGet(normalized, customHeaders, referer, timeoutMs, preferDesktopUa = true)
                if (desktopPage.statusCode in 200..399 && desktopPage.body.length > page.body.length) {
                    page = desktopPage
                }
            }
        }

        if (followMetaRefresh && page.contentType.contains("html", ignoreCase = true) && page.body.length < 120_000) {
            var hops = 0
            while (hops < 2) {
                val metaRedirect = extractMetaRefreshUrl(page.body, page.finalUrl) ?: break
                if (metaRedirect == page.finalUrl || UniversalAdBlocker.isAdOrTrackerUrl(metaRedirect)) break
                val next = runCatching {
                    executeGet(metaRedirect, customHeaders, page.finalUrl, timeoutMs, preferDesktopUa)
                }.getOrNull() ?: break
                page = next
                hops++
            }
        }
        return page
    }

    private fun looksLikeChallengeOrEmptySpa(page: FetchedPage): Boolean {
        if (page.statusCode in listOf(403, 429, 503)) return true
        val lower = page.body.lowercase()
        if (lower.contains("just a moment...") ||
            lower.contains("checking your browser") ||
            lower.contains("cf-browser-verification") ||
            lower.contains("ddos-guard") ||
            lower.contains("turnstile")
        ) {
            return true
        }
        val strippedLen = lower.replace(Regex("<script[\\s\\S]*?</script>"), "")
            .replace(Regex("<style[\\s\\S]*?</style>"), "")
            .replace(Regex("<[^>]+>"), " ")
            .trim()
            .length
        return strippedLen < 220 && (lower.contains("id=\"root\"") || lower.contains("id=\"app\"") || lower.contains("id=\"__next\"") || lower.contains("id=\"__nuxt\""))
    }

    private suspend fun fetchHtmlWithSpaFallback(
        rawUrl: String,
        customHeaders: Map<String, String> = emptyMap(),
        referer: String? = null,
        timeoutMs: Long = 11_000L,
        allowWebViewFallback: Boolean = true
    ): FetchedPage {
        val fetched = runCatching {
            fetchUrl(rawUrl, customHeaders, referer, timeoutMs)
        }.getOrElse {
            FetchedPage(normalizeInputUrl(rawUrl), 0, "text/html", "")
        }

        if (allowWebViewFallback && looksLikeChallengeOrEmptySpa(fetched)) {
            val rendered = webViewSniffer.renderDomHtml(
                targetUrl = fetched.finalUrl.ifBlank { normalizeInputUrl(rawUrl) },
                referer = referer,
                customHeaders = customHeaders,
                timeoutMs = minOf(8_500L, timeoutMs)
            )
            if (rendered != null && rendered.html.length > fetched.body.length) {
                return FetchedPage(
                    finalUrl = rendered.finalUrl,
                    statusCode = 200,
                    contentType = "text/html",
                    body = rendered.html
                )
            }
        }
        return fetched
    }

    private fun executeGet(
        url: String,
        customHeaders: Map<String, String>,
        referer: String?,
        timeoutMs: Long,
        preferDesktopUa: Boolean
    ): FetchedPage {
        val ua = customHeaders["User-Agent"]?.takeIf { it.isNotBlank() }
            ?: if (preferDesktopUa) DESKTOP_UA else MOBILE_UA

        val reqBuilder = Request.Builder()
            .url(url)
            .header("User-Agent", ua)
            .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,application/json;q=0.8,*/*;q=0.7")
            .header("Accept-Language", "en-US,en;q=0.9")
            .header("Upgrade-Insecure-Requests", "1")
            .header("Sec-Fetch-Dest", "document")
            .header("Sec-Fetch-Mode", "navigate")
            .header("Sec-Fetch-Site", if (referer.isNullOrBlank()) "none" else "cross-site")

        if (!referer.isNullOrBlank()) {
            reqBuilder.header("Referer", referer)
        }
        attachWebViewCookiesIfMissing(url, customHeaders, reqBuilder)
        customHeaders.forEach { (k, v) ->
            if (k.isNotBlank() && v.isNotBlank()) reqBuilder.header(k, v)
        }

        val client = okHttpClient.newBuilder()
            .callTimeout(timeoutMs, TimeUnit.MILLISECONDS)
            .connectTimeout(minOf(timeoutMs, 8_000L), TimeUnit.MILLISECONDS)
            .readTimeout(timeoutMs, TimeUnit.MILLISECONDS)
            .build()

        client.newCall(reqBuilder.build()).execute().use { resp ->
            val contentType = resp.header("Content-Type").orEmpty()
            val isBinaryMedia = contentType.startsWith("video/", ignoreCase = true) ||
                contentType.startsWith("audio/", ignoreCase = true) ||
                contentType.contains("octet-stream", ignoreCase = true)
            val bodyStr = if (isBinaryMedia) "" else resp.body?.string().orEmpty()
            return FetchedPage(
                finalUrl = resp.request.url.toString(),
                statusCode = resp.code,
                contentType = contentType,
                body = bodyStr
            )
        }
    }

    private fun postForm(
        url: String,
        fields: Map<String, String>,
        customHeaders: Map<String, String> = emptyMap(),
        referer: String? = null,
        timeoutMs: Long = 9_000L
    ): FetchedPage {
        val formBuilder = FormBody.Builder()
        fields.forEach { (k, v) -> formBuilder.add(k, v) }

        val ua = customHeaders["User-Agent"]?.takeIf { it.isNotBlank() } ?: DESKTOP_UA
        val reqBuilder = Request.Builder()
            .url(url)
            .post(formBuilder.build())
            .header("User-Agent", ua)
            .header("Accept", "*/*")
            .header("Accept-Language", "en-US,en;q=0.9")
            .header("X-Requested-With", "XMLHttpRequest")

        if (!referer.isNullOrBlank()) {
            reqBuilder.header("Referer", referer)
            runCatching { reqBuilder.header("Origin", originOf(referer)) }
        }
        attachWebViewCookiesIfMissing(url, customHeaders, reqBuilder)
        customHeaders.forEach { (k, v) ->
            if (k.isNotBlank() && v.isNotBlank()) reqBuilder.header(k, v)
        }

        val client = okHttpClient.newBuilder()
            .callTimeout(timeoutMs, TimeUnit.MILLISECONDS)
            .build()

        client.newCall(reqBuilder.build()).execute().use { resp ->
            return FetchedPage(
                finalUrl = resp.request.url.toString(),
                statusCode = resp.code,
                contentType = resp.header("Content-Type").orEmpty(),
                body = resp.body?.string().orEmpty()
            )
        }
    }

    private fun postJson(
        url: String,
        jsonBody: String,
        customHeaders: Map<String, String> = emptyMap(),
        referer: String? = null,
        timeoutMs: Long = 10_000L
    ): FetchedPage {
        val ua = customHeaders["User-Agent"]?.takeIf { it.isNotBlank() } ?: DESKTOP_UA
        val reqBuilder = Request.Builder()
            .url(url)
            .post(jsonBody.toRequestBody(JSON_MEDIA_TYPE))
            .header("User-Agent", ua)
            .header("Accept", "application/json, text/plain, */*")
            .header("Content-Type", "application/json")

        if (!referer.isNullOrBlank()) {
            reqBuilder.header("Referer", referer)
            runCatching { reqBuilder.header("Origin", originOf(referer)) }
        }
        customHeaders.forEach { (k, v) ->
            if (k.isNotBlank() && v.isNotBlank()) reqBuilder.header(k, v)
        }

        val client = okHttpClient.newBuilder()
            .callTimeout(timeoutMs, TimeUnit.MILLISECONDS)
            .build()

        client.newCall(reqBuilder.build()).execute().use { resp ->
            return FetchedPage(
                finalUrl = resp.request.url.toString(),
                statusCode = resp.code,
                contentType = resp.header("Content-Type").orEmpty(),
                body = resp.body?.string().orEmpty()
            )
        }
    }

    private fun attachWebViewCookiesIfMissing(
        url: String,
        customHeaders: Map<String, String>,
        reqBuilder: Request.Builder
    ) {
        if (customHeaders.keys.any { it.equals("Cookie", ignoreCase = true) }) return
        runCatching {
            val cookie = CookieManager.getInstance()?.getCookie(url)
            if (!cookie.isNullOrBlank()) {
                reqBuilder.header("Cookie", cookie)
            }
        }
    }

    private fun extractMetaRefreshUrl(html: String, baseUrl: String): String? {
        val m = Regex(
            """<meta[^>]+http-equiv\s*=\s*['"]?refresh['"]?[^>]+content\s*=\s*['"][^'"]*url\s*=\s*([^'"\s>]+)""",
            RegexOption.IGNORE_CASE
        ).find(html) ?: return null
        val raw = m.groupValues[1].trim().trim('\'', '"')
        return UniversalAdBlocker.resolveAbsoluteUrl(raw, baseUrl)
    }

    // =========================================================================
    //  INSPECT & ADD WEBSITE
    // =========================================================================

    suspend fun inspectSite(
        rawUrl: String,
        customHeaders: Map<String, String> = emptyMap()
    ): UniversalScraperInspectResult {
        val normalizedInput = normalizeInputUrl(rawUrl)

        if (isYouTubeHost(normalizedInput)) {
            return inspectYouTubeSite(normalizedInput, customHeaders)
        }
        if (isBilibiliHost(normalizedInput)) {
            return inspectBilibiliSite(normalizedInput, customHeaders)
        }

        var fetched = fetchHtmlWithSpaFallback(normalizedInput, customHeaders, timeoutMs = 12_000L)
        if (fetched.statusCode == 0 || fetched.statusCode == 404 || fetched.statusCode == 410 || fetched.statusCode >= 500 || fetched.body.length < 250) {
            val healedUrl = runCatching { UniversalDomainResolver(okHttpClient).findLiveMirror(normalizedInput) }.getOrNull()
            if (!healedUrl.isNullOrBlank()) {
                val retried = runCatching { fetchHtmlWithSpaFallback(healedUrl, customHeaders, timeoutMs = 12_000L) }.getOrNull()
                if (retried != null && retried.body.length > fetched.body.length) {
                    fetched = retried
                }
            }
        }
        var baseUrl = normalizeCatalogBaseUrl(fetched.finalUrl)
        var cleaned = UniversalAdBlocker.stripAds(fetched.body, baseUrl)
        var doc = cleaned.document
        var blockedCount = cleaned.blockedAdsCount
        val features = mutableListOf<String>()

        val quickProbe = extractAnyCatalogItems(
            doc = doc,
            rawHtml = fetched.body,
            baseUrl = baseUrl,
            siteId = "probe",
            siteName = "probe",
            mediaHint = MediaType.MOVIE,
            stripRedirects = true,
            customHeaders = customHeaders
        )

        if (quickProbe.first.size < 4) {
            val gateUrl = detectLandingGateUrl(doc, fetched.finalUrl)
            if (gateUrl != null && gateUrl != fetched.finalUrl) {
                runCatching {
                    val gateFetched = fetchHtmlWithSpaFallback(gateUrl, customHeaders, referer = fetched.finalUrl)
                    if (gateFetched.body.isNotBlank()) {
                        fetched = gateFetched
                        baseUrl = normalizeCatalogBaseUrl(gateFetched.finalUrl)
                        val gateCleaned = UniversalAdBlocker.stripAds(gateFetched.body, baseUrl)
                        doc = gateCleaned.document
                        blockedCount += gateCleaned.blockedAdsCount
                        features.add("Auto-bypassed landing splash gate")
                    }
                }
            }
        }

        // If static HTML still yielded < 4 real media items (e.g. FlixHUB / AniRex / JS SPA), hydrate via WebView!
        val postGateProbe = extractAnyCatalogItems(
            doc, fetched.body, baseUrl, "probe", "probe", MediaType.MOVIE, true, customHeaders
        )
        if (postGateProbe.first.size < 4) {
            val rendered = webViewSniffer.renderDomHtml(baseUrl, customHeaders = customHeaders, timeoutMs = 8_500L)
            if (rendered != null && rendered.html.isNotBlank()) {
                val rCleaned = UniversalAdBlocker.stripAds(rendered.html, rendered.finalUrl)
                val rProbe = extractAnyCatalogItems(
                    rCleaned.document, rendered.html, rendered.finalUrl, "probe", "probe", MediaType.MOVIE, true, customHeaders
                )
                if (rProbe.first.size > postGateProbe.first.size) {
                    fetched = FetchedPage(rendered.finalUrl, 200, "text/html", rendered.html)
                    baseUrl = normalizeCatalogBaseUrl(rendered.finalUrl)
                    doc = rCleaned.document
                    blockedCount += rCleaned.blockedAdsCount
                    features.add("JS SPA WebView Hydration")
                }
            }
        }

        val originUrl = originOf(baseUrl)
        val rawTitle = extractSiteTitle(doc, originUrl)
        val iconUrl = UniversalAdBlocker.extractWebsiteLogoUrl(doc, baseUrl)

        val lowerBody = fetched.body.lowercase()
        val isWordPress = lowerBody.contains("wp-content") ||
            lowerBody.contains("wp-json") ||
            doc.selectFirst("meta[name='generator']")?.attr("content")?.contains("wordpress", ignoreCase = true) == true
        if (isWordPress) features.add("WordPress CMS")
        if (blockedCount > 0) features.add("Stripped $blockedCount ad/popup elements")

        val siteId = "uscraper_${sha1Short(originUrl)}"
        val searchTemplate = detectSearchTemplate(doc, originUrl)
        val paginationTemplate = detectPaginationTemplate(doc, baseUrl).orEmpty()
        features.add("Search: ${searchTemplate.removePrefix(originUrl)}")
        if (paginationTemplate.isNotBlank()) {
            features.add("Pagination: ${paginationTemplate.removePrefix(originUrl)}")
        }

        val mediaHint = inferSiteMediaHint(rawTitle, baseUrl, doc)
        var (bestItems, bestPattern, methodLabel) = extractBestPatternAndItems(
            doc = doc,
            rawHtml = fetched.body,
            baseUrl = baseUrl,
            originUrl = originUrl,
            siteId = siteId,
            siteName = rawTitle,
            mediaHint = mediaHint,
            isWordPress = isWordPress,
            customHeaders = customHeaders
        )
        if (bestItems.size < 4) {
            val (spItems, spMethod) = trySpecializedSiteCatalog(
                rawHtml = fetched.body,
                doc = doc,
                baseUrl = baseUrl,
                originUrl = originUrl,
                siteId = siteId,
                siteName = rawTitle,
                mediaHint = mediaHint,
                customHeaders = customHeaders,
                page = 1,
                query = null
            )
            if (spItems.size > bestItems.size) {
                bestItems = spItems
                methodLabel = spMethod
            }
        }
        features.add(methodLabel)

        val categories = discoverSiteCategories(doc, baseUrl)
        if (categories.isNotEmpty()) {
            features.add("Detected ${categories.size} genre/category sections")
        }

        var finalPreview = bestItems
        if (finalPreview.size < 4 && categories.isNotEmpty()) {
            for (cat in categories.take(3)) {
                val catItems = runCatching {
                    val cf = fetchHtmlWithSpaFallback(cat.url, customHeaders, referer = baseUrl, timeoutMs = 8_500L)
                    val cDoc = UniversalAdBlocker.stripAds(cf.body, cf.finalUrl).document
                    extractAnyCatalogItems(
                        cDoc, cf.body, cf.finalUrl, siteId, rawTitle, mediaHint, true, customHeaders
                    ).first
                }.getOrDefault(emptyList())
                if (catItems.size > finalPreview.size) {
                    finalPreview = catItems
                    if (finalPreview.size >= 8) break
                }
            }
        }

        val site = UniversalScraperSite(
            id = siteId,
            name = rawTitle,
            baseUrl = baseUrl,
            searchUrlTemplate = searchTemplate,
            paginationTemplate = paginationTemplate,
            iconUrl = iconUrl,
            engineType = bestPattern?.name ?: methodLabel,
            mediaTypeHint = mediaHint,
            enabled = true,
            adBlockEnabled = true,
            stripRedirects = true,
            useWpJsonFallback = isWordPress,
            customHeaders = customHeaders,
            selectors = UniversalScraperSelectors(
                cardSelector = bestPattern?.cardSelector ?: UniversalScraperSelectors().cardSelector,
                titleSelector = bestPattern?.titleSelector ?: UniversalScraperSelectors().titleSelector,
                linkSelector = bestPattern?.linkSelector ?: UniversalScraperSelectors().linkSelector,
                posterSelector = bestPattern?.posterSelector ?: UniversalScraperSelectors().posterSelector,
                yearSelector = bestPattern?.yearSelector ?: UniversalScraperSelectors().yearSelector,
                qualitySelector = bestPattern?.qualitySelector ?: UniversalScraperSelectors().qualitySelector
            ),
            categories = categories,
            createdAtEpochMs = System.currentTimeMillis(),
            lastTestedEpochMs = System.currentTimeMillis(),
            lastItemCount = finalPreview.size
        )

        return UniversalScraperInspectResult(
            site = site,
            previewItems = finalPreview.take(36),
            blockedAdsCount = blockedCount,
            detectedFeatures = features
        )
    }

    // =========================================================================
    //  DEEP MULTI-PAGE & MULTI-GENRE CATALOG SCRAPING
    // =========================================================================

    suspend fun scrapeCatalog(site: UniversalScraperSite, page: Int = 1): List<CatalogRow> {
        val catalogDeadlineMs = System.currentTimeMillis() + 11_500L
        if (isYouTubeHost(site.baseUrl)) {
            return scrapeYouTubeCatalog(site, page)
        }
        if (isBilibiliHost(site.baseUrl)) {
            val bilibiliItems = fetchBilibiliCatalog(site.id, site.name, site.customHeaders)
            if (bilibiliItems.isNotEmpty()) {
                return listOf(
                    CatalogRow(
                        id = "${site.id}_bilibili_p$page",
                        providerId = site.id,
                        providerName = site.name,
                        title = "${site.name} · Anime Catalog",
                        items = bilibiliItems,
                        hasNextPage = false
                    )
                )
            }
        }
        if (site.baseUrl.contains("blakiteanime", ignoreCase = true) ||
            site.baseUrl.contains("blakiteapi", ignoreCase = true)
        ) {
            val blakiteItems = fetchBlakiteApiCatalog(
                originUrl = originOf(site.baseUrl),
                siteId = site.id,
                siteName = site.name,
                customHeaders = site.customHeaders,
                query = null
            )
            if (blakiteItems.isNotEmpty()) {
                val animeSeries = blakiteItems.filter { it.type != MediaType.MOVIE }
                val movies = blakiteItems.filter { it.type == MediaType.MOVIE }
                val blakiteRows = mutableListOf<CatalogRow>()
                if (animeSeries.isNotEmpty()) {
                    blakiteRows.add(
                        CatalogRow(
                            id = "${site.id}_blakite_series_p$page",
                            providerId = site.id,
                            providerName = site.name,
                            title = "${site.name} · Anime Series",
                            items = animeSeries.take(48),
                            hasNextPage = false
                        )
                    )
                }
                if (movies.isNotEmpty()) {
                    blakiteRows.add(
                        CatalogRow(
                            id = "${site.id}_blakite_movies_p$page",
                            providerId = site.id,
                            providerName = site.name,
                            title = "${site.name} · Movies",
                            items = movies.take(36),
                            hasNextPage = false
                        )
                    )
                }
                if (blakiteRows.isNotEmpty()) return blakiteRows
            }
        }

        val targetUrl = resolvePageUrl(site, page, null)
        var fetched = fetchHtmlWithSpaFallback(targetUrl, site.customHeaders, timeoutMs = 8_500L)
        if (page == 1 && (fetched.statusCode == 0 || fetched.statusCode == 404 || fetched.statusCode == 410 || fetched.statusCode >= 500 || fetched.body.length < 250 ||
                fetched.body.contains("<title>Redirecting...", ignoreCase = true) ||
                fetched.body.contains("Coming Soon</title>", ignoreCase = true))
        ) {
            val healed = runCatching { UniversalDomainResolver(okHttpClient).findLiveMirror(site.baseUrl) }.getOrNull()
            if (!healed.isNullOrBlank()) {
                val retried = runCatching { fetchHtmlWithSpaFallback(healed, site.customHeaders, timeoutMs = 8_500L) }.getOrNull()
                if (retried != null && retried.body.length > fetched.body.length) {
                    fetched = retried
                }
            }
        }
        var doc = if (site.adBlockEnabled) {
            UniversalAdBlocker.stripAds(fetched.body, fetched.finalUrl).document
        } else {
            Jsoup.parse(fetched.body, fetched.finalUrl)
        }

        val rows = mutableListOf<CatalogRow>()
        val usedRowTitles = HashSet<String>()

        // 1. Extract main catalog items on this page
        var mainItems = extractCards(
            doc, fetched.finalUrl, site.id, site.name, site.mediaTypeHint, site.stripRedirects, site.selectors, site.customHeaders
        )
        if (mainItems.size < 6) {
            val (better, _, _) = extractBestPatternAndItems(
                doc = doc,
                rawHtml = fetched.body,
                baseUrl = fetched.finalUrl,
                originUrl = originOf(site.baseUrl),
                siteId = site.id,
                siteName = site.name,
                mediaHint = site.mediaTypeHint,
                isWordPress = site.useWpJsonFallback,
                customHeaders = site.customHeaders,
                page = page
            )
            if (better.size > mainItems.size) mainItems = better
        }

        // 1B. Splash / Landing Page Auto-Follow (e.g. animedekho.tv/ -> animedekho.tv/home/ or /series/)
        if (mainItems.size < 4 && page == 1 && System.currentTimeMillis() < catalogDeadlineMs - 2_500L) {
            val siteHost = runCatching { URI(fetched.finalUrl).host?.removePrefix("www.")?.lowercase() }.getOrNull().orEmpty()
            val splashCandidateUrls = doc.select("a[href]")
                .mapNotNull { a -> UniversalAdBlocker.resolveAbsoluteUrl(a.attr("href"), fetched.finalUrl) }
                .filter { cand ->
                    val h = runCatching { URI(cand).host?.removePrefix("www.")?.lowercase() }.getOrNull().orEmpty()
                    val path = runCatching { URI(cand).path.orEmpty().lowercase() }.getOrDefault("")
                    h == siteHost &&
                        !cand.trimEnd('/').equals(fetched.finalUrl.trimEnd('/'), ignoreCase = true) &&
                        (path == "/home" || path == "/home/" || path == "/series" || path == "/series/" ||
                            path == "/browse" || path == "/browse/" || path == "/anime" || path == "/anime/" ||
                            path == "/movies" || path == "/movies/")
                }
                .sortedBy { cand ->
                    val p = runCatching { URI(cand).path.orEmpty().lowercase() }.getOrDefault("")
                    when {
                        p.startsWith("/home") -> 0
                        p.startsWith("/series") -> 1
                        p.startsWith("/browse") -> 2
                        else -> 3
                    }
                }
                .distinct()
                .take(2)

            for (splashNext in splashCandidateUrls) {
                val left = (catalogDeadlineMs - System.currentTimeMillis()).coerceIn(2_000L, 6_000L)
                val nextFetched = runCatching { fetchUrl(splashNext, site.customHeaders, timeoutMs = left) }.getOrNull()
                if (nextFetched != null && nextFetched.statusCode in 200..399 && nextFetched.body.length > 2_000) {
                    val nextDoc = if (site.adBlockEnabled) {
                        UniversalAdBlocker.stripAds(nextFetched.body, nextFetched.finalUrl).document
                    } else {
                        Jsoup.parse(nextFetched.body, nextFetched.finalUrl)
                    }
                    val (sItems, _, _) = extractBestPatternAndItems(
                        doc = nextDoc,
                        rawHtml = nextFetched.body,
                        baseUrl = nextFetched.finalUrl,
                        originUrl = originOf(site.baseUrl),
                        siteId = site.id,
                        siteName = site.name,
                        mediaHint = site.mediaTypeHint,
                        isWordPress = site.useWpJsonFallback,
                        customHeaders = site.customHeaders,
                        page = page
                    )
                    if (sItems.size > mainItems.size) {
                        fetched = nextFetched
                        doc = nextDoc
                        mainItems = sItems
                        if (mainItems.size >= 6) break
                    }
                }
            }
        }

        if (mainItems.size < 4) {
            val (spItems, _) = trySpecializedSiteCatalog(
                rawHtml = fetched.body,
                doc = doc,
                baseUrl = fetched.finalUrl,
                originUrl = originOf(site.baseUrl),
                siteId = site.id,
                siteName = site.name,
                mediaHint = site.mediaTypeHint,
                customHeaders = site.customHeaders,
                page = page,
                query = null
            )
            if (spItems.size > mainItems.size) mainItems = spItems
        }

        // SPA / JS-rendered site fallback (e.g. FlixHUB, AniRex, Aniflix) when static HTML gave < 4 items
        if (mainItems.size < 4 && page == 1 && System.currentTimeMillis() < catalogDeadlineMs - 2_000L) {
            val wvTimeout = (catalogDeadlineMs - System.currentTimeMillis()).coerceIn(3_500L, 7_500L)
            val rendered = webViewSniffer.renderDomHtml(fetched.finalUrl, customHeaders = site.customHeaders, timeoutMs = wvTimeout)
            if (rendered != null && rendered.html.isNotBlank()) {
                val rDoc = if (site.adBlockEnabled) {
                    UniversalAdBlocker.stripAds(rendered.html, rendered.finalUrl).document
                } else {
                    Jsoup.parse(rendered.html, rendered.finalUrl)
                }
                val (rItems, _, _) = extractBestPatternAndItems(
                    doc = rDoc,
                    rawHtml = rendered.html,
                    baseUrl = rendered.finalUrl,
                    originUrl = originOf(site.baseUrl),
                    siteId = site.id,
                    siteName = site.name,
                    mediaHint = site.mediaTypeHint,
                    isWordPress = site.useWpJsonFallback,
                    customHeaders = site.customHeaders,
                    page = page
                )
                if (rItems.size > mainItems.size) {
                    fetched = FetchedPage(rendered.finalUrl, 200, "text/html", rendered.html)
                    doc = rDoc
                    mainItems = rItems
                }
            }
        }

        val detectedNextUrl = detectNextPageUrl(doc, fetched.finalUrl, page + 1)
        val detectedPagTemplate = site.paginationTemplate.takeIf { it.isNotBlank() }
            ?: detectPaginationTemplate(doc, fetched.finalUrl).orEmpty()

        // 2. TIME-BOXED MULTI-PAGE HARVEST (only if plenty of budget remains so Home NEVER times out!)
        if (page == 1 && mainItems.isNotEmpty() && mainItems.size < 36 &&
            System.currentTimeMillis() < catalogDeadlineMs - 4_500L
        ) {
            val extraPageUrls = buildList {
                if (detectedNextUrl != null) add(detectedNextUrl)
                if (detectedPagTemplate.isNotBlank()) {
                    val p2 = detectedPagTemplate.replace("{page}", "2")
                    if (p2 !in this && p2 != fetched.finalUrl) add(p2)
                }
            }.distinct().take(1)

            if (extraPageUrls.isNotEmpty()) {
                val extraBudget = (catalogDeadlineMs - System.currentTimeMillis() - 3_500L).coerceIn(1_800L, 3_500L)
                val extraItems = coroutineScope {
                    extraPageUrls.map { pUrl ->
                        async {
                            withTimeoutOrNull(extraBudget) {
                                scrapeSinglePageItems(site, pUrl, fetched.finalUrl)
                            }.orEmpty()
                        }
                    }.awaitAll().flatten()
                }
                if (extraItems.isNotEmpty()) {
                    val seen = mainItems.mapTo(HashSet()) { it.url }
                    val merged = mainItems.toMutableList()
                    extraItems.forEach { if (seen.add(it.url)) merged.add(it) }
                    mainItems = merged
                }
            }
        }

        // 3. Extract distinct homepage visual sections (Trending / Latest / Popular / Movies / Series...)
        if (page == 1) {
            val homepageSections = extractHomepageSections(doc, fetched.finalUrl, site)
            homepageSections.forEach { row ->
                val norm = row.title.lowercase(Locale.US)
                if (row.items.size >= 3 && usedRowTitles.add(norm)) {
                    rows.add(row)
                }
            }
        }

        // Always put the rich multi-page Latest / Browse row first if no homepage row already covers it
        if (mainItems.isNotEmpty()) {
            val latestTitle = "${site.name} · Latest"
            if (rows.isEmpty() || mainItems.size > (rows.firstOrNull()?.items?.size ?: 0) + 6) {
                if (usedRowTitles.add(latestTitle.lowercase(Locale.US))) {
                    rows.add(
                        0,
                        CatalogRow(
                            id = "${site.id}_latest_$page",
                            providerId = site.id,
                            providerName = site.name,
                            title = latestTitle,
                            items = mainItems.take(60),
                            hasNextPage = detectedNextUrl != null || mainItems.size >= 16
                        )
                    )
                }
            }
        }

        // 4. TIME-BOXED Multi-Genre / Multi-Category Row Discovery (hard-capped so Home NEVER times out!)
        val catRemainingMs = catalogDeadlineMs - System.currentTimeMillis()
        if (page == 1 && rows.size < 5 && catRemainingMs > 3_200L) {
            val categories = (site.categories + discoverSiteCategories(doc, fetched.finalUrl))
                .distinctBy { it.url.trimEnd('/').lowercase() }
                .filterNot { it.url.trimEnd('/').equals(fetched.finalUrl.trimEnd('/'), ignoreCase = true) }

            val targetExtraRows = (6 - rows.size).coerceIn(0, 5)
            if (targetExtraRows > 0 && categories.isNotEmpty()) {
                val semaphore = Semaphore(4)
                val catBudget = (catRemainingMs - 600L).coerceIn(2_200L, 4_500L)
                val catRows = withTimeoutOrNull(catBudget) {
                    coroutineScope {
                        categories.take(targetExtraRows + 1).map { cat ->
                            async {
                                semaphore.withPermit {
                                    withTimeoutOrNull((catBudget - 250L).coerceAtLeast(1_800L)) {
                                        scrapeCategoryRow(site, cat)
                                    }
                                }
                            }
                        }.awaitAll().filterNotNull()
                    }
                }.orEmpty()
                for (catRow in catRows) {
                    val norm = catRow.title.lowercase(Locale.US)
                    if (catRow.items.size >= 3 && usedRowTitles.add(norm)) {
                        rows.add(catRow)
                        if (rows.size >= 8) break
                    }
                }
            }
        }

        // 5. Smart fallback grouping rows if the site has no navigable categories
        if (rows.size <= 1 && mainItems.size >= 6) {
            val movies = mainItems.filter { it.type == MediaType.MOVIE }
            val series = mainItems.filter { it.type == MediaType.TV_SERIES }
            val anime = mainItems.filter { it.type == MediaType.ANIME || it.type == MediaType.CARTOON }
            val uhd = mainItems.filter {
                val q = "${it.qualityLabel.orEmpty()} ${it.title}".lowercase()
                q.contains("4k") || q.contains("2160") || q.contains("uhd")
            }
            val hindiDual = mainItems.filter {
                val t = "${it.qualityLabel.orEmpty()} ${it.title}".lowercase()
                t.contains("hindi") || t.contains("dual audio") || t.contains("dub")
            }

            fun addGroup(suffix: String, list: List<MediaSummary>) {
                if (list.size >= 3 && list.size < mainItems.size) {
                    val rowTitle = "${site.name} · $suffix"
                    if (usedRowTitles.add(rowTitle.lowercase(Locale.US))) {
                        rows.add(
                            CatalogRow(
                                id = "${site.id}_${sha1Short(suffix)}_$page",
                                providerId = site.id,
                                providerName = site.name,
                                title = rowTitle,
                                items = list.take(36),
                                hasNextPage = false
                            )
                        )
                    }
                }
            }

            addGroup("Movies", movies)
            addGroup("Web Series & TV", series)
            addGroup("Anime & Cartoons", anime)
            addGroup("4K & Ultra HD", uhd)
            addGroup("Hindi & Dual Audio", hindiDual)
        }

        return rows
    }

    private fun scrapeSinglePageItems(
        site: UniversalScraperSite,
        pageUrl: String,
        referer: String
    ): List<MediaSummary> {
        val fetched = runCatching {
            fetchUrl(pageUrl, site.customHeaders, referer = referer, timeoutMs = 6_000L)
        }.getOrNull() ?: return emptyList()
        if (fetched.statusCode !in 200..399 || fetched.body.isBlank()) return emptyList()
        val doc = if (site.adBlockEnabled) {
            UniversalAdBlocker.stripAds(fetched.body, fetched.finalUrl).document
        } else {
            Jsoup.parse(fetched.body, fetched.finalUrl)
        }
        var items = extractCards(
            doc, fetched.finalUrl, site.id, site.name, site.mediaTypeHint, site.stripRedirects, site.selectors, site.customHeaders
        )
        if (items.size < 4) {
            val (fb, _) = extractAnyCatalogItems(
                doc, fetched.body, fetched.finalUrl, site.id, site.name, site.mediaTypeHint, site.stripRedirects, site.customHeaders
            )
            if (fb.size > items.size) items = fb
        }
        return items
    }

    private suspend fun scrapeCategoryRow(
        site: UniversalScraperSite,
        category: UniversalScraperCategory
    ): CatalogRow? {
        return try {
            val fetched = fetchUrl(category.url, site.customHeaders, referer = site.baseUrl, timeoutMs = 7_000L)
            if (fetched.statusCode !in 200..399 || fetched.body.isBlank()) return null
            val doc = if (site.adBlockEnabled) {
                UniversalAdBlocker.stripAds(fetched.body, fetched.finalUrl).document
            } else {
                Jsoup.parse(fetched.body, fetched.finalUrl)
            }
            var items = extractCards(
                doc, fetched.finalUrl, site.id, site.name, site.mediaTypeHint, site.stripRedirects, site.selectors, site.customHeaders
            )
            if (items.size < 4) {
                val (fallback, _) = extractAnyCatalogItems(
                    doc, fetched.body, fetched.finalUrl, site.id, site.name, site.mediaTypeHint, site.stripRedirects, site.customHeaders
                )
                if (fallback.size > items.size) items = fallback
            }
            if (items.size < 3) return null

            // If category page 1 is short (< 16 items) and has a detected page 2 `[1] [2]`, pull page 2 too!
            val nextUrl = detectNextPageUrl(doc, fetched.finalUrl, 2)
            if (items.size < 16 && nextUrl != null) {
                val p2 = runCatching { scrapeSinglePageItems(site, nextUrl, fetched.finalUrl) }.getOrDefault(emptyList())
                if (p2.isNotEmpty()) {
                    val seen = items.mapTo(HashSet()) { it.url }
                    items = items + p2.filter { seen.add(it.url) }
                }
            }

            val taggedItems = items.take(36).map { item ->
                val mergedGenres = (item.genres + category.name).distinct().take(4)
                item.copy(genres = mergedGenres)
            }
            CatalogRow(
                id = "${site.id}_cat_${sha1Short(category.url)}",
                providerId = site.id,
                providerName = site.name,
                title = "${site.name} · ${category.name}",
                items = taggedItems,
                hasNextPage = nextUrl != null
            )
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            null
        }
    }

    // =========================================================================
    //  UNIVERSAL PAGINATION ENGINE ([1] [2] [3]..., ?page=N, /page/N/, rel=next)
    // =========================================================================

    private fun resolvePageUrl(site: UniversalScraperSite, page: Int, doc: Document?): String {
        if (page <= 1) return site.baseUrl
        if (site.paginationTemplate.contains("{page}")) {
            return site.paginationTemplate.replace("{page}", page.toString())
        }
        if (doc != null) {
            detectNextPageUrl(doc, site.baseUrl, page)?.let { return it }
        }
        val trimmed = site.baseUrl.trimEnd('/')
        return when {
            trimmed.contains("page=", ignoreCase = true) ->
                trimmed.replace(Regex("""([?&]page=)\d+""", RegexOption.IGNORE_CASE), "$1$page")
            trimmed.contains("paged=", ignoreCase = true) ->
                trimmed.replace(Regex("""([?&]paged=)\d+""", RegexOption.IGNORE_CASE), "$1$page")
            trimmed.contains("?") -> "$trimmed&page=$page"
            else -> "$trimmed/page/$page/"
        }
    }

    private fun detectNextPageUrl(doc: Document, currentUrl: String, targetPageNum: Int): String? {
        // 1. Explicit semantic rel="next"
        doc.selectFirst("link[rel='next'][href], a[rel='next'][href]")?.attr("href")?.let { href ->
            UniversalAdBlocker.resolveAbsoluteUrl(href, currentUrl)?.let { abs ->
                if (!UniversalAdBlocker.isAdOrTrackerUrl(abs) && abs != currentUrl) return abs
            }
        }

        // 2. Numbered pagination containers like `[1] [2] [3] ... [1,638]` (e.mkvking.fans, WP-PageNavi, Bootstrap, Tailwind)
        val pagContainers = doc.select(
            ".pagination, .wp-pagenavi, .nav-links, .page-numbers, .pager, ul.pages, " +
                "nav[aria-label*='pag' i], [class*='paginat'], .pagenav, .pagination-list"
        )
        val pagLinks = if (pagContainers.isNotEmpty()) {
            pagContainers.select("a[href]")
        } else {
            doc.select("a.next[href], a.nextpostslink[href], a.page-numbers[href], a[href*='/page/'], a[href*='page='], a[href*='paged=']")
        }

        val targetStr = targetPageNum.toString()
        // Pass A: exact match for numbered button [2], [3], etc.
        for (a in pagLinks) {
            val txt = cleanText(a.text())
            if (txt == targetStr) {
                val abs = UniversalAdBlocker.resolveAbsoluteUrl(a.attr("href"), currentUrl) ?: continue
                if (!UniversalAdBlocker.isAdOrTrackerUrl(abs) && abs != currentUrl) return abs
            }
        }

        // Pass B: explicit Next / » / › button
        for (a in pagLinks) {
            val txt = cleanText(a.text()).lowercase()
            val cls = a.className().lowercase()
            val aria = a.attr("aria-label").lowercase()
            val isNext = txt in setOf("next", "next »", "next page", "»", "›", ">", "older", "older posts", "→") ||
                cls.contains("next") ||
                aria.contains("next")
            if (isNext) {
                val abs = UniversalAdBlocker.resolveAbsoluteUrl(a.attr("href"), currentUrl) ?: continue
                if (!UniversalAdBlocker.isAdOrTrackerUrl(abs) && abs != currentUrl) return abs
            }
        }

        // Pass C: any page URL matching `/page/2` or `?page=2` or `&paged=2`
        val pageUrlRegex = Regex("""(?:/page/|[?&](?:page|paged|p)=)$targetPageNum(?:/|&|$)""", RegexOption.IGNORE_CASE)
        for (a in doc.select("a[href]")) {
            val abs = UniversalAdBlocker.resolveAbsoluteUrl(a.attr("href"), currentUrl) ?: continue
            if (pageUrlRegex.containsMatchIn(abs) && !UniversalAdBlocker.isAdOrTrackerUrl(abs) && abs != currentUrl) {
                return abs
            }
        }
        return null
    }

    private fun detectPaginationTemplate(doc: Document, baseUrl: String): String? {
        val page2Url = detectNextPageUrl(doc, baseUrl, 2) ?: return null
        return when {
            Regex("""/page/2(/|\?|$)""", RegexOption.IGNORE_CASE).containsMatchIn(page2Url) ->
                page2Url.replace(Regex("""(/page/)2(/|\?|$)""", RegexOption.IGNORE_CASE), "$1{page}$2")
            Regex("""([?&](?:page|paged|p)=)2(&|$)""", RegexOption.IGNORE_CASE).containsMatchIn(page2Url) ->
                page2Url.replace(Regex("""([?&](?:page|paged|p)=)2(&|$)""", RegexOption.IGNORE_CASE), "$1{page}$2")
            Regex("""/2/?$""").containsMatchIn(page2Url) ->
                page2Url.replace(Regex("""/2(/?)$"""), "/{page}$1")
            else -> null
        }
    }

    private fun extractHomepageSections(
        doc: Document,
        baseUrl: String,
        site: UniversalScraperSite
    ): List<CatalogRow> {
        val out = mutableListOf<CatalogRow>()
        val containers = doc.select(
            "section, .module, .widget, .block_area, .bixbox, .slider-container, " +
                ".movies-list-wrap, .home-section, [class*='section']"
        )
        val seenHeadings = HashSet<String>()

        for (container in containers) {
            if (container.closest("header, nav, footer, .sidebar, aside") != null) continue
            val headingEl = container.selectFirst(
                "> header h2, > header h3, > .section-header h2, > .releases h2, > .releases h3, " +
                    "> .head-main-nav h2, > .widget-title, > .section-title, > .cat-heading, > h2, > h3"
            ) ?: continue
            val rawHeading = cleanSectionHeading(headingEl.text())
            if (rawHeading.length !in 3..46) continue
            if (categoryBlacklist.any { rawHeading.equals(it, ignoreCase = true) }) continue
            if (!seenHeadings.add(rawHeading.lowercase(Locale.US))) continue

            val miniDoc = Jsoup.parseBodyFragment(container.outerHtml(), baseUrl)
            var sectionItems = extractCards(
                miniDoc, baseUrl, site.id, site.name, site.mediaTypeHint, site.stripRedirects, site.selectors, site.customHeaders
            )
            if (sectionItems.size < 3) {
                for (pat in knownPatterns) {
                    val candidate = extractCards(
                        miniDoc, baseUrl, site.id, site.name, site.mediaTypeHint, site.stripRedirects,
                        UniversalScraperSelectors(
                            cardSelector = pat.cardSelector,
                            titleSelector = pat.titleSelector,
                            linkSelector = pat.linkSelector,
                            posterSelector = pat.posterSelector,
                            yearSelector = pat.yearSelector,
                            qualitySelector = pat.qualitySelector
                        ),
                        site.customHeaders
                    )
                    if (candidate.size > sectionItems.size) sectionItems = candidate
                }
            }
            if (sectionItems.size < 3) {
                val fb = extractFallbackAnchorCards(
                    miniDoc, baseUrl, site.id, site.name, site.mediaTypeHint, site.stripRedirects, site.customHeaders
                )
                if (fb.size > sectionItems.size) sectionItems = fb
            }

            if (sectionItems.size >= 3) {
                out.add(
                    CatalogRow(
                        id = "${site.id}_sec_${sha1Short(rawHeading)}",
                        providerId = site.id,
                        providerName = site.name,
                        title = "${site.name} · $rawHeading",
                        items = sectionItems.take(30).map { item ->
                            item.copy(genres = (item.genres + rawHeading).distinct().take(4))
                        },
                        hasNextPage = false
                    )
                )
            }
            if (out.size >= 10) break
        }
        return out
    }

    private fun discoverSiteCategories(doc: Document, baseUrl: String): List<UniversalScraperCategory> {
        val baseHost = runCatching { URI(baseUrl).host?.removePrefix("www.")?.lowercase() }.getOrNull().orEmpty()
        val results = mutableListOf<UniversalScraperCategory>()
        val seenUrls = HashSet<String>()
        val seenNames = HashSet<String>()

        val navLinks = doc.select(
            "nav a[href], header a[href], .menu a[href], .sub-menu a[href], " +
                ".genres a[href], .categories a[href], .genre-list a[href], " +
                ".nav-menu a[href], .main-menu a[href], .cat-item a[href], " +
                ".sidebar a[href*='genre'], .sidebar a[href*='category'], " +
                "a[href*='/category/'], a[href*='/genre/'], a[href*='/genres/']"
        )

        val priorityKeywords = listOf(
            "trending", "popular", "latest", "bollywood", "hollywood", "dual audio",
            "hindi", "web series", "series", "tv show", "movies", "anime", "cartoon",
            "south", "k-drama", "kdrama", "4k", "2160p", "1080p", "action", "adventure",
            "comedy", "drama", "horror", "thriller", "sci-fi", "fantasy", "romance",
            "animation", "dubbed", "subbed", "ongoing", "completed", "top rated",
            "netflix", "prime", "disney", "marvel", "documentary", "crime", "mystery"
        )

        data class ScoredCat(val cat: UniversalScraperCategory, val score: Int)
        val scored = mutableListOf<ScoredCat>()

        fun consider(rawLabel: String, rawHref: String, bonus: Int = 0) {
            if (rawHref.isBlank() || rawHref.startsWith("#")) return
            val resolved = UniversalAdBlocker.resolveAbsoluteUrl(rawHref, baseUrl) ?: return
            if (UniversalAdBlocker.isAdOrTrackerUrl(resolved)) return

            val uri = runCatching { URI(resolved) }.getOrNull() ?: return
            val host = uri.host?.removePrefix("www.")?.lowercase().orEmpty()
            if (baseHost.isNotBlank() && host != baseHost) return

            val path = uri.path.orEmpty().lowercase()
            if ((path.isBlank() || path == "/") && uri.query.isNullOrBlank()) return
            if (listOf("/wp-login", "/wp-admin", "/privacy", "/dmca", "/terms", "/contact", "/about", "/telegram", "/how-to", "/episode/", "/watch/").any { path.contains(it) }) {
                return
            }

            val label = cleanSectionHeading(rawLabel)
            if (label.length !in 3..30) return
            val lowerLabel = label.lowercase(Locale.US)
            if (categoryBlacklist.any { lowerLabel == it || lowerLabel.startsWith("$it ") }) return
            if (Regex("""^\d+$""").matches(lowerLabel)) return
            if (UniversalAdBlocker.isAdLabel(label)) return

            val normUrl = resolved.trimEnd('/').lowercase()
            if (!seenUrls.add(normUrl) || !seenNames.add(lowerLabel)) return

            var score = 10 + bonus
            if (path.contains("/category/") || path.contains("/genre/") || path.contains("/genres/")) score += 35
            if (priorityKeywords.any { lowerLabel.contains(it) || path.contains(it.replace(" ", "-")) }) score += 50
            if (lowerLabel.split(" ").size <= 3) score += 10
            if (Regex("""(19\d{2}|20\d{2})""").containsMatchIn(lowerLabel) && !lowerLabel.contains("202")) score -= 30

            scored.add(ScoredCat(UniversalScraperCategory(name = label, url = resolved), score))
        }

        for (a in navLinks) {
            consider(a.text().ifBlank { a.attr("title") }, a.attr("href"))
        }

        // Also discover genre filter <select> dropdowns (e.g. e.mkvking.fans `All Genres` / `All Type` form!)
        doc.select("select[name*='genre' i], select[id*='genre' i], select[name*='cat' i], select[name*='type' i]").forEach { sel ->
            val form = sel.closest("form")
            val formAction = form?.attr("action")?.takeIf { it.isNotBlank() } ?: originOf(baseUrl)
            val paramName = sel.attr("name").takeIf { it.isNotBlank() } ?: return@forEach
            sel.select("option[value]").take(14).forEach { opt ->
                val v = opt.attr("value").trim()
                val label = cleanSectionHeading(opt.text())
                if (v.isBlank() || v == "0" || v.equals("all", true) || label.isBlank()) return@forEach
                val url = when {
                    v.startsWith("http", true) || v.startsWith("/") -> v
                    else -> {
                        val absAction = UniversalAdBlocker.resolveAbsoluteUrl(formAction, baseUrl) ?: originOf(baseUrl)
                        val sep = if (absAction.contains("?")) "&" else "?"
                        "$absAction$sep$paramName=${URLEncoder.encode(v, "UTF-8")}"
                    }
                }
                consider(label, url, bonus = 15)
            }
        }

        scored.sortedByDescending { it.score }
            .take(15)
            .forEach { results.add(it.cat) }
        return results
    }

    // =========================================================================
    //  SEARCH
    // =========================================================================

    suspend fun search(site: UniversalScraperSite, query: String, page: Int = 1): List<MediaSummary> {
        val q = query.trim()
        if (q.isBlank()) return emptyList()

        if (isYouTubeHost(site.baseUrl)) {
            return searchYouTube(site, q)
        }
        if (isBilibiliHost(site.baseUrl)) {
            val allBili = fetchBilibiliCatalog(site.id, site.name, site.customHeaders)
            val matched = allBili.filter { it.title.contains(q, ignoreCase = true) }
            if (matched.isNotEmpty()) return matched.take(40)
        }

        val encoded = URLEncoder.encode(q, "UTF-8")
        val searchUrl = site.searchUrlTemplate.ifBlank { "${originOf(site.baseUrl)}/?s={query}" }
            .replace("{query}", encoded)

        var items = runCatching {
            val fetched = fetchHtmlWithSpaFallback(searchUrl, site.customHeaders, referer = site.baseUrl)
            val doc = if (site.adBlockEnabled) {
                UniversalAdBlocker.stripAds(fetched.body, fetched.finalUrl).document
            } else {
                Jsoup.parse(fetched.body, fetched.finalUrl)
            }
            var found = extractCards(
                doc, fetched.finalUrl, site.id, site.name, site.mediaTypeHint, site.stripRedirects, site.selectors, site.customHeaders
            )
            if (found.size < 2) {
                val (any, _) = extractAnyCatalogItems(
                    doc, fetched.body, fetched.finalUrl, site.id, site.name, site.mediaTypeHint, site.stripRedirects, site.customHeaders
                )
                if (any.size > found.size) found = any
            }
            found
        }.getOrDefault(emptyList())

        if (items.isEmpty()) {
            val (spSearch, _) = trySpecializedSiteCatalog(
                rawHtml = "",
                doc = Document(site.baseUrl),
                baseUrl = site.baseUrl,
                originUrl = originOf(site.baseUrl),
                siteId = site.id,
                siteName = site.name,
                mediaHint = site.mediaTypeHint,
                customHeaders = site.customHeaders,
                page = page,
                query = q
            )
            if (spSearch.isNotEmpty()) items = spSearch
        }
        if (items.isEmpty() && site.useWpJsonFallback) {
            items = tryWordPressJson(
                originOf(site.baseUrl), site.id, site.name, site.mediaTypeHint, page, q, site.customHeaders
            )
        }
        return items.take(40)
    }

    // =========================================================================
    //  DETAILS & MULTI-SEASON EPISODE LOADER
    // =========================================================================

    private data class CachedDetails(val atMs: Long, val value: MediaDetails)
    private val detailsCache = object : LinkedHashMap<String, CachedDetails>(48, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, CachedDetails>?): Boolean =
            size > 48
    }
    private val detailsCacheTtlMs = 5L * 60L * 1000L

    private fun getCachedDetails(key: String): MediaDetails? = synchronized(detailsCache) {
        val hit = detailsCache[key] ?: return null
        if (System.currentTimeMillis() - hit.atMs > detailsCacheTtlMs) {
            detailsCache.remove(key)
            null
        } else hit.value
    }

    private fun putCachedDetails(key: String, value: MediaDetails): MediaDetails {
        if (value.episodes.isNotEmpty() || value.plot?.isNotBlank() == true) {
            synchronized(detailsCache) {
                detailsCache[key] = CachedDetails(System.currentTimeMillis(), value)
            }
        }
        return value
    }

    suspend fun loadDetails(
        site: UniversalScraperSite,
        url: String,
        onChaptersProgress: ((List<Episode>) -> Unit)? = null,
    ): MediaDetails {
        val cacheKey = "${site.id}|${url.trim().substringBefore('#')}"
        getCachedDetails(cacheKey)?.let { cached ->
            if (onChaptersProgress != null && cached.episodes.isNotEmpty()) {
                runCatching { onChaptersProgress(cached.episodes) }
            }
            return cached
        }
        return loadDetailsUncached(site, url, onChaptersProgress).also { putCachedDetails(cacheKey, it) }
    }

    private suspend fun loadDetailsUncached(
        site: UniversalScraperSite,
        url: String,
        onChaptersProgress: ((List<Episode>) -> Unit)? = null,
    ): MediaDetails {
        if (isYouTubeHost(url) || isYouTubeHost(site.baseUrl)) {
            return loadYouTubeDetails(site, url)
        }
        if (url.contains("bilibili.tv", ignoreCase = true) || isBilibiliHost(site.baseUrl)) {
            loadBilibiliDetails(site, url)?.let { return it }
        }
        if (url.contains("?anime=", ignoreCase = true) || site.baseUrl.contains("animeverse-web.github.io", ignoreCase = true)) {
            loadFirebaseAnimeVerseDetails(site, url)?.let { return it }
        }
        if (url.contains("blakite_key=", ignoreCase = true)) {
            loadBlakiteApiDetails(site, url)?.let { return it }
        }

        val fetched = fetchHtmlWithSpaFallback(url, site.customHeaders, referer = site.baseUrl)
        var activeUrl = fetched.finalUrl
        var activeHtml = fetched.body
        var doc = if (site.adBlockEnabled) {
            UniversalAdBlocker.stripAds(activeHtml, activeUrl).document
        } else {
            Jsoup.parse(activeHtml, activeUrl)
        }

        val title = cleanText(doc.selectFirst("h1.entry-title, h1.title, .data h1, .film-name, main h1, h1")?.text())
            .ifBlank { cleanText(doc.selectFirst("meta[property='og:title']")?.attr("content")) }
            .ifBlank { doc.title().split(Regex("[|\\-–—]")).firstOrNull()?.trim().orEmpty() }
            .ifBlank { "Untitled" }

        var posterUrl = doc.selectFirst(".poster img, .post-thumbnail img, .thumb img, .wp-post-image, .film-poster img, .anime-poster img, article img, main img")
            ?.let { resolveImageUrl(it, activeUrl) }
            ?: doc.selectFirst("meta[property='og:image']")?.attr("content")?.let { UniversalAdBlocker.normalizePosterUrl(it, activeUrl) }
            ?: doc.selectFirst("meta[name='twitter:image']")?.attr("content")?.let { UniversalAdBlocker.normalizePosterUrl(it, activeUrl) }
            ?: doc.selectFirst("link[rel='image_src']")?.attr("href")?.let { UniversalAdBlocker.normalizePosterUrl(it, activeUrl) }
        if (posterUrl.isNullOrBlank()) {
            // SPA pages (comix & friends) keep the cover in inline hydration
            // JSON (poster: {medium/large}) and have no og:image / server <img>.
            posterUrl = posterFromJsonScripts(doc, activeUrl, activeUrl)
        }

        val plot = cleanText(doc.selectFirst(site.selectors.plotSelector)?.text())
            .ifBlank { cleanText(doc.selectFirst("meta[property='og:description']")?.attr("content")) }
            .ifBlank { cleanText(doc.selectFirst("meta[name='description']")?.attr("content")) }
            .takeIf { it.isNotBlank() }

        val tags = doc.select(".sgeneros a, .genres a, .cat-links a, a[rel='tag'], .tags a, .genxed a")
            .mapNotNull { cleanText(it.text()).takeIf { t -> t.isNotBlank() && t.length < 32 } }
            .distinct()
            .take(10)

        // Clone DOM and strip sidebar/related-post blocks so cross-anime recommendations
        // (e.g. Naruto links inside Classroom of the Elite) NEVER leak into episodes/seasons!
        val scopedEpisodeDoc = doc.clone().apply {
            select("aside, #sidebar, .sidebar, .related, .related-posts, .haz-related, .more-like-this, .yarpp-related, .widget, footer, nav, .post-navigation, .comments-area").remove()
        }
        var playUrl = activeUrl
        var rawEpisodes = extractAllEpisodes(site, scopedEpisodeDoc, activeHtml, activeUrl)

        // If info/category page has a "Watch Now" / "Watch Episode 1" CTA pointing to /watch/...,
        // follow it ONLY within the sidebar-stripped scoped document so trending/related shows
        // (e.g. Solo Leveling links inside Naruto's page) can NEVER hijack playDataUrl!
        val watchCtaUrl = findWatchNowCtaUrl(scopedEpisodeDoc, activeUrl, title)
        if (watchCtaUrl != null && !watchCtaUrl.equals(activeUrl, ignoreCase = true)) {
            playUrl = watchCtaUrl
            if (rawEpisodes.isEmpty()) {
                val watchFetched = runCatching {
                    fetchHtmlWithSpaFallback(watchCtaUrl, site.customHeaders, referer = activeUrl)
                }.getOrNull()
                if (watchFetched != null && watchFetched.body.length > 300) {
                    val watchDoc = if (site.adBlockEnabled) {
                        UniversalAdBlocker.stripAds(watchFetched.body, watchFetched.finalUrl).document
                    } else {
                        Jsoup.parse(watchFetched.body, watchFetched.finalUrl)
                    }
                    val watchEps = extractAllEpisodes(site, watchDoc, watchFetched.body, watchFetched.finalUrl)
                    if (watchEps.isNotEmpty()) {
                        rawEpisodes = watchEps
                        activeUrl = watchFetched.finalUrl
                        activeHtml = watchFetched.body
                        doc = watchDoc
                    }
                }
            }
        }

        // Static chapter anchors (server-rendered Madara/Comix-style pages).
        // Paginated chapter lists are common (5 or 20 rows per page): page 1
        // alone must never be mistaken for the full list.
        val initialStaticChapters = extractChapterHrefEpisodes(site, doc, fetched.finalUrl)
        val mangaLikePage = site.mediaTypeHint == MediaType.MANGA ||
            site.mediaTypeHint == MediaType.NOVEL ||
            activeUrl.contains("/title/", ignoreCase = true) ||
            activeUrl.contains("/manga/", ignoreCase = true) ||
            activeUrl.contains("/comic/", ignoreCase = true) ||
            activeUrl.contains("/novel/", ignoreCase = true)
        val chapterListing = mangaLikePage || initialStaticChapters.isNotEmpty() ||
            rawEpisodes.any { it.dataUrl.contains("chapter", ignoreCase = true) }
        var pagedStaticChapters = emptyList<Episode>()
        if (chapterListing && !site.baseUrl.isBlank()) {
            pagedStaticChapters = collectPaginatedChapterEpisodes(site, doc, fetched.finalUrl)
            if (pagedStaticChapters.isNotEmpty()) {
                Logs.log(
                    "UniversalEngine",
                    "static chapter pages total=${pagedStaticChapters.size} url=${fetched.finalUrl.take(100)}",
                )
            }
        }

        // Fast path: only skip WebView when static HTTP returned a real chapter list
        // (>= 5 chapters) AND either there is no JS pagination bar in the DOM or
        // static pagination already pulled additional pages beyond page 1.
        val staticMerged = mergeEpisodesByUrl(pagedStaticChapters, initialStaticChapters)
        val hasJsPager = chapterListing &&
            pagedStaticChapters.size <= initialStaticChapters.size &&
            hasChapterPaginationControls(doc)
        val hasStaticChapters = staticMerged.size >= 5 && !hasJsPager
        if (hasStaticChapters) {
            rawEpisodes = staticMerged
            Logs.log(
                "UniversalEngine",
                "fast static chapters hit count=${staticMerged.size} — skipped WebView url=${fetched.finalUrl.take(100)}",
            )
        } else if (hasJsPager) {
            Logs.log(
                "UniversalEngine",
                "JS pagination detected with ${staticMerged.size} page-1 chapter(s) — hydrating WebView pager url=${fetched.finalUrl.take(100)}",
            )
        }

        // If a Series/Anime page still has 0 episodes statically (JS-rendered episode grid like
        // GogoAnime.by / AniWaves / HiAnime), a manga page found < 5 chapters statically, OR a
        // JS pagination bar (e.g. mangafire.to `1 2 3 4 5 > >>`) hid pages 2..N from static HTTP,
        // hydrate via headless WebView DOM renderer once with bounded timeouts.
        val likelySeriesOrAnime = site.mediaTypeHint == MediaType.ANIME ||
            site.mediaTypeHint == MediaType.TV_SERIES ||
            site.mediaTypeHint == MediaType.MANGA ||
            site.mediaTypeHint == MediaType.NOVEL ||
            activeUrl.contains("/title/", ignoreCase = true) ||
            Regex("""(season\s*\d|episode|anime|series|tv\b|chapter)""", RegexOption.IGNORE_CASE).containsMatchIn("$title $activeUrl")
        if (!hasStaticChapters && ((rawEpisodes.isEmpty() && likelySeriesOrAnime) || chapterListing) && webViewSniffer.isWebViewAvailable()) {
            val rendered = webViewSniffer.renderDomHtml(
                targetUrl = playUrl,
                referer = site.baseUrl,
                customHeaders = site.customHeaders,
                // Walk all chapter pagination pages until the real end while the user
                // stays on the Manga Detail screen; leaving the screen cancels the
                // coroutine and destroys the WebView immediately (zero RAM/heap leak).
                timeoutMs = when {
                    hasJsPager || mangaLikePage || chapterListing -> 120_000L
                    else -> 7_500L
                },
                scrollRounds = if (mangaLikePage || chapterListing) 1 else 0,
                paginationPages = when {
                    hasJsPager || mangaLikePage || chapterListing -> 200
                    else -> 0
                },
                onPaginationHtmlUpdate = if (onChaptersProgress != null && (mangaLikePage || chapterListing)) { partialHtml ->
                    runCatching {
                        val partialDoc = if (site.adBlockEnabled) {
                            UniversalAdBlocker.stripAds(partialHtml, playUrl).document
                        } else {
                            Jsoup.parse(partialHtml, playUrl)
                        }
                        val partialCh = extractChapterHrefEpisodes(site, partialDoc, playUrl)
                        val mergedPartial = normalizeAndSortEpisodes(mergeEpisodesByUrl(staticMerged, partialCh))
                        if (mergedPartial.isNotEmpty()) onChaptersProgress(mergedPartial)
                    }
                } else null,
            )
            if (rendered != null && rendered.html.length > 400) {
                val renderedDoc = if (site.adBlockEnabled) {
                    UniversalAdBlocker.stripAds(rendered.html, rendered.finalUrl).document
                } else {
                    Jsoup.parse(rendered.html, rendered.finalUrl)
                }
                if (posterUrl.isNullOrBlank()) {
                    posterUrl = renderedDoc.selectFirst(".poster img, .post-thumbnail img, .thumb img, .wp-post-image, .film-poster img, .anime-poster img, article img, main img")
                        ?.let { resolveImageUrl(it, rendered.finalUrl) }
                        ?: posterFromJsonScripts(renderedDoc, rendered.finalUrl, activeUrl)
                }
                val renderedEps = extractAllEpisodes(site, renderedDoc, rendered.html, rendered.finalUrl)
                val chapterEps = extractChapterHrefEpisodes(site, renderedDoc, rendered.finalUrl)
                val renderedPaged = if (chapterListing && site.baseUrl.isNotBlank() && chapterEps.size < 30 && staticMerged.size < 5) {
                    collectPaginatedChapterEpisodes(site, renderedDoc, rendered.finalUrl)
                } else emptyList()
                val chapterPool = mergeEpisodesByUrl(
                    mergeEpisodesByUrl(staticMerged, chapterEps),
                    renderedPaged,
                )
                if (chapterPool.isNotEmpty()) {
                    rawEpisodes = chapterPool
                } else {
                    rawEpisodes = if (chapterEps.size > renderedEps.size) chapterEps else renderedEps
                }
            }
        }

        if (pagedStaticChapters.isNotEmpty() && chapterListing) {
            rawEpisodes = mergeEpisodesByUrl(pagedStaticChapters, rawEpisodes)
        } else if (pagedStaticChapters.isNotEmpty()) {
            rawEpisodes = mergeEpisodesByUrl(rawEpisodes, pagedStaticChapters)
        }
        if (rawEpisodes.isEmpty()) {
            if (initialStaticChapters.isNotEmpty()) rawEpisodes = initialStaticChapters
        } else {
            // Same larger-set rule as the rendered branch: a static chapter
            // list (Madara-style server-rendered anchors) beats a short
            // extractor/widget result for the same title page.
            if (initialStaticChapters.size > rawEpisodes.size) rawEpisodes = initialStaticChapters
        }

        val episodes = normalizeAndSortEpisodes(rawEpisodes)

        val seasons = episodes
            .mapNotNull { it.season }
            .distinct()
            .sorted()
            .map { s -> SeasonInfo(season = s, name = "Season $s") }

        val recommendations = extractFallbackAnchorCards(
            doc, fetched.finalUrl, site.id, site.name, site.mediaTypeHint, site.stripRedirects, site.customHeaders
        ).filter { it.url != fetched.finalUrl }.take(12)

        val inferredType = when {
            episodes.isNotEmpty() -> {
                val base = inferMediaType("$title ${tags.joinToString(" ")}", site.mediaTypeHint)
                if (base == MediaType.MOVIE) MediaType.TV_SERIES else base
            }
            else -> inferMediaType("$title ${tags.joinToString(" ")}", site.mediaTypeHint)
        }

        Logs.log("UniversalEngine", "details url=$activeUrl playUrl=$playUrl episodes=${episodes.size}")
        return MediaDetails(
            id = "${site.id}_${sha1Short(fetched.finalUrl)}",
            providerId = site.id,
            providerName = site.name,
            title = title,
            url = fetched.finalUrl,
            type = inferredType,
            plot = plot,
            posterUrl = posterUrl,
            backdropUrl = posterUrl,
            posterHeaders = buildPosterHeaders(posterUrl, fetched.finalUrl, site.customHeaders),
            year = inferYear(title),
            tags = tags,
            seasons = seasons,
            episodes = episodes.take(2000),
            recommendations = recommendations,
            playDataUrl = playUrl
        )
    }

    private fun mergeEpisodesByUrl(
        primary: List<Episode>,
        extra: List<Episode>,
    ): List<Episode> {
        if (primary.isEmpty()) return extra
        if (extra.isEmpty()) return primary
        val out = LinkedHashMap<String, Episode>()
        for (e in primary) {
            if (e.dataUrl.isNotBlank()) out.putIfAbsent(e.dataUrl, e)
        }
        for (e in extra) {
            if (e.dataUrl.isNotBlank()) out.putIfAbsent(e.dataUrl, e)
        }
        return out.values.toList()
    }

    /** Finds the next chapter-list page URL from a page's own pager:
     *  rel=next / Next buttons / numbered pagination links. Returns null
     *  when there is no explicit next control. */
    private fun findNextChapterPageUrl(
        doc: Document,
        currentUrl: String,
        pageNo: Int,
    ): String? {
        fun absolute(raw: String?): String? {
            val r = raw?.trim().orEmpty()
            if (r.isBlank() || r.startsWith("#") || r.startsWith("javascript:", ignoreCase = true)) return null
            val resolved = UniversalAdBlocker.resolveAbsoluteUrl(r, currentUrl)
                ?: runCatching { URI(currentUrl).resolve(r).toString() }.getOrNull()
                ?: return null
            if (!resolved.startsWith("http://", true) && !resolved.startsWith("https://", true)) return null
            if (resolved.substringBefore('#') == currentUrl.substringBefore('#')) return null
            if (resolved.contains("/chapter", ignoreCase = true) &&
                Regex("""chapter[-_/]""", RegexOption.IGNORE_CASE).containsMatchIn(resolved)
            ) return null
            return resolved
        }

        fun isDisabled(el: Element): Boolean {
            if (el.hasAttr("disabled") || el.attr("aria-disabled").equals("true", ignoreCase = true)) return true
            val cls = (el.className() + " " + el.id()).lowercase(Locale.US)
            return cls.split(Regex("[^a-z0-9]+")).any { it == "disabled" || it == "is-disabled" }
        }

        fun looksNext(el: Element): Boolean {
            val rel = el.attr("rel").lowercase(Locale.US).split(Regex("\\s+"))
            val aria = el.attr("aria-label").lowercase(Locale.US)
            val text = cleanText(el.text()).lowercase(Locale.US)
            val titleAttr = el.attr("title").lowercase(Locale.US)
            if (rel.contains("next") || aria.contains("next")) return true
            if (titleAttr.contains("next")) return true
            return text == "next" || text == "next page" || text == "›" || text == "»" ||
                text == "→" || text == ">" || text.startsWith("next ")
        }

        // 1. Explicit rel=next / Next controls anywhere on the page.
        for (sel in listOf(
            "a[rel~=next][href]", "link[rel~=next][href]", "a.next[href]",
            "a.nextpostslink[href]", "a[aria-label*='next' i][href]",
        )) {
            val el = doc.selectFirst(sel) ?: continue
            if (isDisabled(el)) continue
            absolute(el.attr("href"))?.let { return it }
        }

        // 2. Pager containers: active/current page marker + numbered links.
        val containers = doc.select(
            ".pagination, .pager, .page-numbers, .wp-pagenavi, .pagenav, .pagination-list, " +
                ".nav-links, .navigation, nav[aria-label*='pag' i], [class*='paginat'], " +
                "[id*='paginat'], .chapter-pagination, .chapters-pagination, .chapter-pager"
        )
        fun pickPager(scope: Element): String? {
            var current = 0
            for (el in scope.select("a, button, span, li")) {
                val ac = el.attr("aria-current").lowercase(Locale.US)
                val cls = (el.className() + " " + el.id()).lowercase(Locale.US)
                val active = ac == "page" || ac == "true" ||
                    cls.split(Regex("[^a-z0-9]+")).any { it == "active" || it == "current" || it == "selected" }
                if (!active) continue
                val n = cleanText(el.text()).filter { it.isDigit() }.toIntOrNull()
                if (n != null && n > 0) {
                    current = n
                    break
                }
            }
            var fallbackUrl: String? = null
            var fallbackNum = Int.MAX_VALUE
            for (a in scope.select("a[href]")) {
                if (isDisabled(a)) continue
                val url = absolute(a.attr("href")) ?: continue
                if (looksNext(a)) return url
                val label = cleanText(a.text())
                val num = label.trim(' ', '[', ']', '(', ')').toIntOrNull() ?: continue
                if (num < 2) continue
                val target = if (current > 0) current + 1 else 0
                if (target > 0 && num == target) return url
                if (target > 0 && num <= current) continue
                if (num < fallbackNum) {
                    fallbackNum = num
                    fallbackUrl = url
                }
            }
            return fallbackUrl
        }
        for (container in containers) {
            pickPager(container)?.let { return it }
        }

        // 3. No recognizable pager class: look for a plain Next link or a
        //    numbered page link that points at a page URL (same host + page param).
        for (a in doc.select("a[href]")) {
            if (!looksNext(a) || isDisabled(a)) continue
            absolute(a.attr("href"))?.let { return it }
        }
        for (a in doc.select("a[href]")) {
            if (isDisabled(a)) continue
            val label = cleanText(a.text()).trim(' ', '[', ']', '(', ')')
            val num = label.toIntOrNull() ?: continue
            if (num < 2) continue
            val href = a.attr("href")
            if (!Regex("""(?:[?&](?:page|paged|p)=|/page/)""", RegexOption.IGNORE_CASE).containsMatchIn(href)) continue
            val url = absolute(href) ?: continue
            val currentNum = Regex("""(?:[?&](?:page|paged|p)=|/page/)(\d+)""", RegexOption.IGNORE_CASE)
                .find(currentUrl)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: pageNo
            if (num == currentNum + 1 || (currentNum == 0 && num == 2)) return url
        }
        return null
    }

    /** Best-effort next page URL generated from the current URL pattern
     *  (`?page=N`, `&page=N`, `/page/N/`). Used only when a chapter list has
     *  content but the pager itself has no recognizable next link. */
    private fun guessNextChapterPageUrl(currentUrl: String, targetPage: Int): String? {
        val noHash = currentUrl.substringBefore('#')
        val q = Regex("""([?&](?:page|paged|p)=\d+)""", RegexOption.IGNORE_CASE).find(noHash)
        if (q != null) {
            val replaced = noHash.replaceRange(
                q.range,
                Regex("""(\d+)""").replace(q.value) { targetPage.toString() },
            )
            if (replaced != noHash) return replaced
        }
        val pathPage = Regex("""/page/\d+(?=/|$)""", RegexOption.IGNORE_CASE).find(noHash)
        if (pathPage != null) {
            return noHash.replaceRange(pathPage.range, "/page/$targetPage")
        }
        val uri = runCatching { URI(noHash) }.getOrNull() ?: return null
        val sep = if (uri.rawQuery.isNullOrBlank()) "?" else "&"
        return noHash + sep + "page=" + targetPage
    }

    /** Fetches a title page's chapter list across all its numbered pages and
     *  returns the merged chapter anchors. Follows explicit pager links and,
     *  when necessary, the page-URL pattern; never fetches chapter pages
     *  themselves and stops on no progress / loops / page cap. */
    /** True when the page HTML shows numbered/next pagination controls (e.g.
     *  mangafire.to's JS-driven `1 2 3 4 5 > >>` bar) so the fast static path
     *  never drops chapters hiding on pages 2..N. */
    private fun hasChapterPaginationControls(doc: Document): Boolean {
        val cssMatch = runCatching {
            doc.selectFirst(
                ".pagination, ul.pagination, [class*='pagination'], [class*='pager'], " +
                    ".page-item, .page-link, a[rel='next']",
            )
        }.getOrNull()
        if (cssMatch != null) return true
        for (el in doc.select("a[aria-label], button[aria-label]")) {
            val lbl = el.attr("aria-label").lowercase()
            if (lbl.contains("next") || lbl.contains("page")) return true
        }
        // Catch plain unclassed numbered pager bars (e.g. <div><a>1</a><a>2</a><a>3</a></div>)
        for (el in doc.select("ul, ol, nav, div")) {
            val children = el.children()
            if (children.size !in 2..15) continue
            val texts = children.map { it.text().trim() }
            if (texts.contains("1") && texts.contains("2")) return true
        }
        return false
    }

    private suspend fun collectPaginatedChapterEpisodes(
        site: UniversalScraperSite,
        firstDoc: Document,
        firstUrl: String,
    ): List<Episode> {
        val merged = LinkedHashMap<String, Episode>()
        fun addAll(list: List<Episode>) {
            for (e in list) {
                if (e.dataUrl.isNotBlank()) merged.putIfAbsent(e.dataUrl, e)
            }
        }

        var doc = firstDoc
        var currentUrl = firstUrl
        val visited = HashSet<String>()
        visited.add(firstUrl.substringBefore('#'))
        addAll(extractChapterHrefEpisodes(site, doc, currentUrl))
        var pageNo = 1
        while (pageNo < 80 && merged.size < 5000) {
            var next = findNextChapterPageUrl(doc, currentUrl, pageNo)
            if (next == null && merged.isNotEmpty()) {
                // Pager has no recognizable control: try the URL pattern
                // (?page=N / /page/N/). If the server returns the same set we
                // stop immediately on the no-progress check below.
                next = guessNextChapterPageUrl(currentUrl, pageNo + 1)
            }
            if (next == null) break
            val normalizedNext = next.substringBefore('#')
            if (!visited.add(normalizedNext)) break
            val fetched = runCatching {
                fetchUrl(normalizedNext, site.customHeaders, referer = currentUrl, timeoutMs = 8_000L)
            }.getOrNull() ?: break
            if (fetched.statusCode !in 200..399 || fetched.body.isBlank()) break
            val nextDoc = if (site.adBlockEnabled) {
                UniversalAdBlocker.stripAds(fetched.body, fetched.finalUrl).document
            } else {
                Jsoup.parse(fetched.body, fetched.finalUrl)
            }
            val before = merged.size
            val pageEps = extractChapterHrefEpisodes(site, nextDoc, fetched.finalUrl)
            addAll(pageEps)
            Logs.log(
                "UniversalEngine",
                "chapter page ${pageNo + 1}: found=${pageEps.size} total=${merged.size} url=${fetched.finalUrl.take(100)}",
            )
            if (merged.size == before) break
            doc = nextDoc
            currentUrl = fetched.finalUrl
            pageNo++
        }
        return merged.values.toList()
    }

    private fun extractChapterHrefEpisodes(
        site: UniversalScraperSite,
        doc: Document,
        pageUrl: String,
    ): List<Episode> {
        // Same-title filter for manga-style URLs (/title/{slug}/... or
        // /manga/{slug}/...): chapter anchors belonging to OTHER titles
        // (latest-updates dropdowns, recommendation rails) must not leak
        // into this title's chapter list.
        val slugSeg = Regex("""/(?:title|manga|comic|novel)/([^/?#]+)""")
            .find(pageUrl)?.groupValues?.get(1)?.trimEnd('/')
        val seen = LinkedHashMap<String, Episode>()
        // Preserve decimal chapter numbers (e.g. 158.1 vs 158.2) for sorting
        // without truncating them into colliding Int keys.
        val decimalSort = LinkedHashMap<String, Double>()
        for (a in doc.select("a[href]")) {
            val href = a.attr("abs:href").ifBlank { a.attr("href") }.substringBefore('#')
                .trim().trimEnd('/')
            if (href.isBlank() || href == pageUrl) continue
            if (!href.contains("chapter", ignoreCase = true)) continue
            if (!href.any { it.isDigit() }) continue
            if (!slugSeg.isNullOrBlank() && !href.contains("/$slugSeg/") && !href.contains(slugSeg)) continue
            if (seen.containsKey(href)) continue
            val txt = cleanText(a.text())
            val numInText = Regex("""(?i)(?:\b(?:chapter|chap|ch|episode|ep)\.?\s*[-_/ #]*(\d+(?:\.\d+)?)|(?:^|\s)#(\d+(?:\.\d+)?)\b|^\s*(\d+(?:\.\d+)?)\s*(?:[-–—:.]|$))""")
                .find(txt)?.let { m -> m.groupValues[1].ifBlank { m.groupValues[2] }.ifBlank { m.groupValues[3] } }
                ?.takeIf { it.isNotBlank() }
            val strictUrlNum = Regex("""/chapter[-_/](\d+(?:\.\d+)?)(?:[/?#]|$)""", RegexOption.IGNORE_CASE)
                .find(href)?.groupValues?.get(1)
            val numInHref = strictUrlNum
                ?: Regex("""chapter[-_/ ]?(\d+(?:\.\d+)?)""", RegexOption.IGNORE_CASE)
                    .find(href)?.groupValues?.get(1)
            val num = numInText?.toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0.0 }
                ?: numInHref?.toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0.0 }
                ?: Regex("""(\d+(?:\.\d+)?)""").find(txt)?.value?.toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0.0 }
            val label = txt.ifBlank { "Chapter ${numInHref.orEmpty()}" }
            decimalSort[href] = num ?: Double.MAX_VALUE
            seen[href] = Episode(
                id = "${site.id}_${sha1Short(href)}",
                name = label.ifBlank { "Chapter" },
                season = null,
                episodeNumber = num?.toInt(),
                dataUrl = href
            )
        }
        if (seen.isEmpty()) return emptyList()
        Logs.log("UniversalEngine", "chapter hrefs found: " + seen.size + " on " + pageUrl)
        return seen.values.sortedWith(
            compareBy<Episode> { decimalSort[it.dataUrl] ?: Double.MAX_VALUE }.thenBy { it.dataUrl }
        )
    }

    private fun findWatchNowCtaUrl(doc: Document, pageUrl: String, title: String): String? {
        val ctaSelectors = listOf(
            "a.btn-play[href]",
            "a.watch-btn[href]",
            "a.btn-watch[href]",
            "a.film-buttons[href]",
            ".film-buttons a[href]",
            ".anime_info_body a[href*='episode']",
            "a[href*='/watch/']",
            "a[href*='/play/']",
            "a[href*='-episode-1']",
            "main a.btn[href], main a.button[href], .entry-content a.btn[href], .entry-content a.button[href]"
        )
        for (sel in ctaSelectors) {
            for (a in doc.select(sel).take(12)) {
                val txt = cleanText(a.text()).lowercase()
                val href = UniversalAdBlocker.resolveAbsoluteUrl(a.attr("href"), pageUrl) ?: continue
                if (UniversalAdBlocker.isAdOrTrackerUrl(href) || isLikelyNavOrNoise(href, txt.ifBlank { title }, pageUrl)) continue
                if (href.equals(pageUrl, ignoreCase = true)) continue
                val sameRoot = rootDomainOf(hostOf(href)) == rootDomainOf(hostOf(pageUrl))
                if (!sameRoot && !looksLikeEmbedOrMirrorHost(href)) continue
                val isCtaText = txt.contains("watch") || txt.contains("play") || txt.contains("start") ||
                    txt.contains("stream") || txt.contains("episode 1") || txt.contains("server") ||
                    href.contains("/watch/", true) || href.contains("/play/", true)
                val slugMatches = matchesShowSlug(href, pageUrl, title)
                val isPrimaryBtnWithMatchingOrNumericPath = (sel.contains("btn-play") || sel.contains("btn-watch")) &&
                    (slugMatches || Regex("""/(watch|play)/[0-9]+/?$""", RegexOption.IGNORE_CASE).containsMatchIn(href))
                if (isCtaText && (slugMatches || isPrimaryBtnWithMatchingOrNumericPath || looksLikeEmbedOrMirrorHost(href))) {
                    return href
                }
            }
        }
        return null
    }

    private suspend fun extractAllEpisodes(
        site: UniversalScraperSite,
        doc: Document,
        rawHtml: String,
        pageUrl: String
    ): List<Episode> {
        val collected = mutableListOf<Episode>()
        val origin = originOf(pageUrl)
        val pageTitle = cleanText(doc.selectFirst("h1")?.text()).ifBlank { doc.title() }

        // 0. AnimePahe JSON API episode list (/anime/{session} -> /api?m=release&id={session}&sort=episode_asc&page=1)
        if (pageUrl.contains("animepahe", ignoreCase = true) && pageUrl.contains("/anime/", ignoreCase = true)) {
            val session = pageUrl.substringAfter("/anime/").substringBefore('/').substringBefore('?').trim()
            if (session.length >= 10) {
                val paheEps = fetchAnimePaheEpisodes(site, origin, pageUrl, session)
                if (paheEps.isNotEmpty()) return paheEps
            }
        }

        // 1. ToroPlay / Torofilm / AnimeSalt multi-season AJAX triggers
        val seasonTriggers = extractAjaxSeasonTriggers(doc, rawHtml)
        if (seasonTriggers.isNotEmpty()) {
            val sem = Semaphore(4)
            val ajaxEps = coroutineScope {
                seasonTriggers.take(15).map { (postId, seasonNum) ->
                    async {
                        sem.withPermit {
                            fetchWordPressSeasonEpisodes(site, origin, pageUrl, postId, seasonNum)
                        }
                    }
                }.awaitAll().flatten()
            }
            collected.addAll(ajaxEps)
        }

        // 2. DooPlay structured #seasons .se-c blocks
        val dooSeasons = doc.select("#seasons .se-c")
        if (dooSeasons.isNotEmpty()) {
            for (sec in dooSeasons) {
                val sNum = Regex("""\d+""").find(sec.selectFirst(".se-t")?.text().orEmpty())?.value?.toIntOrNull()
                sec.select("ul.episodios li").forEach { li ->
                    parseEpisodeElement(li, pageUrl, site.stripRedirects, defaultSeason = sNum)?.let { collected.add(it) }
                }
            }
        }

        // 3. Themesia / AnimeStream / AnimeDekho .eplister ul li
        val themesiaLis = doc.select(".eplister ul li, .bxcl ul li")
        if (themesiaLis.isNotEmpty()) {
            themesiaLis.mapNotNull { li ->
                parseEpisodeElement(li, pageUrl, site.stripRedirects, defaultSeason = 1)
            }.let { collected.addAll(it) }
        }

        // 4. ToroPlay / Torofilm / AnimeSalt static episode list + GogoAnime #episode_related
        val toroLis = doc.select(
            "ul#episode_by_temp li, ul#episode_related li, #episodes-list a, .episodes-list li, .ep-range a, .season-episodes li, .post-lst li:has(a[href*='episode']), article.episodes"
        )
        if (toroLis.isNotEmpty()) {
            toroLis.forEach { el ->
                parseEpisodeElement(el, pageUrl, site.stripRedirects, defaultSeason = null)?.let { collected.add(it) }
            }
        }

        // 4B. GogoAnime AJAX episode list (input#movie_id -> ajax/load-list-episode)
        if (collected.size < 2) {
            val gogoMovieId = doc.selectFirst("input#movie_id, input.movie_id")?.attr("value")?.trim().orEmpty()
            if (gogoMovieId.isNotBlank() && gogoMovieId.all { it.isDigit() }) {
                val alias = doc.selectFirst("input#alias_anime, input.alias_anime")?.attr("value")?.trim().orEmpty()
                val gogoEps = fetchGogoAnimeAjaxEpisodes(site, origin, pageUrl, gogoMovieId, alias)
                collected.addAll(gogoEps)
            }
        }

        // 5. HiAnime / AniWaves / 9Anime / AniRex / AniWatch / Zoro / FlixHQ AJAX episode list
        if (collected.size < 2) {
            val ajaxId = extractStreamingAjaxShowId(doc, pageUrl)
            if (ajaxId != null) {
                val ajaxEps = fetchModernAjaxEpisodes(site, origin, pageUrl, ajaxId)
                collected.addAll(ajaxEps)
            }
        }

        // 6. Configured + generic episode selectors — STRICTLY EXCLUDING sidebars/recent/popular/related!
        //    (Prevents unrelated "Recent Releases" anime from polluting the show's episode list!)
        if (collected.size < 2) {
            val cleanDoc = doc.clone()
            cleanDoc.select(
                "aside, #sidebar, .sidebar, .side-bar, .widget, .widgets, .related, .related-anime, .recommended, .recommendations, .recent-release, .last_episodes, .popular, .trending, .top-anime, .most-popular, .sidebar-block, nav, header, footer"
            ).remove()

            val structuredSelectors = listOf(
                site.selectors.episodeSelector,
                ".episodios li, .eplister li, .episodes-list li, .ss-list a, .ep-item, .episode-item, .episodes a, .ep-list a"
            ).filter { it.isNotBlank() }

            for (sel in structuredSelectors) {
                val foundHere = cleanDoc.select(sel).mapNotNull { el ->
                    parseEpisodeElement(el, pageUrl, site.stripRedirects, defaultSeason = null)
                }.filter { ep ->
                    // Keep if clearly numbered episode or shares slug with the show
                    ep.episodeNumber != null || matchesShowSlug(ep.dataUrl, pageUrl, pageTitle)
                }
                if (foundHere.isNotEmpty()) {
                    // Reject sidebar leaks: if >50% of links have completely unrelated slugs on a multi-link block, filter by slug!
                    val matchingSlug = foundHere.filter { matchesShowSlug(it.dataUrl, pageUrl, pageTitle) }
                    collected.addAll(if (matchingSlug.isNotEmpty()) matchingSlug else foundHere)
                }
                if (collected.size >= 4) break
            }

            // Generic anchor fallback ONLY if URL shares the show's slug (zero cross-show leakage!)
            if (collected.isEmpty()) {
                val genericFound = cleanDoc.select("a[href*='episode'], a[href*='-ep-'], a[href*='/watch/'], a[href*='/play/']")
                    .mapNotNull { el -> parseEpisodeElement(el, pageUrl, site.stripRedirects, defaultSeason = null) }
                    .filter { ep -> matchesShowSlug(ep.dataUrl, pageUrl, pageTitle) }
                collected.addAll(genericFound)
            }
        }

        // 7. BollyFlix / 4KHDHub / MKVKing / MoviesMod Season & Episode-Pack Hub Links
        if (collected.size < 2) {
            val packEpisodes = extractMirrorHubEpisodes(site, doc, pageUrl)
            collected.addAll(packEpisodes)
        }

        return collected
    }

    /**
     * Checks whether a candidate episode URL belongs to the same show as [pageUrl] / [pageTitle]
     * so sidebar "Recent Releases" or "Popular Anime" links are NEVER mistaken for episodes.
     */
    private fun matchesShowSlug(candidateUrl: String, pageUrl: String, pageTitle: String): Boolean {
        val stopWords = setOf(
            "watch", "anime", "series", "movie", "movies", "category", "episode", "episodes", "ep",
            "season", "dub", "sub", "english", "hindi", "online", "free", "hd", "tv", "ova", "the", "and", "part"
        )
        fun extractTokens(text: String): Set<String> =
            Regex("""[a-z0-9]{3,}""")
                .findAll(text.lowercase())
                .map { it.value }
                .filter { it !in stopWords && !it.all { ch -> ch.isDigit() } }
                .toSet()

        val pagePath = runCatching { URI(pageUrl).path.orEmpty() }.getOrDefault(pageUrl)
        val candPath = runCatching { URI(candidateUrl).path.orEmpty() }.getOrDefault(candidateUrl)
        val candQuery = runCatching { URI(candidateUrl).query.orEmpty() }.getOrDefault("")

        // Query-based episode switcher on the exact same path (e.g. ?ep=12345) always belongs to this show!
        if (candPath.equals(pagePath, ignoreCase = true) && candQuery.isNotBlank()) return true

        // Explicit episode URL patterns inside cleaned main content (sidebars already stripped)
        if (Regex("""(?:/episode/|/watch/|-\d{1,2}x\d{1,3}|-episode-\d+|s\d{1,2}e\d{1,3}|[?&]ep=)""", RegexOption.IGNORE_CASE).containsMatchIn(candidateUrl)) {
            val showTokens = extractTokens(pagePath) + extractTokens(pageTitle)
            val candTokens = extractTokens(candPath)
            if (showTokens.isEmpty() || candTokens.isEmpty() || showTokens.intersect(candTokens).isNotEmpty()) {
                return true
            }
        }

        val showTokens = extractTokens(pagePath) + extractTokens(pageTitle)
        if (showTokens.isEmpty()) return true
        val candTokens = extractTokens(candPath)
        if (candTokens.isEmpty()) return true

        val overlap = showTokens.intersect(candTokens).size
        return overlap >= 1
    }

    private fun fetchGogoAnimeAjaxEpisodes(
        site: UniversalScraperSite,
        origin: String,
        pageUrl: String,
        movieId: String,
        alias: String
    ): List<Episode> {
        val encAlias = URLEncoder.encode(alias, "UTF-8")
        val endpoints = listOf(
            "${origin.trimEnd('/')}/ajax/load-list-episode?ep_start=0&ep_end=1500&id=$movieId&default_ep=0&alias=$encAlias",
            "https://ajax.gogocdn.net/ajax/load-list-episode?ep_start=0&ep_end=1500&id=$movieId&default_ep=0&alias=$encAlias"
        )
        for (epUrl in endpoints) {
            val resp = runCatching {
                fetchUrl(epUrl, site.customHeaders + ("X-Requested-With" to "XMLHttpRequest"), referer = pageUrl, timeoutMs = 6_500L)
            }.getOrNull() ?: continue
            if (resp.statusCode !in 200..399 || resp.body.length < 20) continue
            val frag = Jsoup.parseBodyFragment(resp.body, origin)
            val eps = frag.select("li a[href], a[href]").mapNotNull { a ->
                parseEpisodeElement(a, origin, site.stripRedirects, defaultSeason = 1)
            }
            if (eps.isNotEmpty()) return eps
        }
        return emptyList()
    }

    private fun fetchAnimePaheEpisodes(
        site: UniversalScraperSite,
        origin: String,
        pageUrl: String,
        animeSession: String
    ): List<Episode> {
        return runCatching {
            val apiUrl = "${origin.trimEnd('/')}/api?m=release&id=$animeSession&sort=episode_asc&page=1"
            val resp = fetchUrl(apiUrl, site.customHeaders + ("X-Requested-With" to "XMLHttpRequest"), referer = pageUrl, timeoutMs = 8_000L)
            if (resp.statusCode !in 200..399 || !resp.body.trim().startsWith("{")) return emptyList()
            val arr = (json.parseToJsonElement(resp.body) as? JsonObject)?.get("data") as? JsonArray ?: return emptyList()
            arr.mapNotNull { el ->
                val obj = el as? JsonObject ?: return@mapNotNull null
                val epSession = (obj["session"] as? JsonPrimitive)?.contentOrNull ?: return@mapNotNull null
                val epNum = (obj["episode"] as? JsonPrimitive)?.intOrNull
                    ?: (obj["episode"] as? JsonPrimitive)?.contentOrNull?.toDoubleOrNull()?.toInt()
                val title = (obj["title"] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }
                    ?: if (epNum != null) "Episode $epNum" else "Episode"
                val snap = (obj["snapshot"] as? JsonPrimitive)?.contentOrNull
                val playUrl = "${origin.trimEnd('/')}/play/$animeSession/$epSession"
                Episode(
                    id = sha1Short(playUrl),
                    name = title,
                    season = 1,
                    episodeNumber = epNum,
                    dataUrl = playUrl,
                    posterUrl = snap
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun extractAjaxSeasonTriggers(doc: Document, rawHtml: String): List<Pair<String, Int>> {
        val out = LinkedHashMap<Int, String>()
        doc.select("[data-post][data-season], a.season-btn[data-post], .choose-season a[data-post], .aa-cnt .sub-menu a[data-post]").forEach { el ->
            val post = el.attr("data-post").trim()
            val season = el.attr("data-season").trim().toIntOrNull()
            if (post.isNotBlank() && season != null && season in 1..40) {
                out.putIfAbsent(season, post)
            }
        }
        if (out.isEmpty()) {
            val regex = Regex("""data-post=["'](\d+)["'][^>]{0,80}data-season=["'](\d+)["']""")
            regex.findAll(rawHtml).forEach { m ->
                val post = m.groupValues[1]
                val season = m.groupValues[2].toIntOrNull()
                if (season != null && season in 1..40) out.putIfAbsent(season, post)
            }
        }
        val revRegex = Regex("""data-season=["'](\d+)["'][^>]{0,80}data-post=["'](\d+)["']""")
        revRegex.findAll(rawHtml).forEach { m ->
            val season = m.groupValues[1].toIntOrNull()
            val post = m.groupValues[2]
            if (season != null && season in 1..40) out.putIfAbsent(season, post)
        }
        return out.entries.sortedBy { it.key }.map { (s, p) -> p to s }
    }

    private fun fetchWordPressSeasonEpisodes(
        site: UniversalScraperSite,
        origin: String,
        pageUrl: String,
        postId: String,
        seasonNum: Int
    ): List<Episode> {
        val ajaxUrl = "${origin.trimEnd('/')}/wp-admin/admin-ajax.php"
        val actions = listOf("action_select_season", "doo_season_episodes", "get_season_episodes")
        for (action in actions) {
            val resp = runCatching {
                postForm(
                    url = ajaxUrl,
                    fields = mapOf(
                        "action" to action,
                        "season" to seasonNum.toString(),
                        "post" to postId
                    ),
                    customHeaders = site.customHeaders + ("X-Requested-With" to "XMLHttpRequest"),
                    referer = pageUrl,
                    timeoutMs = 7_500L
                )
            }.getOrNull() ?: continue

            if (resp.statusCode !in 200..399 || resp.body.length < 30 || resp.body.trim() == "0") continue
            val frag = Jsoup.parseBodyFragment(resp.body, origin)
            val eps = frag.select("li, article, a[href]").mapNotNull { el ->
                val isContainer = el.tagName() == "li" || el.tagName() == "article"
                if (!isContainer && el.parents().any { it.tagName() == "li" || it.tagName() == "article" }) {
                    return@mapNotNull null
                }
                parseEpisodeElement(el, origin, site.stripRedirects, defaultSeason = seasonNum)
            }
            if (eps.isNotEmpty()) return eps
        }
        return emptyList()
    }

    private fun extractStreamingAjaxShowId(doc: Document, pageUrl: String): String? {
        doc.selectFirst(
            "#wrapper[data-id], #watch-main[data-id], .watch-main[data-id], .detail_page-watch[data-id], [data-movie-id], [data-anime-id], [data-film-id]"
        )?.let { el ->
            val id = el.attr("data-id")
                .ifBlank { el.attr("data-movie-id") }
                .ifBlank { el.attr("data-anime-id") }
                .ifBlank { el.attr("data-film-id") }
                .trim()
            if (id.isNotBlank() && id.length in 1..32 && !id.contains(' ')) return id
        }
        val slugId = Regex("""-(\d{3,8})(?:/|\?|$)""").find(pageUrl)?.groupValues?.getOrNull(1)
        if (!slugId.isNullOrBlank() && (doc.selectFirst(".ss-list, #episodes-content, .detail_page-watch, #player, .servers") != null)) {
            return slugId
        }
        return null
    }

    private fun fetchModernAjaxEpisodes(
        site: UniversalScraperSite,
        origin: String,
        pageUrl: String,
        showId: String
    ): List<Episode> {
        val endpoints = listOf(
            "${origin.trimEnd('/')}/ajax/v2/episode/list/$showId",
            "${origin.trimEnd('/')}/ajax/episode/list/$showId",
            "${origin.trimEnd('/')}/ajax/episodes/$showId"
        )
        for (epUrl in endpoints) {
            val resp = runCatching {
                fetchUrl(
                    epUrl,
                    site.customHeaders + ("X-Requested-With" to "XMLHttpRequest"),
                    referer = pageUrl,
                    timeoutMs = 6_500L
                )
            }.getOrNull() ?: continue
            if (resp.statusCode !in 200..399 || resp.body.length < 30) continue

            val htmlContent = if (resp.body.trim().startsWith("{")) {
                runCatching {
                    val obj = json.parseToJsonElement(resp.body) as? JsonObject
                    (obj?.get("html") as? JsonPrimitive)?.contentOrNull
                        ?: (obj?.get("result") as? JsonPrimitive)?.contentOrNull
                        ?: ""
                }.getOrDefault("")
            } else {
                resp.body
            }
            if (htmlContent.isBlank()) continue

            val frag = Jsoup.parseBodyFragment(htmlContent, origin)
            val eps = frag.select("a.ep-item[href], a.ssl-item[href], a[data-id], a[href]").mapNotNull { a ->
                parseEpisodeElement(a, origin, site.stripRedirects, defaultSeason = 1)
            }
            if (eps.isNotEmpty()) return eps
        }
        return emptyList()
    }

    private suspend fun extractMirrorHubEpisodes(
        site: UniversalScraperSite,
        doc: Document,
        pageUrl: String
    ): List<Episode> {
        val candidates = mutableListOf<Episode>()
        val packHubLinks = mutableListOf<Pair<Int?, String>>()
        val seen = HashSet<String>()

        val rawRoot = doc.selectFirst(".entry-content, .wp-content, .thecontent, .post-body, main, article") ?: doc.body()
        val contentRoot = rawRoot?.clone()?.apply {
            select("aside, #sidebar, .sidebar, .related, .related-posts, .haz-related, .more-like-this, .yarpp-related, .sharedaddy, .post-navigation, .comments-area, nav, footer").remove()
        }

        // 0. Structured 4KHDHub / Mirror-Hub Series Episode Blocks (.episode-download-item)
        // Groups multiple qualities (2160p/1080p/720p) & servers (HubCloud/HubDrive) per S{s}E{e}
        // into ONE clean episode entry with `#hikari-ep=S{s}E{e}` so tapping Episode 1 resolves
        // ONLY Episode 1 across ALL qualities and servers!
        val structuredBlocks = contentRoot?.select(".episode-download-item") ?: emptyList()
        if (structuredBlocks.isNotEmpty()) {
            val grouped = LinkedHashMap<Pair<Int, Int>, Episode>()
            for (block in structuredBlocks) {
                val fileTitle = cleanText(block.selectFirst(".episode-file-title")?.text())
                val badgeText = cleanText(block.selectFirst(".episode-file-info, .badge-psa")?.text())
                val seasonCtx = cleanText(
                    block.closest(".season-content, .accordion-item, .episode-item, section")
                        ?.selectFirst(".season-title, .episode-title, h2, h3, h4, button")
                        ?.text()
                )
                val combinedText = "$fileTitle $badgeText $seasonCtx"
                val seMatch = Regex("""\bS0?(\d{1,2})\s*E0?(\d{1,3})\b""", RegexOption.IGNORE_CASE).find(combinedText)
                val sNum = seMatch?.groupValues?.getOrNull(1)?.toIntOrNull()
                    ?: Regex("""\bSeason\s*0?(\d{1,2})\b""", RegexOption.IGNORE_CASE).find(combinedText)?.groupValues?.getOrNull(1)?.toIntOrNull()
                    ?: 1
                val eNum = seMatch?.groupValues?.getOrNull(2)?.toIntOrNull()
                    ?: Regex("""\bEpisode[-\s]*0?(\d{1,3})\b""", RegexOption.IGNORE_CASE).find(combinedText)?.groupValues?.getOrNull(1)?.toIntOrNull()
                    ?: continue
                if (block.selectFirst("a[href]") == null) continue

                val key = sNum to eNum
                if (!grouped.containsKey(key)) {
                    val scopedUrl = "${pageUrl.substringBefore('#')}#hikari-ep=S${sNum}E${eNum}"
                    grouped[key] = Episode(
                        id = sha1Short(scopedUrl),
                        name = "Episode $eNum",
                        season = sNum,
                        episodeNumber = eNum,
                        dataUrl = scopedUrl
                    )
                }
            }
            if (grouped.size >= 2) {
                return grouped.values.sortedWith(compareBy({ it.season ?: 1 }, { it.episodeNumber ?: 0 }))
            }
        }

        val pageTitle = cleanText(doc.selectFirst("h1.entry-title, h1.title, h1")?.text()).ifBlank { doc.title() }
        var currentSeason: Int? = null

        val elements = contentRoot?.select("h1, h2, h3, h4, h5, p, div, a[href]") ?: return emptyList()
        for (el in elements) {
            val tag = el.tagName().lowercase()
            if (tag in setOf("h1", "h2", "h3", "h4", "h5", "p")) {
                val ownText = cleanText(el.ownText().ifBlank { el.text() })
                if (ownText.length in 4..140) {
                    Regex("""\bseason\s*0?(\d{1,2})\b""", RegexOption.IGNORE_CASE).find(ownText)
                        ?.groupValues?.getOrNull(1)?.toIntOrNull()?.let { currentSeason = it }
                }
                continue
            }
            if (tag != "a") continue

            val rawHref = el.attr("href")
            if (rawHref.isBlank()) continue
            val resolved = if (site.stripRedirects) {
                UniversalAdBlocker.unwrapRedirectUrl(rawHref, pageUrl).url
            } else {
                UniversalAdBlocker.resolveAbsoluteUrl(rawHref, pageUrl) ?: continue
            }
            if (UniversalAdBlocker.isAdOrTrackerUrl(resolved) || !seen.add(resolved)) continue
            if (resolved.contains("how-to-download", true) || resolved.contains("/guide", true)) continue
            val isSameHostPost = sameHost(resolved, pageUrl) &&
                !resolved.contains("download", true) &&
                !resolved.contains("?ep=", true) &&
                !resolved.contains("/watch/", true)
            if (isSameHostPost && !matchesShowSlug(resolved, pageUrl, pageTitle)) continue

            val label = cleanText(el.text()).ifBlank { cleanText(el.attr("title")) }
            if (label.isBlank() || UniversalAdBlocker.isAdLabel(label)) continue
            if (label.contains("how to download", true) || label.contains("guide video", true)) continue

            val lowerLabel = label.lowercase()
            val lowerUrl = resolved.lowercase()

            val isEpisodePackLink = (lowerLabel.contains("episode") && !Regex("""ep(?:isode)?\s*#?\d+""").containsMatchIn(lowerLabel)) ||
                lowerLabel.contains("single episode") ||
                lowerLabel.contains("g-direct") ||
                lowerLabel.contains("direct links") ||
                lowerUrl.contains("fxlinks") ||
                lowerUrl.contains("episodes.") ||
                lowerUrl.contains("fastdl") ||
                lowerUrl.contains("nexdrive")

            if (isEpisodePackLink && packHubLinks.size < 3) {
                packHubLinks.add(currentSeason to resolved)
            }

            val epHint = Regex(
                """\b(episode\s*\d+|ep\s*\d+|s\d+e\d+|480p|720p|1080p|2160p|4k|season\s*\d+|batch|g-direct|hubcloud|vcloud|gdflix|fastdl|watch|server|mirror)\b""",
                RegexOption.IGNORE_CASE
            )
            if (epHint.containsMatchIn("$label $resolved")) {
                val (sNum, eNum) = extractSeasonAndEpisode(label, resolved, currentSeason)
                val displayName = buildString {
                    if (sNum != null && !label.contains("season", ignoreCase = true) && !label.contains("s$sNum", ignoreCase = true)) {
                        append("S${sNum} · ")
                    }
                    append(label)
                }
                candidates.add(
                    Episode(
                        id = sha1Short(resolved),
                        name = displayName,
                        season = sNum,
                        episodeNumber = eNum,
                        dataUrl = resolved
                    )
                )
            }
        }

        if (packHubLinks.isNotEmpty()) {
            val unpacked = coroutineScope {
                packHubLinks.take(2).map { (seasonNum, hubUrl) ->
                    async {
                        withTimeoutOrNull(7_500L) {
                            unpackEpisodeHubPage(site, hubUrl, pageUrl, seasonNum)
                        }.orEmpty()
                    }
                }.awaitAll().flatten()
            }
            if (unpacked.size >= 2) {
                return unpacked
            }
        }

        val hasNumberedEpisodes = candidates.count { it.episodeNumber != null } >= 2
        return if (hasNumberedEpisodes) candidates else emptyList()
    }

    private fun unpackEpisodeHubPage(
        site: UniversalScraperSite,
        hubUrl: String,
        referer: String,
        defaultSeason: Int?
    ): List<Episode> {
        val fetched = runCatching {
            fetchUrl(hubUrl, site.customHeaders, referer = referer, timeoutMs = 7_000L)
        }.getOrNull() ?: return emptyList()
        if (fetched.statusCode !in 200..399 || fetched.body.isBlank()) return emptyList()

        val doc = UniversalAdBlocker.stripAds(fetched.body, fetched.finalUrl).document
        val out = mutableListOf<Episode>()
        val seen = HashSet<String>()

        doc.select("a[href]").forEach { a ->
            val rawHref = a.attr("href")
            val resolved = UniversalAdBlocker.unwrapRedirectUrl(rawHref, fetched.finalUrl).url
            if (UniversalAdBlocker.isAdOrTrackerUrl(resolved) || !seen.add(resolved)) return@forEach

            val text = cleanText(a.text()).ifBlank { cleanText(a.closest("p, div, li, h3, h4")?.text()) }
            val m = Regex("""\b(?:episode|ep\.?)\s*#?0?(\d{1,3})\b""", RegexOption.IGNORE_CASE).find(text)
                ?: Regex("""\bS0?(\d{1,2})E0?(\d{1,3})\b""", RegexOption.IGNORE_CASE).find(text)
            if (m != null) {
                val (s, e) = extractSeasonAndEpisode(text, resolved, defaultSeason)
                if (e != null) {
                    out.add(
                        Episode(
                            id = sha1Short(resolved),
                            name = text.take(80),
                            season = s ?: defaultSeason ?: 1,
                            episodeNumber = e,
                            dataUrl = resolved
                        )
                    )
                }
            }
        }
        return out
    }

    private fun parseEpisodeElement(
        el: Element,
        baseUrl: String,
        stripRedirects: Boolean,
        defaultSeason: Int?
    ): Episode? {
        val anchor = if (el.tagName().equals("a", ignoreCase = true)) {
            el
        } else {
            el.selectFirst("a.lnk-blk[href], a[href]")
        } ?: return null

        val rawHref = anchor.attr("href")
        if (rawHref.isBlank() || rawHref.startsWith("#")) return null

        val resolved = if (stripRedirects) {
            UniversalAdBlocker.unwrapRedirectUrl(rawHref, baseUrl).url
        } else {
            UniversalAdBlocker.resolveAbsoluteUrl(rawHref, baseUrl) ?: return null
        }
        if (UniversalAdBlocker.isAdOrTrackerUrl(resolved)) return null
        if (resolved.trimEnd('/').equals(baseUrl.trimEnd('/'), ignoreCase = true)) return null

        val container = if (el.tagName().equals("a", ignoreCase = true)) {
            el.closest("li, article, .episode-item, .ep-item") ?: el
        } else {
            el
        }

        val numText = cleanText(
            container.selectFirst(".num-epi, .epl-num, .numerando, .ep-num, .episode-number, [data-number]")
                ?.let { it.attr("data-number").ifBlank { it.text() } }
        )
        val rawTitle = cleanText(
            container.selectFirst(".entry-title, .epl-title, .episodiotitle a, .episodiotitle, .ep-name, h2, h3, h4, .title")
                ?.text()
        ).ifBlank { cleanText(anchor.attr("title")) }
            .ifBlank { cleanText(anchor.text()) }
            .ifBlank { cleanText(container.selectFirst("img")?.attr("alt")) }
            .ifBlank { numText }

        if (UniversalAdBlocker.isAdLabel(rawTitle)) return null

        val combinedForParse = "$numText $rawTitle ${container.attr("data-episode")} ${anchor.attr("data-number")}"
        val (seasonNum, epNum) = extractSeasonAndEpisode(combinedForParse, resolved, defaultSeason)

        val finalName = rawTitle.ifBlank {
            when {
                seasonNum != null && epNum != null -> "Episode $epNum"
                epNum != null -> "Episode $epNum"
                else -> return null
            }
        }

        val thumb = container.selectFirst("img")?.let { resolveImageUrl(it, baseUrl) }

        return Episode(
            id = sha1Short(resolved),
            name = finalName,
            season = seasonNum ?: defaultSeason,
            episodeNumber = epNum,
            dataUrl = resolved,
            posterUrl = thumb
        )
    }

    private fun extractSeasonAndEpisode(
        text: String,
        url: String,
        defaultSeason: Int?
    ): Pair<Int?, Int?> {
        val sources = listOf(text, url)
        for (src in sources) {
            Regex("""\bS0?(\d{1,2})\s*[.\-_ ]?\s*E(?:p)?0?(\d{1,4})\b""", RegexOption.IGNORE_CASE).find(src)?.let { m ->
                return m.groupValues[1].toIntOrNull() to m.groupValues[2].toIntOrNull()
            }
            Regex("""(?:^|[^0-9])(\d{1,2})\s*[xX]\s*0?(\d{1,4})(?:[^0-9]|$)""").find(src)?.let { m ->
                val s = m.groupValues[1].toIntOrNull()
                val e = m.groupValues[2].toIntOrNull()
                if (s != null && s in 1..40 && e != null) return s to e
            }
            Regex("""season[-_ ]?0?(\d{1,2})[-_/ ]+ep(?:isode)?[-_ ]?0?(\d{1,4})""", RegexOption.IGNORE_CASE).find(src)?.let { m ->
                return m.groupValues[1].toIntOrNull() to m.groupValues[2].toIntOrNull()
            }
        }

        val season = Regex("""\bseason[-_ ]?0?(\d{1,2})\b""", RegexOption.IGNORE_CASE).find("$text $url")
            ?.groupValues?.getOrNull(1)?.toIntOrNull()
            ?: defaultSeason

        val ep = Regex("""(?:episode|ep\.?)\s*[-_#]?\s*0?(\d{1,4})\b""", RegexOption.IGNORE_CASE).find(text)
            ?.groupValues?.getOrNull(1)?.toIntOrNull()
            ?: Regex("""(?:episode|ep)[-_]0?(\d{1,4})(?:[^0-9]|$)""", RegexOption.IGNORE_CASE).find(url)
                ?.groupValues?.getOrNull(1)?.toIntOrNull()
            ?: Regex("""^\s*0?(\d{1,4})\s*$""").find(text.trim())?.groupValues?.getOrNull(1)?.toIntOrNull()

        return season to ep
    }

    private fun normalizeAndSortEpisodes(raw: List<Episode>): List<Episode> {
        if (raw.isEmpty()) return emptyList()

        val isShortcut: (Episode) -> Boolean = { ep ->
            val lower = ep.name.lowercase(Locale.US)
            lower.startsWith("first ") || lower.startsWith("latest ") || lower == "first" || lower == "latest"
        }
        val nonShortcuts = raw.filterNot(isShortcut)
        val working = if (nonShortcuts.size >= 2) nonShortcuts else raw

        val strictChapterUrlRe = Regex("""(?i)/chapter[-_/](\d+(?:\.\d+)?)(?:[/?#]|$)""")
        val chapterNumRe = Regex("""(?i)(?:\b(?:chapter|chap|ch|episode|ep)\.?\s*[-_/ #]*(\d+(?:\.\d+)?)|(?:^|\s)#(\d+(?:\.\d+)?)\b|^\s*(\d+(?:\.\d+)?)\s*(?:[-–—:.]|$))""")
        val chapterUrlRe = Regex("""(?i)\b(?:chapter|chap|ch\.?)[-_/ ]*(\d+(?:\.\d+)?)\b""")
        fun finitePos(v: Double?): Double? = v?.takeIf { it.isFinite() && it >= 0.0 }
        fun parseDecimalChapter(ep: Episode): Double? {
            // Prefer the explicit chapter label over URL digits so sites with numeric
            // upload IDs in `/chapter/<id>` never scramble chapter order.
            chapterNumRe.find(ep.name)?.let { m ->
                finitePos(m.groupValues[1].ifBlank { m.groupValues[2] }.ifBlank { m.groupValues[3] }.toDoubleOrNull())
            }?.let { return it }
            val fromField = finitePos(ep.episodeNumber?.toDouble())
            val fromUrl = finitePos(strictChapterUrlRe.find(ep.dataUrl)?.groupValues?.getOrNull(1)?.toDoubleOrNull())
                ?: finitePos(chapterUrlRe.find(ep.dataUrl)?.groupValues?.getOrNull(1)?.toDoubleOrNull())
            if (fromField != null && (fromUrl == null || fromField <= 5000.0 || fromUrl > 50000.0)) return fromField
            if (fromUrl != null) return fromUrl
            return fromField
        }
        val byKey = LinkedHashMap<String, Episode>()
        for (ep in working) {
            val isMangaChapterUrl = ep.dataUrl.contains("chapter", ignoreCase = true) ||
                ep.dataUrl.contains("/read/", ignoreCase = true)
            val decNum = parseDecimalChapter(ep)
            // Dedupe manga chapters by exact FLOAT chapter number (so decimals like
            // 158.1 vs 158.2 stay distinct, while duplicate scanlator uploads like
            // `Ch.38Vol.3` / `Ch.38` on comix.li merge into one clean entry!).
            val key = if (isMangaChapterUrl && decNum != null) {
                "CH:${"%.4f".format(Locale.US, decNum)}"
            } else if (isMangaChapterUrl) {
                "URL:${ep.dataUrl.trimEnd('/').lowercase(Locale.US)}"
            } else if (ep.episodeNumber != null) {
                "S${ep.season ?: 1}E${ep.episodeNumber}"
            } else {
                "URL:${ep.dataUrl}"
            }
            val existing = byKey[key]
            if (existing == null) {
                byKey[key] = ep
            } else {
                val existingIsShortcut = isShortcut(existing)
                val newIsShortcut = isShortcut(ep)
                val existingIsClean = existing.name.matches(Regex("""(?i)^ch(?:apter)?\.?\s*\d+(?:\.\d+)?$"""))
                val newIsClean = ep.name.matches(Regex("""(?i)^ch(?:apter)?\.?\s*\d+(?:\.\d+)?$"""))
                val existingHasVolNoise = existing.name.contains("vol.", ignoreCase = true)
                val newHasVolNoise = ep.name.contains("vol.", ignoreCase = true)
                val shouldReplace = (existingIsShortcut && !newIsShortcut) ||
                    (existingHasVolNoise && !newHasVolNoise) ||
                    (!existingIsClean && newIsClean && existing.name.contains("vol.", ignoreCase = true)) ||
                    (existing.posterUrl == null && ep.posterUrl != null)
                if (shouldReplace) {
                    byKey[key] = ep.copy(
                        posterUrl = ep.posterUrl ?: existing.posterUrl,
                        season = ep.season ?: existing.season
                    )
                }
            }
        }

        val list = byKey.values.toList()
        val sorted = list.sortedWith(
            compareBy<Episode>(
                { it.season ?: 1 },
                { parseDecimalChapter(it) ?: Double.MAX_VALUE },
                { it.episodeNumber ?: Int.MAX_VALUE },
                { it.name },
            )
        )
        return sorted.mapIndexed { idx, ep ->
            ep.copy(
                season = ep.season ?: 1,
                episodeNumber = ep.episodeNumber ?: (idx + 1)
            )
        }
    }

    // =========================================================================
    //  ULTIMATE PARALLEL STREAM RESOLVER + HEADLESS CHROMIUM WEBVIEW SNIFFER
    // =========================================================================

    suspend fun resolveCleanLinks(
        site: UniversalScraperSite,
        targetUrl: String,
        timeoutMs: Long = 24_000L
    ): ResolvedLinks {
        val safeBudgetMs = (timeoutMs - 1_500L).coerceIn(10_000L, 45_000L)
        val hardDeadlineMs = System.currentTimeMillis() + safeBudgetMs
        // Reserve ~10.5s for Active Multi-Server WebView Sniffing + ~2.6s for Live Stream Verification!
        val verifyReserveMs = 2_600L
        val webViewReserveMs = if (webViewSniffer.isWebViewAvailable() && safeBudgetMs >= 15_000L) 10_500L else 0L
        val staticDeadlineMs = (hardDeadlineMs - webViewReserveMs - verifyReserveMs)
            .coerceAtLeast(System.currentTimeMillis() + 4_500L)

        if (isYouTubeHost(targetUrl)) {
            return resolveYouTubeStreams(site, targetUrl)
        }

        val streams = Collections.synchronizedList(mutableListOf<StreamSource>())
        val subtitles = Collections.synchronizedList(mutableListOf<SubtitleTrack>())
        val seenStreamUrls = Collections.synchronizedSet(HashSet<String>())
        val seenSubUrls = Collections.synchronizedSet(HashSet<String>())
        val visitedPages = Collections.synchronizedSet(HashSet<String>())
        // Pair(embedUrl, Pair(referer, serverLabel))
        val externalEmbeds = Collections.synchronizedList(mutableListOf<Triple<String, String, String>>())

        fun addStream(
            url: String,
            extractorName: String,
            referer: String,
            qualityHint: String? = null,
            explicitFormat: StreamFormat? = null,
            extraHeaders: Map<String, String> = emptyMap(),
            preserveExactHeaders: Boolean = false
        ) {
            val clean = url.trim().replace("\\/", "/").replace("&amp;", "&")
            if (clean.isBlank() || UniversalAdBlocker.isAdOrTrackerUrl(clean)) return
            if (!clean.startsWith("http://", true) && !clean.startsWith("https://", true)) return
            if (!seenStreamUrls.add(clean)) return

            val format = explicitFormat ?: classifyFormat(clean)
            val quality = qualityHint?.takeIf { it.isNotBlank() } ?: inferQuality(clean) ?: "Auto"
            val headers = LinkedHashMap<String, String>()
            if (preserveExactHeaders && extraHeaders.isNotEmpty()) {
                // Keep Chromium's EXACT captured headers without inventing bogus Origin!
                headers.putAll(extraHeaders)
                if (headers.keys.none { it.equals("User-Agent", ignoreCase = true) }) {
                    headers["User-Agent"] = site.customHeaders["User-Agent"]?.takeIf { it.isNotBlank() } ?: DESKTOP_UA
                }
            } else {
                headers["User-Agent"] = site.customHeaders["User-Agent"]?.takeIf { it.isNotBlank() } ?: DESKTOP_UA
                if (referer.isNotBlank()) {
                    headers["Referer"] = referer
                }
                headers.putAll(extraHeaders)
            }

            streams.add(
                StreamSource(
                    id = sha1Short("$clean|$extractorName"),
                    providerId = site.id,
                    providerName = site.name,
                    extractorName = extractorName,
                    url = clean,
                    qualityLabel = quality,
                    qualityScore = scoreStream(clean, quality, format),
                    format = format,
                    headers = headers,
                    referer = headers.entries.firstOrNull { it.key.equals("Referer", true) }?.value
                        ?: referer.takeIf { it.isNotBlank() }
                )
            )
        }

        fun addSubtitle(url: String, lang: String = "en", label: String = "Subtitle", headers: Map<String, String> = emptyMap()) {
            val clean = url.trim().replace("\\/", "/").replace("&amp;", "&")
            if (clean.isBlank() || UniversalAdBlocker.isAdOrTrackerUrl(clean)) return
            if (!seenSubUrls.add(clean)) return
            subtitles.add(SubtitleTrack(url = clean, language = lang, label = label, headers = headers))
        }

        data class QueueNode(val url: String, val depth: Int, val referer: String, val label: String)

        // ---- PHASE 1A: ULTRA-FAST PARALLEL WAVE BFS + DEDICATED MULTI-SERVER EXTRACTORS ----
        var currentWave = listOf(QueueNode(targetUrl, 0, site.baseUrl, site.name))
        val waveSem = Semaphore(6)

        for (depth in 0..3) {
            if (currentWave.isEmpty() || System.currentTimeMillis() >= staticDeadlineMs || visitedPages.size >= 24) break
            val nextWaveRaw = Collections.synchronizedList(mutableListOf<QueueNode>())

            coroutineScope {
                currentWave.take(10).map { node ->
                    async {
                        waveSem.withPermit {
                            if (System.currentTimeMillis() >= staticDeadlineMs) return@withPermit
                            val cleanTarget = if (site.stripRedirects) {
                                UniversalAdBlocker.unwrapRedirectUrl(node.url, node.referer).url
                            } else {
                                UniversalAdBlocker.resolveAbsoluteUrl(node.url, node.referer) ?: node.url
                            }
                            if (!visitedPages.add(cleanTarget) || UniversalAdBlocker.isAdOrTrackerUrl(cleanTarget)) return@withPermit

                            // 1. Direct media shortcut
                            if (isDirectMediaUrl(cleanTarget)) {
                                addStream(cleanTarget, node.label, node.referer)
                                return@withPermit
                            }

                            // 2. YouTube embed
                            if (isYouTubeHost(cleanTarget)) {
                                val yt = resolveYouTubeStreams(site, cleanTarget)
                                yt.streams.forEach { s -> if (seenStreamUrls.add(s.url)) streams.add(s) }
                                yt.subtitles.forEach { sub -> if (seenSubUrls.add(sub.url)) subtitles.add(sub) }
                                return@withPermit
                            }

                            // 3. PixelDrain instant API
                            extractPixelDrainId(cleanTarget)?.let { pdId ->
                                addStream(
                                    url = "https://pixeldrain.com/api/file/$pdId?download",
                                    extractorName = "PixelDrain Direct",
                                    referer = "https://pixeldrain.com/",
                                    qualityHint = inferQuality(node.label) ?: "HD",
                                    explicitFormat = StreamFormat.MP4
                                )
                                return@withPermit
                            }

                            // 4. GoFile API
                            extractGoFileId(cleanTarget)?.let { gfId ->
                                extractGoFileStreams(gfId).forEach { (directUrl, q, token) ->
                                    addStream(
                                        url = directUrl,
                                        extractorName = "GoFile Direct",
                                        referer = "https://gofile.io/",
                                        qualityHint = q,
                                        explicitFormat = StreamFormat.MP4,
                                        extraHeaders = if (token.isNotBlank()) mapOf("Cookie" to "accountToken=$token") else emptyMap()
                                    )
                                }
                                if (streams.isNotEmpty()) return@withPermit
                            }

                            // 5. Dailymotion / Vimeo metadata APIs
                            if (cleanTarget.contains("dailymotion.com", true) || cleanTarget.contains("dai.ly", true)) {
                                extractDailymotionStreams(cleanTarget).forEach { (u, q) ->
                                    addStream(u, "Dailymotion", "https://www.dailymotion.com/", q, StreamFormat.HLS)
                                }
                                if (streams.isNotEmpty()) return@withPermit
                            }
                            if (cleanTarget.contains("vimeo.com", true)) {
                                extractVimeoStreams(cleanTarget, node.referer).forEach { (u, q, fmt) ->
                                    addStream(u, "Vimeo", "https://player.vimeo.com/", q, fmt)
                                }
                                if (streams.isNotEmpty()) return@withPermit
                            }

                            val fetched = runCatching {
                                fetchUrl(cleanTarget, site.customHeaders, referer = node.referer, timeoutMs = 4_800L)
                            }.getOrNull() ?: return@withPermit

                            if (fetched.contentType.startsWith("video/", true) ||
                                fetched.contentType.contains("mpegurl", true) ||
                                fetched.contentType.contains("dash+xml", true) ||
                                fetched.body.trimStart().startsWith("#EXTM3U")
                            ) {
                                val fmt = when {
                                    fetched.body.trimStart().startsWith("#EXTM3U") || fetched.contentType.contains("mpegurl", true) -> StreamFormat.HLS
                                    fetched.contentType.contains("dash+xml", true) -> StreamFormat.DASH
                                    else -> StreamFormat.MP4
                                }
                                addStream(fetched.finalUrl, node.label, node.referer, explicitFormat = fmt)
                                return@withPermit
                            }

                            if (fetched.statusCode !in 200..399 || fetched.body.length < 40) return@withPermit

                            val rawBody = fetched.body
                            val pageUrl = fetched.finalUrl

                            // 6. Scan raw HTML + unpacked Packer JS + decoded base64 for direct streams & subtitles
                            val directScan = scanTextForDirectMediaUrls(
                                rawText = rawBody,
                                providerId = site.id,
                                providerName = site.name,
                                extractorName = node.label.ifBlank { hostOf(pageUrl) },
                                referer = pageUrl,
                                userAgent = site.customHeaders["User-Agent"]?.takeIf { it.isNotBlank() } ?: DESKTOP_UA
                            )
                            directScan.streams.forEach { st ->
                                addStream(
                                    url = st.url,
                                    extractorName = "${node.label} · ${hostOf(st.url)}",
                                    referer = pageUrl,
                                    qualityHint = st.qualityLabel,
                                    explicitFormat = st.format
                                )
                            }
                            directScan.subtitles.forEach { sub ->
                                addSubtitle(sub.url, sub.language, sub.label ?: "Subtitle", sub.headers)
                            }

                            // 7. AnimePahe + Kwik.cx / Kwik.si dedicated extractor
                            if (pageUrl.contains("kwik.", true)) {
                                tryExtractKwikStream(pageUrl, rawBody).forEach { u ->
                                    addStream(u, "Kwik · ${node.label}", pageUrl, inferQuality(node.label), StreamFormat.HLS)
                                }
                            }

                            // 8. FirePlayer / As-CDN / ZephyrFlick AJAX extractor
                            if (rawBody.contains("FirePlayer", true) || pageUrl.contains("as-cdn", true) || pageUrl.contains("zephyrflick", true)) {
                                tryExtractFirePlayer(pageUrl, rawBody, site.customHeaders).forEach { (streamUrl, q, kind) ->
                                    addStream(
                                        url = streamUrl,
                                        extractorName = "FirePlayer · ${hostOf(pageUrl)}",
                                        referer = pageUrl,
                                        qualityHint = q,
                                        explicitFormat = if (kind == "hls") StreamFormat.HLS else StreamFormat.MP4
                                    )
                                }
                            }

                            // 9. DoodStream / StreamTape / VOE / OK.ru dedicated extractors
                            if (rawBody.contains("/pass_md5/", true)) {
                                tryExtractDoodStream(pageUrl, rawBody, site.customHeaders)?.let { (u, ref) ->
                                    addStream(u, "DoodStream", ref, "HD", StreamFormat.MP4)
                                }
                            }
                            if (pageUrl.contains("streamtape", true) || rawBody.contains("robotlink", true)) {
                                tryExtractStreamTape(pageUrl, rawBody)?.let { u ->
                                    addStream(u, "StreamTape", pageUrl, "HD", StreamFormat.MP4)
                                }
                            }
                            if (pageUrl.contains("voe.", true) || rawBody.contains("prompt(", true) && rawBody.contains("'hls'", true)) {
                                tryExtractVoe(pageUrl, rawBody).forEach { u ->
                                    addStream(u, "VOE", pageUrl, "HD", StreamFormat.HLS)
                                }
                            }
                            if (pageUrl.contains("ok.ru", true) || pageUrl.contains("odnoklassniki", true)) {
                                tryExtractOkRu(rawBody).forEach { (u, q) ->
                                    addStream(u, "OK.ru", "https://ok.ru/", q, StreamFormat.MP4)
                                }
                            }

                            if (depth >= 3) return@withPermit

                            val doc = Jsoup.parse(rawBody, pageUrl)
                            val origin = originOf(pageUrl)

                            fun enqueue(rawUrl: String?, lbl: String = "") {
                                if (rawUrl.isNullOrBlank()) return
                                val resolved = UniversalAdBlocker.resolveAbsoluteUrl(rawUrl, pageUrl) ?: return
                                if (UniversalAdBlocker.isAdOrTrackerUrl(resolved)) return
                                if (resolved in visitedPages) return
                                val clean = if (site.stripRedirects) {
                                    UniversalAdBlocker.unwrapRedirectUrl(resolved, pageUrl).url
                                } else resolved
                                val cleanLabel = lbl.ifBlank { hostOf(clean) }.take(28)
                                if (isDirectMediaUrl(clean)) {
                                    addStream(clean, cleanLabel, pageUrl)
                                    return
                                }
                                if (looksLikeEmbedOrMirrorHost(clean) && !sameHost(clean, pageUrl)) {
                                    externalEmbeds.add(Triple(clean, pageUrl, cleanLabel))
                                }
                                nextWaveRaw.add(QueueNode(clean, depth + 1, pageUrl, cleanLabel))
                            }

                            // 10. Direct <video>/<source> and <track> tags
                            doc.select("video source[src], video[src]").forEach { el ->
                                val s = UniversalAdBlocker.resolveAbsoluteUrl(el.attr("src"), pageUrl)
                                if (s != null) addStream(s, "Direct Video", pageUrl)
                            }
                            doc.select("track[src]").forEach { tr ->
                                UniversalAdBlocker.resolveAbsoluteUrl(tr.attr("src"), pageUrl)?.let {
                                    addSubtitle(it, tr.attr("srclang").ifBlank { "en" }, tr.attr("label").ifBlank { "Subtitle" })
                                }
                            }

                            // 11. AnimePahe episode watch page -> #resolutionMenu button[data-src] (kwik.cx/e/...)
                            if (pageUrl.contains("animepahe", true) || doc.select("#resolutionMenu [data-src]").isNotEmpty()) {
                                doc.select("#resolutionMenu [data-src], #pickDownload a[href*='pahe.win'], #resolutionMenu button[data-src]").forEach { btn ->
                                    val src = btn.attr("data-src").ifBlank { btn.attr("href") }
                                    val lbl = cleanText(btn.text()).ifBlank { "Kwik" }
                                    if (src.isNotBlank()) enqueue(src, "AnimePahe · $lbl")
                                }
                            }

                            // 12. GogoAnime / GogoAnime.by / AniKoto multi-server buttons (.anime_muti_link, [data-video])
                            doc.select(".anime_muti_link ul li a[data-video], .anime_muti_link li a[data-video], [data-video], [data-embed], [data-player-url]").forEach { el ->
                                val raw = el.attr("data-video")
                                    .ifBlank { el.attr("data-embed") }
                                    .ifBlank { el.attr("data-player-url") }
                                    .trim()
                                val lbl = cleanText(el.text()).ifBlank { "Server" }
                                if (raw.isNotBlank() && (raw.startsWith("http", true) || raw.startsWith("//"))) {
                                    enqueue(raw, lbl)
                                }
                            }

                            // 13. HiAnime / AniWaves / 9Anime / AniRex AJAX Episode Servers + Sources
                            val epIdParam = Regex("""[?&](?:ep|episode|episodeId)=([A-Za-z0-9_-]{1,32})""").find(pageUrl)?.groupValues?.getOrNull(1)
                                ?: doc.selectFirst(".ep-item.active[data-id], a.ssl-item.active[data-id], [data-ep-id]")?.let {
                                    it.attr("data-id").ifBlank { it.attr("data-ep-id") }
                                }
                            if (!epIdParam.isNullOrBlank()) {
                                val ajaxSources = resolveModernAjaxEpisodeServers(site, origin, pageUrl, epIdParam)
                                ajaxSources.forEach { (embedUrl, srvLabel) ->
                                    enqueue(embedUrl, srvLabel)
                                }
                            }

                            // 14. Iframes (src, data-src, data-litespeed-src, data-lazy-src, data-url)
                            doc.select("iframe").forEach { iframe ->
                                val src = listOf("src", "data-src", "data-litespeed-src", "data-lazy-src", "data-url")
                                    .firstNotNullOfOrNull { a -> iframe.attr(a).trim().takeIf { it.isNotBlank() && !it.startsWith("about:") } }
                                if (src != null) enqueue(src, "Embed · ${hostOf(src)}")
                            }

                            // 15. ToroPlay / AnimeSalt trembed & data-tplayernv server switchers
                            Regex("""[?&]trembed=\d+&trid=\d+(?:&trtype=\d+)?""").findAll(rawBody).forEach { m ->
                                val full = if (m.value.startsWith("?")) "${origin.trimEnd('/')}/${m.value}" else "${origin.trimEnd('/')}/?${m.value.trimStart('&')}"
                                enqueue(full, "Server")
                            }
                            doc.select("[data-tplayernv], [data-src*='trembed'], a[href*='trembed=']").forEach { el ->
                                enqueue(el.attr("href").ifBlank { el.attr("data-src") }, cleanText(el.text()).ifBlank { "Server" })
                            }

                            // 16. Themesia / AnimeDekho base64 <select class="mirror"> options
                            doc.select("select.mirror option, .mobius option, [data-em], [data-embed]").forEach { opt ->
                                val rawVal = opt.attr("value").ifBlank { opt.attr("data-em") }.ifBlank { opt.attr("data-embed") }.trim()
                                val decoded = UniversalAdBlocker.tryDecodeBase64Text(rawVal)
                                if (decoded != null) {
                                    val optDoc = Jsoup.parseBodyFragment(decoded, pageUrl)
                                    optDoc.select("iframe[src]").forEach { ifr ->
                                        enqueue(ifr.attr("src"), cleanText(opt.text()).ifBlank { "Mirror" })
                                    }
                                    if (decoded.trim().startsWith("http", true)) {
                                        enqueue(decoded.trim(), cleanText(opt.text()).ifBlank { "Mirror" })
                                    }
                                }
                            }

                            // 17. DooPlay wp-admin/admin-ajax.php (doo_player_ajax)
                            val dooOpts = doc.select(".dooplay_player_option[data-post], li.dooplay_player_option")
                            if (dooOpts.isNotEmpty() && depth == 0) {
                                val ajaxUrl = "${origin.trimEnd('/')}/wp-admin/admin-ajax.php"
                                for (opt in dooOpts.take(6)) {
                                    val post = opt.attr("data-post").trim()
                                    val nume = opt.attr("data-nume").trim()
                                    val type = opt.attr("data-type").trim().ifBlank { "movie" }
                                    if (post.isBlank() || nume.isBlank() || nume.equals("trailer", true)) continue
                                    runCatching {
                                        val ajaxResp = postForm(
                                            url = ajaxUrl,
                                            fields = mapOf("action" to "doo_player_ajax", "post" to post, "nume" to nume, "type" to type),
                                            customHeaders = site.customHeaders + ("X-Requested-With" to "XMLHttpRequest"),
                                            referer = pageUrl,
                                            timeoutMs = 4_500L
                                        )
                                        extractEmbedUrlFromAjaxBody(ajaxResp.body, origin)?.let { emb ->
                                            enqueue(emb, cleanText(opt.text()).ifBlank { "Server $nume" })
                                        }
                                    }
                                }
                            }

                            // 18. HubCloud / VCloud / GDFlix / FastDL / MKVKing / BollyFlix / 4KHDHub mirror hops
                            if (depth <= 2) {
                                val hubButtons = doc.select(
                                    "a.btn[href], a.button[href], a.maxbutton[href], a.download-btn[href], .entry-content a[href], .download-links a[href], main a[href], .card a[href], form[action]"
                                )
                                for (a in hubButtons.take(45)) {
                                    if (a.tagName().equals("form", true)) {
                                        val action = a.attr("action").trim()
                                        if (action.startsWith("http", true) && looksLikeEmbedOrMirrorHost(action)) {
                                            enqueue(action, "Mirror")
                                        }
                                        continue
                                    }
                                    val rawHref = a.attr("href").trim()
                                    if (rawHref.isBlank() || rawHref.startsWith("#") || rawHref.startsWith("javascript:", true)) continue
                                    val resolved = UniversalAdBlocker.resolveAbsoluteUrl(rawHref, pageUrl) ?: continue
                                    if (UniversalAdBlocker.isAdOrTrackerUrl(resolved)) continue
                                    val txt = cleanText(a.text()).lowercase()
                                    val isDirectButton = Regex("""(generate\s*direct|download\s*here|instant\s*download|direct\s*download|watch\s*online|fast\s*cloud|fsl\s*server|pixelserver|10gbps|hubcloud|vcloud|gdflix|fastdl|watch\s*now)""").containsMatchIn(txt)
                                    val isKnownHost = looksLikeEmbedOrMirrorHost(resolved) ||
                                        Regex("""(hubcloud|hubdrive|hubcdn|vcloud|gdflix|fastdl|gdtot|filepress|pixeldrain|gofile|workers\.dev|r2\.dev|fsl\.|fxlinks|hblinks|ozolinks|nexdrive|mkvking)""", RegexOption.IGNORE_CASE).containsMatchIn(resolved)

                                    if (resolved.contains("workers.dev", true) ||
                                        resolved.contains("r2.dev", true) ||
                                        resolved.contains("hubcdn.", true) ||
                                        resolved.contains("pixeldrain.com/api/file/", true) ||
                                        isDirectMediaUrl(resolved)
                                    ) {
                                        addStream(
                                            url = resolved,
                                            extractorName = cleanText(a.text()).ifBlank { hostOf(resolved) }.take(28),
                                            referer = pageUrl,
                                            qualityHint = inferQuality("$txt $resolved")
                                        )
                                    } else if (isDirectButton || (isKnownHost && (depth == 0 || txt.length in 2..60))) {
                                        enqueue(resolved, cleanText(a.text()).ifBlank { hostOf(resolved) }.take(28))
                                    }
                                }
                            }
                        }
                    }
                }.awaitAll()
            }

            if (streams.size >= 5) break

            currentWave = nextWaveRaw
                .distinctBy { it.url }
                .filter { it.url !in visitedPages }
                .sortedByDescending { node ->
                    when {
                        node.url.contains("kwik.", true) -> 115L
                        node.url.contains("trembed=", true) -> 105L
                        looksLikeEmbedOrMirrorHost(node.url) -> 95L
                        node.url.contains("embed", true) || node.url.contains("player", true) -> 85L
                        else -> 40L
                    }
                }
                .take(10)
        }

        // ---- PHASE 1B: CLOUDSTREAM 100+ BUILT-IN EXTRACTORS IN PARALLEL ----
        val triedCloudStreamEmbeds = Collections.synchronizedSet(HashSet<String>())
        suspend fun runCloudStreamOnEmbeds(embeds: List<Triple<String, String, String>>, maxBudgetMs: Long) {
            val fresh = embeds.distinctBy { it.first }.filter { triedCloudStreamEmbeds.add(it.first) }.take(10)
            if (fresh.isEmpty() || maxBudgetMs < 1_200L) return
            withTimeoutOrNull(maxBudgetMs) {
                coroutineScope {
                    fresh.map { (embedUrl, ref, srvLabel) ->
                        async {
                            try {
                                loadExtractor(
                                    url = embedUrl,
                                    referer = ref,
                                    subtitleCallback = { sub ->
                                        val mapped = CloudStreamMappers.mapSubtitleFile(sub)
                                        if (seenSubUrls.add(mapped.url)) subtitles.add(mapped)
                                    },
                                    callback = { link ->
                                        val mapped = CloudStreamMappers.mapExtractorLink(link, site.id, site.name)
                                        val labeled = if (srvLabel.isNotBlank() && !mapped.extractorName.contains(srvLabel, true)) {
                                            mapped.copy(extractorName = "$srvLabel · ${mapped.extractorName}")
                                        } else mapped
                                        if (!UniversalAdBlocker.isAdOrTrackerUrl(labeled.url) && seenStreamUrls.add(labeled.url)) {
                                            streams.add(labeled)
                                        }
                                    }
                                )
                            } catch (ce: CancellationException) {
                                throw ce
                            } catch (_: Throwable) {
                                // Ignore unsupported host
                            }
                        }
                    }.awaitAll()
                }
            }
        }

        if (streams.size < 4 && externalEmbeds.isNotEmpty()) {
            val csBudget = (staticDeadlineMs + 1_200L - System.currentTimeMillis()).coerceIn(1_800L, 4_000L)
            runCloudStreamOnEmbeds(externalEmbeds.toList(), csBudget)
        }

        // ---- PHASE 2: ACTIVE MULTI-SERVER HEADLESS CHROMIUM WEBVIEW SNIFFER ----
        // Runs whenever fewer than 2 streams were found statically!
        // Opens the real watch page in a laid-out 1280x720 Chromium WebView, clicks Play, AND
        // actively cycles through ALL server buttons (Hoshi, HD-1, Vidstream, HD-2, DatSaV,
        // Vidplay, BYFMS, DGHG, MyCloud, etc.), capturing exact per-iframe headers + streams!
        val webViewDeadlineMs = hardDeadlineMs - verifyReserveMs
        if (streams.size < 2 && webViewSniffer.isWebViewAvailable() && System.currentTimeMillis() < webViewDeadlineMs - 2_200L) {
            val primaryBudget = (webViewDeadlineMs - System.currentTimeMillis()).coerceIn(3_500L, 9_500L)
            val mainSniff = webViewSniffer.sniffMediaStreams(
                targetUrl = targetUrl,
                referer = site.baseUrl,
                customHeaders = site.customHeaders,
                timeoutMs = primaryBudget,
                maxStreams = 8,
                cycleServers = true,
                maxServersToTry = 5
            )

            mainSniff.media.forEach { cand ->
                val srvPrefix = cand.serverLabel.takeIf { it.isNotBlank() }?.let { "$it · " }.orEmpty()
                val fmt = when (cand.formatHint) {
                    "HLS" -> StreamFormat.HLS
                    "DASH" -> StreamFormat.DASH
                    "MP4" -> StreamFormat.MP4
                    else -> classifyFormat(cand.url).takeIf { it != StreamFormat.OTHER } ?: StreamFormat.HLS
                }
                addStream(
                    url = cand.url,
                    extractorName = "${srvPrefix}${hostOf(cand.url)}",
                    referer = cand.referer,
                    explicitFormat = fmt,
                    extraHeaders = cand.headers,
                    preserveExactHeaders = cand.fromNetworkIntercept
                )
            }
            mainSniff.subtitles.forEach { sub ->
                addSubtitle(sub.url, "en", sub.serverLabel.ifBlank { "Subtitle" }, sub.headers)
            }

            // Feed ALL WebView-discovered server iframes into CloudStream extractors in parallel!
            val newWebViewEmbeds = mainSniff.iframeCandidates
                .filter { !UniversalAdBlocker.isAdOrTrackerUrl(it.url) && !it.url.equals(targetUrl, true) }
                .map { Triple(it.url, it.pageUrl.ifBlank { mainSniff.finalUrl.ifBlank { targetUrl } }, it.serverLabel) }

            if (newWebViewEmbeds.isNotEmpty() && streams.size < 4) {
                val leftForCs = (webViewDeadlineMs - System.currentTimeMillis()).coerceAtMost(2_500L)
                if (leftForCs >= 1_200L) {
                    runCloudStreamOnEmbeds(newWebViewEmbeds, leftForCs)
                }
            }

            // If still < 2 streams, directly sniff up to 2 top embed iframes inside Chromium!
            if (streams.size < 2) {
                val iframeTargets = (newWebViewEmbeds + externalEmbeds.toList())
                    .distinctBy { it.first }
                    .filter { !it.first.equals(targetUrl, true) && !UniversalAdBlocker.isAdOrTrackerUrl(it.first) }
                    .sortedByDescending { (u, _, _) -> if (looksLikeEmbedOrMirrorHost(u)) 100 else 50 }
                    .take(2)

                for ((embedUrl, embedRef, srvLabel) in iframeTargets) {
                    val leftMs = webViewDeadlineMs - System.currentTimeMillis()
                    if (leftMs < 2_500L || streams.size >= 3) break
                    val innerSniff = webViewSniffer.sniffMediaStreams(
                        targetUrl = embedUrl,
                        referer = embedRef,
                        customHeaders = site.customHeaders,
                        timeoutMs = minOf(leftMs - 200L, 4_200L),
                        maxStreams = 4,
                        cycleServers = false
                    )
                    innerSniff.media.forEach { cand ->
                        val prefix = srvLabel.ifBlank { cand.serverLabel }.takeIf { it.isNotBlank() }?.let { "$it · " }.orEmpty()
                        val fmt = when (cand.formatHint) {
                            "HLS" -> StreamFormat.HLS
                            "DASH" -> StreamFormat.DASH
                            "MP4" -> StreamFormat.MP4
                            else -> classifyFormat(cand.url).takeIf { it != StreamFormat.OTHER } ?: StreamFormat.HLS
                        }
                        addStream(
                            url = cand.url,
                            extractorName = "${prefix}${hostOf(cand.url)}",
                            referer = cand.referer,
                            explicitFormat = fmt,
                            extraHeaders = cand.headers,
                            preserveExactHeaders = cand.fromNetworkIntercept
                        )
                    }
                    innerSniff.subtitles.forEach { sub ->
                        addSubtitle(sub.url, "en", "Subtitle", sub.headers)
                    }
                }
            }
        }

        // ---- PHASE 3: LIVE PARALLEL STREAM VERIFIER & 4-PROFILE HEADER AUTO-NEGOTIATOR ----
        // Probes candidate streams in parallel to verify HTTP 200/206 + genuine `#EXTM3U` / `video/*` / `<MPD`
        // and automatically finds the exact Referer/Origin header set accepted by each CDN!
        val uniqueCandidates = streams
            .distinctBy { it.url }
            .sortedByDescending { it.qualityScore }
            .take(16)

        val verifyBudgetMs = (hardDeadlineMs - System.currentTimeMillis()).coerceIn(1_200L, 2_800L)
        val verifiedStreams = if (uniqueCandidates.isNotEmpty() && verifyBudgetMs >= 1_200L) {
            verifyAndNegotiateStreams(uniqueCandidates, verifyBudgetMs)
        } else {
            uniqueCandidates
        }

        val sorted = verifiedStreams
            .distinctBy { it.url }
            .sortedByDescending { it.qualityScore }
            .take(30)

        return ResolvedLinks(
            streams = sorted,
            subtitles = subtitles.distinctBy { it.url }
        )
    }

    /**
     * Probes candidate streams concurrently across up to 4 header profiles:
     *   1. Exact captured headers (`User-Agent` + `Referer` + `Origin` + `Cookie`)
     *   2. `User-Agent` + `Referer` only (strips `Origin` & `Cookie`)
     *   3. Clean `User-Agent` only (no `Referer`, no `Origin` — fixes R2/MegaVid/Bunny/Fastly 403s)
     *   4. Stream host's own origin as `Referer` + `User-Agent`
     *
     * Validates the first 2 KB for `#EXTM3U` (setting `StreamFormat.HLS` + parsing resolution),
     * `<MPD` (`StreamFormat.DASH`), or genuine `video/...` / binary media (`StreamFormat.MP4`).
     * Drops dead 403/404/HTML error URLs whenever at least 1 live verified stream exists.
     */
    private suspend fun verifyAndNegotiateStreams(
        candidates: List<StreamSource>,
        budgetMs: Long
    ): List<StreamSource> {
        val probeClient = okHttpClient.newBuilder()
            .connectTimeout(1_700L, TimeUnit.MILLISECONDS)
            .readTimeout(2_000L, TimeUnit.MILLISECONDS)
            .callTimeout(2_300L, TimeUnit.MILLISECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()

        val sem = Semaphore(8)
        val outcomes = withTimeoutOrNull(budgetMs) {
            coroutineScope {
                candidates.map { src ->
                    async {
                        sem.withPermit {
                            probeStreamWithProfiles(probeClient, src)
                        }
                    }
                }.awaitAll()
            }
        } ?: return candidates

        val live = outcomes.filter { it.verified }.map { it.source }
        return if (live.isNotEmpty()) {
            live
        } else {
            outcomes.filter { !it.hardDead }.map { it.source }
        }
    }

    private data class SingleProbeResult(
        val source: StreamSource,
        val verified: Boolean,
        val hardDead: Boolean
    )

    private fun buildHeaderProfiles(src: StreamSource): List<Map<String, String>> {
        val ua = src.headers.entries.firstOrNull { it.key.equals("User-Agent", true) }?.value
            ?.takeIf { it.isNotBlank() } ?: DESKTOP_UA
        val ref = src.headers.entries.firstOrNull { it.key.equals("Referer", true) }?.value
            ?.takeIf { it.isNotBlank() } ?: src.referer?.takeIf { it.isNotBlank() }
        val streamOrigin = runCatching { originOf(src.url) + "/" }.getOrNull()

        val profiles = mutableListOf<Map<String, String>>()
        // Profile 1: Exact captured headers
        if (src.headers.isNotEmpty()) {
            profiles.add(src.headers)
        }
        // Profile 2: Referer + UA only (strips Origin/Cookie which often trigger 403 on CDNs)
        if (!ref.isNullOrBlank()) {
            val p2 = linkedMapOf("User-Agent" to ua, "Referer" to ref)
            if (p2 != src.headers) profiles.add(p2)
        }
        // Profile 3: Clean UA ONLY (no Referer, no Origin — unlocks R2/MegaVid/Bunny/PixelDrain)
        val p3 = linkedMapOf("User-Agent" to ua)
        if (profiles.none { it == p3 }) profiles.add(p3)

        // Profile 4: Stream host's own origin as Referer + UA
        if (!streamOrigin.isNullOrBlank() && streamOrigin != ref) {
            profiles.add(linkedMapOf("User-Agent" to ua, "Referer" to streamOrigin))
        }
        return profiles.take(4)
    }

    private fun probeStreamWithProfiles(
        probeClient: OkHttpClient,
        src: StreamSource
    ): SingleProbeResult {
        val profiles = buildHeaderProfiles(src)
        var sawHardDead = false

        for (profile in profiles) {
            val res = runSingleHeaderProbe(probeClient, src.url, profile)
            if (res.alive) {
                val detectedFmt = res.detectedFormat ?: src.format
                val detectedQuality = res.detectedQuality ?: src.qualityLabel
                val winningRef = profile.entries.firstOrNull { it.key.equals("Referer", true) }?.value
                val upgraded = src.copy(
                    format = detectedFmt,
                    qualityLabel = detectedQuality,
                    qualityScore = scoreStream(src.url, detectedQuality, detectedFmt) + 600,
                    headers = profile,
                    referer = winningRef
                )
                return SingleProbeResult(upgraded, verified = true, hardDead = false)
            }
            if (res.isHtmlOrGone) {
                sawHardDead = true
            }
        }
        return SingleProbeResult(src, verified = false, hardDead = sawHardDead)
    }

    private data class HeaderProbeOutcome(
        val alive: Boolean,
        val isHtmlOrGone: Boolean = false,
        val detectedFormat: StreamFormat? = null,
        val detectedQuality: String? = null
    )

    private fun runSingleHeaderProbe(
        probeClient: OkHttpClient,
        url: String,
        headers: Map<String, String>
    ): HeaderProbeOutcome {
        return runCatching {
            val reqBuilder = Request.Builder()
                .url(url)
                .header("Accept", "*/*")
                .header("Range", "bytes=0-8191")
            headers.forEach { (k, v) ->
                if (k.isNotBlank() && v.isNotBlank() && !k.equals("Range", true)) {
                    reqBuilder.header(k, v)
                }
            }
            probeClient.newCall(reqBuilder.build()).execute().use { resp ->
                // Some HLS servers reject Range requests with 416/400 -> retry once without Range
                if (resp.code == 416 || resp.code == 400) {
                    val plainBuilder = Request.Builder().url(url).header("Accept", "*/*")
                    headers.forEach { (k, v) -> if (k.isNotBlank() && v.isNotBlank()) plainBuilder.header(k, v) }
                    return@runCatching probeClient.newCall(plainBuilder.build()).execute().use { r2 ->
                        evaluateProbeResponse(r2)
                    }
                }
                evaluateProbeResponse(resp)
            }
        }.getOrDefault(HeaderProbeOutcome(alive = false, isHtmlOrGone = false))
    }

    private fun evaluateProbeResponse(resp: okhttp3.Response): HeaderProbeOutcome {
        val code = resp.code
        if (code == 404 || code == 410) return HeaderProbeOutcome(alive = false, isHtmlOrGone = true)
        if (code !in 200..299) return HeaderProbeOutcome(alive = false, isHtmlOrGone = code == 403)

        val ct = resp.header("Content-Type").orEmpty().lowercase()
        val peekBytes = runCatching {
            val source = resp.body?.source() ?: return@runCatching ByteArray(0)
            source.request(8192L)
            val avail = minOf(source.buffer.size, 8192L)
            if (avail > 0L) source.buffer.clone().readByteArray(avail) else ByteArray(0)
        }.getOrDefault(ByteArray(0))

        val headText = String(peekBytes, Charsets.UTF_8).trimStart('\uFEFF', ' ', '\t', '\r', '\n')
        val headLower = headText.lowercase()
        val totalLen = parseTotalContentLength(resp)

        // 1. Genuine HLS playlist (#EXTM3U) — reject short < 45s decoy loops!
        if (headText.startsWith("#EXTM3U") || headText.take(256).contains("#EXTM3U") || ct.contains("mpegurl")) {
            if (isShortHlsDecoy(headText)) {
                return HeaderProbeOutcome(alive = false, isHtmlOrGone = true)
            }
            val quality = parseHlsMasterMaxQuality(headText)
            return HeaderProbeOutcome(alive = true, detectedFormat = StreamFormat.HLS, detectedQuality = quality)
        }

        // 2. Genuine DASH manifest (<MPD)
        if (headText.contains("<MPD", ignoreCase = true) || ct.contains("dash+xml")) {
            return HeaderProbeOutcome(alive = true, detectedFormat = StreamFormat.DASH)
        }

        // 3. Reject HTML error pages / Cloudflare interstitials / JSON error payloads!
        if (ct.contains("text/html") || headLower.startsWith("<!doctype") || headLower.startsWith("<html") ||
            (ct.contains("application/json") && (headLower.contains("\"error\"") || headLower.contains("\"status\":4")))
        ) {
            return HeaderProbeOutcome(alive = false, isHtmlOrGone = true)
        }

        // 4. Genuine video/* or binary MP4/MKV/WebM/TS media stream
        val looksLikeMp4Box = peekBytes.size >= 8 &&
            peekBytes[4] == 'f'.code.toByte() && peekBytes[5] == 't'.code.toByte() &&
            peekBytes[6] == 'y'.code.toByte() && peekBytes[7] == 'p'.code.toByte()
        val looksLikeEbml = peekBytes.size >= 4 &&
            peekBytes[0] == 0x1A.toByte() && peekBytes[1] == 0x45.toByte() &&
            peekBytes[2] == 0xDF.toByte() && peekBytes[3] == 0xA3.toByte()

        if (ct.startsWith("video/") || looksLikeMp4Box || looksLikeEbml ||
            (ct.contains("octet-stream") && peekBytes.size >= 256)
        ) {
            if (totalLen != null && totalLen in 1L until 850_000L) {
                return HeaderProbeOutcome(alive = false, isHtmlOrGone = true)
            }
            val mp4Dur = parseMp4MvhdDurationSeconds(peekBytes)
            if (mp4Dur != null && mp4Dur > 0.5 && mp4Dur < 45.0) {
                return HeaderProbeOutcome(alive = false, isHtmlOrGone = true)
            }
            return HeaderProbeOutcome(alive = true, detectedFormat = StreamFormat.MP4)
        }

        return HeaderProbeOutcome(alive = false, isHtmlOrGone = false)
    }

    private fun parseHlsMasterMaxQuality(m3u8Head: String): String? {
        val heights = Regex("""RESOLUTION=\d+x(\d{3,4})""", RegexOption.IGNORE_CASE)
            .findAll(m3u8Head)
            .mapNotNull { it.groupValues[1].toIntOrNull() }
            .toList()
        val maxH = heights.maxOrNull() ?: return null
        return when {
            maxH >= 2000 -> "4K"
            maxH >= 1000 -> "1080p"
            maxH >= 700 -> "720p"
            maxH >= 450 -> "480p"
            else -> "${maxH}p"
        }
    }

    // =========================================================================
    //  DEDICATED HOST EXTRACTOR HELPERS
    // =========================================================================

    private fun tryExtractKwikStream(pageUrl: String, rawHtml: String): List<String> {
        val out = mutableListOf<String>()
        val unpacked = UniversalAdBlocker.unpackPackerJs(rawHtml).joinToString("\n") + "\n" + rawHtml
        Regex("""https?://[^\s"'<>\\]+\.m3u8[^\s"'<>\\]*""", RegexOption.IGNORE_CASE)
            .findAll(unpacked)
            .forEach { out.add(it.value) }
        return out.distinct()
    }

    private suspend fun resolveModernAjaxEpisodeServers(
        site: UniversalScraperSite,
        origin: String,
        referer: String,
        episodeId: String
    ): List<Pair<String, String>> {
        val out = Collections.synchronizedList(mutableListOf<Pair<String, String>>())
        val endpoints = listOf(
            "${origin.trimEnd('/')}/ajax/v2/episode/servers?episodeId=$episodeId",
            "${origin.trimEnd('/')}/ajax/episode/servers?episodeId=$episodeId",
            "${origin.trimEnd('/')}/ajax/server/list/$episodeId",
            "${origin.trimEnd('/')}/ajax/episode/servers?id=$episodeId"
        )
        for (srvUrl in endpoints) {
            val resp = runCatching {
                fetchUrl(srvUrl, site.customHeaders + ("X-Requested-With" to "XMLHttpRequest"), referer = referer, timeoutMs = 4_500L)
            }.getOrNull() ?: continue
            if (resp.statusCode !in 200..399 || resp.body.length < 20) continue
            val html = if (resp.body.trim().startsWith("{")) {
                runCatching {
                    val obj = json.parseToJsonElement(resp.body) as? JsonObject
                    (obj?.get("html") as? JsonPrimitive)?.contentOrNull
                        ?: (obj?.get("result") as? JsonPrimitive)?.contentOrNull
                        ?: ""
                }.getOrDefault("")
            } else resp.body
            if (html.isBlank()) continue

            val frag = Jsoup.parseBodyFragment(html, origin)
            val serverItems = frag.select(".server-item[data-id], [data-link-id], [data-sv-id], [data-server-id], a[data-id], li[data-id], button[data-id]")
            val sem = Semaphore(4)
            coroutineScope {
                serverItems.take(8).map { srv ->
                    async {
                        sem.withPermit {
                            val sid = srv.attr("data-id")
                                .ifBlank { srv.attr("data-link-id") }
                                .ifBlank { srv.attr("data-sv-id") }
                                .ifBlank { srv.attr("data-server-id") }
                                .trim()
                            if (sid.isBlank()) return@withPermit
                            val srvLabel = cleanText(srv.text()).ifBlank { "Server" }
                            val srcEndpoints = when {
                                srvUrl.contains("/v2/") -> listOf("${origin.trimEnd('/')}/ajax/v2/episode/sources?id=$sid")
                                srvUrl.contains("/server/list/") -> listOf(
                                    "${origin.trimEnd('/')}/ajax/server/$sid",
                                    "${origin.trimEnd('/')}/ajax/sources/$sid"
                                )
                                else -> listOf(
                                    "${origin.trimEnd('/')}/ajax/episode/sources?id=$sid",
                                    "${origin.trimEnd('/')}/ajax/sources/$sid"
                                )
                            }
                            for (srcEp in srcEndpoints) {
                                val found = runCatching {
                                    val srcResp = fetchUrl(srcEp, site.customHeaders + ("X-Requested-With" to "XMLHttpRequest"), referer = referer, timeoutMs = 4_000L)
                                    val rootObj = json.parseToJsonElement(srcResp.body) as? JsonObject
                                    val directLink = (rootObj?.get("link") as? JsonPrimitive)?.contentOrNull
                                        ?: ((rootObj?.get("result") as? JsonObject)?.get("url") as? JsonPrimitive)?.contentOrNull
                                        ?: (rootObj?.get("url") as? JsonPrimitive)?.contentOrNull
                                    if (!directLink.isNullOrBlank() && directLink.startsWith("http", true)) {
                                        out.add(directLink to srvLabel)
                                        true
                                    } else false
                                }.getOrDefault(false)
                                if (found) break
                            }
                        }
                    }
                }.awaitAll()
            }
            if (out.isNotEmpty()) break
        }
        return out.toList()
    }

    private fun tryExtractFirePlayer(
        pageUrl: String,
        rawHtml: String,
        customHeaders: Map<String, String>
    ): List<Triple<String, String, String>> {
        val hash = Regex("""FirePlayer\(\s*['"]([a-fA-F0-9]{16,64})['"]""").find(rawHtml)?.groupValues?.getOrNull(1)
            ?: Regex("""/video/([a-fA-F0-9]{16,64})(?:[/?#]|$)""").find(pageUrl)?.groupValues?.getOrNull(1)
            ?: Regex("""player/index\.php\?data=([a-fA-F0-9]{16,64})""").find(rawHtml)?.groupValues?.getOrNull(1)
            ?: return emptyList()

        val origin = runCatching { originOf(pageUrl) }.getOrNull() ?: return emptyList()
        val apiUrl = "$origin/player/index.php?data=$hash&do=getVideo"

        val resp = runCatching {
            postForm(
                url = apiUrl,
                fields = mapOf("hash" to hash, "r" to origin),
                customHeaders = customHeaders,
                referer = pageUrl,
                timeoutMs = 6_500L
            )
        }.getOrNull() ?: return emptyList()

        if (resp.statusCode !in 200..399 || resp.body.isBlank()) return emptyList()
        val out = mutableListOf<Triple<String, String, String>>()
        val label = hostOf(pageUrl)

        runCatching {
            val obj = json.parseToJsonElement(resp.body) as? JsonObject ?: return@runCatching
            listOf("securedLink", "videoSource", "hls", "file", "url").forEach { key ->
                val v = (obj[key] as? JsonPrimitive)?.contentOrNull?.replace("\\/", "/")?.trim()
                if (!v.isNullOrBlank() && (v.startsWith("http://", true) || v.startsWith("https://", true))) {
                    out.add(Triple(v, pageUrl, label))
                }
            }
        }
        return out
    }

    private fun tryExtractDoodStream(
        pageUrl: String,
        rawHtml: String,
        customHeaders: Map<String, String>
    ): Pair<String, String>? {
        val md5Path = Regex("""(/pass_md5/[^'"]+)""").find(rawHtml)?.groupValues?.getOrNull(1) ?: return null
        val token = Regex("""\?token=([^&'"]+)""").find(rawHtml)?.groupValues?.getOrNull(1)
            ?: md5Path.substringAfterLast('/')
        val origin = runCatching { originOf(pageUrl) }.getOrNull() ?: return null
        val md5Url = "$origin$md5Path"
        val res = runCatching {
            fetchUrl(md5Url, customHeaders, referer = pageUrl, timeoutMs = 6_000L)
        }.getOrNull() ?: return null
        val baseStream = res.body.trim()
        if (!baseStream.startsWith("http", ignoreCase = true)) return null
        val chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789"
        val rand = (1..10).map { chars.random() }.joinToString("")
        val expiry = System.currentTimeMillis()
        return "$baseStream$rand?token=$token&expiry=$expiry" to "$origin/"
    }

    private fun tryExtractStreamTape(pageUrl: String, rawHtml: String): String? {
        val m = Regex("""document\.getElementById\(['"](?:robotlink|ideoolink)['"]\)\.innerHTML\s*=\s*['"]([^'"]+)['"]\s*\+\s*\(['"]([^'"]+)['"]\)\.substring\((\d+)\)""")
            .find(rawHtml) ?: return null
        val part1 = m.groupValues[1]
        val part2 = m.groupValues[2]
        val cut = m.groupValues[3].toIntOrNull() ?: 0
        if (cut >= part2.length) return null
        val combined = "$part1${part2.substring(cut)}"
        val full = when {
            combined.startsWith("//") -> "https:$combined"
            combined.startsWith("http", true) -> combined
            else -> "https://$combined"
        }
        return "$full&stream=1"
    }

    private fun tryExtractVoe(pageUrl: String, rawHtml: String): List<String> {
        val out = mutableListOf<String>()
        Regex("""['"]hls['"]\s*:\s*['"]([^'"]+)['"]""", RegexOption.IGNORE_CASE).findAll(rawHtml).forEach { m ->
            val v = m.groupValues[1].trim()
            if (v.startsWith("http", true)) out.add(v)
            else UniversalAdBlocker.tryDecodeBase64Url(v)?.let { out.add(it) }
        }
        Regex("""['"]mp4['"]\s*:\s*['"]([^'"]+)['"]""", RegexOption.IGNORE_CASE).findAll(rawHtml).forEach { m ->
            val v = m.groupValues[1].trim()
            if (v.startsWith("http", true)) out.add(v)
            else UniversalAdBlocker.tryDecodeBase64Url(v)?.let { out.add(it) }
        }
        return out.distinct()
    }

    private fun tryExtractOkRu(rawHtml: String): List<Pair<String, String>> {
        val out = mutableListOf<Pair<String, String>>()
        val decoded = rawHtml.replace("&quot;", "\"").replace("\\u0026", "&").replace("\\/", "/")
        Regex("""["']hlsManifestUrl["']\s*:\s*["'](https?://[^"']+)["']""").find(decoded)
            ?.groupValues?.getOrNull(1)?.let { out.add(it to "Auto HLS") }
        Regex("""["']name["']\s*:\s*["'](full|hd|sd|low|lowest|mobile)["'][^}]*["']url["']\s*:\s*["'](https?://[^"']+)["']""")
            .findAll(decoded).forEach { m ->
                val q = when (m.groupValues[1].lowercase()) {
                    "full" -> "1080p"
                    "hd" -> "720p"
                    "sd" -> "480p"
                    else -> "360p"
                }
                out.add(m.groupValues[2] to q)
            }
        return out
    }

    private fun extractPixelDrainId(url: String): String? =
        Regex("""pixeldrain\.(?:com|dev|net)/(?:u|l)/([A-Za-z0-9_-]{6,})""", RegexOption.IGNORE_CASE)
            .find(url)?.groupValues?.getOrNull(1)

    private fun extractGoFileId(url: String): String? =
        Regex("""gofile\.io/d/([A-Za-z0-9_-]{4,})""", RegexOption.IGNORE_CASE)
            .find(url)?.groupValues?.getOrNull(1)

    private fun extractGoFileStreams(contentId: String): List<Triple<String, String, String>> {
        return runCatching {
            val accResp = postJson("https://api.gofile.io/accounts", "{}")
            val token = (json.parseToJsonElement(accResp.body) as? JsonObject)
                ?.get("data")?.let { (it as? JsonObject)?.get("token") }
                ?.let { (it as? JsonPrimitive)?.contentOrNull } ?: return emptyList()
            val contentResp = fetchUrl(
                "https://api.gofile.io/contents/$contentId?wt=4fd6sg89d7s6",
                customHeaders = mapOf("Authorization" to "Bearer $token"),
                timeoutMs = 7_000L
            )
            val children = (json.parseToJsonElement(contentResp.body) as? JsonObject)
                ?.get("data")?.let { (it as? JsonObject)?.get("children") as? JsonObject } ?: return emptyList()
            val out = mutableListOf<Triple<String, String, String>>()
            children.values.forEach { childEl ->
                val obj = childEl as? JsonObject ?: return@forEach
                val link = (obj["link"] as? JsonPrimitive)?.contentOrNull ?: return@forEach
                val name = (obj["name"] as? JsonPrimitive)?.contentOrNull.orEmpty()
                if (Regex("""\.(mp4|mkv|webm|mov|avi)$""", RegexOption.IGNORE_CASE).containsMatchIn(name) ||
                    (obj["mimetype"] as? JsonPrimitive)?.contentOrNull?.startsWith("video/") == true
                ) {
                    out.add(Triple(link, "accountToken=$token", inferQuality(name) ?: "HD"))
                }
            }
            out
        }.getOrDefault(emptyList())
    }

    private fun extractDailymotionStreams(url: String): List<Pair<String, String>> {
        val id = Regex("""(?:dailymotion\.com/(?:video|embed/video)/|dai\.ly/)([A-Za-z0-9]+)""", RegexOption.IGNORE_CASE)
            .find(url)?.groupValues?.getOrNull(1) ?: return emptyList()
        return runCatching {
            val resp = fetchUrl("https://www.dailymotion.com/player/metadata/video/$id", timeoutMs = 7_000L)
            val qualities = (json.parseToJsonElement(resp.body) as? JsonObject)?.get("qualities") as? JsonObject ?: return emptyList()
            val out = mutableListOf<Pair<String, String>>()
            qualities.forEach { (qKey, arrEl) ->
                (arrEl as? JsonArray)?.forEach { item ->
                    val u = (item as? JsonObject)?.get("url")?.let { (it as? JsonPrimitive)?.contentOrNull }
                    if (!u.isNullOrBlank()) out.add(u to if (qKey == "auto") "Auto" else "${qKey}p")
                }
            }
            out
        }.getOrDefault(emptyList())
    }

    private fun extractVimeoStreams(url: String, referer: String): List<Triple<String, String, StreamFormat>> {
        val id = Regex("""vimeo\.com/(?:video/)?(\d+)""", RegexOption.IGNORE_CASE)
            .find(url)?.groupValues?.getOrNull(1) ?: return emptyList()
        return runCatching {
            val resp = fetchUrl("https://player.vimeo.com/video/$id/config", referer = referer, timeoutMs = 7_000L)
            val files = (json.parseToJsonElement(resp.body) as? JsonObject)
                ?.get("request")?.let { (it as? JsonObject)?.get("files") as? JsonObject } ?: return emptyList()
            val out = mutableListOf<Triple<String, String, StreamFormat>>()
            ((files["hls"] as? JsonObject)?.get("cdns") as? JsonObject)?.values?.forEach { cdn ->
                (cdn as? JsonObject)?.get("url")?.let { (it as? JsonPrimitive)?.contentOrNull }?.let { u ->
                    out.add(Triple(u, "Auto HLS", StreamFormat.HLS))
                }
            }
            (files["progressive"] as? JsonArray)?.forEach { p ->
                val po = p as? JsonObject ?: return@forEach
                val u = (po["url"] as? JsonPrimitive)?.contentOrNull ?: return@forEach
                val q = (po["quality"] as? JsonPrimitive)?.contentOrNull ?: "HD"
                out.add(Triple(u, q, StreamFormat.MP4))
            }
            out
        }.getOrDefault(emptyList())
    }

    private fun extractEmbedUrlFromAjaxBody(body: String, baseUrl: String): String? {
        val trimmed = body.trim()
        if (trimmed.isBlank() || trimmed == "0") return null
        if (trimmed.startsWith("{")) {
            runCatching {
                val obj = json.parseToJsonElement(trimmed) as? JsonObject ?: return@runCatching
                val raw = (obj["embed_url"] as? JsonPrimitive)?.contentOrNull
                    ?: (obj["url"] as? JsonPrimitive)?.contentOrNull
                    ?: (obj["html"] as? JsonPrimitive)?.contentOrNull
                if (!raw.isNullOrBlank()) {
                    if (raw.contains("<iframe", ignoreCase = true)) {
                        return Jsoup.parseBodyFragment(raw, baseUrl).selectFirst("iframe")
                            ?.let { it.attr("src").ifBlank { it.attr("data-src") } }
                            ?.let { UniversalAdBlocker.resolveAbsoluteUrl(it, baseUrl) }
                    }
                    return UniversalAdBlocker.resolveAbsoluteUrl(raw, baseUrl)
                }
            }
        }
        val doc = Jsoup.parseBodyFragment(trimmed, baseUrl)
        return doc.selectFirst("iframe")?.let { it.attr("src").ifBlank { it.attr("data-src") } }
            ?.let { UniversalAdBlocker.resolveAbsoluteUrl(it, baseUrl) }
    }

    // =========================================================================
    //  YOUTUBE 10-GENRE ENGINE (LOCALIZED + GLOBAL MULTI-GENRE + PLAYBACK)
    // =========================================================================

    private fun isYouTubeHost(url: String): Boolean {
        val host = runCatching { URI(normalizeInputUrl(url)).host?.lowercase().orEmpty() }.getOrDefault("")
        return host == "youtu.be" || host == "youtube.com" || host.endsWith(".youtube.com")
    }

    private fun extractYouTubeVideoId(url: String): String? {
        val patterns = listOf(
            Regex("""(?:v=|/v/|/embed/|/shorts/|youtu\.be/)([A-Za-z0-9_-]{11})"""),
            Regex("""watch\?[^#]*v=([A-Za-z0-9_-]{11})""")
        )
        for (rx in patterns) {
            rx.find(url)?.groupValues?.getOrNull(1)?.let { return it }
        }
        return null
    }

    private fun currentRegionCode(): String =
        Locale.getDefault().country.uppercase(Locale.US).takeIf { it.length == 2 } ?: "US"

    private suspend fun inspectYouTubeSite(
        rawUrl: String,
        customHeaders: Map<String, String>
    ): UniversalScraperInspectResult {
        val originUrl = "https://www.youtube.com"
        val siteId = "uscraper_${sha1Short(originUrl)}"
        val categories = listOf(
            UniversalScraperCategory("Trending Now", "https://www.youtube.com/feed/trending"),
            UniversalScraperCategory("Music", "https://www.youtube.com/channel/UC-9-kyTW8ZkZNDHQJ6FgpwQ"),
            UniversalScraperCategory("Gaming", "https://www.youtube.com/gaming"),
            UniversalScraperCategory("Movies & Trailers", "https://www.youtube.com/feed/storefront"),
            UniversalScraperCategory("News & Live", "https://www.youtube.com/channel/UCYfdidRxbB8Qhf0Nx7ioOYw"),
            UniversalScraperCategory("Anime & Animation", "https://www.youtube.com/results?search_query=anime"),
            UniversalScraperCategory("Shorts & Viral", "https://www.youtube.com/shorts"),
            UniversalScraperCategory("Sports", "https://www.youtube.com/channel/UCEgdi0XIXXZ-qJOFPf4JSKw"),
            UniversalScraperCategory("Tech & Reviews", "https://www.youtube.com/results?search_query=tech+review"),
            UniversalScraperCategory("Comedy", "https://www.youtube.com/results?search_query=comedy")
        )
        val site = UniversalScraperSite(
            id = siteId,
            name = "YouTube",
            baseUrl = originUrl,
            searchUrlTemplate = "https://www.youtube.com/results?search_query={query}",
            iconUrl = "https://www.google.com/s2/favicons?sz=128&domain=youtube.com",
            engineType = "YouTube Innertube",
            language = "en",
            mediaTypeHint = MediaType.OTHER,
            enabled = true,
            adBlockEnabled = true,
            stripRedirects = true,
            useWpJsonFallback = false,
            customHeaders = customHeaders,
            categories = categories,
            createdAtEpochMs = System.currentTimeMillis(),
            lastTestedEpochMs = System.currentTimeMillis()
        )
        val rows = scrapeYouTubeCatalog(site, 1)
        val preview = rows.flatMap { it.items }.distinctBy { it.url }.take(36)
        return UniversalScraperInspectResult(
            site = site.copy(lastItemCount = preview.size),
            previewItems = preview,
            blockedAdsCount = 0,
            detectedFeatures = listOf(
                "YouTube Innertube 10-Genre Engine",
                "Loaded ${rows.size} genre rows (${preview.size}+ videos)",
                "Direct HLS/MP4 adaptive playback"
            )
        )
    }

    private data class YouTubeGenreSpec(
        val title: String,
        val browseId: String?,
        val params: String?,
        val fallbackQuery: String
    )

    private suspend fun scrapeYouTubeCatalog(site: UniversalScraperSite, page: Int): List<CatalogRow> {
        if (page > 1) return emptyList()
        val region = currentRegionCode()

        // 10 distinct rich YouTube genres — EVERY row has BOTH Innertube Browse AND resilient Search fallback
        // so YouTube ALWAYS populates 8–10 rich shelves (never just 1 genre!).
        val genres = listOf(
            YouTubeGenreSpec("Trending Now", "FEwhat_to_watch", null, "trending viral video today 2026"),
            YouTubeGenreSpec("Music", "UC-9-kyTW8ZkZNDHQJ6FgpwQ", null, "official music video hit songs 2026"),
            YouTubeGenreSpec("Gaming", "FEtrending", "4gIcGhpnYW1pbmdfY29ycHVzX21vc3RfcG9wdWxhcg%3D%3D", "gaming gameplay trailer 4k 2026"),
            YouTubeGenreSpec("Movies & Trailers", "FEtrending", "4gIKGgh0cmFpbGVycw%3D%3D", "official movie trailer 2026 4k"),
            YouTubeGenreSpec("News & Live", "UCYfdidRxbB8Qhf0Nx7ioOYw", null, "breaking news today live"),
            YouTubeGenreSpec("Anime & Animation", null, null, "official anime episode trailer 2026"),
            YouTubeGenreSpec("Shorts & Viral", null, null, "viral shorts funny trending 2026"),
            YouTubeGenreSpec("Sports", "UCEgdi0XIXXZ-qJOFPf4JSKw", null, "sports highlights cricket football 2026"),
            YouTubeGenreSpec("Tech & Reviews", null, null, "smartphone tech review 2026 4k"),
            YouTubeGenreSpec("Comedy & Entertainment", null, null, "standup comedy funny video 2026")
        )

        val sem = Semaphore(5)
        return coroutineScope {
            genres.map { spec ->
                async {
                    sem.withPermit {
                        withTimeoutOrNull(8_000L) {
                            var items = if (spec.browseId != null) {
                                fetchYouTubeBrowseFeed(site, spec.browseId, spec.params, spec.title, region)
                            } else {
                                emptyList()
                            }
                            if (items.size < 6) {
                                val searched = searchYouTube(site, spec.fallbackQuery, spec.title, region)
                                if (searched.size > items.size) items = searched
                            }
                            if (items.isNotEmpty()) {
                                CatalogRow(
                                    id = "${site.id}_yt_${sha1Short(spec.title)}",
                                    providerId = site.id,
                                    providerName = site.name,
                                    title = "${site.name} · ${spec.title}",
                                    items = items.take(28),
                                    hasNextPage = false
                                )
                            } else null
                        }
                    }
                }
            }.awaitAll().filterNotNull()
        }
    }

    private fun fetchYouTubeBrowseFeed(
        site: UniversalScraperSite,
        browseId: String,
        params: String?,
        genreName: String,
        region: String
    ): List<MediaSummary> {
        return runCatching {
            val paramsField = if (params != null) {
                val decodedParam = URLDecoder.decode(params, "UTF-8")
                ",\"params\":\"$decodedParam\""
            } else ""
            val payload = """{"context":{"client":{"clientName":"WEB","clientVersion":"2.20250301.00.00","hl":"en","gl":"$region"}},"browseId":"$browseId"$paramsField}"""
            val resp = postJson(
                url = "https://www.youtube.com/youtubei/v1/browse?prettyPrint=false",
                jsonBody = payload,
                customHeaders = site.customHeaders + mapOf("User-Agent" to DESKTOP_UA),
                referer = "https://www.youtube.com/",
                timeoutMs = 7_500L
            )
            if (resp.statusCode in 200..399 && resp.body.startsWith("{")) {
                parseYouTubeVideosFromJson(json.parseToJsonElement(resp.body), site.id, site.name, genreName)
            } else emptyList()
        }.getOrDefault(emptyList())
    }

    private fun searchYouTube(
        site: UniversalScraperSite,
        query: String,
        genreName: String = "YouTube",
        region: String = currentRegionCode()
    ): List<MediaSummary> {
        val apiItems = runCatching {
            val safeQ = query.replace("\\", "\\\\").replace("\"", "\\\"")
            val payload = """{"context":{"client":{"clientName":"WEB","clientVersion":"2.20250301.00.00","hl":"en","gl":"$region"}},"query":"$safeQ"}"""
            val resp = postJson(
                url = "https://www.youtube.com/youtubei/v1/search?prettyPrint=false",
                jsonBody = payload,
                customHeaders = site.customHeaders + mapOf("User-Agent" to DESKTOP_UA),
                referer = "https://www.youtube.com/",
                timeoutMs = 7_500L
            )
            if (resp.statusCode in 200..399 && resp.body.startsWith("{")) {
                parseYouTubeVideosFromJson(json.parseToJsonElement(resp.body), site.id, site.name, genreName)
            } else emptyList()
        }.getOrDefault(emptyList())

        if (apiItems.isNotEmpty()) return apiItems

        return runCatching {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val resp = fetchUrl(
                "https://www.youtube.com/results?search_query=$encoded",
                site.customHeaders,
                preferDesktopUa = true,
                timeoutMs = 7_500L
            )
            val dataJson = extractYtInitialDataJson(resp.body) ?: return emptyList()
            parseYouTubeVideosFromJson(json.parseToJsonElement(dataJson), site.id, site.name, genreName)
        }.getOrDefault(emptyList())
    }

    private fun extractYtInitialDataJson(html: String): String? {
        val markers = listOf("var ytInitialData = ", "window[\"ytInitialData\"] = ", "ytInitialData = ")
        for (marker in markers) {
            val idx = html.indexOf(marker)
            if (idx < 0) continue
            val start = idx + marker.length
            if (start >= html.length) continue
            if (html[start] == '\'') {
                val end = html.indexOf("';", start + 1)
                if (end > start) {
                    return UniversalAdBlocker.decodeJsEscapes(html.substring(start + 1, end))
                }
            } else if (html[start] == '{') {
                val extracted = extractBalancedJsonObject(html, start)
                if (extracted != null) return extracted
            }
        }
        return null
    }

    private fun parseYouTubeVideosFromJson(
        root: JsonElement,
        siteId: String,
        siteName: String,
        genre: String
    ): List<MediaSummary> {
        val results = mutableListOf<MediaSummary>()
        val seenIds = HashSet<String>()

        fun extractText(el: JsonElement?): String {
            if (el == null) return ""
            if (el is JsonPrimitive) return el.contentOrNull.orEmpty()
            if (el is JsonObject) {
                (el["simpleText"] as? JsonPrimitive)?.contentOrNull?.let { return it }
                (el["runs"] as? JsonArray)?.let { runs ->
                    return runs.mapNotNull { (it as? JsonObject)?.get("text")?.let { t -> (t as? JsonPrimitive)?.contentOrNull } }.joinToString("")
                }
            }
            return ""
        }

        fun walk(el: JsonElement) {
            if (results.size >= 36) return
            when (el) {
                is JsonObject -> {
                    val videoId = (el["videoId"] as? JsonPrimitive)?.contentOrNull
                    val titleText = extractText(el["title"]).ifBlank { extractText(el["headline"]) }
                    if (videoId != null && videoId.length == 11 && titleText.isNotBlank() && seenIds.add(videoId)) {
                        val thumb = (((el["thumbnail"] as? JsonObject)?.get("thumbnails") as? JsonArray)?.lastOrNull()
                            as? JsonObject)?.get("url")?.let { (it as? JsonPrimitive)?.contentOrNull }
                            ?.let { if (it.startsWith("//")) "https:$it" else it }
                            ?: "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"
                        val watchUrl = "https://www.youtube.com/watch?v=$videoId"
                        results.add(
                            MediaSummary(
                                id = "${siteId}_$videoId",
                                providerId = siteId,
                                providerName = siteName,
                                title = cleanText(titleText),
                                url = watchUrl,
                                type = MediaType.OTHER,
                                posterUrl = thumb,
                                backdropUrl = "https://i.ytimg.com/vi/$videoId/maxresdefault.jpg",
                                qualityLabel = "HD",
                                genres = listOf(genre)
                            )
                        )
                    }
                    el.values.forEach { walk(it) }
                }
                is JsonArray -> el.forEach { walk(it) }
                else -> Unit
            }
        }

        walk(root)
        return results
    }

    private fun loadYouTubeDetails(site: UniversalScraperSite, url: String): MediaDetails {
        val videoId = extractYouTubeVideoId(url)
            ?: return MediaDetails(
                id = "${site.id}_${sha1Short(url)}",
                providerId = site.id,
                providerName = site.name,
                title = "YouTube Video",
                url = url,
                type = MediaType.OTHER,
                playDataUrl = url
            )

        val watchUrl = "https://www.youtube.com/watch?v=$videoId"
        var title = "YouTube Video"
        var plot: String? = null
        var author: String? = null
        var durationMin: Int? = null
        var poster = "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"
        val backdrop = "https://i.ytimg.com/vi/$videoId/maxresdefault.jpg"

        runCatching {
            val payload = """{"context":{"client":{"clientName":"ANDROID_VR","clientVersion":"1.60.19","androidSdkVersion":32,"hl":"en","gl":"US"}},"videoId":"$videoId"}"""
            val resp = postJson("https://www.youtube.com/youtubei/v1/player?prettyPrint=false", payload, timeoutMs = 8_000L)
            val vd = (json.parseToJsonElement(resp.body) as? JsonObject)?.get("videoDetails") as? JsonObject
            if (vd != null) {
                (vd["title"] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }?.let { title = it }
                (vd["shortDescription"] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }?.let { plot = it.take(600) }
                (vd["author"] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }?.let { author = it }
                (vd["lengthSeconds"] as? JsonPrimitive)?.contentOrNull?.toIntOrNull()?.let { durationMin = (it / 60).coerceAtLeast(1) }
                (((vd["thumbnail"] as? JsonObject)?.get("thumbnails") as? JsonArray)?.lastOrNull() as? JsonObject)
                    ?.get("url")?.let { (it as? JsonPrimitive)?.contentOrNull }?.let { poster = it }
            }
        }

        return MediaDetails(
            id = "${site.id}_$videoId",
            providerId = site.id,
            providerName = site.name,
            title = title,
            url = watchUrl,
            type = MediaType.OTHER,
            plot = plot,
            posterUrl = poster,
            backdropUrl = backdrop,
            director = author,
            durationMinutes = durationMin,
            tags = listOfNotNull("YouTube", author),
            playDataUrl = watchUrl
        )
    }

    private fun resolveYouTubeStreams(site: UniversalScraperSite, url: String): ResolvedLinks {
        val videoId = extractYouTubeVideoId(url) ?: return ResolvedLinks()
        val streams = mutableListOf<StreamSource>()
        val subtitles = mutableListOf<SubtitleTrack>()
        val seen = HashSet<String>()

        data class ClientProfile(val name: String, val body: String, val ua: String)
        val clients = listOf(
            ClientProfile(
                name = "YouTube VR",
                body = """{"context":{"client":{"clientName":"ANDROID_VR","clientVersion":"1.60.19","deviceMake":"Oculus","deviceModel":"Quest 3","androidSdkVersion":32,"osName":"Android","osVersion":"12L","hl":"en","gl":"US"}},"videoId":"$videoId","contentCheckOk":true,"racyCheckOk":true}""",
                ua = "com.google.android.apps.youtube.vr.oculus/1.60.19 (Linux; U; Android 12L; eureka-user Build/SQ3A.220605.009.A1) gzip"
            ),
            ClientProfile(
                name = "YouTube iOS",
                body = """{"context":{"client":{"clientName":"IOS","clientVersion":"20.10.4","deviceMake":"Apple","deviceModel":"iPhone16,2","osName":"iOS","osVersion":"18.3.2.22D82","hl":"en","gl":"US"}},"videoId":"$videoId","contentCheckOk":true,"racyCheckOk":true}""",
                ua = "com.google.ios.youtube/20.10.4 (iPhone16,2; U; CPU iOS 18_3_2 like Mac OS X;)"
            ),
            ClientProfile(
                name = "YouTube Android",
                body = """{"context":{"client":{"clientName":"ANDROID","clientVersion":"20.10.38","androidSdkVersion":34,"hl":"en","gl":"US"}},"videoId":"$videoId","contentCheckOk":true,"racyCheckOk":true}""",
                ua = "com.google.android.youtube/20.10.38 (Linux; U; Android 14) gzip"
            )
        )

        for (profile in clients) {
            runCatching {
                val resp = postJson(
                    url = "https://www.youtube.com/youtubei/v1/player?prettyPrint=false",
                    jsonBody = profile.body,
                    customHeaders = mapOf("User-Agent" to profile.ua),
                    timeoutMs = 7_500L
                )
                if (resp.statusCode !in 200..399) return@runCatching
                val root = json.parseToJsonElement(resp.body) as? JsonObject ?: return@runCatching
                val sd = root["streamingData"] as? JsonObject ?: return@runCatching

                (sd["hlsManifestUrl"] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }?.let { hls ->
                    if (seen.add(hls)) {
                        streams.add(
                            StreamSource(
                                id = sha1Short(hls),
                                providerId = site.id,
                                providerName = site.name,
                                extractorName = "${profile.name} HLS",
                                url = hls,
                                qualityLabel = "Auto (HLS)",
                                qualityScore = 390,
                                format = StreamFormat.HLS,
                                headers = mapOf("User-Agent" to profile.ua)
                            )
                        )
                    }
                }

                (sd["formats"] as? JsonArray)?.forEach { fEl ->
                    val fo = fEl as? JsonObject ?: return@forEach
                    val streamUrl = (fo["url"] as? JsonPrimitive)?.contentOrNull ?: return@forEach
                    val mime = (fo["mimeType"] as? JsonPrimitive)?.contentOrNull.orEmpty()
                    if (!mime.startsWith("video/", ignoreCase = true)) return@forEach
                    val qLabel = (fo["qualityLabel"] as? JsonPrimitive)?.contentOrNull
                        ?: (fo["height"] as? JsonPrimitive)?.intOrNull?.let { "${it}p" }
                        ?: "HD"
                    if (seen.add(streamUrl)) {
                        streams.add(
                            StreamSource(
                                id = sha1Short(streamUrl),
                                providerId = site.id,
                                providerName = site.name,
                                extractorName = profile.name,
                                url = streamUrl,
                                qualityLabel = qLabel,
                                qualityScore = scoreStream(streamUrl, qLabel, StreamFormat.MP4),
                                format = StreamFormat.MP4,
                                headers = mapOf("User-Agent" to profile.ua)
                            )
                        )
                    }
                }

                (((root["captions"] as? JsonObject)
                    ?.get("playerCaptionsTracklistRenderer") as? JsonObject)
                    ?.get("captionTracks") as? JsonArray)
                    ?.forEach { cEl ->
                        val co = cEl as? JsonObject ?: return@forEach
                        val base = (co["baseUrl"] as? JsonPrimitive)?.contentOrNull ?: return@forEach
                        val lang = (co["languageCode"] as? JsonPrimitive)?.contentOrNull ?: "en"
                        val vttUrl = if (base.contains("fmt=")) base else "$base&fmt=vtt"
                        subtitles.add(SubtitleTrack(url = vttUrl, language = lang, label = lang.uppercase()))
                    }
            }
            if (streams.isNotEmpty()) break
        }

        return ResolvedLinks(
            streams = streams.sortedByDescending { it.qualityScore },
            subtitles = subtitles.distinctBy { it.url }
        )
    }

    // =========================================================================
    //  DIAGNOSTIC TEST
    // =========================================================================

    suspend fun runDiagnosticTest(site: UniversalScraperSite): UniversalScraperTestResult {
        val start = System.currentTimeMillis()
        val notes = mutableListOf<String>()
        return runCatching {
            val rows = scrapeCatalog(site, 1)
            val allItems = rows.flatMap { it.items }.distinctBy { it.url }
            notes.add("Catalog extracted ${allItems.size} item(s) across ${rows.size} row(s).")

            val first = allItems.firstOrNull()
            var searchCount = 0
            var detailsOk = false
            var streamsCount = 0
            var sampleStreamUrl: String? = null

            if (first != null) {
                val query = first.title.split(" ").filter { it.length > 2 }.take(2).joinToString(" ")
                    .ifBlank { first.title.take(12) }
                val searchRes = search(site, query, 1)
                searchCount = searchRes.size
                notes.add("Search for \"$query\" matched $searchCount item(s).")

                val details = loadDetails(site, first.url)
                detailsOk = details.title.isNotBlank()
                if (details.episodes.isNotEmpty()) {
                    notes.add("Details loaded ${details.episodes.size} episode(s) across ${details.seasons.size.coerceAtLeast(1)} season(s).")
                }
                val playTarget = details.episodes.firstOrNull()?.dataUrl ?: details.playDataUrl ?: first.url

                val links = resolveCleanLinks(site, playTarget, 20_000L)
                streamsCount = links.streams.size
                sampleStreamUrl = links.streams.firstOrNull()?.url
                notes.add("Clean stream extractor found $streamsCount stream(s).")
            }

            UniversalScraperTestResult(
                ok = allItems.isNotEmpty(),
                catalogCount = allItems.size,
                searchCount = searchCount,
                detailsOk = detailsOk,
                streamsCount = streamsCount,
                blockedAdsCount = 0,
                sampleTitle = first?.title,
                sampleStreamUrl = sampleStreamUrl,
                durationMs = System.currentTimeMillis() - start,
                notes = notes
            )
        }.getOrElse { err ->
            if (err is CancellationException) throw err
            UniversalScraperTestResult(
                ok = false,
                durationMs = System.currentTimeMillis() - start,
                notes = listOf(err.message ?: "Diagnostic test failed")
            )
        }
    }

    // =========================================================================
    //  CARD / STRUCTURED DATA / POSTER / SCRIPT EXTRACTION PIPELINE
    // =========================================================================

    private fun extractBestPatternAndItems(
        doc: Document,
        rawHtml: String,
        baseUrl: String,
        originUrl: String,
        siteId: String,
        siteName: String,
        mediaHint: MediaType,
        isWordPress: Boolean,
        customHeaders: Map<String, String>,
        page: Int = 1
    ): Triple<List<MediaSummary>, PatternPreset?, String> {
        var bestPattern: PatternPreset? = null
        var bestItems = emptyList<MediaSummary>()
        var method = "Universal Heuristic"

        for (pat in knownPatterns) {
            val found = extractCards(
                doc = doc,
                baseUrl = baseUrl,
                siteId = siteId,
                siteName = siteName,
                mediaHint = mediaHint,
                stripRedirects = true,
                selectors = UniversalScraperSelectors(
                    cardSelector = pat.cardSelector,
                    titleSelector = pat.titleSelector,
                    linkSelector = pat.linkSelector,
                    posterSelector = pat.posterSelector,
                    yearSelector = pat.yearSelector,
                    qualitySelector = pat.qualitySelector
                ),
                customHeaders = customHeaders
            )
            if (found.size > bestItems.size) {
                bestItems = found
                bestPattern = pat
                method = "Template: ${pat.name}"
            }
        }

        if (bestItems.size < 4) {
            val structured = extractStructuredDataItems(doc, rawHtml, baseUrl, siteId, siteName, mediaHint, customHeaders)
            if (structured.size > bestItems.size) {
                bestItems = structured
                method = "Structured JSON-LD / Hydration"
            }
        }

        if (bestItems.size < 4 && isWordPress) {
            val wpItems = tryWordPressJson(originUrl, siteId, siteName, mediaHint, page, null, customHeaders)
            if (wpItems.size > bestItems.size) {
                bestItems = wpItems
                method = "WP-JSON REST Catalog"
            }
        }

        if (bestItems.size < 4) {
            val clustered = extractStructuralClusterCards(doc, baseUrl, siteId, siteName, mediaHint, true, customHeaders)
            if (clustered.size > bestItems.size) {
                bestItems = clustered
                method = "Structural DOM Cluster Blueprint"
            }
        }

        if (bestItems.size < 4) {
            val fallback = extractFallbackAnchorCards(doc, baseUrl, siteId, siteName, mediaHint, true, customHeaders)
            if (fallback.size > bestItems.size) {
                bestItems = fallback
                method = "Semantic Poster-Link Heuristic"
            }
        }

        return Triple(bestItems, bestPattern, method)
    }

    private fun extractAnyCatalogItems(
        doc: Document,
        rawHtml: String,
        baseUrl: String,
        siteId: String,
        siteName: String,
        mediaHint: MediaType,
        stripRedirects: Boolean,
        customHeaders: Map<String, String>
    ): Pair<List<MediaSummary>, String> {
        var best = emptyList<MediaSummary>()
        var label = "Universal Heuristic"

        for (pat in knownPatterns) {
            val c = extractCards(
                doc, baseUrl, siteId, siteName, mediaHint, stripRedirects,
                UniversalScraperSelectors(
                    cardSelector = pat.cardSelector,
                    titleSelector = pat.titleSelector,
                    linkSelector = pat.linkSelector,
                    posterSelector = pat.posterSelector,
                    yearSelector = pat.yearSelector,
                    qualitySelector = pat.qualitySelector
                ),
                customHeaders
            )
            if (c.size > best.size) {
                best = c
                label = pat.name
            }
        }
        if (best.size < 4) {
            val sd = extractStructuredDataItems(doc, rawHtml, baseUrl, siteId, siteName, mediaHint, customHeaders)
            if (sd.size > best.size) {
                best = sd
                label = "Structured Data"
            }
        }
        if (best.size < 4) {
            val clustered = extractStructuralClusterCards(doc, baseUrl, siteId, siteName, mediaHint, stripRedirects, customHeaders)
            if (clustered.size > best.size) {
                best = clustered
                label = "Structural DOM Cluster"
            }
        }
        if (best.size < 4) {
            val fb = extractFallbackAnchorCards(doc, baseUrl, siteId, siteName, mediaHint, stripRedirects, customHeaders)
            if (fb.size > best.size) {
                best = fb
                label = "Semantic Heuristic"
            }
        }
        return best to label
    }

    private fun extractStructuredDataItems(
        doc: Document,
        rawHtml: String,
        baseUrl: String,
        siteId: String,
        siteName: String,
        mediaHint: MediaType,
        customHeaders: Map<String, String>
    ): List<MediaSummary> {
        val items = mutableListOf<MediaSummary>()
        val seen = HashSet<String>()

        fun addCandidate(title: String?, rawUrl: String?, rawPoster: String?) {
            val cleanTitle = cleanText(title)
            val resolvedUrl = rawUrl?.let { UniversalAdBlocker.resolveAbsoluteUrl(it, baseUrl) } ?: return
            if (cleanTitle.length !in 2..160 || isLikelyNavOrNoise(resolvedUrl, cleanTitle, baseUrl)) return
            if (!seen.add(resolvedUrl)) return
            val poster = rawPoster?.let { UniversalAdBlocker.normalizePosterUrl(it, baseUrl) }
            items.add(
                MediaSummary(
                    id = "${siteId}_${sha1Short(resolvedUrl)}",
                    providerId = siteId,
                    providerName = siteName,
                    title = cleanTitle,
                    url = resolvedUrl,
                    type = inferMediaType(cleanTitle, mediaHint),
                    posterUrl = poster,
                    posterHeaders = buildPosterHeaders(poster, baseUrl, customHeaders),
                    year = inferYear(cleanTitle),
                    qualityLabel = inferQuality(cleanTitle)
                )
            )
        }

        fun walkJson(el: JsonElement) {
            if (items.size >= 60) return
            when (el) {
                is JsonObject -> {
                    val title = (el["title"] as? JsonPrimitive)?.contentOrNull
                        ?: (el["name"] as? JsonPrimitive)?.contentOrNull
                    val link = (el["url"] as? JsonPrimitive)?.contentOrNull
                        ?: (el["href"] as? JsonPrimitive)?.contentOrNull
                        ?: (el["link"] as? JsonPrimitive)?.contentOrNull
                    val poster = jsonPosterOf(el)
                    if (!title.isNullOrBlank() && !link.isNullOrBlank() && !poster.isNullOrBlank()) {
                        addCandidate(title, link, poster)
                    }
                    el.values.forEach { walkJson(it) }
                }
                is JsonArray -> el.forEach { walkJson(it) }
                else -> Unit
            }
        }

        doc.select(
            "script[type='application/ld+json'], script#initial-data, " +
                "script#__NEXT_DATA__, script#__NUXT_DATA__, script[type='application/json']"
        ).forEach { script ->
            val data = script.data().trim()
            if (data.startsWith("{") || data.startsWith("[")) {
                runCatching { walkJson(json.parseToJsonElement(data)) }
            }
        }

        return items
    }

    /** Poster URL out of a hydration/API JSON object. Handles plain strings,
     *  arrays and SPA poster objects `{medium, large}` (Comix etc.). */
    private fun jsonPosterOf(el: JsonObject): String? {
        val imgEl = el["image"] ?: el["poster"] ?: el["poster_path"] ?: el["thumbnailUrl"]
            ?: el["thumbnail"] ?: el["cover"] ?: return null
        fun pick(v: JsonElement?): String? = when (v) {
            is JsonPrimitive -> v.contentOrNull?.let { p ->
                if (p.startsWith("/") && p.endsWith(".jpg") && p.length < 40) {
                    "https://image.tmdb.org/t/p/w500$p"
                } else p
            }?.takeIf { it.isNotBlank() }
            is JsonObject -> listOf("medium", "large", "url", "src", "path", "original", "default", "small")
                .firstNotNullOfOrNull { k -> (v[k] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() } }
            is JsonArray -> v.firstNotNullOfOrNull { pick(it) }
            else -> null
        }
        return pick(imgEl)
    }

    /** Pulls the page's own poster from hydration JSON (`script#initial-data`,
     *  JSON-LD, Next/Nuxt data) when the server HTML has no og:image/<img>. */
    private fun posterFromJsonScripts(
        doc: Document,
        baseUrl: String,
        pageUrl: String,
    ): String? {
        val targetPath = runCatching { URI(pageUrl).path.orEmpty().trimEnd('/') }.getOrDefault("")
        var matched: String? = null
        var firstPoster: String? = null
        fun walk(el: JsonElement, depth: Int) {
            if (depth > 9) return
            when (el) {
                is JsonObject -> {
                    val rawPoster = jsonPosterOf(el)
                    if (!rawPoster.isNullOrBlank()) {
                        val normalized = UniversalAdBlocker.normalizePosterUrl(rawPoster, baseUrl)
                        if (!normalized.isNullOrBlank()) {
                            if (firstPoster.isNullOrBlank()) firstPoster = normalized
                            if (matched.isNullOrBlank() && targetPath.isNotBlank()) {
                                val rawUrl = (el["url"] as? JsonPrimitive)?.contentOrNull.orEmpty()
                                val path = runCatching { URI(rawUrl).path }.getOrNull()?.trimEnd('/').orEmpty()
                                if (path.isNotBlank() && (targetPath.endsWith(path) || path.endsWith(targetPath))) {
                                    matched = normalized
                                }
                            }
                        }
                    }
                    el.values.forEach { walk(it, depth + 1) }
                }
                is JsonArray -> el.forEach { walk(it, depth + 1) }
                else -> Unit
            }
        }
        doc.select(
            "script#initial-data, script[type='application/ld+json'], " +
                "script#__NEXT_DATA__, script#__NUXT_DATA__, script[type='application/json']"
        ).forEach { script ->
            val data = script.data().trim()
            if (data.startsWith("{") || data.startsWith("[")) {
                runCatching { walk(json.parseToJsonElement(data), 0) }
            }
        }
        return matched ?: firstPoster
    }

    private fun scanTextForDirectMediaUrls(
        rawText: String,
        providerId: String,
        providerName: String,
        extractorName: String,
        referer: String,
        userAgent: String
    ): ResolvedLinks {
        val streams = mutableListOf<StreamSource>()
        val subtitles = mutableListOf<SubtitleTrack>()
        val seen = HashSet<String>()

        val chunks = buildList {
            add(rawText)
            if (rawText.contains("\\x") || rawText.contains("\\u") || rawText.contains("fromCharCode")) {
                add(UniversalAdBlocker.decodeJsEscapes(rawText))
            }
            addAll(UniversalAdBlocker.unpackPackerJs(rawText))
            addAll(UniversalAdBlocker.extractBase64DecodedStrings(rawText))
        }

        val mediaRegex = Regex(
            """https?://[^\s"'<>\\`]+?(?:\.(?:m3u8|mp4|mkv|webm|mpd)|/master\.txt|/playlist\.txt|/index-v1-a1\.txt)(?:\?[^\s"'<>\\`]*)?""",
            RegexOption.IGNORE_CASE
        )
        val fileJsonRegex = Regex(
            """["']?(?:file|src|source|hls|hls2|hls3|hls4|videoSource|securedLink|streamUrl|stream_url|m3u8|mp4|url)["']?\s*[:=]\s*["'](https?://[^"']+)["']""",
            RegexOption.IGNORE_CASE
        )
        val subRegex = Regex(
            """https?://[^\s"'<>\\`]+?\.(?:vtt|srt|ass)(?:\?[^\s"'<>\\`]*)?""",
            RegexOption.IGNORE_CASE
        )

        val headers = LinkedHashMap<String, String>().apply {
            put("User-Agent", userAgent)
            if (referer.isNotBlank()) {
                put("Referer", referer)
                runCatching { put("Origin", originOf(referer)) }
            }
        }

        fun recordStream(url: String) {
            val clean = url.trim().replace("\\/", "/").replace("&amp;", "&")
            if (UniversalAdBlocker.isAdOrTrackerUrl(clean) || !seen.add(clean)) return
            val format = if (clean.contains(".txt", true) && (clean.contains("master", true) || clean.contains("index", true) || clean.contains("hls", true))) {
                StreamFormat.HLS
            } else {
                classifyFormat(clean)
            }
            val q = inferQuality(clean) ?: "Auto"
            streams.add(
                StreamSource(
                    id = sha1Short(clean),
                    providerId = providerId,
                    providerName = providerName,
                    extractorName = extractorName,
                    url = clean,
                    qualityLabel = q,
                    qualityScore = scoreStream(clean, q, format),
                    format = format,
                    headers = headers,
                    referer = referer
                )
            )
        }

        for (raw in chunks) {
            val chunk = raw.replace("\\/", "/")
            mediaRegex.findAll(chunk).forEach { m -> recordStream(m.value) }
            fileJsonRegex.findAll(chunk).forEach { m ->
                val url = m.groupValues[1]
                if (isDirectMediaUrl(url) ||
                    url.contains("m3u8", ignoreCase = true) ||
                    url.contains("/hls/", ignoreCase = true) ||
                    url.contains("/master", ignoreCase = true) ||
                    url.contains("mime=video", ignoreCase = true)
                ) {
                    recordStream(url)
                }
            }
            subRegex.findAll(chunk).forEach { m ->
                val url = m.value
                if (!UniversalAdBlocker.isAdOrTrackerUrl(url) && seen.add(url)) {
                    subtitles.add(SubtitleTrack(url = url, language = "en", label = "Subtitle", headers = headers))
                }
            }
        }
        return ResolvedLinks(streams = streams, subtitles = subtitles)
    }

    private fun extractCards(
        doc: Document,
        baseUrl: String,
        siteId: String,
        siteName: String,
        mediaHint: MediaType,
        stripRedirects: Boolean,
        selectors: UniversalScraperSelectors,
        customHeaders: Map<String, String>
    ): List<MediaSummary> {
        val cardSel = selectors.cardSelector.trim()
        if (cardSel.isEmpty()) return emptyList()

        val items = mutableListOf<MediaSummary>()
        val seen = HashSet<String>()

        doc.select(cardSel).forEach { card ->
            if (card.closest("header, nav, footer, .menu, .navbar") != null) return@forEach

            val rawHref = selectors.linkSelector.takeIf { it.isNotBlank() }
                ?.let { card.selectFirst(it)?.attr("href") }
                ?.takeIf { it.isNotBlank() }
                ?: card.selectFirst("a.lnk-blk[href]")?.attr("href")?.takeIf { it.isNotBlank() }
                ?: card.selectFirst("a[href]")?.attr("href")?.takeIf { it.isNotBlank() }
                ?: card.takeIf { it.tagName() == "a" }?.attr("href")?.takeIf { it.isNotBlank() }
                ?: return@forEach

            val resolved = if (stripRedirects) {
                UniversalAdBlocker.unwrapRedirectUrl(rawHref, baseUrl).url
            } else {
                UniversalAdBlocker.resolveAbsoluteUrl(rawHref, baseUrl) ?: return@forEach
            }
            if (!seen.add(resolved)) return@forEach

            val title = selectors.titleSelector.takeIf { it.isNotBlank() }
                ?.let { cleanText(card.selectFirst(it)?.text()) }
                ?.takeIf { it.isNotBlank() }
                ?: cleanText(card.selectFirst("a[title]")?.attr("title")).takeIf { it.isNotBlank() }
                ?: cleanText(card.selectFirst("img")?.attr("alt")).takeIf { it.isNotBlank() }
                ?: cleanText(card.selectFirst("h1,h2,h3,h4")?.text()).takeIf { it.isNotBlank() }
                ?: cleanText(card.selectFirst("a[href]")?.text())

            if (isLikelyNavOrNoise(resolved, title, baseUrl)) return@forEach

            // Bulletproof multi-pass poster lookup inside card (handles lazy-load, <picture>, Next.js, CSS bg, parent)
            val posterUrl = findBestPosterInContainer(card, selectors.posterSelector, baseUrl)

            val cardText = cleanText(card.text())
            val yearText = selectors.yearSelector.takeIf { it.isNotBlank() }?.let { cleanText(card.select(it).text()) }.orEmpty()
            val qualityText = selectors.qualitySelector.takeIf { it.isNotBlank() }?.let { cleanText(card.select(it).text()) }.orEmpty()

            items.add(
                MediaSummary(
                    id = "${siteId}_${sha1Short(resolved)}",
                    providerId = siteId,
                    providerName = siteName,
                    title = title,
                    url = resolved,
                    type = inferMediaType("$title $cardText", mediaHint),
                    posterUrl = posterUrl,
                    posterHeaders = buildPosterHeaders(posterUrl, baseUrl, customHeaders),
                    year = inferYear("$yearText $title $cardText"),
                    qualityLabel = inferQuality("$qualityText $title $cardText")
                )
            )
        }
        return items
    }

    /**
     * Structure-Aware DOM Card Clustering:
     * When a site uses an unknown CMS/custom CSS layout, clusters repeating sibling containers
     * (>= 3 items sharing tag + primary class signature with a link + poster/title) outside
     * header/nav/footer and synthesizes clean catalog entries.
     */
    private fun extractStructuralClusterCards(
        doc: Document,
        baseUrl: String,
        siteId: String,
        siteName: String,
        mediaHint: MediaType,
        stripRedirects: Boolean,
        customHeaders: Map<String, String>
    ): List<MediaSummary> {
        val groups = LinkedHashMap<String, MutableList<Element>>()
        doc.select("main, #main, #content, .content, .site-content, body").firstOrNull()
            ?.select("article, li, div.card, div[class*='post'], div[class*='item'], div[class*='movie'], div[class*='anime'], div[class*='video'], section > div > div")
            ?.forEach { el ->
                if (el.closest("header, nav, footer, .menu, .navbar, #sidebar, aside") != null) return@forEach
                val anchor = el.selectFirst("a[href]") ?: return@forEach
                val href = anchor.attr("href").trim()
                if (href.isBlank() || href.startsWith("#") || href.startsWith("javascript:", true)) return@forEach
                val hasVisual = el.selectFirst("img, picture, [style*='url('], [data-bg]") != null
                if (!hasVisual) return@forEach
                val parentSig = el.parent()?.let { p -> "${p.tagName()}#${p.id()}.${p.className().split(' ').firstOrNull().orEmpty()}" }.orEmpty()
                val selfSig = "${el.tagName()}.${el.className().split(' ').firstOrNull().orEmpty()}"
                val key = "$parentSig->$selfSig"
                groups.getOrPut(key) { mutableListOf() }.add(el)
            }

        val bestCluster = groups.values
            .filter { it.size >= 3 }
            .maxByOrNull { it.size }
            ?: return emptyList()

        val out = mutableListOf<MediaSummary>()
        val seen = HashSet<String>()
        for (card in bestCluster) {
            val anchor = card.selectFirst("a[href]") ?: continue
            val rawHref = anchor.attr("href")
            val resolved = if (stripRedirects) {
                UniversalAdBlocker.unwrapRedirectUrl(rawHref, baseUrl).url
            } else {
                UniversalAdBlocker.resolveAbsoluteUrl(rawHref, baseUrl) ?: continue
            }
            if (!seen.add(resolved)) continue

            val title = cleanText(card.selectFirst("h1, h2, h3, h4, .title, .entry-title, [class*='title']")?.text())
                .ifBlank { cleanText(anchor.attr("title")) }
                .ifBlank { cleanText(card.selectFirst("img")?.attr("alt")) }
                .ifBlank { cleanText(anchor.text()) }
            if (isLikelyNavOrNoise(resolved, title, baseUrl)) continue

            val poster = findBestPosterInContainer(card, "", baseUrl)
            val txt = cleanText(card.text())
            out.add(
                MediaSummary(
                    id = "${siteId}_${sha1Short(resolved)}",
                    providerId = siteId,
                    providerName = siteName,
                    title = title,
                    url = resolved,
                    type = inferMediaType("$title $txt", mediaHint),
                    posterUrl = poster,
                    posterHeaders = buildPosterHeaders(poster, baseUrl, customHeaders),
                    year = inferYear("$title $txt"),
                    qualityLabel = inferQuality("$title $txt")
                )
            )
        }
        return out
    }

    private fun extractFallbackAnchorCards(
        doc: Document,
        baseUrl: String,
        siteId: String,
        siteName: String,
        mediaHint: MediaType,
        stripRedirects: Boolean,
        customHeaders: Map<String, String>
    ): List<MediaSummary> {
        val items = mutableListOf<MediaSummary>()
        val seen = HashSet<String>()

        fun processAnchorAndContainer(a: Element, container: Element) {
            val rawHref = a.attr("href").takeIf { it.isNotBlank() } ?: return
            val resolved = if (stripRedirects) {
                UniversalAdBlocker.unwrapRedirectUrl(rawHref, baseUrl).url
            } else {
                UniversalAdBlocker.resolveAbsoluteUrl(rawHref, baseUrl) ?: return
            }
            if (!seen.add(resolved)) return

            val posterUrl = findBestPosterInContainer(container, "", baseUrl) ?: return

            val title = cleanText(container.selectFirst("h1,h2,h3,h4,.entry-title,.title,.tt,.film-name")?.text())
                .ifBlank { cleanText(a.attr("title")) }
                .ifBlank { cleanText(container.selectFirst("img")?.attr("alt")) }
                .ifBlank { cleanText(a.text()) }

            if (isLikelyNavOrNoise(resolved, title, baseUrl)) return

            items.add(
                MediaSummary(
                    id = "${siteId}_${sha1Short(resolved)}",
                    providerId = siteId,
                    providerName = siteName,
                    title = title,
                    url = resolved,
                    type = inferMediaType(title, mediaHint),
                    posterUrl = posterUrl,
                    posterHeaders = buildPosterHeaders(posterUrl, baseUrl, customHeaders),
                    year = inferYear(title),
                    qualityLabel = inferQuality(title)
                )
            )
        }

        doc.select("main a[href], #content a[href], .content a[href], body a[href]").forEach { a ->
            if (a.closest("header, nav, footer, .menu, .navbar, .sidebar") != null) return@forEach
            if (a.selectFirst("img") != null) {
                processAnchorAndContainer(a, a)
            }
        }

        if (items.size < 6) {
            doc.select("article, li, [class*='card'], [class*='item'], [class*='post']").forEach { box ->
                if (box.closest("header, nav, footer, .menu, .navbar, .sidebar") != null) return@forEach
                val a = box.selectFirst("a.lnk-blk[href], a[href]") ?: return@forEach
                if (findBestPosterInContainer(box, "", baseUrl) != null) {
                    processAnchorAndContainer(a, box)
                }
            }
        }

        return items.take(60)
    }

    private fun tryWordPressJson(
        originUrl: String,
        siteId: String,
        siteName: String,
        mediaHint: MediaType,
        page: Int,
        searchQuery: String?,
        customHeaders: Map<String, String>
    ): List<MediaSummary> {
        val endpoints = listOf("posts", "movies", "tvshows", "anime", "series")
        for (ep in endpoints) {
            val found = runCatching {
                val sb = StringBuilder("${originUrl.trimEnd('/')}/wp-json/wp/v2/$ep?_embed=1&per_page=24&page=$page")
                if (!searchQuery.isNullOrBlank()) {
                    sb.append("&search=").append(URLEncoder.encode(searchQuery, "UTF-8"))
                }
                val res = fetchUrl(sb.toString(), customHeaders, timeoutMs = 7_500L)
                if (res.statusCode != 200 || !res.contentType.contains("json", ignoreCase = true)) {
                    return@runCatching emptyList()
                }
                val arr = json.parseToJsonElement(res.body) as? JsonArray ?: return@runCatching emptyList()
                arr.mapNotNull { el ->
                    val obj = el as? JsonObject ?: return@mapNotNull null
                    val link = (obj["link"] as? JsonPrimitive)?.contentOrNull ?: return@mapNotNull null
                    val rawTitleHtml = (obj["title"] as? JsonObject)?.get("rendered")?.let { (it as? JsonPrimitive)?.contentOrNull } ?: return@mapNotNull null
                    val title = cleanText(Jsoup.parse(rawTitleHtml).text())
                    if (title.isBlank()) return@mapNotNull null
                    val poster = (((obj["_embedded"] as? JsonObject)
                        ?.get("wp:featuredmedia") as? JsonArray)
                        ?.firstOrNull() as? JsonObject)
                        ?.get("source_url")?.let { (it as? JsonPrimitive)?.contentOrNull }
                        ?.let { UniversalAdBlocker.normalizePosterUrl(it, originUrl) }
                    MediaSummary(
                        id = "${siteId}_${sha1Short(link)}",
                        providerId = siteId,
                        providerName = siteName,
                        title = title,
                        url = link,
                        type = inferMediaType(title, mediaHint),
                        posterUrl = poster,
                        posterHeaders = buildPosterHeaders(poster, originUrl, customHeaders),
                        year = inferYear(title),
                        qualityLabel = inferQuality(title)
                    )
                }
            }.getOrDefault(emptyList())
            if (found.isNotEmpty()) return found
        }
        return emptyList()
    }

    // =========================================================================
    //  BULLETPROOF POSTER RESOLUTION & SMART IMAGE HEADERS
    // =========================================================================

    private fun findBestPosterInContainer(
        container: Element,
        posterSelector: String,
        baseUrl: String
    ): String? {
        if (posterSelector.isNotBlank()) {
            runCatching {
                container.select(posterSelector).forEach { el ->
                    resolveImageUrl(el, baseUrl)?.let { return it }
                }
            }
        }
        // Scan all <img> elements in container (preferring first real non-SVG non-placeholder image)
        container.select("img").forEach { img ->
            resolveImageUrl(img, baseUrl)?.let { return it }
        }
        // Scan <picture><source>
        container.select("picture source[srcset], picture source[data-srcset]").forEach { src ->
            val best = extractBestSrcsetUrl(src.attr("data-srcset").ifBlank { src.attr("srcset") })
            if (!best.isNullOrBlank()) {
                UniversalAdBlocker.normalizePosterUrl(best, baseUrl)?.let { return it }
            }
        }
        // Scan <noscript><img> fallbacks (common on WordPress lazy-load plugins)
        container.select("noscript").forEach { ns ->
            val nsDoc = Jsoup.parseBodyFragment(ns.html(), baseUrl)
            nsDoc.select("img").forEach { img ->
                resolveImageUrl(img, baseUrl)?.let { return it }
            }
        }
        // Scan CSS background-image / data-bg / data-poster / data-image
        resolveBackgroundImageUrl(container, baseUrl)?.let { return it }

        // If container itself is an <a> with no nested img, inspect its immediate parent box
        if (container.tagName().equals("a", ignoreCase = true)) {
            val parent = container.parent()
            if (parent != null && parent.select("a[href]").size <= 3) {
                parent.selectFirst("img")?.let { resolveImageUrl(it, baseUrl) }?.let { return it }
                resolveBackgroundImageUrl(parent, baseUrl)?.let { return it }
            }
        }
        return null
    }

    private fun resolveImageUrl(el: Element, baseUrl: String): String? {
        if (!el.tagName().equals("img", ignoreCase = true) && !el.tagName().equals("source", ignoreCase = true)) {
            resolveBackgroundImageUrl(el, baseUrl)?.let { return it }
        }

        val srcsetUrl = extractBestSrcsetUrl(el.attr("data-srcset").ifBlank { el.attr("srcset") })
        val pictureSrcset = el.parent()?.takeIf { it.tagName().equals("picture", ignoreCase = true) }
            ?.selectFirst("source[srcset], source[data-srcset]")
            ?.let { extractBestSrcsetUrl(it.attr("data-srcset").ifBlank { it.attr("srcset") }) }

        val candidates = listOfNotNull(
            el.attr("data-src").takeIf { it.isNotBlank() },
            el.attr("data-lazy-src").takeIf { it.isNotBlank() },
            el.attr("data-lazy").takeIf { it.isNotBlank() },
            el.attr("data-original").takeIf { it.isNotBlank() },
            el.attr("data-src-retina").takeIf { it.isNotBlank() },
            el.attr("data-cfsrc").takeIf { it.isNotBlank() },
            el.attr("data-img").takeIf { it.isNotBlank() },
            el.attr("data-image").takeIf { it.isNotBlank() },
            el.attr("data-poster").takeIf { it.isNotBlank() },
            el.attr("data-cover").takeIf { it.isNotBlank() },
            el.attr("data-thumb").takeIf { it.isNotBlank() },
            el.attr("data-url").takeIf { it.isNotBlank() },
            el.attr("data-echo").takeIf { it.isNotBlank() },
            el.attr("data-ll-src").takeIf { it.isNotBlank() },
            el.attr("data-b-src").takeIf { it.isNotBlank() },
            el.attr("lazy-src").takeIf { it.isNotBlank() },
            el.attr("data-bg").takeIf { it.isNotBlank() },
            el.attr("data-background").takeIf { it.isNotBlank() },
            pictureSrcset,
            srcsetUrl,
            el.attr("src").takeIf { it.isNotBlank() }
        )

        for (c in candidates) {
            val normalized = UniversalAdBlocker.normalizePosterUrl(c, baseUrl) ?: continue
            return normalized
        }
        return null
    }

    private fun resolveBackgroundImageUrl(el: Element, baseUrl: String): String? {
        val directAttrs = listOf("data-bg", "data-background", "data-background-image", "data-poster", "data-image", "poster")
        for (attr in directAttrs) {
            val v = el.attr(attr).trim()
            if (v.isNotBlank()) {
                UniversalAdBlocker.normalizePosterUrl(v, baseUrl)?.let { return it }
            }
        }
        val styled = if (el.attr("style").contains("url(", ignoreCase = true)) {
            el
        } else {
            el.selectFirst("[style*='url('], [data-bg], [data-background], [data-poster]")
        } ?: return null

        val styleAttr = styled.attr("style")
        val m = Regex("""url\(\s*['"]?([^'")]+)['"]?\s*\)""", RegexOption.IGNORE_CASE).find(styleAttr)
        val raw = m?.groupValues?.getOrNull(1)?.trim()
            ?: styled.attr("data-bg").ifBlank { styled.attr("data-background") }.ifBlank { styled.attr("data-poster") }.trim()
        if (raw.isBlank()) return null
        return UniversalAdBlocker.normalizePosterUrl(raw, baseUrl)
    }

    /**
     * Builds reliable headers for Coil image loading:
     * - Always includes Chrome User-Agent + image Accept header (fixes Cloudflare/CDN 403 blank posters!)
     * - Sends Referer ONLY when poster shares the site's root domain or is a hotlink-checked host
     *   (avoids cross-origin Referer 403 blocks on AniList / TMDB / MAL / external CDNs!)
     * - Attaches live WebView Cookie if available for the poster's host
     */
    private fun buildPosterHeaders(
        posterUrl: String?,
        pageBaseUrl: String,
        customHeaders: Map<String, String>
    ): Map<String, String> {
        if (posterUrl.isNullOrBlank()) return emptyMap()
        val headers = LinkedHashMap<String, String>()
        headers["User-Agent"] = customHeaders["User-Agent"]?.takeIf { it.isNotBlank() } ?: DESKTOP_UA
        headers["Accept"] = "image/webp,image/apng,image/jpeg,image/png,image/*,*/*;q=0.8"

        val posterHost = hostOf(posterUrl).lowercase()
        val pageHost = hostOf(pageBaseUrl).lowercase()
        val sameRoot = posterHost == pageHost ||
            posterHost.endsWith(".$pageHost") ||
            pageHost.endsWith(".$posterHost") ||
            rootDomainOf(posterHost) == rootDomainOf(pageHost)

        val needsReferer = sameRoot ||
            posterHost.contains("animepahe") ||
            posterHost.contains("kwik") ||
            posterHost.contains("gogocdn") ||
            posterHost.contains("aniflix") ||
            posterHost.contains("anirex") ||
            posterHost.contains("bollyflix") ||
            posterHost.contains("animesalt")

        if (needsReferer) {
            headers["Referer"] = originOf(pageBaseUrl) + "/"
        }

        runCatching {
            val cookie = CookieManager.getInstance()?.getCookie(posterUrl)
            if (!cookie.isNullOrBlank()) headers["Cookie"] = cookie
        }
        return headers
    }

    private fun rootDomainOf(host: String): String {
        val parts = host.split('.').filter { it.isNotBlank() }
        return if (parts.size >= 2) "${parts[parts.size - 2]}.${parts.last()}" else host
    }

    // =========================================================================
    //  UTILITIES & HEURISTIC HELPERS
    // =========================================================================

    private fun detectLandingGateUrl(doc: Document, currentUrl: String): String? {
        for (el in doc.select("a[href], a[onclick], button[onclick]")) {
            val text = cleanText(el.text()).lowercase()
            val href = el.attr("href")
            val onclick = el.attr("onclick")
            val isGateText = text.contains("view full site") ||
                text.contains("enter site") ||
                text.contains("visit homepage") ||
                text.contains("visit old homepage") ||
                text.contains("go to homepage") ||
                text.contains("continue to site") ||
                text == "home" ||
                text == "enter"
            val isGateHref = Regex("""\?re=[a-z0-9_-]+""", RegexOption.IGNORE_CASE).containsMatchIn(href) ||
                Regex("""/home/?$""", RegexOption.IGNORE_CASE).containsMatchIn(href)
            if (isGateText || isGateHref) {
                if (href.isNotBlank() && href != "#") {
                    UniversalAdBlocker.resolveAbsoluteUrl(href, currentUrl)?.let { return it }
                }
                val m = Regex("""location\.href\s*=\s*['"]([^'"]+)['"]""", RegexOption.IGNORE_CASE).find(onclick)
                val target = m?.groupValues?.getOrNull(1)
                if (!target.isNullOrBlank()) {
                    UniversalAdBlocker.resolveAbsoluteUrl(target, currentUrl)?.let { return it }
                }
            }
        }
        return null
    }

    private fun detectSearchTemplate(doc: Document, originUrl: String): String {
        val form = doc.selectFirst("form[role='search'], form[action*='search'], form:has(input[name='s']), form:has(input[type='search'])")
        if (form != null) {
            val action = form.attr("action").ifBlank { "/" }
            val inputName = form.selectFirst("input[name='s'], input[name='q'], input[name='keyword'], input[type='search'], input[type='text']")
                ?.attr("name")
                ?.ifBlank { "s" } ?: "s"
            val abs = UniversalAdBlocker.resolveAbsoluteUrl(action, originUrl)
            if (abs != null) {
                val u = URI(abs)
                return "${u.scheme}://${u.authority}${u.path.ifBlank { "/" }}?$inputName={query}"
            }
        }
        return "${originUrl.trimEnd('/')}/?s={query}"
    }

    private fun extractSiteTitle(doc: Document, originUrl: String): String {
        val ogSite = doc.selectFirst("meta[property='og:site_name']")?.attr("content")?.trim()
        if (!ogSite.isNullOrBlank() && ogSite.length <= 36) return ogSite
        val titleHead = doc.title().split(Regex("[|\\-–—:]")).firstOrNull()?.trim()
        if (!titleHead.isNullOrBlank() && titleHead.length <= 36) return titleHead
        return runCatching {
            URI(originUrl).host.removePrefix("www.").substringBefore('.')
                .replaceFirstChar { it.uppercaseChar() }
        }.getOrDefault("Custom Site")
    }

    private fun inferSiteMediaHint(title: String, baseUrl: String, doc: Document): MediaType {
        val combined = "$title $baseUrl ${doc.selectFirst("meta[name='description']")?.attr("content").orEmpty()}".lowercase()
        return when {
            combined.contains("anime") || combined.contains("cartoon") || combined.contains("donghua") || combined.contains("anirex") || combined.contains("aniflix") -> MediaType.ANIME
            combined.contains("series") && !combined.contains("movie") -> MediaType.TV_SERIES
            combined.contains("movie") || combined.contains("flix") || combined.contains("hdhub") || combined.contains("film") || combined.contains("mkv") -> MediaType.MOVIE
            else -> MediaType.MOVIE
        }
    }

    private fun extractBestSrcsetUrl(srcset: String): String? {
        if (srcset.isBlank()) return null
        val entries = srcset.split(",").mapNotNull { part ->
            val tokens = part.trim().split(Regex("\\s+"))
            val url = tokens.firstOrNull()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val weight = tokens.getOrNull(1)?.let { Regex("""\d+""").find(it)?.value?.toIntOrNull() } ?: 0
            url to weight
        }
        return entries.maxByOrNull { it.second }?.first
    }

    private fun extractBalancedJsonObject(source: String, startIndex: Int): String? {
        var depth = 0
        var inString = false
        var escaped = false
        for (i in startIndex until source.length) {
            val ch = source[i]
            if (inString) {
                if (escaped) {
                    escaped = false
                } else if (ch == '\\') {
                    escaped = true
                } else if (ch == '"') {
                    inString = false
                }
            } else {
                when (ch) {
                    '"' -> inString = true
                    '{' -> depth++
                    '}' -> {
                        depth--
                        if (depth == 0) return source.substring(startIndex, i + 1)
                    }
                }
            }
        }
        return null
    }

    private fun isDirectMediaUrl(url: String): Boolean =
        Regex("""\.(?:m3u8|mp4|mkv|webm|mpd)(?:\?|$)""", RegexOption.IGNORE_CASE).containsMatchIn(url)

    private fun looksLikeEmbedOrMirrorHost(url: String): Boolean {
        val lower = url.lowercase()
        return directStreamHostHints.any { lower.contains(it) } ||
            lower.contains("/embed") ||
            lower.contains("/player") ||
            lower.contains("trembed=")
    }

    private fun isLikelyNavOrNoise(url: String, title: String, baseUrl: String): Boolean {
        if (title.length < 2 || title.length > 180) return true
        if (UniversalAdBlocker.isAdOrTrackerUrl(url) || UniversalAdBlocker.isAdLabel(title)) return true
        if (UniversalAdBlocker.isStreamingBrandFilterCard(url, title)) return true
        val u = runCatching { URI(url) }.getOrNull() ?: return true
        val b = runCatching { URI(baseUrl) }.getOrNull()
        val path = u.path.orEmpty().lowercase()
        if (path.isEmpty() || path == "/" || (b != null && path == b.path?.lowercase() && u.query == null)) return true
        if (navBlacklist.any { path.contains(it) }) return true
        val lt = title.lowercase()
        return lt in setOf("home", "movies", "series", "anime", "login", "sign in", "next", "previous", "read more", "view all", "see more", "trailer", "watch")
    }

    private fun cleanSectionHeading(raw: String?): String =
        (raw ?: "")
            .replace(Regex("""\b(view all|see all|more|show more)\b""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\s+"), " ")
            .trim()
            .trim(':', '-', '·', '•', '»', '›', '>')

    private fun cleanText(raw: String?): String =
        (raw ?: "")
            .replace(Regex("\\s+"), " ")
            .replace(Regex("^Download\\s+", RegexOption.IGNORE_CASE), "")
            .trim()

    private fun inferYear(text: String): Int? =
        Regex("""\b(19\d{2}|20[0-3]\d)\b""").find(text)?.groupValues?.getOrNull(1)?.toIntOrNull()

    private fun inferQuality(text: String): String? =
        Regex("""\b(2160p|4K|UHD|1080p|720p|480p|360p|HDRip|WEB-DL|WEBRip|BluRay|HEVC|10bit|Dual Audio|Hindi|Sub|Dub)\b""", RegexOption.IGNORE_CASE)
            .find(text)?.groupValues?.getOrNull(1)

    private fun inferMediaType(text: String, fallback: MediaType): MediaType {
        val lower = text.lowercase()
        return when {
            lower.contains("anime") || lower.contains("donghua") || lower.contains("subbed") || lower.contains("dubbed") -> MediaType.ANIME
            lower.contains("season") || lower.contains("series") || lower.contains("s01") || lower.contains("tv show") || lower.contains("episode") -> MediaType.TV_SERIES
            lower.contains("movie") || lower.contains("film") || lower.contains("bluray") -> MediaType.MOVIE
            else -> fallback
        }
    }

    private fun classifyFormat(url: String): StreamFormat {
        val lower = url.lowercase()
        return when {
            lower.contains(".m3u8") || lower.contains("m3u8") -> StreamFormat.HLS
            lower.contains(".mpd") -> StreamFormat.DASH
            Regex("""\.(mp4|mkv|webm)(\?|$)""", RegexOption.IGNORE_CASE).containsMatchIn(lower) -> StreamFormat.MP4
            else -> StreamFormat.OTHER
        }
    }

    private fun scoreStream(url: String, label: String, format: StreamFormat): Int {
        var score = when (format) {
            StreamFormat.HLS -> 320
            StreamFormat.MP4 -> 300
            StreamFormat.DASH -> 270
            StreamFormat.OTHER -> 140
        }
        val combined = "$url $label".lowercase()
        score += when {
            combined.contains("2160") || combined.contains("4k") -> 90
            combined.contains("1080") -> 75
            combined.contains("720") -> 55
            combined.contains("480") -> 35
            combined.contains("360") -> 15
            else -> 20
        }
        if (combined.contains("pixeldrain") || combined.contains("r2.dev") || combined.contains("workers.dev") || combined.contains("owocdn")) {
            score += 25
        }
        return score
    }

    private fun normalizeInputUrl(rawUrl: String): String {
        val t = rawUrl.trim()
        return if (t.startsWith("http://", true) || t.startsWith("https://", true)) t else "https://$t"
    }

    private fun normalizeCatalogBaseUrl(rawUrl: String): String {
        val u = URI(rawUrl)
        return URI(u.scheme, u.authority, u.path, u.query, null).toString()
    }

    private fun originOf(rawUrl: String): String {
        val u = URI(normalizeInputUrl(rawUrl))
        return "${u.scheme}://${u.authority}"
    }

    private fun hostOf(rawUrl: String): String =
        runCatching { URI(normalizeInputUrl(rawUrl)).host.removePrefix("www.") }.getOrDefault("Stream")

    private fun sameHost(urlA: String, urlB: String): Boolean =
        hostOf(urlA).equals(hostOf(urlB), ignoreCase = true)

    private fun sha1Short(input: String): String {
        val digest = MessageDigest.getInstance("SHA-1").digest(input.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }.take(12)
    }

    // =========================================================================
    //  STRUCTURE-FIRST PLATFORM ADAPTERS & 8-SECOND DECOY DURATION FILTERS
    // =========================================================================

    private fun isBilibiliHost(rawUrl: String): Boolean =
        rawUrl.contains("bilibili.tv", ignoreCase = true)

    private fun parseTotalContentLength(resp: okhttp3.Response): Long? {
        val contentRange = resp.header("Content-Range")
        if (!contentRange.isNullOrBlank()) {
            val slash = contentRange.substringAfterLast('/', "").trim().toLongOrNull()
            if (slash != null && slash > 0L) return slash
        }
        return resp.header("Content-Length")?.trim()?.toLongOrNull()?.takeIf { it > 0L }
    }

    private fun isShortHlsDecoy(m3u8Text: String): Boolean {
        if (!m3u8Text.contains("#EXTINF:", ignoreCase = true)) return false
        if (m3u8Text.contains("#EXT-X-STREAM-INF", ignoreCase = true)) return false
        val durations = Regex("""#EXTINF:\s*([0-9]+(?:\.[0-9]+)?)""")
            .findAll(m3u8Text)
            .mapNotNull { it.groupValues[1].toDoubleOrNull() }
            .toList()
        if (durations.isEmpty()) return false
        val total = durations.sum()
        val hasEndList = m3u8Text.contains("#EXT-X-ENDLIST", ignoreCase = true)
        return (hasEndList && total in 0.5..44.9) || (durations.size <= 3 && total in 0.5..18.0)
    }

    private fun parseMp4MvhdDurationSeconds(bytes: ByteArray): Double? {
        for (i in 0..(bytes.size - 28)) {
            if (bytes[i] == 'm'.code.toByte() && bytes[i + 1] == 'v'.code.toByte() &&
                bytes[i + 2] == 'h'.code.toByte() && bytes[i + 3] == 'd'.code.toByte()
            ) {
                if (i + 24 >= bytes.size) return null
                val version = bytes[i + 4].toInt() and 0xFF
                fun readU32(off: Int): Long =
                    ((bytes[off].toLong() and 0xFF) shl 24) or
                        ((bytes[off + 1].toLong() and 0xFF) shl 16) or
                        ((bytes[off + 2].toLong() and 0xFF) shl 8) or
                        (bytes[off + 3].toLong() and 0xFF)
                return if (version == 1 && i + 32 < bytes.size) {
                    val timescale = readU32(i + 24)
                    val durHigh = readU32(i + 28)
                    val durLow = readU32(i + 32)
                    val dur = (durHigh shl 32) or durLow
                    if (timescale > 0L) dur.toDouble() / timescale.toDouble() else null
                } else {
                    val timescale = readU32(i + 16)
                    val dur = readU32(i + 20)
                    if (timescale > 0L) dur.toDouble() / timescale.toDouble() else null
                }
            }
        }
        return null
    }

    private suspend fun trySpecializedSiteCatalog(
        rawHtml: String,
        doc: Document,
        baseUrl: String,
        originUrl: String,
        siteId: String,
        siteName: String,
        mediaHint: MediaType,
        customHeaders: Map<String, String>,
        page: Int,
        query: String?
    ): Pair<List<MediaSummary>, String> {
        val firebaseDb = extractFirebaseDatabaseUrl(rawHtml, baseUrl)
        if (firebaseDb != null) {
            val fbItems = fetchFirebaseRtdbCatalog(firebaseDb, originUrl, siteId, siteName, customHeaders, query)
            if (fbItems.isNotEmpty()) return fbItems to "Firebase RTDB Adapter"
        }

        val isBlogger = rawHtml.contains("blogger.com/static", true) ||
            rawHtml.contains("feeds/posts/default", true) ||
            baseUrl.contains("blakiteanime", true) ||
            baseUrl.contains("blogspot.", true)
        if (rawHtml.contains("blakiteapi.xyz", true) || baseUrl.contains("blakiteanime", true)) {
            val bkItems = fetchBlakiteApiCatalog(originUrl, siteId, siteName, customHeaders, query)
            if (bkItems.isNotEmpty()) return bkItems to "BlakiteAPI JSON Adapter"
        }

        if (isBlogger) {
            val blItems = fetchBloggerJsonCatalog(originUrl, siteId, siteName, mediaHint, customHeaders, page, query)
            if (blItems.isNotEmpty()) return blItems to "Google Blogger JSON Feed"
        }

        if (baseUrl.contains("animixstream", true) || rawHtml.contains("skel-grid", true)) {
            val ssrPath = if (!query.isNullOrBlank()) {
                "${originUrl.trimEnd('/')}/search?q=${URLEncoder.encode(query, "UTF-8")}"
            } else {
                "${originUrl.trimEnd('/')}/browse/trending"
            }
            val resp = runCatching { fetchUrl(ssrPath, customHeaders, referer = baseUrl, timeoutMs = 8_000L) }.getOrNull()
            if (resp != null && resp.statusCode in 200..399 && resp.body.length > 500) {
                val ssrDoc = Jsoup.parse(resp.body, resp.finalUrl)
                val items = extractCards(
                    ssrDoc, resp.finalUrl, siteId, siteName, MediaType.ANIME, true,
                    UniversalScraperSelectors(
                        cardSelector = "a.card, .card, .anime-card",
                        titleSelector = ".card-title, h3, h2, p",
                        linkSelector = "a[href]",
                        posterSelector = "img"
                    ),
                    customHeaders
                )
                if (items.isNotEmpty()) return items to "Express SSR Browse Adapter"
            }
        }
        return emptyList<MediaSummary>() to "Universal Heuristic"
    }

    private fun extractFirebaseDatabaseUrl(rawHtml: String, baseUrl: String): String? {
        Regex("""https://[a-z0-9-]+\.firebaseio\.com""", RegexOption.IGNORE_CASE)
            .find(rawHtml)?.value?.let { return it }
        if (baseUrl.contains("animeverse-web.github.io", true)) {
            return "https://animeverse-9eada-default-rtdb.firebaseio.com"
        }
        return null
    }

    private fun fetchFirebaseRtdbCatalog(
        firebaseDb: String,
        originUrl: String,
        siteId: String,
        siteName: String,
        customHeaders: Map<String, String>,
        query: String?
    ): List<MediaSummary> {
        val resp = runCatching {
            fetchUrl("${firebaseDb.trimEnd('/')}/all_anime.json", customHeaders, timeoutMs = 9_000L)
        }.getOrNull() ?: return emptyList()
        if (resp.statusCode !in 200..399 || !resp.body.trim().startsWith("{")) return emptyList()
        val obj = runCatching { json.parseToJsonElement(resp.body) as? JsonObject }.getOrNull() ?: return emptyList()
        val items = mutableListOf<MediaSummary>()
        for ((rawKey, el) in obj.entries) {
            val rec = el as? JsonObject ?: continue
            val title = (rec["title"] as? JsonPrimitive)?.contentOrNull
                ?: (rec["name"] as? JsonPrimitive)?.contentOrNull
                ?: rawKey
            if (!query.isNullOrBlank() && !title.contains(query, ignoreCase = true)) continue
            val poster = (rec["poster"] as? JsonPrimitive)?.contentOrNull
                ?: (rec["image"] as? JsonPrimitive)?.contentOrNull
                ?: (rec["thumbnail"] as? JsonPrimitive)?.contentOrNull
            val slug = rawKey.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-')
            val detailUrl = "${originUrl.trimEnd('/')}/?anime=${URLEncoder.encode(slug, "UTF-8")}&title=${URLEncoder.encode(title, "UTF-8")}"
            items.add(
                MediaSummary(
                    id = "${siteId}_${sha1Short(detailUrl)}",
                    providerId = siteId,
                    providerName = siteName,
                    title = cleanText(title),
                    url = detailUrl,
                    type = MediaType.ANIME,
                    posterUrl = poster,
                    posterHeaders = buildPosterHeaders(poster, originUrl, customHeaders),
                    qualityLabel = (rec["quality"] as? JsonPrimitive)?.contentOrNull ?: "HD"
                )
            )
        }
        return items.take(48)
    }

    private fun loadFirebaseAnimeVerseDetails(site: UniversalScraperSite, url: String): MediaDetails? {
        val rawSlug = Regex("""[?&]anime=([^&]+)""").find(url)?.groupValues?.getOrNull(1)
            ?.let { runCatching { URLDecoder.decode(it, "UTF-8") }.getOrDefault(it) }
            ?: return null
        val slug = rawSlug.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-')
        val paramTitle = Regex("""[?&]title=([^&]+)""").find(url)?.groupValues?.getOrNull(1)
            ?.let { runCatching { URLDecoder.decode(it, "UTF-8") }.getOrDefault(it) }
        val db = "https://animeverse-9eada-default-rtdb.firebaseio.com"
        val linksObj = runCatching {
            val r = fetchUrl("$db/anime_links/$slug.json", site.customHeaders, timeoutMs = 8_500L)
            json.parseToJsonElement(r.body) as? JsonObject
        }.getOrNull() ?: return null

        val title = paramTitle ?: slug.replace('-', ' ')
        val poster: String? = null
        val eps = mutableListOf<Episode>()
        val seasons = mutableListOf<SeasonInfo>()
        for ((sKey, sVal) in linksObj.entries) {
            val sNum = Regex("""\d+""").find(sKey)?.value?.toIntOrNull() ?: 1
            val sObj = sVal as? JsonObject ?: continue
            seasons.add(SeasonInfo(season = sNum, name = "Season $sNum"))
            for ((eKey, _) in sObj.entries) {
                val eNum = Regex("""\d+""").find(eKey)?.value?.toIntOrNull() ?: continue
                val epDataUrl = "$db/anime_links/$slug/$sKey/$eKey.json"
                eps.add(
                    Episode(
                        id = sha1Short(epDataUrl),
                        name = "S${sNum}E${eNum} · Episode $eNum",
                        season = sNum,
                        episodeNumber = eNum,
                        dataUrl = epDataUrl
                    )
                )
            }
        }
        val sortedEps = normalizeAndSortEpisodes(eps)
        return MediaDetails(
            id = "${site.id}_${sha1Short(url)}",
            providerId = site.id,
            providerName = site.name,
            title = cleanText(title),
            url = url,
            type = MediaType.ANIME,
            posterUrl = poster,
            backdropUrl = poster,
            seasons = seasons.sortedBy { it.season },
            episodes = sortedEps,
            playDataUrl = sortedEps.firstOrNull()?.dataUrl ?: url
        )
    }

    private fun fetchBloggerJsonCatalog(
        originUrl: String,
        siteId: String,
        siteName: String,
        mediaHint: MediaType,
        customHeaders: Map<String, String>,
        page: Int,
        query: String?
    ): List<MediaSummary> {
        val startIndex = ((page - 1).coerceAtLeast(0) * 24) + 1
        val qParam = if (!query.isNullOrBlank()) "&q=${URLEncoder.encode(query, "UTF-8")}" else ""
        val feedUrl = "${originUrl.trimEnd('/')}/feeds/posts/default?alt=json&max-results=36&start-index=$startIndex$qParam"
        val resp = runCatching { fetchUrl(feedUrl, customHeaders, timeoutMs = 9_000L) }.getOrNull() ?: return emptyList()
        if (resp.statusCode !in 200..399 || !resp.body.trim().startsWith("{")) return emptyList()
        val entries = (((runCatching { json.parseToJsonElement(resp.body) as? JsonObject }.getOrNull()
            ?.get("feed") as? JsonObject)?.get("entry")) as? JsonArray) ?: return emptyList()

        val items = mutableListOf<MediaSummary>()
        for (el in entries) {
            val obj = el as? JsonObject ?: continue
            val rawTitle = ((obj["title"] as? JsonObject)?.get("$" + "t") as? JsonPrimitive)?.contentOrNull.orEmpty()
            val title = cleanText(rawTitle)
            if (title.isBlank()) continue
            val linkArr = obj["link"] as? JsonArray
            val altUrl = linkArr?.firstNotNullOfOrNull { lk ->
                val lo = lk as? JsonObject ?: return@firstNotNullOfOrNull null
                if ((lo["rel"] as? JsonPrimitive)?.contentOrNull == "alternate") {
                    (lo["href"] as? JsonPrimitive)?.contentOrNull
                } else null
            } ?: continue
            val lowerUrl = altUrl.lowercase()
            if (lowerUrl.contains("save-player-old") || lowerUrl.contains("streaming.html") ||
                lowerUrl.contains("how-to-download") || lowerUrl.contains("privacy") || lowerUrl.contains("dmca")
            ) continue
            val bodyHtml = ((obj["content"] as? JsonObject)?.get("$" + "t") as? JsonPrimitive)?.contentOrNull.orEmpty()
            var poster = ((obj["media" + "$" + "thumbnail"] as? JsonObject)?.get("url") as? JsonPrimitive)?.contentOrNull
                ?.replace(Regex("""/s72[^/]*/"""), "/w800/")
            if (poster.isNullOrBlank() && bodyHtml.isNotBlank()) {
                poster = Jsoup.parseBodyFragment(bodyHtml, originUrl).selectFirst("img")?.let { resolveImageUrl(it, originUrl) }
            }
            items.add(
                MediaSummary(
                    id = "${siteId}_${sha1Short(altUrl)}",
                    providerId = siteId,
                    providerName = siteName,
                    title = title,
                    url = altUrl,
                    type = inferMediaType(title, mediaHint),
                    posterUrl = poster,
                    posterHeaders = buildPosterHeaders(poster, originUrl, customHeaders),
                    year = inferYear(title),
                    qualityLabel = inferQuality(title)
                )
            )
        }
        return items
    }

    private fun inspectBilibiliSite(url: String, customHeaders: Map<String, String>): UniversalScraperInspectResult {
        val origin = "https://www.bilibili.tv"
        val siteId = "uscraper_${sha1Short(origin)}"
        val items = fetchBilibiliCatalog(siteId, "Bilibili.tv", customHeaders)
        val site = UniversalScraperSite(
            id = siteId,
            name = "Bilibili.tv",
            baseUrl = "https://www.bilibili.tv/en",
            iconUrl = "https://www.google.com/s2/favicons?sz=128&domain=bilibili.tv",
            engineType = "Bilibili OGV Gateway v2",
            mediaTypeHint = MediaType.ANIME,
            enabled = true,
            adBlockEnabled = true,
            stripRedirects = true,
            useWpJsonFallback = false,
            customHeaders = customHeaders,
            lastTestedEpochMs = System.currentTimeMillis(),
            lastItemCount = items.size
        )
        return UniversalScraperInspectResult(
            site = site,
            previewItems = items.take(36),
            blockedAdsCount = 0,
            detectedFeatures = listOf("Bilibili OGV Gateway v2", "Official Anime Timeline")
        )
    }

    private fun fetchBilibiliCatalog(
        siteId: String,
        siteName: String,
        customHeaders: Map<String, String>
    ): List<MediaSummary> {
        val apiHeaders = customHeaders + mapOf(
            "User-Agent" to DESKTOP_UA,
            "Referer" to "https://www.bilibili.tv/",
            "Origin" to "https://www.bilibili.tv",
            "Accept" to "application/json, text/plain, */*"
        )
        val resp = runCatching {
            fetchUrl("https://api.bilibili.tv/intl/gateway/web/v2/ogv/timeline?platform=web&s_locale=en_US", apiHeaders, timeoutMs = 9_000L)
        }.getOrNull() ?: return emptyList()
        if (resp.statusCode !in 200..399 || !resp.body.trim().startsWith("{")) return emptyList()
        val dataObj = (runCatching { json.parseToJsonElement(resp.body) as? JsonObject }.getOrNull()
            ?.get("data") as? JsonObject) ?: return emptyList()
        val days = (dataObj["items"] as? JsonArray) ?: (dataObj["list"] as? JsonArray) ?: return emptyList()
        val out = mutableListOf<MediaSummary>()
        val seen = HashSet<String>()
        for (dayEl in days) {
            val cards = ((dayEl as? JsonObject)?.get("cards") as? JsonArray) ?: continue
            for (cEl in cards) {
                val card = cEl as? JsonObject ?: continue
                val sid = (card["season_id"] as? JsonPrimitive)?.contentOrNull ?: continue
                val title = (card["title"] as? JsonPrimitive)?.contentOrNull ?: continue
                val playUrl = "https://www.bilibili.tv/en/play/$sid"
                if (!seen.add(playUrl)) continue
                val cover = (card["cover"] as? JsonPrimitive)?.contentOrNull
                out.add(
                    MediaSummary(
                        id = "${siteId}_${sha1Short(playUrl)}",
                        providerId = siteId,
                        providerName = siteName,
                        title = cleanText(title),
                        url = playUrl,
                        type = MediaType.ANIME,
                        posterUrl = cover,
                        posterHeaders = mapOf("User-Agent" to DESKTOP_UA, "Referer" to "https://www.bilibili.tv/"),
                        qualityLabel = "Official HD"
                    )
                )
            }
        }
        return out.take(40)
    }

    private fun loadBilibiliDetails(site: UniversalScraperSite, url: String): MediaDetails? {
        val sid = Regex("""/play/(\d+)""").find(url)?.groupValues?.getOrNull(1) ?: return null
        val apiHeaders = site.customHeaders + mapOf(
            "User-Agent" to DESKTOP_UA,
            "Referer" to "https://www.bilibili.tv/",
            "Origin" to "https://www.bilibili.tv"
        )
        val resp = runCatching {
            fetchUrl("https://api.bilibili.tv/intl/gateway/web/v2/ogv/play/season?season_id=$sid&platform=web&s_locale=en_US", apiHeaders, timeoutMs = 8_000L)
        }.getOrNull() ?: return null
        val data = (runCatching { json.parseToJsonElement(resp.body) as? JsonObject }.getOrNull()
            ?.get("data") as? JsonObject) ?: return null
        val title = (data["title"] as? JsonPrimitive)?.contentOrNull ?: "Bilibili Anime $sid"
        val cover = (data["cover"] as? JsonPrimitive)?.contentOrNull
        val sections = (data["sections"] as? JsonObject)?.get("section") as? JsonArray
        val eps = mutableListOf<Episode>()
        sections?.forEach { secEl ->
            val epList = ((secEl as? JsonObject)?.get("ep_details") as? JsonArray) ?: return@forEach
            epList.forEachIndexed { idx, epEl ->
                val eo = epEl as? JsonObject ?: return@forEachIndexed
                val epId = (eo["episode_id"] as? JsonPrimitive)?.contentOrNull ?: return@forEachIndexed
                val epTitle = (eo["title"] as? JsonPrimitive)?.contentOrNull ?: (idx + 1).toString()
                val epNum = epTitle.toIntOrNull() ?: (idx + 1)
                val epUrl = "https://www.bilibili.tv/en/play/$sid/$epId"
                eps.add(
                    Episode(
                        id = sha1Short(epUrl),
                        name = "Episode $epTitle",
                        season = 1,
                        episodeNumber = epNum,
                        dataUrl = epUrl
                    )
                )
            }
        }
        return MediaDetails(
            id = "${site.id}_${sha1Short(url)}",
            providerId = site.id,
            providerName = site.name,
            title = cleanText(title),
            url = url,
            type = MediaType.ANIME,
            posterUrl = cover,
            backdropUrl = cover,
            seasons = if (eps.isNotEmpty()) listOf(SeasonInfo(1, "Season 1")) else emptyList(),
            episodes = eps,
            playDataUrl = eps.firstOrNull()?.dataUrl ?: url
        )
    }

    private fun fetchBlakiteApiCatalog(
        originUrl: String,
        siteId: String,
        siteName: String,
        customHeaders: Map<String, String>,
        query: String?
    ): List<MediaSummary> {
        val resp = runCatching {
            fetchUrl(
                "https://blakiteapi.xyz/api/getAllAnime.php",
                customHeaders + mapOf("Referer" to "$originUrl/", "Origin" to originUrl),
                timeoutMs = 9_500L
            )
        }.getOrNull() ?: return emptyList()
        if (resp.statusCode !in 200..399 || !resp.body.trim().startsWith("{")) return emptyList()
        val dataObj = (runCatching { json.parseToJsonElement(resp.body) as? JsonObject }.getOrNull()
            ?.get("data") as? JsonObject) ?: return emptyList()

        val out = mutableListOf<MediaSummary>()
        for ((bucket, groupEl) in dataObj.entries) {
            val group = groupEl as? JsonObject ?: continue
            for ((itemKey, itemEl) in group.entries) {
                val obj = itemEl as? JsonObject ?: continue
                val title = cleanText((obj["title"] as? JsonPrimitive)?.contentOrNull)
                if (title.isBlank()) continue
                if (!query.isNullOrBlank() && !title.contains(query, ignoreCase = true)) continue
                val imgs = obj["IMAGES"] as? JsonObject
                val poster = (imgs?.get("poster") as? JsonPrimitive)?.contentOrNull
                    ?: (imgs?.get("backdrop") as? JsonPrimitive)?.contentOrNull
                val detailUrl = "${originUrl.trimEnd('/')}/?blakite_bucket=${URLEncoder.encode(bucket, "UTF-8")}&blakite_key=${URLEncoder.encode(itemKey, "UTF-8")}"
                val lang = (obj["language"] as? JsonPrimitive)?.contentOrNull ?: "HD"
                out.add(
                    MediaSummary(
                        id = "${siteId}_${sha1Short(detailUrl)}",
                        providerId = siteId,
                        providerName = siteName,
                        title = title,
                        url = detailUrl,
                        type = if (bucket.equals("movies", true)) MediaType.MOVIE else MediaType.ANIME,
                        posterUrl = poster,
                        posterHeaders = buildPosterHeaders(poster, originUrl, customHeaders),
                        qualityLabel = lang
                    )
                )
            }
        }
        return out.take(48)
    }

    private fun loadBlakiteApiDetails(site: UniversalScraperSite, url: String): MediaDetails? {
        val bucket = Regex("""[?&]blakite_bucket=([^&]+)""").find(url)?.groupValues?.getOrNull(1)
            ?.let { runCatching { URLDecoder.decode(it, "UTF-8") }.getOrDefault(it) } ?: "series"
        val itemKey = Regex("""[?&]blakite_key=([^&]+)""").find(url)?.groupValues?.getOrNull(1)
            ?.let { runCatching { URLDecoder.decode(it, "UTF-8") }.getOrDefault(it) } ?: return null

        val resp = runCatching {
            fetchUrl("https://blakiteapi.xyz/api/getAllAnime.php", site.customHeaders + mapOf("Referer" to "${originOf(site.baseUrl)}/"), timeoutMs = 9_500L)
        }.getOrNull() ?: return null
        val item = ((runCatching { json.parseToJsonElement(resp.body) as? JsonObject }.getOrNull()
            ?.get("data") as? JsonObject)?.get(bucket) as? JsonObject)?.get(itemKey) as? JsonObject ?: return null

        val title = cleanText((item["title"] as? JsonPrimitive)?.contentOrNull)
        val imgs = item["IMAGES"] as? JsonObject
        val poster = (imgs?.get("poster") as? JsonPrimitive)?.contentOrNull ?: (imgs?.get("backdrop") as? JsonPrimitive)?.contentOrNull
        val tmdbObj = item["TMDB_DATA"] as? JsonObject
        val plot = (tmdbObj?.get("synopsis") as? JsonPrimitive)?.contentOrNull
        val tmdbId = (item["tmdbId"] as? JsonPrimitive)?.contentOrNull ?: itemKey
        val eps = mutableListOf<Episode>()
        val seasons = mutableListOf<SeasonInfo>()

        val seasonsObj = item["seasons"] as? JsonObject
        if (seasonsObj != null) {
            for ((sKey, sEl) in seasonsObj.entries) {
                val sObj = sEl as? JsonObject ?: continue
                val sNum = (sObj["seasonNumber"] as? JsonPrimitive)?.intOrNull ?: sKey.toIntOrNull() ?: 1
                seasons.add(SeasonInfo(sNum, "Season $sNum"))
                val ridObj = sObj["rid"] as? JsonObject ?: continue
                for ((epKey, ridEl) in ridObj.entries) {
                    val rid = (ridEl as? JsonPrimitive)?.contentOrNull ?: continue
                    val eNum = epKey.toIntOrNull() ?: continue
                    val playTarget = "https://blakiteapi.xyz/Player/p1.php?rid=${URLEncoder.encode(rid, "UTF-8")}&tmdbId=${URLEncoder.encode(tmdbId, "UTF-8")}&s=$sNum&ep=$eNum"
                    eps.add(Episode(id = sha1Short(playTarget), name = "Episode $eNum", season = sNum, episodeNumber = eNum, dataUrl = playTarget))
                }
            }
        } else {
            val moviePlay = "https://iframe985413457.blogspot.com/?tmdbId=${URLEncoder.encode(tmdbId, "UTF-8")}"
            seasons.add(SeasonInfo(1, "Movie"))
            eps.add(Episode(id = sha1Short(moviePlay), name = "$title (Full)", season = 1, episodeNumber = 1, dataUrl = moviePlay))
        }

        val sortedEps = normalizeAndSortEpisodes(eps)
        return MediaDetails(
            id = "${site.id}_${sha1Short(url)}",
            providerId = site.id,
            providerName = site.name,
            title = title.ifBlank { "Blakite Anime" },
            url = url,
            type = if (bucket.equals("movies", true)) MediaType.MOVIE else MediaType.ANIME,
            plot = plot,
            posterUrl = poster,
            backdropUrl = poster,
            seasons = seasons.sortedBy { it.season },
            episodes = sortedEps,
            playDataUrl = sortedEps.firstOrNull()?.dataUrl ?: url
        )
    }
}

