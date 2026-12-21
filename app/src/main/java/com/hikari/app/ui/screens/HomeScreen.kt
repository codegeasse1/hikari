package com.hikari.app.ui.screens

import com.hikari.app.ui.components.LocalHideHelp
import com.hikari.app.ui.components.heroPoster
import com.hikari.app.i18n.tr
import com.hikari.app.i18n.I18n

import android.app.Application
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Mouse
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.zIndex
import androidx.compose.foundation.layout.offset
import kotlin.math.roundToInt
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import coil.compose.AsyncImage
import com.hikari.app.HikariApp
import com.hikari.app.data.CatalogRow
import com.hikari.app.data.CatalogRef
import com.hikari.app.data.Collection
import com.hikari.app.data.CollectionFolder
import com.hikari.app.data.ContentRepository
import com.hikari.app.data.CoverKinds
import androidx.compose.ui.text.style.TextOverflow
import com.hikari.app.data.MediaItem
import com.hikari.app.data.MediaType
import com.hikari.app.data.TrackerKind
import com.hikari.app.data.TrackerLibraryRepository
import com.hikari.app.data.ProviderType
import com.hikari.app.data.ProviderFolder
import com.hikari.app.data.RepoProvenance
import com.hikari.app.data.Site
import com.hikari.app.data.TmdbGenres
import com.hikari.app.data.TmdbSourceType
import com.hikari.app.data.TmdbSpec
import com.hikari.app.data.WatchProgress
import com.hikari.app.data.Profiles
import com.hikari.app.tv.TvCinematicHero
import com.hikari.app.tv.TvHomeBackdrop
import com.hikari.app.tv.TvHomeHeaderBar
import com.hikari.app.tv.TvManageFeedDialog
import com.hikari.app.tv.TvMode
import com.hikari.app.tv.TvProfileMenuDialog
import com.hikari.app.tv.TvProviderCard
import com.hikari.app.tv.TvProviderIcon
import com.hikari.app.tv.TvUi
import com.hikari.app.ui.Artwork
import com.hikari.app.ui.SourceLangs
import com.hikari.app.ui.FlagIcon
import com.hikari.app.ui.PosterLoader
import com.hikari.app.ui.ProviderFlags
import com.hikari.app.ui.ProviderPacks
import com.hikari.app.ui.rememberVisibleItems
import com.hikari.app.ui.components.ContinueWatchingRow
import com.hikari.app.ui.components.EmptyState
import com.hikari.app.ui.components.GlassDialog
import com.hikari.app.ui.components.GlassSearchField
import com.hikari.app.ui.components.HeroBanner
import com.hikari.app.ui.components.HeroConfig
import com.hikari.app.ui.components.HeroStyles
import com.hikari.app.ui.components.MediaRow
import com.hikari.app.ui.components.ShimmerRow
import com.hikari.app.ui.theme.pageBackground
import com.hikari.app.ui.theme.rememberGlassTokens
import com.hikari.app.ui.premium.PremiumActionPill
import com.hikari.app.ui.premium.PremiumIconPill
import com.hikari.app.ui.premium.PremiumSectionHeader
import com.hikari.app.ui.premium.PremiumSubPageHeader
import com.hikari.app.ui.premium.isPremiumUi
import com.hikari.app.ui.premium.premiumParallax
import com.hikari.app.ui.premium.premiumAppear
import com.hikari.app.ui.premium.premiumPressScale
import com.hikari.app.ui.premium.premiumSheetEnter
import com.hikari.app.ui.premium.premiumStagger
import com.hikari.app.ui.premium.rememberPremiumPalette
import com.hikari.app.ui.navigation.LocalTaskbarInset
import com.hikari.app.ui.navigation.Routes
import com.hikari.app.providers.ContentProvider
import com.hikari.app.web.WebViewActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import com.hikari.app.tv.tvPress
import com.hikari.app.tv.tvTextFieldKeys

private const val COLLECTION_PREFIX = Routes.COLLECTION_PROVIDER_PREFIX
private const val TRACKER_PREFIX = "tracker:"

