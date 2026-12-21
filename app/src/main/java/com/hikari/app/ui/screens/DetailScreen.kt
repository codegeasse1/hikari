package com.hikari.app.ui.screens
import androidx.compose.ui.focus.focusRequester
import com.hikari.app.i18n.I18n
import com.hikari.app.i18n.tr
import com.hikari.app.i18n.trTag

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.OndemandVideo
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.zIndex
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import coil.compose.AsyncImage
import com.hikari.app.HikariApp
import com.hikari.app.R
import com.hikari.app.data.ContentRepository
import com.hikari.app.data.ContentRepository.StreamLookup
import com.hikari.app.data.AnimeMetadataRepository
import com.hikari.app.data.AppStore
import com.hikari.app.data.CatalogRef
import com.hikari.app.data.CastMember
import com.hikari.app.data.CompanyRef
import com.hikari.app.data.Episode
import com.hikari.app.data.HistoryEntry
import com.hikari.app.data.LibraryCategory
import com.hikari.app.data.MediaItem
import com.hikari.app.data.MediaType
import com.hikari.app.data.screenTypeFor
import com.hikari.app.data.isSiteScraperProviderId
import com.hikari.app.data.ProviderType
import com.hikari.app.data.RatingSource
import com.hikari.app.data.RatingVerdict
import com.hikari.app.data.Ratings
import com.hikari.app.data.StreamCache
import com.hikari.app.data.StreamSource
import com.hikari.app.download.BatchServerPlanner
import com.hikari.app.data.TitleDetails
import com.hikari.app.data.TitleExtras
import com.hikari.app.data.TitleRating
import com.hikari.app.data.TmdbMeta
import com.hikari.app.data.TmdbSourceType
import com.hikari.app.data.TmdbSpec
import com.hikari.app.data.TmdbStills
import com.hikari.app.data.TmdbScreenshots
import com.hikari.app.data.Translator
import com.hikari.app.data.Trailer
import com.hikari.app.data.WatchProgress
import com.hikari.app.tracker.TrackerSync
import com.hikari.app.net.StreamProbe
import com.hikari.app.player.PlayerActivity
import com.hikari.app.player.StreamsLive
import com.hikari.app.providers.ContentProvider
import com.hikari.app.providers.IptvProvider
import com.hikari.app.ui.Artwork
import com.hikari.app.ui.components.flightTarget
import com.hikari.app.ui.LoadingStyles
import com.hikari.app.ui.premium.PremiumActionPill
import com.hikari.app.ui.premium.PremiumBentoCard
import com.hikari.app.ui.premium.PremiumIconPill
import com.hikari.app.ui.premium.isPremiumUi
import com.hikari.app.ui.premium.premiumParallax
import com.hikari.app.ui.premium.premiumPressScale
import com.hikari.app.ui.premium.premiumStagger
import com.hikari.app.ui.premium.rememberPremiumPalette
import com.hikari.app.ui.PosterArt
import com.hikari.app.ui.PosterLoader
import com.hikari.app.ui.openUrl
import com.hikari.app.ui.openYouTubeVideo
import com.hikari.app.ui.rememberPosterScore
import com.hikari.app.ui.rememberPosterStyle
import com.hikari.app.ui.components.ChoiceDialog
import com.hikari.app.ui.components.ChoiceItem
import com.hikari.app.ui.components.EmptyState
import com.hikari.app.ui.components.CategoryPickerSheet
import com.hikari.app.ui.components.GlassShape
import com.hikari.app.ui.theme.rememberGlassTokens
import com.hikari.app.ui.components.HeroArtwork
import com.hikari.app.ui.components.ShimmerRow
import com.hikari.app.ui.navigation.Routes
import com.hikari.app.tv.tvPress
import com.hikari.app.tv.Cs3
import com.hikari.app.tv.Cs3ActorCard
import com.hikari.app.tv.Cs3AntiSpoilerPill
import com.hikari.app.tv.Cs3CastHeader
import com.hikari.app.tv.Cs3CountHeader
import com.hikari.app.tv.Cs3EpisodeCard
import com.hikari.app.tv.Cs3HeaderLink
import com.hikari.app.tv.Cs3RatingBadges
import com.hikari.app.tv.Cs3ScreenshotsMosaic
import com.hikari.app.tv.Cs3SectionHeader
import com.hikari.app.tv.Cs3ShelfHeader
import com.hikari.app.tv.Cs3ShowDetails
import com.hikari.app.tv.Cs3SortChip
import com.hikari.app.tv.Cs3TrailerCard
import com.hikari.app.tv.Cs3ViewAllCastCard
import com.hikari.app.web.WebViewActivity
import kotlin.math.roundToInt
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/** Same-extension recommendations for ANY provider, not just CloudStream:
 *  the site's own list when it ships one (CS3's LoadResponse), otherwise the
 *  extension's own catalogue matched by the title's keywords, ranked by
 *  shared genres, then its Popular rail. The opened title can never
 *  recommend itself (matched by ID and by title). Items are ordinary
 *  catalogue rows of that same extension, so they open straight into their
 *  own page. Display only. */
