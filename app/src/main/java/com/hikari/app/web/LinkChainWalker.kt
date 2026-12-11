package com.hikari.app.web

import org.json.JSONObject

/**
 * Walks link-shortener chains (shrinkearn/AdLinkFly-style pages) inside the
 * WebView browser: the page's own timer always runs out by itself — the
 * walker never alters timers, never fills a captcha and never mints tokens.
 * It only reads the page (is this a chain step? is the site's own Continue /
 * Get Link button ready?), defuses full-screen click-catcher layers on
 * chain pages, and taps that button with a real touch, in view of the user,
 * with a Stop action. Captcha steps simply keep waiting for the person.
 */
object LinkChainWalker {

    data class Scan(
        val chain: Boolean,
        val ready: Boolean = false,
        val captcha: Boolean = false,
        val x: Double = 0.0,
        val y: Double = 0.0,
        val vw: Double = 0.0,
        val vh: Double = 0.0,
        val label: String = "",
    )

    /** Reads the page: chain-step detection, countdown state, and the
     *  position (CSS px, viewport-relative) of the site's own next button.
     *  Also defuses untappable full-screen ad layers on chain pages only. */
    const val SCAN_JS = """
(function(){try{
var body=(document.body?document.body.innerText:'')||'';
var head=body.slice(0,5000);
var hasCaptcha=!!document.querySelector('iframe[src*="recaptcha"],iframe[src*="hcaptcha"],iframe[src*="turnstile"],iframe[src*="challenges.cloudflare.com"]');
var countdown=/\b(in|wait|remaining|left)\b[^\n]{0,24}\d+\s*(s|sec|second)/i.test(head)||/your link[^\n]{0,40}(wait|seconds|timer)/i.test(head);
var cands=document.querySelectorAll('a,button,input[type="submit"],[role="button"]');
var btn=null;
for(var i=0;i<cands.length;i++){
  var el=cands[i];
  if(el.offsetParent===null&&el.getClientRects().length===0)continue;
  var t=((el.innerText||el.value||el.getAttribute('aria-label')||'')+'').trim().toLowerCase();
  if(/^(continue|get link|click here|next|proceed|open link|visit link|skip|go to link)\b/.test(t)){btn=el;break;}
}
if(!btn&&!hasCaptcha&&!countdown)return JSON.stringify({chain:false});
if(countdown){
  try{
    document.querySelectorAll('body > div').forEach(function(el){
      var cs=getComputedStyle(el);
      var z=parseInt(cs.zIndex||'0',10);
      if((cs.position==='fixed'||cs.position==='absolute')&&z>1000&&
         el.offsetWidth>=window.innerWidth*0.9&&el.offsetHeight>=window.innerHeight*0.9&&
         !(el.innerText||'').trim()){el.style.setProperty('pointer-events','none','important');}
    });
  }catch(e){}
}
if(!btn)return JSON.stringify({chain:true,captcha:hasCaptcha,ready:false});
var r=btn.getBoundingClientRect();
var disabled=btn.disabled===true||btn.getAttribute('aria-disabled')==='true'||/disabled/.test(btn.className||'');
return JSON.stringify({chain:true,captcha:hasCaptcha,ready:!disabled&&!countdown,
  x:r.left+r.width/2,y:r.top+r.height/2,vw:window.innerWidth,vh:window.innerHeight,
  label:((btn.innerText||btn.value||'')+'').trim().slice(0,40)});
}catch(e){return JSON.stringify({chain:false});}})();
"""

    fun parse(result: String?): Scan? {
        val raw = result?.trim().orEmpty()
        if (raw.isBlank() || raw == "null") return null
        val jsonText = if (raw.startsWith("\"")) {
            runCatching { org.json.JSONArray("[$raw]").optString(0) }.getOrNull().orEmpty()
        } else {
            raw
        }
        val o = runCatching { JSONObject(jsonText) }.getOrNull() ?: return null
        return Scan(
            chain = o.optBoolean("chain", false),
            ready = o.optBoolean("ready", false),
            captcha = o.optBoolean("captcha", false),
            x = o.optDouble("x", 0.0),
            y = o.optDouble("y", 0.0),
            vw = o.optDouble("vw", 0.0),
            vh = o.optDouble("vh", 0.0),
            label = o.optString("label"),
        )
    }
}
