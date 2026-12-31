package com.example.report

import com.example.model.AccessInfo
import com.example.model.BatteryInfo
import com.example.model.ConnectivityInfo
import com.example.model.DeviceDiagnosticsSnapshot
import com.example.model.HardwareInfo
import com.example.model.StatusTone
import com.example.model.StorageInfo
import com.example.model.SystemInfo
import android.os.Build
import androidx.annotation.RequiresApi
import com.example.util.AccessStatusToneMapper
import com.example.util.FormatUtils
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.ZoneId
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.truncate

/**
 * Pure mapper that transforms one consistent [DeviceDiagnosticsSnapshot] into a structured
 * [DeviceReportDocument] covering all diagnostic sections A–J without duplicating platform
 * collection logic or fabricating data.
 */
object DeviceReportBuilder {

    @RequiresApi(Build.VERSION_CODES.O)
    fun build(
        snapshot: DeviceDiagnosticsSnapshot,
        appVersion: String,
        generatedAtMillis: Long,
        zoneId: ZoneId,
        maskIpAddresses: Boolean = true
    ): DeviceReportDocument = build(
        snapshot = snapshot,
        appVersion = appVersion,
        generatedAtMillis = generatedAtMillis,
        timeZone = TimeZone.getTimeZone(zoneId.id),
        maskIpAddresses = maskIpAddresses
    )

    fun build(
        snapshot: DeviceDiagnosticsSnapshot,
        appVersion: String,
        generatedAtMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault(),
        maskIpAddresses: Boolean = true
    ): DeviceReportDocument {
        val overview = snapshot.overview
        val deviceSummary = "${overview.manufacturer} ${overview.model}".trim().ifBlank {
            overview.deviceName.ifBlank { "Android Device" }
        }
        val deviceSubtitle = buildString {
            append(overview.deviceName)
            if (overview.marketCodename.isNotBlank() && overview.marketCodename != overview.deviceName) {
                append(" (${overview.marketCodename})")
            }
            append(" · Android ${overview.androidVersion} (API ${overview.apiLevel})")
        }

        val sections = listOf(
            buildDeviceIdentificationSection(snapshot),
            buildProcessorAndHardwareSection(snapshot.hardware),
            buildMemorySection(snapshot.hardware),
            buildDisplaySection(snapshot.hardware),
            buildSensorsSection(snapshot.hardware),
            buildSystemSection(snapshot.system),
            buildAccessAndDebuggingSection(snapshot.access),
            buildBatterySection(snapshot.battery, snapshot.system.apiLevel),
            buildStorageSection(snapshot.storage),
            buildConnectivitySection(snapshot.connectivity, maskIpAddresses)
        )

        val privacyStatement = if (maskIpAddresses) {
            "Generated strictly on-device. No analytics, cloud uploads, Wi-Fi SSID/BSSID/MAC addresses, credentials, or personal files are included; IP addresses are masked."
        } else {
            "Generated strictly on-device. No analytics, cloud uploads, Wi-Fi SSID/BSSID/MAC addresses, credentials, or personal files are included (full IP addresses included by user choice)."
        }

        return DeviceReportDocument(
            reportTitle = "Bonnet — Device Report",
            schemaVersion = DeviceReportNaming.REPORT_SCHEMA_VERSION,
            appVersion = appVersion.ifBlank { "Unknown" },
            generatedAtMillis = generatedAtMillis,
            generatedAtFormatted = DeviceReportNaming.formatGeneratedTimestamp(generatedAtMillis, timeZone),
            deviceSummary = deviceSummary,
            deviceSubtitle = deviceSubtitle,
            privacyStatement = privacyStatement,
            sections = sections
        )
    }

    private fun buildDeviceIdentificationSection(snapshot: DeviceDiagnosticsSnapshot): ReportSection {
        val overview = snapshot.overview
        val system = snapshot.system
        val identityItems = system.categoryItems("device_identity")

        val rows = listOf(
            ReportKeyValueRow("Manufacturer", overview.manufacturer.ifBlank { "Unavailable" }),
            ReportKeyValueRow("Brand", identityItems["Brand"] ?: "Unavailable"),
            ReportKeyValueRow("Model", overview.model.ifBlank { "Unavailable" }),
            ReportKeyValueRow("Device Name", overview.deviceName.ifBlank { "Unavailable" }),
            ReportKeyValueRow(
                "Device Codename",
                overview.marketCodename.ifBlank { "Unavailable" },
                isMonospace = true
            ),
            ReportKeyValueRow(
                "Product",
                identityItems["Product"] ?: "Unavailable",
                isMonospace = true
            ),
            ReportKeyValueRow(
                "Hardware",
                system.hardwareName.ifBlank { "Unavailable" },
                isMonospace = true
            ),
            ReportKeyValueRow(
                "Board",
                identityItems["Board"] ?: "Unavailable",
                isMonospace = true
            ),
            ReportKeyValueRow(
                "Supported CPU ABIs",
                system.supportedAbis.joinToString(", ").ifBlank { "Unavailable" },
                isMonospace = true
            )
        )

        return ReportSection(
            code = "A",
            title = "Device Identification",
            subtitle = "Hardware identity and ABI targets",
            content = ReportSectionContent.KeyValueTable(rows = rows)
        )
    }

