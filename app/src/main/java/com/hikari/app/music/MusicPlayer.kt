package com.hikari.app.music

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.hikari.app.data.Logs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

@UnstableApi
object MusicPlayer {
    data class State(
        val queue: List<MSong> = emptyList(),
        val index: Int = -1,
        val playing: Boolean = false,
        val buffering: Boolean = false,
        val shuffle: Boolean = false,
        val repeat: Int = Player.REPEAT_MODE_OFF,
        val error: String? = null,
        val sourceLabel: String = "YouTube",
    ) {
        val song: MSong? get() = queue.getOrNull(index)
    }

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state

    private var exo: ExoPlayer? = null
    private var appContext: Context? = null
    private var controller: Any? = null
    private var radio = false
    private var radioBusy = false
    private var radioSeedId: String? = null
    private var recordedPlayId: String? = null

    private val retryCount = HashMap<String, Int>()
    private var userPickedId: String? = null
    private var autoSkipTarget: String? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var stallJob: Job? = null
    private var retryJob: Job? = null
    private var xfadeJob: Job? = null
    private var bgUpgradeJob: Job? = null
    private val upgradedLabels = java.util.concurrent.ConcurrentHashMap<String, String>()
    private val upgradedIds = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()
    private const val TAG = "HikariMusic"

    private const val STALL_MS = 9_000L

    // First buffer of a fresh pick includes the whole resolve chain
    // (Qobuz/JioSaavn search -> YouTube race -> mirrors), which can
    // legitimately take well over 9 s on a slow network. Killing that
    // resolve at 9 s restarted it from zero, forever — the perpetual
    // "Loading..." screen. A mid-song stall (position > 0) still uses 9 s.
    private const val INITIAL_STALL_MS = 40_000L
    private const val MAX_PICKED_RETRIES = 6

