package com.hikari.app.music

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Notes
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import coil.compose.AsyncImage
import com.hikari.app.customization.HikariCustomConfig
import com.hikari.app.customization.MusicUiTemplate
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/** Palette & typography tokens unique to each of the 10 Music UI redesigns. */
data class MusicThemeSpec(
    val template: MusicUiTemplate,
    val bgTop: Color,
    val bgBottom: Color,
    val surface: Color,
    val surfaceAlt: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val accent: Color,
    val onAccent: Color,
    val border: Color,
    val isLight: Boolean,
    val mono: Boolean,
)

@Composable
fun musicThemeSpec(cfg: HikariCustomConfig): MusicThemeSpec {
    val cs = MaterialTheme.colorScheme
    return when (cfg.musicUiTemplate) {
        MusicUiTemplate.CLASSIC -> MusicThemeSpec(
            cfg.musicUiTemplate, cs.background, cs.background, cs.surface, cs.surfaceVariant,
            cs.onBackground, cs.onSurfaceVariant, cs.primary, cs.onPrimary,
            Color.White.copy(alpha = 0.08f), isLight = false, mono = false,
        )
        MusicUiTemplate.ORBITAL_ARC -> MusicThemeSpec(
            cfg.musicUiTemplate, Color(0xFF425C58), Color(0xFF172222), Color(0xFF20302E), Color(0xFF293C39),
            Color(0xFFF6F2EA), Color(0xFFC3CCC8), Color(0xFFE7B87D), Color(0xFF1D1A16),
            Color(0xFFE7B87D).copy(alpha = 0.25f), isLight = false, mono = false,
        )
        MusicUiTemplate.CLICKWHEEL_POD -> MusicThemeSpec(
            cfg.musicUiTemplate, Color(0xFF272729), Color(0xFF141416), Color(0xFF1E1E20), Color(0xFF2E2E31),
            Color(0xFFECEDEE), Color(0xFF9A9BA0), Color(0xFFD8D9DC), Color(0xFF141416),
            Color.White.copy(alpha = 0.10f), isLight = false, mono = false,
        )
        MusicUiTemplate.SCULPTED_SHEET -> MusicThemeSpec(
            cfg.musicUiTemplate, Color(0xFF100A09), Color(0xFF070709), Color(0xFF121215), Color(0xFF1D1D22),
            Color(0xFFFFFFFF), Color(0xFFA8A8B3), Color(0xFFFF5A1F), Color(0xFFFFFFFF),
            Color.White.copy(alpha = 0.09f), isLight = false, mono = false,
        )
        MusicUiTemplate.ARCH_GALLERY -> MusicThemeSpec(
            cfg.musicUiTemplate, Color(0xFFF5ECD7), Color(0xFFE9DAC0), Color(0xFFFCF6E8), Color(0xFFE1CFB0),
            Color(0xFF2E2014), Color(0xFF6B533E), Color(0xFF7A4420), Color(0xFFFCF6E8),
            Color(0xFF2E2014).copy(alpha = 0.15f), isLight = true, mono = false,
        )
        MusicUiTemplate.LYRIC_HALO -> MusicThemeSpec(
            cfg.musicUiTemplate, Color(0xFF3E352B), Color(0xFF0B0B0F), Color(0xFF141419), Color(0xFF222229),
            Color(0xFFF8F8F5), Color(0xFF9FA0AA), Color(0xFFC5E84C), Color(0xFF101308),
            Color(0xFFC5E84C).copy(alpha = 0.24f), isLight = false, mono = false,
        )
        MusicUiTemplate.VINYL_STUDIO -> MusicThemeSpec(
            cfg.musicUiTemplate, Color(0xFF231812), Color(0xFF0D0907), Color(0xFF1A120E), Color(0xFF2A1D16),
            Color(0xFFF5EBD8), Color(0xFFBBA892), Color(0xFFD99152), Color(0xFF1B1008),
            Color(0xFFD99152).copy(alpha = 0.25f), isLight = false, mono = false,
        )
        MusicUiTemplate.CASSETTE_RETRO -> MusicThemeSpec(
            cfg.musicUiTemplate, Color(0xFF15191F), Color(0xFF0E1116), Color(0xFF1B2028), Color(0xFF252C36),
            Color(0xFFEBF1F8), Color(0xFF8E9AAA), Color(0xFF38BDF8), Color(0xFF07131B),
            Color(0xFF38BDF8).copy(alpha = 0.36f), isLight = false, mono = true,
        )
        MusicUiTemplate.SPLIT_DECK -> MusicThemeSpec(
            cfg.musicUiTemplate, Color(0xFF0F131B), Color(0xFF0A0C12), Color(0xFF151A24), Color(0xFF1F2634),
            Color(0xFFF1F5F9), Color(0xFF94A3B8), Color(0xFF818CF8), Color(0xFF0C0E1B),
            Color(0xFF818CF8).copy(alpha = 0.24f), isLight = false, mono = false,
        )
        MusicUiTemplate.OLED_FOCUS -> MusicThemeSpec(
            cfg.musicUiTemplate, Color.Black, Color.Black, Color.Black, Color(0xFF0E0E10),
            Color.White, Color(0xFF8A8A91), Color.White, Color.Black,
            Color.White.copy(alpha = 0.14f), isLight = false, mono = false,
        )
    }
}

private fun fmtMusicMs(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    return (total / 60).toString() + ":" + (total % 60).toString().padStart(2, '0')
}

private fun fmtMusicRemain(pos: Long, dur: Long): String {
    val rem = ((dur - pos) / 1000).coerceAtLeast(0)
    return "-" + (rem / 60).toString() + ":" + (rem % 60).toString().padStart(2, '0')
}

private data class MusicNavEntry(val idx: Int, val label: String, val icon: ImageVector)

private val MUSIC_NAV_ITEMS = listOf(
    MusicNavEntry(0, "Home", Icons.Filled.Home),
    MusicNavEntry(1, "Search", Icons.Filled.Search),
    MusicNavEntry(2, "Library", Icons.Filled.LibraryMusic),
    MusicNavEntry(3, "Settings", Icons.Filled.Settings),
)

