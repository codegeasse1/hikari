package com.hikari.app.player

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.DataReader
import androidx.media3.common.Format
import androidx.media3.common.util.ExperimentalApi
import androidx.media3.common.util.ParsableByteArray
import androidx.media3.common.util.UnstableApi
import androidx.media3.extractor.Extractor
import androidx.media3.extractor.ExtractorInput
import androidx.media3.extractor.ExtractorOutput
import androidx.media3.extractor.ExtractorsFactory
import androidx.media3.extractor.PositionHolder
import androidx.media3.extractor.TrackOutput
import androidx.media3.extractor.text.SubtitleParser
import java.io.EOFException
import java.util.concurrent.atomic.AtomicLong

/**
 * Crash shield for damaged containers. A broken or concatenated file (a
 * saved HLS stream with a garbage ID3 size, a cut MP4 sample table, a
 * timed-metadata track) can make an extractor emit one "sample" of
 * hundreds of megabytes; ExoPlayer then allocates several copies of it
 * and the app dies with OutOfMemoryError mid-playback.
 *
 * Every track output goes through [GuardedTrackOutput]: a single sample
 * may not exceed a cap no real frame comes near. Bytes past the cap are
 * read and thrown away (the extractor never notices), the over-cap sample
 * is never committed, and the container's own max-input-size claim is
 * clamped so the codec cannot allocate from a corrupt sample table.
 * Playback continues with at worst a damaged frame dropped.
 */
class SampleGuardExtractorsFactory(
    private val delegate: ExtractorsFactory,
) : ExtractorsFactory {

    override fun createExtractors(): Array<Extractor> =
        delegate.createExtractors().map(::GuardedExtractor).toTypedArray()

    override fun createExtractors(
        uri: android.net.Uri,
        responseHeaders: MutableMap<String, MutableList<String>>,
    ): Array<Extractor> =
        delegate.createExtractors(uri, responseHeaders).map(::GuardedExtractor).toTypedArray()

    override fun setSubtitleParserFactory(factory: SubtitleParser.Factory): ExtractorsFactory {
        delegate.setSubtitleParserFactory(factory)
        return this
    }

    @OptIn(ExperimentalApi::class)
    override fun experimentalSetTextTrackTranscodingEnabled(enabled: Boolean): ExtractorsFactory {
        delegate.experimentalSetTextTrackTranscodingEnabled(enabled)
        return this
    }

    @OptIn(ExperimentalApi::class)
    override fun experimentalSetCodecsToParseWithinGopSampleDependencies(codecFlags: Int): ExtractorsFactory {
        delegate.experimentalSetCodecsToParseWithinGopSampleDependencies(codecFlags)
        return this
    }

    companion object {
        /** Samples trimmed since process start (diagnostics/tests). */
        val trimmed = AtomicLong()

        /** Largest single sample kept per track type. Real 4K HEVC/AV1
         *  intra frames stay under ~6 MB, audio frames under 1 MB; the
         *  video cap also stays at/below the player buffer budget so a
         *  damaged file degrades instead of freezing. */
        fun capFor(trackType: Int): Int = when (trackType) {
            C.TRACK_TYPE_VIDEO -> 16 * MB
            C.TRACK_TYPE_AUDIO -> 2 * MB
            C.TRACK_TYPE_IMAGE -> 8 * MB
            else -> 2 * MB // metadata, text, camera motion
        }

        private const val MB = 1024 * 1024
    }
}

@OptIn(UnstableApi::class)
private class GuardedExtractor(private val inner: Extractor) : Extractor {
    override fun sniff(input: ExtractorInput): Boolean = inner.sniff(input)
    override fun init(output: ExtractorOutput) = inner.init(GuardedOutput(output))
    override fun read(input: ExtractorInput, seekPosition: PositionHolder): Int =
        inner.read(input, seekPosition)
    override fun seek(position: Long, timeUs: Long) = inner.seek(position, timeUs)
    override fun release() = inner.release()
    override fun getSniffFailureDetails() = inner.sniffFailureDetails
    override fun getUnderlyingImplementation(): Extractor = inner.underlyingImplementation
}

@OptIn(UnstableApi::class)
private class GuardedOutput(private val inner: ExtractorOutput) : ExtractorOutput {
    override fun track(id: Int, type: Int): TrackOutput =
        GuardedTrackOutput(inner.track(id, type), SampleGuardExtractorsFactory.capFor(type), type)

    override fun endTracks() = inner.endTracks()
    override fun seekMap(seekMap: androidx.media3.extractor.SeekMap) = inner.seekMap(seekMap)
}

@OptIn(UnstableApi::class)
private class GuardedTrackOutput(
    private val inner: TrackOutput,
    private val cap: Int,
    private val trackType: Int,
) : TrackOutput {

    private var seen = 0L
    private var kept = 0L
    private var silenced = false
    private val scratch by lazy { ByteArray(SCRATCH) }

    private val audioVideo get() = trackType == C.TRACK_TYPE_VIDEO || trackType == C.TRACK_TYPE_AUDIO

    override fun format(format: Format) {
        inner.format(
            if (format.maxInputSize != Format.NO_VALUE && format.maxInputSize > cap) {
                format.buildUpon().setMaxInputSize(cap).build()
            } else {
                format
            },
        )
    }

    override fun sampleData(input: DataReader, length: Int, allowEndOfInput: Boolean, sampleDataPart: Int): Int {
        val room = if (silenced) 0L else (cap - kept).coerceAtLeast(0L)
        if (room >= length) {
            val n = inner.sampleData(input, length, allowEndOfInput, sampleDataPart)
            if (n > 0) {
                seen += n
                kept += n
            }
            return n
        }
        if (room > 0) {
            val n = inner.sampleData(input, room.toInt(), allowEndOfInput, sampleDataPart)
            if (n > 0) {
                seen += n
                kept += n
            }
            return n
        }
        // Over the cap: read and drop so the extractor's position stays right.
        val n = input.read(scratch, 0, minOf(length, scratch.size))
        if (n == C.RESULT_END_OF_INPUT) {
            if (allowEndOfInput) return C.RESULT_END_OF_INPUT
            throw EOFException()
        }
        seen += n
        return n
    }

    override fun sampleData(data: ParsableByteArray, length: Int, sampleDataPart: Int) {
        val room = if (silenced) 0L else (cap - kept).coerceAtLeast(0L)
        val pass = minOf(room, length.toLong()).toInt()
        if (pass > 0) inner.sampleData(data, pass, sampleDataPart)
        if (length > pass) data.skipBytes(length - pass)
        seen += length
        kept += pass
    }

    override fun sampleMetadata(
        timeUs: Long,
        flags: Int,
        size: Int,
        offset: Int,
        cryptoData: TrackOutput.CryptoData?,
    ) {
        val dropped = seen - kept
        if (dropped == 0L && !silenced) {
            inner.sampleMetadata(timeUs, flags, size, offset, cryptoData)
            seen = offset.toLong()
            kept = offset.toLong()
            return
        }
        if (dropped > 0) SampleGuardExtractorsFactory.trimmed.incrementAndGet()
        if (silenced) {
            seen = offset.toLong()
            kept = offset.toLong()
            return
        }
        // An over-cap sample is never committed. A broken non-audio/video
        // track is silenced for the rest of the file.
        silenced = !audioVideo
        seen = offset.toLong().coerceAtMost(kept)
        kept = seen
    }

    companion object {
        private const val SCRATCH = 64 * 1024
    }
}
