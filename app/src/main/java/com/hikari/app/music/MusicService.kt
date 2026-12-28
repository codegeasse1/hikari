package com.hikari.app.music

import android.app.PendingIntent
import android.content.Intent
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.hikari.app.MainActivity

/**
 * Gives the music player its notification, lock-screen controls and headset-button support.
 * The player itself is [MusicPlayer]'s; this service only publishes it.
 */
@UnstableApi
class MusicService : MediaSessionService() {
    private var session: MediaSession? = null

    override fun onCreate() {
        super.onCreate()
        instance = this
        val open = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        session = MediaSession.Builder(this, MusicPlayer.player(this))
            .setSessionActivity(open)
            .build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    override fun onTaskRemoved(rootIntent: Intent?) {
        val p = session?.player
        if (p == null || !p.playWhenReady || p.mediaItemCount == 0) stopSelf()
    }

    override fun onDestroy() {
        if (instance === this) instance = null
        session?.release()
        session = null
        super.onDestroy()
    }

    companion object {
        @Volatile
        private var instance: MusicService? = null

        /** True only while music playback is actively running with a loaded queue. */
        fun isActivelyPlaying(): Boolean {
            val p = instance?.session?.player ?: return false
            return p.playWhenReady && p.mediaItemCount > 0
        }
    }
}
