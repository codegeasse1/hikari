package com.hikari.app.ui.screens

import com.hikari.app.ui.components.RevealAxis
import com.hikari.app.ui.components.scrollReveal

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
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.ui.graphics.graphicsLayer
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
import androidx.compose.ui.platform.LocalDensity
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
import com.hikari.app.tv.TvHomeTopNav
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
private fun HomeTemplateTopBar(
    template: com.hikari.app.customization.HomeUiTemplate,
    providerLabel: String,
    onPickProvider: () -> Unit,
    onSearch: () -> Unit,
    onSettings: (() -> Unit)?,
) {
    val accent = MaterialTheme.colorScheme.primary
    val heading = when (template) {
        com.hikari.app.customization.HomeUiTemplate.MAGAZINE_FEED -> "HIKARI JOURNAL"
        com.hikari.app.customization.HomeUiTemplate.CINEMA_WALL -> "WALL"
        com.hikari.app.customization.HomeUiTemplate.STREAMING_HUB -> "DISCOVER"
        com.hikari.app.customization.HomeUiTemplate.SPOTLIGHT_DECK -> "SPOTLIGHT"
        com.hikari.app.customization.HomeUiTemplate.MINIMAL_INDEX -> "INDEX"
        com.hikari.app.customization.HomeUiTemplate.BENTO_GRID -> "BENTO"
        com.hikari.app.customization.HomeUiTemplate.REEL_SCROLL -> "REELS"
        com.hikari.app.customization.HomeUiTemplate.CHANNEL_GUIDE -> "GUIDE"
        com.hikari.app.customization.HomeUiTemplate.CARD_STACK -> "STACK"
        com.hikari.app.customization.HomeUiTemplate.SPLIT_TICKER -> "TICKER"
        else -> "HIKARI"
    }
    Column(Modifier.fillMaxWidth().statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                heading,
                style = if (template == com.hikari.app.customization.HomeUiTemplate.MAGAZINE_FEED)
                    MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
            Box(
                Modifier.clip(RoundedCornerShape(if (template == com.hikari.app.customization.HomeUiTemplate.CINEMA_WALL) 6.dp else 50.dp))
                    .background(accent.copy(alpha = 0.16f))
                    .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(if (template == com.hikari.app.customization.HomeUiTemplate.CINEMA_WALL) 6.dp else 50.dp))
                    .clickable(onClick = onPickProvider)
                    .padding(horizontal = 10.dp, vertical = 5.dp),
            ) {
                Text(providerLabel, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = accent, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Box(
                Modifier.size(34.dp).clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f))
                    .clickable(onClick = onSearch),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.Search, contentDescription = tr("Search"), modifier = Modifier.size(18.dp))
            }
            if (onSettings != null) {
                Box(
                    Modifier.size(34.dp).clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f))
                        .clickable(onClick = onSettings),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.Settings, contentDescription = tr("Settings"), modifier = Modifier.size(18.dp))
                }
            }
        }
        if (template == com.hikari.app.customization.HomeUiTemplate.MAGAZINE_FEED ||
            template == com.hikari.app.customization.HomeUiTemplate.MINIMAL_INDEX
        ) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.28f))
        }
    }
}

@Composable
private fun HomeTplContinueBar(
    entries: List<com.hikari.app.data.HistoryEntry>,
    compact: Boolean,
    onClick: (com.hikari.app.data.HistoryEntry) -> Unit,
    onRemove: (com.hikari.app.data.HistoryEntry) -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    Column(Modifier.fillMaxWidth().padding(top = 10.dp)) {
        Text(
            tr("Continue"),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = accent,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(entries.take(10), key = { "tpl-cw-${it.uniqueKey}" }) { h ->
                val frac = if (h.durationMs > 0L) (h.positionMs.toFloat() / h.durationMs.toFloat()).coerceIn(0f, 1f) else 0f
                if (compact) {
                    Row(
                        Modifier.width(190.dp).clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                            .clickable { onClick(h) }
                            .padding(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(Modifier.size(34.dp, 46.dp).clip(RoundedCornerShape(6.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh)) {
                            if (!h.posterUrl.isNullOrBlank()) {
                                AsyncImage(model = h.posterUrl, contentDescription = h.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                            }
                        }
                        Column(Modifier.weight(1f)) {
                            Text(h.title, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Box(Modifier.padding(top = 4.dp).fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)).background(Color.White.copy(alpha = 0.16f))) {
                                Box(Modifier.fillMaxWidth(frac.coerceAtLeast(0.08f)).fillMaxHeight().background(accent))
                            }
                        }
                        Box(
                            Modifier.size(22.dp).clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.52f))
                                .clickable { onRemove(h) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = tr("Remove"), tint = Color.White, modifier = Modifier.size(13.dp))
                        }
                    }
                } else {
                    Column(Modifier.width(156.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)).clickable { onClick(h) }) {
                        Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f).background(MaterialTheme.colorScheme.surfaceContainerHigh)) {
                            if (!h.posterUrl.isNullOrBlank()) {
                                AsyncImage(model = h.posterUrl, contentDescription = h.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                            }
                            Box(
                                Modifier.align(Alignment.TopEnd).padding(5.dp).size(22.dp).clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.62f))
                                    .clickable { onRemove(h) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = tr("Remove"), tint = Color.White, modifier = Modifier.size(13.dp))
                            }
                            Box(Modifier.align(Alignment.BottomStart).fillMaxWidth(frac.coerceAtLeast(0.08f)).height(3.dp).background(accent))
                        }
                        Text(h.title, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(8.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeWidescreenRail(items: List<MediaItem>, onClick: (MediaItem) -> Unit) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(items.distinctBy { it.uniqueId }, key = { "wide-${it.uniqueId}" }) { item ->
            Box(
                Modifier.width(210.dp).aspectRatio(16f / 9f).scrollReveal(RevealAxis.Horizontal).clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh).clickable { onClick(item) },
            ) {
                AsyncImage(model = Artwork.tvHeroModel(item).first ?: Artwork.model(item), contentDescription = item.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.45f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.85f))))
                Text(
                    item.title,
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.align(Alignment.BottomStart).padding(10.dp),
                )
            }
        }
    }
}

@Composable
private fun HomeFeaturePairCard(item: MediaItem, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(
        modifier.clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
            .clickable(onClick = onClick),
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(16f / 10f).background(MaterialTheme.colorScheme.surfaceContainerHigh)) {
            AsyncImage(model = Artwork.tvHeroModel(item).first ?: Artwork.model(item), contentDescription = item.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        }
        Column(Modifier.padding(10.dp)) {
            Text(item.title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val meta = listOfNotNull(item.year?.toString(), item.rating?.takeIf { it > 0 }?.let { "★ %.1f".format(it) }).joinToString(" · ")
            if (meta.isNotEmpty()) Text(meta, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}

@Composable
private fun HomeTplSectionHeader(title: String, subtitle: String, onShowAll: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 12.dp, top = 16.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (subtitle.isNotBlank()) {
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
        }
        Text(
            tr("Show all"),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.clip(RoundedCornerShape(50)).clickable(onClick = onShowAll).padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun HomeMagazineCard(item: MediaItem, isLead: Boolean, onClick: () -> Unit, onPlay: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
            .clickable(onClick = onClick),
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(if (isLead) 16f / 9.5f else 16f / 8.5f).background(MaterialTheme.colorScheme.surfaceContainerHigh)) {
            AsyncImage(
                model = Artwork.tvHeroModel(item).first ?: Artwork.model(item),
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f)))))
            Column(Modifier.align(Alignment.BottomStart).padding(14.dp)) {
                val meta = listOfNotNull(item.year?.toString(), item.rating?.takeIf { it > 0 }?.let { "★ %.1f".format(it) }).joinToString(" · ")
                if (meta.isNotEmpty()) {
                    Text(meta, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                }
                Text(
                    item.title,
                    style = if (isLead) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                item.overview?.takeIf { it.isNotBlank() } ?: item.rawType?.uppercase().orEmpty().ifBlank { "FEATURED" },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(10.dp))
            Box(
                Modifier.clip(RoundedCornerShape(50)).background(MaterialTheme.colorScheme.primary)
                    .clickable(onClick = onPlay).padding(horizontal = 14.dp, vertical = 7.dp),
            ) {
                Text(tr("Play"), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun HomeCinemaWallTile(item: MediaItem, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier.aspectRatio(2f / 3f).clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh).clickable(onClick = onClick),
    ) {
        AsyncImage(model = Artwork.model(item), contentDescription = item.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.55f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.85f))))
        item.rating?.takeIf { it > 0.0 }?.let { r ->
            Box(
                Modifier.align(Alignment.TopEnd).padding(5.dp).clip(RoundedCornerShape(6.dp))
                    .background(Color.Black.copy(alpha = 0.68f)).padding(horizontal = 5.dp, vertical = 2.dp),
            ) {
                Text("%.1f".format(r), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFFD54F))
            }
        }
        Text(
            item.title,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.align(Alignment.BottomStart).padding(6.dp),
        )
    }
}

@Composable
private fun HomeRankedCard(rank: Int, item: MediaItem, onClick: () -> Unit) {
    Row(Modifier.clickable(onClick = onClick), verticalAlignment = Alignment.Bottom) {
        Text(
            "$rank",
            fontSize = 46.sp,
            fontWeight = FontWeight.Black,
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.88f),
            modifier = Modifier.padding(end = 2.dp),
        )
        Box(Modifier.width(106.dp).aspectRatio(2f / 3f).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh)) {
            AsyncImage(model = Artwork.model(item), contentDescription = item.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        }
    }
}

@Composable
private fun HomeCompactDeckRow(items: List<MediaItem>, onClick: (MediaItem) -> Unit) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(items.distinctBy { it.uniqueId }, key = { "deck-${it.uniqueId}" }) { item ->
            Column(Modifier.width(110.dp).scrollReveal(RevealAxis.Horizontal).clickable { onClick(item) }) {
                Box(Modifier.fillMaxWidth().aspectRatio(2f / 3f).clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh)) {
                    AsyncImage(model = Artwork.model(item), contentDescription = item.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                }
                Text(
                    item.title,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 2,
                    minLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun HomeSpotlightSplitCard(item: MediaItem, onClick: () -> Unit, onPlay: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f), RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(104.dp).aspectRatio(2f / 3f).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh)) {
            AsyncImage(model = Artwork.model(item), contentDescription = item.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(item.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            val meta = listOfNotNull(item.year?.toString(), item.rating?.takeIf { it > 0 }?.let { "★ %.1f".format(it) }).joinToString(" · ")
            if (meta.isNotEmpty()) Text(meta, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            item.overview?.takeIf { it.isNotBlank() }?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 3, overflow = TextOverflow.Ellipsis)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                Box(
                    Modifier.clip(RoundedCornerShape(50)).background(MaterialTheme.colorScheme.primary)
                        .clickable(onClick = onPlay).padding(horizontal = 14.dp, vertical = 7.dp),
                ) { Text(tr("Play"), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold) }
                Box(
                    Modifier.clip(RoundedCornerShape(50)).border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f), RoundedCornerShape(50))
                        .clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 7.dp),
                ) { Text(tr("Details"), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold) }
            }
        }
    }
}

@Composable
private fun HomeMinimalIndexRow(num: Int, item: MediaItem, showDivider: Boolean, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Row(
            Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                "%02d".format(num),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.78f),
                modifier = Modifier.width(24.dp),
            )
            Box(Modifier.width(72.dp).aspectRatio(16f / 10f).clip(RoundedCornerShape(8.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh)) {
                AsyncImage(
                    model = Artwork.tvHeroModel(item).first ?: Artwork.model(item),
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Column(Modifier.weight(1f)) {
                Text(item.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val meta = listOfNotNull(item.year?.toString(), item.rawType?.uppercase()?.takeIf { it.isNotBlank() }, item.rating?.takeIf { it > 0 }?.let { "★ %.1f".format(it) }).joinToString(" · ")
                if (meta.isNotEmpty()) Text(meta, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
        }
        if (showDivider) androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.14f))
    }
}

@Composable
private fun HomeBentoPosterTile(
    item: MediaItem,
    modifier: Modifier = Modifier,
    big: Boolean = false,
    onClick: () -> Unit,
) {
    Box(
        modifier.clip(RoundedCornerShape(if (big) 16.dp else 12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable(onClick = onClick),
    ) {
        AsyncImage(
            model = if (big) Artwork.tvHeroModel(item).first ?: Artwork.model(item) else Artwork.model(item),
            contentDescription = item.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.42f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.88f))))
        item.rating?.takeIf { it > 0.0 }?.let { r ->
            Box(
                Modifier.align(Alignment.TopEnd).padding(5.dp).clip(RoundedCornerShape(6.dp))
                    .background(Color.Black.copy(alpha = 0.65f)).padding(horizontal = 5.dp, vertical = 2.dp),
            ) { Text("%.1f".format(r), fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFFD54F)) }
        }
        if (big) {
            Column(Modifier.align(Alignment.BottomStart).padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                val meta = listOfNotNull(item.year?.toString(), item.rawType?.uppercase()?.takeIf { it.isNotBlank() }).joinToString(" · ")
                if (meta.isNotEmpty()) Text(meta, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                Text(item.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
                item.overview?.takeIf { it.isNotBlank() }?.let {
                    Text(it, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.72f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        } else {
            Text(
                item.title,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                maxLines = 2,
                minLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.align(Alignment.BottomStart).padding(6.dp),
            )
        }
    }
}

@Composable
private fun HomeReelCard(
    item: MediaItem,
    reelNumber: Int,
    onClick: () -> Unit,
    onPlay: () -> Unit,
) {
    Box(
        Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp)
            .aspectRatio(3f / 4f)
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable(onClick = onClick),
    ) {
        AsyncImage(
            model = Artwork.tvHeroModel(item).first ?: Artwork.model(item),
            contentDescription = item.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Color.Black.copy(alpha = 0.25f), 0.45f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.92f))))
        Box(
            Modifier.align(Alignment.TopStart).padding(12.dp).clip(RoundedCornerShape(50))
                .background(Color.Black.copy(alpha = 0.55f)).padding(horizontal = 10.dp, vertical = 5.dp),
        ) {
            Text("REEL %02d".format(reelNumber), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black, color = Color.White)
        }
        item.rating?.takeIf { it > 0.0 }?.let { r ->
            Box(
                Modifier.align(Alignment.TopEnd).padding(12.dp).clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.primary).padding(horizontal = 9.dp, vertical = 4.dp),
            ) { Text("★ %.1f".format(r), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimary) }
        }
        Column(
            Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            val meta = listOfNotNull(item.year?.toString(), item.rawType?.uppercase()?.takeIf { it.isNotBlank() }).joinToString(" · ")
            if (meta.isNotEmpty()) Text(meta, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text(item.title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
            item.overview?.takeIf { it.isNotBlank() }?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.78f), maxLines = 3, overflow = TextOverflow.Ellipsis)
            }
            Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.clip(RoundedCornerShape(50)).background(MaterialTheme.colorScheme.primary)
                        .clickable(onClick = onPlay).padding(horizontal = 16.dp, vertical = 9.dp),
                ) { Text(tr("Play"), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold) }
                Box(
                    Modifier.clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.16f))
                        .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(50))
                        .clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 9.dp),
                ) { Text(tr("Details"), style = MaterialTheme.typography.labelMedium, color = Color.White, fontWeight = FontWeight.SemiBold) }
            }
        }
    }
}

@Composable
private fun HomeGuideCell(item: MediaItem, slotLabel: String, onClick: () -> Unit) {
    Column(
        Modifier.width(150.dp).clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f))
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.18f), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(16f / 10f).clip(RoundedCornerShape(8.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh)) {
            AsyncImage(
                model = Artwork.tvHeroModel(item).first ?: Artwork.model(item),
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                Modifier.align(Alignment.TopStart).padding(4.dp).clip(RoundedCornerShape(4.dp))
                    .background(Color.Black.copy(alpha = 0.72f)).padding(horizontal = 5.dp, vertical = 2.dp),
            ) { Text(slotLabel, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.White) }
        }
        Text(item.title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, maxLines = 2, minLines = 2, overflow = TextOverflow.Ellipsis)
        val meta = listOfNotNull(item.year?.toString(), item.rating?.takeIf { it > 0 }?.let { "★ %.1f".format(it) }).joinToString(" · ")
        Text(meta.ifBlank { " " }, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, minLines = 1)
    }
}

@Composable
private fun HomeStackCard(
    item: MediaItem,
    depth: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = MaterialTheme.colorScheme.primary
    val offX by animateDpAsState((depth * 26).dp, tween(220), label = "stackX")
    val offY by animateDpAsState((depth * 7).dp, tween(220), label = "stackY")
    Box(
        modifier.offset(x = offX, y = offY)
            .width(176.dp)
            .fillMaxHeight(0.92f)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .border(1.dp, if (depth == 0) accent.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
    ) {
        AsyncImage(
            model = Artwork.model(item),
            contentDescription = item.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.5f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.9f))))
        Column(Modifier.align(Alignment.BottomStart).padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(item.title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 2, minLines = 2, overflow = TextOverflow.Ellipsis)
            item.year?.let { Text(it.toString(), style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.68f)) }
        }
        if (depth == 0) {
            Box(
                Modifier.align(Alignment.TopEnd).padding(8.dp).size(28.dp).clip(CircleShape).background(accent),
                contentAlignment = Alignment.Center,
            ) {
                Text("▶", fontSize = 11.sp, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onPrimary)
            }
        }
    }
}

@Composable
private fun HomeCardStackDeck(
    deck: List<MediaItem>,
    onOpen: (MediaItem) -> Unit,
) {
    if (deck.isEmpty()) return
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val thresholdPx = with(density) { 72.dp.toPx() }
    val offscreenPx = with(density) { 560.dp.toPx() }
    var top by remember(deck) { mutableStateOf(0) }
    var dismissing by remember(deck) { mutableStateOf(false) }
    val dragX = remember { Animatable(0f) }
    val ordered = deck.indices.map { deck[(top + it) % deck.size] }
    Box(
        Modifier
            .fillMaxWidth()
            .height(238.dp)
            .pointerInput(deck, top) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (dismissing) return@detectHorizontalDragGestures
                        val dx = dragX.value
                        val dismiss = kotlin.math.abs(dx) > thresholdPx
                        if (dismiss && deck.size > 1) {
                            dismissing = true
                            scope.launch {
                                val targetX = if (dx > 0f) offscreenPx else -offscreenPx
                                dragX.animateTo(targetX, tween(210))
                                top = (top + 1) % deck.size
                                dragX.snapTo(0f)
                                dismissing = false
                            }
                        } else {
                            scope.launch {
                                dragX.animateTo(0f, spring())
                            }
                        }
                    },
                    onDragCancel = {
                        if (dismissing) return@detectHorizontalDragGestures
                        scope.launch {
                            dragX.animateTo(0f, spring())
                        }
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        if (dismissing) return@detectHorizontalDragGestures
                        change.consume()
                        scope.launch {
                            dragX.snapTo((dragX.value + dragAmount).coerceIn(-offscreenPx, offscreenPx))
                        }
                    },
                )
            },
    ) {
        // Draw back cards first so the top card is always on top.
        ordered.asReversed().forEach { item ->
            val depth = ordered.indexOf(item)
            val isTop = depth == 0
            HomeStackCard(
                item = item,
                depth = depth,
                onClick = { onOpen(item) },
                modifier = if (isTop) {
                    Modifier.graphicsLayer {
                        translationX = dragX.value
                        rotationZ = (dragX.value / 50f).coerceIn(-12f, 12f)
                    }
                } else Modifier,
            )
        }
    }
}

private fun isReadMediaItem(item: MediaItem): Boolean {
    if (item.rawType == "manga" || item.rawType == "novel") return true
    if (item.providerId.startsWith("uni|")) {
        val cfg = runCatching {
            com.hikari.app.HikariApp.instance.providers.byId(item.providerId)?.config
        }.getOrNull()
        if (cfg != null && com.hikari.app.providers.UniversalScraper.isUniversalRead(cfg)) return true
        val lowerId = item.id.lowercase()
        if (lowerId.contains("/manga/") || lowerId.contains("/manhwa/") || lowerId.contains("/manhua/") ||
            lowerId.contains("/comic/") || Regex("""comix\.[a-z]+/title/""").containsMatchIn(lowerId)
        ) return true
    }
    return false
}

