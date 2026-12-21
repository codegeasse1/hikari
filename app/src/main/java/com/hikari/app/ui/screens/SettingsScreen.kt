package com.hikari.app.ui.screens
import com.hikari.app.tv.TvUi
import com.hikari.app.tv.TvMode
import androidx.compose.material.icons.filled.SettingsRemote
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Tv
import com.hikari.app.i18n.tr
import com.hikari.app.lock.AppLock
import com.hikari.app.ui.Biometrics
import com.hikari.app.i18n.I18n

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Panorama
import androidx.compose.material.icons.filled.SmartDisplay
import androidx.compose.material.icons.filled.SwitchAccount
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestorePage
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.SettingsBackupRestore
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Slideshow
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.ViewModule
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.ui.window.Dialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.hikari.app.BuildConfig
import com.hikari.app.HikariApp
import com.hikari.app.data.BackupManager
import com.hikari.app.data.MangaMetadataRepository
import com.hikari.app.data.ProviderType
import com.hikari.app.data.Ratings
import com.hikari.app.data.TmdbLang
import com.hikari.app.data.TrackerClient
import com.hikari.app.data.TrackerKind
import com.hikari.app.data.Userscript
import com.hikari.app.tracker.TrackerSync
import com.hikari.app.download.DownloadService
import com.hikari.app.download.DownloadStatus
import com.hikari.app.download.DownloadsRepository
import com.hikari.app.net.AdBlocker
import com.hikari.app.net.DnsProviders
import com.hikari.app.net.DohDns
import com.hikari.app.net.NetTuning
import com.hikari.app.net.Updater
import com.hikari.app.player.EnhancePreset
import com.hikari.app.player.CustomEnhancePreset
import com.hikari.app.player.FsrMode
import com.hikari.app.player.FsrStrength
import com.hikari.app.player.PlayerSkins
import com.hikari.app.player.DefaultPlayback
import com.hikari.app.ui.AppIconManager
import com.hikari.app.ui.AppIconVariants
import com.hikari.app.ui.AppFonts
import com.hikari.app.ui.AuraColors
import com.hikari.app.ui.LoadingEffects
import com.hikari.app.ui.LoadingStyles
import com.hikari.app.ui.PosterEffects
import com.hikari.app.ui.PosterTypes
import com.hikari.app.ui.components.ChoiceDialog
import com.hikari.app.ui.components.ChoiceItem
import com.hikari.app.ui.components.ChoiceRow
import com.hikari.app.ui.components.GlassCard
import com.hikari.app.web.WebPageShield
import com.hikari.app.ui.components.GlassShape
import com.hikari.app.ui.components.HeroStyles
import com.hikari.app.ui.components.MultiChoiceDialog
import com.hikari.app.ui.components.SettingsThemeTile
import com.hikari.app.ui.components.SettingsPageHeader
import com.hikari.app.data.Profiles
import com.hikari.app.ui.components.LocalHideHelp
import com.hikari.app.ui.components.TrackerLoginDialog
import com.hikari.app.ui.components.helpShown
import com.hikari.app.ui.LanguageManager
import com.hikari.app.ui.components.UpdateDialog
import com.hikari.app.ui.navigation.BottomTab
import com.hikari.app.ui.navigation.BottomTabs
import com.hikari.app.ui.navigation.LocalTaskbarInset
import com.hikari.app.ui.navigation.NavStyles
import com.hikari.app.ui.navigation.Routes
import com.hikari.app.ui.edgeLight
import com.hikari.app.ui.DISCORD_INVITE_URL
import com.hikari.app.ui.REDDIT_COMMUNITY_URL
import com.hikari.app.ui.openCommunity
import com.hikari.app.ui.openTelegram
import java.io.File
import com.hikari.app.ui.theme.HikariAccent
import com.hikari.app.ui.theme.HikariThemeMode
import com.hikari.app.ui.theme.inkOn
import com.hikari.app.ui.premium.PremiumActionPill
import com.hikari.app.ui.premium.PremiumBentoCard
import com.hikari.app.ui.premium.PremiumReveal
import com.hikari.app.ui.premium.PremiumSectionHeader
import com.hikari.app.ui.premium.isPremiumUi
import com.hikari.app.ui.premium.premiumStagger
import com.hikari.app.ui.premium.rememberPremiumPalette
import com.hikari.app.ui.components.GlassDialog
import com.hikari.app.ui.components.GlassSearchField
import com.hikari.app.web.UserscriptManager
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.hikari.app.tv.tvAdjust
import com.hikari.app.tv.tvToggle
import com.hikari.app.tv.tvTextFieldKeys
import com.hikari.app.tv.tvPress

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 72.dp),
        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.14f)
    )
}