    private fun buildProcessorAndHardwareSection(hardware: HardwareInfo): ReportSection {
        val cpu = hardware.cpu
        val gpu = hardware.gpu

        val rows = buildList {
            add(ReportKeyValueRow("Processor Model", cpu.processorModel.ifBlank { "Unavailable" }))
            add(ReportKeyValueRow("SoC Manufacturer", cpu.socManufacturer ?: "Unavailable"))
            add(
                ReportKeyValueRow(
                    "SoC Model",
                    cpu.socModel ?: "Unavailable",
                    isMonospace = cpu.socModel != null
                )
            )
            add(ReportKeyValueRow("CPU Architecture", cpu.architecture.ifBlank { "Unavailable" }, isMonospace = true))
            add(
                ReportKeyValueRow(
                    "Supported CPU ABIs",
                    cpu.supportedAbis.joinToString(", ").ifBlank { "Unavailable" },
                    isMonospace = true
                )
            )
            add(
                ReportKeyValueRow(
                    "CPU Core Count",
                    if (cpu.coreCount > 0) cpu.coreCount.toString() else "Unavailable",
                    isMonospace = cpu.coreCount > 0
                )
            )
            add(ReportKeyValueRow("CPU Hardware", cpu.hardware.ifBlank { "Unavailable" }, isMonospace = true))
            add(
                ReportKeyValueRow(
                    "Scaling Governor",
                    cpu.governor ?: "Unavailable (Restricted)",
                    isMonospace = cpu.governor != null
                )
            )
            add(
                ReportKeyValueRow(
                    "CPU Frequency Access",
                    if (cpu.frequencyAccessRestricted) {
                        "Permission denied (Restricted by Android SELinux policy)"
                    } else {
                        "Available"
                    },
                    tone = if (cpu.frequencyAccessRestricted) StatusTone.WARNING else StatusTone.POSITIVE
                )
            )
            if (!cpu.frequencyAccessRestricted) {
                if (cpu.coreFrequencies.isEmpty()) {
                    add(ReportKeyValueRow("Per-Core Frequencies", "Unavailable (No sysfs frequency nodes reported)"))
                } else {
                    cpu.coreFrequencies.forEach { core ->
                        val cur = FormatUtils.formatFrequencyKHz(core.currentKHz)
                        val range = if (core.minKHz != null || core.maxKHz != null) {
                            "Range: ${FormatUtils.formatFrequencyKHz(core.minKHz)} – ${FormatUtils.formatFrequencyKHz(core.maxKHz)}"
                        } else {
                            "Range: Unavailable"
                        }
                        add(
                            ReportKeyValueRow(
                                label = "CPU Core ${core.coreIndex}",
                                value = "Current: $cur | $range",
                                isMonospace = true
                            )
                        )
                    }
                }
            }

            add(ReportKeyValueRow("GPU Renderer", gpu.renderer.ifBlank { "Unavailable" }))
            add(ReportKeyValueRow("GPU Vendor", gpu.vendor.ifBlank { "Unavailable" }))
            add(
                ReportKeyValueRow(
                    "OpenGL ES Version",
                    gpu.openGlEsVersion.ifBlank { "Unavailable" },
                    isMonospace = true
                )
            )
            add(
                ReportKeyValueRow(
                    "GLSL Version",
                    gpu.glslVersion ?: "Unavailable",
                    isMonospace = gpu.glslVersion != null
                )
            )
            add(
                ReportKeyValueRow(
                    "Max Texture Size",
                    gpu.maxTextureSize?.let { "$it × $it px" } ?: "Unavailable",
                    isMonospace = gpu.maxTextureSize != null
                )
            )
            add(
                ReportKeyValueRow(
                    "Vulkan Support",
                    gpu.vulkanLevel ?: if (gpu.vulkanSupported) "Supported" else "Not supported",
                    tone = if (gpu.vulkanSupported) StatusTone.POSITIVE else StatusTone.NEUTRAL
                )
            )
            add(
                ReportKeyValueRow(
                    "Graphics Capabilities",
                    if (gpu.capabilities.isNotEmpty()) gpu.capabilities.joinToString(", ") else "None detected"
                )
            )
        }

        return ReportSection(
            code = "B",
            title = "Processor & Graphics Hardware",
            subtitle = "CPU topology, scaling frequencies, and GPU capabilities",
            content = ReportSectionContent.KeyValueTable(rows = rows)
        )
    }

