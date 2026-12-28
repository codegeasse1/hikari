package com.hikari.app.ui.screens
import com.hikari.app.tv.TvUi
import com.hikari.app.i18n.tr
import com.hikari.app.i18n.I18n

import com.hikari.app.tv.tvObsidianFocus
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Brush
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LibraryAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.hikari.app.HikariApp
import com.hikari.app.data.LibraryCategory
import com.hikari.app.data.MediaType
import com.hikari.app.data.MediaItem
import com.hikari.app.data.TrackerLibraryRepository
import com.hikari.app.ui.Artwork
import com.hikari.app.ui.PosterArt
import com.hikari.app.ui.PosterStyle
import com.hikari.app.ui.components.CategoryManagerSheet
import com.hikari.app.ui.components.CategoryPickerSheet
import com.hikari.app.ui.components.EmptyState
import com.hikari.app.ui.components.GlassSearchField
import com.hikari.app.ui.components.RevealAxis
import com.hikari.app.ui.components.scrollReveal
import com.hikari.app.ui.navigation.LocalTaskbarInset
import com.hikari.app.ui.navigation.Routes
import com.hikari.app.ui.premium.PremiumActionPill
import com.hikari.app.ui.premium.PremiumBentoCard
import com.hikari.app.ui.premium.PremiumIconPill
import com.hikari.app.ui.premium.PremiumSectionHeader
import com.hikari.app.ui.premium.PremiumSubPageHeader
import com.hikari.app.ui.premium.isPremiumUi
import com.hikari.app.ui.premium.premiumPressScale
import com.hikari.app.ui.premium.rememberPremiumPalette
import com.hikari.app.ui.rememberPosterScore
import com.hikari.app.ui.rememberPosterStyle
import com.hikari.app.ui.shape
import com.hikari.app.ui.rememberVisibleItems
import kotlinx.coroutines.launch

