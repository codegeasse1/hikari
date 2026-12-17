package com.hikari.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.ClipboardManager
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString

/**
 * Clipboard guard for OEMs that deny clipboard reads even to the focused
 * app (Flyme / Meizu AppOps: "READ_CLIPBOARD not allowed" SecurityException
 * from ClipboardManager.getPrimaryClip). Compose foundation 1.7.6 pastes
 * with no try/catch, so a denied read crashed the app from inside a
 * Dialog's text field on Ctrl+V / long-press Paste. Delegating to the real
 * manager but turning any read failure into "nothing to paste" makes every
 * text field in the app crash-proof while leaving allowed pastes intact.
 */
@Composable
fun safeClipboardManager(): ClipboardManager {
    val real = LocalClipboardManager.current
    return remember(real) {
        object : ClipboardManager {
            override fun getText(): AnnotatedString? =
                runCatching { real.getText() }.getOrNull()

            override fun setText(annotatedString: AnnotatedString) {
                runCatching { real.setText(annotatedString) }
            }

            override fun getPrimaryClipDescription(): android.content.ClipDescription? =
                runCatching { real.getPrimaryClipDescription() }.getOrNull()
        }
    }
}
