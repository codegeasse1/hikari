package com.hikari.app.ui.screens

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import coil.compose.AsyncImage
import com.hikari.app.data.AnimeReleaseCalendarRepository
import com.hikari.app.data.MediaType
import com.hikari.app.tv.tvPress
import com.hikari.app.data.ReleaseCalendarRepository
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
    val premCal = isPremiumUi() && !com.hikari.app.tv.TvMode.current()
    Column(Modifier.fillMaxSize().background(if (premCal) pageBackground() else MaterialTheme.colorScheme.background)) {
        if (com.hikari.app.tv.TvMode.current()) {
            com.hikari.app.tv.TvScreenHeader(
                title = "Release Calendar",
                subtitle = when (tab) {
                    TAB_MOVIES -> "Upcoming movies"
                    TAB_SERIES -> "Airing series"
                    else -> "Anime episodes"
                },
            )
        }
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

    LazyColumn(
        // Calendar position held per query (see ScrollKeeper).
        state = com.hikari.app.ui.components.keptListState("animeCal:$q"),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, top = 16.dp, end = 20.dp, bottom = 120.dp),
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
                    count = null,
                    selectedDate = null,
                    prem = premAnime,
                    onPickDate = { showDatePicker = true },
                    onClearDate = null,
                )
            }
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

    LazyColumn(
        // Calendar position held per tab+query (see ScrollKeeper).
        state = com.hikari.app.ui.components.keptListState("tmdbCal:$kindKey:$q"),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, top = 16.dp, end = 20.dp, bottom = 120.dp),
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
                if (isPremiumUi() && !com.hikari.app.tv.TvMode.current()) {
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
            if (isPremiumUi() && !com.hikari.app.tv.TvMode.current()) {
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
                if (isPremiumUi() && !com.hikari.app.tv.TvMode.current()) {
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
        } else {
            shown.forEach { group ->
                item(key = "day:" + kindKey + ":" + group.sortKey) {
                    if (isPremiumUi() && !com.hikari.app.tv.TvMode.current()) {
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
    val prem = isPremiumUi() && !com.hikari.app.tv.TvMode.current()
    val pal = if (prem) rememberPremiumPalette() else null
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (prem) Modifier.premiumPressScale() else Modifier)
            .clip(shape)
            .then(
                if (prem && pal != null) {
                    Modifier
                        .background(pal.cardBrush)
                        .border(1.dp, pal.rimBrush, shape)
                } else {
                    Modifier.background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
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

    val prem = isPremiumUi() && !com.hikari.app.tv.TvMode.current()
    val pal = if (prem) rememberPremiumPalette() else null
    val cardShape = RoundedCornerShape(22.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (prem) Modifier.premiumPressScale() else Modifier)
            .clip(cardShape)
            .then(
                if (prem && pal != null) {
                    Modifier
                        .background(pal.cardBrush)
                        .border(1.dp, pal.rimBrush, cardShape)
                } else {
                    Modifier.background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                }
            )
            .clickable(onClick = onClick)
            .padding(12.dp),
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
