package com.hikari.app.player

import android.content.Context
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import com.hikari.app.dub.VoiceCutProcessor
import io.github.anilbeesetti.nextlib.media3ext.ffdecoder.NextRenderersFactory
import java.nio.ByteBuffer
import java.nio.ByteOrder

@UnstableApi
class VolumeBoostProcessor : AudioProcessor {

    /** The live multiplier. 1.0 = off (passthrough), 2.0 = the booster. */
    @Volatile
    var gain: Float = 1f

    /** Optional zero-allocation RMS energy tap for [AutoSubtitleSync] (~100 ms cadence). */
    @Volatile
    var onPcmEnergy: ((rms: Float) -> Unit)? = null

    private var energySumSq = 0.0
    private var energySampleCount = 0
    private var energyWindowSamples = 4800 // updated in configure() for ~100 ms

    private var inputFormat: AudioProcessor.AudioFormat = AudioProcessor.AudioFormat.NOT_SET
    private var back: ByteBuffer = AudioProcessor.EMPTY_BUFFER
    /** A handed-out buffer the sink is still reading (at most one — the sink
     *  consumes it before feeding more input). Recycled as spare on the next
     *  pickup. */
    private var outstanding: ByteBuffer? = null
    /** An empty buffer kept for reuse, so growth is the only allocator. */
    private var spare: ByteBuffer = AudioProcessor.EMPTY_BUFFER
    private var inputEnded = false

    override fun configure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT &&
            inputAudioFormat.encoding != C.ENCODING_PCM_FLOAT
        ) {
            throw AudioProcessor.UnhandledAudioFormatException(inputAudioFormat)
        }
        inputFormat = inputAudioFormat
        val sr = inputAudioFormat.sampleRate.coerceAtLeast(8000)
        val ch = inputAudioFormat.channelCount.coerceAtLeast(1)
        energyWindowSamples = (sr * ch) / 10 // ~100 ms per RMS bucket
        energySumSq = 0.0
        energySampleCount = 0
        return inputAudioFormat
    }

    override fun isActive(): Boolean =
        (gain != 1f || onPcmEnergy != null) && inputFormat != AudioProcessor.AudioFormat.NOT_SET

    override fun queueInput(inputBuffer: ByteBuffer) {
        val bytes = inputBuffer.remaining()
        if (bytes <= 0) return
        val g = gain
        val energyCb = onPcmEnergy
        val acc = accFor(bytes)
        if (inputFormat.encoding == C.ENCODING_PCM_FLOAT && (g != 1f || energyCb != null)) {
            val floats = inputBuffer.asFloatBuffer()
            val outFloats = acc.asFloatBuffer()
            outFloats.position(acc.position() / 4)
            while (floats.hasRemaining()) {
                val raw = floats.get()
                if (energyCb != null) {
                    energySumSq += (raw * raw).toDouble()
                    energySampleCount++
                    if (energySampleCount >= energyWindowSamples) {
                        val rms = kotlin.math.sqrt(energySumSq / energySampleCount).toFloat()
                        energySumSq = 0.0
                        energySampleCount = 0
                        energyCb(rms)
                    }
                }
                outFloats.put(if (g != 1f) (raw * g).coerceIn(-1f, 1f) else raw)
            }
            acc.position(acc.position() + bytes)
        } else if (inputFormat.encoding == C.ENCODING_PCM_16BIT && (g != 1f || energyCb != null)) {
            val shorts = inputBuffer.asShortBuffer()
            val outShorts = acc.asShortBuffer()
            outShorts.position(acc.position() / 2)
            while (shorts.hasRemaining()) {
                val raw = shorts.get()
                if (energyCb != null) {
                    val norm = raw / 32768.0
                    energySumSq += norm * norm
                    energySampleCount++
                    if (energySampleCount >= energyWindowSamples) {
                        val rms = kotlin.math.sqrt(energySumSq / energySampleCount).toFloat()
                        energySumSq = 0.0
                        energySampleCount = 0
                        energyCb(rms)
                    }
                }
                val amplified = if (g != 1f) {
                    (raw * g).toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        .toShort()
                } else raw
                outShorts.put(amplified)
            }
            acc.position(acc.position() + bytes)
        } else {
            acc.put(inputBuffer)
        }
        inputBuffer.position(inputBuffer.limit())
    }

    /** The accumulator with room for [extra] more bytes appended, grown only
     *  when it genuinely does not fit (amortised doubling, contents kept). */
    private fun accFor(extra: Int): ByteBuffer {
        var acc = back
        if (acc === AudioProcessor.EMPTY_BUFFER || acc.capacity() - acc.position() < extra) {
            val keep = if (acc === AudioProcessor.EMPTY_BUFFER) 0 else acc.position()
            var cap = maxOf(acc.capacity(), 4096)
            while (cap - keep < extra) cap *= 2
            val grown = ByteBuffer.allocateDirect(cap).order(ByteOrder.nativeOrder())
            if (keep > 0) {
                acc.flip()
                grown.put(acc)
            }
            back = grown
            acc = grown
        }
        return acc
    }

    override fun queueEndOfStream() {
        inputEnded = true
    }

    override fun getOutput(): ByteBuffer {
        // The previously handed-out buffer is consumed by now (single live
        // output at a time) — keep the bigger of it and the spare for reuse.
        outstanding?.let { used ->
            used.clear()
            if (used.capacity() > spare.capacity()) spare = used
        }
        outstanding = null
        if (back === AudioProcessor.EMPTY_BUFFER || back.position() == 0) {
            return AudioProcessor.EMPTY_BUFFER
        }
        back.flip()
        val ready = back
        back = spare
        spare = AudioProcessor.EMPTY_BUFFER
        outstanding = ready
        return ready
    }

    override fun isEnded(): Boolean {
        if (!inputEnded) return false
        if (outstanding != null) return false
        return back === AudioProcessor.EMPTY_BUFFER || back.position() == 0
    }

    override fun flush() {
        if (back !== AudioProcessor.EMPTY_BUFFER) back.clear()
        outstanding = null
        inputEnded = false
    }

    override fun reset() {
        flush()
        inputFormat = AudioProcessor.AudioFormat.NOT_SET
    }
}

@UnstableApi
class BoostRenderersFactory(
    context: Context,
    private val boost: VolumeBoostProcessor,
) : NextRenderersFactory(context) {

    override fun buildAudioSink(
        context: Context,
        enableFloatOutput: Boolean,
        enableAudioTrackPlaybackParams: Boolean,
    ): AudioSink? {
        return DefaultAudioSink.Builder(context)
            .setEnableFloatOutput(enableFloatOutput)
            .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
            // Dub audio: the first stage takes the original dialogue out while the
            // dub speaks (see [VoiceCutProcessor]); it is a bit-exact passthrough
            // whenever dubbing is off. The volume booster stays last.
            .setAudioProcessors(arrayOf<AudioProcessor>(VoiceCutProcessor(), boost))
            .build()
    }
}
