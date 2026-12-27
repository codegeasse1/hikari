package com.hikari.app.providers.servers

import com.hikari.app.data.CatalogRef
import com.hikari.app.data.Episode
import com.hikari.app.data.MediaItem
import com.hikari.app.data.MediaType
import com.hikari.app.data.ProviderConfig
import com.hikari.app.data.ProviderType
import com.hikari.app.data.StreamSource
import com.hikari.app.data.SubtitleSource
import com.hikari.app.net.Http
import com.hikari.app.providers.ContentProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap

/**
 * Plex Media Server provider implementing Hikari's
 * [ContentProvider] interface over `org.json` + shared OkHttp client.
 *
 * Connects using the user's server URL and `X-Plex-Token`. Tokens are NEVER
 * written to logs.
 */
class PlexProvider(override val config: ProviderConfig) : ContentProvider {

    private val baseUrl: String get() = config.url.trim().trimEnd('/')
    private val token: String by lazy { parseToken(config.extra) }

    private fun getContainer(path: String): JSONObject {
        val req = Request.Builder()
            .url(baseUrl + path)
            .header("Accept", "application/json")
            .header("X-Plex-Product", "Hikari")
            .header("X-Plex-Client-Identifier", JellyfinProvider.deviceId())
            .header("X-Plex-Token", token)
            .build()
        Http.client.newCall(req).execute().use { r ->
            if (r.code == 401) {
                val msg = "Plex token was refused"
                streamErrors[config.id] = msg
                catalogErrors[config.id] = msg
                error(msg)
            }
            if (!r.isSuccessful) {
                val msg = "Plex answered HTTP ${r.code}"
                catalogErrors[config.id] = msg
                error(msg)
            }
            return JSONObject(r.body?.string().orEmpty().ifBlank { "{}" })
                .optJSONObject("MediaContainer") ?: JSONObject()
        }
    }

    override suspend fun catalogs(): List<CatalogRef> = withContext(Dispatchers.IO) {
        val out = mutableListOf(
            CatalogRef(config.id, MediaType.MOVIE, "deck", "On Deck"),
            CatalogRef(config.id, MediaType.MOVIE, "recent", "Recently Added"),
        )
        runCatching {
            val dirs = getContainer("/library/sections").optJSONArray("Directory") ?: JSONArray()
            for (i in 0 until dirs.length()) {
                val d = dirs.optJSONObject(i) ?: continue
                val t = d.optString("type")
                if (t != "movie" && t != "show") continue
                val key = d.optString("key").takeIf(String::isNotBlank) ?: continue
                out += CatalogRef(config.id, if (t == "show") MediaType.SERIES else MediaType.MOVIE, "section:$key", d.optString("title").ifBlank { "Library" })
            }
        }
        out
    }

    override suspend fun getCatalog(ref: CatalogRef, page: Int): List<MediaItem> = withContext(Dispatchers.IO) {
        if (token.isBlank()) {
            catalogErrors[config.id] = "Missing Plex token"
            return@withContext emptyList()
        }
        if (page > 1 && !ref.id.startsWith("section:")) return@withContext emptyList()
        val start = ((page - 1).coerceAtLeast(0)) * 40
        val arr = runCatching {
            when (ref.id) {
                "deck" -> getContainer("/library/onDeck").optJSONArray("Metadata")
                "recent" -> getContainer("/library/recentlyAdded?X-Plex-Container-Start=0&X-Plex-Container-Size=40").optJSONArray("Metadata")
                else -> {
                    val key = ref.id.removePrefix("section:")
                    getContainer("/library/sections/$key/all?X-Plex-Container-Start=$start&X-Plex-Container-Size=40").optJSONArray("Metadata")
                }
            }
        }.onFailure { e ->
            catalogErrors[config.id] = e.message ?: "Failed to load ${ref.name}"
        }.getOrNull() ?: return@withContext emptyList()
        catalogErrors.remove(config.id)
        (0 until arr.length()).mapNotNull { arr.optJSONObject(it)?.toMediaItem() }
    }

    override suspend fun search(query: String, page: Int): List<MediaItem> = withContext(Dispatchers.IO) {
        if (token.isBlank() || query.isBlank()) return@withContext emptyList()
        val q = URLEncoder.encode(query.trim(), "UTF-8")
        runCatching {
            val hubs = getContainer("/hubs/search?query=$q&limit=30").optJSONArray("Hub") ?: JSONArray()
            val out = mutableListOf<MediaItem>()
            for (i in 0 until hubs.length()) {
                val h = hubs.optJSONObject(i) ?: continue
                if (h.optString("type") !in setOf("movie", "show", "episode")) continue
                val meta = h.optJSONArray("Metadata") ?: continue
                for (j in 0 until meta.length()) {
                    meta.optJSONObject(j)?.toMediaItem()?.let { out += it }
                }
            }
            out
        }.getOrDefault(emptyList())
    }

