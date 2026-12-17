package com.hikari.app.manga

import com.hikari.app.HikariApp
import com.hikari.app.data.Episode
import com.hikari.app.data.Logs
import com.hikari.app.data.MediaItem
import com.hikari.app.data.MediaType
import com.hikari.app.net.Http
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import org.json.JSONArray
import org.json.JSONObject

/** One page of a downloaded manga chapter: the local file plus the source
 *  URLs it came from (the reader keeps showing the source page identity). */
data class OfflinePage(
    val file: String,
    val pageUrl: String,
    val url: String,
)

enum class DlStatus { IDLE, QUEUED, RUNNING, DONE, FAILED }

/** The download state of one chapter (missing = IDLE). */
data class DlState(
    val status: DlStatus = DlStatus.IDLE,
    val done: Int = 0,
    val total: Int = 0,
    val error: String? = null,
)

/** One downloaded chapter entry shown in the Downloads tab and offline chapter lists. */
data class OfflineChapterSummary(
    val mangaKey: String,
    val chapterUrl: String,
    val chapterLabel: String,
    val chapterNumber: Double,
    val downloadedAt: Long,
    val pageCount: Int,
    val isNovel: Boolean,
    val bytes: Long,
    val previewFile: String?,
)

/** One downloaded series entry shown in the Manga Downloads tab. */
data class OfflineMangaSummary(
    val mangaKey: String,
    val dirName: String,
    val providerId: String,
    val providerName: String,
    val mangaUrl: String,
    val title: String,
    val posterUrl: String?,
    val isNovel: Boolean,
    val chapterCount: Int,
    val bytes: Long,
    val updatedAt: Long,
    val previewPageFile: String?,
    val chapters: List<OfflineChapterSummary>,
)

/**
 * Offline manga/novel chapters: download one chapter or every chapter of a
 * title, then read them with no network (the readers check here first).
 *
 * Layout under `filesDir/offline/m/<manga>/<chapter>/`: a `series.json`
 * descriptor on `<manga>/`, plus a `meta.json` manifest and page image
 * files inside `<chapter>/`. State is a process-wide map + a revision
 * counter the screens collect; completion is re-derived from the manifests
 * on every launch, so downloads survive restarts.
 */
object MangaOffline {

    const val OFFLINE_PROVIDER_ID = "__offline__"

    /** Chapters downloaded at the same time during "download all". */
    private const val CHAPTER_PARALLEL = 12

    /** Pictures downloaded at the same time across every active chapter. */
    private const val IMAGE_PARALLEL = 48

    private val imageGate = Semaphore(IMAGE_PARALLEL)

    private fun root(): File = File(HikariApp.instance.filesDir, "offline/m").apply { mkdirs() }

    private fun mangaDir(mangaKey: String): File {
        if (mangaKey.startsWith("$OFFLINE_PROVIDER_ID|")) {
            val raw = mangaKey.substringAfter("$OFFLINE_PROVIDER_ID|")
            if (raw.isNotBlank()) return File(root(), raw)
        }
        return File(root(), mangaKey.hashCode().toUInt().toString(16))
    }

    private fun seriesFile(mangaDir: File): File = File(mangaDir, "series.json")

    private fun chapterDir(mangaKey: String, chapterUrl: String): File =
        File(mangaDir(mangaKey), chapterUrl.hashCode().toUInt().toString(16))

    private fun metaFile(mangaKey: String, chapterUrl: String): File =
        File(chapterDir(mangaKey, chapterUrl), "meta.json")

    private fun resolveChapterDir(mangaKey: String, chapterUrl: String): File? {
        val direct = chapterDir(mangaKey, chapterUrl)
        if (File(direct, "meta.json").isFile) return direct
        val mDir = mangaDir(mangaKey)
        if (mDir.isDirectory) {
            mDir.listFiles()?.forEach { cDir ->
                if (!cDir.isDirectory) return@forEach
                val mf = File(cDir, "meta.json")
                if (!mf.isFile) return@forEach
                val cu = runCatching { JSONObject(mf.readText()).optString("chapterUrl") }.getOrNull()
                if (cu == chapterUrl) return cDir
            }
        }
        root().listFiles()?.forEach { sDir ->
            if (!sDir.isDirectory) return@forEach
            sDir.listFiles()?.forEach { cDir ->
                if (!cDir.isDirectory) return@forEach
                val mf = File(cDir, "meta.json")
                if (!mf.isFile) return@forEach
                val cu = runCatching { JSONObject(mf.readText()).optString("chapterUrl") }.getOrNull()
                if (cu == chapterUrl) return cDir
            }
        }
        return null
    }