class HomeViewModel(app: Application) : AndroidViewModel(app) {    private val manager = (app as HikariApp).providers
    private val store = (app as HikariApp).store
    private val repo = ContentRepository(manager)
    private val collections = com.hikari.app.data.CollectionsRepository(manager)

    private val _rows = MutableStateFlow<List<CatalogRow>>(emptyList())
    val rows: StateFlow<List<CatalogRow>> = _rows.asStateFlow()

    private val _loading = MutableStateFlow(true)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    private val _selection = MutableStateFlow<List<String>>(emptyList())
    val selection: StateFlow<List<String>> = _selection.asStateFlow()

    /** The single pick, or null while the user is on All or on a multi pick —
     *  what the source pill's label and the header actions act on. */
    private val _selectedProvider = MutableStateFlow<String?>(null)
    val selectedProvider: StateFlow<String?> = _selectedProvider.asStateFlow()

    val providers: StateFlow<List<ContentProvider>> = manager.providers

    /** Sets both views of the same pick from one place, so they can never
     *  disagree about what Home is showing. */
    private fun applySelection(keys: List<String>) {
        val clean = keys.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        _selection.value = clean
        _selectedProvider.value = clean.singleOrNull()
    }

    private var loadJob: kotlinx.coroutines.Job? = null
    /** Boot clock + last-missed picks: the installed list streams in piece by
     *  piece at launch, so a pick missing from one early emission is NOT proof
     *  it is gone (wiping the store there is what reset Home to All on every
     *  reopen). A drop commits only when the miss repeats or boot settled. */
    private val bootAtMs = android.os.SystemClock.elapsedRealtime()
    private var lastMissingPick: Set<String> = emptySet()

    /** The collection the current feed was built from — lets the collections
     *  store (edited in Settings) invalidate exactly the affected feed. */
    private var lastLoadedCollection: Collection? = null

    /** The collections the CURRENT selection resolves to, as the store last
     *  reported them. Any difference (a pick, an unpick, an edit, a delete)
     *  rebuilds the feed (see the collectionsFlow watcher). */
    private var watchedCollections: List<Collection> = emptyList()

    private val homeCache get() = HomeFeedCache.rows

    private var loadToken = 0

    private val restored = kotlinx.coroutines.CompletableDeferred<Unit>()