    override suspend fun getMeta(item: MediaItem): MediaItem = withContext(Dispatchers.IO) {
        val key = item.id.removePrefix("plex:").substringAfterLast(':')
        if (key.isBlank() || key.startsWith("section/")) return@withContext item
        runCatching {
            val m = getContainer("/library/metadata/$key").optJSONArray("Metadata")?.optJSONObject(0) ?: return@withContext item
            val genresArr = m.optJSONArray("Genre") ?: JSONArray()
            val genres = (0 until genresArr.length()).mapNotNull { genresArr.optJSONObject(it)?.optString("tag")?.takeIf(String::isNotBlank) }
            val mediaType = if (m.optString("type") == "show") MediaType.SERIES else MediaType.MOVIE
            item.copy(
                title = m.optString("title").ifBlank { item.title },
                type = mediaType,
                posterUrl = img(m.optString("thumb")),
                backdropUrl = img(m.optString("art")),
                overview = m.optString("summary").ifBlank { item.overview },
                year = m.optInt("year", 0).takeIf { it > 0 } ?: item.year,
                genres = genres.ifEmpty { item.genres },
                rating = m.optDouble("rating", 0.0).takeIf { it > 0.0 } ?: item.rating,
                rawType = m.optString("type").ifBlank { item.rawType },
            )
        }.getOrDefault(item)
    }

    override suspend fun getEpisodes(item: MediaItem): List<Episode>? = withContext(Dispatchers.IO) {
        val key = item.id.removePrefix("plex:").substringAfterLast(':')
        if (key.isBlank()) return@withContext null
        runCatching {
            val meta = getContainer("/library/metadata/$key").optJSONArray("Metadata")?.optJSONObject(0) ?: return@withContext null
            if (meta.optString("type") != "show") return@withContext null
            val leaves = getContainer("/library/metadata/$key/allLeaves").optJSONArray("Metadata") ?: return@withContext emptyList()
            (0 until leaves.length()).mapNotNull { i ->
                val e = leaves.optJSONObject(i) ?: return@mapNotNull null
                val rk = e.optString("ratingKey").takeIf(String::isNotBlank) ?: return@mapNotNull null
                Episode(
                    number = e.optInt("index", i + 1).takeIf { it > 0 } ?: (i + 1),
                    id = "rk:$rk",
                    name = e.optString("title").ifBlank { null },
                    image = img(e.optString("thumb")),
                    season = e.optInt("parentIndex", 1).takeIf { it > 0 } ?: 1,
                    overview = e.optString("summary").ifBlank { null },
                )
            }
        }.getOrNull()
    }

    override suspend fun getStreams(item: MediaItem, episode: Episode?): List<StreamSource> = withContext(Dispatchers.IO) {
        val rk = (episode?.id ?: item.id).removePrefix("plex:").removePrefix("rk:").substringAfterLast(':')
        if (rk.isBlank()) {
            streamErrors[config.id] = "Missing Plex ratingKey"
            return@withContext emptyList()
        }
        streamErrors.remove(config.id)
        val out = mutableListOf<StreamSource>()
        runCatching {
            val m = getContainer("/library/metadata/$rk").optJSONArray("Metadata")?.optJSONObject(0) ?: return@runCatching
            val part = m.optJSONArray("Media")?.optJSONObject(0)?.optJSONArray("Part")?.optJSONObject(0)
            val subs = mutableListOf<SubtitleSource>()
            val streams = part?.optJSONArray("Stream") ?: JSONArray()
            for (i in 0 until streams.length()) {
                val s = streams.optJSONObject(i) ?: continue
                if (s.optInt("streamType", 0) == 3 && s.optString("key").isNotBlank()) {
                    val label = s.optString("displayTitle").ifBlank { s.optString("language").ifBlank { "Subtitle" } }
                    subs += SubtitleSource(
                        url = "$baseUrl${s.optString("key")}?X-Plex-Token=${URLEncoder.encode(token, "UTF-8")}",
                        lang = label,
                    )
                }
            }
            part?.optString("key")?.takeIf(String::isNotBlank)?.let { k ->
                out += StreamSource(
                    name = "${config.name} · Original",
                    url = "$baseUrl$k?X-Plex-Token=${URLEncoder.encode(token, "UTF-8")}",
                    subtitles = subs,
                )
            }
            val encodedPath = URLEncoder.encode("/library/metadata/$rk", "UTF-8")
            val devId = JellyfinProvider.deviceId()
            val hls = "$baseUrl/video/:/transcode/universal/start.m3u8?path=$encodedPath&protocol=hls&directPlay=0&directStream=1" +
                "&X-Plex-Token=${URLEncoder.encode(token, "UTF-8")}&X-Plex-Client-Identifier=$devId&X-Plex-Product=Hikari&X-Plex-Platform=Android"
            out += StreamSource(
                name = "${config.name} · Transcoded (HLS)",
                url = hls,
                subtitles = subs,
                isM3u8 = true,
            )
        }.onFailure { e ->
            streamErrors[config.id] = e.message ?: "Failed to load stream"
        }
        out
    }

