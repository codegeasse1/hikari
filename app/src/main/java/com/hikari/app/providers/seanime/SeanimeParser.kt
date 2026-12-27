package com.hikari.app.providers.seanime

import android.content.Context
import com.hikari.app.data.Cs3RepoPlugin
import com.hikari.app.data.Logs
import com.hikari.app.data.ProviderConfig
import com.hikari.app.data.ProviderType
import com.hikari.app.net.Http
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.URI

/**
 * Seanime extension manifest & marketplace parser implemented for Hikari's
 * `org.json` + [Cs3RepoPlugin] model.
 *
 * Accepts:
 *  - A single Seanime manifest JSON (`{id, name, type, manifestURI|payloadURI|payload, ...}`)
 *  - A JSON array of manifests
 *  - A marketplace JSON (`{ "name": "...", "extensions": [...] }`)
 */
object SeanimeParser {

    const val ONLINESTREAM = "onlinestream-provider"
    const val TORRENT = "anime-torrent-provider"
    const val MANGA = "manga-provider"
    const val CUSTOM = "custom-source"
    const val PLUGIN = "plugin"
    val TYPES = setOf(ONLINESTREAM, TORRENT, MANGA, CUSTOM, PLUGIN)

    private val ADULT_RE = Regex("""(?i)(18\+|hentai|sukebei|porn|nsfw|\bxxx\b|\bjav\b)""")
    private val UNSAFE_ID_RE = Regex("""[^a-zA-Z0-9._-]""")
    private const val MAX_PLUGINS = 250

    data class ParsedRepo(
        val name: String,
        val plugins: List<Cs3RepoPlugin>,
    )

    fun isSeanimeExtension(o: JSONObject): Boolean {
        val id = o.optString("id")
        val name = o.optString("name")
        val type = o.optString("type")
        return id.isNotBlank() && name.isNotBlank() && type in TYPES &&
            (o.optString("manifestURI").isNotBlank() ||
                o.optString("payloadURI").isNotBlank() ||
                o.optString("payload").isNotBlank())
    }

    fun isAdult(o: JSONObject): Boolean =
        o.optBoolean("isNsfw", false) ||
            o.optBoolean("nsfw", false) ||
            ADULT_RE.containsMatchIn(o.optString("name")) ||
            ADULT_RE.containsMatchIn(o.optString("id"))

    fun accepts(rawJson: String): Boolean = extractObjects(rawJson).isNotEmpty()

    fun parse(rawJson: String, sourceUrl: String): ParsedRepo {
        val trimmed = rawJson.trim()
        val rootObj = runCatching { if (trimmed.startsWith("{")) JSONObject(trimmed) else null }.getOrNull()
        val items = extractObjects(trimmed).take(MAX_PLUGINS)
        val single = rootObj != null && items.size == 1 && isSeanimeExtension(rootObj)
        val plugins = items.mapNotNull { m -> toRepoPlugin(m, sourceUrl, single) }
            .distinctBy { it.url.ifBlank { it.pkg } }
        val repoName = when {
            single -> items[0].optString("name").ifBlank { "Seanime extension" }
            rootObj != null -> rootObj.optString("name").ifBlank { "Seanime extensions" }
            else -> "Seanime extensions"
        }
        return ParsedRepo(repoName, plugins)
    }

    suspend fun fetchRepo(repoUrl: String): kotlin.Result<ParsedRepo> = withContext(Dispatchers.IO) {
        runCatching {
            val raw = Http.get(repoUrl.trim()).use { r ->
                if (!r.isSuccessful) error("HTTP ${r.code}")
                r.body?.string().orEmpty()
            }
            val parsed = parse(raw, repoUrl.trim())
            if (parsed.plugins.isEmpty()) error("No valid Seanime extensions found at URL")
            parsed
        }
    }