    private fun buildMemorySection(hardware: HardwareInfo): ReportSection {
        val ram = hardware.ram
        val rows = listOf(
            ReportKeyValueRow("Total RAM", FormatUtils.formatBytesBinary(ram.totalBytes), isMonospace = true),
            ReportKeyValueRow("Available RAM", FormatUtils.formatBytesBinary(ram.availableBytes), isMonospace = true),
            ReportKeyValueRow("Used RAM", FormatUtils.formatBytesBinary(ram.usedBytes), isMonospace = true),
            ReportKeyValueRow(
                "RAM Usage Percentage",
                if (ram.totalBytes > 0L) "${ram.usagePercent}%" else "Unavailable",
                isMonospace = ram.totalBytes > 0L
            ),
            ReportKeyValueRow(
                "Low Memory State",
                if (ram.lowMemory) "Low Memory Active" else "Normal",
                tone = if (ram.lowMemory) StatusTone.WARNING else StatusTone.POSITIVE
            ),
            ReportKeyValueRow(
                "Low-Memory Threshold",
                FormatUtils.formatBytesBinary(ram.thresholdBytes),
                isMonospace = true
            )
        )

        return ReportSection(
            code = "C",
            title = "Memory (RAM)",
            subtitle = "Physical memory allocation at report capture time",
            content = ReportSectionContent.KeyValueTable(rows = rows)
        )
    }

    private fun buildDisplaySection(hardware: HardwareInfo): ReportSection {
        val display = hardware.display
        val hasPhysicalDensity = display.xdpi > 0f && display.ydpi > 0f
        val rows = buildList {
            if (display.isResolutionOverridden && display.nativeResolutionPx != null) {
                add(
                    ReportKeyValueRow(
                        "Original Resolution",
                        "${display.nativeResolutionPx} px",
                        isMonospace = true
                    )
                )
                add(
                    ReportKeyValueRow(
                        "Override Resolution",
                        if (display.widthPx > 0 && display.heightPx > 0) "${display.resolutionPx} px" else "Unavailable",
                        tone = StatusTone.INFO,
                        isMonospace = true
                    )
                )
            } else {
                add(
                    ReportKeyValueRow(
                        "Screen Resolution",
                        if (display.widthPx > 0 && display.heightPx > 0) "${display.resolutionPx} px" else "Unavailable",
                        isMonospace = true
                    )
                )
            }
            if (display.isDensityOverridden && display.nativeDensityDpi != null) {
                val origBucket = display.nativeDensityBucket?.let { " ($it)" }.orEmpty()
                add(
                    ReportKeyValueRow(
                        "Original Density",
                        "${display.nativeDensityDpi} dpi$origBucket",
                        isMonospace = true
                    )
                )
                add(
                    ReportKeyValueRow(
                        "Override Density",
                        if (display.densityDpi > 0) "${display.densityDpi} dpi (${display.densityBucket})" else "Unavailable",
                        tone = StatusTone.INFO,
                        isMonospace = display.densityDpi > 0
                    )
                )
            } else {
                add(
                    ReportKeyValueRow(
                        "Pixel Density",
                        if (display.densityDpi > 0) "${display.densityDpi} dpi (${display.densityBucket})" else "Unavailable",
                        isMonospace = display.densityDpi > 0
                    )
                )
            }
            add(
                ReportKeyValueRow(
                    "Physical Density (X × Y)",
                    if (hasPhysicalDensity) String.format(Locale.US, "%.1f × %.1f dpi", display.xdpi, display.ydpi)
                    else "Unavailable",
                    isMonospace = hasPhysicalDensity
                )
            )
            add(
                ReportKeyValueRow(
                    "Active Refresh Rate",
                    if (display.refreshRateHz > 0f) FormatUtils.formatRefreshRate(display.refreshRateHz)
                    else "Unavailable",
                    isMonospace = display.refreshRateHz > 0f
                )
            )
            add(
                ReportKeyValueRow(
                    "Supported Refresh Rates",
                    if (display.supportedRefreshRates.isNotEmpty()) {
                        display.supportedRefreshRates.joinToString(", ") { FormatUtils.formatRefreshRate(it) }
                    } else {
                        "Unavailable"
                    },
                    isMonospace = display.supportedRefreshRates.isNotEmpty()
                )
            )
            display.arrSupported?.let { arrSupported ->
                add(
                    ReportKeyValueRow(
                        "Adaptive Refresh Rate (ARR)",
                        if (arrSupported) "Supported" else "Not supported"
                    )
                )
            }
            add(
                ReportKeyValueRow(
                    "Estimated Diagonal Size",
                    display.diagonalInches?.let { String.format(Locale.US, "%.2f inches", it) } ?: "Unavailable",
                    isMonospace = display.diagonalInches != null
                )
            )
            add(
                ReportKeyValueRow(
                    "HDR Capabilities",
                    when {
                        display.hdrCapabilities.isNotEmpty() -> display.hdrCapabilities.joinToString(", ")
                        display.hdrSupported -> "Supported"
                        else -> "Not supported"
                    },
                    tone = if (display.hdrSupported) StatusTone.POSITIVE else StatusTone.NEUTRAL
                )
            )
            add(
                ReportKeyValueRow(
                    "Wide Color Gamut",
                    if (display.wideColorGamut) "Supported" else "Not supported (Standard sRGB)"
                )
            )
            add(
                ReportKeyValueRow(
                    "Display Cutout",
                    if (display.cutoutPresent) "Detected" else "Not detected"
                )
            )
        }

        return ReportSection(
            code = "D",
            title = "Display",
            subtitle = "Panel geometry, refresh rates, and color capabilities",
            content = ReportSectionContent.KeyValueTable(rows = rows)
        )
    }

