// SPDX-License-Identifier: GPL-3.0-or-later
package com.hikari.app.universal

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.universalScraperDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "hikari_universal_scrapers"
)

class UniversalScraperStore(
    private val context: Context
) {
    private object Keys {
        val SITES_JSON = stringPreferencesKey("universal_scraper_sites_json")
    }


    val sites: Flow<List<UniversalScraperSite>> = context.universalScraperDataStore.data
        .map { prefs ->
            val raw = prefs[Keys.SITES_JSON]
            if (raw.isNullOrBlank()) {
                emptyList()
            } else {
                runCatching { UniversalScraperSiteJson.decodeSites(raw) }
                    .getOrDefault(emptyList())
            }
        }
        .distinctUntilChanged()

    suspend fun getAll(): List<UniversalScraperSite> = sites.first()

    suspend fun upsert(site: UniversalScraperSite) {
        context.universalScraperDataStore.edit { prefs ->
            val current = decode(prefs[Keys.SITES_JSON]).toMutableList()
            val normTarget = site.baseUrl.trimEnd('/').lowercase()
            val idx = current.indexOfFirst {
                it.id == site.id || it.baseUrl.trimEnd('/').lowercase() == normTarget
            }
            if (idx >= 0) {
                current[idx] = site
            } else {
                current.add(0, site)
            }
            prefs[Keys.SITES_JSON] = UniversalScraperSiteJson.encodeSites(current)
        }
    }

    suspend fun setEnabled(siteId: String, enabled: Boolean) {
        context.universalScraperDataStore.edit { prefs ->
            val current = decode(prefs[Keys.SITES_JSON]).map { site ->
                if (site.id == siteId) site.copy(enabled = enabled) else site
            }
            prefs[Keys.SITES_JSON] = UniversalScraperSiteJson.encodeSites(current)
        }
    }

    suspend fun delete(siteId: String) {
        context.universalScraperDataStore.edit { prefs ->
            val current = decode(prefs[Keys.SITES_JSON]).filterNot { it.id == siteId }
            prefs[Keys.SITES_JSON] = UniversalScraperSiteJson.encodeSites(current)
        }
    }

    private fun decode(raw: String?): List<UniversalScraperSite> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching { UniversalScraperSiteJson.decodeSites(raw) }.getOrDefault(emptyList())
    }
}
