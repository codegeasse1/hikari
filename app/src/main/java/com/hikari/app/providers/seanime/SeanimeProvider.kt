package com.hikari.app.providers.seanime

import android.content.Context
import com.dokar.quickjs.QuickJs
import com.dokar.quickjs.binding.function
import com.hikari.app.HikariApp
import com.hikari.app.data.CatalogRef
import com.hikari.app.data.Episode
import com.hikari.app.data.Logs
import com.hikari.app.data.MediaItem
import com.hikari.app.data.MediaType
import com.hikari.app.data.ProviderConfig
import com.hikari.app.data.ProviderType
import com.hikari.app.data.StreamSource
import com.hikari.app.data.SubtitleSource
import com.hikari.app.debrid.DebridManager
import com.hikari.app.net.Http
import com.hikari.app.providers.ContentProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Full QuickJS-backed Seanime extension provider (`ProviderType.SEANIME`).
 *
 * Uses Hikari's existing `com.dokar.quickjs.QuickJs` runtime with
 * `assets/js/seanime_runtime.js` (+ `seanime_ts.js` for TypeScript extensions)
 * and Hikari's bundled `assets/nuvio/cheerio.js` (patched for standard JS cheerio
 * without requiring native DOM handle arrays).
 *
 * Supports:
 *  - `onlinestream-provider` (`search`, `findEpisodes`, `findEpisodeServer`)
 *  - `anime-torrent-provider` (`smartSearch` → fallback `search`, auto-unrestricted
 *    through [DebridManager] when configured)
 *  - `manga-provider` (`search`, `findChapters`, `findChapterPages`)
 *  - `custom-source` (catalog/search + delegates episodes/streams to installed
 *    Seanime `onlinestream-provider` extensions when it defines none itself)
 *  - `userConfig.fields` preferences (`__SEA_PREFS` + `{{name}}` substitution)
 *  - Exact 7-arg `crypto_cipher` contract (`[enc|dec, AES, CBC|ECB, Pkcs7|NoPadding, keyHex, ivHex, dataHex]`)
 *  - Desktop-only `ChromeDP` calls reject cleanly with a clear error message.
 */
class SeanimeProvider(override val config: ProviderConfig) : ContentProvider {

    data class ConfigField(
        val name: String,
        val label: String,
        val type: String, // text | switch | select
        val default: String,
        val options: List<Pair<String, String>> = emptyList(),
    )

    private val meta: JSONObject by lazy {
        runCatching { JSONObject(config.extra.orEmpty().ifBlank { "{}" }) }.getOrDefault(JSONObject())
    }
    private val extType: String get() = meta.optString("type").ifBlank { SeanimeParser.ONLINESTREAM }
    private val isTs: Boolean get() = meta.optBoolean("isTs", false)

    override val settingsAvailable: Boolean get() = configFields(config).isNotEmpty()
    override val searchOnly: Boolean get() = true

    override suspend fun catalogs(): List<CatalogRef> = listOf(
        CatalogRef(config.id, if (extType == SeanimeParser.MANGA) MediaType.SERIES else MediaType.SERIES, "search_hint", config.name, if (extType == SeanimeParser.MANGA) "manga" else "series"),
    )

    override suspend fun getCatalog(ref: CatalogRef, page: Int): List<MediaItem> = emptyList()

    override suspend fun search(query: String, page: Int): List<MediaItem> = withContext(Dispatchers.IO) {
        if (query.isBlank() || page > 1) return@withContext emptyList()
        if (extType == SeanimeParser.TORRENT) return@withContext emptyList()
        val raw = runCatching {
            if (extType == SeanimeParser.MANGA) {
                invoke("search", JSONArray().put(JSONObject().put("query", query.trim())))
            } else {
                val opts = JSONObject().put("query", query.trim()).put("dub", false).put("year", 0)
                invoke("search", JSONArray().put(opts))
            }
        }.onFailure { e ->
            catalogErrors[config.id] = e.message ?: "Seanime search failed"
            Logs.log("Seanime", "${config.name} search failed: ${e.message}")
        }.getOrNull() ?: return@withContext emptyList()
        catalogErrors.remove(config.id)
        val arr = parseJsonArray(raw) ?: return@withContext emptyList()
        (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val id = o.optString("id").takeIf(String::isNotBlank) ?: return@mapNotNull null
            val title = o.optString("title").takeIf(String::isNotBlank) ?: return@mapNotNull null
            val fmt = o.optString("format").ifBlank { o.optString("type") }.lowercase()
            val mediaType = when {
                fmt == "movie" || fmt == "film" -> MediaType.MOVIE
                else -> MediaType.SERIES
            }
            MediaItem(
                providerId = config.id,
                id = id,
                title = title,
                type = mediaType,
                posterUrl = o.optString("image").ifBlank { o.optString("coverImage") }.ifBlank { null },
                rawType = extType,
            )
        }
    }

