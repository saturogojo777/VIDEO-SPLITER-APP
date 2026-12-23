package com.saturogojo.videosplitter.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class SplitPlanningTest {
    @Test
    fun `video shorter than preset remains one complete part`() {
        val parts = SplitPlanner.splitByPreset(
            sourceName = "short.mp4",
            sourceDurationMs = 8_000L,
            preset = DurationPreset.SECONDS_30,
        )

        assertEquals(1, parts.size)
        assertEquals(TimeRangeMs(0L, 8_000L), parts.single().range)
    }

    @Test
    fun `duration presets create deterministic parts including final remainder`() {
        val expectedDurations = listOf(15_000L, 30_000L, 60_000L, 90_000L)
        val presets = listOf(
            DurationPreset.SECONDS_15,
            DurationPreset.SECONDS_30,
            DurationPreset.SECONDS_60,
            DurationPreset.SECONDS_90,
        )

        presets.zip(expectedDurations).forEach { (preset, partDurationMs) ->
            val parts = SplitPlanner.splitByPreset(
                sourceName = "holiday clip.MP4",
                sourceDurationMs = 95_000L,
                preset = preset,
            )

            assertEquals(partDurationMs, parts.first().range.durationMs)
            assertEquals(95_000L % partDurationMs, parts.last().range.durationMs)
            assertEquals(
                parts.indices.map { "holiday clip_part_${(it + 1).toString().padStart(2, '0')}.mp4" },
                parts.map { it.fileName },
            )
            assertEquals(95_000L, parts.sumOf { it.range.durationMs })
        }
    }

    @Test
    fun `custom preset uses custom seconds`() {
        val parts = SplitPlanner.splitByPreset(
            sourceName = "source.mov",
            sourceDurationMs = 10_000L,
            preset = DurationPreset.CUSTOM,
            customSeconds = 3L,
        )

        assertEquals(
            listOf(
                TimeRangeMs(0L, 3_000L),
                TimeRangeMs(3_000L, 6_000L),
                TimeRangeMs(6_000L, 9_000L),
                TimeRangeMs(9_000L, 10_000L),
            ),
            parts.map { it.range },
        )
    }

    @Test
    fun `equal split preserves every millisecond and distributes boundaries deterministically`() {
        val parts = SplitPlanner.splitIntoEqualParts(
            sourceName = "camera.mp4",
            sourceDurationMs = 10_001L,
            partCount = 3,
        )

        assertEquals(
            listOf(
                TimeRangeMs(0L, 3_333L),
                TimeRangeMs(3_333L, 6_667L),
                TimeRangeMs(6_667L, 10_001L),
            ),
            parts.map { it.range },
        )
        assertEquals(10_001L, parts.sumOf { it.range.durationMs })
    }

    @Test
    fun `trim creates one range and trim filename`() {
        val part = SplitPlanner.trim(
            sourceName = "/storage/emulated/0/DCIM/Trip 2026.mp4",
            sourceDurationMs = 60_000L,
            startMs = 12_500L,
            endMs = 42_000L,
        )

        assertEquals(TimeRangeMs(12_500L, 42_000L), part.range)
        assertEquals("Trip 2026_trim.mp4", part.fileName)
        assertEquals(1, part.index)
    }

    @Test
    fun `filename sanitization removes path and unsafe characters`() {
        assertEquals(
            "holiday _ cut _ 01_part_01.mp4",
            SplitPlanner.deterministicPartFileName("/storage/holiday : cut ? 01.MOV", 1, ".MP4"),
        )
    }

    @Test
    fun `file names normalize extension and pad part index`() {
        assertEquals(
            "clip_part_01.mp4",
            SplitPlanner.deterministicPartFileName("clip.MOV", 1, ".MP4"),
        )
        assertEquals(
            "clip_part_12.webm",
            SplitPlanner.deterministicPartFileName("/tmp/clip", 12, "webm"),
        )
    }

    @Test
    fun `invalid ranges and durations are rejected`() {
        assertFailsWith<IllegalArgumentException> {
            SplitPlanner.splitByDuration("clip.mp4", 0L, 1_000L)
        }
        assertFailsWith<IllegalArgumentException> {
            SplitPlanner.splitByPreset("clip.mp4", 10_000L, DurationPreset.CUSTOM)
        }
        assertFailsWith<IllegalArgumentException> {
            SplitPlanner.splitIntoEqualParts("clip.mp4", 10_000L, 1)
        }
        assertFailsWith<IllegalArgumentException> {
            SplitPlanner.trim("clip.mp4", 10_000L, 1_000L, 11_000L)
        }
        assertFailsWith<IllegalArgumentException> {
            SplitPlanner.trim("clip.mp4", 10_000L, 4_000L, 4_000L)
        }
        assertFailsWith<IllegalArgumentException> {
            SplitPlanner.trim("clip.mp4", 10_000L, -1L, 4_000L)
        }
    }
}
