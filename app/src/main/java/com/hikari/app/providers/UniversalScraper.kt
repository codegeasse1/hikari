package com.hikari.app.providers

import com.hikari.app.data.CatalogRef
import com.hikari.app.data.Episode
import com.hikari.app.data.Logs
import com.hikari.app.data.MediaItem
import com.hikari.app.data.MediaType
import com.hikari.app.data.ProviderConfig
import com.hikari.app.data.ProviderType
import com.hikari.app.data.StreamSource
import com.hikari.app.data.SubtitleSource
import com.hikari.app.net.Http
import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import org.json.JSONObject
import com.hikari.app.universal.MediaType as UMediaType
import com.hikari.app.universal.StreamFormat as UStreamFormat
import com.hikari.app.universal.UniversalDeps
import com.hikari.app.universal.UniversalScraperSite
import com.hikari.app.universal.UniversalScraperSiteJson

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

        private val chapterPagesCache = object : LinkedHashMap<String, Pair<Long, List<StreamSource>>>(32, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Pair<Long, List<StreamSource>>>?) = size > 48
        }
        private val inflightChapters = java.util.concurrent.ConcurrentHashMap<String, kotlinx.coroutines.CompletableDeferred<List<StreamSource>>>()
        private const val CHAPTER_PAGES_TTL_MS = 2L * 60_000L

        private val liveInstances = java.util.Collections.newSetFromMap(
            java.util.WeakHashMap<UniversalScraper, Boolean>()
        )

        /** Drop in-memory catalog caches (and chapter page memos on deep trim). */
        fun trimMemory(deep: Boolean) {
            val snapshot = synchronized(liveInstances) { liveInstances.toList() }
            for (inst in snapshot) inst.catalogCache.clear()
            if (deep) synchronized(chapterPagesCache) { chapterPagesCache.clear() }
        }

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

        /** Infers "manga" or "novel" for universal sites whose saved config didn't
         *  record `uKind` yet (e.g. comix.li / mangafire.to added as auto sites). */
        fun inferredKindOf(hostOrUrl: String, name: String = ""): String {
            val s = (hostOrUrl + " " + name).lowercase()
            if (s.contains("anime") || s.contains("donghua") || s.contains("movie") ||
                s.contains("film") || s.contains("kdrama") || s.contains("drama")
            ) return ""
            if (listOf(
                    "manga", "manhwa", "manhua", "comic", "comix", "comick",
                    "webtoon", "toongod", "toonily", "bato.to", "bato.si", "asura",
                    "reaperscans", "flamecomics", "mangatoto", "mangapark",
                    "mangadex", "mangakakalot", "manganato", "mangasee", "manga4life",
                    "mgeko", "weebcentral", "kagane", "manhuaus", "manhuafast",
                    "manhwaclan", "harimanga", "kunmanga", "zinmanga", "aquamanga",
                ).any { s.contains(it) }
            ) return "manga"
            if (listOf("lightnovel", "webnovel", "novelfire", "royalroad", "wuxiaworld")
                    .any { s.contains(it) }
            ) return "novel"
            return ""
        }

        private fun isMangaItemUrl(url: String): Boolean {
            val u = url.lowercase()
            if (u.contains("/anime/") || u.contains("/episode/") || u.contains("/movie/") || u.contains("/watch/")) {
                return false
            }
            return u.contains("/manga/") || u.contains("/manhwa/") || u.contains("/manhua/") ||
                u.contains("/comic/") || u.contains("/webtoon/") ||
                Regex("""(?i)comix\.[a-z]+/title/""").containsMatchIn(u)
        }

        /** Universal-site content kind chosen by the user or inferred:
         *  "manga", "novel", or "" (video). An explicit saved "video"
         *  prevents inferredKindOf() from overriding the user's choice. */
        fun universalKind(config: ProviderConfig): String {
            val raw = com.hikari.app.data.CloneHosts.effectiveExtra(config) ?: return ""
            val saved = runCatching { JSONObject(raw).optString("uKind") }.getOrDefault("").trim().lowercase()
            if (saved == "video") return ""
            if (saved == "manga" || saved == "novel") return saved
            val uSiteHint = runCatching {
                JSONObject(raw).optJSONObject("uSite")?.optString("mediaTypeHint")
            }.getOrNull().orEmpty().trim().uppercase()
            if (uSiteHint == "MANGA") return "manga"
            if (uSiteHint == "NOVEL") return "novel"
            val baseUrl = runCatching { JSONObject(raw).optString("baseUrl") }.getOrDefault(config.url)
            return inferredKindOf(baseUrl.ifBlank { config.url }, config.name)
        }

        fun isUniversalManga(config: ProviderConfig): Boolean = universalKind(config) == "manga"

        fun isUniversalNovel(config: ProviderConfig): Boolean = universalKind(config) == "novel"

        fun isUniversalRead(config: ProviderConfig): Boolean = isUniversalManga(config) || isUniversalNovel(config)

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
    private val api = conf.optJSONObject("api")
    private val base: String get() = movedBaseOverride ?: (conf.optString("baseUrl").ifBlank { config.url }).trimEnd('/')
    private var homeJson: JSONObject? = null
    /** Learned moved domain: when the configured host redirects to a new one
     *  (.farm -> .institute), every later fetch uses the new origin instead
     *  of re-discovering it (and 403ing) on every pick. */
    @Volatile
    private var movedBaseOverride: String? = null
    /** Empty-catalog negative cache: a provider that produced no rows stays
     *  empty for 10 minutes of picks instead of refetching every few seconds. */
    @Volatile
    private var learnedUniversalSite: UniversalScraperSite? = null
    /** Play target learned from loadDetails (first episode dataUrl /
     *  playDataUrl). Movies have no episode argument at stream time, so
     *  this carries the engine-resolved watch URL into getAutoStreams —
     *  the same target the upstream player hands its resolver. */
    @Volatile
    private var learnedPlayTarget: String? = null
    /** "manga"/"novel" for universal sites detected as reading material;
     *  "" = video (every pre-existing auto site). */
    private val uKind: String get() = universalKind(config)
    private val isMangaKind: Boolean get() = uKind == "manga"
    private val isNovelKind: Boolean get() = uKind == "novel"
    private val isMangaFireSite: Boolean
        get() = com.hikari.app.manga.MangaFireV2Client.isMangaFire(base, config.name)
    private val isReadKind: Boolean get() = isMangaKind || isNovelKind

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
            com.hikari.app.cs3.Cs3MainApiProvider.recordHostReferer(host, ref)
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
            if (base.isBlank()) return emptyList()
            return if (isReadKind) {
                listOf(
                    CatalogRef(config.id, MediaType.SERIES, "manga:popular", "Popular", uKind),
                    CatalogRef(config.id, MediaType.SERIES, "manga:latest", "Latest", uKind),
                )
            } else {
                listOf(CatalogRef(config.id, MediaType.UNKNOWN, "auto:home", "Home"))
            }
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

    private val catalogCache = java.util.concurrent.ConcurrentHashMap<String, Pair<Long, List<MediaItem>>>()
    private val CATALOG_CACHE_TTL_MS = 5L * 60_000L

    init {
        synchronized(liveInstances) { liveInstances.add(this) }
    }

    private fun cleanMangaBadgeTitle(raw: String): String {
        var s = raw.trim()
        s = s.replace(Regex("""^(?:Manhua|Manhwa|Manga|Comic|Webtoon|Novel|One-?shot)\s+""", RegexOption.IGNORE_CASE), "")
        s = s.replace(Regex("""^Ch(?:apter)?\.?\s*\d+(?:\.\d+)?(?:\s*\d+\s*(?:s|sec|m|min|h|hr|hrs|d|day|days|w|wk|mo|yr)s?\s*ago)?\s*""", RegexOption.IGNORE_CASE), "")
        s = s.replace(Regex("""^\d+\s*(?:s|sec|m|min|h|hr|hrs|d|day|days|w|wk|mo|yr)s?\s*ago\s*""", RegexOption.IGNORE_CASE), "")
        return s.trim().ifBlank { raw.trim() }
    }

    override suspend fun getCatalog(ref: CatalogRef, page: Int): List<MediaItem> {
        val cKey = "${config.id}|${ref.id}|$page"
        val now = System.currentTimeMillis()
        catalogCache[cKey]?.let { (at, cached) ->
            if (now - at < CATALOG_CACHE_TTL_MS && cached.isNotEmpty()) return cached
        }
        val items = when {
            isMangaFireSite -> {
                val mfRes = runCatching {
                    com.hikari.app.manga.MangaFireV2Client.fetchCatalog(
                        providerId = config.id,
                        providerName = config.name,
                        baseUrl = base,
                        lang = config.lang,
                        latest = ref.id.contains("latest", ignoreCase = true),
                        page = page,
                    )
                }
                mfRes.exceptionOrNull()?.let { if (it is kotlinx.coroutines.CancellationException) throw it }
                mfRes.getOrNull()?.takeIf { it.isNotEmpty() } ?: when {
                    isAuto -> getAutoCatalog(ref, page)
                    api != null -> getApiCatalog(ref)
                    else -> {
                        val rules = conf.optJSONObject("search") ?: return emptyList()
                        val tpl = conf.optString("catalogUrl").ifBlank { rules.optString("url") }
                        if (tpl.isBlank()) return emptyList()
                        scrapeList(absUrl(tpl.replace("{page}", page.toString())), rules)
                    }
                }
            }
            isAuto -> getAutoCatalog(ref, page)
            api != null -> getApiCatalog(ref)
            else -> {
                val rules = conf.optJSONObject("search") ?: return emptyList()
                val tpl = conf.optString("catalogUrl").ifBlank { rules.optString("url") }
                if (tpl.isBlank()) return emptyList()
                scrapeList(absUrl(tpl.replace("{page}", page.toString())), rules)
            }
        }.let { list ->
            if (isReadKind) list.map { it.copy(title = cleanMangaBadgeTitle(it.title)) } else list
        }
        if (items.isNotEmpty()) {
            if (catalogCache.size > 48) catalogCache.clear()
            catalogCache[cKey] = now to items
        }
        return items
    }

    override suspend fun search(query: String, page: Int): List<MediaItem> {
        if (isMangaFireSite) {
            val mfRes = runCatching {
                com.hikari.app.manga.MangaFireV2Client.search(
                    providerId = config.id,
                    providerName = config.name,
                    baseUrl = base,
                    lang = config.lang,
                    query = query,
                    page = page,
                )
            }
            mfRes.exceptionOrNull()?.let { if (it is kotlinx.coroutines.CancellationException) throw it }
            mfRes.getOrNull()?.let { return it }
        }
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
        if (isMangaFireSite) {
            val mfRes = runCatching {
                com.hikari.app.manga.MangaFireV2Client.fetchDetails(
                    item = item,
                    providerName = config.name,
                    baseUrl = base,
                    lang = config.lang,
                )
            }
            mfRes.exceptionOrNull()?.let { if (it is kotlinx.coroutines.CancellationException) throw it }
            mfRes.getOrNull()?.let { return it.meta }
        }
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
        if (isMangaFireSite) {
            val mfRes = runCatching {
                com.hikari.app.manga.MangaFireV2Client.fetchChapters(
                    item = item,
                    providerName = config.name,
                    baseUrl = base,
                    lang = config.lang,
                )
            }
            mfRes.exceptionOrNull()?.let { if (it is kotlinx.coroutines.CancellationException) throw it }
            mfRes.getOrNull()?.takeIf { it.isNotEmpty() }?.let { return it }
        }
        val raw = when {
            isAuto -> getAutoEpisodes(item)
            api != null -> getApiEpisodes(item)
            else -> null
        }
        if (raw != null) {
            if (item.type == MediaType.MOVIE && raw.size < 2) return null
            return raw.takeIf { it.isNotEmpty() }
        }
        if (isAuto || api != null) return null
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
        val sorted = out.sortedWith(compareBy({ it.season }, { it.number }))
            .distinctBy { it.season to it.number }
        if (item.type == MediaType.MOVIE && sorted.size < 2) return null
        return sorted.takeIf { it.isNotEmpty() }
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

    // ---- Auto-Site Engine (universal heuristic scraper) -------------------
    // URL-only extensions run on the universal heuristic stack: catalogue
    // rows, search, details/episodes and the all-server stream resolver
    // (headless WebView sniffing + site playback extraction + stream
    // verification), mirroring the upstream universal-scraper pipeline
    // one to one. The site learned at add time travels in the config extra
    // as "uSite"; older auto sites without it are inspected lazily on
    // first use and cached for the process.

    private fun embeddedUniversalSite(): UniversalScraperSite? =
        conf.optJSONObject("uSite")?.let {
            runCatching { UniversalScraperSiteJson.fromJson(it) }.getOrNull()
        }

    private fun baseUniversalSite(): UniversalScraperSite = UniversalScraperSite(
        id = config.id,
        name = config.name,
        baseUrl = (movedBaseOverride ?: base).trimEnd('/'),
        iconUrl = config.iconUrl,
        mediaTypeHint = UMediaType.MOVIE,
        customHeaders = emptyMap(),
    )

    private suspend fun universalSite(): UniversalScraperSite {
        embeddedUniversalSite()?.let { return it }
        learnedUniversalSite?.let { return it }
        val site = baseUniversalSite()
        val learned = runCatching {
            UniversalDeps.engine.inspectSite(site.baseUrl, site.customHeaders).site
        }.getOrNull()
        return (learned ?: site).also { learnedUniversalSite = it }
    }

    private fun uTypeOf(t: UMediaType): MediaType = when (t) {
        UMediaType.MOVIE -> MediaType.MOVIE
        UMediaType.TV_SERIES, UMediaType.ANIME, UMediaType.OVA,
        UMediaType.CARTOON, UMediaType.DOCUMENTARY -> MediaType.SERIES
        else -> MediaType.UNKNOWN
    }

    private fun toAutoMediaItem(s: com.hikari.app.universal.MediaSummary, rawType: String = ""): MediaItem {
        s.posterUrl?.also { recordPosterReferer(it) }
        val resolvedRawType = when {
            rawType.isNotBlank() -> rawType
            isReadKind -> uKind
            isMangaItemUrl(s.url) -> "manga"
            else -> ""
        }
        return MediaItem(
            providerId = config.id,
            id = s.url.ifBlank { s.id },
            title = s.title,
            type = if (resolvedRawType == "manga" || resolvedRawType == "novel") MediaType.SERIES else uTypeOf(s.type),
            posterUrl = s.posterUrl?.ifBlank { null },
            year = s.year,
            genres = s.genres,
            backdropUrl = s.backdropUrl,
            rating = s.rating,
            quality = s.qualityLabel,
            rawType = resolvedRawType,
        )
    }

    private suspend fun getAutoCatalog(ref: CatalogRef, page: Int): List<MediaItem> {
        if (isReadKind) return getReadCatalog(ref, page)
        if (base.isBlank()) return emptyList()
        val site = universalSite()
        val rows = runCatching { UniversalDeps.engine.scrapeCatalog(site, page) }
            .getOrDefault(emptyList())
        return rows.flatMap { it.items }.distinctBy { it.url }.map { toAutoMediaItem(it) }
    }

    private suspend fun getAutoSearch(query: String, page: Int): List<MediaItem> {
        if (isReadKind) return getReadSearch(query, page)
        if (base.isBlank() || query.isBlank()) return emptyList()
        val site = universalSite()
        val results = runCatching { UniversalDeps.engine.search(site, query, page) }
            .getOrDefault(emptyList())
        return results.map { toAutoMediaItem(it) }
    }

    private suspend fun getAutoMeta(item: MediaItem): MediaItem {
        val pageUrl = if (item.id.startsWith("http", true)) item.id else absUrl(item.id)
        val site = universalSite()
        val details = runCatching { UniversalDeps.engine.loadDetails(site, pageUrl) }.getOrNull()
            ?: return item
        (details.episodes.firstOrNull()?.dataUrl ?: details.playDataUrl)
            ?.takeIf { it.isNotBlank() }
            ?.let { learnedPlayTarget = it }
        details.posterUrl?.also { recordPosterReferer(it) }
        val type = when {
            isReadKind -> MediaType.SERIES
            details.episodes.size >= 2 -> MediaType.SERIES
            else -> uTypeOf(details.type).takeIf { it != MediaType.UNKNOWN } ?: item.type
        }
        return item.copy(
            title = details.title.ifBlank { item.title },
            type = type,
            rawType = if (isReadKind) uKind else item.rawType,
            posterUrl = details.posterUrl?.ifBlank { null } ?: item.posterUrl,
            year = details.year ?: item.year,
            overview = details.plot?.ifBlank { null } ?: item.overview,
            genres = details.tags.ifEmpty { item.genres },
            backdropUrl = details.backdropUrl?.ifBlank { null } ?: item.backdropUrl,
            rating = details.rating ?: item.rating,
        )
    }

    private suspend fun getAutoEpisodes(item: MediaItem): List<Episode>? {
        val pageUrl = (if (item.id.startsWith("http", true)) item.id else absUrl(item.id))
            .substringBefore("#hikari-ep=")
        val site = universalSite()
        val details = runCatching { UniversalDeps.engine.loadDetails(site, pageUrl) }.getOrNull()
            ?: return null
        if (details.episodes.isEmpty()) return null
        (details.episodes.firstOrNull()?.dataUrl ?: details.playDataUrl)
            ?.takeIf { it.isNotBlank() }
            ?.let { learnedPlayTarget = it }
        if (isReadKind) return mangaEpisodesOf(item, details.episodes)
        return details.episodes.map { ep ->
            Episode(
                number = ep.episodeNumber ?: 1,
                id = ep.dataUrl,
                name = ep.name?.ifBlank { null },
                image = ep.posterUrl,
                season = ep.season ?: 1,
                overview = ep.description,
                rating = ep.rating,
                runtime = ep.runtimeMinutes,
            )
        }.distinctBy { it.season to it.number }
            .sortedWith(compareBy({ it.season }, { it.number }))
    }

    // ---- Manga/novel universal sites: shelves, chapters, pages/text ----
    // Same screens as native manga extensions: items carry rawType
    // "manga"/"novel" (the routing key), episodes are chapters, and streams
    // are the chapter's page images (manga) or its text (novel).

    private suspend fun getReadCatalog(ref: CatalogRef, page: Int): List<MediaItem> {
        if (base.isBlank()) return emptyList()
        val site = universalSite()
        val rows = runCatching { UniversalDeps.engine.scrapeCatalog(site, page) }
            .getOrDefault(emptyList())
        return rows.flatMap { it.items }.distinctBy { it.url }
            .map { toAutoMediaItem(it, uKind).copy(type = MediaType.SERIES) }
    }

    private suspend fun getReadSearch(query: String, page: Int): List<MediaItem> {
        if (base.isBlank() || query.isBlank()) return emptyList()
        val site = universalSite()
        val results = runCatching { UniversalDeps.engine.search(site, query, page) }
            .getOrDefault(emptyList())
        return results.map { toAutoMediaItem(it, uKind).copy(type = MediaType.SERIES) }
    }

    private val strictChapterUrlRe = Regex("""(?i)/chapter[-_/](\d+(?:\.\d+)?)(?:[/?#]|$)""")
    private val chapterFloatRe = Regex("""(?i)\b(?:chapter|chap|ch|episode|ep)\.?\s*[-_/ #]*(\d+(?:\.\d+)?)\b""")
    private val chapterNameExtraRe = Regex("""(?i)(?:^|\s)#(\d+(?:\.\d+)?)\b|^\s*(\d+(?:\.\d+)?)\s*(?:[-–—:.]|$)""")

    private fun parseChapterFloat(name: String?, url: String, fallback: Int): Float {
        fun clean(v: Float?): Float? = v?.takeIf { it.isFinite() && it >= 0f }
        // Prefer the explicit chapter label over URL digits so sites with numeric
        // upload IDs in `/chapter/<id>` never scramble chapter order.
        if (!name.isNullOrBlank()) {
            clean(chapterFloatRe.find(name)?.groupValues?.getOrNull(1)?.toFloatOrNull())?.let { return it }
            chapterNameExtraRe.find(name)?.let { m ->
                clean(m.groupValues[1].ifBlank { m.groupValues[2] }.toFloatOrNull())
            }?.let { return it }
        }
        clean(strictChapterUrlRe.find(url)?.groupValues?.getOrNull(1)?.toFloatOrNull())?.let { return it }
        if (!name.isNullOrBlank()) {
            clean(Regex("""(\d+(?:\.\d+)?)""").find(name)?.groupValues?.getOrNull(1)?.toFloatOrNull())?.let { return it }
        }
        clean(chapterFloatRe.find(url)?.groupValues?.getOrNull(1)?.toFloatOrNull())?.let { return it }
        return fallback.toFloat().takeIf { it.isFinite() } ?: 0f
    }

    /** Progressive chapter loader for manga/novel detail screens: emits Page 1
     *  chapters immediately and updates live as pagination pages finish. */
    suspend fun getMangaEpisodesStreaming(
        item: MediaItem,
        onChaptersUpdate: (List<Episode>) -> Unit,
    ): List<Episode>? {
        if (isMangaFireSite) {
            val mfRes = runCatching {
                com.hikari.app.manga.MangaFireV2Client.fetchChapters(
                    item = item,
                    providerName = config.name,
                    baseUrl = base,
                    lang = config.lang,
                )
            }
            mfRes.exceptionOrNull()?.let { if (it is kotlinx.coroutines.CancellationException) throw it }
            mfRes.getOrNull()?.takeIf { it.isNotEmpty() }?.let { eps ->
                runCatching { onChaptersUpdate(eps) }
                return eps
            }
        }
        if (!isAuto) return getEpisodes(item)
        val pageUrl = (if (item.id.startsWith("http", true)) item.id else absUrl(item.id))
            .substringBefore("#hikari-ep=")
        val site = universalSite()
        val details = runCatching {
            UniversalDeps.engine.loadDetails(site, pageUrl) { partial ->
                if (isReadKind && partial.isNotEmpty()) {
                    val mapped = mangaEpisodesOf(item, partial)
                    if (mapped.isNotEmpty()) runCatching { onChaptersUpdate(mapped) }
                }
            }
        }.getOrNull() ?: return null
        if (details.episodes.isEmpty()) return null
        (details.episodes.firstOrNull()?.dataUrl ?: details.playDataUrl)
            ?.takeIf { it.isNotBlank() }
            ?.let { learnedPlayTarget = it }
        return if (isReadKind) mangaEpisodesOf(item, details.episodes) else getAutoEpisodes(item)
    }

    private fun mangaEpisodesOf(
        item: MediaItem,
        eps: List<com.hikari.app.universal.Episode>,
    ): List<Episode> {
        val raw = eps.mapIndexed { idx, ep ->
            val chNum = parseChapterFloat(ep.name, ep.dataUrl, ep.episodeNumber ?: (idx + 1))
            chNum to Episode(
                number = chNum.toInt().coerceAtLeast(0),
                id = ep.dataUrl,
                name = ep.name?.ifBlank { null },
                image = ep.posterUrl,
                season = ep.season ?: 1,
                overview = ep.description,
                rating = ep.rating,
                runtime = ep.runtimeMinutes,
            )
        }
        // Sort distinct chapters cleanly; only collapse duplicate scanlator uploads
        // when one entry carries volume noise ("Vol.") for the same chapter number.
        val dedupedList = raw
            .filter { it.second.id.isNotBlank() }
            .groupBy { "CH:${"%.4f".format(java.util.Locale.US, it.first)}" }
            .values
            .flatMap { group ->
                if (group.size <= 1) group
                else if (group.any { it.second.name.orEmpty().contains("vol.", true) } &&
                    group.any { !it.second.name.orEmpty().contains("vol.", true) }
                ) {
                    listOf(group.first { !it.second.name.orEmpty().contains("vol.", true) })
                } else {
                    group.distinctBy { it.second.id }
                }
            }
        val deduped = dedupedList
            .sortedWith(compareBy({ it.second.season }, { it.first }, { it.second.id }))
        val out = deduped.map { it.second }
        runCatching {
            com.hikari.app.manga.MangaStore.putChapters(
                item.providerId.ifBlank { config.id } + "|" + item.id,
                deduped.map { (chNum, ch) ->
                    com.hikari.app.manga.MangaChapter(
                        url = ch.id,
                        name = ch.name.orEmpty(),
                        number = chNum,
                        dateUpload = 0L,
                        scanlator = null,
                    )
                },
            )
        }
        Logs.log("Universal", "manga chapters for ${item.title}: ${out.size} ($uKind)")
        return out
    }

    private fun extractThemeImagesFast(html: String, chapterUrl: String, poster: String): List<String> {
        if (html.length < 400) return emptyList()
        fun cleanImg(raw: String): String? {
            val u = raw.replace("\\/", "/").trim()
            if (!u.startsWith("http", true)) return null
            val low = u.lowercase()
            if (poster.isNotBlank() && u == poster) return null
            if (listOf("logo", "avatar", "banner", "favicon", "sponsor", "doubleclick", "googlesyndication", "statcounter", "histats", "thumb").any { low.contains(it) }) return null
            val path = low.substringBefore('?').substringBefore('#')
            if (low.contains("/api/") || (low.contains("/chapters/") && !Regex("""\.(?:jpe?g|png|webp|avif)$""").containsMatchIn(path))) return null
            if (Regex("""\.(?:m?js|css|html?|json|xml|svg|ico|woff2?|ttf|eot|php)$""").containsMatchIn(path)) return null
            return u
        }
        // 1) MangaReader / MangaStream: ts_reader.run({ ..., "images": ["..."] })
        if (html.contains("ts_reader.run", ignoreCase = true)) {
            val arrMatch = Regex("""ts_reader\.run\s*\(\s*\{.*?"images"\s*:\s*(\[.*?\])""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)).find(html)
            val arrStr = arrMatch?.groupValues?.getOrNull(1)
            if (!arrStr.isNullOrBlank()) {
                val parsed = runCatching {
                    val ja = org.json.JSONArray(arrStr)
                    (0 until ja.length()).mapNotNull { cleanImg(ja.optString(it)) }.distinct()
                }.getOrDefault(emptyList())
                if (parsed.size >= 2) {
                    Logs.log("Universal", "manga theme fast-path (ts_reader.run): ${parsed.size} imgs")
                    return parsed
                }
            }
        }
        // 2) Next.js __NEXT_DATA__ or inline JSON images array
        if (html.contains("__NEXT_DATA__", false) || (html.contains("\"images\"", true) && html.contains("chapter", true))) {
            val nextImgs = LinkedHashSet<String>()
            val imgRe = Regex("""https?:\\?/\\?/[^"'\s<>\\]+?\.(?:jpe?g|png|webp|avif)(?:\?[^"'\s<>\\]*)?""", RegexOption.IGNORE_CASE)
            val nextBlock = Regex("""<script[^>]+id="__NEXT_DATA__"[^>]*>(.*?)</script>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)).find(html)?.groupValues?.getOrNull(1)
            if (!nextBlock.isNullOrBlank()) {
                for (m in imgRe.findAll(nextBlock)) cleanImg(m.value)?.let { nextImgs.add(it) }
                if (nextImgs.size >= 3) {
                    Logs.log("Universal", "manga theme fast-path (__NEXT_DATA__): ${nextImgs.size} imgs")
                    return nextImgs.toList()
                }
            }
        }
        // 3) Madara WordPress (.reading-content .page-break img / data-src)
        if (html.contains("reading-content", true) || html.contains("wp-manga", true)) {
            val doc = runCatching { Jsoup.parse(html, chapterUrl) }.getOrNull()
            if (doc != null) {
                val madara = doc.select(".reading-content .page-break img, .reading-content img, .page-break img")
                    .mapNotNull { el ->
                        val raw = el.attr("abs:data-src").ifBlank { el.attr("abs:data-lazy-src") }
                            .ifBlank { el.attr("abs:data-original") }
                            .ifBlank { el.attr("data-src") }
                            .ifBlank { el.attr("data-lazy-src") }
                            .ifBlank { el.attr("data-original") }
                            .ifBlank { el.attr("abs:src") }
                            .ifBlank { el.attr("src") }
                        cleanImg(raw)
                    }.distinct()
                if (madara.size >= 2) {
                    Logs.log("Universal", "manga theme fast-path (Madara): ${madara.size} imgs")
                    return madara
                }
            }
        }
        return emptyList()
    }

    private suspend fun chapterHtmlPair(
        chapterUrl: String,
        site: com.hikari.app.universal.UniversalScraperSite,
        onReaderImagesUpdate: ((List<String>) -> Unit)? = null,
    ): Pair<String, Boolean> {
        // Fast path: try lightweight HTTP first (with Referer). If static HTML already
        // contains real chapter page images (>= 3) or a known CMS theme payload, skip WebView completely!
        val fastHdr = LinkedHashMap<String, String>(site.customHeaders)
        if (fastHdr.keys.none { it.equals("Referer", true) } && site.baseUrl.isNotBlank()) {
            fastHdr["Referer"] = site.baseUrl.trimEnd('/') + "/"
        }
        val fastHtml = runCatching { Http.getString(chapterUrl, fastHdr) }.getOrNull().orEmpty()
        if (fastHtml.length > 1_200) {
            if (fastHtml.contains("ts_reader.run", true) || fastHtml.contains("__NEXT_DATA__", false) ||
                fastHtml.contains("reading-content", true)
            ) {
                val themeCount = extractThemeImagesFast(fastHtml, chapterUrl, "").size
                if (themeCount >= 2) {
                    return fastHtml to false
                }
            }
            val fastDoc = runCatching { Jsoup.parse(fastHtml, chapterUrl) }.getOrNull()
            val fastImgCount = fastDoc?.select(
                ".reading-content img, #chapter-content img, .chapter-content img, " +
                    ".rpage-page img, .page-break img, .read-content img, " +
                    ".entry-content img, img[data-src], img[data-lazy-src], img[data-original]",
            )?.size ?: 0
            if (fastImgCount >= 3) {
                Logs.log("Universal", "manga fast HTTP hit ($fastImgCount imgs) — skipped WebView for ${chapterUrl.take(70)}")
                return fastHtml to false
            }
        }
        val rendered = runCatching {
            UniversalDeps.webViewSniffer.renderDomHtml(
                targetUrl = chapterUrl,
                referer = site.baseUrl,
                customHeaders = site.customHeaders,
                timeoutMs = 15_000L,
                scrollRounds = 0,
                allowImages = true,
                awaitReaderImages = true,
                onReaderImagesUpdate = onReaderImagesUpdate,
            )
        }.getOrNull()
        if (!rendered?.html.isNullOrBlank()) return rendered!!.html to true
        return fastHtml to true
    }

    private suspend fun chapterHtml(
        chapterUrl: String,
        site: com.hikari.app.universal.UniversalScraperSite,
        onReaderImagesUpdate: ((List<String>) -> Unit)? = null,
    ): String = chapterHtmlPair(chapterUrl, site, onReaderImagesUpdate).first

    /** Progressive manga reader page loader: emits newly discovered image URLs
     *  live as the WebView harvests them so Page 1 renders immediately instead
     *  of blocking behind the loading spinner until the entire chapter finishes. */
    suspend fun getMangaChapterPagesStreaming(
        item: MediaItem,
        episode: Episode?,
        onPagesUpdate: (List<StreamSource>) -> Unit,
    ): List<StreamSource> {
        val chapter = episode ?: return emptyList()
        if (isMangaFireSite && com.hikari.app.manga.MangaFireV2Client.isV2ChapterId(chapter.id)) {
            val mfRes = runCatching {
                com.hikari.app.manga.MangaFireV2Client.fetchPages(
                    chapter = chapter,
                    providerId = config.id,
                    providerName = config.name,
                    providerGroupLabel = config.type.groupLabel,
                    baseUrl = base,
                    lang = config.lang,
                )
            }
            mfRes.exceptionOrNull()?.let { if (it is kotlinx.coroutines.CancellationException) throw it }
            mfRes.getOrNull()?.takeIf { it.isNotEmpty() }?.let { pages ->
                runCatching { onPagesUpdate(pages) }
                return pages
            }
            return emptyList()
        }
        val chapterUrl = if (chapter.id.startsWith("http", true)) chapter.id else absUrl(chapter.id)
        val headers = mapOf("Referer" to chapterUrl, "User-Agent" to Http.UA)
        val poster = item.posterUrl?.trim().orEmpty()
        return getMangaChapterPagesInternal(item, episode) { rawUrls ->
            val clean = rawUrls.asSequence()
                .map { it.trim() }
                .filter { u ->
                    if (!u.startsWith("http")) return@filter false
                    if (poster.isNotBlank() && u == poster) return@filter false
                    val low = u.lowercase()
                    val path = low.substringBefore('?').substringBefore('#')
                    val hasImgExt = path.endsWith(".jpg") || path.endsWith(".jpeg") ||
                        path.endsWith(".png") || path.endsWith(".webp") || path.endsWith(".avif")
                    // Block JSON API endpoints like comix.li/api/v1/chapters/11582900 (HTTP 403!)
                    if (low.contains("/api/") || (low.contains("/chapters/") && !hasImgExt)) return@filter false
                    if (Regex("""\.(?:m?js|css|html?|json|xml|svg|ico|woff2?|ttf|eot|php)$""").containsMatchIn(path)) return@filter false
                    if (listOf("whos.amung.us", "histats", "statcounter", "google-analytics", "googletagmanager", "doubleclick", "googlesyndication", "adsbygoogle", "popads", "exoclick", "adsterra", "banner", "logo", "avatar", "favicon").any { low.contains(it) }) return@filter false
                    true
                }
                .distinct()
                .mapIndexed { i, u ->
                    StreamSource(
                        name = "Page ${i + 1}",
                        url = u,
                        headers = headers,
                        pageUrl = chapterUrl,
                        provider = config.type.groupLabel,
                        providerId = config.id,
                        providerName = config.name,
                    )
                }.toList()
            if (clean.isNotEmpty()) runCatching { onPagesUpdate(clean) }
        }
    }

    private suspend fun getMangaChapterPages(item: MediaItem, episode: Episode?): List<StreamSource> =
        getMangaChapterPagesInternal(item, episode, null)

    private suspend fun getMangaChapterPagesInternal(
        item: MediaItem,
        episode: Episode?,
        onReaderImagesUpdate: ((List<String>) -> Unit)?,
    ): List<StreamSource> {
        val chapter = episode ?: return emptyList()
        if (isMangaFireSite && com.hikari.app.manga.MangaFireV2Client.isV2ChapterId(chapter.id)) {
            val mfRes = runCatching {
                com.hikari.app.manga.MangaFireV2Client.fetchPages(
                    chapter = chapter,
                    providerId = config.id,
                    providerName = config.name,
                    providerGroupLabel = config.type.groupLabel,
                    baseUrl = base,
                    lang = config.lang,
                )
            }
            mfRes.exceptionOrNull()?.let { if (it is kotlinx.coroutines.CancellationException) throw it }
            mfRes.getOrNull()?.takeIf { it.isNotEmpty() }?.let { pages ->
                onReaderImagesUpdate?.invoke(pages.map { it.url })
                return pages
            }
            return emptyList()
        }
        val chapterUrl = if (chapter.id.startsWith("http", true)) chapter.id else absUrl(chapter.id)
        val cacheKey = chapterUrl.substringBefore('#').trimEnd('/')
        val nowMs = System.currentTimeMillis()
        synchronized(chapterPagesCache) {
            chapterPagesCache[cacheKey]?.takeIf { nowMs - it.first < CHAPTER_PAGES_TTL_MS && it.second.isNotEmpty() }?.let { cached ->
                onReaderImagesUpdate?.invoke(cached.second.map { it.url })
                return cached.second
            }
        }
        // Single-flight deduplication: prevents reader + prefetch + retry from spawning 3 parallel WebViews for the same chapter!
        val waiter = kotlinx.coroutines.CompletableDeferred<List<StreamSource>>()
        val existingFlight = inflightChapters.putIfAbsent(cacheKey, waiter)
        if (existingFlight != null) {
            val shared = existingFlight.await()
            if (shared.isNotEmpty()) onReaderImagesUpdate?.invoke(shared.map { it.url })
            return shared
        }
        val result: List<StreamSource> = try {
            getMangaChapterPagesWork(item, chapterUrl, onReaderImagesUpdate)
        } catch (t: Throwable) {
            waiter.completeExceptionally(t)
            inflightChapters.remove(cacheKey, waiter)
            throw t
        }
        if (result.isNotEmpty()) {
            synchronized(chapterPagesCache) {
                chapterPagesCache[cacheKey] = System.currentTimeMillis() to result
            }
        }
        waiter.complete(result)
        inflightChapters.remove(cacheKey, waiter)
        return result
    }

    private suspend fun getMangaChapterPagesWork(
        item: MediaItem,
        chapterUrl: String,
        onReaderImagesUpdate: ((List<String>) -> Unit)?,
    ): List<StreamSource> {
        val site = universalSite()
        val (html, usedWebView) = chapterHtmlPair(chapterUrl, site, onReaderImagesUpdate)
        val poster = item.posterUrl?.trim().orEmpty()
        // Theme fast-paths (ts_reader.run, __NEXT_DATA__, Madara) — returns instantly with zero WebView!
        if (!usedWebView) {
            val themeUrls = extractThemeImagesFast(html, chapterUrl, poster)
            if (themeUrls.size >= 2) {
                val headers = mapOf("Referer" to chapterUrl, "User-Agent" to Http.UA)
                return themeUrls.mapIndexed { i, u ->
                    StreamSource(
                        name = "Page ${i + 1}",
                        url = u,
                        headers = headers,
                        pageUrl = chapterUrl,
                        provider = config.type.groupLabel,
                        providerId = config.id,
                        providerName = config.name,
                    )
                }
            }
        }
        if (html.isBlank()) {
            Logs.log("Universal", "manga pages: empty chapter html $chapterUrl")
            return emptyList()
        }
        val doc = runCatching { Jsoup.parse(html, chapterUrl) }.getOrNull() ?: return emptyList()
        // Real chapter pages live in one reading container; everything
        // outside it is chrome (logos, related thumbs) and ads. The old
        // whole-page grab returned ad banners as "pages" whenever the
        // lazy-loaded real pages hadn't materialised in the DOM yet.
        // Prefer the first scoped selector that yields real pages, and
        // filter ad/network banners out of every tier.
        fun isTrackerOrJunkUrl(u: String): Boolean {
            val low = u.lowercase()
            val badHostsAndTokens = listOf(
                "whos.amung.us", "amung.us", "histats", "statcounter",
                "google-analytics", "googletagmanager", "cloudflareinsights",
                "mc.yandex", "yandex.ru/metrika", "facebook.com/tr", "connect.facebook",
                "doubleclick", "googlesyndication", "adsbygoogle", "amazon-adsystem",
                "propellerads", "popads", "exoclick", "trafficjunky", "adsterra",
                "gotaku", "adhub", "bidvertiser", "scorecardresearch", "hotjar",
                "clarity.ms", "onesignal", "sentry.io", "disqus", "gravatar",
                "wp-emoji", "twemoji",
                "banner", "logo", "avatar", "sponsor", "favicon",
            )
            if (badHostsAndTokens.any { low.contains(it) }) return true
            val pathOnly = low.substringBefore('?').substringBefore('#')
            if (listOf(
                    "/pingjs", "/ping", "/beacon", "/collect", "/pixel",
                    "/analytics", "/counter", "/ads/", "/advert", "/tracker",
                ).any { pathOnly.contains(it) }
            ) return true
            if (Regex("""\.(?:m?js|css|html?|json|xml|svg|ico|woff2?|ttf|eot|php)(\?|$)""")
                    .containsMatchIn(pathOnly)
            ) return true
            return false
        }

        // Fast path: progressively harvested network/DOM chapter images from virtualised readers (e.g. comix.li)
        val harvestedEls = doc.select("img[data-hikari-harvested='1']")
        if (harvestedEls.isNotEmpty()) {
            val hUrls = harvestedEls.mapNotNull { it.attr("abs:src").ifBlank { it.attr("src") }.trim().takeIf { u -> u.startsWith("http") } }
                .filterNot { isTrackerOrJunkUrl(it) }
                .filterNot { poster.isNotBlank() && it == poster }
                .distinct()
            val hasRealImageExt = hUrls.any { u ->
                val p = u.lowercase().substringBefore('?').substringBefore('#')
                p.endsWith(".jpg") || p.endsWith(".jpeg") || p.endsWith(".png") ||
                    p.endsWith(".webp") || p.endsWith(".avif")
            }
            // Never let 1–2 stray non-image/tracker URLs hijack the real chapter selector path
            if (hUrls.isNotEmpty() && (hasRealImageExt || hUrls.size >= 3)) {
                Logs.log("Universal", "manga pages ${chapterUrl.take(80)}: ${hUrls.size} image(s) via (progressive/fetch harvest)")
                val headers = mapOf("Referer" to chapterUrl, "User-Agent" to Http.UA)
                return hUrls.mapIndexed { i, u ->
                    StreamSource(
                        name = "Page ${i + 1}",
                        url = u,
                        headers = headers,
                        pageUrl = chapterUrl,
                        provider = config.type.groupLabel,
                        providerId = config.id,
                        providerName = config.name,
                    )
                }
            }
        }
        // Fallback: parse embedded JSON image arrays in inline <script> blocks (Next.js / SPA readers like comix.li)
        run {
            val scriptImgRegex = Regex("""https?:\\?/\\?/[^"'\s<>\\]+?\.(?:jpe?g|png|webp|avif)(?:\?[^"'\s<>\\]*)?""", RegexOption.IGNORE_CASE)
            val scriptUrls = LinkedHashSet<String>()
            for (sc in doc.select("script")) {
                val data = sc.data()
                if (data.length < 40) continue
                if (!data.contains("chapter", true) && !data.contains("pages", true) &&
                    !data.contains("images", true) && !data.contains("__NEXT_DATA__", false)
                ) continue
                for (m in scriptImgRegex.findAll(data)) {
                    val u = m.value.replace("\\/", "/").trim()
                    val low = u.lowercase()
                    if (isTrackerOrJunkUrl(u) || low.contains("thumb") || low.contains("cover")) continue
                    if (poster.isNotBlank() && u == poster) continue
                    scriptUrls.add(u)
                }
            }
            if (scriptUrls.size >= 3) {
                Logs.log("Universal", "manga pages ${chapterUrl.take(80)}: ${scriptUrls.size} image(s) via (inline script JSON)")
                val headers = mapOf("Referer" to chapterUrl, "User-Agent" to Http.UA)
                return scriptUrls.toList().mapIndexed { i, u ->
                    StreamSource(
                        name = "Page ${i + 1}",
                        url = u,
                        headers = headers,
                        pageUrl = chapterUrl,
                        provider = config.type.groupLabel,
                        providerId = config.id,
                        providerName = config.name,
                    )
                }
            }
        }
        val scopedSelectors = listOf(
            // Comix (and similar SPA readers): pages are lazy-loaded <img>
            // elements inside the virtualised rpage strip.
            ".rpage-page__img", ".rpage-page img", "img.rpage-page__img",
            ".rpage-main__inner img", ".rpage-main img",
            ".reading-content .page-break img", ".reading-content img",
            "#chapter-content img", ".chapter-content img",
            ".entry-content .page-break img", ".entry-content img",
            ".read-content img", ".manga-content img", ".comic-content img",
            ".reader-content img", ".page-break img",
            "[class*='chapter'] img", "[class*='reader'] img",
            "[class*='comic'] img", "[class*='manga'] img",
            "article img", "main img"
        )
        fun isAdImage(img: org.jsoup.nodes.Element, u: String): Boolean {
            if (isTrackerOrJunkUrl(u)) return true
            val low = u.lowercase()
            val pathOnly = low.substringBefore('?')
            if (pathOnly.contains("/ads/") || pathOnly.contains("banner") ||
                pathOnly.contains("advert")
            ) return true
            var anc: org.jsoup.nodes.Element? = img
            var hops = 0
            while (anc != null && hops < 5) {
                val cls = (anc.className() + " " + anc.id()).lowercase()
                val tokens = cls.split(Regex("[^a-z0-9]+"))
                if (tokens.any {
                        it in setOf("ad", "ads", "banner", "sponsor", "advert", "advertisement") ||
                            it.startsWith("ad-") || it.endsWith("-ad")
                    } || cls.contains("google_ads") || cls.contains("adsbygoogle")
                ) return true
                anc = anc.parent()
                hops++
            }
            val w = img.attr("width").toIntOrNull() ?: 0
            val h = img.attr("height").toIntOrNull() ?: 0
            // Classic banner shape: wide and short. Real manga pages are
            // tall — never in doubt when both dimensions are declared.
            if (w >= 300 && h in 1..200 && w > h * 2) return true
            return false
        }
        fun collect(scope: org.jsoup.select.Elements, requireImageExt: Boolean): List<String> {
            val seenLocal = HashSet<String>()
            val outLocal = ArrayList<String>()
            for (img in scope) {
                var u = img.attr("abs:data-src").ifBlank { img.attr("abs:data-lazy-src") }
                    .ifBlank { img.attr("abs:data-original") }.ifBlank { img.attr("abs:data-url") }
                    .ifBlank { img.attr("abs:data-full") }
                    .ifBlank { img.attr("abs:src") }.trim()
                if (!u.startsWith("http")) {
                    val srcset = img.attr("abs:srcset").ifBlank { img.attr("abs:data-srcset") }
                    if (srcset.isNotBlank()) {
                        u = srcset.substringBefore(',').trim().substringBefore(' ').trim()
                    }
                }
                if (!u.startsWith("http")) continue
                val low = u.lowercase().substringBefore('?')
                val looksImage = low.endsWith(".jpg") || low.endsWith(".jpeg") ||
                    low.endsWith(".png") || low.endsWith(".webp") || low.endsWith(".avif")
                val clsAlt = (img.className() + " " + img.id() + " " + img.attr("alt")).lowercase()
                val readerShaped = Regex("""(page|chapter|comic|manga|reader|rpage|webtoon)""")
                    .containsMatchIn(clsAlt)
                if (requireImageExt && !looksImage && !readerShaped) continue
                if (!looksImage && !readerShaped &&
                    Regex("""\.(js|css|html?|json|svg)(\?|#|$)""").containsMatchIn(low)
                ) continue
                if (poster.isNotBlank() && u == poster) continue
                val namePart = low.substringAfterLast('/')
                if (namePart.contains("logo") || namePart.contains("avatar") ||
                    namePart.contains("icon")
                ) continue
                if (isAdImage(img, u)) continue
                if (seenLocal.add(u)) outLocal.add(u)
            }
            return outLocal
        }
        val totalImgs = doc.select("img").size
        var imgs: List<String> = emptyList()
        var usedSelector = "(whole page filtered)"
        for (sel in scopedSelectors) {
            val scoped = collect(doc.select(sel), requireImageExt = false)
            if (scoped.size >= 3) {
                imgs = scoped
                usedSelector = sel
                break
            }
            if (scoped.isNotEmpty() && imgs.isEmpty()) {
                imgs = scoped
                usedSelector = sel
            }
        }
        if (imgs.size < 3) {
            val whole = collect(doc.select("img"), requireImageExt = true)
            if (whole.size > imgs.size) {
                imgs = whole
                usedSelector = "(whole page filtered)"
            }
        }
        if (imgs.isEmpty() && totalImgs > 0) {
            val sample = doc.select("img").take(6).joinToString(" | ") { im ->
                val s = im.attr("abs:src").ifBlank { im.attr("src") }.take(120)
                "${im.className().take(30)}@$s"
            }
            Logs.log("Universal", "manga pages no usable img: $sample")
        }
        Logs.log("Universal", "manga pages ${chapterUrl.take(80)}: ${imgs.size} image(s) via $usedSelector totalImgs=$totalImgs htmlLen=${html.length}")
        val headers = mapOf("Referer" to chapterUrl, "User-Agent" to Http.UA)
        return imgs.mapIndexed { i, u ->
            StreamSource(
                name = "Page ${i + 1}",
                url = u,
                headers = headers,
                pageUrl = chapterUrl,
                provider = config.type.groupLabel,
                providerId = config.id,
                providerName = config.name,
            )
        }
    }

    private suspend fun getNovelChapterText(item: MediaItem, episode: Episode?): List<StreamSource> {
        val chapter = episode ?: return emptyList()
        val chapterUrl = if (chapter.id.startsWith("http", true)) chapter.id else absUrl(chapter.id)
        val site = universalSite()
        val html = chapterHtml(chapterUrl, site)
        if (html.isBlank()) return emptyList()
        val doc = runCatching { Jsoup.parse(html, chapterUrl) }.getOrNull() ?: return emptyList()
        doc.select("script, style, noscript, nav, footer, header").remove()
        val container = doc.selectFirst("article, main, .reading-content, .chapter-content, #chapter-content, .entry-content")
        val paras = (container ?: doc.body() ?: doc)
            .select("p").map { it.text().trim() }.filter { it.length >= 20 }
        val text = paras.joinToString("\n\n")
        Logs.log("Universal", "novel chapter ${chapter.name} chars=${text.length}")
        if (text.isBlank()) return emptyList()
        return listOf(
            StreamSource(
                name = chapter.name ?: "Chapter",
                url = "",
                text = text,
                pageUrl = chapterUrl,
                provider = config.type.groupLabel,
                providerId = config.id,
                providerName = config.name,
            )
        )
    }

    private suspend fun getAutoStreams(item: MediaItem, episode: Episode?): List<StreamSource> {
        val rawTarget = (episode?.id ?: item.id).lowercase()
        val looksChapterUrl = Regex("""(?:/chapter[-_/]\d+|-\d+-chapter-|/ch[-_/]?\d+)""").containsMatchIn(rawTarget)
        if (isReadKind || item.rawType == "manga" || item.rawType == "novel" || looksChapterUrl) {
            return if (isNovelKind || item.rawType == "novel") getNovelChapterText(item, episode)
            else getMangaChapterPages(item, episode)
        }
        var target = (episode?.id ?: item.id).let {
            if (it.startsWith("http", true)) it else absUrl(it)
        }
        if (episode == null) {
            // Upstream parity: movies play through loadDetails' resolved
            // target (first episode dataUrl / playDataUrl — the Watch-Now
            // page), not the bare catalogue URL: the server embeds live on
            // the play page, not on the details page.
            val viaDetails = learnedPlayTarget?.takeIf { it.isNotBlank() } ?: runCatching {
                val pageUrl0 = if (item.id.startsWith("http", true)) item.id else absUrl(item.id)
                val d = UniversalDeps.engine.loadDetails(
                    universalSite(), pageUrl0.substringBefore("#hikari-ep=")
                )
                (d.episodes.firstOrNull()?.dataUrl ?: d.playDataUrl)?.takeIf { it.isNotBlank() }
            }.getOrNull()
            if (!viaDetails.isNullOrBlank()) {
                learnedPlayTarget = viaDetails
                target = if (viaDetails.startsWith("http", true)) viaDetails else absUrl(viaDetails)
            }
        }
        val site = universalSite()
        Logs.log("Universal", "auto streams site=${site.name} target=$target")
        val links = runCatching {
            UniversalDeps.streamResolver.resolveEpisodeStreams(site, target, 28_000L)
        }.getOrNull() ?: return emptyList()
        val pageUrl = target.substringBefore("#hikari-ep=")
        val out = links.streams.map { s ->
            val headers = LinkedHashMap<String, String>(s.headers)
            if (headers.keys.none { it.equals("Referer", true) }) {
                s.referer?.takeIf { it.isNotBlank() }?.let { headers["Referer"] = it }
            }
            val q = s.qualityLabel.trim()
            val subs = (s.subtitles.ifEmpty { links.subtitles }).map { sub ->
                SubtitleSource(
                    lang = sub.language.ifBlank { sub.label ?: "Sub" },
                    url = sub.url,
                    name = sub.label ?: sub.language,
                    headers = sub.headers,
                )
            }
            StreamSource(
                name = (s.extractorName.ifBlank { config.name } +
                    if (q.isNotBlank() && !q.equals("Auto", true)) " $q" else "").trim(),
                url = s.url,
                headers = headers,
                subtitles = subs,
                isM3u8 = s.format == UStreamFormat.HLS,
                isMpd = s.format == UStreamFormat.DASH,
                provider = config.type.groupLabel,
                providerId = config.id,
                providerName = config.name,
                pageUrl = pageUrl,
            )
        }.distinctBy { it.url + "|" + it.name }
        Logs.log("Universal", "auto streams done: ${out.size} stream(s)")
        return out
    }
}
