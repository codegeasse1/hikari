package com.hikari.app.providers.servers

import android.content.Context
import com.hikari.app.HikariApp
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
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * Jellyfin & Emby personal media server provider implementing Hikari's
 * [ContentProvider] interface over `org.json` + shared OkHttp client.
 *
 * Uses Jellyfin 10.8–12+ modern header (`Authorization: MediaBrowser ..., Token="..."`
 * and `ApiKey=...` query param) for Jellyfin servers, and legacy `X-Emby-Token` /
 * `api_key=...` for Emby servers. Tokens are NEVER written to logs.
 */
class JellyfinProvider(override val config: ProviderConfig) : ContentProvider {

    data class ServerAuth(
        val token: String,
        val userId: String,
        val isEmby: Boolean = false,
        val serverName: String = "",
    )

    private val auth: ServerAuth by lazy { parseAuth(config.extra) }
    private val baseUrl: String get() = config.url.trim().trimEnd('/')
    private val itemFields = "Fields=Overview,Genres,ProductionYear&EnableImageTypes=Primary,Backdrop"

    private fun tokenQuery(): String = (if (auth.isEmby) "api_key=" else "ApiKey=") + URLEncoder.encode(auth.token, "UTF-8")

    private fun authHeaders(): List<Pair<String, String>> {
        val deviceId = deviceId()
        val header = "MediaBrowser Client=\"Hikari\", Device=\"Android\", DeviceId=\"$deviceId\", Version=\"1.0\"" +
            if (auth.token.isNotBlank()) ", Token=\"${auth.token}\"" else ""
        return if (auth.isEmby) {
            listOfNotNull(
                "X-Emby-Authorization" to header,
                "Authorization" to header,
                auth.token.takeIf { it.isNotBlank() }?.let { "X-Emby-Token" to it },
            )
        } else {
            listOf("Authorization" to header)
        }
    }

    private fun getJson(path: String): String {
        val b = Request.Builder().url(baseUrl + path).get().header("Accept", "application/json")
        authHeaders().forEach { (k, v) -> b.header(k, v) }
        Http.client.newCall(b.build()).execute().use { r ->
            if (r.code == 401) {
                val msg = "Signed out of ${config.name} — check API key / login"
                streamErrors[config.id] = msg
                catalogErrors[config.id] = msg
                error(msg)
            }
            if (!r.isSuccessful) {
                val msg = "${config.name} answered HTTP ${r.code}"
                catalogErrors[config.id] = msg
                error(msg)
            }
            return r.body?.string().orEmpty()
        }
    }

    private fun postJson(path: String, jsonBody: String): JSONObject {
        val b = Request.Builder()
            .url(baseUrl + path)
            .post(jsonBody.toRequestBody("application/json".toMediaType()))
            .header("Accept", "application/json")
        authHeaders().forEach { (k, v) -> b.header(k, v) }
        Http.client.newCall(b.build()).execute().use { r ->
            if (!r.isSuccessful) error("${config.name} answered HTTP ${r.code}")
            return JSONObject(r.body?.string().orEmpty().ifBlank { "{}" })
        }
    }

    override suspend fun catalogs(): List<CatalogRef> = withContext(Dispatchers.IO) {
        val out = mutableListOf(
            CatalogRef(config.id, MediaType.MOVIE, "resume", "Continue Watching"),
            CatalogRef(config.id, MediaType.MOVIE, "latest", "Recently Added"),
        )
        runCatching {
            val uid = resolveUserId()
            if (uid.isNotBlank()) {
                val views = JSONObject(getJson("/Users/$uid/Views")).optJSONArray("Items") ?: JSONArray()
                for (i in 0 until views.length()) {
                    val v = views.optJSONObject(i) ?: continue
                    if (v.optString("CollectionType").equals("music", true)) continue
                    val id = v.optString("Id").takeIf { it.isNotBlank() } ?: continue
                    val name = v.optString("Name").ifBlank { "Library" }
                    out += CatalogRef(config.id, MediaType.MOVIE, "view:$id", name)
                }
            }
        }
        out += CatalogRef(config.id, MediaType.MOVIE, "collections", "Collections")
        out += CatalogRef(config.id, MediaType.SERIES, "playlists", "Playlists")
        out
    }