    init {
        viewModelScope.launch {
            // Restore the user's last pick ("All" when never picked). A pick can
            // be an installed extension OR a collection ("collection:<id>") —
            // the same stored string carries both — and there may be several of
            // them (a multi pick lives in its own preference; the single one is
            // the fallback for every install that predates multi-select).
            // A store read that fails must not leave the watchers below waiting
            // forever: the selection simply stays at its default ("All").
            val multi = runCatching { store.homeProviders().toList() }.getOrDefault(emptyList())
            val single = runCatching { store.homeProvider() }.getOrDefault("")
            applySelection(
                if (multi.isNotEmpty()) multi else listOfNotNull(single.ifBlank { null })
            )
            // From here on the selection is real, so the watchers below may act.
            restored.complete(Unit)
            loadInternal()
        }
        viewModelScope.launch {
            restored.await()
            manager.providers.collect { ps ->
                val sel = _selection.value
                if (ps.isNotEmpty()) {
                    // Only EXTENSION picks can be invalidated by the installed
                    // list changing; a collection pick is resolved against the
                    // collections store instead (see loadInternal). One extension
                    // being uninstalled drops just that pick, so the rest of a
                    // multi pick (and the user's other choices) survive it.
                    val valid = sel.filter { key ->
                        isCollectionKey(key) || ps.any { it.config.enabled && it.config.id == key }
                    }
                    val validKept = sel.filter { key ->
                        isCollectionKey(key) || isTrackerKey(key) || ps.any { it.config.id == key }
                    }
                    if (validKept != sel) {
                        val nowMs = android.os.SystemClock.elapsedRealtime()
                        val missing = sel - validKept.toSet()
                        val repeated = missing.all { it in lastMissingPick }
                        lastMissingPick = missing.toSet()
                        if (repeated || nowMs - bootAtMs > 20_000L) {
                            com.hikari.app.data.Logs.log(
                                "Home",
                                "dropping pick(s) no longer installed: " +
                                    missing.joinToString(","),
                            )
                            applySelection(validKept)
                            viewModelScope.launch { store.setHomeProviders(validKept.toSet()) }
                            lastMissingPick = emptySet()
                        }
                    } else {
                        lastMissingPick = emptySet()
                    }
                }
                loadInternal()
            }
        }
        viewModelScope.launch {
            restored.await()
            // Collections are edited in Settings; re-picking the same one from
            // the picker would otherwise show the OLD folders from the cache.
            // Watching the store means an edit (or a delete) lands on Home by
            // itself.
            store.collectionsFlow().collect { list ->
                val sel = _selection.value
                val picked = sel.filter { isCollectionKey(it) }
                    .mapNotNull { key -> list.firstOrNull { it.id == collectionIdOf(key) } }
                if (picked != watchedCollections) {
                    watchedCollections = picked
                    loadInternal()
                }
            }
        }
        viewModelScope.launch {
            val app = getApplication<Application>() as HikariApp
            app.contentLanguageRevision.drop(1).collect {
                homeCache.clear()
                loadInternal(forceRefresh = true)
            }
        }
        viewModelScope.launch {
            val app = getApplication<Application>() as HikariApp
            app.store.nsfwEnabledFlow().drop(1).collect {
                homeCache.clear()
                loadInternal(forceRefresh = true)
            }
        }
        viewModelScope.launch {
            restored.await()
            store.homeProvidersFlow().collect { multi ->
                val single = runCatching { store.homeProvider() }.getOrDefault("")
                val want = if (multi.isNotEmpty()) multi.toList()
                else listOfNotNull(single.ifBlank { null })
                if (want != _selection.value) {
                    applySelection(want)
                    loadInternal()
                }
            }
        }
    }

    /** True when a stored Home pick refers to a collection, not an extension. */
    private fun isCollectionKey(key: String): Boolean = key.startsWith(COLLECTION_PREFIX)
    private fun isTrackerKey(key: String): Boolean = key.startsWith(TRACKER_PREFIX)
    private fun trackerKindOf(key: String): TrackerKind? = TrackerKind.of(key.removePrefix(TRACKER_PREFIX))
    private fun collectionIdOf(key: String): String = key.removePrefix(COLLECTION_PREFIX)

    fun selectProvider(id: String?) {
        val want = if (id == null) emptyList() else listOf(id)
        if (want == _selection.value) refreshFeed()
        else setSelection(want)
    }

    fun setSelection(ids: List<String>): Boolean {
        val clean = ids.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        if (clean == _selection.value) return false
        // One line per applied pick: the next "it shows the old catalogue"
        // report can be told apart from a tap that never arrived.
        com.hikari.app.data.Logs.log(
            "Home",
            "pick=" + (if (clean.isEmpty()) "all" else clean.joinToString(",")),
        )
        applySelection(clean)
        val key = if (clean.isEmpty()) "all" else clean.joinToString(",")
        val cached = homeCache[key]
        if (cached != null) {
            _rows.value = cached
            _loading.value = false
        } else {
            _rows.value = emptyList()
            _loading.value = true
        }
        viewModelScope.launch { store.setHomeProviders(clean.toSet()) }
        viewModelScope.launch { loadInternal() }
        return true
    }

    fun refreshFeed() {
        viewModelScope.launch { loadInternal(forceRefresh = true) }
    }