    override suspend fun getMeta(item: MediaItem): MediaItem = item

    override suspend fun getEpisodes(item: MediaItem): List<Episode>? = withContext(Dispatchers.IO) {
        if (extType == SeanimeParser.TORRENT) return@withContext null
        if (extType == SeanimeParser.MANGA) {
            val raw = runCatching { invoke("findChapters", JSONArray().put(item.id)) }
                .onFailure { e -> Logs.log("Seanime", "${config.name} findChapters failed: ${e.message}") }
                .getOrNull() ?: return@withContext null
            val arr = parseJsonArray(raw) ?: return@withContext null
            return@withContext (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val cid = o.optString("id").takeIf(String::isNotBlank) ?: return@mapNotNull null
                val chNumFloat = o.optString("chapter").toFloatOrNull()
                    ?: o.optInt("number", i + 1).takeIf { it > 0 }?.toFloat()
                    ?: (i + 1).toFloat()
                val num = chNumFloat.toInt().coerceAtLeast(1)
                chNumFloat to Episode(
                    number = num,
                    id = JSONObject().put("id", cid).put("url", o.optString("url")).put("chapter", o.optString("chapter")).toString(),
                    name = o.optString("title").ifBlank { "Chapter ${o.optString("chapter").ifBlank { "$num" }}" },
                    season = 1,
                )
            }.sortedBy { it.first }.map { it.second }
        }
        val own = runCatching { invoke("findEpisodes", JSONArray().put(item.id)) }
            .onFailure { e -> Logs.log("Seanime", "${config.name} findEpisodes failed: ${e.message}") }
            .getOrNull()
        val arr = own?.let(::parseJsonArray)
        if (arr != null && arr.length() > 0) {
            return@withContext (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val eid = o.optString("id").takeIf(String::isNotBlank) ?: return@mapNotNull null
                val num = o.optInt("number", i + 1).takeIf { it > 0 } ?: (i + 1)
                Episode(
                    number = num,
                    id = JSONObject().put("id", eid).put("number", num).put("url", o.optString("url")).toString(),
                    name = o.optString("title").ifBlank { null },
                    image = o.optString("image").ifBlank { null },
                    season = 1,
                )
            }
        }
        // Custom sources delegate episode lookup to installed Seanime streaming extensions,
        // and fall back to installed Seanime manga extensions when no video match exists.
        if (extType == SeanimeParser.CUSTOM) {
            delegateCustomEpisodes(item)?.let { return@withContext it }
            return@withContext delegateCustomMangaChapters(item)
        }
        null
    }