    private fun buildSensorsSection(hardware: HardwareInfo): ReportSection {
        val sensorRows = hardware.sensors.map { sensor ->
            val nameWithWake = if (
                sensor.isWakeUp &&
                !sensor.displayName.contains("wake-up", ignoreCase = true)
            ) {
                "${sensor.displayName} (Wake-up)"
            } else {
                sensor.displayName
            }

            val st = sensor.stringType?.takeIf { it.isNotBlank() }
            val typeSummary = st ?: "${sensor.typeName.ifBlank { "Custom Sensor" }} (Type ${sensor.rawType})"

            val vendorVersion = "${sensor.vendor.ifBlank { "Unknown" }} · v${sensor.version}"
            val unitSuffix = sensorUnit(sensor.rawType, st)?.let { " $it" }.orEmpty()
            val resRange = "Res: ${formatSensorMetric(sensor.resolution)}$unitSuffix | Max: ${formatSensorMetric(sensor.maxRange)}$unitSuffix"
            val power = when {
                sensor.powerMa > 0f -> String.format(Locale.US, "%.2f mA", sensor.powerMa)
                sensor.powerMa == 0f -> "N/A"
                else -> "Unavailable"
            }

            ReportSensorRow(
                displayName = nameWithWake,
                typeSummary = typeSummary,
                vendorAndVersion = vendorVersion,
                resolutionAndRange = resRange,
                power = power
            )
        }

        return ReportSection(
            code = "E",
            title = "Sensors",
            subtitle = if (sensorRows.isEmpty()) {
                "No sensors detected"
            } else {
                "${sensorRows.size} hardware & composite sensors detected"
            },
            content = ReportSectionContent.SensorTable(
                totalCount = sensorRows.size,
                rows = sensorRows
            )
        )
    }

    private fun buildSystemSection(
        system: SystemInfo
    ): ReportSection {
        val osItems = system.categoryItems("os_build")
        val kernelItems = system.categoryItems("kernel_boot")
        val googleItems = system.categoryItems("google_services")
        val identityItems = system.categoryItems("device_identity")

        val rows = buildList {
            add(ReportKeyValueRow("Android Version", osItems["Android Version"] ?: system.androidVersion))
            add(ReportKeyValueRow("API Level", system.apiLevel.toString(), isMonospace = true))
            add(ReportKeyValueRow("Build ID", system.buildId.ifBlank { "Unavailable" }, isMonospace = true))
            add(
                ReportKeyValueRow(
                    "Build Display",
                    osItems["Build Display"] ?: "Unavailable",
                    isMonospace = true
                )
            )
            add(
                ReportKeyValueRow(
                    "Build Type",
                    osItems["Build Type"] ?: "Unavailable",
                    isMonospace = true
                )
            )
            add(
                ReportKeyValueRow(
                    "Security Patch Level",
                    system.securityPatchLevel.ifBlank { "Unavailable" },
                    isMonospace = true
                )
            )
            add(ReportKeyValueRow("Kernel Version", system.kernelVersion.ifBlank { "Unavailable" }, isMonospace = true))
            add(ReportKeyValueRow("Bootloader", system.bootloader.ifBlank { "Unavailable" }, isMonospace = true))
            add(
                ReportKeyValueRow(
                    "Baseband / Radio",
                    kernelItems["Baseband / Radio"] ?: "Unavailable",
                    isMonospace = true
                )
            )
            add(
                ReportKeyValueRow(
                    "Build Fingerprint",
                    system.buildFingerprint.ifBlank { "Unavailable" },
                    isMonospace = true
                )
            )
            add(
                ReportKeyValueRow(
                    "Java / ART Runtime",
                    osItems["Java / ART Runtime"] ?: "Unavailable",
                    isMonospace = true
                )
            )
            add(
                ReportKeyValueRow(
                    "System Architecture",
                    identityItems["System Architecture"] ?: system.architecture,
                    isMonospace = true
                )
            )
            add(
                ReportKeyValueRow(
                    "Verified Boot State",
                    kernelItems["Verified Boot State"] ?: "Unavailable",
                    isMonospace = true
                )
            )
            add(
                ReportKeyValueRow(
                    "Bootloader Lock Property",
                    kernelItems["Bootloader Lock Property"] ?: "Unavailable",
                    isMonospace = true
                )
            )
            add(ReportKeyValueRow("SELinux Status", kernelItems["SELinux Status"] ?: "Unavailable"))
            add(ReportKeyValueRow("Project Treble", kernelItems["Project Treble"] ?: "Unavailable"))
            add(ReportKeyValueRow("Seamless A/B Updates", kernelItems["Seamless A/B Updates"] ?: "Unavailable"))
            add(
                ReportKeyValueRow(
                    "Google Play Services",
                    system.playServicesVersion ?: "Not detected / Unavailable",
                    isMonospace = system.playServicesVersion != null
                )
            )
            add(
                ReportKeyValueRow(
                    "Google Play Store",
                    googleItems["Google Play Store"] ?: "Not detected / Unavailable",
                    isMonospace = googleItems["Google Play Store"] != null
                )
            )
            add(
                ReportKeyValueRow(
                    "System Locale",
                    googleItems["System Locale"] ?: Locale.getDefault().toLanguageTag(),
                    isMonospace = true
                )
            )
            add(
                ReportKeyValueRow(
                    "Time Zone",
                    googleItems["Time Zone"] ?: "Unavailable",
                    isMonospace = true
                )
            )
        }

        return ReportSection(
            code = "F",
            title = "Android & System",
            subtitle = "OS build, kernel, verified boot, and runtime",
            content = ReportSectionContent.KeyValueTable(rows = rows)
        )
    }

