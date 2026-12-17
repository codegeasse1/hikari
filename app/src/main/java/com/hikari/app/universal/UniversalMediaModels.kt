// SPDX-License-Identifier: GPL-3.0-or-later
package com.hikari.app.universal


data class MediaSummary(
    val id: String,
    val providerId: String,
    val providerName: String,
    val title: String,
    val url: String,
    val type: MediaType = MediaType.MOVIE,
    val posterUrl: String? = null,
    val posterHeaders: Map<String, String> = emptyMap(),
    val year: Int? = null,
    val rating: Double? = null,
    val qualityLabel: String? = null,
    val genres: List<String> = emptyList(),
    val backdropUrl: String? = null,
    val logoUrl: String? = null
)

data class CatalogRow(
    val id: String,
    val providerId: String,
    val providerName: String,
    val title: String,
    val items: List<MediaSummary>,
    val hasNextPage: Boolean = false
)

data class Episode(
    val id: String,
    val name: String,
    val season: Int? = null,
    val episodeNumber: Int? = null,
    val dataUrl: String,
    val posterUrl: String? = null,
    val description: String? = null,
    val runtimeMinutes: Int? = null,
    val rating: Double? = null,
    val airDateEpochMs: Long? = null
)

data class ActorCredit(
    val name: String,
    val role: String? = null,
    val imageUrl: String? = null
)

data class TrailerInfo(
    val url: String,
    val title: String = "Trailer",
    val thumbnailUrl: String? = null
)

data class SeasonInfo(
    val season: Int,
    val name: String? = null,
    val posterUrl: String? = null
)

data class MediaDetails(
    val id: String,
    val providerId: String,
    val providerName: String,
    val title: String,
    val url: String,
    val type: MediaType,
    val plot: String? = null,
    val posterUrl: String? = null,
    val backdropUrl: String? = null,
    val logoUrl: String? = null,
    val posterHeaders: Map<String, String> = emptyMap(),
    val year: Int? = null,
    val durationMinutes: Int? = null,
    val rating: Double? = null,
    val contentRating: String? = null,
    val showStatus: String? = null,
    val director: String? = null,
    val tags: List<String> = emptyList(),
    val actors: List<ActorCredit> = emptyList(),
    val trailers: List<TrailerInfo> = emptyList(),
    val seasons: List<SeasonInfo> = emptyList(),
    val episodes: List<Episode> = emptyList(),
    val recommendations: List<MediaSummary> = emptyList(),
    val playDataUrl: String? = null
)

enum class StreamFormat {
    HLS,
    DASH,
    MP4,
    OTHER
}

data class SubtitleTrack(
    val url: String,
    val language: String,
    val label: String? = null,
    val mimeType: String? = null,
    val headers: Map<String, String> = emptyMap()
)

data class StreamSource(
    val id: String,
    val providerId: String,
    val providerName: String,
    val extractorName: String,
    val url: String,
    val qualityLabel: String = "Auto",
    val qualityScore: Int = 0,
    val format: StreamFormat = StreamFormat.OTHER,
    val headers: Map<String, String> = emptyMap(),
    val referer: String? = null,
    val subtitles: List<SubtitleTrack> = emptyList(),
    val releaseTitle: String? = null,
    val releaseGroup: String? = null,
    val seeders: Int? = null,
    val leechers: Int? = null,
    val fileSizeBytes: Long? = null,
    val fileSizeLabel: String? = null,
    val releaseDateIso: String? = null,
    val isBatch: Boolean = false,
    val isBestRelease: Boolean = false,
    val isConfirmed: Boolean = false,
    val episodeNumber: Int? = null,
    val videoCodecTags: List<String> = emptyList(),
    val audioTags: List<String> = emptyList(),
    val languageTag: String? = null,
    val subtitleTag: String? = null,
    val infoHash: String? = null,
    val torrentDownloadUrl: String? = null,
    val rawTorrentJson: String? = null,
    val isTorrent: Boolean = false
)

data class ResolvedLinks(
    val streams: List<StreamSource> = emptyList(),
    val subtitles: List<SubtitleTrack> = emptyList()
)
