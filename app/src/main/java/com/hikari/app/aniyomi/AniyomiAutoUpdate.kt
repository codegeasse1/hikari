package com.hikari.app.aniyomi

import com.hikari.app.HikariApp
import com.hikari.app.data.AppStore
import com.hikari.app.data.Cs3RepoPlugin
import com.hikari.app.data.Logs
import com.hikari.app.data.ProviderType
import com.hikari.app.data.RepoKind
import com.hikari.app.data.SourceUrls
import com.hikari.app.net.Http
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/**
 * Silent auto-update for Aniyomi/Mihon extensions.
 *
 * The Extensions screen has always compared an installed extension's
 * versionCode with the repo index and shown an Update button; this does the
 * same comparison headlessly and installs the newer build through the exact
 * same [AniyomiExtensionManager.install] path the button uses (signature/feature
 * validation included). A failed trial is rolled back to the previous bytes so
 * a bad publish can never break a working extension.
 */
object AniyomiAutoUpdate {

    private const val TAG = "AniyomiAutoUpdate"

    /** Check at most twice a day. A manual Update is never rate-limited. */
    private const val INTERVAL_MS = 12L * 60 * 60 * 1000

    /** Do not rewrite the whole extension library in one launch. */
    private const val MAX_UPDATES_PER_RUN = 6

    /** Same ceiling as the installer. */
    private const val MAX_BYTES = 60 * 1024 * 1024

    private const val RUN_BUDGET_MS = 8L * 60 * 1000

    private const val INDEX_TIMEOUT_SEC = 60L

    suspend fun runIfDue(app: HikariApp, store: AppStore): Int = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val last = runCatching { store.aniyomiAutoUpdateAt() }.getOrDefault(0L)
        if (last > 0 && now - last < INTERVAL_MS) return@withContext 0
        val updated = withTimeoutOrNull(RUN_BUDGET_MS) { run(app, store) } ?: 0
        runCatching { store.setAniyomiAutoUpdateAt(now) }
        updated
    }

    private suspend fun run(app: HikariApp, store: AppStore): Int {
        val installed = LinkedHashMap<String, String>()
        for (p in runCatching { store.providers() }.getOrDefault(emptyList())) {
            if (p.type != ProviderType.ANIYOMI) continue
            val source = p.extra ?: continue
            if (!source.startsWith("http")) continue
            if (p.url.isBlank() || !File(p.url).isFile) continue
            installed.putIfAbsent(p.url, source)
        }
        if (installed.isEmpty()) return 0

        val repos = runCatching { store.repos() }.getOrDefault(emptyList())
            .filter { it.kind == RepoKind.ANIYOMI && it.url.startsWith("http") }
        if (repos.isEmpty()) return 0

        // Served plugin URL -> its index entry (which carries versionCode).
        val served = ConcurrentHashMap<String, Cs3RepoPlugin>()
        val ambiguous = ConcurrentHashMap.newKeySet<String>()
        coroutineScope {
            val gate = Semaphore(2)
            repos.map { repo ->
                async {
                    gate.withPermit {
                        for (plugin in fetchIndexPlugins(repo.url)) {
                            for (key in SourceUrls.matchKeys(plugin.url)) {
                                val prev = served.putIfAbsent(key, plugin)
                                if (prev != null && prev.url != plugin.url) ambiguous.add(key)
                            }
                        }
                    }
                }
            }.forEach { runCatching { it.await() } }
        }
        if (served.isEmpty()) {
            Logs.log(TAG, "no Aniyomi index readable — will retry next launch")
            return 0
        }

        var updated = 0
        for ((path, source) in installed) {
            if (updated >= MAX_UPDATES_PER_RUN) break
            val file = File(path)
            val installedExt = runCatching {
                AniyomiExtensionManager.extensionOf(app, file, force = true)
            }.getOrNull() ?: continue
            val key = SourceUrls.matchKeys(source)
                .firstOrNull { served.containsKey(it) && it !in ambiguous } ?: continue
            val plugin = served[key] ?: continue
            if (plugin.version <= installedExt.versionCode) continue
            val bytes = runCatching { Http.fetchBytesCancellable(plugin.url) }.getOrNull()
                ?: continue
            if (bytes.isEmpty() || bytes.size > MAX_BYTES) continue

            val previous = runCatching { file.readBytes() }.getOrNull()
            val result = runCatching {
                AniyomiExtensionManager.install(
                    app,
                    bytes,
                    sourceUrl = plugin.url,
                    iconUrl = plugin.iconUrl,
                )
            }.getOrNull()
            if (result?.isSuccess == true) {
                updated++
                Logs.log(TAG, "auto-updated ${installedExt.name} to ${plugin.version}")
            } else {
                // install() removes an unloadable new file; put the working
                // build back so the row never disappears because a repo
                // published a broken APK.
                if (previous != null) {
                    runCatching {
                        file.setWritable(true)
                        file.writeBytes(previous)
                        file.setReadOnly()
                        AniyomiExtensionManager.extensionOf(app, file, force = true)
                    }
                    Logs.log(TAG, "new ${installedExt.name} failed to load — restored the previous copy")
                }
            }
        }
        if (updated > 0) Logs.log(TAG, "replaced $updated Aniyomi extension(s)")
        return updated
    }

    /** Every plugin a repo's index publishes, across the JSON/PB spellings. */
    private suspend fun fetchIndexPlugins(repoUrl: String): List<Cs3RepoPlugin> {
        val mgr = AniyomiExtensionManager
        for (candidate in mgr.indexCandidatesFor(repoUrl)) {
            val arr: JSONArray = if (candidate.endsWith(".pb", ignoreCase = true)) {
                val bytes = Http.fetchBytesCancellable(candidate, readTimeoutSec = INDEX_TIMEOUT_SEC)
                    ?: continue
                mgr.pbIndex(bytes)?.entries ?: continue
            } else {
                val text = Http.fetchStringRobust(candidate, emptyMap(), INDEX_TIMEOUT_SEC)
                    .getOrNull() ?: continue
                mgr.indexEntries(text) ?: continue
            }
            if (arr.length() == 0 || mgr.looksLikeStub(arr)) continue
            val base = mgr.indexDirFor(candidate)
            val out = ArrayList<Cs3RepoPlugin>(arr.length())
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                runCatching { mgr.repoPlugin(o, base) }.getOrNull()?.let { out += it }
            }
            if (out.isNotEmpty()) return out
        }
        return emptyList()
    }
}
