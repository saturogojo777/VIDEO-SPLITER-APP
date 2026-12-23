package com.saturogojo.videosplitter.core

/** Presets surfaced by the first Android editor. Custom uses the caller-provided duration. */
enum class DurationPreset(val seconds: Long?) {
    CUSTOM(null),
    SECONDS_15(15L),
    SECONDS_30(30L),
    SECONDS_60(60L),
    SECONDS_90(90L),
}

data class TimeRangeMs(
    val startMs: Long,
    val endMs: Long,
) {
    init {
        require(startMs >= 0) { "Start must be non-negative" }
        require(endMs > startMs) { "End must be after start" }
    }

    val durationMs: Long
        get() = endMs - startMs
}

data class PlannedPart(
    val index: Int,
    val range: TimeRangeMs,
    val fileName: String,
) {
    init {
        require(index > 0) { "Part index must be positive" }
    }
}

/** Pure planning and naming logic. It does not read, write or inspect media bytes. */
object SplitPlanner {
    fun splitByDuration(
        sourceName: String,
        sourceDurationMs: Long,
        partDurationMs: Long,
        outputExtension: String = "mp4",
    ): List<PlannedPart> {
        requirePositiveDuration(sourceDurationMs, "Source duration")
        requirePositiveDuration(partDurationMs, "Part duration")

        val ranges = buildList {
            var startMs = 0L
            while (startMs < sourceDurationMs) {
                val remainingMs = sourceDurationMs - startMs
                val endMs = if (partDurationMs >= remainingMs) {
                    sourceDurationMs
                } else {
                    startMs + partDurationMs
                }
                add(TimeRangeMs(startMs, endMs))
                startMs = endMs
            }
        }
        return ranges.toParts(sourceName, outputExtension)
    }

    fun splitByPreset(
        sourceName: String,
        sourceDurationMs: Long,
        preset: DurationPreset,
        customSeconds: Long? = null,
        outputExtension: String = "mp4",
    ): List<PlannedPart> {
        val seconds = when (preset) {
            DurationPreset.CUSTOM -> customSeconds
                ?: throw IllegalArgumentException("Custom duration is required")
            else -> preset.seconds
        } ?: throw IllegalArgumentException("Preset duration is missing")

        require(seconds > 0) { "Part duration must be positive" }
        return splitByDuration(
            sourceName = sourceName,
            sourceDurationMs = sourceDurationMs,
            partDurationMs = seconds * 1_000L,
            outputExtension = outputExtension,
        )
    }

    fun splitIntoEqualParts(
        sourceName: String,
        sourceDurationMs: Long,
        partCount: Int,
        outputExtension: String = "mp4",
    ): List<PlannedPart> {
        requirePositiveDuration(sourceDurationMs, "Source duration")
        require(partCount >= 2) { "Equal split requires at least two parts" }

        val ranges = buildList(partCount) {
            for (index in 0 until partCount) {
                val startMs = proportionalBoundary(sourceDurationMs, index, partCount)
                val endMs = proportionalBoundary(sourceDurationMs, index + 1, partCount)
                add(TimeRangeMs(startMs, endMs))
            }
        }
        return ranges.toParts(sourceName, outputExtension)
    }

    fun trim(
        sourceName: String,
        sourceDurationMs: Long,
        startMs: Long,
        endMs: Long,
        outputExtension: String = "mp4",
    ): PlannedPart {
        requirePositiveDuration(sourceDurationMs, "Source duration")
        require(startMs >= 0) { "Trim start must be non-negative" }
        require(endMs > startMs) { "Trim end must be after trim start" }
        require(endMs <= sourceDurationMs) { "Trim end must not exceed source duration" }

        return PlannedPart(
            index = 1,
            range = TimeRangeMs(startMs, endMs),
            fileName = deterministicTrimFileName(sourceName, outputExtension),
        )
    }

    fun deterministicPartFileName(
        sourceName: String,
        partIndex: Int,
        outputExtension: String = "mp4",
    ): String {
        require(partIndex > 0) { "Part index must be positive" }
        val baseName = sourceBaseName(sourceName)
        val extension = normalizeExtension(outputExtension)
        return "${baseName}_part_${partIndex.toString().padStart(2, '0')}.$extension"
    }

    fun deterministicTrimFileName(
        sourceName: String,
        outputExtension: String = "mp4",
    ): String = "${sourceBaseName(sourceName)}_trim.${normalizeExtension(outputExtension)}"

    private fun List<TimeRangeMs>.toParts(
        sourceName: String,
        outputExtension: String,
    ): List<PlannedPart> = mapIndexed { zeroBasedIndex, range ->
        val index = zeroBasedIndex + 1
        PlannedPart(
            index = index,
            range = range,
            fileName = deterministicPartFileName(sourceName, index, outputExtension),
        )
    }

    /** Calculates floor(duration * index / count) without multiplying two large values first. */
    private fun proportionalBoundary(durationMs: Long, index: Int, count: Int): Long {
        val whole = durationMs / count
        val remainder = durationMs % count
        return whole * index + remainder * index / count
    }

    private fun requirePositiveDuration(value: Long, label: String) {
        require(value > 0) { "$label must be positive" }
    }

    private fun sourceBaseName(sourceName: String): String {
        val leaf = sourceName
            .substringAfterLast('/')
            .substringAfterLast('\\')
            .substringBeforeLast('.', missingDelimiterValue = "")
            .ifBlank {
                sourceName.substringAfterLast('/').substringAfterLast('\\')
            }
            .replace(Regex("[\\\\/:*?\"<>|]"), "_")
            .trim()
            .trim('.')
        return leaf.ifBlank { "video" }
    }

    private fun normalizeExtension(extension: String): String = extension
        .trim()
        .removePrefix(".")
        .ifBlank { "mp4" }
        .lowercase()
        .replace(Regex("[^a-z0-9]"), "")
        .ifBlank { "mp4" }
}
