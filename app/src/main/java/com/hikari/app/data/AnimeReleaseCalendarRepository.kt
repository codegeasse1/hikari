package com.hikari.app.data

import com.hikari.app.HikariApp
import com.hikari.app.net.Http
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URLEncoder
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.ConcurrentHashMap

object AnimeReleaseCalendarRepository {
    data class Release(
        val simklId: Int,
        val title: String,
        val titleRomaji: String?,
        val poster: String?,
        val airAt: Long,
        val episode: Int?,
        val episodeTitle: String?,
        val finaleType: Int?,
        val totalEpisodes: Int?,
        val status: String?,
        val tmdbId: String?,
        val anilistId: String?,
        val url: String?,
    )

    private data class Cache(val at: Long, val items: List<Release>)
    @Volatile private var cache: Cache? = null
    private val dateCache = ConcurrentHashMap<LocalDate, Cache>()

    /** Drop in-memory calendar memos. */
    fun clearMemory() {
        cache = null
        dateCache.clear()
    }

    suspend fun loadForDate(date: LocalDate): List<Release> = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        dateCache[date]?.takeIf { now - it.at < 3 * 60 * 60 * 1000L }?.let { return@withContext it.items }

        val zone = ZoneId.systemDefault()
        val startSec = date.atStartOfDay(zone).toEpochSecond()
        val endSec = date.plusDays(1).atStartOfDay(zone).toEpochSecond()
        val out = ArrayList<Release>()

        // 1. Include any cached/loaded Simkl rolling entries that fall on this date.
        val simklAll = cache?.items ?: load()
        for (r in simklAll) {
            val d = Instant.ofEpochMilli(r.airAt).atZone(zone).toLocalDate()
            if (d == date) out += r
        }