private enum class SettingsFolder(
    /** Stable id. Also what a sub-folder names as its [parent]. */
    val key: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    /** Id of the folder this one lives inside, or null for a top-level folder. */
    val parent: String? = null,
    /** A folder that only makes sense on a phone/tablet, so it is not offered at
     *  all on a television: it configures something the television layout does
     *  not have (the taskbar, the launcher icon aliases — a TV launcher shows
     *  the banner instead). See com.hikari.app.tv.TvMode. */
    val phoneOnly: Boolean = false,
) {
    APPEARANCE(
        "appearance",
        "Appearance & Theme",
        "Language, theme, accent, icon & font",
        Icons.Filled.Palette,
    ),
    APP_LAYOUT(
        "layout",
        "App Layout",
        "UI scale, posters, ratings, taskbar & full screen",
        Icons.Filled.Dashboard,
    ),
    PERFORMANCE(
        "performance",
        "Performance",
        "Fix lag, stutter & battery drain",
        Icons.Filled.Speed,
    ),
    TV(
        "tv",
        "TV & Remote",
        "Television layout, screen edges & performance",
        Icons.Filled.Tv,
    ),
    // Dedicated top-level Studio Hub folder: master ON/OFF switch + real folder UI
    // containing ALL native & Studio customization options in one discoverable place.
    STUDIO_HUB(
        "studio_hub",
        "Studio Hub",
        "Master switch, all headers, banners, icons & looks",
        Icons.Filled.AutoAwesome,
    ),
    // An empty folder for now: a home for the app's personal customizations.
    CUSTOMIZE(
        "customize",
        "Customize",
        "Personalize the app",
        Icons.Filled.Tune,
    ),
    PLAYER(
        "player",
        "Player",
        "Controls, video enhancement & loading screen",
        Icons.Filled.PlayArrow,
    ),
    PLAYBACK_SERVERS(
        "servers",
        "Playback & Servers",
        "Where servers come from & when playback starts",
        Icons.Filled.SmartDisplay,
    ),
    NETWORK(
        "network",
        "Network and Internet",
        "DNS mode & slow connections",
        Icons.Filled.Public,
    ),
    SOURCES(
        "sources",
        "Sources & Extensions",
        "Installed extensions, userscripts & verification",
        Icons.Filled.Extension,
    ),
    CONTENT(
        "content",
        "Content & Filters",
        "Adult content & what the app shows you",
        Icons.Filled.Visibility,
    ),
    DOWNLOADS(
        "downloads",
        "Downloads",
        "Offline copies & parallel saves",
        Icons.Filled.Download,
    ),
    TRACKERS(
        "trackers",
        "Trackers",
        "Trakt, Simkl and watch-progress syncing",
        Icons.Filled.Sync,
    ),
    INTEGRATIONS(
        "integrations",
        "Integrations",
        "Custom metadata tweaks & more",
        Icons.Filled.ViewCarousel,
    ),
    INTEGRATIONS_TMDB(
        "integrations.tmdb",
        "TMDB Enrichment",
        "Artwork, metadata, episodes, credits & recommendations",
        Icons.Filled.Panorama,
        parent = "integrations",
    ),
    INTEGRATIONS_MDBLIST(
        "integrations.mdblist",
        "MDBList Ratings",
        "External IMDb, TMDB, Rotten Tomatoes & more",
        Icons.Filled.Star,
        parent = "integrations",
    ),
    INTEGRATIONS_ANIME(
        "integrations.anime",
        "Custom metadata tweaks",
        "AniList-first titles, episodes & next-airing",
        Icons.Filled.AutoAwesome,
        parent = "integrations",
    ),    // The user's own catalogs (Collections) live here rather than under
    CATALOG(
        "catalog",
        "Personal Catalog creator",
        "Your own collections, folders & catalogs",
        Icons.Filled.FolderOpen,
    ),
    PRIVACY(
        "privacy",
        "Privacy & Browsing",
        "Ad blocking, redirects & user agent",
        Icons.Filled.Shield,
    ),
    LOGS(
        "logs",
        "Logs & Diagnostics",
        "App logs & crash reports",
        Icons.Filled.BugReport,
    ),
    BACKUP(
        "backup",
        "Backup & Restore",
        "One file with your whole setup",
        Icons.Filled.SettingsBackupRestore,
    ),
    ABOUT(
        "about",
        "About & Updates",
        "Version, links & roadmap",
        Icons.Filled.Info,
    ),
    CLEAR_DATA(
        "clear-data",
        "Clear App data",
        "Delete everything Hikari has stored on this device",
        Icons.Filled.DeleteForever,
    ),

    // ---- Sub-folders (never listed on the index; see [parent]) ----

    APPEARANCE_COLORS(
        "appearance.colors",
        "Accent colour",
        "The app colour & the player's",
        Icons.Filled.ColorLens,
        parent = "appearance",
    ),
    APPEARANCE_FONT(
        "appearance.font",
        "App font",
        "The typeface used everywhere",
        Icons.Filled.TextFields,
        parent = "appearance",
    ),
    APPEARANCE_ICON(
        "appearance.icon",
        "App icon",
        "Your home-screen icon",
        Icons.Filled.Android,
        parent = "appearance",
    ),
    LAYOUT_POSTER(
        "layout.poster",
        "Poster styling",
        "Poster type, blur, corners, titles & score badges",
        Icons.Filled.Wallpaper,
        parent = "layout",
    ),
    LAYOUT_NAV(
        "layout.nav",
        "Taskbar & navigation",
        "Bar layout & which buttons stay",
        Icons.Filled.Tune,
        parent = "layout",
        // A television has no taskbar to configure — the app draws its
        // navigation rail there instead (see TvNavRail).
        phoneOnly = true,
    ),
    LAYOUT_EPISODES(
        "layout.episodes",
        "Episode UI & descriptions",
        "Episode layout, size & descriptions",
        Icons.Filled.Tv,
        parent = "layout",
    ),
}

