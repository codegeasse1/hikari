package com.hikari.app.ui

import androidx.compose.runtime.mutableStateOf
import com.hikari.app.HikariApp
import com.hikari.app.data.IptvMark
import com.hikari.app.data.MediaItem
import com.hikari.app.data.TmdbMeta
import com.hikari.app.data.TmdbScreenshots
import java.io.File
import kotlinx.coroutines.runBlocking
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicBoolean
import org.json.JSONArray
import org.json.JSONObject

object Artwork {

    val CINEMA_ALIGNMENT: androidx.compose.ui.Alignment =
        androidx.compose.ui.BiasAlignment(0f, -0.65f)

    private class Entry(val poster: String?, val backdrop: String?, val at: Long)

    private const val MISS_TTL_MS = 3L * 24L * 60L * 60L * 1000L
    private const val MAX_ENTRIES = 1500
    private const val CACHE_FILE = "artwork-cache-v7.json"

    private val memory = ConcurrentHashMap<String, Entry>()
    private val inFlight = ConcurrentHashMap.newKeySet<String>()
    private val revisionCounter = AtomicLong(0L)
    private val revision = mutableStateOf(0L)

    private val lastBump = AtomicLong(0L)
    private val trailingBump = AtomicBoolean(false)
    private const val BUMP_COALESCE_MS = 600L

    /** Coalesced repaint signal: without this, lookups completing mid-scroll
     *  bumped [revision] one by one, and every visible art cell reads
     *  [revision] — so each completion recomposed the whole grid. Cells still
     *  converge: the last completion always lands a trailing bump. */
    private fun bumpRevision() {
        val now = System.currentTimeMillis()
        if (now - lastBump.get() >= BUMP_COALESCE_MS) {
            lastBump.set(now)
            revision.value = revisionCounter.incrementAndGet()
            return
        }
        if (trailingBump.compareAndSet(false, true)) {
            executor.execute {
                try {
                    Thread.sleep(BUMP_COALESCE_MS)
                } catch (_: InterruptedException) {
                }
                lastBump.set(System.currentTimeMillis())
                bumpRevision()
                trailingBump.set(false)
            }
        }
    }

    @Volatile
    private var loaded = false

    private val executor = Executors.newFixedThreadPool(2) { r ->
        Thread(r, "hikari-artwork").apply {
            isDaemon = true
            priority = Thread.MIN_PRIORITY
        }
    }

    private val cacheFile: File?
        get() = runCatching { File(HikariApp.instance.filesDir, CACHE_FILE) }.getOrNull()

    /** Poster/backdrop model that keeps a real manga extension's provider
     *  context. Covers and heroes from such sources often need the extension's
     *  own headers/client (hotlink-protected CDNs), so a bare URL is not enough. */
    private fun artModel(
        item: MediaItem,
        url: String?,
        hero: Boolean = false,
        allowCellPlaceholder: Boolean = true,
    ): Any? {
        if (url.isNullOrBlank()) return null
        val mangaPid = item.providerId
            .takeIf { com.hikari.app.manga.MangaExtensionManager.isMangaProviderId(it) }
        if (mangaPid != null) return PosterLoader.coverModel(url, mangaPid)
        return if (hero) PosterLoader.heroModel(url, allowCellPlaceholder) else PosterLoader.model(url)
    }

    /** Grid/row cell model: the item's own art, else the art we looked up. */
    fun model(item: MediaItem): Any? {
        if (item.posterUrl.isNullOrBlank() &&
            !com.hikari.app.data.ContentRepository.playbackYieldingNow()
        ) {
            prefetch(item)
        }
        item.posterUrl?.takeIf { it.isNotBlank() }?.let { return artModel(item, it) }
        item.backdropUrl?.takeIf { it.isNotBlank() }?.let { return artModel(item, it) }
        return artModel(item, poster(item) ?: backdrop(item))
    }

