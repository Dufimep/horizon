package com.dufimep.horizon.ui.util

import org.junit.Assert.assertEquals
import org.junit.Test

class FormatTest {

    @Test
    fun formatsDurationsBelowOneHour() {
        assertEquals("--:--", formatDuration(0L))
        assertEquals("3:26", formatDuration(206_000L))
        assertEquals("--:--", formatDuration(-1L))
    }

    @Test
    fun formatsDurationsAboveOneHour() {
        assertEquals("1:02:03", formatDuration(3_723_000L))
    }

    @Test
    fun formatsDownloadSizes() {
        assertEquals("0 MB", formatBytes(0L))
        assertEquals("1.5 MB", formatBytes(1_572_864L))
        assertEquals("12 MB", formatBytes(12L * 1024L * 1024L))
        assertEquals("2.0 GB", formatBytes(2L * 1024L * 1024L * 1024L))
    }
}