    private val states = ConcurrentHashMap<String, DlState>()

    private val _rev = MutableStateFlow(0L)
    fun rev(): StateFlow<Long> = _rev.asStateFlow()

    private fun ping() {
        _rev.value += 1
    }

    private fun stateKey(mangaKey: String, chapterUrl: String) = "$mangaKey\n$chapterUrl"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val chapterJobs = ConcurrentHashMap<String, Job>()
    private val mangaJobs = ConcurrentHashMap<String, Job>()

    /** Downloaded chapter urls per manga, scanned once from disk then kept
     *  coherent by the write/delete paths below — so row state never does
     *  file IO during composition, no matter how long the chapter list is. */
    private val offlineSets = ConcurrentHashMap<String, MutableSet<String>>()

    private fun offlineSet(mangaKey: String): MutableSet<String> =
        offlineSets.computeIfAbsent(mangaKey) {
            val set = ConcurrentHashMap.newKeySet<String>()
            runCatching {
                mangaDir(mangaKey).listFiles()?.forEach { dir ->
                    if (!dir.isDirectory) return@forEach
                    val cu = runCatching {
                        JSONObject(File(dir, "meta.json").readText()).optString("chapterUrl")
                    }.getOrNull().orEmpty()
                    if (cu.isNotBlank()) set.add(cu)
                }
            }
            set
        }

    /** Same novel rule as the reader router: text chapters travel as text. */
    fun isNovel(providerId: String): Boolean =
        MangaExtensionManager.isNovelId(providerId) ||
            com.hikari.app.sora.SoraMangaProvider.isSoraNovelId(providerId) ||
            com.hikari.app.lnreader.LnReaderProvider.isLnReaderId(providerId) ||
            com.hikari.app.kotatsu.fork.ForkRegistry.isForkNovelId(providerId)

    // ---- Queries ----

    /** The stored manifest for a downloaded chapter, null when not on disk. */
    private fun readMeta(mangaKey: String, chapterUrl: String): JSONObject? {
        val dir = resolveChapterDir(mangaKey, chapterUrl) ?: return null
        val f = File(dir, "meta.json")
        if (!f.isFile) return null
        return runCatching { JSONObject(f.readText()) }.getOrNull()
    }

    fun isDownloaded(mangaKey: String, chapterUrl: String): Boolean {
        states[stateKey(mangaKey, chapterUrl)]?.let { return it.status == DlStatus.DONE }
        val ok = offlineSet(mangaKey).contains(chapterUrl)
        if (ok) states[stateKey(mangaKey, chapterUrl)] = DlState(DlStatus.DONE)
        return ok
    }

    fun stateFor(mangaKey: String, chapterUrl: String): DlState {
        states[stateKey(mangaKey, chapterUrl)]?.let { return it }
        return if (isDownloaded(mangaKey, chapterUrl)) {
            states[stateKey(mangaKey, chapterUrl)] ?: DlState(DlStatus.DONE)
        } else DlState()
    }

    fun downloadedCount(mangaKey: String, chapterUrls: List<String>): Int =
        chapterUrls.count { isDownloaded(mangaKey, it) }

    fun mangaBytes(mangaKey: String): Long = runCatching {
        mangaDir(mangaKey).walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }.getOrDefault(0L)

    fun totalDownloadedBytes(): Long = runCatching {
        root().walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }.getOrDefault(0L)

    fun activeDownloadCount(): Int =
        states.values.count { it.status == DlStatus.RUNNING || it.status == DlStatus.QUEUED }

