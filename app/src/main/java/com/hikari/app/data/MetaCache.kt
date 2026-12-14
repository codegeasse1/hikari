package com.hikari.app.data

import android.content.Context
import com.hikari.app.HikariApp
import com.hikari.app.ui.PosterLoader
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

object MetaCache {

    /** Catalogue page: painted for up to this long before it is re-fetched. */
    const val CATALOG_TTL_MS = 6 * 60 * 60 * 1000L

    /** Enriched title meta: it changes rarely, and it is what the detail page's
     *  header waits on, so a cached one is served outright inside this window. */
    const val META_TTL_MS = 3 * 24 * 60 * 60 * 1000L

    /** Episode list: painted for up to this long, then refreshed (an ongoing
     *  series can gain episodes, so this is deliberately the shortest window). */
    const val EPISODES_TTL_MS = 12 * 60 * 60 * 1000L

    /** The app build these keys were written by: a metadata pipeline fix in
     *  a new build must never serve the previous build's cached rows (that
     *  is what made shipped fixes look "not applied" until the TTL expired).
     *  Mixed into every key below, so an upgrade re-resolves once. */
    private fun appVer(): Int = runCatching {
        com.hikari.app.BuildConfig.VERSION_CODE
    }.getOrDefault(0)

    /** Bumped whenever a metadata-source switch changes (addon on/off, TMDB
     *  legs, Aio legs/endpoint, external-metadata families, translate
     *  toggles). Mixed into every key below, so a toggle re-resolves
     *  immediately instead of serving the previous source's rows until the
     *  TTL expires. See AppStore.bumpedSources call sites. */
    fun sourcesEpoch(): Int {
        val held = sourcesEpochHeld
        if (held >= 0) return held
        val read = runCatching { prefs().getInt("sources_epoch", 0) }.getOrDefault(0)
        sourcesEpochHeld = read
        return read
    }

    fun bumpSourcesEpoch() {
        val next = sourcesEpoch() + 1
        sourcesEpochHeld = next
        runCatching { prefs().edit().putInt("sources_epoch", next).apply() }
    }

    @Volatile
    private var sourcesEpochHeld: Int = -1

    @Volatile
    private var episodesEpoch: Int = -1

    private fun prefs() = ctx().getSharedPreferences("metacache", Context.MODE_PRIVATE)

    /** The current extension-build epoch, 0 when nothing has ever bumped it. */
    fun episodesEpoch(): Int {
        val held = episodesEpoch
        if (held >= 0) return held
        val read = runCatching { prefs().getInt("episodes_epoch", 0) }.getOrDefault(0)
        episodesEpoch = read
        return read
    }

    fun bumpEpisodesEpoch() {
        val next = episodesEpoch() + 1
        episodesEpoch = next
        runCatching { prefs().edit().putInt("episodes_epoch", next).apply() }
        synchronized(mem) {
            val doomed = mem.keys.filter { it.startsWith("eps|") }
            doomed.forEach { memDrop(it) }
        }
    }

    /** How many files the directory may hold before the oldest are dropped. */
    private const val MAX_FILES = 1500

    private data class Payload(val json: String, val at: Long)

    /** Small in-process mirror of the files. Catalogue pages can be tens of MB
     *  of JSON (posters sometimes arrive as inline base64 data URIs), which is
     *  what OOMed phones — so this mirror is BYTE-bounded, not just
     *  count-bounded. The disk is the real store. */
    private val mem = LinkedHashMap<String, Payload>(64, 0.75f, true)
    private var memBytes = 0L
    private const val MEM_MAX = 256
    /** Total JSON held in memory (UTF-16 chars ~= 2 bytes each). */
    private const val MEM_BUDGET = 6L * 1024 * 1024
    /** Anything bigger than this never enters memory at all (disk only). */
    private const val MEM_SINGLE_MAX = 2L * 1024 * 1024

    /** Memory-guard hook: drop the in-process mirror; the disk copy stays. */
    fun clearMemory() {
        synchronized(mem) {
            mem.clear()
            memBytes = 0L
        }
    }

