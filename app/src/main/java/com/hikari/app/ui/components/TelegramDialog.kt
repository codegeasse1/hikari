package com.hikari.app.ui.components
import com.hikari.app.i18n.tr
import com.hikari.app.i18n.I18n

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.hikari.app.ui.premium.PremiumActionPill
import com.hikari.app.ui.premium.isPremiumUi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import com.hikari.app.ui.DISCORD_INVITE_URL
import com.hikari.app.ui.REDDIT_COMMUNITY_URL
import com.hikari.app.ui.TELEGRAM_CHANNEL_URL
import com.hikari.app.ui.openCommunity
import com.hikari.app.ui.openTelegram

@Composable
fun TelegramDialog(
    context: Context,
    onDismiss: () -> Unit,
    onDontShowAgain: () -> Unit,
) {
    var dontShow by remember { mutableStateOf(false) }
    val closeFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        delay(250L)
        runCatching { closeFocus.requestFocus() }
    }

    if (isPremiumUi() || com.hikari.app.ui.theme.isExpressiveUi()) {
        GlassDialog(onDismiss = { if (dontShow) onDontShowAgain() else onDismiss() }, title = tr("Join the Hikari community")) {
            Text(
                tr("For any query, support, bug reports, title requests or feature " + "ideas — or just to keep up with new releases — join us: ") +
                    I18n.t("Telegram for the fastest reply, Reddit and Discord too."),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 12.dp).clickable { dontShow = !dontShow },
            ) {
                Checkbox(checked = dontShow, onCheckedChange = { dontShow = it })
                Text(tr("Don't show this again"), style = MaterialTheme.typography.bodySmall)
            }
            Spacer(Modifier.height(14.dp))
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PremiumActionPill(
                    label = tr("Join Telegram"),
                    icon = Icons.Filled.Send,
                    onClick = {
                        openTelegram(context, TELEGRAM_CHANNEL_URL)
                        if (dontShow) onDontShowAgain() else onDismiss()
                    },
                    primary = true,
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(vertical = 11.dp),
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PremiumActionPill(
                        label = tr("Join Reddit"),
                        onClick = {
                            openCommunity(context, REDDIT_COMMUNITY_URL)
                            if (dontShow) onDontShowAgain() else onDismiss()
                        },
                        primary = false,
                        modifier = Modifier.weight(1f),
                    )
                    PremiumActionPill(
                        label = tr("Join Discord"),
                        onClick = {
                            openCommunity(context, DISCORD_INVITE_URL)
                            if (dontShow) onDontShowAgain() else onDismiss()
                        },
                        primary = false,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
        return
    }

    AlertDialog(
        shape = if (com.hikari.app.ui.theme.isExpressiveUi()) androidx.compose.foundation.shape.RoundedCornerShape(28.dp) else androidx.compose.material3.AlertDialogDefaults.shape,
        containerColor = if (com.hikari.app.ui.theme.isExpressiveUi()) androidx.compose.material3.MaterialTheme.colorScheme.surfaceContainerLow else androidx.compose.material3.AlertDialogDefaults.containerColor,
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                Icons.Filled.Send,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp),
            )
        },
        title = { Text(tr("Join the Hikari community")) },
        text = {
            Column {
                Text(
                    tr("For any query, support, bug reports, title requests or feature " + "ideas — or just to keep up with new releases — join us: ") +
                        I18n.t("Telegram for the fastest reply, Reddit and Discord too.")
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .padding(top = 14.dp)
                        .clickable { dontShow = !dontShow },
                ) {
                    Checkbox(checked = dontShow, onCheckedChange = { dontShow = it })
                    Text(tr("Don't show this again"))
                }
            }
        },
        confirmButton = {
            Column(horizontalAlignment = Alignment.End) {
                TextButton(onClick = {
                    openTelegram(context, TELEGRAM_CHANNEL_URL)
                    if (dontShow) onDontShowAgain() else onDismiss()
                }) { Text(tr("Join Telegram")) }
                TextButton(onClick = {
                    openCommunity(context, REDDIT_COMMUNITY_URL)
                    if (dontShow) onDontShowAgain() else onDismiss()
                }) { Text(tr("Join Reddit")) }
                TextButton(onClick = {
                    openCommunity(context, DISCORD_INVITE_URL)
                    if (dontShow) onDontShowAgain() else onDismiss()
                }) { Text(tr("Join Discord")) }
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    if (dontShow) onDontShowAgain() else onDismiss()
                },
                modifier = Modifier.focusRequester(closeFocus)
            ) { Text(tr("Close")) }
        },
    )
}
