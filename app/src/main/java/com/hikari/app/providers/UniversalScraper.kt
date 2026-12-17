package com.hikari.app.providers

import com.hikari.app.data.CatalogRef
import com.hikari.app.data.Episode
import com.hikari.app.data.MediaItem
import com.hikari.app.data.MediaType
import com.hikari.app.data.ProviderConfig
import com.hikari.app.data.ProviderType
import com.hikari.app.data.StreamSource
import com.hikari.app.data.SubtitleSource
import com.hikari.app.net.Http
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element
import org.json.JSONObject

/**
 * A JSON-rule based scraper. The `extra` field holds the full config.
 *
 * Two modes:
 *
 * 1) HTML mode — plain selector rules:
 * {
 *   "name": "MySite", "baseUrl": "https://...", "homeUrl": "/",
 *   "catalogs": [{"id":"home","name":"Home","type":"movie"}],
 *   "search": { "url": "/search?q={query}", "item": ".item", "title": ".title",
 *               "href": "a@href", "poster": "img@src" },
 *   "detail": { "title": "h1", "poster": ".poster img@src", "overview": ".desc", "type": "series" },
 *   "episodes": { "url": "{href}", "item": ".episode", "number": "data-ep", "href": "a@href" },
 *   "streams": { "video": "video@src", "m3u8": "source[type*=m3u8]@src", "iframe": "iframe@src" }
 * }
 *
 * 2) JSON-API mode — for SPA/API-only sites like JustAnime. Add an "api" block:
 * {
 *   "name": "JustAnime", "baseUrl": "https://justanime.to",
 *   "api": {
 *     "base": "https://core.justanime.to/api",
 *     "proxy": "https://neko.justanime.to/m3u8-proxy",
 *     "headers": { "User-Agent": "...", "Accept": "...", "Referer": "https://justanime.to/",
 *                  "Origin": "https://justanime.to" },
 *     "catalogs": [ {"id":"trending","name":"Trending","type":"series"}, ... ],
 *     "homePath": "/home",
 *     "searchPath": "/search", "searchResults": "results",
 *     "detailPath": "/anime/{id}", "detailData": "data",
 *     "episodesPath": "/anime/{id}/episodes", "episodesPageParam": "page",
 *     "episodesItems": "episodes", "episodesHasNext": "hasNextPage", "episodesMaxPages": 30,
 *     "episodeNumber": "number", "episodeName": "title",
 *     "streamsPath": "/watch/{id}/episode/{ep}/anineko/{lang}/hd1",
 *     "streamsLangs": "sub,dub", "streamsSources": "sources",
 *     "streamsUrl": "url", "streamsQuality": "quality", "streamsIsM3u8": "isM3U8",
 *     "streamsSubtitles": "subtitles", "streamsSubUrl": "url", "streamsSubLang": "lang",
 *     "streamsHeaders": "headers", "proxyStreams": true
 *   }
 * }
 *
 * API mode conventions (matching JustAnime's API; tune fields via config):
 * - list items: id, title {english/romaji} or string, cover | coverImage.extraLarge | bannerImage
 * - detail: format == "MOVIE" -> movie, otherwise series
 * - episode stream pages use {id}/{ep}/{lang} path placeholders
 */
class UniversalScraper(override val config: ProviderConfig) : ContentProvider {

    companion object {
        /** Per-provider last-resort message (shown in the Detail screen's "no
         *  sources" panel, including the app-wide extraction passes). */
        val streamErrors = java.util.concurrent.ConcurrentHashMap<String, String>()

        fun isAutoSite(config: ProviderConfig): Boolean {
            if (config.type != ProviderType.UNIVERSAL) return false
            if (config.id.startsWith("uni|auto|")) return true
            val raw = com.hikari.app.data.CloneHosts.effectiveExtra(config) ?: return false
            if (!raw.contains("autoSite")) return false
            return runCatching { JSONObject(raw).optBoolean("autoSite", false) }.getOrDefault(false)
        }

        fun autoSiteUrl(config: ProviderConfig): String {
            val raw = com.hikari.app.data.CloneHosts.effectiveExtra(config)
            val fromExtra = runCatching { JSONObject(raw ?: "{}").optString("baseUrl") }.getOrNull().orEmpty()
            return fromExtra.ifBlank { config.url }.trim()
        }

        fun autoSiteRenderHome(config: ProviderConfig): Boolean {
            val raw = com.hikari.app.data.CloneHosts.effectiveExtra(config) ?: return false
            return runCatching { JSONObject(raw).optBoolean("renderHome", false) }.getOrDefault(false)
        }

        fun imageSelectorFor(extra: String?): String? {
            val s = runCatching { JSONObject(extra ?: "{}") }.getOrDefault(JSONObject())
                .optJSONObject("streams") ?: return null
            return s.optString("images").trim().takeIf { it.isNotEmpty() }
        }

        fun isImageMode(config: ProviderConfig): Boolean =
            !imageSelectorFor(com.hikari.app.data.CloneHosts.effectiveExtra(config)).isNullOrBlank()
    }

    // Clone-site: read the original's config (see CloneHosts).
    private val conf = runCatching { JSONObject(com.hikari.app.data.CloneHosts.effectiveExtra(config) ?: "{}") }.getOrDefault(JSONObject())
    private val isAuto = conf.optBoolean("autoSite", false)
    private val autoRenderHome = conf.optBoolean("renderHome", false)
    private val api = conf.optJSONObject("api")
    private val base: String get() = movedBaseOverride ?: (conf.optString("baseUrl").ifBlank { config.url }).trimEnd('/')
    private var homeJson: JSONObject? = null
    private data class AutoHtmlEntry(val ts: Long, val rendered: Boolean, val html: String)
    private val autoHtmlCache = java.util.concurrent.ConcurrentHashMap<String, AutoHtmlEntry>()
    private val autoHtmlInFlight =
        java.util.concurrent.ConcurrentHashMap<String, kotlinx.coroutines.CompletableDeferred<String?>>()
    /** Learned moved domain: when the configured host redirects to a new one
     *  (.farm -> .institute), every later fetch uses the new origin instead
     *  of re-discovering it (and 403ing) on every pick. */
    @Volatile
    private var movedBaseOverride: String? = null
    /** Empty-catalog negative cache: a provider that produced no rows stays
     *  empty for 10 minutes of picks instead of refetching every few seconds. */
    private val emptyCatalogUntil = java.util.concurrent.ConcurrentHashMap<String, Long>()
    @Volatile
    private var discoveredNextUrls: Map<Int, String> = emptyMap()
    @Volatile
    private var discoveredSearchTpl: String? = null

    private fun typeOf(t: String): MediaType = when (t.lowercase()) {
        "movie" -> MediaType.MOVIE
        "series" -> MediaType.SERIES
        else -> MediaType.UNKNOWN
    }

    private fun absUrl(u: String): String =
        if (u.startsWith("http")) u else base + (if (u.startsWith("/")) "" else "/") + u

    private fun pick(scope: Element, selector: String, attr: String?): String? {
        if (selector.isBlank()) return null
        val (css, at) = splitSel(selector)
        if (css.isBlank()) return null
        val el = scope.select(css).first() ?: return null
        val a = at ?: attr ?: return el.text().trim().ifBlank { null }
        return when {
            a.equals("text", true) -> el.text().trim().ifBlank { null }
            a.equals("html", true) -> el.html().trim().ifBlank { null }
            else -> el.attr(if (a == "href" || a == "src") "abs:$a" else a).ifBlank { null }
        }
    }

    private fun splitSel(raw: String): Pair<String, String?> {
        val at = raw.lastIndexOf('@')
        if (at <= 0 || at == raw.length - 1) return raw to null
        return raw.substring(0, at) to raw.substring(at + 1)
    }

