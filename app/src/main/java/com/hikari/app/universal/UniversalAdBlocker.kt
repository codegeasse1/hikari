// SPDX-License-Identifier: GPL-3.0-or-later
package com.hikari.app.universal

import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import java.net.URI
import java.net.URLDecoder
import java.util.Base64

object UniversalAdBlocker {

    private val adDomainKeywords = listOf(
        "doubleclick.net", "googlesyndication.com", "googleadservices.com", "adservice.google",
        "adnxs.com", "popads.net", "popcash.net", "propellerads", "exoclick", "juicyads",
        "trafficjunky", "hilltopads", "adsterra", "highperformanceformat", "profitablegate",
        "revenuecpmgate", "effectivegatecpm", "admaven", "clickadu", "monetag", "a-ads.com",
        "taboola.com", "outbrain.com", "mgid.com", "revcontent", "histats.com", "statcounter",
        "yandex.ru/metrika", "mc.yandex", "facebook.net/en_US/fbevents", "clarity.ms",
        "hotjar.com", "amazon-adsystem", "criteo.com", "pubmatic.com", "rubiconproject",
        "openx.net", "smartadserver", "media.net", "pushnami", "onesignal.com", "notifpush",
        "pushwelcome", "onclickalgo", "onclickmax", "betterbanners", "directrev", "tsyndicate",
        "realsrv.com", "twinrdsrv", "bidgear.com", "adskeeper", "galaksion", "acscdn.com",
        "dtscout.com", "bet365", "1xbet", "melbet", "mostbet", "parimatch", "stake.com",
        "chat.whatsapp.com", "t.me/", "telegram.me", "linktr.ee", "bit.ly/", "tinyurl.com/",
        "shrinkme.", "ouo.io", "ouo.press", "exe.io", "fc.lc", "adf.ly", "linkvertise",
        "loot-link", "shorte.st", "bc.vc", "za.gl", "clk.sh", "gplinks", "droplink",
        "vplinks", "mdiskshortner", "tnlink", "rocklinks", "atglinks", "linkpays",
        "shareus.io", "modijiurl", "adrinolinks", "inshorturl", "earn4link", "cuty.io",
        "arolinks", "lksfy", "publicearn", "v2links", "seturl", "shortxlinks",
        "disable-devtool", "devtools-detector", "blockadblock", "fuckadblock",
        "googletagmanager.com", "google-analytics.com", "sentry.io", "bugsnag.com",
        "cloudflareinsights.com", "newrelic.com", "scorecardresearch.com"
    )

    private val adElementSelectors = listOf(
        "style", "iframe[src*='ads']", "iframe[src*='doubleclick']",
        "iframe[src*='pop']", "iframe[src*='banner']", "iframe[src*='bet']",
        "iframe[src*='casino']", "iframe[src*='exoclick']", "iframe[src*='adsterra']",
        "[id*='adsense']", "[class*='adsense']", "[id*='ad-banner']", "[class*='ad-banner']",
        "[class*='advert']", "[id*='advert']", "[class*='popunder']", "[class*='popup-ad']",
        "[class*='sticky-ad']", "[class*='floating-ad']", "[class*='sponsored']",
        "[class*='telegram-join']", "[class*='join-telegram']", "[class*='whatsapp']",
        ".adsbygoogle", "#ad-overlay", ".ad-overlay", ".ad-slot", ".ad-container",
        ".ad-wrapper", ".banner-ad", ".ads-box", ".code-block"
    )

    private val adAnchorTextKeywords = listOf(
        "bet now", "claim bonus", "casino", "play poker", "1xbet", "melbet", "mostbet",
        "join telegram", "telegram channel", "join whatsapp", "download vpn", "get vpn",
        "install chrome extension", "allow notifications", "click here to continue ad",
        "adult dating", "live cams", "hot singles", "spin & win", "free crypto",
        "download apk mod", "fast download vpn", "advertisement"
    )

