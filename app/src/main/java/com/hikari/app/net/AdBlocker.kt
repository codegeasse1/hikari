package com.hikari.app.net

import android.content.Context
import android.webkit.WebResourceRequest
import com.hikari.app.HikariApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.net.URI

object AdBlocker {

    data class HostList(val name: String, val url: String)

    val PRESETS = listOf(
        HostList("uBlock Origin Filters", "https://ublockorigin.github.io/uAssets/filters/filters.txt"),
        HostList("uBlock Annoyances", "https://ublockorigin.github.io/uAssets/filters/annoyances.txt"),
        HostList("uBlock Badware", "https://ublockorigin.github.io/uAssets/filters/badware.txt"),
        HostList("EasyList", "https://easylist.to/easylist/easylist.txt"),
        HostList("EasyPrivacy", "https://easylist.to/easylist/easyprivacy.txt"),
        HostList("AdGuard Base", "https://filters.adtidy.org/android/filters/2_optimized.txt"),
        HostList("AdGuard Mobile Ads", "https://filters.adtidy.org/android/filters/11_optimized.txt"),
        HostList("OISD Big", "https://big.oisd.nl/abp"),
        HostList("HaGeZi Multi", "https://raw.githubusercontent.com/hagezi/dns-blocklists/main/adblock/multi.txt"),
        HostList("StevenBlack", "https://raw.githubusercontent.com/StevenBlack/hosts/master/hosts"),
        HostList("AdAway", "https://adaway.org/hosts.txt"),
        HostList("yoyo.org", "https://pgl.yoyo.org/adservers/serverlist.php?hostformat=hosts&showintro=0&mimetype=plaintext"),
    )

    private val DEFAULT_URLS = setOf(
        "https://ublockorigin.github.io/uAssets/filters/filters.txt",
        "https://easylist.to/easylist/easylist.txt",
        "https://easylist.to/easylist/easyprivacy.txt",
        "https://raw.githubusercontent.com/StevenBlack/hosts/master/hosts",
        "https://adaway.org/hosts.txt",
        "https://pgl.yoyo.org/adservers/serverlist.php?hostformat=hosts&showintro=0&mimetype=plaintext",
    )

    fun defaultHostLists(): List<HostList> = PRESETS.filter { it.url in DEFAULT_URLS }

    /** Built-in defaults — base protection even with no lists configured. */
    val BUILTIN = listOf(
        "doubleclick.net", "googleadservices.com", "googlesyndication.com", "googletagmanager.com",
        "googletagservices.com", "google-analytics.com", "adservice.google.com", "2mdn.net", "adf.ly",
        "taboola.com", "outbrain.com", "adnxs.com", "criteo.com", "criteo.net", "rubiconproject.com",
        "moatads.com", "quantserve.com", "scorecardresearch.com", "amazon-adsystem.com", "adform.net",
        "smartadserver.com", "openx.net", "pubmatic.com", "sovrn.com", "casalemedia.com", "lijit.com",
        "adsafeprotected.com", "popads.net", "popcash.net", "popunder.net", "popunder.ru",
        "adsterra.com", "propellerads.com", "propeller-tracking.com", "adcash.com", "hilltopads.net",
        "clickadu.com", "monetag.com", "twinrdengine.com", "onclicka.com", "galaksion.com",
        "richads.com", "evadav.com", "admaven.com", "pushance.com", "tsyndicate.com", "adtng.com",
        "realsrv.com", "exosrv.com", "trafficstars.com", "bidgear.com", "a-ads.com",
        "highperformanceformat.com", "profitablecpmrate.com", "topcreativeformat.com",
        "effectivegatecpm.com", "acscdn.com", "alwingulla.com", "pubfuture.com",
        "linkvertise.com", "ouo.io", "shrinkme.io", "shorte.st",
        "adroll.com", "media.net", "yieldmo.com", "adcolony.com", "inmobi.com", "admarvel.com",
        "flurry.com", "startappservice.com", "smartyads.com", "admob.com", "applovin.com",
        "vungle.com", "chartboost.com", "mopub.com", "supersonicads.com", "revcontent.com",
        "adpushup.com", "snigelweb.com", "adthrive.com", "ezoic.net", "mediavine.com",
        "trafficjunky.net", "exoclick.com", "juicyads.com", "mgid.com", "imasdk.googleapis.com",
        "vast.com", "doubleverify.com", "yandexadexchange.net", "coinzilla.com", "bitmedia.io",
    )

    private val _configVersion = MutableStateFlow(0L)
    val configVersion: StateFlow<Long> = _configVersion.asStateFlow()

    fun notifyChanged() {
        synchronized(engineLock) {
            cachedEngineKey = null
            cachedEngine = null
        }
        _configVersion.value += 1L
    }

    fun cacheDir(context: Context): File =
        File(context.filesDir, "adblock").apply { mkdirs() }

    fun cacheFile(context: Context, url: String): File =
        File(cacheDir(context), url.hashCode().toLong().toString(16) + ".txt")

    fun cacheIndexFile(context: Context, url: String): File =
        File(cacheDir(context), url.hashCode().toLong().toString(16) + ".idx")

    /** Pseudo-list URL for hosts text the user pastes in Settings (one-tap
     *  hosts import). Cached under this stable key like any downloaded list. */
    const val PASTED_HOSTS_URL = "hikari://pasted-hosts"

    fun writeCache(context: Context, url: String, text: String) {
        val f = cacheFile(context, url)
        runCatching { f.writeText(text) }
        val hs = HostSet(128)
        for (dom in parseHosts(text)) hs.add(dom)
        if (hs.size > 0) hs.writeIndex(cacheIndexFile(context, url))
        notifyChanged()
    }

    /** Parses a hosts OR EasyList/uBlock file into a set of lowercase domains
     *  for summary counts and legacy callers. */
    fun parseHosts(text: String): Set<String> {
        val out = HashSet<String>()
        for (rawLine in text.lineSequence()) {
            val line = rawLine.trim()
            if (line.isEmpty() || line.startsWith("!") || line.startsWith("[")) continue
            if (line.contains("##") || line.contains("#@#") || line.contains("#?#") || line.startsWith("@@")) continue
            if (line.startsWith("||")) {
                val end = line.indexOfAny(charArrayOf('^', '$', '/', '*'), startIndex = 2)
                val host = (if (end > 2) line.substring(2, end) else line.substring(2))
                    .trim().trimEnd('.').lowercase()
                if (isValidDomain(host)) out.add(host)
                continue
            }
            val clean = line.substringBefore('#').trim()
            if (clean.isEmpty()) continue
            val parts = clean.split(Regex("\\s+"))
            val host = when {
                isIp(parts[0]) -> if (parts.size > 1) parts[1] else null
                else -> parts[0]
            } ?: continue
            val h = host.trim().trimEnd('.').lowercase()
            if (isValidDomain(h)) out.add(h)
        }
        return out
    }

    private fun isValidDomain(h: String): Boolean {
        if (h.isEmpty() || h.length > 253 || !h.contains('.')) return false
        if (h.startsWith("localhost") || h.endsWith(".local") || h.endsWith(".localdomain")) return false
        if (h == "broadcasthost" || h == "ip6-localhost" || h == "ip6-loopback") return false
        return h.all { it.isLetterOrDigit() || it == '.' || it == '-' }
    }

    private fun isIp(s: String): Boolean = when (s) {
        "0.0.0.0", "127.0.0.1", "::1", "255.255.255.255", "::ffff:0:0", "::0", "0.0.0.0,", "::" -> true
        else -> s.startsWith("0.0.0.0 ") || s.startsWith("127.0.0.1 ") || s.startsWith("::ffff:")
    }

    /** Downloads [url], caches the raw text and returns the parsed domains/rules count set. */
    suspend fun download(url: String, context: Context): Set<String> = withContext(Dispatchers.IO) {
        val text = Http.fetchStringRobust(url).getOrDefault("")
        if (text.isBlank()) return@withContext emptySet()
        val domains = parseHosts(text)
        val hasAdblockRules = text.lineSequence().take(80).any {
            val t = it.trim()
            t.startsWith("||") || t.contains("##") || t.startsWith("!") || t.startsWith("[Adblock")
        }
        if (domains.isNotEmpty() || hasAdblockRules) {
            runCatching { cacheFile(context, url).writeText(text) }
            if (domains.isNotEmpty()) {
                val hs = HostSet(domains.size)
                for (dom in domains) hs.add(dom)
                hs.writeIndex(cacheIndexFile(context, url))
            }
            notifyChanged()
        }
        domains
    }

