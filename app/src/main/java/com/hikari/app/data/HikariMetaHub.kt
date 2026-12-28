package com.hikari.app.data

import com.hikari.app.HikariApp
import com.hikari.app.net.Http
import com.hikari.app.nuvio.TmdbResolver
import com.hikari.app.providers.StremioAddon
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

/**
 * KizaKu-parity metadata & episode hub ported natively to Hikari (`org.json` +
 * OkHttp + coroutines — zero extra dependencies).
 *
 * Principles (mirrors KizaKu's `MetaAddonHub` + `MetaAddonConfig` +
 * `BuiltInMetadataClient`):
 *  1. **User-enabled addons always come first, in exact toggle order.** No
 *     hardcoded "first" addon jumps ahead of what the user turned ON. Turning
 *     any addon OFF immediately skips it and falls through to the next ON
 *     addon.
 *  2. **Single-flight RAM + disk cache per `(addonId, typeSeg, id)`.** Opening
 *     a Detail page hits each enabled addon ONCE total instead of 5–6× across
 *     `metaFor`, `loadShelves`, `episodesFor`, and `fillEpisodeImages` — and
 *     toggling an addon ON/OFF never invalidates another addon's cached doc.
 *  3. **Instant ID resolution without wasting TMDB text fetches.** Recognizes
 *     `tt…`, `tmdb:N`, `tmdb-N`, and numeric IDs on TMDB / NUVIO / STREMIO
 *     providers immediately (0ms). Bridges `tmdb:N` → `tt…` via cached
 *     external_ids lookup, and for non-TMDB scrapers falls back to keyless
 *     Cinemeta title search if TMDB cannot resolve an ID.
 *  4. **Full field parsing & field-by-field merging.** Details, status,
 *     certification, country, language, release date, runtime, rating, votes,
 *     genres, director, writers, cast (w/ roles & photos), trailers
 *     (`trailers[]` + `trailerStreams[]`), production companies/networks,
 *     logo, similar, and full `videos[]` seasons/episodes (incl. Season 0
 *     Specials and upcoming/TBA).
 *  5. **Keyless fallbacks ONLY for empty shelves** (never overrides any enabled
 *     addon or TMDB): TVMaze network/studio lookup for TV shows, YouTubio →
 *     Streailer for trailers, More Like This for similar titles.
 *  6. **Playback ownership is never mutated.** Site-scraper episode IDs stay
 *     owned by their extension.
 */
object HikariMetaHub {

    // Keyless endpoints (exact parity with KizaKu MetaAddonConfig / BuiltInMetadataClient)
    const val CINEMETA_BASE_URL = "https://v3-cinemeta.strem.io"
    private const val TVMAZE_BASE_URL = "https://api.tvmaze.com"
    private const val YOUTUBIO_BASE_URL = "https://youtubio.elfhosted.com/%7B%7D"
    private const val STREAILER_BASE_URL = "https://streailer.elfhosted.com"
    private const val MORE_LIKE_THIS_BASE_URL = "https://bbab4a35b833-more-like-this.baby-beamup.club"

    private const val MEM_TTL_MS = 15L * 60 * 1000
    private const val DISK_TTL_MS = 7L * 24 * 60 * 60 * 1000
    private const val MISS_TTL_MS = 90L * 1000
    private const val MEM_MAX = 240
    private const val DISK_MAX = 320
    private const val ID_CACHE_MAX = 400
    private const val ADDON_TIMEOUT_MS = 4_000L
    private const val FALLBACK_TIMEOUT_MS = 2_800L
    private const val MAX_SIMILAR = 14

    private val IMDB_RE = Regex("tt\\d{7,10}", RegexOption.IGNORE_CASE)
    private val DETAIL_TYPE_RE = Regex("/(movie|series)/", RegexOption.IGNORE_CASE)
    private val TRAILER_NOISE_RE = Regex(
        "\\b(reaction|review|explained|breakdown|ending|recap|analysis|parody|mashup|edit|amv|ost|soundtrack|music video|lyric|scene|clip|full movie|behind the scenes)\\b",
        RegexOption.IGNORE_CASE,
    )

    private data class CacheEntry(val at: Long, val json: String?)
    private data class ListCacheEntry<T>(val at: Long, val value: T)

