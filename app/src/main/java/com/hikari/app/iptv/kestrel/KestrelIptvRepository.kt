// SPDX-License-Identifier: GPL-3.0-or-later
package com.hikari.app.iptv.kestrel

import android.content.Context
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Ported 1:1 from Kestrel's domain.repository.IptvRepository.
 */
interface IptvRepository {
    val channels: StateFlow<List<IptvChannel>>
    val preferences: StateFlow<IptvUserPreferences>
    val isLoading: StateFlow<Boolean>
    val errorMessage: StateFlow<String?>

    suspend fun ensureLoaded()
    suspend fun refreshAll(force: Boolean = true): Result<Int>
    suspend fun addPlaylist(name: String, url: String): Result<Unit>
    suspend fun removePlaylist(playlistId: String)
    suspend fun togglePlaylistEnabled(playlistId: String, enabled: Boolean)
    suspend fun recordRecentlyWatched(channelId: String)
    suspend fun toggleGroupFavorite(groupOriginalName: String)
    suspend fun toggleGroupHidden(groupOriginalName: String)
    suspend fun renameGroup(groupOriginalName: String, newName: String)
    suspend fun setGroupOrder(orderedOriginalNames: List<String>)
    suspend fun toggleChannelHidden(channelId: String)
    suspend fun toggleChannelFavorite(channelId: String)
}

/**
 * Ported from Kestrel's data.repository.IptvRepositoryImpl with the same
 * logic, caching (12h TTL), merge/renumber rules and file names. The only
 * adaptations: no Hilt (constructed directly), Dispatchers.IO instead of an
 * injected dispatcher, an internally-built OkHttpClient (also handed to the
 * player exactly like Kestrel's injected client), and hand-written JSON
 * persistence (org.json) instead of kotlinx.serialization.
 */
