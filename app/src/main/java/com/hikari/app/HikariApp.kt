package com.hikari.app

import android.app.Activity
import android.app.Application
import android.app.Application.ActivityLifecycleCallbacks
import android.os.Bundle
import android.content.Context
import coil.Coil
import coil.ImageLoader
import com.hikari.app.data.AppStore
import com.hikari.app.data.Cs3Repo
import com.hikari.app.data.Logs
import com.hikari.app.data.ProviderConfig
import com.hikari.app.data.ProviderType
import com.hikari.app.data.RedirectAllow
import com.hikari.app.data.RepoKind
import com.hikari.app.net.DohDns
import com.hikari.app.net.Http
import com.hikari.app.net.NetTuning
import com.hikari.app.net.ExtensionVerifyGuard
import com.hikari.app.net.SlowNetTip
import com.hikari.app.providers.ProviderManager
import com.lagradost.api.setContext
import com.lagradost.cloudstream3.MainAPI
import com.lagradost.cloudstream3.SettingsJson
import com.lagradost.nicehttp.Requests
import com.lagradost.nicehttp.ignoreAllSSLErrors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.protobuf.ProtoBuf
import okhttp3.ConnectionPool
import okhttp3.Dispatcher
import okhttp3.OkHttpClient
import okhttp3.Response
import org.conscrypt.Conscrypt
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.TypeReference
import java.io.File
import java.security.Security
import java.util.concurrent.TimeUnit

class HikariApp : Application() {

    companion object {
        lateinit var instance: HikariApp
            private set

        private const val STARTUP_STORE_READ_MS = 250L

        /** Stack trace of the last uncaught crash (shown as a one-shot Home
         *  warning — see [crashNoticeShown]). */
        @Volatile
        var lastCrash: String? = null
            private set

        @Volatile
        var crashNoticeShown: Boolean = false
            private set

        /** Fingerprint of the crash currently in [lastCrash]. */
        @Volatile
        private var crashFp: Int = 0

        @Volatile
        var mainActivity: MainActivity? = null

        /** Incremented whenever the app returns to the foreground after being backgrounded,
         *  so active screens (like MangaReaderScreen) can re-bind stalled/errored holders. */
        val resumeSignal = MutableStateFlow(0L)

        /** Synchronous mirror of `store.fullscreenOffFlow()` so screens never flicker
         *  the system bars for one frame while DataStore emits its stored value. */
        @Volatile
        var fullscreenOffCached: Boolean = false

        @Volatile
        private var coilConnectionPool: ConnectionPool? = null

        fun evictCoilConnections() {
            runCatching { coilConnectionPool?.evictAll() }
        }

        private val DEFAULT_EXTENSION_REPOS = listOf(
            Cs3Repo(
                url = "https://raw.githubusercontent.com/codegeasse1/hikari-extensions/builds/repo.json",
                name = "Hikari Extensions",
                description = "Official .hiki extensions for Hikari.",
                kind = RepoKind.HIKARI,
            ),
            Cs3Repo(
                url = "https://raw.githubusercontent.com/codegeasse1/codegeasse-cloudstream-repos/builds/repo.json",
                name = "Codegeasse Repo",
                description = "Anime4i CloudStream extensions",
                kind = RepoKind.CS3,
            ),
        )

        /** Community CloudStream extensions (first-run default AND backfilled for
         *  existing installs via [seedCs3Repo], which is one-way: a user who
         *  removes it keeps it removed). */
        private val ERROR_REPO = Cs3Repo(
            url = "https://raw.githubusercontent.com/error-898-15/errorrepo/main/repo.json",
            name = "Error Repo",
            description = "Community CloudStream extensions",
            kind = RepoKind.CS3,
        )
    }

    lateinit var store: AppStore
        private set
    lateinit var providers: ProviderManager
        private set

    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    var elementBlocks: List<String> = emptyList()

    /** Bumped by the WebView's "Go to app home" menu item; AppRoot watches this
     *  and switches to the app's own Home tab (so the button leaves the site
     *  view instead of reloading the website's home page). */
    val homeTabRequest = MutableStateFlow(0)

    /** A repo link handed in from a browser ("Open with → Hikari"); AppRoot
     *  watches this and switches to the Extensions tab, whose screen installs
     *  it into the section it belongs to and opens that repo's folder. Null
     *  when there is none pending — the Extensions screen consumes it. */
    val repoLinkRequest = MutableStateFlow<String?>(null)

    /** Bumped by [onContentLanguageChanged] whenever the language TMDB titles
     *  and overviews are fetched in changes. Screens that hold localized
     *  content watch this and rebuild (see HomeViewModel). */
    val contentLanguageRevision = MutableStateFlow(0L)

    /** The TMDB language tag last handed to the resolver — null until the first
     *  one, so the app's own launch value can be told apart from a real change
     *  (and a change can be spotted even after the Activity was recreated for an
     *  app-language switch, when nothing else would survive to compare with). */
    @Volatile
    private var appliedContentLanguage: String? = null

    fun applyContentLanguage(tag: String) {
        val previous = appliedContentLanguage
        appliedContentLanguage = tag
        com.hikari.app.nuvio.TmdbResolver.contentLanguage = tag
        if (previous != null && previous != tag) onContentLanguageChanged()
    }

    fun onContentLanguageChanged() {
        runCatching { com.hikari.app.data.TmdbSources.clearLocalizedNames() }
        runCatching { com.hikari.app.data.SearchResultsCache.clear() }
        // Localized titles/overviews/episode names live in the meta + episode
        // caches too: without this a language switch keeps serving rows
        // localized under the old language until their TTL expires.
        runCatching { com.hikari.app.data.MetaCache.bumpSourcesEpoch() }
        contentLanguageRevision.value = contentLanguageRevision.value + 1L
    }

    fun syncTvDeviceFlag() {
        com.hikari.app.data.PerfMode.setTvDevice(com.hikari.app.tv.TvMode.deviceIsTelevision)
    }

    private suspend fun syncTvPerformance(store: com.hikari.app.data.AppStore) {
        if (runCatching { store.tvPerfChosen() }.getOrDefault(false)) return
        val want = com.hikari.app.tv.TvMode.isTv
        if (runCatching { store.tvPerf() }.getOrDefault(false) == want) return
        runCatching {
            store.setTvPerf(want)
            Logs.log(
                "App",
                "performance mode " + (if (want) "on" else "off") +
                    " — the " + (if (want) "TV" else "phone") + " layout is active",
            )
        }
    }

    private suspend fun syncTvEnhance(store: com.hikari.app.data.AppStore) {
        if (!com.hikari.app.tv.TvMode.isTv) return
        // Unreadable flag reads as "the user chose": never override a choice we
        // cannot see, on a guess.
        if (runCatching { store.enhanceChosen() }.getOrDefault(true)) return
        val natural = com.hikari.app.player.EnhancePreset.DEFAULT.key
        if (runCatching { store.enhancePreset() }.getOrDefault(natural) == natural) return
        runCatching {
            store.setEnhancePreset(natural)
            Logs.log(
                "App",
                "video enhance reset to $natural — the TV layout does not keep a " +
                    "per-frame colour pass on, see syncTvEnhance",
            )
        }
    }

    override fun startActivity(intent: android.content.Intent) {
        if (com.hikari.app.net.ExtensionUiGuardMixins.startAllowed(intent)) super.startActivity(intent)
    }

    override fun startActivity(intent: android.content.Intent, options: android.os.Bundle?) {
        if (com.hikari.app.net.ExtensionUiGuardMixins.startAllowed(intent, options)) {
            super.startActivity(intent, options)
        }
    }