    private val docMem = ConcurrentHashMap<String, CacheEntry>()
    private val inflightDocs = ConcurrentHashMap<String, CompletableDeferred<JSONObject?>>()
    private val idBridgeMem = ConcurrentHashMap<String, ListCacheEntry<List<String>>>()
    private val tmdbToImdbMem = ConcurrentHashMap<String, ListCacheEntry<String>>()
    private val trailerFallbackMem = ConcurrentHashMap<String, ListCacheEntry<List<Trailer>>>()
    private val networkFallbackMem = ConcurrentHashMap<String, ListCacheEntry<List<CompanyRef>>>()
    private val similarFallbackMem = ConcurrentHashMap<String, ListCacheEntry<List<MediaItem>>>()

    fun clearMemory() {
        docMem.clear()
        idBridgeMem.clear()
        tmdbToImdbMem.clear()
        trailerFallbackMem.clear()
        networkFallbackMem.clear()
        similarFallbackMem.clear()
        synchronized(diskLock) {
            diskRoot = null
            diskLoaded = false
        }
    }

    @Volatile
    private var diskLoaded = false
    private val diskLock = Any()
    private var diskRoot: JSONObject? = null

    private fun cacheDir(): File? = runCatching {
        File(HikariApp.instance.filesDir, "meta_hub").apply { mkdirs() }
    }.getOrNull()

    private fun diskFile(): File? = cacheDir()?.let { File(it, "docs-v1.json") }

    private fun ensureDiskLoaded(): JSONObject {
        diskRoot?.let { return it }
        synchronized(diskLock) {
            diskRoot?.let { return it }
            val loaded = runCatching {
                val f = diskFile()
                if (f != null && f.exists()) JSONObject(f.readText()) else JSONObject()
            }.getOrDefault(JSONObject())
            diskRoot = loaded
            diskLoaded = true
            return loaded
        }
    }

    private fun readDocDisk(key: String): JSONObject? = runCatching {
        val root = ensureDiskLoaded()
        val entry = root.optJSONObject(key) ?: return@runCatching null
        if (System.currentTimeMillis() - entry.optLong("at") > DISK_TTL_MS) return@runCatching null
        entry.optJSONObject("d")
    }.getOrNull()

    private fun writeDocDisk(key: String, doc: JSONObject) {
        runCatching {
            synchronized(diskLock) {
                val root = ensureDiskLoaded()
                root.put(key, JSONObject().put("at", System.currentTimeMillis()).put("d", doc))
                while (root.length() > DISK_MAX) {
                    val oldest = root.keys().asSequence().toList()
                        .minByOrNull { root.optJSONObject(it)?.optLong("at") ?: 0L } ?: break
                    root.remove(oldest)
                }
                diskFile()?.writeText(root.toString())
            }
        }
    }

    private fun trimMap(map: ConcurrentHashMap<*, *>, max: Int) {
        if (map.size <= max) return
        val drop = map.size - max + 16
        val iter = map.keys.iterator()
        var removed = 0
        while (iter.hasNext() && removed < drop) {
            iter.next()
            iter.remove()
            removed++
        }
    }

    private fun enc(value: String): String =
        runCatching { URLEncoder.encode(value, "UTF-8").replace("+", "%20") }.getOrDefault(value)

    private fun getJsonTimed(url: String, timeoutSec: Int = 4): JSONObject? = runCatching {
        val text = Http.getStringQuietTimed(
            url,
            mapOf("Accept" to "application/json", "User-Agent" to "Hikari/1.0"),
            timeoutSec = timeoutSec,
        ) ?: return@runCatching null
        if (text.isBlank()) return@runCatching null
        JSONObject(text)
    }.getOrNull()

    // ============================================================ ID HELPERS

    /** True for providers whose numeric item IDs are real TMDB IDs (e.g.
     *  TMDB Browse, Nuvio scrapers like 1Shows, or explicit tmdb: rows). */
    private fun isTmdbBackedProvider(item: MediaItem): Boolean {
        val pid = item.providerId.lowercase(Locale.US)
        if (pid == "tmdb" || pid.startsWith("tmdb|") || item.rawType.equals("tmdb", true)) return true
        if (pid.startsWith("nuvio|")) return true
        val pType = runCatching { HikariApp.instance.providers.byId(item.providerId)?.config?.type }.getOrNull()
        return pType == ProviderType.NUVIO
    }