/** A card on a folder page, spaced like every other card there. */
@Composable
private fun SettingsCard(
    top: Dp = 12.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val style = com.hikari.app.customization.HikariCustomStore.config.collectAsState().value.tvSettingsStyle
    val pure = com.hikari.app.customization.HikariCustomStore.config.collectAsState().value.pureBlackSurfaces
    val modifier = Modifier
        .fillMaxWidth()
        .padding(top = top)
    when (style) {
        com.hikari.app.customization.TvSettingsStyle.MINIMAL -> {
            Column(
                modifier = modifier
                    .background(if (pure) Color.Black else Color.Transparent)
                    .padding(horizontal = 4.dp, vertical = 4.dp),
            ) {
                content()
                HorizontalDivider(
                    modifier = Modifier.padding(top = 8.dp),
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                )
            }
        }
        com.hikari.app.customization.TvSettingsStyle.TOP_BAR -> {
            Column(
                modifier = modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (pure) Color.Black else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.32f))
                    .padding(start = 10.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)),
                )
                Spacer(Modifier.height(4.dp))
                content()
            }
        }
        com.hikari.app.customization.TvSettingsStyle.DEFAULT -> {
            if (isPremiumUi()) {
                com.hikari.app.ui.premium.PremiumBentoCard(modifier = modifier) {
                    content()
                }
            } else {
                GlassCard(modifier = modifier, content = content)
            }
        }
    }
}

private val openSettingsSections = mutableStateMapOf<String, Boolean>()

