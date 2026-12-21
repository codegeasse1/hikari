package com.hikari.app.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.byteArrayPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.hikari.app.net.AdBlocker
import com.hikari.app.net.DnsProviders
import com.hikari.app.net.ExtensionVerifyGuard
import com.hikari.app.player.EnhancePreset
import com.hikari.app.ui.AccentStore
import com.hikari.app.ui.UiScale
import com.hikari.app.ui.theme.HikariAccent
import com.hikari.app.ui.theme.HikariThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONArray
import org.json.JSONObject

private val Context.hkDataStore by preferencesDataStore(name = "hikari")

/** The stream server a video was last played with, remembered so a replay
 *  starts on the same server — instantly, with the same header variant that
 *  worked last time (0 = full headers, 1 = no Referer, 2 = none). */
data class LastSource(
    val url: String,
    val name: String,
    val headerVariant: Int = 0,
)

data class PrefRecord(
    val key: String,
    /** "s" string · "b" boolean · "i" int · "l" long · "f" float · "d" double ·
     *  "ss" set of strings · "bin" base64 bytes. */
    val type: String,
    val value: Any?,
)

object MyStuffSection {
    const val LIBRARY = "library"
    const val HISTORY = "history"
    const val DOWNLOADS = "downloads"

    /** The three, in the order the strip draws them. */
    val ALL = listOf(LIBRARY, HISTORY, DOWNLOADS)
}

/** Unit separator: joins a provider folder's name to its ids inside the one
 *  stored string (see [AppStore.providerFoldersFlow]). It cannot appear in a
 *  typed name, and [AppStore.saveProviderFolder] strips it regardless. */
private const val FOLDER_SEP = "\u001F"

class AppStore(private val ctx: Context) {

    private val store get() = ctx.hkDataStore

