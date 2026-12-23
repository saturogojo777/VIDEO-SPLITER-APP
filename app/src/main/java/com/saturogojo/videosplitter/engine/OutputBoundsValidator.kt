package com.saturogojo.videosplitter.engine

import android.media.MediaExtractor
import android.media.MediaMetadataRetriever
import android.media.MediaFormat
import androidx.annotation.OptIn
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import java.io.File
import java.io.IOException

/** Closed-file validation performed before any gallery publication. */
data class OutputValidationReport(
    val containerDurationMs: Long,
    val trackEndMs: Map<String, Long>,
    val sizeBytes: Long,
)

class OutputValidationException(message: String) : IOException(message)

@OptIn(UnstableApi::class)
object OutputBoundsValidator {
    fun validate(file: File, maxDurationMs: Long): OutputValidationReport {
        if (!file.isFile || file.length() <= 0L) {
            throw OutputValidationException("The export did not produce a readable file")
        }
        require(maxDurationMs > 0) { "Maximum output duration must be positive" }

        val retriever = MediaMetadataRetriever()
        val extractor = MediaExtractor()
        try {
            retriever.setDataSource(file.absolutePath)
            val containerDurationMs = retriever
                .extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()
                ?: throw OutputValidationException("The closed export has no readable duration")
            if (containerDurationMs > maxDurationMs) {
                throw OutputValidationException(
                    "Output duration ${containerDurationMs} ms exceeds the ${maxDurationMs} ms hard limit",
                )
            }

            extractor.setDataSource(file.absolutePath)
            val trackEndUs = linkedMapOf<String, Long>()
            var selectedTrackCount = 0
            for (trackIndex in 0 until extractor.trackCount) {
                val format = extractor.getTrackFormat(trackIndex)
                val mime = format.getString(MediaFormat.KEY_MIME) ?: continue
                if (!MimeTypes.isVideo(mime) && !MimeTypes.isAudio(mime)) continue
                extractor.selectTrack(trackIndex)
                selectedTrackCount += 1
            }
            if (selectedTrackCount == 0) {
                throw OutputValidationException("The closed export has no audio or video track")
            }

            while (true) {
                val trackIndex = extractor.sampleTrackIndex
                val sampleTimeUs = extractor.sampleTime
                if (trackIndex < 0 || sampleTimeUs < 0) break
                val format = extractor.getTrackFormat(trackIndex)
                val mime = format.getString(MediaFormat.KEY_MIME) ?: "unknown"
                val currentEndUs = trackEndUs[mime] ?: Long.MIN_VALUE
                if (sampleTimeUs > currentEndUs) trackEndUs[mime] = sampleTimeUs
                if (!extractor.advance()) break
            }

            val maxTrackEndMs = trackEndUs.values.maxOrNull()?.div(1_000L) ?: 0L
            if (maxTrackEndMs > maxDurationMs) {
                throw OutputValidationException(
                    "A media track ends at ${maxTrackEndMs} ms, beyond the ${maxDurationMs} ms hard limit",
                )
            }
            return OutputValidationReport(
                containerDurationMs = containerDurationMs,
                trackEndMs = trackEndUs.mapValues { (_, value) -> value / 1_000L },
                sizeBytes = file.length(),
            )
        } catch (error: OutputValidationException) {
            throw error
        } catch (error: Exception) {
            throw OutputValidationException("Could not validate the closed export: ${error.message}")
        } finally {
            extractor.release()
            retriever.release()
        }
    }
}
