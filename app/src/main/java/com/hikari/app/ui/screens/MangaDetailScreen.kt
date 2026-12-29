package com.hikari.app.ui.screens

import com.hikari.app.ui.components.RevealAxis
import com.hikari.app.ui.components.scrollReveal

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import com.hikari.app.tv.tvObsidianFocus
import androidx.compose.foundation.clickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import coil.compose.AsyncImage
import com.hikari.app.HikariApp
import com.hikari.app.data.MediaItem
import com.hikari.app.data.MangaMetadataRepository
import com.hikari.app.data.MediaType
import com.hikari.app.data.MetaCache
import com.hikari.app.i18n.I18n
import com.hikari.app.i18n.tr
import com.hikari.app.manga.DlStatus
import com.hikari.app.manga.MangaChapter
import com.hikari.app.manga.MangaMark
import com.hikari.app.manga.MangaOffline
import com.hikari.app.manga.MangaProvider
import com.hikari.app.manga.MangaRecord
import com.hikari.app.manga.MangaStore
import com.hikari.app.ui.PosterLoader
import com.hikari.app.ui.components.GlassDialog
import com.hikari.app.ui.components.VerificationNudge
import com.hikari.app.ui.premium.PremiumActionPill
import com.hikari.app.ui.premium.PremiumIconPill
import com.hikari.app.ui.premium.PremiumSegmentedBar
import com.hikari.app.ui.premium.isPremiumUi
import com.hikari.app.ui.premium.premiumPressScale
import com.hikari.app.ui.premium.rememberPremiumPalette
import com.hikari.app.ui.navigation.LocalTaskbarInset
import com.hikari.app.ui.navigation.Routes
import com.hikari.app.web.WebViewActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MangaDetailScreen(
    nav: NavHostController,
    providerId: String,
    mangaUrl: String,
    title: String,
    posterUrl: String,
) {
    val context = LocalContext.current
    val app = context.applicationContext as HikariApp
    val scope = rememberCoroutineScope()

    // The store key is provider + the source's own url — the same key the
    // chapter cache and the reading progress use.
    val key = "$providerId|$mangaUrl"

    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var meta by remember { mutableStateOf<MediaItem?>(null) }
    var chapters by remember { mutableStateOf<List<MangaChapter>>(MangaStore.chaptersFor(key).orEmpty()) }
    // Offline download states: one revision counter drives every row, so a
    // 500-chapter list never does file IO during composition.
    val dlRev by MangaOffline.rev().collectAsState()
    var followed by remember { mutableStateOf(MangaStore.isFollowed(key)) }
    var newestFirst by remember { mutableStateOf(true) }
    // Chapters | Comments tab below the characters row — tappable AND
    // swipable (a horizontal drag anywhere on the list flips it).
    var tab by remember { mutableIntStateOf(0) }
    var characters by remember { mutableStateOf<List<MangaMetadataRepository.MangaCharacter>>(emptyList()) }
    var threads by remember { mutableStateOf<List<MangaMetadataRepository.MangaThread>>(emptyList()) }
    var reviews by remember { mutableStateOf<List<MangaMetadataRepository.MangaReview>>(emptyList()) }
    var chapterHints by remember { mutableStateOf<Map<Int, String>>(emptyMap()) }
    var extAnilistId by remember { mutableIntStateOf(0) }
    var commentsLoading by remember { mutableStateOf(true) }
    // Bumped by the refresh button (and by the follow toggle, which changes what
    // the header draws) so the load effect runs again on demand.
    var reload by remember { mutableIntStateOf(0) }
    var expanded by remember { mutableStateOf(false) }
    // Pending "open this title's site" question (see SiteOpenDialog): the
    // globe asks first, then opens the WebView or the device browser.
    var verifySiteAsk by remember { mutableStateOf<SiteAsk?>(null) }

    val rev = rememberMangaRevision()
    val progress = remember(rev) { MangaStore.progressFor(key) }
    val readMarks = remember(rev, chapters) {
        chapters.associate { it.url to MangaStore.chapterReadState(key, it.url) }
    }
    val mangaRead = remember(readMarks) {
        MangaStore.mangaReadState(key, chapters.map { it.url })
    }
    LaunchedEffect(rev) { followed = MangaStore.isFollowed(key) }

    val verifyLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        error = null
        reload++
    }
    val openVerify: () -> Unit = {
        scope.launch {
            val provider = app.providers.byId(providerId)
            // The chain ends at the manga's own page: even an engine whose
            // extension will not load still opens its site from the title URL.
            val site = withContext(Dispatchers.IO) {
                runCatching {
                    provider?.let { webUrlChainAsync(it, mangaUrl) }
                }.getOrNull()
            }
            if (site.isNullOrBlank()) {
                android.widget.Toast.makeText(
                    context,
                    I18n.t("Couldn't determine this extension's site"),
                    android.widget.Toast.LENGTH_SHORT,
                ).show()
            } else {
                val host = runCatching { java.net.URI(site).host?.lowercase() }.getOrNull()
                verifySiteAsk = SiteAsk(site, host, title, providerId)
            }
        }
    }
    verifySiteAsk?.let { ask ->
        SiteOpenDialog(
            ask = ask,
            onWebView = { a ->
                verifyLauncher.launch(
                    Intent(context, WebViewActivity::class.java).apply {
                        putExtra("url", a.site)
                        putExtra("title", a.host ?: a.title)
                        putExtra("providerId", a.providerId)
                        putExtra("autoCloseWhenCloudflarePassed", false)
                        if (a.host != null) putExtra("verifyHost", a.host)
                    }
                )
            },
            // Through the same launcher, so coming back reloads the chapters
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

    LaunchedEffect(providerId, mangaUrl, reload) {
        loading = true
        error = null
        val provider = app.providers.byId(providerId)
        if (provider == null) {
            error = I18n.t("This manga engine is not installed.")
            loading = false
            return@LaunchedEffect
        }
        val base = MediaItem(
            providerId = providerId,
            id = mangaUrl,
            title = title.ifBlank { mangaUrl },
            type = MediaType.SERIES,
            posterUrl = posterUrl.takeIf { it.isNotBlank() },
            rawType = "manga",
        )
        // Extension metadata paints FIRST: the header and chapter list never
        // wait on the tracker chain (AniList/Jikan/Kitsu/MangaDex), which
        // enriches the header in the background and repaints when it lands.
        // A tracker miss simply leaves the extension's own metadata in place.
        // The last painted header (memory + MetaCache) shows instantly while
        // the extension refreshes underneath — reopening a title is free.
        val mangaKey = MetaCache.mangaMetaKey(providerId, mangaUrl)
        meta = withContext(Dispatchers.IO) {
            runCatching { MetaCache.cachedMeta(mangaKey) }.getOrNull()
        }
        // Meta and chapters load CONCURRENTLY: two slow extension calls used
        // to run back-to-back (plus a getMeta retry), which is why the page
        // took forever to locate. Episodes try the plain base item first and
        // only retry against the enriched meta when that draws a blank.
        // Always run getMeta first for MangaProvider so its combined getMangaUpdate
        // cache warms BOTH metadata and chapters in ONE single HTTP/scrape call!
        val baseMeta = withContext(Dispatchers.IO) {
            runCatching { provider.getMeta(base) }.getOrDefault(base)
        }
        val epsD = async(Dispatchers.IO) {
            runCatching {
                if (provider is com.hikari.app.providers.UniversalScraper) {
                    provider.getMangaEpisodesStreaming(baseMeta) { _ ->
                        val live = MangaStore.chaptersFor(key).orEmpty()
                        if (live.size > chapters.size) {
                            scope.launch(Dispatchers.Main) {
                                if (live.size > chapters.size) {
                                    chapters = live
                                    loading = false
                                }
                            }
                        }
                    }
                } else {
                    provider.getEpisodes(baseMeta)
                }
            }.getOrNull()
        }
        meta = baseMeta
        val externalDeferred = async(Dispatchers.IO) {
            runCatching { MangaMetadataRepository.fetchExternal(app, title) }.getOrNull()
        }
        scope.launch {
            val ext = runCatching { externalDeferred.await() }.getOrNull()
            if (ext != null) {
                // Merge onto the CURRENT header: the chapter load below may
                // have refreshed the extension meta while this was in flight.
                val cur = meta
                if (cur != null) {
                    val merged = MangaMetadataRepository.mergeExternalFirst(cur, ext)
                    meta = merged
                    extAnilistId = ext.anilistId
                    if (merged != cur) {
                        withContext(Dispatchers.IO) {
                            runCatching { MetaCache.putMeta(mangaKey, merged) }
                        }
                    }
                }
            }
        }
        val extTitle = title
        scope.launch {
            // One shared enrichment for all four rows: the header above
            // already started it, so this only awaits it (no second chain).
            val ext = runCatching { externalDeferred.await() }.getOrNull()
            val charsD = async(Dispatchers.IO) {
                runCatching { MangaMetadataRepository.fetchCharacters(app, extTitle, ext) }.getOrDefault(emptyList())
            }
            val threadsD = async(Dispatchers.IO) {
                runCatching { MangaMetadataRepository.fetchThreads(app, extTitle, ext) }.getOrDefault(emptyList())
            }
            val reviewsD = async(Dispatchers.IO) {
                runCatching { MangaMetadataRepository.fetchReviews(app, extTitle, ext) }.getOrDefault(emptyList())
            }
            val hintsD = async(Dispatchers.IO) {
                runCatching { MangaMetadataRepository.fetchChapterHints(app, extTitle, ext) }.getOrDefault(emptyMap())
            }
            characters = runCatching { charsD.await() }.getOrDefault(emptyList())
            threads = runCatching { threadsD.await() }.getOrDefault(emptyList())
            reviews = runCatching { reviewsD.await() }.getOrDefault(emptyList())
            chapterHints = runCatching { hintsD.await() }.getOrDefault(emptyMap())
            // extAnilistId already came from the shared enrichment above —
            // no second tracker chain here.
            commentsLoading = false
        }
        val cached = MangaStore.chaptersFor(key)
        // The parallel episodes call above already ran against the base
        // item; only bridge it in when the disk has nothing yet.
        val firstEps = if (!cached.isNullOrEmpty()) null else epsD.await()
        if (!firstEps.isNullOrEmpty() && MangaStore.chaptersFor(key).isNullOrEmpty()) {
            withContext(Dispatchers.IO) {
                runCatching {
                    // AnymexMangaProvider returns Episode list; bridge into MangaStore
                    // so the chapter UI (which only reads MangaStore) fills.
                    MangaStore.putChapters(
                        key,
                        firstEps.map { e ->
                            MangaChapter(
                                url = e.id,
                                name = e.name ?: "Chapter ${e.number}",
                                number = e.number.toFloat(),
                            )
                        },
                    )
                }
            }
        }
        var list = MangaStore.chaptersFor(key).orEmpty()
        if (list.isEmpty()) {
            // One retry against the ENRICHED meta (some engines key off it);
            // meta itself is never re-fetched — it already landed above.
            // Keep any tracker enrichment that already landed: the retry
            // must never wipe the header back to extension-only.
            val retryEps = withContext(Dispatchers.IO) {
                runCatching { provider.getEpisodes(baseMeta) }.getOrNull()
            }
            if (!retryEps.isNullOrEmpty() && MangaStore.chaptersFor(key).isNullOrEmpty()) {
                withContext(Dispatchers.IO) {
                    runCatching {
                        MangaStore.putChapters(
                            key,
                            retryEps.map { e ->
                                MangaChapter(
                                    url = e.id,
                                    name = e.name ?: "Chapter ${e.number}",
                                    number = e.number.toFloat(),
                                )
                            },
                        )
                    }
                }
            }
            list = MangaStore.chaptersFor(key).orEmpty()
        }
        chapters = list
        // Cache the final header: the next open paints it instantly while
        // the extension refreshes underneath.
        meta?.let { final ->
            withContext(Dispatchers.IO) {
                runCatching { MetaCache.putMeta(mangaKey, final) }
            }
        }
        if (list.isEmpty()) {
            // A CATALOG outcome ("✓ 24 titles (js)") is about the listing,
            // not the chapters — showing it under "Chapters" is what put
            // "24 titles (js)" where the chapter list belongs. Only a
            // chapter-shaped outcome is shown; otherwise the honest generic.
            val outcome = MangaProvider.lastOutcome[providerId]
                ?: com.hikari.app.anymex.AnymexMangaProvider.lastOutcome[providerId]
                ?: com.hikari.app.cs3.Cs3MangaProvider.lastOutcome[providerId]
                ?: com.hikari.app.lnreader.LnReaderProvider.lastOutcome[providerId]
                ?: com.hikari.app.sora.SoraMangaProvider.lastOutcome[providerId]
            error = if (outcome != null && outcome.contains("chapter", ignoreCase = true)) outcome
            else I18n.t("This engine returned no chapters. Pull refresh to try again.")
        }
        loading = false
    }

    val shown = remember(chapters, newestFirst) {
        val chNumRe = Regex("""(?i)(?:\b(?:chapter|chap|ch|episode|ep)\.?\s*[-_/ #]*(\d+(?:\.\d+)?)|(?:^|\s)#(\d+(?:\.\d+)?)\b|^\s*(\d+(?:\.\d+)?)\s*(?:[-–—:.]|$))""")
        val urlNumRe = Regex("""(?i)/chapter[-_/](\d+(?:\.\d+)?)(?:[/?#]|$)""")
        fun finitePositive(v: Float?): Float? = v?.takeIf { it.isFinite() && it >= 0f }
        fun extractNameNum(name: String): Float? {
            val m = chNumRe.find(name) ?: return null
            val raw = m.groupValues[1].ifBlank { m.groupValues[2] }.ifBlank { m.groupValues[3] }
            return finitePositive(raw.toFloatOrNull())
        }
        fun displayChapterNum(ch: MangaChapter): Float {
            // Prefer the explicit chapter label / finite source number over URL digits:
            // sites with numeric upload IDs in `/chapter/<id>` otherwise sort random old
            // chapters above the latest chapter (e.g. Ch. 799 / Ch. 116 above Ch. 804).
            val fromName = extractNameNum(ch.name)
            val fromField = finitePositive(ch.number)
            val fromUrl = finitePositive(urlNumRe.find(ch.url)?.groupValues?.getOrNull(1)?.toFloatOrNull())
            return when {
                fromName != null -> fromName
                fromField != null && (fromUrl == null || fromField <= 5000f || fromUrl > 50000f) -> fromField
                fromUrl != null -> fromUrl
                else -> -1f
            }
        }
        val keyed = chapters.map { ch ->
            val n = displayChapterNum(ch)
            val hasNum = n >= 0f && n.isFinite()
            Triple(hasNum, if (hasNum) n else Float.MAX_VALUE, ch)
        }
        // Only dedupe when the parsed number is real AND the normalized chapter titles match
        // (or one is a "Vol." duplicate), so distinct chapters never collapse together.
        val deduped = keyed
            .groupBy { (hasNum, n, ch) ->
                if (hasNum) "CH:${"%.4f".format(java.util.Locale.US, n)}"
                else "URL:${ch.url}"
            }
            .values
            .flatMap { group ->
                if (group.size <= 1) group
                else {
                    val hasVolVariant = group.any { it.third.name.contains("vol.", true) }
                    val hasPlainVariant = group.any { !it.third.name.contains("vol.", true) }
                    if (hasVolVariant && hasPlainVariant) {
                        listOf(group.first { !it.third.name.contains("vol.", true) })
                    } else {
                        group.distinctBy { it.third.url }
                    }
                }
            }
        val numberedAsc = deduped
            .filter { it.first }
            .sortedWith(compareBy({ it.second }, { it.third.dateUpload }, { it.third.url }))
            .map { it.third }
        val unnumbered = deduped
            .filterNot { it.first }
            .sortedWith(compareBy({ it.third.dateUpload }, { it.third.url }))
            .map { it.third }
        val ordered = if (newestFirst) {
            numberedAsc.asReversed() + unnumbered.asReversed()
        } else {
            numberedAsc + unnumbered
        }
        ordered.distinctBy { it.url }
    }

    // The poster the route carried may be blank (cached catalogue rows from
    // before SPA cover extraction). Once the refreshed meta lands, heal the
    // library/progress record and use it for every chapter open/download.
    val detailPoster = meta?.posterUrl?.takeIf { it.isNotBlank() } ?: posterUrl
    LaunchedEffect(meta?.posterUrl, key) {
        val fresh = meta?.posterUrl?.takeIf { it.isNotBlank() } ?: return@LaunchedEffect
        MangaStore.backfillPoster(key, fresh)
    }

    // A Box, not a plain Column, purely so the verification nudge can float over
    // the chapter list without taking a row of it (see the nudge below).
    Box(Modifier.fillMaxSize()) {
    Column(Modifier.fillMaxSize()) {
        // ---- Top bar ----
        val premManga = isPremiumUi() || com.hikari.app.ui.theme.isExpressiveUi()
        val palManga = if (premManga) rememberPremiumPalette() else null
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = if (premManga) 14.dp else 4.dp, vertical = if (premManga) 8.dp else 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (premManga) 8.dp else 0.dp),
        ) {
            if (premManga) {
                PremiumIconPill(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = tr("Back"),
                    onClick = { nav.popBackStack() },
                    size = 38.dp,
                )
            } else {
                IconButton(onClick = { nav.popBackStack() }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("Back"))
                }
            }
            Text(
                title.ifBlank { meta?.title.orEmpty() },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (premManga) {
                PremiumIconPill(
                    icon = Icons.Filled.Public,
                    contentDescription = tr("Open the site to pass its Cloudflare check"),
                    onClick = openVerify,
                    size = 38.dp,
                    tint = MaterialTheme.colorScheme.primary,
                )
                PremiumIconPill(
                    icon = Icons.Filled.Refresh,
                    contentDescription = tr("Refresh chapters"),
                    onClick = {
                        MangaStore.dropChapters(key)
                        chapters = emptyList()
                        reload++
                    },
                    size = 38.dp,
                )
            } else {
                IconButton(onClick = openVerify) {
                    Icon(
                        Icons.Filled.Public,
                        contentDescription = tr("Open the site to pass its Cloudflare check"),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
                IconButton(
                    onClick = {
                        MangaStore.dropChapters(key)
                        chapters = emptyList()
                        reload++
                    }
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = tr("Refresh chapters"))
                }
            }
        }

        val studioMangaDetailCfg = com.hikari.app.customization.HikariCustomStore.config.collectAsState().value
        val mangaDetailTpl = if (studioMangaDetailCfg.studioHubEnabled) studioMangaDetailCfg.mangaUiTemplate
            else com.hikari.app.customization.MangaUiTemplate.CLASSIC
        LazyColumn(
            // Chapter list position held per title (see ScrollKeeper): Back
            // from a chapter lands where the list was.
            state = com.hikari.app.ui.components.keptListState("mangaDetail:$key"),
            modifier = Modifier.fillMaxSize().mangaTabSwipe(
                onLeft = { tab = 1 },
                onRight = { tab = 0 },
            ),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 4.dp,
                bottom = LocalTaskbarInset.current + 36.dp,
            ),
        ) {
            item(key = "detail-hero") {
                val heroTitle = meta?.title?.takeIf { it.isNotBlank() } ?: title
                val heroSource = app.providers.byId(providerId)?.config?.name.orEmpty()
                val heroStatus = meta?.let { MangaMark.statusLabel(it) }
                val heroFacts = listOfNotNull(heroStatus, "${chapters.size} " + tr("chapters")).joinToString("  ·  ")
                val accentColor = MaterialTheme.colorScheme.primary
                val toggleFollowClick = {
                    val rec = recordFor(meta, providerId, mangaUrl, title, detailPoster)
                    followed = MangaStore.toggleFollow(rec)
                }
                when (mangaDetailTpl) {
                    com.hikari.app.customization.MangaUiTemplate.COVER_GRID -> {
                        Column(
                            Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                Modifier.width(168.dp).aspectRatio(2f / 3f)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .border(1.5.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(18.dp)),
                            ) {
                                AsyncImage(model = PosterLoader.coverModel(detailPoster, providerId), contentDescription = title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                            }
                            Text(heroTitle, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, textAlign = androidx.compose.ui.text.style.TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(listOf(heroSource, heroFacts).filter { it.isNotBlank() }.joinToString("  ·  "), style = MaterialTheme.typography.labelMedium, color = accentColor)
                            PremiumActionPill(label = if (followed) tr("Following") else tr("Follow"), icon = if (followed) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder, primary = followed, onClick = toggleFollowClick)
                        }
                    }
                    com.hikari.app.customization.MangaUiTemplate.EDITORIAL_MAG -> {
                        Column(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(heroSource.ifBlank { "MANGA" }.uppercase(), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold, color = accentColor, letterSpacing = 1.2.sp)
                            Text(heroTitle, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Black, maxLines = 3, overflow = TextOverflow.Ellipsis)
                            androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Box(Modifier.width(72.dp).aspectRatio(2f / 3f).clip(RoundedCornerShape(8.dp)).background(MaterialTheme.colorScheme.surfaceVariant)) {
                                    AsyncImage(model = PosterLoader.coverModel(detailPoster, providerId), contentDescription = title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                }
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(heroFacts, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    FilledTonalButton(onClick = toggleFollowClick) {
                                        Icon(if (followed) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(if (followed) tr("Following") else tr("Follow"))
                                    }
                                }
                            }
                        }
                    }
                    com.hikari.app.customization.MangaUiTemplate.GLASS_CARDS,
                    com.hikari.app.customization.MangaUiTemplate.SHELF_DECK -> {
                        Box(
                            Modifier.fillMaxWidth()
                                .clip(RoundedCornerShape(24.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.8f))
                                .border(1.dp, if (mangaDetailTpl == com.hikari.app.customization.MangaUiTemplate.SHELF_DECK) accentColor.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.38f), RoundedCornerShape(24.dp))
                                .padding(14.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                Box(Modifier.width(102.dp).aspectRatio(2f / 3f).clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceVariant)) {
                                    AsyncImage(model = PosterLoader.coverModel(detailPoster, providerId), contentDescription = title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                }
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(heroTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, maxLines = 3, overflow = TextOverflow.Ellipsis)
                                    if (heroSource.isNotBlank()) Text(heroSource, style = MaterialTheme.typography.labelSmall, color = accentColor, fontWeight = FontWeight.Bold)
                                    Text(heroFacts, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    PremiumActionPill(label = if (followed) tr("Following") else tr("Follow"), icon = if (followed) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder, primary = followed, onClick = toggleFollowClick, contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp))
                                }
                            }
                        }
                    }
                    com.hikari.app.customization.MangaUiTemplate.COMPACT_INDEX -> {
                        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(Modifier.size(54.dp, 76.dp).clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.surfaceVariant)) {
                                AsyncImage(model = PosterLoader.coverModel(detailPoster, providerId), contentDescription = title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(heroTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text(listOf(heroSource, heroFacts).filter { it.isNotBlank() }.joinToString(" · "), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                            }
                            IconButton(onClick = toggleFollowClick) {
                                Icon(if (followed) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder, tr("Follow"), tint = if (followed) accentColor else MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    else -> {
                Row {
                    Box(
                        Modifier
                            .width(116.dp)
                            .aspectRatio(2f / 3f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Filled.AutoStories,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                            modifier = Modifier.size(30.dp),
                        )
                        AsyncImage(
                            model = PosterLoader.coverModel(detailPoster, providerId),
                            contentDescription = title,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop,
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        if (mangaRead != com.hikari.app.manga.MangaReadState.NONE) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (mangaRead == com.hikari.app.manga.MangaReadState.COMPLETED)
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            ) {
                                Text(
                                    if (mangaRead == com.hikari.app.manga.MangaReadState.COMPLETED) tr("Completed") else tr("Reading"),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                        }
                        Text(
                            meta?.title?.takeIf { it.isNotBlank() } ?: title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            app.providers.byId(providerId)?.config?.name.orEmpty(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                        val status = meta?.let { MangaMark.statusLabel(it) }
                        val facts = listOfNotNull(status, "${chapters.size} " + tr("chapters"))
                        Text(
                            facts.joinToString("  ·  "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (premManga) {
                                PremiumActionPill(
                                    label = if (followed) tr("Following") else tr("Follow"),
                                    icon = if (followed) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                    primary = followed,
                                    onClick = {
                                        val rec = recordFor(meta, providerId, mangaUrl, title, detailPoster)
                                        followed = MangaStore.toggleFollow(rec)
                                    },
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp),
                                )
                            } else {
                                FilledTonalButton(onClick = {
                                    val rec = recordFor(meta, providerId, mangaUrl, title, detailPoster)
                                    followed = MangaStore.toggleFollow(rec)
                                }) {
                                    Icon(
                                        if (followed) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (followed) tr("Following") else tr("Follow"))
                                }
                            }
                        }
                    }
                }
            }
            }
            }

            if (chapters.isNotEmpty()) {
                item(key = "detail-start") {
                    // The reading button knows where the user left off: it starts
                    // that chapter (the reader itself resumes on the exact page).
                    val target = readingTarget(chapters, progress?.chapterUrl)
                    val readLabel = if (progress != null && target.url == progress.chapterUrl)
                        tr("Continue — %s").replace("%s", target.label)
                    else tr("Start reading — %s").replace("%s", target.label)
                    if (premManga) {
                        PremiumActionPill(
                            label = readLabel,
                            icon = Icons.Filled.AutoStories,
                            primary = true,
                            onClick = { openChapter(nav, providerId, mangaUrl, title, detailPoster, target) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 14.dp),
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                        )
                    } else {
                        Button(
                            onClick = { openChapter(nav, providerId, mangaUrl, title, detailPoster, target) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 14.dp),
                        ) {
                            Text(
                                readLabel,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            val description = remember(meta?.overview) {
                meta?.overview?.takeIf { it.isNotBlank() }?.let { raw ->
                    val withBreaks = raw
                        .replace(Regex("(?i)<br\\s*/?>"), "\n")
                        .replace(Regex("(?i)</p\\s*>"), "\n\n")
                        .replace(Regex("(?i)<p[^>]*>"), "")
                        .replace(Regex("<[^>]+>"), "")
                    runCatching {
                        android.text.Html.fromHtml(
                            withBreaks.replace("\n", "<br/>"),
                            android.text.Html.FROM_HTML_MODE_LEGACY,
                        ).toString()
                    }.getOrDefault(withBreaks)
                        .replace(Regex("\n{3,}"), "\n\n")
                        .trim()
                }
            }
            if (!description.isNullOrBlank()) {
                item(key = "detail-desc") {
                    Column(Modifier.padding(top = 14.dp)) {
                        Text(
                            description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = if (expanded) Int.MAX_VALUE else 5,
                            overflow = TextOverflow.Ellipsis,
                        )
                        TextButton(onClick = { expanded = !expanded }) {
                            Text(
                                if (expanded) tr("Show less") else tr("Show more"),
                                color = if (com.hikari.app.ui.theme.isExpressiveUi()) MaterialTheme.colorScheme.primary else Color.Unspecified,
                            )
                        }
                    }
                }
            }

            val genres = meta?.genres.orEmpty()
            if (genres.isNotEmpty()) {
                item(key = "detail-genres") {
                    LazyRow(
                        Modifier.padding(top = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        // A trailing gutter so the last genre chip is not clipped
                        // at the screen edge (the "A..." chip in the report).
                        contentPadding = PaddingValues(end = 20.dp),
                    ) {
                        items(genres.size, key = { i -> "g-" + genres[i] + "#" + i }) { i ->
                            val g = genres[i]
                            GenreChip(
                                genre = g,
                                onSearchHere = {
                                    Routes.safeNavigate(nav, Routes.mangaSearch("", genre = g, engineId = providerId))
                                },
                                onSearchEverywhere = {
                                    Routes.safeNavigate(nav, Routes.mangaSearch("", genre = g))
                                },
                            )
                        }
                    }
                }
            }

            if (characters.isNotEmpty()) {
                item(key = "detail-chars") {
                    Column(Modifier.padding(top = 14.dp)) {
                        Text(
                            tr("Characters"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(Modifier.height(10.dp))
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            items(characters.size, key = { i -> "mc-" + i }) { i ->
                                CharacterCircle(characters[i])
                            }
                        }
                    }
                }
            }

            item(key = "detail-tabs") {
                val accent = MaterialTheme.colorScheme.primary
                when (mangaDetailTpl) {
                    com.hikari.app.customization.MangaUiTemplate.EDITORIAL_MAG -> {
                        Column(Modifier.fillMaxWidth().padding(top = 14.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                                listOf(0 to tr("Chapters"), 1 to tr("Comments")).forEach { (idx, lbl) ->
                                    val sel = tab == idx
                                    Column(Modifier.clickable { tab = idx }) {
                                        Text(
                                            lbl.uppercase(),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = if (sel) FontWeight.Black else FontWeight.Medium,
                                            letterSpacing = 1.sp,
                                            color = if (sel) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Box(Modifier.width(if (sel) 36.dp else 0.dp).height(2.5.dp).background(accent))
                                    }
                                }
                            }
                            androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.28f))
                        }
                    }
                    com.hikari.app.customization.MangaUiTemplate.COVER_GRID -> {
                        val isExprCov = com.hikari.app.ui.theme.isExpressiveUi()
                        Row(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(0 to tr("Chapters"), 1 to tr("Comments")).forEach { (idx, lbl) ->
                                val sel = tab == idx
                                Box(
                                    Modifier.weight(1f).clip(if (isExprCov) RoundedCornerShape(50) else RoundedCornerShape(12.dp))
                                        .background(
                                            when {
                                                sel && isExprCov -> MaterialTheme.colorScheme.primaryContainer
                                                sel -> accent
                                                else -> if (isExprCov) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.surfaceContainerHigh
                                            }
                                        )
                                        .clickable { tab = idx }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        lbl,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 13.sp,
                                        color = when {
                                            sel && isExprCov -> MaterialTheme.colorScheme.onPrimaryContainer
                                            sel -> MaterialTheme.colorScheme.onPrimary
                                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                    )
                                }
                            }
                        }
                    }
                    com.hikari.app.customization.MangaUiTemplate.GLASS_CARDS -> {
                        Row(
                            Modifier.fillMaxWidth().padding(top = 14.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.65f))
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.38f), RoundedCornerShape(24.dp))
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            listOf(0 to tr("Chapters"), 1 to tr("Comments")).forEach { (idx, lbl) ->
                                val sel = tab == idx
                                val isExpr = com.hikari.app.ui.theme.isExpressiveUi()
                                Box(
                                    Modifier.weight(1f).clip(RoundedCornerShape(20.dp))
                                        .background(if (sel) (if (isExpr) MaterialTheme.colorScheme.primaryContainer else accent.copy(alpha = 0.26f)) else Color.Transparent)
                                        .then(
                                            if (isExpr || !sel) Modifier
                                            else Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
                                        )
                                        .clickable { tab = idx }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        lbl,
                                        fontWeight = if (sel) FontWeight.ExtraBold else FontWeight.Medium,
                                        fontSize = 12.5.sp,
                                        color = if (sel) (if (isExpr) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface)
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                    com.hikari.app.customization.MangaUiTemplate.COMPACT_INDEX -> {
                        Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(0 to tr("Chapters"), 1 to tr("Comments")).forEach { (idx, lbl) ->
                                val sel = tab == idx
                                Box(
                                    Modifier.clip(RoundedCornerShape(6.dp))
                                        .background(if (sel) accent.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                        .clickable { tab = idx }
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                ) {
                                    Text(lbl, fontSize = 11.5.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium, color = if (sel) accent else MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                    com.hikari.app.customization.MangaUiTemplate.SHELF_DECK -> {
                        Row(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            listOf(0 to tr("Chapters"), 1 to tr("Comments")).forEach { (idx, lbl) ->
                                val sel = tab == idx
                                Box(
                                    Modifier.weight(1f).clip(RoundedCornerShape(50))
                                        .background(if (sel) accent.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceContainerHigh)
                                        .border(1.dp, if (sel) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.16f), RoundedCornerShape(50))
                                        .clickable { tab = idx }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(lbl, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = if (sel) accent else MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                    else -> if (premManga) {
                        PremiumSegmentedBar(
                            labels = listOf(tr("Chapters"), tr("Comments")),
                            selectedIndex = tab,
                            onSelect = { tab = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 14.dp),
                        )
                    } else {
                        TabRow(
                            selectedTabIndex = tab,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 14.dp),
                        ) {
                            Tab(
                                selected = tab == 0,
                                onClick = { tab = 0 },
                                text = { Text(tr("Chapters")) },
                            )
                            Tab(
                                selected = tab == 1,
                                onClick = { tab = 1 },
                                text = { Text(tr("Comments")) },
                            )
                        }
                    }
                }
            }

            if (tab == 0) {
            item(key = "detail-chapters-head") {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 18.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        tr("Chapters"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                    )
                    if (chapters.size > 1) {
                        val isExprSort = com.hikari.app.ui.theme.isExpressiveUi()
                        if (isExprSort) {
                            Box(
                                Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                    .clickable { newestFirst = !newestFirst }
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                            ) {
                                Text(
                                    if (newestFirst) tr("Newest first") else tr("Oldest first"),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        } else {
                            TextButton(onClick = { newestFirst = !newestFirst }) {
                                Text(if (newestFirst) tr("Newest first") else tr("Oldest first"))
                            }
                        }
                    }
                }
            }

            if (tab == 0 && chapters.isNotEmpty()) {
            item(key = "detail-dl-all") {
                dlRev
                val dlStates = remember(chapters, dlRev) {
                    chapters.map { MangaOffline.stateFor(key, it.url) }
                }
                val doneCount = dlStates.count { it.status == DlStatus.DONE }
                val running = dlStates.any {
                    it.status == DlStatus.RUNNING || it.status == DlStatus.QUEUED
                }
                val runningDone = dlStates.sumOf { it.done }
                val runningTotal = dlStates.sumOf { it.total }
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                ) {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            if (doneCount >= chapters.size) tr("Downloaded for offline")
                            else tr("%s of %s downloaded")
                                .replaceFirst("%s", doneCount.toString())
                                .replaceFirst("%s", chapters.size.toString()),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        if (running) {
                            TextButton(onClick = { MangaOffline.cancelManga(key) }) {
                                Text(tr("Cancel"))
                            }
                        } else if (doneCount < chapters.size) {
                            if (premManga) {
                                PremiumActionPill(
                                    label = tr("Download all"),
                                    icon = Icons.Filled.Download,
                                    primary = false,
                                    onClick = {
                                        MangaOffline.downloadAll(
                                            providerId, mangaUrl,
                                            title, detailPoster, chapters,
                                        )
                                    },
                                    contentPadding = PaddingValues(horizontal = 13.dp, vertical = 8.dp),
                                )
                            } else {
                                FilledTonalButton(
                                    onClick = {
                                        MangaOffline.downloadAll(
                                            providerId, mangaUrl,
                                            title, detailPoster, chapters,
                                        )
                                    },
                                ) {
                                    Icon(
                                        Icons.Filled.Download,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(tr("Download all"))
                                }
                            }
                        }
                    }
                    if (running && runningTotal > 0) {
                        LinearProgressIndicator(
                            progress = (runningDone.toFloat() / runningTotal).coerceIn(0f, 1f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp),
                        )
                    }
                }
            }
            }

            if (loading && chapters.isEmpty()) {
                item(key = "detail-loading") {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(Modifier.size(28.dp))
                    }
                }
            } else if (error != null && chapters.isEmpty()) {
                item(key = "detail-error") {
                    Column(Modifier.padding(vertical = 20.dp)) {
                        Text(
                            error.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                        if (app.providers.byId(providerId) == null) {
                            Button(
                                onClick = {
                                    Routes.safeNavigate(nav, Routes.mangaSearch(title))
                                },
                                modifier = Modifier.padding(top = 12.dp),
                            ) {
                                Text(tr("Search installed manga extensions"))
                            }
                        }
                    }
                }
            }

            if (mangaDetailTpl == com.hikari.app.customization.MangaUiTemplate.COVER_GRID ||
                mangaDetailTpl == com.hikari.app.customization.MangaUiTemplate.COMPACT_INDEX
            ) {
                val isCompactCh = mangaDetailTpl == com.hikari.app.customization.MangaUiTemplate.COMPACT_INDEX
                items(shown.chunked(2).size, key = { row -> "chpair-$row-" + shown[row * 2].url }) { row ->
                    val pair = shown.drop(row * 2).take(2)
                    Row(Modifier.fillMaxWidth().padding(vertical = if (isCompactCh) 3.dp else 4.dp), horizontalArrangement = Arrangement.spacedBy(if (isCompactCh) 6.dp else 10.dp)) {
                        pair.forEach { chapter ->
                            val isCurr = progress?.chapterUrl == chapter.url
                            val doneRead = readMarks[chapter.url]?.finished == true
                            val accent = MaterialTheme.colorScheme.primary
                            Column(
                                Modifier.weight(1f)
                                    .clip(RoundedCornerShape(if (isCompactCh) 10.dp else 16.dp))
                                    .background(
                                        when {
                                            isCurr -> accent.copy(alpha = 0.2f)
                                            doneRead -> MaterialTheme.colorScheme.surfaceContainerLow
                                            else -> MaterialTheme.colorScheme.surfaceContainerHigh
                                        }
                                    )
                                    .border(1.dp, if (isCurr) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.16f), RoundedCornerShape(if (isCompactCh) 10.dp else 16.dp))
                                    .clickable { openChapter(nav, providerId, mangaUrl, title, detailPoster, chapter) }
                                    .padding(horizontal = if (isCompactCh) 10.dp else 12.dp, vertical = if (isCompactCh) 8.dp else 12.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Text(
                                    chapter.label,
                                    style = if (isCompactCh) MaterialTheme.typography.labelMedium else MaterialTheme.typography.titleSmall,
                                    fontWeight = if (isCurr) FontWeight.ExtraBold else FontWeight.Bold,
                                    color = when {
                                        isCurr -> accent
                                        doneRead -> MaterialTheme.colorScheme.onSurfaceVariant
                                        else -> MaterialTheme.colorScheme.onSurface
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                val sub = progress?.takeIf { it.chapterUrl == chapter.url }?.pageLabel
                                    ?: fmtDate(chapter.dateUpload).takeIf { it.isNotBlank() }
                                    ?: if (doneRead) tr("Read") else tr("Tap to read")
                                Text(sub, fontSize = 10.sp, color = if (isCurr) accent else MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            } else {
            items(shown.size, key = { i -> "ch-" + shown[i].url + "#" + i }) { i ->
                val chapter = shown[i]
                val dl = MangaOffline.stateFor(key, chapter.url)
                if (mangaDetailTpl == com.hikari.app.customization.MangaUiTemplate.EDITORIAL_MAG) {
                    Column(Modifier.fillMaxWidth().clickable { openChapter(nav, providerId, mangaUrl, title, detailPoster, chapter) }) {
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                "%02d".format(i + 1),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Black,
                                color = if (progress?.chapterUrl == chapter.url) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                            )
                            Column(Modifier.weight(1f)) {
                                Text(chapter.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                val sub = listOfNotNull(progress?.takeIf { it.chapterUrl == chapter.url }?.pageLabel, fmtDate(chapter.dateUpload).takeIf { it.isNotBlank() }).joinToString(" · ")
                                if (sub.isNotBlank()) Text(sub, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                            }
                            Text("→", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        }
                        androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
                    }
                } else {
                ChapterRow(
                    chapter = chapter,
                    isCurrent = progress?.chapterUrl == chapter.url,
                    pageLabel = progress?.takeIf { it.chapterUrl == chapter.url }?.pageLabel,
                    readState = readMarks[chapter.url],
                    hint = chapterHintFor(chapter, chapterHints),
                    dl = dl,
                    onDownload = {
                        when (MangaOffline.stateFor(key, chapter.url).status) {
                            DlStatus.DONE -> MangaOffline.deleteChapter(key, chapter.url)
                            DlStatus.RUNNING, DlStatus.QUEUED ->
                                MangaOffline.cancelChapter(key, chapter.url)
                            else -> MangaOffline.downloadChapter(
                                providerId, mangaUrl, title, detailPoster, chapter,
                            )
                        }
                    },
                    onClick = {
                        openChapter(nav, providerId, mangaUrl, title, detailPoster, chapter)
                    },
                    onMarkChapter = { finished ->
                        if (finished) MangaStore.markChapterFinished(key, chapter.url)
                        else MangaStore.markChapterStarted(key, chapter.url)
                    },
                )
                }
            }
            }

            if (chapters.size > 24) {
                item(key = "detail-tail") {
                    Text(
                        tr("%s chapters").replace("%s", chapters.size.toString()),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 18.dp),
                    )
                }
            }
            } // if (tab == 0): chapters

            if (tab == 1) {
                item(key = "detail-comments") {
                    CommentsTab(
                        nav = nav,
                        providerId = providerId,
                        title = title,
                        threads = threads,
                        reviews = reviews,
                        anilistId = extAnilistId,
                        loading = commentsLoading,
                        onThreadsChanged = { threads = it },
                        onLoginNeeded = {
                            Routes.safeNavigate(nav, Routes.SETTINGS)
                        },
                    )
                }
            }
        }
    }
    VerificationNudge(
        waiting = loading && chapters.isEmpty(),
        onOpenWebView = openVerify,
        modifier = Modifier
            .align(Alignment.TopCenter)
            .padding(top = 56.dp),
    )
    }
}

@Composable
private fun GenreChip(
    genre: String,
    onSearchHere: () -> Unit,
    onSearchEverywhere: () -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    Box {
        Surface(
            onClick = { open = true },
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        ) {
            Text(
                genre,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(
                text = { Text(tr("Search")) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                onClick = {
                    open = false
                    onSearchHere()
                },
            )
            DropdownMenuItem(
                text = { Text(tr("Global search")) },
                leadingIcon = { Icon(Icons.Filled.Public, contentDescription = null) },
                onClick = {
                    open = false
                    onSearchEverywhere()
                },
            )
        }
    }
}

/** A horizontal drag anywhere on the list flips the Chapters | Comments tab:
 *  left reaches Comments, right returns to Chapters. Inner horizontal rows
 *  (genres, characters) keep their own scrolling — a swipe that starts on
 *  them still scrolls them, exactly like every nested-scroll app. */
private fun Modifier.mangaTabSwipe(onLeft: () -> Unit, onRight: () -> Unit): Modifier =
    pointerInput(onLeft, onRight) {
        var total = 0f
        detectHorizontalDragGestures(
            onDragStart = { total = 0f },
            onHorizontalDrag = { _, amount -> total += amount },
            onDragEnd = {
                if (total <= -90f) onLeft()
                else if (total >= 90f) onRight()
            },
        )
    }

/** The external subtitle for [chapter], if the adult DB describes that number. */
private fun chapterHintFor(chapter: MangaChapter, hints: Map<Int, String>): String? {
    if (hints.isEmpty()) return null
    val n = if (chapter.number >= 0f) chapter.number.toInt()
    else Regex("""\d+""").find(chapter.name)?.value?.toIntOrNull() ?: -1
    if (n <= 0) return null
    return hints[n]?.takeIf { it.isNotBlank() }
}

/** "3 months ago" from an AniList epoch-seconds timestamp. */
private fun fmtAgo(sec: Long): String {
    if (sec <= 0L) return ""
    val mins = (System.currentTimeMillis() / 1000L - sec) / 60L
    if (mins < 1L) return "just now"
    if (mins < 60L) return "$mins min ago"
    val hours = mins / 60L
    if (hours < 24L) return "$hours h ago"
    val days = hours / 24L
    if (days < 30L) return "$days d ago"
    val months = days / 30L
    if (months < 12L) return "$months mo ago"
    return "${months / 12L} y ago"
}

/** One character: circular portrait with the name underneath. */
@Composable
private fun CharacterCircle(c: MangaMetadataRepository.MangaCharacter) {
    Column(
        Modifier.width(72.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                c.name.firstOrNull()?.uppercase() ?: "?",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            AsyncImage(
                model = c.imageUrl,
                contentDescription = c.name,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            c.name,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun CommentsTab(
    nav: NavHostController,
    providerId: String,
    title: String,
    threads: List<MangaMetadataRepository.MangaThread>,
    reviews: List<MangaMetadataRepository.MangaReview>,
    anilistId: Int,
    loading: Boolean,
    onThreadsChanged: (List<MangaMetadataRepository.MangaThread>) -> Unit,
    onLoginNeeded: () -> Unit,
) {
    val context = LocalContext.current
    val app = context.applicationContext as HikariApp
    val scope = rememberCoroutineScope()
    var showNew by remember { mutableStateOf(false) }
    var showLogin by remember { mutableStateOf(false) }
    var newTitle by remember { mutableStateOf("") }
    var newBody by remember { mutableStateOf("") }
    var posting by remember { mutableStateOf(false) }
    var postError by remember { mutableStateOf<String?>(null) }

    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = 10.dp, bottom = 8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                tr("Comments"),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            if (anilistId > 0) {
                TextButton(onClick = {
                    newTitle = ""
                    newBody = ""
                    postError = null
                    showNew = true
                }) {
                    Icon(Icons.Filled.Forum, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(tr("New thread"))
                }
            }
        }
        if (loading && threads.isEmpty() && reviews.isEmpty()) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 24.dp),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(Modifier.size(24.dp))
            }
        }
        threads.forEach { t ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable {
                        context.startActivity(
                            Intent(context, WebViewActivity::class.java).apply {
                                putExtra("url", t.url)
                                putExtra("title", t.title)
                                putExtra("providerId", providerId)
                            }
                        )
                    }
                    .padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        t.title,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val sub = listOfNotNull(
                        (if (t.replyCount > 0) tr("%s replies").replace("%s", t.replyCount.toString()) else null),
                        (if (t.viewCount > 0) tr("%s views").replace("%s", t.viewCount.toString()) else null),
                        t.replyUser,
                        fmtAgo(t.repliedAtSec).takeIf { it.isNotBlank() },
                    ).joinToString("  ·  ")
                    if (sub.isNotBlank()) {
                        Text(
                            sub,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                }
            }
        }
        reviews.forEach { r ->
            Column(Modifier.padding(vertical = 10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        r.user,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                    )
                    if (r.rating != null) {
                        Text(
                            r.rating.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (r.createdAt.isNotBlank()) {
                        Text(
                            "  ·  " + r.createdAt,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Text(
                    r.text,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 8,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
        if (!loading && threads.isEmpty() && reviews.isEmpty()) {
            Text(
                if (anilistId > 0) tr("No threads yet — start the first one.")
                else tr("No comments found for this title."),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 16.dp),
            )
        }
    }

    if (showNew) {
        val postAction: () -> Unit = {
            posting = true
            postError = null
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    MangaMetadataRepository.postThread(app, title, newTitle, newBody)
                }
                posting = false
                res.onSuccess {
                    showNew = false
                    android.widget.Toast.makeText(
                        context,
                        I18n.t("Thread posted"),
                        android.widget.Toast.LENGTH_SHORT,
                    ).show()
                    onThreadsChanged(
                        runCatching {
                            withContext(Dispatchers.IO) {
                                MangaMetadataRepository.fetchThreads(app, title)
                            }
                        }.getOrDefault(threads)
                    )
                }.onFailure { e ->
                    if (e.message == "NOT_SIGNED_IN") {
                        showNew = false
                        showLogin = true
                    } else {
                        postError = e.message
                    }
                }
            }
        }
        if (isPremiumUi() || com.hikari.app.ui.theme.isExpressiveUi()) {
            GlassDialog(
                onDismiss = { if (!posting) showNew = false },
                title = tr("New thread"),
            ) {
                OutlinedTextField(
                    value = newTitle,
                    onValueChange = { newTitle = it },
                    label = { Text(tr("Title")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = newBody,
                    onValueChange = { newBody = it },
                    label = { Text(tr("Message")) },
                    minLines = 4,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (!postError.isNullOrBlank()) {
                    Text(
                        postError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
                Spacer(Modifier.height(14.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                ) {
                    PremiumActionPill(
                        label = tr("Cancel"),
                        primary = false,
                        onClick = { if (!posting) showNew = false },
                    )
                    PremiumActionPill(
                        label = if (posting) tr("Posting…") else tr("Post"),
                        primary = true,
                        enabled = !posting && newTitle.isNotBlank() && newBody.isNotBlank(),
                        onClick = postAction,
                    )
                }
            }
        } else {
            AlertDialog(
                onDismissRequest = { if (!posting) showNew = false },
                title = { Text(tr("New thread")) },
                text = {
                    Column {
                        OutlinedTextField(
                            value = newTitle,
                            onValueChange = { newTitle = it },
                            label = { Text(tr("Title")) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = newBody,
                            onValueChange = { newBody = it },
                            label = { Text(tr("Message")) },
                            minLines = 4,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        if (!postError.isNullOrBlank()) {
                            Text(
                                postError.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(top = 8.dp),
                            )
                        }
                    }
                },
                confirmButton = {
                    Button(
                        enabled = !posting && newTitle.isNotBlank() && newBody.isNotBlank(),
                        onClick = postAction,
                    ) {
                        Text(if (posting) tr("Posting…") else tr("Post"))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { if (!posting) showNew = false }) {
                        Text(tr("Cancel"))
                    }
                },
            )
        }
    }

    if (showLogin) {
        if (isPremiumUi() || com.hikari.app.ui.theme.isExpressiveUi()) {
            GlassDialog(
                onDismiss = { showLogin = false },
                title = tr("AniList sign-in needed"),
            ) {
                Text(
                    tr("Posting a comment needs your AniList login — the same one under Settings → Trackers."),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(14.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                ) {
                    PremiumActionPill(label = tr("Cancel"), primary = false, onClick = { showLogin = false })
                    PremiumActionPill(label = tr("Open Settings"), primary = true, onClick = { showLogin = false; onLoginNeeded() })
                }
            }
        } else {
            AlertDialog(
                onDismissRequest = { showLogin = false },
                title = { Text(tr("AniList sign-in needed")) },
                text = { Text(tr("Posting a comment needs your AniList login — the same one under Settings → Trackers.")) },
                confirmButton = {
                    Button(onClick = {
                        showLogin = false
                        onLoginNeeded()
                    }) {
                        Text(tr("Open Settings"))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showLogin = false }) {
                        Text(tr("Cancel"))
                    }
                },
            )
        }
    }
}

/** One chapter: its name, its scanlator/date, where the reader is in it, and its read mark. */
@Composable
private fun ChapterRow(
    chapter: MangaChapter,
    isCurrent: Boolean,
    pageLabel: String?,
    readState: com.hikari.app.manga.MangaChapterRead?,
    hint: String? = null,
    dl: com.hikari.app.manga.DlState = com.hikari.app.manga.DlState(),
    onDownload: () -> Unit = {},
    onClick: () -> Unit,
    /** Manual mark (press-hold menu): true = Completed, false = Reading.
     *  Null hides the menu (callers with nowhere to record). */
    onMarkChapter: ((finished: Boolean) -> Unit)? = null,
) {
    var markOpen by remember { mutableStateOf(false) }
    var markHl by remember { mutableStateOf(-1) }
    val isExprCh = com.hikari.app.ui.theme.isExpressiveUi()
    val premChapter = isPremiumUi() || isExprCh
    val palChapter = if (premChapter && !isExprCh) rememberPremiumPalette() else null
    val chTplCfg = com.hikari.app.customization.HikariCustomStore.config.collectAsState().value
    val chTpl = if (chTplCfg.studioHubEnabled) chTplCfg.mangaUiTemplate
        else com.hikari.app.customization.MangaUiTemplate.CLASSIC
    val chShape = when (chTpl) {
        com.hikari.app.customization.MangaUiTemplate.SHELF_DECK -> RoundedCornerShape(50)
        com.hikari.app.customization.MangaUiTemplate.GLASS_CARDS -> RoundedCornerShape(20.dp)
        com.hikari.app.customization.MangaUiTemplate.COMPACT_INDEX -> RoundedCornerShape(8.dp)
        else -> RoundedCornerShape(14.dp)
    }
    Box(
        Modifier
            .fillMaxWidth()
            .then(
                when {
                    com.hikari.app.tv.TvMode.current() -> Modifier
                        .padding(vertical = 4.dp)
                        .tvObsidianFocus(corner = 16.dp, scaleOnFocus = 1.02f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            if (isCurrent) com.hikari.app.tv.TvObsidian.AccentSoft
                            else com.hikari.app.tv.TvObsidian.SurfaceGlass
                        )
                        .border(
                            1.dp,
                            if (isCurrent) com.hikari.app.tv.TvObsidian.Accent
                            else com.hikari.app.tv.TvObsidian.GlassEdgeStrong,
                            RoundedCornerShape(16.dp),
                        )
                    chTpl == com.hikari.app.customization.MangaUiTemplate.EDITORIAL_MAG -> Modifier.padding(vertical = 1.dp)
                    chTpl == com.hikari.app.customization.MangaUiTemplate.SHELF_DECK -> Modifier
                        .padding(vertical = 3.dp)
                        .clip(chShape)
                        .background(if (isCurrent) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainerHigh)
                        .border(1.dp, if (isCurrent) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.16f), chShape)
                    chTpl == com.hikari.app.customization.MangaUiTemplate.GLASS_CARDS -> Modifier
                        .padding(vertical = 3.dp)
                        .clip(chShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.65f))
                        .border(1.dp, if (isCurrent) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.38f), chShape)
                    chTpl == com.hikari.app.customization.MangaUiTemplate.COMPACT_INDEX -> Modifier
                        .padding(vertical = 1.dp)
                        .clip(chShape)
                        .background(if (isCurrent) MaterialTheme.colorScheme.primary.copy(alpha = 0.10f) else Color.Transparent)
                    isExprCh -> Modifier
                        .scrollReveal(RevealAxis.Vertical)
                        .padding(vertical = 4.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            if (isCurrent) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceContainerLow
                        )
                    premChapter && palChapter != null -> {
                        Modifier
                            .padding(vertical = 3.dp)
                            .clip(chShape)
                            .background(palChapter.cardBrush)
                            .border(1.dp, if (isCurrent) SolidColor(palChapter.accentRim) else palChapter.rimBrush, chShape)
                    }
                    else -> Modifier
                }
            )
    ) {
    Row(
        Modifier
            .fillMaxWidth()
            .chapterMarkGesture(
                onClick = onClick,
                enabled = onMarkChapter != null,
                onHoldOpen = { markHl = -1; markOpen = true },
                onHighlight = { markHl = it },
                onSlidePick = { hl ->
                    if (hl == 0 || hl == 1) {
                        onMarkChapter?.invoke(hl == 0)
                        markOpen = false
                    }
                },
            )
            .padding(horizontal = if (premChapter) 12.dp else 0.dp, vertical = if (premChapter) 11.dp else 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // NEW STRUCTURAL LAYOUT on TV: bold CH index well + status pill.
        if (com.hikari.app.tv.TvMode.current()) {
            Box(
                Modifier
                    .size(width = 44.dp, height = 36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        if (isCurrent) com.hikari.app.tv.TvObsidian.Accent
                        else com.hikari.app.tv.TvObsidian.AccentSoft
                    )
                    .border(
                        1.dp,
                        if (isCurrent) com.hikari.app.tv.TvObsidian.AccentGlow
                        else com.hikari.app.tv.TvObsidian.Accent.copy(alpha = 0.35f),
                        RoundedCornerShape(10.dp),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (readState?.finished == true) "✓" else "CH",
                    color = if (isCurrent) com.hikari.app.tv.TvObsidian.OnAccent
                    else com.hikari.app.tv.TvObsidian.AccentGlow,
                    fontWeight = FontWeight.ExtraBold,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        } else {
            Box(
                Modifier
                    .size(8.dp)
                    .clip(RoundedCornerShape(50))
                    .background(
                        if (isCurrent) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                    )
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                chapter.label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal,
                color = if (isCurrent) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val sub = listOfNotNull(
                hint?.takeIf { it.isNotBlank() },
                chapter.scanlator?.takeIf { it.isNotBlank() },
                fmtDate(chapter.dateUpload),
                pageLabel?.let { tr("page %s").replace("%s", it) },
            ).joinToString("  ·  ")
            if (sub.isNotBlank()) {
                Text(
                    sub,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        // The chapter's own read mark, like the video rows' Watched/Watching
        // pills: finished chapters read Completed, opened ones Reading.
        if (readState != null) {
            Spacer(Modifier.width(8.dp))
            Surface(
                shape = RoundedCornerShape(50),
                color = if (readState.finished)
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
            ) {
                Text(
                    if (readState.finished) tr("Completed") else tr("Reading"),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
        }
        // Offline: per-chapter download state. DONE taps delete the files,
        // RUNNING taps cancel, everything else (tap) downloads.
        Spacer(Modifier.width(4.dp))
        when (dl.status) {
            DlStatus.DONE -> IconButton(
                onClick = onDownload,
                modifier = Modifier.size(36.dp),
            ) {
                Icon(
                    Icons.Filled.Check,
                    contentDescription = tr("Downloaded — tap to delete"),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
            }
            DlStatus.RUNNING, DlStatus.QUEUED -> IconButton(
                onClick = onDownload,
                modifier = Modifier.size(36.dp),
            ) {
                val frac = if (dl.total > 0) (dl.done.toFloat() / dl.total).coerceIn(0f, 1f) else -1f
                if (frac >= 0f) {
                    CircularProgressIndicator(
                        progress = frac,
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                    )
                } else {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                    )
                }
            }
            DlStatus.FAILED -> IconButton(
                onClick = onDownload,
                modifier = Modifier.size(36.dp),
            ) {
                Icon(
                    Icons.Filled.ErrorOutline,
                    contentDescription = dl.error ?: tr("Download failed — tap to retry"),
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(20.dp),
                )
            }
            else -> IconButton(
                onClick = onDownload,
                modifier = Modifier.size(36.dp),
            ) {
                Icon(
                    Icons.Filled.Download,
                    contentDescription = tr("Download chapter"),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
    ChapterMarkMenu(
        expanded = markOpen,
        readState = readState,
        highlight = markHl,
        onPick = { finished ->
            onMarkChapter?.invoke(finished)
            markOpen = false
        },
        onDismiss = { markOpen = false },
    )
    }
}

/** Small Completed / Reading tile for [chapterMarkGesture]: Completed on top,
 *  Reading below (the episode menu's Watched / Watching, for chapters). */
@Composable
private fun ChapterMarkMenu(
    expanded: Boolean,
    readState: com.hikari.app.manga.MangaChapterRead?,
    highlight: Int,
    onPick: (finished: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        val finished = readState?.finished == true
        val started = readState != null && !finished
        val hlDone = highlight == 0
        val hlReading = highlight == 1
        DropdownMenuItem(
            text = {
                Text(
                    tr("Completed"),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (hlDone || finished) FontWeight.Bold else FontWeight.Normal,
                    ),
                    color = if (hlDone || finished) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
            },
            leadingIcon = {
                Icon(
                    Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = if (hlDone || finished) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                )
            },
            trailingIcon = if (finished) {
                { Text("✓", color = MaterialTheme.colorScheme.primary) }
            } else null,
            onClick = { onPick(true) },
        )
        DropdownMenuItem(
            text = {
                Text(
                    tr("Reading"),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (hlReading || started) FontWeight.Bold else FontWeight.Normal,
                    ),
                    color = if (hlReading || started) MaterialTheme.colorScheme.primary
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
                            if (hlReading || started) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            CircleShape,
                        ),
                )
            },
            trailingIcon = if (started) {
                { Text("✓", color = MaterialTheme.colorScheme.primary) }
            } else null,
            onClick = { onPick(false) },
        )
    }
}

/** Gesture modifier for [ChapterMarkMenu]: tap passes through to [onClick],
 *  a 0.5s hold opens the menu, and a continued slide selects on release
 *  (up = Completed, down = Reading). Highlight is -1 until the finger moves;
 *  releasing without a slide keeps the menu open for a tap instead. */
@OptIn(ExperimentalFoundationApi::class)
private fun Modifier.chapterMarkGesture(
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

/** The chapter the reading button opens: the one in progress, else the FIRST in
 *  reading order (chapters arrive oldest-first from the provider). */
private fun readingTarget(chapters: List<MangaChapter>, currentUrl: String?): MangaChapter {
    if (currentUrl != null) {
        chapters.firstOrNull { it.url == currentUrl }?.let { return it }
    }
    return chapters.first()
}

private fun openChapter(
    nav: NavHostController,
    providerId: String,
    mangaUrl: String,
    title: String,
    posterUrl: String,
    chapter: MangaChapter,
) {
    // Novel rows open the text reader; manga rows the image reader (see
    // Routes.readingRoute — every opener uses the same rule).
    val route = Routes.readingRoute(
        providerId = providerId,
        url = mangaUrl,
        chapterUrl = chapter.url,
        title = title,
        posterUrl = posterUrl,
    )
    Routes.safeNavigate(nav, route)
}

/** The library record for this title, as complete as it can be made here. */
private fun recordFor(
    meta: MediaItem?,
    providerId: String,
    mangaUrl: String,
    title: String,
    posterUrl: String,
): MangaRecord {
    val m = meta
    return MangaRecord(
        providerId = providerId,
        providerName = HikariApp.instance.providers.byId(providerId)?.config?.name.orEmpty(),
        url = mangaUrl,
        title = m?.title?.takeIf { it.isNotBlank() } ?: title.ifBlank { mangaUrl },
        description = m?.overview,
        genres = m?.genres.orEmpty(),
        status = m?.let { MangaMark.statusLabel(it) },
        posterUrl = m?.posterUrl?.takeIf { it.isNotBlank() } ?: posterUrl.takeIf { it.isNotBlank() },
    )
}

private fun fmtDate(ms: Long): String {
    if (ms <= 0L) return ""
    return runCatching {
        SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(Date(ms))
    }.getOrDefault("")
}