/** Completely distinct navigation bar shells for every redesigned Music UI. */
@Composable
fun MusicThemedBottomNav(
    spec: MusicThemeSpec,
    activeTab: Int,
    stackEmpty: Boolean,
    showLabels: Boolean,
    onSelect: (Int) -> Unit,
) {
    when (spec.template) {
        MusicUiTemplate.ORBITAL_ARC -> {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp)
                    .clip(RoundedCornerShape(50))
                    .background(spec.surface.copy(alpha = 0.92f))
                    .border(1.dp, spec.border, RoundedCornerShape(50))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MUSIC_NAV_ITEMS.forEach { n ->
                    val sel = activeTab == n.idx && stackEmpty
                    Column(
                        Modifier.clip(RoundedCornerShape(50))
                            .background(if (sel) spec.accent.copy(alpha = 0.22f) else Color.Transparent)
                            .clickable { onSelect(n.idx) }
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(n.icon, contentDescription = n.label, tint = if (sel) spec.accent else spec.textSecondary, modifier = Modifier.size(20.dp))
                        if (sel) Box(Modifier.padding(top = 3.dp).size(4.dp).clip(CircleShape).background(spec.accent))
                    }
                }
            }
        }
        MusicUiTemplate.CLICKWHEEL_POD -> {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF1A1A1C))
                    .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(16.dp))
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                MUSIC_NAV_ITEMS.forEach { n ->
                    val sel = activeTab == n.idx && stackEmpty
                    Column(
                        Modifier.clip(RoundedCornerShape(10.dp))
                            .background(if (sel) Color(0xFF323236) else Color.Transparent)
                            .clickable { onSelect(n.idx) }
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(n.icon, contentDescription = n.label, tint = if (sel) Color.White else spec.textSecondary, modifier = Modifier.size(19.dp))
                        if (showLabels) Text(n.label, fontSize = 9.5.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal, color = if (sel) Color.White else spec.textSecondary)
                    }
                }
            }
        }
        MusicUiTemplate.ARCH_GALLERY -> {
            Column(Modifier.fillMaxWidth().background(spec.bgTop)) {
                HorizontalDivider(color = spec.border, thickness = 0.8.dp)
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 10.dp, horizontal = 12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    MUSIC_NAV_ITEMS.forEach { n ->
                        val sel = activeTab == n.idx && stackEmpty
                        Column(
                            Modifier.clickable { onSelect(n.idx) }.padding(horizontal = 12.dp, vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Icon(n.icon, contentDescription = n.label, tint = if (sel) spec.textPrimary else spec.textSecondary.copy(alpha = 0.55f), modifier = Modifier.size(21.dp))
                            if (showLabels) Text(n.label.uppercase(), fontSize = 8.5.sp, fontWeight = if (sel) FontWeight.Black else FontWeight.Medium, letterSpacing = 0.8.sp, color = if (sel) spec.textPrimary else spec.textSecondary.copy(alpha = 0.6f))
                            Spacer(Modifier.height(2.dp))
                            if (sel) Box(Modifier.width(16.dp).height(2.dp).background(spec.textPrimary))
                        }
                    }
                }
            }
        }
        MusicUiTemplate.LYRIC_HALO -> {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(Color(0xFF1A1A20).copy(alpha = 0.94f))
                    .border(1.dp, spec.border, RoundedCornerShape(28.dp))
                    .padding(horizontal = 8.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MUSIC_NAV_ITEMS.forEach { n ->
                    val sel = activeTab == n.idx && stackEmpty
                    Row(
                        Modifier.clip(RoundedCornerShape(50))
                            .background(if (sel) spec.accent else Color.Transparent)
                            .clickable { onSelect(n.idx) }
                            .padding(horizontal = if (sel) 14.dp else 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(n.icon, contentDescription = n.label, tint = if (sel) spec.onAccent else spec.textSecondary, modifier = Modifier.size(19.dp))
                        if (sel && showLabels) Text(n.label, fontSize = 11.sp, fontWeight = FontWeight.Black, color = spec.onAccent)
                    }
                }
            }
        }
        MusicUiTemplate.CASSETTE_RETRO -> {
            Row(
                Modifier.fillMaxWidth().background(spec.surface)
                    .border(1.dp, spec.border)
                    .padding(vertical = 6.dp, horizontal = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                MUSIC_NAV_ITEMS.forEach { n ->
                    val sel = activeTab == n.idx && stackEmpty
                    Column(
                        Modifier.weight(1f)
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (sel) spec.accent else spec.surfaceAlt)
                            .clickable { onSelect(n.idx) }
                            .padding(vertical = 7.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(n.icon, contentDescription = n.label, tint = if (sel) spec.onAccent else spec.textPrimary, modifier = Modifier.size(17.dp))
                        if (showLabels) Text(n.label.uppercase(), fontSize = 8.5.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, color = if (sel) spec.onAccent else spec.textSecondary)
                    }
                }
            }
        }
        MusicUiTemplate.VINYL_STUDIO -> {
            Row(
                Modifier.fillMaxWidth().background(Color(0xFF140D0A))
                    .border(0.8.dp, spec.accent.copy(alpha = 0.25f))
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                MUSIC_NAV_ITEMS.forEach { n ->
                    val sel = activeTab == n.idx && stackEmpty
                    Column(
                        Modifier.clip(RoundedCornerShape(12.dp)).clickable { onSelect(n.idx) }.padding(horizontal = 14.dp, vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            Modifier.size(32.dp).clip(CircleShape)
                                .background(if (sel) spec.accent else Color.Transparent)
                                .border(if (sel) 0.dp else 1.dp, if (sel) Color.Transparent else spec.accent.copy(alpha = 0.28f), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(n.icon, contentDescription = n.label, tint = if (sel) spec.onAccent else spec.textSecondary, modifier = Modifier.size(17.dp))
                        }
                        if (showLabels) Text(n.label, fontSize = 9.5.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal, color = if (sel) spec.accent else spec.textSecondary)
                    }
                }
            }
        }
        MusicUiTemplate.SCULPTED_SHEET -> {
            Column(Modifier.fillMaxWidth().background(Color(0xFF0A0A0D))) {
                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                Row(Modifier.fillMaxWidth().padding(vertical = 9.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                    MUSIC_NAV_ITEMS.forEach { n ->
                        val sel = activeTab == n.idx && stackEmpty
                        Column(Modifier.clickable { onSelect(n.idx) }.padding(horizontal = 14.dp, vertical = 2.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(n.icon, contentDescription = n.label, tint = if (sel) spec.accent else spec.textSecondary, modifier = Modifier.size(21.dp))
                            if (showLabels) Text(n.label, fontSize = 10.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium, color = if (sel) Color.White else spec.textSecondary)
                        }
                    }
                }
            }
        }
        MusicUiTemplate.OLED_FOCUS -> {
            Column(Modifier.fillMaxWidth().background(Color.Black)) {
                HorizontalDivider(color = Color.White.copy(alpha = 0.14f), thickness = 0.5.dp)
                Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                    MUSIC_NAV_ITEMS.forEach { n ->
                        val sel = activeTab == n.idx && stackEmpty
                        Column(Modifier.clickable { onSelect(n.idx) }.padding(horizontal = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(n.icon, contentDescription = n.label, tint = if (sel) Color.White else Color(0xFF626269), modifier = Modifier.size(21.dp))
                            Spacer(Modifier.height(3.dp))
                            Box(Modifier.size(if (sel) 4.dp else 0.dp).clip(CircleShape).background(Color.White))
                        }
                    }
                }
            }
        }
        else -> Unit
    }
}

/** Vertical slim side rail for SPLIT_DECK mode. */
@Composable
fun MusicSplitSideRail(
    spec: MusicThemeSpec,
    activeTab: Int,
    stackEmpty: Boolean,
    showLabels: Boolean,
    onSelect: (Int) -> Unit,
) {
    Column(
        Modifier.width(64.dp).fillMaxHeight()
            .background(spec.surface)
            .border(0.6.dp, spec.border)
            .padding(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(spec.accent), contentAlignment = Alignment.Center) {
            Icon(Icons.Filled.MusicNote, contentDescription = null, tint = spec.onAccent, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.height(8.dp))
        MUSIC_NAV_ITEMS.forEach { n ->
            val sel = activeTab == n.idx && stackEmpty
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 6.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (sel) spec.accent.copy(alpha = 0.22f) else Color.Transparent)
                    .clickable { onSelect(n.idx) }
                    .padding(vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(n.icon, contentDescription = n.label, tint = if (sel) spec.accent else spec.textSecondary, modifier = Modifier.size(20.dp))
                if (showLabels) Text(n.label.take(5), fontSize = 8.5.sp, color = if (sel) spec.accent else spec.textSecondary, maxLines = 1)
            }
        }
    }
}

/** Distinct mini player bar styled to match each of the 10 Music UI templates. */
@UnstableApi
@Composable
fun MusicThemedMiniPlayer(
    spec: MusicThemeSpec,
    cfg: HikariCustomConfig,
    song: MSong,
    playing: Boolean,
    frac: Float,
    liked: Boolean,
    onOpen: () -> Unit,
) {
    val round = cfg.musicRoundnessDp.coerceIn(4, 30).dp
    val outerShape = when (spec.template) {
        MusicUiTemplate.ORBITAL_ARC, MusicUiTemplate.LYRIC_HALO -> RoundedCornerShape(50)
        MusicUiTemplate.CASSETTE_RETRO -> RoundedCornerShape(4.dp)
        MusicUiTemplate.OLED_FOCUS, MusicUiTemplate.ARCH_GALLERY -> RoundedCornerShape(0.dp)
        else -> RoundedCornerShape(round)
    }
    val bg = when (spec.template) {
        MusicUiTemplate.ARCH_GALLERY -> spec.surface
        MusicUiTemplate.OLED_FOCUS -> Color.Black
        MusicUiTemplate.CLICKWHEEL_POD -> Color(0xFF1E1E20)
        else -> spec.surface.copy(alpha = 0.94f)
    }
    Column(
        Modifier
            .fillMaxWidth()
            .padding(
                horizontal = if (spec.template == MusicUiTemplate.OLED_FOCUS || spec.template == MusicUiTemplate.ARCH_GALLERY) 0.dp else 10.dp,
                vertical = if (spec.template == MusicUiTemplate.OLED_FOCUS) 0.dp else 4.dp,
            )
            .clip(outerShape)
            .background(bg)
            .border(if (spec.template == MusicUiTemplate.OLED_FOCUS) 0.5.dp else 1.dp, spec.border, outerShape)
            .clickable(onClick = onOpen),
    ) {
        Row(
            Modifier.padding(start = 10.dp, end = 6.dp, top = 7.dp, bottom = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (cfg.musicShowMiniThumb) {
                val thumbShape = if (spec.template == MusicUiTemplate.ORBITAL_ARC || spec.template == MusicUiTemplate.LYRIC_HALO || spec.template == MusicUiTemplate.VINYL_STUDIO) CircleShape
                else RoundedCornerShape(if (spec.template == MusicUiTemplate.CASSETTE_RETRO) 4.dp else 10.dp)
                val inf = rememberInfiniteTransition(label = "mini-spin")
                val spin by inf.animateFloat(
                    initialValue = 0f,
                    targetValue = 360f,
                    animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Restart),
                    label = "mini-angle",
                )
                val spinMod = if (playing && (spec.template == MusicUiTemplate.VINYL_STUDIO || spec.template == MusicUiTemplate.ORBITAL_ARC)) Modifier.rotate(spin) else Modifier
                MusicCover(song.thumb, Modifier.size(40.dp).then(spinMod), thumbShape, 160)
                Spacer(Modifier.width(10.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(
                    song.title,
                    color = spec.textPrimary,
                    fontWeight = FontWeight.Bold,
                    fontFamily = if (spec.mono) FontFamily.Monospace else FontFamily.Default,
                    fontSize = 13.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    song.artist,
                    color = spec.textSecondary,
                    fontFamily = if (spec.mono) FontFamily.Monospace else FontFamily.Default,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (spec.template == MusicUiTemplate.CLICKWHEEL_POD || spec.template == MusicUiTemplate.LYRIC_HALO) {
                IconButton(onClick = { MusicStore.toggleLike(song) }, modifier = Modifier.size(34.dp)) {
                    Icon(if (liked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder, contentDescription = "Like", tint = if (liked) spec.accent else spec.textSecondary, modifier = Modifier.size(18.dp))
                }
            }
            IconButton(onClick = { MusicPlayer.togglePlay() }, modifier = Modifier.size(36.dp)) {
                Box(
                    Modifier.size(32.dp).clip(CircleShape).background(if (spec.template == MusicUiTemplate.LYRIC_HALO) spec.accent else Color.Transparent),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (playing) "Pause" else "Play",
                        tint = if (spec.template == MusicUiTemplate.LYRIC_HALO) spec.onAccent else spec.textPrimary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            IconButton(onClick = { MusicPlayer.next() }, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Filled.SkipNext, contentDescription = "Next", tint = spec.textPrimary, modifier = Modifier.size(20.dp))
            }
        }
        if (cfg.musicShowMiniProgress) {
            Box(Modifier.fillMaxWidth().height(2.5.dp).background(spec.textPrimary.copy(alpha = 0.12f))) {
                Box(Modifier.fillMaxWidth(frac).fillMaxHeight().background(spec.accent))
            }
        }
    }
}

/**
 * Full-screen Now Playing redesign dispatcher for all 9 non-classic Music UIs.
 * Every single layout uses a genuinely distinct geometry & control layout.
 */
@UnstableApi
@Composable
fun MusicThemedFullPlayer(
    spec: MusicThemeSpec,
    cfg: HikariCustomConfig,
    song: MSong,
    playing: Boolean,
    buffering: Boolean,
    shuffle: Boolean,
    repeat: Int,
    liked: Boolean,
    pos: Long,
    dur: Long,
    sourceLabel: String,
    mode: Int,
    onModeChange: (Int) -> Unit,
    lyrics: MLyrics?,
    dlState: Int,
    onDownload: () -> Unit,
    onShowQuality: () -> Unit,
    onSeek: (Float) -> Unit,
    onClose: () -> Unit,
    secondaryContent: @Composable () -> Unit,
) {
    val frac = if (dur > 0) (pos.toFloat() / dur).coerceIn(0f, 1f) else 0f
    when (spec.template) {
        MusicUiTemplate.ORBITAL_ARC -> OrbitalArcPlayer(
            spec, song, playing, buffering, shuffle, repeat, liked, pos, dur, frac, mode,
            onModeChange, dlState, onDownload, onSeek, onClose, secondaryContent,
        )
        MusicUiTemplate.CLICKWHEEL_POD -> ClickwheelPodPlayer(
            spec, song, playing, shuffle, repeat, liked, pos, dur, frac, mode,
            onModeChange, dlState, onDownload, onSeek, onClose, secondaryContent,
        )
        MusicUiTemplate.SCULPTED_SHEET -> SculptedSheetPlayer(
            spec, song, playing, buffering, shuffle, repeat, liked, pos, dur, frac, sourceLabel, mode,
            cfg.musicShowQualityHint, onModeChange, onShowQuality, onSeek, onClose, secondaryContent,
        )
        MusicUiTemplate.ARCH_GALLERY -> ArchGalleryPlayer(
            spec, song, playing, shuffle, repeat, liked, pos, dur, frac, mode,
            onModeChange, onSeek, onClose, secondaryContent,
        )
        MusicUiTemplate.LYRIC_HALO -> LyricHaloPlayer(
            spec, song, playing, buffering, shuffle, repeat, liked, pos, dur, frac, mode,
            lyrics, onModeChange, onSeek, onClose, secondaryContent,
        )
        MusicUiTemplate.VINYL_STUDIO -> VinylTurntablePlayer(
            spec, song, playing, shuffle, repeat, liked, pos, dur, frac, mode,
            onModeChange, onSeek, onClose, secondaryContent,
        )
        MusicUiTemplate.CASSETTE_RETRO -> CassetteTapePlayer(
            spec, song, playing, shuffle, repeat, liked, pos, dur, frac, sourceLabel, mode,
            onModeChange, onShowQuality, onSeek, onClose, secondaryContent,
        )
        MusicUiTemplate.SPLIT_DECK -> SplitDeckPlayer(
            spec, song, playing, shuffle, repeat, liked, pos, dur, frac, sourceLabel, mode,
            cfg.musicShowQualityHint, onModeChange, dlState, onDownload, onShowQuality, onSeek, onClose, secondaryContent,
        )
        MusicUiTemplate.OLED_FOCUS -> OledMonoPlayer(
            spec, song, playing, shuffle, repeat, liked, pos, dur, frac, mode,
            onModeChange, onSeek, onClose, secondaryContent,
        )
        MusicUiTemplate.CLASSIC -> Unit
    }
}

// ── 1. ORBITAL ARC (Reference Image 1): Circular cover + glowing radial arc seekbar ──
@UnstableApi
@Composable
private fun OrbitalArcPlayer(
    spec: MusicThemeSpec,
    song: MSong,
    playing: Boolean,
    buffering: Boolean,
    shuffle: Boolean,
    repeat: Int,
    liked: Boolean,
    pos: Long,
    dur: Long,
    frac: Float,
    mode: Int,
    onModeChange: (Int) -> Unit,
    dlState: Int,
    onDownload: () -> Unit,
    onSeek: (Float) -> Unit,
    onClose: () -> Unit,
    secondaryContent: @Composable () -> Unit,
) {
    Box(
        Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(spec.bgTop, spec.bgBottom))),
    ) {
        Column(
            Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onClose) { Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Close", tint = spec.textPrimary) }
                Text("Now Playing", color = spec.textPrimary.copy(alpha = 0.85f), fontSize = 14.sp, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                IconButton(onClick = onDownload) {
                    if (dlState == 1) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = spec.accent)
                    else Icon(if (dlState == 2) Icons.Filled.Check else Icons.Filled.MoreVert, contentDescription = "Download", tint = spec.textPrimary)
                }
            }
            Spacer(Modifier.height(14.dp))
            Text(song.title, color = spec.textPrimary, fontSize = 24.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
            Spacer(Modifier.height(4.dp))
            Text(song.artist, color = spec.textSecondary, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(12.dp))
            Text("${fmtMusicMs(pos)}  |  ${if (buffering) "…" else fmtMusicMs(dur)}", color = spec.textSecondary, fontSize = 12.sp)
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                if (mode != 0) {
                    Box(Modifier.fillMaxSize().padding(vertical = 8.dp)) { secondaryContent() }
                } else {
                    Box(
                        Modifier.size(286.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Canvas(
                            Modifier.fillMaxSize().pointerInput(Unit) {
                                detectTapGestures { off ->
                                    val cx = size.width / 2f
                                    val cy = size.height / 2f
                                    val ang = (Math.toDegrees(atan2((off.y - cy).toDouble(), (off.x - cx).toDouble())) + 360.0 + 90.0) % 360.0
                                    onSeek((ang / 360.0).toFloat().coerceIn(0f, 1f))
                                }
                            },
                        ) {
                            val stroke = 4.dp.toPx()
                            val inset = 10.dp.toPx()
                            val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
                            drawArc(Color.White.copy(alpha = 0.2f), 0f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(stroke))
                            val sweep = (frac * 360f).coerceIn(0f, 360f)
                            drawArc(spec.accent, -90f, sweep, false, Offset(inset, inset), arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
                            val rad = ((sweep - 90f) * PI / 180.0).toFloat()
                            val r = arcSize.width / 2f
                            val kx = size.width / 2f + cos(rad) * r
                            val ky = size.height / 2f + sin(rad) * r
                            drawCircle(spec.accent, radius = 7.dp.toPx(), center = Offset(kx, ky))
                        }
                        MusicCover(song.thumb, Modifier.size(236.dp), CircleShape, 800)
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { onModeChange(if (mode == 3) 0 else 3) }) {
                    Icon(Icons.Filled.GraphicEq, contentDescription = "EQ", tint = if (mode == 3) spec.accent else spec.textSecondary)
                }
                IconButton(onClick = { MusicPlayer.previous() }) {
                    Icon(Icons.Filled.SkipPrevious, contentDescription = "Previous", tint = spec.textPrimary, modifier = Modifier.size(30.dp))
                }
                Box(Modifier.size(72.dp).clip(CircleShape).background(Color.White).clickable { MusicPlayer.togglePlay() }, contentAlignment = Alignment.Center) {
                    Icon(if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow, contentDescription = "Play", tint = Color(0xFF1A1A1A), modifier = Modifier.size(34.dp))
                }
                IconButton(onClick = { MusicPlayer.next() }) {
                    Icon(Icons.Filled.SkipNext, contentDescription = "Next", tint = spec.textPrimary, modifier = Modifier.size(30.dp))
                }
                IconButton(onClick = { MusicStore.toggleLike(song) }) {
                    Icon(if (liked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder, contentDescription = "Like", tint = if (liked) spec.accent else spec.textSecondary)
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                IconButton(onClick = { MusicPlayer.toggleShuffle() }) { Icon(Icons.Filled.Shuffle, contentDescription = "Shuffle", tint = if (shuffle) spec.accent else spec.textSecondary, modifier = Modifier.size(20.dp)) }
                IconButton(onClick = { onModeChange(if (mode == 1) 0 else 1) }) { Icon(Icons.Filled.QueueMusic, contentDescription = "Queue", tint = if (mode == 1) spec.accent else spec.textSecondary, modifier = Modifier.size(20.dp)) }
                IconButton(onClick = { onModeChange(if (mode == 2) 0 else 2) }) { Icon(Icons.Filled.Notes, contentDescription = "Lyrics", tint = if (mode == 2) spec.accent else spec.textSecondary, modifier = Modifier.size(20.dp)) }
                IconButton(onClick = { MusicPlayer.cycleRepeat() }) { Icon(if (repeat == Player.REPEAT_MODE_ONE) Icons.Filled.RepeatOne else Icons.Filled.Repeat, contentDescription = "Repeat", tint = if (repeat != Player.REPEAT_MODE_OFF) spec.accent else spec.textSecondary, modifier = Modifier.size(20.dp)) }
            }
        }
    }
}

// ── 2. CLICKWHEEL POD (Reference Image 2): Matte graphite iPod click-wheel deck ──
@UnstableApi
@Composable
private fun ClickwheelPodPlayer(
    spec: MusicThemeSpec,
    song: MSong,
    playing: Boolean,
    shuffle: Boolean,
    repeat: Int,
    liked: Boolean,
    pos: Long,
    dur: Long,
    frac: Float,
    mode: Int,
    onModeChange: (Int) -> Unit,
    dlState: Int,
    onDownload: () -> Unit,
    onSeek: (Float) -> Unit,
    onClose: () -> Unit,
    secondaryContent: @Composable () -> Unit,
) {
    Column(
        Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(spec.bgTop, spec.bgBottom))).padding(horizontal = 24.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) { Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Close", tint = spec.textSecondary) }
            Text(song.artist.uppercase(), color = spec.textSecondary, fontSize = 11.sp, letterSpacing = 1.6.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            IconButton(onClick = { onModeChange(if (mode == 1) 0 else 1) }) { Icon(Icons.Filled.QueueMusic, contentDescription = "Queue", tint = if (mode == 1) Color.White else spec.textSecondary) }
        }
        Box(
            Modifier.fillMaxWidth().aspectRatio(1.1f)
                .clip(RoundedCornerShape(24.dp))
                .background(Color(0xFF151517))
                .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(24.dp))
                .padding(if (mode == 0) 0.dp else 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (mode == 0) MusicCover(song.thumb, Modifier.fillMaxSize(), RoundedCornerShape(24.dp), 800)
            else secondaryContent()
        }
        Spacer(Modifier.height(16.dp))
        Text(song.title, color = spec.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(song.artist, color = spec.textSecondary, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(8.dp))
        Slider(
            value = frac,
            onValueChange = onSeek,
            colors = SliderDefaults.colors(thumbColor = Color(0xFFB4B6BA), activeTrackColor = Color(0xFFD5D7DC), inactiveTrackColor = Color(0xFF39393E)),
            modifier = Modifier.fillMaxWidth(),
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(fmtMusicMs(pos), color = spec.textSecondary, fontSize = 11.sp)
            Text(fmtMusicRemain(pos, dur), color = spec.textSecondary, fontSize = 11.sp)
        }
        Spacer(Modifier.weight(1f))
        // Iconic circular tactile click-wheel
        Box(
            Modifier.size(226.dp).clip(CircleShape)
                .background(Brush.radialGradient(listOf(Color(0xFF28282B), Color(0xFF1B1B1D))))
                .border(1.5.dp, Color.White.copy(alpha = 0.12f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            IconButton(onClick = { MusicPlayer.toggleShuffle() }, modifier = Modifier.align(Alignment.TopCenter).padding(top = 12.dp)) {
                Icon(Icons.Filled.Shuffle, contentDescription = "Shuffle", tint = if (shuffle) Color.White else spec.textSecondary)
            }
            IconButton(onClick = { MusicPlayer.previous() }, modifier = Modifier.align(Alignment.CenterStart).padding(start = 12.dp)) {
                Icon(Icons.Filled.SkipPrevious, contentDescription = "Previous", tint = Color.White, modifier = Modifier.size(26.dp))
            }
            IconButton(onClick = { MusicPlayer.next() }, modifier = Modifier.align(Alignment.CenterEnd).padding(end = 12.dp)) {
                Icon(Icons.Filled.SkipNext, contentDescription = "Next", tint = Color.White, modifier = Modifier.size(26.dp))
            }
            IconButton(onClick = { MusicPlayer.togglePlay() }, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp)) {
                Icon(if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow, contentDescription = "Play", tint = Color.White, modifier = Modifier.size(28.dp))
            }
            // Concave center select/like button
            Box(
                Modifier.size(82.dp).clip(CircleShape)
                    .background(Color(0xFF161618))
                    .border(1.dp, Color.White.copy(alpha = 0.08f), CircleShape)
                    .clickable { MusicStore.toggleLike(song) },
                contentAlignment = Alignment.Center,
            ) {
                Icon(if (liked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder, contentDescription = "Like", tint = if (liked) Color.White else spec.textSecondary.copy(alpha = 0.6f), modifier = Modifier.size(24.dp))
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            Icon(Icons.Filled.Notes, contentDescription = "Lyrics", tint = if (mode == 2) Color.White else spec.textSecondary, modifier = Modifier.size(19.dp).clickable { onModeChange(if (mode == 2) 0 else 2) })
            Icon(Icons.Filled.GraphicEq, contentDescription = "EQ", tint = if (mode == 3) Color.White else spec.textSecondary, modifier = Modifier.size(19.dp).clickable { onModeChange(if (mode == 3) 0 else 3) })
            Icon(if (dlState == 2) Icons.Filled.Check else Icons.Filled.Download, contentDescription = "Download", tint = spec.textSecondary, modifier = Modifier.size(19.dp).clickable(onClick = onDownload))
            Icon(if (repeat == Player.REPEAT_MODE_ONE) Icons.Filled.RepeatOne else Icons.Filled.Repeat, contentDescription = "Repeat", tint = if (repeat != Player.REPEAT_MODE_OFF) Color.White else spec.textSecondary, modifier = Modifier.size(19.dp).clickable { MusicPlayer.cycleRepeat() })
        }
    }
}

// ── 3. SCULPTED SHEET (Reference Image 3): Massive rounded-bottom artwork + dark dock + Lyrics bar ──
@UnstableApi
@Composable
private fun SculptedSheetPlayer(
    spec: MusicThemeSpec,
    song: MSong,
    playing: Boolean,
    buffering: Boolean,
    shuffle: Boolean,
    repeat: Int,
    liked: Boolean,
    pos: Long,
    dur: Long,
    frac: Float,
    sourceLabel: String,
    mode: Int,
    showQualityHint: Boolean,
    onModeChange: (Int) -> Unit,
    onShowQuality: () -> Unit,
    onSeek: (Float) -> Unit,
    onClose: () -> Unit,
    secondaryContent: @Composable () -> Unit,
) {
    Column(Modifier.fillMaxSize().background(Color.Black).padding(horizontal = 8.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            Modifier.weight(1f).fillMaxWidth()
                .clip(RoundedCornerShape(bottomStart = 34.dp, bottomEnd = 34.dp, topStart = 24.dp, topEnd = 24.dp))
                .background(Color(0xFF1A0F0B)),
        ) {
            if (mode == 0) MusicCover(song.thumb, Modifier.fillMaxSize(), RoundedCornerShape(0.dp), 1000)
            else Box(Modifier.fillMaxSize().background(Color(0xFF121215)).padding(top = 56.dp, start = 16.dp, end = 16.dp, bottom = 12.dp)) { secondaryContent() }
            Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Box(Modifier.size(40.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.42f)).clickable(onClick = onClose), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Close", tint = Color.White)
                }
                Box(Modifier.size(40.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.42f)).clickable { onModeChange(if (mode == 3) 0 else 3) }, contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.GraphicEq, contentDescription = "EQ", tint = if (mode == 3) spec.accent else Color.White, modifier = Modifier.size(19.dp))
                }
            }
        }
        // Sculpted dark control dock
        Column(
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(Color(0xFF141417))
                .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(28.dp))
                .padding(horizontal = 18.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.size(34.dp))
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(song.title, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        if (showQualityHint && sourceLabel.isNotBlank()) "${song.artist} · $sourceLabel" else song.artist,
                        color = spec.textSecondary,
                        fontSize = 12.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.clickable(enabled = showQualityHint, onClick = onShowQuality),
                    )
                }
                IconButton(onClick = { onModeChange(if (mode == 1) 0 else 1) }, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Filled.QueueMusic, contentDescription = "Queue", tint = if (mode == 1) spec.accent else Color.White, modifier = Modifier.size(20.dp))
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(fmtMusicMs(pos), color = spec.textSecondary, fontSize = 11.sp)
                Text(if (buffering) "…" else fmtMusicMs(dur), color = spec.textSecondary, fontSize = 11.sp)
            }
            Slider(
                value = frac,
                onValueChange = onSeek,
                colors = SliderDefaults.colors(thumbColor = spec.accent, activeTrackColor = spec.accent, inactiveTrackColor = Color.White.copy(alpha = 0.16f)),
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { MusicPlayer.toggleShuffle() }) { Icon(Icons.Filled.Shuffle, contentDescription = "Shuffle", tint = if (shuffle) spec.accent else Color.White) }
                Box(Modifier.size(46.dp).clip(CircleShape).background(Color(0xFF232328)).clickable { MusicPlayer.previous() }, contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.SkipPrevious, contentDescription = "Previous", tint = Color.White)
                }
                Box(Modifier.width(74.dp).height(50.dp).clip(RoundedCornerShape(50)).background(Color(0xFF2B2B31)).clickable { MusicPlayer.togglePlay() }, contentAlignment = Alignment.Center) {
                    Icon(if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow, contentDescription = "Play", tint = Color.White, modifier = Modifier.size(28.dp))
                }
                Box(Modifier.size(46.dp).clip(CircleShape).background(Color(0xFF232328)).clickable { MusicPlayer.next() }, contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.SkipNext, contentDescription = "Next", tint = Color.White)
                }
                IconButton(onClick = { MusicStore.toggleLike(song) }) { Icon(if (liked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder, contentDescription = "Like", tint = if (liked) spec.accent else Color.White) }
            }
        }
        // Bottom Lyrics pull-up bar
        Row(
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFF141417))
                .clickable { onModeChange(if (mode == 2) 0 else 2) }
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(if (mode == 2) "Hide Lyrics" else "Lyrics", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Icon(Icons.Filled.OpenInFull, contentDescription = "Lyrics", tint = spec.textSecondary, modifier = Modifier.size(18.dp))
        }
    }
}

// ── 4. ARCH GALLERY: Warm sepia gallery inverted U-arch (uncropped poster) + curved arc seekbar ──
@UnstableApi
@Composable
private fun ArchGalleryPlayer(
    spec: MusicThemeSpec,
    song: MSong,
    playing: Boolean,
    shuffle: Boolean,
    repeat: Int,
    liked: Boolean,
    pos: Long,
    dur: Long,
    frac: Float,
    mode: Int,
    onModeChange: (Int) -> Unit,
    onSeek: (Float) -> Unit,
    onClose: () -> Unit,
    secondaryContent: @Composable () -> Unit,
) {
    val archShape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStartPercent = 50, bottomEndPercent = 50)
    Column(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(spec.bgTop, spec.bgBottom))),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Clean header bar above the arch so top buttons never crowd or clip the poster
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onClose) {
                Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Close", tint = spec.textPrimary)
            }
            Text(
                "NOW PLAYING",
                color = spec.textSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.8.sp,
            )
            IconButton(onClick = { onModeChange(if (mode == 1) 0 else 1) }) {
                Icon(
                    Icons.Filled.QueueMusic,
                    contentDescription = "Queue",
                    tint = if (mode == 1) spec.accent else spec.textPrimary,
                )
            }
        }
        Box(Modifier.weight(1.28f).fillMaxWidth()) {
            // Wide inverted U-arch with blurred sepia halo + crisp uncropped foreground artwork
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 24.dp)
                    .fillMaxWidth()
                    .fillMaxHeight(0.87f),
                contentAlignment = Alignment.Center,
            ) {
                if (mode == 0) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .clip(archShape)
                            .background(Color(0xFF2B1E14))
                            .border(1.dp, spec.border, archShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (song.thumb.isNotBlank()) {
                            AsyncImage(
                                model = MusicApi.hq(song.thumb, 400),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize().blur(28.dp),
                            )
                            Box(
                                Modifier.fillMaxSize().background(
                                    Brush.verticalGradient(
                                        0f to Color(0xFF26180E).copy(alpha = 0.34f),
                                        1f to Color(0xFF1F130B).copy(alpha = 0.58f),
                                    ),
                                ),
                            )
                            AsyncImage(
                                model = MusicApi.hq(song.thumb, 900),
                                contentDescription = song.title,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 14.dp, vertical = 22.dp),
                            )
                        } else {
                            Icon(
                                Icons.Filled.MusicNote,
                                contentDescription = null,
                                tint = spec.surface.copy(alpha = 0.6f),
                                modifier = Modifier.size(64.dp),
                            )
                        }
                    }
                } else {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .clip(archShape)
                            .background(Color(0xFF231810))
                            .border(1.dp, spec.border, archShape)
                            .padding(16.dp),
                    ) { secondaryContent() }
                }
            }
            // Curved semi-circular U seekbar hugging the bottom of the sepia arch
            Canvas(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(86.dp)
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures { change, _ ->
                            change.consume()
                            val pad = size.width * 0.08f
                            val span = (size.width * 0.84f).coerceAtLeast(1f)
                            onSeek(((change.position.x - pad) / span).coerceIn(0f, 1f))
                        }
                    },
            ) {
                val stroke = 3.2.dp.toPx()
                val arcW = size.width * 0.84f
                val arcH = size.height * 1.48f
                val left = (size.width - arcW) / 2f
                val top = -arcH * 0.52f
                drawArc(Color(0xFFCBB695), 160f, -140f, false, Offset(left, top), Size(arcW, arcH), style = Stroke(stroke, cap = StrokeCap.Round))
                val sweep = (-140f * frac).coerceIn(-140f, 0f)
                drawArc(spec.accent, 160f, sweep, false, Offset(left, top), Size(arcW, arcH), style = Stroke(stroke, cap = StrokeCap.Round))
                val rad = ((160f + sweep) * PI / 180.0).toFloat()
                val kx = left + arcW / 2f + cos(rad) * (arcW / 2f)
                val ky = top + arcH / 2f + sin(rad) * (arcH / 2f)
                drawCircle(spec.surface, radius = 6.5.dp.toPx(), center = Offset(kx, ky))
                drawCircle(spec.accent, radius = 6.5.dp.toPx(), center = Offset(kx, ky), style = Stroke(2.5.dp.toPx()))
            }
        }
        Spacer(Modifier.height(2.dp))
        Text(fmtMusicMs(pos), color = spec.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        // Title & artist sit cleanly on the warm sepia canvas, never covering faces or poster text
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                song.title,
                color = spec.textPrimary,
                fontWeight = FontWeight.Black,
                fontSize = 21.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
            Text(
                song.artist,
                color = spec.textSecondary,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
        Spacer(Modifier.height(14.dp))
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = { MusicPlayer.toggleShuffle() }) {
                Icon(Icons.Filled.Shuffle, contentDescription = "Shuffle", tint = if (shuffle) spec.accent else spec.textSecondary)
            }
            Row(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(spec.surface)
                    .border(1.dp, spec.border, RoundedCornerShape(50))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                IconButton(onClick = { MusicPlayer.previous() }) {
                    Icon(Icons.Filled.SkipPrevious, contentDescription = "Previous", tint = spec.textPrimary)
                }
                Box(
                    Modifier.size(64.dp).clip(CircleShape).background(spec.textPrimary).clickable { MusicPlayer.togglePlay() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow, contentDescription = "Play", tint = spec.surface, modifier = Modifier.size(30.dp))
                }
                IconButton(onClick = { MusicPlayer.next() }) {
                    Icon(Icons.Filled.SkipNext, contentDescription = "Next", tint = spec.textPrimary)
                }
            }
            IconButton(onClick = { onModeChange(if (mode == 2) 0 else 2) }) {
                Icon(Icons.Filled.Notes, contentDescription = "Lyrics", tint = if (mode == 2) spec.accent else spec.textSecondary)
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

// ── 5. LYRIC HALO (Reference Image 5): Ambient halo + circular cover + inline 3-line lyrics + lime play button ──
@UnstableApi
@Composable
private fun LyricHaloPlayer(
    spec: MusicThemeSpec,
    song: MSong,
    playing: Boolean,
    buffering: Boolean,
    shuffle: Boolean,
    repeat: Int,
    liked: Boolean,
    pos: Long,
    dur: Long,
    frac: Float,
    mode: Int,
    lyrics: MLyrics?,
    onModeChange: (Int) -> Unit,
    onSeek: (Float) -> Unit,
    onClose: () -> Unit,
    secondaryContent: @Composable () -> Unit,
) {
    Box(Modifier.fillMaxSize().background(spec.bgBottom)) {
        if (song.thumb.isNotBlank()) {
            AsyncImage(
                model = MusicApi.hq(song.thumb, 200),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().fillMaxHeight(0.55f).blur(64.dp),
            )
        }
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Color.Black.copy(alpha = 0.25f), 0.5f to spec.bgBottom, 1f to spec.bgBottom)))
        Column(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(40.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.14f)).clickable(onClick = onClose), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Close", tint = Color.White)
                }
                Text("Now Playing", color = Color.White, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                Box(Modifier.size(40.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.14f)).clickable { MusicStore.toggleLike(song) }, contentAlignment = Alignment.Center) {
                    Icon(if (liked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder, contentDescription = "Like", tint = if (liked) spec.accent else Color.White, modifier = Modifier.size(19.dp))
                }
            }
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                if (mode != 0) {
                    secondaryContent()
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        MusicCover(song.thumb, Modifier.size(214.dp), CircleShape, 800)
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(song.title, color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                            Text(song.artist, color = spec.textSecondary, fontSize = 13.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        // Inline 3-line lyric preview right on the player stage!
                        val synced = lyrics?.synced.orEmpty()
                        val idx = if (synced.isEmpty()) -1 else synced.indexOfLast { it.ms <= pos }.coerceAtLeast(0)
                        Column(
                            Modifier.fillMaxWidth().clickable { onModeChange(2) }.padding(horizontal = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            if (synced.isNotEmpty()) {
                                synced.getOrNull(idx - 1)?.let { Text(it.text, color = Color.White.copy(alpha = 0.35f), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center) }
                                synced.getOrNull(idx)?.let { Text(it.text, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center) }
                                synced.getOrNull(idx + 1)?.let { Text(it.text, color = Color.White.copy(alpha = 0.35f), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center) }
                            } else {
                                Text("Tap for synced lyrics", color = Color.White.copy(alpha = 0.42f), fontSize = 12.5.sp)
                            }
                        }
                    }
                }
            }
            Slider(
                value = frac,
                onValueChange = onSeek,
                colors = SliderDefaults.colors(thumbColor = spec.accent, activeTrackColor = spec.accent, inactiveTrackColor = Color.White.copy(alpha = 0.2f)),
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(fmtMusicMs(pos), color = spec.textSecondary, fontSize = 11.sp)
                Text(if (buffering) "…" else fmtMusicRemain(pos, dur), color = spec.textSecondary, fontSize = 11.sp)
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { MusicPlayer.toggleShuffle() }) { Icon(Icons.Filled.Shuffle, contentDescription = "Shuffle", tint = if (shuffle) spec.accent else Color.White) }
                Box(Modifier.size(48.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.1f)).clickable { MusicPlayer.previous() }, contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.SkipPrevious, contentDescription = "Prev", tint = Color.White)
                }
                Box(Modifier.size(72.dp).clip(CircleShape).background(spec.accent).clickable { MusicPlayer.togglePlay() }, contentAlignment = Alignment.Center) {
                    Icon(if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow, contentDescription = "Play", tint = spec.onAccent, modifier = Modifier.size(34.dp))
                }
                Box(Modifier.size(48.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.1f)).clickable { MusicPlayer.next() }, contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.SkipNext, contentDescription = "Next", tint = Color.White)
                }
                IconButton(onClick = { onModeChange(if (mode == 1) 0 else 1) }) { Icon(Icons.Filled.QueueMusic, contentDescription = "Queue", tint = if (mode == 1) spec.accent else Color.White) }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

