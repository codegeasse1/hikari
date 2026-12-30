package com.hikari.app.player

import androidx.media3.common.C
import androidx.media3.common.TrackSelectionParameters
import androidx.media3.common.Tracks
import com.hikari.app.data.Logs

/**
 * Translates the player's ONE track-selection model
 * ([TrackSelectionParameters] + [Tracks], which every sheet, sticky pick,
 * default-audio/quality and dub helper already reads and writes) onto mpv
 * (`vid`/`aid`/`sid` + `hls-bitrate`).
 *
 * Every mpv track's id rides in its synthetic [androidx.media3.common.Format.id]
 * (see [MpvEngine.syntheticTracks]), so overrides resolve back to mpv ids
 * without any parallel bookkeeping.
 */
object MpvSelectionBridge {

    fun sync(
        mpv: MpvEngine,
        params: TrackSelectionParameters,
        tracks: Tracks,
        mpvTracks: List<MpvEngine.MpvTrack>,
    ) {
        runCatching {
            // Video: an explicit quality pick names a rendition; anything
            // else stays automatic (mpv picks the HLS/DASH default itself).
            var vid: Int? = null
            for (g in tracks.groups) {
                if (g.type != C.TRACK_TYPE_VIDEO) continue
                val ov = params.overrides[g.mediaTrackGroup] ?: continue
                if (!ov.trackIndices.isEmpty()) {
                    val idx = ov.trackIndices.get(0)
                    if (idx in 0 until g.length) {
                        vid = g.getTrackFormat(idx).id?.toIntOrNull()
                    }
                }
            }
            if (vid == null && MpvEngine.badVideoSelection(mpvTracks)) {
                vid = MpvEngine.bestVideoId(mpvTracks)
            }
            mpv.selectVideo(vid)
            // Audio: same — explicit pick or automatic.
            var aid: Int? = null
            for (g in tracks.groups) {
                if (g.type != C.TRACK_TYPE_AUDIO) continue
                val ov = params.overrides[g.mediaTrackGroup] ?: continue
                if (!ov.trackIndices.isEmpty()) {
                    val idx = ov.trackIndices.get(0)
                    if (idx in 0 until g.length) {
                        aid = g.getTrackFormat(idx).id?.toIntOrNull()
                    }
                }
            }
            mpv.selectAudio(aid)
            // Text: disabled wins; then an explicit pick; then the
            // stream's own default-flagged track (Exo's Auto equivalent);
            // otherwise off. Sticky/default logic sets explicit picks on
            // every track change, so the auto leg is only the first paint.
            var sid: Int? = null
            if (!params.disabledTrackTypes.contains(C.TRACK_TYPE_TEXT)) {
                outer@ for (g in tracks.groups) {
                    if (g.type != C.TRACK_TYPE_TEXT) continue
                    val ov = params.overrides[g.mediaTrackGroup]
                    if (ov != null && !ov.trackIndices.isEmpty()) {
                        val idx = ov.trackIndices.get(0)
                        if (idx in 0 until g.length) {
                            val fmt = g.getTrackFormat(idx)
                            sid = fmt.id?.toIntOrNull()
                                ?: mpvTracks.firstOrNull {
                                    it.type == C.TRACK_TYPE_TEXT &&
                                        !fmt.label.isNullOrBlank() &&
                                        it.label == fmt.label
                                }?.mpvId
                                ?: mpvTracks.filter { it.type == C.TRACK_TYPE_TEXT }
                                    .getOrNull(idx)?.mpvId
                            break@outer
                        }
                    }
                }
                if (sid == null) {
                    val textTracks = mpvTracks.filter { it.type == C.TRACK_TYPE_TEXT }
                    fun isEnglish(t: MpvEngine.MpvTrack): Boolean {
                        val lg = t.lang.orEmpty()
                        val lb = t.label.orEmpty()
                        return lg.startsWith("en", true) || lg.contains("english", true) || lb.contains("english", true)
                    }
                    sid = (
                        textTracks.firstOrNull { it.isDefault }
                            ?: textTracks.firstOrNull { it.external && isEnglish(it) }
                            ?: textTracks.firstOrNull { it.external }
                            ?: textTracks.firstOrNull { isEnglish(it) }
                            ?: textTracks.firstOrNull()
                        )?.mpvId
                }
            }
            val pickedTrack = mpvTracks.firstOrNull { it.mpvId == sid }
            val bitmapSub = sid != null && MpvEngine.isBitmapSubCodec(pickedTrack?.codec)
            mpv.selectSub(sid, bitmap = bitmapSub, external = pickedTrack?.external == true)
            // Quality caps (user default quality / compatibility downshift):
            // mpv has no adaptive ladder to clamp, but HLS variant choice
            // honours hls-bitrate — map the bitrate cap onto it.
            val cap = params.maxVideoBitrate
            mpv.setHlsMaxBitrate(if (cap > 0 && cap < Int.MAX_VALUE) cap.toLong() else null)
            Unit
        }.onFailure { Logs.log("MpvBridge", "sync failed: ${it.message}") }
    }
}