    /** Downloads & caches the Seanime manifest + JS/TS payload to `filesDir/seanime_plugins/<safeId>/`. */
    suspend fun installPlugin(context: Context, plugin: Cs3RepoPlugin): kotlin.Result<ProviderConfig> =
        withContext(Dispatchers.IO) {
            runCatching {
                val metaObj = runCatching { JSONObject(plugin.sourceMeta.ifBlank { "{}" }) }.getOrDefault(JSONObject())
                val manifestUrl = plugin.url.trim()
                val manifestObj = if (manifestUrl.startsWith("http", true)) {
                    val raw = Http.get(manifestUrl).use { r ->
                        if (!r.isSuccessful) error("Manifest HTTP ${r.code}")
                        r.body?.string().orEmpty()
                    }
                    val parsed = JSONObject(raw)
                    if (isSeanimeExtension(parsed)) parsed else metaObj
                } else metaObj

                val type = manifestObj.optString("type").ifBlank { plugin.contentKind }
                if (type == PLUGIN) {
                    error("Seanime desktop plugins are not supported — only streaming, torrent, manga, and custom-source extensions.")
                }
                val lang = manifestObj.optString("language").lowercase().trim()
                if (lang.isNotEmpty() && lang !in setOf("javascript", "typescript", "js", "ts")) {
                    error("Seanime extension language '$lang' is not supported (JavaScript/TypeScript only).")
                }
                val rawId = manifestObj.optString("id").ifBlank { plugin.pkg.ifBlank { plugin.name } }
                val safeId = rawId.replace(UNSAFE_ID_RE, "_").take(80).ifBlank { plugin.name.hashCode().toString() }
                val dir = File(context.filesDir, "seanime_plugins/$safeId").apply { mkdirs() }
                val manifestFile = File(dir, "manifest.json")
                manifestFile.writeText(manifestObj.toString())

                val payloadUri = manifestObj.optString("payloadURI").takeIf(String::isNotBlank)?.let {
                    resolveRelative(manifestUrl, it)
                }
                val inlinePayload = manifestObj.optString("payload").takeIf(String::isNotBlank)
                val payloadCode = when {
                    !inlinePayload.isNullOrBlank() -> inlinePayload
                    !payloadUri.isNullOrBlank() -> Http.get(payloadUri).use { r ->
                        if (!r.isSuccessful) error("Payload HTTP ${r.code}")
                        r.body?.string().orEmpty()
                    }
                    else -> error("Seanime manifest has no payload or payloadURI")
                }
                val ext = if (lang.startsWith("t") || payloadUri?.substringBefore('?')?.endsWith(".ts", true) == true) "ts" else "js"
                File(dir, "payload.$ext").writeText(payloadCode)

                val name = manifestObj.optString("name").ifBlank { plugin.name }
                val providerLang = manifestObj.optString("lang").ifBlank { plugin.pluginLang ?: "en" }
                val icon = manifestObj.optString("icon").takeIf(String::isNotBlank)?.let {
                    resolveRelative(manifestUrl, it)
                } ?: plugin.iconUrl
                val isNsfw = isAdult(manifestObj) || plugin.nsfw
                ProviderConfig(
                    id = "seanime|$safeId",
                    name = name,
                    type = ProviderType.SEANIME,
                    url = manifestFile.absolutePath,
                    iconUrl = icon,
                    enabled = true,
                    extra = JSONObject()
                        .put("type", type)
                        .put("manifestUrl", manifestUrl)
                        .put("payloadFile", File(dir, "payload.$ext").absolutePath)
                        .put("isTs", ext == "ts")
                        .toString(),
                    nsfw = isNsfw,
                    lang = providerLang,
                )
            }.onFailure { e ->
                Logs.log("Seanime", "install failed for ${plugin.name}: ${e.message}")
            }
        }

    fun uninstallPlugin(context: Context, idOrUrl: String) {
        val safe = idOrUrl.removePrefix("seanime|").replace(UNSAFE_ID_RE, "_")
        val dir = File(context.filesDir, "seanime_plugins/$safe")
        if (dir.isDirectory) runCatching { dir.deleteRecursively() }
    }

