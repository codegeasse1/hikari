package com.hikari.app.net

import java.net.HttpURLConnection
import java.net.URL

/** Looks inside a sniffed HLS link before it is offered as a server. */
object PlaylistCheck {

    enum class Verdict { OK, SHORT, BROKEN }

    /** A finished (VOD) playlist shorter than this is treated as a likely ad. */
    private const val SHORT_SECONDS = 75.0
    private const val MAX_BYTES = 512 * 1024

    /** Anything that cannot be judged (network error, non-200) stays OK. */
    fun inspect(url: String, headers: Map<String, String>): Verdict = runCatching {
        if (HlsPlaylistCleaner.getCapturedManifest(url) != null) return@runCatching Verdict.OK
        var (finalUrl, raw) = fetch(url, headers) ?: return@runCatching Verdict.OK
        var text = HlsPlaylistCleaner.unwrapManifestText(raw) ?: return@runCatching Verdict.BROKEN
        if (text.contains("#EXT-X-STREAM-INF")) {
            val variant = text.lineSequence()
                .dropWhile { !it.startsWith("#EXT-X-STREAM-INF") }
                .map { it.trim() }
                .firstOrNull { it.isNotEmpty() && !it.startsWith("#") }
                ?: return@runCatching Verdict.OK
            val child = fetch(URL(URL(finalUrl), variant).toString(), headers)
                ?: return@runCatching Verdict.OK
            text = HlsPlaylistCleaner.unwrapManifestText(child.second)
                ?: return@runCatching Verdict.BROKEN
        }
        if (!text.contains("#EXT-X-ENDLIST")) return@runCatching Verdict.OK
        val seconds = text.lineSequence()
            .filter { it.startsWith("#EXTINF:") }
            .sumOf { it.substringAfter(':').substringBefore(',').trim().toDoubleOrNull() ?: 0.0 }
        if (seconds > 0.0 && seconds < SHORT_SECONDS) Verdict.SHORT else Verdict.OK
    }.getOrDefault(Verdict.OK)

    private fun fetch(url: String, headers: Map<String, String>): Pair<String, String>? {
        val conn = URL(url).openConnection() as HttpURLConnection
        return try {
            conn.connectTimeout = 2_500
            conn.readTimeout = 2_500
            headers.forEach { (k, v) -> conn.setRequestProperty(k, v) }
            if (headers.keys.none { it.equals("User-Agent", true) }) {
                conn.setRequestProperty("User-Agent", Http.UA)
            }
            if (conn.responseCode != 200) return null
            val out = java.io.ByteArrayOutputStream()
            conn.inputStream.use { input ->
                val buf = ByteArray(8192)
                while (out.size() < MAX_BYTES) {
                    val n = input.read(buf)
                    if (n < 0) break
                    out.write(buf, 0, n)
                }
            }
            conn.url.toString() to out.toString("UTF-8")
        } finally {
            conn.disconnect()
        }
    }
}