private suspend fun providerRecommendations(
    provider: com.hikari.app.providers.ContentProvider?,
    item: MediaItem,
): List<MediaItem> {
    if (provider == null) return emptyList()
    (provider as? com.hikari.app.cs3.Cs3MainApiProvider)?.let {
        return runCatching { it.getRecommendations(item) }.getOrDefault(emptyList())
    }
    fun normId(id: String) = id.trim().trimEnd('/').lowercase()
    val selfId = normId(item.id)
    val selfTitle = item.searchTitle.trim().lowercase()
    fun isSelf(m: MediaItem): Boolean {
        if (normId(m.id) == selfId) return true
        val t = m.searchTitle.trim().lowercase()
        return t.isNotBlank() && t == selfTitle
    }
    val words = item.searchTitle
        .split(Regex("[^\\p{L}\\p{N}]+"))
        .map { it.trim() }
        .filter { it.length >= 4 }
        .distinct()
    val query = words.take(4).joinToString(" ").ifBlank { item.searchTitle.trim() }
    val found = ArrayList<MediaItem>()
    if (query.isNotBlank() && query.length >= 3) {
        runCatching { provider.search(query, 1) }.getOrDefault(emptyList())
            .filterNot(::isSelf)
            .distinctBy { normId(it.id) }
            .take(18)
            .let { found += it }
    }
    if (found.size < 3) {
        runCatching {
            val refs = provider.catalogs()
            val pop = refs.firstOrNull { it.id == "popular" } ?: refs.firstOrNull()
            pop?.let { provider.getCatalog(it, 1) }.orEmpty()
        }.getOrDefault(emptyList())
            .filterNot(::isSelf)
            .distinctBy { normId(it.id) }
            .let { hits ->
                for (h in hits) {
                    if (found.none { normId(it.id) == normId(h.id) }) found += h
                    if (found.size >= 30) break
                }
            }
    }
    if (found.isEmpty()) return emptyList()
    // Same-kind series first: candidates sharing a genre with the opened
    // title rank ahead, so a xianxia page suggests xianxia — the rest still
    // fill the row when nothing shares a tag.
    val tags = item.genres.map { it.trim().lowercase() }.filter { it.isNotBlank() }.toSet()
    if (tags.isEmpty()) return found.take(18)
    val matched = found.filter { m ->
        m.genres.any { it.trim().lowercase() in tags }
    }
    return (if (matched.isNotEmpty()) matched + (found - matched.toSet()) else found).take(18)
}

