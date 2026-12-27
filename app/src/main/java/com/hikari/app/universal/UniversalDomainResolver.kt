// SPDX-License-Identifier: GPL-3.0-or-later
package com.hikari.app.universal

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import okhttp3.OkHttpClient
import okhttp3.Request
import org.jsoup.Jsoup
import java.net.URI
import java.util.concurrent.TimeUnit

/**
 * Automatic Domain & Multi-Mirror Discovery + Auto-Healing Engine for Hikari's Universal Scraper.
 *
 * 1. Resolves bare site names without any TLD (e.g. "animedekho", "animepahe", "hianime")
 *    across known streaming mirrors (with fuzzy typo matching) + 25+ streaming TLDs.
 * 2. Auto-heals dead, rotated, or parked domains (`findLiveMirror`) when an existing site moves
 *    (e.g. animedekho.tv -> animedekho.co / .net / .app).
 */
class UniversalDomainResolver constructor(
    private val okHttpClient: OkHttpClient
) {
    companion object {
        private const val DESKTOP_UA =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/134.0.0.0 Safari/537.36"

        private val STREAMING_TLDS = listOf(
            "com", "tv", "to", "si", "ru", "org", "net", "io",
            "me", "cc", "bz", "buzz", "cx", "one", "club", "watch",
            "stream", "xyz", "co", "in", "vip", "fans", "deal", "app", "site", "pro"
        )

        private val PARKED_MARKERS = listOf(
            "domain is for sale",
            "buy this domain",
            "this domain is parked",
            "sedo domain parking",
            "account suspended",
            "there is no site here",
            "404 not found",
            "this site can’t be reached",
            "site not found",
            "coming soon",
            "<title>redirecting...</title>"
        )

        private data class MirrorEntry(val aliases: List<String>, val urls: List<String>)

        private val KNOWN_MIRRORS = listOf(
            MirrorEntry(
                aliases = listOf("animedekho", "animedekhoapp"),
                urls = listOf(
                    "https://animedekho.tv/home/",
                    "https://animedekho.tv/series/",
                    "https://animedekho.tv/",
                    "https://animedekho.co/",
                    "https://animedekho.net/",
                    "https://animedekho.app/",
                    "https://animedekho.org/",
                    "https://animedekho.com/",
                    "https://animedekho.site/"
                )
            ),
            MirrorEntry(
                aliases = listOf("animepahe", "animephe", "pahe"),
                urls = listOf(
                    "https://animepahe.si/",
                    "https://animepahe.ru/",
                    "https://animepahe.com/",
                    "https://animepahe.org/",
                    "https://animepahe.pw/"
                )
            ),
            MirrorEntry(
                aliases = listOf("hianime", "aniwatch", "zoro"),
                urls = listOf(
                    "https://hianime.to/",
                    "https://hianime.sx/",
                    "https://hianime.nz/",
                    "https://hianime.mn/",
                    "https://hianime.pe/",
                    "https://aniwatchtv.to/"
                )
            ),
            MirrorEntry(
                aliases = listOf("gogoanime", "gogo", "anitaku"),
                urls = listOf(
                    "https://www.gogoanime.is/",
                    "https://gogoanime.by/",
                    "https://gogoanimes.fi/",
                    "https://anitaku.bz/",
                    "https://anitaku.pe/",
                    "https://gogoanime3.co/"
                )
            ),
            MirrorEntry(
                aliases = listOf("animeverse", "animeverseweb"),
                urls = listOf("https://animeverse-web.github.io/")
            ),
            MirrorEntry(
                aliases = listOf("bilibili", "bilibilitv"),
                urls = listOf("https://www.bilibili.tv/en", "https://www.bilibili.tv/")
            ),
            MirrorEntry(
                aliases = listOf("animehindidub", "hindidub"),
                urls = listOf("https://animehindidub.com/")
            ),
            MirrorEntry(
                aliases = listOf("animixstream", "animix"),
                urls = listOf("https://animixstream.com/", "https://animixplay.st/")
            ),
            MirrorEntry(
                aliases = listOf("hindianimeszone", "hindianimezone", "haz"),
                urls = listOf("https://hindianimeszone.com/", "https://app.hindianimeszone.com/")
            ),
            MirrorEntry(
                aliases = listOf("movielandbd", "movieland"),
                urls = listOf("https://movielandbd.com/", "https://movielandbd.net/")
            ),
            MirrorEntry(
                aliases = listOf("blakiteanime", "blakite"),
                urls = listOf("https://www.blakiteanime.buzz/?m=1", "https://blakiteanime.buzz/")
            ),
            MirrorEntry(
                aliases = listOf("animesalt"),
                urls = listOf("https://animesalt.cx/", "https://animesalt.cc/", "https://animesalt.tv/", "https://animesalt.top/")
            ),
            MirrorEntry(
                aliases = listOf("bollyflix"),
                urls = listOf("https://bollyflix.deal/", "https://bollyflix.diy/", "https://bollyflix.mov/")
            ),
            MirrorEntry(
                aliases = listOf("4khdhub", "hdhub4u"),
                urls = listOf("https://4khdhub.lol/", "https://4khdhub.dad/", "https://4khdhub.fans/", "https://hdhub4u.tv/")
            ),
            MirrorEntry(
                aliases = listOf("mkvking"),
                urls = listOf("https://e.mkvking.fans/", "https://mkvking.fans/")
            ),
            MirrorEntry(
                aliases = listOf("just4anime"),
                urls = listOf("https://just4anime.com/", "https://just4anime.to/", "https://just4anime.tv/")
            )
        )
    }

    fun isBareSiteName(rawInput: String): Boolean {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return false
        if (trimmed.startsWith("http://", true) || trimmed.startsWith("https://", true)) return false
        return !trimmed.contains('.')
    }

    suspend fun findLiveMirror(brokenUrl: String): String? {
        val slug = runCatching {
            URI(brokenUrl).host?.removePrefix("www.")?.substringBefore('.')
        }.getOrNull()?.let(::normalizeSlug).orEmpty()
        if (slug.length < 3) return null
        val candidates = discoverDomains(slug)
        val brokenHost = runCatching { URI(brokenUrl).host?.removePrefix("www.")?.lowercase() }.getOrNull()
        return candidates.firstOrNull {
            it.statusCode in 200..399 && !it.host.equals(brokenHost, ignoreCase = true)
        }?.url ?: candidates.firstOrNull { it.statusCode in 200..399 }?.url
    }

    suspend fun discoverDomains(rawInput: String): List<UniversalDomainCandidate> {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return emptyList()

        val probeClient = okHttpClient.newBuilder()
            .connectTimeout(3_200L, TimeUnit.MILLISECONDS)
            .readTimeout(3_800L, TimeUnit.MILLISECONDS)
            .callTimeout(4_200L, TimeUnit.MILLISECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()

        val targets = LinkedHashSet<String>()
        if (!isBareSiteName(trimmed)) {
            val normalized = if (trimmed.startsWith("http://", true) || trimmed.startsWith("https://", true)) {
                trimmed
            } else {
                "https://$trimmed"
            }
            targets.add(normalized)
            val hostSlug = runCatching { URI(normalized).host?.removePrefix("www.")?.substringBefore('.') }
                .getOrNull()
                ?.let(::normalizeSlug)
                .orEmpty()
            if (hostSlug.isNotBlank()) {
                findRegistryMatches(hostSlug).forEach { targets.addAll(it) }
            }
        } else {
            val slug = normalizeSlug(trimmed)
            if (slug.length < 2) return emptyList()

            findRegistryMatches(slug).forEach { targets.addAll(it) }
            for (tld in STREAMING_TLDS) {
                targets.add("https://$slug.$tld/")
            }
            targets.add("https://www.$slug.com/")
            targets.add("https://www.$slug.tv/")
            targets.add("https://www.$slug.buzz/")
            targets.add("https://$slug.github.io/")
            targets.add("https://$slug-web.github.io/")
            targets.add("https://$slug.blogspot.com/")
        }

        val sem = Semaphore(10)
        val probed = coroutineScope {
            targets.take(32).mapIndexed { index, url ->
                async {
                    sem.withPermit {
                        probeCandidate(probeClient, url, isPrimaryHint = index == 0)
                    }
                }
            }.awaitAll().filterNotNull()
        }

        val seenHosts = HashSet<String>()
        return probed
            .sortedWith(
                compareBy<UniversalDomainCandidate>(
                    { if (it.statusCode in 200..399) 0 else 1 },
                    { if (it.isPrimary) 0 else 1 },
                    { it.latencyMs }
                )
            )
            .filter { cand ->
                val normKey = runCatching {
                    val u = URI(cand.url)
                    "${u.host.removePrefix("www.").lowercase()}${if (u.path == "/") "" else u.path.orEmpty()}"
                }.getOrDefault(cand.url.lowercase())
                seenHosts.add(normKey)
            }
    }

    private fun probeCandidate(
        client: OkHttpClient,
        url: String,
        isPrimaryHint: Boolean
    ): UniversalDomainCandidate? {
        val started = System.currentTimeMillis()
        return runCatching {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", DESKTOP_UA)
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                .header("Accept-Language", "en-US,en;q=0.9")
                .build()
            client.newCall(req).execute().use { resp ->
                val latencyMs = System.currentTimeMillis() - started
                val code = resp.code
                if (code >= 500 || code == 404 || code == 410) return null

                val finalUrl = resp.request.url.toString()
                val rawBody = resp.body?.string().orEmpty().take(64_000)
                val lower = rawBody.lowercase()
                if (rawBody.length in 1..4000 && PARKED_MARKERS.any { lower.contains(it) }) {
                    return null
                }

                val doc = Jsoup.parse(rawBody, finalUrl)
                val host = runCatching { URI(finalUrl).host.removePrefix("www.") }.getOrDefault(url)
                val title = doc.selectFirst("meta[property='og:site_name']")?.attr("content")?.trim()
                    ?.takeIf { it.isNotBlank() }
                    ?: doc.title().trim().takeIf { it.isNotBlank() }
                    ?: host

                val platform = detectPlatform(lower, resp.header("Server").orEmpty(), resp.header("X-Powered-By").orEmpty(), finalUrl)
                UniversalDomainCandidate(
                    url = finalUrl,
                    host = host,
                    title = title.replace(Regex("\\s+"), " ").take(64),
                    platform = platform,
                    statusCode = code,
                    latencyMs = latencyMs,
                    faviconUrl = "https://www.google.com/s2/favicons?sz=128&domain=$host",
                    isPrimary = isPrimaryHint
                )
            }
        }.getOrNull()
    }

    private fun detectPlatform(lowerHtml: String, serverHeader: String, poweredBy: String, url: String): String {
        val srv = serverHeader.lowercase()
        val pwr = poweredBy.lowercase()
        return when {
            url.contains("bilibili.tv", true) -> "Bilibili OGV"
            lowerHtml.contains("firebaseio.com") || lowerHtml.contains("firebase-database") -> "Firebase SPA"
            srv.contains("gse") || lowerHtml.contains("blogger.com/static") || lowerHtml.contains("feeds/posts/default") -> "Google Blogger"
            lowerHtml.contains("tpost") || lowerHtml.contains("trembed") || lowerHtml.contains("torofilm") || lowerHtml.contains("toroplay") -> "WordPress ToroPlay"
            lowerHtml.contains("haz-card") -> "WordPress HAZ"
            lowerHtml.contains("mp-movie-card") || lowerHtml.contains("dooplay") -> "WordPress DooPlay"
            lowerHtml.contains("wp-theme-kadence") || lowerHtml.contains("wp-content") -> "WordPress CMS"
            pwr.contains("express") || lowerHtml.contains("skel-grid") -> "Express SPA"
            lowerHtml.contains("listupd") || lowerHtml.contains("eplister") -> "Themesia AnimeStream"
            lowerHtml.contains("flw-item") || lowerHtml.contains("film_list-wrap") -> "HiAnime / FlixHQ"
            else -> "Web Streaming"
        }
    }

    private fun findRegistryMatches(slug: String): List<List<String>> {
        return KNOWN_MIRRORS.filter { entry ->
            entry.aliases.any { alias ->
                alias == slug || alias.contains(slug) || slug.contains(alias) || levenshtein(slug, alias) <= 2
            }
        }.map { it.urls }
    }

    private fun normalizeSlug(raw: String): String =
        raw.trim().lowercase()
            .removePrefix("http://")
            .removePrefix("https://")
            .removePrefix("www.")
            .replace(Regex("[^a-z0-9-]"), "")

    private fun levenshtein(a: String, b: String): Int {
        if (a == b) return 0
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length
        val dp = Array(a.length + 1) { IntArray(b.length + 1) }
        for (i in 0..a.length) dp[i][0] = i
        for (j in 0..b.length) dp[0][j] = j
        for (i in 1..a.length) {
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                dp[i][j] = minOf(dp[i - 1][j] + 1, dp[i][j - 1] + 1, dp[i - 1][j - 1] + cost)
            }
        }
        return dp[a.length][b.length]
    }
}