    private fun rowsFlowFor(
        picks: List<String>,
        saved: List<Collection>,
    ): kotlinx.coroutines.flow.Flow<List<CatalogRow>> {
        val trackerKeys = picks.filter { isTrackerKey(it) }
        val extensionIds = picks.filterNot { isCollectionKey(it) || isTrackerKey(it) }.toSet()
        suspend fun trackerRows(): List<CatalogRow> {
            val app = getApplication<Application>() as HikariApp
            return trackerKeys.flatMap { key ->
                val kind = trackerKindOf(key) ?: return@flatMap emptyList()
                TrackerLibraryRepository.load(app, kind.key).onFailure { e ->
                    com.hikari.app.data.Logs.log("Home", "tracker pick " + key + ": " + (e.message ?: "failed"))
                }.getOrDefault(emptyList()).map { shelf ->
                    CatalogRow(providerId = TRACKER_PREFIX + kind.key, providerName = kind.label, title = shelf.title, items = shelf.items, key = TRACKER_PREFIX + shelf.key, catalogId = shelf.key, type = shelf.items.firstOrNull()?.type ?: MediaType.UNKNOWN, rawType = shelf.items.firstOrNull()?.rawType ?: "anime")
                }
            }
        }
        val trackerFlow = kotlinx.coroutines.flow.flow { emit(trackerRows()) }
        // A manga pick shows that engine's own catalogue (its Popular/Latest
        // rows) instead of an empty "Couldn't load" — see [homeRowsStreamingFor].
        val allowManga = manager.providers.value.any {
            it.config.id in extensionIds && it.config.type == ProviderType.MANGA
        }
        return when {
            // No pick means "All providers" — keep the normal extension feed.
            picks.isEmpty() -> repo.homeRowsStreaming()
            trackerKeys.isNotEmpty() && extensionIds.isNotEmpty() ->
                kotlinx.coroutines.flow.merge(
                    trackerFlow,
                    repo.homeRowsStreamingFor(extensionIds, allowManga),
                )
            trackerKeys.isNotEmpty() -> trackerFlow
            extensionIds.isNotEmpty() -> repo.homeRowsStreamingFor(extensionIds, allowManga)
            else -> kotlinx.coroutines.flow.flowOf(emptyList())
        }
    }