class DetailViewModel(app: Application) : AndroidViewModel(app) {
    private val manager = (app as HikariApp).providers
    private val repo = ContentRepository(manager)
    /** The title's own provider asked alone on a short budget — the fast
     *  first half of a re-extract (see the refresh collector in the play
     *  flow below): the dead links almost always came from it. */
    suspend fun originStreamsFast(item: MediaItem, episode: Episode?): List<StreamSource> =
        runCatching { repo.originStreams(item, episode) }.getOrDefault(emptyList())
    suspend fun serversForBatch(
        item: MediaItem,
        episode: Episode,
        originOnly: Boolean = false,
        /** Live downloadable servers for the batch picker: invoked whenever the running lookup grows, so the UI can show servers instantly instead of waiting for the whole union. Null keeps the old blocking shape. */
        onServers: (suspend (List<StreamSource>) -> Unit)? = null,
    ): List<StreamSource> {
        fun dlOk(s: StreamSource) =
            !s.isTorrent && !s.externalUrl && s.ytId.isNullOrBlank() && s.url.startsWith("http", true)
        fun epTag() = "S" + episode.season + "E" + episode.number
        fun log(msg: String) = runCatching {
            com.hikari.app.data.Logs.log("Download", "batch \"${item.title.take(50)}\" ${epTag()} $msg")
        }
        suspend fun publishLive(servers: List<StreamSource>) {
            val sink = onServers ?: return
            if (servers.isEmpty()) return
            try {
                sink(servers)
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
            }
        }
        log("lookup start scope=" + if (originOnly) "origin-only" else "all-extensions")
        if (originOnly) {
            // "This extension": the title's own provider alone, no cross search.
            val origin = runCatching { repo.originStreams(item, episode, 15000L) }.getOrDefault(emptyList())
            val playable = origin.filter { dlOk(it) }
            log("origin-only: ${playable.size} downloadable of ${origin.size} found")
            publishLive(playable)
            return playable
        }
        val origin = runCatching { repo.originStreams(item, episode, 15000L) }.getOrDefault(emptyList())
        val playable = origin.filter { dlOk(it) }
        if (playable.isNotEmpty()) {
            log("origin hit: ${playable.size} downloadable — no sweep needed")
            publishLive(playable)
            return playable
        }
        // "All extensions": the full cross-extension sweep — but one capped
        // pass is not an answer. The play flow retries an unfinished lookup
        // instead of reporting none (see StreamLookup.complete); the batch
        // does the same, bounded by a TOTAL 100s budget across up to three
        // passes, keeping the best partial. A pass cut off by its timeout
        // used to return NOTHING (the lookup never came back, so there was no
        // list to filter) even while the log showed servers landing — the
        // "31 servers found, download-all says none" report. Now every pass
        // harvests its own progressive feed, so a slow pass still queues what
        // it found instead of nothing.
        var best: List<StreamSource> = emptyList()
        var liveSent = 0
        val deadline = android.os.SystemClock.uptimeMillis() + 100_000L
        repeat(3) { pass ->
            val left = deadline - android.os.SystemClock.uptimeMillis()
            if (left <= 0L) {
                log("pass ${pass + 1} skipped: out of budget (best=${best.size})")
                return best
            }
            val partial = java.util.Collections.synchronizedList(ArrayList<StreamSource>())
            val lookup = withTimeoutOrNull(left.coerceAtMost(60_000L)) {
                runCatching {
                    repo.streamsForOutcome(item, episode, onProgress = { got ->
                        val downloadable = got.filter { dlOk(it) }
                        partial.clear()
                        partial.addAll(downloadable)
                        if (downloadable.size > liveSent) {
                            liveSent = downloadable.size
                            publishLive(downloadable)
                        }
                    })
                }.getOrNull()
            }
            val got = (lookup?.servers ?: partial.toList()).filter { dlOk(it) }
            if (got.size > best.size) {
                best = got
                if (got.size > liveSent) {
                    liveSent = got.size
                    publishLive(got)
                }
            }
            log(
                "pass ${pass + 1}: got=${got.size} best=${best.size} " +
                    "complete=${lookup?.complete} timedOut=${lookup == null}",
            )
            if (got.isNotEmpty() && lookup?.complete == true) return got
            if (lookup?.complete == true) return best
        }
        log("lookup done: ${best.size} server(s)")
        return best
    }
    /** One provider's streams for one batch episode (see
     *  ContentRepository.providerStreams) — the composable calls through here
     *  because [repo] is private. */
    suspend fun batchProviderStreams(
        providerId: String,
        item: MediaItem,
        episode: Episode?,
    ): List<StreamSource> = repo.providerStreams(providerId, item, episode)
    suspend fun enqueueBatch(ctx: android.content.Context, item: MediaItem, episodes: List<Episode>, chosen: StreamSource): Int {
        var done = 0
        for (ep in episodes) {
            val servers = runCatching { serversForBatch(item, ep) }.getOrDefault(emptyList())
            if (servers.isEmpty()) continue
            val src = servers.firstOrNull { it.name == chosen.name && it.providerId == chosen.providerId }
                ?: servers.firstOrNull { it.providerId == chosen.providerId }
                ?: servers.firstOrNull { it.name == chosen.name }
                ?: servers[0]
            if (src.url.isBlank()) continue
            val label = if (ep.season > 1) "S" + ep.season + " E" + ep.number else "E" + ep.number
            val epKey = ep.id.ifBlank { "s" + ep.season + "e" + ep.number }
            val task = com.hikari.app.download.DownloadTask(
                id = com.hikari.app.download.DownloadTask.idFor(item.providerId.ifBlank { "detail" }, item.id, epKey, com.hikari.app.download.DownloadKind.OFFLINE),
                title = item.title.ifBlank { "Video" },
                episodeLabel = label,
                poster = item.posterUrl,
                providerId = item.providerId,
                mediaId = item.id,
                episodeId = ep.id,
                sourceName = src.name,
                url = src.url,
                headers = src.headers,
                isM3u8 = src.isM3u8 || src.url.substringBefore("?").lowercase().contains(".m3u8"),
                subtitles = src.subtitles,
                kind = com.hikari.app.download.DownloadKind.OFFLINE,
                status = com.hikari.app.download.DownloadStatus.QUEUED,
                createdAt = System.currentTimeMillis()
            )
            runCatching { com.hikari.app.download.DownloadsRepository.enqueue(ctx, task) }
            done++
        }
        return done
    }

