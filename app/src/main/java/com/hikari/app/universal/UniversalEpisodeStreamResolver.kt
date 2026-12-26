// SPDX-License-Identifier: GPL-3.0-or-later
package com.hikari.app.universal

import android.webkit.CookieManager
import com.hikari.app.data.Logs
import com.lagradost.cloudstream3.utils.loadExtractor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import org.jsoup.Jsoup
import java.net.URI
import java.net.URLDecoder
import java.security.MessageDigest
import java.util.Collections
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/**
 * High-reliability All-Server Episode Stream Resolver for Hikari's Universal Scraper.
 *
 * Pipeline:
 * - Phase 1A: Parallel Wave BFS across all server tabs/mirrors (ToroPlay trembed + data-tplayernv,
 *   DooPlay parallel AJAX + REST v2, Themesia base64 mirrors, GogoAnime multi-server buttons,
 *   HiAnime/AniWaves/9Anime SUB+DUB AJAX servers, AnimePahe/Kwik, FirePlayer/As-CDN/ZephyrFlick,
 *   DoodStream, StreamTape, VOE, OK.ru, PixelDrain, GoFile, Dailymotion, Vimeo, Mirror Hubs).
 *   Fast-exits immediately to Phase 2 on Cloudflare/403/empty-SPA challenges.
 * - Phase 1B: CloudStream 100+ built-in extractors run in parallel across all discovered embeds.
 * - Phase 2: Active Multi-Server Headless Chromium WebView Sniffer (clicks up to 12 server buttons)
 *   + direct inner-iframe sniffing for unresolved episode servers.
 * - Phase 2B: Dedicated Invisible `UniversalSitePlaybackExtractor` (direct JS/API unpackers +
 *   tamper-safe iframe-wrapped headless Chromium extraction with real `MotionEvent` trusted taps).
 * - Phase 3: Zero-loss Parallel Stream Verifier & 5-Profile Header Auto-Negotiator (never sends
 *   `Range` on HLS manifests, handles UTF-8 BOM & disguised playlists, returns pure native ExoPlayer
 *   streams for both Phone and Android TV).
 */
