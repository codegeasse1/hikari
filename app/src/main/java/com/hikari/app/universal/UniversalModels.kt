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

object UniversalScraperPresets {
    val referenceSites = listOf(
        UniversalScraperPreset(
            name = "AnimeVerse",
            url = "https://animeverse-web.github.io/",
            description = "Firebase RTDB Hindi & Subbed Anime with direct HD MKV/MP4 links",
            iconUrl = "https://www.google.com/s2/favicons?sz=128&domain=animeverse-web.github.io"
        ),
        UniversalScraperPreset(
            name = "HindiAnimeZone",
            url = "https://hindianimeszone.com/",
            description = "Multi-audio Hindi/Eng/Jap anime catalog with scoped episode parsing",
            iconUrl = "https://www.google.com/s2/favicons?sz=128&domain=hindianimeszone.com"
        ),
        UniversalScraperPreset(
            name = "AnimixStream",
            url = "https://animixstream.com/",
            description = "Trending & ongoing anime hub with Express SSR & embed mirrors",
            iconUrl = "https://www.google.com/s2/favicons?sz=128&domain=animixstream.com"
        ),
        UniversalScraperPreset(
            name = "AnimeHindiDub",
            url = "https://animehindidub.com/",
            description = "WordPress Kadence Hindi dubbed anime archive & REST fallback",
            iconUrl = "https://www.google.com/s2/favicons?sz=128&domain=animehindidub.com"
        ),
        UniversalScraperPreset(
            name = "MovieLandBD",
            url = "https://movielandbd.com/",
            description = "DooPlay child movie & series catalog with multi-server streams",
            iconUrl = "https://www.google.com/s2/favicons?sz=128&domain=movielandbd.com"
        ),
        UniversalScraperPreset(
            name = "BlakiteAnime",
            url = "https://www.blakiteanime.buzz/?m=1",
            description = "Google Blogger Hindi/English anime feed with JSON API extraction",
            iconUrl = "https://www.google.com/s2/favicons?sz=128&domain=blakiteanime.buzz"
        ),
        UniversalScraperPreset(
            name = "Bilibili.tv",
            url = "https://www.bilibili.tv/en",
            description = "Official Bilibili OGV Gateway API catalog & playback",
            iconUrl = "https://www.google.com/s2/favicons?sz=128&domain=bilibili.tv"
        ),
        UniversalScraperPreset(
            name = "AnimeSalt",
            url = "https://animesalt.cx/",
            description = "Anime & cartoon catalog with multi-season episodes & ad stripping",
            iconUrl = "https://www.google.com/s2/favicons?sz=128&domain=animesalt.cx"
        ),
        UniversalScraperPreset(
            name = "YouTube",
            url = "https://www.youtube.com/",
            description = "Trending, Music, Gaming, Movies & 10+ genres with direct playback",
            iconUrl = "https://www.google.com/s2/favicons?sz=128&domain=youtube.com"
        )
    )
}

enum class MediaType {
    MOVIE,
    TV_SERIES,
    ANIME,
    LIVE,
    OVA,
    CARTOON,
    DOCUMENTARY,
    OTHER
}
