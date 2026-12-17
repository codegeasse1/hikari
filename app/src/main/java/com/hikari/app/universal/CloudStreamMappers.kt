package com.hikari.app.universal

import com.lagradost.cloudstream3.SubtitleFile
import com.lagradost.cloudstream3.utils.ExtractorLink
import com.lagradost.cloudstream3.utils.ExtractorLinkType
import com.lagradost.cloudstream3.utils.Qualities
import java.security.MessageDigest

/** Maps CloudStream extractor output onto the universal models. Only the two
 *  conversions the heuristic engine and episode stream resolver use. */
internal object CloudStreamMappers {

    fun mapExtractorLink(
        link: ExtractorLink,
        providerId: String,
        providerName: String
    ): StreamSource {
        val format = when (link.type) {
            ExtractorLinkType.M3U8 -> StreamFormat.HLS
            ExtractorLinkType.DASH -> StreamFormat.DASH
            ExtractorLinkType.VIDEO -> StreamFormat.MP4
            else -> inferFormatFromUrl(link.url)
        }
        val qualityLabel = Qualities.values().firstOrNull { it.value == link.quality }?.let {
            if (it == Qualities.Unknown) "Auto" else "${it.value}p"
        } ?: if (link.quality > 0) "${link.quality}p" else "Auto"
        return StreamSource(
            id = stableId("$providerId:${link.url}:${link.name}"),
            providerId = providerId,
            providerName = providerName,
            extractorName = link.name.ifBlank { link.source },
            url = link.url,
            qualityLabel = qualityLabel,
            qualityScore = link.quality,
            format = format,
            headers = link.headers.orEmpty(),
            referer = link.referer.takeIf { !it.isNullOrBlank() }
        )
    }

    fun mapSubtitleFile(sub: SubtitleFile): SubtitleTrack = SubtitleTrack(
        url = sub.url,
        language = sub.lang,
        label = sub.lang,
        headers = sub.headers.orEmpty()
    )

    private fun inferFormatFromUrl(url: String): StreamFormat {
        val lower = url.lowercase()
        return when {
            ".m3u8" in lower || "/hls/" in lower || "m3u8" in lower -> StreamFormat.HLS
            ".mpd" in lower -> StreamFormat.DASH
            ".mp4" in lower || ".mkv" in lower -> StreamFormat.MP4
            else -> StreamFormat.OTHER
        }
    }

    private fun stableId(seed: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(seed.toByteArray())
        return bytes.take(12).joinToString("") { "%02x".format(it) }
    }
}