    /** Reads the cached domains for [url] without touching the network. */
    fun loadCached(url: String, context: Context): Set<String> {
        val f = cacheFile(context, url)
        if (!f.exists()) return emptySet()
        return runCatching { parseHosts(f.readText()) }.getOrDefault(emptySet())
    }

    /** (re)downloads every configured list, returning the combined domain set.
     *  A single failing list is skipped, never fatal. */
    suspend fun refreshAll(lists: List<HostList>, context: Context): Set<String> = withContext(Dispatchers.IO) {
        val all = HashSet<String>()
        for (l in lists) {
            runCatching { download(l.url, context) }.getOrDefault(emptySet()).let { all.addAll(it) }
        }
        notifyChanged()
        all
    }

    fun resolve(
        context: Context,
        lists: List<HostList>,
        manualBlock: List<String>,
        manualWhite: List<String>,
    ): Pair<Set<String>, Set<String>> {
        val engine = getEngine(context, lists, manualBlock, manualWhite, enabled = true)
        return engine.blockedDomains to engine.whitelistDomains
    }

    /** True if [host] equals a domain in [domains] or is a subdomain of one.
     *  www-equivalence: a whitelist entry stored as www.abc.com must also
     *  match the bare abc.com (and vice versa via label stripping), so site
     *  whitelisting works whichever form the user typed. */
    fun matches(host: String, domains: Set<String>): Boolean {
        if (domains.isEmpty() || host.isBlank()) return false
        var h = host.trim().trimEnd('.').lowercase()
        if (domains.contains(h)) return true
        if (domains.contains("www.$h")) return true
        while (true) {
            val dot = h.indexOf('.')
            if (dot < 0) return false
            h = h.substring(dot + 1)
            if (h.isEmpty()) return false
            if (domains.contains(h)) return true
        }
    }

    /** Legacy blocked set for callers without an engine. Deliberately NOT
     *  built by scanning every file in the cache dir: that blocked domains
     *  from disabled/deleted lists forever and ignored the user whitelist
     *  and the on/off switch. Callers that can evaluate a request should use
     *  [Engine.evaluate] (all WebView paths now do); this only returns the
     *  live engine's set, or built-ins when no engine exists yet. */
    fun cachedResolve(context: Context): Set<String> {
        currentEngineOrNull()?.let { return it.blockedDomains }
        return HashSet(BUILTIN)
    }

    /** True when a request looks like actual media (never ad-block these —
     *  blocklists routinely contain tube-site CDN domains that serve the
     *  real video). */
    fun isMediaLike(request: WebResourceRequest): Boolean {
        val h = request.requestHeaders
        if (h?.containsKey("Range") == true || h?.containsKey("range") == true) return true
        val accept = (h?.get("Accept") ?: h?.get("accept"))?.lowercase().orEmpty()
        if (accept.contains("video/") || accept.contains("audio/") ||
            accept.contains("application/vnd.apple.mpegurl") ||
            accept.contains("application/dash+xml") ||
            accept.contains("application/octet-stream")
        ) return true
        val u = request.url.toString().lowercase()
        val path = u.substringBefore('?').substringBefore('#')
        return path.endsWith(".mp4") || path.endsWith(".m3u8") || path.endsWith(".mpd") ||
            path.endsWith(".webm") || path.endsWith(".mkv") || path.endsWith(".mov") ||
            path.endsWith(".m4v") || path.endsWith(".ts") || path.endsWith(".m4s") ||
            u.contains("videoplayback") || u.contains("/videos/") ||
            u.contains("/media/") || u.contains("phncdn") || u.contains("streamable")
    }

    fun normalizeDomain(raw: String): String {
        var s = raw.trim()
            .removePrefix("http://").removePrefix("https://")
            .removePrefix("//")
            .substringBefore('/').substringBefore('?')
            .substringBefore('#').substringBefore(':')
            .trim().trimEnd('.').lowercase()
        if (s.startsWith("*.")) s = s.removePrefix("*.")
        if (s.startsWith("www.") && s.count { it == '.' } >= 2) {
            // Keep bare domain normalization consistent only when user enters bare URL?
            // Leave www intact unless stripped by host matching so exact subdomains still work.
        }
        return s
    }

    /** Normalizes a domain or URL entry cleanly for whitelist/blacklist matching. */
    private fun normEntry(raw: String): String = normalizeDomain(raw)

    // ---- Instant Whitelist / Blacklist Mutations (Shared across Settings + WebView) ----

    suspend fun addToWhitelist(app: HikariApp, raw: String): String? {
        val d = normEntry(raw)
        if (d.isBlank()) return null
        val curWhite = runCatching { app.store.adWhite() }.getOrDefault(emptyList())
        val nextWhite = (curWhite.filterNot { normEntry(it) == d } + d).distinct()
        app.store.setAdWhite(nextWhite)

        // Mutual exclusivity: remove from manual blocklist and popup blocklist immediately.
        val curBlock = runCatching { app.store.adBlock() }.getOrDefault(emptyList())
        val nextBlock = curBlock.filterNot { normEntry(it) == d }
        if (nextBlock.size != curBlock.size) app.store.setAdBlock(nextBlock)

        val curPopupBlock = runCatching { app.store.webviewPopupBlock() }.getOrDefault(emptyList())
        val nextPopupBlock = curPopupBlock.filterNot { normEntry(it) == d }
        if (nextPopupBlock.size != curPopupBlock.size) app.store.setWebviewPopupBlock(nextPopupBlock)

        // Allow redirects to a whitelisted host immediately.
        val curRedir = runCatching { app.store.webviewRedirectAllow() }.getOrDefault(emptyList())
        if (curRedir.none { normEntry(it) == d }) {
            app.store.setWebviewRedirectAllow((curRedir + d).distinct())
        }

        notifyChanged()
        rebuildCachedEngine(app)
        return d
    }

    private suspend fun rebuildCachedEngine(app: HikariApp) {
        val enabled = runCatching { app.store.adEnabled() }.getOrDefault(true)
        val lists = runCatching { app.store.adLists() }.getOrDefault(emptyList())
        val block = runCatching { app.store.adBlock() }.getOrDefault(emptyList())
        val white = runCatching { app.store.adWhite() }.getOrDefault(emptyList())
        getEngine(app, lists, block, white, enabled)
    }

    suspend fun removeFromWhitelist(app: HikariApp, raw: String): Boolean {
        val d = normEntry(raw)
        if (d.isBlank()) return false
        val curWhite = runCatching { app.store.adWhite() }.getOrDefault(emptyList())
        val nextWhite = curWhite.filterNot { normEntry(it) == d }
        if (nextWhite.size == curWhite.size) return false
        app.store.setAdWhite(nextWhite)
        notifyChanged()
        rebuildCachedEngine(app)
        return true
    }

    suspend fun addToBlacklist(app: HikariApp, raw: String): String? {
        val d = normEntry(raw)
        if (d.isBlank()) return null
        val curBlock = runCatching { app.store.adBlock() }.getOrDefault(emptyList())
        val nextBlock = (curBlock.filterNot { normEntry(it) == d } + d).distinct()
        app.store.setAdBlock(nextBlock)

        val curPopupBlock = runCatching { app.store.webviewPopupBlock() }.getOrDefault(emptyList())
        if (curPopupBlock.none { normEntry(it) == d }) {
            app.store.setWebviewPopupBlock((curPopupBlock + d).distinct())
        }

        // Mutual exclusivity: remove from whitelist, popup-allow, redirect-allow immediately.
        val curWhite = runCatching { app.store.adWhite() }.getOrDefault(emptyList())
        val nextWhite = curWhite.filterNot { normEntry(it) == d }
        if (nextWhite.size != curWhite.size) app.store.setAdWhite(nextWhite)

        val curPopupAllow = runCatching { app.store.webviewPopupAllow() }.getOrDefault(emptyList())
        val nextPopupAllow = curPopupAllow.filterNot { normEntry(it) == d }
        if (nextPopupAllow.size != curPopupAllow.size) app.store.setWebviewPopupAllow(nextPopupAllow)

        val curRedir = runCatching { app.store.webviewRedirectAllow() }.getOrDefault(emptyList())
        val nextRedir = curRedir.filterNot { normEntry(it) == d }
        if (nextRedir.size != curRedir.size) app.store.setWebviewRedirectAllow(nextRedir)

        notifyChanged()
        rebuildCachedEngine(app)
        return d
    }

