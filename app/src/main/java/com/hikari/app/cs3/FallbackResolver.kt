package com.hikari.app.cs3

import com.lagradost.cloudstream3.app
import com.lagradost.cloudstream3.utils.Qualities
import com.lagradost.cloudstream3.utils.loadExtractor
import com.hikari.app.HikariApp
import com.hikari.app.data.StreamSource
import com.hikari.app.data.SubtitleSource
import com.hikari.app.net.Http
import com.hikari.app.web.HeadlessCapture
import com.hikari.app.web.PrismMediaExtractor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import org.jsoup.Jsoup
import kotlin.math.min

object FallbackResolver {

    private val PACKED_REGEX = Regex(
        """eval\s*\(\s*function\s*\(\s*p\s*,\s*a\s*,\s*c\s*,\s*k\s*,\s*e\s*,\s*[dr]\s*\)\s*\{[\s\S]*?return p\}\s*\(\s*'([\s\S]*?)'\s*,\s*(\d+)\s*,\s*(\d+)\s*,\s*'([\s\S]*?)'\.split\s*\(\s*'\s*\|\s*'\s*\)\s*\)\s*\)""",
        RegexOption.IGNORE_CASE
    )

    private val M3U8_RE = Regex("""https?://[^\s"'<>\\]+?\.m3u8[^\s"'<>\\]*""", RegexOption.IGNORE_CASE)
    private val TXT_RE = Regex("""https?://[^\s"'<>\\]+?/master\.txt[^\s"'<>\\]*""", RegexOption.IGNORE_CASE)
    private val MP4_RE = Regex("""https?://[^\s"'<>\\]+?\.mp4[^\s"'<>\\]*""", RegexOption.IGNORE_CASE)
    private val QUOTED_RE = Regex(
        """(?:file|src|url|source|video_url|playlist_url|hls\d?)\s*[:=]\s*["']([^"'\s<>]+\.(?:m3u8|mp4|txt)[^"'\s<>]*)["']""",
        RegexOption.IGNORE_CASE
    )
    private val ALL_URL_RE = Regex("""https?://[^\s"'<>{}\\]{6,}""", RegexOption.IGNORE_CASE)

    private val ALNUM = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789"

    private val JUNK = listOf(
        ".js", ".css", ".png", ".jpg", ".jpeg", ".gif", ".svg", ".webp", ".ico",
        "ads", "advert", "banner", "vast", "tracker", "pixel", "analytics",
        "javascript:", "blob:", "data:image"
    )

    private data class RawStream(
        val url: String,
        val referer: String,
        val name: String,
        val quality: Int,
        val isM3u8: Boolean,
        /** Headers the jar extractor attached to its own link (Referer,
         *  Origin, Cookie, …) — carried to the player untouched. */
        val headers: Map<String, String> = emptyMap(),
        val isMpd: Boolean = false,
    )

    suspend fun resolve(pageUrl: String): List<StreamSource> {
        // Direct-file shortcut: when the provider already handed us a real
        // file/manifest URL there is nothing to scrape — fetching it as
        // "HTML" only wastes 10-30s and can hang on a dead host. Play it now.
        val directKind = PrismMediaExtractor.classifyMedia(pageUrl, null, null)
        if (directKind == PrismMediaExtractor.MediaKind.VIDEO ||
            directKind == PrismMediaExtractor.MediaKind.HLS ||
            directKind == PrismMediaExtractor.MediaKind.DASH ||
            directKind == PrismMediaExtractor.MediaKind.SMOOTH
        ) {
            val u = cleanUrl(pageUrl)
            if (u != null) {
                val uName = streamNameFor(u)
                return toSources(
                    linkedMapOf(
                        u to RawStream(
                            url = u,
                            referer = pageUrl,
                            name = uName,
                            quality = Qualities.Unknown.value,
                            isM3u8 = directKind == PrismMediaExtractor.MediaKind.HLS,
                            headers = mapOf("Referer" to pageUrl, "User-Agent" to Http.UA),
                            isMpd = directKind == PrismMediaExtractor.MediaKind.DASH,
                        )
                    ),
                    emptyList(),
                )
            }
        }
        // A page the site's own player resolves (mixdrop / hubcloud / any
        // player page): turn it into its real file before searching embeds.
        if (UniversalExtractor.isPage(pageUrl)) {
            val pre = runCatching {
                EmbedFileResolver.resolve(pageUrl, null) +
                    UniversalExtractor.resolve(pageUrl, null, allowHeadless = false)
            }.getOrDefault(emptyList())
            if (pre.isNotEmpty()) {
                val map = LinkedHashMap<String, RawStream>()
                for (s in pre) {
                    map.putIfAbsent(
                        s.url,
                        RawStream(
                            url = s.url,
                            referer = s.headers["Referer"] ?: pageUrl,
                            name = s.name,
                            quality = Qualities.Unknown.value,
                            isM3u8 = s.isM3u8,
                            headers = s.headers,
                            isMpd = s.isMpd,
                        ),
                    )
                }
                return toSources(map, emptyList())
            }
        }
        val html = runCatching {
            app.get(pageUrl, referer = pageUrl).text
        }.getOrNull() ?: return emptyList()

        val raws = LinkedHashMap<String, RawStream>()
        val subs = mutableListOf<SubtitleSource>()
        // The synchronized views keep the parallel embed resolves safe to
        // update from multiple coroutines at once.
        val rawsSync = java.util.Collections.synchronizedMap(raws)
        val subsSync = java.util.Collections.synchronizedList(subs)

        val embeds = collectEmbeds(html, pageUrl).take(12)
        val needsMegaPlay = isMegaPlayPage(pageUrl)
        if (embeds.isNotEmpty() || needsMegaPlay) {
            runCatching {
                withTimeoutOrNull(22_000) {
                    coroutineScope {
                        val jobs = embeds.map { embed ->
                            async {
                                runCatching {
                                    withTimeoutOrNull(16_000) {
                                        resolveEmbed(embed, pageUrl, rawsSync, subsSync)
                                    }
                                }
                            }
                        }
                        val megaJobs = if (needsMegaPlay) {
                            listOf(async {
                                runCatching {
                                    withTimeoutOrNull(10_000) {
                                        megaPlayFromPage(pageUrl, rawsSync, subsSync)
                                    }
                                }
                            })
                        } else emptyList()
                        // First success wins: stop the moment any embed has
                        // produced a playable source and cancel the rest,
                        // instead of awaiting every job to its full timeout
                        // (which pinned resolution at ~20s even when one
                        // server answered in 2s).
                        val allJobs = jobs + megaJobs
                        var pollMs = 0L
                        while (pollMs < 16_000L && rawsSync.isEmpty() && allJobs.any { it.isActive }) {
                            delay(120L)
                            pollMs += 120L
                        }
                        allJobs.forEach { it.cancel() }
                    }
                }
            }
        }

        if (raws.isEmpty()) {
            if (isFastreamUrl(pageUrl)) {
                runCatching { withTimeoutOrNull(12_000) { fastreamExtract(pageUrl, raws) } }
            }
            if (isDoodHost(pageUrl)) {
                runCatching { withTimeoutOrNull(12_000) { doodExtract(pageUrl, raws) } }
            }
            if (isRumbleUrl(pageUrl)) {
                runCatching { withTimeoutOrNull(12_000) { rumbleExtract(pageUrl, raws) } }
            }
        }

        // Some pages embed the stream directly (no iframes) — scan the video
        // page itself too (Prism deep extractor + regex), and let the jar registry try.
        if (raws.isEmpty()) {
            val bundle = PrismMediaExtractor.extractFromHtml(html, pageUrl, pageUrl)
            for (m in bundle.items) {
                addPrismItem(m, pageUrl, raws)
            }
            if (bundle.subtitles.isNotEmpty()) subs += bundle.subtitles
            val text = getAndUnpack(html)
            scanForUrls(text, pageUrl, raws)
            if (raws.isNotEmpty()) {
                runCatching { subs += scanSubtitles(text) }
            } else {
                runCatching {
                    withTimeoutOrNull(7_000) {
                        loadExtractor(pageUrl, pageUrl, { }, { addRaw(it, pageUrl, raws) })
                    }
                }
                if (raws.isEmpty()) {
                    captureViaHeadless(pageUrl, pageUrl, rawsSync)
                }
            }
        }

        return toSources(raws, subs)
    }

