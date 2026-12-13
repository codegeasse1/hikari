package com.hikari.app.cs3

import android.content.Context
import com.hikari.app.data.AppStore
import com.hikari.app.data.ProviderConfig
import com.hikari.app.data.ProviderType
import java.io.File

object Cs3ProviderSync {

    private const val PREF_NAME = "hikari_cs3_sync_sig"

    suspend fun reconcile(context: Context, store: AppStore): Boolean {
        val current = store.providers()
        val relevant = current.filter {
            it.type == ProviderType.CS3 ||
                (it.type == ProviderType.MANGA && Cs3MangaProvider.isCs3MangaId(it.id))
        }
        if (relevant.isEmpty()) return false

        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val merged = LinkedHashMap<String, ProviderConfig>()
        var changed = false

        for ((path, configs) in relevant.groupBy { it.url }) {
            val file = File(path)
            val sig = if (file.isFile) "${file.length()}:${file.lastModified()}:${configs.size}" else null
            if (sig != null && prefs.getString(path, null) == sig && configs.none { it.lang.isNullOrBlank() }) {
                configs.forEach { merged[it.id] = it }
                continue
            }
            val apis = if (file.exists()) {
                runCatching { Cs3PluginManager.apisFor(context, file) }.getOrDefault(emptyList())
            } else {
                emptyList()
            }
            // No providers parsed → leave this plugin's configs alone.
            if (apis.isEmpty()) {
                configs.forEach { merged[it.id] = it }
                continue
            }
            val hash = file.name.hashCode()
            val previousById = configs.associateBy { it.id }
            val template = configs.first()
            val kept = LinkedHashMap<String, ProviderConfig>()
            apis.forEachIndexed { i, api ->
                val manga = Cs3MangaProvider.isMangaApi(api)
                val id = (if (manga) Cs3MangaProvider.MANGA_PREFIX else "cs3|") + hash + "|" + i
                val otherId = (if (manga) "cs3|" else Cs3MangaProvider.MANGA_PREFIX) + hash + "|" + i
                val name = api.name.ifBlank { file.name.removeSuffix(".cs3") }
                val pluginLang = runCatching { api.lang }.getOrNull()?.trim()
                    ?.takeIf { it.isNotBlank() }
                val prev = previousById[id] ?: previousById[otherId]
                val next = prev?.copy(
                    id = id,
                    name = name,
                    type = if (manga) ProviderType.MANGA else ProviderType.CS3,
                    lang = pluginLang ?: prev.lang,
                ) ?: ProviderConfig(
                    id = id,
                    name = name,
                    type = if (manga) ProviderType.MANGA else ProviderType.CS3,
                    url = path,
                    iconUrl = template.iconUrl,
                    extra = template.extra,
                    lang = pluginLang,
                )
                if (next != prev) changed = true
                kept[id] = next
            }
            if (kept.keys != configs.map { it.id }.toSet()) changed = true
            kept.values.forEach { merged[it.id] = it }
            if (file.isFile) {
                prefs.edit().putString(path, "${file.length()}:${file.lastModified()}:${kept.size}").apply()
            }
        }

        if (!changed) return false
        val oldIds = relevant.map { it.id }.toSet()
        store.updateProviders { all ->
            all.filterNot { it.id in oldIds } + merged.values
        }
        return true
    }
}