    suspend fun removeFromBlacklist(app: HikariApp, raw: String): Boolean {
        val d = normEntry(raw)
        if (d.isBlank()) return false
        var changed = false
        val curBlock = runCatching { app.store.adBlock() }.getOrDefault(emptyList())
        val nextBlock = curBlock.filterNot { normEntry(it) == d }
        if (nextBlock.size != curBlock.size) {
            app.store.setAdBlock(nextBlock)
            changed = true
        }
        val curPopupBlock = runCatching { app.store.webviewPopupBlock() }.getOrDefault(emptyList())
        val nextPopupBlock = curPopupBlock.filterNot { normEntry(it) == d }
        if (nextPopupBlock.size != curPopupBlock.size) {
            app.store.setWebviewPopupBlock(nextPopupBlock)
            changed = true
        }
        if (changed) {
            notifyChanged()
            rebuildCachedEngine(app)
        }
        return changed
    }

    /** Toggles [host] in whitelist. Returns true if [host] is now whitelisted. */
    suspend fun toggleSiteWhitelist(app: HikariApp, host: String): Boolean {
        val d = normEntry(host)
        if (d.isBlank()) return false
        val curWhite = runCatching { app.store.adWhite() }.getOrDefault(emptyList())
        val already = curWhite.any { normEntry(it) == d }
        return if (already) {
            removeFromWhitelist(app, d)
            false
        } else {
            addToWhitelist(app, d)
            true
        }
    }

    // ---- EasyList / uBlock Origin Rule Engine ----

    data class PatternRule(
        val raw: String,
        val isException: Boolean,
        val regex: Regex?,
        /** Pre-split literal fragments for fast zero-Regex wildcard matching. */
        val segments: List<String>? = null,
        val domainAnchor: Boolean = false,
        val startAnchor: Boolean = false,
        val endAnchor: Boolean = false,
        /** null = either; true = third-party requests only. */
        val thirdParty: Boolean? = null,
        /** null = any page; otherwise page hosts this rule applies to. */
        val domains: List<DomainOpt>? = null,
        /** null = any resource kind. */
        val types: Set<String>? = null,
        /** Resource kinds explicitly excluded (`~image`, `~script`, ...). */
        val negTypes: Set<String>? = null,
        val matchCase: Boolean = false,
        val isPopup: Boolean = false,
        val isDocument: Boolean = false,
        val isImportant: Boolean = false,
        val anchorHost: String? = null,
        val literalHint: String? = null,
        val bucketToken: String? = null,
    )

    data class DomainOpt(val domain: String, val negated: Boolean)

    enum class Action { ALLOW, BLOCK }

    data class Decision(
        val action: Action,
        val reason: String = "",
        val rule: String? = null,
    )

    private val KNOWN_MEDIA_CDNS = listOf(
        "freefile", "mxcontent", "filemoon", "streamwish", "mixdrop", "mxdrop",
        "miixdrop", "vidhide", "streamtape", "dood", "dsvplay", "playmogo",
        "abstream", "dsplayer", "ds2play", "doood", "d000", "doods",
        "myvidplay", "vide0", "filelions", "vidsrc", "supervideo", "mp4upload",
        "upstream", "cloudflarestorage", "pixeldrain", "hubcloud", "uqload",
        "voe", "earnvids", "lulustream", "lulu", "fastream", "flixcloud",
        "megacloud", "vidcloud", "rabbitstream", "dokicloud", "streamhub",
        "rufus", "dailymotion", "storage.googleapis", "googlevideo", "scdn.st",
        "cdn.cr", "kwik", "b-cdn", "bunny", "videodexvino", "homechefrecipes",
        "bright67",
    )

    fun isKnownMediaCdn(host: String): Boolean {
        if (host.isBlank()) return false
        val h = host.lowercase()
        return KNOWN_MEDIA_CDNS.any { h.contains(it) }
    }