@Composable
private fun SettingsSection(
    id: String,
    icon: ImageVector,
    title: String,
    summary: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val expanded = openSettingsSections[id] == true
    val premium = isPremiumUi()
    // The chevron turns over as the card opens rather than snapping.
    val turn by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        label = "section-chevron",
    )
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable { openSettingsSections[id] = !expanded }
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (premium && expanded) {
                val pal = rememberPremiumPalette()
                Box(
                    Modifier
                        .width(3.dp)
                        .height(26.dp)
                        .clip(RoundedCornerShape(50))
                        .background(pal.accentBrush)
                )
                Spacer(Modifier.width(10.dp))
            }
            SettingsThemeTile(icon, id)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (premium) FontWeight.Bold else FontWeight.SemiBold,
                    color = if (premium && expanded) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurface,
                )
                if (!summary.isNullOrBlank() && helpShown()) {
                    Text(
                        summary,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Icon(
                Icons.Filled.ExpandMore,
                contentDescription = null,
                tint = if (premium && expanded) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.rotate(turn),
            )
        }
        if (premium) {
            PremiumReveal(visible = expanded) {
                Column(Modifier.fillMaxWidth()) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.14f),
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                    Spacer(Modifier.height(12.dp))
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                        content = content,
                    )
                }
            }
        } else {
            AnimatedVisibility(visible = expanded) {
                Column(Modifier.fillMaxWidth()) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.14f),
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                    Spacer(Modifier.height(12.dp))
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                        content = content,
                    )
                }
            }
        }
    }
}

/** One settings-search hit: where it lives and what opens it. */
private data class SettingsSearchEntry(
    val key: String,
    val title: String,
    val path: String,
    val folder: SettingsFolder,
    val sub: SettingsFolder? = null,
    val sectionId: String? = null,
    val keywords: String = "",
)

private fun settingsFolderByKey(key: String): SettingsFolder? =
    SettingsFolder.entries.firstOrNull { it.key == key }

/** Every setting worth finding, matched against title + path + keywords. */
private fun searchSettings(rawQuery: String): List<SettingsSearchEntry> {
    val tokens = rawQuery.trim().lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }
    if (tokens.isEmpty()) return emptyList()
    val folderKeywords = mapOf(
        "appearance" to "theme accent font language color icon",
        "layout" to "layout posters taskbar scale fullscreen ratings navigation",
        "performance" to "performance lag stutter battery speed",
        "tv" to "tv television remote overscan",
        "customize" to "customize personalize player ui buttons icon size colour color shape",
        "player" to "player video audio subtitles gestures loading enhance",
        "servers" to "playback servers play search extensions wait ask scope",
        "network" to "network dns slow internet",
        "sources" to "sources extensions repos userscripts verification",
        "content" to "content adult nsfw filter",
        "downloads" to "downloads offline save",
        "trackers" to "trackers sync library anilist mal kitsu simkl trakt",
        "integrations" to "integrations tmdb mdblist anime manga metadata ratings anilist simkl pornhwa manhwa",
        "catalog" to "catalog collections personal folders",
        "privacy" to "privacy ads block user agent webview",
        "logs" to "logs diagnostics crash report",
        "backup" to "backup restore transfer",
        "about" to "about version update roadmap",
        "clear-data" to "clear data delete reset",
        "integrations.tmdb" to "tmdb artwork metadata episodes credits",
        "integrations.mdblist" to "ratings imdb rotten tomatoes",
        "integrations.anime" to "custom tweaks anime anilist simkl episodes",
    )
    val out = ArrayList<SettingsSearchEntry>()
    for (f in SettingsFolder.entries) {
        val parent = f.parent?.let { pk -> SettingsFolder.entries.firstOrNull { it.key == pk } }
        out += SettingsSearchEntry(
            key = "folder-" + f.key,
            title = f.title,
            path = parent?.title ?: f.subtitle,
            folder = parent ?: f,
            sub = if (parent != null) f else null,
            keywords = (folderKeywords[f.key].orEmpty() + " " + f.key.replace(".", " ").replace("-", " ")),
        )
    }
    fun section(key: String, title: String, path: String, folderKey: String, subKey: String?, sectionId: String?, keywords: String) {
        val folder = settingsFolderByKey(folderKey) ?: return
        val sub = subKey?.let { settingsFolderByKey(it) }
        out += SettingsSearchEntry(key, title, path, folder, sub, sectionId, keywords)
    }
    section("sec-poster-cards", "Poster cards", "Customize", "customize", null, null, "poster cards shape portrait landscape size small default large bigger smaller card rows grid tv phone backdrop customize")
    section("sec-streaming-row", "Streaming services row", "Customize", "customize", null, null, "streaming services row home netflix disney apple hbo hide toggle customize")
    section("sec-player-style", "Player UI style", "Customize", "customize", null, null, "player ui style buttons icons size bigger colour color shape round square circle position move opacity customize")
    section("sec-server-screen-style", "Server screen style", "Customize", "customize", null, "customize.server_screen", "server screen style page list loading streams chips extension hero banner look classic new design customize")
    section("sec-webview-sniff", "WebView server sniffing", "Customize", "customize", null, null, "webview sniff server extract scrape fallback always background broken extension customize")
    section("sec-cs3-recommendations", "Recommendations source", "Customize", "customize", null, "customize.cs3_recommendations", "recommendations recommended related similar tmdb plugin provider extension cloudstream cs3 site own source detail page customize")
    section("sec-player-gestures", "Player gestures & decoder", "Customize", "customize", null, null, "player gestures decoder brightness volume swipe slide seek pinch zoom hardware software video")
    section("sec-default-playback", "Default quality & audio", "Player", "player", null, null, "default quality audio language voice dub hindi english 1080p 720p 480p resolution auto")
    val servers = "Playback & Servers"
    section("sec-play-start", "Playback start", servers, "servers", null, "player.start", "playback start play first server wait")
    section("sec-ask-where", "Ask where to play", servers, "servers", null, "player.start", "ask where play extension selected scope choice")
    section("sec-server-search", "Server search", servers, "servers", null, null, "server search all extensions nuvio stremio cloudstream hikari anymex aniyomi skystream sora vega choose")
    section("sec-tracker-servers", "Tracker servers", servers, "servers", null, null, "tracker servers search")
    section("sec-anime-meta", "Custom metadata tweaks", "Integrations", "integrations", "integrations.anime", null, "custom tweaks anime manga manhwa manhua pornhwa adult metadata anilist simkl episodes")
    section("sec-tmdb", "TMDB Enrichment", "Integrations", "integrations", "integrations.tmdb", "integrations.tmdb.main", "tmdb artwork metadata episodes credits")
    section("sec-tmdb-mod", "TMDB modules", "Integrations", "integrations", "integrations.tmdb", "integrations.tmdb.modules", "tmdb modules artwork")
    section("sec-mdb", "MDBList Ratings", "Integrations", "integrations", "integrations.mdblist", "integrations.mdblist.main", "ratings imdb rotten tomatoes")
    section("sec-mdb-prov", "MDBList providers", "Integrations", "integrations", "integrations.mdblist", "integrations.mdblist.providers", "ratings providers")
    return out.filter { e ->
        val hay = (e.title + " " + e.path + " " + e.keywords).lowercase()
        tokens.all { it in hay }
    }.sortedWith(compareBy(
        { e -> tokens.count { e.title.lowercase().contains(it) } == 0 },
        { e -> e.sectionId == null },
        { e -> e.title },
    )).take(30)
}

