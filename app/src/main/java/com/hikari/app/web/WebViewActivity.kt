package com.hikari.app.web

import android.annotation.SuppressLint
import android.app.AlertDialog
import android.app.DownloadManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.graphics.drawable.ClipDrawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.graphics.drawable.RippleDrawable
import android.net.Uri
import android.net.http.SslError
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.os.Message
import android.os.SystemClock
import android.text.Editable
import android.text.TextUtils
import android.text.TextWatcher
import android.view.Gravity
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.view.Window
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.webkit.CookieManager
import android.webkit.RenderProcessGoneDetail
import android.webkit.SslErrorHandler
import android.webkit.URLUtil
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.PopupMenu
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.core.graphics.ColorUtils
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import androidx.webkit.ServiceWorkerClientCompat
import androidx.webkit.ServiceWorkerControllerCompat
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.hikari.app.HikariApp
import com.hikari.app.cs3.FallbackResolver
import com.hikari.app.cs3.YouTubePlayables
import com.hikari.app.data.Logs
import com.hikari.app.data.RedirectAllow
import com.hikari.app.data.Site
import com.hikari.app.data.SubtitleSource
import com.hikari.app.download.DownloadKind
import com.hikari.app.download.DownloadTask
import com.hikari.app.download.DownloadsRepository
import com.hikari.app.download.sanitizeFile
import com.hikari.app.i18n.I18n
import com.hikari.app.net.AdBlocker
import com.hikari.app.net.CloudflareVerifier
import com.hikari.app.net.Http
import com.hikari.app.net.PromoGuard
import com.hikari.app.player.PlayerActivity
import com.hikari.app.tv.MouseMode
import com.hikari.app.ui.AccentStore
import com.hikari.app.ui.AppFonts
import com.hikari.app.ui.UiScale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.net.URI
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Semaphore
import java.util.concurrent.atomic.AtomicInteger

/**
 * Reconstructed high-speed browser activity with instant O(1) uBlock Origin
 * ad/popup/redirect blocking, smooth hardware-accelerated rendering, real
 * animated loading progress, error recovery + working Retry, and Prism
 * on-demand video stream extraction & download.
 */