    data class Engine(
        val enabled: Boolean,
        val blockedDomains: Set<String>,
        val blockedHostSet: HostSet,
        val whitelistDomains: Set<String>,
        val docWhitelistDomains: Set<String>,
        val manualBlocked: Set<String>,
        val manualWhitelisted: Set<String>,
        val hostBlockedRules: Map<String, List<PatternRule>>,
        val hostExceptionRules: Map<String, List<PatternRule>>,
        val generalBuckets: Map<String, List<PatternRule>>,
        val generalFallbackRules: List<PatternRule>,
        val generalExceptionRules: List<PatternRule>,
        val popupBlockedRules: List<PatternRule>,
        val importantBlockedRules: List<PatternRule>,
        val genericCosmetics: List<String>,
        val domainCosmetics: Map<String, List<String>>,
        val domainCosmeticExceptions: Map<String, Set<String>>,
        val totalRulesCount: Int,
    ) {
        private val generalBucketsByPack: Map<Long, List<PatternRule>> by lazy {
            if (generalBuckets.isEmpty()) emptyMap()
            else {
                val m = HashMap<Long, List<PatternRule>>(generalBuckets.size * 2)
                for ((tok, list) in generalBuckets) {
                    val k = pack4(tok, 0)
                    if (k != -1L) m[k] = list
                }
                m
            }
        }

        private fun pack4(s: String, off: Int): Long {
            if (off + 4 > s.length) return -1L
            fun lowByte(c: Char): Int {
                val code = if (c in 'A'..'Z') c.code + 32 else c.code
                return if (code in 0..255) code else -1
            }
            val b0 = lowByte(s[off]); if (b0 < 0) return -1L
            val b1 = lowByte(s[off + 1]); if (b1 < 0) return -1L
            val b2 = lowByte(s[off + 2]); if (b2 < 0) return -1L
            val b3 = lowByte(s[off + 3]); if (b3 < 0) return -1L
            return ((b0.toLong() shl 24) or (b1.toLong() shl 16) or (b2.toLong() shl 8) or b3.toLong())
        }
        fun isSiteWhitelisted(pageHost: String?): Boolean {
            if (pageHost.isNullOrBlank()) return false
            if (matches(pageHost, manualWhitelisted)) return true
            if (matches(pageHost, whitelistDomains)) return true
            if (matches(pageHost, docWhitelistDomains)) return true
            return false
        }

        fun isHostWhitelisted(host: String?): Boolean {
            if (host.isNullOrBlank()) return false
            return matches(host, manualWhitelisted) || matches(host, whitelistDomains)
        }

        fun isHostBlacklisted(host: String?): Boolean {
            if (host.isNullOrBlank()) return false
            if (isHostWhitelisted(host)) return false
            return matches(host, manualBlocked) ||
                blockedHostSet.matchesHostOrParent(host) ||
                matches(host, blockedDomains)
        }

        /** Explicit ad/analytics networks. Only these may block an ASSET
         *  (image/font/stylesheet) or a MEDIA request; a generic hosts-list
         *  entry must never break a site's pictures or its video (that was
         *  the "shield blocks the video URL and every image" report). */
        fun isAdNetwork(host: String?): Boolean {
            if (host.isNullOrBlank()) return false
            var h = host.trim().trimEnd('.').lowercase()
            while (h.isNotEmpty()) {
                if (h in com.hikari.app.net.AdBlocker.AD_NETWORKS) return true
                val dot = h.indexOf('.')
                if (dot < 0) break
                h = h.substring(dot + 1)
            }
            return false
        }

        fun evaluate(
            url: String,
            reqHost: String,
            pageHost: String?,
            type: String,
            isMainFrame: Boolean,
            isPopup: Boolean,
            isMedia: Boolean,
        ): Decision {
            if (!enabled) return Decision(Action.ALLOW, "disabled")

            // 1. A whitelisted PAGE or HOST always wins immediately
            // (even over hosts lists and manual blacklists).
            if (isSiteWhitelisted(pageHost)) {
                return Decision(Action.ALLOW, "site-whitelisted")
            }
            if (reqHost.isNotBlank() && matches(reqHost, manualBlocked) && !matches(reqHost, manualWhitelisted)) {
                return Decision(Action.BLOCK, "manual-blacklist", reqHost)
            }
            if (reqHost.isNotBlank() && isHostWhitelisted(reqHost)) {
                return Decision(Action.ALLOW, "host-whitelisted")
            }
            // Same-site is NEVER a third-party ad request — navigation,
            // images, scripts, video: everything the site serves itself must
            // work. (Only same-site main-frame navigation used to be exempt,
            // so a list entry matching the site's own asset host broke the
            // page it was meant to protect.)
            val sameSite = !pageHost.isNullOrBlank() && reqHost.isNotBlank() && sameParty(reqHost, pageHost)
            if (sameSite) {
                return Decision(Action.ALLOW, "same-site-resource")
            }

            // ASSETS: an image / font / stylesheet is only blocked when it
            // comes from an explicit ad network or matches a strong ad path.
            // A generic hosts entry must not blank out a site's pictures.
            if (!isPopup && (type == "image" || type == "font" || type == "stylesheet") &&
                !isAdNetwork(reqHost)
            ) {
                return Decision(Action.ALLOW, "asset-protected")
            }

            // MEDIA: the page's own video/audio/segments are protected unless
            // the host is an explicit ad network. This is what keeps HLS
            // segments (marked non-media by the sniffer) from being blocked
            // mid-playback by an ordinary filter-list entry.
            if (isMedia && !isPopup && !isMainFrame && !isAdNetwork(reqHost)) {
                return Decision(Action.ALLOW, "media-protected")
            }

            // 2. Popunder loader pattern check (random CloudFront query-only loaders).
            if (com.hikari.app.web.WebPageShield.isPopunderLoader(url)) {
                return Decision(Action.BLOCK, "popunder-loader", reqHost)
            }

            // 3. Filter-list @@ exception rules checked early for whitelisted/auth CDNs.
            if (reqHost.isNotBlank() && hostExceptionRules.isNotEmpty()) {
                var h = reqHost.trim().trimEnd('.').lowercase()
                while (h.isNotEmpty()) {
                    val rules = hostExceptionRules[h]
                    if (rules != null) {
                        for (r in rules) {
                            if (ruleMatches(r, url, reqHost, pageHost, type)) {
                                return Decision(Action.ALLOW, "exception-rule", r.raw)
                            }
                        }
                    }
                    val dot = h.indexOf('.')
                    if (dot < 0) break
                    h = h.substring(dot + 1)
                }
            }
            if (generalExceptionRules.isNotEmpty()) {
                for (r in generalExceptionRules) {
                    if (ruleMatches(r, url, reqHost, pageHost, type)) {
                        return Decision(Action.ALLOW, "exception-rule", r.raw)
                    }
                }
            }

            // 4. $important rules.
            val isProtectedEmbed = (type == "sub_frame" || type == "xmlhttprequest" || type == "script") &&
                !isPopup && !isMainFrame && isKnownMediaCdn(reqHost)
            for (rule in importantBlockedRules) {
                if (ruleMatches(rule, url, reqHost, pageHost, type)) {
                    if (!(isMedia || isProtectedEmbed) || rule.isPopup || !isKnownMediaCdn(reqHost)) {
                        return Decision(Action.BLOCK, "important-rule", rule.raw)
                    }
                }
            }

            // 5. Popup-specific rules ($popup).
            if (isPopup) {
                for (r in popupBlockedRules) {
                    if (ruleMatches(r, url, reqHost, pageHost, type)) {
                        return Decision(Action.BLOCK, "popup-rule", r.raw)
                    }
                }
            }

            // Protect genuine video CDNs, first-party media streams, AND known embed
            // host iframes/scripts (e.g. mxdrop.click, playmogo.com, flixcloud.cc) so
            // third-party filter lists never drop valid player embeds with HTTP 204.
            if ((isMedia || isProtectedEmbed) && !isPopup && !isMainFrame && (sameSite || isKnownMediaCdn(reqHost))) {
                return Decision(Action.ALLOW, "media-cdn-protected")
            }

            // 6. O(1) compact HostSet + domain hashset check (third-party only so
            // site's own assets never break).
            if (!sameSite && reqHost.isNotBlank()) {
                if (blockedHostSet.matchesHostOrParent(reqHost) || matches(reqHost, blockedDomains)) {
                    return Decision(Action.BLOCK, "blocked-domain", reqHost)
                }
            }

            // 7. O(1) host-indexed uBlock/EasyList rules.
            if (reqHost.isNotBlank() && hostBlockedRules.isNotEmpty()) {
                var h = reqHost.trim().trimEnd('.').lowercase()
                while (h.isNotEmpty()) {
                    val rules = hostBlockedRules[h]
                    if (rules != null) {
                        for (r in rules) {
                            if (ruleMatches(r, url, reqHost, pageHost, type)) {
                                return Decision(Action.BLOCK, "host-rule", r.raw)
                            }
                        }
                    }
                    val dot = h.indexOf('.')
                    if (dot < 0) break
                    h = h.substring(dot + 1)
                }
            }

            // 7. Token-bucketed general pattern rules (zero-allocation 4-char lookup).
            if (generalBucketsByPack.isNotEmpty()) {
                val seenBuckets = HashSet<List<PatternRule>>(4)
                val limit = (url.length - 4).coerceAtMost(240)
                var i = 0
                while (i <= limit) {
                    val k = pack4(url, i)
                    val bucket = if (k != -1L) generalBucketsByPack[k] else null
                    if (bucket != null && seenBuckets.add(bucket)) {
                        for (r in bucket) {
                            if (ruleMatches(r, url, reqHost, pageHost, type)) {
                                return Decision(Action.BLOCK, "pattern-rule", r.raw)
                            }
                        }
                    }
                    i++
                }
            }
            for (r in generalFallbackRules) {
                if (ruleMatches(r, url, reqHost, pageHost, type)) {
                    return Decision(Action.BLOCK, "pattern-rule", r.raw)
                }
            }

            return Decision(Action.ALLOW)
        }

        fun cosmeticSelectorsFor(pageHost: String?): List<String> {
            if (!enabled || isSiteWhitelisted(pageHost)) return emptyList()
            val host = pageHost?.trim()?.trimEnd('.')?.lowercase().orEmpty()
            val excluded = HashSet<String>()
            val out = LinkedHashSet<String>()
            if (host.isNotEmpty()) {
                var h = host
                while (h.isNotEmpty()) {
                    domainCosmeticExceptions[h]?.let { excluded.addAll(it) }
                    val dot = h.indexOf('.')
                    if (dot < 0) break
                    h = h.substring(dot + 1)
                }
                h = host
                while (h.isNotEmpty()) {
                    domainCosmetics[h]?.forEach { sel ->
                        if (sel !in excluded && !sel.contains("video", ignoreCase = true)) {
                            out.add(sel)
                        }
                    }
                    val dot = h.indexOf('.')
                    if (dot < 0) break
                    h = h.substring(dot + 1)
                }
            }
            for (sel in genericCosmetics) {
                if (out.size >= 400) break
                if (sel !in excluded && !sel.contains("video", ignoreCase = true)) {
                    out.add(sel)
                }
            }
            return out.toList()
        }
    }

