package com.example.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import java.lang.reflect.Method
import java.text.DateFormat
import java.text.DecimalFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object FormatUtils {
    private val oneDecimal = ThreadLocal.withInitial { DecimalFormat("#,##0.#") }
    private val twoDecimals = ThreadLocal.withInitial { DecimalFormat("#,##0.##") }
    private val timeFormat = ThreadLocal.withInitial { DateFormat.getTimeInstance(DateFormat.MEDIUM) }

    fun calculatePercentage(part: Long, total: Long): Int {
        if (total <= 0L || part <= 0L) return 0
        return kotlin.math.round((part.toDouble() / total.toDouble()) * 100.0)
            .toInt()
            .coerceIn(0, 100)
    }

    fun formatBytesBinary(bytes: Long): String {
        if (bytes < 0) return "Unavailable"
        val kb = 1024.0
        val mb = kb * 1024.0
        val gb = mb * 1024.0
        val tb = gb * 1024.0
        return when {
            bytes >= tb -> "${twoDecimals.get()!!.format(bytes / tb)} TB"
            bytes >= gb -> "${twoDecimals.get()!!.format(bytes / gb)} GB"
            bytes >= mb -> "${oneDecimal.get()!!.format(bytes / mb)} MB"
            bytes >= kb -> "${oneDecimal.get()!!.format(bytes / kb)} KB"
            else -> "$bytes B"
        }
    }

    fun formatBytesIec(bytes: Long): String {
        if (bytes < 0) return "Unavailable"
        val kib = 1024.0
        val mib = kib * 1024.0
        val gib = mib * 1024.0
        val tib = gib * 1024.0
        return when {
            bytes >= tib -> "${twoDecimals.get()!!.format(bytes / tib)} TiB"
            bytes >= gib -> "${twoDecimals.get()!!.format(bytes / gib)} GiB"
            bytes >= mib -> "${oneDecimal.get()!!.format(bytes / mib)} MiB"
            bytes >= kib -> "${oneDecimal.get()!!.format(bytes / kib)} KiB"
            else -> "$bytes B"
        }
    }

    fun formatStorageDecimal(bytes: Long): String {
        if (bytes < 0) return "Unavailable"
        val kb = 1000.0
        val mb = kb * 1000.0
        val gb = mb * 1000.0
        val tb = gb * 1000.0
        return when {
            bytes >= tb -> "${twoDecimals.get()!!.format(bytes / tb)} TB"
            bytes >= gb -> "${twoDecimals.get()!!.format(bytes / gb)} GB"
            bytes >= mb -> "${oneDecimal.get()!!.format(bytes / mb)} MB"
            bytes >= kb -> "${oneDecimal.get()!!.format(bytes / kb)} KB"
            else -> "$bytes B"
        }
    }

    fun formatFrequencyKHz(khz: Long?): String {
        if (khz == null || khz <= 0L) return "Unavailable"
        return if (khz >= 1_000_000L) {
            String.format(Locale.US, "%.2f GHz", khz / 1_000_000.0)
        } else {
            "${khz / 1_000L} MHz"
        }
    }

    fun formatTemperature(celsius: Float?): String {
        if (celsius == null) return "Unavailable"
        val fahrenheit = (celsius * 9f / 5f) + 32f
        return String.format(Locale.US, "%.1f °C (%.1f °F)", celsius, fahrenheit)
    }

    fun formatTemperatureCelsiusShort(celsius: Float?): String {
        if (celsius == null) return "Unavailable"
        return String.format(Locale.US, "%.1f °C", celsius)
    }

    fun normalizeBatteryVoltageMv(raw: Int): Int? {
        if (raw <= 0) return null
        return when {
            raw in 1..20 -> raw * 1000
            raw in 1000..15000 -> raw
            raw >= 1_000_000 -> raw / 1000
            else -> null
        }
    }

    fun formatVoltage(rawOrMillivolts: Int?): String {
        val mv = rawOrMillivolts?.let { normalizeBatteryVoltageMv(it) } ?: return "Unavailable"
        return String.format(Locale.US, "%.2f V (%d mV)", mv / 1000.0, mv)
    }

    fun normalizeCurrentMa(rawLong: Long, isCharging: Boolean): Double? {
        if (rawLong == Long.MIN_VALUE || rawLong == Int.MIN_VALUE.toLong() || rawLong == 0L) {
            return null
        }
        val magnitudeMa = if (abs(rawLong) >= 10_000L) {
            abs(rawLong) / 1000.0
        } else {
            abs(rawLong).toDouble()
        }
        if (magnitudeMa <= 0.0 || magnitudeMa.isNaN() || magnitudeMa.isInfinite()) return null
        return if (isCharging) magnitudeMa else -magnitudeMa
    }

    fun formatBatteryCurrent(
        rawLong: Long?,
        isCharging: Boolean,
        chargingStatus: String? = null
    ): String {
        val normalizedMa = rawLong?.let { normalizeCurrentMa(it, isCharging) } ?: return "Unavailable"
        val absMa = abs(normalizedMa)
        val formattedNumber = if (absMa >= 10.0 || abs(absMa - absMa.toLong()) < 0.05) {
            String.format(Locale.US, "%.0f", absMa)
        } else {
            String.format(Locale.US, "%.1f", absMa)
        }
        val signedValue = if (normalizedMa >= 0) "+$formattedNumber mA" else "-$formattedNumber mA"
        val directionLabel = when {
            chargingStatus == "Charging" || (chargingStatus == null && isCharging) -> "Charging"
            chargingStatus == "Discharging" || (chargingStatus == null && !isCharging) -> "Discharging"
            !chargingStatus.isNullOrBlank() -> chargingStatus
            else -> null
        }
        return if (directionLabel != null) "$signedValue ($directionLabel)" else signedValue
    }

    fun formatBatteryPower(
        voltageMv: Int?,
        currentNowMicroAmps: Long?,
        isCharging: Boolean,
        chargingStatus: String? = null
    ): String {
        val mv = voltageMv?.let { normalizeBatteryVoltageMv(it) } ?: return "Unavailable"
        val normalizedMa = currentNowMicroAmps?.let { normalizeCurrentMa(it, isCharging) } ?: return "Unavailable"
        val watts = (mv.toDouble() * normalizedMa) / 1_000_000.0
        val absWatts = abs(watts)
        val formattedNumber = if (absWatts >= 10.0 || (absWatts >= 0.1 && abs(absWatts - absWatts.toLong()) < 0.05)) {
            String.format(Locale.US, "%.1f", absWatts)
        } else {
            String.format(Locale.US, "%.2f", absWatts)
        }
        val signedValue = if (watts >= 0) "+$formattedNumber W" else "-$formattedNumber W"
        val directionLabel = when {
            chargingStatus == "Charging" || (chargingStatus == null && isCharging) -> "Charging"
            chargingStatus == "Discharging" || (chargingStatus == null && !isCharging) -> "Discharging"
            !chargingStatus.isNullOrBlank() -> chargingStatus
            else -> null
        }
        return if (directionLabel != null) "$signedValue ($directionLabel)" else signedValue
    }


    fun maskIpAddress(ip: String?): String {
        val trimmed = ip?.trim()?.takeIf { it.isNotEmpty() } ?: return "Unavailable"
        if (trimmed.equals("Unavailable", ignoreCase = true)) return "Unavailable"
        val ipv4Parts = trimmed.split('.')
        if (ipv4Parts.size == 4 && ipv4Parts.all { part -> part.toIntOrNull() in 0..255 }) {
            return "${ipv4Parts[0]}.${ipv4Parts[1]}.*.*"
        }
        if (trimmed.contains(':')) {
            val rawZoneStripped = trimmed.substringBefore('%')
            val hextets = rawZoneStripped.split(':').filter { it.isNotEmpty() }
            if (hextets.any { it.contains('.') }) {
                val maskedHextets = hextets.map { segment ->
                    if (segment.contains('.')) maskIpAddress(segment) else segment
                }
                return maskedHextets.joinToString(":")
            }
            return when {
                hextets.size >= 2 -> "${hextets[0]}:${hextets[1]}:****"
                hextets.size == 1 -> "${hextets[0]}:****"
                else -> "****"
            }
        }
        return "***"
    }

    fun formatRefreshRate(hz: Float): String {
        val rounded = kotlin.math.round(hz * 10f) / 10f
        return if (abs(rounded - rounded.toInt()) < 0.05f) {
            "${rounded.toInt()} Hz"
        } else {
            String.format(Locale.US, "%.1f Hz", rounded)
        }
    }

    fun formatTimestamp(millis: Long): String {
        return timeFormat.get()!!.format(Date(millis))
    }

    fun formatIsoDate(iso: String): String {
        return iso.substringBefore('T').ifBlank { iso }
    }
}