    private object K {
        val PROVIDERS = stringPreferencesKey("providers")
        val FAVORITES = stringPreferencesKey("favorites")
        val CS3_REPOS = stringPreferencesKey("cs3Repos")
        val CS3_REMOVED_REPOS = stringPreferencesKey("cs3RemovedRepos")
        /** Repo identities the user has explicitly removed (see [removedRepoKeys]).
         *  First-run seeding consults this before re-adding a bundled default,
         *  so a default repo the user deletes stays deleted instead of coming
         *  back on the next launch. */
        /** User-made collections (name + folders of catalog sources), stored as
         *  one JSON array. See [Collection]. */
        val COLLECTIONS = stringPreferencesKey("collections")
        val SITES = stringPreferencesKey("sites")
        val USERS = stringPreferencesKey("userscripts")
        val THEME = stringPreferencesKey("theme")
        val APP_ACCENT = stringPreferencesKey("appAccent")
        val PLAYER_ACCENT = stringPreferencesKey("playerAccent")
        val THEME_LINKED = booleanPreferencesKey("themeLinked")
        val PLAYER_CONTROLS = stringPreferencesKey("playerControls")
        /** The viewer's own look for the player's buttons, as
         *  [com.hikari.app.player.PlayerUiStyle] JSON (Settings -> Customize ->
         *  Player UI style). Blank means "not customised". */
        val PLAYER_UI_STYLE = stringPreferencesKey("playerUiStyle")
        val PLAYER_ENHANCE = stringPreferencesKey("playerEnhance")
        /** True once the user has worked the video-enhance picker themselves, so
         *  the television layout stops forcing its own (light) preset. See
         *  [com.hikari.app.HikariApp] and [com.hikari.app.ui.screens.SettingsScreen]. */
        val PLAYER_ENHANCE_CHOSEN = booleanPreferencesKey("playerEnhanceChosen")
        val PLAYER_ENHANCE_UNSUPPORTED = booleanPreferencesKey("playerEnhanceUnsupported")
    /** The user's own enhance presets, as a JSON array (see
     *  [com.hikari.app.player.CustomEnhancePreset]). Deliberately NOT in
     *  [DeviceLocal]: these are the user's grading looks, not a device
     *  capability, so they travel with the setup like every other look choice. */
    val PLAYER_ENHANCE_CUSTOMS = stringPreferencesKey("playerEnhanceCustoms")
        val UI_SCALE_ENABLED = booleanPreferencesKey("uiScaleEnabled")
        val UI_SCALE_PERCENT = intPreferencesKey("uiScalePercent")
        /** Home Discovery rows (Top 10, trending, anime picks, in cinemas…). */
        val DISCOVERY_ROWS = booleanPreferencesKey("discoveryRows")
        /** Home Explore-genres row (Settings → Customize). ON = shown. */
        val EXPLORE_GENRES = booleanPreferencesKey("exploreGenres")
        /** Home Streaming services row (Settings → Customize). ON = shown. */
        val STREAMING_ROW = booleanPreferencesKey("streamingRow")
        /** One-time reset: the 0.12.155 update turns Discovery rows OFF for
         *  everyone who had them ON (they can turn them back on after). */
        val DISCOVERY_ROWS_RESET_155 = booleanPreferencesKey("discoveryRowsReset155")
        val HISTORY = stringPreferencesKey("history")
        val HISTORY_PAUSED = booleanPreferencesKey("historyPaused")
        val HIDE_CONTINUE = booleanPreferencesKey("hideContinue")
        /** Animate animated covers on tiles (see [gifAnimFlow]). */
        val GIF_ANIM = booleanPreferencesKey("gifAnim")
        val HIDE_HELP = booleanPreferencesKey("hideHelp")
        val PROFILE_TAG = stringPreferencesKey("profileTag")
        val LAST_SOURCE = stringPreferencesKey("lastSource")
        val ELEMENT_BLOCKS = stringPreferencesKey("elementBlocks")
        val AD_ENABLED = booleanPreferencesKey("adEnabled")
        val AD_LISTS = stringPreferencesKey("adLists")
        val AD_BLOCK = stringPreferencesKey("adBlock")
        val AD_WHITE = stringPreferencesKey("adWhite")
        val WEBVIEW_REDIRECT = booleanPreferencesKey("webviewRedirect")
        val WEBVIEW_POPUP = booleanPreferencesKey("webviewPopup")
        val WEBVIEW_CHAIN_WALK = booleanPreferencesKey("webviewChainWalk")
        val CF_AUTO_SOLVE = booleanPreferencesKey("cfAutoSolve")
        val EXT_VERIFY_WEBVIEW = booleanPreferencesKey("extVerifyWebview")
        val WEBVIEW_REDIRECT_ALLOW = stringPreferencesKey("webviewRedirectAllow")
        val WEBVIEW_POPUP_ALLOW = stringPreferencesKey("webviewPopupAllow")
        val WEBVIEW_POPUP_BLOCK = stringPreferencesKey("webviewPopupBlock")
        val WEBVIEW_DEFAULT_UA = booleanPreferencesKey("webviewDefaultUa")
        val WEBVIEW_CUSTOM_UA = stringPreferencesKey("webviewCustomUa")
        val LANGUAGE = stringPreferencesKey("appLanguage")
        val HOME_PROVIDER = stringPreferencesKey("homeProvider")
        val HOME_PROVIDERS = stringPreferencesKey("homeProviders")
        val TRANSLATE_PROVIDERS = stringPreferencesKey("translateProviders")
        val TRANSLATE_CACHE = stringPreferencesKey("translateCache")
        val SEEDED_REPOS = booleanPreferencesKey("seededRepos")
        /** True once the bundled default Stremio addon (SubDL's subtitle addon —
         *  see [com.hikari.app.providers.StremioAddon.DEFAULT_ADDON_URL]) has
         *  been installed. One-way, for the same reason as [SEEDED_REPOS]: a
         *  user who removes it keeps it removed. */
        val STREMIO_SEEDED = booleanPreferencesKey("stremioAddonSeeded")
        /** True once the providers earlier builds pre-installed (the Nuvio
         *  "starter" scrapers) have been removed from an install that already
         *  seeded them. See [com.hikari.app.nuvio.NuvioPluginManager]. */
        val NUVIO_SEED_CLEANED = booleanPreferencesKey("nuvioSeedCleaned")
        /** True once the bundled YTS extension earlier builds registered on first
         *  run has been removed from this install. See
         *  [com.hikari.app.HikariApp] — the file that used to register it. */
        val YTS_CLEANED = booleanPreferencesKey("ytsCleaned")
        /** True once the 0.11.69 Kotatsu auto-seed (1200+ rows) has been pruned
         *  from this install. One-way, like [YTS_CLEANED]: sources installed
         *  afterwards from the Kotatsu repos folder are never swept. */
        val KOTATSU_PRUNED = booleanPreferencesKey("kotatsuPruned")
        val DOWNLOAD_CONCURRENCY = intPreferencesKey("downloadConcurrency")
        val SLOW_CONNECTION = booleanPreferencesKey("slowConnection")