    private suspend fun loadInternal(forceRefresh: Boolean = false) {
        loadJob?.cancel()
        val token = ++loadToken
        val picks = _selection.value
        val known = runCatching { store.collections() }.getOrDefault(emptyList())
        if (token != loadToken) {
            com.hikari.app.data.Logs.log(
                "Home",
                "load superseded before it started (pick=" +
                    (if (picks.isEmpty()) "all" else picks.joinToString(",")) + ")",
            )
            return
        }
        val kept = picks.filter { key ->
            !isCollectionKey(key) || known.any { it.id == collectionIdOf(key) }
        }
        if (kept != picks) {
            applySelection(kept)
            viewModelScope.launch { store.setHomeProviders(kept.toSet()) }
        }
        // A collection picked ON ITS OWN: Home draws its folder tiles (below),
        // not a feed, so no rows are loaded at all.
        val folderCollection = kept.singleOrNull()
            ?.takeIf { isCollectionKey(it) }
            ?.let { key -> known.firstOrNull { it.id == collectionIdOf(key) } }
        val key = if (kept.isEmpty()) "all" else kept.joinToString(",")
        // The ONE extension this pick is about, when the pick is a single
        // extension — [rows] below is then held to that extension's rows only.
        val soloPick = kept.singleOrNull()?.takeIf { !isCollectionKey(it) && !isTrackerKey(it) }
        lastLoadedCollection = folderCollection
        if (folderCollection != null) {
            // Folders are already in memory (the collections store), so the
            // folder strip paints on the first frame; there is nothing to fetch.
            _rows.value = emptyList()
            _loading.value = false
            return
        }
        val rawCached = homeCache[key] ?: withContext(Dispatchers.IO) {
            val cfgs = runCatching { manager.configs() }.getOrDefault(emptyList())
            val installedIds = if (cfgs.isNotEmpty()) cfgs.mapTo(HashSet()) { it.id } else null
            val enabledIds = if (cfgs.isNotEmpty()) cfgs.filter { it.enabled }.mapTo(HashSet()) { it.id } else null
            com.hikari.app.data.MetaCache.cachedHomeSnapshot(key, installedIds, enabledIds)?.rows
        }
        val cached = rawCached?.takeUnless { rows ->
            rows.any { r -> r.items.any { !PosterLoader.isCacheTokenValid(it.posterUrl) } }
        }
        if (rawCached != null && cached == null) {
            homeCache.remove(key)
        }
        if (cached != null) {
            homeCache[key] = cached
        }
        if (cached != null && !forceRefresh) {
            // Stale-while-revalidate: show the disk/RAM feed immediately —
            // even before extensions finish booting on cold startup — then
            // refresh quietly underneath.
            _rows.value = cached
            _loading.value = false
        } else if (cached == null) {
            if (forceRefresh) {
                _loading.value = false
            } else {
                _loading.value = true
                _rows.value = emptyList()
            }
        }
        if (manager.providers.value.isEmpty()) {
            val ready = kotlinx.coroutines.withTimeoutOrNull(20_000L) {
                manager.providers.first { it.isNotEmpty() }
            }
            if (ready == null) {
                com.hikari.app.data.Logs.log("Home", "providers never became ready — loading anyway")
            }
            if (token != loadToken) return
        }
        val work = com.hikari.app.work.BackgroundWork.begin(
            when {
                key == "all" -> "Loading Home catalogs"
                kept.size == 1 -> "Loading " + (manager.byId(kept[0])?.config?.name ?: "catalog")
                else -> "Loading " + kept.size + " sources"
            }
        ) { loadJob?.cancel() }
        loadJob = viewModelScope.launch {
            // Row key -> poster-tokenized copy, so a partial update only
            // tokenizes the rows that just arrived. MRDS/51CG catalogs carry
            // full-size base64 data: posters; the Home feed keeps hundreds alive
            // at once and OOMs on a stock heap, so each is collapsed into a tiny
            // disk-cache token ([PosterLoader.model] resolves it back to bytes).
            val tokenCache = HashMap<String, CatalogRow>()
            var latest: List<CatalogRow> = emptyList()
            val rowFlow = rowsFlowFor(kept, known)
            rowFlow.collect { incoming ->
                if (token != loadToken) return@collect
                val rows = if (soloPick == null) incoming else incoming.filter {
                    it.providerId == soloPick
                }
                if (rows.size != incoming.size) {
                    com.hikari.app.data.Logs.log(
                        "Home",
                        "pick=$soloPick dropped ${incoming.size - rows.size} row(s) that were not" +
                            " its own (from " +
                            incoming.map { it.providerName }.distinct().take(6).joinToString(",") +
                            ")",
                    )
                }
                val tokenized = withContext(Dispatchers.IO) {
                    rows.map { row ->
                        val ck = row.key.ifBlank { "${row.providerId}|${row.catalogId}|${row.title}" }
                        tokenCache.getOrPut(ck) {
                            row.copy(items = row.items.map { it.tokenizePoster() })
                        }
                    }
                }
                latest = tokenized
                if (tokenized.isEmpty()) return@collect
                if (cached == null) {
                    if (token != loadToken) return@collect
                    _rows.value = tokenized
                    _loading.value = false
                }
            }
            if (token != loadToken) {
                com.hikari.app.data.Logs.log(
                    "Home",
                    "pick=" + (if (key == "all") "all" else key) +
                        " superseded by a newer load — its rows were discarded",
                )
                return@launch
            }
            if (latest.isNotEmpty()) {
                homeCache[key] = latest
                withContext(Dispatchers.IO) {
                    com.hikari.app.data.MetaCache.putHomeSnapshot(key, latest)
                }
                _rows.value = latest
                _loading.value = false
                com.hikari.app.data.Logs.log(
                    "Home",
                    "pick=" + (if (key == "all") "all" else key) +
                        " rows=" + latest.size +
                        " from=" + latest.map { it.providerName }.distinct().take(8)
                            .joinToString(","),
                )
            } else {
                _rows.value = (homeCache[key] ?: cached).orEmpty()
                _loading.value = false
                val why = if (key.startsWith(TRACKER_PREFIX)) {
                    TrackerLibraryRepository.errors[key]
                } else null
                com.hikari.app.data.Logs.log(
                    "Home",
                    "pick=" + (if (key == "all") "all" else key) + " produced no rows" +
                        (why?.let { " — $it" } ?: ""),
                )
            }
        }
        loadJob?.invokeOnCompletion { com.hikari.app.work.BackgroundWork.end(work) }
        loadJob?.join()
    }

