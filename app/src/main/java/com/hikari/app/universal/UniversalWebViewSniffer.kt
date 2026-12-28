// SPDX-License-Identifier: GPL-3.0-or-later
package com.hikari.app.universal

import android.annotation.SuppressLint
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.webkit.CookieManager
import com.hikari.app.data.Logs
import android.webkit.JavascriptInterface
import android.webkit.JsPromptResult
import android.webkit.JsResult
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import org.jsoup.Jsoup
import java.io.ByteArrayInputStream
import java.net.URI
import java.util.Collections
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

data class SniffedMediaCandidate(
    val url: String,
    val referer: String,
    val headers: Map<String, String> = emptyMap(),
    val isSubtitle: Boolean = false,
    val serverLabel: String = "",
    val formatHint: String = "",
    val fromNetworkIntercept: Boolean = false
)

data class SniffedIframeCandidate(
    val url: String,
    val serverLabel: String = "",
    val pageUrl: String = ""
)

data class WebViewSniffResult(
    val media: List<SniffedMediaCandidate> = emptyList(),
    val subtitles: List<SniffedMediaCandidate> = emptyList(),
    val discoveredIframes: List<String> = emptyList(),
    val iframeCandidates: List<SniffedIframeCandidate> = emptyList(),
    val discoveredServers: List<String> = emptyList(),
    val finalUrl: String = ""
)

data class RenderedDomResult(
    val html: String,
    val finalUrl: String,
    val cookies: String = ""
)

/**
 * Production headless Chromium (Android WebView) Multi-Server Stream Sniffer & SPA Renderer (v6).
 *
 * Completely invisible background extractor (zero UI attached):
 * - Tamper-safe interception: preserves `[nativecode]` integrity on JS globals and supports
 *   pure native-layer `shouldInterceptRequest` + iframe-host wrapping for anti-tamper embeds
 *   (AbyssPlayer, AbyssCDN, HydraX, TurboVidHLS, MegaPlay, VidWish).
 * - Real Android `MotionEvent` trusted gesture taps (`dispatchTrustedCenterTap`) so
 *   click-to-play overlays requiring `isTrusted === true` unlock direct CDN manifests in background.
 * - Zero-loss timeout handling & NonCancellable WebView teardown on the Main thread.
 * - Delayed AJAX Server Discovery & All-Server Cycling across up to 12 servers per episode.
 */