    override suspend fun getStreams(item: MediaItem, episode: Episode?): List<StreamSource> = withContext(Dispatchers.IO) {
        streamErrors.remove(config.id)
        if (extType == SeanimeParser.TORRENT) {
            return@withContext resolveTorrentStreams(item, episode)
        }
        if (extType == SeanimeParser.MANGA) {
            return@withContext resolveMangaPages(episode)
        }
        // If this episode came from a delegated custom-source streaming extension, route straight to it.
        if (extType == SeanimeParser.CUSTOM) {
            val epObj = runCatching { JSONObject(episode?.id.orEmpty()) }.getOrNull()
            val delegateId = epObj?.optString("__delegateProviderId").orEmpty()
            if (delegateId.isNotBlank()) {
                val target = runCatching { HikariApp.instance.providers.byId(delegateId) }.getOrNull()
                if (target != null) return@withContext target.getStreams(item, episode)
            }
        }
        val epObj = runCatching { JSONObject(episode?.id.orEmpty()) }.getOrElse {
            JSONObject().put("id", episode?.id ?: item.id).put("number", episode?.number ?: 1)
        }
        val serverNames = discoverServers()
        val out = mutableListOf<StreamSource>()
        for (srv in serverNames) {
            val raw = runCatching {
                invoke("findEpisodeServer", JSONArray().put(epObj).put(srv))
            }.onFailure { e ->
                Logs.log("Seanime", "${config.name} server '$srv' failed: ${e.message}")
            }.getOrNull() ?: continue
            val o = runCatching { JSONObject(raw) }.getOrNull() ?: continue
            val baseHeaders = jsonToMap(o.optJSONObject("headers"))
            val sources = o.optJSONArray("videoSources") ?: continue
            for (i in 0 until sources.length()) {
                val vs = sources.optJSONObject(i) ?: continue
                val url = vs.optString("url").takeIf { it.startsWith("http", true) } ?: continue
                val subs = mutableListOf<SubtitleSource>()
                val sArr = vs.optJSONArray("subtitles") ?: JSONArray()
                for (j in 0 until sArr.length()) {
                    val sub = sArr.optJSONObject(j) ?: continue
                    val su = sub.optString("url").takeIf { it.startsWith("http", true) } ?: continue
                    subs += SubtitleSource(url = su, lang = sub.optString("language").ifBlank { sub.optString("lang").ifBlank { "en" } })
                }
                val q = vs.optString("quality").ifBlank { "Auto" }
                val type = vs.optString("type")
                val hdrs = baseHeaders + jsonToMap(vs.optJSONObject("headers"))
                out += StreamSource(
                    name = "${config.name} · $srv · $q",
                    url = url,
                    headers = hdrs,
                    subtitles = subs,
                    isM3u8 = type.equals("m3u8", true) || url.contains(".m3u8", true),
                    isMpd = type.equals("mpd", true) || url.contains(".mpd", true),
                )
            }
        }
        if (out.isEmpty() && extType == SeanimeParser.CUSTOM) {
            val delegated = delegateCustomStreams(item, episode)
            if (delegated.isNotEmpty()) return@withContext delegated
        }
        if (out.isEmpty()) streamErrors[config.id] = "No streams returned by ${config.name}"
        out
    }

    private suspend fun resolveMangaPages(episode: Episode?): List<StreamSource> {
        val cid = runCatching {
            val o = JSONObject(episode?.id.orEmpty())
            o.optString("id").ifBlank { episode?.id.orEmpty() }
        }.getOrDefault(episode?.id.orEmpty())
        if (cid.isBlank()) return emptyList()
        val raw = runCatching { invoke("findChapterPages", JSONArray().put(cid)) }
            .onFailure { e ->
                streamErrors[config.id] = e.message ?: "Failed to load chapter pages"
                Logs.log("Seanime", "${config.name} findChapterPages failed: ${e.message}")
            }
            .getOrNull() ?: return emptyList()
        val arr = parseJsonArray(raw) ?: return emptyList()
        val out = mutableListOf<StreamSource>()
        for (i in 0 until arr.length()) {
            val p = arr.optJSONObject(i) ?: continue
            val url = p.optString("url").takeIf { it.startsWith("http", true) } ?: continue
            val idx = p.optInt("index", i)
            out += StreamSource(
                name = "${config.name} · Page ${idx + 1}",
                url = url,
                headers = jsonToMap(p.optJSONObject("headers")),
            )
        }
        return out
    }