    // Strict redirect keys that only unwrap genuine redirector wrappers (never ?r= referer or ?v= video id)
    private val strictRedirectParamKeys = setOf(
        "redirect", "redir", "redirect_url", "redirect_uri", "dest", "destination", "target", "goto"
    )

    // Additional keys allowed ONLY on explicit redirector paths like /go, /out, /redirect, /away
    private val pathScopedRedirectParamKeys = setOf(
        "url", "u", "q", "r", "link", "to", "out", "next", "continue", "href"
    )

    private val redirectorPathRegex = Regex(
        """^/(?:go|out|away|exit|jump|leave|visit|safe|redir|redirect|r|link|external|open)(?:/|$|\.)""",
        RegexOption.IGNORE_CASE
    )

    private val playerOrProxyUrlRegex = Regex(
        """(/embed|/player|/video/|/e/|/v/|trembed=|m3u8|hls|mp4|mpd|/proxy|/stream|watch\?|player\.php|index\.php\?data=|kwik\.|as-cdn|zephyrflick|megacloud|vidcloud|vidplay|rabbitstream|streamwish|vidhide|filemoon|filelions|dood|streamtape|voe\.|mixdrop|mp4upload|luluvdo|lulustream|abyss|rpmhub|upns|r2\.cloudflarestorage\.com|cloudflarestorage\.com|video-downloads\.googleusercontent\.com|hubcloud|hubdrive|gamerxyt|X-Amz-Signature)""",
        RegexOption.IGNORE_CASE
    )

    private val streamingBrandNames = setOf(
        "netflix", "prime video", "amazon prime", "amazon prime video", "disney+", "disney plus",
        "disney+ hotstar", "hotstar", "jiohotstar", "jiocinema", "crunchyroll", "apple tv+",
        "apple tv", "hulu", "hbo", "hbo max", "max", "paramount+", "paramount plus",
        "peacock", "sonyliv", "sony liv", "zee5", "voot", "mx player", "altbalaji",
        "ullu", "hoichoi", "aha", "sun nxt", "lionsgate play", "discovery+", "mubi",
        "funimation", "hidive", "bilibili", "iqiyi", "wetv", "viki", "rakuten viki"
    )

    data class CleanDocumentResult(
        val document: Document,
        val blockedAdsCount: Int
    )

    data class UnwrappedUrlResult(
        val url: String,
        val wasUnwrapped: Boolean,
        val isBlockedAd: Boolean
    )

    fun isAdOrTrackerUrl(rawUrl: String?): Boolean {
        if (rawUrl.isNullOrBlank()) return false
        val lower = rawUrl.trim().lowercase()
        if (lower.startsWith("javascript:") || lower.startsWith("mailto:") || lower.startsWith("tel:") ||
            lower.startsWith("intent:") || lower.startsWith("market:") || lower.startsWith("blob:")
        ) {
            return true
        }
        return adDomainKeywords.any { lower.contains(it) }
    }

    fun isAdLabel(text: String?): Boolean {
        if (text.isNullOrBlank()) return false
        val lower = text.trim().lowercase()
        return adAnchorTextKeywords.any { lower.contains(it) }
    }

    /**
     * Detects streaming-service filter tiles (e.g. FlixHUB's Netflix / Prime Video / Crunchyroll
     * logo cards) so they are NOT misclassified as playable movies or series.
     */
    fun isStreamingBrandFilterCard(url: String, title: String): Boolean {
        val cleanTitle = title.trim().lowercase()
        val lowerUrl = url.lowercase()
        if (cleanTitle in streamingBrandNames) return true
        val brandPathTokens = listOf(
            "/provider/", "/providers/", "/network/", "/networks/", "/platform/",
            "/platforms/", "/service/", "/services/", "/ott/", "/streaming-service/"
        )
        if (brandPathTokens.any { lowerUrl.contains(it) } && cleanTitle.length <= 28) return true
        return false
    }