class UniversalEpisodeStreamResolver constructor(
    private val okHttpClient: OkHttpClient,
    private val json: Json,
    private val webViewSniffer: UniversalWebViewSniffer,
    private val heuristicEngine: UniversalHtmlHeuristicEngine,
    private val sitePlaybackExtractor: UniversalSitePlaybackExtractor
) {
    companion object {
        private const val MOBILE_UA =
            "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/134.0.0.0 Mobile Safari/537.36"
        private const val DESKTOP_UA =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/134.0.0.0 Safari/537.36"
    }

    private val directStreamHostHints = listOf(
        "hubcloud", "vcloud", "gamerxyt", "hubdrive", "hubcdn", "hblinks",
        "gadgetsweb", "greenmotors", "cryptonewz", "cryptoinsights", "taazabull", "carnewz", "techyboy4u",
        "gdflix", "filepress", "filebee", "zfile", "fastdl", "gdtot",
        "fxlinks", "nexdrive", "ozolinks", "gdirect", "pixeldrain", "buzzheavier",
        "fsl.", "fsl-", "r2.dev", "r2.cloudflarestorage.com", "cloudflarestorage.com",
        "video-downloads.googleusercontent.com", "pixel.hubcloud", "workers.dev", "pub-2", "10gbps",
        "gofile", "streamwish", "vidhide", "filemoon", "filelions",
        "lulustream", "luluvdo", "earnvids", "vidguard", "streamtape", "dood",
        "ds2play", "d000d", "d0o0d", "voe.sx", "voe.", "mixdrop", "mp4upload",
        "vidmoly", "streamhub", "vtube", "abyss.to", "abysscdn", "as-cdn", "zephyrflick",
        "watchx", "rpmhub", "rpmshare", "upns", "p2pplay", "streamp2p", "strp2p", "ok.ru",
        "dailymotion", "vimeo", "sibnet", "sendvid", "uqload", "vidoza",
        "streamsb", "upstream", "wolfstream", "supervideo", "dropload",
        "goodstream", "embedrise", "embedwish", "wishembed", "alions",
        "vidplay", "megacloud", "megaplay", "vidwish", "megavid", "rapid-cloud", "rabbitstream", "mcloud", "mycloud",
        "hydrax", "fembed", "gcloud", "drive.google", "mega.nz", "mediafire",
        "krakenfiles", "1fichier", "send.cm", "usersdrive", "racaty",
        "kwik", "pahe", "gogo", "gogoanime.me.uk", "newplayer.php", "embtaku", "gotaku", "s3taku", "playtaku", "awish", "dwish",
        "swish", "strwish", "flaswish", "mwish", "hlswish", "playerwish",
        "cybervynx", "dhtpre", "peytonepre", "vidhideplus", "vidhidepro",
        "vidhidevip", "movearnpre", "dingtezuni", "mivalyo", "ryderjet",
        "smoothpre", "callistanise", "minochinos", "premilkyway", "short.icu",
        "vidsrc", "embed.su", "2embed", "autoembed", "multiembed", "superembed",
        "vidlink", "vidbinge", "embedder", "bembed", "player.", "embed.",
        "vidstream", "blakiteapi", "rumble.com", "turbovidhls", "turbovid", "abyssplayer", "short.ink"
    )

    private data class FetchedPage(
        val finalUrl: String,
        val statusCode: Int,
        val contentType: String,
        val body: String
    )

    private data class FirePlayerResult(
        val url: String,
        val qualityLabel: String,
        val format: StreamFormat
    )

    private data class QueueNode(
        val url: String,
        val depth: Int,
        val referer: String,
        val label: String
    )

    private data class SingleProbeResult(
        val source: StreamSource,
        val verified: Boolean,
        val hardDead: Boolean
    )

    private data class HeaderProbeOutcome(
        val alive: Boolean,
        val isHtmlOrGone: Boolean = false,
        val confirmedDecoyOr404: Boolean = false,
        val detectedFormat: StreamFormat? = null,
        val detectedQuality: String? = null,
        val winningHeaders: Map<String, String>? = null
    )

    suspend fun resolveEpisodeStreams(
        site: UniversalScraperSite,
        targetUrl: String,
        timeoutMs: Long = 28_000L
    ): ResolvedLinks {
        val epFilterMatch = Regex("""#hikari-ep=S(\d+)E(\d+)""", RegexOption.IGNORE_CASE).find(targetUrl)
        val targetEpisodeFilter: Pair<Int, Int>? = epFilterMatch?.let { m ->
            val s = m.groupValues[1].toIntOrNull()
            val e = m.groupValues[2].toIntOrNull()
            if (s != null && e != null) s to e else null
        }
        val cleanTargetInput = targetUrl.substringBefore("#hikari-ep=")
        val normalizedTarget = normalizeInputUrl(cleanTargetInput)
        if (isYouTubeHost(normalizedTarget)) {
            return heuristicEngine.resolveCleanLinks(site, normalizedTarget, timeoutMs)
        }

        val now = System.currentTimeMillis()
        val safeBudgetMs = (timeoutMs - 1_000L).coerceIn(14_000L, 65_000L)
        val hardDeadlineMs = now + safeBudgetMs

        // Proportional reserves so multi-hop mirror resolution (4KHDHub/HubCloud/GDFlix),
        // WebView & Live Verification ALL get guaranteed time!
        val verifyReserveMs = (safeBudgetMs * 18 / 100).coerceIn(2_600L, 5_200L)
        val webViewReserveMs = if (webViewSniffer.isWebViewAvailable()) {
            (safeBudgetMs * 34 / 100).coerceIn(4_500L, 12_000L)
        } else {
            0L
        }
        val staticDeadlineMs = (hardDeadlineMs - webViewReserveMs - verifyReserveMs)
            .coerceAtLeast(now + 6_500L)
        Logs.log(
            "UniversalResolver",
            "resolve site=${site.name} base=${site.baseUrl} target=$normalizedTarget budget=${safeBudgetMs}ms"
        )

        val streams = Collections.synchronizedList(mutableListOf<StreamSource>())
        val subtitles = Collections.synchronizedList(mutableListOf<SubtitleTrack>())
        val seenStreamUrls = Collections.synchronizedSet(HashSet<String>())
        val seenSubUrls = Collections.synchronizedSet(HashSet<String>())
        val visitedPages = Collections.synchronizedSet(HashSet<String>())
        // Triple(embedUrl, referer, serverLabel)
        val externalEmbeds = Collections.synchronizedList(mutableListOf<Triple<String, String, String>>())
        val resolvedServerLabels = Collections.synchronizedSet(HashSet<String>())
        var rootChallengeOrEmpty = false
        var sawUnresolvedServerUi = false

        fun addStream(
            url: String,
            extractorName: String,
            referer: String,
            qualityHint: String? = null,
            explicitFormat: StreamFormat? = null,
            extraHeaders: Map<String, String> = emptyMap(),
            preserveExactHeaders: Boolean = false,
            serverKey: String = ""
        ) {
            val clean = url.trim().replace("\\/", "/").replace("&amp;", "&")
            if (clean.isBlank() || UniversalAdBlocker.isAdOrTrackerUrl(clean)) return
            if (isTrackingOrPreviewStreamUrl(clean, extractorName)) return
            if (!clean.startsWith("http://", true) && !clean.startsWith("https://", true)) return
            if (!seenStreamUrls.add(clean)) return

            val format = explicitFormat ?: classifyFormat(clean)
            val quality = qualityHint?.takeIf { it.isNotBlank() && !it.startsWith("http", true) }
                ?: inferQuality(clean)
                ?: "Auto"

            val headers = LinkedHashMap<String, String>()
            if (preserveExactHeaders && extraHeaders.isNotEmpty()) {
                headers.putAll(extraHeaders)
                if (headers.keys.none { it.equals("User-Agent", ignoreCase = true) }) {
                    headers["User-Agent"] = site.customHeaders["User-Agent"]?.takeIf { it.isNotBlank() } ?: DESKTOP_UA
                }
            } else {
                headers["User-Agent"] = site.customHeaders["User-Agent"]?.takeIf { it.isNotBlank() } ?: DESKTOP_UA
                if (referer.isNotBlank()) {
                    headers["Referer"] = referer
                }
                headers.putAll(extraHeaders)
            }

            if (serverKey.isNotBlank()) {
                resolvedServerLabels.add(serverKey.lowercase())
            } else {
                resolvedServerLabels.add(hostOf(clean).lowercase())
            }

            streams.add(
                StreamSource(
                    id = sha1Short("$clean|$extractorName"),
                    providerId = site.id,
                    providerName = site.name,
                    extractorName = extractorName.take(48),
                    url = clean,
                    qualityLabel = quality,
                    qualityScore = scoreStream(clean, quality, format),
                    format = format,
                    headers = headers,
                    referer = headers.entries.firstOrNull { it.key.equals("Referer", true) }?.value
                        ?: referer.takeIf { it.isNotBlank() }
                )
            )
        }

        fun addSubtitle(url: String, lang: String = "en", label: String = "Subtitle", headers: Map<String, String> = emptyMap()) {
            val clean = url.trim().replace("\\/", "/").replace("&amp;", "&")
            if (clean.isBlank() || UniversalAdBlocker.isAdOrTrackerUrl(clean)) return
            if (!clean.startsWith("http://", true) && !clean.startsWith("https://", true)) return
            if (!seenSubUrls.add(clean)) return
            subtitles.add(SubtitleTrack(url = clean, language = lang, label = label, headers = headers))
        }

        // ---- PHASE 1A: PARALLEL WAVE BFS (6 HOPS) + LIVE MIRROR/HUB/SERVER EXTRACTORS ----
        var currentWave = listOf(QueueNode(normalizedTarget, 0, site.baseUrl, site.name))
        val waveSem = Semaphore(8)

        for (depth in 0..5) {
            if (currentWave.isEmpty() || System.currentTimeMillis() >= staticDeadlineMs || visitedPages.size >= 56) break
            val nextWaveRaw = Collections.synchronizedList(mutableListOf<QueueNode>())

            coroutineScope {
                currentWave.take(20).map { node ->
                    async {
                        waveSem.withPermit {
                            if (System.currentTimeMillis() >= staticDeadlineMs) return@withPermit
                            val cleanTarget = if (site.stripRedirects) {
                                UniversalAdBlocker.unwrapRedirectUrl(node.url, node.referer).url
                            } else {
                                UniversalAdBlocker.resolveAbsoluteUrl(node.url, node.referer) ?: node.url
                            }
                            if (!visitedPages.add(cleanTarget) || UniversalAdBlocker.isAdOrTrackerUrl(cleanTarget)) return@withPermit

                            // 0. Skip tutorial / guide pages that impersonate video links
                            if (cleanTarget.contains("how-to-download", true) || cleanTarget.contains("save-player-old", true)) {
                                return@withPermit
                            }

                            // 0B. AnimeVerse Firebase RTDB Episode JSON (/anime_links/{slug}/S1/E1.json)
                            if (cleanTarget.contains("firebaseio.com/anime_links/", true)) {
                                extractFirebaseEpisodeStreams(cleanTarget, node.label, site.customHeaders).forEach { (u, lbl) ->
                                    addStream(u, lbl, "https://animeverse-web.github.io/", serverKey = lbl)
                                }
                                return@withPermit
                            }

                            // 0B2. BlakiteAPI Player (/Player/p1.php?rid=...&tmdbId=...)
                            if (cleanTarget.contains("blakiteapi.xyz/Player/", true)) {
                                extractBlakitePlayerStreams(cleanTarget, site.customHeaders).forEach { item ->
                                    addStream(item.url, item.label, item.referer, explicitFormat = item.format, serverKey = item.label)
                                }
                            }

                            // 0C. Bilibili OGV PlayURL API (/en/play/{sid}/{epid})
                            if (cleanTarget.contains("bilibili.tv/en/play/", true)) {
                                extractBilibiliEpisodeStreams(cleanTarget, site.customHeaders).forEach { (u, lbl, fmt) ->
                                    addStream(u, lbl, "https://www.bilibili.tv/", explicitFormat = fmt, serverKey = lbl)
                                }
                                return@withPermit
                            }

                            // 1. Direct media URL shortcut
                            if (isDirectMediaUrl(cleanTarget)) {
                                addStream(cleanTarget, node.label, node.referer, serverKey = node.label)
                                return@withPermit
                            }

                            // 2. YouTube embed shortcut
                            if (isYouTubeHost(cleanTarget)) {
                                runCatching {
                                    val yt = heuristicEngine.resolveCleanLinks(site, cleanTarget, 6_000L)
                                    yt.streams.forEach { s -> if (seenStreamUrls.add(s.url)) streams.add(s) }
                                    yt.subtitles.forEach { sub -> if (seenSubUrls.add(sub.url)) subtitles.add(sub) }
                                }
                                return@withPermit
                            }

                            // 3. PixelDrain instant API (supports pixeldrain.com, pixeldrain.dev, pixeldrain.net)
                            extractPixelDrainDirect(cleanTarget)?.let { (pdUrl, pdHost) ->
                                addStream(
                                    url = pdUrl,
                                    extractorName = "${node.label} · PixelServer",
                                    referer = "https://$pdHost/",
                                    qualityHint = inferQuality("${node.label} $cleanTarget") ?: "HD",
                                    explicitFormat = StreamFormat.MP4,
                                    serverKey = "${node.label}_pixeldrain"
                                )
                                return@withPermit
                            }

                            // 3B. BuzzHeavier direct redirect resolver (GET /download -> hx-redirect)
                            if (cleanTarget.contains("buzzheavier.com", true) || cleanTarget.contains("bzzhr.co", true) || cleanTarget.contains("fuckingfast.net", true)) {
                                resolveBuzzHeavierDirect(cleanTarget, site.customHeaders)?.let { directUrl ->
                                    addStream(
                                        url = directUrl,
                                        extractorName = "${node.label} · BuzzServer",
                                        referer = cleanTarget,
                                        qualityHint = inferQuality("${node.label} $directUrl") ?: "HD",
                                        explicitFormat = StreamFormat.MP4,
                                        serverKey = "${node.label}_buzz"
                                    )
                                    return@withPermit
                                }
                            }

                            // 4. GoFile API
                            extractGoFileId(cleanTarget)?.let { gfId ->
                                val gfStreams = extractGoFileStreams(gfId)
                                gfStreams.forEach { (directUrl, q, token) ->
                                    addStream(
                                        url = directUrl,
                                        extractorName = "${node.label} · GoFile",
                                        referer = "https://gofile.io/",
                                        qualityHint = q,
                                        explicitFormat = StreamFormat.MP4,
                                        extraHeaders = if (token.isNotBlank()) mapOf("Cookie" to "accountToken=$token") else emptyMap(),
                                        serverKey = node.label
                                    )
                                }
                                if (gfStreams.isNotEmpty()) return@withPermit
                            }

                            // 5. Dailymotion / Vimeo
                            if (cleanTarget.contains("dailymotion.com", true) || cleanTarget.contains("dai.ly", true)) {
                                val dm = extractDailymotionStreams(cleanTarget)
                                dm.forEach { (u, q) ->
                                    addStream(u, "${node.label} · Dailymotion", "https://www.dailymotion.com/", q, StreamFormat.HLS, serverKey = node.label)
                                }
                                if (dm.isNotEmpty()) return@withPermit
                            }
                            if (cleanTarget.contains("vimeo.com", true)) {
                                val vm = extractVimeoStreams(cleanTarget, node.referer)
                                vm.forEach { (u, q, fmt) ->
                                    addStream(u, "${node.label} · Vimeo", "https://player.vimeo.com/", q, fmt, serverKey = node.label)
                                }
                                if (vm.isNotEmpty()) return@withPermit
                            }

                            val fetchBudget = (staticDeadlineMs - System.currentTimeMillis()).coerceIn(1_500L, 4_800L)
                            val fetched = runCatching {
                                fetchUrl(cleanTarget, site.customHeaders, referer = node.referer, timeoutMs = fetchBudget)
                            }.getOrNull() ?: return@withPermit

                            if (depth == 0 && looksLikeChallengeOrEmptySpa(fetched)) {
                                rootChallengeOrEmpty = true
                                return@withPermit
                            }

                            if (fetched.contentType.startsWith("video/", true) ||
                                fetched.contentType.contains("mpegurl", true) ||
                                fetched.contentType.contains("dash+xml", true) ||
                                fetched.body.trimStart('\uFEFF', ' ', '\t', '\r', '\n').startsWith("#EXTM3U")
                            ) {
                                val fmt = when {
                                    fetched.body.trimStart('\uFEFF', ' ', '\t', '\r', '\n').startsWith("#EXTM3U") ||
                                        fetched.contentType.contains("mpegurl", true) -> StreamFormat.HLS
                                    fetched.contentType.contains("dash+xml", true) -> StreamFormat.DASH
                                    else -> StreamFormat.MP4
                                }
                                addStream(fetched.finalUrl, node.label, node.referer, explicitFormat = fmt, serverKey = node.label)
                                return@withPermit
                            }

                            if (fetched.statusCode !in 200..399 || fetched.body.length < 40) return@withPermit

                            val rawBody = fetched.body
                            val pageUrl = fetched.finalUrl

                            // 5B. Unescape JS/HTML-escaped iframes (\u003ciframe / &lt;iframe) & JS player setup configs
                            val unescapedBody = rawBody
                                .replace("\\u003c", "<").replace("\\u003e", ">")
                                .replace("&lt;iframe", "<iframe").replace("&gt;", ">")
                                .replace("\\/", "/")
                            Regex("""<iframe[^>]+src\s*=\s*['"](https?:[^"'>]+)['"]""", RegexOption.IGNORE_CASE)
                                .findAll(unescapedBody)
                                .forEach { m ->
                                    val ifrUrl = m.groupValues[1].trim()
                                    if (!UniversalAdBlocker.isAdOrTrackerUrl(ifrUrl) && !ifrUrl.equals(pageUrl, true)) {
                                        nextWaveRaw.add(QueueNode(ifrUrl, depth + 1, pageUrl, hostOf(ifrUrl)))
                                        externalEmbeds.add(Triple(ifrUrl, pageUrl, hostOf(ifrUrl)))
                                    }
                                }
                            Regex("""(?:jwplayer|Artplayer|Plyr|videojs|Clappr)[^;]{0,400}?(?:file|src|url)\s*[:=]\s*['"](https?:[^"']+)['"]""", RegexOption.IGNORE_CASE)
                                .findAll(unescapedBody)
                                .forEach { m ->
                                    val u = m.groupValues[1].trim()
                                    if (isDirectMediaUrl(u) || u.contains("m3u8", true) || u.contains("/hls/", true)) {
                                        addStream(u, "${node.label} · PlayerJS", pageUrl, serverKey = node.label)
                                    }
                                }

                            // 6. Scan raw HTML + unpacked Packer JS + JS escapes + decoded base64
                            val directScan = scanTextForDirectMediaUrls(
                                rawText = rawBody,
                                providerId = site.id,
                                providerName = site.name,
                                extractorName = node.label.ifBlank { hostOf(pageUrl) },
                                referer = pageUrl,
                                userAgent = site.customHeaders["User-Agent"]?.takeIf { it.isNotBlank() } ?: DESKTOP_UA
                            )
                            directScan.streams.forEach { st ->
                                addStream(
                                    url = st.url,
                                    extractorName = "${node.label} · ${hostOf(st.url)}",
                                    referer = pageUrl,
                                    qualityHint = st.qualityLabel,
                                    explicitFormat = st.format,
                                    extraHeaders = st.headers,
                                    serverKey = node.label
                                )
                            }
                            directScan.subtitles.forEach { sub ->
                                addSubtitle(sub.url, sub.language, sub.label ?: "Subtitle", sub.headers)
                            }

                            // 7. AnimePahe + Kwik.cx / Kwik.si
                            if (pageUrl.contains("kwik.", true)) {
                                tryExtractKwikStream(rawBody).forEach { u ->
                                    addStream(u, "Kwik · ${node.label}", pageUrl, inferQuality(node.label), StreamFormat.HLS, serverKey = node.label)
                                }
                            }

                            // 8. FIXED FirePlayer / As-CDN / ZephyrFlick AJAX extractor
                            if (rawBody.contains("FirePlayer", true) ||
                                pageUrl.contains("as-cdn", true) ||
                                pageUrl.contains("zephyrflick", true) ||
                                rawBody.contains("player/index.php?data=", true)
                            ) {
                                tryExtractFirePlayer(pageUrl, rawBody, node.referer, site.customHeaders).forEach { fp ->
                                    addStream(
                                        url = fp.url,
                                        extractorName = "${node.label} · ${hostOf(pageUrl)}",
                                        referer = pageUrl,
                                        qualityHint = fp.qualityLabel,
                                        explicitFormat = fp.format,
                                        extraHeaders = mapOf("Origin" to originOf(pageUrl)),
                                        serverKey = node.label
                                    )
                                }
                            }

                            // 9. DoodStream / StreamTape / VOE / OK.ru
                            if (rawBody.contains("/pass_md5/", true)) {
                                tryExtractDoodStream(pageUrl, rawBody, site.customHeaders)?.let { (u, ref) ->
                                    addStream(u, "${node.label} · DoodStream", ref, "HD", StreamFormat.MP4, serverKey = node.label)
                                }
                            }
                            if (pageUrl.contains("streamtape", true) || rawBody.contains("robotlink", true) || rawBody.contains("ideoolink", true)) {
                                tryExtractStreamTape(rawBody)?.let { u ->
                                    addStream(u, "${node.label} · StreamTape", pageUrl, "HD", StreamFormat.MP4, serverKey = node.label)
                                }
                            }
                            if (pageUrl.contains("voe.", true) || (rawBody.contains("prompt(", true) && rawBody.contains("'hls'", true))) {
                                tryExtractVoe(rawBody).forEach { u ->
                                    addStream(u, "${node.label} · VOE", pageUrl, "HD", StreamFormat.HLS, serverKey = node.label)
                                }
                            }
                            if (pageUrl.contains("ok.ru", true) || pageUrl.contains("odnoklassniki", true)) {
                                tryExtractOkRu(rawBody).forEach { (u, q) ->
                                    addStream(u, "${node.label} · OK.ru", "https://ok.ru/", q, StreamFormat.MP4, serverKey = node.label)
                                }
                            }

                            // 9B. UNIVERSAL LIVE MIRROR HUB RESOLVERS (4KHDHub / GadgetsWeb / GreenMotors / HBLinks / HubCloud / VCloud / GamerXYT / HubDrive / HubCDN / GDFlix / FastDL)
                            val lowerPageUrl = pageUrl.lowercase()
                            val hasEncodedRedirectToken = Regex("""\b(?:s|ck)\(\s*['"][^'"]{1,24}['"]\s*,\s*['"][A-Za-z0-9+/=_-]{20,}['"]""").containsMatchIn(rawBody) ||
                                Regex("""[?&](?:id|r|o)=[A-Za-z0-9+/=_%-]{20,}""", RegexOption.IGNORE_CASE).containsMatchIn(pageUrl) ||
                                rawBody.contains("reurl", true)
                            if (lowerPageUrl.contains("gadgetsweb") ||
                                lowerPageUrl.contains("greenmotors") ||
                                lowerPageUrl.contains("cryptoinsights") ||
                                lowerPageUrl.contains("taazabull") ||
                                lowerPageUrl.contains("carnewz") ||
                                lowerPageUrl.contains("techyboy4u") ||
                                hasEncodedRedirectToken
                            ) {
                                decodeGadgetsWebRedirects(rawBody, pageUrl).forEach { targetHub ->
                                    nextWaveRaw.add(QueueNode(targetHub, depth + 1, pageUrl, node.label))
                                    externalEmbeds.add(Triple(targetHub, pageUrl, node.label))
                                }
                            }

                            if (lowerPageUrl.contains("hubcloud") ||
                                lowerPageUrl.contains("vcloud") ||
                                lowerPageUrl.contains("gamerxyt") ||
                                lowerPageUrl.contains("hubcloud.php")
                            ) {
                                val hcRes = resolveHubCloudPage(pageUrl, rawBody, node.label, site.customHeaders)
                                hcRes.directStreams.forEach { st ->
                                    addStream(
                                        url = st.url,
                                        extractorName = st.label,
                                        referer = st.referer,
                                        qualityHint = st.quality,
                                        explicitFormat = st.format,
                                        extraHeaders = st.headers,
                                        serverKey = st.label
                                    )
                                }
                                hcRes.nextHops.forEach { (hopUrl, hopLabel) ->
                                    nextWaveRaw.add(QueueNode(hopUrl, depth + 1, pageUrl, hopLabel))
                                    externalEmbeds.add(Triple(hopUrl, pageUrl, hopLabel))
                                }
                            }

                            if (lowerPageUrl.contains("hubdrive")) {
                                val hdRes = resolveHubDrivePage(pageUrl, rawBody, node.label, site.customHeaders)
                                hdRes.directStreams.forEach { st ->
                                    addStream(
                                        url = st.url,
                                        extractorName = st.label,
                                        referer = st.referer,
                                        qualityHint = st.quality,
                                        explicitFormat = st.format,
                                        extraHeaders = st.headers,
                                        serverKey = st.label
                                    )
                                }
                                hdRes.nextHops.forEach { (hopUrl, hopLabel) ->
                                    nextWaveRaw.add(QueueNode(hopUrl, depth + 1, pageUrl, hopLabel))
                                }
                            }

                            if (lowerPageUrl.contains("hubcdn")) {
                                resolveHubCdnPage(pageUrl, rawBody, node.label).let { (directs, hops) ->
                                    directs.forEach { st ->
                                        addStream(st.url, st.label, st.referer, st.quality, st.format, st.headers, serverKey = st.label)
                                    }
                                    hops.forEach { (hopUrl, hopLabel) ->
                                        nextWaveRaw.add(QueueNode(hopUrl, depth + 1, pageUrl, hopLabel))
                                    }
                                }
                            }

                            if (lowerPageUrl.contains("gdflix") ||
                                lowerPageUrl.contains("fastdl") ||
                                lowerPageUrl.contains("filepress") ||
                                lowerPageUrl.contains("filebee") ||
                                lowerPageUrl.contains("zfile")
                            ) {
                                val gfRes = resolveGdFlixPage(pageUrl, rawBody, node.label, site.customHeaders)
                                gfRes.directStreams.forEach { st ->
                                    addStream(st.url, st.label, st.referer, st.quality, st.format, st.headers, serverKey = st.label)
                                }
                                gfRes.nextHops.forEach { (hopUrl, hopLabel) ->
                                    nextWaveRaw.add(QueueNode(hopUrl, depth + 1, pageUrl, hopLabel))
                                }
                            }

                            if (depth >= 5) return@withPermit

                            val doc = Jsoup.parse(rawBody, pageUrl)
                            val origin = originOf(pageUrl)

                            fun enqueue(rawUrl: String?, lbl: String = "") {
                                if (rawUrl.isNullOrBlank()) return
                                val resolved = UniversalAdBlocker.resolveAbsoluteUrl(rawUrl, pageUrl) ?: return
                                if (UniversalAdBlocker.isAdOrTrackerUrl(resolved)) return
                                if (resolved in visitedPages) return
                                val clean = if (site.stripRedirects) {
                                    UniversalAdBlocker.unwrapRedirectUrl(resolved, pageUrl).url
                                } else {
                                    resolved
                                }
                                val cleanLabel = lbl.ifBlank { hostOf(clean) }.take(28)
                                if (isDirectMediaUrl(clean)) {
                                    addStream(clean, cleanLabel, pageUrl, serverKey = cleanLabel)
                                    return
                                }
                                if (!sameHost(clean, pageUrl) || looksLikeEmbedOrMirrorHost(clean)) {
                                    externalEmbeds.add(Triple(clean, pageUrl, cleanLabel))
                                }
                                nextWaveRaw.add(QueueNode(clean, depth + 1, pageUrl, cleanLabel))
                            }

                            // 10. Direct <video>/<source>/<track>
                            doc.select("video source[src], video[src]").forEach { el ->
                                val s = UniversalAdBlocker.resolveAbsoluteUrl(el.attr("src"), pageUrl)
                                if (s != null) addStream(s, "${node.label} · Direct", pageUrl, serverKey = node.label)
                            }
                            doc.select("track[src]").forEach { tr ->
                                UniversalAdBlocker.resolveAbsoluteUrl(tr.attr("src"), pageUrl)?.let {
                                    addSubtitle(it, tr.attr("srclang").ifBlank { "en" }, tr.attr("label").ifBlank { "Subtitle" })
                                }
                            }

                            // 11. AnimePahe episode servers (#resolutionMenu button[data-src])
                            if (pageUrl.contains("animepahe", true) || doc.select("#resolutionMenu [data-src]").isNotEmpty()) {
                                doc.select("#resolutionMenu [data-src], #pickDownload a[href*='pahe.win'], #resolutionMenu button[data-src]").forEach { btn ->
                                    val src = btn.attr("data-src").ifBlank { btn.attr("href") }
                                    val lbl = cleanText(btn.text()).ifBlank { "Kwik" }
                                    if (src.isNotBlank()) enqueue(src, "AnimePahe · $lbl")
                                }
                            }

                            // 12. GogoAnime / AniKoto / AnimixStream / multi-server buttons
                            val multiServerEls = doc.select(
                                ".anime_muti_link ul li a[data-video], .anime_muti_link li a[data-video], .serverbar [data-url], .serverbar [data-link], [data-video], [data-embed], [data-player-url]"
                            )
                            if (multiServerEls.isNotEmpty() || doc.selectFirst("#dgt-player, #dgt-sources, [data-vs]") != null) {
                                sawUnresolvedServerUi = true
                            }
                            multiServerEls.forEach { el ->
                                val raw = el.attr("data-video")
                                    .ifBlank { el.attr("data-embed") }
                                    .ifBlank { el.attr("data-player-url") }
                                    .ifBlank { el.attr("data-url") }
                                    .ifBlank { el.attr("data-link") }
                                    .trim()
                                val lbl = cleanText(el.text())
                                    .replace(Regex("""choose\s+this\s+server""", RegexOption.IGNORE_CASE), "")
                                    .replace(Regex("""\b(?:jan|feb|mar|apr|may|jun|jul|aug|sep|sept|oct|nov|dec)[a-z]*\s+\d{1,2},?\s+\d{4}\b""", RegexOption.IGNORE_CASE), "")
                                    .replace(Regex("""\s+"""), " ")
                                    .trim()
                                    .ifBlank { "Server" }
                                when {
                                    raw.startsWith("http", true) || raw.startsWith("//") -> enqueue(raw, lbl)
                                    raw.length >= 12 -> {
                                        UniversalAdBlocker.tryDecodeBase64Text(raw)?.let { dec ->
                                            val decTrim = dec.trim()
                                            if (decTrim.startsWith("http", true) || decTrim.startsWith("//")) {
                                                enqueue(decTrim, lbl)
                                            } else if (decTrim.contains("<iframe", true)) {
                                                Jsoup.parseBodyFragment(decTrim, pageUrl).select("iframe").forEach { ifr ->
                                                    val src = ifr.attr("src").ifBlank { ifr.attr("data-src") }
                                                    if (src.isNotBlank()) enqueue(src, lbl)
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // 12B. MegaPlay / VidWish embed pages -> harvest subtitle tracks + direct sources if unencrypted
                            if ((pageUrl.contains("megaplay.buzz", true) || pageUrl.contains("vidwish.live", true)) &&
                                rawBody.contains("data-id=", true)
                            ) {
                                val fileId = Regex("""data-id\s*=\s*['"](\d+)['"]""").find(rawBody)?.groupValues?.getOrNull(1)
                                if (!fileId.isNullOrBlank()) {
                                    val embedOrigin = originOf(pageUrl)
                                    runCatching {
                                        val srcResp = fetchUrl(
                                            "$embedOrigin/stream/getSources?id=$fileId",
                                            site.customHeaders + mapOf("X-Requested-With" to "XMLHttpRequest"),
                                            referer = pageUrl,
                                            timeoutMs = 3_500L
                                        )
                                        if (srcResp.statusCode in 200..399 && srcResp.body.trim().startsWith("{")) {
                                            val root = json.parseToJsonElement(srcResp.body) as? JsonObject
                                            (root?.get("tracks") as? JsonArray)?.forEach { trEl ->
                                                val tr = trEl as? JsonObject ?: return@forEach
                                                val file = (tr["file"] as? JsonPrimitive)?.contentOrNull ?: return@forEach
                                                val label = (tr["label"] as? JsonPrimitive)?.contentOrNull ?: "Subtitle"
                                                if (file.endsWith(".vtt", true) || file.endsWith(".srt", true)) {
                                                    addSubtitle(file, "en", label)
                                                }
                                            }
                                            val directFile = ((root?.get("sources") as? JsonObject)?.get("file") as? JsonPrimitive)?.contentOrNull
                                                ?: ((root?.get("sources") as? JsonArray)?.firstOrNull() as? JsonObject)
                                                    ?.get("file")?.let { (it as? JsonPrimitive)?.contentOrNull }
                                            if (!directFile.isNullOrBlank() && directFile.startsWith("http", true)) {
                                                addStream(directFile, "${node.label} · ${hostOf(pageUrl)}", pageUrl, explicitFormat = classifyFormat(directFile), serverKey = node.label)
                                            }
                                        }
                                    }
                                }
                                externalEmbeds.add(Triple(pageUrl, node.referer, node.label))
                            }

                            // 13. HiAnime / AniWaves / 9Anime / AniRex / FlixHQ AJAX Episode Servers (SUB + DUB)
                            val epIdParam = Regex("""[?&](?:ep|episode|episodeId)=([A-Za-z0-9_-]{1,32})""").find(pageUrl)?.groupValues?.getOrNull(1)
                                ?: doc.selectFirst(".ep-item.active[data-id], a.ssl-item.active[data-id], [data-ep-id], [data-episode-id]")?.let {
                                    it.attr("data-id").ifBlank { it.attr("data-ep-id") }.ifBlank { it.attr("data-episode-id") }
                                }
                            if (!epIdParam.isNullOrBlank()) {
                                sawUnresolvedServerUi = true
                                val ajaxSources = resolveModernAjaxEpisodeServers(site, origin, pageUrl, epIdParam)
                                ajaxSources.forEach { (embedUrl, srvLabel) ->
                                    enqueue(embedUrl, srvLabel)
                                }
                            }

                            // 13B. Content-Locked Watch/Stream CTA (strips sidebars/trending/related so Naruto NEVER plays Solo Leveling!)
                            if (depth == 0) {
                                val scopedDoc = doc.clone().apply {
                                    select(
                                        "aside, #sidebar, .sidebar, .side-bar, .related, .related-posts, .related-anime, .more-like-this, .recommended, .recommendations, .trending, .popular, .top-anime, .most-popular, .recent-release, .last_episodes, .widget, .widgets, footer, nav, header, .comments-area, .post-navigation"
                                    ).remove()
                                }
                                scopedDoc.select("a.btn-play[href], a.watch-btn[href], a.btn-watch[href], a.button[href], a.btn[href], a[href*='/watch'], a[href*='play'], a[href*='stream']")
                                    .take(20)
                                    .forEach { a ->
                                        val txt = cleanText(a.text()).lowercase()
                                        val href = UniversalAdBlocker.resolveAbsoluteUrl(a.attr("href"), pageUrl) ?: return@forEach
                                        if (UniversalAdBlocker.isAdOrTrackerUrl(href) || href.equals(pageUrl, true)) return@forEach
                                        val isMirrorOrEmbed = looksLikeEmbedOrMirrorHost(href) || href.contains("trembed=", true)
                                        // Strict content-identity lock: for same-site watch/play links, URL MUST match the target show slug!
                                        if (!isMirrorOrEmbed && sameHost(href, pageUrl) && !matchesTargetShowSlug(href, normalizedTarget)) {
                                            return@forEach
                                        }
                                        val isPlayCta = Regex("""(watch|play|stream|server\s*\d|hd\s*player|online)""", RegexOption.IGNORE_CASE).containsMatchIn(txt) ||
                                            isMirrorOrEmbed
                                        if (isPlayCta) {
                                            enqueue(href, cleanText(a.text()).ifBlank { "Watch Server" }.take(36))
                                        }
                                    }
                            }
                            doc.select("[onclick*='http'], [onclick*='embed'], [onclick*='player']").forEach { el ->
                                val onclick = el.attr("onclick")
                                if (onclick.isNotBlank()) {
                                    Regex("""(https?://[^'"\s)]+)""").findAll(onclick).forEach { m ->
                                        val u = m.groupValues[1]
                                        if (!UniversalAdBlocker.isAdOrTrackerUrl(u)) {
                                            enqueue(u, cleanText(el.text()).ifBlank { hostOf(u) }.take(28))
                                        }
                                    }
                                }
                            }

                            // 14. Iframes (src, data-src, data-litespeed-src, data-lazy-src, data-url)
                            doc.select("iframe").forEach { iframe ->
                                val src = listOf("src", "data-src", "data-litespeed-src", "data-lazy-src", "data-url")
                                    .firstNotNullOfOrNull { a ->
                                        iframe.attr(a).trim().takeIf { it.isNotBlank() && !it.startsWith("about:") && !it.startsWith("javascript:") }
                                    }
                                if (src != null) {
                                    val parentOptId = iframe.closest("[id]")?.id().orEmpty()
                                    val tabLabel = if (parentOptId.isNotBlank()) {
                                        cleanText(doc.selectFirst("[data-tplayernv='$parentOptId']")?.text())
                                    } else ""
                                    enqueue(src, tabLabel.ifBlank { node.label.takeIf { depth > 0 } ?: "Embed · ${hostOf(src)}" })
                                }
                            }

                            // 15. FIXED ToroPlay / AnimeSalt trembed (handles BOTH & and HTML-encoded &amp;) & data-tplayernv
                            val trembedRegex = Regex("""[?&]trembed=\d+(?:&amp;|&)trid=\d+(?:(?:&amp;|&)trtype=\d+)?""", RegexOption.IGNORE_CASE)
                            var toroIdx = 1
                            trembedRegex.findAll(rawBody).map { it.value.replace("&amp;", "&") }.distinct().forEach { matchStr ->
                                val full = if (matchStr.startsWith("?")) "${origin.trimEnd('/')}/$matchStr" else "${origin.trimEnd('/')}/?${matchStr.trimStart('&')}"
                                enqueue(full, "Server ${toroIdx++}")
                            }
                            val toroTabs = doc.select("[data-tplayernv], [data-src*='trembed'], a[href*='trembed=']")
                            if (toroTabs.isNotEmpty()) sawUnresolvedServerUi = true
                            toroTabs.forEach { el ->
                                val tabLabel = cleanText(el.text()).ifBlank { "Server" }
                                val directAttr = el.attr("href").ifBlank { el.attr("data-src") }.trim()
                                if (directAttr.isNotBlank() && !directAttr.startsWith("#")) {
                                    enqueue(directAttr, tabLabel)
                                }
                                val targetId = el.attr("data-tplayernv").trim()
                                if (targetId.isNotBlank()) {
                                    doc.selectFirst("#$targetId iframe")?.let { ifr ->
                                        val src = listOf("src", "data-src", "data-lazy-src", "data-litespeed-src")
                                            .firstNotNullOfOrNull { a -> ifr.attr(a).trim().takeIf { it.isNotBlank() } }
                                        if (src != null) enqueue(src, tabLabel)
                                    }
                                }
                            }

                            // 16. Themesia / AnimeDekho <select class="mirror"> / base64 / url-encoded options
                            val mirrorOpts = doc.select("select.mirror option, select.mobius option, select[name*='server' i] option, select[name*='mirror' i] option, .mobius option, [data-em], [data-embed]")
                            if (mirrorOpts.isNotEmpty()) sawUnresolvedServerUi = true
                            mirrorOpts.forEach { opt ->
                                val rawVal = opt.attr("value").ifBlank { opt.attr("data-em") }.ifBlank { opt.attr("data-embed") }.trim()
                                if (rawVal.isBlank() || rawVal == "0") return@forEach
                                val lbl = cleanText(opt.text()).ifBlank { "Mirror" }
                                val decodedCandidates = buildList {
                                    add(rawVal)
                                    runCatching { URLDecoder.decode(rawVal, "UTF-8") }.getOrNull()?.let { add(it) }
                                    UniversalAdBlocker.tryDecodeBase64Text(rawVal)?.let { add(it) }
                                }.distinct()
                                for (cand in decodedCandidates) {
                                    val t = cand.trim()
                                    if (t.startsWith("http://", true) || t.startsWith("https://", true) || t.startsWith("//")) {
                                        enqueue(t, lbl)
                                        break
                                    }
                                    if (t.contains("<iframe", true)) {
                                        Jsoup.parseBodyFragment(t, pageUrl).select("iframe").forEach { ifr ->
                                            val src = ifr.attr("src").ifBlank { ifr.attr("data-src") }
                                            if (src.isNotBlank()) enqueue(src, lbl)
                                        }
                                        break
                                    }
                                }
                            }

                            // 17. FIXED PARALLEL DooPlay admin-ajax.php + REST API v2 fallback
                            val dooOpts = doc.select(".dooplay_player_option[data-post], li.dooplay_player_option")
                            if (dooOpts.isNotEmpty() && depth == 0) {
                                sawUnresolvedServerUi = true
                                val ajaxUrl = "${origin.trimEnd('/')}/wp-admin/admin-ajax.php"
                                val dooSem = Semaphore(4)
                                coroutineScope {
                                    dooOpts.take(10).map { opt ->
                                        async {
                                            dooSem.withPermit {
                                                val post = opt.attr("data-post").trim()
                                                val nume = opt.attr("data-nume").trim()
                                                val type = opt.attr("data-type").trim().ifBlank { "movie" }
                                                if (post.isBlank() || nume.isBlank() || nume.equals("trailer", true)) return@withPermit
                                                val lbl = cleanText(opt.text()).ifBlank { "Server $nume" }
                                                var foundEmbed: String? = null
                                                runCatching {
                                                    val ajaxResp = postForm(
                                                        url = ajaxUrl,
                                                        fields = mapOf("action" to "doo_player_ajax", "post" to post, "nume" to nume, "type" to type),
                                                        customHeaders = site.customHeaders + ("X-Requested-With" to "XMLHttpRequest"),
                                                        referer = pageUrl,
                                                        timeoutMs = 3_800L
                                                    )
                                                    foundEmbed = extractEmbedUrlFromAjaxBody(ajaxResp.body, origin)
                                                }
                                                if (foundEmbed == null) {
                                                    runCatching {
                                                        val restUrl = "${origin.trimEnd('/')}/wp-json/dooplayer/v2/$post/$type/$nume"
                                                        val restResp = fetchUrl(
                                                            rawUrl = restUrl,
                                                            customHeaders = site.customHeaders + ("X-Requested-With" to "XMLHttpRequest"),
                                                            referer = pageUrl,
                                                            timeoutMs = 3_200L
                                                        )
                                                        foundEmbed = extractEmbedUrlFromAjaxBody(restResp.body, origin)
                                                    }
                                                }
                                                foundEmbed?.let { enqueue(it, lbl) }
                                            }
                                        }
                                    }.awaitAll()
                                }
                            }

                            // 18. HubCloud / VCloud / GamerXYT / GadgetsWeb / GreenMotors / HBLinks / GDFlix / FastDL / 4KHDHub mirror hops (up to depth 4)
                            if (depth <= 4) {
                                val hubScopeDoc = if (depth == 0) {
                                    doc.clone().apply {
                                        select("aside, #sidebar, .sidebar, .related, .related-posts, .recommended, .trending, .popular, .widget, footer, nav, header").remove()
                                    }
                                } else {
                                    doc
                                }
                                val pageHeadingHint = cleanText(
                                    doc.selectFirst("h1, .card-header, .file-title, title")?.text()
                                ).take(60)

                                // Episode-scoped harvesting on Depth 0 when target came from a mirror-hub series (#hikari-ep=S1E1)
                                val scopedEpisodeAnchors = if (depth == 0 && targetEpisodeFilter != null) {
                                    val (wantS, wantE) = targetEpisodeFilter
                                    val epRegexExact = Regex(
                                        """(?:\bS0?${wantS}\s*E0?${wantE}\b|\bSeason\s*0?${wantS}\b.{0,40}\bEpisode[-\s]*0?${wantE}\b)""",
                                        RegexOption.IGNORE_CASE
                                    )
                                    val epRegexNum = Regex("""\bEpisode[-\s]*0?${wantE}\b|\bEp\.?\s*0?${wantE}\b""", RegexOption.IGNORE_CASE)
                                    val blocks = hubScopeDoc.select(".episode-download-item, .download-item, .episode-item, .accordion-item")
                                    val exactBlocks = blocks.filter { epRegexExact.containsMatchIn(cleanText(it.text())) }
                                    val matchedBlocks = if (exactBlocks.isNotEmpty()) {
                                        exactBlocks
                                    } else {
                                        blocks.filter { epRegexNum.containsMatchIn(cleanText(it.text())) }
                                    }
                                    if (matchedBlocks.isNotEmpty()) {
                                        matchedBlocks.flatMap { it.select("a[href]") }
                                    } else {
                                        emptyList()
                                    }
                                } else {
                                    emptyList()
                                }

                                val hubButtons = if (scopedEpisodeAnchors.isNotEmpty()) {
                                    scopedEpisodeAnchors
                                } else {
                                    hubScopeDoc.select(
                                        "a#download[href], a.btn[href], a.button[href], a.maxbutton[href], a.download-btn[href], .download-item a[href], .episode-download-item a[href], .episode-links a[href], .download-links a[href], .entry-content a[href], main a[href], .card a[href], .card-body a[href], form[action]"
                                    )
                                }
                                val seenHubHref = HashSet<String>()
                                for (a in hubButtons.take(90)) {
                                    if (a.tagName().equals("form", true)) {
                                        val action = a.attr("action").trim()
                                        if (action.startsWith("http", true) && looksLikeEmbedOrMirrorHost(action)) {
                                            enqueue(action, "Mirror")
                                        }
                                        continue
                                    }
                                    val rawHref = a.attr("href").trim()
                                    if (rawHref.isBlank() || rawHref.startsWith("#") || rawHref.startsWith("javascript:", true)) continue
                                    val resolved = UniversalAdBlocker.resolveAbsoluteUrl(rawHref, pageUrl) ?: continue
                                    if (UniversalAdBlocker.isAdOrTrackerUrl(resolved) || !seenHubHref.add(resolved)) continue
                                    val btnText = cleanText(a.text())
                                    val txt = btnText.lowercase()
                                    val cardContainer = a.closest(".episode-download-item, .download-item, .grid.gap-4, .card, li")
                                        ?: a.parent()?.parent()
                                        ?: a.parent()
                                    val contextText = cleanText(cardContainer?.text()).take(180)
                                    val qualityAndLang = buildQualityAndLangLabel("$btnText $contextText $pageHeadingHint $resolved")

                                    val isDirectButton = Regex(
                                        """(generate\s*direct|download\s*here|download\s*file|instant\s*download|direct\s*download|watch\s*online|fast\s*cloud|resume\s*cloud|fsl\s*server|fslv2|pixelserver|pixeldrain|buzzserver|10gbps|s3\s*server|hubcloud|hubdrive|vcloud|gdflix|fastdl|watch\s*now|server\s*\d+|4k|2160p|1080p|720p|480p)"""
                                    ).containsMatchIn(txt)
                                    val isGenericEncodedRedirector = !sameHost(resolved, pageUrl) &&
                                        Regex("""[?&](?:id|r|o|go|url|link)=[A-Za-z0-9+/=_%-]{24,}""", RegexOption.IGNORE_CASE).containsMatchIn(resolved)
                                    val isKnownHost = looksLikeEmbedOrMirrorHost(resolved) ||
                                        isGenericEncodedRedirector ||
                                        Regex("""(hubcloud|hubdrive|hubcdn|vcloud|gamerxyt|gadgetsweb|greenmotors|cryptonewz|cryptoinsights|taazabull|carnewz|techyboy4u|gdflix|fastdl|gdtot|filepress|filebee|zfile|pixeldrain|buzzheavier|gofile|workers\.dev|r2\.dev|r2\.cloudflarestorage\.com|cloudflarestorage\.com|googleusercontent\.com|fsl\.|fsl-|fxlinks|hblinks|ozolinks|nexdrive|mkvking)""", RegexOption.IGNORE_CASE)
                                            .containsMatchIn(resolved)

                                    if (isDirectMediaUrl(resolved) ||
                                        resolved.contains("r2.cloudflarestorage.com", true) ||
                                        resolved.contains("cloudflarestorage.com", true) ||
                                        resolved.contains("video-downloads.googleusercontent.com", true) ||
                                        resolved.contains("workers.dev", true) ||
                                        resolved.contains("r2.dev", true) ||
                                        resolved.contains("fsl-buckets", true) ||
                                        resolved.contains("pixeldrain.com/api/file/", true) ||
                                        resolved.contains("pixeldrain.dev/api/file/", true)
                                    ) {
                                        val serverTitle = buildServerDisplayName(btnText.ifBlank { hostOf(resolved) }, qualityAndLang)
                                        addStream(
                                            url = resolved,
                                            extractorName = serverTitle,
                                            referer = pageUrl,
                                            qualityHint = inferQuality("$btnText $contextText $pageHeadingHint $resolved") ?: "HD",
                                            explicitFormat = classifyFormat(resolved).takeIf { it != StreamFormat.OTHER } ?: StreamFormat.MP4,
                                            serverKey = serverTitle
                                        )
                                    } else if (isKnownHost || (isDirectButton && (!sameHost(resolved, pageUrl) || depth > 0 || matchesTargetShowSlug(resolved, normalizedTarget)))) {
                                        val hopLabel = buildServerDisplayName(btnText.ifBlank { hostOf(resolved) }, qualityAndLang)
                                        enqueue(resolved, hopLabel)
                                    }
                                }
                            }
                        }
                    }
                }.awaitAll()
            }

            if (rootChallengeOrEmpty) break

            currentWave = nextWaveRaw
                .distinctBy { it.url }
                .filter { it.url !in visitedPages }
                .sortedByDescending { node ->
                    val u = node.url.lowercase()
                    when {
                        u.contains("hubcloud.php") || u.contains("gamerxyt") -> 145L
                        u.contains("hubcloud") || u.contains("vcloud") -> 140L
                        u.contains("hubdrive") || u.contains("gdflix") || u.contains("hubcdn") -> 135L
                        Regex("""[?&](?:id|r|o)=[a-z0-9+/=_%-]{24,}""").containsMatchIn(u) -> {
                            // Prioritize HubCloud buttons slightly above HubDrive duplicates on Wave 0
                            if (node.label.contains("hubcloud", true)) 132L else 128L
                        }
                        u.contains("kwik.") -> 120L
                        u.contains("as-cdn") || u.contains("zephyrflick") -> 115L
                        u.contains("trembed=") -> 110L
                        looksLikeEmbedOrMirrorHost(node.url) -> 95L
                        u.contains("embed") || u.contains("player") -> 85L
                        else -> 40L
                    }
                }
                .take(20)
        }

        // ---- PHASE 1B: CLOUDSTREAM 100+ BUILT-IN EXTRACTORS IN PARALLEL ----
        val triedCloudStreamEmbeds = Collections.synchronizedSet(HashSet<String>())
        suspend fun runCloudStreamOnEmbeds(embeds: List<Triple<String, String, String>>, maxBudgetMs: Long) {
            val fresh = embeds.distinctBy { it.first }.filter { triedCloudStreamEmbeds.add(it.first) }.take(16)
            if (fresh.isEmpty() || maxBudgetMs < 1_000L) return
            withTimeoutOrNull(maxBudgetMs) {
                coroutineScope {
                    fresh.map { (embedUrl, ref, srvLabel) ->
                        async {
                            try {
                                loadExtractor(
                                    url = embedUrl,
                                    referer = ref,
                                    subtitleCallback = { sub ->
                                        val mapped = CloudStreamMappers.mapSubtitleFile(sub)
                                        if (seenSubUrls.add(mapped.url)) subtitles.add(mapped)
                                    },
                                    callback = { link ->
                                        val mapped = CloudStreamMappers.mapExtractorLink(link, site.id, site.name)
                                        val labeled = if (srvLabel.isNotBlank() && !mapped.extractorName.contains(srvLabel, true)) {
                                            mapped.copy(extractorName = "$srvLabel · ${mapped.extractorName}".take(48))
                                        } else {
                                            mapped
                                        }
                                        if (!UniversalAdBlocker.isAdOrTrackerUrl(labeled.url) && seenStreamUrls.add(labeled.url)) {
                                            if (srvLabel.isNotBlank()) resolvedServerLabels.add(srvLabel.lowercase())
                                            streams.add(labeled)
                                        }
                                    }
                                )
                            } catch (ce: CancellationException) {
                                throw ce
                            } catch (_: Throwable) {
                                // Ignore unsupported host
                            }
                        }
                    }.awaitAll()
                }
            }
        }

        if (externalEmbeds.isNotEmpty()) {
            val csBudget = (staticDeadlineMs + 1_500L - System.currentTimeMillis()).coerceIn(1_500L, 4_200L)
            runCloudStreamOnEmbeds(externalEmbeds.toList(), csBudget)
        }

        // ---- PHASE 2: ACTIVE ALL-SERVER HEADLESS CHROMIUM WEBVIEW SNIFFER ----
        val webViewDeadlineMs = hardDeadlineMs - verifyReserveMs
        val distinctResolvedServers = resolvedServerLabels.size
        val shouldRunWebView = webViewSniffer.isWebViewAvailable() &&
            System.currentTimeMillis() < webViewDeadlineMs - 1_500L &&
            (streams.isEmpty() || rootChallengeOrEmpty || distinctResolvedServers < 4 || (sawUnresolvedServerUi && streams.size < 6))
        Logs.log(
            "UniversalResolver",
            "static done: streams=${streams.size} embeds=${externalEmbeds.size} challenge=$rootChallengeOrEmpty unresolvedUi=$sawUnresolvedServerUi resolvedServers=$distinctResolvedServers webView=$shouldRunWebView"
        )

        if (shouldRunWebView) {
            val totalWvLeft = webViewDeadlineMs - System.currentTimeMillis()
            val primaryBudget = if (externalEmbeds.isNotEmpty() && !rootChallengeOrEmpty) {
                (totalWvLeft * 55 / 100).coerceIn(4_000L, 9_500L)
            } else {
                (totalWvLeft * 65 / 100).coerceIn(4_500L, 11_000L)
            }

            val mainSniff = webViewSniffer.sniffMediaStreams(
                targetUrl = normalizedTarget,
                referer = site.baseUrl,
                customHeaders = site.customHeaders,
                timeoutMs = primaryBudget,
                maxStreams = 16,
                cycleServers = true,
                maxServersToTry = 12
            )
            Logs.log(
                "UniversalResolver",
                "webview sniff: media=${mainSniff.media.size} iframes=${mainSniff.discoveredIframes.size} servers=${mainSniff.discoveredServers.size}"
            )

            mainSniff.media.forEach { cand ->
                val srvPrefix = cand.serverLabel.takeIf { it.isNotBlank() }?.let { "$it · " }.orEmpty()
                val fmt = when (cand.formatHint) {
                    "HLS" -> StreamFormat.HLS
                    "DASH" -> StreamFormat.DASH
                    "MP4" -> StreamFormat.MP4
                    else -> classifyFormat(cand.url).takeIf { it != StreamFormat.OTHER } ?: StreamFormat.HLS
                }
                addStream(
                    url = cand.url,
                    extractorName = "${srvPrefix}${hostOf(cand.url)}",
                    referer = cand.referer,
                    explicitFormat = fmt,
                    extraHeaders = cand.headers,
                    preserveExactHeaders = cand.fromNetworkIntercept,
                    serverKey = cand.serverLabel
                )
            }
            mainSniff.subtitles.forEach { sub ->
                addSubtitle(sub.url, "en", sub.serverLabel.ifBlank { "Subtitle" }, sub.headers)
            }

            // Feed ALL WebView-discovered server iframes into CloudStream extractors in parallel!
            val newWebViewEmbeds = mainSniff.iframeCandidates
                .filter { !UniversalAdBlocker.isAdOrTrackerUrl(it.url) && !it.url.equals(normalizedTarget, true) }
                .map { Triple(it.url, it.pageUrl.ifBlank { mainSniff.finalUrl.ifBlank { normalizedTarget } }, it.serverLabel) }

            if (newWebViewEmbeds.isNotEmpty()) {
                val leftForCs = (webViewDeadlineMs - System.currentTimeMillis()).coerceAtMost(2_600L)
                if (leftForCs >= 1_000L) {
                    runCloudStreamOnEmbeds(newWebViewEmbeds, leftForCs)
                }
            }

            // Sniff up to 6 UNRESOLVED server embed iframes directly inside Chromium so ALL servers load!
            val iframeTargets = (newWebViewEmbeds + externalEmbeds.toList())
                .distinctBy { it.first }
                .filter { (u, _, lbl) ->
                    !u.equals(normalizedTarget, true) &&
                        !UniversalAdBlocker.isAdOrTrackerUrl(u) &&
                        (lbl.isBlank() || lbl.lowercase() !in resolvedServerLabels)
                }
                .sortedByDescending { (u, _, _) ->
                    when {
                        u.contains("as-cdn", true) || u.contains("zephyrflick", true) || u.contains("kwik.", true) -> 120
                        looksLikeEmbedOrMirrorHost(u) -> 100
                        else -> 50
                    }
                }
                .take(6)

            // Fast path (KizaKu parity): once mainSniff already returned >= 2 real
            // streams, skip chasing extra CloudFront/ad iframes so we return fast
            // and never trip ContentRepository's hang watchdog.
            if (mainSniff.media.size < 2 && streams.size < 2) {
                for ((embedUrl, embedRef, srvLabel) in iframeTargets) {
                    val leftMs = webViewDeadlineMs - System.currentTimeMillis()
                    if (leftMs < 2_200L) break
                    val perEmbedBudget = minOf(leftMs - 150L, 4_200L)
                    val innerSniff = webViewSniffer.sniffMediaStreams(
                        targetUrl = embedUrl,
                        referer = embedRef,
                        customHeaders = site.customHeaders,
                        timeoutMs = perEmbedBudget,
                        maxStreams = 6,
                        cycleServers = false
                    )
                    innerSniff.media.forEach { cand ->
                        val prefix = srvLabel.ifBlank { cand.serverLabel }.takeIf { it.isNotBlank() }?.let { "$it · " }.orEmpty()
                        val fmt = when (cand.formatHint) {
                            "HLS" -> StreamFormat.HLS
                            "DASH" -> StreamFormat.DASH
                            "MP4" -> StreamFormat.MP4
                            else -> classifyFormat(cand.url).takeIf { it != StreamFormat.OTHER } ?: StreamFormat.HLS
                        }
                        addStream(
                            url = cand.url,
                            extractorName = "${prefix}${hostOf(cand.url)}",
                            referer = cand.referer,
                            explicitFormat = fmt,
                            extraHeaders = cand.headers,
                            preserveExactHeaders = cand.fromNetworkIntercept,
                            serverKey = srvLabel.ifBlank { cand.serverLabel }
                        )
                    }
                    innerSniff.subtitles.forEach { sub ->
                        addSubtitle(sub.url, "en", "Subtitle", sub.headers)
                    }
                    if (streams.size >= 2) break
                }
            }
        }

        // ---- PHASE 2B: DEDICATED INVISIBLE SITE-PLAYBACK EXTRACTION ENGINE ----
        // For any discovered embed server (MegaPlay/VidWish, AbyssPlayer/AbyssCDN, TurboVidHLS,
        // AnimeDekho dgt-player, Blakite Rumble, VidSrc, etc.) that has not yet yielded a direct
        // native stream, invoke UniversalSitePlaybackExtractor invisibly in the background so both
        // Phone and Android TV play 100% natively in ExoPlayer with ZERO visible browser UI.
        val extractorReserveMs = (hardDeadlineMs - System.currentTimeMillis() - 2_200L).coerceAtMost(9_500L)
        if (extractorReserveMs >= 2_500L) {
            val nonPlayerRegex = Regex(
                """(how-to-download|tgdirect|t\.me/|telegram\.|cuty\.io|cutty\.app|gplinks|ouo\.io|ouo\.press|shrinkme|droplink|adrinolinks|earn4link|shareus|modijiurl|xmlrpc\.php|/account|/login|/register|/dmca|/contact|download\s*apk|join\s*telegram)""",
                RegexOption.IGNORE_CASE
            )
            val unresolvedTargets = buildList {
                externalEmbeds
                    .filter { (embedUrl, _, rawLabel) ->
                        val lowerUrl = embedUrl.lowercase()
                        val lowerLbl = rawLabel.lowercase().trim()
                        val isDownloadOnly = lowerLbl.startsWith("↓") ||
                            lowerLbl == "download" ||
                            (lowerLbl.startsWith("download ") && !lowerLbl.contains("stream") && !lowerLbl.contains("play"))
                        val alreadyResolved = lowerLbl.isNotBlank() && lowerLbl in resolvedServerLabels
                        embedUrl.startsWith("http", true) &&
                            !UniversalAdBlocker.isAdOrTrackerUrl(embedUrl) &&
                            !nonPlayerRegex.containsMatchIn(lowerUrl) &&
                            !nonPlayerRegex.containsMatchIn(lowerLbl) &&
                            !isDownloadOnly &&
                            !alreadyResolved
                    }
                    .distinctBy { it.first }
                    .forEach { (embedUrl, embedRef, rawLabel) ->
                        add(SiteEmbedTarget(url = embedUrl, referer = embedRef, serverLabel = rawLabel))
                    }

                if (streams.isEmpty() || (sawUnresolvedServerUi && streams.size < 2)) {
                    if (none { it.url.equals(normalizedTarget, true) }) {
                        add(SiteEmbedTarget(url = normalizedTarget, referer = site.baseUrl, serverLabel = site.name))
                    }
                }
            }

            if (unresolvedTargets.isNotEmpty()) {
                val extractedStreams = sitePlaybackExtractor.extractPlayableStreamsForEmbeds(
                    site = site,
                    episodePageUrl = normalizedTarget,
                    discoveredEmbeds = unresolvedTargets,
                    subtitlesOut = subtitles,
                    timeoutMs = extractorReserveMs
                )
                extractedStreams.forEach { st ->
                    if (!UniversalAdBlocker.isAdOrTrackerUrl(st.url) && seenStreamUrls.add(st.url)) {
                        streams.add(st)
                    }
                }
            }
        }

        // ---- PHASE 3: ZERO-LOSS LIVE STREAM VERIFIER & 5-PROFILE HEADER AUTO-NEGOTIATOR ----
        val uniqueCandidates = streams
            .distinctBy { it.url }
            .sortedByDescending { it.qualityScore }
            .take(32)

        val verifyBudgetMs = (hardDeadlineMs - System.currentTimeMillis()).coerceIn(2_000L, 5_500L)
        val verifiedStreams = if (uniqueCandidates.isNotEmpty() && verifyBudgetMs >= 1_500L) {
            verifyAndNegotiateStreams(uniqueCandidates, verifyBudgetMs)
        } else {
            uniqueCandidates
        }

        val sorted = verifiedStreams
            .distinctBy { it.url }
            .sortedByDescending { it.qualityScore }
            .take(36)

        Logs.log("UniversalResolver", "resolve done: ${sorted.size} stream(s), ${subtitles.size} subtitle(s)")
        return ResolvedLinks(
            streams = sorted,
            subtitles = subtitles.distinctBy { it.url }
        )
    }

    /**
     * Zero-loss concurrent verifier: stores every completed probe result into a thread-safe map so
     * partial results are NEVER discarded if one slow candidate hits the outer timeout.
     */
    private suspend fun verifyAndNegotiateStreams(
        candidates: List<StreamSource>,
        budgetMs: Long
    ): List<StreamSource> {
        val probeClient = okHttpClient.newBuilder()
            .connectTimeout(2_800L, TimeUnit.MILLISECONDS)
            .readTimeout(3_400L, TimeUnit.MILLISECONDS)
            .callTimeout(4_200L, TimeUnit.MILLISECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()

        val completed = ConcurrentHashMap<String, SingleProbeResult>()
        val sem = Semaphore(10)

        withTimeoutOrNull(budgetMs) {
            coroutineScope {
                candidates.map { src ->
                    async {
                        sem.withPermit {
                            val res = probeStreamWithProfiles(probeClient, src)
                            completed[src.url] = res
                        }
                    }
                }.awaitAll()
            }
        }

        val outcomes = candidates.map { src ->
            completed[src.url] ?: SingleProbeResult(src, verified = false, hardDead = false)
        }
        val live = outcomes.filter { it.verified }.map { it.source }
        return if (live.isNotEmpty()) {
            live
        } else {
            // Non-destructive fallback: drop only confirmed 404/410/HTML/short-decoy URLs; keep soft-blocked fallbacks
            val soft = outcomes.filter { !it.hardDead }.map { it.source }
            if (soft.isNotEmpty()) soft else outcomes.map { it.source }
        }
    }

    private fun buildHeaderProfiles(src: StreamSource): List<Map<String, String>> {
        val ua = src.headers.entries.firstOrNull { it.key.equals("User-Agent", true) }?.value
            ?.takeIf { it.isNotBlank() } ?: DESKTOP_UA
        val ref = src.headers.entries.firstOrNull { it.key.equals("Referer", true) }?.value
            ?.takeIf { it.isNotBlank() } ?: src.referer?.takeIf { it.isNotBlank() }
        val refOrigin = ref?.let { runCatching { originOf(it) }.getOrNull() }
        val streamOrigin = runCatching { originOf(src.url) + "/" }.getOrNull()
        val lowerUrl = src.url.lowercase()
        val isCleanCdnFirst = lowerUrl.contains("r2.cloudflarestorage.com") ||
            lowerUrl.contains("cloudflarestorage.com") ||
            lowerUrl.contains("r2.dev") ||
            lowerUrl.contains("googleusercontent.com") ||
            lowerUrl.contains("pixeldrain.") ||
            lowerUrl.contains("buzzheavier.") ||
            lowerUrl.contains("workers.dev") ||
            lowerUrl.contains("amazonaws.com")

        val profiles = mutableListOf<Map<String, String>>()
        // For signed cloud storage CDNs (R2 / GoogleVideo / PixelDrain), clean UA-only succeeds on hop 1!
        if (isCleanCdnFirst) {
            profiles.add(linkedMapOf("User-Agent" to ua))
        }
        // Profile 1: Exact captured headers
        if (src.headers.isNotEmpty()) {
            if (profiles.none { it == src.headers }) profiles.add(src.headers)
        }
        // Profile 2: Referer + Origin + UA (required by CORS-strict HLS CDNs)
        if (!ref.isNullOrBlank() && !refOrigin.isNullOrBlank()) {
            val p2 = linkedMapOf("User-Agent" to ua, "Referer" to ref, "Origin" to refOrigin)
            if (profiles.none { it == p2 }) profiles.add(p2)
        }
        // Profile 3: Referer + UA only (strips Origin/Cookie)
        if (!ref.isNullOrBlank()) {
            val p3 = linkedMapOf("User-Agent" to ua, "Referer" to ref)
            if (profiles.none { it == p3 }) profiles.add(p3)
        }
        // Profile 4: Clean UA ONLY (no Referer, no Origin — unlocks R2/Bunny/PixelDrain/Fastly)
        val p4 = linkedMapOf("User-Agent" to ua)
        if (profiles.none { it == p4 }) profiles.add(p4)

        // Profile 5: Stream host's own origin as Referer + UA
        if (!streamOrigin.isNullOrBlank() && streamOrigin != ref) {
            val p5 = linkedMapOf("User-Agent" to ua, "Referer" to streamOrigin)
            if (profiles.none { it == p5 }) profiles.add(p5)
        }
        return profiles.take(5)
    }

    private fun probeStreamWithProfiles(
        probeClient: OkHttpClient,
        src: StreamSource
    ): SingleProbeResult {
        val profiles = buildHeaderProfiles(src)
        val isLikelyManifest = src.format == StreamFormat.HLS ||
            src.format == StreamFormat.DASH ||
            src.url.contains(".m3u8", true) ||
            src.url.contains("/hls/", true) ||
            src.url.contains("master.", true) ||
            src.url.contains("playlist", true) ||
            src.url.contains(".mpd", true)
        var sawHardDead = false

        var sawConfirmedDecoyOrGone = false
        for (profile in profiles) {
            val res = runSingleHeaderProbe(probeClient, src.url, profile, isLikelyManifest)
            if (res.alive) {
                val finalHeaders = res.winningHeaders ?: profile
                val detectedFmt = res.detectedFormat ?: src.format
                val detectedQuality = res.detectedQuality ?: src.qualityLabel
                val winningRef = finalHeaders.entries.firstOrNull { it.key.equals("Referer", true) }?.value
                val upgraded = src.copy(
                    format = detectedFmt,
                    qualityLabel = detectedQuality,
                    qualityScore = scoreStream(src.url, detectedQuality, detectedFmt) + 900,
                    headers = finalHeaders,
                    referer = winningRef
                )
                return SingleProbeResult(upgraded, verified = true, hardDead = false)
            }
            if (res.isHtmlOrGone) {
                sawHardDead = true
                if (res.confirmedDecoyOr404) sawConfirmedDecoyOrGone = true
            }
        }
        return SingleProbeResult(src, verified = false, hardDead = sawConfirmedDecoyOrGone || sawHardDead)
    }

    private fun runSingleHeaderProbe(
        probeClient: OkHttpClient,
        url: String,
        headers: Map<String, String>,
        isLikelyManifest: Boolean
    ): HeaderProbeOutcome {
        return runCatching {
            val reqBuilder = Request.Builder()
                .url(url)
                .header("Accept", "*/*")
            // CRITICAL FIX: NEVER send Range header on HLS/DASH manifests (causes 403/400/501 on many CDNs)
            if (!isLikelyManifest) {
                reqBuilder.header("Range", "bytes=0-8191")
            }
            headers.forEach { (k, v) ->
                if (k.isNotBlank() && v.isNotBlank() && !k.equals("Range", true) && !k.equals("Accept-Encoding", true)) {
                    reqBuilder.header(k, v)
                }
            }
            probeClient.newCall(reqBuilder.build()).execute().use { resp ->
                if (!isLikelyManifest && (resp.code == 416 || resp.code == 400 || resp.code == 405)) {
                    val plainBuilder = Request.Builder().url(url).header("Accept", "*/*")
                    headers.forEach { (k, v) ->
                        if (k.isNotBlank() && v.isNotBlank() && !k.equals("Range", true) && !k.equals("Accept-Encoding", true)) {
                            plainBuilder.header(k, v)
                        }
                    }
                    return@runCatching probeClient.newCall(plainBuilder.build()).execute().use { r2 ->
                        evaluateProbeResponse(probeClient, r2, headers)
                    }
                }
                evaluateProbeResponse(probeClient, resp, headers)
            }
        }.getOrDefault(HeaderProbeOutcome(alive = false, isHtmlOrGone = false))
    }

    private fun evaluateProbeResponse(
        probeClient: OkHttpClient,
        resp: okhttp3.Response,
        usedHeaders: Map<String, String>
    ): HeaderProbeOutcome {
        val code = resp.code
        if (code == 404 || code == 410) return HeaderProbeOutcome(alive = false, isHtmlOrGone = true, confirmedDecoyOr404 = true)
        if (code !in 200..299) return HeaderProbeOutcome(alive = false, isHtmlOrGone = code == 403, confirmedDecoyOr404 = false)

        val finalUrl = resp.request.url.toString()
        val ct = resp.header("Content-Type").orEmpty().lowercase()
        val peekBytes = runCatching {
            val source = resp.body?.source() ?: return@runCatching ByteArray(0)
            source.request(16384L)
            val avail = minOf(source.buffer.size, 16384L)
            if (avail > 0L) source.buffer.clone().readByteArray(avail) else ByteArray(0)
        }.getOrDefault(ByteArray(0))

        val headText = String(peekBytes, Charsets.UTF_8).trimStart('\uFEFF', ' ', '\t', '\r', '\n')
        val headLower = headText.lowercase()
        val totalLen = parseTotalContentLength(resp)

        // 1. Genuine HLS playlist (#EXTM3U) — deep-verify child variant playlist + first TS segment!
        if (headText.startsWith("#EXTM3U") || headText.take(256).contains("#EXTM3U") || ct.contains("mpegurl")) {
            val fullPlaylistText = if (peekBytes.size >= 16384) {
                runCatching { resp.body?.string().orEmpty() }.getOrDefault(headText)
            } else {
                headText
            }
            return verifyHlsChain(probeClient, finalUrl, fullPlaylistText, usedHeaders)
        }

        // 2. Genuine DASH manifest (<MPD)
        if (headText.contains("<MPD", ignoreCase = true) || ct.contains("dash+xml")) {
            return HeaderProbeOutcome(alive = true, detectedFormat = StreamFormat.DASH, winningHeaders = usedHeaders)
        }

        // 3. Reject HTML error pages / Cloudflare interstitials / JSON error payloads
        if (ct.contains("text/html") || headLower.startsWith("<!doctype") || headLower.startsWith("<html") ||
            (ct.contains("application/json") && (headLower.contains("\"error\"") || headLower.contains("\"status\":4")))
        ) {
            return HeaderProbeOutcome(alive = false, isHtmlOrGone = true, confirmedDecoyOr404 = true)
        }

        // 4. Genuine video/* or binary MP4/MKV/WebM/MPEG-TS stream (including PNG/GIF disguised TS)
        val looksLikeMp4Box = peekBytes.size >= 8 &&
            peekBytes[4] == 'f'.code.toByte() && peekBytes[5] == 't'.code.toByte() &&
            peekBytes[6] == 'y'.code.toByte() && peekBytes[7] == 'p'.code.toByte()
        val looksLikeEbml = peekBytes.size >= 4 &&
            peekBytes[0] == 0x1A.toByte() && peekBytes[1] == 0x45.toByte() &&
            peekBytes[2] == 0xDF.toByte() && peekBytes[3] == 0xA3.toByte()
        val looksLikeTs = hasVerifiedTsSync(peekBytes)

        if (ct.startsWith("video/") || looksLikeMp4Box || looksLikeEbml || looksLikeTs ||
            (code == 206 && !resp.header("Content-Range").isNullOrBlank()) ||
            (ct.contains("octet-stream") && peekBytes.size >= 256)
        ) {
            if (totalLen != null && totalLen in 1L until 850_000L) {
                return HeaderProbeOutcome(alive = false, isHtmlOrGone = true, confirmedDecoyOr404 = true)
            }
            val mp4Dur = parseMp4MvhdDurationSeconds(peekBytes)
            if (mp4Dur != null && mp4Dur > 0.5 && mp4Dur < 45.0) {
                return HeaderProbeOutcome(alive = false, isHtmlOrGone = true, confirmedDecoyOr404 = true)
            }
            return HeaderProbeOutcome(alive = true, detectedFormat = StreamFormat.MP4, winningHeaders = usedHeaders)
        }

        return HeaderProbeOutcome(alive = false, isHtmlOrGone = false)
    }

    private fun verifyHlsChain(
        probeClient: OkHttpClient,
        manifestUrl: String,
        manifestText: String,
        usedHeaders: Map<String, String>
    ): HeaderProbeOutcome {
        val masterQuality = parseHlsMasterMaxQuality(manifestText)
        val ua = usedHeaders.entries.firstOrNull { it.key.equals("User-Agent", true) }?.value ?: DESKTOP_UA
        val ref = usedHeaders.entries.firstOrNull { it.key.equals("Referer", true) }?.value

        val candidateProfiles = buildList {
            add(usedHeaders)
            if (!ref.isNullOrBlank()) add(linkedMapOf("User-Agent" to ua, "Referer" to ref))
            add(linkedMapOf("User-Agent" to ua))
            runCatching { originOf(manifestUrl) + "/" }.getOrNull()?.let { add(linkedMapOf("User-Agent" to ua, "Referer" to it)) }
        }.distinct()

        // If Master playlist, follow first child media playlist
        var mediaPlaylistUrl = manifestUrl
        var mediaPlaylistBody = manifestText
        if (manifestText.contains("#EXT-X-STREAM-INF", ignoreCase = true)) {
            val lines = manifestText.lines().map { it.trim() }
            var childRel: String? = null
            for (i in lines.indices) {
                if (lines[i].startsWith("#EXT-X-STREAM-INF", ignoreCase = true)) {
                    val next = lines.drop(i + 1).firstOrNull { it.isNotBlank() && !it.startsWith("#") }
                    if (!next.isNullOrBlank()) {
                        childRel = next
                        break
                    }
                }
            }
            val resolvedChild = childRel?.let { UniversalAdBlocker.resolveAbsoluteUrl(it, manifestUrl) }
            if (resolvedChild != null) {
                var childFetched = false
                for (prof in candidateProfiles) {
                    val childResp = fetchSmallText(probeClient, resolvedChild, prof) ?: continue
                    if (childResp.first in 200..299 && childResp.second.contains("#EXTM3U", ignoreCase = true)) {
                        mediaPlaylistUrl = resolvedChild
                        mediaPlaylistBody = childResp.second
                        childFetched = true
                        break
                    }
                }
                if (!childFetched) {
                    return HeaderProbeOutcome(alive = false, isHtmlOrGone = true, confirmedDecoyOr404 = true)
                }
            }
        }

        // Check total duration of media playlist (catches hidden < 45s decoys in child variants!)
        if (isShortHlsDecoy(mediaPlaylistBody)) {
            return HeaderProbeOutcome(alive = false, isHtmlOrGone = true, confirmedDecoyOr404 = true)
        }

        // Probe first media segment so ExoPlayer never hits 403/HTML Source error
        val firstSegRel = mediaPlaylistBody.lines()
            .map { it.trim() }
            .firstOrNull { it.isNotBlank() && !it.startsWith("#") }
        val firstSegUrl = firstSegRel?.let { UniversalAdBlocker.resolveAbsoluteUrl(it, mediaPlaylistUrl) }
        if (firstSegUrl != null) {
            for (prof in candidateProfiles) {
                if (probeFirstHlsSegment(probeClient, firstSegUrl, prof)) {
                    val bestHeaders = if (prof == usedHeaders) usedHeaders else prof
                    return HeaderProbeOutcome(
                        alive = true,
                        detectedFormat = StreamFormat.HLS,
                        detectedQuality = masterQuality,
                        winningHeaders = bestHeaders
                    )
                }
            }
            return HeaderProbeOutcome(alive = false, isHtmlOrGone = true, confirmedDecoyOr404 = false)
        }

        return HeaderProbeOutcome(
            alive = true,
            detectedFormat = StreamFormat.HLS,
            detectedQuality = masterQuality,
            winningHeaders = usedHeaders
        )
    }

    private fun fetchSmallText(
        client: OkHttpClient,
        url: String,
        headers: Map<String, String>
    ): Pair<Int, String>? = runCatching {
        val b = Request.Builder().url(url).header("Accept", "*/*")
        headers.forEach { (k, v) ->
            if (k.isNotBlank() && v.isNotBlank() && !k.equals("Range", true) && !k.equals("Accept-Encoding", true)) {
                b.header(k, v)
            }
        }
        client.newCall(b.build()).execute().use { r ->
            r.code to r.body?.string().orEmpty().take(128_000)
        }
    }.getOrNull()

    private fun probeFirstHlsSegment(
        client: OkHttpClient,
        segUrl: String,
        headers: Map<String, String>
    ): Boolean = runCatching {
        val b = Request.Builder().url(segUrl).header("Accept", "*/*").header("Range", "bytes=0-4095")
        headers.forEach { (k, v) ->
            if (k.isNotBlank() && v.isNotBlank() && !k.equals("Range", true) && !k.equals("Accept-Encoding", true)) {
                b.header(k, v)
            }
        }
        client.newCall(b.build()).execute().use { r ->
            if (r.code == 416 || r.code == 400) {
                val plain = Request.Builder().url(segUrl).header("Accept", "*/*")
                headers.forEach { (k, v) ->
                    if (k.isNotBlank() && v.isNotBlank() && !k.equals("Range", true)) plain.header(k, v)
                }
                return@runCatching client.newCall(plain.build()).execute().use { r2 ->
                    isValidSegmentPayload(r2)
                }
            }
            isValidSegmentPayload(r)
        }
    }.getOrDefault(false)

    private fun isValidSegmentPayload(resp: okhttp3.Response): Boolean {
        if (resp.code !in 200..299) return false
        val ct = resp.header("Content-Type").orEmpty().lowercase()
        if (ct.contains("text/html")) return false
        val bytes = runCatching {
            val s = resp.body?.source() ?: return@runCatching ByteArray(0)
            s.request(2048L)
            val avail = minOf(s.buffer.size, 2048L)
            if (avail > 0L) s.buffer.clone().readByteArray(avail) else ByteArray(0)
        }.getOrDefault(ByteArray(0))
        if (bytes.isEmpty()) return false
        val txt = String(bytes.copyOfRange(0, minOf(128, bytes.size)), Charsets.UTF_8).trimStart().lowercase()
        if (txt.startsWith("<!doctype") || txt.startsWith("<html")) return false
        return true
    }

    private fun hasVerifiedTsSync(buf: ByteArray): Boolean {
        val maxOff = minOf(1024, buf.size - 377)
        if (maxOff < 0) return false
        for (off in 0..maxOff) {
            if (buf[off] == 0x47.toByte() && buf[off + 188] == 0x47.toByte() && buf[off + 376] == 0x47.toByte()) {
                return true
            }
        }
        return false
    }

    private fun isTrackingOrPreviewStreamUrl(url: String, label: String): Boolean {
        val lower = url.lowercase()
        val lblLower = label.lowercase()
        if (Regex("""(jwpltx\.com/.*\.(?:gif|png|jpg|webp|vtt|json)|/v2/sites/.*/ping|ping\.gif|storyboard|thumbnails?\.vtt|preview\.m3u8)""", RegexOption.IGNORE_CASE).containsMatchIn(lower)) {
            return true
        }
        if (Regex("""(how[-_ ]to[-_ ]download|guide[-_ ]video|promo\.mp4|sample\.mp4|blocked\.mp4)""", RegexOption.IGNORE_CASE).containsMatchIn("$lower $lblLower")) {
            return true
        }
        return false
    }

    private fun parseHlsMasterMaxQuality(m3u8Head: String): String? {
        val heights = Regex("""RESOLUTION=\d+x(\d{3,4})""", RegexOption.IGNORE_CASE)
            .findAll(m3u8Head)
            .mapNotNull { it.groupValues[1].toIntOrNull() }
            .toList()
        val maxH = heights.maxOrNull() ?: return null
        return when {
            maxH >= 2000 -> "4K"
            maxH >= 1000 -> "1080p"
            maxH >= 700 -> "720p"
            maxH >= 450 -> "480p"
            else -> "${maxH}p"
        }
    }

    // =========================================================================
    //  DEDICATED HOST EXTRACTORS
    // =========================================================================

    private fun tryExtractKwikStream(rawHtml: String): List<String> {
        val out = mutableListOf<String>()
        val unpacked = UniversalAdBlocker.unpackPackerJs(rawHtml).joinToString("\n") + "\n" + rawHtml
        Regex("""https?://[^\s"'<>\\]+\.m3u8[^\s"'<>\\]*""", RegexOption.IGNORE_CASE)
            .findAll(unpacked)
            .forEach { out.add(it.value) }
        return out.distinct()
    }

    private suspend fun resolveModernAjaxEpisodeServers(
        site: UniversalScraperSite,
        origin: String,
        referer: String,
        episodeId: String
    ): List<Pair<String, String>> {
        val out = Collections.synchronizedList(mutableListOf<Pair<String, String>>())
        val endpoints = listOf(
            "${origin.trimEnd('/')}/ajax/v2/episode/servers?episodeId=$episodeId",
            "${origin.trimEnd('/')}/ajax/episode/servers?episodeId=$episodeId",
            "${origin.trimEnd('/')}/ajax/server/list/$episodeId",
            "${origin.trimEnd('/')}/ajax/episode/servers?id=$episodeId"
        )
        for (srvUrl in endpoints) {
            val resp = runCatching {
                fetchUrl(srvUrl, site.customHeaders + ("X-Requested-With" to "XMLHttpRequest"), referer = referer, timeoutMs = 4_000L)
            }.getOrNull() ?: continue
            if (resp.statusCode !in 200..399 || resp.body.length < 20) continue
            val html = if (resp.body.trim().startsWith("{")) {
                runCatching {
                    val obj = json.parseToJsonElement(resp.body) as? JsonObject
                    (obj?.get("html") as? JsonPrimitive)?.contentOrNull
                        ?: (obj?.get("result") as? JsonPrimitive)?.contentOrNull
                        ?: ""
                }.getOrDefault("")
            } else {
                resp.body
            }
            if (html.isBlank()) continue

            val frag = Jsoup.parseBodyFragment(html, origin)
            val serverItems = frag.select(".server-item[data-id], [data-link-id], [data-sv-id], [data-server-id], a[data-id], li[data-id], button[data-id]")
            val sem = Semaphore(6)
            coroutineScope {
                serverItems.take(12).map { srv ->
                    async {
                        sem.withPermit {
                            val sid = srv.attr("data-id")
                                .ifBlank { srv.attr("data-link-id") }
                                .ifBlank { srv.attr("data-sv-id") }
                                .ifBlank { srv.attr("data-server-id") }
                                .trim()
                            if (sid.isBlank()) return@withPermit
                            val baseLabel = cleanText(srv.text()).ifBlank { "Server" }
                            val typeHint = srv.attr("data-type").ifBlank {
                                srv.closest(".servers-sub, .servers-dub, .servers-raw, [data-type]")?.let { p ->
                                    val c = (p.className() + " " + p.attr("data-type")).lowercase()
                                    when {
                                        c.contains("dub") -> "DUB"
                                        c.contains("sub") -> "SUB"
                                        c.contains("raw") -> "RAW"
                                        else -> ""
                                    }
                                }.orEmpty()
                            }.uppercase()
                            val srvLabel = if (typeHint.isNotBlank() && !baseLabel.contains(typeHint, true)) {
                                "$baseLabel ($typeHint)"
                            } else {
                                baseLabel
                            }

                            val srcEndpoints = when {
                                srvUrl.contains("/v2/") -> listOf("${origin.trimEnd('/')}/ajax/v2/episode/sources?id=$sid")
                                srvUrl.contains("/server/list/") -> listOf(
                                    "${origin.trimEnd('/')}/ajax/server/$sid",
                                    "${origin.trimEnd('/')}/ajax/sources/$sid"
                                )
                                else -> listOf(
                                    "${origin.trimEnd('/')}/ajax/episode/sources?id=$sid",
                                    "${origin.trimEnd('/')}/ajax/sources/$sid"
                                )
                            }
                            for (srcEp in srcEndpoints) {
                                val found = runCatching {
                                    val srcResp = fetchUrl(srcEp, site.customHeaders + ("X-Requested-With" to "XMLHttpRequest"), referer = referer, timeoutMs = 3_600L)
                                    val directLink = extractEmbedUrlFromAjaxBody(srcResp.body, origin)
                                    if (!directLink.isNullOrBlank() && directLink.startsWith("http", true)) {
                                        out.add(directLink to srvLabel)
                                        true
                                    } else {
                                        false
                                    }
                                }.getOrDefault(false)
                                if (found) break
                            }
                        }
                    }
                }.awaitAll()
            }
            if (out.isNotEmpty()) break
        }
        return out.toList()
    }

    /**
     * FIXED FirePlayer / As-CDN / ZephyrFlick extractor:
     * - Sends `X-Requested-With: XMLHttpRequest` + embedding referer
     * - Properly parses boolean `"hls"` flag and returns accurate `StreamFormat.HLS` vs `StreamFormat.MP4`
     */
    private fun tryExtractFirePlayer(
        pageUrl: String,
        rawHtml: String,
        embedReferer: String,
        customHeaders: Map<String, String>
    ): List<FirePlayerResult> {
        val hash = Regex("""FirePlayer\(\s*['"]([a-fA-F0-9]{16,64})['"]""").find(rawHtml)?.groupValues?.getOrNull(1)
            ?: Regex("""/video/([a-fA-F0-9]{16,64})(?:[/?#]|$)""").find(pageUrl)?.groupValues?.getOrNull(1)
            ?: Regex("""player/index\.php\?data=([a-fA-F0-9]{16,64})""").find(rawHtml)?.groupValues?.getOrNull(1)
            ?: return emptyList()

        val origin = runCatching { originOf(pageUrl) }.getOrNull() ?: return emptyList()
        val apiUrl = "$origin/player/index.php?data=$hash&do=getVideo"
        val rParam = runCatching { originOf(embedReferer) }.getOrNull() ?: origin

        val resp = runCatching {
            postForm(
                url = apiUrl,
                fields = mapOf("hash" to hash, "r" to rParam),
                customHeaders = customHeaders + ("X-Requested-With" to "XMLHttpRequest") + ("Origin" to origin),
                referer = pageUrl,
                timeoutMs = 5_500L
            )
        }.getOrNull() ?: return emptyList()

        if (resp.statusCode !in 200..399 || resp.body.isBlank()) return emptyList()
        val out = mutableListOf<FirePlayerResult>()

        runCatching {
            val obj = json.parseToJsonElement(resp.body) as? JsonObject ?: return@runCatching
            val isHlsFlag = (obj["hls"] as? JsonPrimitive)?.booleanOrNull == true
            listOf("securedLink", "videoSource", "hls", "file", "url").forEach { key ->
                val prim = obj[key] as? JsonPrimitive ?: return@forEach
                if (!prim.isString) return@forEach
                val v = prim.contentOrNull?.replace("\\/", "/")?.trim() ?: return@forEach
                if (v.startsWith("http://", true) || v.startsWith("https://", true)) {
                    val fmt = when {
                        isHlsFlag || key == "hls" || v.contains(".m3u8", true) || v.contains("/hls/", true) || v.contains("master.", true) -> StreamFormat.HLS
                        v.contains(".mpd", true) -> StreamFormat.DASH
                        else -> StreamFormat.MP4
                    }
                    out.add(FirePlayerResult(url = v, qualityLabel = inferQuality(v) ?: "Auto", format = fmt))
                }
            }
        }
        return out.distinctBy { it.url }
    }

    private fun tryExtractDoodStream(
        pageUrl: String,
        rawHtml: String,
        customHeaders: Map<String, String>
    ): Pair<String, String>? {
        val md5Path = Regex("""(/pass_md5/[^'"]+)""").find(rawHtml)?.groupValues?.getOrNull(1) ?: return null
        val token = Regex("""\?token=([^&'"]+)""").find(rawHtml)?.groupValues?.getOrNull(1)
            ?: md5Path.substringAfterLast('/')
        val origin = runCatching { originOf(pageUrl) }.getOrNull() ?: return null
        val md5Url = "$origin$md5Path"
        val res = runCatching {
            fetchUrl(md5Url, customHeaders, referer = pageUrl, timeoutMs = 5_000L)
        }.getOrNull() ?: return null
        val baseStream = res.body.trim()
        if (!baseStream.startsWith("http", ignoreCase = true)) return null
        val chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789"
        val rand = (1..10).map { chars.random() }.joinToString("")
        val expiry = System.currentTimeMillis()
        return "$baseStream$rand?token=$token&expiry=$expiry" to "$origin/"
    }

    private fun tryExtractStreamTape(rawHtml: String): String? {
        val m = Regex("""document\.getElementById\(['"](?:robotlink|ideoolink)['"]\)\.innerHTML\s*=\s*['"]([^'"]+)['"]\s*\+\s*\(['"]([^'"]+)['"]\)\.substring\((\d+)\)""")
            .find(rawHtml) ?: return null
        val part1 = m.groupValues[1]
        val part2 = m.groupValues[2]
        val cut = m.groupValues[3].toIntOrNull() ?: 0
        if (cut >= part2.length) return null
        val combined = "$part1${part2.substring(cut)}"
        val full = when {
            combined.startsWith("//") -> "https:$combined"
            combined.startsWith("http", true) -> combined
            else -> "https://$combined"
        }
        return "$full&stream=1"
    }

    private fun tryExtractVoe(rawHtml: String): List<String> {
        val out = mutableListOf<String>()
        Regex("""['"]hls['"]\s*:\s*['"]([^'"]+)['"]""", RegexOption.IGNORE_CASE).findAll(rawHtml).forEach { m ->
            val v = m.groupValues[1].trim()
            if (v.startsWith("http", true)) out.add(v)
            else UniversalAdBlocker.tryDecodeBase64Url(v)?.let { out.add(it) }
        }
        Regex("""['"]mp4['"]\s*:\s*['"]([^'"]+)['"]""", RegexOption.IGNORE_CASE).findAll(rawHtml).forEach { m ->
            val v = m.groupValues[1].trim()
            if (v.startsWith("http", true)) out.add(v)
            else UniversalAdBlocker.tryDecodeBase64Url(v)?.let { out.add(it) }
        }
        return out.distinct()
    }

    private fun tryExtractOkRu(rawHtml: String): List<Pair<String, String>> {
        val out = mutableListOf<Pair<String, String>>()
        val unescaped = rawHtml.replace("&quot;", "\"").replace("\\u0026", "&").replace("\\/", "/")
        Regex("""\"name\"\s*:\s*\"(mobile|lowest|low|sd|hd|full|ultra)\"\s*,\s*\"url\"\s*:\s*\"(https?://[^\"]+)\"""")
            .findAll(unescaped)
            .forEach { m ->
                val q = when (m.groupValues[1].lowercase()) {
                    "ultra" -> "2160p"
                    "full" -> "1080p"
                    "hd" -> "720p"
                    "sd" -> "480p"
                    "low" -> "360p"
                    else -> "240p"
                }
                out.add(m.groupValues[2] to q)
            }
        return out.distinctBy { it.first }
    }

    private fun extractPixelDrainId(url: String): String? =
        Regex("""pixeldrain\.com/(?:u|file)/([A-Za-z0-9_-]{6,16})""", RegexOption.IGNORE_CASE)
            .find(url)?.groupValues?.getOrNull(1)

    private fun extractGoFileId(url: String): String? =
        Regex("""gofile\.io/d/([A-Za-z0-9_-]{4,16})""", RegexOption.IGNORE_CASE)
            .find(url)?.groupValues?.getOrNull(1)

    private fun extractGoFileStreams(contentId: String): List<Triple<String, String, String>> {
        return runCatching {
            val accResp = postForm("https://api.gofile.io/accounts", emptyMap(), timeoutMs = 4_500L)
            val accObj = json.parseToJsonElement(accResp.body) as? JsonObject
            val token = ((accObj?.get("data") as? JsonObject)?.get("token") as? JsonPrimitive)?.contentOrNull
                ?: return emptyList()
            val contentResp = fetchUrl(
                "https://api.gofile.io/contents/$contentId?wt=4fd6sg89d7s6",
                customHeaders = mapOf("Authorization" to "Bearer $token"),
                timeoutMs = 5_000L
            )
            val root = json.parseToJsonElement(contentResp.body) as? JsonObject
            val data = root?.get("data") as? JsonObject
            val children = data?.get("children") as? JsonObject ?: return emptyList()
            val out = mutableListOf<Triple<String, String, String>>()
            children.values.forEach { child ->
                val obj = child as? JsonObject ?: return@forEach
                val link = (obj["link"] as? JsonPrimitive)?.contentOrNull ?: return@forEach
                val name = (obj["name"] as? JsonPrimitive)?.contentOrNull.orEmpty()
                if (link.startsWith("http", true)) {
                    out.add(Triple(link, inferQuality(name) ?: "HD", token))
                }
            }
            out
        }.getOrDefault(emptyList())
    }

    private fun extractDailymotionStreams(url: String): List<Pair<String, String>> {
        val vid = Regex("""(?:dailymotion\.com/(?:embed/)?video/|dai\.ly/)([A-Za-z0-9]+)""", RegexOption.IGNORE_CASE)
            .find(url)?.groupValues?.getOrNull(1) ?: return emptyList()
        return runCatching {
            val meta = fetchUrl("https://www.dailymotion.com/player/metadata/video/$vid", timeoutMs = 5_000L)
            val root = json.parseToJsonElement(meta.body) as? JsonObject ?: return emptyList()
            val qualities = root["qualities"] as? JsonObject ?: return emptyList()
            val out = mutableListOf<Pair<String, String>>()
            qualities.entries.forEach { (qKey, el) ->
                val arr = el as? JsonArray ?: return@forEach
                arr.forEach { item ->
                    val u = ((item as? JsonObject)?.get("url") as? JsonPrimitive)?.contentOrNull
                    if (!u.isNullOrBlank() && u.startsWith("http", true)) {
                        out.add(u to if (qKey.equals("auto", true)) "Auto" else "${qKey}p")
                    }
                }
            }
            out.distinctBy { it.first }
        }.getOrDefault(emptyList())
    }

    private fun extractVimeoStreams(url: String, referer: String): List<Triple<String, String, StreamFormat>> {
        val vid = Regex("""vimeo\.com/(?:video/)?(\d+)""").find(url)?.groupValues?.getOrNull(1) ?: return emptyList()
        return runCatching {
            val cfg = fetchUrl("https://player.vimeo.com/video/$vid/config", referer = referer, timeoutMs = 5_000L)
            val root = json.parseToJsonElement(cfg.body) as? JsonObject ?: return emptyList()
            val files = ((root["request"] as? JsonObject)?.get("files") as? JsonObject) ?: return emptyList()
            val out = mutableListOf<Triple<String, String, StreamFormat>>()
            val hlsCdns = (files["hls"] as? JsonObject)?.get("cdns") as? JsonObject
            hlsCdns?.values?.forEach { cdn ->
                val u = ((cdn as? JsonObject)?.get("url") as? JsonPrimitive)?.contentOrNull
                if (!u.isNullOrBlank()) out.add(Triple(u, "Auto", StreamFormat.HLS))
            }
            val prog = files["progressive"] as? JsonArray
            prog?.forEach { item ->
                val obj = item as? JsonObject ?: return@forEach
                val u = (obj["url"] as? JsonPrimitive)?.contentOrNull ?: return@forEach
                val q = (obj["quality"] as? JsonPrimitive)?.contentOrNull ?: "HD"
                out.add(Triple(u, q, StreamFormat.MP4))
            }
            out
        }.getOrDefault(emptyList())
    }

    private fun extractEmbedUrlFromAjaxBody(body: String, baseUrl: String): String? {
        val trimmed = body.trim()
        if (trimmed.isBlank() || trimmed == "0") return null
        if (trimmed.startsWith("{")) {
            runCatching {
                val obj = json.parseToJsonElement(trimmed) as? JsonObject ?: return@runCatching
                val raw = (obj["embed_url"] as? JsonPrimitive)?.contentOrNull
                    ?: (obj["link"] as? JsonPrimitive)?.contentOrNull
                    ?: (obj["url"] as? JsonPrimitive)?.contentOrNull
                    ?: ((obj["result"] as? JsonObject)?.get("url") as? JsonPrimitive)?.contentOrNull
                    ?: (obj["html"] as? JsonPrimitive)?.contentOrNull
                if (!raw.isNullOrBlank()) {
                    val cleaned = raw.replace("\\/", "/").trim()
                    if (cleaned.contains("<iframe", ignoreCase = true)) {
                        return Jsoup.parseBodyFragment(cleaned, baseUrl).selectFirst("iframe")
                            ?.let { it.attr("src").ifBlank { it.attr("data-src") } }
                            ?.let { UniversalAdBlocker.resolveAbsoluteUrl(it, baseUrl) }
                    }
                    return UniversalAdBlocker.resolveAbsoluteUrl(cleaned, baseUrl)
                }
            }
        }
        val doc = Jsoup.parseBodyFragment(trimmed, baseUrl)
        return doc.selectFirst("iframe")?.let { it.attr("src").ifBlank { it.attr("data-src") } }
            ?.let { UniversalAdBlocker.resolveAbsoluteUrl(it, baseUrl) }
    }

    // =========================================================================
    //  DIRECT STREAM SCANNING & HTTP HELPERS
    // =========================================================================

    private fun scanTextForDirectMediaUrls(
        rawText: String,
        providerId: String,
        providerName: String,
        extractorName: String,
        referer: String,
        userAgent: String
    ): ResolvedLinks {
        val streams = mutableListOf<StreamSource>()
        val subtitles = mutableListOf<SubtitleTrack>()
        val seen = HashSet<String>()

        val chunks = buildList {
            add(rawText)
            if (rawText.contains("\\x") || rawText.contains("\\u") || rawText.contains("fromCharCode")) {
                add(UniversalAdBlocker.decodeJsEscapes(rawText))
            }
            addAll(UniversalAdBlocker.unpackPackerJs(rawText))
            addAll(UniversalAdBlocker.extractBase64DecodedStrings(rawText))
        }

        val mediaRegex = Regex(
            """https?://[^\s"'<>\\`]+?(?:\.(?:m3u8|mp4|mkv|webm|mpd)|/master\.txt|/playlist\.txt|/index-v1-a1\.txt)(?:\?[^\s"'<>\\`]*)?""",
            RegexOption.IGNORE_CASE
        )
        val fileJsonRegex = Regex(
            """["']?(?:file|src|source|hls|hls2|hls3|hls4|videoSource|securedLink|streamUrl|stream_url|m3u8|mp4|url)["']?\s*[:=]\s*["'](https?://[^"']+)["']""",
            RegexOption.IGNORE_CASE
        )
        val subRegex = Regex(
            """https?://[^\s"'<>\\`]+?\.(?:vtt|srt|ass)(?:\?[^\s"'<>\\`]*)?""",
            RegexOption.IGNORE_CASE
        )

        val headers = LinkedHashMap<String, String>().apply {
            put("User-Agent", userAgent)
            if (referer.isNotBlank()) {
                put("Referer", referer)
                runCatching { put("Origin", originOf(referer)) }
            }
        }

        fun recordStream(url: String) {
            val clean = url.trim().replace("\\/", "/").replace("&amp;", "&")
            if (UniversalAdBlocker.isAdOrTrackerUrl(clean) || !seen.add(clean)) return
            val format = if (clean.contains(".txt", true) && (clean.contains("master", true) || clean.contains("index", true) || clean.contains("hls", true))) {
                StreamFormat.HLS
            } else {
                classifyFormat(clean)
            }
            val q = inferQuality(clean) ?: "Auto"
            streams.add(
                StreamSource(
                    id = sha1Short(clean),
                    providerId = providerId,
                    providerName = providerName,
                    extractorName = extractorName,
                    url = clean,
                    qualityLabel = q,
                    qualityScore = scoreStream(clean, q, format),
                    format = format,
                    headers = headers,
                    referer = referer
                )
            )
        }

        for (raw in chunks) {
            val chunk = raw.replace("\\/", "/")
            mediaRegex.findAll(chunk).forEach { m -> recordStream(m.value) }
            fileJsonRegex.findAll(chunk).forEach { m ->
                val url = m.groupValues[1]
                if (isDirectMediaUrl(url) ||
                    url.contains("m3u8", ignoreCase = true) ||
                    url.contains("/hls/", ignoreCase = true) ||
                    url.contains("/master", ignoreCase = true) ||
                    url.contains("mime=video", ignoreCase = true)
                ) {
                    recordStream(url)
                }
            }
            subRegex.findAll(chunk).forEach { m ->
                val url = m.value
                if (!UniversalAdBlocker.isAdOrTrackerUrl(url) && seen.add(url)) {
                    subtitles.add(SubtitleTrack(url = url, language = "en", label = "Subtitle", headers = headers))
                }
            }
        }
        return ResolvedLinks(streams = streams, subtitles = subtitles)
    }

    private fun fetchUrl(
        rawUrl: String,
        customHeaders: Map<String, String> = emptyMap(),
        referer: String? = null,
        timeoutMs: Long = 8_000L,
        preferDesktopUa: Boolean = false
    ): FetchedPage {
        val normalized = normalizeInputUrl(rawUrl)
        var page = executeGet(normalized, customHeaders, referer, timeoutMs, preferDesktopUa)
        if (!preferDesktopUa && customHeaders["User-Agent"].isNullOrBlank() &&
            (page.statusCode in listOf(403, 406, 429, 503) || page.body.length < 300)
        ) {
            runCatching {
                val desktopPage = executeGet(normalized, customHeaders, referer, timeoutMs, preferDesktopUa = true)
                if (desktopPage.statusCode in 200..399 && desktopPage.body.length > page.body.length) {
                    page = desktopPage
                }
            }
        }
        return page
    }

    private fun executeGet(
        url: String,
        customHeaders: Map<String, String>,
        referer: String?,
        timeoutMs: Long,
        preferDesktopUa: Boolean
    ): FetchedPage {
        val ua = customHeaders["User-Agent"]?.takeIf { it.isNotBlank() }
            ?: if (preferDesktopUa) DESKTOP_UA else MOBILE_UA

        val reqBuilder = Request.Builder()
            .url(url)
            .header("User-Agent", ua)
            .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,application/json;q=0.8,*/*;q=0.7")
            .header("Accept-Language", "en-US,en;q=0.9")

        if (!referer.isNullOrBlank()) {
            reqBuilder.header("Referer", referer)
        }
        attachWebViewCookiesIfMissing(url, customHeaders, reqBuilder)
        customHeaders.forEach { (k, v) ->
            if (k.isNotBlank() && v.isNotBlank()) reqBuilder.header(k, v)
        }

        val client = okHttpClient.newBuilder()
            .callTimeout(timeoutMs, TimeUnit.MILLISECONDS)
            .connectTimeout(minOf(timeoutMs, 5_000L), TimeUnit.MILLISECONDS)
            .readTimeout(timeoutMs, TimeUnit.MILLISECONDS)
            .build()

        client.newCall(reqBuilder.build()).execute().use { resp ->
            val contentType = resp.header("Content-Type").orEmpty()
            val isBinaryMedia = contentType.startsWith("video/", ignoreCase = true) ||
                contentType.startsWith("audio/", ignoreCase = true) ||
                contentType.contains("octet-stream", ignoreCase = true)
            val bodyStr = if (isBinaryMedia) "" else resp.body?.string().orEmpty()
            return FetchedPage(
                finalUrl = resp.request.url.toString(),
                statusCode = resp.code,
                contentType = contentType,
                body = bodyStr
            )
        }
    }

    private fun postForm(
        url: String,
        fields: Map<String, String>,
        customHeaders: Map<String, String> = emptyMap(),
        referer: String? = null,
        timeoutMs: Long = 6_000L
    ): FetchedPage {
        val formBuilder = FormBody.Builder()
        fields.forEach { (k, v) -> formBuilder.add(k, v) }

        val ua = customHeaders["User-Agent"]?.takeIf { it.isNotBlank() } ?: DESKTOP_UA
        val reqBuilder = Request.Builder()
            .url(url)
            .post(formBuilder.build())
            .header("User-Agent", ua)
            .header("Accept", "*/*")
            .header("Accept-Language", "en-US,en;q=0.9")

        if (!referer.isNullOrBlank()) reqBuilder.header("Referer", referer)
        attachWebViewCookiesIfMissing(url, customHeaders, reqBuilder)
        customHeaders.forEach { (k, v) ->
            if (k.isNotBlank() && v.isNotBlank()) reqBuilder.header(k, v)
        }

        val client = okHttpClient.newBuilder()
            .callTimeout(timeoutMs, TimeUnit.MILLISECONDS)
            .connectTimeout(minOf(timeoutMs, 5_000L), TimeUnit.MILLISECONDS)
            .readTimeout(timeoutMs, TimeUnit.MILLISECONDS)
            .build()

        client.newCall(reqBuilder.build()).execute().use { resp ->
            return FetchedPage(
                finalUrl = resp.request.url.toString(),
                statusCode = resp.code,
                contentType = resp.header("Content-Type").orEmpty(),
                body = resp.body?.string().orEmpty()
            )
        }
    }

    private fun attachWebViewCookiesIfMissing(
        url: String,
        customHeaders: Map<String, String>,
        reqBuilder: Request.Builder
    ) {
        if (customHeaders.keys.any { it.equals("Cookie", ignoreCase = true) }) return
        runCatching {
            val cookie = CookieManager.getInstance()?.getCookie(url)
            if (!cookie.isNullOrBlank()) {
                reqBuilder.header("Cookie", cookie)
            }
        }
    }

    private fun looksLikeChallengeOrEmptySpa(page: FetchedPage): Boolean {
        if (page.statusCode in listOf(403, 429, 503)) return true
        val lower = page.body.lowercase()
        if (lower.contains("just a moment...") ||
            lower.contains("checking your browser") ||
            lower.contains("cf-browser-verification") ||
            lower.contains("ddos-guard") ||
            lower.contains("turnstile")
        ) {
            return true
        }
        val strippedLen = lower.replace(Regex("<script[\\s\\S]*?</script>"), "")
            .replace(Regex("<style[\\s\\S]*?</style>"), "")
            .replace(Regex("<[^>]+>"), " ")
            .trim()
            .length
        return strippedLen < 220 && (lower.contains("id=\"root\"") || lower.contains("id=\"app\"") || lower.contains("id=\"__next\"") || lower.contains("id=\"__nuxt\""))
    }

    private fun isYouTubeHost(url: String): Boolean {
        val host = runCatching { URI(normalizeInputUrl(url)).host?.lowercase().orEmpty() }.getOrDefault("")
        return host == "youtu.be" || host == "youtube.com" || host.endsWith(".youtube.com")
    }

    private fun isDirectMediaUrl(url: String): Boolean {
        val lower = url.lowercase()
        if (Regex("""\.(?:m3u8|mp4|mkv|webm|mpd)(?:\?|$)""", RegexOption.IGNORE_CASE).containsMatchIn(lower)) {
            return true
        }
        if (lower.contains("r2.cloudflarestorage.com/") ||
            lower.contains("cloudflarestorage.com/") ||
            lower.contains("video-downloads.googleusercontent.com/") ||
            lower.contains("fsl-buckets") ||
            Regex("""pixeldrain\.(?:com|dev|net)/api/file/""", RegexOption.IGNORE_CASE).containsMatchIn(lower)
        ) {
            return true
        }
        if (lower.contains("response-content-disposition=") &&
            Regex("""(?:\.mkv|\.mp4|\.webm|%2emkv|%2emp4|%2ewebm)""", RegexOption.IGNORE_CASE).containsMatchIn(lower)
        ) {
            return true
        }
        return false
    }

    private fun looksLikeEmbedOrMirrorHost(url: String): Boolean {
        val lower = url.lowercase()
        return directStreamHostHints.any { lower.contains(it) } ||
            lower.contains("/embed") ||
            lower.contains("/player") ||
            lower.contains("/video/") ||
            lower.contains("trembed=") ||
            Regex("""[?&](?:id|r|o)=[a-z0-9+/=_%-]{24,}""").containsMatchIn(lower)
    }

    private fun cleanText(raw: String?): String =
        (raw ?: "").replace(Regex("\\s+"), " ").trim()

    private fun inferQuality(text: String): String? =
        Regex("""\b(2160p|4K|UHD|1080p|720p|480p|360p|HDRip|WEB-DL|WEBRip|BluRay|HEVC|10bit|Dual Audio|Hindi|Sub|Dub)\b""", RegexOption.IGNORE_CASE)
            .find(text)?.groupValues?.getOrNull(1)

    private fun classifyFormat(url: String): StreamFormat {
        val lower = url.lowercase()
        return when {
            lower.contains(".m3u8") || lower.contains("m3u8") || lower.contains("/hls/") -> StreamFormat.HLS
            lower.contains(".mpd") -> StreamFormat.DASH
            Regex("""\.(mp4|mkv|webm)(\?|$)""", RegexOption.IGNORE_CASE).containsMatchIn(lower) -> StreamFormat.MP4
            lower.contains("r2.cloudflarestorage.com/") ||
                lower.contains("cloudflarestorage.com/") ||
                lower.contains("video-downloads.googleusercontent.com/") ||
                lower.contains("fsl-buckets") ||
                lower.contains("response-content-disposition=") -> StreamFormat.MP4
            else -> StreamFormat.OTHER
        }
    }

    private fun scoreStream(url: String, label: String, format: StreamFormat): Int {
        var score = when (format) {
            StreamFormat.HLS -> 320
            StreamFormat.MP4 -> 300
            StreamFormat.DASH -> 270
            StreamFormat.OTHER -> 140
        }
        val combined = "$url $label".lowercase()
        score += when {
            combined.contains("2160") || combined.contains("4k") -> 90
            combined.contains("1080") -> 75
            combined.contains("720") -> 55
            combined.contains("480") -> 35
            combined.contains("360") -> 15
            else -> 20
        }
        if (combined.contains("r2.cloudflarestorage.com") ||
            combined.contains("googleusercontent.com") ||
            combined.contains("pixeldrain") ||
            combined.contains("r2.dev") ||
            combined.contains("workers.dev") ||
            combined.contains("owocdn")
        ) {
            score += 30
        }
        return score
    }

    private fun normalizeInputUrl(rawUrl: String): String {
        val t = rawUrl.trim()
        return if (t.startsWith("http://", true) || t.startsWith("https://", true)) t else "https://$t"
    }

    private fun originOf(rawUrl: String): String {
        val u = URI(normalizeInputUrl(rawUrl))
        return "${u.scheme}://${u.authority}"
    }

    private fun hostOf(rawUrl: String): String =
        runCatching { URI(normalizeInputUrl(rawUrl)).host.removePrefix("www.") }.getOrDefault("Stream")

    private fun sameHost(urlA: String, urlB: String): Boolean =
        hostOf(urlA).equals(hostOf(urlB), ignoreCase = true)

    private fun sha1Short(input: String): String {
        val digest = MessageDigest.getInstance("SHA-1").digest(input.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }.take(12)
    }

    private fun extractFirebaseEpisodeStreams(
        epJsonUrl: String,
        labelPrefix: String,
        customHeaders: Map<String, String>
    ): List<Pair<String, String>> {
        val resp = runCatching { fetchUrl(epJsonUrl, customHeaders, timeoutMs = 7_500L) }.getOrNull() ?: return emptyList()
        if (resp.statusCode !in 200..399) return emptyList()
        val parsed = runCatching { json.parseToJsonElement(resp.body) }.getOrNull() ?: return emptyList()
        val out = mutableListOf<Pair<String, String>>()
        fun walk(el: kotlinx.serialization.json.JsonElement, keyHint: String) {
            when (el) {
                is JsonPrimitive -> {
                    val v = el.contentOrNull?.trim().orEmpty()
                    if (v.startsWith("http://", true) || v.startsWith("https://", true)) {
                        val lbl = if (keyHint.isNotBlank()) "$labelPrefix · $keyHint" else labelPrefix
                        out.add(v to lbl)
                    }
                }
                is JsonObject -> el.entries.forEach { (k, v) -> walk(v, k) }
                is JsonArray -> el.forEachIndexed { i, v -> walk(v, "${keyHint.ifBlank { "Server" }} ${i + 1}") }
            }
        }
        walk(parsed, "")
        return out.distinctBy { it.first }
    }

    private fun extractBilibiliEpisodeStreams(
        epUrl: String,
        customHeaders: Map<String, String>
    ): List<Triple<String, String, StreamFormat>> {
        val epId = Regex("""/play/\d+/(\d+)""").find(epUrl)?.groupValues?.getOrNull(1) ?: return emptyList()
        val apiHeaders = customHeaders + mapOf(
            "Referer" to "https://www.bilibili.tv/",
            "Origin" to "https://www.bilibili.tv",
            "Accept" to "application/json, text/plain, */*"
        )
        val resp = runCatching {
            fetchUrl("https://api.bilibili.tv/intl/gateway/web/playurl?s_locale=en_US&platform=web&ep_id=$epId", apiHeaders, timeoutMs = 7_500L)
        }.getOrNull() ?: return emptyList()
        val playurl = ((runCatching { json.parseToJsonElement(resp.body) as? JsonObject }.getOrNull()
            ?.get("data") as? JsonObject)?.get("playurl") as? JsonObject) ?: return emptyList()
        val out = mutableListOf<Triple<String, String, StreamFormat>>()
        (playurl["video"] as? JsonArray)?.forEach { el ->
            val vObj = el as? JsonObject ?: return@forEach
            val res = vObj["video_resource"] as? JsonObject ?: return@forEach
            val u = (res["url"] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() } ?: return@forEach
            val desc = ((vObj["stream_info"] as? JsonObject)?.get("desc_words") as? JsonPrimitive)?.contentOrNull ?: "Bilibili"
            out.add(Triple(u, "Bilibili · $desc", classifyFormat(u)))
        }
        return out
    }

    private fun parseTotalContentLength(resp: okhttp3.Response): Long? {
        val contentRange = resp.header("Content-Range")
        if (!contentRange.isNullOrBlank()) {
            val slash = contentRange.substringAfterLast('/', "").trim().toLongOrNull()
            if (slash != null && slash > 0L) return slash
        }
        return resp.header("Content-Length")?.trim()?.toLongOrNull()?.takeIf { it > 0L }
    }

    private fun isShortHlsDecoy(m3u8Text: String): Boolean {
        if (!m3u8Text.contains("#EXTINF:", ignoreCase = true)) return false
        if (m3u8Text.contains("#EXT-X-STREAM-INF", ignoreCase = true)) return false
        val durations = Regex("""#EXTINF:\s*([0-9]+(?:\.[0-9]+)?)""")
            .findAll(m3u8Text)
            .mapNotNull { it.groupValues[1].toDoubleOrNull() }
            .toList()
        if (durations.isEmpty()) return false
        val total = durations.sum()
        val hasEndList = m3u8Text.contains("#EXT-X-ENDLIST", ignoreCase = true)
        return (hasEndList && total in 0.5..44.9) || (durations.size <= 3 && total in 0.5..18.0)
    }

    private fun parseMp4MvhdDurationSeconds(bytes: ByteArray): Double? {
        for (i in 0..(bytes.size - 28)) {
            if (bytes[i] == 'm'.code.toByte() && bytes[i + 1] == 'v'.code.toByte() &&
                bytes[i + 2] == 'h'.code.toByte() && bytes[i + 3] == 'd'.code.toByte()
            ) {
                if (i + 24 >= bytes.size) return null
                val version = bytes[i + 4].toInt() and 0xFF
                fun readU32(off: Int): Long =
                    ((bytes[off].toLong() and 0xFF) shl 24) or
                        ((bytes[off + 1].toLong() and 0xFF) shl 16) or
                        ((bytes[off + 2].toLong() and 0xFF) shl 8) or
                        (bytes[off + 3].toLong() and 0xFF)
                return if (version == 1 && i + 32 < bytes.size) {
                    val timescale = readU32(i + 24)
                    val durHigh = readU32(i + 28)
                    val durLow = readU32(i + 32)
                    val dur = (durHigh shl 32) or durLow
                    if (timescale > 0L) dur.toDouble() / timescale.toDouble() else null
                } else {
                    val timescale = readU32(i + 16)
                    val dur = readU32(i + 20)
                    if (timescale > 0L) dur.toDouble() / timescale.toDouble() else null
                }
            }
        }
        return null
    }

    private data class BlakiteResolved(val url: String, val label: String, val referer: String, val format: StreamFormat)

    private fun extractBlakitePlayerStreams(
        playerUrl: String,
        customHeaders: Map<String, String>
    ): List<BlakiteResolved> {
        val rid = Regex("""[?&]rid=([^&]+)""").find(playerUrl)?.groupValues?.getOrNull(1)
        val out = mutableListOf<BlakiteResolved>()
        if (!rid.isNullOrBlank()) {
            val rumbleUrl = "https://rumble.com/embedJS/u3/?ifr=0&dref=rumble.com&request=video&ver=2&v=$rid"
            val resp = runCatching {
                fetchUrl(rumbleUrl, customHeaders + mapOf("Referer" to "https://blakiteapi.xyz/", "Origin" to "https://blakiteapi.xyz"), timeoutMs = 7_500L)
            }.getOrNull()
            if (resp != null && resp.statusCode in 200..399 && resp.body.trim().startsWith("{")) {
                val uaObj = (runCatching { json.parseToJsonElement(resp.body) as? JsonObject }.getOrNull()?.get("ua") as? JsonObject)
                uaObj?.entries?.forEach { (fmtKey, qEl) ->
                    val qObj = qEl as? JsonObject ?: return@forEach
                    qObj.entries.forEach { (qKey, vEl) ->
                        val u = ((vEl as? JsonObject)?.get("url") as? JsonPrimitive)?.contentOrNull
                        if (!u.isNullOrBlank()) {
                            out.add(BlakiteResolved(u, "Blakite Rumble · ${fmtKey.uppercase()} ${qKey}p", "https://rumble.com/", classifyFormat(u)))
                        }
                    }
                }
            }
        }
        return out
    }

    // =========================================================================
    //  UNIVERSAL LIVE MIRROR-HUB RESOLVERS (4KHDHub / GadgetsWeb / HubCloud /
    //  GamerXYT / VCloud / HubDrive / HubCDN / GDFlix / BuzzHeavier / PixelDrain)
    // =========================================================================

    private data class HubDirectStream(
        val url: String,
        val label: String,
        val referer: String,
        val quality: String,
        val format: StreamFormat = StreamFormat.MP4,
        val headers: Map<String, String> = emptyMap()
    )

    private data class HubPageResolution(
        val directStreams: List<HubDirectStream> = emptyList(),
        val nextHops: List<Pair<String, String>> = emptyList()
    )

    private fun extractPixelDrainDirect(url: String): Pair<String, String>? {
        val m = Regex("""https?://(?:www\.)?(pixeldrain\.(?:com|dev|net))/(?:u|l|api/file)/([A-Za-z0-9_-]{6,})""", RegexOption.IGNORE_CASE)
            .find(url) ?: return null
        val host = m.groupValues[1].lowercase()
        val id = m.groupValues[2]
        return "https://$host/api/file/$id?download" to host
    }

    private fun resolveBuzzHeavierDirect(url: String, customHeaders: Map<String, String>): String? {
        val base = url.substringBefore('#').trimEnd('/')
        val dlEndpoint = if (base.endsWith("/download", true)) base else "$base/download"
        return runCatching {
            val noRedirectClient = okHttpClient.newBuilder()
                .followRedirects(false)
                .followSslRedirects(false)
                .connectTimeout(4_000L, TimeUnit.MILLISECONDS)
                .readTimeout(5_000L, TimeUnit.MILLISECONDS)
                .build()
            val req = Request.Builder()
                .url(dlEndpoint)
                .header("User-Agent", customHeaders["User-Agent"]?.takeIf { it.isNotBlank() } ?: DESKTOP_UA)
                .header("Referer", base)
                .header("HX-Current-URL", base)
                .header("HX-Request", "true")
                .build()
            noRedirectClient.newCall(req).execute().use { resp ->
                val hx = resp.header("hx-redirect") ?: resp.header("HX-Redirect") ?: resp.header("Location")
                if (!hx.isNullOrBlank()) {
                    UniversalAdBlocker.resolveAbsoluteUrl(hx, dlEndpoint)
                } else null
            }
        }.getOrNull()
    }

    private fun rot13Decode(input: String): String = buildString(input.length) {
        for (c in input) {
            append(
                when (c) {
                    in 'a'..'m', in 'A'..'M' -> (c.code + 13).toChar()
                    in 'n'..'z', in 'N'..'Z' -> (c.code - 13).toChar()
                    else -> c
                }
            )
        }
    }

    /**
     * Domain-agnostic multi-layer JS redirector decoder (4KHDHub / GreenMotors / GadgetsWeb /
     * CryptoInsights / TaazaBull / CarNewz / any rotated `?id=` redirector).
     *
     * Handles the live chain: `raw -> base64 -> base64 -> rot13 -> base64 -> JSON["o"] -> base64`
     * as well as single/double base64, ROT13-first, URL-encoded tokens, and `ck(...)`/`atob(...)`.
     * Crucially suppresses decoy `window.location.href` redirects (like `/homelander/`) whenever
     * an encoded payload already decoded to real hub URL(s).
     */
    private fun decodeGadgetsWebRedirects(rawBody: String, pageUrl: String): List<String> {
        val decodedUrls = LinkedHashSet<String>()
        val fallbackRedirects = LinkedHashSet<String>()

        fun peelToken(startToken: String) {
            val seenStates = HashSet<String>()
            val queue = ArrayDeque<Pair<String, Int>>()
            queue.add(startToken.trim() to 0)

            while (queue.isNotEmpty() && seenStates.size < 48) {
                val (state, step) = queue.removeFirst()
                val trimmed = state.trim()
                if (trimmed.length < 8 || !seenStates.add(trimmed)) continue

                if (trimmed.startsWith("http://", true) || trimmed.startsWith("https://", true)) {
                    val clean = trimmed.replace("\\/", "/")
                    if (!UniversalAdBlocker.isAdOrTrackerUrl(clean) && !sameHost(clean, pageUrl)) {
                        decodedUrls.add(clean)
                    } else if (!UniversalAdBlocker.isAdOrTrackerUrl(clean)) {
                        fallbackRedirects.add(clean)
                    }
                    continue
                }

                // JSON object like {"w":10,"l":"https://decoy","o":"aHR0cHM6Ly9odWJjbG91ZC5tb3Yv..."}
                if (trimmed.startsWith("{") && trimmed.endsWith("}")) {
                    runCatching {
                        val obj = json.parseToJsonElement(trimmed) as? JsonObject ?: return@runCatching
                        // Priority keys ("o" is the real target; "l" is usually the decoy landing page!)
                        listOf("o", "url", "link", "redirect", "target", "data", "file", "href").forEach { key ->
                            val rawVal = (obj[key] as? JsonPrimitive)?.contentOrNull?.trim()
                            if (!rawVal.isNullOrBlank()) {
                                if (rawVal.startsWith("http://", true) || rawVal.startsWith("https://", true)) {
                                    decodedUrls.add(rawVal.replace("\\/", "/"))
                                } else {
                                    queue.add(rawVal to (step + 1))
                                }
                            }
                        }
                    }
                    continue
                }

                // Inline URLs inside decoded JS/JSON snippets
                Regex("""https?://[^\s"'<>\\]+""").findAll(trimmed.replace("\\/", "/")).forEach { m ->
                    val u = m.value.trim()
                    if (!UniversalAdBlocker.isAdOrTrackerUrl(u) && looksLikeEmbedOrMirrorHost(u) && !sameHost(u, pageUrl)) {
                        decodedUrls.add(u)
                    }
                }

                if (step >= 5) continue

                // Layer peel A: Base64 decode
                UniversalAdBlocker.tryDecodeBase64Text(trimmed)?.let { b64 ->
                    if (b64 != trimmed) queue.add(b64 to (step + 1))
                    // Layer peel B: ROT13(Base64) -> Base64 (exact live 4KHDHub / greenmotors chain!)
                    val r13 = rot13Decode(b64)
                    if (r13 != b64) {
                        UniversalAdBlocker.tryDecodeBase64Text(r13)?.let { b64AfterRot ->
                            queue.add(b64AfterRot to (step + 2))
                        }
                    }
                }

                // Layer peel C: ROT13 directly -> Base64
                val directRot = rot13Decode(trimmed)
                if (directRot != trimmed) {
                    UniversalAdBlocker.tryDecodeBase64Text(directRot)?.let { b64Rot ->
                        queue.add(b64Rot to (step + 1))
                    }
                }
            }
        }

        // Pattern 1: s('o', 'TOKEN') or ck('_wp_http2', 'TOKEN')
        Regex("""\b(?:s|ck)\(\s*['"][^'"]{1,24}['"]\s*,\s*['"]([A-Za-z0-9+/=_%-]{20,})['"]""")
            .findAll(rawBody)
            .forEach { m -> peelToken(m.groupValues[1]) }

        // Pattern 2: atob('...') chains
        Regex("""atob\(\s*['"]([A-Za-z0-9+/=_%-]{20,})['"]\s*\)""")
            .findAll(rawBody)
            .forEach { m -> peelToken(m.groupValues[1]) }

        // Pattern 3: var reurl = "..." / window.location.href = "..." / ?r=BASE64
        // ONLY enqueue raw redirect targets if Pattern 1/2 did NOT already decode the real hub URL!
        Regex("""(?:reurl|redirectUrl|targetUrl|location\.href|location\.replace)\s*[=(]\s*['"]([^'"]{10,})['"]""", RegexOption.IGNORE_CASE)
            .findAll(rawBody)
            .forEach { m ->
                val raw = m.groupValues[1].trim()
                Regex("""[?&](?:r|o|url|link)=([A-Za-z0-9+/=_%-]{16,})""").find(raw)?.groupValues?.getOrNull(1)?.let { p ->
                    val dec = runCatching { URLDecoder.decode(p, "UTF-8") }.getOrDefault(p)
                    peelToken(dec)
                }
                val abs = UniversalAdBlocker.resolveAbsoluteUrl(raw, pageUrl)
                if (!abs.isNullOrBlank() && !UniversalAdBlocker.isAdOrTrackerUrl(abs) && !abs.equals(pageUrl, true)) {
                    if (!sameHost(abs, pageUrl) && looksLikeEmbedOrMirrorHost(abs)) {
                        decodedUrls.add(abs)
                    } else {
                        fallbackRedirects.add(abs)
                    }
                }
            }

        val primary = decodedUrls.filter { !it.equals(pageUrl, true) && !UniversalAdBlocker.isAdOrTrackerUrl(it) }
        if (primary.isNotEmpty()) return primary
        return fallbackRedirects.filter { !it.equals(pageUrl, true) && !UniversalAdBlocker.isAdOrTrackerUrl(it) }
    }

    /**
     * Live server resolver for HubCloud / VCloud / GamerXYT (`hubcloud.mov/drive/...` -> inline fetch
     * of `gamerxyt.com/hubcloud.php?...` -> FSLv2 R2 MKV, FSL R2 MKV, 10Gbps Google CDN, PixelServer, BuzzServer).
     */
    private fun resolveHubCloudPage(
        pageUrl: String,
        rawBody: String,
        labelPrefix: String,
        customHeaders: Map<String, String>
    ): HubPageResolution {
        val directs = mutableListOf<HubDirectStream>()
        val hops = mutableListOf<Pair<String, String>>()
        val doc = Jsoup.parse(rawBody, pageUrl)
        val fileHeading = cleanText(doc.selectFirst("div.card-header, h4, h5, title")?.text())
        val metaTag = buildQualityAndLangLabel("$labelPrefix $fileHeading")
        val quality = inferQuality("$labelPrefix $fileHeading") ?: "HD"

        fun parseServerButtonsFromDoc(targetDoc: org.jsoup.nodes.Document, sourceUrl: String, activeMeta: String, activeQuality: String) {
            val headingHere = cleanText(targetDoc.selectFirst("div.card-header, h4, h5, title")?.text())
            val effectiveMeta = buildQualityAndLangLabel("$activeMeta $headingHere").ifBlank { activeMeta }
            val effectiveQuality = inferQuality("$activeMeta $headingHere") ?: activeQuality

            targetDoc.select(
                "a.btn[href], div.card-body a[href], a[href*='fsl'], a[href*='pixeldrain'], a[href*='pixel.hubcloud'], a[href*='r2.cloudflarestorage.com'], a[href*='cloudflarestorage.com'], a[href*='r2.dev'], a[href*='workers.dev'], a[href*='buzzheavier'], a[href*='googleapis'], a[href*='googleusercontent']"
            ).forEach { a ->
                val rawHref = a.attr("href").trim()
                if (rawHref.isBlank() || rawHref.startsWith("#") || rawHref.startsWith("javascript:", true)) return@forEach
                val resolved = UniversalAdBlocker.resolveAbsoluteUrl(rawHref, sourceUrl) ?: return@forEach
                if (UniversalAdBlocker.isAdOrTrackerUrl(resolved) || resolved.equals(sourceUrl, true)) return@forEach

                val btnTxt = cleanText(a.text())
                val lowerTxt = btnTxt.lowercase()
                val lowerUrl = resolved.lowercase()

                if (lowerTxt.contains("telegram") || lowerTxt.contains("how to") || lowerTxt.contains("login") ||
                    lowerTxt.contains("join") || lowerTxt.contains("report")
                ) {
                    return@forEach
                }

                when {
                    extractPixelDrainDirect(resolved) != null -> {
                        val (pdUrl, pdHost) = extractPixelDrainDirect(resolved)!!
                        directs.add(
                            HubDirectStream(
                                url = pdUrl,
                                label = buildServerDisplayName("HubCloud PixelServer", effectiveMeta),
                                referer = "https://$pdHost/",
                                quality = effectiveQuality,
                                format = StreamFormat.MP4
                            )
                        )
                    }
                    lowerUrl.contains("hbplay.pages.dev") -> {
                        val b64Param = Regex("""[?&]u=([A-Za-z0-9+/=_%-]+)""").find(resolved)?.groupValues?.getOrNull(1)
                        val decodedDirect = b64Param?.let { p ->
                            UniversalAdBlocker.tryDecodeBase64Text(runCatching { URLDecoder.decode(p, "UTF-8") }.getOrDefault(p))
                                ?.trim()
                                ?.replace("\\/", "/")
                        }
                        if (!decodedDirect.isNullOrBlank() && decodedDirect.startsWith("http", true)) {
                            directs.add(
                                HubDirectStream(
                                    url = decodedDirect,
                                    label = buildServerDisplayName("HubCloud HBPlay", effectiveMeta),
                                    referer = "https://hbplay.pages.dev/",
                                    quality = effectiveQuality,
                                    format = classifyFormat(decodedDirect).takeIf { it != StreamFormat.OTHER } ?: StreamFormat.MP4
                                )
                            )
                        }
                    }
                    lowerUrl.contains("buzzheavier.com") || lowerUrl.contains("bzzhr.co") || lowerTxt.contains("buzz") -> {
                        val buzzDirect = resolveBuzzHeavierDirect(resolved, customHeaders)
                        if (!buzzDirect.isNullOrBlank()) {
                            directs.add(
                                HubDirectStream(
                                    url = buzzDirect,
                                    label = buildServerDisplayName("HubCloud BuzzServer", effectiveMeta),
                                    referer = resolved,
                                    quality = effectiveQuality,
                                    format = StreamFormat.MP4
                                )
                            )
                        } else {
                            hops.add(resolved to buildServerDisplayName("HubCloud BuzzServer", effectiveMeta))
                        }
                    }
                    lowerTxt.contains("10gbps") || lowerTxt.contains("fsl") || lowerTxt.contains("s3 server") ||
                        lowerTxt.contains("download file") || lowerTxt.contains("server") ||
                        lowerUrl.contains("r2.cloudflarestorage.com") || lowerUrl.contains("cloudflarestorage.com") ||
                        lowerUrl.contains("r2.dev") || lowerUrl.contains("workers.dev") ||
                        lowerUrl.contains("pixel.hubcloud") || lowerUrl.contains("fsl") ||
                        lowerUrl.contains("googleusercontent") || isDirectMediaUrl(resolved) -> {
                        val serverTag = when {
                            lowerTxt.contains("fslv2") -> "HubCloud FSLv2"
                            lowerTxt.contains("fsl") -> "HubCloud FSL"
                            lowerTxt.contains("10gbps") || lowerUrl.contains("pixel.hubcloud") -> "HubCloud 10Gbps"
                            lowerTxt.contains("s3") -> "HubCloud S3"
                            lowerTxt.contains("pixel") -> "HubCloud Pixel"
                            btnTxt.isNotBlank() -> "HubCloud · ${btnTxt.take(20)}"
                            else -> "HubCloud Direct"
                        }
                        // 10Gbps / pixel.hubcloud links chain 2-3 302 redirects -> ?link=https://video-downloads.googleusercontent.com/...
                        val finalDirect = if (!isDirectMediaUrl(resolved) && (lowerTxt.contains("10gbps") || lowerUrl.contains("pixel.hubcloud") || lowerUrl.contains("workers.dev"))) {
                            resolveRedirectChainTarget(resolved, sourceUrl, customHeaders, maxHops = 5) ?: resolved
                        } else {
                            resolved
                        }
                        if (isDirectMediaUrl(finalDirect) ||
                            finalDirect.contains("r2.cloudflarestorage.com", true) ||
                            finalDirect.contains("cloudflarestorage.com", true) ||
                            finalDirect.contains("googleusercontent.com", true) ||
                            finalDirect.contains("r2.dev", true) ||
                            finalDirect.contains("workers.dev", true)
                        ) {
                            directs.add(
                                HubDirectStream(
                                    url = finalDirect,
                                    label = buildServerDisplayName(serverTag, effectiveMeta),
                                    referer = sourceUrl,
                                    quality = inferQuality("$effectiveQuality $finalDirect") ?: effectiveQuality,
                                    format = classifyFormat(finalDirect).takeIf { it != StreamFormat.OTHER } ?: StreamFormat.MP4
                                )
                            )
                        } else if (!finalDirect.equals(sourceUrl, true)) {
                            hops.add(finalDirect to buildServerDisplayName(serverTag, effectiveMeta))
                        }
                    }
                    looksLikeEmbedOrMirrorHost(resolved) -> {
                        hops.add(resolved to buildServerDisplayName(btnTxt.ifBlank { hostOf(resolved) }, effectiveMeta))
                    }
                }
            }
        }

        // Step A: Parse any buttons already on this page (e.g. if we landed directly on hubcloud.php)
        parseServerButtonsFromDoc(doc, pageUrl, metaTag, quality)

        // Step B: On initial /drive/ or /video/ page, extract var url = '...' or a#download -> hubcloud.php
        // AND fetch hubcloud.php INLINE immediately so FSLv2 + FSL + 10Gbps resolve in a SINGLE wave!
        val jsNextUrl = Regex("""var\s+url\s*=\s*['"](https?://[^'"]+)['"]""", RegexOption.IGNORE_CASE)
            .find(rawBody)?.groupValues?.getOrNull(1)
            ?: doc.selectFirst("a#download[href], a.btn-primary[href*='hubcloud.php'], a[href*='gamerxyt.com'], a[href*='hubcloud.php']")
                ?.attr("href")
                ?.let { UniversalAdBlocker.resolveAbsoluteUrl(it, pageUrl) }

        if (!jsNextUrl.isNullOrBlank() && !jsNextUrl.equals(pageUrl, true) && !UniversalAdBlocker.isAdOrTrackerUrl(jsNextUrl)) {
            val beforeCount = directs.size
            val inlinePhp = runCatching {
                fetchUrl(jsNextUrl, customHeaders, referer = pageUrl, timeoutMs = 4_800L)
            }.getOrNull()
            if (inlinePhp != null && inlinePhp.statusCode in 200..399 && inlinePhp.body.length > 80) {
                val phpDoc = Jsoup.parse(inlinePhp.body, inlinePhp.finalUrl)
                parseServerButtonsFromDoc(phpDoc, inlinePhp.finalUrl, metaTag, quality)
            }
            if (directs.size == beforeCount) {
                hops.add(jsNextUrl to buildServerDisplayName(labelPrefix.ifBlank { "HubCloud" }, metaTag))
            }
        }

        return HubPageResolution(directStreams = directs, nextHops = hops)
    }

    private fun resolveHubDrivePage(
        pageUrl: String,
        rawBody: String,
        labelPrefix: String,
        customHeaders: Map<String, String>
    ): HubPageResolution {
        val directs = mutableListOf<HubDirectStream>()
        val hops = mutableListOf<Pair<String, String>>()
        val doc = Jsoup.parse(rawBody, pageUrl)
        val fileHeading = cleanText(doc.selectFirst("h4, h5, .card-header, title")?.text())
        val metaTag = buildQualityAndLangLabel("$labelPrefix $fileHeading")
        val quality = inferQuality("$labelPrefix $fileHeading") ?: "HD"

        // HubDrive AJAX direct download endpoint
        val mediaId = Regex("""/file/([A-Za-z0-9_-]+)""").find(pageUrl)?.groupValues?.getOrNull(1)
            ?: Regex("""["']id["']\s*:\s*["']?(\d+)["']?""").find(rawBody)?.groupValues?.getOrNull(1)
        if (!mediaId.isNullOrBlank()) {
            runCatching {
                val ajaxUrl = "${originOf(pageUrl).trimEnd('/')}/ajax.php?ajax=direct-download"
                val resp = postForm(
                    url = ajaxUrl,
                    fields = mapOf("id" to mediaId),
                    customHeaders = customHeaders + ("X-Requested-With" to "XMLHttpRequest"),
                    referer = pageUrl,
                    timeoutMs = 3_800L
                )
                if (resp.statusCode in 200..399 && resp.body.contains("http", true)) {
                    val obj = runCatching { json.parseToJsonElement(resp.body) as? JsonObject }.getOrNull()
                    val directUrl = (obj?.get("data") as? JsonPrimitive)?.contentOrNull
                        ?: ((obj?.get("data") as? JsonObject)?.get("gd") as? JsonPrimitive)?.contentOrNull
                        ?: Regex("""https?://[^\s"'<>\\]+""").find(resp.body)?.value
                    if (!directUrl.isNullOrBlank() && !UniversalAdBlocker.isAdOrTrackerUrl(directUrl)) {
                        val cleanDirect = directUrl.replace("\\/", "/")
                        if (isDirectMediaUrl(cleanDirect) ||
                            cleanDirect.contains("r2.cloudflarestorage.com", true) ||
                            cleanDirect.contains("googleusercontent.com", true) ||
                            cleanDirect.contains("workers.dev", true) ||
                            cleanDirect.contains("r2.dev", true)
                        ) {
                            directs.add(
                                HubDirectStream(
                                    url = cleanDirect,
                                    label = buildServerDisplayName("HubDrive Direct", metaTag),
                                    referer = pageUrl,
                                    quality = quality,
                                    format = StreamFormat.MP4
                                )
                            )
                        } else {
                            hops.add(cleanDirect to buildServerDisplayName("HubDrive", metaTag))
                        }
                    }
                }
            }
        }

        // HubDrive embeds a [HubCloud Server] button -> enqueue it for instant FSLv2/FSL/10Gbps resolution!
        doc.select("a#down[href], a.btn[href], a[href*='hubcloud'], a[href*='vcloud'], a[href*='gamerxyt'], a[href*='hubcdn'], a[href*='gdflix'], a[href*='pixeldrain'], a[href*='r2.cloudflarestorage.com'], a[href*='workers.dev'], a[href*='r2.dev']")
            .forEach { a ->
                val resolved = UniversalAdBlocker.resolveAbsoluteUrl(a.attr("href"), pageUrl) ?: return@forEach
                if (UniversalAdBlocker.isAdOrTrackerUrl(resolved) || resolved.equals(pageUrl, true)) return@forEach
                val btnTxt = cleanText(a.text())
                if (isDirectMediaUrl(resolved) || resolved.contains("workers.dev", true) || resolved.contains("r2.dev", true)) {
                    directs.add(HubDirectStream(resolved, buildServerDisplayName("HubDrive · ${btnTxt.ifBlank { "Direct" }}", metaTag), pageUrl, quality))
                } else if (looksLikeEmbedOrMirrorHost(resolved)) {
                    hops.add(resolved to buildServerDisplayName(btnTxt.ifBlank { "HubDrive" }, metaTag))
                }
            }

        return HubPageResolution(directStreams = directs, nextHops = hops)
    }

    private fun resolveHubCdnPage(
        pageUrl: String,
        rawBody: String,
        labelPrefix: String
    ): Pair<List<HubDirectStream>, List<Pair<String, String>>> {
        val directs = mutableListOf<HubDirectStream>()
        val hops = mutableListOf<Pair<String, String>>()
        val quality = inferQuality("$labelPrefix $pageUrl") ?: "HD"

        Regex("""[?&]r=([A-Za-z0-9+/=_%-]{16,})""").find(pageUrl)?.groupValues?.getOrNull(1)?.let { rawR ->
            val dec = runCatching { URLDecoder.decode(rawR, "UTF-8") }.getOrDefault(rawR)
            UniversalAdBlocker.tryDecodeBase64Url(dec)?.let { target ->
                if (isDirectMediaUrl(target) || target.contains("r2.dev", true) || target.contains("workers.dev", true)) {
                    directs.add(HubDirectStream(target, "$labelPrefix · HubCDN", pageUrl, quality))
                } else {
                    hops.add(target to "$labelPrefix · HubCDN")
                }
            }
        }
        Regex("""var\s+reurl\s*=\s*['"](https?://[^'"]+)['"]""", RegexOption.IGNORE_CASE)
            .find(rawBody)?.groupValues?.getOrNull(1)?.let { reurl ->
                if (isDirectMediaUrl(reurl) || reurl.contains("r2.dev", true) || reurl.contains("workers.dev", true)) {
                    directs.add(HubDirectStream(reurl, "$labelPrefix · HubCDN", pageUrl, quality))
                } else {
                    hops.add(reurl to "$labelPrefix · HubCDN")
                }
            }
        return directs to hops
    }

    private fun resolveGdFlixPage(
        pageUrl: String,
        rawBody: String,
        labelPrefix: String,
        customHeaders: Map<String, String>
    ): HubPageResolution {
        val directs = mutableListOf<HubDirectStream>()
        val hops = mutableListOf<Pair<String, String>>()
        val doc = Jsoup.parse(rawBody, pageUrl)
        val fileHeading = cleanText(doc.selectFirst("h4, h5, .card-header, li.list-group-item, title")?.text())
        val metaTag = buildQualityAndLangLabel("$labelPrefix $fileHeading")
        val quality = inferQuality("$labelPrefix $fileHeading") ?: "HD"

        doc.select("a.btn[href], a[href*='zfile'], a[href*='pixeldrain'], a[href*='workers.dev'], a[href*='r2.dev'], a[href*='r2.cloudflarestorage.com'], a[href*='fastdl'], a[href*='hubcloud']")
            .forEach { a ->
                val resolved = UniversalAdBlocker.resolveAbsoluteUrl(a.attr("href"), pageUrl) ?: return@forEach
                if (UniversalAdBlocker.isAdOrTrackerUrl(resolved) || resolved.equals(pageUrl, true)) return@forEach
                val txt = cleanText(a.text())
                val lower = txt.lowercase()
                when {
                    extractPixelDrainDirect(resolved) != null -> {
                        val (pdUrl, pdHost) = extractPixelDrainDirect(resolved)!!
                        directs.add(HubDirectStream(pdUrl, buildServerDisplayName("GDFlix PixelServer", metaTag), "https://$pdHost/", quality))
                    }
                    lower.contains("instant") || lower.contains("fast cloud") || lower.contains("resume") ||
                        lower.contains("direct") || resolved.contains("workers.dev", true) ||
                        resolved.contains("r2.dev", true) || resolved.contains("r2.cloudflarestorage.com", true) ||
                        isDirectMediaUrl(resolved) -> {
                        val finalUrl = if (!isDirectMediaUrl(resolved) && (lower.contains("instant") || lower.contains("fast"))) {
                            resolveRedirectChainTarget(resolved, pageUrl, customHeaders, maxHops = 5) ?: resolved
                        } else resolved
                        if (isDirectMediaUrl(finalUrl) || finalUrl.contains("workers.dev", true) || finalUrl.contains("r2.dev", true) || finalUrl.contains("googleusercontent", true)) {
                            directs.add(HubDirectStream(finalUrl, buildServerDisplayName("GDFlix · ${txt.take(18)}", metaTag), pageUrl, quality))
                        } else {
                            hops.add(finalUrl to buildServerDisplayName("GDFlix · ${txt.take(18)}", metaTag))
                        }
                    }
                    looksLikeEmbedOrMirrorHost(resolved) -> {
                        hops.add(resolved to buildServerDisplayName(txt.ifBlank { hostOf(resolved) }, metaTag))
                    }
                }
            }
        return HubPageResolution(directStreams = directs, nextHops = hops)
    }

    /**
     * Follows up to [maxHops] HTTP 30x redirects without downloading binary payloads AND unwraps
     * `?link=https://...` / `?url=https://...` query parameters (e.g. `pixel.hubcloud.mov` ->
     * `workers.dev` -> `cryptonewz.online/dl.php?link=https://video-downloads.googleusercontent.com/...`).
     */
    private fun resolveRedirectChainTarget(
        startUrl: String,
        referer: String,
        customHeaders: Map<String, String>,
        maxHops: Int = 5
    ): String? = runCatching {
        val noRedirectClient = okHttpClient.newBuilder()
            .followRedirects(false)
            .followSslRedirects(false)
            .connectTimeout(3_500L, TimeUnit.MILLISECONDS)
            .readTimeout(4_000L, TimeUnit.MILLISECONDS)
            .build()
        val ua = customHeaders["User-Agent"]?.takeIf { it.isNotBlank() } ?: DESKTOP_UA

        fun unwrapEmbeddedDirectLink(u: String): String? {
            val m = Regex("""[?&](?:link|url|file|src)=(https?%3A%2F%2F[^&]+|https?://[^&]+)""", RegexOption.IGNORE_CASE).find(u)
                ?: return null
            val raw = m.groupValues[1]
            val dec = runCatching { URLDecoder.decode(raw, "UTF-8") }.getOrDefault(raw).trim()
            return dec.takeIf { it.startsWith("http://", true) || it.startsWith("https://", true) }
        }

        var current = startUrl
        var currentRef = referer
        repeat(maxHops) {
            unwrapEmbeddedDirectLink(current)?.let { unwrapped ->
                if (isDirectMediaUrl(unwrapped) || unwrapped.contains("googleusercontent.com", true)) {
                    return@runCatching unwrapped
                }
                current = unwrapped
            }
            if (isDirectMediaUrl(current)) return@runCatching current

            val req = Request.Builder()
                .url(current)
                .header("User-Agent", ua)
                .header("Referer", currentRef)
                .build()
            noRedirectClient.newCall(req).execute().use { resp ->
                val loc = resp.header("Location")
                if (!loc.isNullOrBlank()) {
                    val next = UniversalAdBlocker.resolveAbsoluteUrl(loc, current) ?: return@runCatching current
                    unwrapEmbeddedDirectLink(next)?.let { unwrapped ->
                        if (isDirectMediaUrl(unwrapped) || unwrapped.contains("googleusercontent.com", true)) {
                            return@runCatching unwrapped
                        }
                    }
                    currentRef = current
                    current = next
                } else {
                    val ct = resp.header("Content-Type").orEmpty().lowercase()
                    if (ct.startsWith("video/") || ct.contains("octet-stream")) {
                        return@runCatching current
                    }
                    val bodySnippet = runCatching { resp.body?.string().orEmpty().take(12_000) }.getOrDefault("")
                    val embedded = Regex("""https?://[^\s"'<>\\]+(?:googleusercontent\.com|r2\.cloudflarestorage\.com|r2\.dev)[^\s"'<>\\]*""", RegexOption.IGNORE_CASE)
                        .find(bodySnippet)?.value?.replace("&amp;", "&")
                    return@runCatching embedded ?: current
                }
            }
        }
        current
    }.getOrNull()

    private fun buildQualityAndLangLabel(text: String): String {
        val parts = mutableListOf<String>()
        val q = Regex("""\b(2160p|4K|UHD|1440p|1080p|720p|480p|360p)\b""", RegexOption.IGNORE_CASE)
            .find(text)?.groupValues?.getOrNull(1)?.uppercase()
        if (!q.isNullOrBlank()) parts.add(if (q == "UHD") "4K" else q)
        val langs = listOf(
            "Dual Audio" to Regex("""dual[\s._-]*audio""", RegexOption.IGNORE_CASE),
            "Multi Audio" to Regex("""multi[\s._-]*audio""", RegexOption.IGNORE_CASE),
            "Hindi" to Regex("""\b(hindi|hin)\b""", RegexOption.IGNORE_CASE),
            "Bengali" to Regex("""\b(bengali|bangla)\b""", RegexOption.IGNORE_CASE),
            "English" to Regex("""\b(english|eng)\b""", RegexOption.IGNORE_CASE),
            "Tamil" to Regex("""\btamil\b""", RegexOption.IGNORE_CASE),
            "Telugu" to Regex("""\btelugu\b""", RegexOption.IGNORE_CASE),
            "Japanese" to Regex("""\b(japanese|jap|jpn)\b""", RegexOption.IGNORE_CASE),
            "DUB" to Regex("""\bdub\b""", RegexOption.IGNORE_CASE),
            "SUB" to Regex("""\bsub\b""", RegexOption.IGNORE_CASE)
        ).filter { (_, rx) -> rx.containsMatchIn(text) }.map { it.first }.take(2)
        parts.addAll(langs)
        return parts.joinToString(" · ")
    }

    private fun buildServerDisplayName(base: String, metaTag: String): String {
        val cleanBase = base.trim().take(28)
        if (metaTag.isBlank()) return cleanBase
        if (cleanBase.contains(metaTag, ignoreCase = true)) return cleanBase.take(48)
        return "$cleanBase · $metaTag".take(48)
    }

    /**
     * Strict content-identity slug matcher so fallback CTA scanning on a show/episode page
     * NEVER jumps to an unrelated trending/sidebar show (e.g. Naruto -> Solo Leveling).
     */
    private fun matchesTargetShowSlug(candidateUrl: String, originUrl: String): Boolean {
        val stopWords = setOf(
            "watch", "play", "stream", "online", "free", "hd", "episode", "ep", "season",
            "anime", "series", "movie", "movies", "tv", "show", "video", "sub", "dub",
            "english", "hindi", "dual", "audio", "the", "and", "of", "in", "to", "a"
        )
        fun extractSlugTokens(raw: String): Set<String> {
            val path = runCatching { URI(raw).path.orEmpty() }.getOrDefault(raw).lowercase()
            return path.split(Regex("[^a-z0-9]+"))
                .filter { it.length >= 3 && it !in stopWords && !it.all { ch -> ch.isDigit() } }
                .toSet()
        }
        val originTokens = extractSlugTokens(originUrl)
        if (originTokens.isEmpty()) return true
        val candTokens = extractSlugTokens(candidateUrl)
        if (candTokens.isEmpty()) return false
        val overlap = originTokens.intersect(candTokens).size
        return overlap >= 1 && (overlap.toFloat() / originTokens.size.toFloat()) >= 0.45f
    }
}

