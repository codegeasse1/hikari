package com.hikari.app.net

import android.webkit.CookieManager
import com.hikari.app.HikariApp
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import org.json.JSONObject
import java.io.File
import java.net.URI

/**
 * Last-resort site extraction via bundled yt-dlp (youtubedl-android), the
 * same approach Nova Browser uses for sites whose media cannot be reached
 * as a plain URL. Only invoked from [StreamProbe] after the direct walk and
 * the embed-page scrape both fail, and only for page/embed-like URLs.
 * Extraction-only (`-J` probe): no ffmpeg artifact, no downloading.
 *
 * Serialized behind one lock: python init/extraction is heavy, and the
 * probe warm must never spawn parallel yt-dlp processes.
 */
object YtDlpExtractor {

    private val lock = Any()

    @Volatile
    private var inited = false

    @Volatile
    private var initFailed = false

    private fun ensureInit(): Boolean {
        if (inited) return true
        if (initFailed) return false
        return try {
            YoutubeDL.getInstance().init(HikariApp.instance)
            inited = true
            com.hikari.app.data.Logs.log("YtDlp", "init ok")
            true
        } catch (t: Throwable) {
            initFailed = true
            com.hikari.app.data.Logs.log("YtDlp", "init failed: ${t.message}")
            false
        }
    }

    /** Best playable URL yt-dlp finds for [url], or null. Blocking — call
     *  from IO only. Never throws. */
    fun extractBest(url: String, headers: Map<String, String>): String? = synchronized(lock) {
        try {
            if (!ensureInit()) return@synchronized null
            val req = YoutubeDLRequest(url)
            req.addOption("--ignore-config")
            req.addOption("-J")
            req.addOption("--no-warnings")
            req.addOption("--no-playlist")
            val referer = headers.entries.firstOrNull { it.key.equals("Referer", true) }?.value
            val ua = headers.entries.firstOrNull { it.key.equals("User-Agent", true) }?.value
            if (!referer.isNullOrBlank()) req.addOption("--add-headers", "Referer:$referer")
            if (!ua.isNullOrBlank()) req.addOption("--add-headers", "User-Agent:$ua")
            writeCookiesFile(url)?.let { req.addOption("--cookies", it.absolutePath) }
            // Run the blocking execute on a daemon thread with a hard join
            // timeout: a hung yt-dlp process must never hold the lock (or a
            // probe thread) forever. destroyProcessById is the library's
            // own kill switch (Nova uses it for download cancel).
            val procId = "hikari-" + System.nanoTime()
            val outHolder = java.util.concurrent.atomic.AtomicReference<String?>()
            val worker = Thread({
                try {
                    val resp = YoutubeDL.getInstance().execute(req, procId, null)
                    outHolder.set(resp.out)
                } catch (_: Throwable) {
                    outHolder.set(null)
                }
            }, "hikari-ytdlp")
            worker.isDaemon = true
            worker.start()
            worker.join(30_000L)
            if (worker.isAlive) {
                runCatching { YoutubeDL.getInstance().destroyProcessById(procId) }
                com.hikari.app.data.Logs.log("YtDlp", "extract timeout host=${runCatching { URI(url).host }.getOrNull()}")
                return@synchronized null
            }
            val out: String = outHolder.get() ?: return@synchronized null
            val jsonLine = out.lineSequence().firstOrNull { it.trim().startsWith("{") }
                ?: return@synchronized null
            pickBest(JSONObject(jsonLine))
        } catch (t: Throwable) {
            com.hikari.app.data.Logs.log("YtDlp", "extract failed: ${t.message}")
            null
        }
    }

    private fun pickBest(rootIn: JSONObject): String? {
        var root = rootIn
        val entries = root.optJSONArray("entries")
        if (entries != null && entries.length() > 0) {
            entries.optJSONObject(0)?.let { root = it }
        }
        var bestUrl: String? = null
        var bestScore = -1
        val formats = root.optJSONArray("formats")
        if (formats != null) {
            for (i in 0 until formats.length()) {
                val f = formats.optJSONObject(i) ?: continue
                if (f.optBoolean("has_drm", false)) continue
                val u = f.optString("url").takeIf { it.startsWith("http") } ?: continue
                val vcodec = f.optString("vcodec")
                val acodec = f.optString("acodec")
                val hasVideo = vcodec.isNotEmpty() && vcodec != "none"
                val hasAudio = acodec.isNotEmpty() && acodec != "none"
                if (!hasVideo) continue
                val protocol = f.optString("protocol")
                val ext = f.optString("ext")
                var score = 0
                if (hasAudio) score += 100
                if (ext == "mp4") score += 50
                if (protocol.contains("m3u8")) score += 30
                else if (protocol == "http" || protocol == "https") score += 20
                score += (f.optInt("height", 0).coerceIn(0, 2160)) / 100
                if (score > bestScore) {
                    bestScore = score
                    bestUrl = u
                }
            }
        }
        if (bestUrl != null) return bestUrl
        return root.optString("url").takeIf { it.startsWith("http") }
    }

    /** Netscape-format cookies.txt for yt-dlp from the WebView cookie store,
     *  so session-gated embed sites extract with the user's cookies. */
    private fun writeCookiesFile(url: String): File? {
        return runCatching {
            val raw = CookieManager.getInstance().getCookie(url)?.takeIf { it.isNotBlank() }
                ?: return null
            val host = runCatching { URI(url).host }.getOrNull()?.trim()?.trimEnd('.')
                ?.lowercase().orEmpty()
            if (host.isEmpty()) return null
            val sb = StringBuilder("# Netscape HTTP Cookie File\n")
            for (pair in raw.split(';')) {
                val p = pair.trim()
                val eq = p.indexOf('=')
                if (eq <= 0) continue
                val name = p.substring(0, eq).trim()
                val value = p.substring(eq + 1).trim()
                if (name.isEmpty()) continue
                sb.append(host).append("\tTRUE\t/\tFALSE\t0\t").append(name)
                    .append('\t').append(value).append('\n')
            }
            if (sb.length <= 32) return null
            val f = File(HikariApp.instance.cacheDir, "ytdlp-cookies.txt")
            f.writeText(sb.toString())
            f
        }.getOrNull()
    }
}
