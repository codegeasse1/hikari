package com.hikari.app.ui.components
import com.hikari.app.i18n.tr
import com.hikari.app.i18n.I18n

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.hikari.app.net.Updater
import com.hikari.app.net.Updater.UpdateStatus
import com.hikari.app.ui.premium.PremiumActionPill
import com.hikari.app.ui.premium.isPremiumUi
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun UpdateDialog(
    context: Context,
    onDismiss: () -> Unit,
    initialStatus: UpdateStatus? = null,
) {
    val scope = rememberCoroutineScope()
    var status by remember { mutableStateOf(initialStatus) }
    var checking by remember { mutableStateOf(initialStatus == null) }
    var downloading by remember { mutableStateOf<Float?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var installed by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (initialStatus == null) {
            status = Updater.checkForUpdate()
            checking = false
        }
    }

    val s = status
    if (isPremiumUi() || com.hikari.app.ui.theme.isExpressiveUi()) {
        val startDownload: () -> Unit = {
            scope.launch {
                downloading = 0f
                val result = Updater.download(
                    context,
                    onProgress = { done, total ->
                        scope.launch {
                            downloading = if (total > 0) done.toFloat() / total else 0f
                        }
                    },
                    url = s?.apkUrl ?: Updater.UPDATE_URL,
                )
                downloading = null
                result.fold(
                    onSuccess = { file: File ->
                        when {
                            !Updater.canInstall(context) -> {
                                error =
                                    "Unknown apps are blocked for Hikari. " +
                                        "Grant \"Install unknown apps\" on the next screen, then tap Download again."
                                Updater.openInstallSettings(context)
                            }
                            Updater.install(context, file) -> installed = true
                            else -> error =
                                "The system installer couldn't open. Grab the APK from GitHub instead."
                        }
                    },
                    onFailure = { e -> error = "Download failed: ${e.message}" },
                )
            }
        }
        GlassDialog(
            onDismiss = { if (downloading == null && !checking) onDismiss() },
            title = if (s?.available == true) I18n.t("Update available") else I18n.t("Hikari updates"),
            showClose = downloading == null && !checking,
        ) {
            when {
                checking -> Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(
                        Modifier.padding(end = 12.dp).width(22.dp).height(22.dp),
                        strokeWidth = 2.5.dp,
                    )
                    Text(tr("Checking for updates…"), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                downloading != null -> {
                    LinearProgressIndicator(progress = { downloading!! }, Modifier.fillMaxWidth())
                    Spacer8()
                    Text(tr("Downloading update…"), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                installed -> Text(
                    tr("Update downloaded. The Android installer will now open — " + "confirm install there, or open GitHub for the manual APK.")
                )
                error != null -> Text(error!!, color = MaterialTheme.colorScheme.error)
                s == null -> Text(tr("Couldn't reach GitHub. Check your connection and try again."))
                s.available -> Text(
                    tr("A new version is available " + "(v${s.latestVersion} — you're on v${s.currentVersion}).\n\n") +
                        I18n.t("Download and install it right here, or grab the APK from GitHub.")
                )
                else -> Text(I18n.t("You're on the latest version (v%s).").replace("%s", s.currentVersion))
            }
            Spacer(Modifier.height(18.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
                val dl = downloading
                if (installed || error != null) {
                    PremiumActionPill(tr("Close"), onClick = onDismiss, primary = true)
                } else if (!checking && dl == null) {
                    PremiumActionPill(
                        label = if (s?.available == true) I18n.t("Open GitHub") else I18n.t("Close"),
                        onClick = {
                            if (s?.available == true) {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(Updater.RELEASES_URL)))
                            }
                            onDismiss()
                        },
                        primary = s?.available != true,
                    )
                }
                if (dl == null && !installed && error == null && s?.available == true) {
                    PremiumActionPill(tr("Download & install"), onClick = startDownload, primary = true)
                }
            }
        }
        return
    }
    AlertDialog(
        containerColor = if (com.hikari.app.ui.theme.isExpressiveUi()) androidx.compose.material3.MaterialTheme.colorScheme.surfaceContainerLow else androidx.compose.material3.AlertDialogDefaults.containerColor,
        onDismissRequest = { if (downloading == null && !checking) onDismiss() },
        // Shared dialog chrome: use the theme's rounded window shape so the
        // update sheet matches every other dialog in Premium UI.
        shape = MaterialTheme.shapes.extraLarge,
        title = {
            Text(if (s?.available == true) I18n.t("Update available") else I18n.t("Hikari updates"))
        },
        text = {
            Column {
                when {
                    checking -> Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(
                            Modifier
                                .padding(end = 12.dp)
                                .width(22.dp)
                                .height(22.dp),
                            strokeWidth = 2.5.dp
                        )
                        Text(tr("Checking for updates…"))
                    }

                    downloading != null -> {
                        LinearProgressIndicator(
                            progress = { downloading!! },
                            Modifier.fillMaxWidth()
                        )
                        Spacer8()
                        Text(tr("Downloading update…"))
                    }

                    installed -> Text(
                        tr("Update downloaded. The Android installer will now open — " + "confirm install there, or open GitHub for the manual APK.")
                    )

                    error != null -> Text(error!!)

                    s == null -> Text(
                        tr("Couldn't reach GitHub. Check your connection and try again.")
                    )

                    s.available -> Column {
                        Text(
                            tr("A new version is available " + "(v${s.latestVersion} — you're on v${s.currentVersion}).\n\n") +
                                I18n.t("Download and install it right here, or grab the APK from GitHub.")
                        )
                    }

                    else -> Text(
                        I18n.t("You're on the latest version (v%s).").replace("%s", s.currentVersion)
                    )
                }
            }
        },
        confirmButton = {
            val dl = downloading
            if (dl == null && !installed && error == null && s?.available == true) {
                TextButton(onClick = {
                    scope.launch {
                        downloading = 0f
                        val result = Updater.download(
                            context,
                            onProgress = { done, total ->
                                // onProgress runs on a background thread — hop back to main.
                                scope.launch {
                                    downloading = if (total > 0) done.toFloat() / total else 0f
                                }
                            },
                            url = s?.apkUrl ?: Updater.UPDATE_URL,
                        )
                        downloading = null
                        result.fold(
                            onSuccess = { file: File ->
                                when {
                                    !Updater.canInstall(context) -> {
                                        error =
                                            "Unknown apps are blocked for Hikari. " +
                                                "Grant \"Install unknown apps\" on the next screen, then tap Download again."
                                        Updater.openInstallSettings(context)
                                    }

                                    Updater.install(context, file) -> installed = true

                                    else -> error =
                                        "The system installer couldn't open. Grab the APK from GitHub instead."
                                }
                            },
                            onFailure = { e ->
                                error = "Download failed: ${e.message}"
                            }
                        )
                    }
                }) { Text(tr("Download & install")) }
            }
        },
        dismissButton = {
            if (installed || error != null) {
                TextButton(onClick = onDismiss) { Text(tr("Close")) }
            } else if (!checking && downloading == null) {
                TextButton(onClick = {
                    if (s?.available == true) {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse(Updater.RELEASES_URL))
                        )
                    }
                    onDismiss()
                }) { Text(if (s?.available == true) I18n.t("Open GitHub") else I18n.t("Close")) }
            }
        }
    )
}

@Composable
private fun Spacer8() {
    androidx.compose.foundation.layout.Spacer(Modifier.height(12.dp))
}