// ── 6. VINYL TURNTABLE: Spinning black grooved vinyl record with center artwork label ──
@UnstableApi
@Composable
private fun VinylTurntablePlayer(
    spec: MusicThemeSpec,
    song: MSong,
    playing: Boolean,
    shuffle: Boolean,
    repeat: Int,
    liked: Boolean,
    pos: Long,
    dur: Long,
    frac: Float,
    mode: Int,
    onModeChange: (Int) -> Unit,
    onSeek: (Float) -> Unit,
    onClose: () -> Unit,
    secondaryContent: @Composable () -> Unit,
) {
    val inf = rememberInfiniteTransition(label = "vinyl")
    val angle by inf.animateFloat(0f, 360f, infiniteRepeatable(tween(7000, easing = LinearEasing), RepeatMode.Restart), label = "vinyl-deg")
    Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(spec.bgTop, spec.bgBottom))).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) { Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Close", tint = spec.textPrimary) }
            Text("TURNTABLE · 33 RPM", fontSize = 11.sp, letterSpacing = 1.6.sp, fontWeight = FontWeight.Black, color = spec.accent, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
            IconButton(onClick = { onModeChange(if (mode == 2) 0 else 2) }) { Icon(Icons.Filled.Notes, contentDescription = "Lyrics", tint = if (mode == 2) spec.accent else spec.textSecondary) }
        }
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            if (mode != 0) secondaryContent()
            else {
                Box(Modifier.size(276.dp).rotate(if (playing) angle else 0f), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.fillMaxSize()) {
                        drawCircle(Color(0xFF0A0A0C))
                        for (i in 1..6) {
                            drawCircle(Color.White.copy(alpha = 0.06f), radius = size.minDimension * (0.28f + i * 0.036f), style = Stroke(1.2f))
                        }
                    }
                    MusicCover(song.thumb, Modifier.size(124.dp), CircleShape, 500)
                    Box(Modifier.size(18.dp).clip(CircleShape).background(spec.bgBottom).border(2.dp, spec.accent, CircleShape))
                }
            }
        }
        Text(song.title, color = spec.textPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(song.artist, color = spec.textSecondary, fontSize = 13.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Slider(value = frac, onValueChange = onSeek, colors = SliderDefaults.colors(thumbColor = spec.accent, activeTrackColor = spec.accent, inactiveTrackColor = spec.accent.copy(alpha = 0.2f)))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(fmtMusicMs(pos), color = spec.textSecondary, fontSize = 11.sp)
            Text(fmtMusicMs(dur), color = spec.textSecondary, fontSize = 11.sp)
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { MusicPlayer.toggleShuffle() }) { Icon(Icons.Filled.Shuffle, contentDescription = "Shuffle", tint = if (shuffle) spec.accent else spec.textSecondary) }
            IconButton(onClick = { MusicPlayer.previous() }) { Icon(Icons.Filled.SkipPrevious, contentDescription = "Prev", tint = spec.textPrimary, modifier = Modifier.size(30.dp)) }
            Box(Modifier.size(74.dp).clip(CircleShape).background(spec.accent).clickable { MusicPlayer.togglePlay() }, contentAlignment = Alignment.Center) {
                Icon(if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow, contentDescription = "Play", tint = spec.onAccent, modifier = Modifier.size(36.dp))
            }
            IconButton(onClick = { MusicPlayer.next() }) { Icon(Icons.Filled.SkipNext, contentDescription = "Next", tint = spec.textPrimary, modifier = Modifier.size(30.dp)) }
            IconButton(onClick = { MusicStore.toggleLike(song) }) { Icon(if (liked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder, contentDescription = "Like", tint = if (liked) spec.accent else spec.textSecondary) }
        }
    }
}

