// SPDX-License-Identifier: GPL-3.0-or-later
package com.hikari.app.universal

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Immutable
data class UniversalScraperUiState(
    val sites: List<UniversalScraperSite> = emptyList(),
    val urlInput: String = "",
    val userAgentInput: String = "",
    val selectedKind: MediaType? = null,
    val isInspecting: Boolean = false,
    val isDiscoveringDomains: Boolean = false,
    val discoveredDomains: List<UniversalDomainCandidate> = emptyList(),
    val testingSiteId: String? = null,
    val testResults: Map<String, UniversalScraperTestResult> = emptyMap(),
    val bannerMessage: String? = null,
    val bannerIsError: Boolean = false
)

class UniversalScraperViewModel(
    private val repository: UniversalScraperRepository
) : ViewModel() {

    /** Fired after every successful add/edit/delete/enable change so the host
     *  can mirror sites into Hikari providers immediately (instead of only
     *  when the manager closes). */
    var onSitesChanged: () -> Unit = {}

    private data class ActionState(
        val urlInput: String = "",
        val userAgentInput: String = "",
        val selectedKind: MediaType? = null,
        val isInspecting: Boolean = false,
        val isDiscoveringDomains: Boolean = false,
        val discoveredDomains: List<UniversalDomainCandidate> = emptyList(),
        val testingSiteId: String? = null,
        val testResults: Map<String, UniversalScraperTestResult> = emptyMap(),
        val bannerMessage: String? = null,
        val bannerIsError: Boolean = false
    )

    private val actions = MutableStateFlow(ActionState())

    val uiState: StateFlow<UniversalScraperUiState> = combine(
        repository.sites,
        actions
    ) { sites, act ->
        UniversalScraperUiState(
            sites = sites,
            urlInput = act.urlInput,
            userAgentInput = act.userAgentInput,
            selectedKind = act.selectedKind,
            isInspecting = act.isInspecting,
            isDiscoveringDomains = act.isDiscoveringDomains,
            discoveredDomains = act.discoveredDomains,
            testingSiteId = act.testingSiteId,
            testResults = act.testResults,
            bannerMessage = act.bannerMessage,
            bannerIsError = act.bannerIsError
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = UniversalScraperUiState()
    )

    init {
        viewModelScope.launch {
            repository.syncActiveScrapers()
        }
    }

    fun onUrlInputChanged(value: String) {
        actions.update { it.copy(urlInput = value, bannerMessage = null) }
    }

    fun onUserAgentChanged(value: String) {
        actions.update { it.copy(userAgentInput = value) }
    }

    fun onKindSelected(kind: MediaType?) {
        actions.update { it.copy(selectedKind = kind) }
    }

    fun dismissBanner() {
        actions.update { it.copy(bannerMessage = null, bannerIsError = false) }
    }

    fun clearDiscoveredDomains() {
        actions.update { it.copy(discoveredDomains = emptyList()) }
    }

    fun discoverDomains(overrideQuery: String? = null) {
        val raw = (overrideQuery ?: actions.value.urlInput).trim()
        if (raw.isEmpty() || actions.value.isDiscoveringDomains) return

        viewModelScope.launch {
            actions.update {
                it.copy(
                    isDiscoveringDomains = true,
                    discoveredDomains = emptyList(),
                    bannerMessage = null,
                    bannerIsError = false
                )
            }
            repository.discoverDomains(raw)
                .onSuccess { list ->
                    actions.update {
                        it.copy(
                            isDiscoveringDomains = false,
                            discoveredDomains = list,
                            bannerMessage = if (list.isEmpty()) "No live domains found for '$raw'" else "Found ${list.size} reachable mirror(s) for '$raw'",
                            bannerIsError = list.isEmpty()
                        )
                    }
                }
                .onFailure { err ->
                    actions.update {
                        it.copy(
                            isDiscoveringDomains = false,
                            bannerMessage = err.message ?: "Domain auto-discovery failed",
                            bannerIsError = true
                        )
                    }
                }
        }
    }

    fun inspectAndAdd(overrideUrl: String? = null) {
        val target = (overrideUrl ?: actions.value.urlInput).trim()
        if (target.isEmpty() || actions.value.isInspecting) return

        val looksBareName = !target.contains('.') && !target.startsWith("http", ignoreCase = true)
        if (looksBareName && overrideUrl == null) {
            viewModelScope.launch {
                actions.update { it.copy(isDiscoveringDomains = true, bannerMessage = null, bannerIsError = false) }
                val discovered = repository.discoverDomains(target).getOrDefault(emptyList())
                if (discovered.size > 1) {
                    actions.update {
                        it.copy(
                            isDiscoveringDomains = false,
                            discoveredDomains = discovered,
                            bannerMessage = "Select a mirror for '$target' (${discovered.size} live domains found)",
                            bannerIsError = false
                        )
                    }
                } else if (discovered.size == 1) {
                    actions.update { it.copy(isDiscoveringDomains = false, discoveredDomains = discovered) }
                    inspectResolvedUrl(discovered.first().url, clearInput = true)
                } else {
                    actions.update {
                        it.copy(
                            isDiscoveringDomains = false,
                            bannerMessage = "No reachable domain found for '$target'",
                            bannerIsError = true
                        )
                    }
                }
            }
            return
        }

        inspectResolvedUrl(target, clearInput = overrideUrl == null)
    }

    private fun inspectResolvedUrl(resolvedUrl: String, clearInput: Boolean) {
        viewModelScope.launch {
            actions.update { it.copy(isInspecting = true, bannerMessage = null, bannerIsError = false) }
            val headers = buildMap {
                val ua = actions.value.userAgentInput.trim()
                if (ua.isNotEmpty()) put("User-Agent", ua)
            }
            val chosenKind = actions.value.selectedKind
            repository.inspectAndAddSite(resolvedUrl, headers, chosenKind)
                .onSuccess { res ->
                    actions.update {
                        it.copy(
                            urlInput = if (clearInput) "" else it.urlInput,
                            selectedKind = null,
                            isInspecting = false,
                            discoveredDomains = emptyList(),
                            bannerMessage = "Added ${res.site.name} as ${res.site.mediaTypeHint.name.lowercase().replace('_', ' ')} (${res.previewItems.size} items, ${res.blockedAdsCount} ads stripped)",
                            bannerIsError = false
                        )
                    }
                    runCatching { onSitesChanged() }
                }
                .onFailure { err ->
                    actions.update {
                        it.copy(
                            isInspecting = false,
                            bannerMessage = err.message ?: "Failed to inspect website",
                            bannerIsError = true
                        )
                    }
                }
        }
    }

    fun toggleSite(siteId: String, enabled: Boolean) {
        viewModelScope.launch {
            repository.setSiteEnabled(siteId, enabled)
            runCatching { onSitesChanged() }
        }
    }

    fun saveEditedSite(site: UniversalScraperSite) {
        viewModelScope.launch {
            repository.saveSite(site)
                .onSuccess {
                    actions.update { it.copy(bannerMessage = "Saved rules for ${site.name}", bannerIsError = false) }
                    runCatching { onSitesChanged() }
                }
                .onFailure { err ->
                    actions.update { it.copy(bannerMessage = err.message ?: "Save failed", bannerIsError = true) }
                }
        }
    }

    fun deleteSite(siteId: String) {
        viewModelScope.launch {
            repository.removeSite(siteId)
                .onSuccess {
                    actions.update { it.copy(bannerMessage = "Removed scraper source", bannerIsError = false) }
                    runCatching { onSitesChanged() }
                }
        }
    }

    fun testSite(siteId: String) {
        if (actions.value.testingSiteId != null) return
        viewModelScope.launch {
            actions.update { it.copy(testingSiteId = siteId) }
            repository.testSite(siteId)
                .onSuccess { res ->
                    actions.update {
                        it.copy(
                            testingSiteId = null,
                            testResults = it.testResults + (siteId to res)
                        )
                    }
                }
                .onFailure { err ->
                    actions.update {
                        it.copy(
                            testingSiteId = null,
                            bannerMessage = err.message ?: "Scrape test failed",
                            bannerIsError = true
                        )
                    }
                }
        }
    }
}
