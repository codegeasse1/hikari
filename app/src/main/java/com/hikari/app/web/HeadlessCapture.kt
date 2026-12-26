package com.hikari.app.web

import android.annotation.SuppressLint
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.view.MotionEvent
import android.view.View
import com.hikari.app.HikariApp
import com.hikari.app.data.Logs
import com.hikari.app.net.AdBlocker
import com.hikari.app.net.HlsPlaylistCleaner
import com.hikari.app.net.Http
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.net.URI
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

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
        val hardError: Boolean = false,
    )

    private val main = Handler(Looper.getMainLooper())
    private const val PROGRESSIVE_GRACE_MS = 1_500L
    private const val MULTI_SETTLE_MS = 2_400L
    private const val PROGRESSIVE_SETTLE_MS = 3_600L
    private const val HOST_COOLDOWN_MS = 3 * 60_000L

    /** Global lock shared with [com.hikari.app.universal.UniversalWebViewSniffer]
     *  so at most ONE off-screen Chromium WebView exists across the whole app
     *  (matches KizaKu and prevents 3+ GB native RAM spikes). */
    val globalWebViewMutex = Mutex()
    private val webSlot get() = globalWebViewMutex
    private val inFlightHtml = ConcurrentHashMap<String, CompletableDeferred<String?>>()

    fun registerExternalWebView(wv: WebView) {
        activeWebViews.add(wv)
    }

    fun unregisterExternalWebView(wv: WebView) {
        activeWebViews.remove(wv)
    }

    fun currentCancelGen(): Int = cancelGen.get()

    private val cancelGen = AtomicInteger(0)
    private val activeSignals = ConcurrentHashMap.newKeySet<CompletableDeferred<*>>()
    private val activeWebViews = ConcurrentHashMap.newKeySet<WebView>()
    private val activeRunnables = ConcurrentHashMap.newKeySet<Runnable>()
    private val failedHostUntil = ConcurrentHashMap<String, Long>()
    private val hostFailCounts = ConcurrentHashMap<String, Int>()

    private fun postTracked(delayMs: Long, block: () -> Unit): Runnable {
        lateinit var r: Runnable
        r = Runnable {
            activeRunnables.remove(r)
            runCatching { block() }
        }
        activeRunnables.add(r)
        main.postDelayed(r, delayMs)
        return r
    }

    private fun isJsChunkPseudoUrl(url: String): Boolean {
        val lower = url.lowercase(Locale.ROOT)
        return lower.contains("#mp4/r2/") ||
            (lower.contains("storage.googleapis.com/mediastorage/") && lower.contains("#mp4/"))
    }

    private fun isNonStreamEmbedUrl(url: String): Boolean {
        val lower = url.lowercase(Locale.ROOT)
        return lower.contains("youtube.com/embed") ||
            lower.contains("youtube-nocookie.com/embed") ||
            lower.contains("youtu.be/") ||
            lower.contains("googlesyndication.com") ||
            lower.contains("googletagmanager.com") ||
            lower.contains("google-analytics.com") ||
            lower.contains("doubleclick.net")
    }

    private fun destroyWebViewSafely(w: WebView, immediate: Boolean = false) {
        activeWebViews.remove(w)
        val teardown = {
            if (!immediate) {
                runCatching {
                    w.evaluateJavascript(
                        "(function(){try{document.querySelectorAll('video,audio').forEach(function(v){v.pause();v.removeAttribute('src');v.srcObject=null;v.load();});}catch(e){}})()",
                        null,
                    )
                }
            }
            runCatching {
                w.stopLoading()
                w.onPause()
                w.removeJavascriptInterface("HikariBridge")
                w.loadUrl("about:blank")
                w.clearHistory()
                w.clearCache(false)
                w.removeAllViews()
                w.destroy()
            }
        }
        if (android.os.Looper.myLooper() == android.os.Looper.getMainLooper()) {
            teardown()
        } else {
            main.post { teardown() }
        }
    }

    /**
     * Lay the off-screen WebView out at device size before loading. Without
     * layout the page is never visible: IntersectionObserver / visibility-
     * gated players never initialize and lazy stream requests never fire
     * (hdplay4u.tv auto-extension sniff failure, log 203 — the visible
     * WebView sniffed the same page fine).
     */
    private fun layoutHeadless(w: WebView) {
        runCatching {
            w.visibility = View.VISIBLE
            val dm = w.resources.displayMetrics
            val widthPx = if (dm.widthPixels > 0) dm.widthPixels else 1080
            val heightPx = if (dm.heightPixels > 0) dm.heightPixels else 1920
            w.measure(
                View.MeasureSpec.makeMeasureSpec(widthPx, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(heightPx, View.MeasureSpec.EXACTLY),
            )
            w.layout(0, 0, widthPx, heightPx)
        }
    }

    /** One real trusted tap at a fractional position of the WebView. Click-to-play
     *  facades whose handler ignores synthetic JS .click() still react to this. */
    private fun tapWeb(w: WebView, fx: Float, fy: Float) {
        runCatching {
            if (w.width <= 0 || w.height <= 0) return
            val x = w.width * fx
            val y = w.height * fy
            val downAt = SystemClock.uptimeMillis()
            w.dispatchTouchEvent(MotionEvent.obtain(downAt, downAt, MotionEvent.ACTION_DOWN, x, y, 0))
            w.dispatchTouchEvent(MotionEvent.obtain(downAt, downAt + 90L, MotionEvent.ACTION_UP, x, y, 0))
        }
    }

    /** Tap cadence after page finish, bounded by the capture budget: each tap
     *  first measures the real play element (MEASURE_JS), waits for any
     *  scrollIntoView to settle, re-measures, then taps trusted at the
     *  measured center. Stops once done. */
    private fun scheduleTaps(w: WebView, isDone: () -> Boolean, deadlineMs: Long = 14_500L) {
        fun parseMeasure(result: String?): Triple<Float, Float, String>? {
            val raw = result?.trim()?.trim('"').orEmpty()
            val coords = raw.substringBefore('|')
            val desc = raw.substringAfter('|', "")
            val parts = coords.split(',')
            if (parts.size != 2) return null
            val px = parts[0].toFloatOrNull() ?: return null
            val py = parts[1].toFloatOrNull() ?: return null
            if (px !in 0.03f..0.97f || py !in 0.03f..0.97f) return null
            return Triple(px, py, desc)
        }
        val spots = listOf(
            1200L to (0.5f to 0.32f),
            3400L to (0.5f to 0.5f),
            6200L to (0.5f to 0.32f),
        ).filter { it.first < deadlineMs }
        val startGen = cancelGen.get()
        var diagLogged = false
        for ((delayMs, spot) in spots) {
            postTracked(delayMs) {
                if (isDone() || startGen != cancelGen.get()) return@postTracked
                runCatching {
                    if (!diagLogged) {
                        diagLogged = true
                        w.evaluateJavascript(DIAG_JS) { d ->
                            Logs.log("HeadlessCapture", "sniff tap diag: " + (d ?: "null"))
                        }
                    }
                    w.evaluateJavascript(MEASURE_JS) { result ->
                        if (isDone() || startGen != cancelGen.get()) return@evaluateJavascript
                        val first = parseMeasure(result)
                        postTracked(350L) {
                            if (isDone() || startGen != cancelGen.get()) return@postTracked
                            runCatching {
                                w.evaluateJavascript(MEASURE_JS) { result2 ->
                                    val second = parseMeasure(result2)
                                    val fx = second?.first ?: first?.first ?: spot.first
                                    val fy = second?.second ?: first?.second ?: spot.second
                                    val desc = second?.third ?: first?.third ?: "fallback-spot"
                                    if (!isDone() && startGen == cancelGen.get()) {
                                        Logs.log("HeadlessCapture", "sniff tap fx=$fx fy=$fy target=$desc")
                                        tapWeb(w, fx, fy)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private fun pickEffectiveReferer(
        rawUrl: String,
        reqHdrs: Map<String, String>,
        frameHref: String?,
        fallbackPageUrl: String,
    ): String {
        val mediaHost = runCatching { URI(rawUrl).host?.lowercase(Locale.ROOT) }.getOrNull()
        val headerRef = reqHdrs.entries.firstOrNull { it.key.equals("Referer", true) }?.value
        val frameRef = frameHref?.takeIf { it.startsWith("http", true) }
        val frameHost = frameRef?.let { runCatching { URI(it).host?.lowercase(Locale.ROOT) }.getOrNull() }
        val headerHost = headerRef?.let { runCatching { URI(it).host?.lowercase(Locale.ROOT) }.getOrNull() }
        // Cross-origin iframe embeds (e.g. ravok.buzz inside animesalt.in) often
        // carry the outer parent page in Referer, which causes the CDN to reject
        // video segments while audio/master behave inconsistently. Prefer the
        // player iframe URL whenever it matches the media host.
        if (frameRef != null && mediaHost != null && frameHost == mediaHost && headerHost != mediaHost) {
            return frameRef
        }
        return headerRef ?: frameRef ?: fallbackPageUrl
    }

    private fun isAudioOnlyHlsTrack(url: String, isAdaptive: Boolean): Boolean {
        if (!isAdaptive) return false
        val low = url.lowercase(Locale.ROOT)
        val path = runCatching { URI(url).path?.lowercase(Locale.ROOT) }.getOrNull()
            ?: low.substringBefore('?').substringBefore('#')
        if (path.contains("/audio/") || path.endsWith("/audio.m3u8") || path.endsWith("/audio-only.m3u8") ||
            path.contains("/a/") || path.contains("_audio") || path.contains("-audio") ||
            path.contains("audio_only") || path.endsWith("/a.m3u8") || path.endsWith("/sound.m3u8")
        ) return true
        val q = low.substringAfter('?', "")
        return q.contains("type=audio") || q.contains("rendition=audio") ||
            q.contains("track=audio") || q.contains("media=audio") || q.contains("audio=1")
    }

    private fun headerRichnessScore(headers: Map<String, String>): Int {
        var score = headers.size
        if (headers.keys.any { it.equals("Cookie", true) }) score += 3
        if (headers.keys.any { it.equals("Origin", true) }) score += 2
        if (headers.keys.any { it.equals("Referer", true) }) score += 2
        if (headers.keys.any { it.equals("User-Agent", true) }) score += 1
        return score
    }

    private fun mergeCookieForUrl(
        cookies: CookieManager,
        mediaUrl: String,
        effectiveRef: String?,
        existing: MutableMap<String, String>,
    ) {
        if (existing.keys.any { it.equals("Cookie", true) }) return
        val raw = runCatching { cookies.getCookie(mediaUrl) }.getOrNull()?.takeIf { it.isNotBlank() }
            ?: effectiveRef?.let { ref -> runCatching { cookies.getCookie(ref) }.getOrNull()?.takeIf { it.isNotBlank() } }
        if (!raw.isNullOrBlank()) existing["Cookie"] = raw
    }

    private fun isSuspectAdOrPreview(
        url: String,
        isAdaptive: Boolean,
        pageHost: String?,
        size: Long = 0L,
        vw: Int = 0,
        vh: Int = 0,
        durSec: Double = 0.0,
        adEl: Boolean = false,
    ): Boolean {
        if (adEl) return true
        if (PrismMediaExtractor.isHtmlPageUrl(url) || PrismMediaExtractor.looksLikeAdMedia(url, pageHost)) return true
        if (!isAdaptive) {
            if (size in 1L until PrismMediaExtractor.MIN_VIDEO_MEDIA_BYTES) return true
            if (vw > 0 && vh > 0 && vw <= 400 && vh <= 260) return true
            if (durSec in 0.5..14.0) return true
        }
        return false
    }

    /** Immediately aborts every in-flight headless WebView capture, removes all
     *  pending tap/JS runnables, and destroys every live WebView so Chromium
     *  native RAM stops growing the moment the server page closes. */
    fun cancelAll() {
        cancelGen.incrementAndGet()
        activeRunnables.toList().forEach { r ->
            main.removeCallbacks(r)
        }
        activeRunnables.clear()
        activeSignals.toList().forEach { sig ->
            runCatching { sig.cancel() }
        }
        activeSignals.clear()
        activeWebViews.toList().forEach { wv ->
            destroyWebViewSafely(wv, immediate = true)
        }
        activeWebViews.clear()
    }

    /** Clears dead-host cooldowns (called on explicit fresh-play/refresh). */
    fun clearHostCooldowns() {
        failedHostUntil.clear()
        hostFailCounts.clear()
    }

    fun isHostCoolingDown(url: String?): Boolean {
        val h = url?.let { runCatching { URI(it).host?.lowercase(Locale.ROOT) }.getOrNull() }
            ?.takeIf { it.isNotBlank() } ?: return false
        val until = failedHostUntil[h] ?: return false
        if (System.currentTimeMillis() > until) {
            failedHostUntil.remove(h)
            hostFailCounts.remove(h)
            return false
        }
        return true
    }

    private fun noteHostFailure(host: String?, immediate: Boolean) {
        if (host.isNullOrBlank()) return
        val n = (hostFailCounts[host] ?: 0) + 1
        hostFailCounts[host] = n
        if (immediate || n >= 2) {
            failedHostUntil[host] = System.currentTimeMillis() + HOST_COOLDOWN_MS
            if (failedHostUntil.size > 400) runCatching { failedHostUntil.clear() }
        }
    }

    private fun noteHostSuccess(host: String?) {
        if (host.isNullOrBlank()) return
        failedHostUntil.remove(host)
        hostFailCounts.remove(host)
    }

    private const val NUDGE_JS = """(function(){
  window.__hikariHeadless=true;
  function scanIframes(){
    try{
      if(!window.HikariBridge||!window.HikariBridge.onPrismIframe)return;
      function emitIf(u){
        if(!u)return;
        try{u=new URL(String(u).trim(),location.href).href;}catch(e){return;}
        if(u.indexOf('http')===0)window.HikariBridge.onPrismIframe(u);
      }
      document.querySelectorAll('iframe').forEach(function(f){
        emitIf(f.getAttribute('src')||f.getAttribute('data-src')||f.getAttribute('data-lazy-src')||f.getAttribute('data-url')||'');
      });
      var hostRe=/(?:mxdrop|mixdrop|miixdrop|playmogo|dsvplay|ds2play|doodstream|doods|doood|d000|myvidplay|vide0|abstream|dsplayer|uqload|voe\.sx|earnvids|lulustream|fastream|flixcloud|megacloud|vidcloud|rabbitstream|streamtape|filemoon|streamwish|vidhide|filelions|mp4upload|hubcloud|dailymotion\.com\/embed|\/e\/[a-z0-9_-]{6,})/i;
      document.querySelectorAll('a[href],[data-src],[data-url],[data-embed],[data-video],[data-link],option[value]').forEach(function(el){
        var cand=[el.getAttribute('href'),el.getAttribute('data-src'),el.getAttribute('data-url'),el.getAttribute('data-embed'),el.getAttribute('data-video'),el.getAttribute('data-link'),el.getAttribute('value')];
        for(var i=0;i<cand.length;i++){
          var v=cand[i];
          if(v&&hostRe.test(v))emitIf(v);
        }
      });
    }catch(e){}
  }
  function clickNextServerTab(){
    try{
      if(!window.__hikariSrvClicked)window.__hikariSrvClicked=[];
      var btns=document.querySelectorAll('[data-server],[data-embed],[data-video],[data-src],[data-link],.server-item,.server-btn,.servers button,.servers a,.server-list button,.server-list a,[class*="server" i] button,[class*="player-tab" i],[class*="mirror" i] button');
      for(var i=0;i<btns.length && i<12;i++){
        var b=btns[i];
        if(window.__hikariSrvClicked.indexOf(b)>=0)continue;
        if(b.closest('[class*="ad-"],[class*="_ad"],.ads,.ad,header,nav,footer'))continue;
        var h=(b.getAttribute('href')||'').trim().toLowerCase();
        if(h&&h.indexOf('http')===0&&h.indexOf(location.host)<0&&!/mixdrop|mxdrop|dood|playmogo|flixcloud|stream/i.test(h))continue;
        var t=(b.textContent||'').trim().toLowerCase();
        if(/download|login|register|share|report|comment/.test(t))continue;
        window.__hikariSrvClicked.push(b);
        if(window.__hikariSrvClicked.length>6)return;
        try{b.click();}catch(e){}
        setTimeout(function(){if(window.__hikariPrismScan)window.__hikariPrismScan();scanIframes();},550);
        return;
      }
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
  function clickTargetEpisode(){
    try{
      var ep=String(window.__hikariTargetEp||'').trim();
      if(!ep||window.__hikariEpClicked)return false;
      var exactRe=new RegExp('^(?:ep\\.?|episode)?\\s*0*'+ep.replace(/[.*+?^${'$'}{}()|[\]\\]/g,'\\$&')+'(?:\\b|\\s|$)','i');
      var anyEpRe=/\b(?:ep\.?|episode)\s*0*\d+\b/gi;
      var list=document.querySelectorAll('a,button,[role="button"],[data-ep],[data-episode],[data-number],[class*="ep" i],[class*="episode" i],span,div');
      var bestEl=null;
      for(var i=0;i<list.length;i++){
        var el=list[i];
        var da=el.getAttribute('data-ep')||el.getAttribute('data-episode')||el.getAttribute('data-number')||'';
        var txt=(el.textContent||'').replace(/\s+/g,' ').trim();
        var matchAttr=(da===ep||da===String(parseInt(ep,10)));
        var epBadges=txt.match(anyEpRe);
        if(epBadges&&epBadges.length>1)continue;
        var matchTxt=(txt.length>0&&txt.length<120&&exactRe.test(txt));
        if(matchAttr){bestEl=el;break;}
        if(matchTxt){
          if(!bestEl||txt.length<(bestEl.textContent||'').length)bestEl=el;
        }
      }
      if(bestEl){
        window.__hikariEpClicked=true;
        var clickable=bestEl.closest('a,button,[role="button"],[class*="cursor-pointer"]')||bestEl;
        try{clickable.scrollIntoView({block:'center'});}catch(e){}
        clickable.click();
        setTimeout(function(){if(window.__hikariPrismScan)window.__hikariPrismScan();scanIframes();},600);
        return true;
      }
    }catch(e){}
    return false;
  }
  function go(){
    if(checkGate())return;
    clickTargetEpisode();
    if(window.__hikariPrismScan)window.__hikariPrismScan();
    scanIframes();
    clickNextServerTab();
    try{document.querySelectorAll('video').forEach(function(v){v.muted=true;var p=v.play();if(p&&p.catch)p.catch(function(){});});}catch(e){}
    try{
      var sel=['.vjs-big-play-button','.jw-icon-display','.plyr__control--overlaid','.play-button','#play','.btn-play','[aria-label="Play"]','.fp-ui','.playbtn','.play-btn','.watch-btn','.art-state','.dplayer-play-icon','.age-gate-submit','[data-age-verify]','button.enter','a.enter-btn'];
      sel.forEach(function(s){var b=document.querySelector(s);if(b)b.click();});
      try{
        var fire=function(el){
          try{
            var r=el.getBoundingClientRect();if(r.width<24||r.height<24||r.width>520||r.height>520)return;
            if(el.closest('[class*="ad-"],[class*="_ad"],.ads,.ad,header,nav,footer'))return;
            var cx=r.left+r.width/2,cy=r.top+r.height/2;
            ['pointerdown','mousedown'].forEach(function(ty){el.dispatchEvent(new MouseEvent(ty,{bubbles:true,cancelable:true,clientX:cx,clientY:cy,view:window}));});
            el.click();
            ['pointerup','mouseup','click'].forEach(function(ty){el.dispatchEvent(new MouseEvent(ty,{bubbles:true,cancelable:true,clientX:cx,clientY:cy,view:window}));});
          }catch(e){}
        };
        document.querySelectorAll('[class*="play" i],[id*="play" i],[aria-label*="play" i],[title*="play" i]').forEach(fire);
        document.querySelectorAll('video').forEach(function(v){try{v.scrollIntoView({block:'center'});}catch(e){} fire(v);if(v.parentElement)fire(v.parentElement);});
      }catch(e){}
      if(!document.querySelector('video[src],iframe[src]')){
        document.querySelectorAll('button,a[role="button"],a.btn').forEach(function(el){
          var txt=(el.textContent||'').trim().toLowerCase();
          if(txt==='enter'||txt==='continue'||txt==='agree'||txt==='play'||txt==='watch'||txt==='watch now'||txt==='i am 18+'||txt==="i'm 18 or older"){
            el.click();
          }
        });
      }
    }catch(e){}
  }
  go();setTimeout(go,900);setTimeout(go,2100);setTimeout(go,3600);setTimeout(go,5400);setTimeout(go,7800);setTimeout(go,10200);
})();"""

    /** Best play-target center as "fx,fy|tag.class" (viewport fractions),
     *  measured from the live DOM. Known big-play selectors win first;
     *  ad/header/nav elements are excluded (same zones NUDGE_JS avoids);
     *  the scored fallback prefers large play-ish elements. */
    private const val MEASURE_JS = """(function(){
      function bad(el){try{return !!el.closest('[class*="ad-"],[class*="_ad"],.ads,.ad,header,nav,footer');}catch(e){return false;}}
      function vis(el){try{var r=el.getBoundingClientRect();return r.width>=24&&r.height>=24&&r.top<window.innerHeight&&r.bottom>0&&r.left<window.innerWidth&&r.right>0;}catch(e){return false;}}
      function center(el){var r=el.getBoundingClientRect();var fx=(r.left+r.width/2)/Math.max(1,window.innerWidth);var fy=(r.top+r.height/2)/Math.max(1,window.innerHeight);if(!(fx>0&&fx<1&&fy>0&&fy<1))return null;var d=el.tagName.toLowerCase()+'.'+String(el.className||'').replace(/\s+/g,'.').slice(0,60);return fx.toFixed(3)+','+fy.toFixed(3)+'|'+d;}
      var known=['.vjs-big-play-button','.jw-icon-display','.plyr__control--overlaid','.play-button','#play','[aria-label="Play"]','video'];
      for(var i=0;i<known.length;i++){var k=document.querySelector(known[i]);if(k&&vis(k)&&!bad(k)){try{k.scrollIntoView({block:'center'});}catch(e){}var c=center(k);if(c)return c;}}
      function score(el){
        try{
          if(bad(el)||!vis(el))return -1;
          var r=el.getBoundingClientRect();
          var s=String(el.className||'')+' '+String(el.id||'')+' '+(el.getAttribute('aria-label')||'')+' '+(el.getAttribute('title')||'');
          var sc=r.width*r.height;
          if(/play/i.test(s))sc*=3;
          if(el.tagName==='VIDEO')sc*=4;
          return sc;
        }catch(e){return -1;}
      }
      var best=null,bs=-1;
      document.querySelectorAll('video,[class*="play" i],[id*="play" i],[aria-label*="play" i],button,[role="button"]').forEach(function(el){var sc=score(el);if(sc>bs){bs=sc;best=el;}});
      if(!best)return '0.5,0.320|fallback';
      try{best.scrollIntoView({block:'center'});}catch(e){}
      return center(best)||'0.5,0.320|fallback';
    })()"""

    /** Page state at tap time (once per capture): visibility, viewport,
     *  video count and iframe srcs — distinguishes "no player in DOM" from
     *  "player in a cross-origin iframe JS cannot measure". */
    private const val DIAG_JS = """(function(){var fr=[];document.querySelectorAll('iframe').forEach(function(f){fr.push((f.getAttribute('src')||'').slice(0,120));});return document.visibilityState+' '+window.innerWidth+'x'+window.innerHeight+' videos='+document.querySelectorAll('video').length+' iframes=['+fr.join(' ; ')+']';})()"""

    @SuppressLint("SetJavaScriptEnabled")
    suspend fun capture(
        context: Context,
        pageUrl: String,
        referer: String? = null,
        timeoutMs: Long = 10_000L,
    ): CapturedResult? {
        if (isHostCoolingDown(pageUrl)) return null
        val startGen = cancelGen.get()
        return webSlot.withLock {
            withContext(Dispatchers.Main) {
                if (startGen != cancelGen.get() || isHostCoolingDown(pageUrl)) return@withContext null
                val appCtx = context.applicationContext
                val result = CompletableDeferred<CapturedResult?>()
                activeSignals.add(result)
                var web: WebView? = null
                var pendingProg: Runnable? = null
                val pageHost = runCatching { URI(pageUrl).host?.lowercase(Locale.ROOT) }.getOrNull()
                try {
                    val wv = runCatching { WebView(appCtx) }.getOrNull() ?: return@withContext null
                    web = wv
                    activeWebViews.add(wv)
                    wv.settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        mediaPlaybackRequiresUserGesture = false
                        mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                        loadsImagesAutomatically = true
                        setSupportMultipleWindows(false)
                        javaScriptCanOpenWindowsAutomatically = false
                        userAgentString = runCatching { (appCtx as HikariApp).effectiveWebViewUa() }.getOrElse { Http.UA }
                    }
                    layoutHeadless(wv)
                    val ua = wv.settings.userAgentString.ifBlank { Http.UA }
                    val cookies = CookieManager.getInstance().apply {
                        setAcceptCookie(true)
                        setAcceptThirdPartyCookies(wv, true)
                    }
                    val engine = AdBlocker.currentEngineOrNull() ?: AdBlocker.fastEngine()

                    fun completeWith(rawUrl: String, kind: PrismMediaExtractor.MediaKind, reqHdrs: Map<String, String>, frameHref: String?) {
                        if (result.isCompleted) return
                        val hdrs = LinkedHashMap<String, String>()
                        reqHdrs.forEach { (k, v) -> if (k.isNotBlank() && v.isNotBlank() && !k.equals("Range", true)) hdrs[k] = v }
                        val effectiveRef = pickEffectiveReferer(rawUrl, hdrs, frameHref, pageUrl)
                        hdrs["Referer"] = effectiveRef
                        if (!hdrs.keys.any { it.equals("Origin", true) }) {
                            runCatching { URI(effectiveRef) }.getOrNull()?.let { u ->
                                if (!u.scheme.isNullOrBlank() && !u.authority.isNullOrBlank()) {
                                    hdrs["Origin"] = "${u.scheme}://${u.authority}"
                                }
                            }
                        }
                        if (!hdrs.keys.any { it.equals("User-Agent", true) }) hdrs["User-Agent"] = ua
                        mergeCookieForUrl(cookies, rawUrl, effectiveRef, hdrs)
                        noteHostSuccess(pageHost)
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
                        if (isJsChunkPseudoUrl(rawUrl)) return
                        if (PrismMediaExtractor.isIgnoredMediaUrl(rawUrl) || PrismMediaExtractor.looksLikeAdMedia(rawUrl, pageHost)) return
                        if (PrismMediaExtractor.isHtmlPageUrl(rawUrl)) return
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
                                val vw = o.optInt("vw", 0)
                                val vh = o.optInt("vh", 0)
                                val dur = o.optDouble("dur", 0.0)
                                val adEl = o.optBoolean("adEl", false)
                                val kind = PrismMediaExtractor.classifyMedia(u, mime, "media") ?: return
                                if (kind == PrismMediaExtractor.MediaKind.SEGMENT || kind == PrismMediaExtractor.MediaKind.SUBTITLE) return
                                val isAdaptive = kind == PrismMediaExtractor.MediaKind.HLS ||
                                    kind == PrismMediaExtractor.MediaKind.DASH ||
                                    u.contains(".m3u8", true) || u.contains(".mpd", true)
                                if (isSuspectAdOrPreview(u, isAdaptive, pageHost, size, vw, vh, dur, adEl)) return
                                val frame = o.optString("frameUrl").ifBlank { null }
                                main.post { deliver(u, kind, emptyMap(), frame) }
                            }
                            @JavascriptInterface fun onPrismSubtitle(url: String, lang: String) {}
                            @JavascriptInterface fun onPrismIframe(iframeUrl: String) {}
                            @JavascriptInterface
                            fun onPrismManifest(url: String, body: String) {
                                HlsPlaylistCleaner.putCapturedManifest(url, body)
                            }
                            @JavascriptInterface
                            fun onVerifyGate() {
                                noteHostFailure(pageHost, immediate = true)
                                main.post { if (!result.isCompleted) result.complete(null) }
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
                            if (!request.isForMainFrame && isNonStreamEmbedUrl(u)) {
                                return WebResourceResponse("text/plain", "utf-8", 204, "Blocked", emptyMap(), ByteArrayInputStream(ByteArray(0)))
                            }
                            val h = request.url.host?.trim()?.trimEnd('.')?.lowercase(Locale.ROOT).orEmpty()
                            val isCoreJsCdn = h == "cdn.jsdelivr.net" || h == "code.jquery.com" ||
                                h == "cdnjs.cloudflare.com" || h == "unpkg.com"
                            if (h.isNotEmpty() && engine.enabled && !isCoreJsCdn) {
                                val isMed = PrismMediaExtractor.shouldProbeUrl(u, request.requestHeaders) || AdBlocker.isMediaLike(request)
                                val dec = engine.evaluate(u, h, pageHost, AdBlocker.requestType(request), request.isForMainFrame, false, isMed)
                                if (dec.action == AdBlocker.Action.BLOCK) {
                                    if (!request.isForMainFrame) Logs.log("HeadlessCapture", "sniff blocked iframe: " + u.take(160))
                                    return WebResourceResponse("text/plain", "utf-8", 204, "Blocked", emptyMap(), ByteArrayInputStream(ByteArray(0)))
                                }
                            }
                            if (!PrismMediaExtractor.isIgnoredMediaUrl(u) &&
                                !PrismMediaExtractor.isHtmlPageUrl(u) &&
                                !PrismMediaExtractor.looksLikeAdMedia(u, pageHost)
                            ) {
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
                            view?.evaluateJavascript("(function(){return document.visibilityState+' '+window.innerWidth+'x'+window.innerHeight+' videos='+document.querySelectorAll('video').length+' iframes='+document.querySelectorAll('iframe').length;})()") { diag ->
                                Logs.log("HeadlessCapture", "sniff page diag: " + (diag ?: "null"))
                            }
                            view?.let { scheduleTaps(it, { result.isCompleted }, deadlineMs = 8_000L) }
                        }

                        override fun onReceivedError(
                            view: WebView?,
                            request: WebResourceRequest?,
                            error: android.webkit.WebResourceError?,
                        ) {
                            if (request?.isForMainFrame == true) {
                                val code = error?.errorCode ?: 0
                                val desc = error?.description?.toString().orEmpty()
                                Logs.log("HeadlessCapture", "capture error host=${pageHost ?: "-"} code=$code desc=$desc")
                                if (code == WebViewClient.ERROR_HOST_LOOKUP ||
                                    code == WebViewClient.ERROR_CONNECT ||
                                    code == WebViewClient.ERROR_FAILED_SSL_HANDSHAKE ||
                                    desc.contains("ERR_NAME_NOT_RESOLVED", true) ||
                                    desc.contains("ERR_CONNECTION_REFUSED", true)
                                ) {
                                    noteHostFailure(pageHost, immediate = false)
                                    main.post { if (!result.isCompleted) result.complete(null) }
                                }
                            }
                        }

                        override fun onRenderProcessGone(view: WebView?, detail: RenderProcessGoneDetail?): Boolean {
                            if (!result.isCompleted) result.complete(null)
                            return true
                        }
                    }

                    val navHeaders = referer?.takeIf { it.startsWith("http", true) }?.let { mapOf("Referer" to it) } ?: emptyMap()
                    wv.loadUrl(pageUrl, navHeaders)
                    val out = withTimeoutOrNull(timeoutMs.coerceAtMost(8_500L)) { result.await() }
                    if (out == null) noteHostFailure(pageHost, immediate = !result.isCompleted)
                    out
                } catch (e: CancellationException) {
                    throw e
                } catch (t: Throwable) {
                    noteHostFailure(pageHost, immediate = false)
                    Logs.log("HeadlessCapture", "capture error host=${WebPageShield.hostOf(pageUrl) ?: "-"}: ${t.message}")
                    null
                } finally {
                    activeSignals.remove(result)
                    if (!result.isCompleted) result.cancel()
                    pendingProg?.let { main.removeCallbacks(it) }
                    web?.let { destroyWebViewSafely(it) }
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
        timeoutMs: Long = 10_000L,
    ): PageCapture = webSlot.withLock {
        withContext(Dispatchers.Main) {
            val startGen = cancelGen.get()
            if (startGen != cancelGen.get()) return@withContext PageCapture(emptyList(), emptyList(), emptyList(), false)
            val rawPageUrl = com.hikari.app.data.CloneHosts.rewriteGlobal(pageUrl) ?: pageUrl
            val targetEp = if (rawPageUrl.contains("#hikari-ep=")) {
                rawPageUrl.substringAfter("#hikari-ep=").substringBefore('&').substringBefore('|').trim()
                    .takeIf { it.isNotBlank() }
            } else null
            val effectivePageUrl = rawPageUrl.substringBefore("#hikari-ep=")
            val effectiveRefPage = referer?.substringBefore("#hikari-ep=") ?: effectivePageUrl
            val appCtx = context.applicationContext
            val done = CompletableDeferred<Unit>()
            activeSignals.add(done)
            val streams = java.util.Collections.synchronizedMap(LinkedHashMap<String, CapturedResult>())
            val fallbackLow = java.util.Collections.synchronizedMap(LinkedHashMap<String, CapturedResult>())
            val iframes = java.util.Collections.synchronizedSet(LinkedHashSet<String>())
            val subtitles = java.util.Collections.synchronizedMap(LinkedHashMap<String, Pair<String, String>>())
            val needsVerify = java.util.concurrent.atomic.AtomicBoolean(false)
            val hardError = java.util.concurrent.atomic.AtomicBoolean(false)
            var web: WebView? = null
            var settleTask: Runnable? = null
            var settleIsStream = false

            fun scheduleSettle(delayMs: Long = MULTI_SETTLE_MS, fromStream: Boolean = true, forceDebounce: Boolean = false) {
                if (done.isCompleted) return
                if (settleTask != null) {
                    if (!forceDebounce && (!fromStream || settleIsStream)) return
                    settleTask?.let { main.removeCallbacks(it) }
                    settleTask = null
                }
                settleIsStream = settleIsStream || fromStream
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
                activeWebViews.add(wv)
                wv.settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    mediaPlaybackRequiresUserGesture = false
                    mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                    loadsImagesAutomatically = true
                    setSupportMultipleWindows(false)
                    javaScriptCanOpenWindowsAutomatically = false
                    userAgentString = runCatching { (appCtx as HikariApp).effectiveWebViewUa() }.getOrElse { Http.UA }
                }
                layoutHeadless(wv)
                val ua = wv.settings.userAgentString.ifBlank { Http.UA }
                val cookies = CookieManager.getInstance().apply {
                    setAcceptCookie(true)
                    setAcceptThirdPartyCookies(wv, true)
                }
                val engine = AdBlocker.currentEngineOrNull() ?: AdBlocker.fastEngine()
                val pageHost = runCatching { URI(effectivePageUrl).host?.lowercase(Locale.ROOT) }.getOrNull()

                fun recordStream(
                    rawUrl: String,
                    kind: PrismMediaExtractor.MediaKind,
                    reqHdrs: Map<String, String>,
                    frameHref: String?,
                    lowConfidence: Boolean = false,
                ) {
                    if (done.isCompleted) return
                    val u = com.hikari.app.data.CloneHosts.rewriteGlobal(rawUrl) ?: rawUrl
                    if (isJsChunkPseudoUrl(u)) return
                    if (PrismMediaExtractor.isIgnoredMediaUrl(u) ||
                        PrismMediaExtractor.isHtmlPageUrl(u) ||
                        PrismMediaExtractor.looksLikeAdMedia(u, pageHost)
                    ) return
                    if (kind == PrismMediaExtractor.MediaKind.SEGMENT || kind == PrismMediaExtractor.MediaKind.SUBTITLE) return
                    val hdrs = LinkedHashMap<String, String>()
                    reqHdrs.forEach { (k, v) -> if (k.isNotBlank() && v.isNotBlank() && !k.equals("Range", true)) hdrs[k] = v }
                    val effectiveRef = pickEffectiveReferer(u, hdrs, frameHref, effectivePageUrl)
                    hdrs["Referer"] = effectiveRef
                    if (!hdrs.keys.any { it.equals("Origin", true) }) {
                        runCatching { URI(effectiveRef) }.getOrNull()?.let { parsed ->
                            if (!parsed.scheme.isNullOrBlank() && !parsed.authority.isNullOrBlank()) {
                                hdrs["Origin"] = "${parsed.scheme}://${parsed.authority}"
                            }
                        }
                    }
                    if (!hdrs.keys.any { it.equals("User-Agent", true) }) hdrs["User-Agent"] = ua
                    mergeCookieForUrl(cookies, u, effectiveRef, hdrs)
                    val isAdaptive = kind == PrismMediaExtractor.MediaKind.HLS ||
                        kind == PrismMediaExtractor.MediaKind.DASH ||
                        u.contains(".m3u8", true) ||
                        u.contains(".mpd", true)
                    val qStr = PrismMediaExtractor.qualityFromUrl(u)
                    val qH = PrismMediaExtractor.qualityHeight(qStr)
                    val item = CapturedResult(
                        url = u,
                        headers = hdrs,
                        isM3u8 = kind == PrismMediaExtractor.MediaKind.HLS || u.contains(".m3u8", true),
                        isMpd = kind == PrismMediaExtractor.MediaKind.DASH || u.contains(".mpd", true),
                        quality = qStr,
                    )
                    // 240p/low-confidence clips and split audio-only HLS sub-playlists stay in
                    // reserve and never prematurely trigger settle ahead of master/video manifests.
                    if ((!isAdaptive && (lowConfidence || qH in 1..240)) || isAudioOnlyHlsTrack(u, isAdaptive)) {
                        if (fallbackLow.size < 4) fallbackLow.putIfAbsent(u, item)
                        return
                    }
                    var isNewStream = false
                    synchronized(streams) {
                        val prev = streams[u]
                        if (prev == null) {
                            if (streams.size < 20) {
                                streams[u] = item
                                isNewStream = true
                            }
                        } else if (headerRichnessScore(item.headers) > headerRichnessScore(prev.headers)) {
                            streams[u] = prev.copy(headers = item.headers)
                        }
                    }
                    if (isAdaptive) {
                        scheduleSettle(MULTI_SETTLE_MS, fromStream = true, forceDebounce = isNewStream)
                    } else {
                        scheduleSettle(PROGRESSIVE_SETTLE_MS, fromStream = false, forceDebounce = isNewStream)
                    }
                }

                fun recordIframe(rawIframe: String) {
                    if (done.isCompleted || iframes.size >= 12) return
                    val u = com.hikari.app.data.CloneHosts.rewriteGlobal(rawIframe.trim()) ?: rawIframe.trim()
                    if (!u.startsWith("http://", true) && !u.startsWith("https://", true)) return
                    if (u.contains("challenges.cloudflare.com", true) || u.contains("recaptcha", true) || u.contains("hcaptcha", true)) {
                        needsVerify.set(true)
                        if (!done.isCompleted) done.complete(Unit)
                        return
                    }
                    val h = runCatching { URI(u).host?.lowercase(Locale.ROOT) }.getOrNull().orEmpty()
                    if (h.isBlank() || isNonStreamEmbedUrl(u) || PrismMediaExtractor.looksLikeAdMedia(u, pageHost)) return
                    if (iframes.add(u)) {
                        // Extend wait slightly only if no stream is confirmed yet; still lets server tabs reveal mirrors.
                        scheduleSettle(PROGRESSIVE_SETTLE_MS, fromStream = false, forceDebounce = streams.isEmpty())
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
                            val vw = o.optInt("vw", 0)
                            val vh = o.optInt("vh", 0)
                            val dur = o.optDouble("dur", 0.0)
                            val adEl = o.optBoolean("adEl", false)
                            if (adEl) return
                            val kind = PrismMediaExtractor.classifyMedia(u, mime, "media") ?: return
                            if (kind == PrismMediaExtractor.MediaKind.SEGMENT || kind == PrismMediaExtractor.MediaKind.SUBTITLE) return
                            val isAdaptive = kind == PrismMediaExtractor.MediaKind.HLS ||
                                kind == PrismMediaExtractor.MediaKind.DASH ||
                                u.contains(".m3u8", true) || u.contains(".mpd", true)
                            if (!isAdaptive && size in 1L until PrismMediaExtractor.MIN_VIDEO_MEDIA_BYTES) return
                            if (!isAdaptive && vw > 0 && vh > 0 && vw <= 400 && vh <= 260) return
                            val lowConf = !isAdaptive && (dur in 0.5..14.0)
                            val frame = o.optString("frameUrl").ifBlank { null }
                            main.post { recordStream(u, kind, emptyMap(), frame, lowConfidence = lowConf) }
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
                        fun onPrismManifest(url: String, body: String) {
                            HlsPlaylistCleaner.putCapturedManifest(url, body)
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
                        if (!request.isForMainFrame && isNonStreamEmbedUrl(u)) {
                            return WebResourceResponse("text/plain", "utf-8", 204, "Blocked", emptyMap(), ByteArrayInputStream(ByteArray(0)))
                        }
                        val h = request.url.host?.trim()?.trimEnd('.')?.lowercase(Locale.ROOT).orEmpty()
                        val isCoreJsCdn = h == "cdn.jsdelivr.net" || h == "code.jquery.com" ||
                            h == "cdnjs.cloudflare.com" || h == "unpkg.com"
                        if (h.isNotEmpty() && engine.enabled && !isCoreJsCdn) {
                            val isMed = PrismMediaExtractor.shouldProbeUrl(u, request.requestHeaders) || AdBlocker.isMediaLike(request)
                            val dec = engine.evaluate(u, h, pageHost, AdBlocker.requestType(request), request.isForMainFrame, false, isMed)
                            if (dec.action == AdBlocker.Action.BLOCK) {
                                if (!request.isForMainFrame) Logs.log("HeadlessCapture", "sniff blocked iframe: " + u.take(160))
                                return WebResourceResponse("text/plain", "utf-8", 204, "Blocked", emptyMap(), ByteArrayInputStream(ByteArray(0)))
                            }
                        }
                        if (!PrismMediaExtractor.isIgnoredMediaUrl(u) &&
                            !PrismMediaExtractor.isHtmlPageUrl(u) &&
                            !PrismMediaExtractor.looksLikeAdMedia(u, pageHost)
                        ) {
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
                            if (targetEp != null) {
                                view?.evaluateJavascript("window.__hikariTargetEp=${JSONObject.quote(targetEp)};", null)
                            }
                            view?.evaluateJavascript(PrismMediaExtractor.PRISM_SNIFFER_JS, null)
                            view?.evaluateJavascript(NUDGE_JS, null)
                        }
                        view?.evaluateJavascript("(function(){return document.visibilityState+' '+window.innerWidth+'x'+window.innerHeight+' videos='+document.querySelectorAll('video').length+' iframes='+document.querySelectorAll('iframe').length;})()") { diag ->
                            Logs.log("HeadlessCapture", "sniff page diag: " + (diag ?: "null"))
                        }
                        view?.let { scheduleTaps(it, { done.isCompleted }, deadlineMs = (timeoutMs - 1_500L).coerceAtLeast(3_000L)) }
                    }

                    override fun onReceivedError(
                        view: WebView?,
                        request: WebResourceRequest?,
                        error: android.webkit.WebResourceError?,
                    ) {
                        if (request?.isForMainFrame == true) {
                            val code = error?.errorCode ?: 0
                            val desc = error?.description?.toString().orEmpty()
                            Logs.log("HeadlessCapture", "page mainFrame error host=${pageHost ?: "-"} code=$code desc=$desc")
                            if (code == WebViewClient.ERROR_HOST_LOOKUP ||
                                code == WebViewClient.ERROR_CONNECT ||
                                code == WebViewClient.ERROR_FAILED_SSL_HANDSHAKE ||
                                desc.contains("ERR_NAME_NOT_RESOLVED", true) ||
                                desc.contains("ERR_CONNECTION_REFUSED", true)
                            ) {
                                hardError.set(true)
                                noteHostFailure(pageHost, immediate = false)
                                main.post { if (!done.isCompleted) done.complete(Unit) }
                            }
                        }
                    }

                    override fun onRenderProcessGone(view: WebView?, detail: RenderProcessGoneDetail?): Boolean {
                        if (!done.isCompleted) done.complete(Unit)
                        return true
                    }
                }

                val navHeaders = effectiveRefPage.takeIf { it.startsWith("http", true) }
                    ?.let { mapOf("Referer" to it) } ?: emptyMap()
                wv.loadUrl(effectivePageUrl, navHeaders)
                withTimeoutOrNull(timeoutMs) { done.await() }
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                Logs.log("HeadlessCapture", "page extract error host=${WebPageShield.hostOf(pageUrl) ?: "-"}: ${t.message}")
            } finally {
                activeSignals.remove(done)
                if (!done.isCompleted) done.cancel()
                settleTask?.let { main.removeCallbacks(it) }
                web?.let { destroyWebViewSafely(it) }
            }
            val primaryStreams = synchronized(streams) { streams.values.toList() }
            val pickedStreams = if (primaryStreams.isNotEmpty()) {
                primaryStreams
            } else {
                synchronized(fallbackLow) { fallbackLow.values.toList() }
            }.sortedWith(
                compareBy<CapturedResult>(
                    { if (it.isM3u8 || it.isMpd) 0 else 1 },
                    { -(PrismMediaExtractor.qualityHeight(it.quality)) },
                ),
            )
            val res = PageCapture(
                streams = pickedStreams,
                iframes = synchronized(iframes) { iframes.toList() },
                subtitles = synchronized(subtitles) { subtitles.values.toList() },
                needsVerification = needsVerify.get(),
                hardError = hardError.get(),
            )
            Logs.log(
                "HeadlessCapture",
                "page host=${WebPageShield.hostOf(pageUrl) ?: "-"} streams=${res.streams.size} iframes=${res.iframes.size} verify=${res.needsVerification} hardErr=${res.hardError}",
            )
            res
        }
    }

    /** Loads [pageUrl] inside an off-screen WebView with ad-blocking enabled and
     *  returns the rendered DOM HTML once JS finishes hydrating (for Auto-Site catalogs). */
    @SuppressLint("SetJavaScriptEnabled")
    suspend fun captureRenderedHtml(
        context: Context,
        pageUrl: String,
        timeoutMs: Long = 10_000L,
    ): String? {
        val startGen = cancelGen.get()
        if (startGen != cancelGen.get()) return null
        val effectivePageUrl = com.hikari.app.data.CloneHosts.rewriteGlobal(pageUrl) ?: pageUrl
        inFlightHtml[effectivePageUrl]?.let { existing ->
            return withTimeoutOrNull(timeoutMs + 2_000L) {
                runCatching { existing.await() }.getOrNull()
            }
        }
        val mine = CompletableDeferred<String?>()
        val raced = inFlightHtml.putIfAbsent(effectivePageUrl, mine)
        if (raced != null) {
            return withTimeoutOrNull(timeoutMs + 2_000L) {
                runCatching { raced.await() }.getOrNull()
            }
        }
        var htmlResult: String? = null
        return try {
            htmlResult = webSlot.withLock {
                withContext(Dispatchers.Main) {
                    if (startGen != cancelGen.get()) return@withContext null
                    val appCtx = context.applicationContext
                    val done = CompletableDeferred<String?>()
                    activeSignals.add(done)
                    var web: WebView? = null
                    var snapTask: Runnable? = null
                    try {
                        val wv = runCatching { WebView(appCtx) }.getOrNull() ?: return@withContext null
                        web = wv
                        activeWebViews.add(wv)
                        wv.settings.apply {
                            javaScriptEnabled = true
                            domStorageEnabled = true
                            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                            loadsImagesAutomatically = false
                            blockNetworkImage = true
                            mediaPlaybackRequiresUserGesture = true
                            setSupportMultipleWindows(false)
                            javaScriptCanOpenWindowsAutomatically = false
                            userAgentString = runCatching { (appCtx as HikariApp).effectiveWebViewUa() }.getOrElse { Http.UA }
                        }
                        CookieManager.getInstance().apply {
                            setAcceptCookie(true)
                            setAcceptThirdPartyCookies(wv, true)
                        }
                        val engine = AdBlocker.currentEngineOrNull() ?: AdBlocker.fastEngine()
                        val pageHost = runCatching { URI(effectivePageUrl).host?.lowercase(Locale.ROOT) }.getOrNull()

                        wv.webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                                val scheme = request?.url?.scheme?.lowercase(Locale.ROOT)
                                return scheme != "http" && scheme != "https"
                            }

                            override fun shouldInterceptRequest(view: WebView?, request: WebResourceRequest): WebResourceResponse? {
                                val u = request.url.toString()
                                val scheme = request.url.scheme?.lowercase(Locale.ROOT) ?: return null
                                if (scheme != "http" && scheme != "https") return null
                                val secDest = request.requestHeaders["Sec-Fetch-Dest"]?.lowercase(Locale.ROOT).orEmpty()
                                val low = u.substringBefore('?').lowercase(Locale.ROOT)
                                // Skip heavy video/audio/font payloads while snapshotting DOM HTML.
                                if (!request.isForMainFrame && (
                                    secDest == "video" || secDest == "audio" || secDest == "font" ||
                                    low.endsWith(".mp4") || low.endsWith(".m3u8") || low.endsWith(".mpd") ||
                                    low.endsWith(".webm") || low.endsWith(".woff2") || low.endsWith(".woff") ||
                                    low.endsWith(".ttf")
                                )) {
                                    return WebResourceResponse("text/plain", "utf-8", 204, "Skipped", emptyMap(), ByteArrayInputStream(ByteArray(0)))
                                }
                                val h = request.url.host?.trim()?.trimEnd('.')?.lowercase(Locale.ROOT).orEmpty()
                                if (h.isNotEmpty() && engine.enabled) {
                                    val dec = engine.evaluate(u, h, pageHost, AdBlocker.requestType(request), request.isForMainFrame, false, false)
                                    if (dec.action == AdBlocker.Action.BLOCK) {
                                        return WebResourceResponse("text/plain", "utf-8", 204, "Blocked", emptyMap(), ByteArrayInputStream(ByteArray(0)))
                                    }
                                }
                                return null
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                if (done.isCompleted) return
                                snapTask?.let { main.removeCallbacks(it) }
                                val finishedAt = System.currentTimeMillis()
                                val detailLikePage = effectivePageUrl.contains("/watch/", true) ||
                                    effectivePageUrl.contains("/anime/", true) ||
                                    effectivePageUrl.contains("/series/", true) ||
                                    effectivePageUrl.contains("/show/", true) ||
                                    effectivePageUrl.contains("/title/", true) ||
                                    effectivePageUrl.contains("/drama/", true) ||
                                    effectivePageUrl.contains("/episode/", true)
                                val readyJs = """(function(){
                                  try{
                                    var b=document.body;
                                    if(!b)return '0';
                                    var txt=(b.innerText||'').trim();
                                    var eps=document.querySelectorAll('[data-ep],[data-episode],[data-number],a[href*="ep="],a[href*="episode"]').length;
                                    var epMatches=(txt.match(/\b(?:EP|Episode)\s*0*\d+/gi)||[]).length;
                                    var imgs=document.querySelectorAll('a[href] img').length;
                                    var bgCards=document.querySelectorAll('a[href] [style*="background-image"],[class*="card"] a[href],[class*="video"] a[href],[class*="item"] a[href],a[href*="/watch/"],a[href*="/u/watch/"],a[href*="/video/"],a[href*="/anime/"],a[href*="/movie/"]').length;
                                    var domLen=(b.innerHTML||'').length;
                                    var stable=(window.__hikariLastLen===domLen && domLen>1200);
                                    window.__hikariLastLen=domLen;
                                    if(eps>=1||epMatches>=1||imgs>=6||bgCards>=5)return '1';
                                    if(txt.length>=400 && (bgCards>=2||imgs>=2||stable) && document.querySelectorAll('[class*="skeleton"],[class*="spinner"],.loading').length===0)return '2';
                                    return '0';
                                  }catch(e){return '1';}
                                })()"""
                                fun snapshotNow() {
                                    if (done.isCompleted) return
                                    view?.evaluateJavascript("(function(){return document.documentElement?document.documentElement.outerHTML:'';})()") { raw ->
                                        val decoded = runCatching {
                                            if (raw.isNullOrBlank() || raw == "null") null
                                            else org.json.JSONTokener(raw).nextValue() as? String
                                        }.getOrNull()
                                        if (!done.isCompleted) done.complete(decoded)
                                    }
                                }
                                fun pollReady() {
                                    if (done.isCompleted) return
                                    val elapsed = System.currentTimeMillis() - finishedAt
                                    if (elapsed >= 6_500L) {
                                        snapshotNow()
                                        return
                                    }
                                    val textSettleMs = if (detailLikePage) 3_400L else 3_600L
                                    view?.evaluateJavascript(readyJs) { res ->
                                        if (done.isCompleted) return@evaluateJavascript
                                        val code = res?.trim('"')
                                        if (code == "1" || (code == "2" && elapsed >= textSettleMs)) {
                                            val settle = Runnable { snapshotNow() }
                                            snapTask = settle
                                            main.postDelayed(settle, 250L)
                                        } else {
                                            val next = Runnable { pollReady() }
                                            snapTask = next
                                            main.postDelayed(next, 320L)
                                        }
                                    }
                                }
                                val initial = Runnable { pollReady() }
                                snapTask = initial
                                main.postDelayed(initial, 550L)
                            }

                            override fun onReceivedError(
                                view: WebView?,
                                request: WebResourceRequest?,
                                error: android.webkit.WebResourceError?,
                            ) {
                                if (request?.isForMainFrame == true) {
                                    val code = error?.errorCode ?: 0
                                    val desc = error?.description?.toString().orEmpty()
                                    if (code == WebViewClient.ERROR_HOST_LOOKUP ||
                                        code == WebViewClient.ERROR_CONNECT ||
                                        code == WebViewClient.ERROR_FAILED_SSL_HANDSHAKE ||
                                        desc.contains("ERR_NAME_NOT_RESOLVED", true) ||
                                        desc.contains("ERR_CONNECTION_REFUSED", true)
                                    ) {
                                        if (!done.isCompleted) done.complete(null)
                                    }
                                }
                            }

                            override fun onRenderProcessGone(view: WebView?, detail: RenderProcessGoneDetail?): Boolean {
                                if (!done.isCompleted) done.complete(null)
                                return true
                            }
                        }
                        wv.loadUrl(effectivePageUrl)
                        withTimeoutOrNull(timeoutMs) { done.await() }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (t: Throwable) {
                        Logs.log("HeadlessCapture", "renderedHtml error host=${WebPageShield.hostOf(pageUrl) ?: "-"}: ${t.message}")
                        null
                    } finally {
                        activeSignals.remove(done)
                        if (!done.isCompleted) done.cancel()
                        snapTask?.let { main.removeCallbacks(it) }
                        web?.let { destroyWebViewSafely(it) }
                    }
                }
            }
            htmlResult
        } finally {
            inFlightHtml.remove(effectivePageUrl, mine)
            if (!mine.isCompleted) mine.complete(htmlResult)
        }
    }
}
