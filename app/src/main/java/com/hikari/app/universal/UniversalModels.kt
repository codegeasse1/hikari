// SPDX-License-Identifier: GPL-3.0-or-later
package com.hikari.app.universal


data class UniversalDomainCandidate(
    val url: String,
    val host: String,
    val title: String,
    val platform: String,
    val statusCode: Int,
    val latencyMs: Long,
    val faviconUrl: String,
    val isPrimary: Boolean = false
)

data class UniversalScraperSelectors(
    val cardSelector: String = "article.post, ul.post-lst li, .items .item, .listupd .bs, .ml-item, .film_list-wrap .flw-item, .post-cards article, .haz-card, .mp-movie-card, article.loop-entry, .movie-card, .grid > article, [class*='card']",
    val titleSelector: String = "h2.entry-title, h2.title, h3.title, .entry-title, .haz-card-title, .mp-movie-title, .Title, .tt, .film-name, .title, h2, h3, h4, a[title]",
    val linkSelector: String = "a.lnk-blk[href], a.haz-card-link[href], a.mp-movie-link[href], a[href]",
    val posterSelector: String = "img, picture source, figure img, .poster img, .post-thumbnail img, .mp-movie-poster img, [data-bg], [style*='background']",
    val yearSelector: String = ".year, .Year, .date, .post-date, .fdi-item, time, span",
    val qualitySelector: String = ".quality, .Qlty, .mli-quality, .tick-quality, .badge, .typez, .tag",
    val plotSelector: String = ".entry-content p, .description, .synopsis, .wp-content p, .film-description, .desc, meta[name='description']",
    val episodeSelector: String = "ul#episode_by_temp li, #seasons .se-c ul.episodios li, .episodios li, .eplister ul li, .episodes-list li, .ss-list a, .ep-item, .episode-item, a[href*='episode'], a[href*='/watch/']"
)

data class UniversalScraperCategory(
    val name: String,
    val url: String
)

data class UniversalScraperSite(
    val id: String,
    val name: String,
    val baseUrl: String,
    val searchUrlTemplate: String = "",
    val paginationTemplate: String = "",
    val iconUrl: String? = null,
    val engineType: String = "Universal Heuristic",
    val language: String = "en",
    val mediaTypeHint: MediaType = MediaType.MOVIE,
    val enabled: Boolean = true,
    val adBlockEnabled: Boolean = true,
    val stripRedirects: Boolean = true,
    val useWpJsonFallback: Boolean = true,
    val customHeaders: Map<String, String> = emptyMap(),
    val selectors: UniversalScraperSelectors = UniversalScraperSelectors(),
    val categories: List<UniversalScraperCategory> = emptyList(),
    val createdAtEpochMs: Long = 0L,
    val lastTestedEpochMs: Long = 0L,
    val lastItemCount: Int = 0
)

data class UniversalScraperInspectResult(
    val site: UniversalScraperSite,
    val previewItems: List<MediaSummary> = emptyList(),
    val blockedAdsCount: Int = 0,
    val detectedFeatures: List<String> = emptyList()
)

data class UniversalScraperTestResult(
    val ok: Boolean,
    val catalogCount: Int = 0,
    val searchCount: Int = 0,
    val detailsOk: Boolean = false,
    val streamsCount: Int = 0,
    val blockedAdsCount: Int = 0,
    val sampleTitle: String? = null,
    val sampleStreamUrl: String? = null,
    val durationMs: Long = 0L,
    val notes: List<String> = emptyList()
)

data class UniversalScraperPreset(
    val name: String,
    val url: String,
    val description: String,
    val iconUrl: String = ""
)


enum class MediaType {
    MOVIE,
    TV_SERIES,
    ANIME,
    LIVE,
    OVA,
    CARTOON,
    DOCUMENTARY,
    MANGA,
    NOVEL,
    OTHER
}
