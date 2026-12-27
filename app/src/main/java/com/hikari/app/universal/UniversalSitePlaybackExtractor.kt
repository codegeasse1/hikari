// SPDX-License-Identifier: GPL-3.0-or-later
package com.hikari.app.universal

import android.webkit.CookieManager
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
import kotlinx.serialization.json.contentOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.jsoup.Jsoup
import java.net.URI
import java.net.URLDecoder
import java.security.MessageDigest
import java.util.Collections
import java.util.concurrent.TimeUnit

data class SiteEmbedTarget(
    val url: String,
    val referer: String,
    val serverLabel: String = ""
)

/**
 * Dedicated invisible site-playback extraction engine for Hikari.
 *
 * Replaces any visible in-player browser UI with a background multi-strategy pipeline
 * that harvests genuine direct `.m3u8`, `.mpd`, `.mp4`, `.mkv`, and CDN streams + subtitles +
 * exact request headers (`User-Agent`, `Referer`, `Origin`, `Cookie`) for smooth native
 * hardware ExoPlayer playback on both Mobile phones and Android TV:
 *
 * 1. Direct API / Packed-JS / Base64 / JSON extractor pass (Blakite Rumble, MegaPlay/VidWish
 *    `getSources`, HBPlay `?u=` base64 unwrapper, TurboVidHLS/VidSrc, AnimixStream `.serverbar`,
 *    AnimeDekho `#dgt-player` / `data-vs`, JWPlayer/Artplayer/PlayerJS inline configs).
 * 2. Invisible Stealth Chromium Headless Extractor (`UniversalWebViewSniffer`) with iframe-host
 *    wrapping for top-locked embeds (`abyssplayer`, `abysscdn`, `turbovid`, `vidsrc`), tamper-safe
 *    native JS globals, real `MotionEvent` trusted taps, and multi-server button cycling.
 */