    private fun img(path: String?): String? {
        if (path.isNullOrBlank()) return null
        return "$baseUrl/photo/:/transcode?width=400&height=600&minSize=1&url=" +
            "${URLEncoder.encode(path, "UTF-8")}&X-Plex-Token=${URLEncoder.encode(token, "UTF-8")}"
    }

    private fun JSONObject.toMediaItem(): MediaItem? {
        val type = optString("type")
        val target = (if (type == "episode") optString("grandparentRatingKey").ifBlank { optString("ratingKey") } else optString("ratingKey"))
            .takeIf(String::isNotBlank) ?: return null
        val title = if (type == "episode") {
            listOfNotNull(optString("grandparentTitle").takeIf(String::isNotBlank), optString("title").takeIf(String::isNotBlank)).joinToString(" · ")
        } else optString("title")
        if (title.isBlank()) return null
        val mediaType = when (type) {
            "show", "episode" -> MediaType.SERIES
            "movie" -> MediaType.MOVIE
            else -> MediaType.UNKNOWN
        }
        return MediaItem(
            providerId = config.id,
            id = "plex:$target",
            title = title,
            type = mediaType,
            posterUrl = img(if (type == "episode") optString("grandparentThumb").ifBlank { optString("thumb") } else optString("thumb")),
            backdropUrl = img(optString("art")),
            year = optInt("year", 0).takeIf { it > 0 },
            overview = optString("summary").ifBlank { null },
            rawType = type,
        )
    }

