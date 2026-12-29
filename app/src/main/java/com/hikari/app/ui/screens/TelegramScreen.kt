package com.hikari.app.ui.screens
import com.hikari.app.ui.components.RevealAxis
import com.hikari.app.ui.components.scrollReveal

import com.hikari.app.ui.components.LocalHideHelp

import android.content.Intent
import android.widget.Toast
import com.hikari.app.data.Logs
import com.hikari.app.i18n.I18n
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.hikari.app.HikariApp
import com.hikari.app.i18n.tr
import com.hikari.app.net.Http
import com.hikari.app.telegram.Td
import coil.compose.AsyncImage
import com.hikari.app.telegram.TdFileDataSource
import com.hikari.app.telegram.TelegramChannels
import com.hikari.app.telegram.TelegramLinks
import com.hikari.app.telegram.TelegramVideo
import com.hikari.app.telegram.TelegramWeb
import com.hikari.app.ui.components.EmptyState
import com.hikari.app.ui.components.GlassDialog
import com.hikari.app.ui.components.PosterImage
import com.hikari.app.ui.PosterLoader
import com.hikari.app.ui.premium.PremiumActionPill
import com.hikari.app.ui.premium.isPremiumUi
import com.hikari.app.ui.premium.premiumPressScale
import com.hikari.app.ui.premium.rememberPremiumPalette
import com.hikari.app.ui.navigation.LocalTaskbarInset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.hikari.app.tv.tvTextFieldKeys

