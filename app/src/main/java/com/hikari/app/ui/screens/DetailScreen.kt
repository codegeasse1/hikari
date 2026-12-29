package com.hikari.app.ui.screens
import com.hikari.app.ui.components.RevealAxis
import com.hikari.app.ui.components.scrollReveal
import com.hikari.app.ui.navigation.LocalTaskbarInset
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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import com.hikari.app.tv.tvObsidianFocus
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

    /** TMDB season summaries (posters, counts, names, Specials) for Nuvio-style season cards. */
    private val _tmdbSeasons = MutableStateFlow<List<com.hikari.app.data.TmdbMeta.TmdbSeasonSummary>>(emptyList())
    val tmdbSeasons: StateFlow<List<com.hikari.app.data.TmdbMeta.TmdbSeasonSummary>> = _tmdbSeasons.asStateFlow()

    private val _tmdbTvId = MutableStateFlow<String?>(null)
    val tmdbTvId: StateFlow<String?> = _tmdbTvId.asStateFlow()

    private val enrichedSeasons = java.util.concurrent.ConcurrentHashMap.newKeySet<Int>()
    @Volatile private var usingCinemetaSeasons = false

    /** Lazily fetches TMDB metadata (title, still, overview, air date, rating,
     *  runtime) for any selected season — cached 30 min, no 4-season cap. */
    fun ensureSeasonMeta(seasonNumber: Int) {
        val tvId = _tmdbTvId.value ?: return
        if (seasonNumber in enrichedSeasons) return
        val cur = _episodes.value ?: return
        val imageOnly = usingCinemetaSeasons
        val needs = cur.any { ep ->
            if (ep.season != seasonNumber) return@any false
            val badImg = ep.image.isNullOrBlank() ||
                ep.image!!.contains("episodes.metahub.space", ignoreCase = true)
            if (imageOnly) badImg
            else badImg || ep.overview.isNullOrBlank() || ep.rating == null || ep.released.isNullOrBlank()
        }
        if (!needs) {
            enrichedSeasons.add(seasonNumber)
            return
        }
        enrichedSeasons.add(seasonNumber)
        viewModelScope.launch(Dispatchers.IO) {
            val sm = runCatching { com.hikari.app.data.TmdbMeta.seasonEpisodes(tvId, seasonNumber) }.getOrNull().orEmpty()
            if (sm.isEmpty()) {
                enrichedSeasons.remove(seasonNumber)
                return@launch
            }
            val latest = _episodes.value ?: return@launch
            val updated = latest.map { ep ->
                if (ep.season != seasonNumber) return@map ep
                val tm = sm[ep.number] ?: return@map ep
                val curImg = ep.image?.ifBlank { null }
                val useStill = if (curImg == null || curImg.contains("episodes.metahub.space", ignoreCase = true)) {
                    tm.stillUrl ?: curImg
                } else curImg
                if (imageOnly) {
                    if (useStill != ep.image) ep.copy(image = useStill) else ep
                } else {
                    ep.copy(
                        name = ep.name?.ifBlank { null }?.takeIf { !it.matches(Regex("^Episode\\s+\\d+$", RegexOption.IGNORE_CASE)) } ?: tm.name ?: ep.name,
                        overview = ep.overview?.ifBlank { null } ?: tm.overview,
                        image = useStill,
                        released = ep.released?.ifBlank { null } ?: tm.airDate,
                        rating = ep.rating ?: tm.rating,
                        runtime = ep.runtime ?: tm.runtimeMinutes,
                    )
                }
            }
            if (_tmdbTvId.value == tvId) _episodes.value = updated
        }
    }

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
        if (a.title != b.title) return true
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
     *  empty sections, the page shows skeleton placeholders instead of blank
     *  space — never stale rows, never a settled look mid-load. */
    private val _shelvesSettled = MutableStateFlow(true)
    val shelvesSettled: StateFlow<Boolean> = _shelvesSettled.asStateFlow()

    /** Title logo from the addon legs (Aio/Cinemeta `logo`), for the detail
     *  hero when TMDB — the usual logo source — is off. */
    private val _addonLogo = MutableStateFlow<String?>(null)
    val addonLogo: StateFlow<String?> = _addonLogo.asStateFlow()

    /** Hardened company match: exact shared key, then a guarded prefix rule
     *  for truncated/punctuated variants ("International Media Funds Ma…"
     *  vs "International Media Funds"), then the spaced title form.
     *  Pure string logic in [com.hikari.app.data.TmdbMeta.companyNamesMatch]
     *  so the JVM unit tests cover it. */
    private fun companyNameMatches(a: String, b: String): Boolean =
        com.hikari.app.data.TmdbMeta.companyNamesMatch(a, b)

    /** Addon-first merge for the detail shelves: the winning addon doc's
     *  cast/director/trailers/production win (they are the user's chosen
     *  source order); TMDB fills whatever the addon left bare — cast photos,
     *  certifications, collection, and any row the addon lacks entirely.
     *  Either side may be null (TMDB off / no addon answered). Company logos
     *  additionally consult TMDB directly ([TmdbMeta.companyLogos], which
     *  ignores the metadata toggles by design), so the Production row shows
     *  real logos even with TMDB metadata off. */
    private suspend fun mergeShelfExtras(addon: TitleExtras?, tmdb: TitleExtras?, item: MediaItem): TitleExtras? {
        if (addon == null) return tmdb
        if (tmdb == null) {
            // No TMDB shelves at all (TMDB off): still backfill the addon
            // rows' logos straight from TMDB before giving up on them.
            val logoMap = runCatching { com.hikari.app.data.TmdbMeta.companyLogos(item) }.getOrDefault(emptyMap())
            if (logoMap.isEmpty()) return addon
            return addon.copy(companies = addon.companies.map { c ->
                if (!c.logoUrl.isNullOrBlank()) c
                else com.hikari.app.data.TmdbMeta.companyLogoFor(logoMap, c.name)?.let { c.copy(logoUrl = it) } ?: c
            })
        }
        val addonCast = addon.cast.takeIf { it.isNotEmpty() }
        val mergedCast = addonCast?.map { member ->
            if (!member.profileUrl.isNullOrBlank()) member
            else tmdb.cast.firstOrNull {
                it.name.equals(member.name, ignoreCase = true) && !it.profileUrl.isNullOrBlank()
            }?.let { member.copy(profileUrl = it.profileUrl) } ?: member
        } ?: tmdb.cast
        val aDet = addon.details
        val tDet = tmdb.details
        val mergedDetails = if (aDet == null) tDet else if (tDet == null) aDet else TitleDetails(
            status = aDet.status ?: tDet.status,
            runtimeMinutes = aDet.runtimeMinutes ?: tDet.runtimeMinutes,
            year = aDet.year ?: tDet.year,
            rating = aDet.rating ?: tDet.rating,
            voteCount = aDet.voteCount ?: tDet.voteCount,
            certification = aDet.certification ?: tDet.certification,
            country = aDet.country ?: tDet.country,
            language = aDet.language ?: tDet.language,
            releaseDate = aDet.releaseDate ?: tDet.releaseDate,
            director = aDet.director ?: tDet.director,
            writers = aDet.writers.ifEmpty { tDet.writers },
            imdbId = aDet.imdbId ?: tDet.imdbId,
            genres = aDet.genres.ifEmpty { tDet.genres },
        )
        return TitleExtras(
            details = mergedDetails,
            cast = mergedCast,
            trailers = addon.trailers.takeIf { it.isNotEmpty() } ?: tmdb.trailers,
            castIsCharacters = if (addonCast != null) false else tmdb.castIsCharacters,
            localizedTitle = tmdb.localizedTitle ?: addon.localizedTitle,
            originalTitle = tmdb.originalTitle?.takeIf { it.isNotBlank() }
                ?: addon.originalTitle,
            overview = tmdb.overview ?: addon.overview,
            // Union, not either/or: a Stremio meta doc rarely carries studios
            // (Aio aggregates TMDB server-side for text, not for company rows),
            // so addon-only would drop TMDB's Production row and TMDB-only
            // would drop an addon-only studio. Addon first, TMDB fills gaps.
            // Logos the same way, per company: when the winning row has no
            // logo, TMDB's logo for the same company name fills it in (logo
            // only — names, order and the rest stay exactly as they are).
            // Compared punctuation/case-insensitively, because the two
            // sides punctuate the same studio differently. Whatever is still
            // bare then consults TMDB directly (toggle-independent), so a
            // TMDB company the shelves never carried still lends its logo.
            companies = run {
                val afterShelves = (addon.companies + tmdb.companies)
                    .distinctBy { (if (it.isNetwork) "n" else "c") + "|" + it.id }
                    .map { c ->
                        if (!c.logoUrl.isNullOrBlank()) c
                        else tmdb.companies.firstOrNull { t ->
                            t.name.isNotBlank() && !t.logoUrl.isNullOrBlank() &&
                                companyNameMatches(t.name, c.name)
                        }?.let { c.copy(logoUrl = it.logoUrl) } ?: c
                    }
                if (afterShelves.all { !it.logoUrl.isNullOrBlank() }) return@run afterShelves.take(10)
                val logoMap = runCatching {
                    com.hikari.app.data.TmdbMeta.companyLogos(item)
                }.getOrDefault(emptyMap())
                if (logoMap.isEmpty()) return@run afterShelves.take(10)
                afterShelves.map { c ->
                    if (!c.logoUrl.isNullOrBlank()) c
                    else com.hikari.app.data.TmdbMeta.companyLogoFor(logoMap, c.name)?.let { c.copy(logoUrl = it) } ?: c
                }.take(10)
            },
            collection = tmdb.collection,
        )
    }

    private val _ratings = MutableStateFlow<List<TitleRating>>(emptyList())
    val ratings: StateFlow<List<TitleRating>> = _ratings.asStateFlow()


    private val _streamsReady = MutableStateFlow(false)
    val streamsReady: StateFlow<Boolean> = _streamsReady.asStateFlow()

    /** Growing list of sources found SO FAR for the current lookup, re-emitted
     *  after every provider answers — lets the UI start playback the instant
     *  the first server appears instead of waiting for all providers. */
    private val _liveStreams = MutableStateFlow<List<StreamSource>>(emptyList())
    val liveStreams: StateFlow<List<StreamSource>> = _liveStreams.asStateFlow()

    @Volatile
    var liveSink: (suspend (List<StreamSource>) -> Unit)? = null

    /** The in-flight Play-tap server search (see openStreams): cancelled when
     *  its server page closes without playback, when the player takes over,
     *  and when the screen itself goes away — so no abandoned tap keeps
     *  searching (or resurrecting a dead session) behind the UI. */
    @Volatile
    var liveSearchJob: Job? = null

    /** Full stop for a server page closed without playback: the tap's search
     *  coroutine is cancelled, the late-server sink is detached, the title's
     *  background sweep is abandoned, and the live session is dropped. The
     *  next Play re-searches live from zero. No-op when a player is up
     *  (callers guard with playerLaunched) — a playing title keeps its
     *  background search so other servers can still be picked. */
    fun abandonLiveSearch(sid: String, item: MediaItem?, episode: Episode?) {
        liveSearchJob?.cancel()
        liveSearchJob = null
        liveSink = null
        if (item != null) ContentRepository.abandonSweepFor(item, episode)
        StreamsLive.abandon(sid)
        if (!StreamsLive.isActive(sid)) {
            runCatching { ContentRepository.cancelAllSearches() }
        }
    }

    /** How many addons were asked for sources on the last lookup. */
    private val _searchedProviders = MutableStateFlow(0)
    val searchedProviders: StateFlow<Int> = _searchedProviders.asStateFlow()

    /** Reason the last lookup came up empty (origin addon's message). */
    private val _streamError = MutableStateFlow<String?>(null)
    val streamError: StateFlow<String?> = _streamError.asStateFlow()

    /** The set of addons asked for sources, Stremio-style: every installed
     *  Stremio addon plus the origin provider itself (so CS3 plugins and
     *  universal scrapers keep their own pipeline), plus any Nuvio provider
     *  that could resolve the item to a TMDB id. */
    private fun streamTargets(item: MediaItem): List<ContentProvider> =
        manager.providers.value.filter {
            it.config.enabled &&
                (it.config.type == ProviderType.STREMIO ||
                    it.config.id == item.providerId ||
                    it.config.type == ProviderType.SKYSTREAM ||
                    it.config.type == ProviderType.ANIYOMI ||
                    (it.config.type == ProviderType.NUVIO &&
                        com.hikari.app.nuvio.TmdbResolver.isLikelyResolvable(item)))
        }

    private fun recordOutcome(result: List<StreamSource>, item: MediaItem) {
        _searchedProviders.value = streamTargets(item).size
        if (result.isNotEmpty()) {
            runCatching { com.hikari.app.data.TitleQuality.remember(item, result) }
        }
        if (result.isEmpty()) {
            val origin = manager.byId(item.providerId)
            val originMessage = when (origin?.config?.type) {
                ProviderType.STREMIO ->
                    com.hikari.app.providers.StremioAddon.streamErrors[item.providerId]
                ProviderType.CS3 ->
                    com.hikari.app.cs3.Cs3MainApiProvider.streamErrors[item.providerId]
                ProviderType.HIKARI ->
                    com.hikari.app.providers.HikariProviderAdapter.streamErrors[item.providerId]
                ProviderType.UNIVERSAL ->
                    com.hikari.app.providers.UniversalScraper.streamErrors[item.providerId]
                ProviderType.NUVIO ->
                    com.hikari.app.nuvio.NuvioScraper.streamErrors[item.providerId]
                ProviderType.SKYSTREAM ->
                    com.hikari.app.skystream.SkyStreamProvider.lastOutcome[item.providerId]
                        ?: com.hikari.app.skystream.SkyStreamProvider.streamErrors[item.providerId]
                ProviderType.ANIYOMI ->
                    com.hikari.app.aniyomi.AniyomiProvider.lastOutcome[item.providerId]
                        ?: com.hikari.app.aniyomi.AniyomiProvider.streamErrors[item.providerId]
                ProviderType.VEGA ->
                    com.hikari.app.providers.vega.VegaProvider.streamErrors[item.providerId]
                ProviderType.ZANGETSU ->
                    com.hikari.app.zangetsu.ZangetsuProvider.streamErrors[item.providerId]
                ProviderType.SORA ->
                    com.hikari.app.sora.SoraProvider.streamErrors[item.providerId]
                ProviderType.ANYMEX ->
                    com.hikari.app.anymex.AnymexProvider.streamErrors[item.providerId]
                ProviderType.ANYMEX_MANGA ->
                    com.hikari.app.anymex.AnymexMangaProvider.lastOutcome[item.providerId]
                ProviderType.IPTV ->
                    com.hikari.app.providers.IptvProvider.iptvErrors[item.providerId]
                ProviderType.JELLYFIN ->
                    com.hikari.app.providers.servers.JellyfinProvider.streamErrors[item.providerId]
                ProviderType.PLEX ->
                    com.hikari.app.providers.servers.PlexProvider.streamErrors[item.providerId]
                ProviderType.SEANIME ->
                    com.hikari.app.providers.seanime.SeanimeProvider.streamErrors[item.providerId]
                else -> null
            }
            _streamError.value = originMessage?.takeIf {
                it.isNotBlank() && !com.hikari.app.net.CloudflareVerifier.isVerificationMessage(it)
            }
        } else {
            _streamError.value = null
        }
    }

    private var activeLoadKey: String? = null
    private var activeLoadJob: kotlinx.coroutines.Job? = null

    fun load(providerId: String, type: MediaType, mediaId: String, title: String, posterUrl: String?, rawType: String) {
        val reqKey = "$providerId|$mediaId"
        if (activeLoadKey == reqKey) {
            if (activeLoadJob?.isActive == true) return
            val hasGoodData = !_loading.value && _error.value == null &&
                _episodesLoaded.value && (type != MediaType.SERIES || !_episodes.value.isNullOrEmpty()) &&
                _extras.value != null
            if (hasGoodData) return
        }
        activeLoadJob?.cancel()
        activeLoadKey = reqKey
        var loadJob: kotlinx.coroutines.Job? = null
        val work = com.hikari.app.work.BackgroundWork.begin(
            "Opening \"${title.take(60)}\"",
        ) { loadJob?.cancel() }
        loadJob = viewModelScope.launch {
            _loading.value = true
            _error.value = null
            _streamsReady.value = false
            _streamError.value = null
            _episodes.value = null
            _episodesLoaded.value = false
            _episodesLoading.value = false
            _episodesFailed.value = false
            _extras.value = null
            _shelvesSettled.value = false
            _related.value = emptyList()
            _similar.value = emptyList()
            _relatedFromPlugin.value = false
            _recommended.value = emptyList()
            val isTmdbRow = providerId == "tmdb" || rawType.equals("tmdb", ignoreCase = true)
            val isTrackerRow = providerId.lowercase() in setOf(
                "anilist", "simkl", "mal", "kitsu", "shikimori", "trakt"
            )
            val isIptv = com.hikari.app.data.IptvMark.isIptvProvider(providerId)
            val resolvedPoster = posterUrl?.takeIf { it.isNotBlank() }
                ?: com.hikari.app.ui.navigation.Routes.peekStashedPoster(providerId, mediaId)
            val needsMissingRemap = manager.byId(providerId) == null && !isTrackerRow
            val tmdbNamesImmediate = if (isTmdbRow && needsMissingRemap) {
                withTimeoutOrNull(3_000) {
                    runCatching { TmdbMeta.titlesForId(mediaId, type) }.getOrNull()
                }
            } else null
            val originalNameImmediate = if (needsMissingRemap) {
                tmdbNamesImmediate?.second?.takeIf { it.isNotBlank() }
                    ?: if (isIptv) null else withTimeoutOrNull(2_500L) { englishSearchName(title, isTmdbRow) }
            } else null
            val activeProvider = if (!needsMissingRemap) {
                providerId
            } else {
                val lookupNames = listOfNotNull(title.takeIf { it.isNotBlank() }, originalNameImmediate)
                    .distinctBy { it.lowercase() }
                remapMissingProvider(providerId, lookupNames) ?: providerId
            }
            _activeProviderId.value = activeProvider
            if (manager.byId(activeProvider) == null && !isTmdbRow && !isTrackerRow) {
                _error.value =
                    "The extension this title came from is no longer installed. " +
                        "Install it again from Sources & Extensions, or open the " +
                        "title from Search."
                _loading.value = false
                _episodesLoaded.value = true
                _shelvesSettled.value = true
                return@launch
            }
            val base = MediaItem(
                activeProvider, mediaId, title, type,
                posterUrl = resolvedPoster,
                rawType = rawType,
                originalTitle = originalNameImmediate.orEmpty(),
            )
            val memMeta = runCatching { repo.metaMemoryOrNull(base) }.getOrNull()
            _meta.value = (memMeta ?: base).let { initial ->
                initial.copy(
                    title = base.title.ifBlank { initial.title },
                    originalTitle = base.originalTitle.ifBlank { initial.originalTitle },
                    posterUrl = initial.posterUrl?.takeIf { p -> p.isNotBlank() } ?: base.posterUrl,
                )
            }
            // First paint happens right below (_loading = false): nav-arg/stashed
            // poster & title are already on screen, so online translation/TMDB
            // name resolution never blocks MRDS or non-English detail opens.
            _loading.value = false
            val snapGen = shelvesGeneration
            val originalNameDeferred = if (originalNameImmediate != null || isIptv) {
                null
            } else {
                async(Dispatchers.IO) {
                    val tmdbSecond = if (isTmdbRow) {
                        withTimeoutOrNull(4_000L) {
                            runCatching { TmdbMeta.titlesForId(mediaId, type) }.getOrNull()?.second
                        }?.takeIf { it.isNotBlank() }
                    } else null
                    tmdbSecond ?: withTimeoutOrNull(2_500L) { englishSearchName(title, isTmdbRow) }
                }
            }
            launch(Dispatchers.IO) {
                // Paint any cached snapshot FIRST before relieving heap pressure
                // so a GC pause can never stall the first detail frame.
                runCatching {
                    val snapFamily = manager.byId(base.providerId)?.config?.type
                    val snapAddonsKey = manager.providers.value
                        .filterIsInstance<com.hikari.app.providers.StremioAddon>()
                        .joinToString("|") { it.config.id + ":" + it.config.enabled }
                    val snapFp = com.hikari.app.data.MetaSources.fingerprint(base, snapFamily, snapAddonsKey)
                    com.hikari.app.data.DetailSnapshotCache.get(
                        "${base.providerId}|${base.id}", snapFp,
                    )?.let { snap ->
                        if (snapGen == shelvesGeneration && !_shelvesSettled.value) {
                            _extras.value = snap.extras
                            _related.value = snap.related
                            _similar.value = snap.similar
                            _recommended.value = snap.recommended
                            _addonLogo.value = snap.addonLogo
                        }
                    }
                }
                runCatching { HikariApp.instance.relieveHeapPressure("detail") }
            }
            // Start shelves + hero artwork IMMEDIATELY at t=0ms instead of
            // blocking up to 6.5s on originalNameDeferred before asking TMDB
            // or metadata addons (fixes slow blank-header opens).
            val fullShelvesJob: Job? = if (!com.hikari.app.data.IptvMark.of(base)) {
                launch(Dispatchers.IO) {
                    if (base.backdropUrl.isNullOrBlank()) {
                        launch {
                            val art = runCatching {
                                withTimeoutOrNull(2_500L) { TmdbMeta.artwork(base) }
                            }.getOrNull()
                            if (art != null && snapGen == shelvesGeneration) {
                                _meta.value = _meta.value?.let { cur ->
                                    cur.copy(
                                        posterUrl = cur.posterUrl?.takeIf { it.isNotBlank() } ?: art.first,
                                        backdropUrl = cur.backdropUrl?.takeIf { it.isNotBlank() } ?: art.second,
                                    )
                                }
                            }
                        }
                    }
                    originalNameDeferred?.let { def ->
                        launch {
                            val resolvedOrig = runCatching { def.await() }.getOrNull()
                            if (!resolvedOrig.isNullOrBlank() && snapGen == shelvesGeneration) {
                                _meta.value = _meta.value?.let { cur ->
                                    if (cur.originalTitle.isBlank()) cur.copy(originalTitle = resolvedOrig) else cur
                                }
                            }
                        }
                    }
                    loadShelves(base, newShelvesGeneration())
                }
            } else {
                // IPTV channels get no shelves passes at all: settle now so
                // no skeleton ever waits on a pass that will never run.
                _shelvesSettled.value = true
                null
            }
            _vegaPacks.value = emptyList()
            _vegaMovieOptions.value = emptyList()
            _vegaPackSummaries.value = emptyMap()
            _vegaPackIndex.value = 0
            _vegaMovieIndex.value = 0
            if (activeProvider.startsWith("vega|")) {
                (manager.byId(activeProvider) as? com.hikari.app.providers.vega.VegaProvider)?.let { p ->
                    p.setSelectedPack(mediaId, 0)
                    p.setSelectedLink(mediaId, null)
                }
            }
            if (type != MediaType.SERIES) {
                startPrefetch(base)
            }
            // Stale-while-revalidate for title metadata too: paint any disk-cached
            // overview/art/rating right away while live meta refreshes underneath.
            launch {
                val diskMeta = runCatching { repo.metaFastOrNull(base) }.getOrNull() ?: return@launch
                if (snapGen == shelvesGeneration) {
                    val cur = _meta.value
                    if (cur == null || cur == base || (cur.overview.isNullOrBlank() && !diskMeta.overview.isNullOrBlank())) {
                        _meta.value = diskMeta.copy(
                            title = base.title.ifBlank { diskMeta.title },
                            originalTitle = base.originalTitle.ifBlank { cur?.originalTitle.orEmpty() }.ifBlank { diskMeta.originalTitle },
                        )
                    }
                }
            }
            val metaDeferred = async { runCatching { repo.metaFor(base) }.getOrDefault(base) }
            val gen = newEpisodeGeneration()
            // IPTV: a live channel gets NO TMDB shelves — no ratings strip, no
            // Cast/Trailers, and above all no Related/Similar row, which for a
            // channel name ("Sony TV HD") returned a shelf of unrelated films.
            // See [com.hikari.app.data.IptvMark].
            // (Single immediate shelves pass lives above, right after _loading=false.)
            // Upgrade pass once the origin's /meta lands: same shelves rebuilt
            // from the full item (year/genres/ids), winning over the immediate
            // pass via the newer ticket. (IPTV guard lives on the immediate
            // pass too; channels get no shelves either way.)
            launch {
                val fullMeta = metaDeferred.await()
                if (gen == episodeGeneration && !com.hikari.app.data.IptvMark.of(fullMeta)) {
                    // Bounded wait for the immediate full pass, then re-run
                    // only when the origin meta changed the title's identity —
                    // the common case is already painted and settled.
                    runCatching { withTimeoutOrNull(20_000L) { fullShelvesJob?.join() } }
                    if (gen == episodeGeneration && shelvesIdentityChanged(base, fullMeta)) {
                        loadShelves(fullMeta, newShelvesGeneration())
                    }
                } else if (gen == episodeGeneration) {
                    // No upgrade pass will run (e.g. IPTV full meta): settle
                    // so skeletons never wait on a pass that never comes.
                    _shelvesSettled.value = true
                }
            }
            val fastMeta = if (metaDeferred.isCompleted) runCatching { metaDeferred.await() }.getOrNull() else null
            launch {
                val full = runCatching { metaDeferred.await() }.getOrNull() ?: return@launch
                if (gen == episodeGeneration) {
                    val cur = _meta.value
                    _meta.value = full.copy(
                        title = base.title.ifBlank { full.title },
                        originalTitle = base.originalTitle.ifBlank { cur?.originalTitle.orEmpty() }.ifBlank { full.originalTitle },
                        // Two or more episodes already proved this is a series
                        // (see below): a late meta must not uncorrect that.
                        type = if (cur?.type == MediaType.SERIES) MediaType.SERIES else full.type,
                    )
                    // A row that ARRIVED as a movie but IS a series (the Bleach
                    // case: 4K HDHUB's row said movie and the first TMDB resolve
                    // agreed, tv only won later): the movie shortcut below has
                    // already settled episodes to empty+loaded by now, so a
                    // mere header correction would leave Episodes (0) until
                    // reopen. Restart the lookup once instead — but only when
                    // it already settled (loaded && !loading), never while a
                    // lookup is still in flight.
                    val corrected = _meta.value
                    if (corrected?.type == MediaType.SERIES && cur?.type != MediaType.SERIES &&
                        _episodesLoaded.value && !_episodesLoading.value &&
                        _episodes.value.isNullOrEmpty()
                    ) {
                        com.hikari.app.data.Logs.log(
                            "Episodes",
                            "\"${corrected.title.take(60)}\" type corrected to series — (re)loading episode list",
                        )
                        reloadEpisodes()
                    }
                }
            }
            withContext(Dispatchers.IO) {
                // The origin's own meta corrects the item's TYPE before the
                // episode list is asked for — CS3 plugins can label a series page
                // as a movie on their search results (LeakPorner actors are
                // NSFW→MOVIE), and getMeta corrects it from the LoadResponse, so
                // episodes must be fetched against the CORRECTED item
                // (loadResponse is cached, so this stays a single origin fetch).
                // The fetch itself was started above, together with the shelves;
                // [fastMeta] is whatever it had ready at 3 seconds (or the
                // row's own data when it had nothing yet) — the full answer
                // repaints the header above when it lands.
                val meta = fastMeta ?: base
                // THE PAGE NEVER RENAMES ITSELF.
                //
                // The origin's /meta answers with ITS OWN title — the site's
                // (English) name for a site-scraping extension, and the English
                // one for a TMDB row the app remapped onto an extension. So a
                // page opened in the user's chosen language used to flip back out
                // of it the moment the origin's meta landed, and the player's
                // artwork card followed it. The name the page was OPENED with is
                // the one the user tapped (for a TMDB row it is TMDB's localized
                // name), so that is the name it keeps; the provider's meta only
                // fills what the row did not carry. The ORIGINAL name stays on the
                // item either way, because every provider lookup searches with it
                // (see [MediaItem.searchTitle]).
                _meta.value = meta.copy(
                    title = base.title.ifBlank { meta.title },
                    originalTitle = base.originalTitle.ifBlank { _meta.value?.originalTitle.orEmpty() }.ifBlank { meta.originalTitle },
                )
                if (meta.type == MediaType.MOVIE) {
                    // A movie has no episode endpoint. Never enter the episode
                    // loader for it; otherwise the page flashes "Loading
                    // episodes" and can report Episodes (0) after a harmless
                    // provider miss.
                    _episodes.value = emptyList()
                    _episodesLoading.value = false
                    _episodesLoaded.value = true
                } else {
                    _episodesLoading.value = true
                    _tmdbSeasons.value = emptyList()
                    _tmdbTvId.value = null
                    enrichedSeasons.clear()
                    usingCinemetaSeasons = false
                    try {
                        val rawList = loadEpisodesFor(meta, gen)
                        // Paint extension episodes IMMEDIATELY before any TMDB/Cinemeta
                        // enrichment network calls so Detail never feels slow.
                        if (rawList.isNotEmpty() && gen == episodeGeneration) {
                            _episodes.value = rawList
                            _episodesLoaded.value = true
                            _episodesLoading.value = false
                        }
                        val isSiteScraperFast = manager.byId(meta.providerId)?.config?.type in setOf(
                            ProviderType.CS3, ProviderType.HIKARI, ProviderType.UNIVERSAL,
                            ProviderType.SKYSTREAM, ProviderType.ANIYOMI, ProviderType.VEGA,
                            ProviderType.SORA, ProviderType.ANYMEX, ProviderType.ZANGETSU,
                            ProviderType.FORK_VIDEO,
                        )
                        val rawSeasonsCount = rawList.map { it.season }.distinct().size
                        val alreadyAddonGrouped = rawSeasonsCount >= 2 &&
                            (meta.providerId.startsWith("nuvio|") ||
                                manager.byId(meta.providerId)?.config?.type == ProviderType.STREMIO) &&
                            !runCatching { HikariApp.instance.store.tmdbEnabled() }.getOrDefault(true)
                        // Nuvio-style season structure: fetch TMDB seasons once and
                        // regroup flat absolute-numbered extension lists (e.g. Doraemon
                        // 1..1555 all tagged season=1) into real seasons while keeping
                        // every episode's original `id` intact so Play always works.
                        // Unconditional Cinemeta -> TMDB season/episode pipeline
                        // (KizaKu/Nuvio parity): runs EVEN when the extension returns
                        // emptyList() (e.g. upcoming shows like Harry Potter 2026).
                        val list = if (alreadyAddonGrouped) rawList else runCatching {
                            val resolved = com.hikari.app.nuvio.TmdbResolver.resolve(meta)
                            if (resolved != null && resolved.mediaType == "tv") {
                                val tmdbSeasonList = com.hikari.app.data.TmdbMeta.tvSeasons(resolved.tmdbId)
                                val needCinemeta = !(isSiteScraperFast && rawList.isNotEmpty())
                                val imdbId = if (needCinemeta) {
                                    com.hikari.app.data.TmdbMeta.cachedImdbId(resolved.tmdbId)
                                        ?: com.hikari.app.data.TmdbMeta.tvImdbId(resolved.tmdbId)
                                } else null
                                val cinemetaEps = if (needCinemeta && !imdbId.isNullOrBlank()) {
                                    com.hikari.app.data.TmdbMeta.cinemetaSeriesEpisodes(imdbId)
                                } else emptyList()
                                val cinemetaSeasons = cinemetaEps.map { it.season }.distinct()
                                if (gen == episodeGeneration) {
                                    _tmdbTvId.value = resolved.tmdbId
                                    _tmdbSeasons.value = tmdbSeasonList
                                }
                                if (rawList.isEmpty()) {
                                    if (cinemetaEps.isNotEmpty()) {
                                        usingCinemetaSeasons = true
                                        _episodesFailed.value = false
                                        com.hikari.app.data.Logs.log(
                                            "Detail",
                                            "episodes fallback: Cinemeta (${cinemetaSeasons.size} seasons, ${cinemetaEps.size} eps) for \"${meta.title}\"",
                                        )
                                        cinemetaEps
                                    } else {
                                        // Cinemeta empty: pull seasons directly from TMDB (incl. Specials/upcoming)
                                        val built = ArrayList<Episode>()
                                        for (ts in tmdbSeasonList.sortedWith(compareBy({ if (it.seasonNumber <= 0) Int.MAX_VALUE else it.seasonNumber })).take(12)) {
                                            val sm = com.hikari.app.data.TmdbMeta.seasonEpisodes(resolved.tmdbId, ts.seasonNumber)
                                            sm.values.sortedBy { it.number }.forEach { tm ->
                                                built.add(
                                                    Episode(
                                                        number = tm.number,
                                                        id = "S${tm.season}E${tm.number}",
                                                        name = tm.name,
                                                        image = tm.stillUrl,
                                                        season = tm.season,
                                                        overview = tm.overview,
                                                        released = tm.airDate,
                                                        rating = tm.rating,
                                                        runtime = tm.runtimeMinutes,
                                                    ),
                                                )
                                            }
                                            enrichedSeasons.add(ts.seasonNumber)
                                        }
                                        if (built.isNotEmpty()) {
                                            _episodesFailed.value = false
                                            com.hikari.app.data.Logs.log(
                                                "Detail",
                                                "episodes fallback: TMDB (${built.map { it.season }.distinct().size} seasons, ${built.size} eps) for \"${meta.title}\"",
                                            )
                                        }
                                        built
                                    }
                                } else {
                                    val rawDistinctSeasons = rawList.map { it.season }.distinct().size
                                    val isSiteScraperOrigin = manager.byId(meta.providerId)?.config?.type in setOf(
                                        ProviderType.CS3, ProviderType.HIKARI, ProviderType.UNIVERSAL,
                                        ProviderType.SKYSTREAM, ProviderType.ANIYOMI, ProviderType.VEGA,
                                        ProviderType.SORA, ProviderType.ANYMEX, ProviderType.ZANGETSU,
                                        ProviderType.FORK_VIDEO,
                                    )
                                    val isSyntheticTmdbIds = !isSiteScraperOrigin && (
                                        meta.providerId.startsWith("nuvio|") ||
                                            rawList.all { Regex("""^S\d+E\d+$""", RegexOption.IGNORE_CASE).matches(it.id.trim()) }
                                    )
                                    // KizaKu parity: when a Nuvio/TMDB-backed provider returns a
                                    // flat list (like Doraemon's 1,555 S1Ex rows on TMDB 65733)
                                    // and Cinemeta has real multi-season TVDB/IMDb numbering
                                    // (Season 0 Specials, Season 1 (32), Season 2, ...), use
                                    // Cinemeta's real season+episode structure directly.
                                    if (isSyntheticTmdbIds && rawDistinctSeasons <= 1 && cinemetaSeasons.size >= 2) {
                                        usingCinemetaSeasons = true
                                        com.hikari.app.data.Logs.log(
                                            "Detail",
                                            "season structure: Cinemeta (${cinemetaSeasons.size} seasons, ${cinemetaEps.size} eps) for \"${meta.title}\"",
                                        )
                                        cinemetaEps
                                    } else {
                                        // Extension-backed list (CloudStream / Vega / DonghuaStream / etc.):
                                        // keep every ep.id, ep.season, and ep.number untouched unless the
                                        // list is NOT a site-scraper and the user explicitly enabled
                                        // episodeOrdering(). Never fabricate fake S1/S2/S3/S4 buckets on
                                        // flat single-list donghua/anime (e.g. Renegade Immortal 1..173).
                                        val isSiteScraper = isSiteScraperOrigin
                                        val allowFlatRegroup = !isSiteScraper &&
                                            rawDistinctSeasons <= 1 &&
                                            runCatching { HikariApp.instance.store.episodeOrdering() }.getOrDefault(false)
                                        var grouped = if (!allowFlatRegroup) {
                                            rawList
                                        } else if (cinemetaSeasons.count { it > 0 } >= 2) {
                                            com.hikari.app.data.TmdbMeta.regroupFlatEpisodesByCinemetaSeasons(rawList, cinemetaEps)
                                        } else {
                                            com.hikari.app.data.TmdbMeta.regroupFlatEpisodesByTmdbSeasons(rawList, tmdbSeasonList)
                                        }
                                        val activeSeasons = grouped.map { it.season }.distinct()
                                            .sortedWith(compareBy({ if (it <= 0) Int.MAX_VALUE else it }))
                                        if (isSiteScraper && activeSeasons.size <= 1 && gen == episodeGeneration) {
                                            _tmdbSeasons.value = emptyList()
                                        }
                                        val firstSeason = activeSeasons.firstOrNull { it > 0 } ?: activeSeasons.firstOrNull()
                                        if (firstSeason != null) {
                                            val sm = com.hikari.app.data.TmdbMeta.seasonEpisodes(resolved.tmdbId, firstSeason)
                                            if (sm.isNotEmpty()) {
                                                enrichedSeasons.add(firstSeason)
                                                grouped = grouped.map { ep ->
                                                    if (ep.season != firstSeason) return@map ep
                                                    val tm = sm[ep.number] ?: return@map ep
                                                    ep.copy(
                                                        name = ep.name?.ifBlank { null }?.takeIf { !it.matches(Regex("^Episode\\s+\\d+$", RegexOption.IGNORE_CASE)) } ?: tm.name ?: ep.name,
                                                        overview = ep.overview?.ifBlank { null } ?: tm.overview,
                                                        image = ep.image?.ifBlank { null } ?: tm.stillUrl,
                                                        released = ep.released?.ifBlank { null } ?: tm.airDate,
                                                        rating = ep.rating ?: tm.rating,
                                                        runtime = ep.runtime ?: tm.runtimeMinutes,
                                                    )
                                                }
                                            }
                                        }
                                        // Last-resort fallback: ONLY when flat regrouping is explicitly allowed
                                        // (never on site-scrapers / flat donghua / anime extensions).
                                        if (allowFlatRegroup && grouped.map { it.season }.distinct().size <= 1) {
                                            val byYear = com.hikari.app.data.TmdbMeta.groupFlatEpisodesByAirYear(grouped)
                                            if (byYear.map { it.season }.distinct().size >= 2) {
                                                com.hikari.app.data.Logs.log(
                                                    "Detail",
                                                    "season structure: air-year fallback (${byYear.map { it.season }.distinct().size} seasons) for \"${meta.title}\"",
                                                )
                                                byYear
                                            } else grouped
                                        } else grouped
                                    }
                                }
                            } else rawList
                        }.getOrDefault(rawList)
                        if (gen == episodeGeneration) {
                            _episodes.value = list
                            val cur = _meta.value
                            if (cur != null) {
                                if (list.size >= 2) com.hikari.app.data.SeriesEvidence.note(cur.uniqueId)
                                val fixed = if (list.isEmpty() && com.hikari.app.data.SingleVideoEvidence.isSingle(cur.uniqueId)) MediaType.MOVIE else screenTypeFor(cur, list.size)
                                if (fixed != cur.type) _meta.value = cur.copy(type = fixed)
                                else if (list.size >= 2 && cur.type != MediaType.SERIES) {
                                    _meta.value = cur.copy(type = MediaType.SERIES)
                                }
                            }
                        }
                    } finally {
                        if (gen == episodeGeneration) {
                            _episodesLoading.value = false
                            _episodesLoaded.value = true
                        }
                    }
                }
                // The movie probe: a site-scraper title whose episode list
                // came back EMPTY is not necessarily a broken series — a
                // single-video page (a film, a JAV release) wears an episode
                // UI it should never have had, and its list lookup fails
                // instead of answering one row. One bounded movie-style
                // server lookup decides it (cache-shared with the prefetch
                // below, so an answered title costs nothing extra): servers
                // mean "plays as a movie" — the type is corrected, which
                // hides the Episodes (0) error, drops the Series chip and
                // the "Ep 1" pills, and makes Play work on the first tap.
                // A SERIES claim is only overturned by the title's OWN
                // provider (a foreign mirror's embeds must never retype
                // it); UNKNOWN claimed nothing, so any servers settle it.
                // No servers: a genuinely broken series, which keeps the
                // retry UI it already had.
                if (gen == episodeGeneration) {
                    runMovieProbeIfSingle(gen)
                }
            }
            val item = _meta.value ?: base
            // The Vega picker rows (packs / quality rows) arrive on their own —
            // the page never waits for them, and pack 0 is already showing.
            viewModelScope.launch { loadVegaPacks(item) }
            startPrefetch(item)
        }
        activeLoadJob = loadJob
        loadJob?.invokeOnCompletion { com.hikari.app.work.BackgroundWork.end(work) }
    }

    private suspend fun runMovieProbeIfSingle(gen: Int) {
        if (liveSearchJob?.isActive == true) return
        val settled = _meta.value
        if (settled == null ||
            settled.type == MediaType.MOVIE ||
            !_episodes.value.isNullOrEmpty() ||
            !_episodesFailed.value ||
            !isSiteScraperProviderId(settled.providerId)
        ) return
        val probe = runCatching {
            withTimeoutOrNull(MOVIE_PROBE_MS) {
                resolveStreams(settled.copy(type = MediaType.MOVIE), null, originOnly = true)
            }?.servers
        }.getOrNull().orEmpty()
        if (probe.isNotEmpty() &&
            (settled.type == MediaType.UNKNOWN ||
                probe.any { it.providerId == settled.providerId }) &&
            gen == episodeGeneration
        ) {
            _meta.value = settled.copy(type = MediaType.MOVIE)
            _episodesFailed.value = false
            com.hikari.app.data.Logs.log(
                "Episodes",
                "\"${settled.title}\" plays movie-style " +
                    "(${probe.size} server(s)) — corrected to movie",
            )
        }
    }

    private suspend fun loadEpisodesFor(item: MediaItem, gen: Int, forceRefresh: Boolean = false): List<Episode> {
        // A movie (or an item whose type is still unknown) has no episode list
        // to retry — one ask, and its answer stands.
        // Series get ONE bounded second chance, and only when the first ask
        // looks transient: it threw, or it came back empty fast (a cold-cache
        // race, not an exhausted sweep). A first ask that ran the full sweep
        // and still found nothing settles immediately with the retry button —
        // re-running an exhausted 50s sweep is exactly "stuck on searching".
        val tries = 2
        var got: List<Episode> = emptyList()
        for (attempt in 1..tries) {
            val at = System.currentTimeMillis()
            var threw = false
            got = try {
                repo.episodesFor(item, forceRefresh = forceRefresh) { partial ->
                    if (partial.isNotEmpty() && gen == episodeGeneration) {
                        _episodes.value = partial
                    }
                }.orEmpty()
            } catch (c: kotlinx.coroutines.CancellationException) {
                throw c
            } catch (t: Throwable) {
                threw = true
                com.hikari.app.data.Logs.log(
                    "Episodes",
                    "\"${item.title}\" episode list threw on attempt $attempt " +
                        "(${t.javaClass.simpleName}: ${t.message})",
                )
                emptyList()
            }
            if (gen != episodeGeneration) return got
            if (got.isNotEmpty()) {
                if (attempt > 1) {
                    com.hikari.app.data.Logs.log(
                        "Episodes",
                        "\"${item.title}\": ${got.size} episode(s) on attempt $attempt — " +
                            "the first ${attempt - 1} attempt(s) came back empty",
                    )
                }
                _episodesFailed.value = false
                return got
            }
            val elapsed = System.currentTimeMillis() - at
            com.hikari.app.data.Logs.log(
                "Episodes",
                "\"${item.title}\": no episode list on attempt $attempt of $tries " +
                    "(${elapsed}ms, type ${item.type})",
            )
            if (gen != episodeGeneration) return got
            // Second chance only for a transient throw or a very fast empty
            // hiccup (<4s). A slow empty sweep (e.g. 10s+) genuinely exhausted
            // its providers — settle now instead of stacking another full wait.
            if (attempt < tries && (threw || elapsed < 4_000L)) delay(EPISODE_LOAD_PAUSE_MS * attempt)
            else break
        }
        // Empty after every attempt: the extension could not answer. The page
        // says so (and offers a retry) instead of implying the series has none.
        if (gen == episodeGeneration) _episodesFailed.value = true
        return got
    }

    /** Re-runs the episode lookup for the page on screen — the page's own
     *  "couldn't load the episode list" tap. */
    fun retryEpisodes() {
        reloadEpisodes()
    }

    /** The episode lookup, restarted — used by [retryEpisodes] and by a Vega
     *  pack switch (which is a different list, not a filter over the old one). */
    private fun reloadEpisodes() {
            // Movies never load episodes: answer instantly so movies never spin on Loading episodes.
            if (_meta.value?.type == MediaType.MOVIE) { _episodesLoading.value = false; _episodesLoaded.value = true; _episodesFailed.value = false; return }
        val item = _meta.value ?: return
        episodeRetryJob?.cancel()
        episodeRetryJob = viewModelScope.launch {
            // A fresh lookup is NOT a settled empty page: clear the finished
            // flags first, or the UI keeps rendering the old final text
            // ("No episode list available" needs loaded && !loading) mid-load.
            _episodesLoading.value = true
            _episodesLoaded.value = false
            _episodesFailed.value = false
            val gen = newEpisodeGeneration()
            try {
                val list = loadEpisodesFor(item, gen, forceRefresh = true)
                if (gen == episodeGeneration) {
                    _episodes.value = list
                    // Same type correction as the initial load above: a retry
                    // (or a Vega pack switch) that lands two or more episodes
                    // on an UNKNOWN-typed item proves it is a series — and a
                    // single-episode site-scraper "series" proves it is a film
                    // (see [screenTypeFor]; Nuvio/Stremio/TMDB exempt).
                    val cur = _meta.value
                    if (cur != null) {
                        val fixed = if (list.isEmpty() && com.hikari.app.data.SingleVideoEvidence.isSingle(cur.uniqueId)) MediaType.MOVIE else screenTypeFor(cur, list.size)
                        if (fixed != cur.type) _meta.value = cur.copy(type = fixed)
                        else if (list.size >= 2 && cur.type != MediaType.SERIES) {
                            _meta.value = cur.copy(type = MediaType.SERIES)
                        }
                    }
                    if (gen == episodeGeneration) runMovieProbeIfSingle(gen)
                }
            } finally {
                if (gen == episodeGeneration) {
                    _episodesLoading.value = false
                    _episodesLoaded.value = true
                }
            }
        }
    }

    private suspend fun loadVegaPacks(item: MediaItem) {
        if (!item.providerId.startsWith("vega|")) return
        _vegaPacks.value = runCatching { repo.vegaPacksFor(item) }.getOrDefault(emptyList())
        _vegaMovieOptions.value = runCatching { repo.vegaMovieOptions(item) }.getOrDefault(emptyList())
        // Summaries land with the pack answers (same background call, no new
        // engine); the picker upgrades generic rows when they arrive.
        _vegaPackSummaries.value = runCatching { repo.vegaPackSummaries(item) }.getOrDefault(emptyMap())
    }

    /** Picks a Vega series pack and loads ITS episodes (see [reloadEpisodes]). */
    fun setVegaPack(index: Int) {
        val item = _meta.value ?: return
        if (!item.providerId.startsWith("vega|")) return
        if (index == _vegaPackIndex.value) return
        _vegaPackIndex.value = index
        (manager.byId(item.providerId) as? com.hikari.app.providers.vega.VegaProvider)
            ?.setSelectedPack(item.id, index)
        reloadEpisodes()
    }

    /** Picks a Vega movie's quality row — Play resolves through its link. */
    fun setVegaMovie(index: Int) {
        val item = _meta.value ?: return
        if (!item.providerId.startsWith("vega|")) return
        val options = _vegaMovieOptions.value
        if (options.isEmpty()) return
        val at = index.coerceIn(0, options.lastIndex)
        _vegaMovieIndex.value = at
        (manager.byId(item.providerId) as? com.hikari.app.providers.vega.VegaProvider)
            ?.setSelectedLink(item.id, options[at].link)
    }

    private val _tmdbSectionsOk = MutableStateFlow(true)
    val tmdbSectionsOk: StateFlow<Boolean> = _tmdbSectionsOk.asStateFlow()

    /** TMDB detail shelves (extras/cast/trailers, Related/Similar, logo) for
     *  [item]: off for extension-own rows, otherwise per the Movies & series /
     *  Anime TMDB toggles. MDBList ratings have their own toggle and stay. */
    private suspend fun tmdbSectionsAllowed(item: MediaItem): Boolean {
        val store = HikariApp.instance.store
        if (item.providerId in runCatching { store.nativeProviders() }.getOrDefault(emptySet())) return false
        // NuvioMobile parity: obey the master Enable TMDB enrichment switch +
        // individual Modules switches (credits/trailers/production/artwork/etc.)
        // instead of letting the duplicate text toggle silently kill all shelves.
        return runCatching { store.tmdbEnabled() }.getOrDefault(true)
    }

    private suspend fun loadShelves(item: MediaItem, shelvesGen: Int, fastPass: Boolean = false) {
        withContext(Dispatchers.IO) {
            val tmdbOk = tmdbSectionsAllowed(item)
            if (shelvesGen == shelvesGeneration) _tmdbSectionsOk.value = tmdbOk
            // External-metadata switch for this title's engine family: off
            // means the addon legs stay untouched (origin site metadata only).
            // Unmanaged rows (TMDB Browse / Discovery / Tracker) have null
            // engineFamily and must still consult enabled metadata addons.
            val engineFamily = manager.byId(item.providerId)?.config?.type
            val externalOn = engineFamily == null || runCatching {
                com.hikari.app.data.MetaSources.familyEnabled(engineFamily)
            }.getOrDefault(true)
            // Include the item's own addon too (NuvioMobile parity): opening a
            // title from AIOMetadata/Cinemeta must still fetch full /meta from it.
            val metaAddons = manager.providers.value
                .filterIsInstance<com.hikari.app.providers.StremioAddon>()
                .filter { it.config.enabled }
            // Extras first: they are ONE TMDB call (credits+videos+certifications)
            // and carry the details block, so the page fills in fastest this way.
            // The addon legs answer in parallel: Aio's meta doc carries
            // cast/trailers inline, so shelves fill even with TMDB off; studios
            // rarely ride the Stremio doc, so TMDB backfills the Production row.
            // Universal shelves: every enabled metadata leg contributes. The
            // trusted docs are fetched once and shared: doc-known TMDB/IMDb
            // ids let the TMDB legs resolve deterministically (no fuzzy
            // gamble on a wrong origin-side id), and the addon rows below
            // merge across ALL docs — any single source going dark can no
            // longer blank a row. A newly installed metadata addon feeds
            // every row with no per-row wiring.
            // Progressive superfast loading: run metadata addons AND TMDB
            // extras concurrently at t=0ms — never stall Cast/Trailers/Details
            // waiting on a slow addon timeout!
            val docsDeferred = if (externalOn && !fastPass) {
                async {
                    runCatching {
                        withTimeoutOrNull(5_000L) {
                            com.hikari.app.data.HikariMetaHub.fetchDocs(item, metaAddons)
                        }
                    }.getOrDefault(null) ?: emptyList()
                }
            } else null
            val resolvedDeferred = if (tmdbOk) {
                async {
                    runCatching {
                        com.hikari.app.nuvio.TmdbResolver.resolve(item)
                    }.getOrNull()
                }
            } else null
            val recSrc = runCatching { HikariApp.instance.store.cs3RecommendationsSource() }
                .getOrDefault("plugin")
            val provider = manager.byId(item.providerId)
            val skipTmdbShelves = fastPass && recSrc == "plugin" && provider != null
            val exD = async {
                val r = resolvedDeferred?.await()
                if (tmdbOk) runCatching { TmdbMeta.extras(item, r) }.getOrNull() else null
            }
            val relD = if (skipTmdbShelves) null else async {
                val r = resolvedDeferred?.await()
                if (tmdbOk) runCatching { TmdbMeta.related(item, 18, r) }.getOrDefault(emptyList()) else emptyList()
            }
            val simTmdbD = if (skipTmdbShelves) null else async {
                val r = resolvedDeferred?.await()
                if (tmdbOk) runCatching { TmdbMeta.similar(item, 18, r) }.getOrDefault(emptyList()) else emptyList()
            }
            val wantPlugin = provider != null && (recSrc == "plugin" || recSrc == "both") && !fastPass
            val cs3D = async {
                val p = provider
                if (!wantPlugin || p == null) emptyList()
                else try {
                    withTimeoutOrNull(15_000L) { providerRecommendations(p, item) }.orEmpty()
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (e: Throwable) {
                    emptyList()
                }
            }
            // Publish TMDB extras IMMEDIATELY as soon as they land (no waiting for addons!)
            val initialResolved = resolvedDeferred?.await()
            var ex = exD.await()
            if (ex != null && shelvesGen == shelvesGeneration) {
                _extras.value = ex
            }
            val docs = docsDeferred?.await().orEmpty()
            val resolved = if (tmdbOk) {
                if (docs.isNotEmpty()) {
                    runCatching { com.hikari.app.data.MetaSources.resolveForShelves(item, docs) }.getOrNull()
                        ?: initialResolved
                } else initialResolved
            } else null
            // If metadata addons resolved a more accurate TMDB/IMDb id than the
            // initial title search (e.g. short titles like "King"), re-fetch
            // TMDB extras with that deterministic id so Cast/Production/Trailer
            // always populate consistently.
            if (tmdbOk && resolved != null && (ex == null || resolved != initialResolved)) {
                val refreshed = runCatching { TmdbMeta.extras(item, resolved) }.getOrNull()
                if (refreshed != null) {
                    ex = refreshed
                    if (shelvesGen == shelvesGeneration) _extras.value = refreshed
                }
            }
            val addonEx = if (externalOn && !fastPass && docs.isNotEmpty()) {
                runCatching {
                    com.hikari.app.data.MetaSources.addonExtrasDocs(item, docs)
                }.getOrDefault(null)
            } else null
            if (shelvesGen == shelvesGeneration) _addonLogo.value =
                if (externalOn && !fastPass && docs.isNotEmpty()) {
                    runCatching {
                        com.hikari.app.data.MetaSources.addonLogoDocs(docs)
                    }.getOrDefault(null)
                } else null
            var merged = mergeShelfExtras(addonEx, ex, item)
            // KizaKu-parity keyless completion: ONLY fills empty shelves when
            // enabled addons (+ TMDB if ON) left Trailers or TV Network/Studio
            // completely blank — never overrides any addon or TMDB value.
            if (!fastPass && externalOn) {
                val hintImdb = merged?.details?.imdbId ?: ex?.details?.imdbId
                val hintTmdb = resolved?.tmdbId ?: initialResolved?.tmdbId
                val needTrailers = merged?.trailers.isNullOrEmpty()
                val needCompanies = merged?.companies.isNullOrEmpty() && item.type != MediaType.MOVIE
                if (needTrailers || needCompanies) {
                    val extraTrailersD = if (needTrailers) async {
                        runCatching { com.hikari.app.data.HikariMetaHub.fallbackTrailers(item, hintImdb, hintTmdb) }.getOrDefault(emptyList())
                    } else null
                    val extraCompaniesD = if (needCompanies) async {
                        runCatching { com.hikari.app.data.HikariMetaHub.fallbackCompanies(item, hintImdb) }.getOrDefault(emptyList())
                    } else null
                    val fTrailers = extraTrailersD?.await().orEmpty()
                    val fCompanies = extraCompaniesD?.await().orEmpty()
                    if (fTrailers.isNotEmpty() || fCompanies.isNotEmpty()) {
                        val baseEx = merged ?: TitleExtras()
                        merged = baseEx.copy(
                            trailers = baseEx.trailers.ifEmpty { fTrailers },
                            companies = baseEx.companies.ifEmpty { fCompanies },
                        )
                    }
                }
            }
            if (shelvesGen != shelvesGeneration) return@withContext
            if (merged != null) _extras.value = merged
            // Ratings need the extras' ids, so they start here — but run
            // alongside the shelf awaits instead of ahead of them.
            val ratingsD = async {
                runCatching {
                    Ratings.load(
                        item,
                        merged?.details?.imdbId ?: ex?.details?.imdbId,
                        merged?.details?.rating ?: ex?.details?.rating,
                        merged?.details?.voteCount ?: ex?.details?.voteCount,
                        // A source that had nothing to say just now is re-asked in
                        // the background; when it finally answers, the strip grows
                        // instead of staying frozen on the first attempt's misses.
                        onUpdate = { if (shelvesGen == shelvesGeneration) _ratings.value = it },
                    )
                }.getOrDefault(emptyList())
            }
            if (skipTmdbShelves) {
                ratingsD.await().let { if (shelvesGen == shelvesGeneration) _ratings.value = it }
                cs3D.cancel()
                return@withContext
            }
            val pluginRecs = cs3D.await()
            if (recSrc == "plugin" && pluginRecs.isNotEmpty()) {
                relD?.cancel()
                simTmdbD?.cancel()
                ratingsD.await().let { if (shelvesGen == shelvesGeneration) _ratings.value = it }
                _related.value = pluginRecs
                _relatedFromPlugin.value = true
                _similar.value = emptyList()
                _recommended.value = emptyList()
                if (!fastPass && shelvesGen == shelvesGeneration) _shelvesSettled.value = true
                return@withContext
            }
            _relatedFromPlugin.value = false
            val rel = relD?.await().orEmpty()
            if (shelvesGen == shelvesGeneration) _related.value = rel
            var sim = simTmdbD?.await().orEmpty()
            // Addon recommendations (Aio serves these inside its meta doc,
            // merged across every trusted doc now): fill the Similar row
            // when TMDB is off or answered nothing.
            if (sim.isEmpty() && externalOn && !fastPass) {
                sim = runCatching {
                    com.hikari.app.data.MetaSources.addonSimilarDocs(item, docs)
                }.getOrDefault(emptyList())
            }
            if (sim.isEmpty() && externalOn && !fastPass) {
                val hintImdb = merged?.details?.imdbId ?: ex?.details?.imdbId
                if (!hintImdb.isNullOrBlank()) {
                    sim = runCatching {
                        com.hikari.app.data.HikariMetaHub.fallbackSimilar(
                            item,
                            hintImdb,
                            metaAddons.firstOrNull()?.config?.id ?: item.providerId,
                        )
                    }.getOrDefault(emptyList())
                }
            }
            if (shelvesGen == shelvesGeneration) _similar.value = sim
            ratingsD.await().let { if (shelvesGen == shelvesGeneration) _ratings.value = it }
            if (!fastPass) {
                com.hikari.app.data.Logs.log(
                    "Meta",
                    "shelves \"${item.title.take(50)}\" tmdbOk=$tmdbOk docs=${docs.size} " +
                        "resolved=${resolved?.tmdbId ?: "-"} ex=${ex != null} rel=${rel.size} sim=${sim.size}",
                )
            }
            if (recSrc == "both") {
                // Plugin titles the TMDB lists already cover add nothing.
                val seen = rel.mapTo(HashSet()) { it.uniqueId }
                _recommended.value = pluginRecs.filter { seen.add(it.uniqueId) }
            } else if (shelvesGen == shelvesGeneration) {
                _recommended.value = emptyList()
            }
            // The upgrade (non-fast) pass is the final shelves word for this
            // page: sections render from here on without skeletons. The fast
            // pass deliberately does NOT settle — it paints partial rows while
            // the full answer is still coming.
            if (!fastPass && shelvesGen == shelvesGeneration) {
                // Remember this page for the next open (see the seed in
                // load()): same type-agnostic key, same fingerprint inputs.
                runCatching {
                    val snapFamily = manager.byId(item.providerId)?.config?.type
                    val snapAddonsKey = manager.providers.value
                        .filterIsInstance<com.hikari.app.providers.StremioAddon>()
                        .joinToString("|") { it.config.id + ":" + it.config.enabled }
                    val snapFp = com.hikari.app.data.MetaSources.fingerprint(item, snapFamily, snapAddonsKey)
                    com.hikari.app.data.DetailSnapshotCache.put(
                        "${item.providerId}|${item.id}",
                        com.hikari.app.data.DetailSnapshotCache.Snapshot(
                            meta = item,
                            extras = _extras.value,
                            related = _related.value,
                            similar = _similar.value,
                            recommended = _recommended.value,
                            addonLogo = _addonLogo.value,
                            fingerprint = snapFp,
                            atMs = System.currentTimeMillis(),
                        ),
                    )
                }
                _shelvesSettled.value = true
            }
        }
    }

    private suspend fun resolveStreams(
        item: MediaItem,
        ep: Episode?,
        onProgress: (suspend (List<StreamSource>) -> Unit)? = null,
        /** Ignore the prefetch cache and run the providers again. Set by the
         *  player when every server it was given turned out to be dead. */
        force: Boolean = false,
        onOriginSettled: (() -> Unit)? = null,
        /** True for the detail screen's prefetch: the title's own provider
         *  only. Opening a poster must not start a 100-provider search. */
        originOnly: Boolean = false,
    ): StreamLookup {
        val key = cacheKey(item, ep, originOnly)
        val cached = StreamCache.get(key)
        if (cached != null) {
            val fresh = System.currentTimeMillis() - cached.at < STREAM_CACHE_TTL_MS
            if (!force && fresh && cached.list.isNotEmpty()) {
                // Expired signed links are not servers: an entry whose
                // computable-expiry links have all lapsed falls through to
                // a real extraction. (Opaque path-token links with no
                // computable expiry are handled at playback — a 404 there
                // re-extracts instead of replaying.)
                val scoped = repo.filterToScope(item, cached.list)
                    .filterNot { com.hikari.app.data.ContentRepository.signedExpired(it) }
                if (scoped.isEmpty()) {
                    com.hikari.app.data.Logs.log(
                        "Search",
                        "cache hit \"${item.title}\" (fresh) → ${cached.list.size} servers, " +
                            "none usable (out of scope or expired signed links) — re-extracting",
                    )
                } else {
                    com.hikari.app.data.Logs.log(
                        "Search",
                        "cache hit \"${item.title}\" (fresh) → ${scoped.size} servers",
                    )
                    _liveStreams.value = scoped
                    return StreamLookup(scoped, complete = true)
                }
            }
            com.hikari.app.data.Logs.log(
                "Search",
                "cache " + (if (force) "forced" else if (cached.list.isEmpty()) "empty" else "stale") +
                    " \"${item.title}\" — re-extracting",
            )
            if (!force && cached.list.isNotEmpty()) {
                // Interim paint while the fresh pass runs: live links only.
                // Expired signed ones 404 on tap, so they stay out even here.
                val live = cached.list.filterNot { com.hikari.app.data.ContentRepository.signedExpired(it) }
                if (live.isNotEmpty()) onProgress?.invoke(live)
            }
        }
        if (!force) {
            val recent = repo.recentlyFoundStreams(item, ep)
            if (recent.isNotEmpty()) {
                com.hikari.app.data.Logs.log(
                    "Search",
                    "recent \"${item.title}\" → ${recent.size} server(s) that worked before, " +
                        "starting on them while the fresh pass runs",
                )
                _liveStreams.value = recent
                onProgress?.invoke(recent)
            }
        }
        val feed: (suspend (List<StreamSource>) -> Unit) = { partial ->
            _liveStreams.value = partial
            onProgress?.invoke(partial)
            liveSink?.invoke(partial)
            com.hikari.app.cs3.PlayableResolver.warmLinks(partial) { resolved ->
                if (resolved.isEmpty()) return@warmLinks
                val have = _liveStreams.value
                val known = have.mapTo(HashSet()) { it.infoHash ?: it.url }
                val add = resolved.filterNot { (it.infoHash ?: it.url) in known }
                if (add.isEmpty()) return@warmLinks
                val grown = have + add
                _liveStreams.value = grown
                onProgress?.invoke(grown)
                liveSink?.invoke(grown)
            }
        }
        if (!force) {
            val joined = _liveStreams.value.takeIf { it.isNotEmpty() }
                ?: repo.recentlyFoundStreams(item, ep)
            if (ContentRepository.sweepBusyFor(item, ep)) {
                if (repo.attachToRunningSweep(item, ep, feed)) {
                    com.hikari.app.data.Logs.log(
                        "Search",
                        "join \"${item.title}\" — its background sweep is still working " +
                            "(${joined.size} server(s) so far, more on the way)",
                    )
                    return StreamLookup(joined, complete = false)
                }
            }
        }
        suspend fun awaitShared(pending: CompletableDeferred<StreamLookup>): StreamLookup {
            val seed = _liveStreams.value
            if (seed.isNotEmpty()) onProgress?.invoke(seed)
            val result = withTimeoutOrNull(JOIN_WAIT_MS) {
                kotlinx.coroutines.coroutineScope {
                    val forward = if (onProgress != null) {
                        launch {
                            _liveStreams.collect { partial ->
                                if (partial.isNotEmpty()) onProgress(partial)
                            }
                        }
                    } else null
                    try {
                        pending.await()
                    } finally {
                        forward?.cancel()
                    }
                }
            }
            return result
                ?: StreamLookup(
                    _liveStreams.value.takeIf { it.isNotEmpty() } ?: emptyList(),
                    complete = false,
                )
        }

        StreamCache.joined(key)?.let { pending ->
            return awaitShared(pending)
        }
        val deferred = CompletableDeferred<StreamLookup>()
        if (!StreamCache.claim(key, deferred)) {
            val pending = StreamCache.joined(key)
                ?: return StreamLookup(emptyList(), complete = false)
            return awaitShared(pending)
        }
        try {
            val lookup = withContext(Dispatchers.IO) {
                repo.streamsForOutcome(item, ep, feed, onOriginSettled, originOnly)
            }
            val result = lookup.servers
            if (result.isEmpty() && !lookup.complete) {
                val partial = (if (!force) cached?.list?.takeIf { it.isNotEmpty() }?.let { repo.filterToScope(item, it) }?.takeIf { it.isNotEmpty() } else null)
                    ?: _liveStreams.value.takeIf { it.isNotEmpty() }
                    ?: emptyList()
                val early = StreamLookup(partial, complete = false)
                deferred.complete(early)
                return early
            }
            if (result.isEmpty()) {
                val fallback = (if (!force) cached?.list?.takeIf { it.isNotEmpty() }?.let { repo.filterToScope(item, it) }?.takeIf { it.isNotEmpty() } else null)
                    ?: _liveStreams.value.takeIf { it.isNotEmpty() }
                if (fallback != null) {
                    recordOutcome(fallback, item)
                    val answered = StreamLookup(fallback, complete = true)
                    deferred.complete(answered)
                    return answered
                }
            }
            StreamCache.put(key, result)
            if (result.isNotEmpty()) _liveStreams.value = result
            recordOutcome(result, item)
            val done = StreamLookup(result, complete = true)
            deferred.complete(done)
            return done
        } catch (e: Throwable) {
            val partial = _liveStreams.value
            deferred.complete(StreamLookup(partial, complete = false))
            throw e
        } finally {
            StreamCache.release(key, deferred)
        }
    }

    /** While the user is still reading the detail page, resolve sources for the
     *  movie or the first episode so the player starts immediately on tap. */
    private suspend fun prefetchFirstStreams(base: MediaItem) {
        val target = if (_episodes.value.isNullOrEmpty()) {
            base to null
        } else {
            val first = _episodes.value!!.sortedWith(compareBy({ it.season }, { it.number })).firstOrNull()
            if (first == null) return
            base to first
        }
        val (item, ep) = target
        prefetchTarget = target
        val key = cacheKey(item, ep, true)
        val cached = StreamCache.get(key)
        // Reuse a NON-EMPTY, still-fresh cache; anything else (empty result from
        // a minute ago, or a stale list whose signed links have since expired)
        // falls through to a real extraction so the tap that follows has live
        // links ready.
        if (cached != null && cached.list.isNotEmpty() &&
            System.currentTimeMillis() - cached.at < STREAM_CACHE_TTL_MS &&
            cached.list.any { !com.hikari.app.data.ContentRepository.signedExpired(it) }) {
            recordOutcome(cached.list, item)
            _streamsReady.value = true
            return
        }
        // The prefetch warms the title's OWN provider only (see originOnly):
        // opening a poster must not start a 100-provider cross search.
        resolveStreams(item, ep, originOnly = true, onProgress = { partial ->
            if (partial.isNotEmpty()) _streamsReady.value = true
        })
        _streamsReady.value = true
    }

    /** Warms one NON-first episode's servers (the continue episode — the page
     *  prefetch above only warms the first), so its Resume tap is a cache hit.
     *  Same sharing as every other lookup (see [resolveStreams]). */
    fun prefetchEpisode(base: MediaItem, ep: Episode) {
        // Never run background origin prefetches for site-scraper/WebView providers:
        // their single-slot extraction collides with the user's actual Play tap and
        // can hand the previous episode's sniffed stream (e.g. Ep 172) to Ep 164.
        if (isSiteScraperProviderId(base.providerId)) return
        prefetchJob?.cancel()
        prefetchJob = viewModelScope.launch {
            prefetchTarget = base to ep
            val key = cacheKey(base, ep, true)
            val cached = StreamCache.get(key)
            if (cached != null && cached.list.isNotEmpty() &&
                System.currentTimeMillis() - cached.at < STREAM_CACHE_TTL_MS &&
                cached.list.any { !com.hikari.app.data.ContentRepository.signedExpired(it) }
            ) {
                return@launch
            }
            resolveStreams(base, ep, originOnly = true, onProgress = { partial ->
                if (partial.isNotEmpty()) _streamsReady.value = true
            })
        }
    }

    private fun cacheKey(item: MediaItem, ep: Episode?, originOnly: Boolean = false): String =
        item.providerId + "|" + item.id + "|" + (ep?.id ?: "") + "|S${ep?.season ?: 0}E${ep?.number ?: 0}" + if (originOnly) "|o" else "|a"

    fun backgroundSweepBusy(episode: Episode?): Boolean {
        val m = _meta.value ?: return false
        return ContentRepository.sweepBusyFor(m, episode)
    }

    /** [getStreamsLookup]'s servers, for callers that only want the list. */
    suspend fun getStreams(
        episode: Episode?,
        onProgress: (suspend (List<StreamSource>) -> Unit)? = null,
        /** Re-run the providers even if a cached list exists — used when the
         *  player reports that every server it was given is dead. */
        force: Boolean = false,
    ): List<StreamSource> = getStreamsLookup(episode, onProgress, force).servers

    suspend fun getStreamsLookup(
        episode: Episode?,
        onProgress: (suspend (List<StreamSource>) -> Unit)? = null,
        force: Boolean = false,
        /** Passed through to [resolveStreams]: fires when the title's own
         *  provider has answered, which is what releases the player's hold. */
        onOriginSettled: (() -> Unit)? = null,
    ): StreamLookup {
        // No metadata yet means we could not search at all: not a verdict.
        val m = _meta.value ?: return StreamLookup(emptyList(), complete = false)
        // The provider scan can run for a minute; keep it alive across a
        // background trip (see [com.hikari.app.work.BackgroundWork]).
        val work = com.hikari.app.work.BackgroundWork.begin(
            "Finding servers for \"${m.title.take(60)}\""
        )
        try {
            return resolveStreams(m, episode, onProgress, force, onOriginSettled)
        } finally {
            com.hikari.app.work.BackgroundWork.end(work)
        }
    }

    /** New play session (a fresh tap of Play / a new episode): clear the live
     *  feed so stale servers from a previous lookup never leak into the next. */
    fun resetLiveStreams() {
        _liveStreams.value = emptyList()
    }
}

/** One diagnostic line per extension for the sources sheet's empty state:
 *  what each searched addon actually reported ("✓ 3 sources", "✗ timeout",
 *  "✗ cut off after 110s", …). Null when the addon has no recorded outcome. */
private fun providerOutcomeLine(p: ContentProvider): String? {
    val name = p.config.name
    val msg = when (p.config.type) {
        ProviderType.NUVIO -> com.hikari.app.nuvio.NuvioScraper.lastOutcome[p.config.id]
            ?: com.hikari.app.nuvio.NuvioScraper.streamErrors[p.config.id]
        ProviderType.STREMIO -> com.hikari.app.providers.StremioAddon.streamErrors[p.config.id]
        ProviderType.CS3 -> com.hikari.app.cs3.Cs3MainApiProvider.streamErrors[p.config.id]
        ProviderType.HIKARI -> com.hikari.app.providers.HikariProviderAdapter.streamErrors[p.config.id]
        ProviderType.UNIVERSAL -> com.hikari.app.providers.UniversalScraper.streamErrors[p.config.id]
        ProviderType.SKYSTREAM ->
            com.hikari.app.skystream.SkyStreamProvider.lastOutcome[p.config.id]
                ?: com.hikari.app.skystream.SkyStreamProvider.streamErrors[p.config.id]
        ProviderType.ANIYOMI ->
            com.hikari.app.aniyomi.AniyomiProvider.lastOutcome[p.config.id]
                ?: com.hikari.app.aniyomi.AniyomiProvider.streamErrors[p.config.id]
        ProviderType.VEGA ->
            com.hikari.app.providers.vega.VegaProvider.streamErrors[p.config.id]
        ProviderType.ZANGETSU ->
            com.hikari.app.zangetsu.ZangetsuProvider.streamErrors[p.config.id]
        ProviderType.SORA ->
            com.hikari.app.sora.SoraProvider.streamErrors[p.config.id]
        ProviderType.JELLYFIN ->
            com.hikari.app.providers.servers.JellyfinProvider.streamErrors[p.config.id]
        ProviderType.PLEX ->
            com.hikari.app.providers.servers.PlexProvider.streamErrors[p.config.id]
        ProviderType.SEANIME ->
            com.hikari.app.providers.seanime.SeanimeProvider.streamErrors[p.config.id]
        ProviderType.ANYMEX ->
            com.hikari.app.anymex.AnymexProvider.streamErrors[p.config.id]
        ProviderType.ANYMEX_MANGA ->
            com.hikari.app.anymex.AnymexMangaProvider.lastOutcome[p.config.id]
        else -> null
    }
    return msg?.takeIf { !com.hikari.app.net.CloudflareVerifier.isVerificationMessage(it) }
        ?.let { "$name: $it" }
}

private fun nuvioReportLines(providers: List<ContentProvider>): List<String> {
    val nuvio = providers.filter { it.config.type == ProviderType.NUVIO && it.config.enabled }
    if (nuvio.isEmpty()) return emptyList()
    val answered = nuvio.count { com.hikari.app.nuvio.NuvioScraper.lastOutcome.containsKey(it.config.id) }
    val withServers = nuvio.count {
        com.hikari.app.nuvio.NuvioScraper.lastOutcome[it.config.id]?.startsWith("✓") == true
    }
    return listOf(
        "Nuvio engines: $answered of ${nuvio.size} answered, $withServers found servers"
    ) + nuvio.map { p ->
        val outcome = com.hikari.app.nuvio.NuvioScraper.lastOutcome[p.config.id]
            ?: com.hikari.app.nuvio.NuvioScraper.streamErrors[p.config.id]
            ?: "never ran — no engine slot before the search ended"
        p.config.name + ": " + outcome
    }
}


/** How long a lookup will join an extraction someone else already owns before
 *  giving up on it (see [resolveStreams]). A shared extraction that was
 *  cancelled without completing its deferred used to hang every later lookup of
 *  the same title here, forever. */
private const val JOIN_WAIT_MS = 90_000L

private const val STREAMS_FINAL_CAP_MS = 80_000L

private const val STREAMS_FINAL_RETRIES = 8

/** Breather between those retries, so a pass that keeps dying does not spin. */
private const val SEARCH_RETRY_PAUSE_MS = 1_500L

private const val SWEEP_WATCH_CAP_MS = 5 * 60 * 1000L

private const val STREAMS_QUIET_MS = 12_000L


private const val STREAM_CACHE_TTL_MS = 300_000L

/** How long a Play tap made while episodes are still loading waits for the
 *  episode list before falling back to a movie-style search. The player is
 *  already open on its title card for the whole wait, so the tap still feels
 *  instant — this only decides which episode the source search runs for. */
private const val EPISODE_WAIT_MS = 25_000L

private const val EPISODE_LOAD_TRIES = 3

/** Pause between those attempts. Long enough for a cold runtime to come up,
 *  short enough that a genuinely empty series does not sit on a spinner. */
private const val EPISODE_LOAD_PAUSE_MS = 1_500L

private const val MOVIE_PROBE_MS = 30_000L

private object AutoResumeGuard {
    /** Long enough to cover a burst of re-creations, short enough that coming
     *  back to the title later still resumes it. */
    private const val TTL_MS = 5 * 60 * 1000L

    private val at = java.util.concurrent.ConcurrentHashMap<String, Long>()

    /** True the FIRST time this video asks; false while a recent claim stands. */
    fun claim(key: String): Boolean {
        val now = System.currentTimeMillis()
        at.entries.removeAll { now - it.value >= TTL_MS }
        return at.putIfAbsent(key, now) == null
    }
}

/**
 * Explicitly passes [structuralEqualityPolicy] instead of relying on Kotlin's
 * synthetic `mutableStateOf$default(value, null, 2, null)` bridge — prevents
 * R8 full-mode / Compose runtime `SnapshotMutationPolicy.equivalent` NPE on
 * a null policy inside `SnapshotMutableStateImpl.setValue`.
 */
private fun <T> safeStateOf(initial: T): androidx.compose.runtime.MutableState<T> =
    androidx.compose.runtime.mutableStateOf(
        initial,
        androidx.compose.runtime.structuralEqualityPolicy(),
    )

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DetailScreen(
    nav: NavHostController,
    providerId: String,
    type: MediaType,
    mediaId: String,
    title: String,
    posterUrl: String? = null,
    rawType: String = "",
    /** Set when arriving from watch history: auto-open this episode on load. */
    episodeId: String = "",
    /** Resume position (ms) from history — forwarded to the player. */
    startPositionMs: Long = 0L,
    /** Poster hold-menu play: fire the primary action once it has settled. */
    autoplay: Boolean = false,
) {
    val vm: DetailViewModel = viewModel()
    val rawMeta by vm.meta.collectAsState()
    val rawEpisodes by vm.episodes.collectAsState()
    val trVersion by com.hikari.app.data.Translator.version.collectAsState()
    val tmdbSeasons by vm.tmdbSeasons.collectAsState()
    val tmdbTvId by vm.tmdbTvId.collectAsState()
    val episodesLoading by vm.episodesLoading.collectAsState()
    val episodesLoaded by vm.episodesLoaded.collectAsState()
    val episodesFailed by vm.episodesFailed.collectAsState()
    val vegaPacks by vm.vegaPacks.collectAsState()
    val vegaPackIndex by vm.vegaPackIndex.collectAsState()
    val vegaPackSummaries by vm.vegaPackSummaries.collectAsState()
    val vegaMovieOptions by vm.vegaMovieOptions.collectAsState()
    val vegaMovieIndex by vm.vegaMovieIndex.collectAsState()
    val loading by vm.loading.collectAsState()
    val error by vm.error.collectAsState()
    val searchedProviders by vm.searchedProviders.collectAsState()
    val streamError by vm.streamError.collectAsState()
    val providers by vm.providers.collectAsState()
    val rawRelated by vm.related.collectAsState()
    val relatedFromPlugin by vm.relatedFromPlugin.collectAsState()
    val rawSimilar by vm.similar.collectAsState()
    val recommended by vm.recommended.collectAsState()
    val rawExtras by vm.extras.collectAsState()
    val shelvesSettled by vm.shelvesSettled.collectAsState()
    val ratings by vm.ratings.collectAsState()
    val tmdbSectionsOk by vm.tmdbSectionsOk.collectAsState()
    val addonLogo by vm.addonLogo.collectAsState()
    val activeProviderId by vm.activeProviderId.collectAsState()
    val livePid = activeProviderId.ifBlank { providerId }
    val trOnHere = com.hikari.app.data.Translator.isOn(livePid) &&
        !com.hikari.app.data.Translator.isMangaProvider(livePid)
    val extras = remember(rawExtras, trVersion, livePid, trOnHere) {
        val ex = rawExtras ?: return@remember null
        if (!trOnHere) ex
        else {
            val tStatus = ex.status?.let { com.hikari.app.data.Translator.cachedOrRaw(livePid, it) }
            val tCast = ex.cast.map { c ->
                val tChar = c.character?.let { com.hikari.app.data.Translator.cachedOrRaw(livePid, it) }
                if (tChar != c.character) c.copy(character = tChar) else c
            }
            if (tStatus == ex.status && tCast == ex.cast) ex
            else ex.copy(status = tStatus, cast = tCast)
        }
    }
    val meta = remember(rawMeta, trVersion, livePid, trOnHere) {
        val cur = rawMeta ?: return@remember null
        if (!trOnHere) cur
        else {
            val tTitle = com.hikari.app.data.Translator.cachedOrRaw(livePid, cur.title)
            val tOverview = cur.overview?.let { com.hikari.app.data.Translator.cachedOrRaw(livePid, it) }
            val tGenres = cur.genres.map { g -> com.hikari.app.data.Translator.cachedOrRaw(livePid, g) }
            if (tTitle == cur.title && tOverview == cur.overview && tGenres == cur.genres) cur
            else cur.copy(title = tTitle, overview = tOverview, genres = tGenres)
        }
    }
    val episodes = remember(rawEpisodes, trVersion, livePid, trOnHere) {
        val eps = rawEpisodes ?: return@remember null
        if (!trOnHere) eps
        else eps.map { ep ->
            val tName = ep.name?.let { com.hikari.app.data.Translator.cachedOrRaw(livePid, it) }
            val tOv = ep.overview?.let { com.hikari.app.data.Translator.cachedOrRaw(livePid, it) }
            if (tName == ep.name && tOv == ep.overview) ep
            else ep.copy(name = tName, overview = tOv)
        }
    }
    val related = remember(rawRelated, trVersion, livePid, trOnHere) {
        if (!trOnHere) rawRelated
        else rawRelated.map { it ->
            val t = com.hikari.app.data.Translator.cachedOrRaw(livePid, it.title)
            if (t != it.title) it.copy(title = t) else it
        }
    }
    val similar = remember(rawSimilar, trVersion, livePid, trOnHere) {
        if (!trOnHere) rawSimilar
        else rawSimilar.map { it ->
            val t = com.hikari.app.data.Translator.cachedOrRaw(livePid, it.title)
            if (t != it.title) it.copy(title = t) else it
        }
    }
    LaunchedEffect(rawMeta, rawEpisodes, rawRelated, rawSimilar, rawExtras, trVersion, livePid, trOnHere) {
        if (!trOnHere) return@LaunchedEffect
        val bucket = ArrayList<String>()
        rawMeta?.let { cur ->
            bucket.add(cur.title)
            cur.overview?.let { if (it.isNotBlank()) bucket.add(it) }
            bucket.addAll(cur.genres)
        }
        rawExtras?.let { ex ->
            ex.status?.let { if (it.isNotBlank()) bucket.add(it) }
            ex.cast.forEach { c -> c.character?.let { if (it.isNotBlank()) bucket.add(it) } }
        }
        rawEpisodes?.forEach { ep ->
            ep.name?.let { if (it.isNotBlank()) bucket.add(it) }
            ep.overview?.let { if (it.isNotBlank()) bucket.add(it) }
        }
        rawRelated.forEach { bucket.add(it.title) }
        rawSimilar.forEach { bucket.add(it.title) }
        if (bucket.isNotEmpty()) com.hikari.app.data.Translator.ensureTranslated(livePid, bucket)
    }
    val m = meta
    val isVegaPage = livePid.startsWith("vega|")
    val isIptvPage = remember(livePid) { com.hikari.app.data.IptvMark.isIptvProvider(livePid) }
    val iptvSiblingsState = remember(livePid, mediaId) { MutableStateFlow<List<MediaItem>>(emptyList()) }
    val iptvSiblings by iptvSiblingsState.collectAsState()
    LaunchedEffect(livePid, mediaId, isIptvPage) {
        iptvSiblingsState.value = emptyList()
        if (!isIptvPage) return@LaunchedEffect
        iptvSiblingsState.value = withContext(Dispatchers.IO) {
            runCatching {
                val prov = providers.firstOrNull { it.config.id == livePid }
                    as? IptvProvider ?: return@runCatching emptyList()
                val ref = CatalogRef(
                    prov.config.id, MediaType.MOVIE,
                    IptvProvider.CATALOG_ALL, "All channels"
                )
                val page1 = prov.getCatalog(ref, 1)
                val all = if (page1.size >= 240) page1 + prov.getCatalog(ref, 2) else page1
                if (all.isEmpty()) return@runCatching emptyList<MediaItem>()
                val group = all.firstOrNull { it.id == mediaId }?.overview
                all.filter { it.id != mediaId }
                    .sortedWith(compareBy({ it.overview != group }, { it.title.lowercase() }))
                    .take(24)
            }.getOrDefault(emptyList())
        }
    }

    val artTitle = extras?.localizedTitle
        ?.takeIf { it.isNotBlank() && it != (m?.title ?: title) }
        ?: (m?.title ?: title)

    val displayOverview = extras?.overview?.takeIf { it.isNotBlank() } ?: m?.overview

    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    val playFocus = remember { androidx.compose.ui.focus.FocusRequester() }
    val backFocus = remember { androidx.compose.ui.focus.FocusRequester() }
    val detailApp = context.applicationContext as HikariApp
    // Tracker-known state for this title (status + watched/read count): the
    // library's memory first, a direct per-title read when it never sat in
    // the shelves. Powers the badge below and the watched-till marks.
    val trackerEntryState = remember(providerId, type, mediaId) {
        MutableStateFlow<com.hikari.app.data.TrackerLibraryRepository.EntryState?>(null)
    }
    val trackerEntry by trackerEntryState.collectAsState()
    LaunchedEffect(providerId, type, mediaId, m?.uniqueId) {
        val item = m ?: MediaItem(providerId, mediaId, title, type, posterUrl, rawType = rawType)
        trackerEntryState.value = withContext(Dispatchers.IO) {
            runCatching {
                com.hikari.app.data.TrackerLibraryRepository.entryStateFor(item)
                    ?: com.hikari.app.data.TrackerLibraryRepository.remoteEntry(detailApp, item)
            }.getOrNull()
        }
    }
    val detailRatingFlow = remember { detailApp.store.showDetailRatingFlow() }
    val showDetailRating by detailRatingFlow.collectAsState(initial = true)
    val detailHeroFlow = remember { detailApp.store.detailHeroStyleFlow() }
    val detailHeroStyle by detailHeroFlow.collectAsState(initial = DetailHeroStyles.WIDE)
    val isTvLayout = com.hikari.app.tv.TvMode.current()
    val tvDetailBigFlow = remember { detailApp.store.tvDetailBigFlow() }
    val tvDetailBig by tvDetailBigFlow.collectAsState(initial = isTvLayout)
    val tvBlurFlow = remember { detailApp.store.tvBlurDetailFlow() }
    val tvBlurDetail by tvBlurFlow.collectAsState(initial = false)
    val tvEpisodeSizeFlow = remember { detailApp.store.tvEpisodeSizeFlow() }
    val tvEpisodeSize by tvEpisodeSizeFlow.collectAsState(initial = 100)
    val tvEpisodeScale =
        ((tvEpisodeSize / 100f) * com.hikari.app.tv.TvUi.scale()).coerceIn(0.8f, 1.6f)
    // The hero/detail type scale (see TvUi.scale): 1.0 on phones, so every
    // use below is a phone no-op and the phone layout never moves.
    val tvTypeScale = com.hikari.app.tv.TvUi.scale()
    val tvText = tvTypeScale * com.hikari.app.tv.TvUi.textScale()
    val detailStudioCfg = com.hikari.app.customization.HikariCustomStore.config.collectAsState().value
    val heroStyle =
        // Big TV detail: SIDE puts poster left + info/episodes right (matches
        // the living-room layout users expect). TALL was full-width art only.
        if (com.hikari.app.tv.TvMode.current() && tvDetailBig) DetailHeroStyles.SIDE
        else if (!detailStudioCfg.studioHubEnabled) detailHeroStyle
        else when (detailStudioCfg.detailBackdropMode) {
            com.hikari.app.customization.DetailBackdropMode.WIDE -> DetailHeroStyles.WIDE
            com.hikari.app.customization.DetailBackdropMode.SIDE -> DetailHeroStyles.SIDE
            com.hikari.app.customization.DetailBackdropMode.TALL -> DetailHeroStyles.TALL
            com.hikari.app.customization.DetailBackdropMode.POSTER -> DetailHeroStyles.POSTER
            com.hikari.app.customization.DetailBackdropMode.PLAIN -> DetailHeroStyles.PLAIN
            com.hikari.app.customization.DetailBackdropMode.TEMPLATE_DEFAULT -> when (detailStudioCfg.detailStyle) {
                com.hikari.app.customization.DetailPageStyle.WIDE -> DetailHeroStyles.WIDE
                com.hikari.app.customization.DetailPageStyle.SIDE -> DetailHeroStyles.SIDE
                com.hikari.app.customization.DetailPageStyle.TALL -> DetailHeroStyles.TALL
                com.hikari.app.customization.DetailPageStyle.POSTER -> DetailHeroStyles.POSTER
                com.hikari.app.customization.DetailPageStyle.PLAIN -> DetailHeroStyles.PLAIN
                com.hikari.app.customization.DetailPageStyle.CLASSIC -> DetailHeroStyles.POSTER
                com.hikari.app.customization.DetailPageStyle.MODERN -> detailHeroStyle.ifBlank { DetailHeroStyles.WIDE }
            }
        }
    // How big the title LOGO is drawn (Settings → App Layout → Details header →
    // Title logo size), in percent of the size it has always been drawn at.
    val detailLogoFlow = remember { detailApp.store.detailLogoSizeFlow() }
    val detailLogoPercent by detailLogoFlow.collectAsState(initial = 100)
    // Title-artwork toggle (Settings → App Layout → Details header): OFF hides
    // the wordmark everywhere (header + pinned title) and shows plain text.
    val detailLogoOnFlow = remember { detailApp.store.detailLogoEnabledFlow() }
    val detailLogoOn by detailLogoOnFlow.collectAsState(initial = true)
    val screenAlive = remember { java.util.concurrent.atomic.AtomicBoolean(true) }
    DisposableEffect(Unit) { onDispose { screenAlive.set(false) } }
    val onUi: suspend (() -> Unit) -> Unit = { block ->
        withContext(Dispatchers.Main.immediate) {
            if (screenAlive.get()) runCatching { block() }
        }
    }

    var showSheet by remember { safeStateOf(false) }
    // Full-grid sheet for a Related/Similar/Recommended row: title + items.
    var shelfSheet by remember { safeStateOf<Pair<String, List<MediaItem>>?>(null) }
    var nuvioReportOpen by remember { safeStateOf(false) }
    // The rating the user tapped in the score strip, or null when no
    // explanation dialog is up. Set by DetailsBlock, cleared by the dialog.
    var ratingInfo by remember { safeStateOf<TitleRating?>(null) }
    var showLoadingBanner by remember { safeStateOf(false) }
    var selectedEp by remember { safeStateOf<Episode?>(null) }
    // Resume position for the current play session — applied when the user
    // picks a server from the sheet too, not just on the auto-launched one.
    var pendingStartPos by remember { safeStateOf(0L) }
    var resumeHint by remember { safeStateOf<Pair<Long, Long>?>(null) }
    var streams by remember { safeStateOf<List<StreamSource>>(emptyList()) }
    var loadingStreams by remember { safeStateOf(false) }
    /** Live-update session handed to the player: while playback runs, the
     *  ongoing multi-provider search keeps appending servers to it. */
    var sessionId by remember { safeStateOf("") }
    var selectedSeason by rememberSaveable { safeStateOf<Int?>(null) }
    var seasonExpanded by remember { safeStateOf(false) }
    var rangeExpanded by remember { safeStateOf(false) }
    var epsNewestFirst by rememberSaveable { safeStateOf(false) }
    var antiSpoiler by rememberSaveable { safeStateOf(false) }
    // Episode presentation can be switched without leaving the detail page.
    // List mode keeps the compact existing rows; poster mode uses the episode
    // artwork like the TV reference layout.
    // 0 = list rows, 1 = poster grid, 2 = big cinema cards. TV starts on the
    // grid, phones on the list; the header button cycles all three in order.
    // The default comes from Settings → App Layout → Episode UI (-1 = Auto:
    // grid on TV, list on phones). The header button cycles the same three
    // and writes back, so the choice sticks across titles.
    val customCfg by com.hikari.app.customization.HikariCustomStore.config.collectAsState()
    val episodeViewPrefFlow = remember { detailApp.store.episodeViewModeFlow() }
    val episodeViewPref by episodeViewPrefFlow.collectAsState(initial = -1)
    val tvEpPrefFlow = remember { detailApp.store.tvEpisodeViewModeFlow() }
    val tvEpPref by tvEpPrefFlow.collectAsState(initial = -1)
    val episodeViewState = remember(isTvLayout) { MutableStateFlow(if (isTvLayout) 1 else 0) }
    val episodeViewMode by episodeViewState.collectAsState()
    LaunchedEffect(episodeViewPref, tvEpPref, isTvLayout) {
        val mapped = if (isTvLayout) {
            // TV always defaults to bottom cinema shelf (1), never inheriting phone LIST (0).
            if (tvEpPref >= 0) tvEpPref else 1
        } else {
            if (episodeViewPref < 0) 0 else episodeViewPref
        }
        if (episodeViewState.value != mapped) episodeViewState.value = mapped
    }
    val activeEpPreset = if (customCfg.studioHubEnabled && !isTvLayout) {
        customCfg.episodeUiPreset
    } else {
        when (episodeViewMode) {
            1 -> com.hikari.app.customization.EpisodeUiPreset.GRID_3
            2 -> com.hikari.app.customization.EpisodeUiPreset.BIG_CAROUSEL
            else -> com.hikari.app.customization.EpisodeUiPreset.LIST
        }
    }
    // On TV, default episodes strictly to the bottom cinema shelf (never right side list).
    val episodePosterStyle = if (isTvLayout) {
        episodeViewMode != 0
    } else {
        activeEpPreset == com.hikari.app.customization.EpisodeUiPreset.GRID_3
    }
    val episodeBigStyle = activeEpPreset == com.hikari.app.customization.EpisodeUiPreset.BIG_CAROUSEL
    val episodeGlassFlow = remember { detailApp.store.episodeGlassFlow() }
    val episodeGlass by episodeGlassFlow.collectAsState(initial = false)
    fun cycleEpisodeView() {
        if (customCfg.studioHubEnabled && !isTvLayout) {
            val all = com.hikari.app.customization.EpisodeUiPreset.entries
            val nextPreset = all[(all.indexOf(customCfg.episodeUiPreset) + 1) % all.size]
            com.hikari.app.customization.HikariCustomStore.update { it.copy(episodeUiPreset = nextPreset) }
            episodeViewState.value = nextPreset.legacyMode
            scope.launch {
                runCatching {
                    if (isTvLayout) detailApp.store.setTvEpisodeViewMode(nextPreset.legacyMode)
                    else detailApp.store.setEpisodeViewMode(nextPreset.legacyMode)
                }
            }
            return
        }
        val next = (episodeViewState.value + 1) % 3
        episodeViewState.value = next
        scope.launch {
            runCatching {
                if (isTvLayout) detailApp.store.setTvEpisodeViewMode(next)
                else detailApp.store.setEpisodeViewMode(next)
            }
        }
    }

    // Related/Similar cells. Tapping a cell opens the title directly instead of
    // dropping the user on the Search tab with a bare name query (which lists
    // lookalikes from every extension). The cells come from TMDB, so when the
    // open extension is TMDB-backed the numeric TMDB id IS a valid id for it
    // and the page loads straight away; any other extension needs its own id
    // for the title, so the same lookup its search does runs in the background
    // and the match is opened — still without the Search tab.
    var shelfOpening by remember { safeStateOf<String?>(null) }
    fun openShelfItem(item: MediaItem) {
        val origin = providers.firstOrNull { it.config.id == livePid }
        // A recommendation that came from the CS3 plugin itself is already one
        // of that plugin's own titles (its own id/url): open it directly, no
        // name search needed.
        if (origin != null && origin.config.type == ProviderType.CS3 &&
            item.providerId == origin.config.id
        ) {
            Routes.safeNavigate(
                nav,
                Routes.detail(item.providerId, item.type, item.id, item.title, item.posterUrl, item.rawType),
            )
            return
        }
        if (origin == null || origin.config.type == ProviderType.NUVIO) {
            Routes.safeNavigate(
                nav,
                Routes.detail(
                    livePid, item.type, item.id, item.title, item.posterUrl,
                    rawType = item.rawType.ifBlank { "tmdb" },
                ),
            )
            return
        }
        if (shelfOpening != null) return
        shelfOpening = item.title
        scope.launch {
            val hit = withContext(Dispatchers.IO) {
                runCatching {
                    val hits = withTimeoutOrNull(15_000) { origin.search(item.searchTitle, 1) }.orEmpty()
                    hits.firstOrNull { it.type == item.type } ?: hits.firstOrNull()
                }.getOrNull()
            }
            shelfOpening = null
            if (hit != null) {
                Routes.safeNavigate(
                    nav,
                    Routes.detail(hit.providerId, hit.type, hit.id, hit.title, hit.posterUrl, hit.rawType),
                )
            } else {
                Routes.safeNavigate(nav, Routes.searchInProvider(livePid, item.title))
            }
        }
    }

    val lastEpLogSig = remember { arrayOf("") }
    val sortedEps = remember(episodes) {
        val list = episodes.orEmpty()
        if (list.isNotEmpty()) {
            val sig = "${list.size}|${list.first().id}"
            if (lastEpLogSig[0] != sig) {
                lastEpLogSig[0] = sig
                com.hikari.app.data.Logs.log(
                    "Detail",
                    "Episodes loaded: ${list.size} total, first 3: ${
                        list.take(3).joinToString { "S${it.season}E${it.number} id=${it.id.take(8)}" }
                    }"
                )
            }
        }
        list.sortedWith(compareBy({ it.season }, { it.number }))
    }
    /** Episode ids the tracker already counts as watched/read: the first N
     *  in airing order, so multi-season shows map sensibly too. Local marks
     *  below still win for anything watched in Hikari itself. */
    val trackerSeenIds = remember(trackerEntry, sortedEps) {
        val p = trackerEntry?.progress ?: 0
        if (p <= 0 || sortedEps.isEmpty()) emptySet()
        else sortedEps.take(p).map { it.id }.toSet()
    }

    // Nuvio parity: Specials (season 0) sort last and never open by default —
    // the page lands on Season 1 with real episodes, not on featurettes.
    val seasons = remember(sortedEps) {
        sortedEps.map { it.season }.distinct()
            .sortedWith(compareBy({ if (it <= 0) Int.MAX_VALUE else it }))
    }
    val activeSeason = selectedSeason?.takeIf { it in seasons }
        ?: seasons.firstOrNull { it > 0 }
        ?: seasons.firstOrNull() ?: 1
    // Lazily enrich the selected season with TMDB stills, titles, plots & air dates
    LaunchedEffect(activeSeason, tmdbTvId, seasons.size) {
        if (tmdbTvId != null && seasons.isNotEmpty()) {
            vm.ensureSeasonMeta(activeSeason)
        }
    }
    // Only one season → show everything; more than one → show just the picked
    // season, so a 5-season show no longer floods the list with 100+ rows.
    val shownEps = remember(sortedEps, seasons, activeSeason) {
        if (seasons.size <= 1) sortedEps else sortedEps.filter { it.season == activeSeason }
    }
    val orderedEps = remember(shownEps, epsNewestFirst) {
        if (epsNewestFirst) shownEps.asReversed() else shownEps
    }
    val app = context.applicationContext as HikariApp
    // Warm the family this title belongs to while the user is still on the
    // detail page. By the time Play/server page opens, the engines already
    // exist, so every selected provider can be queried at t = 0. This is the
    // "already warm, instant" half of the server loading fix.
    LaunchedEffect(providerId, type) {
        withContext(Dispatchers.IO) {
            runCatching {
                val mgr = app.providers
                val originType = mgr.byId(providerId)?.config?.type ?: type
                val ids = mgr.configs()
                    .filter { c ->
                        c.enabled && (c.type == originType ||
                            com.hikari.app.data.SearchScope.family(c.type))
                    }
                    .map { it.id }
                    .toSet()
                if (ids.isNotEmpty()) mgr.ensureLoaded(ids, Int.MAX_VALUE)
            }
        }
    }
    val rangeStyle by remember { app.store.episodeRangeStyleFlow() }.collectAsState(initial = 0)
    val activeRangeUiStyle = if (customCfg.studioHubEnabled) {
        customCfg.episodeRangeUiStyle
    } else {
        if (rangeStyle == 1) com.hikari.app.customization.EpisodeRangeUiStyle.CHIPS_SOLID
        else com.hikari.app.customization.EpisodeRangeUiStyle.DROPDOWN
    }
    val epPageSize = if (customCfg.studioHubEnabled) {
        customCfg.episodeRangeBlockSize.coerceIn(10, 200)
    } else {
        30
    }
    // Every range block uses the configured size (default 30): horizontal chips,
    // dropdown, segmented bar, and TV all page the same way.
    val rangeBlock = epPageSize
    var rangeStart by remember(activeSeason, epsNewestFirst) { safeStateOf(0) }
    val ranges = remember(orderedEps, rangeBlock) {
        if (orderedEps.size <= rangeBlock) emptyList()
        else (0 until orderedEps.size step rangeBlock).toList()
    }
    val safeStart = if (ranges.isEmpty()) 0 else rangeStart.coerceIn(0, ranges.last())
    val pageEps = remember(orderedEps, safeStart, rangeBlock) {
        orderedEps.drop(safeStart).take(rangeBlock)
    }

    LaunchedEffect(providerId, mediaId) {
        vm.load(providerId, type, mediaId, title, posterUrl, rawType)
    }

    val playWaitFlow = remember { app.store.playWaitServersFlow() }
    val playWaitServers by playWaitFlow.collectAsState(initial = false)
    val playMinFlow = remember { app.store.playMinServersFlow() }
    val playMinServers by playMinFlow.collectAsState(initial = 2)
    val bannerFlow = remember { app.store.showLoadingBannerFlow() }
    val showLoadingCoverSetting by bannerFlow.collectAsState(initial = true)
    val loadingStyleFlow = remember { app.store.loadingStyleFlow() }
    val loadingStyleSetting by loadingStyleFlow.collectAsState(initial = LoadingStyles.CINEMATIC)
    val loadingEffectsFlow = remember { app.store.loadingEffectsFlow() }
    val loadingEffectsSetting by loadingEffectsFlow
        .collectAsState(initial = emptySet<String>())
    val loadingAuraColorSetting by remember { app.store.loadingAuraColorFlow() }
        .collectAsState(initial = com.hikari.app.ui.AuraColors.THEME)
    val loadingAuraArgb = com.hikari.app.ui.AuraColors
        .color(loadingAuraColorSetting, MaterialTheme.colorScheme.primary)
        .toArgb()
    val loadingLogoOn by remember { app.store.loadingLogoFlow() }
        .collectAsState(initial = true)
    val loadingLogoPercent by remember { app.store.loadingLogoSizeFlow() }
        .collectAsState(initial = 100)
    val heroLogoState = remember(providerId, mediaId) { MutableStateFlow<String?>(null) }
    val heroLogo by heroLogoState.collectAsState()
    // Effective wordmark: null when the title-artwork toggle is OFF, so every
    // draw site below (header, pinned overlay, text fallback) falls back to
    // plain text without touching the fetch.
    val heroLogoEff: String? = if (detailLogoOn) heroLogo else null
    val askServerFlow = remember { app.store.askServerOnPlayFlow() }
    val askServerOnPlay by askServerFlow.collectAsState(initial = false)
    val playScopeAskOn by remember { app.store.playScopeAskFlow() }.collectAsState(initial = false)
    var scopeAskShow by remember { safeStateOf(false) }
    var scopeAskPending by remember { safeStateOf<Triple<Episode?, Long, Boolean>?>(null) }
    var scopeAskArmed by remember { safeStateOf(false) }
    var lastSearchNarrowed by remember { safeStateOf(false) }
    var pendingNarrowTo by remember { safeStateOf<String?>(null) }
    // Servers the player must know about before it starts. 1 = "as soon as the
    // first server is found" (the default).
    val startAfterServers = if (playWaitServers) playMinServers else 1
    val historyFlow = remember { app.store.historyFlow() }
    val allHistory by historyFlow.collectAsState(initial = emptyList())
    // Match by provider+id first; if the same title/episode was watched on a
    // DIFFERENT provider (the user's stated pattern — started on one extension,
    // reopened from another), fall back to id (then title) so the saved
    // position is still found and the in-player resume prompt appears.
    val historyForTitle = remember(allHistory, providerId, mediaId, title, type) {
        val sameProvider = allHistory.filter { it.providerId == providerId && it.mediaId == mediaId }
        if (sameProvider.isNotEmpty()) return@remember sameProvider
        val sameId = allHistory.filter { it.mediaId == mediaId }
        if (sameId.isNotEmpty()) return@remember sameId
        allHistory.filter {
            it.mediaId == mediaId ||
                (it.title.equals(title, ignoreCase = true) && it.type == type)
        }
    }

    val favoritesFlow = remember { app.store.favoritesFlow() }
    val favorites by favoritesFlow.collectAsState(initial = emptyList())
    val categoriesFlow = remember { app.store.libraryCategoriesFlow() }
    val categories by categoriesFlow.collectAsState(initial = LibraryCategory.DEFAULTS)
    val filingsFlow = remember { app.store.favoriteCategoriesFlow() }
    val filings by filingsFlow.collectAsState(initial = emptyMap())
    var librarySheet by remember { safeStateOf(false) }
    // The mark sheet (the check button beside Play) — see the block below the
    // library picker.
    var markSheet by remember { safeStateOf(false) }
    // Premium phone detail: the yellow reference's Details / Cast / Production /
    // Trailer pills. TV keeps its own stacked layout.
    // (customCfg is collected earlier so episode & range presets stay in scope.)
    var showFullCast by remember { safeStateOf(false) }
    val hasEpisodesTab = m?.type == MediaType.SERIES || !episodes.isNullOrEmpty()
    // Purely derived initial tab (replaces rememberSaveable + LaunchedEffect setValue
    // which triggered SnapshotMutableStateImpl.policy NPE on Detail screen launch).
    val preferredTab = remember(hasEpisodesTab, customCfg.detailTabOrder, customCfg.studioHubEnabled, extras) {
        if (!hasEpisodesTab) {
            "details"
        } else if (!customCfg.studioHubEnabled) {
            "episodes"
        } else {
            customCfg.detailTabOrder.firstOrNull {
                when (it) {
                    "episodes" -> hasEpisodesTab
                    "details" -> true
                    "cast" -> extras?.cast?.isNotEmpty() == true
                    "production" -> extras?.companies?.isNotEmpty() == true
                    "trailer" -> extras?.trailers?.isNotEmpty() == true
                    else -> false
                }
            } ?: "episodes"
        }
    }
    var pickedDetailTab by remember(providerId, mediaId) { safeStateOf<String?>(null) }
    val detailTab = pickedDetailTab ?: preferredTab

    var playerLaunched by remember { safeStateOf(false) }
    val playerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        // The player session is gone. Stop the live sink from forwarding a late
        // background result into the destroyed session; the next Play tap installs
        // a fresh sink/session. Leaving the old callback installed was especially
        // bad with the shared prefetch: a later provider result could recreate the
        // removed session and make the next play appear to be searching the wrong
        // session.
        vm.liveSink = null
        // The tap's search served its purpose (or was abandoned with the
        // player): nothing of it may keep running behind the screen.
        vm.liveSearchJob?.cancel()
        vm.liveSearchJob = null
        runCatching { com.hikari.app.data.ContentRepository.cancelAllSearches() }
        playerLaunched = false
        showLoadingBanner = false
    }
    val launchPlayer: (List<StreamSource>, Episode?, String, Long, Boolean) -> Boolean = launchPlayer@{ playable, ep, liveId, startPos, wantsDownload ->
        if (playerLaunched) return@launchPlayer false
        // Stamp the exact title/episode on the initial batch too (the live
        // session stamps its own appends). The player then has one identity
        // gate for both paths, so a prefetched first-episode row cannot play
        // when the user tapped a later episode.
        val stamped = playable.map { s ->
            s.copy(
                mediaId = if (s.mediaId.isBlank()) mediaId else s.mediaId,
                mediaType = s.mediaType.ifBlank { (m?.type ?: type).name },
                season = if (s.season > 0) s.season else (ep?.season ?: 0),
                episode = if (s.episode > 0) s.episode else (ep?.number ?: 0),
                episodeId = s.episodeId.ifBlank { ep?.id.orEmpty() },
                requestedTitle = s.requestedTitle.ifBlank { m?.title ?: title },
                requestedYear = if (s.requestedYear > 0) s.requestedYear else (m?.year ?: 0),
                extractionId = s.extractionId.ifBlank { liveId },
            )
        }
        val payload = playerPayload(stamped)
        if (payload == null) return@launchPlayer false
        playerLaunched = true
        m?.let { StreamsLive.holdSweep(liveId, it, ep) }
        val intent = Intent(context, PlayerActivity::class.java).apply {
                // The artwork card prints this, so it follows the TMDB language
                // (see artTitle); History keeps recording the item's own title.
                putExtra("title", artTitle)
                putExtra("sources", payload)
                // Live server feed: playback starts with the first server found
                // while the detail screen keeps searching every installed
                // provider; the player appends them to its "Select server" list.
                putExtra("streamsLiveId", liveId)
                putExtra("histTitle", m?.title ?: title)
                putExtra("histProviderId", m?.providerId ?: providerId)
                putExtra("histMediaId", mediaId)
                putExtra("histType", (m?.type ?: type).name)
                putExtra("histPoster", PosterLoader.tokenize((m?.posterUrl ?: posterUrl).orEmpty()).orEmpty())
                putExtra(
                    "bannerBackdrop",
                    PosterLoader.tokenize(
                        (if (m != null) TmdbScreenshots.firstCached(m.uniqueId) else null)?.takeIf { it.isNotBlank() }
                            ?: (if (m != null) Artwork.backdrop(m) else null)?.takeIf { it.isNotBlank() }
                            ?: m?.backdropUrl?.takeIf { it.isNotBlank() }
                            ?: posterUrl.orEmpty()
                    ).orEmpty()
                )
                putExtra(
                    "serverArt",
                    (if (m != null) TmdbScreenshots.firstCached(m.uniqueId) else null)?.takeIf { it.isNotBlank() }
                        ?: (if (m != null) Artwork.backdrop(m) else null)?.takeIf { it.isNotBlank() }
                        ?: m?.backdropUrl?.takeIf { it.isNotBlank() }
                        ?: posterUrl.orEmpty()
                )
                putStringArrayListExtra(
                    "serverArts",
                    ArrayList(
                        (if (m != null) TmdbScreenshots.allCached(m.uniqueId) else emptyList()).take(8)
                    )
                )
                putStringArrayListExtra(
                    "serverPosters",
                    ArrayList(
                        (if (m != null) TmdbScreenshots.allPostersCached(m.uniqueId) else emptyList()).take(8)
                    )
                )
                putExtra("showLoadingBanner", showLoadingCoverSetting)
                putExtra("loadingStyle", loadingStyleSetting)
                putExtra("loadingEffect", com.hikari.app.ui.LoadingEffects.encode(loadingEffectsSetting))
                putExtra("titleLogo", if (loadingLogoOn) PosterLoader.tokenize(heroLogo.orEmpty()).orEmpty() else "")
                putExtra("titleLogoSize", loadingLogoPercent)
                // Genres + year line the TV server page prints under the title.
                putExtra(
                    "serverMeta",
                    (m?.genres.orEmpty().take(3).map { it.toString() } + listOfNotNull(m?.year?.toString()))
                        .filter { it.isNotBlank() }
                        .joinToString("  \u2022  ")
                )
                putExtra("loadingAuraColor", loadingAuraArgb)
                putExtra("startAfterServers", startAfterServers)
                putExtra("askServer", askServerOnPlay || isTvLayout)
                // NO origin hold, in either playback mode. These two extras used
                // to carry the window in which the player waited for the
                // extension the title was opened FROM; the servers that decide
                // WHICH one plays are now decided by the list's order instead
                // (the origin's own servers sort first — see the player's
                // healthyStartIndex), so the wait bought nothing and cost the
                // one thing the user kept reporting: "N servers found and it is
                // still not playing". "Wait for more servers first" is still
                // honoured by [startAfterServers] above — a count, not a
                // provider. Kept as explicit 0s (instead of dropped) so an older
                // player build reading this intent still sees "no hold".
                putExtra("originGraceMs", 0)
                putExtra("originHeadStartMs", 0)
                putExtra("openDownload", wantsDownload)
                putExtra("histEpisodeId", ep?.id.orEmpty())
                putExtra("histEpisodeName", ep?.name.orEmpty())
                putExtra("histEpisodeSeason", ep?.season ?: 0)
                putExtra("histEpisodeNumber", ep?.number ?: 0)
                putExtra("startPosition", startPos.coerceAtLeast(0L))
                // Saved progress offered to the player's own resume prompt. It
                // reads the store itself first; this is the cross-provider
                // fallback (watched on another extension) so the prompt still
                // appears instead of silently starting from 0.
                putExtra("histResumePosition", resumeHint?.first ?: 0L)
                putExtra("histResumeDuration", resumeHint?.second ?: 0L)
                putExtra("histAskResume", true)
        }
        return@launchPlayer runCatching { playerLauncher.launch(intent) }
            .fold(onSuccess = { true }, onFailure = { playerLaunched = false; false })
    }

    val firstEpisodeOrNull: suspend () -> Episode? = {
        val t = (vm.meta.value ?: m)?.type
        val eps = vm.episodes.value
        val mightBeSeries = t == MediaType.SERIES || t == MediaType.UNKNOWN ||
            (eps?.isNotEmpty() == true)
        if (mightBeSeries && eps == null && !vm.episodesLoaded.value) {
            withTimeoutOrNull(EPISODE_WAIT_MS) { vm.episodesLoaded.first { it } }
        }
        vm.episodes.value
            ?.sortedWith(compareBy({ it.season }, { it.number }))
            ?.firstOrNull()
    }

   val openStreams: (Episode?, Long, Boolean) -> Unit = openStreamsCall@{ ep, startPos, wantsDownload ->
        if (playScopeAskOn && !scopeAskArmed) {
            pendingNarrowTo = null
            // A stale one-tap "this extension only" from an older Play must
            // never narrow this one: a fresh tap without a fresh narrow
            // choice always searches wide.
            com.hikari.app.data.SearchScope.oneShotOriginOnly = null
            scopeAskPending = Triple(ep, startPos, wantsDownload)
            scopeAskShow = true
            return@openStreamsCall
        }
        scopeAskArmed = false
        val narrowTo = pendingNarrowTo
        pendingNarrowTo = null
        lastSearchNarrowed = (narrowTo != null)
        // Same stale-narrow guard for the no-dialog path (see above): only a
        // fresh "this extension only" pick may narrow, and it sets narrowTo.
        if (narrowTo == null) com.hikari.app.data.SearchScope.oneShotOriginOnly = null
        selectedEp = ep
        pendingStartPos = startPos
        streams = emptyList()
        loadingStreams = true
        showLoadingBanner = showLoadingCoverSetting
        showSheet = false
        playerLaunched = false
        // One live-update session per play tap: the player subscribes to it and
        // keeps receiving servers as slower providers answer, so its "Select
        // server" dialog shows every source from every installed provider.
        // The id is held in a LOCAL and handed to the search coroutine below;
        // the state is only for the screen's other entry points. Reading the
        // state back from inside the coroutine was a real bug: a second Play
        // tap (or an episode tap) reassigns it, and the FIRST tap's search —
        // still running on the app scope — then appended every server it found
        // to the NEW session, while the player it had launched kept listening
        // on the old one. The player therefore showed only the first batch
        // (one engine's servers) and never grew, which reads exactly like "the
        // search stopped in the middle and only one category loaded".
        // Cancel any previous search / poster prefetch BEFORE flipping
        // serverPageOpen = true so the cancelled prefetch cannot mistake the new
        // flag for an active server sheet and spawn a 102-provider sweep.
        vm.liveSearchJob?.cancel()
        vm.liveSearchJob = null
        vm.prefetchJob?.cancel()
        vm.prefetchJob = null
        vm.resetLiveStreams()
        val sid = UUID.randomUUID().toString()
        sessionId = sid
        com.hikari.app.data.SearchScope.serverPageOpen = true
        // The session exists from the tap: late servers land in it, and a
        // closed page's session is never recreated (see StreamsLive.append).
        val idItem = vm.meta.value ?: m
        if (idItem != null) StreamsLive.begin(sid, idItem, ep) else StreamsLive.begin(sid)
        // Pin the EXACT episode this tap asked for on the session before any
        // provider runs. The player reads this for its title card, resume key
        // and history; leaving it null until the search settles was the window
        // in which a fast player could bind the previous episode ("tap E2,
        // watch E1; back and tap again is correct").
        if (ep != null) {
            StreamsLive.setEpisode(sid, ep)
            com.hikari.app.data.Logs.log(
                "Detail",
                "play tap → S${ep.season}E${ep.number} id=${ep.id.take(10)}",
            )
        }
        // Fresh-play guarantee: clear cached stream lists, old probe redirects,
        // and PlayableResolver extractions so every Play tap asks providers for
        // brand-new playable links carrying live tokens and full headers.
        val cacheItem = vm.meta.value ?: m
        if (cacheItem != null) {
            val baseCacheKey = "${cacheItem.providerId}|${cacheItem.id}|${ep?.id ?: ""}|S${ep?.season ?: 0}E${ep?.number ?: 0}"
            StreamCache.invalidate("$baseCacheKey|o")
            StreamCache.invalidate("$baseCacheKey|a")
            com.hikari.app.data.ContentRepository.forgetLiveServers(cacheItem, ep)
        }
        StreamProbe.clearCacheForFreshPlay()
        com.hikari.app.cs3.PlayableResolver.clearCache()
        val launched = java.util.concurrent.atomic.AtomicBoolean(false)
        if (launchPlayer(emptyList<StreamSource>(), ep, sid, startPos, wantsDownload)) {
            launched.set(true)
        }
        // NOTE: Do NOT inject saved `lastSource` into slot 1 before providers
        // respond — `lastSource` only stores `(url, name, headerVariant)` without
        // headers/cookies/mime and replays expired signed URLs that 404 or
        // fail mid-seek. `lastSource` is still used via `preferredIndex` /
        // `preferredStartIndex` AFTER fresh extractions land.
        var found: List<StreamSource> = emptyList()
        var lookupComplete = false
        // Set when the search threw: shown instead of a false "found nothing".
        var problemNote: String? = null
        val playableEvery = { list: List<StreamSource> ->
            val basic = list.filter { s ->
                s.ytId == null && !s.externalUrl && (s.url.isNotBlank() || s.isTorrent) &&
                    // A cross-repo entry that is a different film/show never
                    // reaches the player. Unstamped rows pass (older providers).
                    !s.mismatchesRequestedTitle() &&
                    (narrowTo == null || s.providerId.isBlank() || s.providerId == narrowTo)
            }
                basic.sortedBy { if (!it.isTorrent && StreamProbe.isArchive(it.url)) 1 else 0 }
        }
        // Late-server hand-off to the player (see [liveSink]).
        vm.liveSink = { partial ->
            if (launched.get() || playerLaunched) {
                val playable = playableEvery(partial)
                if (playable.isNotEmpty()) StreamsLive.append(sid, playable)
            }
        }
        var searchedEpisode: Episode? = ep
        vm.liveSearchJob = app.appScope.launch {
            try {
                val searchable = providers.count { it.config.enabled }
                val exceptionN = if (com.hikari.app.data.SearchScope.allExtensions) 0
                else com.hikari.app.data.SearchScope.exceptions.count { id ->
                    providers.any { it.config.id == id && it.config.enabled }
                }
                StreamsLive.setStatus(
                    sid,
                    when {
                        com.hikari.app.data.IptvMark.isIptvProvider(
                            activeProviderId.ifBlank { providerId }
                        ) ->
                            "Searching this playlist for servers…"
                        exceptionN > 0 ->
                            "Searching your extension + $exceptionN more…"
                        !com.hikari.app.data.SearchScope.allExtensions -> {
                            val originName = providers.firstOrNull { it.config.id == (m?.providerId ?: providerId) }
                                ?.config?.name?.ifBlank { null }
                            if (originName != null) "Searching $originName for servers…"
                            else "Searching your extension for servers…"
                        }
                        else ->
                            "Searching $searchable extension" + (if (searchable == 1) "" else "s") + "…"
                    },
                )
                val epForSearch: Episode? = ep ?: firstEpisodeOrNull()
                // Validate episode integrity - fix for episode mismatch bugs
                if (ep != null && epForSearch != null && ep.id != epForSearch.id) {
                    com.hikari.app.data.Logs.log(
                        "Detail",
                        "WARNING: Episode mismatch! Clicked: S${ep.season}E${ep.number} id=${ep.id.take(8)}, " +
                        "Searching: S${epForSearch.season}E${epForSearch.number} id=${epForSearch.id.take(8)}"
                    )
                }
                searchedEpisode = epForSearch
                if (ep == null && epForSearch != null) {
                    onUi { selectedEp = epForSearch }
                    StreamsLive.setEpisode(sid, epForSearch)
                }
                val historyKey = "${livePid}|${(vm.meta.value ?: m)?.type?.name ?: type.name}|$mediaId|${epForSearch?.id.orEmpty()}"
                val last = runCatching { app.store.lastSource(historyKey) }.getOrNull()
                val prefUrl = last?.url.orEmpty()
                val prefName = last?.name.orEmpty()
                val preferredIndex = { list: List<StreamSource> ->
                    if (prefUrl.isBlank() && prefName.isBlank()) -1
                    else list.indexOfFirst { s ->
                        (prefUrl.isNotBlank() && s.url == prefUrl) ||
                            (prefName.isNotBlank() && s.name.equals(prefName, ignoreCase = true))
                    }
                }
                // The order of the list the player is handed decides what it
                // PLAYS, not just what it shows: the player starts on the row its
                // own start-index rule picks and walks the list top-down when a
                // server dies. Two rules, in this order:
                //
                //  1. the ORIGIN's own servers first — the extension the user
                //     opened this title from is the one whose link they asked
                //     for. This used to be pure arrival order, so whichever
                //     extension answered fastest won the top row: for a title on
                //     a Chinese .hiki repo, an adult tube repo that echoes the
                //     query back into its page titles arrived in a second, sat
                //     above the origin's own link, and got played (the reported
                //     "it selected XFree and played the wrong video instead of
                //     the MRDS server");
                //  2. then the remembered server (a replay continues on the one
                //     that worked — see [preferredIndex]), then everything else
                //     in arrival order.
                val ordered = { list: List<StreamSource> ->
                    val originPid = m?.providerId ?: providerId
                    val pref = preferredIndex(list)
                    val placed = HashSet<Int>()
                    val out = ArrayList<StreamSource>(list.size)
                    list.forEachIndexed { i, s ->
                        if (s.providerId == originPid) {
                            out += s
                            placed += i
                        }
                    }
                    if (pref >= 0 && placed.add(pref)) out += list[pref]
                    list.forEachIndexed { i, s -> if (placed.add(i)) out += s }
                    out
                }
                var lastRefresh = StreamsLive.refreshFlow(sid).value
                launch {
                    StreamsLive.refreshFlow(sid).collect { n ->
                        if (n == lastRefresh) return@collect
                        lastRefresh = n
                        if (!StreamsLive.isActive(sid) || ContentRepository.playbackYieldingNow()) return@collect
                        StreamsLive.setStatus(sid, "Re-extracting expired links…")
                        val mm = m
                        if (mm != null) {
                            val originFirst = vm.originStreamsFast(mm, epForSearch)
                            if (!StreamsLive.isActive(sid) || ContentRepository.playbackYieldingNow()) return@collect
                            if (originFirst.isNotEmpty()) {
                                found = originFirst
                                onUi { streams = originFirst }
                                val originPlayable = playableEvery(originFirst)
                                StreamProbe.warmAsync(originPlayable.take(8))
                                StreamsLive.setStatus(
                                    sid,
                                    "Found " + originPlayable.size + " fresh server" +
                                        (if (originPlayable.size == 1) "" else "s") + " — retrying…",
                                )
                                StreamsLive.append(sid, originPlayable)
                            }
                        }
                        if (!StreamsLive.isActive(sid) || ContentRepository.playbackYieldingNow()) return@collect
                        val fresh = vm.getStreams(epForSearch, force = true)
                        if (!StreamsLive.isActive(sid)) return@collect
                        if (fresh.isNotEmpty()) {
                            found = fresh
                            onUi { streams = fresh }
                            val freshPlayable = playableEvery(fresh)
                            StreamProbe.warmAsync(freshPlayable.take(8))
                            StreamsLive.setStatus(
                                sid,
                                "Found " + freshPlayable.size + " fresh server" +
                                    (if (freshPlayable.size == 1) "" else "s") + " — retrying…",
                            )
                            StreamsLive.append(sid, freshPlayable)
                        }
                    }
                }
                val startNow: suspend () -> Unit = startNow@{
                    if (launched.get() || playerLaunched) return@startNow
                    val playable = playableEvery(found)
                    if (playable.isEmpty()) return@startNow
                    var started = false
                    onUi {
                        if (launched.get()) return@onUi
                        started = launchPlayer(ordered(playable), epForSearch, sid, startPos, wantsDownload)
                    }
                    if (started) {
                        launched.set(true)
                        onUi {
                            showSheet = false
                            loadingStreams = false
                        }
                    } else if (screenAlive.get()) {
                        onUi {
                            loadingStreams = false
                            showLoadingBanner = false
                            showSheet = true
                        }
                    } else {
                        StreamsLive.append(sid, playableEvery(found))
                    }
                }
                // Live feed: start the instant a playable server appears — unless a
                // preferred server is remembered, in which case keep waiting for it.
                val feed = launch {
                    vm.liveStreams.collect { current ->
                        val playable = playableEvery(current)
                        if (playable.isEmpty()) return@collect
                        found = current
                        onUi { streams = current }
                        // Resolve wrapper URLs ahead of playback so "Select server"
                        // and any failover are instant.
                        StreamProbe.warmAsync(playable.take(8))
                        StreamsLive.setStatus(
                            sid,
                            if (launched.get() || playerLaunched) {
                                "Found " + playable.size + " server" +
                                    (if (playable.size == 1) "" else "s") + " — still searching…"
                            } else {
                                "Found " + playable.size + " server" +
                                    (if (playable.size == 1) "" else "s") +
                                    " — starting playback…"
                            },
                        )
                        if (launched.get() || playerLaunched) {
                            // Player already up — hand it the newly found servers.
                            StreamsLive.append(sid, playable)
                        } else {
                            // No hold to wait out: the first playable server starts
                            // playback, whatever else is still being searched.
                            startNow()
                        }
                    }
                }
                // The final read is the one that decides the outcome, so it is
                // RETRIED while a pass keeps coming back unfinished. This used
                // to be a single read whose timeout/emptiness was treated as an
                // answer: a search that was still running (three Play taps →
                // three back-to-back 254-extension sweeps, nothing reused) got
                // reported as "no playable server found" about nine seconds in
                // and the player quit. Only a lookup that FINISHED — with
                // servers, or genuinely empty — ends the loop; an unfinished one
                // is asked again, which either JOINS the pass still running for
                // this title or (if it really died) starts it once more. Bounded
                // both by [STREAMS_FINAL_RETRIES] and by [STREAMS_FINAL_CAP_MS].
                val finalDeadline = System.currentTimeMillis() + STREAMS_FINAL_CAP_MS
                var final: List<StreamSource> = emptyList()
                var attempts = 0
                while (attempts <= STREAMS_FINAL_RETRIES) {
                    val left = finalDeadline - System.currentTimeMillis()
                    if (left <= 0L) break
                    val lookup = withTimeoutOrNull(left) {
                        vm.getStreamsLookup(
                            episode = epForSearch,
                            force = true,
                            onOriginSettled = { StreamsLive.settleOrigin(sid) },
                        )
                    } ?: break
                    attempts++
                    final = lookup.servers
                    lookupComplete = lookup.complete
                    if (lookup.servers.isNotEmpty() || lookup.complete) break
                    // Not an answer: the pass was cut short. Say that plainly and
                    // ask again — never "no servers found".
                    StreamsLive.setStatus(
                        sid,
                        "Still searching — no server found yet (attempt ${attempts + 1})…",
                    )
                    delay(SEARCH_RETRY_PAUSE_MS)
                }
                feed.cancel()
                if (final.isNotEmpty() || found.isEmpty()) found = final
                onUi {
                    loadingStreams = false
                    streams = found
                }
                val playable = playableEvery(found)
                StreamProbe.warmAsync(playable)
                if (launched.get() || playerLaunched) {
                    // Player is up (or already was) — close the sheet and hand it the
                    // complete list.
                    onUi { showSheet = false }
                    StreamsLive.append(sid, playable)
                } else if (playable.isNotEmpty()) {
                    // Cached/instant result arrived before the feed attached.
                    var started = false
                    onUi {
                        if (!launched.get()) {
                            started = launchPlayer(ordered(playable), epForSearch, sid, startPos, wantsDownload)
                        }
                    }
                    if (started) {
                        launched.set(true)
                        onUi { showSheet = false }
                    } else {
                        onUi {
                            showLoadingBanner = false
                            showSheet = true
                        }
                        if (!screenAlive.get()) StreamsLive.append(sid, playable)
                    }
                } else {
                    // Nothing playable anywhere — keep the source sheet up, with the
                    // per-extension diagnostics explaining what failed.
                    onUi {
                        showLoadingBanner = false
                        showSheet = true
                    }
                }
            } catch (t: Throwable) {
                problemNote = "The search hit a problem (" + t.javaClass.simpleName + ")."
                StreamsLive.setStatus(sid, problemNote!!)
            } finally {
                val foundCount0 = playableEvery(found).size
                // Reassigned when the dead-end widen below finds servers, so
                // every status branch under this reads the widened count.
                var foundCount = foundCount0
                val sweepBusy = vm.backgroundSweepBusy(searchedEpisode)
                // No automatic widening, ever: a scoped dead end used to fire
                // ONE all-extensions wave by itself ("dead-end rescue"), which
                // is exactly the leak a family-scoped search must not have —
                // a Nuvio-only pass came back with ~485 providers asked. A
                // narrowed scope stays narrowed; the verdict below says so
                // and tells where to widen it by hand (Settings → Playback &
                // Servers → Server search), then retry. Structural narrowness
                // was already exempt (IPTV, exception repos, tracker,
                // originless); now preference narrowness is respected too.
                // The "nothing playable, and that is a real answer" note, built as
                // a lambda so the sweep's own watcher below can use the very same
                // wording if the sweep comes back empty a minute later.
                val noResultNote = {
                    // Truly scoped only when "only this extension" is on AND no
                    // exception repos are being searched (see [SearchScope]).
                    val scoped = !com.hikari.app.data.SearchScope.allExtensions &&
                        com.hikari.app.data.SearchScope.exceptions.isEmpty()
                    val originId = m?.providerId ?: providerId
                    val originless = providers.none { it.config.id == originId }
                    val enabledN = providers.count { it.config.enabled }
                    val installedN = providers.size
                    val reason = vm.streamError.value?.takeIf { it.isNotBlank() }
                    val links = found.filter { it.ytId != null || it.externalUrl }
                    val linksOnly = links.isNotEmpty() && playableEvery(found).isEmpty()
                    val note = buildString {
                        when {
                            linksOnly -> {
                                append("Found ${links.size} link")
                                append(if (links.size == 1) "" else "s")
                                append(" in ")
                                append(if (originless) "your playback addons" else "your extensions")
                                append(
                                    ", but none could be turned into a video — they point at " +
                                        "a page rather than a file (open that page to watch it)."
                                )
                            }
                            originless && enabledN == 0 -> {
                                append("No playback extension is switched on, so there was ")
                                append("nothing to play this title from.")
                            }
                            scoped -> {
                                // Narrowed by an explicit "this extension only" tap
                                // (narrowTo), the verdict is about ONE repo; narrowed
                                // by the scope settings, it is about the selected
                                // providers. Say which, so a family-scoped dead end
                                // no longer reads like a single-repo verdict.
                                if (narrowTo != null) {
                                    append("No playable server found in the extension this title came from")
                                } else {
                                    append("No playable server found in your selected providers")
                                }
                            }
                            else -> {
                                append("No playable server found after searching $enabledN ")
                                append(if (enabledN == 1) "extension" else "extensions")
                            }
                        }
                        if (!scoped && !linksOnly && installedN - enabledN >= 5) {
                            append(" — ${installedN - enabledN} of your installed extensions are turned off")
                        }
                        if (scoped && !originless) {
                            append(
                                if (narrowTo != null)
                                    "\nOnly the extension this title came from is searched " +
                                    "(Settings → Playback & Servers → Server search)."
                                else
                                    "\nOnly your selected providers are searched — widen the scope " +
                                    "under Settings → Playback & Servers → Server search, then retry."
                            )
                        }
                        if (originless && !linksOnly) {
                            val addons = providers.count {
                                it.config.enabled && (
                                    it.config.type == ProviderType.STREMIO ||
                                        it.config.type == ProviderType.NUVIO
                                    )
                            }
                            if (addons > 0) {
                                append("\nThis title came from Hikari's own catalogue, so the ")
                                append("$addons playback addon(s) that resolve it by id were asked.")
                            }
                        }
                        if (!scoped && !linksOnly) {
                            com.hikari.app.data.ContentRepository
                                .crossSummary(title = m?.title)?.let {
                                    append("\n").append(it)
                                }
                        }
                        if (!reason.isNullOrBlank()) append("\n" + reason)
                    }
                    note
                }
                if (sweepBusy) {
                    StreamsLive.setStatus(
                        sid,
                        if (foundCount > 0) {
                            "Found $foundCount server" + (if (foundCount == 1) "" else "s") +
                                " — still searching the remaining extensions…"
                        } else {
                            "Searching the remaining extensions in the background…"
                        },
                    )
                } else if (foundCount > 0 && !lookupComplete) {
                    // Servers are on the list, but this lookup never reached a
                    // VERDICT: it was cut short, or it joined a pass that is
                    // still running and came back before that pass finished.
                    // Saying "search finished" here is the lie the user kept
                    // reporting — "it says 5 servers and the search is finished,
                    // then on the second tap it shows all the servers" — because
                    // the pass it was waiting on was still pushing its servers
                    // into this very session while the cover said the search was
                    // over. The count is real, so it is shown; the verdict is
                    // not, so it is not claimed. The watcher below says when the
                    // list has genuinely stopped growing.
                    StreamsLive.setStatus(
                        sid,
                        "Found $foundCount server" + (if (foundCount == 1) "" else "s") +
                            " — still searching…",
                    )
                } else if (foundCount > 0) {
                    StreamsLive.setStatus(
                        sid,
                        "Found $foundCount server" + (if (foundCount == 1) "" else "s") +
                            " — search finished.",
                    )
                } else if (lookupComplete) {
                    StreamsLive.setStatus(sid, noResultNote())
                } else if (problemNote != null) {
                    // Already reported in the catch above; repeated here because a
                    // collector that died later could have overwritten it.
                    StreamsLive.setStatus(sid, problemNote!!)
                } else {
                    StreamsLive.setStatus(
                        sid,
                        "The search took longer than expected — it may still be running.",
                    )
                }
                if (sweepBusy) {
                    app.appScope.launch {
                        val watchDeadline = System.currentTimeMillis() + SWEEP_WATCH_CAP_MS
                        while (StreamsLive.isActive(sid) &&
                            System.currentTimeMillis() < watchDeadline &&
                            vm.backgroundSweepBusy(searchedEpisode)
                        ) {
                            delay(1_000)
                        }
                        val total = StreamsLive.peek(sid).size
                        if (total > 0) {
                            StreamsLive.setStatus(
                                sid,
                                "Found $total server" + (if (total == 1) "" else "s") +
                                    " — search finished.",
                            )
                        } else {
                            StreamsLive.setStatus(sid, noResultNote())
                        }
                        StreamsLive.markDone(sid)
                    }
                } else if (foundCount > 0 && !lookupComplete) {
                    app.appScope.launch {
                        var lastSeen = StreamsLive.flow(sid).value.size
                        var quietSince = System.currentTimeMillis()
                        val watchDeadline = System.currentTimeMillis() + SWEEP_WATCH_CAP_MS
                        while (StreamsLive.isActive(sid) && System.currentTimeMillis() < watchDeadline) {
                            delay(1_500)
                            val nowCount = StreamsLive.flow(sid).value.size
                            if (nowCount != lastSeen) {
                                lastSeen = nowCount
                                quietSince = System.currentTimeMillis()
                                StreamsLive.setStatus(
                                    sid,
                                    "Found $nowCount server" +
                                        (if (nowCount == 1) "" else "s") +
                                        " — still searching…",
                                )
                                continue
                            }
                            if (vm.backgroundSweepBusy(searchedEpisode)) {
                                quietSince = System.currentTimeMillis()
                                continue
                            }
                            if (System.currentTimeMillis() - quietSince >= STREAMS_QUIET_MS) break
                        }
                        val total = StreamsLive.peek(sid).size
                        if (total > 0) {
                            StreamsLive.setStatus(
                                sid,
                                "Found $total server" + (if (total == 1) "" else "s") +
                                    " — search finished.",
                            )
                        } else {
                            StreamsLive.setStatus(sid, noResultNote())
                        }
                        StreamsLive.markDone(sid)
                    }
                } else if (foundCount > 0 || lookupComplete) {
                    StreamsLive.markDone(sid)
                }
            }
        }.also { StreamsLive.registerSearchJob(sid, it) }
    }

    val savedProgressFor: (Episode?) -> Pair<Long, Long>? = { ep ->
        val eid = ep?.id.orEmpty()
        val h = historyForTitle.firstOrNull { it.episodeId == eid }
        var pos = h?.positionMs ?: 0L
        var dur = h?.durationMs ?: 0L
        // Fallback: arrived from History with the position in the nav arg.
        if (h == null && eid == episodeId && startPositionMs > 0L) pos = startPositionMs
        if (pos < WatchProgress.STARTED_MS) null
        else if (WatchProgress.isWatched(pos, dur)) null
        else pos to dur
    }

    // Tap handler: play immediately; the PLAYER owns the "continue from where
    // you left off?" prompt now (it holds the same history and asks in-video),
    // so a tap never silently resumes and never asks twice. The saved position
    // rides along as a hint for the player's prompt.
    val scraperImageMode = remember(providers, livePid) {
        providers.firstOrNull { it.config.id == livePid }?.let {
            it.config.type == ProviderType.UNIVERSAL &&
                com.hikari.app.providers.UniversalScraper.isImageMode(it.config)
        } == true
    }
    var readingScraper by remember { safeStateOf(false) }
    val openScraperReader: (Episode?) -> Unit = { ep ->
        app.appScope.launch {
            readingScraper = true
            try {
                val prov = providers.firstOrNull { it.config.id == livePid }
                val item = MediaItem(
                    providerId = livePid,
                    id = mediaId,
                    title = title,
                    type = type,
                    posterUrl = posterUrl,
                )
                val eps = vm.episodes.value
                val target = ep ?: eps?.sortedWith(compareBy({ it.season }, { it.number }))?.firstOrNull()
                val pages = prov?.getStreams(item, target).orEmpty()
                    .filter { it.url.startsWith("http", true) }
                if (pages.isNotEmpty()) {
                    val key = ScraperImageStore.put(
                        title = item.title,
                        images = pages.map { it.url },
                        referer = target?.id?.takeIf { it.startsWith("http", true) },
                    )
                    Routes.safeNavigate(nav, Routes.scraperReader(key, item.title))
                } else {
                    openStreams(ep, 0L, false)
                }
            } finally {
                readingScraper = false
            }
        }
    }
    val notReleasedYet = tr("Not released yet")
    fun playBlocked(ep: Episode?): Boolean {
        if (!isEpisodeUnaired(ep?.released)) return false
        runCatching {
            // Application context (not the screen's): this lambda must work
            // wherever the episode cards are composed.
            android.widget.Toast.makeText(
                HikariApp.instance.applicationContext,
                notReleasedYet,
                android.widget.Toast.LENGTH_SHORT,
            ).show()
        }
        return true
    }
    val tryPlay: (Episode?) -> Unit = { ep ->
        // Always cancel any in-flight episode prefetch before starting playback
        // so an earlier episode's call can never leak its server into this tap.
        vm.cancelPrefetch()
        com.hikari.app.data.Logs.log(
            "Detail",
            "tryPlay: ${if (ep == null) "movie/unspecified" else "S${ep.season}E${ep.number} id=${ep.id.take(8)} name=${ep.name?.take(20)}"}"
        )
        if (!playBlocked(ep)) {
            if (scraperImageMode) openScraperReader(ep)
            else {
                val saved = savedProgressFor(ep)
                resumeHint = saved
                openStreams(ep, 0L, false)
            }
        }
    }

    val tryDownload: (Episode?) -> Unit = { ep ->
        if (!playBlocked(ep)) {
            if (scraperImageMode) openScraperReader(ep)
            else {
                resumeHint = savedProgressFor(ep)
                openStreams(ep, 0L, true)
            }
        }
    }

    val resumeEp = remember(shownEps, sortedEps, historyForTitle, episodeId) {
        shownEps.firstOrNull { savedProgressFor(it) != null }
            ?: sortedEps.firstOrNull { savedProgressFor(it) != null }
    }

    val detailUnknownVegaKind = m?.type == MediaType.UNKNOWN &&
        m?.providerId?.startsWith("vega|") == true &&
        !episodesLoaded
    val detailIsSeries = m?.type == MediaType.SERIES ||
        detailUnknownVegaKind ||
        (m?.type == MediaType.UNKNOWN && !episodesLoaded) ||
        (episodesFailed && (m?.type == MediaType.SERIES || m?.type == MediaType.UNKNOWN)) ||
        (episodes?.isNotEmpty() == true)
    val detailCanPlay = !detailIsSeries || episodes.isNullOrEmpty()
    val detailBtnEp = if (detailCanPlay) null else (resumeEp
        ?: sortedEps.firstOrNull { !isEpisodeUnaired(it.released) }
        ?: sortedEps.firstOrNull())
    // Poster hold-menu play arrives already wanting playback: fire the primary
    // action ONCE — exactly as if Play was tapped. Movies settle with no
    // episodes (see the view-model) so they fire at once; a series fires the
    // moment its lookup settles with the continue episode (history progress)
    // or the first aired episode. A series whose lookup never settles does
    // NOT sit on the detail page: after a bounded wait it opens the player
    // anyway, and the player resolves episode 1 behind its own title card
    // (see firstEpisodeOrNull) — so hold-play on a series always plays.
    // Unaired picks toast and stop here, like a manual tap.
    var autoplayFired by remember(autoplay) { safeStateOf(false) }
    LaunchedEffect(autoplay, episodesLoaded, detailBtnEp) {
        if (!autoplay || autoplayFired) return@LaunchedEffect
        if (episodesLoaded) {
            autoplayFired = true
            if (!playBlocked(detailBtnEp)) tryPlay(detailBtnEp)
            return@LaunchedEffect
        }
        withTimeoutOrNull(8_000L) { vm.episodesLoaded.first { it } }
        autoplayFired = true
        if (!playBlocked(detailBtnEp)) tryPlay(detailBtnEp)
    }
    LaunchedEffect(episodesLoaded, resumeEp?.id) {
        if (!episodesLoaded || autoplay) return@LaunchedEffect
        val target = resumeEp ?: return@LaunchedEffect
        if (target.id == sortedEps.firstOrNull()?.id) return@LaunchedEffect
        val now = m ?: return@LaunchedEffect
        vm.prefetchEpisode(now, target)
    }
    val detailActionLabel = if (scraperImageMode) I18n.t("Read") else when {
        resumeEp != null ->
            I18n.t("Resume") + if (resumeEp.season > 1)
                " S"+resumeEp.season+" E"+resumeEp.number else " E"+resumeEp.number
        detailBtnEp == null -> I18n.t("Play")
        detailBtnEp.season > 1 -> I18n.t("Play") + " S"+detailBtnEp.season+" E"+detailBtnEp.number
        else -> I18n.t("Play") + " E"+detailBtnEp.number
    }
    val savedItem = remember(m, livePid, mediaId, title, posterUrl, rawType, type) {
        MediaItem(
            providerId = livePid,
            id = mediaId,
            title = m?.title ?: title,
            type = m?.type ?: type,
            posterUrl = m?.posterUrl ?: posterUrl,
            year = m?.year,
            overview = m?.overview,
            genres = m?.genres.orEmpty(),
            backdropUrl = m?.backdropUrl,
            rawType = rawType.ifBlank { m?.rawType.orEmpty() },
        )
    }
    LaunchedEffect(savedItem) { Artwork.prefetch(savedItem); Artwork.retryMiss(savedItem) }
    val isSaved = favorites.any { it.uniqueId == savedItem.uniqueId }
    val savedCategories: Set<String> = filings[savedItem.uniqueId].orEmpty()
    val defaultCategories: Set<String> = when (savedItem.type) {
        MediaType.MOVIE -> setOf(LibraryCategory.MOVIES)
        MediaType.SERIES -> setOf(LibraryCategory.SERIES)
        else -> emptySet()
    }
    val openLibrary: () -> Unit = { librarySheet = true }
    var showDlChoice by remember { safeStateOf(false) }
    var showDlSelect by remember { safeStateOf(false) }
    var showDlServer by remember { safeStateOf(false) }
    // Destination asked once per batch (in-app or phone), with the picked
    // server stashed while it is open — see confirmDlServer below.
    var showDlDest by remember { safeStateOf(false) }
    var dlPendingSrv by remember { safeStateOf<StreamSource?>(null) }
    // Quality asked once per batch (see askBatchQuality): the picked server's
    // own variants, with the destination stashed alongside while open.
    var showDlQuality by remember { safeStateOf(false) }
    var dlQualityOpts by remember { safeStateOf(listOf<Pair<Int, Long>>()) }
    var dlPendingKind by remember { safeStateOf(com.hikari.app.download.DownloadKind.OFFLINE) }
    var showDlAudio by remember { safeStateOf(false) }
    var dlAudioOpts by remember { safeStateOf(listOf<String>()) }
    var dlPendingH by remember { safeStateOf(0) }
    var dlPendingBw by remember { safeStateOf(0L) }
    var dlAudioClaimed by remember { safeStateOf(false) }
    var dlQualityClaimed by remember { safeStateOf(false) }
    var dlChecked by remember { safeStateOf(setOf<String>()) }
   var dlTargets by remember { safeStateOf(listOf<Episode>()) }
    var dlServers by remember { safeStateOf(listOf<StreamSource>()) }
    val dlCache = remember { mutableStateMapOf<String, List<StreamSource>>() }
    fun dlEpKey(ep: Episode): String = ep.id.ifBlank { "s" + ep.season + "e" + ep.number }
    fun normDlName(n: String): String = n.lowercase().trim().substringBefore("|").trim().replace(Regex("\\s*\\(\\d+\\)\\s*$"), "").trim()
    var dlBusy by remember { safeStateOf(false) }
    var dlSearching by remember { safeStateOf(false) }
    var dlLookupJob by remember { safeStateOf<Job?>(null) }
    var dlGen by remember { safeStateOf(0) }
    var dlMsg by remember { safeStateOf<String?>(null) }
    var dlOriginOnly by remember { safeStateOf(false) }
    // Smart batch picker state. [dlSwept] = episodes whose server lookup has
    // finished (so "no server" can be told apart from "not checked yet"),
    // [dlPickAudio]/[dlPickHeight] = the audio / resolution the user filtered
    // the picker by ("" / 0 = any), [dlOnlyFull] = hide servers that are
    // missing some of the selected episodes, [dlAutoFill] = Auto mode: an
    // episode the picked server lacks may come from any other server.
    var dlSwept by remember { safeStateOf(setOf<String>()) }
    var dlPickAudio by remember { safeStateOf("") }
    var dlPickHeight by remember { safeStateOf(0) }
    var dlOnlyFull by remember { safeStateOf(true) }
    var dlAutoFill by remember { safeStateOf(false) }
    // Episodes waiting on the scope question (see showDlScope below).
    var dlScopePending by remember { safeStateOf(listOf<Episode>()) }
    var showDlScope by remember { safeStateOf(false) }
    val batchItem = m ?: savedItem
    val tvEpStills = remember { mutableStateMapOf<Pair<Int, Int>, String>() }
    // Per-episode TMDB title/overview/rating fallback for rows whose
    // provider shipped none (TV cards + phone rows; display only).
    val tvEpMeta = remember { mutableStateMapOf<Pair<Int, Int>, Triple<String?, String?, Double?>>() }
    val tvScreenshots = remember { mutableStateListOf<String>() }
    // Television banner owns the desktop rule: the title's own TMDB
    // backdrops (plural) rotate behind the page; provider art only when
    // TMDB has nothing, and never flashing before TMDB lands.
    val tvBgUrls = remember { mutableStateListOf<String>() }
    var tvBgIndex by remember { safeStateOf(0) }
    // Episode stills feed every layout now, not just TV: the phone rows
    // never got them, which is why every row showed the same poster art.
    // Display only (keyed by season+number with a position fallback) —
    // numbering, order, names and playback never change.
    if (detailIsSeries) {
        LaunchedEffect(m?.uniqueId, sortedEps) {
            tvEpStills.clear()
            tvEpMeta.clear()
            if (sortedEps.isEmpty()) return@LaunchedEffect
            val data = TmdbStills.stillsDataFor(batchItem, sortedEps.map { it.season }.toSet())
            for ((season, ss) in data) {
                for ((num, rec) in ss.byNumber) {
                    if (rec.still?.isNotBlank() == true) tvEpStills[season to num] = rec.still
                    if (rec.name != null || rec.overview != null || rec.rating != null) {
                        tvEpMeta[season to num] = Triple(rec.name, rec.overview, rec.rating)
                    }
                }
            }
            val bySeason = sortedEps.groupBy { it.season }
            for ((season, eps) in bySeason) {
                val ordered = data[season]?.ordered ?: continue
                eps.forEachIndexed { idx, ep ->
                    val key = season to ep.number
                    val rec = ordered.getOrNull(idx)
                    if (!tvEpStills.containsKey(key)) {
                        rec?.still?.takeIf { it.isNotBlank() }?.let { tvEpStills[key] = it }
                    }
                    if (!tvEpMeta.containsKey(key) && (rec?.name != null || rec?.overview != null || rec?.rating != null)) {
                        tvEpMeta[key] = Triple(rec?.name, rec?.overview, rec?.rating)
                    }
                }
            }
        }
    }
    // Television-only dressing below: rotating backdrops and screenshots.
    if (isTvLayout) {
        LaunchedEffect(m?.uniqueId) {
            tvBgUrls.clear()
            tvBgIndex = 0
            val item = batchItem ?: return@LaunchedEffect
            Artwork.retryMiss(item)
            tvBgUrls.addAll(TmdbScreenshots.backdropsFor(item))
        }
        LaunchedEffect(m?.uniqueId, tvBgUrls.size) {
            // Banner rotation, every 2s: the title's backdrops crossfade
            // behind the page while it is read.
            while (tvBgUrls.size > 1) {
                delay(2_000L)
                tvBgIndex = (tvBgIndex + 1) % tvBgUrls.size
            }
        }
        // Screenshots ride the same title trigger, not the episode list: a
        // movie has no seasons but still gets its strip.
        LaunchedEffect(m?.uniqueId) {
            tvScreenshots.clear()
            val item = batchItem ?: return@LaunchedEffect
            tvScreenshots.addAll(TmdbScreenshots.backdropsFor(item))
        }
    }
    fun dlLabel(e: Episode): String {
        val base = if (e.season > 1) "S" + e.season + " E" + e.number else "E" + e.number
        val nm = e.name?.trim().orEmpty()
        return if (nm.isBlank()) base else base + " - " + nm.take(60)
    }
    fun cancelDlLookup() {
        dlLookupJob?.cancel()
        dlLookupJob = null
        dlGen++
        dlSearching = false
        dlBusy = false
        dlMsg = null
    }
    fun resolveFirstServer(eps: List<Episode>, originOnly: Boolean) {
        if (eps.isEmpty() || dlBusy) return
        dlLookupJob?.cancel()
        dlTargets = eps
        dlCache.clear()
        dlSwept = emptySet()
        dlPickAudio = ""
        dlPickHeight = 0
        dlOnlyFull = true
        dlAutoFill = false
        dlOriginOnly = originOnly
        val gen = dlGen + 1
        dlGen = gen
        // Same downloadable rule the sweep filters by (see serversForBatch).
        fun dlOk(s: StreamSource) = BatchServerPlanner.isDownloadable(s)
        val seen = LinkedHashSet<String>()
        val union = ArrayList<StreamSource>()
        dlServers = emptyList()
        dlMsg = "Finding servers (1/" + eps.size + ")\u2026"
        dlBusy = false
        dlSearching = true
        showDlChoice = false
        showDlSelect = false
        showDlServer = true
        fun publishLive(servers: List<StreamSource>) {
            if (gen != dlGen) return
            synchronized(union) {
                var changed = false
                for (s in servers) {
                    // The picker lists only what can actually download (same rule
                    // the sweep filters by): a torrent, external or blank-URL row
                    // used to sit in the picker and then toast "No downloadable
                    // server found" the moment it was picked.
                    if (!dlOk(s)) continue
                    // One row per server, not one row per episode carrying it:
                    // the same mirror repeats across episodes with a different
                    // URL, and printing it N times is what made a small sweep
                    // look like dozens of rows.
                    if (seen.add(s.providerId + "|" + s.name)) {
                        union.add(s)
                        changed = true
                    }
                }
                if (changed) {
                    dlServers = ArrayList(union)
                    dlMsg = "Found " + union.size + " server" + (if (union.size == 1) "" else "s") + " \u2014 still searching\u2026"
                }
            }
        }
        var job: Job? = null
        job = scope.launch {
            try {
                // Server-first, all episodes at once: every selected episode runs
                // its own lookup simultaneously, and the instant ANY episode
                // reveals a server, that server is resolved for every OTHER
                // episode too — one targeted call per (episode, provider).
                // Server rows therefore complete with all episodes together
                // instead of "1 of 3 — missing E2–3" while each episode
                // re-discovers the same mirrors on its own. Episodes whose
                // servers live outside everything discovered still get their
                // own full lookup afterwards (phase 2, all-extensions only).
                val slots = kotlinx.coroutines.sync.Semaphore(3)
                val ioGate = kotlinx.coroutines.sync.Semaphore(8)
                val mutex = kotlinx.coroutines.sync.Mutex()
                val filled = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()
                var fillScope: kotlinx.coroutines.CoroutineScope? = null
                // Resolves [servers]' providers for every selected episode
                // except the one they came from. Launched as children of the
                // sweep scope, so the sweep only finishes once every fill has
                // landed (or died); [filled] keeps two episodes revealing the
                // same provider from doubling the work.
                fun pumpFills(foundEpKey: String, servers: List<StreamSource>, all: List<Episode>) {
                    val fs = fillScope ?: return
                    if (gen != dlGen || servers.isEmpty()) return
                    for (ep in all) {
                        val ek = dlEpKey(ep)
                        if (ek == foundEpKey) continue
                        for (s in servers) {
                            if (!filled.add(ek + "|" + s.providerId)) continue
                            fs.launch {
                                ioGate.withPermit {
                                    if (gen != dlGen) return@launch
                                    val got = runCatching {
                                        vm.batchProviderStreams(s.providerId, batchItem, ep)
                                    }.getOrDefault(emptyList())
                                    if (gen != dlGen) return@launch
                                    val fresh = got.filter { dlOk(it) }
                                    if (fresh.isEmpty()) return@launch
                                    mutex.withLock {
                                        if (gen != dlGen) return@withLock
                                        val have = dlCache[ek].orEmpty()
                                        val seenKeys = have.map { BatchServerPlanner.serverKey(it) }.toHashSet()
                                        val merged = ArrayList(have)
                                        var grew = false
                                        for (x in fresh) {
                                            if (seenKeys.add(BatchServerPlanner.serverKey(x))) {
                                                merged.add(x)
                                                grew = true
                                            }
                                        }
                                        if (grew) {
                                            dlCache[ek] = merged
                                            publishLive(merged)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                suspend fun lookupEp(ep: Episode, all: List<Episode>, origin: Boolean): List<StreamSource> {
                    if (gen != dlGen) return emptyList()
                    val epKey = dlEpKey(ep)
                    mutex.withLock {
                        if (union.isEmpty()) {
                            dlMsg = "Finding servers (" + (dlSwept.size + 1) + "/" + eps.size + ")\u2026"
                        }
                    }
                    val servers = runCatching {
                        vm.serversForBatch(batchItem, ep, origin, onServers = { prog ->
                            if (gen == dlGen) dlCache[epKey] = prog
                            pumpFills(epKey, prog, all)
                            withContext(Dispatchers.Main) { publishLive(prog) }
                        })
                    }.getOrDefault(emptyList())
                    if (gen != dlGen) return emptyList()
                    mutex.withLock {
                        if (gen != dlGen) return@withLock
                        if (servers.isNotEmpty()) {
                            dlCache[epKey] = servers
                            pumpFills(epKey, servers, all)
                        }
                        publishLive(servers)
                        dlSwept = dlSwept + epKey
                    }
                    return servers
                }
                suspend fun sweep(list: List<Episode>, useOrigin: Boolean) {
                    if (list.isEmpty() || gen != dlGen) return
                    kotlinx.coroutines.supervisorScope {
                        fillScope = this
                        list.map { ep ->
                            async {
                                slots.withPermit { lookupEp(ep, list, useOrigin) }
                            }
                        }.awaitAll()
                        // Exiting waits for every fill child pumpFills launched.
                    }
                    fillScope = null
                    if (gen != dlGen) return
                    if (!useOrigin) {
                        val gaps = list.filter { dlCache[dlEpKey(it)].isNullOrEmpty() }
                        if (gaps.isNotEmpty()) {
                            dlMsg = "Looking for " + gaps.size + " missing episode" +
                                (if (gaps.size == 1) "" else "s") + " on other servers\u2026"
                            kotlinx.coroutines.supervisorScope {
                                gaps.map { ep ->
                                    async { slots.withPermit { lookupEp(ep, gaps, useOrigin) } }
                                }.awaitAll()
                            }
                        }
                    }
                    if (gen != dlGen) return
                }
                sweep(eps, originOnly)
                if (gen != dlGen) return@launch
                if (union.isEmpty() && originOnly) {
                    dlOriginOnly = false
                    dlMsg = "This extension has nothing \u2014 searching all extensions\u2026"
                    dlSwept = emptySet()
                    sweep(eps, false)
                } else if (originOnly) {
                    // The origin answered for SOME episodes but not all (the
                    // "E17 has no server" case): look for just the gaps on
                    // every other extension, so a missing episode is filled
                    // from wherever it exists instead of failing at queue time.
                    val gaps = eps.filter { dlCache[dlEpKey(it)].isNullOrEmpty() }
                    if (gaps.isNotEmpty()) {
                        dlMsg = "Looking for " + gaps.size + " missing episode" + (if (gaps.size == 1) "" else "s") + " on other extensions\u2026"
                        sweep(gaps, false)
                    }
                }
                if (gen != dlGen) return@launch
                if (union.isEmpty()) {
                    dlMsg = null
                    showDlServer = false
                    runCatching { android.widget.Toast.makeText(context, "No downloadable server found.", android.widget.Toast.LENGTH_SHORT).show() }
                } else {
                    dlMsg = null
                    dlServers = ArrayList(union)
                }
            } finally {
                if (dlLookupJob === job) dlLookupJob = null
                if (gen == dlGen) {
                    dlSearching = false
                    dlBusy = false
                    if (!showDlServer) dlMsg = null
                }
            }
        }
        dlLookupJob = job
    }
    fun confirmDlServer(srv: StreamSource, auto: Boolean = false) {
        if (dlBusy) return
        // Auto = an episode the picked server lacks may come from ANY other
        // server. With an audio filter active the language is locked instead,
        // so a Hindi batch never silently turns English.
        dlAutoFill = auto && dlPickAudio.isBlank()
        dlLookupJob?.cancel()
        dlLookupJob = null
        dlGen++
        dlSearching = false
        dlMsg = null
        dlBusy = false
        showDlServer = false
        if (dlTargets.isEmpty()) return
        dlPendingSrv = srv
        showDlDest = true
    }
   fun matchDlServer(servers: List<StreamSource>, srv: StreamSource): StreamSource? {
        val usable = servers.filter { s -> !s.isTorrent && !s.externalUrl && s.ytId.isNullOrBlank() && s.url.startsWith("http", ignoreCase = true) }
        if (usable.isEmpty()) return null
        return usable.firstOrNull { it.name == srv.name && it.providerId == srv.providerId }
            ?: usable.firstOrNull { it.providerId == srv.providerId }
            ?: usable.firstOrNull { it.name == srv.name }
            ?: usable.firstOrNull { normDlName(it.name) == normDlName(srv.name) }
            ?: usable[0]
    }
    fun startBatchDownload(srv: StreamSource, kind: com.hikari.app.download.DownloadKind, preferredHeight: Int, preferredBandwidth: Long, preferredAudio: String = "") {
        showDlDest = false
        showDlAudio = false
        val eps = dlTargets
        if (eps.isEmpty()) return
        // Auto mode may swap the audio language for an episode the picked
        // server lacks; otherwise the language is locked (see bestForEpisode).
        val strictAudio = !dlAutoFill
        fun epTag(ep: Episode): String =
            if (ep.season > 1) "S" + ep.season + " E" + ep.number else "E" + ep.number
        runCatching { android.widget.Toast.makeText(context, "Queueing " + eps.size + " episodes\u2026 see Downloads to manage them.", android.widget.Toast.LENGTH_SHORT).show() }
        // Episodes whose servers are already known go first, so one episode
        // with no server can never hold up the ones that have one. (Stable
        // sort: the original order is kept inside each group.)
        val ordered = eps.sortedBy { if (dlCache[dlEpKey(it)].isNullOrEmpty()) 1 else 0 }
        scope.launch {
            dlBusy = true
            var done = 0
            val failedEps = ArrayList<Pair<Int, Int>>()
            val swappedEps = ArrayList<Pair<Int, Int>>()
            try {
                for (ep in ordered) {
                    // The picker's own answers first: reuse the cached per-episode
                    // servers so a picked entry can never miss just because the
                    // second search timed out.
                    val epCacheKey = dlEpKey(ep)
                    var servers = dlCache[epCacheKey]?.filter { s -> BatchServerPlanner.isDownloadable(s) }.orEmpty()
                    // An episode the picker already searched (and found nothing
                    // for) is not searched again: the picker told the user it
                    // is unavailable, and a second 100 s sweep per missing
                    // episode is what used to stall the whole queue. Only an
                    // episode the picker never reached (search stopped early)
                    // pays for a fresh lookup, with the same fallbacks.
                    if (servers.isEmpty() && epCacheKey !in dlSwept) {
                        servers = runCatching { vm.serversForBatch(batchItem, ep, dlOriginOnly) }.getOrDefault(emptyList())
                        if (servers.isEmpty()) {
                            runCatching { delay(1500L) }
                            servers = runCatching { vm.serversForBatch(batchItem, ep, dlOriginOnly) }.getOrDefault(emptyList())
                        }
                        if (servers.isEmpty() && dlOriginOnly) {
                            // Origin-only scope found nothing for this episode: fall
                            // back to the all-extensions sweep before giving up, so
                            // one missing title doesn't sink the batch.
                            runCatching { com.hikari.app.data.Logs.log("Download", "batch origin-only empty \u2014 sweeping all extensions") }
                            servers = runCatching { vm.serversForBatch(batchItem, ep, false) }.getOrDefault(emptyList())
                        }
                        if (servers.isNotEmpty()) dlCache[epCacheKey] = servers
                    }
                    if (servers.isEmpty()) {
                        failedEps.add(ep.season to ep.number)
                        continue
                    }
                    // Strict per-episode match: same server, then same-named
                    // mirror, then another server with the SAME audio. Never a
                    // random server (that was the silent Hindi -> English swap).
                    val src = BatchServerPlanner.bestForEpisode(servers, srv, strictAudio)
                    if (src == null) {
                        failedEps.add(ep.season to ep.number)
                        continue
                    }
                    if (!BatchServerPlanner.sameServer(src, srv)) swappedEps.add(ep.season to ep.number)
                    val label = epTag(ep)
                    val epKey = ep.id.ifBlank { "s" + ep.season + "e" + ep.number }
                    val task = com.hikari.app.download.DownloadTask(
                        id = com.hikari.app.download.DownloadTask.idFor(batchItem.providerId.ifBlank { "detail" }, batchItem.id, epKey, kind),
                        title = batchItem.title.ifBlank { "Video" },
                        episodeLabel = label,
                        poster = batchItem.posterUrl,
                        providerId = batchItem.providerId,
                        mediaId = batchItem.id,
                        episodeId = ep.id,
                        sourceName = src.name,
                        url = src.url,
                        headers = src.headers,
                        isM3u8 = src.isM3u8 || src.url.substringBefore("?").lowercase().contains(".m3u8"),
                        subtitles = src.subtitles,
                        preferredHeight = preferredHeight,
                        preferredBandwidth = preferredBandwidth,
                        preferredAudio = preferredAudio,
                        kind = kind,
                        status = com.hikari.app.download.DownloadStatus.QUEUED,
                        createdAt = System.currentTimeMillis()
                    )
                    // enqueue() posts to its own scope and never throws
                    // synchronously, so the count is gated on the handover -
                    // and every skip is named, never silent.
                    if (runCatching { com.hikari.app.download.DownloadsRepository.enqueue(context, task) }.isSuccess) done++
                    else failedEps.add(ep.season to ep.number)
                }
            } finally {
                dlBusy = false
            }
            val failedTxt = BatchServerPlanner.compactEpisodes(failedEps)
            val swappedTxt = BatchServerPlanner.compactEpisodes(swappedEps)
            runCatching {
                android.widget.Toast.makeText(
                    context,
                    when {
                        done == 0 ->
                            "No episodes could be queued" + (if (failedEps.isNotEmpty()) " \u2014 no matching server for " + failedTxt + "." else ".")
                        failedEps.isEmpty() && swappedEps.isEmpty() ->
                            "Queued " + done + " download" + (if (done == 1) "" else "s") + " from " + srv.name + " \u2014 see Downloads."
                        else -> {
                            var m = "Queued " + done + " of " + eps.size
                            if (swappedEps.isNotEmpty()) m += " (" + swappedTxt + " from another server)"
                            if (failedEps.isNotEmpty()) m += " \u2014 not available: " + failedTxt
                            "$m."
                        }
                    },
                    android.widget.Toast.LENGTH_LONG
                ).show()
            }
        }
    }
    fun askBatchQuality(srv: StreamSource, kind: com.hikari.app.download.DownloadKind) {
        showDlDest = false
        if (srv.url.isBlank() || dlTargets.isEmpty()) {
            runCatching { android.widget.Toast.makeText(context, "No downloadable server found.", android.widget.Toast.LENGTH_SHORT).show() }
            return
        }
        val src = srv
        scope.launch {
            val isHls = src.isM3u8 || src.url.substringBefore("?").lowercase().contains(".m3u8")
            if (!isHls) {
                startBatchDownload(srv, kind, 0, 0L)
                return@launch
            }
            val quals = runCatching {
                com.hikari.app.download.DownloadEngine.hlsQualities(src.url, src.headers)
            }.getOrDefault(emptyList())
            if (quals.size <= 1) {
                startBatchDownload(srv, kind, 0, 0L)
                return@launch
            }
            dlPendingSrv = srv
            dlPendingKind = kind
            dlQualityOpts = quals
            dlQualityClaimed = false
            showDlQuality = true
        }
    }
    // The third once-per-batch question (destination was first, quality
    // second): the picked server's own audio renditions off the first
    // episode — "English", "Hindi", the playlist's own default first. One
    // answer rides every episode; an episode whose playlist lacks the named
    // rendition falls back to its own first audio (see preferredAudio), so a
    // mixed batch never fails on this question. A single-audio source skips
    // the question and goes straight in at the default.
    fun askBatchAudio(srv: StreamSource, kind: com.hikari.app.download.DownloadKind, h: Int, bw: Long) {
        if (srv.url.isBlank() || dlTargets.isEmpty()) {
            runCatching { android.widget.Toast.makeText(context, "No downloadable server found.", android.widget.Toast.LENGTH_SHORT).show() }
            return
        }
        val src = srv
        scope.launch {
            val audios = if (src.isM3u8 || src.url.substringBefore("?").lowercase().contains(".m3u8")) {
                runCatching {
                    com.hikari.app.download.DownloadEngine.hlsAudios(src.url, src.headers)
                }.getOrDefault(emptyList())
            } else emptyList()
            if (audios.size <= 1) {
                startBatchDownload(srv, kind, h, bw, "")
                return@launch
            }
            dlPendingSrv = srv
            dlPendingKind = kind
            dlPendingH = h
            dlPendingBw = bw
            dlAudioOpts = audios
            dlAudioClaimed = false
            showDlAudio = true
        }
    }
    val openDlChoice: () -> Unit = {
        if (batchItem.type == MediaType.SERIES && sortedEps.size > 1) showDlChoice = true
        else tryDownload(detailBtnEp)
    }
    if (showDlChoice) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { cancelDlLookup(); showDlChoice = false },
            shape = if (com.hikari.app.ui.theme.isExpressiveUi()) RoundedCornerShape(28.dp) else androidx.compose.material3.AlertDialogDefaults.shape,
            containerColor = if (com.hikari.app.ui.theme.isExpressiveUi()) MaterialTheme.colorScheme.surfaceContainerLow else androidx.compose.material3.AlertDialogDefaults.containerColor,
            title = { androidx.compose.material3.Text("Download episodes") },
            text = {
                Column(Modifier.fillMaxWidth()) {
                    androidx.compose.material3.Text(sortedEps.size.toString() + " episodes. Pick specific ones or grab everything from one server.")
                    val msg = dlMsg
                    if (msg != null) {
                        Spacer(Modifier.height(6.dp))
                        androidx.compose.material3.Text(msg, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(2.dp))
                        androidx.compose.material3.TextButton(onClick = { cancelDlLookup() }) {
                            androidx.compose.material3.Text("Cancel search")
                        }
                    }
                }
            },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = { dlChecked = sortedEps.map { it.id }.toSet(); showDlChoice = false; showDlSelect = true }) { androidx.compose.material3.Text("Select episodes") }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(
                    onClick = {
                        dlScopePending = sortedEps.toList()
                        showDlChoice = false
                        showDlScope = true
                    },
                    enabled = !dlBusy
                ) { androidx.compose.material3.Text("Download all") }
            }
        )
    }
    if (showDlSelect) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { cancelDlLookup(); showDlSelect = false },
            shape = if (com.hikari.app.ui.theme.isExpressiveUi()) RoundedCornerShape(28.dp) else androidx.compose.material3.AlertDialogDefaults.shape,
            containerColor = if (com.hikari.app.ui.theme.isExpressiveUi()) MaterialTheme.colorScheme.surfaceContainerLow else androidx.compose.material3.AlertDialogDefaults.containerColor,
            title = { androidx.compose.material3.Text("Select episodes") },
            text = {
                Column(Modifier.heightIn(max = 420.dp)) {
                    val msg = dlMsg
                    if (msg != null) {
                        androidx.compose.material3.Text(msg, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        androidx.compose.material3.TextButton(onClick = { cancelDlLookup() }) {
                            androidx.compose.material3.Text("Cancel search")
                        }
                        Spacer(Modifier.height(4.dp))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        androidx.compose.material3.TextButton(onClick = { dlChecked = sortedEps.map { it.id }.toSet() }) { androidx.compose.material3.Text("All") }
                        androidx.compose.material3.TextButton(onClick = { dlChecked = emptySet() }) { androidx.compose.material3.Text("None") }
                    }
                    LazyColumn(Modifier.fillMaxWidth()) {
                        items(sortedEps, key = { it.id }) { ep ->
                            val on = dlChecked.contains(ep.id)
                            Row(Modifier.fillMaxWidth().clickable { dlChecked = if (on) dlChecked - ep.id else dlChecked + ep.id }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                androidx.compose.material3.Checkbox(checked = on, onCheckedChange = { c -> dlChecked = if (c) dlChecked + ep.id else dlChecked - ep.id })
                                Spacer(Modifier.width(8.dp))
                                androidx.compose.material3.Text(dlLabel(ep), maxLines = 2)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                androidx.compose.material3.TextButton(
                    onClick = {
                        val picked = sortedEps.filter { dlChecked.contains(it.id) }
                        if (picked.isEmpty()) {
                            runCatching { android.widget.Toast.makeText(context, "Select at least one episode.", android.widget.Toast.LENGTH_SHORT).show() }
                        } else {
                            showDlSelect = false
                            dlScopePending = picked
                            showDlScope = true
                        }
                    },
                    enabled = !dlBusy && dlChecked.isNotEmpty()
                ) { androidx.compose.material3.Text("Download (" + dlChecked.size + ")") }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { cancelDlLookup(); showDlSelect = false }) { androidx.compose.material3.Text("Cancel") }
            }
        )
    }
    // The scope question (asked once per batch, before the search): the same
    // choice playback offers — this extension, or every installed extension
    // like the player's own server list. The single download shows "so many
    // servers" because it rides playback's all-extension sweep; the batch
    // used to ask only the title's own extension and reported none.
    if (showDlScope) {
        ChoiceDialog(
            title = tr("Search servers in"),
            items = listOf(
                ChoiceItem(
                    key = "all",
                    label = tr("All extensions"),
                    supporting = tr("Every installed source, like playback"),
                ),
                ChoiceItem(
                    key = "origin",
                    label = tr("This extension"),
                    supporting = tr("Only the extension this title was opened from"),
                ),
            ),
            selectedKey = "all",
            onPick = { key ->
                showDlScope = false
                resolveFirstServer(dlScopePending, key == "origin")
            },
            onDismiss = { showDlScope = false },
        )
    }
    if (showDlServer) {
        // Television wears the desktop dialog language (elevated black box,
        // 12dp corners, white/muted text); the phone keeps its own dialog.
        val tvDl = com.hikari.app.tv.TvMode.current()
        androidx.compose.material3.AlertDialog(
            onDismissRequest = {
                if (!dlBusy) {
                    cancelDlLookup()
                    showDlServer = false
                }
            },
            shape = when {
                tvDl -> RoundedCornerShape(com.hikari.app.tv.TvDesktop.CornerLarge)
                com.hikari.app.ui.theme.isExpressiveUi() -> RoundedCornerShape(28.dp)
                else -> androidx.compose.material3.AlertDialogDefaults.shape
            },
            containerColor = when {
                tvDl -> com.hikari.app.tv.TvDesktop.SurfaceElevated
                com.hikari.app.ui.theme.isExpressiveUi() -> MaterialTheme.colorScheme.surfaceContainerLow
                else -> androidx.compose.material3.AlertDialogDefaults.containerColor
            },
            title = {
                androidx.compose.material3.Text(
                    "Pick audio & server (" + dlTargets.size + " episodes)",
                    color = if (tvDl) com.hikari.app.tv.TvDesktop.TextPrimary
                    else androidx.compose.material3.AlertDialogDefaults.titleContentColor,
                )
            },
            text = {
                // Everything below is derived from the per-episode cache the
                // sweep fills, so it updates live while the search runs: which
                // servers exist, for WHICH of the selected episodes, and which
                // audio / resolution choices are on offer.
                val epKeys = dlTargets.map { dlEpKey(it) }
                val allFl = BatchServerPlanner.buildFlavours(epKeys, dlCache)
                val audioOpts = allFl.map { it.audio }.filter { it.isNotBlank() }.distinct()
                val heightOpts = allFl.map { it.height }.filter { it > 0 }.distinct().sortedDescending()
                val scoped = BatchServerPlanner.filter(allFl, dlPickAudio, dlPickHeight)
                val fullFl = scoped.filter { it.covered.size == epKeys.size }
                val shown = if (dlOnlyFull && fullFl.isNotEmpty()) fullFl else scoped
                val availKeys = BatchServerPlanner.availableEpisodes(scoped)
                val availEps = dlTargets.filter { dlEpKey(it) in availKeys }
                val missingEps = dlTargets.filter { dlEpKey(it) in dlSwept && dlEpKey(it) !in availKeys }
                val uncheckedEps = dlTargets.filter { dlEpKey(it) !in dlSwept }
                val mutedColor = if (tvDl) com.hikari.app.tv.TvDesktop.TextMuted
                else MaterialTheme.colorScheme.onSurfaceVariant
                val primaryColor = if (tvDl) com.hikari.app.tv.TvDesktop.TextPrimary
                else MaterialTheme.colorScheme.primary
                fun pairs(l: List<Episode>) = l.map { it.season to it.number }
                Column(Modifier.heightIn(max = 460.dp).fillMaxWidth()) {
                    if (dlSearching) {
                        val dm = dlMsg
                        androidx.compose.material3.Text(
                            if (dm != null && (dm.startsWith("Looking") || dm.startsWith("This extension"))) dm
                            else "Checking episodes " + dlSwept.size + "/" + epKeys.size + " \u2014 " +
                                allFl.size + " server" + (if (allFl.size == 1) "" else "s") + " so far\u2026",
                            style = MaterialTheme.typography.bodySmall,
                            color = primaryColor,
                        )
                        if (allFl.isNotEmpty()) {
                            androidx.compose.material3.TextButton(onClick = { cancelDlLookup() }) {
                                androidx.compose.material3.Text("Stop search")
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                    }
                    // 1) Audio first, then resolution: the list below only
                    //    shows servers (and episodes) that match.
                    if (audioOpts.size > 1) {
                        androidx.compose.material3.Text("Audio", style = MaterialTheme.typography.labelSmall, color = mutedColor)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            item {
                                androidx.compose.material3.FilterChip(
                                    selected = dlPickAudio.isBlank(),
                                    onClick = { dlPickAudio = "" },
                                    label = { androidx.compose.material3.Text("Any") },
                                )
                            }
                            items(audioOpts, key = { "a|" + it }) { a ->
                                androidx.compose.material3.FilterChip(
                                    selected = dlPickAudio.equals(a, ignoreCase = true),
                                    onClick = { dlPickAudio = if (dlPickAudio.equals(a, ignoreCase = true)) "" else a },
                                    label = { androidx.compose.material3.Text(a) },
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                    }
                    if (heightOpts.size > 1) {
                        androidx.compose.material3.Text("Quality", style = MaterialTheme.typography.labelSmall, color = mutedColor)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            item {
                                androidx.compose.material3.FilterChip(
                                    selected = dlPickHeight <= 0,
                                    onClick = { dlPickHeight = 0 },
                                    label = { androidx.compose.material3.Text("Any") },
                                )
                            }
                            items(heightOpts, key = { "h|" + it }) { h ->
                                androidx.compose.material3.FilterChip(
                                    selected = dlPickHeight == h,
                                    onClick = { dlPickHeight = if (dlPickHeight == h) 0 else h },
                                    label = { androidx.compose.material3.Text(if (h >= 2160) "4K" else h.toString() + "p") },
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                    }
                    // 2) Which episodes this audio / quality can actually
                    //    deliver - told BEFORE anything is queued.
                    if (allFl.isNotEmpty()) {
                        if (availEps.isNotEmpty()) {
                            androidx.compose.material3.Text(
                                "Available (" + availEps.size + "): " + BatchServerPlanner.compactEpisodes(pairs(availEps)),
                                style = MaterialTheme.typography.bodySmall,
                                color = primaryColor,
                            )
                        }
                        if (missingEps.isNotEmpty()) {
                            androidx.compose.material3.Text(
                                "Not available (" + missingEps.size + "): " + BatchServerPlanner.compactEpisodes(pairs(missingEps)),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                        if (!dlSearching && uncheckedEps.isNotEmpty()) {
                            androidx.compose.material3.Text(
                                "Not checked (" + uncheckedEps.size + "): " + BatchServerPlanner.compactEpisodes(pairs(uncheckedEps)) + " \u2014 looked up when queueing",
                                style = MaterialTheme.typography.bodySmall,
                                color = mutedColor,
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                    }
                    if (!dlSearching && allFl.isNotEmpty() && scoped.isEmpty()) {
                        androidx.compose.material3.Text(
                            "No server matches this audio / quality \u2014 change the filter above.",
                            style = MaterialTheme.typography.bodySmall,
                            color = mutedColor,
                        )
                    } else if (!dlSearching && scoped.isNotEmpty() && fullFl.isEmpty()) {
                        androidx.compose.material3.Text(
                            "No single server has every episode. Auto fills the gaps from other servers.",
                            style = MaterialTheme.typography.bodySmall,
                            color = mutedColor,
                        )
                    } else if (fullFl.isNotEmpty() && scoped.size > fullFl.size) {
                        androidx.compose.material3.TextButton(onClick = { dlOnlyFull = !dlOnlyFull }) {
                            androidx.compose.material3.Text(
                                if (dlOnlyFull) "Show servers missing episodes (" + (scoped.size - fullFl.size) + ")"
                                else "Only servers with all episodes"
                            )
                        }
                    }
                    LazyColumn(Modifier.heightIn(max = 340.dp).fillMaxWidth()) {
                        // 3) Auto: the best-covering server first, and any
                        //    episode it lacks comes from another available
                        //    server - one tap, no per-episode failures.
                        if (shown.isNotEmpty()) {
                            item(key = "auto") {
                                val top = shown.first()
                                Column(
                                    Modifier.fillMaxWidth()
                                        .clickable(enabled = !dlBusy) { confirmDlServer(top.sample, auto = true) }
                                        .padding(vertical = 8.dp)
                                ) {
                                    androidx.compose.material3.Text(
                                        "Auto \u2014 best server for each episode",
                                        maxLines = 1,
                                        fontWeight = FontWeight.SemiBold,
                                        color = primaryColor,
                                    )
                                    androidx.compose.material3.Text(
                                        (if (dlPickAudio.isNotBlank()) dlPickAudio + " audio \u00b7 " else "") +
                                            "starts with " + top.sample.name,
                                        maxLines = 2,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = mutedColor,
                                    )
                                }
                            }
                        }
                        items(shown, key = { it.key }) { f ->
                            val srv = f.sample
                            val missing = epKeys.size - f.covered.size
                            Column(Modifier.fillMaxWidth().clickable(enabled = !dlBusy) { confirmDlServer(srv) }.padding(vertical = 8.dp)) {
                                androidx.compose.material3.Text(
                                    srv.name,
                                    maxLines = 1,
                                    color = if (tvDl) com.hikari.app.tv.TvDesktop.TextPrimary else Color.Unspecified,
                                )
                                val sub = listOf(srv.providerName, srv.details).filter { it.isNotBlank() }.joinToString(" - ")
                                if (sub.isNotBlank()) androidx.compose.material3.Text(
                                    sub,
                                    maxLines = 1,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = mutedColor,
                                )
                                androidx.compose.material3.Text(
                                    if (missing <= 0) "All " + epKeys.size + " episodes"
                                    else f.covered.size.toString() + " of " + epKeys.size + " episodes \u2014 missing " +
                                        BatchServerPlanner.compactEpisodes(pairs(dlTargets.filter { dlEpKey(it) !in f.covered })),
                                    maxLines = 2,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (missing <= 0) primaryColor else mutedColor,
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                androidx.compose.material3.TextButton(
                    onClick = {
                        cancelDlLookup()
                        showDlServer = false
                    },
                    enabled = !dlBusy
                ) {
                    androidx.compose.material3.Text(if (dlSearching) "Stop and close" else "Cancel")
                }
            }
        )
    }
    if (showDlDest) {
        val pending = dlPendingSrv
        ChoiceDialog(
            title = tr("Download"),
            items = listOf(
                ChoiceItem(
                    key = "hikari",
                    label = tr("In Hikari"),
                    supporting = tr("Kept offline inside the app"),
                ),
                ChoiceItem(
                    key = "phone",
                    label = tr("Phone storage"),
                    supporting = tr("Saved to your device's Downloads folder"),
                ),
            ),
            selectedKey = null,
            onPick = { key ->
                if (pending != null) {
                    askBatchQuality(
                        pending,
                        if (key == "phone") com.hikari.app.download.DownloadKind.EXPORT
                        else com.hikari.app.download.DownloadKind.OFFLINE,
                    )
                } else {
                    showDlDest = false
                }
            },
            onDismiss = { showDlDest = false },
        )
    }
    if (showDlQuality) {
        val pending = dlPendingSrv
        ChoiceDialog(
            title = tr("Choose quality"),
            items = buildList {
                add(
                    ChoiceItem(
                        key = "best",
                        label = tr("Highest quality"),
                        supporting = tr("The best this server offers"),
                    )
                )
                dlQualityOpts.forEachIndexed { index, q ->
                    add(
                        ChoiceItem(
                            key = "q$index",
                            label = if (q.first > 0) q.first.toString() + "p" else tr("Default quality"),
                        )
                    )
                }
            },
            selectedKey = "best",
            onPick = { key ->
                showDlQuality = false
                dlQualityClaimed = true
                if (pending != null) {
                    val q = key.removePrefix("q").toIntOrNull()?.let { dlQualityOpts.getOrNull(it) }
                    askBatchAudio(pending, dlPendingKind, q?.first ?: 0, q?.second ?: 0L)
                }
            },
            onDismiss = {
                showDlQuality = false
                if (pending != null && !dlQualityClaimed) {
                    scope.launch {
                        delay(150)
                        if (!dlQualityClaimed && pending != null) {
                            dlQualityClaimed = true
                            askBatchAudio(pending, dlPendingKind, 0, 0L)
                        }
                    }
                }
            },
        )
    }
    if (showDlAudio) {
        val pending = dlPendingSrv
        ChoiceDialog(
            title = tr("Choose audio"),
            items = buildList {
                add(
                    ChoiceItem(
                        key = "orig",
                        label = tr("Original audio"),
                        supporting = tr("The server's own default track"),
                    )
                )
                dlAudioOpts.forEachIndexed { index, a ->
                    add(
                        ChoiceItem(
                            key = "a$index",
                            label = a,
                        )
                    )
                }
            },
            selectedKey = "orig",
            onPick = { key ->
                // Backing out picks the default track: the batch still runs
                // rather than dying on a dismissed sheet.
                showDlAudio = false
                dlAudioClaimed = true
                if (pending != null) {
                    val a = key.removePrefix("a").toIntOrNull()?.let { dlAudioOpts.getOrNull(it) } ?: ""
                    startBatchDownload(pending, dlPendingKind, dlPendingH, dlPendingBw, a)
                }
            },
            onDismiss = {
                showDlAudio = false
                if (pending != null && !dlAudioClaimed) {
                    scope.launch {
                        delay(150)
                        if (!dlAudioClaimed && pending != null) {
                            dlAudioClaimed = true
                            startBatchDownload(pending, dlPendingKind, dlPendingH, dlPendingBw, "")
                        }
                    }
                }
            },
        )
    }

    if (librarySheet) {
        CategoryPickerSheet(
            title = if (isSaved) tr("Move to") else tr("Add to library"),
            subtitle = savedItem.title,
            categories = categories,
            selected = if (isSaved) savedCategories else defaultCategories,
            confirmLabel = if (isSaved) tr("Done") else tr("Add to library"),
            onConfirm = { picked ->
                scope.launch {
                    if (!isSaved) app.store.addFavorite(savedItem)
                    app.store.setFavoriteCategories(savedItem.uniqueId, picked)
                }
                librarySheet = false
            },
            onCreateCategory = { name -> app.store.addLibraryCategory(name) },
            removeLabel = tr("Remove from library"),
            onRemove = if (isSaved) {
                {
                    scope.launch { app.store.removeFavorite(savedItem.uniqueId) }
                    librarySheet = false
                }
            } else null,
            onDismiss = { librarySheet = false },
        )
    }

    val watchLaterName = tr("Watch later")
    val watchLaterCat = categories.firstOrNull { it.name.equals(watchLaterName, ignoreCase = true) }
    val markIsSeries = m?.type == MediaType.SERIES || episodes?.isNotEmpty() == true
    val markTargetEp: Episode? = if (markIsSeries) (resumeEp ?: sortedEps.firstOrNull()) else null
    val markTargetHistory = historyForTitle.firstOrNull { it.episodeId == markTargetEp?.id.orEmpty() }
    val markWatched = markTargetHistory?.let {
        WatchProgress.isWatched(it.positionMs, it.durationMs)
    } ?: false
    val markWatching = savedProgressFor(markTargetEp) != null
    val markAllWatched = markIsSeries && sortedEps.isNotEmpty() && sortedEps.all { ep ->
        historyForTitle.firstOrNull { it.episodeId == ep.id }?.let {
            WatchProgress.isWatched(it.positionMs, it.durationMs)
        } == true
    }
    val markLater = watchLaterCat != null && savedCategories.contains(watchLaterCat.id)
    val markAnything = markWatched || markWatching || markLater

    /** Whether an episode counts as seen for the anti-spoiler toggle — the
     *  same finished condition the Continue Watching shelf uses. */
    fun isEpSeen(ep: Episode): Boolean =
        ep.id in trackerSeenIds || historyForTitle.firstOrNull { it.episodeId == ep.id }?.let {
            WatchProgress.isWatched(it.positionMs, it.durationMs)
        } == true

    /** Per-episode watch state for the rows below: 0 = untouched, 1 =
     *  watching (even a second counts), 2 = watched (credits window). A
     *  movie answers through its null episode, exactly like the marks.
     *  Tracker-known episodes (watched/read on the service) count as 2. */
    fun epWatchState(ep: Episode?): Int {
        if (ep != null && ep.id in trackerSeenIds) return 2
        val h = historyForTitle.firstOrNull { it.episodeId == ep?.id.orEmpty() }
            ?: return 0
        return when {
            WatchProgress.isWatched(h.positionMs, h.durationMs) -> 2
            h.positionMs >= WatchProgress.STARTED_MS -> 1
            else -> 0
        }
    }

    fun writeMark(ep: Episode?, watched: Boolean) {
        val runtimeMs = extras?.details?.runtimeMinutes
            ?.takeIf { it > 0 }?.toLong()?.times(60_000L) ?: 0L
        val pos: Long
        val dur: Long
        if (watched) {
            // A known length makes the History row draw a full progress bar;
            // without one, an equal pair is what "finished" looks like.
            dur = runtimeMs.takeIf { it > 0L } ?: 1_800_000L
            pos = dur
        } else {
            dur = runtimeMs
            pos = 2_000L
        }
        scope.launch {
            val entry = HistoryEntry(
                providerId = livePid,
                mediaId = mediaId,
                type = m?.type ?: type,
                title = m?.title ?: title,
                posterUrl = (m?.posterUrl ?: posterUrl).takeIf { !it.isNullOrBlank() },
                episodeId = ep?.id.orEmpty(),
                episodeName = ep?.name.orEmpty(),
                episodeNumber = ep?.number ?: 0,
                seasonNumber = ep?.season ?: 0,
                positionMs = pos,
                durationMs = dur,
                watchedAt = System.currentTimeMillis(),
            )
            app.store.addHistory(entry)
            runCatching {
                TrackerSync.pushWatched(app.store, TrackerSync.mediaOf(entry), entry.uniqueKey)
            }
        }
    }

    if (markSheet) {
        val targetLabel = markTargetEp
            ?.let { if (it.season > 1) "S${it.season} E${it.number}" else "E${it.number}" }
        ChoiceDialog(
            title = tr("Mark"),
            items = buildList {
                add(
                    ChoiceItem(
                        key = "watched",
                        label = if (markWatched) tr("Mark as unwatched") else tr("Mark as watched"),
                        supporting = listOfNotNull(
                            targetLabel,
                            if (markWatched) tr("Watched") else tr("Not watched yet"),
                        ).joinToString(" · "),
                    )
                )
                add(
                    ChoiceItem(
                        key = "watching",
                        label = tr("Mark as watching"),
                        supporting = if (markWatching) tr("Shows in Continue watching")
                        else tr("Puts it in Continue watching"),
                    )
                )
                add(
                    ChoiceItem(
                        key = "later",
                        label = if (markLater) tr("Remove from watch later") else tr("Add to watch later"),
                        supporting = tr("Saved in the Library under Watch later"),
                    )
                )
                if (markIsSeries && sortedEps.isNotEmpty()) {
                    add(
                        ChoiceItem(
                            key = "all",
                            label = tr("Mark all episodes as watched"),
                            supporting = if (markAllWatched) tr("All episodes are watched")
                            else "${sortedEps.size} " + tr("episodes"),
                        )
                    )
                }
                if (historyForTitle.isNotEmpty()) {
                    add(
                        ChoiceItem(
                            key = "clear",
                            label = tr("Remove from history"),
                            supporting = tr("Forgets the saved position"),
                        )
                    )
                }
            },
            selectedKey = when {
                markWatched -> "watched"
                markWatching -> "watching"
                markLater -> "later"
                else -> null
            },
            onPick = { key ->
                when (key) {
                    "watched" -> {
                        val existing = markTargetHistory
                        if (markWatched && existing != null) {
                            // Unmarking is the record going away, which is also
                            // what clears it from Continue watching and History.
                            scope.launch { app.store.removeHistory(existing.uniqueKey) }
                        } else {
                            writeMark(markTargetEp, watched = true)
                        }
                    }
                    "watching" -> {
                        if (!markWatching) writeMark(markTargetEp, watched = false)
                    }
                    "later" -> scope.launch {
                        if (markLater && watchLaterCat != null) {
                            app.store.setFavoriteCategories(
                                savedItem.uniqueId, savedCategories - watchLaterCat.id,
                            )
                        } else {
                            val cat = watchLaterCat ?: app.store.addLibraryCategory(watchLaterName)
                            app.store.addFavorite(savedItem)
                            app.store.addFavoriteCategories(savedItem.uniqueId, setOf(cat.id))
                        }
                    }
                    "all" -> {
                        val eps = sortedEps.toList()
                        scope.launch { eps.forEach { writeMark(it, watched = true) } }
                    }
                    "clear" -> {
                        val keys = historyForTitle.map { it.uniqueKey }
                        scope.launch { keys.forEach { app.store.removeHistory(it) } }
                    }
                }
            },
            onDismiss = { markSheet = false },
        )
    }

    var resumeHandled by rememberSaveable { safeStateOf(false) }
    LaunchedEffect(meta, episodes, episodeId, startPositionMs, historyForTitle) {
        if (resumeHandled) return@LaunchedEffect
        if (episodeId.isBlank() && startPositionMs <= 0L) return@LaunchedEffect
        if (meta == null) return@LaunchedEffect
        if (episodeId.isNotBlank()) {
            val eps = episodes ?: return@LaunchedEffect
            val ep = eps.firstOrNull { it.id == episodeId } ?: return@LaunchedEffect
            resumeHandled = true
            if (!AutoResumeGuard.claim("$providerId|$mediaId|${ep.id}")) return@LaunchedEffect
            tryPlay(ep)
        } else if (episodes.isNullOrEmpty()) {
            resumeHandled = true
            if (!AutoResumeGuard.claim("$providerId|$mediaId|movie")) return@LaunchedEffect
            tryPlay(null)
        }
    }

    // ---- The header art, and the title drawn as ART over it ----
    //
    // The reference client's detail page draws the title as a transparent
    // wordmark ON the header art, it keeps that wordmark ON SCREEN as the art
    // scrolls up and away (so the title you are reading belongs to the thing you
    // are looking at, at every scroll position), and it never repeats the title
    // as text below. That is what this pair of things does:
    //
    //  * the header art is the first item of the page's own list, so it scrolls
    //    with the page instead of sitting still above it;
    //  * the wordmark is drawn OUTSIDE that list, at a position interpolated from
    //    the scroll — over the lower part of the art when the page is at the top,
    //    and at the top of the screen once the art has gone — which is exactly
    //    "it does not move with the image, it stays over it".
    //
    // The art itself comes from TMDB (the title's own logo, `logo_path`), one
    // background request per title, cached: a title whose logo is missing —
    // every extension-only row, most non-English ones — keeps the plain text
    // title exactly as before, so this can only ever ADD something.
    // The wordmark STATE itself is declared far above (next to the loading
    // cover's settings), because the Play intent has to carry it; this is the
    // one place that fetches it.
    var headerPx by remember { safeStateOf(0) }
    var logoSizePx by remember { safeStateOf(0) }
    if (isTvLayout) {
        val dk = "detail:$providerId|$mediaId"
        val ds = com.hikari.app.ui.components.ScrollKeeper.load(dk)
        if (ds != null && (ds.index > 0 || ds.offset > 200)) {
            com.hikari.app.ui.components.ScrollKeeper.drop(dk)
        }
    }
    val detailList = com.hikari.app.ui.components.keptListState("detail:$providerId|$mediaId")
    LaunchedEffect(m?.uniqueId, tmdbSectionsOk, addonLogo) {
        val item = m ?: return@LaunchedEffect
        heroLogoState.value = (if (tmdbSectionsOk) runCatching { TmdbMeta.logo(item) }.getOrNull() else null)
            ?: addonLogo
    }
    val tvHeroImage = m?.let { if (isTvLayout) Artwork.tvHeroModel(it) else Artwork.heroModel(it) }
        ?: (PosterLoader.model(posterUrl) to false)

                    val tvPlayRow: @Composable (androidx.compose.ui.unit.Dp) -> Unit = { topPad ->
                    Row(
                        Modifier.fillMaxWidth().padding(top = topPad),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Button(
                            onClick = { tryPlay(detailBtnEp) },
                            // Obsidian Glass primary CTA: luminous electric cyan pill with crisp dark label.
                            colors = ButtonDefaults.buttonColors(
                                containerColor = com.hikari.app.tv.TvObsidian.Accent,
                                contentColor = com.hikari.app.tv.TvObsidian.OnAccent,
                            ),
                            shape = RoundedCornerShape(999.dp),
                            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 0.dp),
                            modifier = Modifier
                                .focusRequester(playFocus)
                                .requiredHeight(50.dp)
                                .widthIn(min = 152.dp)
                                .tvObsidianFocus(corner = 999.dp, scaleOnFocus = 1.05f)
                                .tvPress(
                                    previewPass = true,
                                    onClick = { tryPlay(detailBtnEp) }
                                )
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                detailActionLabel,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Visible,
                                fontWeight = FontWeight.ExtraBold,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontSize = 14.sp * (11f / detailActionLabel.length.toFloat()).coerceIn(0.45f, 1f)
                                ),
                            )
                        }
                        if (isSaved) {
                            FilledTonalButton(
                                onClick = openLibrary,
                                shape = CircleShape,
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = com.hikari.app.tv.TvObsidian.AccentSoft,
                                    contentColor = com.hikari.app.tv.TvObsidian.Accent,
                                ),
                                border = BorderStroke(1.dp, com.hikari.app.tv.TvObsidian.Accent.copy(alpha = 0.6f)),
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier
                                    .requiredSize(50.dp)
                                    .tvObsidianFocus(corner = 999.dp, scaleOnFocus = 1.06f)
                                    .tvPress(
                                        previewPass = true,
                                        onClick = openLibrary,
                                    )
                            ) {
                                Icon(Icons.Filled.Favorite, contentDescription = null)
                            }
                        } else {
                            OutlinedButton(
                                onClick = openLibrary,
                                shape = CircleShape,
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = com.hikari.app.tv.TvObsidian.SurfaceGlass,
                                    contentColor = com.hikari.app.tv.TvObsidian.TextPrimary,
                                ),
                                border = BorderStroke(1.dp, com.hikari.app.tv.TvObsidian.GlassEdgeStrong),
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier
                                    .requiredSize(50.dp)
                                    .tvObsidianFocus(corner = 999.dp, scaleOnFocus = 1.06f)
                                    .tvPress(
                                        previewPass = true,
                                        onClick = openLibrary,
                                    )
                            ) {
                                Icon(Icons.Filled.FavoriteBorder, contentDescription = tr("Save"))
                            }
                        }
                        FilledTonalButton(
                            onClick = { openDlChoice() },
                            shape = CircleShape,
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = com.hikari.app.tv.TvObsidian.SurfaceGlass,
                                contentColor = com.hikari.app.tv.TvObsidian.TextPrimary,
                            ),
                            border = BorderStroke(1.dp, com.hikari.app.tv.TvObsidian.GlassEdgeStrong),
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier
                                .requiredSize(50.dp)
                                .tvObsidianFocus(corner = 999.dp, scaleOnFocus = 1.06f)
                                .tvPress(
                                    previewPass = true,
                                    onClick = { openDlChoice() }
                                )
                        ) {
                            Icon(Icons.Filled.Download, contentDescription = tr("Download"))
                        }
                        // Trailer LAST: frosted Obsidian Glass action circle.
                        extras?.trailers?.firstOrNull()?.let { tvTrailer ->
                            OutlinedButton(
                                onClick = {
                                    openYouTubeVideo(
                                        context,
                                        tvTrailer.youtubeKey,
                                        (m?.title ?: title) + " — " + tvTrailer.name
                                    )
                                },
                                shape = CircleShape,
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = com.hikari.app.tv.TvObsidian.SurfaceGlass,
                                    contentColor = com.hikari.app.tv.TvObsidian.TextPrimary,
                                ),
                                border = BorderStroke(1.dp, com.hikari.app.tv.TvObsidian.GlassEdgeStrong),
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier
                                    .requiredSize(50.dp)
                                    .tvObsidianFocus(corner = 999.dp, scaleOnFocus = 1.06f)
                                    .tvPress(
                                        previewPass = true,
                                        onClick = {
                                            openYouTubeVideo(
                                                context,
                                                tvTrailer.youtubeKey,
                                                (m?.title ?: title) + " — " + tvTrailer.name
                                            )
                                        }
                                    )
                            ) {
                                Icon(Icons.Filled.OndemandVideo, contentDescription = tr("Trailer"))
                            }
                        }
                    }
                    }
    val heroBlock: @Composable () -> Unit = {
        if (isTvLayout) {
            LaunchedEffect(Unit) {
                delay(150L)
                if (detailList.firstVisibleItemIndex == 0 && detailList.firstVisibleItemScrollOffset < 200) {
                    runCatching { backFocus.requestFocus() }
                }
            }
            // TV detail is a single cinematic hero: artwork, title, metadata,
            // overview and the primary action live in the same focusable scene.
            // The hero fills EXACTLY the visible area (viewport minus status
            // and navigation bars): any taller and Play sits off-screen, so any
            // focus or list settling pulls the page and parks the metadata at
            // the top; any shorter and the bottom-anchored block floats
            // mid-screen. A wrap/minimum height shrinks to the block and
            // "bottom" becomes "top" (batches 146-147).
            val cfgH = androidx.compose.ui.platform.LocalConfiguration.current
            val viewportH = cfgH.screenHeightDp.dp
            val topInsetH = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
            val bottomInsetH = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            val tvHeight = (viewportH - topInsetH - bottomInsetH - 8.dp).coerceAtLeast(280.dp)
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(tvHeight)
                    
                    .onSizeChanged { headerPx = it.height }
            ) {
                // The fixed cinematic backdrop behind the LazyColumn owns ALL
                // hero art (see the page Box below): painting it here too put
                // the same image on screen twice with different treatments —
                // the duplicate-image seam from the TV photos. The hero stays
                // transparent so the one backdrop shows through everywhere.
                // The TV hero artwork is rendered once by the fixed backdrop
                // behind the LazyColumn. Keeping a second HeroArtwork here caused
                // the exact duplicate-image seam visible when the episode shelf
                // entered the viewport.
                // The full-page backdrop owns the tonal treatment; the hero-local overlay
                // used to end at the hero boundary and create the visible color cut.
                // Do not paint an opaque page-background strip at the bottom of
                // the hero. The fixed cinematic backdrop must remain visible behind
                // the episode content as the single continuous image.
                // Continuous cinema scrim: bright artwork shines through top/right
                // while left + bottom fade seamlessly into Obsidian canvas for crisp 10ft contrast.
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                0.0f to com.hikari.app.tv.TvObsidian.Background.copy(alpha = 0.88f),
                                0.48f to com.hikari.app.tv.TvObsidian.Background.copy(alpha = 0.42f),
                                0.85f to Color.Transparent,
                            )
                        )
                )
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color.Transparent,
                                0.52f to com.hikari.app.tv.TvObsidian.Background.copy(alpha = 0.22f),
                                0.86f to com.hikari.app.tv.TvObsidian.Background.copy(alpha = 0.84f),
                                1.0f to com.hikari.app.tv.TvObsidian.Background,
                            )
                        )
                )
                // Circular glass back button, like the reference client.
                IconButton(
                    onClick = { nav.popBackStack() },
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 36.dp, top = 22.dp)
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(com.hikari.app.tv.TvObsidian.SurfaceNavCapsule)
                        .border(1.dp, com.hikari.app.tv.TvObsidian.GlassEdgeStrong, CircleShape)
                        .tvObsidianFocus(corner = 999.dp, scaleOnFocus = 1.08f)
                        .focusRequester(backFocus)
                        .tvPress(previewPass = true, onClick = { nav.popBackStack() })
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = tr("Back"),
                        tint = com.hikari.app.tv.TvObsidian.TextPrimary,
                        modifier = Modifier.size(21.dp),
                    )
                }
                if (detailIsSeries && !episodePosterStyle) {
                    Box(
                        Modifier
                            .align(Alignment.CenterEnd)
                            .padding(top = 56.dp, end = 36.dp, bottom = 26.dp)
                            .fillMaxWidth(0.39f)
                            .fillMaxHeight(0.88f)
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                Brush.horizontalGradient(
                                    0.0f to Color.Transparent,
                                    0.18f to com.hikari.app.tv.TvObsidian.Background.copy(alpha = 0.58f),
                                    1.0f to com.hikari.app.tv.TvObsidian.Background.copy(alpha = 0.82f),
                                )
                            )
                    ) {
                        Column(
                            Modifier
                                .fillMaxSize()
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .verticalScroll(com.hikari.app.ui.components.keptScrollState("detail:$providerId|${mediaId}:tv"))
                        ) {
                            // One action row per page (desktop parity): the
                            // hero's own row below owns Play/Download/Save.
                            Spacer(Modifier.height(6.dp))
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // The reference season header inside the panel.
                                Text(
                                    if (seasons.size > 1) seasonTitle(activeSeason) + " \u00b7 " + tr("Episodes (%s)").replace("%s", shownEps.size.toString())
                                    else tr("Episodes (%s)").replace("%s", shownEps.size.toString()),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = com.hikari.app.tv.Cs3.TextPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { epsNewestFirst = !epsNewestFirst },
                                    modifier = Modifier.size(36.dp).tvPress(
                                        previewPass = true,
                                        onClick = { epsNewestFirst = !epsNewestFirst }
                                    )
                                ) {
                                    Icon(
                                        if (epsNewestFirst) Icons.Filled.ArrowDownward else Icons.Filled.ArrowUpward,
                                        contentDescription = if (epsNewestFirst) tr("Newest episode first") else tr("Oldest episode first"),
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { cycleEpisodeView() },
                                    modifier = Modifier.size(36.dp).tvPress(
                                        previewPass = true,
                                        onClick = { cycleEpisodeView() }
                                    )
                                ) {
                                    Icon(
                                        // The button shows the NEXT look: rows → grid → big cards → rows.
                                        when (episodeViewMode) {
                                            0 -> Icons.Filled.GridView
                                            1 -> Icons.Filled.Dashboard
                                            else -> Icons.AutoMirrored.Filled.ViewList
                                        },
                                        contentDescription = when (episodeViewMode) {
                                            0 -> tr("Use episode poster grid")
                                            1 -> tr("Use big episode cards")
                                            else -> tr("Use episode list")
                                        },
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Row(
                                Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (detailIsSeries) {
                                    TextButton(
                                        onClick = { markSheet = true },
                                        contentPadding = PaddingValues(horizontal = 9.dp, vertical = 3.dp),
                                        modifier = Modifier.tvPress(previewPass = true, onClick = { markSheet = true })
                                    ) {
                                        Text(
                                            if (markAllWatched) tr("Season watched ✓") else tr("Mark Season Watched"),
                                            color = Color.White.copy(alpha = 0.9f),
                                            style = MaterialTheme.typography.labelMedium,
                                            maxLines = 1,
                                        )
                                    }
                                }
                                TextButton(
                                    onClick = { antiSpoiler = !antiSpoiler },
                                    contentPadding = PaddingValues(horizontal = 9.dp, vertical = 3.dp),
                                    modifier = Modifier.tvPress(previewPass = true, onClick = { antiSpoiler = !antiSpoiler })
                                ) {
                                    Text(
                                        (if (antiSpoiler) "✓ " else "") + tr("Anti-spoiler"),
                                        color = if (antiSpoiler) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.9f),
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                    )
                                }
                            }
                            if (seasons.size > 1 && !isTvLayout) {
                                SeasonsPosterStrip(
                                    seasons = seasons,
                                    activeSeason = activeSeason,
                                    tmdbSeasons = tmdbSeasons,
                                    fallbackPoster = meta?.posterUrl,
                                    episodeCounts = remember(sortedEps) { sortedEps.groupingBy { it.season }.eachCount() },
                                    preset = customCfg.detailSeasonUiPreset,
                                    onSelect = { s ->
                                        selectedSeason = s
                                        rangeStart = 0
                                    },
                                    modifier = Modifier.padding(bottom = 8.dp),
                                )
                            }
                            Row(
                                Modifier.fillMaxWidth().padding(bottom = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (seasons.size > 1 && isTvLayout) {
                                    Box {
                                        OutlinedButton(
                                            onClick = { seasonExpanded = true },
                                            contentPadding = PaddingValues(horizontal = 9.dp, vertical = 3.dp),
                                            modifier = Modifier.tvPress(previewPass = true, onClick = { seasonExpanded = true })
                                        ) {
                                            Text(seasonTitle(activeSeason), maxLines = 1)
                                        }
                                        DropdownMenu(
                                            expanded = seasonExpanded,
                                            onDismissRequest = { seasonExpanded = false }
                                        ) {
                                            seasons.forEach { s ->
                                                DropdownMenuItem(
                                                    modifier = Modifier.tvPress(previewPass = true, onClick = { selectedSeason = s; rangeStart = 0; seasonExpanded = false }),
                                                    text = { Text(seasonTitle(s)) },
                                                    onClick = {
                                                        selectedSeason = s
                                                        rangeStart = 0
                                                        seasonExpanded = false
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                                if (ranges.isNotEmpty()) {
                                    EpisodeRangeBar(
                                        ranges = ranges,
                                        rangeBlock = rangeBlock,
                                        totalEps = shownEps.size,
                                        safeStart = safeStart,
                                        style = if (isTvLayout && !customCfg.studioHubEnabled) {
                                            com.hikari.app.customization.EpisodeRangeUiStyle.DROPDOWN
                                        } else activeRangeUiStyle,
                                        expanded = rangeExpanded,
                                        onExpandedChange = { rangeExpanded = it },
                                        onPick = { rangeStart = it },
                                        compact = true,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                            if (pageEps.isEmpty()) {
                                Text(
                                    if (episodesLoading || !episodesLoaded) tr("Loading episodes…")
                                    else if (episodesFailed) tr("Couldn't load the episode list from this extension.")
                                    else tr("No episode list available."),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.78f),
                                    modifier = Modifier.padding(vertical = 12.dp)
                                )
                            } else if (episodePosterStyle) {
                                LazyRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentPadding = PaddingValues(horizontal = 2.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    itemsIndexed(
                                        pageEps,
                                        key = { index, ep -> "tv-ep-poster-" + index + "-" + ep.season + "-" + ep.number }
                                    ) { _, ep ->
                                        EpisodePosterCard(
                                            ep = ep,
                                            fallbackImage = m?.backdropUrl ?: m?.posterUrl ?: posterUrl,
                                            tmdbStill = tvEpStills[ep.season to ep.number],
                                            tmdbFirst = true,
                                            onClick = { tryPlay(ep) },
                                            onDownload = { tryDownload(ep) },
                                            modifier = Modifier.width((150f * tvEpisodeScale).dp),
                                            sizeScale = tvEpisodeScale,
                                            glass = episodeGlass,
                                            hideSpoilers = antiSpoiler && !isEpSeen(ep),
                                            watchState = epWatchState(ep),
                                            onMarkEpisode = { w -> writeMark(ep, w) },
                                        )
                                    }
                                }
                            } else if (episodeBigStyle) {
                                // Big cinema cards on TV: a horizontal rail of
                                // wide cards, D-pad traversable like the grid.
                                LazyRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentPadding = PaddingValues(horizontal = 2.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    itemsIndexed(
                                        pageEps,
                                        key = { index, ep -> "tv-ep-big-" + index + "-" + ep.season + "-" + ep.number }
                                    ) { _, ep ->
                                        EpisodeBigCard(
                                            ep = ep,
                                            fallbackImage = m?.backdropUrl ?: m?.posterUrl ?: posterUrl,
                                            tmdbStill = tvEpStills[ep.season to ep.number],
                                            onClick = { tryPlay(ep) },
                                            onDownload = { tryDownload(ep) },
                                            modifier = Modifier.width((300f * tvEpisodeScale).dp),
                                            sizeScale = tvEpisodeScale,
                                            glass = episodeGlass,
                                            hideSpoilers = antiSpoiler && !isEpSeen(ep),
                                            watchState = epWatchState(ep),
                                            onMarkEpisode = { w -> writeMark(ep, w) },
                                        )
                                    }
                                }
                            } else {
                                pageEps.forEach { ep ->
                                    val h = historyForTitle.firstOrNull { it.episodeId == ep.id }
                                    val prog = if (h != null && h.durationMs > 0) (h.positionMs.toFloat() / h.durationMs).coerceIn(0f, 1f) else 0f
                                    TvCs3EpisodeCard(
                                        ep = ep,
                                        tmdbStill = tvEpStills[ep.season to ep.number],
                                        tmdbName = tvEpMeta[ep.season to ep.number]?.first,
                                        tmdbOverview = tvEpMeta[ep.season to ep.number]?.second,
                                        fallbackBlur = m?.backdropUrl ?: m?.posterUrl ?: posterUrl,
                                        watchState = epWatchState(ep),
                                        progress = prog,
                                        hideSpoilers = antiSpoiler && !isEpSeen(ep),
                                        isAnime = m?.rawType?.contains("anime", ignoreCase = true) == true,
                                        onPlay = { tryPlay(ep) },
                                        onDownload = { tryDownload(ep) },
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    Spacer(Modifier.height(10.dp))
                                }
                            }
                        }
                    }
                }
                // NEW 2026 CINEMA STAGE TV HERO:
                // Full-width bottom-anchored 2-column stage with crisp portrait poster
                // anchor (on movies & poster-shelf series), unified micro-pill meta bar,
                // bold display title/logo, inline synopsis + More chip, and cyan CTA dock.
                val hasSideEpisodePanel = detailIsSeries && !episodePosterStyle
                val tvPosterModel = remember(m?.posterUrl, posterUrl) {
                    PosterLoader.model(m?.posterUrl?.takeIf { it.isNotBlank() } ?: posterUrl)
                }
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth(if (hasSideEpisodePanel) 0.56f else 0.90f)
                        .padding(
                            start = 36.dp,
                            end = 16.dp,
                            top = 12.dp,
                            bottom = 28.dp,
                        ),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                ) {
                    if (!hasSideEpisodePanel && tvPosterModel != null) {
                        Box(
                            modifier = Modifier
                                .width(118.dp)
                                .aspectRatio(2f / 3f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(com.hikari.app.tv.TvObsidian.SurfaceCard)
                                .border(1.dp, com.hikari.app.tv.TvObsidian.GlassEdgeStrong, RoundedCornerShape(16.dp))
                        ) {
                            AsyncImage(
                                model = tvPosterModel,
                                contentDescription = artTitle,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                    ) {
                        // Unified top metadata micro-pill row (Provider + Type + Year + Runtime + Cert)
                        val tvProviderName = remember(providers, livePid) {
                            providers.firstOrNull { it.config.id == livePid }
                                ?.config?.name?.trim().takeUnless { it.isNullOrEmpty() }
                        }
                        val tvTypeLabel = when (m?.type) {
                            com.hikari.app.data.MediaType.MOVIE -> tr("Movie")
                            com.hikari.app.data.MediaType.SERIES -> tr("Series")
                            else -> null
                        }
                        val tvRuntime = extras?.details?.runtimeMinutes?.takeIf { it > 0 }?.let { mins ->
                            if (mins >= 60) "${mins / 60}h ${mins % 60}m" else "${mins}m"
                        }
                        val tvCert = extras?.details?.certification?.trim()?.takeIf { it.isNotEmpty() }
                        val tvGenreLine = m?.genres?.takeIf { it.isNotEmpty() }?.take(3)?.joinToString("  ·  ")
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (!tvProviderName.isNullOrBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = com.hikari.app.tv.TvObsidian.AccentSoft,
                                    border = BorderStroke(1.dp, com.hikari.app.tv.TvObsidian.Accent.copy(alpha = 0.45f)),
                                ) {
                                    Text(
                                        tvProviderName,
                                        color = com.hikari.app.tv.TvObsidian.AccentGlow,
                                        fontSize = 10.5.sp * tvText,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                    )
                                }
                            }
                            if (!tvTypeLabel.isNullOrBlank()) {
                                Text(
                                    tvTypeLabel.uppercase(),
                                    color = com.hikari.app.tv.TvObsidian.TextSecondary,
                                    fontSize = 10.5.sp * tvText,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp,
                                    maxLines = 1,
                                )
                            }
                            m?.year?.let { yr ->
                                Text(
                                    "·  $yr",
                                    color = com.hikari.app.tv.TvObsidian.TextPrimary.copy(alpha = 0.88f),
                                    fontSize = 11.5.sp * tvText,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                )
                            }
                            if (!tvRuntime.isNullOrBlank()) {
                                Text(
                                    "·  $tvRuntime",
                                    color = com.hikari.app.tv.TvObsidian.TextSecondary,
                                    fontSize = 11.5.sp * tvText,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                )
                            }
                            if (!tvCert.isNullOrBlank()) com.hikari.app.tv.TvCertChip(tvCert)
                            if (detailIsSeries && shownEps.isNotEmpty()) {
                                Text(
                                    if (seasons.size > 1) "·  ${seasons.size}S · ${shownEps.size}E"
                                    else "·  ${shownEps.size} ${tr("Episodes")}",
                                    color = com.hikari.app.tv.TvObsidian.AccentGlow.copy(alpha = 0.9f),
                                    fontSize = 11.sp * tvText,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))

                        // Bold Hero Wordmark / Display Headline
                        val heroLogoEff = if (detailLogoOn) heroLogo else null
                        if (!heroLogoEff.isNullOrBlank()) {
                            AsyncImage(
                                model = heroLogoEff,
                                contentDescription = artTitle,
                                contentScale = ContentScale.Fit,
                                alignment = Alignment.BottomStart,
                                modifier = Modifier
                                    .fillMaxWidth(if (hasSideEpisodePanel) 0.92f else 0.70f)
                                    .heightIn(max = 104.dp),
                            )
                        } else {
                            Text(
                                artTitle,
                                fontSize = (if (hasSideEpisodePanel) 22f else 26f).sp * tvText,
                                lineHeight = (if (hasSideEpisodePanel) 27f else 31f).sp * tvText,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.5).sp,
                                color = com.hikari.app.tv.TvObsidian.TextPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        // Ratings + Genres inline strip
                        val tvBadges = if (showDetailRating) {
                            ratings
                                .filter {
                                    it.source == com.hikari.app.data.RatingSource.IMDB ||
                                        it.source == com.hikari.app.data.RatingSource.TMDB ||
                                        it.source == com.hikari.app.data.RatingSource.ANILIST
                                }
                                .sortedBy {
                                    when (it.source) {
                                        com.hikari.app.data.RatingSource.IMDB -> 0
                                        com.hikari.app.data.RatingSource.TMDB -> 1
                                        else -> 2
                                    }
                                }
                        } else emptyList()
                        if (tvBadges.isNotEmpty() || !tvGenreLine.isNullOrBlank()) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                if (tvBadges.isNotEmpty()) {
                                    Cs3RatingBadges(
                                        ratings = tvBadges,
                                        cert = null,
                                        onRatingClick = { ratingInfo = it },
                                    )
                                }
                                if (!tvGenreLine.isNullOrBlank()) {
                                    Text(
                                        tvGenreLine,
                                        fontSize = 11.5.sp * tvText,
                                        fontWeight = FontWeight.Medium,
                                        color = com.hikari.app.tv.TvObsidian.TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false),
                                    )
                                }
                            }
                        }

                        // Crisp 2-line synopsis + compact inline More/Less pill
                        if (!displayOverview.isNullOrBlank()) {
                            var tvOverviewFull by remember(displayOverview) { safeStateOf(false) }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth(if (hasSideEpisodePanel) 1f else 0.88f)
                                    .padding(top = 10.dp),
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    displayOverview!!,
                                    fontSize = 12.5.sp * tvText,
                                    lineHeight = 18.sp * tvText,
                                    color = com.hikari.app.tv.TvObsidian.TextPrimary.copy(alpha = 0.82f),
                                    maxLines = if (tvOverviewFull) Int.MAX_VALUE else 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { tvOverviewFull = !tvOverviewFull },
                                )
                                Surface(
                                    onClick = { tvOverviewFull = !tvOverviewFull },
                                    shape = RoundedCornerShape(999.dp),
                                    color = com.hikari.app.tv.TvObsidian.SurfaceGlass,
                                    border = BorderStroke(1.dp, com.hikari.app.tv.TvObsidian.GlassEdge),
                                    modifier = Modifier
                                        .tvObsidianFocus(corner = 999.dp, scaleOnFocus = 1.05f)
                                        .tvPress(previewPass = true, onClick = { tvOverviewFull = !tvOverviewFull }),
                                ) {
                                    Text(
                                        if (tvOverviewFull) tr("Less") else tr("More"),
                                        fontSize = 10.5.sp * tvText,
                                        fontWeight = FontWeight.SemiBold,
                                        color = com.hikari.app.tv.TvObsidian.TextPrimary,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }

                        // Primary CTA dock
                        tvPlayRow(14.dp)
                    }
                }
            }
        } else {
            Box(Modifier.fillMaxWidth().onSizeChanged { headerPx = it.height }) {
                Hero(meta, posterUrl, onBack = { nav.popBackStack() }, style = heroStyle)
            }
        }
    }

    val headerScroll = if (detailList.firstVisibleItemIndex > 0) {
        headerPx.coerceAtLeast(1)
    } else {
        detailList.firstVisibleItemScrollOffset
    }
    val headerProgress =
        (headerScroll.toFloat() / headerPx.coerceAtLeast(1)).coerceIn(0f, 1f)
    val density = LocalDensity.current

    val logoScale = (detailLogoPercent / 100f).coerceIn(0.5f, 1.6f)
    val logoRestFrac = (0.62f * logoScale).coerceIn(0.2f, 1f)
    val logoPinnedFrac = (0.34f * logoScale).coerceIn(0.17f, 0.72f)
    val logoFrac = logoRestFrac + (logoPinnedFrac - logoRestFrac) * headerProgress
    val pinnedLogoDp = if (logoSizePx > 0 && logoFrac > 0.01f && !heroLogoEff.isNullOrBlank()) {
        with(density) { (logoSizePx * logoPinnedFrac / logoFrac).toDp() }
    } else {
        0.dp
    }

    Box(Modifier.fillMaxSize()) {
        if (isTvLayout) {
            if (tvBgUrls.isNotEmpty()) {
                androidx.compose.animation.Crossfade(
                    targetState = tvBgIndex.coerceIn(tvBgUrls.indices),
                    label = "tvDetailBg",
                ) { idx ->
                    com.hikari.app.tv.Cs3BackdropArt(
                        model = PosterLoader.model(tvBgUrls[idx]),
                        wide = true,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            } else {
                com.hikari.app.tv.Cs3BackdropArt(
                    model = tvHeroImage.first,
                    wide = tvHeroImage.second && !tvBlurDetail,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

    // The status bar's height, in dp (a composable read, so it is taken here
    // rather than inside the arithmetic that positions the wordmark).
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    Column(Modifier.fillMaxSize()) {
        when {
            loading -> {
                heroBlock()
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            error != null && meta == null -> {
                heroBlock()
                Box(Modifier.fillMaxSize()) {
                    EmptyState(tr("Something went wrong"), error.orEmpty(), tr("Back"), { nav.popBackStack() })
                }
            }
            else -> {
                val activeDetailTpl = if (!isTvLayout && detailStudioCfg.studioHubEnabled) {
                    detailStudioCfg.detailUiTemplate
                } else com.hikari.app.customization.DetailUiTemplate.CLASSIC
                LazyColumn(
                    state = detailList,
                    contentPadding = PaddingValues(bottom = LocalTaskbarInset.current + 36.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .then(
                            if (detailStudioCfg.detailOled || detailStudioCfg.pureBlackSurfaces) {
                                Modifier.background(Color.Black)
                            } else Modifier,
                        ),
                ) {
                    item(key = "hero") {
                        val heroTrailerKeys = remember(extras?.trailers) {
                            extras?.trailers.orEmpty()
                                .map { it.youtubeKey }
                                .filter { it.isNotBlank() }
                                .distinct()
                                .take(3)
                        }
                        if (activeDetailTpl != com.hikari.app.customization.DetailUiTemplate.CLASSIC) {
                            val tplPoster = m?.posterUrl ?: posterUrl
                            val tplTmdbArts = rememberHeaderTmdbArts(m)
                            var tplTmdbDead by remember(m?.uniqueId) { safeStateOf(false) }
                            var tplHeroDead by remember(m?.uniqueId) { safeStateOf(false) }
                            var tplTmdbIdx by remember(m?.uniqueId) { safeStateOf(0) }
                            LaunchedEffect(m?.uniqueId) {
                                m?.let { runCatching { Artwork.prefetchHero(it) } }
                            }
                            LaunchedEffect(m?.uniqueId, tplTmdbArts.size, tplTmdbDead) {
                                if (tplTmdbArts.size > 1) {
                                    while (true) {
                                        delay(8_000L)
                                        if (!tplTmdbDead && tplTmdbArts.size > 1) {
                                            tplTmdbIdx = (tplTmdbIdx + 1) % tplTmdbArts.size
                                        }
                                    }
                                }
                            }
                            val tplTmdbUrl = tplTmdbArts.getOrNull(tplTmdbIdx)
                            val tplResolvedBackdropModel: Any? = if (!tplTmdbDead && !tplTmdbUrl.isNullOrBlank()) {
                                PosterLoader.heroModel(tplTmdbUrl, allowCellPlaceholder = false)
                            } else {
                                m?.let { Artwork.heroModel(it, skipExtensionBackdrop = tplHeroDead).first }
                                    ?: PosterLoader.heroModel(m?.backdropUrl ?: tplPoster)
                            }
                            val tplBackdrop = tplTmdbUrl ?: m?.backdropUrl ?: tplPoster
                            val tplTitle = m?.title ?: title
                            val tplMetaLine = listOfNotNull(
                                (extras?.details?.year ?: m?.year)?.toString(),
                                extras?.details?.runtimeMinutes?.let { if (it >= 60) "${it / 60}h ${it % 60}m" else "${it}m" },
                                m?.type?.name?.lowercase()?.replaceFirstChar { it.uppercase() },
                                m?.rating?.takeIf { it > 0.0 }?.let { "★ %.1f".format(it) },
                            ).joinToString(" · ")
                            val tplGenres = (m?.genres.orEmpty().ifEmpty { extras?.details?.genres.orEmpty() }).take(4)
                            val explicitBackdropOverride =
                                detailStudioCfg.detailBackdropMode != com.hikari.app.customization.DetailBackdropMode.TEMPLATE_DEFAULT
                            val tplHeaderContent: @Composable () -> Unit = {
                                if (explicitBackdropOverride) {
                                    Column(Modifier.fillMaxWidth()) {
                                        Box(Modifier.fillMaxWidth().onSizeChanged { headerPx = it.height }) {
                                            Hero(m, tplPoster, onBack = { nav.popBackStack() }, style = heroStyle)
                                        }
                                        DetailUiTemplateHeader(
                                            template = activeDetailTpl,
                                            title = tplTitle,
                                            posterUrl = tplPoster,
                                            backdropUrl = tplBackdrop,
                                            backdropModel = tplResolvedBackdropModel,
                                            showHeroArt = false,
                                            metaLine = tplMetaLine,
                                            overview = displayOverview,
                                            genres = tplGenres,
                                            actionLabel = detailActionLabel,
                                            isSaved = isSaved,
                                            onBack = { nav.popBackStack() },
                                            onPlay = { tryPlay(detailBtnEp) },
                                            onDownload = { openDlChoice() },
                                            onLibrary = openLibrary,
                                            brightnessPct = detailStudioCfg.detailBackdropBrightness,
                                            onBackdropError = {
                                                if (!tplTmdbDead && !tplTmdbUrl.isNullOrBlank()) tplTmdbDead = true
                                                else tplHeroDead = true
                                            },
                                        )
                                    }
                                } else {
                                    DetailUiTemplateHeader(
                                        template = activeDetailTpl,
                                        title = tplTitle,
                                        posterUrl = tplPoster,
                                        backdropUrl = tplBackdrop,
                                        backdropModel = tplResolvedBackdropModel,
                                        showHeroArt = true,
                                        metaLine = tplMetaLine,
                                        overview = displayOverview,
                                        genres = tplGenres,
                                        actionLabel = detailActionLabel,
                                        isSaved = isSaved,
                                        onBack = { nav.popBackStack() },
                                        onPlay = { tryPlay(detailBtnEp) },
                                        onDownload = { openDlChoice() },
                                        onLibrary = openLibrary,
                                        brightnessPct = detailStudioCfg.detailBackdropBrightness,
                                        onBackdropError = {
                                            if (!tplTmdbDead && !tplTmdbUrl.isNullOrBlank()) tplTmdbDead = true
                                            else tplHeroDead = true
                                        },
                                    )
                                }
                            }
                            if (detailStudioCfg.studioHubEnabled &&
                                detailStudioCfg.detailBackdropPlayTrailer &&
                                heroTrailerKeys.isNotEmpty()
                            ) {
                                com.hikari.app.customization.DetailBackdropTrailerPlayer(
                                    youtubeKeys = heroTrailerKeys,
                                    heightDp = when (activeDetailTpl) {
                                        com.hikari.app.customization.DetailUiTemplate.CINEMA_THEATER -> 360
                                        com.hikari.app.customization.DetailUiTemplate.COMPACT_STUDIO -> 170
                                        else -> 280
                                    },
                                    onBack = { nav.popBackStack() },
                                    backdropContent = tplHeaderContent,
                                )
                            } else {
                                tplHeaderContent()
                            }
                        } else if (detailStudioCfg.studioHubEnabled &&
                            detailStudioCfg.detailBackdropPlayTrailer &&
                            heroTrailerKeys.isNotEmpty()
                        ) {
                            com.hikari.app.customization.DetailBackdropTrailerPlayer(
                                youtubeKeys = heroTrailerKeys,
                                heightDp = when (detailStudioCfg.detailStyle) {
                                    com.hikari.app.customization.DetailPageStyle.CLASSIC,
                                    com.hikari.app.customization.DetailPageStyle.POSTER -> 230
                                    com.hikari.app.customization.DetailPageStyle.TALL -> 340
                                    else -> 300
                                },
                                onBack = { nav.popBackStack() },
                                backdropContent = {
                                    Box(Modifier.premiumParallax(detailList)) { heroBlock() }
                                },
                            )
                        } else {
                            Box(Modifier.premiumParallax(detailList)) { heroBlock() }
                        }
                    }
                    if (isTvLayout && detailIsSeries && episodePosterStyle) {
                        item(key = "tv-poster-episodes") {
                            Column(
                                Modifier
                                    .fillMaxWidth()
                                    .zIndex(2f)
                                    .padding(
                                        start = 36.dp,
                                        end = 36.dp,
                                        top = 12.dp,
                                        bottom = 14.dp,
                                    )
                            ) {
                                // One action row per page (desktop parity):
                                // the hero's row owns Play/Download/Save, so
                                // this section starts at the season header.
                                // The reference season header, one-to-one:
                                // Season N + episode count left; Mark Season
                                // Watched, the anti-spoiler switch, Sort and
                                // the view-mode button right.
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    ) {
                                        if (seasons.size > 1) {
                                            Text(
                                                text = seasonTitle(activeSeason),
                                                fontSize = 16.sp * tvText,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                            )
                                        } else {
                                            Text(
                                                text = tr("Episodes"),
                                                fontSize = 16.sp * tvText,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                            )
                                        }
                                        if (shownEps.isNotEmpty()) {
                                            Text(
                                                text = "•   ${shownEps.size} " + if (shownEps.size == 1) tr("Episode") else tr("Episodes"),
                                                color = Color.White.copy(alpha = 0.55f),
                                                fontSize = 12.sp * tvText,
                                                fontWeight = FontWeight.Medium,
                                            )
                                        }
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        if (shownEps.isNotEmpty()) {
                                            val seasonWatched = markAllWatched
                                            Surface(
                                                onClick = { markSheet = true },
                                                shape = RoundedCornerShape(50),
                                                color = if (seasonWatched) Color(0xFF4ADE80).copy(alpha = 0.18f)
                                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                                border = androidx.compose.foundation.BorderStroke(
                                                    1.dp,
                                                    if (seasonWatched) Color(0xFF4ADE80) else Color.White.copy(alpha = 0.1f),
                                                ),
                                            ) {
                                                Text(
                                                    text = if (seasonWatched) "✓ " + tr("Season Watched") else tr("Mark Season Watched"),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = if (seasonWatched) Color(0xFF4ADE80) else Cs3.TextPrimary,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                )
                                            }
                                        }
                                        Cs3AntiSpoilerPill(checked = antiSpoiler, onChange = { antiSpoiler = it })
                                        Cs3SortChip(ascending = !epsNewestFirst, onClick = { epsNewestFirst = !epsNewestFirst })
                                        Surface(
                                            onClick = { cycleEpisodeView() },
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                            border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.1f)),
                                            modifier = Modifier.size(38.dp),
                                        ) {
                                            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                                Icon(
                                                    imageVector = when (episodeViewMode) {
                                                        0 -> Icons.Filled.GridView
                                                        1 -> Icons.Filled.Dashboard
                                                        else -> Icons.AutoMirrored.Filled.ViewList
                                                    },
                                                    contentDescription = null,
                                                    tint = Cs3.TextPrimary,
                                                    modifier = Modifier.size(20.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                                Column(
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(top = 2.dp, bottom = 14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    if (seasons.size > 1) {
                                        SeasonsPosterStrip(
                                            seasons = seasons,
                                            activeSeason = activeSeason,
                                            tmdbSeasons = tmdbSeasons,
                                            fallbackPoster = meta?.posterUrl,
                                            episodeCounts = remember(sortedEps) { sortedEps.groupingBy { it.season }.eachCount() },
                                            preset = customCfg.detailSeasonUiPreset,
                                            onSelect = { s ->
                                                selectedSeason = s
                                                rangeStart = 0
                                            },
                                        )
                                    }
                                    if (ranges.isNotEmpty()) {
                                        com.hikari.app.tv.TvObsidianSectionLabel(
                                            title = tr("Episode Ranges"),
                                            count = shownEps.size,
                                        )
                                        Row(
                                            Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            ranges.forEach { start ->
                                                val end = (start + epPageSize).coerceAtMost(shownEps.size)
                                                val rActive = start == rangeStart
                                                Surface(
                                                    onClick = { rangeStart = start },
                                                    shape = RoundedCornerShape(999.dp),
                                                    color = if (rActive) com.hikari.app.tv.TvObsidian.AccentSoft
                                                    else com.hikari.app.tv.TvObsidian.SurfaceGlass,
                                                    border = BorderStroke(
                                                        if (rActive) 1.5.dp else 1.dp,
                                                        if (rActive) com.hikari.app.tv.TvObsidian.Accent
                                                        else com.hikari.app.tv.TvObsidian.GlassEdge,
                                                    ),
                                                    modifier = Modifier
                                                        .tvObsidianFocus(corner = 999.dp, scaleOnFocus = 1.05f)
                                                        .tvPress(
                                                            enabled = isTvLayout,
                                                            previewPass = true,
                                                            onClick = { rangeStart = start }
                                                        ),
                                                ) {
                                                    Text(
                                                        "${start + 1}–$end",
                                                        color = if (rActive) com.hikari.app.tv.TvObsidian.AccentGlow
                                                        else com.hikari.app.tv.TvObsidian.TextSecondary,
                                                        fontWeight = FontWeight.Bold,
                                                        maxLines = 1,
                                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                if (pageEps.isEmpty()) {
                                    Text(
                                        if (episodesLoading || !episodesLoaded) tr("Loading episodes…")
                                        else if (episodesFailed) tr("Couldn't load the episode list from this extension.")
                                        else tr("No episode list available."),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.78f),
                                        modifier = Modifier.padding(vertical = 12.dp)
                                    )
                                } else {
                                    LazyRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        contentPadding = PaddingValues(horizontal = 2.dp),
                                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                                    ) {
                                        itemsIndexed(
                                            pageEps,
                                            key = { index, ep -> "tv-ep-poster-shelf-" + index + "-" + ep.season + "-" + ep.number }
                                        ) { _, ep ->
                                            val h = historyForTitle.firstOrNull { it.episodeId == ep.id }
                                            val prog = if (h != null && h.durationMs > 0) (h.positionMs.toFloat() / h.durationMs).coerceIn(0f, 1f) else 0f
                                            TvCs3EpisodeCard(
                                                ep = ep,
                                                tmdbStill = tvEpStills[ep.season to ep.number],
                                                tmdbName = tvEpMeta[ep.season to ep.number]?.first,
                                                tmdbOverview = tvEpMeta[ep.season to ep.number]?.second,
                                                fallbackBlur = m?.backdropUrl ?: m?.posterUrl ?: posterUrl,
                                                watchState = epWatchState(ep),
                                                progress = prog,
                                                hideSpoilers = antiSpoiler && !isEpSeen(ep),
                                                isAnime = m?.rawType?.contains("anime", ignoreCase = true) == true,
                                                onPlay = { tryPlay(ep) },
                                                onDownload = { tryDownload(ep) },
                                                modifier = Modifier.width(((if (episodeBigStyle) 310f else 228f) * tvEpisodeScale).dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (isTvLayout && detailIsSeries) {
                        item(key = "tv-episode-details-spacer") {
                            Spacer(Modifier.height(40.dp))
                        }
                    }
                    if (!isTvLayout && activeDetailTpl == com.hikari.app.customization.DetailUiTemplate.CLASSIC) {
                    item {
                        com.hikari.app.ui.premium.PremiumItem {
                    Column(
                        Modifier.padding(
                            start = 16.dp,
                            end = 16.dp,
                            top = 16.dp + pinnedLogoDp * headerProgress,
                        )
                    ) {
                        if (heroLogoEff.isNullOrBlank()) {
                            Text(
                                m?.title ?: title,
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (m?.year != null) {
                            val premMeta = !isTvLayout && (isPremiumUi() || com.hikari.app.ui.theme.isExpressiveUi())
                            val metaLine = if (premMeta && extras?.details?.year != null) {
                                m.type.name.lowercase().replaceFirstChar { it.uppercase() }
                            } else {
                                "${m.year}  ·  ${m.type.name.lowercase()}"
                            }
                            Text(
                                metaLine,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                        if (!m?.genres.isNullOrEmpty()) {
                            Row(
                                Modifier
                                    .padding(top = 8.dp)
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                m!!.genres.take(4).forEach { g ->
                                    var tagOpen by remember { safeStateOf(false) }
                                    Box {
                                        Row(
                                            Modifier
                                                .clip(RoundedCornerShape(20.dp))
                                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                                .clickable { tagOpen = true }
                                                .padding(start = 10.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                trTag(g),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Spacer(Modifier.width(2.dp))
                                            Icon(
                                                Icons.Filled.ArrowDropDown,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                        DropdownMenu(
                                            expanded = tagOpen,
                                            onDismissRequest = { tagOpen = false }
                                        ) {
                                            DropdownMenuItem(
                                                text = { Text(tr("Search")) },
                                                leadingIcon = {
                                                    Icon(Icons.Filled.Search, contentDescription = null)
                                                },
                                                onClick = {
                                                    tagOpen = false
                                                    Routes.safeNavigate(
                                                        nav,
                                                        Routes.searchInProvider(livePid, g)
                                                    )
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text(tr("Global search")) },
                                                leadingIcon = {
                                                    Icon(Icons.Filled.Public, contentDescription = null)
                                                },
                                                onClick = {
                                                    tagOpen = false
                                                    Routes.safeNavigate(nav, Routes.searchQuery(g))
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        if (!displayOverview.isNullOrBlank()) {
                            var expanded by remember { safeStateOf(false) }
                            Text(
                                displayOverview,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = if (expanded) Int.MAX_VALUE else 4,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .padding(top = 12.dp)
                                    .clickable { expanded = !expanded }
                            )
                        }
                        Spacer(Modifier.height(16.dp))
                        }  // PremiumItem
                    }
                }
                    }
                val isSeries = detailIsSeries
                val btnEp = detailBtnEp
                val actionLabel = detailActionLabel
                if (!isTvLayout && activeDetailTpl == com.hikari.app.customization.DetailUiTemplate.CLASSIC) {
                item {
                    com.hikari.app.ui.premium.PremiumItem {
                    LaunchedEffect(Unit) {
                        if (!com.hikari.app.tv.TvMode.isTv) return@LaunchedEffect
                        delay(150L)
                        try {
                            playFocus.requestFocus()
                        } catch (t: Throwable) {
                            // not attached yet — the user can still walk to it
                        }
                    }
                    val premDetail = !isTvLayout && isPremiumUi()
                    val palDetail = if (premDetail) rememberPremiumPalette() else null
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (premDetail && palDetail != null) {
                            Box(
                                Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(palDetail.accentBrush)
                                    .border(1.dp, Color.White.copy(alpha = if (palDetail.isAmoled) 0.16f else 0.22f), RoundedCornerShape(50))
                                    .focusRequester(playFocus)
                                    .premiumPressScale()
                                    .clickable { tryPlay(btnEp) }
                                    .padding(horizontal = 12.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Row(
                                    Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                ) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = palDetail.onAccent, modifier = Modifier.size(19.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        actionLabel,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                        color = palDetail.onAccent,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontSize = 13.sp * (11f / actionLabel.length.toFloat()).coerceIn(0.55f, 1f)
                                        ),
                                    )
                                }
                            }
                            Box(
                                Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(palDetail.pillBg)
                                    .border(1.dp, palDetail.pillBorder, CircleShape)
                                    .premiumPressScale()
                                    .clickable { openDlChoice() },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_download),
                                    contentDescription = tr("Download"),
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            PremiumActionPill(
                                label = if (isSaved) tr("Saved") else tr("Library"),
                                icon = if (isSaved) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                primary = false,
                                onClick = openLibrary,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 11.dp),
                            )
                        } else if (!isTvLayout && com.hikari.app.ui.theme.isExpressiveUi()) {
                            Box(
                                Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(MaterialTheme.colorScheme.primaryContainer)
                                    .focusRequester(playFocus)
                                    .clickable { tryPlay(btnEp) }
                                    .padding(horizontal = 14.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Row(
                                    Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                ) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        actionLabel,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        fontWeight = FontWeight.ExtraBold,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontSize = 13.5.sp * (11f / actionLabel.length.toFloat()).coerceIn(0.6f, 1f)
                                        ),
                                    )
                                }
                            }
                            Box(
                                Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                    .clickable { openDlChoice() },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_download),
                                    contentDescription = tr("Download"),
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Row(
                                Modifier
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(if (isSaved) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow)
                                    .clickable(onClick = openLibrary)
                                    .padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    if (isSaved) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                    contentDescription = null,
                                    tint = if (isSaved) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    if (isSaved) tr("Saved") else tr("Library"),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSaved) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                )
                            }
                        } else {
                            Button(
                                onClick = { tryPlay(btnEp) },
                                modifier = Modifier
                                    .weight(1f)
                                    // The remote lands here when the page opens (see
                                    // playFocus above); a no-op on a phone.
                                    .focusRequester(playFocus),
                                contentPadding = PaddingValues(horizontal = 8.dp),
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    actionLabel,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Visible,
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontSize = 13.sp * (11f / actionLabel.length.toFloat()).coerceIn(0.45f, 1f)
                                    ),
                                )
                            }
                            FilledTonalButton(onClick = { openDlChoice() }) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_download),
                                    contentDescription = tr("Download"),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            if (isSaved) {
                                FilledTonalButton(onClick = openLibrary) {
                                    Icon(
                                        Icons.Filled.Favorite,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(tr("Saved"))
                                }
                            } else {
                                OutlinedButton(onClick = openLibrary) {
                                    Icon(
                                        Icons.Filled.FavoriteBorder,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(tr("Library"))
                                }
                            }
                        }
                    }
                    }  // PremiumItem
                }
                }
                if (isVegaPage && !isSeries && vegaMovieOptions.size > 1) {
                    item {
                        com.hikari.app.ui.premium.PremiumItem {
                        VegaOptionPicker(
                            options = vegaMovieOptions.map { it.label },
                            selected = vegaMovieIndex.coerceIn(0, vegaMovieOptions.lastIndex),
                            onPick = { vm.setVegaMovie(it) },
                        )
                        }  // PremiumItem
                    }
                }
                if (!isTvLayout) {
                item {
                    com.hikari.app.ui.premium.PremiumItem {
                    if (isPremiumUi() || com.hikari.app.ui.theme.isExpressiveUi()) {
                        MarkStrip(
                            watched = markWatched,
                            watching = markWatching,
                            later = markLater,
                            onClick = { markSheet = true },
                        )
                    } else {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, bottom = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (markWatched) {
                                MarkChip(tr("Watched"), active = true) { markSheet = true }
                            }
                            if (markWatching) {
                                MarkChip(tr("Watching"), active = true) { markSheet = true }
                            }
                            if (markLater) {
                                MarkChip(tr("Watch later"), active = true) { markSheet = true }
                            }
                            MarkChip(
                                if (markAnything) tr("Change") else tr("Mark"),
                                active = false,
                            ) { markSheet = true }
                        }
                    }
                    }  // PremiumItem
                }
                }
                if (!isTvLayout && "TABS" !in detailStudioCfg.hiddenDetailSections) {
                    item {
                        com.hikari.app.ui.premium.PremiumItem {
                        DetailPillTabs(
                            selected = detailTab,
                            hasEpisodes = hasEpisodesTab,
                            hasCast = extras?.cast?.isNotEmpty() == true,
                            hasProduction = extras?.companies?.isNotEmpty() == true,
                            hasTrailer = extras?.trailers?.isNotEmpty() == true,
                            tabOrder = customCfg.detailTabOrder,
                            onSelect = {
                                pickedDetailTab = it
                            },
                        )
                        }  // PremiumItem
                    }
                }
                if (isTvLayout || detailTab == "details") extras?.details?.let { det ->
                    item {
                        com.hikari.app.ui.premium.PremiumItem {
                        if (isTvLayout) {
                            val detailRows = ArrayList<Pair<String, String>>(8)
                            det.status?.let { detailRows.add(tr("Status") to trStatus(it)) }
                            det.country?.let { detailRows.add(tr("Country") to it) }
                            det.language?.let { detailRows.add(tr("Language") to it) }
                            det.voteCount?.takeIf { it > 0 }?.let {
                                detailRows.add(tr("Votes") to it.toString())
                            }
                            det.releaseDate?.takeIf { it.isNotBlank() }?.let { iso ->
                                detailRows.add(tr("Release Info") to formatReleaseDate(iso))
                            }
                            det.director?.takeIf { it.isNotBlank() }?.let {
                                detailRows.add(tr("Director") to it)
                            }
                            if (det.writers.isNotEmpty()) {
                                detailRows.add(tr("Writers") to det.writers.joinToString(", "))
                            }
                            val allCompanies = extras?.companies.orEmpty()
                            Cs3ShowDetails(
                                rows = detailRows,
                                studioLogos = allCompanies
                                    .filter { !it.isNetwork }
                                    .mapNotNull { it.logoUrl }
                                    .distinct(),
                                networkLogos = allCompanies
                                    .filter { it.isNetwork }
                                    .mapNotNull { it.logoUrl }
                                    .distinct(),
                                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 18.dp),
                            )
                        } else {
                            DetailsBlock(
                                d = det,
                                ratings = if (showDetailRating && !isTvLayout) ratings else emptyList(),
                                hideHeadline = isTvLayout,
                                // The callback stays wired for when the strip
                                // comes back (setting on, phone layout).
                                onRatingClick = { ratingInfo = it },
                            )
                        }
                        }  // PremiumItem
                    }
                }
                // Production companies / networks — one tap opens everything
                // that studio or network made (a TMDB entity grid; see the
                // TmdbSourceType.COMPANY/NETWORK queries). It sits ABOVE the cast
                // row, the order the reference client uses. Phone-only: TV
                // reads them in the hero's own plate row (reference layout),
                // so the page row below would show every studio twice — and
                // the row is skipped when the lookup found nothing.
                if (detailTab == "production") extras?.companies?.takeIf { it.isNotEmpty() }?.let { companies ->
                    item {
                        com.hikari.app.ui.premium.PremiumItem {
                        ProductionRow(companies) { c ->
                            val spec = TmdbSpec(
                                type = if (c.isNetwork) TmdbSourceType.NETWORK
                                else TmdbSourceType.COMPANY,
                                id = c.id,
                                // A network only ever has series; a studio has
                                // both, and "all" makes the grid merge its films
                                // and its shows into one row.
                                media = if (c.isNetwork) "tv" else "all",
                                sort = "popularity.desc",
                                title = c.name,
                            )
                            Routes.safeNavigate(nav, Routes.tmdbGridSpec(spec.encode(), c.name))
                        }
                        }  // PremiumItem
                    }
                }
                // Shelves still resolving with nothing to show yet: skeletons
                // hold each row's place instead of blank space — real rows
                // replace them in place, so nothing stale is ever painted.
                if ((isTvLayout || detailTab == "production") &&
                    extras?.companies.isNullOrEmpty() && !shelvesSettled
                ) {
                    item(key = "shelves-skel-companies") { ShimmerRow() }
                }
                val extrasNow = extras
                if ((isTvLayout || detailTab == "cast") && extrasNow != null && extrasNow.cast.isNotEmpty()) {
                    val cast = extrasNow.cast
                    val characters = extrasNow.castIsCharacters
                    if (isTvLayout) {
                        item {
                            com.hikari.app.ui.premium.PremiumItem {
                            val showAll = cast.size > 8
                            val visible = if (showAll) cast.take(8) else cast
                            Column(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(start = 20.dp, end = 20.dp, top = 18.dp)
                            ) {
                                Cs3CastHeader(
                                    title = tr(if (characters) "Characters" else "Cast & Crew"),
                                    showViewAll = showAll,
                                    onViewAll = { showFullCast = true },
                                )
                                Spacer(Modifier.height(10.dp))
                                LazyRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                ) {
                                    items(visible, key = { "tv-cast-" + it.name }) { member ->
                                        // A character cell searches their ACTOR
                                        // (the searchable name); a cast cell
                                        // searches the actor it already is.
                                        val query = if (characters) member.character ?: member.name else member.name
                                        Cs3ActorCard(
                                            imageUrl = member.profileUrl,
                                            cornerUrl = null,
                                            name = member.name,
                                            sub = member.character?.let { role ->
                                                if (characters) "\uD83C\uDF99 " + tr("Voice: %s").replace("%s", role) else tr(role)
                                            },
                                            roleBadge = null,
                                            onClick = { Routes.safeNavigate(nav, Routes.searchQuery(query)) },
                                            modifier = Modifier.width(108.dp),
                                        )
                                    }
                                    if (showAll) {
                                        item(key = "tv-cast-viewall") {
                                            Cs3ViewAllCastCard(
                                                onClick = { showFullCast = true },
                                                modifier = Modifier.width(108.dp),
                                            )
                                        }
                                    }
                                }
                            }
                            }  // PremiumItem
                        }
                        if (showFullCast) {
                            // The whole roster in a dialog grid — the TV
                            // equivalent of the reference's View All page.
                            item(key = "tv-cast-dialog") {
                                Dialog(onDismissRequest = { showFullCast = false }) {
                                    com.hikari.app.tv.Cs3DialogPanel(
                                        modifier = Modifier
                                            .fillMaxWidth(0.85f)
                                            .fillMaxHeight(0.85f)
                                    ) {
                                        Column(
                                            Modifier
                                                .fillMaxSize()
                                                .padding(24.dp)
                                        ) {
                                            Row(
                                                Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Box(Modifier.weight(1f)) {
                                                    Cs3CastHeader(
                                                        title = tr(if (characters) "Characters" else "Cast & Crew"),
                                                        showViewAll = false,
                                                        onViewAll = {},
                                                    )
                                                }
                                                com.hikari.app.tv.TvObsidianActionButton(
                                                    text = tr("Close"),
                                                    onClick = { showFullCast = false },
                                                )
                                            }
                                            Spacer(Modifier.height(12.dp))
                                            LazyVerticalGrid(
                                                columns = GridCells.Adaptive(140.dp),
                                                modifier = Modifier.fillMaxSize(),
                                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                                verticalArrangement = Arrangement.spacedBy(16.dp),
                                            ) {
                                                gridItems(cast, key = { "tv-castall-" + it.name }) { member ->
                                                    val query = if (characters) member.character ?: member.name else member.name
                                                    Cs3ActorCard(
                                                        imageUrl = member.profileUrl,
                                                        cornerUrl = null,
                                                        name = member.name,
                                                        sub = member.character?.let { role ->
                                                            if (characters) "\uD83C\uDF99 " + tr("Voice: %s").replace("%s", role) else tr(role)
                                                        },
                                                        roleBadge = null,
                                                        onClick = {
                                                            showFullCast = false
                                                            Routes.safeNavigate(nav, Routes.searchQuery(query))
                                                        },
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        item {
                            com.hikari.app.ui.premium.PremiumItem {
                            CastRow(cast, characters = characters) { member ->
                                // A character cell searches their ACTOR (the
                                // searchable name); a cast cell searches the actor
                                // it already is.
                                val query = if (characters) member.character ?: member.name else member.name
                                Routes.safeNavigate(nav, Routes.searchQuery(query))
                            }
                            }  // PremiumItem
                        }
                    }
                }
                if ((isTvLayout || detailTab == "cast") &&
                    (extrasNow == null || extrasNow.cast.isEmpty()) && !shelvesSettled
                ) {
                    item(key = "shelves-skel-cast") { ShimmerRow() }
                }
                if (isTvLayout || detailTab == "trailer") extras?.trailers?.takeIf { it.isNotEmpty() }?.let { trailers ->
                    if (isTvLayout) {
                        item {
                            com.hikari.app.ui.premium.PremiumItem {
                            Column(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(start = 20.dp, end = 20.dp, top = 18.dp)
                            ) {
                                Cs3CountHeader(title = tr("Trailers"), count = trailers.size)
                                Spacer(Modifier.height(10.dp))
                                LazyRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    items(trailers, key = { "tv-trailer-" + it.youtubeKey }) { trailer ->
                                        Cs3TrailerCard(
                                            name = trailer.name,
                                            type = trailer.type,
                                            isOfficial = trailer.type.equals("Trailer", ignoreCase = true) ||
                                                trailer.name.contains("official", ignoreCase = true),
                                            thumbnailUrl = trailer.thumbnailUrl,
                                            onClick = {
                                                openYouTubeVideo(
                                                    context,
                                                    trailer.youtubeKey,
                                                    (m?.title ?: title) + " — " + trailer.name
                                                )
                                            },
                                        )
                                    }
                                }
                            }
                            }  // PremiumItem
                        }
                    } else {
                        item {
                            com.hikari.app.ui.premium.PremiumItem {
                            TrailerRow(trailers) { trailer ->
                                openYouTubeVideo(
                                    context,
                                    trailer.youtubeKey,
                                    (m?.title ?: title) + " — " + trailer.name
                                )
                            }
                            }  // PremiumItem
                        }
                    }
                }
                if ((isTvLayout || detailTab == "trailer") &&
                    extras?.trailers.isNullOrEmpty() && !shelvesSettled
                ) {
                    item(key = "shelves-skel-trailers") { ShimmerRow() }
                }
                if (isTvLayout && tvScreenshots.isNotEmpty()) {
                    item(key = "tv-screenshots") {
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .padding(start = 20.dp, end = 20.dp, top = 18.dp)
                        ) {
                            Cs3CountHeader(title = tr("Screenshots"), count = tvScreenshots.size)
                            Spacer(Modifier.height(10.dp))
                            Cs3ScreenshotsMosaic(
                                screenshots = tvScreenshots,
                                onShotClick = { /* Still: no viewer yet, rail only. */ },
                            )
                        }
                    }
                }
                if (isSeries && !isTvLayout && detailTab == "episodes") {
                    if (isVegaPage && vegaPacks.size > 1) {
                        item {
                            com.hikari.app.ui.premium.PremiumItem {
                            // The picker's position is the LIST position; the
                            // provider's key is the pack's own index (blank
                            // entries are skipped when the list is built, so
                            // the two can differ).
                            val packPos = vegaPacks.indexOfFirst { it.index == vegaPackIndex }
                                .takeIf { it >= 0 } ?: 0
                            VegaOptionPicker(
                                options = vegaPacks.map {
                                    vegaPackLabel(it, vegaPackSummaries[it.index])
                                },
                                selected = packPos,
                                onPick = { vm.setVegaPack(vegaPacks[it].index) },
                            )
                            }  // PremiumItem
                        }
                    }
                    if (seasons.size > 1) {
                        item {
                            com.hikari.app.ui.premium.PremiumItem {
                                SeasonsPosterStrip(
                                    seasons = seasons,
                                    activeSeason = activeSeason,
                                    tmdbSeasons = tmdbSeasons,
                                    fallbackPoster = meta?.posterUrl,
                                    episodeCounts = remember(sortedEps) { sortedEps.groupingBy { it.season }.eachCount() },
                                    preset = customCfg.detailSeasonUiPreset,
                                    onSelect = { s ->
                                        selectedSeason = s
                                        rangeStart = 0
                                    },
                                    modifier = Modifier
                                        .background(com.hikari.app.ui.pageFill(0.98f))
                                        .padding(horizontal = 16.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                    item {
                        com.hikari.app.ui.premium.PremiumItem {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .background(com.hikari.app.ui.pageFill(0.98f))
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                tr("Episodes (%s)").replace("%s", shownEps.size.toString()),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (episodesLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier
                                        .padding(end = 8.dp)
                                        .size(14.dp),
                                    strokeWidth = 2.dp
                                )
                            }
                            Row(
                                Modifier,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                IconButton(
                                    onClick = { epsNewestFirst = !epsNewestFirst },
                                    modifier = Modifier.size(32.dp),
                                ) {
                                    Icon(
                                        if (epsNewestFirst) Icons.Filled.ArrowDownward
                                        else Icons.Filled.ArrowUpward,
                                        contentDescription = if (epsNewestFirst) {
                                            tr("Newest episode first")
                                        } else {
                                            tr("Oldest episode first")
                                        },
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                IconButton(
                                    onClick = { cycleEpisodeView() },
                                    modifier = Modifier.size(32.dp).tvPress(
                                        previewPass = true,
                                        onClick = { cycleEpisodeView() }
                                    )
                                ) {
                                    Icon(
                                        // The button shows the NEXT look: rows → grid → big cards → rows.
                                        when (episodeViewMode) {
                                            0 -> Icons.Filled.GridView
                                            1 -> Icons.Filled.Dashboard
                                            else -> Icons.AutoMirrored.Filled.ViewList
                                        },
                                        contentDescription = when (episodeViewMode) {
                                            0 -> tr("Use episode poster grid")
                                            1 -> tr("Use big episode cards")
                                            else -> tr("Use episode list")
                                        },
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                // Duplicate old season dropdown pill removed: SeasonsPosterStrip above handles season switching.
                                // Episode page picker — only needed once a single
                                // season exceeds 30 episodes (e.g. 600-ep donghua).
                                if (ranges.isNotEmpty()) {
                                    EpisodeRangeBar(
                                        ranges = ranges,
                                        rangeBlock = rangeBlock,
                                        totalEps = shownEps.size,
                                        safeStart = safeStart,
                                        style = activeRangeUiStyle,
                                        expanded = rangeExpanded,
                                        onExpandedChange = { rangeExpanded = it },
                                        onPick = { rangeStart = it },
                                        compact = false,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                        }  // PremiumItem
                    }
                    // Tracker-known state for this title (your status on the
                    // service + how far you watched/read) — nothing when the
                    // title has no tracker entry. Text is built inside item{}
                    // so tr() stays in a @Composable context.
                    if (trackerEntry != null) {
                        item(key = "ep-tracker-state") {
                            val te = trackerEntry!!
                            val tlabel = when (te.status.uppercase()) {
                                "COMPLETED" -> tr("Completed")
                                "CURRENT", "WATCHING", "READING", "REWATCHING" -> tr("Watching")
                                "PLANNING", "PLAN_TO_WATCH", "PLAN TO WATCH" -> tr("Plan to Watch")
                                "PAUSED", "ON_HOLD", "ON HOLD" -> tr("On Hold")
                                "DROPPED" -> tr("Dropped")
                                else -> te.status.replace('_', ' ').lowercase()
                                    .replaceFirstChar { c -> if (c.isLowerCase()) c.uppercaseChar() else c }
                            }
                            val tsrc = te.source.ifBlank { tr("Tracker") }
                            val tprog = if (te.progress > 0 && markIsSeries) {
                                val unit = if (m?.rawType == "manga") tr("Ch %s") else tr("Ep %s")
                                " · " + unit.replace("%s", te.progress.toString())
                            } else ""
                            Text(
                                "$tsrc · $tlabel$tprog",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 16.dp),
                            )
                        }
                    }
                    if (sortedEps.isEmpty()) {
                        item {
                            com.hikari.app.ui.premium.PremiumItem {
                            if (episodesLoading || !episodesLoaded) {
                                Row(
                                    Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp
                                    )
                                    Text(
                                        tr("Loading episodes…"),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            } else {
                                Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                                    Text(
                                        if (episodesFailed) {
                                            tr("Couldn't load the episode list from this extension.")
                                        } else {
                                            tr("No episode list available.")
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    if (episodesFailed) {
                                        Spacer(Modifier.height(6.dp))
                                        OutlinedButton(
                                            onClick = { vm.retryEpisodes() },
                                            contentPadding = PaddingValues(
                                                horizontal = 14.dp,
                                                vertical = 4.dp,
                                            ),
                                        ) {
                                            Text(tr("Try again"))
                                        }
                                    }
                                }
                            }
                            }  // PremiumItem
                        }
                    } else {
                        // Providers that stamp the same poster on every
                        // episode: prefer the TMDB still then, or each row
                        // keeps the identical art and the stills never show.
                        val pageSameArt = pageEps
                            .mapNotNull { it.image?.trim().takeIf { s -> !s.isNullOrBlank() } }
                            .toSet().size <= 1
                        when (activeEpPreset) {
                            com.hikari.app.customization.EpisodeUiPreset.BIG_CAROUSEL -> {
                                // Phone big cards ride a horizontal rail (TV already does).
                                item(key = "ep-big-rail") {
                                    LazyRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        itemsIndexed(
                                            pageEps,
                                            key = { _, ep -> "ep-big-" + ep.season + "-" + ep.number + "-" + ep.id }
                                        ) { _, ep ->
                                            EpisodeBigCard(
                                                ep = ep,
                                                fallbackImage = m?.backdropUrl ?: m?.posterUrl ?: posterUrl,
                                                tmdbStill = tvEpStills[ep.season to ep.number],
                                                tmdbFirst = pageSameArt,
                                                onClick = { tryPlay(ep) },
                                                onDownload = { tryDownload(ep) },
                                                modifier = Modifier.width(300.dp),
                                                sizeScale = tvEpisodeScale,
                                                glass = episodeGlass,
                                                hideSpoilers = antiSpoiler && !isEpSeen(ep),
                                                watchState = epWatchState(ep),
                                                onMarkEpisode = { w -> writeMark(ep, w) },
                                            )
                                        }
                                    }
                                }
                            }
                            com.hikari.app.customization.EpisodeUiPreset.GRID_3 -> {
                                pageEps.chunked(3).forEachIndexed { rowIndex, row ->
                                    item(key = "ep-poster-$rowIndex") {
                                        Row(
                                            Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 5.dp),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            row.forEach { ep ->
                                                EpisodePosterCard(
                                                    ep = ep,
                                                    fallbackImage = m?.backdropUrl ?: m?.posterUrl ?: posterUrl,
                                                    tmdbStill = tvEpStills[ep.season to ep.number],
                                                    tmdbFirst = pageSameArt,
                                                    onClick = { tryPlay(ep) },
                                                    onDownload = { tryDownload(ep) },
                                                    modifier = Modifier.weight(1f),
                                                    sizeScale = tvEpisodeScale,
                                                    glass = episodeGlass,
                                                    hideSpoilers = antiSpoiler && !isEpSeen(ep),
                                                    watchState = epWatchState(ep),
                                                    onMarkEpisode = { w -> writeMark(ep, w) },
                                                )
                                            }
                                            repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                                        }
                                    }
                                }
                            }
                            com.hikari.app.customization.EpisodeUiPreset.COMPACT_NUM -> {
                                pageEps.forEachIndexed { index, ep ->
                                    item(key = "ep-compact-$index") {
                                        com.hikari.app.ui.premium.PremiumItem {
                                            EpisodeCompactRow(
                                                ep = ep,
                                                tmdbRating = tvEpMeta[ep.season to ep.number]?.third,
                                                onClick = { tryPlay(ep) },
                                                onDownload = { tryDownload(ep) },
                                                hideSpoilers = antiSpoiler && !isEpSeen(ep),
                                                watchState = epWatchState(ep),
                                                onMarkEpisode = { w -> writeMark(ep, w) },
                                            )
                                        }
                                    }
                                }
                            }
                            com.hikari.app.customization.EpisodeUiPreset.MINIMAL_TEXT -> {
                                pageEps.forEachIndexed { index, ep ->
                                    item(key = "ep-minimal-$index") {
                                        com.hikari.app.ui.premium.PremiumItem {
                                            EpisodeMinimalRow(
                                                ep = ep,
                                                onClick = { tryPlay(ep) },
                                                onDownload = { tryDownload(ep) },
                                                hideSpoilers = antiSpoiler && !isEpSeen(ep),
                                                watchState = epWatchState(ep),
                                                showDivider = index < pageEps.lastIndex,
                                            )
                                        }
                                    }
                                }
                            }
                            com.hikari.app.customization.EpisodeUiPreset.CINEMA_WIDE -> {
                                pageEps.forEachIndexed { index, ep ->
                                    item(key = "ep-cinema-$index") {
                                        com.hikari.app.ui.premium.PremiumItem {
                                            EpisodeCinemaWideCard(
                                                ep = ep,
                                                fallbackImage = m?.backdropUrl ?: m?.posterUrl ?: posterUrl,
                                                tmdbStill = tvEpStills[ep.season to ep.number],
                                                tmdbOverview = tvEpMeta[ep.season to ep.number]?.second,
                                                tmdbFirst = pageSameArt,
                                                onClick = { tryPlay(ep) },
                                                onDownload = { tryDownload(ep) },
                                                hideSpoilers = antiSpoiler && !isEpSeen(ep),
                                                watchState = epWatchState(ep),
                                            )
                                        }
                                    }
                                }
                            }
                            com.hikari.app.customization.EpisodeUiPreset.LIST -> {
                                pageEps.forEachIndexed { index, ep ->
                                    item(key = "ep-$index") {
                                        com.hikari.app.ui.premium.PremiumItem {
                                        EpisodeRow(
                                            ep,
                                            fallbackImage = m?.backdropUrl ?: m?.posterUrl ?: posterUrl,
                                            tmdbStill = tvEpStills[ep.season to ep.number],
                                            tmdbRating = tvEpMeta[ep.season to ep.number]?.third,
                                            tmdbOverview = tvEpMeta[ep.season to ep.number]?.second,
                                            tmdbFirst = pageSameArt,
                                            onClick = { tryPlay(ep) },
                                            onDownload = { tryDownload(ep) },
                                            sizeScale = tvEpisodeScale,
                                            glass = episodeGlass,
                                            hideSpoilers = antiSpoiler && !isEpSeen(ep),
                                            watchState = epWatchState(ep),
                                            onMarkEpisode = { w -> writeMark(ep, w) },
                                        )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                if (isIptvPage && iptvSiblings.isNotEmpty()) {
                    item {
                        com.hikari.app.ui.premium.PremiumItem {
                        ShelfRow(
                            heading = tr("More from this playlist"),
                            shelf = iptvSiblings,
                            tv = isTvLayout,
                            onClick = { openShelfItem(it) },
                            onSearchHere = {
                                Routes.safeNavigate(nav, Routes.searchInProvider(livePid, it.title))
                            },
                            onGlobalSearch = {
                                Routes.safeNavigate(nav, Routes.searchQuery(it.title))
                            },
                        )
                        }  // PremiumItem
                    }
                }
                extras?.collection?.takeIf { it.items.isNotEmpty() }?.let { coll ->
                    item {
                        com.hikari.app.ui.premium.PremiumItem {
                        ShelfRow(
                            heading = coll.name.ifBlank { tr("Collection") },
                            shelf = coll.items,
                            tv = isTvLayout,
                            onClick = { openShelfItem(it) },
                            onSearchHere = {
                                Routes.safeNavigate(nav, Routes.searchInProvider(livePid, it.title))
                            },
                            onGlobalSearch = {
                                Routes.safeNavigate(nav, Routes.searchQuery(it.title))
                            },
                        )
                        }  // PremiumItem
                    }
                }
                if (related.isNotEmpty()) {
                    item {
                        com.hikari.app.ui.premium.PremiumItem {
                        ShelfRow(
                            heading = if (relatedFromPlugin) tr("Recommended") else tr("Related"),
                            shelf = related,
                            tv = isTvLayout,
                            onClick = { openShelfItem(it) },
                            // The sheet translates the key itself: tr() is
                            // @Composable and may not run in this click lambda.
                            onShowAll = { shelfSheet = (if (relatedFromPlugin) "Recommended" else "Related") to related },
                            onSearchHere = {
                                Routes.safeNavigate(nav, Routes.searchInProvider(livePid, it.title))
                            },
                            onGlobalSearch = {
                                Routes.safeNavigate(nav, Routes.searchQuery(it.title))
                            },
                        )
                        }  // PremiumItem
                    }
                }
                if (similar.isNotEmpty()) {
                    item {
                        com.hikari.app.ui.premium.PremiumItem {
                        ShelfRow(
                            heading = tr("Similar"),
                            shelf = similar,
                            tv = isTvLayout,
                            onClick = { openShelfItem(it) },
                            onShowAll = { shelfSheet = "Similar" to similar },
                            onSearchHere = {
                                Routes.safeNavigate(nav, Routes.searchInProvider(livePid, it.title))
                            },
                            onGlobalSearch = {
                                Routes.safeNavigate(nav, Routes.searchQuery(it.title))
                            },
                        )
                        }  // PremiumItem
                    }
                }
                if (recommended.isNotEmpty()) {
                    item {
                        com.hikari.app.ui.premium.PremiumItem {
                        ShelfRow(
                            heading = tr("Recommended"),
                            shelf = recommended,
                            tv = isTvLayout,
                            onClick = { openShelfItem(it) },
                            onShowAll = { shelfSheet = "Recommended" to recommended },
                            onSearchHere = {
                                Routes.safeNavigate(nav, Routes.searchInProvider(livePid, it.title))
                            },
                            onGlobalSearch = {
                                Routes.safeNavigate(nav, Routes.searchQuery(it.title))
                            },
                        )
                        }  // PremiumItem
                    }
                }
                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }
    }

    if (!isTvLayout && (isPremiumUi() || com.hikari.app.ui.theme.isExpressiveUi())) {
        // Opaque (the old translucent sheet let the page text show through the
        // bar) and animated in/out instead of popping at the scroll threshold.
        val isExprTop = com.hikari.app.ui.theme.isExpressiveUi()
        val palTop = if (isExprTop) null else rememberPremiumPalette()
        androidx.compose.animation.AnimatedVisibility(
            visible = headerProgress > 0.52f,
            modifier = Modifier.align(Alignment.TopCenter),
            enter = androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(220)) +
                androidx.compose.animation.slideInVertically(androidx.compose.animation.core.tween(280)) { -it / 3 },
            exit = androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(160)) +
                androidx.compose.animation.slideOutVertically(androidx.compose.animation.core.tween(200)) { -it / 3 },
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(
                        when {
                            isExprTop -> MaterialTheme.colorScheme.surface
                            palTop != null && palTop.canvas.alpha >= 0.99f -> palTop.canvas
                            else -> Color(0xFF07080D)
                        }
                    )
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .height(56.dp)
                        .padding(horizontal = 12.dp)
                ) {
                    PremiumIconPill(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = tr("Back"),
                        onClick = { nav.popBackStack() },
                        size = 38.dp,
                        modifier = Modifier.align(Alignment.CenterStart),
                    )
                    if (heroLogoEff.isNullOrBlank()) {
                        Text(
                            m?.title ?: title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(horizontal = 52.dp),
                        )
                    }
                }
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(0.75.dp)
                        .background(
                            when {
                                isExprTop -> Color.Transparent
                                palTop != null -> palTop.divider
                                else -> Color.Transparent
                            }
                        )
                )
            }
        }
    } else if (headerProgress > 0.6f) {
        IconButton(
            onClick = { nav.popBackStack() },
            modifier = Modifier.align(Alignment.TopStart).padding(4.dp),
        ) {
            Icon(
                Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = tr("Back"),
                tint = MaterialTheme.colorScheme.onSurface,
            )
        }
    }

    val logoArt = heroLogoEff
    val activeDetailTplForLogo = if (!isTvLayout && detailStudioCfg.studioHubEnabled) {
        detailStudioCfg.detailUiTemplate
    } else com.hikari.app.customization.DetailUiTemplate.CLASSIC
    // Never draw the floating Classic hero logo overlay on redesigned Detail layouts
    // (it overlapped genres, Watching strip, and tab bars in POSTER_SPLIT / etc.).
    if (!logoArt.isNullOrBlank() && !(isTvLayout && episodePosterStyle) &&
        activeDetailTplForLogo == com.hikari.app.customization.DetailUiTemplate.CLASSIC
    ) {
        val logoHPx = logoSizePx.toFloat()
        val gapPx = with(density) { 10.dp.toPx() }
        val topInsetPx = with(density) { statusBarTop.toPx() }
        val pinnedTop = topInsetPx + gapPx / 2f
        val restTop = (headerPx - logoHPx - gapPx).coerceAtLeast(pinnedTop)
        val topPx = restTop + (pinnedTop - restTop) * headerProgress
        AsyncImage(
            model = PosterLoader.model(logoArt),
            // The title, for a screen reader: the visible title on this page IS
            // this image once it is drawn (the text one is not repeated).
            contentDescription = m?.title ?: title,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth(logoFrac)
                .onSizeChanged { logoSizePx = it.height }
                .offset { IntOffset(0, topPx.roundToInt()) },
        )
    }

    val loadingTmdb = rememberHeaderTmdbArts(m).firstOrNull()
    if (showLoadingBanner) {
        PlayLoadingBanner(
            title = artTitle,
            episodeLabel = selectedEp?.let {
                if (it.season > 1) "S${it.season} E${it.number}"
                else tr("Episode %s").replace("%s", it.number.toString())
            },
            detail = selectedEp?.name?.takeIf { it.isNotBlank() },
            // Plural TMDB (/images) first — the header's own image — then the
            // single backdrop_path, then the provider art.
            image = loadingTmdb?.takeIf { it.isNotBlank() }
                ?: (m?.let { Artwork.backdrop(it) })?.takeIf { it.isNotBlank() }
                ?: (m?.backdropUrl?.takeIf { it.isNotBlank() }) ?: posterUrl,
            // The title's own wordmark, drawn instead of the text title when the
            // setting is on and this title has one (see LoadingTitleBlock).
            logo = if (loadingLogoOn) heroLogo else null,
            logoPercent = loadingLogoPercent,
            tvLayout = isTvLayout,
        )
    }

    val opening = shelfOpening
    if (opening != null) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.55f)),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator()
                Text(
                    tr("Opening %s…").replace("%s", opening),
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 12.dp, start = 24.dp, end = 24.dp)
                )
            }
        }
    }

    ratingInfo?.let { info ->
        RatingDetailDialog(info) { ratingInfo = null }
    }

   if (scopeAskShow) {
        val originName = providers.firstOrNull { it.config.id == livePid }?.config?.name?.ifBlank { null } ?: livePid
        // Trackers (Simkl, AniList…) carry no servers, so offering "this
        // extension only" for them is a dead option that can only ever
        // return nothing.
        val originIsTracker = livePid.lowercase() in setOf(
            "anilist", "simkl", "mal", "kitsu", "shikimori", "trakt",
        )
        ChoiceDialog(
            title = if (scopeAskPending?.third == true) tr("Where should download search?") else tr("Where should playback search?"),
            items = buildList {
                if (!originIsTracker) {
                    add(com.hikari.app.ui.components.ChoiceItem(key = "origin", label = tr("This extension only"), supporting = originName))
                }
                add(com.hikari.app.ui.components.ChoiceItem(key = "selected", label = tr("My selected servers"), supporting = tr("Your Server search choices")))
            },
            selectedKey = null,
            onPick = { key ->
                if (key == "origin") {
                    com.hikari.app.data.SearchScope.oneShotOriginOnly = livePid
                    pendingNarrowTo = livePid
                } else {
                    com.hikari.app.data.SearchScope.oneShotOriginOnly = null
                    pendingNarrowTo = null
                }
                scopeAskArmed = true
                scopeAskShow = false
                val pending = scopeAskPending
                scopeAskPending = null
                if (pending != null) openStreams(pending.first, pending.second, pending.third)
            },
            onDismiss = { scopeAskShow = false },
        )
    }

    // Full grid of a Related/Similar/Recommended row: same cells, same taps,
    // just every item instead of the first screenful. Tapping a poster opens
    // it exactly like tapping it in the row, then the sheet goes away.
    shelfSheet?.let { (sheetTitleKey, sheetItems) ->
        val isExprSheet = !isTvLayout && com.hikari.app.ui.theme.isExpressiveUi()
        val premSheet = !isTvLayout && (isPremiumUi() || isExprSheet)
        val palSheet = if (premSheet && !isExprSheet) rememberPremiumPalette() else null
        ModalBottomSheet(
            onDismissRequest = { shelfSheet = null },
            containerColor = if (premSheet && palSheet != null) palSheet.sheetBottom else MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface,
            shape = RoundedCornerShape(topStart = if (premSheet) 28.dp else 20.dp, topEnd = if (premSheet) 28.dp else 20.dp),
        ) {
            Text(
                tr(sheetTitleKey),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            Text(
                tr("%s titles").replace("%s", sheetItems.size.toString()),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
            Spacer(Modifier.height(8.dp))
            val sheetCinema = rememberPosterStyle().isCinema(isTvLayout)
            LazyVerticalGrid(
                columns = GridCells.Fixed(if (sheetCinema) 2 else 3),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                gridItems(sheetItems.distinctBy { it.uniqueId }, key = { it.uniqueId }) { item ->
                    ShelfCell(
                        item = item,
                        tv = isTvLayout,
                        onClick = { shelfSheet = null; openShelfItem(item) },
                        onSearchHere = {
                            shelfSheet = null
                            Routes.safeNavigate(nav, Routes.searchInProvider(livePid, item.title))
                        },
                        onGlobalSearch = {
                            shelfSheet = null
                            Routes.safeNavigate(nav, Routes.searchQuery(item.title))
                        },
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showSheet) {
        val isExprSrv = !isTvLayout && com.hikari.app.ui.theme.isExpressiveUi()
        val premSrv = !isTvLayout && (isPremiumUi() || isExprSrv)
        val palSrv = if (premSrv && !isExprSrv) rememberPremiumPalette() else null
        ModalBottomSheet(
            onDismissRequest = {
                showSheet = false
                // Backed out of the server page without playing: the whole
                // search stops here — pass, sweep and pending work. A launched
                // player hides the sheet on its own way up (never through this
                // path), so a playing title keeps its background search for
                // picking other servers.
                if (!playerLaunched && sessionId.isNotBlank()) {
                    vm.abandonLiveSearch(sessionId, m, selectedEp)
                }
            },
            containerColor = if (premSrv && palSrv != null) palSrv.sheetBottom else MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface,
            shape = RoundedCornerShape(topStart = if (premSrv) 28.dp else 20.dp, topEnd = if (premSrv) 28.dp else 20.dp),
        ) {
            Text(
                selectedEp?.let { if (it.season > 1) "S${it.season} E${it.number}" else "Episode ${it.number}" }
                    ?: tr("Playback sources"),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            Text(
                m?.title ?: title,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
            Spacer(Modifier.height(8.dp))
            when {
                streams.isEmpty() && loadingStreams -> Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator()
                    Spacer(Modifier.height(10.dp))
                    Text(
                        run {
                            val originName = providers.firstOrNull { it.config.id == (m?.providerId ?: providerId) }
                                ?.config?.name?.ifBlank { null }
                            if (originName != null) "Please wait — searching $originName for servers…"
                            else tr("Please wait — servers are loading…")
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        tr("Servers will appear here the moment the first one is found."),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                streams.isEmpty() -> Column(
                    Modifier
                        .padding(24.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        tr("No playable sources found."),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (!com.hikari.app.net.NetTuning.slowConnection) {
                        Text(
                            tr("On mobile data or a slow connection? Turn on " + "\"Slow connection mode\" in Settings, then search again."),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                    if (lastSearchNarrowed) {
                        Button(
                            onClick = {
                                com.hikari.app.data.SearchScope.oneShotOriginOnly = null
                                scopeAskArmed = true
                                lastSearchNarrowed = false
                                openStreams(selectedEp, 0L, false)
                            },
                            modifier = Modifier.padding(top = 12.dp),
                        ) {
                            Text(tr("Search all my servers instead"))
                        }
                    }
                    if (searchedProviders > 0) {
                        Text(
                            I18n.t(
                                    if (searchedProviders == 1) "Searched %s addon for sources."
                                    else "Searched %s addons for sources."
                                ).replace("%s", searchedProviders.toString()),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                    val err = streamError
                    if (err != null) {
                        Text(
                            err,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                    val diagLines = providers
                        .filter { it.config.enabled }
                        .mapNotNull { providerOutcomeLine(it) }
                        .take(20)
                    if (diagLines.isNotEmpty()) {
                        Text(
                            tr("Per-extension results:"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 12.dp)
                        )
                        diagLines.forEach { l ->
                            Text(
                                l,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                    }
                    val fLog = com.hikari.app.nuvio.NuvioRuntime.fetchLogSnapshot().takeLast(24)
                    if (fLog.isNotEmpty()) {
                        Text(
                            tr("Fetch log:"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 12.dp)
                        )
                        fLog.forEach { l ->
                            Text(
                                l,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                    }
                    val nuvioReport = nuvioReportLines(providers)
                    if (nuvioReport.isNotEmpty()) {
                        Text(
                            tr("Nuvio engines:"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 12.dp)
                        )
                        nuvioReport.forEach { l ->
                            Text(
                                l,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                    }
                }
                else -> Column(Modifier.fillMaxWidth()) {
                    if (loadingStreams) {
                        Text(
                            I18n.t("Found %s — still searching…").replace("%s", streams.size.toString()),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                        )
                    }
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 400.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(if (premSrv) 8.dp else 0.dp),
                    ) {
                        itemsIndexed(streams) { index, s ->
                        val enabled = when {
                            s.ytId != null -> true
                            s.externalUrl -> s.url.isNotBlank()
                            s.isTorrent -> true
                            else -> s.url.isNotBlank()
                        }
                        val onPickServer: () -> Unit = {
                            when {
                                s.ytId != null -> {
                                    showSheet = false
                                    context.startActivity(
                                        Intent(context, WebViewActivity::class.java).apply {
                                            putExtra("url", "https://www.youtube.com/watch?v=${s.ytId}")
                                            putExtra("title", (m?.title ?: title) + " — YouTube")
                                        }
                                    )
                                }
                                s.externalUrl -> {
                                    showSheet = false
                                    context.startActivity(
                                        Intent(context, WebViewActivity::class.java).apply {
                                            putExtra("url", s.url)
                                            putExtra("title", m?.title ?: title)
                                        }
                                    )
                                }
                                else -> {
                                    showSheet = false
                                    val key = s.infoHash ?: s.url
                                    val others = streams.filter { o ->
                                        (o.infoHash ?: o.url) != key &&
                                            o.ytId == null && !o.externalUrl &&
                                            (o.url.isNotBlank() || o.isTorrent)
                                    }
                                    launchPlayer(listOf(s) + others, selectedEp, sessionId, pendingStartPos, false)
                                }
                            }
                        }
                        val serverType = when {
                            s.isTorrent -> tr("Torrent — streams from peers")
                            s.ytId != null -> "YouTube"
                            s.externalUrl -> tr("Opens in web view")
                            s.url.contains(".m3u8", true) -> "HLS"
                            else -> "Direct"
                        }
                        if (premSrv && palSrv != null) {
                            PremiumBentoCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .premiumStagger(index, 26),
                                shape = RoundedCornerShape(16.dp),
                                onClick = if (enabled) onPickServer else null,
                            ) {
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Box(
                                        Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(palSrv.pillBg)
                                            .border(1.dp, palSrv.accentRim, CircleShape),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            if (s.isTorrent) Icons.Filled.Warning else Icons.Filled.PlayArrow,
                                            contentDescription = null,
                                            tint = if (enabled) palSrv.accentStart else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            s.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            serverType,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palSrv.accentStart,
                                        )
                                    }
                                }
                            }
                        } else {
                            ListItem(
                                headlineContent = { Text(s.name) },
                                supportingContent = { Text(serverType) },
                                leadingContent = {
                                    Icon(
                                        if (s.isTorrent) Icons.Filled.Warning else Icons.Filled.PlayArrow,
                                        contentDescription = null,
                                        tint = if (enabled) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(enabled = enabled, onClick = onPickServer)
                            )
                        }
                    }
                    }
                    val nuvioReport = nuvioReportLines(providers)
                    if (nuvioReport.isNotEmpty()) {
                        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
                            Text(
                                (if (nuvioReportOpen) "▾ " else "▸ ") + nuvioReport.first(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .clickable { nuvioReportOpen = !nuvioReportOpen }
                                    .padding(vertical = 6.dp)
                            )
                            if (nuvioReportOpen) {
                                nuvioReport.drop(1).forEach { l ->
                                    Text(
                                        l,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(top = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                    if (loadingStreams) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                tr("Searching for more servers…"),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun vegaPackLabel(
    pack: com.hikari.app.providers.vega.VegaPack,
    summary: com.hikari.app.providers.vega.VegaPackSummary?,
): String {
    val verbatim = pack.title.ifBlank {
        tr("Option %s").replace("%s", (pack.index + 1).toString())
    }
    val qualityPart = pack.quality.trim().takeIf { it.isNotBlank() }
        ?.takeUnless { verbatim.contains(it, ignoreCase = true) }
    if (summary == null || summary.episodeCount <= 0) {
        return if (qualityPart != null) "$verbatim • $qualityPart" else verbatim
    }
    val seasonPart = when (summary.seasons.size) {
        0 -> null
        1 -> seasonTitle(summary.seasons[0])
        else -> tr("Seasons %s–%s")
            .replaceFirst("%s", summary.seasons.first().toString())
            .replaceFirst("%s", summary.seasons.last().toString())
    }
    val countPart = tr("%s episodes").replace("%s", summary.episodeCount.toString())
    return listOfNotNull(seasonPart, qualityPart, countPart).joinToString(" • ").ifBlank { verbatim }
}

@Composable
private fun VegaOptionPicker(
    options: List<String>,
    selected: Int,
    onPick: (Int) -> Unit,
) {
    if (options.size <= 1) return
    var expanded by remember { safeStateOf(false) }
    val at = selected.coerceIn(0, options.lastIndex)
    Box(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
    ) {
        OutlinedButton(
            onClick = { expanded = true },
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(options[at], maxLines = 1)
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEachIndexed { i, label ->
                DropdownMenuItem(
                    text = { Text(label) },
                    onClick = {
                        expanded = false
                        onPick(i)
                    }
                )
            }
        }
    }
}

@Composable
private fun PlayLoadingBanner(
    title: String,
    episodeLabel: String?,
    detail: String?,
    image: String?,
    /** The title's own wordmark art, or null/blank when it has none. */
    logo: String? = null,
    /** How big that wordmark is drawn, in percent of its default (see
     *  AppStore.DEFAULT_LOADING_LOGO_SIZE). */
    logoPercent: Int = 100,
    tvLayout: Boolean = false,
) {
    val style = rememberLoadingStyle()
    val effects = rememberLoadingEffect()
    if (tvLayout) {
        CinematicLoadingCard(title, episodeLabel, detail, image, logo, logoPercent, effects, tvLayout = true)
        return
    }
    when (LoadingStyles.normalize(style)) {
        LoadingStyles.MINIMAL -> MinimalLoadingCard(title, episodeLabel, detail, logo, logoPercent, effects)
        LoadingStyles.SPOTLIGHT -> SpotlightLoadingCard(title, episodeLabel, detail, image, logo, logoPercent, effects)
        LoadingStyles.POSTER -> PosterLoadingCard(title, episodeLabel, detail, image, logo, logoPercent, effects)
        else -> CinematicLoadingCard(title, episodeLabel, detail, image, logo, logoPercent, effects)
    }
}

/** The chosen "finding your server" look (Settings → App Layout). Read once per
 *  composition, so the card is drawn in the right style from its first frame
 *  instead of flashing the default one. */
@Composable
private fun rememberLoadingStyle(): String {
    val app = androidx.compose.ui.platform.LocalContext.current.applicationContext as HikariApp
    val flow = remember(app) { app.store.loadingStyleFlow() }
    return remember(flow) { flow }.collectAsState(initial = LoadingStyles.POSTER).value
}

/** The treatment(s) drawn over that card (Settings → App Layout → Loading screen
 *  → Effect), read the same way — see [com.hikari.app.ui.LoadingEffects]. */
@Composable
private fun rememberLoadingEffect(): Set<String> {
    val app = androidx.compose.ui.platform.LocalContext.current.applicationContext as HikariApp
    val flow = remember(app) { app.store.loadingEffectsFlow() }
    return remember(flow) { flow }
        .collectAsState(initial = emptySet<String>()).value
}

/** The colour the cover's aura ring is drawn in (Settings → App Layout →
 *  Loading screen → Aura ring colour), read the same way as the style and the
 *  effects — one read per cover, so the ring is the right colour on its first
 *  frame. See [com.hikari.app.ui.AuraColors]. */
@Composable
private fun rememberLoadingAuraColor(): String {
    val app = androidx.compose.ui.platform.LocalContext.current.applicationContext as HikariApp
    val flow = remember(app) { app.store.loadingAuraColorFlow() }
    return remember(flow) { flow }
        .collectAsState(initial = com.hikari.app.ui.AuraColors.THEME).value
}

@Composable
private fun rememberLoadingCoverBrush(hasArtwork: Boolean): Brush {
    val cs = MaterialTheme.colorScheme
    // Slightly lighter at the top (where the title block lives) than at the
    // very bottom, so the card has a direction instead of being a flat plate.
    val surfaceVariant = cs.surfaceVariant
    val surface = cs.surface
    val background = cs.background
    return remember(hasArtwork, surfaceVariant, surface, background) {
        if (hasArtwork) {
            SolidColor(Color.Black)
        } else {
            val top = if (surfaceVariant == surface && surface == background) {
                surfaceVariant.copy(alpha = 0.85f)
            } else {
                surfaceVariant
            }
            Brush.verticalGradient(listOf(top, surface, background))
        }
    }
}

@Composable
private fun LoadingStatusLine(
    tint: Color,
    dim: Color,
    centered: Boolean = true,
    statusText: String = tr("Finding the best server…"),
) {
    Column(
        horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start,
        modifier = Modifier.padding(horizontal = 24.dp),
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(26.dp),
            strokeWidth = 3.dp,
            color = tint,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            statusText,
            style = MaterialTheme.typography.labelMedium,
            color = dim,
            textAlign = if (centered) TextAlign.Center else TextAlign.Start,
        )
    }
}

@Composable
private fun LoadingCoverEffect(effects: Set<String>, accent: Color) {
    val auraColor = com.hikari.app.ui.AuraColors.color(rememberLoadingAuraColor(), accent)
    val chosen = com.hikari.app.ui.LoadingEffects.normalizeSet(effects)
    if (com.hikari.app.ui.LoadingEffects.AURA in chosen) {
        val clock = rememberInfiniteTransition(label = "loading-aura")
        val breathe by clock.animateFloat(
            initialValue = 0.34f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(1700, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "breathe",
        )
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = breathe },
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(LoadingAuraInset)
                    .border(
                        14.dp,
                        auraColor.copy(alpha = 0.20f),
                        RoundedCornerShape(26.dp),
                    )
            )
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(LoadingAuraInset)
                    .border(
                        2.dp,
                        Brush.linearGradient(listOf(auraColor, auraColor.copy(alpha = 0.45f), auraColor)),
                        RoundedCornerShape(26.dp),
                    )
            )
        }
    }

    if (com.hikari.app.ui.LoadingEffects.SHEEN in chosen) {
        // A band of light crossing the cover, the way a glossy print does when
        // the light catches it.
        val clock = rememberInfiniteTransition(label = "loading-sheen")
        val sweep by clock.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(2800, easing = LinearEasing)),
            label = "sweep",
        )
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    // Read INSIDE the layer: a moving sheen invalidates this
                    // drawing layer only, never the composition.
                    translationX = -size.width + sweep * size.width * 2f
                    rotationZ = 16f
                }
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.16f),
                            Color.Transparent,
                        )
                    )
                )
        )
    }

    if (com.hikari.app.ui.LoadingEffects.FRAME in chosen) {
        // A gallery mat: a hairline mount around the cover, drawn just inside
        // the aura ring when both are chosen (see [LoadingAuraInset]).
        Box(
            Modifier
                .fillMaxSize()
                .padding(LoadingFrameInset)
                .border(
                    1.dp,
                    Color.White.copy(alpha = 0.22f),
                    RoundedCornerShape(18.dp),
                )
        )
    }

    if (com.hikari.app.ui.LoadingEffects.GLOW in chosen) {
        // The accent bloom behind the title, swelling and fading.
        val clock = rememberInfiniteTransition(label = "loading-glow")
        val pool by clock.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(3200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "pool",
        )
        Canvas(Modifier.fillMaxSize()) {
            val r = kotlin.math.min(size.width, size.height) * (0.34f + pool * 0.10f)
            val center = Offset(size.width / 2f, size.height * 0.42f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accent.copy(alpha = 0.18f + 0.22f * pool),
                        accent.copy(alpha = 0.10f * pool),
                        Color.Transparent,
                    ),
                    center = center,
                    radius = r,
                ),
                radius = r,
                center = center,
            )
        }
    }
}

private val LoadingAuraInset = 8.dp
private val LoadingFrameInset = 18.dp

/** CINEMATIC — the original look: the backdrop drifting slowly under a heavy
 *  scrim, the title breathing in and out, the status line at the bottom. */
@Composable
private fun CinematicLoadingCard(
    title: String,
    episodeLabel: String?,
    detail: String?,
    image: String?,
    logo: String?,
    logoPercent: Int,
    effects: Set<String>,
    tvLayout: Boolean = false,
) {
    val transition = rememberInfiniteTransition()
    val breath by transition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        )
    )
    val drift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12_000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        )
    )
    val model = PosterLoader.model(image?.takeIf { it.isNotBlank() })
    val cover = rememberLoadingCoverBrush(model != null)
    Box(Modifier.fillMaxSize().background(cover)) {
        if (model != null) {
            AsyncImage(
                model = model,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val s = if (tvLayout) 1f else 1f + drift * 0.12f
                        scaleX = s
                        scaleY = s
                        alpha = if (tvLayout) 0.82f else 0.62f
                    }
            )
        }
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    // Over artwork the scrim keeps the title legible; over the
                    // no-artwork wash it would only re-blacken the screen we
                    // just lifted, so it is kept very light in that case.
                    if (model != null) {
                        Brush.verticalGradient(
                            listOf(Color(0xE6000000), Color(0x40000000), Color(0xE6000000))
                        )
                    } else {
                        Brush.verticalGradient(
                            listOf(Color(0x33000000), Color(0x00000000), Color(0x59000000))
                        )
                    }
                )
        )
        Column(
            Modifier
                .align(Alignment.Center)
                .padding(horizontal = 32.dp)
                .graphicsLayer {
                    scaleX = breath
                    scaleY = breath
                },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            LoadingTitleBlock(
                title,
                episodeLabel,
                detail,
                logo,
                logoPercent,
                maxLogoHeight = if (tvLayout) 280.dp else 148.dp,
                logoWidthFraction = if (tvLayout) 0.82f else 0.78f,
            ) { Color(0xFFF5C569) }
        }
        Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 56.dp)) {
            LoadingStatusLine(
                Color(0xFFF5C569),
                Color(0xCCFFFFFF),
                statusText = if (tvLayout) tr("Buffering…") else tr("Finding the best server…"),
            )
        }
        // The chosen loading treatments, over everything the style just drew
        // (Settings → App Layout → Loading screen → Effect).
        LoadingCoverEffect(effects, Color(0xFFF5C569))
    }
}

@Composable
private fun LoadingTitleBlock(
    title: String,
    episodeLabel: String?,
    detail: String?,
    /** The title's own wordmark art, or null/blank when it has none (or the
     *  user turned it off) — the text title is then drawn instead. */
    logo: String? = null,
    logoPercent: Int = 100,
    maxLogoHeight: androidx.compose.ui.unit.Dp = 148.dp,
    logoWidthFraction: Float = 0.78f,
    accent: () -> Color,
) {
    val logoModel = PosterLoader.model(logo?.takeIf { it.isNotBlank() })
    if (logoModel != null) {
        AsyncImage(
            model = logoModel,
            contentDescription = title,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                // 100% is a little under the full width of the card, which is
                // about the size a text title occupied; the slider moves it
                // either way from there (50%…160%).
                .fillMaxWidth(
                    (logoWidthFraction * (logoPercent.coerceIn(50, 160) / 100f)).coerceIn(0.2f, 1f)
                )
                .heightIn(max = maxLogoHeight)
        )
    } else {
        Text(
            title.uppercase(),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            textAlign = TextAlign.Center
        )
    }
    if (!episodeLabel.isNullOrBlank()) {
        Text(
            episodeLabel,
            style = MaterialTheme.typography.titleMedium,
            color = accent(),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp)
        )
    }
    if (!detail.isNullOrBlank()) {
        Text(
            detail,
            style = MaterialTheme.typography.bodyMedium,
            color = Color(0xCCFFFFFF),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 6.dp)
        )
    }
}

/** SPOTLIGHT — no artwork: the accent blooms behind the title and a light
 *  sweeps across it, so the card is about the TITLE rather than the art. The
 *  title breathes more slowly and further than Cinematic's. */
@Composable
private fun SpotlightLoadingCard(
    title: String,
    episodeLabel: String?,
    detail: String?,
    image: String?,
    logo: String?,
    logoPercent: Int,
    effects: Set<String>,
) {
    val accent = MaterialTheme.colorScheme.primary
    val glowStart = MaterialTheme.colorScheme.tertiary
    val transition = rememberInfiniteTransition()
    val breath by transition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.10f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        )
    )
    // The pool of light behind the title grows and fades, in step with the
    // title's own breathing so the two read as one object.
    val pool by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        )
    )
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        Canvas(Modifier.fillMaxSize()) {
            val r = kotlin.math.min(size.width, size.height) * (0.34f + pool * 0.06f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accent.copy(alpha = 0.34f),
                        glowStart.copy(alpha = 0.16f),
                        Color.Transparent,
                    ),
                    center = Offset(size.width / 2f, size.height * 0.42f),
                    radius = r,
                ),
                radius = r,
                center = Offset(size.width / 2f, size.height * 0.42f),
            )
        }
        Column(
            Modifier
                .align(Alignment.Center)
                .padding(horizontal = 32.dp)
                .graphicsLayer {
                    scaleX = breath
                    scaleY = breath
                },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            LoadingTitleBlock(title, episodeLabel, detail, logo, logoPercent) { accent }
        }
        Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 56.dp)) {
            LoadingStatusLine(accent, Color(0xCCFFFFFF))
        }
        // The chosen loading treatments — on this style the accent blooms are
        // drawn over the title's own pool of light.
        LoadingCoverEffect(effects, accent)
    }
}

/** POSTER — the title's poster on a glass card, with a progress bar. The art
 *  is shown at its own 2:3 shape, so nothing is cropped and a portrait poster
 *  reads the way the user knows it. */
@Composable
private fun PosterLoadingCard(
    title: String,
    episodeLabel: String?,
    detail: String?,
    image: String?,
    logo: String?,
    logoPercent: Int,
    effects: Set<String>,
) {
    val accent = MaterialTheme.colorScheme.primary
    val transition = rememberInfiniteTransition()
    // A slow rise-and-settle, so the card is alive without being busy.
    val lift by transition.animateFloat(
        initialValue = -4f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        )
    )
    val model = PosterLoader.model(image?.takeIf { it.isNotBlank() })
    val cover = rememberLoadingCoverBrush(model != null)
    Box(Modifier.fillMaxSize().background(cover)) {
        // The same art, blown up and dimmed, fills the frame so the card floats
        // on its own artwork instead of on flat black.
        if (model != null) {
            AsyncImage(
                model = model,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = 1.35f
                        scaleY = 1.35f
                        alpha = 0.20f
                    }
            )
        }
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    MaterialTheme.colorScheme.background
                        .copy(alpha = if (model != null) 0.55f else 0f)
                )
        )
        Column(
            Modifier
                .align(Alignment.Center)
                .padding(horizontal = 30.dp)
                .graphicsLayer { translationY = lift }
                    .clip(GlassShape)
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.92f))
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f), GlassShape)
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (model != null) {
                    AsyncImage(
                        model = model,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(width = 128.dp, height = 192.dp)
                            .clip(RoundedCornerShape(10.dp)),
                    )
                    Spacer(Modifier.height(14.dp))
                }
                LoadingTitleBlock(title, episodeLabel, detail, logo, logoPercent) { accent }
                Spacer(Modifier.height(14.dp))
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = accent,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    tr("Finding the best server…"),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
        }
        // The chosen loading treatments, over the glass card and its poster.
        LoadingCoverEffect(effects, accent)
    }
}

/** MINIMAL — flat background, a small title, the status line. Nothing moves
 *  except the spinner, which is the point: the quietest way to say "working". */
@Composable
private fun MinimalLoadingCard(
    title: String,
    episodeLabel: String?,
    detail: String?,
    logo: String?,
    logoPercent: Int,
    effects: Set<String>,
) {
    val accent = MaterialTheme.colorScheme.primary
    Box(
        Modifier
            .fillMaxSize()
            // Keep the premium backdrop/aurora visible while the page loads
            // instead of flashing an opaque rectangle over it.
            .background(
                if (com.hikari.app.customization.HikariCustomStore.config.collectAsState().value.let { it.detailOled || it.pureBlackSurfaces }) Color.Black
                else com.hikari.app.ui.theme.pageBackground(),
            )
    ) {
        Column(
            Modifier
                .align(Alignment.Center)
                .padding(horizontal = 20.dp)
                .padding(horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
                val logoModel = PosterLoader.model(logo?.takeIf { it.isNotBlank() })
                if (logoModel != null) {
                    AsyncImage(
                        model = logoModel,
                        contentDescription = title,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth(
                                (0.62f * (logoPercent.coerceIn(50, 160) / 100f))
                                    .coerceIn(0.2f, 1f)
                            )
                            .heightIn(max = 120.dp)
                    )
                } else {
                    Text(
                        title.uppercase(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                val sub = listOfNotNull(
                    episodeLabel?.takeIf { it.isNotBlank() },
                    detail?.takeIf { it.isNotBlank() },
                ).joinToString("  ·  ")
                if (sub.isNotBlank()) {
                    Text(
                        sub,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
                Spacer(Modifier.height(26.dp))
                LoadingStatusLine(accent, MaterialTheme.colorScheme.onSurfaceVariant)
        }
        // The chosen loading treatments. On this style they are the whole point:
        // without them the card is a title and a spinner and nothing else.
        LoadingCoverEffect(effects, accent)
    }
}

/** Builds the PlayerActivity "sources" JSON payload for the given streams,
 *  carrying torrent metadata so the player can spin up TorrServer. */
private fun playerPayload(streams: List<StreamSource>): String? = runCatching {
    JSONArray().apply {
        streams.forEach { s ->
            put(
                JSONObject()
                    .put("name", s.name)
                    .put("url", s.url)
                    .put("headers", JSONObject(s.headers))
                    .put("isM3u8", s.isM3u8)
                    .put("isMpd", s.isMpd)
                    .put("isSs", s.isSs)
                    .put("isTorrent", s.isTorrent)
                    .put("provider", s.provider)
                    .put("providerId", s.providerId)
                    .put("providerName", s.providerName)
                    .put("details", s.details)
                    .put("mediaId", s.mediaId)
                    .put("mediaType", s.mediaType)
                    .put("season", s.season)
                    .put("episode", s.episode)
                    .put("episodeId", s.episodeId)
                    .put("pageUrl", s.pageUrl)
                    .put("extractionId", s.extractionId)
                    .put("infoHash", s.infoHash ?: "")
                    .put("fileIdx", s.fileIdx ?: -1)
                    .put("torrentFileHint", s.torrentFileHint ?: "")
                    .put("torrentFileSize", s.torrentFileSize)
                    .put(
                        "trackers",
                        JSONArray().apply { s.trackers.forEach { put(it) } }
                    )
                    .put(
                        "subtitles",
                        JSONArray().apply {
                            s.subtitles.forEach {
                                put(JSONObject().put("lang", it.lang).put("url", it.url))
                            }
                        }
                    )
                    // DRM protection (ClearKey/Widevine) — required for the
                    // player to open a DRM session; without it a protected
                    // stream renders as a black screen.
                    .put(
                        "drm",
                        s.drm?.let { d ->
                            JSONObject()
                                .put("kid", d.kid ?: "")
                                .put("key", d.key ?: "")
                                .put("uuid", d.uuid ?: "")
                                .put("kty", d.kty ?: "")
                                .put("licenseUrl", d.licenseUrl ?: "")
                                .put("keyRequestParameters", JSONObject(d.keyRequestParameters))
                        } ?: JSONObject.NULL
                    )
            )
        }
    }.toString()
}.getOrNull()

object DetailHeroStyles {
    const val WIDE = "wide"
    const val SIDE = "side"
    const val TALL = "tall"
    const val POSTER = "poster"
    const val PLAIN = "plain"

    val ALL = listOf(WIDE, SIDE, TALL, POSTER, PLAIN)

    fun normalize(key: String?): String = if (key != null && key in ALL) key else WIDE

    fun label(key: String): String = when (normalize(key)) {
        SIDE -> "Art + poster"
        TALL -> "Tall cinematic"
        POSTER -> "Poster only"
        PLAIN -> "No art"
        else -> "Wide banner"
    }

    fun description(key: String): String = when (normalize(key)) {
        SIDE -> "Wide art with the poster standing beside it"
        TALL -> "Tall 3:4 artwork owns the top of the page"
        POSTER -> "Just the poster, on a blurred copy of itself"
        PLAIN -> "No header art — the page starts at the title"
        else -> "A 16:9 banner that fades into the page"
    }
}

/** The plural TMDB header art for a title (the same /images backdrops list
 *  TV's banner rotates): loads once per title, empty while loading or when
 *  TMDB has nothing. Callers paint it first and fall back to their normal
 *  model — the single backdrop_path is often null while /images has art. */
@Composable
private fun rememberHeaderTmdbArts(item: MediaItem?): List<String> {
    var urls by remember(item?.uniqueId) { safeStateOf(emptyList<String>()) }
    LaunchedEffect(item?.uniqueId) {
        urls = emptyList()
        val it = item ?: return@LaunchedEffect
        if (it.type != MediaType.SERIES && it.type != MediaType.MOVIE) return@LaunchedEffect
        if (!com.hikari.app.nuvio.TmdbResolver.isLikelyResolvable(it) ||
            com.hikari.app.nuvio.TmdbResolver.isKnownMiss(it)
        ) return@LaunchedEffect
        urls = runCatching { TmdbScreenshots.backdropsFor(it) }.getOrDefault(emptyList())
    }
    return urls
}

/** The page's header art, in whichever shape [style] asks for. */
@Composable
private fun Hero(
    meta: MediaItem?,
    fallbackPoster: String?,
    onBack: () -> Unit,
    style: String = DetailHeroStyles.WIDE,
) {
    var heroBackdropDead by remember(meta?.uniqueId) { safeStateOf(false) }
    // The hero is on screen now: resolve its art on the priority lane so it
    // lands before first paint instead of popping in half a second later.
    LaunchedEffect(meta?.uniqueId) {
        meta?.let { runCatching { Artwork.prefetchHero(it) } }
    }
    // The plural TMDB backdrops first (what TV's banner shows): a dead
    // override falls back to the normal model below, never black.
    var tmdbHeaderDead by remember(meta?.uniqueId) { safeStateOf(false) }
    // Phone rotates through the same plural list TV's banner rotates. The
    // rotation used to turn every 2s — every turn crossfades a full-screen
    // image, which kept the GPU busy (and dropped scroll frames) while just
    // sitting on the page. 8s keeps the living-backdrop feel for free.
    val tmdbHeaders = rememberHeaderTmdbArts(meta)
    var tmdbHeaderIndex by remember(meta?.uniqueId) { safeStateOf(0) }
    LaunchedEffect(meta?.uniqueId, tmdbHeaders.size, tmdbHeaderDead) {
        if (tmdbHeaders.size > 1) {
            while (true) {
                delay(8_000L)
                if (!tmdbHeaderDead && tmdbHeaders.size > 1) {
                    tmdbHeaderIndex = (tmdbHeaderIndex + 1) % tmdbHeaders.size
                }
            }
        }
    }
    val tmdbHeader = tmdbHeaders.getOrNull(tmdbHeaderIndex)
    val image = if (!tmdbHeaderDead && !tmdbHeader.isNullOrBlank()) {
        PosterLoader.heroModel(tmdbHeader, allowCellPlaceholder = false) to true
    } else {
        meta?.let { Artwork.heroModel(it, skipExtensionBackdrop = heroBackdropDead) }
            ?: (PosterLoader.heroModel(fallbackPoster) to false)
    }
    val posterModel = PosterLoader.heroModel(fallbackPoster)
    // Shared-element key for the poster-travel animation (see heroPoster):
    // phone only — the TV hero never takes part, so TV focus stays untouched.
    // Blank disables the modifier on styles with no portrait art.
    val heroKey = if (com.hikari.app.tv.TvMode.current()) "" else meta?.uniqueId.orEmpty()
    val adaptive = if (DetailHeroStyles.normalize(style) == DetailHeroStyles.WIDE && !image.second) {
        DetailHeroStyles.TALL
    } else {
        style
    }
    when (DetailHeroStyles.normalize(adaptive)) {
        DetailHeroStyles.PLAIN -> Box(Modifier.fillMaxWidth()) {
            if ((isPremiumUi() || com.hikari.app.ui.theme.isExpressiveUi()) && !com.hikari.app.tv.TvMode.current()) {
                PremiumIconPill(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = tr("Back"),
                    onClick = onBack,
                    modifier = Modifier.padding(12.dp),
                    size = 40.dp,
                )
            } else {
                IconButton(onClick = onBack, modifier = Modifier.padding(4.dp)) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = tr("Back"),
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }

        DetailHeroStyles.TALL -> Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(3f / 4f)
                .flightTarget(heroKey)
        ) {
            val tallDim = (1f - (com.hikari.app.customization.HikariCustomStore.config.collectAsState().value.detailBackdropBrightness / 100f)).coerceIn(0f, 0.78f)
            androidx.compose.animation.Crossfade(targetState = image.first ?: posterModel, label = "heroTall") { img ->
                PosterArt(
                    model = img,
                    contentDescription = meta?.title,
                    style = rememberPosterStyle(),
                    contentScale = if (image.second) ContentScale.Crop else ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            if (tallDim > 0.01f) {
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = tallDim)))
            }
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = 0.45f),
                            0.30f to Color.Transparent,
                            0.62f to Color.Transparent,
                            1f to MaterialTheme.colorScheme.background,
                        )
                    )
            )
            if ((isPremiumUi() || com.hikari.app.ui.theme.isExpressiveUi()) && !com.hikari.app.tv.TvMode.current()) {
                val isExprBack = com.hikari.app.ui.theme.isExpressiveUi()
                Box(
                    Modifier
                        .padding(14.dp)
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.48f))
                        .then(if (isExprBack) Modifier else Modifier.border(1.dp, Color.White.copy(alpha = 0.24f), CircleShape))
                        .then(if (isExprBack) Modifier else Modifier.premiumPressScale())
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("Back"), tint = Color.White, modifier = Modifier.size(20.dp))
                }
            } else {
                IconButton(onClick = onBack, modifier = Modifier.padding(4.dp)) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = tr("Back"),
                        tint = Color.White,
                    )
                }
            }
        }

        DetailHeroStyles.POSTER -> Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 10f),
            contentAlignment = Alignment.Center,
        ) {
            // A plain dark wash fills the frame — the zoomed copy behind the
            // poster is what read as cropped faces and blurry sides.
            Box(
                Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            )
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                    MaterialTheme.colorScheme.background.copy(
                        alpha = (1f - (com.hikari.app.customization.HikariCustomStore.config.collectAsState().value.detailBackdropBrightness / 100f)).coerceIn(0.10f, 0.78f),
                    ),
                )
            )
            // Lookahead-crash guard: aspect sizer outer, shared hero inner (see PosterCard).
            Box(
                Modifier
                    .fillMaxHeight(0.86f)
                    .aspectRatio(2f / 3f)
            ) {
            androidx.compose.animation.Crossfade(targetState = posterModel ?: image.first, label = "heroPoster") { pm ->
                PosterArt(
                    model = pm,
                    contentDescription = meta?.title,
                    style = rememberPosterStyle(),
                    modifier = Modifier
                        .fillMaxSize()
                        .flightTarget(heroKey),
                )
            }
            }
            if ((isPremiumUi() || com.hikari.app.ui.theme.isExpressiveUi()) && !com.hikari.app.tv.TvMode.current()) {
                val isExprBack = com.hikari.app.ui.theme.isExpressiveUi()
                Box(
                    Modifier
                        .align(Alignment.TopStart)
                        .padding(14.dp)
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.48f))
                        .then(if (isExprBack) Modifier else Modifier.border(1.dp, Color.White.copy(alpha = 0.24f), CircleShape))
                        .then(if (isExprBack) Modifier else Modifier.premiumPressScale())
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("Back"), tint = Color.White, modifier = Modifier.size(20.dp))
                }
            } else {
                IconButton(onClick = onBack, modifier = Modifier.align(Alignment.TopStart).padding(4.dp)) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = tr("Back"),
                        tint = Color.White,
                    )
                }
            }
        }

        DetailHeroStyles.SIDE -> Box(
            Modifier
                .fillMaxWidth()
                .height(214.dp),
        ) {
            val sideDim = (1f - (com.hikari.app.customization.HikariCustomStore.config.collectAsState().value.detailBackdropBrightness / 100f)).coerceIn(0f, 0.78f)
            if (sideDim > 0.01f) {
                Box(Modifier.fillMaxSize().zIndex(0.5f).background(Color.Black.copy(alpha = sideDim)))
            }
            androidx.compose.animation.Crossfade(targetState = image.first ?: posterModel, label = "heroSide") { img ->
                PosterArt(
                    model = img,
                    contentDescription = meta?.title,
                    style = rememberPosterStyle(),
                    contentScale = ContentScale.Crop,
                    imageAlignment = if (image.second) Artwork.CINEMA_ALIGNMENT else Alignment.TopCenter,
                    modifier = Modifier.fillMaxSize(),
                    onImageError = { heroBackdropDead = true; tmdbHeaderDead = true },
                )
            }
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = 0.40f),
                            0.45f to Color.Transparent,
                            1f to if (com.hikari.app.tv.TvMode.current()) com.hikari.app.tv.TvDesktop.Background
                            else MaterialTheme.colorScheme.background,
                        )
                    )
            )
            // The poster stands at the left, inset from the band's top and bottom
            // so the pair reads as "the artwork, and the poster you know".
            // Lookahead-crash guard: aspect sizer outer, shared hero inner (see PosterCard).
            Box(
                Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 16.dp)
                    .fillMaxHeight(0.78f)
                    .aspectRatio(2f / 3f)
            ) {
            androidx.compose.animation.Crossfade(targetState = posterModel ?: image.first, label = "heroSidePoster") { pm ->
                PosterArt(
                    model = pm,
                    contentDescription = null,
                    style = rememberPosterStyle(),
                    modifier = Modifier
                        .fillMaxSize()
                        .flightTarget(heroKey),
                )
            }
            }
            if ((isPremiumUi() || com.hikari.app.ui.theme.isExpressiveUi()) && !com.hikari.app.tv.TvMode.current()) {
                val isExprBack = com.hikari.app.ui.theme.isExpressiveUi()
                Box(
                    Modifier
                        .align(Alignment.TopStart)
                        .statusBarsPadding()
                        .padding(14.dp)
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.56f))
                        .then(if (isExprBack) Modifier else Modifier.border(1.dp, Color.White.copy(alpha = 0.24f), CircleShape))
                        .then(if (isExprBack) Modifier else Modifier.premiumPressScale())
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = tr("Back"),
                        tint = Color.White,
                        modifier = Modifier.size(20.dp),
                    )
                }
            } else {
                IconButton(onClick = onBack, modifier = Modifier.align(Alignment.TopStart).statusBarsPadding().padding(4.dp)) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = tr("Back"),
                        tint = Color.White,
                    )
                }
            }
        }

        else -> Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .flightTarget(heroKey)
        ) {
            // While the wide art is still resolving, hold the already-loaded
            // poster instead of a flat box — one smooth crossfade to the art
            // instead of blank-then-pop.
            androidx.compose.animation.Crossfade(targetState = image.first ?: posterModel, label = "heroWide") { img ->
                HeroArtwork(
                    model = img,
                    wide = image.second,
                    modifier = Modifier.fillMaxSize(),
                    onFinalError = { heroBackdropDead = true; tmdbHeaderDead = true },
                )
            }
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Transparent,
                            0.55f to Color.Transparent,
                            1f to MaterialTheme.colorScheme.background
                        )
                    )
            )
            if ((isPremiumUi() || com.hikari.app.ui.theme.isExpressiveUi()) && !com.hikari.app.tv.TvMode.current()) {
                val isExprBack = com.hikari.app.ui.theme.isExpressiveUi()
                Box(
                    Modifier
                        .padding(14.dp)
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.48f))
                        .then(if (isExprBack) Modifier else Modifier.border(1.dp, Color.White.copy(alpha = 0.24f), CircleShape))
                        .then(if (isExprBack) Modifier else Modifier.premiumPressScale())
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("Back"), tint = Color.White, modifier = Modifier.size(20.dp))
                }
            } else {
                IconButton(onClick = onBack, modifier = Modifier.padding(4.dp)) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = tr("Back"),
                        tint = Color.White
                    )
                }
            }
        }
    }
}

/**
 * The studio row for the TV hero: compact white chips (logo plate + name) in
 * one sideways row, instead of the phone's titled logo grid below the page.
 */
@Composable
private fun TvCompanyRow(
    companies: List<CompanyRef>,
    onClick: (CompanyRef) -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        companies.distinctBy { (if (it.isNetwork) "n" else "c") + "|" + it.id }.forEach { c ->
            Row(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.12f))
                    .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(50))
                    .clickable { onClick(c) }
                    .padding(start = 5.dp, end = 5.dp, top = 5.dp, bottom = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CompanyLogoTile(
                    logoUrl = c.logoUrl,
                    name = c.name,
                    modifier = Modifier.height(26.dp).aspectRatio(2.4f),
                )
            }
        }
    }
}

@Composable
private fun ProductionRow(
    companies: List<CompanyRef>,
    onClick: (CompanyRef) -> Unit,
) {
    val keyed = companies
        .filter {
            it.name.isNotBlank() &&
                !it.name.equals("about:blank", ignoreCase = true) &&
                !it.logoUrl.orEmpty().contains("about:blank", ignoreCase = true)
        }
        .distinctBy { (if (it.isNetwork) "n" else "c") + "|" + it.id }
    if (keyed.isEmpty()) return
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(12.dp)
    Column(Modifier.padding(top = 12.dp)) {
        Text(
            tr("Production companies"),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(keyed, key = { (if (it.isNetwork) "n" else "c") + "|" + it.id }) { c ->
                Column(
                    Modifier
                        .width(92.dp)
                        .clip(shape)
                        .clickable { onClick(c) }
                        .padding(4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(58.dp)
                            .clip(RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        CompanyLogoTile(
                            logoUrl = c.logoUrl,
                            name = c.name,
                            modifier = Modifier
                                .fillMaxWidth(0.84f)
                                .height(42.dp),
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        c.name,
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurface,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

private object CompanyLogoCache {
    private val cache = object :
        android.util.LruCache<String, Pair<android.graphics.Bitmap, Boolean>>(96) {}

    fun get(key: String): Pair<android.graphics.Bitmap, Boolean>? = cache.get(key)

    fun put(key: String, bitmap: android.graphics.Bitmap, light: Boolean) {
        runCatching { cache.put(key, bitmap to light) }
    }
}

@Composable
private fun CompanyLogoTile(
    logoUrl: String?,
    name: String,
    modifier: Modifier = Modifier,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val validLogoUrl = logoUrl?.takeIf {
        it.isNotBlank() && !it.contains("about:blank", ignoreCase = true)
    }
    val key = validLogoUrl.orEmpty().ifBlank { "name|" + name }
    val memory = remember(key) { CompanyLogoCache.get(key) }
    var art by remember(key) { safeStateOf(memory?.first) }
    var light by remember(key) { safeStateOf(memory?.second) }

    LaunchedEffect(key) {
        if (art != null || validLogoUrl.isNullOrBlank()) return@LaunchedEffect
        val drawable = runCatching {
            withContext(Dispatchers.IO) {
                coil.Coil.imageLoader(context).execute(
                    coil.request.ImageRequest.Builder(context)
                        .data(validLogoUrl)
                        .allowHardware(false)
                        .build()
                ).drawable
            }
        }.getOrNull() ?: return@LaunchedEffect
        val bitmap = runCatching { drawableToBitmap(drawable) }.getOrNull()
            ?: return@LaunchedEffect
        val lit = logoIsLight(bitmap)
        CompanyLogoCache.put(key, bitmap, lit)
        light = lit
        art = bitmap
    }

    val picture = art
    if (picture == null) {
        Box(
            modifier
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                compinitials(name),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        return
    }

    // Softened cool-mist plate behind dark logos, near-black behind light logos.
    val plate = if (light == true) Color(0xFF12151C) else Color(0xFFE7ECF5)
    Box(
        modifier
            .clip(RoundedCornerShape(10.dp))
            .background(plate)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.38f), RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            bitmap = picture.asImageBitmap(),
            contentDescription = name,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .height(32.dp),
        )
    }
}

private fun drawableToBitmap(drawable: android.graphics.drawable.Drawable): android.graphics.Bitmap {
    (drawable as? android.graphics.drawable.BitmapDrawable)?.let { return it.bitmap }
    val w = drawable.intrinsicWidth.takeIf { it > 0 } ?: 128
    val h = drawable.intrinsicHeight.takeIf { it > 0 } ?: 128
    val bitmap = android.graphics.Bitmap.createBitmap(
        w, h, android.graphics.Bitmap.Config.ARGB_8888
    )
    val canvas = android.graphics.Canvas(bitmap)
    drawable.setBounds(0, 0, w, h)
    drawable.draw(canvas)
    return bitmap
}

/** Two letters standing in for a logo that is missing or undrawable. */
private fun compinitials(name: String): String {
    val words = name.trim().split(' ').filter { it.isNotBlank() }
    return when {
        words.isEmpty() -> "?"
        words.size == 1 -> words[0].take(2).uppercase()
        else -> (words[0].take(1) + words[1].take(1)).uppercase()
    }
}

private fun logoIsLight(bitmap: android.graphics.Bitmap): Boolean {
    val w = bitmap.width
    val h = bitmap.height
    if (w <= 0 || h <= 0) return false
    val stepX = (w / 40).coerceAtLeast(1)
    val stepY = (h / 40).coerceAtLeast(1)
    var total = 0.0
    var count = 0
    var x = 0
    while (x < w) {
        var y = 0
        while (y < h) {
            val px = bitmap.getPixel(x, y)
            val alpha = (px ushr 24) and 0xFF
            if (alpha >= 32) {
                val r = (px shr 16) and 0xFF
                val g = (px shr 8) and 0xFF
                val b = px and 0xFF
                total += (0.299 * r + 0.587 * g + 0.114 * b) * (alpha / 255.0)
                count++
            }
            y += stepY
        }
        x += stepX
    }
    if (count == 0) return true // a fully transparent logo: assume a white one
    return (total / count) >= 120.0
}

/** Five genuinely distinct full-page Detail UI header/metadata/action designs (Studio Hub). */
@Composable
private fun DetailUiTemplateHeader(
    template: com.hikari.app.customization.DetailUiTemplate,
    title: String,
    posterUrl: String?,
    backdropUrl: String?,
    backdropModel: Any? = null,
    showHeroArt: Boolean = true,
    metaLine: String,
    overview: String?,
    genres: List<String>,
    actionLabel: String,
    isSaved: Boolean,
    onBack: () -> Unit,
    onPlay: () -> Unit,
    onDownload: () -> Unit,
    onLibrary: () -> Unit,
    brightnessPct: Int,
    onBackdropError: () -> Unit = {},
) {
    val accent = MaterialTheme.colorScheme.primary
    val bg = MaterialTheme.colorScheme.background
    val dim = (1f - (brightnessPct / 100f)).coerceIn(0f, 0.72f)
    val artBack = backdropModel ?: PosterLoader.model(backdropUrl ?: posterUrl)
    val artPoster = PosterLoader.heroModel(posterUrl ?: backdropUrl)

    @Composable
    fun BackPill(modifier: Modifier = Modifier) {
        Box(
            modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.54f))
                .border(1.dp, Color.White.copy(alpha = 0.26f), CircleShape)
                .clickable(onClick = onBack),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("Back"), tint = Color.White, modifier = Modifier.size(19.dp))
        }
    }

    @Composable
    fun ActionBar(fullWidthPlay: Boolean = true) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .then(if (fullWidthPlay) Modifier.weight(1f) else Modifier)
                    .height(44.dp)
                    .clip(RoundedCornerShape(50))
                    .background(accent)
                    .clickable(onClick = onPlay)
                    .padding(horizontal = 18.dp),
                contentAlignment = Alignment.Center,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                    Icon(Icons.Filled.PlayArrow, null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(actionLabel, color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Box(
                Modifier.size(44.dp).clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f))
                    .clickable(onClick = onDownload),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.Download, contentDescription = tr("Download"), tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(20.dp))
            }
            Box(
                Modifier.size(44.dp).clip(CircleShape)
                    .background(if (isSaved) accent.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f))
                    .clickable(onClick = onLibrary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    if (isSaved) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    contentDescription = tr("Library"),
                    tint = if (isSaved) accent else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }

    if (!showHeroArt) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                title,
                style = when (template) {
                    com.hikari.app.customization.DetailUiTemplate.EDITORIAL_DOSSIER -> MaterialTheme.typography.headlineLarge
                    com.hikari.app.customization.DetailUiTemplate.COMPACT_STUDIO -> MaterialTheme.typography.titleLarge
                    else -> MaterialTheme.typography.headlineSmall
                },
                fontWeight = FontWeight.ExtraBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (metaLine.isNotBlank()) {
                Text(metaLine, style = MaterialTheme.typography.labelMedium, color = accent, fontWeight = FontWeight.SemiBold)
            }
            if (genres.isNotEmpty()) {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    genres.forEach { g ->
                        Box(
                            Modifier
                                .clip(if (com.hikari.app.ui.theme.isExpressiveUi()) RoundedCornerShape(50) else RoundedCornerShape(8.dp))
                                .background(if (com.hikari.app.ui.theme.isExpressiveUi()) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.surfaceContainerHigh)
                                .padding(horizontal = 11.dp, vertical = 5.dp),
                        ) {
                            Text(g, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
                        }
                    }
                }
            }
            ActionBar()
            if (!overview.isNullOrBlank()) {
                Text(
                    overview,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        return
    }

    when (template) {
        com.hikari.app.customization.DetailUiTemplate.CINEMA_THEATER -> {
            Column(Modifier.fillMaxWidth()) {
                Box(Modifier.fillMaxWidth().height(340.dp).background(Color(0xFF0A0D12))) {
                    if (artBack != null) {
                        AsyncImage(model = artBack, contentDescription = title, contentScale = ContentScale.Crop, onError = { onBackdropError() }, modifier = Modifier.fillMaxSize())
                    }
                    if (dim > 0.01f) Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = dim)))
                    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.35f), Color.Transparent, bg))))
                    BackPill(Modifier.align(Alignment.TopStart).statusBarsPadding().padding(14.dp))
                    Column(
                        Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold, color = Color.White, textAlign = androidx.compose.ui.text.style.TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        if (metaLine.isNotBlank()) {
                            Text(metaLine, style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.82f), modifier = Modifier.padding(top = 4.dp))
                        }
                    }
                }
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ActionBar()
                    if (!overview.isNullOrBlank()) {
                        Text(overview, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 4, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
        com.hikari.app.customization.DetailUiTemplate.POSTER_SPLIT -> {
            Column(Modifier.fillMaxWidth().background(bg)) {
                Box(Modifier.fillMaxWidth().background(Color(0xFF0C1016))) {
                    if (artBack != null) {
                        AsyncImage(model = artBack, contentDescription = null, contentScale = ContentScale.Crop, onError = { onBackdropError() }, modifier = Modifier.matchParentSize())
                    }
                    Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.58f), bg.copy(alpha = 0.94f), bg))))
                    Column(Modifier.fillMaxWidth().statusBarsPadding().padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 14.dp)) {
                        BackPill()
                        Spacer(Modifier.height(14.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.Bottom) {
                            Box(Modifier.width(116.dp).aspectRatio(2f / 3f).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh).border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.38f), RoundedCornerShape(14.dp))) {
                                if (artPoster != null) {
                                    AsyncImage(model = artPoster, contentDescription = title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                }
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = Color.White, maxLines = 3, overflow = TextOverflow.Ellipsis)
                                if (metaLine.isNotBlank()) Text(metaLine, style = MaterialTheme.typography.labelSmall, color = accent, fontWeight = FontWeight.SemiBold)
                                if (genres.isNotEmpty()) {
                                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        genres.forEach { g ->
                                            Box(Modifier.clip(RoundedCornerShape(6.dp)).background(Color.White.copy(alpha = 0.12f)).padding(horizontal = 8.dp, vertical = 3.dp)) {
                                                Text(g, fontSize = 10.sp, color = Color.White, maxLines = 1)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        ActionBar()
                        if (!overview.isNullOrBlank()) {
                            Text(overview, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 4, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 10.dp))
                        }
                    }
                }
            }
        }
        com.hikari.app.customization.DetailUiTemplate.EDITORIAL_DOSSIER -> {
            Column(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    BackPill()
                    Text(metaLine.ifBlank { "FEATURE" }.uppercase(), style = MaterialTheme.typography.labelSmall, color = accent, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                }
                Text(title, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Black, maxLines = 3, overflow = TextOverflow.Ellipsis)
                androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                if (artBack != null) {
                    Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh)) {
                        AsyncImage(model = artBack, contentDescription = title, contentScale = ContentScale.Crop, onError = { onBackdropError() }, modifier = Modifier.fillMaxSize())
                    }
                }
                ActionBar()
                if (!overview.isNullOrBlank()) {
                    Text(overview, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 5, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        com.hikari.app.customization.DetailUiTemplate.GLASS_SHEET -> {
            Box(Modifier.fillMaxWidth()) {
                Box(Modifier.fillMaxWidth().height(290.dp).background(Color(0xFF0A0D12))) {
                    if (artBack != null) {
                        AsyncImage(model = artBack, contentDescription = title, contentScale = ContentScale.Crop, onError = { onBackdropError() }, modifier = Modifier.fillMaxSize())
                    }
                    if (dim > 0.01f) Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = dim)))
                    BackPill(Modifier.align(Alignment.TopStart).statusBarsPadding().padding(14.dp))
                }
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, top = 210.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.94f))
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.38f), RoundedCornerShape(22.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    if (metaLine.isNotBlank()) Text(metaLine, style = MaterialTheme.typography.labelMedium, color = accent)
                    ActionBar()
                    if (!overview.isNullOrBlank()) {
                        Text(overview, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 4, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
        com.hikari.app.customization.DetailUiTemplate.COMPACT_STUDIO -> {
            Column(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    BackPill()
                    Box(Modifier.size(46.dp, 64.dp).clip(RoundedCornerShape(8.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh)) {
                        if (artPoster != null) AsyncImage(model = artPoster, contentDescription = title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    }
                    Column(Modifier.weight(1f)) {
                        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        if (metaLine.isNotBlank()) Text(metaLine, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    }
                }
                ActionBar()
            }
        }
        else -> Unit
    }
}

/** Episode range bar */
@Composable
private fun EpisodeRangeBar(
    ranges: List<Int>,
    rangeBlock: Int,
    totalEps: Int,
    safeStart: Int,
    style: com.hikari.app.customization.EpisodeRangeUiStyle,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onPick: (Int) -> Unit,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    val accent = MaterialTheme.colorScheme.primary
    val hPad = if (compact) 10.dp else 14.dp
    val vPad = if (compact) 5.dp else 8.dp
    when (style) {
        com.hikari.app.customization.EpisodeRangeUiStyle.CHIPS_SOLID -> {
            Row(
                modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ranges.forEach { start ->
                    val end = (start + rangeBlock).coerceAtMost(totalEps)
                    val selected = start == safeStart
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) accent else MaterialTheme.colorScheme.surfaceVariant)
                            .clickable { onPick(start) }
                            .padding(horizontal = hPad, vertical = vPad),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            "${start + 1}–$end",
                            maxLines = 1,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        )
                    }
                }
            }
        }
        com.hikari.app.customization.EpisodeRangeUiStyle.OUTLINED_PILLS -> {
            Row(
                modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ranges.forEach { start ->
                    val end = (start + rangeBlock).coerceAtMost(totalEps)
                    val selected = start == safeStart
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (selected) accent.copy(alpha = 0.14f) else Color.Transparent)
                            .border(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(50),
                            )
                            .clickable { onPick(start) }
                            .padding(horizontal = hPad, vertical = vPad),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            "${start + 1}–$end",
                            maxLines = 1,
                            color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        )
                    }
                }
            }
        }
        com.hikari.app.customization.EpisodeRangeUiStyle.SEGMENTED_BAR -> {
            Row(
                modifier
                    .horizontalScroll(rememberScrollState())
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f), RoundedCornerShape(10.dp))
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                ranges.forEach { start ->
                    val end = (start + rangeBlock).coerceAtMost(totalEps)
                    val selected = start == safeStart
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (selected) accent else Color.Transparent)
                            .clickable { onPick(start) }
                            .padding(horizontal = hPad, vertical = vPad),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            "${start + 1}–$end",
                            maxLines = 1,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        )
                    }
                }
            }
        }
        com.hikari.app.customization.EpisodeRangeUiStyle.MINIMAL_TEXT -> {
            Row(
                modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ranges.forEach { start ->
                    val end = (start + rangeBlock).coerceAtMost(totalEps)
                    val selected = start == safeStart
                    Column(
                        Modifier
                            .clickable { onPick(start) }
                            .padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            "${start + 1}–$end",
                            maxLines = 1,
                            color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        )
                        Spacer(Modifier.height(3.dp))
                        Box(
                            Modifier
                                .width(28.dp)
                                .height(2.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(if (selected) accent else Color.Transparent)
                        )
                    }
                }
            }
        }
        com.hikari.app.customization.EpisodeRangeUiStyle.DROPDOWN -> {
            Box {
                OutlinedButton(
                    onClick = { onExpandedChange(true) },
                    contentPadding = PaddingValues(
                        horizontal = if (compact) 9.dp else 12.dp,
                        vertical = if (compact) 3.dp else 4.dp,
                    ),
                    modifier = Modifier.tvPress(previewPass = true, onClick = { onExpandedChange(true) })
                ) {
                    val end = (safeStart + rangeBlock).coerceAtMost(totalEps)
                    Text("${safeStart + 1}–$end", maxLines = 1)
                }
                DropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { onExpandedChange(false) }
                ) {
                    ranges.forEach { start ->
                        val end = (start + rangeBlock).coerceAtMost(totalEps)
                        DropdownMenuItem(
                            modifier = Modifier.tvPress(previewPass = true, onClick = { onPick(start); onExpandedChange(false) }),
                            text = { Text("${start + 1}–$end") },
                            onClick = {
                                onPick(start)
                                onExpandedChange(false)
                            }
                        )
                    }
                }
            }
        }
    }
}

/** Dense numbered episode row for long series (100+ episodes). */
@Composable
private fun EpisodeCompactRow(
    ep: Episode,
    tmdbRating: Double? = null,
    onClick: () -> Unit,
    onDownload: (() -> Unit)? = null,
    hideSpoilers: Boolean = false,
    watchState: Int = 0,
    onMarkEpisode: ((watched: Boolean) -> Unit)? = null,
) {
    val accent = MaterialTheme.colorScheme.primary
    val titleText = if (hideSpoilers) "${tr("Episode")} ${ep.number}" else (ep.name?.takeIf { it.isNotBlank() } ?: "${tr("Episode")} ${ep.number}")
    val meta = buildList {
        ep.runtime?.takeIf { it > 0 }?.let { add("${it}m") }
        (ep.rating ?: tmdbRating)?.takeIf { it > 0.0 }?.let { add("★ %.1f".format(it)) }
        if (!hideSpoilers) ep.released?.takeIf { it.isNotBlank() }?.let { add(it) }
    }.joinToString(" · ")
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 3.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(
                if (watchState == 2) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(if (watchState == 1) accent else MaterialTheme.colorScheme.surface),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                "${ep.number}",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = if (watchState == 1) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                titleText,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (meta.isNotEmpty()) {
                Text(
                    meta,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
        if (watchState == 1 || watchState == 2) {
            EpisodeWatchBadge(watchState = watchState, sizeScale = 0.9f)
            Spacer(Modifier.width(4.dp))
        }
        if (onDownload != null) {
            IconButton(onClick = onDownload, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Filled.Download, contentDescription = tr("Download"), modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/** Clean text-only episode row with hairline divider. */
@Composable
private fun EpisodeMinimalRow(
    ep: Episode,
    onClick: () -> Unit,
    onDownload: (() -> Unit)? = null,
    hideSpoilers: Boolean = false,
    watchState: Int = 0,
    showDivider: Boolean = true,
) {
    val label = if (hideSpoilers) "${tr("Episode")} ${ep.number}" else "${ep.number}. ${ep.name?.takeIf { it.isNotBlank() } ?: "${tr("Episode")} ${ep.number}"}"
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (watchState == 1) FontWeight.Bold else FontWeight.Normal,
                color = when (watchState) {
                    1 -> MaterialTheme.colorScheme.primary
                    2 -> MaterialTheme.colorScheme.onSurfaceVariant
                    else -> MaterialTheme.colorScheme.onSurface
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            ep.runtime?.takeIf { it > 0 }?.let {
                Text(
                    "${it}m",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp),
                )
            }
            if (onDownload != null) {
                IconButton(onClick = onDownload, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Filled.Download, contentDescription = tr("Download"), modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        if (showDivider) {
            androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))
        }
    }
}

/** Full-width 16:9 cinema episode banner card. */
@Composable
private fun EpisodeCinemaWideCard(
    ep: Episode,
    fallbackImage: String? = null,
    tmdbStill: String? = null,
    tmdbOverview: String? = null,
    tmdbFirst: Boolean = false,
    onClick: () -> Unit,
    onDownload: (() -> Unit)? = null,
    hideSpoilers: Boolean = false,
    watchState: Int = 0,
) {
    val providerArt = ep.image?.takeIf { it.isNotBlank() }
    val tmdbArt = tmdbStill?.takeIf { it.isNotBlank() }
    val primaryUrl = if (tmdbFirst) tmdbArt ?: providerArt ?: fallbackImage else providerArt ?: tmdbArt ?: fallbackImage
    val backupUrl = when {
        primaryUrl != tmdbArt && !tmdbArt.isNullOrBlank() -> tmdbArt
        primaryUrl != providerArt && !providerArt.isNullOrBlank() && !providerArt.contains("episodes.metahub.space", true) -> providerArt
        primaryUrl != fallbackImage && !fallbackImage.isNullOrBlank() -> fallbackImage
        else -> null
    }
    val titleText = if (hideSpoilers) "${tr("Episode")} ${ep.number}" else (ep.name?.takeIf { it.isNotBlank() } ?: "${tr("Episode")} ${ep.number}")
    val overviewText = if (hideSpoilers) null else (ep.overview?.takeIf { it.isNotBlank() } ?: tmdbOverview?.takeIf { it.isNotBlank() })
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
            .clickable(onClick = onClick)
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
        ) {
            EpisodeThumbImage(
                primary = primaryUrl,
                fallback = backupUrl,
                contentDescription = titleText,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f))
                        )
                    )
            )
            Box(
                Modifier
                    .align(Alignment.Center)
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.52f))
                    .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(26.dp))
            }
            Box(
                Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.Black.copy(alpha = 0.65f))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    "S%02d E%02d".format(ep.season, ep.number),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                )
            }
            if (onDownload != null) {
                IconButton(
                    onClick = onDownload,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.55f))
                ) {
                    Icon(Icons.Filled.Download, contentDescription = tr("Download"), tint = Color.White, modifier = Modifier.size(18.dp))
                }
            }
            if (watchState == 1 || watchState == 2) {
                Box(Modifier.align(Alignment.BottomEnd).padding(8.dp)) {
                    EpisodeWatchBadge(watchState = watchState, sizeScale = 0.95f)
                }
            }
        }
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(
                titleText,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (overviewText != null) {
                Spacer(Modifier.height(3.dp))
                Text(
                    overviewText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** A horizontal "Related"/"Similar"/"Recommended" shelf of poster cells under
 *  the detail page's episode list (the Nuvio detail page's Related/Similar
 *  tabs, inline). */
@Composable
private fun ShelfRow(
    heading: String,
    shelf: List<MediaItem>,
    onClick: (MediaItem) -> Unit,
    onSearchHere: (MediaItem) -> Unit,
    onGlobalSearch: (MediaItem) -> Unit,
    /** Opens the full grid of this shelf (the bottom sheet). Null hides it. */
    onShowAll: (() -> Unit)? = null,
    /** The TV branch: the reference shelf header (title + scroll chevrons)
     *  over the same poster cells. TV keeps no pill (dpad focus in sheets is
     *  poor); phone gets Show All into the bottom-sheet grid. */
    tv: Boolean = false,
) {
    val shelfCfg = com.hikari.app.customization.HikariCustomStore.config.collectAsState().value
    val activeTpl = if (!tv && shelfCfg.studioHubEnabled) shelfCfg.detailUiTemplate else com.hikari.app.customization.DetailUiTemplate.CLASSIC
    val shelfStyle = rememberPosterStyle()
    val cinemaShelf = shelfStyle.isCinema(tv) || activeTpl == com.hikari.app.customization.DetailUiTemplate.CINEMA_THEATER
    val shelfRowHeight = when (activeTpl) {
        com.hikari.app.customization.DetailUiTemplate.CINEMA_THEATER -> 148.dp
        com.hikari.app.customization.DetailUiTemplate.COMPACT_STUDIO -> 158.dp
        else -> if (cinemaShelf) 172.dp else 218.dp
    }
    if (!tv && activeTpl == com.hikari.app.customization.DetailUiTemplate.EDITORIAL_DOSSIER) {
        Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 16.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(heading.uppercase(), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
                if (onShowAll != null && shelf.isNotEmpty()) {
                    Text(tr("Show all"), style = MaterialTheme.typography.labelSmall, modifier = Modifier.clickable(onClick = onShowAll))
                }
            }
            androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f), modifier = Modifier.padding(vertical = 6.dp))
            shelf.distinctBy { it.uniqueId }.take(6).forEachIndexed { idx, item ->
                Row(
                    Modifier.fillMaxWidth().clickable { onClick(item) }.padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text("%02d".format(idx + 1), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f))
                    Box(Modifier.width(68.dp).aspectRatio(16f / 10f).clip(RoundedCornerShape(4.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh)) {
                        AsyncImage(model = Artwork.tvHeroModel(item).first ?: Artwork.model(item), contentDescription = item.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    }
                    Column(Modifier.weight(1f)) {
                        Text(item.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        val meta = listOfNotNull(item.year?.toString(), item.rating?.takeIf { it > 0 }?.let { "★ %.1f".format(it) }).joinToString(" · ")
                        if (meta.isNotEmpty()) Text(meta, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.14f))
            }
        }
        return
    }
    if (tv) {
        val rowState = remember { LazyListState() }
        Column(
            Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 18.dp)
        ) {
            Cs3ShelfHeader(title = heading, itemCount = shelf.size, scroll = rowState)
            Spacer(Modifier.height(10.dp))
            LazyRow(
                state = rowState,
                modifier = Modifier.fillMaxWidth().height(shelfRowHeight),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // The shelf arrives from an extension; a repeated title would repeat
                // its Lazy key, which Compose treats as a crash rather than a
                // warning.
                items(shelf.distinctBy { it.uniqueId }, key = { it.uniqueId }) { item ->
                    ShelfCell(
                        item = item,
                        tv = tv,
                        onClick = { onClick(item) },
                        onSearchHere = { onSearchHere(item) },
                        onGlobalSearch = { onGlobalSearch(item) },
                    )
                }
            }
        }
        return
    }
    Column(Modifier.padding(top = 12.dp)) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                heading,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            if (onShowAll != null && shelf.isNotEmpty()) {
                val isExprShelf = com.hikari.app.ui.theme.isExpressiveUi()
                if (isExprShelf) {
                    val csShelf = MaterialTheme.colorScheme
                    Row(
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .background(csShelf.primaryContainer)
                            .clickable(onClick = onShowAll)
                            .padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            tr("Show all"),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = csShelf.onPrimaryContainer,
                        )
                    }
                } else if (isPremiumUi()) {
                    val palShelf = rememberPremiumPalette()
                    Row(
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .background(palShelf.pillBg)
                            .border(1.dp, palShelf.pillBorder, RoundedCornerShape(50))
                            .clickable(onClick = onShowAll)
                            .padding(horizontal = 11.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            tr("Show all"),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = palShelf.accentStart,
                        )
                    }
                } else {
                    TextButton(onClick = onShowAll) { Text(tr("Show all")) }
                }
            }
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.height(shelfRowHeight),
        ) {
            // The shelf arrives from an extension; a repeated title would repeat
            // its Lazy key, which Compose treats as a crash rather than a
            // warning.
            items(shelf.distinctBy { it.uniqueId }, key = { it.uniqueId }) { item ->
                ShelfCell(
                    item = item,
                    tv = tv,
                    onClick = { onClick(item) },
                    onSearchHere = { onSearchHere(item) },
                    onGlobalSearch = { onGlobalSearch(item) },
                )
            }
        }
    }
}

@Composable
private fun ShelfCell(
    item: MediaItem,
    onClick: () -> Unit,
    onSearchHere: () -> Unit,
    onGlobalSearch: () -> Unit,
    tv: Boolean = false,
) {
    val style = rememberPosterStyle()
    val cellCfg = com.hikari.app.customization.HikariCustomStore.config.collectAsState().value
    val activeTpl = if (!tv && cellCfg.studioHubEnabled) cellCfg.detailUiTemplate else com.hikari.app.customization.DetailUiTemplate.CLASSIC
    val cinema = style.isCinema(tv) || activeTpl == com.hikari.app.customization.DetailUiTemplate.CINEMA_THEATER
    val badge = rememberPosterScore(item, style)
    var menuOpen by remember(item.uniqueId) { safeStateOf(false) }
    val cellWidth = when (activeTpl) {
        com.hikari.app.customization.DetailUiTemplate.CINEMA_THEATER -> 212.dp
        com.hikari.app.customization.DetailUiTemplate.COMPACT_STUDIO -> 84.dp
        com.hikari.app.customization.DetailUiTemplate.POSTER_SPLIT -> 118.dp
        com.hikari.app.customization.DetailUiTemplate.GLASS_SHEET -> 124.dp
        else -> if (cinema) 204.dp else 112.dp
    }
    val cellHeight = when (activeTpl) {
        com.hikari.app.customization.DetailUiTemplate.CINEMA_THEATER -> 144.dp
        com.hikari.app.customization.DetailUiTemplate.COMPACT_STUDIO -> 154.dp
        else -> if (cinema) 168.dp else 214.dp
    }
    val cellCorner = when (activeTpl) {
        com.hikari.app.customization.DetailUiTemplate.POSTER_SPLIT -> 4
        com.hikari.app.customization.DetailUiTemplate.GLASS_SHEET -> 18
        com.hikari.app.customization.DetailUiTemplate.COMPACT_STUDIO -> 8
        else -> style.corner
    }
    val artModel = if (cinema) (Artwork.tvHeroModel(item).first ?: Artwork.model(item)) else Artwork.model(item)
    Column(
        Modifier.width(cellWidth).height(cellHeight)
            .then(
                if (activeTpl == com.hikari.app.customization.DetailUiTemplate.GLASS_SHEET) {
                    Modifier.clip(RoundedCornerShape(18.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.38f), RoundedCornerShape(18.dp))
                        .padding(5.dp)
                } else Modifier
            )
    ) {
        PosterArt(
            model = artModel,
            contentDescription = item.title,
            style = style.copy(corner = cellCorner),
            rating = item.rating,
            imdb = badge,
            // The kebab owns the top-right corner of this cell.
            ratingAlignment = Alignment.TopStart,
            item = item,
            // …so the score badge has the top-LEFT here, and the type/quality
            // tags take the free corner below it.
            badgeAlignment = Alignment.BottomStart,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(if (cinema) 16f / 9f else 2f / 3f)
                .clickable { onClick() },
        ) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
            ) {
                Box(
                    Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.45f))
                        .clickable { menuOpen = true },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.MoreVert,
                        contentDescription = tr("Search options"),
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
                DropdownMenu(
                    expanded = menuOpen,
                    onDismissRequest = { menuOpen = false }
                ) {
                    DropdownMenuItem(
                        text = { Text(tr("Search")) },
                        leadingIcon = {
                            Icon(Icons.Filled.Search, contentDescription = null)
                        },
                        onClick = {
                            menuOpen = false
                            onSearchHere()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(tr("Global search")) },
                        leadingIcon = {
                            Icon(Icons.Filled.Public, contentDescription = null)
                        },
                        onClick = {
                            menuOpen = false
                            onGlobalSearch()
                        }
                    )
                }
            }
        }
        Text(
            item.title,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}

@Composable
private fun DetailsBlock(
    d: TitleDetails,
    ratings: List<TitleRating>,
    onRatingClick: (TitleRating) -> Unit,
    /** On TV the headline (year · runtime · age cert) already sits in the
     *  hero next to the ratings strip (reference layout) — hide it here so
     *  neither shows twice. Status/country/language/votes/release date/
     *  director/writers still render; only the duplicated top line goes. */
    hideHeadline: Boolean = false,
) {
    val stats = ArrayList<String>(4)
    d.year?.let { stats.add(it.toString()) }
    d.runtimeMinutes?.let { minutes ->
        val h = minutes / 60
        val mm = minutes % 60
        stats.add(if (h > 0) "${h}h ${mm}m" else "${mm}m")
    }

    val meta = ArrayList<String>(4)
    d.status?.let { meta.add(trStatus(it)) }
    d.country?.let { meta.add(it) }
    d.language?.let { meta.add(it) }
    d.voteCount?.takeIf { it > 0 }?.let {
        meta.add(tr("%s votes").replace("%s", it.toString()))
    }

    val cert = d.certification?.trim()?.takeIf { it.isNotEmpty() }

    // A TMDB record with nothing usable would otherwise render an empty block.
    // On TV the headline never counts toward "usable" — it lives in the hero.
    if ((hideHeadline || stats.isEmpty()) && meta.isEmpty() && ratings.isEmpty() && (hideHeadline || cert == null) &&
        d.director.isNullOrBlank() && d.writers.isEmpty()
    ) return

    Column(Modifier.padding(horizontal = 16.dp, vertical = 2.dp)) {
        val dbCfg = com.hikari.app.customization.HikariCustomStore.config.collectAsState().value
        val dbTpl = if (!hideHeadline && dbCfg.studioHubEnabled) dbCfg.detailUiTemplate else com.hikari.app.customization.DetailUiTemplate.CLASSIC
        val accent = MaterialTheme.colorScheme.primary
        if (dbTpl == com.hikari.app.customization.DetailUiTemplate.POSTER_SPLIT) {
            // Architectural 2-column dossier metadata grid
            if (ratings.isNotEmpty()) {
                RatingBadgesGroup(
                    ratings = ratings,
                    preset = dbCfg.detailRatingUiPreset,
                    modifier = Modifier.padding(vertical = 6.dp),
                    onRatingClick = onRatingClick,
                )
            }
            val pairs = buildList {
                if (stats.isNotEmpty()) add(tr("Format") to stats.joinToString(" · "))
                if (cert != null) add(tr("Rated") to cert)
                d.releaseDate?.takeIf { it.isNotBlank() }?.let { add(tr("Release") to formatReleaseDate(it)) }
                d.status?.let { add(tr("Status") to trStatus(it)) }
                if (!d.director.isNullOrBlank()) add(tr("Director") to d.director)
                if (d.writers.isNotEmpty()) add(tr("Writers") to d.writers.joinToString(", "))
                d.country?.let { add(tr("Country") to it) }
                d.language?.let { add(tr("Language") to it) }
            }
            pairs.chunked(2).forEach { rowPairs ->
                Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    rowPairs.forEach { (k, v) ->
                        Column(
                            Modifier.weight(1f).clip(RoundedCornerShape(4.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f), RoundedCornerShape(4.dp))
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                        ) {
                            Text(k.uppercase(), style = MaterialTheme.typography.labelSmall, color = accent, fontWeight = FontWeight.Bold, maxLines = 1)
                            Text(v, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    if (rowPairs.size == 1) Spacer(Modifier.weight(1f))
                }
            }
            return@Column
        }
        if (dbTpl == com.hikari.app.customization.DetailUiTemplate.EDITORIAL_DOSSIER) {
            if (ratings.isNotEmpty()) {
                Box(
                    Modifier.fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f))
                        .padding(8.dp),
                ) {
                    RatingBadgesGroup(
                        ratings = ratings,
                        preset = dbCfg.detailRatingUiPreset,
                        onRatingClick = onRatingClick,
                    )
                }
            }
            val rowsList = buildList {
                if (stats.isNotEmpty()) add("RUNTIME / YEAR" to stats.joinToString(" · "))
                if (cert != null) add("CERTIFICATION" to cert)
                d.releaseDate?.takeIf { it.isNotBlank() }?.let { add("RELEASE DATE" to formatReleaseDate(it)) }
                if (!d.director.isNullOrBlank()) add("DIRECTOR" to d.director)
                if (d.writers.isNotEmpty()) add("WRITERS" to d.writers.joinToString(", "))
                if (meta.isNotEmpty()) add("DETAILS" to meta.joinToString(" · "))
            }
            rowsList.forEach { (k, v) ->
                Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(k, style = MaterialTheme.typography.labelSmall, color = accent, fontWeight = FontWeight.Bold, modifier = Modifier.width(116.dp))
                    Text(v, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                }
                androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))
            }
            return@Column
        }
        if (dbTpl == com.hikari.app.customization.DetailUiTemplate.GLASS_SHEET) {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.50f))
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.38f), RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (!hideHeadline && (stats.isNotEmpty() || cert != null)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (stats.isNotEmpty()) Text(stats.joinToString("  ·  "), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        if (cert != null) AgeChip(cert)
                    }
                }
                if (ratings.isNotEmpty()) {
                    RatingBadgesGroup(
                        ratings = ratings,
                        preset = dbCfg.detailRatingUiPreset,
                        onRatingClick = onRatingClick,
                    )
                }
                if (meta.isNotEmpty()) Text(meta.joinToString("  ·  "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                d.releaseDate?.takeIf { it.isNotBlank() }?.let { Text(tr("Release date: %s").replace("%s", formatReleaseDate(it)), style = MaterialTheme.typography.labelMedium) }
                if (!d.director.isNullOrBlank()) Text(tr("Director: %s").replace("%s", d.director), style = MaterialTheme.typography.labelMedium)
                if (d.writers.isNotEmpty()) Text(tr("Writers: %s").replace("%s", d.writers.joinToString(", ")), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            return@Column
        }
        if (dbTpl == com.hikari.app.customization.DetailUiTemplate.CINEMA_THEATER) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (stats.isNotEmpty() || cert != null) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (stats.isNotEmpty()) Text(stats.joinToString("  ·  "), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        if (cert != null) AgeChip(cert)
                    }
                }
                if (ratings.isNotEmpty()) {
                    RatingBadgesGroup(
                        ratings = ratings,
                        preset = dbCfg.detailRatingUiPreset,
                        centered = true,
                        onRatingClick = onRatingClick,
                    )
                }
                if (meta.isNotEmpty()) Text(meta.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                if (!d.director.isNullOrBlank()) Text(tr("Director: %s").replace("%s", d.director), style = MaterialTheme.typography.labelMedium, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            }
            return@Column
        }
        if (dbTpl == com.hikari.app.customization.DetailUiTemplate.COMPACT_STUDIO) {
            Row(Modifier.fillMaxWidth().padding(bottom = if (ratings.isNotEmpty()) 6.dp else 0.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                if (stats.isNotEmpty()) Text(stats.joinToString(" · "), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                if (cert != null) AgeChip(cert)
            }
            if (ratings.isNotEmpty()) {
                RatingBadgesGroup(
                    ratings = ratings,
                    preset = dbCfg.detailRatingUiPreset,
                    onRatingClick = onRatingClick,
                )
            }
            val oneLine = listOfNotNull(
                d.releaseDate?.takeIf { it.isNotBlank() }?.let { formatReleaseDate(it) },
                d.director?.takeIf { it.isNotBlank() }?.let { "Dir: $it" },
            ).joinToString(" · ")
            if (oneLine.isNotBlank()) Text(oneLine, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
            return@Column
        }
        if (!hideHeadline && (stats.isNotEmpty() || cert != null)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 4.dp)
            ) {
                if (stats.isNotEmpty()) {
                    Text(
                        stats.joinToString("  ·  "),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Medium
                    )
                }
                if (cert != null) {
                    if (stats.isNotEmpty()) Spacer(Modifier.width(8.dp))
                    AgeChip(cert)
                }
            }
        }
        if (ratings.isNotEmpty()) {
            RatingBadgesGroup(
                ratings = ratings,
                preset = dbCfg.detailRatingUiPreset,
                modifier = Modifier.padding(top = 8.dp),
                onRatingClick = onRatingClick,
            )
        }
        if (meta.isNotEmpty()) {
            Text(
                meta.joinToString("  ·  "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
        d.releaseDate?.takeIf { it.isNotBlank() }?.let { iso ->
            Text(
                tr("Release date: %s").replace("%s", formatReleaseDate(iso)),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
        if (!d.director.isNullOrBlank()) {
            Text(
                tr("Director: %s").replace("%s", d.director),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
        if (d.writers.isNotEmpty()) {
            Text(
                tr("Writers: %s").replace("%s", d.writers.joinToString(", ")),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}

@Composable
private fun trStatus(status: String): String = when (status.trim().lowercase()) {
    "released" -> tr("Released")
    "returning series" -> tr("Ongoing series")
    "ended" -> tr("Ended")
    "canceled", "cancelled" -> tr("Canceled")
    "in production" -> tr("In production")
    "planned" -> tr("Planned")
    "post production" -> tr("Post production")
    "rumored" -> tr("Rumored")
    "pilot" -> tr("Pilot")
    else -> status
}

private fun formatReleaseDate(iso: String): String {
    val parsed = runCatching {
        java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).parse(iso)
    }.getOrNull() ?: return iso
    val formatted = runCatching {
        val tag = I18n.currentTag
        val locale = if (tag.isBlank()) java.util.Locale.getDefault()
        else java.util.Locale.forLanguageTag(tag)
        java.text.DateFormat.getDateInstance(java.text.DateFormat.LONG, locale).format(parsed)
    }.getOrNull()
    return formatted ?: iso
}

@Composable
private fun AgeChip(label: String) {
    val tint = ageTint(label)
    val shape = RoundedCornerShape(12.dp)
    Box(
        Modifier
            .clip(shape)
            .background(tint.copy(alpha = 0.12f))
            .border(1.dp, tint.copy(alpha = 0.32f), shape)
            .padding(horizontal = 10.dp, vertical = 3.dp)
    ) {
        Text(
            label,
            color = tint,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}


private val IMDbYellow = Color(0xFFF5C518)
private val TmdbCyan = Color(0xFF01B4E4)
private val TomatoRed = Color(0xFFFA320A)
private val TomatoGreen = Color(0xFF3FA33F)
private val MetacriticGreen = Color(0xFF00CE7A)
private val MetacriticYellow = Color(0xFFFFBD3F)
private val MetacriticRed = Color(0xFFFF6871)
private val LetterboxdGreen = Color(0xFF00C030)
private val AnilistBlue = Color(0xFF02A9FF)

private val AgeGreen = Color(0xFF34C759)
private val AgeAmber = Color(0xFFFFB020)
private val AgeRed = Color(0xFFE5484D)
private val AgeNeutral = Color(0xFF8A94A6)

private fun ageTint(label: String): Color {
    val v = label.trim().uppercase(java.util.Locale.US)
    when {
        // Adults only.
        v == "R" || v == "NC-17" || v == "X" || v == "XXX" || v == "TV-MA" ||
            v == "MA" || v == "M18" || v.startsWith("R18") -> return AgeRed
        // Guidance / teens: the US "PG" family, the MPAA-style "M", and the
        // certificate boards whose own word means "watch it with them".
        v.startsWith("PG") || v == "M" || v == "ATP" -> return AgeAmber
        // For everyone.
        v.startsWith("G") || v.startsWith("TV-Y") || v == "U" || v == "E" ||
            v == "ALL" || v == "TP" -> return AgeGreen
    }
    val number = Regex("\\d+").find(v)?.value?.toIntOrNull()
    return when {
        number == null -> AgeNeutral
        number >= 18 -> AgeRed
        number >= 12 -> AgeAmber
        else -> AgeGreen
    }
}

/** True when a tomatometer score sits in the site's "rotten" band. The band
 *  comes from the lookup itself (it reads RT's own sentiment), with the 60%
 *  rule as the fallback for a row cached before that was captured. */
private fun isRotten(r: TitleRating): Boolean = when (r.verdict) {
    RatingVerdict.ROTTEN -> true
    RatingVerdict.FRESH, RatingVerdict.CERTIFIED_FRESH -> false
    else -> percentOf(r.value) in 0..59
}

private fun ratingTint(r: TitleRating): Color = when (r.source) {
    RatingSource.IMDB -> IMDbYellow
    RatingSource.TMDB -> TmdbCyan
    RatingSource.ANILIST -> AnilistBlue
    RatingSource.TOMATOMETER -> if (isRotten(r)) TomatoGreen else TomatoRed
    RatingSource.POPCORN -> TomatoRed
    RatingSource.LETTERBOXD -> LetterboxdGreen
    RatingSource.METACRITIC -> when (r.verdict) {
        RatingVerdict.ACCLAIM, RatingVerdict.FAVORABLE -> MetacriticGreen
        RatingVerdict.MIXED -> MetacriticYellow
        RatingVerdict.UNFAVORABLE, RatingVerdict.DISASTER -> MetacriticRed
        else -> when (val s = r.value.trim().toIntOrNull()) {
            null -> MetacriticGreen
            in 61..Int.MAX_VALUE -> MetacriticGreen
            in 40..60 -> MetacriticYellow
            else -> MetacriticRed
        }
    }
}

private fun percentOf(value: String): Int =
    value.trim().removeSuffix("%").trim().toIntOrNull() ?: -1

private fun ratingFraction(r: TitleRating): Float {
    val clean = r.value.trim().removeSuffix("%").substringBefore("/").trim().toFloatOrNull() ?: 0f
    return when (r.source) {
        RatingSource.IMDB, RatingSource.TMDB -> (clean / 10f).coerceIn(0f, 1f)
        RatingSource.LETTERBOXD -> (clean / 5f).coerceIn(0f, 1f)
        RatingSource.TOMATOMETER, RatingSource.POPCORN, RatingSource.METACRITIC, RatingSource.ANILIST ->
            (if (clean <= 10f && !r.value.contains("%") && r.source == RatingSource.ANILIST) clean / 10f else clean / 100f)
                .coerceIn(0f, 1f)
    }
}

private fun ratingShortLabel(source: RatingSource): String = when (source) {
    RatingSource.IMDB -> "IMDb"
    RatingSource.TMDB -> "TMDB"
    RatingSource.ANILIST -> "AL"
    RatingSource.TOMATOMETER -> "RT"
    RatingSource.POPCORN -> "AUD"
    RatingSource.METACRITIC -> "META"
    RatingSource.LETTERBOXD -> "LBXD"
}

/** Shared ratings renderer used by every Detail UI style so the Studio Hub
 *  [RatingUiPreset] applies universally and ratings wrap cleanly without ever
 *  clipping the last badge (e.g. TMDB) off the right edge. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RatingBadgesGroup(
    ratings: List<TitleRating>,
    preset: com.hikari.app.customization.RatingUiPreset,
    modifier: Modifier = Modifier,
    centered: Boolean = false,
    onRatingClick: (TitleRating) -> Unit,
) {
    if (ratings.isEmpty()) return
    if (com.hikari.app.ui.theme.isExpressiveUi() && !com.hikari.app.tv.TvMode.current()) {
        val cs = MaterialTheme.colorScheme
        val rowCap = when {
            ratings.size <= 4 -> ratings.size.coerceAtLeast(1)
            ratings.size <= 6 -> 3
            else -> 4
        }
        Column(
            modifier = modifier.fillMaxWidth(),
            horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ratings.chunked(rowCap).forEach { chunk ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    chunk.forEach { r ->
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(22.dp))
                                .background(cs.surfaceContainerLow)
                                .clickable { onRatingClick(r) }
                                .padding(horizontal = 8.dp, vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(cs.primaryContainer)
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    ratingShortLabel(r.source),
                                    color = cs.onPrimaryContainer,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                            Text(
                                r.value,
                                color = cs.onSurface,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                    // Full-width balanced cards: no empty trailing spacer slots.
                }
            }
        }
        return
    }
    when (preset) {
        com.hikari.app.customization.RatingUiPreset.CLASSIC_PILLS -> {
            FlowRow(
                modifier = modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp, if (centered) Alignment.CenterHorizontally else Alignment.Start),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ratings.forEach { r -> RatingBadge(r) { onRatingClick(r) } }
            }
        }
        com.hikari.app.customization.RatingUiPreset.STAT_TILES -> {
            FlowRow(
                modifier = modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp, if (centered) Alignment.CenterHorizontally else Alignment.Start),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ratings.forEach { r ->
                    val tint = ratingTint(r)
                    Column(
                        modifier = Modifier
                            .widthIn(min = 60.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(tint.copy(alpha = 0.13f))
                            .clickable { onRatingClick(r) }
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        RatingMark(r.source, tint)
                        Text(
                            r.value,
                            color = tint,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
        com.hikari.app.customization.RatingUiPreset.UNIFIED_BAR -> {
            Column(
                modifier = modifier.fillMaxWidth(),
                horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ratings.chunked(5).forEach { chunk ->
                    val isExprBar = com.hikari.app.ui.theme.isExpressiveUi()
                    val barShape = RoundedCornerShape(if (isExprBar) 24.dp else 14.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(barShape)
                            .background(if (isExprBar) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.52f))
                            .then(if (isExprBar) Modifier else Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.38f), barShape))
                            .padding(vertical = if (isExprBar) 12.dp else 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        chunk.forEachIndexed { idx, r ->
                            if (idx > 0) {
                                Box(
                                    Modifier
                                        .width(1.dp)
                                        .height(26.dp)
                                        .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                                )
                            }
                            val tint = ratingTint(r)
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onRatingClick(r) }
                                    .padding(horizontal = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                RatingMark(r.source, tint)
                                Text(
                                    r.value,
                                    color = tint,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }
        com.hikari.app.customization.RatingUiPreset.CIRCULAR_RINGS -> {
            FlowRow(
                modifier = modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp, if (centered) Alignment.CenterHorizontally else Alignment.Start),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ratings.forEach { r ->
                    val tint = ratingTint(r)
                    val frac = ratingFraction(r)
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onRatingClick(r) }
                            .padding(horizontal = 2.dp, vertical = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                            Canvas(Modifier.fillMaxSize()) {
                                val sw = 3.6.dp.toPx()
                                val inset = sw / 2f
                                val arcSize = androidx.compose.ui.geometry.Size(size.width - sw, size.height - sw)
                                val topLeft = androidx.compose.ui.geometry.Offset(inset, inset)
                                drawArc(
                                    color = tint.copy(alpha = 0.20f),
                                    startAngle = 0f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = sw),
                                )
                                drawArc(
                                    color = tint,
                                    startAngle = -90f,
                                    sweepAngle = 360f * frac,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = androidx.compose.ui.graphics.drawscope.Stroke(
                                        width = sw,
                                        cap = androidx.compose.ui.graphics.StrokeCap.Round,
                                    ),
                                )
                            }
                            Text(
                                r.value,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                            )
                        }
                        Text(
                            ratingShortLabel(r.source),
                            color = tint,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
        com.hikari.app.customization.RatingUiPreset.EDITORIAL_SPLIT -> {
            FlowRow(
                modifier = modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp, if (centered) Alignment.CenterHorizontally else Alignment.Start),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ratings.forEach { r ->
                    val tint = ratingTint(r)
                    Row(
                        modifier = Modifier
                            .clickable { onRatingClick(r) }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Text(
                            r.value,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                        )
                        Column(
                            Modifier.padding(bottom = 3.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Box(
                                Modifier
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(tint),
                            )
                            Text(
                                ratingShortLabel(r.source),
                                color = tint,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
        com.hikari.app.customization.RatingUiPreset.STACKED_METERS -> {
            Column(
                modifier = modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ratings.chunked(2).forEach { pair ->
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        pair.forEach { r ->
                            val tint = ratingTint(r)
                            val frac = ratingFraction(r)
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.36f))
                                    .clickable { onRatingClick(r) }
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    RatingMark(r.source, tint)
                                    Text(
                                        r.value,
                                        color = tint,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                    )
                                }
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(tint.copy(alpha = 0.18f)),
                                ) {
                                    Box(
                                        Modifier
                                            .fillMaxWidth(frac.coerceAtLeast(0.06f))
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(tint),
                                    )
                                }
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

/** One rating badge: the site's mark, then its number, in the site's colour on
 *  a tinted glass pill — so a row of six still reads as one strip. Tapping it
 *  opens the explanation dialog. */
@Composable
private fun RatingBadge(r: TitleRating, onClick: () -> Unit) {
    val tint = ratingTint(r)
    val isExpr = com.hikari.app.ui.theme.isExpressiveUi()
    val shape = if (isExpr) RoundedCornerShape(50) else RoundedCornerShape(12.dp)
    Row(
        modifier = Modifier
            .clip(shape)
            .background(if (isExpr) MaterialTheme.colorScheme.surfaceContainerLow else tint.copy(alpha = 0.12f))
            .then(if (isExpr) Modifier else Modifier.border(1.dp, tint.copy(alpha = 0.32f), shape))
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = if (isExpr) 6.dp else 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        RatingMark(r.source, tint)
        Text(
            r.value,
            color = tint,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}

@Composable
private fun RatingMark(source: RatingSource, tint: Color) {
    when (source) {
        RatingSource.IMDB -> Text(
            "IMDb",
            color = IMDbYellow,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
        RatingSource.TMDB -> Text(
            "TMDB",
            color = TmdbCyan,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
        RatingSource.ANILIST -> Text(
            "AniList",
            color = AnilistBlue,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
        RatingSource.TOMATOMETER -> Box(Modifier.size(width = 11.dp, height = 12.dp)) {
            Box(
                Modifier
                    .size(10.dp)
                    .align(Alignment.BottomCenter)
                    .clip(CircleShape)
                    .background(TomatoRed)
            )
            Box(
                Modifier
                    .size(width = 6.dp, height = 2.5.dp)
                    .align(Alignment.TopCenter)
                    .clip(RoundedCornerShape(1.dp))
                    .background(TomatoGreen)
            )
        }
        RatingSource.POPCORN -> Box(Modifier.size(width = 10.dp, height = 11.dp)) {
            Row(
                Modifier
                    .align(Alignment.BottomCenter)
                    .size(width = 9.dp, height = 8.dp)
                    .clip(RoundedCornerShape(1.dp))
            ) {
                Box(Modifier.weight(1f).height(8.dp).background(Color.White))
                Box(Modifier.weight(1f).height(8.dp).background(TomatoRed))
                Box(Modifier.weight(1f).height(8.dp).background(Color.White))
                Box(Modifier.weight(1f).height(8.dp).background(TomatoRed))
            }
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .size(4.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFFFF0B8))
            )
        }
        RatingSource.METACRITIC -> Box(
            Modifier
                .size(14.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(tint),
            contentAlignment = Alignment.Center
        ) {
            Text("M", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
        }
        RatingSource.LETTERBOXD -> Row(horizontalArrangement = Arrangement.spacedBy(1.5.dp)) {
            listOf(Color(0xFFFF8000), Color(0xFF00E054), Color(0xFF40BCF4)).forEach { c ->
                Box(
                    Modifier
                        .size(4.5.dp)
                        .clip(CircleShape)
                        .background(c)
                )
            }
        }
    }
}

/** What the source calls the number it published. */
private fun ratingTitle(source: RatingSource): String = when (source) {
    RatingSource.IMDB -> "IMDb rating"
    RatingSource.TOMATOMETER -> "Rotten Tomatoes Tomatometer"
    RatingSource.POPCORN -> "Rotten Tomatoes Audience score"
    RatingSource.METACRITIC -> "Metacritic Metascore"
    RatingSource.LETTERBOXD -> "Letterboxd rating"
    RatingSource.TMDB -> "TMDB score"
    RatingSource.ANILIST -> "AniList score"
}

/** The site itself, for the "open the source" action. Brand names, so they are
 *  not translated. */
private fun ratingSite(source: RatingSource): String = when (source) {
    RatingSource.IMDB -> "IMDb"
    RatingSource.TOMATOMETER, RatingSource.POPCORN -> "Rotten Tomatoes"
    RatingSource.METACRITIC -> "Metacritic"
    RatingSource.LETTERBOXD -> "Letterboxd"
    RatingSource.TMDB -> "TMDB"
    RatingSource.ANILIST -> "AniList"
}

/** What the number actually measures, in the site's own terms. */
private fun ratingExplain(source: RatingSource): String = when (source) {
    RatingSource.IMDB ->
        "IMDb's score is the weighted average of every vote on the title, out of 10."
    RatingSource.TOMATOMETER ->
        "The share of professional critic reviews that were positive. 60% or more is Fresh; below 60% is Rotten."
    RatingSource.POPCORN ->
        "The share of audience ratings that were positive — what viewers thought, not critics."
    RatingSource.METACRITIC ->
        "A weighted average of professional critic reviews, out of 100. 61 and above is favourable, 40-60 mixed, below 40 unfavourable."
    RatingSource.LETTERBOXD ->
        "The average of Letterboxd members' ratings, out of 5."
    RatingSource.TMDB ->
        "The average user score on TMDB, shown as a percentage."
    RatingSource.ANILIST ->
        "The average user score on AniList, out of 10."
}

/** The scale the number is on, printed small next to it ("8.3 /10"). */
private fun ratingScale(source: RatingSource): String? = when (source) {
    RatingSource.IMDB -> "/10"
    RatingSource.METACRITIC -> "/100"
    RatingSource.LETTERBOXD -> "/5"
    else -> null
}

/** How the site counts what it is averaging, as a template the caller fills. */
private fun ratingVotesLine(source: RatingSource): String = when (source) {
    RatingSource.IMDB, RatingSource.TMDB -> "Based on %s votes"
    else -> "Based on %s ratings"
}

@Composable
private fun RatingDetailDialog(r: TitleRating, onDismiss: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val tint = ratingTint(r)
    val context = androidx.compose.ui.platform.LocalContext.current
    val shape = RoundedCornerShape(20.dp)
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(max = 520.dp)
                .clip(shape)
                .background(scheme.surface)
                .border(1.dp, tint.copy(alpha = 0.45f), shape)
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                RatingMark(r.source, tint)
                Spacer(Modifier.width(8.dp))
                Text(
                    tr(ratingTitle(r.source)),
                    style = MaterialTheme.typography.titleMedium,
                    color = scheme.onSurface,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    r.value,
                    color = tint,
                    fontSize = 40.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1
                )
                ratingScale(r.source)?.let { scale ->
                    Text(
                        " " + scale,
                        color = scheme.onSurfaceVariant,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                }
                r.verdict?.let { v ->
                    Spacer(Modifier.width(10.dp))
                    val chipShape = RoundedCornerShape(8.dp)
                    Box(
                        Modifier
                            .padding(bottom = 6.dp)
                            .clip(chipShape)
                            .background(tint.copy(alpha = 0.16f))
                            .border(1.dp, tint.copy(alpha = 0.45f), chipShape)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            tr(v.label),
                            color = tint,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                tr(ratingExplain(r.source)),
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant
            )
            r.average?.let { avg ->
                if (r.source != RatingSource.LETTERBOXD) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        tr("Average score: %s").replace("%s", avg),
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurface
                    )
                }
            }
            r.votes?.takeIf { it > 0 }?.let { votes ->
                Spacer(Modifier.height(8.dp))
                Text(
                    tr(ratingVotesLine(r.source)).replace("%s", formatCount(votes)),
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurface
                )
            }
            r.url?.let { url ->
                Spacer(Modifier.height(12.dp))
                TextButton(
                    onClick = {
                        onDismiss()
                        openRatingPage(context, url, ratingSite(r.source))
                    }
                ) {
                    Text(tr("Open on %s").replace("%s", ratingSite(r.source)), color = tint)
                }
            }
            Spacer(Modifier.height(4.dp))
            TextButton(onClick = onDismiss) {
                Text(tr("Close"), color = scheme.onSurface)
            }
        }
    }
}

/** "14,283" — grouped, because a five- or six-figure review count is
 *  unreadable without separators. */
private fun formatCount(n: Long): String {
    val s = n.toString()
    val sb = StringBuilder(s.length + 4)
    for ((i, c) in s.withIndex()) {
        if (i > 0 && (s.length - i) % 3 == 0) sb.append(',')
        sb.append(c)
    }
    return sb.toString()
}

/** Opens a rating site in whatever the device uses for links, falling back to
 *  the in-app web view when nothing answers. The browser launch is stamped
 *  trusted (see ExternalLinks.launch): our own UI, never an extension. */
private fun openRatingPage(context: android.content.Context, url: String, title: String) {
    val opened = runCatching {
        com.hikari.app.net.ExtensionUiGuard.runTrusted {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }
    }.isSuccess
    if (opened) return
    runCatching {
        context.startActivity(
            Intent(context, WebViewActivity::class.java).apply {
                putExtra("url", url)
                putExtra("title", title)
            }
        )
    }
}

@Composable
private fun CastRow(
    cast: List<CastMember>,
    characters: Boolean = false,
    onClick: (CastMember) -> Unit,
) {
    Column(Modifier.padding(top = 14.dp)) {
        Text(
            tr(if (characters) "Characters" else "Cast"),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            itemsIndexed(cast) { _, c ->
                Column(
                    Modifier
                        .width(84.dp)
                        .clickable { onClick(c) },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        val profile = PosterLoader.model(c.profileUrl)
                        if (profile != null) {
                            AsyncImage(
                                model = profile,
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            // No headshot: the first initial of the name, so the
                            // circle never reads as an empty/broken cell.
                            Text(
                                c.name.trim().take(1).uppercase(),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Text(
                        c.name,
                        style = MaterialTheme.typography.labelMedium,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                    c.character?.let { role ->
                        Text(
                            // A role is content, so only our own dictionary can
                            // help (the dictionary carries the handful that
                            // appear again and again — "(voice)", "Himself",
                            // "Narrator"); a real character's name passes
                            // through untouched.
                            tr(role),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 1.dp)
                        )
                    }
                }
            }
        }
    }
}

/** Trailer thumbnails (TMDB `videos` → YouTube stills). Tapping hands the
 *  video to the YouTube app (see [openYouTubeVideo]) instead of playing it in
 *  the in-app WebView, where YouTube's m.youtube.com redirect is blocked. */
@Composable
private fun TrailerRow(trailers: List<Trailer>, onClick: (Trailer) -> Unit) {
    Column(Modifier.padding(top = 14.dp)) {
        Text(
            tr("Trailers"),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            itemsIndexed(trailers) { _, t ->
                Column(
                    Modifier
                        .width(200.dp)
                        .clickable { onClick(t) }
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        val thumb = PosterLoader.model(t.thumbnailUrl)
                        if (thumb != null) {
                            AsyncImage(
                                model = thumb,
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        }
                        Box(
                            Modifier
                                .align(Alignment.Center)
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.55f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Filled.PlayArrow,
                                contentDescription = null,
                                tint = Color.White
                            )
                        }
                    }
                    Text(
                        t.name,
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    Text(
                        t.type,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun TvCs3EpisodeCard(
    ep: Episode,
    tmdbStill: String?,
    fallbackBlur: String?,
    watchState: Int,
    progress: Float,
    hideSpoilers: Boolean,
    isAnime: Boolean = false,
    /** TMDB's episode title/overview (see tvEpMeta): used ONLY when the
     *  provider shipped none of its own — never over provider text. */
    tmdbName: String? = null,
    tmdbOverview: String? = null,
    onPlay: () -> Unit,
    onDownload: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val epNum = ep.number
    val code = if (ep.season != null && ep.season > 0) "S" + ep.season + " \u00b7 " + tr("Episode %s").replace("%s", epNum.toString()).uppercase()
    else tr("Episode %s").replace("%s", epNum.toString()).uppercase()
    val title = ep.name?.takeIf { it.isNotBlank() }
        ?: tmdbName?.takeIf { it.isNotBlank() }
        ?: tr("Episode %s").replace("%s", epNum.toString())
    val desc = when {
        isEpisodeUnaired(ep.released) -> tr("Not released yet")
        !ep.overview.isNullOrBlank() -> ep.overview.trim()
        !tmdbOverview.isNullOrBlank() -> tmdbOverview.trim()
        else -> ""
    }
    val mins = ep.runtime?.takeIf { it > 0 }
    val duration = mins?.let { if (it >= 60) (it / 60).toString() + "h " + (it % 60).toString() + "m" else it.toString() + "m" }
    val dateText = ep.released?.trim()?.takeIf { it.isNotBlank() }?.take(10)
    Cs3EpisodeCard(
        // The desktop order: the TMDB still first, the episode's own
        // provider thumbnail only as the fallback.
        art = PosterLoader.model(tmdbStill?.takeIf { it.isNotBlank() } ?: ep.image?.takeIf { it.isNotBlank() }),
        fallbackBlur = PosterLoader.model(fallbackBlur),
        code = code,
        title = title,
        desc = desc,
        duration = duration,
        dateText = dateText,
        siteLabel = if (isAnime) "MAL" else "TMDB",
        rating10 = ep.rating?.takeIf { it > 0.0 },
        progress = if (watchState == 1) progress else 0f,
        watched = watchState == 2,
        hideSpoilers = hideSpoilers,
        onPlay = onPlay,
        onDownload = onDownload,
        modifier = modifier,
        textScale = 0.85f,
    )
}

@Composable
private fun EpisodePosterCard(
    ep: Episode,
    fallbackImage: String? = null,
    /** TMDB still for this episode (TV only): fills the frame when the
     *  provider shipped no thumbnail of its own. Null keeps the old art. */
    tmdbStill: String? = null,
    /** Television: the TMDB still wins over the provider thumbnail (desktop
     *  parity). Phones keep the old provider-first order. */
    tmdbFirst: Boolean = false,
    onClick: () -> Unit,
    onDownload: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    sizeScale: Float = 1f,
    /** Frosted-glass card variant (Settings → App Layout → Episode UI). */
    glass: Boolean = false,
    /** Anti-spoiler: blur the still and mask the title/overview. */
    hideSpoilers: Boolean = false,
    /** Per-episode watch state (see epWatchState): 0 = untouched, 1 =
     *  watching, 2 = watched. */
    watchState: Int = 0,
    /** Manual mark (press-hold menu): true = Watched, false = Watching.
     *  Null hides the menu (callers with nowhere to record). */
    onMarkEpisode: ((watched: Boolean) -> Unit)? = null,
) {
    val s = (sizeScale * com.hikari.app.tv.TvUi.textScale()).coerceIn(0.5f, 2.4f)
    val tokens = rememberGlassTokens()
    // Television wears the desktop card language (8dp corners,
    // elevated-black thumb, hairline edge, white/muted text).
    val tvEp = com.hikari.app.tv.TvMode.current()
    val isExprEp = !tvEp && com.hikari.app.ui.theme.isExpressiveUi()
    val premEp = !tvEp && (isPremiumUi() || isExprEp)
    val palEp = if (premEp && !isExprEp) rememberPremiumPalette() else null
    val epCard = if (tvEp) RoundedCornerShape(com.hikari.app.tv.TvDesktop.CornerCard)
    else RoundedCornerShape(if (isExprEp) 18.dp else if (premEp) 14.dp else 10.dp)
    var markOpen by remember { safeStateOf(false) }
    var markHl by remember { safeStateOf(-1) }
    Box(
        (if (glass || premEp) {
            val shape = RoundedCornerShape(if (isExprEp) 20.dp else 16.dp)
            modifier
                .then(if (premEp && !isExprEp) Modifier.premiumPressScale() else Modifier)
                .clip(shape)
                .then(
                    when {
                        isExprEp -> Modifier.scrollReveal(if (tmdbFirst) RevealAxis.Horizontal else RevealAxis.Vertical).background(MaterialTheme.colorScheme.surfaceContainerLow)
                        premEp && palEp != null && !glass -> Modifier
                            .background(palEp.cardBrush)
                            .border(1.dp, palEp.rimBrush, shape)
                        else -> Modifier
                            .background(Brush.verticalGradient(listOf(tokens.fillTop, tokens.fillBottom)))
                            .border(1.dp, SolidColor(tokens.border), shape)
                    }
                )
                .padding((8f * s).dp)
        } else {
            modifier
                .clip(epCard)
        })
    ) {
    Column(
        Modifier
            .fillMaxWidth()
            .episodeMarkGesture(
                onClick = onClick,
                enabled = onMarkEpisode != null,
                onHoldOpen = { markHl = -1; markOpen = true },
                onHighlight = { markHl = it },
                onSlidePick = { hl ->
                    if (hl == 0 || hl == 1) {
                        onMarkEpisode?.invoke(hl == 0)
                        markOpen = false
                    }
                },
            )
            .tvPress(previewPass = false, onClick = onClick)
            .padding(bottom = (4f * s).dp)
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(1.55f)
                .clip(epCard)
                .background(
                    if (tvEp) com.hikari.app.tv.TvDesktop.SurfaceElevated
                    else MaterialTheme.colorScheme.surfaceVariant
                )
                .then(
                    if (tvEp) Modifier.border(
                        1.dp,
                        com.hikari.app.tv.TvDesktop.GlassEdge,
                        epCard,
                    ) else Modifier
                )
        ) {
            val pUrl = if (tmdbFirst) tmdbStill?.takeIf { it.isNotBlank() } ?: ep.image?.takeIf { it.isNotBlank() } ?: fallbackImage
            else ep.image?.takeIf { it.isNotBlank() } ?: tmdbStill?.takeIf { it.isNotBlank() } ?: fallbackImage
            val bUrl = when {
                pUrl != tmdbStill && !tmdbStill.isNullOrBlank() -> tmdbStill
                pUrl != fallbackImage && !fallbackImage.isNullOrBlank() -> fallbackImage
                else -> null
            }
            EpisodeThumbImage(
                primary = pUrl,
                fallback = bUrl,
                contentDescription = tr("Episode %s").replace("%s", ep.number.toString()),
                modifier = Modifier.fillMaxSize()
                    .then(if (hideSpoilers) Modifier.blur(16.dp) else Modifier),
                contentScale = ContentScale.Crop,
            )
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding((6f * s).dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.Black.copy(alpha = 0.72f))
                    .padding(horizontal = (7f * s).dp, vertical = (3f * s).dp)
            ) {
                Text(
                    "E" + ep.number.toString().padStart(2, '0'),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
            if (isEpisodeUnaired(ep.released)) {
                Box(
                    Modifier
                        .align(Alignment.TopStart)
                        .padding((6f * s).dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.92f))
                        .padding(horizontal = (7f * s).dp, vertical = (3f * s).dp)
                ) {
                    Text(
                        tr("Not released yet"),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
            Box(
                Modifier
                    .align(Alignment.Center)
                    .size((34f * s).dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.60f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = tr("Play"), tint = Color.White)
            }
            if (onDownload != null) {
                IconButton(
                    onClick = onDownload,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size((36f * s).dp)
                        .tvPress(previewPass = true, onClick = onDownload)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_download),
                        contentDescription = tr("Download"),
                        tint = Color.White,
                        modifier = Modifier.size((18f * s).dp)
                    )
                }
            }
        }
        Text(
            if (hideSpoilers) tr("Episode %s").replace("%s", ep.number.toString())
            else ep.name?.ifBlank { tr("Episode %s").replace("%s", ep.number.toString()) }
                ?: tr("Episode %s").replace("%s", ep.number.toString()),
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = (MaterialTheme.typography.labelMedium.fontSize.value * s).sp
            ),
            color = if (tvEp) com.hikari.app.tv.TvDesktop.TextPrimary else Color.Unspecified,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = (2f * s).dp, top = (5f * s).dp, end = (2f * s).dp)
        )
        val showDescription = HikariApp.instance.store.episodeDescriptionFlow().collectAsState(initial = true).value
        if (showDescription && (!ep.overview.isNullOrBlank() || hideSpoilers)) {
            Text(
                if (hideSpoilers) tr("Hidden to avoid spoilers") else ep.overview!!.trim(),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = (MaterialTheme.typography.labelSmall.fontSize.value * s).sp
                ),
                color = if (tvEp) com.hikari.app.tv.TvDesktop.TextMuted
                else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = (2f * s).dp, top = (2f * s).dp, end = (2f * s).dp)
            )
        }
    }
    if (onMarkEpisode != null) {
        EpisodeMarkMenu(
            expanded = markOpen,
            watchState = watchState,
            highlight = markHl,
            onPick = { w -> onMarkEpisode.invoke(w); markOpen = false },
            onDismiss = { markOpen = false },
        )
    }
    }
}

private fun isEpisodeUnaired(released: String?): Boolean {
    val t = released?.trim().orEmpty()
    if (t.isBlank()) return false
    val today = java.util.Calendar.getInstance()
    today.set(java.util.Calendar.HOUR_OF_DAY, 0)
    today.set(java.util.Calendar.MINUTE, 0)
    today.set(java.util.Calendar.SECOND, 0)
    today.set(java.util.Calendar.MILLISECOND, 0)
    fun parsed(vararg formats: String): java.util.Date? {
        for (f in formats) {
            val d = runCatching {
                val sdf = java.text.SimpleDateFormat(f, java.util.Locale.US)
                sdf.isLenient = false
                sdf.parse(t.take(30))
            }.getOrNull()
            if (d != null) return d
        }
        return null
    }
    val head = t.take(10)
    val d = if (Regex("""\d{4}-\d{2}-\d{2}""").matches(head)) {
        parsed("yyyy-MM-dd", "yyyy-MM-dd'T'HH:mm:ss", "yyyy-MM-dd HH:mm:ss")
    } else {
        parsed(
            "MMMM d, yyyy", "MMM d, yyyy", "d MMMM yyyy", "d MMM yyyy",
            "dd/MM/yyyy", "d/M/yyyy", "yyyy/MM/dd", "dd.MM.yyyy",
        )
    } ?: return false
    return d.after(today.time)
}

@Composable
private fun EpisodeBigCard(
    ep: Episode,
    fallbackImage: String? = null,
    /** TMDB still for this episode (TV puts it first for desktop parity;
     *  phones keep provider art first via [tmdbFirst]). Null keeps the old
     *  provider-first art. */
    tmdbStill: String? = null,
    /** TV puts the TMDB still first; phones keep provider art first. */
    tmdbFirst: Boolean = true,
    onClick: () -> Unit,
    onDownload: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    sizeScale: Float = 1f,
    /** Frosted-glass card variant (Settings → App Layout → Episode UI). */
    glass: Boolean = false,
    /** Anti-spoiler: blur the still and mask the title/overview. */
    hideSpoilers: Boolean = false,
    /** Per-episode watch state (see epWatchState): 0 = untouched, 1 =
     *  watching, 2 = watched. */
    watchState: Int = 0,
    /** Manual mark (press-hold menu): true = Watched, false = Watching.
     *  Null hides the menu (callers with nowhere to record). */
    onMarkEpisode: ((watched: Boolean) -> Unit)? = null,
) {
    val s = (sizeScale * com.hikari.app.tv.TvUi.textScale()).coerceIn(0.5f, 2.4f)
    val unaired = isEpisodeUnaired(ep.released)
    val tokens = rememberGlassTokens()
    val isExprBig = !com.hikari.app.tv.TvMode.current() && com.hikari.app.ui.theme.isExpressiveUi()
    val premBig = !com.hikari.app.tv.TvMode.current() && (isPremiumUi() || isExprBig)
    val palBig = if (premBig && !isExprBig) rememberPremiumPalette() else null
    var markOpen by remember { safeStateOf(false) }
    var markHl by remember { safeStateOf(-1) }
    Box(
        (if (glass || premBig) {
            val shape = RoundedCornerShape(if (isExprBig) 22.dp else 18.dp)
            modifier
                .then(if (premBig && !isExprBig) Modifier.premiumPressScale() else Modifier)
                .clip(shape)
                .then(
                    when {
                        isExprBig -> Modifier.scrollReveal(RevealAxis.Vertical).background(MaterialTheme.colorScheme.surfaceContainerLow)
                        premBig && palBig != null && !glass -> Modifier
                            .background(palBig.cardBrush)
                            .border(1.dp, palBig.rimBrush, shape)
                        else -> Modifier
                            .background(Brush.verticalGradient(listOf(tokens.fillTop, tokens.fillBottom)))
                            .border(1.dp, SolidColor(tokens.border), shape)
                    }
                )
                .padding((9f * s).dp)
        } else {
            modifier
                .clip(RoundedCornerShape(12.dp))
        })
    ) {
    Column(
        Modifier
            .fillMaxWidth()
            .episodeMarkGesture(
                onClick = onClick,
                enabled = onMarkEpisode != null,
                onHoldOpen = { markHl = -1; markOpen = true },
                onHighlight = { markHl = it },
                onSlidePick = { hl ->
                    if (hl == 0 || hl == 1) {
                        onMarkEpisode?.invoke(hl == 0)
                        markOpen = false
                    }
                },
            )
            .tvPress(previewPass = false, onClick = onClick)
            .padding(bottom = (6f * s).dp)
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            val thumbUrl = if (tmdbFirst) {
                tmdbStill?.takeIf { it.isNotBlank() }
                    ?: ep.image?.takeIf { it.isNotBlank() } ?: fallbackImage
            } else {
                ep.image?.takeIf { it.isNotBlank() }
                    ?: tmdbStill?.takeIf { it.isNotBlank() } ?: fallbackImage
            }
            val thumbBackup = when {
                thumbUrl != tmdbStill && !tmdbStill.isNullOrBlank() -> tmdbStill
                thumbUrl != fallbackImage && !fallbackImage.isNullOrBlank() -> fallbackImage
                else -> null
            }
            // 16:9 card still: decode at card size, not full resolution, with
            // instant fallback to TMDB still / show backdrop when MetaHub 404s.
            EpisodeThumbImage(
                primary = thumbUrl,
                fallback = thumbBackup,
                contentDescription = tr("Episode %s").replace("%s", ep.number.toString()),
                modifier = Modifier.fillMaxSize()
                    .then(if (hideSpoilers) Modifier.blur(20.dp) else Modifier),
                contentScale = ContentScale.Crop,
                cellW = 640,
                cellH = 360,
            )
            Box(
                Modifier
                    .align(Alignment.TopStart)
                    .padding((8f * s).dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.Black.copy(alpha = 0.72f))
                    .padding(horizontal = (8f * s).dp, vertical = (4f * s).dp)
            ) {
                Text(
                    "S" + ep.season.toString().padStart(2, '0') +
                        " E" + ep.number.toString().padStart(2, '0'),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
            if (unaired) {
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding((8f * s).dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.92f))
                        .padding(horizontal = (8f * s).dp, vertical = (4f * s).dp)
                ) {
                    Text(
                        tr("Not released yet"),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            } else {
                Box(
                    Modifier
                        .align(Alignment.Center)
                        .size((52f * s).dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.60f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.PlayArrow,
                        contentDescription = tr("Play"),
                        tint = Color.White,
                        modifier = Modifier.size((26f * s).dp)
                    )
                }
            }
            if (onDownload != null && !unaired) {
                IconButton(
                    onClick = onDownload,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size((40f * s).dp)
                        .tvPress(previewPass = true, onClick = onDownload)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_download),
                        contentDescription = tr("Download"),
                        tint = Color.White,
                        modifier = Modifier.size((20f * s).dp)
                    )
                }
            }
            // Nuvio-style rating badge on the still, bottom-start (the
            // download button owns bottom-end): IMDb yellow, dark text.
            if (!unaired && (ep.rating ?: 0.0) > 0.0) {
                Box(
                    Modifier
                        .align(Alignment.BottomStart)
                        .padding((8f * s).dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFFF5C518))
                        .padding(horizontal = (8f * s).dp, vertical = (4f * s).dp)
                ) {
                    Text(
                        "IMDb ★ " + String.format(java.util.Locale.US, "%.1f", ep.rating),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )
                }
            }
        }
        Text(
            if (hideSpoilers) tr("Episode %s").replace("%s", ep.number.toString())
            else ep.name?.ifBlank { tr("Episode %s").replace("%s", ep.number.toString()) }
                ?: tr("Episode %s").replace("%s", ep.number.toString()),
            style = MaterialTheme.typography.titleSmall.copy(
                fontSize = (MaterialTheme.typography.titleSmall.fontSize.value * s).sp
            ),
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = (4f * s).dp, top = (8f * s).dp, end = (4f * s).dp)
        )
        if (!ep.overview.isNullOrBlank() || hideSpoilers) {
            // Nuvio order: title, then the meta line (date • runtime •
            // rating), then the overview — the facts stay visible even when
            // the overview runs long.
            val metaLine = buildString {
                formatEpisodeDate(ep.released)?.let { append(it) }
                ep.runtime?.takeIf { it > 0 }?.let {
                    if (isNotEmpty()) append("  •  ")
                    append("${it}m")
                }
                ep.rating?.takeIf { it > 0.0 }?.let {
                    if (isNotEmpty()) append("  •  ")
                    append(tr("Rated: %s").replace("%s", String.format(java.util.Locale.US, "%.1f", it)))
                }
            }.takeIf { it.isNotBlank() }
            if (!metaLine.isNullOrBlank()) {
                Text(
                    metaLine,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = (4f * s).dp, top = (6f * s).dp, end = (4f * s).dp)
                )
            }
            Text(
                if (hideSpoilers) tr("Hidden to avoid spoilers") else ep.overview!!.trim(),
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = (MaterialTheme.typography.bodySmall.fontSize.value * s).sp
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = (4f * s).dp, top = (3f * s).dp, end = (4f * s).dp)
            )
        } else {
            val metaLine = buildString {
                formatEpisodeDate(ep.released)?.let { append(it) }
                ep.runtime?.takeIf { it > 0 }?.let {
                    if (isNotEmpty()) append("  •  ")
                    append("${it}m")
                }
                ep.rating?.takeIf { it > 0.0 }?.let {
                    if (isNotEmpty()) append("  •  ")
                    append(tr("Rated: %s").replace("%s", String.format(java.util.Locale.US, "%.1f", it)))
                }
            }.takeIf { it.isNotBlank() }
            if (!metaLine.isNullOrBlank()) {
                Text(
                    metaLine,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = (4f * s).dp, top = (6f * s).dp, end = (4f * s).dp)
                )
            }
        }
    }
    if (onMarkEpisode != null) {
        EpisodeMarkMenu(
            expanded = markOpen,
            watchState = watchState,
            highlight = markHl,
            onPick = { w -> onMarkEpisode.invoke(w); markOpen = false },
            onDismiss = { markOpen = false },
        )
    }
    }
}

/** "1999-10-20" (or a longer stamp starting with it) printed the way the
 *  reference clients print it — "October 20, 1999". Anything else passes
 *  through untouched; blank in, null out. */
private fun formatEpisodeDate(raw: String?): String? {
    val t = raw?.trim().orEmpty()
    if (t.isBlank()) return null
    val head = t.take(10)
    if (!Regex("""\d{4}-\d{2}-\d{2}""").matches(head)) return t
    return runCatching {
        val parsed = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).parse(head)
            ?: return t
        java.text.SimpleDateFormat("MMMM d, yyyy", java.util.Locale.US).format(parsed)
    }.getOrNull() ?: t
}

@Composable
private fun EpisodeRow(
    ep: Episode,
    fallbackImage: String? = null,
    /** TMDB still/rating/overview for this episode (every extension gets
     *  them now, phone rows included): shown only where the provider
     *  shipped none. Display only — numbering, order, names and playback
     *  never change. */
    tmdbStill: String? = null,
    tmdbRating: Double? = null,
    tmdbOverview: String? = null,
    /** The whole page shares one identical provider image: the TMDB still
     *  wins, or every row would show that same art forever. */
    tmdbFirst: Boolean = false,
    onClick: () -> Unit,
    /** Download this episode without watching it: the player opens on it and
     *  shows its own download chooser the moment a server is ready. Null hides
     *  the button (callers that have nowhere to send a download). */
    onDownload: (() -> Unit)? = null,
    sizeScale: Float = 1f,
    /** Frosted-glass card variant (Settings → App Layout → Episode UI): the
     *  CloudStream-style rounded translucent card instead of the flat row. */
    glass: Boolean = false,
    /** Anti-spoiler: blur the thumb and mask the title/overview. */
    hideSpoilers: Boolean = false,
    /** Per-episode watch state (see epWatchState): 0 = untouched, 1 =
     *  watching, 2 = watched. Drawn as a small pill under the buttons. */
    watchState: Int = 0,
    /** Manual mark (press-hold menu): true = Watched, false = Watching.
     *  Null hides the menu (callers with nowhere to record). */
    onMarkEpisode: ((watched: Boolean) -> Unit)? = null,
) {
    val s = (sizeScale * com.hikari.app.tv.TvUi.textScale()).coerceIn(0.5f, 2.4f)
    val tokens = rememberGlassTokens()
    // Television rows sit flat on the black page (desktop language) with
    // white/muted text; phones keep the near-page fill.
    val tvRow = com.hikari.app.tv.TvMode.current()
    val isExprRow = !tvRow && com.hikari.app.ui.theme.isExpressiveUi()
    val premRow = !tvRow && (isPremiumUi() || isExprRow)
    val palRow = if (premRow && !isExprRow) rememberPremiumPalette() else null
    var markOpen by remember { safeStateOf(false) }
    var markHl by remember { safeStateOf(-1) }
    Box(
        (if (glass || premRow) {
            val shape = RoundedCornerShape(if (isExprRow) 20.dp else 18.dp)
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .then(if (premRow && !isExprRow) Modifier.premiumPressScale() else Modifier)
                .clip(shape)
                .then(
                    when {
                        isExprRow -> Modifier.scrollReveal(RevealAxis.Vertical).background(MaterialTheme.colorScheme.surfaceContainerLow)
                        premRow && palRow != null && !glass -> Modifier
                            .background(palRow.cardBrush)
                            .border(1.dp, palRow.rimBrush, shape)
                        else -> Modifier
                            .background(Brush.verticalGradient(listOf(tokens.fillTop, tokens.fillBottom)))
                            .border(1.dp, SolidColor(tokens.border), shape)
                    }
                )
        } else {
            Modifier
                .fillMaxWidth()
                .background(
                    if (tvRow) Color.Transparent
                    else com.hikari.app.ui.pageFill(0.98f)
                )
        })
    ) {
    Row(
        Modifier
            .fillMaxWidth()
            .episodeMarkGesture(
                onClick = onClick,
                enabled = onMarkEpisode != null,
                onHoldOpen = { markHl = -1; markOpen = true },
                onHighlight = { markHl = it },
                onSlidePick = { hl ->
                    if (hl == 0 || hl == 1) {
                        onMarkEpisode?.invoke(hl == 0)
                        markOpen = false
                    }
                },
            )
            .tvPress(previewPass = false, onClick = onClick)
            .padding(horizontal = (16f * s).dp, vertical = if (glass) 12.dp else (8f * s).dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val providerArt = ep.image?.takeIf { it.isNotBlank() }
        val tmdbArt = tmdbStill?.takeIf { it.isNotBlank() }
        val pRowUrl = if (tmdbFirst) tmdbArt ?: providerArt ?: fallbackImage else providerArt ?: tmdbArt ?: fallbackImage
        val bRowUrl = when {
            pRowUrl != tmdbArt && !tmdbArt.isNullOrBlank() -> tmdbArt
            pRowUrl != fallbackImage && !fallbackImage.isNullOrBlank() -> fallbackImage
            else -> null
        }
        if (!pRowUrl.isNullOrBlank() || !bRowUrl.isNullOrBlank()) {
            EpisodeThumbImage(
                primary = pRowUrl,
                fallback = bRowUrl,
                contentDescription = null,
                modifier = Modifier
                    .width((100f * s).dp)
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(8.dp))
                    .then(if (hideSpoilers) Modifier.blur(10.dp) else Modifier),
                contentScale = ContentScale.Crop,
            )
        } else {
            Box(
                Modifier
                    .width(100.dp)
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        if (tvRow) com.hikari.app.tv.TvDesktop.SurfaceElevated
                        else MaterialTheme.colorScheme.surfaceVariant
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    ep.number.toString(),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
        Spacer(Modifier.width((12f * s).dp))
        Column(Modifier.weight(1f)) {
            Text(
                ep.number.toString() + ". " + (
                    if (hideSpoilers) tr("Episode %s").replace("%s", ep.number.toString())
                    else ep.name?.ifBlank { tr("Episode %s").replace("%s", ep.number.toString()) }
                        ?: tr("Episode %s").replace("%s", ep.number.toString())
                    ),
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = (MaterialTheme.typography.bodyMedium.fontSize.value * s).sp
                ),
                color = if (tvRow) com.hikari.app.tv.TvDesktop.TextPrimary else Color.Unspecified,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            val aired = formatEpisodeDate(ep.released)
            if (isEpisodeUnaired(ep.released)) {
                Text(
                    tr("Not released yet"),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.tertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            val ratedLine = buildString {
                (ep.rating?.takeIf { it > 0.0 } ?: tmdbRating?.takeIf { it > 0.0 })?.let {
                    append(tr("Rated: %s").replace("%s", String.format(java.util.Locale.US, "%.1f", it)))
                }
                ep.runtime?.takeIf { it > 0 }?.let {
                    if (isNotEmpty()) append("  ")
                    append("${it}m")
                }
            }.takeIf { it.isNotBlank() }
            if (!ratedLine.isNullOrBlank()) {
                Text(
                    ratedLine,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (tvRow) com.hikari.app.tv.TvDesktop.TextMuted
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (!aired.isNullOrBlank()) {
                Text(
                    aired,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (tvRow) com.hikari.app.tv.TvDesktop.TextMuted
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            val showDescription = HikariApp.instance.store.episodeDescriptionFlow().collectAsState(initial = true).value
            val tmdbOv = tmdbOverview?.takeIf { it.isNotBlank() }
            if (showDescription && (!ep.overview.isNullOrBlank() || tmdbOv != null || hideSpoilers)) {
                Text(
                    if (hideSpoilers) tr("Hidden to avoid spoilers") else (ep.overview?.takeIf { it.isNotBlank() } ?: tmdbOv!!).trim(),
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = (MaterialTheme.typography.bodySmall.fontSize.value * s).sp
                    ),
                    color = if (tvRow) com.hikari.app.tv.TvDesktop.TextMuted
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = (2f * s).dp)
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onClick,
                modifier = Modifier.size((44f * s).dp).tvPress(previewPass = false, onClick = onClick),
            ) {
                Icon(
                    Icons.Filled.PlayArrow,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size((24f * s).dp),
                )
            }
            if (onDownload != null) {
                Spacer(Modifier.width((4f * s).dp))
                IconButton(onClick = onDownload, modifier = Modifier.size((44f * s).dp).tvPress(previewPass = true, onClick = onDownload)) {
                    Icon(
                        painter = painterResource(R.drawable.ic_download),
                        contentDescription = tr("Download"),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size((20f * s).dp)
                    )
                }
            }
        }
        if (watchState != 0) {
            Spacer(Modifier.height(2.dp))
            EpisodeWatchBadge(watchState = watchState, sizeScale = s)
        }
        }
    }
    if (onMarkEpisode != null) {
        EpisodeMarkMenu(
            expanded = markOpen,
            watchState = watchState,
            highlight = markHl,
            onPick = { w -> onMarkEpisode.invoke(w); markOpen = false },
            onDismiss = { markOpen = false },
        )
    }
    }
}

/** Nuvio parity: season 0 is shown as "Specials" (never "Season 0"). */
@Composable
private fun seasonTitle(season: Int): String =
    if (season <= 0) tr("Specials") else tr("Season %s").replace("%s", season.toString())

/** Renders the Seasons selector using the chosen Studio Hub [SeasonUiPreset]
 *  (6 genuinely distinct structural layouts, all supporting Specials & TMDB
 *  season metadata). */
/** Episode thumbnail loader that automatically falls back (e.g. from a 404
 *  `episodes.metahub.space` URL to a TMDB still or the show's backdrop/poster)
 *  so episode cards never render as blank black rectangles. */
@Composable
private fun EpisodeThumbImage(
    primary: String?,
    fallback: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    cellW: Int = 0,
    cellH: Int = 0,
) {
    var primaryFailed by remember(primary, fallback) { mutableStateOf(false) }
    val activeUrl = if (!primaryFailed && !primary.isNullOrBlank()) primary else fallback
    val model = if (cellW > 0 && cellH > 0) {
        PosterLoader.cellModel(activeUrl, cellW, cellH) ?: PosterLoader.model(activeUrl)
    } else {
        PosterLoader.model(activeUrl)
    }
    if (model != null) {
        AsyncImage(
            model = model,
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = contentScale,
            onError = {
                if (!primaryFailed && !fallback.isNullOrBlank() && fallback != primary) {
                    primaryFailed = true
                }
            },
        )
    }
}

@Composable
private fun SeasonsPosterStrip(
    seasons: List<Int>,
    activeSeason: Int,
    tmdbSeasons: List<com.hikari.app.data.TmdbMeta.TmdbSeasonSummary>,
    fallbackPoster: String?,
    episodeCounts: Map<Int, Int>,
    preset: com.hikari.app.customization.SeasonUiPreset = com.hikari.app.customization.SeasonUiPreset.POSTER_CARDS,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val byNum = remember(tmdbSeasons) { tmdbSeasons.associateBy { it.seasonNumber } }
    val primary = MaterialTheme.colorScheme.primary
    val onPrimary = MaterialTheme.colorScheme.onPrimary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val onVariant = MaterialTheme.colorScheme.onSurfaceVariant

    when (preset) {
        com.hikari.app.customization.SeasonUiPreset.POSTER_CARDS -> {
            Column(
                modifier = modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    tr("Seasons"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = onSurface,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    seasons.forEach { s ->
                        val selected = s == activeSeason
                        val meta = byNum[s]
                        val poster = meta?.posterUrl?.takeIf { it.isNotBlank() } ?: fallbackPoster
                        val epCount = episodeCounts[s] ?: meta?.episodeCount ?: 0
                        val label = seasonTitle(s)
                        val borderColor = if (selected) primary else Color.White.copy(alpha = 0.14f)
                        Column(
                            modifier = Modifier
                                .width(96.dp)
                                .clickable { onSelect(s) },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(2f / 3f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                    .border(if (selected) 2.dp else 1.dp, borderColor, RoundedCornerShape(10.dp)),
                            ) {
                                if (!poster.isNullOrBlank()) {
                                    AsyncImage(
                                        model = poster,
                                        contentDescription = label,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                } else {
                                    Text(
                                        if (s <= 0) "SP" else "S$s",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = onVariant,
                                        modifier = Modifier.align(Alignment.Center),
                                    )
                                }
                                if (epCount > 0) {
                                    Box(
                                        Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(5.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Color.Black.copy(alpha = 0.72f))
                                            .padding(horizontal = 5.dp, vertical = 2.dp),
                                    ) {
                                        Text(
                                            "$epCount",
                                            color = Color.White,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                            Text(
                                label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) onSurface else onVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
        com.hikari.app.customization.SeasonUiPreset.COMPACT_CHIPS -> {
            Row(
                modifier = modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                seasons.forEach { s ->
                    val selected = s == activeSeason
                    val epCount = episodeCounts[s] ?: byNum[s]?.episodeCount ?: 0
                    val text = if (epCount > 0) "${seasonTitle(s)} · $epCount" else seasonTitle(s)
                    val shape = RoundedCornerShape(999.dp)
                    Box(
                        modifier = Modifier
                            .clip(shape)
                            .background(if (selected) primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                            .border(
                                1.dp,
                                if (selected) primary else Color.White.copy(alpha = 0.14f),
                                shape,
                            )
                            .clickable { onSelect(s) }
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                    ) {
                        Text(
                            text,
                            color = if (selected) onPrimary else onSurface,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
        com.hikari.app.customization.SeasonUiPreset.BANNER_CARDS -> {
            Column(
                modifier = modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    tr("Seasons"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = onSurface,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    seasons.forEach { s ->
                        val selected = s == activeSeason
                        val meta = byNum[s]
                        val poster = meta?.posterUrl?.takeIf { it.isNotBlank() } ?: fallbackPoster
                        val epCount = episodeCounts[s] ?: meta?.episodeCount ?: 0
                        val watermark = if (s <= 0) "SP" else s.toString().padStart(2, '0')
                        val shape = RoundedCornerShape(14.dp)
                        Box(
                            modifier = Modifier
                                .width(156.dp)
                                .height(84.dp)
                                .clip(shape)
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                                .border(if (selected) 2.dp else 1.dp, if (selected) primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.38f), shape)
                                .clickable { onSelect(s) },
                        ) {
                            if (!poster.isNullOrBlank()) {
                                AsyncImage(
                                    model = poster,
                                    contentDescription = seasonTitle(s),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                    alpha = if (selected) 0.55f else 0.34f,
                                )
                            }
                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .background(
                                        androidx.compose.ui.graphics.Brush.verticalGradient(
                                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.80f)),
                                        ),
                                    ),
                            )
                            Text(
                                watermark,
                                color = if (selected) primary.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.22f),
                                fontSize = 30.sp,
                                fontWeight = FontWeight.Black,
                                modifier = Modifier.align(Alignment.TopEnd).padding(end = 10.dp, top = 2.dp),
                            )
                            Column(
                                Modifier.align(Alignment.BottomStart).padding(horizontal = 10.dp, vertical = 8.dp),
                            ) {
                                Text(
                                    seasonTitle(s),
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (epCount > 0) {
                                    Text(
                                        tr("%s episodes").replace("%s", epCount.toString()),
                                        color = Color.White.copy(alpha = 0.75f),
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        com.hikari.app.customization.SeasonUiPreset.SEGMENTED_TABS -> {
            Column(modifier = modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    seasons.forEach { s ->
                        val selected = s == activeSeason
                        Column(
                            modifier = Modifier
                                .clickable { onSelect(s) }
                                .padding(top = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                seasonTitle(s),
                                color = if (selected) onSurface else onVariant,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                                maxLines = 1,
                            )
                            Box(
                                Modifier
                                    .width(if (selected) 36.dp else 18.dp)
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(if (selected) primary else Color.Transparent),
                            )
                        }
                    }
                }
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)),
                )
            }
        }
        com.hikari.app.customization.SeasonUiPreset.NUMBER_RAIL -> {
            Column(
                modifier = modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    tr("Seasons"),
                    style = MaterialTheme.typography.labelLarge,
                    color = onVariant,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    seasons.forEach { s ->
                        val selected = s == activeSeason
                        val epCount = episodeCounts[s] ?: byNum[s]?.episodeCount ?: 0
                        val code = if (s <= 0) "SP" else s.toString().padStart(2, '0')
                        val shape = RoundedCornerShape(12.dp)
                        Column(
                            modifier = Modifier
                                .widthIn(min = 52.dp)
                                .clip(shape)
                                .background(if (selected) primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f))
                                .border(
                                    1.dp,
                                    if (selected) primary else Color.White.copy(alpha = 0.14f),
                                    shape,
                                )
                                .clickable { onSelect(s) }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                code,
                                color = if (selected) onPrimary else onSurface,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                            )
                            if (epCount > 0) {
                                Text(
                                    "${epCount}e",
                                    color = if (selected) onPrimary.copy(alpha = 0.8f) else onVariant,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }
        com.hikari.app.customization.SeasonUiPreset.DROPDOWN_BAR -> {
            var expanded by remember { mutableStateOf(false) }
            val activeMeta = byNum[activeSeason]
            val activePoster = activeMeta?.posterUrl?.takeIf { it.isNotBlank() } ?: fallbackPoster
            val activeCount = episodeCounts[activeSeason] ?: activeMeta?.episodeCount ?: 0
            val shape = RoundedCornerShape(14.dp)
            Box(modifier = modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.50f))
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.38f), shape)
                        .clickable { expanded = true }
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        Modifier
                            .size(width = 32.dp, height = 44.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(MaterialTheme.colorScheme.surface),
                    ) {
                        if (!activePoster.isNullOrBlank()) {
                            AsyncImage(
                                model = activePoster,
                                contentDescription = seasonTitle(activeSeason),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            seasonTitle(activeSeason),
                            color = onSurface,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                        if (activeCount > 0) {
                            Text(
                                tr("%s episodes").replace("%s", activeCount.toString()),
                                color = onVariant,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                            )
                        }
                    }
                    Icon(
                        Icons.Filled.ArrowDropDown,
                        contentDescription = tr("Choose season"),
                        tint = onSurface,
                    )
                }
                DropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false },
                ) {
                    seasons.forEach { s ->
                        val epCount = episodeCounts[s] ?: byNum[s]?.episodeCount ?: 0
                        val itemText = if (epCount > 0) "${seasonTitle(s)} (${epCount})" else seasonTitle(s)
                        DropdownMenuItem(
                            text = {
                                Text(
                                    itemText,
                                    fontWeight = if (s == activeSeason) FontWeight.Bold else FontWeight.Normal,
                                    color = if (s == activeSeason) primary else onSurface,
                                )
                            },
                            onClick = {
                                expanded = false
                                onSelect(s)
                            },
                        )
                    }
                }
            }
        }
    }
}

/** Press-hold (0.5s) slide-to-mark for episodes: a SMALL popup with Watched on
 *  top and Watching below. Long-press opens it; without lifting the finger the
 *  user slides up/down to highlight and lifts to select (a plain tap on a row
 *  picks it too). Works both ways: fresh episodes get marked, and an
 *  auto-marked Watched flips back to Watching (and vice versa). */
@Composable
private fun EpisodeMarkMenu(
    expanded: Boolean,
    watchState: Int,
    highlight: Int,
    onPick: (watched: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        val hlWatched = highlight == 0
        val hlWatching = highlight == 1
        DropdownMenuItem(
            text = {
                Text(
                    tr("Watched"),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (hlWatched || watchState == 2) FontWeight.Bold else FontWeight.Normal,
                    ),
                    color = if (hlWatched || watchState == 2) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
            },
            leadingIcon = {
                Icon(
                    Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = if (hlWatched || watchState == 2) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                )
            },
            trailingIcon = if (watchState == 2) {
                { Text("✓", color = MaterialTheme.colorScheme.primary) }
            } else null,
            onClick = { onPick(true) },
        )
        DropdownMenuItem(
            text = {
                Text(
                    tr("Watching"),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (hlWatching || watchState == 1) FontWeight.Bold else FontWeight.Normal,
                    ),
                    color = if (hlWatching || watchState == 1) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
            },
            leadingIcon = {
                Box(
                    Modifier
                        .size(16.dp)
                        .border(
                            1.5.dp,
                            if (hlWatching || watchState == 1) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            CircleShape,
                        ),
                )
            },
            trailingIcon = if (watchState == 1) {
                { Text("✓", color = MaterialTheme.colorScheme.primary) }
            } else null,
            onClick = { onPick(false) },
        )
    }
}

/** Gesture modifier for [EpisodeMarkMenu]: tap passes through to [onClick],
 *  a 0.5s hold opens the menu, and a continued slide selects on release
 *  (up = Watched, down = Watching). Highlight is -1 until the finger moves;
 *  releasing without a slide keeps the menu open for a tap instead. */
@OptIn(ExperimentalFoundationApi::class)
private fun Modifier.episodeMarkGesture(
    onClick: () -> Unit,
    enabled: Boolean,
    onHoldOpen: () -> Unit,
    onHighlight: (Int) -> Unit,
    onSlidePick: (Int) -> Unit,
): Modifier {
    if (!enabled) return this.combinedClickable(onClick = onClick)
    return this
        .combinedClickable(
            onClick = onClick,
            onLongClick = { onHoldOpen() },
        )
        .pointerInput(enabled) {
            var accum = 0f
            var hl = -1
            detectDragGesturesAfterLongPress(
                onDragStart = {
                    accum = 0f
                    hl = -1
                    onHighlight(-1)
                    onHoldOpen()
                },
                onDrag = { change, amt ->
                    change.consume()
                    accum += amt.y
                    hl = when {
                        accum < -60f -> 0
                        accum > 60f -> 1
                        else -> -1
                    }
                    onHighlight(hl)
                },
                onDragEnd = { onSlidePick(hl) },
                onDragCancel = { },
            )
        }
}

@Composable
private fun EpisodeWatchBadge(
    watchState: Int,
    sizeScale: Float = 1f,
) {
    if (watchState != 1 && watchState != 2) return
    val scheme = MaterialTheme.colorScheme
    val watched = watchState == 2
    Row(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(
                if (watched) scheme.primary.copy(alpha = 0.20f) else Color.Transparent
            )
            .border(
                width = 1.dp,
                color = if (watched) scheme.primary.copy(alpha = 0.60f)
                else scheme.outline.copy(alpha = 0.60f),
                shape = RoundedCornerShape(50),
            )
            .padding(horizontal = (8f * sizeScale).dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (watched) {
            Icon(
                Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = scheme.primary,
                modifier = Modifier.size((11f * sizeScale).dp),
            )
            Spacer(Modifier.width(3.dp))
        }
        Text(
            if (watched) tr("Watched") else tr("Watching"),
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = (11f * sizeScale).sp
            ),
            color = if (watched) scheme.primary else scheme.onSurfaceVariant,
            maxLines = 1,
            softWrap = false,
        )
    }
}

private const val NAME_LOOKUP_MS = 2_500L

private val TITLE_DECORATION_LEAD = Regex(
    "(?i)^\\s*(?:the\\s+|a\\s+|an\\s+)?" +
        "(?:full\\s+)?(?:movies?|films?|tv\\s+series|tv\\s+shows?|series|shows?|" +
        "animes?|animations?|cartoons?|dramas?|documentar(?:y|ies)|officials?)\\s*[:\\-–—]?\\s+",
)

/** The same words when the translator puts them LAST — which is just as common:
 *  the arabic "مسلسل برايكينغ باد" comes back as "Breaking Bad series" and
 *  "انمي ناروتو" as "Naruto anime". */
private val TITLE_DECORATION_TAIL = Regex(
    "(?i)\\s+(?:full\\s+)?(?:movies?|films?|tv\\s+series|tv\\s+shows?|series|shows?|" +
        "animes?|animations?|cartoons?|dramas?|documentar(?:y|ies))\\s*$",
)

private fun stripSearchDecorations(name: String): String {
    var s = name.trim()
    repeat(3) {
        var next = s.replaceFirst(TITLE_DECORATION_LEAD, "").trim()
        next = next.replaceFirst(TITLE_DECORATION_TAIL, "").trim()
        if (next == s) return s
        if (next.length < 3 || next.all { it.isDigit() }) return s
        s = next
    }
    return s
}

private suspend fun englishSearchName(title: String, isTmdbRow: Boolean): String? {
    // A TMDB row resolves its own original name (see the call site), so this is
    // only ever the extension-item path.
    if (isTmdbRow) return null
    val own = title.trim()
    if (own.isBlank()) return null
    val english = withTimeoutOrNull(NAME_LOOKUP_MS) {
        withContext(Dispatchers.IO) {
            runCatching { Translator.translate(own).trim() }.getOrNull()
        }
    }?.takeIf { it.isNotBlank() && it != own } ?: return null
    return stripSearchDecorations(english).ifBlank { english }
}

/**
 * Full-width watch-status strip: status icon + label on the left, the action
 * on the right, all in one tappable card (the layout from the reference).
 * Replaces the separate Watched / Watching / Change pills.
 */
@Composable
private fun DetailPillTabs(
    selected: String,
    hasEpisodes: Boolean = false,
    hasCast: Boolean,
    hasProduction: Boolean,
    hasTrailer: Boolean,
    tabOrder: List<String> = com.hikari.app.customization.HikariCustomConfig.DEFAULT_DETAIL_TABS,
    onSelect: (String) -> Unit,
) {
    val available = LinkedHashMap<String, String>()
    if (hasEpisodes) available["episodes"] = tr("Episodes")
    available["details"] = tr("Details")
    if (hasCast) available["cast"] = tr("Cast")
    if (hasProduction) available["production"] = tr("Production")
    if (hasTrailer) available["trailer"] = tr("Trailer")
    val tabs = buildList {
        for (key in tabOrder) {
            available[key]?.let { add(key to it) }
        }
        for ((k, v) in available) {
            if (none { it.first == k }) add(k to v)
        }
    }
    if (tabs.size <= 1) return
    val tabCfg = com.hikari.app.customization.HikariCustomStore.config.collectAsState().value
    val tabTpl = if (tabCfg.studioHubEnabled) tabCfg.detailUiTemplate else com.hikari.app.customization.DetailUiTemplate.CLASSIC
    val accent = MaterialTheme.colorScheme.primary
    val selIdx = tabs.indexOfFirst { it.first == selected }.coerceAtLeast(0)
    if (com.hikari.app.ui.theme.isExpressiveUi()) {
        // Horizontally scrollable natural-width pills so "Production" and every
        // other tab ALWAYS render their full label with zero "..." truncation.
        Row(
            Modifier
                .fillMaxWidth()
                .padding(top = 4.dp, bottom = 10.dp)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEachIndexed { i, (k, label) ->
                val on = i == selIdx
                Box(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (on) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceContainerLow
                        )
                        .clickable { onSelect(k) }
                        .padding(vertical = 10.dp, horizontal = 16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (on) FontWeight.ExtraBold else FontWeight.SemiBold,
                        color = if (on) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
        return
    }
    when (tabTpl) {
        com.hikari.app.customization.DetailUiTemplate.CINEMA_THEATER -> {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp).horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.Center,
            ) {
                tabs.forEachIndexed { i, (k, label) ->
                    val on = i == selIdx
                    Column(
                        Modifier.clickable { onSelect(k) }.padding(horizontal = 14.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = if (on) FontWeight.ExtraBold else FontWeight.Medium, color = if (on) accent else MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(4.dp))
                        Box(Modifier.width(if (on) 28.dp else 0.dp).height(3.dp).clip(RoundedCornerShape(50)).background(accent))
                    }
                }
            }
        }
        com.hikari.app.customization.DetailUiTemplate.POSTER_SPLIT -> {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp).horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                tabs.forEachIndexed { i, (k, label) ->
                    val on = i == selIdx
                    Box(
                        Modifier.clip(RoundedCornerShape(4.dp))
                            .background(if (on) accent else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                            .border(1.dp, if (on) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f), RoundedCornerShape(4.dp))
                            .clickable { onSelect(k) }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                    ) {
                        Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }
        com.hikari.app.customization.DetailUiTemplate.EDITORIAL_DOSSIER -> {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                    tabs.forEachIndexed { i, (k, label) ->
                        val on = i == selIdx
                        Text(
                            label.uppercase(),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (on) FontWeight.Black else FontWeight.Medium,
                            color = if (on) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.clickable { onSelect(k) }.padding(vertical = 8.dp),
                        )
                    }
                }
                androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
            }
        }
        com.hikari.app.customization.DetailUiTemplate.COMPACT_STUDIO -> {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp).horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                tabs.forEachIndexed { i, (k, label) ->
                    val on = i == selIdx
                    Box(
                        Modifier.clip(RoundedCornerShape(8.dp))
                            .background(if (on) accent.copy(alpha = 0.22f) else Color.Transparent)
                            .border(1.dp, if (on) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.22f), RoundedCornerShape(8.dp))
                            .clickable { onSelect(k) }
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    ) {
                        Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = if (on) FontWeight.Bold else FontWeight.Normal, color = if (on) accent else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        else -> {
            com.hikari.app.ui.premium.PremiumSegmentedBar(
                labels = tabs.map { it.second },
                selectedIndex = selIdx,
                onSelect = { idx -> onSelect(tabs.getOrNull(idx)?.first ?: tabs.first().first) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 8.dp),
            )
        }
    }
}

@Composable
private fun MarkStrip(
    watched: Boolean,
    watching: Boolean,
    later: Boolean,
    onClick: () -> Unit,
) {
    val pal = rememberPremiumPalette()
    val active = watched || watching || later
    val status = when {
        watched -> tr("Watched")
        watching -> tr("Watching")
        later -> tr("Watch later")
        else -> tr("Not watched")
    }
    val action = if (active) tr("Change") else tr("Mark")
    val msCfg = com.hikari.app.customization.HikariCustomStore.config.collectAsState().value
    val msTpl = if (msCfg.studioHubEnabled) msCfg.detailUiTemplate else com.hikari.app.customization.DetailUiTemplate.CLASSIC
    val accent = MaterialTheme.colorScheme.primary
    if (com.hikari.app.ui.theme.isExpressiveUi()) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, bottom = 10.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow)
                .clickable(onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(32.dp)
                    .clip(com.hikari.app.ui.theme.ExpressiveScallopShape)
                    .background(if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Text(
                status,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Box(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (active) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.primaryContainer)
                    .padding(horizontal = 12.dp, vertical = 5.dp),
            ) {
                Text(
                    action,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (active) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onPrimaryContainer,
                    maxLines = 1,
                )
            }
        }
        return
    }
    if (msTpl == com.hikari.app.customization.DetailUiTemplate.EDITORIAL_DOSSIER) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 2.dp)) {
            Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("STATUS", style = MaterialTheme.typography.labelSmall, color = accent, fontWeight = FontWeight.Bold, modifier = Modifier.width(68.dp))
                Text(status, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text(action.uppercase(), style = MaterialTheme.typography.labelSmall, color = accent, fontWeight = FontWeight.Black)
            }
            androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
        }
        return
    }
    if (msTpl == com.hikari.app.customization.DetailUiTemplate.COMPACT_STUDIO || msTpl == com.hikari.app.customization.DetailUiTemplate.CINEMA_THEATER) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = if (msTpl == com.hikari.app.customization.DetailUiTemplate.CINEMA_THEATER) Arrangement.Center else Arrangement.Start,
        ) {
            Row(
                Modifier.clip(RoundedCornerShape(50))
                    .background(if (active) accent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                    .border(1.dp, if (active) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f), RoundedCornerShape(50))
                    .clickable(onClick = onClick)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(Icons.Filled.CheckCircle, null, tint = if (active) accent else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
                Text("$status · $action", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            }
        }
        return
    }
    val shape = when (msTpl) {
        com.hikari.app.customization.DetailUiTemplate.POSTER_SPLIT -> RoundedCornerShape(4.dp)
        com.hikari.app.customization.DetailUiTemplate.GLASS_SHEET -> RoundedCornerShape(50)
        else -> RoundedCornerShape(16.dp)
    }
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, bottom = 10.dp)
            .clip(shape)
            .then(
                if (active) Modifier.background(pal.accentStart.copy(alpha = 0.10f))
                else Modifier.background(pal.cardBrush)
            )
            .border(
                1.dp,
                if (active) pal.accentRim else pal.pillBorder,
                shape,
            )
            .premiumPressScale()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            Icons.Filled.CheckCircle,
            contentDescription = null,
            tint = if (active) pal.accentStart else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(9.dp))
        Text(
            status,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Text(
            action,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = pal.accentStart,
            maxLines = 1,
        )
        Spacer(Modifier.width(3.dp))
        Text(
            "\u203A",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = pal.accentStart,
        )
    }
}

@Composable
private fun MarkChip(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    if (com.hikari.app.ui.theme.isExpressiveUi() && !com.hikari.app.tv.TvMode.current()) {
        Row(
            Modifier
                .clip(RoundedCornerShape(50))
                .background(if (active) scheme.primaryContainer else scheme.surfaceContainerLow)
                .clickable { onClick() }
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (active) {
                Icon(
                    Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = scheme.onPrimaryContainer,
                    modifier = Modifier.size(15.dp),
                )
                Spacer(Modifier.width(6.dp))
            }
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold,
                color = if (active) scheme.onPrimaryContainer else scheme.onSurface,
                maxLines = 1,
            )
        }
        return
    }
    val isExprChip = !com.hikari.app.tv.TvMode.current() && com.hikari.app.ui.theme.isExpressiveUi()
    if (isExprChip) {
        val cs = MaterialTheme.colorScheme
        Row(
            Modifier
                .clip(RoundedCornerShape(50))
                .background(if (active) cs.primaryContainer else cs.surfaceContainerHigh)
                .clickable { onClick() }
                .padding(horizontal = 13.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (active) {
                Icon(
                    Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = cs.onPrimaryContainer,
                    modifier = Modifier.size(14.dp),
                )
                Spacer(Modifier.width(6.dp))
            }
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                color = if (active) cs.onPrimaryContainer else cs.onSurfaceVariant,
            )
        }
        return
    }
    val prem = isPremiumUi() && !com.hikari.app.tv.TvMode.current()
    if (prem) {
        val pal = rememberPremiumPalette()
        Row(
            Modifier
                .clip(RoundedCornerShape(50))
                .then(
                    if (active) Modifier.background(pal.accentBrush)
                    else Modifier
                        .background(pal.pillBg)
                        .border(1.dp, pal.pillBorder, RoundedCornerShape(50))
                )
                .premiumPressScale()
                .clickable { onClick() }
                .padding(horizontal = 13.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (active) {
                Icon(
                    Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = pal.onAccent,
                    modifier = Modifier.size(14.dp),
                )
                Spacer(Modifier.width(6.dp))
            }
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                color = if (active) pal.onAccent else scheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
        return
    }
    Row(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(
                if (active) scheme.primary.copy(alpha = 0.18f) else Color.Transparent
            )
            .border(
                width = 1.dp,
                color = if (active) scheme.primary.copy(alpha = 0.55f)
                else scheme.outline.copy(alpha = 0.6f),
                shape = RoundedCornerShape(50),
            )
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (active) {
            Icon(
                Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = scheme.primary,
                modifier = Modifier.size(14.dp),
            )
            Spacer(Modifier.width(6.dp))
        }
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            color = if (active) scheme.primary else scheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}
