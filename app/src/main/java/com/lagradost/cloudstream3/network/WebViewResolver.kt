@file:Suppress("DEPRECATION")

package com.lagradost.cloudstream3.network

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.net.http.SslError
import android.os.Handler
import android.os.Looper
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.RenderProcessGoneDetail
import android.webkit.SslErrorHandler
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import com.hikari.app.HikariApp
import com.hikari.app.net.AdBlocker
import com.hikari.app.net.CloudflareVerifier
import com.hikari.app.web.PrismMediaExtractor
import com.lagradost.cloudstream3.USER_AGENT
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.Response
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.net.URI
import java.util.Collections
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

/**
 * Real Android WebView-backed embed resolver, upgraded with Prism's
 * fetch/XHR/DOM media sniffer and uBlock-grade ad blocking so hidden embed
 * pages don't leak to popups and extensionless streams are captured cleanly.
 */
class WebViewResolver(
    val interceptUrl: Regex,
    val additionalUrls: List<Regex> = emptyList(),
    val userAgent: String? = USER_AGENT,
    val useOkhttp: Boolean = true,
    val script: String? = null,
    val scriptCallback: ((String) -> Unit)? = null,
    val timeout: Long = DEFAULT_TIMEOUT,
) : Interceptor {

    companion object {
        const val DEFAULT_TIMEOUT = 30_000L

        @Volatile
        var webViewUserAgent: String? = null

        @JvmStatic
        fun getWebViewUserAgent1(): String =
            webViewUserAgent
                ?: runCatching { HikariApp.instance.effectiveWebViewUa() }
                    .getOrNull()
                ?: USER_AGENT

        private val ANTI_POPUP_JS = """
            (function(){
              try{window.open=function(){return null;};}catch(e){}
            })();
        """.trimIndent()

        private val AUTOPLAY_JS = """
            (function(){
              var tryPlay = function(){
                var vids = document.querySelectorAll('video');
                for (var i=0;i<vids.length;i++){
                  var v = vids[i];
                  try {
                    if (v.paused) { v.muted = true; var p = v.play(); if (p && p.catch) p.catch(function(){}); }
                    setTimeout(function(){ try { v.muted = false; } catch(e){} }, 400);
                  } catch(e){}
                }
                var sels = ['.play','.play-btn','.play-button','[aria-label="Play"]',
                            '[aria-label="Play video"]','.bigPlayButton','.vjs-big-play-button','.jw-icon-display',
                            '.plyr__control--overlaid','button[title="Play"]','.play_btn'];
                for (var s=0;s<sels.length;s++){
                  var els = document.querySelectorAll(sels[s]);
                  for (var j=0;j<els.length;j++){
                    var el = els[j];
                    if (el.offsetParent !== null || el.getBoundingClientRect().height > 0) {
                      try { el.click(); } catch(e){}
                    }
                  }
                }
                try {
                  var all=document.querySelectorAll('button,[role="button"],.control,label[for]');
                  for (var k=0;k<all.length;k++){
                    var el=all[k];
                    if (el.offsetParent===null && el.getBoundingClientRect().height<=0) continue;
                    var label=(el.getAttribute('aria-label')||'')+' '+(el.textContent||'').trim();
                    var low=label.toLowerCase();
                    if (low.indexOf('play')>=0 && low.length<40) { try { el.click(); } catch(e){} }
                  }
                } catch(e){}
              };
              tryPlay();
              setTimeout(tryPlay, 1000);
              setTimeout(tryPlay, 3000);
            })();
        """.trimIndent()
    }

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val fixedRequest = runBlocking { resolveUsingWebView(request) }.first
        return chain.proceed(fixedRequest ?: request)
    }

    suspend fun resolveUsingWebView(
        url: String,
        referer: String? = null,
        method: String = "GET",
        requestCallBack: (Request) -> Boolean = { false },
    ): Pair<Request?, List<Request>> =
        resolveUsingWebView(url, referer, emptyMap(), method, requestCallBack)

    suspend fun resolveUsingWebView(
        url: String,
        referer: String? = null,
        headers: Map<String, String>,
        method: String = "GET",
        requestCallBack: (Request) -> Boolean = { false },
    ): Pair<Request?, List<Request>> = runCatching {
        val builder = Request.Builder().url(url)
        builder.method(
            method,
            if (method.equals("GET", true) || method.equals("HEAD", true)) null
            else RequestBody.create(null, ByteArray(0)),
        )
        headers.forEach { (k, v) -> builder.header(k, v) }
        if (!referer.isNullOrBlank()) builder.header("Referer", referer)
        resolveUsingWebView(builder.build(), requestCallBack)
    }.getOrDefault(null to emptyList())

    @SuppressLint("SetJavaScriptEnabled")
    suspend fun resolveUsingWebView(
        request: Request,
        requestCallBack: (Request) -> Boolean = { false },
    ): Pair<Request?, List<Request>> {
        val url = request.url.toString()
        if (CloudflareVerifier.needsVerification(url)) return null to emptyList()
        val first = resolveOnce(request, requestCallBack)
        if (first.first != null || first.second.isNotEmpty()) return first
        if (CloudflareVerifier.needsVerification(url)) return first
        return resolveOnce(request, requestCallBack)
    }

    @SuppressLint("SetJavaScriptEnabled")
    private suspend fun resolveOnce(
        request: Request,
        requestCallBack: (Request) -> Boolean = { false },
    ): Pair<Request?, List<Request>> {
        val url = request.url.toString()
        val pageHost = runCatching { URI(url).host }.getOrNull()
        val main = Handler(Looper.getMainLooper())
        val fixedRequest = AtomicReference<Request?>(null)
        val extraRequests = Collections.synchronizedList(mutableListOf<Request>())
        val finished = CountDownLatch(1)
        var webView: WebView? = null
        val isMediaCapture = interceptUrl.pattern.contains("m3u8", true) ||
            interceptUrl.pattern.contains("mpd", true) ||
            interceptUrl.pattern.contains("mp4", true)

        fun destroyWebView() {
            main.post {
                webView?.let {
                    runCatching { it.stopLoading() }
                    runCatching { it.destroy() }
                }
                webView = null
            }
        }

        fun acceptSniffedRequest(r: Request, isStrongManifest: Boolean) {
            val reqUrl = r.url.toString()
            if (PrismMediaExtractor.looksLikeAdMedia(reqUrl, pageHost)) return
            if (interceptUrl.containsMatchIn(reqUrl)) {
                fixedRequest.compareAndSet(null, r)
                requestCallBack(r)
                finished.countDown()
                destroyWebView()
                return
            }
            if (additionalUrls.any { it.containsMatchIn(reqUrl) }) {
                extraRequests.add(r)
                if (requestCallBack(r)) {
                    finished.countDown()
                    destroyWebView()
                }
                return
            }
            if (isMediaCapture && isStrongManifest) {
                extraRequests.add(r)
                if (fixedRequest.compareAndSet(null, r)) {
                    requestCallBack(r)
                    finished.countDown()
                    destroyWebView()
                }
            } else if (isMediaCapture) {
                extraRequests.add(r)
            }
        }

        val bridge = object {
            @JavascriptInterface
            fun onPrismMedia(json: String) {
                runCatching {
                    val obj = JSONObject(json)
                    val u = obj.optString("url")
                    if (PrismMediaExtractor.isIgnoredMediaUrl(u)) return@runCatching
                    if (PrismMediaExtractor.looksLikeAdMedia(u, pageHost)) return@runCatching
                    val mime = obj.optString("mime").ifBlank { null }
                    val kind = PrismMediaExtractor.classifyMedia(u, mime, "media")
                    if (kind == PrismMediaExtractor.MediaKind.SEGMENT ||
                        kind == PrismMediaExtractor.MediaKind.SUBTITLE
                    ) return@runCatching

                    val b = Request.Builder().url(u)
                    val frameUrl = obj.optString("frameUrl").ifBlank { url }
                    b.header("Referer", frameUrl)
                    runCatching {
                        val uri = URI(frameUrl)
                        b.header("Origin", "${uri.scheme}://${uri.authority}")
                    }
                    b.header("User-Agent", HikariApp.instance.effectiveWebViewUa(userAgent))
                    val hdrs = obj.optJSONObject("headers")
                    if (hdrs != null) {
                        val keys = hdrs.keys()
                        while (keys.hasNext()) {
                            val k = keys.next()
                            val v = hdrs.optString(k)
                            if (k.isNotBlank() && v.isNotBlank()) b.header(k, v)
                        }
                    }
                    val cookie = runCatching { CookieManager.getInstance().getCookie(u) }.getOrNull()
                    if (!cookie.isNullOrBlank()) b.header("Cookie", cookie)

                    val isManifest = kind == PrismMediaExtractor.MediaKind.HLS ||
                        kind == PrismMediaExtractor.MediaKind.DASH
                    val isConfirmedVideo = kind == PrismMediaExtractor.MediaKind.VIDEO &&
                        mime?.lowercase()?.startsWith("video/") == true
                    acceptSniffedRequest(b.build(), isManifest || isConfirmedVideo)
                }
            }

            @JavascriptInterface
            fun onPrismSubtitle(subUrl: String, lang: String) {}

            @JavascriptInterface
            fun onPrismIframe(iframeUrl: String) {}

            @JavascriptInterface
            fun onPopupBlocked(popUrl: String) {}
        }

        main.post {
            try {
                val context = HikariApp.instance
                val wv = WebView(context)
                wv.settings.javaScriptEnabled = true
                wv.settings.domStorageEnabled = true
                wv.settings.mediaPlaybackRequiresUserGesture = false
                wv.settings.setSupportMultipleWindows(false)
                wv.settings.javaScriptCanOpenWindowsAutomatically = false
                webViewUserAgent = wv.settings.userAgentString
                wv.settings.userAgentString = HikariApp.instance.effectiveWebViewUa(userAgent)
                wv.addJavascriptInterface(bridge, "HikariBridge")

                wv.webViewClient = object : WebViewClient() {
                    override fun onPageStarted(view: WebView?, pageUrl: String?, favicon: Bitmap?) {
                        runCatching {
                            view?.evaluateJavascript(ANTI_POPUP_JS, null)
                            view?.evaluateJavascript(PrismMediaExtractor.PRISM_SNIFFER_JS, null)
                        }
                    }

                    override fun shouldInterceptRequest(
                        view: WebView,
                        request: WebResourceRequest,
                    ): WebResourceResponse? {
                        val reqUrl = request.url.toString()
                        val reqHost = request.url.host?.trim()?.trimEnd('.')?.lowercase().orEmpty()
                        nudgeAutoplay(view)
                        if (script != null) {
                            Handler(Looper.getMainLooper()).post {
                                view.evaluateJavascript(script) { r -> scriptCallback?.invoke(r) }
                            }
                        }

                        val isAd = PrismMediaExtractor.looksLikeAdMedia(reqUrl, pageHost)
                        if (!isAd && interceptUrl.containsMatchIn(reqUrl)) {
                            toOkhttpRequest(request)?.let { r ->
                                fixedRequest.set(r)
                                requestCallBack(r)
                            }
                            finished.countDown()
                            destroyWebView()
                            return null
                        }
                        if (!isAd && additionalUrls.any { it.containsMatchIn(reqUrl) }) {
                            toOkhttpRequest(request)?.let { r ->
                                extraRequests.add(r)
                                if (requestCallBack(r)) {
                                    finished.countDown()
                                    destroyWebView()
                                }
                            }
                        }

                        val isMedia = PrismMediaExtractor.shouldProbeUrl(reqUrl, request.requestHeaders) ||
                            AdBlocker.isMediaLike(request)
                        // Same single engine decision as the browser WebView:
                        // honors the on/off switch, configured lists only,
                        // and the user whitelist (page and host) immediately.
                        val engine = AdBlocker.currentEngineOrNull()
                        if (!isMedia && engine != null && engine.enabled && reqHost.isNotEmpty()) {
                            val dec = engine.evaluate(
                                url = reqUrl,
                                reqHost = reqHost,
                                pageHost = pageHost,
                                type = AdBlocker.requestType(request),
                                isMainFrame = request.isForMainFrame,
                                isPopup = false,
                                isMedia = false,
                            )
                            if (dec.action == AdBlocker.Action.BLOCK) {
                                return WebResourceResponse("text/plain", "utf-8", ByteArrayInputStream(ByteArray(0)))
                            }
                        }
                        if (isBlacklisted(reqUrl)) {
                            return WebResourceResponse("image/png", null, ByteArrayInputStream(ByteArray(0)))
                        }
                        return super.shouldInterceptRequest(view, request)
                    }

                    override fun onPageFinished(view: WebView?, url: String?) {
                        val challengeTitle = runCatching { view?.title }.getOrNull()
                        if (CloudflareVerifier.isChallengeTitle(challengeTitle)) {
                            val pUrl = url ?: runCatching { view?.url }.getOrNull()
                            pUrl?.let { CloudflareVerifier.markBlocked(it) }
                            finished.countDown()
                            return
                        }
                        runCatching {
                            view?.evaluateJavascript(ANTI_POPUP_JS, null)
                            view?.evaluateJavascript(PrismMediaExtractor.PRISM_SNIFFER_JS, null)
                        }
                        nudgeAutoplay(view)
                        for (delay in listOf(1000L, 3000L, 6000L, 9000L, 12000L)) {
                            mainHandler.postDelayed({
                                runCatching {
                                    view?.evaluateJavascript(AUTOPLAY_JS, null)
                                    view?.evaluateJavascript("window.__hikariPrismScan && window.__hikariPrismScan()", null)
                                }
                            }, delay)
                        }
                    }

                    override fun onReceivedSslError(
                        view: WebView?,
                        handler: SslErrorHandler?,
                        error: SslError?,
                    ) {
                        handler?.proceed()
                    }

                    override fun onRenderProcessGone(
                        view: WebView?,
                        detail: RenderProcessGoneDetail?,
                    ): Boolean {
                        runCatching { finished.countDown() }
                        return true
                    }
                }
                webView = wv
                wv.loadUrl(url, request.headers.toMap())
                main.postDelayed({ finished.countDown() }, timeout)
            } catch (_: Throwable) {
                finished.countDown()
            }
        }

        runCatching { finished.await(timeout + 3_000L, TimeUnit.MILLISECONDS) }
        main.post {
            webView?.let {
                runCatching { it.stopLoading() }
                runCatching { it.destroy() }
            }
            webView = null
        }
        return fixedRequest.get() to extraRequests.toList()
    }

    private val mainHandler = Handler(Looper.getMainLooper())

    @Volatile
    private var lastAutoplayAt = 0L

    private fun nudgeAutoplay(view: WebView?) {
        if (view == null) return
        val now = System.currentTimeMillis()
        if (now - lastAutoplayAt < 1500) return
        lastAutoplayAt = now
        mainHandler.post { runCatching { view.evaluateJavascript(AUTOPLAY_JS, null) } }
    }

    private fun toOkhttpRequest(req: WebResourceRequest): Request? = runCatching {
        val builder = Request.Builder().url(req.url.toString())
        builder.method(
            req.method,
            if (req.method.equals("GET", true) || req.method.equals("HEAD", true)) null
            else RequestBody.create(null, ByteArray(0)),
        )
        var hasCookie = false
        req.requestHeaders?.forEach { (k, v) ->
            builder.header(k, v)
            if (k.equals("Cookie", ignoreCase = true)) hasCookie = true
        }
        if (!hasCookie) {
            val cookie = runCatching { CookieManager.getInstance().getCookie(req.url.toString()) }.getOrNull()
            if (!cookie.isNullOrBlank()) builder.header("Cookie", cookie)
        }
        builder.build()
    }.getOrNull()

    private val BLACKLISTED_FILES = listOf(
        ".jpg", ".png", ".webp", ".jpeg", ".gifv", ".gif",
        ".woff2", ".woff", ".ttf", ".css", ".ico", "wss://",
    )

    private fun isBlacklisted(url: String): Boolean {
        val path = runCatching { URI(url).path ?: "" }.getOrDefault("").lowercase()
        return BLACKLISTED_FILES.any { path.contains(it) } || url.endsWith("/favicon.ico")
    }
}
