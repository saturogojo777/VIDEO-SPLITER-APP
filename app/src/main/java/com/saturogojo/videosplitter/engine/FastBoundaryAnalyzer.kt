package com.saturogojo.videosplitter.engine

import android.content.Context
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import java.io.IOException

/**
 * Reads the previous sync sample for each requested part. This only inspects the source; it never
 * rewrites it. A non-zero difference is shown as a warning rather than hidden behind Exact mode.
 */
@OptIn(UnstableApi::class)
object FastBoundaryAnalyzer {
    fun assess(
        context: Context,
        uri: Uri,
        parts: List<ExportPart>,
    ): List<FastBoundaryAssessment> {
        val extractor = MediaExtractor()
        try {
            extractor.setDataSource(context, uri, null)
            val videoTrack = (0 until extractor.trackCount).firstOrNull { index ->
                MimeTypes.isVideo(extractor.getTrackFormat(index).getString(MediaFormat.KEY_MIME))
            }
            if (videoTrack == null) {
                return parts.map {
                    FastBoundaryAssessment(
                        partIndex = it.index,
                        requestedStartMs = it.rangeStartMs,
                        safeStartMs = it.rangeStartMs,
                        warning = "Fast is unavailable because the source has no video track.",
                    )
                }
            }

            extractor.selectTrack(videoTrack)
            return parts.map { part ->
                val safeStartMs = if (part.rangeStartMs == 0L) {
                    0L
                } else {
                    extractor.seekTo(part.rangeStartMs * 1_000L, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
                    val safeStartUs = extractor.sampleTime
                    if (safeStartUs >= 0) safeStartUs / 1_000L else part.rangeStartMs
                }
                val safeEndMs = minOf(part.rangeEndMs, safeStartMs + part.maxDurationMs)
                val warnings = buildList {
                    if (safeStartMs < part.rangeStartMs) {
                        add("Fast starts at the previous keyframe (${formatBoundary(safeStartMs)}), so this part may begin early. Exact can seek closer.")
                    }
                    if (safeEndMs < part.rangeEndMs) {
                        add("Fast caps the end at ${formatBoundary(safeEndMs)} to keep the hard maximum.")
                    }
                }
                FastBoundaryAssessment(
                    partIndex = part.index,
                    requestedStartMs = part.rangeStartMs,
                    safeStartMs = safeStartMs,
                    warning = warnings.takeIf { it.isNotEmpty() }?.joinToString(" "),
                )
            }
        } catch (error: Exception) {
            throw IOException("Could not inspect Fast keyframe boundaries", error)
        } finally {
            extractor.release()
        }
    }

    private fun formatBoundary(milliseconds: Long): String {
        val seconds = milliseconds / 1_000L
        return if (seconds < 60) "${seconds}s" else "${seconds / 60}m ${seconds % 60}s"
    }
}