@Composable
fun HomeScreen(nav: NavHostController) {
    val vm: HomeViewModel = viewModel()
    val rawRows by vm.rows.collectAsState()
    val trVersion by com.hikari.app.data.Translator.version.collectAsState()
    val rows = remember(rawRows, trVersion) {
        val enabled = com.hikari.app.data.Translator.enabledIds()
        if (enabled.isEmpty()) rawRows
        else rawRows.map { row ->
            val pid = row.providerId
            if (pid !in enabled || com.hikari.app.data.Translator.isMangaProvider(pid)) row
            else {
                val rTitle = com.hikari.app.data.Translator.cachedOrRaw(pid, row.title)
                val rItems = row.items.map { it ->
                    val t = com.hikari.app.data.Translator.cachedOrRaw(it.providerId, it.title)
                    if (t != it.title) it.copy(title = t) else it
                }
                if (rTitle == row.title && rItems == row.items) row
                else row.copy(title = rTitle, items = rItems)
            }
        }
    }
    LaunchedEffect(rawRows, trVersion) {
        val enabled = com.hikari.app.data.Translator.enabledIds()
        if (enabled.isEmpty()) return@LaunchedEffect
        val byPid = HashMap<String, MutableList<String>>()
        for (row in rawRows) {
            val pid = row.providerId
            if (pid in enabled && !com.hikari.app.data.Translator.isMangaProvider(pid)) {
                byPid.getOrPut(pid) { ArrayList() }.add(row.title)
            }
            for (it in row.items) {
                if (it.providerId in enabled && !com.hikari.app.data.Translator.isMangaProvider(it.providerId)) {
                    byPid.getOrPut(it.providerId) { ArrayList() }.add(it.title)
                }
            }
        }
        byPid.forEach { (pid, texts) -> com.hikari.app.data.Translator.ensureTranslated(pid, texts) }
    }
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
    val collections by collectionsFlow.collectAsState(initial = emptyList())
    // Television top-right pills: the profile list + active id for the profile
    // pill menu, and the favourites for the hero's bookmark toggle.
    // [Profiles.all] is a stable object-level flow (same as in ProfilesScreen),
    // so it needs no remember; the store flows below do (see historyFlow).
    val profiles by Profiles.all.collectAsState()
    val activeProfileId by Profiles.activeId.collectAsState()
    val favoritesFlow = remember { app.store.favoritesFlow() }
    val favorites by favoritesFlow.collectAsState(initial = emptyList())
    val favoriteIds = remember(favorites) { favorites.map { it.uniqueId }.toSet() }
    val reposFlow = remember { app.store.reposFlow() }
    val repos by reposFlow.collectAsState(initial = emptyList())
    val repoNameByProvider = remember(providers, repos) {
        RepoProvenance.nameMap(providers.map { it.config }, repos)
    }
    val selectedCollection = collections.firstOrNull { selected == "$COLLECTION_PREFIX${it.id}" }
    val pickedCollections = selection
        .filter { it.startsWith(COLLECTION_PREFIX) }
        .mapNotNull { key -> collections.firstOrNull { it.id == key.removePrefix(COLLECTION_PREFIX) } }
    val pinnedCollections = if (selection.isEmpty()) collections.filter { it.pinToTop } else emptyList()
    val collectionFolderRows = (pickedCollections + pinnedCollections)
        .distinctBy { it.id }
        // A folder-less collection has no tiles to draw inside its row; on a pick
        // the empty state below still explains it.
        .filter { it.folders.isNotEmpty() }
    // What the empty state talks about when nothing loaded: the single pick, or
    // the first picked collection that turned out to have no folders at all.
    val emptyTalkCollection = selectedCollection
        ?: pickedCollections.firstOrNull { it.folders.isEmpty() }
    // The picker's label for the current pick: the extension's name, the
    // collection's name, or nothing (All). Several picks are counted instead.
    val selectedName = when {
        selection.size > 1 -> I18n.t("%s sources").replace("%s", selection.size.toString())
        else -> providers.firstOrNull { it.config.id == selected }?.config?.name
            ?: selectedCollection?.name
            ?: selected?.takeIf { it.startsWith(TRACKER_PREFIX) }?.let { TrackerKind.of(it.removePrefix(TRACKER_PREFIX))?.label }
    }
    val headerSelection = if (selectedCollection != null || selected?.startsWith(TRACKER_PREFIX) == true) null else selected
    val historyFlow = remember { app.store.historyFlow() }
    val hideContinueFlow = remember { app.store.hideContinueFlow() }
    val history by historyFlow.collectAsState(initial = emptyList())
    // Settings → "Continue Watching": lets the user hide the shelf entirely.
    val hideContinue by hideContinueFlow.collectAsState(initial = false)
    val heroStyleFlow = remember { app.store.heroStyleFlow() }
    val heroOverviewFlow = remember { app.store.heroOverviewFlow() }
    val heroRatingFlow = remember { app.store.heroRatingFlow() }
    val heroMetaFlow = remember { app.store.heroMetaFlow() }
    val heroStyle by heroStyleFlow.collectAsState(initial = HeroStyles.CAROUSEL)
    val heroOverview by heroOverviewFlow.collectAsState(initial = true)
    val heroRating by heroRatingFlow.collectAsState(initial = true)
    val heroMeta by heroMetaFlow.collectAsState(initial = true)
    val heroScaleFlow = remember { app.store.heroScaleFlow() }
    val heroScale by heroScaleFlow.collectAsState(initial = 100)
    val homeStudioCfg = com.hikari.app.customization.HikariCustomStore.config.collectAsState().value
    val effectiveHeroStyle = when (homeStudioCfg.homeStyle) {
        com.hikari.app.customization.HomeInterfaceStyle.SPOTLIGHT_SIMPLE -> HeroStyles.SPOTLIGHT
        com.hikari.app.customization.HomeInterfaceStyle.AURA_GLASS -> HeroStyles.IMMERSIVE2
        com.hikari.app.customization.HomeInterfaceStyle.MODERN_HUB -> HeroStyles.IMMERSIVE
        com.hikari.app.customization.HomeInterfaceStyle.CLASSIC -> HeroStyles.COMPACT
        com.hikari.app.customization.HomeInterfaceStyle.DEFAULT -> when (homeStudioCfg.carouselPreset) {
            com.hikari.app.customization.CarouselStylePreset.ANGLED_FAN -> HeroStyles.SHOWCASE
            com.hikari.app.customization.CarouselStylePreset.STACKED_DECK -> HeroStyles.SPOTLIGHT
            com.hikari.app.customization.CarouselStylePreset.FLAT_BANNER -> HeroStyles.COMPACT
            com.hikari.app.customization.CarouselStylePreset.AIR_PARALLAX -> heroStyle
        }
    }
    val studioHeightScale = (homeStudioCfg.heroHeaderHeightDp / 480f).coerceIn(0.65f, 1.45f)
    val studioBoost = if (homeStudioCfg.highlightedCarousel) 1.08f else 1f
    val finalHeroScale = if (homeStudioCfg.heroHeaderHeightDp != 520 || homeStudioCfg.highlightedCarousel) {
        (studioHeightScale * studioBoost).coerceIn(0.65f, 1.50f)
    } else {
        (heroScale.coerceIn(50, 150)) / 100f
    }
    val heroConfig = remember(effectiveHeroStyle, heroOverview, heroRating, heroMeta, finalHeroScale) {
        HeroConfig(
            style = effectiveHeroStyle,
            showOverview = heroOverview && homeStudioCfg.homeStyle != com.hikari.app.customization.HomeInterfaceStyle.CLASSIC,
            showRating = heroRating && homeStudioCfg.showRatingBadge,
            showMeta = heroMeta,
            scale = finalHeroScale,
        )
    }
    val continueLimit = when (homeStudioCfg.resumeShelfStyle) {
        com.hikari.app.customization.ResumeCardPreset.COMPACT_CHIP -> 6
        com.hikari.app.customization.ResumeCardPreset.WIDE_GLASS -> 10
        com.hikari.app.customization.ResumeCardPreset.CINEMA_CARD -> 8
        com.hikari.app.customization.ResumeCardPreset.CLASSIC_STRIP -> 12
    }
    val continueEntries = remember(history, continueLimit) {
        history.asSequence()
            .filter {
                it.positionMs >= WatchProgress.STARTED_MS &&
                    !WatchProgress.isWatched(it.positionMs, it.durationMs)
            }
            .sortedByDescending { it.watchedAt }
            .distinctBy { it.uniqueKey }
            .take(continueLimit)
            .toList()
    }
    // History only stores a poster; backdrops live on the catalog items, so map
    // them by provider + id to give the Continue cards landscape art.
    val backdropByKey = remember(rows) {
        val m = HashMap<String, String?>()
        rows.forEach { row ->
            row.items.forEach { item ->
                m["${item.providerId}|${item.type}|${item.id}"] = item.backdropUrl
            }
        }
        m
    }
    // Featured hero: the first catalog's title-artful entries (falling back to
    // its first entries when nothing carries a backdrop).
    val featuredLive = remember(rows) {
        val first = rows.firstOrNull()?.items.orEmpty()
        (first.filter { !it.backdropUrl.isNullOrBlank() }.ifEmpty { first }).take(8)
    }
    // The TV hero latches the first rows so it never flashes while shelves
    // stream in — but it must latch PER provider pick, or the header keeps
    // showing the previous extension's art after a switch (the "header image
    // is not updating" report). Keying the latch on the selection drops the
    // stale art the instant the pick changes; the new rows latch when they
    // land. Left/Right on the hero itself steps through every latched title
    // (see TvCinematicHero) — nothing is fixed to one.
    var tvHero by remember(selection) { mutableStateOf(emptyList<MediaItem>()) }
    if (TvMode.current()) {
        if (tvHero.isEmpty() && featuredLive.isNotEmpty()) tvHero = featuredLive
    } else if (tvHero.isNotEmpty()) {
        tvHero = emptyList()
    }
    val featured = if (TvMode.current()) tvHero.ifEmpty { featuredLive } else featuredLive
    LaunchedEffect(featured) {
        featured.take(8).forEach { Artwork.prefetch(it); Artwork.retryMiss(it) }
    }
    val openGlobalSearch: () -> Unit = {
        Routes.navigateTab(nav, Routes.SEARCH)
    }
    var overlayIds by rememberSaveable { mutableStateOf(emptyList<String>()) }
    val openSearch: () -> Unit = {
        when {
            selectedCollection != null -> showSearchDialog = true
            else -> {
                val ext = selection.filter { !it.startsWith(COLLECTION_PREFIX) }.toSet()
                overlayIds = ext.ifEmpty {
                    activeProviders.map { it.config.id }.toSet()
                }.toList()
                overlayGenre = ""
                if (overlayIds.isEmpty()) openGlobalSearch()
                else showHomeSearch = true
            }
        }
    }
    // One genre page: the TMDB combined film+series grid for it.
    val openTmdbGenre: (String, String, String) -> Unit = { name, genresText, keywordsText ->
        Routes.safeNavigate(
            nav,
            Routes.tmdbGridSpec(
                TmdbSpec(
                    type = TmdbSourceType.DISCOVER,
                    media = "all",
                    genresText = genresText,
                    keywords = keywordsText,
                    sort = "popularity.desc",
                    title = name,
                ).encode(),
                name,
                name,
            )
        )
    }
    // One company tap (Home's streaming row): the TMDB film+series grid for
    // that studio/streamer, same discover path as a genre grid.
    val openTmdbCompany: (String, Int) -> Unit = { name, companyId ->
        Routes.safeNavigate(
            nav,
            Routes.tmdbGridSpec(
                TmdbSpec(
                    type = TmdbSourceType.DISCOVER,
                    media = "all",
                    companies = companyId.toString(),
                    sort = "popularity.desc",
                    title = name,
                ).encode(),
                name,
                name,
            )
        )
    }
    // One provider tap (Home's streaming row): everything streaming on that
    // service, via TMDB watch providers — the correct catalogue for
    // Netflix/Disney+/Apple TV+/Prime/Hulu/Paramount+/Peacock/Crunchyroll
    // (companies only cover productions, providers cover the catalogue).
    val openTmdbProvider: (String, Int) -> Unit = { name, providerId ->
        Routes.safeNavigate(
            nav,
            Routes.tmdbGridSpec(
                TmdbSpec(
                    type = TmdbSourceType.DISCOVER,
                    media = "all",
                    providers = providerId.toString(),
                    sort = "popularity.desc",
                    title = name,
                ).encode(),
                name,
                name,
            )
        )
    }
    // One genre tap, wherever it comes from (the home strip, the Genres
    // screen): with extensions picked it asks WHERE (this extension or
    // everything), otherwise it opens the TMDB genre grid straight away.
    val onGenrePick: (String, String, String) -> Unit = { name, genresText, keywordsText ->
        val ext = selection.filter { !it.startsWith(COLLECTION_PREFIX) }.toSet()
        if (ext.isEmpty()) {
            openTmdbGenre(name, genresText, keywordsText)
        } else {
            genreScope = GenreScopePick(name, genresText, keywordsText, ext)
        }
    }
    // One streaming-service tap, from the Home row: with extensions picked
    // it asks WHERE (this extension's titles or everything), otherwise it
    // opens the TMDB provider grid straight away (company grid for HBO).
    // providerId is bundled and instant; companyId resolves in the
    // background for the "Only here" overlay match.
    val onPickCompany: (String, Int, Int) -> Unit = { name, companyId, providerId ->
        val ext = selection.filter { !it.startsWith(COLLECTION_PREFIX) }.toSet()
        if (ext.isEmpty()) {
            if (providerId > 0) openTmdbProvider(name, providerId)
            else openTmdbCompany(name, companyId)
        } else {
            companyScope = CompanyScopePick(name, companyId, ext, providerId)
        }
    }
    var showGenres by rememberSaveable { mutableStateOf(false) }
    var showAllExplore by rememberSaveable { mutableStateOf(false) }
    val openVerify: () -> Unit = {        scope.launch {
            val own = withContext(Dispatchers.IO) {
                providers.firstOrNull { it.config.id == selected }?.let { webUrlChainAsync(it) }
            }
            val url = own
            val host = own?.let {
                runCatching { java.net.URI(it).host?.lowercase() }.getOrNull()
            }
            if (url != null) {
                verifyLauncher.launch(
                    Intent(context, WebViewActivity::class.java).apply {
                        putExtra("url", url)
                        putExtra("title", host ?: selectedName ?: "site")
                        putExtra("providerId", selected)
                        putExtra("autoCloseWhenCloudflarePassed", false)
                        if (host != null) putExtra("verifyHost", host)
                    }
                )
            } else {
                Toast.makeText(
                    context,
                    I18n.t("Couldn't determine this extension's site"),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    // Settings is reachable through the bottom bar unless the user switched that
    // button off (Settings → Taskbar buttons); when it is off, Home's top bar
    // carries a gear instead so the screen can never become unreachable.
    val hiddenTabs by remember { app.store.hiddenTabsFlow() }.collectAsState(initial = emptySet())
    val openSettings: (() -> Unit)? = if (Routes.SETTINGS in hiddenTabs) {
        { Routes.safeNavigate(nav, Routes.SETTINGS) }
    } else {
        null
    }

    val uniqueRows = remember(rows) {
        rows.distinctBy { it.key.ifBlank { "${it.providerName}|${it.title}" } }
    }
    // ScrollKeeper mirror of the feed below (see ScrollKeeper): the exact key
    // of every item in Lazy order, so Back lands on the same ROW even when
    // shelves stream in differently ordered, shimmer placeholders come and go,
    // or Continue Watching changes. The order and conditions must stay the
    // same as the feed itself.
    // Television: the genre strip moves to the END of the feed (the Nuvio-style
    // Home starts straight on the first shelf), so it is one more key here.
    val tvHome = TvMode.current()
    val premHome = (isPremiumUi() || com.hikari.app.ui.theme.isExpressiveUi()) && !tvHome
    val discoveryOn by remember { app.store.discoveryRowsFlow() }.collectAsState(initial = false)
    val streamingRowOn by remember { app.store.streamingRowFlow() }.collectAsState(initial = true)
    val exploreGenresOn by remember { app.store.exploreGenresFlow() }.collectAsState(initial = true)
    // The catalogue flavour follows the picked extension: donghua houses
    // show donghua rows, anime houses anime rows, everything else the
    // normal movie/series rows. Unknown extensions fall back to normal.
    val flavour = remember(selection, providers) {
        val names = (
            providers.filter { it.config.id in selection }.map { it.config.name + " " + it.config.id } +
                selection
            ).joinToString(" ").lowercase()
        when {
            names.contains("donghua") -> HomeFlavour.DONGHUA
            names.contains("anime") || names.contains("aniyomi") || names.contains("anymex") -> HomeFlavour.ANIME
            else -> HomeFlavour.DEFAULT
        }
    }
    val feedKeys = remember(uniqueRows, continueEntries, collectionFolderRows, loading, hideContinue, rows.isEmpty(), tvHome, selected, selection, streamingRowOn, discoveryOn, exploreGenresOn) {
        buildList {
            add("home-header")
            if (!hideContinue && homeStudioCfg.showWatchlistOnHome && continueEntries.isNotEmpty()) add("continue-watching")
            // Reference-style discovery rows (streaming services + explore
            // genres): right below Continue Watching, in every phone state —
            // picks narrow through the same scope question genres use.
            if (!tvHome) {
                if (streamingRowOn) add("home-streaming")
                if (discoveryOn) add("home-discovery")
                if (exploreGenresOn) add("home-explore")
            }
            collectionFolderRows.forEach { c -> add("collection-folders|${c.id}") }
            if (loading && collectionFolderRows.isEmpty()) repeat(4) { i -> add("home-shimmer|$i") }
            uniqueRows.forEach { row -> add(row.key.ifBlank { "${row.providerName}|${row.title}" }) }
            if (rows.isEmpty() && !loading && collectionFolderRows.isEmpty()) add("home-empty")
            if (tvHome) add("tv-genres")
            if (premHome) add("home-end-spacer")
        }
    }
    val feedState = com.hikari.app.ui.components.keptListState("home", itemKeys = feedKeys)

    // ---- Television Home ----
    // Hero stays locked strictly to the featured carousel (Android-style) — moving
    // D-pad across shelves below must NEVER hijack the hero backdrop or cause lag.
    val tvFocus = remember { com.hikari.app.tv.TvHomeFocus() }
    val tvHeroList = remember(featured) { featured.take(8) }
    var tvHeroIndex by remember(selection, tvHeroList.size) { mutableStateOf(0) }
    val safeHeroIndex = if (tvHeroList.isNotEmpty()) tvHeroIndex.coerceIn(tvHeroList.indices) else 0
    val heroFeaturedItem = tvHeroList.getOrNull(safeHeroIndex) ?: featured.firstOrNull()
    // Auto-advance TV Home hero carousel every 2 seconds (resets on manual Left/Right).
    LaunchedEffect(selection, tvHeroList.size, safeHeroIndex, tvHome) {
        if (tvHome && tvHeroList.size > 1) {
            kotlinx.coroutines.delay(2_000L)
            tvHeroIndex = (safeHeroIndex + 1) % tvHeroList.size
        }
    }
    LaunchedEffect(selection) { tvFocus.item = null }
    val tvShown = com.hikari.app.tv.rememberTvSettled(
        item = heroFeaturedItem,
        resetKey = selection,
    )
    // No forced full-screen backdrop switch or animateScrollToItem jitter on card focus.
    val tvOnFocus: (String, MediaItem) -> Unit = { _, _ -> }

    Box(Modifier.fillMaxSize()) {
        if (TvMode.current()) {
            com.hikari.app.tv.TvHomeBackdropLayer(item = tvShown)
        }
        val activeHomeTpl = if (!tvHome && homeStudioCfg.studioHubEnabled) {
            homeStudioCfg.homeUiTemplate
        } else com.hikari.app.customization.HomeUiTemplate.CLASSIC
        val tplProviderLabel = selectedName ?: tr("All")
        val feedContent: androidx.compose.foundation.lazy.LazyListScope.() -> Unit = {
            if (!tvHome && activeHomeTpl != com.hikari.app.customization.HomeUiTemplate.CLASSIC) {
                val openMedia: (MediaItem) -> Unit = { item ->
                    Routes.safeNavigate(
                        nav,
                        if (isReadMediaItem(item)) Routes.mangaRoute(item.providerId, item.id, item.title, item.posterUrl)
                        else Routes.detail(item.providerId, item.type, item.id, item.title, item.posterUrl, item.rawType),
                    )
                }
                val playMedia: (MediaItem) -> Unit = { item ->
                    Routes.safeNavigate(
                        nav,
                        if (isReadMediaItem(item)) Routes.mangaRoute(item.providerId, item.id, item.title, item.posterUrl)
                        else Routes.detail(item.providerId, item.type, item.id, item.title, item.posterUrl, item.rawType, autoplay = true),
                    )
                }
                val openHistory: (com.hikari.app.data.HistoryEntry) -> Unit = { h ->
                    Routes.safeNavigate(
                        nav,
                        Routes.detail(h.providerId, h.type, h.mediaId, h.title, h.posterUrl, "", episodeId = h.episodeId, startPositionMs = h.positionMs),
                    )
                }
                val removeHistory: (com.hikari.app.data.HistoryEntry) -> Unit = { h ->
                    scope.launch { runCatching { app.store.removeHistory(h.uniqueKey) } }
                }
                val openRowAll: (CatalogRow) -> Unit = { row ->
                    val cid = if (row.key.startsWith("coll|")) selectedCollection?.id ?: row.key.split('|').getOrNull(1) else null
                    if (cid != null) Routes.safeNavigate(nav, Routes.collectionGrid(cid))
                    else Routes.safeNavigate(nav, Routes.catalog(row.providerId, row.catalogId, row.title, row.providerName, row.type, row.rawType))
                }
                // ── Unique Top Bar per full-page Home template ──
                item(key = "home-tpl-topbar") {
                    HomeTemplateTopBar(
                        template = activeHomeTpl,
                        providerLabel = tplProviderLabel,
                        onPickProvider = { showPicker = true },
                        onSearch = openSearch,
                        onSettings = openSettings,
                    )
                }

                // Every full-page Home layout opens with the same real,
                // swipeable featured HeroBanner as the normal Home screen —
                // never a frozen single image.
                if (featured.isNotEmpty()) {
                    item(key = "home-tpl-hero") {
                        HeroBanner(
                            items = featured,
                            onClick = openMedia,
                            onPlay = { item -> playMedia(item) },
                            isFavorite = { item -> item.uniqueId in favoriteIds },
                            onToggleFavorite = { item ->
                                scope.launch {
                                    runCatching {
                                        if (item.uniqueId in favoriteIds) {
                                            app.store.removeFavorite(item.uniqueId)
                                        } else {
                                            app.store.addFavorite(item)
                                        }
                                    }
                                }
                            },
                            config = heroConfig,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                if (loading && uniqueRows.isEmpty()) {
                    items(4) { ShimmerRow() }
                }

                // ── Full top-to-bottom body per template (ZERO old Home UI!) ──
                when (activeHomeTpl) {
                    com.hikari.app.customization.HomeUiTemplate.MAGAZINE_FEED -> {
                        if (!hideContinue && continueEntries.isNotEmpty()) {
                            item(key = "mag-cw") {
                                HomeTplContinueBar(continueEntries, compact = false, onClick = openHistory, onRemove = removeHistory)
                            }
                        }
                        uniqueRows.forEachIndexed { rIdx, row ->
                            item(key = "mag-hdr-$rIdx-${row.title}") {
                                HomeTplSectionHeader(row.title, row.providerName, onShowAll = { openRowAll(row) })
                            }
                            if (rIdx % 2 == 0) {
                                row.items.distinctBy { it.uniqueId }.take(4).forEachIndexed { iIdx, itm ->
                                    item(key = "mag-card-$rIdx-$iIdx-${itm.uniqueId}") {
                                        HomeMagazineCard(itm, isLead = false, onClick = { openMedia(itm) }, onPlay = { playMedia(itm) })
                                    }
                                }
                            } else {
                                item(key = "mag-wide-$rIdx-${row.title}") {
                                    HomeWidescreenRail(row.items, onClick = openMedia)
                                }
                            }
                        }
                    }
                    com.hikari.app.customization.HomeUiTemplate.CINEMA_WALL -> {
                        item(key = "wall-pills") {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                items(uniqueRows.size) { idx ->
                                    val r = uniqueRows[idx]
                                    Box(
                                        Modifier.clip(RoundedCornerShape(8.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
                                            .clickable { openRowAll(r) }
                                            .padding(horizontal = 12.dp, vertical = 6.dp),
                                    ) { Text(r.title, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, maxLines = 1) }
                                }
                            }
                        }
                        if (!hideContinue && continueEntries.isNotEmpty()) {
                            item(key = "wall-cw") {
                                HomeTplContinueBar(continueEntries, compact = true, onClick = openHistory, onRemove = removeHistory)
                            }
                        }
                        uniqueRows.forEachIndexed { rIdx, row ->
                            item(key = "wall-hdr-$rIdx-${row.title}") {
                                HomeTplSectionHeader(row.title, row.providerName, onShowAll = { openRowAll(row) })
                            }
                            row.items.distinctBy { it.uniqueId }.chunked(3).forEachIndexed { cIdx, chunk ->
                                item(key = "wall-r-$rIdx-$cIdx") {
                                    Row(
                                        Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 3.dp),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        chunk.forEach { itm ->
                                            HomeCinemaWallTile(itm, Modifier.weight(1f)) { openMedia(itm) }
                                        }
                                        repeat(3 - chunk.size) { Spacer(Modifier.weight(1f)) }
                                    }
                                }
                            }
                        }
                    }
                    com.hikari.app.customization.HomeUiTemplate.STREAMING_HUB -> {
                        item(key = "hub-cats") {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                items(uniqueRows.size) { idx ->
                                    val r = uniqueRows[idx]
                                    Box(
                                        Modifier.clip(RoundedCornerShape(50))
                                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f))
                                            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f), RoundedCornerShape(50))
                                            .clickable { openRowAll(r) }
                                            .padding(horizontal = 14.dp, vertical = 7.dp),
                                    ) { Text(r.title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, maxLines = 1) }
                                }
                            }
                        }
                        val topRow = uniqueRows.firstOrNull()
                        if (topRow != null) {
                            item(key = "hub-top10") {
                                Column {
                                    HomeTplSectionHeader("Top 10 · ${topRow.title}", topRow.providerName, onShowAll = { openRowAll(topRow) })
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        itemsIndexed(topRow.items.take(10), key = { idx, m -> "top10-$idx-${m.uniqueId}" }) { idx, m ->
                                            HomeRankedCard(idx + 1, m) { openMedia(m) }
                                        }
                                    }
                                }
                            }
                        }
                        if (!hideContinue && continueEntries.isNotEmpty()) {
                            item(key = "hub-cw") {
                                HomeTplContinueBar(continueEntries, compact = false, onClick = openHistory, onRemove = removeHistory)
                            }
                        }
                        uniqueRows.drop(1).forEachIndexed { rIdx, row ->
                            item(key = "hub-row-$rIdx-${row.title}") {
                                Column {
                                    HomeTplSectionHeader(row.title, row.providerName, onShowAll = { openRowAll(row) })
                                    HomeWidescreenRail(row.items, onClick = openMedia)
                                }
                            }
                        }
                    }
                    com.hikari.app.customization.HomeUiTemplate.SPOTLIGHT_DECK -> {
                        if (!hideContinue && continueEntries.isNotEmpty()) {
                            item(key = "spot-cw") {
                                HomeTplContinueBar(continueEntries, compact = true, onClick = openHistory, onRemove = removeHistory)
                            }
                        }
                        uniqueRows.forEachIndexed { rIdx, row ->
                            item(key = "spot-hdr-$rIdx-${row.title}") {
                                HomeTplSectionHeader(row.title, row.providerName, onShowAll = { openRowAll(row) })
                            }
                            if (rIdx % 2 == 0) {
                                row.items.distinctBy { it.uniqueId }.take(4).chunked(2).forEachIndexed { cIdx, pair ->
                                    item(key = "spot-pair-$rIdx-$cIdx") {
                                        Row(
                                            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 5.dp),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            pair.forEach { itm ->
                                                HomeFeaturePairCard(itm, Modifier.weight(1f)) { openMedia(itm) }
                                            }
                                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                                        }
                                    }
                                }
                            } else {
                                item(key = "spot-deck-$rIdx-${row.title}") {
                                    HomeCompactDeckRow(row.items, onClick = openMedia)
                                }
                            }
                        }
                    }
                    com.hikari.app.customization.HomeUiTemplate.MINIMAL_INDEX -> {
                        if (!hideContinue && continueEntries.isNotEmpty()) {
                            item(key = "min-cw") {
                                HomeTplContinueBar(continueEntries, compact = true, onClick = openHistory, onRemove = removeHistory)
                            }
                        }
                        uniqueRows.forEachIndexed { rIdx, row ->
                            item(key = "min-hdr-$rIdx-${row.title}") {
                                HomeTplSectionHeader(row.title, row.providerName, onShowAll = { openRowAll(row) })
                            }
                            row.items.distinctBy { it.uniqueId }.take(10).forEachIndexed { iIdx, itm ->
                                item(key = "min-item-$rIdx-$iIdx-${itm.uniqueId}") {
                                    HomeMinimalIndexRow(iIdx + 1, itm, showDivider = iIdx < minOf(9, row.items.lastIndex)) { openMedia(itm) }
                                }
                            }
                        }
                    }
                    com.hikari.app.customization.HomeUiTemplate.BENTO_GRID -> {
                        if (!hideContinue && continueEntries.isNotEmpty()) {
                            item(key = "bento-cw") {
                                HomeTplContinueBar(continueEntries, compact = true, onClick = openHistory, onRemove = removeHistory)
                            }
                        }
                        uniqueRows.forEachIndexed { rIdx, row ->
                            item(key = "bento-hdr-$rIdx-${row.title}") {
                                HomeTplSectionHeader(row.title, row.providerName, onShowAll = { openRowAll(row) })
                            }
                            row.items.distinctBy { it.uniqueId }.take(9).chunked(5).forEachIndexed { cIdx, chunk ->
                                item(key = "bento-mosaic-$rIdx-$cIdx") {
                                    Column(
                                        Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        if (chunk.size >= 3) {
                                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                HomeBentoPosterTile(chunk[0], Modifier.weight(1.5f).aspectRatio(0.95f), big = true) { openMedia(chunk[0]) }
                                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    HomeBentoPosterTile(chunk[1], Modifier.fillMaxWidth().aspectRatio(1.15f)) { openMedia(chunk[1]) }
                                                    HomeBentoPosterTile(chunk[2], Modifier.fillMaxWidth().aspectRatio(1.15f)) { openMedia(chunk[2]) }
                                                }
                                            }
                                            if (chunk.size > 3) {
                                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    chunk.drop(3).forEach { itm ->
                                                        HomeBentoPosterTile(itm, Modifier.weight(1f).aspectRatio(1.75f)) { openMedia(itm) }
                                                    }
                                                    if (chunk.size - 3 == 1) Spacer(Modifier.weight(1f))
                                                }
                                            }
                                        } else {
                                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                chunk.forEach { itm ->
                                                    HomeBentoPosterTile(itm, Modifier.weight(1f).aspectRatio(0.82f)) { openMedia(itm) }
                                                }
                                                repeat(3 - chunk.size) { Spacer(Modifier.weight(1f)) }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    com.hikari.app.customization.HomeUiTemplate.REEL_SCROLL -> {
                        if (!hideContinue && continueEntries.isNotEmpty()) {
                            item(key = "reel-cw") {
                                HomeTplContinueBar(continueEntries, compact = true, onClick = openHistory, onRemove = removeHistory)
                            }
                        }
                        uniqueRows.forEachIndexed { rIdx, row ->
                            item(key = "reel-hdr-$rIdx-${row.title}") {
                                Row(
                                    Modifier.fillMaxWidth().padding(start = 16.dp, end = 12.dp, top = 16.dp, bottom = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text("REEL SET %02d".format(rIdx + 1), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
                                        Text(row.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    Text(
                                        tr("Show all"),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.clip(RoundedCornerShape(50)).clickable { openRowAll(row) }.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                            }
                            row.items.distinctBy { it.uniqueId }.take(3).forEachIndexed { iIdx, itm ->
                                item(key = "reel-card-$rIdx-$iIdx-${itm.uniqueId}") {
                                    HomeReelCard(itm, iIdx + 1, onClick = { openMedia(itm) }, onPlay = { playMedia(itm) })
                                }
                            }
                        }
                    }
                    com.hikari.app.customization.HomeUiTemplate.CHANNEL_GUIDE -> {
                        item(key = "guide-ticks") {
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Box(Modifier.width(48.dp).clip(RoundedCornerShape(6.dp)).background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)).padding(vertical = 4.dp), contentAlignment = Alignment.Center) {
                                    Text(tr("TIME"), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
                                }
                                listOf("NOW", "+1H", "+2H", "+3H").forEachIndexed { i, lbl ->
                                    Box(
                                        Modifier.weight(1f).clip(RoundedCornerShape(6.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (i == 0) 0.78f else 0.38f))
                                            .padding(vertical = 4.dp),
                                        contentAlignment = Alignment.Center,
                                    ) { Text(lbl, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                                }
                            }
                        }
                        if (!hideContinue && continueEntries.isNotEmpty()) {
                            item(key = "guide-cw") {
                                HomeTplContinueBar(continueEntries, compact = true, onClick = openHistory, onRemove = removeHistory)
                            }
                        }
                        uniqueRows.forEachIndexed { rIdx, row ->
                            item(key = "guide-hdr-$rIdx-${row.title}") {
                                HomeTplSectionHeader(row.title, row.providerName, onShowAll = { openRowAll(row) })
                            }
                            item(key = "guide-row-$rIdx-${row.title}") {
                                Row(
                                    Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    Column(
                                        Modifier.width(48.dp).clip(RoundedCornerShape(10.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                                            .padding(vertical = 8.dp, horizontal = 4.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(3.dp),
                                    ) {
                                        val hour = 19 + (rIdx % 5)
                                        Text("%02d".format(hour), fontSize = 14.sp, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
                                        Text(":00", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Box(Modifier.width(18.dp).height(1.dp).background(MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)))
                                        Text("${row.items.size}★", fontSize = 9.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    LazyRow(
                                        Modifier.weight(1f),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        items(row.items.distinctBy { it.uniqueId }, key = { "guide-${row.key}-${it.uniqueId}" }) { itm ->
                                            val idx = row.items.indexOf(itm).coerceAtLeast(0)
                                            HomeGuideCell(itm, "%02d:30".format((19 + (rIdx % 5) + idx / 2) % 24)) { openMedia(itm) }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    com.hikari.app.customization.HomeUiTemplate.CARD_STACK -> {
                        if (!hideContinue && continueEntries.isNotEmpty()) {
                            item(key = "stack-cw") {
                                HomeTplContinueBar(continueEntries, compact = true, onClick = openHistory, onRemove = removeHistory)
                            }
                        }
                        uniqueRows.forEachIndexed { rIdx, row ->
                            item(key = "stack-hdr-$rIdx-${row.title}") {
                                HomeTplSectionHeader(row.title, row.providerName, onShowAll = { openRowAll(row) })
                            }
                            item(key = "stack-deck-$rIdx-${row.title}") {
                                val deck = row.items.distinctBy { it.uniqueId }.take(4)
                                Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp)) {
                                    HomeCardStackDeck(deck = deck, onOpen = openMedia)
                                    Row(
                                        Modifier.fillMaxWidth().padding(top = 8.dp),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        repeat(deck.size) { i ->
                                            Box(
                                                Modifier.size(if (i == 0) 8.dp else 6.dp).clip(CircleShape)
                                                    .background(if (i == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                                            )
                                        }
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            if (deck.isEmpty()) "" else "${deck.first().title} · ${deck.size} in stack",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                            }
                        }
                    }
                    com.hikari.app.customization.HomeUiTemplate.SPLIT_TICKER -> {
                        if (uniqueRows.isNotEmpty()) {
                            item(key = "ticker-strip") {
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    items(uniqueRows, key = { "tick-${it.key}" }) { r ->
                                        Box(
                                            Modifier.clip(RoundedCornerShape(50))
                                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                                                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.24f), RoundedCornerShape(50))
                                                .clickable { openRowAll(r) }
                                                .padding(horizontal = 12.dp, vertical = 6.dp),
                                        ) {
                                            Text("● ${r.title} · ${r.items.size}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, maxLines = 1)
                                        }
                                    }
                                }
                            }
                        }
                        if (!hideContinue && continueEntries.isNotEmpty()) {
                            item(key = "ticker-cw") {
                                HomeTplContinueBar(continueEntries, compact = true, onClick = openHistory, onRemove = removeHistory)
                            }
                        }
                        uniqueRows.forEachIndexed { rIdx, row ->
                            item(key = "ticker-row-$rIdx-${row.title}") {
                                Row(
                                    Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 7.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    Column(
                                        Modifier.width(88.dp).clip(RoundedCornerShape(14.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.52f))
                                            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.16f), RoundedCornerShape(14.dp))
                                            .clickable { openRowAll(row) }
                                            .padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Text("%02d".format(rIdx + 1), fontSize = 24.sp, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
                                        Text(row.title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 3, overflow = TextOverflow.Ellipsis)
                                        if (row.providerName.isNotBlank()) {
                                            Text(row.providerName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                    LazyRow(
                                        Modifier.weight(1f),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        items(row.items.distinctBy { it.uniqueId }.take(6), key = { "ticker-${row.key}-${it.uniqueId}" }) { itm ->
                                            Column(Modifier.width(122.dp).clickable { openMedia(itm) }) {
                                                Box(Modifier.fillMaxWidth().aspectRatio(2f / 3f).clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh)) {
                                                    AsyncImage(model = Artwork.model(itm), contentDescription = itm.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize().scrollReveal(RevealAxis.Horizontal))
                                                }
                                                Text(itm.title, style = MaterialTheme.typography.labelSmall, maxLines = 2, minLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    else -> Unit
                }
            } else {
            // Crash report: NOT inline any more. A stack trace dumped into the
            // feed made the feed look broken; the one-shot warning panel below
            // (see the GlassDialog after the Box) says what happened and points
            // at Settings → Logs, then stays out of the way.
            item {
                // Immersive 2 owns the top of the screen: the art bleeds to
                // the top edge with the header floating over it (reference
                // style). Every other banner keeps the header above the art.
                val immersive2Full = !tvHome &&
                    heroConfig.style == com.hikari.app.ui.components.HeroStyles.IMMERSIVE2 &&
                    featured.isNotEmpty()
                if (immersive2Full) {
                    val cropDp = if (homeStudioCfg.fullscreenHeroBackdrop) 0.dp else ((homeStudioCfg.headerSideCropFraction * 72f).coerceAtLeast(10f)).dp
                    val heroEl = homeStudioCfg.headerPlacements.firstOrNull { it.id == "hero" }
                    // Horizontal freehand offset is ignored: the hero always
                    // stays centred so left and right margins are equal.
                    val heroOffX = 0.dp
                    val heroOffY = (((heroEl?.yFraction ?: 0.62f) - 0.62f) * 140f).dp
                    val hideHeroForTvGrid = tvHome && homeStudioCfg.tvHomeLayout == com.hikari.app.customization.TvHomeLayoutStyle.GRID
                    if (!hideHeroForTvGrid && heroEl?.visible != false) Box(Modifier.fillMaxWidth().padding(horizontal = cropDp).offset(x = heroOffX, y = heroOffY)) {
                        HeroBanner(
                            items = featured,
                            onClick = { item ->
                                Routes.safeNavigate(
                                    nav,
                                    if (isReadMediaItem(item)) {
                                        Routes.mangaRoute(item.providerId, item.id, item.title, item.posterUrl)
                                    } else {
                                        Routes.detail(
                                            item.providerId, item.type, item.id,
                                            item.title, item.posterUrl, item.rawType
                                        )
                                    }
                                )
                            },
                            // Immersive 2's Play pill: same autoplay route
                            // the shelf hold-menu uses.
                            onPlay = { item ->
                                Routes.safeNavigate(
                                    nav,
                                    if (isReadMediaItem(item)) {
                                        Routes.mangaRoute(item.providerId, item.id, item.title, item.posterUrl)
                                    } else {
                                        Routes.detail(
                                            item.providerId, item.type, item.id,
                                            item.title, item.posterUrl, item.rawType, autoplay = true
                                        )
                                    }
                                )
                            },
                            isFavorite = { item -> item.uniqueId in favoriteIds },
                            onToggleFavorite = { item ->
                                scope.launch {
                                    runCatching {
                                        if (item.uniqueId in favoriteIds) {
                                            app.store.removeFavorite(item.uniqueId)
                                        } else {
                                            app.store.addFavorite(item)
                                        }
                                    }
                                }
                            },
                            config = heroConfig,
                            modifier = Modifier.fillMaxWidth()
                                .premiumParallax(feedState),
                        )
                        HomeHeader(
                            selected = headerSelection,
                            onSearch = openSearch,
                            onTranslate = { showTranslate = true },
                            onVerify = openVerify,
                            overlay = true,
                            onSettings = openSettings,
                            onMouse = { com.hikari.app.tv.MouseMode.toggle() },
                            mouseOn = com.hikari.app.tv.MouseMode.enabled,
                            providerLabel = selectedName ?: tr("All providers"),
                            onPickProvider = if (premHome && !tvHome) ({ showPicker = true }) else null,
                            modifier = Modifier.statusBarsPadding(),
                        )
                    }
                } else {
                Column(Modifier.fillMaxWidth()) {
                    if (!tvHome) {
                        HomeHeader(
                            selected = headerSelection,
                            onSearch = openSearch,
                            onTranslate = { showTranslate = true },
                            onVerify = openVerify,
                            overlay = false,
                            onSettings = openSettings,
                            onMouse = { com.hikari.app.tv.MouseMode.toggle() },
                            mouseOn = com.hikari.app.tv.MouseMode.enabled,
                            providerLabel = selectedName ?: tr("All providers"),
                            onPickProvider = if (premHome) ({ showPicker = true }) else null,
                        )
                    }
                    if (featured.isNotEmpty() && !tvHome) {
                        Spacer(Modifier.height(2.dp))
                        run {
                            val cropDp2 = if (homeStudioCfg.fullscreenHeroBackdrop) 0.dp else ((homeStudioCfg.headerSideCropFraction * 72f).coerceAtLeast(10f)).dp
                            val heroEl2 = homeStudioCfg.headerPlacements.firstOrNull { it.id == "hero" }
                            // Keep the hero horizontally centred for every
                            // style (Carousel, Spotlight, etc.). The old
                            // freehand X offset pushed it left, leaving more
                            // blank space on the right than on the left.
                            val heroOffX2 = 0.dp
                            val heroOffY2 = (((heroEl2?.yFraction ?: 0.62f) - 0.62f) * 140f).dp
                            val hideHero2 = tvHome && homeStudioCfg.tvHomeLayout == com.hikari.app.customization.TvHomeLayoutStyle.GRID
                            if (!hideHero2 && heroEl2?.visible != false) Box(Modifier.fillMaxWidth().padding(horizontal = cropDp2).offset(x = heroOffX2, y = heroOffY2)) {
                            HeroBanner(
                                items = featured,
                                onClick = { item ->
                                    Routes.safeNavigate(
                                        nav,
                                        if (isReadMediaItem(item)) {
                                            Routes.mangaRoute(item.providerId, item.id, item.title, item.posterUrl)
                                        } else {
                                            Routes.detail(
                                                item.providerId, item.type, item.id,
                                                item.title, item.posterUrl, item.rawType
                                            )
                                        }
                                    )
                                },
                                // Immersive 2's Play pill: same autoplay route
                                // the shelf hold-menu uses.
                                onPlay = { item ->
                                    Routes.safeNavigate(
                                        nav,
                                        if (isReadMediaItem(item)) {
                                            Routes.mangaRoute(item.providerId, item.id, item.title, item.posterUrl)
                                        } else {
                                            Routes.detail(
                                                item.providerId, item.type, item.id,
                                                item.title, item.posterUrl, item.rawType, autoplay = true
                                            )
                                        }
                                    )
                                },
                                isFavorite = { item -> item.uniqueId in favoriteIds },
                                onToggleFavorite = { item ->
                                    scope.launch {
                                        runCatching {
                                            if (item.uniqueId in favoriteIds) {
                                                app.store.removeFavorite(item.uniqueId)
                                            } else {
                                                app.store.addFavorite(item)
                                            }
                                        }
                                    }
                                },
                                config = heroConfig,
                            )
                            }
                        }
                    }
                }
                }
            }
            if (!hideContinue && homeStudioCfg.showWatchlistOnHome && continueEntries.isNotEmpty()) {
                item(key = "continue-watching") {
                    ContinueWatchingRow(
                        entries = continueEntries,
                        backdropOf = { h -> backdropByKey["${h.providerId}|${h.type}|${h.mediaId}"] },
                        onClick = { h ->
                            Routes.safeNavigate(
                                nav,
                                Routes.detail(
                                    h.providerId, h.type, h.mediaId, h.title, h.posterUrl, "",
                                    episodeId = h.episodeId,
                                    startPositionMs = h.positionMs,
                                )
                            )
                        },
                        onRemove = { h -> scope.launch { app.store.removeHistory(h.uniqueKey) } },
                        // TV also gets the reference's Clear History action in
                        // the shelf header — same shared store, whole shelf.
                        onClearAll = if (TvMode.current()) {
                            { scope.launch { app.store.clearHistory() } }
                        } else null,
                        onItemFocus = if (TvMode.current()) {
                            { h2: com.hikari.app.data.HistoryEntry ->
                                tvOnFocus(
                                    "continue-watching",
                                    MediaItem(
                                        providerId = h2.providerId,
                                        id = h2.mediaId,
                                        title = h2.title,
                                        type = h2.type,
                                        posterUrl = h2.posterUrl,
                                        backdropUrl = backdropByKey["${h2.providerId}|${h2.type}|${h2.mediaId}"],
                                    ),
                                )
                            }
                        } else null,
                    )
                }
            }
            // Reference-style discovery rows: streaming logos + genre tiles.
            // A pick narrows through the same scope question genres use.
            if (!tvHome) {
                if (streamingRowOn) {
                    item(key = "home-streaming") {
                        HomeStreamingRow(onPickCompany = onPickCompany)
                    }
                }
                if (discoveryOn) {
                    item(key = "home-discovery") {
                        HomeDiscoveryBlock(
                            flavour = flavour,
                            featured = featured,
                            continueEntries = continueEntries,
                            extItems = uniqueRows.flatMap { it.items },
                            onOpen = { item ->
                                Routes.safeNavigate(
                                    nav,
                                    if (isReadMediaItem(item)) {
                                        Routes.mangaRoute(item.providerId, item.id, item.title, item.posterUrl)
                                    } else {
                                        Routes.detail(
                                            item.providerId, item.type, item.id,
                                            item.title, item.posterUrl, item.rawType
                                        )
                                    }
                                )
                            },
                            onGrid = { name, media, genresText, lang, sort, votesMin, dateFrom ->
                                Routes.safeNavigate(
                                    nav,
                                    Routes.tmdbGridSpec(
                                        TmdbSpec(
                                            type = TmdbSourceType.DISCOVER,
                                            media = media,
                                            genresText = genresText,
                                            language = lang,
                                            sort = sort,
                                            votesMin = votesMin,
                                            dateFrom = dateFrom,
                                            title = name,
                                        ).encode(),
                                        name,
                                        name,
                                    )
                                )
                            },
                        )
                    }
                }
                if (exploreGenresOn) {
                    item(key = "home-explore") {
                        HomeExploreGenresRow(onPick = onGenrePick, onMore = { showAllExplore = true })
                    }
                }
            }
            collectionFolderRows.forEach { c ->
                item(key = "collection-folders|${c.id}") {
                    CollectionFoldersOnHome(
                        collection = c,
                        onOpenFolder = { folder ->
                            Routes.safeNavigate(
                                nav,
                                Routes.collectionView(c.id, folder.id),
                            )
                        },
                        onShowAll = {
                            Routes.safeNavigate(nav, Routes.collectionGrid(c.id))
                        },
                    )
                }
            }
            if (loading && collectionFolderRows.isEmpty()) {
                items(4) { ShimmerRow() }
            }
            uniqueRows.forEach { row ->
                item(
                    key = row.key.ifBlank { "${row.providerName}|${row.title}" },
                    contentType = "media-row",
                ) {
                    com.hikari.app.tv.TvExpandingMediaRow(
                        title = row.title,
                        providerName = row.providerName,
                        items = row.items,
                        keeperKey = "homeRow:" + row.key.ifBlank { "${row.providerName}|${row.title}" },
                        onItemFocus = if (TvMode.current()) {
                            { m: MediaItem ->
                                tvOnFocus(row.key.ifBlank { "${row.providerName}|${row.title}" }, m)
                            }
                        } else null,
                        // Every shelf carries Show All into its full catalogue
                        // page, which pages without end as it is scrolled.
                        showViewAll = true,
                        onClick = { item ->
                            Routes.safeNavigate(
                                nav,
                                if (isReadMediaItem(item)) {
                                    Routes.mangaRoute(item.providerId, item.id, item.title, item.posterUrl)
                                } else {
                                    Routes.detail(item.providerId, item.type, item.id, item.title, item.posterUrl, item.rawType)
                                }
                            )
                        },
                        onQuickPlay = { item ->
                            Routes.safeNavigate(
                                nav,
                                if (isReadMediaItem(item)) {
                                    Routes.mangaRoute(item.providerId, item.id, item.title, item.posterUrl)
                                } else {
                                    Routes.detail(item.providerId, item.type, item.id, item.title, item.posterUrl, item.rawType, autoplay = true)
                                }
                            )
                        },
                        onShowAll = {
                            val collectionId = if (row.key.startsWith("coll|")) {
                                selectedCollection?.id ?: row.key.split('|').getOrNull(1)
                            } else {
                                null
                            }
                            if (collectionId != null) {
                                Routes.safeNavigate(nav, Routes.collectionGrid(collectionId))
                            } else {
                                Routes.safeNavigate(
                                    nav,
                                    Routes.catalog(
                                        row.providerId, row.catalogId, row.title,
                                        row.providerName, row.type, row.rawType
                                    )
                                )
                            }
                        }
                    )
                }
            }
            }
            if (rows.isEmpty() && !loading && collectionFolderRows.isEmpty()) {
                item {
                    val collection = emptyTalkCollection
                    if (collection != null) {
                        val noFolders = collection.folders.isEmpty()
                        EmptyState(
                            title = if (noFolders) tr("This collection has no folders")
                            else tr("Nothing loaded from this collection"),
                            subtitle = if (noFolders) {
                                tr("Add a folder in Settings → Personal Catalog creator.")
                            } else {
                                tr(
                                    "Its folders came back empty. Check the extension " +
                                        "sites, or add another catalog to a folder."
                                )
                            },
                            actionLabel = tr("Collections"),
                            action = { Routes.safeNavigate(nav, Routes.COLLECTIONS) },
                        )
                    } else if (selected != null || selection.any { !it.startsWith(COLLECTION_PREFIX) }) {
                        val single = selected != null
                        val selectedKey = selected
                            ?: selection.firstOrNull { !it.startsWith(COLLECTION_PREFIX) } ?: ""
                        val reason = if (single) engineFailureReason(selectedKey) else null
                        var autoRetried by remember(selectedKey, selection.size) { mutableStateOf(false) }
                        LaunchedEffect(selectedKey, selection.size) {
                            if (!autoRetried) {
                                autoRetried = true
                                delay(1500)
                                vm.refresh()
                            }
                        }
                        // An extension whose site answers with a wall (403/503/429,
                        // a Cloudflare body, a "One moment, please" interstitial)
                        // is the one failure the user can actually do something
                        // about: the globe button opens THAT extension's own site,
                        // and the clearance the verification earns lands in the
                        // shared cookie jar the extension's client reads — so the
                        // Retry right after it succeeds. Hikari clears the
                        // challenge by itself first (see CloudflareSolver); this
                        // action is what remains for the cases it could not.
                        val wallFailure = reason?.let { r ->
                            r.contains("403") || r.contains("503") || r.contains("429") ||
                                com.hikari.app.net.CloudflareVerifier.isVerificationMessage(r)
                        } == true
                        val streamOnly = single &&
                            com.hikari.app.providers.StremioAddon.streamOnlyAddons[selectedKey] == true
                        val searchOnlySource = single &&
                            com.hikari.app.HikariApp.instance.providers.byId(selectedKey)?.searchOnly == true
                        if (searchOnlySource) {
                            EmptyState(
                                title = I18n.t("No catalog from %s")
                                    .replace("%s", selectedName ?: I18n.t("This extension")),
                                subtitle = tr(
                                    "This source is search-only — it publishes no home catalog. " +
                                        "Search it to find things to watch."
                                ),
                            )
                        } else if (streamOnly) {
                            EmptyState(
                                title = I18n.t("No catalog from %s").replace("%s", selectedName ?: "this addon"),
                                subtitle = tr(
                                    "This addon has no catalog of its own, so Home shows TMDB for it — " +
                                        "and that came back empty just now. Retry, or check your connection."
                                ),
                                actionLabel = tr("Retry"),
                                action = vm::refresh,
                            )
                        } else {
                            // Batch 137: a kept-but-disabled pick names itself
                            // instead of the generic "couldn't load".
                            val pickedDisabled = selectedKey.let { key ->
                                providers.any { it.config.id == key } &&
                                    providers.none { it.config.id == key && it.config.enabled }
                            }
                            EmptyState(
                                title = I18n.t("Couldn't load %s")
                                    .replace("%s", selectedName ?: I18n.t("This extension")),
                                subtitle = if (pickedDisabled) {
                                    tr("This extension is disabled — enable it in Extensions, or pick another provider.")
                                } else reason?.takeIf {
                                    !com.hikari.app.net.CloudflareVerifier.isVerificationMessage(it)
                                }
                                    ?: I18n.t(
                                        "Nothing came back from this extension. Retry, or open its " +
                                            "site in the WebView to check whether it is up — otherwise " +
                                            "browse another extension."
                                    ),
                                actionLabel = tr("Retry"),
                                action = vm::refresh,
                                action2Label = if (wallFailure) tr("Verify site") else null,
                                action2 = if (wallFailure) openVerify else null,
                            )
                        }
                    } else {
                        EmptyState(
                            title = tr("No content yet"),
                            subtitle = tr("Add a Stremio addon or a universal scraper to start watching."),
                            actionLabel = tr("Add extensions"),
                            action = { Routes.navigateTab(nav, Routes.EXTENSIONS) }
                        )
                    }
                }
            }
            // Television: genres live behind the same button (see the phone
            // feed); the strip at the end of the feed is gone.
            if (tvHome) {
                item(key = "tv-genres-button") {
                    HomeGenresButton(onClick = { showGenres = true })
                }
            }
            // Breathing room after the last shelf: the floating taskbar never
            // eats the final row, and the feed does not end flush against it.
            if (premHome) {
                item(key = "home-end-spacer") {
                    Spacer(Modifier.height(28.dp))
                }
            }
        }
        if (TvMode.current()) {
            // Nuvio-style layout: header bar (provider pill) on top, the fixed
            // info block under it, and only the shelves scroll below that.
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(start = com.hikari.app.tv.TvUi.railWidth())
            ) {
                val pillProvider = providers.firstOrNull { it.config.id == selected }
                val pillProfileName = profiles.firstOrNull { it.id == activeProfileId }?.name
                TvHomeTopNav(
                    onNavigate = { route ->
                        if (route == com.hikari.app.tv.TV_MUSIC_ROUTE) {
                            com.hikari.app.music.MusicMode.setActive(context, true)
                        } else {
                            if (com.hikari.app.music.MusicMode.active) {
                                com.hikari.app.music.MusicMode.setActive(context, false)
                            }
                            Routes.navigateTab(nav, route)
                        }
                    },
                    providerName = when {
                        selection.size > 1 -> selectedName
                        else -> pillProvider?.config?.name ?: selectedName
                    },
                    providerIconUrl = pillProvider?.config?.iconUrl,
                    profileName = pillProfileName,
                    onProviderClick = { showTvManageFeed = true },
                    onProfileClick = { showTvProfileMenu = true },
                    selected = headerSelection,
                    onSearch = openSearch,
                    onTranslate = { showTranslate = true },
                    onVerify = openVerify,
                    onMouse = { com.hikari.app.tv.MouseMode.toggle() },
                    mouseOn = com.hikari.app.tv.MouseMode.enabled,
                )
                val tvLayout = homeStudioCfg.tvHomeLayout
                LazyColumn(
                    state = feedState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(bottom = 24.dp),
                ) {
                    if (tvLayout != com.hikari.app.customization.TvHomeLayoutStyle.GRID) {
                        item(key = "tv-scrolling-hero") {
                            if (tvLayout == com.hikari.app.customization.TvHomeLayoutStyle.CLASSIC && featured.isNotEmpty()) {
                                TvCinematicHero(
                                    items = featured,
                                    scale = heroConfig.scale,
                                    bookmarkedIds = favoriteIds,
                                    onToggleBookmark = { item ->
                                        scope.launch {
                                            runCatching {
                                                if (item.uniqueId in favoriteIds) {
                                                    app.store.removeFavorite(item.uniqueId)
                                                } else {
                                                    app.store.addFavorite(item)
                                                }
                                            }
                                        }
                                    },
                                    onOpen = { item ->
                                        Routes.safeNavigate(
                                            nav,
                                            if (isReadMediaItem(item)) {
                                                Routes.mangaRoute(item.providerId, item.id, item.title, item.posterUrl)
                                            } else {
                                                Routes.detail(
                                                    item.providerId, item.type, item.id,
                                                    item.title, item.posterUrl, item.rawType
                                                )
                                            }
                                        )
                                    },
                                    modifier = Modifier.padding(top = 6.dp, bottom = 6.dp),
                                )
                            } else {
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .height(com.hikari.app.tv.TvHomeMetrics.infoHeight())
                                ) {
                                    val heroShown = heroFeaturedItem ?: tvShown
                                    com.hikari.app.tv.TvHomeHeroInfo(
                                        item = heroShown,
                                        dotCount = tvHeroList.size,
                                        dotActive = safeHeroIndex,
                                        onDiscover = heroShown?.let { h ->
                                            {
                                                Routes.safeNavigate(
                                                    nav,
                                                    if (isReadMediaItem(h)) Routes.mangaRoute(h.providerId, h.id, h.title, h.posterUrl)
                                                    else Routes.detail(h.providerId, h.type, h.id, h.title, h.posterUrl, h.rawType),
                                                )
                                            }
                                        },
                                        onPrev = if (tvHeroList.size > 1) {
                                            {
                                                tvFocus.item = null
                                                tvHeroIndex = (safeHeroIndex - 1 + tvHeroList.size) % tvHeroList.size
                                            }
                                        } else null,
                                        onNext = if (tvHeroList.size > 1) {
                                            {
                                                tvFocus.item = null
                                                tvHeroIndex = (safeHeroIndex + 1) % tvHeroList.size
                                            }
                                        } else null,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                            }
                        }
                    }
                    feedContent(this)
                }
            }
            com.hikari.app.tv.TvHomeBottomFade(Modifier.align(Alignment.BottomCenter))
        } else {
            LazyColumn(
                state = feedState,
                modifier = Modifier.fillMaxSize(),
                // The taskbar floats over the feed, so the feed has to end below it
                // rather than above a reserved strip (see LocalTaskbarInset).
                contentPadding = PaddingValues(
                    bottom = LocalTaskbarInset.current + 36.dp,
                ),
                content = feedContent,
            )
        }

        // Keep the legacy floating bottom-right provider pill ONLY outside Premium UI
        // (Premium UI renders the provider selector directly inside HomeHeader so it
        // never covers "Show All" links or posters at the bottom of the screen).
        if (!TvMode.current() && !premHome) {
            val prem = isPremiumUi()
            val pal = if (prem) rememberPremiumPalette() else null
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(
                        start = 16.dp,
                        top = 14.dp,
                        end = 16.dp,
                        bottom = 14.dp + LocalTaskbarInset.current,
                    )
                    .then(
                        if (prem && pal != null) {
                            Modifier
                                .shadow(
                                    elevation = if (pal.isAmoled) 0.dp else 14.dp,
                                    shape = RoundedCornerShape(50),
                                    ambientColor = pal.accentStart.copy(alpha = 0.25f),
                                    spotColor = pal.accentStart.copy(alpha = 0.28f),
                                )
                                .clip(RoundedCornerShape(50))
                                .background(pal.elevatedBrush)
                                .border(1.dp, pal.accentRim, RoundedCornerShape(50))
                                .premiumPressScale()
                                .clickable { showPicker = true }
                        } else {
                            Modifier
                                .clip(RoundedCornerShape(50))
                                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.92f))
                                .clickable { showPicker = true }
                        }
                    )
            ) {
                Row(
                    Modifier.padding(
                        horizontal = if (prem) 14.dp else 12.dp,
                        vertical = if (prem) 9.dp else 7.dp,
                    ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (prem && pal != null) {
                        Box(
                            Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(pal.accentBrush)
                        )
                        Spacer(Modifier.width(7.dp))
                    } else {
                        Icon(
                            Icons.Filled.List,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    Text(
                        (if (prem) "" else "  ") + (selectedName ?: tr("All providers")),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (prem) {
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            Icons.Filled.ExpandMore,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp),
                            tint = pal?.accentStart ?: MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }

        if (showCrash) {
            val dismissCrash: () -> Unit = {
                showCrash = false
                // Keeps the log file (unlike clearCrash) and remembers the
                // fingerprint, so the panel doesn't come back on the next launch.
                HikariApp.instance.markCrashNoticeShown()
            }
            LaunchedEffect(Unit) {
                delay(5000)
                dismissCrash()
            }
            GlassDialog(
                onDismiss = dismissCrash,
                title = tr("Hikari crashed last time"),
            ) {
                Text(
                    tr(
                        "The crash log has been saved. You can view it in Settings, " +
                            "and share it with the developer if the issue continues."
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(16.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    Button(onClick = { dismissCrash() }) { Text(tr("OK")) }
                }
            }
        }

        if (showHomeSearch) {
            // One name for one extension, the counted label for several, All
            // for everything — the same rule the header pill itself uses.
            val overlayName = when {
                overlayIds.size == 1 -> providers.firstOrNull { it.config.id == overlayIds.first() }
                    ?.config?.name ?: selectedName
                selection.isNotEmpty() -> selectedName
                else -> tr("All providers")
            }
            Box(
                if (TvMode.current()) Modifier.padding(start = com.hikari.app.tv.TvUi.railWidth())
                else Modifier
            ) {
            HomeSearchOverlay(
                providerIds = remember(overlayIds) { overlayIds.toSet() },
                providerName = overlayName,
                feedItems = remember(rows) { rows.flatMap { it.items } },
                genre = overlayGenre,
                onClearGenre = { overlayGenre = "" },
                onClose = { showHomeSearch = false; overlayGenre = "" },
                onOpen = { item ->
                    Routes.safeNavigate(
                        nav,
                        if (isReadMediaItem(item)) {
                            Routes.mangaRoute(item.providerId, item.id, item.title, item.posterUrl)
                        } else {
                            Routes.detail(
                                item.providerId, item.type, item.id,
                                item.title, item.posterUrl, item.rawType
                            )
                        }
                    )
                },
            )
            }
        }
    }

    if (showPicker) {
        ProviderPickerSheet(
            providers = activeProviders,
            collections = collections,
            selection = selection,
            filter = providerFilter,
            onFilter = { providerFilter = it },
            clonesOnly = providerClonesOnly,
            onClonesOnly = { providerClonesOnly = it },
            autoOnly = providerAutoOnly,
            onAutoOnly = { providerAutoOnly = it },
            onManageCollections = {
                showPicker = false
                Routes.safeNavigate(nav, Routes.COLLECTIONS)
            },
            onPick = { id ->
                showPicker = false
                vm.selectProvider(id)
            },
            onDone = { ids ->
                showPicker = false
                vm.setSelection(ids)
            },
            onDismiss = { showPicker = false },
            repoNameByProvider = repoNameByProvider,
        )
    }

    // Television: the Home Screen Feed mixer — active providers with remove,
    // available plugins with add, Save & Close applying the mix.
    if (showTvManageFeed) {
        TvManageFeedDialog(
            providers = activeProviders,
            selection = selection,
            onSave = { ids ->
                showTvManageFeed = false
                if (!vm.setSelection(ids)) vm.refreshFeed()
            },
            onDismiss = { showTvManageFeed = false },
        )
    }

    if (showTvProfileMenu) {
        TvProfileMenuDialog(
            profiles = profiles,
            activeId = activeProfileId,
            onSwitch = { id ->
                showTvProfileMenu = false
                scope.launch {
                    val ok = runCatching { Profiles.switchTo(app, id) }.getOrDefault(false)
                    if (!ok) {
                        Toast.makeText(
                            app.applicationContext,
                            I18n.t("That profile is locked — unlock it in Settings, Profiles."),
                            Toast.LENGTH_LONG,
                        ).show()
                    }
                }
            },
            onAdd = { name ->
                showTvProfileMenu = false
                scope.launch { runCatching { Profiles.createEmpty(app, name) } }
            },
            onManage = {
                showTvProfileMenu = false
                Routes.safeNavigate(nav, Routes.SETTINGS)
            },
            onDismiss = { showTvProfileMenu = false },
        )
    }

    // A genre tap made while extensions are picked: this extension alone, or
    // everything. "Only here" browses the picked extensions' own catalogues
    // narrowed to the genre (see [homeGenreKeep]); "Everything" is the TMDB
    // genre grid as before.
    genreScope?.let { pick ->
        val scopeName = if (pick.extensionIds.size == 1) {
            providers.firstOrNull { it.config.id == pick.extensionIds.first() }
                ?.config?.name ?: selectedName ?: tr("this extension")
        } else {
            selectedName ?: I18n.t("%s sources").replace("%s", pick.extensionIds.size.toString())
        }
        if ((isPremiumUi() || com.hikari.app.ui.theme.isExpressiveUi()) && !TvMode.current()) {
            GlassDialog(
                onDismiss = { genreScope = null },
                title = pick.name,
            ) {
                Text(
                    tr("Only this extension's titles, or everything out there?") + " " +
                        I18n.t("Genre: %s.").replace("%s", pick.name),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(16.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                ) {
                    PremiumActionPill(
                        label = tr("Everything"),
                        primary = false,
                        onClick = {
                            genreScope = null
                            openTmdbGenre(pick.name, pick.genresText, pick.keywordsText)
                        },
                    )
                    PremiumActionPill(
                        label = I18n.t("Only %s").replace("%s", scopeName),
                        primary = true,
                        onClick = {
                            overlayIds = pick.extensionIds.toList()
                            overlayGenre = pick.name
                            genreScope = null
                            showHomeSearch = true
                        },
                    )
                }
            }
        } else {
            AlertDialog(
                onDismissRequest = { genreScope = null },
                shape = if (com.hikari.app.ui.theme.isExpressiveUi()) RoundedCornerShape(28.dp) else androidx.compose.material3.AlertDialogDefaults.shape,
                containerColor = if (com.hikari.app.ui.theme.isExpressiveUi()) MaterialTheme.colorScheme.surfaceContainerLow else androidx.compose.material3.AlertDialogDefaults.containerColor,
                title = { Text(pick.name) },
                text = {
                    Text(
                        tr("Only this extension's titles, or everything out there?") + " " +
                            I18n.t("Genre: %s.").replace("%s", pick.name)
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        overlayIds = pick.extensionIds.toList()
                        overlayGenre = pick.name
                        genreScope = null
                        showHomeSearch = true
                    }) { Text(I18n.t("Only %s").replace("%s", scopeName)) }
                },
                dismissButton = {
                    TextButton(onClick = {
                        genreScope = null
                        openTmdbGenre(pick.name, pick.genresText, pick.keywordsText)
                    }) { Text(tr("Everything")) }
                },
            )
        }
    }

    // A streaming-service tap made while extensions are picked: this
    // extension's titles from that studio, or everything the studio has.
    // "Only here" matches the picked extensions' loaded shelves against the
    // studio's TMDB catalogue progressively (extension items carry no studio
    // data, so this is a match, not a full studio list); "Everything" is the
    // TMDB company grid, which pages without end.
    companyScope?.let { pick ->
        val scopeName = if (pick.extensionIds.size == 1) {
            providers.firstOrNull { it.config.id == pick.extensionIds.first() }
                ?.config?.name ?: selectedName ?: tr("this extension")
        } else {
            selectedName ?: I18n.t("%s sources").replace("%s", pick.extensionIds.size.toString())
        }
        if ((isPremiumUi() || com.hikari.app.ui.theme.isExpressiveUi()) && !TvMode.current()) {
            GlassDialog(
                onDismiss = { companyScope = null },
                title = pick.name,
            ) {
                Text(
                    tr("Only this extension's titles, or everything out there?") + " " +
                        I18n.t("Studio: %s.").replace("%s", pick.name),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(16.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                ) {
                    PremiumActionPill(
                        label = tr("Everything"),
                        primary = false,
                        onClick = {
                            companyScope = null
                            if (pick.providerId > 0) openTmdbProvider(pick.name, pick.providerId)
                            else openTmdbCompany(pick.name, pick.companyId)
                        },
                    )
                    PremiumActionPill(
                        label = I18n.t("Only %s").replace("%s", scopeName),
                        primary = true,
                        onClick = {
                            if (pick.companyId > 0) {
                                companyOverlay = pick
                                companyScope = null
                            } else {
                                Toast.makeText(
                                    context,
                                    I18n.t("Still matching this studio — try again in a second"),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                    )
                }
            }
        } else {
            AlertDialog(
                onDismissRequest = { companyScope = null },
                shape = if (com.hikari.app.ui.theme.isExpressiveUi()) RoundedCornerShape(28.dp) else androidx.compose.material3.AlertDialogDefaults.shape,
                containerColor = if (com.hikari.app.ui.theme.isExpressiveUi()) MaterialTheme.colorScheme.surfaceContainerLow else androidx.compose.material3.AlertDialogDefaults.containerColor,
                title = { Text(pick.name) },
                text = {
                    Text(
                        tr("Only this extension's titles, or everything out there?") + " " +
                            I18n.t("Studio: %s.").replace("%s", pick.name)
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        if (pick.companyId > 0) {
                            companyOverlay = pick
                            companyScope = null
                        } else {
                            Toast.makeText(
                                context,
                                I18n.t("Still matching this studio — try again in a second"),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }) { Text(I18n.t("Only %s").replace("%s", scopeName)) }
                },
                dismissButton = {
                    TextButton(onClick = {
                        companyScope = null
                        if (pick.providerId > 0) openTmdbProvider(pick.name, pick.providerId)
                        else openTmdbCompany(pick.name, pick.companyId)
                    }) { Text(tr("Everything")) }
                },
            )
        }
    }

    // Extension-scoped studio view (see CompanyExtensionOverlay).
    companyOverlay?.let { pick ->
        val scopeName = if (pick.extensionIds.size == 1) {
            providers.firstOrNull { it.config.id == pick.extensionIds.first() }
                ?.config?.name ?: selectedName ?: tr("this extension")
        } else {
            selectedName ?: I18n.t("%s sources").replace("%s", pick.extensionIds.size.toString())
        }
        CompanyExtensionOverlay(
            companyName = pick.name,
            companyId = pick.companyId,
            extName = scopeName,
            rows = uniqueRows.filter { it.providerId in pick.extensionIds },
            onOpenItem = { item ->
                Routes.safeNavigate(
                    nav,
                    if (isReadMediaItem(item)) {
                        Routes.mangaRoute(item.providerId, item.id, item.title, item.posterUrl)
                    } else {
                        Routes.detail(item.providerId, item.type, item.id, item.title, item.posterUrl, item.rawType)
                    }
                )
            },
            onClose = { companyOverlay = null },
        )
    }

    // Full-screen genre browser (see GenresOverlay): image cards for every
    // genre, with its own search. A genre tap closes the browser first so the
    // scope dialog (extensions picked) or the TMDB grid lands on top.
    if (showGenres) {
        GenresOverlay(
            onClose = { showGenres = false },
            onPick = { name, genresText, keywordsText ->
                showGenres = false
                onGenrePick(name, genresText, keywordsText)
            },
        )
    }

    // Full genre list in the Explore card UI (see HomeAllGenresOverlay): a
    // true overlay above the feed, not a feed item — a lazy grid inside a
    // lazy list would measure unbounded and the page needs its own scroll.
    if (showAllExplore && !tvHome) {
        HomeAllGenresOverlay(
            onClose = { showAllExplore = false },
            onPick = { name, genresText, keywordsText ->
                showAllExplore = false
                onGenrePick(name, genresText, keywordsText)
            },
        )
    }

    val selId = selected
    if (showTranslate && selId != null) {
        val pid = selId
        val pname = selectedName ?: "this extension"
        val isOn = com.hikari.app.data.Translator.isOn(pid)
        val tgtCode = com.hikari.app.data.Translator.effectiveTargetFor(pid)
        val tgtLabel = com.hikari.app.data.Translator.langLabel(tgtCode)
        val modeLabel = com.hikari.app.data.Translator.currentMode().label
        var showHomeLangPicker by remember(pid) { mutableStateOf(false) }
        if ((isPremiumUi() || com.hikari.app.ui.theme.isExpressiveUi()) && !TvMode.current()) {
            GlassDialog(
                onDismiss = { showTranslate = false },
                title = if (isOn) tr("Turn off translation?") else tr("Translate to %s?").replace("%s", tgtLabel),
            ) {
                Text(
                    if (isOn) {
                        tr("Translation is ON for %s → %l (%m). Manga section is never affected.")
                            .replace("%s", pname).replace("%l", tgtLabel).replace("%m", modeLabel)
                    } else {
                        tr("%s shows content in its original language. Translate it to %l everywhere (%m)? Manga section is never affected.")
                            .replace("%s", pname).replace("%l", tgtLabel).replace("%m", modeLabel)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TextButton(onClick = { showHomeLangPicker = true }) {
                        Text(tr("To: %s ▾").replace("%s", tgtLabel))
                    }
                    TextButton(onClick = {
                        showTranslate = false
                        Routes.safeNavigate(nav, Routes.customStudio("translator"))
                    }) {
                        Text(tr("Studio Translator"))
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                ) {
                    PremiumActionPill(
                        label = tr("Cancel"),
                        primary = false,
                        onClick = { showTranslate = false },
                    )
                    PremiumActionPill(
                        label = if (isOn) tr("Turn off") else tr("Always translate"),
                        primary = true,
                        onClick = {
                            showTranslate = false
                            scope.launch {
                                com.hikari.app.data.Translator.enable(pid, !isOn)
                                vm.refresh()
                            }
                        },
                    )
                }
            }
        } else {
            AlertDialog(
                onDismissRequest = { showTranslate = false },
                shape = if (com.hikari.app.ui.theme.isExpressiveUi()) RoundedCornerShape(28.dp) else androidx.compose.material3.AlertDialogDefaults.shape,
                containerColor = if (com.hikari.app.ui.theme.isExpressiveUi()) MaterialTheme.colorScheme.surfaceContainerLow else androidx.compose.material3.AlertDialogDefaults.containerColor,
                title = { Text(if (isOn) tr("Turn off translation?") else tr("Translate to %s?").replace("%s", tgtLabel)) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            if (isOn) {
                                tr("Translation is ON for %s → %l (%m). Manga section is never affected.")
                                    .replace("%s", pname).replace("%l", tgtLabel).replace("%m", modeLabel)
                            } else {
                                tr("%s shows content in its original language. Translate it to %l everywhere (%m)? Manga section is never affected.")
                                    .replace("%s", pname).replace("%l", tgtLabel).replace("%m", modeLabel)
                            }
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = { showHomeLangPicker = true }) {
                                Text(tr("To: %s ▾").replace("%s", tgtLabel))
                            }
                            TextButton(onClick = {
                                showTranslate = false
                                Routes.safeNavigate(nav, Routes.customStudio("translator"))
                            }) {
                                Text(tr("Studio Translator"))
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        showTranslate = false
                        scope.launch {
                            com.hikari.app.data.Translator.enable(pid, !isOn)
                            vm.refresh()
                        }
                    }) {
                        Text(if (isOn) tr("Turn off") else tr("Always translate"))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showTranslate = false }) { Text(tr("Cancel")) }
                },
            )
        }
        if (showHomeLangPicker) {
            AlertDialog(
                onDismissRequest = { showHomeLangPicker = false },
                shape = if (com.hikari.app.ui.theme.isExpressiveUi()) RoundedCornerShape(28.dp) else androidx.compose.material3.AlertDialogDefaults.shape,
                containerColor = if (com.hikari.app.ui.theme.isExpressiveUi()) MaterialTheme.colorScheme.surfaceContainerLow else androidx.compose.material3.AlertDialogDefaults.containerColor,
                title = { Text(tr("Translate %s to").replace("%s", pname)) },
                text = {
                    LazyColumn(Modifier.height(320.dp)) {
                        items(com.hikari.app.data.Translator.LANGUAGES) { (code, label) ->
                            val sel = tgtCode.equals(code, true)
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        showHomeLangPicker = false
                                        val cur = com.hikari.app.data.Translator.ruleFor(pid)
                                        scope.launch {
                                            com.hikari.app.data.Translator.setRule(pid, cur.sourceLang, code, enabledOn = true)
                                        }
                                    }
                                    .padding(vertical = 10.dp, horizontal = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    "$label ($code)",
                                    fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal,
                                    modifier = Modifier.weight(1f),
                                )
                                if (sel) {
                                    Text("✓", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showHomeLangPicker = false }) { Text(tr("Close")) }
                },
            )
        }
    }

    if (showSearchDialog) {
        val coll = selectedCollection
        // "collection:<id>" for a catalog, the extension id otherwise — the key
        // the Search tab's provider row uses for the same thing.
        val scopeKey = if (coll != null) Routes.COLLECTION_PROVIDER_PREFIX + coll.id else selected
        val scopeName = if (coll != null) coll.name else selectedName
        if (scopeKey != null && scopeName != null) {
            if ((isPremiumUi() || com.hikari.app.ui.theme.isExpressiveUi()) && !TvMode.current()) {
                GlassDialog(
                    onDismiss = { showSearchDialog = false },
                    title = tr("Search"),
                ) {
                    Text(
                        tr("Search across every provider, or only inside %s?")
                            .replace("%s", scopeName),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(16.dp))
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                    ) {
                        PremiumActionPill(
                            label = tr("In %s").replace("%s", scopeName),
                            primary = false,
                            onClick = {
                                showSearchDialog = false
                                Routes.safeNavigate(nav, Routes.searchInProvider(scopeKey))
                            },
                        )
                        PremiumActionPill(
                            label = tr("Global search"),
                            primary = true,
                            onClick = {
                                showSearchDialog = false
                                openGlobalSearch()
                            },
                        )
                    }
                }
            } else {
                AlertDialog(
                    onDismissRequest = { showSearchDialog = false },
                    shape = if (com.hikari.app.ui.theme.isExpressiveUi()) RoundedCornerShape(28.dp) else androidx.compose.material3.AlertDialogDefaults.shape,
                    containerColor = if (com.hikari.app.ui.theme.isExpressiveUi()) MaterialTheme.colorScheme.surfaceContainerLow else androidx.compose.material3.AlertDialogDefaults.containerColor,
                    title = { Text(tr("Search")) },
                    text = {
                        Text(
                            tr("Search across every provider, or only inside %s?")
                                .replace("%s", scopeName)
                        )
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            showSearchDialog = false
                            openGlobalSearch()
                        }) {
                            Text(tr("Global search"))
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = {
                            showSearchDialog = false
                            Routes.safeNavigate(nav, Routes.searchInProvider(scopeKey))
                        }) {
                            Text(tr("In %s").replace("%s", scopeName))
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun CollectionFoldersOnHome(
    collection: Collection,
    onOpenFolder: (CollectionFolder) -> Unit,
    onShowAll: () -> Unit,
) {
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 10.dp, top = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                collection.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (com.hikari.app.tv.TvMode.current()) com.hikari.app.tv.TvDesktop.TextPrimary
                else Color.Unspecified,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (com.hikari.app.ui.theme.isExpressiveUi() && !com.hikari.app.tv.TvMode.current()) {
                Box(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .clickable(onClick = onShowAll)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Text(
                        tr("Show all"),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            } else {
                TextButton(onClick = onShowAll) { Text(tr("Show all")) }
            }
        }
        if (collection.folders.isEmpty()) {
            Text(
                tr("No folders yet — add one in Settings → Personal Catalog creator."),
                style = MaterialTheme.typography.bodySmall,
                color = if (com.hikari.app.tv.TvMode.current()) com.hikari.app.tv.TvDesktop.TextMuted
                else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 8.dp),
            )
            return@Column
        }
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(collection.folders, key = { it.id }) { f ->
                // The shape the tile will actually wear: its own when it has a
                // cover, otherwise the collection's (see FolderTile).
                val ownCover = CoverKinds.normalize(f.coverKind) != CoverKinds.NONE &&
                    f.coverValue.isNotBlank()
                FolderTile(
                    folder = f,
                    inheritedKind = collection.coverKind,
                    inheritedValue = collection.coverValue,
                    inheritedShape = collection.tileShape,
                    width = folderTileWidth(if (ownCover) f.tileShape else collection.tileShape),
                    onClick = { onOpenFolder(f) },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
internal fun ProviderPickerSheet(
    providers: List<ContentProvider>,
    collections: List<Collection>,
    /** Every key currently picked (empty = All, one = the usual single pick,
     *  several = a multi pick). */
    selection: List<String>,
    filter: ProviderType?,
    onFilter: (ProviderType?) -> Unit,
    /** Cloned-only view (see the "Cloned" chip): lists only clone-site
     *  copies, whatever engine they were cloned from. */
    clonesOnly: Boolean = false,
    onClonesOnly: (Boolean) -> Unit = {},
    autoOnly: Boolean = false,
    onAutoOnly: (Boolean) -> Unit = {},
    onManageCollections: () -> Unit,
    /** A plain tap in single-select mode: this is now the only source. */
    onPick: (String?) -> Unit,
    /** Multi-select's Done button: the keys to save. */
    onDone: (List<String>) -> Unit,
    onDismiss: () -> Unit,
    repoNameByProvider: Map<String, String>? = null,
) {
    var query by remember { mutableStateOf("") }
    var multi by remember { mutableStateOf(false) }
    var working by remember { mutableStateOf(selection) }
    val app = LocalContext.current.applicationContext as HikariApp
    val scope = rememberCoroutineScope()
    val pinned by remember { app.store.pinnedProvidersFlow() }
        .collectAsState(initial = emptyList<String>())
    val folders by remember { app.store.providerFoldersFlow() }
        .collectAsState(initial = emptyList<ProviderFolder>())
    val connectedTrackers by remember { app.store.trackersFlow() }.collectAsState(initial = emptyList())
    val sites by remember { app.store.sitesFlow() }
        .collectAsState(initial = emptyList<Site>())
    val ctx = LocalContext.current
    var sitesOpen by remember { mutableStateOf(false) }
    fun openSite(site: Site) {
        onDismiss()
        runCatching {
            ctx.startActivity(
                Intent(ctx, WebViewActivity::class.java).apply {
                    putExtra("url", site.url)
                    putExtra("title", site.name)
                }
            )
        }
    }
    var showFolderDialog by remember { mutableStateOf(false) }
    var folderName by remember { mutableStateOf("") }
    var folderToDelete by remember { mutableStateOf<ProviderFolder?>(null) }
    // What "Save as folder" would save: the ticked rows that ARE extensions —
    // a collection key is not a provider and has no place in a provider folder.
    val saveable = remember(working) {
        working.filter { !it.startsWith(COLLECTION_PREFIX) }
    }
    val kinds = remember(providers) {
        providers
            .filter { !com.hikari.app.providers.UniversalScraper.isAutoSite(it.config) }
            .map { it.config.type }
            .distinct()
            .sortedBy { it.groupLabel }
    }
    // "Cloned" pseudo-kind: every clone-site copy, whatever its engine.
    val clonesExist = remember(providers) {
        providers.any { com.hikari.app.data.CloneHosts.isClone(it.config) }
    }
    val autoSitesExist = remember(providers) {
        providers.any { com.hikari.app.providers.UniversalScraper.isAutoSite(it.config) }
    }
    // Chip order: the user's saved order first, anything new appended.
    val savedChipOrder by remember { app.store.providerKindOrderFlow() }
        .collectAsState(initial = emptyList())
    val defaultChipKeys = remember(kinds, clonesExist, autoSitesExist, sites) {
        buildList {
            add("ALL")
            kinds.forEach { add(it.name) }
            if (autoSitesExist) add("AUTO_SITE")
            if (clonesExist) add("CLONED")
            if (sites.isNotEmpty()) add("WEBSITES")
        }
    }
    val orderedChipKeys = remember(defaultChipKeys, savedChipOrder) {
        savedChipOrder.filter { it in defaultChipKeys } + (defaultChipKeys - savedChipOrder.toSet())
    }
    var liveChipOrder by remember(orderedChipKeys) { mutableStateOf(orderedChipKeys) }
    var dragChip by remember { mutableStateOf<String?>(null) }
    val pinOrder = remember(pinned) { pinned.withIndex().associate { (i, id) -> id to i } }
    // Engine + repository for the plain rows below. The sheet's rows say
    // nothing but the extension's name, and an install list with four "AniKoto"
    // entries from four different repos gives the user nothing to choose by —
    // the repo is what tells them apart (see [RepoProvenance]).
    // Repo provenance for the plain rows below. When the caller hoisted the map
    // we use it; otherwise (Search) it is computed here from the same inputs.
    // `remember` is called unconditionally — with the provided map the computed
    // half is an empty map — because a conditional `remember` would change the
    // sheet's composition structure between its two callers.
    val repos by remember { app.store.reposFlow() }.collectAsState(initial = emptyList())
    val computedRepoNames = remember(providers, repos) {
        if (repoNameByProvider != null) emptyMap()
        else RepoProvenance.nameMap(providers.map { it.config }, repos)
    }
    val repoLabels = repoNameByProvider ?: computedRepoNames
    // One row per EXTENSION. An Aniyomi/manga pack publishes many sources under
    // one name (AnimeWorld India is nine: a generic feed plus
    // Bengali/English/Hindi/Japanese/Malayalam/Marathi/Tamil/Telugu), and one
    // row per source is what made one installed extension look like nine
    // installs. [ProviderPacks] folds them into the extension's own row; its
    // sources are a caret away and can still be picked one by one.
    val packs = remember(providers, query, filter, clonesOnly, autoOnly, pinOrder) {
        val narrowed = providers.filter {
            when {
                clonesOnly -> com.hikari.app.data.CloneHosts.isClone(it.config)
                autoOnly -> com.hikari.app.providers.UniversalScraper.isAutoSite(it.config)
                filter == null -> true
                else -> it.config.type == filter && !com.hikari.app.providers.UniversalScraper.isAutoSite(it.config)
            }
        }
        val matches = if (query.isBlank()) narrowed
        else narrowed.filter { it.config.name.contains(query, ignoreCase = true) }
        val ordered = matches.sortedWith(
            compareBy({ pinOrder[it.config.id] ?: Int.MAX_VALUE }, { it.config.name.lowercase() })
        )
        ProviderPacks.rows(ordered)
    }
    // Which extension rows are opened to show their sources. Keyed by the row's
    // own key, so the state survives the list re-sorting under it.
    var expanded by remember { mutableStateOf(emptySet<String>()) }
    var cataloguesOpen by remember { mutableStateOf(false) }
    val shownCollections = remember(collections, query) {
        if (query.isBlank()) collections
        else collections.filter { it.name.contains(query, ignoreCase = true) }
    }
    if (showFolderDialog) {
        AlertDialog(
            onDismissRequest = { showFolderDialog = false },
            shape = if (com.hikari.app.ui.theme.isExpressiveUi()) RoundedCornerShape(28.dp) else androidx.compose.material3.AlertDialogDefaults.shape,
            containerColor = if (com.hikari.app.ui.theme.isExpressiveUi()) MaterialTheme.colorScheme.surfaceContainerLow else androidx.compose.material3.AlertDialogDefaults.containerColor,
            title = { Text(tr("Save as folder")) },
            text = {
                Column {
                    Text(
                        I18n.t(
                            if (saveable.size == 1) "%s extension will be saved in this folder"
                            else "%s extensions will be saved in this folder"
                        ).replace("%s", saveable.size.toString()),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = folderName,
                        onValueChange = { folderName = it },
                        placeholder = { Text(tr("e.g. Daily")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = folderName.isNotBlank(),
                    onClick = {
                        val name = folderName.trim()
                        showFolderDialog = false
                        if (name.isNotBlank()) {
                            scope.launch {
                                runCatching { app.store.saveProviderFolder(name, saveable) }
                            }
                        }
                    },
                ) { Text(tr("Save")) }
            },
            dismissButton = {
                TextButton(onClick = { showFolderDialog = false }) { Text(tr("Cancel")) }
            },
        )
    }
    folderToDelete?.let { victim ->
        AlertDialog(
            onDismissRequest = { folderToDelete = null },
            shape = if (com.hikari.app.ui.theme.isExpressiveUi()) RoundedCornerShape(28.dp) else androidx.compose.material3.AlertDialogDefaults.shape,
            containerColor = if (com.hikari.app.ui.theme.isExpressiveUi()) MaterialTheme.colorScheme.surfaceContainerLow else androidx.compose.material3.AlertDialogDefaults.containerColor,
            title = { Text(tr("Delete this folder?")) },
            text = {
                Text(
                    I18n.t("%s is only a shortcut — its extensions stay installed.")
                        .replace("%s", victim.name)
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    folderToDelete = null
                    scope.launch { runCatching { app.store.removeProviderFolder(victim.name) } }
                }) { Text(tr("Delete")) }
            },
            dismissButton = {
                TextButton(onClick = { folderToDelete = null }) { Text(tr("Cancel")) }
            },
        )
    }

    // Reference Select-Provider shape (see the desktop client's
    // ProviderSelectionDialog): a WIDE dialog — title + subtitle on the left,
    // the "All Plugins (Global)" pill top-right — a full-width filter below,
    // then the providers SIDE BY SIDE in a grid of icon+name+type cards, the
    // pick tinted purple. A tap picks and closes; a hold ticks into the
    // multi-pick without closing. The user's own folders, catalogues and
    // trackers stay: the same picker, drawn full-width above the grid.
    // (The Manage-feed mixer box is TV-only — TV opens TvManageFeedDialog
    // from its own header. The phone mixes with hold-to-multi + Done.)
    val isExprSheet = com.hikari.app.ui.theme.isExpressiveUi() && !com.hikari.app.tv.TvMode.current()
    val premSheet = (isPremiumUi() || isExprSheet) && !com.hikari.app.tv.TvMode.current()
    val pal = if (premSheet) rememberPremiumPalette() else null
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        val sheetShape = RoundedCornerShape(if (isExprSheet) 28.dp else if (premSheet) 26.dp else 20.dp)
        Surface(
            shape = sheetShape,
            color = if (isExprSheet) MaterialTheme.colorScheme.surfaceContainerLow
                else if (premSheet) Color.Transparent else MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
            modifier = Modifier
                .fillMaxWidth(0.97f)
                .widthIn(max = 800.dp)
                .fillMaxHeight(0.92f)
                .heightIn(min = 240.dp, max = 780.dp)
                .then(
                    when {
                        isExprSheet -> Modifier.clip(sheetShape)
                        premSheet && pal != null -> Modifier
                            .premiumSheetEnter()
                            .clip(sheetShape)
                            .background(pal.sheetBrush)
                            .border(1.dp, pal.rimBrush, sheetShape)
                        else -> Modifier
                    }
                ),
        ) {
            Box(Modifier.fillMaxWidth()) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            tr("Select Provider"),
                            style = if (premSheet) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            if (multi) {
                                if (working.isEmpty()) tr("Tap the sources to show on Home, then Done.")
                                else I18n.t("%s sources picked — tap more, then Done.")
                                    .replace("%s", working.size.toString())
                            } else {
                                tr("Choose a dedicated provider or search across all installed plugins")
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    if (premSheet) {
                        PremiumActionPill(
                            label = tr("All Plugins (Global)"),
                            primary = false,
                            onClick = { if (multi) onDone(emptyList()) else onPick(null) },
                            contentPadding = PaddingValues(horizontal = 13.dp, vertical = 8.dp),
                        )
                    } else {
                        FilledTonalButton(
                            onClick = { if (multi) onDone(emptyList()) else onPick(null) },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            Text(
                                tr("All Plugins (Global)"),
                                fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                if (premSheet) {
                    GlassSearchField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = tr("Filter providers..."),
                        height = 46.dp,
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium,
                        placeholder = {
                            Text(
                                tr("Filter providers..."),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        },
                        leadingIcon = {
                            Icon(
                                Icons.Filled.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .tvTextFieldKeys(query),
                    )
                }
                val shownSites = remember(sites, query) {
                    if (query.isBlank()) sites
                    else sites.filter {
                        it.name.contains(query, ignoreCase = true) ||
                            it.url.contains(query, ignoreCase = true)
                    }
                }
                if (kinds.isNotEmpty() || autoSitesExist || sites.isNotEmpty()) {
                    // Engine chips: press-hold 0.5s, then drag left/right and
                    // drop anywhere — the order saves and stays until moved
                    // again. Same order in Home + Search (one shared key).
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        val chipKeys = if (liveChipOrder.isEmpty()) orderedChipKeys else liveChipOrder
                        chipKeys.forEach { key ->
                            var chipOx by remember(key) { mutableStateOf(0f) }
                            val label = when (key) {
                                "ALL" -> tr("All")
                                "AUTO_SITE" -> tr("Auto Extension")
                                "CLONED" -> tr("Cloned")
                                "WEBSITES" -> tr("Websites")
                                else -> runCatching { ProviderType.valueOf(key).groupLabel }.getOrNull() ?: key
                            }
                            val selected = when (key) {
                                "ALL" -> filter == null && !clonesOnly && !autoOnly
                                "AUTO_SITE" -> autoOnly
                                "CLONED" -> clonesOnly
                                "WEBSITES" -> sitesOpen
                                else -> runCatching { filter == ProviderType.valueOf(key) }.getOrDefault(false) && !clonesOnly && !autoOnly
                            }
                            Box(
                                Modifier
                                    .offset { IntOffset(chipOx.roundToInt(), 0) }
                                    .zIndex(if (dragChip == key) 1f else 0f)
                                    .pointerInput(key) {
                                        var acc = 0f
                                        detectDragGesturesAfterLongPress(
                                            onDragStart = { dragChip = key; acc = 0f; chipOx = 0f },
                                            onDrag = { change, amt ->
                                                change.consume()
                                                acc += amt.x
                                                chipOx = acc
                                                val idx = liveChipOrder.indexOf(key)
                                                if (acc > 90f && idx >= 0 && idx < liveChipOrder.lastIndex) {
                                                    liveChipOrder = liveChipOrder.toMutableList().also {
                                                        it.add(idx + 1, it.removeAt(idx))
                                                    }
                                                    acc = 0f
                                                    chipOx = 0f
                                                } else if (acc < -90f && idx > 0) {
                                                    liveChipOrder = liveChipOrder.toMutableList().also {
                                                        it.add(idx - 1, it.removeAt(idx))
                                                    }
                                                    acc = 0f
                                                    chipOx = 0f
                                                }
                                            },
                                            onDragEnd = {
                                                dragChip = null
                                                chipOx = 0f
                                                val order = liveChipOrder.ifEmpty { orderedChipKeys }
                                                scope.launch {
                                                    runCatching { app.store.setProviderKindOrder(order) }
                                                }
                                            },
                                            onDragCancel = { dragChip = null; chipOx = 0f },
                                        )
                                    },
                            ) {
                                FilterChipLine(
                                    label = label,
                                    selected = selected,
                                    onClick = {
                                        when (key) {
                                            "ALL" -> { onFilter(null); onClonesOnly(false); onAutoOnly(false) }
                                            "AUTO_SITE" -> { onAutoOnly(!autoOnly); onClonesOnly(false); onFilter(null) }
                                            "CLONED" -> { onClonesOnly(!clonesOnly); onAutoOnly(false); onFilter(null) }
                                            "WEBSITES" -> { sitesOpen = !sitesOpen }
                                            else -> runCatching { ProviderType.valueOf(key) }.getOrNull()?.let { t ->
                                                onClonesOnly(false)
                                                onAutoOnly(false)
                                                onFilter(if (filter == t) null else t)
                                            }
                                        }
                                    },
                                )
                            }
                        }
                    }
                    if (sitesOpen) {
                        Column(
                            Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            if (shownSites.isEmpty()) {
                                Text(
                                    tr("No websites saved yet — add them in Extensions → Webview sites."),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                                )
                            }
                            shownSites.forEach { site ->
                                Surface(
                                    onClick = { openSite(site) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                ) {
                                    Row(
                                        Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            Icons.Filled.Public,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                site.name,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                site.url,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                val packByKey = remember(packs) { packs.associateBy { it.key } }
                val packCells: List<Pair<String, Int>> = remember(packs, expanded) {
                    packs.flatMap { pack ->
                        val self = listOf(pack.key to -1)
                        if (pack.isPack && pack.key in expanded) {
                            self + pack.members.mapIndexed { i, _ -> pack.key to i }
                        } else self
                    }
                }
                LazyVerticalGrid(
                    // Phones always list one provider per row; the adaptive
                    // grid is the TV look (wide screens fit 2+ columns).
                    columns = if (com.hikari.app.tv.TvMode.isTv) GridCells.Adaptive(minSize = 160.dp)
                    else GridCells.Fixed(1),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    // Bottom clearance for the floating pills below: the last
                    // row scrolls fully clear of them, like a footer pad.
                    contentPadding = PaddingValues(bottom = 84.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .heightIn(min = 60.dp, max = 560.dp),
                ) {
                if (shownCollections.isNotEmpty()) {
                    if (!premSheet) item(span = { GridItemSpan(maxLineSpan) }) {
                        PickerSectionLabel(tr("Personal catalogues"))
                    }
                    item(key = "personal-catalogues", span = { GridItemSpan(maxLineSpan) }) {
                        PickerRow(
                            label = tr("Personal catalogues"),
                            isSelected = false,
                            multi = false,
                            leadingIcon = Icons.Filled.Folder,
                            supporting = I18n.t("%s catalogues").replace(
                                "%s", shownCollections.size.toString()
                            ),
                            expandable = true,
                            expanded = cataloguesOpen,
                            onToggleExpand = { cataloguesOpen = !cataloguesOpen },
                            onClick = { cataloguesOpen = !cataloguesOpen },
                        )
                    }
                    if (cataloguesOpen) {
                    items(shownCollections, key = { "collection|${it.id}" }, span = { GridItemSpan(maxLineSpan) }) { c ->
                        val key = "$COLLECTION_PREFIX${c.id}"
                        val ticked = key in working
                        PickerRow(
                            label = c.name,
                            isSelected = if (multi) ticked else selection.contains(key),
                            multi = multi,
                            supporting = if (c.folders.isEmpty()) tr("No folders yet")
                            else c.folders.joinToString(" · ") { it.name },
                            onLongClick = {
                                if (!multi) {
                                    multi = true
                                    working = (selection + key).distinct()
                                }
                            },
                            onClick = {
                                if (multi) {
                                    working = if (ticked) working - key
                                    else working + key
                                } else {
                                    onPick(key)
                                }
                            },
                        )
                    }
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        PickerRow(
                            label = tr("Manage collections"),
                            isSelected = false,
                            leadingIcon = Icons.Filled.Tune,
                            showDivider = false,
                            onClick = onManageCollections,
                        )
                    }
                    } // cataloguesOpen
                }
                if (folders.isNotEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        PickerSectionLabel(tr("Your folders"))
                    }
                    items(folders, key = { "pfolder|${it.name}" }, span = { GridItemSpan(maxLineSpan) }) { folder ->
                        val ids = folder.ids
                        val allOn = ids.isNotEmpty() && ids.all { it in working }
                        val anyOn = ids.any { it in working }
                        PickerRow(
                            label = folder.name,
                            isSelected = if (multi) allOn
                            else ids.isNotEmpty() && selection.containsAll(ids),
                            multi = multi,
                            leadingIcon = Icons.Filled.Folder,
                            supporting = I18n.t(
                                if (ids.size == 1) "%s extension — tap to show it on Home"
                                else "%s extensions — tap to show them all on Home"
                            ).replace("%s", ids.size.toString()),
                            onDelete = { folderToDelete = folder },
                            onClick = {
                                if (multi) {
                                    working = if (anyOn) (working - ids.toSet()).distinct()
                                    else (working + ids).distinct()
                                } else {
                                    onDone(ids)
                                }
                            },
                        )
                    }
                }
                if (connectedTrackers.isNotEmpty()) {
                    if (!premSheet) item(span = { GridItemSpan(maxLineSpan) }) { PickerSectionLabel(tr("Trackers")) }
                    item(key = "trackers-parent", span = { GridItemSpan(maxLineSpan) }) {
                        PickerRow(label = tr("Trackers"), isSelected = false, multi = false, leadingIcon = Icons.Filled.List,
                            supporting = I18n.t("%s connected").replace("%s", connectedTrackers.size.toString()),
                            expandable = true, expanded = "__trackers__" in expanded,
                            onToggleExpand = { expanded = if ("__trackers__" in expanded) expanded - "__trackers__" else expanded + "__trackers__" },
                            onClick = { expanded = if ("__trackers__" in expanded) expanded - "__trackers__" else expanded + "__trackers__" })
                    }
                    if ("__trackers__" in expanded) {
                        items(connectedTrackers, key = { "tracker:" + it.kind.key }, span = { GridItemSpan(maxLineSpan) }) { account ->
                            val key = TRACKER_PREFIX + account.kind.key
                            PickerRow(label = account.kind.label, isSelected = if (multi) key in working else selection.contains(key), multi = multi,
                                supporting = account.user.ifBlank { tr("Connected") },
                                onLongClick = { if (!multi) { multi = true; working = (selection + key).distinct() } },
                                onClick = { if (multi) working = if (key in working) working - key else (working + key).distinct() else onPick(key) })
                        }
                    }
                }
                item(span = { GridItemSpan(maxLineSpan) }) { PickerSectionLabel(tr("Providers")) }
                item(key = "providers-hold-hint", span = { GridItemSpan(maxLineSpan) }) {
                    Text(
                        tr("Hold any provider for half a second to select more than one."),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 10.dp, top = 2.dp, bottom = 4.dp),
                    )
                }
                items(
                    packCells,
                    key = { (k, i) ->
                        if (i < 0) "pack|$k"
                        else "packmember|${packByKey[k]?.members?.getOrNull(i)?.config?.id ?: "$k|$i"}"
                    }
                ) { (k, i) ->
                    val pack = packByKey[k] ?: return@items
                    val member = if (i >= 0) pack.members.getOrNull(i) else null
                    if (member != null) {
                        val mkey = member.config.id
                        val mticked = mkey in working
                        TvProviderCard(
                            modifier = if (premSheet) Modifier.premiumAppear() else Modifier,
                            name = if (pack.cross) pack.memberEngine(i).ifBlank { pack.memberLabel(i) } else pack.memberLabel(i),
                            supporting = listOf(
                                member.config.type.groupLabel,
                                repoLabels[mkey]?.takeIf { it.isNotBlank() },
                            ).filterNotNull().filter { it.isNotBlank() }
                                .distinct().joinToString(" · ")
                                .ifBlank { null },
                            selected = if (multi) mticked else selection.contains(mkey),
                            // The plugin's own banked language first (CloudStream
                            // MainAPI.lang — exact, e.g. Anime4i → GB); the
                            // language-named pack detail only as fallback.
                            flag = member.config.lang?.let { ProviderFlags.flagFor(it) }
                                ?: ProviderFlags.flagFor(pack.memberLabel(i)),
                            langCode = SourceLangs.codeOf(member),
                            icon = {
                                TvProviderIcon(
                                    iconUrl = member.config.iconUrl,
                                    name = member.config.name,
                                    size = if (com.hikari.app.ui.theme.isExpressiveUi() && !com.hikari.app.tv.TvMode.current()) 36.dp else 28.dp,
                                )
                            },
                            onClick = {
                                if (multi) {
                                    working = if (mticked) working - mkey
                                    else working + mkey
                                } else {
                                    onPick(mkey)
                                }
                            },
                            onHold = {
                                if (!multi) {
                                    multi = true
                                    working = (selection + mkey).distinct()
                                }
                            },
                            trailing = {
                                if (pinOrder.containsKey(mkey) || multi) {
                                    IconButton(
                                        onClick = { scope.launch { app.store.togglePinnedProvider(mkey) } },
                                        modifier = Modifier.size(32.dp),
                                    ) {
                                        Icon(
                                            Icons.Filled.PushPin,
                                            contentDescription = tr("Pin to the top of this list"),
                                            tint = if (pinOrder.containsKey(mkey)) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            },
                        )
                    } else {
                    val key = pack.key
                    val streamOnly =
                        com.hikari.app.providers.StremioAddon.streamOnlyAddons[key] == true
                    val ids = pack.members.map { it.config.id }
                    val tickedIds = ids.filter { it in working }
                    val ticked = tickedIds.isNotEmpty()
                    val allTicked = tickedIds.size == ids.size
                    val isPinned = pinOrder.containsKey(key)
                    val open = key in expanded
                    // Same-name installs from different repos are told apart by
                    // the repo tag after the name, like the reference ("(repo)").
                    val dupTag = if (packs.count { it.label == pack.label } > 1) {
                        repoLabels[pack.primary.config.id]?.takeIf { it.isNotBlank() }?.let { "($it)" }
                    } else null
                    TvProviderCard(
                        modifier = if (premSheet) Modifier.premiumAppear() else Modifier,
                        name = pack.label,
                        supporting = when {
                            streamOnly -> I18n.t("%s addon · browses TMDB").replace(
                                "%s",
                                pack.primary.config.type.groupLabel,
                            )
                            !pack.isPack -> repoLabels[pack.primary.config.id]
                                ?.let { "${pack.primary.config.type.groupLabel} · $it" }
                            // In multi-select the card is a checkbox for a whole
                            // extension, so it says how much of the pack is on.
                            multi && ticked && !allTicked -> I18n.t("%s of %s picked")
                                .replaceFirst("%s", tickedIds.size.toString())
                                .replaceFirst("%s", ids.size.toString())
                            else -> {
                                val base = pack.countLabel +
                                    (pack.detailLabel.takeIf { it.isNotBlank() }?.let { " · $it" } ?: "")
                                val packRepos = pack.members
                                    .mapNotNull { repoLabels[it.config.id]?.takeIf { r -> r.isNotBlank() } }
                                    .distinct()
                                if (packRepos.isEmpty()) base
                                else if (packRepos.size == 1) "$base · ${packRepos[0]}"
                                else "$base · ${packRepos[0]} · +${packRepos.size - 1}"
                            }
                        },
                        tag = dupTag,
                        selected = if (multi) ticked else selection.contains(key),
                        flag = pack.primary.config.lang?.let { ProviderFlags.flagFor(it) }
                            ?: ProviderFlags.flagForPack(pack),
                        langCode = SourceLangs.codeOf(pack.primary),
                        icon = {
                            TvProviderIcon(
                                iconUrl = pack.primary.config.iconUrl,
                                name = pack.label,
                                size = if (com.hikari.app.ui.theme.isExpressiveUi() && !com.hikari.app.tv.TvMode.current()) 36.dp else 28.dp,
                            )
                        },
                        onClick = {
                            if (multi) {
                                working = if (ticked) working - ids.toSet()
                                else (working + ids).distinct()
                            } else {
                                if (pack.cross && !open) expanded = expanded + key
                                else onPick(key)
                            }
                        },
                        onHold = {
                            if (!multi) {
                                multi = true
                                working = (selection + key).distinct()
                            }
                        },
                        trailing = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (isPinned || multi) {
                                    IconButton(
                                        onClick = { scope.launch { app.store.togglePinnedProvider(key) } },
                                        modifier = Modifier.size(32.dp),
                                    ) {
                                        Icon(
                                            Icons.Filled.PushPin,
                                            contentDescription = tr(
                                                if (isPinned) "Unpin this extension"
                                                else "Pin to the top of this list"
                                            ),
                                            tint = if (isPinned) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                                if (pack.isPack) {
                                    IconButton(
                                        onClick = { expanded = if (open) expanded - key else expanded + key },
                                        modifier = Modifier.size(32.dp),
                                    ) {
                                        Icon(
                                            if (open) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                            contentDescription = tr(
                                                if (open) "Hide this extension's sources"
                                                else "Show this extension's sources"
                                            ),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        },
                    )
                    } // else: the pack's own card is above; open members are cells above too
                }
                if (packs.isEmpty() && query.isNotBlank()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Text(
                            I18n.t("No extension matches \"$query\""),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 16.dp)
                        )
                    }
                }
                }
                } // Column: the grid's own height ends here
                if (premSheet) {
                    // Fade the list out under the buttons so nothing ever
                    // collides with Close / Done.
                    val fadeColor = if (com.hikari.app.ui.theme.isExpressiveUi() || pal == null) {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    } else pal.sheetBottom
                    Box(
                        Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(104.dp)
                            .background(
                                androidx.compose.ui.graphics.Brush.verticalGradient(
                                    listOf(Color.Transparent, fadeColor.copy(alpha = 0.97f))
                                )
                            )
                    )
                }
                Row(
                    Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 20.dp, bottom = 16.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (multi && saveable.isNotEmpty()) {
                        if (premSheet) {
                            PremiumActionPill(
                                label = tr("Save as folder"),
                                primary = false,
                                onClick = { folderName = ""; showFolderDialog = true },
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp),
                            )
                        } else {
                            FilledTonalButton(
                                onClick = { folderName = ""; showFolderDialog = true },
                                shape = RoundedCornerShape(50),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                modifier = Modifier.shadow(6.dp, RoundedCornerShape(50)),
                            ) {
                                Text(tr("Save as folder"))
                            }
                        }
                    }
                    if (multi) {
                        Spacer(Modifier.width(8.dp))
                        if (premSheet) {
                            PremiumActionPill(
                                label = tr("Done"),
                                icon = Icons.Filled.Check,
                                primary = true,
                                onClick = { onDone(working) },
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 9.dp),
                            )
                        } else {
                            Button(
                                onClick = { onDone(working) },
                                shape = RoundedCornerShape(50),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                modifier = Modifier.shadow(6.dp, RoundedCornerShape(50)),
                            ) {
                                Icon(
                                    Icons.Filled.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(tr("Done"))
                            }
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    if (premSheet) {
                        PremiumActionPill(
                            label = tr("Close"),
                            primary = false,
                            onClick = onDismiss,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 9.dp),
                        )
                    } else {
                        FilledTonalButton(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(50),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            modifier = Modifier.shadow(6.dp, RoundedCornerShape(50)),
                        ) {
                            Text(tr("Close"))
                        }
                    }
                }
            } // Box
        } // Surface
    } // Dialog
}

@Composable
private fun FilterChipLine(label: String, selected: Boolean, onClick: () -> Unit) {
    // Television chips read muted-on-black with a hairline edge (desktop
    // language); phones keep the outline chip, or sculpted pill in Premium UI.
    val tvChip = com.hikari.app.tv.TvMode.current()
    val isExprChip = !tvChip && com.hikari.app.ui.theme.isExpressiveUi()
    val prem = !tvChip && (isPremiumUi() || isExprChip)
    if (isExprChip) {
        val cs = MaterialTheme.colorScheme
        Box(
            modifier = Modifier
                .padding(vertical = 2.dp)
                .clip(RoundedCornerShape(50))
                .background(if (selected) cs.primaryContainer else cs.surfaceContainerHigh)
                .clickable(onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 7.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) cs.onPrimaryContainer else cs.onSurfaceVariant,
            )
        }
        return
    }
    if (prem) {
        val pal = rememberPremiumPalette()
        Box(
            modifier = Modifier
                .padding(vertical = 2.dp)
                .clip(RoundedCornerShape(50))
                .then(
                    if (selected) Modifier.background(pal.accentBrush)
                    else Modifier
                        .background(pal.pillBg)
                        .border(1.dp, pal.pillBorder, RoundedCornerShape(50))
                )
                .premiumPressScale()
                .clickable(onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 7.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) pal.onAccent else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        return
    }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
        border = if (selected) null else BorderStroke(
            1.dp,
            if (tvChip) com.hikari.app.tv.TvDesktop.GlassEdge
            else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
        ),
        modifier = Modifier.padding(vertical = 2.dp),
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) MaterialTheme.colorScheme.onPrimary
            else if (tvChip) com.hikari.app.tv.TvDesktop.TextMuted
            else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
        )
    }
}

/** An all-caps section heading inside the picker ("Collections", "Providers"). */
@Composable
private fun PickerSectionLabel(text: String) {
    val isExprLbl = com.hikari.app.ui.theme.isExpressiveUi() && !com.hikari.app.tv.TvMode.current()
    if (isExprLbl) {
        val cs = MaterialTheme.colorScheme
        Row(
            Modifier.padding(top = 18.dp, bottom = 4.dp, start = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(width = 4.dp, height = 14.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(cs.primary)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text.uppercase(),
                style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.4.sp),
                fontWeight = FontWeight.Bold,
                color = cs.primary,
            )
        }
        return
    }
    if (isPremiumUi() && !com.hikari.app.tv.TvMode.current()) {
        val pal = rememberPremiumPalette()
        Row(
            Modifier.padding(top = 18.dp, bottom = 2.dp, start = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(width = 3.dp, height = 14.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(
                        androidx.compose.ui.graphics.Brush.verticalGradient(
                            listOf(pal.accentStart, pal.accentEnd)
                        )
                    )
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text.uppercase(),
                style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.6.sp),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        return
    }
    Text(
        text.uppercase(),
        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 12.dp, bottom = 2.dp),
    )
}

@Composable
private fun TvProviderStrip(
    providers: List<ContentProvider>,
    selection: List<String>,
    onPickSingle: (String) -> Unit,
    onPickAll: () -> Unit,
    onToggleMulti: (String) -> Unit,
    onOpenPicker: () -> Unit,
) {
    LazyRow(
        Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 12.dp, top = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        item(key = "tv-prov-all") {
            TvProviderChip(
                label = tr("All"),
                selected = selection.isEmpty(),
                onClick = onPickAll,
                onHold = null,
            )
        }
        items(providers, key = { "tv-prov-" + it.config.id }) { p ->
            val id = p.config.id
            TvProviderChip(
                label = p.config.name,
                selected = id in selection,
                onClick = { onPickSingle(id) },
                onHold = { onToggleMulti(id) },
            )
        }
        item(key = "tv-prov-more") {
            TvProviderChip(
                label = "▦",
                selected = false,
                onClick = onOpenPicker,
                onHold = null,
            )
        }
    }
}

@Composable
private fun TvProviderChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    onHold: (() -> Unit)?,
) {
    val latestClick by rememberUpdatedState(onClick)
    val latestHold by rememberUpdatedState(onHold)
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(
                if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.surface.copy(alpha = 0.5f)
            )
            .then(
                if (latestHold == null) Modifier.clickable(onClick = onClick)
                else Modifier.tvPress(onClick = { latestClick() }, onHold = { latestHold?.invoke() })
            )
            .padding(horizontal = 14.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) MaterialTheme.colorScheme.onPrimary
            else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

@Composable
private fun PickerRow(
    label: String,
    isSelected: Boolean,
    supporting: String? = null,
    leadingIcon: ImageVector? = null,
    /** ISO country code for the real flag image in front of the name (the
     *  reference provider list's flags) — null draws no flag. */
    flagCode: String? = null,
    showDivider: Boolean = true,
    multi: Boolean = false,
    pinned: Boolean = false,
    /** Draw the caret that opens this row's own sources (an Aniyomi/manga
     *  extension's pack — see [com.hikari.app.ui.ProviderPacks]). */
    expandable: Boolean = false,
    /** Whether those sources are on screen right now. */
    expanded: Boolean = false,
    onToggleExpand: (() -> Unit)? = null,
    onTogglePin: (() -> Unit)? = null,
    /** A folder's own delete, drawn like the pin: its own tap target, so
     *  removing a folder can never be mistaken for choosing it. */
    onDelete: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit,
) {
    val latestClick by rememberUpdatedState(onClick)
    val latestHold by rememberUpdatedState(onLongClick)
    val isExprRow = com.hikari.app.ui.theme.isExpressiveUi() && !com.hikari.app.tv.TvMode.current()
    val prem = (isPremiumUi() || isExprRow) && !com.hikari.app.tv.TvMode.current()
    val pal = rememberPremiumPalette()
    val rowShape = RoundedCornerShape(if (isExprRow) 22.dp else if (prem) 20.dp else 10.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .then(
                if (com.hikari.app.tv.TvMode.current()) Modifier
                else Modifier.scrollReveal(RevealAxis.Vertical)
            )
            .then(if (prem && !isExprRow) Modifier.premiumAppear() else Modifier)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .then(if (prem && !isExprRow) Modifier.premiumPressScale() else Modifier)
                .clip(rowShape)
                .then(
                    when {
                        isExprRow -> Modifier.background(
                            if (isSelected) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceContainerLow
                        )
                        prem -> Modifier
                            .background(pal.cardBrush)
                            .background(
                                if (isSelected) pal.accentStart.copy(alpha = 0.14f) else Color.Transparent
                            )
                            .border(
                                1.dp,
                                if (isSelected) pal.accentStart.copy(alpha = 0.75f) else pal.rimBottom,
                                rowShape,
                            )
                        else -> Modifier.background(
                            if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                            else Color.Transparent
                        )
                    }
                )
                .then(
                    if (onLongClick == null) Modifier.clickable(onClick = onClick)
                    else Modifier
                        // `pointerInput` is invisible to the focus system, so a
                        // remote could not enter this list at all; `tvPress`
                        // adds the focus target and the centre press the pointer
                        // gesture never had (see the report in its own doc).
                        // `previewPass = false`: the row contains its own
                        // controls — the pin and the pack caret are clickables
                        // at its right end — and a press aimed at one of those
                        // must be theirs, not the row's (the row would otherwise
                        // pick the provider while the user was pressing Pin).
                        // `onHold` is the remote's half-second hold: without it
                        // a TV user could never multi-pick, because the press
                        // used to fire on KeyDown and a hold was just a tap.
                        .tvPress(previewPass = false, onClick = { latestClick() }, onHold = { latestHold?.invoke() })
                        .pointerInput(label, multi) {
                            holdOrTap({ latestHold?.invoke() }, { latestClick() })
                        }
                )
                .padding(
                    horizontal = if (isExprRow) 16.dp else if (prem) 14.dp else 10.dp,
                    vertical = if (isExprRow) 15.dp else if (prem) 14.dp else 13.dp,
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (flagCode != null) {
                FlagIcon(code = flagCode, size = 22.dp)
                Spacer(Modifier.width(10.dp))
            }
            if (leadingIcon != null) {
                if (isExprRow) {
                    Box(
                        Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            leadingIcon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                } else if (prem) {
                    val tile = RoundedCornerShape(14.dp)
                    Box(
                        Modifier
                            .size(44.dp)
                            .clip(tile)
                            .background(pal.elevatedBrush)
                            .border(1.dp, pal.rimBrush, tile),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            leadingIcon,
                            contentDescription = null,
                            tint = pal.accentStart,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                } else {
                    Icon(
                        leadingIcon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                }
            }
            Column(Modifier.weight(1f)) {
                Text(
                    label,
                    style = if (prem) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
                    fontWeight = if (isSelected) FontWeight.Bold else if (prem) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!supporting.isNullOrBlank()) {
                    Text(
                        supporting,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (multi && !isSelected) {
                Spacer(Modifier.width(10.dp))
                Box(
                    Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .border(
                            1.5.dp,
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
                            CircleShape,
                        ),
                )
            }
            if (expandable && onToggleExpand != null) {
                Spacer(Modifier.width(4.dp))
                Box(
                    Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onToggleExpand),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = tr(
                            if (expanded) "Hide this extension's sources"
                            else "Show this extension's sources"
                        ),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                        modifier = Modifier.size(19.dp),
                    )
                }
            }
            if (isSelected) {
                Spacer(Modifier.width(10.dp))
                Box(
                    Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Filled.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(13.dp),
                    )
                }
            }
            // A folder's delete, in the same place the pin sits on a provider
            // row: a control on the row, not part of what the row is.
            if (onDelete != null) {
                Spacer(Modifier.width(4.dp))
                Box(
                    Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onDelete),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Filled.DeleteOutline,
                        contentDescription = tr("Delete this folder"),
                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.85f),
                        modifier = Modifier.size(17.dp),
                    )
                }
            }
            if (onTogglePin != null) {
                Spacer(Modifier.width(4.dp))
                Box(
                    Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onTogglePin),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Filled.PushPin,
                        contentDescription = tr(if (pinned) "Unpin" else "Pin to the top"),
                        tint = if (pinned) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                        modifier = Modifier.size(17.dp),
                    )
                }
            }
        }
        if (showDivider && !prem) {
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                modifier = Modifier.padding(start = if (leadingIcon != null) 38.dp else 10.dp),
            )
        }
    }
}

internal const val HOLD_MS = 500L

internal suspend fun PointerInputScope.holdOrTap(
    onHold: () -> Unit,
    onTap: () -> Unit,
) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        var tapped = false
        val completed = withTimeoutOrNull(HOLD_MS) {
            while (true) {
                val event = awaitPointerEvent()
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                if (change.isConsumed) break
                if (!change.pressed) {
                    tapped = true
                    break
                }
                if ((change.position - down.position).getDistance() > viewConfiguration.touchSlop) {
                    break
                }
            }
            true
        }
        when {
            completed == null -> onHold()
            tapped -> onTap()
        }
    }
}

/** The website URL a provider's content actually lives on (for the Cloudflare
 *  verification WebView button). HIKARI providers expose it through their SDK
 *  mainUrl; Stremio/universal use the configured URL; CS3 plugins load theirs
 *  from the plugin dex. Null when unknown — the button is hidden then. */
private fun sourceSiteUrl(file: java.io.File, name: String): String? {
    if (!file.isFile) return null
    val text = runCatching { file.readText() }.getOrNull() ?: return null
    val blocked = setOf("github.com", "raw.githubusercontent.com", "image.tmdb.org", "api.themoviedb.org", "anilist.co", "simkl.com", "trakt.tv", "imdb.com", "google.com", "youtube.com")
    val tokens = name.lowercase().split(Regex("[^a-z0-9]+"))
    // Never return an arbitrary zero-score URL from a Nuvio source file:
    // unrelated catalog URLs such as Cinemeta must not open for another extension.
    val explicit = Regex(
        """(?i)(?:mainUrl|baseUrl|siteUrl|homeUrl|website|domain)\s*[:=]\s*["'](https?://[^"'\s]+)["']"""
    ).findAll(text).mapNotNull { m ->
        val raw = m.groupValues.getOrNull(1) ?: return@mapNotNull null
        val host = runCatching { java.net.URI(raw).host?.lowercase()?.removePrefix("www.") }.getOrNull() ?: return@mapNotNull null
        if (host in blocked) return@mapNotNull null
        "https://" + host + "/"
    }.firstOrNull()
    val scored = Regex("https?://[A-Za-z0-9.-]+").findAll(text).mapNotNull { m ->
        val host = runCatching { java.net.URI(m.value).host?.lowercase()?.removePrefix("www.") }.getOrNull() ?: return@mapNotNull null
        if (host in blocked) return@mapNotNull null
        val score = tokens.count { it.length >= 3 && host.contains(it) }
        if (score <= 0) return@mapNotNull null
        score to "https://" + host + "/"
    }.sortedByDescending { it.first }.map { it.second }.firstOrNull()
    return scored ?: explicit
}

internal fun webUrlFor(p: ContentProvider): String? = when (p.config.type) {
    ProviderType.STREMIO, ProviderType.UNIVERSAL, ProviderType.JELLYFIN, ProviderType.PLEX -> webUrlRootOf(p.config.url)
    ProviderType.SEANIME -> runCatching {
        org.json.JSONObject(p.config.extra.orEmpty()).optString("manifestUrl").takeIf { it.startsWith("http", true) }?.let(::webUrlRootOf)
    }.getOrNull()
    ProviderType.HIKARI -> com.hikari.app.hiki.HikariRuntime.providerFor(p.config)?.mainUrl
    ProviderType.SKYSTREAM -> com.hikari.app.skystream.SkyStreamPluginManager.siteUrlOf(p.config)
    ProviderType.ANIYOMI -> com.hikari.app.aniyomi.AniyomiExtensionManager.siteUrlOf(p.config)
    ProviderType.MANGA -> if (com.hikari.app.sora.SoraMangaProvider.isSoraMangaProviderId(p.config.id)) {
        // Sora manga modules carry their real site in the manifest/module
        // (same as video Sora modules) — never the manifest host.
        runCatching { com.hikari.app.sora.SoraPluginManager.siteUrlOf(p.config) }.getOrNull()
    } else if (com.hikari.app.lnreader.LnReaderProvider.isLnReaderId(p.config.id)) {
        // Novel sources carry no extension to load a site from — the install
        // captured the plugin's own site (see LnReaderPluginManager).
        com.hikari.app.lnreader.LnReaderPluginManager.siteUrlOf(p.config)
    } else {
        com.hikari.app.manga.MangaExtensionManager.siteUrlOf(p.config)
    }
    ProviderType.ANYMEX, ProviderType.ANYMEX_MANGA -> com.hikari.app.anymex.AnymexPluginManager.siteUrlOf(p.config)
    ProviderType.SORA -> runCatching { com.hikari.app.sora.SoraPluginManager.siteUrlOf(p.config) }.getOrNull()?.takeIf { it.isNotBlank() } ?: com.hikari.app.data.CloneHosts.effectiveExtra(p.config)?.takeIf { it.startsWith("http") }?.let { src -> runCatching { val u = java.net.URI(src); u.scheme + "://" + u.host + "/" }.getOrNull() }
    ProviderType.NUVIO -> sourceSiteUrl(java.io.File(p.config.url), p.config.name)
    ProviderType.VEGA -> runCatching {
        val dir = com.hikari.app.providers.vega.VegaPluginManager.dirOf(p.config)
        sourceSiteUrl(java.io.File(dir, "meta.js"), p.config.name)
            ?: sourceSiteUrl(java.io.File(dir, "posts.js"), p.config.name)
            ?: sourceSiteUrl(java.io.File(dir, "stream.js"), p.config.name)
    }.getOrNull()
    ProviderType.ZANGETSU -> com.hikari.app.zangetsu.ZangetsuPluginManager.siteUrlOf(p.config)
    ProviderType.FORK_VIDEO -> runCatching {
        val owner = com.hikari.app.kotatsu.fork.ForkVideoProvider.ownerOf(p.config.id)
        val enum = com.hikari.app.kotatsu.fork.ForkVideoProvider.enumNameOf(p.config.id)
        val domain = if (owner == com.hikari.app.kotatsu.fork.ForkVideoProvider.OWNER_SKEPSUN) {
            com.hikari.app.kotatsu.fork.SkepsunBridge.forSource(enum)?.parserDomain()
        } else {
            com.hikari.app.kotatsu.fork.Hany18hBridge.forSource(enum)?.parserDomain()
        }
        domain?.trim()?.takeIf { it.isNotBlank() }?.let { d ->
            val host = d.trim().removePrefix("https://").removePrefix("http://").substringBefore('/').lowercase()
            if (host.contains(".")) "https://$host/" else null
        }
    }.getOrNull()
    ProviderType.CS3 -> runCatching {
        com.hikari.app.data.CloneHosts.mainOverride(p.config)?.let { return@runCatching it }
        val file = java.io.File(p.config.url); if (!file.exists()) return@runCatching null
        val apis = com.hikari.app.cs3.Cs3PluginManager.apisFor(com.hikari.app.HikariApp.instance, file)
        apis.getOrNull(p.config.id.substringAfterLast("|").toIntOrNull() ?: 0)?.mainUrl?.takeIf { it.startsWith("http") }
    }.getOrNull()?.let { com.hikari.app.data.CloneHosts.rewriteGlobal(it) ?: it }
    else -> null
}

/**
 * The site root of any http(s) URL (a manifest.json tail is stripped, so a
 * Stremio manifest URL yields its addon); null for local paths and blanks.
 */
internal fun webUrlRootOf(raw: String?): String? =
    raw?.takeIf { it.startsWith("http://") || it.startsWith("https://") }?.let {
        runCatching {
            val u = java.net.URI(it)
            val path = u.path.orEmpty().removeSuffix("/")
            val base = if (path.endsWith("/manifest.json", true)) path.dropLast("/manifest.json".length) else path
            u.scheme + "://" + u.authority + if (base.isBlank()) "/" else base
        }.getOrNull()
    }

internal fun webUrlChain(p: ContentProvider, vararg itemUrls: String?): String? {
    for (u in itemUrls) {
        u?.trim()?.takeIf { it.startsWith("http://") || it.startsWith("https://") }?.let {
            com.hikari.app.data.CloneHosts.rewriteGlobal(it)?.let { rw -> return rw }
            return it
        }
    }
    runCatching { webUrlFor(p) }.getOrNull()?.takeIf { it.isNotBlank() }?.let {
        com.hikari.app.data.CloneHosts.rewriteGlobal(it)?.let { rw -> return rw }
        return it
    }
    webUrlRootOf(p.config.url)?.let { return it }
    webUrlRootOf(p.config.extra)?.takeIf { !isScriptArtifactUrl(it) }?.let { return it }
    return null
}

/** An install artifact, not a browsable site page: never a globe target. */
private fun isScriptArtifactUrl(url: String): Boolean {
    val lower = url.lowercase()
    if (lower.endsWith(".js")) return true
    if (lower.contains("/javascript/")) return true
    return false
}

internal suspend fun webUrlChainAsync(p: ContentProvider, vararg itemUrls: String?): String? {
    webUrlChain(p, *itemUrls)?.let { return it }
    if (com.hikari.app.lnreader.LnReaderProvider.isLnReaderId(p.config.id)) {
        runCatching { com.hikari.app.lnreader.LnReaderPluginManager.resolveSite(p.config) }
            .getOrNull()?.takeIf { it.isNotBlank() }?.let { return it }
    }
    return null
}

/** The Home top bar. In [overlay] mode it is drawn on top of the hero banner
 *  (white text/icons so it reads over the backdrop art); otherwise it is a
 *  normal, opaque header above the rows. */
@Composable
private fun HomeHeader(
    selected: String?,
    onSearch: () -> Unit,
    onTranslate: () -> Unit,
    onVerify: () -> Unit,
    overlay: Boolean,
    onMouse: () -> Unit = {},
    mouseOn: Boolean = false,
    providerLabel: String? = null,
    onPickProvider: (() -> Unit)? = null,
    /** Non-null only while the Settings tab is switched off in the bottom bar
     *  (Settings → Taskbar buttons): the bar then has no way into Settings, so
     *  this gear keeps the screen reachable instead of locking the user out. */
    onSettings: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val accent = MaterialTheme.colorScheme.primary
    val isExprHead = com.hikari.app.ui.theme.isExpressiveUi() && !TvMode.current()
    val prem = (isPremiumUi() || isExprHead) && !TvMode.current()
    if (prem) {
        val pal = rememberPremiumPalette()
        val cs = MaterialTheme.colorScheme
        val fg = if (overlay) Color.White else cs.onBackground
        val quiet = if (overlay) Color.White.copy(alpha = 0.72f)
        else cs.onSurfaceVariant
        val dotColor = if (isExprHead) cs.primary else pal.accentStart
        Column(
            modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PremiumIconPill(
                    icon = Icons.Filled.Menu,
                    contentDescription = tr("Menu"),
                    onClick = { com.hikari.app.music.MusicMode.drawerOpen = true },
                    size = 38.dp,
                    tint = quiet,
                )
                Spacer(Modifier.width(12.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        tr("HIKARI"),
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Black,
                        letterSpacing = (-1.8).sp,
                        color = fg,
                        maxLines = 1,
                    )
                    Box(
                        Modifier
                            .padding(start = 3.dp, bottom = 7.dp)
                            .size(6.dp)
                            .background(dotColor, CircleShape)
                    )
                }
                Spacer(Modifier.weight(1f))
                PremiumIconPill(
                    icon = Icons.Filled.Search,
                    contentDescription = tr("Search"),
                    onClick = onSearch,
                    size = 38.dp,
                    tint = fg,
                )
                selected?.let { pid ->
                    val translateOn = com.hikari.app.data.Translator.isOn(pid)
                    Box(
                        Modifier
                            .padding(start = 6.dp)
                            .size(38.dp)
                            .clip(CircleShape)
                            .then(
                                when {
                                    isExprHead && translateOn -> Modifier.background(cs.primaryContainer)
                                    isExprHead -> Modifier.background(cs.surfaceContainerHigh)
                                    translateOn -> Modifier.background(pal.accentStart)
                                    else -> Modifier
                                        .background(pal.pillBg)
                                        .border(0.8.dp, pal.pillBorder, CircleShape)
                                }
                            )
                            .then(if (!isExprHead) Modifier.premiumPressScale() else Modifier)
                            .clickable(onClick = onTranslate),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            tr("A\u3042"),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black,
                            color = when {
                                isExprHead && translateOn -> cs.onPrimaryContainer
                                isExprHead -> fg
                                translateOn -> pal.onAccent
                                else -> fg
                            },
                        )
                    }
                    PremiumIconPill(
                        icon = Icons.Filled.Public,
                        contentDescription = tr("Open this extension's site in a web view"),
                        onClick = onVerify,
                        size = 38.dp,
                        tint = fg,
                    )
                }
                onSettings?.let { open ->
                    PremiumIconPill(
                        icon = Icons.Filled.Settings,
                        contentDescription = tr("Settings"),
                        onClick = open,
                        size = 38.dp,
                        tint = fg,
                    )
                }
            }
            if (onPickProvider != null && !providerLabel.isNullOrBlank()) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(if (isExprHead) RoundedCornerShape(50) else RoundedCornerShape(18.dp))
                        .then(
                            when {
                                overlay -> Modifier
                                    .background(Color.Black.copy(alpha = 0.45f))
                                    .border(0.8.dp, Color.White.copy(alpha = 0.22f), if (isExprHead) RoundedCornerShape(50) else RoundedCornerShape(18.dp))
                                isExprHead -> Modifier.background(cs.surfaceContainerHigh)
                                else -> Modifier
                                    .background(pal.cardBrush)
                                    .border(0.8.dp, pal.pillBorder, RoundedCornerShape(18.dp))
                            }
                        )
                        .then(if (!isExprHead) Modifier.premiumPressScale() else Modifier)
                        .clickable(onClick = onPickProvider)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier
                            .size(6.dp)
                            .background(dotColor, if (isExprHead) CircleShape else RoundedCornerShape(2.dp))
                    )
                    Spacer(Modifier.width(9.dp))
                    Text(
                        providerLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (overlay) Color.White else cs.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(
                        Icons.Filled.ExpandMore,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = if (overlay) Color.White.copy(alpha = 0.85f) else dotColor,
                    )
                }
            }
        }
        return
    }
    val iconTint = if (overlay) Color.White else accent
    val subtitleColor =
        if (overlay) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Hamburger: opens the "Select Provider" drawer (hikari / HIKari music). Not on TV.
        if (!TvMode.current()) {
            IconButton(onClick = { com.hikari.app.music.MusicMode.drawerOpen = true }) {
                Icon(Icons.Filled.Menu, contentDescription = "Select provider", tint = iconTint)
            }
        }
        Column(Modifier.weight(1f)) {
            val studioHeaderCfg = com.hikari.app.customization.HikariCustomStore.config.collectAsState().value
            val titleEl = studioHeaderCfg.headerPlacements.firstOrNull { it.id == "title" }
            val badgeEl = studioHeaderCfg.headerPlacements.firstOrNull { it.id == "badge" }
            val studioHomeTitle = studioHeaderCfg.customAppTitle
            val studioBadge = studioHeaderCfg.headerBadgeText
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 8.dp)) {
                val safeTitleOffset = !com.hikari.app.ui.theme.isExpressiveUi()
                val titleOffX = if (safeTitleOffset) (((titleEl?.xFraction ?: 0.14f) - 0.14f) * 240f).coerceIn(-12f, 12f).dp else 0.dp
                val titleOffY = if (safeTitleOffset) (((titleEl?.yFraction ?: 0.25f) - 0.25f) * 80f).coerceIn(-6f, 6f).dp else 0.dp
                val badgeOffX = if (safeTitleOffset) (((badgeEl?.xFraction ?: 0.45f) - 0.45f) * 240f).coerceIn(-12f, 12f).dp else 0.dp
                val badgeOffY = if (safeTitleOffset) (((badgeEl?.yFraction ?: 0.25f) - 0.25f) * 80f).coerceIn(-6f, 6f).dp else 0.dp
                if (titleEl?.visible != false) {
                    Text(
                        studioHomeTitle.ifBlank { tr("Hikari") },
                        style = MaterialTheme.typography.headlineLarge,
                        fontSize = (MaterialTheme.typography.headlineLarge.fontSize * (titleEl?.scale ?: 1f).coerceIn(0.8f, 1.15f)),
                        fontWeight = FontWeight.ExtraBold,
                        color = accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.offset(x = titleOffX, y = titleOffY),
                    )
                }
                if (badgeEl?.visible != false && studioBadge.isNotBlank() && studioBadge != "SPOTLIGHT") {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        studioBadge,
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = (MaterialTheme.typography.labelSmall.fontSize * (badgeEl?.scale ?: 1f)),
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier
                            .offset(x = badgeOffX, y = badgeOffY)
                            .background(accent, RoundedCornerShape(6.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }
            Text(
                tr("Every stream, one place."),
                style = MaterialTheme.typography.bodyMedium,
                fontSize = 11.sp,
                maxLines = 1,
                color = subtitleColor,
                modifier = Modifier.padding(horizontal = 8.dp)
            )
        }
        if (TvMode.current()) {
            IconButton(onClick = onMouse) {
                Icon(
                    Icons.Filled.Mouse,
                    contentDescription = tr("Mouse cursor"),
                    tint = if (mouseOn) accent else iconTint,
                    modifier = Modifier.size(if (mouseOn) 26.dp else 24.dp),
                )
            }
        }
        IconButton(onClick = onSearch, modifier = Modifier.size(40.dp).clip(androidx.compose.foundation.shape.CircleShape).background(if (overlay) Color.Black.copy(alpha = 0.30f) else accent.copy(alpha = 0.10f))) {
            Icon(Icons.Filled.Search, contentDescription = tr("Search"), tint = iconTint)
        }
        // Translate: per-extension toggle — turns this extension's titles/text
        // into English inside the app. Shown whenever a provider is selected.
        selected?.let { pid ->
            val translateOn = com.hikari.app.data.Translator.isOn(pid)
            IconButton(onClick = onTranslate, modifier = Modifier.size(40.dp).clip(androidx.compose.foundation.shape.CircleShape).background(if (overlay) Color.Black.copy(alpha = 0.30f) else accent.copy(alpha = 0.10f))) {
                Text(
                    tr("A\u3042"),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = when {
                        translateOn -> accent
                        overlay -> Color.White.copy(alpha = 0.7f)
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        }
        // WebView: opens this extension's own site in a WebView — for reading
        // it directly, and for passing a WAF check once if it does present one.
        if (selected != null) {
            IconButton(onClick = onVerify, modifier = Modifier.size(40.dp).clip(androidx.compose.foundation.shape.CircleShape).background(if (overlay) Color.Black.copy(alpha = 0.30f) else accent.copy(alpha = 0.10f))) {
                Icon(
                    Icons.Filled.Public,
                    contentDescription = tr("Open this extension's site in a web view"),
                    tint = iconTint
                )
            }
        }
        // Only shown while the Settings tab is hidden from the bottom bar — see
        // the parameter comment.
        onSettings?.let { open ->
            IconButton(onClick = open, modifier = Modifier.size(40.dp).clip(androidx.compose.foundation.shape.CircleShape).background(if (overlay) Color.Black.copy(alpha = 0.30f) else accent.copy(alpha = 0.10f))) {
                Icon(
                    Icons.Filled.Settings,
                    contentDescription = tr("Settings"),
                    tint = iconTint
                )
            }
        }
    }
}
/** First-run seed rows live in the repository (see HomeFeedCache below) —
 *  scroll position itself is held by ScrollKeeper ("home" key). */

private object HomeFeedCache {
    // Few keys: every key holds a whole feed (all picked providers' rows),
    // so the cap is on feeds, not rows — each feed is re-fetchable and the
    // memory guard clears the map under pressure (see trimHomeFeedCache).
    val rows = object : LinkedHashMap<String, List<CatalogRow>>() {
        override fun removeEldestEntry(eldest: Map.Entry<String, List<CatalogRow>>): Boolean = size > 24
    }
}

/** Memory-guard hook: the home feed's first-paint seed rows are re-fetched on
 *  the next visit. Posted to the main thread, which is where the map is read. */
fun trimHomeFeedCache() {
    android.os.Handler(android.os.Looper.getMainLooper()).post {
        runCatching { HomeFeedCache.rows.clear() }
    }
}


/** Collapse an oversized (base64) poster into a tiny disk-cache token — the
 *  same treatment the feed's own rows get, so a search result whose artwork is
 *  a data: URI cannot hold a megabyte of string in memory per cell. */
private fun MediaItem.shrinkPoster(): MediaItem {
    val p = PosterLoader.tokenize(posterUrl)
    val b = PosterLoader.tokenize(backdropUrl)
    return if (p == posterUrl && b == backdropUrl) this
    else copy(posterUrl = p, backdropUrl = b)
}

private fun engineSearchFailureReason(providerId: String): String? =
    com.hikari.app.cs3.Cs3MainApiProvider.searchErrors[providerId]

private fun engineFailureReason(providerId: String): String? =
    com.hikari.app.data.TrackerLibraryRepository.errors[providerId]
        ?: com.hikari.app.providers.HikariProviderAdapter.catalogErrors[providerId]
        ?: com.hikari.app.cs3.Cs3MainApiProvider.catalogErrors[providerId]
        ?: com.hikari.app.providers.StremioAddon.catalogErrors[providerId]
        ?: com.hikari.app.nuvio.NuvioScraper.catalogErrors[providerId]
        ?: com.hikari.app.skystream.SkyStreamProvider.catalogErrors[providerId]
        ?: com.hikari.app.aniyomi.AniyomiProvider.catalogErrors[providerId]
        ?: com.hikari.app.anymex.AnymexProvider.catalogErrors[providerId]
        ?: com.hikari.app.providers.vega.VegaProvider.catalogErrors[providerId]
        ?: com.hikari.app.sora.SoraProvider.catalogErrors[providerId]
        ?: com.hikari.app.manga.MangaProvider.lastOutcome[providerId]
            ?.takeIf { !it.startsWith("✓") && !it.startsWith("✔") }

/** The kind chips inside the Home search overlay — the same split the Search
 *  tab and the TMDB catalog page offer, over the overlay's own results (and
 *  over the loaded feed when the query is empty). Movies and Series exclude
 *  anime, so an animation never leaks into the film wall again. */
private const val HOME_KIND_ALL = "all"
private const val HOME_KIND_MOVIE = "movie"
private const val HOME_KIND_SERIES = "series"
private const val HOME_KIND_ANIME = "anime"
private const val HOME_KIND_MOVIE_SERIES = "movie_series"

private val HOME_KIND_CHIPS: List<Pair<String, String>> = listOf(
    HOME_KIND_ALL to "All",
    HOME_KIND_MOVIE to "Movies",
    HOME_KIND_SERIES to "Series",
    HOME_KIND_ANIME to "Anime",
    HOME_KIND_MOVIE_SERIES to "Movies & series",
)

private fun homeKindKeep(item: MediaItem, kind: String): Boolean = when (kind) {
    HOME_KIND_MOVIE -> (item.type == MediaType.MOVIE || item.type == MediaType.UNKNOWN) && !item.looksAnime()
    HOME_KIND_SERIES -> (item.type == MediaType.SERIES || item.type == MediaType.UNKNOWN) && !item.looksAnime()
    HOME_KIND_ANIME -> item.looksAnime()
    HOME_KIND_MOVIE_SERIES ->
        (item.type == MediaType.MOVIE || item.type == MediaType.SERIES || item.type == MediaType.UNKNOWN) && !item.looksAnime()
    else -> true
}

/** A genre tap held for the scope question: what was tapped, and which
 *  extensions Home had picked when it was tapped. */
private data class GenreScopePick(
    val name: String,
    val genresText: String,
    val keywordsText: String,
    val extensionIds: Set<String>,
)

/** A streaming-service tap held for the same scope question: which company
 *  was tapped, and which extensions Home had picked. */
private data class CompanyScopePick(
    val name: String,
    val companyId: Int,
    val extensionIds: Set<String>,
    /** Bundled TMDB watch-provider id (0 = HBO, which uses the company). */
    val providerId: Int = 0,
)

/** How a title is keyed when matching an extension's shelves against a
 *  studio catalogue: letters and digits only, so punctuation and case
 *  differences don't hide a match. */
private fun companyMatchKey(title: String, year: Int?): String {
    val t = title.trim().lowercase().replace(Regex("[^a-z0-9 ]+"), " ").replace(Regex("\\s+"), " ").trim()
    return t + "|" + (year?.toString() ?: "")
}

/** "Only this extension" studio view: the picked extensions' loaded shelves
 *  matched against the studio's TMDB catalogue, streaming in as company
 *  pages land. Extension items carry no studio data, so this matches titles
 *  (exact first, then title-only when a side has no year) — a fast,
 *  progressive answer, not a full studio list (that is "Everything"). */
@Composable
private fun CompanyExtensionOverlay(
    companyName: String,
    companyId: Int,
    extName: String,
    rows: List<CatalogRow>,
    onOpenItem: (MediaItem) -> Unit,
    onClose: () -> Unit,
) {
    BackHandler(onBack = onClose)
    var matched by remember(companyId, rows) { mutableStateOf<List<MediaItem>>(emptyList()) }
    var pagesDone by remember(companyId, rows) { mutableStateOf(0) }
    var stillMatching by remember(companyId, rows) { mutableStateOf(true) }
    LaunchedEffect(companyId, rows) {
        val pool = rows.flatMap { it.items }.distinctBy { it.uniqueId }
        val byKey = HashMap<String, MediaItem>()
        val byTitle = HashMap<String, MediaItem>()
        for (item in pool) {
            byKey.putIfAbsent(companyMatchKey(item.searchTitle, item.year), item)
            byTitle.putIfAbsent(companyMatchKey(item.searchTitle, null), item)
            if (item.originalTitle.isNotBlank()) {
                byKey.putIfAbsent(companyMatchKey(item.originalTitle, item.year), item)
                byTitle.putIfAbsent(companyMatchKey(item.originalTitle, null), item)
            }
        }
        val found = LinkedHashMap<String, MediaItem>()
        var page = 1
        var more = true
        // Bounded: a giant studio would page for minutes; 60 pages (≈2400
        // titles) match everything an extension's shelves can hold.
        while (more && page <= 60) {
            val res = SearchDiscovery.browsePages(
                "", companyId, movie = true, tv = true, 0.0, 0, "", listOf(page),
            )
            more = res.maybeMore
            for (m in res.items) {
                val hit = byKey[companyMatchKey(m.searchTitle, m.year)]
                    ?: byTitle[companyMatchKey(m.searchTitle, null)]
                    ?: (if (m.originalTitle.isNotBlank()) {
                        byKey[companyMatchKey(m.originalTitle, m.year)]
                            ?: byTitle[companyMatchKey(m.originalTitle, null)]
                    } else null)
                if (hit != null) found.putIfAbsent(hit.uniqueId, hit)
            }
            matched = found.values.sortedByDescending { it.rating ?: -1.0 }
            pagesDone = page
            page++
        }
        stillMatching = false
    }
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 1f)),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, end = 8.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onClose) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = tr("Back"),
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
            Column(Modifier.weight(1f)) {
                Text(
                    companyName + " · " + extName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    if (stillMatching) {
                        I18n.t("Matching… %s on %s").replaceFirst("%s", matched.size.toString()).replaceFirst("%s", extName)
                    } else {
                        I18n.t("%s titles on %s").replaceFirst("%s", matched.size.toString()).replaceFirst("%s", extName)
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (stillMatching) {
                CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
            }
        }
        if (!stillMatching && matched.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    tr("No %s titles on %s's loaded shelves").replaceFirst("%s", companyName).replaceFirst("%s", extName),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 24.dp),
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                state = rememberLazyGridState(),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 10.dp, end = 10.dp, top = 8.dp,
                    bottom = LocalTaskbarInset.current + 12.dp,
                ),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(matched, key = { it.uniqueId }) { item ->
                    HomeResultCard(item = item, onClick = { onOpenItem(item) })
                }
            }
        }
    }
}

private class BrowseCursor(
    val providerId: String,
    val ref: CatalogRef,
    val isAnimeCat: Boolean,
    var nextPage: Int = 1,
    var exhausted: Boolean = false,
)

/** Hard ceiling for one kind/genre browse session: the shelves drain until
 *  they are dry or this many titles are in, whichever comes first. */
private const val BROWSE_ITEM_CAP = 3000

private fun homeGenreKeep(item: MediaItem, name: String): Boolean {
    if (name.trim().isEmpty()) return true
    if (item.genres.any { g -> com.hikari.app.data.Genres.matches(g, name) }) return true
    return com.hikari.app.data.Genres.matches(item.title, name)
}

@Composable
private fun HomeSearchKindRow(kindKey: String, onPick: (String) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(start = 12.dp, end = 12.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for ((key, label) in HOME_KIND_CHIPS) {
            FilterChip(
                selected = kindKey == key,
                onClick = { onPick(key) },
                label = { Text(tr(label)) },
                shape = RoundedCornerShape(24.dp),
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f),
                    selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                    labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    selectedLabelColor = MaterialTheme.colorScheme.primary,
                ),
            )
        }
    }
}

@Composable
private fun HomeSearchOverlay(
    providerIds: Set<String>,
    providerName: String?,
    /** The titles Home already has loaded: picking a kind with an empty query
     *  browses THESE instead of the network, so Anime/Movies/... show what the
     *  picked extensions actually hold. */
    feedItems: List<MediaItem>,
    /** A genre the overlay is narrowed to ("" = no narrowing): set when a Home
     *  genre chip chose "only this extension" (see [GenreScopePick]). */
    genre: String = "",
    onClearGenre: () -> Unit = {},
    onClose: () -> Unit,
    onOpen: (MediaItem) -> Unit,
) {
    val context = LocalContext.current
    val app = context.applicationContext as HikariApp
    val repo = remember { ContentRepository(app.providers) }
    val label = providerName?.takeIf { it.isNotBlank() } ?: tr("these extensions")
    var kindKey by rememberSaveable { mutableStateOf(HOME_KIND_ALL) }
    var typed by rememberSaveable { mutableStateOf("") }
    var applied by rememberSaveable { mutableStateOf("") }
    val results by HomeSearchSession.results.collectAsState()
    val searching by HomeSearchSession.searching.collectAsState()
    val focusRequester = remember { FocusRequester() }

    // Search-bar translator: the same control the Search tab carries on its
    // search bar (tap = EN <-> target language, long-press = pick the target
    // language). A translated query is applied straight away so the sweep
    // re-runs on it; typing clears the "show original" state.
    var translatedFrom by remember { mutableStateOf<String?>(null) }
    var targetLang by rememberSaveable { mutableStateOf("zh-CN") }
    var langMenu by remember { mutableStateOf(false) }
    var translating by remember { mutableStateOf(false) }
    val translateScope = rememberCoroutineScope()
    fun toggleTranslate() {
        if (translating) return
        val restore = translatedFrom
        if (restore != null) {
            translatedFrom = null
            typed = restore
            applied = restore.trim()
            return
        }
        val src = typed.trim()
        if (src.isEmpty()) return
        translateScope.launch {
            translating = true
            val out = runCatching {
                com.hikari.app.data.Translator.translateTo(src, targetLang)
            }.getOrDefault("")
            translating = false
            if (out.isNotBlank() && out != src) {
                translatedFrom = src
                typed = out
                applied = out.trim()
            }
        }
    }

    LaunchedEffect(Unit) { runCatching { focusRequester.requestFocus() } }

    LaunchedEffect(applied, providerIds) {
        if (applied.isBlank() || providerIds.isEmpty()) {
            HomeSearchSession.clear()
        } else {
            HomeSearchSession.search(repo, applied, providerIds)
        }
    }

    LaunchedEffect(typed) {
        delay(400)
        applied = typed.trim()
    }

    BackHandler { onClose() }

    Surface(Modifier.fillMaxSize(), color = pageBackground()) {
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 2.dp, end = 12.dp, top = 6.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onClose) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = tr("Close"),
                    )
                }
                OutlinedTextField(
                    value = typed,
                    onValueChange = { typed = it; translatedFrom = null },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium,
                    placeholder = {
                        Text(
                            I18n.t("Search %s…").replace("%s", label),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            Icons.Filled.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                    trailingIcon = {
                        // Same translator the Search tab has: tap toggles the
                        // translation, long-press picks the target language.
                        Box {
                            Box(
                                Modifier
                                    .clip(RoundedCornerShape(50))
                                    .tvPress { toggleTranslate() }
                                    .pointerInput(Unit) {
                                        detectTapGestures(
                                            onTap = { toggleTranslate() },
                                            onLongPress = { langMenu = true },
                                        )
                                    }
                                    .padding(10.dp)
                            ) {
                                if (translating) {
                                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(
                                        Icons.Filled.Translate,
                                        contentDescription = if (translatedFrom != null)
                                            "Show original" else "Translate to $targetLang",
                                        tint = if (translatedFrom != null) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            DropdownMenu(
                                expanded = langMenu,
                                onDismissRequest = { langMenu = false },
                            ) {
                                com.hikari.app.data.Translator.LANGUAGES.forEach { (code, langLabel) ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(if (code == targetLang) "$langLabel  ✓" else langLabel)
                                        },
                                        onClick = {
                                            targetLang = code
                                            langMenu = false
                                            translatedFrom = null
                                        },
                                    )
                                }
                            }
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(focusRequester)
                        .tvTextFieldKeys(typed),
                )
            }
            HomeSearchKindRow(kindKey) { kindKey = it }
            // A genre narrowing from the Home strip ("only this extension"):
            // removable, so one tap returns to the un-narrowed search.
            if (genre.isNotBlank()) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FilterChip(
                        selected = true,
                        onClick = onClearGenre,
                        label = { Text(genre) },
                        trailingIcon = {
                            Text(
                                "✕",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        },
                        shape = RoundedCornerShape(24.dp),
                    )
                }
            }
            // One tap narrows what is already here: the typed results AND the
            // loaded feed behind them are cut by the same rule, so the chips
            // never disagree with the grid below them.
            //
            // Genre enrichment state first (used below): catalogue cards carry
            // no genre tags (only each title's own detail page names them), so
            // the genre chip above can never match an extension title on tags
            // alone. Untagged titles are checked against their own details a
            // few at a time; matches join the grid as their genres land, and
            // every verdict is remembered for the session so scrolling never
            // re-asks.
            var enrichedGenres by remember { mutableStateOf<Map<String, List<String>>>(emptyMap()) }
            var checkedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
            var checkingCount by remember { mutableStateOf(0) }
            var checksUsed by remember { mutableStateOf(0) }
            val triageMutex = remember { Mutex() }
            fun withTags(item: MediaItem): MediaItem {
                val extra = enrichedGenres[item.uniqueId]
                if (extra.isNullOrEmpty()) return item
                return item.copy(genres = (item.genres + extra).distinct())
            }
            val shownResults = remember(results, enrichedGenres, kindKey, genre, applied) {
                results.map { withTags(it) }
                    .filter {
                        (homeKindKeep(it, kindKey) || (applied.isNotBlank() && it.title.contains(applied, ignoreCase = true))) &&
                            homeGenreKeep(it, genre)
                    }
                    .distinctBy { it.uniqueId }
                    .let { list ->
                        if (applied.isBlank()) list
                        else list.sortedWith(
                            compareBy(
                                { if (it.title.equals(applied, ignoreCase = true)) 0 else 1 },
                                { if (it.title.startsWith(applied, ignoreCase = true)) 0 else 1 },
                            ),
                        )
                    }
            }
            // An empty query with a kind browses the provider's CATALOGUES, not
            // just the rows Home already loaded: the feed only holds the first
            // screenful (7 series, 0 anime in the report), while the catalogue
            // holds everything. The loaded rows paint instantly; the catalogue
            // scan below merges in as it lands — page 1 first, then further
            // pages as the grid is scrolled (see [loadMoreBrowse]), until every
            // catalogue answers empty. Items from a catalogue whose id/name/
            // rawType says anime count as anime even when the item itself
            // carries no genre tag (site scrapers tag nothing per item).
            var browseItems by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
            var browseAnimeIds by remember { mutableStateOf<Set<String>>(emptySet()) }
            var browseLoading by remember { mutableStateOf(false) }
            var browseCursors by remember { mutableStateOf<List<BrowseCursor>>(emptyList()) }
            var browseMoreLoading by remember { mutableStateOf(false) }
            var browseDone by remember { mutableStateOf(false) }
            val browseScope = rememberCoroutineScope()
            LaunchedEffect(kindKey, genre, providerIds) {
                if ((kindKey == HOME_KIND_ALL && genre.isBlank()) || providerIds.isEmpty()) {
                    browseItems = emptyList()
                    browseAnimeIds = emptySet()
                    browseCursors = emptyList()
                    browseDone = false
                    browseLoading = false
                    return@LaunchedEffect
                }
                browseLoading = true
                browseDone = false
                try {
                    val mgr = app.providers
                    val targets = withContext(Dispatchers.IO) {
                        mgr.providers.value
                            .filter { it.config.enabled && it.config.id in providerIds }
                            .take(8)
                    }
                    val cursors = withContext(Dispatchers.IO) {
                        val all = ArrayList<BrowseCursor>()
                        for (p in targets) {
                            val cats = runCatching { p.catalogs() }.getOrDefault(emptyList())
                            for (ref in cats) {
                                val isAnimeCat = ref.id.contains("anime", true) ||
                                    ref.name.contains("anime", true) ||
                                    ref.rawType.equals("anime", true)
                                all += BrowseCursor(p.config.id, ref, isAnimeCat)
                            }
                        }
                        all.toList()
                    }
                    browseCursors = cursors
                    withContext(Dispatchers.IO) {
                        val acc = ArrayList<MediaItem>()
                        val animeIds = HashSet<String>()
                        for (c in cursors.take(2)) {
                            val p = targets.firstOrNull { it.config.id == c.providerId }
                                ?: continue
                            val page = runCatching {
                                ContentRepository.loadCatalogPage(p, c.ref, 1)
                            }.getOrDefault(emptyList())
                            if (page.isEmpty()) {
                                c.exhausted = true
                                continue
                            }
                            c.nextPage = 2
                            for (m in page) {
                                val small = m.shrinkPoster()
                                if (acc.none { it.uniqueId == small.uniqueId }) acc.add(small)
                                if (c.isAnimeCat) animeIds.add(small.uniqueId)
                                if (acc.size >= 60) break
                            }
                            if (acc.size >= 60) break
                        }
                        browseItems = acc.toList()
                        browseAnimeIds = animeIds.toSet()
                    }
                    browseLoading = false
                    withContext(Dispatchers.IO) {
                        for (c in cursors.drop(2)) {
                            if (browseItems.size >= 600) break
                            // Already read (scroll paging got here first) or
                            // retired: page 1 must be read exactly once.
                            if (c.exhausted || c.nextPage != 1) continue
                            val p = targets.firstOrNull { it.config.id == c.providerId }
                                ?: continue
                            val page = runCatching {
                                ContentRepository.loadCatalogPage(p, c.ref, 1)
                            }.getOrDefault(emptyList())
                            if (page.isEmpty()) {
                                c.exhausted = true
                                continue
                            }
                            c.nextPage = 2
                            val seen = browseItems.map { it.uniqueId }.toHashSet()
                            val add = page.map { it.shrinkPoster() }
                                .filter { seen.add(it.uniqueId) }
                            if (add.isNotEmpty()) {
                                browseItems = browseItems + add
                                if (c.isAnimeCat) {
                                    browseAnimeIds = browseAnimeIds +
                                        add.map { it.uniqueId }.toSet()
                                }
                            }
                        }
                    }
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (_: Throwable) {
                } finally {
                    browseLoading = false
                }
            }
            LaunchedEffect(feedItems, browseItems, results, genre, providerIds) {
                if (genre.isBlank() || providerIds.isEmpty()) {
                    checkingCount = 0
                    return@LaunchedEffect
                }
                val pool = (feedItems + browseItems + results).distinctBy { it.uniqueId }
                val budget = (1500 - checksUsed).coerceAtLeast(0)
                val todo = if (budget <= 0) emptyList()
                else pool.filter { it.genres.isEmpty() && it.uniqueId !in checkedIds }.take(budget)
                if (todo.isEmpty()) {
                    checkingCount = 0
                    return@LaunchedEffect
                }
                triageMutex.withLock {
                    try {
                        checkingCount = todo.size
                        val byProvider = app.providers.providers.value
                            .filter { it.config.enabled && it.config.id in providerIds }
                            .associateBy { it.config.id }
                        val gate = Semaphore(8)
                        var rest = todo
                        while (rest.isNotEmpty()) {
                            val batch = rest.take(30)
                            rest = rest.drop(30)
                            val verdicts = coroutineScope {
                                batch.map { item ->
                                    async(Dispatchers.IO) {
                                        gate.withPermit {
                                            val p = byProvider[item.providerId]
                                            val tags = if (p == null) emptyList()
                                            else runCatching { p.getMeta(item) }.getOrNull()?.genres.orEmpty()
                                            item.uniqueId to tags
                                        }
                                    }
                                }.awaitAll()
                            }
                            val fresh = verdicts.filter { it.second.isNotEmpty() }.toMap()
                            if (fresh.isNotEmpty()) enrichedGenres = enrichedGenres + fresh
                            checkedIds = checkedIds + verdicts.map { it.first }
                            checksUsed += verdicts.size
                            checkingCount = rest.size
                        }
                    } catch (e: kotlinx.coroutines.CancellationException) {
                        throw e
                    } catch (_: Throwable) {
                    } finally {
                        checkingCount = 0
                    }
                }
            }
            fun loadMoreBrowse() {
                if (browseMoreLoading || browseDone) return
                if (kindKey == HOME_KIND_ALL && genre.isBlank() || providerIds.isEmpty()) return
                val pending = browseCursors.filterNot { it.exhausted }
                if (pending.isEmpty()) {
                    browseDone = true
                    return
                }
                browseMoreLoading = true
                val current = browseItems
                val currentAnime = browseAnimeIds
                browseScope.launch(Dispatchers.IO) {
                    try {
                        val byId = app.providers.providers.value
                            .filter { it.config.enabled && it.config.id in providerIds }
                            .associateBy { it.config.id }
                        val fresh = ArrayList<MediaItem>()
                        val freshAnime = HashSet<String>()
                        for (c in pending.take(6)) {
                            val p = byId[c.providerId]
                            if (p == null) {
                                c.exhausted = true
                                continue
                            }
                            val page = runCatching {
                                ContentRepository.loadCatalogPage(p, c.ref, c.nextPage)
                            }.getOrDefault(emptyList())
                            if (page.isEmpty()) {
                                c.exhausted = true
                                continue
                            }
                            c.nextPage++
                            for (m in page) {
                                val small = m.shrinkPoster()
                                fresh.add(small)
                                if (c.isAnimeCat) freshAnime.add(small.uniqueId)
                            }
                        }
                        val seen = current.map { it.uniqueId }.toHashSet()
                        val add = fresh.filter { seen.add(it.uniqueId) }
                        if (add.isNotEmpty()) browseItems = current + add
                        if (freshAnime.isNotEmpty()) browseAnimeIds = currentAnime + freshAnime
                        if (browseCursors.all { it.exhausted }) browseDone = true
                    } catch (_: Throwable) {
                    } finally {
                        browseMoreLoading = false
                    }
                    // Hard ceiling for one session: the shelves page on scroll
                    // until they are dry or this many titles are in.
                    if (!browseDone && browseItems.size >= BROWSE_ITEM_CAP) {
                        browseDone = true
                    }
                }
            }
            val blankShown = remember(feedItems, browseItems, browseAnimeIds, enrichedGenres, kindKey, genre) {
                if (kindKey == HOME_KIND_ALL && genre.isBlank()) emptyList()
                else (feedItems + browseItems).map { withTags(it) }.filter { item ->
                    val kindOk = when (kindKey) {
                        HOME_KIND_ALL -> true
                        HOME_KIND_ANIME -> item.looksAnime() || item.uniqueId in browseAnimeIds
                        else -> homeKindKeep(item, kindKey)
                    }
                    kindOk && homeGenreKeep(item, genre)
                }.distinctBy { it.uniqueId }
            }
            val poolHits = remember(blankShown, applied) {
                if (applied.isBlank()) emptyList()
                else blankShown.filter { it.title.contains(applied, ignoreCase = true) }
            }
            val combinedResults = remember(poolHits, shownResults) {
                (poolHits + shownResults).distinctBy { it.uniqueId }
            }
            if (!LocalHideHelp.current) {
                Text(
                    I18n.t("Searching %s only — a result opens straight from here.")
                        .replace("%s", label),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
                )
            }
            when {
                applied.isBlank() && kindKey == HOME_KIND_ALL && genre.isBlank() -> EmptyState(
                    title = I18n.t("Search %s").replace("%s", label),
                    subtitle = tr("Type a title — or pick a kind above to browse its catalogue."),
                    actionLabel = null,
                    action = null,
                )
                applied.isBlank() -> {
                    if (blankShown.isEmpty() && (browseLoading || (genre.isNotBlank() && checkingCount > 0))) {
                        Box(
                            Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator()
                                val waitLine = when {
                                    genre.isNotBlank() && checkingCount > 0 ->
                                        I18n.t("Checking %s titles…").replace("%s", checkingCount.toString())
                                    browseLoading ->
                                        tr("Loading its catalogue…")
                                    else -> null
                                }
                                if (waitLine != null) {
                                    Text(
                                        waitLine,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(top = 10.dp),
                                    )
                                }
                            }
                        }
                    } else if (blankShown.isEmpty()) {
                        EmptyState(
                            title = tr("Nothing of that kind here"),
                            subtitle = if (genre.isNotBlank()) {
                                tr("This extension tags no titles with this genre — try a search instead.")
                            } else {
                                tr("Its catalogue holds no such titles — try a search instead.")
                            },
                            actionLabel = null,
                            action = null,
                        )
                    } else {
                        Column(Modifier.fillMaxSize()) {
                            Text(
                                I18n.t("%s titles").replace("%s", blankShown.size.toString()) +
                                    if (browseLoading || browseMoreLoading || !browseDone ||
                                        (genre.isNotBlank() && checkingCount > 0)
                                    ) {
                                        "…" + if (genre.isNotBlank() && checkingCount > 0) {
                                            " · " + checkingCount.toString()
                                        } else ""
                                    } else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
                            )
                            val browseIdsKey = remember(providerIds) { providerIds.sorted().joinToString(",") }
                            val browseGridKey = remember(browseIdsKey, applied, genre, kindKey) { "homeBrowse:$browseIdsKey:$applied:$genre:$kindKey" }
                            val browseKeys = remember(blankShown) { blankShown.map { it.uniqueId } }
                            val browseGridState = com.hikari.app.ui.components.keptGridState(browseGridKey, itemKeys = browseKeys)
                            val tailIndex = browseGridState.layoutInfo.visibleItemsInfo
                                .lastOrNull()?.index ?: 0
                            LaunchedEffect(tailIndex, blankShown.size, browseDone, browseMoreLoading) {
                                if (blankShown.isNotEmpty() && tailIndex >= blankShown.size - 12) {
                                    loadMoreBrowse()
                                }
                            }
                            LazyVerticalGrid(
                                state = browseGridState,
                                columns = GridCells.Adaptive(minSize = TvUi.gridMinFor(96)),
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(
                                    start = 10.dp,
                                    end = 10.dp,
                                    top = 8.dp,
                                    bottom = LocalTaskbarInset.current + 16.dp,
                                ),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                items(blankShown, key = { it.uniqueId }) { item ->
                                    HomeResultCard(item, onClick = { onOpen(item) }, heroNamespace = "homeBrowse")
                                }
                            }
                        }
                    }
                }
                combinedResults.isEmpty() && searching -> Box(
                    Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) { CircularProgressIndicator() }
                combinedResults.isEmpty() && !searching -> EmptyState(
                    title = tr("No matches"),
                    subtitle = I18n.t("%s has no \"%s\" of that kind — or its site is not answering.")
                        .replace("%s", label).replace("%s", applied),
                    actionLabel = null,
                    action = null,
                    detail = providerIds.firstOrNull()?.let { engineSearchFailureReason(it) },
                )
                else -> {
                    val unique = rememberVisibleItems(combinedResults)
                    val searchIdsKey = remember(providerIds) { providerIds.sorted().joinToString(",") }
                    val searchGridKey = remember(searchIdsKey, applied, kindKey, genre) { "homeSearch:$searchIdsKey:$applied:$kindKey:$genre" }
                    val searchGridKeys = remember(unique) { unique.map { it.uniqueId } }
                    val searchGridState = com.hikari.app.ui.components.keptGridState(searchGridKey, itemKeys = searchGridKeys)
                    LazyVerticalGrid(
                        state = searchGridState,
                        columns = GridCells.Adaptive(minSize = TvUi.gridMinFor(96)),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 10.dp,
                            end = 10.dp,
                            top = 8.dp,
                            // Clear of the floating taskbar (0 when there is no
                            // bar), exactly as the feed's own grid is.
                            bottom = LocalTaskbarInset.current + 16.dp,
                        ),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(unique, key = { it.uniqueId }) { item ->
                            HomeResultCard(item, onClick = { onOpen(item) }, heroNamespace = "homeSearch")
                        }
                    }
                }
            }
        }
    }
}

/** One search result: a 2:3 poster with the title under it — the same cell the
 *  catalog page draws, so results look like a catalog rather than a list. */
@Composable
private fun HomeResultCard(
    item: MediaItem,
    onClick: () -> Unit,
    /** Grid namespace for the shared-element key (see PosterCard): the same
     *  title can sit in browse and search grids at once. */
    heroNamespace: String = "",
) {
    Column(
        Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
    ) {
        // Lookahead-crash guard: the aspect sizer stays outer; the shared hero
        // travels on an inner full-size node (see PosterCard).
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .heroPoster(if (heroNamespace.isBlank()) item.uniqueId else heroNamespace + ":" + item.uniqueId)
            ) {
            AsyncImage(
                model = Artwork.model(item),
                contentDescription = item.title,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
            }
        }
        Text(
            item.title,
            style = MaterialTheme.typography.bodySmall,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(top = 6.dp, start = 2.dp, end = 2.dp),
        )
    }
}


/** Section title with the reference app's red accent bar, plus an optional
 *  red Show All action on the right. */
@Composable
private fun HomeSectionHeader(title: String, onShowAll: (() -> Unit)? = null) {
    if ((isPremiumUi() || com.hikari.app.ui.theme.isExpressiveUi()) && !TvMode.current()) {
        PremiumSectionHeader(
            title = tr(title),
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 6.dp),
            trailing = onShowAll?.let { click ->
                {
                    val isExprHdr = com.hikari.app.ui.theme.isExpressiveUi()
                    val pal = if (isExprHdr) null else rememberPremiumPalette()
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (isExprHdr) MaterialTheme.colorScheme.surfaceContainerLow else pal!!.pillBg)
                            .then(if (isExprHdr) Modifier else Modifier.border(1.dp, pal!!.pillBorder, RoundedCornerShape(50)))
                            .then(if (isExprHdr) Modifier else Modifier.premiumPressScale())
                            .clickable(onClick = click)
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        Text(
                            tr("Show All") + " ›",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            },
        )
        return
    }
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .width(4.dp)
                .height(18.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(MaterialTheme.colorScheme.primary),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            tr(title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (onShowAll != null) {
            Text(
                tr("Show All"),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.clickable(onClick = onShowAll),
            )
        }
    }
}

/** Reference-style streaming row: REAL bundled brand logos, instant on the
 *  first frame, zero network. Taps arm instantly (provider ids are bundled);
 *  the company id for the "Only here" overlay still resolves in the
 *  background. */
@Composable
private fun HomeStreamingRow(onPickCompany: (String, Int, Int) -> Unit) {
    val names = remember { StreamingBrands.ORDER }
    // Company ids only (for the "Only here" overlay match) — paint never
    // waits for these. Parallel, not sequential.
    var companies by remember { mutableStateOf<Map<String, SearchDiscovery.ResolvedCompany?>>(emptyMap()) }
    LaunchedEffect(Unit) {
        val pairs = coroutineScope {
            names.map { n -> async(Dispatchers.IO) { n to SearchDiscovery.resolveCompany(n) } }.awaitAll()
        }
        val m = LinkedHashMap<String, SearchDiscovery.ResolvedCompany?>()
        for ((n, hit) in pairs) m[n] = hit
        companies = m
    }
    val prem = isPremiumUi() && !TvMode.current()
    val pal = if (prem) rememberPremiumPalette() else null
    Column(Modifier.fillMaxWidth().then(if (prem) Modifier.premiumAppear(40) else Modifier)) {
        HomeSectionHeader("Streaming services")
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(if (prem) 12.dp else 10.dp),
        ) {
            items(names, key = { it }) { name ->
                val idx = remember(name) { names.indexOf(name).coerceAtLeast(0) }
                val brand = StreamingBrands.of(name)
                val hit = companies[name]
                Column(
                    Modifier
                        .width(if (prem) 116.dp else 110.dp)
                        .then(if (prem) Modifier.premiumStagger(idx, 24) else Modifier),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    val tileShape = RoundedCornerShape(if (prem) 16.dp else 12.dp)
                    Surface(
                        onClick = {
                            val companyId = hit?.id ?: -1
                            onPickCompany(
                                if (hit != null && hit.name.isNotBlank()) hit.name else name,
                                companyId,
                                brand.providerId,
                            )
                        },
                        shape = tileShape,
                        // Light plate like the detail screen's company tiles:
                        // TMDB/bundled wordmarks are drawn for light plates
                        // (HBO's black logo is invisible on the old dark tile).
                        color = androidx.compose.ui.graphics.Color(0xFFF2F3F7),
                        border = BorderStroke(
                            1.dp,
                            if (prem && pal != null) pal.rimTop.copy(alpha = 0.45f)
                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (prem) {
                                    Modifier
                                        .shadow(
                                            elevation = if (pal?.isAmoled == true) 0.dp else 8.dp,
                                            shape = tileShape,
                                            ambientColor = Color.Black.copy(alpha = 0.22f),
                                        )
                                        .premiumPressScale()
                                } else Modifier
                            ),
                    ) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(54.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            val tmdbLogo = hit?.logoUrl
                            // Bundled wide wordmarks first: they are cropped to
                            // fill the landscape tile (Disney/Apple/Prime/
                            // Peacock). The live TMDB company logo is square
                            // and would shrink back to a centered stamp.
                            if (brand.resId != 0) {
                                androidx.compose.foundation.Image(
                                    painter = androidx.compose.ui.res.painterResource(brand.resId),
                                    contentDescription = name,
                                    modifier = Modifier
                                        .fillMaxWidth(0.92f)
                                        .height(36.dp),
                                    contentScale = ContentScale.Fit,
                                )
                            } else if (tmdbLogo != null) {
                                coil.compose.AsyncImage(
                                    model = tmdbLogo,
                                    contentDescription = name,
                                    modifier = Modifier
                                        .fillMaxWidth(0.92f)
                                        .height(36.dp),
                                    contentScale = ContentScale.Fit,
                                )
                            } else {
                                Text(
                                    brand.label,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 15.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                    Text(
                        name,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
        }
    }
}

/** Reference-style genre tiles: fanned posters over a tinted tile, tapping
 *  opens the genre the same way the Genres browser does. The last cell is a
 *  More tile opening the FULL genre list in this same card UI. */
@Composable
private fun HomeExploreGenresRow(
    onPick: (String, String, String) -> Unit,
    onMore: () -> Unit,
) {
    var art by remember { mutableStateOf<Map<String, List<MediaItem>>>(emptyMap()) }
    LaunchedEffect(Unit) {
        val m = LinkedHashMap<String, List<MediaItem>>()
        for (g in SearchDiscovery.EXPLORE_GENRES) m[g] = SearchDiscovery.genreArt(g)
        art = m
    }
    Column(Modifier.fillMaxWidth()) {
        HomeSectionHeader("Explore genres")
        Column(Modifier.padding(horizontal = 16.dp)) {
        for (row in SearchDiscovery.EXPLORE_GENRES.chunked(2)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                for (g in row) {
                    val ids = remember(g) { com.hikari.app.data.Genres.tmdbGenreFilter(g) }
                    val kw = remember(g, ids) {
                        if (ids.isNotEmpty()) ""
                        else com.hikari.app.data.Genres.keywordCandidates(g).joinToString("|")
                    }
                    HomeExploreGenreTile(
                        genre = g,
                        art = art[g],
                        onExplore = { onPick(g, ids, kw) },
                        modifier = Modifier.weight(1f),
                    )
                }
                repeat(2 - row.size) { Spacer(Modifier.weight(1f)) }
            }
            Spacer(Modifier.height(10.dp))
        }
        // More tile: same card shape with a real thumbnail collage, opens
        // every genre in this same UI.
        val moreArt = remember(art) { art.values.firstOrNull { it.isNotEmpty() } }
        HomeExploreMoreTile(art = moreArt, onMore = onMore)
        }
    }
}

/** The More cell closing the Explore section: same 16:10 collage card as the
 *  genre tiles (never a plain box), opening the full genre list rendered
 *  with the same tiles. */
@Composable
private fun HomeExploreMoreTile(art: List<MediaItem>?, onMore: () -> Unit) {
    val isExprGenreMore = com.hikari.app.ui.theme.isExpressiveUi() && !TvMode.current()
    val prem = (isPremiumUi() || isExprGenreMore) && !TvMode.current()
    val pal = if (prem && !isExprGenreMore) rememberPremiumPalette() else null
    val tileShape = RoundedCornerShape(if (isExprGenreMore) 22.dp else if (prem) 18.dp else 12.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .then(if (prem && !isExprGenreMore) Modifier.premiumPressScale() else Modifier)
            .clip(tileShape)
            .clickable { onMore() },
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 5f)
                .clip(tileShape)
                .background(if (isExprGenreMore) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                .then(if (prem && pal != null) Modifier.border(1.dp, pal.rimBrush, tileShape) else Modifier),
        ) {
            val posters = art.orEmpty().take(3)
            if (posters.isNotEmpty()) {
                Row(Modifier.fillMaxSize()) {
                    for ((i, p) in posters.withIndex()) {
                        Box(
                            Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .padding(
                                    start = if (i == 0) 0.dp else 3.dp,
                                    top = (i * 7).dp,
                                    bottom = ((posters.size - 1 - i) * 7).dp,
                                )
                                .clip(RoundedCornerShape(8.dp)),
                        ) {
                            coil.compose.AsyncImage(
                                model = com.hikari.app.ui.PosterLoader.coverModel(
                                    p.backdropUrl ?: p.posterUrl,
                                    p.providerId,
                                ),
                                contentDescription = p.title,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop,
                            )
                        }
                    }
                }
            }
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.25f to androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.45f),
                            1f to androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.65f),
                        ),
                    ),
            )
            Text(
                tr("More genres"),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = androidx.compose.ui.graphics.Color.White,
                modifier = Modifier.align(Alignment.Center),
            )
        }
    }
}

/** Full genre list in the Explore card UI: search on top, every genre as a
 *  collage tile (art loads lazily per visible tile). A tap reports through
 *  onPick like any other genre tap. */
@Composable
private fun HomeAllGenresOverlay(
    onClose: () -> Unit,
    onPick: (String, String, String) -> Unit,
) {
    BackHandler(onBack = onClose)
    val all = remember {
        com.hikari.app.data.Genres.ALL.map { name ->
            val ids = com.hikari.app.data.Genres.tmdbGenreFilter(name)
            HomeGenre(
                name = name,
                genresText = ids,
                keywordsText = if (ids.isNotEmpty()) ""
                else com.hikari.app.data.Genres.keywordCandidates(name).joinToString("|"),
            )
        }
    }
    var query by remember { mutableStateOf("") }
    val shown = remember(all, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) all
        else all.filter { it.name.lowercase().contains(q) }
    }
    val prem = (isPremiumUi() || com.hikari.app.ui.theme.isExpressiveUi()) && !TvMode.current()
    Column(
        Modifier
            .fillMaxSize()
            .background(if (prem) pageBackground() else MaterialTheme.colorScheme.surface.copy(alpha = 1f)),
    ) {
        if (prem) {
            PremiumSubPageHeader(
                title = tr("Explore genres"),
                onBack = onClose,
                subtitle = I18n.t("%s genres").replace("%s", shown.size.toString()),
            )
        } else {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 4.dp, end = 16.dp, top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onClose) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = tr("Back"),
                    )
                }
                Text(
                    tr("Explore genres"),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        GlassSearchField(
            value = query,
            onValueChange = { query = it },
            placeholder = tr("Search genres"),
            height = 46.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 8.dp),
        )
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            state = rememberLazyGridState(),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp, end = 16.dp, top = 4.dp, bottom = LocalTaskbarInset.current + 36.dp
            ),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(shown.size, key = { shown[it].name }) { i ->
                val g = shown[i]
                var art by remember(g.name) { mutableStateOf<List<MediaItem>?>(null) }
                LaunchedEffect(g.name) {
                    if (art == null) art = SearchDiscovery.genreArt(g.name)
                }
                HomeExploreGenreTile(
                    genre = g.name,
                    art = art,
                    onExplore = { onPick(g.name, g.genresText, g.keywordsText) },
                )
            }
        }
    }
}

@Composable
private fun HomeExploreGenreTile(
    genre: String,
    /** Null while loading (spinner); empty when loaded-but-bare (monogram). */
    art: List<MediaItem>?,
    onExplore: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isExprGenre = com.hikari.app.ui.theme.isExpressiveUi() && !TvMode.current()
    val prem = (isPremiumUi() || isExprGenre) && !TvMode.current()
    val pal = if (prem && !isExprGenre) rememberPremiumPalette() else null
    val tileShape = RoundedCornerShape(if (isExprGenre) 22.dp else if (prem) 18.dp else 12.dp)
    Column(
        modifier
            .then(if (prem && !isExprGenre) Modifier.premiumPressScale() else Modifier)
            .clip(tileShape)
            .clickable { onExplore() },
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 10f)
                .clip(tileShape)
                .background(if (isExprGenre) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                .then(if (prem && pal != null) Modifier.border(1.dp, pal.rimBrush, tileShape) else Modifier),
        ) {
            val posters = art.orEmpty().take(3)
            if (art == null) {
                CircularProgressIndicator(
                    Modifier
                        .align(Alignment.Center)
                        .size(24.dp),
                    strokeWidth = 2.dp,
                )
            } else if (posters.isEmpty()) {
                Text(
                    genre.take(1).uppercase(),
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.align(Alignment.Center),
                )
            } else {
                Row(Modifier.fillMaxSize()) {
                    for ((i, p) in posters.withIndex()) {
                        Box(
                            Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .padding(
                                    start = if (i == 0) 0.dp else 3.dp,
                                    top = (i * 7).dp,
                                    bottom = ((posters.size - 1 - i) * 7).dp,
                                )
                                .clip(RoundedCornerShape(8.dp)),
                        ) {
                            coil.compose.AsyncImage(
                                model = com.hikari.app.ui.PosterLoader.coverModel(
                                    p.backdropUrl ?: p.posterUrl,
                                    p.providerId,
                                ),
                                contentDescription = p.title,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop,
                            )
                        }
                    }
                    if (posters.size < 3) {
                        repeat(3 - posters.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.45f to androidx.compose.ui.graphics.Color.Transparent,
                            1f to androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.55f),
                        ),
                    ),
            )
            Text(
                genre,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = androidx.compose.ui.graphics.Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 10.dp, bottom = 8.dp, end = 10.dp),
            )
        }
    }
}

/** Which catalogue the Discovery rows draw: the picked extension's kind. */
private enum class HomeFlavour { DEFAULT, ANIME, DONGHUA }

/** Reference-style discovery catalogue: Hot right now, If you like, Top 10,
 *  Series watching, In cinemas/Airing now, Anime picks, All-time greats and
 *  Coming soon — TMDB-backed like the rest of Home, shifting flavour with
 *  the picked extension (donghua/anime/movie-series). Every row carries
 *  Show All into the matching endless grid. */
@Composable
private fun HomeDiscoveryBlock(
    flavour: HomeFlavour,
    featured: List<MediaItem>,
    continueEntries: List<com.hikari.app.data.HistoryEntry>,
    extItems: List<MediaItem> = emptyList(),
    onOpen: (MediaItem) -> Unit,
    onGrid: (name: String, media: String, genresText: String, lang: String, sort: String, votesMin: String, dateFrom: String) -> Unit,
) {
    val animLang = when (flavour) {
        HomeFlavour.DONGHUA -> "zh"
        HomeFlavour.ANIME -> "ja"
        HomeFlavour.DEFAULT -> ""
    }
    val dateFmt = remember { java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US) }
    val recentFrom = remember {
        val c = java.util.Calendar.getInstance()
        c.add(java.util.Calendar.DAY_OF_YEAR, -60)
        dateFmt.format(c.time)
    }
    val tomorrow = remember {
        val c = java.util.Calendar.getInstance()
        c.add(java.util.Calendar.DAY_OF_YEAR, 1)
        dateFmt.format(c.time)
    }

    val extIds = remember(extItems) { extItems.map { it.providerId }.toSet() }
    val extRecent = remember(continueEntries, extIds) { continueEntries.filter { it.providerId in extIds } }
    val extDistinct = remember(extItems) { extItems.distinctBy { it.providerId.toString() + "|" + it.type.toString() + "|" + it.id } }
    // Seeds from YOUR recent watches inside this same extension (titles matched
    // to catalog items for their genres). Empty when you have not watched here.
    fun extSeedGenres(): Set<String> {
        val byTitle = extDistinct.groupBy { it.title.trim().lowercase() }
        val gs = LinkedHashSet<String>()
        for (h in extRecent.take(6)) {
            val hit = byTitle[h.title.trim().lowercase()]?.firstOrNull()
                ?: extDistinct.firstOrNull { it.providerId == h.providerId && it.type == h.type }
            hit?.genres?.forEach { gs.add(it.lowercase()) }
        }
        return gs
    }
    // Your-genres-first ordering of the extension catalog — updates as you watch.
    fun personalizedExt(): List<MediaItem> {
        val seeds = extSeedGenres()
        if (seeds.isEmpty()) return extDistinct
        val yes = ArrayList<MediaItem>()
        val no = ArrayList<MediaItem>()
        for (m in extDistinct) {
            var hit = false
            for (g in m.genres) { if (g.lowercase() in seeds) { hit = true; break } }
            if (hit) yes.add(m) else no.add(m)
        }
        return yes + no
    }
    var hot by remember(flavour) { mutableStateOf<List<MediaItem>?>(null) }
    LaunchedEffect(flavour, extItems) {
        hot = if (flavour == HomeFlavour.DEFAULT) SearchDiscovery.trending()
        else if (extItems.isNotEmpty()) extItems.take(12)
        else SearchDiscovery.discover(listOf("movie", "tv"), "16", animLang, "popularity.desc")
    }

    fun com.hikari.app.data.HistoryEntry.toItem() = MediaItem(providerId = providerId, id = mediaId, title = title, type = type, posterUrl = posterUrl)
    val basis = remember(continueEntries, featured, extRecent, extDistinct, flavour) {
        if (flavour == HomeFlavour.DEFAULT) {
            continueEntries.firstOrNull()?.toItem() ?: featured.firstOrNull()
        } else {
            // Same-extension basis only: your last watch inside THIS extension,
            // else its first catalog item. A movie you watched must never title
            // a donghua/anime row — and with no extension basis the row hides.
            extRecent.firstOrNull()?.toItem() ?: extDistinct.firstOrNull()
        }
    }
    var like by remember(basis) { mutableStateOf<List<MediaItem>?>(null) }
    LaunchedEffect(basis, flavour, extDistinct) {
        if (flavour != HomeFlavour.DEFAULT) {
            val b = basis
            like = if (b == null || extDistinct.isEmpty()) emptyList()
            else {
                val pool = extDistinct.filterNot { it.providerId == b.providerId && it.id == b.id }
                val bFull = extDistinct.firstOrNull { it.title.equals(b.title, ignoreCase = true) }
                val bGenres = bFull?.genres.orEmpty().map { it.lowercase() }.toSet()
                val matched = if (bGenres.isEmpty()) pool.filter { it.type == b.type }
                else pool.filter { m -> m.type == b.type && m.genres.any { g -> g.lowercase() in bGenres } }
                matched.ifEmpty { pool.filter { it.type == b.type } }.ifEmpty { pool }.take(12)
            }
        } else if (basis == null) like = emptyList() else like = SearchDiscovery.similarFor(basis)
    }

    var top10 by remember(flavour) { mutableStateOf<List<MediaItem>?>(null) }
    LaunchedEffect(flavour, extItems, extRecent) {
        if (flavour != HomeFlavour.DEFAULT && extDistinct.isNotEmpty()) { top10 = personalizedExt().take(10); return@LaunchedEffect }
        val g = if (flavour == HomeFlavour.DEFAULT) "" else "16"
        top10 = SearchDiscovery.discover(listOf("movie", "tv"), g, animLang, "vote_average.desc", 500).take(10)
    }

    var series by remember(flavour) { mutableStateOf<List<MediaItem>?>(null) }
    LaunchedEffect(flavour, extDistinct) {
        if (flavour != HomeFlavour.DEFAULT && extDistinct.isNotEmpty()) {
            val s = extDistinct.filter { it.type == MediaType.SERIES }.take(12)
            series = if (s.isNotEmpty()) s else extDistinct.take(12)
            return@LaunchedEffect
        }
        val g = if (flavour == HomeFlavour.DEFAULT) "" else "16"
        series = SearchDiscovery.discover(listOf("tv"), g, animLang, "popularity.desc")
    }

    var cinemas by remember(flavour) { mutableStateOf<List<MediaItem>?>(null) }
    LaunchedEffect(flavour, extItems) {
        if (flavour != HomeFlavour.DEFAULT) { cinemas = emptyList(); return@LaunchedEffect }
        cinemas = if (flavour == HomeFlavour.DEFAULT) SearchDiscovery.nowPlaying()
        else SearchDiscovery.airingNow("16", animLang)
    }

    var picks by remember(flavour) { mutableStateOf<List<MediaItem>?>(null) }
    LaunchedEffect(flavour, extItems, extRecent) {
        if (flavour != HomeFlavour.DEFAULT && extDistinct.isNotEmpty()) {
            val ordered = personalizedExt()
            val rot = java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_YEAR) % ordered.size
            picks = (ordered + ordered).drop(rot).take(12)
            return@LaunchedEffect
        }
        val lang = if (flavour == HomeFlavour.DEFAULT) "ja" else animLang
        picks = SearchDiscovery.discover(listOf("movie", "tv"), "16", lang, "popularity.desc")
    }

    var greats by remember(flavour) { mutableStateOf<List<MediaItem>?>(null) }
    LaunchedEffect(flavour, extItems) {
        if (flavour != HomeFlavour.DEFAULT && extDistinct.isNotEmpty()) { greats = personalizedExt().asReversed().take(12); return@LaunchedEffect }
        val g = if (flavour == HomeFlavour.DEFAULT) "" else "16"
        greats = SearchDiscovery.discover(listOf("movie", "tv"), g, animLang, "vote_average.desc", 2000)
    }

    var soon by remember(flavour) { mutableStateOf<List<MediaItem>?>(null) }
    LaunchedEffect(flavour, extItems) {
        if (flavour != HomeFlavour.DEFAULT) { soon = emptyList(); return@LaunchedEffect }
        soon = if (flavour == HomeFlavour.DEFAULT) SearchDiscovery.comingSoon()
        else SearchDiscovery.discover(listOf("movie", "tv"), "16", animLang, "popularity.desc")
    }

    Column(Modifier.fillMaxWidth()) {
        HomeDiscoveryRow(title = "Hot right now", items = hot, onOpen = onOpen, onShowAll = {
            onGrid("Hot right now", "all", if (flavour == HomeFlavour.DEFAULT) "" else "16", animLang, "popularity.desc", "", "")
        })
        if (basis != null && like?.isNotEmpty() == true) {
            HomeDiscoveryRow(title = "If you like ${basis.title}", items = like, onOpen = onOpen, onShowAll = {
                val g = basis.genres.firstOrNull()?.let { com.hikari.app.data.Genres.tmdbGenreFilter(it) }.orEmpty()
                onGrid("If you like ${basis.title}", "all", g, animLang, "popularity.desc", "", "")
            })
        }
        HomeDiscoveryRow(title = "Today's top 10", items = top10, onOpen = onOpen, ranked = true, onShowAll = {
            onGrid("Today's top 10", "all", if (flavour == HomeFlavour.DEFAULT) "" else "16", animLang, "vote_average.desc", "500", "")
        })
        HomeDiscoveryRow(title = "Series everyone is watching", items = series, onOpen = onOpen, onShowAll = {
            onGrid("Series everyone is watching", "tv", if (flavour == HomeFlavour.DEFAULT) "" else "16", animLang, "popularity.desc", "", "")
        })
        HomeDiscoveryRow(
            title = if (flavour == HomeFlavour.DEFAULT) "In cinemas now" else "Airing now",
            items = cinemas, onOpen = onOpen, onShowAll = {
                if (flavour == HomeFlavour.DEFAULT) onGrid("In cinemas now", "movie", "", "", "popularity.desc", "", recentFrom)
                else onGrid("Airing now", "tv", "16", animLang, "popularity.desc", "", "")
            },
        )
        HomeDiscoveryRow(
            title = if (flavour == HomeFlavour.DONGHUA) "Donghua picks" else "Anime picks",
            items = picks, onOpen = onOpen, onShowAll = {
                onGrid(if (flavour == HomeFlavour.DONGHUA) "Donghua picks" else "Anime picks", "all", "16", if (flavour == HomeFlavour.DEFAULT) "ja" else animLang, "popularity.desc", "", "")
            },
        )
        HomeDiscoveryRow(title = "All-time greats", items = greats, onOpen = onOpen, onShowAll = {
            onGrid("All-time greats", "all", if (flavour == HomeFlavour.DEFAULT) "" else "16", animLang, "vote_average.desc", "2000", "")
        })
        HomeDiscoveryRow(title = "Coming soon", items = soon, onOpen = onOpen, onShowAll = {
            onGrid("Coming soon", "movie", if (flavour == HomeFlavour.DEFAULT) "" else "16", animLang, "popularity.desc", "", tomorrow)
        })
    }
}

/** One discovery row: red-bar header with Show All plus a horizontal rail
 *  of badge+rating cards (ranked numerals for Top 10). Empty finals hide. */
@Composable
private fun HomeDiscoveryRow(
    title: String,
    items: List<MediaItem>?,
    onOpen: (MediaItem) -> Unit,
    onShowAll: () -> Unit,
    ranked: Boolean = false,
) {
    if (items != null && items.isEmpty()) return
    Column(Modifier.fillMaxWidth()) {
        HomeSectionHeader(title, onShowAll = onShowAll)
        if (items == null) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(5) {
                    Box(
                        Modifier
                            .width(110.dp)
                            .aspectRatio(2f / 3f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    )
                }
            }
        } else {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                itemsIndexed(items, key = { _, m -> m.type.name + "|" + m.id }) { i, m ->
                    if (ranked) HomeTop10Card(rank = i + 1, item = m, onClick = { onOpen(m) })
                    else HomeDiscoveryCard(item = m, onClick = { onOpen(m) }, modifier = Modifier.width(110.dp))
                }
            }
        }
    }
}

/** Portrait card with type badge + rating, for the discovery rails. */
@Composable
private fun HomeDiscoveryCard(
    item: MediaItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isExprCard = com.hikari.app.ui.theme.isExpressiveUi() && !TvMode.current()
    val prem = (isPremiumUi() || isExprCard) && !TvMode.current()
    val pal = if (prem && !isExprCard) rememberPremiumPalette() else null
    val cardShape = RoundedCornerShape(if (isExprCard) 20.dp else if (prem) 16.dp else 12.dp)
    Column(
        modifier
            .then(if (prem && !isExprCard) Modifier.premiumPressScale() else Modifier)
            .clip(cardShape)
            .clickable(onClick = onClick),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(cardShape)
                .background(if (isExprCard) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceVariant)
                .then(if (prem && pal != null) Modifier.border(1.dp, pal.rimBrush, cardShape) else Modifier)
        ) {
            AsyncImage(
                model = Artwork.model(item),
                contentDescription = item.title,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
            val typeLabel = when (item.type) {
                MediaType.SERIES -> "Series"
                MediaType.MOVIE -> "Movie"
                else -> ""
            }
            if (typeLabel.isNotBlank()) {
                Box(
                    Modifier
                        .align(if (prem) Alignment.BottomStart else Alignment.TopStart)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(if (prem) 8.dp else 6.dp))
                        .background(androidx.compose.ui.graphics.Color.Black.copy(alpha = if (prem) 0.76f else 0.65f))
                        .then(
                            if (prem) Modifier.border(0.75.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(8.dp))
                            else Modifier
                        )
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                ) {
                    Text(
                        typeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (prem) FontWeight.SemiBold else FontWeight.Normal,
                        color = androidx.compose.ui.graphics.Color.White,
                        fontSize = 10.sp,
                    )
                }
            }
            if (prem && (item.rating ?: 0.0) > 0) {
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.Black.copy(alpha = 0.72f))
                        .border(0.75.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 6.dp, vertical = 3.dp)
                ) {
                    Text(
                        "★ " + String.format(java.util.Locale.US, "%.1f", item.rating),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFFD56B),
                        fontSize = 10.sp,
                    )
                }
            }
        }
        Text(
            item.title,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = if (prem) FontWeight.Medium else FontWeight.Normal,
            maxLines = 2,
            minLines = 2,
            overflow = TextOverflow.Ellipsis,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(top = 6.dp, start = 2.dp, end = 2.dp),
        )
        if (!prem) {
            val ratingText = (item.rating ?: 0.0).takeIf { it > 0.0 }
                ?.let { "★ " + String.format(java.util.Locale.US, "%.1f", it) } ?: " "
            Text(
                ratingText,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                minLines = 1,
                modifier = Modifier.padding(start = 2.dp, top = 1.dp),
            )
        }
    }
}

/** Ranked Top 10 cell: oversized numeral beside the badge+rating card. */
@Composable
private fun HomeTop10Card(rank: Int, item: MediaItem, onClick: () -> Unit) {
    Row(
        Modifier.width(150.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        Text(
            rank.toString(),
            style = MaterialTheme.typography.displayLarge,
            fontWeight = FontWeight.Black,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(end = 4.dp, bottom = 30.dp),
        )
        HomeDiscoveryCard(item = item, onClick = onClick, modifier = Modifier.weight(1f))
    }
}

internal data class HomeGenre(
    val name: String,
    val genresText: String,
    val keywordsText: String,
)

/** Full-width Genres entry below the hero: an artwork-backed card (like the
 *  reference app's Schedule/Genres pair) opening every genre as image cards
 *  (see GenresOverlay). */
@Composable
private fun HomeGenresButton(onClick: () -> Unit) {
    var art by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        val ids = com.hikari.app.data.Genres.tmdbGenreFilter("Action")
        art = GenreArt.artFor("Action", ids, "")
    }
    Box(
        Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 10.dp)
            .height(64.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (art != null) {
            coil.compose.AsyncImage(
                model = art,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        } else {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            )
        }
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0f to Color.Black.copy(alpha = 0.72f),
                        0.6f to Color.Black.copy(alpha = 0.45f),
                        1f to Color.Black.copy(alpha = 0.25f),
                    )
                ),
        )
        Row(
            Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                Icons.Filled.List,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(10.dp))
            Text(
                tr("Genres"),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
            )
        }
    }
}

/** The strip is gone: genres live only behind the Genres button now. */