    fun stripAds(rawHtml: String, baseUrl: String): CleanDocumentResult {
        val doc = Jsoup.parse(rawHtml, baseUrl)
        var blocked = 0

        // Unwrap <noscript> containing lazy-loaded <img> posters BEFORE cleanup
        doc.select("noscript").forEach { ns ->
            val inner = ns.html()
            if (inner.contains("<img", ignoreCase = true)) {
                val parsed = Jsoup.parseBodyFragment(inner, baseUrl).body().children()
                parsed.forEach { child -> ns.before(child) }
            }
            ns.remove()
        }

        // Remove executable <script> tags, PRESERVING structured data JSON
        doc.select("script").forEach { script ->
            val type = script.attr("type").lowercase()
            val id = script.id()
            val isStructuredData = type.contains("ld+json") ||
                type == "application/json" ||
                id == "__NEXT_DATA__" ||
                id == "__NUXT_DATA__" ||
                id == "state"
            if (!isStructuredData) {
                script.remove()
                blocked++
            }
        }

        for (selector in adElementSelectors) {
            val matches = runCatching { doc.select(selector) }.getOrNull() ?: continue
            blocked += matches.size
            matches.remove()
        }

        doc.select("a[href]").forEach { anchor ->
            val href = anchor.attr("href")
            val text = anchor.text()
            if (isAdOrTrackerUrl(href) || isAdLabel(text)) {
                anchor.remove()
                blocked++
            }
        }

        doc.select("[onclick], [onmousedown], [onmouseup]").forEach { el ->
            val onclick = el.attr("onclick").lowercase()
            if (onclick.contains("window.open") || onclick.contains("pop") || isAdOrTrackerUrl(onclick)) {
                el.removeAttr("onclick")
                el.removeAttr("onmousedown")
                el.removeAttr("onmouseup")
                blocked++
            }
        }

        return CleanDocumentResult(document = doc, blockedAdsCount = blocked)
    }

    /**
     * Extracts the best raster website logo/icon URL compatible with Android Coil 3.1 (skips `.svg`).
     */
    fun extractWebsiteLogoUrl(doc: Document, baseUrl: String): String {
        val candidates = mutableListOf<Pair<String, Int>>()

        fun addCandidate(raw: String?, score: Int) {
            if (raw.isNullOrBlank()) return
            val trimmed = raw.trim()
            if (trimmed.startsWith("data:", ignoreCase = true)) return
            val abs = resolveAbsoluteUrl(trimmed, baseUrl) ?: return
            val lower = abs.lowercase()
            if (isAdOrTrackerUrl(abs)) return
            val cleanPath = lower.substringBefore('?').substringBefore('#')
            if (cleanPath.endsWith(".svg") || cleanPath.endsWith(".gif")) return
            val formatBonus = when {
                cleanPath.endsWith(".png") -> 20
                cleanPath.endsWith(".webp") -> 15
                cleanPath.endsWith(".jpg") || cleanPath.endsWith(".jpeg") -> 10
                cleanPath.endsWith(".ico") -> -15
                else -> 0
            }
            candidates.add(abs to (score + formatBonus))
        }

        doc.select("link[rel]").forEach { link ->
            val rel = link.attr("rel").lowercase()
            val href = link.attr("href")
            val sizes = link.attr("sizes").lowercase()
            val sizePx = Regex("""(\d+)x\d+""").find(sizes)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
            when {
                rel.contains("apple-touch-icon") -> addCandidate(href, 110 + (sizePx / 4).coerceAtMost(50))
                rel.contains("icon") -> addCandidate(href, 85 + (sizePx / 4).coerceAtMost(50))
                rel.contains("fluid-icon") -> addCandidate(href, 95)
            }
        }

        doc.select("header img, .logo img, .site-logo img, .navbar-brand img, .custom-logo, img[class*='logo'], img[alt*='logo' i]").take(4).forEach { img ->
            val src = img.attr("data-src").ifBlank { img.attr("src") }
            if (src.isNotBlank()) addCandidate(src, 70)
        }

        val best = candidates.maxByOrNull { it.second }?.first
        return best ?: fallbackFaviconUrl(baseUrl)
    }