    private suspend fun resolveTorrentStreams(item: MediaItem, episode: Episode?): List<StreamSource> {
        val mediaObj = JSONObject()
            .put("id", 0)
            .put("romajiTitle", item.title)
            .put("englishTitle", item.title)
            .put("format", if (item.type == MediaType.MOVIE) "MOVIE" else "TV")
            .put("startDate", JSONObject().put("year", item.year ?: 0))
        val smartOpts = JSONObject()
            .put("media", mediaObj)
            .put("episodeNumber", episode?.number ?: 1)
            .put("query", item.title)
            .put("batch", false)
            .put("resolution", "")
            .put("bestReleases", false)
        // Prefer Seanime's official `smartSearch`, falling back to `search` when unsupported.
        val raw = runCatching { invoke("smartSearch", JSONArray().put(smartOpts)) }.getOrNull()
            ?: runCatching { invoke("search", JSONArray().put(JSONObject().put("query", item.title).put("media", mediaObj))) }.getOrNull()
            ?: return emptyList()
        val arr = parseJsonArray(raw) ?: return emptyList()
        val torrents = mutableListOf<StreamSource>()
        for (i in 0 until minOf(arr.length(), 15)) {
            val t = arr.optJSONObject(i) ?: continue
            val magnet = t.optString("magnetLink").ifBlank { t.optString("downloadUrl") }
            val hash = t.optString("infoHash").takeIf(String::isNotBlank)
            if (magnet.isBlank() && hash == null) continue
            val name = t.optString("name").ifBlank { "Torrent ${i + 1}" }
            val res = t.optString("resolution").takeIf(String::isNotBlank)?.let { " · $it" }.orEmpty()
            val fileIdx = if (t.has("fileIndex")) t.optInt("fileIndex", -1).takeIf { it >= 0 } else null
            torrents += StreamSource(
                name = "${config.name}$res · $name".take(90),
                url = magnet.ifBlank { "magnet:?xt=urn:btih:$hash" },
                isTorrent = true,
                infoHash = hash,
                fileIdx = fileIdx,
            )
        }
        return if (DebridManager.isConfigured()) DebridManager.unrestrictStreams(torrents) else torrents
    }

    private suspend fun delegateCustomEpisodes(item: MediaItem): List<Episode>? {
        val helpers = installedSeanimeVideoProviders()
        for (helper in helpers) {
            val hits = runCatching { helper.search(item.searchTitle, 1) }.getOrDefault(emptyList())
            val best = hits.firstOrNull { it.title.equals(item.title, true) } ?: hits.firstOrNull() ?: continue
            val eps = runCatching { helper.getEpisodes(best) }.getOrNull().orEmpty()
            if (eps.isNotEmpty()) {
                return eps.map { ep ->
                    val tagged = runCatching {
                        JSONObject(ep.id).put("__delegateProviderId", helper.config.id).toString()
                    }.getOrElse {
                        JSONObject().put("id", ep.id).put("__delegateProviderId", helper.config.id).toString()
                    }
                    ep.copy(id = tagged)
                }
            }
        }
        return null
    }

    private suspend fun delegateCustomStreams(item: MediaItem, episode: Episode?): List<StreamSource> {
        val helpers = installedSeanimeVideoProviders()
        for (helper in helpers) {
            val hits = runCatching { helper.search(item.searchTitle, 1) }.getOrDefault(emptyList())
            val best = hits.firstOrNull { it.title.equals(item.title, true) } ?: hits.firstOrNull() ?: continue
            val eps = runCatching { helper.getEpisodes(best) }.getOrNull().orEmpty()
            val match = if (episode != null) eps.firstOrNull { it.number == episode.number } else eps.firstOrNull()
            val streams = runCatching { helper.getStreams(best, match ?: episode) }.getOrDefault(emptyList())
            if (streams.isNotEmpty()) return streams
        }
        return emptyList()
    }

    private suspend fun delegateCustomMangaChapters(item: MediaItem): List<Episode>? {
        val helpers = installedSeanimeMangaProviders()
        for (helper in helpers) {
            val hits = runCatching { helper.search(item.searchTitle, 1) }.getOrDefault(emptyList())
            val best = hits.firstOrNull { it.title.equals(item.title, true) } ?: hits.firstOrNull() ?: continue
            val chs = runCatching { helper.getEpisodes(best) }.getOrNull().orEmpty()
            if (chs.isNotEmpty()) {
                return chs.map { ch ->
                    val tagged = runCatching {
                        JSONObject(ch.id).put("__delegateProviderId", helper.config.id).toString()
                    }.getOrElse {
                        JSONObject().put("id", ch.id).put("__delegateProviderId", helper.config.id).toString()
                    }
                    ch.copy(id = tagged)
                }
            }
        }
        return null
    }