    private fun pickAttr(scope: Element, rawSel: String, defaultAttr: String): String? {
        if (rawSel.isBlank()) return null
        val (css, attr) = splitSel(rawSel)
        if (css.isBlank()) return null
        val el = scope.select(css).first() ?: return null
        val a = attr ?: defaultAttr
        return when {
            a.equals("text", true) -> el.text().trim().ifBlank { null }
            a.equals("html", true) -> el.html().trim().ifBlank { null }
            else -> el.attr(if (a == "href" || a == "src") "abs:$a" else a).ifBlank { null }
        }
    }

    private fun enc(s: String): String =
        java.net.URLEncoder.encode(s, "UTF-8").replace("+", "%20")

    /**
     * Image URL out of an element, lazy-load aware.
     */
    private fun imgAttr(scope: Element, rawSel: String): String? {
        if (rawSel.isBlank()) return null
        val parts = splitSel(rawSel)
        val css = parts.first
        val attr = parts.second
        if (css.isBlank()) return null
        val el = scope.select(css).first() ?: return null
        if (attr != null && !attr.equals("src", true)) {
            val v = el.attr(attr).trim()
            if (v.isBlank() || v.startsWith("data:")) return null
            return if (v.startsWith("http")) v else absUrl(v)
        }
        val lazy = listOf("data-src", "data-original", "data-lazy-src", "data-srcset", "srcset")
        for (a in lazy) {
            val v = el.attr(a).trim()
            if (v.isBlank() || v.startsWith("data:")) continue
            var first = v
            if (a == "srcset" || a == "data-srcset") {
                first = v.split(",").firstOrNull()?.trim()?.split(" ")?.firstOrNull().orEmpty()
            }
            if (first.isBlank() || first.startsWith("data:")) continue
            return if (first.startsWith("http")) first else absUrl(first)
        }
        return el.attr("abs:src").trim().ifBlank { null }
    }
    /**
     * Teaches Coil image host Referer fallback.
     */
    private fun recordPosterReferer(url: String?) {
        val u = url?.trim().orEmpty()
        if (u.isBlank() || !u.startsWith("http") || base.isBlank()) return
        runCatching {
            val host = java.net.URI(u).host?.lowercase() ?: return@runCatching
            val ref = base + "/"
            val m = com.hikari.app.cs3.Cs3MainApiProvider.imageHostReferers
            m.putIfAbsent(host, ref)
            m.putIfAbsent("www." + host, ref)
        }
    }

    private suspend fun scrapeList(url: String, rules: JSONObject): List<MediaItem> {
        val html = Http.getString(url) ?: return emptyList()
        val doc = runCatching { Jsoup.parse(html, url) }.getOrNull() ?: return emptyList()
        val itemSel = rules.optString("item")
        if (itemSel.isBlank()) return emptyList()
        val titleSel = rules.optString("title").ifBlank { "h3, h2, .title, a" }
        val hrefSel = rules.optString("href").ifBlank { "a" }
        val posterSel = rules.optString("poster").ifBlank { "img" }
        val yearSel = rules.optString("year").ifBlank { null }
        val out = mutableListOf<MediaItem>()
        for (el in doc.select(itemSel)) {
            val title = pick(el, titleSel, null) ?: continue
            if (title.isBlank()) continue
            val href = pickAttr(el, hrefSel, "href")
            val poster = imgAttr(el, posterSel)?.also { recordPosterReferer(it) }
            val year = yearSel?.let { pick(el, it, null) }
                ?.let { s -> s.filter { c -> c.isDigit() }.take(4).toIntOrNull() }
            out += MediaItem(
                providerId = config.id,
                id = href ?: title,
                title = title,
                type = MediaType.UNKNOWN,
                posterUrl = poster?.ifBlank { null },
                year = year,
            )
        }
        return out
    }