    /** Direct-ID-only candidates (zero network, zero recursion). */
    fun directIdCandidates(item: MediaItem): List<String> {
        val out = LinkedHashSet<String>()
        val id = item.id.trim()
        if (id.isNotEmpty()) {
            if (id.startsWith("tt", ignoreCase = true) && id.length >= 8) {
                out += id.substringBefore(':').lowercase(Locale.US)
            } else if (id.startsWith("tmdb:", ignoreCase = true) || id.startsWith("tmdb-", ignoreCase = true)) {
                val digits = id.substringAfter(':').substringAfter('-').takeWhile { it.isDigit() }
                if (digits.isNotEmpty()) out += "tmdb:$digits"
                else out += id
            } else if (id.startsWith("kitsu:", ignoreCase = true) ||
                id.startsWith("mal:", ignoreCase = true) ||
                id.startsWith("tvdb:", ignoreCase = true) ||
                id.startsWith("anilist:", ignoreCase = true)
            ) {
                out += id
            } else if (id.all { it.isDigit() } && isTmdbBackedProvider(item)) {
                out += "tmdb:$id"
            } else {
                out += id
            }
        }
        return out.toList().take(4)
    }

    /** Lightweight cached `tmdb:N` → `tt…` bridge (does NOT touch TMDB text
     *  metadata; uses Hikari's existing external_ids endpoint). */
    private suspend fun tmdbToImdbCached(digits: String, isMovie: Boolean): String? {
        if (digits.isBlank() || !digits.all { it.isDigit() }) return null
        val kind = if (isMovie) "movie" else "tv"
        val key = "$kind|$digits"
        val now = System.currentTimeMillis()
        tmdbToImdbMem[key]?.let { (at, value) ->
            val ttl = if (value.isNotEmpty()) MEM_TTL_MS * 4 else MISS_TTL_MS
            if (now - at < ttl) return value.ifBlank { null }
        }
        val got = runCatching {
            withTimeoutOrNull(2_200L) {
                TmdbBrowse.imdbId(digits, kind)
            }
        }.getOrNull()?.trim()?.takeIf { it.startsWith("tt", ignoreCase = true) && it.length >= 8 }
        trimMap(tmdbToImdbMem, ID_CACHE_MAX)
        tmdbToImdbMem[key] = ListCacheEntry(now, got.orEmpty())
        return got
    }

    /** Keyless Cinemeta catalog search (`title` + optional `year` → `tt…`),
     *  used ONLY when `TmdbResolver` cannot find an ID for a non-TMDB title
     *  AND an enabled addon accepts IMDb IDs (or Cinemeta is enabled). */
    private suspend fun cinemetaSearchImdb(item: MediaItem): String? = withContext(Dispatchers.IO) {
        val q = item.searchTitle.trim()
        if (q.length < 2) return@withContext null
        val seg = if (item.type == MediaType.MOVIE) "movie" else "series"
        val root = getJsonTimed(
            "$CINEMETA_BASE_URL/catalog/$seg/top/search=${enc(q)}.json",
            timeoutSec = 3,
        ) ?: return@withContext null
        val metas = root.optJSONArray("metas") ?: return@withContext null
        val variants = runCatching {
            item.allTitles.flatMap { TmdbMeta.queryVariants(it) }
        }.getOrDefault(listOf(q))
        var bestId: String? = null
        var bestScore = 0
        for (i in 0 until metas.length()) {
            val o = metas.optJSONObject(i) ?: continue
            val cid = o.optString("id").trim()
            if (!cid.startsWith("tt", ignoreCase = true) || cid.length < 8) continue
            val name = o.optString("name").trim()
            if (name.isEmpty()) continue
            var score = 0
            for (v in variants) {
                score = maxOf(score, runCatching { TmdbMeta.titleScore(v, name) }.getOrDefault(0))
            }
            if (score < 40) continue
            val y = o.optString("releaseInfo").take(4).toIntOrNull()
                ?: o.optString("released").take(4).toIntOrNull()
            if (y != null && item.year != null && item.year > 0) {
                val diff = abs(y - item.year)
                score += when {
                    diff == 0 -> 25
                    diff == 1 -> 10
                    diff > 2 -> -40
                    else -> 0
                }
            }
            if (score > bestScore) {
                bestScore = score
                bestId = cid.lowercase(Locale.US)
            }
        }
        if (bestScore >= 40) bestId else null
    }