    private fun installedSeanimeMangaProviders(): List<ContentProvider> {
        val pm = runCatching { HikariApp.instance.providers }.getOrNull() ?: return emptyList()
        return pm.providers.value.filter { p ->
            p.config.id != config.id &&
                p.config.enabled &&
                isMangaExtension(p.config)
        }
    }

    private fun installedSeanimeVideoProviders(): List<ContentProvider> {
        val pm = runCatching { HikariApp.instance.providers }.getOrNull() ?: return emptyList()
        return pm.providers.value.filter { p ->
            p.config.id != config.id &&
                p.config.enabled &&
                p.config.type == ProviderType.SEANIME &&
                runCatching { JSONObject(p.config.extra.orEmpty()).optString("type") == SeanimeParser.ONLINESTREAM }.getOrDefault(false)
        }
    }

    private suspend fun discoverServers(): List<String> {
        val raw = runCatching { invoke("getSettings", JSONArray()) }.getOrNull() ?: return listOf("default")
        val o = runCatching { JSONObject(raw) }.getOrNull() ?: return listOf("default")
        val arr = o.optJSONArray("episodeServers") ?: return listOf("default")
        val list = (0 until arr.length()).mapNotNull { arr.optString(it).takeIf(String::isNotBlank) }
        return list.ifEmpty { listOf("default") }
    }

    private suspend fun invoke(method: String, args: JSONArray): String? = withContext(Dispatchers.IO) {
        val app = runCatching { HikariApp.instance }.getOrNull() ?: return@withContext null
        val payloadPath = meta.optString("payloadFile").ifBlank {
            File(File(config.url).parentFile, if (isTs) "payload.ts" else "payload.js").absolutePath
        }
        val payloadFile = File(payloadPath)
        if (!payloadFile.isFile) error("Seanime payload file missing")
        val userPrefValues = loadPrefValues(app, config)
        var rawCode = payloadFile.readText()
        // Substitute Seanime `{{name}}` config placeholders before execution.
        if ("{{" in rawCode && userPrefValues.isNotEmpty()) {
            userPrefValues.forEach { (k, v) -> rawCode = rawCode.replace("{{$k}}", v) }
        }
        val kvPrefs = app.getSharedPreferences("sea_kv_${config.id.hashCode()}", Context.MODE_PRIVATE)
        val qjs = QuickJs.create(jobDispatcher = Dispatchers.Default)
        try {
            qjs.evaluationTimeoutMillis = 20_000L
            var resultJson: String? = null
            var errMsg: String? = null
            qjs.function("__result") { a -> resultJson = a.getOrNull(0)?.toString(); "" }
            qjs.function("__error") { a -> errMsg = a.getOrNull(0)?.toString() ?: "Seanime JS error"; "" }
            qjs.function("__seaFetch") { a ->
                val url = a.getOrNull(0)?.toString().orEmpty()
                val reqMethod = a.getOrNull(1)?.toString()?.uppercase() ?: "GET"
                val hdrJson = a.getOrNull(2)?.toString() ?: "{}"
                val body = a.getOrNull(3)?.toString()
                execFetch(url, reqMethod, hdrJson, body)
            }
            qjs.function("__seaHost") { a ->
                val ch = a.getOrNull(0)?.toString().orEmpty()
                val argArr = runCatching { JSONArray(a.getOrNull(1)?.toString() ?: "[]") }.getOrDefault(JSONArray())
                handleHostChannel(ch, argArr, kvPrefs)
            }

            // Inject userConfig preferences (`globalThis.__SEA_PREFS`).
            val prefsJson = JSONObject().apply {
                userPrefValues.forEach { (k, v) -> put(k, v) }
            }.toString()
            qjs.evaluate<Any?>("globalThis.__SEA_PREFS = $prefsJson;", "sea_prefs.js", false)

            qjs.evaluate<Any?>(PRELUDE_JS, "sea_prelude.js", false)
            runCatching {
                qjs.evaluate<Any?>("var module = { exports: {} }; var exports = module.exports;", "cjs_shim.js", false)
                val cheerio = app.assets.open("nuvio/cheerio.js").bufferedReader().use { it.readText() }
                qjs.evaluate<Any?>(cheerio, "cheerio.js", false)
                qjs.evaluate<Any?>("globalThis.cheerio = (module && module.exports) ? module.exports : globalThis.cheerio;", "cheerio_export.js", false)
            }
            val runtime = app.assets.open("js/seanime_runtime.js").bufferedReader().use { it.readText() }
            qjs.evaluate<Any?>(runtime, "seanime_runtime.js", false)

            val jsCode = if (isTs || payloadPath.endsWith(".ts", true)) {
                val tsStrip = runCatching {
                    app.assets.open("js/seanime_ts.js").bufferedReader().use { it.readText() }
                }.getOrNull()
                if (tsStrip != null) {
                    qjs.evaluate<Any?>(tsStrip, "seanime_ts.js", false)
                    val stripCall = "globalThis.__seaStripTypes(${JSONObject.quote(rawCode)});"
                    qjs.evaluate<String?>(stripCall, "strip_ts.js", false) ?: rawCode
                } else rawCode
            } else rawCode

            val cleaned = jsCode
                .replace(Regex("""(^|\n)\s*export\s+default\s+"""), "$1")
                .replace(Regex("""(^|\n)\s*export\s+"""), "$1")
                .replace(Regex("""(^|\n)\s*import\s+[^;\n]*?from\s+['"][^'"\n]+['"]\s*;?"""), "$1")
            qjs.evaluate<Any?>(cleaned, payloadFile.name, false)

            qjs.evaluate<Any?>(
                "globalThis.__invokeSea(${JSONObject.quote(method)}, ${JSONObject.quote(args.toString())});",
                "invoke_$method.js",
                false,
            )
            if (errMsg != null) error(errMsg!!)
            resultJson
        } finally {
            runCatching { qjs.close() }
        }
    }

