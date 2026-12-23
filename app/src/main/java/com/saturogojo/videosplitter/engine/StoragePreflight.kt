package com.saturogojo.videosplitter.engine

import android.content.Context
import android.os.StatFs
import java.util.Locale
import kotlin.math.max

/** A conservative, read-only storage check before a background export begins. */
data class StoragePreflightResult(
    val availableBytes: Long,
    val requiredBytes: Long,
    val sufficient: Boolean,
    val message: String,
)

object StoragePreflight {
    private const val MEBIBYTE = 1024L * 1024L

    fun check(context: Context, sourceSizeBytes: Long?): StoragePreflightResult {
        val stats = StatFs(context.cacheDir.absolutePath)
        val availableBytes = stats.availableBytes
        val knownSource = sourceSizeBytes?.takeIf { it > 0L }
        val workingEstimate = max(128L * MEBIBYTE, knownSource ?: 256L * MEBIBYTE)
        val requiredBytes = workingEstimate + (32L * MEBIBYTE)
        val sufficient = availableBytes >= requiredBytes
        val message = if (sufficient) {
            "${formatBytes(availableBytes)} is available for this export."
        } else {
            "Not enough free space. About ${formatBytes(requiredBytes)} is needed, but only " +
                "${formatBytes(availableBytes)} is available. Free space and try again."
        }
        return StoragePreflightResult(
            availableBytes = availableBytes,
            requiredBytes = requiredBytes,
            sufficient = sufficient,
            message = message,
        )
    }

    private fun formatBytes(bytes: Long): String {
        if (bytes < 1_000L) return "$bytes B"
        var value = bytes.toDouble()
        val units = arrayOf("KB", "MB", "GB", "TB")
        var index = -1
        while (value >= 1_000.0 && index < units.lastIndex) {
            value /= 1_000.0
            index += 1
        }
        return String.format(Locale.US, "%.1f %s", value, units[index])
    }
}
