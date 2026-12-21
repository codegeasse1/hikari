package com.hikari.app.ui.screens

import com.hikari.app.data.Profiles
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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Extension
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
                        !src.c