    override fun onCreate() {
        super.onCreate()
        // The offline-voice helper process (NeuralTtsService, Dub audio) needs none of the app start-up.
        if (runCatching { java.io.File("/proc/self/cmdline").readText().trim('\u0000').endsWith(":neuraltts") }.getOrDefault(false)) return
        instance = this
        runCatching { okhttp3.OkHttp.initialize(this) }
        // CloudStream parity: NewPipe-powered plugins need a downloader
        // from process start, not only after music plays (see Cs3NewPipe).
        runCatching { com.hikari.app.cs3.Cs3NewPipe.initIfNeeded() }
        // Diagnostics first: everything after this point is logged, and the
        // crash handler below needs the log directory to already exist.
        Logs.init(this)
        Logs.log("App", "onCreate · version ${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE}) sha ${BuildConfig.GIT_SHA}")
        logPreviousExitInfo()
        installCrashHandler()
        watchForTheUserClosingTheApp()
        startHeapWatcher()
        // Which kind of device this is — a phone/tablet or a television — asked
        // here, before anything can draw. ONE APK runs on both, and the answer
        // decides the whole layout (see com.hikari.app.tv.TvMode); it is asked
        // again in MainActivity, because a few boxes only settle their UI mode
        // after the application object exists.
        runCatching { com.hikari.app.tv.TvMode.detect(this) }
        syncTvDeviceFlag()
        runCatching { dev.mihon.injekt.patchInjekt() }
            .onFailure {
                Logs.logError(
                    "Injekt",
                    "patchInjekt() failed — extensions will use Injekt's own registrar",
                    it,
                )
            }
        ensureAniyomiInjekt()
        initCloudStream(this)
        store = AppStore(this)
        // Warm Server Time caches asynchronously so sync timeout lookups in
        // PlayerActivity and ContentRepository have the user's exact limits on frame 1.
        appScope.launch(Dispatchers.IO) {
            runCatching { store.serverTimeoutAll() }
            runCatching { store.serverTimeouts() }
            runCatching { store.mpvStartTimeout() }
        }
        val startupAt = System.currentTimeMillis()
        runCatching {
            val tag = kotlinx.coroutines.runBlocking {
                kotlinx.coroutines.withTimeoutOrNull(STARTUP_STORE_READ_MS) { store.language() }
            }
            if (tag == null) {
                Logs.log(
                    "App",
                    "the settings store did not answer within ${STARTUP_STORE_READ_MS}ms — " +
                        "starting with the default language (see Store lines above for why)",
                )
            } else {
                if (tag.isNotBlank()) {
                    com.hikari.app.ui.LanguageManager.apply(tag)
                }
                val effective = com.hikari.app.ui.LanguageManager.effectiveTag(tag)
                com.hikari.app.i18n.I18n.setCurrent(
                    com.hikari.app.i18n.I18n.mapFor(this@HikariApp, effective),
                    effective,
                )
            }
        }
        runCatching {
            kotlinx.coroutines.runBlocking {
                kotlinx.coroutines.withTimeoutOrNull(STARTUP_STORE_READ_MS) { store.migrateToExpressiveDarkOnce() }
            }
        }
        Logs.log("App", "store restored in ${System.currentTimeMillis() - startupAt}ms")
        // Butter: if the store was wedged and the fast synchronous read above
        // fell back to defaults, apply the real language when it arrives
        // (I18n is observable, so texts follow without a restart).
        appScope.launch {
            val lateTag = runCatching { store.language() }.getOrNull()
            if (!lateTag.isNullOrBlank()) {
                runCatching {
                    com.hikari.app.ui.LanguageManager.apply(lateTag)
                    val effective = com.hikari.app.ui.LanguageManager.effectiveTag(lateTag)
                    com.hikari.app.i18n.I18n.setCurrent(
                        com.hikari.app.i18n.I18n.mapFor(this@HikariApp, effective),
                        effective,
                    )
                }
            }
        }
        Logs.log("Memory", com.hikari.app.data.MemoryReport.device(this))
        providers = ProviderManager(store, this)
        appScope.launch {
            runCatching { com.hikari.app.data.Profiles.load(this@HikariApp) }
                .onFailure { Logs.log("Profiles", "could not read the profile registry: ${it.message}") }
        }
        appScope.launch {
            runCatching {
                ExtensionVerifyGuard.apply(this@HikariApp, store.extensionVerifyWebview())
            }
        }
        appScope.launch {
            runCatching {
                val mode = store.tvMode()
                com.hikari.app.tv.TvMode.setOverride(mode)
                if (!store.tvSeeded()) {
                    if (com.hikari.app.tv.TvMode.isTv) {
                        store.setPosterEffects(emptySet())
                        store.setPosterBlur(0)
                        // No effect over the loading card here either — the
                        // quietest card for the weakest chip (the default is
                        // NONE anyway; written out so a box that already had an
                        // effect is brought in line with the phone default).
                        store.setLoadingEffects(emptySet())
                        store.setUiScaleEnabled(true)
                        store.setUiScale(110)
                        store.setTvPerf(true)
                        store.setTvDetailBig(true)
                        Logs.log(
                            "App",
                            "television detected (${com.hikari.app.tv.TvMode.describe(this@HikariApp)})" +
                                " — applied the TV defaults: no poster effects, 110% UI scale",
                        )
                    } else {
                        Logs.log(
                            "App",
                            "phone/tablet detected (${com.hikari.app.tv.TvMode.describe(this@HikariApp)})",
                        )
                    }
                    store.setTvSeeded(true)
                }
                if (com.hikari.app.tv.TvMode.isTv &&
                    runCatching { !store.tvDetailBigChosen() }.getOrDefault(false)
                ) {
                    runCatching { store.setTvDetailBig(true) }
                }
                // New player defaults: migrate only the old untouched defaults.
                // Explicit user choices are preserved across the update.
                if (!store.playerUiDefaultsSeeded()) {
                    runCatching {
                        if (store.playerSkin() == com.hikari.app.player.PlayerSkins.MINIMAL) {
                            store.setPlayerSkin(com.hikari.app.player.PlayerSkins.TV)
                        }
                        if (!store.playerIconOnly()) {
                            store.setPlayerIconOnly(true)
                        }
                        if (!store.playerTvPanels()) {
                            store.setPlayerTvPanels(true)
                        }
                        // 24dp remains the historical default; do not overwrite a
                        // different value because that means the user chose it.
                        store.setPlayerUiDefaultsSeeded(true)
                    }
                }
                // Hikari Player launch: one-time move from the old defaults
                // (TV/Minimal) to Hikari Player. Explicit Cinema/Neon/Default
                // choices are preserved; anyone can switch back in Settings.
                if (!store.playerHikariDefaultsSeeded()) {
                    runCatching {
                        val cur = store.playerSkin()
                        if (cur == com.hikari.app.player.PlayerSkins.TV ||
                            cur == com.hikari.app.player.PlayerSkins.MINIMAL
                        ) {
                            store.setPlayerSkin(com.hikari.app.player.PlayerSkins.TESTING)
                        }
                        store.setPlayerHikariDefaultsSeeded(true)
                    }
                }
                // 0.12.155: Discovery rows go OFF for everyone on update —
                // even users who had them ON. Runs once; later choices stick.
                if (!store.discoveryRowsReset155()) {
                    runCatching {
                        store.setDiscoveryRows(false)
                        store.setDiscoveryRowsReset155(true)
                    }
                }
                // 0.12.156: featured banner goes to Immersive 2 for everyone
                // on update — even users on other styles. Runs once; they can
                // pick another style afterwards, fresh installs start here.
                if (!store.heroStyleSeeded156()) {
                    runCatching {
                        store.setHeroStyle(com.hikari.app.ui.components.HeroStyles.IMMERSIVE2)
                        store.setHeroStyleSeeded156(true)
                    }
                }
                // 0.12.157: player goes to Hikari Player for everyone on
                // update — even users on other skins. Runs once; they can
                // pick another skin afterwards in Settings → Player.
                if (!store.hikariPlayerForced157()) {
                    runCatching {
                        store.setPlayerSkin(com.hikari.app.player.PlayerSkins.TESTING)
                        store.setHikariPlayerForced157(true)
                    }
                }
                // 0.12.183: forced defaults for everyone on update — even
                // installs that chose otherwise. Runs once; every choice
                // stays user-changeable afterwards, and fresh installs
                // start on the same defaults (see AppStore defaults).
                if (!store.defaultsForced183()) {
                    runCatching {
                        com.hikari.app.ui.premium.PremiumUi.setEnabled(this@HikariApp, true)
                        store.setStreamingRow(false)
                        store.setAppAccent(com.hikari.app.ui.theme.HikariAccent.SPECTRUM.key)
                        store.setHeroStyle(com.hikari.app.ui.components.HeroStyles.CAROUSEL)
                        store.setCs3RecommendationsSource("both")
                        store.setDetailHeroStyle(com.hikari.app.ui.screens.DetailHeroStyles.SIDE)
                        store.setDefaultsForced183(true)
                    }
                }
                // 0.12.184: app auto-update defaults ON once on upgrade;
                // never force extension auto-updates back ON over a user's OFF choice.
                if (!store.defaultsForced184()) {
                    runCatching {
                        store.setAppAutoUpdate(true)
                        store.setDefaultsForced184(true)
                    }
                }
                // One-time curated defaults matching the attached Studio Hub screenshots.
                // Preserves every unseen setting (including unseen manga reader toggles).
                if (!store.defaultsForcedStudioPreset1()) {
                    runCatching {
                        store.setHeroStyle(com.hikari.app.ui.components.HeroStyles.SPOTLIGHT)
                        store.setHeroScale(100)
                        com.hikari.app.ui.HeaderPrefs.setHeightPercent(100)
                        store.setHeroOverview(true)
                        store.setHeroRating(true)
                        store.setHeroMeta(true)
                        store.setEpisodeViewMode(0)
                        store.setEpisodeRangeStyle(1)
                        store.setTabLabels(false)
                        store.setServerLayout(com.hikari.app.player.ServerLayouts.HORIZONTAL)
                        com.hikari.app.player.ServerLayouts.setCurrent(com.hikari.app.player.ServerLayouts.HORIZONTAL)
                        store.setServerScreenStyle(com.hikari.app.player.ServerScreenStyles.SPLIT_CONSOLE)
                        com.hikari.app.player.ServerScreenStyles.setCurrent(com.hikari.app.player.ServerScreenStyles.SPLIT_CONSOLE)
                        store.setAskServerOnPlay(true)
                        store.setPlayWaitServers(false)
                        store.setPlayScopeAsk(true)
                        store.setCs3RecommendationsSource("plugin")
                        val existingReader = com.hikari.app.reader.ReaderSettings.fromJson(
                            store.mangaReaderSettingsJsonFlow().first(),
                        )
                        val updatedReader = existingReader.copy(
                            mode = com.hikari.app.reader.ReaderMode.WEBTOON,
                            bg = com.hikari.app.reader.ReaderBg.PURE_BLACK,
                            fit = com.hikari.app.reader.ReaderFit.FIT_WIDTH,
                            orientation = com.hikari.app.reader.ReaderOrientation.AUTO,
                            webtoonSidePadding = 0,
                            keepScreenOn = true,
                            showPageNumber = false,
                            cropBorders = false,
                            doubleTapZoom = false,
                            pinchToZoom = false,
                            tapToChangePages = false,
                            grayscale = false,
                            invertedColors = false,
                            showReadingHud = false,
                            showClockAndBattery = true,
                            autoScroll = false,
                        )
                        store.setMangaReaderSettingsJson(updatedReader.toJson().toString())
                        com.hikari.app.customization.HIKARI_LAUNCHER_ICONS
                            .firstOrNull { it.id == "sakura" }
                            ?.let { com.hikari.app.customization.HikariCustomStore.switchLauncherIcon(this@HikariApp, it) }
                        store.setDefaultsForcedStudioPreset1(true)
                    }
                }
                syncTvPerformance(store)
                syncTvEnhance(store)
                store.tvModeFlow().distinctUntilChanged().collect { current ->
                    com.hikari.app.tv.TvMode.setOverride(current)
                    syncTvPerformance(store)
                    syncTvEnhance(store)
                }
            }
        }
        // "Your connection looks slow?" tip: measures in the background while a
        // play is starting and only speaks up with real evidence (see SlowNetTip).
        SlowNetTip.init(this)
        // Mirror the persisted slow-connection toggle into NetTuning (read
        // synchronously by the search/probe timeouts) and keep it in sync.
        appScope.launch {
            store.slowConnectionFlow().collect { NetTuning.setSlowConnection(it) }
        }
        // Same for DNS mode: the resolver (Settings → Network and Internet) is
        // read synchronously by DohDns on every lookup.
        appScope.launch {
            store.dnsProviderFlow().collect { NetTuning.setDnsProvider(it) }
        }
        appScope.launch {
            store.customDnsFlow().collect { NetTuning.setCustomDns(it) }
        }
        appScope.launch {
            store.perfModeFlow().collect { mode ->
                com.hikari.app.data.PerfMode.set(mode, com.hikari.app.data.PerfMode.tvOn)
            }
        }
        appScope.launch {
            store.tvPerfFlow().collect { on ->
                com.hikari.app.data.PerfMode.set(com.hikari.app.data.PerfMode.on, on)
            }
        }
        appScope.launch {
            com.hikari.app.data.SearchScope.allExtensions = store.searchAllExtensions()
            store.searchAllExtensionsFlow().collect {
                com.hikari.app.data.SearchScope.allExtensions = it
            }
        }
        appScope.launch {
            runCatching { com.hikari.app.data.SearchScope.engineFamilies = store.engineFamilies() }
            store.engineFamiliesFlow().collect {
                com.hikari.app.data.SearchScope.engineFamilies = it
            }
        }
        appScope.launch {
            com.hikari.app.data.SearchScope.exceptions =
                runCatching { store.activeSearchExceptionsFlow().first() }.getOrDefault(emptySet())
            store.activeSearchExceptionsFlow().collect {
                com.hikari.app.data.SearchScope.exceptions = it
            }
        }
        appScope.launch {
            runCatching { com.hikari.app.data.SearchScope.searchNuvioIds = store.searchNuvioIds() }
            store.searchNuvioIdsFlow().collect {
                com.hikari.app.data.SearchScope.searchNuvioIds = it
            }
        }
        appScope.launch {
            runCatching { com.hikari.app.data.SearchScope.searchStremioIds = store.searchStremioIds() }
            store.searchStremioIdsFlow().collect {
                com.hikari.app.data.SearchScope.searchStremioIds = it
            }
        }
        appScope.launch {
            runCatching { com.hikari.app.data.SearchScope.searchFamilyIds = store.searchFamilyIds() }
            store.searchFamilyIdsFlow().collect {
                com.hikari.app.data.SearchScope.searchFamilyIds = it
            }
        }
        appScope.launch {
            runCatching { com.hikari.app.data.SearchScope.trackerSearchAll = store.trackerServerSearchAll() }
            store.trackerServerSearchAllFlow().collect {
                com.hikari.app.data.SearchScope.trackerSearchAll = it
            }
        }
        appScope.launch {
            runCatching { com.hikari.app.data.SearchScope.trackerFamilies = store.trackerEngineFamilies() }
            store.trackerEngineFamiliesFlow().collect {
                com.hikari.app.data.SearchScope.trackerFamilies = it
            }
        }
        appScope.launch {
            runCatching { com.hikari.app.data.SearchScope.trackerProviders = store.trackerProviderIds() }
            store.trackerProviderIdsFlow().collect {
                com.hikari.app.data.SearchScope.trackerProviders = it
            }
        }
        appScope.launch {
            store.playerSkinFlow().collect { com.hikari.app.player.PlayerSkins.setCurrent(it) }
        }
        appScope.launch {
            store.serverLayoutFlow().collect { com.hikari.app.player.ServerLayouts.setCurrent(it) }
        }
        appScope.launch {
            store.serverScreenStyleFlow().collect { com.hikari.app.player.ServerScreenStyles.setCurrent(it) }
        }
        appScope.launch {
            runCatching { com.hikari.app.data.NsfwGate.setEnabled(store.nsfwEnabled()) }
            store.nsfwEnabledFlow().collect { on ->
                val changed = on != com.hikari.app.data.NsfwGate.enabled
                com.hikari.app.data.NsfwGate.setEnabled(on)
                if (changed) runCatching { providers.refresh() }
                if (!on) {
                    val learned = runCatching { providers.learnAdultFlags() }.getOrDefault(false)
                    if (learned) runCatching { providers.refresh() }
                }
            }
        }
        appScope.launch {
            runCatching { store.webviewRedirectAllow() }
            store.webviewRedirectAllowFlow().collect { RedirectAllow.set(it) }
        }
        Http.init()
        setupImageLoader()
        CoroutineScope(Dispatchers.IO).launch {
            runCatching { elementBlocks = store.elementBlocks() }
            runCatching { com.hikari.app.player.PlayerSkins.setCurrent(store.playerSkin()) }
            // Sources sheet layout: seed the synchronous mirror too, so a
            // sheet opened immediately after launch gets the stored layout.
            runCatching { com.hikari.app.player.ServerLayouts.setCurrent(store.serverLayout()) }
            runCatching { com.hikari.app.player.ServerScreenStyles.setCurrent(store.serverScreenStyle()) }
            // Registering extractor aliases initializes the jar's full extractor
            // registry — do it off the main thread.
            com.hikari.app.cs3.HikariExtractorRegistry.register()
            // WebView UA override state (Settings) — loaded once, kept current
            // by the settings card.
            runCatching {
                webViewUseDefaultUa = store.webviewUseDefaultUa()
                webViewCustomUa = store.webviewCustomUa()
            }
            // (The bundled yt-dlp "universal extractor" used to be warmed up
            // here. It was removed in 0.9.1 — see the CHANGELOG — so there is
            // no CPython runtime to start, and the app opens slightly faster.)
            // The bundled "demo" Hikari extension used to be registered here on
            // first run (YTS, id "hiki|yts"). It shipped with no catalogue at
            // all — tapping it showed nothing to browse — so it was dropped in
            // 0.10.49 together with its provider class (see the CHANGELOG). An
            // install that already has the row gets it swept once here; the
            // sweep is marked done so it never runs again.
            runCatching {
                if (!store.ytsCleaned()) {
                    runCatching { store.removeProvider("hiki|yts") }
                    store.markYtsCleaned()
                }
            }
            runCatching {
                com.hikari.app.nuvio.NuvioPluginManager.seedDefaults(this@HikariApp, store)
                com.hikari.app.nuvio.NuvioPluginManager.removeFormerlySeededProviders(this@HikariApp)
            }
            runCatching {
                com.hikari.app.skystream.SkyStreamPluginManager.seedDefaults(this@HikariApp, store)
            }
            runCatching {
                com.hikari.app.providers.vega.VegaPluginManager.seedDefaults(this@HikariApp, store)
                com.hikari.app.zangetsu.ZangetsuPluginManager.seedDefaults(this@HikariApp, store)
                com.hikari.app.sora.SoraPluginManager.seedDefaults(this@HikariApp, store)
                com.hikari.app.anymex.AnymexPluginManager.seedDefaults(this@HikariApp, store)
                com.hikari.app.lnreader.LnReaderPluginManager.seedDefaults(this@HikariApp, store)
            }
            runCatching {
                com.hikari.app.aniyomi.AniyomiExtensionManager.seedDefaults(this@HikariApp, store)
            }
            runCatching {
                com.hikari.app.manga.MangaExtensionManager.seedDefaults(this@HikariApp, store)
                // 0.11.69 auto-seeded 1200+ Kotatsu rows and lagged the manga
                // tab into crashes — pruned once here; sources now install
                // one-by-one from Extensions → Kotatsu repos.
                com.hikari.app.kotatsu.KotatsuRegistry.pruneSeeded(store)
                com.hikari.app.kotatsu.KotatsuRegistry.seedDefaults(store)
            }
            runCatching {
                if (!store.seededRepos()) {
                    for (r in DEFAULT_EXTENSION_REPOS) store.addCs3Repo(r)
                    store.addCs3Repo(ERROR_REPO)
                    store.markReposSeeded()
                }
            }
            // Backfill for installs seeded before the Error repo existed.
            runCatching { store.seedCs3Repo(ERROR_REPO) }
            // First run only: install the one Stremio addon that needs nothing
            // configured — SubDL's subtitle addon — so the player's "Load from
            // internet" has somewhere to look on an install the user has not set
            // anything up on yet. Guarded by its own one-way flag (a user who
            // removes it keeps it removed), and skipped entirely when the addon
            // is already installed under ANY spelling: the id is derived from
            // the addon's base URL, so "https://api3.subdl.com",
            // "…/manifest.json" and "…/" are one row (see
            // StremioAddon.providerIdFor).
            runCatching {
                if (!store.stremioAddonSeeded()) {
                    val url = com.hikari.app.providers.StremioAddon.DEFAULT_ADDON_URL
                    val id = com.hikari.app.providers.StremioAddon.providerIdFor(url)
                    val present = store.providers().any { p ->
                        p.type == com.hikari.app.data.ProviderType.STREMIO &&
                            com.hikari.app.providers.StremioAddon.providerIdFor(p.url) == id
                    }
                    if (!present) {
                        store.addProvider(
                            com.hikari.app.data.ProviderConfig(
                                id = id,
                                name = "SubDL",
                                type = com.hikari.app.data.ProviderType.STREMIO,
                                url = url,
                            )
                        )
                    }
                    store.markStremioAddonSeeded()
                }
            }
            runCatching { store.dedupeStoredRepos() }
            runCatching {
                com.hikari.app.nuvio.NuvioPluginManager.applyPatchesToInstalled(this@HikariApp)
            }
            providers.refresh()
            Logs.log("Providers", "refreshed: ${providers.configCount()} installed")
            appScope.launch {
                var lastLogged = 0
                providers.providers.collect { list ->
                    val total = providers.configCount()
                    // The warmer now publishes in chunks. Log only when the
                    // count really moved by a chunk or the list is complete;
                    // one line per provider was 951 lines at startup.
                    if (list.size >= total || list.size - lastLogged >= 32) {
                        lastLogged = list.size
                        val enabled = list.count { it.config.enabled }
                        Logs.log(
                            "Providers",
                            "provider list: ${list.size}/$total installed, $enabled enabled (" +
                                com.hikari.app.data.ContentRepository.providerCounts(
                                    list.filter { it.config.enabled },
                                ) + ")",
                        )
                    }
                }
            }
            // The active profile's snapshot must never predate an install:
            // re-save it (debounced) whenever the provider list moves, so a
            // later switch-away, data-clear or restore cannot vaporize
            // extensions installed since the snapshot was taken (see
            // Profiles.saveActive). Skips the initial emission; later ones are
            // real changes.
            appScope.launch {
                var saveJob: kotlinx.coroutines.Job? = null
                var first = true
                providers.providers.collect {
                    if (first) {
                        first = false
                        return@collect
                    }
                    saveJob?.cancel()
                    saveJob = appScope.launch {
                        kotlinx.coroutines.delay(10_000L)
                        runCatching {
                            com.hikari.app.data.Profiles.saveActive(this@HikariApp)
                        }
                    }
                }
            }
            // CloudStream and Aniyomi providers now load lazily on demand (catalog/search/detail/play)
            // instead of warming all ~240+ DexClassLoaders on every startup.
            runCatching {
                if (com.hikari.app.cs3.Cs3ProviderSync.reconcile(this@HikariApp, store)) {
                    Logs.log("Providers", "CS3 sync changed the provider list — refreshing")
                    providers.refresh()
                }
            }
            // Silent CloudStream plugin auto-update (at most once a day): the
            // CloudStream app refreshes its extensions from the plugin repos on
            // its own, while Hikari's installed copies stayed stale until the
            // user tapped Update — every site rebuild arrived as a separate
            // "not playing" report. Same manifest-hash comparison as the Update
            // buttons, headless and bounded; reconciles + refreshes when files
            // actually moved. CS3-only.
            runCatching {
                if (!com.hikari.app.cs3.AutoUpdateExtensions.allowed(this@HikariApp, store)) {
                    return@runCatching
                }
                val updated = com.hikari.app.cs3.Cs3AutoUpdate.runIfDue(this@HikariApp, store)
                if (updated > 0) {
                    Logs.log("Providers", "CS3 auto-update replaced $updated plugin file(s) — reconciling")
                    com.hikari.app.cs3.Cs3ProviderSync.reconcile(this@HikariApp, store)
                    providers.refresh()
                }
            }
            // Silent Nuvio scraper auto-update (at most once a day): the same
            // staleness story as CloudStream — NuvioMobile refreshes its
            // providers from the repos on its own, while Hikari's installed
            // copies stayed frozen at install time, so every site rebuild
            // arrived as another "server failed in Hikari" report. Same
            // manifest comparison as the Update buttons, headless and bounded;
            // a swapped file takes effect on the next provider call (scrapers
            // are read per call), so only a refresh is needed. NUVIO-only.
            runCatching {
                if (!com.hikari.app.cs3.AutoUpdateExtensions.allowed(this@HikariApp, store)) {
                    return@runCatching
                }
                val updated = com.hikari.app.nuvio.NuvioAutoUpdate.runIfDue(this@HikariApp, store)
                if (updated > 0) {
                    Logs.log("Providers", "Nuvio auto-update replaced $updated scraper file(s) — refreshing")
                    providers.refresh()
                }
            }
            runCatching {
                if (com.hikari.app.aniyomi.AniyomiProviderSync.reconcile(this@HikariApp, store)) {
                    Logs.log("Providers", "Aniyomi sync changed the provider list — refreshing")
                    providers.refresh()
                }
            }
            // Silent Aniyomi/Mihon extension auto-update, behind the same
            // Settings → Sources & Extensions switch as CS3/Nuvio. The
            // installer validates and rolls back, so a bad repo publish cannot
            // remove a working extension.
            runCatching {
                if (!com.hikari.app.cs3.AutoUpdateExtensions.allowed(this@HikariApp, store)) {
                    return@runCatching
                }
                val updated = com.hikari.app.aniyomi.AniyomiAutoUpdate.runIfDue(this@HikariApp, store)
                if (updated > 0) {
                    Logs.log("Providers", "Aniyomi auto-update replaced $updated extension(s) — refreshing")
                    com.hikari.app.aniyomi.AniyomiProviderSync.reconcile(this@HikariApp, store)
                    providers.refresh()
                }
            }
            runCatching {
                if (!com.hikari.app.cs3.AutoUpdateExtensions.allowed(this@HikariApp, store)) {
                    return@runCatching
                }
                val seaUpdated = com.hikari.app.providers.seanime.SeanimeParser.autoUpdateIfDue(this@HikariApp, store)
                if (seaUpdated > 0) {
                    Logs.log("Providers", "Seanime auto-update replaced $seaUpdated extension(s) — refreshing")
                    providers.refresh()
                }
            }
            // Scheduled self-update of the app itself (once a day, Wi-Fi-only
            // when asked): download the APK and open the system installer.
            runCatching {
                com.hikari.app.net.AppAutoUpdate.runIfDue(this@HikariApp, store)
            }
            runCatching {
                if (com.hikari.app.manga.MangaExtensionManager.backfillLangs(this@HikariApp, store)) {
                    Logs.log("Providers", "Manga language backfill filled blank rows — refreshing")
                    providers.refresh()
                }
            }
            runCatching {
                val pruned = com.hikari.app.manga.MangaExtensionManager.pruneDeadFiles(this@HikariApp)
                if (pruned > 0) {
                    Logs.log("Providers", "pruned $pruned dead manga/anime row(s) — refreshing")
                    providers.refresh()
                }
            }
            // SkyStream bundles (one JS, many feeds) installed before feed
            // rows existed expand into one row per feed here, once.
            runCatching {
                if (com.hikari.app.skystream.SkyStreamPluginManager.reconcileBundles(this@HikariApp, store)) {
                    Logs.log("Providers", "SkyStream sync expanded bundle feeds — refreshing")
                    providers.refresh()
                }
            }
            // Aniyomi extensions also instantiate lazily on first catalog/search/detail/play tap.
            // Per-extension auto-translate config + persisted translation cache.
            runCatching { com.hikari.app.data.Translator.init(store) }
            runCatching {
                // Downgrade guard first: an icon picked on a newer build may be
                // gone here — without this the launcher entry vanishes after a
                // downgrade. Heals the component states, then the stored mirror.
                com.hikari.app.ui.AppIconManager.reconcileOnStart(this@HikariApp)
                val want = com.hikari.app.ui.AppIconManager
                    .resolveAvailable(this@HikariApp, store.appIcon())
                if (want != store.appIcon()) store.setAppIcon(want)
                com.hikari.app.ui.AppIconManager.ensureApplied(this@HikariApp, want)
            }
            Logs.log(
                "App",
                "blur support: " + if (android.os.Build.VERSION.SDK_INT >= 31) {
                    "yes (API ${android.os.Build.VERSION.SDK_INT})"
                } else {
                    "no (API ${android.os.Build.VERSION.SDK_INT} — the poster halo is drawn " +
                        "from the artwork pixels instead of Modifier.blur)"
                },
            )
            Logs.log(
                "App",
                "startup complete (${providers.configCount()} providers) in " +
                    "${System.currentTimeMillis() - startupAt}ms",
            )
        }
    }

