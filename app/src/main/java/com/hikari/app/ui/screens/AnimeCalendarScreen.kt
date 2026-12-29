package com.hikari.app.ui.screens

import com.hikari.app.ui.components.RevealAxis
import com.hikari.app.ui.components.scrollReveal

import com.hikari.app.ui.navigation.LocalTaskbarInset
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import coil.compose.AsyncImage
import com.hikari.app.data.AnimeReleaseCalendarRepository
import com.hikari.app.data.MediaType
import com.hikari.app.tv.tvObsidianFocus
import com.hikari.app.tv.tvPress
import com.hikari.app.data.ReleaseCalendarRepository
import com.hikari.app.customization.HikariCustomStore
import com.hikari.app.customization.UpcomingUiTemplate
import com.hikari.app.ui.components.GlassSearchField
import com.hikari.app.ui.navigation.Routes
import com.hikari.app.ui.premium.PremiumBentoCard
import com.hikari.app.ui.premium.PremiumIconPill
import com.hikari.app.ui.premium.PremiumSectionHeader
import com.hikari.app.ui.premium.PremiumSegmentedBar
import com.hikari.app.ui.premium.isPremiumUi
import com.hikari.app.ui.premium.premiumPressScale
import com.hikari.app.ui.premium.rememberPremiumPalette
import com.hikari.app.ui.theme.pageBackground
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.max
import kotlinx.coroutines.launch

private const val TAB_ANIME = 0
private const val TAB_MOVIES = 1
private const val TAB_SERIES = 2

@Composable
fun AnimeCalendarScreen(nav: NavHostController) {
    var tab by rememberSaveable { mutableStateOf(TAB_ANIME) }
    val pager = rememberPagerState(initialPage = tab, pageCount = { 3 })
    val scope = rememberCoroutineScope()
    LaunchedEffect(tab) {
        if (pager.currentPage != tab) runCatching { pager.animateScrollToPage(tab) }
    }
    LaunchedEffect(pager.settledPage) {
        if (pager.settledPage != tab) tab = pager.settledPage
    }
    val isTvCal = com.hikari.app.tv.TvMode.current()
    val premCal = (isPremiumUi() || com.hikari.app.ui.theme.isExpressiveUi()) && !isTvCal
    Column(
        Modifier
            .fillMaxSize()
            .background(
                when {
                    isTvCal -> com.hikari.app.tv.TvObsidian.Background
                    premCal -> pageBackground()
                    else -> MaterialTheme.colorScheme.background
                }
            )
    ) {
        if (premCal) {
            PremiumSegmentedBar(
                labels = listOf("Anime", "Movies", "Series"),
                selectedIndex = tab,
                onSelect = { target ->
                    tab = target
                    scope.launch { runCatching { pager.animateScrollToPage(target) } }
                },
                icons = listOf(Icons.Filled.CalendarMonth, Icons.Filled.Movie, Icons.Filled.Tv),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
            )
        } else if (isTvCal) {
            com.hikari.app.tv.TvObsidianSegmentedTabs(
                labels = listOf("Anime", "Movies", "Series"),
                selectedIndex = tab,
                onSelect = { target ->
                    tab = target
                    scope.launch { runCatching { pager.animateScrollToPage(target) } }
                },
                modifier = Modifier.padding(horizontal = 36.dp, vertical = 8.dp),
            )
        } else {
            Row(
                Modifier.fillMaxWidth().padding(
                    start = if (com.hikari.app.tv.TvMode.current()) 20.dp else 20.dp,
                    end = 20.dp,
                    top = if (com.hikari.app.tv.TvMode.current()) 4.dp else 24.dp,
                ),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CalTab("Anime", Icons.Filled.CalendarMonth, tab == TAB_ANIME, Modifier.weight(1f)) {
                    tab = TAB_ANIME
                    scope.launch { runCatching { pager.animateScrollToPage(TAB_ANIME) } }
                }
                CalTab("Movies", Icons.Filled.Movie, tab == TAB_MOVIES, Modifier.weight(1f)) {
                    tab = TAB_MOVIES
                    scope.launch { runCatching { pager.animateScrollToPage(TAB_MOVIES) } }
                }
                CalTab("Series", Icons.Filled.Tv, tab == TAB_SERIES, Modifier.weight(1f)) {
                    tab = TAB_SERIES
                    scope.launch { runCatching { pager.animateScrollToPage(TAB_SERIES) } }
                }
            }
        }
        HorizontalPager(state = pager, modifier = Modifier.fillMaxSize()) { page ->
            when (page) {
                TAB_MOVIES -> TmdbCalendarPage(nav, ReleaseCalendarRepository.Kind.MOVIE)
                TAB_SERIES -> TmdbCalendarPage(nav, ReleaseCalendarRepository.Kind.TV)
                else -> AnimePage(nav)
            }
        }
    }
}

