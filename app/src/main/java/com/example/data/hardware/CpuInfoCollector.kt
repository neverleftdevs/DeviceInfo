package com.example.data.hardware

import android.os.Build
import com.example.model.CpuCoreFrequency
import com.example.model.CpuInfo
import com.example.util.SystemPropertyReader
import java.io.File

class CpuInfoCollector {

    private var cachedStaticCpu: StaticCpuSnapshot? = null

    private data class StaticCpuSnapshot(
        val architecture: String,
        val supportedAbis: List<String>,
        val coreCount: Int,
        val hardware: String,
        val processorModel: String,
        val socManufacturer: String?,
        val socModel: String?
    )

    fun collect(): CpuInfo {
        val staticInfo = cachedStaticCpu ?: readStaticInfo().also { cachedStaticCpu = it }
        val frequencies = mutableListOf<CpuCoreFrequency>()
        var anyFrequencyReadable = false

        for (i in 0 until staticInfo.coreCount) {
            val base = "/sys/devices/system/cpu/cpu$i/cpufreq"
            val cur = readLongFile("$base/scaling_cur_freq")
            val min = readLongFile("$base/cpuinfo_min_freq") ?: readLongFile("$base/scaling_min_freq")
            val max = readLongFile("$base/cpuinfo_max_freq") ?: readLongFile("$base/scaling_max_freq")
            if (cur != null || min != null || max != null) {
                anyFrequencyReadable = true
            }
            frequencies.add(
                CpuCoreFrequency(
                    coreIndex = i,
                    currentKHz = cur,
                    minKHz = min,
                    maxKHz = max
                )
            )
        }

        val governor = readTextFile("/sys/devices/system/cpu/cpu0/cpufreq/scaling_governor")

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

    private fun readStaticInfo(): StaticCpuSnapshot {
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
        } else null
        val socModel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Build.SOC_MODEL.takeIf { it.isNotBlank() && it != Build.UNKNOWN }
        } else null

        val propPlatform = SystemPropertyReader.get("ro.board.platform")
        val propChipname = SystemPropertyReader.get("ro.hardware.chipname")
            ?: SystemPropertyReader.get("ro.soc.model")

        val hardware = cpuInfoMap["Hardware"]
            ?: Build.HARDWARE.takeIf { it.isNotBlank() && it != Build.UNKNOWN }
            ?: propPlatform
            ?: "Unavailable"

        val processorModel = listOfNotNull(
            listOfNotNull(socManufacturer, socModel).joinToString(" ").takeIf { it.isNotBlank() },
            propChipname,
            cpuInfoMap["model name"],
            cpuInfoMap["Processor"],
            cpuInfoMap["Hardware"],
            propPlatform
        ).firstOrNull { it.isNotBlank() } ?: "Unavailable"

        return StaticCpuSnapshot(
            architecture = architecture,
            supportedAbis = abis,
            coreCount = Runtime.getRuntime().availableProcessors().coerceAtLeast(1),
            hardware = hardware,
            processorModel = processorModel,
            socManufacturer = socManufacturer,
            socModel = socModel
        )
    }

    private fun parseProcCpuInfo(): Map<String, String> {
        val result = LinkedHashMap<String, String>()
        try {
            val file = File("/proc/cpuinfo")
            if (file.exists() && file.canRead()) {
                file.forEachLine { line ->
                    val colon = line.indexOf(':')
                    if (colon > 0) {
                        val key = line.substring(0, colon).trim()
                        val value = line.substring(colon + 1).trim()
                        if (key.isNotEmpty() && value.isNotEmpty() && !result.containsKey(key)) {
                            result[key] = value
                        }
                    }
                }
            }
        } catch (_: Throwable) {
            // /proc/cpuinfo may be restricted on hardened builds
        }
        return result
    }

    private fun readLongFile(path: String): Long? {
        return readTextFile(path)?.toLongOrNull()
    }

    private fun readTextFile(path: String): String? {
        return try {
            val file = File(path)
            if (file.exists() && file.canRead()) {
                file.readText().trim().takeIf { it.isNotEmpty() }
            } else null
        } catch (_: Throwable) {
            null
        }
    }
}