    /** Scans all downloaded series on disk for the Downloads tab, recovering legacy
     *  folders created before `series.json` existed via [MangaStore]. */
    fun listDownloadedManga(): List<OfflineMangaSummary> {
        val base = root()
        val dirs = base.listFiles()?.filter { it.isDirectory } ?: return emptyList()
        if (dirs.isEmpty()) return emptyList()

        val legacyByHash = HashMap<String, Pair<String, MangaRecord?>>()
        val progressByHash = HashMap<String, MangaProgress>()
        runCatching {
            for (rec in MangaStore.library()) {
                legacyByHash[rec.key.hashCode().toUInt().toString(16)] = rec.key to rec
            }
            for (p in MangaStore.progress()) {
                val h = p.mangaKey.hashCode().toUInt().toString(16)
                legacyByHash.putIfAbsent(h, p.mangaKey to null)
                progressByHash[h] = p
            }
        }

        val out = ArrayList<OfflineMangaSummary>(dirs.size)
        for (mDir in dirs) {
            val sJson = runCatching {
                val sf = seriesFile(mDir)
                if (sf.isFile) JSONObject(sf.readText()) else null
            }.getOrNull()

            var mangaKey = sJson?.optString("mangaKey").orEmpty()
            var providerId = sJson?.optString("providerId").orEmpty()
            var providerName = sJson?.optString("providerName").orEmpty()
            var mangaUrl = sJson?.optString("mangaUrl").orEmpty()
            var title = sJson?.optString("title").orEmpty()
            var posterUrl = sJson?.optString("posterUrl")?.takeIf { it.isNotBlank() }
            var novel = sJson?.optBoolean("isNovel", false) ?: false

            val chDirs = mDir.listFiles()?.filter { it.isDirectory } ?: emptyList()
            val chapters = ArrayList<OfflineChapterSummary>(chDirs.size)
            var fallbackTitle = ""
            var anyText = false
            var previewPageFile: String? = null
            var latestAt = sJson?.optLong("updatedAt", 0L) ?: 0L

            for (cDir in chDirs) {
                val mf = File(cDir, "meta.json")
                if (!mf.isFile) continue
                val m = runCatching { JSONObject(mf.readText()) }.getOrNull() ?: continue
                val type = m.optString("type")
                if (type != "image" && type != "text") continue
                val chapterUrl = m.optString("chapterUrl")
                if (chapterUrl.isBlank()) continue
                val chapterLabel = m.optString("chapter").ifBlank { chapterUrl }
                val at = m.optLong("at", mf.lastModified())
                if (at > latestAt) latestAt = at
                if (fallbackTitle.isBlank()) fallbackTitle = m.optString("title")
                if (mangaKey.isBlank()) mangaKey = m.optString("mangaKey")
                if (providerId.isBlank()) providerId = m.optString("providerId")
                if (mangaUrl.isBlank()) mangaUrl = m.optString("mangaUrl")
                if (posterUrl.isNullOrBlank()) {
                    posterUrl = m.optString("posterUrl").takeIf { it.isNotBlank() }
                }
                if (m.has("isNovel")) novel = m.optBoolean("isNovel", novel)
                if (type == "text") anyText = true

                val pageCount = if (type == "image") {
                    m.optJSONArray("pages")?.length() ?: 0
                } else {
                    m.optJSONArray("parts")?.length() ?: 0
                }
                if (pageCount <= 0) continue

                var chapPreview: String? = null
                if (type == "image") {
                    val firstFn = m.optJSONArray("pages")?.optJSONObject(0)?.optString("file").orEmpty()
                    if (firstFn.isNotBlank()) {
                        val pf = File(cDir, firstFn)
                        if (pf.isFile) {
                            chapPreview = pf.absolutePath
                            if (previewPageFile == null) previewPageFile = chapPreview
                        }
                    }
                }
                val chBytes = runCatching {
                    cDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
                }.getOrDefault(0L)
                val chNum = m.optDouble("chapterNumber", Double.NaN).let {
                    if (it.isNaN()) parseChapterNumber(chapterLabel) else it
                }
                chapters += OfflineChapterSummary(
                    mangaKey = mangaKey,
                    chapterUrl = chapterUrl,
                    chapterLabel = chapterLabel,
                    chapterNumber = chNum,
                    downloadedAt = at,
                    pageCount = pageCount,
                    isNovel = type == "text",
                    bytes = chBytes,
                    previewFile = chapPreview,
                )
            }

            if (chapters.isEmpty()) continue

            if (mangaKey.isBlank()) {
                val matched = legacyByHash[mDir.name]
                if (matched != null) {
                    mangaKey = matched.first
                    val rec = matched.second
                    if (rec != null) {
                        if (providerId.isBlank()) providerId = rec.providerId
                        if (providerName.isBlank()) providerName = rec.providerName
                        if (mangaUrl.isBlank()) mangaUrl = rec.url
                        if (title.isBlank()) title = rec.title
                        if (posterUrl.isNullOrBlank()) posterUrl = rec.posterUrl
                        novel = isNovel(rec.providerId)
                    } else {
                        progressByHash[mDir.name]?.let { p ->
                            if (providerId.isBlank()) providerId = p.providerId
                            if (mangaUrl.isBlank()) mangaUrl = p.mangaUrl
                            if (title.isBlank()) title = p.title
                            if (posterUrl.isNullOrBlank()) posterUrl = p.posterUrl
                            novel = isNovel(p.providerId)
                        }
                    }
                }
            }
            if (mangaKey.isBlank()) {
                mangaKey = "$OFFLINE_PROVIDER_ID|${mDir.name}"
                if (providerId.isBlank()) providerId = OFFLINE_PROVIDER_ID
                if (mangaUrl.isBlank()) mangaUrl = mDir.name
                if (providerName.isBlank()) providerName = "Offline"
            }
            if (providerId.isBlank() && mangaKey.contains('|')) {
                providerId = mangaKey.substringBefore('|')
                mangaUrl = mangaKey.substringAfter('|')
            }
            if (providerName.isBlank() && providerId.isNotBlank()) {
                providerName = if (providerId == OFFLINE_PROVIDER_ID) "Offline"
                else resolveProviderName(providerId)
            }
            if (title.isBlank()) title = fallbackTitle.ifBlank { mangaUrl.ifBlank { "Offline title" } }
            if (!novel && providerId.isNotBlank()) novel = isNovel(providerId) || anyText

            val sortedChapters = chapters.map {
                if (it.mangaKey.isBlank()) it.copy(mangaKey = mangaKey) else it
            }.sortedWith(
                compareByDescending<OfflineChapterSummary> { it.chapterNumber }
                    .thenByDescending { it.downloadedAt }
            )
            val totalBytes = sortedChapters.sumOf { it.bytes }
            out += OfflineMangaSummary(
                mangaKey = mangaKey,
                dirName = mDir.name,
                providerId = providerId,
                providerName = providerName.ifBlank { providerId.ifBlank { "Offline" } },
                mangaUrl = mangaUrl,
                title = title,
                posterUrl = posterUrl,
                isNovel = novel,
                chapterCount = sortedChapters.size,
                bytes = totalBytes,
                updatedAt = latestAt,
                previewPageFile = previewPageFile,
                chapters = sortedChapters,
            )
        }
        return out.sortedByDescending { it.updatedAt }
    }

