// SPDX-License-Identifier: GPL-3.0-or-later
package com.hikari.app.iptv.kestrel

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.request.ImageRequest

/**
 * Hikari-side glue for the ported Kestrel IPTV section: the small designsystem
 * surface the Kestrel screens were written against (theme accent, image
 * requests, TV focus helpers, nav clearance), reimplemented on Hikari's
 * Compose/Coil2 stack with the same call signatures, plus the host that
 * wires list/manage/player together the way Kestrel's navigation does.
 */
object KestrelIptvColors {
    val accent: Color = Color(0xFFEF4444)
}

@Composable
fun WithoutPlatformOverscroll(content: @Composable () -> Unit) {
    content()
}

@Composable
fun kestrelNavClearance(): Dp = 80.dp

@Composable
fun rememberKestrelImageRequest(
    url: String?,
    headers: Map<String, String> = emptyMap(),
    width: Int = 0,
    height: Int = 0
): ImageRequest? {
    val context = LocalContext.current
    return remember(url, width, height) {
        if (url.isNullOrBlank()) {
            null
        } else {
            val builder = ImageRequest.Builder(context)
                .data(url)
                .crossfade(false)
            if (width > 0 && height > 0) builder.size(width, height)
            builder.build()
        }
    }
}

@Composable
fun rememberKestrelTvImageRequest(
    url: String?,
    headers: Map<String, String> = emptyMap(),
    width: Int = 0,
    height: Int = 0,
    fastScroll: Boolean = false
): ImageRequest? = rememberKestrelImageRequest(url = url, headers = headers, width = width, height = height)

@Composable
fun rememberIsTvLayout(mode: AppDeviceMode = AppDeviceMode.AUTO): Boolean {
    val config = LocalConfiguration.current
    return when (mode) {
        AppDeviceMode.TV -> true
        AppDeviceMode.PHONE -> false
        AppDeviceMode.AUTO ->
            (config.uiMode and Configuration.UI_MODE_TYPE_MASK) == Configuration.UI_MODE_TYPE_TELEVISION ||
                config.smallestScreenWidthDp >= 600
    }
}

val LocalTvOpenSidebar = compositionLocalOf<(() -> Unit)?> { null }

fun Modifier.tvFocusable(
    shape: Shape = CircleShape,
    focusedScale: Float = 1.03f,
    focusedBorderColor: Color = Color.White,
    unfocusedBorderColor: Color = Color.Transparent,
    focusedBackground: Color = Color.Transparent,
    unfocusedBackground: Color = Color.Transparent,
    focusedBorderWidth: Dp = 1.4.dp,
    unfocusedBorderWidth: Dp = 1.dp,
    focusRequester: FocusRequester? = null,
    onClick: () -> Unit
): Modifier = composed {
    var focused by remember { mutableStateOf(false) }
    var mod = this
        .graphicsLayer {
            val s = if (focused) focusedScale else 1f
            scaleX = s
            scaleY = s
        }
        .background(if (focused) focusedBackground else unfocusedBackground, shape)
        .border(
            width = if (focused) focusedBorderWidth else unfocusedBorderWidth,
            color = if (focused) focusedBorderColor else unfocusedBorderColor,
            shape = shape
        )
        .onFocusChanged { focused = it.isFocused || it.hasFocus }
    if (focusRequester != null) mod = mod.focusRequester(focusRequester)
    mod
        .focusable()
        .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = onClick
        )
}

@Composable
fun TvModalFocusScope(
    modifier: Modifier = Modifier,
    initialFocus: FocusRequester? = null,
    onDismissRequest: () -> Unit = {},
    useDialogWindow: Boolean = true,
    content: @Composable () -> Unit
) {
    val fr = initialFocus
    LaunchedEffect(fr) {
        if (fr != null) runCatching { fr.requestFocus() }
    }
    BackHandler { onDismissRequest() }
    Box(modifier) { content() }
}

private enum class KestrelIptvDest { LIST, MANAGE, PLAYER }

/**
 * The IPTV tab destination: phone list (Kestrel IptvScreen) or the TV
 * variant (Kestrel TvIptvScreen), with Manage and the channel player as
 * internal destinations exactly as in Kestrel's navigation graph.
 */
@Composable
fun KestrelIptvHostScreen(onExitTab: () -> Unit) {
    val context = LocalContext.current
    val repository = remember { KestrelIptvRepository(context.applicationContext) }
    val viewModel = remember(repository) { IptvViewModel(repository, repository.httpClient) }
    val isTv = rememberIsTvLayout()
    var dest by remember { mutableStateOf(KestrelIptvDest.LIST) }
    var channelId by remember { mutableStateOf<String?>(null) }

    BackHandler(enabled = dest != KestrelIptvDest.LIST) {
        dest = KestrelIptvDest.LIST
    }

    when (dest) {
        KestrelIptvDest.LIST -> {
            if (isTv) {
                TvIptvScreen(
                    viewModel = viewModel,
                    onOpenChannel = { id ->
                        channelId = id
                        dest = KestrelIptvDest.PLAYER
                    },
                    onOpenManage = { dest = KestrelIptvDest.MANAGE }
                )
            } else {
                IptvScreen(
                    viewModel = viewModel,
                    onOpenChannel = { id ->
                        channelId = id
                        dest = KestrelIptvDest.PLAYER
                    },
                    onOpenManage = { dest = KestrelIptvDest.MANAGE },
                    onBack = onExitTab
                )
            }
        }
        KestrelIptvDest.MANAGE -> {
            IptvManageScreen(
                viewModel = viewModel,
                onBack = { dest = KestrelIptvDest.LIST }
            )
        }
        KestrelIptvDest.PLAYER -> {
            IptvPlayerScreen(
                initialChannelId = channelId.orEmpty(),
                viewModel = viewModel,
                appDeviceMode = AppDeviceMode.AUTO,
                onBack = { dest = KestrelIptvDest.LIST }
            )
        }
    }
}