    private fun heapPressure(): Boolean {
        val rt = Runtime.getRuntime()
        return rt.totalMemory() - rt.freeMemory() > rt.maxMemory() * memHardRatio
    }

    /** Early warning below the hard line: stills and other small fry go,
     *  the full poster cache stays. */
    private fun heapSoftPressure(): Boolean {
        val rt = Runtime.getRuntime()
        return rt.totalMemory() - rt.freeMemory() > rt.maxMemory() * memSoftRatio
    }

    /** Pressure points as fractions of THIS device's heap budget — a low-RAM
     *  box cleans earlier, a flagship later; no fixed MB number anywhere. */
    private val memTiers: Pair<Float, Float> by lazy {
        val low = runCatching {
            (getSystemService(Context.ACTIVITY_SERVICE) as? android.app.ActivityManager)
                ?.isLowRamDevice
        }.getOrDefault(false) == true
        // soft = cheap caches go; hard = everything re-fetchable goes (the
        // 70% line asked for); emergency (see heapEmergency) also cuts network.
        if (low) 0.55f to 0.65f else 0.60f to 0.70f
    }

    /** Last line before the runtime gives up: in-flight probes are cancelled too. */
    private fun heapEmergency(): Boolean {
        val rt = Runtime.getRuntime()
        return rt.totalMemory() - rt.freeMemory() > rt.maxMemory() * (memHardRatio + 0.08f)
    }

