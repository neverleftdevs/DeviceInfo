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

    fun formatVoltage(millivolts: Int?): String {
        if (millivolts == null || millivolts <= 0) return "Unavailable"
        return String.format(Locale.US, "%.3f V (%d mV)", millivolts / 1000f, millivolts)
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
     */
    fun compare(remote: String, local: String): Int {
        val remoteCore = normalize(remote).substringBefore('-')
        val localCore = normalize(local).substringBefore('-')
        val rParts = remoteCore.split('.').map { it.toIntOrNull() ?: 0 }
        val lParts = localCore.split('.').map { it.toIntOrNull() ?: 0 }
        val maxLen = maxOf(rParts.size, lParts.size)
        for (i in 0 until maxLen) {
            val r = rParts.getOrElse(i) { 0 }
            val l = lParts.getOrElse(i) { 0 }
            if (r != l) return r.compareTo(l)
        }
        return 0
    }
}