class UniversalSitePlaybackExtractor constructor(
    private val okHttpClient: OkHttpClient,
    private val json: Json,
    private val webViewSniffer: UniversalWebViewSniffer
) {
    companion object {
        private const val DESKTOP_UA =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/134.0.0.0 Safari/537.36"
        private const val MOBILE_UA =
            "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/134.0.0.0 Mobile Safari/537.36"

        private val NON_PLAYER_OR_DECOY_REGEX = Regex(
            """(big_buck_bunny|gtv-videos-bucket|how-to-download|save-player-old|guide[-_ ]video|promo\.mp4|sample\.mp4|blocked\.mp4|tgdirect|t\.me/|telegram\.|cuty\.io|cutty\.app|gplinks|ouo\.io|ouo\.press|shrinkme|droplink|adrinolinks|earn4link|shareus|modijiurl|xmlrpc\.php|/account|/login|/register|/dmca|/contact|download\s*apk|join\s*telegram)""",
            RegexOption.IGNORE_CASE
        )

        private val MEDIA_URL_REGEX = Regex(
            """https?://[^\s"'<>\\`]+?(?:\.(?:m3u8|mp4|mkv|webm|mpd)|/master\.txt|/playlist\.txt|/index-v1-a1\.txt|r2\.cloudflarestorage\.com/[^\s"'<>\\`]+|video-downloads\.googleusercontent\.com/[^\s"'<>\\`]+)(?:\?[^\s"'<>\\`]*)?""",
            RegexOption.IGNORE_CASE
        )

        private val SUBTITLE_URL_REGEX = Regex(
            """https?://[^\s"'<>\\`]+?\.(?:vtt|srt|ass)(?:\?[^\s"'<>\\`]*)?""",
            RegexOption.IGNORE_CASE
        )
    }

    /**
     * Standalone convenience entry point: extracts native playable streams + subtitles directly
     * from any scraped watch/episode page URL invisibly in the background.
     */
    suspend fun extractDirectStreamsFromPage(
        site: UniversalScraperSite,
        pageUrl: String,
        timeoutMs: Long = 18_000L
    ): ResolvedLinks {
        val subs = Collections.synchronizedList(mutableListOf<SubtitleTrack>())
        val extracted = extractPlayableStreamsForEmbeds(
            site = site,
            episodePageUrl = pageUrl,
            discoveredEmbeds = listOf(SiteEmbedTarget(url = pageUrl, referer = site.baseUrl, serverLabel = site.name)),
            subtitlesOut = subs,
            timeoutMs = timeoutMs
        )
        return ResolvedLinks(
            streams = extracted.distinctBy { it.url }.sortedByDescending { it.qualityScore },
            subtitles = subs.distinctBy { it.url }
        )
    }

    /**
     * Invisibly resolves unresolved embed players, JS/WASM-protected video hosts, and multi-server
     * wrappers into direct native ExoPlayer streams (`HLS`, `DASH`, `MP4`, `OTHER`).
     */
    suspend fun extractPlayableStreamsForEmbeds(
        site: UniversalScraperSite,
        episodePageUrl: String,
        discoveredEmbeds: List<SiteEmbedTarget>,
        subtitlesOut: MutableList<SubtitleTrack>,
        timeoutMs: Long = 16_000L
    ): List<StreamSource> {
        // No artificial time limit on universal scraping stream extraction
        // (24h ceiling avoids Long overflow on percentage math; cancels on exit).
        val safeBudgetMs = 86_400_000L
        val deadlineMs = System.currentTimeMillis() + safeBudgetMs

        val outStreams = Collections.synchronizedList(mutableListOf<StreamSource>())
        val seenStreamUrls = Collections.synchronizedSet(HashSet<String>())
        val seenSubUrls = Collections.synchronizedSet(HashSet(subtitlesOut.map { it.url }))
        val resolvedLabels = Collections.synchronizedSet(HashSet<String>())
        val extraHeadlessQueue = Collections.synchronizedList(mutableListOf<SiteEmbedTarget>())

        fun recordStream(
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
            if (!clean.startsWith("http://", true) && !clean.startsWith("https://", true)) return
            if (UniversalAdBlocker.isAdOrTrackerUrl(clean)) return
            if (NON_PLAYER_OR_DECOY_REGEX.containsMatchIn("$clean $extractorName")) return
            if (!seenStreamUrls.add(clean)) return

            val format = explicitFormat ?: classifyFormat(clean)
            val quality = qualityHint?.takeIf { it.isNotBlank() && !it.startsWith("http", true) }
                ?: inferQuality(clean)
                ?: "Auto"

            val headers = LinkedHashMap<String, String>()
            if (preserveExactHeaders && extraHeaders.isNotEmpty()) {
                headers.putAll(extraHeaders)
                if (headers.keys.none { it.equals("User-Agent", true) }) {
                    headers["User-Agent"] = site.customHeaders["User-Agent"]?.takeIf { it.isNotBlank() } ?: DESKTOP_UA
                }
            } else {
                headers["User-Agent"] = site.customHeaders["User-Agent"]?.takeIf { it.isNotBlank() } ?: DESKTOP_UA
                if (referer.isNotBlank()) headers["Referer"] = referer
                headers.putAll(extraHeaders)
            }

            if (serverKey.isNotBlank()) resolvedLabels.add(serverKey.lowercase())
            outStreams.add(
                StreamSource(
                    id = sha1Short("extracted|$clean|$extractorName"),
                    providerId = site.id,
                    providerName = site.name,
                    extractorName = cleanLabel(extractorName).ifBlank { hostOf(clean) }.take(48),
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

        fun recordSubtitle(url: String, label: String = "Subtitle", headers: Map<String, String> = emptyMap()) {
            val clean = url.trim().replace("\\/", "/").replace("&amp;", "&")
            if (!clean.startsWith("http://", true) && !clean.startsWith("https://", true)) return
            if (UniversalAdBlocker.isAdOrTrackerUrl(clean)) return
            if (seenSubUrls.add(clean)) {
                subtitlesOut.add(SubtitleTrack(url = clean, language = "en", label = label, headers = headers))
            }
        }

        val candidates = discoveredEmbeds
            .filter { target ->
                target.url.startsWith("http", true) &&
                    !UniversalAdBlocker.isAdOrTrackerUrl(target.url) &&
                    !NON_PLAYER_OR_DECOY_REGEX.containsMatchIn("${target.url} ${target.serverLabel}")
            }
            .distinctBy { it.url }
            .sortedByDescending { priorityScore(it.url) }
            .take(10)

        if (candidates.isEmpty()) return emptyList()

        // ---- STAGE 1: Fast Parallel HTTP / JS / API Unpackers ----
        val httpBudgetMs = minOf(safeBudgetMs * 40 / 100, 6_000L)
        val sem = Semaphore(6)
        withTimeoutOrNull(httpBudgetMs) {
            coroutineScope {
                candidates.map { target ->
                    async {
                        sem.withPermit {
                            val label = cleanLabel(target.serverLabel).ifBlank { hostOf(target.url) }
                            val lower = target.url.lowercase()

                            // 1A. hbplay.pages.dev/?u=BASE64 or direct ?link= / ?file= CDN unwrappers
                            unwrapBase64CdnParam(target.url)?.let { directCdn ->
                                recordStream(
                                    url = directCdn,
                                    extractorName = "$label · CDN Direct",
                                    referer = target.url,
                                    serverKey = label
                                )
                                return@withPermit
                            }

                            // 1B. Blakite Rumble API (p1.php?rid=...)
                            if (lower.contains("blakiteapi.xyz/player/", true)) {
                                extractBlakiteRumbleDirect(target.url, site.customHeaders).forEach { (u, lbl, ref, fmt) ->
                                    recordStream(u, lbl, ref, explicitFormat = fmt, serverKey = label)
                                }
                            }

                            // Fetch embed/page body for fast JS/API inspection
                            val fetched = runCatching {
                                fetchText(target.url, site.customHeaders, target.referer, timeoutMs = 4_000L)
                            }.getOrNull() ?: run {
                                extraHeadlessQueue.add(target)
                                return@withPermit
                            }

                            if (fetched.statusCode !in 200..399 || fetched.body.length < 40) {
                                extraHeadlessQueue.add(target)
                                return@withPermit
                            }

                            val beforeCount = outStreams.size
                            val finalUrl = fetched.finalUrl

                            // 1C. MegaPlay / VidWish /stream/getSources?id=...
                            if ((finalUrl.contains("megaplay.buzz", true) || finalUrl.contains("vidwish.live", true)) &&
                                fetched.body.contains("data-id=", true)
                            ) {
                                val fid = Regex("""data-id\s*=\s*['"](\d+)['"]""").find(fetched.body)?.groupValues?.getOrNull(1)
                                if (!fid.isNullOrBlank()) {
                                    val embOrigin = originOf(finalUrl)
                                    val srcJson = runCatching {
                                        fetchText(
                                            "$embOrigin/stream/getSources?id=$fid",
                                            site.customHeaders + ("X-Requested-With" to "XMLHttpRequest"),
                                            referer = finalUrl,
                                            timeoutMs = 3_500L
                                        )
                                    }.getOrNull()
                                    if (srcJson != null && srcJson.statusCode in 200..399 && srcJson.body.trim().startsWith("{")) {
                                        val root = runCatching { json.parseToJsonElement(srcJson.body) as? JsonObject }.getOrNull()
                                        (root?.get("tracks") as? JsonArray)?.forEach { trEl ->
                                            val tr = trEl as? JsonObject ?: return@forEach
                                            val f = (tr["file"] as? JsonPrimitive)?.contentOrNull ?: return@forEach
                                            val l = (tr["label"] as? JsonPrimitive)?.contentOrNull ?: "Subtitle"
                                            if (f.endsWith(".vtt", true) || f.endsWith(".srt", true)) recordSubtitle(f, l)
                                        }
                                        val directFile = ((root?.get("sources") as? JsonObject)?.get("file") as? JsonPrimitive)?.contentOrNull
                                            ?: ((root?.get("sources") as? JsonArray)?.firstOrNull() as? JsonObject)
                                                ?.get("file")?.let { (it as? JsonPrimitive)?.contentOrNull }
                                        if (!directFile.isNullOrBlank() && directFile.startsWith("http", true)) {
                                            recordStream(
                                                url = directFile,
                                                extractorName = "$label · ${hostOf(finalUrl)}",
                                                referer = finalUrl,
                                                extraHeaders = mapOf("Origin" to embOrigin),
                                                serverKey = label
                                            )
                                        }
                                    }
                                }
                            }

                            // 1D. Scan unpacked JS / base64 / JSON configs for direct media & subtitle URLs
                            scanUnpackedAndBase64(fetched.body).forEach { chunk ->
                                val cleaned = chunk.replace("\\/", "/")
                                MEDIA_URL_REGEX.findAll(cleaned).forEach { m ->
                                    recordStream(
                                        url = m.value,
                                        extractorName = "$label · ${hostOf(m.value)}",
                                        referer = finalUrl,
                                        extraHeaders = mapOf("Origin" to originOf(finalUrl)),
                                        serverKey = label
                                    )
                                }
                                SUBTITLE_URL_REGEX.findAll(cleaned).forEach { m ->
                                    recordSubtitle(m.value, "Subtitle", mapOf("Referer" to finalUrl))
                                }
                            }

                            // 1E. Discover AnimixStream .serverbar links or nested player iframes
                            val doc = Jsoup.parse(fetched.body, finalUrl)
                            doc.select(".serverbar [data-url], .serverbar [data-link], iframe[src], iframe[data-src]").forEach { el ->
                                val nested = el.attr("data-url")
                                    .ifBlank { el.attr("src") }
                                    .ifBlank { el.attr("data-src") }
                                    .trim()
                                if (nested.startsWith("http", true) || nested.startsWith("//")) {
                                    val absNested = UniversalAdBlocker.resolveAbsoluteUrl(nested, finalUrl) ?: return@forEach
                                    if (!absNested.equals(finalUrl, true) && !UniversalAdBlocker.isAdOrTrackerUrl(absNested)) {
                                        val nestedLbl = cleanLabel(el.text()).ifBlank { label }
                                        extraHeadlessQueue.add(SiteEmbedTarget(absNested, finalUrl, nestedLbl))
                                    }
                                }
                            }

                            if (outStreams.size == beforeCount) {
                                extraHeadlessQueue.add(SiteEmbedTarget(finalUrl, target.referer, label))
                            }
                        }
                    }
                }.awaitAll()
            }
        }

        // ---- STAGE 2: Invisible Stealth Headless Chromium Extraction (iframe wrap + MotionEvent taps) ----
        val headlessLeftMs = deadlineMs - System.currentTimeMillis()
        if (webViewSniffer.isWebViewAvailable() && headlessLeftMs >= 2_500L) {
            val headlessTargets = (extraHeadlessQueue + candidates)
                .distinctBy { it.url }
                .filter { t ->
                    val key = cleanLabel(t.serverLabel).lowercase()
                    !NON_PLAYER_OR_DECOY_REGEX.containsMatchIn("${t.url} ${t.serverLabel}") &&
                        (key.isBlank() || key !in resolvedLabels || outStreams.size < 2)
                }
                .sortedByDescending { priorityScore(it.url) }
                .take(4)

            for (target in headlessTargets) {
                val left = deadlineMs - System.currentTimeMillis()
                if (left < 2_200L) break
                val perEmbedTimeout = minOf(left - 150L, 4_500L)
                val useDesktop = target.url.contains("abyss", true) ||
                    target.url.contains("turbovid", true) ||
                    target.url.contains("vidsrc", true) ||
                    target.url.contains("megaplay", true) ||
                    target.url.contains("vidwish", true)

                val sniffed = webViewSniffer.sniffMediaStreams(
                    targetUrl = target.url,
                    referer = target.referer.ifBlank { episodePageUrl },
                    customHeaders = site.customHeaders,
                    timeoutMs = perEmbedTimeout,
                    maxStreams = 8,
                    cycleServers = target.url.equals(episodePageUrl, true) || target.url.contains("animedekho", true) || target.url.contains("animixstream", true),
                    maxServersToTry = 8,
                    preferDesktopUa = useDesktop,
                    wrapInIframeIfLocked = true
                )

                val baseLbl = cleanLabel(target.serverLabel)
                sniffed.media.forEach { cand ->
                    val srvTag = baseLbl.ifBlank { cleanLabel(cand.serverLabel) }
                    val prefix = srvTag.takeIf { it.isNotBlank() }?.let { "$it · " }.orEmpty()
                    val fmt = when (cand.formatHint) {
                        "HLS" -> StreamFormat.HLS
                        "DASH" -> StreamFormat.DASH
                        "MP4" -> StreamFormat.MP4
                        else -> classifyFormat(cand.url).takeIf { it != StreamFormat.OTHER } ?: StreamFormat.HLS
                    }
                    recordStream(
                        url = cand.url,
                        extractorName = "$prefix${hostOf(cand.url)}",
                        referer = cand.referer,
                        explicitFormat = fmt,
                        extraHeaders = cand.headers,
                        preserveExactHeaders = cand.fromNetworkIntercept,
                        serverKey = srvTag
                    )
                }
                sniffed.subtitles.forEach { sub ->
                    recordSubtitle(sub.url, sub.serverLabel.ifBlank { "Subtitle" }, sub.headers)
                }
            }
        }

        return outStreams.distinctBy { it.url }.sortedByDescending { it.qualityScore }
    }

    private fun extractBlakiteRumbleDirect(
        playerUrl: String,
        customHeaders: Map<String, String>
    ): List<ExtractedTrack> {
        val rid = Regex("""[?&]rid=([^&]+)""").find(playerUrl)?.groupValues?.getOrNull(1) ?: return emptyList()
        val rumbleUrl = "https://rumble.com/embedJS/u3/?ifr=0&dref=rumble.com&request=video&ver=2&v=$rid"
        val resp = runCatching {
            fetchText(
                rumbleUrl,
                customHeaders + mapOf("Referer" to "https://blakiteapi.xyz/", "Origin" to "https://blakiteapi.xyz"),
                referer = "https://blakiteapi.xyz/",
                timeoutMs = 5_000L
            )
        }.getOrNull() ?: return emptyList()

        if (resp.statusCode !in 200..399 || !resp.body.trim().startsWith("{")) return emptyList()
        val out = mutableListOf<ExtractedTrack>()
        val uaObj = (runCatching { json.parseToJsonElement(resp.body) as? JsonObject }.getOrNull()?.get("ua") as? JsonObject)
        uaObj?.entries?.forEach { (fmtKey, qEl) ->
            val qObj = qEl as? JsonObject ?: return@forEach
            qObj.entries.forEach { (qKey, vEl) ->
                val u = ((vEl as? JsonObject)?.get("url") as? JsonPrimitive)?.contentOrNull
                if (!u.isNullOrBlank() && u.startsWith("http", true)) {
                    out.add(
                        ExtractedTrack(
                            url = u,
                            label = "Blakite Rumble · ${fmtKey.uppercase()} ${qKey}p",
                            referer = "https://rumble.com/",
                            format = classifyFormat(u)
                        )
                    )
                }
            }
        }
        return out
    }

    private fun unwrapBase64CdnParam(url: String): String? {
        val m = Regex("""[?&](?:u|url|link|file)=([A-Za-z0-9+/=_%-]{20,})""", RegexOption.IGNORE_CASE).find(url)
            ?: return null
        val raw = runCatching { URLDecoder.decode(m.groupValues[1], "UTF-8") }.getOrDefault(m.groupValues[1])
        val decoded = UniversalAdBlocker.tryDecodeBase64Text(raw)?.trim()?.replace("\\/", "/") ?: return null
        if (!decoded.startsWith("http://", true) && !decoded.startsWith("https://", true)) return null
        return if (classifyFormat(decoded) != StreamFormat.OTHER ||
            decoded.contains("r2.cloudflarestorage.com", true) ||
            decoded.contains("googleusercontent.com", true) ||
            decoded.contains("pixeldrain.", true)
        ) decoded else null
    }

    private fun scanUnpackedAndBase64(rawText: String): List<String> = buildList {
        add(rawText)
        if (rawText.contains("\\x") || rawText.contains("\\u") || rawText.contains("fromCharCode")) {
            add(UniversalAdBlocker.decodeJsEscapes(rawText))
        }
        addAll(UniversalAdBlocker.unpackPackerJs(rawText))
        addAll(UniversalAdBlocker.extractBase64DecodedStrings(rawText))
    }

    private data class FetchedText(val statusCode: Int, val finalUrl: String, val body: String)
    private data class ExtractedTrack(val url: String, val label: String, val referer: String, val format: StreamFormat)

    private fun fetchText(
        url: String,
        customHeaders: Map<String, String>,
        referer: String,
        timeoutMs: Long
    ): FetchedText {
        val ua = customHeaders["User-Agent"]?.takeIf { it.isNotBlank() } ?: MOBILE_UA
        val reqBuilder = Request.Builder()
            .url(url)
            .header("User-Agent", ua)
            .header("Accept", "text/html,application/xhtml+xml,application/json,*/*;q=0.8")
            .header("Accept-Language", "en-US,en;q=0.9")
        if (referer.isNotBlank()) reqBuilder.header("Referer", referer)
        runCatching {
            val cookie = CookieManager.getInstance()?.getCookie(url)
            if (!cookie.isNullOrBlank() && customHeaders.keys.none { it.equals("Cookie", true) }) {
                reqBuilder.header("Cookie", cookie)
            }
        }
        customHeaders.forEach { (k, v) ->
            if (k.isNotBlank() && v.isNotBlank()) reqBuilder.header(k, v)
        }
        val client = okHttpClient.newBuilder()
            .callTimeout(timeoutMs, TimeUnit.MILLISECONDS)
            .connectTimeout(minOf(timeoutMs, 3_800L), TimeUnit.MILLISECONDS)
            .readTimeout(timeoutMs, TimeUnit.MILLISECONDS)
            .build()
        return client.newCall(reqBuilder.build()).execute().use { resp ->
            FetchedText(resp.code, resp.request.url.toString(), resp.body?.string().orEmpty())
        }
    }

    private fun priorityScore(url: String): Int {
        val lower = url.lowercase()
        return when {
            lower.contains("hbplay.pages.dev") || lower.contains("megaplay") || lower.contains("vidwish") -> 130
            lower.contains("abysscdn") || lower.contains("abyssplayer") || lower.contains("turbovid") -> 120
            lower.contains("blakiteapi") || lower.contains("rumble") || lower.contains("vidsrc") -> 110
            lower.contains("as-cdn") || lower.contains("zephyrflick") || lower.contains("kwik.") -> 105
            lower.contains("filemoon") || lower.contains("streamwish") || lower.contains("vidhide") -> 95
            else -> 60
        }
    }

    private fun cleanLabel(raw: String): String = raw
        .replace(Regex("""choose\s+this\s+server""", RegexOption.IGNORE_CASE), "")
        .replace(Regex("""\b(?:jan|feb|mar|apr|may|jun|jul|aug|sep|sept|oct|nov|dec)[a-z]*\s+\d{1,2},?\s+\d{4}\b""", RegexOption.IGNORE_CASE), "")
        .replace(Regex("""\s+"""), " ")
        .trim()

    private fun classifyFormat(url: String): StreamFormat {
        val lower = url.lowercase()
        return when {
            lower.contains(".m3u8") || lower.contains("/hls/") -> StreamFormat.HLS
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

    private fun inferQuality(text: String): String? =
        Regex("""\b(2160p|4K|UHD|1080p|720p|480p|360p|HDRip|WEB-DL|WEBRip|BluRay|Sub|Dub)\b""", RegexOption.IGNORE_CASE)
            .find(text)?.groupValues?.getOrNull(1)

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
            else -> 20
        }
        return score
    }

    private fun originOf(rawUrl: String): String =
        runCatching { URI(rawUrl).let { "${it.scheme}://${it.authority}" } }.getOrDefault("")

    private fun hostOf(rawUrl: String): String =
        runCatching { URI(rawUrl).host.removePrefix("www.") }.getOrDefault("Stream")

    private fun sha1Short(input: String): String {
        val digest = MessageDigest.getInstance("SHA-1").digest(input.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }.take(12)
    }
}