    private fun heapRatio(): Float {
        val rt = Runtime.getRuntime()
        return (rt.totalMemory() - rt.freeMemory()).toFloat() / rt.maxMemory().toFloat()
    }

    @Volatile
    private var lastReliefAt = 0L

    /** Everything re-fetchable the app holds in RAM. Disk copies are untouched,
     *  so the cost is a re-read on the next visit, not a lost page. */
    private fun dropMemoryCaches(deep: Boolean) {
        // Shallow relief trims the image cache to half instead of clearing
        // it: a full clear makes every visible poster re-decode on the next
        // scroll (the post-playback scroll lag), while half still frees
        // real pressure. Only the deep/hard path empties everything.
        runCatching {
            val cache = coil.Coil.imageLoader(this).memoryCache
            if (deep) {
                cache?.clear()
            } else {
                cache?.trimMemory(android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW)
            }
        }
        runCatching {
            if (deep) com.hikari.app.ui.PosterLoader.clearTransient()
            else com.hikari.app.ui.PosterLoader.clearMemory()
        }
        runCatching { com.hikari.app.data.ContentRepository.trimMemory(deep) }
        runCatching { com.hikari.app.cs3.Cs3MainApiProvider.trimMemory(deep) }
        runCatching { com.hikari.app.data.MetaCache.clearMemory() }
        runCatching { com.hikari.app.data.DetailSnapshotCache.clearMemory() }
        runCatching { com.hikari.app.data.AioMetadata.clearMemory() }
        runCatching { com.hikari.app.data.HikariMetaHub.clearMemory() }
        runCatching { com.hikari.app.data.AnimeMetadataRepository.clearMemory() }
        runCatching { com.hikari.app.data.DonghuaDetails.clearMemory() }
        runCatching { com.hikari.app.data.AnimeCast.clearMemory() }
        runCatching { com.hikari.app.data.TmdbMeta.clearMemory() }
        runCatching { com.hikari.app.data.MangaMetadataRepository.clearMemory() }
        runCatching { com.hikari.app.data.TrackerAnimeResolver.clearMemory() }
        runCatching { com.hikari.app.data.TrackerLibraryRepository.clearMemory() }
        runCatching { com.hikari.app.data.AnimeReleaseCalendarRepository.clearMemory() }
        runCatching { com.hikari.app.data.TmdbScreenshots.clearMemory() }
        runCatching { com.hikari.app.manga.MangaFireV2Client.clearMemory() }
        runCatching { com.hikari.app.nuvio.EpisodeTitles.clearMemory() }
        runCatching { com.hikari.app.providers.IptvProvider.clearMemory() }
        runCatching { com.hikari.app.net.HikariTrailerStreamResolver.clearMemory() }
        runCatching { com.hikari.app.providers.UniversalScraper.trimMemory(deep) }
        runCatching { com.hikari.app.sora.SoraProvider.trimMemory() }
        runCatching { com.hikari.app.zangetsu.ZangetsuProvider.trimMemory() }
        runCatching { com.hikari.app.providers.vega.VegaProvider.trimMemory() }
        runCatching { com.hikari.app.providers.StremioAddon.trimMemory() }
        runCatching { com.hikari.app.aniyomi.AniyomiProvider.trimMemory(deep) }
        runCatching { com.hikari.app.data.ReleaseCalendarRepository.clearMemory() }
        runCatching { com.hikari.app.nuvio.BangumiMeta.clearMemory() }
        runCatching { com.hikari.app.nuvio.TmdbResolver.clearMemory() }
        if (deep) {
            runCatching { com.hikari.app.nuvio.NuvioRuntime.clearMemory() }
            runCatching { com.hikari.app.lnreader.LnReaderRuntime.clearMemory() }
            runCatching { com.hikari.app.providers.vega.VegaRuntime.clearMemory() }
            runCatching { com.hikari.app.cs3.PlayableResolver.clearCache() }
            runCatching { com.hikari.app.cs3.UniversalExtractor.clearCache() }
            runCatching { com.hikari.app.data.Ratings.clearMemory() }
            runCatching { com.hikari.app.net.StreamProbe.trimMemory() }
        }
        runCatching { com.hikari.app.telegram.Td.dropMediaIndexes() }
        if (deep) runCatching { com.hikari.app.ui.screens.trimHomeFeedCache() }
    }
    private val memSoftRatio: Float get() = memTiers.first
    private val memHardRatio: Float get() = memTiers.second