    /** Full candidate ID list (`tt…`, `tmdb:N`, raw id) — cached in memory so
     *  every addon and every call on the same Detail open shares it in 0ms. */
    suspend fun resolvedIdCandidates(
        item: MediaItem,
        allowCinemetaSearch: Boolean = true,
    ): List<String> = withContext(Dispatchers.IO) {
        val bridgeKey = "${item.providerId}|${item.type}|${item.id}|${item.searchTitle.lowercase(Locale.US)}|${item.year ?: 0}|$allowCinemetaSearch"
        val now = System.currentTimeMillis()
        idBridgeMem[bridgeKey]?.let { (at, list) ->
            val ttl = if (list.isNotEmpty()) MEM_TTL_MS else MISS_TTL_MS
            if (now - at < ttl) return@withContext list
        }
        val out = LinkedHashSet<String>()
        val direct = directIdCandidates(item)
        out.addAll(direct)

        val isMovie = item.type == MediaType.MOVIE
        val existingImdb = out.firstOrNull { it.startsWith("tt", ignoreCase = true) && it.length >= 8 }
        val existingTmdbDigits = out.firstOrNull { it.startsWith("tmdb:", ignoreCase = true) }
            ?.substringAfter(':')?.takeWhile { it.isDigit() }?.takeIf { it.isNotEmpty() }

        if (existingImdb == null && !existingTmdbDigits.isNullOrBlank()) {
            // Instant bridge for TMDB/Nuvio titles (e.g. 1Shows `224377` -> `tt...`)
            tmdbToImdbCached(existingTmdbDigits, isMovie)?.let { out += it }
        }

        if (out.none { it.startsWith("tt", ignoreCase = true) || it.startsWith("tmdb:", ignoreCase = true) } &&
            item.title.isNotBlank()
        ) {
            val resolved = runCatching {
                withTimeoutOrNull(2_500L) { TmdbResolver.resolve(item) }
            }.getOrNull()
            val rDigits = resolved?.tmdbId?.trim()?.takeIf { it.isNotEmpty() && it.all { c -> c.isDigit() } }
            if (rDigits != null) {
                out += "tmdb:$rDigits"
                tmdbToImdbCached(rDigits, resolved.mediaType.equals("movie", true))?.let { out += it }
            }
        }

        if (allowCinemetaSearch &&
            out.none { it.startsWith("tt", ignoreCase = true) } &&
            item.title.isNotBlank()
        ) {
            cinemetaSearchImdb(item)?.let { out += it }
        }

        // Prioritize `tt…` and `tmdb:N` ahead of bare provider-internal IDs so
        // Cinemeta, AIOMetadata, and TMDB addons hit on the very first request.
        val sorted = out.sortedBy { id ->
            when {
                id.startsWith("tt", ignoreCase = true) -> 0
                id.startsWith("tmdb:", ignoreCase = true) -> 1
                id.startsWith("kitsu:", ignoreCase = true) || id.startsWith("mal:", ignoreCase = true) -> 2
                else -> 3
            }
        }.take(4)

        trimMap(idBridgeMem, ID_CACHE_MAX)
        idBridgeMem[bridgeKey] = ListCacheEntry(now, sorted)
        sorted
    }

    fun typeSegments(item: MediaItem): List<String> {
        val raw = item.rawType.trim().lowercase(Locale.US)
        val defaults = if (item.type == MediaType.MOVIE) listOf("movie") else listOf("series", "tv")
        return (listOf(raw) + defaults).filter { it.isNotBlank() }.distinct()
    }

    // ============================================================ TRUST GATE

