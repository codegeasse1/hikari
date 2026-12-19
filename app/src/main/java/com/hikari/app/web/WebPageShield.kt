package com.hikari.app.web

import android.annotation.SuppressLint
import android.content.Context
import android.webkit.WebView
import androidx.webkit.ScriptHandler
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import org.json.JSONObject
import java.net.URI
import java.util.Collections
import java.util.WeakHashMap

/**
 * Document-start browser shield and popup/hijack guard for Hikari's WebView.
 * Runs before page ad scripts in every frame:
 *  - Wraps `EventTarget.prototype.addEventListener` so tap handlers attached by
 *    foreign ad scripts cannot call `window.open` (Strict mode drops foreign
 *    global click/touch listeners completely).
 *  - Intercepts `target=_blank` links and `window.open` safely through a
 *    main-frame `WebMessageListener`, preserving legitimate same-site / tapped
 *    navigation while blocking pop-unders and random CloudFront loaders.
 *  - Blocks un-gestured or foreign-script `window.navigation` tap hijacks.
 *  - Removes invisible full-screen z-index click-catcher overlays while
 *    keeping Cloudflare/hCaptcha/reCAPTCHA verification challenges untouched.
 */
object WebPageShield {

    enum class Level { STANDARD, STRICT }

    data class Tap(val at: Long, val href: String?)

    interface Host {
        fun openTab(url: String, background: Boolean)
        fun onPopupHeld(url: String)
        fun onHijackHeld(url: String)
    }

    const val TAP_WINDOW_MS = 1_500L
    private const val PREFS = "hikari_page_shield"

    private val taps: MutableMap<WebView, Tap> = Collections.synchronizedMap(WeakHashMap())
    private val hosts: MutableMap<WebView, Host> = Collections.synchronizedMap(WeakHashMap())
    private val attached: MutableMap<WebView, Boolean> = Collections.synchronizedMap(WeakHashMap())
    private val shieldHandlers: MutableMap<WebView, ScriptHandler> = Collections.synchronizedMap(WeakHashMap())

    private val RX_POPUNDER_CLOUDFRONT = Regex(
        "^https?://[a-z0-9]{10,16}\\.cloudfront\\.net/?\\?[a-z]{3,8}=\\d{3,}(&[^/]*)?$",
        RegexOption.IGNORE_CASE,
    )

    private val TWO_LEVEL_SUFFIXES = setOf(
        "co.uk", "org.uk", "ac.uk", "com.au", "net.au", "co.jp", "ne.jp", "co.kr",
        "co.in", "net.in", "com.br", "com.bd", "net.bd", "com.pk", "com.tr",
        "com.mx", "com.ar", "com.cn", "com.tw", "com.hk", "co.id", "my.id",
        "web.id", "com.vn", "co.za", "com.sg", "com.my", "com.ph", "co.nz",
        "com.ua", "com.ru", "co.th", "in.th",
    )

    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun hostOf(url: String?): String? =
        url?.trim()?.substringAfter("://", "")
            ?.substringBefore('/')?.substringBefore('?')?.substringBefore('#')
            ?.substringAfterLast('@')?.substringBefore(':')
            ?.lowercase()?.trimEnd('.')
            ?.takeIf { it.isNotBlank() }

    fun siteKey(host: String): String {
        val h = host.lowercase().trimEnd('.').removePrefix("www.")
        if (h.all { it.isDigit() || it == '.' } || h.contains(':')) return h
        val parts = h.split('.')
        if (parts.size <= 2) return h
        val last2 = parts.takeLast(2).joinToString(".")
        return if (last2 in TWO_LEVEL_SUFFIXES) parts.takeLast(3).joinToString(".") else last2
    }

    fun sameSite(urlA: String?, urlB: String?): Boolean {
        val ha = hostOf(urlA) ?: return false
        val hb = hostOf(urlB) ?: return false
        return siteKey(ha) == siteKey(hb)
    }

    fun isPopunderLoader(url: String): Boolean = RX_POPUNDER_CLOUDFRONT.matches(url.trim())

    fun level(c: Context, urlOrHost: String?): Level {
        val host = hostOf(urlOrHost) ?: urlOrHost?.trim()?.lowercase()?.takeIf { it.isNotBlank() } ?: return Level.STANDARD
        val k = siteKey(host)
        return if (prefs(c).getBoolean("strict_$k", false)) Level.STRICT else Level.STANDARD
    }