        /** Resolver chosen in Settings → Network and Internet → DNS mode
         *  ([com.hikari.app.net.DnsProviders] keys), and the address a Custom
         *  choice points at. */
        val DNS_PROVIDER = stringPreferencesKey("dnsProvider")
        val CUSTOM_DNS = stringPreferencesKey("customDns")
        val PLAY_WAIT_SERVERS = booleanPreferencesKey("playWaitServers")
        val PLAY_MIN_SERVERS = intPreferencesKey("playMinServers")
        val ASK_SERVER = booleanPreferencesKey("askServerOnPlay")
        val WEBVIEW_SERVER_SNIFF = booleanPreferencesKey("webviewServerSniff")
        val WEBVIEW_SNIFF_ALWAYS = booleanPreferencesKey("webviewSniffAlways")
        val FAILOVER_ASK = booleanPreferencesKey("failoverAskOnFailure")
        val SHOW_LOADING_BANNER = booleanPreferencesKey("showLoadingBanner")
        val SLOW_TIP_ENABLED = booleanPreferencesKey("slowTipEnabled")
        val SLOW_TIP_DONT_ASK = booleanPreferencesKey("slowTipDontAsk")
        val SLOW_TIP_LAST_DISMISS = longPreferencesKey("slowTipLastDismiss")
        /** Last silent CloudStream plugin auto-update pass, epoch millis (see Cs3AutoUpdate). */
        val CS3_AUTO_UPDATE_AT = longPreferencesKey("cs3AutoUpdateAt")
        /** Last silent Nuvio scraper auto-update pass, epoch millis (see NuvioAutoUpdate). */
        val NUVIO_AUTO_UPDATE_AT = longPreferencesKey("nuvioAutoUpdateAt")
        /** Last silent Aniyomi/Mihon extension auto-update pass, epoch millis. */
        val ANIYOMI_AUTO_UPDATE_AT = longPreferencesKey("aniyomiAutoUpdateAt")
        /** Master switch for every silent extension auto-updater (see AutoUpdateExtensions). */
        val AUTO_UPDATE_EXTENSIONS = booleanPreferencesKey("autoUpdateExtensions")
        /** When true, silent extension updates only run on an unmetered Wi-Fi link. */
        val AUTO_UPDATE_WIFI_ONLY = booleanPreferencesKey("autoUpdateWifiOnly")
        /** Auto-update Hikari itself (Settings → Sources & Extensions). */
        val APP_AUTO_UPDATE = booleanPreferencesKey("appAutoUpdate")
        /** Last automatic Hikari APK check/download, epoch millis. */
        val APP_AUTO_UPDATE_AT = longPreferencesKey("appAutoUpdateAt")
        /** When true, the app updater only downloads over unmetered Wi-Fi. */
        val APP_AUTO_UPDATE_WIFI_ONLY = booleanPreferencesKey("appAutoUpdateWifiOnly")
        /** FSR-style upscaling mode: off / auto / always (see com.hikari.app.player.FsrMode).
         *  The "2" suffix deliberately starts everyone at Off: the previous
         *  default was Auto, and the old stored value must not keep upscaling
         *  on for users who never chose it. */
        val PLAYER_UPSCALE_MODE = stringPreferencesKey("playerUpscaleMode2")
        /** FSR strength index: 0 light, 1 medium, 2 strong. */
        val PLAYER_UPSCALE_STRENGTH = intPreferencesKey("playerUpscaleStrength")
        /** Playback quality preference: auto (highest decodable) / original (force source). */
        val PLAYER_QUALITY_MODE = stringPreferencesKey("playerQualityMode")
        /** Last Library tab the user was on: hikari / trackers. */
        val LIBRARY_TAB = stringPreferencesKey("libraryTab")
        val TELEGRAM_DONT_SHOW = booleanPreferencesKey("telegramDontShow")
        val COMMUNITY_SEEN_VERSION = stringPreferencesKey("communitySeenVersion")
        /** The app version "Don't show this again" was ticked on — the tick
         *  holds for that version only (see [AppStore.communityDontShowVersion]). */
        val COMMUNITY_DONT_SHOW_VERSION = stringPreferencesKey("communityDontShowVersion")
        /** `list` / `tile` / `poster` — how a Telegram chat's videos are drawn
         *  (see AppStore.telegramView and TgView in the Telegram screen). */
        val TELEGRAM_VIEW = stringPreferencesKey("telegramViewStyle")
        /** Telegram search bubbles: ON shows the label text above its videos. */
        val TELEGRAM_BUBBLES = booleanPreferencesKey("telegramBubbles")
        /** Telegram search order: `latest` or `oldest`. */
        val TELEGRAM_SORT = stringPreferencesKey("telegramSort")
        val HIDDEN_TABS = stringPreferencesKey("hiddenTabs")
        val SEARCH_HISTORY = stringPreferencesKey("searchHistory")
        val IPTV_TAB = booleanPreferencesKey("showIptvTab")
        val MANGA_TAB = booleanPreferencesKey("showMangaTab")
        val STATS_TAB = booleanPreferencesKey("showStatsTab")
        val TELEGRAM_TAB = booleanPreferencesKey("showTelegramTab")
        /** The Telegram channels the Telegram tab browses, as JSON. */
        val TELEGRAM_CHANNELS = stringPreferencesKey("telegramChannels")
        val TELEGRAM_LINKS = stringPreferencesKey("telegramLinks")