    /** Curated built-ins: the ad networks video/streaming sites actually use
     *  (popunders, redirect gates, in-page widgets), as URL patterns so
     *  same-host servings and rotating subdomains are caught too. */
    val BUILTIN_PATTERNS = listOf(
        // Popunder / popup delivery.
        "||popads.net^", "||popcash.net^", "||popunder.net^",
        "||adsterra.com^", "||propellerads.com^", "||propeller-tracking.com^",
        "||adcash.com^", "||exoclick.com^", "||trafficjunky.net^",
        "||juicyads.com^", "||adxpansion.com^", "||hilltopads.net^",
        "||clickadu.com^", "||monetag.com^", "||twinrdengine.com^",
        "||onclicka.com^", "||galaksion.com^", "||richads.com^",
        "||evadav.com^", "||admaven.com^", "||pushance.com^",
        "||tsyndicate.com^", "||adtng.com^", "||realsrv.com^",
        "||exosrv.com^", "||trafficstars.com^", "||bidgear.com^",
        "||highperformanceformat.com^", "||profitablecpmrate.com^",
        "||topcreativeformat.com^", "||effectivegatecpm.com^",
        "||acscdn.com^", "||alwingulla.com^",
        "||mgid.com^", "||revcontent.com^",
        "||outbrain.com^", "||taboola.com^", "||criteo.com^",
        "||adnxs.com^", "||rubiconproject.com^", "||pubmatic.com^",
        "||doubleclick.net^", "||googlesyndication.com^",
        "||googleadservices.com^", "||amazon-adsystem.com^",
        "||imasdk.googleapis.com^",
        "/popunder", "/pop-under", "/popup-ad", "/popad.", "/pop.js",
        "/popunder.js", "/popup.js", "/popcash.js", "/pst.js", "/pu.js",
        "/popunder.php\$popup", "/popup.php\$popup",
        // Same-host ad scripts and redirect gates (hosts files never see these).
        "/ads/banner", "/ads/pop", "/advertising/", "/adserver/",
        "/promo-redirect", "/redirect-ads", "/out.php?", "/adclick.",
        // Video-player ad injection.
        "||vast.com^", "/vast.xml", "/vmap", "imasdk",
        "/jwplayer-ads", "/video-ads/", "/preroll",
        // Trackers that exist only to profile ad clicks.
        "||moatads.com^", "||scorecardresearch.com^", "||quantserve.com^",
        // Never break logins / payments / the video itself.
        "@@||accounts.google.com^", "@@||paypal.com^", "@@||stripe.com^",
        "@@||cloudflare.com^", "@@||challenges.cloudflare.com^",
    )

    /** Explicit ad/tracker networks (curated, stable) — the ONLY hosts allowed
     *  to block images, fonts, stylesheets or media. Generic filter-list
     *  entries are still honoured for scripts, XHR, frames and popups. */
    val AD_NETWORKS = setOf(
        "doubleclick.net", "googlesyndication.com", "googleadservices.com",
        "googletagservices.com", "imasdk.googleapis.com", "adservice.google.com",
        "google-analytics.com", "googletagmanager.com", "adnxs.com", "adsrvr.org",
        "advertising.com", "amazon-adsystem.com", "criteo.com", "criteo.net",
        "pubmatic.com", "rubiconproject.com", "openx.net", "taboola.com",
        "outbrain.com", "revcontent.com", "mgid.com", "smartadserver.com",
        "exoclick.com", "exosrv.com", "exdynsrv.com", "juicyads.com",
        "trafficjunky.net", "trafficstars.com", "tsyndicate.com", "popads.net",
        "popcash.net", "propellerads.com", "propellerclick.com", "onclickads.net",
        "adsterra.com", "adsterratools.com", "hilltopads.net", "clickadu.com",
        "admaven.com", "ad-maven.com", "adcash.com", "bidvertiser.com",
        "monetag.com", "galaksion.com", "richpush.co", "pushame.com",
        "realsrv.com", "magsrv.com", "vidoomy.com", "spotxchange.com",
        "spotx.tv", "springserve.com", "lkqd.net", "teads.tv",
        "yandexadexchange.net", "scorecardresearch.com", "quantserve.com",
        "adskeeper.com", "zeydoo.com", "ptdrv.com", "adsco.re", "xadsmart.com",
    )

    val BUILTIN_COSMETIC_SELECTORS = listOf(
        "[id^=\"google_ads\"]", ".adsbygoogle", "ins.adsbygoogle",
        "[class*=\"adsense\"]", "[class*=\"ad-banner\"]", "[id*=\"ad-banner\"]",
        "div[data-ad]", "[class*=\"ad-placeholder\"]",
        "iframe[src*=\"doubleclick\"]", "iframe[src*=\"googlesyndication\"]",
        "iframe[src*=\"googleads\"]", "iframe[src*=\"advertising\"]",
        "iframe[src*=\"adserver\"]", "iframe[src*=\"2mdn\"]",
        "iframe[src*=\"popads\"]", "iframe[src*=\"popcash\"]",
        "iframe[src*=\"propellerads\"]", "iframe[src*=\"adnxs\"]",
        "iframe[src*=\"exoclick\"]", "iframe[src*=\"juicyads\"]",
        "iframe[src*=\"trafficjunky\"]", "iframe[src*=\"adsterra\"]",
        "iframe[src*=\"tsyndicate\"]", "iframe[src*=\"realsrv\"]",
        "[class*=\"popunder\"]", "[id*=\"popunder\"]",
        "[class*=\"overlay-ad\"]", "[id*=\"overlay-ad\"]",
        "[class*=\"ad-overlay\"]", "[id*=\"ad-overlay\"]",
        "[class*=\"ad_container\"]", "[id*=\"ad_container\"]",
        "[class*=\"ad-slot\"]", "[id*=\"ad-slot\"]",
        "[class*=\"ads-container\"]", "[id*=\"ads-container\"]",
        "[class*=\"close-ad\"]", "[id*=\"close-ad\"]",
        "[class*=\"closead\"]", "[id*=\"closead\"]",
    )

    private val compiledPatterns: List<PatternRule> by lazy {
        BUILTIN_PATTERNS.mapNotNull { parsePattern(it) }
    }

    private val engineLock = Any()
    @Volatile
    private var cachedEngineKey: String? = null
    @Volatile
    private var cachedEngine: Engine? = null

    private const val MAX_GENERAL_RULES = 60_000
    private const val MAX_GENERAL_FALLBACK = 120
    private const val MAX_GENERIC_COSMETICS = 1200
    private const val MAX_HOST_RULES_TOTAL = 250_000
    private const val MAX_REGEX_RULES = 1_000

    fun currentEngineOrNull(): Engine? = cachedEngine

    /** Synchronous zero-I/O startup engine (<1ms) using built-ins + manual rules,
     *  so WebView never stalls blank waiting for multi-MB filter lists to parse. */
    fun fastEngine(
        manualBlock: List<String> = emptyList(),
        manualWhite: List<String> = emptyList(),
        enabled: Boolean = true,
    ): Engine = cachedEngine ?: buildEngine(
        context = HikariApp.instance,
        lists = emptyList(),
        manualBlock = manualBlock,
        manualWhite = manualWhite,
        enabled = enabled,
    )

    fun getEngine(
        context: Context,
        lists: List<HostList>,
        manualBlock: List<String>,
        manualWhite: List<String>,
        enabled: Boolean = true,
    ): Engine {
        val key = buildString {
            append(enabled).append('|')
            append(_configVersion.value).append('|')
            lists.forEach { append(it.url).append(',') }
            append('|')
            manualBlock.forEach { append(it).append(',') }
            append('|')
            manualWhite.forEach { append(it).append(',') }
        }
        cachedEngine?.let { eng ->
            if (cachedEngineKey == key) return eng
        }
        synchronized(engineLock) {
            cachedEngine?.let { eng ->
                if (cachedEngineKey == key) return eng
            }
            val built = buildEngine(context, lists, manualBlock, manualWhite, enabled)
            cachedEngineKey = key
            cachedEngine = built
            return built
        }
    }

