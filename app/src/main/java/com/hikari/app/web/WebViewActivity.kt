package com.hikari.app.web

import android.annotation.SuppressLint
import android.app.AlertDialog
import android.app.DownloadManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.os.Message
import android.text.Editable
import android.text.TextUtils
import android.text.TextWatcher
import android.view.Gravity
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
import android.webkit.URLUtil
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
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
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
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
import com.hikari.app.ui.UiScale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Semaphore
import java.util.concurrent.atomic.AtomicInteger

class WebViewActivity : ComponentActivity() {

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(UiScale.wrap(newBase))
    }

    private data class BlockedEvent(
        val url: String,
        val host: String,
        val kind: String, // "ad", "popup", "redirect"
        val ts: Long = System.currentTimeMillis(),
    )

    private inner class BrowserTab(
        val id: Int,
        val webView: WebView,
    ) {
        var url: String = ""
        var title: String = ""
        var desktopMode: Boolean = false
        val blockedCount = AtomicInteger(0)
        var videoPlaying: Boolean = false
        var blockedToastShown: Boolean = false
        var autoLaunched: Boolean = false
        var popupChild: WebView? = null
        var lastBlockedRedirectUrl: String? = null
        var lastBlockedRedirectHost: String? = null
        var lastPopupUrl: String? = null
        var lastPopupHost: String? = null
        var mediaList: List<PrismMediaExtractor.MediaItem> = emptyList()
        val subtitles = LinkedHashMap<String, SubtitleSource>()
        val probedKeys = ConcurrentHashMap.newKeySet<String>()
        val probedIframes = ConcurrentHashMap.newKeySet<String>()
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

    private lateinit var rootView: LinearLayout
    private lateinit var webContainer: FrameLayout
    private lateinit var progressBar: ProgressBar
    private lateinit var videoChip: TextView
    private var contentFrame: FrameLayout? = null

    // Full browser chrome views (hidden in Cloudflare verify / addonConfig mode)
    private var topBar: LinearLayout? = null
    private var findBar: LinearLayout? = null
    private var findInput: EditText? = null
    private var findCountLabel: TextView? = null
    private var backBtn: TextView? = null
    private var fwdBtn: TextView? = null
    private var reloadBtn: TextView? = null
    private var lockIcon: TextView? = null
    private var urlBar: EditText? = null
    private var shieldBtn: TextView? = null
    private var tabsBtn: TextView? = null
    private var expandPill: LinearLayout? = null
    private var toolbarCollapsed = false
    private var isLoadingPage = false

    // TV mouse cursor mode
    private var mouseMode = false
    private var cursorView: View? = null
    private var cursorX = 0f
    private var cursorY = 0f

    private var startUrl: String = ""
    private var initialTitle: String = ""
    private var providerId: String? = null

    @Volatile
    private var translateEnabled = false

    // Cloudflare verify / addon config special modes
    private var autoCloseWhenCloudflarePassed = false
    private var challengeSeen = false
    private var verifyDone = false
    private var cfBlockedCount = 0
    private var noChallengePolls = 0
    private var verifyHost: String? = null
    private var renderRestarts = 0

    @Volatile
    private var verifyAllowRedirects = false

    @Volatile
    private var addonConfig = false

    private val verifyHandler = Handler(Looper.getMainLooper())
    private val scanHandler = Handler(Looper.getMainLooper())
    private var scanRunnable: Runnable? = null

    private val blockedSelectors = LinkedHashSet<String>()

    // Live uBlock engine & safety state (reactively synced with AppStore + AdBlocker)
    @Volatile
    private var adEnabled = true

    @Volatile
    private var adEngine: AdBlocker.Engine? = null

    @Volatile
    private var blockedDomains: Set<String> = emptySet()

    @Volatile
    private var whitelistDomains: Set<String> = emptySet()

    @Volatile
    private var redirectProtection = true

    @Volatile
    private var popupProtection = true

    @Volatile
    private var allowedRedirectHosts: Set<String> = RedirectAllow.now()

    @Volatile
    private var popupAllowHosts: Set<String> = emptySet()

    @Volatile
    private var popupBlockHosts: Set<String> = emptySet()

    @Volatile
    private var savedSites: List<Site> = emptyList()

    private data class AdSyncState(
        val enabled: Boolean,
        val lists: List<AdBlocker.HostList>,
        val manualBlock: List<String>,
        val manualWhite: List<String>,
    )

    // Active sheets refreshed dynamically when whitelist/blacklist or streams change
    private var activeUblockRefresh: (() -> Unit)? = null
    private var activeVideoRefresh: (() -> Unit)? = null

    // Fullscreen HTML5 video support
    private var customView: View? = null
    private var customViewCallback: WebChromeClient.CustomViewCallback? = null

    // File uploads
    private var fileChooserCallback: ValueCallback<Array<Uri>>? = null

    private val popupAllowPrefs by lazy {
        getSharedPreferences("webview_popup_allow", MODE_PRIVATE)
    }

    @Volatile
    private var lastChoiceAt = 0L

    @Volatile
    private var lastChoiceUrl: String? = null

    private fun isBrowserChromeEnabled(): Boolean =
        !autoCloseWhenCloudflarePassed && !addonConfig

    private fun allowedNow(): Set<String> =
        allowedRedirectHosts + RedirectAllow.now()

    private fun isRedirectAllowed(url: String?): Boolean =
        RedirectAllow.allowsIn(url, allowedNow())

    private fun currentPageHost(tab: BrowserTab? = currentTab): String? = runCatching {
        URI(tab?.url?.takeIf { it.isNotBlank() } ?: startUrl).host
    }.getOrNull()

    private fun isSameSite(host: String, current: String): Boolean {
        val h = host.lowercase(Locale.ROOT)
        val c = current.lowercase(Locale.ROOT)
        if (h == c || h.endsWith(".$c") || c.endsWith(".$h")) return true
        // Simple eTLD+1 fallback for subdomains like stream.example.com <-> cdn.example.com
        val hParts = h.split('.')
        val cParts = c.split('.')
        if (hParts.size >= 2 && cParts.size >= 2) {
            val hRoot = hParts.takeLast(2).joinToString(".")
            val cRoot = cParts.takeLast(2).joinToString(".")
            if (hRoot == cRoot && hRoot.length >= 5) return true
        }
        return false
    }

    private fun isSearchEngineHost(host: String?): Boolean {
        if (host.isNullOrBlank()) return false
        val h = host.lowercase(Locale.ROOT)
        return h.contains("google.") || h.contains("duckduckgo.com") ||
            h.contains("bing.com") || h.contains("brave.com") ||
            h.contains("yahoo.com") || h.contains("yandex.") || h.contains("startpage.com")
    }

    private fun choiceDue(url: String): Boolean {
        val now = System.currentTimeMillis()
        if (url == lastChoiceUrl && now - lastChoiceAt < 5_000L) return false
        lastChoiceUrl = url
        lastChoiceAt = now
        return true
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        window.requestFeature(Window.FEATURE_NO_TITLE)
        super.onCreate(savedInstanceState)
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        hideSystemBars()

        val rawStart = intent.getStringExtra("url") ?: "https://www.google.com"
        this.startUrl = rawStart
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
                "autoClose=$autoCloseWhenCloudflarePassed, provider=${providerId ?: "-"}, " +
                "addonConfig=$addonConfig)",
        )

        if (PromoGuard.isDonationUrl(startUrl)) {
            Logs.log("WebView", "refused donation page $startUrl")
            Toast.makeText(this, "Blocked a donation page", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        // Verify WebView works on this device before building layout
        val testWebView = try {
            WebView(this)
        } catch (t: Throwable) {
            Logs.log("WebView", "this device has no usable WebView ($t) — cannot open $startUrl")
            Toast.makeText(
                this,
                I18n.t("This device has no web browser (WebView), so this page can't be opened"),
                Toast.LENGTH_LONG,
            ).show()
            finish()
            return
        }

        adEngine = AdBlocker.currentEngineOrNull()
        buildLayout()
        observeAdBlockerAndSettings(forceTranslate, testWebView, startUrl, initialTitle)

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                val tab = currentTab
                when {
                    customView != null -> hideCustomView()
                    findBar?.visibility == View.VISIBLE -> toggleFindBar(false)
                    tab != null && tab.webView.canGoBack() -> tab.webView.goBack()
                    tabs.size > 1 && tab != null -> closeTab(tabs.indexOf(tab))
                    else -> finish()
                }
            }
        })
    }

    private fun buildLayout() {
        progressBar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            visibility = View.GONE
            progressDrawable = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(0xFF00B4DB.toInt(), 0xFF9D4EDD.toInt()),
            )
        }

        webContainer = FrameLayout(this).apply {
            setBackgroundColor(0xFF0B0E1A.toInt())
        }

        videoChip = TextView(this).apply {
            text = I18n.t("\u25B6 Play video")
            visibility = View.GONE
            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(0xFF00B4DB.toInt(), 0xFF7B5CFF.toInt()),
            ).apply {
                cornerRadius = dp(24).toFloat()
                setStroke(dp(1), 0x55FFFFFF)
            }
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            textSize = 13.5f
            elevation = dp(6).toFloat()
            setPadding(dp(18), dp(10), dp(18), dp(10))
            isClickable = true
            setOnClickListener { openPrismVideoSheet() }
        }

        val content = FrameLayout(this).apply {
            addView(
                webContainer,
                FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT),
            )
            addView(
                videoChip,
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    Gravity.BOTTOM or Gravity.END,
                ).apply {
                    rightMargin = dp(16)
                    bottomMargin = dp(24)
                },
            )
        }

        rootView = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(0xFF0B0E1A.toInt())
        }

        if (isBrowserChromeEnabled()) {
            val bar = buildBrowserToolbar()
            topBar = bar
            rootView.addView(
                bar,
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT),
            )
            val fb = buildFindBar()
            findBar = fb
            rootView.addView(
                fb,
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT),
            )

            val pill = buildCollapsedPill()
            expandPill = pill
            content.addView(
                pill,
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    Gravity.TOP or Gravity.END,
                ).apply {
                    topMargin = dp(8)
                    rightMargin = dp(10)
                },
            )
        } else {
            val minimalPill = TextView(this).apply {
                text = "\u22EF"
                textSize = 18f
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER
                setBackgroundColor(0x661A1A1A)
                setPadding(dp(10), dp(4), dp(10), dp(4))
                isClickable = true
                setOnClickListener { showMenu(it) }
            }
            content.addView(
                minimalPill,
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    Gravity.TOP or Gravity.END,
                ).apply { topMargin = dp(4); rightMargin = dp(4) },
            )
        }

        rootView.addView(progressBar, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(3)))
        rootView.addView(content, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        setContentView(rootView)
        contentFrame = content

        mouseMode = MouseMode.enabled
        if (mouseMode) showCursor(center = true)
    }

    private fun pillBg(fill: Int, stroke: Int = 0x33FFFFFF, radiusDp: Int = 12): GradientDrawable =
        GradientDrawable().apply {
            setColor(fill)
            cornerRadius = dp(radiusDp).toFloat()
            if (stroke != 0) setStroke(1, stroke)
        }

    private fun buildBrowserToolbar(): LinearLayout {
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(0xFF0E1324.toInt())
            setPadding(dp(6), dp(8), dp(6), dp(8))
        }

        fun navBtn(label: String, desc: String, onClick: () -> Unit): TextView =
            TextView(this).apply {
                text = label
                contentDescription = desc
                textSize = 16f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER
                minimumWidth = dp(32)
                minimumHeight = dp(36)
                setPadding(dp(6), dp(4), dp(6), dp(4))
                isClickable = true
                setOnClickListener { onClick() }
            }

        backBtn = navBtn("\u2039", "Back") {
            currentTab?.webView?.let { if (it.canGoBack()) it.goBack() }
        }
        fwdBtn = navBtn("\u203A", "Forward") {
            currentTab?.webView?.let { if (it.canGoForward()) it.goForward() }
        }
        reloadBtn = navBtn("\u21BB", "Reload") {
            val wv = currentTab?.webView ?: return@navBtn
            if (isLoadingPage) wv.stopLoading() else wv.reload()
        }

        val omniWrap = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = pillBg(0xFF171E36.toInt(), 0x33FFFFFF, 18)
            setPadding(dp(10), dp(2), dp(8), dp(2))
        }

        lockIcon = TextView(this).apply {
            text = "\u2022"
            textSize = 12f
            setTextColor(0xFF4ADE80.toInt())
            setPadding(0, 0, dp(6), 0)
        }

        urlBar = EditText(this).apply {
            hint = I18n.t("Search or enter URL")
            setHintTextColor(0x88FFFFFF.toInt())
            setTextColor(Color.WHITE)
            textSize = 13f
            background = null
            setSingleLine(true)
            ellipsize = TextUtils.TruncateAt.END
            imeOptions = EditorInfo.IME_ACTION_GO
            setSelectAllOnFocus(true)
            setPadding(0, dp(6), 0, dp(6))
            setOnEditorActionListener { _, actionId, event ->
                val enter = event?.keyCode == KeyEvent.KEYCODE_ENTER && event.action == KeyEvent.ACTION_DOWN
                if (actionId == EditorInfo.IME_ACTION_GO || actionId == EditorInfo.IME_ACTION_SEARCH ||
                    actionId == EditorInfo.IME_ACTION_DONE || enter
                ) {
                    navigateFromOmniBar(text?.toString().orEmpty())
                    true
                } else false
            }
        }
        omniWrap.addView(lockIcon, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        omniWrap.addView(urlBar, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        shieldBtn = TextView(this).apply {
            text = "\u26E8 0"
            textSize = 11.5f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(0xFF4ADE80.toInt())
            background = pillBg(0x224ADE80, 0x554ADE80, 14)
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(6), dp(8), dp(6))
            isClickable = true
            setOnClickListener { openUBlockSheet() }
        }

        tabsBtn = TextView(this).apply {
            text = "1"
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            background = pillBg(0xFF1B2340.toInt(), 0x66FFFFFF, 8)
            gravity = Gravity.CENTER
            minimumWidth = dp(28)
            setPadding(dp(7), dp(5), dp(7), dp(5))
            isClickable = true
            setOnClickListener { openTabSwitcherSheet() }
        }

        val moreBtn = navBtn("\u22EE", "Menu") { }
        moreBtn.setOnClickListener { showMenu(moreBtn) }

        bar.addView(backBtn)
        bar.addView(fwdBtn)
        bar.addView(
            omniWrap,
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                leftMargin = dp(4)
                rightMargin = dp(4)
            },
        )
        bar.addView(reloadBtn)
        bar.addView(
            shieldBtn,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                leftMargin = dp(2)
                rightMargin = dp(4)
            },
        )
        bar.addView(
            tabsBtn,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                rightMargin = dp(2)
            },
        )
        bar.addView(moreBtn)
        return bar
    }

    private fun buildFindBar(): LinearLayout {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(0xFF141A30.toInt())
            setPadding(dp(10), dp(6), dp(8), dp(6))
            visibility = View.GONE
        }
        val input = EditText(this).apply {
            hint = I18n.t("Find in page…")
            setHintTextColor(0x88FFFFFF.toInt())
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
            background = pillBg(0xBB11162B.toInt(), 0x44FFFFFF, 18)
            setPadding(dp(8), dp(4), dp(8), dp(4))
            visibility = View.GONE
            elevation = dp(4).toFloat()
        }
        val expandBtn = TextView(this).apply {
            text = "\u25BC Bar"
            textSize = 12f
            setTextColor(Color.WHITE)
            setPadding(dp(4), dp(2), dp(6), dp(2))
            isClickable = true
            setOnClickListener { setToolbarCollapsed(false) }
        }
        val shieldQuick = TextView(this).apply {
            text = "\u26E8"
            textSize = 13f
            setTextColor(0xFF4ADE80.toInt())
            setPadding(dp(6), dp(2), dp(6), dp(2))
            isClickable = true
            setOnClickListener { openUBlockSheet() }
        }
        val menuQuick = TextView(this).apply {
            text = "\u22EF"
            textSize = 16f
            setTextColor(Color.WHITE)
            setPadding(dp(4), dp(2), dp(4), dp(2))
            isClickable = true
            setOnClickListener { showMenu(it) }
        }
        pill.addView(expandBtn)
        pill.addView(shieldQuick)
        pill.addView(menuQuick)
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
            val parent = contentFrame ?: return@setOnTouchListener false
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
                        val maxR = (parent.width - v.width).coerceAtLeast(0)
                        val maxT = (parent.height - v.height).coerceAtLeast(0)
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

    private fun setToolbarCollapsed(collapsed: Boolean) {
        toolbarCollapsed = collapsed
        topBar?.visibility = if (collapsed) View.GONE else View.VISIBLE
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

    private fun navigateFromOmniBar(rawInput: String) {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return
        val target = when {
            trimmed.startsWith("http://", true) || trimmed.startsWith("https://", true) -> trimmed
            !trimmed.contains(' ') && trimmed.contains('.') -> "https://$trimmed"
            else -> "https://www.google.com/search?q=" + URLEncoder.encode(trimmed, "UTF-8")
        }
        urlBar?.clearFocus()
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        urlBar?.let { imm?.hideSoftInputFromWindow(it.windowToken, 0) }
        // User typed this address explicitly — allow redirects to its host immediately.
        val host = runCatching { URI(target).host }.getOrNull()
        if (!host.isNullOrBlank()) {
            allowedRedirectHosts = allowedRedirectHosts + host.lowercase(Locale.ROOT)
        }
        currentTab?.webView?.loadUrl(target)
    }

    // ---- Reactive AdBlocker + Settings Sync ----

    private fun observeAdBlockerAndSettings(
        forceTranslate: Boolean,
        initialWebView: WebView,
        initialUrl: String,
        initialTabTitle: String,
    ) {
        val app = applicationContext as HikariApp

        lifecycleScope.launch(Dispatchers.IO) {
            // One-time startup setup BEFORE loading the initial page so the
            // very first request & document-start injection has full uBlock rules.
            UserscriptManager.reload(app)
            blockedSelectors.clear()
            blockedSelectors += app.elementBlocks
            runCatching { blockedSelectors += app.store.elementBlocks() }
            translateEnabled = forceTranslate ||
                (providerId != null && providerId in app.store.translateProviders())

            redirectProtection = runCatching { app.store.webviewRedirect() }.getOrDefault(true)
            popupProtection = runCatching { app.store.webviewPopup() }.getOrDefault(true)
            allowedRedirectHosts = runCatching { app.store.webviewRedirectAllow() }.getOrDefault(emptyList()).toSet() +
                RedirectAllow.now()
            val legacyPopup = runCatching {
                popupAllowPrefs.getStringSet("hosts", emptySet()).orEmpty()
                    .map { AdBlocker.normalizeDomain(it) }.filter { it.isNotBlank() }.toSet()
            }.getOrDefault(emptySet())
            popupAllowHosts = runCatching { app.store.webviewPopupAllow() }.getOrDefault(emptyList())
                .map { AdBlocker.normalizeDomain(it) }.filter { it.isNotBlank() }.toSet() + legacyPopup
            popupBlockHosts = runCatching { app.store.webviewPopupBlock() }.getOrDefault(emptyList())
                .map { AdBlocker.normalizeDomain(it) }.filter { it.isNotBlank() }.toSet() - popupAllowHosts

            val initEnabled = runCatching { app.store.adEnabled() }.getOrDefault(true)
            val initLists = runCatching { app.store.adLists() }.getOrDefault(emptyList())
            val initBlock = runCatching { app.store.adBlock() }.getOrDefault(emptyList())
            val initWhite = runCatching { app.store.adWhite() }.getOrDefault(emptyList())
            adEnabled = initEnabled
            val initEngine = AdBlocker.getEngine(app, initLists, initBlock, initWhite, initEnabled)
            adEngine = initEngine
            blockedDomains = initEngine.blockedDomains
            whitelistDomains = initEngine.whitelistDomains

            withContext(Dispatchers.Main) {
                openInitialTab(initialWebView, initialUrl, initialTabTitle)
                if (translateEnabled) {
                    runCatching { initialWebView.evaluateJavascript(TRANSLATE_JS, null) }
                }
            }

            // Collect reactive flows so any Whitelist / Blacklist / Setting edit updates instantly
            launch {
                combine(
                    AdBlocker.configVersion,
                    app.store.adEnabledFlow(),
                    app.store.adListsFlow(),
                    app.store.adBlockFlow(),
                    app.store.adWhiteFlow(),
                ) { _, enabled, lists, manualBlock, manualWhite ->
                    AdSyncState(enabled, lists, manualBlock, manualWhite)
                }.collectLatest { st ->
                    val enabled = st.enabled
                    val lists = st.lists
                    val manualBlock = st.manualBlock
                    val manualWhite = st.manualWhite

                    adEnabled = enabled
                    if (enabled) {
                        for (l in lists) {
                            if (!AdBlocker.cacheFile(app, l.url).exists()) {
                                runCatching { AdBlocker.download(l.url, app) }
                            }
                        }
                    }
                    val engine = AdBlocker.getEngine(app, lists, manualBlock, manualWhite, enabled)
                    adEngine = engine
                    blockedDomains = engine.blockedDomains
                    whitelistDomains = engine.whitelistDomains

                    // Keep popup/redirect mirrors synced cleanly
                    allowedRedirectHosts = runCatching { app.store.webviewRedirectAllow() }
                        .getOrDefault(emptyList()).toSet() + RedirectAllow.now()
                    popupAllowHosts = runCatching { app.store.webviewPopupAllow() }.getOrDefault(emptyList())
                        .map { AdBlocker.normalizeDomain(it) }.filter { it.isNotBlank() }.toSet()
                    popupBlockHosts = runCatching { app.store.webviewPopupBlock() }.getOrDefault(emptyList())
                        .map { AdBlocker.normalizeDomain(it) }.filter { it.isNotBlank() }.toSet()

                    withContext(Dispatchers.Main) {
                        updateToolbarUi()
                        activeUblockRefresh?.invoke()
                    }
                }
            }

            launch {
                app.store.webviewRedirectFlow().collect { redirectProtection = it }
            }
            launch {
                app.store.webviewPopupFlow().collect { popupProtection = it }
            }
            launch {
                app.store.sitesFlow().collect { savedSites = it }
            }
        }
    }

    // ---- Multi-Tab Management ----

    private fun openInitialTab(existingWebView: WebView, url: String, title: String) {
        val tab = BrowserTab(nextTabId.getAndIncrement(), existingWebView).apply {
            this.url = url
            this.title = title
        }
        configureTabWebView(tab)
        tabs.add(tab)
        switchToTab(0)
        tab.webView.loadUrl(url)
    }

    private fun openNewTab(url: String, title: String = url, desktop: Boolean = false) {
        val wv = runCatching { WebView(this) }.getOrNull() ?: return
        val tab = BrowserTab(nextTabId.getAndIncrement(), wv).apply {
            this.url = url
            this.title = title
            this.desktopMode = desktop
        }
        configureTabWebView(tab)
        tabs.add(tab)
        switchToTab(tabs.lastIndex)
        tab.webView.loadUrl(url)
    }

    private fun switchToTab(index: Int) {
        if (index !in tabs.indices) return
        activeTabIndex = index
        val tab = tabs[index]
        webContainer.removeAllViews()
        val parent = tab.webView.parent as? ViewGroup
        parent?.removeView(tab.webView)
        webContainer.addView(
            tab.webView,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT),
        )
        runCatching { tab.webView.onResume() }
        updateToolbarUi()
        updateVideoChip()
    }

    private fun closeTab(index: Int) {
        if (index !in tabs.indices) return
        val removed = tabs.removeAt(index)
        runCatching { removed.popupChild?.destroy() }
        removed.popupChild = null
        runCatching {
            (removed.webView.parent as? ViewGroup)?.removeView(removed.webView)
            removed.webView.stopLoading()
            removed.webView.destroy()
        }
        if (tabs.isEmpty()) {
            finish()
            return
        }
        val next = index.coerceAtMost(tabs.lastIndex)
        switchToTab(next)
    }

    private fun effectiveUaForTab(tab: BrowserTab): String =
        if (tab.desktopMode) Http.UA
        else (application as HikariApp).effectiveWebViewUa()

    @SuppressLint("SetJavaScriptEnabled")
    private fun configureTabWebView(tab: BrowserTab) {
        val wv = tab.webView
        val ws = wv.settings
        ws.javaScriptEnabled = true
        ws.domStorageEnabled = true
        ws.databaseEnabled = true
        ws.setSupportMultipleWindows(true)
        ws.javaScriptCanOpenWindowsAutomatically = true
        ws.allowFileAccess = true
        ws.allowContentAccess = true
        ws.setSupportZoom(true)
        ws.builtInZoomControls = true
        ws.displayZoomControls = false
        ws.loadWithOverviewMode = true
        ws.useWideViewPort = true
        ws.mediaPlaybackRequiresUserGesture = false
        ws.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
        ws.cacheMode = WebSettings.LOAD_DEFAULT
        ws.offscreenPreRaster = true
        ws.userAgentString = effectiveUaForTab(tab)

        CookieManager.getInstance().apply {
            setAcceptCookie(true)
            setAcceptThirdPartyCookies(wv, true)
        }

        wv.addJavascriptInterface(HikariJsBridge(tab), "HikariBridge")

        wv.setFindListener { activeMatchOrdinal, numberOfMatches, _ ->
            findCountLabel?.text = if (numberOfMatches > 0) {
                "${activeMatchOrdinal + 1}/$numberOfMatches"
            } else {
                "0/0"
            }
        }

        wv.setDownloadListener { dlUrl, userAgent, contentDisposition, mimetype, contentLength ->
            handleWebDownload(tab, dlUrl, userAgent, contentDisposition, mimetype, contentLength)
        }

        wv.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest): Boolean {
                val u = request.url.toString()
                val lower = u.lowercase(Locale.ROOT)

                // Handle non-HTTP schemes cleanly (block ad intent:// hijacks)
                if (!lower.startsWith("http://") && !lower.startsWith("https://")) {
                    if (lower.startsWith("about:") || lower.startsWith("javascript:")) return true
                    if (lower.startsWith("intent:") || lower.startsWith("market:")) {
                        val pageHost = currentPageHost(tab)
                        if (adEnabled && adEngine?.isSiteWhitelisted(pageHost) != true) {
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
                    showBlockedToast(tab, "Blocked a donation page")
                    return true
                }
                if (addonConfig) {
                    addonInstallUrl(u)?.let { finishWithManifest(it); return true }
                }

                val targetHost = request.url.host?.trim()?.trimEnd('.')?.lowercase(Locale.ROOT).orEmpty()
                val curHost = currentPageHost(tab)?.trim()?.trimEnd('.')?.lowercase(Locale.ROOT)
                val engine = adEngine

                // uBlock network / redirect check on main frame
                if (!verifyAllowRedirects && !addonConfig && targetHost.isNotEmpty() && engine != null) {
                    val decision = engine.evaluate(
                        url = u,
                        reqHost = targetHost,
                        pageHost = curHost,
                        type = "document",
                        isMainFrame = request.isForMainFrame,
                        isPopup = false,
                        isMedia = false,
                    )
                    if (decision.action == AdBlocker.Action.BLOCK) {
                        recordBlockedEvent(tab, u, targetHost, "ad")
                        showBlockedToast(tab, "Blocked ad redirect ($targetHost)")
                        return true
                    }
                }

                if (!verifyAllowRedirects && !addonConfig) {
                    if (autoCloseWhenCloudflarePassed && request.isForMainFrame && !isVerifyAllowed(u)) {
                        rememberBlockedRedirect(tab, u)
                        showBlockedToast(tab, blockedRedirectToast(request.url))
                        return true
                    }
                    if (redirectProtection && request.isForMainFrame &&
                        targetHost.isNotEmpty() && curHost != null && targetHost != curHost &&
                        engine?.isSiteWhitelisted(curHost) != true &&
                        engine?.isHostWhitelisted(targetHost) != true &&
                        !isRedirectAllowed(u) &&
                        !isSameSite(targetHost, curHost)
                    ) {
                        if (!request.hasGesture()) {
                            // Script-triggered redirect to foreign host -> block silently and log
                            rememberBlockedRedirect(tab, u)
                            recordBlockedEvent(tab, u, targetHost, "redirect")
                            showBlockedToast(tab, blockedRedirectToast(request.url))
                            return true
                        } else if (!isSearchEngineHost(curHost)) {
                            askRedirectPermission(tab, u, targetHost)
                            return true
                        }
                    }
                }
                return super.shouldOverrideUrlLoading(view, request)
            }

            override fun shouldInterceptRequest(
                view: WebView?,
                request: WebResourceRequest,
            ): WebResourceResponse? {
                val u = request.url.toString()
                val host = request.url.host?.trim()?.trimEnd('.')?.lowercase(Locale.ROOT).orEmpty()
                if (isCloudflareInfra(u)) return null

                if (request.isForMainFrame && PromoGuard.isDonationUrl(u)) {
                    recordBlockedEvent(tab, u, host, "ad")
                    showBlockedToast(tab, "Blocked a donation page")
                    return emptyBlockResponse()
                }

                val curHost = currentPageHost(tab)?.trim()?.trimEnd('.')?.lowercase(Locale.ROOT)
                val isMedia = PrismMediaExtractor.shouldProbeUrl(u, request.requestHeaders) ||
                    AdBlocker.isMediaLike(request)

                val engine = adEngine
                if (host.isNotBlank() && engine != null && engine.enabled) {
                    val reqType = AdBlocker.requestType(request)
                    val decision = engine.evaluate(
                        url = u,
                        reqHost = host,
                        pageHost = curHost,
                        type = reqType,
                        isMainFrame = request.isForMainFrame,
                        isPopup = false,
                        isMedia = isMedia,
                    )
                    if (decision.action == AdBlocker.Action.BLOCK) {
                        recordBlockedEvent(tab, u, host, "ad")
                        return emptyBlockResponse()
                    }
                } else if (host.isNotBlank() && adEnabled) {
                    // Fallback before engine finishes initial load
                    if (AdBlocker.matches(host, whitelistDomains)) {
                        // allowed
                    } else if (AdBlocker.matches(host, blockedDomains) && !isMedia) {
                        recordBlockedEvent(tab, u, host, "ad")
                        return emptyBlockResponse()
                    } else if (!isMedia && AdBlocker.matchesPattern(request, curHost)) {
                        recordBlockedEvent(tab, u, host, "ad")
                        return emptyBlockResponse()
                    }
                }

                // Track third-party hosts allowed on this page for the uBlock inspector
                if (host.isNotBlank() && curHost != null && !isSameSite(host, curHost)) {
                    synchronized(tab.allowedHosts) {
                        if (tab.allowedHosts.size < 80) tab.allowedHosts.add(host)
                    }
                }

                // Prism media sniffing on network requests (handles extensionless CDN streams too!)
                if (!autoCloseWhenCloudflarePassed && !PrismMediaExtractor.isIgnoredMediaUrl(u)) {
                    val directKind = PrismMediaExtractor.classifyMedia(u, null, null)
                    if (directKind != null && directKind != PrismMediaExtractor.MediaKind.SEGMENT &&
                        directKind != PrismMediaExtractor.MediaKind.SUBTITLE
                    ) {
                        if (!PrismMediaExtractor.looksLikeAdMedia(u, curHost)) {
                            enqueuePrismProbe(tab, u, request.requestHeaders, directKind)
                        }
                    } else if (directKind == PrismMediaExtractor.MediaKind.SUBTITLE) {
                        val headers = buildHeadersFromRequest(u, tab.url, request.requestHeaders, effectiveUaForTab(tab))
                        addSubtitleToTab(tab, u, "Sub", headers)
                    } else if (PrismMediaExtractor.shouldProbeUrl(u, request.requestHeaders) &&
                        !PrismMediaExtractor.looksLikeAdMedia(u, curHost)
                    ) {
                        enqueuePrismProbe(tab, u, request.requestHeaders, null)
                    }
                }

                if (!verifyAllowRedirects && !addonConfig) {
                    if (autoCloseWhenCloudflarePassed && request.isForMainFrame && !isVerifyAllowed(u)) {
                        rememberBlockedRedirect(tab, u)
                        showBlockedToast(tab, blockedRedirectToast(request.url))
                        return emptyBlockResponse()
                    }
                    if (redirectProtection && request.isForMainFrame &&
                        host.isNotBlank() && curHost != null && host != curHost &&
                        engine?.isSiteWhitelisted(curHost) != true &&
                        engine?.isHostWhitelisted(host) != true &&
                        !isRedirectAllowed(u) &&
                        !isSameSite(host, curHost)
                    ) {
                        if (!request.hasGesture()) {
                            rememberBlockedRedirect(tab, u)
                            recordBlockedEvent(tab, u, host, "redirect")
                            showBlockedToast(tab, blockedRedirectToast(request.url))
                            return emptyBlockResponse()
                        } else if (!isSearchEngineHost(curHost)) {
                            askRedirectPermission(tab, u, host)
                            return emptyBlockResponse()
                        }
                    }
                }
                return null
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                val u = url.orEmpty()
                val sameDoc = isSameSpaDocument(tab.url, u)
                tab.url = u
                if (!sameDoc) {
                    tab.mediaList = emptyList()
                    tab.subtitles.clear()
                    tab.probedKeys.clear()
                    tab.probedIframes.clear()
                    tab.blockedHosts.clear()
                    tab.allowedHosts.clear()
                    tab.blockedEvents.clear()
                    tab.blockedCount.set(0)
                    tab.autoLaunched = false
                    tab.blockedToastShown = false
                    tab.lastBlockedRedirectUrl = null
                    tab.lastBlockedRedirectHost = null
                }
                isLoadingPage = true
                if (tab === currentTab) {
                    progressBar.visibility = View.VISIBLE
                    updateToolbarUi()
                    updateVideoChip()
                }
                if (UserscriptManager.isLoaded() && url != null) {
                    for (js in UserscriptManager.scriptsFor(url, atStart = true)) {
                        runCatching { view?.evaluateJavascript(js, null) }
                    }
                }
                // Early document-start injection of uBlock anti-popup shield + Prism sniffer
                if (!autoCloseWhenCloudflarePassed) {
                    injectUBlockShield(view, tab)
                    runCatching { view?.evaluateJavascript(PrismMediaExtractor.PRISM_SNIFFER_JS, null) }
                }
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                if (!url.isNullOrBlank()) tab.url = url
                tab.title = view?.title?.takeIf { it.isNotBlank() } ?: tab.url
                isLoadingPage = false
                tab.popupChild?.let { runCatching { it.destroy() } }
                tab.popupChild = null

                if (tab === currentTab) {
                    progressBar.visibility = View.GONE
                    updateToolbarUi()
                }

                if (UserscriptManager.isLoaded() && url != null) {
                    for (js in UserscriptManager.scriptsFor(url, atStart = false)) {
                        runCatching { view?.evaluateJavascript(js, null) }
                    }
                }

                injectUBlockShield(view, tab)
                if (!autoCloseWhenCloudflarePassed) {
                    view?.evaluateJavascript(PROMO_CLEAN_JS, null)
                }

                if (autoCloseWhenCloudflarePassed) {
                    videoChip.visibility = View.GONE
                    if (translateEnabled) view?.evaluateJavascript(TRANSLATE_JS, null)
                    injectElementBlocker(view)
                    pollCloudflarePass()
                    return
                }

                view?.evaluateJavascript(PrismMediaExtractor.PRISM_SNIFFER_JS, null)
                view?.evaluateJavascript(VIDEO_POLYFILL_JS, null)
                view?.evaluateJavascript(STUCK_MONITOR_JS, null)
                if (translateEnabled) view?.evaluateJavascript(TRANSLATE_JS, null)
                injectElementBlocker(view)

                // Check YouTube watch URL directly so video button lights up immediately
                if (PrismMediaExtractor.extractYouTubeId(tab.url) != null && tab === currentTab) {
                    updateVideoChip()
                }

                if (tab === currentTab) {
                    startPeriodicPageScan(tab)
                }
            }

            override fun onRenderProcessGone(view: WebView?, detail: RenderProcessGoneDetail?): Boolean {
                if (autoCloseWhenCloudflarePassed) {
                    verifyDone = true
                    runCatching { finish() }
                    return true
                }
                if (tabs.size > 1) {
                    val idx = tabs.indexOf(tab)
                    if (idx >= 0) closeTab(idx)
                    return true
                }
                if (renderRestarts >= MAX_RENDER_RESTARTS) {
                    runCatching { finish() }
                    return true
                }
                renderRestarts++
                runCatching {
                    finish()
                    startActivity(Intent(intent).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        putExtra("renderRestarts", renderRestarts)
                    })
                }
                return true
            }
        }

        wv.webChromeClient = object : WebChromeClient() {
            override fun onReceivedTitle(view: WebView?, title: String?) {
                if (!title.isNullOrBlank()) {
                    tab.title = title
                }
            }

            override fun onCreateWindow(
                view: WebView?,
                isDialog: Boolean,
                isUserGesture: Boolean,
                resultMsg: Message?,
            ): Boolean {
                if (autoCloseWhenCloudflarePassed) return false
                val curHost = currentPageHost(tab)
                val siteWhitelisted = adEnabled && adEngine?.isSiteWhitelisted(curHost) == true

                if (popupProtection && !siteWhitelisted && !isUserGesture && !addonConfig) {
                    recordBlockedEvent(tab, tab.url, curHost.orEmpty(), "popup")
                    showBlockedToast(tab, "Blocked popup")
                    return false
                }
                if (!siteWhitelisted && tab.videoPlaying) {
                    recordBlockedEvent(tab, tab.url, curHost.orEmpty(), "popup")
                    showBlockedToast(tab, "Blocked popup during playback")
                    return false
                }

                val transport = resultMsg?.obj as? WebView.WebViewTransport ?: return false
                val child = WebView(this@WebViewActivity).apply {
                    setBackgroundColor(Color.BLACK)
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.userAgentString = effectiveUaForTab(tab)
                    webViewClient = object : WebViewClient() {
                        private var relayed = false

                        private fun relay(url: String?) {
                            if (relayed || url.isNullOrBlank()) return
                            relayed = true
                            val lower = url.lowercase(Locale.ROOT)
                            if (lower == "about:blank" || lower.startsWith("javascript:")) {
                                if (!siteWhitelisted && popupProtection) {
                                    recordBlockedEvent(tab, url, "", "popup")
                                }
                                return
                            }
                            val ph = runCatching { URI(url).host }.getOrNull()
                                ?.trim()?.trimEnd('.')?.lowercase(Locale.ROOT)
                            tab.lastPopupUrl = url
                            tab.lastPopupHost = ph

                            if (addonConfig) {
                                addonInstallUrl(url)?.let { finishWithManifest(it) }
                                return
                            }
                            if (PromoGuard.isDonationUrl(url)) {
                                recordBlockedEvent(tab, url, ph.orEmpty(), "ad")
                                showBlockedToast(tab, "Blocked a donation page")
                                return
                            }

                            val engine = adEngine
                            if (!siteWhitelisted && adEnabled && ph != null) {
                                val dec = engine?.evaluate(
                                    url = url,
                                    reqHost = ph,
                                    pageHost = curHost,
                                    type = "document",
                                    isMainFrame = true,
                                    isPopup = true,
                                    isMedia = false,
                                )
                                if (dec?.action == AdBlocker.Action.BLOCK ||
                                    (dec == null && AdBlocker.matchesPatternUrl(url, curHost))
                                ) {
                                    // Ad / popunder domain -> drop silently, no dialog spam!
                                    recordBlockedEvent(tab, url, ph, "popup")
                                    showBlockedToast(tab, "Blocked ad popup ($ph)")
                                    return
                                }
                            }

                            if (!siteWhitelisted && popupProtection && !addonConfig) {
                                if (!ph.isNullOrBlank() && isPopupHostBlocked(ph)) {
                                    recordBlockedEvent(tab, url, ph, "popup")
                                    showBlockedToast(tab, "Blocked popup from $ph")
                                    return
                                }
                                if (ph == null || curHost == null ||
                                    (ph != curHost &&
                                        engine?.isHostWhitelisted(ph) != true &&
                                        !AdBlocker.matches(ph, whitelistDomains) &&
                                        !isSameSite(ph, curHost))
                                ) {
                                    if (isPopupHostAllowed(ph)) {
                                        runOnUiThread {
                                            if (isBrowserChromeEnabled()) openNewTab(url, url, tab.desktopMode)
                                            else tab.webView.loadUrl(url)
                                        }
                                    } else {
                                        askPopupPermission(tab, url, ph) { allowed ->
                                            runOnUiThread {
                                                if (isBrowserChromeEnabled()) openNewTab(allowed, allowed, tab.desktopMode)
                                                else tab.webView.loadUrl(allowed)
                                            }
                                        }
                                    }
                                    return
                                }
                            }

                            // Legitimate same-site or whitelisted popup -> open in a new tab in browser mode!
                            runOnUiThread {
                                if (isBrowserChromeEnabled()) openNewTab(url, url, tab.desktopMode)
                                else tab.webView.loadUrl(url)
                            }
                        }

                        override fun shouldOverrideUrlLoading(v: WebView?, request: WebResourceRequest?): Boolean {
                            relay(request?.url?.toString())
                            return true
                        }

                        override fun onPageStarted(v: WebView?, url: String?, favicon: Bitmap?) {
                            relay(url)
                        }

                        override fun onRenderProcessGone(view: WebView?, detail: RenderProcessGoneDetail?): Boolean {
                            runCatching { if (tab.popupChild === view) tab.popupChild = null }
                            runCatching { view?.destroy() }
                            return true
                        }
                    }
                }
                tab.popupChild = child
                transport.webView = child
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
                    rootView.addView(
                        v,
                        ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT),
                    )
                }
                topBar?.visibility = View.GONE
                expandPill?.visibility = View.GONE
                videoChip.visibility = View.GONE
                hideSystemBars()
            }

            override fun onHideCustomView() {
                hideCustomView()
            }

            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                if (tab === currentTab) {
                    progressBar.progress = newProgress
                    progressBar.visibility = if (newProgress >= 100) View.GONE else View.VISIBLE
                }
            }
        }
    }

    private fun startPeriodicPageScan(tab: BrowserTab) {
        scanRunnable?.let { scanHandler.removeCallbacks(it) }
        val r = object : Runnable {
            override fun run() {
                val active = currentTab
                if (active !== tab || isFinishing || isDestroyed) return
                val v = tab.webView
                v.evaluateJavascript(STUCK_MONITOR_JS, null)
                v.evaluateJavascript("window.__hikariPrismScan && window.__hikariPrismScan()", null)
                v.evaluateJavascript(VIDEO_SCAN_JS) { res ->
                    for (u in extractUrls(res)) {
                        if (!PrismMediaExtractor.isIgnoredMediaUrl(u) &&
                            !PrismMediaExtractor.looksLikeAdMedia(u, currentPageHost(tab))
                        ) {
                            val k = PrismMediaExtractor.classifyMedia(u, null, "media")
                                ?: PrismMediaExtractor.MediaKind.VIDEO
                            if (k != PrismMediaExtractor.MediaKind.SEGMENT &&
                                k != PrismMediaExtractor.MediaKind.SUBTITLE
                            ) {
                                enqueuePrismProbe(tab, u, null, k)
                            }
                        }
                    }
                }
                v.evaluateJavascript(VIDEO_PLAYING_JS) { res ->
                    tab.videoPlaying = res?.trim()?.trim('"') == "true"
                }
                scanHandler.postDelayed(this, 2500)
            }
        }
        scanRunnable = r
        scanHandler.postDelayed(r, 1200)
    }

    private fun isSameSpaDocument(prev: String, next: String): Boolean {
        if (prev.isBlank() || next.isBlank()) return false
        return prev.substringBefore('#') == next.substringBefore('#')
    }

    private fun emptyBlockResponse(): WebResourceResponse =
        WebResourceResponse("text/plain", "utf-8", ByteArrayInputStream(ByteArray(0)))

    private fun recordBlockedEvent(tab: BrowserTab, url: String, host: String, kind: String) {
        tab.blockedCount.incrementAndGet()
        if (host.isNotBlank()) {
            synchronized(tab.blockedHosts) {
                if (tab.blockedHosts.size < 100) tab.blockedHosts.add(host)
            }
        }
        synchronized(tab.blockedEvents) {
            if (tab.blockedEvents.size >= 40) tab.blockedEvents.removeAt(0)
            tab.blockedEvents.add(BlockedEvent(url, host, kind))
        }
        if (tab === currentTab) {
            runOnUiThread { updateShieldBadge(tab) }
        }
    }

    private fun updateToolbarUi() {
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
        reloadBtn?.text = if (isLoadingPage) "\u2715" else "\u21BB"
        val u = tab.url
        val https = u.startsWith("https://", ignoreCase = true)
        lockIcon?.apply {
            text = if (https) "\uD83D\uDD12" else "\u26A0"
            setTextColor(if (https) 0xFF4ADE80.toInt() else 0xFFFBBF24.toInt())
        }
        urlBar?.let { bar ->
            if (!bar.hasFocus()) {
                val display = u.ifBlank { startUrl }
                if (bar.text?.toString() != display) bar.setText(display)
            }
        }
        updateShieldBadge(tab)
        tabsBtn?.text = tabs.size.toString()
    }

    private fun updateShieldBadge(tab: BrowserTab) {
        val btn = shieldBtn ?: return
        val host = currentPageHost(tab)
        val whitelisted = !adEnabled || adEngine?.isSiteWhitelisted(host) == true
        if (whitelisted) {
            btn.text = "\u26E8 OFF"
            btn.setTextColor(0xFFFBBF24.toInt())
            btn.background = pillBg(0x22FBBF24, 0x55FBBF24, 14)
        } else {
            btn.text = "\u26E8 ${tab.blockedCount.get()}"
            btn.setTextColor(0xFF4ADE80.toInt())
            btn.background = pillBg(0x224ADE80, 0x554ADE80, 14)
        }
    }

    private fun updateVideoChip() {
        if (autoCloseWhenCloudflarePassed || addonConfig || customView != null) {
            videoChip.visibility = View.GONE
            return
        }
        val tab = currentTab ?: return
        val families = PrismMediaExtractor.groupStreams(tab.mediaList)
        val ytId = PrismMediaExtractor.extractYouTubeId(tab.url)
        val count = families.size + if (ytId != null && families.isEmpty()) 1 else 0
        if (count > 0) {
            videoChip.text = if (count == 1) I18n.t("\u25B6 Play video") else "\u25B6 $count videos"
            videoChip.visibility = View.VISIBLE
        } else {
            videoChip.visibility = View.GONE
        }
    }

    // ---- uBlock Shield Injection (Cosmetic + Anti-Popup + Anti-Overlay) ----

    private fun injectUBlockShield(view: WebView?, tab: BrowserTab) {
        if (view == null || autoCloseWhenCloudflarePassed) return
        val host = currentPageHost(tab)
        val engine = adEngine
        if (!adEnabled || engine?.isSiteWhitelisted(host) == true) {
            // If site was whitelisted, remove injected cosmetic styles if any
            view.evaluateJavascript(
                "(function(){var s=document.getElementById('hikari-ublock-cosmetic');if(s)s.remove();window.__hikariShieldDisabled=true;})();",
                null,
            )
            return
        }
        view.evaluateJavascript("window.__hikariShieldDisabled=false;", null)
        view.evaluateJavascript(UBLOCK_SHIELD_JS, null)
        val selectors = engine?.cosmeticSelectorsFor(host) ?: AdBlocker.BUILTIN_COSMETIC_SELECTORS
        if (selectors.isNotEmpty()) {
            val css = selectors.joinToString(",") +
                "{display:none!important;visibility:hidden!important;pointer-events:none!important;}"
            val js = "(function(){try{var id='hikari-ublock-cosmetic';" +
                "var st=document.getElementById(id);if(!st){st=document.createElement('style');st.id=id;" +
                "(document.head||document.documentElement).appendChild(st);}" +
                "st.textContent=${jsString(css)};}catch(e){}})();"
            view.evaluateJavascript(js, null)
        }
    }

    // ---- Prism Media Sniffing & Deep Extraction ----

    private fun buildHeadersFromRequest(
        url: String,
        referer: String?,
        reqHeaders: Map<String, String>?,
        ua: String,
    ): Map<String, String> {
        val out = LinkedHashMap<String, String>()
        reqHeaders?.forEach { (k, v) ->
            if (k.isNotBlank() && v.isNotBlank() && !k.equals("Range", true)) {
                out[k] = v
            }
        }
        val ref = out.entries.firstOrNull { it.key.equals("Referer", true) }?.value
            ?: referer?.takeIf { it.isNotBlank() }
        if (!ref.isNullOrBlank()) {
            out["Referer"] = ref
            val origin = runCatching {
                val u = URI(ref)
                "${u.scheme}://${u.authority}"
            }.getOrNull()
            if (!origin.isNullOrBlank() && !out.keys.any { it.equals("Origin", true) }) {
                out["Origin"] = origin
            }
        }
        if (!out.keys.any { it.equals("User-Agent", true) }) {
            out["User-Agent"] = ua
        }
        val cookie = runCatching { CookieManager.getInstance().getCookie(url) }.getOrNull()
        if (!cookie.isNullOrBlank() && !out.keys.any { it.equals("Cookie", true) }) {
            out["Cookie"] = cookie
        }
        return out
    }

    private fun enqueuePrismProbe(
        tab: BrowserTab,
        url: String,
        reqHeaders: Map<String, String>?,
        knownKind: PrismMediaExtractor.MediaKind?,
    ) {
        val key = PrismMediaExtractor.mediaKey(url)
        if (!tab.probedKeys.add(key)) return
        val ref = tab.url.ifBlank { startUrl }
        val ua = effectiveUaForTab(tab)
        val headers = buildHeadersFromRequest(url, ref, reqHeaders, ua)

        // Manifest URLs already classified as HLS/DASH can appear immediately while probe refines metadata
        if (knownKind == PrismMediaExtractor.MediaKind.HLS || knownKind == PrismMediaExtractor.MediaKind.DASH) {
            val fastItem = PrismMediaExtractor.MediaItem(
                key = key,
                url = url,
                kind = knownKind,
                quality = PrismMediaExtractor.qualityFromUrl(url),
                headers = headers,
                name = PrismMediaExtractor.mediaName(url, knownKind),
                frameUrl = ref,
            )
            addMediaToTab(tab, fastItem)
        }

        lifecycleScope.launch(Dispatchers.IO) {
            val probed = PrismMediaExtractor.probeStreamSafe(url, headers)
            if (probed != null) {
                if (probed.kind == PrismMediaExtractor.MediaKind.SUBTITLE) {
                    addSubtitleToTab(tab, probed.url, "Sub", probed.headers)
                } else if (probed.kind != PrismMediaExtractor.MediaKind.SEGMENT &&
                    !PrismMediaExtractor.looksLikeAdMedia(probed.url, currentPageHost(tab))
                ) {
                    addMediaToTab(tab, probed)
                }
            } else if (knownKind == PrismMediaExtractor.MediaKind.VIDEO) {
                // Keep direct video URL with known extension if server blocked Range probe
                val fallbackItem = PrismMediaExtractor.MediaItem(
                    key = key,
                    url = url,
                    kind = knownKind,
                    quality = PrismMediaExtractor.qualityFromUrl(url),
                    headers = headers,
                    name = PrismMediaExtractor.mediaName(url, knownKind),
                    frameUrl = ref,
                )
                addMediaToTab(tab, fallbackItem)
            }
        }
    }

    private fun addMediaToTab(tab: BrowserTab, item: PrismMediaExtractor.MediaItem) {
        if (autoCloseWhenCloudflarePassed || addonConfig) return
        runOnUiThread {
            if (isFinishing || isDestroyed) return@runOnUiThread
            val updated = PrismMediaExtractor.addMedia(tab.mediaList, item)
            if (updated !== tab.mediaList) {
                tab.mediaList = updated
                if (tab === currentTab) {
                    updateVideoChip()
                    activeVideoRefresh?.invoke()
                }
            }
        }
    }

    private fun addSubtitleToTab(
        tab: BrowserTab,
        url: String,
        lang: String,
        headers: Map<String, String>,
    ) {
        if (url.isBlank()) return
        synchronized(tab.subtitles) {
            tab.subtitles.putIfAbsent(url, SubtitleSource(lang.ifBlank { "Sub" }, url, headers = headers))
        }
    }

    // ---- Prism Video Picker Sheet (Play in Hikari Player OR Download) ----

    private fun openPrismVideoSheet() {
        val tab = currentTab ?: return
        val dlg = BottomSheetDialog(this)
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
            text = I18n.t("\u25B6 Play best")
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(0xFF00B4DB.toInt(), 0xFF7B5CFF.toInt()),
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
        val listBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        scroll.addView(listBox, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        root.addView(
            scroll,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                height = dp(380)
            },
        )

        dlg.setContentView(root)
        dlg.show()

        val variantsByKey = LinkedHashMap<String, List<PrismMediaExtractor.StreamVariant>>()
        val ytSources = ArrayList<PrismMediaExtractor.MediaItem>()
        var extraSubs = ArrayList<SubtitleSource>()

        fun allPlayableItems(): List<PrismMediaExtractor.MediaItem> {
            val base = PrismMediaExtractor.groupStreams(tab.mediaList).flatMap { it.ordered }
            return (ytSources + base).distinctBy { it.url }
        }

        fun renderList(scanning: Boolean) {
            listBox.removeAllViews()
            val allItems = allPlayableItems()
            val families = PrismMediaExtractor.groupStreams(allItems)
            if (families.isEmpty()) {
                statusTv.text = if (scanning) I18n.t("Extracting video streams from page…")
                else I18n.t("No video stream found yet — start playing the video on the page, then tap again.")
                playBestBtn.visibility = View.GONE
                return
            }
            statusTv.text = if (scanning) {
                "${families.size} stream(s) found · checking qualities…"
            } else {
                "${families.size} stream(s) ready · tap quality to play, hold to download"
            }
            playBestBtn.visibility = View.VISIBLE
            playBestBtn.setOnClickListener {
                val primary = families.first().primary
                dlg.dismiss()
                launchPlayerWithItems(primary, allItems, extraSubs + tab.subtitles.values)
            }

            families.forEach { fam ->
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
                val labelTv = TextView(this).apply {
                    text = PrismMediaExtractor.mediaLabel(primary)
                    textSize = 14f
                    typeface = Typeface.DEFAULT_BOLD
                    setTextColor(Color.WHITE)
                }
                val hostTv = TextView(this).apply {
                    text = "${urlHost(primary.url)} · ${primary.name}"
                    textSize = 11.5f
                    setTextColor(0x99FFFFFF.toInt())
                    maxLines = 1
                    ellipsize = TextUtils.TruncateAt.END
                }
                infoCol.addView(labelTv)
                infoCol.addView(hostTv)

                val playBtn = TextView(this).apply {
                    text = "\u25B6 Play"
                    textSize = 12f
                    typeface = Typeface.DEFAULT_BOLD
                    setTextColor(Color.WHITE)
                    background = pillBg(0xFF3D5AFE.toInt(), 0, 12)
                    setPadding(dp(10), dp(6), dp(10), dp(6))
                    isClickable = true
                    setOnClickListener {
                        dlg.dismiss()
                        launchPlayerWithItems(primary, allItems, extraSubs + tab.subtitles.values)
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
                    leftMargin = dp(6)
                    rightMargin = dp(6)
                })
                row.addView(dlBtn)
                card.addView(row)

                // Expanded HLS/DASH quality variants or sibling renditions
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
                                enqueueMediaDownload(
                                    tab,
                                    primary,
                                    v.height ?: 0,
                                    v.bandwidth ?: 0L,
                                )
                                true
                            }
                        }
                        vRow.addView(
                            chip,
                            LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                                rightMargin = dp(6)
                            },
                        )
                    }
                    vScroll.addView(vRow)
                    card.addView(vScroll)
                } else if (fam.ordered.size > 1) {
                    val vScroll = HorizontalScrollView(this).apply {
                        isHorizontalScrollBarEnabled = false
                        setPadding(0, dp(8), 0, 0)
                    }
                    val vRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
                    fam.ordered.forEach { member ->
                        val chip = TextView(this).apply {
                            text = "\u25B6 ${member.quality ?: PrismMediaExtractor.mediaLabel(member)}"
                            textSize = 11.5f
                            setTextColor(Color.WHITE)
                            background = pillBg(0xFF222D52.toInt(), 0x4400B4DB, 10)
                            setPadding(dp(9), dp(5), dp(9), dp(5))
                            isClickable = true
                            setOnClickListener {
                                dlg.dismiss()
                                launchPlayerWithItems(member, allItems, extraSubs + tab.subtitles.values)
                            }
                        }
                        vRow.addView(
                            chip,
                            LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                                rightMargin = dp(6)
                            },
                        )
                    }
                    vScroll.addView(vRow)
                    card.addView(vScroll)
                }

                listBox.addView(
                    card,
                    LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                        bottomMargin = dp(8)
                    },
                )
            }
        }

        var scanInProgress = true
        activeVideoRefresh = { if (dlg.isShowing) renderList(scanning = scanInProgress) }
        dlg.setOnDismissListener { activeVideoRefresh = null }
        renderList(scanning = true)

        // Trigger active DOM scan + deep HTML/iframe/YouTube extraction + variant expansion
        tab.webView.evaluateJavascript("window.__hikariPrismScan && window.__hikariPrismScan()", null)
        tab.webView.evaluateJavascript("document.documentElement ? document.documentElement.outerHTML : ''") { htmlLiteral ->
            val html = runCatching {
                val trimmed = htmlLiteral?.trim().orEmpty()
                if (trimmed.startsWith("\"")) JSONArray("[$trimmed]").optString(0) else trimmed
            }.getOrDefault("")

            lifecycleScope.launch(Dispatchers.IO) {
                // 1. YouTube watch page extraction via NewPipe
                val ytId = PrismMediaExtractor.extractYouTubeId(tab.url)
                if (ytId != null) {
                    val ytResolved = runCatching { YouTubePlayables.resolve(ytId) }.getOrDefault(emptyList())
                    ytResolved.forEach { s ->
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

                // 2. Deep HTML / packed-JS / JSON-LD / base64 extraction on rendered page
                if (html.isNotBlank() && tab.url.startsWith("http")) {
                    val bundle = PrismMediaExtractor.extractFromHtml(html, tab.url, tab.url)
                    bundle.subtitles.forEach { addSubtitleToTab(tab, it.url, it.lang, it.headers) }
                    for (m in bundle.items) {
                        addMediaToTab(tab, m)
                    }
                    // Resolve nested player iframes (up to 3) via FallbackResolver if needed
                    for (fr in bundle.iframes.take(3)) {
                        val resolved = runCatching {
                            FallbackResolver.resolveEmbedUrl(fr, referer = tab.url)
                        }.getOrDefault(emptyList())
                        for (s in resolved) {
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

                // 3. Expand HLS / DASH quality variants
                val snapshot = withContext(Dispatchers.Main) { allPlayableItems() }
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
        val ordered = (listOf(primary) + allItems).distinctBy { it.url }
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
            val label = item.quality?.let { "Web · $it · ${urlHost(item.url)}" }
                ?: "Web · ${urlHost(item.url)}"
            sources.put(
                JSONObject()
                    .put("name", label)
                    .put("url", item.url)
                    .put("headers", headersJson)
                    .put("isM3u8", item.kind == PrismMediaExtractor.MediaKind.HLS || item.url.contains(".m3u8", true))
                    .put("isMpd", item.kind == PrismMediaExtractor.MediaKind.DASH || item.url.contains(".mpd", true))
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
        if (!headers.keys.any { it.equals("User-Agent", true) }) {
            headers["User-Agent"] = effectiveUaForTab(tab)
        }
        if (!headers.keys.any { it.equals("Cookie", true) }) {
            val c = runCatching { CookieManager.getInstance().getCookie(item.url) }.getOrNull()
            if (!c.isNullOrBlank()) headers["Cookie"] = c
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
        if (kind != null && kind != PrismMediaExtractor.MediaKind.SUBTITLE &&
            kind != PrismMediaExtractor.MediaKind.SEGMENT
        ) {
            val item = PrismMediaExtractor.MediaItem(
                key = PrismMediaExtractor.mediaKey(dlUrl),
                url = dlUrl,
                kind = kind,
                mime = mimetype,
                size = contentLength.takeIf { it > 0L },
                quality = PrismMediaExtractor.qualityFromUrl(dlUrl),
                headers = headers,
                name = URLUtil.guessFileName(dlUrl, contentDisposition, mimetype),
                frameUrl = tab.url,
            )
            addMediaToTab(tab, item)
            AlertDialog.Builder(this)
                .setTitle(item.name)
                .setMessage(I18n.t("Video link detected. Play in Hikari Player or download?"))
                .setPositiveButton(I18n.t("Play")) { _, _ ->
                    launchPlayerWithItems(item, tab.mediaList, tab.subtitles.values.toList())
                }
                .setNeutralButton(I18n.t("Download")) { _, _ ->
                    enqueueMediaDownload(tab, item, 0, 0L)
                }
                .setNegativeButton(I18n.t("Cancel"), null)
                .show()
            return
        }

        val filename = URLUtil.guessFileName(dlUrl, contentDisposition, mimetype)
            .ifBlank { "download" }
        runCatching {
            val dm = getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            val req = DownloadManager.Request(Uri.parse(dlUrl)).apply {
                setTitle(filename)
                if (!mimetype.isNullOrBlank()) setMimeType(mimetype)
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
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(0xFF0E1324.toInt())
            setPadding(dp(16), dp(14), dp(16), dp(22))
        }

        val headerTv = TextView(this).apply {
            text = "uBlock Shield"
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

        // Site Power Toggle card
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

        // Instant Whitelist / Blacklist Input Row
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

        // Section tabs: Page | Whitelist | Blacklist | Controls
        var activeSection = 0
        val tabBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(4), 0, dp(8))
        }
        val tabTitles = listOf("This Page", "Whitelist", "Blacklist", "Controls")
        val tabButtons = ArrayList<TextView>()

        val bodyScroll = ScrollView(this)
        val bodyBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        bodyScroll.addView(bodyBox, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        fun renderSheet() {
            val host = currentPageHost(tab).orEmpty()
            val eng = adEngine
            val totalRules = eng?.totalRulesCount ?: 0
            statsTv.text = "${tab.blockedCount.get()} blocked on this page · $totalRules active uBlock rules"

            val siteWhitelisted = eng?.isSiteWhitelisted(host) == true
            if (host.isBlank()) {
                powerCard.visibility = View.GONE
            } else {
                powerCard.visibility = View.VISIBLE
                if (siteWhitelisted) {
                    powerTitle.text = "Whitelisted on $host"
                    powerSub.text = "Ads & popups allowed on this site"
                    powerBtn.text = "Block Ads"
                    powerBtn.setTextColor(Color.WHITE)
                    powerBtn.background = pillBg(0xFFEF4444.toInt(), 0, 12)
                } else {
                    powerTitle.text = "Protected on $host"
                    powerSub.text = "uBlock rules, popup & redirect shield active"
                    powerBtn.text = "Whitelist Site"
                    powerBtn.setTextColor(Color.BLACK)
                    powerBtn.background = pillBg(0xFF4ADE80.toInt(), 0, 12)
                }
                powerBtn.setOnClickListener {
                    lifecycleScope.launch(Dispatchers.IO) {
                        val nowWhite = AdBlocker.toggleSiteWhitelist(app, host)
                        syncEngineFromCache()
                        withContext(Dispatchers.Main) {
                            Toast.makeText(
                                this@WebViewActivity,
                                if (nowWhite) "Whitelisted $host — unblocked instantly"
                                else "Blocking enabled on $host",
                                Toast.LENGTH_SHORT,
                            ).show()
                            updateToolbarUi()
                            tab.webView.reload()
                            renderSheet()
                        }
                    }
                }
            }

            tabButtons.forEachIndexed { idx, tv ->
                val sel = idx == activeSection
                tv.setTextColor(if (sel) Color.BLACK else Color.WHITE)
                tv.background = pillBg(if (sel) 0xFFF5C569.toInt() else 0xFF171F3A.toInt(), 0x22FFFFFF, 10)
            }

            bodyBox.removeAllViews()
            when (activeSection) {
                0 -> {
                    val blockedList = synchronized(tab.blockedHosts) { tab.blockedHosts.toList() }
                    val allowedList = synchronized(tab.allowedHosts) { tab.allowedHosts.toList() }
                    val popups = synchronized(tab.blockedEvents) { tab.blockedEvents.filter { it.kind != "ad" }.reversed() }

                    if (popups.isNotEmpty()) {
                        bodyBox.addView(sectionHeader("Blocked Popups / Redirects (${popups.size})"))
                        popups.take(10).forEach { ev ->
                            bodyBox.addView(domainActionRow(
                                label = "${ev.kind.uppercase(Locale.ROOT)} · ${ev.host.ifBlank { ev.url.take(40) }}",
                                sub = ev.url.take(64),
                                actionLabel = "Open / Allow",
                                actionColor = 0xFF4ADE80.toInt(),
                                actionTextColor = Color.BLACK,
                            ) {
                                lifecycleScope.launch(Dispatchers.IO) {
                                    if (ev.host.isNotBlank()) AdBlocker.addToWhitelist(app, ev.host)
                                    withContext(Dispatchers.Main) {
                                        if (ev.url.startsWith("http", true)) tab.webView.loadUrl(ev.url)
                                        dlg.dismiss()
                                    }
                                }
                            })
                        }
                    }

                    bodyBox.addView(sectionHeader("Blocked Domains (${blockedList.size})"))
                    if (blockedList.isEmpty()) {
                        bodyBox.addView(mutedHint("No requests blocked on this page yet."))
                    } else {
                        blockedList.forEach { d ->
                            bodyBox.addView(domainActionRow(
                                label = d,
                                sub = "Blocked",
                                actionLabel = "Whitelist",
                                actionColor = 0xFF4ADE80.toInt(),
                                actionTextColor = Color.BLACK,
                            ) {
                                lifecycleScope.launch(Dispatchers.IO) {
                                    AdBlocker.addToWhitelist(app, d)
                                    syncEngineFromCache()
                                    withContext(Dispatchers.Main) {
                                        Toast.makeText(this@WebViewActivity, "Whitelisted $d", Toast.LENGTH_SHORT).show()
                                        updateToolbarUi()
                                        tab.webView.reload()
                                        renderSheet()
                                    }
                                }
                            })
                        }
                    }

                    bodyBox.addView(sectionHeader("Allowed 3rd-Party Domains (${allowedList.size})"))
                    if (allowedList.isEmpty()) {
                        bodyBox.addView(mutedHint("None observed yet."))
                    } else {
                        allowedList.forEach { d ->
                            bodyBox.addView(domainActionRow(
                                label = d,
                                sub = "Allowed",
                                actionLabel = "Blacklist",
                                actionColor = 0xFFEF4444.toInt(),
                                actionTextColor = Color.WHITE,
                            ) {
                                lifecycleScope.launch(Dispatchers.IO) {
                                    AdBlocker.addToBlacklist(app, d)
                                    syncEngineFromCache()
                                    withContext(Dispatchers.Main) {
                                        Toast.makeText(this@WebViewActivity, "Blacklisted $d", Toast.LENGTH_SHORT).show()
                                        updateToolbarUi()
                                        tab.webView.reload()
                                        renderSheet()
                                    }
                                }
                            })
                        }
                    }
                }
                1 -> {
                    val whites = eng?.manualWhitelisted?.toList().orEmpty().sorted()
                    bodyBox.addView(sectionHeader("Whitelisted Sites (${whites.size})"))
                    if (whites.isEmpty()) {
                        bodyBox.addView(mutedHint("No sites whitelisted. Add one above to unblock immediately."))
                    } else {
                        whites.forEach { d ->
                            bodyBox.addView(domainTwoActionRow(
                                label = d,
                                btn1 = "Blacklist" to 0xFFEF4444.toInt(),
                                onBtn1 = {
                                    lifecycleScope.launch(Dispatchers.IO) {
                                        AdBlocker.addToBlacklist(app, d)
                                        syncEngineFromCache()
                                        withContext(Dispatchers.Main) {
                                            updateToolbarUi()
                                            tab.webView.reload()
                                            renderSheet()
                                        }
                                    }
                                },
                                btn2 = "Remove" to 0xFF2B355B.toInt(),
                                onBtn2 = {
                                    lifecycleScope.launch(Dispatchers.IO) {
                                        AdBlocker.removeFromWhitelist(app, d)
                                        syncEngineFromCache()
                                        withContext(Dispatchers.Main) {
                                            updateToolbarUi()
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
                    val blacks = eng?.manualBlocked?.toList().orEmpty().sorted()
                    bodyBox.addView(sectionHeader("Blacklisted Sites (${blacks.size})"))
                    if (blacks.isEmpty()) {
                        bodyBox.addView(mutedHint("No manual blacklisted domains yet. Add one above to block everywhere."))
                    } else {
                        blacks.forEach { d ->
                            bodyBox.addView(domainTwoActionRow(
                                label = d,
                                btn1 = "Whitelist" to 0xFF22C55E.toInt(),
                                onBtn1 = {
                                    lifecycleScope.launch(Dispatchers.IO) {
                                        AdBlocker.addToWhitelist(app, d)
                                        syncEngineFromCache()
                                        withContext(Dispatchers.Main) {
                                            updateToolbarUi()
                                            tab.webView.reload()
                                            renderSheet()
                                        }
                                    }
                                },
                                btn2 = "Remove" to 0xFF2B355B.toInt(),
                                onBtn2 = {
                                    lifecycleScope.launch(Dispatchers.IO) {
                                        AdBlocker.removeFromBlacklist(app, d)
                                        syncEngineFromCache()
                                        withContext(Dispatchers.Main) {
                                            updateToolbarUi()
                                            tab.webView.reload()
                                            renderSheet()
                                        }
                                    }
                                },
                            ))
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
                        val tv = TextView(this).apply {
                            text = title
                            textSize = 14f
                            setTextColor(Color.WHITE)
                        }
                        val sw = Switch(this).apply {
                            isChecked = checked
                            setOnCheckedChangeListener { _, isChecked -> onChange(isChecked) }
                        }
                        r.addView(tv, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                        r.addView(sw)
                        return r
                    }
                    bodyBox.addView(toggleRow("Global uBlock AdBlocker", adEnabled) { on ->
                        adEnabled = on
                        lifecycleScope.launch(Dispatchers.IO) {
                            app.store.setAdEnabled(on)
                            AdBlocker.notifyChanged()
                            withContext(Dispatchers.Main) { tab.webView.reload() }
                        }
                    })
                    bodyBox.addView(toggleRow("Block cross-site popups", popupProtection) { on ->
                        popupProtection = on
                        lifecycleScope.launch(Dispatchers.IO) { app.store.setWebviewPopup(on) }
                    })
                    bodyBox.addView(toggleRow("Block cross-site redirects", redirectProtection) { on ->
                        redirectProtection = on
                        lifecycleScope.launch(Dispatchers.IO) { app.store.setWebviewRedirect(on) }
                    })
                    bodyBox.addView(domainActionRow(
                        label = "Element Picker",
                        sub = "Tap any ad element on page to hide it forever",
                        actionLabel = "Pick",
                        actionColor = 0xFF3D5AFE.toInt(),
                        actionTextColor = Color.WHITE,
                    ) {
                        dlg.dismiss()
                        enableElementBlocker()
                    })
                    bodyBox.addView(domainActionRow(
                        label = "Undo / Clear Element Blocks",
                        sub = "${blockedSelectors.size} custom element rule(s) active",
                        actionLabel = "Clear All",
                        actionColor = 0xFF2B355B.toInt(),
                        actionTextColor = Color.WHITE,
                    ) {
                        clearAllBlocks()
                        renderSheet()
                    })
                }
            }
        }

        tabTitles.forEachIndexed { idx, label ->
            val b = TextView(this).apply {
                text = label
                textSize = 12f
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
                setPadding(dp(10), dp(7), dp(10), dp(7))
                isClickable = true
                setOnClickListener {
                    activeSection = idx
                    renderSheet()
                }
            }
            tabButtons.add(b)
            tabBar.addView(
                b,
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                    if (idx > 0) leftMargin = dp(4)
                },
            )
        }
        root.addView(tabBar)

        addWhiteBtn.setOnClickListener {
            val raw = domainInput.text?.toString().orEmpty().ifBlank { currentPageHost(tab).orEmpty() }
            if (raw.isBlank()) return@setOnClickListener
            lifecycleScope.launch(Dispatchers.IO) {
                val added = AdBlocker.addToWhitelist(app, raw)
                syncEngineFromCache()
                withContext(Dispatchers.Main) {
                    if (added != null) {
                        domainInput.setText("")
                        Toast.makeText(this@WebViewActivity, "Whitelisted $added — active immediately", Toast.LENGTH_SHORT).show()
                        updateToolbarUi()
                        tab.webView.reload()
                        renderSheet()
                    }
                }
            }
        }

        addBlackBtn.setOnClickListener {
            val raw = domainInput.text?.toString().orEmpty()
            if (raw.isBlank()) {
                Toast.makeText(this, "Enter a domain to blacklist", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            lifecycleScope.launch(Dispatchers.IO) {
                val added = AdBlocker.addToBlacklist(app, raw)
                syncEngineFromCache()
                withContext(Dispatchers.Main) {
                    if (added != null) {
                        domainInput.setText("")
                        Toast.makeText(this@WebViewActivity, "Blacklisted $added — blocked immediately", Toast.LENGTH_SHORT).show()
                        updateToolbarUi()
                        tab.webView.reload()
                        renderSheet()
                    }
                }
            }
        }

        root.addView(
            bodyScroll,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(330)),
        )

        activeUblockRefresh = { if (dlg.isShowing) renderSheet() }
        dlg.setOnDismissListener { activeUblockRefresh = null }
        renderSheet()
        dlg.setContentView(root)
        dlg.show()
    }

    private fun syncEngineFromCache() {
        AdBlocker.currentEngineOrNull()?.let { eng ->
            adEngine = eng
            blockedDomains = eng.blockedDomains
            whitelistDomains = eng.whitelistDomains
        }
    }

    private fun sectionHeader(text: String): TextView = TextView(this).apply {
        this.text = text
        textSize = 12f
        typeface = Typeface.DEFAULT_BOLD
        setTextColor(0xFFF5C569.toInt())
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
        val wrap = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 0, 0, dp(6))
            addView(row)
        }
        return wrap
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
        val tv = TextView(this).apply {
            text = label
            textSize = 13f
            setTextColor(Color.WHITE)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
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
        row.addView(tv, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        row.addView(mkBtn(btn1, onBtn1), LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            leftMargin = dp(6)
        })
        row.addView(mkBtn(btn2, onBtn2), LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            leftMargin = dp(6)
        })
        val wrap = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 0, 0, dp(6))
            addView(row)
        }
        return wrap
    }

    // ---- Tab Switcher Sheet ----

    private fun openTabSwitcherSheet() {
        val dlg = BottomSheetDialog(this)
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
        val title = TextView(this).apply {
            text = "Tabs (${tabs.size})"
            textSize = 18f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
        }
        val newTabBtn = TextView(this).apply {
            text = "+ New Tab"
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.BLACK)
            background = pillBg(0xFFF5C569.toInt(), 0, 14)
            setPadding(dp(12), dp(7), dp(12), dp(7))
            isClickable = true
            setOnClickListener {
                dlg.dismiss()
                openNewTab("https://www.google.com", "Google", currentTab?.desktopMode ?: false)
            }
        }
        header.addView(title, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        header.addView(newTabBtn)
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
                    if (active) 0x88F5C569.toInt() else 0x22FFFFFF,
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
                text = t.title.ifBlank { t.url.ifBlank { "New Tab" } }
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
            list.addView(
                card,
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    bottomMargin = dp(8)
                },
            )
        }

        root.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(300)))
        dlg.setContentView(root)
        dlg.show()
    }

    // ---- Browser Menu ----

    private fun showMenu(anchor: View) {
        val tab = currentTab ?: return
        val menu = PopupMenu(this, anchor, Gravity.END)
        val curUrl = tab.url.ifBlank { startUrl }
        val isBookmarked = savedSites.any { it.url.equals(curUrl, ignoreCase = true) }

        menu.menu.add(0, 5, 1, "\u25B6 Extract / Play video")
        menu.menu.add(0, 20, 2, if (tab.desktopMode) "\u2714 Desktop site (ON)" else "Desktop site")
        menu.menu.add(0, 21, 3, if (isBookmarked) "\u2605 Remove from Webview sites" else "\u2606 Save to Webview sites")
        menu.menu.add(0, 22, 4, "\uD83D\uDD0D Find in page")
        menu.menu.add(0, 23, 5, "uBlock Shield (${tab.blockedCount.get()} blocked)")
        menu.menu.add(0, 24, 6, "Share / Copy URL")
        menu.menu.add(0, 6, 7, "Open in external browser")

        val blockedHost = tab.lastBlockedRedirectHost
        if (!blockedHost.isNullOrBlank()) {
            menu.menu.add(0, 11, 8, "\u2714 Allow redirect to $blockedHost")
        }
        val adHost = (tab.lastPopupHost?.takeIf { it.isNotBlank() }
            ?: tab.lastBlockedRedirectHost?.takeIf { it.isNotBlank() })
            ?.trim()?.trimEnd('.')?.lowercase(Locale.ROOT)
        val curHost = currentPageHost(tab)?.trim()?.trimEnd('.')?.lowercase(Locale.ROOT).orEmpty()
        if (!adHost.isNullOrBlank() && adHost != curHost) {
            menu.menu.add(0, 14, 9, "\u26D4 Blacklist $adHost")
        }
        if (curHost.isNotBlank()) {
            val siteOpen = adEngine?.isSiteWhitelisted(curHost) == true
            menu.menu.add(
                0, 13, 10,
                if (siteOpen) "\u2714 Whitelisted ($curHost) — tap to block ads"
                else "\u2298 Whitelist $curHost (allow ads)",
            )
        }
        menu.menu.add(0, 7, 11, "\u2298 Element blocker")
        menu.menu.add(0, 8, 12, "\u21A9 Undo last element block")
        menu.menu.add(0, 9, 13, "\u2715 Clear all element blocks")
        if (translateEnabled) menu.menu.add(0, 10, 14, "\u2716 Translation off")
        menu.menu.add(0, 12, 15, if (mouseMode) "\u2716 Mouse cursor off" else "\u2316 Mouse cursor on")
        if (isBrowserChromeEnabled()) {
            menu.menu.add(0, 25, 16, if (toolbarCollapsed) "Show browser bar" else "Fullscreen (hide bar)")
        }
        menu.menu.add(0, 4, 17, "\u2302 Go to app home")

        menu.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                4 -> {
                    HikariApp.instance.homeTabRequest.value += 1
                    finish()
                }
                5 -> openPrismVideoSheet()
                6 -> runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(curUrl))) }
                7 -> enableElementBlocker()
                8 -> undoLastBlock()
                9 -> clearAllBlocks()
                10 -> {
                    translateEnabled = false
                    val pid = providerId
                    if (pid != null) {
                        lifecycleScope.launch(Dispatchers.IO) {
                            runCatching { com.hikari.app.data.Translator.enable(pid, false) }
                        }
                    }
                    Toast.makeText(this, I18n.t("Translation off"), Toast.LENGTH_SHORT).show()
                }
                11 -> allowBlockedRedirect(tab)
                12 -> toggleMouse()
                13 -> toggleSiteAdblock(tab)
                14 -> blockAdSite(tab)
                20 -> {
                    tab.desktopMode = !tab.desktopMode
                    tab.webView.settings.userAgentString = effectiveUaForTab(tab)
                    tab.webView.reload()
                    Toast.makeText(
                        this,
                        if (tab.desktopMode) "Desktop mode ON" else "Mobile mode ON",
                        Toast.LENGTH_SHORT,
                    ).show()
                }
                21 -> {
                    val app = applicationContext as HikariApp
                    val siteName = tab.title.ifBlank { curHost.ifBlank { curUrl } }
                    lifecycleScope.launch(Dispatchers.IO) {
                        if (isBookmarked) {
                            runCatching { app.store.removeSite(curUrl) }
                        } else {
                            runCatching { app.store.addSite(Site(name = siteName, url = curUrl)) }
                        }
                        withContext(Dispatchers.Main) {
                            Toast.makeText(
                                this@WebViewActivity,
                                if (isBookmarked) "Removed from Webview sites" else "Saved to Webview sites",
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                    }
                }
                22 -> toggleFindBar(findBar?.visibility != View.VISIBLE)
                23 -> openUBlockSheet()
                24 -> {
                    val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    cm?.setPrimaryClip(ClipData.newPlainText("URL", curUrl))
                    Toast.makeText(this, "URL copied", Toast.LENGTH_SHORT).show()
                    runCatching {
                        startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, curUrl)
                        }, "Share URL"))
                    }
                }
                25 -> setToolbarCollapsed(!toolbarCollapsed)
            }
            true
        }
        menu.show()
    }

    // ---- Popup & Redirect Helpers ----

    private fun isPopupHostAllowed(host: String?): Boolean {
        if (host.isNullOrBlank()) return false
        val h = AdBlocker.normalizeDomain(host)
        if (popupAllowHosts.contains(h)) return true
        return popupAllowPrefs.getStringSet("hosts", emptySet()).orEmpty().contains(h)
    }

    private fun isPopupHostBlocked(host: String?): Boolean {
        if (host.isNullOrBlank()) return false
        return popupBlockHosts.contains(AdBlocker.normalizeDomain(host))
    }

    private fun rememberPopupHost(host: String) {
        val norm = AdBlocker.normalizeDomain(host)
        if (norm.isBlank()) return
        val allow = popupAllowPrefs.getStringSet("hosts", emptySet()).orEmpty().toMutableSet()
        if (allow.add(norm)) popupAllowPrefs.edit().putStringSet("hosts", allow).apply()
        popupAllowHosts = popupAllowHosts + norm
        popupBlockHosts = popupBlockHosts - norm
        lifecycleScope.launch(Dispatchers.IO) {
            val app = applicationContext as HikariApp
            runCatching {
                val cur = app.store.webviewPopupAllow().toMutableSet()
                if (cur.add(norm)) app.store.setWebviewPopupAllow(cur.toList())
                val blk = app.store.webviewPopupBlock().toMutableSet()
                if (blk.remove(norm)) app.store.setWebviewPopupBlock(blk.toList())
            }
        }
    }

    private fun rememberPopupBlocked(host: String) {
        val norm = AdBlocker.normalizeDomain(host)
        if (norm.isBlank()) return
        popupBlockHosts = popupBlockHosts + norm
        popupAllowHosts = popupAllowHosts - norm
        lifecycleScope.launch(Dispatchers.IO) {
            val app = applicationContext as HikariApp
            runCatching { AdBlocker.addToBlacklist(app, norm) }
        }
        val prefsAllow = popupAllowPrefs.getStringSet("hosts", emptySet()).orEmpty().toMutableSet()
        if (prefsAllow.remove(norm)) popupAllowPrefs.edit().putStringSet("hosts", prefsAllow).apply()
    }

    private fun rememberBlockedRedirect(tab: BrowserTab, url: String) {
        tab.lastBlockedRedirectUrl = url
        tab.lastBlockedRedirectHost = runCatching { URI(url).host?.lowercase(Locale.ROOT) }.getOrNull()
    }

    private fun blockedRedirectToast(url: Uri): String =
        "Blocked redirect to " + (url.host ?: "unknown") + " — tap Shield to allow"

    private fun showBlockedToast(tab: BrowserTab, msg: String) {
        if (tab.blockedToastShown) return
        tab.blockedToastShown = true
        verifyHandler.post { Toast.makeText(this, msg, Toast.LENGTH_SHORT).show() }
    }

    private fun askPopupPermission(tab: BrowserTab, url: String, host: String?, onAllow: (String) -> Unit) {
        runOnUiThread {
            if (isFinishing || isDestroyed) return@runOnUiThread
            val label = host ?: url
            val dlg = AlertDialog.Builder(this@WebViewActivity)
                .setTitle(I18n.t("Open this popup?"))
                .setMessage(I18n.t("This page tried to open a popup:") + "\n" + label)
                .create()
            dlg.setView(
                choiceBox(
                    I18n.t("Allow once") to { onAllow(url) },
                    (I18n.t("Always allow") + (if (!host.isNullOrBlank()) " $host" else "")) to {
                        if (!host.isNullOrBlank()) rememberPopupHost(host)
                        onAllow(url)
                    },
                    (I18n.t("Block always") + (if (!host.isNullOrBlank()) " $host" else "")) to {
                        if (!host.isNullOrBlank()) {
                            rememberPopupBlocked(host)
                            recordBlockedEvent(tab, url, host, "popup")
                        }
                    },
                    I18n.t("Cancel") to { },
                ) { dlg.dismiss() },
            )
            dlg.show()
        }
    }

    private fun askRedirectPermission(tab: BrowserTab, url: String, host: String?) {
        runOnUiThread {
            if (isFinishing || isDestroyed) return@runOnUiThread
            if (!choiceDue(url)) return@runOnUiThread
            rememberBlockedRedirect(tab, url)
            val label = host ?: url
            val dlg = AlertDialog.Builder(this@WebViewActivity)
                .setTitle(I18n.t("Open this link?"))
                .setMessage(I18n.t("This page tried to open a link:") + "\n" + label)
                .create()
            dlg.setView(
                choiceBox(
                    I18n.t("Allow once") to { runCatching { tab.webView.loadUrl(url) } },
                    (I18n.t("Always allow") + (if (!host.isNullOrBlank()) " $host" else "")) to {
                        allowRedirectTo(tab, url, host)
                    },
                    (I18n.t("Block always") + (if (!host.isNullOrBlank()) " $host" else "")) to {
                        if (!host.isNullOrBlank()) blockHostForever(tab, host)
                    },
                    I18n.t("Cancel") to { },
                ) { dlg.dismiss() },
            )
            dlg.show()
        }
    }

    private fun choiceBox(vararg options: Pair<String, () -> Unit>, onPick: () -> Unit): LinearLayout {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val pad = dp(16)
            setPadding(pad, dp(4), pad, pad)
        }
        for ((text, action) in options) {
            box.addView(
                Button(this).apply {
                    this.text = text
                    setOnClickListener { onPick(); action() }
                },
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                ),
            )
        }
        return box
    }

    private fun allowRedirectTo(tab: BrowserTab, url: String, host: String?) {
        val entry = host?.takeIf { it.isNotBlank() } ?: return
        lifecycleScope.launch(Dispatchers.IO) {
            val app = applicationContext as HikariApp
            val current = runCatching { app.store.webviewRedirectAllow() }.getOrDefault(emptyList())
            val next = (current + entry).distinct()
            runCatching { app.store.setWebviewRedirectAllow(next) }
            withContext(Dispatchers.Main) {
                allowedRedirectHosts = allowedRedirectHosts + entry
                Toast.makeText(this@WebViewActivity, "Allowed redirect to $entry", Toast.LENGTH_SHORT).show()
                runCatching { tab.webView.loadUrl(url) }
            }
        }
    }

    private fun blockHostForever(tab: BrowserTab, host: String) {
        lifecycleScope.launch(Dispatchers.IO) {
            val app = applicationContext as HikariApp
            val norm = AdBlocker.addToBlacklist(app, host) ?: return@launch
            popupBlockHosts = popupBlockHosts + norm
            popupAllowHosts = popupAllowHosts - norm
            withContext(Dispatchers.Main) {
                Toast.makeText(
                    this@WebViewActivity,
                    "Blacklisted $norm — blocked immediately.",
                    Toast.LENGTH_SHORT,
                ).show()
                runCatching { tab.webView.reload() }
            }
        }
    }

    private fun allowBlockedRedirect(tab: BrowserTab) {
        val url = tab.lastBlockedRedirectUrl ?: return
        val entry = tab.lastBlockedRedirectHost?.takeIf { it.isNotBlank() } ?: return
        tab.lastBlockedRedirectUrl = null
        tab.lastBlockedRedirectHost = null
        allowRedirectTo(tab, url, entry)
    }

    private fun blockAdSite(tab: BrowserTab) {
        val host = (tab.lastPopupHost?.takeIf { it.isNotBlank() }
            ?: tab.lastBlockedRedirectHost?.takeIf { it.isNotBlank() })
            ?.trim()?.trimEnd('.')?.lowercase(Locale.ROOT) ?: return
        blockHostForever(tab, host)
    }

    private fun toggleSiteAdblock(tab: BrowserTab) {
        val host = currentPageHost(tab)?.trim()?.trimEnd('.')?.lowercase(Locale.ROOT) ?: return
        lifecycleScope.launch(Dispatchers.IO) {
            val app = applicationContext as HikariApp
            val nowWhitelisted = AdBlocker.toggleSiteWhitelist(app, host)
            withContext(Dispatchers.Main) {
                Toast.makeText(
                    this@WebViewActivity,
                    if (nowWhitelisted) "Whitelisted $host — ads & popups allowed" else "Blocking ads on $host",
                    Toast.LENGTH_SHORT,
                ).show()
                tab.webView.reload()
            }
        }
    }

    // ---- TV Mouse Cursor ----

    private fun toggleMouse() {
        mouseMode = !mouseMode
        MouseMode.enabled = mouseMode
        if (mouseMode) {
            showCursor(center = true)
            Toast.makeText(this, I18n.t("Mouse on — arrows move the ring, OK taps the page"), Toast.LENGTH_SHORT).show()
        } else {
            hideCursor()
        }
    }

    private fun cursorStep(): Int = dp(44)

    private fun showCursor(center: Boolean) {
        val frame = contentFrame ?: return
        hideCursor()
        val ring = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setStroke(dp(3), 0xFFFF5252.toInt())
            setColor(Color.TRANSPARENT)
        }
        val size = dp(52)
        val v = View(this).apply { background = ring }
        if (center) {
            cursorX = (frame.width / 2f).takeIf { it > 0 } ?: dp(400).toFloat()
            cursorY = (frame.height / 3f).takeIf { it > 0 } ?: dp(400).toFloat()
        }
        cursorX = cursorX.coerceIn(0f, (frame.width - size).coerceAtLeast(0).toFloat())
        cursorY = cursorY.coerceIn(0f, (frame.height - size).coerceAtLeast(0).toFloat())
        frame.addView(
            v,
            FrameLayout.LayoutParams(size, size).apply {
                leftMargin = cursorX.toInt()
                topMargin = cursorY.toInt()
            },
        )
        cursorView = v
    }

    private fun hideCursor() {
        cursorView?.let { runCatching { contentFrame?.removeView(it) } }
        cursorView = null
    }

    private fun moveCursor(dx: Int, dy: Int) {
        val frame = contentFrame ?: return
        val v = cursorView ?: run { showCursor(center = true); return }
        val size = dp(52)
        cursorX = (cursorX + dx * cursorStep()).coerceIn(0f, (frame.width - size).coerceAtLeast(0).toFloat())
        cursorY = (cursorY + dy * cursorStep()).coerceIn(0f, (frame.height - size).coerceAtLeast(0).toFloat())
        (v.layoutParams as? FrameLayout.LayoutParams)?.let { lp ->
            lp.leftMargin = cursorX.toInt()
            lp.topMargin = cursorY.toInt()
            v.layoutParams = lp
        }
    }

    private fun tapCursor() {
        if (cursorView == null) return
        val wv = webView ?: return
        val size = dp(52) / 2f
        val x = cursorX + size
        val y = cursorY + size
        val down = android.os.SystemClock.uptimeMillis()
        val downEv = MotionEvent.obtain(down, down, MotionEvent.ACTION_DOWN, x, y, 0)
        val upEv = MotionEvent.obtain(down, down + 90, MotionEvent.ACTION_UP, x, y, 0)
        runCatching { wv.dispatchTouchEvent(downEv) }
        runCatching { wv.dispatchTouchEvent(upEv) }
        downEv.recycle()
        upEv.recycle()
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (mouseMode && event.action == KeyEvent.ACTION_DOWN) {
            when (event.keyCode) {
                KeyEvent.KEYCODE_DPAD_UP -> { moveCursor(0, -1); return true }
                KeyEvent.KEYCODE_DPAD_DOWN -> { moveCursor(0, 1); return true }
                KeyEvent.KEYCODE_DPAD_LEFT -> { moveCursor(-1, 0); return true }
                KeyEvent.KEYCODE_DPAD_RIGHT -> { moveCursor(1, 0); return true }
                KeyEvent.KEYCODE_DPAD_CENTER,
                KeyEvent.KEYCODE_ENTER,
                KeyEvent.KEYCODE_NUMPAD_ENTER -> { tapCursor(); return true }
            }
        }
        return super.dispatchKeyEvent(event)
    }

    // ---- Element Blocker ----

    private fun enableElementBlocker() {
        val wv = webView ?: return
        wv.evaluateJavascript(
            "(window.__hikariBlockerToggle?window.__hikariBlockerToggle():null);" +
                "(window.__hikariBlockerActive?'true':'false')",
        ) { res ->
            val active = res?.trim()?.trim('"') == "true"
            Toast.makeText(
                this@WebViewActivity,
                if (active) I18n.t("Blocker ON — tap an element to select it, tap it again to block")
                else I18n.t("Element blocker OFF"),
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

    private fun undoLastBlock() {
        lifecycleScope.launch(Dispatchers.IO) {
            val sel = runCatching { (applicationContext as HikariApp).store.removeLastElementBlock() }.getOrNull()
            withContext(Dispatchers.Main) {
                if (sel == null) {
                    Toast.makeText(this@WebViewActivity, I18n.t("Nothing to undo"), Toast.LENGTH_SHORT).show()
                } else {
                    blockedSelectors.remove(sel)
                    (applicationContext as HikariApp).elementBlocks = blockedSelectors.toList()
                    webView?.evaluateJavascript(
                        "window.__hikariRestoreSelector?window.__hikariRestoreSelector(${jsString(sel)}):null",
                        null,
                    )
                    Toast.makeText(this@WebViewActivity, I18n.t("Last block reverted"), Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun clearAllBlocks() {
        lifecycleScope.launch(Dispatchers.IO) {
            runCatching { (applicationContext as HikariApp).store.clearElementBlocks() }
            withContext(Dispatchers.Main) {
                blockedSelectors.clear()
                (applicationContext as HikariApp).elementBlocks = emptyList()
                webView?.evaluateJavascript("window.__hikariRestoreAll?window.__hikariRestoreAll():null", null)
                Toast.makeText(this@WebViewActivity, I18n.t("All element blocks cleared"), Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun injectElementBlocker(view: WebView?) {
        if (view == null || autoCloseWhenCloudflarePassed) return
        val host = currentPageHost()
        if (adEnabled && adEngine?.isSiteWhitelisted(host) == true) return
        view.evaluateJavascript(ELEMENT_BLOCK_JS, null)
        val arr = JSONArray().apply { blockedSelectors.forEach { put(it) } }
        view.evaluateJavascript(
            "window.__hikariBlocks=$arr;window.__hikariHideAll&&window.__hikariHideAll();",
            null,
        )
    }

    // ---- Cloudflare / Addon / Misc ----

    private fun isCloudflareInfra(url: String?): Boolean {
        if (url == null) return false
        if (url.contains("/cdn-cgi/")) return true
        val host = runCatching { URI(url).host?.lowercase(Locale.ROOT) }.getOrNull() ?: return false
        return host == "challenges.cloudflare.com" || host.endsWith(".challenges.cloudflare.com") ||
            host == "cloudflare.com" || host.endsWith(".cloudflare.com") ||
            host == "cloudflareinsights.com" || host.endsWith(".cloudflareinsights.com")
    }

    private fun isVerifyAllowed(url: String?): Boolean {
        if (url == null) return false
        val host = runCatching { URI(url).host?.lowercase(Locale.ROOT) }.getOrNull() ?: return false
        if (isRedirectAllowed(url)) return true
        val orig = runCatching { URI(startUrl).host?.lowercase(Locale.ROOT) }.getOrNull() ?: return true
        if (host == orig) return true
        return host == "challenges.cloudflare.com" || host.endsWith(".challenges.cloudflare.com") ||
            host == "cloudflare.com" || host.endsWith(".cloudflare.com") ||
            host == "cloudflareinsights.com" || host.endsWith(".cloudflareinsights.com")
    }

    private fun addonInstallUrl(raw: String): String? {
        val url = raw.trim()
        if (url.isEmpty()) return null
        val lower = url.lowercase(Locale.ROOT)
        if (lower.startsWith("stremio://")) {
            val rest = url.substring("stremio://".length)
            val decoded = runCatching { URLDecoder.decode(rest, "UTF-8") }.getOrDefault(rest)
            val absolute = if (decoded.startsWith("http://") || decoded.startsWith("https://")) decoded
            else "https://$decoded"
            return manifestUrlOf(absolute)
        }
        if ((lower.startsWith("http://") || lower.startsWith("https://")) &&
            lower.substringBefore('?').endsWith("/manifest.json")
        ) {
            return url
        }
        return null
    }

    private fun manifestUrlOf(url: String): String =
        if (url.substringBefore('?').endsWith("/manifest.json")) url
        else url.substringBefore('?').trimEnd('/') + "/manifest.json"

    private fun finishWithManifest(url: String) {
        Logs.log("WebView", "addon config page returned $url")
        setResult(RESULT_OK, Intent().putExtra("manifestUrl", url))
        finish()
    }

    private fun pollCloudflarePass() {
        verifyHandler.removeCallbacksAndMessages(null)
        val r = object : Runnable {
            override fun run() {
                if (!autoCloseWhenCloudflarePassed || verifyDone) return
                val v = webView ?: return
                v.evaluateJavascript(
                    "(function(){" +
                        "var t=(document.title||'').toLowerCase();" +
                        "var h=location.href.toLowerCase();" +
                        "var b=document.body?document.body.innerText.slice(0,3000).toLowerCase():'';" +
                        "var chal=(t.indexOf('just a moment')>=0||t.indexOf('attention required')>=0||" +
                        "h.indexOf('cdn-cgi/challenge')>=0||h.indexOf('challenge-platform')>=0||" +
                        "b.indexOf('verify you are human')>=0||b.indexOf('performing security verification')>=0||" +
                        "b.indexOf('checking your browser')>=0||b.indexOf('cf-chl')>=0||b.indexOf('turnstile')>=0);" +
                        "var block=(t.indexOf('you have been blocked')>=0||t.indexOf('access denied')>=0||" +
                        "h.indexOf('cf-error')>=0||b.indexOf('you have been blocked')>=0||" +
                        "b.indexOf('access denied')>=0||b.indexOf('request blocked')>=0||b.indexOf('cf-error-details')>=0);" +
                        "return chal?1:(block?2:0);" +
                        "})();",
                ) { res ->
                    when (res?.trim()?.trim('"')) {
                        "1" -> {
                            challengeSeen = true
                            cfBlockedCount = 0
                            noChallengePolls = 0
                        }
                        "2" -> {
                            cfBlockedCount++
                            noChallengePolls = 0
                            if (cfBlockedCount >= 3) {
                                verifyDone = true
                                finish()
                            }
                        }
                        else -> if (challengeSeen) {
                            verifyDone = true
                            finish()
                        } else {
                            noChallengePolls++
                            if (noChallengePolls >= VERIFY_NO_CHALLENGE_POLLS) {
                                verifyDone = true
                                finish()
                            }
                        }
                    }
                    if (!verifyDone && autoCloseWhenCloudflarePassed) {
                        verifyHandler.postDelayed(this, 1200)
                    }
                }
            }
        }
        verifyHandler.postDelayed(r, 1200)
    }

    private fun hideCustomView() {
        customView?.let { v -> rootView.removeView(v) }
        customView = null
        customViewCallback?.let { runCatching { it.onCustomViewHidden() } }
        customViewCallback = null
        if (isBrowserChromeEnabled()) {
            topBar?.visibility = if (toolbarCollapsed) View.GONE else View.VISIBLE
            expandPill?.visibility = if (toolbarCollapsed) View.VISIBLE else View.GONE
        }
        updateVideoChip()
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
        } else {
            cb.onReceiveValue(null)
        }
    }

    override fun onResume() {
        super.onResume()
        hideSystemBars()
        tabs.forEach { t ->
            runCatching { t.webView.onResume() }
            runCatching { t.popupChild?.onResume() }
        }
    }

    override fun onPause() {
        super.onPause()
        runCatching { CookieManager.getInstance().flush() }
        tabs.forEach { t ->
            runCatching { t.webView.onPause() }
            runCatching { t.popupChild?.onPause() }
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
        super.finish()
    }

    override fun onDestroy() {
        verifyHandler.removeCallbacksAndMessages(null)
        scanHandler.removeCallbacksAndMessages(null)
        runCatching { CookieManager.getInstance().flush() }
        tabs.forEach { t ->
            runCatching { t.popupChild?.destroy() }
            t.popupChild = null
            runCatching { t.webView.destroy() }
        }
        tabs.clear()
        CloudflareVerifier.onVerifyViewClosed(verifyHost)
        super.onDestroy()
    }

    private fun extractUrls(jsonArrayLiteral: String?): List<String> {
        val t = jsonArrayLiteral?.trim().orEmpty()
        val start = t.indexOf('[')
        val end = t.lastIndexOf(']')
        if (start < 0 || end <= start) return emptyList()
        return runCatching {
            val arr = JSONArray(t.substring(start, end + 1))
            (0 until arr.length()).mapNotNull { arr.optString(it).ifBlank { null } }
        }.getOrDefault(emptyList())
    }

    private fun urlHost(u: String): String = runCatching {
        URI(u).host ?: u.take(48)
    }.getOrDefault(u.take(48))

    private fun jsString(s: String): String =
        "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n") + "\""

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

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    // ---- JS Bridge ----

    private inner class HikariJsBridge(private val tab: BrowserTab) {
        private inline fun <T> safe(tag: String, block: () -> T): T? =
            runCatching { block() }.onFailure {
                android.util.Log.w("HikariBridge", "$tag failed", it)
            }.getOrNull()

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
                val kind = PrismMediaExtractor.classifyMedia(u, mime, "media")
                    ?: PrismMediaExtractor.MediaKind.VIDEO
                if (kind == PrismMediaExtractor.MediaKind.SEGMENT) return@safe
                val headers = buildHeadersFromRequest(u, frameUrl, extraHdrs, effectiveUaForTab(tab))
                if (kind == PrismMediaExtractor.MediaKind.SUBTITLE) {
                    addSubtitleToTab(tab, u, "Sub", headers)
                    return@safe
                }
                val item = PrismMediaExtractor.MediaItem(
                    key = PrismMediaExtractor.mediaKey(u),
                    url = u,
                    kind = kind,
                    mime = mime,
                    size = size,
                    quality = PrismMediaExtractor.qualityFromUrl(u),
                    headers = headers,
                    name = PrismMediaExtractor.mediaName(u, kind),
                    frameUrl = frameUrl,
                )
                if (kind == PrismMediaExtractor.MediaKind.HLS ||
                    kind == PrismMediaExtractor.MediaKind.DASH ||
                    mime?.lowercase(Locale.ROOT)?.startsWith("video/") == true ||
                    mime?.lowercase(Locale.ROOT)?.startsWith("audio/") == true
                ) {
                    addMediaToTab(tab, item)
                } else {
                    enqueuePrismProbe(tab, u, headers, kind)
                }
            }
        }

        @android.webkit.JavascriptInterface
        fun onPrismSubtitle(url: String, lang: String) {
            safe("onPrismSubtitle") {
                if (autoCloseWhenCloudflarePassed || addonConfig) return@safe
                if (!url.startsWith("http", true)) return@safe
                val headers = buildHeadersFromRequest(url, tab.url, null, effectiveUaForTab(tab))
                addSubtitleToTab(tab, url, lang, headers)
            }
        }

        @android.webkit.JavascriptInterface
        fun onPrismIframe(iframeUrl: String) {
            safe("onPrismIframe") {
                if (autoCloseWhenCloudflarePassed || addonConfig) return@safe
                if (!iframeUrl.startsWith("http", true)) return@safe
                val pageHost = currentPageHost(tab)
                if (PrismMediaExtractor.looksLikeAdMedia(iframeUrl, pageHost)) return@safe
                if (adEnabled && adEngine?.isSiteWhitelisted(pageHost) != true) {
                    val fHost = runCatching { URI(iframeUrl).host.orEmpty() }.getOrDefault("")
                    if (fHost.isNotEmpty() && adEngine?.evaluate(
                            iframeUrl, fHost, pageHost, "subdocument", false, false, false,
                        )?.action == AdBlocker.Action.BLOCK
                    ) return@safe
                }
                if (!tab.probedIframes.add(iframeUrl)) return@safe
                lifecycleScope.launch(Dispatchers.IO) {
                    val headers = buildHeadersFromRequest(iframeUrl, tab.url, null, effectiveUaForTab(tab))
                    val html = runCatching { Http.getStringQuiet(iframeUrl, headers) }.getOrNull() ?: return@launch
                    val bundle = PrismMediaExtractor.extractFromHtml(html, iframeUrl, tab.url)
                    bundle.subtitles.forEach { addSubtitleToTab(tab, it.url, it.lang, it.headers) }
                    for (m in bundle.items) addMediaToTab(tab, m)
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
        fun stuckVideo(url: String) {
            safe("stuckVideo") {
                if (autoCloseWhenCloudflarePassed || addonConfig) return@safe
                if (tab.autoLaunched || url.isBlank()) return@safe
                tab.autoLaunched = true
                val kind = PrismMediaExtractor.classifyMedia(url, null, "media")
                    ?: PrismMediaExtractor.MediaKind.VIDEO
                val headers = buildHeadersFromRequest(url, tab.url, null, effectiveUaForTab(tab))
                val item = PrismMediaExtractor.MediaItem(
                    key = PrismMediaExtractor.mediaKey(url),
                    url = url,
                    kind = kind,
                    quality = PrismMediaExtractor.qualityFromUrl(url),
                    headers = headers,
                    name = PrismMediaExtractor.mediaName(url, kind),
                    frameUrl = tab.url,
                )
                addMediaToTab(tab, item)
                runOnUiThread {
                    if (tab === currentTab) {
                        launchPlayerWithItems(item, tab.mediaList, tab.subtitles.values.toList())
                    }
                }
            }
        }

        @android.webkit.JavascriptInterface
        fun blockElement(selector: String) {
            safe("blockElement") {
                if (selector.isBlank()) return@safe
                runOnUiThread {
                    blockedSelectors.add(selector)
                    (applicationContext as HikariApp).elementBlocks = blockedSelectors.toList()
                    Toast.makeText(this@WebViewActivity, I18n.t("Element blocked"), Toast.LENGTH_SHORT).show()
                    lifecycleScope.launch(Dispatchers.IO) {
                        runCatching { (applicationContext as HikariApp).store.addElementBlock(selector) }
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
                    runOnUiThread { runCatching { tab.webView.evaluateJavascript(js, null) } }
                }
            }
        }
    }

    companion object {
        private const val FILE_CHOOSER_REQUEST = 4001
        private const val VERIFY_NO_CHALLENGE_POLLS = 12
        private const val MAX_RENDER_RESTARTS = 1

        /**
         * Injected at document-start and document-end when the current site is
         * not whitelisted: blocks window.open popunders, synthetic _blank clicks,
         * invisible click-hijack overlays over video players, and ad containers.
         */
        private val UBLOCK_SHIELD_JS = """
            (function(){
              if(window.__hikariShieldInit)return;
              window.__hikariShieldInit=true;
              var AD_RE=/popads|popcash|popunder|adsterra|propeller|exoclick|trafficjunky|juicyads|hilltopads|clickadu|monetag|twinrdengine|onclicka|galaksion|richads|evadav|admaven|tsyndicate|realsrv|adtng|doubleclick|googlesyndication|adnxs|mgid|out\.php\?|\/pop|\/ads\//i;
              function notifyBlocked(u){
                try{if(window.HikariBridge&&window.HikariBridge.onPopupBlocked)window.HikariBridge.onPopupBlocked(String(u||''));}catch(e){}
              }
              try{
                var origOpen=window.open;
                window.open=function(url,target,feats){
                  if(window.__hikariShieldDisabled)return origOpen.apply(this,arguments);
                  var u=String(url||'');
                  if(!u||u==='about:blank'||AD_RE.test(u)){
                    notifyBlocked(u||location.href);
                    return null;
                  }
                  try{
                    var videos=document.querySelectorAll('video');
                    for(var i=0;i<videos.length;i++){
                      if(!videos[i].paused&&!videos[i].ended){
                        notifyBlocked(u);
                        return null;
                      }
                    }
                  }catch(e){}
                  try{
                    var dest=new URL(u,location.href);
                    if(dest.hostname!==location.hostname&&!dest.hostname.endsWith('.'+location.hostname)){
                      notifyBlocked(u);
                      return null;
                    }
                  }catch(e){
                    notifyBlocked(u);
                    return null;
                  }
                  return origOpen.apply(this,arguments);
                };
              }catch(e){}
              try{
                var origAnchorClick=HTMLAnchorElement.prototype.click;
                HTMLAnchorElement.prototype.click=function(){
                  if(!window.__hikariShieldDisabled){
                    var h=this.href||'';
                    if((this.target==='_blank'||AD_RE.test(h))&&(!h||AD_RE.test(h))){
                      notifyBlocked(h);
                      return;
                    }
                  }
                  return origAnchorClick.apply(this,arguments);
                };
              }catch(e){}
              function hasVideo(e){
                try{
                  if(!e)return false;
                  if(e.tagName==='VIDEO')return true;
                  if(e.closest&&e.closest('video'))return true;
                  if(e.querySelector&&e.querySelector('video'))return true;
                }catch(x){}
                return false;
              }
              function stripOverlays(){
                if(window.__hikariShieldDisabled)return;
                try{
                  var vw=window.innerWidth||0,vh=window.innerHeight||0;
                  if(vw<=0||vh<=0)return;
                  var els=document.querySelectorAll('div,a,span,section,aside');
                  for(var i=0;i<els.length;i++){
                    var e=els[i];
                    if(!e||!e.parentNode||hasVideo(e))continue;
                    var cs=getComputedStyle(e);
                    if(cs.position!=='fixed'&&cs.position!=='absolute')continue;
                    var zi=parseInt(cs.zIndex||'0',10)||0;
                    if(zi<50&&e.tagName!=='A')continue;
                    var r=e.getBoundingClientRect();
                    if(r.width<vw*0.4||r.height<vh*0.35)continue;
                    var op=parseFloat(cs.opacity||'1');
                    var bg=cs.backgroundColor||'';
                    var transparent=(op<0.06||bg==='transparent'||bg==='rgba(0, 0, 0, 0)');
                    var txt=(e.innerText||'').trim();
                    if((transparent&&txt.length<4)||(e.tagName==='A'&&AD_RE.test(e.href||''))){
                      e.style.setProperty('display','none','important');
                      e.style.setProperty('pointer-events','none','important');
                    }
                  }
                }catch(x){}
              }
              var BAIT=/\b\d+\s*messages?\s*from\b|message from\s*:\s*\w+|loved your joke|let'?s chat|chat (with )?me|hot singles|meet (hot |lonely |local )?(singles|girls|women)|verify you are (human|18|over 18)|you'?ve won|claim your (prize|reward)|close ad/i;
              function cleanBait(){
                if(window.__hikariShieldDisabled)return;
                try{
                  var vw=window.innerWidth||0,vh=window.innerHeight||0;
                  var els=document.querySelectorAll('div,section,aside,dialog');
                  for(var i=0;i<els.length;i++){
                    var e=els[i];
                    if(!e||!e.parentNode||hasVideo(e))continue;
                    var cs=getComputedStyle(e);
                    if(cs.position!=='fixed'&&cs.position!=='absolute'&&cs.position!=='sticky')continue;
                    var r=e.getBoundingClientRect();
                    if(vw<=0||vh<=0||r.width<160||r.height<80)continue;
                    if(r.width>vw*0.95&&r.height>vh*0.95)continue;
                    var t=(e.innerText||e.textContent||'').replace(/\s+/g,' ').trim();
                    if(t.length>=4&&t.length<=600&&BAIT.test(t)){
                      e.style.setProperty('display','none','important');
                      e.style.setProperty('pointer-events','none','important');
                    }
                  }
                }catch(x){}
              }
              function runAll(){stripOverlays();cleanBait();}
              if(document.readyState==='loading')document.addEventListener('DOMContentLoaded',runAll);
              else runAll();
              setInterval(runAll,1500);
              try{new MutationObserver(runAll).observe(document.documentElement,{childList:true,subtree:true});}catch(e){}
            })();
        """.trimIndent()

        private val PROMO_CLEAN_JS = """
            (function(){
              if(window.__hikariPromoClean)return;
              window.__hikariPromoClean=true;
              var SEL=[
                '[class*="donate"]','[id*="donate"]','[class*="donation"]','[id*="donation"]',
                '[class*="buymeacoffee"]','[id*="buymeacoffee"]','[class*="ko-fi"]','[id*="ko-fi"]',
                '[class*="kofi"]','[id*="kofi"]','[class*="patreon"]','[id*="patreon"]',
                '[class*="paypal"]','[id*="paypal"]','[class*="sponsor"]','[id*="sponsor"]',
                '[class*="funding"]','[id*="funding"]','[class*="fundrais"]','[id*="fundrais"]',
                '[class*="support-us"]','[class*="supportus"]','[class*="tip-jar"]','[class*="tipjar"]',
                '[class*="support-banner"]','[id*="support-banner"]','[class*="promo-card"]',
                'a[href*="ko-fi."]','a[href*="kofi."]','a[href*="buymeacoffee"]','a[href*="patreon."]',
                'a[href*="paypal."]','a[href*="opencollective"]','a[href*="liberapay"]',
                'a[href*="trakteer"]','a[href*="saweria."]','a[href*="sociabuzz"]','a[href*="donationalerts"]',
                'a[href*="github.com/sponsors"]','a[href*="gofundme"]','a[href*="kickstarter"]'
              ];
              var PROMO=/buy me a coffee|ko-?fi[.]?com|buymeacoffee|become a patron|become a sponsor|support (us|me|this|our) (on|via|through)|watch an ad to support|send extra love|make a donation|donate (now|today|to us|to this)|goal (achieved|completed)|supporters made this happen|sponsor (this|our) (repo|project|channel|extension)|fund (this|our) (repo|project|extension)|not affiliated with the cloudstream app|help (us )?keep [\w'\u2019 .-]{1,28}?(alive|free|running|online)|keep [\w'\u2019 .-]{1,28}?alive|keep it alive|zero support|extensions? die|no ads,? no (subscription|ads)|goal missed|monthly (goal|target)|active repo maintenance|maintain(ing)? \d+\+? (providers|repos|extensions)|can'?t donate|supporters? (this month|so far)|unlock (premium|ad-?free)|\$\s?\d{1,6}([,.]\d{3})?\s*\/\s*\$\s?\d{1,6}([,.]\d{3})?/i;
              var DISMISS=/^(maybe later|not now|no thanks|no, thanks|later|maybe next time|remind me later|skip|close|dismiss|\u2715|\u00d7|x)$/i;
              var lastDismiss=0;
              var MONEY=/ko-?fi[.]|buymeacoffee|patreon[.]com|paypal[.]|github[.]com\/sponsors|opencollective|liberapay|trakteer|saweria[.]|sociabuzz|donationalerts|gofundme|kickstarter|cash[.]app|venmo[.]com/i;
              function hide(e){
                try{
                  if(!e||!e.parentNode)return;
                  if(e.closest('video')||e.querySelector('video'))return;
                  e.style.setProperty('display','none','important');
                }catch(x){}
              }
              function clean(){
                var i,j,els;
                for(i=0;i<SEL.length;i++){
                  try{
                    els=document.querySelectorAll(SEL[i]);
                    for(j=0;j<els.length;j++)hide(els[j]);
                  }catch(x){}
                }
                try{
                  els=document.querySelectorAll('a,button,[role="button"]');
                  for(i=0;i<els.length;i++){
                    var a=els[i];
                    if(!a||!a.parentNode)continue;
                    var href=a.getAttribute('href')||a.getAttribute('data-url')||'';
                    if(!PROMO.test(a.textContent||'')&&!MONEY.test(href))continue;
                    hide(a);
                    var box=a.parentNode,up=0;
                    while(box&&up<6){
                      up++;
                      var t=(box.textContent||'').replace(/\s+/g,' ').trim();
                      if(t.length>0&&t.length<900&&PROMO.test(t)){hide(box);}
                      box=box.parentNode;
                    }
                  }
                }catch(x){}
                try{
                  els=document.querySelectorAll('div,section,aside,article,main,dialog');
                  var vw=window.innerWidth||0,vh=window.innerHeight||0;
                  for(i=0;i<els.length;i++){
                    var o=els[i];
                    if(!o||!o.parentNode)continue;
                    if(o.getAttribute('data-hikari-promo')==='1')continue;
                    if(o.closest('video')||o.querySelector('video'))continue;
                    var cs=getComputedStyle(o);
                    if(cs.position!=='fixed'&&cs.position!=='absolute')continue;
                    var r=o.getBoundingClientRect();
                    if(vw<=0||vh<=0)break;
                    if(r.width<vw*0.45||r.height<vh*0.35)continue;
                    var text=(o.textContent||'').replace(/\s+/g,' ').trim();
                    if(text.length===0||text.length>2500)continue;
                    if(!PROMO.test(text))continue;
                    o.setAttribute('data-hikari-promo','1');
                    var now=Date.now();
                    if(now-lastDismiss>1500){
                      var ctrls=o.querySelectorAll('button,a,[role="button"],span,div');
                      for(j=0;j<ctrls.length;j++){
                        var c=ctrls[j];
                        var ct=(c.textContent||'').replace(/\s+/g,' ').trim();
                        if(ct.length===0||ct.length>24)continue;
                        if(!DISMISS.test(ct))continue;
                        if(c.querySelector('button,a'))continue;
                        lastDismiss=now;
                        try{c.click();}catch(x){}
                        break;
                      }
                    }
                    hide(o);
                  }
                }catch(x){}
              }
              clean();
              var pending=false;
              function later(){
                if(pending)return;
                pending=true;
                setTimeout(function(){pending=false;clean();},400);
              }
              try{
                new MutationObserver(later).observe(document.documentElement,{childList:true,subtree:true});
              }catch(x){}
            })();
        """.trimIndent()

        private val VIDEO_POLYFILL_JS = """
            (function(){
              if(window.__hikariHlsInit)return;
              window.__hikariHlsInit=true;
              function attach(v){
                try{
                  v.setAttribute('playsinline','');
                  v.setAttribute('webkit-playsinline','');
                  if(v.__hikariHlsAttached)return;
                  var src=v.currentSrc||v.src||(v.querySelector('source')&&v.querySelector('source').src)||(v.getAttribute('data-src')||'');
                  if(!src||src.indexOf('.m3u8')<0)return;
                  if(src.indexOf('blob:')===0)return;
                  if(v.canPlayType('application/vnd.apple.mpegurl'))return;
                  if(!window.Hls||!window.Hls.isSupported())return;
                  var hls=new window.Hls({enableWorker:true,lowLatencyMode:true});
                  hls.loadSource(src);
                  hls.attachMedia(v);
                  v.__hikariHlsAttached=hls;
                }catch(e){}
              }
              function scan(){
                try{
                  var vs=document.querySelectorAll('video');
                  for(var i=0;i<vs.length;i++)attach(vs[i]);
                  var ss=document.querySelectorAll('video source');
                  for(var i=0;i<ss.length;i++){
                    var s=ss[i];
                    if(s.src&&s.src.indexOf('.m3u8')>=0&&s.parentElement)attach(s.parentElement);
                  }
                }catch(e){}
              }
              function boot(){
                scan();
                setInterval(scan,2000);
                try{
                  new MutationObserver(scan).observe(document.body||document.documentElement,{childList:true,subtree:true});
                }catch(e){}
              }
              if(window.Hls){boot();}
              else{
                var tried=[];
                function loadLib(src){
                  if(tried.indexOf(src)>=0)return;
                  tried.push(src);
                  var s=document.createElement('script');
                  s.src=src;
                  s.async=true;
                  s.onload=function(){boot();};
                  s.onerror=function(){};
                  document.head.appendChild(s);
                }
                loadLib('https://cdn.jsdelivr.net/npm/hls.js@1.5.13/dist/hls.min.js');
                setTimeout(function(){loadLib('https://unpkg.com/hls.js@1.5.13/dist/hls.min.js');},3500);
                setTimeout(function(){loadLib('https://cdnjs.cloudflare.com/ajax/libs/hls.js/1.5.13/hls.min.js');},7000);
              }
            })();
        """.trimIndent()

        private val VIDEO_SCAN_JS = """
            (function(){
              var out=[];
              try{
                document.querySelectorAll('video').forEach(function(v){
                  var s=v.currentSrc||v.src||(v.querySelector('source')&&v.querySelector('source').src)||(v.getAttribute('data-src')||'');
                  if(s&&s.indexOf('blob:')!==0)out.push(s);
                });
                document.querySelectorAll('video source').forEach(function(s){if(s.src&&s.src.indexOf('blob:')!==0)out.push(s.src);});
              }catch(e){}
              return JSON.stringify(out);
            })();
        """.trimIndent()

        private val VIDEO_PLAYING_JS = """
            (function(){
              try{
                var vs=document.querySelectorAll('video');
                for(var i=0;i<vs.length;i++){
                  var v=vs[i];
                  if(v&&!v.paused&&!v.ended&&v.readyState>=2&&v.currentTime>0)return 'true';
                }
              }catch(e){}
              return 'false';
            })();
        """.trimIndent()

        private val STUCK_MONITOR_JS = """
            (function(){
              if(window.__hikariStuckMon)return;
              window.__hikariStuckMon=true;
              var state=new Map();
              var FIRE_AFTER=9000;
              function fire(v,src){
                if(v.__hikariStuckFired)return;
                v.__hikariStuckFired=true;
                try{HikariBridge.stuckVideo(src);}catch(e){}
              }
              function tick(){
                try{
                  document.querySelectorAll('video').forEach(function(v){
                    try{
                      var src=v.currentSrc||v.src||(v.querySelector('source')&&v.querySelector('source').src)||'';
                      if(!src||src.indexOf('http')!==0){state.delete(v);return;}
                      var prev=v.__hikariSrc;
                      if(prev!==src){v.__hikariSrc=src;v.__hikariStuckFired=false;state.delete(v);}
                      var stuck=(v.error!==null)||(!v.paused&&v.readyState<2&&!v.videoWidth);
                      if(stuck){
                        var st=state.get(v);
                        if(!st){st={since:Date.now()};state.set(v,st);}
                        if(Date.now()-st.since>=FIRE_AFTER)fire(v,src);
                      }else{
                        state.delete(v);
                      }
                    }catch(e){}
                  });
                }catch(e){}
              }
              setInterval(tick,2000);
              tick();
            })();
        """.trimIndent()

        private val ELEMENT_BLOCK_JS = """
            (function(){
              if(window.__hikariBlockerInit)return;
              window.__hikariBlockerInit=true;
              window.__hikariBlockerActive=false;
              window.__hikariBlocks=window.__hikariBlocks||[];
              window.__hikariBlockRegistry=[];
              window.__hikariPendingEl=null;
              function clearPending(){
                if(window.__hikariPendingEl){
                  try{
                    window.__hikariPendingEl.style.removeProperty('outline');
                    window.__hikariPendingEl.style.removeProperty('outline-offset');
                  }catch(e){}
                  window.__hikariPendingEl=null;
                }
              }
              function hideAll(){
                var sels=window.__hikariBlocks||[];
                for(var i=0;i<sels.length;i++){
                  try{
                    var els=document.querySelectorAll(sels[i]);
                    for(var j=0;j<els.length;j++){
                      var e=els[j];
                      if(!e||!e.parentNode)continue;
                      if(!e.__hikariBlocked){
                        e.__hikariBlocked=true;
                        window.__hikariBlockRegistry.push({el:e,sel:sels[i]});
                      }
                      e.style.setProperty('display','none','important');
                      e.style.setProperty('pointer-events','none','important');
                    }
                  }catch(e){}
                }
              }
              window.__hikariHideAll=hideAll;
              function restoreOne(sel){
                var rem=[];
                for(var i=0;i<window.__hikariBlockRegistry.length;i++){
                  var en=window.__hikariBlockRegistry[i];
                  if(en.sel===sel){
                    try{
                      en.el.__hikariBlocked=false;
                      en.el.style.removeProperty('display');
                      en.el.style.removeProperty('pointer-events');
                    }catch(e){}
                    rem.push(i);
                  }
                }
                for(var k=rem.length-1;k>=0;k--)window.__hikariBlockRegistry.splice(rem[k],1);
                var bi=window.__hikariBlocks.indexOf(sel);
                if(bi>=0)window.__hikariBlocks.splice(bi,1);
              }
              window.__hikariRestoreSelector=restoreOne;
              function restoreAll(){
                for(var i=0;i<window.__hikariBlockRegistry.length;i++){
                  var en=window.__hikariBlockRegistry[i];
                  try{
                    en.el.__hikariBlocked=false;
                    en.el.style.removeProperty('display');
                    en.el.style.removeProperty('pointer-events');
                  }catch(e){}
                }
                window.__hikariBlockRegistry=[];
                window.__hikariBlocks=[];
              }
              window.__hikariRestoreAll=restoreAll;
              window.__hikariBlockerToggle=function(){
                window.__hikariBlockerActive=!window.__hikariBlockerActive;
                if(!window.__hikariBlockerActive)clearPending();
                return window.__hikariBlockerActive;
              };
              function esc(s){return String(s).replace(/[^a-zA-Z0-9_-]/g,function(c){return '\\'+c;});}
              function buildSelector(el){
                if(!el||el===document.documentElement||el===document.body)return '';
                if(el.id){return '#'+esc(el.id);}
                var t=el;
                for(var k=0;k<4;k++){
                  var r=t.getBoundingClientRect?t.getBoundingClientRect():null;
                  if(r&&(r.width>=24&&r.height>=16))break;
                  if(!t.parentElement||t.parentElement===document.body)break;
                  t=t.parentElement;
                }
                var parts=[];
                var cur=t;
                while(cur&&cur!==document.documentElement&&parts.length<3){
                  var tag=(cur.tagName||'').toLowerCase();
                  if(!tag)break;
                  var seg=tag;
                  var cls=[].slice.call(cur.classList).filter(function(c){return c&&c.length>1&&!c.match(/^(css-|sc-|_)/);});
                  if(cls.length)seg+='.'+cls.slice(0,2).map(esc).join('.');
                  var parent=cur.parentElement;
                  if(parent){
                    var sameTag=[].slice.call(parent.children).filter(function(s){return (s.tagName||'').toLowerCase()===tag;});
                    if(sameTag.length>1)seg+=':nth-of-type('+(sameTag.indexOf(cur)+1)+')';
                  }
                  parts.unshift(seg);
                  cur=cur.parentElement;
                }
                return parts.join(' > ');
              }
              function highlight(el){
                clearPending();
                try{
                  el.style.setProperty('outline','3px solid #ff1744','important');
                  el.style.setProperty('outline-offset','2px','important');
                  el.scrollIntoView({block:'center',inline:'center',behavior:'smooth'});
                }catch(e){}
                window.__hikariPendingEl=el;
              }
              function block(el){
                clearPending();
                var sel=buildSelector(el);
                if(!sel){window.__hikariBlockerActive=false;return;}
                el.__hikariBlocked=true;
                el.style.setProperty('display','none','important');
                el.style.setProperty('pointer-events','none','important');
                window.__hikariBlockRegistry.push({el:el,sel:sel});
                window.__hikariBlocks.push(sel);
                window.__hikariBlockerActive=false;
                try{HikariBridge.blockElement(sel);}catch(e){}
              }
              document.addEventListener('pointerdown',function(e){
                if(!window.__hikariBlockerActive)return;
                e.stopImmediatePropagation();
                e.preventDefault();
              },true);
              document.addEventListener('click',function(e){
                if(!window.__hikariBlockerActive)return;
                e.stopImmediatePropagation();
                e.preventDefault();
                var el=e.target&&e.target.nodeType===3?e.target.parentElement:e.target;
                if(window.__hikariPendingEl===el){
                  block(el);
                }else{
                  highlight(el);
                }
              },true);
              try{new MutationObserver(hideAll).observe(document.documentElement,{childList:true,subtree:true});}catch(e){}
              hideAll();
              setInterval(hideAll,500);
            })();
        """.trimIndent()

        private val TRANSLATE_JS = """
            (function(){
              if(window.__hikariTranslateInit)return;
              window.__hikariTranslateInit=true;
              var cache={};
              var done={};
              var texts={};
              var pending={};
              var inFlight=false;
              var reqCounter=0;
              var walker=null;
              var applied=new WeakSet();
              var EN_STOP=/^(the|and|of|to|in|is|are|was|were|for|with|on|at|by|this|that|these|those|you|your|we|our|they|their|them|it|its|a|an|or|but|as|from|not|be|have|has|had|i|me|my|do|does|did|what|which|who|when|where|why|there|here|can|will|would|should|could|then|than|so|if|up|out|about|just|more|most|all|any|some|also|only|into|over|under|no|yes)$/i;
              function looksEnglish(t){
                var m=t.match(/[A-Za-z]+/g);
                if(!m)return false;
                for(var i=0;i<m.length;i++){if(EN_STOP.test(m[i]))return true;}
                return false;
              }
              function worth(text){
                var t=(text||'').trim();
                if(t.length<2)return false;
                if(!/[A-Za-z\u00C0-\u024F\u0370-\u03FF\u0400-\u04FF\u3040-\u30FF\u3400-\u9FFF\uAC00-\uD7AF\uF900-\uFAFF]/.test(t))return false;
                if(/^[\d\s.,!?%$#@&*()\/\-+='"<>\[\]{}|\\:;_~^`\u00A0]+$/.test(t))return false;
                if(cache[t]||done[t])return false;
                if(/^[\x00-\x7F]+$/.test(t)&&looksEnglish(t))return false;
                return true;
              }
              function shouldSkip(node){
                var p=node.parentElement;
                if(!p)return true;
                var tag=p.tagName;
                if(tag==='SCRIPT'||tag==='STYLE'||tag==='NOSCRIPT'||tag==='TEXTAREA'||tag==='INPUT'||tag==='SELECT'||tag==='OPTION'||tag==='CODE'||tag==='PRE'||tag==='IFRAME')return true;
                if(p.isContentEditable)return true;
                if(tag==='A'){var h=(p.getAttribute('href')||'').trim();if(h&&(node.nodeValue||'').trim()===h)return true;}
                if(applied.has(node))return true;
                return false;
              }
              function process(node){
                var v=node.nodeValue;
                if(!v||!v.trim())return;
                if(cache[v]){
                  if(node.nodeValue===v){node.nodeValue=cache[v];applied.add(node);}
                  return;
                }
                if(!worth(v))return;
                (texts[v]=texts[v]||[]).push(node);
              }
              function flush(){
                if(inFlight)return;
                var keys=Object.keys(texts);
                if(!keys.length)return;
                var batch=[],nodes=[];
                for(var i=0;i<keys.length&&batch.length<40;i++){
                  var k=keys[i];
                  var list=texts[k]||[];
                  var alive=false;
                  for(var j=0;j<list.length;j++){if(list[j]&&list[j].parentNode){alive=true;break;}}
                  if(!alive){delete texts[k];continue;}
                  batch.push(k);
                  nodes.push(list);
                  delete texts[k];
                }
                if(!batch.length)return;
                var id='t'+(reqCounter++);
                pending[id]={keys:batch,nodes:nodes};
                inFlight=true;
                try{window.HikariBridge.translate(id,JSON.stringify(batch));}
                catch(e){inFlight=false;delete pending[id];}
              }
              window.__hikariTransResult=function(id,results){
                var p=pending[id];
                delete pending[id];
                if(!p){inFlight=false;return;}
                for(var i=0;i<p.keys.length;i++){
                  var orig=p.keys[i];
                  var tr=(results&&results[i])||'';
                  if(!tr||!tr.trim()||tr===orig){done[orig]=true;continue;}
                  cache[orig]=tr;
                  var list=p.nodes[i]||[];
                  for(var j=0;j<list.length;j++){
                    var n=list[j];
                    if(n&&n.parentNode&&n.nodeValue===orig){n.nodeValue=tr;applied.add(n);}
                  }
                }
                inFlight=false;
                setTimeout(function(){scan();},50);
              };
              function scan(){
                try{
                  if(!document.body){setTimeout(scan,400);return;}
                  if(walker&&walker.currentNode&&!document.documentElement.contains(walker.currentNode))walker=null;
                  if(!walker)walker=document.createTreeWalker(document.body,NodeFilter.SHOW_TEXT,null);
                  var n,count=0,exhausted=true;
                  while((n=walker.nextNode())){
                    if(!n.nodeValue||!n.nodeValue.trim())continue;
                    if(shouldSkip(n))continue;
                    process(n);
                    if(++count>=1500){exhausted=false;break;}
                  }
                  if(exhausted)walker=null;
                  flush();
                }catch(e){walker=null;}
              }
              var timer=null;
              function schedule(){if(timer)return;timer=setTimeout(function(){timer=null;scan();},250);}
              try{new MutationObserver(schedule).observe(document.documentElement,{childList:true,subtree:true,characterData:true});}catch(e){}
              setInterval(scan,4000);
              setTimeout(scan,150);
            })();
        """.trimIndent()
    }
}