    private fun memGet(key: String): Payload? = synchronized(mem) { mem[key] }
    private fun memPut(key: String, value: Payload) = synchronized(mem) {
        val prev = mem.put(key, value)
        if (prev != null) memBytes -= prev.json.length * 2L
        if (value.json.length * 2L > MEM_SINGLE_MAX) {
            // Giant: disk only, never resident.
            mem.remove(key)
            return
        }
        memBytes += value.json.length * 2L
        while ((memBytes > MEM_BUDGET || mem.size > MEM_MAX) && mem.isNotEmpty()) {
            val eldest = mem.entries.iterator().next()
            memBytes -= eldest.value.json.length * 2L
            mem.remove(eldest.key)
        }
    }
    private fun memDrop(key: String) = synchronized(mem) {
        val prev = mem.remove(key)
        if (prev != null) memBytes -= prev.json.length * 2L
    }

    /** Bumped every time an episode list lands (see [putEpisodes]): poster
     *  Dub/Sub pills collect this so a grid that is already on screen gains
     *  its pills the moment some title's episodes arrive, without polling. */
    private val _epRevision = MutableStateFlow(0)
    val epRevision: StateFlow<Int> = _epRevision.asStateFlow()

    private fun ctx(): Context = HikariApp.instance.applicationContext

    private fun dir(): File = File(ctx().filesDir, "metacache").apply { mkdirs() }

    /** Inline `data:` payloads (base64 posters) must never sit in the memory
     *  mirror: one catalogue page of them is tens of MB. Big ones spill to a
     *  sidecar file and the JSON keeps a tiny token instead. */
    private const val DATA_TOKEN = "mcf:"
    private const val DATA_MIN = 8192

    private fun sha1Hex(s: String): String = runCatching {
        val d = java.security.MessageDigest.getInstance("SHA-1")
        d.update(s.toByteArray(Charsets.UTF_8))
        d.digest().joinToString("") { "%02x".format(it) }
    }.getOrNull() ?: (s.hashCode().toUInt().toString(16) + s.length.toString(16))

    /** Writes via tmp + rename so an app kill mid-write never corrupts cache JSON. */
    private fun writeAtomically(target: File, text: String) {
        target.parentFile?.mkdirs()
        val tmp = File(target.parent, target.name + ".tmp")
        tmp.writeText(text)
        if (!tmp.renameTo(target)) target.writeText(text)
    }

    private fun storeUrl(u: String?): String? {
        if (u == null || u.length < DATA_MIN || !u.startsWith("data:", ignoreCase = true)) return u
        val h = sha1Hex(u)
        runCatching {
            val f = File(dir(), "u$h.txt")
            if (!f.exists()) writeAtomically(f, u)
        }
        return DATA_TOKEN + h
    }

    private fun resolveUrl(u: String?): String? {
        if (u == null || !u.startsWith(DATA_TOKEN)) return u
        return runCatching {
            File(dir(), "u" + u.removePrefix(DATA_TOKEN) + ".txt")
                .takeIf { it.exists() }?.readText()
        }.getOrNull()
    }

    private fun file(key: String): File {
        val a = key.hashCode().toUInt().toString(16)
        val b = (key.hashCode() * 31 + key.length).toUInt().toString(16)
        return File(dir(), "k$a-$b.json")
    }

    private fun read(key: String, ttlMs: Long): JSONObject? {
        val now = System.currentTimeMillis()
        val held = memGet(key)
        val payload = held ?: runCatching {
            val f = file(key)
            if (!f.exists()) return@runCatching null
            val o = JSONObject(f.readText())
            Payload(o.optString("p"), o.optLong("at")).also { memPut(key, it) }
        }.getOrNull() ?: return null
        if (ttlMs > 0 && now - payload.at > ttlMs) {
            memDrop(key)
            return null
        }
        return runCatching { JSONObject(payload.json) }.getOrNull()
    }

    private fun write(key: String, payload: JSONObject) {
        val at = System.currentTimeMillis()
        val json = payload.toString()
        memPut(key, Payload(json, at))
        runCatching {
            writeAtomically(file(key), JSONObject().put("at", at).put("p", json).toString())
            trim()
        }
    }

    /** Keeps the directory bounded, newest first, so the cache can never grow
     *  without limit on a phone that browses for months. */
    private fun trim() {
        val all = dir().listFiles() ?: return
        if (all.size <= MAX_FILES) return
        val doomed = all.sortedBy { it.lastModified() }.take(all.size - MAX_FILES)
        doomed.forEach { runCatching { it.delete() } }
    }