    private fun apiHeaders(): Map<String, String> {
        val h = api?.optJSONObject("headers") ?: return emptyMap()
        val out = HashMap<String, String>()
        val keys = h.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            out[k] = h.optString(k)
        }
        return out
    }

    private fun proxyWrap(target: String, headerJson: String): String {
        val p = api?.optString("proxy")?.takeIf { it.isNotBlank() } ?: return target
        return p + "?url=" + enc(target) + "&headers=" + enc(headerJson)
    }

    private fun parseApi(text: String): JSONObject? = runCatching {
        val j = JSONObject(text)
        if (j.has("error")) null else j
    }.getOrNull()

    private suspend fun apiGet(path: String, params: Map<String, String> = emptyMap()): JSONObject? {
        val apiBase = api?.optString("base")?.takeIf { it.isNotBlank() } ?: return null
        val q = if (params.isEmpty()) "" else "?" + params.entries.joinToString("&") { (k, v) ->
            "${enc(k)}=${enc(v)}"
        }
        val url = apiBase.trimEnd('/') + path + q
        val headers = apiHeaders()
        Http.getStringStrict(url, headers).getOrNull()?.let { parseApi(it) }?.let { return it }
        if (api?.optString("proxy")?.isBlank() != false) return null
        val headerJson = JSONObject(headers).toString()
        for (i in 0 until 2) {
            Http.getStringStrict(proxyWrap(url, headerJson), headers)
                .getOrNull()?.let { parseApi(it) }?.let { return it }
        }
        return null
    }

    private suspend fun apiHome(): JSONObject? {
        homeJson?.let { return it }
        val path = api?.optString("homePath")?.ifBlank { "/home" } ?: "/home"
        return apiGet(path)?.also { homeJson = it }
    }

    private fun titleOf(o: JSONObject): String {
        val t = o.opt("title")
        if (t is JSONObject) {
            val eng = t.optString("english").ifBlank { t.optString("romaji") }
            if (eng.isNotBlank()) return eng.trim()
        } else if (t is String && t.isNotBlank()) return t.trim()
        return o.optString("title").trim()
    }

    private fun posterOf(o: JSONObject): String? {
        val coverImage = o.optJSONObject("coverImage")?.optString("extraLarge").orEmpty()
        val cover = o.optString("cover")
        val banner = o.optString("bannerImage")
        return listOf(coverImage, cover, banner).firstOrNull {
            it.startsWith("http://") || it.startsWith("https://")
        }?.also { recordPosterReferer(it) }
    }

    private fun typeOfApi(o: JSONObject): MediaType {
        val f = o.optString("format").ifBlank { o.optString("type") }
        return if (f.equals("MOVIE", true)) MediaType.MOVIE else MediaType.SERIES
    }

    private fun toApiMedia(o: JSONObject): MediaItem? {
        val id = o.optString("id").ifBlank { return null }
        val title = titleOf(o).ifBlank { return null }
        val year = o.optInt("year", 0).takeIf { it > 0 }
        return MediaItem(
            providerId = config.id,
            id = id,
            title = title,
            type = typeOfApi(o),
            posterUrl = posterOf(o),
            year = year,
        )
    }

    private suspend fun getApiCatalog(ref: CatalogRef): List<MediaItem> {
        val json = apiHome() ?: return emptyList()
        val arr = json.optJSONArray(ref.id) ?: return emptyList()
        return (0 until arr.length()).mapNotNull { i -> toApiMedia(arr.optJSONObject(i)) }
    }

    private suspend fun getApiSearch(query: String, page: Int): List<MediaItem> {
        val path = api?.optString("searchPath")?.ifBlank { "/search" } ?: "/search"
        val qParam = api?.optString("searchQueryParam")?.ifBlank { "query" } ?: "query"
        val pParam = api?.optString("searchPageParam")?.ifBlank { "page" } ?: "page"
        val json = apiGet(path, mapOf(qParam to query, pParam to page.toString())) ?: return emptyList()
        val arr = json.optJSONArray(api?.optString("searchResults")?.ifBlank { "results" } ?: "results")
            ?: return emptyList()
        return (0 until arr.length()).mapNotNull { i -> toApiMedia(arr.optJSONObject(i)) }
    }

    private suspend fun getApiMeta(item: MediaItem): MediaItem {
        val path = api?.optString("detailPath")?.ifBlank { "/anime/{id}" } ?: "/anime/{id}"
        val json = apiGet(path.replace("{id}", item.id)) ?: return item
        val d = (api?.optString("detailData")?.ifBlank { null }?.let { json.optJSONObject(it) }) ?: json
        val title = titleOf(d).ifBlank { item.title }
        val overview = d.optString("description")
            .replace(Regex("<[^>]+>"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .ifBlank { item.overview }
        val genres = d.optJSONArray("genres")
            ?.let { a -> (0 until a.length()).map { a.optString(it) }.filter { it.isNotBlank() } }
            ?: item.genres
        val year = d.optInt("seasonYear", 0).takeIf { it > 0 }
            ?: d.optInt("year", 0).takeIf { it > 0 }
            ?: item.year
        val type = typeOfApi(d).takeIf { it != MediaType.UNKNOWN } ?: item.type
        return item.copy(
            title = title,
            type = type,
            posterUrl = posterOf(d) ?: item.posterUrl,
            year = year,
            overview = overview,
            genres = genres,
            backdropUrl = d.optString("bannerImage").takeIf { it.startsWith("http") } ?: item.backdropUrl,
        )
    }

    private suspend fun getApiEpisodes(item: MediaItem): List<Episode>? {
        val path = api?.optString("episodesPath")?.ifBlank { "/anime/{id}/episodes" } ?: "/anime/{id}/episodes"
        val basePath = path.replace("{id}", item.id)
        val itemsKey = api?.optString("episodesItems")?.ifBlank { "episodes" } ?: "episodes"
        val hasNextKey = api?.optString("episodesHasNext")?.ifBlank { "hasNextPage" } ?: "hasNextPage"
        val pageParam = api?.optString("episodesPageParam")?.ifBlank { "page" } ?: "page"
        val maxPages = api?.optInt("episodesMaxPages", 30) ?: 30
        val numField = api?.optString("episodeNumber")?.ifBlank { "number" } ?: "number"
        val nameField = api?.optString("episodeName")?.ifBlank { "title" } ?: "title"
        val seasonField = api?.optString("episodeSeason")?.ifBlank { null }
        val fixedSeason = api?.optInt("season", 0) ?: 0
        val out = mutableListOf<Episode>()
        var page = 1
        while (page <= maxPages) {
            val json = apiGet(basePath, mapOf(pageParam to page.toString())) ?: break
            val arr = json.optJSONArray(itemsKey) ?: break
            if (arr.length() == 0) break
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val num = o.optInt(numField, 0)
                if (num <= 0) continue
                val season = (seasonField?.let { o.optInt(it, 0) }?.takeIf { it > 0 }
                    ?: fixedSeason.takeIf { it > 0 } ?: 1)
                out += Episode(num, "${item.id}|$num", o.optString(nameField).trim().ifBlank { null }, null, season)
            }
            if (!json.optBoolean(hasNextKey, false)) break
            page++
        }
        return out.distinctBy { it.season to it.number }
            .sortedWith(compareBy({ it.season }, { it.number }))
            .ifEmpty { null }
    }

    private suspend fun getApiStreams(item: MediaItem, episode: Episode?): List<StreamSource> {
        val path = api?.optString("streamsPath")
            ?.ifBlank { "/watch/{id}/episode/{ep}/anineko/{lang}/hd1" }
            ?: "/watch/{id}/episode/{ep}/anineko/{lang}/hd1"
        val basePath = path
            .replace("{id}", item.id)
            .replace("{ep}", (episode?.number ?: 1).toString())
        val langs = api?.optString("streamsLangs")?.ifBlank { "sub,dub" }?.split(",")
            ?.map { it.trim() }?.filter { it.isNotBlank() }
            ?: listOf("sub", "dub")
        val sourcesKey = api?.optString("streamsSources")?.ifBlank { "sources" } ?: "sources"
        val urlField = api?.optString("streamsUrl")?.ifBlank { "url" } ?: "url"
        val qualityField = api?.optString("streamsQuality")?.ifBlank { "quality" } ?: "quality"
        val isM3u8Field = api?.optString("streamsIsM3u8")?.ifBlank { "isM3U8" } ?: "isM3U8"
        val subsKey = api?.optString("streamsSubtitles")?.ifBlank { "subtitles" } ?: "subtitles"
        val subUrlField = api?.optString("streamsSubUrl")?.ifBlank { "url" } ?: "url"
        val subLangField = api?.optString("streamsSubLang")?.ifBlank { "lang" } ?: "lang"
        val hdrsKey = api?.optString("streamsHeaders")?.ifBlank { "headers" } ?: "headers"
        val proxyStreams = api?.optBoolean("proxyStreams", true) ?: true
        val apiHdrs = apiHeaders()
        val out = mutableListOf<StreamSource>()
        for (lang in langs) {
            val json = apiGet(basePath.replace("{lang}", lang)) ?: continue
            val respHdrs = json.optJSONObject(hdrsKey)
            val streamHeaders = if (respHdrs != null) {
                mapOf(
                    "Referer" to respHdrs.optString("Referer"),
                    "Origin" to respHdrs.optString("Origin"),
                    "User-Agent" to (apiHdrs["User-Agent"] ?: ""),
                ).filterValues { it.isNotBlank() }
            } else apiHdrs
            val subs = json.optJSONArray(subsKey)?.let { arr ->
                (0 until arr.length()).mapNotNull { i ->
                    val s = arr.optJSONObject(i) ?: return@mapNotNull null
                    val u = s.optString(subUrlField)
                    if (u.isBlank()) null
                    else SubtitleSource(s.optString(subLangField).ifBlank { lang }, u)
                }
            } ?: emptyList()
            val sources = json.optJSONArray(sourcesKey) ?: continue
            for (i in 0 until sources.length()) {
                val s = sources.optJSONObject(i) ?: continue
                val raw = s.optString(urlField).trim()
                if (raw.isBlank()) continue
                val u = absUrl(raw)
                val quality = s.optString(qualityField).ifBlank { "Auto" }
                val isM3u8 = s.optBoolean(isM3u8Field, u.contains(".m3u8", true))
                val label = lang.replaceFirstChar { it.uppercase() } + " " + quality
                out += StreamSource(label, u, headers = streamHeaders, subtitles = subs, isM3u8 = isM3u8)
                if (proxyStreams && api?.optString("proxy")?.isNotBlank() == true) {
                    val proxyHdrs = mutableMapOf<String, String>()
                    apiHdrs["User-Agent"]?.let { proxyHdrs["User-Agent"] = it }
                    proxyHdrs["Referer"] = base + "/"
                    proxyHdrs["Origin"] = base
                    val proxyUrl = proxyWrap(u, JSONObject(proxyHdrs).toString())
                    out += StreamSource(
                        "$label (proxy)",
                        proxyUrl,
                        headers = proxyHdrs,
                        subtitles = subs,
                        isM3u8 = isM3u8,
                    )
                }
            }
        }
        return out.distinctBy { it.url + "|" + it.name }
    }


    override suspend fun catalogs(): List<CatalogRef> {
        if (isAuto) {
            return if (base.isBlank()) emptyList()
            else listOf(CatalogRef(config.id, MediaType.UNKNOWN, "auto:home", "Home"))
        }
        if (api != null) {
            val arr = api.optJSONArray("catalogs") ?: return emptyList()
            return (0 until arr.length()).mapNotNull { i ->
                val c = arr.optJSONObject(i) ?: return@mapNotNull null
                val t = typeOf(c.optString("type"))
                if (t == MediaType.UNKNOWN) return@mapNotNull null
                CatalogRef(config.id, t, c.optString("id"), c.optString("name").ifBlank { c.optString("id") })
            }
        }
        if (base.isBlank()) return emptyList()
        val out = mutableListOf<CatalogRef>()
        val arr = conf.optJSONArray("catalogs")
        if (arr != null) {
            for (i in 0 until arr.length()) {
                val c = arr.optJSONObject(i) ?: continue
                val t = typeOf(c.optString("type"))
                if (t != MediaType.UNKNOWN) {
                    out += CatalogRef(config.id, t, c.optString("id"), c.optString("name"))
                }
            }
        }
        if (out.isEmpty() && conf.optString("homeUrl").isNotBlank()) {
            out += CatalogRef(config.id, MediaType.UNKNOWN, "home", "Home")
        }
        return out
    }

    override suspend fun getCatalog(ref: CatalogRef, page: Int): List<MediaItem> {
        if (isAuto) return getAutoCatalog(ref, page)
        if (api != null) return getApiCatalog(ref)
        val rules = conf.optJSONObject("search") ?: return emptyList()
        val tpl = conf.optString("catalogUrl").ifBlank { rules.optString("url") }
        if (tpl.isBlank()) return emptyList()
        val url = absUrl(tpl.replace("{page}", page.toString()))
        return scrapeList(url, rules)
    }

    override suspend fun search(query: String, page: Int): List<MediaItem> {
        if (isAuto) return getAutoSearch(query, page)
        if (api != null) return getApiSearch(query, page)
        val rules = conf.optJSONObject("search") ?: return emptyList()
        val tpl = rules.optString("url")
        if (tpl.isBlank()) return emptyList()
        val url = absUrl(
            tpl
                .replace("{query}", java.net.URLEncoder.encode(query, "UTF-8"))
                .replace("{page}", page.toString())
        )
        return scrapeList(url, rules)
    }

    override suspend fun getMeta(item: MediaItem): MediaItem {
        if (isAuto) return getAutoMeta(item)
        if (api != null) return getApiMeta(item)
        val d = conf.optJSONObject("detail") ?: return item
        if (item.id == item.title && !item.id.startsWith("http")) return item
        val html = Http.getString(item.id) ?: return item
        val doc = runCatching { Jsoup.parse(html, item.id) }.getOrNull() ?: return item
        val title = pick(doc, d.optString("title"), null) ?: item.title
        val poster = imgAttr(doc, d.optString("poster"))?.also { recordPosterReferer(it) }
        val overview = pick(doc, d.optString("overview"), null)
        val type = typeOf(d.optString("type"))
        return MediaItem(
            providerId = item.providerId,
            id = item.id,
            title = title,
            type = type,
            posterUrl = poster?.ifBlank { item.posterUrl },
            year = item.year,
            overview = overview?.ifBlank { item.overview },
        )
    }

    override suspend fun getEpisodes(item: MediaItem): List<Episode>? {
        if (item.type == MediaType.MOVIE) return null
        if (isAuto) return getAutoEpisodes(item)
        if (api != null) return getApiEpisodes(item)
        val e = conf.optJSONObject("episodes") ?: return null
        val tpl = e.optString("url")
        if (tpl.isBlank()) return null
        val pageUrl = absUrl(tpl.replace("{href}", item.id))
        val html = Http.getString(pageUrl) ?: return null
        val doc = runCatching { Jsoup.parse(html, pageUrl) }.getOrNull() ?: return null
        val itemSel = e.optString("item")
        if (itemSel.isBlank()) return null
        val hrefSel = e.optString("href").ifBlank { "a" }
        val numSel = e.optString("number").ifBlank { null }
        val nameSel = e.optString("name").ifBlank { null }
        val seasonSel = e.optString("season").ifBlank { null }
        val seasonDefault = e.optInt("seasonDefault", 0)
        val out = mutableListOf<Episode>()
        for (el in doc.select(itemSel)) {
            val href = pickAttr(el, hrefSel, "href") ?: continue
            val number = numSel?.let { pick(el, it, null) }
                ?.let { s -> s.filter { c -> c.isDigit() }.toIntOrNull() }
                ?: (out.size + 1)
            val name = nameSel?.let { pick(el, it, null) }
            val season = seasonSel?.let { pick(el, it, null) }?.filter { c -> c.isDigit() }?.toIntOrNull()
                ?.takeIf { it > 0 } ?: seasonDefault.takeIf { it > 0 } ?: 1
            out += Episode(number, href, name?.ifBlank { null }, null, season)
        }
        return out.sortedWith(compareBy({ it.season }, { it.number }))
            .distinctBy { it.season to it.number }
    }

    override suspend fun getStreams(item: MediaItem, episode: Episode?): List<StreamSource> {
        if (isAuto) return getAutoStreams(item, episode)
        if (api != null) return getApiStreams(item, episode)
        val s = conf.optJSONObject("streams") ?: return emptyList()
        val pageUrl = episode?.id ?: item.id
        val imagesSel = s.optString("images").trim()
        if (imagesSel.isNotEmpty()) return findImages(pageUrl, imagesSel)
        val results = mutableListOf<StreamSource>()
        findStreams(pageUrl, s, results, 0)
        return results.distinctBy { it.url }
    }

    private suspend fun findImages(pageUrl: String, rawSel: String): List<StreamSource> {
        val html = Http.getString(pageUrl) ?: return emptyList()
        val doc = runCatching { Jsoup.parse(html, pageUrl) }.getOrNull() ?: return emptyList()
        val (css, attr) = splitSel(rawSel)
        if (css.isBlank()) return emptyList()
        val out = ArrayList<StreamSource>()
        for (img in doc.select(css)) {
            var u = img.attr("abs:data-src").ifBlank { img.attr("abs:data-lazy-src") }
                .ifBlank { img.attr("abs:data-original") }.ifBlank { null }
            if (u.isNullOrBlank() || u.startsWith("data:")) {
                val a = attr ?: "src"
                u = when {
                    a.equals("text", true) || a.equals("html", true) -> null
                    else -> img.attr(if (a == "src" || a == "href") "abs:$a" else a).ifBlank { null }
                }
            }
            if (u.isNullOrBlank() || u.startsWith("data:")) continue
            out += StreamSource(
                name = "📖 Page " + (out.size + 1),
                url = u,
                headers = mapOf("Referer" to pageUrl, "User-Agent" to Http.UA),
                pageUrl = pageUrl,
            )
        }
        return out.distinctBy { it.url }
    }

    private suspend fun findStreams(
        pageUrl: String,
        s: JSONObject,
        out: MutableList<StreamSource>,
        depth: Int
    ) {
        if (depth > 2) return
        val html = Http.getString(pageUrl) ?: return
        val doc = runCatching { Jsoup.parse(html, pageUrl) }.getOrNull() ?: return

        val videoSel = s.optString("video").ifBlank { "video" }
        for (v in doc.select(videoSel)) {
            val src = v.attr("data-src").ifBlank { v.attr("src") }
            if (src.isNotBlank()) out += StreamSource("Direct", absUrl(src))
        }
        val m3u8Sel = s.optString("m3u8").ifBlank { "source[type*=m3u8]" }
        for (v in doc.select(m3u8Sel)) {
            val src = v.attr("src")
            if (src.isNotBlank()) out += StreamSource("HLS", absUrl(src))
        }
        val iframeSel = s.optString("iframe").ifBlank { "iframe" }
        for (f in doc.select(iframeSel)) {
            val src = f.attr("src")
            if (src.isBlank()) continue
            findStreams(absUrl(src), s, out, depth + 1)
        }
    }

    // ---- Auto-Site Engine (URL-only extensions) -------------------------

    private fun looksBlockedAutoHtml(body: String): Boolean {
        if (body.length <= 500) return true
        val l = body.take(16_000).lowercase()
        return l.contains("just a moment") ||
            l.contains("cf-turnstile") ||
            l.contains("cf-chl") ||
            l.contains("checking your browser") ||
            l.contains("attention required") ||
            l.contains("enable javascript") ||
            l.contains("access denied")
    }

    /** If [requested] redirected to a different host, remember that origin as
     *  this site's base so catalog/search/detail all use the moved domain. */
    private fun recordMovedBase(requested: String, finalUrl: String?) {
        if (finalUrl.isNullOrBlank() || movedBaseOverride != null) return
        val reqHost = runCatching { java.net.URI(requested).host }.getOrNull() ?: return
        val fin = runCatching { java.net.URI(finalUrl) }.getOrNull() ?: return
        val finHost = fin.host ?: return
        if (finHost.equals(reqHost, ignoreCase = true)) return
        movedBaseOverride = buildString {
            append(fin.scheme ?: "https"); append("://"); append(finHost)
            if (fin.port > 0) append(":").append(fin.port)
        }
        com.hikari.app.data.Logs.log("Search", "${config.name} moved $reqHost -> $finHost (using $movedBaseOverride)")
    }

    private suspend fun fetchAutoHtml(
        url: String,
        forceWebView: Boolean = false,
        allowWebView: Boolean = true,
        cacheIf: ((String) -> Boolean)? = null,
    ): String? {
        if (url.isBlank()) return null
        val now = System.currentTimeMillis()
        autoHtmlCache[url]?.let { entry ->
            if (now - entry.ts < 90_000L && (!forceWebView || entry.rendered)) {
                if (cacheIf == null || cacheIf(entry.html)) {
                    return entry.html
                } else {
                    // Never stay stuck on a previously empty/skeleton cached capture when retrying.
                    autoHtmlCache.remove(url, entry)
                }
            }
        }
        val flightKey = "$forceWebView|$url"
        autoHtmlInFlight[flightKey]?.let { existing ->
            return kotlinx.coroutines.withTimeoutOrNull(14_000L) {
                runCatching { existing.await() }.getOrNull()
            }
        }
        val mine = kotlinx.coroutines.CompletableDeferred<String?>()
        val raced = autoHtmlInFlight.putIfAbsent(flightKey, mine)
        if (raced != null) {
            return kotlinx.coroutines.withTimeoutOrNull(14_000L) {
                runCatching { raced.await() }.getOrNull()
            }
        }
        val headers = mapOf(
            "Referer" to (base.ifBlank { url } + "/"),
            "Accept" to "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8",
            "Accept-Language" to "en-US,en;q=0.9",
        )
        var fetched: String? = null
        var wasRendered = forceWebView
        return try {
            fetched = if (forceWebView && allowWebView) {
                wasRendered = true
                com.hikari.app.web.HeadlessCapture.captureRenderedHtml(
                    com.hikari.app.HikariApp.instance,
                    url,
                    timeoutMs = 11_000L,
                )
            } else {
                // Present any WebView-earned cookies (cf_clearance etc.): the
                // quiet client has no Cloudflare interceptor, so without them
                // a challenged site answers the catalog fetch with its wall.
                val withCookies = if (headers.keys.none { it.equals("Cookie", true) }) {
                    val cookie = runCatching { android.webkit.CookieManager.getInstance().getCookie(url) }.getOrNull()
                    if (!cookie.isNullOrBlank()) headers + ("Cookie" to cookie) else headers
                } else headers
                val fetchedPlain = Http.getStringQuietTimedFinal(url, withCookies, timeoutSec = 5)
                if (fetchedPlain != null) recordMovedBase(url, fetchedPlain.second)
                val plain = fetchedPlain?.first?.takeIf { body ->
                    !looksBlockedAutoHtml(body)
                }
                if (plain != null || !allowWebView) {
                    plain
                } else {
                    wasRendered = true
                    com.hikari.app.web.HeadlessCapture.captureRenderedHtml(
                        com.hikari.app.HikariApp.instance,
                        url,
                        timeoutMs = 11_000L,
                    )
                }
            }
            if (!fetched.isNullOrBlank() && (cacheIf == null || cacheIf(fetched))) {
                if (autoHtmlCache.size > 40) autoHtmlCache.clear()
                val prev = autoHtmlCache[url]
                if (prev == null || !prev.rendered || wasRendered) {
                    autoHtmlCache[url] = AutoHtmlEntry(now, wasRendered, fetched)
                }
            }
            fetched
        } finally {
            autoHtmlInFlight.remove(flightKey, mine)
            if (!mine.isCompleted) mine.complete(fetched)
        }
    }

    private fun normalizePageUrl(raw: String, page: Int): String {
        if (page <= 1) return raw
        discoveredNextUrls[page]?.let { return it }
        val clean = raw.trimEnd('/')
        return if ("?" in clean) "$clean&page=$page" else "$clean/?page=$page"
    }

    private fun extractImgUrl(scope: Element, pageUrl: String): String? {
        fun cleanCandidate(raw: String?): String? {
            val v = raw?.trim().orEmpty()
            if (v.isBlank() || v.startsWith("data:", true)) return null
            val abs = resolveLinkUrl(v, pageUrl) ?: return null
            val low = abs.lowercase()
            if (low.endsWith(".svg") || low.endsWith(".gif") ||
                low.contains("blank.gif") || low.contains("placeholder") ||
                low.contains("avatar") || low.contains("/logo") ||
                low.contains("favicon") || low.contains("mediabook") ||
                low.contains("videopreview") || low.contains("thumb_video") ||
                low.contains("rta.") || low.endsWith("/rta.png")
            ) return null
            return abs
        }
        val imgs = scope.select("img")
        for (img in imgs) {
            val attrs = listOf(
                "data-thumb_url", "data-src", "data-original", "data-lazy-src",
                "data-poster", "data-image", "data-thumb", "data-bg", "data-url",
                "data-srcset", "srcset", "src",
            )
            for (a in attrs) {
                var v = img.attr(a).trim()
                if (v.isBlank() || v.startsWith("data:")) continue
                if (a.endsWith("srcset")) {
                    v = v.split(",").firstOrNull()?.trim()?.split(" ")?.firstOrNull().orEmpty()
                }
                cleanCandidate(v)?.let { return it }
            }
        }
        for (vid in scope.select("video[poster], [data-poster], [data-bg], [data-background], [data-background-image]")) {
            val v = vid.attr("poster").ifBlank {
                vid.attr("data-poster")
            }.ifBlank {
                vid.attr("data-bg")
            }.ifBlank {
                vid.attr("data-background")
            }.ifBlank {
                vid.attr("data-background-image")
            }
            cleanCandidate(v)?.let { return it }
        }
        for (bgEl in scope.select("[style*=background]")) {
            val m = Regex("""(?:background-image|background)\s*:[^;]*url\(\s*['"]?([^'")]+)['"]?\s*\)""", RegexOption.IGNORE_CASE)
                .find(bgEl.attr("style"))
            cleanCandidate(m?.groupValues?.get(1))?.let { return it }
        }
        return null
    }

    private fun resolveLinkUrl(raw: String, pageUrl: String): String? {
        val r = raw.trim()
        if (r.isBlank() || r.startsWith("#") || r.startsWith("javascript:", true) || r.startsWith("mailto:", true)) {
            return null
        }
        if (r.startsWith("http://", true) || r.startsWith("https://", true)) return r
        if (r.startsWith("//")) return "https:$r"
        val resolved = runCatching {
            val joinBase = if (r.startsWith("?") || pageUrl.endsWith("/")) pageUrl else "$pageUrl/"
            java.net.URI(joinBase).resolve(r).toString()
        }.getOrNull()
        return resolved?.takeIf { it.startsWith("http://", true) || it.startsWith("https://", true) }
    }

    private fun isBadCardHref(href: String, baseHost: String): Boolean {
        val l = href.lowercase()
        val u = runCatching { java.net.URI(href) }.getOrNull() ?: return true
        val host = u.host?.lowercase()?.removePrefix("www.").orEmpty()
        if (baseHost.isNotBlank() && host.isNotBlank() && host != baseHost && !host.endsWith(".$baseHost") && !baseHost.endsWith(".$host")) {
            return true
        }
        val path = (u.path ?: "/").lowercase()
        if (path == "/" || path.isBlank()) return true
        val skip = listOf(
            "/login", "/signin", "/signup", "/register", "/auth", "/account", "/profile",
            "/privacy", "/terms", "/dmca", "/contact", "/about", "/faq", "/help",
            "/rss", "/feed", "/sitemap", "/wp-login", "/wp-admin", "/cdn-cgi/",
        )
        return skip.any { path.startsWith(it) || l.contains(it) }
    }

    private fun extractAutoCards(html: String, pageUrl: String): List<MediaItem> {
        val doc = runCatching { Jsoup.parse(html, pageUrl) }.getOrNull() ?: return emptyList()
        val baseHost = runCatching { java.net.URI(base).host?.lowercase()?.removePrefix("www.") }.getOrNull().orEmpty()
        discoverHomepageMeta(doc, pageUrl)

        val out = LinkedHashMap<String, MediaItem>()
        fun tryAdd(hrefRaw: String?, container: Element, linkEl: Element?): Boolean {
            val href = resolveLinkUrl(hrefRaw.orEmpty(), pageUrl) ?: return false
            if (isBadCardHref(href, baseHost)) return false
            if (out.containsKey(href)) return false
            val poster = extractImgUrl(container, pageUrl) ?: return false
            recordPosterReferer(poster)
            val ariaTitle = linkEl?.attr("aria-label")?.trim()?.removePrefix("Watch ")?.trim()
                ?.takeIf { it.isNotBlank() }
            val title = (
                container.select("h1, h2, h3, h4, h5, .title, .name, .video-title, [class*=title]")
                    .firstOrNull()?.text()
                    ?: ariaTitle
                    ?: linkEl?.attr("title")?.trim()?.takeIf { it.isNotBlank() }
                    ?: container.selectFirst("img")?.attr("alt")?.trim()?.takeIf { it.isNotBlank() }
                    ?: linkEl?.text()?.trim()?.takeIf { it.length >= 2 }
                    ?: container.selectFirst("p")?.text()?.trim()?.takeIf { it.length >= 2 }
                    ?: container.text()
                )
                .replace(Regex("""\b\d{1,3}:\d{2}(?::\d{2})?\b"""), " ")
                .replace(Regex("""\s+"""), " ")
                .trim()
            if (title.length < 2) return false
            val dur = Regex("""\b(\d{1,3}:\d{2}(?::\d{2})?)\b""").find(container.text())?.groupValues?.get(1)
            out[href] = MediaItem(
                providerId = config.id,
                id = href,
                title = title.take(140),
                type = MediaType.UNKNOWN,
                posterUrl = poster,
                overview = dur?.let { "⏱ $it" },
            )
            return true
        }

        // Prefer content outside global nav/header/footer first.
        val bodyScope = doc.body()?.clone()?.apply {
            select("header, nav, footer, .navbar, .menu, .site-header, .site-footer").remove()
        } ?: doc
        for (a in bodyScope.select("a[href]")) {
            if (a.select("img, video[poster], [style*=background], [data-bg], [data-background], [data-background-image]").isEmpty()) continue
            tryAdd(a.attr("href"), a, a)
            if (out.size >= 32) break
        }
        if (out.size < 4) {
            val mediaHrefRe = Regex("""(?:/u/watch|/watch|/video|/v/|/anime|/movie|/series|/show|/episode|/play|viewkey=)""", RegexOption.IGNORE_CASE)
            val nonMediaHrefRe = Regex("""(?:/profile/|/user/|/model/|/platform/|/category/|/tag/|/genre/)""", RegexOption.IGNORE_CASE)
            val cardSel = ".community-video-card, article, .item, .card, .video, .video-item, .movie, .post, .thumb, [class*=card], [class*=video], [class*=item], li"
            for (card in bodyScope.select(cardSel)) {
                val links = card.select("a[href]").sortedBy { a ->
                    val h = a.attr("href")
                    when {
                        mediaHrefRe.containsMatchIn(h) -> 0
                        nonMediaHrefRe.containsMatchIn(h) -> 2
                        else -> 1
                    }
                }
                for (link in links) {
                    if (tryAdd(link.attr("href"), card, link)) break
                }
                if (out.size >= 32) break
            }
        }
        return out.values.toList()
    }

    private fun discoverHomepageMeta(doc: Document, pageUrl: String) {
        if (discoveredSearchTpl == null) {
            for (form in doc.select("form")) {
                val input = form.select("input[type=search], input[type=text], input[name=s], input[name=q], input[name=query], input[name=keyword]")
                    .firstOrNull() ?: continue
                val param = input.attr("name").trim().ifBlank { continue }
                val action = resolveLinkUrl(form.attr("action").ifBlank { pageUrl }, pageUrl) ?: pageUrl
                val sep = if ("?" in action) "&" else "?"
                discoveredSearchTpl = "$action$sep$param={query}"
                break
            }
        }
        val pageMap = HashMap<Int, String>(discoveredNextUrls)
        for (a in doc.select("a[href]")) {
            val text = a.text().trim()
            val num = text.toIntOrNull()
            if (num != null && num in 2..20) {
                resolveLinkUrl(a.attr("href"), pageUrl)?.let { pageMap[num] = it }
            }
        }
        if (pageMap.isNotEmpty()) discoveredNextUrls = pageMap
    }

    private suspend fun getAutoCatalog(ref: CatalogRef, page: Int): List<MediaItem> {
        val root = (base.ifBlank { config.url }).trimEnd('/') + "/"
        val url = normalizePageUrl(root, page)
        val negKey = config.id + "|" + page
        val emptyUntil = emptyCatalogUntil[negKey] ?: 0L
        if (System.currentTimeMillis() < emptyUntil) return emptyList()
        val hasCards: (String) -> Boolean = { h -> extractAutoCards(h, url).isNotEmpty() }
        val html = fetchAutoHtml(url, forceWebView = autoRenderHome, cacheIf = hasCards) ?: run {
            emptyCatalogUntil[negKey] = System.currentTimeMillis() + 600_000L
            return emptyList()
        }
        var cards = extractAutoCards(html, url)
        if (cards.size < 3 && !autoRenderHome) {
            val rendered = fetchAutoHtml(url, forceWebView = true, cacheIf = hasCards)
            if (!rendered.isNullOrBlank()) {
                val renderedCards = extractAutoCards(rendered, url)
                if (renderedCards.size > cards.size) cards = renderedCards
            }
        }
        if (cards.isEmpty()) {
            emptyCatalogUntil[negKey] = System.currentTimeMillis() + 600_000L
        } else {
            emptyCatalogUntil.remove(negKey)
        }
        return cards
    }

    private suspend fun getAutoSearch(query: String, page: Int): List<MediaItem> {
        val qRaw = query.trim()
        if (qRaw.isBlank()) return emptyList()
        val q = enc(qRaw)
        val root = (base.ifBlank { config.url }).trimEnd('/')
        if (discoveredSearchTpl == null) {
            fetchAutoHtml("$root/", forceWebView = autoRenderHome)?.let { html ->
                runCatching { Jsoup.parse(html, "$root/") }.getOrNull()?.let { discoverHomepageMeta(it, "$root/") }
            }
        }
        val candidates = buildList {
            discoveredSearchTpl?.let { add(it.replace("{query}", q)) }
            add("$root/?s=$q")
            add("$root/search?q=$q")
            add("$root/search/$q")
            add("$root/search?keyword=$q")
        }.distinct()
        for (tplUrl in candidates) {
            val target = if (page > 1) normalizePageUrl(tplUrl, page) else tplUrl
            val hasCards: (String) -> Boolean = { h -> extractAutoCards(h, target).isNotEmpty() }
            val html = fetchAutoHtml(target, forceWebView = autoRenderHome, cacheIf = hasCards) ?: continue
            var cards = extractAutoCards(html, target)
            if (cards.size < 2 && !autoRenderHome) {
                val rendered = fetchAutoHtml(target, forceWebView = true, cacheIf = hasCards)
                if (!rendered.isNullOrBlank()) {
                    val renderedCards = extractAutoCards(rendered, target)
                    if (renderedCards.size > cards.size) cards = renderedCards
                }
            }
            if (cards.isNotEmpty()) return cards
        }
        return emptyList()
    }

    private fun looksSingleVideoUrl(url: String): Boolean {
        val l = url.lowercase()
        return l.contains("view_video.php") || l.contains("viewkey=") ||
            Regex("""/v/[a-z0-9_-]{4,}""", RegexOption.IGNORE_CASE).containsMatchIn(l)
    }

    private fun hasSpaMarkers(html: String): Boolean {
        val l = html.lowercase()
        return l.contains("id=\"__next\"") || l.contains("id='__next'") ||
            l.contains("id=\"root\"") || l.contains("id='root'") ||
            l.contains("id=\"app\"") || l.contains("id='app'") ||
            l.contains("__next_data__") || l.contains("type=\"module\"") ||
            l.contains("/_next/") || l.contains("/assets/index-") ||
            l.contains("wire:id") || l.contains("livewire") || l.contains("__nuxt") ||
            l.length < 6_000
    }

    private suspend fun getAutoMeta(item: MediaItem): MediaItem {
        val pageUrl = if (item.id.startsWith("http", true)) item.id else absUrl(item.id)
        var html = fetchAutoHtml(pageUrl, forceWebView = false)
        var doc = html?.let { runCatching { Jsoup.parse(it, pageUrl) }.getOrNull() }
        var eps = doc?.let { parseAutoEpisodes(it, pageUrl) }.orEmpty()
        val seriesLikePath = pageUrl.contains("/watch/", true) ||
            pageUrl.contains("/anime/", true) ||
            pageUrl.contains("/series/", true) ||
            pageUrl.contains("/show/", true) ||
            pageUrl.contains("/drama/", true)
        if (eps.isEmpty() && !looksSingleVideoUrl(pageUrl) && (html == null || hasSpaMarkers(html) || seriesLikePath)) {
            val rendered = fetchAutoHtml(pageUrl, forceWebView = true)
            if (!rendered.isNullOrBlank()) {
                html = rendered
                doc = runCatching { Jsoup.parse(rendered, pageUrl) }.getOrNull()
                if (doc != null) eps = parseAutoEpisodes(doc, pageUrl)
            }
        }
        val d = doc ?: return item.copy(type = if (looksSingleVideoUrl(pageUrl)) MediaType.MOVIE else MediaType.UNKNOWN)
        val ogTitle = d.selectFirst("meta[property=og:title]")?.attr("content")?.trim()
        val h1 = d.selectFirst("h1")?.text()?.trim()
        val title = h1?.takeIf { it.length in 2..140 }
            ?: ogTitle?.takeIf { it.length in 2..140 }
            ?: item.title
        val ogImg = d.selectFirst("meta[property=og:image]")?.attr("content")?.trim()
            ?.let { resolveLinkUrl(it, pageUrl) }
            ?.also { recordPosterReferer(it) }
        val desc = d.selectFirst("meta[property=og:description], meta[name=description]")?.attr("content")?.trim()
        val resolvedType = when {
            eps.size >= 2 -> MediaType.SERIES
            looksSingleVideoUrl(pageUrl) -> MediaType.MOVIE
            eps.size == 1 -> MediaType.SERIES
            else -> MediaType.MOVIE
        }
        return item.copy(
            title = title,
            type = resolvedType,
            posterUrl = ogImg?.takeIf { it.isNotBlank() } ?: item.posterUrl,
            overview = desc?.takeIf { it.isNotBlank() } ?: item.overview,
        )
    }

    private fun cleanEpTitle(raw: String, epNum: Int): String {
        val compact = raw.replace(Regex("""\s+"""), " ").trim()
        if (compact.isBlank()) return "Episode $epNum"
        val stripped = compact
            .replace(Regex("""^(?:ep\.?|episode|e)\s*#?0*$epNum(?:\s*[-:·.]\s*|\s+)""", RegexOption.IGNORE_CASE), "")
            .trim()
        return when {
            stripped.length in 2..90 -> stripped
            compact.length in 2..90 -> compact
            else -> "Episode $epNum"
        }
    }

    private fun parseAutoEpisodes(doc: Document, pageUrl: String): List<Episode> {
        val baseClean = pageUrl.substringBefore("#hikari-ep=").trim()
        val baseHost = runCatching { java.net.URI(base).host?.lowercase()?.removePrefix("www.") }.getOrNull().orEmpty()
        val epMap = LinkedHashMap<Int, Episode>()
        val scope = doc.body()?.clone()?.apply {
            select("header, nav, footer, .navbar, .site-header, .site-footer").remove()
        } ?: doc

        // Strategy 1: Explicit episode <a[href]> links (classic + SPA ?ep= / /ep- / /watch/ cards).
        val epBadgeRe = Regex("""(?:^|\b)(?:ep\.?|episode)\s*#?0*(\d{1,4})(?:\b|$)""", RegexOption.IGNORE_CASE)
        val hrefEpRe = Regex("""(?:[?&](?:ep|episode|e|num)=|/ep(?:isode)?[-_/]?|[-_]episode[-_])(\d{1,4})\b""", RegexOption.IGNORE_CASE)
        val epContainers = scope.select(".episodes, .episode-list, #episodes, [class*=episode], [class*=Episode], [id*=episode], [id*=Episode], [class*=ep-list]")
        val candidateAnchors = if (epContainers.isNotEmpty()) {
            epContainers.select("a[href]").ifEmpty { scope.select("a[href]") }
        } else {
            scope.select("a[href]")
        }
        for (a in candidateAnchors) {
            val href = resolveLinkUrl(a.attr("href"), baseClean) ?: continue
            if (isBadCardHref(href, baseHost)) continue
            val txt = a.text().trim()
            val mHref = hrefEpRe.find(href)
            val mText = epBadgeRe.find(txt)
            val dataNum = a.attr("data-number").ifBlank { a.attr("data-ep") }.ifBlank { a.attr("data-episode") }
                .trim().toIntOrNull()
            val insideEpContainer = a.parents().any {
                val c = (it.className() + " " + it.id()).lowercase()
                c.contains("episode") || c.contains("ep-list") || c.contains("episodes")
            }
            val num = dataNum
                ?: mHref?.groupValues?.getOrNull(1)?.toIntOrNull()
                ?: mText?.groupValues?.getOrNull(1)?.toIntOrNull()
                ?: if (insideEpContainer) Regex("""^\s*0*(\d{1,4})\b""").find(txt)?.groupValues?.getOrNull(1)?.toIntOrNull() else null
            if (num == null || num <= 0 || num > 3000) continue
            epMap.putIfAbsent(num, Episode(num, href, cleanEpTitle(txt, num), null, 1))
        }
        if (epMap.size >= 2) return epMap.values.sortedBy { it.number }

        // Strategy 2: Embedded Next.js / SPA hydration JSON scripts with episode lists.
        epMap.clear()
        val jsonEpRe = Regex("""["'](?:number|ep|episode|episodeNum)["']\s*:\s*(\d{1,4})[^}]{0,220}?["'](?:title|name)["']\s*:\s*["']([^"']{1,100})["']""")
        for (sc in doc.select("script")) {
            val raw = sc.data()
            if (raw.length < 40 || (!raw.contains("episode", true) && !raw.contains("\"number\"", true))) continue
            for (m in jsonEpRe.findAll(raw.take(250_000))) {
                val num = m.groupValues[1].toIntOrNull() ?: continue
                if (num !in 1..3000) continue
                val title = m.groupValues[2].replace("\\\"", "\"").trim()
                epMap.putIfAbsent(num, Episode(num, "$baseClean#hikari-ep=$num", title.ifBlank { "Episode $num" }, null, 1))
            }
            if (epMap.size >= 2) return epMap.values.sortedBy { it.number }
        }

        // Strategy 3: Interactive SPA cards / buttons with NO <a href> (e.g. Miruro EP 5 / EP 6 cards).
        epMap.clear()
        val clickables = scope.select("[data-episode], [data-ep], [data-number], button, [role=button], [class*=episode], [class*=Episode], [class*=ep-], div[class*=cursor-pointer], li")
        for (el in clickables) {
            val txt = el.text().trim()
            if (txt.isEmpty() || txt.length > 260) continue
            val dataNum = el.attr("data-number").ifBlank { el.attr("data-ep") }.ifBlank { el.attr("data-episode") }
                .trim().toIntOrNull()
            val badgeNum = epBadgeRe.find(txt)?.groupValues?.getOrNull(1)?.toIntOrNull()
            val num = dataNum ?: badgeNum ?: continue
            if (num !in 1..3000) continue
            // Avoid matching giant wrapper containers that hold multiple episode cards inside.
            if (el.select("[data-ep], [data-episode], [data-number]").size > 1) continue
            val epMatchCount = epBadgeRe.findAll(txt).take(3).count()
            if (epMatchCount > 1) continue
            val innerHref = el.selectFirst("a[href]")?.attr("href")?.let { resolveLinkUrl(it, baseClean) }
                ?.takeIf { !isBadCardHref(it, baseHost) }
            val epId = innerHref ?: "$baseClean#hikari-ep=$num"
            val heading = el.selectFirst("h1,h2,h3,h4,h5,.title,[class*=title],[class*=Title]")?.text()?.trim().orEmpty()
            val title = cleanEpTitle(heading.ifBlank { txt }, num)
            epMap.putIfAbsent(num, Episode(num, epId, title, null, 1))
        }
        if (epMap.size >= 1) return epMap.values.sortedBy { it.number }

        // Strategy 4: Class-agnostic React/Tailwind SPA episode badges (e.g. `EP 5` inside div cards).
        val leafEpRe = Regex("""^\s*(?:ep\.?|episode)\s*#?0*(\d{1,4})\b.*$""", RegexOption.IGNORE_CASE)
        for (leaf in scope.select("span, div, p, strong, b, button, a, li")) {
            if (leaf.childrenSize() > 2) continue
            val ownTxt = leaf.text().trim()
            if (ownTxt.isEmpty() || ownTxt.length > 48) continue
            val m = leafEpRe.find(ownTxt) ?: continue
            val num = m.groupValues[1].toIntOrNull() ?: continue
            if (num !in 1..3000) continue
            var card: Element = leaf
            for (step in 0 until 3) {
                val p = card.parent() ?: break
                if (p.tagName().equals("body", true) || p.text().length > 320) break
                val matchesInParent = epBadgeRe.findAll(p.text()).take(2).count()
                if (matchesInParent > 1) break
                card = p
            }
            val innerHref = card.selectFirst("a[href]")?.attr("href")?.let { resolveLinkUrl(it, baseClean) }
                ?.takeIf { !isBadCardHref(it, baseHost) }
            val epId = innerHref ?: "$baseClean#hikari-ep=$num"
            val heading = card.selectFirst("h1,h2,h3,h4,h5,.title,[class*=title],[class*=Title]")?.text()?.trim().orEmpty()
            val title = cleanEpTitle(heading.ifBlank { card.text() }, num)
            epMap.putIfAbsent(num, Episode(num, epId, title, null, 1))
        }
        return if (epMap.isNotEmpty()) epMap.values.sortedBy { it.number } else emptyList()
    }

    private suspend fun getAutoEpisodes(item: MediaItem): List<Episode>? {
        val pageUrl = (if (item.id.startsWith("http", true)) item.id else absUrl(item.id))
            .substringBefore("#hikari-ep=")
        var html = fetchAutoHtml(pageUrl, forceWebView = false, allowWebView = true)
        var doc = html?.let { runCatching { Jsoup.parse(it, pageUrl) }.getOrNull() }
        var eps = doc?.let { parseAutoEpisodes(it, pageUrl) }.orEmpty()
        if (eps.isEmpty() && !looksSingleVideoUrl(pageUrl) && (html == null || hasSpaMarkers(html))) {
            val rendered = fetchAutoHtml(pageUrl, forceWebView = true, allowWebView = true)
            if (!rendered.isNullOrBlank()) {
                doc = runCatching { Jsoup.parse(rendered, pageUrl) }.getOrNull()
                if (doc != null) eps = parseAutoEpisodes(doc, pageUrl)
            }
        }
        return if (eps.isNotEmpty()) eps else null
    }

    private suspend fun getAutoStreams(item: MediaItem, episode: Episode?): List<StreamSource> {
        val pageUrl = (episode?.id ?: item.id).let {
            if (it.startsWith("http", true)) it else absUrl(it)
        }
        // Interactive SPA episode clicks (#hikari-ep=5) MUST execute inside HeadlessCapture
        // so React clicks episode 5 and sniffs episode 5's own stream instead of episode 1.
        if (pageUrl.contains("#hikari-ep=")) return emptyList()
        val pageHost = runCatching { java.net.URI(pageUrl).host?.lowercase() }.getOrNull()
        // 1. Reuse already-fetched HTML first so known direct/HLS URLs play without opening a WebView.
        val cachedHtml = autoHtmlCache[pageUrl]?.html
        if (!cachedHtml.isNullOrBlank()) {
            val extracted = runCatching {
                com.hikari.app.web.PrismMediaExtractor.extractFromHtml(cachedHtml, pageUrl, pageUrl)
            }.getOrNull()
            val direct = extracted?.items.orEmpty()
                .filter { m ->
                    (m.kind == com.hikari.app.web.PrismMediaExtractor.MediaKind.HLS ||
                        m.kind == com.hikari.app.web.PrismMediaExtractor.MediaKind.DASH ||
                        m.kind == com.hikari.app.web.PrismMediaExtractor.MediaKind.VIDEO) &&
                        !com.hikari.app.web.PrismMediaExtractor.isHtmlPageUrl(m.url) &&
                        !com.hikari.app.web.PrismMediaExtractor.looksLikeAdMedia(m.url, pageHost) &&
                        (m.size == null || m.size >= com.hikari.app.web.PrismMediaExtractor.MIN_VIDEO_MEDIA_BYTES)
                }
                .map { m ->
                    val qTag = m.quality?.let { " $it" }.orEmpty()
                    StreamSource(
                        name = "${config.name} · ${if (m.kind == com.hikari.app.web.PrismMediaExtractor.MediaKind.HLS) "HLS" else "Video"}$qTag",
                        url = m.url,
                        headers = m.headers,
                        subtitles = extracted?.subtitles.orEmpty(),
                        isM3u8 = m.kind == com.hikari.app.web.PrismMediaExtractor.MediaKind.HLS,
                        isMpd = m.kind == com.hikari.app.web.PrismMediaExtractor.MediaKind.DASH,
                        provider = config.type.groupLabel,
                        providerId = config.id,
                        providerName = config.name,
                        pageUrl = pageUrl,
                    )
                }
            if (direct.isNotEmpty()) return direct
        }
        // 2. Fast static FallbackResolver; if empty, ContentRepository runs HeadlessCapture sniffing.
        return runCatching {
            com.hikari.app.cs3.FallbackResolver.resolve(pageUrl)
        }.getOrDefault(emptyList())
            .filter {
                !it.externalUrl &&
                    it.url.isNotBlank() &&
                    !com.hikari.app.web.PrismMediaExtractor.isHtmlPageUrl(it.url) &&
                    !com.hikari.app.web.PrismMediaExtractor.looksLikeAdMedia(it.url, pageHost)
            }
            .map { s ->
                val cleanLabel = s.name.ifBlank { "Stream" }
                s.copy(
                    name = if (cleanLabel.startsWith(config.name, true)) cleanLabel else "${config.name} · $cleanLabel",
                    provider = config.type.groupLabel,
                    providerId = config.id,
                    providerName = config.name,
                    pageUrl = pageUrl,
                )
            }
    }
}
