package com.example.model

import androidx.compose.runtime.Immutable

/**
 * Single real-time telemetry sample collected from Android system APIs and proc/sysfs.
 * Mirrors Beszel's `SystemStatsRecord` time-series points without fabricating values.
 */
@Immutable
data class TelemetrySample(
    val timestampMillis: Long,
    val cpuUsagePercent: Float,
    val corePercents: List<Float>,
    val ramUsedBytes: Long,
    val ramTotalBytes: Long,
    val ramPercent: Float,
    val diskUsedBytes: Long,
    val diskTotalBytes: Long,
    val diskPercent: Float,
    val batteryPercent: Float?,
    val batteryTempCelsius: Float?,
    val txBytesPerSec: Float,
    val rxBytesPerSec: Float,
    val wifiRssiDbm: Int?,
    val uptimeMillis: Long
)

/**
 * Time-range filter matching Beszel's `ChartTimeSelect` dropdown.
 */
enum class ChartTimeRange(val label: String, val durationMillis: Long) {
    ONE_MIN("1 min", 60_000L),
    FIVE_MIN("5 min", 300_000L),
    FIFTEEN_MIN("15 min", 900_000L),
    ONE_HOUR("1 hour", 3_600_000L),
    ALL("All", Long.MAX_VALUE)
}

/**
 * Formats duration in milliseconds as Beszel-style uptime strings (e.g., "1d 4h 23m" or "14m 32s").
 */
fun formatUptimeString(uptimeMillis: Long): String {
    if (uptimeMillis <= 0L) return "—"
    val totalSeconds = uptimeMillis / 1000L
    val days = totalSeconds / 86_400L
    val hours = (totalSeconds % 86_400L) / 3_600L
    val minutes = (totalSeconds % 3_600L) / 60L
    val seconds = totalSeconds % 60L
    return when {
        days > 0L -> "${days}d ${hours}h ${minutes}m"
        hours > 0L -> "${hours}h ${minutes}m"
        minutes > 0L -> "${minutes}m ${seconds}s"
        else -> "${seconds}s"
    }
}

/**
 * Computes Beszel compact network rate string matching `formatCompact` in `systems-table-columns.tsx`
 * (e.g. `12.4K`, `3.2M`, `0 B`).
 */
fun formatRateCompact(bytesPerSec: Float): String {
    val safe = bytesPerSec.coerceAtLeast(0f).toDouble()
    return when {
        safe >= 1_000_000_000.0 -> {
            val v = safe / 1_000_000_000.0
            if (v >= 100) "${Math.round(v)}G" else String.format(java.util.Locale.US, "%.1fG", v)
        }
        safe >= 1_000_000.0 -> {
            val v = safe / 1_000_000.0
            if (v >= 100) "${Math.round(v)}M" else String.format(java.util.Locale.US, "%.1fM", v)
        }
        safe >= 1_000.0 -> {
            val v = safe / 1_000.0
            if (v >= 100) "${Math.round(v)}K" else String.format(java.util.Locale.US, "%.1fK", v)
        }
        else -> "${Math.round(safe)}B"
    }
}

fun formatRateFull(bytesPerSec: Float): String {
    val safe = bytesPerSec.coerceAtLeast(0f).toDouble()
    return when {
        safe >= 1_000_000_000.0 -> String.format(java.util.Locale.US, "%.2f GB/s", safe / 1_000_000_000.0)
        safe >= 1_000_000.0 -> String.format(java.util.Locale.US, "%.2f MB/s", safe / 1_000_000.0)
        safe >= 1_000.0 -> String.format(java.util.Locale.US, "%.1f KB/s", safe / 1_000.0)
        else -> "${Math.round(safe)} B/s"
    }
}

/**
 * Extracts real average CPU clock scaling percentage and per-core percentages from [CpuInfo].
 */
fun computeCpuUsageFromClocks(cpu: CpuInfo): Pair<Float, List<Float>> {
    if (cpu.coreFrequencies.isEmpty()) return 0f to emptyList()
    val percents = cpu.coreFrequencies.map { core ->
        val cur = core.currentKHz
        val max = core.maxKHz
        if (cur != null && max != null && max > 0L) {
            ((cur.toFloat() / max.toFloat()) * 100f).coerceIn(0f, 100f)
        } else {
            0f
        }
    }
    val validCount = cpu.coreFrequencies.count { it.currentKHz != null && it.maxKHz != null && it.maxKHz > 0L }
    val avg = if (validCount > 0) {
        val sum = cpu.coreFrequencies.sumOf { core ->
            val cur = core.currentKHz
            val max = core.maxKHz
            if (cur != null && max != null && max > 0L) {
                ((cur.toDouble() / max.toDouble()) * 100.0).coerceIn(0.0, 100.0)
            } else {
                0.0
            }
        }
        (sum / validCount).toFloat().coerceIn(0f, 100f)
    } else {
        0f
    }
    return avg to percents
}