@Composable
fun SettingsScreen(nav: NavHostController) {
    val context = LocalContext.current
    val app = context.applicationContext as HikariApp
    val scope = rememberCoroutineScope()
    val isTv = TvMode.current()

    var themeMenuOpen by remember { mutableStateOf(false) }
    var checkingUpdates by remember { mutableStateOf(false) }
    var updateStatus by remember { mutableStateOf<Updater.UpdateStatus?>(null) }
    var showUpdateDialog by remember { mutableStateOf(false) }
    // Settings → Sources & Extensions → Clone site: the whole flow lives
    // here (never leaves Settings) — same screens as the Extensions tab.
    var clonePickOpen by remember { mutableStateOf(false) }
    var cloneEditId by rememberSaveable { mutableStateOf<String?>(null) }

    var openFolder by remember { mutableStateOf<SettingsFolder?>(null) }
    var settingsQuery by remember { mutableStateOf("") }
    val searchHits = remember(settingsQuery) {
        if (settingsQuery.isBlank()) emptyList() else searchSettings(settingsQuery)
    }
    var openSub by remember { mutableStateOf<SettingsFolder?>(null) }
    // Settings -> Customize -> Player UI style: its own full page (a live
    // preview + one editor per button). Gestures & decoder is a full page too.
    var showPlayerStyle by remember { mutableStateOf(false) }
    var showPlayerGestures by remember { mutableStateOf(false) }
    // Settings -> Customize -> Poster cards: shape + size, its own full page.
    var showPosterCards by remember { mutableStateOf(false) }
    var showStats by remember { mutableStateOf(false) }
    var showPair by remember { mutableStateOf