    /** Activities between onStart and onStop (see the lifecycle callbacks):
     *  the heap watcher only ticks while something of ours is on screen. */
    private val foregroundActivities = java.util.concurrent.atomic.AtomicInteger(0)

    /** True while at least one Activity of ours is started on screen. */
    fun hasForegroundActivity(): Boolean = foregroundActivities.get() > 0

    /** Foreground heap watch: between the system's own trim callbacks, poll
     *  the ratio every 20s and clean in tiers — stills first, the full image
     *  cache at the hard line. Two Runtime reads per tick; nothing else. */
    private fun startHeapWatcher() {
        appScope.launch {
            while (isActive) {
                // The old fixed 20s tick was slower than the heap can fill:
                // the crash log shows 371MB → 485MB inside one tick. Poll
                // fast once the heap is warm, slowly while it is cool.
                val ratio = runCatching { heapRatio() }.getOrDefault(0f)
                delay(
                    when {
                        ratio >= memSoftRatio -> 1_500L
                        ratio >= memSoftRatio - 0.10f -> 4_000L
                        else -> 10_000L
                    }
                )
                if (foregroundActivities.get() <= 0) continue
                runCatching {
                    if (heapPressure()) relieveHeapPressure("watch")
                    else if (heapSoftPressure()) softRelieve("watch")
                }
            }
        }
    }

    /** Soft cleanup: drop decoded still frames only (see PosterLoader), no
     *  full clear, no GC nudge. No-op without soft pressure. */
    fun softRelieve(caller: String) {
        if (!heapSoftPressure()) return
        runCatching { com.hikari.app.ui.PosterLoader.clearMemory() }
        runCatching { com.hikari.app.data.ContentRepository.trimMemory(false) }
        runCatching { com.hikari.app.data.MetaCache.clearMemory() }
        runCatching {
            Logs.log("Memory", "heap soft ($caller) · ${com.hikari.app.data.MemoryReport.short()} → dropped stills + memo caches")
        }
    }