    private fun buildAccessAndDebuggingSection(access: AccessInfo): ReportSection {
        val root = access.root
        val shizuku = access.shizuku
        val adb = access.adb

        val rootAccessLabel = AccessStatusToneMapper.mapRootAccessCardLabel(root.rootAccessVerified)
        val rootAccessTone = AccessStatusToneMapper.mapRootAccessCardTone(root.rootAccessVerified)
        val rootManagerTone = AccessStatusToneMapper.mapRootManagerTone(
            detectedManager = root.detectedRootManager,
            rootAccessVerified = root.rootAccessVerified
        )
        val shizukuTone = AccessStatusToneMapper.mapShizukuTone(shizuku.state)

        val rows = buildList {
            add(ReportKeyValueRow("Root Access", rootAccessLabel, tone = rootAccessTone))
            add(
                ReportKeyValueRow(
                    "Root Verification Check",
                    when (root.rootAccessVerified) {
                        true -> "Available (Explicit 'su -c id' succeeded)"
                        false -> "Unavailable (Explicit 'su -c id' denied)"
                        null -> "Not checked (Passive binary/manager detection only)"
                    },
                    tone = AccessStatusToneMapper.mapRootVerificationTone(root.rootAccessVerified)
                )
            )
            add(ReportKeyValueRow("Root Manager", root.detectedRootManager, tone = rootManagerTone))
            add(
                ReportKeyValueRow(
                    "su Binary",
                    if (root.suBinaryFound) {
                        "Available (${root.suBinaryPaths.joinToString(", ")})"
                    } else {
                        "Not detected"
                    },
                    tone = when {
                        !root.suBinaryFound -> StatusTone.CRITICAL
                        root.rootAccessVerified == true -> StatusTone.POSITIVE
                        else -> StatusTone.WARNING
                    },
                    isMonospace = root.suBinaryFound
                )
            )
            add(
                ReportKeyValueRow(
                    "BusyBox Binary",
                    if (root.busyBoxFound) "Available" else "Not detected"
                )
            )

            add(ReportKeyValueRow("Shizuku Connection Status", shizuku.headline, tone = shizukuTone))
            add(
                ReportKeyValueRow(
                    "Shizuku Installed",
                    if (shizuku.isInstalled) {
                        val impl = shizuku.implementationName ?: "Shizuku"
                        val ver = shizuku.installedVersion?.let { " ($it)" }.orEmpty()
                        "Available — $impl$ver"
                    } else {
                        "Not detected"
                    },
                    tone = AccessStatusToneMapper.mapShizukuInstalledTone(shizuku),
                    isMonospace = shizuku.isInstalled
                )
            )
            add(
                ReportKeyValueRow(
                    "Shizuku Service Running",
                    if (shizuku.isServiceRunning) "Available (Running)" else "Unavailable (Stopped)",
                    tone = AccessStatusToneMapper.mapShizukuServiceTone(shizuku)
                )
            )
            add(
                ReportKeyValueRow(
                    "Shizuku API Version",
                    shizuku.apiVersion?.let { "v$it" } ?: "Unavailable",
                    isMonospace = shizuku.apiVersion != null
                )
            )
            add(
                ReportKeyValueRow(
                    "Shizuku Server Privilege",
                    shizuku.serverUid?.let { uid ->
                        if (uid == 0) "Root (uid=0)" else "ADB Shell (uid=$uid)"
                    } ?: "Unavailable",
                    isMonospace = shizuku.serverUid != null
                )
            )
            add(
                ReportKeyValueRow(
                    "Shizuku App Permission",
                    when (shizuku.permissionGranted) {
                        true -> "Available (Authorized)"
                        false -> "Permission denied (Required)"
                        null -> if (shizuku.isServiceRunning) "Not checked / Pending" else "Unavailable (Service stopped)"
                    },
                    tone = AccessStatusToneMapper.mapShizukuPermissionTone(shizuku)
                )
            )
            add(
                ReportKeyValueRow(
                    "Shizuku Binder Accessibility",
                    if (shizuku.binderAccessible) "Available (Ping OK)" else "Unavailable (Not reachable)",
                    tone = AccessStatusToneMapper.mapShizukuBinderTone(shizuku)
                )
            )

            add(
                ReportKeyValueRow(
                    "USB Debugging Toggle",
                    when (adb.usbDebuggingEnabled) {
                        true -> "Enabled"
                        false -> "Disabled"
                        null -> "Permission denied / Restricted"
                    },
                    tone = AccessStatusToneMapper.mapUsbDebuggingToggleTone(adb.usbDebuggingEnabled)
                )
            )
            add(
                ReportKeyValueRow(
                    "Developer Options",
                    when (adb.developerOptionsEnabled) {
                        true -> "Enabled"
                        false -> "Disabled"
                        null -> "Permission denied / Restricted"
                    },
                    tone = AccessStatusToneMapper.mapDeveloperOptionsTone(adb.developerOptionsEnabled)
                )
            )
            val adbStatusDisplay = if (
                adb.usbConnectionSummary.isNotBlank() &&
                !adb.usbConnectionSummary.equals(adb.statusHeadline, ignoreCase = true)
            ) {
                "${adb.statusHeadline} — ${adb.usbConnectionSummary}"
            } else {
                adb.statusHeadline
            }
            add(
                ReportKeyValueRow(
                    "ADB Authorization Status",
                    adbStatusDisplay,
                    tone = adb.statusTone
                )
            )
            adb.adbProperties.forEach { row ->
                add(
                    ReportKeyValueRow(
                        label = row.label,
                        value = row.value,
                        tone = row.tone,
                        isMonospace = row.isMonospace
                    )
                )
            }
        }

        val combinedNotes = (root.checkNotes + adb.restrictionNotes)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .joinToString("\n")
            .ifBlank { null }

        return ReportSection(
            code = "G",
            title = "Access & Debugging",
            subtitle = "Root access, Shizuku service, USB debugging, and ADB state",
            content = ReportSectionContent.KeyValueTable(rows = rows, note = combinedNotes)
        )
    }

