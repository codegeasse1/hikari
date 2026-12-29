package com.hikari.app.ui.screens

import com.hikari.app.ui.components.RevealAxis
import com.hikari.app.ui.components.scrollReveal

import com.hikari.app.data.Profiles
import com.hikari.app.tv.tvObsidianFocus
import com.hikari.app.ui.components.LocalHideHelp
import com.hikari.app.i18n.I18n
import com.hikari.app.i18n.tr

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.navigation.NavHostController
import androidx.compose.foundation.focusable
import androidx.compose.foundation.focusGroup
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Tv
import com.hikari.app.ui.AnymexA
import com.hikari.app.ui.HikariTorii
import com.hikari.app.ui.NuvioTriangle
import com.hikari.app.ui.StremioDiamond
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImagePainter
import coil.compose.SubcomposeAsyncImage
import coil.compose.SubcomposeAsyncImageContent
import com.hikari.app.HikariApp
import com.hikari.app.cs3.Cs3MainApiProvider
import com.hikari.app.cs3.Cs3PluginManager
import com.hikari.app.hiki.HikariPluginManager
import com.hikari.app.data.Cs3Repo
import com.hikari.app.data.Cs3RepoPlugin
import com.hikari.app.data.Logs
import com.hikari.app.data.MediaType
import com.hikari.app.data.ProviderConfig
import com.hikari.app.data.ProviderType
import com.hikari.app.data.RepoKind
import com.hikari.app.data.RepoLoadState
import com.hikari.app.data.RepoProvenance
import com.hikari.app.data.Site
import com.hikari.app.data.SourceUrls
import com.hikari.app.net.Http
import com.hikari.app.net.PromoGuard
import com.hikari.app.providers.ContentProvider
import com.hikari.app.providers.ProviderManager
import com.hikari.app.ui.FlagIcon
import com.hikari.app.ui.ProviderFlags
import com.hikari.app.ui.ProviderPack
import com.hikari.app.ui.ProviderPacks
import com.hikari.app.ui.SourceLangs
import com.hikari.app.ui.components.EmptyState
import com.hikari.app.ui.components.GlassCard
import com.hikari.app.ui.components.GlassDialog
import com.hikari.app.ui.components.GlassSearchField
import com.hikari.app.ui.components.SettingsThemeTile
import com.hikari.app.ui.premium.PremiumActionPill
import com.hikari.app.ui.premium.PremiumBentoCard
import com.hikari.app.ui.premium.PremiumIconPill
import com.hikari.app.ui.premium.PremiumReveal
import com.hikari.app.ui.premium.PremiumSectionHeader
import com.hikari.app.ui.premium.PremiumSegmentedBar
import com.hikari.app.ui.premium.PremiumSubPageHeader
import com.hikari.app.ui.premium.isPremiumUi
import com.hikari.app.ui.premium.premiumStagger
import com.hikari.app.ui.premium.rememberPremiumPalette
import com.hikari.app.ui.components.AniyomiSettingsDialog
import com.hikari.app.ui.components.AnymexSettingsDialog
import com.hikari.app.ui.components.IptvInfoDialog
import com.hikari.app.ui.components.NuvioSettingsDialog
import com.hikari.app.ui.components.ProviderInfoDialog
import com.hikari.app.ui.components.ProviderSettingsDialog
import com.hikari.app.ui.components.SkyStreamSettingsDialog
import com.hikari.app.ui.components.SoraSettingsDialog
import com.hikari.app.ui.components.StremioAddonInfoDialog
import com.hikari.app.ui.components.VegaSettingsDialog
import com.hikari.app.ui.navigation.LocalTaskbarInset
import com.hikari.app.ui.navigation.Routes
import com.hikari.app.ui.openUrl
import com.hikari.app.ui.rememberNsfwEnabled
import com.hikari.app.ui.theme.rememberGlassTokens
import com.hikari.app.web.WebViewActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import com.hikari.app.tv.tvPress
import com.hikari.app.tv.tvToggle
import com.hikari.app.tv.tvTextFieldKeys

/**
 * One probe outcome for the Test buttons: [testing] while the probe runs,
 * then the line the row shows ([ok] picks its colour).
 */
data class ProviderTest(val testing: Boolean, val text: String, val ok: Boolean)

class ExtensionsViewModel(app: Application) : AndroidViewModel(app) {
    companion object {
        private val kindAttempts = java.util.concurrent.ConcurrentHashMap<String, Long>()
    }

    private val store = (app as HikariApp).store
    private val manager = (app as HikariApp).providers

    val providers: StateFlow<List<ContentProvider>> = manager.providers
    val repos = MutableStateFlow<List<Cs3Repo>>(emptyList())
    val pluginsByRepo = MutableStateFlow<Map<String, List<Cs3RepoPlugin>>>(emptyMap())
    val installedUrls = MutableStateFlow<Set<String>>(emptySet())
    /** Source URLs of installed extensions whose published `fileHash` no
     *  longer matches the file on disk — i.e. the repo has a newer build.
     *  Filled by [checkUpdates], shown as an Update button on the row. */
    val outdatedUrls = MutableStateFlow<Set<String>>(emptySet())
    val repoState = MutableStateFlow<Map<String, RepoLoadState>>(emptyMap())
    /** Repo URLs that turned out to be "bundle" repos (the Mega repo and
     *  friends): they hold no plugins of their own, they only list other
     *  repos, which get imported into the store. The UI shows a short
     *  explanation instead of a bare "0 plugins". */
    val bundleRepos = MutableStateFlow<Set<String>>(emptySet())
    val sites = MutableStateFlow<List<Site>>(emptyList())

    val langGroups = MutableStateFlow<List<SourceLangs.LangGroup>>(emptyList())

    val installedKinds = MutableStateFlow<Map<String, String>>(emptyMap())

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()
    private val _busyMsg = MutableStateFlow("")
    val busyMsg: StateFlow<String> = _busyMsg.asStateFlow()
    private val _successMsg = MutableStateFlow<String?>(null)
    val successMsg: StateFlow<String?> = _successMsg.asStateFlow()
    private val _errorMsg = MutableStateFlow<String?>(null)
    val errorMsg: StateFlow<String?> = _errorMsg.asStateFlow()

    private var installJob: Job? = null
    private var backgroundGeneration = 0L

    private val _installRunning = MutableStateFlow(false)
    val installRunning: StateFlow<Boolean> = _installRunning.asStateFlow()
    private val _installStopping = MutableStateFlow(false)
    val installStopping: StateFlow<Boolean> = _installStopping.asStateFlow()

    /** Set by [stopBulkInstall]; read at the top of every loop pass. */
    @Volatile
    private var installCancelled = false

    /** The loop generation, so a replaced job's exit cannot clear the flag of
     *  the job that replaced it. */
    private var installGeneration = 0L

    /** Asks the running Install all / Update all to finish the extension it is
     *  on and then stop. Harmless when nothing is running. */
    fun stopBulkInstall() {
        if (!_installRunning.value || installCancelled) return
        installCancelled = true
        _installStopping.value = true
        _busyMsg.value = I18n.t("Stopping after the current extension…")
    }

    /** Repos whose plugin list is being fetched right now — guards the window
     *  between a load starting and `repoState` reporting it as loading. */
    private val reposLoading = mutableSetOf<String>()

    /** How long a burst of refresh requests settles for. Short enough that the
     *  list moves under the user's eyes, long enough that a 249-entry
     *  install-all run rebuilds a few times rather than 249. */
    private val REFRESH_QUIET_MS = 500L

    private val refreshTicks = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    private val UPDATE_QUIET_MS = 600L

    private val updateTicks = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    /** Asks for a coalesced update check + 18+ pass (see [UPDATE_QUIET_MS]). */
    fun requestUpdateCheck() {
        updateTicks.tryEmit(Unit)
    }

    init {
        viewModelScope.launch {
            refreshTicks.collectLatest {
                delay(REFRESH_QUIET_MS)
                refreshProvidersNow()
            }
        }
        viewModelScope.launch {
            updateTicks.collectLatest {
                delay(UPDATE_QUIET_MS)
                adoptAdultFlags()
                checkUpdates()
            }
        }
        // Background grouping (see [langGroups]/[installedKinds]): one pass
        // per provider change, off the main thread, shared by every page.
        viewModelScope.launch {
            manager.providers.collectLatest { list ->
                val groups = withContext(Dispatchers.Default) {
                    runCatching { SourceLangs.groupsOf(list) }.getOrDefault(emptyList())
                }
                langGroups.value = groups
                val kinds = withContext(Dispatchers.Default) {
                    runCatching {
                        list.mapNotNull { p ->
                            val id = p.config.id
                            val pkg = when {
                                com.hikari.app.manga.MangaExtensionManager.isMangaProviderId(id) ->
                                    com.hikari.app.manga.MangaExtensionManager.packageOf(p.config) to "manga"
                                id.startsWith("aniyomi|") ->
                                    com.hikari.app.aniyomi.AniyomiExtensionManager.packageOf(p.config) to "anime"
                                else -> null
                            }
                            pkg
                        }.toMap()
                    }.getOrDefault(emptyMap())
                }
                installedKinds.value = kinds
            }
        }
    }

    /** Ask for the provider list to be rebuilt (see [refreshTicks]). Never
     *  suspends and never blocks: it is called from inside install paths that
     *  are already holding a download open. */
    fun requestRefresh() {
        if (_installRunning.value) return
        refreshTicks.tryEmit(Unit)
    }

    /** Rebuild + re-read, now. Used by the burst paths that must be settled
     *  before they report success (see [installAllPlugins]). */
    suspend fun refreshProvidersNow() {
        runCatching { manager.refresh() }
        reloadInstalled()
    }

    /** True when the last [addRepo] hit a repo that was already in the list
     *  (same repo, possibly a different URL spelling) — the dialog says so
     *  instead of claiming it was added a second time. */
    var duplicateRepoAdd: Boolean = false
        private set

    private inline fun <T> cancellableCatching(block: () -> T): Result<T> =
        try {
            Result.success(block())
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (t: Throwable) {
            Result.failure(t)
        }

    /** Runs [block] on the ViewModel scope so tab switches never cancel it,
     *  and shows the busy indicator while it runs. Only the most recent task
     *  may clear the busy flag when it finishes — an older task that is
     *  superseded must not turn the spinner off while a newer one still runs. */
    private fun startBackground(block: suspend () -> Unit): Job {
        // Extension installs/updates are long downloads+dex loads; register
        // them so a background trip doesn't freeze the process mid-install
        // (see [com.hikari.app.work.BackgroundWork]).
        // Holder first: the token's cancel callback has to reach the job, and the
        // job cannot exist before the token does (see BackgroundWork.cancelAll).
        var jobHolder: Job? = null
        val work = com.hikari.app.work.BackgroundWork.begin("Updating extensions") {
            jobHolder?.cancel()
        }
        val job = viewModelScope.launch {
            val gen = ++backgroundGeneration
            _busy.value = true
            try {
                block()
            } finally {
                if (backgroundGeneration == gen) _busy.value = false
            }
        }
        jobHolder = job
        job.invokeOnCompletion { com.hikari.app.work.BackgroundWork.end(work) }
        return job
    }

    fun setSuccess(msg: String) {
        _successMsg.value = msg
        _errorMsg.value = null
    }

    fun setError(msg: String?) {
        _errorMsg.value = msg
        _successMsg.value = null
    }

    fun clearStatus() {
        _successMsg.value = null
        _errorMsg.value = null
    }

    fun runInstall(
        what: String,
        success: (Int) -> String = { n -> "Installed ($n provider${if (n == 1) "" else "s"})" },
        onSuccess: (Int) -> Unit = {},
        action: suspend () -> Result<Int>,
    ) {
        installJob?.cancel()
        installJob = startBackground {
            _busyMsg.value = what
            clearStatus()
            try {
                val r = withTimeoutOrNull(20_000) { action() }
                    ?: Result.failure(
                        Exception("Installation took too long (over 20 seconds) — please tap Install again")
                    )
                r.onSuccess { n ->
                    onSuccess(n)
                    setSuccess(success(n))
                }
                r.onFailure { setError(it.message ?: "Installation failed") }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                setError(e.message ?: "Installation failed")
            }
        }
    }

    /** Generic background task with the same VM-scope survival guarantees as
     *  installs (add repo/addon/scraper/site, …). */
    fun <T> runTask(
        what: String,
        action: suspend () -> Result<T>,
        onSuccess: (T) -> Unit = {},
        successMsg: String? = null,
    ) {
        startBackground {
            _busyMsg.value = what
            clearStatus()
            try {
                val r = cancellableCatching { action() }.getOrElse { Result.failure(it) }
                r.onSuccess { v ->
                    onSuccess(v)
                    if (successMsg != null) setSuccess(successMsg)
                }
                r.onFailure { setError(it.message ?: "Failed") }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            }
        }
    }

    /** Uninstall / removal task (unit-returning, may throw). */
    fun runUninstall(what: String, successMsg: String, action: suspend () -> Unit) {
        startBackground {
            _busyMsg.value = what
            clearStatus()
            try {
                cancellableCatching { action() }
                    .onSuccess {
                        setSuccess(successMsg)
                        requestRefresh()
                    }
                    .onFailure { setError(it.message ?: "Failed") }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            }
        }
    }

    fun runUninstallCounted(what: String, successMsg: (Int) -> String, action: suspend () -> Int) {
        startBackground {
            _busyMsg.value = what
            clearStatus()
            try {
                cancellableCatching { action() }
                    .onSuccess { n ->
                        if (n > 0) {
                            setSuccess(successMsg(n))
                            requestRefresh()
                        }
                        else setError("Nothing to uninstall — that extension isn't installed any more.")
                    }
                    .onFailure { setError(it.message ?: "Failed") }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            }
        }
    }

    val testStatus = MutableStateFlow<Map<String, ProviderTest>>(emptyMap())
    private val testGate = Semaphore(3)
    private fun setTest(key: String, v: ProviderTest) {
        testStatus.value = testStatus.value + (key to v)
    }

    fun testInstalled(providerId: String) {
        val key = "inst::$providerId"
        if (testStatus.value[key]?.testing == true) return
        setTest(key, ProviderTest(testing = true, text = "Testing…", ok = false))
        viewModelScope.launch(Dispatchers.IO) {
            val p = manager.providers.value.firstOrNull { it.config.id == providerId }
            if (p == null) {
                setTest(key, ProviderTest(false, "Not installed any more.", false))
                return@launch
            }
            testGate.acquire()
            try {
                setTest(key, probeProvider(p))
            } finally {
                testGate.release()
            }
        }
    }

    private suspend fun probeProvider(p: ContentProvider): ProviderTest {
        val started = System.currentTimeMillis()
        fun verdict(text: String, ok: Boolean) = ProviderTest(false, text, ok)
        return try {
            val cats = withTimeoutOrNull(15_000) { p.catalogs() }.orEmpty()
            if (cats.isEmpty()) {
                // Catalogue-less engines (Sora sources publish search, not
                // shelves): prove the source works with a live search instead.
                if (p.config.type == ProviderType.SORA || p.config.type == ProviderType.ANYMEX || p.config.type == ProviderType.ANYMEX_MANGA) {
                    val hits = withTimeoutOrNull(30_000) { p.search("One Piece", 1) }.orEmpty()
                    return if (hits.isNotEmpty()) verdict(
                        "Working — " + hits.size + " titles for “One Piece”.", true
                    )
                    else verdict("Search answered nothing — check the source.", false)
                }
                val subOnly = p.config.type == ProviderType.STREMIO &&
                    runCatching { (p as com.hikari.app.providers.StremioAddon).isSubtitleOnly() }
                        .getOrDefault(false)
                if (subOnly) return verdict(
                    "Subtitle addon — it answers inside the player, not here.", true
                )
                return verdict("No catalogues to read — check its site.", false)
            }
            // Same pipeline as the universal-scraper test: catalogue →
            // sample search → details → episodes → streams/pages, so a
            // source that lists titles but cannot play them reads as broken.
            val first = cats.first()
            val items = withTimeoutOrNull(20_000) { p.getCatalog(first, 1) }.orEmpty()
            if (items.isEmpty()) {
                return verdict("Opened “" + first.name + "” but it came back empty.", false)
            }
            val firstItem = items.first()
            val query = firstItem.title.split(" ").filter { it.length > 2 }.take(2)
                .joinToString(" ").ifBlank { firstItem.title.take(12) }
            val hits = withTimeoutOrNull(20_000) { p.search(query, 1) }.orEmpty()
            val meta = withTimeoutOrNull(20_000) { p.getMeta(firstItem) } ?: firstItem
            val detailsOk = meta.title.isNotBlank()
            val eps = runCatching { withTimeoutOrNull(20_000) { p.getEpisodes(meta) } }.getOrNull()
            val ep = eps?.firstOrNull()
            val playable = runCatching { withTimeoutOrNull(30_000) { p.getStreams(meta, ep) } }.getOrNull().orEmpty()
            val secs = (System.currentTimeMillis() - started) / 1000.0
            verdict(
                "Working — " + items.size + " titles in “" + first.name + "”. " +
                    "Search “" + query + "”: " + hits.size + ". " +
                    "Details " + (if (detailsOk) "OK" else "empty") + " (" + (eps?.size ?: 0) + " episodes). " +
                    "Playable: " + playable.size + " (" + "%.1fs".format(secs) + ").",
                true,
            )
        } catch (t: Throwable) {
            if (t is kotlinx.coroutines.CancellationException) throw t
            ProviderTest(false, (t.message ?: "Failed").take(160), false)
        }
    }

    fun testDownload(p: Cs3RepoPlugin) {
        val key = "repo::" + p.url
        if (testStatus.value[key]?.testing == true) return
        setTest(key, ProviderTest(testing = true, text = "Downloading…", ok = false))
        viewModelScope.launch(Dispatchers.IO) {
            testGate.acquire()
            try {
                val bytes = withTimeoutOrNull(30_000) {
                    Http.fetchBytesCancellable(p.url, mapOf("User-Agent" to Http.NUVIO_UA))
                }
                if (bytes == null || bytes.isEmpty()) {
                    setTest(key, ProviderTest(false, "Download failed — host not answering.", false))
                    return@launch
                }
                val hash = p.fileHash
                if (hash != null && hash.startsWith("sha256-")) {
                    val expected = hash.removePrefix("sha256-").lowercase()
                    val actual = sha256Hex(bytes)
                    if (actual != expected) {
                        setTest(key, ProviderTest(false, "Checksum mismatch — file corrupted.", false))
                        return@launch
                    }
                }
                val mb = bytes.size / 1048576.0
                val size = if (mb >= 1) "%.1f MB".format(mb) else (bytes.size / 1024).toString() + " KB"
                val verdict = validateListingBytes(p.url, bytes)
                if (verdict != null) {
                    setTest(key, ProviderTest(false, verdict, false))
                    return@launch
                }
                val deep = probeListingSource(p.url, bytes, size)
                setTest(key, ProviderTest(false, deep.first, deep.second))
            } catch (t: Throwable) {
                if (t is kotlinx.coroutines.CancellationException) throw t
                setTest(key, ProviderTest(false, (t.message ?: "Failed").take(160), false))
            } finally {
                testGate.release()
            }
        }
    }

    private suspend fun probeListingSource(url: String, bytes: ByteArray, size: String): Pair<String, Boolean> {
        val u = url.trim()
        if (!u.endsWith(".js", true)) {
            return ("Working — valid source (" + size + ").") to true
        }
        val src = runCatching { String(bytes, Charsets.UTF_8) }.getOrNull().orEmpty()
        if (src.isBlank()) return ("Downloaded file is empty.") to false
        val ctx = HikariApp.instance
        if (looksAnymexScript(src)) {
            val info = runCatching {
                kotlinx.coroutines.withTimeoutOrNull(25_000) {
                    com.hikari.app.anymex.AnymexRuntime.inspect(ctx, src)
                }
            }.getOrNull()
            if (info != null && info.ok) {
                return ("Working — valid Anymex " + (if (info.isManga) "manga" else "anime") +
                    " extension (" + size + ").") to true
            }
            return ("File downloaded but the Anymex extension would not load.") to false
        }
        val soraVerdict = runCatching {
            kotlinx.coroutines.withTimeoutOrNull(25_000) {
                com.hikari.app.sora.SoraRuntime.validate(ctx, src)
            }
        }.getOrNull()
        if (soraVerdict != null && soraVerdict.startsWith("OK")) {
            val hits = runCatching {
                val tmp = java.io.File(ctx.cacheDir, "probe-" + (url.hashCode().toString().replace('-', 'n')) + ".js")
                tmp.writeText(src)
                val raw = kotlinx.coroutines.withTimeoutOrNull(45_000) {
                    com.hikari.app.sora.SoraRuntime.search(tmp, "probe", "One Piece")
                }
                runCatching { tmp.delete() }
                raw
            }.getOrNull()
            val count = runCatching {
                val a = org.json.JSONArray(hits ?: "[]")
                a.length()
            }.getOrDefault(-1)
            return if (count > 0) {
                ("Working — " + count + " titles for \u201cOne Piece\u201d (" + size + ").") to true
            } else {
                ("Valid Sora source (" + size + ") — search answered nothing." ) to false
            }
        }
        if (soraVerdict != null && soraVerdict.startsWith("ERR:")) {
            return ("Script failed to load: " + soraVerdict.removePrefix("ERR:").take(120)) to false
        }
        // CloudStream source: load it for real and run the same probe a
        // stable pipeline answers with (catalogue → search → details →
        // streams) instead of stopping at "file looks valid".
        val tmp = java.io.File(ctx.cacheDir, "probe-" + (url.hashCode().toString().replace('-', 'n')) + ".js")
        return try {
            tmp.writeText(src)
            val parsed = kotlinx.coroutines.withTimeoutOrNull(30_000) {
                com.hikari.app.cs3.Cs3PluginManager.apisFor(ctx, tmp)
            }.orEmpty()
            if (parsed.isEmpty()) {
                ("File downloaded but the source would not load.") to false
            } else {
                val tempProvider = com.hikari.app.cs3.Cs3MainApiProvider(
                    com.hikari.app.data.ProviderConfig(
                        id = "cs3|probe|0",
                        name = "Probe",
                        type = ProviderType.CS3,
                        url = tmp.absolutePath,
                    )
                )
                val res = kotlinx.coroutines.withTimeoutOrNull(90_000) { probeProvider(tempProvider) }
                if (res != null) {
                    ("Working — " + res.text + " (" + size + ").") to res.ok
                } else {
                    ("Source loaded but did not answer in time.") to false
                }
            }
        } catch (t: Throwable) {
            if (t is kotlinx.coroutines.CancellationException) throw t
            ("File downloaded but the source would not load: " + (t.message ?: "failed").take(120)) to false
        } finally {
            runCatching { tmp.delete() }
        }
    }

    private fun looksAnymexScript(src: String): Boolean =
        src.contains("DefaultExtension") && src.contains("MProvider")

    private fun validateListingBytes(url: String, bytes: ByteArray): String? {
        val u = url.trim()
        return try {
            when {
                u.endsWith(".js", true) -> {
                    val src = runCatching { String(bytes, Charsets.UTF_8) }.getOrNull().orEmpty()
                    if (src.isBlank()) return "Downloaded file is empty."
                    if (url.contains("anymex", true) || url.contains("mangayomi", true)) {
                        if (!src.contains("DefaultExtension") || !src.contains("MProvider"))
                            return "File downloaded but it is not an Anymex extension."
                    } else if (!src.contains("searchResults") && !src.contains("extractStreamUrl") &&
                        !src.contains("MProvider") && !src.contains("DefaultExtension")
                    ) {
                        return "File downloaded but it has no source entry points."
                    }
                    null
                }
                u.endsWith(".apk", true) || u.endsWith(".ext", true) -> {
                    if (bytes.size < 4) return "Downloaded file is empty."
                    val zipMagic = bytes[0] == 0x50.toByte() && bytes[1] == 0x4B.toByte()
                    if (!zipMagic) return "File downloaded but it is not a valid extension package."
                    null
                }
                u.endsWith(".zip", true) -> {
                    if (bytes.size < 4) return "Downloaded file is empty."
                    val zipMagic = bytes[0] == 0x50.toByte() && bytes[1] == 0x4B.toByte()
                    if (!zipMagic) return "File downloaded but it is not a valid archive."
                    null
                }
                else -> {
                    val text = runCatching { String(bytes, Charsets.UTF_8) }.getOrNull().orEmpty()
                    if (text.isBlank()) return "Downloaded file is empty."
                    val trimmed = text.trimStart()
                    if (!trimmed.startsWith("{") && !trimmed.startsWith("[")) return "File downloaded but it is not JSON."
                    null
                }
            }
        } catch (t: Throwable) {
            if (t is kotlinx.coroutines.CancellationException) throw t
            "Downloaded but could not verify: " + (t.message ?: "error").take(80)
        }
    }

    /** Probes every installed provider whose source belongs to this repo's listings. */
    fun testRepoInstalled(repoPlugins: List<Cs3RepoPlugin>) {
        val wanted = repoPlugins.flatMap { SourceUrls.matchKeys(it.url) }.toSet()
        if (wanted.isEmpty()) return
        val ids = manager.providers.value.mapNotNull { p ->
            val extra = p.config.extra ?: return@mapNotNull null
            val source = if (p.config.type == ProviderType.HIKARI) extra.substringBeforeLast('|') else extra
            if (SourceUrls.matchKeys(source).any { it in wanted }) p.config.id else null
        }.distinct()
        ids.forEach { testInstalled(it) }
    }

    /** Refreshes a repo's plugin list in the VM scope (survives tab switches —
     *  the old screen-scope launch died with the screen and left the repo
     *  stuck on "Loading plugins…" forever). */
    fun refreshRepo(repo: Cs3Repo) {
        viewModelScope.launch { refreshRepoPlugins(repo) }
    }

    fun loadReposIfNeeded() {
        viewModelScope.launch {
            val pending = repos.value.filter { repo ->
                pluginsByRepo.value[repo.url] == null &&
                    repoState.value[repo.url]?.loading != true &&
                    repo.url !in reposLoading
            }
            if (pending.isEmpty()) return@launch
            val gate = Semaphore(4)
            kotlinx.coroutines.coroutineScope {
                for (repo in pending) {
                    reposLoading.add(repo.url)
                    launch {
                        try {
                            gate.withPermit { refreshRepoPlugins(repo) }
                        } finally {
                            reposLoading.remove(repo.url)
                        }
                    }
                }
            }
        }
    }

    init {
        viewModelScope.launch {
            manager.refresh()
            repos.value = store.repos()
            sites.value = store.sites()
            reloadInstalled()
            loadReposIfNeeded()
            // Re-sync universal sites on open so sites added before manga
            // detection existed get (re)classified without reopening the
            // universal manager.
            runCatching { syncUniversalProviders() }
        }
        viewModelScope.launch {
            store.reposFlow().collect { list ->
                repos.value = list
                // And load the plugin lists for any repo that arrived this way
                // (idempotent — already-loaded/loading repos are skipped).
                loadReposIfNeeded()
            }
        }
    }

    suspend fun addSite(name: String, url: String) {
        store.addSite(Site(name.ifBlank { url }, url))
        sites.value = store.sites()
    }

    suspend fun removeSite(url: String) {
        store.removeSite(url)
        sites.value = store.sites()
    }


    /** Bumped whenever a playlist's channel count or failure text changes, so
     *  open screens recompose and show the new count. */
    val iptvTick = MutableStateFlow(0)

    /** Copies a picked playlist file into the app's own storage (a SAF Uri is
     *  not readable after a restart, and a playlist the user chose should keep
     *  working). Calls [onPicked] with a display name and the stored path. */
    fun pickIptvFile(uri: Uri, onPicked: (String, String) -> Unit) {
        viewModelScope.launch {
            val picked = withContext(Dispatchers.IO) {
                runCatching {
                    val ctx = getApplication<Application>()
                    val raw = queryDisplayName(uri) ?: uri.lastPathSegment?.substringAfterLast('/')
                    val name = raw?.trim().orEmpty().ifBlank { "playlist.m3u" }
                    val safe = name.replace(Regex("[^A-Za-z0-9._ -]"), "_").takeLast(80)
                    val dir = File(ctx.filesDir, "iptv").apply { mkdirs() }
                    val file = File(dir, safe)
                    ctx.contentResolver.openInputStream(uri)?.use { input ->
                        file.outputStream().use { out -> input.copyTo(out) }
                    } ?: throw Exception("Could not read that file")
                    if (file.length() == 0L) throw Exception("That file is empty")
                    name to file.absolutePath
                }.getOrElse {
                    setError(it.message ?: "Could not read that file")
                    null
                }
            }
            if (picked != null) onPicked(picked.first, picked.second)
        }
    }

    private fun queryDisplayName(uri: Uri): String? = runCatching {
        getApplication<Application>().contentResolver
            .query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
    }.getOrNull()

    suspend fun addIptvPlaylist(
        link: String,
        localPath: String?,
        name: String,
    ): Result<Int> = withContext(Dispatchers.IO) {
        val url = when {
            !localPath.isNullOrBlank() -> localPath
            else -> link.trim().let {
                if (it.startsWith("http://") || it.startsWith("https://")) it
                else if (it.isBlank()) "" else "https://$it"
            }
        }
        if (url.isBlank()) {
            return@withContext Result.failure(
                Exception("Paste an M3U/M3U8 link, or pick a playlist file"),
            )
        }
        if (localPath.isNullOrBlank() && com.hikari.app.data.NetworkStream.isDirectMediaLink(url)) {
            return@withContext Result.failure(
                Exception("That looks like a single video link, not a playlist — add it from the IPTV tab with Network stream instead"),
            )
        }
        val count = com.hikari.app.providers.IptvProvider.preview(url).getOrElse {
            return@withContext Result.failure(
                Exception(it.message ?: "Could not read that playlist"),
            )
        }
        val display = name.trim().ifBlank {
            if (url.startsWith("http")) {
                url.substringAfter("://").substringBefore('/').ifBlank { "IPTV" }
            } else {
                File(url).name.substringBeforeLast('.').ifBlank { "IPTV" }
            }
        }
        val id = "iptv|" + url.hashCode()
        store.addProvider(
            ProviderConfig(
                id = id,
                name = display,
                type = ProviderType.IPTV,
                url = url,
            )
        )
        requestRefresh()
        warmIptv()
        Result.success(count)
    }

    fun warmIptv() {
        viewModelScope.launch {
            val iptv = manager.providers.value.filter { it.config.type == ProviderType.IPTV }
            if (iptv.isEmpty()) return@launch
            withContext(Dispatchers.IO) {
                iptv.chunked(3).forEach { chunk ->
                    coroutineScope {
                        chunk.forEach { p ->
                            launch {
                                runCatching {
                                    (p as? com.hikari.app.providers.IptvProvider)?.channels()
                                }
                            }
                        }
                    }
                }
            }
            iptvTick.value = iptvTick.value + 1
        }
    }

    /** Re-reads one playlist on demand (the IPTV info dialog's Refresh). */
    fun refreshIptv(id: String) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                val p = manager.providers.value.firstOrNull { it.config.id == id }
                    as? com.hikari.app.providers.IptvProvider ?: return@withContext
                p.invalidate()
                val n = runCatching { p.channels(force = true) }.getOrDefault(emptyList()).size
                if (n > 0) setSuccess("Read $n channels from ${p.displayName}")
            }
            iptvTick.value = iptvTick.value + 1
        }
    }

    suspend fun addStremio(url: String): Result<String> = withContext(Dispatchers.IO) {
        var clean = url.trim().trimEnd('/')
        if (!clean.startsWith("http://") && !clean.startsWith("https://")) {
            clean = "https://$clean"
        }
        if (clean.length < 10 || !clean.contains(".")) {
            return@withContext Result.failure(Exception("That doesn't look like a URL"))
        }
        val manifestUrl = if (clean.lowercase().endsWith("/manifest.json")) clean
        else "$clean/manifest.json"
        val text = listOf(manifestUrl, manifestUrl.replaceFirst("https://", "http://"))
            .firstNotNullOfOrNull { Http.getString(it) }
            ?: return@withContext Result.failure(
                Exception("Could not fetch $manifestUrl — check the address or try again")
            )
        val manifest = runCatching { JSONObject(text) }.getOrElse {
            return@withContext Result.failure(
                Exception("Not a Stremio addon — the response from $manifestUrl isn't JSON: ${text.take(80)}")
            )
        }
        val name = manifest.optString("name").ifBlank {
            clean.removePrefix("https://").removePrefix("http://")
        }
        val iconUrl = manifest.optString("icon").ifBlank { null }
        // The id is derived from the addon's BASE url (see
        // StremioAddon.providerIdFor), so the same addon pasted as
        // "https://host", "https://host/" or "https://host/manifest.json" — or
        // already installed by Hikari's first-run seeding — is ONE row rather
        // than three.
        val id = com.hikari.app.providers.StremioAddon.providerIdFor(clean)
        com.hikari.app.providers.StremioAddon.noteConfiguration(id, manifest, clean)
        store.addProvider(ProviderConfig(id, name, ProviderType.STREMIO, clean, iconUrl = iconUrl))
        manager.refresh()
        Result.success(name)
    }

    suspend fun addUniversal(json: String): Result<String> = withContext(Dispatchers.IO) {
        val obj = runCatching { JSONObject(json) }.getOrElse {
            return@withContext Result.failure(Exception("Invalid JSON: ${it.message}"))
        }
        val name = obj.optString("name").ifBlank {
            return@withContext Result.failure(Exception("Config needs a \"name\""))
        }
        val base = obj.optString("baseUrl").ifBlank {
            return@withContext Result.failure(Exception("Config needs a \"baseUrl\""))
        }
        val id = "uni|" + (base.hashCode().toLong().let { if (it < 0) -it else it })
        store.addProvider(ProviderConfig(id, name, ProviderType.UNIVERSAL, base, extra = json))
        manager.refresh()
        Result.success(name)
    }

    suspend fun addOrUpdateAutoSite(
        rawUrl: String,
        customName: String,
        renderWebView: Boolean,
        editingId: String? = null,
        universalSiteJson: String? = null,
        enabled: Boolean? = null,
        kind: String? = null,
    ): Result<String> = withContext(Dispatchers.IO) {
        val trimmed = rawUrl.trim()
        if (trimmed.isBlank()) {
            return@withContext Result.failure(Exception("Website URL cannot be blank"))
        }
        val normalized = if (trimmed.startsWith("http://", true) || trimmed.startsWith("https://", true)) {
            trimmed
        } else {
            "https://$trimmed"
        }
        val uri = runCatching { java.net.URI(normalized) }.getOrNull()
        val host = uri?.host?.trim()?.lowercase()?.removePrefix("www.").orEmpty()
        if (host.isBlank() || !host.contains('.')) {
            return@withContext Result.failure(Exception("Enter a valid website URL (e.g. https://example.com)"))
        }
        val cleanBase = normalized.trimEnd('/')
        val name = customName.trim().ifBlank { host }
        val resolvedKind = when (kind?.trim()?.lowercase()) {
            "manga" -> "manga"
            "novel" -> "novel"
            "video" -> "video"
            else -> editingId?.let { id -> store.providers().firstOrNull { it.id == id } }
                ?.let {
                    val raw = com.hikari.app.data.CloneHosts.effectiveExtra(it).orEmpty()
                    val saved = runCatching { org.json.JSONObject(raw).optString("uKind") }.getOrDefault("").trim().lowercase()
                    if (saved == "video" || saved == "manga" || saved == "novel") saved
                    else com.hikari.app.providers.UniversalScraper.universalKind(it)
                }
                ?.takeIf { it.isNotBlank() }
                ?: com.hikari.app.providers.UniversalScraper.inferredKindOf(cleanBase, name)
        }
        val json = org.json.JSONObject().apply {
            put("autoSite", true)
            put("name", name)
            put("baseUrl", cleanBase)
            put("renderHome", renderWebView)
            if (!universalSiteJson.isNullOrBlank()) {
                runCatching { put("uSite", org.json.JSONObject(universalSiteJson)) }
            }
            if (resolvedKind.isNotBlank()) put("uKind", resolvedKind)
        }.toString()
        val hash = cleanBase.hashCode().toLong().let { if (it < 0) -it else it }
        val newId = "uni|auto|$hash"
        val existing = editingId?.let { id -> store.providers().firstOrNull { it.id == id } }
        if (editingId != null && editingId != newId) {
            store.removeProvider(editingId)
        }
        store.addProvider(
            ProviderConfig(
                id = newId,
                name = name,
                type = ProviderType.UNIVERSAL,
                url = cleanBase,
                enabled = enabled ?: existing?.enabled ?: true,
                extra = json,
            )
        )
        manager.refresh()
        Result.success(name)
    }

    /** Mirrors the universal-scraper store into Hikari auto-site providers:
     *  every stored universal site becomes (or updates) an auto extension
     *  carrying its learned site record, and auto sites that were synced
     *  before but removed from the store are deleted. Plain auto sites
     *  (added by URL only, no learned record) are left untouched. */
    /** Manga/novel detection for universal sites (cached in the provider's
     *  uKind extra after the first sync): reads like manga when title pages
     *  expose chapter links whose pages are image galleries, like a novel
     *  when chapter pages are text. Everything else is video (""). */
    private suspend fun fetchKindHtml(
        url: String,
        site: com.hikari.app.universal.UniversalScraperSite,
    ): String {
        var html = runCatching {
            com.hikari.app.universal.UniversalDeps.webViewSniffer.renderDomHtml(
                targetUrl = url,
                referer = site.baseUrl,
                customHeaders = site.customHeaders,
                timeoutMs = 9_000L,
            )?.html
        }.getOrNull().orEmpty()
        if (html.isBlank()) {
            html = runCatching { com.hikari.app.net.Http.getString(url) }.getOrNull().orEmpty()
        }
        return html
    }

    private suspend fun classifyKindFromChapterHtml(
        chapterUrl: String,
        site: com.hikari.app.universal.UniversalScraperSite,
        html: String,
    ): String {
        val body = if (html.isNotBlank()) html else fetchKindHtml(chapterUrl, site)
        if (body.isBlank()) return "manga"
        val doc = runCatching { org.jsoup.Jsoup.parse(body, chapterUrl) }.getOrNull() ?: return "manga"
        doc.select("script, style, noscript").remove()
        val imgCount = doc.select("img[src]").count { el ->
            val u = el.attr("abs:src").lowercase()
            (u.contains(".jpg") || u.contains(".jpeg") || u.contains(".png") ||
                u.contains(".webp") || u.contains(".avif")) &&
                !u.contains("logo") && !u.contains("avatar")
        }
        if (imgCount >= 3) return "manga"
        val longParas = doc.select("p").count { it.text().trim().length >= 80 }
        return if (longParas >= 10) "novel" else "manga"
    }

    private suspend fun detectUniversalKind(
        site: com.hikari.app.universal.UniversalScraperSite,
        existing: com.hikari.app.data.ProviderConfig?,
    ): String {
        // 1) Explicit user choice on the site record ALWAYS wins in 0ms (no WebView!).
        when (site.mediaTypeHint) {
            com.hikari.app.universal.MediaType.MANGA -> return "manga"
            com.hikari.app.universal.MediaType.NOVEL -> return "novel"
            else -> {}
        }
        // 2) Respect explicit saved uKind on existing provider (incl. "video").
        existing?.let {
            val raw = com.hikari.app.data.CloneHosts.effectiveExtra(it).orEmpty()
            val saved = runCatching { org.json.JSONObject(raw).optString("uKind") }.getOrDefault("").trim().lowercase()
            if (saved == "video" || saved == "manga" || saved == "novel") return saved
            val k = com.hikari.app.providers.UniversalScraper.universalKind(it)
            if (k.isNotBlank()) return k
        }
        // 3) Instant URL/name heuristic (0ms — handles comix.li, mangafire.to, etc. immediately!).
        val inferred = com.hikari.app.providers.UniversalScraper.inferredKindOf(site.baseUrl, site.name)
        if (inferred.isNotBlank()) return inferred
        // 4) No 120s loadDetails() crawl and no 10-min failure lockout: return "" (video)
        //    and let the user flip Video / Manga / Novel anytime in one tap.
        return ""
    }

    suspend fun syncUniversalProviders() = withContext(Dispatchers.IO) {
        val repository = com.hikari.app.universal.UniversalDeps.repository(getApplication())
        val sites = repository.snapshotSites()
        val byUrl = sites.associateBy { it.baseUrl.trimEnd('/').lowercase() }
        val current = store.providers().filter { com.hikari.app.providers.UniversalScraper.isAutoSite(it) }
        for (site in sites) {
            val existing = current.firstOrNull {
                com.hikari.app.providers.UniversalScraper.autoSiteUrl(it).trimEnd('/').lowercase() ==
                    site.baseUrl.trimEnd('/').lowercase()
            }
            addOrUpdateAutoSite(
                rawUrl = site.baseUrl,
                customName = site.name,
                renderWebView = false,
                editingId = existing?.id,
                universalSiteJson = com.hikari.app.universal.UniversalScraperSiteJson.toJson(site).toString(),
                enabled = site.enabled,
                kind = detectUniversalKind(site, existing),
            )
        }
        val syncedBefore = current.filter { p ->
            val raw = com.hikari.app.data.CloneHosts.effectiveExtra(p) ?: ""
            raw.contains("\"uSite\"")
        }
        for (p in syncedBefore) {
            val url = com.hikari.app.providers.UniversalScraper.autoSiteUrl(p).trimEnd('/').lowercase()
            if (url !in byUrl) {
                store.removeProvider(p.id)
            }
        }
        manager.refresh()
    }

    suspend fun toggle(id: String, enabled: Boolean) {
        store.setEnabled(id, enabled)
        // The providers StateFlow is the source of truth for the switch state —
        // without a refresh the toggle saves but the UI never moves.
        manager.refresh()
    }

    suspend fun remove(id: String) {
        val target = store.providers().firstOrNull { it.id == id }
        store.removeProvider(id)
        manager.refresh()
        val sharedElsewhere = { path: String ->
            Profiles.otherProfilesReference(getApplication(), path)
        }
        if (target != null && target.type == ProviderType.IPTV) {
            val path = target.url
            val base = getApplication<Application>().filesDir.absolutePath + "/iptv/"
            if (path.startsWith(base) && store.providers().none { it.url == path } && !sharedElsewhere(path)) {
                withContext(Dispatchers.IO) { runCatching { File(path).delete() } }
            }
        }
        if (target != null && target.type == ProviderType.HIKARI &&
            target.url.startsWith(getApplication<Application>().filesDir.absolutePath)
        ) {
            val stillUsed = store.providers().any { it.url == target.url } || sharedElsewhere(target.url)
            if (!stillUsed) {
                withContext(Dispatchers.IO) { runCatching { File(target.url).delete() } }
            }
        }
        // Nuvio scraper files are one provider per file — delete when removed.
        if (target != null && target.type == ProviderType.NUVIO &&
            target.url.startsWith(getApplication<Application>().filesDir.absolutePath)
        ) {
            val stillUsed = store.providers().any { it.url == target.url } || sharedElsewhere(target.url)
            if (!stillUsed) {
                withContext(Dispatchers.IO) { runCatching { File(target.url).delete() } }
            }
            withContext(Dispatchers.IO) {
                runCatching {
                    com.hikari.app.nuvio.NuvioRuntime.settingsFile(id).delete()
                }
            }
        }
        if (target != null &&
            (target.type == ProviderType.ANIYOMI || target.type == ProviderType.MANGA) &&
            target.url.startsWith(getApplication<Application>().filesDir.absolutePath)
        ) {
            val stillUsed = store.providers().any { it.url == target.url } || sharedElsewhere(target.url)
            if (!stillUsed) {
                withContext(Dispatchers.IO) { runCatching { File(target.url).delete() } }
            }
        }
        // Clean up disk artifacts for ALL remaining file-backed extension types
        // (CloudStream .cs3, Sora, Anymex, LNReader, SkyStream, Vega, Zangetsu)
        // when no other provider or profile still references them.
        if (target != null &&
            (target.type == ProviderType.CS3 ||
                target.type == ProviderType.SORA ||
                target.type == ProviderType.ANYMEX ||
                target.type == ProviderType.ANYMEX_MANGA ||
                target.type == ProviderType.SKYSTREAM ||
                target.type == ProviderType.VEGA ||
                target.type == ProviderType.ZANGETSU) &&
            target.url.startsWith(getApplication<Application>().filesDir.absolutePath)
        ) {
            val stillUsed = store.providers().any { it.url == target.url } || sharedElsewhere(target.url)
            if (!stillUsed) {
                withContext(Dispatchers.IO) { runCatching { File(target.url).delete() } }
            }
        }
    }

    suspend fun installHikiFromUrl(url: String): Result<Int> = withContext(Dispatchers.IO) {
        val clean = url.trim()
        if (!clean.startsWith("http://") && !clean.startsWith("https://")) {
            return@withContext Result.failure(Exception("Must start with http(s)://"))
        }
        val bytes = Http.getBytes(clean)
            ?: return@withContext Result.failure(Exception("Download failed — check the URL"))
        installHikiBytes(bytes, clean.substringAfterLast('/').ifBlank { "extension.hiki" }, sourceUrl = clean)
    }

    suspend fun installHikiFromUri(uri: Uri): Result<Int> = withContext(Dispatchers.IO) {
        val bytes = runCatching {
            getApplication<Application>().contentResolver.openInputStream(uri)?.use { it.readBytes() }
        }.getOrNull() ?: return@withContext Result.failure(Exception("Could not read the selected file"))
        val name = uri.lastPathSegment?.substringAfterLast('/')?.ifBlank { null } ?: "extension.hiki"
        installHikiBytes(bytes, name)
    }

    private suspend fun installHikiBytes(
        bytes: ByteArray,
        rawName: String,
        sourceUrl: String? = null,
    ): Result<Int> {
        if (bytes.size > 10 * 1024 * 1024) {
            return Result.failure(Exception("File too large (max 10MB)"))
        }
        val base = rawName.substringAfterLast('/').ifBlank { "extension" }
            .let { if (it.endsWith(".hiki", true)) it.dropLast(5) else it }
            .trim().ifBlank { "extension" }
            .let { it.replace(Regex("[^A-Za-z0-9._ -]"), "_") }
        val clean = if (sourceUrl.isNullOrBlank()) "$base.hiki"
        else "$base-${shortHash(SourceUrls.canonical(sourceUrl))}.hiki"
        val dir = File(getApplication<Application>().filesDir, "hiki").apply { mkdirs() }
        val file = File(dir, clean)
        // Trial-load against a temp copy first (see installCs3Bytes): a failed
        // load must never delete the working extension.
        val tmp = File(dir, "$clean.tmp")
        tmp.setWritable(true)
        val wrote = runCatching { tmp.writeBytes(bytes) }
        if (wrote.isFailure) {
            runCatching { tmp.delete() }
            return Result.failure(Exception("Could not write extension file: ${wrote.exceptionOrNull()?.message}"))
        }

        fun commitTmp(): Boolean {
            file.setWritable(true)
            var committed = tmp.renameTo(file)
            if (!committed) {
                runCatching { file.delete() }
                committed = tmp.renameTo(file)
            }
            runCatching { tmp.delete() }
            if (committed) file.setWritable(true)
            return committed
        }

        val providers = HikariPluginManager.reload(getApplication<Application>(), tmp)
        if (providers.isEmpty()) {
            runCatching { tmp.delete() }
            val detail = HikariPluginManager.lastError?.take(600)
            return Result.failure(
                Exception(
                    if (detail.isNullOrBlank()) "No Hikari extension found in this .hiki file"
                    else "No Hikari extension loaded:\n$detail"
                )
            )
        }
        if (!commitTmp()) {
            return Result.failure(Exception("Could not install extension file"))
        }
        HikariPluginManager.reload(getApplication<Application>(), file)
        // Committed a new extension build — cached episode payloads may no longer parse with it (see MetaCache).
        runCatching { com.hikari.app.data.MetaCache.bumpEpisodesEpoch() }
        var added = 0
        providers.forEachIndexed { i, p ->
            val id = "hiki|" + clean.hashCode() + "|" + i
            val extra = (sourceUrl ?: "") + "|" + i
            store.addProvider(
                ProviderConfig(
                    id = id,
                    name = p.name,
                    type = ProviderType.HIKARI,
                    url = file.absolutePath,
                    iconUrl = p.iconUrl,
                    extra = extra,
                )
            )
            added++
        }
        requestRefresh()
        if (!sourceUrl.isNullOrBlank()) {
            val stale = store.providers().filter {
                it.type == ProviderType.HIKARI && it.url != file.absolutePath &&
                    sourceMatches(it, sourceUrl)
            }
            if (stale.isNotEmpty()) {
                val staleIds = stale.map { it.id }.toSet()
                val stalePaths = stale.map { it.url }.toSet()
                store.updateProviders { list -> list.filterNot { it.id in staleIds } }
                requestRefresh()
                withContext(Dispatchers.IO) {
                    val keep = store.providers().map { it.url }.toSet()
                    val root = getApplication<Application>().filesDir.absolutePath
                    stalePaths.forEach { p ->
                        if (p.startsWith(root) && p !in keep) {
                            runCatching { File(p).delete() }
                        }
                    }
                }
            }
        }
        return Result.success(added)
    }

    suspend fun installCs3FromUrl(url: String): Result<Int> = withContext(Dispatchers.IO) {
        val clean = url.trim()
        if (!clean.startsWith("http://") && !clean.startsWith("https://")) {
            return@withContext Result.failure(Exception("Must start with http(s)://"))
        }
        val bytes = Http.getBytes(clean)
            ?: return@withContext Result.failure(Exception("Download failed — check the URL"))
        installCs3Bytes(bytes, clean.substringAfterLast('/').ifBlank { "plugin.cs3" }, sourceUrl = clean)
    }

    suspend fun installCs3FromUri(uri: Uri): Result<Int> = withContext(Dispatchers.IO) {
        val bytes = runCatching {
            getApplication<Application>().contentResolver.openInputStream(uri)?.use { it.readBytes() }
        }.getOrNull() ?: return@withContext Result.failure(Exception("Could not read the selected file"))
        val name = uri.lastPathSegment?.substringAfterLast('/')?.ifBlank { null } ?: "plugin.cs3"
        installCs3Bytes(bytes, name)
    }

    private suspend fun installCs3Bytes(
        bytes: ByteArray,
        rawName: String,
        sourceUrl: String? = null,
        iconUrl: String? = null,
    ): Result<Int> {
        if (bytes.size > 10 * 1024 * 1024) {
            return Result.failure(Exception("File too large (max 10MB)"))
        }
        val base = rawName.substringAfterLast('/').ifBlank { "plugin" }
            .let { if (it.endsWith(".cs3", true)) it.dropLast(4) else it }
            .trim().ifBlank { "plugin" }
            .let { it.replace(Regex("[^A-Za-z0-9._ -]"), "_") }
        val clean = if (sourceUrl.isNullOrBlank()) "$base.cs3"
        else "$base-${shortHash(SourceUrls.canonical(sourceUrl))}.cs3"
        val dir = File(getApplication<Application>().filesDir, "cs3").apply { mkdirs() }
        val file = File(dir, clean)
        // Validate BEFORE touching the installed file: the old code overwrote
        // it first and deleted it when the new bytes failed to load, so a
        // failed update/reinstall destroyed the working extension. The trial
        // load runs against a temp copy; only loaded bytes are renamed in.
        val tmp = File(dir, "$clean.tmp")
        tmp.setWritable(true)
        val wrote = runCatching { tmp.writeBytes(bytes) }
        if (wrote.isFailure) {
            runCatching { tmp.delete() }
            return Result.failure(Exception("Could not write plugin file: ${wrote.exceptionOrNull()?.message}"))
        }

        // Commits the trial bytes as the installed file (temp → final).
        fun commitTmp(): Boolean {
            file.setWritable(true)
            var committed = tmp.renameTo(file)
            if (!committed) {
                runCatching { file.delete() }
                committed = tmp.renameTo(file)
            }
            runCatching { tmp.delete() }
            if (committed) file.setWritable(true)
            return committed
        }

        val apis = Cs3PluginManager.reload(getApplication<Application>(), tmp)
        if (apis.isEmpty()) {
            // Settings-driven plugins (M3U playlist managers): load() succeeded
            // but zero providers until the user configures them via settings —
            // CloudStream installs those fine. Keep the file and register a
            // setup placeholder so the row shows Uninstall + settings gear;
            // Cs3ProviderSync replaces it with real providers after setup.
            if (Cs3PluginManager.hasSettings(tmp)) {
                if (!commitTmp()) {
                    return Result.failure(Exception("Could not install plugin file"))
                }
                val setupId = "cs3|" + clean.hashCode() + "|setup"
                store.addProvider(
                    ProviderConfig(
                        id = setupId,
                        name = base,
                        type = ProviderType.CS3,
                        url = file.absolutePath,
                        iconUrl = iconUrl,
                        extra = sourceUrl ?: clean,
                    )
                )
                requestRefresh()
                return Result.success(1)
            }
            runCatching { tmp.delete() }
            val detail = Cs3PluginManager.lastError?.take(600)
            return Result.failure(
                Exception(
                    if (detail.isNullOrBlank()) "No CloudStream plugin found in this .cs3 file"
                    else "No CloudStream plugin loaded:\n$detail"
                )
            )
        }
        if (!commitTmp()) {
            return Result.failure(Exception("Could not install plugin file"))
        }
        val finalApis = Cs3PluginManager.reload(getApplication<Application>(), file)
        if (finalApis.isEmpty()) {
            return Result.failure(Exception("No CloudStream plugin found in this .cs3 file"))
        }
        // Committed a new extension build — cached episode payloads may no longer parse with it (see MetaCache).
        runCatching { com.hikari.app.data.MetaCache.bumpEpisodesEpoch() }
        var added = 0
        finalApis.forEachIndexed { i, api ->
            val name = api.name.ifBlank { base }
            // A manga-capable MainAPI (chapters/pages, not video) registers
            // as a MANGA row, so the manga tab lists it from the start — a
            // video row here would park it on Home where it can never play
            // (see Cs3MangaProvider; Cs3ProviderSync re-checks this on every
            // sync, so older installs migrate too).
            val manga = com.hikari.app.cs3.Cs3MangaProvider.isMangaApi(api)
            val id = (if (manga) com.hikari.app.cs3.Cs3MangaProvider.MANGA_PREFIX else "cs3|") +
                clean.hashCode() + "|" + i
            store.addProvider(
                ProviderConfig(
                    id = id,
                    name = name,
                    type = if (manga) ProviderType.MANGA else ProviderType.CS3,
                    url = file.absolutePath,
                    iconUrl = iconUrl,
                    extra = sourceUrl ?: clean,
                    // Banked at install (see Cs3ProviderSync): the plugin's
                    // own declared language, for the picker flag.
                    lang = runCatching { api.lang }.getOrNull()?.trim()
                        ?.takeIf { it.isNotBlank() },
                )
            )
            added++
        }
        requestRefresh()
        // One source URL must never leave two copies behind. Re-installing an
        // extension used to add a second config pointing at the SAME file; with
        // the name now stamped per source URL, an install that follows an older
        // build's name-only file would likewise leave the old copy (and its
        // file) sitting there as a phantom second row. Drop every other CS3
        // config that came from this exact source, plus its file once nothing
        // references it.
        if (!sourceUrl.isNullOrBlank()) {
            val stale = store.providers().filter {
                (it.type == ProviderType.CS3 ||
                    (it.type == ProviderType.MANGA &&
                        com.hikari.app.cs3.Cs3MangaProvider.isCs3MangaId(it.id))) &&
                    it.url != file.absolutePath &&
                    sourceKeyMatches(it.extra, sourceUrl)
            }
            if (stale.isNotEmpty()) {
                val stalePaths = stale.map { it.url }.toSet()
                store.updateProviders { list ->
                    list.filterNot {
                        (it.type == ProviderType.CS3 ||
                            (it.type == ProviderType.MANGA &&
                                com.hikari.app.cs3.Cs3MangaProvider.isCs3MangaId(it.id))) &&
                            it.url in stalePaths
                    }
                }
                withContext(Dispatchers.IO) {
                    val keep = store.providers().map { it.url }.toSet()
                    val root = getApplication<Application>().filesDir.absolutePath
                    stalePaths.forEach { p ->
                        if (p.startsWith(root) && p !in keep) {
                            runCatching { File(p).delete() }
                        }
                    }
                }
            }
        }
        return Result.success(added)
    }

    suspend fun reloadInstalled() {
        val next = buildSet {
            store.providers().forEach { p ->
                if (p.url.startsWith(com.hikari.app.kotatsu.KotatsuRegistry.PLUGIN_SCHEME) ||
                    com.hikari.app.kotatsu.fork.ForkRegistry.isForkMangaPluginUrl(p.url) ||
                    com.hikari.app.kotatsu.fork.ForkVideoProvider.isForkVideoPluginUrl(p.url)
                ) {
                    add(p.url)
                    return@forEach
                }
                val extra = p.extra ?: return@forEach
                val source = when (p.type) {
                    ProviderType.CS3, ProviderType.NUVIO, ProviderType.SKYSTREAM,
                    ProviderType.ANIYOMI, ProviderType.MANGA, ProviderType.VEGA,
                    ProviderType.SORA, ProviderType.ANYMEX, ProviderType.ANYMEX_MANGA, ProviderType.ZANGETSU -> extra
                    ProviderType.HIKARI -> extra.substringBeforeLast('|')
                    else -> return@forEach
                }
                if (!source.startsWith("http")) return@forEach
                addAll(SourceUrls.matchKeys(source))
            }
        }
        if (next != installedUrls.value) installedUrls.value = next
    }

    suspend fun addNuvioRepo(rawUrl: String): Result<Cs3Repo> = addRepo(rawUrl, RepoKind.NUVIO)

    suspend fun installNuvioPlugin(plugin: Cs3RepoPlugin): Result<Int> =
        withContext(Dispatchers.IO) {
            val bytes = Http.fetchBytesCancellable(plugin.url, mapOf("User-Agent" to Http.NUVIO_UA))
                ?: return@withContext Result.failure(Exception("Download timed out — check your connection"))
            val hash = plugin.fileHash
            if (hash != null && hash.startsWith("sha256-")) {
                val expected = hash.removePrefix("sha256-").lowercase()
                val actual = sha256Hex(bytes)
                if (actual != expected) {
                    return@withContext Result.failure(
                        Exception("Checksum mismatch — the provider file is corrupted or modified")
                    )
                }
            }
            val fileName = plugin.name.substringBeforeLast('.').takeIf { it.isNotBlank() } ?: "provider"
            com.hikari.app.nuvio.NuvioPluginManager.installScraper(
                getApplication<Application>(),
                bytes,
                "$fileName.js",
                sourceUrl = plugin.url,
                iconUrl = plugin.iconUrl,
            ).also { requestRefresh() }
        }

    /** Removes every NUVIO provider that came from [pluginUrl]. Returns how many
     *  installed providers were actually removed (see the manager's
     *  `uninstallScraper` for why the count matters). */
    suspend fun uninstallNuvioPlugin(pluginUrl: String): Int {
        val app = getApplication<Application>()
        val stored = uninstallTargets(store.providers(), pluginUrl) { p, s ->
            p.type == ProviderType.NUVIO && sourceMatches(p, s)
        }
            .mapNotNull { it.extra }
            .distinct()
            .ifEmpty { listOf(pluginUrl) }
        var removed = 0
        for (source in stored) {
            removed += com.hikari.app.nuvio.NuvioPluginManager.uninstallScraper(app, source)
        }
        requestRefresh()
        return removed
    }

    suspend fun addVegaRepo(rawUrl: String): Result<Cs3Repo> = addRepo(rawUrl, RepoKind.VEGA)

    /** Installs one Vega provider: its modules are downloaded into one folder
     *  per provider, then the folder is validated by actually loading it in the
     *  QuickJS runtime ([com.hikari.app.providers.vega.VegaPluginManager.install]). */
    suspend fun installVegaPlugin(plugin: Cs3RepoPlugin): Result<Int> =
        com.hikari.app.providers.vega.VegaPluginManager
            .install(getApplication<Application>(), plugin)
            .also { requestRefresh() }

    /** Removes every VEGA provider installed from [pluginUrl]. Returns how many
     *  installed providers were actually removed. */
    suspend fun uninstallVegaPlugin(pluginUrl: String): Int {
        val removed = com.hikari.app.providers.vega.VegaPluginManager
            .uninstall(getApplication<Application>(), pluginUrl)
        requestRefresh()
        return removed
    }

    /** Registers a Zangetsu source repository — an `index.json` manifest of
     *  `{id, name, version, type, lang, file, logo, nsfw}` entries, each
     *  source one self-contained `.js` scraper (see
     *  [com.hikari.app.zangetsu.ZangetsuPluginManager.repoPlugins]). */
    suspend fun addZangetsuRepo(rawUrl: String): Result<Cs3Repo> = addRepo(rawUrl, RepoKind.ZANGETSU)

    /** Registers a Kotatsu repo — the "kotatsu" shorthand files the official
     *  bundled index; any other link must BE a Kotatsu `{"sites": [...]}`
     *  parser list, which is fetched and stored, so opening the repo lists
     *  THAT repo's sources (see [addRepoUrl]). */
    suspend fun addKotatsuRepo(rawUrl: String): Result<Cs3Repo> = addRepo(rawUrl, RepoKind.KOTATSU)

    suspend fun addSeanimeRepo(rawUrl: String): Result<Cs3Repo> = addRepo(rawUrl, RepoKind.SEANIME)

    suspend fun installSeanimePlugin(plugin: Cs3RepoPlugin): Result<Int> =
        com.hikari.app.providers.seanime.SeanimeParser
            .installPlugin(getApplication<Application>(), plugin)
            .map { cfg ->
                store.updateProviders { list -> list.filterNot { it.id == cfg.id } + cfg }
                requestRefresh()
                1
            }

    suspend fun uninstallSeanimePlugin(pluginUrl: String): Int {
        val list = store.providers()
        val victims = list.filter {
            it.type == ProviderType.SEANIME && (
                it.url == pluginUrl ||
                    runCatching { org.json.JSONObject(it.extra.orEmpty()).optString("manifestUrl") == pluginUrl }.getOrDefault(false)
                )
        }
        victims.forEach { cfg ->
            store.removeProvider(cfg.id)
            com.hikari.app.providers.seanime.SeanimeParser.uninstallPlugin(getApplication<Application>(), cfg.id)
        }
        if (victims.isNotEmpty()) requestRefresh()
        return victims.size
    }

    /** Installs one Zangetsu source: its `.js` is downloaded and validated in
     *  the QuickJS runtime ([com.hikari.app.zangetsu.ZangetsuPluginManager.install]). */
    suspend fun installZangetsuPlugin(plugin: Cs3RepoPlugin): Result<Int> =
        com.hikari.app.zangetsu.ZangetsuPluginManager
            .install(getApplication<Application>(), plugin)
            .also { requestRefresh() }

    /** Removes every ZANGETSU source installed from [pluginUrl]. Returns how
     *  many installed sources were actually removed. */
    suspend fun uninstallZangetsuPlugin(pluginUrl: String): Int {
        val removed = com.hikari.app.zangetsu.ZangetsuPluginManager
            .uninstall(getApplication<Application>(), pluginUrl)
        requestRefresh()
        return removed
    }

    /** Registers an LNReader novel-source repo (a plugins.min.json index, or
     *  the `github.com/owner/repo` page that publishes it — see
     *  [com.hikari.app.lnreader.LnReaderPluginManager.loadRepoPlugins]). */
    suspend fun addLnReaderRepo(rawUrl: String): Result<Cs3Repo> = addRepo(rawUrl, RepoKind.LNREADER)

    /** Installs one LNReader novel source: its `.js` is downloaded and
     *  validated in the QuickJS runtime ([com.hikari.app.lnreader.LnReaderPluginManager.install]). */
    suspend fun installLnReaderPlugin(plugin: Cs3RepoPlugin): Result<Int> =
        com.hikari.app.lnreader.LnReaderPluginManager
            .install(getApplication<Application>(), plugin)
            .also { requestRefresh() }

    /** Removes every LNREADER source installed from [pluginUrl]. Returns how
     *  many installed sources were actually removed. */
    suspend fun uninstallLnReaderPlugin(pluginUrl: String): Int {
        val removed = com.hikari.app.lnreader.LnReaderPluginManager
            .uninstall(getApplication<Application>(), pluginUrl)
        requestRefresh()
        return removed
    }

    suspend fun installKotatsuPlugin(plugin: Cs3RepoPlugin): Result<Int> {
        com.hikari.app.kotatsu.fork.ForkVideoProvider.ownerEnumOfPluginUrl(plugin.url)?.let { (owner, enum) ->
            return installForkVideoSource(owner, enum, plugin.nsfw, plugin.iconUrl)
        }
        if (com.hikari.app.kotatsu.fork.ForkRegistry.isForkMangaPluginUrl(plugin.url)) {
            val enum = com.hikari.app.kotatsu.fork.ForkRegistry.enumNameOfForkPluginUrl(plugin.url)
                ?: return Result.failure(IllegalStateException("Unknown fork source"))
            return installForkMangaSource(plugin.url, enum, plugin.nsfw, plugin.iconUrl)
        }
        val enumName =
            com.hikari.app.kotatsu.KotatsuRegistry.enumNameOfPluginUrl(plugin.url)
                ?: return Result.failure(IllegalStateException("Unknown Kotatsu source"))
        if (com.hikari.app.kotatsu.KotatsuRegistry.isUnbundledPluginUrl(plugin.url)) {
            return Result.failure(
                IllegalStateException(
                    "\"${plugin.name}\" ships its own parser code, which is not " +
                        "bundled in this app — only the entries matching the " +
                        "bundled parser set can be installed"
                )
            )
        }
        return installKotatsuSource(enumName, plugin.nsfw)
    }

    /** Installs one fork manga/novel row (no download — skepsun via JitPack,
     *  hany18h vendored inside the app). */
    suspend fun installForkMangaSource(pluginUrl: String, enumName: String, entryNsfw: Boolean = false, iconUrl: String? = null): Result<Int> {
        val row = when {
            com.hikari.app.kotatsu.fork.ForkRegistry.isForkSkPluginUrl(pluginUrl) -> {
                val src = runCatching {
                    org.skepsun.kototoro.parsers.model.ContentParserSource.valueOf(enumName)
                }.getOrNull() ?: return Result.failure(IllegalStateException("Unknown fork source"))
                if (src.isBroken) return Result.failure(IllegalStateException("${src.title} is marked broken upstream"))
                com.hikari.app.kotatsu.fork.ForkRegistry.configForSkepsun(src, iconUrl)
            }
            else -> {
                val src = runCatching {
                    org.hany18h.parsers.model.MangaParserSource.valueOf(enumName)
                }.getOrNull() ?: return Result.failure(IllegalStateException("Unknown fork source"))
                if (src.isBroken) return Result.failure(IllegalStateException("${src.title} is marked broken upstream"))
                com.hikari.app.kotatsu.fork.ForkRegistry.configForHany18h(src, iconUrl)
            }
        }
        val final = if (entryNsfw && row.nsfw != true) row.copy(nsfw = true) else row
        store.addProvider(final)
        requestRefresh()
        return Result.success(1)
    }

    /** Installs one fork video/anime row (no download — same bundled runtimes). */
    suspend fun installForkVideoSource(owner: String, enumName: String, entryNsfw: Boolean = false, iconUrl: String? = null): Result<Int> {
        val (title, nsfw) = when (owner) {
            com.hikari.app.kotatsu.fork.ForkVideoProvider.OWNER_SKEPSUN -> {
                val src = runCatching {
                    org.skepsun.kototoro.parsers.model.ContentParserSource.valueOf(enumName)
                }.getOrNull() ?: return Result.failure(IllegalStateException("Unknown fork source"))
                if (src.isBroken) return Result.failure(IllegalStateException("${src.title} is marked broken upstream"))
                src.title to src.contentType.name.startsWith("HENTAI", ignoreCase = true)
            }
            else -> {
                val src = runCatching {
                    org.hany18h.parsers.model.MangaParserSource.valueOf(enumName)
                }.getOrNull() ?: return Result.failure(IllegalStateException("Unknown fork source"))
                if (src.isBroken) return Result.failure(IllegalStateException("${src.title} is marked broken upstream"))
                src.title to src.contentType.name.equals("HENTAI", ignoreCase = true)
            }
        }
        val row = com.hikari.app.kotatsu.fork.ForkRegistry.configForVideo(owner, enumName, title, nsfw || entryNsfw, iconUrl)
        store.addProvider(row)
        requestRefresh()
        return Result.success(1)
    }

    /** Installs one bundled Kotatsu source (no download — the official
     *  kotatsu-parsers extraction code ships inside the app). One store write
     *  + one provider-list rebuild, never the 1200-row flood 0.11.69 did. */
    suspend fun installKotatsuSource(enumName: String, entryNsfw: Boolean = false): Result<Int> {
        val src = runCatching {
            org.koitharu.kotatsu.parsers.model.MangaParserSource.valueOf(enumName)
        }.getOrNull() ?: return Result.failure(IllegalStateException("Unknown Kotatsu source"))
        if (src.isBroken) return Result.failure(IllegalStateException("${src.title} is marked broken upstream"))
        val base = com.hikari.app.kotatsu.KotatsuRegistry.configFor(src)
        // The repo entry's own 18+ tag wins when the bundled set does not
        // already say so (a third-party list flags HENTAI_* itself).
        val row = if (entryNsfw && base.nsfw != true) base.copy(nsfw = true) else base
        store.addProvider(row)
        requestRefresh()
        return Result.success(1)
    }

    /** Removes one installed Kotatsu source row. */
    suspend fun uninstallKotatsuSource(providerId: String): Int {
        store.removeProvider(providerId)
        requestRefresh()
        return 1
    }

    /** Removes the installed row behind one Kotatsu repo entry. Returns how
     *  many rows were actually removed. Fork entries match their own rows. */
    suspend fun uninstallKotatsuPlugin(pluginUrl: String): Int {
        com.hikari.app.kotatsu.fork.ForkVideoProvider.ownerEnumOfPluginUrl(pluginUrl)?.let { (owner, enum) ->
            val id = com.hikari.app.kotatsu.fork.ForkVideoProvider.idOf(owner, enum)
            if (!store.providers().any { it.id == id }) return 0
            store.removeProvider(id)
            requestRefresh()
            return 1
        }
        if (com.hikari.app.kotatsu.fork.ForkRegistry.isForkMangaPluginUrl(pluginUrl)) {
            val enum = com.hikari.app.kotatsu.fork.ForkRegistry.enumNameOfForkPluginUrl(pluginUrl) ?: return 0
            val id = (if (com.hikari.app.kotatsu.fork.ForkRegistry.isForkSkPluginUrl(pluginUrl))
                com.hikari.app.kotatsu.fork.ForkRegistry.PREFIX_SK + enum
            else com.hikari.app.kotatsu.fork.ForkRegistry.PREFIX_HANY + enum)
            if (!store.providers().any { it.id == id }) return 0
            store.removeProvider(id)
            requestRefresh()
            return 1
        }
        val enumName =
            com.hikari.app.kotatsu.KotatsuRegistry.enumNameOfPluginUrl(pluginUrl)
                ?: return 0
        val id = com.hikari.app.kotatsu.KotatsuRegistry.PREFIX + enumName
        val present = store.providers().any { it.id == id }
        if (!present) return 0
        store.removeProvider(id)
        requestRefresh()
        return 1
    }

    /** Registers a Sora (AnymeX) source URL — one `sourceName` + `scriptUrl`
     *  descriptor, or a JSON array of them (see
     *  [com.hikari.app.sora.SoraPluginManager.repoPlugins]). */
    suspend fun addSoraRepo(rawUrl: String): Result<Cs3Repo> = addRepo(rawUrl, RepoKind.SORA)

    /** Installs one Sora source: its `.js` is downloaded and validated in the
     *  QuickJS runtime ([com.hikari.app.sora.SoraPluginManager.install]). */
    suspend fun installSoraPlugin(plugin: Cs3RepoPlugin): Result<Int> =
        com.hikari.app.sora.SoraPluginManager
            .install(getApplication<Application>(), plugin)
            .also { requestRefresh() }

    /** Removes every SORA source installed from [pluginUrl]. Returns how many
     *  installed sources were actually removed. */
    suspend fun uninstallSoraPlugin(pluginUrl: String): Int {
        val removed = com.hikari.app.sora.SoraPluginManager
            .uninstall(getApplication<Application>(), pluginUrl)
        requestRefresh()
        return removed
    }

    suspend fun addAnymexRepo(rawUrl: String): Result<Cs3Repo> = addRepo(rawUrl, RepoKind.ANYMEX)

    suspend fun installAnymexPlugin(plugin: Cs3RepoPlugin): Result<Int> =
        com.hikari.app.anymex.AnymexPluginManager
            .install(getApplication<Application>(), plugin)
            .also { requestRefresh() }

    suspend fun installScriptPlugin(plugin: Cs3RepoPlugin, kind: RepoKind): Result<Int> {
        val primary = if (kind == RepoKind.ANYMEX) installAnymexPlugin(plugin) else installSoraPlugin(plugin)
        if (primary.isSuccess) return primary
        val err = primary.exceptionOrNull()?.message.orEmpty()
        if (err.contains("Dart-only", ignoreCase = true) ||
            err.contains("Not a Mangayomi", ignoreCase = true) ||
            err.contains("web page, not a script", ignoreCase = true)
        ) {
            return primary
        }
        val url = plugin.url
        val looksAnymexJs = url.endsWith(".js", true) || url.contains("/javascript/", true)
        val looksSoraManifest = url.endsWith(".json", true) || url.contains("manifest", true)
        if (kind == RepoKind.ANYMEX && looksAnymexJs && !looksSoraManifest) return primary
        if (kind == RepoKind.SORA && looksSoraManifest && !looksAnymexJs) return primary
        return if (kind == RepoKind.ANYMEX) installSoraPlugin(plugin) else installAnymexPlugin(plugin)
    }

    suspend fun uninstallAnymexPlugin(pluginUrl: String): Int {
        val removed = com.hikari.app.anymex.AnymexPluginManager
            .uninstall(getApplication<Application>(), pluginUrl)
        requestRefresh()
        return removed
    }

    /** Registers a SkyStream extension repository (`repo.json`). A bare
     *  shortcode is resolved through [SkyStreamPluginManager.resolveRepoUrl]
     *  first, mirroring the official app's "type myrepo" flow. */
    suspend fun addSkyStreamRepo(rawUrl: String): Result<Cs3Repo> {
        val trimmed = rawUrl.trim()
        if (!trimmed.startsWith("http://") && !trimmed.startsWith("https://")) {
            val resolved = com.hikari.app.skystream.SkyStreamPluginManager.resolveRepoUrl(trimmed)
                ?: return Result.failure(
                    Exception(
                        unknownShortName(
                            trimmed,
                            "SkyStream shortcode",
                            "Must start with http(s):// — or a SkyStream shortcode",
                            RepoKind.SKYSTREAM,
                        )
                    )
                )
            return addRepo(resolved, RepoKind.SKYSTREAM)
        }
        return addRepo(trimmed, RepoKind.SKYSTREAM)
    }

    suspend fun installSkyStreamPlugin(plugin: Cs3RepoPlugin): Result<Int> =
        withContext(Dispatchers.IO) {
            val bytes = Http.fetchBytesCancellable(plugin.url)
                ?: return@withContext Result.failure(Exception("Download timed out — check your connection"))
            com.hikari.app.skystream.SkyStreamPluginManager.install(
                getApplication<Application>(),
                bytes,
                sourceUrl = plugin.url,
                iconUrl = plugin.iconUrl,
            ).also { requestRefresh() }
        }

    /** Removes every SKYSTREAM extension that came from [pluginUrl]. Returns how
     *  many installed extensions were actually removed. */
    suspend fun uninstallSkyStreamPlugin(pluginUrl: String): Int {
        val app = getApplication<Application>()
        val stored = uninstallTargets(store.providers(), pluginUrl) { p, s ->
            p.type == ProviderType.SKYSTREAM && sourceMatches(p, s)
        }
            .mapNotNull { it.extra }
            .distinct()
            .ifEmpty { listOf(pluginUrl) }
        var removed = 0
        for (source in stored) {
            removed += com.hikari.app.skystream.SkyStreamPluginManager.uninstall(app, source)
        }
        requestRefresh()
        return removed
    }

    suspend fun installSkyStreamFromUrl(url: String): Result<Int> = withContext(Dispatchers.IO) {
        val clean = url.trim()
        if (!clean.startsWith("http://") && !clean.startsWith("https://")) {
            return@withContext Result.failure(Exception("Must start with http(s)://"))
        }
        val bytes = Http.fetchBytesCancellable(clean)
            ?: return@withContext Result.failure(Exception("Download failed — check the URL"))
        com.hikari.app.skystream.SkyStreamPluginManager.install(
            getApplication<Application>(),
            bytes,
            sourceUrl = clean,
        ).also { requestRefresh() }
    }

    suspend fun installSkyStreamFromUri(uri: Uri): Result<Int> = withContext(Dispatchers.IO) {
        val bytes = runCatching {
            getApplication<Application>().contentResolver.openInputStream(uri)?.use { it.readBytes() }
        }.getOrNull() ?: return@withContext Result.failure(Exception("Could not read the selected file"))
        com.hikari.app.skystream.SkyStreamPluginManager.install(
            getApplication<Application>(),
            bytes,
        ).also { requestRefresh() }
    }

    suspend fun addAniyomiRepo(rawUrl: String): Result<Cs3Repo> {
        val resolved = com.hikari.app.aniyomi.AniyomiExtensionManager.resolveRepoUrl(rawUrl)
            ?: return Result.failure(
                Exception(
                    unknownShortName(
                        rawUrl,
                        "Aniyomi repo name",
                        "Must be a link to an index.min.json / index.pb (or the repo folder)",
                        RepoKind.ANIYOMI,
                    )
                )
            )
        return addAniyomiRepoUrl(resolved)
    }

    /** The fetch + validate + store half of [addAniyomiRepo] — shared with the
     *  shortcode aliases, whose URLs are already resolved. */
    private suspend fun addAniyomiRepoUrl(url: String): Result<Cs3Repo> =
        withContext(Dispatchers.IO) {
            runCatching {
                val loaded = loadAniyomiIndex(url)
                    ?: throw Exception(
                        "No extension list at that link — tried $ANIYOMI_INDEX, " +
                            "index.json and every other index file name a " +
                            "Mihon/Aniyomi repo publishes (JSON or protobuf)"
                    )
                val repo = Cs3Repo(
                    url = loaded.servedUrl,
                    name = niceRepoName(loaded.servedUrl, loaded.name),
                    description = "",
                    kind = RepoKind.ANIYOMI,
                )
                val key = SourceUrls.repoKey(repo.url)
                duplicateRepoAdd = store.repos().any { SourceUrls.repoKey(it.url) == key }
                store.addCs3Repo(repo)
                repos.value = store.repos()
                store.repos().firstOrNull { SourceUrls.repoKey(it.url) == key } ?: repo
            }
        }

    private suspend fun installExtension(
        bytes: ByteArray,
        sourceUrl: String? = null,
        iconUrl: String? = null,
    ): Result<Int> {
        val app = getApplication<Application>()
        return if (com.hikari.app.manga.MangaExtensionManager.isMangaApk(app, bytes)) {
            com.hikari.app.manga.MangaExtensionManager.install(
                app,
                bytes,
                sourceUrl = sourceUrl,
                iconUrl = iconUrl,
            )
        } else {
            com.hikari.app.aniyomi.AniyomiExtensionManager.install(
                app,
                bytes,
                sourceUrl = sourceUrl,
                iconUrl = iconUrl,
            )
        }
    }

    private suspend fun downloadExtension(url: String): Pair<ByteArray?, String> {
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            return null to "This extension has no download link — remove its repo and add it again"
        }
        val result = Http.downloadBytesCancellable(url, readTimeoutSec = 60, callTimeoutSec = 300)
        val bytes = result.getOrNull()
            ?: return null to downloadFailureMessage(result.exceptionOrNull())
        if (bytes.size < 4 || bytes[0] != 'P'.toByte() || bytes[1] != 'K'.toByte()) {
            return null to "Download failed — that link served ${bytes.size} bytes that are " +
                "not an APK (the repo's index points at something that is not an extension package)"
        }
        return bytes to ""
    }

    /** One actionable line for a download that did not happen. */
    private fun downloadFailureMessage(e: Throwable?): String {
        if (e == null) return "Download failed — the file could not be downloaded"
        val m = e.message.orEmpty()
        return when {
            e is java.net.SocketTimeoutException ||
                e is java.io.InterruptedIOException ||
                m.contains("timeout", true) || m.contains("timed out", true) ->
                "Download timed out — check your connection"
            e is java.net.UnknownHostException || e is java.net.ConnectException ->
                "Download failed — ${if (m.isBlank()) "the host could not be reached" else m} — " +
                    "check your connection"
            m.isNotBlank() -> "Download failed — $m"
            else -> "Download failed (${e.javaClass.simpleName})"
        }
    }

    suspend fun installAniyomiPlugin(plugin: Cs3RepoPlugin): Result<Int> =
        withContext(Dispatchers.IO) {
            val (bytes, failure) = downloadExtension(plugin.url)
            if (bytes == null) return@withContext Result.failure(Exception(failure))
            installExtension(
                bytes,
                sourceUrl = plugin.url,
                iconUrl = plugin.iconUrl,
            ).also { requestRefresh() }
        }

    /** Removes every ANIYOMI/MANGA provider that came from [pluginUrl] (and the
     *  `.ext` itself once nothing references it). Both managers are asked,
     *  because the same repo index serves both kinds of engine and only one of
     *  them will recognise the URL. */
    suspend fun uninstallAniyomiPlugin(pluginUrl: String): Int {
        val app = getApplication<Application>()
        val targets = uninstallTargets(store.providers(), pluginUrl) { p, s ->
            (p.type == ProviderType.ANIYOMI || p.type == ProviderType.MANGA) && sourceMatches(p, s)
        }
        val stored = targets
            .mapNotNull { it.extra }
            .distinct()
            .ifEmpty { listOf(pluginUrl) }
        var removed = 0
        for (source in stored) {
            removed += com.hikari.app.aniyomi.AniyomiExtensionManager.uninstall(app, source)
            removed += com.hikari.app.manga.MangaExtensionManager.uninstall(app, source)
        }
        requestRefresh()
        return removed
    }

    suspend fun installAniyomiFromUrl(url: String): Result<Int> = withContext(Dispatchers.IO) {
        val clean = url.trim()
        if (!clean.startsWith("http://") && !clean.startsWith("https://")) {
            return@withContext Result.failure(Exception("Must start with http(s)://"))
        }
        val (bytes, failure) = downloadExtension(clean)
        if (bytes == null) return@withContext Result.failure(Exception(failure))
        installExtension(bytes, sourceUrl = clean).also { requestRefresh() }
    }

    /** Installs a local `.apk`/`.ext` the user picked (an Aniyomi or manga
     *  extension downloaded from a browser has no repo URL at all). */
    suspend fun installAniyomiFromUri(uri: Uri): Result<Int> = withContext(Dispatchers.IO) {
        val bytes = runCatching {
            getApplication<Application>().contentResolver.openInputStream(uri)?.use { it.readBytes() }
        }.getOrNull() ?: return@withContext Result.failure(Exception("Could not read the selected file"))
        installExtension(bytes).also { requestRefresh() }
    }

    suspend fun addCs3Repo(rawUrl: String): Result<Cs3Repo> = addRepo(rawUrl, RepoKind.CS3)

    suspend fun addHikiRepo(rawUrl: String): Result<Cs3Repo> = addRepo(rawUrl, RepoKind.HIKARI)

    /** The URL that actually served the last [fetchRepoRaw] — repos are stored
     *  under their raw form so refreshing works with the plain http client. */
    @Volatile
    private var lastGoodRepoUrl: String = ""

    private fun fetchRepoRaw(
        url: String,
        file: String = "repo.json",
        ua: String? = null,
        remember: Boolean = true,
        readSec: Long = 30,
    ): Result<String> {
        val headers = if (ua != null) mapOf("User-Agent" to ua) else emptyMap()
        val variants = repoUrlVariants(url, file).ifEmpty { listOf(url) }
        val candidates = LinkedHashSet<String>()
        for (v in variants) {
            candidates += v
            jsDelivrMirror(v)?.let { candidates += it }
        }
        candidates += url
        var lastError: Throwable? = null
        for (candidate in candidates) {
            val r = Http.fetchStringRobust(candidate, headers, readSec)
            val text = r.getOrNull()
            if (text == null) {
                lastError = r.exceptionOrNull() ?: lastError
                continue
            }
            if (looksLikeHtml(text)) {
                lastError = friendlyRepoError(file)
                continue
            }
            if (remember) lastGoodRepoUrl = candidate
            return Result.success(text)
        }
        return Result.failure(lastError ?: friendlyRepoError(file))
    }

    /** The jsDelivr CDN equivalent of a raw.githubusercontent.com URL, or null
     *  when [url] isn't one. jsDelivr is a separate domain/IP from GitHub, so it
     *  still answers when raw.githubusercontent.com is blocked or rate-limited. */
    private fun jsDelivrMirror(url: String): String? {
        val m = Regex("^https://raw\\.githubusercontent\\.com/([^/]+)/([^/]+)/([^/]+)/(.+)$")
            .find(url.trim()) ?: return null
        return "https://cdn.jsdelivr.net/gh/${m.groupValues[1]}/${m.groupValues[2]}@${m.groupValues[3]}/${m.groupValues[4]}"
    }

    private fun looksLikeHtml(text: String): Boolean {
        val t = text.trimStart().take(64).lowercase()
        return t.startsWith("<!doctype") || t.startsWith("<html") || t.startsWith("<head")
    }

    private fun friendlyRepoError(file: String): Exception = Exception(
        "That URL returned an HTML page instead of a $file. Paste a direct " +
            "raw link: github.com/o/r → https://raw.githubusercontent.com/o/r/main/$file, " +
            "or on a Gitea/Forgejo host (git.disroot.org, codeberg…) → " +
            "https://host/o/r/raw/branch/main/$file"
    )

    private fun repoUrlVariants(raw: String, file: String = "repo.json"): List<String> {
        val t = raw.trim().trimEnd('/')
        if (!t.startsWith("http://") && !t.startsWith("https://")) return emptyList()
        if (t.contains("raw.githubusercontent.com")) {
            val refsHeads = t.replace("/refs/heads/", "/")
            return if (refsHeads != t) listOf(refsHeads, t) else emptyList()
        }
        if (t.endsWith("/$file")) return emptyList()
        val gh = Regex("https?://(?:www\\.)?github\\.com/([^/]+)/([^/]+)").find(t)
        if (gh != null) {
            val owner = gh.groupValues[1]
            val repo = gh.groupValues[2]
            return listOf(
                "https://raw.githubusercontent.com/$owner/$repo/main/$file",
                "https://raw.githubusercontent.com/$owner/$repo/master/$file",
                "https://raw.githubusercontent.com/$owner/$repo/builds/$file",
            )
        }
        val gi = Regex("https?://([^/]+)/([^/]+)/([^/]+)").find(t)
        if (gi != null) {
            val host = gi.groupValues[1]
            val owner = gi.groupValues[2]
            val repo = gi.groupValues[3]
            return listOf(
                "https://$host/$owner/$repo/raw/branch/main/$file",
                "https://$host/$owner/$repo/raw/branch/master/$file",
                "https://$host/$owner/$repo/raw/main/$file",
                "https://$host/$owner/$repo/raw/master/$file",
            )
        }
        return emptyList()
    }

    private data class RepoAlias(val url: String, val kind: RepoKind)

    private val REPO_ALIASES: Map<String, List<RepoAlias>> = buildMap<String, List<RepoAlias>> {
        val mega = RepoAlias(
            "https://raw.githubusercontent.com/self-similarity/MegaRepo/builds/repo.json",
            RepoKind.CS3,
        )
        val hikari = RepoAlias(
            "https://raw.githubusercontent.com/codegeasse1/hikari-extensions/builds/repo.json",
            RepoKind.HIKARI,
        )
        fun cs3(url: String) = RepoAlias(url, RepoKind.CS3)
        // CloudStream extension repos, mirroring the official repos-db.json
        // (https://github.com/recloudstream/cs-repos) plus the popular ones.
        // Each short name adds ONE repo; the mnemonic is usually the maintainer.
        val csOfficial = cs3("https://raw.githubusercontent.com/recloudstream/extensions/master/repo.json")
        val phisherCs3 = cs3("https://raw.githubusercontent.com/phisher98/cloudstream-extensions-phisher/builds/repo.json")
        val hexated = cs3("https://raw.githubusercontent.com/hexated/cloudstream-extensions-hexated/master/repo.json")
        val csx = cs3("https://raw.githubusercontent.com/SaurabhKaperwan/CSX/builds/CS.json")
        val cnc = cs3("https://raw.githubusercontent.com/NivinCNC/CNCVerse-Cloud-Stream-Extension/refs/heads/builds/CNC.json")
        val aniyomi = cs3("https://raw.githubusercontent.com/CranberrySoup/AniyomiCompatExtension/master/repo.json")
        val uk = cs3("https://raw.githubusercontent.com/CakesTwix/cloudstream-extensions-uk/master/repo.json")
        val italian = cs3("https://raw.githubusercontent.com/Gian-Fr/ItalianProvider/builds/repo.json")
        val italiaInStreaming = cs3("https://raw.githubusercontent.com/DieGon7771/ItaliaInStreaming/builds/repo.json")
        val german = cs3("https://raw.githubusercontent.com/Bnyro/GermanProviders/refs/heads/master/repo.json")
        val turkish = cs3("https://raw.githubusercontent.com/keyiflerolsun/Kekik-cloudstream/master/repo.json")
        val indo = cs3("https://raw.githubusercontent.com/TeKuma25/IndoStream/builds/repo.json")
        val skillshare = cs3("https://raw.githubusercontent.com/techtanic/SkillShare-Repo/builds/repo.json")
        val luna = cs3("https://raw.githubusercontent.com/Luna712/Luna712-CloudStream-Extensions/master/repo.json")
        val redowan = cs3("https://raw.githubusercontent.com/redowan99/Redowan-CloudStream/master/repo.json")
        val dogior = cs3("https://raw.githubusercontent.com/doGior/doGiorsHadEnough/refs/heads/builds/repo.json")
        val karma = cs3("https://raw.githubusercontent.com/Kraptor123/cs-Karma/refs/heads/master/repo.json")
        val storm = cs3("https://raw.githubusercontent.com/redblacker8/storm-ext/refs/heads/builds/repo.json")
        val cinephile = cs3("https://raw.githubusercontent.com/rockhero1234/cinephile/refs/heads/builds/repo.json")
        val saimuelRepo = cs3("https://raw.githubusercontent.com/saimuelbr/saimuelrepo/refs/heads/main/builds/repo.json")
        val fstream = cs3("https://git.disroot.org/ayza/FStream/raw/branch/main/repo.json")
        fun nuvio(url: String) = RepoAlias(url, RepoKind.NUVIO)
        val yoru = nuvio("https://raw.githubusercontent.com/tapframe/nuvio-providers/main/manifest.json")
        val gowaru = nuvio("https://raw.githubusercontent.com/Gowaru/gowaru-nuvio-providers/main/manifest.json")
        val phisher = nuvio("https://raw.githubusercontent.com/phisher98/phisher-nuvio-providers/main/manifest.json")
        val allInOne = nuvio("https://raw.githubusercontent.com/D3adlyRocket/All-in-One-Nuvio/refs/heads/main/manifest.json")
        val animeNuvio = nuvio("https://raw.githubusercontent.com/D3adlyRocket/Anime-Nuvio/refs/heads/main/manifest.json")
        val hindiNuvio = nuvio("https://raw.githubusercontent.com/D3adlyRocket/Hindi-Nuvio/refs/heads/main/manifest.json")
        val michat = nuvio("https://raw.githubusercontent.com/michat88/nuvio-providers/refs/heads/main/manifest.json")
        val spidey = nuvio("https://raw.githubusercontent.com/Abinanthankv/NuvioRepo/refs/heads/master/manifest.json")
        val saimuel = nuvio("https://raw.githubusercontent.com/saimuelbr/saimuel-nuvio-repo/refs/heads/main/manifest.json")
        val mooncrown = nuvio("https://raw.githubusercontent.com/mooncrown04/nuviotr/refs/heads/main/manifest.json")
        val kenneth = nuvio("https://raw.githubusercontent.com/KennethJYS/Nuvio-Providers-Latino/refs/heads/main/manifest.json")
        val eclipsia = nuvio("https://plugin.eclipsia.dpdns.org/manifest.json")
        fun sky(url: String) = RepoAlias(url, RepoKind.SKYSTREAM)
        val skyOfficial = sky("https://raw.githubusercontent.com/akashdh11/skystream-plugins/main/repo.json")
        val skyRouge = sky("https://raw.githubusercontent.com/rougegz/SkystreamPlugins/main/repo.json")
        // Aniyomi extension repos. These publish `index.min.json` — a BARE JSON
        // ARRAY of extensions (every other kind nests entries under a `plugins`
        // key), which is why this kind has its own repo parser and its own
        // install path. Aniyomi's official repo is the only one seeded; these
        // aliases are the shortcut for re-adding it (or a mirror) by hand.
        fun aniyomiExt(url: String) = RepoAlias(url, RepoKind.ANIYOMI)
        val aniyomiOfficial = aniyomiExt(
            "https://raw.githubusercontent.com/aniyomiorg/aniyomi-extensions/repo/index.min.json"
        )
        val keiyoushi = aniyomiExt(
            "https://raw.githubusercontent.com/keiyoushi/extensions/repo/index.json"
        )
        // Vega provider repos: a bare-array `manifest.json` listing the repo's
        // providers (`{display_name, value, …}`), each published as a folder of
        // CommonJS modules under `dist/<value>`. Zenda-Cross's repo is the
        // upstream one every Vega front end reads.
        fun vega(url: String) = RepoAlias(url, RepoKind.VEGA)
        fun anymex(url: String) = RepoAlias(url, RepoKind.ANYMEX)
        fun lnreader(url: String) = RepoAlias(url, RepoKind.LNREADER)
        val vegaOfficial = vega(
            "https://raw.githubusercontent.com/Zenda-Cross/vega-providers/main/manifest.json"
        )
        fun zangetsu(url: String) = RepoAlias(url, RepoKind.ZANGETSU)
        val zangetsuOfficial = zangetsu(
            "https://raw.githubusercontent.com/Spyou/zangetsu-providers/main/index.json"
        )
        // The official LNReader plugin index (a bare-array plugins.min.json).
        val lnreaderOfficial = lnreader(
            "https://raw.githubusercontent.com/lnreader/lnreader-plugins/plugins/v3.0.0/.dist/plugins.min.json"
        )
        val everyNuvio = listOf(yoru, gowaru, phisher, allInOne, animeNuvio, hindiNuvio, michat, spidey, saimuel, mooncrown, kenneth, eclipsia)
        put("megarepo", listOf(mega))
        put("mega", listOf(mega))
        put("csrepos", listOf(mega))
        put("hikari", listOf(hikari))
        put("hikariextensions", listOf(hikari))
        put("csofficial", listOf(csOfficial))
        put("official", listOf(csOfficial))
        put("recloudstream", listOf(csOfficial))
        put("cloudstream", listOf(csOfficial))
        put("phisher", listOf(phisherCs3))
        put("phisherrepo", listOf(phisherCs3))
        put("phisher98", listOf(phisherCs3))
        put("phishercs3", listOf(phisherCs3))
        put("hexated", listOf(hexated))
        put("csx", listOf(csx))
        put("megix", listOf(csx))
        put("cnc", listOf(cnc))
        put("cncverse", listOf(cnc))
        put("aniyomi", listOf(aniyomi))
        put("aniyomicompat", listOf(aniyomi))
        put("uk", listOf(uk))
        put("italian", listOf(italian))
        put("italianprovider", listOf(italian))
        put("italiainstreaming", listOf(italiaInStreaming))
        put("diegon", listOf(italiaInStreaming))
        put("german", listOf(german))
        put("germanproviders", listOf(german))
        put("bnyro", listOf(german))
        put("turkish", listOf(turkish))
        put("kekik", listOf(turkish))
        put("indostream", listOf(indo))
        put("indo", listOf(indo))
        put("skillshare", listOf(skillshare))
        put("luna", listOf(luna))
        put("luna712", listOf(luna))
        put("redowan", listOf(redowan))
        put("bdix", listOf(redowan))
        put("dogior", listOf(dogior))
        put("karma", listOf(karma))
        put("cskarma", listOf(karma))
        put("storm", listOf(storm))
        put("stormext", listOf(storm))
        put("cinephile", listOf(cinephile))
        put("saimuelrepo", listOf(saimuelRepo))
        put("saimuelcs3", listOf(saimuelRepo))
        put("fstream", listOf(fstream))
        put("ayza", listOf(fstream))
        put("nuvio", everyNuvio)
        put("nuvioall", everyNuvio)
        put("yoru", listOf(yoru))
        put("yoruix", listOf(yoru))
        put("gowaru", listOf(gowaru))
        put("phishernuvio", listOf(phisher))
        put("allinone", listOf(allInOne))
        put("d3adlyrocket", listOf(allInOne))
        put("animenuvio", listOf(animeNuvio))
        put("allinoneanime", listOf(animeNuvio))
        put("hindinuvio", listOf(hindiNuvio))
        put("hindi", listOf(hindiNuvio))
        put("michat", listOf(michat))
        put("michat88", listOf(michat))
        put("spidey", listOf(spidey))
        put("saimuel", listOf(saimuel))
        put("saimuelbr", listOf(saimuel))
        put("mooncrown", listOf(mooncrown))
        put("kenneth", listOf(kenneth))
        put("kennethjys", listOf(kenneth))
        put("latino", listOf(kenneth))
        put("eclipsia", listOf(eclipsia))
        put("skystream", listOf(skyOfficial))
        put("skystreamplugins", listOf(skyOfficial))
        put("akash", listOf(skyOfficial))
        put("akashdh11", listOf(skyOfficial))
        put("sky", listOf(skyOfficial))
        put("skyourge", listOf(skyRouge))
        put("rougegz", listOf(skyRouge))
        put("aniyomiext", listOf(aniyomiOfficial))
        put("aniyomiextensions", listOf(aniyomiOfficial))
        put("aniyomiindex", listOf(aniyomiOfficial))
        put("aniyomiofficial", listOf(aniyomiOfficial))
        put("aniyomirepo", listOf(aniyomiOfficial))
        put("keiyoushi", listOf(keiyoushi))
        put("keyoshi", listOf(keiyoushi))
        put("manga", listOf(keiyoushi))
        put("mangarepo", listOf(keiyoushi))
        put("keiyoushimanga", listOf(keiyoushi))
        put("vega", listOf(vegaOfficial))
        put("zangetsu", listOf(zangetsuOfficial))
        put("zangetsuofficial", listOf(zangetsuOfficial))
        put("zangetsuproviders", listOf(zangetsuOfficial))
        put("spyou", listOf(zangetsuOfficial))
        put("vegarepo", listOf(vegaOfficial))
        put("vegarepos", listOf(vegaOfficial))
        put("vegaproviders", listOf(vegaOfficial))
        put("zendacross", listOf(vegaOfficial))
        put("zenda", listOf(vegaOfficial))
        put("lnreader", listOf(lnreaderOfficial))
        put("lnreaderplugins", listOf(lnreaderOfficial))
        put("lnreaderrepo", listOf(lnreaderOfficial))
        put("novels", listOf(lnreaderOfficial))
        // The official Kotatsu parser index (bundled — adding it files the
        // repo whose entries are the in-app parsers, like LNReader's index).
        fun kotatsu(url: String) = RepoAlias(url, RepoKind.KOTATSU)
        val kotatsuOfficial = kotatsu(
            com.hikari.app.kotatsu.KotatsuRegistry.OFFICIAL_REPO_URL
        )
        put("kotatsu", listOf(kotatsuOfficial))
        put("kotatsuparsers", listOf(kotatsuOfficial))
        put("kotatsuapp", listOf(kotatsuOfficial))
    }

    /** A pasted short name (case-insensitive) resolved to its repo(s), or null
     *  when the input is a real URL / unknown name. */
    private fun resolveRepoAlias(raw: String): List<RepoAlias>? {
        val key = raw.trim().lowercase()
            .removePrefix("@")
            .removeSuffix(".json")
            .trimEnd('/')
        return REPO_ALIASES[key]
    }

    private fun suggestRepoAlias(raw: String, kind: RepoKind? = null): String? {
        val typed = raw.trim().lowercase()
            .removePrefix("@")
            .removeSuffix(".json")
            .trimEnd('/')
        // Only a word can be a mistyped short name; a pasted URL never is.
        if (typed.length < 4 || typed.contains('/') || typed.contains(' ') || typed in REPO_ALIASES) {
            return null
        }
        var best: String? = null
        var bestScore = Int.MAX_VALUE
        for ((key, aliases) in REPO_ALIASES) {
            if (kind != null && aliases.none { it.kind == kind }) continue
            val score = editDistance(typed, key)
            if (score < bestScore) {
                bestScore = score
                best = key
            }
        }
        return if (best != null && bestScore <= 2) best else null
    }

    /** Optimal-string-alignment distance: Levenshtein, plus a swapped pair of
     *  neighbouring letters counting as ONE edit (Damerau). Small and bounded —
     *  it only ever runs over the short-name table, on a rejected input. */
    private fun editDistance(a: String, b: String): Int {
        val d = Array(a.length + 1) { IntArray(b.length + 1) }
        for (i in 0..a.length) d[i][0] = i
        for (j in 0..b.length) d[0][j] = j
        for (i in 1..a.length) {
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                d[i][j] = minOf(d[i - 1][j] + 1, d[i][j - 1] + 1, d[i - 1][j - 1] + cost)
                if (i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]) {
                    d[i][j] = minOf(d[i][j], d[i - 2][j - 2] + 1)
                }
            }
        }
        return d[a.length][b.length]
    }

    /** What to say when a short name matches nothing: the name we think was
     *  meant when it is a typo away, else [fallback]. */
    private fun unknownShortName(
        typed: String,
        what: String,
        fallback: String,
        kind: RepoKind? = null,
    ): String {
        val guess = suggestRepoAlias(typed, kind) ?: return fallback
        return "Unknown $what \"${typed.trim()}\" — did you mean \"$guess\"?"
    }

    /**
     * What a browser repo link ("Open with → Hikari") resolved to: an
     * installed repo/addon, or a link that needs the user to pick its engine.
     */
    data class RepoLinkResult(
        /** The stored repo (null for Stremio addons, which are providers). */
        val repo: Cs3Repo?,
        /** Set when the file fits more than one engine: the screen offers the
         *  manual add dialog prefilled instead of guessing wrong. */
        val ambiguousUrl: String? = null,
        val kinds: List<RepoKind> = emptyList(),
    )

    suspend fun addRepoLink(rawUrl: String): Result<RepoLinkResult> = withContext(Dispatchers.IO) {
        runCatching {
            var trimmed = rawUrl.trim()
            if (trimmed.startsWith("stremio://", ignoreCase = true)) {
                var rest = trimmed.substring("stremio://".length)
                rest = runCatching { java.net.URLDecoder.decode(rest, "UTF-8") }.getOrDefault(rest)
                if (!rest.startsWith("http://") && !rest.startsWith("https://")) rest = "https://" + rest
                rest = rest.substringBefore('?')
                if (!rest.trimEnd('/').endsWith("/manifest.json", ignoreCase = true)) {
                    rest = rest.trimEnd('/') + "/manifest.json"
                }
                trimmed = rest
            }
            if (!trimmed.startsWith("http://") && !trimmed.startsWith("https://")) {
                throw Exception("That link is not a repo file — it must start with http(s)://")
            }
            // The file itself, or the repo folder holding it (mirroring each
            // engine's own "or just the folder" rule).
            val lower = trimmed.substringBefore('?').lowercase()
            val base = trimmed.trimEnd('/')
            val candidates = if (lower.endsWith(".json")) listOf(trimmed)
            else listOf(
                "$base/repo.json",
                "$base/manifest.json",
                "$base/index.min.json",
            )
            var text: String? = null
            var served = trimmed
            for (c in candidates) {
                val t = Http.fetchStringRobust(c, emptyMap(), 20L).getOrNull()
                if (t != null && t.isNotBlank() && !looksLikeHtml(t)) {
                    text = t
                    served = c
                    break
                }
            }
            val body = text?.trim()
                ?: run {
                    val gh = com.hikari.app.lnreader.LnReaderPluginManager.githubRepoOf(trimmed)
                    if (gh != null) {
                        val loaded = com.hikari.app.lnreader.LnReaderPluginManager
                            .loadRepoPlugins(trimmed).getOrNull()
                        if (loaded != null && loaded.first.isNotEmpty()) {
                            val repo = addRepo(loaded.second, RepoKind.LNREADER).getOrThrow()
                            return@runCatching RepoLinkResult(repo)
                        }
                    }
                    throw Exception(
                        "Nothing readable at that link — it is not a repo file, or the host is blocking"
                    )
                }
            if (body.startsWith("{")) {
                val o = runCatching { JSONObject(body) }.getOrNull()
                    ?: throw Exception("That file is not valid JSON")
                // Stremio addon manifest.
                if (isStremioManifest(o)) {
                    addStremio(served).getOrThrow()
                    return@runCatching RepoLinkResult(null)
                }
                // Nuvio provider manifest (`scrapers` with name + filename).
                if (o.has("scrapers")) {
                    val baseUrl = served.substringBeforeLast('/')
                    val n = o.optJSONArray("scrapers")?.let { arr ->
                        (0 until arr.length()).count { i ->
                            arr.optJSONObject(i)?.let {
                                com.hikari.app.nuvio.NuvioPluginManager.repoPlugin(it, baseUrl)
                            } != null
                        }
                    } ?: 0
                    if (n > 0) {
                        val repo = addRepo(served, RepoKind.NUVIO).getOrThrow()
                        return@runCatching RepoLinkResult(repo)
                    }
                }
                // Anymex / Mangayomi index.
                if (com.hikari.app.anymex.AnymexPluginManager.looksLikeAnymex(body)) {
                    val repo = addRepo(served, RepoKind.ANYMEX).getOrThrow()
                    return@runCatching RepoLinkResult(repo)
                }
                // CloudStream vs SkyStream `plugins` list: score the entries.
                // SkyStream entries name `.sky` files (or carry packageName/id/
                // addons); CloudStream entries point at `.cs3` files (or carry
                // fileHash/authors/tvTypes). A list with no telling entries is
                // ambiguous — the screen asks instead of guessing wrong.
                val plugins = o.optJSONArray("plugins")
                if (plugins != null) {
                    var sky = 0
                    var cs = 0
                    for (i in 0 until plugins.length()) {
                        val e = plugins.optJSONObject(i) ?: continue
                        val u = e.optString("url").lowercase()
                        val skyish = u.endsWith(".sky") || e.has("packageName") ||
                            e.has("addons") || (e.has("id") && !e.has("fileHash"))
                        val csish = u.endsWith(".cs3") || e.has("fileHash") ||
                            e.has("authors") || e.has("tvTypes")
                        if (skyish && !csish) sky++ else if (csish && !skyish) cs++
                    }
                    if (sky > 0 && cs == 0) {
                        val repo = addRepo(served, RepoKind.SKYSTREAM).getOrThrow()
                        return@runCatching RepoLinkResult(repo)
                    }
                    if (cs > 0 && sky == 0) {
                        val repo = addRepo(served, RepoKind.CS3).getOrThrow()
                        return@runCatching RepoLinkResult(repo)
                    }
                    if (plugins.length() > 0) {
                        return@runCatching RepoLinkResult(
                            null,
                            ambiguousUrl = served,
                            kinds = listOf(RepoKind.CS3, RepoKind.SKYSTREAM),
                        )
                    }
                }
                throw Exception(
                    "That file does not look like a repo Hikari can auto-add — open " +
                        "Extensions and paste it into the matching box (CloudStream / " +
                        "Nuvio / SkyStream / Aniyomi / Vega / Sora / Anymex / Hikari / Stremio / LNReader)"
                )
            }
            if (body.startsWith("[")) {
                // Aniyomi / Mihon index (bare array with pkg + apk entries).
                val aniyomiCount = runCatching {
                    com.hikari.app.aniyomi.AniyomiExtensionManager.indexEntries(body)?.length() ?: 0
                }.getOrDefault(0)
                if (aniyomiCount > 0) {
                    val repo = addAniyomiRepo(served).getOrThrow()
                    return@runCatching RepoLinkResult(repo)
                }
                // LNReader plugin index (bare array of novel sources).
                val lnReader = runCatching {
                    if (com.hikari.app.lnreader.LnReaderPluginManager.looksLikeLnReader(body)) {
                        com.hikari.app.lnreader.LnReaderPluginManager.repoPlugins(body, served)
                    } else emptyList()
                }.getOrDefault(emptyList())
                if (lnReader.isNotEmpty()) {
                    val repo = addRepo(served, RepoKind.LNREADER).getOrThrow()
                    return@runCatching RepoLinkResult(repo)
                }
                // Vega provider manifest (bare array of providers).
                val vega = runCatching {
                    com.hikari.app.providers.vega.VegaPluginManager.repoPlugins(body, served)
                }.getOrDefault(emptyList())
                if (vega.isNotEmpty()) {
                    val repo = addRepo(served, RepoKind.VEGA).getOrThrow()
                    return@runCatching RepoLinkResult(repo)
                }
                val zg = runCatching {
                    com.hikari.app.zangetsu.ZangetsuPluginManager.repoPlugins(body, served)
                }.getOrDefault(emptyList())
                if (zg.isNotEmpty()) {
                    val repo = addRepo(served, RepoKind.ZANGETSU).getOrThrow()
                    return@runCatching RepoLinkResult(repo)
                }
                throw Exception(
                    "That file is a JSON array Hikari does not recognise — Aniyomi " +
                        "indexes, Vega manifests, Zangetsu manifests and LNReader indexes are supported"
                )
            }
            throw Exception("That file is not a repo Hikari understands (not JSON)")
        }
    }

    /** A Stremio addon manifest: id + version + resources/catalogs/types, and
     *  none of the repo keys the other engines use. */
    private fun isStremioManifest(o: JSONObject): Boolean {
        if (!o.has("id") || !o.has("version")) return false
        if (o.has("plugins") || o.has("scrapers")) return false
        return o.has("resources") || o.has("catalogs") || o.has("types")
    }

    private suspend fun addRepo(rawUrl: String, kind: RepoKind): Result<Cs3Repo> {
        val trimmed = rawUrl.trim()
        resolveRepoAlias(trimmed)?.let { aliases ->
            var first: Cs3Repo? = null
            var lastError: Throwable? = null
            for (alias in aliases) {
                val result = if (alias.kind == RepoKind.ANIYOMI) addAniyomiRepoUrl(alias.url)
                else addRepoUrl(alias.url, alias.kind)
                val added = result.getOrNull()
                if (added != null) {
                    if (first == null) first = added
                } else {
                    lastError = result.exceptionOrNull()
                }
            }
            return first?.let { Result.success(it) }
                ?: Result.failure(lastError ?: Exception("Could not add \"$trimmed\""))
        }
        if (!trimmed.startsWith("http://") && !trimmed.startsWith("https://")) {
            return Result.failure(
                Exception(
                    unknownShortName(
                        trimmed,
                        "short name",
                        "Must start with http(s):// — or a short name (megarepo, hikari, nuvio, …)",
                    )
                )
            )
        }
        return addRepoUrl(trimmed, kind)
    }

    private suspend fun addRepoUrl(url: String, kind: RepoKind): Result<Cs3Repo> {
        // A Nuvio repo and a Vega repo both index themselves with a
        // `manifest.json`; every other kind publishes `repo.json`.
        val file = if (kind == RepoKind.NUVIO || kind == RepoKind.VEGA) "manifest.json" else "repo.json"
        return withContext(Dispatchers.IO) {
            runCatching {
                if (kind == RepoKind.SEANIME) {
                    val parsed = com.hikari.app.providers.seanime.SeanimeParser
                        .fetchRepo(url).getOrElse { throw it }
                    val repo = Cs3Repo(
                        url = url.trim(),
                        name = niceRepoName(url.trim(), parsed.name),
                        description = "Seanime extensions",
                        kind = RepoKind.SEANIME,
                    )
                    lastGoodRepoUrl = url.trim()
                    duplicateRepoAdd = store.repos().any {
                        com.hikari.app.data.SourceUrls.repoKey(it.url) ==
                            com.hikari.app.data.SourceUrls.repoKey(url.trim())
                    }
                    store.addCs3Repo(repo)
                    val saved = store.repos().firstOrNull {
                        com.hikari.app.data.SourceUrls.repoKey(it.url) ==
                            com.hikari.app.data.SourceUrls.repoKey(repo.url)
                    }
                    repos.value = store.repos()
                    return@withContext Result.success(saved ?: repo)
                }
                if (kind == RepoKind.KOTATSU) {
                    // The "kotatsu" shorthand (and the upstream page itself)
                    // is the BUNDLED index — the official kotatsu-parsers code
                    // ships inside the app, so there is no file to fetch for
                    // it. ANY other link must BE a Kotatsu parser list (a
                    // `{"sites": [...]}` file like the community kototoro /
                    // hany18h lists): it is fetched like every other engine's
                    // index, and opening the repo lists THAT repo's entries —
                    // filing every link against the bundled set is exactly the
                    // reported "different repo, same 882 sources" bug.
                    val kt = url.trim()
                    val official =
                        com.hikari.app.kotatsu.KotatsuRegistry.OFFICIAL_REPO_URL
                    if (kt.equals("kotatsu", ignoreCase = true) ||
                        kt.trimEnd('/').equals(official, ignoreCase = true)
                    ) {
                        val entries =
                            com.hikari.app.kotatsu.KotatsuRegistry.repoPlugins()
                        if (entries.isEmpty()) {
                            throw Exception("The bundled Kotatsu index is empty — update the app")
                        }
                        val repo = Cs3Repo(
                            url = official,
                            name = niceRepoName(
                                official,
                                com.hikari.app.kotatsu.KotatsuRegistry.OFFICIAL_REPO_NAME,
                            ),
                            description = com.hikari.app.kotatsu.KotatsuRegistry.OFFICIAL_REPO_DESC,
                            kind = kind,
                        )
                        lastGoodRepoUrl = official
                        duplicateRepoAdd = store.repos().any {
                            com.hikari.app.data.SourceUrls.repoKey(it.url) ==
                                com.hikari.app.data.SourceUrls.repoKey(official)
                        }
                        store.addCs3Repo(repo)
                        val saved = store.repos().firstOrNull {
                            com.hikari.app.data.SourceUrls.repoKey(it.url) ==
                                com.hikari.app.data.SourceUrls.repoKey(repo.url)
                        }
                        repos.value = store.repos()
                        return@withContext Result.success(saved ?: repo)
                    }
                    var ktText: String? = null
                    var ktGood = kt
                    for (c in listOfNotNull(kt, jsDelivrMirror(kt))) {
                        val body = Http.fetchStringRobust(c, emptyMap(), 30L).getOrNull()
                        if (body != null && body.isNotBlank() && !looksLikeHtml(body)) {
                            ktText = body
                            ktGood = c
                            break
                        }
                    }
                    val ktBody = ktText
                        ?: throw Exception("Could not fetch repo: $kt")
                    val ktSites =
                        com.hikari.app.kotatsu.KotatsuRegistry.parseSiteIndex(ktBody)
                    if (ktSites == null) {
                        val aniyomiCount = runCatching {
                            com.hikari.app.aniyomi.AniyomiExtensionManager
                                .indexEntries(ktBody)?.length() ?: 0
                        }.getOrDefault(0)
                        if (aniyomiCount > 0) {
                            throw Exception("That file is an Aniyomi/Mihon index — add it as an Aniyomi repo instead")
                        }
                        throw Exception("That file lists no Kotatsu sources — a Kotatsu repo is a {\"sites\": [...]} parser list")
                    }
                    if (ktSites.isEmpty()) {
                        throw Exception("That file lists no Kotatsu sources")
                    }
                    val repo = Cs3Repo(
                        url = ktGood,
                        name = niceRepoName(kt, ""),
                        description = "Kotatsu parser repository (${ktSites.size} sources)",
                        kind = kind,
                    )
                    lastGoodRepoUrl = ktGood
                    duplicateRepoAdd = store.repos().any {
                        com.hikari.app.data.SourceUrls.repoKey(it.url) ==
                            com.hikari.app.data.SourceUrls.repoKey(ktGood)
                    }
                    store.addCs3Repo(repo)
                    val saved = store.repos().firstOrNull {
                        com.hikari.app.data.SourceUrls.repoKey(it.url) ==
                            com.hikari.app.data.SourceUrls.repoKey(repo.url)
                    }
                    repos.value = store.repos()
                    return@withContext Result.success(saved ?: repo)
                }
                val text = fetchRepoRaw(url, file, ua = if (kind == RepoKind.NUVIO) Http.NUVIO_UA else null)
                    .getOrElse { throw it }
                val name: String
                val description: String
                // Hoisted for the bundle check at the tail of this function: a
                // Vega manifest has no JSONObject at all (see below).
                var obj: JSONObject? = null
                if (kind == RepoKind.SORA) {
                    val loaded = com.hikari.app.sora.SoraPluginManager
                        .loadRepoPlugins(url).getOrElse { err ->
                            if ((err.message ?: "").contains("lists no Sora sources")) {
                                val body = Http.fetchStringRobust(url, emptyMap(), 15L).getOrNull()
                                val aniyomiCount = runCatching {
                                    com.hikari.app.aniyomi.AniyomiExtensionManager
                                        .indexEntries(body ?: "")?.length() ?: 0
                                }.getOrDefault(0)
                                if (aniyomiCount > 0) {
                                    throw Exception("That file is an Aniyomi/Mihon index — add it as an Aniyomi repo instead")
                                }
                            }
                            throw err
                        }
                    val plugins = loaded.first
                    val soraGood = loaded.second
                    val repo = Cs3Repo(
                        url = soraGood,
                        name = niceRepoName(url, ""),
                        description = "Sora (AnymeX) source repository",
                        kind = kind,
                    )
                    lastGoodRepoUrl = soraGood
                    store.addCs3Repo(repo)
                    val saved = store.repos().firstOrNull {
                        com.hikari.app.data.SourceUrls.repoKey(it.url) ==
                            com.hikari.app.data.SourceUrls.repoKey(repo.url)
                    }
                    repos.value = store.repos()
                    return@withContext Result.success(saved ?: repo)
                }
                if (kind == RepoKind.ANYMEX) {
                    val axCandidates = listOfNotNull(url, jsDelivrMirror(url))
                    var axText: String? = null
                    var axGood = url
                    for (c in axCandidates) {
                        val body = Http.fetchStringRobust(c, emptyMap(), 30L).getOrNull()
                        if (body != null && !looksLikeHtml(body)) {
                            axText = body
                            axGood = c
                            break
                        }
                    }
                    val axBody = axText
                        ?: throw Exception("Could not fetch repo: $url")
                    val axPlugins = com.hikari.app.anymex.AnymexPluginManager
                        .repoPlugins(axBody, axGood)
                    if (axPlugins.isEmpty()) {
                        throw Exception("That file lists no Anymex extensions")
                    }
                    val repo = Cs3Repo(
                        url = axGood,
                        name = niceRepoName(url, ""),
                        description = "Anymex (Mangayomi) extension repository",
                        kind = kind,
                    )
                    lastGoodRepoUrl = axGood
                    store.addCs3Repo(repo)
                    val saved = store.repos().firstOrNull {
                        com.hikari.app.data.SourceUrls.repoKey(it.url) ==
                            com.hikari.app.data.SourceUrls.repoKey(repo.url)
                    }
                    repos.value = store.repos()
                    return@withContext Result.success(saved ?: repo)
                }
                if (kind == RepoKind.ZANGETSU) {
                    // A Zangetsu manifest is the index.json file itself
                    // (`{sources: [...]}`) — the pasted URL names the file,
                    // so it is fetched as-given (plus the jsDelivr mirror),
                    // never with a filename appended.
                    val zgCandidates = listOfNotNull(url, jsDelivrMirror(url))
                    var zgText: String? = null
                    var zgGood = url
                    for (c in zgCandidates) {
                        val body = Http.fetchStringRobust(c, emptyMap(), 30L).getOrNull()
                        if (body != null && !looksLikeHtml(body)) {
                            zgText = body
                            zgGood = c
                            break
                        }
                    }
                    val zgBody = zgText
                        ?: throw Exception("Could not fetch repo: $url")
                    val zgPlugins = com.hikari.app.zangetsu.ZangetsuPluginManager
                        .repoPlugins(zgBody, zgGood)
                    if (zgPlugins.isEmpty()) {
                        throw Exception("That file lists no Zangetsu sources")
                    }
                    val repo = Cs3Repo(
                        url = zgGood,
                        name = niceRepoName(url, ""),
                        description = "Zangetsu source repository",
                        kind = kind,
                    )
                    lastGoodRepoUrl = zgGood
                    store.addCs3Repo(repo)
                    val saved = store.repos().firstOrNull {
                        com.hikari.app.data.SourceUrls.repoKey(it.url) ==
                            com.hikari.app.data.SourceUrls.repoKey(repo.url)
                    }
                    repos.value = store.repos()
                    return@withContext Result.success(saved ?: repo)
                }
                if (kind == RepoKind.LNREADER) {
                    val loaded = com.hikari.app.lnreader.LnReaderPluginManager
                        .loadRepoPlugins(url).getOrElse { throw it }
                    if (loaded.first.isEmpty()) {
                        throw Exception("That file lists no LNReader sources")
                    }
                    val repo = Cs3Repo(
                        url = loaded.second,
                        name = niceRepoName(loaded.second, ""),
                        description = "LNReader novel-source repository",
                        kind = kind,
                    )
                    lastGoodRepoUrl = loaded.second
                    store.addCs3Repo(repo)
                    val saved = store.repos().firstOrNull {
                        com.hikari.app.data.SourceUrls.repoKey(it.url) ==
                            com.hikari.app.data.SourceUrls.repoKey(repo.url)
                    }
                    repos.value = store.repos()
                    return@withContext Result.success(saved ?: repo)
                }
                if (kind == RepoKind.VEGA) {
                    val plugins = com.hikari.app.providers.vega.VegaPluginManager
                        .repoPlugins(text, lastGoodRepoUrl)
                    if (plugins.isEmpty()) {
                        throw Exception("That manifest.json lists no Vega providers")
                    }
                    name = niceRepoName(url, "")
                    description = "Vega provider repository"
                } else {
                    obj = runCatching { JSONObject(text) }.getOrElse {
                        throw Exception("Invalid $file: ${it.message}")
                    }
                    name = niceRepoName(url, obj.optString("name"))
                    description = PromoGuard.cleanText(obj.optString("description"))
                }
                val repo = Cs3Repo(
                    url = lastGoodRepoUrl,
                    name = name,
                    description = description,
                    kind = kind,
                )
                // Adding a repo that is already in the list (same repo — the
                // URL spelling may differ: refs/heads vs plain branch, the
                // jsDelivr mirror) must not grow a second copy: that copy's
                // extensions all looked uninstalled again while the originals
                // kept working on Home. The store merges it into the one entry
                // it belongs to; report which of the two happened so the dialog
                // can say "already added" instead of "added".
                // Repo identity, not file identity: the SAME repository on
                // another branch is still the same repository (see
                // [SourceUrls.repoKey]) — that is the reported "I added the same
                // repo link and it made a second folder".
                val key = SourceUrls.repoKey(repo.url)
                val previous = store.repos().firstOrNull { SourceUrls.repoKey(it.url) == key }
                duplicateRepoAdd = previous != null
                store.addCs3Repo(repo)
                val savedUrl = store.repos().firstOrNull { SourceUrls.repoKey(it.url) == key }?.url
                if (previous != null && savedUrl != null && previous.url != savedUrl) {
                    pluginsByRepo.value[previous.url]?.let { list ->
                        pluginsByRepo.value = pluginsByRepo.value - previous.url + (savedUrl to list)
                    }
                    repoState.value[previous.url]?.let { st ->
                        repoState.value = repoState.value - previous.url + (savedUrl to st)
                    }
                }
                if (obj != null && isMegaBundle(obj)) {
                    markBundle(repo.url)
                    importMegaRepos()
                }
                val saved = store.repos().firstOrNull { SourceUrls.repoKey(it.url) == key }
                repos.value = store.repos()
                saved ?: repo
            }
        }
    }

    suspend fun removeCs3Repo(url: String) {
        store.removeCs3Repo(url)
        repos.value = store.repos()
        pluginsByRepo.value = pluginsByRepo.value - url
        repoState.value = repoState.value - url
    }

    suspend fun refreshRepoPlugins(repo: Cs3Repo) {
        repoState.value = repoState.value + (repo.url to RepoLoadState(loading = true, error = null))
        try {
            val (plugins, meta) = withTimeoutOrNull(REPO_LOAD_CEILING_MS) {
                withContext(Dispatchers.IO) { fetchRepoPlugins(repo) }
            } ?: throw Exception("This repo took too long to load — tap refresh to try again")
            // Repos imported from a mega-bundle land with a URL-ish name; once
            // its repo.json is actually fetched, replace that with the real
            // name/description so the list shows "owner/repo" instead of a URL.
            val refreshed = meta ?: repo
            if (refreshed != repo) store.seedCs3Repo(refreshed)
            pluginsByRepo.value = pluginsByRepo.value + (repo.url to plugins)
            repoState.value = repoState.value + (repo.url to RepoLoadState(loading = false))
            // A Mega-style bundle import may have added repos to the store.
            repos.value = store.repos()
        } catch (e: Exception) {
            repoState.value = repoState.value + (repo.url to RepoLoadState(loading = false, error = e.message))
        }
    }

    /** A readable repo label: the repo.json's own name, else "owner/repo" from
     *  the URL (works for github.com, raw.githubusercontent.com, Gitea/GitLab),
     *  else the bare host. Never a full URL. */
    private fun niceRepoName(url: String, fromJson: String): String {
        if (fromJson.isNotBlank()) return fromJson
        val m = Regex("^https?://([^/]+)/(.*)$").find(url.trim())
        if (m != null) {
            val segs = m.groupValues[2].split('?', '#')[0]
                .trimEnd('/')
                .split('/')
                .filter { it.isNotBlank() }
            if (segs.size >= 2) return "${segs[0]}/${segs[1]}"
        }
        return url.removePrefix("https://").removePrefix("http://").trimEnd('/')
    }

    /** A repo index that was found and parsed: its plugins, the URL that served
     *  it, and the repo's own name when that index carries one. */
    private class AniyomiIndex(
        val servedUrl: String,
        val plugins: List<Cs3RepoPlugin>,
        val name: String,
    )

    private suspend fun loadAniyomiIndex(url: String, knownName: String = ""): AniyomiIndex? {
        val mgr = com.hikari.app.aniyomi.AniyomiExtensionManager
        for (candidate in mgr.indexCandidatesFor(url)) {
            val arr: org.json.JSONArray
            val jsonName: String
            if (candidate.endsWith(".pb", ignoreCase = true)) {
                val bytes = com.hikari.app.net.Http
                    .fetchBytesCancellable(candidate, readTimeoutSec = 60)
                    ?: continue
                val decoded = mgr.pbIndex(bytes) ?: continue
                arr = decoded.entries
                jsonName = decoded.name
            } else {
                val text = fetchRepoRaw(
                    candidate,
                    ANIYOMI_INDEX,
                    remember = false,
                    // A Mihon index can be a 1.5 MB JSON file (keiyoushi's is);
                    // 30s per read is not always enough for it on a slow phone.
                    readSec = 60,
                ).getOrNull() ?: continue
                arr = mgr.indexEntries(text) ?: continue
                jsonName = indexNameOf(text)
            }
            if (arr.length() == 0) continue
            if (mgr.looksLikeStub(arr)) continue
            val baseUrl = mgr.indexDirFor(candidate)
            val out = LinkedHashMap<String, Cs3RepoPlugin>()
            for (i in 0 until arr.length()) {
                arr.optJSONObject(i)?.let { o ->
                    mgr.repoPlugin(o, baseUrl)?.let { p -> out[p.url] = p }
                }
            }
            if (out.isEmpty()) continue
            val name = if (jsonName.isNotBlank() && !knownName.startsWith(jsonName, true)) jsonName else ""
            return AniyomiIndex(candidate, out.values.toList(), name)
        }
        return null
    }

    /** The index's own `name` field (keiyoushi's is "Keiyoushi"), or "" when the
     *  index is a bare array / carries no name. */
    private fun indexNameOf(text: String): String = runCatching {
        JSONObject(text).optString("name").trim()
    }.getOrDefault("")

    private suspend fun fetchRepoPlugins(repo: Cs3Repo): Pair<List<Cs3RepoPlugin>, Cs3Repo?> {
        if (repo.kind == RepoKind.ANIYOMI) {
            // A Mihon/Aniyomi repo is fetched through its candidate index files
            // rather than one fixed file name — see [loadAniyomiIndex].
            val loaded = loadAniyomiIndex(repo.url, repo.name)
                ?: run {
                    val tried = com.hikari.app.aniyomi.AniyomiExtensionManager
                        .indexCandidatesFor(repo.url).size
                    throw Exception(
                        "Could not fetch repo: no extension list at ${repo.url} " +
                            "(tried $tried index file names)"
                    )
                }
            val meta = if (loaded.name.isNotBlank() && loaded.name != repo.name) {
                repo.copy(name = loaded.name)
            } else null
            return loaded.plugins to meta
        }
        if (repo.kind == RepoKind.VEGA) {
            // A Vega repo's manifest is a bare array of provider entries — not
            // the `{plugins: […]}` shape every other JSON kind uses — so it has
            // its own parser (VegaPluginManager.repoPlugins) and no name field.
            val text = fetchRepoRaw(repo.url, "manifest.json", remember = false)
                .getOrElse { throw Exception("Could not fetch repo: ${it.message}") }
            val out = LinkedHashMap<String, Cs3RepoPlugin>()
            com.hikari.app.providers.vega.VegaPluginManager.repoPlugins(text, repo.url)
                .forEach { out[it.url] = it }
            return out.values.toList() to null
        }
        if (repo.kind == RepoKind.ZANGETSU) {
            val candidatesZg = listOfNotNull(repo.url, jsDelivrMirror(repo.url))
            var lastErrZg: Throwable? = null
            for (c in candidatesZg) {
                val text = Http.fetchStringRobust(c, emptyMap(), 30L).getOrNull()
                if (text == null || looksLikeHtml(text)) {
                    lastErrZg = Exception("Could not fetch repo")
                    continue
                }
                val plugins = com.hikari.app.zangetsu.ZangetsuPluginManager.repoPlugins(text, c)
                if (plugins.isNotEmpty()) return plugins to null
                lastErrZg = Exception("That file lists no Zangetsu sources")
            }
            throw lastErrZg ?: Exception("Could not fetch repo: ${repo.url}")
        }
        if (repo.kind == RepoKind.LNREADER) {
            // An LNReader repo's index is a bare array of novel sources (see
            // LnReaderPluginManager.repoPlugins); a stored GitHub page URL
            // re-resolves to its current index on every refresh, so a
            // versioned path never rots.
            val loaded = com.hikari.app.lnreader.LnReaderPluginManager
                .loadRepoPlugins(repo.url).getOrElse { throw it }
            return loaded.first to null
        }
        if (repo.kind == RepoKind.KOTATSU) {
            // The official repo is the BUNDLED index (no fetch — the parser
            // code ships inside the app). Every other Kotatsu repo is its own
            // fetched `{"sites": [...]}` parser list (see
            // KotatsuRegistry.pluginsForRepo), re-read from its stored URL on
            // every refresh like every other engine — so two different repo
            // links can never show the same sources.
            val officialUrl =
                com.hikari.app.kotatsu.KotatsuRegistry.OFFICIAL_REPO_URL
            if (repo.url.trim().equals("kotatsu", ignoreCase = true) ||
                repo.url.trim().trimEnd('/').equals(officialUrl, ignoreCase = true)
            ) {
                return com.hikari.app.kotatsu.KotatsuRegistry.repoPlugins() to null
            }
            var lastErrKt: Throwable? = null
            for (c in listOfNotNull(repo.url, jsDelivrMirror(repo.url))) {
                val text = Http.fetchStringRobust(c, emptyMap(), 30L).getOrNull()
                if (text == null || looksLikeHtml(text)) {
                    lastErrKt = Exception("Could not fetch repo")
                    continue
                }
                val sites =
                    com.hikari.app.kotatsu.KotatsuRegistry.parseSiteIndex(text)
                if (sites == null) {
                    lastErrKt = Exception("That file is not a Kotatsu parser list")
                    continue
                }
                if (sites.isEmpty()) {
                    lastErrKt = Exception("That file lists no Kotatsu sources")
                    continue
                }
                return com.hikari.app.kotatsu.KotatsuRegistry.pluginsForRepo(text) to null
            }
            throw lastErrKt ?: Exception("Could not fetch repo: ${repo.url}")
        }
        if (repo.kind == RepoKind.ANYMEX) {
            val candidatesAx = listOfNotNull(repo.url, jsDelivrMirror(repo.url))
            var lastErrAx: Throwable? = null
            for (c in candidatesAx) {
                val text = Http.fetchStringRobust(c, emptyMap(), 30L).getOrNull()
                if (text == null || looksLikeHtml(text)) {
                    lastErrAx = Exception("Could not fetch repo")
                    continue
                }
                val plugins = com.hikari.app.anymex.AnymexPluginManager.repoPlugins(text, c)
                if (plugins.isNotEmpty()) return plugins to null
                lastErrAx = Exception("That file lists no Anymex extensions")
            }
            throw lastErrAx ?: Exception("Could not fetch repo: ${repo.url}")
        }
        if (repo.kind == RepoKind.SEANIME) {
            val parsed = com.hikari.app.providers.seanime.SeanimeParser
                .fetchRepo(repo.url).getOrElse { throw it }
            return parsed.plugins to null
        }
        if (repo.kind == RepoKind.SORA) {
            val loaded = com.hikari.app.sora.SoraPluginManager
                .loadRepoPlugins(repo.url).getOrElse { throw it }
            return loaded.first to null
        }
        val file = when (repo.kind) {
            RepoKind.NUVIO -> "manifest.json"
            else -> "repo.json"
        }
        val text = fetchRepoRaw(
            repo.url, file,
            ua = if (repo.kind == RepoKind.NUVIO) Http.NUVIO_UA else null,
            // Several of these run at once (see loadReposIfNeeded) — this fetch
            // is only after the body.
            remember = false,
        )
            .getOrElse { throw Exception("Could not fetch repo: ${it.message}") }
        val root = runCatching { JSONObject(text) }.getOrElse { err ->
            val axPlugins = runCatching {
                com.hikari.app.anymex.AnymexPluginManager.repoPlugins(text, repo.url)
            }.getOrDefault(emptyList())
            if (axPlugins.isNotEmpty()) {
                runCatching {
                    store.removeCs3Repo(repo.url)
                    store.addCs3Repo(repo.copy(kind = RepoKind.ANYMEX))
                }
                repos.value = store.repos()
                return axPlugins to null
            }
            val vegaPlugins = runCatching {
                com.hikari.app.providers.vega.VegaPluginManager.repoPlugins(text, repo.url)
            }.getOrDefault(emptyList())
            if (vegaPlugins.isNotEmpty()) {
                runCatching {
                    store.removeCs3Repo(repo.url)
                    store.addCs3Repo(repo.copy(kind = RepoKind.VEGA))
                }
                repos.value = store.repos()
                return vegaPlugins to null
            }
            val zgPlugins = runCatching {
                com.hikari.app.zangetsu.ZangetsuPluginManager.repoPlugins(text, repo.url)
            }.getOrDefault(emptyList())
            if (zgPlugins.isNotEmpty()) {
                runCatching {
                    store.removeCs3Repo(repo.url)
                    store.addCs3Repo(repo.copy(kind = RepoKind.ZANGETSU))
                }
                repos.value = store.repos()
                return vegaPlugins to null
            }
            throw Exception("Invalid $file: ${err.message}")
        }
        if (repo.kind == RepoKind.NUVIO) {
            // A nuvio manifest lists providers under `scrapers`, each served at
            // baseUrl/filename where baseUrl = manifest URL minus /manifest.json.
            val out = LinkedHashMap<String, Cs3RepoPlugin>()
            val baseUrl = repo.url.substringBeforeLast('/')
            root.optJSONArray("scrapers")?.let { arr ->
                for (i in 0 until arr.length()) {
                    arr.optJSONObject(i)?.let {
                        com.hikari.app.nuvio.NuvioPluginManager.repoPlugin(it, baseUrl)
                            ?.let { p -> out[p.url] = p }
                    }
                }
            }
            val name = niceRepoName(repo.url, root.optString("name"))
            val description = PromoGuard.cleanText(root.optString("description"))
            val icon = root.optString("iconUrl").trim()
            val meta = if (name != repo.name || description != repo.description || (icon.isNotBlank() && icon != repo.iconUrl))
                repo.copy(name = name, description = description, iconUrl = icon.ifBlank { repo.iconUrl })
            else null
            return out.values.toList() to meta
        }
        val out = LinkedHashMap<String, Cs3RepoPlugin>()
        root.optJSONArray("plugins")?.let { arr ->
            for (i in 0 until arr.length()) {
                arr.optJSONObject(i)?.let { parsePlugin(it)?.let { p -> out[p.url] = p } }
            }
        }
        if (repo.kind == RepoKind.SKYSTREAM) {
            // A SkyStream repo lists its extensions either inline (`plugins`),
            // through one or more `pluginLists` files (the official repo's
            // dist/plugins.json), or as nested `repos` (repo.json URLs). Each
            // entry names a `.sky` to download; entries only carry a
            // `packageName` when they have no `name`, which is why they are
            // mapped through the SkyStream manager rather than parsePlugin.
            val sky = LinkedHashMap<String, Cs3RepoPlugin>()
            fun addSky(arr: JSONArray?) {
                if (arr == null) return
                for (i in 0 until arr.length()) {
                    arr.optJSONObject(i)?.let { o ->
                        com.hikari.app.skystream.SkyStreamPluginManager.repoPlugin(o, "")
                            ?.let { p -> sky[p.url] = p }
                    }
                }
            }
            addSky(root.optJSONArray("plugins"))
            root.optJSONArray("pluginLists")?.let { lists ->
                for (i in 0 until lists.length()) {
                    val listUrl = lists.optString(i).ifBlank { null } ?: continue
                    val listText = Http.fetchStringRobust(listUrl).getOrNull() ?: continue
                    addSky(runCatching { JSONArray(listText) }.getOrNull())
                }
            }
            root.optJSONArray("repos")?.let { nested ->
                for (i in 0 until nested.length()) {
                    val nestedUrl = nested.optString(i).ifBlank { null } ?: continue
                    val nestedText = Http.fetchStringRobust(nestedUrl).getOrNull() ?: continue
                    val nestedRoot = runCatching { JSONObject(nestedText) }.getOrNull() ?: continue
                    addSky(nestedRoot.optJSONArray("plugins"))
                    nestedRoot.optJSONArray("pluginLists")?.let { lists ->
                        for (j in 0 until lists.length()) {
                            val listUrl = lists.optString(j).ifBlank { null } ?: continue
                            val listText = Http.fetchStringRobust(listUrl).getOrNull() ?: continue
                            addSky(runCatching { JSONArray(listText) }.getOrNull())
                        }
                    }
                }
            }
            val name = niceRepoName(repo.url, root.optString("name"))
            val description = PromoGuard.cleanText(root.optString("description"))
            val icon = root.optString("iconUrl").trim()
            val meta = if (name != repo.name || description != repo.description || (icon.isNotBlank() && icon != repo.iconUrl))
                repo.copy(name = name, description = description, iconUrl = icon.ifBlank { repo.iconUrl })
            else null
            return sky.values.toList() to meta
        }
        root.optJSONArray("pluginLists")?.let { lists ->
            for (i in 0 until lists.length()) {
                val listUrl = lists.optString(i).ifBlank { null } ?: continue
                val listText = Http.fetchStringRobust(listUrl).getOrNull() ?: continue
                val arr = runCatching { JSONArray(listText) }.getOrNull() ?: continue
                for (j in 0 until arr.length()) {
                    arr.optJSONObject(j)?.let { parsePlugin(it)?.let { p -> out[p.url] = p } }
                }
            }
        }
        if (isMegaBundle(root) || out.values.any { it.name == "MegaProvider" }) {
            markBundle(repo.url)
            importMegaRepos()
            return emptyList<Cs3RepoPlugin>() to null
        }
        val name = niceRepoName(repo.url, root.optString("name"))
        val description = PromoGuard.cleanText(root.optString("description"))
        val icon = root.optString("iconUrl").trim()
        val meta = if (name != repo.name || description != repo.description || (icon.isNotBlank() && icon != repo.iconUrl))
            repo.copy(name = name, description = description, iconUrl = icon.ifBlank { repo.iconUrl })
        else null
        return out.values.toList() to meta
    }

    private val MEGA_REPOS_DB =
        "https://raw.githubusercontent.com/recloudstream/cs-repos/master/repos-db.json"

    /** Fired when [url] is discovered to be a bundle repo (see [isMegaBundle]). */
    private fun markBundle(url: String) {
        if (url.isBlank()) return
        bundleRepos.value = bundleRepos.value + url
    }

    /** True for the self-similarity/MegaRepo style "add every repo" bundle. */
    private fun isMegaBundle(root: JSONObject): Boolean {
        val name = root.optString("name")
        return name.contains("mega", true) && name.contains("repo", true)
    }

    private val MEGA_FALLBACK_REPOS: List<String> = listOf(
        "https://raw.githubusercontent.com/recloudstream/extensions/master/repo.json",
        "https://raw.githubusercontent.com/CranberrySoup/AniyomiCompatExtension/master/repo.json",
        "https://raw.githubusercontent.com/Gian-Fr/ItalianProvider/builds/repo.json",
        "https://raw.githubusercontent.com/CakesTwix/cloudstream-extensions-uk/master/repo.json",
        "https://raw.githubusercontent.com/techtanic/SkillShare-Repo/builds/repo.json",
        "https://raw.githubusercontent.com/SaurabhKaperwan/CSX/builds/CS.json",
        "https://git.disroot.org/ayza/FStream/raw/branch/main/repo.json",
        "https://raw.githubusercontent.com/phisher98/cloudstream-extensions-phisher/refs/heads/builds/repo.json",
        "https://raw.githubusercontent.com/NivinCNC/CNCVerse-Cloud-Stream-Extension/refs/heads/builds/CNC.json",
        "https://raw.githubusercontent.com/Luna712/Luna712-CloudStream-Extensions/master/repo.json",
        "https://raw.githubusercontent.com/redowan99/Redowan-CloudStream/master/repo.json",
        "https://raw.githubusercontent.com/Abodabodd/re-3arabi/refs/heads/main/repo",
        "https://raw.githubusercontent.com/doGior/doGiorsHadEnough/refs/heads/builds/repo.json",
        "https://raw.githubusercontent.com/DieGon7771/ItaliaInStreaming/builds/repo.json",
        "https://gitlab.com/tearrs/cloudstream-vietnamese/-/raw/main/repo.json",
        "https://raw.githubusercontent.com/Bnyro/GermanProviders/refs/heads/master/repo.json",
        "https://raw.githubusercontent.com/TeKuma25/IndoStream/builds/repo.json",
        "https://raw.githubusercontent.com/saimuelbr/saimuelrepo/refs/heads/main/builds/repo.json",
        "https://raw.githubusercontent.com/Kraptor123/cs-Karma/refs/heads/master/repo.json",
        "https://raw.githubusercontent.com/redblacker8/storm-ext/refs/heads/builds/repo.json",
        "https://raw.githubusercontent.com/rockhero1234/cinephile/refs/heads/builds/repo.json",
        "https://raw.githubusercontent.com/med1245/cartoonyrepo/builds/repo.json",
        "https://raw.githubusercontent.com/Reflex755/ReflexRepo/refs/heads/builds/repo.json",
        "https://raw.githubusercontent.com/KSHITIJ8473/raghav/builds/repo.json",
        "https://raw.githubusercontent.com/mouradchaouche/cloudstream-frenchrepo/main/repo.json",
        "https://raw.githubusercontent.com/yorik100/Cloudstream/refs/heads/builds/repo.json",
        "https://raw.githubusercontent.com/RVRBEAST76/allforu-repo/builds/repo.json",
    )

    /** Parses repos-db.json (or an equivalent array of URL strings / {url}
     *  objects) into (url, name) pairs. */
    private fun parseMegaRepoEntries(text: String): List<Pair<String, String>> {
        val arr = runCatching { JSONArray(text) }.getOrNull() ?: return emptyList()
        val out = ArrayList<Pair<String, String>>()
        for (i in 0 until arr.length()) {
            val entry = arr.opt(i)
            val repoUrl = when (entry) {
                is String -> entry
                is JSONObject -> entry.optString("url")
                else -> null
            } ?: continue
            if (!repoUrl.startsWith("http")) continue
            val name = (entry as? JSONObject)?.optString("name")
                ?.takeIf { it.isNotBlank() } ?: ""
            out += repoUrl to name
        }
        return out
    }

    /** True when [url] is a bundle repo rather than a real plugin repo — used
     *  so a bundle listing another bundle never re-imports itself. */
    private fun isMegaBundleUrl(url: String): Boolean {
        val u = url.lowercase()
        return u.contains("megarepo") || u.contains("mega-repo") ||
            (u.contains("mega") && u.contains("repo"))
    }

    private suspend fun importMegaRepos(): Int {
        val dbText = listOfNotNull(
            Http.fetchStringRobust(MEGA_REPOS_DB).getOrNull(),
            jsDelivrMirror(MEGA_REPOS_DB)?.let { Http.fetchStringRobust(it).getOrNull() },
        ).firstOrNull { it.isNotBlank() && !looksLikeHtml(it) }
        val entries = (dbText?.let { parseMegaRepoEntries(it) } ?: emptyList())
            .ifEmpty { MEGA_FALLBACK_REPOS.map { it to "" } }
            .filterNot { (url, _) -> isMegaBundleUrl(url) }
        val existing = store.repos().map { it.url }.toSet()
        val fresh = entries.filter { (url, _) -> url !in existing }
        val names = coroutineScope {
            fresh.map { (url, name) ->
                async(Dispatchers.IO) {
                    if (name.isNotBlank()) name else fetchRepoDisplayName(url)
                }
            }.awaitAll()
        }
        var added = 0
        for (i in fresh.indices) {
            val (url, _) = fresh[i]
            val name = names.getOrElse(i) { url }
            val ok = runCatching {
                store.addCs3Repo(Cs3Repo(url = url, name = name, kind = RepoKind.CS3))
            }.isSuccess
            if (ok) added++
        }
        return added
    }

    /** The repo.json's own name, else an owner/repo label derived from the URL. */
    private suspend fun fetchRepoDisplayName(url: String): String = withTimeoutOrNull(8_000) {
        withContext(Dispatchers.IO) {
            fetchRepoRaw(url, remember = false).getOrNull()?.let { text ->
                runCatching { JSONObject(text).optString("name").ifBlank { null } }.getOrNull()
            }
        }
    } ?: niceRepoName(url, "")

    private fun parsePlugin(o: JSONObject): Cs3RepoPlugin? {
        val name = o.optString("name").ifBlank { return null }
        val url = o.optString("url").ifBlank { return null }
        fun strings(key: String): List<String> =
            runCatching { o.getJSONArray(key) }.getOrNull()
                ?.let { a -> (0 until a.length()).mapNotNull { idx -> a.optString(idx).ifBlank { null } } }
                ?: emptyList()
        val tvTypes = strings("tvTypes")
        return Cs3RepoPlugin(
            name = name,
            description = PromoGuard.cleanText(o.optString("description")),
            url = url,
            iconUrl = o.optString("iconUrl")
                .ifBlank { o.optString("icon") }
                .ifBlank { o.optString("logo") }
                .ifBlank { null },
            authors = strings("authors"),
            version = o.optInt("version", 1),
            tvTypes = tvTypes,
            fileHash = o.optString("fileHash").ifBlank { null },
            nsfw = com.hikari.app.data.ExtensionNsfw.repoEntryNsfw(o, tvTypes),
        )
    }

    suspend fun installCs3Plugin(plugin: Cs3RepoPlugin): Result<Int> = withContext(Dispatchers.IO) {
        val bytes = Http.fetchBytesCancellable(plugin.url)
            ?: return@withContext Result.failure(Exception("Download timed out — check your connection"))
        val hash = plugin.fileHash
        if (hash != null && hash.startsWith("sha256-")) {
            val expected = hash.removePrefix("sha256-").lowercase()
            val actual = sha256Hex(bytes)
            if (actual != expected) {
                return@withContext Result.failure(
                    Exception("Checksum mismatch — the plugin file is corrupted or modified")
                )
            }
        }
        val fileName = plugin.name.substringBeforeLast('.').takeIf { it.isNotBlank() } ?: "plugin"
        installCs3Bytes(bytes, "$fileName.cs3", sourceUrl = plugin.url, iconUrl = plugin.iconUrl)
    }

    private fun sha256Hex(bytes: ByteArray): String {
        val md = java.security.MessageDigest.getInstance("SHA-256")
        return md.digest(bytes).joinToString("") { "%02x".format(it) }
    }

    private val fileHashes = java.util.concurrent.ConcurrentHashMap<String, Triple<Long, Long, String>>()

    private fun fileSha256(path: String): String? {
        val f = File(path)
        if (!f.isFile) return null
        val size = f.length()
        val modified = f.lastModified()
        fileHashes[path]?.let { (s, m, h) -> if (s == size && m == modified) return h }
        val md = java.security.MessageDigest.getInstance("SHA-256")
        try {
            java.io.FileInputStream(f).use { input ->
                val buf = ByteArray(1 shl 16)
                while (true) {
                    val n = input.read(buf)
                    if (n <= 0) break
                    md.update(buf, 0, n)
                }
            }
        } catch (e: Exception) {
            return null
        }
        val hex = md.digest().joinToString("") { "%02x".format(it) }
        fileHashes[path] = Triple(size, modified, hex)
        return hex
    }

    /** A short, stable, filename-safe digest of [s] — the stamp that gives an
     *  installed file (and the provider ids derived from its name) a per-SOURCE
     *  identity. */
    private fun shortHash(s: String): String {
        val md = java.security.MessageDigest.getInstance("SHA-1")
        return md.digest(s.toByteArray()).joinToString("") { "%02x".format(it) }.take(8)
    }

    /** True when a provider's stored [extra] and [source] name the same source
     *  file, however either is spelled (see [SourceUrls.matchKeys]). */
    private fun sourceKeyMatches(extra: String?, source: String?): Boolean {
        if (extra == null || source == null) return false
        if (!extra.startsWith("http") || !source.startsWith("http")) return false
        val wanted = SourceUrls.matchKeys(source)
        return SourceUrls.matchKeys(extra).any { it in wanted }
    }

    private fun sourceMatches(p: ProviderConfig, source: String): Boolean {
        val extra = p.extra ?: return false
        val raw = if (p.type == ProviderType.HIKARI) extra.substringBeforeLast('|') else extra
        return sourceKeyMatches(raw, source)
    }

    private fun uninstallTargets(
        all: List<ProviderConfig>,
        pluginUrl: String,
        matches: (ProviderConfig, String) -> Boolean,
    ): List<ProviderConfig> = all.filter { matches(it, pluginUrl) }

    suspend fun uninstallCs3Plugin(pluginUrl: String): Int {
        val targets = uninstallTargets(store.providers(), pluginUrl) { p, s ->
            (p.type == ProviderType.CS3 ||
                (p.type == ProviderType.MANGA &&
                    com.hikari.app.cs3.Cs3MangaProvider.isCs3MangaId(p.id))) &&
                sourceMatches(p, s)
        }
        if (targets.isEmpty()) return 0
        val ids = targets.map { it.id }.toSet()
        val paths = targets.map { it.url }.toSet()
        store.updateProviders { list -> list.filterNot { it.id in ids } }
        requestRefresh()
        withContext(Dispatchers.IO) {
            val remaining = store.providers().map { it.url }.toSet()
            val base = getApplication<Application>().filesDir.absolutePath
            paths.forEach { p ->
                if (p.startsWith(base) && p !in remaining) {
                    runCatching { File(p).delete() }
                }
            }
        }
        return targets.size
    }

    /** Installs a .hiki extension listed in a Hikari repo. */
    suspend fun installHikiPlugin(plugin: Cs3RepoPlugin): Result<Int> = withContext(Dispatchers.IO) {
        val bytes = Http.fetchBytesCancellable(plugin.url, readTimeoutSec = 60, callTimeoutSec = 90)
            ?: return@withContext Result.failure(Exception("Download timed out — check your connection"))
        val hash = plugin.fileHash
        if (hash != null && hash.startsWith("sha256-")) {
            val expected = hash.removePrefix("sha256-").lowercase()
            val actual = sha256Hex(bytes)
            if (actual != expected) {
                return@withContext Result.failure(
                    Exception("Checksum mismatch — the extension file is corrupted or modified")
                )
            }
        }
        val fileName = plugin.name.substringBeforeLast('.').takeIf { it.isNotBlank() } ?: "extension"
        installHikiBytes(bytes, "$fileName.hiki", sourceUrl = plugin.url)
    }

    fun installAllPlugins(plugins: List<Cs3RepoPlugin>, kind: RepoKind, installedUrls: Set<String>) {
        installJob?.cancel()
        runCatching {
            (getApplication() as? com.hikari.app.HikariApp)?.relieveHeapPressure("install-all")
        }
        val unit = when (kind) {
            RepoKind.HIKARI -> "extension"
            RepoKind.NUVIO -> "provider"
            RepoKind.SKYSTREAM -> "extension"
            RepoKind.ANIYOMI -> "extension"
            RepoKind.VEGA -> "provider"
            RepoKind.ZANGETSU -> "source"
            RepoKind.SORA -> "source"
            RepoKind.LNREADER -> "source"
            RepoKind.KOTATSU -> "source"
            RepoKind.SEANIME -> "extension"
                                    RepoKind.ANYMEX -> "extension"
            RepoKind.CS3 -> "plugin"
        }
        val pending = plugins.filterNot { SourceUrls.anyKeyIn(it.url, installedUrls) || isDartOnlyPlugin(it) }
        if (pending.isEmpty()) {
            val n = plugins.size
            setSuccess("All $n $unit${if (n == 1) "" else "s"} already installed")
            return
        }
        val gen = ++installGeneration
        installJob = startBackground {
            installCancelled = false
            _installRunning.value = true
            // One store transaction for the whole burst (see
            // [AppStore.beginProviderBurst]): without it every row rewrites
            // the full provider blob and every manager write lands
            // separately — that rewrite-per-row storm is what made batch
            // installs lag. requestRefresh is already suppressed while a
            // burst runs; the single refreshProvidersNow below rebuilds once.
            store.beginProviderBurst()
            var ok = 0
            val failed = java.util.Collections.synchronizedList(mutableListOf<String>())
            val okCount = java.util.concurrent.atomic.AtomicInteger(0)
            val doneCount = java.util.concurrent.atomic.AtomicInteger(0)
            try {
              try {
                clearStatus()
                // Parallel batch installer (Semaphore(4), matching KizaKu's fast
                // rolling batch model) inside one store burst transaction.
                // Progress text refreshes at most ~3x/sec to keep Compose silky.
                val lastMsgAt = java.util.concurrent.atomic.AtomicLong(0L)
                val sem = Semaphore(4)
                coroutineScope {
                    pending.map { p ->
                        async(Dispatchers.IO) {
                            if (installCancelled) return@async
                            sem.withPermit {
                                if (installCancelled) return@withPermit
                                val now = System.currentTimeMillis()
                                val prev = lastMsgAt.get()
                                val doneNow = doneCount.get()
                                if (doneNow == 0 || now - prev >= 350L) {
                                    if (lastMsgAt.compareAndSet(prev, now) || doneNow == 0) {
                                        _busyMsg.value = I18n.t("Installing %s (%s/%s)…")
                                            .replaceFirst("%s", p.name)
                                            .replaceFirst("%s", (doneNow + 1).coerceAtMost(pending.size).toString())
                                            .replaceFirst("%s", pending.size.toString())
                                    }
                                }
                                val r = runCatching {
                                    withTimeoutOrNull(45_000) {
                                        when (effectiveRepoKind(kind, p.url)) {
                                            RepoKind.CS3 -> installCs3Plugin(p)
                                            RepoKind.HIKARI -> installHikiPlugin(p)
                                            RepoKind.NUVIO -> installNuvioPlugin(p)
                                            RepoKind.SKYSTREAM -> installSkyStreamPlugin(p)
                                            RepoKind.ANIYOMI -> installAniyomiPlugin(p)
                                            RepoKind.VEGA -> installVegaPlugin(p)
                                            RepoKind.ZANGETSU -> installZangetsuPlugin(p)
                                            RepoKind.LNREADER -> installLnReaderPlugin(p)
                                            RepoKind.SORA -> installScriptPlugin(p, RepoKind.SORA)
                                            RepoKind.ANYMEX -> installScriptPlugin(p, RepoKind.ANYMEX)
                                            RepoKind.KOTATSU -> installKotatsuPlugin(p)
                                            RepoKind.SEANIME -> installSeanimePlugin(p)
                                        }
                                    }
                                }.getOrNull()
                                doneCount.incrementAndGet()
                                if (r != null && r.isSuccess) okCount.incrementAndGet() else failed.add(p.name)
                            }
                        }
                    }.awaitAll()
                }
                ok = okCount.get()
                } finally {
                    runCatching { store.endProviderBurst() }
                }
                refreshProvidersNow()
                val n = pending.size
                val plurals = if (n == 1) "" else "s"
                when {
                    installCancelled ->
                        setSuccess("Stopped — installed $ok of $n $unit$plurals")
                    failed.isEmpty() -> setSuccess("Installed $ok of $n $unit$plurals")
                    else -> setSuccess(
                        "Installed $ok of $n — failed: " +
                            failed.take(3).joinToString(", ") +
                            (if (failed.size > 3) "…" else "")
                    )
                }
            } finally {
                if (installGeneration == gen) {
                    _installRunning.value = false
                    _installStopping.value = false
                }
            }
        }
    }

    fun repairMissingExtensions() {
        if (_installRunning.value) return
        val gen = ++installGeneration
        installJob = startBackground {
            installCancelled = false
            _installRunning.value = true
            try {
                clearStatus()
                val missing = manager.providers.value.filter { isMissingFile(it) }
                if (missing.isEmpty()) {
                    setSuccess("No missing extension files — everything is installed")
                    return@startBackground
                }
                var ok = 0
                val failed = mutableListOf<String>()
                var lastRepairMsgAt = 0L
                for ((i, p) in missing.withIndex()) {
                    if (installCancelled) break
                    val nowRepair = System.currentTimeMillis()
                    if (i == 0 || i == missing.size - 1 || nowRepair - lastRepairMsgAt >= 500L) {
                        lastRepairMsgAt = nowRepair
                        _busyMsg.value = I18n.t("Repairing %s (%s/%s)…")
                            .replaceFirst("%s", p.config.name)
                            .replaceFirst("%s", (i + 1).toString())
                            .replaceFirst("%s", missing.size.toString())
                    }
                    val src = providerSourceUrl(p)
                    val plugin = src?.let { matchRepoPlugin(it) }
                    val r = if (plugin == null) null
                    else runCatching { installMatched(p, plugin) }.getOrNull()
                    if (r != null && r.isSuccess) ok++ else failed.add(p.config.name)
                }
                // The burst has settled: rebuild once, here, so the list the
                // user is looking at is right the moment the run reports done.
                refreshProvidersNow()
                val n = missing.size
                when {
                    installCancelled ->
                        setSuccess("Stopped — repaired $ok of $n")
                    failed.isEmpty() -> setSuccess("Repaired $ok of $n extensions")
                    else -> setSuccess(
                        "Repaired $ok of $n — still missing: " +
                            failed.take(3).joinToString(", ") +
                            (if (failed.size > 3) "…" else "") +
                            " (their repos may be unreachable)"
                    )
                }
            } finally {
                if (installGeneration == gen) {
                    _installRunning.value = false
                    _installStopping.value = false
                }
            }
        }
    }

    /** Re-installs one missing-file extension from its repo entry. */
    fun reinstallProvider(p: ContentProvider) {
        if (_installRunning.value) return
        installJob = startBackground {
            installCancelled = false
            _busyMsg.value = I18n.t("Reinstalling %s…").replace("%s", p.config.name)
            clearStatus()
            try {
                val src = providerSourceUrl(p)
                val plugin = src?.let { matchRepoPlugin(it) }
                if (plugin == null) {
                    setError(
                        I18n.t("No download link for %s — add its repo again, then reinstall.")
                            .replace("%s", p.config.name)
                    )
                    return@startBackground
                }
                val r = runCatching {
                    withTimeoutOrNull(300_000) { installMatched(p, plugin) }
                }.getOrNull()
                if (r != null && r.isSuccess) {
                    refreshProvidersNow()
                    setSuccess(I18n.t("Reinstalled %s").replace("%s", p.config.name))
                } else {
                    setError(I18n.t("Reinstall failed — check your connection and try again."))
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                setError(e.message ?: "Reinstall failed")
            }
        }
    }

    /** True when this installed provider's file is gone (see [pluginStatus]). */
    fun isMissing(p: ContentProvider): Boolean = isMissingFile(p)

    private fun missingFileProviders(): List<ContentProvider> =
        manager.providers.value.filter { isMissingFile(it) }

    /** The install source URL recorded for this provider (see [reloadInstalled]). */
    private fun providerSourceUrl(p: ContentProvider): String? {
        val c = p.config
        val raw = when (c.type) {
            ProviderType.HIKARI -> c.extra?.substringBeforeLast('|')
            ProviderType.CS3, ProviderType.NUVIO, ProviderType.SKYSTREAM,
            ProviderType.ANIYOMI, ProviderType.MANGA, ProviderType.ANYMEX_MANGA,
            ProviderType.VEGA, ProviderType.ZANGETSU, ProviderType.SORA,
            ProviderType.ANYMEX -> c.extra ?: c.url
            else -> null
        }.orEmpty()
        return raw.takeIf { it.startsWith("http://") || it.startsWith("https://") }
    }

    /** The repo entry this installed source came from, by URL spelling. */
    private fun matchRepoPlugin(sourceUrl: String): Cs3RepoPlugin? {
        val want = SourceUrls.matchKeys(sourceUrl)
        if (want.isEmpty()) return null
        for (plugins in pluginsByRepo.value.values) {
            for (pl in plugins) {
                if (isDartOnlyPlugin(pl)) continue
                if (SourceUrls.matchKeys(pl.url).any { it in want }) return pl
            }
        }
        return null
    }

    private suspend fun installMatched(p: ContentProvider, plugin: Cs3RepoPlugin): Result<Int> {
        return withTimeoutOrNull(300_000) {
            when (p.config.type) {
                ProviderType.NUVIO -> installNuvioPlugin(plugin)
                ProviderType.HIKARI -> installHikiPlugin(plugin)
                ProviderType.CS3 -> installCs3Plugin(plugin)
                ProviderType.SKYSTREAM -> installSkyStreamPlugin(plugin)
                ProviderType.ANIYOMI, ProviderType.MANGA, ProviderType.ANYMEX_MANGA -> {
                    val id = p.config.id
                    if (com.hikari.app.lnreader.LnReaderProvider.isLnReaderId(id)) installLnReaderPlugin(plugin)
                    else if (com.hikari.app.kotatsu.KotatsuRegistry.isKotatsuId(id)) installKotatsuPlugin(plugin)
                    else installAniyomiPlugin(plugin)
                }
                ProviderType.VEGA -> installVegaPlugin(plugin)
                ProviderType.ZANGETSU -> installZangetsuPlugin(plugin)
                ProviderType.SORA -> installScriptPlugin(plugin, RepoKind.SORA)
                ProviderType.ANYMEX -> installScriptPlugin(plugin, RepoKind.ANYMEX)
                else -> Result.failure(Exception("Unsupported extension type"))
            }
        } ?: Result.failure(Exception("Timed out"))
    }

    suspend fun adoptAdultFlags() = withContext(Dispatchers.IO) {
        val items = pluginsByRepo.value.values.flatten().map { it.url to it.nsfw }
        if (items.isEmpty()) return@withContext
        val changed = runCatching { store.markProvidersAdult(items) }.getOrDefault(false)
        if (changed) requestRefresh()
    }

    suspend fun adoptFlagsOf(plugin: Cs3RepoPlugin) {
        val changed = runCatching {
            store.markProvidersAdult(listOf(plugin.url to plugin.nsfw))
        }.getOrDefault(false)
        if (changed) requestRefresh()
    }

    suspend fun checkUpdates() = withContext(Dispatchers.IO) {
        // installed source URL -> the .cs3/.hiki/.js file it was stored as
        val onDisk = HashMap<String, String>()
        // saved file -> the source URL it was installed from (the raw spelling)
        val sourceOfPath = HashMap<String, String>()
        for (p in store.providers()) {
            val extra = p.extra ?: continue
            if (!extra.startsWith("http")) continue
            if (p.url.isBlank()) continue
            val source = if (p.type == ProviderType.HIKARI) extra.substringBeforeLast('|') else extra
            for (key in SourceUrls.matchKeys(source)) onDisk.putIfAbsent(key, p.url)
            sourceOfPath.putIfAbsent(p.url, source)
        }
        val outdated = HashSet<String>()
        if (onDisk.isNotEmpty()) {
            for (plugins in pluginsByRepo.value.values) {
                for (plugin in plugins) {
                    val hash = plugin.fileHash ?: continue
                    if (!hash.startsWith("sha256-")) continue
                    val keys = SourceUrls.matchKeys(plugin.url)
                    val path = onDisk[plugin.url]
                        ?: keys.firstOrNull { onDisk.containsKey(it) }?.let { onDisk[it] }
                        ?: continue
                    val expected = hash.removePrefix("sha256-").lowercase()
                    val actual = runCatching { fileSha256(path) }.getOrNull() ?: continue
                    if (actual == expected) continue
                    outdated += plugin.url
                    // Light the Update button up on the installed-provider row
                    // too, whatever spelling that row's stored source has.
                    sourceOfPath[path]?.let { s -> outdated += SourceUrls.matchKeys(s) }
                }
            }
        }
        outdatedUrls.value = outdated
    }

    fun updatePlugins(items: List<Pair<Cs3RepoPlugin, RepoKind>>) {
        if (items.isEmpty()) return
        installJob?.cancel()
        runCatching {
            (getApplication() as? com.hikari.app.HikariApp)?.relieveHeapPressure("update-all")
        }
        val gen = ++installGeneration
        installJob = startBackground {
            installCancelled = false
            _installRunning.value = true
            store.beginProviderBurst()
            var ok = 0
            val failed = mutableListOf<String>()
            try {
              try {
                clearStatus()
                for ((i, item) in items.withIndex()) {
                    if (installCancelled) break
                    kotlinx.coroutines.yield()
                    val (p, kind) = item
                    _busyMsg.value = I18n.t("Updating %s (%s/%s)…")
                        .replaceFirst("%s", p.name)
                        .replaceFirst("%s", (i + 1).toString())
                        .replaceFirst("%s", items.size.toString())
                    val r = runCatching {
                        withTimeoutOrNull(60_000) {
                            when (effectiveRepoKind(kind, p.url)) {
                                RepoKind.CS3 -> installCs3Plugin(p)
                                RepoKind.HIKARI -> installHikiPlugin(p)
                                RepoKind.NUVIO -> installNuvioPlugin(p)
                                RepoKind.SKYSTREAM -> installSkyStreamPlugin(p)
                                RepoKind.ANIYOMI -> installAniyomiPlugin(p)
                                RepoKind.VEGA -> installVegaPlugin(p)
                                RepoKind.ZANGETSU -> installZangetsuPlugin(p)
                                RepoKind.LNREADER -> installLnReaderPlugin(p)
                                RepoKind.SORA -> installScriptPlugin(p, RepoKind.SORA)
                                RepoKind.ANYMEX -> installScriptPlugin(p, RepoKind.ANYMEX)
                                RepoKind.KOTATSU -> installKotatsuPlugin(p)
                                RepoKind.SEANIME -> installSeanimePlugin(p)
                            }
                        }
                    }.getOrNull()
                    if (r != null && r.isSuccess) ok++ else failed.add(p.name)
                }
                } finally {
                    runCatching { store.endProviderBurst() }
                }
                // Re-hash: anything that came back clean loses its Update button.
                checkUpdates()
                setSuccess(
                    when {
                        installCancelled ->
                            "Stopped — updated $ok of ${items.size}"
                        failed.isEmpty() -> "Updated $ok extension${if (ok == 1) "" else "s"}"
                        else -> "Updated $ok of ${items.size} — failed: " +
                            failed.take(3).joinToString(", ") +
                            (if (failed.size > 3) "…" else "")
                    }
                )
            } finally {
                if (installGeneration == gen) {
                    _installRunning.value = false
                    _installStopping.value = false
                }
            }
        }
    }

    /** Removes every HIKARI provider that came from [pluginUrl]. Returns how
     *  many installed extensions were actually removed. */
    suspend fun uninstallHikiPlugin(pluginUrl: String): Int {
        fun fromPlugin(p: ProviderConfig) =
            p.type == ProviderType.HIKARI && sourceMatches(p, pluginUrl)
        val targets = uninstallTargets(store.providers(), pluginUrl) { p, s -> fromPlugin(p) }
        if (targets.isEmpty()) return 0
        val ids = targets.map { it.id }.toSet()
        val paths = targets.map { it.url }.toSet()
        // Locked read-modify-write: see [AppStore.updateProviders].
        store.updateProviders { list -> list.filterNot { it.id in ids } }
        requestRefresh()
        withContext(Dispatchers.IO) {
            val remaining = store.providers().map { it.url }.toSet()
            val base = getApplication<Application>().filesDir.absolutePath
            paths.forEach { p ->
                if (p.startsWith(base) && p !in remaining) {
                    runCatching { File(p).delete() }
                }
            }
        }
        return targets.size
    }
}

private fun effectiveRepoKind(default: RepoKind, url: String): RepoKind = when {
    url.endsWith(".cs3", ignoreCase = true) -> RepoKind.CS3
    url.endsWith(".hiki", ignoreCase = true) -> RepoKind.HIKARI
    url.endsWith(".sky", ignoreCase = true) -> RepoKind.SKYSTREAM
    url.endsWith(".apk", ignoreCase = true) -> RepoKind.ANIYOMI
    url.endsWith(".ext", ignoreCase = true) -> RepoKind.ANIYOMI
    else -> default
}

/** The file an Aniyomi extension repo publishes (a bare JSON array). */
private const val ANIYOMI_INDEX = "index.min.json"

private val LocalRepoNameByProvider = compositionLocalOf<Map<String, String>> { emptyMap() }

private const val REPO_LOAD_CEILING_MS = 75_000L

@Composable
fun ExtensionsScreen(nav: NavHostController? = null) {
    val activity = LocalContext.current as ComponentActivity
    val vm: ExtensionsViewModel = viewModel(activity)
    val providers by vm.providers.collectAsState()
    val scope = rememberCoroutineScope()
    // A Verify WebView just closed: re-read the extension list so an install
    // that was blocked by the challenge appears without a manual refresh.
    val verifyTick = com.hikari.app.net.CloudflareVerifier.verifiedTick
    LaunchedEffect(verifyTick) {
        if (verifyTick > 0) runCatching { vm.requestRefresh() }
    }

    var openRepoUrl by rememberSaveable { mutableStateOf<String?>(null) }
    var sourcesOpen by rememberSaveable { mutableStateOf(false) }
    var openFolder by rememberSaveable { mutableStateOf<SourceFolder?>(null) }
    // Source folders can contain sub-folders (Anymex -> Sora/Mangayomi). Keep
    // an explicit folder stack so one Back press means exactly one level back.
    var folderHistory by rememberSaveable { mutableStateOf(emptyList<String>()) }
    var allReposOpen by rememberSaveable { mutableStateOf(false) }
    var installedOpen by rememberSaveable { mutableStateOf(false) }
    // Clone-site flow: pick an installed extension, then edit its domains.
    var clonePickOpen by rememberSaveable { mutableStateOf(false) }
    var cloneEditId by rememberSaveable { mutableStateOf<String?>(null) }
    var showStremio by remember { mutableStateOf(false) }
    var showIptv by remember { mutableStateOf(false) }
    var iptvUrl by remember { mutableStateOf("") }
    var iptvName by remember { mutableStateOf("") }
    var iptvFileLabel by remember { mutableStateOf("") }
    var iptvLocalPath by remember { mutableStateOf("") }
    var iptvInfoId by remember { mutableStateOf<String?>(null) }
    var showScraper by remember { mutableStateOf(false) }
    var showAutoSite by remember { mutableStateOf(false) }
    var autoSiteEditId by remember { mutableStateOf<String?>(null) }
    var autoSiteUrl by remember { mutableStateOf("") }
    var autoSiteName by remember { mutableStateOf("") }
    var autoSiteRender by remember { mutableStateOf(false) }
    var autoSiteKind by remember { mutableStateOf("video") }
    var showCs3Url by remember { mutableStateOf(false) }
    var showRepoDialog by remember { mutableStateOf(false) }
    var repoDialogKind by remember { mutableStateOf(RepoKind.CS3) }
    var showHikiUrl by remember { mutableStateOf(false) }
    var showSkyUrl by remember { mutableStateOf(false) }
    var showAniyomiUrl by remember { mutableStateOf(false) }
    var stremioUrl by remember { mutableStateOf("") }
    var scraperJson by remember { mutableStateOf("") }
    var cs3Url by remember { mutableStateOf("") }
    var hikiUrl by remember { mutableStateOf("") }
    var skyUrl by remember { mutableStateOf("") }
    var aniyomiUrl by remember { mutableStateOf("") }
    var repoUrl by remember { mutableStateOf("") }
    val busy by vm.busy.collectAsState()
    val busyMsg by vm.busyMsg.collectAsState()
    val installRunning by vm.installRunning.collectAsState()
    val installStopping by vm.installStopping.collectAsState()
    val errorMsg by vm.errorMsg.collectAsState()
    val successMsg by vm.successMsg.collectAsState()

    val repos by vm.repos.collectAsState()
    val everyPlugin by vm.pluginsByRepo.collectAsState()
    val nsfwOn = rememberNsfwEnabled()
    val pluginsByRepo = remember(everyPlugin, nsfwOn) {
        if (nsfwOn) everyPlugin
        else everyPlugin.mapValues { (_, list) -> list.filterNot { it.nsfw } }
    }
    val installed by vm.installedUrls.collectAsState()
    val tests by vm.testStatus.collectAsState()
    val outdated by vm.outdatedUrls.collectAsState()
    // Bumped when a playlist has been read (or re-read): the IPTV rows show their
    // channel count from it, and collecting it here is what makes them repaint.
    val iptvTick by vm.iptvTick.collectAsState()
    // Every outdated plugin together with the kind of repo it came from, so
    // "Update all" can re-install each one the same way its row would.
    val outdatedItems = remember(outdated, pluginsByRepo, repos) {
        repos.flatMap { repo ->
            (pluginsByRepo[repo.url] ?: emptyList()).map { repo.kind to it }
        }.filter { (_, p) -> SourceUrls.anyKeyIn(p.url, outdated) }
    }
    // Auto-update, applied to the extension list the user is looking at. The
    // launch-time updaters cover CS3/Nuvio/Aniyomi only; Hikari repo
    // extensions had no silent updater, which is why 205 rows still said
    // "Update" with the switch on. This runs the exact manual pipeline once
    // per visit when the switch is on.
    val extApp = activity.application as com.hikari.app.HikariApp
    val extStore = extApp.store
    // Start FALSE so frame-1 composition never triggers auto-update before DataStore emits.
    val autoUpdateOn by remember { extStore.autoUpdateExtensionsFlow() }
        .collectAsState(initial = false)
    var autoUpdateRan by remember { mutableStateOf(false) }
    LaunchedEffect(autoUpdateOn, outdatedItems) {
        if (!autoUpdateOn || outdatedItems.isEmpty() || autoUpdateRan) return@LaunchedEffect
        // Double-check live DataStore value + Wi-Fi-only rule before touching the network.
        if (!com.hikari.app.cs3.AutoUpdateExtensions.allowed(extApp, extStore)) return@LaunchedEffect
        autoUpdateRan = true
        vm.updatePlugins(outdatedItems.map { (kind, p) -> p to kind })
    }
    val repoState by vm.repoState.collectAsState()
    val bundleRepos by vm.bundleRepos.collectAsState()
    // Background grouping shared by the landing and every page (see the
    // ViewModel): read once here so folder visits never recompute it.
    val langGroups by vm.langGroups.collectAsState()
    val installedKinds by vm.installedKinds.collectAsState()
    val sites by vm.sites.collectAsState()
    val openRepo = repos.firstOrNull { it.url == openRepoUrl || it.url.trimEnd('/') == openRepoUrl?.trimEnd('/') }
    val context = LocalContext.current
    val addonConfigLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode != android.app.Activity.RESULT_OK) return@rememberLauncherForActivityResult
        val manifest = result.data?.getStringExtra("manifestUrl")?.trim().orEmpty()
        if (manifest.isBlank()) return@rememberLauncherForActivityResult
        vm.runTask(
            "Adding repo…",
            { vm.addRepoLink(manifest) },
            onSuccess = { res ->
                res.repo?.let { openRepoUrl = it.url }
                if (res.repo == null && res.kinds.isNotEmpty()) {
                    vm.clearStatus()
                    repoUrl = res.ambiguousUrl ?: manifest
                    repoDialogKind = res.kinds.first()
                    showRepoDialog = true
                } else if (res.repo != null) {
                    vm.setSuccess("Repo added")
                } else {
                    vm.setSuccess("Addon installed")
                }
            },
        )
    }
    LaunchedEffect(Unit) {
        val app = context.applicationContext as HikariApp
        val link = app.repoLinkRequest.value
            ?.also { app.repoLinkRequest.value = null }
            ?: return@LaunchedEffect
        vm.runTask(
            "Adding repo…",
            { vm.addRepoLink(link) },
            onSuccess = { res ->
                res.repo?.let { openRepoUrl = it.url }
                if (res.repo == null && res.kinds.isNotEmpty()) {
                    vm.clearStatus()
                    repoUrl = res.ambiguousUrl ?: link
                    repoDialogKind = res.kinds.first()
                    showRepoDialog = true
                } else if (res.repo != null) {
                    vm.setSuccess("Repo added")
                } else {
                    vm.setSuccess("Addon installed")
                }
            },
        )
    }

    var showSite by remember { mutableStateOf(false) }
    var siteName by remember { mutableStateOf("") }
    var siteUrl by remember { mutableStateOf("") }
    var settingsProvider by remember { mutableStateOf<ContentProvider?>(null) }
    var addonInfoProvider by remember { mutableStateOf<ContentProvider?>(null) }
    var schemaProvider by remember { mutableStateOf<ContentProvider?>(null) }
    var infoProvider by remember { mutableStateOf<ContentProvider?>(null) }

    fun openProviderSettings(p: ContentProvider) {
        when (p.config.type) {
            ProviderType.STREMIO -> {
                Toast.makeText(
                    context,
                    I18n.t("Loading %s…").replace("%s", p.config.name),
                    Toast.LENGTH_SHORT,
                ).show()
                scope.launch {
                    val page = withContext(Dispatchers.IO) {
                        runCatching {
                            com.hikari.app.providers.StremioAddon(p.config).configurationPage()
                        }.getOrNull()
                    }
                    if (page == null) {
                        addonInfoProvider = p
                        return@launch
                    }
                    addonConfigLauncher.launch(
                        Intent(context, com.hikari.app.web.WebViewActivity::class.java)
                            .putExtra("url", page)
                            .putExtra("title", p.config.name.ifBlank { "Stremio addon" })
                            .putExtra("stremioConfig", true)
                            .putExtra("providerId", p.config.id)
                    )
                }
            }
            ProviderType.NUVIO -> schemaProvider = p
            ProviderType.VEGA ->
                if (com.hikari.app.providers.vega.VegaPluginManager.hasSettings(p.config)) {
                    schemaProvider = p
                } else {
                    // No settings.js: this provider has nothing to configure,
                    // and a settings dialog would be an empty lie.
                    infoProvider = p
                }
            ProviderType.ANIYOMI, ProviderType.MANGA ->
                if (p is com.hikari.app.lnreader.LnReaderProvider ||
                    (p is com.hikari.app.manga.MangaProvider &&
                        (com.hikari.app.kotatsu.KotatsuRegistry.isKotatsuId(p.config.id) ||
                            com.hikari.app.kotatsu.fork.ForkRegistry.isForkMangaId(p.config.id)))
                ) infoProvider = p
                else schemaProvider = p
            ProviderType.FORK_VIDEO -> infoProvider = p
            ProviderType.ANYMEX, ProviderType.ANYMEX_MANGA, ProviderType.SORA -> schemaProvider = p
            // A SkyStream plugin with mirror domains gets the mirror picker;
            // without domains there is nothing to configure (see the info
            // dialog). The manifest read is one small local file, like the
            // Vega settings check above.
            ProviderType.SKYSTREAM -> {
                val hasMirrors = runCatching {
                    com.hikari.app.skystream.SkyStreamPluginManager.domainsOf(
                        com.hikari.app.skystream.SkyStreamPluginManager.scriptFile(
                            context,
                            com.hikari.app.skystream.SkyStreamPluginManager.packageOf(p.config.id),
                        )
                    ).isNotEmpty()
                }.getOrDefault(false)
                if (hasMirrors) schemaProvider = p else infoProvider = p
            }
            // A playlist has no settings either — what it has is a source and a
            // channel count, plus a way to re-read it.
            ProviderType.IPTV -> iptvInfoId = p.config.id
            // A CloudStream plugin exposes its OWN settings screen through the
            // provider contract; everything else in this branch has no settings
            // mechanism at all, so it gets the honest info dialog. The question
            // is deliberately NOT `settingsAvailable` here: reading it can load
            // the plugin's dex, and this runs on the tap's thread (see
            // [openProviderSettingsSafely], which loads off the main thread and
            // reports the real reason when a plugin's screen cannot open).
            else -> openProviderSettingsSafely(p, context, scope) { infoProvider = p }
        }
    }

    LaunchedEffect(Unit) {
        vm.loadReposIfNeeded()
    }

    LaunchedEffect(pluginsByRepo, installed, providers) {
        vm.requestUpdateCheck()
    }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            vm.runInstall("Installing .cs3 plugin…") { vm.installCs3FromUri(uri) }
        }
    }

    val hikiPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            vm.runInstall("Installing .hiki extension…") { vm.installHikiFromUri(uri) }
        }
    }

    val skyPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            vm.runInstall("Installing .sky extension…") { vm.installSkyStreamFromUri(uri) }
        }
    }

    val aniyomiPicker =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                vm.runInstall("Installing Aniyomi extension…") { vm.installAniyomiFromUri(uri) }
            }
        }

    val iptvPicker =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                vm.pickIptvFile(uri) { label, path ->
                    iptvFileLabel = label
                    iptvLocalPath = path
                }
            }
        }

    fun installPlugin(p: Cs3RepoPlugin, kind: RepoKind) {
        vm.runInstall(
            "Installing ${p.name}…",
            success = { n -> "Installed ${p.name} ($n provider${if (n == 1) "" else "s"})" },
        ) {
            val result = when (effectiveRepoKind(kind, p.url)) {
                RepoKind.CS3 -> vm.installCs3Plugin(p)
                RepoKind.HIKARI -> vm.installHikiPlugin(p)
                RepoKind.NUVIO -> vm.installNuvioPlugin(p)
                RepoKind.SKYSTREAM -> vm.installSkyStreamPlugin(p)
                RepoKind.ANIYOMI -> vm.installAniyomiPlugin(p)
                RepoKind.VEGA -> vm.installVegaPlugin(p)
                RepoKind.ZANGETSU -> vm.installZangetsuPlugin(p)
                RepoKind.LNREADER -> vm.installLnReaderPlugin(p)
                RepoKind.SORA -> vm.installScriptPlugin(p, RepoKind.SORA)
                RepoKind.ANYMEX -> vm.installScriptPlugin(p, RepoKind.ANYMEX)
                RepoKind.KOTATSU -> vm.installKotatsuPlugin(p)
                RepoKind.SEANIME -> vm.installSeanimePlugin(p)
            }
            vm.adoptFlagsOf(p)
            result
        }
    }

    fun uninstallPlugin(p: Cs3RepoPlugin, kind: RepoKind) {
        vm.runUninstallCounted(
            "Uninstalling ${p.name}…",
            { n -> "Uninstalled ${p.name}" + if (n > 1) " ($n providers)" else "" },
        ) {
            when (effectiveRepoKind(kind, p.url)) {
                RepoKind.CS3 -> vm.uninstallCs3Plugin(p.url)
                RepoKind.HIKARI -> vm.uninstallHikiPlugin(p.url)
                RepoKind.NUVIO -> vm.uninstallNuvioPlugin(p.url)
                RepoKind.SKYSTREAM -> vm.uninstallSkyStreamPlugin(p.url)
                RepoKind.ANIYOMI -> vm.uninstallAniyomiPlugin(p.url)
                RepoKind.VEGA -> vm.uninstallVegaPlugin(p.url)
                RepoKind.ZANGETSU -> vm.uninstallZangetsuPlugin(p.url)
                RepoKind.LNREADER -> vm.uninstallLnReaderPlugin(p.url)
                RepoKind.SORA -> vm.uninstallSoraPlugin(p.url)
                 RepoKind.ANYMEX -> vm.uninstallAnymexPlugin(p.url)
                RepoKind.KOTATSU -> vm.uninstallKotatsuPlugin(p.url)
                RepoKind.SEANIME -> vm.uninstallSeanimePlugin(p.url)
            }
        }
    }

    /** Update from the Installed list: the row only knows the provider, so the
     *  matching repo entry (which carries the file + hash to download) is looked
     *  up in the update list. */
    fun updateProvider(prov: ContentProvider) {
        val source = providerSource(prov) ?: return
        // The installed row stores the spelling that was live at install time;
        // the repo entry may spell the same file differently by now.
        val wanted = SourceUrls.matchKeys(source)
        val match = outdatedItems.firstOrNull { (_, plugin) ->
            plugin.url == source || SourceUrls.matchKeys(plugin.url).any { it in wanted }
        }
        if (match == null) {
            vm.setError("This extension's repo isn't loaded — refresh the repo in Extensions.")
            return
        }
        vm.updatePlugins(listOf(match.second to match.first))
    }

    fun openSourceFolder(next: SourceFolder) {
        val current = openFolder
        if (current != null && current != next) {
            folderHistory = (folderHistory + current.name).takeLast(16)
        }
        openFolder = next
        vm.clearStatus()
    }

    fun backSourceFolder() {
        val previous = folderHistory.lastOrNull()
        if (previous == null) {
            folderHistory = emptyList()
            openFolder = null
        } else {
            folderHistory = folderHistory.dropLast(1)
            openFolder = runCatching { SourceFolder.valueOf(previous) }.getOrNull()
        }
        vm.clearStatus()
    }

    val folder = openFolder

    BackHandler(
        enabled = openRepo != null || folder != null || allReposOpen || installedOpen || sourcesOpen,
    ) {
        when {
            openRepo != null -> {
                openRepoUrl = null
                vm.clearStatus()
            }
            folder != null -> backSourceFolder()
            allReposOpen -> allReposOpen = false
            installedOpen -> installedOpen = false
            sourcesOpen -> sourcesOpen = false
        }
    }

    // Which repository each installed extension came from, for the rows that
    // draw it (see [LocalRepoNameByProvider]).
    val repoNameByProvider = remember(providers, repos) {
        RepoProvenance.nameMap(providers.map { it.config }, repos)
    }

    CompositionLocalProvider(LocalRepoNameByProvider provides repoNameByProvider) {
    val pageStates = rememberSaveableStateHolder()
    val pageKey = when {
        openRepo != null -> "repo|" + openRepo.url
        folder != null -> "folder|" + folder.name
        allReposOpen -> "allrepos"
        installedOpen -> "installed"
        sourcesOpen -> "sources"
        else -> "root"
    }
    pageStates.SaveableStateProvider(pageKey) {
    when {
        openRepo != null -> RepoPluginsView(
            repo = openRepo,
            plugins = pluginsByRepo[openRepo.url] ?: emptyList(),
            state = repoState[openRepo.url] ?: RepoLoadState(loading = true),
            isBundle = openRepo.url in bundleRepos,
            providers = providers,
            installedUrls = installed,
            outdatedUrls = outdated,
            busy = busy,
            busyMsg = busyMsg,
            successMsg = successMsg,
            errorMsg = errorMsg,
            installRunning = installRunning,
            installStopping = installStopping,
            onStopInstall = { vm.stopBulkInstall() },
            onBack = { openRepoUrl = null; vm.clearStatus() },
            onRefresh = { vm.refreshRepo(openRepo) },
            onInstall = { installPlugin(it, openRepo.kind) },
            onUninstall = { uninstallPlugin(it, openRepo.kind) },
            onUpdate = { vm.updatePlugins(listOf(it to openRepo.kind)) },
            onOpenSettings = { openProviderSettings(it) },
            onInstallAll = {
                vm.installAllPlugins(
                    pluginsByRepo[openRepo.url] ?: emptyList(),
                    openRepo.kind,
                    installed,
                )
            },
            testStatus = tests,
            onTestInstalled = { vm.testInstalled(it) },
            onTestDownload = { vm.testDownload(it) },
            onTestAll = { vm.testRepoInstalled(pluginsByRepo[openRepo.url] ?: emptyList()) },
            installedKinds = installedKinds,
        )
        folder != null -> SourceFolderView(
            folder = folder,
            repos = repos,
            providers = providers,
            pluginsByRepo = pluginsByRepo,
            repoState = repoState,
            iptvTick = iptvTick,
            busy = busy,
            busyMsg = busyMsg,
            successMsg = successMsg,
            errorMsg = errorMsg,
            installRunning = installRunning,
            installStopping = installStopping,
            onStopInstall = { vm.stopBulkInstall() },
            onBack = { backSourceFolder() },
            onOpenRepo = { repo ->
                openRepoUrl = repo.url
                vm.clearStatus()
                if (pluginsByRepo[repo.url] == null) vm.refreshRepo(repo)
            },
            onAddRepo = {
                vm.clearStatus()
                repoDialogKind = when (folder) {
                    SourceFolder.HIKARI -> RepoKind.HIKARI
                    SourceFolder.NUVIO -> RepoKind.NUVIO
                    SourceFolder.SKYSTREAM -> RepoKind.SKYSTREAM
                    SourceFolder.ANIYOMI -> RepoKind.ANIYOMI
                    SourceFolder.VEGA -> RepoKind.VEGA
                    SourceFolder.ZANGETSU -> RepoKind.ZANGETSU
                    SourceFolder.LNREADER -> RepoKind.LNREADER
                    SourceFolder.SORA -> RepoKind.SORA
                    SourceFolder.KOTATSU -> RepoKind.KOTATSU
                    SourceFolder.SEANIME -> RepoKind.SEANIME
                    SourceFolder.ANYMEX -> RepoKind.ANYMEX
                    SourceFolder.MANGAYOMI -> RepoKind.ANYMEX
                    SourceFolder.ANYMEX_HOME -> RepoKind.ANYMEX
                    else -> RepoKind.CS3
                }
                showRepoDialog = true
            },
            onAddStremio = { vm.clearStatus(); showStremio = true },
            onAddIptv = { vm.clearStatus(); showIptv = true },
            onEditAutoSite = { p ->
                vm.clearStatus()
                autoSiteEditId = p.config.id
                autoSiteUrl = com.hikari.app.providers.UniversalScraper.autoSiteUrl(p.config)
                autoSiteName = p.config.name
                autoSiteRender = com.hikari.app.providers.UniversalScraper.autoSiteRenderHome(p.config)
                autoSiteKind = com.hikari.app.providers.UniversalScraper.universalKind(p.config).ifBlank { "video" }
                showAutoSite = true
            },
            onWarmIptv = { vm.warmIptv() },
            onSyncUniversal = { vm.syncUniversalProviders() },
            onToggleProvider = { id, enabled -> scope.launch { vm.toggle(id, enabled) } },
            onDeleteProvider = { id -> scope.launch { vm.remove(id) } },
            onRefreshRepo = { repo -> vm.clearStatus(); vm.refreshRepo(repo) },
            onRemoveRepo = { url ->
                if (openRepoUrl == url) openRepoUrl = null
                vm.runUninstall("Removing repo…", "Removed repo") { vm.removeCs3Repo(url) }
            },
            onOpenSettings = { openProviderSettings(it) },
            onOpenFolder = { openSourceFolder(it) },
        )
        allReposOpen -> AllReposView(
            repos = repos,
            pluginsByRepo = pluginsByRepo,
            repoState = repoState,
            busy = busy,
            busyMsg = busyMsg,
            successMsg = successMsg,
            errorMsg = errorMsg,
            installRunning = installRunning,
            installStopping = installStopping,
            onStopInstall = { vm.stopBulkInstall() },
            onBack = { allReposOpen = false; vm.clearStatus() },
            onOpenRepo = { repo ->
                openRepoUrl = repo.url
                vm.clearStatus()
                if (pluginsByRepo[repo.url] == null) vm.refreshRepo(repo)
            },
            onAddRepo = { vm.clearStatus(); repoDialogKind = RepoKind.CS3; showRepoDialog = true },
            onRemoveRepo = { url ->
                if (openRepoUrl == url) openRepoUrl = null
                vm.runUninstall("Removing repo…", "Removed repo") { vm.removeCs3Repo(url) }
            },
            onRefreshRepo = { repo -> vm.clearStatus(); vm.refreshRepo(repo) },
        )
        cloneEditId != null && providers.any { it.config.id == cloneEditId } -> CloneEditScreen(
            orig = providers.first { it.config.id == cloneEditId }.config,
            onSaved = {
                cloneEditId = null
                clonePickOpen = false
                vm.setSuccess("Clone installed — find it under Cloned")
            },
            onBack = { cloneEditId = null },
        )
        clonePickOpen || cloneEditId != null -> ClonePickScreen(
            providers = providers,
            onPick = { cfg -> cloneEditId = cfg.id },
            onBack = { clonePickOpen = false; cloneEditId = null; vm.clearStatus() },
            onDelete = { cfg ->
                scope.launch {
                    vm.remove(cfg.id)
                    vm.setSuccess("Clone removed")
                }
            },
        )
        installedOpen -> InstalledExtensionsView(
            providers = providers,
            testStatus = tests,
            onTest = { vm.testInstalled(it) },
            outdatedUrls = outdated,
            onUpdateProvider = { prov -> updateProvider(prov) },
            busy = busy,
            busyMsg = busyMsg,
            successMsg = successMsg,
            errorMsg = errorMsg,
            installRunning = installRunning,
            installStopping = installStopping,
            onStopInstall = { vm.stopBulkInstall() },
            onBack = { installedOpen = false; vm.clearStatus() },
            onToggleProvider = { id, enabled -> scope.launch { vm.toggle(id, enabled) } },
            onDeleteProvider = { id -> scope.launch { vm.remove(id) } },
            onOpenSettings = { prov -> openProviderSettings(prov) },
            reinstallFor = { p -> vm.reinstallProvider(p) },
            onRepairAllMissing = { vm.repairMissingExtensions() },
            onCloneSite = { clonePickOpen = true; vm.clearStatus() },
        )
        sourcesOpen -> SourcesOverviewView(
            repos = repos,
            pluginsByRepo = pluginsByRepo,
            repoState = repoState,
            providers = providers,
            busy = busy,
            busyMsg = busyMsg,
            successMsg = successMsg,
            errorMsg = errorMsg,
            installRunning = installRunning,
            installStopping = installStopping,
            onStopInstall = { vm.stopBulkInstall() },
            onBack = { sourcesOpen = false; vm.clearStatus() },
            onOpenRepo = { repo ->
                openRepoUrl = repo.url
                vm.clearStatus()
                if (pluginsByRepo[repo.url] == null) vm.refreshRepo(repo)
            },
            onAddRepo = { vm.clearStatus(); repoDialogKind = RepoKind.CS3; showRepoDialog = true },
            onAddHikiRepo = { vm.clearStatus(); repoDialogKind = RepoKind.HIKARI; showRepoDialog = true },
            onAddNuvioRepo = { vm.clearStatus(); repoDialogKind = RepoKind.NUVIO; showRepoDialog = true },
            onAddSkyStreamRepo = { vm.clearStatus(); repoDialogKind = RepoKind.SKYSTREAM; showRepoDialog = true },
            onAddAniyomiRepo = { vm.clearStatus(); repoDialogKind = RepoKind.ANIYOMI; showRepoDialog = true },
            onAddVegaRepo = { vm.clearStatus(); repoDialogKind = RepoKind.VEGA; showRepoDialog = true },
            onAddZangetsuRepo = { vm.clearStatus(); repoDialogKind = RepoKind.ZANGETSU; showRepoDialog = true },
            onAddLnReaderRepo = { vm.clearStatus(); repoDialogKind = RepoKind.LNREADER; showRepoDialog = true },
            onAddSoraRepo = { vm.clearStatus(); repoDialogKind = RepoKind.SORA; showRepoDialog = true },
             onAddAnymexRepo = { vm.clearStatus(); repoDialogKind = RepoKind.ANYMEX; showRepoDialog = true },
            onAddStremio = { vm.clearStatus(); showStremio = true },
            onAddIptv = { vm.clearStatus(); showIptv = true },
            onToggleProvider = { id, enabled -> scope.launch { vm.toggle(id, enabled) } },
            onDeleteProvider = { id -> scope.launch { vm.remove(id) } },
            onRefreshRepo = { repo -> vm.clearStatus(); vm.refreshRepo(repo) },
            onRemoveRepo = { url ->
                if (openRepoUrl == url) openRepoUrl = null
                vm.runUninstall("Removing repo…", "Removed repo") { vm.removeCs3Repo(url) }
            },
            onOpenSettings = { openProviderSettings(it) },
            reinstallFor = { p -> vm.reinstallProvider(p) },
            onRepairAllMissing = { vm.repairMissingExtensions() },
            onCloneSite = { clonePickOpen = true; vm.clearStatus() },
            nav = nav,
        )
        else -> RepoBrowserView(
            repos = repos,
            testStatus = tests,
            onTestInstalled = { vm.testInstalled(it) },
            onTestDownload = { vm.testDownload(it) },
            pluginsByRepo = pluginsByRepo,
            repoState = repoState,
            providers = providers,
            langGroups = langGroups,
            sites = sites,
            busy = busy,
            onEnsureReposLoaded = { vm.loadReposIfNeeded() },
            busyMsg = busyMsg,
            successMsg = successMsg,
            errorMsg = errorMsg,
            installRunning = installRunning,
            installStopping = installStopping,
            onStopInstall = { vm.stopBulkInstall() },
            onOpenRepo = { repo ->
                openRepoUrl = repo.url
                vm.clearStatus()
                if (pluginsByRepo[repo.url] == null) vm.refreshRepo(repo)
            },
            onOpenSources = { sourcesOpen = true; vm.clearStatus() },
            onOpenFolder = { f -> openSourceFolder(f) },
            onOpenAllRepos = { allReposOpen = true; vm.clearStatus() },
            onOpenInstalled = { installedOpen = true; vm.clearStatus() },
            onAddScraper = { vm.clearStatus(); showScraper = true },
            onAddCs3Url = { vm.clearStatus(); showCs3Url = true },
            onAddHikiUrl = { vm.clearStatus(); showHikiUrl = true },
            onPickHikiFile = {
                vm.clearStatus()
                hikiPicker.launch(arrayOf("application/octet-stream", "*/*"))
            },
            onAddSkyStreamUrl = { vm.clearStatus(); showSkyUrl = true },
            onPickSkyStreamFile = {
                vm.clearStatus()
                skyPicker.launch(arrayOf("application/octet-stream", "*/*"))
            },
            onAddAniyomiUrl = { vm.clearStatus(); showAniyomiUrl = true },
            onPickAniyomiFile = {
                vm.clearStatus()
                aniyomiPicker.launch(arrayOf("application/vnd.android.package-archive", "*/*"))
            },
            onAddSite = { vm.clearStatus(); showSite = true },
            onOpenSite = { site ->
                // A saved website IS a WebView site: it opens in Hikari's
                // own ad-free WebView (that is what "Add website — Opens in
                // the ad-free web view" promises, and why the section is
                // called "Webview sites"). The batch-76 universal-external
                // reroute sent these outside via openUrl(), where the tap
                // became a no-op on devices with no browser handler — hence
                // the dead Open buttons. External-browser users can still
                // long-press/copy the address; the row's own action is the
                // WebView.
                // Tap tracer: if the view never opens, this line says
                // whether the tap even arrived (compare with the failure
                // paths below).
                Logs.log("Extensions", "webview site open tap url=" + site.url.take(160))
                // The in-app view is tried first; only if this device
                // cannot open our own activity does it fall back to the
                // outside browser — no outcome is a dead tap.
                val opened = runCatching {
                    context.startActivity(
                        Intent(context, WebViewActivity::class.java).apply {
                            putExtra("url", site.url)
                            putExtra("title", site.name)
                        }
                    )
                }.isSuccess
                if (!opened) {
                    Logs.log("Extensions", "webview site view would not open — browser fallback")
                    openUrl(context, site.url)
                }
            },
            onRemoveSite = { url ->
                vm.runUninstall("Removing website…", "Website removed") { vm.removeSite(url) }
            },
            onOpenSitesPage = {
                nav?.let {
                    com.hikari.app.ui.navigation.Routes.safeNavigate(
                        it,
                        com.hikari.app.ui.navigation.Routes.WEBSITES,
                    )
                }
            },
            onPickCs3File = {
                vm.clearStatus()
                filePicker.launch(arrayOf("application/octet-stream", "*/*"))
            },
            onRemoveRepo = { url ->
                if (openRepoUrl == url) openRepoUrl = null
                vm.runUninstall("Removing repo…", "Removed repo") { vm.removeCs3Repo(url) }
            },
            onRefreshRepo = { repo ->
                vm.clearStatus()
                vm.refreshRepo(repo)
            },
            installedUrls = installed,
            outdatedUrls = outdated,
            outdatedItems = outdatedItems,
            autoUpdateOn = autoUpdateOn,
            onUpdateAll = { vm.updatePlugins(outdatedItems.map { (kind, p) -> p to kind }) },
            onUpdateSelected = { items -> vm.updatePlugins(items) },
            onInstallPlugin = { p, kind -> installPlugin(p, kind) },
            onUninstallPlugin = { p, kind -> uninstallPlugin(p, kind) },
            onUpdatePlugin = { p, kind -> vm.updatePlugins(listOf(p to kind)) },
            onDeleteProvider = { id -> scope.launch { vm.remove(id) } },
            onToggleProvider = { id, enabled -> scope.launch { vm.toggle(id, enabled) } },
            onOpenSettings = { openProviderSettings(it) },
            reinstallFor = { p -> vm.reinstallProvider(p) },
            onRepairAllMissing = { vm.repairMissingExtensions() },
            onCloneSite = { clonePickOpen = true; vm.clearStatus() },
        )
    }
    }
    }

    if (showRepoDialog) {
        val isHikari = repoDialogKind == RepoKind.HIKARI
        val isNuvio = repoDialogKind == RepoKind.NUVIO
        val isSky = repoDialogKind == RepoKind.SKYSTREAM
        val isAniyomi = repoDialogKind == RepoKind.ANIYOMI
        val isVega = repoDialogKind == RepoKind.VEGA
        val isZangetsu = repoDialogKind == RepoKind.ZANGETSU
        val isLnReader = repoDialogKind == RepoKind.LNREADER
        val isSora = repoDialogKind == RepoKind.SORA
        val isAnymex = repoDialogKind == RepoKind.ANYMEX
        val isKotatsu = repoDialogKind == RepoKind.KOTATSU
        val isSeanime = repoDialogKind == RepoKind.SEANIME
        val dialogTitle = when (repoDialogKind) {
            RepoKind.HIKARI -> "Add Hikari repo"
            RepoKind.NUVIO -> "Add Nuvio repo"
            RepoKind.SKYSTREAM -> "Add SkyStream repo"
            RepoKind.ANIYOMI -> "Add Aniyomi repo"
            RepoKind.VEGA -> "Add Vega repo"
            RepoKind.ZANGETSU -> "Add Zangetsu repo"
            RepoKind.LNREADER -> "Add LNReader repo"
            RepoKind.SORA -> "Add Sora repo"
            RepoKind.ANYMEX -> "Add Anymex repo"
            RepoKind.KOTATSU -> "Add Kotatsu repo"
            RepoKind.SEANIME -> "Add Seanime repo"
            RepoKind.CS3 -> "Add CloudStream repo"
        }
        val kindDisplay = when (repoDialogKind) {
            RepoKind.HIKARI -> "Hikari"
            RepoKind.NUVIO -> "Nuvio"
            RepoKind.SKYSTREAM -> "SkyStream"
            RepoKind.ANIYOMI -> "Aniyomi"
            RepoKind.VEGA -> "Vega"
            RepoKind.ZANGETSU -> "Zangetsu"
            RepoKind.LNREADER -> "LNReader"
            RepoKind.SORA -> "Sora"
            RepoKind.ANYMEX -> "Anymex"
            RepoKind.KOTATSU -> "Kotatsu"
            RepoKind.SEANIME -> "Seanime"
            RepoKind.CS3 -> "CloudStream"
        }
        val placeholderUrl = when {
            isHikari -> "https://raw.githubusercontent.com/codegeasse1/hikari-extensions/builds/repo.json"
            isNuvio -> "https://raw.githubusercontent.com/tapframe/nuvio-providers/main/manifest.json"
            isSky -> "https://raw.githubusercontent.com/akashdh11/skystream-plugins/main/repo.json"
            isAniyomi -> "https://raw.githubusercontent.com/aniyomiorg/aniyomi-extensions/repo/index.min.json"
            isVega -> "https://raw.githubusercontent.com/Zenda-Cross/vega-providers/main/manifest.json"
            isZangetsu -> "https://raw.githubusercontent.com/Spyou/zangetsu-providers/main/index.json"
            isLnReader -> "https://github.com/lnreader/lnreader-plugins"
            isSora -> "https://raw.githubusercontent.com/justbbcr/streamex/main/streamex.json"
            isAnymex -> "https://MiraiEnoki.github.io/anymex_extensions/anime_index.json"
            isKotatsu -> "kotatsu"
            isSeanime -> "https://example.com/seanime-marketplace.json"
            else -> "https://raw.githubusercontent.com/codegeasse1/codegeasse-cloudstream-repos/builds/repo.json"
        }
        val submitAddRepo: () -> Unit = {
            showRepoDialog = false
            vm.runTask(
                "Fetching repo…",
                {
                    when (repoDialogKind) {
                        RepoKind.HIKARI -> vm.addHikiRepo(repoUrl)
                        RepoKind.NUVIO -> vm.addNuvioRepo(repoUrl)
                        RepoKind.SKYSTREAM -> vm.addSkyStreamRepo(repoUrl)
                        RepoKind.ANIYOMI -> vm.addAniyomiRepo(repoUrl)
                        RepoKind.VEGA -> vm.addVegaRepo(repoUrl)
                        RepoKind.ZANGETSU -> vm.addZangetsuRepo(repoUrl)
                        RepoKind.LNREADER -> vm.addLnReaderRepo(repoUrl)
                        RepoKind.SORA -> vm.addSoraRepo(repoUrl)
                        RepoKind.ANYMEX -> vm.addAnymexRepo(repoUrl)
                        RepoKind.KOTATSU -> vm.addKotatsuRepo(repoUrl)
                        RepoKind.SEANIME -> vm.addSeanimeRepo(repoUrl)
                        RepoKind.CS3 -> vm.addCs3Repo(repoUrl)
                    }
                },
                onSuccess = { repo ->
                    showRepoDialog = false
                    repoUrl = ""
                    vm.setSuccess(
                        if (vm.duplicateRepoAdd) "Repo already added: ${repo.name}"
                        else "Added repo: ${repo.name}"
                    )
                    vm.refreshRepo(repo)
                },
            )
        }
        if ((isPremiumUi() || com.hikari.app.ui.theme.isExpressiveUi()) && !com.hikari.app.tv.TvMode.current()) {
            GlassDialog(
                onDismiss = { showRepoDialog = false },
                title = tr(dialogTitle),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SettingsThemeTile(
                        icon = when {
                            isNuvio || isVega || isZangetsu || isSky || isSora -> Icons.Filled.Movie
                            isKotatsu || isLnReader || isAniyomi || isAnymex -> Icons.Filled.MenuBook
                            else -> Icons.Filled.Extension
                        },
                        key = kindDisplay,
                        size = 44.dp,
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            kindDisplay,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            tr("Repository manifest or short code"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (!LocalHideHelp.current) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        tr("Paste a repo URL or short name (e.g. megarepo, phisher, nuvio, skystream, aniyomiext, vega, zangetsu, lnreader, kotatsu)."),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(14.dp))
                OutlinedTextField(
                    value = repoUrl,
                    onValueChange = { repoUrl = it },
                    placeholder = {
                        Text(if (LocalHideHelp.current) "https://…" else tr(placeholderUrl))
                    },
                    singleLine = false,
                    maxLines = 4,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth().tvTextFieldKeys(repoUrl),
                )
                errorMsg?.let {
                    Text(
                        it,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
                Spacer(Modifier.height(16.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    PremiumActionPill(
                        label = tr("Cancel"),
                        onClick = { showRepoDialog = false },
                        primary = false,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(vertical = 12.dp),
                    )
                    PremiumActionPill(
                        label = tr("Add Repository"),
                        icon = Icons.Filled.Add,
                        enabled = repoUrl.isNotBlank(),
                        onClick = submitAddRepo,
                        primary = true,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(vertical = 12.dp),
                    )
                }
            }
        } else {
        AlertDialog(
            onDismissRequest = { showRepoDialog = false },
            title = {
                Text(
                    when (repoDialogKind) {
                        RepoKind.HIKARI -> "Add Hikari repo"
                        RepoKind.NUVIO -> "Add Nuvio repo"
                        RepoKind.SKYSTREAM -> "Add SkyStream repo"
                        RepoKind.ANIYOMI -> "Add Aniyomi repo"
                        RepoKind.VEGA -> "Add Vega repo"
                        RepoKind.ZANGETSU -> "Add Zangetsu repo"
                        RepoKind.LNREADER -> "Add LNReader repo"
                        RepoKind.SORA -> "Add Sora repo"
                         RepoKind.ANYMEX -> "Add Anymex repo"
                        RepoKind.KOTATSU -> "Add Kotatsu repo"
                        RepoKind.SEANIME -> "Add Seanime repo"
                        RepoKind.CS3 -> "Add CloudStream repo"
                    },
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                )
            },
            text = {
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFF4E5B8C)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                when {
                                    isNuvio || isVega || isZangetsu || isSky || isSora -> Icons.Filled.Movie
                                    isKotatsu || isLnReader || isAniyomi || isAnymex -> Icons.Filled.MenuBook
                                    else -> Icons.Filled.Extension
                                },
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(26.dp),
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(
                            when (repoDialogKind) {
                                RepoKind.HIKARI -> "Hikari"
                                RepoKind.NUVIO -> "Nuvio"
                                RepoKind.SKYSTREAM -> "SkyStream"
                                RepoKind.ANIYOMI -> "Aniyomi"
                                RepoKind.VEGA -> "Vega"
                                RepoKind.ZANGETSU -> "Zangetsu"
                                RepoKind.LNREADER -> "LNReader"
                                RepoKind.SORA -> "Sora"
                                RepoKind.ANYMEX -> "Anymex"
                                RepoKind.KOTATSU -> "Kotatsu"
                                RepoKind.SEANIME -> "Seanime"
                                RepoKind.CS3 -> "CloudStream"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    // The per-kind worked example is an explanation like any
                    // other: hidden with the rest when the switch is off.
                    if (!LocalHideHelp.current) {
                    Text(
                        when {
                            isHikari ->
                                "Paste a Hikari-style repo URL (a repo.json). For example:\n" +
                                    "https://raw.githubusercontent.com/codegeasse1/hikari-extensions/builds/repo.json"
                            isNuvio ->
                                "Paste a Nuvio provider repo URL (a manifest.json). For example:\n" +
                                    "https://raw.githubusercontent.com/tapframe/nuvio-providers/main/manifest.json"
                            isSky ->
                                "Paste a SkyStream repo URL (a repo.json), or just its short " +
                                    "code. For example:\n" +
                                    "https://raw.githubusercontent.com/akashdh11/skystream-plugins/main/repo.json"
                            isAniyomi ->
                                "Paste an Aniyomi/Mihon repo URL — a link to its index " +
                                    "(index.min.json, index.json or index.pb), or just the repo " +
                                    "folder. For example:\n" +
                                    "https://raw.githubusercontent.com/aniyomiorg/aniyomi-extensions/repo/index.min.json"
                            isVega ->
                                "Paste a Vega provider repo URL (a manifest.json — a JSON " +
                                    "array of the repo's providers). For example:\n" +
                                    "https://raw.githubusercontent.com/Zenda-Cross/vega-providers/main/manifest.json"
                            isZangetsu ->
                                "Paste a Zangetsu source repo URL (its index.json manifest of sources). For example:\n" +
                                    "https://raw.githubusercontent.com/Spyou/zangetsu-providers/main/index.json"
                            isLnReader ->
                                "Paste an LNReader novel-source repo — its plugins.min.json " +
                                    "index, or just the GitHub repo page. For example:\n" +
                                    "https://github.com/lnreader/lnreader-plugins"
                            isSora ->
                                "Paste a Sora (AnymeX) source URL — one source descriptor " +
                                    "(a JSON with sourceName + scriptUrl, e.g. streamex.json) " +
                                    "or a JSON array of them. For example:\n" +
                                    "https://raw.githubusercontent.com/justbbcr/streamex/main/streamex.json"
                            isAnymex ->
                                "Paste an Anymex/Mangayomi repo URL — its index.json " +
                                    "(manga), anime_index.json (anime) or novel_index.json. " +
                                    "For example:\n" +
                                    "https://MiraiEnoki.github.io/anymex_extensions/anime_index.json"
                            isKotatsu ->
                                "Kotatsu sources ship inside the app — adding the " +
                                    "repo files it so you can open it and install " +
                                    "sources one by one. For example:\n" +
                                    "https://github.com/KotatsuApp/kotatsu-parsers"
                            else ->
                                "Paste a CloudStream-style repo URL (a repo.json). For example:\n" +
                                    "https://raw.githubusercontent.com/codegeasse1/codegeasse-cloudstream-repos/builds/repo.json"
                        }
                    )
                    } // explanations-on worked example above
                    Spacer(Modifier.height(6.dp))
                    if (!LocalHideHelp.current) {
                    Text(
                        tr(
                            "Short names work too — CloudStream repos: megarepo (every " +
                                "CloudStream repo), csofficial, phisher, hexated, csx, cnc, " +
                                "aniyomi, uk, italian, italiaInStreaming, german, turkish, " +
                                "indostream, skillshare, luna712, redowan, dogior, cskarma, " +
                                "storm, cinephile, fstream, hikari. Nuvio repos: nuvio, yoru, " +
                                "gowaru, phishernuvio, allinone, michat88, spidey, saimuel, " +
                                "mooncrown, kennethjys, eclipsia. SkyStream repos: skystream, " +
                                "akash, skyourge, rougegz. Aniyomi repos: aniyomiext " +
                                "(the official Aniyomi extensions repo). Vega repos: vega " +
                                "(Zenda-Cross's official Vega providers). Zangetsu repos: zangetsu (Spyou's official Zangetsu sources). LNReader repos: " +
                                "lnreader (the official plugin index). Kotatsu repos: " +
                                "kotatsu (the official parser index) or any Kotatsu {\"sites\"} parser list."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        tr("REPOSITORY URL"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        letterSpacing = 1.sp,
                    )
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(
                        value = repoUrl,
                        onValueChange = { repoUrl = it },
                        placeholder = {
                            if (LocalHideHelp.current) {
                                // Explanations off: no worked example in the box.
                                Text("https://…")
                            } else {
                            Text(
                                tr(
                                    // The full example URL per kind — never a
                                    // collapsed "https://…/…" stub (the dot-dot-dot
                                    // report): what the box shows is what it takes.
                                    when {
                                        isHikari -> "https://raw.githubusercontent.com/codegeasse1/hikari-extensions/builds/repo.json"
                                        isNuvio -> "https://raw.githubusercontent.com/tapframe/nuvio-providers/main/manifest.json"
                                        isSky -> "https://raw.githubusercontent.com/akashdh11/skystream-plugins/main/repo.json"
                                        isAniyomi -> "https://raw.githubusercontent.com/aniyomiorg/aniyomi-extensions/repo/index.min.json"
                                        isVega -> "https://raw.githubusercontent.com/Zenda-Cross/vega-providers/main/manifest.json"
                                        isZangetsu -> "https://raw.githubusercontent.com/Spyou/zangetsu-providers/main/index.json"
                                        isLnReader -> "https://github.com/lnreader/lnreader-plugins"
                                        isSora -> "https://raw.githubusercontent.com/justbbcr/streamex/main/streamex.json"
                                        isAnymex -> "https://MiraiEnoki.github.io/anymex_extensions/anime_index.json"
                                        isKotatsu -> "kotatsu"
                                        else -> "https://raw.githubusercontent.com/codegeasse1/codegeasse-cloudstream-repos/builds/repo.json"
                                    }
                                )
                            )
                            }
                        },
                        // Wraps instead of one line: a long pasted URL shows in
                        // full rather than scrolling sideways collapsed.
                        singleLine = false,
                        maxLines = 5,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().tvTextFieldKeys(repoUrl)
                    )
                    errorMsg?.let {
                        Text(
                            it,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                }
            },
            confirmButton = {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    FilledTonalButton(
                        onClick = { showRepoDialog = false },
                        modifier = Modifier.weight(1f).height(52.dp),
                        shape = RoundedCornerShape(50),
                        // Tighter inside padding (weight + height fix the
                        // pill — the label just gets more of it).
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = Color(0xFF3A3F47),
                            contentColor = Color.White,
                        ),
                    ) {
                        Text(
                            tr("Cancel"),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = 13.sp
                            ),
                        )
                    }
                    Button(
                        enabled = repoUrl.isNotBlank(),
                        onClick = {
                        showRepoDialog = false
                        vm.runTask(
                            "Fetching repo…",
                            {
                                when (repoDialogKind) {
                                    RepoKind.HIKARI -> vm.addHikiRepo(repoUrl)
                                    RepoKind.NUVIO -> vm.addNuvioRepo(repoUrl)
                                    RepoKind.SKYSTREAM -> vm.addSkyStreamRepo(repoUrl)
                                    RepoKind.ANIYOMI -> vm.addAniyomiRepo(repoUrl)
                                    RepoKind.VEGA -> vm.addVegaRepo(repoUrl)
                                    RepoKind.ZANGETSU -> vm.addZangetsuRepo(repoUrl)
                                    RepoKind.LNREADER -> vm.addLnReaderRepo(repoUrl)
                                    RepoKind.SORA -> vm.addSoraRepo(repoUrl)
                                     RepoKind.ANYMEX -> vm.addAnymexRepo(repoUrl)
                                    RepoKind.KOTATSU -> vm.addKotatsuRepo(repoUrl)
                                    RepoKind.SEANIME -> vm.addSeanimeRepo(repoUrl)
                                    RepoKind.CS3 -> vm.addCs3Repo(repoUrl)
                                }
                            },
                            onSuccess = { repo ->
                                showRepoDialog = false
                                repoUrl = ""
                                vm.setSuccess(
                                    if (vm.duplicateRepoAdd) "Repo already added: ${repo.name}"
                                    else "Added repo: ${repo.name}"
                                )
                                vm.refreshRepo(repo)
                            },
                        )
                    },
                    modifier = Modifier.weight(1f).height(52.dp),
                    shape = RoundedCornerShape(50),
                    // Tighter inside padding (weight + height fix the pill —
                    // the label just gets more of it).
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFC9D3F2),
                        contentColor = Color(0xFF1B1E26),
                        disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                ) {
                    val addRepoLabel = tr("Add Repository")
                    Text(
                        addRepoLabel,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 13.sp * (14f / addRepoLabel.length.toFloat()).coerceIn(0.75f, 1f)
                        ),
                    )
                }
                }
            },
            dismissButton = {}
        )
        }
    }

    if (showStremio) {
        val addStremioAction: () -> Unit = {
            showStremio = false
            vm.runTask(
                "Fetching addon manifest…",
                { vm.addStremio(stremioUrl) },
                onSuccess = {
                    showStremio = false
                    stremioUrl = ""
                },
                successMsg = I18n.t("Added Stremio addon"),
            )
        }
        if (isPremiumUi() || com.hikari.app.ui.theme.isExpressiveUi()) {
            GlassDialog(
                onDismiss = { showStremio = false },
                title = tr("Add Stremio addon"),
            ) {
                Text(
                    tr("Paste the addon URL — it must serve a manifest.json."),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = stremioUrl,
                    onValueChange = { stremioUrl = it },
                    placeholder = { Text(tr("https://addon.example.com")) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().tvTextFieldKeys(stremioUrl),
                )
                errorMsg?.let {
                    Text(
                        it,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
                Spacer(Modifier.height(16.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                ) {
                    PremiumActionPill(label = tr("Cancel"), primary = false, onClick = { showStremio = false })
                    PremiumActionPill(
                        label = tr("Add"),
                        primary = true,
                        enabled = stremioUrl.isNotBlank(),
                        onClick = addStremioAction,
                    )
                }
            }
        } else {
            AlertDialog(
                onDismissRequest = { showStremio = false },
                title = { Text(tr("Add Stremio addon")) },
                text = {
                    Column {
                        Text(tr("Paste the addon URL — it must serve a manifest.json."))
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = stremioUrl,
                            onValueChange = { stremioUrl = it },
                            placeholder = { Text(tr("https://addon.example.com")) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().tvTextFieldKeys(stremioUrl)
                        )
                        errorMsg?.let {
                            Text(
                                it,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                        }
                    }
                },
                confirmButton = {
                    Button(
                        enabled = stremioUrl.isNotBlank(),
                        onClick = addStremioAction
                    ) { Text(tr("Add")) }
                },
                dismissButton = {
                    TextButton(onClick = { showStremio = false }) { Text(tr("Cancel")) }
                }
            )
        }
    }

    if (showIptv) {
        AlertDialog(
            onDismissRequest = { showIptv = false },
            shape = if (com.hikari.app.ui.theme.isExpressiveUi()) RoundedCornerShape(28.dp) else AlertDialogDefaults.shape,
            containerColor = if (com.hikari.app.ui.theme.isExpressiveUi()) MaterialTheme.colorScheme.surfaceContainerLow else AlertDialogDefaults.containerColor,
            title = { Text(tr("Add IPTV playlist")) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    if (!LocalHideHelp.current) {
                    Text(
                        tr(
                            "Paste an M3U playlist link — an Xtream panel's " +
                                "get.php?username=…&password=…&type=m3u_plus link works. " +
                                "Or pick a playlist file from storage. A single video " +
                                "link (m3u8, mp4, and friends) is not a playlist — add it from " +
                                "the IPTV tab with Network stream so it plays directly."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = iptvUrl,
                        onValueChange = { iptvUrl = it },
                        placeholder = { Text(tr("https://…/playlist.m3u")) },
                        singleLine = false,
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth().tvTextFieldKeys(iptvUrl),
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButton(onClick = { iptvPicker.launch(arrayOf("*/*")) }) {
                            Icon(
                                Icons.Filled.FolderOpen,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(tr("Pick a file"))
                        }
                        if (iptvFileLabel.isNotBlank()) {
                            Spacer(Modifier.width(10.dp))
                            Text(
                                iptvFileLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = iptvName,
                        onValueChange = { iptvName = it },
                        placeholder = { Text(tr("Name (optional)")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().tvTextFieldKeys(iptvName),
                    )
                    errorMsg?.let {
                        Text(
                            it,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = iptvUrl.isNotBlank() || iptvLocalPath.isNotBlank(),
                    onClick = {
                        showIptv = false
                        val link = iptvUrl
                        val local = iptvLocalPath.takeIf { it.isNotBlank() }
                        val name = iptvName
                        iptvUrl = ""
                        iptvName = ""
                        iptvFileLabel = ""
                        iptvLocalPath = ""
                        vm.runTask(
                            "Reading playlist…",
                            { vm.addIptvPlaylist(link, local, name) },
                            successMsg = null,
                            onSuccess = { n ->
                                vm.setSuccess(
                                    "Added IPTV playlist ($n channel${if (n == 1) "" else "s"})"
                                )
                            },
                        )
                    }
                ) { Text(tr("Add")) }
            },
            dismissButton = {
                TextButton(onClick = {
                    showIptv = false
                    iptvUrl = ""
                    iptvName = ""
                    iptvFileLabel = ""
                    iptvLocalPath = ""
                }) { Text(tr("Cancel")) }
            }
        )
    }

    iptvInfoId?.let { id ->
        val provider = providers.firstOrNull { it.config.id == id }
        if (provider != null) {
            IptvInfoDialog(
                provider = provider,
                onRefresh = { vm.refreshIptv(id) },
                onDismiss = { iptvInfoId = null },
            )
        }
    }

    if (showScraper) {
        AlertDialog(
            onDismissRequest = { showScraper = false },
            shape = if (com.hikari.app.ui.theme.isExpressiveUi()) RoundedCornerShape(28.dp) else AlertDialogDefaults.shape,
            containerColor = if (com.hikari.app.ui.theme.isExpressiveUi()) MaterialTheme.colorScheme.surfaceContainerLow else AlertDialogDefaults.containerColor,
            title = { Text(tr("Add universal scraper")) },
            text = {
                Column {
                    Text(tr("Paste the JSON config (name + baseUrl + search/episodes/streams rules)."))
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = scraperJson,
                        onValueChange = { scraperJson = it },
                        placeholder = { Text(tr("{\n  \"name\": \"MySite\",\n  \"baseUrl\": \"https://…\",\n  …\n}")) },
                        minLines = 6,
                        maxLines = 12,
                        modifier = Modifier.fillMaxWidth().tvTextFieldKeys(scraperJson)
                    )
                    errorMsg?.let {
                        Text(
                            it,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = scraperJson.isNotBlank(),
                    onClick = {
                        showScraper = false
                        vm.runTask(
                            "Adding scraper…",
                            { vm.addUniversal(scraperJson) },
                            onSuccess = {
                                showScraper = false
                                scraperJson = ""
                            },
                            successMsg = I18n.t("Added scraper"),
                        )
                    }
                ) { Text(tr("Add")) }
            },
            dismissButton = {
                TextButton(onClick = { showScraper = false }) { Text(tr("Cancel")) }
            }
        )
    }

    if (showAutoSite) {
        AlertDialog(
            onDismissRequest = { showAutoSite = false },
            shape = if (com.hikari.app.ui.theme.isExpressiveUi()) RoundedCornerShape(28.dp) else AlertDialogDefaults.shape,
            containerColor = if (com.hikari.app.ui.theme.isExpressiveUi()) MaterialTheme.colorScheme.surfaceContainerLow else AlertDialogDefaults.containerColor,
            title = { Text(tr(if (autoSiteEditId == null) "Add Auto Extension URL" else "Edit Auto Extension")) },
            text = {
                Column {
                    Text(
                        tr("Paste any video/streaming website URL. Hikari builds its catalogue and uses WebView sniffing automatically on play."),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = autoSiteUrl,
                        onValueChange = { autoSiteUrl = it },
                        label = { Text(tr("Website URL")) },
                        placeholder = { Text(tr("https://example.com")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().tvTextFieldKeys(autoSiteUrl),
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = autoSiteName,
                        onValueChange = { autoSiteName = it },
                        label = { Text(tr("Name (optional)")) },
                        placeholder = { Text(tr("Auto-detected from URL")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().tvTextFieldKeys(autoSiteName),
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(tr("Render homepage in WebView"), style = MaterialTheme.typography.bodyMedium)
                            Text(
                                tr("Enable for JavaScript/SPA or Cloudflare sites."),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Switch(checked = autoSiteRender, onCheckedChange = { autoSiteRender = it })
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        tr("Site Type"),
                        style = MaterialTheme.typography.labelLarge,
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf("video" to "Video", "manga" to "Manga", "novel" to "Novel").forEach { (key, label) ->
                            val selected = autoSiteKind == key
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (selected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                    )
                                    .clickable { autoSiteKind = key }
                                    .padding(vertical = 9.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    tr(label),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                    errorMsg?.let {
                        Text(
                            it,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = autoSiteUrl.isNotBlank(),
                    onClick = {
                        val editId = autoSiteEditId
                        val u = autoSiteUrl
                        val n = autoSiteName
                        val r = autoSiteRender
                        val k = autoSiteKind
                        vm.runTask(
                            if (editId == null) "Adding Auto Extension…" else "Saving Auto Extension…",
                            { vm.addOrUpdateAutoSite(u, n, r, editId, kind = k) },
                            onSuccess = {
                                showAutoSite = false
                                autoSiteEditId = null
                                autoSiteUrl = ""
                                autoSiteName = ""
                                autoSiteRender = false
                                autoSiteKind = "video"
                            },
                            successMsg = I18n.t(if (editId == null) "Added Auto Extension" else "Updated Auto Extension"),
                        )
                    },
                ) { Text(tr(if (autoSiteEditId == null) "Add" else "Save")) }
            },
            dismissButton = {
                TextButton(onClick = { showAutoSite = false }) { Text(tr("Cancel")) }
            },
        )
    }

    if (showCs3Url) {
        AlertDialog(
            onDismissRequest = { showCs3Url = false },
            shape = if (com.hikari.app.ui.theme.isExpressiveUi()) RoundedCornerShape(28.dp) else AlertDialogDefaults.shape,
            containerColor = if (com.hikari.app.ui.theme.isExpressiveUi()) MaterialTheme.colorScheme.surfaceContainerLow else AlertDialogDefaults.containerColor,
            title = { Text(tr("Install .cs3 plugin")) },
            text = {
                Column {
                    Text(tr("Paste a direct link to a compiled CloudStream .cs3 file."))
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = cs3Url,
                        onValueChange = { cs3Url = it },
                        placeholder = { Text(tr("https://…/JustAnimeProvider.cs3")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().tvTextFieldKeys(cs3Url)
                    )
                    errorMsg?.let {
                        Text(
                            it,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = cs3Url.isNotBlank(),
                    onClick = {
                        showCs3Url = false
                        vm.runInstall(
                            "Downloading and installing…",
                            onSuccess = {
                                showCs3Url = false
                                cs3Url = ""
                            },
                        ) { vm.installCs3FromUrl(cs3Url) }
                    }
                ) { Text(tr("Install")) }
            },
            dismissButton = {
                TextButton(onClick = { showCs3Url = false }) { Text(tr("Cancel")) }
            }
        )
    }

    if (showHikiUrl) {
        AlertDialog(
            onDismissRequest = { showHikiUrl = false },
            shape = if (com.hikari.app.ui.theme.isExpressiveUi()) RoundedCornerShape(28.dp) else AlertDialogDefaults.shape,
            containerColor = if (com.hikari.app.ui.theme.isExpressiveUi()) MaterialTheme.colorScheme.surfaceContainerLow else AlertDialogDefaults.containerColor,
            title = { Text(tr("Install .hiki extension")) },
            text = {
                Column {
                    Text(
                        tr(
                            "Paste a direct link to a compiled Hikari extension (.hiki). " +
                                "Extensions run against Hikari's own SDK — no CloudStream " +
                                "dependencies, no separate solver add-ons, with WebView " +
                                "stream capture built in. See docs/HIKARI_EXTENSIONS.md."
                        )
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = hikiUrl,
                        onValueChange = { hikiUrl = it },
                        placeholder = { Text(tr("https://…/MyExtension.hiki")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().tvTextFieldKeys(hikiUrl)
                    )
                    errorMsg?.let {
                        Text(
                            it,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = hikiUrl.isNotBlank(),
                    onClick = {
                        showHikiUrl = false
                        vm.runInstall(
                            "Downloading and installing…",
                            onSuccess = {
                                showHikiUrl = false
                                hikiUrl = ""
                            },
                        ) { vm.installHikiFromUrl(hikiUrl) }
                    }
                ) { Text(tr("Install")) }
            },
            dismissButton = {
                TextButton(onClick = { showHikiUrl = false }) { Text(tr("Cancel")) }
            }
        )
    }

    if (showSkyUrl) {
        AlertDialog(
            onDismissRequest = { showSkyUrl = false },
            shape = if (com.hikari.app.ui.theme.isExpressiveUi()) RoundedCornerShape(28.dp) else AlertDialogDefaults.shape,
            containerColor = if (com.hikari.app.ui.theme.isExpressiveUi()) MaterialTheme.colorScheme.surfaceContainerLow else AlertDialogDefaults.containerColor,
            title = { Text(tr("Install .sky extension")) },
            text = {
                Column {
                    Text(
                        tr(
                            "Paste a direct link to a SkyStream extension (.sky) — the " +
                                "zip that contains plugin.js + plugin.json. Look for a " +
                                "\"SkyStream repo\" in the list above instead if you want " +
                                "to browse a whole repository."
                        )
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = skyUrl,
                        onValueChange = { skyUrl = it },
                        placeholder = { Text(tr("https://…/dev.akash.stars.yts.sky")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().tvTextFieldKeys(skyUrl)
                    )
                    errorMsg?.let {
                        Text(
                            it,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = skyUrl.isNotBlank(),
                    onClick = {
                        showSkyUrl = false
                        vm.runInstall(
                            "Downloading and installing…",
                            onSuccess = {
                                showSkyUrl = false
                                skyUrl = ""
                            },
                        ) { vm.installSkyStreamFromUrl(skyUrl) }
                    }
                ) { Text(tr("Install")) }
            },
            dismissButton = {
                TextButton(onClick = { showSkyUrl = false }) { Text(tr("Cancel")) }
            }
        )
    }

    if (showAniyomiUrl) {
        AlertDialog(
            onDismissRequest = { showAniyomiUrl = false },
            shape = if (com.hikari.app.ui.theme.isExpressiveUi()) RoundedCornerShape(28.dp) else AlertDialogDefaults.shape,
            containerColor = if (com.hikari.app.ui.theme.isExpressiveUi()) MaterialTheme.colorScheme.surfaceContainerLow else AlertDialogDefaults.containerColor,
            title = { Text(tr("Install Aniyomi extension (.apk)")) },
            text = {
                Column {
                    Text(
                        tr(
                            "Paste a direct link to an Aniyomi extension (.apk) — the " +
                                "same file the Aniyomi app installs. Look for an " +
                                "\"Aniyomi repo\" in the list above instead if you want " +
                                "to browse a whole repository."
                        )
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = aniyomiUrl,
                        onValueChange = { aniyomiUrl = it },
                        placeholder = {
                            Text(
                                tr(
                                    "https://…/repo/apk/aniyomi-all.jellyfin-v14.17.apk"
                                )
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().tvTextFieldKeys(aniyomiUrl)
                    )
                    errorMsg?.let {
                        Text(
                            it,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = aniyomiUrl.isNotBlank(),
                    onClick = {
                        showAniyomiUrl = false
                        vm.runInstall(
                            "Downloading and installing…",
                            onSuccess = {
                                showAniyomiUrl = false
                                aniyomiUrl = ""
                            },
                        ) { vm.installAniyomiFromUrl(aniyomiUrl) }
                    }
                ) { Text(tr("Install")) }
            },
            dismissButton = {
                TextButton(onClick = { showAniyomiUrl = false }) { Text(tr("Cancel")) }
            }
        )
    }

    if (showSite) {
        AlertDialog(
            onDismissRequest = { showSite = false },
            shape = if (com.hikari.app.ui.theme.isExpressiveUi()) RoundedCornerShape(28.dp) else AlertDialogDefaults.shape,
            containerColor = if (com.hikari.app.ui.theme.isExpressiveUi()) MaterialTheme.colorScheme.surfaceContainerLow else AlertDialogDefaults.containerColor,
            title = { Text(tr("Add website")) },
            text = {
                Column {
                    Text(
                        tr(
                            "Paste the URL of any movie/streaming website. It opens in an " +
                                "ad-free web view — ads, trackers and popups are blocked, " +
                                "and videos can be handed to the built-in player."
                        )
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = siteName,
                        onValueChange = { siteName = it },
                        placeholder = { Text(tr("Name (optional)")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().tvTextFieldKeys(siteName)
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = siteUrl,
                        onValueChange = { siteUrl = it },
                        placeholder = { Text(tr("https://example.com")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().tvTextFieldKeys(siteUrl)
                    )
                    errorMsg?.let {
                        Text(
                            it,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = siteUrl.isNotBlank() || siteName.isNotBlank(),
                    onClick = {
                        showSite = false
                        val clean = siteUrl.trim()
                        val withScheme = if (clean.startsWith("http://") || clean.startsWith("https://"))
                            clean
                        else
                            "https://$clean"
                        if (withScheme.isBlank() || withScheme == "https://") {
                            vm.setError("Enter a valid URL")
                        } else {
                            vm.runTask(
                                "Adding website…",
                                { runCatching { vm.addSite(siteName.trim(), withScheme) } },
                                onSuccess = {
                                    showSite = false
                                    siteUrl = ""
                                    siteName = ""
                                },
                                successMsg = I18n.t("Website added"),
                            )
                        }
                    }
                ) { Text(tr("Add")) }
            },
            dismissButton = {
                TextButton(onClick = { showSite = false }) { Text(tr("Cancel")) }
            }
        )
    }

    addonInfoProvider?.let { provider ->
        StremioAddonInfoDialog(
            provider = provider,
            onDismiss = { addonInfoProvider = null },
        )
    }

    // A schema-driven screen: nuvio's own `onSettings()`, a Vega provider's
    // settings.js, an Aniyomi/Manga extension's own preference tree.
    schemaProvider?.let { provider ->
        ProviderSettingsDialog(provider = provider, onDismiss = { schemaProvider = null })
    }

    // An engine whose format has no settings screen at all: say what the
    // extension is, instead of an empty settings dialog.
    infoProvider?.let { provider ->
        val movable = provider.config.type == ProviderType.MANGA ||
            provider.config.type == ProviderType.ANIYOMI ||
            provider.config.type == ProviderType.ANYMEX_MANGA
        ProviderInfoDialog(
            provider = provider,
            onDismiss = { infoProvider = null },
            // The pencil for a manga/novel/anime extension: the same domain
            // editor the video extensions use (CloneHosts rewrites list,
            // details, chapters, images and the web view).
            onChangeDomain = if (movable) {
                { cloneEditId = provider.config.id; infoProvider = null }
            } else null,
        )
    }
}

@Composable
private fun SectionHeader(title: String) {
    if ((isPremiumUi() || com.hikari.app.ui.theme.isExpressiveUi()) && !com.hikari.app.tv.TvMode.current()) {
        PremiumSectionHeader(
            title = title,
            modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 20.dp, bottom = 6.dp),
        )
        return
    }
    Text(
        if (com.hikari.app.tv.TvMode.current()) title else title.uppercase(),
        style = if (com.hikari.app.tv.TvMode.current()) MaterialTheme.typography.titleLarge
        else MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 1.4.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
        modifier = Modifier.padding(start = 20.dp, top = 24.dp, bottom = 10.dp)
    )
}

@Composable
private fun RepairSectionHeader(
    title: String,
    missingCount: Int,
    onRepairAll: (() -> Unit)?,
) {
    if ((isPremiumUi() || com.hikari.app.ui.theme.isExpressiveUi()) && !com.hikari.app.tv.TvMode.current()) {
        PremiumSectionHeader(
            title = title,
            modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 16.dp, bottom = 6.dp),
            trailing = if (onRepairAll != null && missingCount > 0) {
                {
                    PremiumActionPill(
                        label = tr("Repair all"),
                        icon = Icons.Filled.Download,
                        onClick = onRepairAll,
                        primary = false,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            } else null,
        )
        return
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 12.dp, top = 20.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            if (com.hikari.app.tv.TvMode.current()) title else title.uppercase(),
            style = if (com.hikari.app.tv.TvMode.current()) MaterialTheme.typography.titleLarge
            else MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.2.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        if (onRepairAll != null && missingCount > 0) {
            TextButton(onClick = onRepairAll) {
                Icon(
                    Icons.Filled.Download,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text(tr("Repair all"))
            }
        }
    }
}

@Composable
private fun ExtThemedCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    val studioExt by com.hikari.app.customization.HikariCustomStore.config.collectAsState()
    if (com.hikari.app.tv.TvMode.current()) {
        val tvShape = RoundedCornerShape(com.hikari.app.tv.TvObsidian.CornerLarge)
        val tvMod = modifier
            .clip(tvShape)
            .background(com.hikari.app.tv.TvObsidian.SurfaceGlass)
            .border(1.dp, com.hikari.app.tv.TvObsidian.GlassEdgeStrong, tvShape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
        Column(modifier = tvMod, content = content)
        return
    }
    val tpl = studioExt.extensionsUiTemplate
    if (tpl == com.hikari.app.customization.ExtensionsUiTemplate.CLASSIC) {
        GlassCard(modifier = modifier, onClick = onClick, content = content)
    } else {
        ExtSubPageCard(
            template = tpl,
            cardRadiusDp = studioExt.extensionsCardRadiusDp,
            compact = studioExt.extensionsCompactTiles,
            modifier = modifier,
            onClick = onClick,
            content = content,
        )
    }
}

@Composable
private fun SourceDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 62.dp),
        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
    )
}

@Composable
private fun SourceActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    trailingIcon: ImageVector? = null,
    onTrailing: (() -> Unit)? = null,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Theme glyph tile (reference language, follows the selected accent):
        // no picture icons anywhere on this screen.
        SettingsThemeTile(icon, title, 38.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (trailingIcon != null && onTrailing != null) {
            IconButton(onClick = onTrailing) {
                Icon(
                    trailingIcon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Icon(
            Icons.Filled.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun RepoBrowserView(
    repos: List<Cs3Repo>,
    pluginsByRepo: Map<String, List<Cs3RepoPlugin>>,
    repoState: Map<String, RepoLoadState>,
    providers: List<ContentProvider>,
    /** Language groups shared from the ViewModel (see [ExtensionsViewModel.langGroups]). */
    langGroups: List<SourceLangs.LangGroup> = emptyList(),
    autoUpdateOn: Boolean = false,
    sites: List<Site>,
    busy: Boolean,
    busyMsg: String,
    successMsg: String?,
    errorMsg: String?,
    onEnsureReposLoaded: () -> Unit,
    installedUrls: Set<String>,
    outdatedUrls: Set<String> = emptySet(),
    /** Every extension the update check found behind, with the kind of repo it
     *  came from (see [ExtensionsViewModel.checkUpdates] for how they are
     *  found). The row's "Update all" needs only the count, but the Update
     *  chooser that the row opens needs the entries themselves. */
    outdatedItems: List<Pair<RepoKind, Cs3RepoPlugin>> = emptyList(),
    onUpdateAll: () -> Unit = {},
    /** Re-installs just the extensions ticked in the Update chooser. */
    onUpdateSelected: (List<Pair<Cs3RepoPlugin, RepoKind>>) -> Unit = {},
    /** True while a bulk install/update runs, and true again while it is
     *  finishing the extension it is on (see [ExtensionsViewModel.stopBulkInstall]). */
    installRunning: Boolean = false,
    installStopping: Boolean = false,
    onStopInstall: () -> Unit = {},
    onOpenRepo: (Cs3Repo) -> Unit,
    onOpenSources: () -> Unit,
    onOpenFolder: (SourceFolder) -> Unit,
    onOpenAllRepos: () -> Unit,
    onOpenInstalled: () -> Unit,
    onAddScraper: () -> Unit,
    onAddCs3Url: () -> Unit,
    onPickCs3File: () -> Unit,
    onAddHikiUrl: () -> Unit,
    onPickHikiFile: () -> Unit,
    onAddSkyStreamUrl: () -> Unit,
    onPickSkyStreamFile: () -> Unit,
    onAddAniyomiUrl: () -> Unit,
    onPickAniyomiFile: () -> Unit,
    onRemoveRepo: (String) -> Unit,
    onAddSite: () -> Unit,
    onOpenSite: (Site) -> Unit,
    onRemoveSite: (String) -> Unit,
    onOpenSitesPage: () -> Unit = {},
    onRefreshRepo: (Cs3Repo) -> Unit,
    onInstallPlugin: (Cs3RepoPlugin, RepoKind) -> Unit,
    onUninstallPlugin: (Cs3RepoPlugin, RepoKind) -> Unit,
    onUpdatePlugin: (Cs3RepoPlugin, RepoKind) -> Unit = { _, _ -> },
    onDeleteProvider: (String) -> Unit,
    onToggleProvider: (String, Boolean) -> Unit,
    onOpenSettings: (ContentProvider) -> Unit,
    testStatus: Map<String, ProviderTest> = emptyMap(),
    onTestInstalled: (String) -> Unit = {},
    onTestDownload: (Cs3RepoPlugin) -> Unit = {},
    /** Re-installs one missing-file extension (repair). Null hides the button. */
    reinstallFor: ((ContentProvider) -> Unit)? = null,
    /** Repairs every missing-file extension at once. Null hides the button. */
    onRepairAllMissing: (() -> Unit)? = null,
    /** Opens the Clone-site picker (same searchable list as Installed). */
    onCloneSite: () -> Unit = {},
) {
    var query by rememberSaveable { mutableStateOf("") }
    var showSourceLang by remember { mutableStateOf(false) }
    var showDebridDialog by remember { mutableStateOf(false) }
    var showServersDialog by remember { mutableStateOf(false) }
    var debridTick by remember { mutableStateOf(0) }
    val srvScope = rememberCoroutineScope()
    val debridActive = remember(debridTick) { com.hikari.app.debrid.DebridManager.isConfigured() }
    val debridLabel = if (debridActive) com.hikari.app.debrid.DebridManager.activeService().label + " · ON"
    else tr("Real-Debrid, AllDebrid, Premiumize, TorBox")
    val serverConfigs = remember(providers) {
        providers.map { it.config }.filter { it.type == ProviderType.JELLYFIN || it.type == ProviderType.PLEX }
    }
    val serversSubtitle = if (serverConfigs.isEmpty()) tr("Jellyfin, Emby & Plex media servers")
    else "${serverConfigs.size} ${tr(if (serverConfigs.size == 1) "server" else "servers")} connected"
    if (showDebridDialog) {
        com.hikari.app.ui.components.DebridSettingsDialog(
            onDismiss = { showDebridDialog = false },
            onSaved = { debridTick++ },
        )
    }
    if (showServersDialog) {
        com.hikari.app.ui.components.MediaServersDialog(
            servers = serverConfigs,
            onSaveServer = { cfg ->
                srvScope.launch {
                    val app = com.hikari.app.HikariApp.instance
                    app.store.updateProviders { list -> list.filterNot { it.id == cfg.id } + cfg }
                    app.providers.refresh()
                }
            },
            onDeleteServer = { id ->
                srvScope.launch {
                    val app = com.hikari.app.HikariApp.instance
                    app.store.removeProvider(id)
                    app.providers.refresh()
                }
            },
            onDismiss = { showServersDialog = false },
        )
    }
    val langOnCount = remember(providers) { providers.count { it.config.enabled } }
    // Static labels captured in composable scope (never call tr() inside
    // lazy content).
    val sourceLangTitle = tr("Source language")
    val sourceLangSubtitle = remember(langGroups, langOnCount, providers) {
        I18n.t("%s languages").replace("%s", langGroups.size.toString()) +
            " · " + langOnCount + " / " + providers.size
    }
    // Captured once in composable scope for the lazy branches below: a
    // LazyListScope (and the search-items helper) cannot call TvMode itself.
    val tvBrowser = com.hikari.app.tv.TvMode.current()
    val isExprHub = com.hikari.app.ui.theme.isExpressiveUi() && !tvBrowser
    val premExtHub = isPremiumUi() || isExprHub
    val cs3SettingsIds = rememberCs3SettingsIds(providers)
    // Installed-provider match keys, built once per provider-set change and
    // shared with every row below (see [providerKeySets]).
    val providerKeys = remember(providers) { providerKeySets(providers) }
    LaunchedEffect(query) {
        if (query.isNotBlank()) onEnsureReposLoaded()
    }

    var showUpdatePicker by rememberSaveable { mutableStateOf(false) }
    val updatable = remember(outdatedItems) { outdatedItems.distinctBy { it.second.url } }
    var picked by remember { mutableStateOf(emptySet<String>()) }
    if (showUpdatePicker) {
        val allPicked = updatable.isNotEmpty() && updatable.all { it.second.url in picked }
        val pickerBody: @Composable () -> Unit = {
            Column {
                Text(
                    I18n.t(
                        if (updatable.size == 1) "%s installed extension can be updated"
                        else "%s installed extensions can be updated"
                    ).replace("%s", updatable.size.toString()),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable {
                            picked = if (allPicked) emptySet()
                            else updatable.map { it.second.url }.toSet()
                        },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(checked = allPicked, onCheckedChange = null)
                    Text(tr("Select all"), style = MaterialTheme.typography.bodyMedium)
                }
                Column(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    for ((kind, plugin) in updatable) {
                        val url = plugin.url
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable { picked = if (url in picked) picked - url else picked + url }
                                .padding(vertical = 1.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(checked = url in picked, onCheckedChange = null)
                            Column(Modifier.weight(1f)) {
                                Text(
                                    plugin.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    tr(
                                        when (kind) {
                                            RepoKind.CS3 -> "CloudStream extension"
                                            RepoKind.HIKARI -> "Hikari extension"
                                            RepoKind.NUVIO -> "Nuvio provider"
                                            RepoKind.SKYSTREAM -> "SkyStream extension"
                                            RepoKind.ANIYOMI -> "Aniyomi extension"
                                            RepoKind.VEGA -> "Vega provider"
                                            RepoKind.ZANGETSU -> "Zangetsu source"
                                            RepoKind.LNREADER -> "LNReader source"
                                            RepoKind.SORA -> "Sora source"
                                            RepoKind.KOTATSU -> "Kotatsu source"
                                            RepoKind.SEANIME -> "Seanime extension"
                                             RepoKind.ANYMEX -> "Anymex extension"
                                        }
                                    ) + " · v" + plugin.version,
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
        val chosen = updatable.filter { it.second.url in picked }
        if (isPremiumUi() || com.hikari.app.ui.theme.isExpressiveUi()) {
            GlassDialog(
                onDismiss = { showUpdatePicker = false },
                title = tr("Extension updates available"),
            ) {
                pickerBody()
                Spacer(Modifier.height(14.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                ) {
                    PremiumActionPill(label = tr("Cancel"), primary = false, onClick = { showUpdatePicker = false })
                    PremiumActionPill(
                        label = tr("Update selected"),
                        primary = true,
                        enabled = chosen.isNotEmpty() && !busy,
                        onClick = {
                            showUpdatePicker = false
                            onUpdateSelected(chosen.map { (kind, p) -> p to kind })
                        },
                    )
                }
            }
        } else {
            AlertDialog(
                onDismissRequest = { showUpdatePicker = false },
                title = { Text(tr("Extension updates available")) },
                text = pickerBody,
                confirmButton = {
                    Button(
                        enabled = chosen.isNotEmpty() && !busy,
                        onClick = {
                            showUpdatePicker = false
                            onUpdateSelected(chosen.map { (kind, p) -> p to kind })
                        }
                    ) { Text(tr("Update selected")) }
                },
                dismissButton = {
                    TextButton(onClick = { showUpdatePicker = false }) { Text(tr("Cancel")) }
                }
            )
        }
    }

    val studioExtCfg by com.hikari.app.customization.HikariCustomStore.config.collectAsState()
    val extUiTpl = if (tvBrowser) com.hikari.app.customization.ExtensionsUiTemplate.CLASSIC else studioExtCfg.extensionsUiTemplate
    if (extUiTpl != com.hikari.app.customization.ExtensionsUiTemplate.CLASSIC) {
        fun rCount(kind: RepoKind) = repos.count { it.kind == kind }
        val rLabel: @Composable (Int) -> String = { n -> "$n ${tr(if (n == 1) "repo" else "repos")}" }
        val stremioCnt = providers.count { it.config.type == ProviderType.STREMIO }
        val anymexCnt = repos.count { it.kind == RepoKind.SORA || it.kind == RepoKind.ANYMEX }
        val autoSiteCnt = remember(providers) { providers.count { com.hikari.app.providers.UniversalScraper.isAutoSite(it.config) } }
        val iptvCnt = remember(providers) { providers.count { it.config.type == ProviderType.IPTV } }
        val extEngines = listOf(
            ExtEngineItem("cs3", tr("CloudStream"), "repo.json · CS3 extensions", rLabel(rCount(RepoKind.CS3)), Icons.Filled.Cloud, Color(0xFF38BDF8), "video") { onOpenFolder(SourceFolder.CLOUDSTREAM) },
            ExtEngineItem("hikari", tr("Hikari"), "repo.json · Hikari extensions", rLabel(rCount(RepoKind.HIKARI)), HikariTorii, Color(0xFFB98CFF), "video") { onOpenFolder(SourceFolder.HIKARI) },
            ExtEngineItem("nuvio", tr("Nuvio"), "manifest.json · Nuvio providers", rLabel(rCount(RepoKind.NUVIO)), NuvioTriangle, Color(0xFF22D3EE), "video") { onOpenFolder(SourceFolder.NUVIO) },
            ExtEngineItem("skystream", tr("SkyStream"), "repo.json · SkyStream plugins", rLabel(rCount(RepoKind.SKYSTREAM)), Icons.Filled.CloudQueue, Color(0xFF60A5FA), "video") { onOpenFolder(SourceFolder.SKYSTREAM) },
            ExtEngineItem("aniyomi", tr("Aniyomi"), "index.min.json · Aniyomi", rLabel(rCount(RepoKind.ANIYOMI)), Icons.Filled.Spa, Color(0xFF34D399), "video") { onOpenFolder(SourceFolder.ANIYOMI) },
            ExtEngineItem("vega", tr("Vega"), "manifest.json · Vega providers", rLabel(rCount(RepoKind.VEGA)), Icons.Filled.Tv, Color(0xFFF472B6), "video") { onOpenFolder(SourceFolder.VEGA) },
            ExtEngineItem("zangetsu", tr("Zangetsu"), "index.json · Zangetsu sources", rLabel(rCount(RepoKind.ZANGETSU)), Icons.Filled.Movie, Color(0xFFFB923C), "video") { onOpenFolder(SourceFolder.ZANGETSU) },
            ExtEngineItem("stremio", tr("Stremio"), "manifest.json · Stremio addons", "$stremioCnt ${tr(if (stremioCnt == 1) "addon" else "addons")}", StremioDiamond, Color(0xFF818CF8), "video") { onOpenFolder(SourceFolder.STREMIO) },
            ExtEngineItem("anymex", tr("Anymex / Sora"), "Sora & Anymex extensions", rLabel(anymexCnt), AnymexA, Color(0xFFA78BFA), "manga") { onOpenFolder(SourceFolder.ANYMEX_HOME) },
            ExtEngineItem("kotatsu", tr("Kotatsu"), "kotatsu-parsers · manga", rLabel(rCount(RepoKind.KOTATSU)), Icons.Filled.MenuBook, Color(0xFF14B8A6), "manga") { onOpenFolder(SourceFolder.KOTATSU) },
            ExtEngineItem("seanime", tr("Seanime"), "marketplace · JS/TS extensions", rLabel(rCount(RepoKind.SEANIME)), Icons.Filled.Extension, Color(0xFF38BDF8), "video") { onOpenFolder(SourceFolder.SEANIME) },
            ExtEngineItem("lnreader", tr("LNReader"), "plugins.min.json · novels", rLabel(rCount(RepoKind.LNREADER)), Icons.Filled.MenuBook, Color(0xFFFACC15), "manga") { onOpenFolder(SourceFolder.LNREADER) },
        )
        val extTools = listOf(
            ExtToolItem("auto", tr("Auto extensions"), tr("Add any site URL · auto sniffing"), "$autoSiteCnt", Icons.Filled.AutoAwesome, Color(0xFFF59E0B)) { onOpenFolder(SourceFolder.AUTO_SITE) },
            ExtToolItem("servers", tr("Media Servers"), serversSubtitle, "${serverConfigs.size}", Icons.Filled.Dns, Color(0xFF22D3EE)) { showServersDialog = true },
            ExtToolItem("debrid", tr("Debrid Services"), debridLabel, if (debridActive) "ON" else "", Icons.Filled.FlashOn, Color(0xFFF97316)) { showDebridDialog = true },
            ExtToolItem("iptv", tr("IPTV playlists"), tr("M3U / M3U8 links and files"), "$iptvCnt", Icons.Filled.LiveTv, Color(0xFF0EA5E9)) { onOpenFolder(SourceFolder.IPTV) },
            ExtToolItem("scraper", tr("Add universal scraper"), tr("JSON config · scriptable scraper"), "", Icons.Filled.Build, Color(0xFF10B981), onAddScraper),
            ExtToolItem("site", tr("Add website"), tr("Opens in the ad-free web view"), "", Icons.Filled.Public, Color(0xFF8B5CF6), onAddSite),
        )
        ExtensionsTemplateHome(
            template = extUiTpl,
            query = query,
            onQueryChange = { query = it },
            installedCount = providers.size,
            enabledCount = langOnCount,
            repoCount = repos.size,
            languageCount = langGroups.size,
            updateCount = if (updatable.isNotEmpty()) updatable.size else outdatedUrls.size,
            autoUpdateOn = autoUpdateOn,
            busy = busy,
            busyMsg = busyMsg,
            installRunning = installRunning,
            installStopping = installStopping,
            successMsg = successMsg,
            errorMsg = errorMsg,
            onStopInstall = onStopInstall,
            onOpenUpdatePicker = {
                if (updatable.isNotEmpty()) { picked = emptySet(); showUpdatePicker = true }
            },
            onUpdateAll = onUpdateAll,
            onOpenSources = onOpenSources,
            onOpenAllRepos = onOpenAllRepos,
            onOpenInstalled = onOpenInstalled,
            onCloneSite = onCloneSite,
            onOpenLanguage = { showSourceLang = true },
            engines = extEngines,
            tools = extTools,
            showStatsHeader = studioExtCfg.extensionsShowStatsHeader,
            showCountsBadge = studioExtCfg.extensionsShowCountsBadge,
            showToolsSection = studioExtCfg.extensionsShowToolsSection,
            compactTiles = studioExtCfg.extensionsCompactTiles,
            cardRadiusDp = studioExtCfg.extensionsCardRadiusDp,
            searchResultsScope = {
                extensionsSearchItems(
                    query = query,
                    repos = repos,
                    pluginsByRepo = pluginsByRepo,
                    repoState = repoState,
                    providers = providers,
                    installedUrls = installedUrls,
                    outdatedUrls = outdatedUrls,
                    busy = busy,
                    onOpenRepo = onOpenRepo,
                    onRefreshRepo = onRefreshRepo,
                    onInstallPlugin = onInstallPlugin,
                    onUninstallPlugin = onUninstallPlugin,
                    onUpdatePlugin = { p, kind -> onUpdatePlugin(p, kind) },
                    onDeleteProvider = onDeleteProvider,
                    onToggleProvider = onToggleProvider,
                    cs3SettingsIds = cs3SettingsIds,
                    onOpenSettings = onOpenSettings,
                    testStatus = testStatus,
                    onTestInstalled = onTestInstalled,
                    onTestDownload = onTestDownload,
                    reinstallFor = reinstallFor,
                    onRepairAllMissing = onRepairAllMissing,
                    tv = tvBrowser,
                    providerKeys = providerKeys,
                )
            },
            webviewSitesSlot = {
                SitesFolder(sites = sites, onOpenPage = onOpenSitesPage)
            },
        )
    } else {
    LazyColumn(
        // Extensions position held across visits (see ScrollKeeper).
        state = com.hikari.app.ui.components.keptListState("extensions"),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            // Clear of the floating taskbar (0 when there is no bar).
            bottom = LocalTaskbarInset.current + 36.dp,
        )
    ) {
        item {
            val isExprExtHead = com.hikari.app.ui.theme.isExpressiveUi() && !tvBrowser
            if ((isPremiumUi() || isExprExtHead) && !tvBrowser) {
                val csHead = MaterialTheme.colorScheme
                val pal = rememberPremiumPalette()
                val enabledCount = providers.count { it.config.enabled }
                Column(Modifier.padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 4.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                tr("Extensions"),
                                style = MaterialTheme.typography.headlineLarge,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            Spacer(Modifier.height(4.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                PremiumExtStatChip("${providers.size} " + tr("installed"), if (isExprExtHead) csHead.primary else pal.roleFor("ext-installed"))
                                PremiumExtStatChip("$enabledCount " + tr("active"), if (isExprExtHead) csHead.tertiary else pal.roleFor("ext-active"))
                                PremiumExtStatChip("${repos.size} " + tr("repos"), if (isExprExtHead) csHead.secondary else pal.roleFor("ext-repos"))
                            }
                        }
                        Row(
                            Modifier
                                .clip(RoundedCornerShape(50))
                                .then(
                                    if (isExprExtHead) Modifier.background(csHead.surfaceContainerHigh)
                                    else Modifier
                                        .background(pal.pillBg)
                                        .border(1.dp, pal.accentRim, RoundedCornerShape(50))
                                )
                                .clickable { showSourceLang = true }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                Icons.Filled.Language,
                                contentDescription = sourceLangTitle,
                                tint = if (isExprExtHead) csHead.primary else pal.accentStart,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                "${langGroups.size}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            } else {
                Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 18.dp)) {
                    Text(
                        tr("Extensions"),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        tr("Sources, repos & providers"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        item {
            GlassSearchField(
                value = query,
                onValueChange = { query = it },
                placeholder = tr("Search extensions & sources…"),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = if (com.hikari.app.tv.TvMode.current()) 20.dp else 16.dp,
                        vertical = 12.dp
                    ),
            )
        }
        // Updates found by re-hashing every installed extension against its
        // repo's published fileHash (see ExtensionsViewModel.checkUpdates).
        if (query.isBlank() && outdatedUrls.isNotEmpty()) {
            item {
                val updateCount = if (updatable.isNotEmpty()) updatable.size else outdatedUrls.size
                GlassCard(
                    onClick = if (updatable.isEmpty()) null
                    else ({ picked = emptySet(); showUpdatePicker = true }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val isExprUpd = com.hikari.app.ui.theme.isExpressiveUi()
                        if (isExprUpd) {
                            Box(
                                Modifier
                                    .size(40.dp)
                                    .clip(com.hikari.app.ui.theme.ExpressiveScallopShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    Icons.Filled.Refresh,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        } else {
                            Icon(
                                Icons.Filled.Refresh,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                tr("Extension updates available"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                I18n.t(
                                        if (updateCount == 1) "%s installed extension can be updated"
                                        else "%s installed extensions can be updated"
                                    ).replace("%s", updateCount.toString()),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            // The card opens the chooser (see showUpdatePicker
                            // above); "Update all" on the right stays the
                            // one-tap path for updating everything.
                            if (updatable.isNotEmpty()) {
                                Text(
                                    if (autoUpdateOn) {
                                        tr("Auto-update is on — updating automatically")
                                    } else {
                                        tr("Tap to update one at a time")
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = onUpdateAll,
                            enabled = !busy,
                            shape = if (isExprUpd) RoundedCornerShape(50) else ButtonDefaults.shape,
                        ) {
                            Text(tr("Update all"))
                        }
                    }
                }
            }
        }
        if (busy) {
            item {
                LinearProgressIndicator(Modifier.fillMaxWidth())
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        busyMsg,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    if (installRunning) {
                        Spacer(Modifier.width(12.dp))
                        OutlinedButton(onClick = onStopInstall, enabled = !installStopping) {
                            Text(if (installStopping) tr("Stopping…") else tr("Stop"))
                        }
                    }
                }
            }
        }
        successMsg?.let { msg ->
            item {
                Text(
                    msg,
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }
        }
        errorMsg?.let { msg ->
            item {
                Text(
                    msg,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }
        }
        if (query.isNotBlank()) {
            extensionsSearchItems(
                query = query,
                repos = repos,
                pluginsByRepo = pluginsByRepo,
                repoState = repoState,
                providers = providers,
                installedUrls = installedUrls,
                outdatedUrls = outdatedUrls,
                busy = busy,
                onOpenRepo = onOpenRepo,
                onRefreshRepo = onRefreshRepo,
                onInstallPlugin = onInstallPlugin,
                onUninstallPlugin = onUninstallPlugin,
                onUpdatePlugin = { p, kind -> onUpdatePlugin(p, kind) },
                onDeleteProvider = onDeleteProvider,
                onToggleProvider = onToggleProvider,
                cs3SettingsIds = cs3SettingsIds,
                onOpenSettings = onOpenSettings,
                testStatus = testStatus,
                onTestInstalled = onTestInstalled,
                onTestDownload = onTestDownload,
                reinstallFor = reinstallFor,
                onRepairAllMissing = onRepairAllMissing,
                tv = tvBrowser,
                providerKeys = providerKeys,
            )
            return@LazyColumn
        }
        // Television opens on a cinematic header — the screen's name with its
        // counts — instead of dropping straight into cards.
        // Direct Extensions content on TV — no banner box above it.
        if (premExtHub && !tvBrowser) {
            item(key = "prem-ext-quick-hub") {
                val enabledCount = providers.count { it.config.enabled }
                val pal = rememberPremiumPalette()
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // Hero hub card -> All sources overview
                    PremiumBentoCard(
                        highlighted = true,
                        onClick = onOpenSources,
                    ) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            SettingsThemeTile(Icons.Filled.Extension, "Installed", 48.dp)
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    tr("All sources & management"),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                                Text(
                                    I18n.t(if (providers.size == 1) "%s extension installed" else "%s extensions installed").replace("%s", providers.size.toString()) +
                                        " · " + I18n.t("%s enabled").replace("%s", enabledCount.toString()),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isExprHub) MaterialTheme.colorScheme.primary else pal.accentStart,
                                )
                            }
                            Icon(
                                Icons.Filled.ChevronRight,
                                contentDescription = null,
                                tint = if (isExprHub) MaterialTheme.colorScheme.primary else pal.accentStart,
                            )
                        }
                    }
                    // 3 Quick Bento Action Tiles: All Repos / Installed / Clone Site
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        PremiumExtQuickTile(
                            icon = Icons.Filled.Folder,
                            title = tr("Repos"),
                            badge = "${repos.size}",
                            brandKey = "repos",
                            index = 0,
                            modifier = Modifier.weight(1f),
                            onClick = onOpenAllRepos,
                        )
                        PremiumExtQuickTile(
                            icon = Icons.Filled.Extension,
                            title = tr("Installed"),
                            badge = "${providers.size}",
                            brandKey = "installed",
                            index = 1,
                            modifier = Modifier.weight(1f),
                            onClick = onOpenInstalled,
                        )
                        PremiumExtQuickTile(
                            icon = Icons.Filled.ContentCopy,
                            title = tr("Clone"),
                            badge = tr("Site"),
                            brandKey = "clone",
                            index = 2,
                            modifier = Modifier.weight(1f),
                            onClick = onCloneSite,
                        )
                    }
                }
            }
            item { SectionHeader(tr("Video & Anime Engines")) }
            item(key = "prem-ext-video-grid") {
                fun repoCount(kind: RepoKind) = repos.count { it.kind == kind }
                val stremioCount = providers.count { it.config.type == ProviderType.STREMIO }
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PremiumExtEngineTile(Icons.Filled.Cloud, tr("CloudStream"), "${repoCount(RepoKind.CS3)} " + tr("repos"), "cs3", 0, Modifier.weight(1f)) { onOpenFolder(SourceFolder.CLOUDSTREAM) }
                        PremiumExtEngineTile(HikariTorii, tr("Hikari"), "${repoCount(RepoKind.HIKARI)} " + tr("repos"), "hikari", 1, Modifier.weight(1f)) { onOpenFolder(SourceFolder.HIKARI) }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PremiumExtEngineTile(NuvioTriangle, tr("Nuvio"), "${repoCount(RepoKind.NUVIO)} " + tr("repos"), "nuvio", 2, Modifier.weight(1f)) { onOpenFolder(SourceFolder.NUVIO) }
                        PremiumExtEngineTile(Icons.Filled.CloudQueue, tr("SkyStream"), "${repoCount(RepoKind.SKYSTREAM)} " + tr("repos"), "skystream", 3, Modifier.weight(1f)) { onOpenFolder(SourceFolder.SKYSTREAM) }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PremiumExtEngineTile(Icons.Filled.Spa, tr("Aniyomi"), "${repoCount(RepoKind.ANIYOMI)} " + tr("repos"), "aniyomi", 4, Modifier.weight(1f)) { onOpenFolder(SourceFolder.ANIYOMI) }
                        PremiumExtEngineTile(Icons.Filled.Tv, tr("Vega"), "${repoCount(RepoKind.VEGA)} " + tr("repos"), "vega", 5, Modifier.weight(1f)) { onOpenFolder(SourceFolder.VEGA) }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PremiumExtEngineTile(Icons.Filled.Movie, tr("Zangetsu"), "${repoCount(RepoKind.ZANGETSU)} " + tr("repos"), "zangetsu", 6, Modifier.weight(1f)) { onOpenFolder(SourceFolder.ZANGETSU) }
                        PremiumExtEngineTile(StremioDiamond, tr("Stremio"), "$stremioCount " + tr("addons"), "stremio", 7, Modifier.weight(1f)) { onOpenFolder(SourceFolder.STREMIO) }
                    }
                }
            }
            item { SectionHeader(tr("Manga & Novels")) }
            item(key = "prem-ext-manga-grid") {
                val anymexCount = repos.count { it.kind == RepoKind.SORA || it.kind == RepoKind.ANYMEX }
                val kotatsuCount = repos.count { it.kind == RepoKind.KOTATSU }
                val lnCount = repos.count { it.kind == RepoKind.LNREADER }
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PremiumExtEngineTile(AnymexA, tr("Anymex / Sora"), "$anymexCount " + tr("repos"), "anymex", 0, Modifier.weight(1f)) { onOpenFolder(SourceFolder.ANYMEX_HOME) }
                        PremiumExtEngineTile(Icons.Filled.MenuBook, tr("Kotatsu"), "$kotatsuCount " + tr("repos"), "kotatsu", 1, Modifier.weight(1f)) { onOpenFolder(SourceFolder.KOTATSU) }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PremiumExtEngineTile(Icons.Filled.MenuBook, tr("LNReader"), "$lnCount " + tr("repos"), "lnreader", 2, Modifier.weight(1f)) { onOpenFolder(SourceFolder.LNREADER) }
                        PremiumExtEngineTile(Icons.Filled.Extension, tr("Seanime"), "${repos.count { it.kind == RepoKind.SEANIME }} " + tr("repos"), "seanime", 3, Modifier.weight(1f)) { onOpenFolder(SourceFolder.SEANIME) }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PremiumExtEngineTile(Icons.Filled.Language, tr("Source language"), sourceLangSubtitle, "language", 3, Modifier.weight(1f)) { showSourceLang = true }
                        PremiumExtEngineTile(Icons.Filled.Dns, tr("Media Servers"), serversSubtitle, "servers", 1, Modifier.weight(1f)) { showServersDialog = true }
                    }
                }
            }
            item { SectionHeader(tr("Live TV, Scrapers & Web")) }
            item(key = "prem-ext-tools-card") {
                val autoSiteCount = remember(providers) {
                    providers.count { com.hikari.app.providers.UniversalScraper.isAutoSite(it.config) }
                }
                val iptvCount = remember(providers) {
                    providers.count { it.config.type == ProviderType.IPTV }
                }
                val pal = rememberPremiumPalette()
                PremiumBentoCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                ) {
                    SourceActionRow(
                        icon = Icons.Filled.AutoAwesome,
                        title = tr("Auto extensions"),
                        subtitle = "$autoSiteCount · " + tr("Add any site URL · auto sniffing"),
                        onClick = { onOpenFolder(SourceFolder.AUTO_SITE) },
                    )
                    HorizontalDivider(color = pal.divider, modifier = Modifier.padding(start = 62.dp, end = 14.dp))
                    SourceActionRow(
                        icon = Icons.Filled.LiveTv,
                        title = tr("IPTV playlists"),
                        subtitle = "$iptvCount · " + tr("M3U / M3U8 links and files"),
                        onClick = { onOpenFolder(SourceFolder.IPTV) },
                    )
                    HorizontalDivider(color = pal.divider, modifier = Modifier.padding(start = 62.dp, end = 14.dp))
                    SourceActionRow(
                        icon = Icons.Filled.Build,
                        title = tr("Add universal scraper"),
                        subtitle = tr("JSON config · scriptable scraper"),
                        onClick = onAddScraper,
                    )
                    HorizontalDivider(color = pal.divider, modifier = Modifier.padding(start = 62.dp, end = 14.dp))
                    SourceActionRow(
                        icon = Icons.Filled.Public,
                        title = tr("Add website"),
                        subtitle = tr("Opens in the ad-free web view"),
                        onClick = onAddSite,
                    )
                    HorizontalDivider(color = pal.divider, modifier = Modifier.padding(start = 62.dp, end = 14.dp))
                    SourceActionRow(
                        icon = Icons.Filled.FlashOn,
                        title = tr("Debrid Services"),
                        subtitle = debridLabel,
                        onClick = { showDebridDialog = true },
                    )
                }
            }
        } else {
        item {
            val enabledCount = providers.count { it.config.enabled }
            GlassCard(
                onClick = onOpenSources,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = if (com.hikari.app.tv.TvMode.current()) 20.dp else 16.dp,
                        vertical = 12.dp
                    )
            ) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .background(
                            androidx.compose.ui.graphics.Brush.horizontalGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                    androidx.compose.ui.graphics.Color.Transparent,
                                )
                            )
                        )
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Theme glyph tile: no picture icons anywhere on this screen.
                    SettingsThemeTile(Icons.Filled.Extension, "Installed", 50.dp)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            I18n.t(if (providers.size == 1) "%s extension installed" else "%s extensions installed").replace("%s", providers.size.toString()),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            I18n.t(if (repos.size == 1) "%s repo" else "%s repos").replace("%s", repos.size.toString()) + " · " + I18n.t("%s enabled").replace("%s", enabledCount.toString()),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        Icons.Filled.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        // Source language: a medium row (not a big card) — the label always
        // fits in full. Opens the Select Language dialog.
        item {
            GlassCard(
                onClick = { showSourceLang = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = if (com.hikari.app.tv.TvMode.current()) 20.dp else 16.dp,
                        vertical = 4.dp
                    )
            ) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SettingsThemeTile(Icons.Filled.Language, "Language", 40.dp)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            sourceLangTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            sourceLangSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        Icons.Filled.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        item { SectionHeader("Add a source") }
        item {
            if (com.hikari.app.tv.TvMode.current()) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    @androidx.compose.runtime.Composable fun androidx.compose.foundation.layout.RowScope.srcCard(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, sub: String, onClick: () -> Unit) {
                        com.hikari.app.tv.TvSettingsSourceCard(icon = icon, title = title, subtitle = sub, onClick = onClick, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        srcCard(Icons.Filled.Folder, tr("All installed repos"), tr("All repos you've added · ") + repos.size + " total", onOpenAllRepos)
                        srcCard(Icons.Filled.Extension, tr("Installed extensions"), tr("Manage, toggle & uninstall · ") + providers.size + " installed", onOpenInstalled)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        srcCard(Icons.Filled.ContentCopy, tr("Clone site"), tr("Moved domain? Your clones live here"), onCloneSite)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        srcCard(Icons.Filled.Cloud, tr("CloudStream repos"), tr("repo.json · CloudStream extensions"), { onOpenFolder(SourceFolder.CLOUDSTREAM) })
                        srcCard(HikariTorii, tr("Hikari repos"), tr("repo.json · Hikari extensions"), { onOpenFolder(SourceFolder.HIKARI) })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        srcCard(NuvioTriangle, tr("Nuvio repos"), tr("manifest.json · Nuvio providers"), { onOpenFolder(SourceFolder.NUVIO) })
                        srcCard(Icons.Filled.CloudQueue, tr("SkyStream repos"), tr("repo.json · SkyStream extensions"), { onOpenFolder(SourceFolder.SKYSTREAM) })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        srcCard(Icons.Filled.Spa, tr("Aniyomi repos"), tr("index.min.json · Aniyomi extensions"), { onOpenFolder(SourceFolder.ANIYOMI) })
                        srcCard(Icons.Filled.Tv, tr("Vega repos"), tr("manifest.json · Vega providers"), { onOpenFolder(SourceFolder.VEGA) })
                        srcCard(Icons.Filled.Movie, tr("Zangetsu repos"), tr("index.json · Zangetsu sources"), { onOpenFolder(SourceFolder.ZANGETSU) })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        srcCard(Icons.Filled.MenuBook, tr("LNReader repos"), tr("plugins.min.json · LNReader novel sources"), { onOpenFolder(SourceFolder.LNREADER) })
                        srcCard(AnymexA, tr("Anymex"), tr("Sora sources · Anymex extensions"), { onOpenFolder(SourceFolder.ANYMEX_HOME) })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        srcCard(Icons.Filled.MenuBook, tr("Kotatsu repos"), tr("kotatsu-parsers · Kotatsu manga sources"), { onOpenFolder(SourceFolder.KOTATSU) })
                        srcCard(Icons.Filled.Extension, tr("Seanime repos"), tr("marketplace · JS/TS extensions"), { onOpenFolder(SourceFolder.SEANIME) })
                        srcCard(StremioDiamond, tr("Stremio addons"), tr("manifest.json · Stremio addons"), { onOpenFolder(SourceFolder.STREMIO) })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        srcCard(Icons.Filled.Dns, tr("Media Servers"), serversSubtitle, { showServersDialog = true })
                        srcCard(Icons.Filled.FlashOn, tr("Debrid Services"), debridLabel, { showDebridDialog = true })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        srcCard(Icons.Filled.AutoAwesome, tr("Auto extensions"), tr("Add any site URL · auto sniffing"), { onOpenFolder(SourceFolder.AUTO_SITE) })
                        srcCard(Icons.Filled.LiveTv, tr("IPTV playlists"), tr("M3U / M3U8 links and files · live channels"), { onOpenFolder(SourceFolder.IPTV) })
                        srcCard(Icons.Filled.Language, sourceLangTitle, sourceLangSubtitle, { showSourceLang = true })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        srcCard(Icons.Filled.Build, tr("Add universal scraper"), tr("JSON config · scriptable scraper"), onAddScraper)
                        srcCard(Icons.Filled.Public, tr("Add website"), tr("Opens in the ad-free web view"), onAddSite)
                    }
                }
            } else {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Column {
                    SourceActionRow(
                        icon = Icons.Filled.Folder,
                        title = tr("All installed repos"),
                        subtitle = tr("All repos you've added · ") + repos.size + " total",
                        onClick = onOpenAllRepos
                    )
                    SourceDivider()
                    SourceActionRow(
                        icon = Icons.Filled.Extension,
                        title = tr("Installed extensions"),
                        subtitle = tr("Manage, toggle & uninstall · ") + providers.size + " installed",
                        onClick = onOpenInstalled
                    )
                    SourceDivider()
                    SourceActionRow(
                        icon = Icons.Filled.ContentCopy,
                        title = tr("Clone site"),
                        subtitle = tr("Moved domain? Your clones live here"),
                        onClick = onCloneSite
                    )
                    SourceDivider()
                    SourceActionRow(
                        icon = Icons.Filled.Cloud,
                        title = tr("CloudStream repos"),
                        subtitle = tr("repo.json · CloudStream extensions"),
                        onClick = { onOpenFolder(SourceFolder.CLOUDSTREAM) }
                    )
                    SourceDivider()
                    SourceActionRow(
                        icon = HikariTorii,
                        title = tr("Hikari repos"),
                        subtitle = tr("repo.json · Hikari extensions"),
                        onClick = { onOpenFolder(SourceFolder.HIKARI) }
                    )
                    SourceDivider()
                    SourceActionRow(
                        icon = NuvioTriangle,
                        title = tr("Nuvio repos"),
                        subtitle = tr("manifest.json · Nuvio providers"),
                        onClick = { onOpenFolder(SourceFolder.NUVIO) }
                    )
                    SourceDivider()
                    SourceActionRow(
                        icon = Icons.Filled.CloudQueue,
                        title = tr("SkyStream repos"),
                        subtitle = tr("repo.json · SkyStream extensions"),
                        onClick = { onOpenFolder(SourceFolder.SKYSTREAM) }
                    )
                    SourceDivider()
                    SourceActionRow(
                        icon = Icons.Filled.Spa,
                        title = tr("Aniyomi repos"),
                        subtitle = tr("index.min.json · Aniyomi extensions"),
                        onClick = { onOpenFolder(SourceFolder.ANIYOMI) }
                    )
                    SourceDivider()
                    SourceActionRow(
                        icon = Icons.Filled.Tv,
                        title = tr("Vega repos"),
                        subtitle = tr("manifest.json · Vega providers"),
                        onClick = { onOpenFolder(SourceFolder.VEGA) }
                    )
                    SourceDivider()
                    SourceActionRow(
                        icon = Icons.Filled.Movie,
                        title = tr("Zangetsu repos"),
                        subtitle = tr("index.json · Zangetsu sources"),
                        onClick = { onOpenFolder(SourceFolder.ZANGETSU) }
                    )
                    SourceDivider()
                    SourceActionRow(
                        icon = Icons.Filled.MenuBook,
                        title = tr("LNReader repos"),
                        subtitle = tr("plugins.min.json · LNReader novel sources"),
                        onClick = { onOpenFolder(SourceFolder.LNREADER) }
                    )
                    SourceDivider()
                    SourceActionRow(
                        icon = AnymexA,
                        title = tr("Anymex"),
                        subtitle = tr("Sora sources · Anymex extensions"),
                        onClick = { onOpenFolder(SourceFolder.ANYMEX_HOME) }
                    )
                    SourceDivider()
                    SourceActionRow(
                        icon = Icons.Filled.MenuBook,
                        title = tr("Kotatsu repos"),
                        subtitle = tr("kotatsu-parsers · Kotatsu manga sources"),
                        onClick = { onOpenFolder(SourceFolder.KOTATSU) }
                    )
                    SourceDivider()
                    SourceActionRow(
                        icon = StremioDiamond,
                        title = tr("Stremio addons"),
                        subtitle = tr("manifest.json · Stremio addons"),
                        onClick = { onOpenFolder(SourceFolder.STREMIO) }
                    )
                    SourceDivider()
                    SourceActionRow(
                        icon = Icons.Filled.AutoAwesome,
                        title = tr("Auto extensions"),
                        subtitle = tr("Add any site URL · auto catalogue & sniffing"),
                        onClick = { onOpenFolder(SourceFolder.AUTO_SITE) }
                    )
                    SourceDivider()
                    SourceActionRow(
                        icon = Icons.Filled.LiveTv,
                        title = tr("IPTV playlists"),
                        subtitle = tr("M3U / M3U8 links and files · live channels"),
                        onClick = { onOpenFolder(SourceFolder.IPTV) }
                    )
                    SourceDivider()
                    SourceActionRow(
                        icon = Icons.Filled.Build,
                        title = tr("Add universal scraper"),
                        subtitle = tr("JSON config · scriptable scraper"),
                        onClick = onAddScraper
                    )
                    SourceDivider()
                    SourceActionRow(
                        icon = Icons.Filled.Public,
                        title = tr("Add website"),
                        subtitle = tr("Opens in the ad-free web view"),
                        onClick = onAddSite
                    )
                    SourceDivider()
                    SourceActionRow(
                        icon = Icons.Filled.Extension,
                        title = tr("Seanime repos"),
                        subtitle = tr("marketplace · JS/TS extensions"),
                        onClick = { onOpenFolder(SourceFolder.SEANIME) }
                    )
                    SourceDivider()
                    SourceActionRow(
                        icon = Icons.Filled.Dns,
                        title = tr("Media Servers"),
                        subtitle = serversSubtitle,
                        onClick = { showServersDialog = true }
                    )
                    SourceDivider()
                    SourceActionRow(
                        icon = Icons.Filled.FlashOn,
                        title = tr("Debrid Services"),
                        subtitle = debridLabel,
                        onClick = { showDebridDialog = true }
                    )
                }
            }
            }
        }

        item { SectionHeader("Webview sites") }
        }
        item {
            SitesFolder(
                sites = sites,
                onOpenPage = onOpenSitesPage,
            )
        }
        item { Spacer(Modifier.height(8.dp)) }
    }
    }
    if (showSourceLang) {
        SourceLanguageDialog(
            groups = langGroups,
            onToggleProvider = onToggleProvider,
            onDismiss = { showSourceLang = false }
        )
    }
}

@Composable
private fun SourceLanguageDialog(
    groups: List<SourceLangs.LangGroup>,
    onToggleProvider: (String, Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val title = tr("Select Language")
    val allTitle = tr("All Languages")
    val cancel = tr("Cancel")
    val confirm = tr("Confirm")
    val searchHint = tr("Search languages or sources…")
    val noMatch = tr("No language or source matches that search.")
    // One box answers both questions the user asked: a language name jumps
    // straight to its group ("deu" -> Deutsch), and a source name shows the
    // matching sources across every language group ("1shows" shows it even
    // under whichever language it is banked in).
    var langQuery by remember { mutableStateOf("") }
    val filtered = remember(groups, langQuery) {
        val q = langQuery.trim().lowercase()
        if (q.isBlank()) groups
        else groups.mapNotNull { g ->
            val langHit = g.display.lowercase().contains(q) ||
                g.code.lowercase().contains(q)
            if (langHit) g
            else {
                val hits = g.members.filter { m ->
                    m.config.name.lowercase().contains(q) ||
                        m.config.type.groupLabel.lowercase().contains(q)
                }
                if (hits.isEmpty()) null else g.copy(members = hits)
            }
        }
    }
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(if (com.hikari.app.tv.TvMode.current()) 24.dp else 28.dp),
            color = if (com.hikari.app.tv.TvMode.current()) com.hikari.app.tv.TvObsidian.SurfaceElevated
            else MaterialTheme.colorScheme.surface,
            border = if (com.hikari.app.tv.TvMode.current()) BorderStroke(
                1.dp,
                com.hikari.app.tv.TvObsidian.GlassEdgeStrong,
            ) else null,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(Modifier.fillMaxWidth()) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(if (com.hikari.app.tv.TvMode.current()) 24.dp else 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (com.hikari.app.tv.TvMode.current()) {
                        com.hikari.app.tv.TvObsidianSectionLabel(title = title)
                    } else {
                        Text(
                            title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    GlassSearchField(
                        value = langQuery,
                        onValueChange = { langQuery = it },
                        placeholder = searchHint,
                        modifier = Modifier.fillMaxWidth()
                    )
                    val allMembers = remember(groups) { groups.flatMap { it.members } }
                    val allOn = allMembers.isNotEmpty() && allMembers.all { it.config.enabled }
                    val allCount = allMembers.count { it.config.enabled }
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                allTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "$allCount / ${allMembers.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                        Switch(
                            checked = allOn,
                            onCheckedChange = { on ->
                                allMembers.forEach { m -> onToggleProvider(m.config.id, on) }
                            }
                        )
                    }
                    LazyColumn(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(max = 430.dp),
                        contentPadding = PaddingValues(bottom = 84.dp)
                    ) {
                        if (filtered.isEmpty()) {
                            item {
                                Text(
                                    noMatch,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = 16.dp)
                                )
                            }
                        }
                        filtered.forEach { group ->
                            item(key = "dlgheader-" + group.code) {
                                SourceLangHeaderRow(group = group, onToggleProvider = onToggleProvider)
                            }
                            items(group.members, key = { "dlgsrc-" + group.code + "-" + it.config.id }) { p ->
                                com.hikari.app.ui.premium.PremiumItem {
                                SourceLangSourceRow(p = p, onToggleProvider = onToggleProvider)
                                }  // PremiumItem
                            }
                        }
                    }
                }
                Row(
                    Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 20.dp, bottom = 16.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        modifier = Modifier.shadow(6.dp, RoundedCornerShape(50))
                    ) { Text(cancel) }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        modifier = Modifier.shadow(6.dp, RoundedCornerShape(50))
                    ) { Text(confirm) }
                }
            }
        }
    }
}

@Composable
private fun SourceLangHeaderRow(
    group: SourceLangs.LangGroup,
    onToggleProvider: (String, Boolean) -> Unit,
) {
    val allOn = group.members.all { it.config.enabled }
    val onCount = group.members.count { it.config.enabled }
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 16.dp, top = 10.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                group.display,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                "$onCount / ${group.members.size}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
        Switch(
            checked = allOn,
            onCheckedChange = { on ->
                group.members.forEach { m -> onToggleProvider(m.config.id, on) }
            }
        )
    }
}

/** One source row inside the Select Language dialog: icon, name, engine, checkbox. */
@Composable
private fun SourceLangSourceRow(
    p: ContentProvider,
    onToggleProvider: (String, Boolean) -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 3.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable { onToggleProvider(p.config.id, !p.config.enabled) }
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            ProviderIcon(p, Modifier.size(24.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            androidx.compose.foundation.layout.Row(
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
            ) {
                Text(
                    p.config.name,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                com.hikari.app.ui.components.LangTag(
                    com.hikari.app.ui.SourceLangs.codeOf(p),
                    modifier = Modifier.padding(start = 6.dp)
                )
            }
            Text(
                p.config.type.groupLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Checkbox(
            checked = p.config.enabled,
            onCheckedChange = { on -> onToggleProvider(p.config.id, on) }
        )
    }
}

private fun LazyListScope.extensionsSearchItems(
    query: String,
    repos: List<Cs3Repo>,
    pluginsByRepo: Map<String, List<Cs3RepoPlugin>>,
    repoState: Map<String, RepoLoadState>,
    providers: List<ContentProvider>,
    installedUrls: Set<String>,
    outdatedUrls: Set<String>,
    busy: Boolean,
    onOpenRepo: (Cs3Repo) -> Unit,
    onRefreshRepo: (Cs3Repo) -> Unit,
    onInstallPlugin: (Cs3RepoPlugin, RepoKind) -> Unit,
    onUninstallPlugin: (Cs3RepoPlugin, RepoKind) -> Unit,
    onUpdatePlugin: (Cs3RepoPlugin, RepoKind) -> Unit,
    onDeleteProvider: (String) -> Unit,
    onToggleProvider: (String, Boolean) -> Unit,
    cs3SettingsIds: Set<String>,
    onOpenSettings: (ContentProvider) -> Unit,
    testStatus: Map<String, ProviderTest> = emptyMap(),
    onTestInstalled: (String) -> Unit = {},
    onTestDownload: (Cs3RepoPlugin) -> Unit = {},
    /** Re-installs one missing-file extension (repair). Null hides the button. */
    reinstallFor: ((ContentProvider) -> Unit)? = null,
    /** Repairs every missing-file extension at once. Null hides the button. */
    onRepairAllMissing: (() -> Unit)? = null,
    /** The reference 2-per-row grid instead of phone rows. Passed in (rather
     *  than read here) because a LazyListScope cannot call TvMode itself. */
    tv: Boolean = false,
    /** Precomputed installed-provider match keys (see [providerKeySets]):
     *  a LazyListScope has no composition of its own to remember them in. */
    providerKeys: List<Pair<ContentProvider, Set<String>>> = emptyList(),
) {
    val q = query.trim()
    val installedMatches = providers.filter { it.config.name.contains(q, ignoreCase = true) }
    val pluginMatches = repos.flatMap { repo ->
        (pluginsByRepo[repo.url] ?: emptyList())
            .filter { it.name.contains(q, ignoreCase = true) || it.url.contains(q, ignoreCase = true) }
            .map { repo to it }
    }
    val awaiting = repos.filter { pluginsByRepo[it.url] == null }
    val failedRepos = awaiting.filter { repoState[it.url]?.error != null }
    val pendingRepos = awaiting.filter { repoState[it.url]?.error == null }
    val stillLoading = pendingRepos.isNotEmpty()

    if (installedMatches.isEmpty() && pluginMatches.isEmpty()) {
        item {
            EmptyState(
                title = if (stillLoading) "Searching…" else "No matches",
                subtitle = if (stillLoading)
                    "Repos are still loading — results will appear as they arrive."
                else
                    "Nothing matches \"$q\". Try a different name.",
                actionLabel = if (failedRepos.isNotEmpty()) "Retry failed repos" else null,
                action = if (failedRepos.isNotEmpty()) {
                    { failedRepos.forEach { onRefreshRepo(it) } }
                } else null
            )
        }
        if (awaiting.isNotEmpty()) repoStatusItems(awaiting, repoState, onRefreshRepo)
        return
    }

    if (installedMatches.isNotEmpty()) {
        val installedRecords = ProviderPacks.rows(installedMatches)
        val missingHere = installedRecords.count { rec -> rec.members.any { isMissingFile(it) } }
        item {
            RepairSectionHeader(
                title = "Installed · ${installedRecords.size}",
                missingCount = missingHere,
                onRepairAll = onRepairAllMissing,
            )
        }
        items(installedRecords, key = { "inst-" + it.key }) { pack ->
            com.hikari.app.ui.premium.PremiumItem {
            ProviderRecordRow(
                pack = pack,
                statusFor = { p -> pluginStatus(p) },
                testFor = { p -> testStatus["inst::" + p.config.id] },
                onTest = { p -> onTestInstalled(p.config.id) },
                onToggleProvider = onToggleProvider,
                onDeleteProvider = onDeleteProvider,
                settingsFor = { p ->
                    if (hasSettingsScreen(p, cs3SettingsIds)) { { onOpenSettings(p) } } else null
                },
                reinstallFor = reinstallFor,
            )
            }  // PremiumItem
        }
    }

    if (pluginMatches.isNotEmpty()) {
        if (tv) {
            // TV: the same reference 2-per-row grid as the repo page. The
            // repo name rides in each card's meta line, so no per-row repo
            // button is needed; a Dart-only entry installs its JS twin, the
            // same answer the phone row gives it.
            item { SectionHeader("Repos · ${pluginMatches.size}") }
            pluginMatches.chunked(2).forEachIndexed { gi, pair ->
                item(key = "tvsearch-$gi-" + pair.joinToString("|") { it.first.url + "|" + it.second.url }) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        pair.forEach { (repo, p) ->
                            Box(Modifier.weight(1f)) {
                                val jsTwin = if (isDartOnlyPlugin(p)) pluginMatches.firstOrNull { m ->
                                    m.second.url != p.url && !isDartOnlyPlugin(m.second) &&
                                        m.second.name.equals(p.name, ignoreCase = true)
                                } else null
                                TvPluginCardEntry(
                                    p = p,
                                    repo = repo,
                                    providers = providers,
                                    installedUrls = installedUrls,
                                    outdatedUrls = outdatedUrls,
                                    onInstall = {
                                        val twin = jsTwin
                                        if (twin != null) onInstallPlugin(twin.second, twin.first.kind)
                                        else onInstallPlugin(p, repo.kind)
                                    },
                                    onUninstall = { onUninstallPlugin(p, repo.kind) },
                                    onUpdate = { onUpdatePlugin(p, repo.kind) },
                                    onOpenSettings = onOpenSettings,
                                    cs3SettingsIds = cs3SettingsIds,
                                    providerKeys = providerKeys,
                                )
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        } else {
        item { SectionHeader("Repos · ${pluginMatches.size}") }
        items(pluginMatches, key = { "plug-" + it.first.url + "|" + it.second.url }, contentType = { "plug" }) { match ->
            com.hikari.app.ui.premium.PremiumItem {
            val repo = match.first
            val p = match.second
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                TextButton(
                    onClick = { onOpenRepo(repo) },
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                ) {
                    Text(
                        repo.name.ifBlank { repo.url },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                val jsTwin = if (isDartOnlyPlugin(p)) pluginMatches.firstOrNull { m ->
                    m.second.url != p.url && !isDartOnlyPlugin(m.second) &&
                        m.second.name.equals(p.name, ignoreCase = true)
                } else null
                // One provider lookup per row (was four full scans): the
                // status, buttons and settings target all share it.
                val target = installedProviderFor(p, providers, providerKeys)
                val tkey = if (target != null) "inst::" + target.config.id else "repo::" + p.url
                val tstat = testStatus[tkey]
                PluginRow(
                    p = p,
                    installed = SourceUrls.anyKeyIn(p.url, installedUrls),
                    onInstall = { onInstallPlugin(p, repo.kind) },
                    onUninstall = { onUninstallPlugin(p, repo.kind) },
                    testText = tstat?.text,
                    testOk = tstat?.ok == true,
                    testing = tstat?.testing == true,
                    onTest = {
                        if (target != null) onTestInstalled(target.config.id)
                        else onTestDownload(p)
                    },
                    onSettings = repoPluginSettingsTarget(p, providers, cs3SettingsIds, providerKeys)
                        ?.let { t -> { onOpenSettings(t) } },
                    updateAvailable = SourceUrls.anyKeyIn(p.url, outdatedUrls),
                    onUpdate = { onUpdatePlugin(p, repo.kind) },
                    kind = repo.kind,
                    repoUrl = repo.url,
                    repoName = repo.name,
                    jsTwinName = jsTwin?.second?.name,
                    onInstallJs = jsTwin?.let { t -> { onInstallPlugin(t.second, t.first.kind) } },
                )
            }
            }  // PremiumItem
        }
        }
    }

    if (awaiting.isNotEmpty()) repoStatusItems(awaiting, repoState, onRefreshRepo)
}

/** Rows for repos whose plugin list isn't loaded yet — a spinner while it's on
 *  its way, or the error plus a Retry button when the fetch failed. Keeps the
 *  search results honest instead of quietly omitting those repos' entries. */
private fun LazyListScope.repoStatusItems(
    repos: List<Cs3Repo>,
    repoState: Map<String, RepoLoadState>,
    onRefreshRepo: (Cs3Repo) -> Unit,
) {
    item { SectionHeader("Repos loading · ${repos.size}") }
    items(repos, key = { "pending-" + it.url }) { repo ->
        com.hikari.app.ui.premium.PremiumItem {
        val state = repoState[repo.url]
        val err = state?.error
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    repo.name.ifBlank { repo.url },
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    when {
                        err != null -> err
                        state?.loading == true -> "Loading plugins…"
                        else -> "Not loaded yet"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (err != null) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (err != null) {
                TextButton(
                    onClick = { onRefreshRepo(repo) },
                    modifier = Modifier.tvPress(previewPass = true, onClick = { onRefreshRepo(repo) }),
                ) { Text(tr("Retry")) }
            } else {
                CircularProgressIndicator(
                    Modifier.size(18.dp),
                    strokeWidth = 2.dp
                )
            }
        }
        }  // PremiumItem
    }
}

/**
 * One line of a repo's extension listing: either a section heading or an
 * extension. See [RepoPluginsView], which builds the list of them once.
 */
private sealed interface RepoListEntry {
    /** Its own key: a heading has no URL, and a heading's text is unique in one
     *  listing, so this is stable across a re-listing. */
    val key: String

    data class Head(val title: String, val count: Int) : RepoListEntry {
        override val key: String get() = "head|$title"
    }

    data class Row(val plugin: Cs3RepoPlugin) : RepoListEntry {
        // Namespaced AND position-stable: the same file can be listed twice
        // (mirrors), and a bare URL as a key is then a hard Compose crash
        // ("Key … was already used"). The URL still leads so re-listings keep
        // stable keys; duplicates are dropped where the list is drawn.
        override val key: String get() = "plug|" + plugin.url
    }
}

/** A section heading inside a repo's listing ("Anime extensions", 84). */
@Composable
private fun RepoGroupHeader(title: String, count: Int) {
    if (com.hikari.app.tv.TvMode.current()) {
        com.hikari.app.tv.TvObsidianSectionLabel(
            title = title,
            count = count,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
        )
        return
    }
    if ((isPremiumUi() || com.hikari.app.ui.theme.isExpressiveUi()) && !com.hikari.app.tv.TvMode.current()) {
        PremiumSectionHeader(
            title = title,
            count = count,
            modifier = Modifier.padding(top = 14.dp, bottom = 2.dp),
        )
        return
    }
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = 16.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f),
        )
        Text(
            count.toString(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** One of the "All / Manga / Anime" chips above a mixed repo's listing. */
@Composable
private fun RepoKindChip(label: String, selected: Boolean, onClick: () -> Unit) {
    if (com.hikari.app.tv.TvMode.current()) {
        val shape = RoundedCornerShape(999.dp)
        Surface(
            onClick = onClick,
            shape = shape,
            color = if (selected) com.hikari.app.tv.TvObsidian.Accent
            else com.hikari.app.tv.TvObsidian.SurfaceElevated,
            border = BorderStroke(
                1.dp,
                if (selected) com.hikari.app.tv.TvObsidian.AccentGlow
                else com.hikari.app.tv.TvObsidian.GlassEdgeStrong,
            ),
            modifier = Modifier.tvPress(onClick = onClick),
        ) {
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                color = if (selected) com.hikari.app.tv.TvObsidian.OnAccent
                else com.hikari.app.tv.TvObsidian.TextPrimary,
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            )
        }
        return
    }
    if (com.hikari.app.ui.theme.isExpressiveUi() && !com.hikari.app.tv.TvMode.current()) {
        Box(
            Modifier
                .clip(RoundedCornerShape(50))
                .background(
                    if (selected) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceContainerLow
                )
                .clickable(onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 8.dp),
        ) {
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
        return
    }
    if (isPremiumUi() && !com.hikari.app.tv.TvMode.current()) {
        val pal = rememberPremiumPalette()
        Box(
            Modifier
                .clip(RoundedCornerShape(50))
                .then(
                    if (selected) Modifier.background(pal.accentStart)
                    else Modifier.background(pal.pillBg).border(0.8.dp, pal.pillBorder, RoundedCornerShape(50))
                )
                .clickable(onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 7.dp),
        ) {
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Black else FontWeight.SemiBold,
                color = if (selected) pal.onAccent else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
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
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
        )
    }
}

@Composable
private fun RepoPluginsView(
    repo: Cs3Repo,
    plugins: List<Cs3RepoPlugin>,
    state: RepoLoadState,
    isBundle: Boolean = false,
    providers: List<ContentProvider>,
    installedUrls: Set<String>,
    outdatedUrls: Set<String>,
    busy: Boolean,
    busyMsg: String,
    successMsg: String?,
    errorMsg: String?,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onInstall: (Cs3RepoPlugin) -> Unit,
    onUninstall: (Cs3RepoPlugin) -> Unit,
    onUpdate: (Cs3RepoPlugin) -> Unit,
    /** True while a bulk install/update runs, and true again while it is
     *  finishing the extension it is on (see [ExtensionsViewModel.stopBulkInstall]). */
    installRunning: Boolean = false,
    installStopping: Boolean = false,
    onStopInstall: () -> Unit = {},
    onOpenSettings: (ContentProvider) -> Unit,
    onInstallAll: () -> Unit,
    testStatus: Map<String, ProviderTest> = emptyMap(),
    onTestInstalled: (String) -> Unit = {},
    onTestDownload: (Cs3RepoPlugin) -> Unit = {},
    /** Probes every installed provider from this repo at once. */
    onTestAll: () -> Unit = {},
    installedKinds: Map<String, String> = emptyMap(),
) {
    val retryFocus = remember { FocusRequester() }
    val headerRefreshFocus = remember { FocusRequester() }
    val backFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        if (!com.hikari.app.tv.TvMode.isTv) return@LaunchedEffect
        runCatching { kotlinx.coroutines.delay(120) }
        runCatching { backFocus.requestFocus() }
    }

    val cs3SettingsIds = rememberCs3SettingsIds(providers)
    // Installed-provider match keys, built once per provider-set change and
    // shared with the header counts and every row below (see [providerKeySets]).
    val providerKeys = remember(providers) { providerKeySets(providers) }
    val tvRepoPage = com.hikari.app.tv.TvMode.current()
    var filter by rememberSaveable { mutableStateOf("") }
    // Which of the two kinds to show, when this repo holds both. "" = all.
    var kindFilter by rememberSaveable { mutableStateOf("") }
    // Install-state filter: "" = all, "not" = not installed, "installed",
    // "update" = an installed row with a newer version in the repo.
    var installFilter by rememberSaveable { mutableStateOf("") }
    fun kindOf(p: Cs3RepoPlugin): String =
        installedKinds[p.pkg] ?: p.contentKind
    fun isInstalled(p: Cs3RepoPlugin): Boolean =
        SourceUrls.anyKeyIn(p.url, installedUrls)
    fun hasUpdate(p: Cs3RepoPlugin): Boolean =
        SourceUrls.anyKeyIn(p.url, outdatedUrls)
    val mangaCount = plugins.count { kindOf(it) == "manga" }
    val animeCount = plugins.count { kindOf(it) == "anime" }
    val mixed = mangaCount > 0 && animeCount > 0
    val installedTotal = remember(plugins, installedUrls) {
        plugins.count { SourceUrls.anyKeyIn(it.url, installedUrls) }
    }
    val notInstalledTotal = remember(plugins, installedUrls) {
        plugins.count { !isDartOnlyPlugin(it) && !SourceUrls.anyKeyIn(it.url, installedUrls) }
    }
    val updateTotal = remember(plugins, outdatedUrls) {
        plugins.count { SourceUrls.anyKeyIn(it.url, outdatedUrls) }
    }
    val matched = remember(
        plugins, filter, kindFilter, installFilter, installedKinds, installedUrls, outdatedUrls,
    ) {
        plugins.filter { p ->
            val installed = SourceUrls.anyKeyIn(p.url, installedUrls)
            val stateOk = when (installFilter) {
                "not" -> !installed && !isDartOnlyPlugin(p)
                "installed" -> installed
                "update" -> SourceUrls.anyKeyIn(p.url, outdatedUrls)
                else -> true
            }
            (kindFilter.isBlank() || kindOf(p) == kindFilter) &&
                stateOk &&
                (filter.isBlank() ||
                    p.name.contains(filter, ignoreCase = true) ||
                    p.pkg.contains(filter, ignoreCase = true) ||
                    p.description.contains(filter, ignoreCase = true))
        }
    }
    val entries: List<RepoListEntry> = remember(matched, mixed, kindFilter, installedKinds) {
        if (!mixed || kindFilter.isNotBlank()) {
            matched.map { RepoListEntry.Row(it) }
        } else {
            buildList {
                listOf(
                    "anime" to I18n.t("Anime extensions"),
                    "manga" to I18n.t("Manga extensions"),
                ).forEach { (kind, title) ->
                    val group = matched.filter { kindOf(it) == kind }
                    if (group.isEmpty()) return@forEach
                    add(RepoListEntry.Head(title, group.size))
                    group.forEach { add(RepoListEntry.Row(it)) }
                }
                val rest = matched.filter { kindOf(it) != "anime" && kindOf(it) != "manga" }
                if (rest.isNotEmpty()) {
                    add(RepoListEntry.Head(I18n.t("Extensions"), rest.size))
                    rest.forEach { add(RepoListEntry.Row(it)) }
                }
            }
        }
    }
    Column(Modifier.fillMaxSize()) {
        val unit = when (repo.kind) {
            RepoKind.HIKARI -> "extension"
            RepoKind.NUVIO -> "provider"
            RepoKind.SKYSTREAM -> "extension"
            RepoKind.ANIYOMI -> "extension"
            RepoKind.VEGA -> "provider"
            RepoKind.ZANGETSU -> "source"
            RepoKind.LNREADER -> "source"
            RepoKind.SORA -> "source"
            RepoKind.KOTATSU -> "source"
            RepoKind.SEANIME -> "extension"
                                    RepoKind.ANYMEX -> "extension"
            RepoKind.CS3 -> "plugin"
        }
        if ((isPremiumUi() || com.hikari.app.ui.theme.isExpressiveUi()) && !tvRepoPage) {
            PremiumSubPageHeader(
                title = repo.name,
                subtitle = repo.description.takeIf { it.isNotBlank() },
                badge = "${plugins.size} ${unit}${if (plugins.size == 1) "" else "s"}",
                onBack = onBack,
                trailing = {
                    PremiumIconPill(
                        icon = Icons.Filled.Refresh,
                        contentDescription = tr("Refresh repo"),
                        onClick = onRefresh,
                        size = 38.dp,
                    )
                },
            )
        } else if (tvRepoPage) {
            // Compact single-line TV repo toolbar (~40dp total) replacing the
            // 3 stacked rows (banner + full-width search + filter chip strip).
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    onClick = onBack,
                    shape = RoundedCornerShape(999.dp),
                    color = com.hikari.app.tv.TvObsidian.SurfaceElevated,
                    border = BorderStroke(1.dp, com.hikari.app.tv.TvObsidian.GlassEdgeStrong),
                    modifier = Modifier
                        .size(34.dp)
                        .focusRequester(backFocus)
                        .tvObsidianFocus(corner = 999.dp, scaleOnFocus = 1.06f)
                        .tvPress(previewPass = true, onClick = onBack),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = tr("Back"),
                            tint = com.hikari.app.tv.TvObsidian.TextPrimary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                Text(
                    repo.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = com.hikari.app.tv.TvObsidian.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 170.dp),
                )
                Text(
                    "${plugins.size} ${unit}${if (plugins.size == 1) "" else "s"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = com.hikari.app.tv.TvObsidian.TextMuted,
                    maxLines = 1,
                )
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (plugins.isNotEmpty()) {
                        RepoKindChip(
                            label = tr("All") + " " + plugins.size,
                            selected = installFilter.isBlank(),
                        ) { installFilter = "" }
                        if (notInstalledTotal > 0) {
                            RepoKindChip(
                                label = tr("Not installed") + " " + notInstalledTotal,
                                selected = installFilter == "not",
                            ) { installFilter = if (installFilter == "not") "" else "not" }
                        }
                        if (installedTotal > 0) {
                            RepoKindChip(
                                label = tr("Installed") + " " + installedTotal,
                                selected = installFilter == "installed",
                            ) { installFilter = if (installFilter == "installed") "" else "installed" }
                        }
                        if (updateTotal > 0) {
                            RepoKindChip(
                                label = tr("Updates") + " " + updateTotal,
                                selected = installFilter == "update",
                            ) { installFilter = if (installFilter == "update") "" else "update" }
                        }
                    }
                    if (mixed) {
                        RepoKindChip(
                            label = I18n.t("Manga (%s)").replace("%s", mangaCount.toString()),
                            selected = kindFilter == "manga",
                        ) { kindFilter = if (kindFilter == "manga") "" else "manga" }
                        RepoKindChip(
                            label = I18n.t("Anime (%s)").replace("%s", animeCount.toString()),
                            selected = kindFilter == "anime",
                        ) { kindFilter = if (kindFilter == "anime") "" else "anime" }
                    }
                }
                GlassSearchField(
                    value = filter,
                    onValueChange = { filter = it },
                    placeholder = tr("Search repo…"),
                    height = 34.dp,
                    modifier = Modifier.width(190.dp),
                )
                if (notInstalledTotal > 0) {
                    Surface(
                        onClick = onInstallAll,
                        shape = RoundedCornerShape(999.dp),
                        color = com.hikari.app.tv.TvObsidian.Accent,
                        border = BorderStroke(1.dp, com.hikari.app.tv.TvObsidian.AccentGlow),
                        modifier = Modifier
                            .height(34.dp)
                            .tvObsidianFocus(corner = 999.dp, scaleOnFocus = 1.05f)
                            .tvPress(onClick = onInstallAll),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                Icons.Filled.Download,
                                contentDescription = tr("Install all"),
                                tint = com.hikari.app.tv.TvObsidian.OnAccent,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                tr("Install all"),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = com.hikari.app.tv.TvObsidian.OnAccent,
                                maxLines = 1,
                            )
                        }
                    }
                }
                Surface(
                    onClick = onRefresh,
                    shape = RoundedCornerShape(999.dp),
                    color = com.hikari.app.tv.TvObsidian.SurfaceElevated,
                    border = BorderStroke(1.dp, com.hikari.app.tv.TvObsidian.GlassEdgeStrong),
                    modifier = Modifier
                        .size(34.dp)
                        .focusRequester(headerRefreshFocus)
                        .tvObsidianFocus(corner = 999.dp, scaleOnFocus = 1.06f)
                        .tvPress(previewPass = true, onClick = onRefresh),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Filled.Refresh,
                            contentDescription = tr("Refresh repo"),
                            tint = com.hikari.app.tv.TvObsidian.TextPrimary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        } else {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 4.dp, end = 16.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.focusRequester(backFocus).tvPress(previewPass = true, onClick = onBack)) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("Back"))
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        repo.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (repo.description.isNotBlank()) {
                        Text(
                            repo.description,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Text(
                    "${plugins.size} ${unit}${if (plugins.size == 1) "" else "s"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier
                        .focusRequester(headerRefreshFocus)
                        .focusProperties { if (state.error != null) down = retryFocus }
                        .tvPress(previewPass = true, onClick = onRefresh)
                ) {
                    Icon(
                        Icons.Filled.Refresh,
                        contentDescription = tr("Refresh repo"),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            HorizontalDivider()
        }
        if (!tvRepoPage) {
            val extStripCfg by com.hikari.app.customization.HikariCustomStore.config.collectAsState()
            ExtSubPageStyleStrip(extStripCfg.extensionsUiTemplate, repo.name, "${plugins.size} ${unit}${if (plugins.size == 1) "" else "s"}")
        }
        if (state.loading || busy) {
            LinearProgressIndicator(Modifier.fillMaxWidth())
            if (busy) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        busyMsg,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    if (installRunning) {
                        Spacer(Modifier.width(12.dp))
                        OutlinedButton(onClick = onStopInstall, enabled = !installStopping) {
                            Text(if (installStopping) tr("Stopping…") else tr("Stop"))
                        }
                    }
                }
            }
        }
        successMsg?.let { msg ->
            Text(
                msg,
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }
        errorMsg?.let { msg ->
            Text(
                msg,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }
        if (!tvRepoPage) {
            GlassSearchField(
                value = filter,
                onValueChange = { filter = it },
                placeholder = tr("Search this repo…"),
                height = 46.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
            )
            if (mixed) {
                if (isPremiumUi() || com.hikari.app.ui.theme.isExpressiveUi()) {
                    val allLbl = I18n.t("All (%s)").replace("%s", plugins.size.toString())
                    val mangaLbl = I18n.t("Manga (%s)").replace("%s", mangaCount.toString())
                    val animeLbl = I18n.t("Anime (%s)").replace("%s", animeCount.toString())
                    PremiumSegmentedBar(
                        labels = listOf(allLbl, mangaLbl, animeLbl),
                        selectedIndex = when (kindFilter) {
                            "manga" -> 1
                            "anime" -> 2
                            else -> 0
                        },
                        onSelect = { idx ->
                            kindFilter = when (idx) {
                                1 -> "manga"
                                2 -> "anime"
                                else -> ""
                            }
                        },
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    )
                } else {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RepoKindChip(
                            label = I18n.t("All (%s)").replace("%s", plugins.size.toString()),
                            selected = kindFilter.isBlank(),
                        ) { kindFilter = "" }
                        RepoKindChip(
                            label = I18n.t("Manga (%s)").replace("%s", mangaCount.toString()),
                            selected = kindFilter == "manga",
                        ) { kindFilter = if (kindFilter == "manga") "" else "manga" }
                        RepoKindChip(
                            label = I18n.t("Anime (%s)").replace("%s", animeCount.toString()),
                            selected = kindFilter == "anime",
                        ) { kindFilter = if (kindFilter == "anime") "" else "anime" }
                    }
                }
            }
            // Install-state pills: the answer to "show me only what is still not
            // installed in this repo". Counts are the repo's own totals, not the
            // current search's, so the numbers stay stable while typing.
            if (plugins.isNotEmpty()) {
                LazyRow(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item("state-all") {
                        RepoKindChip(
                            label = tr("All") + " " + plugins.size,
                            selected = installFilter.isBlank(),
                        ) { installFilter = "" }
                    }
                    if (notInstalledTotal > 0) {
                        item("state-not") {
                            RepoKindChip(
                                label = tr("Not installed") + " " + notInstalledTotal,
                                selected = installFilter == "not",
                            ) { installFilter = if (installFilter == "not") "" else "not" }
                        }
                    }
                    if (installedTotal > 0) {
                        item("state-installed") {
                            RepoKindChip(
                                label = tr("Installed") + " " + installedTotal,
                                selected = installFilter == "installed",
                            ) { installFilter = if (installFilter == "installed") "" else "installed" }
                        }
                    }
                    if (updateTotal > 0) {
                        item("state-update") {
                            RepoKindChip(
                                label = tr("Updates") + " " + updateTotal,
                                selected = installFilter == "update",
                            ) { installFilter = if (installFilter == "update") "" else "update" }
                        }
                    }
                }
            }
        }
        val distinctEntries: List<RepoListEntry> = remember(entries) { entries.distinctBy { it.key } }
        // Counted once per data change, not per recomposition: three full
        // scans with a provider lookup each used to re-run on every frame
        // while scrolling big repos. Hoisted above LazyColumn: LazyListScope
        // is not a @Composable context, so remember {} cannot live inside it.
        val headerCounts = remember(plugins, installedUrls, providerKeys, testStatus) {
            var u = 0
            var i = 0
            var t = 0
            var o = 0
            for (p in plugins) {
                val installed = SourceUrls.anyKeyIn(p.url, installedUrls)
                if (!installed && !isDartOnlyPlugin(p)) u++
                if (installed) i++
                val target = installedProviderFor(p, providers, providerKeys)
                val key = if (target != null) "inst::" + target.config.id else "repo::" + p.url
                val st = testStatus[key]
                if (st?.testing == true) t++
                if (st?.ok == true) o++
            }
            intArrayOf(u, i, t, o)
        }
        val uninstalled = headerCounts[0]
        val installedHere = headerCounts[1]
        val testingHere = headerCounts[2]
        val okHere = headerCounts[3]
        val premRepoCmd = isPremiumUi()
        val isExprRepo = com.hikari.app.ui.theme.isExpressiveUi() && !tvRepoPage
        LazyColumn(
            // Repo browser position held per filter (see ScrollKeeper).
            state = com.hikari.app.ui.components.keptListState("extRepos:$kindFilter"),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                // Clear of the floating taskbar (0 when there is no bar).
                bottom = LocalTaskbarInset.current + 36.dp,
            )
        ) {
            if (isExprRepo && plugins.isNotEmpty() && filter.isBlank() &&
                kindFilter.isBlank() && installFilter.isBlank()
            ) {
                item(key = "expr-repo-cmdbar") {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        val testLbl = when {
                            testingHere > 0 -> tr("Testing…") + " " + testingHere
                            okHere > 0 -> tr("Test all") + " (" + okHere + "/" + installedHere + ")"
                            else -> tr("Test all") + " (" + installedHere + ")"
                        }
                        Box(
                            Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (uninstalled == 0) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceContainerLow
                                )
                                .clickable(enabled = testingHere == 0, onClick = onTestAll)
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                testLbl,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (uninstalled == 0) MaterialTheme.colorScheme.onPrimaryContainer
                                else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                            )
                        }
                        if (uninstalled > 0) {
                            Box(
                                Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(50))
                                    .background(MaterialTheme.colorScheme.primary)
                                    .clickable(enabled = !busy, onClick = onInstallAll)
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    tr("Install all (%s)").replace("%s", uninstalled.toString()),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            } else if (premRepoCmd && !tvRepoPage && plugins.isNotEmpty() && filter.isBlank() &&
                kindFilter.isBlank() && installFilter.isBlank()
            ) {
                item(key = "prem-repo-cmdbar") {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        val testLbl = when {
                            testingHere > 0 -> tr("Testing…") + " " + testingHere
                            okHere > 0 -> tr("Test all") + " (" + okHere + "/" + installedHere + ")"
                            else -> tr("Test all") + " (" + installedHere + ")"
                        }
                        PremiumActionPill(
                            label = testLbl,
                            icon = Icons.Filled.PlayArrow,
                            enabled = testingHere == 0,
                            onClick = onTestAll,
                            primary = uninstalled == 0,
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                        )
                        if (uninstalled > 0) {
                            PremiumActionPill(
                                label = tr("Install all (%s)").replace("%s", uninstalled.toString()),
                                icon = Icons.Filled.Download,
                                enabled = !busy,
                                onClick = onInstallAll,
                                primary = true,
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                            )
                        }
                    }
                }
            } else {
            if (plugins.isNotEmpty() && filter.isBlank() && kindFilter.isBlank() &&
                installFilter.isBlank()
            ) {
                item {
                    OutlinedButton(
                        onClick = onTestAll,
                        enabled = testingHere == 0,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp, bottom = 4.dp)
                            .height(48.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(
                            when {
                                testingHere > 0 -> tr("Testing…") + " " + testingHere
                                okHere > 0 -> tr("Test all") + " (" + okHere + "/" + installedHere + ")"
                                else -> tr("Test all") + " (" + installedHere + ")"
                            }
                        )
                    }
                }
            }
            if (plugins.isNotEmpty() && uninstalled > 0 && filter.isBlank() &&
                kindFilter.isBlank() && installFilter.isBlank()
            ) {
                item {
                    Button(
                        onClick = onInstallAll,
                        enabled = !busy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp, bottom = 4.dp)
                            .height(50.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(
                            Icons.Filled.Download,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            tr("Install all (%s)").replace("%s", uninstalled.toString())
                        )
                    }
                }
            }
            }
            when {
                state.loading && plugins.isEmpty() -> item {
                    Text(
                        "Loading ${unit}s…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 16.dp)
                    )
                }
                state.error != null -> item {
                    Text(
                        state.error,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(vertical = 16.dp)
                    )
                    TextButton(
                        onClick = onRefresh,
                        modifier = Modifier
                            .focusRequester(retryFocus)
                            .focusProperties { up = headerRefreshFocus }
                            .tvPress(previewPass = true, onClick = onRefresh)
                    ) { Text(tr("Retry")) }
                }
                plugins.isEmpty() && isBundle -> item {
                        Text(
                            I18n.t(
                                "This is a bundle repo — it holds no %s of its own. Its repos were " +
                                    "added to your repo list: open Phisher, CNC, CSX… and install %s from there."
                            ).replace("%s", "${unit}s"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 16.dp)
                    )
                }
                plugins.isEmpty() -> item {
                    Text(
                        I18n.t("No %s found in this repo.").replace("%s", "${unit}s"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 16.dp)
                    )
                }
                matched.isEmpty() -> item {
                    Text(
                        I18n.t("Nothing in this repo matches \"%s\".").replace("%s", filter.ifBlank { kindFilter }),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 16.dp)
                    )
                }
                else -> {
                    if (tvRepoPage) {
                        // TV: the reference 2-per-row plugin grid. Group
                        // headers stay full-width; consecutive plugin entries
                        // pair into one grid line (never across a header).
                        val tvEntries = distinctEntries
                        var tvIndex = 0
                        while (tvIndex < tvEntries.size) {
                            val head = tvEntries[tvIndex] as? RepoListEntry.Head
                            if (head != null) {
                                item(key = head.key) { RepoGroupHeader(head.title, head.count) }
                                tvIndex += 1
                                continue
                            }
                            val first = tvEntries[tvIndex] as? RepoListEntry.Row
                            if (first == null) { tvIndex += 1; continue }
                            val second = tvEntries.getOrNull(tvIndex + 1) as? RepoListEntry.Row
                            item(key = "tvplug-" + first.key + "|" + (second?.key ?: "single")) {
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 20.dp, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Box(Modifier.weight(1f)) {
                                        TvPluginCardEntry(
                                            p = first.plugin,
                                            repo = repo,
                                            providers = providers,
                                            installedUrls = installedUrls,
                                            outdatedUrls = outdatedUrls,
                                            onInstall = { onInstall(first.plugin) },
                                            onUninstall = { onUninstall(first.plugin) },
                                            onUpdate = { onUpdate(first.plugin) },
                                            onOpenSettings = onOpenSettings,
                                            cs3SettingsIds = cs3SettingsIds,
                                            providerKeys = providerKeys,
                                        )
                                    }
                                    if (second != null) {
                                        Box(Modifier.weight(1f)) {
                                            TvPluginCardEntry(
                                                p = second.plugin,
                                                repo = repo,
                                                providers = providers,
                                                installedUrls = installedUrls,
                                                outdatedUrls = outdatedUrls,
                                                onInstall = { onInstall(second.plugin) },
                                                onUninstall = { onUninstall(second.plugin) },
                                                onUpdate = { onUpdate(second.plugin) },
                                                onOpenSettings = onOpenSettings,
                                                cs3SettingsIds = cs3SettingsIds,
                                                providerKeys = providerKeys,
                                            )
                                        }
                                    } else {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                            tvIndex += if (second != null) 2 else 1
                        }
                    } else {
                        items(distinctEntries, key = { it.key }, contentType = { if (it is RepoListEntry.Head) "head" else "plug" }) { entry ->
                            com.hikari.app.ui.premium.PremiumItem {
                    when (entry) {
                        is RepoListEntry.Head -> RepoGroupHeader(entry.title, entry.count)
                        is RepoListEntry.Row -> {
                            val p = entry.plugin
                            // One provider lookup per row (was four full scans):
                            // the status, buttons and settings target share it.
                            val target = installedProviderFor(p, providers, providerKeys)
                            val tkey = if (target != null) "inst::" + target.config.id else "repo::" + p.url
                            val tstat = testStatus[tkey]
                            PluginRow(
                                p = p,
                                installed = SourceUrls.anyKeyIn(p.url, installedUrls),
                                onInstall = { onInstall(p) },
                                onUninstall = { onUninstall(p) },
                                testText = tstat?.text,
                                testOk = tstat?.ok == true,
                                testing = tstat?.testing == true,
                                onTest = {
                                    if (target != null) onTestInstalled(target.config.id)
                                    else onTestDownload(p)
                                },
                                onSettings = repoPluginSettingsTarget(p, providers, cs3SettingsIds, providerKeys)
                                    ?.let { t -> { onOpenSettings(t) } },
                                updateAvailable = SourceUrls.anyKeyIn(p.url, outdatedUrls),
                                onUpdate = { onUpdate(p) },
                                kind = repo.kind,
                                repoUrl = repo.url,
                            )
                            }  // PremiumItem
                        }
                    }
                }
                }
            }
            }
        }
    }
}

@Composable
private fun ExtensionIcon(url: String?, modifier: Modifier = Modifier) {
    val safe = url
        ?.replace("%exact_size%", "48")
        ?.replace("%size%", "48")
        ?.let { com.hikari.app.ui.ExtensionIcons.absolute(it, null) }
    if (safe == null) {
        Icon(
            Icons.Filled.Extension,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = modifier
        )
        return
    }
    SubcomposeAsyncImage(
        model = safe,
        contentDescription = null,
        modifier = modifier,
        contentScale = ContentScale.Crop
    ) {
        when (painter.state) {
            is AsyncImagePainter.State.Error, is AsyncImagePainter.State.Loading ->
                Icon(
                    Icons.Filled.Extension,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = modifier
                )
            else -> SubcomposeAsyncImageContent()
        }
    }
}

private const val ICON_SETTLE_MS = 320L

@Composable
private fun RepoPluginIcon(
    p: Cs3RepoPlugin,
    kind: RepoKind,
    repoUrl: String,
    modifier: Modifier = Modifier,
) {
    var icon by remember(p.url, kind) { mutableStateOf(p.iconUrl) }
    LaunchedEffect(p.url, kind) {
        if (icon.isNullOrBlank()) {
            delay(ICON_SETTLE_MS)
            icon = withContext(Dispatchers.IO) {
                com.hikari.app.ui.ExtensionIcons.forRepoPlugin(p, kind, repoUrl)
            }
        }
    }
    ExtensionIcon(url = icon, modifier = modifier)
}

@Composable
private fun ProviderIcon(p: ContentProvider, modifier: Modifier = Modifier) {
    // Lazily resolve icons for providers that shipped without one (Stremio
    // addons installed before the manifest icon was saved, CS3 plugins whose
    // repo lists no icon). CS3 falls back to the site's favicon synchronously;
    // Stremio needs one manifest fetch, so resolve it off the main thread.
    var icon by remember(p.config.id) { mutableStateOf(p.config.iconUrl) }
    LaunchedEffect(p.config.id) {
        if (icon == null) {
            // A row that is FLUNG past is composed for a few frames and then
            // dropped, and resolving an icon is the one thing here that can
            // cost real time — a CS3 plugin load, an Aniyomi extension load, a
            // manga extension load (to read its site) or a Stremio manifest
            // fetch, all of it off the draw path but all of it contending for
            // the same plugin loader the catalogue calls use. Waiting out a
            // short settle means only the rows that STOP on screen probe;
            // anything already answered is cached, so the rows scrolled past
            // fill in the moment they come back.
            delay(ICON_SETTLE_MS)
            icon = withContext(Dispatchers.IO) {
                com.hikari.app.ui.ExtensionIcons.forConfig(p.config)
            }
        }
    }
    ExtensionIcon(url = icon, modifier = modifier)
}

@Composable
private fun rememberCs3SettingsIds(providers: List<ContentProvider>): Set<String> {
    // The reference app's gear rule, adapted: a CloudStream plugin is
    // "configurable" only when its loaded instance exposes openSettings, and
    // that set is populated at plugin-load time (incrementally, as each
    // plugin finishes loading). The old cache-only check here consulted only
    // plugins already loaded this session, so the gear appeared on some
    // installed rows and not others depending on which providers happened
    // to be warm. Now: fast path for already-loaded instances, then load
    // each remaining enabled plugin file on IO (grouped by file — one .cs3
    // registers several provider rows) and publish its ids the moment its
    // load finishes. Loading goes through the existing timeout-guarded,
    // failure-throttled apisFor path, and every failure simply leaves the
    // gear hidden for that plugin — it can never crash or block the list.
    var answer by remember { mutableStateOf<Set<String>>(emptySet()) }
    val cs3Providers = remember(providers) {
        providers.filter { it.config.type == ProviderType.CS3 }
    }
    LaunchedEffect(cs3Providers) {
        val readyNow = cs3Providers
            .filter { runCatching { it.settingsReady }.getOrDefault(false) }
            .map { it.config.id }
            .toSet()
        if (readyNow.isNotEmpty()) answer = readyNow
        for ((_, members) in cs3Providers.groupBy { it.config.url }) {
            if (members.all { it.config.id in answer }) continue
            // Disabled plugins are not loaded by the reference app either, so
            // they never enter its configurable set; skip the dex load here
            // too (an already-loaded disabled plugin keeps its gear above).
            if (members.none { it.config.enabled }) continue
            val ready = withContext(Dispatchers.IO) {
                runCatching { members.first().settingsAvailable }.getOrDefault(false)
            }
            if (ready) {
                answer = answer + members.map { it.config.id }
            }
        }
    }
    return answer
}

private fun openProviderSettingsSafely(
    p: ContentProvider,
    context: Context,
    scope: CoroutineScope,
    nonCs3: () -> Unit,
) {
    if (p !is Cs3MainApiProvider) {
        nonCs3()
        return
    }
    Logs.log("Cs3Settings", "gear tap: ${p.config.name} ready=${runCatching { p.settingsReady }.getOrDefault(false)}")
    if (!p.settingsReady) {
        Toast.makeText(context, I18n.t("Loading %s…").replace("%s", p.config.name), Toast.LENGTH_SHORT).show()
    }
    scope.launch {
        var ready = withContext(Dispatchers.IO) {
            runCatching { p.prepareSettings() }.getOrDefault(false)
        }
        var opened = ready && withContext(Dispatchers.Main) {
            runCatching { p.openSettingsAsync(HikariApp.mainActivity) }.getOrDefault(false)
        }
        if (!opened) {
            kotlinx.coroutines.delay(250)
            withContext(Dispatchers.IO) {
                runCatching { p.rebuildSettings(context) }
            }
            kotlinx.coroutines.delay(250)
            ready = withContext(Dispatchers.IO) {
                runCatching { p.prepareSettings() }.getOrDefault(false)
            }
            opened = ready && withContext(Dispatchers.Main) {
                runCatching {
                    val live = HikariApp.mainActivity
                        ?.takeIf { !it.isFinishing && !it.isDestroyed }
                    p.openSettingsAsync(live)
                }.getOrDefault(false)
            }
        }
        if (opened) {
            Logs.log("Cs3Settings", "gear tap: ${p.config.name} callback invoked")
            return@launch
        }
        Logs.log("Cs3Settings", "gear tap: ${p.config.name} did not open, lastError=${Cs3PluginManager.lastError}")
        val detail = Cs3PluginManager.lastError.orEmpty()
        if (detail.isBlank()) {
            Toast.makeText(
                context,
                I18n.t("%s has no settings screen").replace("%s", p.config.name),
                Toast.LENGTH_LONG,
            ).show()
            return@launch
        }
        showSettingsFailureDialog(context, p.config.name, detail)
    }
}

/** Full, copyable report of why an extension's own settings screen didn't
 *  open. The text is whatever [Cs3PluginManager.lastError] recorded — the
 *  plugin's exception class, message and first stack frames — plus a line
 *  telling the user what to do with it. */
private fun showSettingsFailureDialog(context: Context, name: String, detail: String) {
    val activity = context as? android.app.Activity
        ?: HikariApp.mainActivity
        ?: return
    runCatching {
        val report = "${name}: $detail"
        val d = android.app.AlertDialog.Builder(activity, android.R.style.Theme_DeviceDefault_Dialog_Alert)
            .setTitle(I18n.t("Couldn't open %s settings").replace("%s", name))
            .setMessage(report)
            .setPositiveButton(I18n.t("Copy report")) { _, _ ->
                runCatching {
                    val cm = activity.getSystemService(Context.CLIPBOARD_SERVICE)
                        as android.content.ClipboardManager
                    cm.setPrimaryClip(
                        android.content.ClipData.newPlainText("Hikari settings error", report)
                    )
                    Toast.makeText(activity, I18n.t("Report copied"), Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton(I18n.t("Close"), null)
            .create()
        d.window?.setBackgroundDrawable(android.graphics.drawable.GradientDrawable().apply {
            shape = android.graphics.drawable.GradientDrawable.RECTANGLE
            cornerRadius = 26f * activity.resources.displayMetrics.density
            setColor(0xFF14161E.toInt())
            setStroke((1f * activity.resources.displayMetrics.density).toInt().coerceAtLeast(1), 0x1FFFFFFF)
        })
        d.show()
        d.findViewById<android.widget.TextView>(android.R.id.title)?.setTextColor(0xFFFFFFFF.toInt())
        d.findViewById<android.widget.TextView>(android.R.id.message)?.setTextColor(0xFFD0D5E2.toInt())
        d.getButton(android.app.AlertDialog.BUTTON_POSITIVE)?.setTextColor(0xFFEAEFF8.toInt())
        d.getButton(android.app.AlertDialog.BUTTON_NEGATIVE)?.setTextColor(0xFF9EA5B8.toInt())
    }
}

@Composable
private fun rememberVerifyAction(p: ContentProvider): (() -> Unit)? {
    val type = p.config.type
    if (type != ProviderType.MANGA && type != ProviderType.ANIYOMI) return null
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    return remember(p.config.id) {
        {
            scope.launch {
                val site = withContext(Dispatchers.IO) {
                    runCatching { webUrlChainAsync(p) }.getOrNull()
                }
                if (site.isNullOrBlank()) {
                    Toast.makeText(
                        context,
                        I18n.t("Couldn't determine this extension's site"),
                        Toast.LENGTH_SHORT,
                    ).show()
                } else {
                    val host = runCatching { java.net.URI(site).host?.lowercase() }.getOrNull()
                    context.startActivity(
                        Intent(context, WebViewActivity::class.java).apply {
                            putExtra("url", site)
                            putExtra("title", host ?: p.config.name)
                            putExtra("providerId", p.config.id)
                            // The globe is a BROWSER, not a verification popup:
                            // full chrome, progress bar and ad blocking. The
                            // host is still passed so the cookies earned here
                            // clear the challenge on close (onDestroy).
                            putExtra("autoCloseWhenCloudflarePassed", false)
                            if (host != null) putExtra("verifyHost", host)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ProviderCard(
    p: ContentProvider,
    status: String?,
    onToggle: (Boolean) -> Unit,
    onDelete: () -> Unit,
    onSettings: (() -> Unit)? = null,
    onVerify: (() -> Unit)? = null,
    updateAvailable: Boolean = false,
    onUpdate: (() -> Unit)? = null,
    /** Re-installs a missing-file extension (see repairMissingExtensions). Null hides it. */
    onReinstall: (() -> Unit)? = null,
    /** The name to draw instead of the provider's own — used by the extension
     *  row a [com.hikari.app.ui.ProviderPack] draws (its sources all share one
     *  name, and repeating it nine times is the bug being fixed). */
    labelOverride: String? = null,
    /** One extra line under the engine name ("9 sources · Bengali · English"). */
    supportingLine: String? = null,
    /** Draw this card as a member of a pack: inset, and smaller. */
    indent: Boolean = false,
    /** Draw the caret that opens the pack's sources. */
    expandable: Boolean = false,
    expanded: Boolean = false,
    onToggleExpand: (() -> Unit)? = null,
    /** Probe this provider end-to-end (catalogues + first page). Null hides it. */
    onTest: (() -> Unit)? = null,
    testing: Boolean = false,
    testText: String? = null,
    testOk: Boolean = false,
) {
    val glass = rememberGlassTokens()
    val tileShape = RoundedCornerShape(12.dp)
    ExtThemedCard(Modifier
        .fillMaxWidth()
        .padding(
            start = if (indent) 34.dp else 16.dp,
            end = 16.dp,
            top = if (indent) 2.dp else 6.dp,
            bottom = 6.dp,
        )) {
        Column(
            Modifier
                .padding(10.dp)
                .tvPress(previewPass = false, onClick = { onToggle(!p.config.enabled) }),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(40.dp)
                    .clip(tileShape)
                    .background(Brush.verticalGradient(listOf(glass.fillTop, glass.fillBottom)))
                    .border(1.dp, glass.border, tileShape),
                contentAlignment = Alignment.Center
            ) {
                ProviderIcon(
                    p = p,
                    modifier = Modifier.size(32.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                androidx.compose.foundation.layout.Row(
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                ) {
                    Text(
                        labelOverride ?: p.config.name,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    com.hikari.app.ui.components.LangTag(
                        com.hikari.app.ui.SourceLangs.codeOf(p),
                        modifier = Modifier.padding(start = 6.dp)
                    )
                }
                // Engine, plus the repository it was installed from when that is
                // known ("Cs3 · CNC Verse"). Four "AniKoto" entries from four
                // different repos used to read as four identical "AniKoto / Cs3"
                // rows; the repo is the only thing that tells them apart.
                val engineLabel = p.config.type.name.lowercase().replaceFirstChar { it.uppercase() }
                val repoLabel = LocalRepoNameByProvider.current[p.config.id]
                Text(
                    if (repoLabel.isNullOrBlank()) engineLabel else "$engineLabel · $repoLabel",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!supportingLine.isNullOrBlank()) {
                    Text(
                        supportingLine,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
                if (status != null) {
                    Text(
                        status,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
                if (updateAvailable) {
                    Text(
                        tr("Update available"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
                if (testText != null) {
                    Text(
                        testText,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (testOk) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
            Switch(
                checked = p.config.enabled,
                onCheckedChange = onToggle,
                // A remote cannot land on a bare Switch at the end of a row — see
                // [Modifier.tvToggle].
                modifier = Modifier.tvToggle(p.config.enabled, onValueChange = onToggle),
            )
            if (expandable && onToggleExpand != null) {
                IconButton(onClick = onToggleExpand) {
                    Icon(
                        if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = tr(
                            if (expanded) "Hide this extension's sources"
                            else "Show this extension's sources"
                        ),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            }
            // Actions on their own line — update, probe, verify, settings,
            // remove — so they can never steal the names' width again.
            if ((isPremiumUi() || com.hikari.app.ui.theme.isExpressiveUi()) && !com.hikari.app.tv.TvMode.current()) {
                Spacer(Modifier.height(8.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (updateAvailable && onUpdate != null) {
                        PremiumActionPill(
                            label = tr("Update"),
                            icon = Icons.Filled.Refresh,
                            onClick = onUpdate,
                            primary = true,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                    if (onReinstall != null) {
                        PremiumActionPill(
                            label = tr("Repair"),
                            icon = Icons.Filled.Download,
                            onClick = onReinstall,
                            primary = true,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                    if (onTest != null) {
                        PremiumActionPill(
                            label = if (testing) tr("Testing…") else tr("Test"),
                            icon = Icons.Filled.PlayArrow,
                            enabled = !testing,
                            onClick = onTest,
                            primary = false,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    if (onVerify != null) {
                        PremiumIconPill(
                            icon = Icons.Filled.Public,
                            contentDescription = tr("Open the site to pass its Cloudflare check"),
                            onClick = onVerify,
                            highlighted = true,
                            size = 36.dp,
                        )
                    }
                    if (onSettings != null) {
                        PremiumIconPill(
                            icon = Icons.Filled.Settings,
                            contentDescription = tr("Provider settings"),
                            onClick = onSettings,
                            size = 36.dp,
                        )
                    }
                    PremiumIconPill(
                        icon = Icons.Filled.Delete,
                        contentDescription = tr("Remove"),
                        onClick = onDelete,
                        tint = MaterialTheme.colorScheme.error,
                        size = 36.dp,
                    )
                }
            } else if (com.hikari.app.tv.TvMode.current()) {
                Spacer(Modifier.height(10.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (updateAvailable && onUpdate != null) {
                        com.hikari.app.tv.TvObsidianActionButton(
                            text = tr("Update"),
                            icon = Icons.Filled.Refresh,
                            primary = true,
                            onClick = onUpdate,
                        )
                    }
                    if (onReinstall != null) {
                        com.hikari.app.tv.TvObsidianActionButton(
                            text = tr("Repair"),
                            icon = Icons.Filled.Download,
                            primary = true,
                            onClick = onReinstall,
                        )
                    }
                    if (onTest != null) {
                        com.hikari.app.tv.TvObsidianActionButton(
                            text = if (testing) tr("Testing…") else tr("Test"),
                            icon = Icons.Filled.PlayArrow,
                            onClick = { if (!testing) onTest() },
                        )
                    }
                    if (onVerify != null) {
                        com.hikari.app.tv.TvObsidianActionButton(
                            text = tr("Verify"),
                            icon = Icons.Filled.Public,
                            onClick = onVerify,
                        )
                    }
                    if (onSettings != null) {
                        com.hikari.app.tv.TvObsidianActionButton(
                            text = tr("Settings"),
                            icon = Icons.Filled.Settings,
                            onClick = onSettings,
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    com.hikari.app.tv.TvObsidianActionButton(
                        text = tr("Delete"),
                        icon = Icons.Filled.Delete,
                        destructive = true,
                        onClick = onDelete,
                    )
                }
            } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
            if (updateAvailable && onUpdate != null) {
                IconButton(onClick = onUpdate, modifier = Modifier.tvPress(previewPass = true, onClick = onUpdate)) {
                    Icon(
                        Icons.Filled.Refresh,
                        contentDescription = tr("Update"),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
            if (onReinstall != null) {
                IconButton(onClick = onReinstall, modifier = Modifier.tvPress(previewPass = true, onClick = onReinstall)) {
                    Icon(
                        Icons.Filled.Download,
                        contentDescription = tr("Reinstall extension"),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
            if (onTest != null) {
                IconButton(onClick = onTest, enabled = !testing, modifier = Modifier.tvPress(previewPass = true, enabled = !testing, onClick = onTest)) {
                    Icon(
                        Icons.Filled.PlayArrow,
                        contentDescription = tr("Test provider"),
                        tint = if (testing) MaterialTheme.colorScheme.onSurfaceVariant
                        else MaterialTheme.colorScheme.primary
                    )
                }
            }
            if (onVerify != null) {
                IconButton(onClick = onVerify, modifier = Modifier.tvPress(previewPass = true, onClick = onVerify)) {
                    Icon(
                        Icons.Filled.Public,
                        contentDescription = tr("Open the site to pass its Cloudflare check"),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
            if (onSettings != null) {
                IconButton(onClick = onSettings, modifier = Modifier.tvPress(previewPass = true, onClick = onSettings)) {
                    Icon(
                        Icons.Filled.Settings,
                        contentDescription = tr("Provider settings"),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            IconButton(onClick = onDelete, modifier = Modifier.tvPress(previewPass = true, onClick = onDelete)) {
                Icon(
                    Icons.Filled.Delete,
                    contentDescription = tr("Remove"),
                    tint = MaterialTheme.colorScheme.error
                )
            }
            }
            }
        }
    }
}

@Composable
private fun ProviderRecordRow(
    pack: ProviderPack,
    statusFor: (ContentProvider) -> String?,
    onToggleProvider: (String, Boolean) -> Unit,
    onDeleteProvider: (String) -> Unit,
    settingsFor: ((ContentProvider) -> (() -> Unit)?)? = null,
    /** Non-null on the lists that offer "Update available". */
    updateFlag: ((ContentProvider) -> Boolean)? = null,
    onUpdateProvider: ((ContentProvider) -> Unit)? = null,
    testFor: ((ContentProvider) -> ProviderTest?)? = null,
    onTest: ((ContentProvider) -> Unit)? = null,
    /** Re-installs one missing-file extension (repair). Null hides the button. */
    reinstallFor: ((ContentProvider) -> Unit)? = null,
) {
    var open by remember(pack.key) { mutableStateOf(false) }
    val ids = pack.members.map { it.config.id }
    // Non-null call even when the list offers no updates, so nothing here
    // depends on a smart cast inside a lambda.
    val offersUpdate = updateFlag != null
    val updateFlagOf: (ContentProvider) -> Boolean = updateFlag ?: { false }
    val updateOf: (ContentProvider) -> Unit = onUpdateProvider ?: {}
    val sourcesLine = if (!pack.isPack) null else {
        pack.countLabel + if (pack.detailLabel.isBlank()) "" else " · " + pack.detailLabel
    }
    val updateAll: (() -> Unit)? = if (onUpdateProvider == null) null else {
        { pack.members.forEach { m -> updateOf(m) } }
    }
    ProviderCard(
        p = pack.primary,
        status = pack.members.firstNotNullOfOrNull { statusFor(it) },
        onTest = if (onTest == null) null else ({ onTest(pack.primary) }),
        testing = testFor?.invoke(pack.primary)?.testing == true,
        testText = testFor?.invoke(pack.primary)?.text,
        testOk = testFor?.invoke(pack.primary)?.ok == true,
        onToggle = { on -> ids.forEach { id -> onToggleProvider(id, on) } },
        onDelete = { ids.forEach { id -> onDeleteProvider(id) } },
        onSettings = settingsFor?.invoke(pack.primary),
        onVerify = rememberVerifyAction(pack.primary),
        labelOverride = pack.label.takeIf { pack.isPack },
        supportingLine = sourcesLine,
        expandable = pack.isPack,
        expanded = open,
        onToggleExpand = { open = !open },
        updateAvailable = offersUpdate && pack.members.any { m -> updateFlagOf(m) },
        onUpdate = updateAll,
        // A pack row repairs its missing members; a single row repairs itself.
        onReinstall = reinstallFor?.let { reinstall ->
            val missing = pack.members.filter { isMissingFile(it) }
            if (missing.isEmpty()) null else ({ missing.forEach { m -> reinstall(m) } })
        },
    )
    if (pack.isPack && open) {
        if (isPremiumUi() && !com.hikari.app.tv.TvMode.current()) {
            PremiumReveal(visible = true) {
                Column {
                    pack.members.forEachIndexed { i, member ->
                        ProviderCard(
                            p = member,
                            status = statusFor(member),
                            onTest = if (onTest == null) null else ({ onTest(member) }),
                            testing = testFor?.invoke(member)?.testing == true,
                            testText = testFor?.invoke(member)?.text,
                            testOk = testFor?.invoke(member)?.ok == true,
                            onToggle = { on -> onToggleProvider(member.config.id, on) },
                            onDelete = { onDeleteProvider(member.config.id) },
                            onSettings = settingsFor?.invoke(member),
                            onVerify = rememberVerifyAction(member),
                            labelOverride = pack.memberLabel(i),
                            indent = true,
                            updateAvailable = offersUpdate && updateFlagOf(member),
                            onUpdate = if (onUpdateProvider == null) null else ({ updateOf(member) }),
                            onReinstall = if (reinstallFor != null && isMissingFile(member)) ({ reinstallFor(member) }) else null,
                        )
                    }
                }
            }
        } else {
            pack.members.forEachIndexed { i, member ->
                ProviderCard(
                    p = member,
                    status = statusFor(member),
                    onTest = if (onTest == null) null else ({ onTest(member) }),
                    testing = testFor?.invoke(member)?.testing == true,
                    testText = testFor?.invoke(member)?.text,
                    testOk = testFor?.invoke(member)?.ok == true,
                    onToggle = { on -> onToggleProvider(member.config.id, on) },
                    onDelete = { onDeleteProvider(member.config.id) },
                    onSettings = settingsFor?.invoke(member),
                    onVerify = rememberVerifyAction(member),
                    labelOverride = pack.memberLabel(i),
                    indent = true,
                    updateAvailable = offersUpdate && updateFlagOf(member),
                    onUpdate = if (onUpdateProvider == null) null else ({ updateOf(member) }),
                    onReinstall = if (reinstallFor != null && isMissingFile(member)) ({ reinstallFor(member) }) else null,
                )
            }
        }
    }
}


@Composable
private fun RepoCard(
    repo: Cs3Repo,
    pluginCount: Int,
    state: RepoLoadState?,
    onClick: () -> Unit,
    onRefresh: () -> Unit,
    onRemoveRepo: () -> Unit,
) {
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val isExprRepoRow = com.hikari.app.ui.theme.isExpressiveUi() && !com.hikari.app.tv.TvMode.current()
    val premRepo = (isPremiumUi() || isExprRepoRow) && !com.hikari.app.tv.TvMode.current()
    // Keep the row and its three trailing actions as one explicit TV focus
    // chain. The row remains the "open repo" target; Right then walks Copy →
    // Refresh → Remove instead of the spatial focus algorithm choosing another
    // row and making the actions effectively unreachable.
    val rowFocus = remember { FocusRequester() }
    val copyFocus = remember { FocusRequester() }
    val refreshFocus = remember { FocusRequester() }
    val removeFocus = remember { FocusRequester() }
    ExtThemedCard(
        onClick = if (com.hikari.app.tv.TvMode.current()) null else onClick,
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (com.hikari.app.tv.TvMode.current()) Modifier
                else Modifier.scrollReveal(RevealAxis.Vertical)
            )
            .padding(
                horizontal = if (com.hikari.app.tv.TvMode.current()) 20.dp else 16.dp,
                vertical = if (com.hikari.app.tv.TvMode.current()) 8.dp else if (premRepo) 3.dp else 6.dp
            )
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .focusGroup()
                .focusRequester(rowFocus)
                .focusProperties {
                    right = copyFocus
                    down = copyFocus
                }
                .padding(
                    horizontal = if (com.hikari.app.tv.TvMode.current()) 16.dp else 12.dp,
                    vertical = if (com.hikari.app.tv.TvMode.current()) 14.dp else if (premRepo) 6.dp else 8.dp
                )
                .tvPress(previewPass = false, onClick = onClick),
        ) {
            // Name row on top: icon + name + count get the full width, like the
            // extension rows below them. Actions live in their own row beneath.
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
            // Glass tile in the provider-card language (gradient + hairline); the
            // repo's real icon fills it, the letter fallback wears white.
            val repoGlass = rememberGlassTokens()
            val repoTile = if (isExprRepoRow) {
                com.hikari.app.ui.theme.ExpressiveScallopShape
            } else {
                RoundedCornerShape(if (com.hikari.app.tv.TvMode.current()) 8.dp else 10.dp)
            }
            Box(
                Modifier
                    .size(if (com.hikari.app.tv.TvMode.current()) 52.dp else if (isExprRepoRow) 42.dp else if (premRepo) 34.dp else 40.dp)
                    .clip(repoTile)
                    .then(
                        when {
                            com.hikari.app.tv.TvMode.current() -> Modifier
                                .background(com.hikari.app.tv.TvDesktop.SurfaceElevated)
                                .border(1.dp, com.hikari.app.tv.TvDesktop.GlassEdge, repoTile)
                            isExprRepoRow -> Modifier.background(MaterialTheme.colorScheme.primaryContainer)
                            else -> Modifier
                                .background(Brush.verticalGradient(listOf(repoGlass.fillTop, repoGlass.fillBottom)))
                                .border(1.dp, repoGlass.border, repoTile)
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                val avatar = remember(repo.url, repo.iconUrl) { repoAvatarUrl(repo) }
                if (avatar != null) {
                    ExtensionIcon(
                        url = avatar,
                        modifier = Modifier.fillMaxSize().clip(repoTile),
                    )
                } else {
                    Text(
                        repo.name.trim().firstOrNull { it.isLetterOrDigit() }?.uppercase() ?: "•",
                        style = if (com.hikari.app.tv.TvMode.current()) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    repo.name,
                    style = if (com.hikari.app.tv.TvMode.current()) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleSmall,
                    fontWeight = if (com.hikari.app.tv.TvMode.current()) FontWeight.Bold else FontWeight.Medium,
                    color = if (com.hikari.app.tv.TvMode.current()) com.hikari.app.tv.TvDesktop.TextPrimary
                    else Color.Unspecified,
                    maxLines = if (premRepo) 1 else 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 2.dp)
                ) {
                    Text(
                        when (repo.kind) {
                            RepoKind.CS3 -> "CloudStream"
                            RepoKind.HIKARI -> "Hikari"
                            RepoKind.NUVIO -> "Nuvio"
                            RepoKind.SKYSTREAM -> "SkyStream"
                            RepoKind.ANIYOMI -> "Aniyomi"
                            RepoKind.VEGA -> "Vega"
                            RepoKind.ZANGETSU -> "Zangetsu"
                            RepoKind.LNREADER -> "LNReader"
                            RepoKind.SORA -> "Sora"
                            RepoKind.ANYMEX -> "Anymex"
                            RepoKind.KOTATSU -> "Kotatsu"
                            RepoKind.SEANIME -> "Seanime"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        when {
                            state == null -> repo.description.ifBlank { "Not loaded yet — tap to open" }
                            state?.loading == true -> "Loading plugins…"
                            state?.error != null -> "Load failed — tap refresh to retry"
                            pluginCount > 0 -> {
                                val unit = when (repo.kind) {
                                    RepoKind.NUVIO -> "provider"
                                    RepoKind.SKYSTREAM -> "extension"
                                    RepoKind.ANIYOMI -> "extension"
                                    RepoKind.VEGA -> "provider"
                                    RepoKind.ZANGETSU -> "source"
                                    RepoKind.LNREADER -> "source"
                                    RepoKind.SORA -> "source"
                                    RepoKind.KOTATSU -> "source"
                                    RepoKind.SEANIME -> "extension"
                                    RepoKind.ANYMEX -> "extension"
                                    else -> "plugin"
                                }
                                "$pluginCount $unit${if (pluginCount == 1) "" else "s"}"
                            }
                            else -> repo.description.ifBlank { "No plugins found" }
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (state?.error != null)
                            MaterialTheme.colorScheme.error
                        else
                            MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
            }
            }
            Spacer(Modifier.height(4.dp))
            // Copy / Refresh / Remove below the name, like the extension rows.
            if ((isPremiumUi() || com.hikari.app.ui.theme.isExpressiveUi()) && !com.hikari.app.tv.TvMode.current()) {
                Spacer(Modifier.height(8.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PremiumActionPill(
                        label = tr("Open"),
                        onClick = onClick,
                        primary = true,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 7.dp),
                    )
                    Spacer(Modifier.weight(1f))
                    PremiumIconPill(
                        icon = Icons.Filled.ContentCopy,
                        contentDescription = tr("Copy repo link"),
                        onClick = {
                            clipboard.setText(AnnotatedString(repo.url))
                            Toast.makeText(context, I18n.t("Repo link copied"), Toast.LENGTH_SHORT).show()
                        },
                        size = 36.dp,
                    )
                    PremiumIconPill(
                        icon = Icons.Filled.Refresh,
                        contentDescription = tr("Refresh repo"),
                        onClick = onRefresh,
                        size = 36.dp,
                    )
                    PremiumIconPill(
                        icon = Icons.Filled.Delete,
                        contentDescription = tr("Remove repo"),
                        onClick = onRemoveRepo,
                        tint = MaterialTheme.colorScheme.error,
                        size = 36.dp,
                    )
                }
            } else if (com.hikari.app.tv.TvMode.current()) {
                Spacer(Modifier.height(6.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        onClick = onClick,
                        shape = RoundedCornerShape(999.dp),
                        color = com.hikari.app.tv.TvObsidian.Accent,
                        modifier = Modifier
                            .height(34.dp)
                            .tvObsidianFocus(corner = 999.dp, scaleOnFocus = 1.05f),
                    ) {
                        Row(
                            Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                Icons.Filled.FolderOpen,
                                contentDescription = tr("Open"),
                                tint = com.hikari.app.tv.TvObsidian.OnAccent,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                tr("Open"),
                                color = com.hikari.app.tv.TvObsidian.OnAccent,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                            )
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    // Fixed 34dp circles so Copy / Refresh / Delete NEVER squish or clip in 3-col TV cards.
                    Surface(
                        onClick = {
                            clipboard.setText(AnnotatedString(repo.url))
                            Toast.makeText(context, I18n.t("Repo link copied"), Toast.LENGTH_SHORT).show()
                        },
                        shape = CircleShape,
                        color = com.hikari.app.tv.TvObsidian.SurfaceHigh,
                        border = BorderStroke(1.dp, com.hikari.app.tv.TvObsidian.GlassEdgeStrong),
                        modifier = Modifier
                            .size(34.dp)
                            .focusRequester(copyFocus)
                            .focusProperties {
                                left = rowFocus
                                right = refreshFocus
                            }
                            .tvObsidianFocus(corner = 999.dp, scaleOnFocus = 1.08f),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            Icon(
                                Icons.Filled.ContentCopy,
                                contentDescription = tr("Copy"),
                                tint = com.hikari.app.tv.TvObsidian.TextPrimary,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                    Surface(
                        onClick = onRefresh,
                        shape = CircleShape,
                        color = com.hikari.app.tv.TvObsidian.SurfaceHigh,
                        border = BorderStroke(1.dp, com.hikari.app.tv.TvObsidian.GlassEdgeStrong),
                        modifier = Modifier
                            .size(34.dp)
                            .focusRequester(refreshFocus)
                            .focusProperties {
                                left = copyFocus
                                right = removeFocus
                            }
                            .tvObsidianFocus(corner = 999.dp, scaleOnFocus = 1.08f),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            Icon(
                                Icons.Filled.Refresh,
                                contentDescription = tr("Refresh"),
                                tint = com.hikari.app.tv.TvObsidian.TextPrimary,
                                modifier = Modifier.size(17.dp),
                            )
                        }
                    }
                    Surface(
                        onClick = onRemoveRepo,
                        shape = CircleShape,
                        color = com.hikari.app.tv.TvObsidian.Error.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, com.hikari.app.tv.TvObsidian.Error.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .size(34.dp)
                            .focusRequester(removeFocus)
                            .focusProperties {
                                left = refreshFocus
                            }
                            .tvObsidianFocus(corner = 999.dp, scaleOnFocus = 1.08f),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            Icon(
                                Icons.Filled.Delete,
                                contentDescription = tr("Remove"),
                                tint = com.hikari.app.tv.TvObsidian.Error,
                                modifier = Modifier.size(17.dp),
                            )
                        }
                    }
                }
            } else {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
            val actionSize = if (com.hikari.app.tv.TvMode.current()) 56.dp else 44.dp
            IconButton(
                onClick = {
                    clipboard.setText(AnnotatedString(repo.url))
                    Toast.makeText(context, I18n.t("Repo link copied"), Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier
                    .size(actionSize)
                    .focusRequester(copyFocus)
                    .focusProperties {
                        left = rowFocus
                        right = refreshFocus
                    }
                    .tvPress(previewPass = true, onClick = {
                        clipboard.setText(AnnotatedString(repo.url))
                        Toast.makeText(context, I18n.t("Repo link copied"), Toast.LENGTH_SHORT).show()
                    }),
            ) {
                Icon(
                    Icons.Filled.ContentCopy,
                    contentDescription = tr("Copy repo link"),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(if (com.hikari.app.tv.TvMode.current()) 28.dp else 22.dp),
                )
            }
            IconButton(
                onClick = onRefresh,
                modifier = Modifier
                    .size(actionSize)
                    .focusRequester(refreshFocus)
                    .focusProperties {
                        left = copyFocus
                        right = removeFocus
                    }
                    .tvPress(previewPass = true, onClick = onRefresh),
            ) {
                Icon(
                    Icons.Filled.Refresh,
                    contentDescription = tr("Refresh repo"),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(if (com.hikari.app.tv.TvMode.current()) 28.dp else 22.dp),
                )
            }
            IconButton(
                onClick = onRemoveRepo,
                modifier = Modifier
                    .size(actionSize)
                    .focusRequester(removeFocus)
                    .focusProperties {
                        left = refreshFocus
                    }
                    .tvPress(previewPass = true, onClick = onRemoveRepo),
            ) {
                Icon(
                    Icons.Filled.Delete,
                    contentDescription = tr("Remove repo"),
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(if (com.hikari.app.tv.TvMode.current()) 28.dp else 22.dp),
                )
            }
            }
            }
        }
    }
}

private fun repoAvatarUrl(repo: Cs3Repo): String? {
    repo.iconUrl.trim().takeIf { it.isNotBlank() }?.let { return it }
    val u = repo.url.trim()
    val owner = Regex("""github\.com/([^/]+)/""").find(u)?.groupValues?.get(1)
        ?: Regex("""raw\.githubusercontent\.com/([^/]+)/""").find(u)?.groupValues?.get(1)
        ?: Regex("""cdn\.jsdelivr\.net/gh/([^/]+)/""").find(u)?.groupValues?.get(1)
        ?: Regex("""gitlab\.com/([^/]+)/""").find(u)?.groupValues?.get(1)
        ?: return null
    if (owner.isBlank() || owner.equals("raw", ignoreCase = true)) return null
    return if ("gitlab" in u) "https://gitlab.com/$owner.png" else "https://github.com/$owner.png"
}

private fun langFlagOf(p: Cs3RepoPlugin): String? =
    ProviderFlags.flagOf(p.name, p.description)

/** ISO country code for an extension row's real flag image — null draws none. */
private fun langCodeOf(p: Cs3RepoPlugin): String? =
    ProviderFlags.codeOf(p.name, p.description)

private fun isDartOnlyPlugin(p: Cs3RepoPlugin): Boolean {    val u = p.url
    // A runnable JS URL always wins — index metadata is often wrong.
    if (u.endsWith(".js", true) || u.contains("/javascript/", true)) return false
    if (u.contains("/dart/", true)) return true
    val d = p.description
    if (d.contains("Dart-only", ignoreCase = true)) return true
    return false
}

@Composable
private fun TvPluginCardEntry(
    p: Cs3RepoPlugin,
    repo: Cs3Repo,
    providers: List<ContentProvider>,
    installedUrls: Set<String>,
    outdatedUrls: Set<String>,
    onInstall: () -> Unit,
    onUninstall: () -> Unit,
    onUpdate: () -> Unit,
    onOpenSettings: (ContentProvider) -> Unit,
    cs3SettingsIds: Set<String>,
    modifier: Modifier = Modifier,
    providerKeys: List<Pair<ContentProvider, Set<String>>> = emptyList(),
) {
    var icon by remember(p.url) {
        mutableStateOf(
            com.hikari.app.ui.ExtensionIcons.absolute(
                p.iconUrl?.replace("%exact_size%", "64")?.replace("%size%", "64"),
                repo.url,
            ) ?: p.iconUrl
        )
    }
    LaunchedEffect(p.url) {
        if (icon.isNullOrBlank()) {
            delay(ICON_SETTLE_MS)
            icon = withContext(Dispatchers.IO) {
                com.hikari.app.ui.ExtensionIcons.forRepoPlugin(p, repo.kind, repo.url)
                    ?.replace("%exact_size%", "64")?.replace("%size%", "64")
            }
        }
    }
    val installed = SourceUrls.anyKeyIn(p.url, installedUrls)
    val updateAvailable = SourceUrls.anyKeyIn(p.url, outdatedUrls)
    val settingsTarget = repoPluginSettingsTarget(p, providers, cs3SettingsIds, providerKeys)
    com.hikari.app.tv.Cs3PluginCard(
        name = p.name,
        version = p.version.toString(),
        sizeLabel = null,
        repoName = repo.name.ifBlank { repo.url },
        onRepoClick = null,
        flagCode = langCodeOf(p),
        tvTypes = p.tvTypes,
        iconUrl = icon,
        description = p.description.ifBlank { null },
        isInstalled = installed && !updateAvailable,
        installStatus = if (updateAvailable && installed) "Update available" else "",
        isInstalling = false,
        onInstallClick = { if (updateAvailable) onUpdate() else onInstall() },
        onUninstallClick = if (installed && !updateAvailable) onUninstall else null,
        showSettings = settingsTarget != null,
        onSettingsClick = { settingsTarget?.let(onOpenSettings) },
        modifier = modifier,
    )
}

@Composable
private fun PluginRow(
    p: Cs3RepoPlugin,
    installed: Boolean,
    onInstall: () -> Unit,
    onUninstall: () -> Unit,
    onSettings: (() -> Unit)? = null,
    updateAvailable: Boolean = false,
    onUpdate: (() -> Unit)? = null,
    kind: RepoKind = RepoKind.CS3,
    repoUrl: String = "",
    jsTwinName: String? = null,
    onInstallJs: (() -> Unit)? = null,
    /** Probe line for the Test button (download check / full probe). Null hides Test. */
    testText: String? = null,
    testOk: Boolean = false,
    testing: Boolean = false,
    onTest: (() -> Unit)? = null,
    repoName: String = "",
) {
    val glass = rememberGlassTokens()
    val tileShape = RoundedCornerShape(12.dp)
    val premRow = (isPremiumUi() || com.hikari.app.ui.theme.isExpressiveUi()) && !com.hikari.app.tv.TvMode.current()
    val dartOnly = isDartOnlyPlugin(p)
    val rowAction: (() -> Unit)? = when {
        !installed && dartOnly -> null
        !installed -> onInstall
        updateAvailable -> onUpdate ?: onUninstall
        else -> onUninstall
    }
    // The name sits on its own line, full width, inside a glass card; the
    // action buttons live in a second row below it (the reference provider-
    // card shape). The old single row put five targets beside the text and
    // squeezed the name to "Re:…" whenever an Update was pending — the buttons
    // can never steal the name's width again.
    // Explicit TV focus chain (see the repo rows): the card hands Down to its
    // first action, the buttons chain Left/Right, and every button hands Up
    // back to the card — the D-pad can reach everything.
    val cardFocus = remember { FocusRequester() }
    val testFocus = remember { FocusRequester() }
    val settingsFocus = remember { FocusRequester() }
    val b1Focus = remember { FocusRequester() }
    val b2Focus = remember { FocusRequester() }
    val hasTest = onTest != null
    val hasSettingsBtn = installed && onSettings != null
    val hasUpdateBtn = installed && updateAvailable && onUpdate != null
    val hasPrimaryBtn = installed || !dartOnly || onInstallJs != null
    val firstActionFocus = when {
        hasTest -> testFocus
        hasSettingsBtn -> settingsFocus
        hasPrimaryBtn -> b1Focus
        hasUpdateBtn -> b2Focus
        else -> cardFocus
    }
    ExtThemedCard(
        Modifier
            .fillMaxWidth()
            .then(if (com.hikari.app.tv.TvMode.current()) Modifier else Modifier.scrollReveal(RevealAxis.Vertical))
            .padding(vertical = if (premRow) 3.dp else 6.dp)
    ) {
        Column(
            Modifier
                .padding(if (premRow) 10.dp else 12.dp)
                .focusGroup()
                .focusRequester(cardFocus)
                .focusProperties {
                    down = firstActionFocus
                }
                .tvPress(previewPass = false, onClick = { rowAction?.invoke() }),
        ) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val isExprPlugin = com.hikari.app.ui.theme.isExpressiveUi() && !com.hikari.app.tv.TvMode.current()
        Box(
            Modifier
                .size(if (premRow) 36.dp else if (isExprPlugin) 44.dp else 40.dp)
                .clip(if (isExprPlugin) com.hikari.app.ui.theme.ExpressiveScallopShape else tileShape)
                .background(
                    if (isExprPlugin) androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.primaryContainer)
                    else Brush.verticalGradient(listOf(glass.fillTop, glass.fillBottom))
                )
                .then(if (isExprPlugin) Modifier else Modifier.border(1.dp, glass.border, tileShape)),
            contentAlignment = Alignment.Center
        ) {
            RepoPluginIcon(
                p = p,
                kind = kind,
                repoUrl = repoUrl,
                modifier = Modifier.size(if (premRow) 25.dp else 28.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        // The real country flag in front of the name (the reference provider
        // list's flags) — the text meta below keeps the "🇮🇳 Hindi" label too.
        // Hoisted per row: rebuilt only when this plugin (or repo) changes,
        // not on every recomposition while scrolling past.
        val flagCode = remember(p.url) { langCodeOf(p) }
        if (flagCode != null) {
            FlagIcon(code = flagCode, size = 24.dp)
            Spacer(Modifier.width(10.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(
                p.name,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val meta = remember(p, repoName) {
                listOfNotNull(
                    langFlagOf(p),
                    repoName.ifBlank { null },
                    p.description.ifBlank { null },
                    p.authors.joinToString(", ").ifBlank { null },
                    if (p.version > 0) "v${p.version}" else null,
                    p.tvTypes.joinToString(", ").ifBlank { null },
                ).joinToString(" · ")
            }
            Text(
                meta,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = if (premRow) 1 else 2,
                overflow = TextOverflow.Ellipsis
            )
            if (testText != null) {
                Text(
                    testText,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (testOk) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.error,
                )
            }
        }
        // No Installed/Not installed badge: the Install/Uninstall/Update button
        // underneath already states it. The filter pills at the top carry the
        // state when browsing, so the row stays quiet.
        if (installed && onSettings != null) {
            IconButton(
                onClick = onSettings,
                modifier = Modifier
                    .focusRequester(settingsFocus)
                    .focusProperties {
                        left = cardFocus
                        up = cardFocus
                        down = if (hasTest) testFocus else if (hasPrimaryBtn) b1Focus else cardFocus
                    }
                    .tvPress(previewPass = true, onClick = onSettings),
            ) {
                Icon(
                    Icons.Filled.Settings,
                    contentDescription = tr("Plugin settings"),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        }
        // Actions below the name — Test, Uninstall, Update, Install — with the
        // full width to themselves, so the name above can never collapse.
        if (premRow) {
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (onTest != null) {
                    PremiumActionPill(
                        label = if (testing) tr("Testing…") else tr("Test"),
                        icon = Icons.Filled.PlayArrow,
                        enabled = !testing,
                        onClick = onTest,
                        primary = false,
                        contentPadding = PaddingValues(horizontal = 13.dp, vertical = 7.dp),
                    )
                }
                Spacer(Modifier.weight(1f))
                if (installed) {
                    if (updateAvailable && onUpdate != null) {
                        PremiumActionPill(
                            label = tr("Uninstall"),
                            onClick = onUninstall,
                            primary = false,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                        )
                        PremiumActionPill(
                            label = tr("Update"),
                            icon = Icons.Filled.Refresh,
                            onClick = onUpdate,
                            primary = true,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 7.dp),
                        )
                    } else {
                        PremiumActionPill(
                            label = tr("Uninstall"),
                            onClick = onUninstall,
                            primary = false,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 7.dp),
                        )
                    }
                } else if (dartOnly) {
                    if (onInstallJs != null) {
                        PremiumActionPill(
                            label = tr("JS version"),
                            icon = Icons.Filled.Download,
                            onClick = onInstallJs,
                            primary = true,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 7.dp),
                        )
                    } else {
                        Text(
                            tr("Dart-only"),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    PremiumActionPill(
                        label = tr("Install"),
                        icon = Icons.Filled.Download,
                        onClick = onInstall,
                        primary = true,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 7.dp),
                    )
                }
            }
        } else if (com.hikari.app.tv.TvMode.current()) {
        Row(
            Modifier.fillMaxWidth().padding(top = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (onTest != null) {
                com.hikari.app.tv.TvObsidianActionButton(
                    text = if (testing) tr("Testing…") else tr("Test"),
                    onClick = { if (!testing) onTest() },
                    modifier = Modifier
                        .focusRequester(testFocus)
                        .focusProperties {
                            left = cardFocus
                            up = cardFocus
                            if (hasPrimaryBtn) right = b1Focus else if (hasUpdateBtn) right = b2Focus
                        },
                )
            }
            if (installed && onSettings != null) {
                com.hikari.app.tv.TvObsidianActionButton(
                    text = tr("Settings"),
                    icon = Icons.Filled.Settings,
                    onClick = onSettings,
                    modifier = Modifier.focusRequester(settingsFocus),
                )
            }
            Spacer(Modifier.weight(1f))
            if (installed) {
                com.hikari.app.tv.TvObsidianActionButton(
                    text = tr("Uninstall"),
                    destructive = true,
                    onClick = onUninstall,
                    modifier = Modifier
                        .focusRequester(b1Focus)
                        .focusProperties {
                            left = if (hasTest) testFocus else cardFocus
                            up = cardFocus
                            if (updateAvailable && onUpdate != null) right = b2Focus
                        },
                )
                if (updateAvailable && onUpdate != null) {
                    com.hikari.app.tv.TvObsidianActionButton(
                        text = tr("Update"),
                        icon = Icons.Filled.Refresh,
                        primary = true,
                        onClick = onUpdate,
                        modifier = Modifier
                            .focusRequester(b2Focus)
                            .focusProperties {
                                left = b1Focus
                                up = cardFocus
                            },
                    )
                }
            } else if (!dartOnly) {
                com.hikari.app.tv.TvObsidianActionButton(
                    text = tr("Install"),
                    icon = Icons.Filled.Download,
                    primary = true,
                    onClick = onInstall,
                    modifier = Modifier
                        .focusRequester(b1Focus)
                        .focusProperties {
                            left = if (hasTest) testFocus else cardFocus
                            up = cardFocus
                        },
                )
            } else {
                com.hikari.app.tv.TvObsidianTag(
                    text = tr("Dart-only"),
                    color = com.hikari.app.tv.TvObsidian.TextMuted,
                )
            }
        }
        } else if (com.hikari.app.ui.theme.isExpressiveUi()) {
        Row(
            Modifier.fillMaxWidth().padding(top = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (onTest != null) {
                Box(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .focusRequester(testFocus)
                        .focusProperties {
                            left = cardFocus
                            up = cardFocus
                            if (hasPrimaryBtn) right = b1Focus else if (hasUpdateBtn) right = b2Focus
                        }
                        .clickable(enabled = !testing, onClick = onTest)
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        if (testing) tr("Testing…") else tr("Test"),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            if (installed) {
                if (updateAvailable && onUpdate != null) {
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.errorContainer)
                            .clickable(onClick = onUninstall)
                            .padding(horizontal = 13.dp, vertical = 7.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            tr("Uninstall"),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            maxLines = 1,
                        )
                    }
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.primary)
                            .clickable(onClick = onUpdate)
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(16.dp))
                            Text(tr("Update"), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimary, maxLines = 1)
                        }
                    }
                } else {
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.errorContainer)
                            .clickable(onClick = onUninstall)
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            tr("Uninstall"),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            maxLines = 1,
                        )
                    }
                }
            } else if (dartOnly) {
                if (onInstallJs != null) {
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.primary)
                            .clickable(onClick = onInstallJs)
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Icon(Icons.Filled.Download, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(16.dp))
                            Text(tr("JS version"), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimary, maxLines = 1)
                        }
                    }
                } else {
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Text(tr("Dart-only"), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            } else {
                Box(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.primary)
                        .clickable(onClick = onInstall)
                        .padding(horizontal = 16.dp, vertical = 7.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(Icons.Filled.Download, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(16.dp))
                        Text(tr("Install"), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimary, maxLines = 1)
                    }
                }
            }
        }
        } else {
        Row(
            Modifier.fillMaxWidth().padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
        if (onTest != null) {
            TextButton(
                onClick = onTest,
                enabled = !testing,
                modifier = Modifier
                    .focusRequester(testFocus)
                    .focusProperties {
                        left = cardFocus
                        up = cardFocus
                        if (hasPrimaryBtn) right = b1Focus else if (hasUpdateBtn) right = b2Focus
                    }
                    .tvPress(previewPass = true, enabled = !testing, onClick = onTest),
            ) {
                Text(if (testing) tr("Testing…") else tr("Test"))
            }
        }
        if (installed) {
            if (updateAvailable && onUpdate != null) {
                TextButton(
                    onClick = onUninstall,
                    modifier = Modifier
                        .focusRequester(b1Focus)
                        .focusProperties {
                            left = if (hasTest) testFocus else cardFocus
                            up = cardFocus
                            right = b2Focus
                        }
                        .tvPress(previewPass = true, onClick = onUninstall),
                ) {
                    Text(tr("Uninstall"), color = MaterialTheme.colorScheme.error)
                }
                Button(
                    onClick = onUpdate,
                    modifier = Modifier
                        .focusRequester(b2Focus)
                        .focusProperties {
                            left = b1Focus
                            up = cardFocus
                        }
                        .tvPress(previewPass = true, onClick = onUpdate),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Icon(
                        Icons.Filled.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(tr("Update"))
                }
            } else {
                TextButton(
                    onClick = onUninstall,
                    modifier = Modifier
                        .focusRequester(b1Focus)
                        .focusProperties {
                            left = if (hasTest) testFocus else cardFocus
                            up = cardFocus
                        }
                        .tvPress(previewPass = true, onClick = onUninstall),
                ) {
                    Text(tr("Uninstall"), color = MaterialTheme.colorScheme.error)
                }
            }
        } else if (dartOnly) {
            if (onInstallJs != null) {
                Button(
                    onClick = onInstallJs,
                    modifier = Modifier
                        .focusRequester(b1Focus)
                        .focusProperties {
                            left = if (hasTest) testFocus else cardFocus
                            up = cardFocus
                        }
                        .tvPress(previewPass = true, onClick = onInstallJs),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(tr("JS version"))
                }
            } else {
                Text(
                    tr("Dart-only"),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            Button(
                onClick = onInstall,
                modifier = Modifier
                    .focusRequester(b1Focus)
                    .focusProperties {
                        left = if (hasTest) testFocus else cardFocus
                        up = cardFocus
                    }
                    .tvPress(previewPass = true, onClick = onInstall),
            ) {
                Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(tr("Install"))
            }
        }
            } // actions row
        }
        } // card column
    } // glass card
}

/** The repo URL an installed provider was installed from — the key both
 *  uninstall and the update check use. Hikari extensions append a "|index"
 *  suffix (one file can hold several providers); a provider installed from a
 *  local file has no repo URL at all. */
/**
 * The installed provider behind a repo listing, matched the way install
 * state is (URL spellings, not literals) — the Test button's target.
 */
/** One O(m) pass over the installed providers, keyed once per provider-set
 *  change (see the `remember(providers)` call sites): repo rows then do
 *  set lookups per plugin instead of re-splitting every provider URL on
 *  every recomposition. That n×m string storm is what made 1000-extension
 *  repos jitter on scroll. Semantics match the inline scan it replaces:
 *  the first provider in list order whose keys touch the plugin's keys
 *  still wins (empty key sets never match, like the old extra-null skip). */
private fun providerKeySets(providers: List<ContentProvider>): List<Pair<ContentProvider, Set<String>>> =
    providers.map { p -> p to providerMatchKeySet(p) }

private fun providerMatchKeySet(p: ContentProvider): Set<String> {
    val extra = p.config.extra ?: return emptySet()
    val source = if (p.config.type == ProviderType.HIKARI) extra.substringBeforeLast('|') else extra
    return SourceUrls.matchKeys(source).toSet()
}

private fun installedProviderFor(
    plugin: Cs3RepoPlugin,
    providers: List<ContentProvider>,
    /** Precomputed [providerKeySets]: when null the sets are built inline
     *  (same cost as the old code — only call sites that skip it pay it). */
    pre: List<Pair<ContentProvider, Set<String>>>? = null,
): ContentProvider? {
    // Fork-video rows carry no source file: match by their `forkvideo://` URL
    // or provider id.
    if (com.hikari.app.kotatsu.fork.ForkVideoProvider.isForkVideoPluginUrl(plugin.url)) {
        val oe = com.hikari.app.kotatsu.fork.ForkVideoProvider.ownerEnumOfPluginUrl(plugin.url)
        return providers.firstOrNull { p ->
            p.config.url == plugin.url ||
                (oe != null && p.config.id ==
                    com.hikari.app.kotatsu.fork.ForkVideoProvider.idOf(oe.first, oe.second))
        }
    }
    if (plugin.url.startsWith(com.hikari.app.kotatsu.KotatsuRegistry.PLUGIN_SCHEME)) {
        if (com.hikari.app.kotatsu.fork.ForkRegistry.isForkMangaPluginUrl(plugin.url)) {
            val enum = com.hikari.app.kotatsu.fork.ForkRegistry.enumNameOfForkPluginUrl(plugin.url)
            return providers.firstOrNull { p ->
                p.config.url == plugin.url ||
                    (enum != null && p.config.id ==
                        (if (com.hikari.app.kotatsu.fork.ForkRegistry.isForkSkPluginUrl(plugin.url))
                            com.hikari.app.kotatsu.fork.ForkRegistry.PREFIX_SK + enum
                        else com.hikari.app.kotatsu.fork.ForkRegistry.PREFIX_HANY + enum))
            }
        }
        return providers.firstOrNull { p ->
            p.config.url == plugin.url ||
                p.config.id == com.hikari.app.kotatsu.KotatsuRegistry.PREFIX +
                com.hikari.app.kotatsu.KotatsuRegistry.enumNameOfPluginUrl(plugin.url)
        }
    }
    val wanted = SourceUrls.matchKeys(plugin.url)
    val keyed = pre ?: providers.map { it to providerMatchKeySet(it) }
    return keyed.firstOrNull { (_, ks) -> ks.any { it in wanted } }?.first
}

private fun providerSource(p: ContentProvider): String? {
    val extra = p.config.extra ?: return null
    if (!extra.startsWith("http")) return null
    return if (p.config.type == ProviderType.HIKARI) extra.substringBeforeLast('|') else extra
}

private fun hasSettingsScreen(
    p: ContentProvider,
    cs3SettingsIds: Set<String>,
): Boolean = when (p.config.type) {
    // The reference app's installed-row gear rule, adapted 1:1:
    //   gear iff plugin.id in configurableIds
    //          || repoType == STREMIO
    //          || ((NUVIO || VEGA || ZANGETSU || SKYSTREAM) && installed)
    // Every caller of this helper renders only installed providers, so the
    // "installed" half is already satisfied. CS3 enters configurableIds only
    // when its loaded instance exposes openSettings (see
    // rememberCs3SettingsIds, which now populates that set by actually
    // loading each plugin file — the old cache-only check made the gear
    // depend on which providers happened to be warm this session).
    // The other types' tap handlers already resolve safely here (schema
    // dialog when the plugin ships one, honest info dialog otherwise), so
    // the gear is deterministic per type instead of session-dependent.
    ProviderType.CS3 -> p.config.id in cs3SettingsIds
    ProviderType.STREMIO -> true
    ProviderType.NUVIO, ProviderType.VEGA, ProviderType.ZANGETSU,
    ProviderType.SKYSTREAM -> true
    ProviderType.ANIYOMI, ProviderType.MANGA -> true
    ProviderType.FORK_VIDEO -> true
    ProviderType.ANYMEX, ProviderType.ANYMEX_MANGA, ProviderType.SORA -> true
    else -> false
}

private fun repoPluginSettingsTarget(
    plugin: Cs3RepoPlugin,
    providers: List<ContentProvider>,
    cs3SettingsIds: Set<String>,
    pre: List<Pair<ContentProvider, Set<String>>>? = null,
): ContentProvider? {
    if (com.hikari.app.kotatsu.fork.ForkVideoProvider.isForkVideoPluginUrl(plugin.url)) {
        val oe = com.hikari.app.kotatsu.fork.ForkVideoProvider.ownerEnumOfPluginUrl(plugin.url)
        return providers.firstOrNull { p ->
            p.config.url == plugin.url ||
                (oe != null && p.config.id ==
                    com.hikari.app.kotatsu.fork.ForkVideoProvider.idOf(oe.first, oe.second))
        }?.takeIf { hasSettingsScreen(it, cs3SettingsIds) }
    }
    if (plugin.url.startsWith(com.hikari.app.kotatsu.KotatsuRegistry.PLUGIN_SCHEME)) {
        if (com.hikari.app.kotatsu.fork.ForkRegistry.isForkMangaPluginUrl(plugin.url)) {
            val enum = com.hikari.app.kotatsu.fork.ForkRegistry.enumNameOfForkPluginUrl(plugin.url)
            return providers.firstOrNull { p ->
                p.config.url == plugin.url ||
                    (enum != null && p.config.id ==
                        (if (com.hikari.app.kotatsu.fork.ForkRegistry.isForkSkPluginUrl(plugin.url))
                            com.hikari.app.kotatsu.fork.ForkRegistry.PREFIX_SK + enum
                        else com.hikari.app.kotatsu.fork.ForkRegistry.PREFIX_HANY + enum))
            }?.takeIf { hasSettingsScreen(it, cs3SettingsIds) }
        }
        return providers.firstOrNull { p ->
            p.config.url == plugin.url ||
                p.config.id == com.hikari.app.kotatsu.KotatsuRegistry.PREFIX +
                com.hikari.app.kotatsu.KotatsuRegistry.enumNameOfPluginUrl(plugin.url)
        }?.takeIf { hasSettingsScreen(it, cs3SettingsIds) }
    }
    val wanted = SourceUrls.matchKeys(plugin.url)
    val keyed = pre ?: providers.map { it to providerMatchKeySet(it) }
    return keyed.firstOrNull { (p, ks) ->
        ks.any { it in wanted } && hasSettingsScreen(p, cs3SettingsIds)
    }?.first
}

/** True when the row's status would be a missing-file line (see [pluginStatus]). */
private fun isMissingFile(p: ContentProvider): Boolean {
    val c = p.config
    return when (c.type) {
        ProviderType.NUVIO -> com.hikari.app.nuvio.NuvioPluginManager.fileMissing(c)
        ProviderType.SKYSTREAM -> com.hikari.app.skystream.SkyStreamPluginManager.fileMissing(c)
        // Same split as [pluginStatus]: MANGA checks the manga store, every
        // other APK kind checks the Aniyomi store.
        ProviderType.ANIYOMI, ProviderType.MANGA, ProviderType.ANYMEX_MANGA ->
            if (c.type == ProviderType.MANGA) com.hikari.app.manga.MangaExtensionManager.fileMissing(c)
            else com.hikari.app.aniyomi.AniyomiExtensionManager.fileMissing(c)
        ProviderType.CS3 -> !java.io.File(c.url).exists()
        else -> false
    }
}

private fun pluginStatus(p: ContentProvider, iptvTick: Int = 0): String? {
    if (p.config.type == ProviderType.IPTV) {
        val err = com.hikari.app.providers.IptvProvider.iptvErrors[p.config.id]
        if (err != null) return err.take(200)
        val n = com.hikari.app.providers.IptvProvider.channelCounts[p.config.id]
        return when {
            n != null && n > 0 -> "$n channels"
            else -> "Reading playlist…"
        }
    }
    if (p.config.type == ProviderType.NUVIO) {
        if (com.hikari.app.nuvio.NuvioPluginManager.fileMissing(p.config)) {
            return "Provider file missing — reinstall this extension"
        }
        return null
    }
    if (p.config.type == ProviderType.SKYSTREAM) {
        if (com.hikari.app.skystream.SkyStreamPluginManager.fileMissing(p.config)) {
            return "Extension file missing — reinstall this extension"
        }
        val err = com.hikari.app.skystream.SkyStreamProvider.catalogErrors[p.config.id]
        if (err != null &&
            com.hikari.app.net.CloudflareVerifier.isVerificationMessage(err)
        ) return null
        return err?.take(200)
    }
    if (p.config.type == ProviderType.ANIYOMI || p.config.type == ProviderType.MANGA) {
        val manga = p.config.type == ProviderType.MANGA
        val missing = if (manga) {
            com.hikari.app.manga.MangaExtensionManager.fileMissing(p.config)
        } else {
            com.hikari.app.aniyomi.AniyomiExtensionManager.fileMissing(p.config)
        }
        if (missing) {
            return "Extension file missing — reinstall this extension"
        }
        val err = if (manga) {
            if (com.hikari.app.lnreader.LnReaderProvider.isLnReaderId(p.config.id)) {
                com.hikari.app.lnreader.LnReaderProvider.lastOutcome[p.config.id]
            } else {
                com.hikari.app.manga.MangaProvider.lastOutcome[p.config.id]
            }
        } else {
            com.hikari.app.aniyomi.AniyomiProvider.catalogErrors[p.config.id]
        }
        // Same rule as below: a browser check on the scraped site is never
        // reported as a scary, unactionable line.
        if (err != null &&
            com.hikari.app.net.CloudflareVerifier.isVerificationMessage(err)
        ) return null
        // Only a failure line is worth showing; the manga engine stores its
        // successes in the same map ("✓ 24 chapter(s)") so the UI can show what
        // a call produced, and those must not read as problems here.
        return err?.takeIf { !it.startsWith("✓") }?.take(200)
    }
    if (p.config.type == ProviderType.FORK_VIDEO) {
        val err = com.hikari.app.kotatsu.fork.ForkVideoProvider.lastOutcome[p.config.id]
        if (err != null &&
            com.hikari.app.net.CloudflareVerifier.isVerificationMessage(err)
        ) return null
        return err?.takeIf { !it.startsWith("✓") && !it.startsWith("○") }?.take(200)
    }
    if (p.config.type != ProviderType.CS3) return null
    val err = com.hikari.app.cs3.Cs3MainApiProvider.catalogErrors[p.config.id]
    if (err != null) {
        // Same rule as above: a verification wall is never reported.
        if (com.hikari.app.net.CloudflareVerifier.isVerificationMessage(err)) return null
        return err.take(200)
    }
    if (!File(p.config.url).exists()) return "Plugin file missing — reinstall this extension"
    return null
}

@Composable
private fun SitesFolder(
    sites: List<Site>,
    onOpenPage: () -> Unit,
) {
    // Entry card into the full Websites page: tap anywhere to open the grid.
    ExtThemedCard(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenPage)
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Theme tile (accent wash + hairline + accent glyph): the same
            // tile every other row on this screen wears.
            SettingsThemeTile(Icons.Filled.Public, tr("Webview sites"), 40.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    tr("Webview sites"),
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    if (sites.isEmpty()) I18n.t("No sites added yet — tap to open")
                    else I18n.t(if (sites.size == 1) "%s site — tap to open" else "%s sites — tap to open").replace("%s", sites.size.toString()),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = tr("Open websites"),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}


private fun isMangayomiRepo(repo: Cs3Repo): Boolean {
    val u = repo.url.lowercase()
    val n = repo.name.lowercase()
    // Only official Mangayomi indexes — NOT MiraiEnoki "Anymex Anime/Manga"
    // (those 404 and were wrongly classified here before).
    return "kodjodevf/mangayomi" in u ||
        "mangayomi-extensions" in u ||
        (n.contains("mangayomi") && !n.contains("anymex") && !n.contains("kegareta"))
}

enum class SourceFolder { CLOUDSTREAM, HIKARI, NUVIO, SKYSTREAM, ANIYOMI, VEGA, ZANGETSU, LNREADER, SORA, ANYMEX, MANGAYOMI, ANYMEX_HOME, STREMIO, IPTV, KOTATSU, SEANIME, AUTO_SITE }

@Composable
private fun SourceFolderView(
    folder: SourceFolder,
    repos: List<Cs3Repo>,
    providers: List<ContentProvider>,
    pluginsByRepo: Map<String, List<Cs3RepoPlugin>>,
    repoState: Map<String, RepoLoadState>,
    iptvTick: Int = 0,
    busy: Boolean,
    busyMsg: String,
    successMsg: String?,
    errorMsg: String?,
    /** True while a bulk install/update runs, and true again while it is
     *  finishing the extension it is on (see [ExtensionsViewModel.stopBulkInstall]). */
    installRunning: Boolean = false,
    installStopping: Boolean = false,
    onStopInstall: () -> Unit = {},
    onBack: () -> Unit,
    onOpenRepo: (Cs3Repo) -> Unit,
    onAddRepo: () -> Unit,
    onAddStremio: () -> Unit,
    onAddIptv: () -> Unit,
    onEditAutoSite: (ContentProvider) -> Unit = {},
    onSyncUniversal: suspend () -> Unit = {},
    onWarmIptv: () -> Unit = {},
    onToggleProvider: (String, Boolean) -> Unit,
    onDeleteProvider: (String) -> Unit,
    onRefreshRepo: (Cs3Repo) -> Unit,
    onRemoveRepo: (String) -> Unit,
    onOpenSettings: (ContentProvider) -> Unit,
    onOpenFolder: (SourceFolder) -> Unit = {},
    nav: NavHostController? = null,
) {
    val backFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        if (!com.hikari.app.tv.TvMode.isTv) return@LaunchedEffect
        runCatching { kotlinx.coroutines.delay(120) }
        runCatching { backFocus.requestFocus() }
    }
    // TV pairs the repo cards two-per-row (see repoPairItems); hoisted here
    // because the LazyColumn below cannot call TvMode itself.
    val tvFolder = com.hikari.app.tv.TvMode.current()

    val kind = when (folder) {
        SourceFolder.CLOUDSTREAM -> RepoKind.CS3
        SourceFolder.HIKARI -> RepoKind.HIKARI
        SourceFolder.NUVIO -> RepoKind.NUVIO
        SourceFolder.SKYSTREAM -> RepoKind.SKYSTREAM
        SourceFolder.ANIYOMI -> RepoKind.ANIYOMI
        SourceFolder.VEGA -> RepoKind.VEGA
        SourceFolder.ZANGETSU -> RepoKind.ZANGETSU
        SourceFolder.LNREADER -> RepoKind.LNREADER
        SourceFolder.SORA -> RepoKind.SORA
        SourceFolder.ANYMEX, SourceFolder.MANGAYOMI -> RepoKind.ANYMEX
        SourceFolder.KOTATSU -> RepoKind.KOTATSU
        SourceFolder.SEANIME -> RepoKind.SEANIME
        SourceFolder.STREMIO, SourceFolder.IPTV, SourceFolder.ANYMEX_HOME, SourceFolder.AUTO_SITE -> null
    }
    val (title, subtitle) = when (folder) {
        SourceFolder.CLOUDSTREAM -> "CloudStream repos" to "repo.json · CloudStream extensions"
        SourceFolder.HIKARI -> "Hikari repos" to "repo.json · Hikari extensions"
        SourceFolder.NUVIO -> "Nuvio repos" to "manifest.json · Nuvio providers"
        SourceFolder.SKYSTREAM -> "SkyStream repos" to "repo.json · SkyStream extensions"
        SourceFolder.ANIYOMI -> "Aniyomi repos" to "index.min.json · Aniyomi extensions"
        SourceFolder.VEGA -> "Vega repos" to "manifest.json · Vega providers"
        SourceFolder.ZANGETSU -> "Zangetsu repos" to "index.json · Zangetsu sources"
        SourceFolder.LNREADER -> "LNReader repos" to "plugins.min.json · LNReader novel sources"
        SourceFolder.SORA -> "Sora repos" to "AnymeX script index · Sora sources"
        SourceFolder.ANYMEX -> "Anymex repos" to "index.json · Anymex / Kegareta"
        SourceFolder.MANGAYOMI -> "Mangayomi repos" to "index.json · Mangayomi extensions"
        SourceFolder.ANYMEX_HOME -> "Anymex" to "Sora · Anymex"
        SourceFolder.STREMIO -> "Stremio addons" to "manifest.json · Stremio addons"
        SourceFolder.IPTV -> "IPTV playlists" to "M3U / M3U8 links and files · your channels"
        SourceFolder.KOTATSU -> "Kotatsu repos" to "kotatsu-parsers · Kotatsu manga sources"
        SourceFolder.SEANIME -> "Seanime repos" to "marketplace.json · Seanime JS/TS extensions"
        SourceFolder.AUTO_SITE -> "Auto extensions" to "Any website URL · auto catalogue & WebView sniffing"
    }
    val kindLabel = when (folder) {
        SourceFolder.CLOUDSTREAM -> "CloudStream"
        SourceFolder.HIKARI -> "Hikari"
        SourceFolder.NUVIO -> "Nuvio"
        SourceFolder.SKYSTREAM -> "SkyStream"
        SourceFolder.ANIYOMI -> "Aniyomi"
        SourceFolder.VEGA -> "Vega"
        SourceFolder.ZANGETSU -> "Zangetsu"
        SourceFolder.LNREADER -> "LNReader"
        SourceFolder.SORA -> "Sora"
        SourceFolder.ANYMEX -> "Anymex"
        SourceFolder.MANGAYOMI -> "Mangayomi"
        SourceFolder.ANYMEX_HOME -> "Anymex"
        SourceFolder.STREMIO -> "Stremio"
        SourceFolder.IPTV -> "IPTV"
        SourceFolder.KOTATSU -> "Kotatsu"
        SourceFolder.SEANIME -> "Seanime"
        SourceFolder.AUTO_SITE -> "Auto Extension"
    }
    val folderRepos = when (folder) {
        SourceFolder.MANGAYOMI, SourceFolder.ANYMEX -> repos.filter {
            it.kind == RepoKind.ANYMEX
        }
        else -> if (kind != null) repos.filter { it.kind == kind } else emptyList()
    }
    val stremioProviders = remember(folder, providers) {
        if (folder == SourceFolder.STREMIO) providers.filter { it.config.type == ProviderType.STREMIO }
        else emptyList()
    }
    // IPTV playlists are not repos: each one IS a provider (the playlist), and
    // its "add" action takes a link or a file rather than a repo URL.
    val iptvProviders = remember(folder, providers) {
        if (folder == SourceFolder.IPTV) providers.filter { it.config.type == ProviderType.IPTV }
        else emptyList()
    }
    val autoSiteProviders = remember(folder, providers) {
        if (folder == SourceFolder.AUTO_SITE) {
            providers.filter { com.hikari.app.providers.UniversalScraper.isAutoSite(it.config) }
        } else emptyList()
    }

    // Opening the IPTV folder reads each playlist once, so the rows can say how
    // many channels they hold instead of waiting for Home to do it.
    LaunchedEffect(folder, iptvProviders.map { it.config.id }) {
        if (folder == SourceFolder.IPTV) onWarmIptv()
    }

    var showUniversal by remember { mutableStateOf(false) }
    val universalScope = rememberCoroutineScope()
    if (showUniversal) {
        val closeUniversal: () -> Unit = {
            showUniversal = false
            universalScope.launch { onSyncUniversal() }
            Unit
        }
        androidx.activity.compose.BackHandler { closeUniversal() }
        val universalViewModel: com.hikari.app.universal.UniversalScraperViewModel =
            androidx.lifecycle.viewmodel.compose.viewModel(
                factory = com.hikari.app.universal.UniversalDeps.viewModelFactory(
                    com.hikari.app.universal.UniversalDeps.repository(androidx.compose.ui.platform.LocalContext.current)
                )
            )
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            if (tvFolder) {
                com.hikari.app.universal.TvUniversalScraperScreen(
                    onBack = closeUniversal,
                    viewModel = universalViewModel,
                    onSitesChanged = { universalScope.launch { onSyncUniversal() } }
                )
            } else {
                com.hikari.app.universal.UniversalScraperPage(
                    onBack = closeUniversal,
                    viewModel = universalViewModel,
                    onSitesChanged = { universalScope.launch { onSyncUniversal() } }
                )
            }
        }
        return
    }

    Column(Modifier.fillMaxSize()) {
    if ((isPremiumUi() || com.hikari.app.ui.theme.isExpressiveUi()) && !tvFolder) {
        val countBadge = when (folder) {
            SourceFolder.STREMIO ->
                I18n.t(if (stremioProviders.size == 1) "%s addon" else "%s addons")
                    .replace("%s", stremioProviders.size.toString())
            SourceFolder.IPTV ->
                I18n.t(if (iptvProviders.size == 1) "%s playlist" else "%s playlists")
                    .replace("%s", iptvProviders.size.toString())
            SourceFolder.AUTO_SITE ->
                I18n.t(if (autoSiteProviders.size == 1) "%s site" else "%s sites")
                    .replace("%s", autoSiteProviders.size.toString())
            SourceFolder.ANYMEX_HOME -> {
                val n = repos.count { it.kind == RepoKind.SORA || it.kind == RepoKind.ANYMEX }
                I18n.t(if (n == 1) "%s repo" else "%s repos").replace("%s", n.toString())
            }
            else ->
                I18n.t(if (folderRepos.size == 1) "%s repo" else "%s repos")
                    .replace("%s", folderRepos.size.toString())
        }
        PremiumSubPageHeader(
            title = tr(title),
            subtitle = tr(subtitle),
            badge = countBadge,
            onBack = onBack,
        )
    } else {
        // Direct Browse & manage row on TV — no duplicate banner box above it.
        Row(
            Modifier
                .fillMaxWidth()
                .padding(
                    start = if (com.hikari.app.tv.TvMode.current()) 8.dp else 4.dp,
                    end = if (com.hikari.app.tv.TvMode.current()) 20.dp else 16.dp,
                    top = 4.dp,
                    bottom = 4.dp
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .focusRequester(backFocus)
                    .size(if (com.hikari.app.tv.TvMode.current()) 48.dp else 40.dp)
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = tr("Back"),
                    modifier = Modifier.size(if (com.hikari.app.tv.TvMode.current()) 26.dp else 24.dp)
                )
            }
            Column(Modifier.weight(1f)) {
                if (!com.hikari.app.tv.TvMode.current()) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                } else {
                Text(
                    tr("Browse & manage"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                }
            }
            Text(
                when (folder) {
                    SourceFolder.STREMIO ->
                        I18n.t(if (stremioProviders.size == 1) "%s addon" else "%s addons")
                            .replace("%s", stremioProviders.size.toString())
                    SourceFolder.IPTV ->
                        I18n.t(if (iptvProviders.size == 1) "%s playlist" else "%s playlists")
                            .replace("%s", iptvProviders.size.toString())
                    SourceFolder.AUTO_SITE ->
                        I18n.t(if (autoSiteProviders.size == 1) "%s site" else "%s sites")
                            .replace("%s", autoSiteProviders.size.toString())
                    SourceFolder.ANYMEX_HOME -> {
                        val n = repos.count { it.kind == RepoKind.SORA || it.kind == RepoKind.ANYMEX }
                        I18n.t(if (n == 1) "%s repo" else "%s repos").replace("%s", n.toString())
                    }
                    else ->
                        I18n.t(if (folderRepos.size == 1) "%s repo" else "%s repos")
                            .replace("%s", folderRepos.size.toString())
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
        HorizontalDivider()
    }
        if (!com.hikari.app.tv.TvMode.current()) {
            val extStripCfg by com.hikari.app.customization.HikariCustomStore.config.collectAsState()
            ExtSubPageStyleStrip(extStripCfg.extensionsUiTemplate, title, "${folderRepos.size}")
        }
        if (busy) {
            LinearProgressIndicator(Modifier.fillMaxWidth())
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    busyMsg,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f)
                )
                if (installRunning) {
                    Spacer(Modifier.width(12.dp))
                    OutlinedButton(onClick = onStopInstall, enabled = !installStopping) {
                        Text(if (installStopping) tr("Stopping…") else tr("Stop"))
                    }
                }
            }
        }
        successMsg?.let { msg ->
            Text(
                msg,
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }
        errorMsg?.let { msg ->
            Text(
                msg,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }
        LazyColumn(
            // Repo-add position held per folder (see ScrollKeeper).
            state = com.hikari.app.ui.components.keptListState("extRepoAdd:$folder"),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(
                // Premium: the pinned Add-repo bar already clears the floating
                // taskbar, so padding here would leave a dead gap. The normal
                // UI keeps its original inset.
                bottom = if ((isPremiumUi() || com.hikari.app.ui.theme.isExpressiveUi()) && !tvFolder) 8.dp else LocalTaskbarInset.current + 36.dp,
            )
        ) {
            if (folder == SourceFolder.ANYMEX_HOME) {
                item {
                    Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                        Text(
                            tr("Browse by type"),
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.padding(bottom = 8.dp),
                        )
                        SourceActionRow(
                            icon = Icons.Filled.FolderOpen,
                            title = tr("Sora"),
                            subtitle = tr("Sora / AnymeX script modules"),
                            onClick = { onOpenFolder(SourceFolder.SORA) },
                        )
                        SourceDivider()
                        SourceActionRow(
                            icon = Icons.Filled.FolderOpen,
                            title = tr("Anymex"),
                            subtitle = tr("JavaScript Anymex / Kegareta indexes"),
                            onClick = { onOpenFolder(SourceFolder.ANYMEX) },
                        )
                        SourceDivider()
                        // (Mangayomi folder removed — its repos list under Anymex now.)
                    }
                }
                // Repos live inside Sora / Anymex — not listed here.
                val scriptRepos = emptyList<Cs3Repo>()
                val scriptProviders = emptyList<ContentProvider>()
                if (scriptProviders.isNotEmpty() && nav != null) {
                    item {
                        val popularTitle = tr("Popular")
                        val latestTitle = tr("Latest")
                        GlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                        ) {
                            Column {
                                scriptProviders.forEachIndexed { index, p ->
                                    val cfg = p.config
                                    when (cfg.type) {
                                        ProviderType.SORA -> SourceActionRow(
                                            icon = Icons.Filled.Search,
                                            title = cfg.name,
                                            subtitle = tr("Sora · search to browse"),
                                            onClick = {
                                                Routes.safeNavigate(
                                                    nav,
                                                    "provider-search?q=&provider=" + Uri.encode(cfg.id)
                                                )
                                            },
                                        )
                                        ProviderType.ANYMEX_MANGA -> SourceActionRow(
                                            icon = Icons.Filled.Extension,
                                            title = cfg.name,
                                            subtitle = tr("Anymex manga · Popular"),
                                            onClick = {
                                                Routes.safeNavigate(
                                                    nav,
                                                    Routes.catalog(
                                                        cfg.id, "popular", popularTitle,
                                                        cfg.name, MediaType.SERIES, "manga"
                                                    )
                                                )
                                            },
                                            trailingIcon = Icons.Filled.Refresh,
                                            onTrailing = {
                                                Routes.safeNavigate(
                                                    nav,
                                                    Routes.catalog(
                                                        cfg.id, "latest", latestTitle,
                                                        cfg.name, MediaType.SERIES, "manga"
                                                    )
                                                )
                                            },
                                        )
                                        else -> SourceActionRow(
                                            icon = Icons.Filled.Extension,
                                            title = cfg.name,
                                            subtitle = tr("Anymex · Popular"),
                                            onClick = {
                                                Routes.safeNavigate(
                                                    nav,
                                                    Routes.catalog(
                                                        cfg.id, "popular", popularTitle,
                                                        cfg.name, MediaType.SERIES
                                                    )
                                                )
                                            },
                                            trailingIcon = Icons.Filled.Refresh,
                                            onTrailing = {
                                                Routes.safeNavigate(
                                                    nav,
                                                    Routes.catalog(
                                                        cfg.id, "latest", latestTitle,
                                                        cfg.name, MediaType.SERIES
                                                    )
                                                )
                                            },
                                        )
                                    }
                                    if (index < scriptProviders.lastIndex) SourceDivider()
                                }
                            }
                        }
                    }
                }
                repoPairItems(
                    keyPrefix = "scriptrepos",
                    tv = tvFolder,
                    repos = scriptRepos,
                    pluginsByRepo = pluginsByRepo,
                    repoState = repoState,
                    onOpenRepo = onOpenRepo,
                    onRefreshRepo = onRefreshRepo,
                    onRemoveRepo = onRemoveRepo,
                )
                items(scriptProviders, key = { "script-" + it.config.id }) { p ->
                    com.hikari.app.ui.premium.PremiumItem {
                    ProviderCard(
                        p = p,
                        onVerify = rememberVerifyAction(p),
                        status = pluginStatus(p, iptvTick),
                        onToggle = { enabled -> onToggleProvider(p.config.id, enabled) },
                        onDelete = { onDeleteProvider(p.config.id) },
                        onSettings = { onOpenSettings(p) }
                    )
                    }  // PremiumItem
                }
            } else if (kind != null) {
                if (folderRepos.isEmpty()) {
                    item {
                        EmptyState(
                            title = I18n.t("No %s yet").replace("%s", title),
                            subtitle = I18n.t("Tap \"Add repo\" below to add your first %s repo.").replace("%s", kindLabel),
                            actionLabel = null,
                            action = null
                        )
                    }
                }
                repoPairItems(
                    keyPrefix = "folderrepos",
                    tv = tvFolder,
                    repos = folderRepos,
                    pluginsByRepo = pluginsByRepo,
                    repoState = repoState,
                    onOpenRepo = onOpenRepo,
                    onRefreshRepo = onRefreshRepo,
                    onRemoveRepo = onRemoveRepo,
                )
            } else if (folder == SourceFolder.AUTO_SITE) {
                if (autoSiteProviders.isEmpty()) {
                    item {
                        EmptyState(
                            title = tr("No Auto Extensions yet"),
                            subtitle = tr(
                                "Tap \"Add URL\" below, paste any website name or link, and the universal scraper auto-detects its catalogue and playback. " +
                                    "Select it on Home under the Auto Extension pill to load its catalogue and sniff streams automatically."
                            ),
                            actionLabel = null,
                            action = null,
                        )
                    }
                }
                items(autoSiteProviders.distinctBy { it.config.id }, key = { "autosite-" + it.config.id }) { p ->
                    com.hikari.app.ui.premium.PremiumItem {
                        AutoSiteCard(
                            p = p,
                            onToggle = { enabled -> onToggleProvider(p.config.id, enabled) },
                            onEdit = { onEditAutoSite(p) },
                            onDelete = { onDeleteProvider(p.config.id) },
                        )
                    }
                }
            } else if (folder == SourceFolder.IPTV) {
                if (iptvProviders.isEmpty()) {
                    item {
                        EmptyState(
                            title = tr("No IPTV playlists yet"),
                            subtitle = tr(
                                "Tap \"Add IPTV playlist\" below and paste an M3U/M3U8 link (an " +
                                    "Xtream panel's get.php link works), or pick a playlist file " +
                                    "from storage. Its channels then appear on Home, in search, " +
                                    "and in the player's server list like any other extension."
                            ),
                            actionLabel = null,
                            action = null
                        )
                    }
                }
                items(iptvProviders.distinctBy { it.config.id }, key = { "iptv-" + it.config.id }) { p ->
                    com.hikari.app.ui.premium.PremiumItem {
                    ProviderCard(
                        p = p,
                        onVerify = rememberVerifyAction(p),
                        status = pluginStatus(p, iptvTick),
                        onToggle = { enabled -> onToggleProvider(p.config.id, enabled) },
                        onDelete = { onDeleteProvider(p.config.id) },
                        onSettings = { onOpenSettings(p) }
                    )
                    }  // PremiumItem
                }
            } else {
                if (stremioProviders.isEmpty()) {
                    item {
                        EmptyState(
                            title = tr("No Stremio addons yet"),
                            subtitle = tr("Tap \"Add Stremio addon\" below to add your first addon."),
                            actionLabel = null,
                            action = null
                        )
                    }
                }
        // The same repo can be installed twice, and two identical Lazy keys are a
        // crash in Compose rather than a warning.
        items(stremioProviders.distinctBy { it.config.id }, key = { "addon-" + it.config.id }) { p ->
            com.hikari.app.ui.premium.PremiumItem {
                    ProviderCard(
                        p = p,
                        onVerify = rememberVerifyAction(p),
                        status = null,
                        onToggle = { enabled -> onToggleProvider(p.config.id, enabled) },
                        onDelete = { onDeleteProvider(p.config.id) },
                        onSettings = { onOpenSettings(p) }
                    )
                }
            }
            }  // PremiumItem
        }
        AddRepoButton(
            label = when (folder) {
                SourceFolder.STREMIO -> "Add Stremio addon"
                SourceFolder.IPTV -> "Add IPTV playlist"
                SourceFolder.AUTO_SITE -> "Add URL"
                SourceFolder.SORA -> "Add Sora repo"
                SourceFolder.LNREADER -> "Add LNReader repo"
                SourceFolder.KOTATSU -> "Add Kotatsu repo"
                SourceFolder.SEANIME -> "Add Seanime repo"
                SourceFolder.ANYMEX -> "Add Anymex repo"
                SourceFolder.MANGAYOMI -> "Add Anymex repo"
                SourceFolder.ANYMEX_HOME -> "Add Anymex / Sora repo"
                else -> "Add repo"
            },
            onClick = {
                when (folder) {
                    SourceFolder.STREMIO -> onAddStremio()
                    SourceFolder.IPTV -> onAddIptv()
                    SourceFolder.AUTO_SITE -> showUniversal = true
                    SourceFolder.SORA -> onAddRepo()
                    SourceFolder.ANYMEX, SourceFolder.MANGAYOMI, SourceFolder.ANYMEX_HOME -> onAddRepo()
                    else -> onAddRepo()
                }
            }
        )
    }
}

@Composable
private fun AutoSiteCard(
    p: ContentProvider,
    onToggle: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val siteUrl = com.hikari.app.providers.UniversalScraper.autoSiteUrl(p.config)
    ExtThemedCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .size(if (com.hikari.app.tv.TvMode.current()) 46.dp else 40.dp)
                        .clip(RoundedCornerShape(if (com.hikari.app.tv.TvMode.current()) 13.dp else 10.dp))
                        .background(
                            if (com.hikari.app.tv.TvMode.current()) com.hikari.app.tv.TvObsidian.AccentSoft
                            else MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                        )
                        .then(
                            if (com.hikari.app.tv.TvMode.current()) Modifier.border(
                                1.dp,
                                com.hikari.app.tv.TvObsidian.Accent.copy(alpha = 0.45f),
                                RoundedCornerShape(13.dp),
                            ) else Modifier
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = if (com.hikari.app.tv.TvMode.current()) com.hikari.app.tv.TvObsidian.AccentGlow
                        else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        p.config.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 2.dp),
                    ) {
                        Text(
                            tr("Auto"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            siteUrl,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Switch(
                    checked = p.config.enabled,
                    onCheckedChange = onToggle,
                )
            }
            Spacer(Modifier.height(10.dp))
            if (com.hikari.app.tv.TvMode.current()) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    com.hikari.app.tv.TvObsidianActionButton(
                        text = tr("Edit"),
                        icon = Icons.Filled.Edit,
                        primary = true,
                        onClick = onEdit,
                    )
                    com.hikari.app.tv.TvObsidianActionButton(
                        text = tr("Copy URL"),
                        icon = Icons.Filled.ContentCopy,
                        onClick = {
                            clipboard.setText(AnnotatedString(siteUrl))
                            Toast.makeText(context, I18n.t("Site URL copied"), Toast.LENGTH_SHORT).show()
                        },
                    )
                    Spacer(Modifier.weight(1f))
                    com.hikari.app.tv.TvObsidianTag(
                        text = if (p.config.enabled) "ACTIVE" else "PAUSED",
                        color = if (p.config.enabled) com.hikari.app.tv.TvObsidian.Success
                        else com.hikari.app.tv.TvObsidian.TextMuted,
                    )
                    com.hikari.app.tv.TvObsidianActionButton(
                        text = tr("Delete"),
                        icon = Icons.Filled.Delete,
                        destructive = true,
                        onClick = onDelete,
                    )
                }
            } else if (isPremiumUi()) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PremiumActionPill(
                        label = tr("Edit"),
                        onClick = onEdit,
                        primary = true,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 7.dp),
                    )
                    Spacer(Modifier.weight(1f))
                    PremiumIconPill(
                        icon = Icons.Filled.ContentCopy,
                        contentDescription = tr("Copy URL"),
                        onClick = {
                            clipboard.setText(AnnotatedString(siteUrl))
                            Toast.makeText(context, I18n.t("Site URL copied"), Toast.LENGTH_SHORT).show()
                        },
                        size = 36.dp,
                    )
                    PremiumIconPill(
                        icon = Icons.Filled.Edit,
                        contentDescription = tr("Edit URL"),
                        onClick = onEdit,
                        size = 36.dp,
                    )
                    PremiumIconPill(
                        icon = Icons.Filled.Delete,
                        contentDescription = tr("Delete"),
                        onClick = onDelete,
                        tint = MaterialTheme.colorScheme.error,
                        size = 36.dp,
                    )
                }
            } else {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    FilledTonalButton(
                        onClick = onEdit,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    ) {
                        Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(tr("Edit"))
                    }
                    Spacer(Modifier.weight(1f))
                    IconButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(siteUrl))
                            Toast.makeText(context, I18n.t("Site URL copied"), Toast.LENGTH_SHORT).show()
                        },
                    ) {
                        Icon(
                            Icons.Filled.ContentCopy,
                            contentDescription = tr("Copy URL"),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            Icons.Filled.Delete,
                            contentDescription = tr("Delete"),
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        }
    }
}
@Composable
private fun SourcesOverviewView(
    repos: List<Cs3Repo>,
    pluginsByRepo: Map<String, List<Cs3RepoPlugin>>,
    repoState: Map<String, RepoLoadState>,
    providers: List<ContentProvider>,
    busy: Boolean,
    busyMsg: String,
    successMsg: String?,
    errorMsg: String?,
    /** True while a bulk install/update runs, and true again while it is
     *  finishing the extension it is on (see [ExtensionsViewModel.stopBulkInstall]). */
    installRunning: Boolean = false,
    installStopping: Boolean = false,
    onStopInstall: () -> Unit = {},
    onBack: () -> Unit,
    onOpenRepo: (Cs3Repo) -> Unit,
    onAddRepo: () -> Unit,
    onAddHikiRepo: () -> Unit,
    onAddNuvioRepo: () -> Unit,
    onAddSkyStreamRepo: () -> Unit,
    onAddAniyomiRepo: () -> Unit,
    onAddVegaRepo: () -> Unit,
    onAddZangetsuRepo: () -> Unit,
    onAddLnReaderRepo: () -> Unit,
    onAddSoraRepo: () -> Unit,
    onAddAnymexRepo: () -> Unit,
    onAddStremio: () -> Unit,
    onAddIptv: () -> Unit,
    onToggleProvider: (String, Boolean) -> Unit,
    onDeleteProvider: (String) -> Unit,
    onRefreshRepo: (Cs3Repo) -> Unit,
    onRemoveRepo: (String) -> Unit,
    onOpenSettings: (ContentProvider) -> Unit,
    /** Re-installs one missing-file extension (repair). Null hides the button. */
    reinstallFor: ((ContentProvider) -> Unit)? = null,
    /** Repairs every missing-file extension at once. Null hides the button. */
    onRepairAllMissing: (() -> Unit)? = null,
    /** Opens the Clone-site picker (same searchable list as Installed). */
    onCloneSite: () -> Unit = {},
    nav: NavHostController? = null,
) {
    var extFilter by remember { mutableStateOf("") }
    val tvInstalled = com.hikari.app.tv.TvMode.current()
    val backFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        if (!com.hikari.app.tv.TvMode.isTv) return@LaunchedEffect
        runCatching { kotlinx.coroutines.delay(120) }
        runCatching { backFocus.requestFocus() }
    }

    val cs3SettingsIds = rememberCs3SettingsIds(providers)
    // Grouped once per filter/provider change — see the same note in
    // [InstalledExtensionsView].
    val installedPacks = remember(providers, extFilter) {
        ProviderPacks.rows(
            if (extFilter.isBlank()) providers
            else providers.filter { it.config.name.contains(extFilter, ignoreCase = true) },
        )
    }
    val cs3GroupTitle = tr("CloudStream")
    val hikiGroupTitle = tr("Hikari")
    val nuvioGroupTitle = tr("Nuvio")
    val skyGroupTitle = tr("SkyStream")
    val aniyomiGroupTitle = tr("Aniyomi")
    val vegaGroupTitle = tr("Vega")
    val zangetsuGroupTitle = tr("Zangetsu")
    val lnreaderGroupTitle = tr("LNReader")
    val soraGroupTitle = tr("Sora")
    val anymexGroupTitle = tr("Anymex")
    Column(Modifier.fillMaxSize()) {
        if ((isPremiumUi() || com.hikari.app.ui.theme.isExpressiveUi()) && !com.hikari.app.tv.TvMode.current()) {
            PremiumSubPageHeader(
                title = tr("All sources"),
                subtitle = I18n.t("%s extensions").replace("%s", providers.size.toString()) + " · " +
                    I18n.t("%s repos").replace("%s", repos.size.toString()),
                onBack = onBack,
            )
        } else {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, end = 16.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.focusRequester(backFocus)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("Back"))
            }
            Column(Modifier.weight(1f)) {
                Text(tr("All sources"), style = MaterialTheme.typography.titleMedium)
                Text(
                    I18n.t("%s extensions").replace("%s", providers.size.toString()) + " · " + I18n.t("%s repos").replace("%s", repos.size.toString()),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        HorizontalDivider()
        }
        if (!com.hikari.app.tv.TvMode.current()) {
            val extStripCfg by com.hikari.app.customization.HikariCustomStore.config.collectAsState()
            ExtSubPageStyleStrip(extStripCfg.extensionsUiTemplate, tr("All sources"), "${providers.size} · ${repos.size}")
        }
        if (busy) {
            LinearProgressIndicator(Modifier.fillMaxWidth())
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    busyMsg,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f)
                )
                if (installRunning) {
                    Spacer(Modifier.width(12.dp))
                    OutlinedButton(onClick = onStopInstall, enabled = !installStopping) {
                        Text(if (installStopping) tr("Stopping…") else tr("Stop"))
                    }
                }
            }
        }
        successMsg?.let { msg ->
            Text(
                msg,
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }
        errorMsg?.let { msg ->
            Text(
                msg,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }
        // TV pairs the repo cards two-per-row (see repoPairItems); hoisted
        // here because the LazyColumn below cannot call TvMode itself.
        val tvGroups = com.hikari.app.tv.TvMode.current()
        LazyColumn(
            // Repo-group position held across visits (see ScrollKeeper).
            state = com.hikari.app.ui.components.keptListState("extRepoGroups"),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(
                // Clear of the floating taskbar (0 when there is no bar).
                bottom = LocalTaskbarInset.current + 36.dp,
            )
        ) {
            item {
                ExtThemedCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Column {
                        SourceActionRow(
                            icon = Icons.Filled.ContentCopy,
                            title = tr("Clone site"),
                            subtitle = tr("Moved domain? Your clones live here"),
                            onClick = onCloneSite
                        )
                    }
                }
            }
            repoGroup(
                title = cs3GroupTitle,
                groupRepos = repos.filter { it.kind == RepoKind.CS3 },
                pluginsByRepo = pluginsByRepo,
                repoState = repoState,
                onAdd = onAddRepo,
                onOpenRepo = onOpenRepo,
                onRefreshRepo = onRefreshRepo,
                onRemoveRepo = onRemoveRepo,
                tv = tvGroups,
            )
            repoGroup(
                title = hikiGroupTitle,
                groupRepos = repos.filter { it.kind == RepoKind.HIKARI },
                pluginsByRepo = pluginsByRepo,
                repoState = repoState,
                onAdd = onAddHikiRepo,
                onOpenRepo = onOpenRepo,
                onRefreshRepo = onRefreshRepo,
                onRemoveRepo = onRemoveRepo,
                tv = tvGroups,
            )
            repoGroup(
                title = nuvioGroupTitle,
                groupRepos = repos.filter { it.kind == RepoKind.NUVIO },
                pluginsByRepo = pluginsByRepo,
                repoState = repoState,
                onAdd = onAddNuvioRepo,
                onOpenRepo = onOpenRepo,
                onRefreshRepo = onRefreshRepo,
                onRemoveRepo = onRemoveRepo,
                tv = tvGroups,
            )
            repoGroup(
                title = skyGroupTitle,
                groupRepos = repos.filter { it.kind == RepoKind.SKYSTREAM },
                pluginsByRepo = pluginsByRepo,
                repoState = repoState,
                onAdd = onAddSkyStreamRepo,
                onOpenRepo = onOpenRepo,
                onRefreshRepo = onRefreshRepo,
                onRemoveRepo = onRemoveRepo,
                tv = tvGroups,
            )
            repoGroup(
                title = aniyomiGroupTitle,
                groupRepos = repos.filter { it.kind == RepoKind.ANIYOMI },
                pluginsByRepo = pluginsByRepo,
                repoState = repoState,
                onAdd = onAddAniyomiRepo,
                onOpenRepo = onOpenRepo,
                onRefreshRepo = onRefreshRepo,
                onRemoveRepo = onRemoveRepo,
                tv = tvGroups,
            )
            repoGroup(
                title = vegaGroupTitle,
                groupRepos = repos.filter { it.kind == RepoKind.VEGA },
                pluginsByRepo = pluginsByRepo,
                repoState = repoState,
                onAdd = onAddVegaRepo,
                onOpenRepo = onOpenRepo,
                onRefreshRepo = onRefreshRepo,
                onRemoveRepo = onRemoveRepo,
                tv = tvGroups,
            )
            repoGroup(
                title = zangetsuGroupTitle,
                groupRepos = repos.filter { it.kind == RepoKind.ZANGETSU },
                pluginsByRepo = pluginsByRepo,
                repoState = repoState,
                onAdd = onAddZangetsuRepo,
                onOpenRepo = onOpenRepo,
                onRefreshRepo = onRefreshRepo,
                onRemoveRepo = onRemoveRepo,
                tv = tvGroups,
            )
            repoGroup(
                title = lnreaderGroupTitle,
                groupRepos = repos.filter { it.kind == RepoKind.LNREADER },
                pluginsByRepo = pluginsByRepo,
                repoState = repoState,
                onAdd = onAddLnReaderRepo,
                onOpenRepo = onOpenRepo,
                onRefreshRepo = onRefreshRepo,
                onRemoveRepo = onRemoveRepo,
                tv = tvGroups,
            )
            repoGroup(
                title = soraGroupTitle,
                groupRepos = repos.filter { it.kind == RepoKind.SORA },
                pluginsByRepo = pluginsByRepo,
                repoState = repoState,
                onAdd = onAddSoraRepo,
                onOpenRepo = onOpenRepo,
                onRefreshRepo = onRefreshRepo,
                onRemoveRepo = onRemoveRepo,
                tv = tvGroups,
            )
            repoGroup(
                title = anymexGroupTitle,
                groupRepos = repos.filter { it.kind == RepoKind.ANYMEX },
                pluginsByRepo = pluginsByRepo,
                repoState = repoState,
                onAdd = onAddAnymexRepo,
                onOpenRepo = onOpenRepo,
                onRefreshRepo = onRefreshRepo,
                onRemoveRepo = onRemoveRepo,
                tv = tvGroups,
            )
            item {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        tr("STREMIO ADDONS"),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.2.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onAddStremio) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(tr("Add"))
                    }
                }
            }
            val stremioProviders = providers.filter { it.config.type == ProviderType.STREMIO }
            if (stremioProviders.isEmpty()) {
                item {
                    Text(
                        tr("No Stremio addons yet"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
                    )
                }
            }
            // Keys are namespaced per block ("addon-", "inst-", "repo-", …), not
            // the bare provider id: ONE lazy list here holds the Stremio addons
            // section AND the installed-extensions section, and a Stremio addon
            // legitimately appears in both — so a bare id as a key was used
            // twice in the same list, which Compose refuses to draw ("Key
            // \"stremio|1930041237\" was already used", the crash in the log,
            // thrown from a row's own Button while measuring). Two blocks in one
            // LazyColumn must never share a key space; the search list has
            // always prefixed its keys this way ("inst-", "plug-", "pending-").
            items(stremioProviders.distinctBy { it.config.id }, key = { "addon-" + it.config.id }) { p ->
                com.hikari.app.ui.premium.PremiumItem {
                ProviderCard(
                    p = p,
                    onVerify = rememberVerifyAction(p),
                    status = null,
                    onToggle = { enabled -> onToggleProvider(p.config.id, enabled) },
                    onDelete = { onDeleteProvider(p.config.id) },
                    onSettings = { onOpenSettings(p) }
                )
                }  // PremiumItem
            }
            item {
                val missingHere = installedPacks.count { rec -> rec.members.any { isMissingFile(it) } }
                RepairSectionHeader(
                    title = "Installed extensions",
                    missingCount = missingHere,
                    onRepairAll = onRepairAllMissing,
                )
            }
        if (!tvInstalled) {
            item {
                GlassSearchField(
                    value = extFilter,
                    onValueChange = { extFilter = it },
                    placeholder = tr("Search installed extensions…"),
                    height = 48.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }
        }
            val filteredProviders = providers.filter {
                extFilter.isBlank() || it.config.name.contains(extFilter, ignoreCase = true)
            }
            if (filteredProviders.isEmpty()) {
                item {
                    EmptyState(
                        title = if (providers.isEmpty()) "No extensions yet" else "No matches",
                        subtitle = if (providers.isEmpty())
                            "Add a CloudStream repo, a Stremio addon, a universal scraper, a .cs3 plugin, or a .hiki extension."
                        else
                            "No installed extension matches \"$extFilter\".",
                        actionLabel = null,
                        action = null
                    )
                }
            }
            items(installedPacks, key = { "inst-" + it.key }) { pack ->
                com.hikari.app.ui.premium.PremiumItem {
                ProviderRecordRow(
                    pack = pack,
                    statusFor = { p -> pluginStatus(p) },
                    onToggleProvider = onToggleProvider,
                    onDeleteProvider = onDeleteProvider,
                    settingsFor = { p ->
                        when {
                            p.config.type == ProviderType.IPTV -> { { onOpenSettings(p) } }
                            hasSettingsScreen(p, cs3SettingsIds) -> { { onOpenSettings(p) } }
                            else -> null
                        }
                    },
                    reinstallFor = reinstallFor,
                )
                }  // PremiumItem
            }
        }
    }
}

private fun LazyListScope.repoPairItems(
    keyPrefix: String,
    tv: Boolean,
    repos: List<Cs3Repo>,
    pluginsByRepo: Map<String, List<Cs3RepoPlugin>>,
    repoState: Map<String, RepoLoadState>,
    onOpenRepo: (Cs3Repo) -> Unit,
    onRefreshRepo: (Cs3Repo) -> Unit,
    onRemoveRepo: (String) -> Unit,
) {
    if (!tv) {
        items(repos, key = { "repo-" + it.url }) { repo ->
            com.hikari.app.ui.premium.PremiumItem {
            RepoCard(
                repo = repo,
                pluginCount = (pluginsByRepo[repo.url] ?: emptyList()).size,
                state = repoState[repo.url],
                onClick = { onOpenRepo(repo) },
                onRefresh = { onRefreshRepo(repo) },
                onRemoveRepo = { onRemoveRepo(repo.url) }
            )
            }  // PremiumItem
        }
        return
    }
    // 3 compact repo cards per row on TV so 6–9 repo folders fit on screen at once.
    repos.chunked(3).forEachIndexed { gi, rowRepos ->
        item(key = keyPrefix + "-" + gi + "-" + rowRepos.joinToString("|") { it.url }) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                rowRepos.forEach { repo ->
                    Box(Modifier.weight(1f)) {
                        RepoCard(
                            repo = repo,
                            pluginCount = (pluginsByRepo[repo.url] ?: emptyList()).size,
                            state = repoState[repo.url],
                            onClick = { onOpenRepo(repo) },
                            onRefresh = { onRefreshRepo(repo) },
                            onRemoveRepo = { onRemoveRepo(repo.url) }
                        )
                    }
                }
                repeat((3 - rowRepos.size).coerceAtLeast(0)) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

private fun LazyListScope.repoGroup(
    title: String,
    groupRepos: List<Cs3Repo>,
    pluginsByRepo: Map<String, List<Cs3RepoPlugin>>,
    repoState: Map<String, RepoLoadState>,
    onAdd: () -> Unit,
    onOpenRepo: (Cs3Repo) -> Unit,
    onRefreshRepo: (Cs3Repo) -> Unit,
    onRemoveRepo: (String) -> Unit,
    /** The reference 2-per-row grid instead of phone rows. Passed in (rather
     *  than read here) because a LazyListScope cannot call TvMode itself. */
    tv: Boolean = false,
) {
    item {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                title.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.2.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onAdd) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(tr("Add"))
            }
        }
    }
    if (groupRepos.isEmpty()) {
        item {
            Text(
                I18n.t("No %s repos yet").replace("%s", title),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
            )
        }
    }
    repoPairItems(
        keyPrefix = "repogroup-" + title,
        tv = tv,
        repos = groupRepos,
        pluginsByRepo = pluginsByRepo,
        repoState = repoState,
        onOpenRepo = onOpenRepo,
        onRefreshRepo = onRefreshRepo,
        onRemoveRepo = onRemoveRepo,
    )
}

@Composable
private fun AddRepoButton(label: String, onClick: () -> Unit) {
    if ((isPremiumUi() || com.hikari.app.ui.theme.isExpressiveUi()) && !com.hikari.app.tv.TvMode.current()) {
        PremiumActionPill(
            label = label,
            icon = Icons.Filled.Add,
            onClick = onClick,
            primary = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    // The dock's page inset includes its transparent outer
                    // padding. Let the button sit in that spare strip, just
                    // above the visible capsule, instead of floating high.
                    top = 6.dp,
                    bottom = LocalTaskbarInset.current + 14.dp,
                ),
            contentPadding = PaddingValues(vertical = 12.dp),
        )
        return
    }
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = 12.dp + LocalTaskbarInset.current,
            )
            .height(52.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Icon(Icons.Filled.Add, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text(label, style = MaterialTheme.typography.titleSmall)
    }
}

@Composable
private fun AllReposView(
    repos: List<Cs3Repo>,
    pluginsByRepo: Map<String, List<Cs3RepoPlugin>>,
    repoState: Map<String, RepoLoadState>,
    busy: Boolean,
    busyMsg: String,
    successMsg: String?,
    errorMsg: String?,
    /** True while a bulk install/update runs, and true again while it is
     *  finishing the extension it is on (see [ExtensionsViewModel.stopBulkInstall]). */
    installRunning: Boolean = false,
    installStopping: Boolean = false,
    onStopInstall: () -> Unit = {},
    onBack: () -> Unit,
    onOpenRepo: (Cs3Repo) -> Unit,
    onAddRepo: () -> Unit,
    onRemoveRepo: (String) -> Unit,
    onRefreshRepo: (Cs3Repo) -> Unit,
) {
    val backFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        if (!com.hikari.app.tv.TvMode.isTv) return@LaunchedEffect
        runCatching { kotlinx.coroutines.delay(120) }
        runCatching { backFocus.requestFocus() }
    }

    Column(Modifier.fillMaxSize()) {
        if ((isPremiumUi() || com.hikari.app.ui.theme.isExpressiveUi()) && !com.hikari.app.tv.TvMode.current()) {
            PremiumSubPageHeader(
                title = tr("All installed repos"),
                subtitle = I18n.t(if (repos.size == 1) "%s repo added" else "%s repos added").replace("%s", repos.size.toString()),
                badge = "${repos.size}",
                onBack = onBack,
            )
        } else {
        if (com.hikari.app.tv.TvMode.current()) {
            com.hikari.app.tv.TvObsidianBannerHeader(
                eyebrow = "",
                title = tr("All sources"),
                subtitle = "${repos.size} ${tr("Repos")} · ${pluginsByRepo.values.sumOf { it.size }} ${tr("Extensions")}",
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 0.dp),
                actions = {
                    com.hikari.app.tv.TvObsidianActionButton(
                        text = tr("Add repo"),
                        icon = Icons.Filled.Add,
                        onClick = onAddRepo,
                        primary = true,
                    )
                    com.hikari.app.tv.TvObsidianActionButton(
                        text = tr("Back"),
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        onClick = onBack,
                        modifier = Modifier.focusRequester(backFocus),
                    )
                },
            )
        } else {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(
                    start = 4.dp,
                    end = 16.dp,
                    top = 4.dp,
                    bottom = 4.dp
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .focusRequester(backFocus)
                    .size(40.dp)
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = tr("Back"),
                    modifier = Modifier.size(24.dp)
                )
            }
            Column(Modifier.weight(1f)) {
                Text(tr("All installed repos"), style = MaterialTheme.typography.titleMedium)
                Text(
                    I18n.t(if (repos.size == 1) "%s repo added" else "%s repos added").replace("%s", repos.size.toString()),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        HorizontalDivider()
        }
        }
        if (!com.hikari.app.tv.TvMode.current()) {
            val extStripCfg by com.hikari.app.customization.HikariCustomStore.config.collectAsState()
            ExtSubPageStyleStrip(extStripCfg.extensionsUiTemplate, tr("All installed repos"), "${repos.size}")
        }
        if (busy) {
            LinearProgressIndicator(Modifier.fillMaxWidth())
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    busyMsg,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f)
                )
                if (installRunning) {
                    Spacer(Modifier.width(12.dp))
                    OutlinedButton(onClick = onStopInstall, enabled = !installStopping) {
                        Text(if (installStopping) tr("Stopping…") else tr("Stop"))
                    }
                }
            }
        }
        successMsg?.let { msg ->
            Text(
                msg,
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }
        errorMsg?.let { msg ->
            Text(
                msg,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }
        // TV pairs the repo cards two-per-row (see repoPairItems); hoisted
        // here because the LazyColumn below cannot call TvMode itself.
        val tvAllRepos = com.hikari.app.tv.TvMode.current()
        LazyColumn(
            // Installed-repos position held across visits (see ScrollKeeper).
            state = com.hikari.app.ui.components.keptListState("extReposInstalled"),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(
                // Premium: the pinned Add-repo bar already clears the floating
                // taskbar, so padding here would leave a dead gap. The normal
                // UI keeps its original inset.
                bottom = if ((isPremiumUi() || com.hikari.app.ui.theme.isExpressiveUi()) && !tvAllRepos) 8.dp else LocalTaskbarInset.current + 36.dp,
            )
        ) {
            if (repos.isEmpty()) {
                item {
                    EmptyState(
                        title = tr("No repos added yet"),
                        subtitle = tr("Tap \"Add repo\" below to add a CloudStream, Hikari or Nuvio repo."),
                        actionLabel = null,
                        action = null
                    )
                }
            }
            repoPairItems(
                keyPrefix = "allrepos",
                tv = tvAllRepos,
                repos = repos,
                pluginsByRepo = pluginsByRepo,
                repoState = repoState,
                onOpenRepo = onOpenRepo,
                onRefreshRepo = onRefreshRepo,
                onRemoveRepo = onRemoveRepo,
            )
        }
        if (!tvAllRepos) {
            AddRepoButton(label = tr("Add repo"), onClick = onAddRepo)
        }
    }
}

@Composable
private fun InstalledExtensionsView(
    providers: List<ContentProvider>,
    busy: Boolean,
    busyMsg: String,
    successMsg: String?,
    errorMsg: String?,
    outdatedUrls: Set<String> = emptySet(),
    onUpdateProvider: (ContentProvider) -> Unit = {},
    /** A bulk install/update started elsewhere is still running — see the
     *  Stop button below (and [ExtensionsViewModel.stopBulkInstall]). */
    installRunning: Boolean = false,
    installStopping: Boolean = false,
    onStopInstall: () -> Unit = {},
    onBack: () -> Unit,
    onToggleProvider: (String, Boolean) -> Unit,
    onDeleteProvider: (String) -> Unit,
    /** The gear. Resolved by the screen that owns the dialogs (see the main
     *  Extensions screen's `openProviderSettings`), so one place decides what
     *  "settings" means for every engine. */
    onOpenSettings: (ContentProvider) -> Unit = {},
    /** Re-installs one missing-file extension (repair). Null hides the button. */
    reinstallFor: ((ContentProvider) -> Unit)? = null,
    /** Repairs every missing-file extension at once. Null hides the button. */
    onRepairAllMissing: (() -> Unit)? = null,
    /** Opens the Clone-site picker (see ClonePickScreen). */
    onCloneSite: () -> Unit = {},
    testStatus: Map<String, ProviderTest> = emptyMap(),
    onTest: (String) -> Unit = {},
) {
    val backFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        if (!com.hikari.app.tv.TvMode.isTv) return@LaunchedEffect
        runCatching { kotlinx.coroutines.delay(120) }
        runCatching { backFocus.requestFocus() }
    }

    val tvInstalled = com.hikari.app.tv.TvMode.current()
    var extFilter by remember { mutableStateOf("") }
    val packs = remember(providers, extFilter) {
        ProviderPacks.rows(
            if (extFilter.isBlank()) providers
            else providers.filter { it.config.name.contains(extFilter, ignoreCase = true) },
        )
    }
    Column(Modifier.fillMaxSize()) {
        if ((isPremiumUi() || com.hikari.app.ui.theme.isExpressiveUi()) && !tvInstalled) {
            val missingHere = providers.count { isMissingFile(it) }
            PremiumSubPageHeader(
                title = tr("Installed extensions"),
                subtitle = I18n.t(if (providers.size == 1) "%s extension installed" else "%s extensions installed").replace("%s", providers.size.toString()),
                onBack = onBack,
                trailing = {
                    if (onRepairAllMissing != null && missingHere > 0) {
                        PremiumIconPill(
                            icon = Icons.Filled.Download,
                            contentDescription = tr("Repair all"),
                            onClick = onRepairAllMissing,
                            highlighted = true,
                            size = 38.dp,
                        )
                    }
                    PremiumIconPill(
                        icon = Icons.Filled.ContentCopy,
                        contentDescription = tr("Clone site"),
                        onClick = onCloneSite,
                        size = 38.dp,
                    )
                },
            )
        } else if (tvInstalled) {
            val missingHere = providers.count { isMissingFile(it) }
            // Compact single-line TV toolbar (~40dp) replacing header + full-width search bar.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    onClick = onBack,
                    shape = RoundedCornerShape(999.dp),
                    color = com.hikari.app.tv.TvObsidian.SurfaceElevated,
                    border = BorderStroke(1.dp, com.hikari.app.tv.TvObsidian.GlassEdgeStrong),
                    modifier = Modifier
                        .size(34.dp)
                        .focusRequester(backFocus)
                        .tvObsidianFocus(corner = 999.dp, scaleOnFocus = 1.06f)
                        .tvPress(previewPass = true, onClick = onBack),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = tr("Back"),
                            tint = com.hikari.app.tv.TvObsidian.TextPrimary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                Text(
                    tr("Installed extensions"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = com.hikari.app.tv.TvObsidian.TextPrimary,
                    maxLines = 1,
                )
                Text(
                    "${providers.size}" + (if (missingHere > 0) " · $missingHere ${tr("Missing")}" else ""),
                    style = MaterialTheme.typography.labelSmall,
                    color = com.hikari.app.tv.TvObsidian.TextMuted,
                    maxLines = 1,
                )
                GlassSearchField(
                    value = extFilter,
                    onValueChange = { extFilter = it },
                    placeholder = tr("Search installed…"),
                    height = 34.dp,
                    modifier = Modifier.weight(1f),
                )
                if (onRepairAllMissing != null && missingHere > 0) {
                    Surface(
                        onClick = onRepairAllMissing,
                        shape = RoundedCornerShape(999.dp),
                        color = com.hikari.app.tv.TvObsidian.Accent,
                        border = BorderStroke(1.dp, com.hikari.app.tv.TvObsidian.AccentGlow),
                        modifier = Modifier
                            .height(34.dp)
                            .tvObsidianFocus(corner = 999.dp, scaleOnFocus = 1.05f)
                            .tvPress(onClick = onRepairAllMissing),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                Icons.Filled.Download,
                                contentDescription = tr("Repair all"),
                                tint = com.hikari.app.tv.TvObsidian.OnAccent,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                tr("Repair all"),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = com.hikari.app.tv.TvObsidian.OnAccent,
                                maxLines = 1,
                            )
                        }
                    }
                }
                Surface(
                    onClick = onCloneSite,
                    shape = RoundedCornerShape(999.dp),
                    color = com.hikari.app.tv.TvObsidian.SurfaceElevated,
                    border = BorderStroke(1.dp, com.hikari.app.tv.TvObsidian.GlassEdgeStrong),
                    modifier = Modifier
                        .height(34.dp)
                        .tvObsidianFocus(corner = 999.dp, scaleOnFocus = 1.05f)
                        .tvPress(onClick = onCloneSite),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            Icons.Filled.ContentCopy,
                            contentDescription = tr("Clone site"),
                            tint = com.hikari.app.tv.TvObsidian.TextPrimary,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            tr("Clone site"),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = com.hikari.app.tv.TvObsidian.TextPrimary,
                            maxLines = 1,
                        )
                    }
                }
            }
        } else {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, end = 16.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.focusRequester(backFocus)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("Back"))
            }
            Column(Modifier.weight(1f)) {
                Text(tr("Installed extensions"), style = MaterialTheme.typography.titleMedium)
                Text(
                    I18n.t(if (providers.size == 1) "%s extension installed" else "%s extensions installed").replace("%s", providers.size.toString()),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            val missingHere = providers.count { isMissingFile(it) }
            if (onRepairAllMissing != null && missingHere > 0) {
                TextButton(onClick = onRepairAllMissing) {
                    Icon(
                        Icons.Filled.Download,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(tr("Repair all"))
                }
            }
            TextButton(onClick = onCloneSite) {
                Icon(
                    Icons.Filled.ContentCopy,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text(tr("Clone site"))
            }
        }
        HorizontalDivider()
        }
        if (!com.hikari.app.tv.TvMode.current()) {
            val extStripCfg by com.hikari.app.customization.HikariCustomStore.config.collectAsState()
            ExtSubPageStyleStrip(extStripCfg.extensionsUiTemplate, tr("Installed extensions"), "${providers.size}")
        }
        if (busy) {
            LinearProgressIndicator(Modifier.fillMaxWidth())
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    busyMsg,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f)
                )
                if (installRunning) {
                    Spacer(Modifier.width(12.dp))
                    OutlinedButton(onClick = onStopInstall, enabled = !installStopping) {
                        Text(if (installStopping) tr("Stopping…") else tr("Stop"))
                    }
                }
            }
        }
        successMsg?.let { msg ->
            Text(
                msg,
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }
        errorMsg?.let { msg ->
            Text(
                msg,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }
        LazyColumn(
            // Installed-extensions position held per filter (see ScrollKeeper).
            state = com.hikari.app.ui.components.keptListState("extInstalled:$extFilter"),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(
                // Clear of the floating taskbar (0 when there is no bar).
                bottom = LocalTaskbarInset.current + 36.dp,
            )
        ) {
        if (!tvInstalled) {
            item {
                GlassSearchField(
                    value = extFilter,
                    onValueChange = { extFilter = it },
                    placeholder = tr("Search installed extensions…"),
                    height = 48.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }
        }
            val filteredProviders = providers.filter {
                extFilter.isBlank() || it.config.name.contains(extFilter, ignoreCase = true)
            }
            if (filteredProviders.isEmpty()) {
                item {
                    EmptyState(
                        title = if (providers.isEmpty()) "No extensions yet" else "No matches",
                        subtitle = if (providers.isEmpty())
                            "Add a CloudStream repo, a Stremio addon, a universal scraper, a .cs3 plugin, or a .hiki extension."
                        else
                            "No installed extension matches \"$extFilter\".",
                        actionLabel = null,
                        action = null
                    )
                }
            }
            items(packs, key = { "inst-" + it.key }) { pack ->
                com.hikari.app.ui.premium.PremiumItem {
                ProviderRecordRow(
                    pack = pack,
                    statusFor = { p -> pluginStatus(p) },
                    onToggleProvider = onToggleProvider,
                    onDeleteProvider = onDeleteProvider,
                    settingsFor = { p -> { onOpenSettings(p) } },
                    updateFlag = { p ->
                        providerSource(p)?.let { SourceUrls.anyKeyIn(it, outdatedUrls) } == true
                    },
                    onUpdateProvider = { p -> onUpdateProvider(p) },
                    testFor = { p -> testStatus["inst::" + p.config.id] },
                    onTest = { p -> onTest(p.config.id) },
                    reinstallFor = reinstallFor,
                )
                }  // PremiumItem
            }
        }
    }
}

@Composable
private fun PremiumExtStatChip(label: String, color: Color) {
    val isExpr = com.hikari.app.ui.theme.isExpressiveUi()
    val chipBgMod = if (isExpr) {
        Modifier.background(color.copy(alpha = 0.14f))
    } else {
        val pal = rememberPremiumPalette()
        Modifier
            .background(pal.pillBg)
            .border(0.8.dp, pal.pillBorder, RoundedCornerShape(50))
    }
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .then(chipBgMod)
            .padding(horizontal = 9.dp, vertical = 3.dp),
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = color,
            maxLines = 1,
        )
    }
}

@Composable
private fun PremiumExtQuickTile(
    icon: ImageVector,
    title: String,
    badge: String,
    brandKey: String,
    index: Int,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    if (com.hikari.app.ui.theme.isExpressiveUi()) {
        Column(
            modifier = modifier
                .clip(RoundedCornerShape(24.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .clickable(onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 12.dp),
        ) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                SettingsThemeTile(icon, brandKey, 36.dp)
                Box(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                ) {
                    Text(
                        badge,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        return
    }
    val pal = rememberPremiumPalette()
    PremiumBentoCard(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        modifier = modifier.premiumStagger(index, 28),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
        ) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                SettingsThemeTile(icon, brandKey, 34.dp)
                Box(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(pal.accentStart.copy(alpha = 0.14f))
                        .padding(horizontal = 7.dp, vertical = 2.dp),
                ) {
                    Text(
                        badge,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = pal.accentStart,
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun PremiumExtEngineTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    brandKey: String,
    index: Int,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    if (com.hikari.app.ui.theme.isExpressiveUi()) {
        Row(
            modifier = modifier
                .clip(RoundedCornerShape(24.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .clickable(onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SettingsThemeTile(icon, brandKey, 40.dp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        return
    }
    PremiumBentoCard(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        modifier = modifier.premiumStagger(index, 24),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SettingsThemeTile(icon, brandKey, 38.dp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}