    /** Drop the re-fetchable image caches when the heap is nearly full (see
     *  [heapPressure]). Posters and stills decode again on scroll; a dead
     *  process loses the page. No-op without pressure. */
    fun relieveHeapPressure(caller: String) {
        if (!heapPressure()) return
        val emergency = heapEmergency()
        // Several call sites can fire at once (resume + detail + watcher):
        // one full clean per 2.5s is enough, unless the heap is nearly gone.
        val now = android.os.SystemClock.elapsedRealtime()
        if (!emergency && now - lastReliefAt < 2_500L) return
        lastReliefAt = now
        val before = runCatching { com.hikari.app.data.MemoryReport.short() }.getOrNull().orEmpty()
        dropMemoryCaches(deep = true)
        runCatching { com.hikari.app.net.Http.evictIdleConnections() }
        if (emergency) {
            runCatching { com.hikari.app.net.StreamProbe.cancelInFlight() }
            runCatching { com.hikari.app.data.ContentRepository.cancelAllSearches() }
        }
        // A nudge, not the fix: the caches above are the memory given back.
        System.gc()
        runCatching {
            val after = com.hikari.app.data.MemoryReport.short()
            Logs.log(
                "Memory",
                "heap pressure ($caller${if (emergency) ", EMERGENCY" else ""}) · $before → $after · dropped all re-fetchable caches",
            )
        }
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        val pressured = heapPressure()
        val isUiHidden = level == android.content.ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN
        val isRunningLow = level == android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW ||
            level == android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL
        val isSevereBg = level >= android.content.ComponentCallbacks2.TRIM_MEMORY_MODERATE
        if ((isUiHidden || (!isRunningLow && !isSevereBg)) && !pressured) return
        // Read BEFORE anything is dropped: the number that matters is what the
        // process held when the device decided it was tight.
        val held = com.hikari.app.data.MemoryReport.short()
        // On a TELEVISION the caches ARE worth dropping — see
        // [com.hikari.app.data.PerfMode.tvDevice]. An evicted poster costs a
        // decode on the next scroll; a killed process costs the user the page
        // they were on, and the native QuickJS engines a detail load is waiting
        // on are exactly what a 1-1.5GB box runs out of room for.
        //
        // Handing back the poster cache is the largest thing the app can give
        // away WITHOUT touching work in flight, so on a television it goes. Off
        // one this stays a pure log line: the cache there is bounded, the device
        // has the memory, and re-decoding a screenful of posters after every
        // trim would be its own bug.
        // OOM guard: probes hold the largest transient buffers (okio segments
        // over HTTP/2). On pressure, unblock their sockets first — withTimeout
        // alone cannot interrupt a parked read; cancelling the Calls can.
        val onTv = com.hikari.app.data.PerfMode.tvDevice
        val critical = level == android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL ||
            level >= android.content.ComponentCallbacks2.TRIM_MEMORY_COMPLETE
        // OOM guard: probes hold the largest transient buffers (okio segments
        // over HTTP/2). Only cancel in-flight probes and close ML Kit when the
        // heap is actually pressured or the OS signals a critical trim — a
        // background MODERATE trim with healthy heap keeps active work alive.
        if (critical || pressured) {
            runCatching { com.hikari.app.net.StreamProbe.cancelInFlight() }
            runCatching { com.hikari.app.data.Translator.closeMlKit() }
        }
        runCatching { com.hikari.app.net.Http.evictIdleConnections() }
        runCatching { com.hikari.app.reader.source.HikariPageSource.evictAllIdleConnections() }
        runCatching { com.hikari.app.reader.source.ExtensionCoverPool.evictAllIdleConnections() }
        runCatching { evictCoilConnections() }
        if (onTv || critical || pressured) {
            // TV already drops stills via the poster path; on a pressured
            // phone every re-fetchable cache goes, plus a GC nudge.
            dropMemoryCaches(deep = pressured || critical)
            if (pressured) System.gc()
        }
        runCatching {
            Logs.log(
                "Memory",
                "onTrimMemory(" + trimLevelName(level) + ") · " + held +
                    (if (onTv || critical || pressured) " → poster cache cleared" else ""),
            )
        }
    }

    private fun trimLevelName(level: Int): String = when (level) {
        android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_MODERATE -> "RUNNING_MODERATE"
        android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW -> "RUNNING_LOW"
        android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL -> "RUNNING_CRITICAL"
        android.content.ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN -> "UI_HIDDEN"
        android.content.ComponentCallbacks2.TRIM_MEMORY_BACKGROUND -> "BACKGROUND"
        android.content.ComponentCallbacks2.TRIM_MEMORY_MODERATE -> "MODERATE"
        android.content.ComponentCallbacks2.TRIM_MEMORY_COMPLETE -> "COMPLETE"
        else -> level.toString()
    }

    private fun watchForTheUserClosingTheApp() {
        registerActivityLifecycleCallbacks(object : ActivityLifecycleCallbacks {
            /** Activities between onStart and onStop — 0 means nothing of ours is
             *  on screen (backgrounded OR closing). */
            private var started = 0
            private var stoppedAtMs = 0L

            override fun onActivityStarted(activity: Activity) {
                val wasBg = started == 0 && stoppedAtMs > 0L
                val bgDurMs = if (wasBg) android.os.SystemClock.elapsedRealtime() - stoppedAtMs else 0L
                started++
                foregroundActivities.incrementAndGet()
                // An Activity is up: background work may hold the process again
                // (see BackgroundWork.reopen — closing the app latches it shut).
                com.hikari.app.work.BackgroundWork.reopen()
                if (wasBg) {
                    stoppedAtMs = 0L
                    // Short Home-button switches keep everything alive untouched.
                    // After >= 5s backgrounded, evict only idle pooled TCP sockets (never
                    // active downloads/requests); after >= 15s, also reset truly wedged
                    // manga page downloads and nudge visible holders to retry cleanly.
                    if (bgDurMs >= 5_000L) {
                        runCatching { com.hikari.app.net.Http.evictIdleConnections() }
                        runCatching { com.hikari.app.reader.source.HikariPageSource.evictAllIdleConnections() }
                        runCatching { com.hikari.app.reader.source.ExtensionCoverPool.evictAllIdleConnections() }
                        runCatching { evictCoilConnections() }
                    }
                    if (bgDurMs >= 15_000L) {
                        runCatching { com.hikari.app.reader.cache.WebtoonPageCache.cancelStuckInFlight(maxAgeMs = 15_000L) }
                        resumeSignal.value = resumeSignal.value + 1L
                        Logs.log("App", "resumed after ${bgDurMs / 1000}s in background — evicted stale pools & reset stuck page downloads")
                    }
                }
            }

            override fun onActivityStopped(activity: Activity) {
                started = (started - 1).coerceAtLeast(0)
                foregroundActivities.decrementAndGet()
                if (started == 0) {
                    stoppedAtMs = android.os.SystemClock.elapsedRealtime()
                }
            }

            override fun onActivityDestroyed(activity: Activity) {
                if (!activity.isFinishing) return
                if (started > 0) return
                com.hikari.app.work.BackgroundWork.cancelAll("the last screen was closed")
            }

            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {}
            override fun onActivityResumed(activity: Activity) {
                relieveHeapPressure("resume")
            }
            override fun onActivityPaused(activity: Activity) {}
            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {}
        })
    }

    @OptIn(ExperimentalSerializationApi::class)
    private fun registerAniyomiSingletons() {
        registerAniyomiSingleton("Application") { Injekt.addSingleton(Ref(Application::class.java), this) }
        registerAniyomiSingleton("Context") { Injekt.addSingleton(Ref(Context::class.java), this) }
        registerAniyomiSingleton("Json") {
            Injekt.addSingletonFactory(Ref(kotlinx.serialization.json.Json::class.java)) {
                kotlinx.serialization.json.Json {
                    ignoreUnknownKeys = true
                    explicitNulls = false
                }
            }
        }
        registerAniyomiSingleton("NetworkHelper") {
            Injekt.addSingletonFactory(Ref(eu.kanade.tachiyomi.network.NetworkHelper::class.java)) {
                eu.kanade.tachiyomi.network.NetworkHelper(this)
            }
        }
        registerAniyomiSingleton("NetworkPreferences") {
            Injekt.addSingletonFactory(Ref(eu.kanade.tachiyomi.network.NetworkPreferences::class.java)) {
                eu.kanade.tachiyomi.network.NetworkPreferences()
            }
        }
        registerAniyomiSingleton("JavaScriptEngine") {
            Injekt.addSingletonFactory(Ref(eu.kanade.tachiyomi.network.JavaScriptEngine::class.java)) {
                eu.kanade.tachiyomi.network.JavaScriptEngine(this)
            }
        }
        registerAniyomiSingleton("ProtoBuf") {
            Injekt.addSingletonFactory(Ref(ProtoBuf::class.java)) { ProtoBuf { } }
        }
    }

    private class Ref<T : Any>(private val cls: Class<T>) : TypeReference<T> {
        override val type: java.lang.reflect.Type get() = cls
    }

    /** One registration, logged if it fails — see [registerAniyomiSingletons]. */
    private inline fun registerAniyomiSingleton(what: String, register: () -> Unit) {
        runCatching(register).onFailure {
            Logs.logError(
                "Injekt",
                "could not register $what for the Aniyomi extensions — an extension " +
                    "that injects $what will fail to load",
                it,
            )
        }
    }

    /** The Injekt scope [registerAniyomiSingletons] last filled, so a scope that
     *  was replaced by somebody else can be noticed and re-primed. */
    @Volatile
    private var primedInjektScope: Any? = null

    fun ensureAniyomiInjekt() {
        val current: Any? = Injekt
        if (current === primedInjektScope) return
        runCatching { registerAniyomiSingletons() }
            .onSuccess { primedInjektScope = Injekt }
            .onFailure {
                Logs.logError(
                    "Injekt",
                    "could not register the Aniyomi singletons — an extension that asks " +
                        "Injekt for Application, Json, NetworkHelper, JavaScriptEngine or " +
                        "ProtoBuf will fail to load",
                    it,
                )
            }
    }

