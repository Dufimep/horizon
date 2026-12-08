package com.dufimep.horizon.ui.util

import java.util.Locale

fun formatDuration(durationMs: Long): String {
    if (durationMs <= 0L) return "--:--"

    val totalSeconds = durationMs / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60

    return if (hours > 0) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%d:%02d", minutes, seconds)
    }
}

fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 MB"
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1024.0) {
        String.format(Locale.US, "%.1f GB", mb / 1024.0)
    } else if (mb >= 10.0) {
        String.format(Locale.US, "%.0f MB", mb)
    } else {
        String.format(Locale.US, "%.1f MB", mb)
    }
}

fun formatSpeed(bytesPerSecond: Long): String {
    if (bytesPerSecond <= 0L) return ""
    val kb = bytesPerSecond / 1024.0
    return if (kb >= 1024.0) {
        String.format(Locale.US, "%.1f MB/s", kb / 1024.0)
    } else {
        String.format(Locale.US, "%.0f KB/s", kb)
    }
}

fun formatEta(seconds: Long): String {
    if (seconds <= 0L) return ""
    val minutes = seconds / 60
    val rest = seconds % 60
    return if (minutes > 0L) {
        String.format(Locale.US, "%d mnt %d dtk", minutes, rest)
    } else {
        String.format(Locale.US, "%d dtk", rest)
    }
}

/**
 * Compact Indonesian number used for subscriber and playlist counts.
 * Returns null for unknown counts so callers can hide the label.
 */
fun formatCompactCount(value: Long): String? {
    if (value < 0L) return null
    return when {
        value >= 1_000_000_000L -> trimZero(String.format(Locale.US, "%.1f", value / 1_000_000_000.0)) + " M"
        value >= 1_000_000L -> trimZero(String.format(Locale.US, "%.1f", value / 1_000_000.0)) + " jt"
        value >= 1_000L -> trimZero(String.format(Locale.US, "%.1f", value / 1_000.0)) + " rb"
        else -> value.toString()
    }
}

private fun trimZero(value: String): String = value.removeSuffix(".0")