    private fun execFetch(url: String, method: String, headersJson: String, body: String?): String = runCatching {
        val b = Request.Builder().url(url)
        val hdrObj = runCatching { JSONObject(headersJson) }.getOrNull()
        hdrObj?.keys()?.forEach { k ->
            val v = hdrObj.optString(k)
            if (k.isNotBlank() && v.isNotBlank()) b.header(k, v)
        }
        val ct = hdrObj?.optString("Content-Type").orEmpty().ifBlank { "application/json" }
        when (method) {
            "GET" -> b.get()
            "HEAD" -> b.head()
            "DELETE" -> if (!body.isNullOrEmpty()) b.delete(body.toRequestBody(ct.toMediaType())) else b.delete()
            else -> b.method(method, (body ?: "").toRequestBody(ct.toMediaType()))
        }
        Http.client.newCall(b.build()).execute().use { r ->
            val respHeaders = JSONObject()
            r.headers.names().forEach { n -> respHeaders.put(n.lowercase(), r.header(n).orEmpty()) }
            JSONObject()
                .put("ok", r.isSuccessful)
                .put("status", r.code)
                .put("statusText", r.message)
                .put("url", r.request.url.toString())
                .put("redirected", r.priorResponse != null)
                .put("headers", respHeaders)
                .put("body", r.body?.string().orEmpty())
                .toString()
        }
    }.getOrElse { e ->
        JSONObject()
            .put("ok", false)
            .put("status", 0)
            .put("statusText", e.message ?: "network error")
            .put("url", url)
            .put("headers", JSONObject())
            .put("body", "")
            .toString()
    }