    fun backdropModel(item: MediaItem): Any? {
        val posterUrl = item.posterUrl?.takeIf { it.isNotBlank() }
        // 1. Prefer verified real widescreen backdrop from TMDB/TVDB/Cinemeta/AniList
        //    (subscribes to revision.value so cells repaint the instant it arrives).
        backdrop(item)?.takeIf { it.isNotBlank() && it != posterUrl }?.let {
            return artModel(item, it)
        }
        // 2. Use the provider's own backdrop ONLY when distinct from the vertical poster.
        //    If it isn't from a known widescreen host, still warm TMDB/TVDB/Cinemeta in
        //    the background so fake/resized portrait URLs get upgraded to real backdrops.
        val rawBack = item.backdropUrl?.takeIf { it.isNotBlank() && it != posterUrl }
        val isTrustedBackdrop = rawBack != null && (
            rawBack.contains("image.tmdb.org") ||
            rawBack.contains("thetvdb.com") ||
            rawBack.contains("metahub.space") ||
            rawBack.contains("fanart.tv")
        )
        if (!isTrustedBackdrop && !com.hikari.app.data.ContentRepository.playbackYieldingNow()) {
            prefetch(item)
        }
        if (rawBack != null) return artModel(item, rawBack)
        // 3. No distinct widescreen art yet: fall back to poster only while in flight
        //    or when no landscape image genuinely exists.
        return artModel(item, posterUrl ?: item.backdropUrl?.takeIf { it.isNotBlank() } ?: poster(item))
    }

    fun heroModel(item: MediaItem, skipExtensionBackdrop: Boolean = false): Pair<Any?, Boolean> {
        if (IptvMark.of(item) && item.rawType == "channel") {
            item.posterUrl?.takeIf { it.isNotBlank() }?.let {
                return artModel(item, it, hero = true) to false
            }
        }
        // Never flag a portrait as wide: if the "backdrop" is just the poster
        // URL again (extension rows often store the poster in backdropUrl, and
        // a lookup can bank the poster under both keys), fall through to the
        // poster path so heroes never hard-crop text art (the "DYSSEY" band).
        val posterUrl = poster(item) ?: item.posterUrl?.takeIf { it.isNotBlank() }
        val rawBack = item.backdropUrl?.takeIf { it.isNotBlank() && it != posterUrl }
        val isTrustedBackdrop = rawBack != null && (
            rawBack.contains("image.tmdb.org") ||
            rawBack.contains("thetvdb.com") ||
            rawBack.contains("metahub.space") ||
            rawBack.contains("fanart.tv")
        )
        if (!isTrustedBackdrop && !com.hikari.app.data.ContentRepository.playbackYieldingNow()) {
            prefetch(item)
        }
        backdrop(item)?.takeIf { it != posterUrl }?.let {
            return artModel(item, it, hero = true, allowCellPlaceholder = false) to true
        }
        if (!skipExtensionBackdrop) {
            item.backdropUrl?.takeIf { it.isNotBlank() && it != posterUrl }?.let {
                return artModel(item, it, hero = true) to true
            }
        }
        poster(item)?.let { return artModel(item, it, hero = true) to false }
        item.posterUrl?.takeIf { it.isNotBlank() }?.let {
            return artModel(item, it, hero = true) to false
        }
        return artModel(item, poster(item), hero = true) to false
    }

    /** Looked-up poster for [item] (null while the lookup is still running). */
    fun poster(item: MediaItem): String? = lookup(item) { it.poster }

    /** Looked-up wide art for [item] (null while the lookup is still running). */
    fun backdrop(item: MediaItem): String? = lookup(item) { it.backdrop }

    private fun shouldSkipLookup(item: MediaItem): Boolean {
        val hasArt = !item.posterUrl.isNullOrBlank() || !item.backdropUrl.isNullOrBlank()
        if (com.hikari.app.manga.MangaExtensionManager.isMangaProviderId(item.providerId) && hasArt) return true
        if (IptvMark.of(item) && item.rawType != "torrent" && hasArt) return true
        if (com.hikari.app.nuvio.TmdbResolver.isKnownMiss(item) && hasArt) return true
        return false
    }

    fun prefetch(item: MediaItem) {
        if (shouldSkipLookup(item)) return
        val key = keyOf(item) ?: return
        loadOnce()
        val e = memory[key]
        if (e != null) {
            if (System.currentTimeMillis() - e.at < MISS_TTL_MS) return
            // A stale miss: this title may have gained art since. Re-ask once.
            enqueue(key, item)
            return
        }
        enqueue(key, item)
    }