    override suspend fun getCatalog(ref: CatalogRef, page: Int): List<MediaItem> = withContext(Dispatchers.IO) {
        val uid = resolveUserId()
        if (uid.isBlank() || auth.token.isBlank()) {
            catalogErrors[config.id] = "Missing credentials for ${config.name}"
            return@withContext emptyList()
        }
        val start = ((page - 1).coerceAtLeast(0)) * 40
        val paged = "SortBy=SortName&StartIndex=$start&Limit=40&$itemFields"
        val items: List<JSONObject> = runCatching {
            when (ref.id) {
                "resume" -> if (page > 1) emptyList() else jsonItems(getJson("/Users/$uid/Items/Resume?Limit=24&MediaTypes=Video&$itemFields"))
                "latest" -> if (page > 1) emptyList() else jsonArrayObjects(getJson("/Users/$uid/Items/Latest?Limit=40&IncludeItemTypes=Movie,Series&$itemFields"))
                "collections" -> jsonItems(getJson("/Users/$uid/Items?IncludeItemTypes=BoxSet&Recursive=true&$paged"))
                "playlists" -> jsonItems(getJson("/Users/$uid/Items?IncludeItemTypes=Playlist&Recursive=true&$paged"))
                    .filter { !it.optString("MediaType").equals("Audio", true) }
                else -> {
                    val parentId = ref.id.removePrefix("view:")
                    jsonItems(getJson("/Users/$uid/Items?ParentId=$parentId&Recursive=true&IncludeItemTypes=Movie,Series,Video&SortBy=DateCreated&SortOrder=Descending&StartIndex=$start&Limit=40&$itemFields"))
                }
            }
        }.onFailure { e ->
            catalogErrors[config.id] = e.message ?: "Failed to load ${ref.name}"
        }.getOrDefault(emptyList())
        catalogErrors.remove(config.id)
        items.mapNotNull { it.toMediaItem() }
    }

    override suspend fun search(query: String, page: Int): List<MediaItem> = withContext(Dispatchers.IO) {
        val uid = resolveUserId()
        if (uid.isBlank() || auth.token.isBlank() || query.isBlank()) return@withContext emptyList()
        val q = URLEncoder.encode(query.trim(), "UTF-8")
        val start = ((page - 1).coerceAtLeast(0)) * 40
        runCatching {
            jsonItems(getJson("/Users/$uid/Items?searchTerm=$q&Recursive=true&IncludeItemTypes=Movie,Series,Episode,Video,BoxSet,TvChannel&Limit=40&StartIndex=$start&$itemFields"))
                .mapNotNull { it.toMediaItem() }
        }.getOrDefault(emptyList())
    }

    override suspend fun getMeta(item: MediaItem): MediaItem = withContext(Dispatchers.IO) {
        val uid = resolveUserId()
        val id = item.id.removePrefix("jf:").substringAfterLast(':')
        if (uid.isBlank() || id.isBlank()) return@withContext item
        runCatching {
            val o = JSONObject(getJson("/Users/$uid/Items/$id"))
            val typeStr = o.optString("Type")
            val mediaType = when (typeStr) {
                "Series", "Playlist" -> MediaType.SERIES
                "Movie", "TvChannel", "Video" -> MediaType.MOVIE
                else -> item.type
            }
            val genresArr = o.optJSONArray("Genres") ?: JSONArray()
            val genres = (0 until genresArr.length()).mapNotNull { genresArr.optString(it).takeIf(String::isNotBlank) }
            val overview = if (typeStr == "TvChannel") {
                val guide = liveGuide(id)
                val nowMs = System.currentTimeMillis()
                val cur = guide.firstOrNull { nowMs in it.startMs..it.stopMs }
                val nxt = guide.firstOrNull { it.startMs > nowMs }
                val fmt = java.text.DateFormat.getTimeInstance(java.text.DateFormat.SHORT)
                listOfNotNull(
                    cur?.let { "Now: ${it.title} (until ${fmt.format(java.util.Date(it.stopMs))})" },
                    nxt?.let { "Next ${fmt.format(java.util.Date(it.startMs))}: ${it.title}" },
                ).joinToString("\n").ifBlank { o.optString("Overview").ifBlank { item.overview } }
            } else o.optString("Overview").ifBlank { item.overview }
            item.copy(
                title = o.optString("Name").ifBlank { item.title },
                type = mediaType,
                posterUrl = imageUrl(id, "Primary"),
                backdropUrl = imageUrl(id, "Backdrop"),
                overview = overview,
                year = o.optInt("ProductionYear", 0).takeIf { it > 0 } ?: item.year,
                genres = genres.ifEmpty { item.genres },
                rating = o.optDouble("CommunityRating", 0.0).takeIf { it > 0.0 } ?: item.rating,
                rawType = typeStr.ifBlank { item.rawType },
            )
        }.getOrDefault(item)
    }

