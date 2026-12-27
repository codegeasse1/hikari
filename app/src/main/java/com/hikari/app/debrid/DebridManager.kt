package com.hikari.app.debrid

import com.hikari.app.HikariApp
import com.hikari.app.data.Logs
import com.hikari.app.data.StreamSource
import com.hikari.app.net.Http
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MultipartBody
import okhttp3.Request
import okhttp3.RequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.URLEncoder
import java.time.Instant

/**
 * User-owned Debrid client (Real-Debrid, AllDebrid, Premiumize, TorBox), built
 * on Hikari's `org.json` + shared OkHttp client + `AppStore`.
 *
 * API keys are sent ONLY to the owning service and are NEVER written to logs,
 * error messages, or displayed stream URLs.
 */
object DebridManager {

    enum class Service(
        val id: String,
        val label: String,
        val baseUrl: String,
        val keyPage: String,
        val supportsHosters: Boolean,
    ) {
        REAL_DEBRID("rd", "Real-Debrid", "https://api.real-debrid.com/rest/1.0/", "https://real-debrid.com/apitoken", true),
        ALL_DEBRID("ad", "AllDebrid", "https://api.alldebrid.com/", "https://alldebrid.com/apikeys/", true),
        PREMIUMIZE("pm", "Premiumize", "https://www.premiumize.me/api/", "https://www.premiumize.me/account", true),
        TORBOX("tb", "TorBox", "https://api.torbox.app/v1/api/", "https://torbox.app/settings", false),
        ;

        companion object {
            fun fromId(id: String?): Service =
                entries.firstOrNull { it.id.equals(id?.trim(), ignoreCase = true) } ?: REAL_DEBRID

            fun ofOrNull(id: String?): Service? =
                entries.firstOrNull { it.id.equals(id?.trim(), ignoreCase = true) }
        }
    }

    data class Account(
        val username: String,
        val premium: Boolean,
        val premiumUntilSec: Long,
    )

    sealed interface Result {
        data class Ready(val url: String, val name: String, val sizeBytes: Long) : Result
        data class Waiting(val progress: Int) : Result
        data class Failed(val message: String) : Result
    }

    private data class DebridFile(
        val index: Int,
        val name: String,
        val size: Long,
        val link: String = "",
    )

    class DebridException(message: String) : IOException(message)

    private val VIDEO_EXT = setOf(
        "mkv", "mp4", "m4v", "avi", "mov", "webm", "ts", "m2ts", "wmv", "flv", "mpg", "mpeg",
    )
    private val RD_DEAD = setOf("magnet_error", "error", "virus", "dead")
    private val KNOWN_HOSTERS = setOf(
        "rapidgator.net", "rg.to", "1fichier.com", "turbobit.net", "nitroflare.com",
        "katfile.com", "ddownload.com", "hexupload.net", "send.cm", "mega.nz",
        "mediafire.com", "uploaded.net", "ul.to", "usersdrive.com", "dropapk.to",
        "filefactory.com", "upstore.net", "alfafile.net", "clicknupload.cc",
        "clicknupload.click", "mixdrop.co", "mixdrop.ag", "doodstream.com", "voe.sx",
    )
    private const val WAIT_MS = 30_000L
    private const val POLL_MS = 2_000L

    fun isSupportedHosterUrl(url: String): Boolean {
        val host = runCatching {
            java.net.URI(url.trim()).host?.lowercase()?.removePrefix("www.")
        }.getOrNull() ?: return false
        return KNOWN_HOSTERS.any { host == it || host.endsWith(".$it") }
    }

    fun isConfigured(): Boolean {
        val store = runCatching { HikariApp.instance.store }.getOrNull() ?: return false
        return store.debridEnabled() && store.debridApiKey().isNotBlank()
    }

    fun activeService(): Service {
        val store = runCatching { HikariApp.instance.store }.getOrNull() ?: return Service.REAL_DEBRID
        return Service.fromId(store.debridService())
    }

    fun activeKey(): String {
        val store = runCatching { HikariApp.instance.store }.getOrNull() ?: return ""
        return store.debridApiKey().trim()
    }