        /** The user's own Telegram API credentials (see telegramApiIdFlow). */
        val TELEGRAM_API_ID = stringPreferencesKey("telegramApiId")
        val TELEGRAM_API_HASH = stringPreferencesKey("telegramApiHash")
        /** App lock — the switch itself (Settings → Privacy & Browsing). */
        val APP_LOCK = booleanPreferencesKey("appLock")
        /** The lock's secret as `algo:salt:hash` (PBKDF2); blank = never set. */
        val APP_LOCK_SECRET = stringPreferencesKey("appLockSecret")
        val APP_LOCK_LEN = intPreferencesKey("appLockLength")
        /** Unlock with the device's fingerprint/face as well as the password. */
        val APP_LOCK_BIO = booleanPreferencesKey("appLockBiometric")
        val APP_LOCK_SCREEN_OFF = booleanPreferencesKey("appLockScreenOff")
        val APP_LOCK_DELAY_MIN = intPreferencesKey("appLockDelayMin")
        val APP_LOCK_LEAVE = booleanPreferencesKey("appLockLeave")
        val APP_LOCK_SESSION_OPEN = booleanPreferencesKey("appLockSessionOpen")
        val APP_LOCK_SESSION_AT = longPreferencesKey("appLockSessionAt")
        /** My Stuff lock — the switch itself (Settings → Privacy & Browsing).
         *  A second, independent password guarding only the My Stuff tab
         *  (library, history, downloads), so the app can stay open while that
         *  section stays shut. */
        val MYSTUFF_LOCK = booleanPreferencesKey("myStuffLock")
        /** The My Stuff lock's secret as `algo:salt:hash` (PBKDF2); blank =
         *  never set. A DIFFERENT secret from the app lock's, and — like it —
         *  device-local (see [DeviceLocal]): it must never travel in a backup
         *  file or a pairing payload. */
        val MYSTUFF_LOCK_SECRET = stringPreferencesKey("myStuffLockSecret")
        val TRACKERS = stringPreferencesKey("trackers")
        /** The app id/secret the user registered with each service (JSON). */
        val TRACKER_CLIENTS = stringPreferencesKey("trackerClients")
        /** Services whose stored app id was typed by the user and must keep
         *  shadowing the shipped one (comma-joined [TrackerKind] keys). */
        val TRACKER_CLIENT_OVERRIDES = stringPreferencesKey("trackerClientOverrides")
        /** The sign-in waiting for its redirect — see [trackerPending]. */
        val TRACKER_PENDING = stringPreferencesKey("trackerPending")
        /** Whether a finished episode is reported to the trackers at all. */
        val TRACKER_SYNC = booleanPreferencesKey("trackerSync")
        /** Title → service id, once a search has resolved it (JSON). */
        val TRACKER_MATCH = stringPreferencesKey("trackerMatches")
        /** What has already been pushed, so nothing is uploaded twice (JSON). */
        val TRACKER_DONE = stringPreferencesKey("trackerDone")
        val TMDB_API_KEY = stringPreferencesKey("tmdbApiKey")
        val MDBLIST_API_KEY = stringPreferencesKey("mdblistApiKey")
        val PROVIDER_CATALOGS = booleanPreferencesKey("providerCatalogsEnabled")
        /** The last thing the trackers said, as a sentence, plus when. */
        val TRACKER_LAST = stringPreferencesKey("trackerLast")
        val TRACKER_LAST_AT = stringPreferencesKey("trackerLastAt")
        /** The per-day/per-title totals behind the Stats page — see
         *  [com.hikari.app.data.WatchStats]. */
        val WATCH_STATS = stringPreferencesKey("watchStats")
        /** Brightness/volume swipes on the player's video surface (ON by
         *  default; Settings → Player → Player controls). */
        val PLAYER_SWIPES = booleanPreferencesKey("playerSwipes")
        /** Horizontal slide-to-seek on the player's video surface (ON by
         *  default; Settings → Player → Player controls → Gestures). Off means
         *  a sideways drag does nothing — the surface only plays — while the
         *  up/down brightness & volume swipes keep their own switch. */
        val PLAYER_SLIDE_SEEK = booleanPreferencesKey("playerSlideSeek")
        /** Two-finger pinch-to-zoom on the player's video surface (OFF by
         *  default; Settings → Player → Player controls → Gestures). On means
         *  a pinch scales the picture 1x–4x about its center; the zoom resets
         *  whenever the server changes. */
        val PLAYER_PINCH_ZOOM = booleanPreferencesKey("playerPinchZoom")