    fun isTrustedDoc(item: MediaItem, doc: JSONObject, sentIds: List<String> = emptyList()): Boolean {
        val rawId = item.id.trim().lowercase(Locale.US)
        val accepted = HashSet<String>()
        if (rawId.isNotEmpty()) accepted += rawId
        val digits = rawId.removePrefix("tmdb:").removePrefix("tmdb-").takeWhile { it.isDigit() }
        if (digits.isNotEmpty() && (rawId.startsWith("tmdb:") || rawId.startsWith("tmdb-") || isTmdbBackedProvider(item))) {
            accepted += digits
            accepted += "tmdb:$digits"
        }
        for (s in sentIds) {
            val sl = s.trim().lowercase(Locale.US)
            if (sl.isBlank()) continue
            accepted += sl
            if (sl.startsWith("tmdb:")) accepted += sl.substringAfter(':')
        }
        val echoed = listOf(
            doc.optString("id"),
            doc.optString("imdb_id"),
            doc.optString("_imdbId"),
            doc.optString("_tmdbId"),
            doc.optString("tmdb_id"),
            doc.optString("moviedb_id"),
            doc.optString("_tvdbId"),
        ).map { it.trim().lowercase(Locale.US) }.filter { it.isNotBlank() && it != "null" }
        if (accepted.any { a -> echoed.any { it == a } }) return true

        val name = doc.optString("name").trim()
        if (name.isEmpty() || name.equals("null", true)) return false
        val variants = runCatching {
            item.allTitles.flatMap { TmdbMeta.queryVariants(it) }
        }.getOrDefault(listOf(item.title))
        if (variants.isEmpty()) return false
        var best = 0
        for (v in variants) {
            best = maxOf(best, runCatching { TmdbMeta.titleScore(v, name) }.getOrDefault(0))
        }
        if (best < 25) return false
        val y = doc.optString("releaseInfo").take(4).toIntOrNull()
            ?: doc.optString("released").take(4).toIntOrNull()
            ?: doc.optString("year").take(4).toIntOrNull()
        if (y != null && item.year != null && item.year > 0 && abs(y - item.year) > 2) return false
        return true
    }

    // ============================================================ DOC FETCH

    private suspend fun fetchSingleAddonDoc(
        addon: StremioAddon,
        item: MediaItem,
        ids: List<String>,
        segs: List<String>,
    ): JSONObject? {
        val now = System.currentTimeMillis()
        for (id in ids) {
            for (seg in segs) {
                val supported = runCatching { addon.supportsMeta(seg, id) }.getOrDefault(false)
                if (!supported) continue
                val key = "${addon.config.id}|$seg|${id.lowercase(Locale.US)}"
                docMem[key]?.let { entry ->
                    val ttl = if (entry.json != null) MEM_TTL_MS else MISS_TTL_MS
                    if (now - entry.at < ttl) {
                        val parsed = entry.json?.let { runCatching { JSONObject(it) }.getOrNull() }
                        if (parsed != null && isTrustedDoc(item, parsed, ids)) return parsed
                        if (entry.json == null) continue
                    }
                }
                readDocDisk(key)?.let { diskDoc ->
                    if (isTrustedDoc(item, diskDoc, ids)) {
                        trimMap(docMem, MEM_MAX)
                        docMem[key] = CacheEntry(now, diskDoc.toString())
                        return diskDoc
                    }
                }
                val deferred = CompletableDeferred<JSONObject?>()
                val existing = inflightDocs.putIfAbsent(key, deferred)
                val fetched = if (existing != null) {
                    runCatching { existing.await() }.getOrNull()
                } else {
                    try {
                        val doc = runCatching {
                            withTimeoutOrNull(ADDON_TIMEOUT_MS) { addon.fetchMetaDoc(seg, id) }
                        }.getOrNull()
                        val valid = doc?.takeIf { isTrustedDoc(item, it, ids) }
                        trimMap(docMem, MEM_MAX)
                        docMem[key] = CacheEntry(System.currentTimeMillis(), valid?.toString())
                        if (valid != null) writeDocDisk(key, valid)
                        deferred.complete(valid)
                        valid
                    } catch (t: Throwable) {
                        deferred.complete(null)
                        null
                    } finally {
                        inflightDocs.remove(key)
                    }
                }
                if (fetched != null) return fetched
            }
        }
        return null
    }