    /** Tests the given credentials without logging the API key. */
    suspend fun testAccount(service: Service, apiKey: String): kotlin.Result<Account> = withContext(Dispatchers.IO) {
        val key = apiKey.trim()
        if (key.isBlank()) return@withContext kotlin.Result.failure(DebridException("API key is empty"))
        runCatching {
            when (service) {
                Service.REAL_DEBRID -> {
                    val o = get(service, key, "user")
                    Account(
                        username = o.optString("username").ifBlank { "Real-Debrid user" },
                        premium = o.optString("type").equals("premium", true),
                        premiumUntilSec = isoToEpochSeconds(o.optString("expiration")),
                    )
                }
                Service.ALL_DEBRID -> {
                    val data = unwrapData(service, get(service, key, "v4/user"))
                    val u = data.optJSONObject("user") ?: data
                    Account(
                        username = u.optString("username").ifBlank { "AllDebrid user" },
                        premium = u.optBoolean("isPremium", false),
                        premiumUntilSec = u.optLong("premiumUntil", 0L),
                    )
                }
                Service.PREMIUMIZE -> {
                    val o = checkPmOk(service, get(service, key, "account/info"))
                    val until = o.optLong("premium_until", 0L)
                    Account(
                        username = o.optString("customer_id").ifBlank { "Premiumize user" },
                        premium = until > 0L,
                        premiumUntilSec = until,
                    )
                }
                Service.TORBOX -> {
                    val data = unwrapData(service, get(service, key, "user/me"))
                    Account(
                        username = data.optString("email").ifBlank { "TorBox user" },
                        premium = data.optInt("plan", 0) > 0,
                        premiumUntilSec = isoToEpochSeconds(data.optString("premium_expires_at")),
                    )
                }
            }
        }
    }

    /** Turns a magnet URI (or raw infoHash) into a direct HTTPS URL using the active Debrid account. */
    suspend fun resolveMagnet(
        magnetOrHash: String,
        fileIndex: Int? = null,
        trackers: List<String> = emptyList(),
        service: Service = activeService(),
        apiKey: String = activeKey(),
    ): Result = withContext(Dispatchers.IO) {
        val key = apiKey.trim()
        if (key.isBlank()) return@withContext Result.Failed("${service.label}: API key missing")
        val magnet = toMagnetUri(magnetOrHash, trackers)
            ?: return@withContext Result.Failed("Not a valid magnet or infoHash")
        val wantIdx = fileIndex ?: fileIndexOf(magnet)
        try {
            when (service) {
                Service.REAL_DEBRID -> realDebrid(service, key, magnet, wantIdx)
                Service.ALL_DEBRID -> allDebrid(service, key, magnet, wantIdx)
                Service.PREMIUMIZE -> premiumize(service, key, magnet, wantIdx)
                Service.TORBOX -> torBox(service, key, magnet, wantIdx)
            }
        } catch (e: DebridException) {
            Result.Failed(e.message ?: "${service.label} failed")
        } catch (e: Throwable) {
            Logs.log("Debrid", "${service.label} resolve error: ${e.javaClass.simpleName}")
            Result.Failed("${service.label}: ${e.javaClass.simpleName}")
        }
    }

    /** Unlocks a file-host link if the active Debrid service supports hosters. */
    suspend fun resolveHoster(
        link: String,
        service: Service = activeService(),
        apiKey: String = activeKey(),
    ): Result? = withContext(Dispatchers.IO) {
        val key = apiKey.trim()
        if (key.isBlank() || !service.supportsHosters) return@withContext null
        runCatching {
            when (service) {
                Service.REAL_DEBRID -> {
                    val o = post(service, key, "unrestrict/link", form("link" to link))
                    val dl = o.optString("download")
                    if (dl.isBlank()) Result.Failed("No download link returned")
                    else Result.Ready(dl, o.optString("filename"), o.optLong("filesize", 0L))
                }
                Service.ALL_DEBRID -> {
                    val data = unwrapData(service, post(service, key, "v4/link/unlock", form("link" to link)))
                    val dl = data.optString("link")
                    if (dl.isBlank()) Result.Failed("No download link returned")
                    else Result.Ready(dl, data.optString("filename"), data.optLong("filesize", 0L))
                }
                Service.PREMIUMIZE -> premiumize(service, key, link, null)
                Service.TORBOX -> null
            }
        }.getOrElse { e -> Result.Failed(e.message ?: "${service.label} hoster failed") }
    }