    fun fallbackFaviconUrl(baseUrl: String): String {
        val host = runCatching { URI(baseUrl).host?.removePrefix("www.") }.getOrNull()
            ?.takeIf { it.isNotBlank() }
            ?: "example.com"
        return "https://www.google.com/s2/favicons?sz=128&domain=$host"
    }

    /**
     * Unwraps Next.js `/_next/image?url=...` proxies to return a clean raster image URL.
     */
    fun normalizePosterUrl(rawUrl: String, baseUrl: String): String? {
        val trimmed = rawUrl.trim().replace("&amp;", "&")
        if (trimmed.isBlank()) return null
        val lower = trimmed.lowercase()
        if (lower.startsWith("data:image/svg") ||
            lower.startsWith("data:image/gif") ||
            lower.contains("blank.gif") ||
            lower.contains("loading.gif") ||
            lower.contains("loader.svg") ||
            lower.contains("placeholder.") ||
            lower.contains("no-image") ||
            lower.contains("default-poster") ||
            lower.endsWith("1x1.png") ||
            lower.endsWith("1x1.gif")
        ) {
            return null
        }

        val abs = resolveAbsoluteUrl(trimmed, baseUrl) ?: return null
        if (isAdOrTrackerUrl(abs)) return null

        if (abs.contains("/_next/image", ignoreCase = true)) {
            runCatching {
                val uri = URI(abs)
                val query = uri.rawQuery.orEmpty()
                for (pair in query.split('&')) {
                    val idx = pair.indexOf('=')
                    if (idx <= 0) continue
                    val k = pair.substring(0, idx)
                    if (k == "url") {
                        val decoded = URLDecoder.decode(pair.substring(idx + 1), "UTF-8")
                        val innerAbs = resolveAbsoluteUrl(decoded, baseUrl)
                        if (!innerAbs.isNullOrBlank() && !innerAbs.lowercase().substringBefore('?').endsWith(".svg")) {
                            return innerAbs
                        }
                    }
                }
            }
        }

        val cleanPath = abs.lowercase().substringBefore('?').substringBefore('#')
        if (cleanPath.endsWith(".svg")) return null

        return abs
    }