    fun listDownloadedChapters(mangaKey: String): List<OfflineChapterSummary> {
        val mDir = mangaDir(mangaKey)
        if (!mDir.isDirectory) return emptyList()
        val chDirs = mDir.listFiles()?.filter { it.isDirectory } ?: return emptyList()
        val out = ArrayList<OfflineChapterSummary>(chDirs.size)
        for (cDir in chDirs) {
            val mf = File(cDir, "meta.json")
            if (!mf.isFile) continue
            val m = runCatching { JSONObject(mf.readText()) }.getOrNull() ?: continue
            val type = m.optString("type")
            if (type != "image" && type != "text") continue
            val cu = m.optString("chapterUrl")
            if (cu.isBlank()) continue
            val label = m.optString("chapter").ifBlank { cu }
            val count = if (type == "image") m.optJSONArray("pages")?.length() ?: 0
            else m.optJSONArray("parts")?.length() ?: 0
            if (count <= 0) continue
            val chBytes = runCatching {
                cDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
            }.getOrDefault(0L)
            val chNum = m.optDouble("chapterNumber", Double.NaN).let {
                if (it.isNaN()) parseChapterNumber(label) else it
            }
            out += OfflineChapterSummary(
                mangaKey = mangaKey,
                chapterUrl = cu,
                chapterLabel = label,
                chapterNumber = chNum,
                downloadedAt = m.optLong("at", mf.lastModified()),
                pageCount = count,
                isNovel = type == "text",
                bytes = chBytes,
                previewFile = null,
            )
        }
        return out.sortedBy { it.chapterNumber }
    }