    private fun buildEngine(
        context: Context,
        lists: List<HostList>,
        manualBlock: List<String>,
        manualWhite: List<String>,
        enabled: Boolean,
    ): Engine {
        val manualWhiteSet = manualWhite.map { normEntry(it) }.filter { it.isNotBlank() }.toSet()
        val manualBlockSet = manualBlock.map { normEntry(it) }.filter { it.isNotBlank() && it !in manualWhiteSet }.toSet()

        val blockedDomains = HashSet<String>(BUILTIN.size + manualBlockSet.size + 64)
        blockedDomains.addAll(BUILTIN)
        blockedDomains.addAll(manualBlockSet)
        val blockedHostSet = HostSet(BUILTIN.size + manualBlockSet.size + 4096)
        for (d in BUILTIN) blockedHostSet.add(d)
        for (d in manualBlockSet) blockedHostSet.add(d)

        val whitelistDomains = HashSet<String>(manualWhiteSet.size + 64)
        whitelistDomains.addAll(manualWhiteSet)
        val docWhitelistDomains = HashSet<String>(manualWhiteSet.size + 32)
        docWhitelistDomains.addAll(manualWhiteSet)

        val hostBlockedRules = HashMap<String, MutableList<PatternRule>>()
        val hostExceptionRules = HashMap<String, MutableList<PatternRule>>()
        val generalBuckets = HashMap<String, MutableList<PatternRule>>(512)
        val generalFallbackRules = ArrayList<PatternRule>()
        val generalExceptionRules = ArrayList<PatternRule>()
        val popupBlockedRules = ArrayList<PatternRule>()
        val importantBlockedRules = ArrayList<PatternRule>()
        var regexCompiledCount = 0
        var generalAddedCount = 0

        val genericCosmetics = LinkedHashSet<String>(BUILTIN_COSMETIC_SELECTORS)
        val domainCosmetics = HashMap<String, MutableList<String>>()
        val domainCosmeticExceptions = HashMap<String, MutableSet<String>>()

        var hostRulesCount = 0
        var totalRulesCount = BUILTIN.size + BUILTIN_PATTERNS.size + BUILTIN_COSMETIC_SELECTORS.size

        // $badfilter support: a rule carrying ,badfilter/$badfilter disables
        // the identical rule without that option (EasyList/uBO use this to
        // retire generics). Targets are collected per-file before the file
        // is processed, and any rule whose stripped form is a target is
        // skipped instead of staying active forever.
        val badfilterTargets = HashSet<String>()
        fun stripBadfilter(raw: String): String {
            var s = raw.trim().lowercase()
            s = s.replace(",badfilter", "")
            s = s.replace("badfilter,", "")
            s = s.replace("\$badfilter", "")
            s = s.replace("badfilter", "")
            return s.trim()
        }

        fun addNetworkRule(rule: PatternRule) {
            totalRulesCount++
            if (rule.isException) {
                if (rule.isDocument && rule.anchorHost != null && isPureHostRule(rule.raw, exception = true)) {
                    docWhitelistDomains.add(rule.anchorHost)
                    whitelistDomains.add(rule.anchorHost)
                    return
                }
                if (rule.anchorHost != null) {
                    hostExceptionRules.getOrPut(rule.anchorHost) { ArrayList(2) }.add(rule)
                } else {
                    generalExceptionRules.add(rule)
                }
                return
            }
            if (rule.isImportant) {
                if (importantBlockedRules.size < 400) importantBlockedRules.add(rule)
            }
            if (rule.isPopup) {
                if (popupBlockedRules.size < 1500) popupBlockedRules.add(rule)
            }
            if (rule.anchorHost != null) {
                if (hostRulesCount < MAX_HOST_RULES_TOTAL) {
                    hostBlockedRules.getOrPut(rule.anchorHost) { ArrayList(2) }.add(rule)
                    hostRulesCount++
                }
            } else if (generalAddedCount < MAX_GENERAL_RULES) {
                val tok = rule.bucketToken
                if (tok != null) {
                    generalBuckets.getOrPut(tok) { ArrayList(2) }.add(rule)
                    generalAddedCount++
                } else if (generalFallbackRules.size < MAX_GENERAL_FALLBACK) {
                    generalFallbackRules.add(rule)
                    generalAddedCount++
                }
            }
        }

        for (raw in BUILTIN_PATTERNS) {
            val rule = parsePattern(raw) ?: continue
            if (rule.isException && rule.anchorHost != null && isPureHostRule(raw, exception = true)) {
                whitelistDomains.add(rule.anchorHost)
            } else {
                addNetworkRule(rule)
            }
        }

        if (enabled) {
            for (list in lists) {
                val file = cacheFile(context, list.url)
                if (!file.exists()) continue
                val idxFile = cacheIndexFile(context, list.url)
                val cachedIdx = if (idxFile.exists() && idxFile.lastModified() >= file.lastModified()) {
                    HostSet.readIndex(idxFile)
                } else null
                // Pure hosts-file lists without adblock pattern/cosmetic markers
                // load directly from the binary .idx cache in milliseconds!
                val isPureHostsFile = cachedIdx != null && runCatching {
                    file.bufferedReader().useLines { headLines ->
                        headLines.take(60).none { l ->
                            val t = l.trim()
                            t.startsWith("||") || t.contains("##") || t.contains("#@#") || t.startsWith("@@") || t.startsWith("[Adblock")
                        }
                    }
                }.getOrDefault(false)
                if (isPureHostsFile && cachedIdx != null) {
                    blockedHostSet.addAll(cachedIdx)
                    totalRulesCount += cachedIdx.size
                    continue
                }
                val perListSet = if (cachedIdx == null) HostSet(256) else null
                cachedIdx?.let { blockedHostSet.addAll(it) }
                runCatching {
                    file.bufferedReader().useLines { ls ->
                        ls.forEach { l ->
                            if (l.contains("badfilter")) {
                                stripBadfilter(l).takeIf { it.isNotBlank() }?.let { badfilterTargets.add(it) }
                            }
                        }
                    }
                }
                runCatching {
                    file.bufferedReader().useLines { lines ->
                        lines.forEach { rawLine ->
                            val line = rawLine.trim()
                            if (line.isEmpty() || line.startsWith("!") || line.startsWith("[")) return@forEach
                            if (stripBadfilter(line) in badfilterTargets) return@forEach

                            // Cosmetic rules: ##, #@#, domain##, domain#@#
                            val hashExc = line.indexOf("#@#")
                            val hashHide = if (hashExc < 0) line.indexOf("##") else -1
                            if (hashExc >= 0 || hashHide >= 0) {
                                // Skip uBlock procedural/scriptlet/HTML rules (#?#, ##+js, ##^, :has-text, etc.)
                                if (line.contains("#?#") || line.contains("#$#") ||
                                    line.contains("##+js") || line.contains("##^") ||
                                    line.contains(":has-text(") || line.contains(":xpath(") ||
                                    line.contains(":matches-css(") || line.contains(":upward(")
                                ) return@forEach
                                val sepIdx = if (hashExc >= 0) hashExc else hashHide
                                val sepLen = if (hashExc >= 0) 3 else 2
                                val domainsPart = line.substring(0, sepIdx).trim()
                                val sel = line.substring(sepIdx + sepLen).trim()
                                if (sel.isEmpty() || sel.length > 260) return@forEach
                                // Validate basic CSS selector safety (must not break injected style/querySelectorAll)
                                if (sel.contains("/*") || sel.contains("<") || sel.startsWith(">")) {
                                    return@forEach
                                }
                                totalRulesCount++
                                if (domainsPart.isEmpty()) {
                                    if (hashExc < 0 && genericCosmetics.size < MAX_GENERIC_COSMETICS) {
                                        genericCosmetics.add(sel)
                                    }
                                } else {
                                    for (dRaw in domainsPart.split(',')) {
                                        val d = dRaw.trim().lowercase()
                                        if (d.isEmpty()) continue
                                        if (d.startsWith("~")) {
                                            val neg = normEntry(d.substring(1))
                                            if (neg.isNotEmpty()) {
                                                domainCosmeticExceptions.getOrPut(neg) { HashSet() }.add(sel)
                                            }
                                        } else {
                                            val pos = normEntry(d)
                                            if (pos.isNotEmpty()) {
                                                if (hashExc >= 0) {
                                                    domainCosmeticExceptions.getOrPut(pos) { HashSet() }.add(sel)
                                                } else {
                                                    domainCosmetics.getOrPut(pos) { ArrayList(2) }.add(sel)
                                                }
                                            }
                                        }
                                    }
                                }
                                return@forEach
                            }

                            // Pure domain anchor shortcut: ||domain.com^ (no path, no options)
                            if (line.startsWith("||") && !line.contains('$') && !line.contains('*') && !line.contains('/')) {
                                val dom = line.substring(2).trimEnd('^', '|').trim().trimEnd('.').lowercase()
                                if (isValidDomain(dom)) {
                                    blockedHostSet.add(dom)
                                    perListSet?.add(dom)
                                    if (blockedDomains.size < 25_000) blockedDomains.add(dom)
                                    totalRulesCount++
                                    return@forEach
                                }
                            }
                            if (line.startsWith("@@||") && !line.contains('*') && !line.contains('/')) {
                                val after = line.substring(4)
                                val optIdx = after.indexOf('$')
                                val domPart = (if (optIdx >= 0) after.substring(0, optIdx) else after)
                                    .trimEnd('^', '|').trim().trimEnd('.').lowercase()
                                val opts = if (optIdx >= 0) after.substring(optIdx + 1).lowercase() else ""
                                if (isValidDomain(domPart) && (opts.isEmpty() || opts == "document" || opts == "doc" || opts == "all")) {
                                    whitelistDomains.add(domPart)
                                    if (opts == "document" || opts == "doc" || opts == "all") {
                                        docWhitelistDomains.add(domPart)
                                    }
                                    totalRulesCount++
                                    return@forEach
                                }
                            }

                            // Hosts-style entry: 0.0.0.0 domain or plain domain
                            if (!line.startsWith("|") && !line.startsWith("/") && !line.startsWith("@@") &&
                                !line.contains('$') && !line.contains('*') && !line.contains('^') && !line.contains('/')
                            ) {
                                val clean = line.substringBefore('#').trim()
                                if (clean.isNotEmpty()) {
                                    val parts = clean.split(Regex("\\s+"))
                                    val host = if (isIp(parts[0])) parts.getOrNull(1) else parts.firstOrNull()
                                    val h = host?.trim()?.trimEnd('.')?.lowercase().orEmpty()
                                    if (isValidDomain(h)) {
                                        blockedHostSet.add(h)
                                        perListSet?.add(h)
                                        if (blockedDomains.size < 25_000) blockedDomains.add(h)
                                        totalRulesCount++
                                        return@forEach
                                    }
                                }
                            }

                            // General / anchored EasyList / uBlock network rule
                            val allowRegex = regexCompiledCount < MAX_REGEX_RULES
                            val rule = parsePattern(line, allowRegex = allowRegex)
                            if (rule != null) {
                                if (rule.regex != null) regexCompiledCount++
                                addNetworkRule(rule)
                            }
                        }
                    }
                }
                if (perListSet != null && perListSet.size > 0) {
                    perListSet.writeIndex(idxFile)
                }
            }
        }

        // Manual whitelist ALWAYS wins over list blocks (user explicitly unblocked it).
        for (w in manualWhiteSet) {
            blockedDomains.remove(w)
        }
        // Manual blacklist ALWAYS wins over list whitelists (if user explicitly blacklisted it).
        for (b in manualBlockSet) {
            whitelistDomains.remove(b)
            docWhitelistDomains.remove(b)
        }

        return Engine(
            enabled = enabled,
            blockedDomains = blockedDomains,
            blockedHostSet = blockedHostSet,
            whitelistDomains = whitelistDomains,
            docWhitelistDomains = docWhitelistDomains,
            manualBlocked = manualBlockSet,
            manualWhitelisted = manualWhiteSet,
            hostBlockedRules = hostBlockedRules,
            hostExceptionRules = hostExceptionRules,
            generalBuckets = generalBuckets,
            generalFallbackRules = generalFallbackRules,
            generalExceptionRules = generalExceptionRules,
            popupBlockedRules = popupBlockedRules,
            importantBlockedRules = importantBlockedRules,
            genericCosmetics = genericCosmetics.toList(),
            domainCosmetics = domainCosmetics,
            domainCosmeticExceptions = domainCosmeticExceptions,
            totalRulesCount = totalRulesCount,
        )
    }

