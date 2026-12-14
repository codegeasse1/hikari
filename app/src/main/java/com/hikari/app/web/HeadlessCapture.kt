package com.hikari.app.web

import android.annotation.SuppressLint
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import com.hikari.app.HikariApp
import com.hikari.app.data.Logs
import com.hikari.app.net.AdBlocker
import com.hikari.app.net.Http
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.net.URI
import java.util.Locale

/**
 * Bounded off-screen Chromium capture for JS/token-bound embed pages (MixDrop,
 * FileMoon, StreamWish, Dood, Fastream, etc.) that fail plain HTTP scraping.
 * Runs in a live WebView session with ad-blocking active, nudges muted
 * playback, and preserves the exact frame Referer, Origin, Cookie and UA.
 */
object HeadlessCapture {

    data class CapturedResult(
        val url: String,
        val headers: Map<String, String>,
        val isM3u8: Boolean,
        val isMpd: Boolean,
        val quality: String?,
    )

    data class PageCapture(
        val streams: List<CapturedResult>,
        val iframes: List<String>,
        val subtitles: List<Pair<String, String>>,
        val needsVerification: Boolean = false,
    )

    private val main = Handler(Looper.getMainLooper())
    private const val PROGRESSIVE_GRACE_MS = 2_000L
    private const val MULTI_SETTLE_MS = 2_600L

    private const val NUDGE_JS = """(function(){
  function scanIframes(){
    try{
      document.querySelectorAll('iframe').forEach(function(f){
        var u=f.getAttribute('src')||f.getAttribute('data-src')||f.getAttribute('data-lazy-src')||'';
        if(u&&window.HikariBridge&&window.HikariBridge.onPrismIframe){
          try{u=new URL(u,location.href).href;}catch(e){}
          if(u.indexOf('http')===0)window.HikariBridge.onPrismIframe(u);
        }
      });
    }catch(e){}
  }
  function checkGate(){
    try{
      var t=(document.title||'').toLowerCase();
      var hasCf=!!document.querySelector('#challenge-form,.cf-turnstile,iframe[src*="challenges.cloudflare.com"]');
      if(hasCf||t.indexOf('just a moment')>=0||t.indexOf('attention required')>=0){
        if(window.HikariBridge&&window.HikariBridge.onVerifyGate)window.HikariBridge.onVerifyGate();
        return true;
      }
    }catch(e){}
    return false;
  }
  function go(){
    if(checkGate())return;
    scanIframes();
    try{document.querySelectorAll('video').forEach(function(v){v.muted=true;var p=v.play();if(p&&p.catch)p.catch(function(){});});}catch(e){}
    try{
      var sel=['.vjs-big-play-button','.jw-icon-display','.plyr__control--overlaid','.play-button','#play','.btn-play','[aria-label="Play"]','.fp-ui','.playbtn','.play-btn','.watch-btn'];
      sel.forEach(function(s){var b=document.querySelector(s);if(b)b.click();});
    }catch(e){}
  }
  go();setTimeout(go,900);setTimeout(go,2200);setTimeout(go,4500);
})();"""

