package com.hikari.app.universal

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.ScrollableDefaults
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage

/** Placeholder blur-style token: the settings page passes it through to the
 *  frosted surfaces below, which render as plain tinted surfaces here. */
enum class UniversalBlurSettings { DEFAULT }

data class UniversalUiSettings(val amoledBlack: Boolean = false)

@Immutable
internal data class AuraResolvedStyle(
    val settings: UniversalUiSettings,
    val accent: Color,
    val onAccent: Color,
    val blurSettings: UniversalBlurSettings,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val divider: Color,
    val isInsideAuraHost: Boolean
)

@Composable
internal fun rememberAuraResolvedStyle(): AuraResolvedStyle {
    val cs = MaterialTheme.colorScheme
    return AuraResolvedStyle(
        settings = UniversalUiSettings(),
        accent = cs.primary,
        onAccent = cs.onPrimary,
        blurSettings = UniversalBlurSettings.DEFAULT,
        textPrimary = cs.onSurface,
        textSecondary = cs.onSurfaceVariant,
        textMuted = cs.onSurfaceVariant.copy(alpha = 0.72f),
        divider = cs.outline.copy(alpha = 0.35f),
        isInsideAuraHost = true
    )
}

@Composable
fun AnisuAmbientCirclesBackground(
    settings: UniversalUiSettings,
    modifier: Modifier = Modifier,
    dynamicTintColor: Color? = null
) {
    Box(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
}

@Composable
fun AnisuFrostedCard(
    blurSettings: UniversalBlurSettings,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    baseTint: Color = Color.Unspecified,
    isMenuSurface: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val tint = if (baseTint == Color.Unspecified) MaterialTheme.colorScheme.surfaceVariant else baseTint
    Box(
        modifier = modifier
            .clip(shape)
            .background(tint.copy(alpha = 0.92f))
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f), shape),
        content = content
    )
}

@Composable
fun AnisuFrostedTopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    blurSettings: UniversalBlurSettings = UniversalBlurSettings.DEFAULT,
    maxTitleLines: Int = Int.MAX_VALUE,
    trailing: @Composable (() -> Unit)? = null
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.94f))
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (onBack != null) {
                IconButton(onClick = onBack, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                }
            }
            Text(
                text = title,
                modifier = Modifier.weight(1f),
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = maxTitleLines
            )
            if (trailing != null) trailing()
        }
    }
}

@Composable
fun AuraToggleSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val thumbProgress by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMedium),
        label = "aura_switch_thumb"
    )
    val trackColor = if (checked) accent else MaterialTheme.colorScheme.surfaceVariant
    Box(
        modifier = modifier
            .width(50.dp)
            .height(28.dp)
            .clip(CircleShape)
            .background(trackColor)
            .border(1.dp, if (checked) accent.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outline, CircleShape)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onCheckedChange(!checked) }
            .padding(3.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = 22.dp * thumbProgress)
                .size(22.dp)
                .shadow(4.dp, CircleShape, ambientColor = Color.Black, spotColor = Color.Black)
                .clip(CircleShape)
                .background(Color.White)
        )
    }
}

@Composable
internal fun AuraSectionLabel(text: String) {
    Text(
        text = text,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.9.sp,
        modifier = Modifier.padding(start = 6.dp, bottom = 6.dp)
    )
}

@Composable
internal fun AuraCircleIconBadge(
    icon: ImageVector,
    accent: Color,
    size: Dp = 40.dp
) {
    Box(
        modifier = Modifier.size(size).clip(CircleShape).background(accent.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = accent, modifier = Modifier.size(size * 0.5f))
    }
}

@Composable
internal fun auraTextFieldColors(accent: Color): TextFieldColors {
    val cs = MaterialTheme.colorScheme
    return OutlinedTextFieldDefaults.colors(
        focusedTextColor = cs.onSurface,
        unfocusedTextColor = cs.onSurface,
        focusedBorderColor = accent,
        unfocusedBorderColor = cs.outline,
        focusedContainerColor = cs.surfaceVariant,
        unfocusedContainerColor = cs.surface,
        focusedLabelColor = accent,
        unfocusedLabelColor = cs.onSurfaceVariant,
        cursorColor = accent
    )
}

@Composable
internal fun RepoAvatarBadge(
    name: String,
    iconUrl: String?,
    tint: Color,
    size: Dp = 42.dp
) {
    val initial = name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "U"
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(13.dp))
            .background(tint.copy(alpha = 0.14f))
            .border(1.dp, tint.copy(alpha = 0.30f), RoundedCornerShape(13.dp)),
        contentAlignment = Alignment.Center
    ) {
        if (!iconUrl.isNullOrBlank()) {
            AsyncImage(
                model = iconUrl,
                contentDescription = name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(text = initial, color = tint, fontSize = 16.sp, fontWeight = FontWeight.Black)
        }
    }
}

@Composable
internal fun rememberUniversalFling(): FlingBehavior = ScrollableDefaults.flingBehavior()

@Immutable
internal data class AuraPluginInfoModel(
    val name: String,
    val ecosystem: String,
    val version: String,
    val tags: List<String>,
    val language: String,
    val description: String,
    val repoName: String,
    val sourceUrl: String?,
    val iconUrl: String?,
    val authors: List<String> = emptyList(),
    val isReaderSource: Boolean = false,
    val isAudioSource: Boolean = false
)