    fun deleteByDirName(dirName: String, mangaKey: String? = null) {
        if (!mangaKey.isNullOrBlank()) {
            deleteManga(mangaKey)
        } else {
            runCatching { File(root(), dirName).deleteRecursively() }
            ping()
        }
    }

    private fun resolveProviderName(providerId: String): String =
        runCatching { HikariApp.instance.providers.byId(providerId)?.config?.name }
            .getOrNull()?.takeIf { it.isNotBlank() } ?: providerId

    private fun parseChapterNumber(label: String): Double {
        val m = Regex("""(\d+(?:\.\d+)?)""").find(label)
        return m?.groupValues?.getOrNull(1)?.toDoubleOrNull() ?: 0.0
    }

    private fun writeSeriesMeta(
        providerId: String,
        mangaUrl: String,
        title: String,
        posterUrl: String?,
        novel: Boolean,
    ) {
        val mangaKey = "$providerId|$mangaUrl"
        val dir = mangaDir(mangaKey).apply { mkdirs() }
        val f = seriesFile(dir)
        val prev = if (f.isFile) runCatching { JSONObject(f.readText()) }.getOrNull() else null
        val pName = resolveProviderName(providerId)
        val effTitle = title.takeIf { it.isNotBlank() } ?: prev?.optString("title").orEmpty().ifBlank { mangaUrl }
        val effPoster = posterUrl?.takeIf { it.isNotBlank() }
            ?: prev?.optString("posterUrl")?.takeIf { it.isNotBlank() }
        runCatching {
            f.writeText(
                JSONObject().apply {
                    put("v", 1)
                    put("mangaKey", mangaKey)
                    put("providerId", providerId)
                    put("providerName", pName)
                    put("mangaUrl", mangaUrl)
                    put("title", effTitle)
                    if (!effPoster.isNullOrBlank()) put("posterUrl", effPoster)
                    put("isNovel", novel)
                    put("updatedAt", System.currentTimeMillis())
                }.toString()
            )
        }
    }