    private fun buildBatterySection(battery: BatteryInfo, apiLevel: Int): ReportSection {
        val rows = buildList {
            add(
                ReportKeyValueRow(
                    "Battery Level",
                    battery.percentage?.let { "$it%" } ?: "Unavailable",
                    isMonospace = battery.percentage != null
                )
            )
            add(ReportKeyValueRow("Charging Status", battery.chargingStatus.ifBlank { "Unavailable" }))
            add(ReportKeyValueRow("Charging Source", battery.chargingSource.ifBlank { "Unavailable" }))
            add(
                ReportKeyValueRow(
                    "Temperature",
                    FormatUtils.formatTemperature(battery.temperatureCelsius),
                    isMonospace = battery.temperatureCelsius != null
                )
            )
            add(
                ReportKeyValueRow(
                    "Voltage",
                    FormatUtils.formatVoltage(battery.voltageMv),
                    isMonospace = battery.voltageMv?.let { FormatUtils.normalizeBatteryVoltageMv(it) } != null
                )
            )
            add(ReportKeyValueRow("Health Status", battery.health.ifBlank { "Unavailable" }))
            add(ReportKeyValueRow("Technology", battery.technology ?: "Unavailable"))
            add(
                ReportKeyValueRow(
                    "Estimated Capacity",
                    battery.capacityMah?.let {
                        String.format(Locale.US, "%.0f mAh (Estimated)", it)
                    } ?: "Unavailable",
                    isMonospace = battery.capacityMah != null
                )
            )
            battery.capacityNote?.takeIf { it.isNotBlank() }?.let { note ->
                add(ReportKeyValueRow("Capacity Source Note", note))
            }
            val currentDisplay = FormatUtils.formatBatteryCurrent(
                rawLong = battery.currentNowMicroAmps,
                isCharging = battery.isCharging,
                chargingStatus = battery.chargingStatus
            )
            add(
                ReportKeyValueRow(
                    "Instantaneous Current",
                    currentDisplay,
                    isMonospace = currentDisplay != "Unavailable"
                )
            )
            val powerDisplay = FormatUtils.formatBatteryPower(
                voltageMv = battery.voltageMv,
                currentNowMicroAmps = battery.currentNowMicroAmps,
                isCharging = battery.isCharging,
                chargingStatus = battery.chargingStatus
            )
            add(
                ReportKeyValueRow(
                    "Power Consumption",
                    powerDisplay,
                    isMonospace = powerDisplay != "Unavailable"
                )
            )
            add(
                ReportKeyValueRow(
                    "Charge Counter",
                    battery.chargeCounterMicroAh?.let {
                        String.format(Locale.US, "%.0f mAh", it / 1000.0)
                    } ?: "Unavailable",
                    isMonospace = battery.chargeCounterMicroAh != null
                )
            )
            val validCycleCount = battery.cycleCount?.takeIf { it > 0 }
            add(
                ReportKeyValueRow(
                    "Charge Cycle Count",
                    validCycleCount?.toString()
                        ?: if (apiLevel >= 34) "Unavailable" else "Not supported (Requires Android 14+)",
                    isMonospace = validCycleCount != null
                )
            )
        }

        return ReportSection(
            code = "H",
            title = "Battery",
            subtitle = "Power state, thermal telemetry, and capacity estimates",
            content = ReportSectionContent.KeyValueTable(rows = rows)
        )
    }

