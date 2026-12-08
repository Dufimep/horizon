package com.dufimep.horizon.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DownloadQualityTest {

    @Test
    fun targetsAreOrderedFromSmallestToLargest() {
        val targets = DownloadQuality.entries.map { it.targetBitrate }
        assertEquals(targets.sorted(), targets)
    }

    @Test
    fun balancedIsTheDefaultPreset() {
        assertEquals("Seimbang", DownloadQuality.SEIMBANG.label)
        assertEquals(128_000, DownloadQuality.SEIMBANG.targetBitrate)
    }

    @Test
    fun everyQualityHasIndonesianCopy() {
        DownloadQuality.entries.forEach { quality ->
            assertTrue(quality.label.isNotBlank())
            assertTrue(quality.description.isNotBlank())
            assertTrue(quality.targetBitrate > 0)
        }
    }
}
