package com.hikari.app.ui.screens

import com.hikari.app.ui.components.RevealAxis
import com.hikari.app.ui.components.scrollReveal

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.navigation.NavHostController
import coil.compose.AsyncImage
import com.hikari.app.HikariApp
import com.hikari.app.data.MediaItem
import com.hikari.app.data.MediaType
import com.hikari.app.data.ProviderConfig
import com.hikari.app.i18n.I18n
import com.hikari.app.i18n.tr
import com.hikari.app.manga.MangaOffline
import com.hikari.app.manga.MangaProgress
import com.hikari.app.manga.MangaProvider
import com.hikari.app.manga.MangaRecord
import com.hikari.app.manga.MangaStore
import com.hikari.app.manga.OfflineChapterSummary
import com.hikari.app.manga.OfflineMangaSummary
import com.hikari.app.providers.ContentProvider
import com.hikari.app.tv.TvUi
import com.hikari.app.tv.tvPress
import com.hikari.app.ui.ExtensionIcons
import com.hikari.app.ui.PosterLoader
import com.hikari.app.ui.components.EmptyState
import com.hikari.app.ui.components.GlassDialog
import com.hikari.app.ui.components.GlassSearchField
import com.hikari.app.ui.navigation.LocalTaskbarInset
import com.hikari.app.ui.navigation.Routes
import com.hikari.app.ui.premium.PremiumActionPill
import com.hikari.app.ui.premium.PremiumIconPill
import com.hikari.app.ui.premium.PremiumSectionHeader
import com.hikari.app.ui.premium.PremiumSegmentedBar
import com.hikari.app.ui.premium.isPremiumUi
import com.hikari.app.ui.premium.premiumPressScale
import com.hikari.app.ui.premium.rememberPremiumPalette
import com.hikari.app.ui.rememberVisibleItems
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

private fun genreMatches(itemGenres: List<String>, tag: String): Boolean {
    val want = tag.trim().lowercase()
    if (want.isEmpty()) return true
    if (itemGenres.isEmpty()) return true
    return itemGenres.any { g ->
        val ng = g.trim().lowercase()
        ng == want || ng.contains(want) || want.contains(ng)
    }
}