    data class Programme(val startMs: Long, val stopMs: Long, val title: String)

    /** 12-hour EPG programme schedule for a Jellyfin/Emby Live TV channel. */
    suspend fun liveGuide(channelId: String): List<Programme> = withContext(Dispatchers.IO) {
        val uid = resolveUserId()
        val id = channelId.removePrefix("jf:").removePrefix("live:").substringAfterLast(':')
        if (uid.isBlank() || id.isBlank()) return@withContext emptyList()
        val now = System.currentTimeMillis()
        val iso = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", java.util.Locale.US).apply {
            timeZone = java.util.TimeZone.getTimeZone("UTC")
        }
        val path = "/LiveTv/Programs?UserId=$uid&ChannelIds=$id" +
            "&MinEndDate=${iso.format(java.util.Date(now))}" +
            "&MaxStartDate=${iso.format(java.util.Date(now + 12L * 3_600_000L))}" +
            "&SortBy=StartDate&Limit=24&EnableImages=false"
        runCatching {
            jsonItems(getJson(path)).mapNotNull { p ->
                val start = runCatching { java.time.Instant.parse(p.optString("StartDate")).toEpochMilli() }.getOrNull() ?: return@mapNotNull null
                val stop = runCatching { java.time.Instant.parse(p.optString("EndDate")).toEpochMilli() }.getOrNull() ?: return@mapNotNull null
                val title = p.optString("Name").takeIf(String::isNotBlank) ?: return@mapNotNull null
                Programme(start, stop, title)
            }
        }.getOrDefault(emptyList())
    }

    /**
     * Pulls Live TV channels + the next 12h of programmes from Jellyfin/Emby,
     * writes a local `.m3u` playlist, registers it as a [com.hikari.app.iptv.LiveTvSource]
     * in [com.hikari.app.iptv.LiveTvEngine], and ingests the XMLTV guide into
     * [com.hikari.app.iptv.LiveTvEngine.epg]. Returns `(channelCount, programmeCount)`.
     */
    suspend fun syncLiveGuideToEpgStore(): kotlin.Result<Pair<Int, Int>> = withContext(Dispatchers.IO) {
        runCatching {
            val app = HikariApp.instance
            com.hikari.app.iptv.LiveTvEngine.init(app)
            val uid = resolveUserId()
            if (uid.isBlank()) error("No Jellyfin user id available")
            val channels = jsonItems(getJson("/LiveTv/Channels?UserId=$uid&Limit=200&EnableImages=false"))
            if (channels.isEmpty()) error("No Live TV channels found on ${config.name}")
            val now = System.currentTimeMillis()
            val end = now + 12L * 3_600_000L
            val iso = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", java.util.Locale.US).apply {
                timeZone = java.util.TimeZone.getTimeZone("UTC")
            }
            val xmlFmt = java.text.SimpleDateFormat("yyyyMMddHHmmss +0000", java.util.Locale.US).apply {
                timeZone = java.util.TimeZone.getTimeZone("UTC")
            }
            fun esc(s: String): String = s
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
            val progs = jsonItems(
                getJson(
                    "/LiveTv/Programs?UserId=$uid&MinEndDate=${iso.format(java.util.Date(now))}" +
                        "&MaxStartDate=${iso.format(java.util.Date(end))}&SortBy=StartDate&Limit=500&EnableImages=false",
                ),
            )
            val sourceId = "jellyfin_${config.id.hashCode()}"
            val tq = tokenQuery()
            val m3u = StringBuilder(2048).append("#EXTM3U\n")
            val sb = StringBuilder(4096)
            sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?><tv>")
            for (ch in channels) {
                val cid = ch.optString("Id").takeIf(String::isNotBlank) ?: continue
                val cname = ch.optString("Name").ifBlank { cid }
                sb.append("<channel id=\"").append(esc(cid)).append("\"><display-name>")
                    .append(esc(cname)).append("</display-name></channel>")
                val logo = imageUrl(cid, "Primary")
                m3u.append("#EXTINF:-1 tvg-id=\"").append(esc(cid))
                    .append("\" tvg-name=\"").append(esc(cname))
                    .append("\" tvg-logo=\"").append(esc(logo))
                    .append("\" group-title=\"").append(esc(config.name)).append("\",")
                    .append(cname.replace("\n", " ")).append('\n')
                    .append("$baseUrl/Videos/$cid/stream?static=true&$tq\n")
            }
            for (p in progs) {
                val cid = p.optString("ChannelId").takeIf(String::isNotBlank) ?: continue
                val startMs = runCatching { java.time.Instant.parse(p.optString("StartDate")).toEpochMilli() }.getOrNull() ?: continue
                val stopMs = runCatching { java.time.Instant.parse(p.optString("EndDate")).toEpochMilli() }.getOrNull() ?: continue
                val title = p.optString("Name").takeIf(String::isNotBlank) ?: continue
                sb.append("<programme start=\"").append(xmlFmt.format(java.util.Date(startMs)))
                    .append("\" stop=\"").append(xmlFmt.format(java.util.Date(stopMs)))
                    .append("\" channel=\"").append(esc(cid)).append("\"><title>")
                    .append(esc(title)).append("</title>")
                val desc = p.optString("Overview")
                if (desc.isNotBlank()) sb.append("<desc>").append(esc(desc)).append("</desc>")
                sb.append("</programme>")
            }
            sb.append("</tv>")

            // Persist local M3U playlist and register/update the LiveTvSource so Live TV tab displays it.
            val m3uDir = java.io.File(app.filesDir, "jellyfin_epg").apply { mkdirs() }
            val m3uFile = java.io.File(m3uDir, "$sourceId.m3u")
            m3uFile.writeText(m3u.toString())
            val liveSrc = com.hikari.app.iptv.LiveTvSource(
                id = sourceId,
                name = "${config.name} Live TV",
                kind = com.hikari.app.iptv.LiveTvSource.KIND_M3U,
                url = m3uFile.absolutePath,
                enabled = true,
            )
            com.hikari.app.iptv.LiveTvEngine.store.updateSources { list ->
                list.filterNot { it.id == sourceId } + liveSrc
            }
            val ingested = com.hikari.app.iptv.LiveTvEngine.epg.ingest(
                sourceId = sourceId,
                chunks = sequenceOf(sb.toString()),
                windowStartMs = now,
                windowEndMs = end,
            )
            runCatching { com.hikari.app.iptv.LiveTvEngine.refreshSource(sourceId) }
            ingested
        }
    }

    override suspend fun getEpisodes(item: MediaItem): List<Episode>? = withContext(Dispatchers.IO) {
        val uid = resolveUserId()
        val id = item.id.removePrefix("jf:").substringAfterLast(':')
        if (uid.isBlank() || id.isBlank()) return@withContext null
        runCatching {
            val o = JSONObject(getJson("/Users/$uid/Items/$id"))
            when (o.optString("Type")) {
                "Series" -> {
                    val eps = jsonItems(getJson("/Shows/$id/Episodes?UserId=$uid&Fields=Overview"))
                    eps.mapIndexed { idx, e ->
                        val eid = e.optString("Id")
                        Episode(
                            number = e.optInt("IndexNumber", idx + 1).takeIf { it > 0 } ?: (idx + 1),
                            id = "item:$eid",
                            name = e.optString("Name").ifBlank { null },
                            image = imageUrl(eid, "Primary"),
                            season = e.optInt("ParentIndexNumber", 1).takeIf { it > 0 } ?: 1,
                            overview = e.optString("Overview").ifBlank { null },
                        )
                    }
                }
                "Playlist" -> {
                    val items = jsonItems(getJson("/Playlists/$id/Items?UserId=$uid&$itemFields"))
                        .filter { !it.optString("MediaType").equals("Audio", true) }
                    items.mapIndexed { idx, e ->
                        val eid = e.optString("Id")
                        val nm = if (e.optString("Type") == "Episode") {
                            listOfNotNull(
                                e.optString("SeriesName").takeIf(String::isNotBlank),
                                e.optString("Name").takeIf(String::isNotBlank),
                            ).joinToString(" · ")
                        } else e.optString("Name")
                        Episode(
                            number = idx + 1,
                            id = "item:$eid",
                            name = nm.ifBlank { null },
                            image = imageUrl(eid, "Primary"),
                            season = 1,
                            overview = e.optString("Overview").ifBlank { null },
                        )
                    }
                }
                else -> null
            }
        }.getOrNull()
    }

    override suspend fun getStreams(item: MediaItem, episode: Episode?): List<StreamSource> = withContext(Dispatchers.IO) {
        val uid = resolveUserId()
        val rawId = (episode?.id ?: item.id).removePrefix("jf:").removePrefix("item:").substringAfterLast(':')
        if (uid.isBlank() || rawId.isBlank()) {
            streamErrors[config.id] = "Missing item id"
            return@withContext emptyList()
        }
        streamErrors.remove(config.id)
        val tq = tokenQuery()
        val devId = deviceId()
        val out = mutableListOf<StreamSource>()
        runCatching {
            val isLive = item.rawType.equals("TvChannel", true)
            if (isLive) {
                val info = runCatching {
                    postJson("/Items/$rawId/PlaybackInfo?UserId=$uid&AutoOpenLiveStream=true&IsPlayback=true", "{}")
                }.getOrNull()
                val source = info?.optJSONArray("MediaSources")?.optJSONObject(0)
                val qParts = listOfNotNull(
                    source?.optString("Id")?.takeIf(String::isNotBlank)?.let { "MediaSourceId=$it" },
                    source?.optString("LiveStreamId")?.takeIf(String::isNotBlank)?.let { "LiveStreamId=$it" },
                    info?.optString("PlaySessionId")?.takeIf(String::isNotBlank)?.let { "PlaySessionId=$it" },
                    tq,
                ).joinToString("&")
                out += StreamSource("${config.name} · Live TV", "$baseUrl/Videos/$rawId/stream?static=true&$qParts")
                if (source?.optString("Id")?.isNotBlank() == true) {
                    out += StreamSource(
                        "${config.name} · Transcoded (HLS)",
                        "$baseUrl/Videos/$rawId/master.m3u8?$qParts&VideoCodec=h264&AudioCodec=aac&DeviceId=$devId",
                        isM3u8 = true,
                    )
                }
                return@runCatching
            }
            val o = JSONObject(getJson("/Users/$uid/Items/$rawId?Fields=MediaStreams,MediaSources"))
            val source = o.optJSONArray("MediaSources")?.optJSONObject(0)
            val sourceId = source?.optString("Id")?.takeIf(String::isNotBlank) ?: rawId
            val streamsArr = source?.optJSONArray("MediaStreams") ?: o.optJSONArray("MediaStreams") ?: JSONArray()
            val subs = mutableListOf<SubtitleSource>()
            for (i in 0 until streamsArr.length()) {
                val s = streamsArr.optJSONObject(i) ?: continue
                if (s.optString("Type") == "Subtitle" && s.optBoolean("IsTextSubtitleStream", false)) {
                    val idx = s.optInt("Index", -1)
                    if (idx < 0) continue
                    val label = s.optString("DisplayTitle").ifBlank { s.optString("Language").ifBlank { "Subtitle $idx" } }
                    val lang = s.optString("Language").ifBlank { "en" }
                    subs += SubtitleSource(
                        url = "$baseUrl/Videos/$rawId/$sourceId/Subtitles/$idx/Stream.vtt?$tq",
                        lang = "$lang · $label",
                    )
                }
            }
            out += StreamSource(
                name = "${config.name} · Original",
                url = "$baseUrl/Videos/$rawId/stream?static=true&MediaSourceId=$sourceId&$tq",
                subtitles = subs,
            )
            out += StreamSource(
                name = "${config.name} · Transcoded (HLS)",
                url = "$baseUrl/Videos/$rawId/master.m3u8?MediaSourceId=$sourceId&VideoCodec=h264&AudioCodec=aac&$tq&DeviceId=$devId",
                subtitles = subs,
                isM3u8 = true,
            )
        }.onFailure { e ->
            streamErrors[config.id] = e.message ?: "Failed to load stream"
        }
        out
    }

    private fun resolveUserId(): String {
        if (auth.userId.isNotBlank()) return auth.userId
        cachedUserIds[config.id]?.let { return it }
        val discovered = runCatching {
            val users = JSONArray(getJson("/Users"))
            users.optJSONObject(0)?.optString("Id").orEmpty()
        }.getOrDefault("")
        if (discovered.isNotBlank()) cachedUserIds[config.id] = discovered
        return discovered
    }

    private fun imageUrl(id: String, kind: String): String =
        "$baseUrl/Items/$id/Images/$kind?maxHeight=600&quality=85&${tokenQuery()}"

    private fun JSONObject.toMediaItem(): MediaItem? {
        val rawId = optString("Id").takeIf(String::isNotBlank) ?: return null
        val typeStr = optString("Type")
        val targetId = if (typeStr == "Episode") optString("SeriesId").ifBlank { rawId } else rawId
        val title = if (typeStr == "Episode") {
            listOfNotNull(optString("SeriesName").takeIf(String::isNotBlank), optString("Name").takeIf(String::isNotBlank)).joinToString(" · ")
        } else optString("Name")
        if (title.isBlank()) return null
        val mediaType = when (typeStr) {
            "Series", "Playlist", "Episode" -> MediaType.SERIES
            "Movie", "TvChannel", "Video" -> MediaType.MOVIE
            else -> MediaType.UNKNOWN
        }
        return MediaItem(
            providerId = config.id,
            id = "jf:$targetId",
            title = title,
            type = mediaType,
            posterUrl = imageUrl(targetId, "Primary"),
            backdropUrl = imageUrl(targetId, "Backdrop"),
            year = optInt("ProductionYear", 0).takeIf { it > 0 },
            overview = optString("Overview").ifBlank { null },
            rawType = typeStr,
        )
    }

    private fun jsonItems(body: String): List<JSONObject> {
        val arr = JSONObject(body.ifBlank { "{}" }).optJSONArray("Items") ?: return emptyList()
        return (0 until arr.length()).mapNotNull { arr.optJSONObject(it) }
    }

    private fun jsonArrayObjects(body: String): List<JSONObject> {
        val trimmed = body.trim()
        if (trimmed.startsWith("[")) {
            val arr = JSONArray(trimmed)
            return (0 until arr.length()).mapNotNull { arr.optJSONObject(it) }
        }
        return jsonItems(trimmed)
    }

    companion object {
        val streamErrors = ConcurrentHashMap<String, String>()
        val catalogErrors = ConcurrentHashMap<String, String>()
        private val cachedUserIds = ConcurrentHashMap<String, String>()

        fun deviceId(): String {
            val ctx = runCatching { HikariApp.instance }.getOrNull() ?: return "hikari-android"
            val sp = ctx.getSharedPreferences("hikari_servers", Context.MODE_PRIVATE)
            return sp.getString("device_id", null)?.takeIf(String::isNotBlank)
                ?: UUID.randomUUID().toString().also { sp.edit().putString("device_id", it).apply() }
        }

        fun encodeAuth(auth: ServerAuth): String = JSONObject()
            .put("token", auth.token)
            .put("userId", auth.userId)
            .put("isEmby", auth.isEmby)
            .put("serverName", auth.serverName)
            .toString()

        fun parseAuth(extra: String?): ServerAuth {
            if (extra.isNullOrBlank()) return ServerAuth("", "")
            return runCatching {
                val o = JSONObject(extra)
                ServerAuth(
                    token = o.optString("token"),
                    userId = o.optString("userId"),
                    isEmby = o.optBoolean("isEmby", false),
                    serverName = o.optString("serverName"),
                )
            }.getOrElse { ServerAuth(extra.trim(), "") }
        }

        /** Verifies a Jellyfin/Emby server using an API key (discovers first user if userId blank). */
        suspend fun probe(
            baseUrl: String,
            apiKey: String,
            isEmby: Boolean = false,
        ): kotlin.Result<ServerAuth> = withContext(Dispatchers.IO) {
            val base = baseUrl.trim().trimEnd('/')
            val key = apiKey.trim()
            if (base.isBlank() || !base.startsWith("http", true)) {
                return@withContext kotlin.Result.failure(IllegalArgumentException("Enter a valid http(s):// server URL"))
            }
            if (key.isBlank()) return@withContext kotlin.Result.failure(IllegalArgumentException("API key is empty"))
            runCatching {
                val devId = deviceId()
                val hdr = "MediaBrowser Client=\"Hikari\", Device=\"Android\", DeviceId=\"$devId\", Version=\"1.0\", Token=\"$key\""
                fun req(path: String): Request {
                    val b = Request.Builder().url(base + path).get().header("Accept", "application/json")
                        .header("Authorization", hdr)
                    if (isEmby) {
                        b.header("X-Emby-Authorization", hdr)
                        b.header("X-Emby-Token", key)
                    }
                    return b.build()
                }
                val serverName = Http.client.newCall(req("/System/Info/Public")).execute().use { r ->
                    if (!r.isSuccessful) error("Server answered HTTP ${r.code}")
                    JSONObject(r.body?.string().orEmpty().ifBlank { "{}" }).optString("ServerName")
                }
                val uid = Http.client.newCall(req("/Users")).execute().use { r ->
                    if (r.code == 401 || r.code == 403) error("API key was refused")
                    if (!r.isSuccessful) error("Users check failed (HTTP ${r.code})")
                    JSONArray(r.body?.string().orEmpty().ifBlank { "[]" })
                        .optJSONObject(0)?.optString("Id").orEmpty()
                }
                ServerAuth(token = key, userId = uid, isEmby = isEmby, serverName = serverName.ifBlank { if (isEmby) "Emby" else "Jellyfin" })
            }
        }

        /** Username/password sign-in for Jellyfin or Emby. */
        suspend fun login(
            baseUrl: String,
            username: String,
            password: String,
            isEmby: Boolean = false,
        ): kotlin.Result<ServerAuth> = withContext(Dispatchers.IO) {
            val base = baseUrl.trim().trimEnd('/')
            runCatching {
                val devId = deviceId()
                val hdr = "MediaBrowser Client=\"Hikari\", Device=\"Android\", DeviceId=\"$devId\", Version=\"1.0\""
                val body = JSONObject().put("Username", username.trim()).put("Pw", password).toString()
                    .toRequestBody("application/json".toMediaType())
                val b = Request.Builder().url("$base/Users/AuthenticateByName").post(body)
                    .header("Accept", "application/json")
                    .header("Authorization", hdr)
                if (isEmby) b.header("X-Emby-Authorization", hdr)
                val o = Http.client.newCall(b.build()).execute().use { r ->
                    if (r.code == 401) error("Wrong username or password")
                    if (!r.isSuccessful) error("Server answered HTTP ${r.code}")
                    JSONObject(r.body?.string().orEmpty().ifBlank { "{}" })
                }
                val token = o.optString("AccessToken").takeIf(String::isNotBlank) ?: error("No access token returned")
                val user = o.optJSONObject("User")
                val uid = user?.optString("Id").orEmpty()
                val serverName = user?.optString("ServerName").orEmpty().ifBlank { if (isEmby) "Emby" else "Jellyfin" }
                ServerAuth(token = token, userId = uid, isEmby = isEmby, serverName = serverName)
            }
        }

        fun makeConfig(url: String, name: String, auth: ServerAuth): ProviderConfig {
            val cleanUrl = url.trim().trimEnd('/')
            val id = "jellyfin|${cleanUrl.lowercase().hashCode()}"
            return ProviderConfig(
                id = id,
                name = name.ifBlank { auth.serverName.ifBlank { if (auth.isEmby) "Emby" else "Jellyfin" } },
                type = ProviderType.JELLYFIN,
                url = cleanUrl,
                enabled = true,
                extra = encodeAuth(auth),
                lang = "all",
            )
        }
    }
}