    private fun MediaItem.tokenizePoster(): MediaItem {
        val p = PosterLoader.tokenize(posterUrl)
        val b = PosterLoader.tokenize(backdropUrl)
        return if (p == posterUrl && b == backdropUrl) this
        else copy(posterUrl = p, backdropUrl = b)
    }

    fun refresh() {
        viewModelScope.launch { loadInternal() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(nav: NavHostController) {
    val vm: HomeViewModel = viewModel()
    val rows by vm.rows.collectAsState()
    val loading by vm.loading.collectAsState()
    val selected by vm.selectedProvider.collectAsState()
    val selection by vm.selection.collectAsState()
    val providers by vm.providers.collectAsState()
    // Every ENABLED provider is offered here, including Stremio addons whose
    // manifest declares no catalogs of its own. Those used to be filtered out
    // ("like in Stremio, they don't appear here at all"), which meant an addon
    // the user had just installed was missing from the picker, could not be
    // found by name, and left the picker without a "Stremio" chip at all — the
    // reported "I installed HdHub but there is no Stremio category and
    // searching hdHub finds nothing". Such an addon browses TMDB (see
    // com.hikari.app.data.TmdbBrowse), so it has rows to show like any other
    // extension; if TMDB is unreachable it says so in its own empty state.
    val activeProviders = providers.filter { it.config.enabled }
    var providerFilter by remember { mutableStateOf<com.hikari.app.data.ProviderType?>(null) }
    // Cloned-only view for the Select Provider sheet (see the "Cloned" chip).
    var providerClonesOnly by remember { mutableStateOf(false) }
    var providerAutoOnly by remember { mutableStateOf(false) }
    var showCrash by remember {
        mutableStateOf(HikariApp.lastCrash != null && !HikariApp.crashNoticeShown)
    }
    var showPicker by remember { mutableStateOf(false) }
    var showTranslate by remember { mutableStateOf(false) }
    // Television: the CloudStream-desktop-style provider box and profile menu,
    // opened from the top-right pills (see [TvHomeTopBar]).
    var showTvManageFeed by remember { mutableStateOf(false) }
    var showTvProfileMenu by remember { mutableStateOf(false) }
    var showSearchDialog by remember { mutableStateOf(false) }
    var showHomeSearch by rememberSaveable { mutableStateOf(false) }
    // A genre tap made while extensions are picked: WHERE should it look —
    // those extensions alone, or everything (see the genre strip call site).
    var genreScope by remember { mutableStateOf<GenreScopePick?>(null) }
    // A streaming-service tap made while extensions are picked: the same
    // scope question as a genre tap (this extension's Netflix titles, or
    // everything Netflix has).
    var companyScope by remember { mutableStateOf<CompanyScopePick?>(null) }
    var companyOverlay by remember { mutableStateOf<CompanyScopePick?>(null) }
    // The genre an in-place overlay is narrowed to ("" = no narrowing).
    var overlayGenre by rememberSaveable { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    // Cloudflare verification: when the selected extension's site is blocked
    // by a WAF check, this globe button opens the site in the WebView so the
    // user can verify once; the WebView auto-closes once the challenge passes
    // and the catalog reloads (the extension's cookie jar is now cleared).
    // The button shows for EVERY selected extension — the site URL is resolved
    // lazily on tap, off the main thread (for CS3 plugins that loads the plugin
    // dex to read its mainUrl, which can take seconds and must never block the
    // UI thread — this is why the old version hid the button whenever that
    // lookup hadn't finished or transiently failed).
    val context = LocalContext.current
    val verifyLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        vm.refresh()
    }

    val app = context.applicationContext as HikariApp
    val collectionsFlow = remember { app.store.collectionsFlow() }
    val collections by coll