// ── 7. CASSETTE TAPE: Walkman dual-reel deck with monospace LED counters ──
@UnstableApi
@Composable
private fun CassetteTapePlayer(
    spec: MusicThemeSpec,
    song: MSong,
    playing: Boolean,
    shuffle: Boolean,
    repeat: Int,
    liked: Boolean,
    pos: Long,
    dur: Long,
    frac: Float,
    sourceLabel: String,
    mode: Int,
    onModeChange: (Int) -> Unit,
    onShowQuality: () -> Unit,
    onSeek: (Float) -> Unit,
    onClose: () -> Unit,
    secondaryContent: @Composable () -> Unit,
) {
    val inf = rememberInfiniteTransition(label = "reel")
    val spin by inf.animateFloat(0f, 360f, infiniteRepeatable(tween(4500, easing = LinearEasing), RepeatMode.Restart), label = "reel-deg")
    Column(Modifier.fillMaxSize().background(spec.bgBottom).padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(Modifier.fillMaxWidth().border(1.dp, spec.border).padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) { Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Close", tint = spec.accent) }
            Text("DECK A // ${if (playing) "PLAY" else "STOP"}", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = spec.accent, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
            Text(fmtMusicMs(pos), fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = spec.textPrimary, modifier = Modifier.padding(end = 10.dp))
        }
        // Dual reel cassette shell
        Box(Modifier.weight(1f).fillMaxWidth().border(1.5.dp, spec.border, RoundedCornerShape(6.dp)).background(spec.surface).padding(16.dp), contentAlignment = Alignment.Center) {
            if (mode != 0) secondaryContent()
            else Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween, horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.fillMaxWidth().border(1.dp, spec.accent.copy(alpha = 0.5f)).background(spec.surfaceAlt).padding(10.dp)) {
                    Column {
                        Text(song.title.uppercase(), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black, fontSize = 16.sp, color = spec.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(song.artist.uppercase(), fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = spec.accent, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                    ReelGear(playing, spin, spec.accent)
                    MusicCover(song.thumb, Modifier.size(92.dp), RoundedCornerShape(4.dp), 400)
                    ReelGear(playing, spin, spec.accent)
                }
                Text((sourceLabel.ifBlank { "HIKARI TAPE" }).uppercase(), fontFamily = FontFamily.Monospace, fontSize = 10.sp, color = spec.textSecondary, modifier = Modifier.clickable(onClick = onShowQuality))
            }
        }
        Slider(value = frac, onValueChange = onSeek, colors = SliderDefaults.colors(thumbColor = spec.accent, activeTrackColor = spec.accent, inactiveTrackColor = spec.surfaceAlt))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TapeKey("<<", Modifier.weight(1f), false, spec) { MusicPlayer.previous() }
            TapeKey(if (playing) "PAUSE" else "PLAY", Modifier.weight(1.6f), true, spec) { MusicPlayer.togglePlay() }
            TapeKey(">>", Modifier.weight(1f), false, spec) { MusicPlayer.next() }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            TapeKey("SHF", Modifier.weight(1f), shuffle, spec) { MusicPlayer.toggleShuffle() }
            TapeKey("QUE", Modifier.weight(1f), mode == 1, spec) { onModeChange(if (mode == 1) 0 else 1) }
            TapeKey("LYR", Modifier.weight(1f), mode == 2, spec) { onModeChange(if (mode == 2) 0 else 2) }
            TapeKey("EQ", Modifier.weight(1f), mode == 3, spec) { onModeChange(if (mode == 3) 0 else 3) }
            TapeKey(if (liked) "♥" else "♡", Modifier.weight(1f), liked, spec) { MusicStore.toggleLike(song) }
        }
    }
}

@Composable
private fun ReelGear(playing: Boolean, angle: Float, accent: Color) {
    Box(
        Modifier.size(56.dp).rotate(if (playing) angle else 0f).clip(CircleShape)
            .background(Color(0xFF0E1116)).border(2.dp, accent.copy(alpha = 0.65f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(16.dp).clip(CircleShape).background(accent.copy(alpha = 0.35f)).border(1.dp, accent, CircleShape))
    }
}

@Composable
private fun TapeKey(label: String, modifier: Modifier, active: Boolean, spec: MusicThemeSpec, onClick: () -> Unit) {
    Box(
        modifier.height(48.dp).clip(RoundedCornerShape(4.dp))
            .background(if (active) spec.accent else spec.surfaceAlt)
            .border(1.dp, spec.border, RoundedCornerShape(4.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = if (active) spec.onAccent else spec.textPrimary)
    }
}

// ── 8. SPLIT STUDIO: Side-by-side artwork + metadata header + wide control deck ──
@UnstableApi
@Composable
private fun SplitDeckPlayer(
    spec: MusicThemeSpec,
    song: MSong,
    playing: Boolean,
    shuffle: Boolean,
    repeat: Int,
    liked: Boolean,
    pos: Long,
    dur: Long,
    frac: Float,
    sourceLabel: String,
    mode: Int,
    showQualityHint: Boolean,
    onModeChange: (Int) -> Unit,
    dlState: Int,
    onDownload: () -> Unit,
    onShowQuality: () -> Unit,
    onSeek: (Float) -> Unit,
    onClose: () -> Unit,
    secondaryContent: @Composable () -> Unit,
) {
    Column(Modifier.fillMaxSize().background(spec.bgBottom).padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) { Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Close", tint = spec.textPrimary) }
            Text("STUDIO DECK", fontSize = 10.sp, letterSpacing = 1.8.sp, fontWeight = FontWeight.Black, color = spec.accent, modifier = Modifier.weight(1f))
            IconButton(onClick = onDownload) { Icon(if (dlState == 2) Icons.Filled.Check else Icons.Filled.Download, contentDescription = "Download", tint = spec.textPrimary) }
        }
        // Split top pane: square art left + metadata & quick pills right
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            MusicCover(song.thumb, Modifier.size(132.dp), RoundedCornerShape(18.dp), 600)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(song.title, color = spec.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.Black, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(song.artist, color = spec.textSecondary, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (showQualityHint && sourceLabel.isNotBlank()) {
                    Text(sourceLabel, color = spec.accent, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable(onClick = onShowQuality))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.size(36.dp).clip(CircleShape).background(if (liked) spec.accent else spec.surfaceAlt).clickable { MusicStore.toggleLike(song) }, contentAlignment = Alignment.Center) {
                        Icon(if (liked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder, contentDescription = "Like", tint = if (liked) spec.onAccent else spec.textPrimary, modifier = Modifier.size(17.dp))
                    }
                    Box(Modifier.size(36.dp).clip(CircleShape).background(spec.surfaceAlt).clickable { MusicPlayer.toggleShuffle() }, contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.Shuffle, contentDescription = "Shuffle", tint = if (shuffle) spec.accent else spec.textPrimary, modifier = Modifier.size(17.dp))
                    }
                }
            }
        }
        // Mode tabs for lower split stage
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(spec.surface).padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf(1 to "Queue", 2 to "Lyrics", 3 to "EQ").forEach { (m, label) ->
                val active = (if (mode == 0) 2 else mode) == m
                Box(Modifier.weight(1f).clip(RoundedCornerShape(9.dp)).background(if (active) spec.accent else Color.Transparent).clickable { onModeChange(m) }.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                    Text(label, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = if (active) spec.onAccent else spec.textSecondary)
                }
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(spec.surface).padding(12.dp)) {
            secondaryContent()
        }
        Slider(value = frac, onValueChange = onSeek, colors = SliderDefaults.colors(thumbColor = spec.accent, activeTrackColor = spec.accent, inactiveTrackColor = spec.surfaceAlt))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(fmtMusicMs(pos), color = spec.textSecondary, fontSize = 11.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { MusicPlayer.previous() }) { Icon(Icons.Filled.SkipPrevious, contentDescription = "Prev", tint = spec.textPrimary) }
                Box(Modifier.size(56.dp).clip(CircleShape).background(spec.accent).clickable { MusicPlayer.togglePlay() }, contentAlignment = Alignment.Center) {
                    Icon(if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow, contentDescription = "Play", tint = spec.onAccent, modifier = Modifier.size(28.dp))
                }
                IconButton(onClick = { MusicPlayer.next() }) { Icon(Icons.Filled.SkipNext, contentDescription = "Next", tint = spec.textPrimary) }
            }
            Text(fmtMusicMs(dur), color = spec.textSecondary, fontSize = 11.sp)
        }
    }
}