    /**
     * Resolves torrent/magnet AND supported file-host entries in [streams]
     * concurrently into instant HTTPS Debrid streams when Debrid is enabled.
     * Non-matching streams pass straight through unchanged.
     */
    suspend fun unrestrictStreams(
        streams: List<StreamSource>,
        maxResolve: Int = 10,
    ): List<StreamSource> {
        if (streams.isEmpty() || !isConfigured()) return streams
        val service = activeService()
        val key = activeKey()
        val candidateIndices = ArrayList<Int>(maxResolve)
        for (i in streams.indices) {
            if (candidateIndices.size >= maxResolve) break
            val s = streams[i]
            val isMagnet = s.isTorrent || !s.infoHash.isNullOrBlank() || s.url.startsWith("magnet:", true)
            val isHoster = !isMagnet && service.supportsHosters && s.url.startsWith("http", true) && isSupportedHosterUrl(s.url)
            if (isMagnet || isHoster) candidateIndices += i
        }
        if (candidateIndices.isEmpty()) return streams
        val candidateSet = candidateIndices.toSet()
        return coroutineScope {
            streams.mapIndexed { idx, s ->
                if (idx !in candidateSet) {
                    async(Dispatchers.Default) { s }
                } else {
                    async(Dispatchers.IO) {
                        val isMagnet = s.isTorrent || !s.infoHash.isNullOrBlank() || s.url.startsWith("magnet:", true)
                        val r = if (isMagnet) {
                            val src = when {
                                s.url.startsWith("magnet:", true) -> s.url
                                !s.infoHash.isNullOrBlank() -> s.infoHash
                                else -> return@async s
                            }
                            resolveMagnet(src, s.fileIdx, s.trackers, service, key)
                        } else {
                            resolveHoster(s.url, service, key) ?: return@async s
                        }
                        when (r) {
                            is Result.Ready -> {
                                val cleanName = if (s.name.contains(service.label, true)) s.name else "[${service.label}] ${s.name}"
                                s.copy(
                                    name = cleanName,
                                    url = r.url,
                                    isTorrent = false,
                                    infoHash = null,
                                    isM3u8 = r.url.contains(".m3u8", true),
                                    isMpd = r.url.contains(".mpd", true),
                                )
                            }
                            is Result.Waiting -> {
                                Logs.log("Debrid", "${service.label} caching (${r.progress}%)")
                                s
                            }
                            is Result.Failed -> {
                                Logs.log("Debrid", "${service.label} skipped: ${r.message.take(100)}")
                                s
                            }
                        }
                    }
                }
            }.awaitAll()
        }
    }

    /** Builds a clean magnet URI from either an existing magnet or a bare hex/base32 infoHash. */
    fun toMagnetUri(raw: String, trackers: List<String> = emptyList()): String? {
        val t = raw.trim()
        if (t.startsWith("magnet:", ignoreCase = true)) return t
        val hash = t.removePrefix("urn:btih:").trim()
        if (hash.length !in 32..64 || !hash.all { it.isLetterOrDigit() }) return null
        val sb = StringBuilder("magnet:?xt=urn:btih:").append(hash)
        trackers.filter { it.startsWith("http", true) || it.startsWith("udp", true) }
            .distinct()
            .take(8)
            .forEach { tr ->
                sb.append("&tr=").append(URLEncoder.encode(tr, "UTF-8"))
            }
        return sb.toString()
    }

    private fun fileIndexOf(magnet: String): Int? =
        magnet.substringAfter('?', "").split('&')
            .firstOrNull { it.startsWith("so=") }
            ?.removePrefix("so=")
            ?.substringBefore(',')
            ?.substringBefore('-')
            ?.toIntOrNull()

    // ---- service implementations -------------------------------------------

    private suspend fun realDebrid(s: Service, key: String, magnet: String, fileIndex: Int?): Result {
        val id = post(s, key, "torrents/addMagnet", form("magnet" to magnet)).optString("id")
        if (id.isBlank()) return Result.Failed("Real-Debrid did not accept this magnet")
        var info = get(s, key, "torrents/info/$id")
        if (info.optString("status") == "waiting_files_selection") {
            val arr = info.optJSONArray("files") ?: JSONArray()
            val files = (0 until arr.length()).mapNotNull { i ->
                val f = arr.optJSONObject(i) ?: return@mapNotNull null
                DebridFile(
                    index = f.optInt("id", i + 1) - 1,
                    name = f.optString("path").substringAfterLast('/'),
                    size = f.optLong("bytes", 0L),
                )
            }
            val pick = pickFile(files, fileIndex) ?: return Result.Failed("No video file in this torrent")
            post(s, key, "torrents/selectFiles/$id", form("files" to (pick.index + 1).toString()))
            info = get(s, key, "torrents/info/$id")
        }
        info = waitFor(
            first = info,
            next = { get(s, key, "torrents/info/$id") },
            done = {
                val st = it.optString("status")
                st == "downloaded" || st in RD_DEAD
            },
        )
        val status = info.optString("status")
        return when (status) {
            "downloaded" -> {
                val link = info.optJSONArray("links")?.optString(0).orEmpty()
                if (link.isBlank()) Result.Failed("No video link returned")
                else resolveHoster(link, s, key) ?: Result.Failed("Real-Debrid unrestrict failed")
            }
            in RD_DEAD -> Result.Failed("Real-Debrid: $status")
            else -> Result.Waiting(info.optInt("progress", 0))
        }
    }

