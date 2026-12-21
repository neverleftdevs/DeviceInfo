package com.example.data.hardware

import android.os.Build
import com.example.model.CpuCoreFrequency
import com.example.model.CpuInfo
import com.example.util.SystemPropertyReader
import java.io.File
import java.io.FileInputStream

class CpuInfoCollector {

    @Volatile
    private var cachedStaticCpu: StaticCpuSnapshot? = null

    private class CoreFreqFiles(
        val coreIndex: Int,
        val curFile: File,
        val minKHz: Long?,
        val maxKHz: Long?
    )

    private class StaticCpuSnapshot(
        val architecture: String,
        val supportedAbis: List<String>,
        val coreCount: Int,
        val hardware: String,
        val processorModel: String,
        val socManufacturer: String?,
        val socModel: String?,
        val coreFiles: Array<CoreFreqFiles>,
        val governorFile: File
    )

    fun collect(): CpuInfo {
        val scratch = ByteArray(128)
        val staticInfo = cachedStaticCpu ?: readStaticInfo(scratch).also { cachedStaticCpu = it }
        val frequencies = ArrayList<CpuCoreFrequency>(staticInfo.coreCount)
        var anyFrequencyReadable = false

        for (core in staticInfo.coreFiles) {
            val cur = readLongFile(core.curFile, scratch)
            val min = core.minKHz
            val max = core.maxKHz
            if (cur != null || min != null || max != null) {
                anyFrequencyReadable = true
            }
            frequencies.add(
                CpuCoreFrequency(
                    coreIndex = core.coreIndex,
                    currentKHz = cur,
                    minKHz = min,
                    maxKHz = max
                )
            )
        }

        val governor = readSmallTrimmed(staticInfo.governorFile, scratch)

        return CpuInfo(
            architecture = staticInfo.architecture,
            supportedAbis = staticInfo.supportedAbis,
            coreCount = staticInfo.coreCount,
            hardware = staticInfo.hardware,
            processorModel = staticInfo.processorModel,
            socManufacturer = staticInfo.socManufacturer,
            socModel = staticInfo.socModel,
            coreFrequencies = frequencies,
            frequencyAccessRestricted = !anyFrequencyReadable,
            governor = governor
        )
    }

    private fun readStaticInfo(scratch: ByteArray): StaticCpuSnapshot {
        val abis = Build.SUPPORTED_ABIS?.toList().orEmpty()
        val osArch = System.getProperty("os.arch")?.takeIf { it.isNotBlank() }
        val primaryAbi = abis.firstOrNull()
        val architecture = when {
            osArch != null && primaryAbi != null && !osArch.equals(primaryAbi, ignoreCase = true) ->
                "$primaryAbi ($osArch)"
            primaryAbi != null -> primaryAbi
            osArch != null -> osArch
            else -> "Unknown"
        }

        val cpuInfoMap = parseProcCpuInfo()
        val socManufacturer = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Build.SOC_MANUFACTURER.takeIf { it.isNotBlank() && it != Build.UNKNOWN }
                ?.let(::normalizeVendorCasing)
        } else null
        val socModel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Build.SOC_MODEL.takeIf { it.isNotBlank() && it != Build.UNKNOWN }
        } else null

        val propPlatform = SystemPropertyReader.get("ro.board.platform")
        val propChipname = SystemPropertyReader.get("ro.hardware.chipname")
            ?: SystemPropertyReader.get("ro.soc.model")

        val hardware = normalizeVendorCasing(
            cpuInfoMap["Hardware"]
                ?: Build.HARDWARE.takeIf { it.isNotBlank() && it != Build.UNKNOWN }
                ?: propPlatform
                ?: "Unavailable"
        )

        val processorModel = listOfNotNull(
            listOfNotNull(socManufacturer, socModel).joinToString(" ").takeIf { it.isNotBlank() },
            propChipname?.let(::normalizeVendorCasing),
            cpuInfoMap["model name"]?.let(::normalizeVendorCasing),
            cpuInfoMap["Processor"]?.let(::normalizeVendorCasing),
            cpuInfoMap["Hardware"]?.let(::normalizeVendorCasing),
            propPlatform?.let(::normalizeVendorCasing)
        ).firstOrNull { it.isNotBlank() } ?: "Unavailable"

        val coreCount = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)
        val coreFiles = Array(coreCount) { i ->
            val base = "/sys/devices/system/cpu/cpu$i/cpufreq"
            val min = readLongFile(File("$base/cpuinfo_min_freq"), scratch)
                ?: readLongFile(File("$base/scaling_min_freq"), scratch)
            val max = readLongFile(File("$base/cpuinfo_max_freq"), scratch)
                ?: readLongFile(File("$base/scaling_max_freq"), scratch)
            CoreFreqFiles(
                coreIndex = i,
                curFile = File("$base/scaling_cur_freq"),
                minKHz = min,
                maxKHz = max
            )
        }

        return StaticCpuSnapshot(
            architecture = architecture,
            supportedAbis = abis,
            coreCount = coreCount,
            hardware = hardware,
            processorModel = processorModel,
            socManufacturer = socManufacturer,
            socModel = socModel,
            coreFiles = coreFiles,
            governorFile = File("/sys/devices/system/cpu/cpu0/cpufreq/scaling_governor")
        )
    }

    private fun parseProcCpuInfo(): Map<String, String> {
        val result = LinkedHashMap<String, String>()
        try {
            File("/proc/cpuinfo").forEachLine { line ->
                val colon = line.indexOf(':')
                if (colon > 0) {
                    val key = line.substring(0, colon).trim()
                    val value = line.substring(colon + 1).trim()
                    if (key.isNotEmpty() && value.isNotEmpty() && !result.containsKey(key)) {
                        result[key] = value
                    }
                }
            }
        } catch (_: Throwable) {
            // /proc/cpuinfo may be restricted on hardened builds
        }
        return result
    }

    private fun readLongFile(file: File, scratch: ByteArray): Long? {
        return readSmallTrimmed(file, scratch)?.toLongOrNull()
    }

    private fun readSmallTrimmed(file: File, buffer: ByteArray): String? {
        return try {
            val len = FileInputStream(file).use { input ->
                var total = 0
                while (total < buffer.size) {
                    val read = input.read(buffer, total, buffer.size - total)
                    if (read <= 0) break
                    total += read
                }
                total
            }
            if (len <= 0) null else String(buffer, 0, len, Charsets.UTF_8).trim().takeIf { it.isNotEmpty() }
        } catch (_: Throwable) {
            null
        }
    }

    private fun normalizeVendorCasing(raw: String): String {
        return raw
            .replace(Regex("(?i)\\bmediatek\\b"), "MediaTek")
            .replace(Regex("(?i)\\boplus\\b"), "OPLUS")
    }
}