// ── 9. AMOLED MONO: Pure #000000 pitch-black minimal focus player ──
@UnstableApi
@Composable
private fun OledMonoPlayer(
    spec: MusicThemeSpec,
    song: MSong,
    playing: Boolean,
    shuffle: Boolean,
    repeat: Int,
    liked: Boolean,
    pos: Long,
    dur: Long,
    frac: Float,
    mode: Int,
    onModeChange: (Int) -> Unit,
    onSeek: (Float) -> Unit,
    onClose: () -> Unit,
    secondaryContent: @Composable () -> Unit,
) {
    Column(Modifier.fillMaxSize().background(Color.Black).padding(horizontal = 24.dp, vertical = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            IconButton(onClick = onClose) { Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Close", tint = Color.White) }
            IconButton(onClick = { MusicStore.toggleLike(song) }) { Icon(if (liked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder, contentDescription = "Like", tint = Color.White) }
        }
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            if (mode != 0) secondaryContent()
            else MusicCover(song.thumb, Modifier.fillMaxWidth().aspectRatio(1f), RoundedCornerShape(2.dp), 900)
        }
        Column(Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
            Text(song.title, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(song.artist, color = Color(0xFF8A8A91), fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Box(Modifier.fillMaxWidth().height(2.dp).background(Color.White.copy(alpha = 0.2f)).pointerInput(Unit) {
            detectTapGestures { off -> onSeek((off.x / size.width).coerceIn(0f, 1f)) }
        }) {
            Box(Modifier.fillMaxWidth(frac).fillMaxHeight().background(Color.White))
        }
        Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(fmtMusicMs(pos), color = Color(0xFF8A8A91), fontSize = 11.sp)
            Text(fmtMusicMs(dur), color = Color(0xFF8A8A91), fontSize = 11.sp)
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 18.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { MusicPlayer.toggleShuffle() }) { Icon(Icons.Filled.Shuffle, contentDescription = "Shuffle", tint = if (shuffle) Color.White else Color(0xFF55555C)) }
            IconButton(onClick = { MusicPlayer.previous() }) { Icon(Icons.Filled.SkipPrevious, contentDescription = "Prev", tint = Color.White, modifier = Modifier.size(30.dp)) }
            IconButton(onClick = { MusicPlayer.togglePlay() }, modifier = Modifier.size(64.dp)) {
                Icon(if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow, contentDescription = "Play", tint = Color.White, modifier = Modifier.size(44.dp))
            }
            IconButton(onClick = { MusicPlayer.next() }) { Icon(Icons.Filled.SkipNext, contentDescription = "Next", tint = Color.White, modifier = Modifier.size(30.dp)) }
            IconButton(onClick = { onModeChange(if (mode == 2) 0 else 2) }) { Icon(Icons.Filled.Notes, contentDescription = "Lyrics", tint = if (mode == 2) Color.White else Color(0xFF55555C)) }
        }
    }
}
