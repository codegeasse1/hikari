package com.hikari.app.player

import android.os.SystemClock
import androidx.media3.common.C
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.common.TrackSelectionParameters
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.common.text.Cue
import androidx.media3.common.text.CueGroup

/**
 * Exposes an [MpvEngine] as a media3 [Player].
 *
 * The whole Hikari player UI — PlayerView + PlayerControlView (play, pause,
 * ±10s, time bar, time labels, buffering spinner), the SubtitleView with all
 * styling/positioning, auto-rotate on video size, the shutter hiding on first
 * frame — only speaks the media3 `Player` API. Instead of forking any of
 * that for the mpv engine, this bridge answers it from mpv state and fans
 * translated mpv events out to whoever registered (PlayerView registers
 * itself via [addListener] exactly like it does on ExoPlayer).
 *
 * Method calls the controller makes (play/pause/seek/speed/volume/track
 * selection) land on the live mpv instance. Everything not overridden is
 * answered by a headless ExoPlayer delegate that never gets a media item
 * (device info, audio attributes, empty timeline for prev/next, …).
 *
 * All calls are expected on the main thread (mpv posts its listener there,
 * and so does everything here).
 */
class MpvPlayerBridge(
    delegate: Player,
    private val engine: () -> MpvEngine?,
    private val host: Host,
) : ForwardingPlayer(delegate) {

    interface Host {
        fun mpvTracks(): Tracks
        fun mpvParams(): TrackSelectionParameters
        fun mpvApplyParams(p: TrackSelectionParameters)
        fun mpvSpeed(): Float
        fun mpvSetSpeed(s: Float)
        fun mpvVolume(): Float
        fun mpvSetVolume(v: Float)
        fun mpvIsLive(): Boolean
    }

    private val fanout = java.util.concurrent.CopyOnWriteArraySet<Player.Listener>()

    /** Set by [fireReady]; cleared by [reset]. */
    private var ready = false
    private var ended = false
    private var buffering = true
    private var lastState = Player.STATE_IDLE
    private var lastPlaying = false
    private var lastDurMs = 0L

    private class MpvTimeline(
        private val durMs: Long,
        private val seekable: Boolean,
    ) : Timeline() {
        override fun getWindowCount(): Int = if (durMs > 0L) 1 else 0
        override fun getWindow(windowIndex: Int, window: Window, defaultPositionProjectionUs: Long): Window =
            window.set(
                Window.SINGLE_WINDOW_UID,
                MediaItem.EMPTY,
                null,
                C.TIME_UNSET,
                C.TIME_UNSET,
                C.TIME_UNSET,
                seekable,
                !seekable,
                null,
                0L,
                durMs * 1000L,
                0,
                0,
                0L,
            )

        override fun getPeriodCount(): Int = if (durMs > 0L) 1 else 0
        override fun getPeriod(periodIndex: Int, period: Period, setIds: Boolean): Period =
            period.set(0, 0, 0, durMs * 1000L, 0L)

        override fun getIndexOfPeriod(uid: Any): Int = if (durMs > 0L && uid == 0) 0 else C.INDEX_UNSET
        override fun getUidOfPeriod(periodIndex: Int): Any = 0
    }

    override fun getCurrentTimeline(): Timeline {
        val d = runCatching { engine()?.state?.durMs ?: 0L }.getOrDefault(0L)
        if (d > 0L) {
            val seekable = runCatching { engine()?.state?.seekable != false }.getOrDefault(true)
            return MpvTimeline(d, seekable)
        }
        return super.getCurrentTimeline()
    }
    private var cueGroup: CueGroup = CueGroup(emptyList(), 0L)
    private var videoSize: VideoSize = VideoSize.UNKNOWN
    @Volatile
    private var pendingSeekMs: Long = -1L
    @Volatile
    private var pendingSeekUntilMs: Long = 0L

    /** New source: back to idle until mpv reports ready. */
    fun reset() {
        ready = false
        ended = false
        buffering = true
        pendingSeekMs = -1L
        pendingSeekUntilMs = 0L
        cueGroup = CueGroup(emptyList(), 0L)
        videoSize = VideoSize.UNKNOWN
        dispatchState()
    }

    // ---- transport ------------------------------------------------------

    override fun play() {
        ended = false
        runCatching { engine()?.play() }
        dispatchState()
    }

    override fun pause() {
        runCatching { engine()?.pause() }
        dispatchState()
    }

    override fun setPlayWhenReady(playWhenReady: Boolean) {
        if (playWhenReady) play() else pause()
    }

    override fun getPlayWhenReady(): Boolean =
        runCatching { engine()?.state?.playing == true }.getOrDefault(false)

    override fun isPlaying(): Boolean {
        val s = engine()?.state ?: return false
        return s.playing && !s.buffering && ready && !ended
    }

    override fun seekTo(positionMs: Long) {
        val target = positionMs.coerceAtLeast(0L)
        pendingSeekMs = target
        pendingSeekUntilMs = SystemClock.elapsedRealtime() + 2000L
        buffering = true
        runCatching { engine()?.seekTo(target) }
        clearCues()
        dispatchState()
    }

    override fun seekTo(mediaItemIndex: Int, positionMs: Long) {
        seekTo(positionMs)
    }

    override fun getSeekBackIncrement(): Long = 10_000L

    override fun getSeekForwardIncrement(): Long = 10_000L

    // ---- state ----------------------------------------------------------

    private fun computeState(): Int {
        if (ended) return Player.STATE_ENDED
        if (!ready) return Player.STATE_IDLE
        val s = engine()?.state
        if (s?.buffering == true || buffering) return Player.STATE_BUFFERING
        return Player.STATE_READY
    }

    override fun getPlaybackState(): Int = computeState()

    override fun getCurrentPosition(): Long {
        val pos = runCatching { engine()?.state?.posMs ?: 0L }.getOrDefault(0L)
        val pending = pendingSeekMs
        if (pending >= 0L && SystemClock.elapsedRealtime() < pendingSeekUntilMs) {
            if (kotlin.math.abs(pos - pending) <= 1500L) {
                pendingSeekMs = -1L
            } else {
                return pending
            }
        }
        return pos
    }

    override fun getDuration(): Long {
        val d = runCatching { engine()?.state?.durMs ?: 0L }.getOrDefault(0L)
        return if (d > 0L) d else C.TIME_UNSET
    }

    override fun getBufferedPosition(): Long {
        val s = runCatching { engine()?.state }.getOrNull() ?: return 0L
        val pos = s.posMs.coerceAtLeast(0L)
        val ahead = s.bufferedAheadMs.coerceAtLeast(0L)
        val raw = if (ahead > 0L) pos + ahead else pos
        val d = s.durMs
        return if (d > 0L) raw.coerceAtMost(d) else raw
    }

    override fun getBufferedPercentage(): Int {
        val d = runCatching { engine()?.state?.durMs ?: 0L }.getOrDefault(0L)
        if (d <= 0L) return 0
        return (getBufferedPosition() * 100L / d).toInt().coerceIn(0, 100)
    }

    override fun isCurrentMediaItemLive(): Boolean = host.mpvIsLive()

    override fun isCurrentMediaItemSeekable(): Boolean =
        runCatching { engine()?.state?.seekable != false }.getOrDefault(true)

    override fun getVideoSize(): VideoSize = videoSize

    override fun getCurrentCues(): CueGroup = cueGroup

    // ---- selection / speed / volume -------------------------------------

    override fun getCurrentTracks(): Tracks = host.mpvTracks()

    override fun getTrackSelectionParameters(): TrackSelectionParameters =
        host.mpvParams()

    override fun setTrackSelectionParameters(parameters: TrackSelectionParameters) {
        host.mpvApplyParams(parameters)
    }

    override fun getPlaybackParameters(): PlaybackParameters =
        PlaybackParameters(host.mpvSpeed())

    override fun setPlaybackParameters(playbackParameters: PlaybackParameters) {
        host.mpvSetSpeed(playbackParameters.speed)
    }

    override fun getVolume(): Float = host.mpvVolume()

    override fun setVolume(volume: Float) {
        host.mpvSetVolume(volume)
    }

    override fun getAvailableCommands(): Player.Commands =
        Player.Commands.EMPTY.buildUpon()
            .add(Player.COMMAND_PLAY_PAUSE)
            .add(Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM)
            .add(Player.COMMAND_SEEK_BACK)
            .add(Player.COMMAND_SEEK_FORWARD)
            .add(Player.COMMAND_GET_CURRENT_MEDIA_ITEM)
            .add(Player.COMMAND_GET_TIMELINE)
            .add(Player.COMMAND_GET_TRACKS)
            .add(Player.COMMAND_GET_TEXT)
            .add(Player.COMMAND_SET_SPEED_AND_PITCH)
            .build()

    // ---- listener fan-out (PlayerView lives here) ------------------------

    override fun addListener(listener: Player.Listener) {
        fanout.add(listener)
    }

    override fun removeListener(listener: Player.Listener) {
        fanout.remove(listener)
    }

    private fun each(block: (Player.Listener) -> Unit) {
        for (l in fanout) runCatching { block(l) }
    }

    private fun currentPwr(): Boolean = getPlayWhenReady()

    private fun dispatchState() {
        val s = computeState()
        val pwr = currentPwr()
        val playing = isPlaying()
        if (s != lastState) {
            lastState = s
            each { it.onPlaybackStateChanged(s) }
        }
        each { it.onPlayerStateChanged(pwr, s) }
        if (playing != lastPlaying) {
            lastPlaying = playing
            each { it.onIsPlayingChanged(playing) }
        }
        val d = runCatching { engine()?.state?.durMs ?: 0L }.getOrDefault(0L)
        if (d > 0L && d != lastDurMs) {
            lastDurMs = d
            each { it.onTimelineChanged(getCurrentTimeline(), Player.TIMELINE_CHANGE_REASON_SOURCE_UPDATE) }
        }
    }

    // ---- events, called from the activity's MpvEngine.Listener -----------

    fun fireLoaded() {
        // Tracks exist now; the selection below reads them.
        each { it.onTracksChanged(host.mpvTracks()) }
    }

    fun fireReady() {
        ready = true
        ended = false
        buffering = false
        lastDurMs = runCatching { engine()?.state?.durMs ?: 0L }.getOrDefault(0L)
        dispatchState()
        each { it.onTimelineChanged(getCurrentTimeline(), Player.TIMELINE_CHANGE_REASON_SOURCE_UPDATE) }
        each { it.onTracksChanged(host.mpvTracks()) }
    }

    fun firePlayingChanged() {
        dispatchState()
    }

    fun fireBuffering(b: Boolean) {
        buffering = b
        dispatchState()
    }

    fun fireTracks() {
        each { it.onTracksChanged(host.mpvTracks()) }
    }

    fun fireVideoSize(w: Int, h: Int) {
        if (w > 0 && h > 0) {
            videoSize = VideoSize(w, h)
            each { it.onVideoSizeChanged(videoSize) }
        }
    }

    fun fireFirstFrame() {
        each { it.onRenderedFirstFrame() }
    }

    fun fireEnded() {
        ended = true
        dispatchState()
    }

    fun fireCue(text: String) {
        cueGroup = if (text.isBlank()) {
            CueGroup(emptyList(), 0L)
        } else {
            CueGroup(listOf(Cue.Builder().setText(text).build()), 0L)
        }
        each { it.onCues(cueGroup) }
    }

    fun clearCues() {
        if (cueGroup.cues.isNotEmpty()) {
            cueGroup = CueGroup(emptyList(), 0L)
            each { it.onCues(cueGroup) }
        }
    }
}