    /** Installed extensions (names for the per-provider diagnostics shown in
     *  the sources sheet's empty state). */
    val providers: StateFlow<List<ContentProvider>> = manager.providers

    private val _meta = MutableStateFlow<MediaItem?>(null)
    val meta: StateFlow<MediaItem?> = _meta.asStateFlow()

    private val _episodes = MutableStateFlow<List<Episode>?>(null)
    val episodes: StateFlow<List<Episode>?> = _episodes.asStateFlow()

    /** True while the origin addon is still listing episodes (so the UI shows
     *  a spinner instead of a misleading "no episodes" for the first seconds). */
    private val _episodesLoading = MutableStateFlow(false)
    val episodesLoading: StateFlow<Boolean> = _episodesLoading.asStateFlow()

    /** True once the origin addon has FINISHED listing episodes (success or
     *  failure). Lets a Play tap tell "episodes still loading" apart from "this
     *  item genuinely has none", so a series is never searched with no episode. */
    private val _episodesLoaded = MutableStateFlow(false)
    val episodesLoaded: StateFlow<Boolean> = _episodesLoaded.asStateFlow()

    private val _episodesFailed = MutableStateFlow(false)
    val episodesFailed: StateFlow<Boolean> = _episodesFailed.asStateFlow()

    private val _vegaPacks =
        MutableStateFlow<List<com.hikari.app.providers.vega.VegaPack>>(emptyList())
    val vegaPacks: StateFlow<List<com.hikari.app.providers.vega.VegaPack>> = _vegaPacks.asStateFlow()
    private val _vegaPackIndex = MutableStateFlow(0)
    val vegaPackIndex: StateFlow<Int> = _vegaPackIndex.asStateFlow()

    private val _vegaPackSummaries =
        MutableStateFlow<Map<Int, com.hikari.app.providers.vega.VegaPackSummary>>(emptyMap())
    val vegaPackSummaries: StateFlow<Map<Int, com.hikari.app.providers.vega.VegaPackSummary>> =
        _vegaPackSummaries.asStateFlow()

    private val _vegaMovieOptions =
        MutableStateFlow<List<com.hikari.app.providers.vega.VegaMovieOption>>(emptyList())
    val vegaMovieOptions: StateFlow<List<com.hikari.app.providers.vega.VegaMovieOption>> =
        _vegaMovieOptions.asStateFlow()
    private val _vegaMovieIndex = MutableStateFlow(0)
    val vegaMovieIndex: StateFlow<Int> = _vegaMovieIndex.asStateFlow()

