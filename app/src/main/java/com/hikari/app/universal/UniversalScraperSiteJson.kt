package com.hikari.app.universal

import org.json.JSONArray
import org.json.JSONObject

/** org.json codec for [UniversalScraperSite] (the store and the provider
 *  extra both persist sites as JSON text). */
object UniversalScraperSiteJson {

    fun toJson(site: UniversalScraperSite): JSONObject = JSONObject().apply {
        put("id", site.id)
        put("name", site.name)
        put("baseUrl", site.baseUrl)
        put("searchUrlTemplate", site.searchUrlTemplate)
        put("paginationTemplate", site.paginationTemplate)
        put("iconUrl", site.iconUrl ?: "")
        put("engineType", site.engineType)
        put("language", site.language)
        put("mediaTypeHint", site.mediaTypeHint.name)
        put("enabled", site.enabled)
        put("adBlockEnabled", site.adBlockEnabled)
        put("stripRedirects", site.stripRedirects)
        put("useWpJsonFallback", site.useWpJsonFallback)
        put("customHeaders", JSONObject(site.customHeaders))
        put("selectors", JSONObject().apply {
            put("cardSelector", site.selectors.cardSelector)
            put("titleSelector", site.selectors.titleSelector)
            put("linkSelector", site.selectors.linkSelector)
            put("posterSelector", site.selectors.posterSelector)
            put("yearSelector", site.selectors.yearSelector)
            put("qualitySelector", site.selectors.qualitySelector)
            put("plotSelector", site.selectors.plotSelector)
            put("episodeSelector", site.selectors.episodeSelector)
        })
        put("categories", JSONArray().apply {
            site.categories.forEach { c ->
                put(JSONObject().apply {
                    put("name", c.name)
                    put("url", c.url)
                })
            }
        })
        put("createdAtEpochMs", site.createdAtEpochMs)
        put("lastTestedEpochMs", site.lastTestedEpochMs)
        put("lastItemCount", site.lastItemCount)
    }

    fun fromJson(o: JSONObject): UniversalScraperSite {
        val headersObj = o.optJSONObject("customHeaders")
        val customHeaders = if (headersObj == null) emptyMap() else buildMap {
            val keys = headersObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                put(k, headersObj.optString(k))
            }
        }
        val sel = o.optJSONObject("selectors")
        val defaults = UniversalScraperSelectors()
        val selectors = if (sel == null) defaults else UniversalScraperSelectors(
            cardSelector = sel.optString("cardSelector", defaults.cardSelector),
            titleSelector = sel.optString("titleSelector", defaults.titleSelector),
            linkSelector = sel.optString("linkSelector", defaults.linkSelector),
            posterSelector = sel.optString("posterSelector", defaults.posterSelector),
            yearSelector = sel.optString("yearSelector", defaults.yearSelector),
            qualitySelector = sel.optString("qualitySelector", defaults.qualitySelector),
            plotSelector = sel.optString("plotSelector", defaults.plotSelector),
            episodeSelector = sel.optString("episodeSelector", defaults.episodeSelector)
        )
        val catsArr = o.optJSONArray("categories")
        val categories = if (catsArr == null) emptyList() else (0 until catsArr.length()).mapNotNull { i ->
            val c = catsArr.optJSONObject(i) ?: return@mapNotNull null
            UniversalScraperCategory(c.optString("name"), c.optString("url"))
        }
        return UniversalScraperSite(
            id = o.optString("id"),
            name = o.optString("name"),
            baseUrl = o.optString("baseUrl"),
            searchUrlTemplate = o.optString("searchUrlTemplate"),
            paginationTemplate = o.optString("paginationTemplate"),
            iconUrl = o.optString("iconUrl").takeIf { it.isNotBlank() },
            engineType = o.optString("engineType", "Universal Heuristic"),
            language = o.optString("language", "en"),
            mediaTypeHint = runCatching { MediaType.valueOf(o.optString("mediaTypeHint")) }.getOrDefault(MediaType.MOVIE),
            enabled = o.optBoolean("enabled", true),
            adBlockEnabled = o.optBoolean("adBlockEnabled", true),
            stripRedirects = o.optBoolean("stripRedirects", true),
            useWpJsonFallback = o.optBoolean("useWpJsonFallback", true),
            customHeaders = customHeaders,
            selectors = selectors,
            categories = categories,
            createdAtEpochMs = o.optLong("createdAtEpochMs", 0L),
            lastTestedEpochMs = o.optLong("lastTestedEpochMs", 0L),
            lastItemCount = o.optInt("lastItemCount", 0)
        )
    }

    fun encodeSites(sites: List<UniversalScraperSite>): String =
        JSONArray().apply { sites.forEach { put(toJson(it)) } }.toString()

    fun decodeSites(raw: String?): List<UniversalScraperSite> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                arr.optJSONObject(i)?.let { fromJson(it) }
            }
        }.getOrDefault(emptyList())
    }
}