    /**
     * Safely unwraps redirect wrappers while NEVER stripping player/embed/proxy URLs
     * (e.g., `https://as-cdn.top/video/abc?r=https://site.com/` or `/m3u8-proxy?url=...`).
     */
    fun unwrapRedirectUrl(rawUrl: String, baseUrl: String): UnwrappedUrlResult {
        val resolved = resolveAbsoluteUrl(rawUrl, baseUrl) ?: return UnwrappedUrlResult(
            url = rawUrl,
            wasUnwrapped = false,
            isBlockedAd = true
        )
        var current = resolved
        var unwrapped = false
        val baseOrigin = runCatching {
            val u = URI(baseUrl)
            "${u.scheme}://${u.authority}".lowercase()
        }.getOrNull().orEmpty()

        repeat(4) {
            // Never unwrap URLs that are already video players, embeds, or stream proxies!
            if (playerOrProxyUrlRegex.containsMatchIn(current)) return@repeat

            val uri = runCatching { URI(current) }.getOrNull() ?: return@repeat
            val query = uri.rawQuery ?: return@repeat
            val path = uri.path.orEmpty()
            val isExplicitRedirectorPath = redirectorPathRegex.containsMatchIn(path)
            var extracted: String? = null

            for (pair in query.split('&')) {
                val idx = pair.indexOf('=')
                if (idx <= 0) continue
                val key = pair.substring(0, idx).lowercase()
                val allowedKey = key in strictRedirectParamKeys ||
                    (isExplicitRedirectorPath && key in pathScopedRedirectParamKeys)
                if (!allowedKey) continue

                val rawVal = pair.substring(idx + 1)
                val decoded = runCatching { URLDecoder.decode(rawVal, "UTF-8") }.getOrDefault(rawVal).trim()
                val candidate = when {
                    decoded.startsWith("http://", true) || decoded.startsWith("https://", true) -> decoded
                    else -> tryDecodeBase64Url(decoded)
                } ?: continue

                // Never unwrap into a bare homepage (commonly passed as ?r=https://site.com/ referer)
                val candUri = runCatching { URI(candidate) }.getOrNull() ?: continue
                val candPath = candUri.path.orEmpty()
                val candOrigin = "${candUri.scheme}://${candUri.authority}".lowercase()
                val isBareHomepage = (candPath.isEmpty() || candPath == "/") && candUri.rawQuery.isNullOrBlank()
                if (isBareHomepage && (candOrigin == baseOrigin || key == "r")) continue

                extracted = candidate
                break
            }

            if (extracted != null && extracted != current) {
                current = extracted
                unwrapped = true
            } else {
                return@repeat
            }
        }

        return UnwrappedUrlResult(
            url = current,
            wasUnwrapped = unwrapped,
            isBlockedAd = isAdOrTrackerUrl(current)
        )
    }

    fun resolveAbsoluteUrl(raw: String, baseUrl: String): String? {
        val trimmed = raw.trim().replace("&amp;", "&")
        if (trimmed.isEmpty() || trimmed.startsWith("#")) return null
        if (trimmed.startsWith("javascript:", true) || trimmed.startsWith("data:", true) || trimmed.startsWith("blob:", true)) {
            return null
        }
        return runCatching {
            when {
                trimmed.startsWith("http://", true) || trimmed.startsWith("https://", true) -> trimmed
                trimmed.startsWith("//") -> "https:$trimmed"
                else -> URI(baseUrl).resolve(trimmed).toString()
            }
        }.getOrNull()
    }

    fun tryDecodeBase64Url(input: String): String? {
        val decoded = tryDecodeBase64Text(input)?.trim() ?: return null
        return decoded.takeIf { it.startsWith("http://", true) || it.startsWith("https://", true) }
    }

    fun tryDecodeBase64Text(input: String): String? {
        val raw = input.trim()
        if (raw.length < 8) return null
        val urlDecoded = if (raw.contains('%')) {
            runCatching { URLDecoder.decode(raw, "UTF-8") }.getOrDefault(raw)
        } else {
            raw
        }
        val cleaned = urlDecoded.trim().replace("-", "+").replace("_", "/")
        if (cleaned.length < 8) return null
        if (!cleaned.matches(Regex("^[A-Za-z0-9+/=\\s]+$"))) return null
        val compact = cleaned.replace(Regex("\\s+"), "").trimEnd('=')
        if (compact.length < 8 || compact.length % 4 == 1) return null
        val padded = when (compact.length % 4) {
            2 -> "$compact=="
            3 -> "$compact="
            else -> compact
        }
        return runCatching {
            val bytes = Base64.getDecoder().decode(padded)
            val str = String(bytes, Charsets.UTF_8)
            if (str.any { it.code < 9 || (it.code in 14..31) }) null else str
        }.getOrNull()
    }