    private val okHttp: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .followRedirects(true)
            .followSslRedirects(true)
            .retryOnConnectionFailure(true)
            // Music playback goes direct: a Wi-Fi/system HTTP proxy that
            // refuses CONNECT tunnels to googlevideo ("Unexpected response
            // code for CONNECT: 403", log 204) must not sit in the audio
            // path. Other resolvers keep their own clients.
            .proxy(java.net.Proxy.NO_PROXY)
            .connectionPool(okhttp3.ConnectionPool(12, 5, TimeUnit.MINUTES))
            .dispatcher(
                okhttp3.Dispatcher().apply {
                    maxRequests = 48
                    maxRequestsPerHost = 16
                },
            )
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .dns(com.hikari.app.net.DohDns)
            .build()
    }

    /** A song the user did not pick (it came up by itself) is skipped after this many failed tries. */
    private const val SKIP_AFTER = 4

    private val listener = object : Player.Listener {
        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val id = mediaItem?.mediaId
            if (reason != Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) {
                if (id != null && id == autoSkipTarget) autoSkipTarget = null else userPickedId = id
            }
            // A song that ended by itself is done: its failure counters reset
            // here (and only here). Clearing them on READY used to resurrect a
            // dying ~1 MB stream forever — play 50 s, die, count resets, repeat.
            val finishedId = recordedPlayId
            if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO && finishedId != null) {
                retryCount.remove(finishedId)
                MusicApi.markPlayed(finishedId)
            }
            recordedPlayId = null
            // Pre-warm the next song in queue for zero-delay skips.
            val q = _state.value.queue
            val nextIdx = (exo?.currentMediaItemIndex ?: -1) + 1
            if (nextIdx in q.indices) {
                runCatching { MusicApi.prefetchUpcoming(q[nextIdx].id) }
            }
            publish()
            maybeMoreRadio()
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) = publish()
        override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) = publish()
        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) = publish()
        override fun onRepeatModeChanged(repeatMode: Int) = publish()
        override fun onTracksChanged(tracks: Tracks) = publish()

        override fun onPlaybackStateChanged(playbackState: Int) {
            if (playbackState == Player.STATE_ENDED) {
                _state.value.song?.id?.let { doneId ->
                    retryCount.remove(doneId)
                    MusicApi.markPlayed(doneId)
                }
            }
            if (playbackState == Player.STATE_READY) {
                // Deliberately NO retryCount.clear() / markPlayed here: READY
                // fires as soon as playback starts, so clearing on READY reset
                // the failure counters of a stream that then died again at
                // ~50 s — an endless die/retry loop that never reached the
                // skip/error limit. Counters reset on natural completion
                // (transition/ENDED above) or on an explicit fresh pick.
                _state.value = _state.value.copy(error = null)
                val currentSong = _state.value.song
                if (currentSong != null) {
                    if (recordedPlayId != currentSong.id) {
                        recordedPlayId = currentSong.id
                        MusicStore.recordPlay(currentSong)
                    }
                    // Instant-start background FLAC upgrade: YouTube plays immediately, then smoothly upgrades if a verified full-length FLAC exists.
                    maybeBackgroundUpgradeToHiRes(currentSong)
                }
            }
            if (playbackState == Player.STATE_BUFFERING) armStall() else stallJob?.cancel()
            publish()
        }

        override fun onPlayerError(error: PlaybackException) {
            stallJob?.cancel()
            Logs.logError(TAG, "player error " + error.errorCodeName, error)
            handleError()
        }
    }

    fun player(ctx: Context): ExoPlayer {
        exo?.let { return it }
        val app = ctx.applicationContext
        appContext = app
        MusicStore.ensure(app)
        val baseHttp = OkHttpDataSource.Factory(okHttp)
        val baseFactory = DefaultDataSource.Factory(app, baseHttp)
        val sources = DataSource.Factory { MusicDataSource(baseFactory.createDataSource()) }
        val mediaFactory = DefaultMediaSourceFactory(sources)
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(15_000, 60_000, 350, 800)
            .setBackBuffer(15_000, true)
            .build()
        val builder = ExoPlayer.Builder(app)
            .setMediaSourceFactory(mediaFactory)
            .setLoadControl(loadControl)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build(),
                true,
            )
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
        val p = builder.build()
        p.addListener(listener)
        exo = p
        runCatching {
            val sid = p.audioSessionId
            Logs.log(TAG, "audio session at build: $sid (unset=${C.AUDIO_SESSION_ID_UNSET})")
            if (sid != C.AUDIO_SESSION_ID_UNSET) StudioEqEngine.attach(app, sid)
        }
        p.addListener(object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                Logs.log(TAG, "audio session changed: $audioSessionId")
                runCatching { StudioEqEngine.attach(app, audioSessionId) }
            }
        })
        runCatching {
            StudioEqEngine.ensureStarted(app)
            StudioEqEngine.setStudioRefine(
                VxSettings.studioRefine(app),
                VxSettings.studioRefineProfile(app),
            )
        }
        startXfadeLoop(app, p)
        return p
    }

    /** Silently searches verified full-length FLAC while YouTube is already playing, then seamlessly swaps at the exact timestamp. */
    private fun maybeBackgroundUpgradeToHiRes(song: MSong) {
        val app = appContext ?: return
        if (!VxSettings.instantHiRes(app)) return
        if (song.id in upgradedIds) return
        val prefQ = runCatching { VxQuality.streamQuality(app) }.getOrDefault(VxQuality.MAX_HI_RES)
        if (prefQ == VxQuality.YOUTUBE) return
        if (song.title.isBlank() || song.artist.isBlank()) return
        val curMime = exo?.audioFormat?.sampleMimeType.orEmpty()
        if (curMime.contains("flac", ignoreCase = true)) {
            upgradedIds.add(song.id)
            return
        }
        bgUpgradeJob?.cancel()
        val targetId = song.id
        bgUpgradeJob = scope.launch(Dispatchers.IO) {
            val stream = runCatching {
                VxLosslessApi.resolveStreamBlocking(
                    title = song.title,
                    artist = song.artist,
                    durationSec = song.durationSec.takeIf { it > 0 },
                    album = song.album.takeIf { it.isNotBlank() },
                    preferred = prefQ,
                )
            }.getOrNull() ?: return@launch
            if (!stream.mimeType.contains("flac", ignoreCase = true)) return@launch
            val label = "Qobuz • FLAC ${stream.bitDepth}-bit/${String.format(java.util.Locale.US, "%.1f", stream.samplingRate)}kHz"
            kotlinx.coroutines.withContext(Dispatchers.Main.immediate) {
                val p = exo ?: return@withContext
                val activeSong = _state.value.song ?: return@withContext
                if (activeSong.id != targetId || p.playbackState == Player.STATE_ENDED) return@withContext
                val idx = p.currentMediaItemIndex
                if (idx !in _state.value.queue.indices) return@withContext
                val posMs = p.currentPosition.coerceAtLeast(0L)
                val wasPlaying = p.playWhenReady
                upgradedIds.add(targetId)
                upgradedLabels[targetId] = label
                Logs.log(TAG, "background Hi-Res upgrade ready for ${song.title} @ ${posMs}ms -> $label")
                // Quick micro fade-out/in so the seamless swap feels invisible
                val origVol = p.volume.coerceIn(0.05f, 1f)
                p.volume = (origVol * 0.25f)
                try {
                    val meta = MediaMetadata.Builder()
                        .setTitle(song.title)
                        .setArtist(song.artist)
                        .apply {
                            if (song.album.isNotBlank()) setAlbumTitle(song.album)
                            if (song.thumb.isNotBlank()) setArtworkUri(Uri.parse(MusicApi.hq(song.thumb, 512)))
                        }
                        .build()
                    val upgradedItem = MediaItem.Builder()
                        .setMediaId(song.id)
                        .setUri(stream.url)
                        .setMediaMetadata(meta)
                        .build()
                    p.replaceMediaItem(idx, upgradedItem)
                    p.seekTo(idx, posMs)
                    p.prepare()
                    if (wasPlaying) p.play()
                    publish()
                    delay(180)
                } finally {
                    p.volume = origVol
                }
            }
        }
    }

    private fun startXfadeLoop(app: Context, p: ExoPlayer) {
        xfadeJob?.cancel()
        xfadeJob = scope.launch {
            while (true) {
                delay(500)
                val pl = exo ?: break
                if (pl !== p) break
                runCatching {
                    val on = VxSettings.crossfade(app)
                    val secs = VxSettings.xfadeSecs(app).coerceIn(1, 12)
                    if (!on) {
                        if (pl.volume < 1f) pl.volume = 1f
                    } else {
                        val dur = pl.duration
                        val pos = pl.currentPosition
                        if (dur > 0 && pl.playWhenReady && dur != C.TIME_UNSET) {
                            val remain = dur - pos
                            if (remain <= secs * 1000L && remain > 0) {
                                val f = (remain.toFloat() / (secs * 1000f)).coerceIn(0f, 1f)
                                pl.volume = (f * f).coerceIn(0.05f, 1f)
                            } else if (pl.volume < 1f) {
                                pl.volume = (pl.volume + 0.12f).coerceAtMost(1f)
                            }
                        }
                    }
                }
            }
        }
    }

    fun init(ctx: Context) {
        player(ctx)
    }

    private fun bindService() {
        if (controller != null) return
        val app = appContext ?: return
        runCatching {
            val token = SessionToken(app, ComponentName(app, MusicService::class.java))
            controller = MediaController.Builder(app, token).buildAsync()
        }
    }

    private fun item(s: MSong): MediaItem {
        val meta = MediaMetadata.Builder()
            .setTitle(s.title)
            .setArtist(s.artist)
        if (s.album.isNotBlank()) meta.setAlbumTitle(s.album)
        if (s.thumb.isNotBlank()) meta.setArtworkUri(Uri.parse(MusicApi.hq(s.thumb, 512)))
        return MediaItem.Builder()
            .setMediaId(s.id)
            .setUri("hikarimusic://s/" + s.id)
            .setMediaMetadata(meta.build())
            .build()
    }

    private fun buildLiveSourceLabel(p: ExoPlayer): String {
        val activeId = _state.value.song?.id
        if (activeId != null) {
            upgradedLabels[activeId]?.let { return it }
        }
        val desc = MusicApi.descriptorForUrl(MusicApi.lastStreamUrl)
        val af = p.audioFormat
        val provider = desc?.provider ?: when {
            MusicApi.lastSource.contains("Qobuz", true) || MusicApi.lastSource.contains("FLAC", true) -> "Qobuz"
            MusicApi.lastSource.contains("JioSaavn", true) -> "JioSaavn"
            MusicApi.lastSource.contains("Mirror", true) -> "YouTube Mirror"
            else -> "YouTube"
        }
        val mime = af?.sampleMimeType?.lowercase().orEmpty()
        val codecFromPlayer = when {
            mime.contains("flac") -> "FLAC"
            mime.contains("opus") -> "Opus"
            mime.contains("mp4a") || mime.contains("aac") -> "AAC"
            mime.contains("mpeg") -> "MP3"
            mime.contains("vorbis") -> "Vorbis"
            else -> desc?.codec?.takeIf { it.isNotBlank() }.orEmpty()
        }
        val playerBitrate = af?.let { f ->
            val raw = if (f.averageBitrate > 0) f.averageBitrate else f.bitrate
            if (raw > 0) (raw + 500) / 1000 else 0
        } ?: 0
        val kbps = if (desc != null && desc.bitrateKbps > 0) desc.bitrateKbps else playerBitrate
        if (codecFromPlayer.contains("FLAC", true)) {
            val srKhz = if (af != null && af.sampleRate > 0) String.format(java.util.Locale.US, "%.1f", af.sampleRate / 1000.0) else null
            val flacDetail = desc?.codec?.takeIf { it.contains("FLAC", true) }
                ?: if (srKhz != null) "FLAC ${srKhz}kHz" else "FLAC"
            return "$provider • $flacDetail"
        }
        if (codecFromPlayer.isNotBlank()) {
            val kbpsTag = if (kbps > 0) " ${kbps}kbps" else ""
            return "$provider • $codecFromPlayer$kbpsTag"
        }
        return MusicApi.lastSource
    }

    private fun publish() {
        val p = exo ?: return
        val st = _state.value
        val idx = if (st.queue.isEmpty()) -1 else p.currentMediaItemIndex.coerceIn(0, st.queue.lastIndex)
        val ps = p.playbackState
        val label = if (ps == Player.STATE_READY || p.audioFormat != null) {
            buildLiveSourceLabel(p)
        } else {
            MusicApi.lastSource
        }
        _state.value = st.copy(
            index = idx,
            playing = p.playWhenReady && ps != Player.STATE_ENDED && ps != Player.STATE_IDLE,
            buffering = ps == Player.STATE_BUFFERING,
            shuffle = p.shuffleModeEnabled,
            repeat = p.repeatMode,
            sourceLabel = label,
        )
    }

    /** Immediately switches the active track to the newly chosen streaming quality at the current position. */
    fun reloadCurrentForQualityChange() {
        scope.launch {
            val p = exo ?: return@launch
            val st = _state.value
            val song = st.song ?: return@launch
            val idx = p.currentMediaItemIndex.takeIf { it in st.queue.indices } ?: return@launch
            val pos = p.currentPosition.coerceAtLeast(0L)
            val resumePlay = p.playWhenReady || st.playing
            retryJob?.cancel()
            stallJob?.cancel()
            bgUpgradeJob?.cancel()
            upgradedIds.remove(song.id)
            upgradedLabels.remove(song.id)
            retryCount.remove(song.id)
            MusicApi.resetAttempts(song.id)
            MusicApi.clearStreamCache()
            _state.value = _state.value.copy(error = null, buffering = true, sourceLabel = "Switching quality…")
            p.stop()
            p.seekTo(idx, pos)
            p.prepare()
            if (resumePlay) p.play()
        }
    }

    private fun armStall() {
        stallJob?.cancel()
        val started = (exo?.currentPosition ?: 0L) > 0L
        val wait = if (started) STALL_MS else INITIAL_STALL_MS
        stallJob = scope.launch {
            delay(wait)
            val p = exo ?: return@launch
            if (p.playbackState == Player.STATE_BUFFERING && p.playWhenReady) {
                Logs.log(TAG, "still loading after " + (wait / 1000) + "s, asking again")
                handleError()
            }
        }
    }

    private fun restartCurrent() {
        val p = exo ?: return
        val idx = p.currentMediaItemIndex
        val pos = p.currentPosition.coerceAtLeast(0L)
        p.stop()
        p.seekTo(idx, pos)
        p.prepare()
        p.play()
    }

    private fun retryDelay(n: Int): Long = when {
        n <= 1 -> 0L
        n == 2 -> 400L
        n == 3 -> 1_000L
        else -> 2_000L
    }

    private fun handleError() {
        val p = exo ?: return
        val id = p.currentMediaItem?.mediaId ?: return
        MusicApi.invalidate(id)
        val n = (retryCount[id] ?: 0) + 1
        retryCount[id] = n
        val next = p.nextMediaItemIndex
        // Auto-queued tracks skip after SKIP_AFTER; user-picked tracks try every stage
        // cleanly (up to MAX_PICKED_RETRIES) instead of hanging forever at "Loading...".
        if (id != userPickedId && next != C.INDEX_UNSET && n > SKIP_AFTER) {
            retryCount.remove(id)
            val title = _state.value.song?.title.orEmpty()
            _state.value = _state.value.copy(
                error = if (title.isBlank()) "Couldn't play this song" else "Couldn't play " + title,
            )
            autoSkipTarget = p.getMediaItemAt(next).mediaId
            p.seekToNextMediaItem()
            p.prepare()
            p.play()
            return
        }
        if (n > MAX_PICKED_RETRIES) {
            retryCount.remove(id)
            val title = _state.value.song?.title.orEmpty()
            _state.value = _state.value.copy(
                buffering = false,
                playing = false,
                error = if (title.isBlank()) "No working audio source right now — tap to retry"
                else "Couldn't load $title from available servers",
            )
            runCatching { p.stop() }
            return
        }
        Logs.log(TAG, "retry " + n + " for " + id)
        retryJob?.cancel()
        retryJob = scope.launch {
            delay(retryDelay(n))
            val cur = exo ?: return@launch
            if (cur.currentMediaItem?.mediaId == id && cur.playWhenReady) restartCurrent()
        }
    }

    // ------------------------------------------------------------------ radio (auto-continue)

    private fun loadRadio(seed: MSong) {
        radioBusy = true
        radioSeedId = seed.id
        scope.launch {
            val list = runCatching { MusicApi.radio(seed.id) }.getOrNull().orEmpty()
            val p = exo
            if (p != null && radio && radioSeedId == seed.id) {
                val have = _state.value.queue.map { it.id }.toSet()
                val add = list.filter { it.id !in have }
                if (add.isNotEmpty()) {
                    p.addMediaItems(add.map { item(it) })
                    _state.value = _state.value.copy(queue = _state.value.queue + add)
                }
            }
            if (radioSeedId == seed.id) radioBusy = false
        }
    }

    private fun maybeMoreRadio() {
        val st = _state.value
        if (radio && !radioBusy && st.queue.isNotEmpty() && st.index >= st.queue.size - 2) {
            loadRadio(st.queue.last())
        }
    }

    // ------------------------------------------------------------------ commands (main thread)

    fun playQueue(ctx: Context, songs: List<MSong>, start: Int = 0, shuffle: Boolean = false, asRadio: Boolean = false) {
        if (songs.isEmpty()) return
        val p = player(ctx)
        bindService()
        radio = asRadio
        radioBusy = false
        radioSeedId = if (asRadio) songs[start.coerceIn(0, songs.lastIndex)].id else null
        recordedPlayId = null
        retryCount.clear()
        retryJob?.cancel()
        val first = start.coerceIn(0, songs.lastIndex)
        userPickedId = songs[first].id
        autoSkipTarget = null
        MusicApi.resetAttempts(songs[first].id)
        _state.value = _state.value.copy(queue = songs, index = first, error = null)
        p.shuffleModeEnabled = shuffle
        p.setMediaItems(songs.map { item(it) }, first, 0L)
        p.prepare()
        p.play()
        // Pre-warm the second song while the first starts buffering.
        if (first + 1 in songs.indices) {
            runCatching { MusicApi.prefetchUpcoming(songs[first + 1].id) }
        }
        publish()
        if (asRadio) loadRadio(songs[first])
    }

    fun playSong(ctx: Context, song: MSong) = playQueue(ctx, listOf(song), 0, false, true)

    fun playNext(ctx: Context, song: MSong) {
        val p = player(ctx)
        val st = _state.value
        if (st.queue.isEmpty()) {
            playSong(ctx, song)
            return
        }
        val at = (st.index + 1).coerceIn(0, st.queue.size)
        p.addMediaItem(at, item(song))
        _state.value = st.copy(queue = st.queue.toMutableList().apply { add(at, song) })
    }

    fun addToQueue(ctx: Context, song: MSong) {
        val p = player(ctx)
        val st = _state.value
        if (st.queue.isEmpty()) {
            playSong(ctx, song)
            return
        }
        p.addMediaItem(item(song))
        _state.value = st.copy(queue = st.queue + song)
    }

    fun removeAt(index: Int) {
        val p = exo ?: return
        val st = _state.value
        if (index !in st.queue.indices || st.queue.size <= 1) return
        p.removeMediaItem(index)
        _state.value = st.copy(queue = st.queue.toMutableList().apply { removeAt(index) })
        publish()
    }

    fun jumpTo(index: Int) {
        val p = exo ?: return
        if (index !in _state.value.queue.indices) return
        retryCount.clear()
        retryJob?.cancel()
        recordedPlayId = null
        userPickedId = _state.value.queue[index].id
        autoSkipTarget = null
        MusicApi.resetAttempts(_state.value.queue[index].id)
        _state.value = _state.value.copy(error = null)
        p.seekTo(index, 0L)
        p.prepare()
        p.play()
    }

    fun togglePlay() {
        val p = exo ?: return
        if (p.playbackState == Player.STATE_ENDED) {
            p.seekTo(0, 0L)
            p.play()
        } else if (p.playWhenReady && p.playbackState != Player.STATE_IDLE) {
            p.pause()
        } else {
            if (p.playbackState == Player.STATE_IDLE) {
                retryCount.clear()
                _state.value = _state.value.copy(error = null)
                p.currentMediaItem?.mediaId?.let { MusicApi.resetAttempts(it) }
                p.prepare()
            }
            p.play()
        }
    }

    fun pause() {
        exo?.pause()
    }

    fun next() {
        val p = exo ?: return
        if (p.hasNextMediaItem()) p.seekToNextMediaItem()
    }

    fun previous() {
        val p = exo ?: return
        if (p.currentPosition > 3000 || !p.hasPreviousMediaItem()) p.seekTo(0L) else p.seekToPreviousMediaItem()
    }

    fun seekTo(ms: Long) {
        exo?.seekTo(ms.coerceAtLeast(0L))
    }

    fun toggleShuffle() {
        val p = exo ?: return
        p.shuffleModeEnabled = !p.shuffleModeEnabled
    }

    fun cycleRepeat() {
        val p = exo ?: return
        p.repeatMode = when (p.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
    }

    fun songFor(id: String): MSong? = _state.value.queue.firstOrNull { it.id == id }

    fun position(): Long = exo?.currentPosition ?: 0L

    fun duration(fallbackSec: Int): Long {
        val d = exo?.duration ?: C.TIME_UNSET
        return if (d == C.TIME_UNSET || d <= 0L) fallbackSec * 1000L else d
    }

    fun clearError() {
        _state.value = _state.value.copy(error = null)
    }
}