    private fun handleHostChannel(ch: String, args: JSONArray, prefs: android.content.SharedPreferences): String = when (ch) {
        "kv_get" -> prefs.getString(args.optString(0), "") ?: ""
        "kv_set" -> { prefs.edit().putString(args.optString(0), args.optString(1)).apply(); "" }
        "kv_delete" -> { prefs.edit().remove(args.optString(0)).apply(); "" }
        "kv_keys" -> JSONArray(prefs.all.keys.toList()).toString()
        "crypto_hash" -> runCatching {
            val algo = when (args.optString(0).uppercase()) {
                "MD5" -> "MD5"
                "SHA256", "SHA-256" -> "SHA-256"
                "SHA512", "SHA-512" -> "SHA-512"
                else -> "SHA-1"
            }
            val bytes = hexToBytes(args.optString(1))
            MessageDigest.getInstance(algo).digest(bytes).joinToString("") { "%02x".format(it) }
        }.getOrDefault("")
        // Exact 7-arg contract from seanime_runtime.js:
        // [op ("enc"|"dec"), algo ("AES"), mode ("CBC"|"ECB"), padding ("Pkcs7"|"NoPadding"), keyHex, ivHex, dataHex]
        "crypto_cipher" -> runCatching {
            val op = args.optString(0)
            val algo = args.optString(1).ifBlank { "AES" }.uppercase()
            val mode = args.optString(2).ifBlank { "CBC" }.uppercase()
            val padRaw = args.optString(3).ifBlank { "Pkcs7" }.lowercase()
            val pad = if ("no" in padRaw) "NoPadding" else "PKCS5Padding"
            val keyBytes = hexToBytes(args.optString(4))
            val ivBytes = hexToBytes(args.optString(5))
            val dataBytes = hexToBytes(args.optString(6))
            val cipher = Cipher.getInstance("$algo/$mode/$pad")
            val cipherMode = if (op.equals("dec", true) || op.equals("decrypt", true)) Cipher.DECRYPT_MODE else Cipher.ENCRYPT_MODE
            if (mode == "ECB" || ivBytes.isEmpty()) {
                cipher.init(cipherMode, SecretKeySpec(keyBytes, algo))
            } else {
                cipher.init(cipherMode, SecretKeySpec(keyBytes, algo), IvParameterSpec(ivBytes))
            }
            cipher.doFinal(dataBytes).joinToString("") { "%02x".format(it) }
        }.getOrDefault("")
        // Bundled JS cheerio reads `el.attribs` directly in seanime_runtime.js without calling dom_attrs.
        "dom_attrs" -> "{}"
        else -> ""
    }

    private fun hexToBytes(hex: String): ByteArray {
        val clean = hex.filter { it.isDigit() || it in 'a'..'f' || it in 'A'..'F' }
        val even = if (clean.length % 2 == 1) "0$clean" else clean
        return ByteArray(even.length / 2) { i -> even.substring(i * 2, i * 2 + 2).toInt(16).toByte() }
    }

    private fun parseJsonArray(raw: String): JSONArray? = runCatching {
        val t = raw.trim()
        if (t.startsWith("[")) JSONArray(t)
        else JSONObject(t).optJSONArray("results") ?: JSONObject(t).optJSONArray("episodes")
    }.getOrNull()

    private fun jsonToMap(o: JSONObject?): Map<String, String> {
        if (o == null) return emptyMap()
        val m = LinkedHashMap<String, String>()
        o.keys().forEach { k ->
            val v = o.optString(k)
            if (k.isNotBlank() && v.isNotBlank()) m[k] = v
        }
        return m
    }