    /** Downloaded image pages in order, null when the chapter is not offline. */
    fun offlinePages(mangaKey: String, chapterUrl: String): List<OfflinePage>? {
        val dir = resolveChapterDir(mangaKey, chapterUrl) ?: return null
        val mf = File(dir, "meta.json")
        if (!mf.isFile) return null
        val m = runCatching { JSONObject(mf.readText()) }.getOrNull() ?: return null
        if (m.optString("type") != "image") return null
        val arr = m.optJSONArray("pages") ?: return null
        if (arr.length() == 0) return null
        val out = ArrayList<OfflinePage>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val fn = o.optString("file")
            if (fn.isBlank()) continue
            val f = File(dir, fn)
            if (!f.isFile) return null
            out += OfflinePage(
                file = f.absolutePath,
                pageUrl = o.optString("pageUrl"),
                url = o.optString("url"),
            )
        }
        return out.takeIf { it.isNotEmpty() }
    }

    /** Downloaded novel text parts in order, null when not offline. */
    fun offlineText(mangaKey: String, chapterUrl: String): List<String>? {
        val m = readMeta(mangaKey, chapterUrl) ?: return null
        if (m.optString("type") != "text") return null
        val arr = m.optJSONArray("parts") ?: return null
        if (arr.length() == 0) return null
        return (0 until arr.length()).map { arr.optString(it) }.filter { it.isNotBlank() }
            .takeIf { it.isNotEmpty() }
    }

    // ---- Downloads ----

    fun downloadChapter(
        providerId: String,
        mangaUrl: String,
        title: String,
        posterUrl: String?,
        chapter: MangaChapter,
    ) {
        val mangaKey = "$providerId|$mangaUrl"
        val key = stateKey(mangaKey, chapter.url)
        if (isDownloaded(mangaKey, chapter.url)) return
        chapterJobs[key]?.takeIf { it.isActive } ?: run {
            states[key] = DlState(DlStatus.QUEUED)
            ping()
            chapterJobs[key] = scope.launch {
                try {
                    runChapter(providerId, mangaUrl, title, posterUrl, chapter)
                } finally {
                    chapterJobs.remove(key)
                }
            }
        }
    }

    fun downloadAll(
        providerId: String,
        mangaUrl: String,
        title: String,
        posterUrl: String?,
        chapters: List<MangaChapter>,
    ) {
        val mangaKey = "$providerId|$mangaUrl"
        mangaJobs[mangaKey]?.takeIf { it.isActive } ?: run {
            mangaJobs[mangaKey] = scope.launch {
                try {
                    val pending = chapters.filter { !isDownloaded(mangaKey, it.url) }
                    if (pending.isEmpty()) return@launch
                    for (c in pending) {
                        states[stateKey(mangaKey, c.url)] = DlState(DlStatus.QUEUED, 0, 0)
                    }
                    ping()
                    // Chapters used to run one after another — a 500-chapter
                    // series took hours. Several chapters now run together, and
                    // their pages share one global picture limit, so the
                    // connection stays busy instead of downloading 3 images at a
                    // time in a single chapter.
                    val chapterGate = Semaphore(CHAPTER_PARALLEL)
                    val done = java.util.concurrent.atomic.AtomicInteger(0)
                    coroutineScope {
                        pending.map { c ->
                            async {
                                chapterGate.withPermit {
                                    ensureActive()
                                    ping()
                                    runChapter(providerId, mangaUrl, title, posterUrl, c)
                                    ensureActive()
                                    val n = done.incrementAndGet()
                                    if (n % 5 == 0 || n == pending.size) {
                                        Logs.log("Manga", "offline [$providerId] ${title.take(40)} all $n/${pending.size}")
                                    }
                                }
                            }
                        }.awaitAll()
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (t: Throwable) {
                    Logs.log("Manga", "offline [$providerId] download-all failed: ${t.message?.take(120)}")
                } finally {
                    mangaJobs.remove(mangaKey)
                    ping()
                }
            }
        }
    }

    fun cancelChapter(mangaKey: String, chapterUrl: String) {
        val key = stateKey(mangaKey, chapterUrl)
        chapterJobs.remove(key)?.cancel()
        if (states[key]?.status == DlStatus.RUNNING || states[key]?.status == DlStatus.QUEUED) {
            states[key] = DlState()
            ping()
        }
    }

    fun cancelManga(mangaKey: String) {
        mangaJobs.remove(mangaKey)?.cancel()
        for ((k, j) in chapterJobs) {
            if (k.startsWith(mangaKey + "\n")) {
                j.cancel()
                chapterJobs.remove(k)
                if (states[k]?.status == DlStatus.RUNNING || states[k]?.status == DlStatus.QUEUED) {
                    states[k] = DlState()
                }
            }
        }
        ping()
    }

    fun deleteChapter(mangaKey: String, chapterUrl: String) {
        val key = stateKey(mangaKey, chapterUrl)
        chapterJobs.remove(key)?.cancel()
        runCatching { (resolveChapterDir(mangaKey, chapterUrl) ?: chapterDir(mangaKey, chapterUrl)).deleteRecursively() }
        offlineSets[mangaKey]?.remove(chapterUrl)
        states[key] = DlState()
        ping()
    }

    fun deleteManga(mangaKey: String) {
        cancelManga(mangaKey)
        runCatching { mangaDir(mangaKey).deleteRecursively() }
        offlineSets.remove(mangaKey)
        for (k in states.keys) {
            if (k.startsWith(mangaKey + "\n")) states[k] = DlState()
        }
        ping()
    }

    private suspend fun runChapter(
        providerId: String,
        mangaUrl: String,
        title: String,
        posterUrl: String?,
        chapter: MangaChapter,
    ) {
        val mangaKey = "$providerId|$mangaUrl"
        val key = stateKey(mangaKey, chapter.url)
        val novel = isNovel(providerId)
        writeSeriesMeta(providerId, mangaUrl, title, posterUrl, novel)
        val item = MediaItem(
            providerId = providerId,
            id = mangaUrl,
            title = title.ifBlank { mangaUrl },
            type = MediaType.SERIES,
            posterUrl = posterUrl?.takeIf { it.isNotBlank() },
            rawType = if (novel) "novel" else "manga",
        )
        val ep = Episode(number = 1, id = chapter.url, name = chapter.name, image = null, season = 1)
        states[key] = DlState(DlStatus.RUNNING, 0, 0)
        ping()
        try {
            val p = HikariApp.instance.providers.byId(providerId)
                ?: throw Exception("engine not installed")
            val sources = runCatching { p.getStreams(item, ep) }.getOrThrow()
            if (novel) {
                val parts = sources.mapNotNull { it.text.takeIf { t -> t.isNotBlank() } }
                if (parts.isEmpty()) throw Exception("chapter text unavailable")
                writeTextMeta(providerId, mangaUrl, posterUrl, chapter, title, parts)
                writeSeriesMeta(providerId, mangaUrl, title, posterUrl, true)
                offlineSet(mangaKey).add(chapter.url)
                states[key] = DlState(DlStatus.DONE, parts.size, parts.size)
            } else {
                val pages = sources.filter { it.url.isNotBlank() && it.url.startsWith("http") }
                    .distinctBy { it.url.substringBefore("?").substringBefore("#").trim().lowercase() }
                if (pages.isEmpty()) throw Exception("no readable pages")
                states[key] = DlState(DlStatus.RUNNING, 0, pages.size)
                ping()
                downloadPages(providerId, mangaUrl, posterUrl, chapter, title, pages, key)
                writeSeriesMeta(providerId, mangaUrl, title, posterUrl, false)
            }
            Logs.log("Manga", "offline [$providerId] ${title.take(40)} saved ${chapter.label}")
        } catch (e: CancellationException) {
            states[key] = DlState()
            ping()
            throw e
        } catch (t: Throwable) {
            states[key] = DlState(DlStatus.FAILED, error = t.message?.take(160))
            Logs.log("Manga", "offline [$providerId] ${chapter.label} failed: ${t.message?.take(160)}")
            ping()
        }
    }

    private suspend fun downloadPages(
        providerId: String,
        mangaUrl: String,
        posterUrl: String?,
        chapter: MangaChapter,
        title: String,
        pages: List<com.hikari.app.data.StreamSource>,
        key: String,
    ) = coroutineScope {
        val mangaKey = "$providerId|$mangaUrl"
        val dir = chapterDir(mangaKey, chapter.url)
        val sem = imageGate
        val failed = java.util.concurrent.atomic.AtomicInteger(0)
        val files = pages.mapIndexed { i, s ->
            async {
                sem.withPermit {
                    ensureActive()
                    val data = downloadImage(s.url, s.headers)
                    if (data == null) {
                        failed.incrementAndGet()
                        val cur = states[key]
                        if (cur != null) {
                            states[key] = cur.copy(done = cur.done + 1)
                            ping()
                        }
                        return@withPermit null
                    }
                    val ext = extForContentType(null, s.url, data)
                    val fn = i.toString().padStart(4, '0') + "." + ext
                    runCatching { File(dir, fn).apply { parentFile?.mkdirs() }.writeBytes(data) }
                        .getOrNull() ?: return@withPermit null
                    val cur = states[key]
                    if (cur != null) {
                        states[key] = cur.copy(done = cur.done + 1)
                        ping()
                    }
                    Triple(fn, s.pageUrl, s.url)
                }
            }
        }.awaitAll().filterNotNull().sortedBy { it.first }
        if (files.isEmpty()) throw Exception("no pages could be saved")
        if (failed.get() > 0) {
            Logs.log("Manga", "offline ${title.take(40)} ${chapter.label}: ${failed.get()}/${pages.size} pages failed")
        }
        val arr = JSONArray()
        files.forEach { (fn, pageUrl, url) ->
            arr.put(JSONObject().apply {
                put("file", fn)
                put("pageUrl", pageUrl)
                put("url", url)
            })
        }
        runCatching {
            File(dir, "meta.json").apply { parentFile?.mkdirs() }.writeText(
                JSONObject().apply {
                    put("v", 1)
                    put("type", "image")
                    put("mangaKey", mangaKey)
                    put("providerId", providerId)
                    put("mangaUrl", mangaUrl)
                    if (!posterUrl.isNullOrBlank()) put("posterUrl", posterUrl)
                    put("isNovel", false)
                    put("title", title)
                    put("chapter", chapter.label)
                    put("chapterNumber", chapter.number)
                    put("chapterUrl", chapter.url)
                    put("pages", arr)
                    put("at", System.currentTimeMillis())
                }.toString()
            )
        }.getOrThrow()
        states[key] = DlState(DlStatus.DONE, files.size, pages.size)
        offlineSet(mangaKey).add(chapter.url)
        ping()
    }

    private fun writeTextMeta(
        providerId: String,
        mangaUrl: String,
        posterUrl: String?,
        chapter: MangaChapter,
        title: String,
        parts: List<String>,
    ) {
        val mangaKey = "$providerId|$mangaUrl"
        val arr = JSONArray()
        parts.forEach { arr.put(it) }
        File(chapterDir(mangaKey, chapter.url), "meta.json").apply { parentFile?.mkdirs() }.writeText(
            JSONObject().apply {
                put("v", 1)
                put("type", "text")
                put("mangaKey", mangaKey)
                put("providerId", providerId)
                put("mangaUrl", mangaUrl)
                if (!posterUrl.isNullOrBlank()) put("posterUrl", posterUrl)
                put("isNovel", true)
                put("title", title)
                put("chapter", chapter.label)
                put("chapterNumber", chapter.number)
                put("chapterUrl", chapter.url)
                put("parts", arr)
                put("at", System.currentTimeMillis())
            }.toString()
        )
    }

    private fun downloadImage(url: String, headers: Map<String, String>): ByteArray? {
        repeat(2) {
            runCatching {
                Http.get(url, headers).use { resp ->
                    if (!resp.isSuccessful) return@runCatching null
                    val body = resp.body?.bytes() ?: return@runCatching null
                    if (isPlausibleImage(body)) return body
                    return@runCatching null
                }
            }.getOrNull()?.let { return it }
        }
        return null
    }

    /** Extension from the reply's content type, else the URL, else the bytes. */
    fun extForContentType(contentType: String?, url: String, bytes: ByteArray? = null): String {
        val c = contentType.orEmpty().lowercase()
        when {
            "png" in c -> return "png"
            "webp" in c -> return "webp"
            "gif" in c -> return "gif"
            "avif" in c -> return "avif"
            "bmp" in c -> return "bmp"
            "jpeg" in c || "jpg" in c -> return "jpg"
        }
        val tail = url.substringBefore("?").substringBefore("#").substringAfterLast('.', "").lowercase()
        if (tail in listOf("jpg", "jpeg", "png", "webp", "gif", "avif", "bmp")) {
            return if (tail == "jpeg") "jpg" else tail
        }
        if (bytes != null && bytes.size >= 12) {
            if (bytes[0] == 0x89.toByte() && bytes[1] == 0x50.toByte()) return "png"
            if (bytes[0] == 0x47.toByte() && bytes[1] == 0x49.toByte()) return "gif"
            if (bytes[0] == 'R'.code.toByte() && bytes[1] == 'I'.code.toByte()) return "webp"
        }
        return "jpg"
    }

    private fun isPlausibleImage(b: ByteArray): Boolean {
        if (b.size < 512) return false
        if (b.size >= 2 && b[0] == 0xFF.toByte() && b[1] == 0xD8.toByte()) return true // JPEG
        if (b.size >= 4 && b[0] == 0x89.toByte() && b[1] == 0x50.toByte()) return true // PNG
        if (b.size >= 3 && b[0] == 0x47.toByte() && b[1] == 0x49.toByte()) return true // GIF
        if (b.size >= 12 && b[0] == 'R'.code.toByte() && b[8] == 'W'.code.toByte()) return true // WEBP
        if (b.size >= 2 && b[0] == 'B'.code.toByte() && b[1] == 'M'.code.toByte()) return true // BMP
        // Unknown magic but a real payload (some CDNs serve raw streams).
        return b.size > 4096
    }
}