    private suspend fun allDebrid(s: Service, key: String, magnet: String, fileIndex: Int?): Result {
        val upload = unwrapData(s, post(s, key, "v4/magnet/upload", form("magnets[]" to magnet)))
        val m = upload.optJSONArray("magnets")?.optJSONObject(0)
            ?: return Result.Failed("No video file in this torrent")
        m.optJSONObject("error")?.optString("message")?.takeIf { it.isNotBlank() }?.let {
            return Result.Failed("AllDebrid: $it")
        }
        val id = m.optLong("id", 0L)
        val ready = m.optBoolean("ready", false)
        if (!ready) {
            val st = waitFor(
                first = adStatus(s, key, id),
                next = { adStatus(s, key, id) },
                done = { it.optInt("statusCode", 0) >= 4 },
            )
            val code = st.optInt("statusCode", 0)
            if (code >= 5) return Result.Failed("AllDebrid: ${st.optString("status").ifBlank { "error" }}")
            if (code != 4) {
                val size = st.optLong("size", 0L)
                val pct = if (size > 0L) ((st.optLong("downloaded", 0L) * 100L) / size).toInt().coerceIn(0, 100) else 0
                return Result.Waiting(pct)
            }
        }
        val tree = unwrapData(s, post(s, key, "v4/magnet/files", form("id[]" to id.toString())))
            .optJSONArray("magnets")?.optJSONObject(0)?.optJSONArray("files")
        val files = flattenAd(tree)
        val pick = pickFile(files, fileIndex) ?: return Result.Failed("No video file in this torrent")
        return resolveHoster(pick.link, s, key) ?: Result.Failed("AllDebrid unlock failed")
    }

    private fun adStatus(s: Service, key: String, id: Long): JSONObject {
        val d = unwrapData(s, post(s, key, "v4.1/magnet/status", form("id" to id.toString())))
        return d.optJSONObject("magnets")
            ?: d.optJSONArray("magnets")?.optJSONObject(0)
            ?: JSONObject()
    }

    private fun flattenAd(arr: JSONArray?): List<DebridFile> {
        val out = ArrayList<DebridFile>()
        fun walk(a: JSONArray?) {
            if (a == null) return
            for (i in 0 until a.length()) {
                val f = a.optJSONObject(i) ?: continue
                val sub = f.optJSONArray("e")
                if (sub != null) walk(sub)
                else out += DebridFile(out.size, f.optString("n"), f.optLong("s", 0L), f.optString("l"))
            }
        }
        walk(arr)
        return out
    }

    private fun premiumize(s: Service, key: String, src: String, fileIndex: Int?): Result {
        val o = checkPmOk(s, post(s, key, "transfer/directdl", form("src" to src)))
        val content = o.optJSONArray("content") ?: JSONArray()
        val files = (0 until content.length()).mapNotNull { i ->
            val e = content.optJSONObject(i) ?: return@mapNotNull null
            val url = e.optString("stream_link").ifBlank { e.optString("link") }
            if (url.isBlank()) null
            else DebridFile(i, e.optString("path").substringAfterLast('/'), e.optLong("size", 0L), url)
        }
        val pick = pickFile(files, fileIndex) ?: return Result.Failed("No video file in this torrent")
        return Result.Ready(pick.link, pick.name, pick.size)
    }