    suspend fun resolveEmbedUrl(embedUrl: String, referer: String? = null): List<StreamSource> {
        if (!embedUrl.startsWith("http")) return emptyList()
        val raws = java.util.Collections.synchronizedMap(LinkedHashMap<String, RawStream>())
        val subs = java.util.Collections.synchronizedList(mutableListOf<SubtitleSource>())
        runCatching {
            withTimeoutOrNull(20_000) { resolveEmbed(embedUrl, referer ?: embedUrl, raws, subs) }
        }
        return toSources(raws, subs)
    }

    /** The shared raw-scan → [StreamSource] mapping used by [resolve] and
     *  [resolveEmbedUrl]. */
    private fun toSources(
        raws: Map<String, RawStream>,
        subs: List<SubtitleSource>,
    ): List<StreamSource> = raws.values.map { r ->
        val headers = LinkedHashMap<String, String>(r.headers)
        if (r.url.contains("fastream", true)) {
            val ref = r.referer.takeIf { it.contains("fastream", true) }
                ?: "https://fastream.to/"
            headers["Referer"] = ref
            headers.remove("Origin")
        } else {
            headers.putIfAbsent("Referer", r.referer)
        }
        headers.putIfAbsent("User-Agent", Http.UA)
        StreamSource(
            name = r.name,
            url = r.url,
            headers = headers,
            subtitles = subs.distinctBy { it.url },
            isM3u8 = r.isM3u8 || r.url.contains(".m3u8", true) || r.url.contains("master.txt", true),
            isMpd = r.isMpd || r.url.contains(".mpd", true),
            isSs = PrismMediaExtractor.isSmoothStreamingUrl(r.url),
        )
    }