    /**
     * Fetches trusted `/meta` documents from every enabled [StremioAddon] in
     * **parallel**, preserving exact user list order in the returned list.
     * Identical calls across `metaFor`, `loadShelves`, `episodesFor`, and
     * `fillEpisodeImages` share a single cached + single-flight network call.
     */
    suspend fun fetchDocs(
        item: MediaItem,
        addons: List<StremioAddon>,
    ): List<MetaSources.ShelfDoc> = withContext(Dispatchers.IO) {
        val active = addons.filter { it.config.enabled }
        if (active.isEmpty()) return@withContext emptyList()
        val allowCinemetaSearch = active.any {
            val info = it.cachedManifestMetaInfo()
            it.config.url.contains("cinemeta", true) ||
                it.cleanDisplayName().contains("cinemeta", true) ||
                info.idPrefixes.isEmpty() ||
                info.idPrefixes.any { p -> p.equals("tt", true) }
        }
        val ids = resolvedIdCandidates(item, allowCinemetaSearch = allowCinemetaSearch)
        if (ids.isEmpty()) return@withContext emptyList()
        val segs = typeSegments(item)
        val out = ArrayList<MetaSources.ShelfDoc>(active.size)
        runCatching {
            coroutineScope {
                val jobs = active.map { addon ->
                    async(Dispatchers.IO) {
                        fetchSingleAddonDoc(addon, item, ids, segs)
                    }
                }
                for (i in active.indices) {
                    val doc = runCatching { jobs[i].await() }.getOrNull() ?: continue
                    val addon = active[i]
                    out += MetaSources.ShelfDoc(
                        source = addon.cleanDisplayName(),
                        doc = doc,
                        providerId = addon.config.id,
                    )
                }
            }
        }
        out
    }

    // ============================================================ KEYLESS FALLBACKS
    // Called ONLY when all enabled addons (and TMDB if ON) left a shelf empty.
    // Never overrides any addon or TMDB value.

    /** TVMaze keyless lookup for TV show network/webChannel & status/country
     *  when Cinemeta/addons omit `production_companies` and `networks`. */
    suspend fun fallbackCompanies(
        item: MediaItem,
        imdbId: String?,
    ): List<CompanyRef> = withContext(Dispatchers.IO) {
        if (item.type == MediaType.MOVIE) return@withContext emptyList()
        val cleanImdb = imdbId?.trim()?.takeIf { it.startsWith("tt", true) && it.length >= 8 }
        val key = "${cleanImdb ?: ""}|${item.searchTitle.lowercase(Locale.US)}"
        val now = System.currentTimeMillis()
        networkFallbackMem[key]?.let { (at, value) ->
            val ttl = if (value.isNotEmpty()) MEM_TTL_MS * 4 else MISS_TTL_MS
            if (now - at < ttl) return@withContext value
        }
        val show = (if (cleanImdb != null) {
            getJsonTimed("$TVMAZE_BASE_URL/lookup/shows?imdb=${enc(cleanImdb)}", timeoutSec = 3)
        } else null) ?: if (item.searchTitle.length >= 2) {
            getJsonTimed("$TVMAZE_BASE_URL/singlesearch/shows?q=${enc(item.searchTitle)}", timeoutSec = 3)
        } else null

        val out = ArrayList<CompanyRef>(4)
        if (show != null) {
            val showName = show.optString("name").trim()
            val titleOk = cleanImdb != null || (showName.isNotEmpty() && runCatching {
                item.allTitles.any { TmdbMeta.titleScore(it, showName) >= 45 }
            }.getOrDefault(false))
            if (titleOk) {
                for (field in listOf("network", "webChannel")) {
                    val obj = show.optJSONObject(field) ?: continue
                    val nName = obj.optString("name").trim().takeIf { it.isNotBlank() && it != "null" } ?: continue
                    val nId = obj.optString("id").trim().ifBlank { nName.lowercase(Locale.US) }
                    if (out.none { it.name.equals(nName, true) }) {
                        out += CompanyRef(id = nId, name = nName, logoUrl = null, isNetwork = true)
                    }
                }
            }
        }
        trimMap(networkFallbackMem, ID_CACHE_MAX)
        networkFallbackMem[key] = ListCacheEntry(now, out)
        out
    }

    /** Keyless trailer fallback (KizaKu parity: YouTubio → Streailer). Called
     *  ONLY when enabled addons & TMDB returned zero trailers. */
    suspend fun fallbackTrailers(
        item: MediaItem,
        imdbId: String?,
        tmdbId: String?,
    ): List<Trailer> = withContext(Dispatchers.IO) {
        val key = "${item.type}|${imdbId ?: ""}|${tmdbId ?: ""}|${item.searchTitle.lowercase(Locale.US)}|${item.year ?: 0}"
        val now = System.currentTimeMillis()
        trailerFallbackMem[key]?.let { (at, value) ->
            val ttl = if (value.isNotEmpty()) MEM_TTL_MS * 4 else MISS_TTL_MS
            if (now - at < ttl) return@withContext value
        }
        val out = runCatching {
            withTimeoutOrNull(FALLBACK_TIMEOUT_MS) {
                streailerTrailers(item, imdbId, tmdbId).ifEmpty {
                    youtubioTrailers(item.searchTitle, item.year)
                }
            }
        }.getOrNull().orEmpty()
        trimMap(trailerFallbackMem, ID_CACHE_MAX)
        trailerFallbackMem[key] = ListCacheEntry(now, out)
        out
    }