@Composable
fun MangaScreen(nav: NavHostController, initialQuery: String = "", initialGenre: String = "", initialEngine: String = "") {
    val context = LocalContext.current
    val app = context.applicationContext as HikariApp
    val all by app.providers.providers.collectAsState()
    var mangaTab by rememberSaveable { mutableStateOf("manga") }
    val wantNovel = mangaTab == "novel"
    val wantDownloads = mangaTab == "downloads"
    fun isNovelEngineId(id: String): Boolean =
        com.hikari.app.manga.MangaExtensionManager.isNovelId(id) ||
            com.hikari.app.lnreader.LnReaderProvider.isLnReaderId(id) ||
            com.hikari.app.kotatsu.fork.ForkRegistry.isForkNovelId(id) ||
            com.hikari.app.sora.SoraMangaProvider.isSoraNovelId(id)
    val allMangaEngines = remember(all) {
        all.filter { p ->
            val base = p is MangaProvider ||
                p is com.hikari.app.sora.SoraMangaProvider ||
                p is com.hikari.app.cs3.Cs3MangaProvider ||
                p is com.hikari.app.lnreader.LnReaderProvider ||
                p.config.type == com.hikari.app.data.ProviderType.ANYMEX_MANGA ||
                com.hikari.app.providers.seanime.SeanimeProvider.isMangaExtension(p.config) ||
                (p.config.type == com.hikari.app.data.ProviderType.UNIVERSAL &&
                    (com.hikari.app.providers.UniversalScraper.isImageMode(p.config) ||
                        com.hikari.app.providers.UniversalScraper.isUniversalManga(p.config) ||
                        com.hikari.app.providers.UniversalScraper.isUniversalNovel(p.config)))
            base && !(isNovelEngineId(p.config.id) || com.hikari.app.providers.UniversalScraper.isUniversalNovel(p.config))
        }
    }
    val engines = remember(all, wantNovel) {
        all.filter { p ->
            val base = p is MangaProvider ||
                p is com.hikari.app.sora.SoraMangaProvider ||
                p is com.hikari.app.cs3.Cs3MangaProvider ||
                p is com.hikari.app.lnreader.LnReaderProvider ||
                p.config.type == com.hikari.app.data.ProviderType.ANYMEX_MANGA ||
                com.hikari.app.providers.seanime.SeanimeProvider.isMangaExtension(p.config) ||
                (p.config.type == com.hikari.app.data.ProviderType.UNIVERSAL &&
                    (com.hikari.app.providers.UniversalScraper.isImageMode(p.config) ||
                        com.hikari.app.providers.UniversalScraper.isUniversalManga(p.config) ||
                        com.hikari.app.providers.UniversalScraper.isUniversalNovel(p.config)))
            base && (isNovelEngineId(p.config.id) || com.hikari.app.providers.UniversalScraper.isUniversalNovel(p.config)) == wantNovel
        }
    }
    val engineKey = remember(engines) { engines.joinToString(",") { it.config.id } }

    val rev = rememberMangaRevision()
    val dlRev by MangaOffline.rev().collectAsState()
    var offlineList by remember { mutableStateOf<List<OfflineMangaSummary>>(emptyList()) }
    var activeDlCount by remember { mutableIntStateOf(0) }
    LaunchedEffect(dlRev, rev) {
        val (list, active) = withContext(Dispatchers.IO) {
            MangaOffline.listDownloadedManga() to MangaOffline.activeDownloadCount()
        }
        offlineList = list
        activeDlCount = active
    }
    var dlQuery by rememberSaveable { mutableStateOf("") }
    var dlFilter by rememberSaveable { mutableStateOf("all") }
    var expandedOffline by remember { mutableStateOf<Set<String>>(emptySet()) }
    var confirmDeleteOffline by remember { mutableStateOf<OfflineMangaSummary?>(null) }

    val library = remember(rev) { MangaStore.library() }
    val progress = remember(rev, wantNovel) {
        MangaStore.progress().filter { isNovelEngineId(it.providerId) == wantNovel }
    }
    BackfillMangaProgressPosters(progress, library)
    // The engines the reader pinned to the top of Browse, and which row's pin
    // control is currently showing (see the long-press in [EngineRow]).
    val pinnedFlow = remember { app.store.pinnedMangaEnginesFlow() }
    val pinned by pinnedFlow.collectAsState(initial = emptySet())
    var pinReveal by remember { mutableStateOf<String?>(null) }

    var query by rememberSaveable(initialQuery) { mutableStateOf(initialQuery) }
    // A tracker manga shelf lands here with the title already typed: apply a
    // fresh query argument (a second tap re-uses this page with new args).
    LaunchedEffect(initialQuery) {
        if (initialQuery.isNotBlank() && initialQuery != query) query = initialQuery
    }
    // A genre-chip tap lands here with the tag armed (see Routes.mangaSearch):
    // the grid below then holds only tag-holders, never title matches.
    var genre by rememberSaveable(initialGenre) { mutableStateOf(initialGenre) }
    LaunchedEffect(initialGenre) {
        if (initialGenre.isNotBlank() && initialGenre != genre) genre = initialGenre
    }
    // Which engine's own lists to browse / search: "" means every installed one.
    // A chip's Search entry pre-picks the title's own engine here.
    var enginePick by rememberSaveable(initialEngine) { mutableStateOf(initialEngine) }
    LaunchedEffect(initialEngine) {
        if (initialEngine.isNotBlank()) {
            mangaTab = if (isNovelEngineId(initialEngine)) "novel" else "manga"
        }
    }
    LaunchedEffect(initialEngine) {
        if (initialEngine.isNotBlank() && initialEngine != enginePick) enginePick = initialEngine
    }
    var engineFilter by rememberSaveable { mutableStateOf("") }
    // Shown when "Clear all" is tapped on the reading history.
    var confirmClearReading by remember { mutableStateOf(false) }
    val searchVm: MangaSearchViewModel = viewModel()
    var results by searchVm::results
    var searching by searchVm::searching
    // Engines that have not answered the current query yet — the grid fills
    // per answer (see below) and this counts the stragglers for the footer.
    var enginesLeft by searchVm::enginesLeft

    val scope = rememberCoroutineScope()
    var verifyTick by remember { mutableStateOf(0) }
    // Pending "open this engine's site" question (see SiteOpenDialog): the
    // globe asks first, then opens the WebView or the device browser.
    var verifySiteAsk by remember { mutableStateOf<SiteAsk?>(null) }
    val verifyLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        searchVm.lastKey = null
        verifyTick++
    }
    // Opens one engine's site for its Cloudflare check. The chain ends at the
    // engine's own pages, so an extension that will not load still resolves.
    val openEngineVerify: (ContentProvider) -> Unit = { engine ->
        scope.launch {
            val site = withContext(Dispatchers.IO) {
                runCatching { webUrlChain(engine) }.getOrNull()
            }
            if (site.isNullOrBlank()) {
                android.widget.Toast.makeText(
                    context,
                    I18n.t("Couldn't determine this extension's site"),
                    android.widget.Toast.LENGTH_SHORT,
                ).show()
            } else {
                val host = runCatching { java.net.URI(site).host?.lowercase() }.getOrNull()
                verifySiteAsk = SiteAsk(site, host, engine.config.name, engine.config.id)
            }
        }
    }
    verifySiteAsk?.let { ask ->
        SiteOpenDialog(
            ask = ask,
            onWebView = { a ->
                verifyLauncher.launch(
                    Intent(context, com.hikari.app.web.WebViewActivity::class.java)
                        .apply {
                            putExtra("url", a.site)
                            putExtra("title", "Verify: " + (a.host ?: a.title))
                            putExtra("providerId", a.providerId)
                            putExtra("autoCloseWhenCloudflarePassed", true)
                            if (a.host != null) putExtra("verifyHost", a.host)
                        }
                )
            },
            // Through the same launcher, so coming back re-asks the engines
            // (see verifyLauncher above) exactly like the WebView path.
            onBrowser = { a ->
                verifyLauncher.launch(
                    Intent(Intent.ACTION_VIEW, Uri.parse(a.site)).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                )
            },
            onClose = { verifySiteAsk = null },
        )
    }
    val typed = query.trim()
    // Blank here means a plain keyword search, exactly as before.
    val genreTag = genre.trim()

    // The engines this question asks ("" = every installed manga engine).
    val searchTargets = remember(engines, enginePick) {
        engines.filter { enginePick.isBlank() || it.config.id == enginePick }
    }
    val searchKey = typed + "\n" + genreTag + "\n" + enginePick + "\n" + engineKey

    // Page 2+ of the same question, per engine, appended under the page-1
    // rows when the reader reaches the end (see the load-more footer below).
    // An engine that answers a page CLEAN-empty has no more pages and is
    // skipped; an engine whose page FAILS (timeout, exception, Cloudflare
    // wall) keeps its cursor and counts a strike — retired only after 3
    // consecutive failures — so one bad moment never ends the scroll.
    // Engines still on page 1 are skipped (their next page does not exist
    // yet), which also lets this run while page-1 stragglers are still
    // answering instead of waiting on the slowest engine.
    fun loadMore() {
        val tag = genreTag
        val targets = searchTargets.filter {
            searchVm.pagesDone[it.config.id] != true && searchVm.nextPage.containsKey(it.config.id)
        }
        if (targets.isEmpty() || searchVm.loadingMore) return
        searchVm.loadingMore = true
        scope.launch {
            try {
                coroutineScope {
                    targets.forEach { p ->
                        launch {
                            val id = p.config.id
                            try {
                                val page = searchVm.nextPage[id] ?: 2
                                val keyword = typed.ifBlank { tag }
                                val found = withTimeoutOrNull(25_000L) {
                                    runCatching {
                                        if (tag.isNotBlank()) {
                                            (p as? com.hikari.app.manga.MangaProvider)?.searchByGenre(tag, page)
                                                ?: p.search(keyword, page)
                                        } else p.search(typed, page)
                                    }.getOrNull()
                                }
                                if (found == null) {
                                    // Failed, not empty: keep the cursor for a
                                    // later pass, third consecutive strike ends.
                                    val fails = (searchVm.pageFails[id] ?: 0) + 1
                                    searchVm.pageFails[id] = fails
                                    if (fails >= 3) searchVm.pagesDone[id] = true
                                    return@launch
                                }
                                val kept = if (tag.isNotBlank()) found.filter { genreMatches(it.genres, tag) }
                                else found
                                if (kept.isEmpty()) {
                                    searchVm.pagesDone[id] = true
                                } else {
                                    results = (results + kept).distinctBy { it.uniqueId }
                                    searchVm.nextPage[id] = page + 1
                                    searchVm.pageFails[id] = 0
                                }
                            } catch (_: Exception) {
                                val fails = (searchVm.pageFails[id] ?: 0) + 1
                                searchVm.pageFails[id] = fails
                                if (fails >= 3) searchVm.pagesDone[id] = true
                            }
                        }
                    }
                }
            } finally {
                searchVm.loadingMore = false
            }
        }
    }

    LaunchedEffect(typed, genreTag, enginePick, engineKey, verifyTick) {
        val tag = genreTag
        if (typed.isBlank() && tag.isBlank()) {
            results = emptyList()
            searching = false
            return@LaunchedEffect
        }
        // Back from a detail page with the same question: the rows survived
        // in the view-model — keep them instead of asking every engine again.
        if (searchKey == searchVm.lastKey && results.isNotEmpty()) return@LaunchedEffect
        delay(450)
        val targets = searchTargets
        if (targets.isEmpty()) {
            results = emptyList()
            searching = false
            return@LaunchedEffect
        }
        searchVm.lastKey = searchKey
        searching = true
        results = emptyList()
        searchVm.nextPage.clear()
        searchVm.pagesDone.clear()
        searchVm.pageFails.clear()
        // Every engine at once — each one is a separate site and they answer in
        // parallel; the app's own gate keeps a big install from flooding the
        // network (see ProviderGate). One engine throwing must not empty the
        // whole result list, so each call is caught on its own. Each call is
        // also bounded: one hung site used to hold the whole await forever, so
        // a genre tap sat on "Asking your engines…" and never showed anything.
        //
        // Results stream in per engine: each answer is appended the moment it
        // lands instead of waiting for every engine (the "All shows nothing
        // while one engine hangs" report) — the grid keeps filling as the
        // user scrolls, and the spinner only owns the screen while NOTHING
        // has arrived yet.
        enginesLeft = targets.size
        coroutineScope {
            targets.forEach { p ->
                launch {
                    try {
                        val keyword = typed.ifBlank { tag }
                        val found = withTimeoutOrNull(25_000L) {
                            runCatching {
                                if (tag.isNotBlank()) {
                                    (p as? com.hikari.app.manga.MangaProvider)?.searchByGenre(tag, 1)
                                        ?: p.search(keyword, 1)
                                } else p.search(typed, 1)
                            }.getOrNull()
                        }
                        if (found == null) {
                            val id = p.config.id
                            val fails = (searchVm.pageFails[id] ?: 0) + 1
                            searchVm.pageFails[id] = fails
                            if (fails >= 3) searchVm.pagesDone[id] = true
                            else searchVm.nextPage[id] = 1
                            return@launch
                        }
                        val kept = if (tag.isNotBlank()) found.filter { genreMatches(it.genres, tag) }
                        else found
                        if (kept.isNotEmpty()) {
                            results = (results + kept).distinctBy { it.uniqueId }
                            searchVm.nextPage[p.config.id] = 2
                            searchVm.pageFails[p.config.id] = 0
                        } else {
                            searchVm.pagesDone[p.config.id] = true
                        }
                    } finally {
                        // A restarted query cancels these children: their
                        // finally must not eat the new run's own count.
                        if (isActive) {
                            enginesLeft--
                            if (enginesLeft <= 0) searching = false
                        }
                    }
                }
            }
        }
        searching = false
    }

    val visibleResults = rememberVisibleItems(results)
    var expandedPacks by remember { mutableStateOf(setOf<String>()) }
    var tabResetTick by remember { mutableIntStateOf(0) }
    val listedEngines = remember(engines, engineFilter) {
        if (engineFilter.isBlank()) engines
        else engines.filter { it.config.name.contains(engineFilter, ignoreCase = true) }
    }
    val shownEngines = remember(listedEngines, pinned) {
        if (pinned.isEmpty()) listedEngines
        else listedEngines.sortedByDescending { it.config.id in pinned }
    }
    val packs = remember(shownEngines) {
        val order = LinkedHashMap<String, MutableList<ContentProvider>>()
        for (p in shownEngines) {
            order.getOrPut(p.config.url.ifBlank { p.config.id }) { ArrayList() } += p
        }
        order.values.toList()
    }

    val mangaQueryActive = typed.isNotBlank() || genreTag.isNotBlank()
    val mangaGridKeys = buildList {
        add("manga-header")
        if (mangaQueryActive) {
            add("manga-engines")
            if (searching && results.isEmpty()) add("manga-searching")
            else if (results.isEmpty()) add("manga-no-results")
            else {
                visibleResults.forEach { add("res-" + it.uniqueId) }
                if (searching) add("manga-searching-more")
                if (searchTargets.any { searchVm.pagesDone[it.config.id] != true }) add("manga-load-more")
            }
        }
        if (progress.isNotEmpty()) add("manga-continue")
        add("manga-browse-head")
        if (shownEngines.isEmpty()) {
            add("manga-browse-empty")
        } else {
            packs.forEach { g ->
                if (g.size <= 1) {
                    add("eng-" + g[0].config.id)
                } else {
                    val key = g[0].config.url.ifBlank { g[0].config.id }
                    add("pack-$key")
                    if (key in expandedPacks) {
                        g.forEach { add("eng-${it.config.id}") }
                    }
                }
            }
        }
    }

    val studioMangaCfg = com.hikari.app.customization.HikariCustomStore.config.collectAsState().value
    val mangaTpl = if (studioMangaCfg.studioHubEnabled) studioMangaCfg.mangaUiTemplate
        else com.hikari.app.customization.MangaUiTemplate.CLASSIC
    val mangaGridState = com.hikari.app.ui.components.keptGridState(
        "manga:$mangaTab|$typed|$genreTag|$enginePick",
        itemKeys = mangaGridKeys,
    )
    // Switching between Manga and Novel resets cleanly to the top so toggling
    // tabs never inherits a deep downward scroll offset.
    LaunchedEffect(tabResetTick) {
        if (tabResetTick > 0) mangaGridState.scrollToItem(0)
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = TvUi.gridMinFor(104)),
        state = mangaGridState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 16.dp,
            bottom = LocalTaskbarInset.current + 36.dp,
        ),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(key = "manga-header", span = { GridItemSpan(maxLineSpan) }) {
            Column {
                if (com.hikari.app.tv.TvMode.current()) {
                    com.hikari.app.tv.TvObsidianBannerHeader(
                        eyebrow = "Hikari TV · Reader",
                        title = when {
                            wantDownloads -> tr("Downloads")
                            wantNovel -> tr("Novel")
                            else -> tr("Manga")
                        },
                        subtitle = tr("Browse extensions, chapters, and reading lists"),
                        modifier = Modifier.padding(bottom = 10.dp),
                    )
                }
                val isExprHead = com.hikari.app.ui.theme.isExpressiveUi() && !com.hikari.app.tv.TvMode.current()
                val premHead = (isPremiumUi() || isExprHead) && !com.hikari.app.tv.TvMode.current()
                if (premHead) {
                    val palHead = rememberPremiumPalette()
                    val csHead = MaterialTheme.colorScheme
                    val headShape = if (isExprHead) com.hikari.app.ui.theme.ExpressiveScallopShape else RoundedCornerShape(14.dp)
                    Row(
                        Modifier.fillMaxWidth().padding(bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            Modifier
                                .size(if (isExprHead) 44.dp else 42.dp)
                                .clip(headShape)
                                .then(
                                    if (isExprHead) Modifier.background(csHead.primaryContainer)
                                    else Modifier
                                        .background(palHead.pillBg)
                                        .border(1.dp, palHead.accentRim, headShape),
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Filled.AutoStories,
                                contentDescription = null,
                                tint = if (isExprHead) csHead.onPrimaryContainer else palHead.roleFor(if (wantNovel) "Novel" else "Manga"),
                                modifier = Modifier.size(21.dp),
                            )
                        }
                        Column(Modifier.weight(1f)) {
                            // Real page title first (the hint alone was being
                            // truncated into a random line). The hint wraps to
                            // two lines underneath.
                            Text(
                                when {
                                    wantDownloads -> tr("Downloads")
                                    wantNovel -> tr("Novel")
                                    else -> tr("Manga")
                                },
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                            )
                            Text(
                                when {
                                    wantDownloads -> if (offlineList.isEmpty())
                                        tr("Download chapters from any manga or novel to read offline anytime.")
                                    else tr("Read saved chapters offline with zero internet required.")
                                    engines.isEmpty() -> tr("No manga engines installed yet.")
                                    progress.isEmpty() && library.isEmpty() ->
                                        tr("Follow a title to keep it here, and pick up where you left off.")
                                    else -> tr("Continue reading, your library, and your engines' own lists.")
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                } else {
                    Text(
                        when {
                            wantDownloads -> tr("Downloads")
                            wantNovel -> tr("Novel")
                            else -> tr("Manga")
                        },
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        when {
                            wantDownloads -> tr("Read saved chapters offline with zero internet required.")
                            engines.isEmpty() -> tr("No manga engines installed yet.")
                            progress.isEmpty() && library.isEmpty() ->
                                tr("Follow a title to keep it here, and pick up where you left off.")
                            else -> tr("Continue reading, your library, and your engines' own lists.")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
                Spacer(Modifier.height(10.dp))
                val dlLabel = tr("Downloads") + when {
                    activeDlCount > 0 -> " (${offlineList.size} • $activeDlCount↓)"
                    offlineList.isNotEmpty() -> " (${offlineList.size})"
                    else -> ""
                }
                val selectedTabIdx = when (mangaTab) {
                    "novel" -> 1
                    "downloads" -> 2
                    else -> 0
                }
                if (com.hikari.app.ui.theme.isExpressiveUi() && !com.hikari.app.tv.TvMode.current()) {
                    com.hikari.app.ui.theme.ExpressivePillSegmented(
                        options = listOf(
                            tr("Manga") + " (" + allMangaEngines.size + ")",
                            tr("Novel"),
                            dlLabel,
                        ),
                        selectedIndex = selectedTabIdx,
                        onSelect = { idx ->
                            val targetTab = when (idx) {
                                1 -> "novel"
                                2 -> "downloads"
                                else -> "manga"
                            }
                            if (targetTab != mangaTab) {
                                mangaTab = targetTab
                                tabResetTick++
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else if (isPremiumUi() && !com.hikari.app.tv.TvMode.current()) {
                    PremiumSegmentedBar(
                        labels = listOf(
                            tr("Manga") + " (" + allMangaEngines.size + ")",
                            tr("Novel"),
                            dlLabel,
                        ),
                        selectedIndex = selectedTabIdx,
                        onSelect = { idx ->
                            val targetTab = when (idx) {
                                1 -> "novel"
                                2 -> "downloads"
                                else -> "manga"
                            }
                            if (targetTab != mangaTab) {
                                mangaTab = targetTab
                                tabResetTick++
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        EngineChip(
                            tr("Manga") + " (" + allMangaEngines.size + ")",
                            selectedTabIdx == 0,
                        ) {
                            if (mangaTab != "manga") { mangaTab = "manga"; tabResetTick++ }
                        }
                        EngineChip(tr("Novel"), selectedTabIdx == 1) {
                            if (mangaTab != "novel") { mangaTab = "novel"; tabResetTick++ }
                        }
                        EngineChip(dlLabel, selectedTabIdx == 2) {
                            if (mangaTab != "downloads") { mangaTab = "downloads"; tabResetTick++ }
                        }
                    }
                }
                if (!wantDownloads) {
                    Spacer(Modifier.height(12.dp))
                    GlassSearchField(
                    value = query,
                    onValueChange = { query = it },
                    // Titles across engines — separate from the engine-name
                    // filter below, so the two fields cannot read as duplicates.
                    placeholder = if (wantNovel) tr("Search novel titles across engines")
                    else tr("Search manga titles across engines"),
                    trailing = {
                        // A walled engine answers searches with nothing — the
                        // same Cloudflare check the catalog header's globe
                        // passes, here for global and tag search. One engine
                        // picked means that engine; All means a picker.
                        var verifyMenu by remember { mutableStateOf(false) }
                        IconButton(onClick = {
                            val picked = searchTargets.firstOrNull { it.config.id == enginePick }
                            if (picked != null) openEngineVerify(picked)
                            else verifyMenu = true
                        }) {
                            Icon(
                                Icons.Filled.Public,
                                contentDescription = tr("Verify an engine's site"),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        DropdownMenu(
                            expanded = verifyMenu,
                            onDismissRequest = { verifyMenu = false },
                        ) {
                            searchTargets.forEach { engine ->
                                DropdownMenuItem(
                                    text = { Text(engine.config.name) },
                                    onClick = {
                                        verifyMenu = false
                                        openEngineVerify(engine)
                                    },
                                )
                            }
                        }
                    },
                )
                    // The armed tag (see above): clearing it drops back to the
                    // plain keyword search.
                    if (genreTag.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                                ) {
                                    Text(
                                        tr("Tag") + ": " + genreTag,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    IconButton(onClick = { genre = "" }, modifier = Modifier.size(24.dp)) {
                                        Icon(Icons.Filled.Close, contentDescription = tr("Clear tag"))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (wantDownloads) {
            item(key = "manga-dl-controls", span = { GridItemSpan(maxLineSpan) }) {
                DownloadsOverviewHeader(
                    offlineList = offlineList,
                    activeDlCount = activeDlCount,
                    dlQuery = dlQuery,
                    onDlQueryChange = { dlQuery = it },
                    dlFilter = dlFilter,
                    onDlFilterChange = { dlFilter = it },
                )
            }
            val qLow = dlQuery.trim().lowercase()
            val shownOffline = offlineList.filter { s ->
                (dlFilter == "all" || (dlFilter == "novel") == s.isNovel) &&
                    (qLow.isEmpty() || s.title.lowercase().contains(qLow) ||
                        s.providerName.lowercase().contains(qLow))
            }
            if (shownOffline.isEmpty()) {
                item(key = "manga-dl-empty", span = { GridItemSpan(maxLineSpan) }) {
                    EmptyState(
                        title = if (offlineList.isEmpty()) tr("No downloaded manga or novels yet")
                        else tr("No matching downloads"),
                        subtitle = if (offlineList.isEmpty())
                            tr("Open any manga or novel and tap Download chapter or Download all to read offline anytime.")
                        else tr("Try clearing the search or switching the type filter."),
                        actionLabel = if (offlineList.isEmpty()) tr("Browse titles") else tr("Reset filters"),
                        action = {
                            if (offlineList.isEmpty()) {
                                mangaTab = "manga"
                                tabResetTick++
                            } else {
                                dlQuery = ""
                                dlFilter = "all"
                            }
                        },
                    )
                }
            } else {
                items(shownOffline, key = { "dl-" + it.dirName }, span = { GridItemSpan(maxLineSpan) }) { entry ->
                    val expanded = entry.dirName in expandedOffline
                    OfflineSeriesCard(
                        entry = entry,
                        expanded = expanded,
                        onToggleExpand = {
                            expandedOffline = if (expanded) expandedOffline - entry.dirName
                            else expandedOffline + entry.dirName
                        },
                        onRead = { ch ->
                            Routes.safeNavigate(
                                nav,
                                Routes.readingRoute(
                                    entry.providerId,
                                    entry.mangaUrl,
                                    ch.chapterUrl,
                                    entry.title,
                                    entry.posterUrl,
                                ),
                            )
                        },
                        onOpenDetail = {
                            if (entry.providerId.isNotBlank() &&
                                entry.providerId != MangaOffline.OFFLINE_PROVIDER_ID &&
                                entry.mangaUrl.isNotBlank()
                            ) {
                                Routes.safeNavigate(
                                    nav,
                                    Routes.mangaDetail(
                                        entry.providerId,
                                        entry.mangaUrl,
                                        entry.title,
                                        entry.posterUrl,
                                    ),
                                )
                            }
                        },
                        onDeleteChapter = { ch ->
                            if (entry.mangaKey.isNotBlank()) {
                                MangaOffline.deleteChapter(entry.mangaKey, ch.chapterUrl)
                            }
                        },
                        onDeleteSeries = { confirmDeleteOffline = entry },
                    )
                }
            }
            return@LazyVerticalGrid
        }

        if (engines.isEmpty()) {
            item(key = "manga-no-engines", span = { GridItemSpan(maxLineSpan) }) {
                EmptyState(
                    title = tr("No manga engines yet"),
                    subtitle = tr(
                        "Add a manga repo in Extensions (the Keiyoushi index works out of " +
                            "the box) and its extensions install like any other — then " +
                            "their titles show up here."
                    ),
                    actionLabel = tr("Open Extensions"),
                    action = { Routes.navigateTab(nav, Routes.EXTENSIONS) },
                )
            }
            return@LazyVerticalGrid
        }

        if (typed.isNotBlank() || genreTag.isNotBlank()) {
            item(key = "manga-engines", span = { GridItemSpan(maxLineSpan) }) {
                EngineChips(
                    engines = engines.map { it.config.id to it.config.name },
                    picked = enginePick,
                    onPick = { enginePick = it },
                )
            }
            if (searching && results.isEmpty()) {
                item(key = "manga-searching", span = { GridItemSpan(maxLineSpan) }) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(Modifier.size(28.dp))
                            Spacer(Modifier.height(10.dp))
                            Text(
                                tr("Asking your engines…"),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else if (results.isEmpty()) {
                item(key = "manga-no-results", span = { GridItemSpan(maxLineSpan) }) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            tr("Nothing found — the site may be blocking or down."),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                items(visibleResults, key = { "res-" + it.uniqueId }) { item ->
                    MangaPosterCard(
                        posterUrl = item.posterUrl,
                        title = item.title,
                        subtitle = engineName(engines, item.providerId),
                        providerId = item.providerId,
                        onClick = {
                            Routes.safeNavigate(
                                nav,
                                if (engines.firstOrNull { it.config.id == item.providerId }?.config?.type ==
                                    com.hikari.app.data.ProviderType.UNIVERSAL
                                ) {
                                    Routes.detail(
                                        item.providerId, item.type, item.id,
                                        item.title, item.posterUrl, item.rawType,
                                    )
                                } else {
                                    Routes.mangaDetail(item.providerId, item.id, item.title, item.posterUrl)
                                },
                            )
                        },
                    )
                }
                if (searching) {
                    item(key = "manga-searching-more", span = { GridItemSpan(maxLineSpan) }) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                if (enginesLeft > 0) I18n.t("%s engines still answering…")
                                    .replace("%s", enginesLeft.toString())
                                else tr("Asking other engines…"),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                val queryActive = typed.isNotBlank() || genreTag.isNotBlank()
                val moreLeft = searchTargets.any { searchVm.pagesDone[it.config.id] != true }
                if (queryActive && moreLeft) {
                    item(key = "manga-load-more", span = { GridItemSpan(maxLineSpan) }) {
                        LaunchedEffect(visibleResults.size) {
                            if (!searchVm.loadingMore) loadMore()
                        }
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (searchVm.loadingMore) {
                                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                                Spacer(Modifier.width(8.dp))
                            }
                            TextButton(onClick = { loadMore() }) {
                                Text(
                                    if (searchVm.loadingMore) tr("Loading more…") else tr("Load more"),
                                    style = MaterialTheme.typography.labelSmall,
                                )
                            }
                        }
                    }
                }
            }
            return@LazyVerticalGrid
        }

        if (progress.isNotEmpty()) {
            item(key = "manga-continue", span = { GridItemSpan(maxLineSpan) }) {
                MangaSection(
                    title = tr("Continue reading"),
                    count = progress.size,
                    action = tr("Clear all") to { confirmClearReading = true },
                ) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(progress, key = { "prog-" + it.mangaKey }) { p ->
                            ContinueCard(
                                progress = p,
                                // The cover resumes reading; the title opens the
                                // detail page (see ContinueCard).
                                onCoverClick = {
                                    Routes.safeNavigate(
                                        nav,
                                        Routes.readingRoute(
                                            p.providerId, p.mangaUrl, p.chapterUrl, p.title, p.posterUrl,
                                        )
                                    )
                                },
                                onTitleClick = {
                                    Routes.safeNavigate(
                                        nav,
                                        Routes.mangaDetail(p.providerId, p.mangaUrl, p.title, p.posterUrl),
                                    )
                                },
                                onDelete = { MangaStore.clearProgress(p.mangaKey) },
                            )
                        }
                    }
                }
            }
        }

        // NOTE: no "In your library" row here on purpose. Followed manga
        // already live under My Stuff → Library → Manga; duplicating them
        // above the engines only pushed Browse (and its engine search) down.

        item(key = "manga-browse-head", span = { GridItemSpan(maxLineSpan) }) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(Modifier.weight(1f)) {
                        if ((isPremiumUi() || com.hikari.app.ui.theme.isExpressiveUi()) && !com.hikari.app.tv.TvMode.current()) {
                            PremiumSectionHeader(
                                title = tr("Browse"),
                                count = engines.size,
                            )
                        } else {
                            MangaSection(title = tr("Browse"), count = engines.size) {}
                        }
                    }
                    // Quick-access Offline Downloads pill right beside Browse N
                    val isExprQuick = com.hikari.app.ui.theme.isExpressiveUi()
                    val palQuick = if (isPremiumUi() && !isExprQuick) rememberPremiumPalette() else null
                    Surface(
                        onClick = {
                            mangaTab = "downloads"
                            tabResetTick++
                        },
                        shape = RoundedCornerShape(50),
                        color = if (isExprQuick) MaterialTheme.colorScheme.primaryContainer
                        else palQuick?.pillBg ?: MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                        border = if (isExprQuick) null else androidx.compose.foundation.BorderStroke(
                            1.dp,
                            palQuick?.accentRim ?: MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                        ),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                if (offlineList.isNotEmpty()) Icons.Filled.DownloadDone else Icons.Filled.Download,
                                contentDescription = tr("Downloads"),
                                tint = palQuick?.accentStart ?: MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = if (offlineList.isNotEmpty())
                                    tr("Downloads") + " (${offlineList.size})"
                                else tr("Downloads"),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = palQuick?.accentStart ?: MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
                GlassSearchField(
                    value = engineFilter,
                    onValueChange = { engineFilter = it },
                    placeholder = tr("Filter %s installed engines…")
                        .replace("%s", engines.size.toString()),
                    height = 44.dp,
                )
            }
        }
        if (shownEngines.isEmpty()) {
            item(key = "manga-browse-empty", span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    tr("No installed engine matches that name."),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 8.dp),
                )
            }
        } else {
            val flatEngines = shownEngines
            if (mangaTpl == com.hikari.app.customization.MangaUiTemplate.SHELF_DECK && flatEngines.isNotEmpty()) {
                item(key = "manga-tpl-featured-deck", span = { GridItemSpan(maxLineSpan) }) {
                    val accent = MaterialTheme.colorScheme.primary
                    Column(Modifier.fillMaxWidth().padding(bottom = 6.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(tr("FEATURED ENGINES"), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold, color = accent, letterSpacing = 1.sp)
                        androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(flatEngines.take(10), key = { "deck-${it.config.id}" }) { eng ->
                                val ct = when {
                                    com.hikari.app.providers.UniversalScraper.isUniversalNovel(eng.config) -> "novel"
                                    com.hikari.app.providers.UniversalScraper.isUniversalManga(eng.config) -> "manga"
                                    eng.config.type == com.hikari.app.data.ProviderType.UNIVERSAL -> ""
                                    else -> "manga"
                                }
                                val popularLabel = tr("Popular")
                                Column(
                                    Modifier.width(102.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(Brush.verticalGradient(listOf(accent.copy(alpha = 0.16f), MaterialTheme.colorScheme.surfaceContainerHigh)))
                                        .border(1.dp, accent.copy(alpha = 0.25f), RoundedCornerShape(18.dp))
                                        .clickable { openCatalog(nav, eng.config.id, eng.config.name, "popular", popularLabel, ct) }
                                        .padding(10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Box(Modifier.fillMaxWidth()) {
                                        Box(Modifier.align(Alignment.Center)) { MangaIcon(eng.config, size = 46.dp) }
                                        EngineWebButton(eng, size = 24.dp, iconSize = 13.dp, modifier = Modifier.align(Alignment.TopEnd))
                                    }
                                    Text(eng.config.name, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Box(Modifier.clip(RoundedCornerShape(50)).background(accent.copy(alpha = 0.18f)).padding(horizontal = 8.dp, vertical = 2.dp)) {
                                        Text(tr("Open"), fontSize = 9.sp, fontWeight = FontWeight.Bold, color = accent)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (mangaTpl == com.hikari.app.customization.MangaUiTemplate.COVER_GRID) {
                items(flatEngines.chunked(2), key = { "grid2-" + it.first().config.id }, span = { GridItemSpan(maxLineSpan) }) { pair ->
                    // Equal-height cover wall: every card in a row shares the tallest
                    // intrinsic height, always reserves a slot for the language tag,
                    // and pins the action buttons to the bottom so tiles never jump.
                    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        pair.forEach { p ->
                            val ct = when {
                                com.hikari.app.providers.UniversalScraper.isUniversalNovel(p.config) -> "novel"
                                com.hikari.app.providers.UniversalScraper.isUniversalManga(p.config) -> "manga"
                                p.config.type == com.hikari.app.data.ProviderType.UNIVERSAL -> ""
                                else -> "manga"
                            }
                            val accent = MaterialTheme.colorScheme.primary
                            val popLbl = tr("Popular")
                            val latLbl = tr("Latest")
                            Column(
                                Modifier.weight(1f).fillMaxHeight()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f))
                                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.16f), RoundedCornerShape(18.dp))
                                    .clickable { openCatalog(nav, p.config.id, p.config.name, "popular", popLbl, ct) }
                                    .padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(Modifier.fillMaxWidth()) {
                                    Box(Modifier.align(Alignment.Center)) { MangaIcon(p.config, size = 50.dp) }
                                    EngineWebButton(p, size = 28.dp, iconSize = 15.dp, modifier = Modifier.align(Alignment.TopEnd))
                                }
                                Text(p.config.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Box(Modifier.height(20.dp), contentAlignment = Alignment.Center) {
                                    com.hikari.app.ui.components.LangTag(com.hikari.app.ui.SourceLangs.codeOf(p))
                                }
                                Spacer(Modifier.weight(1f))
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Box(
                                        Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).background(accent.copy(alpha = 0.2f))
                                            .clickable { openCatalog(nav, p.config.id, p.config.name, "popular", popLbl, ct) }
                                            .padding(vertical = 6.dp),
                                        contentAlignment = Alignment.Center,
                                    ) { Text(popLbl, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = accent, maxLines = 1) }
                                    Box(
                                        Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.surfaceVariant)
                                            .clickable { openCatalog(nav, p.config.id, p.config.name, "latest", latLbl, ct) }
                                            .padding(vertical = 6.dp),
                                        contentAlignment = Alignment.Center,
                                    ) { Text(latLbl, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, maxLines = 1) }
                                }
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            } else {
            var engRowIdx = 0
            packs.forEach { g ->
                if (g.size <= 1) {
                    val p = g[0]
                    val thisIdx = engRowIdx++
                    item(key = "eng-" + p.config.id, span = { GridItemSpan(maxLineSpan) }) {
                        EngineRow(
                            engine = p,
                            nav = nav,
                            pinned = p.config.id in pinned,
                            revealPin = pinReveal == p.config.id,
                            onRevealPin = { pinReveal = if (pinReveal == p.config.id) null else p.config.id },
                            onTogglePin = {
                                val next = pinned.toMutableSet().apply {
                                    if (!add(p.config.id)) remove(p.config.id)
                                }
                                pinReveal = null
                                scope.launch {
                                    runCatching { app.store.setPinnedMangaEngines(next) }
                                }
                            },
                            template = mangaTpl,
                            index = thisIdx,
                        )
                    }
                } else {
                    val key = g[0].config.url.ifBlank { g[0].config.id }
                    val open = key in expandedPacks
                    item(key = "pack-$key", span = { GridItemSpan(maxLineSpan) }) {
                        EnginePackRow(
                            name = packDisplayName(g.map { it.config.name }),
                            count = g.size,
                            open = open,
                            onToggle = {
                                expandedPacks = if (open) expandedPacks - key else expandedPacks + key
                            },
                            engine = g[0],
                        )
                    }
                    if (open) {
                        items(g, key = { "eng-${it.config.id}" }, span = { GridItemSpan(maxLineSpan) }) { p ->
                            EngineRow(
                                engine = p,
                                nav = nav,
                                pinned = p.config.id in pinned,
                                revealPin = pinReveal == p.config.id,
                                onRevealPin = { pinReveal = if (pinReveal == p.config.id) null else p.config.id },
                                onTogglePin = {
                                    val next = pinned.toMutableSet().apply {
                                        if (!add(p.config.id)) remove(p.config.id)
                                    }
                                    pinReveal = null
                                    scope.launch {
                                        runCatching { app.store.setPinnedMangaEngines(next) }
                                    }
                                },
                                template = mangaTpl,
                            )
                        }
                    }
                }
            }
            }
        }
    }

    confirmDeleteOffline?.let { target ->
        val msg = tr("Remove all %s downloaded chapters of \"%t\" from device storage?")
            .replace("%s", target.chapterCount.toString())
            .replace("%t", target.title)
        if (isPremiumUi() || com.hikari.app.ui.theme.isExpressiveUi()) {
            GlassDialog(
                onDismiss = { confirmDeleteOffline = null },
                title = tr("Delete downloaded manga?"),
            ) {
                Text(msg, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(16.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)) {
                    PremiumActionPill(label = tr("Cancel"), primary = false, onClick = { confirmDeleteOffline = null })
                    PremiumActionPill(label = tr("Delete"), primary = true, onClick = {
                        confirmDeleteOffline = null
                        MangaOffline.deleteByDirName(target.dirName, target.mangaKey)
                    })
                }
            }
        } else {
            AlertDialog(
                onDismissRequest = { confirmDeleteOffline = null },
                title = { Text(tr("Delete downloaded manga?")) },
                text = { Text(msg) },
                confirmButton = {
                    TextButton(onClick = {
                        confirmDeleteOffline = null
                        MangaOffline.deleteByDirName(target.dirName, target.mangaKey)
                    }) { Text(tr("Delete"), color = MaterialTheme.colorScheme.error) }
                },
                dismissButton = {
                    TextButton(onClick = { confirmDeleteOffline = null }) { Text(tr("Cancel")) }
                },
            )
        }
    }

    if (confirmClearReading) {
        val clearMsg = I18n.t(
            "The reading position of %s title is forgotten. The titles you " +
                "follow and their chapter lists are kept."
        ).replace("%s", progress.size.toString())
        if (isPremiumUi() || com.hikari.app.ui.theme.isExpressiveUi()) {
            GlassDialog(
                onDismiss = { confirmClearReading = false },
                title = tr("Clear reading history?"),
            ) {
                Text(clearMsg, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(16.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)) {
                    PremiumActionPill(label = tr("Cancel"), primary = false, onClick = { confirmClearReading = false })
                    PremiumActionPill(label = tr("Clear"), primary = true, onClick = {
                        confirmClearReading = false
                        progress.forEach { MangaStore.clearProgress(it.mangaKey) }
                    })
                }
            }
        } else {
            AlertDialog(
                onDismissRequest = { confirmClearReading = false },
                title = { Text(tr("Clear reading history?")) },
                text = { Text(clearMsg) },
                confirmButton = {
                    TextButton(onClick = {
                        confirmClearReading = false
                        progress.forEach { MangaStore.clearProgress(it.mangaKey) }
                    }) { Text(tr("Clear"), color = MaterialTheme.colorScheme.error) }
                },
                dismissButton = {
                    TextButton(onClick = { confirmClearReading = false }) { Text(tr("Cancel")) }
                },
            )
        }
    }
}

@Composable
private fun EngineRow(
    engine: ContentProvider,
    nav: NavHostController,
    pinned: Boolean,
    revealPin: Boolean,
    onRevealPin: () -> Unit,
    onTogglePin: () -> Unit,
    template: com.hikari.app.customization.MangaUiTemplate = com.hikari.app.customization.MangaUiTemplate.CLASSIC,
    index: Int = 0,
) {
    val providerId = engine.config.id
    val name = engine.config.name
    val catalogRawType = when {
        com.hikari.app.providers.UniversalScraper.isUniversalNovel(engine.config) -> "novel"
        com.hikari.app.providers.UniversalScraper.isUniversalManga(engine.config) -> "manga"
        engine.config.type == com.hikari.app.data.ProviderType.UNIVERSAL -> ""
        else -> "manga"
    }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val popularLabel = tr("Popular")
    val latestLabel = tr("Latest")
    if (template == com.hikari.app.customization.MangaUiTemplate.EDITORIAL_MAG) {
        val accent = MaterialTheme.colorScheme.primary
        Column(Modifier.fillMaxWidth()) {
            Row(
                Modifier.fillMaxWidth()
                    .clickable { openCatalog(nav, providerId, name, "popular", popularLabel, catalogRawType) }
                    .padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("%02d".format(index + 1), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black, color = accent.copy(alpha = 0.85f))
                MangaIcon(engine.config, size = 34.dp)
                Column(Modifier.weight(1f)) {
                    Text(name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        "${com.hikari.app.ui.SourceLangs.codeOf(engine).uppercase()}  ·  $popularLabel  ·  $latestLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
                Text(
                    latestLabel.uppercase(),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                    modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable {
                        openCatalog(nav, providerId, name, "latest", latestLabel, catalogRawType)
                    }.padding(horizontal = 6.dp, vertical = 4.dp),
                )
                EngineWebButton(engine, size = 30.dp, iconSize = 16.dp)
            }
            androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
        }
        return
    }
    if (template == com.hikari.app.customization.MangaUiTemplate.COMPACT_INDEX) {
        val accent = MaterialTheme.colorScheme.primary
        Row(
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(if (pinned) accent.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.6f))
                .clickable { openCatalog(nav, providerId, name, "popular", popularLabel, catalogRawType) }
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MangaIcon(engine.config, size = 28.dp)
            Text(name, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            com.hikari.app.ui.components.LangTag(com.hikari.app.ui.SourceLangs.codeOf(engine))
            Box(
                Modifier.clip(RoundedCornerShape(6.dp)).background(accent.copy(alpha = 0.18f))
                    .clickable { openCatalog(nav, providerId, name, "popular", popularLabel, catalogRawType) }
                    .padding(horizontal = 7.dp, vertical = 3.dp),
            ) { Text("P", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = accent) }
            Box(
                Modifier.clip(RoundedCornerShape(6.dp)).background(MaterialTheme.colorScheme.surfaceVariant)
                    .clickable { openCatalog(nav, providerId, name, "latest", latestLabel, catalogRawType) }
                    .padding(horizontal = 7.dp, vertical = 3.dp),
            ) { Text("L", fontSize = 10.sp, fontWeight = FontWeight.Bold) }
            EngineWebButton(engine, size = 26.dp, iconSize = 14.dp)
        }
        return
    }
    if (template == com.hikari.app.customization.MangaUiTemplate.GLASS_CARDS) {
        val accent = MaterialTheme.colorScheme.primary
        val isExpr = com.hikari.app.ui.theme.isExpressiveUi()
        val gShape = RoundedCornerShape(if (isExpr) 24.dp else 22.dp)
        Row(
            Modifier.fillMaxWidth()
                .clip(gShape)
                .background(
                    if (isExpr) Brush.horizontalGradient(listOf(MaterialTheme.colorScheme.surfaceContainerLow, MaterialTheme.colorScheme.surfaceContainerLow))
                    else Brush.horizontalGradient(listOf(accent.copy(alpha = 0.14f), MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f)))
                )
                .then(
                    if (isExpr) Modifier
                    else Modifier.border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.24f), accent.copy(alpha = 0.2f))), gShape)
                )
                .clickable { openCatalog(nav, providerId, name, "popular", popularLabel, catalogRawType) }
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                Modifier.size(46.dp)
                    .clip(if (isExpr) com.hikari.app.ui.theme.ExpressiveScallopShape else RoundedCornerShape(15.dp))
                    .background(if (isExpr) MaterialTheme.colorScheme.primaryContainer else Color.White.copy(alpha = 0.08f))
                    .then(if (isExpr) Modifier else Modifier.border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(15.dp))),
                contentAlignment = Alignment.Center,
            ) {
                MangaIcon(engine.config, size = 34.dp)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                    com.hikari.app.ui.components.LangTag(com.hikari.app.ui.SourceLangs.codeOf(engine), modifier = Modifier.padding(start = 6.dp))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    EngineAction(popularLabel, primaryAccent = true) { openCatalog(nav, providerId, name, "popular", popularLabel, catalogRawType) }
                    EngineAction(latestLabel, primaryAccent = false) { openCatalog(nav, providerId, name, "latest", latestLabel, catalogRawType) }
                }
            }
            EngineWebButton(engine, size = 36.dp, iconSize = 18.dp)
        }
        return
    }
    // Read here (a composable position) — `tr` cannot be called from inside a
    // click lambda, and this label is needed by one.
    val isExprCard = com.hikari.app.ui.theme.isExpressiveUi() && !com.hikari.app.tv.TvMode.current()
    val prem = (isPremiumUi() || isExprCard) && !com.hikari.app.tv.TvMode.current()
    val pal = if (prem && !isExprCard) rememberPremiumPalette() else null
    val cardShape = RoundedCornerShape(if (isExprCard) 20.dp else if (prem) 18.dp else 14.dp)
    Surface(
        shape = cardShape,
        color = when {
            isExprCard -> if (pinned) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow
            prem -> Color.Transparent
            pinned -> MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        },
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (prem && pal != null) {
                    Modifier
                        .clip(cardShape)
                        .background(if (pinned) pal.elevatedBrush else pal.cardBrush)
                        .border(1.dp, if (pinned) SolidColor(pal.accentRim) else pal.rimBrush, cardShape)
                        .premiumPressScale()
                } else Modifier
            ),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .pointerInput(providerId, revealPin) {
                    holdOrTap(
                        onHold = onRevealPin,
                        onTap = {
                            if (revealPin) onRevealPin()
                            else openCatalog(
                                nav, providerId, name, "popular", popularLabel, catalogRawType,
                            )
                        },
                    )
                }
                .tvPress(previewPass = false, onClick = {
                    if (revealPin) onRevealPin()
                    else openCatalog(
                        nav, providerId, name, "popular", popularLabel, catalogRawType,
                    )
                })
                .padding(start = 12.dp, top = 12.dp, bottom = 12.dp, end = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (prem && pal != null) {
                Box(
                    Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(pal.pillBg)
                        .border(1.dp, pal.pillBorder, RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    MangaIcon(engine.config, size = 36.dp)
                }
            } else {
                MangaIcon(engine.config, size = 44.dp)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    com.hikari.app.ui.components.LangTag(
                        com.hikari.app.ui.SourceLangs.codeOf(engine),
                        modifier = Modifier.padding(start = 6.dp)
                    )
                }
                Row(
                    Modifier.padding(top = 7.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    EngineAction(popularLabel, primaryAccent = true) {
                        openCatalog(nav, providerId, name, "popular", popularLabel, catalogRawType)
                    }
                    EngineAction(latestLabel, primaryAccent = false) {
                        openCatalog(nav, providerId, name, "latest", latestLabel, catalogRawType)
                    }
                }
            }
            if (revealPin) {
                IconButton(onClick = onTogglePin) {
                    Icon(
                        Icons.Filled.PushPin,
                        contentDescription = tr(if (pinned) "Unpin" else "Pin above the others"),
                        tint = if (pinned) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
                IconButton(onClick = onRevealPin) {
                    Icon(
                        Icons.Filled.Close,
                        contentDescription = tr("Done"),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            } else if (pinned) {
                Icon(
                    Icons.Filled.PushPin,
                    contentDescription = tr("Pinned"),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .padding(end = 8.dp)
                        .size(15.dp),
                )
            }
            var siteAsk by remember { mutableStateOf<SiteAsk?>(null) }
            siteAsk?.let { ask ->
                SiteOpenDialog(
                    ask = ask,
                    onWebView = { a ->
                        context.startActivity(
                            Intent(
                                context,
                                com.hikari.app.web.WebViewActivity::class.java,
                            ).apply {
                                putExtra("url", a.site)
                                putExtra("title", a.host ?: a.title)
                                putExtra("providerId", a.providerId)
                                // Browse, don't verify-and-close: the globe is
                                // the user's web view, with progress + adblock.
                                putExtra("autoCloseWhenCloudflarePassed", false)
                                if (a.host != null) putExtra("verifyHost", a.host)
                            }
                        )
                    },
                    onBrowser = { a ->
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse(a.site)).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                            )
                        }
                    },
                    onClose = { siteAsk = null },
                )
            }
            val openVerifyClick = {
                scope.launch {
                    val site = withContext(Dispatchers.IO) {
                        runCatching { webUrlChain(engine) }.getOrNull()
                    }
                    if (site.isNullOrBlank()) {
                        android.widget.Toast.makeText(
                            context,
                            I18n.t("Couldn't determine this extension's site"),
                            android.widget.Toast.LENGTH_SHORT,
                        ).show()
                    } else {
                        val host = runCatching { java.net.URI(site).host?.lowercase() }.getOrNull()
                        siteAsk = SiteAsk(site, host, name, providerId)
                    }
                }
                Unit
            }
            if (prem && pal != null) {
                Spacer(Modifier.width(6.dp))
                PremiumIconPill(
                    icon = Icons.Filled.Public,
                    contentDescription = tr("Open the site to pass its Cloudflare check"),
                    onClick = openVerifyClick,
                    size = 38.dp,
                    tint = pal.accentStart,
                )
            } else {
                IconButton(onClick = openVerifyClick) {
                    Icon(
                        Icons.Filled.Public,
                        contentDescription = tr("Open the site to pass its Cloudflare check"),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

/** Reusable WebView / Browser globe button shown on EVERY Manga UI template. */
@Composable
private fun EngineWebButton(
    engine: ContentProvider,
    size: androidx.compose.ui.unit.Dp = 34.dp,
    iconSize: androidx.compose.ui.unit.Dp = 17.dp,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var siteAsk by remember { mutableStateOf<SiteAsk?>(null) }
    val providerId = engine.config.id
    val name = engine.config.name
    siteAsk?.let { ask ->
        SiteOpenDialog(
            ask = ask,
            onWebView = { a ->
                context.startActivity(
                    Intent(context, com.hikari.app.web.WebViewActivity::class.java).apply {
                        putExtra("url", a.site)
                        putExtra("title", a.host ?: a.title)
                        putExtra("providerId", a.providerId)
                        putExtra("autoCloseWhenCloudflarePassed", false)
                        if (a.host != null) putExtra("verifyHost", a.host)
                    }
                )
            },
            onBrowser = { a ->
                runCatching {
                    context.startActivity(
                        Intent(Intent.ACTION_VIEW, Uri.parse(a.site)).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                    )
                }
            },
            onClose = { siteAsk = null },
        )
    }
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f), CircleShape)
            .clickable {
                scope.launch {
                    val site = withContext(Dispatchers.IO) { runCatching { webUrlChain(engine) }.getOrNull() }
                    if (site.isNullOrBlank()) {
                        android.widget.Toast.makeText(
                            context,
                            I18n.t("Couldn't determine this extension's site"),
                            android.widget.Toast.LENGTH_SHORT,
                        ).show()
                    } else {
                        val host = runCatching { java.net.URI(site).host?.lowercase() }.getOrNull()
                        siteAsk = SiteAsk(site, host, name, providerId)
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            Icons.Filled.Public,
            contentDescription = tr("Open the site to pass its Cloudflare check"),
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(iconSize),
        )
    }
}

/** One "open this manga site" question: the derived URL plus the labels the
 *  dialog and both openers need. Internal so the detail screen asks it too. */
internal data class SiteAsk(
    val site: String,
    val host: String?,
    val title: String,
    val providerId: String,
)

/** "Open in…" for a manga site: the in-app WebView (a normal open, keeping
 *  the Cloudflare-verification extras) or the device browser (ACTION_VIEW —
 *  the same as tapping any link on the phone). Internal so the detail screen
 *  reuses it. */
@Composable
internal fun SiteOpenDialog(
    ask: SiteAsk,
    onWebView: (SiteAsk) -> Unit,
    onBrowser: (SiteAsk) -> Unit,
    onClose: () -> Unit,
) {
    if (isPremiumUi() || com.hikari.app.ui.theme.isExpressiveUi()) {
        GlassDialog(
            onDismiss = onClose,
            title = tr("Open site in…"),
        ) {
            Text(ask.site, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)) {
                PremiumActionPill(label = tr("WebView"), primary = false, onClick = { onWebView(ask); onClose() })
                PremiumActionPill(label = tr("Browser"), primary = true, onClick = { onBrowser(ask); onClose() })
            }
        }
        return
    }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(tr("Open site in…")) },
        text = { Text(ask.site) },
        confirmButton = {
            TextButton(onClick = { onBrowser(ask); onClose() }) { Text(tr("Browser")) }
        },
        dismissButton = {
            TextButton(onClick = { onWebView(ask); onClose() }) { Text(tr("WebView")) }
        },
    )
}

@Composable
private fun EnginePackRow(
    name: String,
    count: Int,
    open: Boolean,
    onToggle: () -> Unit,
    engine: ContentProvider,
) {
    val isExprPack = com.hikari.app.ui.theme.isExpressiveUi() && !com.hikari.app.tv.TvMode.current()
    val premPack = (isPremiumUi() || isExprPack) && !com.hikari.app.tv.TvMode.current()
    val palPack = if (premPack && !isExprPack) rememberPremiumPalette() else null
    val packShape = RoundedCornerShape(if (isExprPack) 20.dp else if (premPack) 18.dp else 14.dp)
    Surface(
        shape = packShape,
        color = when {
            isExprPack -> if (open) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow
            premPack -> Color.Transparent
            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        },
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (premPack && palPack != null) {
                    Modifier
                        .clip(packShape)
                        .background(if (open) palPack.elevatedBrush else palPack.cardBrush)
                        .border(1.dp, if (open) SolidColor(palPack.accentRim) else palPack.rimBrush, packShape)
                        .premiumPressScale()
                } else Modifier
            ),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggle)
                // The D-pad half, same as [EngineRow]: without this a remote
                // could not expand a pack at all.
                .tvPress(previewPass = false, onClick = onToggle)
                .padding(start = 12.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MangaIcon(engine.config, size = 44.dp)
            Spacer(Modifier.width(12.dp))
            Text(
                name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            // The count is the point of the pack: how many same-named
            // sources this one file publishes.
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
            ) {
                Text(
                    count.toString(),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
            Icon(
                if (open) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                contentDescription = tr(if (open) "Collapse" else "Expand"),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

/** The pack header wears the file's bare name: the " (8)" numbering an
 *  install stamps on same-named sources is the file's own bookkeeping, not
 *  a fact about the source — and neither is a " • host" suffix. */
private val packCountSuffix = Regex("""\s*\(\d+\)\s*\z""")

private fun packDisplayName(names: List<String>): String {
    val first = names.firstOrNull().orEmpty()
    val bare = packCountSuffix.replace(first, "").substringBefore(" • ").trim()
    return bare.ifBlank { first }
}

private fun openCatalog(
    nav: NavHostController,
    providerId: String,
    providerName: String,
    catalogId: String,
    title: String,
    rawType: String = "manga",
) {
    // rawType "manga" is what makes CatalogScreen open the manga detail page for
    // its items instead of the video one (see CatalogScreen). The engine itself
    // tags its catalogs that way; here it is passed explicitly because this
    // route is built by hand. Universal image scrapers are video providers that
    // read manga sites, so their items open the video detail page (which routes
    // image chapters to the webtoon reader).
    Routes.safeNavigate(
        nav,
        Routes.catalog(
            providerId = providerId,
            catalogId = catalogId,
            title = title,
            providerName = providerName,
            type = MediaType.SERIES,
            rawType = rawType,
        ),
    )
}

@Composable
private fun EngineAction(label: String, primaryAccent: Boolean = true, onClick: () -> Unit) {
    val isExprAct = com.hikari.app.ui.theme.isExpressiveUi() && !com.hikari.app.tv.TvMode.current()
    if (isExprAct) {
        val cs = MaterialTheme.colorScheme
        Row(
            Modifier
                .clip(RoundedCornerShape(50))
                .background(if (primaryAccent) cs.primaryContainer else cs.surfaceContainerHigh)
                .clickable(onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            if (primaryAccent) {
                Box(Modifier.size(5.dp).clip(CircleShape).background(cs.onPrimaryContainer))
            }
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (primaryAccent) cs.onPrimaryContainer else cs.onSurface,
            )
        }
        return
    }
    if (isPremiumUi() && !com.hikari.app.tv.TvMode.current()) {
        val pal = rememberPremiumPalette()
        Row(
            Modifier
                .clip(RoundedCornerShape(50))
                .background(if (primaryAccent) SolidColor(pal.pillBg) else pal.elevatedBrush)
                .border(
                    1.dp,
                    if (primaryAccent) pal.accentRim else pal.pillBorder,
                    RoundedCornerShape(50),
                )
                .premiumPressScale()
                .clickable(onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            if (primaryAccent) {
                Box(
                    Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(pal.accentStart)
                )
            }
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (primaryAccent) pal.accentStart else MaterialTheme.colorScheme.onSurface,
            )
        }
        return
    }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
}

/** The "All / <engine> / <engine>" row that scopes a search. */
@Composable
private fun EngineChips(
    engines: List<Pair<String, String>>,
    picked: String,
    onPick: (String) -> Unit,
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        item(key = "chip-all") {
            EngineChip(tr("All"), picked.isEmpty()) { onPick("") }
        }
        items(engines, key = { it.first }) { (id, name) ->
            EngineChip(name, picked == id) { onPick(if (picked == id) "" else id) }
        }
    }
}

@Composable
private fun EngineChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val isExprChip = com.hikari.app.ui.theme.isExpressiveUi() && !com.hikari.app.tv.TvMode.current()
    if (isExprChip) {
        val cs = MaterialTheme.colorScheme
        Box(
            Modifier
                .clip(RoundedCornerShape(50))
                .background(if (selected) cs.primaryContainer else cs.surfaceContainerHigh)
                .clickable(onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) cs.onPrimaryContainer else cs.onSurfaceVariant,
            )
        }
        return
    }
    if (isPremiumUi() && !com.hikari.app.tv.TvMode.current()) {
        val pal = rememberPremiumPalette()
        val shape = RoundedCornerShape(50)
        Box(
            Modifier
                .clip(shape)
                .then(
                    if (selected) Modifier.background(pal.accentBrush)
                    else Modifier
                        .background(pal.pillBg)
                        .border(1.dp, pal.pillBorder, shape)
                )
                .premiumPressScale()
                .clickable(onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) pal.onAccent else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        return
    }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.20f)
        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
        )
    }
}

/** A shelf heading — the title, the count, an optional trailing action, and
 *  whatever the shelf draws. */
@Composable
private fun MangaSection(
    title: String,
    count: Int,
    /** A labelled action on the heading row (label to text, callback), e.g.
     *  "Clear all" on the reading history. The text is read by the caller: it is
     *  a plain String here so the heading stays a dumb layout. */
    action: Pair<String, () -> Unit>? = null,
    content: @Composable () -> Unit,
) {
    Column(Modifier.padding(top = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            if (action != null) {
                TextButton(onClick = action.second) {
                    Text(action.first, color = MaterialTheme.colorScheme.error)
                }
            }
            Text(
                count.toString(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(8.dp))
        content()
    }
}

/**
 * One "continue reading" card: the cover, the chapter, and the page pair.
 *
 * [onDelete] draws a small ✕ over the cover, which forgets this title's reading
 * position (it does NOT un-follow the manga — that is the library's own button on
 * the detail page). It is null wherever the card is a browsing surface rather
 * than a history list.
 */
@Composable
private fun ContinueCard(
    progress: MangaProgress,
    onCoverClick: () -> Unit,
    /** Where the title + chapter lines go (the detail page); the cover by default. */
    onTitleClick: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
) {
    val goTitle = onTitleClick ?: onCoverClick
    Column(
        Modifier
            .width(116.dp).scrollReveal(RevealAxis.Horizontal)
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .clickable(onClick = onCoverClick),
            contentAlignment = Alignment.Center,
        ) {
            MangaFallback(modifier = Modifier.size(28.dp))
            AsyncImage(
                model = PosterLoader.coverModel(progress.posterUrl, progress.providerId),
                contentDescription = progress.title,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
            Box(
                Modifier
                    .align(Alignment.BottomStart)
                    .padding(6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.Black.copy(alpha = 0.66f)),
            ) {
                Row(
                    Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.Filled.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(13.dp),
                    )
                    Spacer(Modifier.width(2.dp))
                    Text(
                        progress.pageLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        maxLines = 1,
                    )
                }
            }
            if (onDelete != null) {
                // Over the cover's top-right corner, away from the title below
                // and from the progress pill above: the two places a thumb lands
                // when the user means "open this".
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .size(26.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.Black.copy(alpha = 0.62f))
                        .clickable(onClick = onDelete),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Filled.Close,
                        contentDescription = tr("Remove from reading history"),
                        tint = Color.White,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }
        Text(
            progress.title,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 6.dp, start = 2.dp, end = 2.dp).clickable(onClick = goTitle),
        )
        Text(
            progress.chapterName,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 2.dp, end = 2.dp).clickable(onClick = goTitle),
        )
    }
}

/** A cover in a grid cell: artwork, title, engine, and an optional trailing
 *  line (the reading position, on a library card). */
@Composable
private fun MangaPosterCard(
    posterUrl: String?,
    title: String,
    subtitle: String,
    badge: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    /** The extension this cover came from, when it is a manga extension: the
     *  cover is then fetched through that extension's own client, which is what
     *  these CDNs require (see [PosterLoader.coverModel]). */
    providerId: String? = null,
    onClick: () -> Unit,
) {
    val isExprPoster = com.hikari.app.ui.theme.isExpressiveUi() && !com.hikari.app.tv.TvMode.current()
    val premCard = (isPremiumUi() || isExprPoster) && !com.hikari.app.tv.TvMode.current()
    val palCard = if (premCard && !isExprPoster) rememberPremiumPalette() else null
    val posterShape = RoundedCornerShape(if (isExprPoster) 20.dp else if (premCard) 16.dp else 12.dp)
    Column(
        Modifier
            .then(if (com.hikari.app.tv.TvMode.current()) Modifier else Modifier.scrollReveal(RevealAxis.Vertical))
            .then(if (premCard && !isExprPoster) Modifier.premiumPressScale() else Modifier)
            .clip(posterShape)
            .clickable(onClick = onClick)
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(posterShape)
                .background(if (isExprPoster) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceVariant)
                .then(if (premCard && palCard != null) Modifier.border(1.dp, palCard.rimBrush, posterShape) else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            MangaFallback(modifier = Modifier.size(28.dp))
            AsyncImage(
                model = PosterLoader.coverModel(posterUrl, providerId),
                contentDescription = title,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
            if (trailing != null) {
                Box(Modifier.align(Alignment.TopEnd).padding(4.dp)) { trailing() }
            }
        }
        // Shrink-to-fit: measures its own overflow and steps down until the
        // full name fits (two lines at most) — never "Who Got Tran...".
        var titleSize by remember(title) { mutableFloatStateOf(12f) }
        Text(
            title,
            style = MaterialTheme.typography.bodySmall,
            fontSize = titleSize.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            onTextLayout = { r ->
                if (r.hasVisualOverflow && titleSize > 8f) titleSize -= 1f
            },
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(top = 6.dp, start = 2.dp, end = 2.dp),
        )
        badge?.invoke()
        if (subtitle.isNotBlank()) {
            Text(
                subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 2.dp, end = 2.dp),
            )
        }
    }
}

/** The glyph behind a cover that has not loaded (or never will). */
@Composable
private fun MangaFallback(modifier: Modifier = Modifier) {
    Icon(
        Icons.Filled.AutoStories,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.40f),
        modifier = modifier,
    )
}

/** An engine's own icon, resolved lazily (a manga extension ships no artwork —
 *  the site's favicon is its icon; see MangaExtensionManager.iconFallback, which
 *  is blocking and cached, hence the IO dispatch). */
@Composable
private fun MangaIcon(config: ProviderConfig, size: Dp) {
    var icon by remember(config.id) { mutableStateOf(config.iconUrl) }
    LaunchedEffect(config.id, config.iconUrl) {
        if (icon.isNullOrBlank()) {
            icon = withContext(Dispatchers.IO) {
                runCatching { ExtensionIcons.forConfig(config) }.getOrNull()
            }
        }
    }
    Box(
        Modifier
            .size(size)
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surface),
        contentAlignment = Alignment.Center,
    ) {
        MangaFallback(modifier = Modifier.size(size / 2))
        if (!icon.isNullOrBlank()) {
            AsyncImage(
                model = PosterLoader.model(icon),
                contentDescription = null,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(10.dp)),
                contentScale = ContentScale.Crop,
            )
        }
    }
}

private fun engineName(engines: List<ContentProvider>, providerId: String): String =
    engines.firstOrNull { it.config.id == providerId }?.config?.name.orEmpty()

/** One blank cover to chase down through the provider's metadata. */
private data class PosterBackfillTarget(
    val key: String,
    val providerId: String,
    val url: String,
    val title: String,
)

/**
 * Covers for saved library rows and Continue-reading entries. Entries made
 * before an SPA catalogue exposed its own poster (Comix etc.) stored a blank
 * cover and stayed blank forever; ask the provider's metadata once in the
 * background and write the found cover back into the store.
 *
 * Only blank-cover entries are asked about, each at most once per screen
 * session, in small batches so a long history never floods the network.
 */
@Composable
private fun BackfillMangaProgressPosters(
    progress: List<MangaProgress>,
    library: List<MangaRecord> = emptyList(),
) {
    val app = LocalContext.current.applicationContext as HikariApp
    val tried = remember { mutableSetOf<String>() }
    val targets = remember(progress, library) {
        val out = ArrayList<PosterBackfillTarget>()
        val keys = HashSet<String>()
        for (p in progress) {
            if (!p.posterUrl.isNullOrBlank()) continue
            if (!keys.add(p.mangaKey)) continue
            out.add(PosterBackfillTarget(p.mangaKey, p.providerId, p.mangaUrl, p.title))
        }
        for (r in library) {
            if (!r.posterUrl.isNullOrBlank()) continue
            if (!keys.add(r.key)) continue
            out.add(PosterBackfillTarget(r.key, r.providerId, r.url, r.title))
        }
        out
    }
    LaunchedEffect(targets) {
        val need = targets.filter {
            !tried.contains(it.key) && it.providerId.isNotBlank() && it.url.isNotBlank()
        }.take(6)
        if (need.isEmpty()) return@LaunchedEffect
        need.forEach { tried.add(it.key) }
        coroutineScope {
            need.forEach { p ->
                launch {
                    runCatching {
                        val provider = app.providers.byId(p.providerId) ?: return@launch
                        val base = MediaItem(
                            providerId = p.providerId,
                            id = p.url,
                            title = p.title,
                            type = MediaType.SERIES,
                            rawType = "manga",
                        )
                        val meta = withTimeoutOrNull(8_000L) {
                            withContext(Dispatchers.IO) { provider.getMeta(base) }
                        } ?: return@launch
                        val poster = meta.posterUrl?.takeIf { it.isNotBlank() } ?: return@launch
                        MangaStore.backfillPoster(p.key, poster)
                    }
                }
            }
        }
    }
}

/**
 * Re-reads the manga store whenever it changes (a follow, a page, a chapter
 * list), so every screen showing manga redraws without a poll. Returns a
 * revision counter to key the reads on.
 *
 * `internal`, not private: the detail screen and the reader use it too — the
 * whole point is that ONE change anywhere repaints every manga surface.
 */
@Composable
internal fun rememberMangaRevision(): Int {
    val rev = remember { mutableIntStateOf(0) }
    DisposableEffect(Unit) {
        val listener: () -> Unit = { rev.intValue = rev.intValue + 1 }
        MangaStore.addListener(listener)
        onDispose { MangaStore.removeListener(listener) }
    }
    return rev.intValue
}

/**
 * The "Continue reading" shelf on its own, for the My Stuff tab's History
 * section — the place the user already looks for "what was I doing". Draws
 * nothing at all (not even a heading) when no manga has been read.
 *
 * Because this IS a history list, it carries the two ways to prune one: a ✕ on
 * every card (that title's reading position) and a "Clear all" above the row
 * (every title's). Both are confirmed nowhere — a reading position is a
 * convenience, not data the user typed, and the same ✕ on a video history row
 * has always deleted on a single tap. "Clear all" is the one destructive action
 * here and it asks first (see [ClearReadingHistory]) because it cannot be undone.
 */
@Composable
fun MangaContinueShelf(nav: NavHostController) {
    val rev = rememberMangaRevision()
    val progress = remember(rev) { MangaStore.progress() }
    if (progress.isEmpty()) return
    BackfillMangaProgressPosters(progress)
    var confirmingClear by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().padding(top = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                tr("Manga — continue reading"),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = { confirmingClear = true }) {
                Text(tr("Clear all"), color = MaterialTheme.colorScheme.error)
            }
        }
        Spacer(Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(progress, key = { "my-prog-" + it.mangaKey }) { p ->
                ContinueCard(
                    progress = p,
                    // Cover resumes, title opens the detail page — same split
                    // as the Manga tab's own shelf above.
                    onCoverClick = {
                        // Same novel/manga rule as every other opener (see
                        // Routes.readingRoute): this shelf serves History and
                        // My Stuff too, so it must not assume the image
                        // reader.
                        Routes.safeNavigate(
                            nav,
                            Routes.readingRoute(p.providerId, p.mangaUrl, p.chapterUrl, p.title, p.posterUrl),
                        )
                    },
                    onTitleClick = {
                        Routes.safeNavigate(
                            nav,
                            Routes.mangaDetail(p.providerId, p.mangaUrl, p.title, p.posterUrl),
                        )
                    },
                    onDelete = { MangaStore.clearProgress(p.mangaKey) },
                )
            }
        }
    }
    if (confirmingClear) {
        ClearReadingHistory(
            count = progress.size,
            onDismiss = { confirmingClear = false },
            onConfirm = {
                confirmingClear = false
                MangaStore.clearAllProgress()
            },
        )
    }
}

/** The one confirmation in this file: forgetting EVERY reading position. */
@Composable
private fun ClearReadingHistory(count: Int, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    val msg = I18n.t(
        "The reading position of %s title is forgotten. The titles you " +
            "follow and their chapter lists are kept."
    ).replace("%s", count.toString())
    if (isPremiumUi() || com.hikari.app.ui.theme.isExpressiveUi()) {
        GlassDialog(onDismiss = onDismiss, title = tr("Clear reading history?")) {
            Text(msg, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)) {
                PremiumActionPill(label = tr("Cancel"), primary = false, onClick = onDismiss)
                PremiumActionPill(label = tr("Clear"), primary = true, onClick = onConfirm)
            }
        }
        return
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("Clear reading history?")) },
        text = { Text(msg) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(tr("Clear"), color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(tr("Cancel")) }
        },
    )
}

/**
 * The followed manga, for the My Stuff tab's Library section — a manga belongs
 * in the library the user already browses, not only in the manga tab. Draws
 * nothing when no title is followed.
 */
@Composable
fun MangaLibraryShelf(nav: NavHostController) {
    val rev = rememberMangaRevision()
    val library = remember(rev) { MangaStore.library() }
    if (library.isEmpty()) return
    Column(Modifier.fillMaxWidth()) {
        Text(
            tr("Manga"),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(library, key = { "my-lib-" + it.key }) { rec ->
                LibraryMangaCard(rec) {
                    Routes.safeNavigate(
                        nav,
                        Routes.mangaDetail(rec.providerId, rec.url, rec.title, rec.posterUrl),
                    )
                }
            }
        }
    }
}

@Composable
private fun LibraryMangaCard(rec: MangaRecord, onClick: () -> Unit) {
    // One read of the store per card (the JSON behind it is cached), rather than
    // one per field. With no progress yet the card simply states the engine.
    val p = MangaStore.progressFor(rec.key)
    ContinueCard(
        progress = MangaProgress(
            mangaKey = rec.key,
            providerId = rec.providerId,
            providerName = rec.providerName,
            mangaUrl = rec.url,
            title = rec.title,
            posterUrl = rec.posterUrl,
            chapterUrl = p?.chapterUrl.orEmpty(),
            chapterName = p?.chapterName ?: rec.providerName,
            page = p?.page ?: 0,
            pages = p?.pages ?: 0,
            at = p?.at ?: 0L,
        ),
        // The detail page either way — the cover/title split only matters
        // on history shelves, where the cover must keep resuming.
        onCoverClick = onClick,
    )
}

@Composable
private fun DownloadsOverviewHeader(
    offlineList: List<OfflineMangaSummary>,
    activeDlCount: Int,
    dlQuery: String,
    onDlQueryChange: (String) -> Unit,
    dlFilter: String,
    onDlFilterChange: (String) -> Unit,
) {
    val context = LocalContext.current
    val totalChapters = remember(offlineList) { offlineList.sumOf { it.chapterCount } }
    val totalBytes = remember(offlineList) { offlineList.sumOf { it.bytes } }
    val sizeText = remember(totalBytes) {
        android.text.format.Formatter.formatShortFileSize(context, totalBytes)
    }
    val isExprDlSum = com.hikari.app.ui.theme.isExpressiveUi() && !com.hikari.app.tv.TvMode.current()
    val prem = isPremiumUi() && !com.hikari.app.tv.TvMode.current()
    val pal = if (prem) rememberPremiumPalette() else null

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(
            shape = RoundedCornerShape(if (isExprDlSum) 24.dp else 18.dp),
            color = if (isExprDlSum) MaterialTheme.colorScheme.surfaceContainerLow
                else pal?.cardTop ?: MaterialTheme.colorScheme.surfaceContainerHigh,
            border = if (isExprDlSum) null else androidx.compose.foundation.BorderStroke(
                1.dp,
                pal?.rimTop ?: MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
            ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(pal?.pillBg ?: MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Filled.Folder,
                        contentDescription = null,
                        tint = pal?.accentStart ?: MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr("%s titles • %c chapters")
                            .replace("%s", offlineList.size.toString())
                            .replace("%c", totalChapters.toString()),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = if (activeDlCount > 0)
                            tr("%s used offline • %d downloading now")
                                .replace("%s", sizeText)
                                .replace("%d", activeDlCount.toString())
                        else tr("%s used on device • Ready to read offline").replace("%s", sizeText),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        if (offlineList.isNotEmpty()) {
            GlassSearchField(
                value = dlQuery,
                onValueChange = onDlQueryChange,
                placeholder = tr("Filter downloaded titles or sources…"),
                height = 44.dp,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                EngineChip(tr("All") + " (${offlineList.size})", dlFilter == "all") {
                    onDlFilterChange("all")
                }
                val mCount = offlineList.count { !it.isNovel }
                val nCount = offlineList.count { it.isNovel }
                EngineChip(tr("Manga") + " ($mCount)", dlFilter == "manga") {
                    onDlFilterChange("manga")
                }
                EngineChip(tr("Novel") + " ($nCount)", dlFilter == "novel") {
                    onDlFilterChange("novel")
                }
            }
        }
    }
}

@Composable
private fun OfflineSeriesCard(
    entry: OfflineMangaSummary,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onRead: (OfflineChapterSummary) -> Unit,
    onOpenDetail: () -> Unit,
    onDeleteChapter: (OfflineChapterSummary) -> Unit,
    onDeleteSeries: () -> Unit,
) {
    val context = LocalContext.current
    val isExprDlRow = com.hikari.app.ui.theme.isExpressiveUi() && !com.hikari.app.tv.TvMode.current()
    val prem = isPremiumUi() && !com.hikari.app.tv.TvMode.current()
    val pal = if (prem) rememberPremiumPalette() else null
    val progress = remember(entry.mangaKey, entry.chapterCount) {
        if (entry.mangaKey.isNotBlank()) MangaStore.progressFor(entry.mangaKey) else null
    }
    val resumeChapter = remember(entry.chapters, progress) {
        if (progress != null) {
            entry.chapters.firstOrNull { it.chapterUrl == progress.chapterUrl }
        } else null
    } ?: entry.chapters.lastOrNull() ?: entry.chapters.firstOrNull()
    val sizeText = remember(entry.bytes) {
        android.text.format.Formatter.formatShortFileSize(context, entry.bytes)
    }

    Surface(
        shape = RoundedCornerShape(if (isExprDlRow) 24.dp else 18.dp),
        color = if (isExprDlRow) MaterialTheme.colorScheme.surfaceContainerLow
            else pal?.cardTop ?: MaterialTheme.colorScheme.surfaceContainer,
        border = if (isExprDlRow) null else androidx.compose.foundation.BorderStroke(
            1.dp,
            pal?.rimTop ?: MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .width(62.dp)
                        .height(88.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .clickable { resumeChapter?.let(onRead) ?: onToggleExpand() },
                    contentAlignment = Alignment.Center,
                ) {
                    val model: Any? = entry.previewPageFile?.let { java.io.File(it) }
                        ?: PosterLoader.coverModel(entry.posterUrl, entry.providerId)
                    if (model != null) {
                        AsyncImage(
                            model = model,
                            contentDescription = entry.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Icon(
                            Icons.Filled.AutoStories,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    Surface(
                        color = Color.Black.copy(alpha = 0.72f),
                        shape = RoundedCornerShape(topEnd = 8.dp),
                        modifier = Modifier.align(Alignment.BottomStart),
                    ) {
                        Text(
                            text = if (entry.isNovel) tr("NOVEL") else tr("MANGA"),
                            color = Color.White,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onToggleExpand() },
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = entry.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${entry.providerName} • ${entry.chapterCount} ${if (entry.chapterCount == 1) tr("ch") else tr("chs")} • $sizeText",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 4.dp),
                    ) {
                        if (resumeChapter != null) {
                            val resumeLabel = if (progress != null && progress.chapterUrl == resumeChapter.chapterUrl)
                                tr("Resume")
                            else tr("Read")
                            val pillBg = pal?.accentStart ?: MaterialTheme.colorScheme.primary
                            val pillInk = pal?.onAccent ?: MaterialTheme.colorScheme.onPrimary
                            Surface(
                                onClick = { onRead(resumeChapter) },
                                shape = RoundedCornerShape(50),
                                color = pillBg,
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        Icons.Filled.PlayArrow,
                                        contentDescription = null,
                                        tint = pillInk,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = resumeLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = pillInk,
                                    )
                                }
                            }
                        }
                        Surface(
                            onClick = onToggleExpand,
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Text(
                                    text = if (expanded) tr("Hide") else tr("Chapters"),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Icon(
                                    if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                        }
                        if (entry.providerId.isNotBlank() &&
                            entry.providerId != MangaOffline.OFFLINE_PROVIDER_ID &&
                            entry.mangaUrl.isNotBlank()
                        ) {
                            TextButton(
                                onClick = onOpenDetail,
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                modifier = Modifier.height(28.dp),
                            ) {
                                Text(tr("Details"), style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }

                IconButton(
                    onClick = onDeleteSeries,
                    modifier = Modifier.size(34.dp),
                ) {
                    Icon(
                        Icons.Filled.DeleteOutline,
                        contentDescription = tr("Delete downloads"),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }

            if (expanded) {
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    entry.chapters.forEach { ch ->
                        val isLastRead = progress?.chapterUrl == ch.chapterUrl
                        val chSize = android.text.format.Formatter.formatShortFileSize(context, ch.bytes)
                        val unitLabel = if (ch.isNovel) tr("parts") else tr("pages")
                        Surface(
                            onClick = { onRead(ch) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isLastRead) {
                                (pal?.accentStart ?: MaterialTheme.colorScheme.primary).copy(alpha = 0.14f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
                            },
                            border = if (isLastRead) {
                                androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    (pal?.accentStart ?: MaterialTheme.colorScheme.primary).copy(alpha = 0.45f),
                                )
                            } else null,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = pal?.accentStart ?: MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = ch.chapterLabel,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = if (isLastRead) FontWeight.Bold else FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${ch.pageCount} $unitLabel • $chSize" +
                                            if (isLastRead) " • ${tr("Last read")}" else "",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isLastRead) {
                                            pal?.accentStart ?: MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                    )
                                }
                                Icon(
                                    Icons.Filled.PlayArrow,
                                    contentDescription = tr("Read"),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                                if (entry.mangaKey.isNotBlank()) {
                                    IconButton(
                                        onClick = { onDeleteChapter(ch) },
                                        modifier = Modifier.size(28.dp),
                                    ) {
                                        Icon(
                                            Icons.Filled.DeleteOutline,
                                            contentDescription = tr("Delete chapter"),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