    private fun buildStorageSection(storage: StorageInfo): ReportSection {
        val rows = buildList {
            add(
                ReportKeyValueRow(
                    "Total Internal Storage",
                    if (storage.internalTotalBytes >= 0L) {
                        "${FormatUtils.formatStorageDecimal(storage.internalTotalBytes)} (${FormatUtils.formatBytesIec(storage.internalTotalBytes)})"
                    } else {
                        "Unavailable"
                    },
                    isMonospace = storage.internalTotalBytes >= 0L
                )
            )
            add(
                ReportKeyValueRow(
                    "Used Internal Storage",
                    if (storage.internalUsedBytes >= 0L) FormatUtils.formatStorageDecimal(storage.internalUsedBytes)
                    else "Unavailable",
                    isMonospace = storage.internalUsedBytes >= 0L
                )
            )
            add(
                ReportKeyValueRow(
                    "Available Internal Storage",
                    if (storage.internalAvailableBytes >= 0L) FormatUtils.formatStorageDecimal(storage.internalAvailableBytes)
                    else "Unavailable",
                    isMonospace = storage.internalAvailableBytes >= 0L
                )
            )
            add(
                ReportKeyValueRow(
                    "Internal Usage Percentage",
                    if (storage.internalTotalBytes > 0L) "${storage.internalUsagePercent}%" else "Unavailable",
                    isMonospace = storage.internalTotalBytes > 0L
                )
            )

            if (storage.externalVolumes.isEmpty()) {
                add(
                    ReportKeyValueRow(
                        "External / Removable Volumes",
                        "Not detected (No SD card or USB OTG volumes mounted)"
                    )
                )
            } else {
                storage.externalVolumes.forEachIndexed { idx, vol ->
                    val summary = buildString {
                        append("State: ${vol.state}")
                        append(if (vol.isRemovable) " · Removable" else " · Non-removable")
                        if (vol.isEmulated) append(" (Emulated)")
                        if (vol.totalBytes > 0L) {
                            append(" · ${FormatUtils.formatStorageDecimal(vol.usedBytes)} / ${FormatUtils.formatStorageDecimal(vol.totalBytes)} (${vol.usagePercent}%)")
                        }
                    }
                    add(
                        ReportKeyValueRow(
                            label = "External Volume ${idx + 1} (${vol.name})",
                            value = summary,
                            isMonospace = vol.totalBytes > 0L
                        )
                    )
                }
            }
        }

        return ReportSection(
            code = "I",
            title = "Storage",
            subtitle = "Internal partition and mounted removable volumes",
            content = ReportSectionContent.KeyValueTable(
                rows = rows,
                note = storage.restrictionNote
            )
        )
    }