    fun setLevel(c: Context, urlOrHost: String?, level: Level) {
        val host = hostOf(urlOrHost) ?: urlOrHost?.trim()?.lowercase()?.takeIf { it.isNotBlank() } ?: return
        val k = siteKey(host)
        prefs(c).edit().putBoolean("strict_$k", level == Level.STRICT).apply()
    }

    fun strictSites(c: Context): List<String> =
        prefs(c).all.filter { (k, v) -> k.startsWith("strict_") && v == true }
            .keys.map { it.removePrefix("strict_") }.sorted()

    fun isTapHijack(currentUrl: String?, targetUrl: String, tap: Tap?, nowMs: Long, isServerRedirect: Boolean): Boolean {
        if (isServerRedirect || tap == null || nowMs - tap.at !in 0..TAP_WINDOW_MS) return false
        val t = targetUrl.trim()
        if (!t.startsWith("http://", true) && !t.startsWith("https://", true)) return false
        if (sameSite(currentUrl, t)) return false
        val href = tap.href?.takeIf { it.startsWith("http", true) } ?: return true
        return !sameSite(href, t)
    }

    fun shouldAllowWindow(
        currentUrl: String?,
        targetUrl: String,
        tap: Tap?,
        nowMs: Long,
        fromForeignScript: Boolean,
        isAdTarget: Boolean,
        level: Level,
        blockPopups: Boolean,
        explicitAllow: Boolean,
    ): Boolean {
        val t = targetUrl.trim()
        if (!t.startsWith("http://", true) && !t.startsWith("https://", true)) return false
        if (isAdTarget) return false
        // The site's own pages always open (see the isAd lambda): a
        // same-site window is navigation, never a pop-up, regardless of
        // which script opened it.
        if (sameSite(currentUrl, t)) return true
        if (fromForeignScript) return false
        if (tap == null || nowMs - tap.at !in 0..TAP_WINDOW_MS) return explicitAllow
        if (sameSite(currentUrl, t)) return true
        if (tap.href != null && sameSite(tap.href, t)) return true
        if (explicitAllow) return true
        if (blockPopups) return false
        return level == Level.STANDARD
    }

    fun lastTap(view: WebView?): Tap? = view?.let { taps[it] }

    fun bind(view: WebView, host: Host) {
        hosts[view] = host
    }