    /** Refreshes installed Seanime extensions once every 24h when auto-update is enabled. */
    suspend fun autoUpdateIfDue(context: Context, store: com.hikari.app.data.AppStore): Int =
        withContext(Dispatchers.IO) {
            val sp = context.getSharedPreferences("seanime_auto_update", Context.MODE_PRIVATE)
            val now = System.currentTimeMillis()
            val last = sp.getLong("last_run_ms", 0L)
            if (now - last < 24L * 3_600_000L) return@withContext 0
            sp.edit().putLong("last_run_ms", now).apply()
            val repos = runCatching { store.repos() }.getOrDefault(emptyList())
                .filter { it.kind == com.hikari.app.data.RepoKind.SEANIME }
            if (repos.isEmpty()) return@withContext 0
            val installed = runCatching { store.providers() }.getOrDefault(emptyList())
                .filter { it.type == ProviderType.SEANIME }
            if (installed.isEmpty()) return@withContext 0
            val installedByManifest = installed.associateBy { cfg ->
                runCatching { JSONObject(cfg.extra.orEmpty()).optString("manifestUrl") }.getOrDefault("")
            }
            var replaced = 0
            for (repo in repos) {
                val parsed = fetchRepo(repo.url).getOrNull() ?: continue
                for (plugin in parsed.plugins) {
                    val cur = installedByManifest[plugin.url.trim()] ?: continue
                    val curVer = runCatching {
                        JSONObject(File(cur.url).readText()).optString("version")
                            .filter { it.isDigit() }.take(6).toIntOrNull() ?: 0
                    }.getOrDefault(0)
                    if (plugin.version <= curVer) continue
                    val res = installPlugin(context, plugin).getOrNull() ?: continue
                    store.updateProviders { list ->
                        list.map { if (it.id == cur.id) res.copy(enabled = cur.enabled) else it }
                    }
                    replaced++
                }
            }
            replaced
        }

    private fun toRepoPlugin(m: JSONObject, sourceUrl: String, single: Boolean): Cs3RepoPlugin? {
        val id = m.optString("id").takeIf(String::isNotBlank) ?: return null
        val name = m.optString("name").takeIf(String::isNotBlank) ?: return null
        val type = m.optString("type")
        val manifest = m.optString("manifestURI").takeIf(String::isNotBlank)?.let { resolveRelative(sourceUrl, it) }
            ?: if (single) sourceUrl else ""
        val icon = m.optString("icon").takeIf(String::isNotBlank)?.let { resolveRelative(manifest.ifBlank { sourceUrl }, it) }
        val ver = m.optString("version").filter { it.isDigit() }.take(6).toIntOrNull() ?: 1
        val author = m.optString("author").takeIf(String::isNotBlank)
        val desc = m.optString("description").ifBlank { type.replace('-', ' ') }
        return Cs3RepoPlugin(
            name = name,
            description = desc,
            url = manifest.ifBlank { sourceUrl },
            iconUrl = icon,
            authors = listOfNotNull(author),
            version = ver,
            tvTypes = listOf(type),
            contentKind = type,
            pluginLang = m.optString("lang").takeIf(String::isNotBlank),
            pkg = id.replace(UNSAFE_ID_RE, "_"),
            sourceMeta = m.toString(),
            nsfw = isAdult(m),
        )
    }

    private fun extractObjects(raw: String): List<JSONObject> {
        val trimmed = raw.trim()
        val out = mutableListOf<JSONObject>()
        runCatching {
            when {
                trimmed.startsWith("[") -> {
                    val arr = JSONArray(trimmed)
                    for (i in 0 until arr.length()) arr.optJSONObject(i)?.takeIf(::isSeanimeExtension)?.let(out::add)
                }
                trimmed.startsWith("{") -> {
                    val o = JSONObject(trimmed)
                    if (isSeanimeExtension(o)) {
                        out += o
                    } else {
                        val arr = o.optJSONArray("extensions")
                        if (arr != null) {
                            for (i in 0 until arr.length()) arr.optJSONObject(i)?.takeIf(::isSeanimeExtension)?.let(out::add)
                        }
                    }
                }
            }
        }
        return out
    }

    fun resolveRelative(base: String, ref: String): String {
        val r = ref.trim()
        if (r.startsWith("http://", true) || r.startsWith("https://", true)) return r
        return runCatching { URI(base).resolve(r).toString() }.getOrDefault(r)
    }
}