    companion object {
        val streamErrors = ConcurrentHashMap<String, String>()
        val catalogErrors = ConcurrentHashMap<String, String>()

        fun parseToken(extra: String?): String {
            if (extra.isNullOrBlank()) return ""
            return runCatching { JSONObject(extra).optString("token").ifBlank { extra.trim() } }
                .getOrElse { extra.trim() }
        }

        fun encodeToken(token: String, serverName: String = "Plex"): String =
            JSONObject().put("token", token.trim()).put("serverName", serverName).toString()

        suspend fun probe(baseUrl: String, token: String): kotlin.Result<String> = withContext(Dispatchers.IO) {
            val base = baseUrl.trim().trimEnd('/')
            val tok = token.trim()
            if (base.isBlank() || !base.startsWith("http", true)) {
                return@withContext kotlin.Result.failure(IllegalArgumentException("Enter a valid http(s):// server URL"))
            }
            if (tok.isBlank()) return@withContext kotlin.Result.failure(IllegalArgumentException("X-Plex-Token is empty"))
            runCatching {
                val req = Request.Builder()
                    .url("$base/identity")
                    .header("Accept", "application/json")
                    .header("X-Plex-Product", "Hikari")
                    .header("X-Plex-Client-Identifier", JellyfinProvider.deviceId())
                    .header("X-Plex-Token", tok)
                    .build()
                Http.client.newCall(req).execute().use { r ->
                    if (r.code == 401 || r.code == 403) error("Plex token was refused")
                    if (!r.isSuccessful) error("Plex answered HTTP ${r.code}")
                    val mc = runCatching { JSONObject(r.body?.string().orEmpty()).optJSONObject("MediaContainer") }.getOrNull()
                    mc?.optString("friendlyName")?.ifBlank { null } ?: "Plex"
                }
            }
        }

        fun makeConfig(url: String, name: String, token: String): ProviderConfig {
            val cleanUrl = url.trim().trimEnd('/')
            return ProviderConfig(
                id = "plex|${cleanUrl.lowercase().hashCode()}",
                name = name.ifBlank { "Plex" },
                type = ProviderType.PLEX,
                url = cleanUrl,
                enabled = true,
                extra = encodeToken(token, name.ifBlank { "Plex" }),
                lang = "all",
            )
        }

        data class PlexPin(val id: Long, val code: String, val authUrl: String)

        /** Starts Plex's official PIN OAuth flow (user approves on plex.tv; Hikari never sees the password). */
        suspend fun createPin(): kotlin.Result<PlexPin> = withContext(Dispatchers.IO) {
            runCatching {
                val devId = JellyfinProvider.deviceId()
                val req = Request.Builder()
                    .url("https://plex.tv/api/v2/pins?strong=true")
                    .post(okhttp3.FormBody.Builder().build())
                    .header("Accept", "application/json")
                    .header("X-Plex-Product", "Hikari")
                    .header("X-Plex-Client-Identifier", devId)
                    .build()
                val o = Http.client.newCall(req).execute().use { r ->
                    if (!r.isSuccessful) error("Plex answered HTTP ${r.code}")
                    JSONObject(r.body?.string().orEmpty().ifBlank { "{}" })
                }
                val id = o.optLong("id", 0L).takeIf { it > 0L } ?: error("Plex didn't create a PIN")
                val code = o.optString("code").takeIf(String::isNotBlank) ?: error("Plex didn't create a PIN")
                val authUrl = "https://app.plex.tv/auth#?clientID=$devId&code=$code&context%5Bdevice%5D%5Bproduct%5D=Hikari"
                PlexPin(id, code, authUrl)
            }
        }

        /** Polls plex.tv every 2s until the user approves [pin] (up to ~5 minutes). */
        suspend fun awaitPinToken(pin: PlexPin): kotlin.Result<String> = withContext(Dispatchers.IO) {
            runCatching {
                val devId = JellyfinProvider.deviceId()
                repeat(150) {
                    val req = Request.Builder()
                        .url("https://plex.tv/api/v2/pins/${pin.id}")
                        .header("Accept", "application/json")
                        .header("X-Plex-Product", "Hikari")
                        .header("X-Plex-Client-Identifier", devId)
                        .build()
                    val token = runCatching {
                        Http.client.newCall(req).execute().use { r ->
                            JSONObject(r.body?.string().orEmpty().ifBlank { "{}" }).optString("authToken")
                        }
                    }.getOrNull()
                    if (!token.isNullOrBlank()) return@runCatching token
                    kotlinx.coroutines.delay(2_000L)
                }
                error("Plex sign-in timed out")
            }
        }

        /** Discovers the user's Plex Media Server URL(s) from plex.tv after PIN auth. */
        suspend fun discoverServers(token: String): kotlin.Result<List<Pair<String, String>>> = withContext(Dispatchers.IO) {
            runCatching {
                val devId = JellyfinProvider.deviceId()
                val req = Request.Builder()
                    .url("https://plex.tv/api/v2/resources?includeHttps=1&includeRelay=1")
                    .header("Accept", "application/json")
                    .header("X-Plex-Product", "Hikari")
                    .header("X-Plex-Client-Identifier", devId)
                    .header("X-Plex-Token", token.trim())
                    .build()
                val arr = Http.client.newCall(req).execute().use { r ->
                    if (!r.isSuccessful) error("plex.tv resources answered HTTP ${r.code}")
                    JSONArray(r.body?.string().orEmpty().ifBlank { "[]" })
                }
                val found = mutableListOf<Pair<String, String>>()
                for (i in 0 until arr.length()) {
                    val res = arr.optJSONObject(i) ?: continue
                    if (!res.optString("provides").contains("server", true)) continue
                    val name = res.optString("name").ifBlank { "Plex" }
                    val conns = res.optJSONArray("connections") ?: continue
                    var bestUri: String? = null
                    var bestScore = -1
                    for (j in 0 until conns.length()) {
                        val c = conns.optJSONObject(j) ?: continue
                        val uri = c.optString("uri").takeIf { it.startsWith("http", true) } ?: continue
                        val local = c.optBoolean("local", false)
                        val https = uri.startsWith("https://", true)
                        val relay = c.optBoolean("relay", false)
                        val score = (if (local) 4 else 0) + (if (https) 2 else 0) + (if (!relay) 1 else 0)
                        if (score > bestScore) {
                            bestScore = score
                            bestUri = uri
                        }
                    }
                    if (!bestUri.isNullOrBlank()) found += name to bestUri
                }
                found
            }
        }
    }
}