    private fun streailerTrailers(item: MediaItem, imdbId: String?, tmdbId: String?): List<Trailer> {
        val id = imdbId?.takeIf { it.startsWith("tt", true) }
            ?: tmdbId?.takeIf { it.all { c -> c.isDigit() } && it.isNotEmpty() }?.let { "tmdb:$it" }
            ?: return emptyList()
        val seg = if (item.type == MediaType.MOVIE) "movie" else "series"
        val root = getJsonTimed("$STREAILER_BASE_URL/stream/$seg/${enc(id)}.json", timeoutSec = 3)
            ?: return emptyList()
        val streams = root.optJSONArray("streams") ?: return emptyList()
        val out = LinkedHashMap<String, Trailer>()
        for (i in 0 until streams.length()) {
            if (out.size >= 4) break
            val o = streams.optJSONObject(i) ?: continue
            val yt = youtubeKey(
                o.optString("ytId").ifBlank { o.optString("ytid") }
                    .ifBlank { o.optString("externalUrl") }
                    .ifBlank { o.optString("url") }
            ) ?: continue
            if (out.containsKey(yt)) continue
            val title = o.optString("title").ifBlank { o.optString("name") }
                .lineSequence().firstOrNull()?.trim()?.takeIf { it.isNotBlank() } ?: "Trailer"
            out[yt] = Trailer(
                youtubeKey = yt,
                name = title,
                type = "Trailer",
                thumbnailUrl = "https://img.youtube.com/vi/$yt/hqdefault.jpg",
            )
        }
        return out.values.toList()
    }

