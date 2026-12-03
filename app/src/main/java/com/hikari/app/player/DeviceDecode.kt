package com.hikari.app.player

import android.media.MediaCodecList
import android.os.Build
import androidx.media3.common.MimeTypes

/**
 * What the phone's *hardware* video decoders can actually decode.
 *
 * The player has no resolution ceiling by design, which is right: a 4K/HDR
 * panel should get the 4K rendition. But an 8K or 120 fps rendition the SoC
 * cannot decode does not become smooth by buffering harder — it plays as a
 * slideshow until the decoder gives up. "Auto" playback quality therefore asks
 * this object for the largest size the hardware decoders advertise and caps
 * adaptive selection there. The user can still pick "Force original" and take
 * the source exactly as the server sent it.
 */
object DeviceDecode {

    data class Cap(val maxWidth: Int, val maxHeight: Int)

    private val VIDEO_MIMES = listOf(
        MimeTypes.VIDEO_H264,
        MimeTypes.VIDEO_H265,
        MimeTypes.VIDEO_VP9,
        MimeTypes.VIDEO_AV1,
    )

    @Volatile
    private var cached: Cap? = null

    @Volatile
    private var computed = false

    /** Largest advertised hardware decode size, or null when the platform
     *  reports nothing usable (then the caller leaves selection uncapped). */
    fun hardwareCapability(): Cap? {
        if (computed) return cached
        synchronized(this) {
            if (computed) return cached
            cached = compute()
            computed = true
            return cached
        }
    }

    private fun compute(): Cap? {
        var maxW = 0
        var maxH = 0
        val codecs = runCatching { MediaCodecList(MediaCodecList.REGULAR_CODECS) }.getOrNull()
            ?: return null
        for (info in codecs.codecInfos) {
            if (info.isEncoder) continue
            // Only hardware decoders are interesting for smoothness: a software
            // decoder that advertises 8K would "support" it at 2 fps.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && !info.isHardwareAccelerated) continue
            for (mime in VIDEO_MIMES) {
                if (!info.supportedTypes.any { it.equals(mime, ignoreCase = true) }) continue
                val video = runCatching {
                    info.getCapabilitiesForType(mime).videoCapabilities
                }.getOrNull() ?: continue
                val w = runCatching { video.supportedWidths.upper }.getOrNull() ?: continue
                val h = runCatching { video.supportedHeights.upper }.getOrNull() ?: continue
                // Ignore nonsense ranges some vendor decoders report (0, 16384).
                if (w in 320..7680 && h in 240..4320) {
                    if (w > maxW) maxW = w
                    if (h > maxH) maxH = h
                }
            }
        }
        if (maxH <= 0 || maxW <= 0) return null
        return Cap(maxW, maxH)
    }
}