    private fun isPureHostRule(raw: String, exception: Boolean): Boolean {
        val body = if (exception) raw.removePrefix("@@") else raw
        if (!body.startsWith("||")) return false
        val core = body.substringBefore('$').removePrefix("||").trimEnd('^', '|')
        return !core.contains('/') && !core.contains('*') && isValidDomain(core.lowercase())
    }

    private val optionsRe = Regex("^[a-z0-9~\\-]+(=[^,]*)?(,[a-z0-9~\\-]+(=[^,]*)?)*$")

    /** Parses one uBlock / EasyList network rule, or null when unsupported / non-network. */
    fun parsePattern(raw: String, allowRegex: Boolean = true): PatternRule? {
        var s = raw.trim()
        if (s.isEmpty() || s.startsWith("!") || s.startsWith("[")) return null
        if (s.contains("##") || s.contains("#@#") || s.contains("#?#") || s.contains("#$#")) return null
        val isException = s.startsWith("@@")
        if (isException) s = s.substringAfter("@@")
        var thirdParty: Boolean? = null
        var domains: List<DomainOpt>? = null
        var types: Set<String>? = null
        var negTypes: Set<String>? = null
        var matchCase = false
        var isPopup = false
        var isDocument = false
        var isImportant = false
        val optIdx = s.lastIndexOf('$')
        if (optIdx > 0) {
            val opts = s.substring(optIdx + 1)
            if (optionsRe.matches(opts)) {
                s = s.substring(0, optIdx)
                for (o in opts.split(',')) {
                    val name = o.substringBefore('=').lowercase()
                    val value = o.substringAfter('=', "")
                    when (name) {
                        "third-party", "3p" -> thirdParty = true
                        "~third-party", "1p", "~3p" -> thirdParty = false
                        "domain" -> domains = value.split('|')
                            .filter { it.isNotBlank() }
                            .map { DomainOpt(it.trimStart('~').lowercase(), it.startsWith("~")) }
                            .takeIf { it.isNotEmpty() }
                        "match-case" -> matchCase = true
                        "popup", "popunder" -> isPopup = true
                        "important" -> isImportant = true
                        "badfilter" -> return null
                        "document", "doc" -> isDocument = true
                        "script", "stylesheet", "image", "font", "media",
                        "xmlhttprequest", "subdocument", "other", "object",
                        "ping", "websocket" -> types = (types ?: emptySet()) + name
                        "xhr" -> types = (types ?: emptySet()) + "xmlhttprequest"
                        "frame" -> types = (types ?: emptySet()) + "subdocument"
                        "css" -> types = (types ?: emptySet()) + "stylesheet"
                        "~script", "~stylesheet", "~image", "~font", "~media",
                        "~xmlhttprequest", "~subdocument", "~other" -> {
                            negTypes = (negTypes ?: emptySet()) + name.substring(1)
                        }
                        "~xhr" -> negTypes = (negTypes ?: emptySet()) + "xmlhttprequest"
                        "~frame" -> negTypes = (negTypes ?: emptySet()) + "subdocument"
                        "~css" -> negTypes = (negTypes ?: emptySet()) + "stylesheet"
                        "elemhide", "generichide", "specifichide", "ghide", "ehide",
                        "redirect", "redirect-rule", "csp", "removeparam", "cookie",
                        "all", "empty", "mp4", "noop" -> {
                            // Supported semantics or benign modifiers.
                        }
                        else -> {
                            if (name.isNotBlank()) return null
                        }
                    }
                }
            }
        }
        if (s.isEmpty()) return null

        // Regex rule /.../
        if (s.length > 2 && s.startsWith("/") && s.endsWith("/")) {
            if (!allowRegex) return null
            val regexBody = s.substring(1, s.length - 1)
            val regex = runCatching {
                Regex(regexBody, if (matchCase) emptySet() else setOf(RegexOption.IGNORE_CASE))
            }.getOrNull() ?: return null
            val hint = extractLiteralHint(regexBody)
            return PatternRule(
                raw = raw,
                isException = isException,
                regex = regex,
                thirdParty = thirdParty,
                domains = domains,
                types = types,
                negTypes = negTypes,
                matchCase = matchCase,
                isPopup = isPopup,
                isDocument = isDocument,
                isImportant = isImportant,
                anchorHost = null,
                literalHint = hint,
                bucketToken = hint?.take(4)?.lowercase(),
            )
        }

        val startAnchor = s.startsWith("|") && !s.startsWith("||")
        val domainAnchor = s.startsWith("||")
        var endAnchor = false
        var core = when {
            domainAnchor -> s.substring(2)
            startAnchor -> s.substring(1)
            else -> s
        }
        if (core.endsWith("|") && !core.endsWith("\\|")) {
            endAnchor = true
            core = core.dropLast(1)
        }
        val anchorHost = if (domainAnchor) {
            val end = core.indexOfAny(charArrayOf('^', '/', '*', '?', '|'))
            val cand = (if (end >= 0) core.substring(0, end) else core).trim().trimEnd('.').lowercase()
            if (isValidDomain(cand)) cand else null
        } else null

        val literalHint = if (anchorHost == null) extractLiteralHint(core) else null
        val bucketToken = literalHint?.take(4)?.lowercase()

        // Fast-path: pure wildcard/separator matcher without allocating Regex per rule!
        if (!core.contains('^')) {
            val segs = core.split('*').filter { it.isNotEmpty() }
            if (segs.isNotEmpty()) {
                return PatternRule(
                    raw = raw,
                    isException = isException,
                    regex = null,
                    segments = segs,
                    domainAnchor = domainAnchor,
                    startAnchor = startAnchor,
                    endAnchor = endAnchor,
                    thirdParty = thirdParty,
                    domains = domains,
                    types = types,
                    negTypes = negTypes,
                    matchCase = matchCase,
                    isPopup = isPopup,
                    isDocument = isDocument,
                    isImportant = isImportant,
                    anchorHost = anchorHost,
                    literalHint = literalHint,
                    bucketToken = bucketToken,
                )
            }
        }

        val body = buildString {
            for (c in core) {
                when (c) {
                    '*' -> append(".*")
                    '^' -> append("(?:[^a-zA-Z0-9_.%-]|$)")
                    else -> append(Regex.escape(c.toString()))
                }
            }
        }
        val pattern = when {
            domainAnchor -> "^[a-zA-Z][a-zA-Z0-9+.-]*://([^/]*\\.)?" + body
            startAnchor -> "^" + body
            else -> body
        } + if (endAnchor) "$" else ""
        val regex = runCatching {
            Regex(pattern, if (matchCase) emptySet() else setOf(RegexOption.IGNORE_CASE))
        }.getOrNull() ?: return null

        return PatternRule(
            raw = raw,
            isException = isException,
            regex = regex,
            thirdParty = thirdParty,
            domains = domains,
            types = types,
            negTypes = negTypes,
            matchCase = matchCase,
            isPopup = isPopup,
            isDocument = isDocument,
            isImportant = isImportant,
            anchorHost = anchorHost,
            literalHint = literalHint,
            bucketToken = bucketToken,
        )
    }