    private fun youtubioTrailers(title: String, year: Int?): List<Trailer> {
        if (title.isBlank()) return emptyList()
        val q = listOfNotNull(title.trim(), year?.toString(), "official trailer").joinToString(" ")
        val root = getJsonTimed(
            "$YOUTUBIO_BASE_URL/catalog/YouTube/${enc("yt_id::ytsearch")}/search=${enc(q)}.json",
            timeoutSec = 3,
        ) ?: return emptyList()
        val metas = root.optJSONArray("metas") ?: return emptyList()
        val wanted = title.lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), " ").trim()
        val out = LinkedHashMap<String, Trailer>()
        for (i in 0 until metas.length()) {
            if (out.size >= 3) break
            val o = metas.optJSONObject(i) ?: continue
            val rawId = o.optString("id").trim()
            val yt = youtubeKey(rawId.removePrefix("yt_id:")) ?: continue
            if (out.containsKey(yt)) continue
            val name = o.optString("name").trim().ifBlank { continue }
            val norm = name.lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), " ").trim()
            val isTrailer = norm.contains("trailer") || norm.contains("teaser") ||
                norm.contains("official preview") || norm.contains("official pv") || norm.contains("promo")
            val matches = norm.contains(wanted) ||
                runCatching { TmdbMeta.titleScore(title, name) >= 35 }.getOrDefault(false)
            if (!isTrailer || !matches || TRAILER_NOISE_RE.containsMatchIn(norm)) continue
            out[yt] = Trailer(
                youtubeKey = yt,
                name = name,
                type = if (norm.contains("teaser")) "Teaser" else "Trailer",
                thumbnailUrl = "https://img.youtube.com/vi/$yt/hqdefault.jpg",
            )
        }
        return out.values.toList()
    }

    /** Keyless recommendations fallback (KizaKu parity: More Like This +
     *  Cinemeta card hydration). Called ONLY when enabled addons & TMDB
     *  returned zero Similar titles. */
    suspend fun fallbackSimilar(
        item: MediaItem,
        imdbId: String?,
        providerId: String,
    ): List<MediaItem> = withContext(Dispatchers.IO) {
        val cleanImdb = imdbId?.trim()?.takeIf { it.startsWith("tt", true) && it.length >= 8 }
            ?: return@withContext emptyList()
        val seg = if (item.type == MediaType.MOVIE) "movie" else "series"
        val key = "$seg|${cleanImdb.lowercase(Locale.US)}"
        val now = System.currentTimeMillis()
        similarFallbackMem[key]?.let { (at, value) ->
            val ttl = if (value.isNotEmpty()) MEM_TTL_MS * 4 else MISS_TTL_MS
            if (now - at < ttl) return@withContext value
        }
        val list = runCatching {
            withTimeoutOrNull(FALLBACK_TIMEOUT_MS + 1_200L) {
                val root = getJsonTimed(
                    "$MORE_LIKE_THIS_BASE_URL/stream/$seg/${enc(cleanImdb)}.json",
                    timeoutSec = 3,
                ) ?: return@withTimeoutOrNull emptyList()
                val streams = root.optJSONArray("streams") ?: return@withTimeoutOrNull emptyList()
                val wanted = LinkedHashMap<String, String>()
                for (i in 0 until streams.length()) {
                    val o = streams.optJSONObject(i) ?: continue
                    val blob = listOf("externalUrl", "url", "name", "title", "description")
                        .joinToString(" ") { o.optString(it) }
                    val id = IMDB_RE.find(blob)?.value?.lowercase(Locale.US) ?: continue
                    if (id == cleanImdb.lowercase(Locale.US)) continue
                    val kind = DETAIL_TYPE_RE.find(blob)?.groupValues?.get(1)?.lowercase(Locale.US) ?: seg
                    wanted.putIfAbsent(id, kind)
                    if (wanted.size >= MAX_SIMILAR) break
                }
                if (wanted.isEmpty()) return@withTimeoutOrNull emptyList()
                val gate = Semaphore(4)
                coroutineScope {
                    wanted.entries.map { (id, kind) ->
                        async(Dispatchers.IO) {
                            gate.withPermit {
                                val meta = getJsonTimed(
                                    "$CINEMETA_BASE_URL/meta/$kind/${enc(id)}.json",
                                    timeoutSec = 3,
                                )?.optJSONObject("meta") ?: return@withPermit null
                                val name = meta.optString("name").trim().takeIf { it.isNotBlank() && it != "null" }
                                    ?: return@withPermit null
                                val poster = meta.optString("poster").trim().takeIf { it.isNotBlank() && it != "null" }
                                    ?: return@withPermit null
                                val backdrop = meta.optString("background").trim()
                                    .takeIf { it.isNotBlank() && it != "null" }
                                MediaItem(
                                    providerId = providerId,
                                    id = id,
                                    title = name,
                                    type = if (kind == "movie") MediaType.MOVIE else MediaType.SERIES,
                                    posterUrl = poster,
                                    backdropUrl = backdrop,
                                    year = meta.optString("releaseInfo").take(4).toIntOrNull()
                                        ?: meta.optString("year").take(4).toIntOrNull(),
                                    overview = meta.optString("description").trim()
                                        .takeIf { it.isNotBlank() && it != "null" },
                                    rawType = kind,
                                    rating = meta.optString("imdbRating").trim().toDoubleOrNull()?.takeIf { it > 0.0 },
                                    originalTitle = "",
                                )
                            }
                        }
                    }.awaitAll().filterNotNull()
                }
            }
        }.getOrNull().orEmpty()
        trimMap(similarFallbackMem, ID_CACHE_MAX)
        similarFallbackMem[key] = ListCacheEntry(now, list)
        list
    }

    private fun youtubeKey(raw: String?): String? {
        val s = raw?.trim()?.takeIf { it.isNotBlank() && it != "null" } ?: return null
        val cleaned = when {
            s.contains("youtu.be/") -> s.substringAfter("youtu.be/").substringBefore('?').substringBefore('&')
            s.contains("v=") -> s.substringAfter("v=").substringBefore('&').substringBefore('#')
            s.contains("/embed/") -> s.substringAfter("/embed/").substringBefore('?').substringBefore('&')
            else -> s
        }.trim()
        return cleaned.takeIf { it.length in 6..20 && it.all { c -> c.isLetterOrDigit() || c == '_' || c == '-' } }
    }

    fun invalidateMemory() {
        docMem.clear()
        idBridgeMem.clear()
        trailerFallbackMem.clear()
        networkFallbackMem.clear()
        similarFallbackMem.clear()
    }
}