    private suspend fun resolveEmbed(
        embedUrl: String,
        pageUrl: String,
        raws: MutableMap<String, RawStream>,
        subs: MutableList<SubtitleSource>,
        depth: Int = 0,
    ) {
        // Direct-file shortcut (same reasoning as resolve()): an embed URL
        // that already IS a file/manifest must not be fetched as a page.
        // This is the slow path behind dead embed hosts (30s+ socket waits).
        val directKind = PrismMediaExtractor.classifyMedia(embedUrl, null, null)
        if (directKind == PrismMediaExtractor.MediaKind.VIDEO ||
            directKind == PrismMediaExtractor.MediaKind.HLS ||
            directKind == PrismMediaExtractor.MediaKind.DASH ||
            directKind == PrismMediaExtractor.MediaKind.SMOOTH
        ) {
            val u = cleanUrl(embedUrl)
            if (u != null) {
                raws.putIfAbsent(
                    u,
                    RawStream(
                        url = u,
                        referer = pageUrl,
                        name = streamNameFor(u),
                        quality = Qualities.Unknown.value,
                        isM3u8 = directKind == PrismMediaExtractor.MediaKind.HLS,
                        headers = mapOf("Referer" to pageUrl, "User-Agent" to Http.UA),
                        isMpd = directKind == PrismMediaExtractor.MediaKind.DASH,
                    ),
                )
            }
            return
        }
        currentCoroutineContext().ensureActive()
        if (com.hikari.app.net.StreamProbe.knownBad(embedUrl) ||
            com.hikari.app.net.StreamProbe.knownDeadPage(embedUrl)
        ) return
        val html = try {
            app.get(embedUrl, referer = pageUrl).text
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            null
        }
        if (html.isNullOrBlank()) {
            currentCoroutineContext().ensureActive()
            if (false && depth == 0 &&
                !com.hikari.app.net.StreamProbe.knownChallenge(embedUrl) &&
                !HeadlessCapture.isHostCoolingDown(embedUrl) &&
                com.hikari.app.data.SearchScope.serverPageOpen
            ) {
                captureViaHeadless(embedUrl, pageUrl, raws)
            }
            return
        }
        // A race loser cancelled by first-success polling stops here instead
        // of grinding through every remaining stage.
        runCatching { currentCoroutineContext().ensureActive() }

        // Meta-refresh / JS redirect chain: follow the page's own redirect
        // one hop at a time (bounded by depth) before scanning this page.
        val refreshTarget = findRefreshTarget(html, embedUrl)
        if (refreshTarget != null && refreshTarget != embedUrl && depth < 2) {
            runCatching {
                withTimeoutOrNull(8_000) {
                    resolveEmbed(refreshTarget, embedUrl, raws, subs, depth + 1)
                }
            }
            if (raws.isNotEmpty()) return
        }

        // MediaFire file pages carry the real download URL in the page
        // (download button href / JS variable) — grab it directly.
        if (isMediaFireHost(embedUrl)) {
            val dl = mediaFireDownloadUrl(html, embedUrl)
            if (dl != null) {
                addRaw(dl, embedUrl, streamNameFor(dl), raws)
                if (raws.isNotEmpty()) return
            }
        }

        val scanReferer = if (isLuluHost(embedUrl)) baseOf(embedUrl) + "/" else embedUrl
        val bundle = PrismMediaExtractor.extractFromHtml(html, embedUrl, scanReferer)
        for (m in bundle.items) {
            addPrismItem(m, scanReferer, raws)
        }
        if (bundle.subtitles.isNotEmpty()) {
            runCatching { subs += bundle.subtitles }
        }

        val text = getAndUnpack(html)
        scanForUrls(text, scanReferer, raws)
        runCatching { subs += scanSubtitles(text) }

        if (isDoodHost(embedUrl)) {
            runCatching { doodExtract(embedUrl, raws) }
        }
        if (isFastreamUrl(embedUrl)) {
            runCatching { fastreamExtract(embedUrl, raws) }
        }
        if (isRumbleUrl(embedUrl)) {
            runCatching { rumbleExtract(embedUrl, raws) }
        }

        runCatching { currentCoroutineContext().ensureActive() }
        runCatching {
            withTimeoutOrNull(6_000) {
                loadExtractor(embedUrl, pageUrl, { }, { addRaw(it, pageUrl, raws) })
            }
        }

        // Still nothing: this page may build its URL in JavaScript. Mine it
        // generically (no headless here — the caller has its own capture).
        if (raws.isEmpty()) {
            val uni = runCatching {
                UniversalExtractor.resolve(embedUrl, pageUrl, allowHeadless = false)
            }.getOrDefault(emptyList())
            for (s in uni) {
                raws.putIfAbsent(
                    s.url,
                    RawStream(
                        url = s.url,
                        referer = s.headers["Referer"] ?: embedUrl,
                        name = s.name,
                        quality = Qualities.Unknown.value,
                        isM3u8 = s.isM3u8,
                        headers = s.headers,
                        isMpd = s.isMpd,
                    ),
                )
            }
        }

        // Watch-page /download redirect chain (e.g. archivebate /u/watch/<id>/download):
        // when the watch page didn't expose embeds directly, follow /download
        // links to discover mirror hosts (mixdrop/mxdrop/dood/direct MP4).
        if (raws.isEmpty() && depth == 0) {
            runCatching { followDownloadLinks(html, embedUrl, raws) }
        }

        // Follow nested player iframes (up to two levels) if nothing landed.
        if (raws.isEmpty() && depth < 2 && bundle.iframes.isNotEmpty()) {
            for (nested in bundle.iframes.take(3)) {
                currentCoroutineContext().ensureActive()
                if (nested != embedUrl) {
                    try {
                        withTimeoutOrNull(6_000) {
                            resolveEmbed(nested, embedUrl, raws, subs, depth + 1)
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Throwable) { }
                }
            }
        }

        // Live headless capture fallback for JS/token-protected embed pages
        // (e.g. MixDrop / dynamic tokenized CDNs that static HTTP scrapes miss).
        if (raws.isEmpty() && depth == 0) {
            currentCoroutineContext().ensureActive()
            if (false && !com.hikari.app.net.StreamProbe.knownDeadPage(embedUrl) &&
                !com.hikari.app.net.StreamProbe.knownBad(embedUrl) &&
                !com.hikari.app.net.StreamProbe.knownChallenge(embedUrl) &&
                !HeadlessCapture.isHostCoolingDown(embedUrl) &&
                com.hikari.app.data.SearchScope.serverPageOpen
            ) {
                captureViaHeadless(embedUrl, pageUrl, raws)
            }
        }
    }

    private suspend fun captureViaHeadless(
        targetUrl: String,
        referer: String?,
        raws: MutableMap<String, RawStream>,
    ) {
        currentCoroutineContext().ensureActive()
        if (HeadlessCapture.isHostCoolingDown(targetUrl)) return
        val captured = try {
            HeadlessCapture.capture(HikariApp.instance, targetUrl, referer, timeoutMs = 8_500L)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            null
        } ?: return
        val u = cleanUrl(captured.url) ?: return
        val q = PrismMediaExtractor.qualityHeight(captured.quality).takeIf { it > 0 } ?: Qualities.Unknown.value
        val baseName = streamNameFor(u)
        val name = captured.quality?.let { "$baseName $it" } ?: baseName
        val ref = captured.headers["Referer"] ?: captured.headers["referer"] ?: targetUrl
        raws.putIfAbsent(
            u,
            RawStream(
                url = u,
                referer = ref,
                name = name,
                quality = q,
                isM3u8 = captured.isM3u8 || u.contains(".m3u8", true) || u.contains("master.txt", true),
                headers = captured.headers,
                isMpd = captured.isMpd || u.contains(".mpd", true),
            ),
        )
    }

    private fun addPrismItem(
        m: PrismMediaExtractor.MediaItem,
        referer: String,
        raws: MutableMap<String, RawStream>,
    ) {
        // Banner/pre-roll ad clips (known size < 2 MB progressive video)
        // must never reach the server list as a "playable" source.
        if (m.kind == PrismMediaExtractor.MediaKind.VIDEO && m.size != null &&
            m.size < PrismMediaExtractor.MIN_VIDEO_MEDIA_BYTES
        ) return
        val u = cleanUrl(m.url) ?: return
        val baseName = streamNameFor(u)
        val qLabel = m.quality?.let { " $it" }.orEmpty()
        val isHls = m.kind == PrismMediaExtractor.MediaKind.HLS || u.contains(".m3u8", true) || u.contains("master.txt", true)
        val isDash = m.kind == PrismMediaExtractor.MediaKind.DASH || u.contains(".mpd", true)
        raws.putIfAbsent(
            u,
            RawStream(
                url = u,
                referer = referer,
                name = "$baseName$qLabel",
                quality = PrismMediaExtractor.qualityHeight(m.quality).takeIf { it > 0 } ?: Qualities.Unknown.value,
                isM3u8 = isHls,
                headers = m.headers,
                isMpd = isDash,
            ),
        )
    }

    private fun getAndUnpack(html: String): String {
        return PrismMediaExtractor.normalizeEscapedText(PrismMediaExtractor.unpackAllPacked(html))
    }

    /** Probe priority: obvious manifests first, direct video files next. */
    private fun candidateRank(u: String): Int {
        val l = u.lowercase()
        return when {
            l.contains(".m3u8") || l.contains("master.txt") -> 4
            l.contains(".mpd") || l.contains(".ism") || l.contains(".isml") -> 4
            l.contains(".mp4") || l.contains(".mkv") || l.contains(".webm") ||
                l.contains(".m4v") || l.contains(".mov") -> 3
            l.contains("/hls/") || l.contains("/dash/") || l.contains("playlist") ||
                l.contains("manifest") -> 2
            l.contains("/video") || l.contains("stream") -> 1
            else -> 0
        }
    }

    /** The page's own redirect target (meta refresh or JS location
     *  assignment), resolved against the page URL. */
    private fun findRefreshTarget(html: String, baseUrl: String): String? {
        val meta = Regex(
            """<meta[^>]+http-equiv\s*=\s*["']?refresh["']?[^>]*content\s*=\s*["'][^"']*url\s*=\s*([^"'>\s]+)""",
            RegexOption.IGNORE_CASE,
        ).find(html)?.groupValues?.getOrNull(1)
        val js = Regex(
            """(?:window\.)?location(?:\.href)?\s*=\s*["']([^"']+)["']""",
            RegexOption.IGNORE_CASE,
        ).find(html)?.groupValues?.getOrNull(1)
        val raw = (meta ?: js)?.trim()?.trimEnd('"', '\'', ';')?.takeIf { it.isNotBlank() } ?: return null
        if (raw.startsWith("javascript")) return null
        return runCatching { fixUrl(raw, baseUrl) }.getOrNull()?.takeIf { it.startsWith("http") }
    }

    private fun isMediaFireHost(url: String): Boolean =
        runCatching { java.net.URI(url).host?.lowercase()?.contains("mediafire") == true }
            .getOrDefault(false)

    /** The real download URL a MediaFire file page publishes (download
     *  button href or JS variable), resolved against the page. */
    private fun mediaFireDownloadUrl(html: String, baseUrl: String): String? {
        val patterns = listOf(
            Regex("""(?:download_url|downloadUrl|dlink|direct_link|directLink)\s*[:=]\s*["'](https?://[^"']+)["']"""),
            Regex("""<a[^>]*href="(https://download[^"]+)"[^>]*>(?:(?!</a>).){0,120}?(?:download|Download)"""),
            Regex("""<a[^>]*(?:id|class)=["'][^"']*download[^"']*["'][^>]*href="([^"]+)["']""", RegexOption.IGNORE_CASE),
            Regex("""<a[^>]*href="([^"]+)"[^>]*(?:id|class)=["'][^"']*download[^"']*["']""", RegexOption.IGNORE_CASE),
        )
        for (p in patterns) {
            val m = p.find(html)?.groupValues?.getOrNull(1)?.trim().orEmpty()
            if (m.isBlank()) continue
            val resolved = runCatching { fixUrl(m, baseUrl) }.getOrNull() ?: continue
            if (cleanUrl(resolved) != null) return resolved
        }
        return null
    }

    private suspend fun scanForUrls(text: String, referer: String, raws: MutableMap<String, RawStream>) {
        for (m in M3U8_RE.findAll(text)) addRaw(m.value, referer, streamNameFor(m.value), raws)
        for (m in TXT_RE.findAll(text)) addRaw(m.value, referer, streamNameFor(m.value), raws)
        for (m in MP4_RE.findAll(text)) addRaw(m.value, referer, streamNameFor(m.value), raws)
        for (m in QUOTED_RE.findAll(text)) addRaw(m.groupValues[1], referer, streamNameFor(m.groupValues[1]), raws)
        if (raws.size < 10) probeCandidates(text, referer, raws)
    }

    private suspend fun probeCandidates(text: String, referer: String, raws: MutableMap<String, RawStream>) {
        val candidates = ALL_URL_RE.findAll(text)
            .map { it.value.replace("\\/", "/").trim().trimEnd('"', '\'', ',', ';', ')', '}') }
            .filter { it.startsWith("http") && !JUNK.any { j -> it.contains(j, ignoreCase = true) } }
            .filter { u ->
                // Skip URLs we already found via patterns, and known non-video
                // file types.
                !raws.containsKey(u) &&
                    !Regex("\\.(js|css|png|jpg|jpeg|gif|svg|webp|ico|json|xml|html?)(\\?.*)?$", RegexOption.IGNORE_CASE)
                        .containsMatchIn(u)
            }
            .distinct()
            // Rank before capping: manifest-looking URLs first, then direct
            // video files, then everything else — the 8-probe budget goes to
            // the candidates most likely to be the real stream.
            .sortedByDescending { u -> candidateRank(u) }
            .take(8)
        for ((index, u) in candidates.withIndex()) {
            val probed = runCatching {
                kotlinx.coroutines.withTimeoutOrNull(3_500) {
                    val origin = runCatching {
                        val uri = java.net.URI(referer)
                        "${uri.scheme}://${uri.authority}"
                    }.getOrNull()
                    val hdrs = buildMap {
                        put("Referer", referer)
                        if (!origin.isNullOrBlank()) put("Origin", origin)
                        put("User-Agent", Http.UA)
                    }
                    // Header retry: a 403/null first answer often means the
                    // CDN rejected our Origin pair, not that the URL is
                    // wrong. One retry without Origin (bounded, first few
                    // candidates only) before discarding the candidate.
                    PrismMediaExtractor.probeStreamSafe(u, hdrs)
                        ?: if (index < 4) {
                            PrismMediaExtractor.probeStreamSafe(
                                u,
                                mapOf("Referer" to referer, "User-Agent" to Http.UA),
                            )
                        } else {
                            null
                        }
                }
            }.getOrNull() ?: continue
            if (probed.kind == PrismMediaExtractor.MediaKind.HLS ||
                probed.kind == PrismMediaExtractor.MediaKind.DASH ||
                probed.kind == PrismMediaExtractor.MediaKind.SMOOTH ||
                probed.kind == PrismMediaExtractor.MediaKind.VIDEO
            ) {
                addPrismItem(probed, referer, raws)
            }
        }
    }

    private fun looksLikeMp4(b: ByteArray): Boolean {
        if (b.size < 12) return false
        val head = String(b, 4, min(8, b.size - 4), Charsets.ISO_8859_1)
        return head.startsWith("ftyp") || head.startsWith("moov") || head.startsWith("mdat") ||
            head.startsWith("styp")
    }

    private fun addRaw(
        raw: String,
        referer: String,
        name: String,
        raws: MutableMap<String, RawStream>,
    ) {
        val u = cleanUrl(raw) ?: return
        raws.putIfAbsent(
            u,
            RawStream(u, referer, name, Qualities.Unknown.value, u.contains(".m3u8", true))
        )
    }

    private fun addRaw(
        l: com.lagradost.cloudstream3.utils.ExtractorLink,
        pageUrl: String,
        raws: MutableMap<String, RawStream>,
    ) {
        val u = cleanUrl(l.url) ?: return
        val q = Qualities.getStringByInt(l.quality)
        val base = l.name.ifBlank { streamNameFor(u) }
        val name = if (q.isNotBlank() && !base.contains(q, ignoreCase = true)) "$base $q" else base
        val carried = LinkedHashMap<String, String>()
        runCatching {
            l.headers?.forEach { (k, v) ->
                val c = v.filter { it.code < 128 }
                if (k.isNotBlank() && c.isNotBlank()) carried[k] = c
            }
        }
        raws.putIfAbsent(
            u,
            RawStream(u, l.referer?.takeIf { it.isNotBlank() } ?: pageUrl, name, l.quality, l.isM3u8, carried)
        )
    }

    /** Human-readable server name for a bare stream URL (the jar's extractors
     *  name their own links; scanned URLs get a host-based name that matches
     *  what CloudStream shows in its source picker). */
    private fun streamNameFor(url: String): String {
        val h = url.lowercase()
        return when {
            h.contains("fastream") -> "Fastream"
            h.contains("rumble") || h.contains("rmbl.ws") || h.contains("rumble.cloud") -> "Rumble"
            h.contains("ok.ru") || h.contains("odnoklassniki") || h.contains("okcdn") -> "OkRuSSL"
            h.contains("dailymotion") || h.contains("dai.ly") -> "Dailymotion"
            h.contains("dood") || h.contains("playmogo") || h.contains("ds2play") || h.contains("doood") ||
                h.contains("d000") || h.contains("doods") || h.contains("myvidplay") || h.contains("vide0") ||
                h.contains("dsvplay") -> "Dood"
            // The StreamHG/StreamGG CDN network (hgcloud.to, vidhidepro.com,
            // cavanhabg.com, tryzendm.com, hqq/playhq players, …). TamilBlasters
            // & friends sign their playlists through these; naming them properly
            // keeps fallback rows readable instead of a generic "Hikari Auto".
            h.contains("streamhg") || h.contains("streamgg") || h.contains("hgcloud") ||
                h.contains("vidhidepro") || h.contains("cavanhabg") || h.contains("tryzendm") ||
                h.contains("hqq") || h.contains("playhq") || h.contains("playx") -> "StreamHG"
            h.contains("luluvdo") || h.contains("lulustream") || h.contains("lulucdn") ||
                h.contains("tnmr.org") || h.contains("kinoger.pw") -> "LuluStream"
            else -> "Hikari Auto"
        }
    }

    private fun isLuluHost(url: String): Boolean {
        val h = url.lowercase()
        return h.contains("luluvdo") || h.contains("lulustream") ||
            h.contains("lulucdn") || h.contains("kinoger.pw")
    }

    private fun isRumbleUrl(url: String): Boolean =
        url.lowercase().contains("rumble")

    private fun isFastreamUrl(url: String): Boolean =
        url.lowercase().contains("fastream")

    private suspend fun fastreamExtract(embedUrl: String, raws: MutableMap<String, RawStream>) {
        val id = Regex("""embedapp-([^/?#&.]+)""").find(embedUrl)?.groupValues?.getOrNull(1)
            ?: Regex("""/e/([^/?#&.]+)""").find(embedUrl)?.groupValues?.getOrNull(1)
            ?: Regex("""embed-([^/?#&.]+?)(?:\.html)?(?:[?#]|$)""").find(embedUrl)?.groupValues?.getOrNull(1)
            ?: Regex("""[?&](?:id|file_code|file)=([^&#]+)""").find(embedUrl)?.groupValues?.getOrNull(1)
            ?: Regex("""(embedapp-|emb\.html\?)(.*)(\=(enc|)|\.html)""").find(embedUrl)
                ?.groupValues?.getOrNull(2)
            ?: return
        val code = id.trim().takeIf { it.isNotEmpty() } ?: return
        val body = "op=embed&file_code=" +
            runCatching { java.net.URLEncoder.encode(code, "UTF-8") }.getOrDefault(code) + "&auto=1"
        var cookie = ""
        val resp = runCatching {
            Http.post(
                "https://fastream.to/dl",
                body,
                // CloudStream's own Fastream extractor posts with the embed
                // page as Referer and NO Origin — matching it exactly.
                mapOf("Referer" to embedUrl),
                "application/x-www-form-urlencoded",
            ).use { r ->
                val setCookies = r.headers("Set-Cookie")
                cookie = setCookies.mapNotNull { c ->
                    c.substringBefore(";").trim().takeIf { it.contains("=") }
                }.distinct().joinToString("; ")
                if (r.isSuccessful) r.body?.string() else null
            }
        }.getOrNull()
        if (resp.isNullOrBlank()) return
        val fastHeaders = if (cookie.isNotBlank()) mapOf("Cookie" to cookie) else emptyMap()
        val text = getAndUnpack(resp)
        for (m in M3U8_RE.findAll(text)) {
            val u = cleanUrl(m.value) ?: continue
            raws.putIfAbsent(
                u,
                RawStream(u, embedUrl, "Fastream", Qualities.Unknown.value, true, fastHeaders)
            )
        }
        for (m in MP4_RE.findAll(text)) {
            val u = cleanUrl(m.value) ?: continue
            raws.putIfAbsent(
                u,
                RawStream(u, embedUrl, "Fastream", Qualities.Unknown.value, false, fastHeaders)
            )
        }
        for (m in TXT_RE.findAll(text)) {
            val u = cleanUrl(m.value) ?: continue
            raws.putIfAbsent(
                u,
                RawStream(u, embedUrl, "Fastream", Qualities.Unknown.value, true, fastHeaders)
            )
        }
        if (raws.isEmpty()) {
            runCatching { probeCandidates(text, embedUrl, raws) }
        }
    }

    private fun scanSubtitles(text: String): List<SubtitleSource> {
        val out = mutableListOf<SubtitleSource>()
        val re = Regex("""(?:file|src|url)\s*[:=]\s*["']([^"'\s<>]+\.(?:vtt|srt|ass|ssa)[^"'\s<>]*)["']""", RegexOption.IGNORE_CASE)
        val seen = HashSet<String>()
        for (m in re.findAll(text)) {
            val u = cleanUrl(m.groupValues[1]) ?: continue
            if (seen.add(u)) out.add(SubtitleSource("Sub", u))
        }
        return out
    }

    private fun cleanUrl(raw: String): String? {
        val u = raw.replace("\\/", "/").replace("\\u002F", "/")
            .trim().trimEnd('"', '\'', ',', ';', ')', '}')
        if (!u.startsWith("http://") && !u.startsWith("https://")) return null
        if (JUNK.any { u.contains(it, ignoreCase = true) }) return null
        if (PrismMediaExtractor.isIgnoredMediaUrl(u) || PrismMediaExtractor.looksLikeAdMedia(u)) return null
        return u
    }

    private fun unpackPacked(input: String): String? {
        val m = PACKED_REGEX.find(input) ?: return null
        val p = m.groupValues[1]
        val a = m.groupValues[2].toIntOrNull() ?: 36
        val k = m.groupValues[4].split("|")
        if (k.isEmpty()) return null

        fun b36(c: Int): String {
            val div = c / a
            val rem = c % a
            val r = if (rem > 35) ((rem + 29).toChar()).toString() else rem.toString(36)
            return (if (div == 0) "" else b36(div)) + r
        }

        var out = p
        for (i in k.indices.reversed()) {
            val word = k[i]
            if (word.isEmpty()) continue
            out = out.replace(Regex("\\b" + Regex.escape(b36(i)) + "\\b"), word)
        }
        return out
    }

    private fun isMegaPlayPage(pageUrl: String): Boolean {
        val lower = pageUrl.lowercase()
        if (lower.contains("anikoto")) return true
        return Regex("""[?&]embed=([^&]+)""").containsMatchIn(pageUrl) &&
            Regex("""[?&]ep=(\d+)""").containsMatchIn(pageUrl)
    }

    private fun isMegaPlayHost(url: String): Boolean {
        val h = url.lowercase()
        return h.contains("megaplay") || h.contains("megacloud") ||
            h.contains("rapid-cloud") || h.contains("vidplay") ||
            h.contains("vidtube") || h.contains("vidwish") ||
            h.contains("mikora") || h.contains("watching.onl") ||
            h.contains("shiora")
    }

    private suspend fun megaPlayFromPage(
        pageUrl: String,
        raws: MutableMap<String, RawStream>,
        subs: MutableList<SubtitleSource>,
    ) {
        val embedId = Regex("""[?&]embed=([^&]+)""").find(pageUrl)?.groupValues?.get(1)?.trim().orEmpty()
        val lang = Regex("""[?&]lang=(sub|dub)""").find(pageUrl)?.groupValues?.get(1) ?: "sub"
        if (embedId.isNotBlank()) {
            megaPlayEmbedExtract("https://megaplay.buzz/stream/s-2/$embedId/$lang", raws, subs)
        }

        val siteIds = Regex("""[?&]ids=([^&]+)""").find(pageUrl)?.groupValues?.get(1)?.trim().orEmpty()
        val watchUrl = pageUrl.substringBefore("?")
        if (siteIds.isBlank()) return
        val base = baseOf(watchUrl)
        val ajax = mapOf(
            "X-Requested-With" to "XMLHttpRequest",
            "Accept" to "application/json, text/javascript, */*; q=0.01",
            "Referer" to watchUrl,
        )
        val serverList = runCatching {
            app.get("$base/ajax/server/list?servers=$siteIds", headers = ajax).text
        }.getOrNull() ?: return
        val doc = runCatching { Jsoup.parse(parseAjaxResult(serverList)) }.getOrNull() ?: return
        val linkIds = doc.select("li[data-link-id], li[data-id]").mapNotNull { li ->
            li.attr("data-link-id").ifBlank { li.attr("data-id") }.takeIf { it.isNotBlank() }
        }
        if (linkIds.isEmpty()) return
        runCatching {
            withTimeoutOrNull(9_000) {
                coroutineScope {
                    linkIds.map { linkId ->
                        async {
                            runCatching {
                                withTimeoutOrNull(7_000) {
                                    val serverHtml = app.get("$base/ajax/server?get=$linkId", headers = ajax).text
                                    val text = parseAjaxResult(serverHtml)
                                    val embedUrl = Regex("""https?://[^\s"'<>\\]{8,}""").findAll(text)
                                        .map { it.value.replace("\\/", "/") }
                                        .firstOrNull { isMegaPlayHost(it) }
                                    if (embedUrl != null) {
                                        megaPlayEmbedExtract(embedUrl, raws, subs)
                                    }
                                }
                            }
                        }
                    }.forEach { it.await() }
                }
            }
        }
    }

    private suspend fun megaPlayEmbedExtract(
        embedUrl: String,
        raws: MutableMap<String, RawStream>,
        subs: MutableList<SubtitleSource>,
    ) {
        val clean = embedUrl.replace("\\/", "/")
        val host = runCatching { java.net.URI(clean).host }.getOrNull() ?: return
        val epId = Regex("""/stream/s-\d+/(\d+)""").find(clean)?.groupValues?.get(1)
            ?: Regex("""[?&]id=(\d+)""").find(clean)?.groupValues?.get(1)
            ?: return
        val headers = mapOf(
            "X-Requested-With" to "XMLHttpRequest",
            "Referer" to "https://$host/",
            "Origin" to "https://$host",
            "Accept" to "application/json, text/javascript, */*; q=0.01",
        )
        val text = runCatching {
            app.get("https://$host/stream/getSources?id=$epId", headers = headers).text
        }.getOrNull() ?: return
        if (text.isBlank() || text.contains("Forbidden")) return
        val ref = "https://$host/"

        runCatching {
            val j = JSONObject(text)
            val tracks = j.optJSONArray("tracks")
            if (tracks != null) {
                for (i in 0 until tracks.length()) {
                    val t = tracks.optJSONObject(i) ?: continue
                    val subUrl = t.optString("file")
                    if (subUrl.isBlank() || !subUrl.startsWith("http")) continue
                    subs.add(
                        SubtitleSource(
                            t.optString("label", "English"),
                            subUrl.replace("\\/", "/")
                        )
                    )
                }
            }
            val sources = j.optJSONArray("sources")
            if (sources != null) {
                for (i in 0 until sources.length()) {
                    val s = sources.optJSONObject(i) ?: continue
                    val file = s.optString("file")
                    if (file.isBlank() || !file.startsWith("http")) continue
                    val label = s.optString("label").ifBlank { s.optString("quality") }.ifBlank { "HD" }
                    addRaw(file.replace("\\/", "/"), ref, "MegaPlay $label", raws)
                }
            }
        }

        // Not JSON / empty arrays — scan the raw response instead.
        if (raws.isEmpty()) {
            for (m in Regex("""https?://[^\s"'<>\\]+\.(?:m3u8|mp4)(?:[^\s"'<>\\]*)""").findAll(text)) {
                addRaw(m.value.replace("\\/", "/"), ref, "MegaPlay", raws)
            }
        }
    }

    /** Unwraps the {status, result} ajax wrapper the anime sites use. */
    private fun parseAjaxResult(body: String): String {
        val trimmed = body.trim()
        if (trimmed.startsWith("{")) {
            return try {
                val j = JSONObject(trimmed)
                if (j.optInt("status", 500) == 200) j.optString("result", trimmed) else ""
            } catch (e: Exception) {
                trimmed
            }
        }
        return trimmed
    }

    private fun isDoodHost(url: String): Boolean {
        val h = url.lowercase()
        return h.contains("dood") || h.contains("playmogo") || h.contains("ds2play") ||
            h.contains("doood") || h.contains("d000") || h.contains("doods") ||
            h.contains("myvidplay") || h.contains("vide0") || h.contains("dsvplay")
    }

    private suspend fun doodExtract(embedUrl: String, raws: MutableMap<String, RawStream>) {
        val embed = embedUrl.replace("/d/", "/e/")
        val req = runCatching { app.get(embed) }.getOrNull() ?: return
        val host = baseOf(req.url)
        val path = Regex("""/pass_md5/[^']*""").find(req.text)?.value ?: return
        val md5 = runCatching { app.get(host + path, referer = req.url).text.trim() }.getOrNull()
        if (md5.isNullOrEmpty()) return
        val token = path.substringAfterLast("/")
        val finalUrl = if (md5.startsWith("http")) {
            md5 + "?token=" + token
        } else {
            host + "/" + md5 + random10() + "?token=" + token
        }
        // Confirm it delivers real media (HLS manifest OR MP4/WebM/FLV bytes)
        // rather than a redirect/HTML challenge page before emitting.
        val bytes = runCatching {
            Http.getBytes(finalUrl, mapOf("Referer" to "$host/", "User-Agent" to Http.UA))
        }.getOrNull()
        if (bytes != null && bytes.isNotEmpty()) {
            val head = String(bytes, 0, min(bytes.size, 64), Charsets.ISO_8859_1)
            val trimHead = head.trimStart().lowercase()
            val isHtml = trimHead.startsWith("<!doctype") || trimHead.startsWith("<html") || trimHead.startsWith("<head")
            val isMp4 = bytes.size >= 8 && bytes[4] == 'f'.code.toByte() && bytes[5] == 't'.code.toByte() &&
                bytes[6] == 'y'.code.toByte() && bytes[7] == 'p'.code.toByte()
            val isEbml = bytes.size >= 4 && bytes[0] == 0x1A.toByte() && bytes[1] == 0x45.toByte() &&
                bytes[2] == 0xDF.toByte() && bytes[3] == 0xA3.toByte()
            val isFlv = head.startsWith("FLV")
            if (head.startsWith("#EXTM3U") || isMp4 || isEbml || isFlv || (!isHtml && bytes.size >= 16)) {
                addRaw(finalUrl, "$host/", "Dood", raws)
            }
        }
    }

    private suspend fun rumbleExtract(embedUrl: String, raws: MutableMap<String, RawStream>) {
        val html = runCatching {
            app.get(embedUrl, referer = "https://rumble.com/").text
        }.getOrNull() ?: return
        val text = getAndUnpack(html)
        val m3u8 = Regex("""\"hls\"\s*:\s*\{[^}]*\"url\"\s*:\s*\"([^\"]+\.m3u8[^\"]*)\"""").find(text)?.groupValues?.get(1)
            ?: Regex("""https?://rumble\.com/hls-vod/[^\s"'<>]+\.m3u8[^\s"'<>]*""").find(text)?.value
            ?: Regex("""https?://[^\s"'<>]+\.m3u8[^\s"'<>]*""").find(text)?.value
        if (m3u8 != null && m3u8.startsWith("http")) {
            addRaw(m3u8, "https://rumble.com/", "Rumble", raws)
        }
        if (raws.isEmpty()) {
            // mp4 fallback: the config has {"mp4":{"1080":["https://…mp4"],…}}
            for (m in Regex("""\"mp4\"\s*:\s*\{\s*\"\d+\"\s*:\s*\[\s*\"([^\"]+\.mp4[^\"]*)\"""").findAll(text)) {
                addRaw(m.groupValues[1], "https://rumble.com/", "Rumble", raws)
            }
            if (raws.isEmpty()) scanForUrls(text, "https://rumble.com/", raws)
        }
    }

    private suspend fun followDownloadLinks(
        html: String,
        pageUrl: String,
        raws: MutableMap<String, RawStream>,
    ) {
        val baseUrl = baseOf(pageUrl).ifBlank { return }
        val candidates = Regex("""href=["']([^"']*?/download[^"']*)["']""", RegexOption.IGNORE_CASE)
            .findAll(html)
            .mapNotNull { m ->
                val raw = m.groupValues[1].trim().replace("&amp;", "&")
                when {
                    raw.isBlank() || raw.startsWith("#") || raw.startsWith("javascript:", true) -> null
                    raw.startsWith("http", true) -> raw
                    raw.startsWith("//") -> "https:$raw"
                    raw.startsWith("/") -> baseUrl + raw
                    else -> null
                }
            }
            .distinct()
            .take(2)
            .toList()
        for (dlUrl in candidates) {
            val finalLanding = runCatching {
                Http.getQuietTimed(
                    dlUrl,
                    mapOf("Referer" to pageUrl, "User-Agent" to Http.UA, "Range" to "bytes=0-0"),
                    timeoutSec = 6,
                ).use { resp -> resp.request.url.toString() }
            }.getOrNull()
            if (finalLanding != null && finalLanding != dlUrl && finalLanding.startsWith("http", true)) {
                val kind = PrismMediaExtractor.classifyMedia(finalLanding, null, null)
                if (kind == PrismMediaExtractor.MediaKind.VIDEO ||
                    kind == PrismMediaExtractor.MediaKind.HLS ||
                    kind == PrismMediaExtractor.MediaKind.DASH
                ) {
                    addRaw(finalLanding, pageUrl, streamNameFor(finalLanding), raws)
                } else {
                    val hostLower = baseOf(finalLanding).lowercase()
                    if (com.hikari.app.net.AdBlocker.isKnownMediaCdn(hostLower) ||
                        com.hikari.app.cs3.EmbedFileResolver.isSupportedPage(finalLanding)
                    ) {
                        val sub = runCatching {
                            withTimeoutOrNull(7_000L) { resolveEmbedUrl(finalLanding, pageUrl) }
                        }.getOrNull().orEmpty()
                        sub.forEach { s ->
                            raws.putIfAbsent(
                                s.url,
                                RawStream(
                                    url = s.url,
                                    referer = s.headers["Referer"] ?: finalLanding,
                                    name = s.name,
                                    quality = Qualities.Unknown.value,
                                    isM3u8 = s.isM3u8,
                                    headers = s.headers,
                                    isMpd = s.isMpd,
                                ),
                            )
                        }
                    }
                }
            }
        }
    }

    private fun baseOf(url: String): String {
        val u = url.substringBefore("?")
        val m = Regex("""(https?://[^/]+)""").find(u) ?: return url
        return m.groupValues[1]
    }

    private fun random10(): String = buildString {
        repeat(10) { append(ALNUM.random()) }
    }

    private fun collectEmbeds(html: String, pageUrl: String): List<String> {
        val raw = LinkedHashSet<String>()
        for (m in Regex("""data-embed=["']([^"']+)["']""", RegexOption.IGNORE_CASE).findAll(html)) {
            raw.add(m.groupValues[1])
        }
        for (m in Regex("""<iframe[^>]+src=["']([^"']+)["']""", RegexOption.IGNORE_CASE).findAll(html)) {
            raw.add(m.groupValues[1])
        }
        for (m in Regex("""<iframe[^>]+data-src=["']([^"']+)["']""", RegexOption.IGNORE_CASE).findAll(html)) {
            raw.add(m.groupValues[1])
        }
        // Many movie sites LINK to their player instead of iframing it —
        // <a href="https://host/file/abc">Watch Now</a>. Follow anchors that
        // look like a player/file URL so a link-only page (movies4u, …) never
        // looks link-free to the fallback engine.
        for (m in Regex("""<a[^>]+href=["']([^"']+)["']""", RegexOption.IGNORE_CASE).findAll(html)) {
            if (FILE_HOST_LINK_RE.containsMatchIn(m.groupValues[1])) {
                raw.add(m.groupValues[1])
            }
        }
        // base64-encoded iframe srcs
        for (m in Regex("""(?:data-embed|value)=["']([A-Za-z0-9+/=]{40,})["']""").findAll(html)) {
            runCatching {
                val decoded = String(android.util.Base64.decode(m.groupValues[1], android.util.Base64.DEFAULT))
                Regex("""src=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
                    .find(decoded)?.groupValues?.get(1)?.let { raw.add(it) }
            }
        }
        return raw
            .map { fixUrl(it, pageUrl) }
            .filter { it.startsWith("http") && !it.contains("blob:", ignoreCase = true) }
    }

    /** Paths that mark an anchor as a player/stream page rather than an
     *  ordinary link (comments, share, tags, …). */
    private val FILE_HOST_LINK_RE = Regex(
        "(/(?:file|embed|e|v|d|stream|play|watch|player)/|play\\.php|player\\.php|watch\\?|\\?v=)",
        RegexOption.IGNORE_CASE
    )

    private fun fixUrl(url: String, pageUrl: String): String {
        return when {
            url.startsWith("//") -> "https:$url"
            url.startsWith("/") -> baseOf(pageUrl) + url
            else -> url
        }
    }
}