    private fun installCrashHandler() {
        runCatching {
            val text = Logs.crashText(this)
                ?: File(cacheDir, "crash.log").takeIf { it.exists() }?.readText()
            if (!text.isNullOrBlank()) {
                lastCrash = text.take(1600)
                crashFp = text.hashCode()
                // Announce a given crash once: the log stays in Settings → Logs
                // forever, so re-warning on every launch is pure nagging.
                crashNoticeShown = runCatching {
                    crashNoticeFpFile().takeIf { it.exists() }?.readText()?.trim() == crashFp.toString()
                }.getOrDefault(false)
            }
        }
        Thread.setDefaultUncaughtExceptionHandler { thread, t ->
            // The full report (with breadcrumbs) goes to filesDir/logs/crash.log
            // so Settings → Logs can share it; the banner only needs a preview.
            val trace = runCatching { Logs.recordCrash(thread.name, t) }.getOrElse {
                "${t.javaClass.simpleName}: ${t.message}\n" +
                    t.stackTrace.take(12).joinToString("\n") { "    at $it" }
            }
            lastCrash = trace.take(1600)
            runCatching { File(cacheDir, "crash.log").writeText(trace) }
            android.util.Log.e("HikariCrash", "Uncaught on ${thread.name}", t)
            val onMain = thread === android.os.Looper.getMainLooper().thread
            // An OutOfMemoryError means the heap is full RIGHT NOW: free every
            // re-fetchable cache and cut in-flight probes so the surviving
            // threads (and the next allocation) have room. Worker-thread OOMs
            // are not fatal to the process, so it keeps running.
            if (generateSequence(t) { it.cause }.take(6).any { it is OutOfMemoryError }) {
                runCatching { dropMemoryCaches(deep = true) }
                runCatching { com.hikari.app.net.StreamProbe.cancelInFlight() }
        runCatching { com.hikari.app.net.Http.evictIdleConnections() }
        runCatching { com.hikari.app.reader.source.HikariPageSource.evictAllIdleConnections() }
        runCatching { com.hikari.app.reader.source.ExtensionCoverPool.evictAllIdleConnections() }
        runCatching { evictCoilConnections() }
        runCatching { com.hikari.app.data.Translator.closeMlKit() }
                runCatching { System.gc() }
            }
            if (onMain) {
                runCatching { android.os.Process.killProcess(android.os.Process.myPid()) }
            }
        }
    }

    private val NO_REFERER_HOSTS = setOf("fourhoi.com", "surrit.com")

    /** Logs Android 11+ historical exit reason (including native SIGSEGV/SIGABRT
     *  signals and last synchronous MPV breadcrumb) so hard native crashes leave
     *  an exact cause in app.log on the next launch. */
    private fun logPreviousExitInfo() {
        if (android.os.Build.VERSION.SDK_INT < 30) return
        Thread({
            runCatching {
                val am = getSystemService(android.app.ActivityManager::class.java) ?: return@runCatching
                val exits = am.getHistoricalProcessExitReasons(packageName, 0, 3)
                val lastCrash = exits.firstOrNull { info ->
                    info.reason == android.app.ApplicationExitInfo.REASON_CRASH_NATIVE ||
                        info.reason == android.app.ApplicationExitInfo.REASON_CRASH ||
                        info.reason == android.app.ApplicationExitInfo.REASON_SIGNALED ||
                        info.reason == android.app.ApplicationExitInfo.REASON_ANR ||
                        info.reason == android.app.ApplicationExitInfo.REASON_LOW_MEMORY
                } ?: return@runCatching
                val reasonName = when (lastCrash.reason) {
                    android.app.ApplicationExitInfo.REASON_CRASH_NATIVE -> "CRASH_NATIVE"
                    android.app.ApplicationExitInfo.REASON_CRASH -> "CRASH"
                    android.app.ApplicationExitInfo.REASON_SIGNALED -> "SIGNALED"
                    android.app.ApplicationExitInfo.REASON_ANR -> "ANR"
                    android.app.ApplicationExitInfo.REASON_LOW_MEMORY -> "LOW_MEMORY"
                    else -> "REASON_${lastCrash.reason}"
                }
                val stepFile = java.io.File(filesDir, "mpv_step.txt")
                val mpvStep = runCatching { if (stepFile.isFile) stepFile.readText().trim() else "" }.getOrDefault("")
                val stepSuffix = if (mpvStep.isNotEmpty()) " mpvStep=$mpvStep" else ""
                val desc = lastCrash.description?.take(240)?.replace('\n', ' ').orEmpty()
                Logs.log(
                    "ExitInfo",
                    "prev exit: $reasonName status=${lastCrash.status} pid=${lastCrash.pid} " +
                        "ts=${lastCrash.timestamp} desc=${desc.ifBlank { "-" }}$stepSuffix",
                )
                if (lastCrash.reason == android.app.ApplicationExitInfo.REASON_CRASH_NATIVE ||
                    lastCrash.reason == android.app.ApplicationExitInfo.REASON_SIGNALED ||
                    lastCrash.reason == android.app.ApplicationExitInfo.REASON_ANR
                ) {
                    val isAnr = lastCrash.reason == android.app.ApplicationExitInfo.REASON_ANR
                    runCatching {
                        lastCrash.traceInputStream?.use { ins ->
                            val buf = ByteArray(if (isAnr) 8192 else 4096)
                            val n = ins.read(buf)
                            if (n > 0) {
                                val snippet = String(buf, 0, n, Charsets.UTF_8)
                                    .lineSequence()
                                    .map { it.trimEnd() }
                                    .filter { it.isNotBlank() }
                                    .take(if (isAnr) 28 else 20)
                                    .joinToString(" | ")
                                    .take(if (isAnr) 2000 else 1400)
                                if (snippet.isNotBlank()) {
                                    Logs.log("ExitInfo", "${if (isAnr) "anr" else "native"} trace: $snippet")
                                }
                            }
                        }
                    }
                }
            }
        }, "hikari-exit-info").apply { isDaemon = true }.start()
    }

    /** Clear the persisted crash banner after the user dismisses it. */
    fun clearCrash() {
        lastCrash = null
        runCatching { File(cacheDir, "crash.log").delete() }
        runCatching { Logs.clearCrash(this) }
    }

    /** Where the fingerprint of the already-announced crash is kept. */
    private fun crashNoticeFpFile() = File(filesDir, "logs/crash.notified")

    fun markCrashNoticeShown() {
        lastCrash = null
        crashNoticeShown = true
        runCatching {
            crashNoticeFpFile().parentFile?.mkdirs()
            crashNoticeFpFile().writeText(crashFp.toString())
        }
    }

    @Volatile
    var webViewUseDefaultUa = true

    @Volatile
    var webViewCustomUa: String? = null

    fun effectiveWebViewUa(pluginUa: String? = null): String {
        val custom = webViewCustomUa?.trim()
        if (!webViewUseDefaultUa) {
            if (!custom.isNullOrBlank()) return custom
            if (!pluginUa.isNullOrBlank()) return pluginUa
        }
        val stock = runCatching { android.webkit.WebSettings.getDefaultUserAgent(this) }
            .getOrDefault(Http.UA)
        // Stock UA exactly as the WebView reports it. Stripping the "; wv" /
        // "Version/4.0" markers (the old behavior) made the UA claim plain
        // Chrome while the JS environment was still Android WebView — that
        // fingerprint mismatch is exactly what Cloudflare's managed check
        // loops on forever (comix.li never lands in the in-app browser).
        return stock
    }