object ClipboardUtils {
    fun copyText(context: Context, label: String, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
    }
}

/**
 * Reads read-only Android system properties via android.os.SystemProperties reflection where permitted.
 * Newer Android versions and SELinux policies restrict many properties; failures return null cleanly.
 */
object SystemPropertyReader {
    private val getMethod: Method? by lazy(LazyThreadSafetyMode.PUBLICATION) {
        try {
            val clazz = Class.forName("android.os.SystemProperties")
            clazz.getMethod("get", String::class.java, String::class.java)
        } catch (_: Throwable) {
            null
        }
    }

    fun get(key: String): String? {
        val method = getMethod ?: return null
        return try {
            val result = method.invoke(null, key, "") as? String
            result?.trim()?.takeIf { it.isNotEmpty() }
        } catch (_: Throwable) {
            null
        }
    }
}

/**
 * Semantic version comparator for comparing installed versionName with GitHub Release tags
 * (e.g., "v1.2.0" vs "1.0.0"). Strips leading 'v'/'V' and pre-release suffixes safely.
 */
object VersionComparator {
    fun normalize(version: String): String {
        return version.trim().removePrefix("v").removePrefix("V")
    }

    /**
     * Returns > 0 if [remote] is newer than [local], 0 if equal, < 0 if older.
     * Supports SemVer pre-release tags such as `1.2.2-beta.1` < `1.2.2-rc.1` < `1.2.2`.
     */
    fun compare(remote: String, local: String): Int {
        val remoteNorm = normalize(remote)
        val localNorm = normalize(local)
        val remoteCore = remoteNorm.substringBefore('-').substringBefore('+')
        val localCore = localNorm.substringBefore('-').substringBefore('+')
        val rParts = remoteCore.split('.').map { it.toIntOrNull() ?: 0 }
        val lParts = localCore.split('.').map { it.toIntOrNull() ?: 0 }
        val maxLen = maxOf(rParts.size, lParts.size)
        for (i in 0 until maxLen) {
            val r = rParts.getOrElse(i) { 0 }
            val l = lParts.getOrElse(i) { 0 }
            if (r != l) return r.compareTo(l)
        }

        val remotePre = remoteNorm.substringBefore('+').substringAfter('-', missingDelimiterValue = "")
        val localPre = localNorm.substringBefore('+').substringAfter('-', missingDelimiterValue = "")
        if (remotePre.isEmpty() && localPre.isEmpty()) return 0
        if (remotePre.isEmpty()) return 1 // Stable is newer than pre-release of same core version
        if (localPre.isEmpty()) return -1

        val rPreParts = remotePre.split('.')
        val lPreParts = localPre.split('.')
        val minPre = minOf(rPreParts.size, lPreParts.size)
        for (i in 0 until minPre) {
            val rToken = rPreParts[i]
            val lToken = lPreParts[i]
            val rNum = rToken.toIntOrNull()
            val lNum = lToken.toIntOrNull()
            val cmp = when {
                rNum != null && lNum != null -> rNum.compareTo(lNum)
                rNum != null -> -1 // Numeric identifiers have lower precedence than non-numeric
                lNum != null -> 1
                else -> rToken.compareTo(lToken, ignoreCase = true)
            }
            if (cmp != 0) return cmp
        }
        return rPreParts.size.compareTo(lPreParts.size)
    }
}