    fun warmRow(items: List<MediaItem>) {
        if (com.hikari.app.data.ContentRepository.playbackYieldingNow()) return
        runCatching {
            items
                .asSequence()
                .filter {
                    val b = it.backdropUrl
                    val trustedBack = !b.isNullOrBlank() && b != it.posterUrl && (
                        b.contains("image.tmdb.org") ||
                        b.contains("thetvdb.com") ||
                        b.contains("metahub.space") ||
                        b.contains("fanart.tv")
                    )
                    (it.posterUrl.isNullOrBlank() || !trustedBack) && !shouldSkipLookup(it)
                }
                .take(24)
                .forEach { prefetch(it) }
        }
    }

    fun tvHeroModel(item: MediaItem): Pair<Any?, Boolean> = heroModel(item)

    fun retryMiss(item: MediaItem) {
        val key = keyOf(item) ?: return
        loadOnce()
        val e = memory[key]
        if (e != null) {
            val fullMiss = e.poster.isNullOrBlank() && e.backdrop.isNullOrBlank()
            if (fullMiss) {
                if (System.currentTimeMillis() - e.at < 60_000L) return
                enqueue(key, item)
                return
            }
            if (e.backdrop.isNullOrBlank() &&
                System.currentTimeMillis() - e.at > 3_600_000L
            ) {
                enqueue(key, item)
            }
            return
        }
        enqueue(key, item)
    }

    fun noteHeaderArt(item: MediaItem, poster: String?, backdrop: String?) {
        val key = runCatching { keyOf(item) }.getOrNull() ?: return
        runCatching {
            loadOnce()
            val cur = memory[key]
            val p = poster?.takeIf { it.isNotBlank() } ?: cur?.poster
            // Follow the header's wide art, but never with a portrait the
            // header banked as a cover fallback: that would un-heal the row.
            var b = backdrop?.takeIf { it.isNotBlank() } ?: cur?.backdrop
            if (b != null && (b == p || b == cur?.poster)) b = cur?.backdrop
            if (p == cur?.poster && b == cur?.backdrop) return
            val e = Entry(p, b, System.currentTimeMillis())
            memory[key] = e
            runCatching { keysFor(item) }.getOrNull()?.forEach { k ->
                if (k != key) memory[k] = e
            }
            scheduleSaveCache()
            bumpRevision()
        }
    }

    private fun lookup(item: MediaItem, pick: (Entry) -> String?): String? {
        // Snapshot read: repaints the calling cell when a lookup completes.
        revision.value
        loadOnce()
        val keys = runCatching { keysFor(item) }.getOrNull().orEmpty()
        if (keys.isEmpty()) return null
        for (key in keys) {
            memory[key]?.let { e ->
                pick(e)?.takeIf { s -> s.isNotBlank() }?.let { return it }
            }
        }
        val key = keys.first()
        val e = memory[key]
        if (e != null) {
            if (System.currentTimeMillis() - e.at < MISS_TTL_MS) return null
            // A stale miss: this title may have gained art since. Re-ask once.
            enqueue(key, item)
            return null
        }
        enqueue(key, item)
        return null
    }

    private fun keyOf(item: MediaItem): String? {
        val canon = canonicalTitle(item.title) ?: return null
        val year = item.year?.toString().orEmpty()
        return "$canon|$year"
    }

    private val SEASON_BIT = Regex(
        "(?i)[\\(\\[]?\\b(?:season|series|part|cour|book|volume)\\s*\\d{1,3}(?:\\s*[-–—]\\s*\\d{1,3})?\\b[\\)\\]]?" +
            "|\\bS\\d{1,2}(?:\\s*[-–—]\\s*S?\\d{1,2}|E\\d{1,3})?\\b" +
            "|\\b(?:hindi|tamil|telugu|dubbed|dual\\s*audio|multi\\s*audio|camrip|web-?dl|hdrip|bluray|1080p|720p|480p|4k)\\b" +
            "|\\b\\d{1,3}\\s*(?:st|nd|rd|th)\\s+season\\b" +
            "|[\\(\\[]\\s*20\\d{2}\\s*[\\)\\]]" +
            "|[•|].*$"
    )
    private val SPACES = Regex("\\s+")

    private fun canonicalTitle(raw: String): String? {
        val plain = runCatching {
            com.hikari.app.data.TmdbMeta.queryVariants(raw).lastOrNull()
        }.getOrNull()?.takeIf { it.isNotBlank() } ?: raw
        var t = plain.trim().lowercase()
        if (t.isBlank()) return null
        t = t.replace(SEASON_BIT, " ").replace(SPACES, " ").trim()
            .trim('-', '–', '—', ':', '：', '|', '.', ',', '_').trim()
        if (t.length < 2) t = raw.trim().lowercase()
        return t.takeIf { it.length >= 2 }
    }

