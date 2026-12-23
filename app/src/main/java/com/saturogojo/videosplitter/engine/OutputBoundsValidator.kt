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
) {
    val maxTrackDurationMs: Long
        get() = trackEndMs.values.maxOrNull() ?: 0L
}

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
                    "Container duration ${containerDurationMs} ms exceeds the ${maxDurationMs} ms hard limit",
                )
            }

            extractor.setDataSource(file.absolutePath)
            val trackInfos = mutableListOf<TrackInfo>()
            for (trackIndex in 0 until extractor.trackCount) {
                val format = extractor.getTrackFormat(trackIndex)
                val mime = format.getString(MediaFormat.KEY_MIME) ?: continue
                if (!MimeTypes.isVideo(mime) && !MimeTypes.isAudio(mime)) continue
                val declaredDurationUs = if (format.containsKey(MediaFormat.KEY_DURATION)) {
                    format.getLong(MediaFormat.KEY_DURATION).coerceAtLeast(0L)
                } else {
                    0L
                }
                extractor.selectTrack(trackIndex)
                trackInfos += TrackInfo(trackIndex, mime, declaredDurationUs)
            }
            if (trackInfos.none { MimeTypes.isVideo(it.mime) }) {
                throw OutputValidationException("The closed export has no video track")
            }
            if (trackInfos.isEmpty()) {
                throw OutputValidationException("The closed export has no supported audio or video track")
            }

            val lastSampleUs = LongArray(extractor.trackCount) { -1L }
            while (true) {
                val trackIndex = extractor.sampleTrackIndex
                val sampleTimeUs = extractor.sampleTime
                if (trackIndex < 0 || sampleTimeUs < 0L) break
                if (trackIndex < lastSampleUs.size) {
                    lastSampleUs[trackIndex] = maxOf(lastSampleUs[trackIndex], sampleTimeUs)
                }
                if (!extractor.advance()) break
            }

            val trackEndMs = linkedMapOf<String, Long>()
            trackInfos.forEach { info ->
                val observedUs = lastSampleUs[info.index]
                if (observedUs < 0L) {
                    throw OutputValidationException("Track ${info.mime} contains no readable samples")
                }
                val trackDurationUs = maxOf(observedUs, info.declaredDurationUs)
                val trackDurationMs = trackDurationUs / 1_000L +
                    if (trackDurationUs % 1_000L == 0L) 0L else 1L
                if (trackDurationMs > maxDurationMs) {
                    throw OutputValidationException(
                        "${info.mime} track ${info.index} ends at ${trackDurationMs} ms, " +
                            "beyond the ${maxDurationMs} ms hard limit",
                    )
                }
                trackEndMs["${info.mime}#${info.index}"] = trackDurationMs
            }

            return OutputValidationReport(
                containerDurationMs = containerDurationMs,
                trackEndMs = trackEndMs,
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

    private data class TrackInfo(
        val index: Int,
        val mime: String,
        val declaredDurationUs: Long,
    )
}