    /**
     * Multi-pass Dean Edwards P,A,C,K,E,R unpacker supporting both single-quoted and double-quoted
     * JS payloads (used by Kwik/AnimePahe, StreamWish, FileMoon, VidHide, FileLions, StreamHub, etc.).
     */
    fun unpackPackerJs(html: String): List<String> {
        val results = mutableListOf<String>()
        val singleQuoteRegex = Regex(
            """eval\(function\(p,a,c,k,e,[dr]\)\{.*?\}return p\}\('((?:\\.|[^'\\])*)'\s*,\s*(\d+)\s*,\s*(\d+)\s*,\s*'((?:\\.|[^'\\])*)'\.split\(['"]\|['"]\)""",
            setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
        )
        val doubleQuoteRegex = Regex(
            """eval\(function\(p,a,c,k,e,[dr]\)\{.*?\}return p\}\("((?:\\.|[^"\\])*)"\s*,\s*(\d+)\s*,\s*(\d+)\s*,\s*"((?:\\.|[^"\\]*))"\.split\(['"]\|['"]\)""",
            setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
        )

        fun decodeBlock(rawP: String, radix: Int, count: Int, rawSym: String): String? {
            val payload = rawP.replace("\\'", "'").replace("\\\"", "\"").replace("\\\\", "\\")
            val symtab = rawSym.split('|')
            if (radix < 2 || radix > 62 || count <= 0 || symtab.isEmpty()) return null
            val wordRegex = Regex("\\b\\w+\\b")
            return wordRegex.replace(payload) { mr ->
                val token = mr.value
                val idx = decodeBaseN(token, radix)
                if (idx != null && idx in symtab.indices && symtab[idx].isNotEmpty()) {
                    symtab[idx]
                } else {
                    token
                }
            }
        }

        fun runPass(source: String, depth: Int) {
            if (depth > 2) return
            val matches = singleQuoteRegex.findAll(source).toList() + doubleQuoteRegex.findAll(source).toList()
            for (m in matches) {
                val decoded = decodeBlock(
                    rawP = m.groupValues[1],
                    radix = m.groupValues[2].toIntOrNull() ?: continue,
                    count = m.groupValues[3].toIntOrNull() ?: continue,
                    rawSym = m.groupValues[4]
                ) ?: continue
                results.add(decoded)
                if (decoded.contains("eval(function(p,a,c,k,e,")) {
                    runPass(decoded, depth + 1)
                }
            }
        }

        runPass(html, 0)
        return results
    }

    fun decodeJsEscapes(text: String): String {
        var out = text
        if (out.contains("\\x")) {
            out = Regex("""\\x([0-9a-fA-F]{2})""").replace(out) { m ->
                m.groupValues[1].toInt(16).toChar().toString()
            }
        }
        if (out.contains("\\u")) {
            out = Regex("""\\u([0-9a-fA-F]{4})""").replace(out) { m ->
                m.groupValues[1].toInt(16).toChar().toString()
            }
        }
        if (out.contains("fromCharCode", ignoreCase = true)) {
            out = Regex("""String\.fromCharCode\(([0-9,\s]+)\)""").replace(out) { m ->
                m.groupValues[1].split(',')
                    .mapNotNull { it.trim().toIntOrNull()?.toChar() }
                    .joinToString("")
            }
        }
        return out
    }

    fun extractBase64DecodedStrings(text: String): List<String> {
        val out = mutableListOf<String>()
        val atobRegex = Regex("""atob\(\s*['"]([A-Za-z0-9+/=_-]{16,})['"]\s*\)""")
        for (m in atobRegex.findAll(text)) {
            tryDecodeBase64Text(m.groupValues[1])?.let { out.add(it) }
        }
        val b64HttpRegex = Regex("""['"]((?:aHR0c|PG1m|PGlm)[A-Za-z0-9+/=_-]{16,})['"]""")
        for (m in b64HttpRegex.findAll(text)) {
            tryDecodeBase64Text(m.groupValues[1])?.let { out.add(it) }
        }
        return out.distinct()
    }

    private fun decodeBaseN(token: String, radix: Int): Int? {
        if (token.isEmpty()) return null
        val alphabet = "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ"
        var value = 0
        for (ch in token) {
            val digit = alphabet.indexOf(ch)
            if (digit < 0 || digit >= radix) return null
            value = value * radix + digit
        }
        return value
    }
}