    /** Every title this item is known under: the row title, the search title,
     *  the original and every alternate. Two surfaces that spell the same
     *  title differently must still share one entry, or the row never sees
     *  what the detail banked. */
    private fun titlesFor(item: MediaItem): List<String> {
        val out = LinkedHashSet<String>()
        out.add(item.title)
        if (item.searchTitle.isNotBlank()) out.add(item.searchTitle)
        if (item.originalTitle.isNotBlank()) out.add(item.originalTitle)
        item.allTitles.forEach { if (it.isNotBlank()) out.add(it) }
        return out.filter { it.isNotBlank() }.take(6)
    }

    private fun keysFor(item: MediaItem): List<String> {
        val out = ArrayList<String>(12)
        val year = item.year?.takeIf { it > 0 }?.toString().orEmpty()
        for (t in titlesFor(item)) {
            val canon = runCatching { canonicalTitle(t) }.getOrNull() ?: continue
            val yearful = "$canon|$year"
            if (!out.contains(yearful)) out.add(yearful)
            if (year.isNotEmpty()) {
                val yearless = "$canon|"
                if (!out.contains(yearless)) out.add(yearless)
            }
            if (out.size >= 12) break
        }
        return out
    }

    private const val MAX_BG_INFLIGHT = 12

    private fun enqueue(key: String, item: MediaItem) {
        if (com.hikari.app.data.ContentRepository.playbackYieldingNow()) return
        if (inFlight.size >= MAX_BG_INFLIGHT) return
        // Single-flight: a catalog that scrolls past the same title ten times
        // must produce one lookup, not ten.
        if (!inFlight.add(key)) return
        executor.execute {
            try {
                fetchAndStore(key, item, immediateBump = false)
            } finally {
                inFlight.remove(key)
            }
        }
    }