    private suspend fun torBox(s: Service, key: String, magnet: String, fileIndex: Int?): Result {
        val body = MultipartBody.Builder().setType(MultipartBody.FORM)
            .addFormDataPart("magnet", magnet)
            .build()
        val id = unwrapData(s, post(s, key, "torrents/createtorrent", body)).optLong("torrent_id", 0L)
        if (id <= 0L) return Result.Failed("TorBox did not accept this magnet")
        val t = waitFor(
            first = unwrapData(s, get(s, key, "torrents/mylist?id=$id&bypass_cache=true")),
            next = { unwrapData(s, get(s, key, "torrents/mylist?id=$id&bypass_cache=true")) },
            done = { it.optBoolean("download_present", false) },
        )
        if (!t.optBoolean("download_present", false)) {
            val pct = (t.optDouble("progress", 0.0) * 100.0).toInt().coerceIn(0, 100)
            return Result.Waiting(pct)
        }
        val arr = t.optJSONArray("files") ?: JSONArray()
        val files = (0 until arr.length()).mapNotNull { i ->
            val f = arr.optJSONObject(i) ?: return@mapNotNull null
            val nm = f.optString("short_name").ifBlank { f.optString("name").substringAfterLast('/') }
            DebridFile(f.optInt("id", i), nm, f.optLong("size", 0L))
        }
        val pick = pickFile(files, fileIndex) ?: return Result.Failed("No video file in this torrent")
        val resp = get(s, key, "torrents/requestdl?token=${URLEncoder.encode(key, "UTF-8")}&torrent_id=$id&file_id=${pick.index}", auth = false)
        if (resp.optString("success") == "false") {
            return Result.Failed("TorBox: ${extractError(resp)}")
        }
        val dl = resp.optString("data")
        return if (dl.isBlank()) Result.Failed("TorBox returned no download link")
        else Result.Ready(dl, pick.name, pick.size)
    }

    private fun pickFile(files: List<DebridFile>, fileIndex: Int?): DebridFile? =
        files.firstOrNull { fileIndex != null && it.index == fileIndex }
            ?: files.filter { it.name.substringAfterLast('.', "").lowercase() in VIDEO_EXT }.maxByOrNull { it.size }
            ?: files.maxByOrNull { it.size }

    // ---- HTTP helpers ------------------------------------------------------

    private fun urlFor(service: Service, key: String, path: String): String {
        val u = (service.baseUrl + path).toHttpUrl().newBuilder()
        if (service == Service.ALL_DEBRID) u.addQueryParameter("agent", "hikari")
        if (service == Service.PREMIUMIZE) u.addQueryParameter("apikey", key)
        return u.build().toString()
    }

    private fun get(service: Service, key: String, path: String, auth: Boolean = true): JSONObject =
        execute(service, key, Request.Builder().url(urlFor(service, key, path)).get(), auth)

    private fun post(service: Service, key: String, path: String, body: RequestBody): JSONObject =
        execute(service, key, Request.Builder().url(urlFor(service, key, path)).post(body), true)

    private fun execute(service: Service, key: String, b: Request.Builder, auth: Boolean): JSONObject {
        if (auth && service != Service.PREMIUMIZE) {
            b.header("Authorization", "Bearer $key")
        }
        b.header("Accept", "application/json")
        Http.client.newCall(b.build()).execute().use { r ->
            val text = r.body?.string().orEmpty().ifBlank { "{}" }
            val o = runCatching { JSONObject(text) }.getOrElse {
                JSONObject().put("data", text)
            }
            if (!r.isSuccessful) {
                val msg = when (r.code) {
                    401, 403 -> "${service.label}: API key was refused (check it in Extensions → Debrid)"
                    429 -> "${service.label}: too many requests, try again shortly"
                    else -> "${service.label}: ${extractError(o).ifBlank { "HTTP ${r.code}" }}"
                }
                throw DebridException(msg)
            }
            return o
        }
    }

    private fun unwrapData(service: Service, o: JSONObject): JSONObject {
        if (o.optString("status") == "error" || o.optString("success") == "false") {
            throw DebridException("${service.label}: ${extractError(o)}")
        }
        return o.optJSONObject("data") ?: o
    }

    private fun checkPmOk(service: Service, o: JSONObject): JSONObject {
        if (o.optString("status") == "error") {
            throw DebridException("${service.label}: ${extractError(o)}")
        }
        return o
    }

    private fun extractError(o: JSONObject): String {
        val err = o.opt("error")
        return when (err) {
            is JSONObject -> err.optString("message").ifBlank { err.optString("code") }
            is String -> err
            else -> o.optString("detail").ifBlank { o.optString("message") }
        }.ifBlank { "request failed" }
    }

    private fun form(vararg pairs: Pair<String, String>): RequestBody =
        FormBody.Builder().apply {
            pairs.forEach { (k, v) -> add(k, v) }
        }.build()

    private suspend fun waitFor(
        first: JSONObject,
        next: () -> JSONObject,
        done: (JSONObject) -> Boolean,
    ): JSONObject {
        var cur = first
        var waited = 0L
        while (!done(cur) && waited < WAIT_MS) {
            delay(POLL_MS)
            waited += POLL_MS
            cur = next()
        }
        return cur
    }

    private fun isoToEpochSeconds(iso: String): Long = runCatching {
        if (iso.isBlank()) 0L else Instant.parse(iso).epochSecond
    }.getOrDefault(0L)
}