    companion object {
        val streamErrors = ConcurrentHashMap<String, String>()
        val catalogErrors = ConcurrentHashMap<String, String>()

        fun isMangaExtension(config: ProviderConfig): Boolean {
            if (config.type != ProviderType.SEANIME) return false
            return runCatching {
                val o = JSONObject(config.extra.orEmpty())
                val t = o.optString("type")
                when (t) {
                    SeanimeParser.MANGA -> true
                    SeanimeParser.CUSTOM -> {
                        if (o.has("supportsManga")) o.optBoolean("supportsManga", false)
                        else Regex("""(?i)\b(manga|manhwa|manhua|webtoon|comic)\b""").containsMatchIn("${config.name} ${config.id}")
                    }
                    else -> false
                }
            }.getOrDefault(false)
        }

        private fun prefsName(config: ProviderConfig): String = "sea_prefs_${config.id.hashCode()}"

        fun configFields(config: ProviderConfig): List<ConfigField> = runCatching {
            val manifestFile = File(config.url)
            if (!manifestFile.isFile) return emptyList()
            val uc = JSONObject(manifestFile.readText()).optJSONObject("userConfig") ?: return emptyList()
            val arr = uc.optJSONArray("fields") ?: return emptyList()
            val out = mutableListOf<ConfigField>()
            for (i in 0 until arr.length()) {
                val f = arr.optJSONObject(i) ?: continue
                val name = f.optString("name").takeIf(String::isNotBlank) ?: continue
                val type = f.optString("type").ifBlank { "text" }
                val def = f.optString("default").ifBlank { if (type == "switch") "false" else "" }
                val opts = mutableListOf<Pair<String, String>>()
                val oArr = f.optJSONArray("options")
                if (oArr != null) {
                    for (j in 0 until oArr.length()) {
                        val el = oArr.opt(j)
                        when (el) {
                            is JSONObject -> {
                                val v = el.optString("value").ifBlank { el.optString("label") }
                                if (v.isNotBlank()) opts += v to el.optString("label").ifBlank { v }
                            }
                            is String -> if (el.isNotBlank()) opts += el to el
                        }
                    }
                }
                out += ConfigField(name, f.optString("label").ifBlank { name }, type, def, opts)
            }
            out.distinctBy { it.name }
        }.getOrDefault(emptyList())

        fun loadPrefValues(context: Context, config: ProviderConfig): Map<String, String> {
            val fields = configFields(config)
            if (fields.isEmpty()) return emptyMap()
            val sp = context.getSharedPreferences(prefsName(config), Context.MODE_PRIVATE)
            return fields.associate { f ->
                f.name to (sp.getString(f.name, null) ?: f.default)
            }
        }

        fun savePrefValues(context: Context, config: ProviderConfig, values: Map<String, String>) {
            val ed = context.getSharedPreferences(prefsName(config), Context.MODE_PRIVATE).edit()
            values.forEach { (k, v) -> ed.putString(k, v) }
            ed.apply()
        }

        private val PRELUDE_JS = """
            (function(G) {
              G.sendMessage = function(ch, argsJson) { return __seaHost(String(ch), String(argsJson || "[]")); };
              G.__errText = function(e) { return e && e.message ? String(e.message) : String(e); };
              if (!G.btoa) {
                var chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/=";
                G.btoa = function(input) {
                  var str = String(input), out = "", i = 0;
                  while (i < str.length) {
                    var c1 = str.charCodeAt(i++) & 255;
                    var c2 = i < str.length ? str.charCodeAt(i++) & 255 : NaN;
                    var c3 = i < str.length ? str.charCodeAt(i++) & 255 : NaN;
                    var e1 = c1 >> 2, e2 = ((c1 & 3) << 4) | (isNaN(c2) ? 0 : c2 >> 4);
                    var e3 = isNaN(c2) ? 64 : (((c2 & 15) << 2) | (isNaN(c3) ? 0 : c3 >> 6));
                    var e4 = isNaN(c3) ? 64 : (c3 & 63);
                    out += chars.charAt(e1) + chars.charAt(e2) + chars.charAt(e3) + chars.charAt(e4);
                  }
                  return out;
                };
              }
              if (!G.atob) {
                var chars2 = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/=";
                G.atob = function(input) {
                  var str = String(input).replace(/=+$/, ""), out = "";
                  for (var bc = 0, bs = 0, buf, idx = 0; (buf = str.charAt(idx++));) {
                    var i = chars2.indexOf(buf);
                    if (i === -1) continue;
                    bs = bc % 4 ? bs * 64 + i : i;
                    if (bc++ % 4) out += String.fromCharCode(255 & bs >> (-2 * bc & 6));
                  }
                  return out;
                };
              }
              G.fetch = function(url, init) {
                init = init || {};
                var raw = __seaFetch(String(url), String(init.method || "GET"), JSON.stringify(init.headers || {}), init.body !== undefined ? String(init.body) : "");
                var r = JSON.parse(raw || "{}");
                var hdrs = r.headers || {};
                return Promise.resolve({
                  ok: !!r.ok,
                  status: r.status || 0,
                  statusText: r.statusText || "",
                  url: r.url || String(url),
                  redirected: !!r.redirected,
                  headers: { forEach: function(cb) { Object.keys(hdrs).forEach(function(k) { cb(hdrs[k], k); }); } },
                  text: function() { return Promise.resolve(String(r.body || "")); },
                  json: function() { return Promise.resolve(JSON.parse(r.body || "null")); }
                });
              };
            })(globalThis);
        """.trimIndent()
    }
}