    /** The page's own "retry the episode list" tap (see [retryEpisodes]). */
    private var episodeRetryJob: Job? = null

    var prefetchJob: Job? = null

    /** What the last prefetch warmed, so leaving the screen can stop its
     *  sweep when no player took it (see [onCleared]). */
    private var prefetchTarget: Pair<MediaItem, Episode?>? = null

    /** Starts the page's stream prefetch, superseding any earlier one. Held
     *  off while the episode list a series' prefetch would be for is still
     *  coming: the prefetch's stream walk holds the same extension's gate, so
     *  starting it mid-load is itself what made the episode list wait. */
    private fun startPrefetch(base: MediaItem) {
        if (base.type == MediaType.SERIES && _episodesLoading.value) return
        if (liveSearchJob?.isActive == true) return
        prefetchJob?.cancel()
        prefetchJob = viewModelScope.launch { prefetchFirstStreams(base) }
    }

    /** A real lookup is starting: the prefetch is superseded (see
     *  [prefetchJob]). Returns immediately; the cancelled job's own provider
     *  call is released by cancellation. */
    fun cancelPrefetch() {
        prefetchJob?.cancel()
        prefetchJob = null
    }

    override fun onCleared() {
        cancelPrefetch()
        liveSearchJob?.cancel()
        liveSearchJob = null
        // Back-out without Play: stop the title's background sweep too, or it
        // keeps asking ~100 providers behind the home screen (the ANR freeze).
        // Skipped while a launched player holds the key (see holdSweepKeys).
        runCatching {
            prefetchTarget?.let { (item, ep) ->
                ContentRepository.cancelSweepFor(item, ep)
            }
        }
        super.onCleared()
    }

    @Volatile
    private var episodeGeneration = 0

    /** Takes the next ticket for an episode load. */
    private fun newEpisodeGeneration(): Int = ++episodeGeneration

    /** Shelves (TMDB extras/ratings/related) run twice per open — once from
     *  the nav args, once from the full origin meta — so the second pass must
     *  win even if the first finishes later. Same ticket pattern as episodes. */
    @Volatile
    private var shelvesGeneration = 0

    private fun newShelvesGeneration(): Int = ++shelvesGeneration

    /** True when the origin's full meta changed the title's identity enough
     *  that the immediate shelves pass (built from nav args) must re-run.
     *  Anything else (poster/backdrop/overview refinements) is already
     *  patched into _meta above and needs no shelf rebuild. */
    private fun shelvesIdentityChanged(a: MediaItem, b: MediaItem): Boolean {
        if (a.type != b.type || a.id != b.id || a.providerId != b.providerId) return true
        if (a.title != b.title || a.originalTitle != b.originalTitle) return true
        if (a.year != b.year || a.rawType != b.rawType) return true
        if (a.genres != b.genres) return true
        return false
    }

    private val _loading = MutableStateFlow(true)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    /** The provider id this page ended up using. Normally the one it was opened
     *  with; when that provider no longer exists, the one [remapMissingProvider]
     *  found for the same title — so Play/History carry a LIVE id. */
    private val _activeProviderId = MutableStateFlow("")
    val activeProviderId: StateFlow<String> = _activeProviderId.asStateFlow()