    @SuppressLint("SetJavaScriptEnabled")
    suspend fun capture(
        context: Context,
        pageUrl: String,
        referer: String? = null,
        timeoutMs: Long = 12_000L,
    ): CapturedResult? = withContext(Dispatchers.Main) {
        val appCtx = context.applicationContext
        val result = CompletableDeferred<CapturedResult?>()
        var web: WebView? = null
        var pendingProg: Runnable? = null
        try {
            val wv = runCatching { WebView(appCtx) }.getOrNull() ?: return@withContext null
            web = wv
            wv.settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                mediaPlaybackRequiresUserGesture = false
                mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                loadsImagesAutomatically = false
                blockNetworkImage = true
                setSupportMultipleWindows(false)
                javaScriptCanOpenWindowsAutomatically = false
                userAgentString = runCatching { (appCtx as HikariApp).effectiveWebViewUa() }.getOrElse { Http.UA }
            }
            val ua = wv.settings.userAgentString.ifBlank { Http.UA }
            val cookies = CookieManager.getInstance().apply {
                setAcceptCookie(true)
                setAcceptThirdPartyCookies(wv, true)
            }
            val engine = AdBlocker.currentEngineOrNull() ?: AdBlocker.fastEngine()
            val pageHost = runCatching { URI(pageUrl).host?.lowercase(Locale.ROOT) }.getOrNull()

            fun completeWith(rawUrl: String, kind: PrismMediaExtractor.MediaKind, reqHdrs: Map<String, String>, frameHref: String?) {
                if (result.isCompleted) return
                val hdrs = LinkedHashMap<String, String>()
                reqHdrs.forEach { (k, v) -> if (k.isNotBlank() && v.isNotBlank() && !k.equals("Range", true)) hdrs[k] = v }
                val effectiveRef = hdrs.entries.firstOrNull { it.key.equals("Referer", true) }?.value
                    ?: frameHref?.takeIf { it.startsWith("http", true) }
                    ?: pageUrl
                hdrs["Referer"] = effectiveRef
                if (!hdrs.keys.any { it.equals("Origin", true) }) {
                    runCatching { URI(effectiveRef) }.getOrNull()?.let { u ->
                        if (!u.scheme.isNullOrBlank() && !u.authority.isNullOrBlank()) {
                            hdrs["Origin"] = "${u.scheme}://${u.authority}"
                        }
                    }
                }
                if (!hdrs.keys.any { it.equals("User-Agent", true) }) hdrs["User-Agent"] = ua
                val cookie = runCatching { cookies.getCookie(rawUrl) }.getOrNull()
                if (!cookie.isNullOrBlank() && !hdrs.keys.any { it.equals("Cookie", true) }) hdrs["Cookie"] = cookie
                result.complete(
                    CapturedResult(
                        url = rawUrl,
                        headers = hdrs,
                        isM3u8 = kind == PrismMediaExtractor.MediaKind.HLS || rawUrl.contains(".m3u8", true),
                        isMpd = kind == PrismMediaExtractor.MediaKind.DASH || rawUrl.contains(".mpd", true),
                        quality = PrismMediaExtractor.qualityFromUrl(rawUrl),
                    ),
                )
            }

            fun deliver(rawUrl: String, kind: PrismMediaExtractor.MediaKind, reqHdrs: Map<String, String>, frameHref: String?) {
                if (result.isCompleted) return
                if (PrismMediaExtractor.isIgnoredMediaUrl(rawUrl) || PrismMediaExtractor.looksLikeAdMedia(rawUrl, pageHost)) return
                if (kind == PrismMediaExtractor.MediaKind.SEGMENT || kind == PrismMediaExtractor.MediaKind.SUBTITLE) return
                if (kind == PrismMediaExtractor.MediaKind.HLS || kind == PrismMediaExtractor.MediaKind.DASH) {
                    pendingProg?.let { main.removeCallbacks(it) }
                    pendingProg = null
                    completeWith(rawUrl, kind, reqHdrs, frameHref)
                    return
                }
                if (pendingProg == null) {
                    val r = Runnable {
                        pendingProg = null
                        completeWith(rawUrl, kind, reqHdrs, frameHref)
                    }
                    pendingProg = r
                    main.postDelayed(r, PROGRESSIVE_GRACE_MS)
                }
            }

            wv.addJavascriptInterface(
                object {
                    @JavascriptInterface
                    fun onPrismMedia(json: String) {
                        val o = runCatching { JSONObject(json) }.getOrNull() ?: return
                        val u = o.optString("url")
                        val mime = o.optString("mime").ifBlank { null }
                        val size = o.optLong("size", 0L)
                        if (size in 1L until PrismMediaExtractor.MIN_DIRECT_MEDIA_BYTES &&
                            !u.contains(".m3u8", true) && !u.contains(".mpd", true)
                        ) return
                        val frame = o.optString("frameUrl").ifBlank { null }
                        val kind = PrismMediaExtractor.classifyMedia(u, mime, "media") ?: PrismMediaExtractor.MediaKind.VIDEO
                        main.post { deliver(u, kind, emptyMap(), frame) }
                    }
                    @JavascriptInterface fun onPrismSubtitle(url: String, lang: String) {}
                    @JavascriptInterface fun onPrismIframe(iframeUrl: String) {}
                },
                "HikariBridge",
            )

            runCatching {
                if (androidx.webkit.WebViewFeature.isFeatureSupported(androidx.webkit.WebViewFeature.DOCUMENT_START_SCRIPT)) {
                    androidx.webkit.WebViewCompat.addDocumentStartJavaScript(wv, PrismMediaExtractor.PRISM_SNIFFER_JS, setOf("*"))
                }
            }

            wv.webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                    val scheme = request?.url?.scheme?.lowercase(Locale.ROOT)
                    return scheme != "http" && scheme != "https"
                }