    // ---- Catalogue pages -----------------------------------------------------

    fun catalogKey(providerId: String, ref: CatalogRef, page: Int): String =
        "cat|$providerId|${ref.type}|${ref.id}|$page"

    fun cachedCatalog(key: String, ttlMs: Long = CATALOG_TTL_MS): List<MediaItem>? {
        val o = read(key, ttlMs) ?: return null
        val arr = o.optJSONArray("items") ?: return null
        val list = (0 until arr.length()).mapNotNull { i ->
            runCatching { itemOf(arr.getJSONObject(i)) }.getOrNull()
        }
        return list.takeIf { it.isNotEmpty() }
    }

    fun putCatalog(key: String, items: List<MediaItem>) {
        if (items.isEmpty()) return
        val arr = JSONArray()
        items.forEach { arr.put(itemJson(it)) }
        write(key, JSONObject().put("items", arr))
    }

    // ---- Title meta ----------------------------------------------------------

    fun metaKey(uniqueId: String): String = "meta|v${appVer()}|s${sourcesEpoch()}|$uniqueId"

    fun mangaMetaKey(providerId: String, mangaUrl: String): String = "metamanga|$providerId|$mangaUrl"

    fun cachedMeta(key: String, ttlMs: Long = META_TTL_MS): MediaItem? {
        val o = read(key, ttlMs) ?: return null
        return runCatching { itemOf(o.getJSONObject("item")) }.getOrNull()
    }

    /** Returns cached title meta even when past [META_TTL_MS], paired with whether
     *  it is still fresh inside [META_TTL_MS], for instant stale-while-revalidate. */
    fun cachedMetaWithFreshness(key: String, ttlMs: Long = META_TTL_MS): Pair<MediaItem, Boolean>? {
        val now = System.currentTimeMillis()
        val held = memGet(key)
        val payload = held ?: runCatching {
            val f = file(key)
            if (!f.exists()) return@runCatching null
            val o = JSONObject(f.readText())
            Payload(o.optString("p"), o.optLong("at")).also { memPut(key, it) }
        }.getOrNull() ?: return null
        val obj = runCatching { JSONObject(payload.json) }.getOrNull() ?: return null
        val item = runCatching { itemOf(obj.getJSONObject("item")) }.getOrNull() ?: return null
        val fresh = now - payload.at <= ttlMs
        return item to fresh
    }

    fun putMeta(key: String, item: MediaItem) {
        write(key, JSONObject().put("item", itemJson(item)))
    }

    // ---- Home feed disk snapshots (catalog-only, never video servers) ------

    data class HomeSnapshot(
        val rows: List<CatalogRow>,
        val atMs: Long,
        val fresh: Boolean,
    )

    private const val HOME_DISK_MAX_AGE_MS = 72L * 60 * 60 * 1000L
    private const val HOME_SOFT_FRESH_MS = 12L * 60 * 1000L
    private const val HOME_SNAPSHOT_MAX_FILES = 24

    private fun homeDir(): File = File(ctx().filesDir, "home_snapshots").apply { mkdirs() }

    private fun homeFile(feedKey: String): File = File(homeDir(), "h_${sha1Hex(feedKey)}.json")

    private fun trimHomeDir() {
        val all = homeDir().listFiles()?.filter { !it.name.endsWith(".tmp") } ?: return
        if (all.size <= HOME_SNAPSHOT_MAX_FILES) return
        all.sortedBy { it.lastModified() }
            .take(all.size - HOME_SNAPSHOT_MAX_FILES)
            .forEach { runCatching { it.delete() } }
    }