@Composable
fun TelegramScreen(nav: NavHostController) {
    val context = LocalContext.current
    val app = context.applicationContext as HikariApp
    val rawFlow = remember { app.store.telegramChannelsFlow() }
    val raw by rawFlow.collectAsState(initial = "")
    val channels = remember(raw) { TelegramChannels.decode(raw) }
    val linksRawFlow = remember { app.store.telegramLinksFlow() }
    val linksRaw by linksRawFlow.collectAsState(initial = "")
    val links = remember(linksRaw) { TelegramLinks.decode(linksRaw) }
    val scope = rememberCoroutineScope()

    // Start TDLib (or find that credentials are still missing) once per visit.
    LaunchedEffect(Unit) { Td.init(context) }

    // Which channel / which chat is open, if any. Kept in saved state so a
    // rotation does not dump the user back to the list.
    var openName by rememberSaveable { mutableStateOf<String?>(null) }
    // 0 is the "no chat open" sentinel, NOT -1: a channel or group id is
    // NEGATIVE (Saved Messages is the only chat here with a positive id), so a
    // negative sentinel and a real channel id are indistinguishable — tapping a
    // channel set `openChat` to its own negative id, `openChat > 0` was false,
    // and the page simply stayed on the list. That is the reported "clicking a
    // channel does nothing; only Saved Messages opens".
    var openChat by rememberSaveable { mutableStateOf(0L) }
    var openChatTitle by rememberSaveable { mutableStateOf("") }
    var addOpen by remember { mutableStateOf(false) }
    var typed by remember { mutableStateOf("") }
    var addError by remember { mutableStateOf("") }
    var adding by remember { mutableStateOf(false) }
    var addPicker by remember { mutableStateOf(false) }
    var linkOpen by remember { mutableStateOf(false) }
    var linkTyped by remember { mutableStateOf("") }
    var linkError by remember { mutableStateOf("") }
    var linking by remember { mutableStateOf(false) }
    var section by rememberSaveable { mutableStateOf(TgSection.CHATS) }

    // Hoisted: `tr` is composable and these are read inside plain functions.
    val errBad = tr("That is not a channel — paste a @name or a t.me link")
    val errDup = tr("That channel is already in the list")
    val errNone = tr("Telegram did not answer for that channel. Check the name and try again.")
    val errBadLink = tr("That is not a video link — paste a link like t.me/channel/123")
    val errDupLink = tr("That video link is already in the list")
    val hint = tr(
        "Public channels play here without signing in: add a channel by its @name " +
            "or a t.me link and its videos appear in Hikari. Sign in above to see your " +
            "own chats, private channels and Saved Messages."
    )

    fun addChannel() {
        val handle = TelegramWeb.normalize(typed)
        if (handle == null) {
            addError = errBad
            return
        }
        if (channels.any { it.first.equals(handle, ignoreCase = true) }) {
            addError = errDup
            return
        }
        adding = true
        scope.launch {
            val info = withContext(Dispatchers.IO) { TelegramWeb.load(handle) }
            adding = false
            if (info == null) {
                addError = errNone
            } else {
                TelegramChannels.add(app.store, channels, handle, info.first ?: handle)
                typed = ""
                addError = ""
                addOpen = false
                // Land the user on the section the channel went into, so the
                // thing they just added is what they are looking at.
                section = TgSection.ADDED
            }
        }
    }

    fun addLink() {
        val parsed = TelegramLinks.normalize(linkTyped)
        if (parsed == null) {
            linkError = errBadLink
            return
        }
        if (links.any { it.url.equals(parsed.url, ignoreCase = true) }) {
            linkError = errDupLink
            return
        }
        linking = true
        scope.launch {
            val described = withContext(Dispatchers.IO) {
                runCatching { TelegramLinks.describe(parsed) }.getOrDefault(parsed)
            }
            linking = false
            TelegramLinks.add(app.store, links, described)
            linkTyped = ""
            linkError = ""
            linkOpen = false
            // …and show the row it just created (see addChannel).
            section = TgSection.LINKS
        }
    }

    BackHandler(enabled = openChat != 0L || openName != null || section != TgSection.CHATS) {
        when {
            openChat != 0L -> openChat = 0L
            openName != null -> openName = null
            else -> section = TgSection.CHATS
        }
    }

    val openChannel = channels.firstOrNull { it.first == openName }

    val pageStates = rememberSaveableStateHolder()
    val pageKey = when {
        openChat != 0L -> "chat|" + openChat
        openChannel != null -> "channel|" + openChannel.first
        else -> "home|" + section
    }
    pageStates.SaveableStateProvider(pageKey) {
    if (openChat != 0L) {
        TelegramChatVideos(
            chatId = openChat,
            title = openChatTitle.ifBlank { "Chat" },
            onBack = { openChat = 0L },
        )
    } else if (openChannel != null) {
        TelegramChannelVideos(
            channel = openChannel.first,
            title = openChannel.second.ifBlank { openChannel.first },
            onBack = { openName = null },
            onTitle = { fixed ->
                // Telegram's real name for the chat, kept on the row (a public
                // group had nothing but its @handle to be stored under).
                scope.launch {
                    TelegramChannels.setTitle(app.store, channels, openChannel.first, fixed)
                }
            },
        )
    } else {
        TelegramHome(
            channels = channels,
            links = links,
            section = section,
            onSection = { section = it },
            onOpenChannel = { openName = it },
            onOpenChat = { id, title ->
                openChat = id
                openChatTitle = title
            },
            onAddChannel = { addPicker = true },
            onAddLink = {
                linkTyped = ""
                linkError = ""
                linkOpen = true
            },
            onRemoveChannel = { name ->
                scope.launch { TelegramChannels.remove(app.store, channels, name) }
            },
            onRemoveLink = { url ->
                scope.launch { TelegramLinks.remove(app.store, links, url) }
            },
            hint = hint,
        )
    }
    }

    if (addPicker) {
        if (isPremiumUi() || com.hikari.app.ui.theme.isExpressiveUi()) {
            GlassDialog(
                onDismiss = { addPicker = false },
                title = tr("Add to Telegram"),
            ) {
                AddOptionRow(
                    icon = Icons.Filled.Send,
                    title = tr("Public channel"),
                    subtitle = tr("Paste a @name or a t.me link and its videos appear here."),
                ) {
                    addPicker = false
                    typed = ""
                    addError = ""
                    addOpen = true
                }
                AddOptionRow(
                    icon = Icons.Filled.PlayArrow,
                    title = tr("Video link"),
                    subtitle = tr("Paste a link to one video post — like t.me/channel/123."),
                ) {
                    addPicker = false
                    linkTyped = ""
                    linkError = ""
                    linkOpen = true
                }
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    PremiumActionPill(label = tr("Cancel"), primary = false, onClick = { addPicker = false })
                }
            }
        } else {
            AlertDialog(
                onDismissRequest = { addPicker = false },
                title = { Text(tr("Add to Telegram")) },
                text = {
                    Column {
                        AddOptionRow(
                            icon = Icons.Filled.Send,
                            title = tr("Public channel"),
                            subtitle = tr("Paste a @name or a t.me link and its videos appear here."),
                        ) {
                            addPicker = false
                            typed = ""
                            addError = ""
                            addOpen = true
                        }
                        AddOptionRow(
                            icon = Icons.Filled.PlayArrow,
                            title = tr("Video link"),
                            subtitle = tr("Paste a link to one video post — like t.me/channel/123."),
                        ) {
                            addPicker = false
                            linkTyped = ""
                            linkError = ""
                            linkOpen = true
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { addPicker = false }) { Text(tr("Cancel")) }
                },
            )
        }
    }

    if (addOpen) {
        if (isPremiumUi() || com.hikari.app.ui.theme.isExpressiveUi()) {
            GlassDialog(
                onDismiss = { if (!adding) addOpen = false },
                title = tr("Add a public channel"),
            ) {
                OutlinedTextField(
                    value = typed,
                    onValueChange = {
                        typed = it
                        addError = ""
                    },
                    label = { Text(tr("@channel or t.me link")) },
                    singleLine = true,
                    isError = addError.isNotBlank(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().tvTextFieldKeys(typed),
                )
                if (addError.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        addError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                Spacer(Modifier.height(8.dp))
                if (!LocalHideHelp.current) {
                    Text(
                        tr("Only public channels can be read without signing in to Telegram."),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(14.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                ) {
                    PremiumActionPill(label = tr("Cancel"), primary = false, enabled = !adding, onClick = { addOpen = false })
                    PremiumActionPill(
                        label = if (adding) tr("Adding…") else tr("Add"),
                        primary = true,
                        enabled = !adding && typed.isNotBlank(),
                        onClick = { addChannel() },
                    )
                }
            }
        } else {
            AlertDialog(
                onDismissRequest = { if (!adding) addOpen = false },
                title = { Text(tr("Add a public channel")) },
                text = {
                    Column {
                        OutlinedTextField(
                            value = typed,
                            onValueChange = {
                                typed = it
                                addError = ""
                            },
                            label = { Text(tr("@channel or t.me link")) },
                            singleLine = true,
                            isError = addError.isNotBlank(),
                            modifier = Modifier.fillMaxWidth().tvTextFieldKeys(typed),
                        )
                        if (addError.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                addError,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        if (!LocalHideHelp.current) {
                        Text(
                            tr("Only public channels can be read without signing in to Telegram."),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        }
                    }
                },
                confirmButton = {
                    TextButton(enabled = !adding && typed.isNotBlank(), onClick = { addChannel() }) {
                        if (adding) {
                            CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Text(tr("Add"))
                        }
                    }
                },
                dismissButton = {
                    TextButton(enabled = !adding, onClick = { addOpen = false }) { Text(tr("Cancel")) }
                },
            )
        }
    }

    if (linkOpen) {
        if (isPremiumUi() || com.hikari.app.ui.theme.isExpressiveUi()) {
            GlassDialog(
                onDismiss = { if (!linking) linkOpen = false },
                title = tr("Add a video link"),
            ) {
                OutlinedTextField(
                    value = linkTyped,
                    onValueChange = {
                        linkTyped = it
                        linkError = ""
                    },
                    label = { Text(tr("t.me link to a video post")) },
                    singleLine = true,
                    isError = linkError.isNotBlank(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().tvTextFieldKeys(linkTyped),
                )
                if (linkError.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        linkError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                Spacer(Modifier.height(8.dp))
                if (!LocalHideHelp.current) {
                    Text(
                        tr(
                            "Paste the link Telegram gives a post (t.me/channel/123). " +
                                "It plays with your account, or from Telegram's public " +
                                "page when the file is published to browsers."
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(14.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                ) {
                    PremiumActionPill(label = tr("Cancel"), primary = false, enabled = !linking, onClick = { linkOpen = false })
                    PremiumActionPill(
                        label = if (linking) tr("Adding…") else tr("Add"),
                        primary = true,
                        enabled = !linking && linkTyped.isNotBlank(),
                        onClick = { addLink() },
                    )
                }
            }
        } else {
            AlertDialog(
                onDismissRequest = { if (!linking) linkOpen = false },
                title = { Text(tr("Add a video link")) },
                text = {
                    Column {
                        OutlinedTextField(
                            value = linkTyped,
                            onValueChange = {
                                linkTyped = it
                                linkError = ""
                            },
                            label = { Text(tr("t.me link to a video post")) },
                            singleLine = true,
                            isError = linkError.isNotBlank(),
                            modifier = Modifier.fillMaxWidth().tvTextFieldKeys(linkTyped),
                        )
                        if (linkError.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                linkError,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        if (!LocalHideHelp.current) {
                            Text(
                                tr(
                                    "Paste the link Telegram gives a post (t.me/channel/123). " +
                                        "It plays with your account, or from Telegram's public " +
                                        "page when the file is published to browsers."
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(enabled = !linking && linkTyped.isNotBlank(), onClick = { addLink() }) {
                        if (linking) {
                            CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Text(tr("Add"))
                        }
                    }
                },
                dismissButton = {
                    TextButton(enabled = !linking, onClick = { linkOpen = false }) { Text(tr("Cancel")) }
                },
            )
        }
    }
}

/** One choice in the + button's chooser (see the Telegram screen's add dialog). */
@Composable
private fun AddOptionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            if (!LocalHideHelp.current) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun TelegramHome(
    channels: List<Pair<String, String>>,
    links: List<TelegramLinks.Link>,
    /** Which of the tab's sections is showing, and its setter. Held by the
     *  caller so an add can land on the section it added to, and back can step
     *  out of a section (see the Telegram screen). */
    section: String,
    onSection: (String) -> Unit,
    onOpenChannel: (String) -> Unit,
    onOpenChat: (Long, String) -> Unit,
    onAddChannel: () -> Unit,
    onAddLink: () -> Unit,
    onRemoveChannel: (String) -> Unit,
    onRemoveLink: (String) -> Unit,
    hint: String,
) {
    val app = LocalContext.current.applicationContext as HikariApp
    val auth by Td.auth.collectAsState()
    val chatList by Td.chats.collectAsState()
    var query by rememberSaveable { mutableStateOf("") }

    val visibleChats = remember(chatList, query) {
        if (query.isBlank()) chatList
        else chatList.filter {
            it.title.contains(query.trim(), ignoreCase = true)
        }
    }


    val pages = listOf(TgSection.CHATS, TgSection.ADDED, TgSection.LINKS)
    val pager = androidx.compose.foundation.pager.rememberPagerState(
        initialPage = pages.indexOf(section).coerceAtLeast(0),
        pageCount = { pages.size },
    )
    val scope = rememberCoroutineScope()
    LaunchedEffect(section) {
        val target = pages.indexOf(section)
        if (target >= 0 && target != pager.currentPage) pager.scrollToPage(target)
    }
    LaunchedEffect(pager.currentPage) {
        val shown = pages.getOrNull(pager.currentPage)
        if (shown != null && shown != section) onSection(shown)
    }

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    tr("Telegram"),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    tr("Your chats and public channels"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
            IconButton(onClick = onAddChannel) {
                Icon(Icons.Filled.Add, contentDescription = tr("Add to Telegram"))
            }
        }

        TelegramSectionStrip(
            current = section,
            chats = chatList.size,
            added = channels.size,
            links = links.size,
        ) { picked ->
            onSection(picked)
            scope.launch {
                val target = pages.indexOf(picked)
                // runCatching: never crash the tab strip on a stale section.
                if (target >= 0) runCatching { pager.animateScrollToPage(target) }
            }
        }

        androidx.compose.foundation.pager.HorizontalPager(
            state = pager,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) { page ->
            when (pages.getOrNull(page)) {
                TgSection.ADDED -> TelegramAddedChannels(
                    channels = channels,
                    onOpenChannel = onOpenChannel,
                    onRemoveChannel = onRemoveChannel,
                    onAddChannel = onAddChannel,
                    hint = hint,
                )
                TgSection.LINKS -> TelegramLinksSection(
                    links = links,
                    onAddLink = onAddLink,
                    onRemoveLink = onRemoveLink,
                )
                else -> TelegramMyChats(
                    app = app,
                    auth = auth,
                    chatList = chatList,
                    visibleChats = visibleChats,
                    query = query,
                    onQuery = { query = it },
                    onOpenChat = onOpenChat,
                )
            }
        }
    }
}

/** The tab's three halves (see [TelegramHome]). */
private object TgSection {
    /** The chats the signed-in account belongs to, and Saved Messages. */
    const val CHATS = "chats"
    /** The public channels added by hand, which need no account. */
    const val ADDED = "added"
    /** Individual video posts added as links — one video each, not a feed. */
    const val LINKS = "links"
}

@Composable
private fun TelegramSectionStrip(
    current: String,
    chats: Int,
    added: Int,
    links: Int,
    onPick: (String) -> Unit,
) {
    LazyRow(
        Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 8.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        item(key = "strip-chats") {
            TgSectionPill(
                // The count is half the point of the strip: it is how the user
                // sees that every chat they belong to really is in the list.
                label = if (chats > 0) tr("My chats") + " · " + chats else tr("My chats"),
                icon = Icons.Filled.Send,
                selected = current == TgSection.CHATS,
            ) { onPick(TgSection.CHATS) }
        }
        item(key = "strip-added") {
            TgSectionPill(
                label = if (added > 0) tr("Added channels") + " · " + added
                else tr("Added channels"),
                icon = Icons.Filled.Bookmark,
                selected = current == TgSection.ADDED,
            ) { onPick(TgSection.ADDED) }
        }
        item(key = "strip-links") {
            TgSectionPill(
                label = if (links > 0) tr("Video links") + " · " + links
                else tr("Video links"),
                icon = Icons.Filled.PlayArrow,
                selected = current == TgSection.LINKS,
            ) { onPick(TgSection.LINKS) }
        }
    }
}

/** One section button of the strip. */
@Composable
private fun TgSectionPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
) {
    if (com.hikari.app.ui.theme.isExpressiveUi()) {
        val cs = MaterialTheme.colorScheme
        val fg = if (selected) cs.onPrimaryContainer else cs.onSurfaceVariant
        Row(
            Modifier
                .clip(RoundedCornerShape(50))
                .background(if (selected) cs.primaryContainer else cs.surfaceContainerHigh)
                .clickable(onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = fg,
            )
        }
        return
    }
    if (isPremiumUi()) {
        val pal = rememberPremiumPalette()
        val shape = RoundedCornerShape(50)
        val fg = if (selected) pal.accentStart else MaterialTheme.colorScheme.onSurfaceVariant
        Row(
            Modifier
                .clip(shape)
                .background(if (selected) pal.accentStart.copy(alpha = 0.16f) else pal.pillBg)
                .border(1.dp, if (selected) pal.accentRim else pal.pillBorder, shape)
                .premiumPressScale()
                .clickable(onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = fg,
                maxLines = 1,
            )
        }
        return
    }
    val fg = if (selected) MaterialTheme.colorScheme.onPrimary
    else MaterialTheme.colorScheme.onSurfaceVariant
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (selected) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Row(
            Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(5.dp))
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = fg,
                maxLines = 1,
            )
        }
    }
}

/** The account half: the sign-in card, then the chats it brings in. */
@Composable
private fun TelegramMyChats(
    app: HikariApp,
    auth: Td.Auth,
    chatList: List<Td.Chat>,
    visibleChats: List<Td.Chat>,
    query: String,
    onQuery: (String) -> Unit,
    onOpenChat: (Long, String) -> Unit,
) {
    val tgStudioCfg = com.hikari.app.customization.HikariCustomStore.config.collectAsState().value
    val tgTpl = if (tgStudioCfg.studioHubEnabled) tgStudioCfg.telegramUiTemplate
        else com.hikari.app.customization.TelegramUiTemplate.CLASSIC
    var archivedScope by rememberSaveable { mutableStateOf(false) }
    val archivedCount = remember(chatList) { chatList.count { it.archived } }
    val scopedChats = remember(visibleChats, archivedScope) {
        visibleChats.filter { it.archived == archivedScope }
    }
    LazyColumn(
        // Chat list position held per scope+query (see ScrollKeeper).
        state = com.hikari.app.ui.components.keptListState("tgChats:$archivedScope:$query"),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 4.dp,
            bottom = LocalTaskbarInset.current + 16.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "telegram-account") { TelegramAccountCard(app) }

        when (auth) {
            is Td.Auth.Ready -> {
                if (chatList.isNotEmpty()) {
                    item(key = "telegram-chats-filter") {
                        OutlinedTextField(
                            value = query,
                            onValueChange = onQuery,
                            label = { Text(tr("Search your chats")) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().tvTextFieldKeys(query),
                        )
                    }
                    item(key = "telegram-chats-scope") {
                        val bubbles by remember { app.store.telegramBubblesFlow() }
                            .collectAsState(initial = false)
                        val scope = rememberCoroutineScope()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            if (archivedCount > 0) {
                                TgPill(tr("Chats"), !archivedScope) { archivedScope = false }
                                TgPill(
                                    tr("Archived") + " · " + archivedCount,
                                    archivedScope,
                                ) { archivedScope = true }
                            }
                            TgPill(
                                if (bubbles) tr("Bubbles: On") else tr("Bubbles: Off"),
                                bubbles,
                            ) {
                                scope.launch {
                                    runCatching { app.store.setTelegramBubbles(!bubbles) }
                                }
                            }
                        }
                    }
                    if (scopedChats.isEmpty()) {
                        item(key = "telegram-chats-none") {
                            Text(
                                if (archivedScope) tr("No archived chat matches that name.")
                                else tr("No chat matches that name."),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    if (tgTpl == com.hikari.app.customization.TelegramUiTemplate.CHANNEL_GRID ||
                        tgTpl == com.hikari.app.customization.TelegramUiTemplate.MEDIA_MOSAIC
                    ) {
                        items(scopedChats.chunked(2), key = { "chatg-" + it.first().id }) { pair ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                pair.forEach { chat ->
                                    val accent = MaterialTheme.colorScheme.primary
                                    val shape = if (tgTpl == com.hikari.app.customization.TelegramUiTemplate.MEDIA_MOSAIC) RoundedCornerShape(10.dp) else RoundedCornerShape(20.dp)
                                    Column(
                                        Modifier.weight(1f)
                                            .clip(shape)
                                            .background(Brush.verticalGradient(listOf(accent.copy(alpha = 0.16f), MaterialTheme.colorScheme.surfaceContainerHigh)))
                                            .border(1.dp, accent.copy(alpha = 0.22f), shape)
                                            .clickable { onOpenChat(chat.id, chat.title) }
                                            .padding(14.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        TelegramChatAvatar(chat.photoFileId, chat.title, 48.dp, CircleShape)
                                        Text(chat.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Box(Modifier.clip(RoundedCornerShape(50)).background(if (chat.unread > 0) accent else MaterialTheme.colorScheme.surfaceVariant).padding(horizontal = 8.dp, vertical = 2.dp)) {
                                            Text(
                                                if (chat.unread > 0) "${chat.unread} new" else chat.kind.name.lowercase().replaceFirstChar { it.uppercase() },
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (chat.unread > 0) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                                if (pair.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    } else {
                    items(scopedChats, key = { "chat-" + it.id }) { chat ->
                        when (tgTpl) {
                            com.hikari.app.customization.TelegramUiTemplate.FEED_STREAM -> {
                                val accent = MaterialTheme.colorScheme.primary
                                Column(
                                    Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                        .border(1.dp, accent.copy(alpha = 0.22f), RoundedCornerShape(18.dp))
                                        .clickable { onOpenChat(chat.id, chat.title) }
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        TelegramChatAvatar(chat.photoFileId, chat.title, 42.dp, RoundedCornerShape(12.dp))
                                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Box(Modifier.clip(RoundedCornerShape(6.dp)).background(accent.copy(alpha = 0.2f)).padding(horizontal = 7.dp, vertical = 2.dp)) {
                                                    Text(chat.kind.name, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, color = accent)
                                                }
                                                if (chat.unread > 0) Text("${chat.unread} unread", fontSize = 10.sp, color = accent, fontWeight = FontWeight.Bold)
                                            }
                                            Text(chat.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }
                            com.hikari.app.customization.TelegramUiTemplate.COMPACT_INBOX -> {
                                Column(Modifier.fillMaxWidth()) {
                                    Row(
                                        Modifier.fillMaxWidth().clickable { onOpenChat(chat.id, chat.title) }.padding(vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        TelegramChatAvatar(chat.photoFileId, chat.title, 34.dp, CircleShape)
                                        Text(chat.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                        if (chat.unread > 0) {
                                            Box(Modifier.clip(RoundedCornerShape(50)).background(MaterialTheme.colorScheme.primary).padding(horizontal = 7.dp, vertical = 2.dp)) {
                                                Text("${chat.unread}", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimary)
                                            }
                                        }
                                    }
                                    androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                                }
                            }
                            com.hikari.app.customization.TelegramUiTemplate.GLASS_VAULT -> {
                                val isExpr = com.hikari.app.ui.theme.isExpressiveUi()
                                Row(
                                    Modifier.fillMaxWidth()
                                        .clip(RoundedCornerShape(24.dp))
                                        .background(
                                            if (isExpr) Brush.horizontalGradient(listOf(MaterialTheme.colorScheme.surfaceContainerLow, MaterialTheme.colorScheme.surfaceContainerLow))
                                            else Brush.horizontalGradient(listOf(MaterialTheme.colorScheme.primary.copy(alpha = 0.18f), MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f)))
                                        )
                                        .then(
                                            if (isExpr) Modifier
                                            else Modifier.border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(24.dp))
                                        )
                                        .clickable { onOpenChat(chat.id, chat.title) }
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    TelegramChatAvatar(chat.photoFileId, chat.title, 44.dp, RoundedCornerShape(14.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(chat.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(chat.kind.name.lowercase().replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (chat.unread > 0) Text("${chat.unread}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                            else -> TelegramChatRow(
                                title = chat.title,
                                kind = chat.kind,
                                unread = chat.unread,
                                archived = chat.archived,
                                photoFileId = chat.photoFileId,
                                onOpen = { onOpenChat(chat.id, chat.title) },
                            )
                        }
                    }
                    }
                } else {
                    item(key = "telegram-chats-loading") {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                tr("Loading your chats…"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            else -> Unit
        }
    }
}

/**
 * The added-channels half: what the + adds, and nothing else — which is what
 * makes it findable at all with 200 joined chats on the other side of the strip.
 */
@Composable
private fun TelegramAddedChannels(
    channels: List<Pair<String, String>>,
    onOpenChannel: (String) -> Unit,
    onRemoveChannel: (String) -> Unit,
    onAddChannel: () -> Unit,
    hint: String,
) {
        val tgAddedCfg = com.hikari.app.customization.HikariCustomStore.config.collectAsState().value
        val tgAddedTpl = if (tgAddedCfg.studioHubEnabled) tgAddedCfg.telegramUiTemplate
            else com.hikari.app.customization.TelegramUiTemplate.CLASSIC
    LazyColumn(
        // Added-channels position held across visits (see ScrollKeeper).
        state = com.hikari.app.ui.components.keptListState("tgAdded"),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 4.dp,
            bottom = LocalTaskbarInset.current + 16.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (channels.isEmpty()) {
            item(key = "telegram-empty") {
                EmptyState(
                    title = tr("No public channels yet"),
                    subtitle = tr(
                        "Add a public channel or group and its videos are playable " +
                            "here, in Hikari's own player."
                    ),
                    actionLabel = tr("Add a channel"),
                    action = onAddChannel,
                )
            }
        } else {
            if (tgAddedTpl == com.hikari.app.customization.TelegramUiTemplate.CHANNEL_GRID ||
                tgAddedTpl == com.hikari.app.customization.TelegramUiTemplate.MEDIA_MOSAIC
            ) {
                items(channels.chunked(2), key = { "chgrid-" + it.first().first }) { pair ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        pair.forEach { (name, title) ->
                            val accent = MaterialTheme.colorScheme.primary
                            val shape = if (tgAddedTpl == com.hikari.app.customization.TelegramUiTemplate.MEDIA_MOSAIC) RoundedCornerShape(10.dp) else RoundedCornerShape(20.dp)
                            Column(
                                Modifier.weight(1f).clip(shape)
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                    .border(1.dp, accent.copy(alpha = 0.2f), shape)
                                    .clickable { onOpenChannel(name) }
                                    .padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Box(Modifier.size(44.dp).clip(CircleShape).background(accent.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
                                    Icon(Icons.Filled.Send, null, tint = accent, modifier = Modifier.size(20.dp))
                                }
                                Text(title.ifBlank { name }, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("@$name", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            } else {
            items(channels, key = { "channel-" + it.first }) { (name, title) ->
                TelegramChannelRow(
                    title = title.ifBlank { name },
                    handle = name,
                    onOpen = { onOpenChannel(name) },
                    onRemove = { onRemoveChannel(name) },
                )
            }
            }
        }
        item(key = "telegram-note") {
            if (!LocalHideHelp.current) {
                Text(
                    hint,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        }
    }
}

@Composable
private fun TelegramLinksSection(
    links: List<TelegramLinks.Link>,
    onAddLink: () -> Unit,
    onRemoveLink: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var busyUrl by remember { mutableStateOf<String?>(null) }
    // Hoisted: the play runs outside composition.
    val signInToPlay = tr(
        "Telegram does not publish that video to browsers — sign in to Telegram " +
            "above and it plays with your own account."
    )
    val couldNotOpen = tr("Could not open that video link. Check it is a link to a video post.")
    val privateLabel = tr("Private link")

    fun play(link: TelegramLinks.Link) {
        if (busyUrl != null) return
        busyUrl = link.url
        scope.launch {
            val tdVideo = if (Td.isSignedIn()) {
                withContext(Dispatchers.IO) {
                    runCatching { Td.linkVideo(link.url) }.getOrNull()
                }
            } else null
            if (tdVideo != null) {
                busyUrl = null
                playTdVideo(context, tdVideo)
                return@launch
            }
            val post = withContext(Dispatchers.IO) {
                runCatching { TelegramWeb.loadPost(link.channel, link.messageId) }.getOrNull()
            }
            busyUrl = null
            val web = post?.video
            when {
                web != null -> playTelegramVideo(context, web)
                post?.withheld == true -> android.widget.Toast
                    .makeText(context, signInToPlay, android.widget.Toast.LENGTH_LONG).show()
                else -> android.widget.Toast
                    .makeText(context, couldNotOpen, android.widget.Toast.LENGTH_LONG).show()
            }
        }
    }

    LazyColumn(
        // Saved-links position held across visits (see ScrollKeeper).
        state = com.hikari.app.ui.components.keptListState("tgLinks"),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 4.dp,
            bottom = LocalTaskbarInset.current + 16.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (links.isEmpty()) {
            item(key = "telegram-links-empty") {
                EmptyState(
                    title = tr("No video links yet"),
                    subtitle = tr(
                        "Add a link to one Telegram video post and it plays here, in " +
                            "Hikari's own player."
                    ),
                    actionLabel = tr("Add a video link"),
                    action = onAddLink,
                )
            }
        } else {
            items(links, key = { "link-" + it.url }) { link ->
                TelegramLinkRow(
                    link = link,
                    busy = busyUrl == link.url,
                    privateLabel = privateLabel,
                    onPlay = { play(link) },
                    onRemove = { onRemoveLink(link.url) },
                )
            }
        }
    }
}

/** One stored video link: its still (when Telegram gave us one), its title and
 *  the channel it came from, with the play and remove actions. */
@Composable
private fun TelegramLinkRow(
    link: TelegramLinks.Link,
    busy: Boolean,
    privateLabel: String,
    onPlay: () -> Unit,
    onRemove: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
            .clickable(enabled = !busy, onClick = onPlay)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(88.dp)
                .height(52.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surface),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Filled.PlayArrow,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
            if (link.poster.isNotBlank()) {
                PosterImage(
                    model = link.poster,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                link.title.ifBlank { link.url },
                style = MaterialTheme.typography.titleSmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                if (link.isPrivate) privateLabel else link.channel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
        if (busy) {
            CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
        }
        IconButton(onClick = onRemove) {
            Icon(
                Icons.Filled.Delete,
                contentDescription = tr("Remove video link"),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun TelegramAccountCard(app: HikariApp) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val auth by Td.auth.collectAsState()
    val me by Td.me.collectAsState()
    val online by Td.online.collectAsState()
    val problem by Td.problem.collectAsState()
    val busy by Td.busy.collectAsState()
    val sentTo by Td.sentTo.collectAsState()

    val storedIdFlow = remember { app.store.telegramApiIdFlow() }
    val storedId by storedIdFlow.collectAsState(initial = 0)
    val storedHashFlow = remember { app.store.telegramApiHashFlow() }
    val storedHash by storedHashFlow.collectAsState(initial = "")

    var apiId by rememberSaveable { mutableStateOf("") }
    var apiHash by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }
    var code by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var first by rememberSaveable { mutableStateOf("") }
    var last by rememberSaveable { mutableStateOf("") }
    var keyMsg by remember { mutableStateOf<String?>(null) }

    // Hoisted strings (tr is composable; the click lambdas are not).
    val idLabel = tr("api_id")
    val hashLabel = tr("api_hash")
    val phoneLabel = tr("Phone number (with country code)")
    val codeLabel = tr("Login code")
    val passwordLabel = tr("Two-step password")
    val saveKey = tr("Save and continue")
    val sendCode = tr("Send code")
    val signIn = tr("Sign in")
    val signOutLabel = tr("Sign out")

    LaunchedEffect(auth, storedId, storedHash) {
        if (auth is Td.Auth.Idle || auth is Td.Auth.Closed) {
            if (apiId.isBlank() && storedId > 0) apiId = storedId.toString()
            if (apiHash.isBlank() && storedHash.isNotBlank()) apiHash = storedHash
        }
    }

    // Back to the credentials page from any login step: clears the stored pair
    // and the client that is running on it (see [Td.signInAgain]).
    fun changeKeys() {
        keyMsg = null
        scope.launch {
            runCatching {
                app.store.setTelegramApiId(0)
                app.store.setTelegramApiHash("")
            }
            Td.signInAgain()
        }
    }

    // Premium: the account block is a sculpted identity card with the same
    // 24dp card language and accent rim as every other page, not a flat
    // surfaceVariant rectangle.
    val isExprTg = com.hikari.app.ui.theme.isExpressiveUi() && !com.hikari.app.tv.TvMode.current()
    val premTg = isPremiumUi() && !com.hikari.app.tv.TvMode.current()
    val tgShape = RoundedCornerShape(if (isExprTg || premTg) 24.dp else 16.dp)
    val tgPal = if (premTg) rememberPremiumPalette() else null
    Column(
        Modifier
            .fillMaxWidth()
            .clip(tgShape)
            .then(
                when {
                    isExprTg -> Modifier.background(MaterialTheme.colorScheme.surfaceContainerLow, tgShape)
                    tgPal != null -> Modifier
                        .background(tgPal.cardBrush, tgShape)
                        .border(0.8.dp, tgPal.rimBrush, tgShape)
                    else -> Modifier.background(
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                        tgShape,
                    )
                }
            )
            .padding(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Send, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    tr("Your Telegram"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    when (val state = auth) {
                        is Td.Auth.Ready ->
                            tr("Signed in as ") + me + if (online) "" else " · " + tr("connecting…")
                        is Td.Auth.Starting -> tr("Starting Telegram…")
                        is Td.Auth.WaitPhone -> tr("Enter your phone number")
                        is Td.Auth.WaitCode -> tr("Enter the code Telegram sent you")
                        is Td.Auth.WaitPassword -> tr("Enter your two-step password")
                        is Td.Auth.WaitRegistration -> tr("Finish creating your account")
                        is Td.Auth.WaitOtherDevice -> tr("Confirm the login on your other device")
                        is Td.Auth.Unavailable -> tr("Telegram support is not available in this build")
                        is Td.Auth.Closed -> tr("Signed out")
                        else -> tr("Sign in to see your own chats — private channels, groups and Saved Messages")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (auth is Td.Auth.Ready) {
                TextButton(onClick = { Td.signOut() }) { Text(signOutLabel) }
            }
        }

        problem?.let { message ->
            Spacer(Modifier.height(8.dp))
            Text(
                message,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error,
            )
        }

        when (val state = auth) {
            is Td.Auth.Unavailable -> {
                Spacer(Modifier.height(8.dp))
                Text(
                    tr(
                        "This build could not load the Telegram library on this device. " +
                            "Public channels below still work."
                    ) + (Td.loadError?.let { "\n" + it } ?: ""),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            is Td.Auth.Ready, is Td.Auth.Starting -> Unit

            is Td.Auth.Idle, is Td.Auth.Closed -> {
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = apiId,
                    onValueChange = {
                        apiId = it.filter { c -> c.isDigit() }
                        keyMsg = null
                    },
                    label = { Text(idLabel) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().tvTextFieldKeys(apiId),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = apiHash,
                    onValueChange = {
                        apiHash = it
                        keyMsg = null
                    },
                    label = { Text(hashLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().tvTextFieldKeys(apiHash),
                )
                keyMsg?.let { message ->
                    Spacer(Modifier.height(6.dp))
                    Text(
                        message,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    tr(
                        "Get an api_id and api_hash for your own account at my.telegram.org " +
                            "(API development tools). They are kept on this device and are used " +
                            "only to log in."
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(
                        enabled = apiId.isNotBlank() && apiHash.isNotBlank(),
                        onClick = {
                            val problem = Td.keyProblem(apiId, apiHash)
                            if (problem != null) {
                                keyMsg = problem
                                return@TextButton
                            }
                            val id = Td.apiIdOf(apiId) ?: return@TextButton
                            val hash = Td.apiHashOf(apiHash) ?: return@TextButton
                            apiId = id.toString()
                            apiHash = hash
                            keyMsg = null
                            scope.launch {
                                runCatching {
                                    app.store.setTelegramApiId(id)
                                    app.store.setTelegramApiHash(hash)
                                }
                                Td.setCredentials(id, hash)
                            }
                        },
                    ) { Text(saveKey) }
                    if (storedId > 0 && storedHash.isNotBlank()) {
                        Spacer(Modifier.width(8.dp))
                        Text(
                            tr("Saved: api_id ") + storedId + " · " + storedHash.take(6) + "…" +
                                storedHash.takeLast(4),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            is Td.Auth.WaitPhone -> {
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text(phoneLabel) },
                    singleLine = true,
                    enabled = !busy,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth().tvTextFieldKeys(phone),
                )
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(
                        enabled = !busy && phone.count { it.isDigit() } >= 7,
                        onClick = { Td.submitPhone(phone) },
                    ) {
                        if (busy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 2.dp,
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(tr("Sending…"))
                        } else {
                            Text(sendCode)
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    TextButton(
                        enabled = !busy,
                        onClick = { changeKeys() },
                    ) { Text(tr("Change API keys")) }
                }
            }

            is Td.Auth.WaitCode -> {
                Spacer(Modifier.height(10.dp))
                Text(
                    if (sentTo.isBlank()) tr("Enter the code Telegram sent you")
                    else tr("Telegram sent a code to ") + sentTo,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it.trim() },
                    label = { Text(codeLabel) },
                    singleLine = true,
                    enabled = !busy,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth().tvTextFieldKeys(code),
                )
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(
                        enabled = !busy && code.isNotBlank(),
                        onClick = { Td.submitCode(code) },
                    ) {
                        if (busy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 2.dp,
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(tr("Checking…"))
                        } else {
                            Text(signIn)
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    // The usual reason to be here with the wrong number typed:
                    // this closes the client and asks for the number again.
                    TextButton(
                        enabled = !busy,
                        onClick = { Td.restart() },
                    ) { Text(tr("Use a different number")) }
                }
            }

            is Td.Auth.WaitPassword -> {
                Spacer(Modifier.height(10.dp))
                if (state.hint.isNotBlank()) {
                    Text(
                        tr("Hint: ") + state.hint,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(6.dp))
                }
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text(passwordLabel) },
                    singleLine = true,
                    enabled = !busy,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth().tvTextFieldKeys(password),
                )
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(
                        enabled = !busy && password.isNotBlank(),
                        onClick = { Td.submitPassword(password) },
                    ) {
                        if (busy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 2.dp,
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(tr("Checking…"))
                        } else {
                            Text(signIn)
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    TextButton(enabled = !busy, onClick = { Td.restart() }) {
                        Text(tr("Start over"))
                    }
                }
            }

            is Td.Auth.WaitRegistration -> {
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = first,
                    onValueChange = { first = it },
                    label = { Text(tr("First name")) },
                    singleLine = true,
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth().tvTextFieldKeys(first),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = last,
                    onValueChange = { last = it },
                    label = { Text(tr("Last name")) },
                    singleLine = true,
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth().tvTextFieldKeys(last),
                )
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(
                        enabled = !busy && first.isNotBlank(),
                        onClick = { Td.submitRegistration(first, last) },
                    ) {
                        if (busy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 2.dp,
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(tr("Creating…"))
                        } else {
                            Text(tr("Create account"))
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    TextButton(enabled = !busy, onClick = { Td.restart() }) {
                        Text(tr("Start over"))
                    }
                }
            }

            is Td.Auth.WaitOtherDevice -> {
                Spacer(Modifier.height(8.dp))
                Text(
                    tr(
                        "Telegram is waiting for you to confirm this login on another " +
                            "device that is already signed in."
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(6.dp))
                TextButton(onClick = { Td.restart() }) { Text(tr("Start over")) }
            }
        }
    }
}

/** One chat in the list: what it is, its name, and how much is unread. */
@Composable
private fun TelegramChatRow(
    title: String,
    kind: Td.Chat.Kind,
    unread: Int,
    archived: Boolean = false,
    photoFileId: Int = 0,
    onOpen: () -> Unit,
) {
    var photoPath by remember(photoFileId) { mutableStateOf<String?>(null) }
    LaunchedEffect(photoFileId) {
        if (photoFileId != 0) {
            photoPath = withContext(Dispatchers.IO) { Td.thumbPath(photoFileId) }
        }
    }
    val icon = when (kind) {
        Td.Chat.Kind.SAVED -> Icons.Filled.Bookmark
        Td.Chat.Kind.CHANNEL -> Icons.Filled.Tag
        else -> Icons.Filled.Send
    }
    val baseLabel = when (kind) {
        Td.Chat.Kind.SAVED -> tr("Saved Messages")
        Td.Chat.Kind.CHANNEL -> tr("Channel")
        Td.Chat.Kind.GROUP -> tr("Group")
        Td.Chat.Kind.PRIVATE -> tr("Chat")
        Td.Chat.Kind.SECRET -> tr("Secret chat")
    }
    // Archived chats are the same chats, filed in the other list, so the row
    // says which one it came from instead of quietly looking identical.
    val kindLabel = if (archived) baseLabel + " · " + tr("Archived") else baseLabel
    val isExprTgRow = com.hikari.app.ui.theme.isExpressiveUi() && !com.hikari.app.tv.TvMode.current()
    if (isExprTgRow) {
        val shape = RoundedCornerShape(22.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .scrollReveal(RevealAxis.Vertical)
                .clip(shape)
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .clickable(onClick = onOpen)
                .padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(44.dp)
                    .clip(com.hikari.app.ui.theme.ExpressiveScallopShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    if (archived) Icons.Filled.Folder else Icons.Filled.Send,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    kindLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        return
    }
    val prem = isPremiumUi() && !com.hikari.app.tv.TvMode.current()
    if (prem) {
        val pal = rememberPremiumPalette()
        val shape = RoundedCornerShape(22.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(pal.cardBrush)
                .border(1.dp, pal.rimBrush, shape)
                .premiumPressScale()
                .clickable(onClick = onOpen)
                .padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // The chat's real channel/group photo (Td.Chat.photoFileId). The
            // accent tile + initial only shows while it loads or when the
            // chat genuinely has no photo.
            Box(
                Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            listOf(
                                pal.accentStart.copy(alpha = 0.32f),
                                pal.accentEnd.copy(alpha = 0.16f),
                            )
                        )
                    )
                    .border(1.dp, pal.accentRim, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                val path = photoPath
                if (path != null) {
                    AsyncImage(
                        model = File(path),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    // Fallback only: real photo is loading or the chat has none.
                    Text(
                        title.firstOrNull()?.uppercase() ?: "\u2022",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black,
                        color = pal.accentStart,
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    kindLabel + if (unread > 0) " · " + unread + " " + tr("chats") else "",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (unread > 0) {
                Box(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(pal.accentStart.copy(alpha = 0.14f))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                ) {
                    Text(
                        unread.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = pal.accentStart,
                    )
                }
                Spacer(Modifier.width(8.dp))
            }
            Icon(
                Icons.Filled.PlayArrow,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
        return
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
            .clickable(onClick = onOpen)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                kindLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
        if (unread > 0) {
            Text(
                unread.toString(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Spacer(Modifier.width(6.dp))
        Icon(
            Icons.Filled.PlayArrow,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun TelegramChatVideos(
    chatId: Long,
    title: String,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val app = LocalContext.current.applicationContext as HikariApp
    var videos by remember(chatId) { mutableStateOf<List<Td.ChatVideo>?>(null) }
    var note by remember(chatId) { mutableStateOf<String?>(null) }
    var loadingMore by remember(chatId) { mutableStateOf(false) }
    var reachedEnd by remember(chatId) { mutableStateOf(false) }
    var cursor by remember(chatId) { mutableStateOf(0L) }
    // The channel totals ("216 photos · 3783 videos"), read once beside the
    // first page — two limit-1 index reads, no messages fetched.
    var counts by remember(chatId) { mutableStateOf<Pair<Int?, Int?>?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(chatId) {
        val page = withContext(Dispatchers.IO) { Td.chatVideosPage(chatId, 0, 60) }
        note = page.note
        cursor = page.nextCursor
        reachedEnd = !page.more
        videos = page.videos
        counts = withContext(Dispatchers.IO) { runCatching { Td.chatMediaCounts(chatId) }.getOrNull() }
    }

    fun loadOlder() {
        if (loadingMore || cursor == 0L || videos == null) return
        loadingMore = true
        scope.launch {
            var before = cursor
            val added = ArrayList<Td.ChatVideo>()
            var more = true
            var rounds = 0
            while (more && added.isEmpty() && rounds < 6) {
                rounds++
                val page = withContext(Dispatchers.IO) { Td.chatVideosPage(chatId, before, 60) }
                val known = videos.orEmpty() + added
                page.videos.forEach { v ->
                    if (known.none { it.messageId == v.messageId } && added.none { it.messageId == v.messageId }) {
                        added += v
                    }
                }
                if (page.note != null && added.isEmpty()) note = page.note
                // The cursor must move strictly back, or the walk would ask for
                // the same page forever (a page with nothing new in it).
                more = page.nextCursor in 1 until before
                before = if (more) page.nextCursor else 0L
            }
            loadingMore = false
            cursor = before
            if (before == 0L) reachedEnd = true
            if (added.isNotEmpty()) {
                note = null
                videos = videos.orEmpty() + added
            }
        }
    }

    var searchOpen by rememberSaveable(chatId) { mutableStateOf(false) }
    var typed by rememberSaveable(chatId) { mutableStateOf("") }
    var query by rememberSaveable(chatId) { mutableStateOf("") }
    var searchInKey by rememberSaveable(chatId) { mutableStateOf(Td.SearchIn.CHAT.key) }
    val searchIn = Td.SearchIn.fromKey(searchInKey)
    var sortKey by rememberSaveable(chatId) { mutableStateOf("latest") }
    val newestFirst = sortKey != "oldest"
    LaunchedEffect(chatId) { sortKey = runCatching { app.store.telegramSort() }.getOrDefault("latest") }
    val bubbles by remember(chatId) { app.store.telegramBubblesFlow() }.collectAsState(initial = false)
    // How the videos are drawn — list, tiles or posters. Remembered across
    // visits (it is a preference, not a per-chat whim); see TgView.
    var viewKey by rememberSaveable { mutableStateOf(TgView.LIST.key) }
    val view = TgView.fromKey(viewKey)
    LaunchedEffect(Unit) { viewKey = TgView.fromKey(app.store.telegramView()).key }
    // Debounced, like the in-engine search on a manga catalog page: typing
    // three letters must be one search, not three.
    LaunchedEffect(typed) {
        delay(350)
        query = typed.trim()
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 6.dp, end = 8.dp, top = 10.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("Back"))
            }
            Column(Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    counts?.let { (photos, vide) ->
                        listOfNotNull(
                            photos?.let { "$it " + tr("photos") },
                            vide?.let { "$it " + tr("videos") },
                        ).joinToString(" · ").takeIf { it.isNotBlank() }
                    } ?: tr("Telegram"),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = {
                searchOpen = !searchOpen
                if (!searchOpen) {
                    typed = ""
                    query = ""
                }
            }) {
                Icon(
                    if (searchOpen) Icons.Filled.Close else Icons.Filled.Search,
                    contentDescription = if (searchOpen) tr("Close search") else tr("Search this chat"),
                )
            }
        }

        // ---- how the videos are drawn --------------------------------------
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 0.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                tr("View"),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TgView.entries.forEach { v ->
                TgPill(tr(v.label), view == v) {
                    viewKey = v.key
                    scope.launch { runCatching { app.store.setTelegramView(v.key) } }
                }
            }
        }

        if (searchOpen) {
            OutlinedTextField(
                value = typed,
                onValueChange = { typed = it },
                label = { Text(tr("Search in this chat")) },
                singleLine = true,
                trailingIcon = {
                    if (typed.isNotEmpty()) {
                        IconButton(onClick = {
                            typed = ""
                            query = ""
                        }) {
                            Icon(Icons.Filled.Close, contentDescription = tr("Clear"))
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth().tvTextFieldKeys(typed)
                    .padding(horizontal = 16.dp),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    tr("Look in"),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Td.SearchIn.entries.forEach { m ->
                    TgPill(tr(searchInLabel(m)), searchIn == m) { searchInKey = m.key }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    tr("Sort"),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TgPill(tr("Latest"), newestFirst) {
                    sortKey = "latest"
                    scope.launch { runCatching { app.store.setTelegramSort("latest") } }
                }
                TgPill(tr("Oldest"), !newestFirst) {
                    sortKey = "oldest"
                    scope.launch { runCatching { app.store.setTelegramSort("oldest") } }
                }
            }
            Spacer(Modifier.height(6.dp))
        }

        val loaded = videos

        if (searchOpen && query.isNotBlank()) {
            ChatVideoSearchResults(
                chatId = chatId,
                query = query,
                searchIn = searchIn,
                view = view,
                bubbles = bubbles,
                newestFirst = newestFirst,
                onPlay = { playTdVideo(context, it) },
            )
            return@Column
        }

        if (loaded == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return@Column
        }
        if (loaded.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                EmptyState(
                    title = tr("No videos in this chat"),
                    subtitle = note
                        ?: tr("Posts here carry no video file Telegram can hand to the player."),
                )
                if (loadingMore) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text(tr("Looking further back…"), style = MaterialTheme.typography.labelSmall)
                    }
                } else if (!reachedEnd) {
                    TextButton(onClick = { loadOlder() }) {
                        Text(tr("Search further back"))
                    }
                } else {
                    Text(
                        tr("That is the oldest post in this chat."),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            return@Column
        }
        ChatVideoCollection(
            videos = loaded,
            view = view,
            onPlay = { playTdVideo(context, it) },
            keeperKey = "tgChat:$chatId",
        ) {
            item(key = "telegram-td-more") {
                if (reachedEnd) {
                    Text(
                        tr("That is the oldest post in this chat."),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp),
                    )
                } else {
                    TextButton(
                        enabled = !loadingMore,
                        onClick = { loadOlder() },
                    ) {
                        Text(if (loadingMore) tr("Loading…") else tr("Load older"))
                    }
                }
            }
        }
    }
}

private enum class TgView(val key: String, val label: String) {
    LIST("list", "List"),
    TILE("tile", "Tiles"),
    POSTER("poster", "Posters");

    companion object {
        fun fromKey(key: String?): TgView = entries.firstOrNull { it.key == key } ?: LIST
    }
}

/** The label for one of the search scopes — see [Td.SearchIn]. */
private fun searchInLabel(m: Td.SearchIn): String = when (m) {
    // Not "Chat text": the search finds the POST whose text (or caption) holds
    // the word, and shows the videos posted with it — see Td.videosOfPost.
    Td.SearchIn.CHAT -> "Post text"
    Td.SearchIn.VIDEO -> "Video names"
    Td.SearchIn.BOTH -> "Both"
}

/** Real channel/group avatar photo (loads Td.thumbPath on IO) with clean initial fallback. */
@Composable
private fun TelegramChatAvatar(
    photoFileId: Int,
    title: String,
    size: androidx.compose.ui.unit.Dp,
    shape: androidx.compose.ui.graphics.Shape,
) {
    var photoPath by remember(photoFileId) { mutableStateOf<String?>(null) }
    LaunchedEffect(photoFileId) {
        if (photoFileId != 0) {
            photoPath = withContext(Dispatchers.IO) { Td.thumbPath(photoFileId) }
        }
    }
    val accent = MaterialTheme.colorScheme.primary
    Box(
        Modifier.size(size).clip(shape)
            .background(accent.copy(alpha = 0.18f))
            .border(1.dp, accent.copy(alpha = 0.30f), shape),
        contentAlignment = Alignment.Center,
    ) {
        val path = photoPath
        if (path != null) {
            AsyncImage(
                model = File(path),
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Text(
                title.firstOrNull()?.uppercase() ?: "T",
                fontWeight = FontWeight.Black,
                fontSize = (size.value * 0.38f).sp,
                color = accent,
            )
        }
    }
}

@Composable
private fun ChatVideoCollection(
    videos: List<Td.ChatVideo>,
    view: TgView,
    onPlay: (Td.ChatVideo) -> Unit,
    keeperKey: String,
    footer: (LazyGridScope.() -> Unit)? = null,
) {
    val tgCfg = com.hikari.app.customization.HikariCustomStore.config.collectAsState().value
    val tgTpl = if (tgCfg.studioHubEnabled) tgCfg.telegramUiTemplate
        else com.hikari.app.customization.TelegramUiTemplate.CLASSIC
    val accent = MaterialTheme.colorScheme.primary
    val effColumns = when (tgTpl) {
        com.hikari.app.customization.TelegramUiTemplate.FEED_STREAM,
        com.hikari.app.customization.TelegramUiTemplate.COMPACT_INBOX -> GridCells.Fixed(1)
        com.hikari.app.customization.TelegramUiTemplate.MEDIA_MOSAIC -> GridCells.Fixed(3)
        com.hikari.app.customization.TelegramUiTemplate.CHANNEL_GRID,
        com.hikari.app.customization.TelegramUiTemplate.GLASS_VAULT -> GridCells.Fixed(2)
        else -> when (view) {
            TgView.LIST -> GridCells.Fixed(1)
            TgView.TILE -> GridCells.Adaptive(168.dp)
            TgView.POSTER -> GridCells.Adaptive(112.dp)
        }
    }
    LazyVerticalGrid(
        columns = effColumns,
        state = com.hikari.app.ui.components.keptGridState(keeperKey),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = if (tgTpl == com.hikari.app.customization.TelegramUiTemplate.MEDIA_MOSAIC) 6.dp else 12.dp,
            end = if (tgTpl == com.hikari.app.customization.TelegramUiTemplate.MEDIA_MOSAIC) 6.dp else 12.dp,
            top = 6.dp,
            bottom = LocalTaskbarInset.current + 16.dp,
        ),
        horizontalArrangement = Arrangement.spacedBy(if (tgTpl == com.hikari.app.customization.TelegramUiTemplate.MEDIA_MOSAIC) 4.dp else 10.dp),
        verticalArrangement = Arrangement.spacedBy(
            when (tgTpl) {
                com.hikari.app.customization.TelegramUiTemplate.MEDIA_MOSAIC -> 4.dp
                com.hikari.app.customization.TelegramUiTemplate.COMPACT_INBOX -> 0.dp
                else -> 12.dp
            }
        ),
    ) {
        items(videos, key = { it.chatId.toString() + "/" + it.messageId }) { video ->
            when (tgTpl) {
                com.hikari.app.customization.TelegramUiTemplate.FEED_STREAM -> {
                    Column(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .border(1.dp, accent.copy(alpha = 0.22f), RoundedCornerShape(18.dp))
                            .clickable { onPlay(video) },
                    ) {
                        Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))) {
                            TdVideoThumb(video, Modifier.fillMaxSize())
                            duration(video.duration)?.let { d ->
                                Box(Modifier.align(Alignment.BottomEnd).padding(8.dp).clip(RoundedCornerShape(6.dp)).background(Color.Black.copy(alpha = 0.78f)).padding(horizontal = 7.dp, vertical = 3.dp)) {
                                    Text(d, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                }
                            }
                            Box(Modifier.align(Alignment.Center).size(44.dp).clip(CircleShape).background(accent.copy(alpha = 0.88f)), contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.PlayArrow, null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(26.dp))
                            }
                        }
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(video.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            VideoMeta(video)
                        }
                    }
                }
                com.hikari.app.customization.TelegramUiTemplate.COMPACT_INBOX -> {
                    Column(Modifier.fillMaxWidth().clickable { onPlay(video) }) {
                        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            TdVideoThumb(video, Modifier.size(72.dp, 44.dp).clip(RoundedCornerShape(8.dp)))
                            Column(Modifier.weight(1f)) {
                                Text(video.title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                val meta = listOfNotNull(duration(video.duration), sizeLabel(video.size)).joinToString(" · ")
                                if (meta.isNotBlank()) Text(meta, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                            }
                            Icon(Icons.Filled.PlayArrow, null, tint = accent, modifier = Modifier.size(20.dp))
                        }
                        androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    }
                }
                com.hikari.app.customization.TelegramUiTemplate.MEDIA_MOSAIC -> {
                    Box(Modifier.fillMaxWidth().aspectRatio(2f / 3f).clip(RoundedCornerShape(8.dp)).clickable { onPlay(video) }) {
                        TdVideoThumb(video, Modifier.fillMaxSize())
                        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f)))))
                        duration(video.duration)?.let { d ->
                            Box(Modifier.align(Alignment.TopEnd).padding(4.dp).clip(RoundedCornerShape(4.dp)).background(Color.Black.copy(alpha = 0.72f)).padding(horizontal = 4.dp, vertical = 1.dp)) {
                                Text(d, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            }
                        }
                        Text(video.title, fontSize = 9.5.sp, lineHeight = 11.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.align(Alignment.BottomStart).padding(5.dp))
                    }
                }
                com.hikari.app.customization.TelegramUiTemplate.CHANNEL_GRID -> {
                    Column(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .border(1.dp, accent.copy(alpha = 0.22f), RoundedCornerShape(18.dp))
                            .clickable { onPlay(video) }
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(Modifier.fillMaxWidth().aspectRatio(16f / 10f).clip(RoundedCornerShape(12.dp))) {
                            TdVideoThumb(video, Modifier.fillMaxSize())
                            duration(video.duration)?.let { d ->
                                Box(Modifier.align(Alignment.BottomEnd).padding(5.dp).clip(RoundedCornerShape(50)).background(accent).padding(horizontal = 6.dp, vertical = 2.dp)) {
                                    Text(d, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onPrimary)
                                }
                            }
                        }
                        Text(video.title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
                com.hikari.app.customization.TelegramUiTemplate.GLASS_VAULT -> {
                    val isExpr = com.hikari.app.ui.theme.isExpressiveUi()
                    Column(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(if (isExpr) 24.dp else 22.dp))
                            .background(
                                if (isExpr) Brush.verticalGradient(listOf(MaterialTheme.colorScheme.surfaceContainerLow, MaterialTheme.colorScheme.surfaceContainerLow))
                                else Brush.verticalGradient(listOf(accent.copy(alpha = 0.14f), MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f)))
                            )
                            .then(
                                if (isExpr) Modifier
                                else Modifier.border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(22.dp))
                            )
                            .clickable { onPlay(video) }
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            Modifier.fillMaxWidth().aspectRatio(16f / 10f).clip(RoundedCornerShape(15.dp))
                                .then(if (isExpr) Modifier else Modifier.border(0.8.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(15.dp)))
                        ) {
                            TdVideoThumb(video, Modifier.fillMaxSize())
                            Box(Modifier.align(Alignment.BottomStart).padding(6.dp).size(24.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.6f)).border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape), contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.PlayArrow, null, tint = Color.White, modifier = Modifier.size(14.dp))
                            }
                        }
                        Text(video.title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        val meta = listOfNotNull(duration(video.duration), sizeLabel(video.size)).joinToString(" · ")
                        if (meta.isNotBlank()) {
                            Box(Modifier.clip(RoundedCornerShape(50)).background(if (isExpr) MaterialTheme.colorScheme.surfaceContainerHigh else Color.White.copy(alpha = 0.08f)).padding(horizontal = 7.dp, vertical = 2.dp)) {
                                Text(meta, fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                            }
                        }
                    }
                }
                else -> when (view) {
                    TgView.LIST -> TdVideoRow(video) { onPlay(video) }
                    TgView.TILE -> TdVideoTile(video) { onPlay(video) }
                    TgView.POSTER -> TdVideoPoster(video) { onPlay(video) }
                }
            }
        }
        footer?.invoke(this)
    }
}

@Composable
private fun TdVideoThumb(
    video: Td.ChatVideo,
    modifier: Modifier,
    contentScale: ContentScale = ContentScale.Crop,
) {
    var path by remember(video.thumbFileId) { mutableStateOf<String?>(null) }
    LaunchedEffect(video.thumbFileId) {
        if (video.thumbFileId == 0) return@LaunchedEffect
        path = withContext(Dispatchers.IO) { Td.thumbPath(video.thumbFileId) }
    }
    // The inline preimage goes through the poster loader, which is what knows how
    // to turn a `data:` URI into bytes on disk that Coil can draw.
    val pre = remember(video.thumb) { PosterLoader.model(video.thumb) }
    val model: Any? = remember(path, pre) { path?.let { File(it) } ?: pre }
    Box(modifier.background(MaterialTheme.colorScheme.surface), contentAlignment = Alignment.Center) {
        if (model != null) {
            PosterImage(
                model = model,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = contentScale,
            )
        } else {
            Icon(
                Icons.Filled.PlayArrow,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** One video from a chat: its thumbnail, its title, when it was posted. */
@Composable
private fun TdVideoRow(video: Td.ChatVideo, onPlay: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
            .clickable(onClick = onPlay)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TdVideoThumb(
            video = video,
            modifier = Modifier
                .width(104.dp)
                .height(60.dp)
                .clip(RoundedCornerShape(10.dp)),
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                video.title,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            VideoMeta(video)
        }
        Icon(
            Icons.Filled.PlayArrow,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
        )
    }
}

/** One video as a wide card: thumbnail on top, title under it (see [TgView.TILE]). */
@Composable
private fun TdVideoTile(video: Td.ChatVideo, onPlay: () -> Unit) {
    Column(
        Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
            .clickable(onClick = onPlay)
            .padding(6.dp),
    ) {
        TdVideoThumb(
            video = video,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(9.dp)),
        )
        Text(
            video.title,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 6.dp, start = 2.dp, end = 2.dp),
        )
        val meta = listOfNotNull(duration(video.duration), sizeLabel(video.size)).joinToString(" · ")
        if (meta.isNotBlank()) {
            Text(
                meta,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                modifier = Modifier.padding(start = 2.dp, end = 2.dp, bottom = 2.dp),
            )
        }
    }
}

/** One video as a poster (see [TgView.POSTER]): tall card, thumbnail cropped to
 *  fill it, play glyph over the picture, title and duration under. */
@Composable
private fun TdVideoPoster(video: Td.ChatVideo, onPlay: () -> Unit) {
    Column(
        Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onPlay),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(12.dp)),
        ) {
            TdVideoThumb(
                video = video,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
            // A play badge, because a poster is a still: without it the card
            // reads as a photo, not as something that plays.
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
                    .size(26.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Filled.PlayArrow,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
            }
            duration(video.duration)?.let { d ->
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.72f))
                        .padding(horizontal = 5.dp, vertical = 1.dp),
                ) {
                    Text(d, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        Text(
            video.title,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 5.dp, start = 2.dp, end = 2.dp),
        )
    }
}

/** "when · how long · how big", the line under a row's title. */
@Composable
private fun VideoMeta(video: Td.ChatVideo, withStamp: Boolean = true) {
    val meta = listOfNotNull(
        if (withStamp) stamp(video.date) else null,
        duration(video.duration),
        sizeLabel(video.size),
    ).joinToString(" · ")
    if (meta.isNotBlank()) {
        Text(
            meta,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

/** One of a row of selectable pills — the same shape as [CatalogTab], which is
 *  what every other "pick one of these" control in the app looks like. */
@Composable
private fun TgPill(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(
                if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.20f)
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 5.dp),
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ChatVideoSearchResults(
    chatId: Long,
    query: String,
    searchIn: Td.SearchIn,
    view: TgView,
    bubbles: Boolean,
    newestFirst: Boolean,
    onPlay: (Td.ChatVideo) -> Unit,
) {
    var results by remember(chatId, query, searchIn, newestFirst) { mutableStateOf<List<Td.ChatVideo>?>(null) }
    var hits by remember(chatId, query, searchIn, newestFirst) { mutableStateOf<List<Td.MediaHit>?>(null) }
    var indexPosts by remember(chatId, query, searchIn, newestFirst) { mutableIntStateOf(0) }
    var labelFilter by remember(chatId, query, searchIn, newestFirst) { mutableStateOf<String?>(null) }
    var cursor by remember(chatId, query, searchIn, newestFirst) { mutableStateOf(0L) }
    var scanned by remember(chatId, query, searchIn, newestFirst) { mutableIntStateOf(0) }
    var done by remember(chatId, query, searchIn, newestFirst) { mutableStateOf(false) }
    var busy by remember(chatId, query, searchIn, newestFirst) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    // The search pages the WHOLE chat by itself. It used to stop after one page
    // and put the rest behind a "Search further back" button — so a tag with
    // 200+ videos stopped at the first page's worth and only grew if the user
    // found and tapped a button under the list. Reported as "it only shows some
    // — in Telegram I see them all". Each page is a local TDLib read, so the
    // loop is cheap; SEARCH_MAX_PAGES is only there so a chat that never ends
    // cannot spin forever (and if it IS hit, the footer still offers the button).
    LaunchedEffect(chatId, query, searchIn, newestFirst) {
        results = null
        hits = null
        indexPosts = 0
        labelFilter = null
        scanned = 0
        done = false
        cursor = 0L
        // The local index answers first: one disk read plus only the posts
        // newer than the saved frontier, matched on the phone — instant on
        // every search after the first build, and the only path that knows
        // a label text written ABOVE a batch of uploads. When the index is
        // authoritative the slow live walk below is skipped entirely.
        var indexOk = false
        val indexed = runCatching {
            val index = Td.ensureMediaIndex(chatId) { n -> scope.launch { scanned = n } }
            indexPosts = index.entries.size
            val found = withContext(Dispatchers.IO) { Td.searchMediaIndex(index, query, searchIn, newestFirst) }
            indexOk = index.complete
            found
        }.getOrNull().orEmpty()
        if (indexOk) {
            hits = indexed
            results = indexed.map { it.entry.toVideo(chatId) }
            scanned = indexPosts
            done = true
            return@LaunchedEffect
        }
        val acc = ArrayList<Td.ChatVideo>()
        val seen = HashSet<Long>()
        var cur = 0L
        var pages = 0
        while (pages < SEARCH_MAX_PAGES) {
            pages++
            val page = withContext(Dispatchers.IO) {
                Td.searchChatVideos(chatId, query, searchIn, cur, SEARCH_PAGE)
            }
            val add = page.videos.filter { seen.add(it.messageId) }
            if (add.isNotEmpty()) acc.addAll(add)
            scanned += page.scanned
            cursor = page.nextCursor
            // Publish as it grows, so a big tag fills the list page by page
            // instead of appearing all at once at the end.
            if (acc.isNotEmpty()) results = if (newestFirst) acc.toList() else acc.sortedBy { it.messageId }
            if (page.exhausted || page.nextCursor == 0L) {
                done = true
                break
            }
            // A page with nothing in it means there is nothing left to walk.
            if (page.videos.isEmpty() && page.scanned == 0) {
                done = true
                break
            }
            cur = page.nextCursor
        }
        results = if (newestFirst) acc.toList() else acc.sortedBy { it.messageId }
        // If the ceiling was reached with nothing found at all, settle on the
        // empty state rather than leaving the spinner up forever; a search with
        // results keeps `done` false so the footer can offer to go further.
        if (acc.isEmpty()) done = true
    }

    val base = results
    val hitList = hits
    // A label chip narrows the index hits to that label's own videos — the
    // jump-to-position: the grid becomes just that section of the chat.
    val rawFound: List<Td.ChatVideo>? = when {
        hitList != null && labelFilter != null ->
            hitList.filter {
                it.entry.nearby == labelFilter ||
                    (it.entry.caption.isNotBlank() && it.entry.caption == labelFilter)
            }.map { it.entry.toVideo(chatId) }
        else -> base
    }
    // The live walk reads newest-first; flip it when the user asked for the
    // oldest first. The index path is already ordered (see searchMediaIndex).
    val found: List<Td.ChatVideo>? = remember(rawFound, newestFirst, hitList) {
        if (rawFound == null || hitList != null || newestFirst) rawFound
        else rawFound.sortedBy { it.messageId }
    }
    // Bubble groups: the label text above its videos, like Telegram. Keyed by
    // the nearby text, falling back to the video's own caption (live walk sets
    // the attached caption already, so grouping there falls back to it).
    val groups: List<Pair<String, List<Td.ChatVideo>>>? = remember(found, hitList, bubbles, newestFirst) {
        if (found == null || !bubbles) null
        else {
            val nearById = hitList?.associate { it.entry.messageId to it.entry.nearby }.orEmpty()
            val capById = hitList?.associate { it.entry.messageId to it.entry.caption }.orEmpty()
            val grouped = found.groupBy { v ->
                val near = nearById[v.messageId] ?: ""
                val cap = capById[v.messageId] ?: v.caption
                near.ifBlank { cap }.ifBlank { "" }
            }.map { (k, vs) ->
                k to if (newestFirst) vs.sortedByDescending { it.messageId } else vs.sortedBy { it.messageId }
            }
            if (newestFirst) grouped.sortedByDescending { (_, vs) -> vs.maxOfOrNull { it.messageId } ?: 0L }
            else grouped.sortedBy { (_, vs) -> vs.minOfOrNull { it.messageId } ?: Long.MAX_VALUE }
        }
    }
    if (found == null || (found.isEmpty() && !done)) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator()
                Spacer(Modifier.height(10.dp))
                Text(
                    if (scanned > 0) {
                        tr("Looking through this chat… %s post(s) so far").replace("%s", scanned.toString())
                    } else {
                        tr("Searching…")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        return
    }
    if (found.isEmpty()) {
        EmptyState(
            title = tr("Nothing found"),
            subtitle = when (searchIn) {
                Td.SearchIn.CHAT -> tr(
                    "No post in this chat has that in its text — and a post is what a video " +
                        "tag is written on, not the video file itself."
                )
                Td.SearchIn.VIDEO -> tr("No video in this chat has that in its file name.")
                Td.SearchIn.BOTH -> tr("No video in this chat matches that, in its text or its file name.")
            },
        )
        return
    }
    val chips = remember(hitList) {
        hitList.orEmpty().mapNotNull { it.entry.nearby.ifBlank { null } }
            .groupingBy { it }.eachCount().toList()
            .sortedByDescending { it.second }.take(8)
    }
    if (bubbles && groups != null) {
        val footerText =
            (if (hitList != null) tr("Indexed %s post(s) here.") else tr("Looked at %s post(s) here.")).replace("%s", scanned.toString()) +
                "  ·  " + tr("%s video(s) found.").replace("%s", found.size.toString())
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = com.hikari.app.ui.components.keptListState("tgChatBubbles:$chatId:$query"),
            contentPadding = PaddingValues(
                start = 12.dp,
                end = 12.dp,
                top = 4.dp,
                bottom = LocalTaskbarInset.current + 16.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            groups.forEach { (header, vids) ->
                item(key = "bubble-" + header.hashCode() + "-" + (vids.firstOrNull()?.messageId ?: 0L)) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                    ) {
                        Text(
                            header.ifBlank { tr("Videos") },
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            tr("%s video(s) here.").replace("%s", vids.size.toString()),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (view == TgView.LIST) {
                    items(vids, key = { "bub-" + it.chatId + "/" + it.messageId }) { v ->
                        TdVideoRow(v) { onPlay(v) }
                    }
                } else {
                    val perRow = if (view == TgView.POSTER) 3 else 2
                    items(vids.chunked(perRow), key = { row -> "bubrow-" + row.first().messageId }) { row ->
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            row.forEach { v ->
                                Box(Modifier.weight(1f)) {
                                    if (view == TgView.POSTER) TdVideoPoster(v) { onPlay(v) }
                                    else TdVideoTile(v) { onPlay(v) }
                                }
                            }
                            repeat(perRow - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }
            item(key = "telegram-td-bubble-footer") {
                Column(Modifier.fillMaxWidth().padding(10.dp)) {
                    Text(
                        footerText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (!done) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                tr("Still looking…"),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (cursor != 0L) {
                                TextButton(
                                    enabled = !busy,
                                    onClick = {
                                        busy = true
                                        scope.launch {
                                            val page = withContext(Dispatchers.IO) {
                                                Td.searchChatVideos(chatId, query, searchIn, cursor, SEARCH_PAGE)
                                            }
                                            busy = false
                                            val have = results.orEmpty()
                                            val merged = have + page.videos.filterNot { v -> have.any { it.messageId == v.messageId } }
                                            results = if (newestFirst) merged else merged.sortedBy { it.messageId }
                                            cursor = page.nextCursor
                                            scanned += page.scanned
                                            done = page.exhausted
                                        }
                                    },
                                ) { Text(if (busy) tr("Searching…") else tr("Search further back")) }
                            }
                        }
                    } else {
                        Text(
                            tr("That is the whole chat."),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        return
    }
    Column(Modifier.fillMaxSize()) {
        if (!bubbles && hitList != null && chips.size > 1) {
            LazyRow(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(chips, key = { it.first }) { (label, count) ->
                    val sel = labelFilter == label
                    TextButton(onClick = { labelFilter = if (sel) null else label }) {
                        Text((if (sel) "✓ " else "") + label + " · " + count)
                    }
                }
            }
        }
        Box(Modifier.weight(1f)) {
            ChatVideoCollection(videos = found, view = view, onPlay = onPlay, keeperKey = "tgChatSearch:$chatId:$query") {
        item(key = "telegram-td-search-footer") {
            Column(Modifier.fillMaxWidth().padding(10.dp)) {
                Text(
                    (if (hitList != null) tr("Indexed %s post(s) here.") else tr("Looked at %s post(s) here.")).replace("%s", scanned.toString()) +
                        "  ·  " + tr("%s video(s) found.").replace("%s", found.size.toString()),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (!done) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            tr("Still looking…"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (cursor != 0L) {
                            TextButton(
                                enabled = !busy,
                                onClick = {
                                    busy = true
                                    scope.launch {
                                        val page = withContext(Dispatchers.IO) {
                                            Td.searchChatVideos(chatId, query, searchIn, cursor, SEARCH_PAGE)
                                        }
                                        busy = false
                                        val have = results.orEmpty()
                                        val mergedFlat = have + page.videos.filterNot { v -> have.any { it.messageId == v.messageId } }
                                        results = if (newestFirst) mergedFlat else mergedFlat.sortedBy { it.messageId }
                                        cursor = page.nextCursor
                                        scanned += page.scanned
                                        done = page.exhausted
                                    }
                                },
                            ) { Text(if (busy) tr("Searching…") else tr("Search further back")) }
                        }
                    }
                } else {
                    Text(
                        tr("That is the whole chat."),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
            }
        }
    }
}

/** How many videos one page of a chat search asks for. A floor on the number of
 *  matching POSTS consumed, not a cap on what one of them carries: a tag post
 *  with 200 videos under it yields all 200 in its own page (see
 *  [Td.searchChatVideos]). */
private const val SEARCH_PAGE = 60

/** The most pages the search will page through on its own before leaving the
 *  rest behind the "Search further back" button. Each page is a local TDLib
 *  read, so this is generous; it exists only so a chat that never ends cannot
 *  spin forever. */
private const val SEARCH_MAX_PAGES = 60

private fun stamp(seconds: Int): String? {
    if (seconds <= 0) return null
    return runCatching {
        SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(seconds * 1000L))
    }.getOrNull()
}

private fun duration(seconds: Int): String? {
    if (seconds <= 0) return null
    val m = seconds / 60
    val s = seconds % 60
    return "%d:%02d".format(m, s)
}

private fun sizeLabel(bytes: Long): String? {
    if (bytes <= 0) return null
    val mb = bytes / 1048576.0
    return if (mb >= 1024) "%.1f GB".format(mb / 1024) else "%.0f MB".format(mb)
}

/** One channel in the list: its title, its handle, and a way to drop it. */
@Composable
private fun TelegramChannelRow(
    title: String,
    handle: String,
    onOpen: () -> Unit,
    onRemove: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
            .clickable(onClick = onOpen)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            Icons.Filled.Send,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                handle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
        IconButton(onClick = onRemove) {
            Icon(
                Icons.Filled.Delete,
                contentDescription = tr("Remove channel"),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun TelegramChannelVideos(
    channel: String,
    title: String,
    onBack: () -> Unit,
    onTitle: (String) -> Unit,
) {
    val context = LocalContext.current
    val app = LocalContext.current.applicationContext as HikariApp
    var videos by remember(channel) { mutableStateOf<List<TelegramVideo>?>(null) }
    var failed by remember(channel) { mutableStateOf(false) }
    var loadingMore by remember(channel) { mutableStateOf(false) }
    var reachedEnd by remember(channel) { mutableStateOf(false) }
    var unpublished by remember(channel) { mutableStateOf(0) }
    var posts by remember(channel) { mutableStateOf(0) }
    var pageTitle by remember(channel) { mutableStateOf<String?>(null) }
    // The account path, when there is one.
    var tdVideos by remember(channel) { mutableStateOf<List<Td.ChatVideo>?>(null) }
    var tdChatId by remember(channel) { mutableStateOf<Long?>(null) }
    // Server-side totals for the account path ("216 photos · 3783 videos").
    var counts by remember(channel) { mutableStateOf<Pair<Int?, Int?>?>(null) }
    var tdMore by remember(channel) { mutableStateOf(false) }
    var tdCursor by remember(channel) { mutableStateOf(0L) }
    val scope = rememberCoroutineScope()
    var viewKey by rememberSaveable { mutableStateOf(TgView.LIST.key) }
    val view = TgView.fromKey(viewKey)
    LaunchedEffect(Unit) { viewKey = TgView.fromKey(app.store.telegramView()).key }

    // Hoisted strings: the loading ones run outside composition.
    val errText = tr("Telegram did not answer. Check your connection and try again.")
    val emptyText = tr("This chat has no video posts on its public page.")
    // The honest version of the empty state: the posts ARE there, the FILES are
    // not published to anonymous visitors.
    val withheldText = tr(
        "Telegram's public page for this channel lists its posts but not the video " +
            "files — it shows them as \"view in Telegram\" only, which is what it " +
            "does for large uploads and for channels with saving restricted. Sign " +
            "in to Telegram above and they play here with your own account."
    )
    // …and the one for a chat whose page carries no posts at all.
    val noPreviewText = tr(
        "Telegram gives a browser no preview of this group — its web page has no " +
            "posts in it — so only your own account can read it. Sign in to " +
            "Telegram above and its videos play here."
    )
    val walkedText = tr(
        "No videos in the newest messages. A chat with a lot of talk can have its " +
            "videos further back — look further back to keep going."
    )
    val lookedThroughText = tr("No video anywhere in this chat.")

    /** Continue the account walk from the page it last stopped at. */
    fun walkMoreAccount() {
        val id = tdChatId ?: return
        if (loadingMore) return
        loadingMore = true
        scope.launch {
            val walk = withContext(Dispatchers.IO) {
                walkChatVideos(id, tdCursor, TD_MORE_WALK, TD_PAGE)
            }
            loadingMore = false
            val current = tdVideos.orEmpty()
            val fresh = walk.videos.filterNot { v -> current.any { it.messageId == v.messageId } }
            tdCursor = walk.cursor
            tdMore = walk.more
            if (fresh.isNotEmpty()) tdVideos = current + fresh
        }
    }

    suspend fun loadFirstPage() {
        val ctx = context.applicationContext
        runCatching { Td.init(ctx) }
        var account: TgWalk? = null
        if (Td.isSignedIn()) {
            val chat = withContext(Dispatchers.IO) {
                runCatching { Td.publicChat(channel) }.getOrNull()
                    ?: runCatching { Td.joinedChat(channel) }.getOrNull()
            }
            if (chat != null) {
                tdChatId = chat.first
                counts = withContext(Dispatchers.IO) {
                    runCatching { Td.chatMediaCounts(chat.first) }.getOrNull()
                }
                val walk = withContext(Dispatchers.IO) {
                    walkChatVideos(chat.first, 0L, TD_FIRST_WALK, TD_PAGE)
                }
                account = walk
                tdCursor = walk.cursor
                tdMore = walk.more
                if (walk.videos.isNotEmpty()) {
                    tdVideos = walk.videos
                    chat.second.takeIf { it.isNotBlank() && it != channel }?.let(onTitle)
                    return
                }
            }
        }
        val page = withContext(Dispatchers.IO) { TelegramWeb.loadPage(channel) }
        if (page == null) {
            if (account != null) {
                // The account knows the chat; only the web preview failed.
                tdVideos = emptyList()
                return
            }
            failed = true
            return
        }
        pageTitle = page.title
        videos = page.videos
        unpublished = page.unpublished
        posts = page.posts
        if (account != null && page.videos.isEmpty()) tdVideos = emptyList()
    }

    LaunchedEffect(channel) { loadFirstPage() }

    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 6.dp, end = 16.dp, top = 10.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = tr("Back"),
                )
            }
            Column(Modifier.weight(1f)) {
                Text(
                    // A chat added before its real name could be read was stored
                    // under its @handle; the page's metadata (and the account)
                    // know better, so the header uses that instead.
                    if (title == channel) pageTitle?.takeIf { it.isNotBlank() } ?: title else title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    counts?.let { (photos, vide) ->
                        listOfNotNull(
                            photos?.let { "$it " + tr("photos") },
                            vide?.let { "$it " + tr("videos") },
                        ).joinToString(" · ").takeIf { it.isNotBlank() }
                    } ?: tdVideos?.let { (it.size.toString() + " " + tr("videos")) }
                    ?: videos?.let { (it.size.toString() + " " + tr("videos")) }
                    ?: channel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        when {
            failed -> EmptyState(
                title = tr("Nothing came back"),
                subtitle = errText,
                actionLabel = tr("Try again"),
                action = {
                    failed = false
                    videos = null
                    tdVideos = null
                    scope.launch { loadFirstPage() }
                },
            )

            // The account path is showing: the public page has these posts but
            // will not publish their files, or has no preview at all.
            tdVideos != null -> {
                val list = tdVideos.orEmpty()
                if (list.isEmpty()) {
                    EmptyState(
                        title = tr("No videos here"),
                        subtitle = if (tdMore) walkedText else lookedThroughText,
                        actionLabel = if (tdMore) tr("Look further back") else null,
                        action = if (tdMore) ({ walkMoreAccount() }) else null,
                    )
                } else {
                    ChatVideoCollection(
                        videos = list,
                        view = view,
                        onPlay = { playTdVideo(context, it) },
                        keeperKey = "tgChannelGrid:$channel",
                    ) {
                        item(key = "telegram-channel-td-more") {
                            if (tdMore) {
                                TextButton(
                                    enabled = !loadingMore,
                                    onClick = { walkMoreAccount() },
                                ) {
                                    Text(if (loadingMore) tr("Loading…") else tr("Load older"))
                                }
                            } else {
                                Text(
                                    tr("That is the oldest post in this chat."),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(12.dp),
                                )
                            }
                        }
                    }
                }
            }

            videos == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }

            videos.orEmpty().isEmpty() -> EmptyState(
                title = tr("No videos here"),
                subtitle = when {
                    posts == 0 -> noPreviewText
                    unpublished > 0 -> withheldText
                    else -> emptyText
                },
            )

            else -> {
                val list = videos.orEmpty()
                LazyColumn(
                    state = com.hikari.app.ui.components.keptListState("tgChannel:$channel"),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 12.dp,
                        end = 12.dp,
                        top = 4.dp,
                        bottom = LocalTaskbarInset.current + 16.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(list, key = { it.channel + "/" + it.messageId }) { video ->
                        TelegramVideoRow(video) { playTelegramVideo(context, video) }
                    }
                    item(key = "telegram-more") {
                        if (reachedEnd) {
                            Text(
                                tr("That is the end of this channel's public page."),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(12.dp),
                            )
                        } else {
                            TextButton(
                                enabled = !loadingMore,
                                onClick = {
                                    val last = list.lastOrNull() ?: return@TextButton
                                    loadingMore = true
                                    scope.launch {
                                        val page = withContext(Dispatchers.IO) {
                                            TelegramWeb.load(channel, before = last.messageId)
                                        }
                                        loadingMore = false
                                        val older = page?.second.orEmpty().filterNot { v ->
                                            list.any { it.messageId == v.messageId }
                                        }
                                        if (older.isEmpty()) {
                                            reachedEnd = true
                                        } else {
                                            videos = list + older
                                        }
                                    }
                                },
                            ) {
                                Text(if (loadingMore) tr("Loading…") else tr("Load older"))
                            }
                        }
                    }
                }
            }
        }
    }
}

/** How many messages one page of the account walk asks for. */
private const val TD_PAGE = 60

/** Pages walked before the first screen is drawn (4 × 60 = 240 messages). */
private const val TD_FIRST_WALK = 4

private const val TD_MORE_WALK = 2

/** What one walk of a chat's history found (see [walkChatVideos]). */
private data class TgWalk(val videos: List<Td.ChatVideo>, val more: Boolean, val cursor: Long)

private suspend fun walkChatVideos(
    chatId: Long,
    from: Long,
    pages: Int,
    perPage: Int,
): TgWalk {
    val found = ArrayList<Td.ChatVideo>()
    var cursor = from
    var more = false
    var walked = 0
    while (walked < pages) {
        val page = Td.chatVideosPage(chatId, cursor, perPage)
        walked++
        if (page.nextCursor == 0L) {
            // An empty page is the end of the history.
            more = false
            break
        }
        cursor = page.nextCursor
        more = page.more
        if (page.videos.isNotEmpty()) {
            found += page.videos
            break
        }
        if (!page.more) break
    }
    return TgWalk(found, more, cursor)
}

/** One public channel video: its still, its title, when it was posted. */
@Composable
private fun TelegramVideoRow(video: TelegramVideo, onPlay: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
            .clickable(onClick = onPlay)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(104.dp)
                .height(60.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surface),
            contentAlignment = Alignment.Center,
        ) {
            if (!video.posterUrl.isNullOrBlank()) {
                PosterImage(
                    model = video.posterUrl,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            } else {
                Icon(
                    Icons.Filled.PlayArrow,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                video.title,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            val meta = listOfNotNull(
                video.dateLabel,
                video.duration?.takeIf { it.isNotBlank() },
            ).joinToString(" · ")
            if (meta.isNotBlank()) {
                Text(
                    meta,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
        Icon(
            Icons.Filled.PlayArrow,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
        )
    }
}

private fun playTdVideo(context: android.content.Context, video: Td.ChatVideo) {
    // Tap tracer: if the player never opens, this line says whether the tap
    // even arrived (compare with the "player would not open" line below).
    Logs.log("Telegram", "play tap fileId=" + video.fileId + " chat=" + video.chatId + " msg=" + video.messageId)
    runCatching { Td.prewarm(video.fileId) }
    val sources = JSONArray().put(
        JSONObject()
            .put("name", "Telegram")
            .put("url", TdFileDataSource.uriFor(video.fileId, video.chatId, video.messageId))
            // Marks the source as "already local" so the player goes straight to
            // ExoPlayer: there is no URL to probe and no CDN to fail over from.
            .put("local", true)
            .put("isM3u8", false)
            .put("isMpd", false)
            .put("subtitles", JSONArray())
    )
    val opened = runCatching {
        context.startActivity(
            Intent(context, com.hikari.app.player.PlayerActivity::class.java).apply {
                putExtra("title", video.title)
                putExtra("sources", sources.toString())
            }
        )
    }
    if (opened.isFailure) {
        Logs.log("Telegram", "player would not open: " + (opened.exceptionOrNull()?.message ?: "unknown"))
        Toast.makeText(context, I18n.t("Couldn't open the player"), Toast.LENGTH_SHORT).show()
    }
}

/**
 * Play a public channel's video: Telegram's own CDN URL, straight into the same
 * player, with the headers its CDN expects.
 */
private fun playTelegramVideo(context: android.content.Context, video: TelegramVideo) {
    Logs.log("Telegram", "play tap url=" + video.url.take(160))
    val headers = JSONObject()
        .put("User-Agent", Http.UA)
        // Telegram's CDN answers a bare request; the referer keeps it looking
        // like the web preview the URL was read from.
        .put("Referer", "https://t.me/")
    val sources = JSONArray().put(
        JSONObject()
            .put("name", "Telegram")
            .put("url", video.url)
            .put("headers", headers)
            .put("isM3u8", video.url.contains(".m3u8", true))
            .put("isMpd", false)
            .put("subtitles", JSONArray())
    )
    // Same never-silent rule as [playTdVideo] above: a tap that cannot open
    // the player says so instead of doing nothing.
    val opened = runCatching {
        context.startActivity(
            Intent(context, com.hikari.app.player.PlayerActivity::class.java).apply {
                putExtra("title", video.title)
                putExtra("sources", sources.toString())
            }
        )
    }
    if (opened.isFailure) {
        Logs.log("Telegram", "player would not open: " + (opened.exceptionOrNull()?.message ?: "unknown"))
        Toast.makeText(context, I18n.t("Couldn't open the player"), Toast.LENGTH_SHORT).show()
    }
}