class UniversalWebViewSniffer constructor(
    private val context: Context
) {
    private val webViewMutex get() = com.hikari.app.web.HeadlessCapture.globalWebViewMutex

    companion object {
        private const val CHROME_MOBILE_UA =
            "Mozilla/5.0 (Linux; Android 14; Pixel 8 Pro) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/134.0.0.0 Mobile Safari/537.36"
        private const val CHROME_DESKTOP_UA =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/134.0.0.0 Safari/537.36"

        /** Scrolls to the page bottom (triggering infinite-scroll chapter
         *  pagination and intersection-lazy images) and promotes lazy
         *  data-* image sources into real src attributes. */
        private const val SCROLL_AND_PROMOTE_JS = """
            (function(){try{
              var vh=window.innerHeight||720;
              var moved=0;
              function stepContainer(el){
                try{
                  if(!el)return;
                  var sh=el.scrollHeight||0, ch=el.clientHeight||0;
                  if(sh>ch+40){
                    var max=sh-ch;
                    var cur=el.scrollTop||0;
                    if(cur<max-4){
                      var next=Math.min(max, cur+Math.max(Math.floor(ch*0.98),240));
                      el.scrollTop=next;
                      try{el.dispatchEvent(new Event('scroll'));}catch(e){}
                      moved++;
                    }
                  }
                }catch(e){}
              }
              // Window / document scroll (regular long pages)
              var de=document.documentElement, body=document.body;
              var winMax=Math.max(0, Math.max(body?body.scrollHeight:0, de?de.scrollHeight:0)-vh);
              var wy=window.scrollY||window.pageYOffset||0;
              if(wy<winMax-4){
                window.scrollTo(0, Math.min(winMax, wy+Math.max(Math.floor(vh*0.98),240)));
                moved++;
              }
              // Inner scroll containers (Comix/webtoon readers use .rpage-main
              // or a custom overflow:auto box, so window scrolling does nothing)
              if(de)stepContainer(de);
              if(body)stepContainer(body);
              var all=document.querySelectorAll('*');
              var limit=Math.min(all.length, 1800);
              for(var i=0;i<limit;i++){
                var el=all[i];
                if(!el||el===de||el===body)continue;
                if(el.scrollHeight>el.clientHeight+40 && el.clientHeight>=120){
                  try{
                    var cs=getComputedStyle(el);
                    if(cs && (cs.visibility==='hidden' || cs.display==='none'))continue;
                  }catch(e){}
                  stepContainer(el);
                }
              }
              var imgs=document.querySelectorAll('img');
              for(var j=0;j<imgs.length;j++){
                var im=imgs[j];
                var d=im.getAttribute('data-src')||im.getAttribute('data-original')||im.getAttribute('data-lazy-src')||im.getAttribute('data-url')||im.getAttribute('data-full')||'';
                if(d && (!im.src || im.src.indexOf('data:')===0 || im.src.length<24)){try{im.src=d;}catch(e){}}
                try{im.loading='eager';}catch(e){}
              }
              return 'scrolled:'+moved;
            }catch(e){return 'err:'+e}})()
        """

        /** Count of plausibly-real reader page images currently in the DOM
         *  (http src with an image extension, excluding logo/avatar/icon
         *  chrome). Used to wait until a JS-mounted reader actually
         *  materialized its pages instead of snapshotting placeholders. */
        private const val READER_IMG_COUNT_JS = """
            (function(){try{
              var imgs=document.querySelectorAll('img');var n=0;
              for(var i=0;i<imgs.length;i++){
                var im=imgs[i];var u=im.currentSrc||im.src||'';
                if(u.indexOf('http')!==0)continue;
                var cn=((im.className&&im.className.baseVal!==undefined)?im.className.baseVal:(im.className||''))+' '+(im.id||'')+' '+(im.alt||'');
                if(/logo|avatar|icon|banner|sponsor|promo|advert|gotaku|badge|thumb|cover/i.test(cn + ' ' + u))continue;
                if(im.naturalWidth > 0 && im.naturalHeight > 0){
                  if(im.naturalWidth < 240 || im.naturalHeight < 240)continue;
                  if(im.naturalWidth > im.naturalHeight * 2.1)continue;
                }
                if(/rpage-page|page-img|chapter-img|comic-page|reader-img|reading-content|webtoon/i.test(cn)){n++;continue;}
                if(!/\.(jpg|jpeg|png|webp|avif)(\?|#|$)/i.test(u.split('#')[0]))continue;
                n++;
              }
              return ''+n;
            }catch(e){return '0';}})()
        """

        /** Pagination state of JS-paginated lists ("Showing X to Y of Z
         *  items" footers with numbered page buttons): current range, total
         *  items, current page number and whether a next page exists. */
        private const val PAGINATION_STATE_JS = """
            (function(){try{
              var out={from:0,to:0,total:0,current:0,hasNext:false,url:location.href};
              var txt=document.body?document.body.innerText:'';
              var m=txt.match(/Showing\s+(\d+)\s+to\s+(\d+)\s+of\s+(\d+)\s+items/i);
              if(m){out.from=+m[1];out.to=+m[2];out.total=+m[3];}
              function vis(el){if(!el)return false;var r=el.getBoundingClientRect();return r.width>0&&r.height>0;}
              function num(t){var x=parseInt((t||'').trim(),10);return isNaN(x)?0:x;}
              function clsOf(el){return (el.className&&el.className.baseVal!==undefined)?el.className.baseVal:(el.className||'');}
              function disabled(el){return !el||el.disabled||el.getAttribute('aria-disabled')==='true'||/(^|[^a-z0-9])(disabled|is-disabled)([^a-z0-9]|$)/i.test(clsOf(el));}
              var btns=[];var seen={};
              function collect(scope){
                if(!scope||!scope.querySelectorAll)return;
                var els=scope.querySelectorAll('a,button,[role="button"]');
                for(var k=0;k<els.length;k++){
                  var el=els[k];
                  var key=el.tagName+':'+(el.textContent||'').trim()+':'+(el.getAttribute('aria-label')||'')+':'+(el.getAttribute('href')||'');
                  if(seen[key])continue;seen[key]=1;btns.push(el);
                }
              }
              var sels=['[class*="pag" i]','[class*="mchap" i]','nav[aria-label*="pag" i]','footer','body'];
              for(var si=0;si<sels.length;si++){
                var nodes=document.querySelectorAll(sels[si]);
                for(var sj=0;sj<nodes.length;sj++)collect(nodes[sj]);
                if(btns.length>80)break;
              }
              for(var b=0;b<btns.length;b++){
                var el2=btns[b];
                var ac=el2.getAttribute('aria-current');
                if(ac==='page'||ac==='true'||/(active|current|selected)/i.test(clsOf(el2))){
                  var cn=num(el2.textContent);
                  if(cn>0){out.current=cn;break;}
                }
              }
              if(!out.current){
                var um=location.search.match(/[?&](?:page|paged|p)=(\d+)/i);
                if(um)out.current=+um[1];
                else {
                  var pm=location.pathname.match(/\/page\/(\d+)/i);
                  if(pm)out.current=+pm[1];
                }
              }
              var target=out.current>0?out.current+1:0;
              var bestNum=0;
              for(var b2=0;b2<btns.length;b2++){
                var e2=btns[b2];
                if(!vis(e2)||disabled(e2))continue;
                var t2=(e2.textContent||'').trim();
                var al=(e2.getAttribute('aria-label')||'');
                var rel=(e2.getAttribute('rel')||'');
                var href=(e2.getAttribute('href')||'').trim();
                if(/^#/.test(href)||/^javascript:/i.test(href)){}
                else if((/next/i.test(al)||/next/i.test(rel)||/^(next|next page|›|»|→|>)$/i.test(t2))){
                  out.hasNext=true;break;
                }
                var n2=num(t2);
                if(n2>=2){
                  if(target>0&&n2===target){out.hasNext=true;break;}
                  if(target===0&&(bestNum===0||n2<bestNum))bestNum=n2;
                  if(target>0&&n2>out.current&&(bestNum===0||n2<bestNum))bestNum=n2;
                }
              }
              if(!out.hasNext&&bestNum>0)out.hasNext=true;
              return JSON.stringify(out);
            }catch(e){return JSON.stringify({from:0,to:0,total:0,current:0,hasNext:false,url:''});}})()
        """

        /** Clicks the next-page control discovered by the same logic as
         *  PAGINATION_STATE_JS. Returns "clicked:<page>" or "none". */
        private const val PAGINATION_CLICK_NEXT_JS = """
            (function(){try{
              function vis(el){if(!el)return false;var r=el.getBoundingClientRect();return r.width>0&&r.height>0;}
              function num(t){var x=parseInt((t||'').trim(),10);return isNaN(x)?0:x;}
              function clsOf(el){return (el.className&&el.className.baseVal!==undefined)?el.className.baseVal:(el.className||'');}
              function disabled(el){return !el||el.disabled||el.getAttribute('aria-disabled')==='true'||/(^|[^a-z0-9])(disabled|is-disabled)([^a-z0-9]|$)/i.test(clsOf(el));}
              var btns=[];var seen={};
              function collect(scope){
                if(!scope||!scope.querySelectorAll)return;
                var els=scope.querySelectorAll('a,button,[role="button"]');
                for(var k=0;k<els.length;k++){
                  var el=els[k];
                  var key=el.tagName+':'+(el.textContent||'').trim()+':'+(el.getAttribute('aria-label')||'')+':'+(el.getAttribute('href')||'');
                  if(seen[key])continue;seen[key]=1;btns.push(el);
                }
              }
              var sels=['[class*="pag" i]','[class*="mchap" i]','nav[aria-label*="pag" i]','footer','body'];
              for(var si=0;si<sels.length;si++){
                var nodes=document.querySelectorAll(sels[si]);
                for(var sj=0;sj<nodes.length;sj++)collect(nodes[sj]);
                if(btns.length>80)break;
              }
              var current=0;
              for(var b=0;b<btns.length;b++){
                var el2=btns[b];
                var ac=el2.getAttribute('aria-current');
                if(ac==='page'||ac==='true'||/(active|current|selected)/i.test(clsOf(el2))){
                  var cn=num(el2.textContent);
                  if(cn>0){current=cn;break;}
                }
              }
              if(!current){
                var um=location.search.match(/[?&](?:page|paged|p)=(\d+)/i);
                if(um)current=+um[1];
                else {
                  var pm=location.pathname.match(/\/page\/(\d+)/i);
                  if(pm)current=+pm[1];
                }
              }
              var target=current>0?current+1:0;
              var numbered=null,numberedNum=0;
              var fallback=null;
              for(var b2=0;b2<btns.length;b2++){
                var e2=btns[b2];
                if(!vis(e2)||disabled(e2))continue;
                var t2=(e2.textContent||'').trim();
                var al=(e2.getAttribute('aria-label')||'');
                var rel=(e2.getAttribute('rel')||'');
                var n2=num(t2);
                if(target>0&&n2===target){e2.scrollIntoView({block:'center'});e2.click();return 'clicked:'+target;}
                if(n2>=2&&(target===0||n2>current)){
                  if(numbered===null||n2<numberedNum){numbered=e2;numberedNum=n2;}
                }
                var isNext=(/next/i.test(al)||/next/i.test(rel)||/^(next|next page|›|»|→|>)$/i.test(t2));
                if(isNext&&fallback===null)fallback=e2;
              }
              if(numbered!==null){numbered.scrollIntoView({block:'center'});numbered.click();return 'clicked:'+numberedNum;}
              if(fallback!==null){fallback.scrollIntoView({block:'center'});fallback.click();return 'clicked:next';}
              return 'none';
            }catch(e){return 'none';}})()
        """

        private val DIRECT_MEDIA_REGEX = Regex(
            """(\.m3u8(\?|$|#)|\.mpd(\?|$|#)|\.mp4(\?|$|#)|\.m4v(\?|$|#)|\.mkv(\?|$|#)|\.webm(\?|$|#)|/master\.(m3u8|txt|json|png|jpg|webp|ico|css)|/playlist\.(m3u8|txt|json)|/index[^/]*\.(m3u8|txt|png|jpg)|/hls/[^/]+\.(m3u8|txt|png|jpg)|/m3u8-?proxy|/hls-?proxy|mime=video|videoplayback\?|r2\.cloudflarestorage\.com/|cloudflarestorage\.com/|video-downloads\.googleusercontent\.com/|response-content-disposition=[^&]*(?:\.mkv|\.mp4|\.webm|%2Emkv|%2Emp4|%2Ewebm))""",
            RegexOption.IGNORE_CASE
        )

        private val DISGUISED_STREAM_HOST_HINT = Regex(
            """(megavid\.|megacloud\.|megaplay\.|vidwish\.|vidcloud\.|vidplay\.|vidstream\.|rabbitstream\.|owocdn\.|sunburst|stormshade|rainveil|frostbyte|lightningbolt|breezy|rapid-cloud|gogocdn\.|gogoanime\.me\.uk|kwik\.|vidcdn\.|hubcdn\.|hubcloud\.|gamerxyt\.|pixeldrain\.(?:com|dev|net)/api/file/|buzzheavier\.|r2\.dev/|r2\.cloudflarestorage\.com/|cloudflarestorage\.com/|video-downloads\.googleusercontent\.com/|workers\.dev/|akamaized\.net/|b-cdn\.net/|fsl-|fsl\.|as-cdn|zephyrflick|cdnstream|playcdn|streamcdn|vidmoly|upns|rpmhub|p2pplay|streamp2p|abyss|abysscdn|iamcdn|turbovid|short\.icu|filemoon|streamwish|vidhide|filelions|dood|ds2play|streamtape|voe\.|rumble\.com/|blakiteapi\.xyz)""",
            RegexOption.IGNORE_CASE
        )

        private val SUBTITLE_REGEX = Regex(
            """\.(vtt|srt|ass|ssa)(\?|$|#)""",
            RegexOption.IGNORE_CASE
        )

        private val EMBED_HINT_REGEX = Regex(
            """(embed|player|newplayer\.php|stream|video/|/e/|trembed=|kwik\.|megacloud|megaplay|vidwish|megavid|vidcloud|vidplay|vidstream|filemoon|streamwish|vidhide|filelions|dood|d000|ds2play|streamtape|voe\.|mixdrop|mp4upload|luluvdo|lulustream|rapid-cloud|rabbitstream|ok\.ru|dailymotion|vimeo|as-cdn|zephyrflick|short\.icu|short\.ink|abysscdn|abyssplayer|abyss\.|turbovid|embtaku|gotaku|s3taku|playtaku|aniwave|hianime|anix|mycloud|mcloud|vizcloud|moon|wish|hide|tape|cloud|taku|hoshi|gogo|rpmhub|upns|vidmoly|p2pplay|watchx|earnvids|vidguard|smoothpre|callistanise|minochinos|premilkyway|bembed|vidsrc|hubcloud|vcloud|gamerxyt|gadgetsweb|greenmotors|hblinks|hubdrive|hubcdn|gdflix|fastdl|filepress|pixeldrain|buzzheavier|cryptoinsights|taazabull|carnewz|techyboy4u|r2\.dev|r2\.cloudflarestorage\.com|workers\.dev|fsl|blakiteapi|rumble\.com)""",
            RegexOption.IGNORE_CASE
        )

        private val IFRAME_LOCKED_HOST_REGEX = Regex(
            """(abyssplayer|abysscdn|abyss\.to|hydrax|turbovid|vidsrc)""",
            RegexOption.IGNORE_CASE
        )

        private val TAMPER_SENSITIVE_HOST_REGEX = Regex(
            """(abyssplayer|abysscdn|abyss\.to|iamcdn|hydrax)""",
            RegexOption.IGNORE_CASE
        )

        private val DECOY_OR_TRACKING_MEDIA_REGEX = Regex(
            """(big_buck_bunny|gtv-videos-bucket|how-to-download|save-player-old|guide[-_ ]video|promo\.mp4|sample\.mp4|blocked\.mp4|jwpltx\.com|ping\.gif|storyboard|thumbnails?\.vtt|preview\.m3u8|tgdirect|telegram\.|t\.me/)""",
            RegexOption.IGNORE_CASE
        )

        private val STATIC_FONT_EXTENSIONS = listOf(".woff", ".woff2", ".ttf", ".otf", ".eot")

        private val DOM_BLOCKED_EXTENSIONS = listOf(
            ".woff", ".woff2", ".ttf", ".otf", ".eot",
            ".png", ".jpg", ".jpeg", ".gif", ".webp", ".svg", ".ico", ".bmp",
            ".mp3", ".wav", ".ogg", ".pdf", ".zip"
        )

        private val NON_PLAYLIST_TAIL_REGEX = Regex(
            """(\.ts|\.m4s|\.m4a|\.aac|\.key|\.js|\.css|\.woff2?|\.ttf|\.svg|\.ico|\.gif)(\?|$|#)""",
            RegexOption.IGNORE_CASE
        )

        private val STATIC_ASSET_EXT_REGEX = Regex(
            """\.(js|css|png|jpg|jpeg|webp|gif|svg|ico|woff2?|ttf|otf|eot|json|xml)(\?|$|#)""",
            RegexOption.IGNORE_CASE
        )

        // Safe tamper-resilient JS sniffer hook (spoofer keeps [nativecode] toString signature)
        private val SNIFFER_HOOK_JS = """
            (function() {
                if (window.__hikariHooked) return;
                window.__hikariHooked = true;
                var emit = function(u, kind) {
                    try {
                        if (!u || typeof u !== 'string') return;
                        if (u.indexOf('blob:') === 0 || u.indexOf('data:') === 0) return;
                        var abs = u;
                        if (u.indexOf('//') === 0) abs = location.protocol + u;
                        else if (u.indexOf('http') !== 0) abs = new URL(u, location.href).href;
                        if (window.__hikariSniff && window.__hikariSniff.onCandidate) {
                            window.__hikariSniff.onCandidate(abs, kind || 'net', location.href);
                        }
                    } catch(e) {}
                };

                var host = (location && location.hostname ? location.hostname : '').toLowerCase();
                var isTamperSensitive = /abyss|hydrax|iamcdn/.test(host);

                if (!isTamperSensitive) {
                    try {
                        var origFetch = window.fetch;
                        if (origFetch) {
                            var wrappedFetch = function(input, init) {
                                var urlStr = '';
                                try {
                                    urlStr = (typeof input === 'string') ? input : (input && input.url ? input.url : '');
                                    if (urlStr) emit(urlStr, 'fetch');
                                } catch(e) {}
                                var p = origFetch.apply(this, arguments);
                                try {
                                    p.then(function(resp) {
                                        try {
                                            var finalU = (resp && resp.url) ? resp.url : urlStr;
                                            var ct = (resp && resp.headers && resp.headers.get) ? (resp.headers.get('content-type') || '').toLowerCase() : '';
                                            if (ct.indexOf('mpegurl') !== -1 || ct.indexOf('x-mpegurl') !== -1) {
                                                emit(finalU, 'hls');
                                                return;
                                            }
                                            if (ct.indexOf('dash+xml') !== -1) {
                                                emit(finalU, 'dash');
                                                return;
                                            }
                                            if (ct.indexOf('video/') === 0) {
                                                emit(finalU, 'mp4');
                                                return;
                                            }
                                            if (resp && resp.clone && finalU && finalU.indexOf('.js') === -1 && finalU.indexOf('.css') === -1) {
                                                resp.clone().text().then(function(txt) {
                                                    if (!txt) return;
                                                    var head = txt.slice(0, 96).replace(/^\uFEFF/, '').trim();
                                                    if (head.indexOf('#EXTM3U') === 0) {
                                                        emit(finalU, 'hls');
                                                    } else if (head.indexOf('<MPD') !== -1) {
                                                        emit(finalU, 'dash');
                                                    } else if (txt.length < 60000) {
                                                        var cleaned = txt.replace(/\\\//g, '/');
                                                        if (cleaned.indexOf('.m3u8') !== -1 || cleaned.indexOf('"file"') !== -1 || cleaned.indexOf('"sources"') !== -1 || cleaned.indexOf('"videoSource"') !== -1 || cleaned.indexOf('"securedLink"') !== -1) {
                                                            var m = cleaned.match(/https?:\/\/[^"'\s<>\\]+\.(?:m3u8|mp4|mpd)(?:\?[^"'\s<>\\]*)?/gi);
                                                            if (m) { for (var k = 0; k < Math.min(m.length, 8); k++) emit(m[k], 'video'); }
                                                        }
                                                        if (cleaned.indexOf('<iframe') !== -1 || cleaned.indexOf('"link"') !== -1 || cleaned.indexOf('"embed_url"') !== -1) {
                                                            var ifr = cleaned.match(/https?:\/\/[^"'\s<>\\]+(?:embed|player|video\/|\/e\/|kwik|megacloud|megaplay|vidwish|vidcloud|vidplay|as-cdn|zephyrflick|streamwish|vidhide|filemoon|dood|streamtape|voe|abyss|turbovid)[^"'\s<>\\]*/gi);
                                                            if (ifr) { for (var j = 0; j < Math.min(ifr.length, 8); j++) emit(ifr[j], 'iframe'); }
                                                        }
                                                    }
                                                }).catch(function(){});
                                            }
                                        } catch(e) {}
                                    }).catch(function(){});
                                } catch(e) {}
                                return p;
                            };
                            try {
                                Object.defineProperty(wrappedFetch, 'toString', {
                                    value: function() { return 'function fetch() { [native code] }'; }
                                });
                            } catch(e) {}
                            window.fetch = wrappedFetch;
                        }
                    } catch(e) {}

                    try {
                        var origOpen = XMLHttpRequest.prototype.open;
                        var origSend = XMLHttpRequest.prototype.send;
                        XMLHttpRequest.prototype.open = function(method, url) {
                            try {
                                this.__hikariUrl = (typeof url === 'string') ? url : '';
                                if (this.__hikariUrl) emit(this.__hikariUrl, 'xhr');
                            } catch(e) {}
                            return origOpen.apply(this, arguments);
                        };
                        XMLHttpRequest.prototype.send = function() {
                            try {
                                var xhr = this;
                                xhr.addEventListener('load', function() {
                                    try {
                                        var finalU = xhr.responseURL || xhr.__hikariUrl || '';
                                        var ct = (xhr.getResponseHeader && xhr.getResponseHeader('content-type') || '').toLowerCase();
                                        if (ct.indexOf('mpegurl') !== -1) { emit(finalU, 'hls'); return; }
                                        if (ct.indexOf('dash+xml') !== -1) { emit(finalU, 'dash'); return; }
                                        if (!xhr.responseType || xhr.responseType === 'text') {
                                            var txt = xhr.responseText || '';
                                            var head = txt.slice(0, 96).replace(/^\uFEFF/, '').trim();
                                            if (head.indexOf('#EXTM3U') === 0) {
                                                emit(finalU, 'hls');
                                            } else if (head.indexOf('<MPD') !== -1) {
                                                emit(finalU, 'dash');
                                            } else if (txt.length < 60000) {
                                                var cleaned = txt.replace(/\\\//g, '/');
                                                if (cleaned.indexOf('.m3u8') !== -1 || cleaned.indexOf('"sources"') !== -1 || cleaned.indexOf('"file"') !== -1 || cleaned.indexOf('"videoSource"') !== -1 || cleaned.indexOf('"securedLink"') !== -1) {
                                                    var m = cleaned.match(/https?:\/\/[^"'\s<>\\]+\.(?:m3u8|mp4|mpd)(?:\?[^"'\s<>\\]*)?/gi);
                                                    if (m) { for (var k = 0; k < Math.min(m.length, 8); k++) emit(m[k], 'video'); }
                                                }
                                                if (cleaned.indexOf('<iframe') !== -1 || cleaned.indexOf('"link"') !== -1 || cleaned.indexOf('"embed_url"') !== -1) {
                                                    var ifr = cleaned.match(/https?:\/\/[^"'\s<>\\]+(?:embed|player|video\/|\/e\/|kwik|megacloud|megaplay|vidwish|vidcloud|vidplay|as-cdn|zephyrflick|streamwish|vidhide|filemoon|dood|streamtape|voe|abyss|turbovid)[^"'\s<>\\]*/gi);
                                                    if (ifr) { for (var j = 0; j < Math.min(ifr.length, 8); j++) emit(ifr[j], 'iframe'); }
                                                }
                                            }
                                        }
                                    } catch(e) {}
                                });
                            } catch(e) {}
                            return origSend.apply(this, arguments);
                        };
                    } catch(e) {}
                }

                try {
                    var desc = Object.getOwnPropertyDescriptor(HTMLMediaElement.prototype, 'src');
                    if (desc && desc.set) {
                        Object.defineProperty(HTMLMediaElement.prototype, 'src', {
                            get: desc.get,
                            set: function(v) { emit(v, 'video'); return desc.set.call(this, v); }
                        });
                    }
                } catch(e) {}

                try {
                    var ifrDesc = Object.getOwnPropertyDescriptor(HTMLIFrameElement.prototype, 'src');
                    if (ifrDesc && ifrDesc.set) {
                        Object.defineProperty(HTMLIFrameElement.prototype, 'src', {
                            get: ifrDesc.get,
                            set: function(v) {
                                if (v && v !== 'about:blank') emit(v, 'iframe');
                                return ifrDesc.set.call(this, v);
                            }
                        });
                    }
                } catch(e) {}
            })();
        """.trimIndent()

        private val DOM_PROBE_AND_PLAY_JS = """
            (function() {
                var emit = function(u, kind) {
                    try {
                        if (!u || typeof u !== 'string') return;
                        if (u.indexOf('blob:') === 0 || u.indexOf('data:') === 0) return;
                        var abs = u;
                        if (u.indexOf('//') === 0) abs = location.protocol + u;
                        else if (u.indexOf('http') !== 0) abs = new URL(u, location.href).href;
                        if (window.__hikariSniff && window.__hikariSniff.onCandidate) {
                            window.__hikariSniff.onCandidate(abs, kind, location.href);
                        }
                    } catch(e) {}
                };

                try {
                    document.querySelectorAll('video, source').forEach(function(el) {
                        var s = el.currentSrc || el.src || el.getAttribute('src') || el.getAttribute('data-src');
                        if (s) emit(s, 'video');
                        if (el.tagName === 'VIDEO' && el.paused && el.play) {
                            try { el.muted = true; el.play().catch(function(){}); } catch(e) {}
                        }
                    });
                    document.querySelectorAll('track').forEach(function(t) {
                        var s = t.src || t.getAttribute('src');
                        if (s) emit(s, 'sub');
                    });
                    document.querySelectorAll('iframe').forEach(function(f) {
                        var s = f.src || f.getAttribute('src') || f.getAttribute('data-src') || f.getAttribute('data-lazy-src') || f.getAttribute('data-litespeed-src');
                        if (s && s !== 'about:blank') emit(s, 'iframe');
                    });
                    if (typeof window.jwplayer === 'function') {
                        try {
                            var jp = window.jwplayer();
                            if (jp && jp.getPlaylist) {
                                var pl = jp.getPlaylist() || [];
                                pl.forEach(function(item) {
                                    if (item.file) emit(item.file, 'video');
                                    (item.sources || []).forEach(function(src) { if (src && src.file) emit(src.file, 'video'); });
                                    (item.tracks || []).forEach(function(tr) { if (tr && tr.file) emit(tr.file, 'sub'); });
                                });
                            }
                            if (jp && jp.play) { try { jp.setMute && jp.setMute(true); jp.play(true); } catch(e) {} }
                        } catch(e) {}
                    }
                    if (typeof window.videojs === 'function' && window.videojs.getAllPlayers) {
                        try {
                            window.videojs.getAllPlayers().forEach(function(vp) {
                                if (vp.currentSrc && vp.currentSrc()) emit(vp.currentSrc(), 'video');
                                if (vp.play) { try { vp.muted && vp.muted(true); vp.play(); } catch(e) {} }
                            });
                        } catch(e) {}
                    }
                    var playSelectors = [
                        '#overlay', '.jw-icon-display', '.jw-display-icon-container',
                        '.vjs-big-play-button', '.plyr__control--overlaid',
                        '.art-state', '.player-cover', '#player-cover',
                        '.play-overlay', '.play-button', '.btn-play', '.watch-btn',
                        'button[aria-label*="play" i]', '[class*="play-btn" i]',
                        '#player > .play', '#player-embed .play', '.video-play-button',
                        '.play-video', '.start-video', '#play-btn', '#dgt-player .dgt-play'
                    ];
                    for (var i = 0; i < playSelectors.length; i++) {
                        var btn = document.querySelector(playSelectors[i]);
                        if (btn && btn.offsetParent !== null) {
                            try { btn.click(); } catch(e) {}
                        }
                    }
                    var pBox = document.querySelector('#player, #player-embed, .player-wrapper, .video-player, #iframe-embed, .TPlayer, #dgt-player');
                    if (pBox && !pBox.querySelector('iframe[src*="http"], video[src*="http"]')) {
                        try { pBox.click(); } catch(e) {}
                    }
                    // Sweep PerformanceResourceTiming API for media/CDN URLs loaded before hooks attached
                    if (window.performance && typeof window.performance.getEntriesByType === 'function') {
                        try {
                            var perfEntries = window.performance.getEntriesByType('resource') || [];
                            for (var p = 0; p < perfEntries.length; p++) {
                                var pname = perfEntries[p] && perfEntries[p].name;
                                if (pname && /(\.m3u8|\.mpd|\.mp4|\.mkv|\.webm|r2\.dev|r2\.cloudflarestorage\.com|video-downloads\.googleusercontent\.com|workers\.dev|fsl\.|fslv2|pixeldrain|hubcdn|hubcloud|vidhide|streamwish|filemoon|megacloud|megaplay|vidwish|vidcloud|abysscdn|turbovid|embed)/i.test(pname)) {
                                    emit(pname, 'perf');
                                }
                            }
                        } catch(e) {}
                    }
                    // Harvest live mirror/hub download & stream buttons (4KHDHub, HubCloud, GamerXYT, VCloud, HubDrive, GDFlix, PixelDrain, FSL, R2)
                    var mirrorLinks = document.querySelectorAll('a#download[href], a.btn[href], .card-body a[href], a[href*="hubcloud"], a[href*="gamerxyt"], a[href*="vcloud"], a[href*="hubdrive"], a[href*="hubcdn"], a[href*="gdflix"], a[href*="pixeldrain"], a[href*="buzzheavier"], a[href*="r2.dev"], a[href*="r2.cloudflarestorage.com"], a[href*="googleusercontent.com"], a[href*="workers.dev"], a[href*="fsl"], a[href*="gadgetsweb"], a[href*="greenmotors"], a[href*="hblinks"]');
                    for (var m = 0; m < mirrorLinks.length && m < 40; m++) {
                        var mhref = mirrorLinks[m].href || mirrorLinks[m].getAttribute('href');
                        if (mhref && /^https?:\/\//i.test(mhref)) {
                            emit(mhref, 'mirror');
                        }
                    }
                } catch(e) {}
            })();
        """.trimIndent()

        private val ENUMERATE_SERVERS_JS = """
            (function() {
                try {
                    var blacklist = /^(report|download|prev|next|auto\s*play|auto\s*next|auto\s*skip|light|add\s*to|bookmark|share|login|sign\s*in|register|comment|telegram|discord|facebook|twitter|home|movies|series|anime|genres|search|trailer|all|sub\s*&\s*dub|find\s*number|episode\s*\d+|select\s*server|choose\s*server)$/i;
                    var selectors = [
                        '.anime_muti_link ul li a',
                        '.anime_muti_link li a',
                        '#dgt-sources button.dgt-src',
                        '.dgt-src__list button',
                        'button.dgt-src',
                        '.serverbar [data-url]',
                        '.serverbar [data-link]',
                        '.serverbar button',
                        '.serverbar a',
                        '.servers-list [data-id]',
                        '.servers-list [data-sv-id]',
                        '.servers-list [data-server-id]',
                        '.servers-list [data-link-id]',
                        '.servers-list button',
                        '.servers-list a',
                        '.server-item[data-id]',
                        '.server-item',
                        '.server-item a',
                        '.server-item button',
                        '.btn-server',
                        '.linkserver',
                        '.dooplay_player_option',
                        '[data-tplayernv]',
                        '.TPlayerNv li',
                        '[data-sv-id]',
                        '[data-server-id]',
                        '[data-link-id]',
                        '[data-video]',
                        '[data-embed]',
                        '[data-player]',
                        '[data-em]',
                        '.ps_-block .item a',
                        '.ps_-block .item button',
                        '.ps_-block .server-item',
                        '.servers .server',
                        '.servers button',
                        '.servers a',
                        '.server-list li',
                        '.server-list a',
                        '.server-list button',
                        '#resolutionMenu button[data-src]',
                        '[class*="server" i] button',
                        '[class*="server" i] a[href="#"]',
                        '[class*="server" i] a[href^="javascript"]',
                        '[class*="server" i] li[data-id]',
                        '[class*="server" i] li[data-video]',
                        '[class*="server" i] li[data-embed]',
                        '[class*="server" i] [data-index]',
                        'select.mirror option',
                        'select.mobius option',
                        'select[name*="server" i] option',
                        'select[name*="mirror" i] option'
                    ];
                    var seenEls = [];
                    var seenLabels = {};
                    var out = [];

                    var cleanServerLabel = function(raw) {
                        return (raw || '')
                            .replace(/choose\s+this\s+server/gi, '')
                            .replace(/\b(?:jan|feb|mar|apr|may|jun|jul|aug|sep|sept|oct|nov|dec)[a-z]*\s+\d{1,2},?\s+\d{4}\b/gi, '')
                            .replace(/\s+/g, ' ')
                            .trim();
                    };

                    var isServerElement = function(el) {
                        if (!el) return false;
                        if (el.tagName === 'OPTION') {
                            var v = (el.value || '').trim();
                            return v.length > 0 && v !== '0';
                        }
                        var txt = cleanServerLabel(el.innerText || el.textContent || el.getAttribute('title') || '');
                        if (!txt || txt.length < 2 || txt.length > 90) return false;
                        if (/^\d{1,4}$/.test(txt)) return false;
                        if (blacklist.test(txt)) return false;
                        if (/^(ep\.?\s*\d+|\d+\s*-\s*\d+)$/i.test(txt)) return false;
                        var hasServerAttr = el.hasAttribute('data-video') || el.hasAttribute('data-embed') ||
                            el.hasAttribute('data-url') || el.hasAttribute('data-link') ||
                            el.hasAttribute('data-id') || el.hasAttribute('data-sv-id') ||
                            el.hasAttribute('data-server-id') || el.hasAttribute('data-link-id') ||
                            el.hasAttribute('data-tplayernv') || el.hasAttribute('data-post') ||
                            el.hasAttribute('data-src') || el.hasAttribute('data-em') ||
                            el.hasAttribute('data-i') || (el.className && String(el.className).indexOf('dgt-src') !== -1);
                        if (el.offsetParent === null && !hasServerAttr) return false;
                        var href = (el.getAttribute('href') || '').trim();
                        if (href && href.indexOf('http') === 0 && !hasServerAttr && href.indexOf('trembed=') === -1) {
                            return false;
                        }
                        return true;
                    };

                    for (var s = 0; s < selectors.length; s++) {
                        var nodes = document.querySelectorAll(selectors[s]);
                        for (var n = 0; n < nodes.length; n++) {
                            var el = nodes[n];
                            if (seenEls.indexOf(el) !== -1) continue;
                            if (!isServerElement(el)) continue;
                            var rawTxt = cleanServerLabel(el.innerText || el.textContent || el.getAttribute('title') || '');
                            var groupHint = '';
                            var parent = el.closest('[class*="server" i], .ps_-block, .servers-sub, .servers-dub, .servers-raw, [data-type], div');
                            if (parent) {
                                var cls = ((parent.className || '') + ' ' + (parent.getAttribute('data-type') || '')).toLowerCase();
                                if (cls.indexOf('dub') !== -1) groupHint = 'DUB';
                                else if (cls.indexOf('sub') !== -1) groupHint = 'SUB';
                                else if (cls.indexOf('raw') !== -1) groupHint = 'RAW';
                            }
                            var label = rawTxt;
                            var uniqueId = el.getAttribute('data-id') || el.getAttribute('data-sv-id') ||
                                el.getAttribute('data-server-id') || el.getAttribute('data-link-id') ||
                                el.getAttribute('data-video') || el.getAttribute('data-embed') ||
                                el.getAttribute('data-url') || el.getAttribute('data-link') ||
                                el.getAttribute('data-tplayernv') || el.getAttribute('data-nume') ||
                                el.getAttribute('data-src') || el.getAttribute('data-i') || el.getAttribute('value') || '';
                            var fullKey = (groupHint + '|' + label.toLowerCase() + '|' + uniqueId);
                            if (seenLabels[fullKey]) continue;
                            seenLabels[fullKey] = true;
                            seenEls.push(el);
                            var idx = out.length;
                            el.setAttribute('data-hikari-srv-idx', String(idx));
                            var elCls = ((el.className || '') + ' ' + ((el.parentElement && el.parentElement.className) || '')).toLowerCase();
                            var isActive = elCls.indexOf('active') !== -1 || elCls.indexOf('selected') !== -1 || elCls.indexOf('current') !== -1 || (el.tagName === 'OPTION' && el.selected);
                            out.push({ idx: idx, label: groupHint ? (label + ' (' + groupHint + ')') : label, active: isActive });
                            if (out.length >= 16) break;
                        }
                        if (out.length >= 16) break;
                    }
                    return JSON.stringify(out);
                } catch(e) {
                    return '[]';
                }
            })();
        """.trimIndent()

        private val DOM_SNAPSHOT_JS = """
            (function() {
                try {
                    var cards = document.querySelectorAll('article, .flw-item, .film-poster, .movie-card, .card, .item, .bs, .ml-item, .post, li a img, a[href*="/watch/"], a[href*="/movie/"], a[href*="/series/"], a[href*="/anime/"], a[href*="episode"]').length;
                    var title = document.title || '';
                    var bodyTextLen = (document.body && document.body.innerText) ? document.body.innerText.trim().length : 0;
                    var html = document.documentElement ? document.documentElement.outerHTML : '';
                    return JSON.stringify({ cards: cards, title: title, bodyTextLen: bodyTextLen, html: html });
                } catch(e) {
                    return JSON.stringify({ cards: 0, title: '', bodyTextLen: 0, html: '' });
                }
            })();
        """.trimIndent()
    }

    fun isWebViewAvailable(): Boolean = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WebView.getCurrentWebViewPackage() != null
        } else {
            true
        }
    }.getOrDefault(true)

    /**
     * Loads [targetUrl] in an invisible, ad-blocked, laid-out headless Chromium WebView,
     * wraps iframe-locked embeds in a compliant parent frame when required, sends real trusted
     * `MotionEvent` taps + JS player clicks, cycles ALL server buttons, and returns everything
     * captured at the native Chromium network layer + DOM hooks.
     */
    @SuppressLint("SetJavaScriptEnabled")
    suspend fun sniffMediaStreams(
        targetUrl: String,
        referer: String? = null,
        customHeaders: Map<String, String> = emptyMap(),
        timeoutMs: Long = 12_000L,
        maxStreams: Int = 16,
        cycleServers: Boolean = true,
        maxServersToTry: Int = 12,
        preferDesktopUa: Boolean = false,
        wrapInIframeIfLocked: Boolean = true
    ): WebViewSniffResult {
        if (!isWebViewAvailable()) {
            Logs.log("UniversalSniff", "sniff skipped (WebView unavailable) url=$targetUrl")
            return WebViewSniffResult(finalUrl = targetUrl)
        }

        return webViewMutex.withLock {
            val startGen = com.hikari.app.web.HeadlessCapture.currentCancelGen()
            // No artificial time limit on universal scraping sniffing (24h ceiling
            // avoids Long overflow; stops on streams captured or cancelAll()).
            val effectiveTimeoutMs = 86_400_000L
            Logs.log(
                "UniversalSniff",
                "sniff start url=$targetUrl timeout=unlimited cycleServers=$cycleServers maxServers=$maxServersToTry"
            )
            val hardDeadlineMs = System.currentTimeMillis() + effectiveTimeoutMs
            val ua = customHeaders["User-Agent"]?.takeIf { it.isNotBlank() }
                ?: if (preferDesktopUa) CHROME_DESKTOP_UA else CHROME_MOBILE_UA
            val shouldWrapIframe = wrapInIframeIfLocked && IFRAME_LOCKED_HOST_REGEX.containsMatchIn(targetUrl)
            val isTamperSensitive = TAMPER_SENSITIVE_HOST_REGEX.containsMatchIn(targetUrl)
            val mediaMap = ConcurrentHashMap<String, SniffedMediaCandidate>()
            val subsMap = ConcurrentHashMap<String, SniffedMediaCandidate>()
            val iframeMap = ConcurrentHashMap<String, SniffedIframeCandidate>()
            val discoveredServerLabels = Collections.synchronizedList(mutableListOf<String>())
            val activeServerLabel = AtomicReference("")
            val streamSignal = AtomicReference(CompletableDeferred<Unit>())
            val iframeSignal = AtomicReference(CompletableDeferred<Unit>())
            val pageFinished = CompletableDeferred<Unit>()
            val destroyed = AtomicBoolean(false)
            val initialHost = runCatching { URI(targetUrl).host?.removePrefix("www.")?.lowercase() }.getOrNull().orEmpty()
            var latestUrl = targetUrl
            var webView: WebView? = null

            fun notifyNewStream() {
                val cur = streamSignal.get()
                if (!cur.isCompleted) cur.complete(Unit)
            }

            fun notifyNewIframe() {
                val cur = iframeSignal.get()
                if (!cur.isCompleted) cur.complete(Unit)
            }

            fun resetServerSignals(): Pair<CompletableDeferred<Unit>, CompletableDeferred<Unit>> {
                val s = CompletableDeferred<Unit>()
                val f = CompletableDeferred<Unit>()
                streamSignal.set(s)
                iframeSignal.set(f)
                return s to f
            }

            fun recordCandidate(
                rawUrl: String,
                kind: String,
                reqHeaders: Map<String, String>,
                pageRef: String,
                fromNetwork: Boolean
            ) {
                val clean = rawUrl.trim().replace("\\/", "/").replace("&amp;", "&")
                if (!clean.startsWith("http://", true) && !clean.startsWith("https://", true)) return
                if (UniversalAdBlocker.isAdOrTrackerUrl(clean)) return
                if (DECOY_OR_TRACKING_MEDIA_REGEX.containsMatchIn(clean)) return

                val netReferer = reqHeaders.entries.firstOrNull { it.key.equals("Referer", true) }?.value
                val netOrigin = reqHeaders.entries.firstOrNull { it.key.equals("Origin", true) }?.value
                val netUa = reqHeaders.entries.firstOrNull { it.key.equals("User-Agent", true) }?.value

                val effectiveRef = netReferer?.takeIf { it.isNotBlank() }
                    ?: pageRef.takeIf { it.isNotBlank() }
                    ?: referer?.takeIf { it.isNotBlank() }
                    ?: targetUrl

                val mergedHeaders = LinkedHashMap<String, String>()
                mergedHeaders["User-Agent"] = netUa?.takeIf { it.isNotBlank() } ?: ua
                if (effectiveRef.isNotBlank()) {
                    mergedHeaders["Referer"] = effectiveRef
                }
                if (!netOrigin.isNullOrBlank()) {
                    mergedHeaders["Origin"] = netOrigin
                }
                runCatching {
                    val cookie = CookieManager.getInstance()?.getCookie(clean)
                    if (!cookie.isNullOrBlank()) mergedHeaders["Cookie"] = cookie
                }

                val srvLabel = activeServerLabel.get().orEmpty()

                if (kind == "sub" || SUBTITLE_REGEX.containsMatchIn(clean)) {
                    val existing = subsMap[clean]
                    if (existing == null || (fromNetwork && !existing.fromNetworkIntercept)) {
                        subsMap[clean] = SniffedMediaCandidate(
                            url = clean,
                            referer = effectiveRef,
                            headers = mergedHeaders,
                            isSubtitle = true,
                            serverLabel = srvLabel,
                            fromNetworkIntercept = fromNetwork
                        )
                    }
                    return
                }

                if (kind == "iframe") {
                    if (!clean.equals(targetUrl, ignoreCase = true) && !STATIC_ASSET_EXT_REGEX.containsMatchIn(clean)) {
                        val existing = iframeMap[clean]
                        if (existing == null || (srvLabel.isNotBlank() && existing.serverLabel.isBlank())) {
                            iframeMap[clean] = SniffedIframeCandidate(
                                url = clean,
                                serverLabel = srvLabel.ifBlank { existing?.serverLabel.orEmpty() },
                                pageUrl = pageRef.ifBlank { latestUrl }
                            )
                            if (existing == null) notifyNewIframe()
                        }
                    }
                    return
                }

                val lower = clean.lowercase()
                val isExplicitMediaKind = kind == "hls" || kind == "dash" || kind == "mp4" || kind == "video"
                val isNonPlaylistTail = NON_PLAYLIST_TAIL_REGEX.containsMatchIn(clean) &&
                    !lower.contains(".m3u8") && !lower.contains("master.") && !lower.contains("playlist")

                val looksLikeDisguisedPlaylist = DISGUISED_STREAM_HOST_HINT.containsMatchIn(clean) &&
                    (lower.contains("master") || lower.contains("playlist") || lower.contains("index") ||
                        lower.contains("/hls") || lower.contains("m3u8") || lower.contains("/stream") ||
                        lower.contains("/manifest") || lower.contains(".txt") || lower.contains(".mp4") ||
                        lower.contains("proxy") || lower.contains(".mpd"))

                val looksLikeVideo = !isNonPlaylistTail && (
                    isExplicitMediaKind ||
                        DIRECT_MEDIA_REGEX.containsMatchIn(clean) ||
                        looksLikeDisguisedPlaylist ||
                        lower.contains("pixeldrain.com/api/file/") ||
                        lower.contains("pixeldrain.dev/api/file/") ||
                        lower.contains("r2.cloudflarestorage.com/") ||
                        lower.contains("video-downloads.googleusercontent.com/") ||
                        (lower.contains("/hls/") && !lower.endsWith(".ts") && !lower.endsWith(".key"))
                    )

                if (looksLikeVideo) {
                    val formatHint = when {
                        kind == "hls" || lower.contains(".m3u8") || lower.contains("/hls/") ||
                            lower.contains("master.") || lower.contains("m3u8-proxy") || lower.contains("m3u8proxy") -> "HLS"
                        kind == "dash" || lower.contains(".mpd") -> "DASH"
                        kind == "mp4" || lower.contains(".mp4") || lower.contains(".mkv") || lower.contains(".webm") ||
                            lower.contains("r2.cloudflarestorage.com/") || lower.contains("video-downloads.googleusercontent.com/") -> "MP4"
                        else -> ""
                    }
                    val existing = mediaMap[clean]
                    val shouldWrite = existing == null ||
                        (fromNetwork && !existing.fromNetworkIntercept) ||
                        (formatHint.isNotBlank() && existing.formatHint.isBlank()) ||
                        (srvLabel.isNotBlank() && existing.serverLabel.isBlank())

                    if (shouldWrite) {
                        val finalHeaders = if (fromNetwork || existing == null || !existing.fromNetworkIntercept) {
                            mergedHeaders
                        } else {
                            existing.headers
                        }
                        val finalRef = if (fromNetwork || existing == null || !existing.fromNetworkIntercept) {
                            effectiveRef
                        } else {
                            existing.referer
                        }
                        mediaMap[clean] = SniffedMediaCandidate(
                            url = clean,
                            referer = finalRef,
                            headers = finalHeaders,
                            isSubtitle = false,
                            serverLabel = srvLabel.ifBlank { existing?.serverLabel.orEmpty() },
                            formatHint = formatHint.ifBlank { existing?.formatHint.orEmpty() },
                            fromNetworkIntercept = fromNetwork || (existing?.fromNetworkIntercept == true)
                        )
                        if (existing == null) {
                            notifyNewStream()
                        }
                    }
                } else if (EMBED_HINT_REGEX.containsMatchIn(clean) &&
                    !clean.equals(targetUrl, ignoreCase = true) &&
                    !STATIC_ASSET_EXT_REGEX.containsMatchIn(clean)
                ) {
                    val existing = iframeMap[clean]
                    if (existing == null || (srvLabel.isNotBlank() && existing.serverLabel.isBlank())) {
                        iframeMap[clean] = SniffedIframeCandidate(
                            url = clean,
                            serverLabel = srvLabel.ifBlank { existing?.serverLabel.orEmpty() },
                            pageUrl = pageRef.ifBlank { latestUrl }
                        )
                        if (existing == null) notifyNewIframe()
                    }
                }
            }

            try {
                withTimeoutOrNull(effectiveTimeoutMs) {
                    withContext(Dispatchers.Main) {
                        val wv = WebView(context.applicationContext)
                        webView = wv
                        com.hikari.app.web.HeadlessCapture.registerExternalWebView(wv)
                        layoutHeadlessWebView(wv)
                        configureHeadlessSettings(wv, ua, blockImages = false)

                        wv.addJavascriptInterface(
                            object {
                                @JavascriptInterface
                                fun onCandidate(url: String?, kind: String?, pageHref: String?) {
                                    if (url.isNullOrBlank()) return
                                    recordCandidate(url, kind ?: "net", emptyMap(), pageHref ?: latestUrl, fromNetwork = false)
                                }
                            },
                            "__hikariSniff"
                        )

                        wv.webChromeClient = object : WebChromeClient() {
                            override fun onJsAlert(v: WebView?, u: String?, m: String?, r: JsResult?): Boolean {
                                r?.cancel(); return true
                            }
                            override fun onJsConfirm(v: WebView?, u: String?, m: String?, r: JsResult?): Boolean {
                                r?.cancel(); return true
                            }
                            override fun onJsPrompt(v: WebView?, u: String?, m: String?, d: String?, r: JsPromptResult?): Boolean {
                                r?.cancel(); return true
                            }
                        }

                        wv.webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                                val next = request?.url?.toString() ?: return true
                                if (!next.startsWith("http://", true) && !next.startsWith("https://", true)) return true
                                if (UniversalAdBlocker.isAdOrTrackerUrl(next)) return true

                                // Allow all non-ad iframe navigations (also captures inner rotating server embeds)
                                if (!request.isForMainFrame) {
                                    if (!next.equals(targetUrl, ignoreCase = true)) {
                                        recordCandidate(next, "iframe", request.requestHeaders ?: emptyMap(), latestUrl, fromNetwork = true)
                                    }
                                    return false
                                }

                                val nextHost = runCatching { URI(next).host?.removePrefix("www.")?.lowercase() }.getOrNull().orEmpty()
                                val allowed = nextHost == initialHost ||
                                    nextHost.endsWith(".$initialHost") ||
                                    EMBED_HINT_REGEX.containsMatchIn(next) ||
                                    DISGUISED_STREAM_HOST_HINT.containsMatchIn(next) ||
                                    DIRECT_MEDIA_REGEX.containsMatchIn(next)
                                return !allowed
                            }

                            override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
                                if (!url.isNullOrBlank() && url != "about:blank") latestUrl = url
                                if (!isTamperSensitive) {
                                    runCatching { view?.evaluateJavascript(SNIFFER_HOOK_JS, null) }
                                }
                            }

                            override fun shouldInterceptRequest(view: WebView?, request: WebResourceRequest?): WebResourceResponse? {
                                val reqUrl = request?.url?.toString() ?: return null
                                if (UniversalAdBlocker.isAdOrTrackerUrl(reqUrl)) {
                                    return emptyWebResponse()
                                }
                                val headers = request.requestHeaders ?: emptyMap()
                                val accept = headers.entries.firstOrNull { it.key.equals("Accept", true) }?.value.orEmpty().lowercase()
                                val secFetchDest = headers.entries.firstOrNull { it.key.equals("Sec-Fetch-Dest", true) }?.value.orEmpty().lowercase()

                                val isIframeDoc = secFetchDest == "iframe" ||
                                    (!request.isForMainFrame && accept.contains("text/html") && !STATIC_ASSET_EXT_REGEX.containsMatchIn(reqUrl))

                                if (isIframeDoc && !reqUrl.equals(targetUrl, ignoreCase = true)) {
                                    recordCandidate(reqUrl, "iframe", headers, latestUrl, fromNetwork = true)
                                } else {
                                    recordCandidate(reqUrl, "net", headers, latestUrl, fromNetwork = true)
                                }

                                val path = runCatching { Uri.parse(reqUrl).path.orEmpty().lowercase() }.getOrDefault("")
                                if (STATIC_FONT_EXTENSIONS.any { path.endsWith(it) }) {
                                    return emptyWebResponse()
                                }
                                return null
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                if (!url.isNullOrBlank() && url != "about:blank") latestUrl = url
                                if (!pageFinished.isCompleted) pageFinished.complete(Unit)
                                runCatching {
                                    if (!isTamperSensitive) {
                                        view?.evaluateJavascript(SNIFFER_HOOK_JS, null)
                                    }
                                    view?.evaluateJavascript(DOM_PROBE_AND_PLAY_JS, null)
                                }
                            }

                            override fun onRenderProcessGone(view: WebView?, detail: RenderProcessGoneDetail?): Boolean {
                                destroyed.set(true)
                                return true
                            }
                        }

                        if (shouldWrapIframe) {
                            val baseRef = referer?.takeIf { it.startsWith("http", true) }
                                ?: runCatching { URI(targetUrl).let { "${it.scheme}://${it.authority}/" } }.getOrDefault("https://localhost/")
                            val escapedSrc = targetUrl
                                .replace("&", "&amp;")
                                .replace("\"", "&quot;")
                                .replace("'", "&#39;")
                                .replace("<", "&lt;")
                                .replace(">", "&gt;")
                            val wrapperHtml = """
                                <!DOCTYPE html>
                                <html><head><meta name="viewport" content="width=device-width,initial-scale=1"></head>
                                <body style="margin:0;padding:0;background:#000;overflow:hidden;">
                                <iframe id="hikari-embed" src="$escapedSrc" allow="autoplay; encrypted-media; fullscreen" allowfullscreen style="width:1280px;height:720px;border:0;"></iframe>
                                </body></html>
                            """.trimIndent()
                            wv.loadDataWithBaseURL(baseRef, wrapperHtml, "text/html", "utf-8", baseRef)
                        } else {
                            val loadHeaders = LinkedHashMap<String, String>()
                            if (!referer.isNullOrBlank()) loadHeaders["Referer"] = referer
                            customHeaders.forEach { (k, v) ->
                                if (k.isNotBlank() && v.isNotBlank() && !k.equals("User-Agent", ignoreCase = true)) {
                                    loadHeaders[k] = v
                                }
                            }
                            wv.loadUrl(targetUrl, loadHeaders)
                        }
                    }

                    // Wait for initial document load up to 3.5s
                    withTimeoutOrNull(minOf(3_500L, (hardDeadlineMs - System.currentTimeMillis()).coerceAtLeast(1_000L))) {
                        pageFinished.await()
                    }

                    if (!destroyed.get()) {
                        if (!isTamperSensitive) evaluateJsQuiet(webView, SNIFFER_HOOK_JS)
                        evaluateJsQuiet(webView, DOM_PROBE_AND_PLAY_JS)
                        dispatchTrustedCenterTap(webView)
                    }

                    // Poll up to 3 times for AJAX-injected server switcher buttons
                    var servers = emptyList<ServerButtonSpec>()
                    if (cycleServers && !destroyed.get()) {
                        repeat(3) { attempt ->
                            if (destroyed.get() || System.currentTimeMillis() >= hardDeadlineMs - 1_500L) return@repeat
                            servers = enumerateServerButtons(webView)
                            if (servers.isNotEmpty()) return@repeat
                            delay(if (attempt == 0) 550L else 700L)
                            evaluateJsQuiet(webView, DOM_PROBE_AND_PLAY_JS)
                        }
                    }
                    servers.forEach { discoveredServerLabels.add(it.label) }

                    val initialActive = servers.firstOrNull { it.active } ?: servers.firstOrNull()
                    if (initialActive != null) {
                        activeServerLabel.set(initialActive.label)
                    }

                    // Wait for Server #1 stream (sending a real trusted tap mid-wait for click-to-play embeds!)
                    val firstWaitBudget = if (servers.size > 1) {
                        minOf(2_200L, (hardDeadlineMs - System.currentTimeMillis()).coerceAtLeast(700L))
                    } else {
                        (hardDeadlineMs - System.currentTimeMillis()).coerceAtLeast(1_500L)
                    }
                    withTimeoutOrNull(firstWaitBudget) {
                        var waited = 0L
                        while (isActive && !destroyed.get() && waited < firstWaitBudget && com.hikari.app.web.HeadlessCapture.currentCancelGen() == startGen) {
                            if (mediaMap.values.any { it.fromNetworkIntercept }) {
                                delay(350L)
                                break
                            }
                            if (waited == 600L || waited == 1_400L) {
                                dispatchTrustedCenterTap(webView)
                                if (!isTamperSensitive) evaluateJsQuiet(webView, SNIFFER_HOOK_JS)
                                evaluateJsQuiet(webView, DOM_PROBE_AND_PLAY_JS)
                            }
                            delay(200L)
                            waited += 200L
                        }
                    }

                    // ACTIVE ALL-SERVER CYCLING: click through every remaining server button!
                    if (cycleServers && servers.size > 1 && !destroyed.get()) {
                        val remainingServers = servers
                            .filterNot { it.idx == initialActive?.idx }
                            .take((maxServersToTry - 1).coerceAtLeast(1))

                        for (srv in remainingServers) {
                            val leftMs = hardDeadlineMs - System.currentTimeMillis()
                            if (leftMs < 1_000L || destroyed.get() || mediaMap.size >= maxStreams) break

                            activeServerLabel.set(srv.label)
                            val (sSig, fSig) = resetServerSignals()
                            val prevStreams = mediaMap.size
                            val prevIframes = iframeMap.size

                            clickServerButton(webView, srv.idx)
                            delay(300L)
                            dispatchTrustedCenterTap(webView)
                            if (!isTamperSensitive) evaluateJsQuiet(webView, SNIFFER_HOOK_JS)
                            evaluateJsQuiet(webView, DOM_PROBE_AND_PLAY_JS)

                            val perServerBudget = minOf(1_850L, (hardDeadlineMs - System.currentTimeMillis()).coerceAtLeast(500L))
                            withTimeoutOrNull(perServerBudget) {
                                var waited = 0L
                                while (isActive && !destroyed.get() && waited < perServerBudget && com.hikari.app.web.HeadlessCapture.currentCancelGen() == startGen) {
                                    if (sSig.isCompleted || mediaMap.size > prevStreams) {
                                        delay(300L)
                                        break
                                    }
                                    if ((fSig.isCompleted || iframeMap.size > prevIframes) && waited >= 700L) {
                                        delay(450L)
                                        break
                                    }
                                    if (waited == 600L) {
                                        dispatchTrustedCenterTap(webView)
                                        evaluateJsQuiet(webView, DOM_PROBE_AND_PLAY_JS)
                                    }
                                    delay(200L)
                                    waited += 200L
                                }
                            }
                        }
                    } else if (mediaMap.isEmpty() && !destroyed.get()) {
                        val extraLeft = (hardDeadlineMs - System.currentTimeMillis()).coerceAtMost(2_800L)
                        if (extraLeft > 600L) {
                            dispatchTrustedCenterTap(webView)
                            evaluateJsQuiet(webView, DOM_PROBE_AND_PLAY_JS)
                            withTimeoutOrNull(extraLeft) {
                                streamSignal.get().await()
                                delay(400L)
                            }
                        }
                    }

                    runCatching { CookieManager.getInstance()?.flush() }
                }
            } finally {
                destroyWebViewSafely(webView, destroyed)
            }

            // ZERO-LOSS RETURN: always return every stream, subtitle, and server iframe captured!
            val iframeList = iframeMap.values.toList()
            Logs.log(
                "UniversalSniff",
                "sniff done url=$targetUrl media=${mediaMap.size} subs=${subsMap.size} iframes=${iframeList.size} servers=${discoveredServerLabels.distinct().size}"
            )
            WebViewSniffResult(
                media = mediaMap.values.toList(),
                subtitles = subsMap.values.toList(),
                discoveredIframes = iframeList.map { it.url },
                iframeCandidates = iframeList,
                discoveredServers = discoveredServerLabels.distinct(),
                finalUrl = latestUrl
            )
        }
    }

    /**
     * Renders a JS-driven SPA or Cloudflare-gated webpage in a headless WebView and returns its
     * fully hydrated HTML DOM + harvested session cookies (zero-loss on timeout).
     */
    @SuppressLint("SetJavaScriptEnabled")
    suspend fun renderDomHtml(
        targetUrl: String,
        referer: String? = null,
        customHeaders: Map<String, String> = emptyMap(),
        timeoutMs: Long = 9_000L,
        scrollRounds: Int = 0,
        allowImages: Boolean = false,
        awaitReaderImages: Boolean = false,
        paginationPages: Int = 0,
        onReaderImagesUpdate: ((List<String>) -> Unit)? = null,
        onPaginationHtmlUpdate: ((String) -> Unit)? = null,
    ): RenderedDomResult? {
        if (!isWebViewAvailable()) return null

        return webViewMutex.withLock {
            // Stock WebView UA by default: a hard-coded desktop/mobile Chrome
            // string mismatches the WebView JS environment and Cloudflare's
            // managed check loops on it forever. Only an explicit caller UA
            // overrides the stock one.
            val ua = customHeaders["User-Agent"]?.takeIf { it.isNotBlank() }
                ?: runCatching {
                    (context.applicationContext as? com.hikari.app.HikariApp)
                        ?.effectiveWebViewUa()
                }.getOrNull()?.takeIf { it.isNotBlank() }
                ?: runCatching { WebSettings.getDefaultUserAgent(context) }
                    .getOrDefault(CHROME_MOBILE_UA)
            val pageFinished = CompletableDeferred<Unit>()
            val destroyed = AtomicBoolean(false)
            var latestUrl = targetUrl
            var bestHtml = ""
            var fallbackHtml = ""
            var bestCards = -1
            val harvestedImages = java.util.Collections.synchronizedSet(LinkedHashSet<String>())
            // Separate fallback bucket for shouldInterceptRequest hits: network arrival order
            // is scrambled vs reading order, so these must NEVER pollute API/DOM reading order.
            val networkImages = java.util.Collections.synchronizedSet(LinkedHashSet<String>())
            val adImageRegex = Regex("(logo|avatar|icon|banner|sponsor|promo|advert|gotaku|favicon|emoji|badge|doubleclick|googlesyndication|tracker|analytics)", RegexOption.IGNORE_CASE)
            val pageImgExtRegex = Regex("""\.(jpe?g|png|webp|avif)(\?|#|$)""", RegexOption.IGNORE_CASE)
            val pageImgCdnRegex = Regex("""/(chapter|chapters|manga|comic|pages?|reader|webtoon|uploads?|media|storage|img|images?)/""", RegexOption.IGNORE_CASE)
            val nonImageExtRegex = Regex("""\.(js|mjs|css|json|html?|svg|woff2?|ttf|eot|ico|mp4|webm|m3u8)(\?|#|$)""", RegexOption.IGNORE_CASE)
            var webView: WebView? = null

            try {
                // No artificial timeout on DOM/catalogue sniffing; cancels cleanly on exit.
                withTimeoutOrNull(86_400_000L) {
                    withContext(Dispatchers.Main) {
                        val wv = WebView(context.applicationContext)
                        webView = wv
                        com.hikari.app.web.HeadlessCapture.registerExternalWebView(wv)
                        layoutHeadlessWebView(wv)
                        configureHeadlessSettings(wv, ua, blockImages = !allowImages)

                        wv.webChromeClient = object : WebChromeClient() {
                            override fun onJsAlert(v: WebView?, u: String?, m: String?, r: JsResult?): Boolean {
                                r?.cancel(); return true
                            }
                            override fun onJsConfirm(v: WebView?, u: String?, m: String?, r: JsResult?): Boolean {
                                r?.cancel(); return true
                            }
                        }

                        wv.webViewClient = object : WebViewClient() {
                            override fun shouldInterceptRequest(view: WebView?, request: WebResourceRequest?): WebResourceResponse? {
                                val reqUrl = request?.url?.toString() ?: return null
                                if (UniversalAdBlocker.isAdOrTrackerUrl(reqUrl)) return emptyWebResponse()
                                val path = runCatching { Uri.parse(reqUrl).path.orEmpty().lowercase() }.getOrDefault("")
                                if (awaitReaderImages && !adImageRegex.containsMatchIn(reqUrl) && !nonImageExtRegex.containsMatchIn(reqUrl)) {
                                    val looksLikePage = pageImgExtRegex.containsMatchIn(reqUrl) || pageImgCdnRegex.containsMatchIn(reqUrl)
                                    if (looksLikePage && !reqUrl.contains("/assets/", true) && !reqUrl.contains("/static/", true)) {
                                        networkImages.add(reqUrl)
                                    }
                                }
                                if (!allowImages && DOM_BLOCKED_EXTENSIONS.any { path.endsWith(it) }) return emptyWebResponse()
                                return null
                            }

                            override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
                                if (awaitReaderImages && view != null) {
                                    // Early hook: capture chapter page image URLs straight from SPA
                                    // fetch() / XMLHttpRequest JSON responses (e.g. comix.li) before
                                    // virtualized DOM nodes ever mount or unmount.
                                    runCatching {
                                        view.evaluateJavascript(
                                            "(function(){if(window.__hikariHooked)return;window.__hikariHooked=1;window.__hikariHarvested=window.__hikariHarvested||[];window.__hikariApiImages=window.__hikariApiImages||[];var hSet=new Set(window.__hikariHarvested);var aSet=new Set(window.__hikariApiImages);function hasImgExt(u){return /\\.(?:jpe?g|png|webp|avif)(?:\\?|#|$)/i.test(u);}function isBad(u){if(typeof u!=='string'||!/^https?:\\/\\//i.test(u))return true;if(/(logo|avatar|icon|banner|sponsor|advert|gotaku|favicon|emoji|doubleclick|googlesyndication|tracker|analytics|\\/api\\/|\\.(?:m?js|css|html?|json|xml|svg|woff2?|ttf|eot|mp4|webm|m3u8|php)(?:\\?|#|$))/i.test(u))return true;if(/\\/chapters?\\//i.test(u)&&!hasImgExt(u))return true;return false;}function addUrl(u,fromApi){if(isBad(u))return;if(hasImgExt(u)){if(!hSet.has(u)){hSet.add(u);window.__hikariHarvested.push(u);}if(fromApi&&!aSet.has(u)){aSet.add(u);window.__hikariApiImages.push(u);}}else if(!fromApi&&/\\/(?:manga|comic|pages?|reader|webtoon|uploads?|media|storage|img|images?)\\//i.test(u)){if(!hSet.has(u)){hSet.add(u);window.__hikariHarvested.push(u);}}}function scanText(t){try{var m=t.match(/https?:\\\\?\\/\\\\?\\/[^\"'\\s<>\\\\]+?\\.(?:jpe?g|png|webp|avif)(?:\\?[^\"'\\s<>\\\\]*)?/ig);if(m){for(var i=0;i<m.length&&i<400;i++){addUrl(m[i].replace(/\\\\\\//g,'/'),true);}}}catch(e){}}var origFetch=window.fetch;if(origFetch){window.fetch=function(){return origFetch.apply(this,arguments).then(function(r){try{var ct=(r.headers.get('content-type')||'').toLowerCase();if(ct.indexOf('json')>=0||ct.indexOf('text')>=0){r.clone().text().then(scanText);}}catch(e){}return r;});};}var origOpen=XMLHttpRequest.prototype.open;var origSend=XMLHttpRequest.prototype.send;XMLHttpRequest.prototype.open=function(m,u){this.__hUrl=u;return origOpen.apply(this,arguments);};XMLHttpRequest.prototype.send=function(){this.addEventListener('load',function(){try{if(this.responseText)scanText(this.responseText);}catch(e){}});return origSend.apply(this,arguments);};})();",
                                            null,
                                        )
                                    }
                                }
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                if (!url.isNullOrBlank()) latestUrl = url
                                if (!pageFinished.isCompleted) pageFinished.complete(Unit)
                            }

                            override fun onRenderProcessGone(view: WebView?, detail: RenderProcessGoneDetail?): Boolean {
                                destroyed.set(true)
                                return true
                            }
                        }

                        val loadHeaders = LinkedHashMap<String, String>()
                        if (!referer.isNullOrBlank()) loadHeaders["Referer"] = referer
                        customHeaders.forEach { (k, v) ->
                            if (k.isNotBlank() && v.isNotBlank() && !k.equals("User-Agent", ignoreCase = true)) {
                                loadHeaders[k] = v
                            }
                        }
                        wv.loadUrl(targetUrl, loadHeaders)
                    }

                    withTimeoutOrNull(minOf(4_500L, (timeoutMs - 2_000L).coerceAtLeast(1_500L))) {
                        pageFinished.await()
                    }

                    repeat(4) { attempt ->
                        if (destroyed.get()) return@repeat
                        delay(if (attempt == 0) 750L else 1_050L)
                        val snap = evaluateDomSnapshot(webView)
                        if (snap != null) {
                            val isChallenge = snap.title.contains("just a moment", true) ||
                                snap.title.contains("attention required", true) ||
                                snap.title.contains("ddos-guard", true)
                            if (isChallenge) {
                                // Never let a check interstitial become the
                                // "best" capture: keep it only as a last
                                // resort when no real page ever arrives.
                                if (snap.html.length > fallbackHtml.length) fallbackHtml = snap.html
                            } else if (snap.html.length > bestHtml.length || snap.cards > bestCards) {
                                bestHtml = snap.html
                                bestCards = snap.cards
                            }
                            if (!isChallenge && (snap.cards >= 6 || snap.bodyTextLen >= 1_200)) {
                                return@repeat
                            }
                        }
                    }

                    // Scroll rounds (manga title/chapter pages): chapter
                    // lists paginate on scroll and chapter page images are
                    // lazy-loaded by intersection — without scrolling, the
                    // DOM only ever contains the first chunk / placeholders,
                    // while ad banners (eager) are fully present. Scroll to
                    // the bottom, promote lazy img sources, and snapshot
                    // until the DOM stops growing.
                    if (scrollRounds > 0) {
                        var lastLen = bestHtml.length
                        var stableRounds = 0
                        repeat(scrollRounds) {
                            if (destroyed.get()) return@repeat
                            evaluateJsQuiet(webView, SCROLL_AND_PROMOTE_JS)
                            delay(700L)
                            val snap = evaluateDomSnapshot(webView)
                            if (snap != null && snap.html.length > bestHtml.length) {
                                bestHtml = snap.html
                                if (snap.cards > bestCards) bestCards = snap.cards
                            }
                            val nowLen = bestHtml.length
                            if (nowLen <= lastLen + 256) {
                                stableRounds++
                                if (stableRounds >= 2) return@repeat
                            } else {
                                stableRounds = 0
                            }
                            lastLen = nowLen
                        }
                    }

                    // Reader pages (chapter images): JS-mounted readers only
                    // put real <img> elements in the DOM after their own
                    // fetch + challenge pass. Poll until plausible page
                    // images actually exist (scroll-promoting between polls)
                    // instead of snapshotting placeholders/ads.
                    if (awaitReaderImages && !destroyed.get()) {
                        var polls = 0
                        var lastCount = -1
                        var maxCount = 0
                        var stable = 0
                        var finalCount = 0
                        var lastApiCount = -1
                        var apiStable = 0
                        var apiCount = 0
                        // Give a JS-mounted reader a moment to mount its first
                        // page (and finish its own chapter API call) before
                        // scrolling, so the top of a long-strip chapter is
                        // never scrolled past before it exists.
                        var warm = 0
                        while (warm < 10 && !destroyed.get()) {
                            val rawCount = evaluateJsValue(webView, READER_IMG_COUNT_JS)
                            val count = rawCount?.trim()?.trim('"')?.toIntOrNull() ?: 0
                            val rawApiCount = evaluateJsValue(webView, "(window.__hikariApiImages?window.__hikariApiImages.length:0)")
                            apiCount = rawApiCount?.trim()?.trim('"')?.toIntOrNull() ?: 0
                            finalCount = count
                            if (count > 0 || apiCount >= 4) break
                            warm++
                            delay(220L)
                        }
                        while (polls < 75 && !destroyed.get() && kotlinx.coroutines.currentCoroutineContext()[kotlinx.coroutines.Job]?.isActive != false) {
                            val rawCount = evaluateJsValue(webView, READER_IMG_COUNT_JS)
                            val count = rawCount?.trim()?.trim('"')?.toIntOrNull() ?: 0
                            val rawApiCount = evaluateJsValue(webView, "(window.__hikariApiImages?window.__hikariApiImages.length:0)")
                            apiCount = rawApiCount?.trim()?.trim('"')?.toIntOrNull() ?: 0
                            if (apiCount >= 4) {
                                if (apiCount == lastApiCount) apiStable++ else apiStable = 0
                                lastApiCount = apiCount
                            }
                            finalCount = count
                            if (count > maxCount) maxCount = count
                            val changed = count != lastCount
                            // Snapshot on every count change (not every poll):
                            // long-strip readers only add <img> nodes as pages
                            // enter the viewport, so each growth is a batch of
                            // pages that must end up in bestHtml.
                            if (changed && count > 0) {
                                val snap2 = evaluateDomSnapshot(webView)
                                if (snap2 != null && snap2.html.length > bestHtml.length) {
                                    bestHtml = snap2.html
                                }
                            }
                            // Continuously harvest visible reader images, CSS background-images,
                            // and SPA fetch-hooked URLs into window.__hikariHarvested so virtualised
                            // readers (e.g. comix.li) never lose pages when scrolling — and stream
                            // newly discovered page URLs immediately so Page 1 renders right away!
                            runCatching {
                                val hJson = evaluateJsValue(
                                    webView,
                                    "(function(){window.__hikariHarvested=window.__hikariHarvested||[];var a=[];var s=new Set();function push(u){if(u&&u.indexOf('http')===0&&!s.has(u)){s.add(u);a.push(u);}}(window.__hikariApiImages||[]).forEach(push);document.querySelectorAll('img').forEach(function(i){var u=i.currentSrc||i.src||i.getAttribute('data-src')||i.getAttribute('data-original')||i.getAttribute('data-lazy-src')||i.getAttribute('data-url')||'';if(u.indexOf('http')!==0)return;var cn=(i.className||'')+' '+(i.id||'');var isReader=/rpage|page-img|chapter|comic|reader|manga|webtoon/i.test(cn);if(isReader||(i.naturalWidth>=240&&i.naturalHeight>=240&&i.naturalWidth<=i.naturalHeight*2.1)){push(u);}});document.querySelectorAll('[style*=\"background-image\"]').forEach(function(el){var st=el.getAttribute('style')||'';var m=st.match(/url\\([\"']?(https?:\\/\\/[^\"')]+)[\"']?\\)/i);if(m&&m[1])push(m[1]);});(window.__hikariHarvested||[]).forEach(push);window.__hikariHarvested=a;return JSON.stringify(a);})()",
                                )
                                if (onReaderImagesUpdate != null && !hJson.isNullOrBlank() && hJson != "null") {
                                    val unq = JSONObject("{\"v\":$hJson}").optString("v", "")
                                    if (unq.startsWith("[")) {
                                        val beforeSize = harvestedImages.size
                                        val arr = org.json.JSONArray(unq)
                                        for (idx in 0 until arr.length()) {
                                            val u = arr.optString(idx)
                                            val low = u.lowercase()
                                            val isApiEndpoint = low.contains("/api/") ||
                                                low.contains("/chapters/") && !low.contains(".jpg") && !low.contains(".jpeg") && !low.contains(".png") && !low.contains(".webp") && !low.contains(".avif") ||
                                                low.substringBefore('?').endsWith(".json")
                                            if (u.startsWith("http") && !isApiEndpoint && !adImageRegex.containsMatchIn(u) && !nonImageExtRegex.containsMatchIn(u)) {
                                                harvestedImages.add(u)
                                            }
                                        }
                                        if (harvestedImages.size > beforeSize) {
                                            runCatching { onReaderImagesUpdate.invoke(harvestedImages.toList()) }
                                        }
                                    }
                                }
                            }
                            if (count > 0 && !changed) stable++ else stable = 0
                            lastCount = count
                            // Fast exit: if the SPA chapter JSON API already yielded the full image list,
                            // stop immediately instead of wasting 6+ seconds scrolling a virtualized DOM!
                            if (apiCount >= 4 && apiStable >= 2) {
                                polls++
                                break
                            }
                            if (polls == 4 || polls == 8) {
                                evaluateJsQuiet(
                                    webView,
                                    "(function(){try{window.scrollBy(0,Math.max(800,window.innerHeight));document.querySelectorAll('[class*=\"rpage\"],[class*=\"reader\"],main').forEach(function(e){if(e.scrollHeight>e.clientHeight+100)e.scrollTop=e.scrollHeight;});}catch(e){}})()",
                                )
                            }
                            val scrollRes = evaluateJsValue(webView, SCROLL_AND_PROMOTE_JS)
                            val atBottom = scrollRes?.contains("scrolled:0") == true
                            // Do NOT exit prematurely on virtualized/lazy readers when count <= 3!
                            val domDone = (atBottom && count >= 4 && stable >= 4) ||
                                (atBottom && count in 1..3 && stable >= 10) ||
                                (stable >= 12 && maxCount >= 2)
                            if (domDone) {
                                polls++
                                break
                            }
                            polls++
                            delay(if (count < 1 && apiCount < 1) 250L else 150L)
                        }
                        // Final snapshot after the last scroll step.
                        val lastSnap = evaluateDomSnapshot(webView)
                        if (lastSnap != null && lastSnap.html.length > bestHtml.length) {
                            bestHtml = lastSnap.html
                        }
                        // Drain ordered API list first, then live DOM reading order, then
                        // network-arrival URLs (naturally sorted by filename digits as fallback)
                        // so scrambled network completion order never overwrites true page order.
                        val orderedFinal = LinkedHashSet<String>()
                        runCatching {
                            val liveJson = evaluateJsValue(
                                webView,
                                "(function(){var a=[];var s=new Set();function push(u){if(u&&u.indexOf('http')===0&&!s.has(u)){s.add(u);a.push(u);}}(window.__hikariApiImages||[]).forEach(push);document.querySelectorAll('img').forEach(function(i){var u=i.currentSrc||i.src||i.getAttribute('data-src')||i.getAttribute('data-original')||'';if(u.indexOf('http')===0){var cn=(i.className||'')+'';if(/rpage|page-img|chapter|comic|reader|manga|webtoon/i.test(cn)||(i.naturalWidth>=240&&i.naturalHeight>=240))push(u);}});(window.__hikariHarvested||[]).forEach(push);return JSON.stringify(a);})()",
                            )
                            if (!liveJson.isNullOrBlank() && liveJson != "null") {
                                val unq = JSONObject("{\"v\":$liveJson}").optString("v", "")
                                if (unq.startsWith("[")) {
                                    val arr = org.json.JSONArray(unq)
                                    for (idx in 0 until arr.length()) {
                                        val u = arr.optString(idx)
                                        val low = u.lowercase()
                                        val isApiEndpoint = low.contains("/api/") ||
                                            (low.contains("/chapters/") && !low.contains(".jpg") && !low.contains(".jpeg") && !low.contains(".png") && !low.contains(".webp") && !low.contains(".avif")) ||
                                            low.substringBefore('?').endsWith(".json")
                                        if (u.startsWith("http") && !isApiEndpoint && !adImageRegex.containsMatchIn(u) && !nonImageExtRegex.containsMatchIn(u)) {
                                            orderedFinal.add(u)
                                        }
                                    }
                                }
                            }
                        }
                        if (orderedFinal.isEmpty() && harvestedImages.isNotEmpty()) {
                            orderedFinal.addAll(harvestedImages)
                        }
                        if (orderedFinal.size < networkImages.size) {
                            val tailDigitsRe = Regex("""(?:page|p|img|ch)?[-_/]?(\d+)(?:\.[a-z0-9]{2,5})?(?:[?#]|$)""", RegexOption.IGNORE_CASE)
                            val missingFromOrdered = networkImages.filter { it !in orderedFinal }
                            val numHits = missingFromOrdered.count { tailDigitsRe.find(it.substringAfterLast('/')) != null }
                            val sortedMissing = if (missingFromOrdered.size >= 2 && numHits >= missingFromOrdered.size / 2) {
                                missingFromOrdered.sortedWith(
                                    compareBy(
                                        { tailDigitsRe.find(it.substringAfterLast('/'))?.groupValues?.getOrNull(1)?.toIntOrNull() ?: Int.MAX_VALUE },
                                        { it },
                                    ),
                                )
                            } else missingFromOrdered
                            orderedFinal.addAll(sortedMissing)
                        }
                        if (orderedFinal.isNotEmpty()) {
                            val injectImgs = "<div id=\"hikari-reader-harvest\" style=\"display:none\">" +
                                orderedFinal.joinToString("") { urlItem ->
                                    val safe = urlItem.replace("\"", "&quot;")
                                    "<img data-hikari-harvested=\"1\" src=\"$safe\">"
                                } +
                                "</div>"
                            bestHtml = if (bestHtml.contains("</body>", ignoreCase = true)) {
                                bestHtml.replace(Regex("(?i)</body>")) { injectImgs + "</body>" }
                            } else {
                                bestHtml + injectImgs
                            }
                        }
                        Logs.log(
                            "UniversalSniff",
                            "reader image wait done count=$finalCount max=$maxCount harvested=${orderedFinal.size} net=${networkImages.size} polls=$polls url=$latestUrl",
                        )
                    }

                    // Paginated lists (chapter lists split over numbered
                    // pages): snapshot page 1 contains only that page's
                    // rows, so walk the pager — harvest every page's
                    // anchors, click next, wait for the range to move,
                    // repeat until the last page — then graft all harvested
                    // anchors into the final DOM for the extractor.
                    if (paginationPages > 0 && !destroyed.get()) {
                        val harvested = LinkedHashMap<String, String>()
                        fun harvest(html: String, baseUrl: String) {
                            if (html.isBlank()) return
                            val doc = runCatching { Jsoup.parse(html, baseUrl) }.getOrNull() ?: return
                            for (a in doc.select("a[href]")) {
                                val href = a.absUrl("href").ifBlank { a.attr("abs:href") }.ifBlank { a.attr("href") }
                                if (href.isBlank() || harvested.containsKey(href)) continue
                                if (harvested.size >= 6000) return
                                val clone = a.clone()
                                if (href.startsWith("http", ignoreCase = true)) clone.attr("href", href)
                                harvested[href] = clone.outerHtml()
                            }
                        }
                        fun parseState(raw: String?): JSONObject? = runCatching {
                            if (raw.isNullOrBlank() || raw == "null") return@runCatching null
                            val unquoted = JSONObject("{\"v\":$raw}").optString("v", "")
                            if (unquoted.isBlank()) return@runCatching null
                            JSONObject(unquoted)
                        }.getOrNull()
                        fun injectHarvest(baseHtml: String): String {
                            if (harvested.isEmpty()) return baseHtml
                            val inject = "<div id=\"hikari-pagination-harvest\" " +
                                "style=\"display:none\">" +
                                harvested.values.joinToString("") + "</div>"
                            return if (baseHtml.contains("</body>", ignoreCase = true)) {
                                baseHtml.replace(Regex("(?i)</body>")) { inject + "</body>" }
                            } else {
                                baseHtml + inject
                            }
                        }
                        harvest(bestHtml, latestUrl)
                        if (onPaginationHtmlUpdate != null && harvested.isNotEmpty()) {
                            runCatching { onPaginationHtmlUpdate.invoke(injectHarvest(bestHtml)) }
                        }
                        // Fast path: parallel ?page=N HTTP pagination using the WebView's real
                        // cookies & User-Agent (cuts 10-17 sequential WebView clicks from ~14s to ~1-2s).
                        var parallelOk = false
                        val pageParamMax = runCatching {
                            val pDoc = Jsoup.parse(bestHtml, latestUrl)
                            val qPageRe = Regex("""[?&]page=(\d+)""", RegexOption.IGNORE_CASE)
                            var maxP = 1
                            for (a in pDoc.select("a[href]")) {
                                val h = a.absUrl("href").ifBlank { a.attr("href") }
                                val m = qPageRe.find(h)?.groupValues?.getOrNull(1)?.toIntOrNull()
                                if (m != null && m in 2..60 && m > maxP) maxP = m
                            }
                            maxP
                        }.getOrDefault(1)
                        val parallelLimit = minOf(pageParamMax, paginationPages.coerceAtMost(40))
                        if (parallelLimit >= 2 && !destroyed.get()) {
                            val pBefore = harvested.size
                            val pCookies = runCatching { CookieManager.getInstance()?.getCookie(latestUrl).orEmpty() }.getOrDefault("")
                            val pHdrs = LinkedHashMap<String, String>(customHeaders)
                            if (pCookies.isNotBlank()) pHdrs["Cookie"] = pCookies
                            if (pHdrs.keys.none { it.equals("Referer", true) }) pHdrs["Referer"] = latestUrl
                            val baseNoPage = latestUrl.replace(Regex("""([?&])page=\d+&?"""), "$1").trimEnd('?', '&')
                            val sep = if (baseNoPage.contains('?')) '&' else '?'
                            val pSem = Semaphore(4)
                            val fetchedPages = runCatching {
                                coroutineScope {
                                    (2..parallelLimit).map { pg ->
                                        async {
                                            if (destroyed.get() || !isActive) return@async null
                                            pSem.withPermit {
                                                val pUrl = "$baseNoPage${sep}page=$pg"
                                                val pHtml = runCatching { com.hikari.app.net.Http.getString(pUrl, pHdrs) }.getOrNull()
                                                if (!pHtml.isNullOrBlank() && pHtml.length > 1_500) pUrl to pHtml else null
                                            }
                                        }
                                    }.awaitAll()
                                }
                            }.getOrDefault(emptyList())
                            for (pair in fetchedPages) {
                                if (pair != null) harvest(pair.second, pair.first)
                            }
                            if (harvested.size > pBefore) {
                                parallelOk = true
                                Logs.log("UniversalSniff", "parallel ?page=2..$parallelLimit HTTP hit: $pBefore -> ${harvested.size} links")
                                if (onPaginationHtmlUpdate != null) {
                                    runCatching { onPaginationHtmlUpdate.invoke(injectHarvest(bestHtml)) }
                                }
                            } else {
                                // In-WebView parallel fetch() fallback (batches of 4) for JS/CF-cookie sites
                                // where plain OkHttp gets empty shells or 403s.
                                val batchSize = 4
                                var startPg = 2
                                var inPageAdded = 0
                                while (startPg <= parallelLimit && !destroyed.get() &&
                                    kotlinx.coroutines.currentCoroutineContext()[kotlinx.coroutines.Job]?.isActive != false
                                ) {
                                    val endPg = minOf(startPg + batchSize - 1, parallelLimit)
                                    val urlListJson = (startPg..endPg)
                                        .joinToString(",") { JSONObject.quote("$baseNoPage${sep}page=$it") }
                                    val beforeBatch = harvested.size
                                    evaluateJsQuiet(
                                        webView,
                                        "(function(){window.__hBatchDone=false;window.__hBatchOut=[];var urls=[$urlListJson];Promise.all(urls.map(function(u){return fetch(u,{credentials:'include'}).then(function(r){return r.ok?r.text():'';}).then(function(t){return {u:u,t:t};}).catch(function(){return {u:u,t:''};});})).then(function(res){window.__hBatchOut=res;window.__hBatchDone=true;});})();",
                                    )
                                    var waitedMs = 0
                                    var done = false
                                    while (waitedMs < 4_500 && !destroyed.get()) {
                                        delay(200L)
                                        waitedMs += 200
                                        val flag = evaluateJsValue(webView, "window.__hBatchDone===true?'1':'0'")
                                        if (flag?.contains("1") == true) {
                                            done = true
                                            break
                                        }
                                    }
                                    if (done) {
                                        val rawJson = evaluateJsValue(
                                            webView,
                                            "(function(){try{var o=window.__hBatchOut||[];var out=[];for(var i=0;i<o.length;i++){var t=o[i].t||'';if(t.length>500)out.push({u:o[i].u,t:t});}return JSON.stringify(out);}catch(e){return '[]';}})()",
                                        )
                                        runCatching {
                                            if (!rawJson.isNullOrBlank() && rawJson != "null") {
                                                val unq = JSONObject("{\"v\":$rawJson}").optString("v", "[]")
                                                val arr = JSONArray(unq)
                                                for (k in 0 until arr.length()) {
                                                    val obj = arr.optJSONObject(k) ?: continue
                                                    val pu = obj.optString("u")
                                                    val pt = obj.optString("t")
                                                    if (pu.isNotBlank() && pt.isNotBlank()) harvest(pt, pu)
                                                }
                                            }
                                        }
                                    }
                                    val batchGain = harvested.size - beforeBatch
                                    inPageAdded += batchGain
                                    if (batchGain > 0 && onPaginationHtmlUpdate != null) {
                                        runCatching { onPaginationHtmlUpdate.invoke(injectHarvest(bestHtml)) }
                                    }
                                    // Stop immediately if page batch 1 yielded zero new links (pure CSR shell -> fall back to JS click walk)
                                    if (batchGain == 0) break
                                    startPg = endPg + 1
                                }
                                if (inPageAdded > 0) {
                                    parallelOk = true
                                    Logs.log("UniversalSniff", "in-WebView parallel fetch ?page=2..$parallelLimit added $inPageAdded links")
                                }
                            }
                        }
                        var pagesWalked = 0
                        var stallClicks = 0
                        while (!parallelOk && pagesWalked < paginationPages && !destroyed.get() && kotlinx.coroutines.currentCoroutineContext()[kotlinx.coroutines.Job]?.isActive != false) {
                            val st = parseState(evaluateJsValue(webView, PAGINATION_STATE_JS))
                            val done = st != null && st.optInt("total", 0) > 0 &&
                                st.optInt("to", 0) >= st.optInt("total", 0)
                            if (done || st == null || !st.optBoolean("hasNext", false)) break
                            val beforeSize = harvested.size
                            val clicked = evaluateJsValue(webView, PAGINATION_CLICK_NEXT_JS)
                            if (clicked == null || !clicked.contains("clicked")) break
                            pagesWalked++
                            var waited = 0
                            var moved = false
                            while (waited < 4_500 && !destroyed.get()) {
                                delay(250L)
                                waited += 250
                                val s2 = parseState(evaluateJsValue(webView, PAGINATION_STATE_JS))
                                if (s2 != null) {
                                    val u2 = s2.optString("url", "")
                                    if (u2.startsWith("http", ignoreCase = true)) latestUrl = u2
                                    if (s2.optInt("from", 0) != st.optInt("from", 0) ||
                                        s2.optInt("to", 0) != st.optInt("to", 0) ||
                                        s2.optInt("current", 0) != st.optInt("current", 0) ||
                                        s2.optString("url", "") != st.optString("url", "")
                                    ) {
                                        moved = true
                                        break
                                    }
                                }
                            }
                            delay(400L)
                            val ns = evaluateDomSnapshot(webView)
                            if (ns != null && ns.html.isNotBlank()) {
                                bestHtml = ns.html
                                harvest(ns.html, latestUrl)
                            }
                            if (onPaginationHtmlUpdate != null && harvested.size > beforeSize) {
                                runCatching { onPaginationHtmlUpdate.invoke(injectHarvest(bestHtml)) }
                            }
                            if (!moved && harvested.size == beforeSize) {
                                stallClicks++
                                if (stallClicks >= 2) break
                                delay(600L)
                            } else {
                                stallClicks = 0
                            }
                        }
                        Logs.log(
                            "UniversalSniff",
                            "pagination walk pages=$pagesWalked harvested=${harvested.size} url=$latestUrl",
                        )
                        if (harvested.isNotEmpty()) {
                            bestHtml = injectHarvest(bestHtml)
                        }
                    }

                    runCatching { CookieManager.getInstance()?.flush() }
                }
            } finally {
                destroyWebViewSafely(webView, destroyed)
            }

            val cookies = runCatching { CookieManager.getInstance()?.getCookie(latestUrl).orEmpty() }.getOrDefault("")
            val finalHtml = if (bestHtml.length >= 200) bestHtml else fallbackHtml
            if (finalHtml.length >= 200) {
                RenderedDomResult(html = finalHtml, finalUrl = latestUrl, cookies = cookies)
            } else {
                null
            }
        }
    }

    private data class ServerButtonSpec(val idx: Int, val label: String, val active: Boolean)
    private data class DomSnapshot(val cards: Int, val title: String, val bodyTextLen: Int, val html: String)

    /**
     * Dispatches a genuine hardware-style `MotionEvent` tap in the invisible 1280x720 laid-out
     * WebView so player overlays requiring `isTrusted === true` trigger playback naturally.
     */
    private suspend fun dispatchTrustedCenterTap(webView: WebView?, x: Float = 640f, y: Float = 360f) {
        if (webView == null) return
        withContext(Dispatchers.Main) {
            runCatching {
                val downTime = SystemClock.uptimeMillis()
                val down = MotionEvent.obtain(downTime, downTime, MotionEvent.ACTION_DOWN, x, y, 0)
                val up = MotionEvent.obtain(downTime, downTime + 45L, MotionEvent.ACTION_UP, x, y, 0)
                webView.dispatchTouchEvent(down)
                webView.dispatchTouchEvent(up)
                down.recycle()
                up.recycle()
            }
        }
    }

    private suspend fun evaluateJsQuiet(webView: WebView?, script: String) {
        if (webView == null) return
        runCatching {
            withContext(Dispatchers.Main) {
                webView.evaluateJavascript(script, null)
            }
        }
    }

    /** evaluateJavascript that returns the JS result value (unquoted by the
     *  caller as needed). Null on any failure/timeout. */
    private suspend fun evaluateJsValue(webView: WebView?, script: String): String? {
        if (webView == null) return null
        val deferred = CompletableDeferred<String?>()
        withContext(Dispatchers.Main) {
            runCatching {
                webView.evaluateJavascript(script) { raw ->
                    deferred.complete(raw)
                }
            }.onFailure { deferred.complete(null) }
        }
        return withTimeoutOrNull(2_500L) { deferred.await() }
    }

    private suspend fun enumerateServerButtons(webView: WebView?): List<ServerButtonSpec> {
        if (webView == null) return emptyList()
        val deferred = CompletableDeferred<List<ServerButtonSpec>>()
        withContext(Dispatchers.Main) {
            runCatching {
                webView.evaluateJavascript(ENUMERATE_SERVERS_JS) { raw ->
                    val parsed = runCatching {
                        if (raw.isNullOrBlank() || raw == "null") return@runCatching emptyList<ServerButtonSpec>()
                        val unquoted = JSONObject("{\"v\":$raw}").optString("v", "[]")
                        val arr = JSONArray(unquoted)
                        buildList {
                            for (i in 0 until arr.length()) {
                                val obj = arr.optJSONObject(i) ?: continue
                                val label = obj.optString("label", "").trim()
                                if (label.isNotBlank()) {
                                    add(ServerButtonSpec(obj.optInt("idx", i), label, obj.optBoolean("active", false)))
                                }
                            }
                        }
                    }.getOrDefault(emptyList())
                    deferred.complete(parsed)
                }
            }.onFailure { deferred.complete(emptyList()) }
        }
        return withTimeoutOrNull(1_500L) { deferred.await() }.orEmpty()
    }

    private suspend fun clickServerButton(webView: WebView?, idx: Int) {
        if (webView == null) return
        val script = """
            (function() {
                try {
                    var el = document.querySelector('[data-hikari-srv-idx="$idx"]');
                    if (!el) return;
                    if (el.tagName === 'OPTION' && el.parentElement && el.parentElement.tagName === 'SELECT') {
                        el.parentElement.value = el.value;
                        el.selected = true;
                        el.parentElement.dispatchEvent(new Event('change', { bubbles: true }));
                    } else {
                        el.scrollIntoView && el.scrollIntoView({ block: 'center' });
                        el.click();
                    }
                } catch(e) {}
            })();
        """.trimIndent()
        evaluateJsQuiet(webView, script)
    }

    private suspend fun evaluateDomSnapshot(webView: WebView?): DomSnapshot? {
        if (webView == null) return null
        val deferred = CompletableDeferred<DomSnapshot?>()
        withContext(Dispatchers.Main) {
            runCatching {
                webView.evaluateJavascript(DOM_SNAPSHOT_JS) { raw ->
                    val parsed = runCatching {
                        if (raw.isNullOrBlank() || raw == "null") return@runCatching null
                        val unquoted = JSONObject("{\"v\":$raw}").optString("v", "")
                        if (unquoted.isBlank()) return@runCatching null
                        val obj = JSONObject(unquoted)
                        DomSnapshot(
                            cards = obj.optInt("cards", 0),
                            title = obj.optString("title", ""),
                            bodyTextLen = obj.optInt("bodyTextLen", 0),
                            html = obj.optString("html", "")
                        )
                    }.getOrNull()
                    deferred.complete(parsed)
                }
            }.onFailure { deferred.complete(null) }
        }
        return withTimeoutOrNull(2_000L) { deferred.await() }
    }

    private fun layoutHeadlessWebView(wv: WebView) {
        runCatching {
            val wSpec = View.MeasureSpec.makeMeasureSpec(1280, View.MeasureSpec.EXACTLY)
            val hSpec = View.MeasureSpec.makeMeasureSpec(720, View.MeasureSpec.EXACTLY)
            wv.measure(wSpec, hSpec)
            wv.layout(0, 0, 1280, 720)
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun configureHeadlessSettings(wv: WebView, userAgent: String, blockImages: Boolean) {
        wv.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            mediaPlaybackRequiresUserGesture = false
            loadsImagesAutomatically = !blockImages
            blockNetworkImage = blockImages
            mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
            useWideViewPort = true
            loadWithOverviewMode = true
            cacheMode = WebSettings.LOAD_DEFAULT
            userAgentString = userAgent
            setSupportMultipleWindows(false)
            javaScriptCanOpenWindowsAutomatically = false
        }
        runCatching {
            CookieManager.getInstance().apply {
                setAcceptCookie(true)
                setAcceptThirdPartyCookies(wv, true)
            }
        }
    }

    private fun emptyWebResponse(): WebResourceResponse =
        WebResourceResponse("text/plain", "utf-8", ByteArrayInputStream(ByteArray(0)))

    private suspend fun destroyWebViewSafely(webView: WebView?, destroyed: AtomicBoolean) {
        if (webView == null) return
        if (!destroyed.compareAndSet(false, true)) return
        com.hikari.app.web.HeadlessCapture.unregisterExternalWebView(webView)
        withContext(NonCancellable + Dispatchers.Main) {
            runCatching {
                webView.stopLoading()
                webView.loadUrl("about:blank")
                webView.clearHistory()
                webView.removeAllViews()
                webView.destroy()
            }
        }
    }
}