    private fun extractLiteralHint(core: String): String? {
        var best = ""
        val cur = StringBuilder()
        for (c in core) {
            if (c.isLetterOrDigit() || c == '.' || c == '-' || c == '_') {
                cur.append(c)
            } else {
                if (cur.length > best.length) best = cur.toString()
                cur.setLength(0)
            }
        }
        if (cur.length > best.length) best = cur.toString()
        return best.takeIf { it.length >= 4 }
    }

    /** The request's coarse kind, inferred from its URL and headers. Unknown -> "other". */
    fun requestType(request: WebResourceRequest): String {
        val u = request.url.toString().lowercase()
        val path = u.substringBefore('?').substringBefore('#')
        return when {
            path.endsWith(".js") || path.endsWith(".mjs") -> "script"
            path.endsWith(".css") -> "stylesheet"
            path.endsWith(".png") || path.endsWith(".jpg") || path.endsWith(".jpeg") ||
                path.endsWith(".gif") || path.endsWith(".webp") || path.endsWith(".svg") ||
                path.endsWith(".ico") || path.endsWith(".avif") || path.endsWith(".bmp") -> "image"
            path.endsWith(".woff") || path.endsWith(".woff2") || path.endsWith(".ttf") ||
                path.endsWith(".otf") || path.endsWith(".eot") -> "font"
            path.endsWith(".mp4") || path.endsWith(".m3u8") || path.endsWith(".mpd") ||
                path.endsWith(".ts") || path.endsWith(".webm") || path.endsWith(".m4s") -> "media"
            else -> {
                val accept = (request.requestHeaders?.get("Accept")
                    ?: request.requestHeaders?.get("accept"))?.lowercase().orEmpty()
                when {
                    accept.contains("javascript") || accept.contains("ecmascript") -> "script"
                    accept.contains("css") -> "stylesheet"
                    accept.startsWith("image/") -> "image"
                    accept.contains("font") -> "font"
                    accept.contains("video/") || accept.contains("audio/") ||
                        accept.contains("mpegurl") || accept.contains("mpd") -> "media"
                    request.method.equals("POST", ignoreCase = true) -> "xmlhttprequest"
                    else -> "other"
                }
            }
        }
    }

    fun sameParty(reqHost: String, pageHost: String): Boolean {
        val r = reqHost.lowercase()
        val p = pageHost.trim().trimEnd('.').lowercase()
        return r == p || r.endsWith(".$p") || p.endsWith(".$r")
    }

    private fun ruleMatches(
        rule: PatternRule,
        url: String,
        reqHost: String,
        pageHost: String?,
        type: String,
    ): Boolean {
        rule.types?.let { if (type !in it) return false }
        rule.negTypes?.let { if (type in it) return false }
        if (rule.thirdParty != null && pageHost != null) {
            val third = !sameParty(reqHost, pageHost)
            if (rule.thirdParty != third) return false
        }
        rule.domains?.let { opts ->
            val ph = (pageHost ?: "").lowercase()
            var included = opts.none { !it.negated }
            for (o in opts) {
                if (ph == o.domain || ph.endsWith("." + o.domain)) {
                    if (o.negated) return false
                    included = true
                }
            }
            if (!included) return false
        }
        rule.literalHint?.let { hint ->
            if (!url.contains(hint, ignoreCase = !rule.matchCase)) return false
        }
        return ruleUrlMatches(rule, url, reqHost)
    }

    private fun ruleUrlMatches(rule: PatternRule, url: String, reqHost: String): Boolean {
        rule.regex?.let { return it.containsMatchIn(url) }
        val segs = rule.segments ?: return false
        val ignoreCase = !rule.matchCase
        if (rule.domainAnchor) {
            val ah = rule.anchorHost
            if (ah != null && reqHost != ah && !reqHost.endsWith(".$ah")) return false
        }
        var searchFrom = if (rule.startAnchor) 0 else {
            if (rule.domainAnchor) {
                val schemeIdx = url.indexOf("://")
                if (schemeIdx >= 0) schemeIdx + 3 else 0
            } else 0
        }
        for (i in segs.indices) {
            val seg = segs[i]
            val found = url.indexOf(seg, searchFrom, ignoreCase = ignoreCase)
            if (found < 0) return false
            if (i == 0 && rule.startAnchor && found != 0) return false
            searchFrom = found + seg.length
        }
        if (rule.endAnchor && searchFrom != url.length) {
            val lastSeg = segs.last()
            if (!url.endsWith(lastSeg, ignoreCase = ignoreCase)) return false
        }
        return true
    }

    fun matchesPatternUrl(url: String, pageHost: String?, type: String = "other"): Boolean {
        val reqHost = runCatching {
            URI(url).host
        }.getOrNull()?.trim()?.trimEnd('.')?.lowercase().orEmpty()
        if (reqHost.isEmpty()) return false
        // User whitelist always wins here too (media discarding in Prism
        // calls this); a whitelisted page/host is never "ad media".
        currentEngineOrNull()?.let { eng ->
            if (eng.enabled && (eng.isSiteWhitelisted(pageHost) || eng.isHostWhitelisted(reqHost))) return false
        }
        var blocked = false
        for (rule in compiledPatterns) {
            if (!ruleMatches(rule, url, reqHost, pageHost, type)) continue
            if (rule.isException) return false
            blocked = true
        }
        return blocked
    }

    /** Same as [matchesPatternUrl] for a live WebView request (type inferred). */
    fun matchesPattern(request: WebResourceRequest, pageHost: String?): Boolean =
        matchesPatternUrl(request.url.toString(), pageHost, requestType(request))
}
