package com.saturogojo.videosplitter.engine

import android.net.Uri
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import com.saturogojo.videosplitter.core.PlannedPart

/** User-visible processing choice. Fast never silently falls through to Exact. */
enum class ExportMode {
    FAST,
    EXACT,
}

data class ExportPart(
    val index: Int,
    val rangeStartMs: Long,
    val rangeEndMs: Long,
    val fileName: String,
    val maxDurationMs: Long,
) {
    init {
        require(index > 0)
        require(rangeStartMs >= 0)
        require(rangeEndMs > rangeStartMs)
        require(maxDurationMs > 0)
    }

    val requestedDurationMs: Long
        get() = rangeEndMs - rangeStartMs
}

fun PlannedPart.toExportPart(maxDurationMs: Long = range.durationMs): ExportPart = ExportPart(
    index = index,
    rangeStartMs = range.startMs,
    rangeEndMs = range.endMs,
    fileName = fileName,
    maxDurationMs = maxDurationMs,
)

data class ExportRequest(
    val sourceUri: Uri,
    val sourceName: String,
    val parts: List<ExportPart>,
    val mode: ExportMode,
) {
    init {
        require(parts.isNotEmpty()) { "At least one export part is required" }
        require(parts.map { it.index }.zipWithNext().all { (previous, next) -> previous < next }) {
            "Export parts must be strictly ordered"
        }
    }
}

data class FastBoundaryAssessment(
    val partIndex: Int,
    val requestedStartMs: Long,
    val safeStartMs: Long,
    val warning: String?,
) {
    val isApproximate: Boolean
        get() = warning != null
}

data class ExportProgress(
    val completedParts: Int,
    val totalParts: Int,
    val currentPartIndex: Int,
    val currentFraction: Float,
    val message: String,
) {
    val overallFraction: Float
        get() = ((completedParts + currentFraction.coerceIn(0f, 1f)) / totalParts)
            .coerceIn(0f, 1f)
}

data class ValidatedClip(
    val part: ExportPart,
    val uri: Uri,
    val durationMs: Long,
    val sizeBytes: Long,
    val mode: ExportMode,
    val warning: String? = null,
)

data class FailedClip(
    val part: ExportPart,
    val message: String,
)

data class ExportBatchResult(
    val validatedClips: List<ValidatedClip>,
    val failedClips: List<FailedClip>,
    val cancelled: Boolean,
)

class ExportCancelledException : Exception("Export cancelled")

enum class ExportPhase {
    IDLE,
    RUNNING,
    COMPLETED,
    CANCELLED,
    FAILED,
}

data class ExportServiceState(
    val operationId: String? = null,
    val phase: ExportPhase = ExportPhase.IDLE,
    val progress: ExportProgress? = null,
    val result: ExportBatchResult? = null,
    val errorMessage: String? = null,
)

/** Process-local state bridge between the foreground service and the Compose UI. */
object ExportSession {
    private val mutableState = MutableStateFlow(ExportServiceState())
    val state: StateFlow<ExportServiceState> = mutableState.asStateFlow()

    fun publish(value: ExportServiceState) {
        mutableState.value = value
    }
}
