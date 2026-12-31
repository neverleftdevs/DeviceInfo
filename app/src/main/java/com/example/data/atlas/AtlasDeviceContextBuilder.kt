package com.example.data.atlas

import com.example.model.DeviceDiagnosticsSnapshot
import com.example.util.FormatUtils

/**
 * Builds a concise, privacy-conscious system instruction for ATLAS AI using
 * Bonnet's live device diagnostics snapshot.
 *
 * Intentionally excludes raw local IP addresses, carrier SIM identifiers,
 * and unique device fingerprints.
 */
object AtlasDeviceContextBuilder {

    fun buildSystemInstruction(
        snapshot: DeviceDiagnosticsSnapshot?,
        includeDeviceContext: Boolean,
        includeAccessStatus: Boolean,
        appVersion: String
    ): String = buildString {
        appendLine("You are ATLAS AI, the built-in intelligent diagnostics assistant inside the Bonnet Android app (v$appVersion, by neverleftdevs).")
        appendLine("Your role:")
        appendLine("- Help the user understand their Android device hardware, battery, storage, display, GPU, CPU, sensors, OS, and system access.")
        appendLine("- Answer questions about Bonnet's features and any general Android or technology questions clearly and accurately.")
        appendLine("- Be concise, structured, practical, and friendly. Use short bullet points and bold labels where helpful.")
        appendLine("- When referring to device metrics, cite the exact live readings provided below. If a metric is unavailable or restricted by Android, say so honestly instead of guessing.")
        appendLine("- Never invent measurements that are not listed below.")
        appendLine()
        appendLine("Built-in Bonnet App Features (for app-related questions):")
        appendLine("- Overview: live RAM, Storage, Battery, and CPU Clock gauges with auto-refresh and drag-and-drop customization.")
        appendLine("- Hardware tab: CPU cores & governor, GPU/OpenGL/Vulkan, RAM, Display specs & HDR, and categorized Sensor Engine.")
        appendLine("- System tab: Android build, kernel, bootloader, device identity, and Play Services info.")
        appendLine("- Access tab: passive Root detection & optional su verification, Shizuku/Sui bridge, and ADB/USB debugging status.")
        appendLine("- Power tab: Battery health/thermals/cycles, Storage volumes, and Connectivity details.")
        appendLine("- Tools: Apps & APK Analyzer (certificates, permissions, extract & decompile APKs locally), Internet Speed Test (Cloudflare HTTPS download/upload/ping/jitter), Export Device Report (PDF), In-App Updates (Stable & Pre-release GitHub Releases, optional Shizuku silent install), and ATLAS AI (BYOK Gemini key).")
        appendLine("- Privacy: All diagnostics stay strictly on-device with zero trackers or analytics. ATLAS AI only sends the user's message (and optional live telemetry summary) directly to Google's Gemini API using the user's own API key.")

        if (includeDeviceContext && snapshot != null) {
            appendLine()
            appendLine("=== LIVE DEVICE TELEMETRY SNAPSHOT ===")
            appendDeviceSummary(snapshot, includeAccessStatus)
            appendLine("=== END SNAPSHOT ===")
        } else if (!includeDeviceContext) {
            appendLine()
            appendLine("Note: The user currently has Live Device Context turned OFF. Do not claim to see their current hardware readings unless they paste them.")
        }
    }

