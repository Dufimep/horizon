package com.dufimep.horizon.ui.util

import android.content.Context
import com.dufimep.horizon.R
import java.util.Locale

fun formatDuration(durationMs: Long, context: Context? = null): String {
    if (durationMs <= 0L) return context?.getString(R.string.b_time_unknown) ?: "--:--"

    val totalSeconds = durationMs / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60

    return if (hours > 0) {
        context?.getString(R.string.b_duration_hms, hours, minutes, seconds)
            ?: String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        context?.getString(R.string.b_duration_ms, minutes, seconds)
            ?: String.format(Locale.US, "%d:%02d", minutes, seconds)
    }
}

fun formatBytes(bytes: Long, context: Context? = null): String {
    if (bytes <= 0L) return context?.getString(R.string.b_size_zero) ?: "0 MB"
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1024.0) {
        context?.getString(R.string.b_size_gb, mb / 1024.0)
            ?: String.format(Locale.US, "%.1f GB", mb / 1024.0)
    } else if (mb >= 10.0) {
        context?.getString(R.string.b_size_mb_whole, mb)
            ?: String.format(Locale.US, "%.0f MB", mb)
    } else {
        context?.getString(R.string.b_size_mb, mb)
            ?: String.format(Locale.US, "%.1f MB", mb)
    }
}

fun formatSpeed(bytesPerSecond: Long, context: Context? = null): String {
    if (bytesPerSecond <= 0L) return ""
    val kb = bytesPerSecond / 1024.0
    return if (kb >= 1024.0) {
        context?.getString(R.string.b_speed_mb, kb / 1024.0)
            ?: String.format(Locale.US, "%.1f MB/s", kb / 1024.0)
    } else {
        context?.getString(R.string.b_speed_kb, kb)
            ?: String.format(Locale.US, "%.0f KB/s", kb)
    }
}

fun formatEta(seconds: Long, context: Context? = null): String {
    if (seconds <= 0L) return ""
    val minutes = seconds / 60
    val rest = seconds % 60
    return if (minutes > 0L) {
        context?.getString(R.string.b_eta_minutes, minutes, rest)
            ?: String.format(Locale.US, "%d mnt %d dtk", minutes, rest)
    } else {
        context?.getString(R.string.b_eta_seconds, rest)
            ?: String.format(Locale.US, "%d dtk", rest)
    }
}

/**
 * Compact localized number used for subscriber and playlist counts.
 * Returns null for unknown counts so callers can hide the label.
 */
fun formatCompactCount(value: Long, context: Context? = null): String? {
    if (value < 0L) return null
    return when {
        value >= 1_000_000_000L -> formatCompactUnit(
            value = value,
            divisor = 1_000_000_000.0,
            context = context,
            resourceId = R.string.b_count_billion,
            fallbackSuffix = " M",
        )
        value >= 1_000_000L -> formatCompactUnit(
            value = value,
            divisor = 1_000_000.0,
            context = context,
            resourceId = R.string.b_count_million,
            fallbackSuffix = " jt",
        )
        value >= 1_000L -> formatCompactUnit(
            value = value,
            divisor = 1_000.0,
            context = context,
            resourceId = R.string.b_count_thousand,
            fallbackSuffix = " rb",
        )
        else -> value.toString()
    }
}

private fun formatCompactUnit(
    value: Long,
    divisor: Double,
    context: Context?,
    resourceId: Int,
    fallbackSuffix: String,
): String {
    val number = trimZero(String.format(Locale.US, "%.1f", value / divisor))
    return context?.getString(resourceId, number) ?: (number + fallbackSuffix)
}

private fun trimZero(value: String): String = value.removeSuffix(".0")