@Composable
fun LibraryScreen(nav: NavHostController, embedded: Boolean = false) {
    val context = LocalContext.current
    val app = context.applicationContext as HikariApp
    val scope = rememberCoroutineScope()

    val favoritesFlow = remember { app.store.favoritesFlow() }
    val favorites by favoritesFlow.collectAsState(initial = emptyList())
    // The store appends a newly-saved title at the END of the list, so the
    // newest is first here (and legacy duplicates collapse to one card).
    val saved = remember(favorites) { favorites.asReversed().distinctBy { it.uniqueId } }

    val categoriesFlow = remember { app.store.libraryCategoriesFlow() }
    val categories by categoriesFlow.collectAsState(initial = LibraryCategory.DEFAULTS)
    val filedFlow = remember { app.store.favoriteCategoriesFlow() }
    val filed by filedFlow.collectAsState(initial = emptyMap())

    var activeCategory by remember { mutableStateOf<String?>(null) }
    var activeType by remember { mutableStateOf<String?>(null) }
    // Library has two independent surfaces: what was saved inside Hikari and
    // the shelves of the connected tracker. The tab is remembered.
    val persistedTab by app.store.libraryTabFlow().collectAsState(initial = "hikari")
    var activeTab by remember { mutableStateOf("hikari") }
    LaunchedEffect(persistedTab) {
        if (activeTab != persistedTab) {
            activeTab = persistedTab
            activeType = null
        }
    }
    fun switchTab(tab: String) {
        if (activeTab == tab) return
        activeTab = tab
        activeType = null
        scope.launch { runCatching { app.store.setLibraryTab(tab) } }
    }
    var moving by remember { mutableStateOf<MediaItem?>(null) }
    var managing by remember { mutableStateOf(false) }
    val style = rememberPosterStyle()
    // Followed manga share this page (see the shelf below). Read through the
    // store's revision so following/unfollowing a title anywhere updates it.
    val mangaRev = rememberMangaRevision()
    val hasManga = remember(mangaRev) { com.hikari.app.manga.MangaStore.library().isNotEmpty() }

    // A category that was just deleted must not keep filtering the grid.
    LaunchedEffect(categories) {
        val id = activeCategory
        if (id != null && categories.none { it.id == id }) activeCategory = null
    }

    // Anime = Aniyomi extensions (no movie/series concept at catalog time);
    // Movies/Series = the saved video type; Manga lives in MangaStore on its
    // own shelf below, not in this grid.
    val typeOf: (MediaItem) -> String = { item ->
        when {
            item.providerId.startsWith("aniyomi|") || item.rawType == "aniyomi" || item.rawType == "anime" -> "anime"
            item.rawType == "manga" -> "manga"
            item.type == MediaType.MOVIE -> "movie"
            item.type == MediaType.SERIES -> "series"
            else -> "other"
        }
    }
    val mangaCount = remember(mangaRev) { com.hikari.app.manga.MangaStore.library().size }
    // Labels are read HERE (composable position): tr() cannot run inside a
    // LazyRow/LazyVerticalGrid item scope.
    val labelAll = tr("All")
    val labelAnime = tr("Anime")
    val labelMovies = tr("Movies")
    val labelSeries = tr("Series")
    val labelManga = tr("Manga")
    val shown = remember(saved, activeCategory, filed, activeType) {
        val id = activeCategory
        val base = if (id == null) saved else saved.filter { filed[it.uniqueId].orEmpty().contains(id) }
        when (activeType) {
            "anime", "movie", "series", "manga" -> base.filter { typeOf(it) == activeType }
            else -> base
        }
    }
    val trackerSource by app.store.trackerLibrarySourceFlow().collectAsState(initial = "nuvio")
    var remoteShelves by remember { mutableStateOf<List<TrackerLibraryRepository.Shelf>>(emptyList()) }
    var remoteError by remember { mutableStateOf<String?>(null) }
    var remoteLoading by remember { mutableStateOf(false) }
    // Background refresh behind stale shelves — the list stays visible.
    var remoteUpdating by remember { mutableStateOf(false) }
    // Tapping the tracker error retries the load in place — a transient
    // rate-limit no longer needs an app restart to clear.
    var trackerRetry by remember { mutableStateOf(0) }
    LaunchedEffect(trackerSource, trackerRetry) {
        if (trackerSource == "nuvio") {
            remoteShelves = emptyList()
            remoteError = null
            remoteUpdating = false
        } else {
            // Stale-while-revalidate: paint whatever we last saw instantly,
            // then refresh behind it. Only a truly first load spins.
            val stale = TrackerLibraryRepository.peekAny(trackerSource)
            remoteShelves = stale ?: emptyList()
            remoteError = null
            remoteLoading = stale == null
            remoteUpdating = stale != null
            val result = TrackerLibraryRepository.load(app, refresh = TrackerLibraryRepository.peekFresh(trackerSource) == null)
            remoteShelves = result.getOrDefault(stale.orEmpty())
            remoteError = result.exceptionOrNull()?.message
            remoteLoading = false
            remoteUpdating = false
        }
    }
    // Type pills filter BOTH the saved grid and the tracker shelves (an AniList
    // Watching shelf is anime, its Reading shelf is manga). Counts cover both.
    val trackerItems = remember(remoteShelves) { remoteShelves.flatMap { it.items } }
    val visibleShelves = remember(remoteShelves, activeType) {
        if (activeType == null) remoteShelves
        else remoteShelves.mapNotNull { shelf ->
            val items = shelf.items.filter { typeOf(it) == activeType }
            if (items.isEmpty()) null else shelf.copy(items = items)
        }
    }

    val visibleSaved = rememberVisibleItems(shown)
    val msLibCfg = com.hikari.app.customization.HikariCustomStore.config.collectAsState().value
    val msLibTpl = if (msLibCfg.studioHubEnabled && !com.hikari.app.tv.TvMode.current()) {
        msLibCfg.myStuffUiTemplate
    } else com.hikari.app.customization.MyStuffUiTemplate.CLASSIC
    val libCols = when (msLibTpl) {
        com.hikari.app.customization.MyStuffUiTemplate.EDITORIAL_SHELF,
        com.hikari.app.customization.MyStuffUiTemplate.COMPACT_LEDGER -> GridCells.Fixed(1)
        com.hikari.app.customization.MyStuffUiTemplate.WALL_POSTERS -> GridCells.Fixed(3)
        com.hikari.app.customization.MyStuffUiTemplate.DASHBOARD_CARDS,
        com.hikari.app.customization.MyStuffUiTemplate.GLASS_HUB -> GridCells.Fixed(2)
        else -> GridCells.Adaptive(minSize = TvUi.gridMinFor(104))
    }

    LazyVerticalGrid(
        columns = libCols,
        // Library position held per category (see ScrollKeeper).
        state = com.hikari.app.ui.components.keptGridState("library:$activeTab:$activeCategory:$activeType:${msLibTpl.name}"),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = if (msLibTpl == com.hikari.app.customization.MyStuffUiTemplate.WALL_POSTERS) 12.dp else 14.dp,
            end = if (msLibTpl == com.hikari.app.customization.MyStuffUiTemplate.WALL_POSTERS) 12.dp else 14.dp,
            top = 14.dp,
            bottom = LocalTaskbarInset.current + 36.dp,
        ),
        horizontalArrangement = Arrangement.spacedBy(if (msLibTpl == com.hikari.app.customization.MyStuffUiTemplate.WALL_POSTERS) 10.dp else 10.dp),
        verticalArrangement = Arrangement.spacedBy(
            when (msLibTpl) {
                com.hikari.app.customization.MyStuffUiTemplate.WALL_POSTERS -> 18.dp
                com.hikari.app.customization.MyStuffUiTemplate.EDITORIAL_SHELF -> 0.dp
                com.hikari.app.customization.MyStuffUiTemplate.COMPACT_LEDGER -> 6.dp
                else -> 14.dp
            }
        ),
    ) {
        item(key = "library-header", span = { GridItemSpan(maxLineSpan) }) {
            Column(Modifier.padding(bottom = 2.dp)) {
                // Direct tabs/content on TV — no giant banner box above the library grid.
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        if (!embedded && !com.hikari.app.tv.TvMode.current()) {
                            Text(
                                tr("YOUR SPACE").uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 2.sp,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                tr("Library"),
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Black,
                                letterSpacing = (-0.5).sp,
                            )
                        }
                        Text(
                            if (activeTab == "trackers") {
                                if (trackerSource == "nuvio") I18n.t("Connect a tracker to see its lists here.")
                                else I18n.t("Watchlists and personal lists from your connected tracker")
                            } else if (saved.isEmpty()) {
                                I18n.t("Titles you save from the player show up here.")
                            } else {
                                I18n.t(if (saved.size == 1) "%s title saved" else "%s titles saved")
                                    .replace("%s", saved.size.toString())
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if ((isPremiumUi() || com.hikari.app.ui.theme.isExpressiveUi()) && !com.hikari.app.tv.TvMode.current()) {
                        PremiumIconPill(
                            icon = Icons.Filled.Category,
                            contentDescription = tr("Library categories"),
                            onClick = { managing = true },
                            size = 40.dp,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    } else {
                        IconButton(onClick = { managing = true }) {
                            Icon(
                                Icons.Filled.Category,
                                contentDescription = tr("Library categories"),
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }
        }
        item(key = "library-tabs", span = { GridItemSpan(maxLineSpan) }) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LibraryChip(
                    label = tr("Hikari"),
                    count = saved.size + mangaCount,
                    selected = activeTab == "hikari",
                ) { switchTab("hikari") }
                LibraryChip(
                    label = tr("Trackers"),
                    count = trackerItems.size,
                    selected = activeTab == "trackers",
                ) { switchTab("trackers") }
            }
        }
        if ((activeTab == "hikari" && (saved.isNotEmpty() || hasManga)) ||
            (activeTab == "trackers" && (remoteShelves.isNotEmpty() || trackerSource != "nuvio"))
        ) {
            item(key = "library-type", span = { GridItemSpan(maxLineSpan) }) {
                LazyRow(
                    Modifier
                        .fillMaxWidth()
                        .padding(bottom = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(end = 16.dp),
                ) {
                    item(key = "type-all") {
                        LibraryChip(
                            label = labelAll,
                            count = if (activeTab == "hikari") saved.size + mangaCount
                            else trackerItems.size,
                            selected = activeType == null,
                        ) { activeType = null }
                    }
                    val hikariTypeCount: (String) -> Int = { t ->
                        if (t == "manga") mangaCount else saved.count { typeOf(it) == t }
                    }
                    val trackerTypeCount: (String) -> Int = { t -> trackerItems.count { typeOf(it) == t } }
                    val countFor: (String) -> Int = { t ->
                        if (activeTab == "hikari") hikariTypeCount(t) else trackerTypeCount(t)
                    }
                    val types = listOf(
                        Triple("anime", labelAnime, countFor("anime")),
                        Triple("movie", labelMovies, countFor("movie")),
                        Triple("series", labelSeries, countFor("series")),
                        Triple("manga", labelManga, countFor("manga")),
                    )
                    items(types, key = { ti -> "type-" + ti.first }) { t ->
                        LibraryChip(
                            label = t.second,
                            count = t.third,
                            selected = activeType == t.first,
                        ) { activeType = if (activeType == t.first) null else t.first }
                    }
                }
            }
        }
        if (activeTab == "trackers" && trackerSource != "nuvio") {
            item(key = "tracker-library-header", span = { GridItemSpan(maxLineSpan) }) {
                Column(Modifier.padding(top = 4.dp, bottom = 2.dp)) {
                    if ((isPremiumUi() || com.hikari.app.ui.theme.isExpressiveUi()) && !com.hikari.app.tv.TvMode.current()) {
                        PremiumSectionHeader(
                            title = tr("Tracker library"),
                            subtitle = tr("Watchlists and personal lists from your connected tracker"),
                        )
                    } else {
                        Text(tr("Tracker library"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(tr("Watchlists and personal lists from your connected tracker"),
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (remoteLoading) Text(tr("Loading…"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    else if (remoteUpdating) Text(tr("Updating…"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    else if (!remoteError.isNullOrBlank()) Text(
                        remoteError.orEmpty(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.clickable { trackerRetry++ },
                    )
                }
            }
            visibleShelves.forEachIndexed { shelfIndex, shelf ->
                item(key = "tracker-shelf-${shelf.key}-$shelfIndex", span = { GridItemSpan(maxLineSpan) }) {
                    Column {
                        val showAll = {
                            Routes.safeNavigate(
                                nav,
                                Routes.trackerShelf(trackerSource, shelf.key, shelf.title, activeType.orEmpty()),
                            )
                        }
                        val accent = MaterialTheme.colorScheme.primary
                        val shelfHeaderBlock: @Composable () -> Unit = {
                            if (com.hikari.app.ui.theme.isExpressiveUi() && !com.hikari.app.tv.TvMode.current()) {
                                Row(
                                    Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Box(
                                        Modifier.size(9.dp).clip(CircleShape).background(accent),
                                    )
                                    Text(
                                        shelf.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Box(
                                        Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(MaterialTheme.colorScheme.primaryContainer)
                                            .clickable(onClick = showAll)
                                            .padding(horizontal = 9.dp, vertical = 3.dp),
                                    ) {
                                        Text(
                                            "${shelf.items.size}",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        )
                                    }
                                    Box(
                                        Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                            .clickable(onClick = showAll)
                                            .padding(horizontal = 10.dp, vertical = 4.dp),
                                    ) {
                                        Text(
                                            tr("All ›"),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                }
                            } else when (msLibTpl) {
                                com.hikari.app.customization.MyStuffUiTemplate.WALL_POSTERS -> Column(
                                    Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 8.dp),
                                ) {
                                    Row(
                                        Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Box(Modifier.width(4.dp).height(22.dp).clip(RoundedCornerShape(2.dp)).background(accent))
                                        Text(
                                            shelf.title.uppercase(),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Black,
                                            letterSpacing = 0.8.sp,
                                            color = MaterialTheme.colorScheme.onBackground,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Box(
                                            Modifier.clip(RoundedCornerShape(50))
                                                .background(accent.copy(alpha = 0.16f))
                                                .clickable(onClick = showAll)
                                                .padding(horizontal = 8.dp, vertical = 3.dp),
                                        ) {
                                            Text("${shelf.items.size}", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = accent)
                                        }
                                        Box(
                                            Modifier.clip(RoundedCornerShape(50))
                                                .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.9f))
                                                .clickable(onClick = showAll)
                                                .padding(horizontal = 9.dp, vertical = 3.dp),
                                        ) {
                                            Text(tr("ALL ›").uppercase(), fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurface, letterSpacing = 0.4.sp)
                                        }
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    androidx.compose.material3.HorizontalDivider(color = accent.copy(alpha = 0.3f))
                                }
                                com.hikari.app.customization.MyStuffUiTemplate.EDITORIAL_SHELF -> Column(Modifier.fillMaxWidth().padding(top = 8.dp)) {
                                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                                        Text(shelf.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black, modifier = Modifier.weight(1f), maxLines = 1)
                                        Text("${shelf.items.size} · ${tr("Show all")}", style = MaterialTheme.typography.labelSmall, color = accent, fontWeight = FontWeight.Bold, modifier = Modifier.clickable(onClick = showAll))
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.28f))
                                }
                                com.hikari.app.customization.MyStuffUiTemplate.DASHBOARD_CARDS -> Row(
                                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(accent.copy(alpha = 0.12f)).padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(shelf.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
                                    Box(Modifier.clip(RoundedCornerShape(50)).background(accent).clickable(onClick = showAll).padding(horizontal = 10.dp, vertical = 4.dp)) {
                                        Text("${shelf.items.size} · ${tr("All")}", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onPrimary)
                                    }
                                }
                                com.hikari.app.customization.MyStuffUiTemplate.GLASS_HUB -> Row(
                                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.7f)).border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f), RoundedCornerShape(16.dp)).padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(shelf.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                    Text("${shelf.items.size} ›", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = accent, modifier = Modifier.clickable(onClick = showAll))
                                }
                                com.hikari.app.customization.MyStuffUiTemplate.COMPACT_LEDGER -> Row(
                                    Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(shelf.title.uppercase(), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = accent, letterSpacing = 0.8.sp, modifier = Modifier.weight(1f))
                                    Text("${shelf.items.size} · ${tr("All")}", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.clickable(onClick = showAll))
                                }
                                else -> if ((isPremiumUi() || com.hikari.app.ui.theme.isExpressiveUi()) && !com.hikari.app.tv.TvMode.current()) {
                                    PremiumSectionHeader(
                                        title = shelf.title,
                                        count = shelf.items.size,
                                        modifier = Modifier.padding(top = 6.dp),
                                        trailing = {
                                            PremiumActionPill(
                                                label = tr("Show all"),
                                                onClick = showAll,
                                                primary = false,
                                                contentPadding = PaddingValues(horizontal = 11.dp, vertical = 5.dp),
                                            )
                                        },
                                    )
                                } else {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(shelf.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(shelf.items.size.toString(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Spacer(Modifier.width(4.dp))
                                        TextButton(onClick = showAll) { Text(tr("Show all")) }
                                    }
                                }
                            }
                        }
                        shelfHeaderBlock()
                        when (msLibTpl) {
                            com.hikari.app.customization.MyStuffUiTemplate.WALL_POSTERS -> {
                                Column(Modifier.fillMaxWidth().padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                    shelf.items.take(9).chunked(3).forEach { rowItems ->
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            rowItems.forEach { item ->
                                                Column(
                                                    Modifier.weight(1f).clickable { openTrackerItem(nav, item) },
                                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                                ) {
                                                    Box(
                                                        Modifier.fillMaxWidth().aspectRatio(2f / 3f)
                                                            .clip(RoundedCornerShape(14.dp))
                                                            .background(MaterialTheme.colorScheme.surfaceVariant),
                                                    ) {
                                                        PosterArt(model = Artwork.model(item), contentDescription = item.title, style = style, modifier = Modifier.fillMaxSize())
                                                        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.55f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.55f))))
                                                    }
                                                    Text(
                                                        item.title,
                                                        fontSize = 12.sp,
                                                        lineHeight = 15.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        maxLines = 2,
                                                        minLines = 2,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.padding(horizontal = 2.dp),
                                                    )
                                                }
                                            }
                                            repeat(3 - rowItems.size) { Spacer(Modifier.weight(1f)) }
                                        }
                                    }
                                }
                            }
                            com.hikari.app.customization.MyStuffUiTemplate.EDITORIAL_SHELF -> {
                                Column(Modifier.fillMaxWidth()) {
                                    shelf.items.take(6).forEachIndexed { idx, item ->
                                        Row(
                                            Modifier.fillMaxWidth().clickable { openTrackerItem(nav, item) }.padding(vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            Text("%02d".format(idx + 1), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black, color = accent.copy(alpha = 0.8f))
                                            PosterArt(model = Artwork.model(item), contentDescription = item.title, style = style, modifier = Modifier.size(44.dp, 62.dp).clip(RoundedCornerShape(6.dp)))
                                            Column(Modifier.weight(1f)) {
                                                Text(item.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.ExtraBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                                item.year?.let { Text("$it", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                                            }
                                            Text("›", fontSize = 20.sp, color = accent)
                                        }
                                        androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                                    }
                                }
                            }
                            com.hikari.app.customization.MyStuffUiTemplate.COMPACT_LEDGER -> {
                                Column(Modifier.fillMaxWidth().padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    shelf.items.take(8).forEach { item ->
                                        Row(
                                            Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                                                .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.7f))
                                                .clickable { openTrackerItem(nav, item) }
                                                .padding(horizontal = 8.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            PosterArt(model = Artwork.model(item), contentDescription = item.title, style = style, modifier = Modifier.size(32.dp, 44.dp).clip(RoundedCornerShape(5.dp)))
                                            Text(item.title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                            item.rating?.takeIf { it > 0.0 }?.let { Text("★ %.1f".format(it), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = accent) }
                                        }
                                    }
                                }
                            }
                            com.hikari.app.customization.MyStuffUiTemplate.DASHBOARD_CARDS -> {
                                LazyRow(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    items(shelf.items.take(12), key = { it.uniqueId }) { item ->
                                        Box(
                                            Modifier.width(176.dp).aspectRatio(16f / 10f).clip(RoundedCornerShape(16.dp))
                                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                                .border(1.dp, accent.copy(alpha = 0.22f), RoundedCornerShape(16.dp))
                                                .clickable { openTrackerItem(nav, item) },
                                        ) {
                                            PosterArt(model = Artwork.backdropModel(item), contentDescription = item.title, style = style, modifier = Modifier.fillMaxSize())
                                            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.88f)))))
                                            Text(item.title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.align(Alignment.BottomStart).padding(10.dp))
                                        }
                                    }
                                }
                            }
                            com.hikari.app.customization.MyStuffUiTemplate.GLASS_HUB -> {
                                LazyRow(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    items(shelf.items.take(12), key = { it.uniqueId }) { item ->
                                        Column(
                                            Modifier.width(120.dp).clip(RoundedCornerShape(20.dp))
                                                .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f))
                                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
                                                .clickable { openTrackerItem(nav, item) }
                                                .padding(6.dp),
                                        ) {
                                            PosterArt(model = Artwork.model(item), contentDescription = item.title, style = style, modifier = Modifier.fillMaxWidth().aspectRatio(0.67f).clip(RoundedCornerShape(14.dp)))
                                            Text(item.title, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 5.dp, start = 2.dp, end = 2.dp))
                                        }
                                    }
                                }
                            }
                            else -> LazyRow(
                                modifier = Modifier.fillMaxWidth().padding(top = 8.dp).height(214.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                items(shelf.items.take(12), key = { it.uniqueId }) { item ->
                                    TrackerLibraryCard(item = item, onClick = { openTrackerItem(nav, item) })
                                }
                                if (shelf.items.size > 12) {
                                    item(key = "${shelf.key}-showall") {
                                        ShowAllTile(
                                            remaining = shelf.items.size - 12,
                                            onClick = {
                                                Routes.safeNavigate(
                                                    nav,
                                                    Routes.trackerShelf(trackerSource, shelf.key, shelf.title, activeType.orEmpty()),
                                                )
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (activeTab == "trackers" && trackerSource == "nuvio") {
            item(key = "tracker-connect-empty", span = { GridItemSpan(maxLineSpan) }) {
                if (com.hikari.app.tv.TvMode.current()) {
                    com.hikari.app.tv.TvObsidianEmptyCard(
                        icon = Icons.Filled.LibraryAdd,
                        title = tr("No tracker connected"),
                        subtitle = tr(
                            "Connect AniList, MyAnimeList, Trakt, Simkl, Kitsu or " +
                                "Shikimori in Settings → Trackers and its watchlists " +
                                "will appear here."
                        ),
                        actionLabel = tr("Open trackers"),
                        onAction = { Routes.navigateTab(nav, Routes.SETTINGS) },
                    )
                } else {
                    EmptyState(
                        title = tr("No tracker connected"),
                        subtitle = tr(
                            "Connect AniList, MyAnimeList, Trakt, Simkl, Kitsu or " +
                                "Shikimori in Settings → Trackers and its watchlists " +
                                "will appear here."
                        ),
                        actionLabel = tr("Open trackers"),
                        action = { Routes.navigateTab(nav, Routes.SETTINGS) },
                    )
                }
            }
        } else if (activeTab == "trackers" && !remoteLoading && remoteShelves.isEmpty()) {
            item(key = "tracker-empty", span = { GridItemSpan(maxLineSpan) }) {
                Box(
                    Modifier.fillMaxWidth().padding(vertical = 40.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        remoteError ?: tr("Nothing on your tracker yet."),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        if (activeTab == "hikari" && hasManga && (activeType == null || activeType == "manga")) {
            item(key = "library-manga", span = { GridItemSpan(maxLineSpan) }) {
                MangaLibraryShelf(nav)
            }
        }
        if (activeTab == "hikari" && saved.isNotEmpty()) {
            item(key = "library-chips", span = { GridItemSpan(maxLineSpan) }) {
                LazyRow(
                    Modifier
                        .fillMaxWidth()
                        .padding(bottom = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item(key = "chip-all") {
                        LibraryChip(
                            label = tr("All"),
                            count = saved.size,
                            selected = activeCategory == null,
                        ) { activeCategory = null }
                    }
                    items(categories, key = { "chip-${it.id}" }) { c ->
                        LibraryChip(
                            label = c.name,
                            count = saved.count { filed[it.uniqueId].orEmpty().contains(c.id) },
                            selected = activeCategory == c.id,
                        ) { activeCategory = if (activeCategory == c.id) null else c.id }
                    }
                }
            }
        }
        if (activeTab != "hikari") {
            // The Trackers tab renders its own shelves/empty state above; this
            // chain is the local Hikari grid only.
        } else if (activeType == "manga" && !hasManga) {
            item(key = "library-manga-empty", span = { GridItemSpan(maxLineSpan) }) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 40.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        tr("No manga followed yet."),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else if (saved.isEmpty()) {
            item(key = "library-empty", span = { GridItemSpan(maxLineSpan) }) {
                if (com.hikari.app.tv.TvMode.current()) {
                    com.hikari.app.tv.TvObsidianEmptyCard(
                        icon = Icons.Filled.Favorite,
                        title = tr("Your library is empty"),
                        subtitle = tr(
                            "Tap the heart in the player while watching a movie or series " +
                                "and it will be saved here for later."
                        ),
                        actionLabel = tr("Browse"),
                        onAction = { Routes.navigateTab(nav, Routes.HOME) },
                    )
                } else {
                    EmptyState(
                        title = tr("Your library is empty"),
                        subtitle = tr(
                            "Tap the heart in the player while watching a movie or series " +
                                "and it will be saved here for later."
                        ),
                        actionLabel = tr("Browse"),
                        action = { Routes.navigateTab(nav, Routes.HOME) },
                        action2Label = tr("Open manga"),
                        action2 = { Routes.navigateTab(nav, Routes.MANGA) },
                    )
                }
            }
        } else if (visibleSaved.isEmpty()) {
            item(key = "library-none", span = { GridItemSpan(maxLineSpan) }) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 40.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        tr("Nothing filed under this category yet."),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            items(visibleSaved, key = { it.uniqueId }) { item ->
                val openSaved = {
                    Routes.safeNavigate(
                        nav,
                        Routes.detail(
                            providerId = item.providerId,
                            type = item.type,
                            mediaId = item.id,
                            title = item.title,
                            posterUrl = item.posterUrl,
                            rawType = item.rawType,
                        )
                    )
                }
                val accent = MaterialTheme.colorScheme.primary
                when (msLibTpl) {
                    com.hikari.app.customization.MyStuffUiTemplate.WALL_POSTERS -> {
                        Column(
                            Modifier.fillMaxWidth().clickable(onClick = openSaved),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                Modifier.fillMaxWidth().aspectRatio(2f / 3f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                            ) {
                                PosterArt(model = Artwork.model(item), contentDescription = item.title, style = style, modifier = Modifier.fillMaxSize())
                                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.55f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.55f))))
                            }
                            Text(
                                item.title,
                                fontSize = 12.sp,
                                lineHeight = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                minLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 2.dp),
                            )
                        }
                    }
                    com.hikari.app.customization.MyStuffUiTemplate.EDITORIAL_SHELF -> {
                        Column(Modifier.fillMaxWidth().clickable(onClick = openSaved)) {
                            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                PosterArt(model = Artwork.model(item), contentDescription = item.title, style = style, modifier = Modifier.size(48.dp, 68.dp).clip(RoundedCornerShape(6.dp)))
                                Column(Modifier.weight(1f)) {
                                    Text(item.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Text(item.type.name.lowercase().replaceFirstChar { it.uppercase() }, fontSize = 11.sp, color = accent, fontWeight = FontWeight.SemiBold)
                                }
                                Text("›", fontSize = 20.sp, color = accent)
                            }
                            androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
                        }
                    }
                    com.hikari.app.customization.MyStuffUiTemplate.COMPACT_LEDGER -> {
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.7f))
                                .clickable(onClick = openSaved)
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            PosterArt(model = Artwork.model(item), contentDescription = item.title, style = style, modifier = Modifier.size(34.dp, 46.dp).clip(RoundedCornerShape(5.dp)))
                            Text(item.title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            Text(item.type.name.take(3), fontSize = 9.sp, fontWeight = FontWeight.Bold, color = accent)
                        }
                    }
                    com.hikari.app.customization.MyStuffUiTemplate.DASHBOARD_CARDS -> {
                        Box(Modifier.fillMaxWidth().aspectRatio(16f / 10f).clip(RoundedCornerShape(16.dp)).border(1.dp, accent.copy(alpha = 0.22f), RoundedCornerShape(16.dp)).clickable(onClick = openSaved)) {
                            PosterArt(model = Artwork.backdropModel(item), contentDescription = item.title, style = style, modifier = Modifier.fillMaxSize())
                            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.88f)))))
                            Text(item.title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.align(Alignment.BottomStart).padding(10.dp))
                        }
                    }
                    com.hikari.app.customization.MyStuffUiTemplate.GLASS_HUB -> {
                        Column(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f))
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
                                .clickable(onClick = openSaved)
                                .padding(6.dp),
                        ) {
                            PosterArt(model = Artwork.model(item), contentDescription = item.title, style = style, modifier = Modifier.fillMaxWidth().aspectRatio(0.67f).clip(RoundedCornerShape(14.dp)))
                            Text(item.title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 5.dp, start = 4.dp, end = 4.dp))
                        }
                    }
                    else -> LibraryCard(
                        item = item,
                        style = style,
                        categories = categories.filter { it.id in filed[item.uniqueId].orEmpty() },
                        onClick = openSaved,
                        onMove = { moving = item },
                        onRemove = { scope.launch { app.store.removeFavorite(item.uniqueId) } },
                    )
                }
            }
        }
    }

    val movingItem = moving
    if (movingItem != null) {
        CategoryPickerSheet(
            title = tr("Move to"),
            subtitle = movingItem.title,
            categories = categories,
            selected = filed[movingItem.uniqueId].orEmpty(),
            confirmLabel = tr("Done"),
            onConfirm = { picked ->
                scope.launch { app.store.setFavoriteCategories(movingItem.uniqueId, picked) }
                moving = null
            },
            onCreateCategory = { name ->
                val c = app.store.addLibraryCategory(name)
                app.store.addFavoriteCategories(movingItem.uniqueId, setOf(c.id))
                c
            },
            onDismiss = { moving = null },
        )
    }

    if (managing) {
        CategoryManagerSheet(
            categories = categories,
            onRename = { id, name -> scope.launch { app.store.renameLibraryCategory(id, name) } },
            onDelete = { id -> scope.launch { app.store.removeLibraryCategory(id) } },
            onCreate = { name -> scope.launch { app.store.addLibraryCategory(name) } },
                onMove = { id, delta -> scope.launch { app.store.moveLibraryCategory(id, delta) } },
            onDismiss = { managing = false },
        )
    }
}

/** One filter pill above the grid. */
@Composable
private fun LibraryChip(label: String, count: Int, selected: Boolean, onClick: () -> Unit) {
    if (com.hikari.app.tv.TvMode.current()) {
        val shape = RoundedCornerShape(999.dp)
        Row(
            modifier = Modifier
                .clip(shape)
                .background(
                    if (selected) com.hikari.app.tv.TvObsidian.Accent
                    else com.hikari.app.tv.TvObsidian.SurfaceGlass
                )
                .border(
                    1.dp,
                    if (selected) com.hikari.app.tv.TvObsidian.AccentGlow
                    else com.hikari.app.tv.TvObsidian.GlassEdgeStrong,
                    shape,
                )
                .tvObsidianFocus(corner = 999.dp, scaleOnFocus = 1.05f)
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = label,
                color = if (selected) com.hikari.app.tv.TvObsidian.OnAccent
                else com.hikari.app.tv.TvObsidian.TextPrimary,
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                maxLines = 1,
                style = MaterialTheme.typography.labelLarge,
            )
            Text(
                text = count.toString(),
                color = if (selected) com.hikari.app.tv.TvObsidian.OnAccent.copy(alpha = 0.78f)
                else com.hikari.app.tv.TvObsidian.AccentGlow,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.labelMedium,
            )
        }
        return
    }
    if (com.hikari.app.ui.theme.isExpressiveUi() && !com.hikari.app.tv.TvMode.current()) {
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(50),
            color = if (selected) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            Row(
                Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                    else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (count > 0) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        count.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.82f)
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        return
    }
    val prem = isPremiumUi() && !com.hikari.app.tv.TvMode.current()
    if (prem) {
        val pal = rememberPremiumPalette()
        val shape = RoundedCornerShape(50)
        // Spectrum: each filter pill keeps its own role colour instead of all
        // selected states being the same rose.
        val selColor = pal.roleFor(label)
        val selInk = if (pal.isSpectrum) com.hikari.app.ui.theme.inkOn(selColor) else pal.onAccent
        Box(
            Modifier
                .clip(shape)
                .then(
                    if (selected) Modifier.background(selColor)
                    else Modifier
                        .background(pal.pillBg)
                        .border(1.dp, pal.pillBorder, shape)
                )
                .premiumPressScale()
                .clickable(onClick = onClick)
        ) {
            Row(
                Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) selInk else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (count > 0) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        count.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (selected) selInk.copy(alpha = 0.85f) else pal.roleFor(label),
                    )
                }
            }
        }
        return
    }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.20f)
        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
    ) {
        Row(
            Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (count > 0) {
                Spacer(Modifier.width(6.dp))
                Text(
                    count.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun LibraryCard(
    item: MediaItem,
    style: PosterStyle,
    categories: List<LibraryCategory>,
    onClick: () -> Unit,
    onMove: () -> Unit,
    onRemove: () -> Unit,
) {
    val isTvLib = com.hikari.app.tv.TvMode.current()
    val badge = rememberPosterScore(item, style)
    if (isTvLib) {
        // NEW STRUCTURAL LAYOUT: TV Collection Showcase Card — clean top 16:9
        // artwork frame + dedicated Obsidian bottom metadata deck with category
        // pills and inline Remove/Move action buttons (no corner overlap).
        val cardShape = RoundedCornerShape(18.dp)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(cardShape)
                .background(com.hikari.app.tv.TvObsidian.SurfaceCard)
                .border(1.dp, com.hikari.app.tv.TvObsidian.GlassEdgeStrong, cardShape)
                .tvObsidianFocus(corner = 18.dp, scaleOnFocus = 1.035f)
                .clickable(onClick = onClick)
                .scrollReveal(RevealAxis.Vertical),
        ) {
            PosterArt(
                model = Artwork.backdropModel(item),
                contentDescription = item.title,
                style = style,
                rating = item.rating,
                imdb = badge,
                item = item,
                ratingAlignment = Alignment.TopStart,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f),
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = com.hikari.app.tv.TvObsidian.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    val catLabel = categories.firstOrNull()?.name
                    if (!catLabel.isNullOrBlank()) {
                        com.hikari.app.tv.TvObsidianTag(
                            text = catLabel,
                            color = com.hikari.app.tv.TvObsidian.Accent,
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Box(
                        Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(com.hikari.app.tv.TvObsidian.SurfaceHigh)
                            .border(1.dp, com.hikari.app.tv.TvObsidian.GlassEdge, CircleShape)
                            .clickable(onClick = onMove),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Filled.LibraryAdd,
                            contentDescription = tr("Move to"),
                            tint = com.hikari.app.tv.TvObsidian.AccentGlow,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                    Box(
                        Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(com.hikari.app.tv.TvObsidian.Error.copy(alpha = 0.16f))
                            .border(1.dp, com.hikari.app.tv.TvObsidian.Error.copy(alpha = 0.42f), CircleShape)
                            .clickable(onClick = onRemove),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Filled.Favorite,
                            contentDescription = tr("Remove from library"),
                            tint = com.hikari.app.tv.TvObsidian.Error,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                }
            }
        }
        return
    }
    Column(
        Modifier
            .clickable(onClick = onClick)
            .scrollReveal(RevealAxis.Vertical)
    ) {
        PosterArt(
            model = if (isTvLib) Artwork.backdropModel(item) else Artwork.model(item),
            contentDescription = item.title,
            style = style,
            rating = item.rating,
            imdb = badge,
            item = item,
            // The top-right corner is this card's own remove button and the
            // bottom-right its "Move to", so the score takes the free corner.
            ratingAlignment = Alignment.BottomStart,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(if (isTvLib) 16f / 9f else 2f / 3f)
                .then(
                    if (isTvLib) Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.dp, com.hikari.app.tv.TvObsidian.GlassEdge, RoundedCornerShape(16.dp))
                    else Modifier
                ),
        ) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(28.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.Black.copy(alpha = 0.62f))
                    .clickable(onClick = onRemove),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Filled.Favorite,
                    contentDescription = tr("Remove from library"),
                    tint = Color.White,
                    modifier = Modifier.size(16.dp),
                )
            }
            // "Move to": the same picker the detail page uses, pre-ticked with
            // where the title is filed right now.
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
                    .size(28.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.Black.copy(alpha = 0.62f))
                    .clickable(onClick = onMove),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Filled.LibraryAdd,
                    contentDescription = tr("Move to"),
                    tint = Color.White,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        if (style.showTitles) {
            Text(
                item.title,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                color = if (com.hikari.app.tv.TvMode.current()) com.hikari.app.tv.TvDesktop.TextPrimary
                else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(top = 6.dp, start = 2.dp, end = 2.dp)
            )
            if (categories.isNotEmpty()) {
                Text(
                    categories.joinToString(" · ") { it.name },
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 2.dp, start = 2.dp, end = 2.dp)
                )
            }
        }
    }
}


@Composable
private fun TrackerLibraryCard(item: MediaItem, onClick: () -> Unit) {
    val style = rememberPosterStyle()
    val tvLib = com.hikari.app.tv.TvMode.current()
    val prem = !tvLib && (isPremiumUi() || com.hikari.app.ui.theme.isExpressiveUi())
    val pal = if (prem && !com.hikari.app.ui.theme.isExpressiveUi()) rememberPremiumPalette() else null
    val cardShape = RoundedCornerShape(if (tvLib) 16.dp else if (com.hikari.app.ui.theme.isExpressiveUi()) 20.dp else if (prem) 16.dp else 12.dp)
    Column(
        modifier = Modifier
            .width(if (tvLib) 280.dp else 112.dp)
            .then(
                if (tvLib) Modifier.tvObsidianFocus(corner = 16.dp, scaleOnFocus = 1.04f)
                else if (prem) Modifier.premiumPressScale()
                else Modifier
            )
            .clickable(onClick = onClick)
    ) {
        PosterArt(
            model = if (tvLib) Artwork.backdropModel(item) else Artwork.model(item),
            contentDescription = item.title,
            style = style,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(if (tvLib) 16f / 9f else 0.67f)
                .clip(cardShape)
                .then(
                    when {
                        tvLib -> Modifier.border(1.dp, com.hikari.app.tv.TvObsidian.GlassEdgeStrong, cardShape)
                        prem && pal != null -> Modifier.border(1.dp, pal.rimBrush, cardShape)
                        else -> Modifier
                    }
                ),
        )
        Text(item.title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold,
            color = if (tvLib) com.hikari.app.tv.TvObsidian.TextPrimary else Color.Unspecified,
            maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 6.dp))
    }
}

/** One tracker row's door: manga rows search the manga engines, everything else opens the video detail. */
private fun openTrackerItem(nav: NavHostController, item: MediaItem) {
    if (item.rawType == "manga") {
        Routes.safeNavigate(nav, Routes.mangaSearch(item.title))
    } else {
        Routes.safeNavigate(
            nav,
            Routes.detail(
                providerId = item.providerId, type = item.type, mediaId = item.id,
                title = item.title, posterUrl = item.posterUrl, rawType = item.rawType,
            ),
        )
    }
}

/** Trailing tile of a tracker row: opens the whole shelf as a catalogue grid. */
@Composable
private fun ShowAllTile(remaining: Int, onClick: () -> Unit) {
    val tvLib = com.hikari.app.tv.TvMode.current()
    Column(modifier = Modifier.width(if (tvLib) 280.dp else 112.dp)) {
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(if (tvLib) 8.dp else 12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
            modifier = Modifier.fillMaxWidth().aspectRatio(if (tvLib) 16f / 9f else 0.67f),
        ) {
            Column(
                Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    tr("Show all"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    if (remaining > 0) "+$remaining" else "",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Text(
            tr("Show all"),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

@Composable
fun TrackerShelfScreen(nav: NavHostController, source: String, shelfKey: String, title: String, filter: String = "") {
    val context = LocalContext.current
    val app = context.applicationContext as HikariApp
    val style = rememberPosterStyle()
    val tvLib = com.hikari.app.tv.TvMode.current()
    var items by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    // Same tap-to-retry as the library header: a transient tracker failure
    // reloads in place instead of needing a reopen.
    var shelfRetry by remember { mutableStateOf(0) }
    // tr() is @Composable: read every string HERE, never inside LaunchedEffect.
    val shelfNotFound = tr("Shelf not found.")
    // Instant find inside a big shelf (80+ synced manga): narrows the grid
    // as you type, so the title is one word away instead of a long scroll.
    var query by remember { mutableStateOf("") }
    val searchPlaceholder = tr("Search this shelf…")
    LaunchedEffect(source, shelfKey, shelfRetry) {
        // The shelf is usually already in memory from the Library page — paint
        // it instantly, then confirm behind it. No more double full-library
        // downloads (the old code re-fetched everything, doubling rate-limit
        // hits and blanking the grid when the second fetch failed).
        fun applyFilter(all: List<MediaItem>): List<MediaItem> = if (filter.isBlank()) all else all.filter {
            when (filter) {
                "anime" -> it.providerId.startsWith("aniyomi|") || it.rawType == "aniyomi" || it.rawType == "anime"
                "manga" -> it.rawType == "manga"
                "movie" -> it.type == MediaType.MOVIE
                "series" -> it.type == MediaType.SERIES
                else -> true
            }
        }
        val staleAll = TrackerLibraryRepository.peekAny(source)?.firstOrNull { it.key == shelfKey }?.items.orEmpty()
        items = applyFilter(staleAll)
        loading = staleAll.isEmpty()
        error = null
        val result = TrackerLibraryRepository.load(app, source, refresh = TrackerLibraryRepository.peekFresh(source) == null)
        val shelf = result.getOrNull()?.firstOrNull { it.key == shelfKey }
        val all = shelf?.items.orEmpty()
        items = applyFilter(all)
        if (result.isFailure && shelf == null) error = result.exceptionOrNull()?.message
        else if (shelf == null) error = shelfNotFound
        loading = false
    }
    Column(Modifier.fillMaxSize()) {
        val premShelf = isPremiumUi() && !com.hikari.app.tv.TvMode.current()
        if (com.hikari.app.ui.theme.isExpressiveUi() && !com.hikari.app.tv.TvMode.current()) {
            Row(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .clickable { nav.popBackStack() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Filled.ArrowBack,
                        contentDescription = tr("Back"),
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        if (title.isNotBlank()) title else tr("Tracker library"),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        if (items.size == 1) I18n.t("%s title").replace("%s", "1")
                        else I18n.t("%s titles").replace("%s", items.size.toString()),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            GlassSearchField(
                value = query,
                onValueChange = { query = it },
                placeholder = searchPlaceholder,
                height = 46.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
            )
        } else if (premShelf) {
            PremiumSubPageHeader(
                title = if (title.isNotBlank()) title else tr("Tracker library"),
                onBack = { nav.popBackStack() },
                subtitle = if (items.size == 1) I18n.t("%s title").replace("%s", "1")
                else I18n.t("%s titles").replace("%s", items.size.toString()),
            )
            GlassSearchField(
                value = query,
                onValueChange = { query = it },
                placeholder = searchPlaceholder,
                height = 46.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
            )
        } else {
            Row(
                Modifier.fillMaxWidth().padding(start = 4.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { nav.popBackStack() }) {
                    Icon(
                        Icons.Filled.ArrowBack,
                        contentDescription = tr("Back"),
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        if (title.isNotBlank()) title else tr("Tracker library"),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        if (items.size == 1) I18n.t("%s title").replace("%s", "1")
                        else I18n.t("%s titles").replace("%s", items.size.toString()),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium,
                placeholder = {
                    Text(
                        searchPlaceholder,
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
                    .padding(horizontal = 16.dp, vertical = 4.dp),
            )
        }
        val shown = if (query.isBlank()) items
        else items.filter { it.title.contains(query, ignoreCase = true) }
        when {
            loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(tr("Loading…"), style = MaterialTheme.typography.bodyMedium)
            }
            !error.isNullOrBlank() -> Box(
                Modifier.fillMaxSize().padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    error.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.clickable { shelfRetry++ },
                )
            }
            items.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(tr("Nothing here."), style = MaterialTheme.typography.bodyMedium)
            }
            shown.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    I18n.t("No title matches \"%s\".").replace("%s", query),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            else -> LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp, end = 16.dp, top = 8.dp,
                    bottom = LocalTaskbarInset.current + 16.dp,
                ),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                items(shown, key = { it.uniqueId }) { item ->
                    Column(Modifier.clickable(onClick = { openTrackerItem(nav, item) })) {
                        PosterArt(
                            model = if (tvLib) Artwork.backdropModel(item) else Artwork.model(item),
                            contentDescription = item.title,
                            style = style,
                            modifier = Modifier.fillMaxWidth()
                                .aspectRatio(if (tvLib) 16f / 9f else 0.67f)
                                .clip(RoundedCornerShape(if (tvLib) 8.dp else 12.dp)),
                        )
                        Text(
                            item.title,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium,
                            color = if (tvLib) com.hikari.app.tv.TvDesktop.TextPrimary else Color.Unspecified,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                }
            }
        }
    }
}
