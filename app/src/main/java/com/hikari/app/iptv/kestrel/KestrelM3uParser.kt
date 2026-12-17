// SPDX-License-Identifier: GPL-3.0-or-later
package com.hikari.app.iptv.kestrel

import java.io.BufferedReader
import java.util.Locale

/**
 * Fast streaming M3U / M3U8 IPTV playlist parser designed to handle 10,000+ channels
 * in under 200ms with minimal allocations.
 */
object KestrelM3uParser {

    private val ATTR_REGEX = Regex("([A-Za-z0-9_-]+)=\"([^\"]*)\"")

    fun parse(
        reader: BufferedReader,
        startingChannelNumber: Int = 1,
        maxChannels: Int = 20_000
    ): List<IptvChannel> {
        val result = ArrayList<IptvChannel>(2048)
        val seenUrls = HashSet<String>(4096)

        var pendingName = ""
        var pendingGroup = "General"
        var pendingLogo: String? = null
        var pendingTvgId: String? = null
        var pendingCountry: String? = null
        var pendingLanguage: String? = null
        var pendingChNo: Int? = null
        var pendingUserAgent: String? = null
        var pendingReferrer: String? = null
        var seqNumber = startingChannelNumber.coerceAtLeast(1)

        var rawLine: String?
        while (reader.readLine().also { rawLine = it } != null) {
            if (result.size >= maxChannels) break
            val line = rawLine!!.trim()
            if (line.isEmpty()) continue

            when {
                line.startsWith("#EXTM3U", ignoreCase = true) -> continue

                line.startsWith("#EXTINF:", ignoreCase = true) -> {
                    val commaIdx = findTitleSeparatorIndex(line)
                    val metaPart = if (commaIdx > 0) line.substring(8, commaIdx) else line.substring(8)
                    val titlePart = if (commaIdx >= 0 && commaIdx + 1 < line.length) {
                        line.substring(commaIdx + 1).trim()
                    } else {
                        ""
                    }

                    var tvgName: String? = null
                    pendingGroup = "General"
                    pendingLogo = null
                    pendingTvgId = null
                    pendingCountry = null
                    pendingLanguage = null
                    pendingChNo = null

                    ATTR_REGEX.findAll(metaPart).forEach { match ->
                        val key = match.groupValues[1].lowercase(Locale.US)
                        val value = match.groupValues[2].trim()
                        if (value.isNotEmpty()) {
                            when (key) {
                                "group-title" -> {
                                    val firstGroup = value.substringBefore(';').trim()
                                    if (firstGroup.isNotEmpty()) pendingGroup = firstGroup
                                }
                                "tvg-logo" -> pendingLogo = value
                                "tvg-id" -> pendingTvgId = value
                                "tvg-name" -> tvgName = value
                                "tvg-country" -> pendingCountry = value
                                "tvg-language" -> pendingLanguage = value
                                "tvg-chno" -> pendingChNo = value.toIntOrNull()
                            }
                        }
                    }
                    pendingName = titlePart.ifBlank { tvgName.orEmpty() }.ifBlank { "Channel $seqNumber" }
                }

                line.startsWith("#EXTGRP:", ignoreCase = true) -> {
                    val grp = line.substring(8).trim().substringBefore(';').trim()
                    if (grp.isNotEmpty()) pendingGroup = grp
                }

                line.startsWith("#EXTVLCOPT:", ignoreCase = true) -> {
                    val opt = line.substring(11).trim()
                    when {
                        opt.startsWith("http-user-agent=", ignoreCase = true) -> {
                            pendingUserAgent = opt.substringAfter('=').trim().ifBlank { null }
                        }
                        opt.startsWith("http-referrer=", ignoreCase = true) -> {
                            pendingReferrer = opt.substringAfter('=').trim().ifBlank { null }
                        }
                    }
                }

                line.startsWith("#") -> continue

                else -> {
                    val pipeIdx = line.indexOf('|')
                    val cleanUrl = (if (pipeIdx > 0) line.substring(0, pipeIdx) else line).trim()
                    if (!cleanUrl.startsWith("http://", ignoreCase = true) &&
                        !cleanUrl.startsWith("https://", ignoreCase = true) &&
                        !cleanUrl.startsWith("rtsp://", ignoreCase = true) &&
                        !cleanUrl.startsWith("rtmp://", ignoreCase = true)
                    ) {
                        continue
                    }

                    if (!seenUrls.add(cleanUrl)) {
                        pendingUserAgent = null
                        pendingReferrer = null
                        continue
                    }

                    if (pipeIdx > 0 && pipeIdx + 1 < line.length) {
                        val pipeParams = line.substring(pipeIdx + 1).split('&')
                        for (param in pipeParams) {
                            val eq = param.indexOf('=')
                            if (eq > 0) {
                                val pk = param.substring(0, eq).trim().lowercase(Locale.US)
                                val pv = param.substring(eq + 1).trim()
                                if (pk == "user-agent" && pv.isNotEmpty()) pendingUserAgent = pv
                                if ((pk == "referer" || pk == "referrer") && pv.isNotEmpty()) pendingReferrer = pv
                            }
                        }
                    }

                    val channelNumber = pendingChNo ?: seqNumber
                    val groupLower = pendingGroup.lowercase(Locale.US)
                    val nameLower = pendingName.lowercase(Locale.US)
                    val urlLower = cleanUrl.lowercase(Locale.US)

                    val isSports = groupLower.contains("sport") ||
                        nameLower.contains("sport") ||
                        nameLower.contains("espn") ||
                        nameLower.contains("beinsport") ||
                        nameLower.contains("dazn") ||
                        nameLower.contains("cricket") ||
                        nameLower.contains("football")
                    val isVod = groupLower.contains("movie") ||
                        groupLower.contains("vod") ||
                        groupLower.contains("cinema") ||
                        urlLower.endsWith(".mp4") ||
                        urlLower.endsWith(".mkv")

                    val stableId = "ch_${cleanUrl.hashCode().toUInt().toString(16)}_${channelNumber}"
                    result.add(
                        IptvChannel(
                            id = stableId,
                            number = channelNumber,
                            name = pendingName.ifBlank { "Channel $channelNumber" },
                            streamUrl = cleanUrl,
                            groupTitle = pendingGroup.ifBlank { "General" },
                            logoUrl = pendingLogo,
                            tvgId = pendingTvgId,
                            country = pendingCountry,
                            language = pendingLanguage,
                            userAgent = pendingUserAgent,
                            referrer = pendingReferrer,
                            isSports = isSports,
                            isVod = isVod
                        )
                    )
                    seqNumber++
                    pendingUserAgent = null
                    pendingReferrer = null
                }
            }
        }
        return result
    }

    private fun findTitleSeparatorIndex(extinfLine: String): Int {
        var inQuotes = false
        for (i in 8 until extinfLine.length) {
            val ch = extinfLine[i]
            if (ch == '"') {
                inQuotes = !inQuotes
            } else if (ch == ',' && !inQuotes) {
                return i
            }
        }
        return -1
    }
}