    private suspend fun remapMissingProvider(missingId: String, titles: List<String>): String? {
        val names = titles.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        if (names.isEmpty()) return null
        return withContext(Dispatchers.IO) {
            // 1) Watch history / library: the same title may still be recorded
            //    against a provider that exists (the user opened it there once).
            runCatching {
                val wanted = names.map { it.lowercase() }.toSet()
                HikariApp.instance.store.historyFlow().first()
                    .firstOrNull {
                        it.title.lowercase().trim() in wanted &&
                            manager.byId(it.providerId) != null
                    }?.providerId
            }.getOrNull()?.let { return@withContext it }

            // 2) The installed providers, same engine first.
            val engine = missingId.substringBefore('|')
            val candidates = manager.providers.value
                .filter { it.config.enabled }
                .sortedBy { if (it.config.id.substringBefore('|') == engine) 0 else 1 }
                .take(6)
            var best: Pair<String, Int>? = null
            for (p in candidates) {
                for (name in names) {
                    val hits = runCatching {
                        withTimeoutOrNull(5_000) { p.search(name, 1) }.orEmpty()
                    }.getOrDefault(emptyList())
                    for (hit in hits) {
                        val score = titleScoreFor(name, hit.title)
                        if (score >= 55 && (best == null || score > best!!.second)) {
                            best = p.config.id to score
                        }
                    }
                    if (best?.first == p.config.id) break
                }
                if ((best?.second ?: 0) >= 100) break
            }
            val found = best?.first
            if (found != null) {
                com.hikari.app.data.Logs.log(
                    "Detail",
                    "provider $missingId no longer exists — remapped " +
                        "\"${names.first()}\" to $found",
                )
            } else {
                com.hikari.app.data.Logs.log(
                    "Detail",
                    "provider $missingId no longer exists and " +
                        "\"${names.first()}\" was not found elsewhere" +
                        (if (names.size > 1) " (tried ${names.size} names)" else ""),
                )
            }
            found
        }
    }

    /** Loose title comparison for [remapMissingProvider] — keeps letters of any
     *  script (a CJK title must not normalise to nothing). */
    private fun titleScoreFor(wanted: String, candidate: String): Int {
        fun norm(s: String) = s.lowercase().replace(Regex("[^\\p{L}\\p{N}]+"), " ").trim()
        val a = norm(wanted)
        val b = norm(candidate)
        if (a.isEmpty() || b.isEmpty()) return 0
        return when {
            a == b -> 100
            b.startsWith(a) || a.startsWith(b) -> 70
            b.contains(a) || a.contains(b) -> 55
            else -> {
                val ta = a.split(' ').filter { it.length > 2 }.toSet()
                val tb = b.split(' ').filter { it.length > 2 }.toSet()
                if (ta.isEmpty() || tb.isEmpty()) 0
                else (ta.intersect(tb).size * 100) / maxOf(ta.size, tb.size)
            }
        }
    }

    /** TMDB \"Recommendations\" shelf for the current title — what people
     *  watched next. Empty until the (background) lookup lands. */
    private val _related = MutableStateFlow<List<MediaItem>>(emptyList())
    val related: StateFlow<List<MediaItem>> = _related.asStateFlow()

    /** TMDB \"Similar\" shelf for the current title. */
    private val _similar = MutableStateFlow<List<MediaItem>>(emptyList())
    val similar: StateFlow<List<MediaItem>> = _similar.asStateFlow()

    /** True when [related] holds the extension's OWN recommendations
     *  (Settings -> Customize -> Recommendations source) rather than TMDB's. */
    private val _relatedFromPlugin = MutableStateFlow(false)
    val relatedFromPlugin: StateFlow<Boolean> = _relatedFromPlugin.asStateFlow()

    /** The extension's OWN recommendations as a standalone row (Settings ->
     *  Customize -> Recommendations source = "TMDB + plugin"): TMDB's
     *  Related/Similar stay untouched and the extension list renders under
     *  "Recommended". Empty unless the combined source is on and the plugin
     *  returned titles the TMDB lists don't already cover. */
    private val _recommended = MutableStateFlow<List<MediaItem>>(emptyList())
    val recommended: StateFlow<List<MediaItem>> = _recommended.asStateFlow()

    /** Detail-page extras (metadata block, Cast, Trailers) for the current
     *  title, from a single background TMDB lookup. Null until it lands, and
     *  stays null when the title has no TMDB match — the sections then simply
     *  don't render. */
    private val _extras = MutableStateFlow<TitleExtras?>(null)
    val extras: StateFlow<TitleExtras?> = _extras.asStateFlow()

    /** True once the shelves upgrade pass for the current page has finished
     *  (or shelves were skipped entirely, e.g. IPTV/error). While false with
     *  empty sections, the page shows