        val PLAYER_DECODER_MODE = stringPreferencesKey("playerDecoderMode")
        /** Playback engine for the player (Settings → Player / gear menu):
         *  "exo" (ExoPlayer) or "mpv" (libmpv). mpv cannot do DRM or
         *  Telegram/SS sources — those always fall back to Exo per
         *  [PLAYER_MPV_FAIL_POLICY]. */
        val PLAYER_ENGINE = stringPreferencesKey("playerEngine")
        /** What happens when the mpv engine fails or hits something it
         *  cannot play (DRM, Telegram/SS, hard error): "ask" (dialog every
         *  time), "always_exo" (flip the engine to Exo and never ask again),
         *  "mpv_first" (silently retry mpv once, then Exo for that playback). */
        val PLAYER_MPV_FAIL_POLICY = stringPreferencesKey("playerMpvFailPolicy")
        /** Speed used while the viewer keeps a finger down on the video. */
        val PLAYER_HOLD_SPEED = intPreferencesKey("playerHoldSpeed")
        /** Show the small speed badge while press-and-hold fast-play is active. */
        val PLAYER_SHOW_HOLD_SPEED = booleanPreferencesKey("playerShowHoldSpeed")
        /** Show player pills as icons without their text labels. */
        val PLAYER_ICON_ONLY = booleanPreferencesKey("playerIconOnly")
        /** The "Play in external player" row in the player's options menu
         *  (ON by default; Settings → Player hides it). */
        val PLAYER_EXTERNAL_BUTTON = booleanPreferencesKey("playerExternalButton")
        val PLAYER_DUAL_AUDIO = booleanPreferencesKey("playerDualAudio")
        /** Autoplay the next episode when one ends inside the player (ON by
         *  default, like the reference clients; the player's own pill toggles
         *  it). */
        val PLAYER_AUTOPLAY = booleanPreferencesKey("playerAutoplayNext")
        /** Size of player icons when the text labels are hidden, in dp. */
        val PLAYER_ICON_SIZE = intPreferencesKey("playerIconSize")
        val PLAYER_TOP_ICON_SIZE = intPreferencesKey("playerTopIconSize")
        /** Use the large left-side TV menu for player panels. */
        val PLAYER_TV_PANELS = booleanPreferencesKey("playerTvPanels")
        /** Default video quality in pixels of height (0 = Auto / adaptive).
         *  Settings -> Player -> Default quality & audio. */
        val PLAYER_DEFAULT_QUALITY = intPreferencesKey("playerDefaultQuality")
        /** Default audio language (2-letter code, blank = the stream's own default)
         *  and the language to try when the first one is not found. */
        val PLAYER_DEFAULT_AUDIO = stringPreferencesKey("playerDefaultAudio")
        val PLAYER_DEFAULT_AUDIO2 = stringPreferencesKey("playerDefaultAudio2")
        /** Size of TV episode rows/cards as a percentage of the default size. */
        val TV_EPISODE_SIZE = intPreferencesKey("tvEpisodeSize")
        /** TV text size as a percentage of the shipped sizes (50–150, 100 is
         *  the shipped small/medium look; Settings → TV & Remote). */
        val TV_TEXT_SCALE = intPreferencesKey("tvTextScale")
        /** Default episode layout: -1 = Auto (TV grid, phone list), 0 = list,
         *  1 = poster grid, 2 = cinematic big cards (Settings → App Layout →
         *  Episode UI). The detail header button cycles the same three and
         *  writes back here, so the choice sticks across titles. */
        val EPISODE_VIEW_MODE = intPreferencesKey("episodeViewMode")
        /** Phone episode range picker: 0 = today's pill + sheet, 1 =
         *  reference-style horizontal range chips (50 per block). TV keeps its
         *  own chips row untouched. Settings → App Layout → Episodes. */
        val EPISODE_RANGE_STYLE = intPreferencesKey("episodeRangeStyle")
        /** Show the episode description under the episode title (ON by
         *  default; Settings → TV). Off shows titles only, on phone and TV. */
        val EPISODE_DESCRIPTION = booleanPreferencesKey("episodeDescription")
        /** CloudStream-style frosted-glass episode cards (OFF by default;
         *  Settings → App Layout → Episode UI). Applies to list, grid and big
         *  cards alike. */
        val EPISODE_GLASS = booleanPreferencesKey("episodeGlass")
        val VOLUME_BOOST = booleanPreferencesKey("volumeBoost")
        /** Subtitles selected automatically when a video opens (ON by default;
         *  Settings → Player → Subtitles). Off means every video starts with
         *  captions hidden — the user still turns them on per video from the
         *  player's own Subtitles menu, which keeps working exactly as now. */
        val SUBTITLES_DEFAULT_ON = booleanPreferencesKey("subtitlesDefaultOn")
        /** Reading mode of the manga reader ([com.hikari.app.manga.MangaReadMode]:
         *  paged left-to-right, paged right-to-left, or vertical webtoon). */
        val MANGA_READ_MODE = stringPreferencesKey("mangaReadMode")
        /** How a page is fitted in the reader ([com.hikari.app.manga.MangaFit]):
         *  width / height / whole page. */
        val MANGA_FIT = stringPreferencesKey("mangaFit")
        /** The reader's backdrop: "black", "grey" or "white". */
        val MANGA_READER_BG = stringPreferencesKey("mangaReaderBg")
        /** Keep the screen on while reading, and print "12 / 40" over the page. */
        val MANGA_KEEP_AWAKE = booleanPreferencesKey("mangaKeepAwake")
        val MANGA_SHOW_PAGE_NUMBER = booleanPreferencesKey("mangaShowPageNumber")
        val MANGA_ENHANCE = booleanPreferencesKey("mangaEnhance")
    val MANGA_READER_SETTINGS = stringPreferencesKey("mangaReaderSettings")
    val MANGA_SERIES_MODES = stringPreferencesKey("mangaSeriesModes")
    val MANGA_TRANSLATE_SETTINGS = stringPreferencesKey("mangaTranslateSettings")
    val MANGA_TRANSLATE_SERIES = stringPreferencesKey("mangaTranslateSeries")
    val NOVEL_TRANSLATE_SETTINGS = stringPreferencesKey("novelTranslateSettings")
    val NOVEL_TRANSLATE_SERIES = stringPreferencesKey("novelTranslateSeries")
    /** Engine ids the reader pinned to the top of the Manga tab's Browse list. */
    val PINNED_MANGA_ENGINES = stringSetPreferencesKey("pinnedMangaEngines")
    val PINNED_PROVIDERS = stringPreferencesKey("pinnedProviders")
    val PROVIDER_FOLDERS = stringPreferencesKey("providerFolders")
    /**
     * Per-provider disabled Home catalogs: provider id → JSON
     * `{"id": ["catalog", …]}` (the feed mixer's switches).
     */
    val DISABLED_CATALOGS = stringPreferencesKey("disabledCatalogs")
    /**
     * Per-provider custom catalog order: provider id → JSON
     * `{"id": ["catalog", …]}` in the user's order (mixer reorder + reset).
     */
    val CATALOG_ORDER = stringPreferencesKey("catalogOrder")
        val NSFW_ENABLED = booleanPreferencesKey("nsfwEnabled")
        val MYSTUFF_LIBRARY = booleanPreferencesKey("mystuffLibrary")
        val MYSTUFF_HISTORY = booleanPreferencesKey("mystuffHistory")
        val MYSTUFF_DOWNLOADS = booleanPreferencesKey("mystuffDownloads")
        /** Shape of the tiles on the IPTV tab's playlist/group grids (see
         *  [TileShapes]: poster / square / wide). */
        val IPTV_SHAPE = stringPreferencesKey("iptvTileShape")
        /** Per-section tile shapes for the IPTV tab's Tor and Network stream
         *  pages (the playlist page keeps IPTV_SHAPE above): each of the three
         *  sections remembers its own look. */
        val IPTV_TOR_SHAPE = stringPreferencesKey("iptvTorTileShape")
        val IPTV_STREAM_SHAPE = stringPreferencesKey("iptvStreamTileShape")
        val APP_ICON = stringPreferencesKey("appIcon")
        /** Language TMDB titles are shown in. "" = follow the app language,
         *  "none" = leave TMDB on English, otherwise a TMDB code ("es-ES"). */
        val TMDB_LANGUAGE = stringPreferencesKey("tmdbLanguage")
        val TMDB_ENABLED = booleanPreferencesKey("tmdbEnabled")
        val TMDB_MODULE_TRAILERS = booleanPreferencesKey("tmdbModuleTrailers")
        val TMDB_MODULE_ARTWORK = booleanPreferencesKey("tmdbModuleArtwork")
        val TMDB_MODULE_BASIC = booleanPreferencesKey("tmdbModuleBasic")
        val TMDB_MODULE_DETAILS = booleanPreferencesKey("tmdbModuleDetails")
        val TMDB_MODULE_CREDITS = booleanPreferencesKey("tmdbModuleCredits")
        val TMDB_MODULE_PRODUCTIONS = booleanPreferencesKey("tmdbModuleProductions")
        val TMDB_MODULE_NETWORKS = booleanPreferencesKey("tmdbModuleNetworks")
        val TMDB_MODULE_EPISODES = booleanPreferencesKey("tmdbModuleEpisodes")
        val TMDB_MODULE_SEASON_POSTERS = booleanPreferencesKey("tmdbModuleSeasonPosters")
        val TMDB_MODULE_MORE_LIKE = booleanPreferencesKey("tmdbModuleMoreLike")
        val TMDB_MODULE_COLLECTIONS = booleanPreferencesKey("tmdbModuleCollections")
        val MDB_ENABLED = booleanPreferencesKey("mdbEnabled")
        val MDB_IMDB = booleanPreferencesKey("mdbImdb")
        val MDB_TMDB = booleanPreferencesKey("mdbTmdb")
        val MDB_TOMATOES = booleanPreferencesKey("mdbTomatoes")
        val MDB_METACRITIC = booleanPreferencesKey("mdbMetacritic")
        val MDB_TRAKT = booleanPreferencesKey("mdbTrakt")
        val MDB_LETTERBOXD = booleanPreferencesKey("mdbLetterboxd")
        val MDB_AUDIENCE = booleanPreferencesKey("mdbAudience")
        val MDB_MAL = booleanPreferencesKey("mdbMal")
        val TRACKER_LIBRARY_SOURCE = stringPreferencesKey("trackerLibrarySource")
        val ANIME_METADATA_ENABLED = booleanPreferencesKey("animeMetadataEnabled")
        val ANIME_METADATA_SOURCE = stringPreferencesKey("animeMetadataSource")
        /** Anime metadata chain: each source fetches on its own, no login.
         *  AniList is keyless GraphQL, TMDB uses the bundled keys, Simkl needs
         *  an app ID (tracker login's, or the free one pasted below). Fixed
         *  priority Simkl -> AniList -> TMDB: first hit wins per field. */
        val ANIME_SIMKL = booleanPreferencesKey("animeMetaSimkl")
        val ANIME_ANILIST = booleanPreferencesKey("animeMetaAnilist")
        val ANIME_TMDB = booleanPreferencesKey("animeMetaTmdb")
        /** Optional Simkl app ID (free at simkl.com/developer, no login) so
         *  Simkl metadata works without connecting the Simkl tracker. */
        val ANIME_SIMKL_APP_ID = stringPreferencesKey("animeMetaSimklAppId")
        /** AioMetadata first-leg for anime (see [AioMetadata]). Off by default:
         *  it needs the user's own endpoint/key, so the user turns it on
         *  after adding those. */
        val ANIME_AIO = booleanPreferencesKey("animeMetaAio")
        /** Manga metadata: keyless AniList manga records for every title
         *  (blurbs, genres, covers). On unless the user switches it off. */
        val MANGA_ANILIST = booleanPreferencesKey("mangaMetaAnilist")
        /** Adult manhwa metadata from PornHwaDB, with the user's own key
         *  below. Off until a key is saved. */
        val ADULT_MANHWA = booleanPreferencesKey("adultManhwaMeta")
        /** The user's own PornHwaDB API key (free at pornhwadb.com — Settings
         *  → Integrations → Metadata sources says where; never bundled). */
        val PORNHWA_API_KEY = stringPreferencesKey("pornhwaApiKey")
        /** Movies & series metadata from TMDB (no login, bundled keys). */
        val VIDEO_TMDB = booleanPreferencesKey("videoMetaTmdb")
        /** AioMetadata first-leg for movies & series. Off by default: it needs
         *  the user's own endpoint/key (see [AIO_BASE_URL]). */
        val VIDEO_AIO = booleanPreferencesKey("videoMetaAio")
        /** Season & episode ordering: when on, flat season-1 lists may be cut
         *  into per-season numbering and TMDB may supply a missing list.
         *  Enrichment (names, images) never depends on this. Off by default;
         *  the user can enable it later. */
        val EPISODE_ORDERING = booleanPreferencesKey("episodeOrdering")
        /** AioMetadata backend endpoint + key (Settings -> Integrations -> Metadata sources). Blank endpoint = Aio legs skip. */
        val AIO_BASE_URL = stringPreferencesKey("aioBaseUrl")
        val AIO_API_KEY = stringPreferencesKey("aioApiKey")
        /** Engine families external metadata (Aio/TMDB/addons) may override.
         *  Absent = every family on. Off for a family = its titles keep pure
         *  extension site metadata (see [MetaSources]). */
        val META_FAMILY_EXTERNAL = stringSetPreferencesKey("metaFamilyExternal")
        /** Provider ids shown with extension-own metadata only: no TMDB /
         *  anime blank-filling, no episode renaming, no TMDB shelves. */
        val NATIVE_PROVIDERS = stringSetPreferencesKey("nativeMetadataProviders")
        val TRACKER_PROGRESS_SOURCE = stringPreferencesKey("trackerProgressSource")
        val TRACKER_RECOMMENDATIONS_SOURCE = stringPreferencesKey("trackerRecommendationsSource")
        val CS3_RECOMMENDATIONS_SOURCE = stringPreferencesKey("cs3RecommendationsSource")
        val TRACKER_CONTINUE_DAYS = intPreferencesKey("trackerContinueDays")
        val TRACKER_COMMENTS = booleanPreferencesKey("trackerComments")
        /** Key of the app-wide font (see [com.hikari.app.ui.AppFonts]). */
        val APP_FONT = stringPreferencesKey("appFont")
        /** File name (inside filesDir/fonts) of a font the user imported. */
        val APP_FONT_FILE = stringPreferencesKey("appFontFile")
        /** The imported font's own display name, for Settings. */
        val APP_FONT_LABEL = stringPreferencesKey("appFontLabel")
        /** The user's Library categories ([LibraryCategory] JSON array). */
        val LIBRARY_CATEGORIES = stringPreferencesKey("libraryCategories")
        /** uniqueId → category ids ([favoriteCategories]). */
        val FAVORITE_CATEGORIES = stringPreferencesKey("favoriteCategories")
        /** Poster & icon styling (see [com.hikari.app.ui.PosterStyle]). */
        val POSTER_BLUR = intPreferencesKey("posterBlur")
        val POSTER_CORNER = intPreferencesKey("posterCorner")
        val POSTER_SHOW_TITLES = booleanPreferencesKey("posterShowTitles")
        val POSTER_SHOW_RATINGS = booleanPreferencesKey("posterShowRatings")
        /** The movie/series tag in the poster's top-left corner. */
        val POSTER_SHOW_TYPE = booleanPreferencesKey("posterShowType")
        /** The quality tag above it ([com.hikari.app.data.TitleQuality]). */
        val POSTER_SHOW_QUALITY = booleanPreferencesKey("posterShowQuality")
        /** The Dub/Sub + latest-episode pills in the poster's top-center
         *  (CloudStream-style; shown once the title's episodes are known). */
        val POSTER_SH