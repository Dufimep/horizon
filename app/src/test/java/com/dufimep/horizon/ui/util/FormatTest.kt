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

    @Test
    fun formatsDownloadSpeed() {
        assertEquals("", formatSpeed(0L))
        assertEquals("128 KB/s", formatSpeed(128L * 1024L))
        assertEquals("2.5 MB/s", formatSpeed((2.5 * 1024 * 1024).toLong()))
    }

    @Test
    fun formatsEta() {
        assertEquals("", formatEta(0L))
        assertEquals("45 dtk", formatEta(45L))
        assertEquals("1 mnt 30 dtk", formatEta(90L))
    }

    @Test
    fun formatsCompactCounts() {
        assertEquals(null, formatCompactCount(-1L))
        assertEquals("999", formatCompactCount(999L))
        assertEquals("1 rb", formatCompactCount(1_000L))
        assertEquals("1.2 rb", formatCompactCount(1_200L))
        assertEquals("1.5 jt", formatCompactCount(1_500_000L))
        assertEquals("2 M", formatCompactCount(2_000_000_000L))
    }
}