@Composable
private fun CalTab(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        tonalElevation = if (selected) 0.dp else 2.dp,
        shape = RoundedCornerShape(16.dp),
        color = if (selected) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .tvPress(previewPass = true, onClick = onClick),
    ) {
        Row(
            Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.onPrimary
                else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                label,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = if (selected) MaterialTheme.colorScheme.onPrimary
                else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun AnimePage(nav: NavHostController) {
    var releases by remember { mutableStateOf<List<AnimeReleaseCalendarRepository.Release>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var refresh by remember { mutableStateOf(0) }
    var query by remember { mutableStateOf("") }
    var selectedDateIso by rememberSaveable { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    val selectedDate = remember(selectedDateIso) {
        selectedDateIso?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
    }
    var dateReleases by remember { mutableStateOf<List<AnimeReleaseCalendarRepository.Release>>(emptyList()) }
    var dateLoading by remember { mutableStateOf(false) }

    LaunchedEffect(refresh) {
        loading = true
        releases = AnimeReleaseCalendarRepository.load()
        loading = false
    }
    LaunchedEffect(selectedDate, refresh) {
        val d = selectedDate
        if (d == null) {
            dateReleases = emptyList()
            dateLoading = false
        } else {
            dateLoading = true
            dateReleases = AnimeReleaseCalendarRepository.loadForDate(d)
            dateLoading = false
        }
    }

    val now = System.currentTimeMillis()
    val q = query.trim().lowercase()
    val upcoming = releases.filter { it.airAt >= now }.filter { q.isBlank() || it.title.lowercase().contains(q) }.take(80)
    val recent = releases.filter { it.airAt < now }.filter { q.isBlank() || it.title.lowercase().contains(q) }.sortedByDescending { it.airAt }.take(40)
    val daySelectedFiltered = remember(dateReleases, q) {
        dateReleases.filter { q.isBlank() || it.title.lowercase().contains(q) }
    }
    val formatter = DateTimeFormatter.ofPattern("EEE, dd MMM · hh:mm a").withZone(ZoneId.systemDefault())
    val selectedDateFmt = remember { DateTimeFormatter.ofPattern("EEE, dd MMM yyyy") }

    val premAnime = isPremiumUi() && !com.hikari.app.tv.TvMode.current()
    val palAnime = if (premAnime) rememberPremiumPalette() else null
    // Date groups: hoisted out of the LazyListScope below, which is not a
    // @Composable context (remember() cannot run inside it).
    // Date groups: a flat 80-item "Upcoming" list gave no sense of
    // when anything airs. Today / Tomorrow / weekday headers make the
    // schedule scannable and give every card a place.
    val dayFmt = remember {
        java.time.format.DateTimeFormatter.ofPattern("EEE, dd MMM")
            .withZone(java.time.ZoneId.systemDefault())
    }
    val today = remember(now) {
        java.time.Instant.ofEpochMilli(now)
            .atZone(java.time.ZoneId.systemDefault()).toLocalDate()
    }
    val markedDays = remember(releases) {
        val z = ZoneId.systemDefault()
        releases.mapTo(HashSet()) { Instant.ofEpochMilli(it.airAt).atZone(z).toLocalDate() }
    }
    val groupedUpcoming = remember(upcoming, today) {
        upcoming.groupBy { r ->
            java.time.Instant.ofEpochMilli(r.airAt)
                .atZone(java.time.ZoneId.systemDefault()).toLocalDate()
        }
    }
    val upCfg = HikariCustomStore.config.collectAsState().value
    val upTpl = if (upCfg.studioHubEnabled) upCfg.upcomingUiTemplate else UpcomingUiTemplate.CLASSIC
    var weekSel by rememberSaveable { mutableStateOf(0) }
    val animeListKey = if (upTpl == UpcomingUiTemplate.CLASSIC) "animeCal:$q" else "animeCal:$q:$upTpl"
    val openAnimeRelease: (AnimeReleaseCalendarRepository.Release) -> Unit = { release ->
        val prov = if (release.simklId > 0) "simkl" else "anilist"
        val rid = if (release.simklId > 0) release.simklId.toString() else (release.anilistId ?: "")
        if (rid.isNotBlank()) {
            nav.navigate(Routes.detail(prov, MediaType.SERIES, rid, release.title, release.poster, "anime"))
        }
    }
    val animeUiDays = groupedUpcoming.map { (day, list) ->
        val label = when (day) {
            today -> "Today"
            today.plusDays(1) -> "Tomorrow"
            else -> dayFmt.format(Instant.ofEpochMilli(list.first().airAt))
        }
        UpcomingUiDay(
            date = day,
            label = label,
            items = list.map { r ->
                val epText = r.episode?.let { "Episode $it" } ?: "Release"
                val epTitle = r.episodeTitle?.trim().orEmpty()
                    .takeIf { it.isNotBlank() && !it.equals(epText, ignoreCase = true) }
                    .orEmpty()
                UpcomingUiItem(
                    key = r.simklId.toString() + ":" + (r.anilistId ?: "") + ":" + r.airAt + ":" + r.episode,
                    title = r.title,
                    poster = r.poster,
                    badge = r.episode?.let { "EP $it" } ?: "Release",
                    meta = epTitle,
                    dateLine = formatter.format(Instant.ofEpochMilli(r.airAt)),
                    timeShort = upcomingTimeShort(r.airAt),
                    countdown = upcomingCountdownLabel(r.airAt),
                    upcoming = r.airAt >= now,
                    onClick = { openAnimeRelease(r) },
                )
            },
        )
    }
    val animeUiRecent = recent.map { r ->
        val epText = r.episode?.let { "Episode $it" } ?: "Release"
        val epTitle = r.episodeTitle?.trim().orEmpty()
            .takeIf { it.isNotBlank() && !it.equals(epText, ignoreCase = true) }
            .orEmpty()
        UpcomingUiItem(
            key = "r:" + r.simklId + ":" + r.airAt + ":" + r.episode,
            title = r.title,
            poster = r.poster,
            badge = r.episode?.let { "EP $it" } ?: "Release",
            meta = epTitle,
            dateLine = formatter.format(Instant.ofEpochMilli(r.airAt)),
            timeShort = upcomingTimeShort(r.airAt),
            countdown = upcomingCountdownLabel(r.airAt),
            upcoming = false,
            onClick = { openAnimeRelease(r) },
        )
    }

    LazyColumn(
        // Calendar position held per query + template (see ScrollKeeper).
        state = com.hikari.app.ui.components.keptListState(animeListKey),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = if (com.hikari.app.tv.TvMode.current()) 36.dp else 20.dp,
            top = 12.dp,
            end = if (com.hikari.app.tv.TvMode.current()) 36.dp else 20.dp,
            bottom = LocalTaskbarInset.current + 36.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "Anime Calendar",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = if (premAnime) FontWeight.Black else FontWeight.Bold,
                    )
                    Text("Upcoming episodes and recently aired", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (premAnime) {
                    PremiumIconPill(
                        icon = Icons.Filled.Refresh,
                        contentDescription = "Refresh",
                        onClick = { refresh++ },
                        size = 40.dp,
                    )
                } else {
                    IconButton(onClick = { refresh++ }) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Refresh")
                    }
                }
            }
        }
        item {
            if (premAnime) {
                GlassSearchField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = "Search anime",
                    height = 46.dp,
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Search anime") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        if ((selectedDate != null && dateLoading) || (selectedDate == null && loading)) {
            item { Text("Loading release schedule…", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        } else if (selectedDate != null) {
            item {
                CalendarHeaderWithPicker(
                    title = selectedDateFmt.format(selectedDate),
                    count = daySelectedFiltered.size,
                    selectedDate = selectedDate,
                    prem = premAnime,
                    onPickDate = { showDatePicker = true },
                    onClearDate = { selectedDateIso = null },
                )
            }
            if (daySelectedFiltered.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = if (premAnime && palAnime != null) palAnime.cardTop else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(Modifier.padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(32.dp), tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.height(8.dp))
                            Text("No anime scheduled for ${selectedDateFmt.format(selectedDate)}", fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(6.dp))
                            TextButton(onClick = { selectedDateIso = null }) {
                                Text("Back to all upcoming")
                            }
                        }
                    }
                }
            } else {
                items(
                    daySelectedFiltered,
                    key = { "picked:" + it.simklId + ":" + (it.anilistId ?: "") + ":" + it.airAt + ":" + it.episode },
                ) { release ->
                    ReleaseCard(release, formatter) {
                        val prov = if (release.simklId > 0) "simkl" else "anilist"
                        val rid = if (release.simklId > 0) release.simklId.toString() else (release.anilistId ?: "")
                        if (rid.isNotBlank()) {
                            nav.navigate(Routes.detail(prov, MediaType.SERIES, rid, release.title, release.poster, "anime"))
                        }
                    }
                }
            }
        } else if (releases.isEmpty()) {
            item {
                CalendarHeaderWithPicker(
                    title = "Upcoming",
                    count = null,
                    selectedDate = null,
                    prem = premAnime,
                    onPickDate = { showDatePicker = true },
                    onClearDate = null,
                )
            }
            item {
                if (premAnime) {
                    PremiumBentoCard(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(24.dp)) {
                            Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(34.dp), tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.height(10.dp))
                            Text("No release schedule available", fontWeight = FontWeight.Bold)
                            Text(
                                "Connect a Simkl app in Trackers to load the current public anime calendar, or tap the calendar icon to browse any date.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                } else {
                    Surface(shape = RoundedCornerShape(24.dp), tonalElevation = 2.dp) {
                        Column(Modifier.padding(24.dp)) {
                            Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(34.dp))
                            Spacer(Modifier.height(10.dp))
                            Text("No release schedule available", fontWeight = FontWeight.Bold)
                            Text(
                                "Connect a Simkl app in Trackers to load the current public anime calendar, or tap the calendar icon to browse any date.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        } else {
            item {
                CalendarHeaderWithPicker(
                    title = "Upcoming",
                    count = if (upTpl == UpcomingUiTemplate.CLASSIC) null else upcoming.size,
                    selectedDate = null,
                    prem = premAnime,
                    onPickDate = { showDatePicker = true },
                    onClearDate = null,
                )
            }
            if (upTpl == UpcomingUiTemplate.CLASSIC) {
                groupedUpcoming.forEach { (day, releasesOnDay) ->
                    item(key = "day:" + day) {
                        val label = when (day) {
                            today -> "Today"
                            today.plusDays(1) -> "Tomorrow"
                            else -> dayFmt.format(
                                java.time.Instant.ofEpochMilli(releasesOnDay.first().airAt)
                            )
                        }
                        if (premAnime) {
                            PremiumSectionHeader(
                                title = label,
                                count = releasesOnDay.size,
                                modifier = Modifier.padding(top = 8.dp),
                            )
                        } else {
                            Text(
                                label,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 10.dp),
                            )
                        }
                    }
                    items(
                        releasesOnDay,
                        key = { it.simklId.toString() + ":" + (it.anilistId ?: "") + ":" + it.airAt + ":" + it.episode },
                    ) { release ->
                        ReleaseCard(release, formatter) {
                            val prov = if (release.simklId > 0) "simkl" else "anilist"
                            val rid = if (release.simklId > 0) release.simklId.toString() else (release.anilistId ?: "")
                            if (rid.isNotBlank()) {
                                nav.navigate(Routes.detail(prov, MediaType.SERIES, rid, release.title, release.poster, "anime"))
                            }
                        }
                    }
                }
                item {
                    if (premAnime) PremiumSectionHeader("Recently aired")
                    else Text("Recently aired", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }
                items(recent, key = { "recent:" + it.simklId + ":" + it.airAt + ":" + it.episode }) { release ->
                    ReleaseCard(release, formatter) {
                        val prov = if (release.simklId > 0) "simkl" else "anilist"
                        val rid = if (release.simklId > 0) release.simklId.toString() else (release.anilistId ?: "")
                        if (rid.isNotBlank()) {
                            nav.navigate(Routes.detail(prov, MediaType.SERIES, rid, release.title, release.poster, "anime"))
                        }
                    }
                }
            } else {
                when (upTpl) {
                    UpcomingUiTemplate.SPOTLIGHT_DECK -> upcomingSpotlightBody(animeUiDays, animeUiRecent)
                    UpcomingUiTemplate.POSTER_WALL -> upcomingWallBody(animeUiDays, animeUiRecent)
                    UpcomingUiTemplate.TIMELINE_RAIL -> upcomingTimelineBody(animeUiDays, animeUiRecent)
                    UpcomingUiTemplate.WEEK_BOARD -> upcomingWeekBoardBody(animeUiDays, animeUiRecent, today, weekSel) { weekSel = it }
                    UpcomingUiTemplate.BROADCAST_BOARD -> upcomingBroadcastBody(animeUiDays, animeUiRecent)
                    UpcomingUiTemplate.MAGAZINE_EDIT -> upcomingMagazineBody(animeUiDays, animeUiRecent)
                    else -> Unit
                }
            }
        }
    }
    if (showDatePicker) {
        FullCalendarPickerDialog(
            initialDate = selectedDate ?: today,
            markedDays = markedDays,
            onSelectDate = { d ->
                selectedDateIso = d.toString()
                showDatePicker = false
            },
            onClear = {
                selectedDateIso = null
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false },
        )
    }
}

@Composable
private fun TmdbCalendarPage(nav: NavHostController, defaultKind: ReleaseCalendarRepository.Kind) {
    var kindKey by rememberSaveable(defaultKind.key) { mutableStateOf(defaultKind.key) }
    val kind = runCatching { ReleaseCalendarRepository.Kind.valueOf(kindKey.uppercase()) }
        .getOrDefault(defaultKind)
    var region by rememberSaveable { mutableStateOf("US") }
    var countryOpen by remember { mutableStateOf(false) }
    var groups by remember { mutableStateOf<List<ReleaseCalendarRepository.DayGroup>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var refresh by remember { mutableStateOf(0) }
    var query by remember { mutableStateOf("") }
    var selectedDateIso by rememberSaveable(defaultKind.key) { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    val selectedDate = remember(selectedDateIso) {
        selectedDateIso?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
    }

    LaunchedEffect(kindKey, region, refresh, selectedDate) {
        loading = true
        val d = selectedDate
        groups = if (d != null) ReleaseCalendarRepository.loadForDate(kind, region, d)
        else ReleaseCalendarRepository.load(kind, region)
        loading = false
    }

    val q = query.trim().lowercase()
    val shown = remember(groups, q) {
        if (q.isBlank()) groups
        else groups.mapNotNull { g ->
            val hits = g.entries.filter { it.title.lowercase().contains(q) }
            if (hits.isEmpty()) null else g.copy(entries = hits)
        }
    }
    val upCfg = HikariCustomStore.config.collectAsState().value
    val upTpl = if (upCfg.studioHubEnabled) upCfg.upcomingUiTemplate else UpcomingUiTemplate.CLASSIC
    var weekSel by rememberSaveable { mutableStateOf(0) }
    val tmdbToday = LocalDate.now(ZoneId.systemDefault())
    val tmdbListKey = if (upTpl == UpcomingUiTemplate.CLASSIC) "tmdbCal:$kindKey:$q" else "tmdbCal:$kindKey:$q:$upTpl"
    val openTmdbEntry: (ReleaseCalendarRepository.Entry) -> Unit = { entry ->
        nav.navigate(
            Routes.detail(
                "tmdb",
                if (entry.kind == ReleaseCalendarRepository.Kind.MOVIE) MediaType.MOVIE else MediaType.SERIES,
                entry.tmdbId.toString(),
                entry.title,
                entry.poster,
                "",
            )
        )
    }
    val tmdbNow = System.currentTimeMillis()
    val tmdbUiDays = shown.map { group ->
        val dayDate = runCatching {
            Instant.ofEpochMilli(group.sortKey).atZone(ZoneId.systemDefault()).toLocalDate()
        }.getOrNull()
        UpcomingUiDay(
            date = dayDate,
            label = group.label,
            items = group.entries.map { entry ->
                val badge = when (entry.kind) {
                    ReleaseCalendarRepository.Kind.MOVIE -> "Movie"
                    ReleaseCalendarRepository.Kind.TV -> "Series"
                    ReleaseCalendarRepository.Kind.EPISODE -> "Episode"
                }
                val meta = entry.genres.joinToString(" · ").ifBlank { entry.blurb.orEmpty() }.trim()
                UpcomingUiItem(
                    key = "tmdb:" + entry.kind.key + ":" + entry.tmdbId,
                    title = entry.title + (entry.year?.takeIf { it.isNotBlank() }?.let { " ($it)" } ?: ""),
                    poster = entry.poster,
                    badge = badge,
                    meta = meta,
                    dateLine = entry.dateLabel,
                    timeShort = upcomingShortDate(entry.dateMillis),
                    countdown = if (entry.dateMillis > 0L) upcomingCountdownLabel(entry.dateMillis) else "",
                    upcoming = entry.dateMillis >= tmdbNow,
                    onClick = { openTmdbEntry(entry) },
                )
            },
        )
    }

    LazyColumn(
        // Calendar position held per tab+query+template (see ScrollKeeper).
        state = com.hikari.app.ui.components.keptListState(tmdbListKey),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = if (com.hikari.app.tv.TvMode.current()) 36.dp else 20.dp,
            top = 12.dp,
            end = if (com.hikari.app.tv.TvMode.current()) 36.dp else 20.dp,
            bottom = LocalTaskbarInset.current + 36.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                Modifier.fillMaxWidth().padding(bottom = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilterChip(
                    selected = kind == ReleaseCalendarRepository.Kind.MOVIE,
                    onClick = { kindKey = ReleaseCalendarRepository.Kind.MOVIE.key },
                    label = { Text("Movie") },
                )
                FilterChip(
                    selected = kind == ReleaseCalendarRepository.Kind.TV,
                    onClick = { kindKey = ReleaseCalendarRepository.Kind.TV.key },
                    label = { Text("TV") },
                )
                FilterChip(
                    selected = kind == ReleaseCalendarRepository.Kind.EPISODE,
                    onClick = { kindKey = ReleaseCalendarRepository.Kind.EPISODE.key },
                    label = { Text("TV Episode") },
                )
                Box {
                    TextButton(onClick = { countryOpen = true }) {
                        Text(ReleaseCalendarRepository.countryName(region), fontWeight = FontWeight.Bold)
                    }
                    DropdownMenu(expanded = countryOpen, onDismissRequest = { countryOpen = false }) {
                        ReleaseCalendarRepository.COUNTRIES.forEach { (code, name) ->
                            DropdownMenuItem(
                                text = { Text(if (code == region) "$name ✓" else name) },
                                onClick = { region = code; countryOpen = false },
                            )
                        }
                    }
                }
                Spacer(Modifier.weight(1f))
                if (com.hikari.app.ui.theme.isExpressiveUi() && !com.hikari.app.tv.TvMode.current()) {
                    Box(
                        Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(if (selectedDate != null) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow)
                            .clickable { showDatePicker = true },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Filled.CalendarMonth,
                            contentDescription = "Pick date",
                            tint = if (selectedDate != null) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    if (selectedDate != null) {
                        Box(
                            Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                .clickable { selectedDateIso = null },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear date", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(19.dp))
                        }
                    }
                    Box(
                        Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                            .clickable { refresh++ },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Refresh", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(19.dp))
                    }
                } else if (isPremiumUi() && !com.hikari.app.tv.TvMode.current()) {
                    PremiumIconPill(
                        icon = Icons.Filled.CalendarMonth,
                        contentDescription = "Pick date",
                        highlighted = selectedDate != null,
                        onClick = { showDatePicker = true },
                        size = 38.dp,
                    )
                    if (selectedDate != null) {
                        PremiumIconPill(
                            icon = Icons.Filled.Close,
                            contentDescription = "Clear date",
                            onClick = { selectedDateIso = null },
                            size = 38.dp,
                        )
                    }
                    PremiumIconPill(
                        icon = Icons.Filled.Refresh,
                        contentDescription = "Refresh",
                        onClick = { refresh++ },
                        size = 38.dp,
                    )
                } else {
                    IconButton(onClick = { showDatePicker = true }) {
                        Icon(
                            Icons.Filled.CalendarMonth,
                            contentDescription = "Pick date",
                            tint = if (selectedDate != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    if (selectedDate != null) {
                        IconButton(onClick = { selectedDateIso = null }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear date")
                        }
                    }
                    IconButton(onClick = { refresh++ }) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Refresh")
                    }
                }
            }
        }
        item {
            if ((isPremiumUi() || com.hikari.app.ui.theme.isExpressiveUi()) && !com.hikari.app.tv.TvMode.current()) {
                GlassSearchField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = if (kind == ReleaseCalendarRepository.Kind.MOVIE) "Search movies" else "Search series",
                    height = 46.dp,
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text(if (kind == ReleaseCalendarRepository.Kind.MOVIE) "Search movies" else "Search series") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        if (loading) {
            item { Text("Loading release schedule…", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        } else if (shown.isEmpty()) {
            item {
                if ((isPremiumUi() || com.hikari.app.ui.theme.isExpressiveUi()) && !com.hikari.app.tv.TvMode.current()) {
                    PremiumBentoCard(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(24.dp)) {
                            Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(34.dp), tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.height(10.dp))
                            Text("Nothing scheduled", fontWeight = FontWeight.Bold)
                            Text(
                                "No upcoming releases found for " + ReleaseCalendarRepository.countryName(region) + ".",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                } else {
                    Surface(shape = RoundedCornerShape(24.dp), tonalElevation = 2.dp) {
                        Column(Modifier.padding(24.dp)) {
                            Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(34.dp))
                            Spacer(Modifier.height(10.dp))
                            Text("Nothing scheduled", fontWeight = FontWeight.Bold)
                            Text(
                                "No upcoming releases found for " + ReleaseCalendarRepository.countryName(region) + ".",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        } else if (upTpl == UpcomingUiTemplate.CLASSIC) {
            shown.forEach { group ->
                item(key = "day:" + kindKey + ":" + group.sortKey) {
                    if ((isPremiumUi() || com.hikari.app.ui.theme.isExpressiveUi()) && !com.hikari.app.tv.TvMode.current()) {
                        PremiumSectionHeader(group.label)
                    } else {
                        Text(group.label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                }
                items(group.entries, key = { "e:" + kindKey + ":" + it.tmdbId }) { entry ->
                    TmdbReleaseRow(entry) {
                        nav.navigate(
                            Routes.detail(
                                "tmdb",
                                if (entry.kind == ReleaseCalendarRepository.Kind.MOVIE) MediaType.MOVIE else MediaType.SERIES,
                                entry.tmdbId.toString(),
                                entry.title,
                                entry.poster,
                                "",
                            )
                        )
                    }
                }
            }
        } else {
            when (upTpl) {
                UpcomingUiTemplate.SPOTLIGHT_DECK -> upcomingSpotlightBody(tmdbUiDays, emptyList())
                UpcomingUiTemplate.POSTER_WALL -> upcomingWallBody(tmdbUiDays, emptyList())
                UpcomingUiTemplate.TIMELINE_RAIL -> upcomingTimelineBody(tmdbUiDays, emptyList())
                UpcomingUiTemplate.WEEK_BOARD -> upcomingWeekBoardBody(tmdbUiDays, emptyList(), tmdbToday, weekSel) { weekSel = it }
                UpcomingUiTemplate.BROADCAST_BOARD -> upcomingBroadcastBody(tmdbUiDays, emptyList())
                UpcomingUiTemplate.MAGAZINE_EDIT -> upcomingMagazineBody(tmdbUiDays, emptyList())
                else -> Unit
            }
        }
    }
    if (showDatePicker) {
        FullCalendarPickerDialog(
            initialDate = selectedDate ?: LocalDate.now(ZoneId.systemDefault()),
            markedDays = emptySet(),
            onSelectDate = { d ->
                selectedDateIso = d.toString()
                showDatePicker = false
            },
            onClear = {
                selectedDateIso = null
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false },
        )
    }
}

@Composable
private fun CalendarHeaderWithPicker(
    title: String,
    count: Int?,
    selectedDate: LocalDate?,
    prem: Boolean,
    onPickDate: () -> Unit,
    onClearDate: (() -> Unit)?,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.weight(1f)) {
            if (prem) {
                PremiumSectionHeader(title = title, count = count)
            } else {
                Text(
                    if (count != null) "$title  $count" else title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (selectedDate != null && onClearDate != null) {
                if (prem) {
                    PremiumIconPill(
                        icon = Icons.Filled.Close,
                        contentDescription = "Back to upcoming",
                        onClick = onClearDate,
                        size = 38.dp,
                    )
                } else {
                    IconButton(onClick = onClearDate) {
                        Icon(Icons.Filled.Close, contentDescription = "Back to upcoming")
                    }
                }
            }
            if (prem) {
                PremiumIconPill(
                    icon = Icons.Filled.CalendarMonth,
                    contentDescription = "Select date",
                    highlighted = selectedDate != null,
                    onClick = onPickDate,
                    size = 40.dp,
                )
            } else {
                IconButton(onClick = onPickDate) {
                    Icon(
                        Icons.Filled.CalendarMonth,
                        contentDescription = "Select date",
                        tint = if (selectedDate != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

@Composable
private fun FullCalendarPickerDialog(
    initialDate: LocalDate,
    markedDays: Set<LocalDate>,
    onSelectDate: (LocalDate) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit,
) {
    val today = remember { LocalDate.now(ZoneId.systemDefault()) }
    var visibleMonth by remember { mutableStateOf(YearMonth.from(initialDate)) }
    // Mode: 0 = Day grid, 1 = Month grid, 2 = Year grid
    var pickerMode by remember { mutableStateOf(0) }
    val minYear = 1980
    val maxYear = today.year + 5
    val years = remember { (minYear..maxYear).toList() }
    val yearGridState = rememberLazyGridState(
        initialFirstVisibleItemIndex = (visibleMonth.year - minYear - 4).coerceAtLeast(0),
    )
    val pal = if (isPremiumUi()) rememberPremiumPalette() else null

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = if (com.hikari.app.ui.theme.isExpressiveUi()) RoundedCornerShape(28.dp) else androidx.compose.material3.AlertDialogDefaults.shape,
        containerColor = if (com.hikari.app.ui.theme.isExpressiveUi()) MaterialTheme.colorScheme.surfaceContainerLow else androidx.compose.material3.AlertDialogDefaults.containerColor,
        title = {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (pickerMode == 1) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { pickerMode = if (pickerMode == 1) 0 else 1 },
                    ) {
                        Text(
                            visibleMonth.month.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
                            fontWeight = FontWeight.Bold,
                            color = if (pickerMode == 1) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (pickerMode == 2) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { pickerMode = if (pickerMode == 2) 0 else 2 },
                    ) {
                        Text(
                            visibleMonth.year.toString(),
                            fontWeight = FontWeight.Bold,
                            color = if (pickerMode == 2) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }
                if (pickerMode == 0) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { visibleMonth = visibleMonth.minusMonths(1) },
                            modifier = Modifier.size(34.dp),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous month")
                        }
                        IconButton(
                            onClick = { visibleMonth = visibleMonth.plusMonths(1) },
                            modifier = Modifier.size(34.dp),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next month")
                        }
                    }
                }
            }
        },
        text = {
            Column(Modifier.fillMaxWidth()) {
                when (pickerMode) {
                    1 -> {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(3),
                            modifier = Modifier.fillMaxWidth().height(230.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(java.time.Month.values().toList()) { m ->
                                val isCur = m == visibleMonth.month
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isCur) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            visibleMonth = visibleMonth.withMonth(m.value)
                                            pickerMode = 0
                                        },
                                ) {
                                    Box(Modifier.padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                                        Text(
                                            m.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
                                            fontWeight = FontWeight.Bold,
                                            color = if (isCur) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    2 -> {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(3),
                            state = yearGridState,
                            modifier = Modifier.fillMaxWidth().height(250.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(years) { y ->
                                val isCur = y == visibleMonth.year
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isCur) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            visibleMonth = visibleMonth.withYear(y)
                                            pickerMode = 0
                                        },
                                ) {
                                    Box(Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                                        Text(
                                            y.toString(),
                                            fontWeight = FontWeight.Bold,
                                            color = if (isCur) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    else -> {
                        val firstDay = visibleMonth.atDay(1)
                        // Sunday=0 .. Saturday=6 header alignment
                        val leadingEmpty = firstDay.dayOfWeek.value % 7
                        val daysInMonth = visibleMonth.lengthOfMonth()
                        val weekNames = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            weekNames.forEach { w ->
                                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                    Text(
                                        w,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        val totalCells = leadingEmpty + daysInMonth
                        val rows = (totalCells + 6) / 7
                        for (r in 0 until rows) {
                            Row(
                                Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                for (c in 0 until 7) {
                                    val cellIdx = r * 7 + c
                                    val dayNum = cellIdx - leadingEmpty + 1
                                    if (dayNum < 1 || dayNum > daysInMonth) {
                                        Spacer(Modifier.weight(1f).height(38.dp))
                                    } else {
                                        val date = visibleMonth.atDay(dayNum)
                                        val isSel = date == initialDate
                                        val isToday = date == today
                                        val hasItems = date in markedDays
                                        val accentColor = pal?.accentStart ?: MaterialTheme.colorScheme.primary
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(38.dp)
                                                .clip(CircleShape)
                                                .then(
                                                    when {
                                                        isSel -> Modifier.background(accentColor)
                                                        isToday -> Modifier.border(1.dp, accentColor, CircleShape)
                                                        else -> Modifier
                                                    },
                                                )
                                                .clickable { onSelectDate(date) },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Text(
                                                    dayNum.toString(),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = if (isSel || isToday) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (isSel) MaterialTheme.colorScheme.onPrimary
                                                    else MaterialTheme.colorScheme.onSurface,
                                                )
                                                if (hasItems) {
                                                    Box(
                                                        Modifier
                                                            .size(4.dp)
                                                            .clip(CircleShape)
                                                            .background(
                                                                if (isSel) MaterialTheme.colorScheme.onPrimary
                                                                else accentColor,
                                                            ),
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
                Spacer(Modifier.height(10.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    TextButton(onClick = { onSelectDate(today.minusDays(1)) }) { Text("Yesterday") }
                    TextButton(onClick = { onSelectDate(today) }) { Text("Today") }
                    TextButton(onClick = onClear) { Text("All Upcoming") }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}

@Composable
private fun TmdbReleaseRow(entry: ReleaseCalendarRepository.Entry, onOpen: () -> Unit) {
    val isExprCalRow = com.hikari.app.ui.theme.isExpressiveUi() && !com.hikari.app.tv.TvMode.current()
    val prem = (isPremiumUi() || isExprCalRow) && !com.hikari.app.tv.TvMode.current()
    val pal = if (prem && !isExprCalRow) rememberPremiumPalette() else null
    val shape = RoundedCornerShape(if (isExprCalRow) 20.dp else 18.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (com.hikari.app.tv.TvMode.current()) Modifier else Modifier.scrollReveal(RevealAxis.Vertical))
            .then(if (prem && !isExprCalRow) Modifier.premiumPressScale() else Modifier)
            .clip(shape)
            .then(
                when {
                    isExprCalRow -> Modifier.background(MaterialTheme.colorScheme.surfaceContainerLow)
                    prem && pal != null -> Modifier
                        .background(pal.cardBrush)
                        .border(1.dp, pal.rimBrush, shape)
                    else -> Modifier.background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                }
            )
            .clickable(onClick = onOpen)
            .tvPress(previewPass = true, onClick = onOpen)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AsyncImage(
            model = entry.poster,
            contentDescription = entry.title,
            modifier = Modifier.size(width = 54.dp, height = 80.dp).clip(RoundedCornerShape(10.dp)),
            contentScale = ContentScale.Crop,
        )
        Column(Modifier.padding(start = 12.dp).weight(1f)) {
            Text(
                entry.title + (entry.year?.let { " ($it)" } ?: ""),
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (entry.genres.isNotEmpty()) {
                Text(
                    entry.genres.joinToString(" · "),
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            entry.blurb?.takeIf { it.isNotBlank() }?.let {
                Text(it, maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        IconButton(onClick = onOpen) {
            Icon(Icons.Filled.Add, contentDescription = "Open", tint = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun ReleaseCard(
    release: AnimeReleaseCalendarRepository.Release,
    formatter: DateTimeFormatter,
    onClick: () -> Unit,
) {
    val delta = release.airAt - System.currentTimeMillis()
    val countdown = if (delta >= 0) {
        val mins = max(0L, delta / 60_000L)
        val days = mins / 1440
        val hours = (mins % 1440) / 60
        val minutes = mins % 60
        if (days > 0) days.toString() + "d " + hours + "h " + minutes + "m"
        else hours.toString() + "h " + minutes + "m"
    } else {
        val mins = max(0L, -delta / 60_000L)
        val days = mins / 1440
        if (days > 0) days.toString() + "d ago" else (mins / 60).toString() + "h ago"
    }

    val isTvRel = com.hikari.app.tv.TvMode.current()
    if (isTvRel) {
        // NEW STRUCTURAL LAYOUT: 3-column TV Broadcast Schedule Card
        // [Countdown Column] | [Poster Frame] | [Title + EP Pill + Episode Title]
        val epLabel = release.episode?.let { "EP $it" } ?: "RELEASE"
        val upcoming = delta >= 0
        val cardShape = RoundedCornerShape(18.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(cardShape)
                .background(com.hikari.app.tv.TvObsidian.SurfaceCard)
                .border(1.dp, com.hikari.app.tv.TvObsidian.GlassEdgeStrong, cardShape)
                .tvObsidianFocus(corner = 18.dp, scaleOnFocus = 1.025f)
                .clickable(onClick = onClick)
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(
                modifier = Modifier
                    .width(126.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (upcoming) com.hikari.app.tv.TvObsidian.AccentSoft else com.hikari.app.tv.TvObsidian.SurfaceElevated)
                    .border(
                        1.dp,
                        if (upcoming) com.hikari.app.tv.TvObsidian.Accent.copy(alpha = 0.45f)
                        else com.hikari.app.tv.TvObsidian.GlassEdge,
                        RoundedCornerShape(14.dp),
                    )
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = if (upcoming) "AIRING IN" else "AIRED",
                    color = if (upcoming) com.hikari.app.tv.TvObsidian.AccentGlow else com.hikari.app.tv.TvObsidian.TextMuted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = countdown,
                    color = com.hikari.app.tv.TvObsidian.TextPrimary,
                    fontWeight = FontWeight.ExtraBold,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                )
            }
            AsyncImage(
                model = release.poster,
                contentDescription = release.title,
                modifier = Modifier
                    .size(width = 68.dp, height = 98.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .border(1.dp, com.hikari.app.tv.TvObsidian.GlassEdgeStrong, RoundedCornerShape(14.dp)),
                contentScale = ContentScale.Crop,
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    com.hikari.app.tv.TvObsidianTag(
                        text = epLabel,
                        color = if (upcoming) com.hikari.app.tv.TvObsidian.Accent else com.hikari.app.tv.TvObsidian.Success,
                    )
                    Text(
                        text = formatter.format(java.time.Instant.ofEpochMilli(release.airAt).atZone(java.time.ZoneId.systemDefault())),
                        color = com.hikari.app.tv.TvObsidian.TextMuted,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                    )
                }
                Text(
                    text = release.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = com.hikari.app.tv.TvObsidian.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                release.episodeTitle?.trim()?.takeIf { it.isNotBlank() }?.let { epT ->
                    Text(
                        text = epT,
                        style = MaterialTheme.typography.bodySmall,
                        color = com.hikari.app.tv.TvObsidian.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        return
    }
    val isExprRel = !isTvRel && com.hikari.app.ui.theme.isExpressiveUi()
    val prem = (isPremiumUi() || isExprRel) && !isTvRel
    val pal = if (prem && !isExprRel) rememberPremiumPalette() else null
    val cardShape = RoundedCornerShape(if (isTvRel) 18.dp else 22.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                when {
                    isTvRel -> Modifier.tvObsidianFocus(corner = 18.dp, scaleOnFocus = 1.025f)
                    prem && !isExprRel -> Modifier.premiumPressScale()
                    else -> Modifier
                }
            )
            .clip(cardShape)
            .then(
                when {
                    isTvRel -> Modifier
                        .background(com.hikari.app.tv.TvObsidian.SurfaceGlass)
                        .border(1.dp, com.hikari.app.tv.TvObsidian.GlassEdgeStrong, cardShape)
                    prem && pal != null -> Modifier
                        .background(pal.cardBrush)
                        .border(1.dp, pal.rimBrush, cardShape)
                    else -> Modifier.background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                }
            )
            .clickable(onClick = onClick)
            .padding(if (isTvRel) 14.dp else 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AsyncImage(
            model = release.poster,
            contentDescription = release.title,
            modifier = Modifier.size(width = 72.dp, height = 104.dp).clip(RoundedCornerShape(14.dp)),
            contentScale = ContentScale.Crop,
        )
        Column(Modifier.padding(start = 14.dp).weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(release.title, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            val epLabel = release.episode?.let { "Episode $it" } ?: "Release"
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    epLabel,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                val countdownLabel = if (delta >= 0) "In $countdown" else countdown
                if (prem && pal != null) {
                    Spacer(Modifier.width(8.dp))
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (delta >= 0) pal.pillBg else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                            .border(
                                1.dp,
                                if (delta >= 0) pal.accentRim else pal.pillBorder,
                                RoundedCornerShape(50),
                            )
                            .padding(horizontal = 9.dp, vertical = 3.dp)
                    ) {
                        Text(
                            countdownLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (delta >= 0) pal.accentStart else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                    }
                }
            }
            // Avoid repeating "Episode N" when episodeTitle mirrors the episode label.
            release.episodeTitle
                ?.trim()
                ?.takeIf { it.isNotBlank() && !it.equals(epLabel, ignoreCase = true) }
                ?.let {
                    Text(it, maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            Text(
                formatter.format(Instant.ofEpochMilli(release.airAt)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (!prem || pal == null) {
                Text(
                    if (delta >= 0) "In $countdown" else countdown,
                    color = if (delta >= 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}


// ─────────────────────────────────────────────────────────────────────────────
// Upcoming tab templates (Studio Hub → Upcoming UI)
// Each template is a structurally different schedule layout fed by a shared
// lightweight UI model so Anime, Movies and Series all honour the selection.
// ─────────────────────────────────────────────────────────────────────────────

private val upcomingClockFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("h:mm a")
private val upcomingShortDateFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("dd MMM")

private fun upcomingTimeShort(airAt: Long): String =
    runCatching {
        upcomingClockFmt.format(Instant.ofEpochMilli(airAt).atZone(ZoneId.systemDefault()))
    }.getOrDefault("")

private fun upcomingShortDate(airAt: Long): String =
    if (airAt <= 0L) "" else runCatching {
        upcomingShortDateFmt.format(Instant.ofEpochMilli(airAt).atZone(ZoneId.systemDefault()))
    }.getOrDefault("")

private fun upcomingCountdownLabel(airAt: Long): String {
    val delta = airAt - System.currentTimeMillis()
    val mins = max(0L, kotlin.math.abs(delta) / 60_000L)
    val days = mins / 1440
    val hours = (mins % 1440) / 60
    val minutes = mins % 60
    return if (delta >= 0) {
        when {
            days > 0 -> "In ${days}d ${hours}h"
            hours > 0 -> "In ${hours}h ${minutes}m"
            else -> "In ${minutes}m"
        }
    } else {
        when {
            days > 0 -> "${days}d ago"
            hours > 0 -> "${hours}h ago"
            else -> "${minutes}m ago"
        }
    }
}

private data class UpcomingUiItem(
    val key: String,
    val title: String,
    val poster: String?,
    val badge: String,
    val meta: String,
    val dateLine: String,
    val timeShort: String,
    val countdown: String,
    val upcoming: Boolean,
    val onClick: () -> Unit,
)

private data class UpcomingUiDay(
    val date: LocalDate?,
    val label: String,
    val items: List<UpcomingUiItem>,
)

@Composable
private fun UpcomingSectionLabel(title: String, trailing: String? = null) {
    Row(
        Modifier.fillMaxWidth().padding(top = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(Modifier.width(4.dp).height(18.dp).clip(RoundedCornerShape(2.dp)).background(MaterialTheme.colorScheme.primary))
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Black,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (!trailing.isNullOrBlank()) {
            Text(
                trailing,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun UpcomingDayHeading(label: String, count: Int) {
    Row(
        Modifier.fillMaxWidth().padding(top = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(Modifier.width(3.dp).height(14.dp).clip(RoundedCornerShape(2.dp)).background(MaterialTheme.colorScheme.primary))
        Text(
            label.uppercase(Locale.getDefault()),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Black,
            letterSpacing = 1.2.sp,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text("$count", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun UpcomingTag(text: String, modifier: Modifier = Modifier) {
    Box(modifier.clip(RoundedCornerShape(50)).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)).padding(horizontal = 8.dp, vertical = 3.dp)) {
        Text(text, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary, maxLines = 1)
    }
}

@Composable
private fun UpcomingEmptyNotice(message: String) {
    Box(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.55f)).padding(horizontal = 16.dp, vertical = 22.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
    }
}

@Composable
private fun UpcomingSpotlightHero(item: UpcomingUiItem) {
    val shape = RoundedCornerShape(24.dp)
    Box(
        Modifier.fillMaxWidth().height(228.dp).clip(shape).background(MaterialTheme.colorScheme.surfaceContainerHigh).clickable(onClick = item.onClick),
    ) {
        AsyncImage(model = item.poster, contentDescription = item.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.12f), Color.Black.copy(alpha = 0.38f), Color.Black.copy(alpha = 0.93f)))))
        Column(
            Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.clip(RoundedCornerShape(50)).background(MaterialTheme.colorScheme.primary).padding(horizontal = 9.dp, vertical = 3.dp)) {
                    Text(if (item.upcoming) "NEXT PREMIERE" else "FEATURED", fontSize = 9.sp, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onPrimary, letterSpacing = 0.6.sp)
                }
                if (item.upcoming && item.countdown.isNotBlank()) {
                    Box(Modifier.clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.16f)).border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(50)).padding(horizontal = 9.dp, vertical = 3.dp)) {
                        Text(item.countdown, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1)
                    }
                }
            }
            Text(item.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                listOf(item.badge, item.dateLine, item.timeShort).filter { it.isNotBlank() }.joinToString(" · "),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFFFDE68A),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (item.meta.isNotBlank()) {
                Text(item.meta, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.8f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun UpcomingRailCard(item: UpcomingUiItem) {
    Column(Modifier.width(116.dp).clickable(onClick = item.onClick), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(Modifier.width(116.dp).height(166.dp).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh)) {
            AsyncImage(model = item.poster, contentDescription = item.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f)))))
            if (item.timeShort.isNotBlank()) {
                Box(Modifier.align(Alignment.BottomStart).padding(7.dp).clip(RoundedCornerShape(50)).background(MaterialTheme.colorScheme.primary).padding(horizontal = 7.dp, vertical = 2.dp)) {
                    Text(item.timeShort, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onPrimary, maxLines = 1)
                }
            }
        }
        Text(item.title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
        if (item.countdown.isNotBlank()) {
            Text(item.countdown, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, maxLines = 1)
        }
    }
}

@Composable
private fun UpcomingCompactRow(item: UpcomingUiItem) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape).background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f))
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.14f), shape)
            .clickable(onClick = item.onClick)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.width(44.dp).height(62.dp).clip(RoundedCornerShape(9.dp)).background(MaterialTheme.colorScheme.surfaceVariant)) {
            AsyncImage(model = item.poster, contentDescription = item.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(item.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(item.badge, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary, maxLines = 1)
                if (item.timeShort.isNotBlank()) {
                    Text(item.timeShort, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                }
            }
            if (item.meta.isNotBlank()) {
                Text(item.meta, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (item.upcoming && item.countdown.isNotBlank()) {
                UpcomingTag(item.countdown)
            } else if (item.countdown.isNotBlank()) {
                Text(item.countdown, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
        }
    }
}

@Composable
private fun UpcomingPosterTile(item: UpcomingUiItem, modifier: Modifier = Modifier) {
    Box(
        modifier.aspectRatio(0.67f).clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh).clickable(onClick = item.onClick),
    ) {
        AsyncImage(model = item.poster, contentDescription = item.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.2f), Color.Black.copy(alpha = 0.92f)))))
        if (item.badge.isNotBlank()) {
            Box(Modifier.align(Alignment.TopStart).padding(5.dp).clip(RoundedCornerShape(50)).background(Color.Black.copy(alpha = 0.62f)).padding(horizontal = 6.dp, vertical = 2.dp)) {
                Text(item.badge, fontSize = 8.5.sp, lineHeight = 10.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(item.title, fontSize = 10.5.sp, lineHeight = 12.5.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (item.timeShort.isNotBlank()) {
                Text(item.timeShort, fontSize = 9.sp, lineHeight = 11.sp, fontWeight = FontWeight.SemiBold, color = Color.White.copy(alpha = 0.82f), maxLines = 1)
            }
        }
    }
}

@Composable
private fun UpcomingTimelineRow(item: UpcomingUiItem) {
    Row(Modifier.fillMaxWidth()) {
        Column(Modifier.width(54.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                item.timeShort.ifBlank { item.dateLine },
                fontSize = 9.5.sp,
                lineHeight = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(5.dp))
            Box(Modifier.size(10.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary))
            Box(Modifier.width(2.dp).height(62.dp).background(MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)))
        }
        Spacer(Modifier.width(8.dp))
        Row(
            Modifier.weight(1f).padding(bottom = 10.dp).clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f))
                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.14f), RoundedCornerShape(16.dp))
                .clickable(onClick = item.onClick)
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(Modifier.width(46.dp).height(64.dp).clip(RoundedCornerShape(9.dp)).background(MaterialTheme.colorScheme.surfaceVariant)) {
                AsyncImage(model = item.poster, contentDescription = item.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(item.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(item.badge, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary, maxLines = 1)
                if (item.meta.isNotBlank()) {
                    Text(item.meta, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            if (item.countdown.isNotBlank()) {
                Text(
                    item.countdown,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (item.upcoming) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    textAlign = TextAlign.End,
                )
            }
        }
    }
}

@Composable
private fun UpcomingWeekStrip(
    weekDates: List<LocalDate>,
    selected: Int,
    days: List<UpcomingUiDay>,
    onSelect: (Int) -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        weekDates.forEachIndexed { idx, date ->
            val sel = idx == selected
            val hasItems = days.any { it.date == date && it.items.isNotEmpty() }
            Column(
                Modifier.weight(1f).clip(RoundedCornerShape(14.dp))
                    .background(if (sel) accent else MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.75f))
                    .border(1.dp, if (sel) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.16f), RoundedCornerShape(14.dp))
                    .clickable { onSelect(idx) }
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()).take(2).uppercase(Locale.getDefault()),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (sel) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
                Text(
                    date.dayOfMonth.toString(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Black,
                    color = if (sel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
                Box(
                    Modifier.size(4.dp).clip(CircleShape)
                        .background(if (hasItems) (if (sel) MaterialTheme.colorScheme.onPrimary else accent) else Color.Transparent),
                )
            }
        }
    }
}

@Composable
private fun UpcomingBoardCard(item: UpcomingUiItem, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier.clip(shape).background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.78f))
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.14f), shape)
            .clickable(onClick = item.onClick)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(0.78f).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceVariant)) {
            AsyncImage(model = item.poster, contentDescription = item.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            if (item.badge.isNotBlank()) {
                Box(Modifier.align(Alignment.TopStart).padding(6.dp).clip(RoundedCornerShape(50)).background(Color.Black.copy(alpha = 0.65f)).padding(horizontal = 6.dp, vertical = 2.dp)) {
                    Text(item.badge, fontSize = 8.5.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, maxLines = 1)
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(34.dp)) {
            Text(item.title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, lineHeight = 15.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text(item.timeShort.ifBlank { item.badge }, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, maxLines = 1)
            if (item.countdown.isNotBlank()) {
                Text(item.countdown, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
        }
    }
}

@Composable
private fun UpcomingBroadcastRow(item: UpcomingUiItem) {
    val parts = item.timeShort.trim().split(" ")
    val clock = parts.firstOrNull().orEmpty()
    val meridiem = if (parts.size > 1) parts.last() else ""
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.62f))
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.13f), RoundedCornerShape(10.dp))
            .clickable(onClick = item.onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.width(50.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(clock, fontSize = 13.sp, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (meridiem.isNotBlank()) {
                Text(meridiem.uppercase(Locale.getDefault()), fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant, letterSpacing = 0.6.sp, maxLines = 1)
            }
        }
        Box(Modifier.width(1.dp).height(40.dp).background(MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)))
        Spacer(Modifier.width(10.dp))
        Box(Modifier.width(34.dp).height(48.dp).clip(RoundedCornerShape(6.dp)).background(MaterialTheme.colorScheme.surfaceVariant)) {
            AsyncImage(model = item.poster, contentDescription = item.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        }
        Column(Modifier.padding(start = 10.dp).weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(item.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(item.badge, fontSize = 9.sp, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary, maxLines = 1)
                if (item.meta.isNotBlank()) {
                    Text(item.meta, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                }
            }
        }
        if (item.countdown.isNotBlank()) {
            Spacer(Modifier.width(6.dp))
            Text(item.countdown, fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, textAlign = TextAlign.End)
        }
    }
}

@Composable
private fun UpcomingBroadcastBanner(label: String, count: Int) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)).padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            label.uppercase(Locale.getDefault()),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Black,
            letterSpacing = 1.sp,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text("$count LISTINGS", fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurfaceVariant, letterSpacing = 0.5.sp)
    }
}

@Composable
private fun UpcomingMagazineFeature(item: UpcomingUiItem) {
    Column(Modifier.fillMaxWidth().clickable(onClick = item.onClick), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(18.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh)) {
            AsyncImage(model = item.poster, contentDescription = item.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f)))))
            Column(Modifier.align(Alignment.BottomStart).padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("COVER STORY", fontSize = 9.sp, fontWeight = FontWeight.Black, color = Color.White.copy(alpha = 0.88f), letterSpacing = 1.4.sp)
                Text(item.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(item.badge, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
            Text(
                listOf(item.dateLine, item.timeShort).filter { it.isNotBlank() }.joinToString(" · "),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (item.countdown.isNotBlank()) {
                Text(item.countdown, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary, maxLines = 1)
            }
        }
        if (item.meta.isNotBlank()) {
            Text(item.meta, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun UpcomingMagazineRow(index: Int, item: UpcomingUiItem) {
    Column(Modifier.fillMaxWidth().clickable(onClick = item.onClick)) {
        Row(
            Modifier.fillMaxWidth().padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                index.toString().padStart(2, '0'),
                fontSize = 24.sp,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.9f),
                maxLines = 1,
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(item.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(item.badge, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary, maxLines = 1)
                    if (item.timeShort.isNotBlank()) {
                        Text(item.timeShort, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    }
                    if (item.countdown.isNotBlank()) {
                        Text(item.countdown, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    }
                }
                if (item.meta.isNotBlank()) {
                    Text(item.meta, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Box(Modifier.width(40.dp).height(56.dp).clip(RoundedCornerShape(6.dp)).background(MaterialTheme.colorScheme.surfaceVariant)) {
                AsyncImage(model = item.poster, contentDescription = item.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
    }
}

private fun LazyListScope.upcomingSpotlightBody(days: List<UpcomingUiDay>, recent: List<UpcomingUiItem>) {
    val all = days.flatMap { it.items }
    val hero = all.firstOrNull { it.upcoming } ?: all.firstOrNull()
    if (hero != null) {
        item(key = "sp:hero") { UpcomingSpotlightHero(hero) }
        val rail = all.filter { it.key != hero.key && it.upcoming }.take(14)
        if (rail.isNotEmpty()) {
            item(key = "sp:rail-title") { UpcomingSectionLabel("Next up", "${all.count { it.upcoming }} upcoming") }
            item(key = "sp:rail") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(rail, key = { "sp:rail:${it.key}" }) { r -> UpcomingRailCard(r) }
                }
            }
        }
        val restDays = days.mapNotNull { d ->
            val rest = d.items.filter { it.key != hero.key }
            if (rest.isEmpty()) null else d.copy(items = rest)
        }
        if (restDays.isNotEmpty()) {
            item(key = "sp:all-title") { UpcomingSectionLabel("Full schedule", null) }
            restDays.forEach { d ->
                item(key = "sp:day:${d.label}:${d.date}") { UpcomingDayHeading(d.label, d.items.size) }
                items(d.items, key = { "sp:item:${it.key}" }) { r -> UpcomingCompactRow(r) }
            }
        }
    } else {
        item(key = "sp:empty") { UpcomingEmptyNotice("No upcoming releases scheduled right now.") }
    }
    if (recent.isNotEmpty()) {
        item(key = "sp:recent-title") { UpcomingSectionLabel("Recently aired", "${recent.size}") }
        item(key = "sp:recent-rail") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(recent.take(20), key = { "sp:recent:${it.key}" }) { r -> UpcomingRailCard(r) }
            }
        }
    }
}

private fun LazyListScope.upcomingWallBody(days: List<UpcomingUiDay>, recent: List<UpcomingUiItem>) {
    item(key = "wall:summary") {
        Row(Modifier.fillMaxWidth().padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "${days.sumOf { it.items.size }} RELEASES",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.2.sp,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f),
            )
            Text("Tap a cover for details", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    days.forEach { d ->
        if (d.items.isNotEmpty()) {
            item(key = "wall:day:${d.label}:${d.date}") { UpcomingDayHeading(d.label, d.items.size) }
            d.items.chunked(3).forEachIndexed { rowIdx, chunk ->
                item(key = "wall:row:${d.label}:$rowIdx:${chunk.first().key}") {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        chunk.forEach { r -> UpcomingPosterTile(r, Modifier.weight(1f)) }
                        repeat(3 - chunk.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
    if (recent.isNotEmpty()) {
        item(key = "wall:recent-head") { UpcomingDayHeading("Recently aired", recent.size) }
        items(recent.take(18).chunked(3), key = { "wall:r:${it.first().key}" }) { chunk ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                chunk.forEach { r -> UpcomingPosterTile(r, Modifier.weight(1f)) }
                repeat(3 - chunk.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

private fun LazyListScope.upcomingTimelineBody(days: List<UpcomingUiDay>, recent: List<UpcomingUiItem>) {
    item(key = "tl:head") { UpcomingSectionLabel("Release timeline", "${days.sumOf { it.items.size }} upcoming") }
    days.forEach { d ->
        item(key = "tl:day:${d.label}:${d.date}") { UpcomingDayHeading(d.label, d.items.size) }
        items(d.items, key = { "tl:item:${it.key}" }) { r -> UpcomingTimelineRow(r) }
    }
    if (recent.isNotEmpty()) {
        item(key = "tl:recent-head") { UpcomingDayHeading("Recently aired", recent.size) }
        items(recent.take(20), key = { "tl:recent:${it.key}" }) { r -> UpcomingTimelineRow(r) }
    }
}

private fun LazyListScope.upcomingWeekBoardBody(
    days: List<UpcomingUiDay>,
    recent: List<UpcomingUiItem>,
    today: LocalDate,
    selectedDay: Int,
    onSelectDay: (Int) -> Unit,
) {
    val weekDates = (0..6).map { today.plusDays(it.toLong()) }
    val safeSel = selectedDay.coerceIn(0, 6)
    val selDate = weekDates[safeSel]
    val selItems = days.firstOrNull { it.date == selDate }?.items.orEmpty()
    item(key = "week:strip") {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            UpcomingWeekStrip(weekDates, safeSel, days, onSelectDay)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (safeSel == 0) "TODAY ON THE BOARD"
                    else selDate.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault()).uppercase(Locale.getDefault()) + " · " + selDate.dayOfMonth,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.8.sp,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text("${selItems.size} releases", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
    if (selItems.isEmpty()) {
        item(key = "week:empty") { UpcomingEmptyNotice("Nothing scheduled for this day. Pick another day above.") }
    } else {
        items(selItems.chunked(2), key = { "week:row:$selDate:${it.first().key}" }) { pair ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pair.forEach { r -> UpcomingBoardCard(r, Modifier.weight(1f)) }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
    val laterDays = days.filter { d ->
        val dd = d.date
        dd == null || dd < weekDates.first() || dd > weekDates.last()
    }
    if (laterDays.isNotEmpty()) {
        item(key = "week:later-head") { UpcomingSectionLabel("More dates", null) }
        laterDays.forEach { d ->
            item(key = "week:later-day:${d.label}:${d.date}") { UpcomingDayHeading(d.label, d.items.size) }
            items(d.items, key = { "week:later:${it.key}" }) { r -> UpcomingCompactRow(r) }
        }
    }
    if (recent.isNotEmpty()) {
        item(key = "week:recent-head") { UpcomingSectionLabel("Recently aired", null) }
        items(recent.take(20), key = { "week:recent:${it.key}" }) { r -> UpcomingCompactRow(r) }
    }
}

private fun LazyListScope.upcomingBroadcastBody(days: List<UpcomingUiDay>, recent: List<UpcomingUiItem>) {
    item(key = "bc:head") {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "TIME",
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    letterSpacing = 1.sp,
                    modifier = Modifier.width(50.dp),
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.width(12.dp))
                Text("PROGRAM", fontSize = 9.sp, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onSurfaceVariant, letterSpacing = 1.sp, modifier = Modifier.weight(1f))
                Text("${days.sumOf { it.items.size }} LISTINGS", fontSize = 9.sp, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary, letterSpacing = 0.6.sp)
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
        }
    }
    days.forEach { d ->
        item(key = "bc:day:${d.label}:${d.date}") { UpcomingBroadcastBanner(d.label, d.items.size) }
        items(d.items, key = { "bc:item:${it.key}" }) { r -> UpcomingBroadcastRow(r) }
    }
    if (recent.isNotEmpty()) {
        item(key = "bc:earlier-head") { UpcomingBroadcastBanner("Earlier listings", recent.size) }
        items(recent.take(20), key = { "bc:recent:${it.key}" }) { r -> UpcomingBroadcastRow(r) }
    }
}

private fun LazyListScope.upcomingMagazineBody(days: List<UpcomingUiDay>, recent: List<UpcomingUiItem>) {
    val flat = days.flatMap { it.items }
    val feature = flat.firstOrNull()
    item(key = "mag:masthead") {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                Text(
                    "THE UPCOMING EDIT",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 2.sp,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
                Text("${flat.size} STORIES", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Box(Modifier.fillMaxWidth().height(2.dp).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)))
            Box(Modifier.fillMaxWidth().height(1.dp).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)))
        }
    }
    if (feature != null) {
        item(key = "mag:feature") { UpcomingMagazineFeature(feature) }
    }
    days.forEach { d ->
        val rows = d.items.filter { it.key != feature?.key }
        if (rows.isNotEmpty()) {
            item(key = "mag:day:${d.label}:${d.date}") {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Spacer(Modifier.height(4.dp))
                    UpcomingDayHeading(d.label, rows.size)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                }
            }
            items(rows.withIndex().toList(), key = { "mag:item:${it.value.key}" }) { indexed ->
                UpcomingMagazineRow(indexed.index + 2, indexed.value)
            }
        }
    }
    if (recent.isNotEmpty()) {
        item(key = "mag:recent-head") {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Spacer(Modifier.height(8.dp))
                UpcomingDayHeading("Recently aired", recent.size)
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            }
        }
        items(recent.take(20).withIndex().toList(), key = { "mag:recent:${it.value.key}" }) { indexed ->
            UpcomingMagazineRow(indexed.index + 1, indexed.value)
        }
    }
}
