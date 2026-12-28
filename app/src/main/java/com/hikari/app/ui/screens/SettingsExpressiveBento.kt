package com.hikari.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hikari.app.i18n.tr
import com.hikari.app.ui.theme.ExpressiveArtKind
import com.hikari.app.ui.theme.ExpressiveBentoArt
import com.hikari.app.ui.theme.ExpressivePrefs
import com.hikari.app.ui.theme.ExpressiveScallopShape
import com.hikari.app.ui.theme.ExpressiveSoftScallopShape
import com.hikari.app.ui.theme.HikariThemeMode
import com.hikari.app.ui.theme.rememberExpressivePalette

/**
 * Material 3 Expressive Bento Settings home matching the illustrated pastel/dynamic
 * card grid. Every tile is wired directly to a real Hikari screen/folder/action.
 */
@Composable
internal fun SettingsExpressiveBento(
    currentTheme: HikariThemeMode,
    onToggleLightDark: () -> Unit,
    onOpenAppearance: () -> Unit,
    onOpenLayout: () -> Unit,
    onOpenPlayback: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenStudioHub: () -> Unit,
    onOpenIntegrations: () -> Unit,
    onOpenDebrid: () -> Unit,
    onOpenExtensions: () -> Unit,
    onOpenCatalog: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenNetwork: () -> Unit,
    onOpenStorage: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenCustomize: () -> Unit,
    onOpenAbout: () -> Unit,
) {
    val context = LocalContext.current
    ExpressivePrefs.ensureLoaded(context)
    val dynamicOn by ExpressivePrefs.dynamicColor.collectAsState()
    val softerOn by ExpressivePrefs.softerBg.collectAsState()
    val pal = rememberExpressivePalette()
    val isLight = currentTheme.isLight

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // ── Full-width Theme Banner (one-tap Dark ↔ Light + waves artwork) ──
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(106.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(pal.cardStrong.copy(alpha = if (isLight) 0.72f else 0.85f))
                .clickable(onClick = onToggleLightDark),
        ) {
            ExpressiveBentoArt(
                kind = ExpressiveArtKind.THEME_WAVES,
                modifier = Modifier.fillMaxSize(),
            )
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        tr("Theme"),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = pal.ink,
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        if (isLight) tr("Light mode · Tap for Dark") else tr("Dark mode · Tap for Light"),
                        fontSize = 12.5.sp,
                        color = pal.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .clip(CircleShape)
                        .background(pal.card.copy(alpha = 0.72f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(ExpressiveScallopShape)
                            .background(pal.accent),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            if (isLight) Icons.Filled.DarkMode else Icons.Filled.LightMode,
                            contentDescription = tr("Toggle Dark or Light mode"),
                            tint = pal.onAccent,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
        }

        // ── Dynamic Color Wallpaper & Softer Background Card ──
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(pal.card)
                .padding(horizontal = 18.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { ExpressivePrefs.setDynamicColor(context, !dynamicOn) },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(ExpressiveSoftScallopShape)
                        .background(pal.accentSoft),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = pal.accent,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        tr("Dynamic Wallpaper Color"),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = pal.ink,
                    )
                    Text(
                        if (dynamicOn) tr("Matches your wallpaper (Android 12+) · Sage fallback")
                        else tr("Using built-in Sage Pastel palette"),
                        fontSize = 11.5.sp,
                        color = pal.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Switch(
                    checked = dynamicOn,
                    onCheckedChange = { ExpressivePrefs.setDynamicColor(context, it) },
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(pal.cardSoft)
                    .clickable { ExpressivePrefs.setSofterBg(context, !softerOn) }
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        tr("Softer background"),
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = pal.ink,
                    )
                    Text(
                        tr("Gently deeper tonal canvas & cards"),
                        fontSize = 11.sp,
                        color = pal.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Switch(
                    checked = softerOn,
                    onCheckedChange = { ExpressivePrefs.setSofterBg(context, it) },
                )
            }
        }

        // ── 2-col: Appearance | Home layout ──
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ExpressiveBentoTile(
                title = tr("Appearance"),
                subtitle = tr("Theme, accent colors, font"),
                art = ExpressiveArtKind.APPEARANCE_SWATCH,
                onClick = onOpenAppearance,
                modifier = Modifier.weight(1f),
            )
            ExpressiveBentoTile(
                title = tr("Home layout"),
                subtitle = tr("Grid, scale, taskbar"),
                art = ExpressiveArtKind.HOME_LAYOUT,
                onClick = onOpenLayout,
                modifier = Modifier.weight(1f),
            )
        }

        // ── Full-width: Playback & player ──
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(94.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(pal.card)
                .clickable(onClick = onOpenPlayback),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        tr("Playback & player"),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = pal.ink,
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        tr("MPV, ExoPlayer, subtitles & audio"),
                        fontSize = 12.sp,
                        color = pal.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                ExpressiveBentoArt(
                    kind = ExpressiveArtKind.PLAYBACK_WAVEFORM,
                    modifier = Modifier.width(136.dp).height(64.dp),
                )
            }
        }

        // ── 2-col: Music Equalizer | Studio Hub ──
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ExpressiveBentoTile(
                title = tr("Music equalizer"),
                subtitle = tr("Presets, audio & boosts"),
                art = ExpressiveArtKind.EQUALIZER_BARS,
                onClick = onOpenEqualizer,
                modifier = Modifier.weight(1f),
            )
            ExpressiveBentoTile(
                title = tr("Studio Hub"),
                subtitle = tr("Layouts, translator & waits"),
                art = ExpressiveArtKind.AI_CURATOR,
                onClick = onOpenStudioHub,
                modifier = Modifier.weight(1f),
            )
        }

        // ── 2-col: Integrations | Debrid & Cloud ──
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ExpressiveBentoTile(
                title = tr("Integrations & accounts"),
                subtitle = tr("Trackers, TMDB & profiles"),
                art = ExpressiveArtKind.INTEGRATIONS,
                onClick = onOpenIntegrations,
                modifier = Modifier.weight(1f),
            )
            ExpressiveBentoTile(
                title = tr("Debrid & Media"),
                subtitle = tr("Cloud streaming & servers"),
                art = ExpressiveArtKind.DEBRID_CLOUD,
                onClick = onOpenDebrid,
                modifier = Modifier.weight(1f),
            )
        }

        // ── 2-col: Extensions | Content & catalog ──
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ExpressiveBentoTile(
                title = tr("Extensions & repos"),
                subtitle = tr("Add-ons, clones & languages"),
                art = ExpressiveArtKind.EXTENSIONS,
                onClick = onOpenExtensions,
                modifier = Modifier.weight(1f),
            )
            ExpressiveBentoTile(
                title = tr("Content & catalog"),
                subtitle = tr("Sources & regional filters"),
                art = ExpressiveArtKind.CATALOG_GRID,
                onClick = onOpenCatalog,
                modifier = Modifier.weight(1f),
            )
        }

        // ── 2-col: Downloads | Net Shield ──
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ExpressiveBentoTile(
                title = tr("Downloads"),
                subtitle = tr("Offline videos & storage"),
                art = ExpressiveArtKind.DOWNLOADS,
                onClick = onOpenDownloads,
                modifier = Modifier.weight(1f),
            )
            ExpressiveBentoTile(
                title = tr("Net Shield"),
                subtitle = tr("DNS, proxies & privacy"),
                art = ExpressiveArtKind.NET_SHIELD,
                onClick = onOpenNetwork,
                modifier = Modifier.weight(1f),
            )
        }

        // ── Bottom 2x2 Scalloped Icon Tiles (Storage, Backup, Customize, About) ──
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ExpressiveScallopTile(
                icon = Icons.Filled.Storage,
                title = tr("Storage"),
                subtitle = tr("Clear data & app storage"),
                onClick = onOpenStorage,
                modifier = Modifier.weight(1f),
            )
            ExpressiveScallopTile(
                icon = Icons.Filled.Backup,
                title = tr("Backup"),
                subtitle = tr("Export & restore"),
                onClick = onOpenBackup,
                modifier = Modifier.weight(1f),
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ExpressiveScallopTile(
                icon = Icons.Filled.Tune,
                title = tr("Customize"),
                subtitle = tr("Fine-tune controls"),
                onClick = onOpenCustomize,
                modifier = Modifier.weight(1f),
            )
            ExpressiveScallopTile(
                icon = Icons.Filled.Info,
                title = tr("About"),
                subtitle = tr("Version & updates"),
                onClick = onOpenAbout,
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(18.dp))
    }
}

@Composable
private fun ExpressiveBentoTile(
    title: String,
    subtitle: String,
    art: ExpressiveArtKind,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pal = rememberExpressivePalette()
    Column(
        modifier = modifier
            .heightIn(min = 138.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(pal.card)
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            contentAlignment = Alignment.TopEnd,
        ) {
            ExpressiveBentoArt(
                kind = art,
                modifier = Modifier.fillMaxWidth(0.84f).height(50.dp),
            )
        }
        Spacer(Modifier.height(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                title,
                fontSize = 14.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.ExtraBold,
                color = pal.ink,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                subtitle,
                fontSize = 11.5.sp,
                lineHeight = 15.sp,
                color = pal.inkMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ExpressiveScallopTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pal = rememberExpressivePalette()
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .background(pal.card)
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(ExpressiveScallopShape)
                .background(pal.accent),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = pal.onAccent,
                modifier = Modifier.size(21.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = pal.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                subtitle,
                fontSize = 11.sp,
                color = pal.inkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
