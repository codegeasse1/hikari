package com.hikari.app.player

import android.media.MediaCodecList
import android.os.Build
import androidx.media3.common.MimeTypes

/**
 * Per-codec hardware video decode capabilities of the current device.
 *
 * Previously this object reported only a single global max width/height across
 * H.264/HEVC/VP9/AV1 combined, so a MediaTek phone with hardware H.264/HEVC
 * 4K (but NO hardware AV1) could select a 4K AV1 stream on software dav1d and
 * drop hundreds of frames. Now callers can query each codec separately and
 * prefer hardware-backed MIME types in Auto quality mode.
 */
object DeviceDecode {

    data class Cap(val maxWidth: Int, val maxHeight: Int)

    data class CodecCap(
        val mime: String,
        val maxWidth: Int,
        val maxHeight: Int,
        val hardware: Boolean,
    )

    private val VIDEO_MIMES = listOf(
        MimeTypes.VIDEO_H264,
        MimeTypes.VIDEO_H265,
        MimeTypes.VIDEO_VP9,
        MimeTypes.VIDEO_AV1,
    )

    @Volatile
    private var cached: Cap? = null

    @Volatile
    private var cachedPerCodec: Map<String, CodecCap>? = null

    @Volatile
    private var computed = false

    /** Largest advertised hardware decode size across all codecs, or null when
     *  the platform reports nothing usable. */
    fun hardwareCapability(): Cap? {
        ensureComputed()
        return cached
    }

    /** Per-MIME hardware decoder capability map (only codecs with real
     *  hardware acceleration are marked `hardware = true`). */
    fun codecCapabilities(): Map<String, CodecCap> {
        ensureComputed()
        return cachedPerCodec.orEmpty()
    }

    /** True when the device exposes a real hardware-accelerated decoder for [mime]. */
    fun hasHardwareDecoder(mime: String): Boolean {
        ensureComputed()
        return cachedPerCodec?.get(mime)?.hardware == true
    }

    /** Largest hardware-decoded resolution for a specific [mime], or null if none. */
    fun hardwareCapabilityFor(mime: String): Cap? {
        ensureComputed()
        val c = cachedPerCodec?.get(mime) ?: return null
        if (!c.hardware || c.maxWidth <= 0 || c.maxHeight <= 0) return null
        return Cap(c.maxWidth, c.maxHeight)
    }

    /**
     * Preferred video MIME order for Auto quality mode: hardware-accelerated
     * codecs first (HEVC -> VP9 -> H.264 -> AV1 by efficiency), then software-only
     * codecs last so a CPU-only 4K AV1 decoder never beats hardware H.264/HEVC.
     */
    fun preferredVideoMimeOrder(): List<String> {
        ensureComputed()
        val map = cachedPerCodec.orEmpty()
        val efficiencyOrder = listOf(
            MimeTypes.VIDEO_AV1,
            MimeTypes.VIDEO_H265,
            MimeTypes.VIDEO_VP9,
            MimeTypes.VIDEO_H264,
        )
        val hw = efficiencyOrder.filter { map[it]?.hardware == true }
        val sw = efficiencyOrder.filter { map[it]?.hardware != true }
        return hw + sw
    }

    /** Human-readable one-line summary for player diagnostic logs. */
    fun summary(): String {
        ensureComputed()
        val map = cachedPerCodec.orEmpty()
        if (map.isEmpty()) return "none"
        return VIDEO_MIMES.joinToString(", ") { mime ->
            val short = mime.substringAfter('/')
            val c = map[mime]
            if (c == null || !c.hardware) "$short=sw"
            else "$short=hw(${c.maxWidth}x${c.maxHeight})"
        }
    }

    private fun ensureComputed() {
        if (computed) return
        synchronized(this) {
            if (computed) return
            val perCodec = computePerCodec()
            cachedPerCodec = perCodec
            var maxW = 0
            var maxH = 0
            for (c in perCodec.values) {
                if (c.hardware) {
                    if (c.maxWidth > maxW) maxW = c.maxWidth
                    if (c.maxHeight > maxH) maxH = c.maxHeight
                }
            }
            cached = if (maxW > 0 && maxH > 0) Cap(maxW, maxH) else null
            computed = true
        }
    }

    private fun isLikelyHardware(codecName: String, isHwFlag: Boolean): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) return isHwFlag
        val lower = codecName.lowercase()
        return !lower.startsWith("omx.google.") &&
            !lower.startsWith("c2.android.") &&
            !lower.contains("dav1d") &&
            !lower.contains("ffmpeg")
    }

    private fun computePerCodec(): Map<String, CodecCap> {
        val out = LinkedHashMap<String, CodecCap>()
        val codecs = runCatching { MediaCodecList(MediaCodecList.REGULAR_CODECS) }.getOrNull()
            ?: return out
        for (info in codecs.codecInfos) {
            if (info.isEncoder) continue
            val isHwFlag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                info.isHardwareAccelerated
            } else {
                true
            }
            val hw = isLikelyHardware(info.name.orEmpty(), isHwFlag)
            if (!hw) continue
            for (mime in VIDEO_MIMES) {
                if (!info.supportedTypes.any { it.equals(mime, ignoreCase = true) }) continue
                val video = runCatching {
                    info.getCapabilitiesForType(mime).videoCapabilities
                }.getOrNull() ?: continue
                val w = runCatching { video.supportedWidths.upper }.getOrNull() ?: continue
                val h = runCatching { video.supportedHeights.upper }.getOrNull() ?: continue
                if (w !in 320..7680 || h !in 240..4320) continue
                val prev = out[mime]
                if (prev == null || (w * h) > (prev.maxWidth * prev.maxHeight)) {
                    out[mime] = CodecCap(mime, w, h, true)
                }
            }
        }
        return out
    }
}