    /** Detail-hero fast lane: the header is already on screen, so its lookup
     *  skips the shared pool and repaints the moment it lands instead of
     *  popping in after the grid coalesce. */
    private val heroExecutor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "hikari-artwork-hero").apply {
            isDaemon = true
            priority = Thread.MAX_PRIORITY
        }
    }

    /** Resolve [item]'s art on the hero lane. Safe to call on every detail
     *  open: memory hits return immediately, misses single-flight. */
    fun prefetchHero(item: MediaItem) {
        if (shouldSkipLookup(item)) return
        val key = runCatching { keyOf(item) }.getOrNull() ?: return
        loadOnce()
        if (runCatching { keysFor(item) }.getOrNull().orEmpty().any { k ->
            memory[k]?.let { e -> !e.poster.isNullOrBlank() || !e.backdrop.isNullOrBlank() } == true
        }) return
        if (!inFlight.add(key)) return
        heroExecutor.execute {
            try {
                fetchAndStore(key, item, immediateBump = true)
            } finally {
                inFlight.remove(key)
            }
        }
    }

    private fun bumpRevisionImmediate() {
        val now = System.currentTimeMillis()
        lastBump.set(now)
        revision.value = revisionCounter.incrementAndGet()
    }

    private fun fetchAndStore(key: String, item: MediaItem, immediateBump: Boolean) {
        // The lookup is suspending; this worker is a plain thread, so
        // bridge into it. Blocking a daemon artwork thread is fine.
        //
        // A LIVE TV CHANNEL never reaches TMDB (see [IptvMark]): a
        // channel has no TMDB entry, so the title match returned an
        // unrelated film's poster — which is what put film artwork on
        // IPTV rows. Its tile is drawn locally, offline, from the
        // channel's own name instead ([IptvArt]).
        // A saved TORRENT rides on an IPTV-type row but is not a
        // live channel: it reaches TMDB like anything else, so a
        // magnet named e.g. "Digger 2026" resolves real artwork
        // instead of wearing a "MAG/LIVE" tile.
        val res = if (IptvMark.of(item) && item.rawType != "torrent") {
            // A saved network stream is a file, not a live channel: its local
            // tile skips the LIVE marker (see [IptvArt]).
            runCatching { IptvArt.tile(item, live = item.rawType != "stream")?.let { Pair<String?, String?>(it, null) } }
                .getOrNull()
        } else {
            runCatching {
                runBlocking {
                    val art = TmdbMeta.artwork(item)
                    val shots = TmdbScreenshots.backdropsFor(item)
                    val poster = art?.first
                        ?: TmdbScreenshots.firstPosterCached(item.uniqueId)
                        ?: TmdbScreenshots.allPostersCached(item.uniqueId).firstOrNull()
                        ?: siblingPosterCached(item)
                    val backdrop = art?.second ?: shots.firstOrNull()
                        ?: TmdbScreenshots.firstCached(item.uniqueId)
                        ?: TmdbScreenshots.allCached(item.uniqueId).firstOrNull()
                        ?: siblingBackdropCached(item)
                    if (poster == null && backdrop == null) null
                    else poster to backdrop
                }
            }.getOrNull()
        }
        memory[key] = Entry(res?.first, res?.second, System.currentTimeMillis())
        runCatching { keysFor(item) }.getOrNull()?.forEach { k ->
            if (k == key) return@forEach
            val cur = memory[k]
            val merged = Entry(
                res?.first ?: cur?.poster,
                res?.second ?: cur?.backdrop,
                System.currentTimeMillis(),
            )
            if (merged.poster != null || merged.backdrop != null) memory[k] = merged
        }
        scheduleSaveCache()
        if (immediateBump) bumpRevisionImmediate() else bumpRevision()
    }

    /** Detail-header art cached under a sibling type's id: row ids carry
     *  UNKNOWN while detail carries SERIES/MOVIE (uniqueId embeds the type),
     *  so a row must also read the caches its detail page wrote. Offline,
     *  bounded, never throws. */
    private fun siblingIds(item: MediaItem): List<String> {
        val uid = item.uniqueId
        val tag = "|${item.type.name}|"
        if (!uid.contains(tag)) return emptyList()
        return listOf("MOVIE", "SERIES", "UNKNOWN").filter { it != item.type.name }
            .map { uid.replace(tag, "|$it|") }
    }

    private fun siblingBackdropCached(item: MediaItem): String? {
        for (sid in siblingIds(item)) {
            TmdbScreenshots.firstCached(sid)?.takeIf { it.isNotBlank() }?.let { return it }
            TmdbScreenshots.allCached(sid).firstOrNull()?.takeIf { it.isNotBlank() }?.let { return it }
        }
        return null
    }

    private fun siblingPosterCached(item: MediaItem): String? {
        for (sid in siblingIds(item)) {
            TmdbScreenshots.firstPosterCached(sid)?.takeIf { it.isNotBlank() }?.let { return it }
        }
        return null
    }

    // ---- disk cache (survives restarts; bounded) ----

    private fun loadOnce() {
        if (loaded) return
        loaded = true
        val f = cacheFile ?: return
        runCatching {
            if (!f.exists()) return
            val arr = JSONArray(f.readText())
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val k = o.optString("k")
                if (k.isBlank()) continue
                memory[k] = Entry(
                    poster = o.optString("p").takeIf { it.isNotBlank() },
                    backdrop = o.optString("b").takeIf { it.isNotBlank() },
                    at = o.optLong("t"),
                )
            }
        }
    }

    private val saveScheduled = AtomicBoolean(false)

    private fun scheduleSaveCache() {
        if (!saveScheduled.compareAndSet(false, true)) return
        executor.execute {
            try {
                Thread.sleep(2_500L)
            } catch (_: InterruptedException) {
            } finally {
                saveScheduled.set(false)
            }
            saveCache()
        }
    }

    private fun saveCache() {
        val f = cacheFile ?: return
        runCatching {
            val arr = JSONArray()
            var kept = 0
            for ((k, v) in memory.entries.sortedByDescending { it.value.at }) {
                if (kept >= MAX_ENTRIES) break
                arr.put(
                    JSONObject()
                        .put("k", k)
                        .put("p", v.poster.orEmpty())
                        .put("b", v.backdrop.orEmpty())
                        .put("t", v.at)
                )
                kept++
            }
            f.parentFile?.mkdirs()
            val tmp = File(f.parent, f.name + ".tmp")
            tmp.writeText(arr.toString())
            if (!tmp.renameTo(f)) f.writeText(arr.toString())
        }
    }
}