    private fun StringBuilder.appendDeviceSummary(
        snapshot: DeviceDiagnosticsSnapshot,
        includeAccessStatus: Boolean
    ) {
        val ov = snapshot.overview
        val cpu = snapshot.hardware.cpu
        val gpu = snapshot.hardware.gpu
        val ram = snapshot.hardware.ram
        val disp = snapshot.hardware.display
        val bat = snapshot.battery
        val st = snapshot.storage
        val net = snapshot.connectivity

        appendLine("Device: ${ov.manufacturer} ${ov.model} (${ov.deviceName})")
        appendLine("OS: Android ${ov.androidVersion} (API ${ov.apiLevel}), Security Patch: ${ov.securityPatchLevel}")
        appendLine("Kernel: ${snapshot.system.kernelVersion}")
        appendLine("Bootloader: ${snapshot.system.bootloader}")

        val socLabel = listOfNotNull(cpu.socManufacturer, cpu.socModel).joinToString(" ").ifBlank { cpu.hardware }
        appendLine("CPU/SoC: $socLabel | Arch: ${cpu.architecture} | Cores: ${cpu.coreCount} | Governor: ${cpu.governor ?: "Restricted"}")
        val liveFreqs = cpu.coreFrequencies.mapNotNull { it.currentKHz }
        if (liveFreqs.isNotEmpty()) {
            val minMhz = liveFreqs.min() / 1000L
            val maxMhz = liveFreqs.max() / 1000L
            val avgMhz = liveFreqs.average().toLong() / 1000L
            appendLine("CPU Live Clocks: avg ${avgMhz} MHz (range ${minMhz}–${maxMhz} MHz across ${liveFreqs.size} readable cores)")
        } else if (cpu.frequencyAccessRestricted) {
            appendLine("CPU Live Clocks: restricted by Android/SELinux")
        }

        appendLine("GPU: ${gpu.renderer} (${gpu.vendor}) | ${gpu.openGlEsVersion} | Vulkan: ${if (gpu.vulkanSupported) gpu.vulkanLevel ?: "Supported" else "No"}")

        appendLine(
            "RAM: ${FormatUtils.formatBytesBinary(ram.usedBytes)} used / ${FormatUtils.formatBytesBinary(ram.totalBytes)} total " +
                "(${ram.usagePercent}% used, ${FormatUtils.formatBytesBinary(ram.availableBytes)} free, lowMemory=${ram.lowMemory})"
        )

        val maxHz = disp.supportedRefreshRates.maxOrNull() ?: disp.refreshRateHz
        val resContext = if (disp.isResolutionOverridden && disp.nativeResolutionPx != null) {
            "${disp.resolutionPx} (Override; Original: ${disp.nativeResolutionPx})"
        } else {
            disp.resolutionPx
        }
        val dpiContext = if (disp.isDensityOverridden && disp.nativeDensityDpi != null) {
            "${disp.densityDpi} dpi / ${disp.densityBucket} (Override; Original: ${disp.nativeDensityDpi} dpi)"
        } else {
            "${disp.densityDpi} dpi / ${disp.densityBucket}"
        }
        appendLine(
            "Display: $resContext ($dpiContext) | " +
                "Refresh: ${FormatUtils.formatRefreshRate(disp.refreshRateHz)} active / ${FormatUtils.formatRefreshRate(maxHz)} max | " +
                "HDR: ${if (disp.hdrSupported) disp.hdrCapabilities.joinToString("/").ifBlank { "Yes" } else "No"} | " +
                "Wide Gamut: ${disp.wideColorGamut}"
        )
        appendLine("Sensors Detected: ${snapshot.hardware.sensors.size}")

        appendLine(
            buildString {
                append("Battery: ${bat.percentage?.let { "$it%" } ?: "Unknown"} | ${bat.chargingStatus}")
                if (bat.chargingSource.isNotBlank()) append(" (${bat.chargingSource})")
                bat.temperatureCelsius?.let { append(" | Temp: ${FormatUtils.formatTemperatureCelsiusShort(it)}") }
                bat.voltageMv?.let { append(" | Voltage: ${it} mV") }
                append(" | Health: ${bat.health}")
                bat.capacityMah?.let { append(" | Est. Capacity: ${it.toInt()} mAh") }
                bat.cycleCount?.let { append(" | Cycles: $it") }
                bat.currentNowMicroAmps?.let { append(" | Current: ${it / 1000L} mA") }
            }
        )

        appendLine(
            "Storage (Internal): ${FormatUtils.formatStorageDecimal(st.internalUsedBytes)} used / ${FormatUtils.formatStorageDecimal(st.internalTotalBytes)} total " +
                "(${st.internalUsagePercent}% used, ${FormatUtils.formatStorageDecimal(st.internalAvailableBytes)} free)" +
                if (st.externalVolumes.isNotEmpty()) " | External volumes: ${st.externalVolumes.size}" else ""
        )

        appendLine(
            buildString {
                append("Connectivity: ${net.connectionStatus} via ${net.activeTransport}")
                if (net.wifiConnected) {
                    net.wifiStandard?.let { append(" | Wi-Fi: $it") }
                    net.wifiLinkSpeedMbps?.let { append(" ${it} Mbps") }
                    net.wifiFrequencyMhz?.let { append(" @ ${it} MHz") }
                    net.wifiRssiDbm?.let { append(" (${it} dBm)") }
                }
                net.isMetered?.let { append(" | Metered: $it") }
                append(" | VPN: ${net.isVpnActive}")
            }
        )

        if (includeAccessStatus) {
            val acc = snapshot.access
            appendLine("System Access:")
            appendLine("- Root: ${acc.root.headline} (suBinary=${acc.root.suBinaryFound}, verified=${acc.root.rootAccessVerified}, manager=${acc.root.detectedRootManager})")
            appendLine("- Shizuku: ${acc.shizuku.headline} (installed=${acc.shizuku.isInstalled}, running=${acc.shizuku.isServiceRunning}, permission=${acc.shizuku.permissionGranted})")
            appendLine("- ADB / USB Debugging: ${acc.adb.statusHeadline} (enabled=${acc.adb.usbDebuggingEnabled}, devOpts=${acc.adb.developerOptionsEnabled})")
        }
    }
}
