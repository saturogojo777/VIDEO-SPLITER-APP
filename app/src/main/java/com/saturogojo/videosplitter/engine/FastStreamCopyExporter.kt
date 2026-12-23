package com.saturogojo.videosplitter.engine

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import androidx.annotation.OptIn
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import java.io.File
import java.nio.ByteBuffer
import kotlin.math.max

/**
 * Fast, bit-preserving copy/remux for ordinary MP4-compatible audio/video tracks.
 *
 * The source is opened read-only. Samples are copied in timestamp order, their PTS is normalized
 * against the selected safe start, and the caller still has to validate the closed output before it
 * can be published.
 */
@OptIn(UnstableApi::class)
class FastStreamCopyExporter(private val context: Context) {
    fun export(
        uri: Uri,
        part: ExportPart,
        outputFile: File,
        token: ExportCancellationToken,
        onProgress: (Float) -> Unit,
    ): FastBoundaryAssessment {
        val safeStartMs = findSafeStartMs(uri, part)
        val effectiveEndMs = minOf(
            part.rangeEndMs,
            safeStartMs + part.maxDurationMs,
        )
        require(effectiveEndMs > safeStartMs) { "Fast could not find a positive output range" }
        val warning = buildList {
            if (safeStartMs < part.rangeStartMs) {
                add("Fast copied from the previous keyframe at ${safeStartMs / 1_000}s; the requested start may be approximate.")
            }
            if (effectiveEndMs < part.rangeEndMs) {
                add("Fast capped the end at ${effectiveEndMs / 1_000}s to keep the hard maximum.")
            }
        }.takeIf { it.isNotEmpty() }?.joinToString(" ")
        val assessment = FastBoundaryAssessment(
            partIndex = part.index,
            requestedStartMs = part.rangeStartMs,
            safeStartMs = safeStartMs,
            warning = warning,
        )
        if (outputFile.exists()) outputFile.delete()

        val extractor = MediaExtractor()
        var muxer: MediaMuxer? = null
        try {
            extractor.setDataSource(context, uri, null)
            val sourceTracks = findSupportedTracks(extractor)
            require(sourceTracks.isNotEmpty()) { "No supported audio or video tracks were found" }

            val muxerInstance = MediaMuxer(
                outputFile.absolutePath,
                MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4,
            )
            muxer = muxerInstance
            val outputTrackBySourceTrack = sourceTracks.associateWith { sourceTrack ->
                muxerInstance.addTrack(extractor.getTrackFormat(sourceTrack))
            }
            val rotation = sourceTracks
                .map { extractor.getTrackFormat(it) }
                .firstOrNull { format ->
                    format.getString(MediaFormat.KEY_MIME)?.let { mime -> MimeTypes.isVideo(mime) } == true
                }
                ?.let { format ->
                    if (format.containsKey(MediaFormat.KEY_ROTATION)) format.getInteger(MediaFormat.KEY_ROTATION) else 0
                }
                ?.let { ((it % 360) + 360) % 360 }
                ?: 0
            if (rotation in setOf(90, 180, 270)) muxerInstance.setOrientationHint(rotation)
            muxerInstance.start()

            sourceTracks.forEach(extractor::selectTrack)
            extractor.seekTo(safeStartMs * 1_000L, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)

            val maxInputSize = sourceTracks.maxOf { sourceTrack ->
                val format = extractor.getTrackFormat(sourceTrack)
                if (format.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) {
                    format.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE)
                } else {
                    256 * 1024
                }
            }.coerceAtLeast(64 * 1024)
            var buffer = ByteBuffer.allocateDirect(maxInputSize)
            val bufferInfo = MediaCodec.BufferInfo()
            val endUs = effectiveEndMs * 1_000L
            var writtenSamples = 0L
            var lastProgressUs = safeStartMs * 1_000L

            while (true) {
                token.throwIfCancelled()
                val sampleTrack = extractor.sampleTrackIndex
                val sampleTimeUs = extractor.sampleTime
                if (sampleTrack < 0 || sampleTimeUs < 0 || sampleTimeUs >= endUs) break

                if (sampleTimeUs >= safeStartMs * 1_000L && sampleTrack in outputTrackBySourceTrack) {
                    val expectedSampleSize = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        extractor.sampleSize
                    } else {
                        -1L
                    }
                    if (expectedSampleSize > buffer.capacity().toLong()) {
                        require(expectedSampleSize <= Int.MAX_VALUE) { "Sample is too large to copy safely" }
                        buffer = ByteBuffer.allocateDirect(expectedSampleSize.toInt())
                    }
                    buffer.clear()
                    val sampleSize = extractor.readSampleData(buffer, 0)
                    if (sampleSize > 0) {
                        val normalizedPtsUs = (sampleTimeUs - safeStartMs * 1_000L).coerceAtLeast(0L)
                        bufferInfo.set(
                            0,
                            sampleSize,
                            normalizedPtsUs,
                            toMuxerFlags(extractor.sampleFlags),
                        )
                        muxerInstance.writeSampleData(outputTrackBySourceTrack.getValue(sampleTrack), buffer, bufferInfo)
                        writtenSamples += 1
                        lastProgressUs = max(lastProgressUs, sampleTimeUs)
                    }
                }
                if (!extractor.advance()) break
                onProgress(((lastProgressUs - safeStartMs * 1_000L).toFloat() /
                    (endUs - safeStartMs * 1_000L).coerceAtLeast(1L)).coerceIn(0f, 0.98f))
            }

            require(writtenSamples > 0) { "No samples fell inside the requested Fast range" }
            onProgress(1f)
        } finally {
            runCatching { muxer?.stop() }
            runCatching { muxer?.release() }
            extractor.release()
        }
        return assessment
    }

    private fun toMuxerFlags(sampleFlags: Int): Int {
        require(sampleFlags and MediaExtractor.SAMPLE_FLAG_ENCRYPTED == 0) {
            "Fast copy does not support encrypted samples"
        }
        var muxerFlags = 0
        if (sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC != 0) {
            muxerFlags = muxerFlags or MediaCodec.BUFFER_FLAG_KEY_FRAME
        }
        if (sampleFlags and MediaExtractor.SAMPLE_FLAG_PARTIAL_FRAME != 0) {
            muxerFlags = muxerFlags or MediaCodec.BUFFER_FLAG_PARTIAL_FRAME
        }
        return muxerFlags
    }

    private fun findSafeStartMs(uri: Uri, part: ExportPart): Long {
        if (part.rangeStartMs == 0L) return 0L
        val extractor = MediaExtractor()
        return try {
            extractor.setDataSource(context, uri, null)
            val videoTrack = (0 until extractor.trackCount).firstOrNull { index ->
                MimeTypes.isVideo(extractor.getTrackFormat(index).getString(MediaFormat.KEY_MIME))
            } ?: return part.rangeStartMs
            extractor.selectTrack(videoTrack)
            extractor.seekTo(part.rangeStartMs * 1_000L, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
            extractor.sampleTime.takeIf { it >= 0 }?.div(1_000L) ?: part.rangeStartMs
        } finally {
            extractor.release()
        }
    }

    private fun findSupportedTracks(extractor: MediaExtractor): List<Int> =
        (0 until extractor.trackCount).filter { index ->
            extractor.getTrackFormat(index).getString(MediaFormat.KEY_MIME)?.let {
                MimeTypes.isVideo(it) || MimeTypes.isAudio(it)
            } == true
        }
}