    @SuppressLint("RequiresFeature")
    fun attach(
        view: WebView,
        context: Context,
        pageUrl: () -> String?,
        isWhitelisted: (String?) -> Boolean,
        isAd: (String) -> Boolean,
        blockPopups: () -> Boolean,
        isExplicitAllow: (String) -> Boolean,
        installScript: Boolean = true,
    ): Boolean {
        if (attached[view] != true && WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER)) {
            val ok = runCatching {
                WebViewCompat.addWebMessageListener(view, "HikariShield", setOf("*")) { v, message, _, isMainFrame, _ ->
                    if (!isMainFrame) return@addWebMessageListener
                    val o = runCatching { JSONObject(message.data.orEmpty()) }.getOrNull() ?: return@addWebMessageListener
                    val now = System.currentTimeMillis()
                    val href = o.optString("u").takeIf { it.startsWith("http", true) }
                    when (o.optString("t")) {
                        "tap" -> taps[v] = Tap(now, href)
                        "hijack" -> if (href != null) {
                            val page = pageUrl()
                            if (isWhitelisted(hostOf(page))) hosts[v]?.openTab(href, false)
                            else hosts[v]?.onHijackHeld(href)
                        }
                        "blank" -> if (href != null) {
                            taps[v] = Tap(now, href)
                            val page = pageUrl()
                            if (isWhitelisted(hostOf(page)) || !isAd(href)) {
                                hosts[v]?.openTab(href, false)
                            } else {
                                hosts[v]?.onPopupHeld(href)
                            }
                        }
                        "open" -> if (href != null) {
                            val page = pageUrl()
                            if (isWhitelisted(hostOf(page))) {
                                hosts[v]?.openTab(href, false)
                                return@addWebMessageListener
                            }
                            val lvl = level(context, page)
                            val foreign = o.optBoolean("f")
                            val ad = isAd(href)
                            if (shouldAllowWindow(
                                    currentUrl = page,
                                    targetUrl = href,
                                    tap = taps[v],
                                    nowMs = now,
                                    fromForeignScript = foreign,
                                    isAdTarget = ad,
                                    level = lvl,
                                    blockPopups = blockPopups(),
                                    explicitAllow = isExplicitAllow(href),
                                )
                            ) {
                                hosts[v]?.openTab(href, false)
                            } else {
                                hosts[v]?.onPopupHeld(href)
                            }
                        }
                    }
                }
                true
            }.getOrDefault(false)
            if (ok) attached[view] = true
        }
        if (!installScript) return attached[view] == true
        return installDocumentStartScript(view, context)
    }

    @SuppressLint("RequiresFeature")
    fun installDocumentStartScript(view: WebView, context: Context): Boolean {
        shieldHandlers.remove(view)?.let { h -> runCatching { h.remove() } }
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) return false
        return runCatching {
            val h = WebViewCompat.addDocumentStartJavaScript(
                view,
                script(strictSites(context)),
                setOf("*"),
            )
            shieldHandlers[view] = h
            true
        }.getOrDefault(false)
    }

    fun removeDocumentStartScript(view: WebView) {
        shieldHandlers.remove(view)?.let { h -> runCatching { h.remove() } }
    }

    fun script(strict: List<String>): String {
        val genericCss = runCatching {
            val sels = com.hikari.app.net.AdBlocker.BUILTIN_COSMETIC_SELECTORS +
                listOf(
                    ".ad-container", ".ad-wrapper", ".ad-slot", ".adsbox", ".adsbygoogle",
                    "[id^=\"google_ads\"]", "[id^=\"div-gpt-ad\"]", "[class*=\"sponsored\"]",
                    "[class*=\"advert\"]", "[id*=\"banner-ad\"]", "[class*=\"popunder\"]",
                    "iframe[src*=\"doubleclick\"]", "iframe[src*=\"/ads/\"]",
                )
            sels.filter { it.isNotBlank() && !it.contains('"') && !it.contains('\\') }
                .joinToString(",") + "{display:none!important;}"
        }.getOrDefault("")
        val cssLiteral = "\"" + genericCss
            .replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n") + "\""
        return DOCUMENT_START_JS
            .replace(
                "__STRICT__",
                strict.filter { s -> s.all { it.isLetterOrDigit() || it == '.' || it == '-' } }
                    .joinToString(",") { "'$it'" },
            )
            .replace("__COSMETIC__", cssLiteral)
    }

    private const val DOCUMENT_START_JS = """(function(){try{
if(window.__hikariPageShield)return;window.__hikariPageShield=1;
var top=(window.top===window);
var post=function(o){try{if(top&&window.HikariShield)HikariShield.postMessage(JSON.stringify(o));}catch(e){}};
var here=location.host;
var site=function(h){h=(h||'').toLowerCase().split(':')[0].replace(/^www\./,'');var p=h.split('.');return p.length>2?p.slice(-2).join('.'):h;};
var STRICT=[__STRICT__].indexOf(site(here))>=0;
// ---- Cosmetic ad hiding, in EVERY frame, before first paint -----------
// Visible ads are won with element hiding, not host lists: the ad cell may
// be served from a random first-party domain no list knows, but its
// selector is always ad-shaped. Installed at document-start for all frames,
// so nothing flashes before it hides; the bridge supplies this page's
// host-specific rules, the constant in it is the generic fallback.
var cosmeticCss=function(){
  var css='';
  try{ if(window.HikariBridge&&HikariBridge.cosmeticCss) css=HikariBridge.cosmeticCss()||''; }catch(e){}
  if(!css) css=__COSMETIC__;
  return css;
};
var applyCosmetic=function(){
  try{
    if(window.__hikariShieldDisabled)return;
    var css=cosmeticCss();
    if(css==='-'){var old=document.getElementById('hikari-ds-cosmetic');if(old)old.remove();return;}
    if(!css)return;
    if(!document.documentElement)return;
    var st=document.getElementById('hikari-ds-cosmetic');
    if(!st){st=document.createElement('style');st.id='hikari-ds-cosmetic';(document.head||document.documentElement).appendChild(st);}
    if(st.textContent!==css)st.textContent=css;
  }catch(e){}
};
applyCosmetic();
document.addEventListener('DOMContentLoaded',applyCosmetic);
setInterval(applyCosmetic,3000);
var foreignNow=0;
// ---- Ad scriptlet guards: ad scripts may popup()/confirm() spam; a real
// page action is never from a foreign script, so silence those only.
try{
  var oa=window.alert,oc=window.confirm,op=window.prompt;
  window.alert=function(){ if(foreignNow>0)return; return oa.apply(window,arguments); };
  window.confirm=function(){ if(foreignNow>0)return true; return oc.apply(window,arguments); };
  window.prompt=function(){ if(foreignNow>0)return null; return op.apply(window,arguments); };
}catch(e){}
// Player-cover ads: a fixed/absolute layer over the video carrying a
// foreign iframe/img or ad copy. Removed without touching the player's own
// controls (those live inside the element that contains the video).
var killVideoCovers=function(){
  try{
    if(window.__hikariShieldDisabled)return;
    var vids=document.querySelectorAll('video');
    if(!vids.length||!document.body)return;
    for(var vi=0;vi<vids.length;vi++){
      var v=vids[vi];var r=v.getBoundingClientRect();
      if(r.width<120||r.height<80)continue;
      var kids=document.body.children;
      for(var i=0;i<kids.length;i++){
        var el=kids[i];
        if(el===v||el.contains(v))continue;
        var cs=getComputedStyle(el);
        if(cs.position!=='fixed'&&cs.position!=='absolute')continue;
        if(parseInt(cs.zIndex||'0',10)<50)continue;
        var er=el.getBoundingClientRect();
        var ovx=Math.min(r.right,er.right)-Math.max(r.left,er.left);
        var ovy=Math.min(r.bottom,er.bottom)-Math.max(r.top,er.top);
        if(ovx<=0||ovy<=0)continue;
        if(ovx*ovy<r.width*r.height*0.6)continue;
        var media=el.querySelectorAll('iframe,img');
        var foreign=false;
        for(var k=0;k<media.length;k++){
          var s=(media[k].src||media[k].currentSrc||'');
          if(!s)continue;
          try{var a=document.createElement('a');a.href=s;
            var hh=a.host.replace(/^www\./,''),hh2=location.host.replace(/^www\./,'');
            if(hh&&hh!==hh2)foreign=true;}catch(e){}
        }
        var txt=(el.innerText||'').slice(0,120);
        if(foreign||/sponsor|advert|promo|unmute|play now|ad closed/i.test(txt)){
          el.style.setProperty('display','none','important');
          el.style.setProperty('pointer-events','none','important');
        }
      }
    }
  }catch(e){}
};
setInterval(killVideoCovers,4000);
var TAPS={click:1,mousedown:1,mouseup:1,pointerdown:1,pointerup:1,touchstart:1,touchend:1,auxclick:1};
var fromOther=function(){try{
  var s=document.currentScript;var src=(s&&s.src)||'';
  if(!src){
    var st=(new Error()).stack||'';var m=st.match(/https?:\/\/[^\s)\/]+/g)||[];
    for(var i=0;i<m.length;i++){var h=m[i].replace(/^https?:\/\//,'');if(site(h)!==site(here))return true;}
    return false;
  }
  var a=document.createElement('a');a.href=src;return site(a.host)!==site(here);
}catch(e){return false;}};
var isGlobalTarget=function(t){return t===window||t===document||t===document.documentElement||t===document.body;};
var wraps=new WeakMap();
var add=EventTarget.prototype.addEventListener;
var rem=EventTarget.prototype.removeEventListener;
EventTarget.prototype.addEventListener=function(type,fn,opt){
  try{
    if(!window.__hikariShieldDisabled&&fn&&TAPS[type]&&fromOther()){
      if(STRICT&&isGlobalTarget(this))return;
      var w=wraps.get(fn);
      if(!w){
        w=function(e){
          foreignNow++;
          try{return typeof fn==='function'?fn.call(this,e):fn.handleEvent(e);}
          finally{setTimeout(function(){foreignNow=Math.max(0,foreignNow-1);},0);}
        };
        wraps.set(fn,w);
      }
      return add.call(this,type,w,opt);
    }
  }catch(e){}
  return add.call(this,type,fn,opt);
};
EventTarget.prototype.removeEventListener=function(type,fn,opt){
  var w=fn&&wraps.get(fn);
  return rem.call(this,type,w||fn,opt);
};
var yuBack=function(){try{
var d=document,w=window;
var set=function(h){try{Object.defineProperty(d,'hidden',{configurable:true,get:function(){return h}});Object.defineProperty(d,'visibilityState',{configurable:true,get:function(){return h?'hidden':'visible'}});}catch(e){}};
set(true);try{w.dispatchEvent(new Event('blur'));d.dispatchEvent(new Event('visibilitychange'));}catch(e){}
setTimeout(function(){set(false);try{d.dispatchEvent(new Event('visibilitychange'));w.dispatchEvent(new Event('focus'));w.dispatchEvent(new PageTransitionEvent('pageshow',{persisted:true}));}catch(e){}
setTimeout(function(){try{delete d.hidden;delete d.visibilityState;}catch(e){}},50);},300);
}catch(e){}};
var safeSink=function(u){
  try{
    setTimeout(yuBack,1200);
    return {closed:false,opener:window,name:'',document:null,
      location:{href:String(u||'about:blank'),replace:function(){},assign:function(){}},
      close:function(){this.closed=true;},focus:function(){},blur:function(){},
      postMessage:function(){},addEventListener:function(){},removeEventListener:function(){}};
  }catch(e){return null;}
};
var origOpen=window.open;
var guardedOpen=function(u){
  try{
    if(window.__hikariShieldDisabled)return origOpen?origOpen.apply(window,arguments):null;
    if(u==null||u==='')return null;
    var a=document.createElement('a');a.href=String(u);
    post({t:'open',u:a.href,f:foreignNow>0});
    if(top&&foreignNow===0&&Date.now()-tapAt<1500)return safeSink(a.href);
  }catch(e){}
  return null;
};
try{Object.defineProperty(window,'open',{value:guardedOpen,writable:false,configurable:false});}catch(e){window.open=guardedOpen;}
var linkOf=function(e){var n=e.target;while(n&&n!==document){if(n.tagName==='A'&&n.href)return n;n=n.parentNode;}return null;};
var tapAt=0,tapHref='';
add.call(window,'click',function(e){
  if(!top||window.__hikariShieldDisabled)return;
  var a=linkOf(e);var href=a?a.href:'';
  tapAt=Date.now();tapHref=href;
  if(a&&/^https?:/i.test(href)&&(a.target==='_blank'||a.target==='_new')&&!e.defaultPrevented&&e.button===0){
    e.preventDefault();e.stopImmediatePropagation();
    post({t:'blank',u:href});
    return;
  }
  post({t:'tap',u:href});
},true);
var hostOf=function(u){var a=document.createElement('a');a.href=u;return a.host;};
try{
  if(top&&window.navigation){
    add.call(window.navigation,'navigate',function(e){
      try{
        if(window.__hikariShieldDisabled||e.userInitiated||e.navigationType==='reload'||e.navigationType==='traverse'||!e.cancelable)return;
        var d=(e.destination&&e.destination.url)||'';
        if(!/^https?:/i.test(d))return;
        var ds=site(hostOf(d));
        if(ds===site(here))return;
        if(!(foreignNow>0||Date.now()-tapAt<=1500))return;
        if(!(foreignNow>0)&&/^https?:/i.test(tapHref)&&site(hostOf(tapHref))===ds)return;
        e.preventDefault();
        post({t:'hijack',u:d});
      }catch(x){}
    });
  }
}catch(e){}
var killOverlays=function(){
  try{
    if(window.__hikariShieldDisabled)return;
    var els=document.querySelectorAll('body > div, body > a, body > iframe');
    for(var i=0;i<els.length;i++){
      var el=els[i];var cs=getComputedStyle(el);
      var z=parseInt(cs.zIndex||'0',10);
      var src=(el.src||el.href||'')+'';
      if(src.indexOf('challenges.cloudflare.com')>=0||src.indexOf('hcaptcha')>=0||src.indexOf('recaptcha')>=0)continue;
      if((cs.position==='fixed'||cs.position==='absolute')&&z>=2147483000&&
         el.offsetWidth>=window.innerWidth*0.9&&el.offsetHeight>=window.innerHeight*0.9&&
         !(el.innerText||'').trim()){
        el.remove();
      }
    }
  }catch(e){}
};
add.call(document,'DOMContentLoaded',killOverlays);
setTimeout(killOverlays,1500);
setTimeout(killOverlays,4000);
}catch(e){}})();"""

    /** Cleans scroll-locks & transparent full-screen adblock nag/click overlays. */
    const val CLEAN_ANNOYANCES_JS = """(function(){try{
  if(window.__hikariShieldDisabled)return;
  if(document.documentElement&&getComputedStyle(document.documentElement).overflow==='hidden'){
    document.documentElement.style.setProperty('overflow','auto','important');
  }
  if(document.body&&getComputedStyle(document.body).overflow==='hidden'){
    document.body.style.setProperty('overflow','auto','important');
  }
}catch(e){}})();"""
}
