package com.hikari.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hikari.app.HikariApp
import com.hikari.app.data.ProviderConfig
import com.hikari.app.data.ProviderType
import com.hikari.app.debrid.DebridManager
import com.hikari.app.providers.servers.JellyfinProvider
import com.hikari.app.providers.servers.PlexProvider
import com.hikari.app.tv.tvObsidianFocus
import com.hikari.app.i18n.tr
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Fully wired Debrid settings dialog (Real-Debrid, AllDebrid, Premiumize, TorBox).
 * Persists via `AppStore` (`hikari_debrid` private prefs); never logs API keys.
 */
@Composable
fun DebridSettingsDialog(
    onDismiss: () -> Unit,
    onSaved: () -> Unit = {},
) {
    val store = remember { HikariApp.instance.store }
    val scope = rememberCoroutineScope()
    var enabled by remember { mutableStateOf(store.debridEnabled()) }
    var selected by remember { mutableStateOf(DebridManager.Service.fromId(store.debridService())) }
    var apiKey by remember { mutableStateOf(store.debridApiKey()) }
    var revealKey by remember { mutableStateOf(false) }
    var testing by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf<String?>(null) }
    var statusError by remember { mutableStateOf(false) }

    AlertDialog(
        shape = if (com.hikari.app.ui.theme.isExpressiveUi()) androidx.compose.foundation.shape.RoundedCornerShape(28.dp) else androidx.compose.material3.AlertDialogDefaults.shape,
        containerColor = if (com.hikari.app.ui.theme.isExpressiveUi()) androidx.compose.material3.MaterialTheme.colorScheme.surfaceContainerLow else androidx.compose.material3.AlertDialogDefaults.containerColor,
        onDismissRequest = onDismiss,
        title = { Text(tr("Debrid Services"), fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    tr("Turn magnet & torrent streams into instant HTTPS playback using your own API key."),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(tr("Enable Debrid unrestricting"), style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = enabled,
                        onCheckedChange = { enabled = it },
                        modifier = Modifier.tvObsidianFocus(),
                    )
                }
                Text(tr("Service"), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    DebridManager.Service.entries.forEach { svc ->
                        FilterChip(
                            selected = selected == svc,
                            onClick = {
                                selected = svc
                                statusText = null
                            },
                            label = { Text(svc.label) },
                            modifier = Modifier.tvObsidianFocus(),
                        )
                    }
                }
                OutlinedTextField(
                    value = apiKey,
                    onValueChange = {
                        apiKey = it
                        statusText = null
                    },
                    singleLine = true,
                    label = { Text("${selected.label} ${tr("API Key")}") },
                    placeholder = { Text(selected.keyPage) },
                    visualTransformation = if (revealKey) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { revealKey = !revealKey }) {
                            Icon(
                                if (revealKey) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = null,
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        enabled = !testing && apiKey.isNotBlank(),
                        onClick = {
                            testing = true
                            statusText = null
                            scope.launch {
                                val res = DebridManager.testAccount(selected, apiKey)
                                testing = false
                                res.onSuccess { acc ->
                                    statusError = false
                                    val until = if (acc.premiumUntilSec > 0L) {
                                        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                                        " · until ${fmt.format(Date(acc.premiumUntilSec * 1000L))}"
                                    } else ""
                                    val tier = if (acc.premium) "Premium" else "Free"
                                    statusText = "${acc.username} · $tier$until"
                                }.onFailure { err ->
                                    statusError = true
                                    statusText = err.message ?: "Account check failed"
                                }
                            }
                        },
                        modifier = Modifier.weight(1f).tvObsidianFocus(),
                    ) {
                        if (testing) {
                            CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Text(tr("Test Key"))
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            store.clearDebrid()
                            apiKey = ""
                            enabled = false
                            statusError = false
                            statusText = com.hikari.app.i18n.I18n.t("Cleared")
                            onSaved()
                        },
                        modifier = Modifier.tvObsidianFocus(),
                    ) {
                        Text(tr("Clear"))
                    }
                }
                if (statusText != null) {
                    Text(
                        statusText!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (statusError) MaterialTheme.colorScheme.error else Color(0xFF34D399),
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    store.setDebridService(selected.id)
                    store.setDebridApiKey(apiKey.trim())
                    store.setDebridEnabled(enabled && apiKey.isNotBlank())
                    onSaved()
                    onDismiss()
                },
                modifier = Modifier.tvObsidianFocus(),
            ) {
                Text(tr("Save"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.tvObsidianFocus()) {
                Text(tr("Close"))
            }
        },
    )
}

/**
 * Manage Jellyfin, Emby, and Plex personal media servers with live connectivity testing.
 */
@Composable
fun MediaServersDialog(
    servers: List<ProviderConfig>,
    onSaveServer: (ProviderConfig) -> Unit,
    onDeleteServer: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val uriHandler = LocalUriHandler.current
    var mode by remember { mutableStateOf("list") } // list | jellyfin | plex
    var editingId by remember { mutableStateOf<String?>(null) }
    var isEmby by remember { mutableStateOf(false) }
    var usePassword by remember { mutableStateOf(false) }
    var serverUrl by remember { mutableStateOf("") }
    var serverName by remember { mutableStateOf("") }
    var secret by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var pinCode by remember { mutableStateOf<String?>(null) }
    var pinBusy by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var testingId by remember { mutableStateOf<String?>(null) }
    var statusText by remember { mutableStateOf<String?>(null) }
    var statusError by remember { mutableStateOf(false) }

    fun resetForm() {
        editingId = null
        serverUrl = ""
        serverName = ""
        secret = ""
        username = ""
        password = ""
        pinCode = null
        pinBusy = false
        statusText = null
        statusError = false
    }

    AlertDialog(
        shape = if (com.hikari.app.ui.theme.isExpressiveUi()) androidx.compose.foundation.shape.RoundedCornerShape(28.dp) else androidx.compose.material3.AlertDialogDefaults.shape,
        containerColor = if (com.hikari.app.ui.theme.isExpressiveUi()) androidx.compose.material3.MaterialTheme.colorScheme.surfaceContainerLow else androidx.compose.material3.AlertDialogDefaults.containerColor,
        onDismissRequest = onDismiss,
        title = {
            Text(
                when (mode) {
                    "jellyfin" -> tr(
                        if (editingId != null) (if (isEmby) "Edit Emby server" else "Edit Jellyfin server")
                        else (if (isEmby) "Add Emby server" else "Add Jellyfin server"),
                    )
                    "plex" -> tr(if (editingId != null) "Edit Plex server" else "Add Plex server")
                    else -> tr("Media Servers")
                },
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                when (mode) {
                    "list" -> {
                        Text(
                            tr("Connect your own Jellyfin, Emby, or Plex server directly to Home, Search, and Playback."),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                            val stackButtons = maxWidth < 290.dp
                            if (stackButtons) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Button(
                                        onClick = { resetForm(); isEmby = false; usePassword = false; mode = "jellyfin" },
                                        modifier = Modifier.fillMaxWidth().tvObsidianFocus(),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                    ) {
                                        Icon(Icons.Filled.Add, null, Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(tr("Jellyfin / Emby"), maxLines = 1, softWrap = false)
                                    }
                                    OutlinedButton(
                                        onClick = { resetForm(); mode = "plex" },
                                        modifier = Modifier.fillMaxWidth().tvObsidianFocus(),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                    ) {
                                        Icon(Icons.Filled.Add, null, Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(tr("Plex"), maxLines = 1, softWrap = false)
                                    }
                                }
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Button(
                                        onClick = { resetForm(); isEmby = false; usePassword = false; mode = "jellyfin" },
                                        modifier = Modifier.weight(1.65f).tvObsidianFocus(),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                    ) {
                                        Icon(Icons.Filled.Add, null, Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(tr("Jellyfin / Emby"), maxLines = 1, softWrap = false)
                                    }
                                    OutlinedButton(
                                        onClick = { resetForm(); mode = "plex" },
                                        modifier = Modifier.weight(0.95f).tvObsidianFocus(),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                    ) {
                                        Icon(Icons.Filled.Add, null, Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(tr("Plex"), maxLines = 1, softWrap = false)
                                    }
                                }
                            }
                        }
                        if (servers.isEmpty()) {
                            Text(
                                tr("No media servers added yet."),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 8.dp),
                            )
                        } else {
                            HorizontalDivider()
                            servers.forEach { cfg ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                        .border(
                                            1.dp,
                                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                                            RoundedCornerShape(10.dp),
                                        )
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(Icons.Filled.Dns, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(10.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            "${cfg.name} · ${cfg.type.groupLabel}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            cfg.url,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    // Enable/Disable switch
                                    Switch(
                                        checked = cfg.enabled,
                                        onCheckedChange = { on -> onSaveServer(cfg.copy(enabled = on)) },
                                        modifier = Modifier.padding(end = 2.dp).tvObsidianFocus(),
                                    )
                                    // Live TV EPG sync button (Jellyfin / Emby only)
                                    if (cfg.type == ProviderType.JELLYFIN) {
                                        IconButton(
                                            enabled = testingId == null,
                                            onClick = {
                                                testingId = cfg.id
                                                statusText = null
                                                scope.launch {
                                                    val res = JellyfinProvider(cfg).syncLiveGuideToEpgStore()
                                                    testingId = null
                                                    res.onSuccess { (ch, pr) ->
                                                        statusError = false
                                                        statusText = "${cfg.name}: EPG synced ($ch ch, $pr shows)"
                                                    }.onFailure { err ->
                                                        statusError = true
                                                        statusText = "${cfg.name}: ${err.message ?: "EPG sync failed"}"
                                                    }
                                                }
                                            },
                                            modifier = Modifier.size(32.dp).tvObsidianFocus(),
                                        ) {
                                            Icon(Icons.Filled.Dns, tr("Sync EPG"), tint = Color(0xFFA78BFA), modifier = Modifier.size(16.dp))
                                        }
                                    }
                                    // Re-test button
                                    IconButton(
                                        enabled = testingId == null,
                                        onClick = {
                                            testingId = cfg.id
                                            statusText = null
                                            scope.launch {
                                                val res = if (cfg.type == ProviderType.JELLYFIN) {
                                                    val auth = JellyfinProvider.parseAuth(cfg.extra)
                                                    JellyfinProvider.probe(cfg.url, auth.token, auth.isEmby).map { it.serverName }
                                                } else {
                                                    PlexProvider.probe(cfg.url, PlexProvider.parseToken(cfg.extra))
                                                }
                                                testingId = null
                                                res.onSuccess { nm ->
                                                    statusError = false
                                                    statusText = "${cfg.name}: OK ($nm)"
                                                }.onFailure { err ->
                                                    statusError = true
                                                    statusText = "${cfg.name}: ${err.message ?: "Unreachable"}"
                                                }
                                            }
                                        },
                                        modifier = Modifier.size(32.dp).tvObsidianFocus(),
                                    ) {
                                        if (testingId == cfg.id) {
                                            CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp)
                                        } else {
                                            Icon(Icons.Filled.NetworkCheck, tr("Test"), tint = Color(0xFF38BDF8), modifier = Modifier.size(17.dp))
                                        }
                                    }
                                    // Edit button
                                    IconButton(
                                        onClick = {
                                            resetForm()
                                            editingId = cfg.id
                                            serverUrl = cfg.url
                                            serverName = cfg.name
                                            if (cfg.type == ProviderType.JELLYFIN) {
                                                val auth = JellyfinProvider.parseAuth(cfg.extra)
                                                isEmby = auth.isEmby
                                                secret = auth.token
                                                usePassword = false
                                                mode = "jellyfin"
                                            } else {
                                                secret = PlexProvider.parseToken(cfg.extra)
                                                mode = "plex"
                                            }
                                        },
                                        modifier = Modifier.size(32.dp).tvObsidianFocus(),
                                    ) {
                                        Icon(Icons.Filled.Edit, tr("Edit"), tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(17.dp))
                                    }
                                    // Remove button
                                    IconButton(
                                        onClick = { onDeleteServer(cfg.id) },
                                        modifier = Modifier.size(32.dp).tvObsidianFocus(),
                                    ) {
                                        Icon(Icons.Filled.Delete, tr("Remove"), tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(17.dp))
                                    }
                                }
                            }
                        }
                        if (statusText != null) {
                            Text(
                                statusText!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (statusError) MaterialTheme.colorScheme.error else Color(0xFF34D399),
                            )
                        }
                    }

                    "jellyfin" -> {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            FilterChip(
                                selected = !isEmby,
                                onClick = { isEmby = false },
                                label = { Text("Jellyfin") },
                                modifier = Modifier.tvObsidianFocus(),
                            )
                            FilterChip(
                                selected = isEmby,
                                onClick = { isEmby = true },
                                label = { Text("Emby") },
                                modifier = Modifier.tvObsidianFocus(),
                            )
                        }
                        OutlinedTextField(
                            value = serverUrl,
                            onValueChange = { serverUrl = it },
                            singleLine = true,
                            label = { Text(tr("Server URL")) },
                            placeholder = { Text("http://192.168.1.10:8096") },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = serverName,
                            onValueChange = { serverName = it },
                            singleLine = true,
                            label = { Text(tr("Display name (optional)")) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            FilterChip(
                                selected = !usePassword,
                                onClick = { usePassword = false },
                                label = { Text(tr("API Key")) },
                                modifier = Modifier.tvObsidianFocus(),
                            )
                            FilterChip(
                                selected = usePassword,
                                onClick = { usePassword = true },
                                label = { Text(tr("Username / Password")) },
                                modifier = Modifier.tvObsidianFocus(),
                            )
                        }
                        if (usePassword) {
                            OutlinedTextField(
                                value = username,
                                onValueChange = { username = it },
                                singleLine = true,
                                label = { Text(tr("Username")) },
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = password,
                                onValueChange = { password = it },
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation(),
                                label = { Text(tr("Password")) },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        } else {
                            OutlinedTextField(
                                value = secret,
                                onValueChange = { secret = it },
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation(),
                                label = { Text(tr("API Key")) },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        if (statusText != null) {
                            Text(
                                statusText!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (statusError) MaterialTheme.colorScheme.error else Color(0xFF34D399),
                            )
                        }
                    }

                    "plex" -> {
                        OutlinedTextField(
                            value = serverUrl,
                            onValueChange = { serverUrl = it },
                            singleLine = true,
                            label = { Text(tr("Server URL")) },
                            placeholder = { Text("http://192.168.1.10:32400") },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = serverName,
                            onValueChange = { serverName = it },
                            singleLine = true,
                            label = { Text(tr("Display name (optional)")) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = secret,
                            onValueChange = { secret = it },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            label = { Text("X-Plex-Token") },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedButton(
                            enabled = !pinBusy,
                            onClick = {
                                pinBusy = true
                                statusText = null
                                scope.launch {
                                    val pinRes = PlexProvider.createPin()
                                    pinRes.onFailure { err ->
                                        pinBusy = false
                                        statusError = true
                                        statusText = err.message ?: "Could not start Plex PIN"
                                    }.onSuccess { pin ->
                                        pinCode = pin.code
                                        statusError = false
                                        statusText = "Open plex.tv/link and approve code: ${pin.code}"
                                        runCatching { uriHandler.openUri(pin.authUrl) }
                                        val tokRes = PlexProvider.awaitPinToken(pin)
                                        pinBusy = false
                                        tokRes.onSuccess { tok ->
                                            secret = tok
                                            pinCode = null
                                            if (serverUrl.isBlank()) {
                                                val found = PlexProvider.discoverServers(tok).getOrNull().orEmpty()
                                                val first = found.firstOrNull()
                                                if (first != null) {
                                                    if (serverName.isBlank()) serverName = first.first
                                                    serverUrl = first.second
                                                    statusError = false
                                                    statusText = "Found ${first.first} (${first.second}) — tap Test & Save"
                                                } else {
                                                    statusError = false
                                                    statusText = com.hikari.app.i18n.I18n.t("Plex token received — enter server URL and tap Test & Save")
                                                }
                                            } else {
                                                statusError = false
                                                statusText = com.hikari.app.i18n.I18n.t("Plex token received — tap Test & Save")
                                            }
                                        }.onFailure { err ->
                                            statusError = true
                                            statusText = err.message ?: "PIN approval failed"
                                        }
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth().tvObsidianFocus(),
                        ) {
                            if (pinBusy) {
                                CircularProgressIndicator(Modifier.size(15.dp), strokeWidth = 2.dp)
                                Spacer(Modifier.width(8.dp))
                                Text(if (pinCode != null) "Waiting (${pinCode})…" else tr("Starting Plex PIN…"))
                            } else {
                                Text(tr("Sign in with Plex PIN (plex.tv)"))
                            }
                        }
                        if (statusText != null) {
                            Text(
                                statusText!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (statusError) MaterialTheme.colorScheme.error else Color(0xFF34D399),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (mode == "jellyfin") {
                Button(
                    enabled = !busy && serverUrl.isNotBlank() && (if (usePassword) username.isNotBlank() else secret.isNotBlank()),
                    onClick = {
                        busy = true
                        statusText = null
                        scope.launch {
                            val res = if (usePassword) {
                                JellyfinProvider.login(serverUrl, username, password, isEmby)
                            } else {
                                JellyfinProvider.probe(serverUrl, secret, isEmby)
                            }
                            busy = false
                            res.onSuccess { auth ->
                                val built = JellyfinProvider.makeConfig(serverUrl, serverName, auth)
                                val cfg = editingId?.let { built.copy(id = it) } ?: built
                                onSaveServer(cfg)
                                statusError = false
                                statusText = com.hikari.app.i18n.I18n.t("Connected to") + " ${cfg.name}"
                                mode = "list"
                                editingId = null
                            }.onFailure { err ->
                                statusError = true
                                statusText = err.message ?: "Connection failed"
                            }
                        }
                    },
                    modifier = Modifier.tvObsidianFocus(),
                ) {
                    if (busy) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                    else {
                        Icon(Icons.Filled.CheckCircle, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(tr(if (editingId != null) "Test & Save" else "Test & Add"))
                    }
                }
            } else if (mode == "plex") {
                Button(
                    enabled = !busy && serverUrl.isNotBlank() && secret.isNotBlank(),
                    onClick = {
                        busy = true
                        statusText = null
                        scope.launch {
                            val res = PlexProvider.probe(serverUrl, secret)
                            busy = false
                            res.onSuccess { friendlyName ->
                                val built = PlexProvider.makeConfig(serverUrl, serverName.ifBlank { friendlyName }, secret)
                                val cfg = editingId?.let { built.copy(id = it) } ?: built
                                onSaveServer(cfg)
                                statusError = false
                                statusText = com.hikari.app.i18n.I18n.t("Connected to") + " ${cfg.name}"
                                mode = "list"
                                editingId = null
                            }.onFailure { err ->
                                statusError = true
                                statusText = err.message ?: "Connection failed"
                            }
                        }
                    },
                    modifier = Modifier.tvObsidianFocus(),
                ) {
                    if (busy) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                    else {
                        Icon(Icons.Filled.CheckCircle, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(tr(if (editingId != null) "Test & Save" else "Test & Add"))
                    }
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = { if (mode == "list") onDismiss() else { mode = "list"; editingId = null; statusText = null } },
                modifier = Modifier.tvObsidianFocus(),
            ) {
                Text(if (mode == "list") tr("Close") else tr("Back"))
            }
        },
    )
}

/**
 * Settings dialog for Seanime extensions declaring `userConfig.fields`
 * (text, switch, select). Persists directly into `sea_prefs_<id>` so
 * `globalThis.__SEA_PREFS` and `{{name}}` placeholders receive updated values.
 */
@Composable
fun SeanimeSettingsDialog(
    provider: com.hikari.app.providers.ContentProvider,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val fields = remember(provider.config.id) {
        com.hikari.app.providers.seanime.SeanimeProvider.configFields(provider.config)
    }
    val values = remember(provider.config.id) {
        val loaded = com.hikari.app.providers.seanime.SeanimeProvider.loadPrefValues(context, provider.config)
        androidx.compose.runtime.mutableStateMapOf<String, String>().apply { putAll(loaded) }
    }
    AlertDialog(
        shape = if (com.hikari.app.ui.theme.isExpressiveUi()) androidx.compose.foundation.shape.RoundedCornerShape(28.dp) else androidx.compose.material3.AlertDialogDefaults.shape,
        containerColor = if (com.hikari.app.ui.theme.isExpressiveUi()) androidx.compose.material3.MaterialTheme.colorScheme.surfaceContainerLow else androidx.compose.material3.AlertDialogDefaults.containerColor,
        onDismissRequest = onDismiss,
        title = { Text(provider.config.name.ifBlank { tr("Seanime settings") }, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                fields.forEach { f ->
                    val cur = values[f.name] ?: f.default
                    when (f.type.lowercase()) {
                        "switch", "boolean" -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(f.label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                Switch(
                                    checked = cur.equals("true", true),
                                    onCheckedChange = { values[f.name] = if (it) "true" else "false" },
                                    modifier = Modifier.tvObsidianFocus(),
                                )
                            }
                        }
                        "select" -> {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(f.label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    f.options.forEach { (v, lbl) ->
                                        FilterChip(
                                            selected = cur == v,
                                            onClick = { values[f.name] = v },
                                            label = { Text(lbl) },
                                            modifier = Modifier.tvObsidianFocus(),
                                        )
                                    }
                                }
                            }
                        }
                        else -> {
                            OutlinedTextField(
                                value = cur,
                                onValueChange = { values[f.name] = it },
                                singleLine = true,
                                label = { Text(f.label) },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    com.hikari.app.providers.seanime.SeanimeProvider.savePrefValues(
                        context,
                        provider.config,
                        values.toMap(),
                    )
                    onDismiss()
                },
                modifier = Modifier.tvObsidianFocus(),
            ) {
                Text(tr("Save"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.tvObsidianFocus()) {
                Text(tr("Cancel"))
            }
        },
    )
}