    private fun setupImageLoader() {
        runCatching {
            val imgCounter = java.util.concurrent.atomic.AtomicInteger(0)
            val imgExec = java.util.concurrent.ThreadPoolExecutor(
                3, 6, 45L, TimeUnit.SECONDS,
                java.util.concurrent.LinkedBlockingQueue(),
                java.util.concurrent.ThreadFactory { task ->
                    Thread({
                        runCatching { android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_BACKGROUND + 1) }
                        task.run()
                    }, "hikari-img-${imgCounter.incrementAndGet()}").apply {
                        isDaemon = true
                        priority = Thread.MIN_PRIORITY + 1
                    }
                },
            ).apply { allowCoreThreadTimeOut(true) }
            val dispatcher = Dispatcher(imgExec).apply {
                maxRequests = 40
                maxRequestsPerHost = 10
            }
            val imgPool = ConnectionPool(16, 5, TimeUnit.MINUTES)
            coilConnectionPool = imgPool
            val client = OkHttpClient.Builder()
                .dns(DohDns)
                .dispatcher(dispatcher)
                .connectionPool(imgPool)
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(18, TimeUnit.SECONDS)
                // Clone-site host moves (see CloneHosts): posters scraped
                // from a clone's pages name the old host — request the new
                // one. Bodies are never touched here (images are bytes).
                .addInterceptor(com.hikari.app.data.CloneHosts.requestInterceptor())
                .addInterceptor { chain ->
                    val req = chain.request()
                    val host = req.url.host?.lowercase() ?: ""
                    val cs3 = com.hikari.app.cs3.Cs3MainApiProvider
                    val variants = ArrayList<Map<String, String>>(4)
                    if (host !in NO_REFERER_HOSTS) {
                        cs3.imageHeaders[req.url.toString()]?.let { variants.add(it) }
                        val referer = cs3.imageHostReferers[host]
                            ?: if (host.isNotBlank()) "${req.url.scheme}://$host/" else null
                        if (referer != null && variants.none { v -> v.keys.any { it.equals("Referer", ignoreCase = true) } }) {
                            variants.add(mapOf("Referer" to referer))
                        }
                    }
                    variants.add(emptyMap())

                    var last: Response? = null
                    var lastCode = -1
                    var lastType = ""
                    for (headers in variants) {
                        last?.close()
                        last = null
                        val builder = req.newBuilder().header("User-Agent", Http.UA)
                        headers.forEach { (k, v) -> builder.header(k, v) }
                        if (builder.build().header("Cookie") == null) {
                            runCatching {
                                com.hikari.app.net.CloudflareVerifier
                                    .clearanceFor(req.url.toString())
                            }.getOrNull()?.let { builder.header("Cookie", it) }
                        }
                        val response = runCatching { chain.proceed(builder.build()) }.getOrElse { e ->
                            if (e is java.io.IOException && host.isNotBlank()) {
                                com.hikari.app.ui.PosterLoader.noteHostFailure(host)
                            }
                            com.hikari.app.data.Logs.trace(
                                "Image",
                                "request threw host=$host kind=" +
                                    (if (headers.isEmpty()) "bare" else "headers(${headers.size})") +
                                    " err=${e.javaClass.simpleName}: ${e.message} " +
                                    "url=${com.hikari.app.data.Logs.safeUrl(req.url.toString())}",
                            )
                            throw e
                        }
                        if (isUsableImage(response)) {
                            if (host.isNotBlank()) com.hikari.app.ui.PosterLoader.noteHostSuccess(host)
                            return@addInterceptor response
                        }
                        lastCode = response.code
                        lastType = response.body?.contentType()?.toString() ?: "<no-type>"
                        last = response
                    }
                    // Every variant refused: this is the blank-tile line. The
                    // URL is redacted (tokens masked), the host is not.
                    com.hikari.app.data.Logs.traceSampledEvery(
                        "Image", "refused:$host", 20L,
                    ) {
                        "refused host=$host code=$lastCode type=$lastType " +
                            "url=${com.hikari.app.data.Logs.safeUrl(req.url.toString())}"
                    }
                    last ?: chain.proceed(req)
                }
                .build()
            val loader = ImageLoader.Builder(this)
                .okHttpClient(client)
                .allowRgb565(true)
                .crossfade(true)
                .components {
                    add(coil.decode.SvgDecoder.Factory())
                    // Decode inline `data:image/...;base64,...` posters instead of spamming
                    // Coil "Unable to create a fetcher" retries (seen in crash (17).log).
                    add(object : coil.fetch.Fetcher.Factory<String> {
                        override fun create(
                            data: String,
                            options: coil.request.Options,
                            imageLoader: ImageLoader,
                        ): coil.fetch.Fetcher? {
                            if (!data.startsWith("data:image/", ignoreCase = true)) return null
                            val comma = data.indexOf(',')
                            if (comma <= 0) return null
                            val header = data.substring(5, comma).lowercase()
                            if (!header.contains(";base64")) return null
                            val mime = header.substringBefore(';').ifBlank { "image/jpeg" }
                            return object : coil.fetch.Fetcher {
                                override suspend fun fetch(): coil.fetch.FetchResult {
                                    val bytes = try {
                                        android.util.Base64.decode(
                                            data.substring(comma + 1).trim(),
                                            android.util.Base64.DEFAULT,
                                        )
                                    } catch (e: Throwable) {
                                        throw java.io.IOException("Invalid base64 image", e)
                                    }
                                    val buf = okio.Buffer().apply { write(bytes) }
                                    return coil.fetch.SourceResult(
                                        source = coil.decode.ImageSource(buf, options.context),
                                        mimeType = mime,
                                        dataSource = coil.decode.DataSource.MEMORY,
                                    )
                                }
                            }
                        }
                    })
                    add(com.hikari.app.reader.coil.TachiyomiReaderDecoder.Factory())
                    // IMAGES LOADED THROUGH AN EXTENSION'S OWN CLIENT — the fetcher
                    // layer Nekoread registers into its image loader, ported whole
                    // here (see ExtensionPageImageFetcher). A page or a cover whose
                    // model carries an extension's source is fetched with that
                    // source's headers, cookies and interceptors, which is what a
                    // hotlink-protected CDN insists on; without it such an image is
                    // requested bare and comes back refused. ExtensionCoverRef is
                    // the one addition to that port: it names the provider and
                    // resolves it lazily on Coil's dispatcher, because this app
                    // loads extension classes on demand rather than keeping
                    // Nekoread's start-up registry (see its own documentation).
                    add(com.hikari.app.reader.source.ExtensionPageImageFetcherFactory())
                    add(com.hikari.app.reader.source.ExtensionPageImageKeyer())
                    add(com.hikari.app.reader.source.ExtensionCoverImageFetcherFactory())
                    add(com.hikari.app.reader.source.ExtensionCoverImageKeyer())
                    add(com.hikari.app.reader.source.ExtensionCoverRefFetcherFactory())
                    add(com.hikari.app.reader.source.ExtensionCoverRefKeyer())
                    // Animated GIF covers (collections/folders): Coil's default
                    // decoders only ever draw the first frame. ImageDecoder
                    // handles GIFs on API 28+ (and is what the platform
                    // recommends); the older GifDecoder covers the rest.
                    if (android.os.Build.VERSION.SDK_INT >= 28) {
                        add(coil.decode.ImageDecoderDecoder.Factory())
                    } else {
                        add(coil.decode.GifDecoder.Factory())
                    }
                }
                // Posters whose CDN sends no cache headers (very common on the
                // aggregator hosts) should still land in Coil's disk cache.
                .respectCacheHeaders(false)
                .memoryCache {
                    val pct = if (com.hikari.app.data.PerfMode.tvDevice) 0.16 else 0.28
                    coil.memory.MemoryCache.Builder(this@HikariApp)
                        .maxSizePercent(pct)
                        .build()
                }
                .diskCache {
                    coil.disk.DiskCache.Builder()
                        .directory(File(cacheDir, "coil_image_cache"))
                        .maxSizeBytes(250L * 1024 * 1024)
                        .build()
                }
                .build()
            Coil.setImageLoader(loader)
        }.onFailure { e ->
            com.hikari.app.data.Logs.logError(
                "ImageLoader",
                "setupImageLoader failed — extension cover/page fetchers may be missing",
                e,
            )
        }
    }

    private fun isUsableImage(response: Response): Boolean {
        if (!response.isSuccessful) return false
        val type = response.body?.contentType()?.type?.lowercase() ?: return true
        return type == "image" || type == "application" || type == "binary" || type == "octet-stream"
    }

    private fun initCloudStream(context: Context) {
        try {
            try {
                setContext(context)
            } catch (t: Throwable) {
                android.util.Log.e("HikariApp", "setContext failed", t)
            }
            try {
                com.lagradost.cloudstream3.CloudStreamApp.setContext(context)
            } catch (t: Throwable) {
                android.util.Log.e("HikariApp", "CloudStreamApp.setContext failed", t)
            }

            try {
                Security.insertProviderAt(Conscrypt.newProvider(), 1)
            } catch (_: Throwable) {
            }

            fun build(ignoreSSL: Boolean) = OkHttpClient.Builder()
                .dns(DohDns)
                // Same jar as PlayerHttp so Fastream cookies from embed extract
                // are available when the player fetches the signed m3u8.
                .cookieJar(com.hikari.app.net.PlayerHttp.cookieJar)
                .followRedirects(true)
                .followSslRedirects(true)
                .retryOnConnectionFailure(true)
                .connectTimeout(20, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .apply { if (ignoreSSL) ignoreAllSSLErrors() }
                // Clone-site mirroring FIRST (see CloneHosts): the plugin's
                // own requests move to the clone's host before Cloudflare
                // sees them, and HTML answers mirror back.
                .addInterceptor(com.hikari.app.data.CloneHosts.mirrorInterceptor())
                .addInterceptor(com.hikari.app.net.ExtensionCloudflareInterceptor { com.hikari.app.net.Http.UA })
                .build()

            val kt = Class.forName("com.lagradost.cloudstream3.MainActivityKt")
            fun wire(getter: String, ignoreSSL: Boolean) {
                val req = kt.getMethod(getter).invoke(null) as Requests
                req.baseClient = build(ignoreSSL)
            }
            wire("getApp", ignoreSSL = false)
            wire("getInsecureApp", ignoreSSL = true)
            MainAPI.settingsForProvider = SettingsJson()

            CoroutineScope(Dispatchers.IO).launch {
                try {
                    Class.forName("com.lagradost.cloudstream3.utils.ExtractorApiKt")
                } catch (t: Throwable) {
                    android.util.Log.e("HikariApp", "extractor registry init failed", t)
                }
            }

            CoroutineScope(Dispatchers.IO).launch {
                val probes = listOf(
                    "com.lagradost.cloudstream3.syncproviders.AccountManager",
                    "com.lagradost.cloudstream3.databinding.ToastBinding",
                    "com.lagradost.cloudstream3.CommonActivity",
                    "com.lagradost.cloudstream3.R${'$'}string",
                )
                for (name in probes) {
                    try {
                        Class.forName(name)
                        Logs.log("CloudStream", "pre-warm ok: $name")
                    } catch (t: Throwable) {
                        Logs.log(
                            "CloudStream",
                            "pre-warm FAILED: $name — ${t.javaClass.name}: ${t.message}" +
                                (t.cause?.let { " (cause ${it.javaClass.name}: ${it.message})" } ?: ""),
                        )
                    }
                }
            }
        } catch (t: Throwable) {
            android.util.Log.e("HikariApp", "CloudStream runtime init failed", t)
        }
    }
}