                override fun shouldInterceptRequest(view: WebView?, request: WebResourceRequest): WebResourceResponse? {
                    val u = request.url.toString()
                    val scheme = request.url.scheme?.lowercase(Locale.ROOT) ?: return null
                    if (scheme != "http" && scheme != "https") return null
                    val h = request.url.host?.trim()?.trimEnd('.')?.lowercase(Locale.ROOT).orEmpty()
                    if (h.isNotEmpty() && engine.enabled) {
                        val isMed = PrismMediaExtractor.shouldProbeUrl(u, request.requestHeaders) || AdBlocker.isMediaLike(request)
                        val dec = engine.evaluate(u, h, pageHost, AdBlocker.requestType(request), request.isForMainFrame, false, isMed)
                        if (dec.action == AdBlocker.Action.BLOCK) {
                            return WebResourceResponse("text/plain", "utf-8", 204, "Blocked", emptyMap(), ByteArrayInputStream(ByteArray(0)))
                        }
                    }
                    if (!PrismMediaExtractor.isIgnoredMediaUrl(u) && !PrismMediaExtractor.looksLikeAdMedia(u, pageHost)) {
                        val kind = PrismMediaExtractor.classifyMedia(u, null, null)
                        if (kind == PrismMediaExtractor.MediaKind.HLS ||
                            kind == PrismMediaExtractor.MediaKind.DASH ||
                            kind == PrismMediaExtractor.MediaKind.VIDEO
                        ) {
                            main.post { deliver(u, kind, request.requestHeaders.orEmpty(), null) }
                        }
                    }
                    return null
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    if (result.isCompleted) return
                    runCatching {
                        view?.evaluateJavascript(PrismMediaExtractor.PRISM_SNIFFER_JS, null)
                        view?.evaluateJavascript(NUDGE_JS, null)
                    }
                }

