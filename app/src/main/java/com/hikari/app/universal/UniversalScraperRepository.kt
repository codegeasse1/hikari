// SPDX-License-Identifier: GPL-3.0-or-later
package com.hikari.app.universal

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class UniversalScraperRepository(
    private val store: UniversalScraperStore,
    private val engine: UniversalHtmlHeuristicEngine,
    private val streamResolver: UniversalEpisodeStreamResolver,
    private val domainResolver: UniversalDomainResolver
) {
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO

    suspend fun snapshotSites(): List<UniversalScraperSite> = store.getAll()


    val sites: Flow<List<UniversalScraperSite>> = store.sites

    suspend fun syncActiveScrapers() = withContext(ioDispatcher) {
        // Favicon migration only: Hikari providers are registered from the
        // store by the Extensions screen sync, not by a runtime registry.
        val existing = store.getAll()
        existing.forEach { site ->
            if (site.iconUrl.isNullOrBlank()) {
                val fallback = UniversalAdBlocker.fallbackFaviconUrl(site.baseUrl)
                if (fallback.isNotBlank()) {
                    runCatching { store.upsert(site.copy(iconUrl = fallback)) }
                }
            }
        }
    }

    suspend fun discoverDomains(rawQuery: String): Result<List<UniversalDomainCandidate>> =
        withContext(ioDispatcher) {
            runCatching { domainResolver.discoverDomains(rawQuery) }
        }

    suspend fun inspectAndAddSite(
        rawUrl: String,
        customHeaders: Map<String, String>,
        preferredKind: MediaType? = null,
    ): Result<UniversalScraperInspectResult> = withContext(ioDispatcher) {
        runCatching {
            val resolvedUrl = if (domainResolver.isBareSiteName(rawUrl)) {
                val discovered = domainResolver.discoverDomains(rawUrl)
                discovered.firstOrNull { it.statusCode in 200..399 }?.url
                    ?: discovered.firstOrNull()?.url
                    ?: error("No live domain found for '$rawUrl'. Please check the site name.")
            } else {
                rawUrl
            }
            val inferred = if (preferredKind == null) {
                when (com.hikari.app.providers.UniversalScraper.inferredKindOf(resolvedUrl)) {
                    "manga" -> MediaType.MANGA
                    "novel" -> MediaType.NOVEL
                    else -> null
                }
            } else {
                null
            }
            val finalKind = preferredKind ?: inferred
            val inspected = engine.inspectSite(resolvedUrl, customHeaders)
            val savedSite = if (finalKind != null) inspected.site.copy(mediaTypeHint = finalKind) else inspected.site
            store.upsert(savedSite)
            inspected.copy(site = savedSite)
        }
    }

    suspend fun saveSite(site: UniversalScraperSite): Result<Unit> = withContext(ioDispatcher) {
        runCatching {
            val normalized = if (site.iconUrl.isNullOrBlank()) {
                site.copy(iconUrl = UniversalAdBlocker.fallbackFaviconUrl(site.baseUrl))
            } else {
                site
            }
            store.upsert(normalized)
        }
    }

    suspend fun setSiteEnabled(siteId: String, enabled: Boolean): Result<Unit> = withContext(ioDispatcher) {
        runCatching {
            store.setEnabled(siteId, enabled)
        }
    }

    suspend fun removeSite(siteId: String): Result<Unit> = withContext(ioDispatcher) {
        runCatching {
            store.delete(siteId)
        }
    }

    suspend fun testSite(siteId: String): Result<UniversalScraperTestResult> = withContext(ioDispatcher) {
        runCatching {
            val site = store.getAll().firstOrNull { it.id == siteId }
                ?: error("Scraper site not found")
            val start = System.currentTimeMillis()
            val notes = mutableListOf<String>()
            val result = runCatching {
                val rows = engine.scrapeCatalog(site, 1)
                val allItems = rows.flatMap { it.items }.distinctBy { it.url }
                notes.add("Catalog extracted ${allItems.size} item(s) across ${rows.size} row(s).")
                val first = allItems.firstOrNull()
                var searchCount = 0
                var detailsOk = false
                var streamsCount = 0
                var sampleStreamUrl: String? = null
                if (first != null) {
                    val query = first.title.split(" ").filter { it.length > 2 }.take(2).joinToString(" ")
                        .ifBlank { first.title.take(12) }
                    val searchRes = engine.search(site, query, 1)
                    searchCount = searchRes.size
                    notes.add("Search for \"$query\" matched $searchCount item(s).")
                    val details = engine.loadDetails(site, first.url)
                    detailsOk = details.title.isNotBlank()
                    if (details.episodes.isNotEmpty()) {
                        notes.add("Details loaded ${details.episodes.size} episode(s) across ${details.seasons.size.coerceAtLeast(1)} season(s).")
                    }
                    val playTarget = details.episodes.firstOrNull()?.dataUrl ?: details.playDataUrl ?: first.url
                    val links = streamResolver.resolveEpisodeStreams(site, playTarget, 24_000L)
                    streamsCount = links.streams.size
                    sampleStreamUrl = links.streams.firstOrNull()?.url
                    notes.add("All-server resolver found $streamsCount verified playable stream(s).")
                }
                UniversalScraperTestResult(
                    ok = allItems.isNotEmpty(),
                    catalogCount = allItems.size,
                    searchCount = searchCount,
                    detailsOk = detailsOk,
                    streamsCount = streamsCount,
                    blockedAdsCount = 0,
                    sampleTitle = first?.title,
                    sampleStreamUrl = sampleStreamUrl,
                    durationMs = System.currentTimeMillis() - start,
                    notes = notes
                )
            }.getOrElse { err ->
                if (err is CancellationException) throw err
                UniversalScraperTestResult(
                    ok = false,
                    durationMs = System.currentTimeMillis() - start,
                    notes = listOf(err.message ?: "Diagnostic test failed")
                )
            }
            store.upsert(
                site.copy(
                    iconUrl = site.iconUrl?.takeIf { it.isNotBlank() }
                        ?: UniversalAdBlocker.fallbackFaviconUrl(site.baseUrl),
                    lastTestedEpochMs = System.currentTimeMillis(),
                    lastItemCount = result.catalogCount
                )
            )
            result
        }
    }
}