        // 2. Query AniList's complete historical + future airingSchedules for exact date coverage
        // (supports any past week/month/year as well as future months).
        val seenKeys = HashSet<String>(out.size * 2)
        out.forEach { seenKeys.add(it.title.lowercase() + ":" + (it.episode ?: 0)) }
        val gql = "query(\$start:Int,\$end:Int,\$page:Int){Page(page:\$page,perPage:50){pageInfo{hasNextPage}" +
            "airingSchedules(airingAt_greater:\$start,airingAt_lesser:\$end,sort:[TIME]){episode airingAt " +
            "media{id idMal isAdult title{userPreferred english romaji} coverImage{large} episodes status siteUrl}}}}"
        for (page in 1..3) {
            val payload = JSONObject()
                .put("query", gql)
                .put("variables", JSONObject().put("start", startSec).put("end", endSec).put("page", page))
                .toString()
            val raw = Http.postStringQuiet("https://graphql.anilist.co", payload) ?: break
            val pageObj = runCatching { JSONObject(raw) }.getOrNull()
                ?.optJSONObject("data")?.optJSONObject("Page") ?: break
            val list = pageObj.optJSONArray("airingSchedules") ?: break
            for (i in 0 until list.length()) {
                val item = list.optJSONObject(i) ?: continue
                val m = item.optJSONObject("media") ?: continue
                if (m.optBoolean("isAdult", false)) continue
                val aniId = m.optInt("id", 0)
                if (aniId <= 0) continue
                val titles = m.optJSONObject("title")
                val title = titles?.optString("english")?.trim()?.takeIf { it.isNotBlank() }
                    ?: titles?.optString("userPreferred")?.trim()?.takeIf { it.isNotBlank() }
                    ?: titles?.optString("romaji")?.trim()?.takeIf { it.isNotBlank() }
                    ?: continue
                val romaji = titles?.optString("romaji")?.trim()?.takeIf { it.isNotBlank() }
                val ep = item.optInt("episode", 0).takeIf { it > 0 }
                val key = title.lowercase() + ":" + (ep ?: 0)
                if (!seenKeys.add(key)) continue
                val airSec = item.optLong("airingAt", 0L)
                if (airSec <= 0L) continue
                out += Release(
                    simklId = 0,
                    title = title,
                    titleRomaji = romaji,
                    poster = m.optJSONObject("coverImage")?.optString("large")?.trim()?.takeIf { it.isNotBlank() },
                    airAt = airSec * 1000L,
                    episode = ep,
                    episodeTitle = null,
                    finaleType = null,
                    totalEpisodes = m.optInt("episodes", 0).takeIf { it > 0 },
                    status = m.optString("status")?.takeIf { it.isNotBlank() },
                    tmdbId = null,
                    anilistId = aniId.toString(),
                    url = m.optString("siteUrl")?.trim()?.takeIf { it.isNotBlank() },
                )
            }
            val hasNext = pageObj.optJSONObject("pageInfo")?.optBoolean("hasNextPage", false) == true
            if (!hasNext) break
        }
        val sorted = out.sortedBy { it.airAt }
        if (sorted.isNotEmpty()) {
            if (dateCache.size > 60) dateCache.clear()
            dateCache[date] = Cache(now, sorted)
        }
        sorted
    }

    suspend fun load(): List<Release> = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        cache?.takeIf { now - it.at < 3 * 60 * 60 * 1000L }?.let { return@withContext it.items }

        val client = runCatching {
            HikariApp.instance.store.trackerClients()
                .firstOrNull { it.kind.key == "simkl" }?.id.orEmpty()
        }.getOrDefault("")

        if (client.isBlank()) return@withContext loadLegacy()

        val params = "client_id=" + URLEncoder.encode(client, "UTF-8") +
            "&app-name=Hikari&app-version=" +
            URLEncoder.encode(com.hikari.app.BuildConfig.VERSION_NAME, "UTF-8")
        val raw = Http.getStringQuiet(
            "https://data.simkl.in/calendar/v2/anime.json?" + params,
            mapOf("User-Agent" to "Hikari/" + com.hikari.app.BuildConfig.VERSION_NAME),
        ) ?: return@withContext cache?.items.orEmpty()

        val parsed = parseV2(raw)
        if (parsed.isNotEmpty()) cache = Cache(now, parsed)
        parsed
    }

    private fun parseV2(raw: String): List<Release> {
        val root = runCatching { JSONObject(raw) }.getOrNull() ?: return emptyList()
        val calendar = root.optJSONArray("calendar") ?: return emptyList()
        val metadata = root.optJSONObject("metadata") ?: return emptyList()
        val out = ArrayList<Release>(calendar.length())

        for (i in 0 until calendar.length()) {
            val e = calendar.optJSONObject(i) ?: continue
            val id = e.optInt("simkl_id", 0)
            if (id <= 0) continue
            val m = metadata.optJSONObject(id.toString()) ?: continue
            val at = runCatching { Instant.parse(e.optString("date")).toEpochMilli() }.getOrNull() ?: continue
            val ep = e.optJSONObject("episode")
            val ids = m.optJSONObject("ids")
            val poster = m.optString("poster").trim().takeIf { it.isNotBlank() }
                ?.let { "https://wsrv.nl/?url=https://simkl.in/posters/" + it + "_m.webp&q=90" }

            out += Release(
                id,
                m.optString("title").trim().ifBlank { "Unknown anime" },
                m.optString("title_romaji").trim().takeIf { it.isNotBlank() },
                poster,
                at,
                ep?.optInt("episode", 0)?.takeIf { it > 0 },
                ep?.optString("title")?.trim()?.takeIf { it.isNotBlank() },
                if (e.has("finale_type") && !e.isNull("finale_type")) e.optInt("finale_type") else null,
                m.optInt("total_episodes", 0).takeIf { it > 0 },
                m.optString("status").takeIf { it.isNotBlank() },
                ids?.optString("tmdb").takeIf { !it.isNullOrBlank() && it != "0" },
                ids?.optString("anilist").takeIf { !it.isNullOrBlank() && it != "0" },
                m.optString("url").trim().takeIf { it.isNotBlank() },
            )
        }
        return out.distinctBy { it.simklId.toString() + ":" + it.airAt + ":" + it.episode }
            .sortedBy { it.airAt }
    }

    private suspend fun loadLegacy(): List<Release> {
        val raw = Http.getStringQuiet("https://data.simkl.in/calendar/anime.json")
            ?: return cache?.items.orEmpty()
        val root = runCatching { JSONObject(raw) }.getOrNull()
        val array = runCatching { org.json.JSONArray(raw) }.getOrNull()
            ?: root?.optJSONArray("anime")
            ?: root?.optJSONArray("items")
            ?: return emptyList()

        val out = ArrayList<Release>(array.length())
        for (i in 0 until array.length()) {
            val o = array.optJSONObject(i) ?: continue
            val media = o.optJSONObject("anime") ?: o.optJSONObject("show") ?: o
            val title = media.optString("title").ifBlank { media.optString("name") }.trim()
            val date = listOf("airing_at", "airingAt", "release_date", "releaseDate", "date")
                .firstNotNullOfOrNull { key -> o.optString(key).takeIf { it.isNotBlank() } }
                ?: media.optString("airing_at").takeIf { it.isNotBlank() }
            val at = date?.let { runCatching { Instant.parse(it).toEpochMilli() }.getOrNull() } ?: continue
            if (title.isBlank()) continue
            val id = media.optJSONObject("ids")?.optInt("simkl", 0) ?: media.optInt("id", 0)
            out += Release(id, title, null, null, at, null, null, null, null, null, null, null, null)
        }
        val result = out.sortedBy { it.airAt }
        if (result.isNotEmpty()) cache = Cache(System.currentTimeMillis(), result)
        return result
    }
}