class WebViewActivity : ComponentActivity() {

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(UiScale.wrap(newBase))
    }

    private data class BlockedEvent(
        val url: String,
        val host: String,
        val kind: String,
        val reason: String = "",
        val ts: Long = System.currentTimeMillis(),
    )

    private inner class BrowserTab(
        val id: Int,
        val webView: WebView,
    ) {
        var url: String = ""
        var title: String = ""
        var desktopMode: Boolean = false
        var isLoading: Boolean = false
        var progress: Int = 0
        var lastFailedUrl: String? = null
        var lastErrorMsg: String? = null
        var showingError: Boolean = false
        var loopTrippedKey: String? = null
        var loopTripUrl: String = ""
        var loopTripMsg: String = ""
        val blockedCount = AtomicInteger(0)
        var lastBlockedRedirectUrl: String? = null
        var lastBlockedRedirectHost: String? = null
        var lastPopupUrl: String? = null
        var lastPopupHost: String? = null
        var needsRebuild: Boolean = false
        var loadWatchdog: Runnable? = null
        var lastCosmeticHost: String? = null
        var mediaList: List<PrismMediaExtractor.MediaItem> = emptyList()
        val subtitles = LinkedHashMap<String, SubtitleSource>()
        val probedKeys = ConcurrentHashMap.newKeySet<String>()
        val liveKeys = ConcurrentHashMap.newKeySet<String>()
        val probedIframes = ConcurrentHashMap.newKeySet<String>()
        /** Hosts caught serving popups/popunders on this page. Any media
         *  sniffed from them afterwards is an ad creative by definition,
         *  and media already collected from them is purged retroactively. */
        val popupBlockedHosts = ConcurrentHashMap.newKeySet<String>()
        val activeProbes = AtomicInteger(0)
        val blockedHosts = LinkedHashSet<String>()
        val allowedHosts = LinkedHashSet<String>()
        val blockedEvents = ArrayList<BlockedEvent>()
    }

    private val nextTabId = AtomicInteger(1)
    private val tabs = ArrayList<BrowserTab>()
    private var activeTabIndex = -1

    private val currentTab: BrowserTab?
        get() = tabs.getOrNull(activeTabIndex)

    private val webView: WebView?
        get() = currentTab?.webView

    // Accent palette synced with Hikari user theme
    private var accentStart = 0xFF00B4DB.toInt()
    private var accentEnd = 0xFF7B5CFF.toInt()
    private var accentInk = Color.WHITE

    // Layout & chrome views
    private lateinit var rootView: LinearLayout
    private lateinit var contentFrame: FrameLayout
    private lateinit var webContainer: FrameLayout
    private lateinit var progressBar: ProgressBar
    private lateinit var errorOverlay: LinearLayout
    private lateinit var errorTitleTv: TextView
    private lateinit var errorDetailTv: TextView
    private lateinit var errorHostTv: TextView
    private lateinit var errorWhitelistBtn: TextView

    // Top chrome (hidden only in verify/addonConfig)
    private var topBar: LinearLayout? = null
    private var findBar: LinearLayout? = null
    private var findInput: EditText? = null
    private var findCountLabel: TextView? = null
    private var bottomBar: LinearLayout? = null
    private var expandPill: LinearLayout? = null
    private var snackBanner: LinearLayout? = null
    private var snackLabel: TextView? = null
    private var snackAction: TextView? = null

    private var lockBadge: TextView? = null
    private var hostDisplay: TextView? = null
    private var urlBar: EditText? = null
    private var clearUrlBtn: TextView? = null
    private var reloadBtn: TextView? = null
    private var shieldBtn: TextView? = null
    private var tabsBtn: TextView? = null
    private var backBtn: TextView? = null
    private var fwdBtn: TextView? = null
    private var bottomVideoBtn: TextView? = null
    private var bookmarkBtn: TextView? = null
    private var floatingVideoChip: TextView? = null
    private var toolbarCollapsed = false
    private var editingUrl = false

    // TV mouse cursor mode
    private var mouseMode = false
    private var cursorView: View? = null
    private var cursorX = 0f
    private var cursorY = 0f

    private var startUrl: String = ""
    private var initialTitle: String = ""
    private var providerId: String? = null

    @Volatile private var translateEnabled = false
    @Volatile private var verifyAllowRedirects = false
    @Volatile private var addonConfig = false
    private var autoCloseWhenCloudflarePassed = false
    private var challengeSeen = false
    private var verifyDone = false
    private var cfBlockedCount = 0
    private var noChallengePolls = 0
    private var verifyHost: String? = null
    private var renderRestarts = 0

    /** Verify-mode recovery state: a moved site may need a couple of cross-host
     *  hops, and a blank first paint deserves one reload before we give up. */
    private var verifyRedirects = 0
    private var blankRetries = 0
    private var verifyPollTask: Runnable? = null
    private var verifyDeadlineTask: Runnable? = null
    private var verifyWatchdogTask: Runnable? = null

    /** Browser-mode (globe) challenge state: while a check is on screen the
     *  chain walker and blank-page reload stay frozen, and a page that
     *  reloads itself in a loop gets stopped with a card instead of spinning. */
    @Volatile private var challengePresent = false
    @Volatile private var challengePollSeen = false
    @Volatile private var browserChallengePassed = false
    private var loadStartUrl: String? = null
    private val loadStartStamps = java.util.ArrayList<Long>()
    private var lastBlockedSnackHost: String? = null
    private var lastBlockedSnackAtMs = 0L

    private val uiHandler = Handler(Looper.getMainLooper())
    private var hideProgressTask: Runnable? = null
    private var hideSnackTask: Runnable? = null
    private var shieldBadgeTask: Runnable? = null
    private var chainPollTask: Runnable? = null
    @Volatile private var chainWalkEnabled = true
    private var chainTapCount = 0
    private var chainDeadlineMs = 0L
    private var chainSnackShown = false
    private var activePopupProbe: WebView? = null
    private var popupProbeTimeoutTask: Runnable? = null
    @Volatile private var lastUserTouchAtMs = 0L
    private val blockedSelectors = LinkedHashSet<String>()

    // Live uBlock state (synchronized instantly on manual actions)
    @Volatile private var adEnabled = true
    @Volatile private var adEngine: AdBlocker.Engine? = null
    @Volatile private var manualBlackImmediate: Set<String> = emptySet()
    @Volatile private var manualWhiteImmediate: Set<String> = emptySet()
    @Volatile private var redirectProtection = true
    @Volatile private var popupProtection = true
    @Volatile private var allowedRedirectHosts: Set<String> = RedirectAllow.now()
    @Volatile private var popupAllowHosts: Set<String> = emptySet()
    @Volatile private var popupBlockHosts: Set<String> = emptySet()
    @Volatile private var savedSites: List<Site> = emptyList()

    private data class AdSyncState(
        val enabled: Boolean,
        val lists: List<AdBlocker.HostList>,
        val manualBlock: List<String>,
        val manualWhite: List<String>,
    )

    private var activeUblockRefresh: (() -> Unit)? = null
    private var activeVideoRefresh: (() -> Unit)? = null

    private var customView: View? = null
    private var customViewCallback: WebChromeClient.CustomViewCallback? = null
    private var fileChooserCallback: ValueCallback<Array<Uri>>? = null

    @Volatile private var lastSnackAt = 0L

    private fun isBrowserChromeEnabled(): Boolean =
        !autoCloseWhenCloudflarePassed && !addonConfig

    private fun currentPageHost(tab: BrowserTab? = currentTab): String? = runCatching {
        URI(tab?.url?.takeIf { it.isNotBlank() } ?: startUrl).host
            ?.trim()?.trimEnd('.')?.lowercase(Locale.ROOT)
    }.getOrNull()

    private fun isSameSite(host: String, current: String): Boolean {
        val h = host.lowercase(Locale.ROOT)
        val c = current.lowercase(Locale.ROOT)
        if (h == c || h.endsWith(".$c") || c.endsWith(".$h")) return true
        val hp = h.split('.')
        val cp = c.split('.')
        if (hp.size >= 2 && cp.size >= 2) {
            val hRoot = hp.takeLast(2).joinToString(".")
            val cRoot = cp.takeLast(2).joinToString(".")
            if (hRoot == cRoot && hRoot.length >= 5) return true
        }
        return false
    }

    private fun isSearchOrAuthInfra(host: String?): Boolean {
        if (host.isNullOrBlank()) return false
        val h = host.lowercase(Locale.ROOT)
        return h == "google.com" || h.endsWith(".google.com") ||
            h.startsWith("www.google.") || h.startsWith("accounts.google.") ||
            h.startsWith("consent.google.") ||
            h == "duckduckgo.com" || h.endsWith(".duckduckgo.com") ||
            h == "bing.com" || h.endsWith(".bing.com") ||
            h == "search.brave.com" ||
            h == "cloudflare.com" || h.endsWith(".cloudflare.com") ||
            h.endsWith(".cloudflareinsights.com") ||
            h == "hcaptcha.com" || h.endsWith(".hcaptcha.com") ||
            h == "recaptcha.net" || h.endsWith(".recaptcha.net")
    }

    private fun isManuallyBlacklisted(host: String?): Boolean {
        if (host.isNullOrBlank()) return false
        if (AdBlocker.matches(host, manualWhiteImmediate)) return false
        return AdBlocker.matches(host, manualBlackImmediate) ||
            AdBlocker.matches(host, popupBlockHosts) ||
            adEngine?.manualBlocked?.let { AdBlocker.matches(host, it) } == true
    }

    /** True when [url]'s host was caught serving a popup/popunder on this
     *  tab's page (see recordBlockedEvent). The page's own host never
     *  counts, so a whitelisted/same-host site keeps its real video. */
    private fun isPopupBlockedHost(tab: BrowserTab, url: String): Boolean {
        if (tab.popupBlockedHosts.isEmpty()) return false
        val h = runCatching { URI(url).host?.lowercase(Locale.ROOT) }.getOrNull().orEmpty()
        if (h.isEmpty() || h == currentPageHost(tab)) return false
        return tab.popupBlockedHosts.any { h == it || h.endsWith(".$it") }
    }

    private fun isSiteWhitelistedNow(pageHost: String?): Boolean {
        if (!adEnabled) return true
        if (pageHost.isNullOrBlank()) return false
        if (AdBlocker.matches(pageHost, manualWhiteImmediate)) return true
        return adEngine?.isSiteWhitelisted(pageHost) == true
    }

    /**
     * Ask the window for the panel's highest refresh rate (120Hz-class).
     * Android only grants it when the system display setting allows it and
     * the device is not throttling; the app can request, never force.
     */
    private fun applyMaxRefreshRate() {
        runCatching {
            @Suppress("DEPRECATION")
            val dm = windowManager.defaultDisplay ?: return@runCatching
            val maxRate = dm.supportedModes.maxOfOrNull { it.refreshRate } ?: return@runCatching
            if (maxRate <= 60.5f) return@runCatching
            val attrs = window.attributes
            attrs.preferredRefreshRate = maxRate
            window.attributes = attrs
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        window.requestFeature(Window.FEATURE_NO_TITLE)
        super.onCreate(savedInstanceState)
        applyMaxRefreshRate()
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        hideSystemBars()

        val rawStart = intent.getStringExtra("url")?.takeIf { it.isNotBlank() } ?: "https://www.google.com"
        startUrl = rawStart
        initialTitle = intent.getStringExtra("title").orEmpty().ifBlank { rawStart }
        autoCloseWhenCloudflarePassed = intent.getBooleanExtra("autoCloseWhenCloudflarePassed", false)
        verifyHost = intent.getStringExtra("verifyHost")
        verifyAllowRedirects = intent.getBooleanExtra("verifyAllowRedirects", false)
        addonConfig = intent.getBooleanExtra("stremioConfig", false)
        providerId = intent.getStringExtra("providerId")
        renderRestarts = intent.getIntExtra("renderRestarts", 0)
        val forceTranslate = intent.getBooleanExtra("translate", false)

        Logs.log(
            "WebView",
            "open \"$startUrl\" (title=\"$initialTitle\", verifyHost=${verifyHost ?: "-"}, " +
                "autoClose=$autoCloseWhenCloudflarePassed, addonConfig=$addonConfig, " +
                "ua=\"${runCatching { (application as HikariApp).effectiveWebViewUa() }.getOrDefault("?")}\")",
        )

        if (PromoGuard.isDonationUrl(startUrl)) {
            Toast.makeText(this, "Blocked a donation page", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        val initialWebView = try {
            WebView(this)
        } catch (t: Throwable) {
            Logs.log("WebView", "No usable system WebView ($t)")
            Toast.makeText(
                this,
                I18n.t("This device has no web browser (WebView), so this page can't be opened"),
                Toast.LENGTH_LONG,
            ).show()
            finish()
            return
        }

        val acc = AccentStore.app(this)
        accentStart = argbOf(acc.start)
        accentEnd = argbOf(acc.end)
        accentInk = if (ColorUtils.calculateLuminance(accentStart) > 0.52) 0xFF0A0D14.toInt() else Color.WHITE

        // Zero-I/O startup engine (<1ms) so initial page loads immediately with full uBlock defaults!
        adEngine = AdBlocker.fastEngine()

        buildBrowserUi()
        // Same-page return: if this activity is being recreated (process
        // death while the player was in front, or a config change the
        // manifest does not absorb), restore the exact tabs/history the
        // user was on instead of reloading the intent's start URL (the
        // homepage) from scratch. Verify/addon flows always start fresh.
        val restoredState = savedInstanceState != null &&
            !autoCloseWhenCloudflarePassed && !addonConfig &&
            restoreTabs(savedInstanceState, initialWebView)
        if (!restoredState) {
            openInitialTab(initialWebView, startUrl, initialTitle)
        }
        if (autoCloseWhenCloudflarePassed) {
            scheduleVerifyFallbacks()
        } else if (verifyHost != null) {
            pollBrowserChallenge()
        }
        if (!autoCloseWhenCloudflarePassed &&
            WebViewFeature.isFeatureSupported(WebViewFeature.SERVICE_WORKER_BASIC_USAGE) &&
            WebViewFeature.isFeatureSupported(WebViewFeature.SERVICE_WORKER_SHOULD_INTERCEPT_REQUEST)
        ) {
            runCatching {
                ServiceWorkerControllerCompat.getInstance().setServiceWorkerClient(
                    object : ServiceWorkerClientCompat() {
                        override fun shouldInterceptRequest(request: WebResourceRequest): WebResourceResponse? {
                            val tab = currentTab ?: return null
                            return interceptWebRequest(tab, request)
                        }
                    },
                )
            }
        }
        observeSettingsAndAdBlockerAsync(forceTranslate)

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                handleBackNavigation()
            }
        })
    }

    /**
     * Persists every tab's URL/title/desktop flag plus its WebView history
     * bundle, so returning from the player (or coming back after the
     * process was killed under memory pressure) lands on the SAME page —
     * including its in-page history — instead of the start URL.
     */
    override fun onSaveInstanceState(outState: Bundle) {
        // On the way OUT (back / close / finish) Chromium's saveState() is
        // pure teardown cost on the main thread and can block the UI long
        // enough to look frozen. Rotation/config changes still save normally.
        if (isFinishing) {
            super.onSaveInstanceState(outState)
            return
        }
        super.onSaveInstanceState(outState)
        if (autoCloseWhenCloudflarePassed || addonConfig) return
        runCatching {
            // Only live, attached WebViews can serialise a history bundle; a
            // tab flagged for rebuild has already been destroyed.
            val saveTabs = tabs.take(MAX_SAVED_TABS)
                .filter { !it.needsRebuild && runCatching { it.webView.isAttachedToWindow }.getOrDefault(false) }
            outState.putInt(STATE_TAB_COUNT, saveTabs.size)
            outState.putInt(STATE_ACTIVE_TAB, activeTabIndex.coerceIn(0, (saveTabs.size - 1).coerceAtLeast(0)))
            saveTabs.forEachIndexed { i, t ->
                outState.putString("tab_url_$i", t.url)
                outState.putString("tab_title_$i", t.title)
                outState.putBoolean("tab_desktop_$i", t.desktopMode)
                val tb = Bundle()
                runCatching {
                    t.webView.saveState(tb)
                    outState.putBundle("tab_state_$i", tb)
                }
            }
        }
    }

    /** Rebuilds tabs saved by [onSaveInstanceState]. Returns false when
     *  there is nothing usable to restore (caller opens the start URL).
     *  Consumes [firstWebView] for the first restored tab so no WebView
     *  is leaked on the fresh-open path. */
    private fun restoreTabs(state: Bundle?, firstWebView: WebView): Boolean {
        if (state == null) return false
        val count = state.getInt(STATE_TAB_COUNT, 0)
        if (count <= 0) return false
        var usedFirst = false
        for (i in 0 until count) {
            val url = state.getString("tab_url_$i").orEmpty()
            if (url.isBlank()) continue
            val wv = if (!usedFirst) {
                usedFirst = true
                firstWebView
            } else {
                runCatching { WebView(this) }.getOrNull() ?: continue
            }
            val tab = BrowserTab(nextTabId.getAndIncrement(), wv).apply {
                this.url = url
                this.title = state.getString("tab_title_$i").orEmpty().ifBlank { url }
                this.desktopMode = state.getBoolean("tab_desktop_$i", false)
            }
            configureTabWebView(tab)
            tabs.add(tab)
            // Restore full back/forward history when available; switchToTab
            // falls back to loading the saved URL when the restored
            // WebView has no current page (state lost under pressure).
            state.getBundle("tab_state_$i")?.let { tb ->
                runCatching { wv.restoreState(tb) }
            }
        }
        if (tabs.isEmpty()) return false
        val active = state.getInt(STATE_ACTIVE_TAB, 0).coerceIn(0, tabs.lastIndex)
        switchToTab(active)
        Logs.log("WebView", "restored ${tabs.size} tab(s) after recreate (active=$active url=${tabs[active].url.take(90)})")
        return true
    }

    private fun handleBackNavigation() {
        val tab = currentTab
        when {
            customView != null -> hideCustomView()
            editingUrl -> exitUrlEditMode()
            findBar?.visibility == View.VISIBLE -> toggleFindBar(false)
            tab != null && tab.showingError && !runCatching { tab.webView.canGoBack() }.getOrDefault(false) -> {
                if (tabs.size > 1) closeTab(tabs.indexOf(tab)) else finish()
            }
            tab != null && !tab.needsRebuild && runCatching { tab.webView.canGoBack() }.getOrDefault(false) -> {
                hideErrorOverlay(tab)
                tab.webView.visibility = View.VISIBLE
                tab.isLoading = true
                showProgress(15)
                scheduleLoadWatchdog(tab)
                // Do not call stopLoading() synchronously before goBack(): it can cancel
                // pending Chromium IPC and wedge navigation into a blank/black view.
                tab.webView.goBack()
            }
            tabs.size > 1 && tab != null -> closeTab(tabs.indexOf(tab))
            else -> finish()
        }
    }

    // ---- UI Construction ------------------------------------------------

    private fun buildBrowserUi() {
        rootView = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(0xFF0B0E18.toInt())
        }

        // Proper ClipDrawable progress bar so 0..100 fills smoothly
        progressBar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            progress = 0
            visibility = View.GONE
            val bg = GradientDrawable().apply { setColor(0x1EFFFFFF) }
            val fill = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(accentStart, accentEnd),
            )
            val clip = ClipDrawable(fill, Gravity.START, ClipDrawable.HORIZONTAL)
            progressDrawable = LayerDrawable(arrayOf(bg, clip)).apply {
                setId(0, android.R.id.background)
                setId(1, android.R.id.progress)
            }
        }

        webContainer = FrameLayout(this).apply {
            setBackgroundColor(0xFF0D111A.toInt())
        }

        errorOverlay = buildErrorOverlay()

        floatingVideoChip = TextView(this).apply {
            text = "\u25B6 Watch"
            textSize = 12.5f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(accentInk)
            gravity = Gravity.CENTER
            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(accentStart, accentEnd),
            ).apply {
                cornerRadius = dp(20).toFloat()
                setStroke(dp(1), 0x44FFFFFF)
            }
            elevation = dp(8).toFloat()
            setPadding(dp(14), dp(8), dp(14), dp(8))
            visibility = View.GONE
            isClickable = true
            setOnClickListener { openPrismVideoSheet() }
        }

        snackBanner = buildSnackBanner()

        contentFrame = FrameLayout(this).apply {
            addView(
                webContainer,
                FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT),
            )
            addView(
                errorOverlay,
                FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT),
            )
            addView(
                snackBanner,
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL,
                ).apply {
                    bottomMargin = dp(14)
                    leftMargin = dp(16)
                    rightMargin = dp(16)
                },
            )
            addView(
                floatingVideoChip,
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    Gravity.BOTTOM or Gravity.END,
                ).apply {
                    rightMargin = dp(14)
                    bottomMargin = dp(16)
                },
            )
        }

        if (isBrowserChromeEnabled()) {
            val top = buildTopBar()
            topBar = top
            rootView.addView(top, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

            val find = buildFindBar()
            findBar = find
            rootView.addView(find, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

            rootView.addView(progressBar, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(3)))
            rootView.addView(contentFrame, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

            val bottom = buildBottomBar()
            bottomBar = bottom
            rootView.addView(bottom, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

            val pill = buildCollapsedPill()
            expandPill = pill
            contentFrame.addView(
                pill,
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    Gravity.TOP or Gravity.END,
                ).apply { topMargin = dp(10); rightMargin = dp(10) },
            )
        } else {
            rootView.addView(progressBar, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(3)))
            rootView.addView(contentFrame, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
            val miniMenu = TextView(this).apply {
                text = "\u22EF"
                textSize = 18f
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER
                background = pillBg(0x99121726.toInt(), 0x33FFFFFF, 16)
                setPadding(dp(10), dp(4), dp(10), dp(4))
                isClickable = true
                setOnClickListener { showMenu(it) }
            }
            contentFrame.addView(
                miniMenu,
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    Gravity.TOP or Gravity.END,
                ).apply { topMargin = dp(8); rightMargin = dp(8) },
            )
        }

        AppFonts.applyToViewTree(rootView, AppFonts.appTypeface(this))
        setContentView(rootView)

        mouseMode = MouseMode.enabled
        if (mouseMode) showCursor(center = true)
    }

    private fun buildTopBar(): LinearLayout {
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(0xFF0E1322.toInt())
            setPadding(dp(10), dp(8), dp(8), dp(8))
        }

        val omniCard = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = pillBg(0xFF171F36.toInt(), 0x26FFFFFF, 22)
            setPadding(dp(12), dp(5), dp(6), dp(5))
            minimumHeight = dp(40)
            isClickable = true
            setOnClickListener { enterUrlEditMode() }
        }

        lockBadge = TextView(this).apply {
            text = "\uD83D\uDD12"
            textSize = 12f
            includeFontPadding = false
            setTextColor(0xFF4ADE80.toInt())
            setPadding(0, 0, dp(6), 0)
        }

        hostDisplay = TextView(this).apply {
            text = shortHostLabel(startUrl)
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }

        urlBar = EditText(this).apply {
            hint = I18n.t("Search Google or enter URL")
            setHintTextColor(0x8894A3B8.toInt())
            setTextColor(Color.WHITE)
            textSize = 13.5f
            background = null
            setSingleLine(true)
            imeOptions = EditorInfo.IME_ACTION_GO
            visibility = View.GONE
            setPadding(0, dp(2), dp(4), dp(2))
            setOnEditorActionListener { _, actionId, event ->
                val enter = event?.keyCode == KeyEvent.KEYCODE_ENTER && event.action == KeyEvent.ACTION_DOWN
                if (actionId == EditorInfo.IME_ACTION_GO || actionId == EditorInfo.IME_ACTION_SEARCH ||
                    actionId == EditorInfo.IME_ACTION_DONE || enter
                ) {
                    navigateFromOmniBar(text?.toString().orEmpty())
                    true
                } else false
            }
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, st: Int, c: Int, a: Int) {}
                override fun onTextChanged(s: CharSequence?, st: Int, b: Int, c: Int) {}
                override fun afterTextChanged(s: Editable?) {
                    if (editingUrl) {
                        clearUrlBtn?.visibility = if (s.isNullOrEmpty()) View.GONE else View.VISIBLE
                    }
                }
            })
            setOnFocusChangeListener { _, hasFocus ->
                if (!hasFocus && editingUrl) exitUrlEditMode()
            }
        }

        clearUrlBtn = TextView(this).apply {
            text = "\u2715"
            textSize = 13f
            setTextColor(0xFF94A3B8.toInt())
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(4), dp(6), dp(4))
            visibility = View.GONE
            isClickable = true
            setOnClickListener { urlBar?.setText("") }
        }

        reloadBtn = TextView(this).apply {
            text = "\u21BB"
            textSize = 16f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(0xFFE2E8F0.toInt())
            gravity = Gravity.CENTER
            minimumWidth = dp(32)
            minimumHeight = dp(32)
            background = ripplePill(Color.TRANSPARENT, 0, 16)
            isClickable = true
            setOnClickListener {
                val tab = currentTab ?: return@setOnClickListener
                if (tab.isLoading) {
                    tab.webView.stopLoading()
                    tab.isLoading = false
                    updateChromeState()
                } else if (tab.showingError) {
                    retryCurrentTab()
                } else {
                    tab.webView.reload()
                }
            }
        }

        omniCard.addView(lockBadge, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        omniCard.addView(hostDisplay, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        omniCard.addView(urlBar, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        omniCard.addView(clearUrlBtn)
        omniCard.addView(reloadBtn)

        shieldBtn = TextView(this).apply {
            text = "\u26E8 0"
            textSize = 11.5f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(0xFF4ADE80.toInt())
            background = ripplePill(0x224ADE80, 0x554ADE80, 14)
            gravity = Gravity.CENTER
            minimumHeight = dp(34)
            setPadding(dp(9), dp(5), dp(9), dp(5))
            isClickable = true
            setOnClickListener { openUBlockSheet() }
        }

        tabsBtn = TextView(this).apply {
            text = "1"
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            background = ripplePill(0xFF1B2440.toInt(), 0x55FFFFFF, 9)
            gravity = Gravity.CENTER
            minimumWidth = dp(30)
            minimumHeight = dp(32)
            setPadding(dp(6), dp(4), dp(6), dp(4))
            isClickable = true
            setOnClickListener { openTabSwitcherSheet() }
        }

        val moreBtn = TextView(this).apply {
            text = "\u22EE"
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            minimumWidth = dp(30)
            minimumHeight = dp(34)
            background = ripplePill(Color.TRANSPARENT, 0, 16)
            isClickable = true
            setOnClickListener { showMenu(it) }
        }

        bar.addView(omniCard, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        bar.addView(shieldBtn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            leftMargin = dp(6)
        })
        bar.addView(tabsBtn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            leftMargin = dp(5)
        })
        bar.addView(moreBtn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            leftMargin = dp(2)
        })
        return bar
    }

    private fun buildBottomBar(): LinearLayout {
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(0xFF0E1322.toInt())
            setPadding(dp(8), dp(5), dp(8), dp(6))
        }

        fun navIcon(label: String, desc: String, onClick: () -> Unit): TextView =
            TextView(this).apply {
                text = label
                contentDescription = desc
                textSize = 17f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER
                minimumHeight = dp(36)
                background = ripplePill(Color.TRANSPARENT, 0, 12)
                isClickable = true
                setOnClickListener { onClick() }
            }

        backBtn = navIcon("\u2039", I18n.t("Back")) {
            val tab = currentTab ?: return@navIcon
            if (!tab.needsRebuild && runCatching { tab.webView.canGoBack() }.getOrDefault(false)) {
                hideErrorOverlay(tab)
                tab.webView.visibility = View.VISIBLE
                tab.isLoading = true
                showProgress(15)
                scheduleLoadWatchdog(tab)
                tab.webView.goBack()
            }
        }
        fwdBtn = navIcon("\u203A", I18n.t("Forward")) {
            val tab = currentTab ?: return@navIcon
            if (!tab.needsRebuild && runCatching { tab.webView.canGoForward() }.getOrDefault(false)) {
                hideErrorOverlay(tab)
                tab.webView.visibility = View.VISIBLE
                tab.isLoading = true
                showProgress(15)
                scheduleLoadWatchdog(tab)
                tab.webView.goForward()
            }
        }
        bottomVideoBtn = TextView(this).apply {
            text = "\u25B6 Videos"
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(0xFFCBD5E1.toInt())
            gravity = Gravity.CENTER
            background = ripplePill(0xFF17203A.toInt(), 0x2FFFFFFF, 16)
            setPadding(dp(12), dp(6), dp(12), dp(6))
            isClickable = true
            setOnClickListener { openPrismVideoSheet() }
        }
        bookmarkBtn = navIcon("\u2606", I18n.t("Bookmark")) {
            toggleBookmarkCurrentSite()
        }
        val newTabIcon = navIcon("\uFF0B", I18n.t("New tab")) {
            openNewTab("https://www.google.com", "Google", currentTab?.desktopMode ?: false)
        }

        bar.addView(backBtn, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        bar.addView(fwdBtn, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        bar.addView(bottomVideoBtn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            leftMargin = dp(4); rightMargin = dp(4)
        })
        bar.addView(bookmarkBtn, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        bar.addView(newTabIcon, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        return bar
    }

    private fun buildErrorOverlay(): LinearLayout {
        val overlay = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(0xFF0D111C.toInt())
            setPadding(dp(24), dp(24), dp(24), dp(24))
            visibility = View.GONE
            isClickable = true
        }
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            background = pillBg(0xFF141B2D.toInt(), 0x2EFFFFFF, 18)
            setPadding(dp(22), dp(22), dp(22), dp(22))
        }
        card.addView(TextView(this).apply {
            text = "\u26A0"
            textSize = 28f
            setTextColor(0xFFFBBF24.toInt())
            gravity = Gravity.CENTER
        })
        errorTitleTv = TextView(this).apply {
            text = I18n.t("Page couldn't load")
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, dp(4))
        }
        errorHostTv = TextView(this).apply {
            textSize = 13f
            setTextColor(accentStart)
            gravity = Gravity.CENTER
            maxLines = 2
            ellipsize = TextUtils.TruncateAt.END
        }
        errorDetailTv = TextView(this).apply {
            textSize = 12f
            setTextColor(0xFF94A3B8.toInt())
            gravity = Gravity.CENTER
            setPadding(0, dp(6), 0, dp(16))
        }
        val btnRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        val backErrBtn = TextView(this).apply {
            text = I18n.t("Go Back")
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            background = ripplePill(0xFF212B48.toInt(), 0x33FFFFFF, 12)
            setPadding(dp(16), dp(10), dp(16), dp(10))
            isClickable = true
            setOnClickListener { handleBackNavigation() }
        }
        val retryBtn = TextView(this).apply {
            text = "\u21BB  " + I18n.t("Retry")
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(accentInk)
            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(accentStart, accentEnd),
            ).apply { cornerRadius = dp(12).toFloat() }
            setPadding(dp(20), dp(10), dp(20), dp(10))
            isClickable = true
            setOnClickListener { retryCurrentTab() }
        }
        btnRow.addView(backErrBtn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            rightMargin = dp(10)
        })
        btnRow.addView(retryBtn)

        errorWhitelistBtn = TextView(this).apply {
            text = I18n.t("Disable uBlock on this site & Retry")
            textSize = 12f
            setTextColor(0xFFFBBF24.toInt())
            setPadding(dp(12), dp(12), dp(12), dp(4))
            isClickable = true
            setOnClickListener {
                val tab = currentTab ?: return@setOnClickListener
                val host = currentPageHost(tab) ?: return@setOnClickListener
                // Optimistic: mark it whitelisted in memory and repaint now,
                // then persist — the error screen's retry no longer waits on
                // a DataStore write before it turns the shield off.
                manualWhiteImmediate = manualWhiteImmediate + host
                manualBlackImmediate = manualBlackImmediate - host
                updateChromeState()
                retryCurrentTab()
                lifecycleScope.launch(Dispatchers.IO) {
                    runCatching { AdBlocker.addToWhitelist(applicationContext as HikariApp, host) }
                    val rebuilt = AdBlocker.currentEngineOrNull()
                    if (rebuilt != null) adEngine = rebuilt
                }
            }
        }

        card.addView(errorTitleTv)
        card.addView(errorHostTv)
        card.addView(errorDetailTv)
        card.addView(btnRow)
        card.addView(errorWhitelistBtn)
        if (autoCloseWhenCloudflarePassed || verifyHost != null) {
            // Never trap the user on a white verification page: if the site
            // moved or its check cannot run, they can go on and let the
            // extension try with the cookies it did collect.
            card.addView(TextView(this).apply {
                text = I18n.t("Continue anyway")
                textSize = 12.5f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(0xFF93C5FD.toInt())
                setPadding(dp(12), dp(6), dp(12), dp(10))
                isClickable = true
                setOnClickListener {
                    if (autoCloseWhenCloudflarePassed) {
                        verifyDone = true
                        finish()
                    } else {
                        val t = currentTab ?: return@setOnClickListener
                        hideErrorOverlay(t)
                        t.webView.visibility = View.VISIBLE
                        if (!loadBlockedRedirect(t)) {
                            chainTapCount = 0
                            chainDeadlineMs = 0L
                            t.webView.reload()
                        }
                    }
                }
            })
        }
        overlay.addView(card, LinearLayout.LayoutParams(dp(330), ViewGroup.LayoutParams.WRAP_CONTENT))
        return overlay
    }

    private fun buildSnackBanner(): LinearLayout {
        val pill = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = pillBg(0xEB141A2C.toInt(), 0x44FFFFFF, 18)
            elevation = dp(10).toFloat()
            setPadding(dp(14), dp(8), dp(10), dp(8))
            visibility = View.GONE
        }
        snackLabel = TextView(this).apply {
            textSize = 12f
            setTextColor(Color.WHITE)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
        snackAction = TextView(this).apply {
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(accentStart)
            setPadding(dp(10), dp(2), dp(4), dp(2))
            isClickable = true
        }
        pill.addView(snackLabel, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        pill.addView(snackAction)
        return pill
    }

    private fun showTransientSnack(message: String, actionText: String? = null, onAction: (() -> Unit)? = null) {
        val now = System.currentTimeMillis()
        if (actionText == null && now - lastSnackAt < 2500L) return
        lastSnackAt = now
        runOnUiThread {
            val sb = snackBanner ?: return@runOnUiThread
            snackLabel?.text = message
            if (actionText != null && onAction != null) {
                snackAction?.visibility = View.VISIBLE
                snackAction?.text = actionText
                snackAction?.setOnClickListener {
                    sb.visibility = View.GONE
                    onAction()
                }
            } else {
                snackAction?.visibility = View.GONE
            }
            sb.visibility = View.VISIBLE
            hideSnackTask?.let { uiHandler.removeCallbacks(it) }
            val r = Runnable { sb.visibility = View.GONE }
            hideSnackTask = r
            uiHandler.postDelayed(r, 3400L)
        }
    }

    private fun buildFindBar(): LinearLayout {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(0xFF141B30.toInt())
            setPadding(dp(10), dp(6), dp(8), dp(6))
            visibility = View.GONE
        }
        val input = EditText(this).apply {
            hint = I18n.t("Find in page…")
            setHintTextColor(0x8894A3B8.toInt())
            setTextColor(Color.WHITE)
            textSize = 13.5f
            setSingleLine(true)
            background = pillBg(0xFF1D2645.toInt(), 0x33FFFFFF, 10)
            setPadding(dp(10), dp(6), dp(10), dp(6))
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                    webView?.findAllAsync(s?.toString().orEmpty())
                }
                override fun afterTextChanged(s: Editable?) {}
            })
        }
        findInput = input
        val count = TextView(this).apply {
            text = "0/0"
            textSize = 12f
            setTextColor(0xBBFFFFFF.toInt())
            setPadding(dp(8), 0, dp(8), 0)
        }
        findCountLabel = count
        fun fbtn(txt: String, onClick: () -> Unit) = TextView(this).apply {
            text = txt
            textSize = 15f
            setTextColor(Color.WHITE)
            setPadding(dp(8), dp(4), dp(8), dp(4))
            isClickable = true
            setOnClickListener { onClick() }
        }
        row.addView(input, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        row.addView(count)
        row.addView(fbtn("\u2191") { webView?.findNext(false) })
        row.addView(fbtn("\u2193") { webView?.findNext(true) })
        row.addView(fbtn("\u2715") { toggleFindBar(false) })
        return row
    }

    private fun buildCollapsedPill(): LinearLayout {
        val pill = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = pillBg(0xCC11162B.toInt(), 0x44FFFFFF, 18)
            setPadding(dp(10), dp(5), dp(10), dp(5))
            visibility = View.GONE
            elevation = dp(6).toFloat()
        }
        pill.addView(TextView(this).apply {
            text = "\u25BC Bar"
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            setPadding(dp(4), dp(2), dp(8), dp(2))
            isClickable = true
            setOnClickListener { setToolbarCollapsed(false) }
        })
        pill.addView(TextView(this).apply {
            text = "\u26E8"
            textSize = 13f
            setTextColor(0xFF4ADE80.toInt())
            setPadding(dp(6), dp(2), dp(6), dp(2))
            isClickable = true
            setOnClickListener { openUBlockSheet() }
        })
        pill.addView(TextView(this).apply {
            text = "\u22EF"
            textSize = 16f
            setTextColor(Color.WHITE)
            setPadding(dp(6), dp(2), dp(4), dp(2))
            isClickable = true
            setOnClickListener { showMenu(it) }
        })
        attachDragSupport(pill)
        return pill
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun attachDragSupport(view: View) {
        var downX = 0f
        var downY = 0f
        var startRight = 0
        var startTop = 0
        var dragging = false
        val slop = ViewConfiguration.get(this).scaledTouchSlop
        view.setOnTouchListener { v, e ->
            val lp = v.layoutParams as? FrameLayout.LayoutParams ?: return@setOnTouchListener false
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = e.rawX
                    downY = e.rawY
                    startRight = lp.rightMargin
                    startTop = lp.topMargin
                    dragging = false
                    false
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = e.rawX - downX
                    val dy = e.rawY - downY
                    if (!dragging && (kotlin.math.abs(dx) > slop || kotlin.math.abs(dy) > slop)) {
                        dragging = true
                    }
                    if (dragging) {
                        val maxR = (contentFrame.width - v.width).coerceAtLeast(0)
                        val maxT = (contentFrame.height - v.height).coerceAtLeast(0)
                        lp.rightMargin = (startRight - dx.toInt()).coerceIn(0, maxR)
                        lp.topMargin = (startTop + dy.toInt()).coerceIn(0, maxT)
                        v.layoutParams = lp
                    }
                    dragging
                }
                MotionEvent.ACTION_UP -> {
                    if (dragging) {
                        dragging = false
                        true
                    } else false
                }
                else -> false
            }
        }
    }

    private fun enterUrlEditMode() {
        val tab = currentTab ?: return
        editingUrl = true
        hostDisplay?.visibility = View.GONE
        urlBar?.visibility = View.VISIBLE
        val u = tab.url.ifBlank { startUrl }
        urlBar?.setText(u)
        urlBar?.setSelection(0, u.length)
        urlBar?.requestFocus()
        clearUrlBtn?.visibility = if (u.isNotEmpty()) View.VISIBLE else View.GONE
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        urlBar?.let { imm?.showSoftInput(it, InputMethodManager.SHOW_IMPLICIT) }
    }

    private fun exitUrlEditMode() {
        editingUrl = false
        urlBar?.clearFocus()
        urlBar?.visibility = View.GONE
        clearUrlBtn?.visibility = View.GONE
        hostDisplay?.visibility = View.VISIBLE
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        urlBar?.let { imm?.hideSoftInputFromWindow(it.windowToken, 0) }
        updateChromeState()
    }

    private fun navigateFromOmniBar(rawInput: String) {
        val trimmed = rawInput.trim()
        exitUrlEditMode()
        if (trimmed.isEmpty()) return
        val target = when {
            trimmed.startsWith("http://", true) || trimmed.startsWith("https://", true) -> trimmed
            !trimmed.contains(' ') && trimmed.contains('.') -> "https://$trimmed"
            else -> "https://www.google.com/search?q=" + URLEncoder.encode(trimmed, "UTF-8")
        }
        val tab = currentTab ?: return
        hideErrorOverlay(tab)
        val host = runCatching { URI(target).host?.lowercase(Locale.ROOT) }.getOrNull()
        if (!host.isNullOrBlank()) {
            allowedRedirectHosts = allowedRedirectHosts + host
        }
        chainTapCount = 0
        chainDeadlineMs = 0L
        tab.webView.loadUrl(target)
    }

    private fun retryCurrentTab() {
        val tab = currentTab ?: return
        hideErrorOverlay(tab)
        tab.isLoading = true
        tab.progress = 10
        updateChromeState()
        // A blocked redirect is why the page is white: retrying the origin
        // URL just re-blocks forever. Load the blocked target itself, with
        // its host allowed — exactly what typing it in the omnibox does.
        if (loadBlockedRedirect(tab)) return
        val target = tab.lastFailedUrl?.takeIf { it.isNotBlank() }
            ?: tab.url.takeIf { it.isNotBlank() && it != "about:blank" }
            ?: startUrl
        chainTapCount = 0
        chainDeadlineMs = 0L
        tab.webView.loadUrl(target)
    }

    private fun showErrorOverlay(tab: BrowserTab, failedUrl: String?, reason: String) {
        tab.lastFailedUrl = failedUrl ?: tab.url
        tab.lastErrorMsg = reason
        tab.showingError = true
        if (tab === currentTab) {
            errorHostTv.text = shortHostLabel(failedUrl ?: tab.url)
            errorDetailTv.text = reason
            errorWhitelistBtn.visibility = if (isSiteWhitelistedNow(currentPageHost(tab))) View.GONE else View.VISIBLE
            errorOverlay.visibility = View.VISIBLE
            tab.webView.visibility = View.INVISIBLE
        }
    }

    private fun hideErrorOverlay(tab: BrowserTab) {
        tab.showingError = false
        tab.lastErrorMsg = null
        // A hide reached from a user action (Retry / Continue / Back /
        // omnibox / tab switch) is the only legitimate exit from a tripped
        // loop guard, so the trip state is cleared here. Automatic hides
        // (page start/commit/finish) are guarded by loopTrippedKey at their
        // call sites and never reach this while tripped — that was the bug:
        // the trip showed the card and the same onPageStarted immediately
        // hid it again, forever.
        val wasTripped = tab.loopTrippedKey != null
        tab.loopTrippedKey = null
        tab.loopTripUrl = ""
        tab.loopTripMsg = ""
        if (wasTripped) {
            loadStartStamps.clear()
            loadStartUrl = null
        }
        if (tab === currentTab) {
            errorOverlay.visibility = View.GONE
            tab.webView.visibility = View.VISIBLE
        }
    }

    private fun setToolbarCollapsed(collapsed: Boolean) {
        toolbarCollapsed = collapsed
        val vis = if (collapsed) View.GONE else View.VISIBLE
        topBar?.visibility = vis
        bottomBar?.visibility = vis
        expandPill?.visibility = if (collapsed) View.VISIBLE else View.GONE
        if (collapsed) toggleFindBar(false)
    }

    private fun toggleFindBar(show: Boolean) {
        val fb = findBar ?: return
        if (show) {
            fb.visibility = View.VISIBLE
            findInput?.requestFocus()
            val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
            imm?.showSoftInput(findInput, InputMethodManager.SHOW_IMPLICIT)
        } else {
            fb.visibility = View.GONE
            webView?.clearMatches()
            findCountLabel?.text = "0/0"
            val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
            imm?.hideSoftInputFromWindow(fb.windowToken, 0)
        }
    }

    // ---- Async Settings & Reactive uBlock Sync (Never blocks startup!) ----

    private fun observeSettingsAndAdBlockerAsync(forceTranslate: Boolean) {
        val app = applicationContext as HikariApp
        lifecycleScope.launch(Dispatchers.IO) {
            UserscriptManager.reload(app)
            blockedSelectors.clear()
            blockedSelectors += app.elementBlocks
            runCatching { blockedSelectors += app.store.elementBlocks() }
            translateEnabled = forceTranslate ||
                (providerId != null && providerId in app.store.translateProviders())

            redirectProtection = runCatching { app.store.webviewRedirect() }.getOrDefault(true)
            popupProtection = runCatching { app.store.webviewPopup() }.getOrDefault(true)
            chainWalkEnabled = runCatching { app.store.webviewChainWalk() }.getOrDefault(true)
            allowedRedirectHosts = runCatching { app.store.webviewRedirectAllow() }.getOrDefault(emptyList()).toSet() +
                RedirectAllow.now()
            popupAllowHosts = runCatching { app.store.webviewPopupAllow() }.getOrDefault(emptyList())
                .map { AdBlocker.normalizeDomain(it) }.filter { it.isNotBlank() }.toSet()
            popupBlockHosts = runCatching { app.store.webviewPopupBlock() }.getOrDefault(emptyList())
                .map { AdBlocker.normalizeDomain(it) }.filter { it.isNotBlank() }.toSet() - popupAllowHosts

            val initWhite = runCatching { app.store.adWhite() }.getOrDefault(emptyList())
            val initBlock = runCatching { app.store.adBlock() }.getOrDefault(emptyList())
            manualWhiteImmediate = initWhite.map { AdBlocker.normalizeDomain(it) }.filter { it.isNotBlank() }.toSet()
            manualBlackImmediate = initBlock.map { AdBlocker.normalizeDomain(it) }.filter { it.isNotBlank() }.toSet()

            // Immediately apply manual lists on fastEngine before full disk lists compile
            adEnabled = runCatching { app.store.adEnabled() }.getOrDefault(true)
            adEngine = AdBlocker.fastEngine(initBlock, initWhite, adEnabled)

            combine(
                AdBlocker.configVersion,
                app.store.adEnabledFlow(),
                app.store.adListsFlow(),
                app.store.adBlockFlow(),
                app.store.adWhiteFlow(),
            ) { _, enabled, lists, manualBlock, manualWhite ->
                AdSyncState(enabled, lists, manualBlock, manualWhite)
            }.collectLatest { st ->
                adEnabled = st.enabled
                manualWhiteImmediate = st.manualWhite.map { AdBlocker.normalizeDomain(it) }.filter { it.isNotBlank() }.toSet()
                manualBlackImmediate = st.manualBlock.map { AdBlocker.normalizeDomain(it) }.filter { it.isNotBlank() }.toSet()

                val engine = AdBlocker.getEngine(app, st.lists, st.manualBlock, st.manualWhite, st.enabled)
                adEngine = engine

                allowedRedirectHosts = runCatching { app.store.webviewRedirectAllow() }
                    .getOrDefault(emptyList()).toSet() + RedirectAllow.now()
                popupAllowHosts = runCatching { app.store.webviewPopupAllow() }.getOrDefault(emptyList())
                    .map { AdBlocker.normalizeDomain(it) }.filter { it.isNotBlank() }.toSet()
                popupBlockHosts = runCatching { app.store.webviewPopupBlock() }.getOrDefault(emptyList())
                    .map { AdBlocker.normalizeDomain(it) }.filter { it.isNotBlank() }.toSet()

                // Download missing filter lists quietly in background after engine is ready
                if (st.enabled) {
                    for (l in st.lists) {
                        if (!AdBlocker.cacheFile(app, l.url).exists()) {
                            runCatching { AdBlocker.download(l.url, app) }
                        }
                    }
                }

                withContext(Dispatchers.Main) {
                    updateChromeState()
                    activeUblockRefresh?.invoke()
                }
            }
        }

        lifecycleScope.launch(Dispatchers.IO) {
            app.store.webviewRedirectFlow().collect { redirectProtection = it }
        }
        lifecycleScope.launch(Dispatchers.IO) {
            app.store.webviewPopupFlow().collect { popupProtection = it }
        }
        lifecycleScope.launch(Dispatchers.IO) {
            app.store.webviewChainWalkFlow().collect { on ->
                chainWalkEnabled = on
                if (!on) cancelChainWalk()
            }
        }
        lifecycleScope.launch(Dispatchers.IO) {
            app.store.sitesFlow().collect { sites ->
                savedSites = sites
                withContext(Dispatchers.Main) { updateChromeState() }
            }
        }
    }

    // ---- Multi-Tab Lifecycle -------------------------------------------

    private fun openInitialTab(existingWebView: WebView, url: String, title: String) {
        val tab = BrowserTab(nextTabId.getAndIncrement(), existingWebView).apply {
            this.url = url
            this.title = title
        }
        configureTabWebView(tab)
        tabs.add(tab)
        switchToTab(0)
        tab.isLoading = true
        tab.progress = 8
        updateChromeState()
        tab.webView.loadUrl(url)
    }

    private fun scheduleLoadWatchdog(tab: BrowserTab) {
        tab.loadWatchdog?.let { uiHandler.removeCallbacks(it) }
        val r = Runnable {
            tab.loadWatchdog = null
            if (isFinishing || isDestroyed || tab.needsRebuild) return@Runnable
            if (!tab.isLoading) return@Runnable
            tab.isLoading = false
            if (tab === currentTab) finishProgress()
            if (tab.progress <= 15) {
                runCatching { tab.webView.stopLoading() }
                showErrorOverlay(tab, tab.url, I18n.t("Page took too long to respond — tap Retry"))
            } else {
                // Page DOM is mostly painted; clear the hanging spinner so UI stays responsive.
                hideErrorOverlay(tab)
                tab.webView.visibility = View.VISIBLE
            }
            if (tab === currentTab) updateChromeState()
        }
        tab.loadWatchdog = r
        uiHandler.postDelayed(r, LOAD_STALL_MS)
    }

    private fun scheduleVerifyFallbacks() {
        verifyWatchdogTask?.let { uiHandler.removeCallbacks(it) }
        val watchdog = Runnable {
            if (verifyDone || isFinishing || isDestroyed) return@Runnable
            val tab = currentTab ?: return@Runnable
            if (tab.progress > 20) return@Runnable
            showErrorOverlay(
                tab,
                tab.url.ifBlank { startUrl },
                I18n.t("The site didn't load. It may have moved to a new domain — tap Continue, Retry or open it with uBlock off."),
            )
        }
        verifyWatchdogTask = watchdog
        uiHandler.postDelayed(watchdog, VERIFY_WATCHDOG_MS)

        verifyDeadlineTask?.let { uiHandler.removeCallbacks(it) }
        val deadline = Runnable {
            if (verifyDone || isFinishing || isDestroyed) return@Runnable
            verifyDone = true
            finish()
        }
        verifyDeadlineTask = deadline
        uiHandler.postDelayed(deadline, VERIFY_HARD_TIMEOUT_MS)
    }

    private fun cancelLoadWatchdog(tab: BrowserTab) {
        tab.loadWatchdog?.let { uiHandler.removeCallbacks(it) }
        tab.loadWatchdog = null
    }

    private fun destroyWebViewSafely(wv: WebView) {
        runCatching {
            wv.stopLoading()
            wv.onPause()
            wv.webViewClient = WebViewClient()
            wv.webChromeClient = null
            (wv.parent as? ViewGroup)?.removeView(wv)
            wv.loadUrl("about:blank")
        }
        uiHandler.post { runCatching { wv.destroy() } }
    }

    private fun cleanupPopupProbe() {
        popupProbeTimeoutTask?.let { uiHandler.removeCallbacks(it) }
        popupProbeTimeoutTask = null
        val probe = activePopupProbe ?: return
        activePopupProbe = null
        destroyWebViewSafely(probe)
    }

    private fun openNewTab(url: String, title: String = url, desktop: Boolean = false) {
        while (tabs.size >= MAX_TABS) {
            val victimIdx = tabs.indices.firstOrNull { it != activeTabIndex } ?: 0
            val victim = tabs.removeAt(victimIdx)
            cancelLoadWatchdog(victim)
            destroyWebViewSafely(victim.webView)
            if (activeTabIndex > victimIdx) activeTabIndex--
        }
        val wv = runCatching { WebView(this) }.getOrNull() ?: return
        val tab = BrowserTab(nextTabId.getAndIncrement(), wv).apply {
            this.url = url
            this.title = title
            this.desktopMode = desktop
            this.isLoading = true
            this.progress = 8
        }
        configureTabWebView(tab)
        tabs.add(tab)
        switchToTab(tabs.lastIndex)
        scheduleLoadWatchdog(tab)
        tab.webView.loadUrl(url)
    }

    private fun switchToTab(index: Int) {
        if (index !in tabs.indices) return
        val prev = currentTab
        if (prev != null && prev !== tabs[index]) {
            cancelLoadWatchdog(prev)
            runCatching {
                prev.webView.evaluateJavascript(
                    "(function(){try{document.querySelectorAll('video,audio').forEach(function(m){try{m.pause()}catch(e){}})}catch(e){}})()",
                    null,
                )
            }
            runCatching { prev.webView.onPause() }
        }
        activeTabIndex = index
        var tab = tabs[index]
        if (tab.needsRebuild) {
            val fresh = runCatching { WebView(this) }.getOrNull()
            if (fresh != null) {
                val rebuilt = BrowserTab(tab.id, fresh).apply {
                    url = tab.url
                    title = tab.title
                    desktopMode = tab.desktopMode
                }
                configureTabWebView(rebuilt)
                tabs[index] = rebuilt
                destroyWebViewSafely(tab.webView)
                tab = rebuilt
            } else {
                tab.needsRebuild = false
            }
        }
        webContainer.removeAllViews()
        (tab.webView.parent as? ViewGroup)?.removeView(tab.webView)
        webContainer.addView(
            tab.webView,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT),
        )
        if (tab.showingError) {
            showErrorOverlay(tab, tab.lastFailedUrl, tab.lastErrorMsg ?: I18n.t("Connection failed"))
        } else {
            hideErrorOverlay(tab)
            tab.webView.visibility = View.VISIBLE
        }
        runCatching { tab.webView.onResume() }
        if (tab.url.isNotBlank() && tab.webView.url.isNullOrBlank()) {
            tab.isLoading = true
            tab.progress = 8
            scheduleLoadWatchdog(tab)
            tab.webView.loadUrl(tab.url)
        }
        if (editingUrl) exitUrlEditMode()
        updateChromeState()
        updateVideoBadges()
    }

    private fun closeTab(index: Int) {
        if (index !in tabs.indices) return
        val removed = tabs.removeAt(index)
        cancelLoadWatchdog(removed)
        destroyWebViewSafely(removed.webView)
        if (tabs.isEmpty()) {
            finish()
            return
        }
        if (index < activeTabIndex) activeTabIndex--
        switchToTab(activeTabIndex.coerceIn(0, tabs.lastIndex))
    }

    private fun effectiveUaForTab(tab: BrowserTab): String =
        if (tab.desktopMode) Http.UA
        else (application as HikariApp).effectiveWebViewUa()

    @SuppressLint("SetJavaScriptEnabled")
    private fun configureTabWebView(tab: BrowserTab) {
        val wv = tab.webView
        // Standard crisp canvas so light sites never stall or paint black-on-black!
        wv.setBackgroundColor(Color.WHITE)
        wv.isHorizontalScrollBarEnabled = false
        wv.overScrollMode = View.OVER_SCROLL_IF_CONTENT_SCROLLS
        wv.setOnTouchListener { _, ev ->
            if (ev.actionMasked == MotionEvent.ACTION_DOWN || ev.actionMasked == MotionEvent.ACTION_UP) {
                lastUserTouchAtMs = SystemClock.elapsedRealtime()
            }
            false
        }

        wv.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            setSupportMultipleWindows(true)
            javaScriptCanOpenWindowsAutomatically = true
            allowFileAccess = true
            allowContentAccess = true
            setSupportZoom(true)
            builtInZoomControls = true
            displayZoomControls = false
            loadWithOverviewMode = true
            useWideViewPort = true
            mediaPlaybackRequiresUserGesture = false
            mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
            cacheMode = WebSettings.LOAD_DEFAULT
            userAgentString = effectiveUaForTab(tab)
        }

        CookieManager.getInstance().apply {
            setAcceptCookie(true)
            setAcceptThirdPartyCookies(wv, true)
        }

        wv.addJavascriptInterface(HikariJsBridge(tab), "HikariBridge")

        if (!autoCloseWhenCloudflarePassed && !addonConfig) {
            WebPageShield.bind(wv, object : WebPageShield.Host {
                override fun openTab(url: String, background: Boolean) {
                    uiHandler.post {
                        if (isFinishing || isDestroyed) return@post
                        val ph = WebPageShield.hostOf(url)
                        if (ph != null && isManuallyBlacklisted(ph)) {
                            recordBlockedEvent(tab, url, ph, "popup")
                            return@post
                        }
                        if (isBrowserChromeEnabled()) openNewTab(url, ph ?: url, tab.desktopMode)
                        else tab.webView.loadUrl(url)
                    }
                }

                override fun onPopupHeld(url: String) {
                    recordBlockedEvent(tab, url, WebPageShield.hostOf(url).orEmpty(), "popup", "shield-open")
                }

                override fun onHijackHeld(url: String) {
                    recordBlockedEvent(tab, url, WebPageShield.hostOf(url).orEmpty(), "redirect", "shield-hijack")
                }
            })
            WebPageShield.attach(
                view = wv,
                context = this,
                pageUrl = { tab.url.ifBlank { startUrl } },
                isWhitelisted = { h -> isSiteWhitelistedNow(h) },
                isAd = { targetUrl ->
                    val targetHost = WebPageShield.hostOf(targetUrl).orEmpty()
                    val curHost = currentPageHost(tab)
                    if (targetHost.isNotEmpty() && isManuallyBlacklisted(targetHost)) return@attach true
                    // Same site = the site's own navigation (e.g.
                    // simpcity.cr -> simpcity.cr/violet/page1). A filter
                    // rule matching the page's OWN host must never turn the
                    // site's internal pages into "ads" — every page of the
                    // site the user is on always opens. Cross-site ad
                    // popups are untouched by this.
                    if (targetHost.isNotEmpty() && WebPageShield.sameSite(curHost, targetUrl)) {
                        return@attach false
                    }
                    val eng = adEngine
                    if (!isSiteWhitelistedNow(curHost) && eng != null && eng.enabled && targetHost.isNotEmpty()) {
                        eng.evaluate(
                            url = targetUrl,
                            reqHost = targetHost,
                            pageHost = curHost,
                            type = "document",
                            isMainFrame = true,
                            isPopup = true,
                            isMedia = false,
                        ).action == AdBlocker.Action.BLOCK
                    } else false
                },
                blockPopups = { popupProtection },
                isExplicitAllow = { targetUrl ->
                    val h = WebPageShield.hostOf(targetUrl).orEmpty()
                    h.isNotEmpty() && (h in popupAllowHosts || isSearchOrAuthInfra(h) || adEngine?.isHostWhitelisted(h) == true)
                },
                // Do NOT install the document-start JS shield in the visible
                // browser. Anti-bot/WAF bundles (Comix, Cloudflare checks,
                // Turnstile sites) detect the overridden addEventListener /
                // window.open / fetch functions and reload the page forever.
                // Native request/redirect/popup guards above stay active.
                installScript = false,
            )
        }

        wv.setFindListener { activeMatchOrdinal, numberOfMatches, _ ->
            findCountLabel?.text = if (numberOfMatches > 0) "${activeMatchOrdinal + 1}/$numberOfMatches" else "0/0"
        }

        wv.setDownloadListener { dlUrl, userAgent, contentDisposition, mimetype, contentLength ->
            handleWebDownload(tab, dlUrl, userAgent, contentDisposition, mimetype, contentLength)
        }

        wv.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest): Boolean {
                val u = request.url.toString()
                val lower = u.lowercase(Locale.ROOT)

                if (!lower.startsWith("http://") && !lower.startsWith("https://")) {
                    if (lower.startsWith("about:") || lower.startsWith("javascript:")) return true
                    if (lower.startsWith("intent:") || lower.startsWith("market:") || lower.startsWith("itms")) {
                        val pageHost = currentPageHost(tab)
                        if (!isSiteWhitelistedNow(pageHost)) {
                            recordBlockedEvent(tab, u, "intent", "popup")
                            return true
                        }
                    }
                    if (addonConfig) {
                        addonInstallUrl(u)?.let { finishWithManifest(it); return true }
                    }
                    return runCatching {
                        startActivity(Intent(Intent.ACTION_VIEW, request.url))
                        true
                    }.getOrDefault(true)
                }

                if (PromoGuard.isDonationUrl(u)) {
                    recordBlockedEvent(tab, u, request.url.host.orEmpty(), "ad")
                    return true
                }
                if (addonConfig) {
                    addonInstallUrl(u)?.let { finishWithManifest(it); return true }
                }
                if (autoCloseWhenCloudflarePassed && !verifyAllowRedirects && request.isForMainFrame && !isVerifyAllowed(u)) {
                    rememberBlockedRedirect(tab, u)
                    return true
                }

                val targetHost = request.url.host?.trim()?.trimEnd('.')?.lowercase(Locale.ROOT).orEmpty()
                val curHost = currentPageHost(tab)
                val siteWhitelisted = isSiteWhitelistedNow(curHost)

                // Explicit manual blacklist: ALWAYS block without ever asking!
                if (targetHost.isNotEmpty() && isManuallyBlacklisted(targetHost)) {
                    recordBlockedEvent(tab, u, targetHost, "redirect")
                    return true
                }

                if (!verifyAllowRedirects && !addonConfig && !siteWhitelisted && targetHost.isNotEmpty()) {
                    if (popupProtection && WebPageShield.isPopunderLoader(u)) {
                        recordBlockedEvent(tab, u, targetHost, "popup", "popunder-loader")
                        return true
                    }
                    if (redirectProtection && WebPageShield.isTapHijack(
                            currentUrl = tab.url,
                            targetUrl = u,
                            tap = WebPageShield.lastTap(view),
                            nowMs = System.currentTimeMillis(),
                            isServerRedirect = request.isRedirect,
                        )
                    ) {
                        rememberBlockedRedirect(tab, u)
                        recordBlockedEvent(tab, u, targetHost, "redirect", "tap-hijack")
                        return true
                    }
                    val engine = adEngine
                    if (engine != null && engine.enabled) {
                        val dec = engine.evaluate(
                            url = u,
                            reqHost = targetHost,
                            pageHost = curHost,
                            type = "document",
                            isMainFrame = request.isForMainFrame,
                            isPopup = false,
                            isMedia = false,
                        )
                        if (dec.action == AdBlocker.Action.BLOCK) {
                            recordBlockedEvent(tab, u, targetHost, "ad", "${dec.reason}:${dec.rule?.take(60) ?: ""}")
                            return true
                        }
                    }
                    // Block un-gestured cross-site script redirects, but allow genuine user-tap
                    // redirect chains (within 2.5s of touching the page) so legitimate links never stick.
                    // A same-name/different-TLD server redirect is the site's own domain
                    // move (prmovies.farm -> prmovies.institute), not a hijack: allow it.
                    val userActive = request.hasGesture() || (SystemClock.elapsedRealtime() - lastUserTouchAtMs <= 2_500L)
                    if (redirectProtection && request.isForMainFrame && curHost != null &&
                        targetHost != curHost && !isSameSite(targetHost, curHost) && !sameSiteName(targetHost, curHost) &&
                        !isSearchOrAuthInfra(targetHost) && !isRedirectAllowed(u) && !userActive
                    ) {
                        rememberBlockedRedirect(tab, u)
                        recordBlockedEvent(tab, u, targetHost, "redirect")
                        return true
                    }
                }
                return false
            }

            override fun shouldInterceptRequest(
                view: WebView?,
                request: WebResourceRequest,
            ): WebResourceResponse? = interceptWebRequest(tab, request)

            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                val u = url.orEmpty()
                val sameDoc = isSameSpaDocument(tab.url, u)
                tab.url = u
                // Flag a check page the moment it starts (title/URL match)
                // instead of waiting for the first poll tick seconds later:
                // from here until the poll reports it gone, request
                // interception and JS injection stay completely hands-off so
                // nothing of ours can disturb the check.
                if (!challengePresent && isChallengePage(u, view?.title)) {
                    challengePresent = true
                    challengeSeen = true
                    Logs.log("WebView", "challenge page start url=${u.take(80)} title=${view?.title}")
                    cancelChainWalk()
                }
                // Loop guard (verifyHost pages): a check page that reloads
                // itself every few seconds never lands and never lets the
                // user verify. Stop it and show the card instead of spinning.
                if ((verifyHost != null || challengeSeen) && tab === currentTab && u.isNotBlank()) {
                    val nowMs = SystemClock.elapsedRealtime()
                    // Key by site name, not full URL: a check page bouncing
                    // between mirrors (comix.li -> comix.st) or varying its
                    // challenge query must still trip the guard.
                    val loopKey = runCatching {
                        URI(u).host.orEmpty().removePrefix("www.").substringBefore('.')
                    }.getOrDefault("").ifBlank { u }
                    if (loadStartUrl != loopKey) {
                        loadStartUrl = loopKey
                        loadStartStamps.clear()
                        // Navigated away from the tripped site: trip is over.
                        if (tab.loopTrippedKey != null && tab.loopTrippedKey != loopKey) {
                            tab.loopTrippedKey = null
                            tab.loopTripUrl = ""
                            tab.loopTripMsg = ""
                        }
                    }
                    val tripMsg = I18n.t("This site keeps reloading its check and never lands. Tap Continue to open it as-is, or Retry to try the check again.")
                    if (tab.loopTrippedKey == loopKey) {
                        // Already tripped for this site: swallow this reload
                        // start and keep the card up. The check page's own
                        // timers will keep firing starts; every one lands
                        // here and is stopped, so the loop cannot flicker
                        // back to life. Only a user action (Retry / Continue
                        // / Back / omnibox, all via hideErrorOverlay) exits.
                        tab.webView.stopLoading()
                        cancelChainWalk()
                        cancelLoadWatchdog(tab)
                        tab.isLoading = false
                        tab.progress = 100
                        finishProgress()
                        showErrorOverlay(
                            tab,
                            tab.loopTripUrl.ifBlank { u },
                            tab.loopTripMsg.ifBlank { tripMsg },
                        )
                        return
                    }
                    loadStartStamps.add(nowMs)
                    while (loadStartStamps.isNotEmpty() && nowMs - loadStartStamps[0] > 90_000L) {
                        loadStartStamps.removeAt(0)
                    }
                    if (loadStartStamps.size >= 3) {
                        Logs.log("WebView", "loop guard: page start #" + loadStartStamps.size + " site=$loopKey url=$u")
                    }
                    if (loadStartStamps.size >= 6) {
                        tab.loopTrippedKey = loopKey
                        tab.loopTripUrl = u
                        tab.loopTripMsg = tripMsg
                        Logs.log("WebView", "loop guard tripped site=$loopKey url=$u - stopping load loop (card stays until user acts)")
                        tab.webView.stopLoading()
                        cancelChainWalk()
                        cancelLoadWatchdog(tab)
                        tab.isLoading = false
                        tab.progress = 100
                        finishProgress()
                        showErrorOverlay(tab, u, tripMsg)
                        return
                    }
                }
                tab.isLoading = true
                tab.progress = 10
                if (!sameDoc) {
                    tab.mediaList = emptyList()
                    tab.subtitles.clear()
                    tab.probedKeys.clear()
                    tab.liveKeys.clear()
                    tab.popupBlockedHosts.clear()
                    tab.probedIframes.clear()
                    tab.blockedHosts.clear()
                    tab.allowedHosts.clear()
                    tab.blockedEvents.clear()
                    tab.blockedCount.set(0)
                    tab.lastBlockedRedirectUrl = null
                    tab.lastBlockedRedirectHost = null
                    tab.lastCosmeticHost = null
                    if (tab.loopTrippedKey == null) hideErrorOverlay(tab)
                }
                scheduleLoadWatchdog(tab)
                if (tab === currentTab) {
                    tab.webView.visibility = View.VISIBLE
                    showProgress(10)
                    updateChromeState()
                    updateVideoBadges()
                }
                if (!autoCloseWhenCloudflarePassed) {
                    // Browser-mode JS hooks are installed only AFTER the page
                    // has loaded and only when it is not a WAF/anti-bot page
                    // (see runBrowserPageHooksSafely). Injecting at page-start
                    // tripped Comix's anti-bot bundle into reloading forever.
                } else {
                    // Keep the request-level shield on during verification: ad
                    // scripts are a common reason a challenge never completes.
                    injectUBlockShield(view, tab, injectCosmetic = false)
                    uiHandler.postDelayed({
                        if (autoCloseWhenCloudflarePassed && !verifyDone && tab.progress >= 40) {
                            pollCloudflarePass()
                        }
                    }, 2_500L)
                }
            }

            override fun onPageCommitVisible(view: WebView?, url: String?) {
                if (tab.loopTrippedKey != null) {
                    // Tripped loop guard: a committing reload must not clear
                    // the card (this unconditional hide was one of the three
                    // places that instantly undid the trip).
                    tab.webView.stopLoading()
                    showErrorOverlay(
                        tab,
                        tab.loopTripUrl.ifBlank { url.orEmpty() },
                        tab.loopTripMsg.ifBlank { tab.lastErrorMsg.orEmpty() },
                    )
                    return
                }
                hideErrorOverlay(tab)
                tab.webView.visibility = View.VISIBLE
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                cancelLoadWatchdog(tab)
                if (!url.isNullOrBlank()) tab.url = url
                tab.title = view?.title?.takeIf { it.isNotBlank() } ?: tab.url
                tab.isLoading = false
                tab.progress = 100

                if (tab.loopTrippedKey != null) {
                    // Tripped loop guard: keep the card, stop this cycle's
                    // follow-ups (chain walk, blank-page reload, sniffer)
                    // that would otherwise restart the reload loop.
                    cancelChainWalk()
                    tab.webView.stopLoading()
                    if (tab === currentTab) {
                        showErrorOverlay(
                            tab,
                            tab.loopTripUrl.ifBlank { url.orEmpty() },
                            tab.loopTripMsg.ifBlank { tab.lastErrorMsg.orEmpty() },
                        )
                        finishProgress()
                        updateChromeState()
                    }
                    return
                }

                if (tab === currentTab) {
                    hideErrorOverlay(tab)
                    tab.webView.visibility = View.VISIBLE
                    finishProgress()
                    updateChromeState()
                    updateVideoBadges()
                }

                val challengePage = challengePresent || isChallengePage(url, view?.title)
                if (autoCloseWhenCloudflarePassed) {
                    if (translateEnabled) view?.evaluateJavascript(TRANSLATE_JS, null)
                    injectElementBlocker(view)
                    // A site that paints a blank document (failed JS, blocked
                    // challenge script) gets one clean reload before the error
                    // card takes over.
                    if (!verifyDone && blankRetries < 2) {
                        view?.evaluateJavascript(
                            "(function(){try{return (document.body?document.body.innerText.trim().length:0);}catch(e){return 0;}})()",
                        ) { res ->
                            val chars = res?.trim()?.trim('"')?.toIntOrNull() ?: 0
                            if (chars < 20 && !verifyDone && blankRetries < 2) {
                                blankRetries++
                                uiHandler.postDelayed({
                                    if (!verifyDone) runCatching { view?.reload() }
                                }, 1_500L)
                            }
                        }
                    }
                    pollCloudflarePass()
                    return
                }

                runBrowserPageHooksSafely(view, tab, url, challengePage)
                if (tab === currentTab && PrismMediaExtractor.extractYouTubeId(tab.url) != null) {
                    updateVideoBadges()
                }
            }

            override fun onReceivedError(view: WebView?, request: WebResourceRequest?, error: WebResourceError?) {
                if (request?.isForMainFrame != true) return
                val code = error?.errorCode ?: return
                val desc = error.description?.toString()?.takeIf { it.isNotBlank() }
                    ?: I18n.t("Unable to reach this site")
                // Ignore harmless aborts triggered by Back/Stop/Redirect cancellations
                if (code == ERROR_UNSUPPORTED_SCHEME || desc.contains("ERR_ABORTED", ignoreCase = true)) return
                cancelLoadWatchdog(tab)
                tab.isLoading = false
                if (tab === currentTab) finishProgress()
                if (tab.loopTrippedKey != null) {
                    showErrorOverlay(
                        tab,
                        tab.loopTripUrl.ifBlank { request.url?.toString().orEmpty() },
                        tab.loopTripMsg.ifBlank { tab.lastErrorMsg.orEmpty() },
                    )
                } else {
                    showErrorOverlay(tab, request.url?.toString(), "$desc ($code)")
                }
            }

            override fun onReceivedHttpError(
                view: WebView?,
                request: WebResourceRequest?,
                errorResponse: WebResourceResponse?,
            ) {
                if (request?.isForMainFrame != true) return
                val status = errorResponse?.statusCode ?: return
                if (status >= 500) {
                    showTransientSnack("Server returned HTTP $status", I18n.t("Retry")) {
                        retryCurrentTab()
                    }
                }
            }

            @SuppressLint("WebViewClientOnReceivedSslError")
            override fun onReceivedSslError(view: WebView?, handler: SslErrorHandler?, error: SslError?) {
                if (handler == null) return
                AlertDialog.Builder(this@WebViewActivity)
                    .setTitle(I18n.t("Security certificate warning"))
                    .setMessage(I18n.t("This site's SSL certificate is not trusted. Continue anyway?"))
                    .setPositiveButton(I18n.t("Go Back")) { _, _ ->
                        handler.cancel()
                    }
                    .setNegativeButton(I18n.t("Proceed")) { _, _ ->
                        handler.proceed()
                    }
                    .setOnCancelListener { handler.cancel() }
                    .show()
            }

            override fun onRenderProcessGone(view: WebView?, detail: RenderProcessGoneDetail?): Boolean {
                // Never try to rebuild a WebView while the screen is going
                // away: creating one during teardown is what wedges the app
                // into a black screen when Back/close triggers a renderer
                // crash.
                if (isFinishing || isDestroyed) return true
                if (autoCloseWhenCloudflarePassed) {
                    verifyDone = true
                    runCatching { finish() }
                    return true
                }
                cancelLoadWatchdog(tab)
                cleanupPopupProbe()
                // Chromium shares a single renderer process across all tabs; when it dies
                // every open tab's WebView becomes dead. Flag background tabs so switching
                // back to them rebuilds cleanly instead of showing a black screen.
                tabs.forEach { t ->
                    if (t !== tab) {
                        t.needsRebuild = true
                        cancelLoadWatchdog(t)
                    }
                }
                if (tab !== currentTab) {
                    tab.needsRebuild = true
                    runCatching { view?.let { destroyWebViewSafely(it) } }
                    return true
                }
                if (renderRestarts >= MAX_RENDER_RESTARTS) {
                    showErrorOverlay(tab, tab.url, I18n.t("Renderer crashed — tap Retry"))
                    tab.needsRebuild = true
                    return true
                }
                renderRestarts++
                val fresh = runCatching { WebView(this@WebViewActivity) }.getOrNull() ?: return true
                val idx = tabs.indexOf(tab)
                val replacement = BrowserTab(nextTabId.getAndIncrement(), fresh).apply {
                    url = tab.url
                    title = tab.title
                    desktopMode = tab.desktopMode
                }
                configureTabWebView(replacement)
                if (idx >= 0) tabs[idx] = replacement else tabs.add(replacement)
                view?.let { destroyWebViewSafely(it) }
                switchToTab(tabs.indexOf(replacement))
                scheduleLoadWatchdog(replacement)
                fresh.loadUrl(replacement.url.ifBlank { startUrl })
                return true
            }
        }

        wv.webChromeClient = object : WebChromeClient() {
            override fun onReceivedTitle(view: WebView?, title: String?) {
                if (!title.isNullOrBlank()) {
                    tab.title = title
                    if (tab === currentTab && !editingUrl) updateChromeState()
                }
            }

            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                tab.progress = newProgress
                if (newProgress in 1..99) {
                    tab.isLoading = true
                    if (newProgress >= 85) cancelLoadWatchdog(tab)
                    if (tab === currentTab) showProgress(newProgress)
                } else if (newProgress >= 100) {
                    cancelLoadWatchdog(tab)
                    tab.isLoading = false
                    if (tab === currentTab) finishProgress()
                }
                if (tab === currentTab) updateChromeState()
            }

            override fun onCreateWindow(
                view: WebView?,
                isDialog: Boolean,
                isUserGesture: Boolean,
                resultMsg: Message?,
            ): Boolean {
                if (autoCloseWhenCloudflarePassed) return false
                val curHost = currentPageHost(tab)
                val siteWhitelisted = isSiteWhitelistedNow(curHost)
                val userTriggered = isUserGesture || (SystemClock.elapsedRealtime() - lastUserTouchAtMs <= 2_500L)

                fun routeWindowUrl(rawUrl: String?, fromAnchorTap: Boolean) {
                    val u = rawUrl?.trim().orEmpty()
                    if (u.isEmpty()) return
                    val lower = u.lowercase(Locale.ROOT)
                    if (lower == "about:blank" || lower.startsWith("javascript:")) {
                        if (!siteWhitelisted) recordBlockedEvent(tab, u, "", "popup")
                        return
                    }
                    if (addonConfig) {
                        addonInstallUrl(u)?.let { finishWithManifest(it) }
                        return
                    }
                    if (PromoGuard.isDonationUrl(u)) {
                        recordBlockedEvent(tab, u, urlHost(u), "ad")
                        return
                    }
                    val ph = runCatching { URI(u).host?.trim()?.trimEnd('.')?.lowercase(Locale.ROOT) }.getOrNull()
                    tab.lastPopupUrl = u
                    tab.lastPopupHost = ph
                    if (ph != null && isManuallyBlacklisted(ph)) {
                        recordBlockedEvent(tab, u, ph, "popup")
                        return
                    }
                    val engine = adEngine
                    if (!siteWhitelisted && adEnabled && ph != null) {
                        val dec = engine?.evaluate(
                            url = u,
                            reqHost = ph,
                            pageHost = curHost,
                            type = "document",
                            isMainFrame = true,
                            isPopup = true,
                            isMedia = false,
                        )
                        if (dec?.action == AdBlocker.Action.BLOCK ||
                            (dec == null && AdBlocker.matchesPatternUrl(u, curHost))
                        ) {
                            recordBlockedEvent(tab, u, ph, "popup", "${dec?.reason ?: ""}:${dec?.rule?.take(60) ?: ""}")
                            return
                        }
                    }
                    val sameOrigin = curHost != null && ph != null && isSameSite(ph, curHost)
                    val explicitAllow = ph != null && (ph in popupAllowHosts || isSearchOrAuthInfra(ph) || engine?.isHostWhitelisted(ph) == true)
                    if (siteWhitelisted || sameOrigin || explicitAllow || !popupProtection || (userTriggered && fromAnchorTap) || userTriggered) {
                        uiHandler.post {
                            if (isFinishing || isDestroyed) return@post
                            if (isBrowserChromeEnabled()) openNewTab(u, ph ?: u, tab.desktopMode)
                            else tab.webView.loadUrl(u)
                        }
                    } else {
                        recordBlockedEvent(tab, u, ph.orEmpty(), "popup")
                    }
                }

                // Always reject un-gestured popup spam silently unless user whitelisted site
                if (popupProtection && !siteWhitelisted && !userTriggered && !addonConfig) {
                    recordBlockedEvent(tab, tab.url, curHost.orEmpty(), "popup")
                    return false
                }

                // Fast zero-WebView path: if user tapped a normal <a target="_blank"> link,
                // Chromium already holds the target URL in hitTestResult with ZERO extra WebView!
                val hit = runCatching { view?.hitTestResult }.getOrNull()
                if (hit != null &&
                    (hit.type == WebView.HitTestResult.SRC_ANCHOR_TYPE ||
                        hit.type == WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE)
                ) {
                    val anchorUrl = hit.extra?.trim()
                    if (!anchorUrl.isNullOrBlank() &&
                        (anchorUrl.startsWith("http://", true) || anchorUrl.startsWith("https://", true))
                    ) {
                        routeWindowUrl(anchorUrl, fromAnchorTap = true)
                        return false
                    }
                }

                // Pure JS window.open fallback: reuse ONE capped invisible probe attached
                // inside webContainer with a strict 1.8s timeout so it can NEVER leak.
                val transport = resultMsg?.obj as? WebView.WebViewTransport ?: return false
                cleanupPopupProbe()
                val probeView = runCatching { WebView(this@WebViewActivity) }.getOrNull() ?: return false
                activePopupProbe = probeView
                probeView.visibility = View.INVISIBLE
                probeView.settings.apply {
                    javaScriptEnabled = true
                    loadsImagesAutomatically = false
                    blockNetworkImage = true
                    setSupportMultipleWindows(false)
                }
                webContainer.addView(probeView, FrameLayout.LayoutParams(1, 1))
                val killProbe = Runnable {
                    if (activePopupProbe === probeView) cleanupPopupProbe()
                }
                popupProbeTimeoutTask = killProbe
                uiHandler.postDelayed(killProbe, POPUP_PROBE_TIMEOUT_MS)

                probeView.webViewClient = object : WebViewClient() {
                    private var handled = false
                    private fun finishProbe(rawUrl: String?) {
                        if (handled || rawUrl.isNullOrBlank()) return
                        val low = rawUrl.lowercase(Locale.ROOT)
                        // Ignore initial "about:blank" commit if JS sets location right after
                        if (low == "about:blank") return
                        handled = true
                        if (activePopupProbe === probeView) cleanupPopupProbe()
                        else destroyWebViewSafely(probeView)
                        routeWindowUrl(rawUrl, fromAnchorTap = false)
                    }

                    override fun shouldOverrideUrlLoading(v: WebView?, req: WebResourceRequest?): Boolean {
                        finishProbe(req?.url?.toString())
                        return true
                    }

                    override fun onPageStarted(v: WebView?, url: String?, favicon: Bitmap?) {
                        finishProbe(url)
                    }
                }
                transport.webView = probeView
                resultMsg.sendToTarget()
                return true
            }

            override fun onShowFileChooser(
                webView: WebView?,
                filePathCallback: ValueCallback<Array<Uri>>?,
                fileChooserParams: FileChooserParams?,
            ): Boolean {
                fileChooserCallback = filePathCallback
                val intent = runCatching { fileChooserParams?.createIntent() }.getOrNull()
                return if (intent != null) {
                    try {
                        @Suppress("DEPRECATION")
                        startActivityForResult(intent, FILE_CHOOSER_REQUEST)
                        true
                    } catch (_: Exception) {
                        fileChooserCallback = null
                        false
                    }
                } else {
                    fileChooserCallback = null
                    false
                }
            }

            override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                if (customView != null) {
                    callback?.onCustomViewHidden()
                    return
                }
                customView = view
                customViewCallback = callback
                view?.let { v ->
                    rootView.addView(v, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
                }
                topBar?.visibility = View.GONE
                bottomBar?.visibility = View.GONE
                expandPill?.visibility = View.GONE
                floatingVideoChip?.visibility = View.GONE
                hideSystemBars()
            }

            override fun onHideCustomView() {
                hideCustomView()
            }
        }
    }

    private fun showProgress(pct: Int) {
        hideProgressTask?.let { uiHandler.removeCallbacks(it) }
        progressBar.visibility = View.VISIBLE
        progressBar.progress = pct.coerceIn(5, 100)
    }

    private fun finishProgress() {
        progressBar.progress = 100
        hideProgressTask?.let { uiHandler.removeCallbacks(it) }
        val r = Runnable { progressBar.visibility = View.GONE }
        hideProgressTask = r
        uiHandler.postDelayed(r, 180L)
    }

    private fun isSameSpaDocument(prev: String, next: String): Boolean =
        prev.isNotBlank() && next.isNotBlank() && prev.substringBefore('#') == next.substringBefore('#')

    private fun emptyBlockResponse(): WebResourceResponse =
        WebResourceResponse("text/plain", "utf-8", ByteArrayInputStream(ByteArray(0)))

    /** Blocked-response type by what the request was: an ad SCRIPT must come
     *  back as valid (empty) JavaScript so the page's own loader does not
     *  throw and retry in a loop; everything else gets an empty body. */
    private fun blockedResponseFor(request: WebResourceRequest): WebResourceResponse {
        val dest = runCatching { request.requestHeaders }
            .getOrNull()?.entries
            ?.firstOrNull { it.key.equals("Sec-Fetch-Dest", true) }?.value
            ?.lowercase(Locale.ROOT).orEmpty()
        val u = request.url?.toString()?.lowercase(Locale.ROOT).orEmpty()
        val isScript = dest == "script" || u.endsWith(".js") ||
            request.requestHeaders?.get("Accept")?.contains("javascript", true) == true
        return if (isScript) {
            WebResourceResponse("application/javascript", "utf-8", ByteArrayInputStream(ByteArray(0)))
        } else {
            emptyBlockResponse()
        }
    }

    private fun recordBlockedEvent(tab: BrowserTab, url: String, host: String, kind: String, reason: String = "") {
        // Persistent decision log (the exported app log previously contained
        // no blocker decisions at all, making "why was X blocked" unanswerable).
        Logs.log("WebView", "blocked kind=$kind host=${host.ifBlank { "-" }} reason=${reason.take(90).ifBlank { "-" }} url=${url.take(120)}")
        tab.blockedCount.incrementAndGet()
        if (host.isNotBlank()) {
            synchronized(tab.blockedHosts) {
                if (tab.blockedHosts.size < 100) tab.blockedHosts.add(host)
            }
        }
        synchronized(tab.blockedEvents) {
            if (tab.blockedEvents.size >= 40) tab.blockedEvents.removeAt(0)
            tab.blockedEvents.add(BlockedEvent(url, host, kind, reason))
        }
        // Popup/popunder host caught red-handed: remember it for this page
        // and retroactively purge any "video" already sniffed from it —
        // click-hijack domains inject their 300x250 ad clip through the
        // same host, which is how ad videos reached the picker/player.
        // The page's own host is exempt (a same-host popup must not nuke
        // the site's real media).
        if (kind == "popup" && host.isNotBlank() && host != currentPageHost(tab)) {
            if (tab.popupBlockedHosts.add(host)) {
                uiHandler.post {
                    if (isFinishing || isDestroyed) return@post
                    val kept = tab.mediaList.filter { item ->
                        val ih = urlHost(item.url).lowercase(Locale.ROOT)
                        ih != host && !ih.endsWith(".$host")
                    }
                    if (kept.size != tab.mediaList.size) {
                        tab.mediaList = kept
                        if (tab === currentTab) {
                            updateVideoBadges()
                            activeVideoRefresh?.invoke()
                        }
                    }
                }
            }
        }
        if (tab === currentTab && shieldBadgeTask == null) {
            val r = Runnable {
                shieldBadgeTask = null
                currentTab?.let { updateShieldBadge(it) }
            }
            shieldBadgeTask = r
            uiHandler.postDelayed(r, 150L)
        }
    }

    private fun updateChromeState() {
        val tab = currentTab ?: return
        backBtn?.apply {
            val can = tab.webView.canGoBack()
            isEnabled = can
            alpha = if (can) 1f else 0.35f
        }
        fwdBtn?.apply {
            val can = tab.webView.canGoForward()
            isEnabled = can
            alpha = if (can) 1f else 0.35f
        }
        reloadBtn?.text = if (tab.isLoading) "\u2715" else "\u21BB"

        val u = tab.url.ifBlank { startUrl }
        val https = u.startsWith("https://", ignoreCase = true)
        lockBadge?.apply {
            text = if (https) "\uD83D\uDD12" else "\u26A0"
            setTextColor(if (https) 0xFF4ADE80.toInt() else 0xFFFBBF24.toInt())
        }
        if (!editingUrl) {
            hostDisplay?.text = shortHostLabel(u)
        }
        val bookmarked = savedSites.any { it.url.equals(u, ignoreCase = true) }
        bookmarkBtn?.apply {
            text = if (bookmarked) "\u2605" else "\u2606"
            setTextColor(if (bookmarked) 0xFFF5C569.toInt() else Color.WHITE)
        }
        updateShieldBadge(tab)
        tabsBtn?.text = tabs.size.toString()
    }

    private fun updateShieldBadge(tab: BrowserTab) {
        val btn = shieldBtn ?: return
        val host = currentPageHost(tab)
        val whitelisted = isSiteWhitelistedNow(host)
        if (whitelisted) {
            btn.text = "\u26E8 OFF"
            btn.setTextColor(0xFFFBBF24.toInt())
            btn.background = ripplePill(0x22FBBF24, 0x55FBBF24, 14)
        } else {
            btn.text = "\u26E8 ${tab.blockedCount.get()}"
            btn.setTextColor(0xFF4ADE80.toInt())
            btn.background = ripplePill(0x224ADE80, 0x554ADE80, 14)
        }
    }

    private fun updateVideoBadges() {
        val chip = floatingVideoChip
        val bottomBtn = bottomVideoBtn
        if (autoCloseWhenCloudflarePassed || addonConfig || customView != null) {
            chip?.visibility = View.GONE
            return
        }
        val tab = currentTab ?: return
        val families = PrismMediaExtractor.groupStreams(tab.mediaList)
        val ytId = PrismMediaExtractor.extractYouTubeId(tab.url)
        val count = families.size + if (ytId != null && families.isEmpty()) 1 else 0

        if (count > 0) {
            chip?.text = if (count == 1) "\u25B6 Watch video" else "\u25B6 $count videos"
            chip?.visibility = View.VISIBLE
            bottomBtn?.text = "\u25B6 $count Video${if (count == 1) "" else "s"}"
            bottomBtn?.setTextColor(accentInk)
            bottomBtn?.background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(accentStart, accentEnd),
            ).apply { cornerRadius = dp(16).toFloat() }
        } else {
            chip?.visibility = View.GONE
            bottomBtn?.text = "\u25B6 Videos"
            bottomBtn?.setTextColor(0xFFCBD5E1.toInt())
            bottomBtn?.background = ripplePill(0xFF17203A.toInt(), 0x2FFFFFFF, 16)
        }
    }

    // ---- Lightweight uBlock CSS + Script Shield (Zero DOM Reflow!) ----

    /** Runs the cosmetic/ad/media JS hooks only after confirming the page is
     *  not a WAF / anti-bot / CAPTCHA surface. Overriding fetch, XHR,
     *  addEventListener or window.open on such pages makes their integrity
     *  checks reload the page forever (seen on comix.li). */
    private fun runBrowserPageHooksSafely(
        view: WebView?,
        tab: BrowserTab,
        url: String?,
        challengePage: Boolean,
    ) {
        if (view == null || challengePage) {
            if (challengePage) cancelChainWalk()
            return
        }
        val targetUrl = url.orEmpty()
        uiHandler.postDelayed({
            if (isFinishing || isDestroyed) return@postDelayed
            if (tab !== currentTab) return@postDelayed
            if (targetUrl.isNotBlank() &&
                tab.url.substringBefore('#') != targetUrl.substringBefore('#')
            ) return@postDelayed
            view.evaluateJavascript(PROTECTED_PAGE_PROBE_JS) { res ->
                if (challengePresent) {
                    cancelChainWalk()
                    return@evaluateJavascript
                }
                val protectedPage = res?.trim()?.trim('"') == "1"
                if (protectedPage) {
                    challengePresent = true
                    challengeSeen = true
                    cancelChainWalk()
                    Logs.log(
                        "WebView",
                        "protected/anti-bot page: JS hooks skipped url=${targetUrl.take(100)}",
                    )
                    return@evaluateJavascript
                }
                if (tab === currentTab) startChainWalk(tab)
                if (UserscriptManager.isLoaded() && url != null) {
                    for (js in UserscriptManager.scriptsFor(url, atStart = true)) {
                        runCatching { view.evaluateJavascript(js, null) }
                    }
                    for (js in UserscriptManager.scriptsFor(url, atStart = false)) {
                        runCatching { view.evaluateJavascript(js, null) }
                    }
                }
                runCatching { injectUBlockShield(view, tab) }
                if (!isSiteWhitelistedNow(currentPageHost(tab))) {
                    runCatching { view.evaluateJavascript(WebPageShield.CLEAN_ANNOYANCES_JS, null) }
                }
                runCatching { view.evaluateJavascript(PrismMediaExtractor.PRISM_SNIFFER_JS, null) }
                runCatching { view.evaluateJavascript(VIDEO_POLYFILL_JS, null) }
                if (translateEnabled) runCatching { view.evaluateJavascript(TRANSLATE_JS, null) }
                runCatching { injectElementBlocker(view) }
                // A page that paints nothing at all (not a reader with images,
                // not a gallery) usually means the site refused the WebView's
                // first request. One reload with the collected cookies fixes it.
                if (blankRetries < 1 && !challengePresent && challengePollSeen) {
                    view.evaluateJavascript(
                        "(function(){try{var b=document.body;return ((b?(b.innerText||'').trim().length:0))+'|'+(document.images?document.images.length:0);}catch(e){return '0|0';}})()",
                    ) { r ->
                        val parts = r?.trim()?.trim('"')?.split('|').orEmpty()
                        val chars = parts.getOrNull(0)?.toIntOrNull() ?: 0
                        val images = parts.getOrNull(1)?.toIntOrNull() ?: 0
                        if (chars < 5 && images == 0) {
                            blankRetries++
                            uiHandler.postDelayed({ runCatching { view.reload() } }, 1_200L)
                        }
                    }
                }
            }
        }, 2_000L)
    }

    private fun injectUBlockShield(view: WebView?, tab: BrowserTab, injectCosmetic: Boolean = true) {
        if (view == null) return
        val host = currentPageHost(tab)
        val engine = adEngine
        if (isSiteWhitelistedNow(host)) {
            tab.lastCosmeticHost = null
            view.evaluateJavascript(
                "(function(){var s=document.getElementById('hikari-ublock-cosmetic');if(s)s.remove();window.__hikariShieldDisabled=true;})();",
                null,
            )
            return
        }
        view.evaluateJavascript("window.__hikariShieldDisabled=false;", null)
        view.evaluateJavascript(UBLOCK_SHIELD_JS, null)
        if (!injectCosmetic || autoCloseWhenCloudflarePassed) return
        val selectors = (engine?.cosmeticSelectorsFor(host)?.takeIf { it.isNotEmpty() }
            ?: AdBlocker.BUILTIN_COSMETIC_SELECTORS)
        if (selectors.isNotEmpty() && tab.lastCosmeticHost != host) {
            tab.lastCosmeticHost = host
            val css = selectors.joinToString(",") +
                "{display:none!important;visibility:hidden!important;pointer-events:none!important;}"
            val js = "(function(){try{var id='hikari-ublock-cosmetic';" +
                "var st=document.getElementById(id);if(!st){st=document.createElement('style');st.id=id;" +
                "(document.head||document.documentElement).appendChild(st);}" +
                "st.textContent=${jsString(css)};}catch(e){}})();"
            view.evaluateJavascript(js, null)
        }
    }

    // ---- Prism Passive Sniffing & On-Demand Extraction ----

    private fun interceptWebRequest(
        tab: BrowserTab,
        request: WebResourceRequest,
    ): WebResourceResponse? {
        val scheme = request.url.scheme?.lowercase(Locale.ROOT) ?: return null
        if (scheme != "http" && scheme != "https") return null
        val u = request.url.toString()
        val host = request.url.host?.trim()?.trimEnd('.')?.lowercase(Locale.ROOT).orEmpty()
        if (host.isEmpty()) return null
        if (isCloudflareInfra(u)) return null
        if (u.contains("/@waf/", ignoreCase = true) || u.contains("challenge-platform", ignoreCase = true)) return null
        // While a Cloudflare check is on screen, touch nothing: no request
        // blocking, no sniffing probes. Anything we return here (even an
        // empty 204 for an "ad") can restart the check's own script flow.
        if (challengePresent) return null

        if (request.isForMainFrame && PromoGuard.isDonationUrl(u)) {
            recordBlockedEvent(tab, u, host, "ad")
            return emptyBlockResponse()
        }

        val curHost = currentPageHost(tab)

        val siteWhitelisted = isSiteWhitelistedNow(curHost)
        val isMedia = PrismMediaExtractor.shouldProbeUrl(u, request.requestHeaders) ||
            AdBlocker.isMediaLike(request)
        val reqTypeEarly = AdBlocker.requestType(request)
        val sameSiteEarly = curHost != null && isSameSite(host, curHost)
        val assetLike = reqTypeEarly == "image" || reqTypeEarly == "font" || reqTypeEarly == "stylesheet" || reqTypeEarly == "media"
        // Manual blacklist never eats media/images/same-site (thumbnail-kill guard).
        if (isManuallyBlacklisted(host) && !isMedia && !assetLike && !sameSiteEarly) {
            recordBlockedEvent(tab, u, host, "ad")
            return blockedResponseFor(request)
        }

        if (!siteWhitelisted && adEnabled) {
            val engine = adEngine
            if (engine != null) {
                val reqType = AdBlocker.requestType(request)
                val dec = engine.evaluate(
                    url = u,
                    reqHost = host,
                    pageHost = curHost,
                    type = reqType,
                    isMainFrame = request.isForMainFrame,
                    isPopup = false,
                    isMedia = isMedia,
                )
                if (dec.action == AdBlocker.Action.BLOCK) {
                    recordBlockedEvent(tab, u, host, "ad", "${dec.reason}:${dec.rule?.take(60) ?: ""}")
                    return blockedResponseFor(request)
                }
            }
        }

        if (curHost != null && !isSameSite(host, curHost)) {
            synchronized(tab.allowedHosts) {
                if (tab.allowedHosts.size < 60) tab.allowedHosts.add(host)
            }
        }

        // Passive Prism sniffing + bounded Range magic-byte probe for extensionless streams
        if (!autoCloseWhenCloudflarePassed && !addonConfig && !PrismMediaExtractor.isIgnoredMediaUrl(u)) {
            val directKind = PrismMediaExtractor.classifyMedia(u, null, null)
            if (directKind == PrismMediaExtractor.MediaKind.HLS ||
                directKind == PrismMediaExtractor.MediaKind.DASH ||
                directKind == PrismMediaExtractor.MediaKind.SMOOTH ||
                directKind == PrismMediaExtractor.MediaKind.VIDEO ||
                directKind == PrismMediaExtractor.MediaKind.AUDIO
            ) {
                if (!PrismMediaExtractor.looksLikeAdMedia(u, curHost)) {
                    registerDetectedMedia(tab, u, request.requestHeaders, directKind)
                }
            } else if (directKind == PrismMediaExtractor.MediaKind.SUBTITLE) {
                val hdrs = buildHeadersFromRequest(u, tab.url, request.requestHeaders, effectiveUaForTab(tab))
                addSubtitleToTab(tab, u, "Sub", hdrs)
            } else if (directKind == null &&
                isMedia &&
                !PrismMediaExtractor.looksLikeAdMedia(u, curHost) &&
                tab.probedKeys.size < 48 &&
                tab.activeProbes.get() < 3
            ) {
                val key = PrismMediaExtractor.mediaKey(u)
                if (tab.probedKeys.add(key)) {
                    val hdrs = buildHeadersFromRequest(u, tab.url, request.requestHeaders, effectiveUaForTab(tab))
                    tab.activeProbes.incrementAndGet()
                    lifecycleScope.launch(Dispatchers.IO) {
                        try {
                            val probed = PrismMediaExtractor.probeStreamSafe(u, hdrs)
                            if (probed != null &&
                                probed.kind != PrismMediaExtractor.MediaKind.SEGMENT &&
                                !PrismMediaExtractor.looksLikeAdMedia(probed.url, curHost)
                            ) {
                                if (probed.kind == PrismMediaExtractor.MediaKind.SUBTITLE) {
                                    addSubtitleToTab(tab, probed.url, "Sub", hdrs)
                                } else {
                                    addMediaToTab(tab, probed)
                                }
                            }
                        } finally {
                            tab.activeProbes.decrementAndGet()
                        }
                    }
                }
            }
        }
        return null
    }

    private fun buildHeadersFromRequest(
        url: String,
        referer: String?,
        reqHeaders: Map<String, String>?,
        ua: String,
    ): Map<String, String> {
        val out = LinkedHashMap<String, String>()
        reqHeaders?.forEach { (k, v) ->
            if (k.isNotBlank() && v.isNotBlank() && !k.equals("Range", true)) out[k] = v
        }
        val ref = out.entries.firstOrNull { it.key.equals("Referer", true) }?.value
            ?: referer?.takeIf { it.isNotBlank() }
        if (!ref.isNullOrBlank()) {
            out["Referer"] = ref
            val origin = runCatching {
                val u = URI(ref)
                "${u.scheme}://${u.authority}"
            }.getOrNull()
            if (!origin.isNullOrBlank() && !out.keys.any { it.equals("Origin", true) }) out["Origin"] = origin
        }
        if (!out.keys.any { it.equals("User-Agent", true) }) out["User-Agent"] = ua
        val cookie = runCatching { CookieManager.getInstance().getCookie(url) }.getOrNull()
        if (!cookie.isNullOrBlank() && !out.keys.any { it.equals("Cookie", true) }) out["Cookie"] = cookie
        return out
    }

    /** Loads an embed/iframe page in a throwaway live WebView so its player
     *  JS actually runs (session cookies, token XHRs) and the real media
     *  file request can be sniffed — a plain-HTTP HTML scrape cannot see
     *  tokenized file URLs. Bounded: 1×1 view, 20s hard timeout, entry
     *  gated by tab.probedIframes. The parent page goes along as Referer
     *  and file-host embeds run under the desktop UA — many file hosts
     *  answer a mobile UA with an app-wall interstitial and reject media
     *  requests whose Referer/UA pair doesn't match the embed session. */
    private fun probeIframeLive(tab: BrowserTab, iframeUrl: String) {
        if (isFinishing || isDestroyed) return
        val probe = runCatching { WebView(this) }.getOrNull() ?: return
        val doneFlag = booleanArrayOf(false)
        fun cleanup() {
            if (doneFlag[0]) return
            doneFlag[0] = true
            runCatching { webContainer.removeView(probe) }
            runCatching {
                probe.stopLoading()
                probe.destroy()
            }
        }
        val earlyIframeHost = runCatching { URI(iframeUrl).host?.lowercase(Locale.ROOT) }.getOrNull().orEmpty()
        val isFileHostEmbed = FILE_HOST_HINTS.any { earlyIframeHost.contains(it) }
        probe.visibility = View.INVISIBLE
        probe.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            mediaPlaybackRequiresUserGesture = false
            userAgentString = if (tab.desktopMode || isFileHostEmbed) Http.UA else effectiveUaForTab(tab)
        }
        probe.addJavascriptInterface(HikariJsBridge(tab), "HikariBridge")
        if (WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) {
            runCatching {
                WebViewCompat.addDocumentStartJavaScript(probe, PrismMediaExtractor.PRISM_SNIFFER_JS, setOf("*"))
            }
        }
        webContainer.addView(probe, FrameLayout.LayoutParams(1, 1))
        uiHandler.postDelayed({ cleanup() }, 20_000L)
        val iframeHost = runCatching { URI(iframeUrl).host?.lowercase(Locale.ROOT) }.getOrNull()
        probe.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(
                view: WebView?,
                request: WebResourceRequest,
            ): WebResourceResponse? {
                val u = request.url.toString()
                val scheme = request.url.scheme?.lowercase(Locale.ROOT)
                if (scheme != "http" && scheme != "https") return null
                val host = request.url.host?.trim()?.trimEnd('.')?.lowercase(Locale.ROOT).orEmpty()
                if (host.isEmpty() || isCloudflareInfra(u)) return null
                val isMedia = PrismMediaExtractor.shouldProbeUrl(u, request.requestHeaders) ||
                    AdBlocker.isMediaLike(request)
                // Manual blacklist never eats media/images/same-site (thumbnail-kill guard, same as the main intercept).
                if (isManuallyBlacklisted(host) && !isMedia &&
                    AdBlocker.requestType(request).let { it != "image" && it != "font" && it != "stylesheet" && it != "media" } &&
                    (iframeHost == null || !isSameSite(host, iframeHost))
                ) return emptyBlockResponse()
                val engine = adEngine
                if (engine != null && engine.enabled && !isSiteWhitelistedNow(iframeHost)) {
                    val dec = engine.evaluate(
                        url = u,
                        reqHost = host,
                        pageHost = iframeHost,
                        type = AdBlocker.requestType(request),
                        isMainFrame = request.isForMainFrame,
                        isPopup = false,
                        isMedia = isMedia,
                    )
                    if (dec.action == AdBlocker.Action.BLOCK) return emptyBlockResponse()
                }
                if (isMedia) {
                    val kind = PrismMediaExtractor.classifyMedia(u, null, null)
                    if (kind != null &&
                        kind != PrismMediaExtractor.MediaKind.SEGMENT &&
                        kind != PrismMediaExtractor.MediaKind.SUBTITLE &&
                        !PrismMediaExtractor.looksLikeAdMedia(u, iframeHost)
                    ) {
                        registerDetectedMedia(tab, u, request.requestHeaders, kind, frameUrl = iframeUrl)
                    }
                    return null
                }
                return null
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                runCatching { view?.evaluateJavascript(PrismMediaExtractor.PRISM_SNIFFER_JS, null) }
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                runCatching { view?.evaluateJavascript(PrismMediaExtractor.PRISM_SNIFFER_JS, null) }
                // Nudge the embed's player to actually start: many players
                // only request the tokenized stream/manifest after a play
                // gesture, which a headless probe never makes on its own.
                runCatching { view?.evaluateJavascript(PRISM_PLAY_NUDGE_JS, null) }
                uiHandler.postDelayed({ cleanup() }, 6_000L)
            }

            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?,
            ) {
                if (request?.isForMainFrame == true) cleanup()
            }
        }
        val parentRef = tab.url.ifBlank { startUrl }
        runCatching {
            if (parentRef.isNotBlank()) probe.loadUrl(iframeUrl, mapOf("Referer" to parentRef))
            else probe.loadUrl(iframeUrl)
        }.onFailure { cleanup() }
    }

    // ---- Link-chain walker ---------------------------------------------
    // On link-shortener chain pages: wait out the site's own timer, then
    // tap its Continue/Get Link button with a real touch. First poll exits
    // immediately on non-chain pages (scan reports chain=false), so this
    // costs one JS evaluation per finished page load.

    private fun startChainWalk(tab: BrowserTab) {
        cancelChainWalk()
        if (!chainWalkEnabled || autoCloseWhenCloudflarePassed || addonConfig) return
        if (challengePresent) return
        if (!isBrowserChromeEnabled()) return
        // The tap budget survives page reloads: resetting it on every
        // onPageFinished turned a self-reloading page into an endless
        // tap-reload loop the user could not interrupt.
        val now = SystemClock.elapsedRealtime()
        if (chainDeadlineMs <= now) {
            chainTapCount = 0
            chainDeadlineMs = now + CHAIN_WALK_TIMEOUT_MS
        }
        pollChainStep(tab)
    }

    private fun cancelChainWalk() {
        chainPollTask?.let { uiHandler.removeCallbacks(it) }
        chainPollTask = null
    }

    private fun pollChainStep(tab: BrowserTab) {
        if (isFinishing || isDestroyed || !chainWalkEnabled) return
        if (tab !== currentTab) return
        if (challengePresent) {
            cancelChainWalk()
            return
        }
        if (SystemClock.elapsedRealtime() > chainDeadlineMs || chainTapCount >= MAX_CHAIN_TAPS) {
            cancelChainWalk()
            return
        }
        runCatching {
            tab.webView.evaluateJavascript(LinkChainWalker.SCAN_JS) { result ->
                if (isFinishing || isDestroyed || !chainWalkEnabled || tab !== currentTab) return@evaluateJavascript
                val scan = LinkChainWalker.parse(result)
                if (scan == null || !scan.chain) {
                    cancelChainWalk()
                    return@evaluateJavascript
                }
                if (scan.ready && !scan.captcha && scan.vw > 0 && scan.vh > 0 && chainTapCount < MAX_CHAIN_TAPS) {
                    chainTapCount++
                    if (!chainSnackShown) {
                        chainSnackShown = true
                        showTransientSnack(
                            I18n.t("Following link chain — the site's own timer runs as-is"),
                            I18n.t("Stop"),
                        ) {
                            chainWalkEnabled = false
                            cancelChainWalk()
                        }
                    }
                    tapWebViewAt(tab, scan)
                }
                val r = Runnable { pollChainStep(tab) }
                chainPollTask = r
                uiHandler.postDelayed(r, CHAIN_POLL_MS)
            }
        }
    }

    private fun tapWebViewAt(tab: BrowserTab, scan: LinkChainWalker.Scan) {
        val wv = tab.webView
        if (wv.width <= 0 || wv.height <= 0) return
        val x = (wv.width * (scan.x / scan.vw)).toFloat().coerceIn(0f, wv.width.toFloat())
        val y = (wv.height * (scan.y / scan.vh)).toFloat().coerceIn(0f, wv.height.toFloat())
        runCatching {
            val now = SystemClock.uptimeMillis()
            val down = MotionEvent.obtain(now, now, MotionEvent.ACTION_DOWN, x, y, 0)
            wv.dispatchTouchEvent(down)
            down.recycle()
            val up = MotionEvent.obtain(now, now + 90L, MotionEvent.ACTION_UP, x, y, 0)
            wv.dispatchTouchEvent(up)
            up.recycle()
        }
    }

    private fun registerDetectedMedia(
        tab: BrowserTab,
        url: String,
        reqHeaders: Map<String, String>?,
        kind: PrismMediaExtractor.MediaKind,
        mime: String? = null,
        size: Long? = null,
        frameUrl: String? = null,
    ) {
        val key = PrismMediaExtractor.mediaKey(url)
        // Live captures have their OWN key set: a static scrape/probe that
        // claimed this key first (probedKeys) must never block the real
        // WebView-session capture with the exact CDN headers.
        if (!tab.liveKeys.add(key)) return
        val ref = frameUrl?.takeIf { it.isNotBlank() } ?: tab.url.ifBlank { startUrl }
        // Use the UA this WebView actually sends (settings.userAgentString,
        // which configureTabWebView sets per tab) — signed CDN URLs are
        // often bound to the exact browser request that produced them.
        val liveUa = runCatching { tab.webView.settings.userAgentString }.getOrNull()
            ?.takeIf { it.isNotBlank() } ?: effectiveUaForTab(tab)
        val headers = buildHeadersFromRequest(url, ref, reqHeaders, liveUa)
        val item = PrismMediaExtractor.MediaItem(
            key = key,
            url = url,
            kind = kind,
            mime = mime,
            size = size,
            quality = PrismMediaExtractor.qualityFromUrl(url),
            headers = headers,
            name = PrismMediaExtractor.mediaName(url, kind),
            frameUrl = ref,
            live = true,
        )
        addMediaToTab(tab, item)
    }

    private fun addMediaToTab(tab: BrowserTab, item: PrismMediaExtractor.MediaItem) {
        if (autoCloseWhenCloudflarePassed || addonConfig) return
        if (isPopupBlockedHost(tab, item.url)) return
        uiHandler.post {
            if (isFinishing || isDestroyed) return@post
            val updated = PrismMediaExtractor.addMedia(tab.mediaList, item)
            if (updated !== tab.mediaList) {
                tab.mediaList = updated
                if (tab === currentTab) {
                    updateVideoBadges()
                    activeVideoRefresh?.invoke()
                }
            }
        }
    }

    private fun addSubtitleToTab(tab: BrowserTab, url: String, lang: String, headers: Map<String, String>) {
        if (url.isBlank()) return
        synchronized(tab.subtitles) {
            tab.subtitles.putIfAbsent(url, SubtitleSource(lang.ifBlank { "Sub" }, url, headers = headers))
        }
    }

    // ---- Prism Video Picker Sheet -------------------------------------

    /**
     * Locks a sheet open expanded and non-draggable: with the default
     * draggable behavior, a finger-down scroll starting at the top of the
     * sheet's content dismisses the whole sheet instead of scrolling the
     * content underneath it (the reported "scrolling closes the dialog").
     * Close stays available via outside tap / system back.
     */
    private fun configureSheetDialog(dlg: BottomSheetDialog) {
        runCatching {
            dlg.behavior.isDraggable = false
            dlg.behavior.skipCollapsed = true
            dlg.behavior.state = BottomSheetBehavior.STATE_EXPANDED
        }
        dlg.setCanceledOnTouchOutside(true)
    }

    private fun openPrismVideoSheet() {
        val tab = currentTab ?: return
        val dlg = BottomSheetDialog(this)
        configureSheetDialog(dlg)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(0xFF0E1324.toInt())
            setPadding(dp(16), dp(14), dp(16), dp(22))
        }

        val headerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val titleTv = TextView(this).apply {
            text = I18n.t("Detected videos")
            textSize = 18f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
        }
        val playBestBtn = TextView(this).apply {
            text = "\u25B6 " + I18n.t("Play best")
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(accentInk)
            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(accentStart, accentEnd),
            ).apply { cornerRadius = dp(18).toFloat() }
            setPadding(dp(14), dp(8), dp(14), dp(8))
            isClickable = true
            visibility = View.GONE
        }
        headerRow.addView(titleTv, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        headerRow.addView(playBestBtn)
        root.addView(headerRow)

        val statusTv = TextView(this).apply {
            text = I18n.t("Scanning page & stream qualities…")
            textSize = 12f
            setTextColor(0xAAFFFFFF.toInt())
            setPadding(0, dp(6), 0, dp(10))
        }
        root.addView(statusTv)

        val scroll = ScrollView(this)
        val listBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(listBox, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        root.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(360)))

        dlg.setContentView(root)
        dlg.show()

        val variantsByKey = LinkedHashMap<String, List<PrismMediaExtractor.StreamVariant>>()
        val ytSources = ArrayList<PrismMediaExtractor.MediaItem>()
        val extraSubs = ArrayList<SubtitleSource>()

        fun allPlayableItems(): List<PrismMediaExtractor.MediaItem> {
            val base = PrismMediaExtractor.groupStreams(tab.mediaList).flatMap { it.ordered }
            return (ytSources + base).distinctBy { it.url }
        }

        /** URLs the probe proved dead / alive this scan (see the verification
         *  step below). Used to decide whether a tap needs a fresh token. */
        val probedDead = java.util.Collections.synchronizedSet(HashSet<String>())
        val probedAlive = java.util.Collections.synchronizedSet(HashSet<String>())

        /**
         * Plays [item] — or, when EVERY token we hold for it was proved dead,
         * first captures a fresh one from the live embed (what a browser
         * reload does) and then plays. This is the difference between "the
         * file is there but its signed URL expired" and "server failed".
         */
        fun launchOrRefresh(item: PrismMediaExtractor.MediaItem) {
            val cands = listOf(item.url) + item.altUrls
            val allDead = cands.isNotEmpty() && cands.all { it in probedDead }
            val frame = item.frameUrl
            // A webview-captured signed link is only valid for its session:
            // one minted more than ~90s ago is what 403s at the player. Take
            // a FRESH capture from the live page right before launching —
            // what a browser reload does, and what the reference client always
            // does because it plays the capture from the tap itself.
            val stale = System.currentTimeMillis() - item.ts > 90_000L
            val needsFresh = (allDead || (stale && !item.live)) &&
                !frame.isNullOrBlank() && tab.url.startsWith("http")
            if (!needsFresh) {
                dlg.dismiss()
                launchPlayerWithItems(item, allPlayableItems(), extraSubs + tab.subtitles.values)
                return
            }
            statusTv.text = I18n.t("Refreshing the link from the page…")
            uiHandler.post { probeIframeLive(tab, frame) }
            lifecycleScope.launch(Dispatchers.IO) {
                delay(3_500L)
                val refreshed = withContext(Dispatchers.Main) {
                    val match = tab.mediaList.firstOrNull { c ->
                        PrismMediaExtractor.sameFile(item.url, c.url) ||
                            (c.frameUrl == frame && c.kind == item.kind)
                    }
                    if (match != null && match.url != item.url) {
                        item.copy(
                            url = match.url,
                            altUrls = (listOf(item.url) + match.altUrls + match.url)
                                .filter { it != match.url }.distinct(),
                        )
                    } else item
                }
                withContext(Dispatchers.Main) {
                    if (dlg.isShowing) dlg.dismiss()
                    launchPlayerWithItems(refreshed, allPlayableItems(), extraSubs + tab.subtitles.values)
                }
            }
        }

        fun renderList(scanning: Boolean) {
            listBox.removeAllViews()
            val allItems = allPlayableItems()
            val families = PrismMediaExtractor.groupStreams(allItems)
            // One card per host+kind: token variants of the same video from
            // one host are a single link for display purposes (the best
            // family wins; the rest still ride along as player failover).
            val displayFamilies = run {
                val bestByHostKind = HashMap<String, PrismMediaExtractor.StreamFamily>()
                for (fam in families) {
                    val k = urlHost(fam.primary.url).lowercase(Locale.ROOT) + "|" + fam.primary.kind
                    val prev = bestByHostKind[k]
                    if (prev == null || (fam.primary.size ?: 0L) > (prev.primary.size ?: 0L)) {
                        bestByHostKind[k] = fam
                    }
                }
                families.filter { fam ->
                    val k = urlHost(fam.primary.url).lowercase(Locale.ROOT) + "|" + fam.primary.kind
                    bestByHostKind[k] === fam
                }
            }
            if (displayFamilies.isEmpty()) {
                statusTv.text = if (scanning) I18n.t("Extracting video streams from page…")
                else I18n.t("No video stream detected yet — start playing the video on the page, then tap again.")
                playBestBtn.visibility = View.GONE
                return
            }
            statusTv.text = if (scanning) "${displayFamilies.size} stream(s) found · checking qualities…"
            else "${displayFamilies.size} stream(s) ready · tap quality to play, or ⬇ to download"
            playBestBtn.visibility = View.VISIBLE
            playBestBtn.setOnClickListener {
                launchOrRefresh(displayFamilies.first().primary)
            }

            displayFamilies.forEach { fam ->
                val card = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    background = pillBg(0xFF171F3A.toInt(), 0x28FFFFFF, 14)
                    setPadding(dp(12), dp(10), dp(12), dp(10))
                }
                val primary = fam.primary
                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                }
                val infoCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
                infoCol.addView(TextView(this).apply {
                    text = PrismMediaExtractor.mediaLabel(primary)
                    textSize = 14f
                    typeface = Typeface.DEFAULT_BOLD
                    setTextColor(Color.WHITE)
                })
                infoCol.addView(TextView(this).apply {
                    text = "${urlHost(primary.url)} · ${primary.name}"
                    textSize = 11.5f
                    setTextColor(0x99FFFFFF.toInt())
                    maxLines = 1
                    ellipsize = TextUtils.TruncateAt.END
                })

                val playBtn = TextView(this).apply {
                    text = "\u25B6 Play"
                    textSize = 12f
                    typeface = Typeface.DEFAULT_BOLD
                    setTextColor(accentInk)
                    background = GradientDrawable(
                        GradientDrawable.Orientation.LEFT_RIGHT,
                        intArrayOf(accentStart, accentEnd),
                    ).apply { cornerRadius = dp(12).toFloat() }
                    setPadding(dp(11), dp(6), dp(11), dp(6))
                    isClickable = true
                    setOnClickListener {
                        launchOrRefresh(primary)
                    }
                }
                val dlBtn = TextView(this).apply {
                    text = "\u2B07"
                    textSize = 14f
                    typeface = Typeface.DEFAULT_BOLD
                    setTextColor(Color.WHITE)
                    background = pillBg(0xFF253055.toInt(), 0x33FFFFFF, 12)
                    setPadding(dp(10), dp(5), dp(10), dp(5))
                    isClickable = true
                    setOnClickListener {
                        dlg.dismiss()
                        enqueueMediaDownload(tab, primary, 0, 0L)
                    }
                }
                row.addView(infoCol, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                row.addView(playBtn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    leftMargin = dp(6); rightMargin = dp(6)
                })
                row.addView(dlBtn)
                card.addView(row)

                val variants = variantsByKey[primary.key].orEmpty()
                if (variants.size >= 2) {
                    val vScroll = HorizontalScrollView(this).apply {
                        isHorizontalScrollBarEnabled = false
                        setPadding(0, dp(8), 0, 0)
                    }
                    val vRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
                    variants.forEach { v ->
                        val chip = TextView(this).apply {
                            text = "\u25B6 ${v.label}"
                            textSize = 11.5f
                            setTextColor(Color.WHITE)
                            background = pillBg(0xFF222D52.toInt(), 0x4400B4DB, 10)
                            setPadding(dp(9), dp(5), dp(9), dp(5))
                            isClickable = true
                            setOnClickListener {
                                val chosen = if (v.isDash) primary else primary.copy(
                                    url = v.url,
                                    quality = v.height?.let { "${it}p" } ?: primary.quality,
                                )
                                dlg.dismiss()
                                launchPlayerWithItems(chosen, allItems, extraSubs + tab.subtitles.values)
                            }
                            setOnLongClickListener {
                                dlg.dismiss()
                                enqueueMediaDownload(tab, primary, v.height ?: 0, v.bandwidth ?: 0L)
                                true
                            }
                        }
                        vRow.addView(chip, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                            rightMargin = dp(6)
                        })
                    }
                    vScroll.addView(vRow)
                    card.addView(vScroll)
                }
                listBox.addView(card, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    bottomMargin = dp(8)
                })
            }
        }

        var scanInProgress = true
        activeVideoRefresh = { if (dlg.isShowing) renderList(scanning = scanInProgress) }
        dlg.setOnDismissListener { activeVideoRefresh = null }
        renderList(scanning = true)

        tab.webView.evaluateJavascript("window.__hikariPrismScan && window.__hikariPrismScan()", null)
        tab.webView.evaluateJavascript("document.documentElement ? document.documentElement.outerHTML : ''") { htmlLiteral ->
            val html = runCatching {
                val trimmed = htmlLiteral?.trim().orEmpty()
                if (trimmed.startsWith("\"")) JSONArray("[$trimmed]").optString(0) else trimmed
            }.getOrDefault("")

            lifecycleScope.launch(Dispatchers.IO) {
                val ytId = PrismMediaExtractor.extractYouTubeId(tab.url)
                if (ytId != null) {
                    runCatching { YouTubePlayables.resolve(ytId) }.getOrDefault(emptyList()).forEach { s ->
                        val kind = when {
                            s.isM3u8 -> PrismMediaExtractor.MediaKind.HLS
                            s.isMpd -> PrismMediaExtractor.MediaKind.DASH
                            else -> PrismMediaExtractor.MediaKind.VIDEO
                        }
                        ytSources.add(
                            PrismMediaExtractor.MediaItem(
                                key = PrismMediaExtractor.mediaKey(s.url),
                                url = s.url,
                                kind = kind,
                                quality = PrismMediaExtractor.qualityFromUrl(s.name),
                                headers = s.headers,
                                name = s.name,
                            )
                        )
                        extraSubs.addAll(s.subtitles)
                    }
                }

                if (html.isNotBlank() && tab.url.startsWith("http")) {
                    val bundle = PrismMediaExtractor.extractFromHtml(html, tab.url, tab.url)
                    bundle.subtitles.forEach { addSubtitleToTab(tab, it.url, it.lang, it.headers) }
                    for (m in bundle.items) addMediaToTab(tab, m)
                    for (fr in bundle.iframes.take(3)) {
                        runCatching { FallbackResolver.resolveEmbedUrl(fr, referer = tab.url) }.getOrDefault(emptyList())
                            .forEach { s ->
                                val kind = when {
                                    s.isM3u8 -> PrismMediaExtractor.MediaKind.HLS
                                    s.isMpd -> PrismMediaExtractor.MediaKind.DASH
                                    else -> PrismMediaExtractor.MediaKind.VIDEO
                                }
                                addMediaToTab(
                                    tab,
                                    PrismMediaExtractor.MediaItem(
                                        key = PrismMediaExtractor.mediaKey(s.url),
                                        url = s.url,
                                        kind = kind,
                                        quality = PrismMediaExtractor.qualityFromUrl(s.name),
                                        headers = s.headers,
                                        name = s.name.ifBlank { PrismMediaExtractor.mediaName(s.url, kind) },
                                    ),
                                )
                                s.subtitles.forEach { addSubtitleToTab(tab, it.url, it.lang, it.headers) }
                            }
                    }
                }

                val snapshot = withContext(Dispatchers.Main) { allPlayableItems() }

                // Verify-before-show: tokenized file hosts hand out a fresh
                // signed URL per request, so one video can sniff as 10+
                // links of which only the newest actually works. Probe every
                // non-live candidate (bounded parallelism, hard timeouts)
                // and drop the dead ones from the tab list — the picker and
                // the player then only ever see links that answer. Live
                // network captures are kept unprobed (the WebView just
                // fetched them successfully).
                // Order the token variants by "which one answers", never
                // delete: a probe can only prove a token dead for OUR client,
                // and the player's session may still accept another. Each
                // entry keeps its other tokens (altUrls), so one displayed
                // link still carries every candidate to the player.
                val toVerify = snapshot.filter { !it.live && (!it.altUrls.isEmpty() || it.size == null) }
                    .take(12)
                if (toVerify.isNotEmpty()) {
                    withContext(Dispatchers.Main) {
                        if (dlg.isShowing) statusTv.text = "Checking ${toVerify.size} link(s) actually work…"
                    }
                    val verifiedUrl = java.util.Collections.synchronizedMap(HashMap<String, Int>())
                    var budget = java.util.concurrent.atomic.AtomicInteger(24)
                    coroutineScope {
                        toVerify.map { item ->
                            async {
                                val candidates = (listOf(item.url) + item.altUrls).take(3)
                                for ((pos, u) in candidates.withIndex()) {
                                    if (budget.get() <= 0) break
                                    budget.decrementAndGet()
                                    val ok = runCatching {
                                        PrismMediaExtractor.probeStreamSafe(u, item.headers)
                                    }.getOrNull() != null
                                    if (ok) {
                                        verifiedUrl[u] = pos
                                        probedAlive.add(u)
                                        break
                                    } else {
                                        probedDead.add(u)
                                    }
                                }
                            }
                        }.awaitAll()
                    }
                    withContext(Dispatchers.Main) {
                        if (tab === currentTab) {
                            // Put the answering token first on each entry, and
                            // entries that answered ahead of the rest. Ordering
                            // only — nothing is removed.
                            tab.mediaList = tab.mediaList
                                .map { it ->
                                    val all = (listOf(it.url) + it.altUrls)
                                    val best = all.minByOrNull { u -> verifiedUrl[u] ?: Int.MAX_VALUE }
                                    if (best != null && best != it.url) {
                                        it.copy(url = best, altUrls = all.filter { u -> u != best })
                                    } else it
                                }
                                .sortedByDescending { it ->
                                    (listOf(it.url) + it.altUrls).any { u -> verifiedUrl.containsKey(u) }
                                }
                            updateVideoBadges()
                        }
                    }
                }

                for (item in snapshot.filter {
                    it.kind == PrismMediaExtractor.MediaKind.HLS || it.kind == PrismMediaExtractor.MediaKind.DASH
                }.take(4)) {
                    val vars = runCatching { PrismMediaExtractor.expandManifestVariants(item) }.getOrDefault(emptyList())
                    if (vars.isNotEmpty()) variantsByKey[item.key] = vars
                }

                withContext(Dispatchers.Main) {
                    scanInProgress = false
                    if (dlg.isShowing) renderList(scanning = false)
                }
            }
        }
    }

    private fun launchPlayerWithItems(
        primary: PrismMediaExtractor.MediaItem,
        allItems: List<PrismMediaExtractor.MediaItem>,
        subtitles: List<SubtitleSource>,
    ) {
        // One source per file: addMedia has already merged the same file's
        // token variants into one entry (url + altUrls), so the player's
        // server list shows one row per different file and the player itself
        // retries the other tokens of that file before giving up on it.
        val ordered = (listOf(primary) + allItems)
            .distinctBy { it.url }
            .filter { it.url.startsWith("http", true) }
        if (ordered.isEmpty()) {
            Toast.makeText(this, I18n.t("No playable video found"), Toast.LENGTH_SHORT).show()
            return
        }
        val subsJson = JSONArray().apply {
            subtitles.distinctBy { it.url }.forEach { s ->
                put(JSONObject().put("lang", s.lang).put("url", s.url))
            }
        }
        val sources = JSONArray()
        ordered.forEach { item ->
            val headersJson = JSONObject()
            item.headers.forEach { (k, v) -> if (v.isNotBlank()) headersJson.put(k, v) }
            if (!headersJson.has("User-Agent")) {
                headersJson.put("User-Agent", currentTab?.let { effectiveUaForTab(it) } ?: Http.UA)
            }
            if (!headersJson.has("Referer")) {
                val ref = item.frameUrl ?: currentTab?.url ?: startUrl
                if (ref.isNotBlank()) headersJson.put("Referer", ref)
            }
            if (!headersJson.has("Cookie")) {
                val cookie = runCatching { CookieManager.getInstance().getCookie(item.url) }.getOrNull()
                if (!cookie.isNullOrBlank()) headersJson.put("Cookie", cookie)
            }
            val label = item.quality?.let { "Web · $it · ${urlHost(item.url)}" } ?: "Web · ${urlHost(item.url)}"
            sources.put(
                JSONObject()
                    .put("name", label)
                    .put("url", item.url)
                    .put("headers", headersJson)
                    .put("isM3u8", item.kind == PrismMediaExtractor.MediaKind.HLS || item.url.contains(".m3u8", true))
                    .put("isMpd", item.kind == PrismMediaExtractor.MediaKind.DASH || item.url.contains(".mpd", true))
                    .put("isSs", item.kind == PrismMediaExtractor.MediaKind.SMOOTH || PrismMediaExtractor.isSmoothStreamingUrl(item.url))
                    // Other signed tokens of this same file: the player
                    // retries them silently when the first one 403s.
                    .put("alts", JSONArray().apply { item.altUrls.take(8).forEach { put(it) } })
                    .put("subtitles", subsJson),
            )
        }
        val title = currentTab?.title?.takeIf { it.isNotBlank() } ?: initialTitle
        startActivity(
            Intent(this, PlayerActivity::class.java).apply {
                putExtra("title", title)
                putExtra("sources", sources.toString())
            },
        )
    }

    private fun enqueueMediaDownload(
        tab: BrowserTab,
        item: PrismMediaExtractor.MediaItem,
        preferredHeight: Int,
        preferredBandwidth: Long,
    ) {
        val title = sanitizeFile(tab.title.ifBlank { initialTitle }).ifBlank { "Hikari Video" }
        val headers = LinkedHashMap<String, String>(item.headers)
        if (!headers.keys.any { it.equals("User-Agent", true) }) headers["User-Agent"] = effectiveUaForTab(tab)
        if (!headers.keys.any { it.equals("Cookie", true) }) {
            runCatching { CookieManager.getInstance().getCookie(item.url) }.getOrNull()?.takeIf { it.isNotBlank() }
                ?.let { headers["Cookie"] = it }
        }
        val task = DownloadTask(
            id = DownloadTask.idFor("webview", item.url, "", DownloadKind.EXPORT),
            title = title,
            sourceName = PrismMediaExtractor.mediaLabel(item),
            url = item.url,
            headers = headers,
            isM3u8 = item.kind == PrismMediaExtractor.MediaKind.HLS || item.url.contains(".m3u8", true),
            subtitles = tab.subtitles.values.toList(),
            preferredHeight = preferredHeight,
            preferredBandwidth = preferredBandwidth,
            kind = DownloadKind.EXPORT,
            createdAt = System.currentTimeMillis(),
        )
        runCatching {
            DownloadsRepository.enqueue(this, task)
            Toast.makeText(this, I18n.t("Downloading to phone storage…"), Toast.LENGTH_SHORT).show()
        }.onFailure {
            Toast.makeText(this, I18n.t("Could not start the download."), Toast.LENGTH_SHORT).show()
        }
    }

    private fun handleWebDownload(
        tab: BrowserTab,
        dlUrl: String,
        userAgent: String,
        contentDisposition: String?,
        mimetype: String?,
        contentLength: Long,
    ) {
        if (!dlUrl.startsWith("http", true)) return
        val kind = PrismMediaExtractor.classifyMedia(dlUrl, mimetype, "media")
        val headers = buildHeadersFromRequest(dlUrl, tab.url, null, userAgent.ifBlank { effectiveUaForTab(tab) })
        if (kind != null && kind != PrismMediaExtractor.MediaKind.SUBTITLE && kind != PrismMediaExtractor.MediaKind.SEGMENT) {
            val item = PrismMediaExtractor.MediaItem(
                key = PrismMediaExtractor.mediaKey(dlUrl),
                url = dlUrl,
                kind = kind,
                mime = mimetype,
                size = contentLength.takeIf { it > 0L },
                quality = PrismMediaExtractor.qualityFromUrl(dlUrl),
                headers = headers,
                name = PrismMediaExtractor.mediaName(dlUrl, kind),
                frameUrl = tab.url,
            )
            addMediaToTab(tab, item)
            AlertDialog.Builder(this)
                .setTitle(item.name)
                .setMessage(PrismMediaExtractor.mediaLabel(item))
                .setPositiveButton(I18n.t("Play in Hikari")) { _, _ ->
                    launchPlayerWithItems(item, tab.mediaList, tab.subtitles.values.toList())
                }
                .setNegativeButton(I18n.t("Download")) { _, _ ->
                    enqueueMediaDownload(tab, item, 0, 0L)
                }
                .setNeutralButton(I18n.t("Cancel"), null)
                .show()
            return
        }
        runCatching {
            val filename = URLUtil.guessFileName(dlUrl, contentDisposition, mimetype)
            val dm = getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            val req = DownloadManager.Request(Uri.parse(dlUrl)).apply {
                setTitle(filename)
                setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, filename)
                headers["Cookie"]?.let { addRequestHeader("Cookie", it) }
                headers["Referer"]?.let { addRequestHeader("Referer", it) }
                headers["User-Agent"]?.let { addRequestHeader("User-Agent", it) }
            }
            dm.enqueue(req)
            Toast.makeText(this, "Downloading $filename…", Toast.LENGTH_SHORT).show()
        }.onFailure {
            Toast.makeText(this, "Download failed: ${it.message}", Toast.LENGTH_SHORT).show()
        }
    }

    // ---- uBlock Origin Panel (Instant Whitelist & Blacklist) ----

    private fun openUBlockSheet() {
        val tab = currentTab ?: return
        val app = applicationContext as HikariApp
        val dlg = BottomSheetDialog(this)
        configureSheetDialog(dlg)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(0xFF0E1324.toInt())
            setPadding(dp(16), dp(14), dp(16), dp(22))
        }

        val headerTv = TextView(this).apply {
            text = "uBlock Origin Shield"
            textSize = 18f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
        }
        val statsTv = TextView(this).apply {
            textSize = 12f
            setTextColor(0xAAFFFFFF.toInt())
            setPadding(0, dp(2), 0, dp(10))
        }
        root.addView(headerTv)
        root.addView(statsTv)

        val powerCard = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = pillBg(0xFF171F3A.toInt(), 0x33FFFFFF, 14)
            setPadding(dp(12), dp(10), dp(12), dp(10))
        }
        val powerInfo = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val powerTitle = TextView(this).apply {
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
        }
        val powerSub = TextView(this).apply {
            textSize = 11.5f
            setTextColor(0x99FFFFFF.toInt())
        }
        powerInfo.addView(powerTitle)
        powerInfo.addView(powerSub)
        val powerBtn = TextView(this).apply {
            textSize = 12.5f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(12), dp(8), dp(12), dp(8))
            isClickable = true
        }
        powerCard.addView(powerInfo, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        powerCard.addView(powerBtn)
        root.addView(powerCard)

        val inputRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(12), 0, dp(8))
        }
        val domainInput = EditText(this).apply {
            hint = I18n.t("Enter domain (e.g. site.com)")
            setHintTextColor(0x88FFFFFF.toInt())
            setTextColor(Color.WHITE)
            textSize = 13f
            setSingleLine(true)
            background = pillBg(0xFF171F3A.toInt(), 0x33FFFFFF, 10)
            setPadding(dp(10), dp(8), dp(10), dp(8))
        }
        val addWhiteBtn = TextView(this).apply {
            text = "+ Whitelist"
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.BLACK)
            background = pillBg(0xFF4ADE80.toInt(), 0, 10)
            setPadding(dp(10), dp(8), dp(10), dp(8))
            isClickable = true
        }
        val addBlackBtn = TextView(this).apply {
            text = "+ Blacklist"
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            background = pillBg(0xFFEF4444.toInt(), 0, 10)
            setPadding(dp(10), dp(8), dp(10), dp(8))
            isClickable = true
        }
        inputRow.addView(domainInput, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        inputRow.addView(addWhiteBtn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            leftMargin = dp(6)
        })
        inputRow.addView(addBlackBtn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            leftMargin = dp(6)
        })
        root.addView(inputRow)

        var activeSection = 0
        val tabBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(4), 0, dp(8))
        }
        val tabTitles = listOf("This Page", "Whitelist", "Blacklist", "Shield")
        val tabButtons = ArrayList<TextView>()

        val bodyScroll = ScrollView(this)
        val bodyBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        bodyScroll.addView(bodyBox, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        fun applyDomainChange(white: Boolean, domain: String, reload: Boolean = true, dismissAfter: Boolean = false) {
            val norm = AdBlocker.normalizeDomain(domain)
            if (norm.isBlank()) return
            // Immediate synchronous memory update BEFORE IO store finishes!
            if (white) {
                manualWhiteImmediate = manualWhiteImmediate + norm
                manualBlackImmediate = manualBlackImmediate - norm
                popupBlockHosts = popupBlockHosts - norm
            } else {
                manualBlackImmediate = manualBlackImmediate + norm
                manualWhiteImmediate = manualWhiteImmediate - norm
                popupBlockHosts = popupBlockHosts + norm
                popupAllowHosts = popupAllowHosts - norm
            }
            lifecycleScope.launch(Dispatchers.IO) {
                if (white) AdBlocker.addToWhitelist(app, norm) else AdBlocker.addToBlacklist(app, norm)
                adEngine = AdBlocker.currentEngineOrNull() ?: adEngine
                withContext(Dispatchers.Main) {
                    if (!white) {
                        tab.mediaList = tab.mediaList.filterNot { m ->
                            val mh = WebPageShield.hostOf(m.url)
                            mh != null && AdBlocker.matches(mh, setOf(norm))
                        }
                        updateVideoBadges()
                        activeVideoRefresh?.invoke()
                    }
                    updateChromeState()
                    if (reload) tab.webView.reload()
                    if (dismissAfter) dlg.dismiss() else activeUblockRefresh?.invoke()
                }
            }
        }

        fun renderSheet() {
            val host = currentPageHost(tab).orEmpty()
            val eng = adEngine
            val totalRules = eng?.totalRulesCount ?: 0
            statsTv.text = "${tab.blockedCount.get()} blocked on page · $totalRules active rules"

            val siteWhitelisted = isSiteWhitelistedNow(host)
            if (host.isBlank()) {
                powerCard.visibility = View.GONE
            } else {
                powerCard.visibility = View.VISIBLE
                if (siteWhitelisted) {
                    powerTitle.text = "Whitelisted on $host"
                    powerSub.text = "Ads & popups allowed on this site"
                    powerBtn.text = "Enable Shield"
                    powerBtn.setTextColor(Color.WHITE)
                    powerBtn.background = pillBg(0xFFEF4444.toInt(), 0, 12)
                } else {
                    powerTitle.text = "Protected on $host"
                    powerSub.text = "uBlock filter, popup & script shield active"
                    powerBtn.text = "Whitelist Site"
                    powerBtn.setTextColor(Color.BLACK)
                    powerBtn.background = pillBg(0xFF4ADE80.toInt(), 0, 12)
                }
                powerBtn.setOnClickListener {
                    // OPTIMISTIC: the toggle is a memory flag first. Flip it,
                    // repaint the sheet and re-arm the live page on THIS
                    // frame, then persist in the background. The button used
                    // to sit unchanged for the whole store+engine round trip,
                    // which read as "nothing happened" and invited repeat taps.
                    if (siteWhitelisted) {
                        manualWhiteImmediate = manualWhiteImmediate - host
                    } else {
                        manualWhiteImmediate = manualWhiteImmediate + host
                        manualBlackImmediate = manualBlackImmediate - host
                    }
                    val nowWhite = !siteWhitelisted
                    runCatching { injectUBlockShield(tab.webView, tab) }
                    renderSheet()
                    updateChromeState()
                    Toast.makeText(
                        this@WebViewActivity,
                        if (nowWhite) "Whitelisted $host — active immediately" else "Shield active on $host",
                        Toast.LENGTH_SHORT,
                    ).show()
                    lifecycleScope.launch(Dispatchers.IO) {
                        runCatching { AdBlocker.toggleSiteWhitelist(app, host) }
                        val rebuilt = AdBlocker.currentEngineOrNull()
                        withContext(Dispatchers.Main) {
                            if (rebuilt != null) adEngine = rebuilt
                            // One reload after the store write, so the page
                            // re-runs with the final rule set; no UI wait.
                            tab.webView.reload()
                            renderSheet()
                        }
                    }
                }
            }

            tabButtons.forEachIndexed { idx, tv ->
                val sel = idx == activeSection
                tv.setTextColor(if (sel) accentInk else Color.WHITE)
                tv.background = pillBg(if (sel) accentStart else 0xFF171F3A.toInt(), 0x22FFFFFF, 10)
            }

            bodyBox.removeAllViews()
            when (activeSection) {
                0 -> {
                    val blockedList = synchronized(tab.blockedHosts) { tab.blockedHosts.toList() }
                    val allowedList = synchronized(tab.allowedHosts) { tab.allowedHosts.toList() }
                    val popups = synchronized(tab.blockedEvents) { tab.blockedEvents.filter { it.kind != "ad" }.reversed() }

                    if (popups.isNotEmpty()) {
                        bodyBox.addView(sectionHeader("Blocked Popups / Redirects (${popups.size})"))
                        popups.take(8).forEach { ev ->
                            bodyBox.addView(domainActionRow(
                                label = "${ev.kind.uppercase(Locale.ROOT)} · ${ev.host.ifBlank { ev.url.take(36) }}",
                                sub = ev.url.take(64),
                                actionLabel = "Open",
                                actionColor = 0xFF4ADE80.toInt(),
                                actionTextColor = Color.BLACK,
                            ) {
                                if (ev.host.isNotBlank()) applyDomainChange(true, ev.host, reload = false)
                                if (ev.url.startsWith("http", true)) tab.webView.loadUrl(ev.url)
                                dlg.dismiss()
                            })
                        }
                    }

                    bodyBox.addView(sectionHeader("Blocked Domains (${blockedList.size})"))
                    if (blockedList.isEmpty()) {
                        bodyBox.addView(mutedHint("No requests blocked on this page."))
                    } else {
                        val reasonByHost = synchronized(tab.blockedEvents) {
                            tab.blockedEvents.associate { it.host to it.reason }
                        }
                        blockedList.forEach { d ->
                            val why = reasonByHost[d]?.takeIf { it.isNotBlank() }
                            bodyBox.addView(domainActionRow(
                                label = d,
                                sub = if (why != null) "Blocked · $why" else "Blocked",
                                actionLabel = "Whitelist",
                                actionColor = 0xFF4ADE80.toInt(),
                                actionTextColor = Color.BLACK,
                            ) {
                                applyDomainChange(true, d)
                                Toast.makeText(this@WebViewActivity, "Whitelisted $d", Toast.LENGTH_SHORT).show()
                            })
                        }
                    }

                    // Group by registrable-ish domain (www.x and x are one row),
                    // label what the host actually is, and stop offering a
                    // blind Blacklist tap on fonts or on the CDN serving this
                    // page's video.
                    val allowedGrouped = allowedList.groupBy { it.removePrefix("www.") }
                    bodyBox.addView(sectionHeader("Allowed 3rd-Party Domains (${allowedGrouped.size})"))
                    if (allowedGrouped.isEmpty()) {
                        bodyBox.addView(mutedHint("None observed."))
                    } else {
                        val mediaHosts = tab.mediaList.mapNotNull {
                            runCatching { URI(it.url).host?.lowercase(Locale.ROOT) }.getOrNull()
                        }.toSet()
                        allowedGrouped.forEach { (root, hosts) ->
                            val isFonts = hosts.any {
                                it.contains("fonts.") || it.contains("gstatic.com") ||
                                    it.contains("googleapis.com")
                            }
                            val servesMedia = hosts.any { it in mediaHosts }
                            when {
                                isFonts -> bodyBox.addView(
                                    mutedHint("$root — Fonts"))
                                else -> bodyBox.addView(domainActionRow(
                                    label = root,
                                    sub = when {
                                        servesMedia ->
                                            "Video CDN on this page — Blacklist may break the video"
                                        hosts.size > 1 -> "${hosts.size} hosts · Allowed"
                                        else -> "Allowed"
                                    },
                                    actionLabel = "Blacklist",
                                    actionColor = 0xFFEF4444.toInt(),
                                    actionTextColor = Color.WHITE,
                                ) {
                                    applyDomainChange(false, root)
                                    Toast.makeText(this@WebViewActivity, "Blacklisted $root", Toast.LENGTH_SHORT).show()
                                })
                            }
                        }
                    }
                }
                1 -> {
                    val whites = manualWhiteImmediate.ifEmpty { eng?.manualWhitelisted.orEmpty() }.toList().sorted()
                    bodyBox.addView(sectionHeader("Whitelisted Sites (${whites.size})"))
                    if (whites.isEmpty()) {
                        bodyBox.addView(mutedHint("No sites whitelisted."))
                    } else {
                        whites.forEach { d ->
                            bodyBox.addView(domainTwoActionRow(
                                label = d,
                                btn1 = "Blacklist" to 0xFFEF4444.toInt(),
                                onBtn1 = { applyDomainChange(false, d) },
                                btn2 = "Remove" to 0xFF2B355B.toInt(),
                                onBtn2 = {
                                    manualWhiteImmediate = manualWhiteImmediate - d
                                    lifecycleScope.launch(Dispatchers.IO) {
                                        AdBlocker.removeFromWhitelist(app, d)
                                        adEngine = AdBlocker.currentEngineOrNull() ?: adEngine
                                        withContext(Dispatchers.Main) {
                                            updateChromeState()
                                            tab.webView.reload()
                                            renderSheet()
                                        }
                                    }
                                },
                            ))
                        }
                    }
                }
                2 -> {
                    val manualBlacks = manualBlackImmediate.ifEmpty { eng?.manualBlocked.orEmpty() }
                    // Domains blocked by a filter list on this page also belong
                    // in the blacklist view (state: blocked-by-list), with a
                    // Whitelist action — not a second "Block" offer.
                    val listBlocked = synchronized(tab.blockedHosts) { tab.blockedHosts.toList() }
                        .filter { d -> manualBlacks.none { AdBlocker.matches(d, setOf(it)) } }
                        .sorted()
                    val blacks = (manualBlacks + listBlocked).distinct().sorted()
                    bodyBox.addView(sectionHeader("Blacklisted Domains (${blacks.size})"))
                    if (blacks.isEmpty()) {
                        bodyBox.addView(mutedHint("No manually blacklisted domains yet."))
                    } else {
                        blacks.forEach { d ->
                            if (d in listBlocked) {
                                // Blocked by a list, not manually: the only
                                // useful action is Whitelist (no dead Remove).
                                bodyBox.addView(domainActionRow(
                                    label = d,
                                    sub = "Blocked by list on this page",
                                    actionLabel = "Whitelist",
                                    actionColor = 0xFF22C55E.toInt(),
                                    actionTextColor = Color.WHITE,
                                ) {
                                    applyDomainChange(true, d)
                                })
                            } else {
                            bodyBox.addView(domainTwoActionRow(
                                label = d,
                                btn1 = "Whitelist" to 0xFF22C55E.toInt(),
                                onBtn1 = { applyDomainChange(true, d) },
                                btn2 = "Remove" to 0xFF2B355B.toInt(),
                                onBtn2 = {
                                    manualBlackImmediate = manualBlackImmediate - d
                                    popupBlockHosts = popupBlockHosts - d
                                    lifecycleScope.launch(Dispatchers.IO) {
                                        AdBlocker.removeFromBlacklist(app, d)
                                        adEngine = AdBlocker.currentEngineOrNull() ?: adEngine
                                        withContext(Dispatchers.Main) {
                                            updateChromeState()
                                            tab.webView.reload()
                                            renderSheet()
                                        }
                                    }
                                },
                            ))
                            }
                        }
                    }
                }
                3 -> {
                    fun toggleRow(title: String, checked: Boolean, onChange: (Boolean) -> Unit): LinearLayout {
                        val r = LinearLayout(this).apply {
                            orientation = LinearLayout.HORIZONTAL
                            gravity = Gravity.CENTER_VERTICAL
                            setPadding(dp(4), dp(8), dp(4), dp(8))
                        }
                        r.addView(TextView(this).apply {
                            text = title
                            textSize = 14f
                            setTextColor(Color.WHITE)
                        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                        r.addView(Switch(this).apply {
                            isChecked = checked
                            setOnCheckedChangeListener { _, isChecked -> onChange(isChecked) }
                        })
                        return r
                    }
                    bodyBox.addView(sectionHeader("Shield Controls"))
                    bodyBox.addView(toggleRow("Global uBlock Shield", adEnabled) { on ->
                        adEnabled = on
                        lifecycleScope.launch(Dispatchers.IO) {
                            app.store.setAdEnabled(on)
                            AdBlocker.notifyChanged()
                        }
                        updateChromeState()
                        tab.webView.reload()
                    })
                    bodyBox.addView(toggleRow("Popup & Popunder Shield", popupProtection) { on ->
                        popupProtection = on
                        lifecycleScope.launch(Dispatchers.IO) { app.store.setWebviewPopup(on) }
                    })
                    bodyBox.addView(toggleRow("Auto-Redirect Guard", redirectProtection) { on ->
                        redirectProtection = on
                        lifecycleScope.launch(Dispatchers.IO) { app.store.setWebviewRedirect(on) }
                    })
                    bodyBox.addView(toggleRow("Auto-follow Link Chains", chainWalkEnabled) { on ->
                        chainWalkEnabled = on
                        lifecycleScope.launch(Dispatchers.IO) { app.store.setWebviewChainWalk(on) }
                        if (!on) cancelChainWalk()
                    })
                    val siteForStrict = host.ifBlank { WebPageShield.hostOf(tab.url).orEmpty() }
                    if (siteForStrict.isNotBlank()) {
                        val isStrict = WebPageShield.level(this, siteForStrict) == WebPageShield.Level.STRICT
                        bodyBox.addView(toggleRow("Strict Tap Shield (${WebPageShield.siteKey(siteForStrict)})", isStrict) { on ->
                            WebPageShield.setLevel(
                                this,
                                siteForStrict,
                                if (on) WebPageShield.Level.STRICT else WebPageShield.Level.STANDARD,
                            )
                            // The document-start JS shield is intentionally not
                            // installed in the visible browser (WAF/anti-bot
                            // pages reload forever when built-ins are wrapped).
                            tab.webView.reload()
                        })
                    }
                    bodyBox.addView(toggleRow("Desktop Mode (This Tab)", tab.desktopMode) { on ->
                        tab.desktopMode = on
                        tab.webView.settings.userAgentString = effectiveUaForTab(tab)
                        tab.webView.reload()
                        dlg.dismiss()
                    })

                    bodyBox.addView(sectionHeader("Hosts & Filter Lists"))
                    val quickPresets = listOf(
                        AdBlocker.PRESETS.first { it.name.contains("StevenBlack") },
                        AdBlocker.PRESETS.first { it.name.contains("AdAway") },
                        AdBlocker.PRESETS.first { it.name.contains("HaGeZi") },
                        AdBlocker.PRESETS.first { it.name == "EasyList" },
                        AdBlocker.PRESETS.first { it.name.contains("uBlock Origin") },
                        AdBlocker.PRESETS.first { it.name.contains("AdGuard Base") },
                    )
                    val presetWrap = LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL
                    }
                    lifecycleScope.launch(Dispatchers.IO) {
                        val activeLists = runCatching { app.store.adLists() }.getOrDefault(emptyList())
                        withContext(Dispatchers.Main) {
                            presetWrap.removeAllViews()
                            quickPresets.forEach { preset ->
                                val enabledPreset = activeLists.any { it.url == preset.url }
                                presetWrap.addView(toggleRow(preset.name, enabledPreset) { on ->
                                    lifecycleScope.launch(Dispatchers.IO) {
                                        val now = runCatching { app.store.adLists() }.getOrDefault(emptyList()).toMutableList()
                                        if (on) {
                                            if (now.none { it.url == preset.url }) {
                                                now += preset
                                                AdBlocker.download(preset.url, app)
                                            }
                                        } else {
                                            now.removeAll { it.url == preset.url }
                                        }
                                        app.store.setAdLists(now)
                                        AdBlocker.notifyChanged()
                                        adEngine = AdBlocker.currentEngineOrNull() ?: adEngine
                                        withContext(Dispatchers.Main) { renderSheet() }
                                    }
                                })
                            }
                            val urlRow = LinearLayout(this@WebViewActivity).apply {
                                orientation = LinearLayout.HORIZONTAL
                                gravity = Gravity.CENTER_VERTICAL
                                setPadding(0, dp(4), 0, dp(4))
                            }
                            val urlInput = EditText(this@WebViewActivity).apply {
                                hint = "Hosts/filter URL to import"
                                setHintTextColor(0x88FFFFFF.toInt())
                                setTextColor(Color.WHITE)
                                textSize = 12.5f
                                setSingleLine(true)
                                background = pillBg(0xFF171F3A.toInt(), 0x33FFFFFF, 10)
                                setPadding(dp(10), dp(8), dp(10), dp(8))
                            }
                            val importBtn = TextView(this@WebViewActivity).apply {
                                text = "Import"
                                textSize = 12f
                                typeface = Typeface.DEFAULT_BOLD
                                setTextColor(accentInk)
                                background = pillBg(accentStart, 0, 10)
                                setPadding(dp(12), dp(8), dp(12), dp(8))
                                isClickable = true
                                setOnClickListener {
                                    val u = urlInput.text?.toString()?.trim().orEmpty()
                                    if (!u.startsWith("http", true)) {
                                        Toast.makeText(this@WebViewActivity, "Enter a valid URL", Toast.LENGTH_SHORT).show()
                                        return@setOnClickListener
                                    }
                                    urlInput.setText("")
                                    lifecycleScope.launch(Dispatchers.IO) {
                                        val downloaded = AdBlocker.download(u, app)
                                        val now = runCatching { app.store.adLists() }.getOrDefault(emptyList()).toMutableList()
                                        val label = WebPageShield.hostOf(u) ?: "Custom Hosts"
                                        if (now.none { it.url == u }) now += AdBlocker.HostList(label, u)
                                        app.store.setAdLists(now)
                                        AdBlocker.notifyChanged()
                                        withContext(Dispatchers.Main) {
                                            Toast.makeText(
                                                this@WebViewActivity,
                                                "Imported ${downloaded.size} entries",
                                                Toast.LENGTH_SHORT,
                                            ).show()
                                            renderSheet()
                                        }
                                    }
                                }
                            }
                            urlRow.addView(urlInput, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                            urlRow.addView(importBtn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { leftMargin = dp(6) })
                            presetWrap.addView(urlRow)
                        }
                    }
                    bodyBox.addView(presetWrap)

                    bodyBox.addView(sectionHeader("Cosmetic Element Blocker"))
                    bodyBox.addView(domainActionRow(
                        label = "Pick element to hide on page",
                        sub = "${blockedSelectors.size} custom rules saved",
                        actionLabel = "Pick",
                        actionColor = accentStart,
                        actionTextColor = accentInk,
                    ) {
                        dlg.dismiss()
                        toggleBlockMode()
                    })
                }
            }
        }

        tabTitles.forEachIndexed { idx, t ->
            val btn = TextView(this).apply {
                text = t
                textSize = 12f
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
                setPadding(dp(8), dp(7), dp(8), dp(7))
                isClickable = true
                setOnClickListener {
                    activeSection = idx
                    renderSheet()
                }
            }
            tabButtons.add(btn)
            tabBar.addView(btn, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                if (idx > 0) leftMargin = dp(6)
            })
        }

        addWhiteBtn.setOnClickListener {
            val raw = domainInput.text?.toString()?.trim().orEmpty().ifBlank { currentPageHost(tab).orEmpty() }
            val norm = AdBlocker.normalizeDomain(raw)
            if (norm.isBlank()) {
                Toast.makeText(this, "Enter a domain", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            domainInput.setText("")
            applyDomainChange(true, norm)
            Toast.makeText(this, "Whitelisted $norm — active immediately", Toast.LENGTH_SHORT).show()
        }

        addBlackBtn.setOnClickListener {
            val raw = domainInput.text?.toString()?.trim().orEmpty().ifBlank { currentPageHost(tab).orEmpty() }
            val norm = AdBlocker.normalizeDomain(raw)
            if (norm.isBlank()) {
                Toast.makeText(this, "Enter a domain", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            domainInput.setText("")
            applyDomainChange(false, norm)
            Toast.makeText(this, "Blacklisted $norm — blocked everywhere", Toast.LENGTH_SHORT).show()
        }

        root.addView(tabBar)
        root.addView(bodyScroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(310)))

        activeUblockRefresh = { if (dlg.isShowing) renderSheet() }
        dlg.setOnDismissListener { activeUblockRefresh = null }
        renderSheet()
        dlg.setContentView(root)
        dlg.show()
    }

    // ---- Tab Switcher Sheet --------------------------------------------

    private fun openTabSwitcherSheet() {
        val dlg = BottomSheetDialog(this)
        configureSheetDialog(dlg)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(0xFF0E1324.toInt())
            setPadding(dp(16), dp(14), dp(16), dp(22))
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, dp(10))
        }
        header.addView(TextView(this).apply {
            text = "Tabs (${tabs.size})"
            textSize = 18f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        header.addView(TextView(this).apply {
            text = "+ New Tab"
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(accentInk)
            background = pillBg(accentStart, 0, 14)
            setPadding(dp(12), dp(7), dp(12), dp(7))
            isClickable = true
            setOnClickListener {
                dlg.dismiss()
                openNewTab("https://www.google.com", "Google", currentTab?.desktopMode ?: false)
            }
        })
        root.addView(header)

        val scroll = ScrollView(this)
        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(list)

        tabs.forEachIndexed { idx, t ->
            val active = idx == activeTabIndex
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = pillBg(
                    if (active) 0xFF1F2B50.toInt() else 0xFF151C34.toInt(),
                    if (active) accentStart else 0x22FFFFFF,
                    12,
                )
                setPadding(dp(12), dp(10), dp(10), dp(10))
                isClickable = true
                setOnClickListener {
                    dlg.dismiss()
                    switchToTab(idx)
                }
            }
            val info = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            info.addView(TextView(this).apply {
                text = (if (t.desktopMode) "[Desktop] " else "") + t.title.ifBlank { t.url.ifBlank { "New Tab" } }
                textSize = 14f
                typeface = if (active) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                setTextColor(Color.WHITE)
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
            })
            info.addView(TextView(this).apply {
                text = t.url
                textSize = 11f
                setTextColor(0x88FFFFFF.toInt())
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
            })
            val closeBtn = TextView(this).apply {
                text = "\u2715"
                textSize = 15f
                setTextColor(0xBBFFFFFF.toInt())
                setPadding(dp(10), dp(4), dp(6), dp(4))
                isClickable = true
                setOnClickListener {
                    dlg.dismiss()
                    closeTab(idx)
                }
            }
            card.addView(info, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            card.addView(closeBtn)
            list.addView(card, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(8)
            })
        }

        root.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(300)))
        dlg.setContentView(root)
        dlg.show()
    }

    // ---- Menu & Utility Actions ----------------------------------------

    private fun toggleBookmarkCurrentSite() {
        val tab = currentTab ?: return
        val curUrl = tab.url.ifBlank { startUrl }
        val app = applicationContext as HikariApp
        val bookmarked = savedSites.any { it.url.equals(curUrl, ignoreCase = true) }
        lifecycleScope.launch(Dispatchers.IO) {
            if (bookmarked) {
                runCatching { app.store.removeSite(curUrl) }
            } else {
                val siteName = tab.title.takeIf { it.isNotBlank() && !it.startsWith("http") }
                    ?: shortHostLabel(curUrl)
                runCatching { app.store.addSite(Site(name = siteName, url = curUrl)) }
            }
            withContext(Dispatchers.Main) {
                Toast.makeText(
                    this@WebViewActivity,
                    if (bookmarked) "Removed from Webview sites" else "Saved to Webview sites",
                    Toast.LENGTH_SHORT,
                ).show()
                updateChromeState()
            }
        }
    }

    private fun showMenu(anchor: View) {
        val tab = currentTab ?: return
        val menu = PopupMenu(this, anchor, Gravity.END)
        val curUrl = tab.url.ifBlank { startUrl }
        val isBookmarked = savedSites.any { it.url.equals(curUrl, ignoreCase = true) }

        menu.menu.add(0, 5, 1, "\u25B6 Extract / Play video")
        menu.menu.add(0, 20, 2, if (tab.desktopMode) "\u2714 Desktop site (ON)" else "Desktop site")
        menu.menu.add(0, 21, 3, if (isBookmarked) "\u2605 Remove bookmark" else "\u2606 Save to Webview sites")
        menu.menu.add(0, 22, 4, "\uD83D\uDD0D Find in page")
        menu.menu.add(0, 23, 5, "uBlock Shield (${tab.blockedCount.get()} blocked)")
        menu.menu.add(0, 24, 6, "Copy / Share URL")
        menu.menu.add(0, 6, 7, "Open in external browser")
        menu.menu.add(0, 7, 8, if (translateEnabled) "\u2714 Translate to English" else "Translate page")
        menu.menu.add(0, 8, 9, "Hide page element")
        menu.menu.add(0, 25, 10, if (toolbarCollapsed) "Show browser bar" else "Hide browser bar")
        menu.menu.add(0, 3, 11, I18n.t(if (mouseMode) "Mouse off" else "Mouse cursor"))
        menu.menu.add(0, 4, 12, I18n.t("Close browser"))

        menu.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                3 -> toggleMouse()
                4 -> finish()
                5 -> openPrismVideoSheet()
                6 -> runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(curUrl))) }
                7 -> {
                    translateEnabled = !translateEnabled
                    if (translateEnabled) tab.webView.evaluateJavascript(TRANSLATE_JS, null)
                }
                8 -> toggleBlockMode()
                20 -> {
                    tab.desktopMode = !tab.desktopMode
                    tab.webView.settings.userAgentString = effectiveUaForTab(tab)
                    tab.webView.reload()
                }
                21 -> toggleBookmarkCurrentSite()
                22 -> toggleFindBar(true)
                23 -> openUBlockSheet()
                24 -> {
                    val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("URL", curUrl))
                    Toast.makeText(this, "Copied URL", Toast.LENGTH_SHORT).show()
                }
                25 -> setToolbarCollapsed(!toolbarCollapsed)
            }
            true
        }
        menu.show()
    }

    private fun rememberBlockedRedirect(tab: BrowserTab, url: String) {
        tab.lastBlockedRedirectUrl = url
        tab.lastBlockedRedirectHost = runCatching { URI(url).host }.getOrNull()
        val host = tab.lastBlockedRedirectHost ?: return
        val nowMs = SystemClock.elapsedRealtime()
        if (host == lastBlockedSnackHost && nowMs - lastBlockedSnackAtMs < 15_000L) return
        lastBlockedSnackHost = host
        lastBlockedSnackAtMs = nowMs
        if (tab === currentTab) {
            showTransientSnack(I18n.t("Blocked a redirect to $host"), I18n.t("Allow")) {
                loadBlockedRedirect(tab)
            }
        }
    }

    /** Loads the remembered blocked redirect with its host allowed — the
     *  exact path manual omnibox entry takes. False when none is pending. */
    private fun loadBlockedRedirect(tab: BrowserTab): Boolean {
        val url = tab.lastBlockedRedirectUrl?.takeIf { it.isNotBlank() } ?: return false
        val host = tab.lastBlockedRedirectHost
        tab.lastBlockedRedirectUrl = null
        tab.lastBlockedRedirectHost = null
        if (!host.isNullOrBlank()) {
            allowedRedirectHosts = allowedRedirectHosts + host
            lifecycleScope.launch(Dispatchers.IO) {
                runCatching {
                    (applicationContext as HikariApp).store.setWebviewRedirectAllow(allowedRedirectHosts.toList())
                }
            }
        }
        chainTapCount = 0
        chainDeadlineMs = 0L
        tab.webView.loadUrl(url)
        return true
    }

    private fun isRedirectAllowed(url: String?): Boolean =
        RedirectAllow.allowsIn(url, allowedRedirectHosts + RedirectAllow.now())

    // ---- TV Mouse Cursor ----

    private var cursorLastDir: Int = 0
    private var cursorHoldCount: Int = 0
    private val cursorHandler = Handler(Looper.getMainLooper())

    private fun toggleMouse() {
        mouseMode = !mouseMode
        MouseMode.enabled = mouseMode
        cursorLastDir = 0
        cursorHoldCount = 0
        if (mouseMode) showCursor(center = true) else hideCursor()
    }

    private fun cursorStep(dirCode: Int, repeatCount: Int): Float {
        if (repeatCount == 0 || dirCode != cursorLastDir) {
            cursorLastDir = dirCode
            cursorHoldCount = 0
            return dp(12).toFloat()
        }
        cursorHoldCount = (cursorHoldCount + 1).coerceAtMost(14)
        return (dp(12) + dp(32) * (cursorHoldCount / 14f))
    }

    private fun showCursor(center: Boolean) {
        hideCursor()
        val size = dp(28)
        val v = object : View(this) {
            private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                style = Paint.Style.FILL
            }
            private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xEE07090D.toInt()
                style = Paint.Style.STROKE
                strokeWidth = dp(2).toFloat()
                strokeJoin = Paint.Join.ROUND
                strokeCap = Paint.Cap.ROUND
            }
            private val arrowPath = Path()
            override fun onDraw(canvas: Canvas) {
                super.onDraw(canvas)
                val sx = width / 24f
                val sy = height / 24f
                arrowPath.reset()
                arrowPath.moveTo(1.5f * sx, 1.5f * sy)
                arrowPath.lineTo(1.5f * sx, 20.5f * sy)
                arrowPath.lineTo(6.8f * sx, 15.6f * sy)
                arrowPath.lineTo(10.6f * sx, 22.4f * sy)
                arrowPath.lineTo(13.6f * sx, 20.8f * sy)
                arrowPath.lineTo(9.9f * sx, 14.0f * sy)
                arrowPath.lineTo(16.8f * sx, 14.0f * sy)
                arrowPath.close()
                canvas.drawPath(arrowPath, strokePaint)
                canvas.drawPath(arrowPath, fillPaint)
            }
        }
        v.isClickable = false
        v.isFocusable = false
        if (center) {
            cursorX = (contentFrame.width / 2f).takeIf { it > 0 } ?: dp(400).toFloat()
            cursorY = (contentFrame.height / 3f).takeIf { it > 0 } ?: dp(300).toFloat()
        }
        cursorX = cursorX.coerceIn(0f, (contentFrame.width - dp(6)).coerceAtLeast(0).toFloat())
        cursorY = cursorY.coerceIn(0f, (contentFrame.height - dp(6)).coerceAtLeast(0).toFloat())
        contentFrame.addView(v, FrameLayout.LayoutParams(size, size).apply {
            leftMargin = cursorX.toInt()
            topMargin = cursorY.toInt()
        })
        cursorView = v
    }

    private fun hideCursor() {
        cursorView?.let { runCatching { contentFrame.removeView(it) } }
        cursorView = null
    }

    private fun moveCursor(dx: Float, dy: Float): Boolean {
        cursorView ?: return false
        val lp = cursorView?.layoutParams as? FrameLayout.LayoutParams ?: return false
        cursorX = (cursorX + dx).coerceIn(0f, (contentFrame.width - dp(6)).coerceAtLeast(0).toFloat())
        cursorY = (cursorY + dy).coerceIn(0f, (contentFrame.height - dp(6)).coerceAtLeast(0).toFloat())
        lp.leftMargin = cursorX.toInt()
        lp.topMargin = cursorY.toInt()
        cursorView?.layoutParams = lp
        val edge = dp(90)
        val wv = currentTab?.webView ?: return true
        if (cursorY < edge && dy < 0) wv.scrollBy(0, -dp(72))
        if (cursorY > contentFrame.height - edge && dy > 0) wv.scrollBy(0, dp(72))
        return true
    }

    private fun clickAtCursor(): Boolean {
        cursorView ?: return false
        val wv = currentTab?.webView ?: return false
        val frameLoc = IntArray(2)
        val wvLoc = IntArray(2)
        contentFrame.getLocationOnScreen(frameLoc)
        wv.getLocationOnScreen(wvLoc)
        // Exact arrow tip hotspot translated into WebView coordinates, using uptimeMillis!
        val cx = cursorX + (frameLoc[0] - wvLoc[0])
        val cy = cursorY + (frameLoc[1] - wvLoc[1])
        val downTime = SystemClock.uptimeMillis()
        val down = MotionEvent.obtain(downTime, downTime, MotionEvent.ACTION_DOWN, cx, cy, 0).apply {
            source = InputDevice.SOURCE_TOUCHSCREEN
        }
        wv.dispatchTouchEvent(down)
        down.recycle()
        cursorHandler.postDelayed({
            val upTime = SystemClock.uptimeMillis()
            val up = MotionEvent.obtain(downTime, upTime, MotionEvent.ACTION_UP, cx, cy, 0).apply {
                source = InputDevice.SOURCE_TOUCHSCREEN
            }
            runCatching { wv.dispatchTouchEvent(up) }
            up.recycle()
        }, 45L)
        return true
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (mouseMode && currentTab != null) {
            if (event.action == KeyEvent.ACTION_UP) {
                when (event.keyCode) {
                    KeyEvent.KEYCODE_DPAD_UP,
                    KeyEvent.KEYCODE_DPAD_DOWN,
                    KeyEvent.KEYCODE_DPAD_LEFT,
                    KeyEvent.KEYCODE_DPAD_RIGHT -> {
                        cursorLastDir = 0
                        cursorHoldCount = 0
                        return true
                    }
                }
            }
            if (event.action == KeyEvent.ACTION_DOWN) {
                val rep = event.repeatCount
                when (event.keyCode) {
                    KeyEvent.KEYCODE_DPAD_UP -> if (moveCursor(0f, -cursorStep(1, rep))) return true
                    KeyEvent.KEYCODE_DPAD_DOWN -> if (moveCursor(0f, cursorStep(2, rep))) return true
                    KeyEvent.KEYCODE_DPAD_LEFT -> if (moveCursor(-cursorStep(3, rep), 0f)) return true
                    KeyEvent.KEYCODE_DPAD_RIGHT -> if (moveCursor(cursorStep(4, rep), 0f)) return true
                    KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> {
                        if (rep == 0 && clickAtCursor()) return true
                        return true
                    }
                    KeyEvent.KEYCODE_BACK, KeyEvent.KEYCODE_ESCAPE -> {
                        toggleMouse()
                        return true
                    }
                }
            }
        }
        return super.dispatchKeyEvent(event)
    }

    // ---- On-Demand Element Picker (runs ONLY when user picks!) ----

    private fun toggleBlockMode() {
        val wv = currentTab?.webView ?: return
        wv.evaluateJavascript(ELEMENT_BLOCK_JS, null)
        wv.evaluateJavascript(
            "window.__hikariBlockerToggle ? window.__hikariBlockerToggle() : false",
        ) { res ->
            val active = res?.trim()?.trim('"') == "true"
            Toast.makeText(
                this,
                if (active) I18n.t("Tap an element to preview, tap again to hide")
                else I18n.t("Element picker off"),
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

    private fun injectElementBlocker(view: WebView?) {
        if (view == null || autoCloseWhenCloudflarePassed || blockedSelectors.isEmpty()) return
        val selsJson = JSONArray(blockedSelectors.toList()).toString()
        val css = blockedSelectors.joinToString(",") + "{display:none!important;pointer-events:none!important;}"
        val js = "(function(){try{" +
            "var st=document.getElementById('hikari-user-blocks');" +
            "if(!st){st=document.createElement('style');st.id='hikari-user-blocks';(document.head||document.documentElement).appendChild(st);}" +
            "st.textContent=${jsString(css)};window.__hikariBlocks=$selsJson;" +
            "}catch(e){}})();"
        view.evaluateJavascript(js, null)
    }

    // ---- Cloudflare Verify & Stremio Addon Config Helpers ----

    private fun isVerifyAllowed(url: String?): Boolean {
        val target = url?.let { runCatching { URI(it).host }.getOrNull() }?.lowercase(Locale.ROOT) ?: return false
        val expected = verifyHost?.lowercase(Locale.ROOT) ?: return true
        if (target == expected || target.endsWith(".$expected") || expected.endsWith(".$target")) return true
        if (isCloudflareInfra(url)) return true
        if (RedirectAllow.allowsIn(url, allowedRedirectHosts + RedirectAllow.now())) return true
        // Sites move between TLDs all the time (comix.to -> comix.li,
        // kagane.moe -> kagane.to, prmovies.farm -> another farm). Blocking that
        // hop was why the verify window stayed a white page forever.
        if (sameSiteName(expected, target)) return true
        // A browser check can bounce through a CDN or consent host before it
        // lands back on the site. Allow a bounded number of those hops.
        if (verifyRedirects < VERIFY_MAX_REDIRECTS) {
            verifyRedirects++
            return true
        }
        return false
    }

    private fun sameSiteName(a: String?, b: String?): Boolean {
        if (a.isNullOrBlank() || b.isNullOrBlank()) return false
        val x = siteLabel(a)
        val y = siteLabel(b)
        return x.length >= 3 && x == y
    }

    /** The name part of a host, ignoring `www`/`m` and the TLD. */
    private fun siteLabel(host: String): String {
        val clean = host.trim().trimEnd('.').lowercase(Locale.ROOT)
        val parts = clean.split('.').filter { it.isNotEmpty() }
        if (parts.size < 2) return clean
        val start = if (parts[0] == "www" || parts[0] == "m") 1 else 0
        return parts.getOrElse(start) { parts[0] }
    }

    /** True when [url]/[title] is Cloudflare's own interstitial (its path
     *  lives on the site's host, so host-based infra checks miss it). */
    private fun isChallengePage(url: String?, title: String?): Boolean {
        val u = url.orEmpty().lowercase(Locale.ROOT)
        if (u.contains("cdn-cgi/challenge") || u.contains("challenge-platform") || u.contains("/@waf/")) return true
        val t = title.orEmpty().lowercase(Locale.ROOT)
        return t.contains("just a moment") || t.contains("attention required") ||
            t.contains("security check")
    }

    private fun isCloudflareInfra(url: String): Boolean {
        val host = runCatching { URI(url).host }.getOrNull()?.lowercase(Locale.ROOT) ?: return false
        return host == "challenges.cloudflare.com" || host == "cloudflare.com" ||
            host.endsWith(".cloudflare.com") || host == "cloudflareinsights.com" ||
            host.endsWith(".cloudflareinsights.com")
    }

    private fun addonInstallUrl(raw: String): String? {
        val url = raw.trim()
        if (url.isEmpty()) return null
        val lower = url.lowercase(Locale.ROOT)
        if (lower.startsWith("stremio://")) {
            val rest = url.substring("stremio://".length)
            val decoded = runCatching { java.net.URLDecoder.decode(rest, "UTF-8") }.getOrDefault(rest)
            val abs = if (decoded.startsWith("http://") || decoded.startsWith("https://")) decoded else "https://$decoded"
            return if (abs.substringBefore('?').endsWith("/manifest.json")) abs
            else abs.substringBefore('?').trimEnd('/') + "/manifest.json"
        }
        if ((lower.startsWith("http://") || lower.startsWith("https://")) &&
            lower.substringBefore('?').endsWith("/manifest.json")
        ) return url
        return null
    }

    private fun finishWithManifest(url: String) {
        Logs.log("WebView", "addon config page returned $url")
        setResult(RESULT_OK, Intent().putExtra("manifestUrl", url))
        finish()
    }

    /** Browser-mode twin of [pollCloudflarePass]: tracks whether a check is
     *  on screen (so chain-walk/blank-reload freeze) and wakes the app the
     *  moment it passes — without closing the window the user is browsing in. */
    private fun pollBrowserChallenge() {
        if (autoCloseWhenCloudflarePassed || verifyHost == null) return
        val r = object : Runnable {
            override fun run() {
                if (isFinishing || isDestroyed || autoCloseWhenCloudflarePassed) return
                val v = webView ?: return
                v.evaluateJavascript(
                    "(function(){" +
                        "var t=(document.title||'').toLowerCase();" +
                        "var h=location.href.toLowerCase();" +
                        "var b=document.body?document.body.innerText.slice(0,3000).toLowerCase():'';" +
                        "var waf=!!document.querySelector('iframe[src*=\"@waf\"],iframe[src*=\"/@waf/\"],iframe[src*=\"turnstile\"],iframe[src*=\"challenges.cloudflare.com\"]');" +
                        "var chal=(waf||t.indexOf('just a moment')>=0||t.indexOf('attention required')>=0||t.indexOf('security check')>=0||" +
                        "h.indexOf('cdn-cgi/challenge')>=0||h.indexOf('challenge-platform')>=0||h.indexOf('/@waf/')>=0||" +
                        "b.indexOf('verify you are human')>=0||b.indexOf('performing security verification')>=0||" +
                        "b.indexOf('checking your browser')>=0||b.indexOf('security check')>=0||b.indexOf('captcha_required')>=0||b.indexOf('cf-chl')>=0||b.indexOf('turnstile')>=0);" +
                        "var block=(t.indexOf('you have been blocked')>=0||t.indexOf('access denied')>=0||" +
                        "h.indexOf('cf-error')>=0||b.indexOf('cf-error-details')>=0);" +
                        "var ready=(document.readyState==='complete');" +
                        "return chal?1:(block?2:(ready?0:3));})();",
                ) { res ->
                    challengePollSeen = true
                    when (res?.trim()?.trim('"')) {
                        "1" -> {
                            if (!challengePresent) {
                                challengePresent = true
                                Logs.log("WebView", "challenge poll: check on screen host=$verifyHost")
                                cancelChainWalk()
                            }
                            challengeSeen = true
                        }
                        "2" -> {
                            if (!challengePresent) {
                                challengePresent = true
                                Logs.log("WebView", "challenge poll: blocked page host=$verifyHost")
                                cancelChainWalk()
                            }
                        }
                        "3" -> { /* still painting */ }
                        else -> {
                            if (challengePresent || challengeSeen) {
                                challengePresent = false
                                Logs.log("WebView", "challenge poll: check passed host=$verifyHost")
                                if (!browserChallengePassed) {
                                    browserChallengePassed = true
                                    CloudflareVerifier.onVerifyViewClosed(verifyHost)
                                }
                            }
                        }
                    }
                    if (!isFinishing && !isDestroyed && !autoCloseWhenCloudflarePassed && verifyHost != null) {
                        uiHandler.postDelayed(this, 1500)
                    }
                }
            }
        }
        uiHandler.postDelayed(r, 700)
    }

    private fun pollCloudflarePass() {
        // Only this poll may be replaced: removeCallbacksAndMessages(null) also
        // killed the load watchdog and the hide-progress task, which is how a
        // verify window could end up as a frozen white page.
        verifyPollTask?.let { uiHandler.removeCallbacks(it) }
        val r = object : Runnable {
            override fun run() {
                if (!autoCloseWhenCloudflarePassed || verifyDone) return
                val v = webView ?: return
                v.evaluateJavascript(
                    "(function(){" +
                        "var t=(document.title||'').toLowerCase();" +
                        "var h=location.href.toLowerCase();" +
                        "var b=document.body?document.body.innerText.slice(0,3000).toLowerCase():'';" +
                        "var waf=!!document.querySelector('iframe[src*=\"@waf\"],iframe[src*=\"/@waf/\"],iframe[src*=\"turnstile\"],iframe[src*=\"challenges.cloudflare.com\"]');" +
                        "var chal=(waf||t.indexOf('just a moment')>=0||t.indexOf('attention required')>=0||t.indexOf('security check')>=0||" +
                        "h.indexOf('cdn-cgi/challenge')>=0||h.indexOf('challenge-platform')>=0||h.indexOf('/@waf/')>=0||" +
                        "b.indexOf('verify you are human')>=0||b.indexOf('performing security verification')>=0||" +
                        "b.indexOf('checking your browser')>=0||b.indexOf('security check')>=0||b.indexOf('captcha_required')>=0||b.indexOf('cf-chl')>=0||b.indexOf('turnstile')>=0);" +
                        "var block=(t.indexOf('you have been blocked')>=0||t.indexOf('access denied')>=0||" +
                        "h.indexOf('cf-error')>=0||b.indexOf('cf-error-details')>=0);" +
                        "var ready=(document.readyState==='complete');" +
                        "return chal?1:(block?2:(ready?0:3));})();",
                ) { res ->
                    when (res?.trim()?.trim('"')) {
                        "1" -> { challengeSeen = true; cfBlockedCount = 0; noChallengePolls = 0 }
                        "2" -> {
                            cfBlockedCount++
                            if (cfBlockedCount >= 3) { verifyDone = true; finish() }
                        }
                        "3" -> { /* still painting: never count this as "no challenge" */ }
                        else -> if (challengeSeen || ++noChallengePolls >= VERIFY_NO_CHALLENGE_POLLS) {
                            verifyDone = true
                            finish()
                        }
                    }
                    if (!verifyDone && autoCloseWhenCloudflarePassed) {
                        verifyPollTask = this
                        uiHandler.postDelayed(this, 1200)
                    }
                }
            }
        }
        verifyPollTask = r
        uiHandler.postDelayed(r, 1200)
    }

    private fun hideCustomView() {
        customView?.let { v -> rootView.removeView(v) }
        customView = null
        customViewCallback?.let { runCatching { it.onCustomViewHidden() } }
        customViewCallback = null
        if (isBrowserChromeEnabled()) {
            topBar?.visibility = if (toolbarCollapsed) View.GONE else View.VISIBLE
            bottomBar?.visibility = if (toolbarCollapsed) View.GONE else View.VISIBLE
            expandPill?.visibility = if (toolbarCollapsed) View.VISIBLE else View.GONE
        }
        updateVideoBadges()
    }

    private fun hideSystemBars() {
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }

    @Suppress("DEPRECATION")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != FILE_CHOOSER_REQUEST) return
        val cb = fileChooserCallback ?: return
        fileChooserCallback = null
        if (resultCode == RESULT_OK && data != null) {
            val results = if (data.clipData != null) {
                (0 until data.clipData!!.itemCount).mapNotNull { data.clipData!!.getItemAt(it).uri }
            } else {
                data.data?.let { listOf(it) }.orEmpty()
            }
            cb.onReceiveValue(results.toTypedArray())
        } else cb.onReceiveValue(null)
    }

    override fun onResume() {
        super.onResume()
        hideSystemBars()
        tabs.forEach { t -> runCatching { t.webView.onResume() } }
    }

    override fun onPause() {
        super.onPause()
        runCatching { CookieManager.getInstance().flush() }
        // Closing: do not run JS across every tab (each evaluateJavascript is
        // a synchronous IPC round trip to a renderer that is about to die —
        // that is the "back pressed, app froze" stall).
        if (isFinishing) return
        tabs.forEach { t ->
            runCatching { t.webView.onPause() }
            runCatching {
                t.webView.evaluateJavascript(
                    "(function(){try{document.querySelectorAll('video,audio').forEach(function(m){try{m.pause()}catch(e){}})}catch(e){}})()",
                    null,
                )
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }

    override fun finish() {
        if (autoCloseWhenCloudflarePassed) {
            runCatching { CookieManager.getInstance().flush() }
            runCatching { setResult(RESULT_OK) }
        }
        // Stop the renderer BEFORE the window goes away: a WebView still
        // loading while its host Activity finishes is a classic Chromium
        // black-screen/hang. stopLoading is cheap and non-blocking.
        runCatching {
            cancelChainWalk()
            tabs.forEach { t -> runCatching { t.webView.stopLoading() } }
        }
        super.finish()
    }

    override fun onTrimMemory(level: Int) { super.onTrimMemory(level); if (level >= android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL) { runCatching { tabs.filter { it !== currentTab }.forEach { cancelLoadWatchdog(it) } } } }

    override fun onDestroy() {
        uiHandler.removeCallbacksAndMessages(null)
        cancelChainWalk()
        cleanupPopupProbe()
        shieldBadgeTask = null
        if (WebViewFeature.isFeatureSupported(WebViewFeature.SERVICE_WORKER_BASIC_USAGE)) {
            runCatching { ServiceWorkerControllerCompat.getInstance().setServiceWorkerClient(NOOP_SW_CLIENT) }
        }
        runCatching { CookieManager.getInstance().flush() }
        // Detach every WebView here, but let Chromium tear them down AFTER
        // this activity has gone: destroying 6 WebViews synchronously on the
        // main thread is the multi-second freeze on close. The view tree is
        // already detached by then, so the posted destroy is safe.
        val dying = tabs.toList()
        tabs.clear()
        dying.forEach { t ->
            cancelLoadWatchdog(t)
            runCatching {
                t.webView.stopLoading()
                t.webView.webViewClient = WebViewClient()
                t.webView.webChromeClient = null
                (t.webView.parent as? ViewGroup)?.removeView(t.webView)
            }
        }
        Handler(Looper.getMainLooper()).post {
            dying.forEach { t -> runCatching { t.webView.destroy() } }
        }
        CloudflareVerifier.onVerifyViewClosed(verifyHost)
        super.onDestroy()
    }

    // ---- Shared Row & Formatting Helpers -------------------------------

    private fun shortHostLabel(url: String): String {
        val h = runCatching { URI(url).host?.removePrefix("www.") }.getOrNull()
        return h?.takeIf { it.isNotBlank() } ?: url.take(40)
    }

    private fun urlHost(u: String): String = runCatching { URI(u).host ?: u.take(48) }.getOrDefault(u.take(48))

    private fun jsString(s: String): String =
        "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n") + "\""

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun argbOf(c: androidx.compose.ui.graphics.Color): Int {
        val r = (c.red * 255f + 0.5f).toInt().coerceIn(0, 255)
        val g = (c.green * 255f + 0.5f).toInt().coerceIn(0, 255)
        val b = (c.blue * 255f + 0.5f).toInt().coerceIn(0, 255)
        val a = (c.alpha * 255f + 0.5f).toInt().coerceIn(0, 255)
        return (a shl 24) or (r shl 16) or (g shl 8) or b
    }

    private fun pillBg(fill: Int, stroke: Int = 0x33FFFFFF, radiusDp: Int = 12): GradientDrawable =
        GradientDrawable().apply {
            setColor(fill)
            cornerRadius = dp(radiusDp).toFloat()
            if (stroke != 0) setStroke(1, stroke)
        }

    private fun ripplePill(fill: Int, stroke: Int, radiusDp: Int): RippleDrawable {
        val bg = pillBg(fill, stroke, radiusDp)
        val mask = pillBg(Color.WHITE, 0, radiusDp)
        return RippleDrawable(ColorStateList.valueOf(0x33FFFFFF), bg, mask)
    }

    private fun sectionHeader(text: String): TextView = TextView(this).apply {
        this.text = text
        textSize = 12f
        typeface = Typeface.DEFAULT_BOLD
        setTextColor(accentStart)
        setPadding(0, dp(10), 0, dp(4))
    }

    private fun mutedHint(text: String): TextView = TextView(this).apply {
        this.text = text
        textSize = 12f
        setTextColor(0x88FFFFFF.toInt())
        setPadding(0, dp(4), 0, dp(8))
    }

    private fun domainActionRow(
        label: String,
        sub: String,
        actionLabel: String,
        actionColor: Int,
        actionTextColor: Int,
        onClick: () -> Unit,
    ): LinearLayout {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = pillBg(0xFF151C34.toInt(), 0x1FFFFFFF, 10)
            setPadding(dp(10), dp(8), dp(10), dp(8))
        }
        val info = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        info.addView(TextView(this).apply {
            text = label
            textSize = 13f
            setTextColor(Color.WHITE)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        })
        if (sub.isNotBlank()) {
            info.addView(TextView(this).apply {
                text = sub
                textSize = 11f
                setTextColor(0x88FFFFFF.toInt())
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
            })
        }
        val btn = TextView(this).apply {
            text = actionLabel
            textSize = 11.5f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(actionTextColor)
            background = pillBg(actionColor, 0, 8)
            setPadding(dp(10), dp(6), dp(10), dp(6))
            isClickable = true
            setOnClickListener { onClick() }
        }
        row.addView(info, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        row.addView(btn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            leftMargin = dp(8)
        })
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 0, 0, dp(6))
            addView(row)
        }
    }

    private fun domainTwoActionRow(
        label: String,
        btn1: Pair<String, Int>,
        onBtn1: () -> Unit,
        btn2: Pair<String, Int>,
        onBtn2: () -> Unit,
    ): LinearLayout {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = pillBg(0xFF151C34.toInt(), 0x1FFFFFFF, 10)
            setPadding(dp(10), dp(8), dp(10), dp(8))
        }
        fun mkBtn(p: Pair<String, Int>, act: () -> Unit) = TextView(this).apply {
            text = p.first
            textSize = 11f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            background = pillBg(p.second, 0, 8)
            setPadding(dp(8), dp(5), dp(8), dp(5))
            isClickable = true
            setOnClickListener { act() }
        }
        row.addView(TextView(this).apply {
            text = label
            textSize = 13f
            setTextColor(Color.WHITE)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        row.addView(mkBtn(btn1, onBtn1), LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { leftMargin = dp(6) })
        row.addView(mkBtn(btn2, onBtn2), LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { leftMargin = dp(6) })
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 0, 0, dp(6))
            addView(row)
        }
    }

    private fun fetchTranslation(text: String): String {
        if (text.isBlank()) return text
        val url = "https://translate.googleapis.com/translate_a/single?client=gtx" +
            "&sl=auto&tl=en&dt=t&q=" + URLEncoder.encode(text, "UTF-8")
        return try {
            val body = Http.get(url).use { it.body?.string() } ?: return text
            JSONArray(body).optJSONArray(0)?.optJSONArray(0)?.optString(0) ?: text
        } catch (_: Exception) {
            text
        }
    }

    // ---- JS Bridge ------------------------------------------------------

    private inner class HikariJsBridge(private val tab: BrowserTab) {
        private inline fun <T> safe(tag: String, block: () -> T): T? =
            runCatching { block() }.onFailure { android.util.Log.w("HikariBridge", "$tag failed", it) }.getOrNull()

        /** Host-specific cosmetic rules for this page, as a ready CSS sheet.
         *  Called from the document-start shield in EVERY frame, so the ad
         *  cells are hidden before first paint (see WebPageShield). */
        @android.webkit.JavascriptInterface
        fun cosmeticCss(): String = runCatching {
            val host = currentPageHost(tab) ?: return@runCatching ""
            val engine = adEngine ?: return@runCatching ""
            // "-" means "shield off for this page": the document-start script
            // removes its sheet instead of falling back to the generic one.
            if (!engine.enabled || isSiteWhitelistedNow(host)) return@runCatching "-"
            val sels = engine.cosmeticSelectorsFor(host)
            if (sels.isEmpty()) "" else
                sels.joinToString(",") + "{display:none!important;}"
        }.getOrDefault("")

        @android.webkit.JavascriptInterface
        fun onPrismMedia(json: String) {
            safe("onPrismMedia") {
                if (autoCloseWhenCloudflarePassed || addonConfig) return@safe
                val obj = JSONObject(json)
                val u = obj.optString("url")
                if (PrismMediaExtractor.isIgnoredMediaUrl(u)) return@safe
                if (PrismMediaExtractor.looksLikeAdMedia(u, currentPageHost(tab))) return@safe
                val mime = obj.optString("mime").ifBlank { null }
                val size = obj.optLong("size", 0L).takeIf { it > 0L }
                val frameUrl = obj.optString("frameUrl").ifBlank { tab.url }
                val hdrObj = obj.optJSONObject("headers")
                val extraHdrs = HashMap<String, String>()
                if (hdrObj != null) {
                    val keys = hdrObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        val v = hdrObj.optString(k)
                        if (k.isNotBlank() && v.isNotBlank()) extraHdrs[k] = v
                    }
                }
                val kind = PrismMediaExtractor.classifyMedia(u, mime, "media") ?: PrismMediaExtractor.MediaKind.VIDEO
                if (kind == PrismMediaExtractor.MediaKind.SEGMENT) return@safe
                val headers = buildHeadersFromRequest(u, frameUrl, extraHdrs, effectiveUaForTab(tab))
                if (kind == PrismMediaExtractor.MediaKind.SUBTITLE) {
                    addSubtitleToTab(tab, u, "Sub", headers)
                    return@safe
                }
                // Probe-before-offer for DOM/element guesses: a progressive
                // VIDEO candidate with unknown size is only a guess (element
                // src, data-src, player config). Prove it with a bounded
                // Range probe (magic bytes + Content-Range total) before it
                // reaches the picker — ad creatives and poster files die
                // here. Network-intercept captures (registerDetectedMedia)
                // skip this: the WebView already proved them by fetching.
                // Manifests (HLS/DASH/SMOOTH) and known-size files are
                // offered immediately, already gated by size in addMedia.
                if (kind == PrismMediaExtractor.MediaKind.VIDEO && size == null) {
                    val probeKey = PrismMediaExtractor.mediaKey(u)
                    if (!tab.probedKeys.add(probeKey)) return@safe
                    if (tab.activeProbes.get() >= 3) return@safe
                    tab.activeProbes.incrementAndGet()
                    lifecycleScope.launch(Dispatchers.IO) {
                        try {
                            val probed = PrismMediaExtractor.probeStreamSafe(u, headers)
                            if (probed != null &&
                                (probed.kind == PrismMediaExtractor.MediaKind.VIDEO ||
                                    probed.kind == PrismMediaExtractor.MediaKind.HLS ||
                                    probed.kind == PrismMediaExtractor.MediaKind.DASH ||
                                    probed.kind == PrismMediaExtractor.MediaKind.SMOOTH) &&
                                !PrismMediaExtractor.looksLikeAdMedia(probed.url, currentPageHost(tab))
                            ) {
                                tab.liveKeys.add(probeKey)
                                tab.liveKeys.add(probed.key)
                                addMediaToTab(tab, probed.copy(live = true, frameUrl = frameUrl))
                            }
                            // null verdict = not a whole media file: drop the guess.
                        } finally {
                            tab.activeProbes.decrementAndGet()
                        }
                    }
                    return@safe
                }
                tab.liveKeys.add(PrismMediaExtractor.mediaKey(u))
                addMediaToTab(
                    tab,
                    PrismMediaExtractor.MediaItem(
                        key = PrismMediaExtractor.mediaKey(u),
                        url = u,
                        kind = kind,
                        mime = mime,
                        size = size,
                        quality = PrismMediaExtractor.qualityFromUrl(u),
                        headers = headers,
                        name = PrismMediaExtractor.mediaName(u, kind),
                        frameUrl = frameUrl,
                        live = true,
                    ),
                )
            }
        }

        @android.webkit.JavascriptInterface
        fun onPrismSubtitle(url: String, lang: String) {
            safe("onPrismSubtitle") {
                if (autoCloseWhenCloudflarePassed || addonConfig || !url.startsWith("http", true)) return@safe
                addSubtitleToTab(tab, url, lang, buildHeadersFromRequest(url, tab.url, null, effectiveUaForTab(tab)))
            }
        }

        @android.webkit.JavascriptInterface
        fun onPrismIframe(iframeUrl: String) {
            safe("onPrismIframe") {
                if (autoCloseWhenCloudflarePassed || addonConfig || !iframeUrl.startsWith("http", true)) return@safe
                val pageHost = currentPageHost(tab)
                if (PrismMediaExtractor.looksLikeAdMedia(iframeUrl, pageHost)) return@safe
                val fHost = runCatching { URI(iframeUrl).host.orEmpty() }.getOrDefault("")
                if (!isSiteWhitelistedNow(pageHost) && fHost.isNotEmpty() &&
                    (isManuallyBlacklisted(fHost) || adEngine?.evaluate(iframeUrl, fHost, pageHost, "subdocument", false, false, false)?.action == AdBlocker.Action.BLOCK)
                ) return@safe
                if (!tab.probedIframes.add(iframeUrl)) return@safe
                // Live-session sniff first: real player JS + cookies produce
                // the true tokenized file URL (the HTTP scrape below cannot,
                // which is the MixDrop-class 404). Both dedupe by media key.
                // (JS-bridge callbacks run off the main thread; creating a
                // WebView must hop to it.)
                uiHandler.post { probeIframeLive(tab, iframeUrl) }
                lifecycleScope.launch(Dispatchers.IO) {
                    // Grace period: let the live-session probe win the race.
                    // Its captured URL + headers are the ones the CDN will
                    // accept; a same-key static scrape landing first used
                    // to poison the entry (wrong Referer -> HTTP 403).
                    delay(2_500L)
                    val hdrs = buildHeadersFromRequest(iframeUrl, tab.url, null, effectiveUaForTab(tab))
                    val html = runCatching { Http.getStringQuiet(iframeUrl, hdrs) }.getOrNull() ?: return@launch
                    val bundle = PrismMediaExtractor.extractFromHtml(html, iframeUrl, tab.url)
                    bundle.subtitles.forEach { addSubtitleToTab(tab, it.url, it.lang, it.headers) }
                    for (m in bundle.items) {
                        if (m.key in tab.liveKeys) continue
                        addMediaToTab(tab, m)
                    }
                }
            }
        }

        @android.webkit.JavascriptInterface
        fun onPopupBlocked(url: String) {
            safe("onPopupBlocked") {
                val host = runCatching { URI(url).host?.lowercase(Locale.ROOT) }.getOrNull().orEmpty()
                recordBlockedEvent(tab, url, host, "popup")
            }
        }

        @android.webkit.JavascriptInterface
        fun blockElement(selector: String) {
            safe("blockElement") {
                if (selector.isBlank()) return@safe
                uiHandler.post {
                    blockedSelectors.add(selector)
                    (applicationContext as HikariApp).elementBlocks = blockedSelectors.toList()
                    // Hide it on the live page NOW (no reload, no wait) and
                    // leave picker mode in the same frame, so the "Block"
                    // affordance never lingers after the tap.
                    runCatching { injectElementBlocker(tab.webView) }
                    runCatching {
                        tab.webView.evaluateJavascript(
                            "(function(){try{window.__hikariBlockerActive=false;window.__hikariPendingEl=null;}catch(e){}})()",
                            null,
                        )
                    }
                    Toast.makeText(this@WebViewActivity, I18n.t("Element hidden"), Toast.LENGTH_SHORT).show()
                    lifecycleScope.launch(Dispatchers.IO) {
                        runCatching { (applicationContext as HikariApp).store.addElementBlock(selector) }.onFailure { android.util.Log.w("HikariWeb", "element-block store failed", it) }
                    }
                }
            }
        }

        @android.webkit.JavascriptInterface
        fun userscriptGet(scriptId: String, key: String): String? =
            safe("userscriptGet") { UserscriptManager.getValue(applicationContext, scriptId, key) }

        @android.webkit.JavascriptInterface
        fun userscriptSet(scriptId: String, key: String, valueJson: String) {
            safe("userscriptSet") { UserscriptManager.setValue(applicationContext, scriptId, key, valueJson) }
        }

        @android.webkit.JavascriptInterface
        fun userscriptDelete(scriptId: String, key: String) {
            safe("userscriptDelete") { UserscriptManager.deleteValue(applicationContext, scriptId, key) }
        }

        @android.webkit.JavascriptInterface
        fun userscriptList(scriptId: String): String =
            safe("userscriptList") { UserscriptManager.listValues(applicationContext, scriptId) } ?: "{}"

        @android.webkit.JavascriptInterface
        fun translate(id: String, textsJson: String) {
            safe("translate") {
                val arr = runCatching { JSONArray(textsJson) }.getOrNull() ?: return@safe
                val texts = (0 until arr.length()).map { arr.optString(it) }
                if (texts.isEmpty()) return@safe
                lifecycleScope.launch {
                    val sem = Semaphore(6)
                    val results = arrayOfNulls<String>(texts.size)
                    coroutineScope {
                        for (i in texts.indices) {
                            launch(Dispatchers.IO) {
                                sem.acquire()
                                try {
                                    results[i] = fetchTranslation(texts[i])
                                } catch (_: Exception) {
                                    results[i] = ""
                                } finally {
                                    sem.release()
                                }
                            }
                        }
                    }
                    val out = JSONArray()
                    results.forEach { out.put(it ?: "") }
                    val js = "window.__hikariTransResult?window.__hikariTransResult(${jsString(id)},$out):null"
                    uiHandler.post { runCatching { tab.webView.evaluateJavascript(js, null) } }
                }
            }
        }
    }

    companion object {
        private val NOOP_SW_CLIENT = object : ServiceWorkerClientCompat() {
            override fun shouldInterceptRequest(request: WebResourceRequest): WebResourceResponse? = null
        }
        private const val FILE_CHOOSER_REQUEST = 4001
        private const val VERIFY_NO_CHALLENGE_POLLS = 12
        private const val VERIFY_MAX_REDIRECTS = 3
        private const val VERIFY_WATCHDOG_MS = 9_000L
        private const val VERIFY_HARD_TIMEOUT_MS = 40_000L
        private const val MAX_RENDER_RESTARTS = 4
        private const val MAX_TABS = 6
        private const val MAX_SAVED_TABS = 6
        private const val STATE_TAB_COUNT = "hikari_tab_count"
        private const val STATE_ACTIVE_TAB = "hikari_tab_active"
        private const val LOAD_STALL_MS = 18_000L
        private const val POPUP_PROBE_TIMEOUT_MS = 1_800L
        private const val CHAIN_POLL_MS = 2_500L
        private const val CHAIN_WALK_TIMEOUT_MS = 120_000L
        private const val MAX_CHAIN_TAPS = 6

        /** File-host embeds that gate their player on a desktop UA and a
         *  parent-page Referer (mobile UA gets an app-wall instead). */
        private val FILE_HOST_HINTS = listOf(
            "mxcontent", "mixdrop", "mxdrop", "filemoon", "streamwish",
            "vidhide", "dood", "streamtape", "filelions", "mp4upload",
            "supervideo", "upstream", "fzmovies", "hubcloud",
        )

        /** Forces embed players to start loading their stream inside the
         *  live probe: clicks the usual big-play affordances and calls
         *  play() (muted) on media elements, so tokenized manifest/file
         *  requests fire where the sniffer can see them. */
        private const val PRISM_PLAY_NUDGE_JS = """
            (function(){try{
            var sels='.jwplayer .jw-display-icon-container,.vjs-big-play-button,.plyr__control--overlaid,.play-button,#playbtn,.player-btn';
            document.querySelectorAll(sels).forEach(function(b){try{b.click()}catch(e){}});
            document.querySelectorAll('button[aria-label]').forEach(function(b){try{var a=(b.getAttribute('aria-label')||'').toLowerCase();if(a.indexOf('play')>=0)b.click();}catch(e){}});
            document.querySelectorAll('video,audio').forEach(function(m){try{m.muted=true;var p=m.play();if(p&&p.catch)p.catch(function(){});}catch(e){}});
            }catch(e){}})();
        """

        /** Detects WAF / anti-bot / Turnstile surfaces before any JS hook is
         *  installed. Returns "1" when the page must be left hands-off. */
        private const val PROTECTED_PAGE_PROBE_JS = """
            (function(){try{
              var t=(document.title||'').toLowerCase();
              var h=location.href.toLowerCase();
              var b=(document.body?document.body.innerText:'').slice(0,4000).toLowerCase();
              var frame=!!document.querySelector('iframe[src*="@waf"],iframe[src*="/@waf/"],iframe[src*="turnstile"],iframe[src*="challenges.cloudflare.com"],iframe[src*="captcha"]');
              var waf=frame||t.indexOf('just a moment')>=0||t.indexOf('attention required')>=0||t.indexOf('security check')>=0||
                h.indexOf('/@waf/')>=0||h.indexOf('challenge-platform')>=0||h.indexOf('cdn-cgi/challenge')>=0||
                b.indexOf('verify you are human')>=0||b.indexOf('security check')>=0||b.indexOf('captcha_required')>=0||
                b.indexOf('checking your browser')>=0||b.indexOf('performing security verification')>=0||
                b.indexOf('turnstile')>=0;
              return waf?'1':'0';
            }catch(e){return '0';}})()
        """

        /**
         * Placeholder kept for the injection call sites: intentionally does
         * NOT intercept clicks, anchors or window.open (see body). Cosmetic
         * CSS is injected separately by injectUBlockShield.
         */
        private val UBLOCK_SHIELD_JS = """
            (function(){
              // No click / window.open / anchor interception any more: the old
              // substring-regex shield ate genuine user taps (abc/page links,
              // /popular paths, www<->bare and sibling-subdomain opens).
              // All blocking decisions happen in the native engine
              // (shouldInterceptRequest / shouldOverrideUrlLoading /
              // onCreateWindow), which knows the user whitelist, list rules
              // and whether a request is a main-frame navigation.
              if(window.__hikariShieldInit)return;
              window.__hikariShieldInit=true;
            })();
        """.trimIndent()

        private val VIDEO_POLYFILL_JS = """
            (function(){
              if(window.__hikariVp)return;
              window.__hikariVp=true;
              var v=document.querySelectorAll('video');
              for(var i=0;i<v.length;i++){
                try{if(!v[i].hasAttribute('playsinline'))v[i].setAttribute('playsinline','');}catch(e){}
              }
            })();
        """.trimIndent()

        private val ELEMENT_BLOCK_JS = """
            (function(){
              if(window.__hikariBlockerInit)return;
              window.__hikariBlockerInit=true;
              window.__hikariBlockerActive=false;
              window.__hikariPendingEl=null;
              function clearPending(){
                if(window.__hikariPendingEl){
                  try{window.__hikariPendingEl.style.removeProperty('outline');}catch(e){}
                  window.__hikariPendingEl=null;
                }
              }
              window.__hikariBlockerToggle=function(){
                window.__hikariBlockerActive=!window.__hikariBlockerActive;
                if(!window.__hikariBlockerActive)clearPending();
                return window.__hikariBlockerActive;
              };
              function esc(s){return String(s).replace(/[^a-zA-Z0-9_-]/g,function(c){return '\\'+c;});}
              function buildSelector(el){
                if(!el||el===document.documentElement||el===document.body)return '';
                if(el.id)return '#'+esc(el.id);
                var parts=[],cur=el;
                while(cur&&cur!==document.documentElement&&parts.length<3){
                  var tag=(cur.tagName||'').toLowerCase();
                  if(!tag)break;
                  var seg=tag;
                  var cls=[].slice.call(cur.classList).filter(function(c){return c&&c.length>1;});
                  if(cls.length)seg+='.'+cls.slice(0,2).map(esc).join('.');
                  parts.unshift(seg);
                  cur=cur.parentElement;
                }
                return parts.join(' > ');
              }
              document.addEventListener('click',function(e){
                if(!window.__hikariBlockerActive)return;
                e.stopImmediatePropagation();e.preventDefault();
                var el=e.target&&e.target.nodeType===3?e.target.parentElement:e.target;
                clearPending();
                var sel=buildSelector(el);
                window.__hikariBlockerActive=false;
                if(sel){
                  try{el.style.setProperty('display','none','important');}catch(err){}
                  try{HikariBridge.blockElement(sel);}catch(err){}
                }
              },true);
            })();
        """.trimIndent()

        private val TRANSLATE_JS = """
            (function(){
              if(window.__hikariTranslateInit)return;
              window.__hikariTranslateInit=true;
              var cache={},done={},texts={},pending={},inFlight=false,reqCounter=0,walker=null,applied=new WeakSet();
              function worth(text){
                var t=(text||'').trim();
                if(t.length<2||cache[t]||done[t])return false;
                if(!/[A-Za-z\u00C0-\u024F\u0370-\u03FF\u0400-\u04FF\u3040-\u30FF\u3400-\u9FFF\uAC00-\uD7AF]/.test(t))return false;
                return true;
              }
              function shouldSkip(n){
                var p=n.parentElement;if(!p)return true;
                var tag=p.tagName;
                if(tag==='SCRIPT'||tag==='STYLE'||tag==='NOSCRIPT'||tag==='TEXTAREA'||tag==='INPUT'||tag==='CODE'||tag==='PRE')return true;
                return applied.has(n);
              }
              function flush(){
                if(inFlight)return;
                var keys=Object.keys(texts);if(!keys.length)return;
                var batch=[],nodes=[];
                for(var i=0;i<keys.length&&batch.length<40;i++){
                  var k=keys[i],list=texts[k]||[];
                  delete texts[k];
                  if(list.length){batch.push(k);nodes.push(list);}
                }
                if(!batch.length)return;
                var id='t'+(reqCounter++);
                pending[id]={keys:batch,nodes:nodes};
                inFlight=true;
                try{window.HikariBridge.translate(id,JSON.stringify(batch));}
                catch(e){inFlight=false;delete pending[id];}
              }
              window.__hikariTransResult=function(id,results){
                var p=pending[id];delete pending[id];
                if(!p){inFlight=false;return;}
                for(var i=0;i<p.keys.length;i++){
                  var orig=p.keys[i],tr=(results&&results[i])||'';
                  if(!tr||!tr.trim()||tr===orig){done[orig]=true;continue;}
                  cache[orig]=tr;
                  (p.nodes[i]||[]).forEach(function(n){if(n&&n.parentNode&&n.nodeValue===orig){n.nodeValue=tr;applied.add(n);}});
                }
                inFlight=false;
                setTimeout(scan,80);
              };
              function scan(){
                try{
                  if(!document.body){setTimeout(scan,400);return;}
                  if(!walker)walker=document.createTreeWalker(document.body,NodeFilter.SHOW_TEXT,null);
                  var n,count=0;
                  while((n=walker.nextNode())){
                    var v=n.nodeValue;
                    if(!v||!v.trim()||shouldSkip(n))continue;
                    if(cache[v]){n.nodeValue=cache[v];applied.add(n);continue;}
                    if(worth(v))(texts[v]=texts[v]||[]).push(n);
                    if(++count>=1200)break;
                  }
                  if(!n)walker=null;
                  flush();
                }catch(e){walker=null;}
              }
              setTimeout(scan,250);
            })();
        """.trimIndent()
    }
}