class KestrelIptvRepository(
    private val context: Context,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : IptvRepository {

    val httpClient: OkHttpClient = OkHttpClient.Builder()
        .dispatcher(okhttp3.Dispatcher().apply {
            maxRequests = 64
            maxRequestsPerHost = 16
        })
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val _channels = MutableStateFlow<List<IptvChannel>>(emptyList())
    override val channels: StateFlow<List<IptvChannel>> = _channels.asStateFlow()

    private val _preferences = MutableStateFlow(IptvUserPreferences())
    override val preferences: StateFlow<IptvUserPreferences> = _preferences.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    override val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    override val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val ioMutex = Mutex()
    private var loadedFromDisk = false

    override suspend fun ensureLoaded() = withContext(ioDispatcher) {
        ioMutex.withLock {
            if (!loadedFromDisk) {
                loadPreferencesFromDisk()
                loadChannelsFromDisk()
                loadedFromDisk = true
            }
        }
        val prefs = _preferences.value
        val stale = prefs.playlists.any { src ->
            src.enabled && (System.currentTimeMillis() - src.lastUpdatedMs > CACHE_TTL_MS)
        }
        if (_channels.value.isEmpty() || stale) {
            refreshAll(force = _channels.value.isEmpty())
        }
    }

    override suspend fun refreshAll(force: Boolean): Result<Int> = withContext(ioDispatcher) {
        if (!force && _isLoading.value) {
            return@withContext Result.success(_channels.value.size)
        }
        _isLoading.value = true
        _errorMessage.value = null
        try {
            val currentPrefs = ioMutex.withLock {
                if (!loadedFromDisk) {
                    loadPreferencesFromDisk()
                    loadedFromDisk = true
                }
                _preferences.value
            }
            val enabledSources = currentPrefs.playlists.filter { it.enabled }
            if (enabledSources.isEmpty()) {
                _channels.value = emptyList()
                saveChannelsToDisk(emptyList())
                _isLoading.value = false
                return@withContext Result.success(0)
            }

            val parsedLists = supervisorScope {
                enabledSources.map { source ->
                    async {
                        source.id to fetchAndParseSource(source.url)
                    }
                }.awaitAll()
            }

            val merged = ArrayList<IptvChannel>(4096)
            val seenStreamUrls = HashSet<String>(4096)
            val updatedCounts = HashMap<String, Int>()
            var lastFailure: Throwable? = null
            var nextNumber = 1

            for ((sourceId, result) in parsedLists) {
                result.onSuccess { list ->
                    updatedCounts[sourceId] = list.size
                    for (channel in list) {
                        if (seenStreamUrls.add(channel.streamUrl)) {
                            merged.add(channel.copy(number = nextNumber++))
                        }
                    }
                }.onFailure { err ->
                    lastFailure = err
                }
            }

            if (merged.isEmpty() && lastFailure != null) {
                val msg = lastFailure?.message ?: "Failed to load IPTV playlist"
                _errorMessage.value = msg
                _isLoading.value = false
                return@withContext Result.failure(lastFailure!!)
            }

            val now = System.currentTimeMillis()
            val updatedPlaylists = currentPrefs.playlists.map { src ->
                val count = updatedCounts[src.id]
                if (count != null) {
                    src.copy(lastUpdatedMs = now, channelCount = count)
                } else {
                    src
                }
            }

            val existingGroups = currentPrefs.groupMetas.toMutableMap()
            var nextOrder = (existingGroups.values.maxOfOrNull { it.sortOrder } ?: -1) + 1
            for (ch in merged) {
                val key = ch.groupTitle
                if (key !in existingGroups) {
                    existingGroups[key] = IptvGroupMeta(
                        originalName = key,
                        displayName = key,
                        sortOrder = nextOrder++
                    )
                }
            }

            val nextPrefs = currentPrefs.copy(
                playlists = updatedPlaylists,
                groupMetas = existingGroups
            )
            ioMutex.withLock {
                _channels.value = merged
                _preferences.value = nextPrefs
                saveChannelsToDisk(merged)
                savePreferencesToDisk(nextPrefs)
            }
            _isLoading.value = false
            Result.success(merged.size)
        } catch (err: Throwable) {
            _errorMessage.value = err.message ?: "Unable to refresh IPTV channels"
            _isLoading.value = false
            Result.failure(err)
        }
    }

    override suspend fun addPlaylist(name: String, url: String): Result<Unit> = withContext(ioDispatcher) {
        val cleanUrl = url.trim()
        if (!cleanUrl.startsWith("http://", ignoreCase = true) &&
            !cleanUrl.startsWith("https://", ignoreCase = true)
        ) {
            return@withContext Result.failure(IllegalArgumentException("Enter a valid http/https M3U playlist URL"))
        }
        val cleanName = name.trim().ifBlank {
            runCatching { java.net.URI(cleanUrl).host?.removePrefix("www.") }.getOrNull().orEmpty()
                .ifBlank { "Custom IPTV" }
        }
        updatePreferences { prefs ->
            if (prefs.playlists.any { it.url.equals(cleanUrl, ignoreCase = true) }) {
                return@updatePreferences prefs
            }
            val newSource = IptvPlaylistSource(
                id = "iptv_${System.currentTimeMillis()}",
                name = cleanName,
                url = cleanUrl,
                isDefault = false,
                enabled = true
            )
            prefs.copy(playlists = prefs.playlists + newSource)
        }
        val refreshRes = refreshAll(force = true)
        if (refreshRes.isSuccess) Result.success(Unit)
        else Result.failure(refreshRes.exceptionOrNull() ?: IllegalStateException("Refresh failed"))
    }

    override suspend fun removePlaylist(playlistId: String) {
        updatePreferences { prefs ->
            val filtered = prefs.playlists.filterNot { it.id == playlistId && !it.isDefault }
            prefs.copy(playlists = filtered)
        }
        refreshAll(force = true)
    }

    override suspend fun togglePlaylistEnabled(playlistId: String, enabled: Boolean) {
        updatePreferences { prefs ->
            prefs.copy(
                playlists = prefs.playlists.map { src ->
                    if (src.id == playlistId) src.copy(enabled = enabled) else src
                }
            )
        }
        refreshAll(force = true)
    }

    override suspend fun recordRecentlyWatched(channelId: String) {
        updatePreferences { prefs ->
            val updated = (listOf(channelId) + prefs.recentlyWatchedIds.filterNot { it == channelId })
                .take(MAX_RECENT_CHANNELS)
            prefs.copy(recentlyWatchedIds = updated)
        }
    }

    override suspend fun toggleGroupFavorite(groupOriginalName: String) {
        updatePreferences { prefs ->
            val current = prefs.groupMetas[groupOriginalName]
                ?: IptvGroupMeta(originalName = groupOriginalName, displayName = groupOriginalName)
            prefs.copy(
                groupMetas = prefs.groupMetas + (groupOriginalName to current.copy(isFavorite = !current.isFavorite))
            )
        }
    }

    override suspend fun toggleGroupHidden(groupOriginalName: String) {
        updatePreferences { prefs ->
            val current = prefs.groupMetas[groupOriginalName]
                ?: IptvGroupMeta(originalName = groupOriginalName, displayName = groupOriginalName)
            prefs.copy(
                groupMetas = prefs.groupMetas + (groupOriginalName to current.copy(isHidden = !current.isHidden))
            )
        }
    }

    override suspend fun renameGroup(groupOriginalName: String, newName: String) {
        val clean = newName.trim().ifBlank { groupOriginalName }
        updatePreferences { prefs ->
            val current = prefs.groupMetas[groupOriginalName]
                ?: IptvGroupMeta(originalName = groupOriginalName, displayName = groupOriginalName)
            prefs.copy(
                groupMetas = prefs.groupMetas + (groupOriginalName to current.copy(displayName = clean))
            )
        }
    }

    override suspend fun setGroupOrder(orderedOriginalNames: List<String>) {
        updatePreferences { prefs ->
            val map = prefs.groupMetas.toMutableMap()
            orderedOriginalNames.forEachIndexed { idx, original ->
                val existing = map[original] ?: IptvGroupMeta(originalName = original, displayName = original)
                map[original] = existing.copy(sortOrder = idx)
            }
            prefs.copy(groupMetas = map)
        }
    }

    override suspend fun toggleChannelHidden(channelId: String) {
        updatePreferences { prefs ->
            val next = if (channelId in prefs.hiddenChannelIds) {
                prefs.hiddenChannelIds - channelId
            } else {
                prefs.hiddenChannelIds + channelId
            }
            prefs.copy(hiddenChannelIds = next)
        }
    }

    override suspend fun toggleChannelFavorite(channelId: String) {
        updatePreferences { prefs ->
            val next = if (channelId in prefs.favoriteChannelIds) {
                prefs.favoriteChannelIds - channelId
            } else {
                prefs.favoriteChannelIds + channelId
            }
            prefs.copy(favoriteChannelIds = next)
        }
    }

    private suspend fun updatePreferences(transform: (IptvUserPreferences) -> IptvUserPreferences) {
        withContext(ioDispatcher) {
            ioMutex.withLock {
                if (!loadedFromDisk) {
                    loadPreferencesFromDisk()
                    loadedFromDisk = true
                }
                val updated = transform(_preferences.value)
                _preferences.value = updated
                savePreferencesToDisk(updated)
            }
        }
    }

    private fun fetchAndParseSource(url: String): Result<List<IptvChannel>> = runCatching {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "Kestrel/1.0 IPTV")
            .build()
        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                error("HTTP ${response.code} loading playlist")
            }
            val body = response.body ?: error("Empty playlist response")
            body.charStream().buffered(64 * 1024).use { reader ->
                KestrelM3uParser.parse(reader)
            }
        }
    }

    // ---- Disk persistence (org.json; same file names & semantics as Kestrel) ----

    private fun loadPreferencesFromDisk() {
        runCatching {
            val file = File(context.filesDir, PREFS_FILE)
            if (file.exists() && file.length() > 2L) {
                val decoded = prefsFromJson(JSONObject(file.readText()))
                val hasDefault = decoded.playlists.any { it.id == DEFAULT_IPTV_PLAYLIST_ID || it.url == DEFAULT_IPTV_PLAYLIST_URL }
                _preferences.value = if (hasDefault) {
                    decoded
                } else {
                    decoded.copy(
                        playlists = listOf(
                            IptvPlaylistSource(
                                id = DEFAULT_IPTV_PLAYLIST_ID,
                                name = DEFAULT_IPTV_PLAYLIST_NAME,
                                url = DEFAULT_IPTV_PLAYLIST_URL,
                                isDefault = true,
                                enabled = true
                            )
                        ) + decoded.playlists
                    )
                }
            }
        }
    }

    private fun savePreferencesToDisk(prefs: IptvUserPreferences) {
        runCatching {
            val file = File(context.filesDir, PREFS_FILE)
            val tmp = File(context.filesDir, "$PREFS_FILE.tmp")
            tmp.writeText(prefsToJson(prefs).toString())
            tmp.renameTo(file)
        }
    }

    private fun loadChannelsFromDisk() {
        runCatching {
            val file = File(context.filesDir, CHANNELS_CACHE_FILE)
            if (file.exists() && file.length() > 2L) {
                val decoded = channelsFromJson(JSONArray(file.readText()))
                if (decoded.isNotEmpty()) {
                    _channels.value = decoded
                }
            }
        }
    }

    private fun saveChannelsToDisk(channels: List<IptvChannel>) {
        runCatching {
            val file = File(context.filesDir, CHANNELS_CACHE_FILE)
            val tmp = File(context.filesDir, "$CHANNELS_CACHE_FILE.tmp")
            tmp.writeText(channelsToJson(channels).toString())
            tmp.renameTo(file)
        }
    }

    private fun prefsToJson(prefs: IptvUserPreferences): JSONObject {
        val playlists = JSONArray()
        for (src in prefs.playlists) {
            playlists.put(
                JSONObject()
                    .put("id", src.id)
                    .put("name", src.name)
                    .put("url", src.url)
                    .put("isDefault", src.isDefault)
                    .put("enabled", src.enabled)
                    .put("lastUpdatedMs", src.lastUpdatedMs)
                    .put("channelCount", src.channelCount)
            )
        }
        val metas = JSONObject()
        for ((key, meta) in prefs.groupMetas) {
            metas.put(
                key,
                JSONObject()
                    .put("displayName", meta.displayName)
                    .put("sortOrder", meta.sortOrder)
                    .put("isHidden", meta.isHidden)
                    .put("isFavorite", meta.isFavorite)
            )
        }
        return JSONObject()
            .put("playlists", playlists)
            .put("groupMetas", metas)
            .put("hiddenChannelIds", JSONArray(prefs.hiddenChannelIds.toList()))
            .put("favoriteChannelIds", JSONArray(prefs.favoriteChannelIds.toList()))
            .put("recentlyWatchedIds", JSONArray(prefs.recentlyWatchedIds))
            .put("channelOrderIds", JSONArray(prefs.channelOrderIds))
    }

    private fun prefsFromJson(root: JSONObject): IptvUserPreferences {
        val playlists = ArrayList<IptvPlaylistSource>()
        val plArr = root.optJSONArray("playlists")
        if (plArr != null) {
            for (i in 0 until plArr.length()) {
                val o = plArr.optJSONObject(i) ?: continue
                playlists += IptvPlaylistSource(
                    id = o.optString("id"),
                    name = o.optString("name"),
                    url = o.optString("url"),
                    isDefault = o.optBoolean("isDefault", false),
                    enabled = o.optBoolean("enabled", true),
                    lastUpdatedMs = o.optLong("lastUpdatedMs", 0L),
                    channelCount = o.optInt("channelCount", 0)
                )
            }
        }
        val metas = HashMap<String, IptvGroupMeta>()
        val metasObj = root.optJSONObject("groupMetas")
        if (metasObj != null) {
            val keys = metasObj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val o = metasObj.optJSONObject(key) ?: continue
                metas[key] = IptvGroupMeta(
                    originalName = key,
                    displayName = o.optString("displayName", key),
                    sortOrder = o.optInt("sortOrder", 0),
                    isHidden = o.optBoolean("isHidden", false),
                    isFavorite = o.optBoolean("isFavorite", false)
                )
            }
        }
        fun stringList(name: String): List<String> {
            val arr = root.optJSONArray(name) ?: return emptyList()
            val out = ArrayList<String>(arr.length())
            for (i in 0 until arr.length()) out += arr.optString(i)
            return out
        }
        return IptvUserPreferences(
            playlists = if (playlists.isEmpty()) IptvUserPreferences().playlists else playlists,
            groupMetas = metas,
            hiddenChannelIds = stringList("hiddenChannelIds").toSet(),
            favoriteChannelIds = stringList("favoriteChannelIds").toSet(),
            recentlyWatchedIds = stringList("recentlyWatchedIds"),
            channelOrderIds = stringList("channelOrderIds")
        )
    }

    private fun channelsToJson(channels: List<IptvChannel>): JSONArray {
        val arr = JSONArray()
        for (ch in channels) {
            val o = JSONObject()
                .put("id", ch.id)
                .put("number", ch.number)
                .put("name", ch.name)
                .put("streamUrl", ch.streamUrl)
                .put("groupTitle", ch.groupTitle)
                .put("isSports", ch.isSports)
                .put("isVod", ch.isVod)
            ch.logoUrl?.let { o.put("logoUrl", it) }
            ch.tvgId?.let { o.put("tvgId", it) }
            ch.country?.let { o.put("country", it) }
            ch.language?.let { o.put("language", it) }
            ch.userAgent?.let { o.put("userAgent", it) }
            ch.referrer?.let { o.put("referrer", it) }
            arr.put(o)
        }
        return arr
    }

    private fun channelsFromJson(arr: JSONArray): List<IptvChannel> {
        val out = ArrayList<IptvChannel>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            fun optNullable(key: String): String? =
                if (o.has(key) && !o.isNull(key)) o.optString(key).ifBlank { null } else null
            out += IptvChannel(
                id = o.optString("id"),
                number = o.optInt("number", i + 1),
                name = o.optString("name"),
                streamUrl = o.optString("streamUrl"),
                groupTitle = o.optString("groupTitle", "General"),
                logoUrl = optNullable("logoUrl"),
                tvgId = optNullable("tvgId"),
                country = optNullable("country"),
                language = optNullable("language"),
                userAgent = optNullable("userAgent"),
                referrer = optNullable("referrer"),
                isSports = o.optBoolean("isSports", false),
                isVod = o.optBoolean("isVod", false)
            )
        }
        return out
    }

    private companion object {
        const val PREFS_FILE = "iptv_user_prefs_v1.json"
        const val CHANNELS_CACHE_FILE = "iptv_channels_cache_v1.json"
        const val CACHE_TTL_MS = 12L * 60L * 60L * 1000L
        const val MAX_RECENT_CHANNELS = 30
    }
}