    fun cachedHomeSnapshot(
        feedKey: String,
        installedIds: Set<String>? = null,
        enabledIds: Set<String>? = null,
        maxAgeMs: Long = HOME_DISK_MAX_AGE_MS,
        softFreshMs: Long = HOME_SOFT_FRESH_MS,
    ): HomeSnapshot? {
        val f = runCatching { homeFile(feedKey) }.getOrNull() ?: return null
        if (!f.exists()) return null
        val root = runCatching { JSONObject(f.readText()) }.getOrNull() ?: return null
        if (root.optInt("appVer", -1) != appVer()) return null
        val at = root.optLong("at", 0L)
        if (at <= 0L) return null
        val age = System.currentTimeMillis() - at
        if (age > maxAgeMs) return null
        val arr = root.optJSONArray("rows") ?: return null
        val filterByProviders = !installedIds.isNullOrEmpty() && enabledIds != null
        val out = ArrayList<CatalogRow>(arr.length())
        for (i in 0 until arr.length()) {
            val ro = arr.optJSONObject(i) ?: continue
            val pid = ro.optString("providerId")
            val isBuiltin = pid == "tmdb" || pid.startsWith("anime") || pid.startsWith("tracker:")
            if (filterByProviders && pid.isNotBlank() && !isBuiltin) {
                if (pid !in enabledIds!!) continue
            }
            val itemsArr = ro.optJSONArray("items") ?: continue
            val items = ArrayList<MediaItem>(itemsArr.length())
            for (j in 0 until itemsArr.length()) {
                val rawItem = runCatching { itemOf(itemsArr.getJSONObject(j)) }.getOrNull() ?: continue
                val rewrittenPoster = CloneHosts.rewriteGlobal(rawItem.posterUrl) ?: rawItem.posterUrl
                val rewrittenBackdrop = CloneHosts.rewriteGlobal(rawItem.backdropUrl) ?: rawItem.backdropUrl
                if (!PosterLoader.isCacheTokenValid(rewrittenPoster)) continue
                val item = if (rewrittenPoster == rawItem.posterUrl && rewrittenBackdrop == rawItem.backdropUrl) {
                    rawItem
                } else {
                    rawItem.copy(posterUrl = rewrittenPoster, backdropUrl = rewrittenBackdrop)
                }
                items += item
            }
            if (items.isEmpty()) continue
            out += CatalogRow(
                providerId = pid,
                providerName = ro.optString("providerName"),
                title = ro.optString("title"),
                items = items,
                key = ro.optString("key"),
                catalogId = ro.optString("catalogId"),
                type = runCatching { MediaType.valueOf(ro.optString("type", "UNKNOWN")) }
                    .getOrDefault(MediaType.UNKNOWN),
                rawType = ro.optString("rawType", ""),
            )
        }
        if (out.isEmpty()) return null
        return HomeSnapshot(rows = out, atMs = at, fresh = age <= softFreshMs)
    }

    fun putHomeSnapshot(feedKey: String, rows: List<CatalogRow>) {
        if (rows.isEmpty()) return
        runCatching {
            val arr = JSONArray()
            rows.take(120).forEach { r ->
                if (r.items.isEmpty()) return@forEach
                val itemsArr = JSONArray()
                r.items.take(40).forEach { item ->
                    val p = PosterLoader.tokenize(item.posterUrl)
                    val b = PosterLoader.tokenize(item.backdropUrl)
                    val compact = if (p == item.posterUrl && b == item.backdropUrl) item
                    else item.copy(posterUrl = p, backdropUrl = b)
                    itemsArr.put(itemJson(compact))
                }
                if (itemsArr.length() == 0) return@forEach
                arr.put(
                    JSONObject()
                        .put("providerId", r.providerId)
                        .put("providerName", r.providerName)
                        .put("title", r.title)
                        .put("key", r.key)
                        .put("catalogId", r.catalogId)
                        .put("type", r.type.name)
                        .put("rawType", r.rawType)
                        .put("items", itemsArr)
                )
            }
            if (arr.length() == 0) return
            val root = JSONObject()
                .put("at", System.currentTimeMillis())
                .put("appVer", appVer())
                .put("rows", arr)
            writeAtomically(homeFile(feedKey), root.toString())
            trimHomeDir()
        }
    }

    // ---- Episode lists -------------------------------------------------------

fun episodesKey(uniqueId: String): String = "eps|${episodesEpoch()}|v${appVer()}|s${sourcesEpoch()}|$uniqueId"

