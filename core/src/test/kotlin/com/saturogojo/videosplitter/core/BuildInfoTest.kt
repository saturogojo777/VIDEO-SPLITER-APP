package com.saturogojo.videosplitter.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class BuildInfoTest {
    @Test
    fun provisionalIdentityAndPlatformFloorAreExplicit() {
        assertEquals("Video Splitter", BuildDefaults.displayName)
        assertEquals("com.saturogojo.videosplitter", BuildDefaults.provisionalPackageId)
        assertEquals(26, BuildDefaults.minSdk)
        assertEquals(36, BuildDefaults.targetSdk)
    }

    @Test
    fun durationParserAcceptsSecondsAndMmSs() {
        assertEquals(90L, parseDurationSeconds("90"))
        assertEquals(90L, parseDurationSeconds("01:30"))
        assertEquals(5L, parseDurationSeconds("0:05"))
    }

    @Test
    fun durationParserRejectsAmbiguousOrUnsafeInput() {
        assertNull(parseDurationSeconds(""))
        assertNull(parseDurationSeconds("1:60"))
        assertNull(parseDurationSeconds("-1"))
        assertNull(parseDurationSeconds("1:2:3"))
    }
}