@Composable
internal fun AuraPluginInfoOverlay(
    info: AuraPluginInfoModel,
    isBusy: Boolean,
    isInstalled: Boolean,
    hasUpdate: Boolean = false,
    isConfigurable: Boolean = false,
    onDismiss: () -> Unit,
    onPrimaryAction: () -> Unit,
    secondaryActionLabel: String? = null,
    onSecondaryAction: (() -> Unit)? = null,
    onTest: (() -> Unit)? = null,
    testStatusText: String? = null,
    testPassed: Boolean? = null,
    onConfigure: (() -> Unit)? = null
) {
    val style = rememberAuraResolvedStyle()
    BackHandler(enabled = true, onBack = onDismiss)
    Box(
        modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.72f)).clickable { onDismiss() },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth().padding(20.dp).clickable(enabled = false) {}
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    RepoAvatarBadge(name = info.name, iconUrl = info.iconUrl, tint = style.accent, size = 46.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = info.name, color = MaterialTheme.colorScheme.onSurface, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 2)
                        Text(text = info.ecosystem + " - " + info.version, color = style.textSecondary, fontSize = 12.5.sp, maxLines = 1)
                    }
                }
                if (info.tags.isNotEmpty()) {
                    Text(text = info.tags.joinToString(" - "), color = style.accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
                Text(text = info.description, color = style.textSecondary, fontSize = 13.sp, lineHeight = 19.sp)
                Text(text = "Language: " + info.language, color = style.textMuted, fontSize = 12.sp)
                Text(text = info.repoName, color = style.textMuted, fontSize = 12.sp, maxLines = 2)
                info.sourceUrl?.takeIf { it.isNotBlank() }?.let { url ->
                    Text(text = url, color = style.textMuted, fontSize = 12.sp, maxLines = 2)
                }
                if (!testStatusText.isNullOrBlank()) {
                    Text(
                        text = testStatusText,
                        color = if (testPassed == true) Color(0xFF4ADE80) else Color(0xFFFBBF24),
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (onTest != null) {
                        OutlinedButton(onClick = onTest, enabled = !isBusy) {
                            Text(if (isBusy) "Testing..." else "Test")
                        }
                    }
                    if (onConfigure != null) {
                        OutlinedButton(onClick = onConfigure) { Text("Configure") }
                    }
                    Spacer(Modifier.weight(1f))
                    OutlinedButton(onClick = onDismiss) { Text("Close") }
                    Button(
                        onClick = onPrimaryAction,
                        colors = ButtonDefaults.buttonColors(containerColor = style.accent, contentColor = style.onAccent)
                    ) {
                        Text(if (isInstalled) "Remove" else "Add")
                    }
                }
            }
        }
    }
}

@Immutable
data class UniversalThemeColors(
    val surfaceLow: Color,
    val surface: Color,
    val surfaceHigh: Color,
    val canvas: Color,
    val accent: Color,
    val borderSubtle: Color,
    val textPrimary: Color,
    val onAccent: Color,
    val textSecondary: Color,
    val statusError: Color,
    val borderStrong: Color,
    val accentDim: Color,
    val textMuted: Color,
    val statusSuccess: Color
)

object UniversalTvTheme {
    val colors: UniversalThemeColors
        @Composable get() {
            if (com.hikari.app.tv.TvMode.current()) {
                return UniversalThemeColors(
                    surfaceLow = com.hikari.app.tv.TvObsidian.SurfaceCard,
                    surface = com.hikari.app.tv.TvObsidian.SurfaceElevated,
                    surfaceHigh = com.hikari.app.tv.TvObsidian.SurfaceHigh,
                    canvas = com.hikari.app.tv.TvObsidian.Background,
                    accent = com.hikari.app.tv.TvObsidian.Accent,
                    borderSubtle = com.hikari.app.tv.TvObsidian.GlassEdge,
                    textPrimary = com.hikari.app.tv.TvObsidian.TextPrimary,
                    onAccent = com.hikari.app.tv.TvObsidian.OnAccent,
                    textSecondary = com.hikari.app.tv.TvObsidian.TextSecondary,
                    statusError = com.hikari.app.tv.TvObsidian.Error,
                    borderStrong = com.hikari.app.tv.TvObsidian.GlassEdgeStrong,
                    accentDim = com.hikari.app.tv.TvObsidian.AccentSoft,
                    textMuted = com.hikari.app.tv.TvObsidian.TextMuted,
                    statusSuccess = com.hikari.app.tv.TvObsidian.Success
                )
            }
            val cs = MaterialTheme.colorScheme
            return UniversalThemeColors(
                surfaceLow = cs.surfaceVariant,
                surface = cs.surface,
                surfaceHigh = cs.surfaceVariant,
                canvas = cs.background,
                accent = cs.primary,
                borderSubtle = cs.outline.copy(alpha = 0.35f),
                textPrimary = cs.onSurface,
                onAccent = cs.onPrimary,
                textSecondary = cs.onSurfaceVariant,
                statusError = cs.error,
                borderStrong = cs.outline,
                accentDim = cs.primary.copy(alpha = 0.22f),
                textMuted = cs.onSurfaceVariant.copy(alpha = 0.72f),
                statusSuccess = Color(0xFF4ADE80)
            )
        }
}
