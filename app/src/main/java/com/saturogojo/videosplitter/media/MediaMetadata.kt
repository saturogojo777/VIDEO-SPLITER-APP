package com.saturogojo.videosplitter.media

import android.content.ContentResolver
import android.content.Context
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import androidx.annotation.OptIn
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import java.io.IOException
import java.util.Locale

/** Metadata read from the selected URI without modifying or copying the source. */
data class VideoMetadata(
    val uri: Uri,
    val displayName: String,
    val durationMs: Long,
    val width: Int,
    val height: Int,
    val sizeBytes: Long?,
    val hasAudio: Boolean,
    val rotationDegrees: Int,
    val videoMimeType: String?,
    val audioMimeType: String?,
) {
    val readableSize: String
        get() = sizeBytes?.let(::formatBytes) ?: "Size unavailable"

    val readableDuration: String
        get() = formatDuration(durationMs)
}

class MediaProbeException(message: String, cause: Throwable? = null) : IOException(message, cause)

@OptIn(UnstableApi::class)
object MediaProbe {
    fun read(context: Context, uri: Uri): VideoMetadata {
        val resolver = context.contentResolver
        val displayName = queryDisplayName(resolver, uri) ?: uri.lastPathSegment ?: "video"
        val retriever = MediaMetadataRetriever()
        var extractor: MediaExtractor? = null
        try {
            retriever.setDataSource(context, uri)
            val durationMs = retriever
                .extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()
                ?.takeIf { it > 0 }
                ?: throw MediaProbeException("The selected video has no readable duration")
            val width = retriever
                .extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
                ?.toIntOrNull()
                ?: 0
            val height = retriever
                .extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
                ?.toIntOrNull()
                ?: 0
            val rotation = retriever
                .extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)
                ?.toIntOrNull()
                ?.let { ((it % 360) + 360) % 360 }
                ?: 0

            val trackMimes = mutableListOf<String>()
            extractor = MediaExtractor().also {
                it.setDataSource(context, uri, null)
                for (trackIndex in 0 until it.trackCount) {
                    val format = it.getTrackFormat(trackIndex)
                    format.getString(MediaFormat.KEY_MIME)?.let(trackMimes::add)
                }
            }
            if (trackMimes.none { MimeTypes.isVideo(it) }) {
                throw MediaProbeException("The selected file has no readable video track")
            }

            return VideoMetadata(
                uri = uri,
                displayName = displayName,
                durationMs = durationMs,
                width = width,
                height = height,
                sizeBytes = querySize(resolver, uri),
                hasAudio = trackMimes.any { MimeTypes.isAudio(it) },
                rotationDegrees = rotation,
                videoMimeType = trackMimes.firstOrNull { MimeTypes.isVideo(it) },
                audioMimeType = trackMimes.firstOrNull { MimeTypes.isAudio(it) },
            )
        } catch (error: MediaProbeException) {
            throw error
        } catch (error: Exception) {
            throw MediaProbeException("Could not read the selected video", error)
        } finally {
            extractor?.release()
            retriever.release()
        }
    }

    private fun queryDisplayName(resolver: ContentResolver, uri: Uri): String? = runCatching {
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    }.getOrNull()

    private fun querySize(resolver: ContentResolver, uri: Uri): Long? {
        val queried = runCatching {
            resolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst() && !cursor.isNull(0)) cursor.getLong(0) else null
            }
        }.getOrNull()
        if (queried != null && queried >= 0) return queried

        return runCatching {
            resolver.openAssetFileDescriptor(uri, "r")?.use { descriptor ->
                descriptor.length.takeIf { it >= 0 }
            }
        }.getOrNull()
    }
}

fun formatDuration(durationMs: Long): String {
    val totalSeconds = (durationMs / 1_000L).coerceAtLeast(0L)
    val hours = totalSeconds / 3_600L
    val minutes = (totalSeconds % 3_600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0) {
        "%d:%02d:%02d".format(Locale.US, hours, minutes, seconds)
    } else {
        "%d:%02d".format(Locale.US, minutes, seconds)
    }
}

fun formatBytes(bytes: Long): String {
    if (bytes < 1_000L) return "$bytes B"
    val units = arrayOf("KB", "MB", "GB", "TB")
    var value = bytes.toDouble()
    var unitIndex = -1
    while (value >= 1_000.0 && unitIndex < units.lastIndex) {
        value /= 1_000.0
        unitIndex += 1
    }
    return "%.1f %s".format(Locale.US, value, units[unitIndex])
}