    fun cachedEpisodes(key: String, ttlMs: Long = EPISODES_TTL_MS): List<Episode>? {
        val o = read(key, ttlMs) ?: return null
        val arr = o.optJSONArray("episodes") ?: return null
        val list = (0 until arr.length()).mapNotNull { i ->
            runCatching {
                val e = arr.getJSONObject(i)
                Episode(
                    number = e.getInt("number"),
                    id = e.getString("id"),
                    name = e.stringOrNull("name"),
                    image = resolveUrl(e.stringOrNull("image")),
                    season = e.optInt("season", 1),
                    overview = e.stringOrNull("overview"),
                    released = e.stringOrNull("released"),
                    rating = if (e.isNull("rating")) null else e.optDouble("rating").takeIf { it > 0.0 },
                    runtime = if (e.isNull("runtime")) null else e.optInt("runtime").takeIf { it > 0 },
                )
            }.getOrNull()
        }
        return list.takeIf { it.isNotEmpty() }
    }

    fun putEpisodes(key: String, episodes: List<Episode>) {
        if (episodes.isEmpty()) return
        val arr = JSONArray()
        episodes.forEach { e ->
            arr.put(
                JSONObject().apply {
                    put("number", e.number)
                    put("id", e.id)
                    e.name?.let { put("name", it) }
                    e.image?.let { put("image", storeUrl(it)) }
                    put("season", e.season)
                    e.overview?.let { put("overview", it) }
                    e.released?.let { put("released", it) }
                    e.rating?.let { put("rating", it) }
                    e.runtime?.let { put("runtime", it) }
                }
            )
        }
        write(key, JSONObject().put("episodes", arr))
        runCatching { _epRevision.value += 1 }
    }

    fun evictEpisodes(uniqueId: String) = evictEpisodesKey(episodesKey(uniqueId))

    fun evictEpisodesKey(key: String) {
        memDrop(key)
        runCatching { file(key).delete() }
    }

    /** True when a cached episode list exists for [uniqueId] (memory or disk),
     *  however old — the thing CloudStream never keeps, and the input a stale
     *  lookup most likely replayed. Cheap presence check: parses nothing. */
    fun hasEpisodes(uniqueId: String): Boolean {
        val key = episodesKey(uniqueId)
        if (synchronized(mem) { mem.containsKey(key) }) return true
        return runCatching { file(key).exists() }.getOrDefault(false)
    }

    // ---- Serialization -------------------------------------------------------

    private fun JSONObject.stringOrNull(key: String): String? =
        if (isNull(key)) null else optString(key).takeIf { it.isNotEmpty() }

    private fun itemJson(i: MediaItem): JSONObject = JSONObject().apply {
        put("providerId", i.providerId)
        put("id", i.id)
        put("title", i.title)
        put("type", i.type.name)
        i.posterUrl?.let { put("posterUrl", storeUrl(it)) }
        i.year?.let { put("year", it) }
        i.overview?.let { put("overview", it) }
        if (i.genres.isNotEmpty()) put("genres", JSONArray(i.genres))
        i.backdropUrl?.let { put("backdropUrl", storeUrl(it)) }
        if (i.rawType.isNotEmpty()) put("rawType", i.rawType)
        i.rating?.let { put("rating", it) }
        if (i.originalTitle.isNotEmpty()) put("originalTitle", i.originalTitle)
        if (i.nsfw) put("nsfw", true)
        i.quality?.let { put("quality", it) }
        i.nextEpisodeDate?.let { put("nextEpisodeDate", it) }
        i.metadataSource?.let { put("metadataSource", it) }
    }

    private fun itemOf(o: JSONObject): MediaItem = MediaItem(
        providerId = o.getString("providerId"),
        id = o.getString("id"),
        title = o.getString("title"),
        type = runCatching { MediaType.valueOf(o.optString("type", "UNKNOWN")) }
            .getOrDefault(MediaType.UNKNOWN),
        posterUrl = resolveUrl(o.stringOrNull("posterUrl")),
        year = if (o.isNull("year")) null else o.optInt("year"),
        overview = o.stringOrNull("overview"),
        genres = o.optJSONArray("genres")?.let { a -> (0 until a.length()).map { a.getString(it) } }
            .orEmpty(),
        backdropUrl = resolveUrl(o.stringOrNull("backdropUrl")),
        rawType = o.optString("rawType", ""),
        rating = if (o.isNull("rating")) null else o.optDouble("rating"),
        originalTitle = o.optString("originalTitle", ""),
        nsfw = o.optBoolean("nsfw", false),
        quality = o.stringOrNull("quality"),
        nextEpisodeDate = o.stringOrNull("nextEpisodeDate"),
        metadataSource = o.stringOrNull("metadataSource"),
    )
}