                override fun onRenderProcessGone(view: WebView?, detail: RenderProcessGoneDetail?): Boolean {
                    if (!result.isCompleted) result.complete(null)
                    return true
                }
            }

            val navHeaders = referer?.takeIf { it.startsWith("http", true) }?.let { mapOf("Referer" to it) } ?: emptyMap()
            wv.loadUrl(pageUrl, navHeaders)
            withTimeoutOrNull(timeoutMs) { result.await() }
        } catch (t: Throwable) {
            Logs.log("HeadlessCapture", "capture error host=${WebPageShield.hostOf(pageUrl) ?: "-"}: ${t.message}")
            null
        } finally {
            pendingProg?.let { main.removeCallbacks(it) }
            web?.let { w ->
                main.post {
                    runCatching {
                        w.stopLoading()
                        w.onPause()
                        w.loadUrl("about:blank")
                        w.destroy()
                    }
                }
            }
        }
    }

    /**
     * Multi-stream/iframe background extractor for extension title/episode
     * webpages when a broken scraper returns 0 streams. Stops cleanly without
     * bypassing if a human verification gate (Cloudflare/CAPTCHA) appears.
     */
    @SuppressLint("SetJavaScriptEnabled")
    suspend fun capturePageStreams(
        context: Context,
        pageUrl: String,
        referer: String? = null,
        timeoutMs: Long = 10_500L,
    ): PageCapture = withContext(Dispatchers.Main) {
        val effectivePageUrl = com.hikari.app.data.CloneHosts.rewriteGlobal(pageUrl) ?: pageUrl
        val appCtx = context.applicationContext
        val done = CompletableDeferred<Unit>()
        val streams = java.util.Collections.synchronizedMap(LinkedHashMap<String, CapturedResult>())
        val iframes = java.util.Collections.synchronizedSet(LinkedHashSet<String>())
        val subtitles = java.util.Collections.synchronizedMap(LinkedHashMap<String, Pair<String, String>>())
        val needsVerify = java.util.concurrent.atomic.AtomicBoolean(false)
        var web: WebView? = null
        var settleTask: Runnable? = null

        fun scheduleSettle(delayMs: Long = MULTI_SETTLE_MS) {
            if (settleTask != null || done.isCompleted) return
            val r = Runnable {
                settleTask = null
                if (!done.isCompleted) done.complete(Unit)
            }
            settleTask = r
            main.postDelayed(r, delayMs)
        }

        try {
            val wv = runCatching { WebView(appCtx) }.getOrNull()
                ?: return@withContext PageCapture(emptyList(), emptyList(), emptyList(), false)
            web = wv
            wv.settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                mediaPlaybackRequiresUserGesture = false
                mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                loadsImagesAutomatically = false
                blockNetworkImage = true
                setSupportMultipleWindows(false)
                javaScriptCanOpenWindowsAutomatically = false
                userAgentString = runCatching { (appCtx as HikariApp).effectiveWebViewUa() }.getOrElse { Http.UA }
            }
            val ua = wv.settings.userAgentString.ifBlank { Http.UA }
            val cookies = CookieManager.getInstance().apply {
                setAcceptCookie(true)
                setAcceptThirdPartyCookies(wv, true)
            }
            val engine = AdBlocker.currentEngineOrNull() ?: AdBlocker.fastEngine()
            val pageHost = runCatching { URI(effectivePageUrl).host?.lowercase(Locale.ROOT) }.getOrNull()

            fun recordStream(rawUrl: String, kind: PrismMediaExtractor.MediaKind, reqHdrs: Map<String, String>, frameHref: String?) {
                if (done.isCompleted) return
                val u = com.hikari.app.data.CloneHosts.rewriteGlobal(rawUrl) ?: rawUrl
                if (PrismMediaExtractor.isIgnoredMediaUrl(u) || PrismMediaExtractor.looksLikeAdMedia(u, pageHost)) return
                if (kind == PrismMediaExtractor.MediaKind.SEGMENT || kind == PrismMediaExtractor.MediaKind.SUBTITLE) return
                val hdrs = LinkedHashMap<String, String>()
                reqHdrs.forEach { (k, v) -> if (k.isNotBlank() && v.isNotBlank() && !k.equals("Range", true)) hdrs[k] = v }
                val effectiveRef = hdrs.entries.firstOrNull { it.key.equals("Referer", true) }?.value
                    ?: frameHref?.takeIf { it.startsWith("http", true) }
                    ?: effectivePageUrl
                hdrs["Referer"] = effectiveRef
                if (!hdrs.keys.any { it.equals("Origin", true) }) {
                    runCatching { URI(effectiveRef) }.getOrNull()?.let { parsed ->
                        if (!parsed.scheme.isNullOrBlank() && !parsed.authority.isNullOrBlank()) {
                            hdrs["Origin"] = "${parsed.scheme}://${parsed.authority}"
                        }
                    }
                }
                if (!hdrs.keys.any { it.equals("User-Agent", true) }) hdrs["User-Agent"] = ua
                val cookie = runCatching { cookies.getCookie(u) }.getOrNull()
                if (!cookie.isNullOrBlank() && !hdrs.keys.any { it.equals("Cookie", true) }) hdrs["Cookie"] = cookie
                if (streams.size < 12) {
                    streams.putIfAbsent(
                        u,
                        CapturedResult(
                            url = u,
                            headers = hdrs,
                            isM3u8 = kind == PrismMediaExtractor.MediaKind.HLS || u.contains(".m3u8", true),
                            isMpd = kind == PrismMediaExtractor.MediaKind.DASH || u.contains(".mpd", true),
                            quality = PrismMediaExtractor.qualityFromUrl(u),
                        ),
                    )
                }
                scheduleSettle(MULTI_SETTLE_MS)
            }

            fun recordIframe(rawIframe: String) {
                if (done.isCompleted || iframes.size >= 8) return
                val u = com.hikari.app.data.CloneHosts.rewriteGlobal(rawIframe.trim()) ?: rawIframe.trim()
                if (!u.startsWith("http://", true) && !u.startsWith("https://", true)) return
                if (u.contains("challenges.cloudflare.com", true) || u.contains("recaptcha", true) || u.contains("hcaptcha", true)) {
                    needsVerify.set(true)
                    if (!done.isCompleted) done.complete(Unit)
                    return
                }
                val h = runCatching { URI(u).host?.lowercase(Locale.ROOT) }.getOrNull().orEmpty()
                if (h.isBlank() || PrismMediaExtractor.looksLikeAdMedia(u, pageHost)) return
                if (iframes.add(u)) scheduleSettle(MULTI_SETTLE_MS)
            }

            wv.addJavascriptInterface(
                object {
                    @JavascriptInterface
                    fun onPrismMedia(json: String) {
                        val o = runCatching { JSONObject(json) }.getOrNull() ?: return
                        val u = o.optString("url")
                        val mime = o.optString("mime").ifBlank { null }
                        val size = o.optLong("size", 0L)
                        if (size in 1L until PrismMediaExtractor.MIN_DIRECT_MEDIA_BYTES &&
                            !u.contains(".m3u8", true) && !u.contains(".mpd", true)
                        ) return
                        val frame = o.optString("frameUrl").ifBlank { null }
                        val kind = PrismMediaExtractor.classifyMedia(u, mime, "media") ?: PrismMediaExtractor.MediaKind.VIDEO
                        main.post { recordStream(u, kind, emptyMap(), frame) }
                    }

                    @JavascriptInterface
                    fun onPrismSubtitle(url: String, lang: String) {
                        if (subtitles.size < 8 && url.startsWith("http", true)) {
                            subtitles.putIfAbsent(url, url to lang.ifBlank { "Sub" })
                        }
                    }

                    @JavascriptInterface
                    fun onPrismIframe(iframeUrl: String) {
                        main.post { recordIframe(iframeUrl) }
                    }

                    @JavascriptInterface
                    fun onVerifyGate() {
                        needsVerify.set(true)
                        main.post { if (!done.isCompleted) done.complete(Unit) }
                    }
                },
                "HikariBridge",
            )

            runCatching {
                if (androidx.webkit.WebViewFeature.isFeatureSupported(androidx.webkit.WebViewFeature.DOCUMENT_START_SCRIPT)) {
                    androidx.webkit.WebViewCompat.addDocumentStartJavaScript(wv, PrismMediaExtractor.PRISM_SNIFFER_JS, setOf("*"))
                }
            }

            wv.webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                    val scheme = request?.url?.scheme?.lowercase(Locale.ROOT)
                    return scheme != "http" && scheme != "https"
                }

                override fun shouldInterceptRequest(view: WebView?, request: WebResourceRequest): WebResourceResponse? {
                    val u = request.url.toString()
                    val scheme = request.url.scheme?.lowercase(Locale.ROOT) ?: return null
                    if (scheme != "http" && scheme != "https") return null
                    val h = request.url.host?.trim()?.trimEnd('.')?.lowercase(Locale.ROOT).orEmpty()
                    if (h.isNotEmpty() && engine.enabled) {
                        val isMed = PrismMediaExtractor.shouldProbeUrl(u, request.requestHeaders) || AdBlocker.isMediaLike(request)
                        val dec = engine.evaluate(u, h, pageHost, AdBlocker.requestType(request), request.isForMainFrame, false, isMed)
                        if (dec.action == AdBlocker.Action.BLOCK) {
                            return WebResourceResponse("text/plain", "utf-8", 204, "Blocked", emptyMap(), ByteArrayInputStream(ByteArray(0)))
                        }
                    }
                    if (!PrismMediaExtractor.isIgnoredMediaUrl(u) && !PrismMediaExtractor.looksLikeAdMedia(u, pageHost)) {
                        val kind = PrismMediaExtractor.classifyMedia(u, null, null)
                        if (kind == PrismMediaExtractor.MediaKind.HLS ||
                            kind == PrismMediaExtractor.MediaKind.DASH ||
                            kind == PrismMediaExtractor.MediaKind.VIDEO
                        ) {
                            main.post { recordStream(u, kind, request.requestHeaders.orEmpty(), null) }
                        } else if (!request.isForMainFrame && request.requestHeaders["Sec-Fetch-Dest"]?.equals("iframe", true) == true) {
                            main.post { recordIframe(u) }
                        }
                    }
                    return null
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    if (done.isCompleted) return
                    runCatching {
                        view?.evaluateJavascript(PrismMediaExtractor.PRISM_SNIFFER_JS, null)
                        view?.evaluateJavascript(NUDGE_JS, null)
                    }
                }

                override fun onRenderProcessGone(view: WebView?, detail: RenderProcessGoneDetail?): Boolean {
                    if (!done.isCompleted) done.complete(Unit)
                    return true
                }
            }

            val navHeaders = (referer ?: effectivePageUrl).takeIf { it.startsWith("http", true) }
                ?.let { mapOf("Referer" to it) } ?: emptyMap()
            wv.loadUrl(effectivePageUrl, navHeaders)
            withTimeoutOrNull(timeoutMs) { done.await() }
        } catch (t: Throwable) {
            Logs.log("HeadlessCapture", "page extract error host=${WebPageShield.hostOf(pageUrl) ?: "-"}: ${t.message}")
        } finally {
            settleTask?.let { main.removeCallbacks(it) }
            web?.let { w ->
                main.post {
                    runCatching {
                        w.stopLoading()
                        w.onPause()
                        w.loadUrl("about:blank")
                        w.destroy()
                    }
                }
            }
        }
        PageCapture(
            streams = synchronized(streams) { streams.values.toList() },
            iframes = synchronized(iframes) { iframes.toList() },
            subtitles = synchronized(subtitles) { subtitles.values.toList() },
            needsVerification = needsVerify.get(),
        )
    }
}