    private fun buildConnectivitySection(
        connectivity: ConnectivityInfo,
        maskIpAddresses: Boolean = true
    ): ReportSection {
        val tone = if (connectivity.isConnected) StatusTone.POSITIVE else StatusTone.NEUTRAL
        val ipv4Display = if (maskIpAddresses) {
            FormatUtils.maskIpAddress(connectivity.ipv4Address)
        } else {
            connectivity.ipv4Address ?: "Unavailable"
        }
        val ipv6Display = if (maskIpAddresses) {
            FormatUtils.maskIpAddress(connectivity.ipv6Address)
        } else {
            connectivity.ipv6Address ?: "Unavailable"
        }
        val rows = buildList {
            add(ReportKeyValueRow("Connection Status", connectivity.connectionStatus, tone = tone))
            add(ReportKeyValueRow("Active Transport", connectivity.activeTransport.ifBlank { "Unavailable" }))
            add(
                ReportKeyValueRow(
                    "Wi-Fi Radio",
                    when (connectivity.wifiEnabled) {
                        true -> if (connectivity.wifiConnected) "Available (Enabled & Connected)" else "Available (Enabled, Idle)"
                        false -> "Disabled"
                        null -> "Unavailable"
                    }
                )
            )
            add(ReportKeyValueRow("Wi-Fi Standard", connectivity.wifiStandard ?: "Unavailable"))
            add(
                ReportKeyValueRow(
                    "Wi-Fi Link Speed",
                    connectivity.wifiLinkSpeedMbps?.let { "$it Mbps" } ?: "Unavailable",
                    isMonospace = connectivity.wifiLinkSpeedMbps != null
                )
            )
            add(
                ReportKeyValueRow(
                    "Wi-Fi Frequency",
                    connectivity.wifiFrequencyMhz?.let { freq ->
                        val band = when {
                            freq >= 5900 -> "6 GHz"
                            freq >= 4900 -> "5 GHz"
                            else -> "2.4 GHz"
                        }
                        "$freq MHz ($band)"
                    } ?: "Unavailable",
                    isMonospace = connectivity.wifiFrequencyMhz != null
                )
            )
            add(
                ReportKeyValueRow(
                    "Wi-Fi Signal Strength",
                    connectivity.wifiRssiDbm?.let { "$it dBm" } ?: "Unavailable",
                    isMonospace = connectivity.wifiRssiDbm != null
                )
            )
            add(
                ReportKeyValueRow(
                    "Bluetooth Status",
                    "Unavailable (Not collected; Bluetooth permission not requested)",
                    tone = StatusTone.NEUTRAL
                )
            )
            add(
                ReportKeyValueRow(
                    "IPv4 Address",
                    ipv4Display,
                    isMonospace = ipv4Display != "Unavailable"
                )
            )
            add(
                ReportKeyValueRow(
                    "IPv6 Address",
                    ipv6Display,
                    isMonospace = ipv6Display != "Unavailable"
                )
            )
            add(
                ReportKeyValueRow(
                    "Metered Connection",
                    connectivity.isMetered?.let { if (it) "Yes" else "No (Unmetered)" } ?: "Unavailable"
                )
            )
            add(ReportKeyValueRow("VPN Active", if (connectivity.isVpnActive) "Yes" else "No"))
            add(
                ReportKeyValueRow(
                    "Estimated Link Bandwidth",
                    if (connectivity.downstreamBandwidthKbps != null || connectivity.upstreamBandwidthKbps != null) {
                        val down = connectivity.downstreamBandwidthKbps?.let { "${it / 1000} Mbps" } ?: "Unavailable"
                        val up = connectivity.upstreamBandwidthKbps?.let { "${it / 1000} Mbps" } ?: "Unavailable"
                        "↓ $down · ↑ $up"
                    } else {
                        "Unavailable"
                    },
                    isMonospace = connectivity.downstreamBandwidthKbps != null || connectivity.upstreamBandwidthKbps != null
                )
            )
            add(ReportKeyValueRow("Mobile Carrier", connectivity.mobileNetworkOperator ?: "Unavailable"))
            add(ReportKeyValueRow("SIM State", connectivity.simState ?: "Unavailable"))
            add(ReportKeyValueRow("Mobile Network Type", connectivity.mobileNetworkType ?: "Unavailable"))
        }

        val baseNotes = connectivity.privacyNotes
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .ifEmpty {
                listOf("Privacy safeguard: Wi-Fi SSID, BSSID, MAC addresses, and credentials are intentionally excluded.")
            }
        val privacyNote = buildList {
            addAll(baseNotes)
            if (maskIpAddresses) {
                add("IPv4 and IPv6 addresses are masked in this report.")
            }
        }.distinct().joinToString("\n")

        return ReportSection(
            code = "J",
            title = "Connectivity",
            subtitle = "Active transport, Wi-Fi radio telemetry, IP stack, and cellular state",
            content = ReportSectionContent.KeyValueTable(
                rows = rows,
                note = privacyNote
            )
        )
    }

    private fun SystemInfo.categoryItems(categoryId: String): Map<String, String> =
        categories.firstOrNull { it.id == categoryId }
            ?.items
            ?.associate { it.label to it.value }
            .orEmpty()

    private val integerMetricFormat = ThreadLocal.withInitial {
        DecimalFormat("#,##0", DecimalFormatSymbols(Locale.US))
    }

    private fun formatSensorMetric(value: Float): String {
        if (value.isNaN() || value.isInfinite()) return "Unavailable"
        val isWhole = abs(value) <= 1e15f && value == truncate(value)
        return when {
            isWhole && abs(value) >= 1000f -> integerMetricFormat.get()!!.format(value.toDouble())
            isWhole -> String.format(Locale.US, "%.0f", value.toDouble())
            else -> String.format(Locale.US, "%.4g", value)
        }
    }

    private fun sensorUnit(rawType: Int, stringType: String?): String? {
        return when (rawType) {
            1, 9, 10, 35 -> "m/s²"
            4, 16 -> "rad/s"
            2, 14 -> "µT"
            5 -> "lux"
            6 -> "hPa"
            8 -> "cm"
            7, 13 -> "°C"
            12 -> "%"
            19 -> "steps"
            21 -> "bpm"
            else -> when (stringType) {
                "android.sensor.accelerometer",
                "android.sensor.gravity",
                "android.sensor.linear_acceleration",
                "android.sensor.accelerometer_uncalibrated" -> "m/s²"
                "android.sensor.gyroscope",
                "android.sensor.gyroscope_uncalibrated" -> "rad/s"
                "android.sensor.magnetic_field",
                "android.sensor.magnetic_field_uncalibrated" -> "µT"
                "android.sensor.light" -> "lux"
                "android.sensor.pressure" -> "hPa"
                "android.sensor.proximity" -> "cm"
                "android.sensor.temperature",
                "android.sensor.ambient_temperature" -> "°C"
                "android.sensor.relative_humidity" -> "%"
                "android.sensor.step_counter" -> "steps"
                "android.sensor.heart_rate" -> "bpm"
                else -> null
            }
        }
    }
}
