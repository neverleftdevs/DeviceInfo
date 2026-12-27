package com.example

import com.example.model.AccessInfo
import com.example.model.AdbAuthorizationState
import com.example.model.AdbInfo
import com.example.model.BatteryInfo
import com.example.model.ConnectivityInfo
import com.example.model.CpuInfo
import com.example.model.DeviceDiagnosticsSnapshot
import com.example.model.DisplayInfo
import com.example.model.GpuInfo
import com.example.model.HardwareInfo
import com.example.model.OverviewInfo
import com.example.model.RamInfo
import com.example.model.RootDetectionState
import com.example.model.RootStatusInfo
import com.example.model.SensorDetail
import com.example.model.ShizukuConnectionState
import com.example.model.ShizukuStatusInfo
import com.example.model.SpecRow
import com.example.model.StatusTone
import com.example.model.StorageInfo
import com.example.model.SystemInfo
import com.example.report.DeviceReportBuilder
import com.example.report.ReportSectionContent
import com.example.util.FormatUtils
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TelemetryNormalizationTest {

    @Test
    fun `normalizeBatteryVoltageMv handles volts, millivolts, microvolts, and invalid inputs`() {
        assertEquals(3000, FormatUtils.normalizeBatteryVoltageMv(3))
        assertEquals("3.00 V (3000 mV)", FormatUtils.formatVoltage(3))

        assertEquals(3820, FormatUtils.normalizeBatteryVoltageMv(3820))
        assertEquals("3.82 V (3820 mV)", FormatUtils.formatVoltage(3820))

        assertEquals(3820, FormatUtils.normalizeBatteryVoltageMv(3_820_000))
        assertEquals("3.82 V (3820 mV)", FormatUtils.formatVoltage(3_820_000))

        assertNull(FormatUtils.normalizeBatteryVoltageMv(0))
        assertNull(FormatUtils.normalizeBatteryVoltageMv(-12))
        assertNull(FormatUtils.normalizeBatteryVoltageMv(50))
        assertNull(FormatUtils.normalizeBatteryVoltageMv(25_000))
        assertEquals("Unavailable", FormatUtils.formatVoltage(0))
        assertEquals("Unavailable", FormatUtils.formatVoltage(50))
        assertEquals("Unavailable", FormatUtils.formatVoltage(null))
    }

    @Test
    fun `normalizeCurrentMa and formatBatteryCurrent handle OEM mA and standard uA scales`() {
        // OEM returns mA directly (600 while discharging -> -600 mA)
        assertEquals(-600.0, FormatUtils.normalizeCurrentMa(600L, isCharging = false)!!, 0.01)
        assertEquals(
            "-600 mA (Discharging)",
            FormatUtils.formatBatteryCurrent(600L, isCharging = false, chargingStatus = "Discharging")
        )

        // Standard Android returns µA (-600_000 while discharging -> -600 mA)
        assertEquals(-600.0, FormatUtils.normalizeCurrentMa(-600_000L, isCharging = false)!!, 0.01)
        assertEquals(
            "-600 mA (Discharging)",
            FormatUtils.formatBatteryCurrent(-600_000L, isCharging = false, chargingStatus = "Discharging")
        )

        // Standard charging in µA and OEM charging in mA
        assertEquals(1800.0, FormatUtils.normalizeCurrentMa(1_800_000L, isCharging = true)!!, 0.01)
        assertEquals(
            "+1800 mA (Charging)",
            FormatUtils.formatBatteryCurrent(1_800_000L, isCharging = true, chargingStatus = "Charging")
        )
        assertEquals(1800.0, FormatUtils.normalizeCurrentMa(1800L, isCharging = true)!!, 0.01)

        // Invalid sentinel readings
        assertNull(FormatUtils.normalizeCurrentMa(Long.MIN_VALUE, isCharging = false))
        assertNull(FormatUtils.normalizeCurrentMa(Int.MIN_VALUE.toLong(), isCharging = false))
        assertNull(FormatUtils.normalizeCurrentMa(0L, isCharging = false))
        assertEquals("Unavailable", FormatUtils.formatBatteryCurrent(null, isCharging = false))
        assertEquals("Unavailable", FormatUtils.formatBatteryCurrent(0L, isCharging = true))
    }

    @Test
    fun `formatBatteryPower calculates power in Watts correctly`() {
        assertEquals(
            "+1.93 W (Charging)",
            FormatUtils.formatBatteryPower(
                voltageMv = 3850,
                currentNowMicroAmps = 500_000L,
                isCharging = true,
                chargingStatus = "Charging"
            )
        )
        assertEquals(
            "-2.0 W (Discharging)",
            FormatUtils.formatBatteryPower(
                voltageMv = 4000,
                currentNowMicroAmps = -500_000L,
                isCharging = false,
                chargingStatus = "Discharging"
            )
        )
        assertEquals("Unavailable", FormatUtils.formatBatteryPower(null, 500_000L, true))
        assertEquals("Unavailable", FormatUtils.formatBatteryPower(3850, null, true))
    }

    @Test
    fun `calculatePercentage rounds rather than floors`() {
        // 4.91 / 7.36 = 66.71% -> 67% (was floored to 66%)
        assertEquals(67, FormatUtils.calculatePercentage(491L, 736L))
        // 4.83 / 7.36 = 65.625% -> 66% (was floored to 65%)
        assertEquals(66, FormatUtils.calculatePercentage(483L, 736L))
        // 94.18 / 111.06 = 84.80% -> 85% (was floored to 84%)
        assertEquals(85, FormatUtils.calculatePercentage(9418L, 11106L))

        assertEquals(0, FormatUtils.calculatePercentage(0L, 0L))
        assertEquals(0, FormatUtils.calculatePercentage(-10L, 100L))
        assertEquals(100, FormatUtils.calculatePercentage(150L, 100L))
    }

    @Test
    fun `formatBytesIec uses GiB units cleanly without double GB labels`() {
        val bytes = 111_067_897_856L // ~103.44 GiB, ~111.07 GB
        val iec = FormatUtils.formatBytesIec(bytes)
        val dec = FormatUtils.formatStorageDecimal(bytes)
        assertTrue(iec.endsWith(" GiB"))
        assertFalse(iec.contains("GB"))
        assertTrue(dec.endsWith(" GB"))
    }

    @Test
    fun `maskIpAddress masks IPv4 and IPv6 addresses consistently`() {
        assertEquals("192.168.*.*", FormatUtils.maskIpAddress("192.168.1.42"))
        assertEquals("2409:40d5:****", FormatUtils.maskIpAddress("2409:40d5:1234::1"))
        assertEquals("fe80:1:****", FormatUtils.maskIpAddress("fe80::1%wlan0"))
        assertEquals("Unavailable", FormatUtils.maskIpAddress(null))
        assertEquals("Unavailable", FormatUtils.maskIpAddress(""))
        assertEquals("Unavailable", FormatUtils.maskIpAddress("Unavailable"))
    }

    @Test
    fun `DeviceReportBuilder masks IPs by default, cleans sensor units and power, and omits cycle count 0`() {
        val snapshot = createSnapshot()
        val maskedReport = DeviceReportBuilder.build(
            snapshot = snapshot,
            appVersion = "1.1.1",
            generatedAtMillis = 1_700_000_000_000L,
            zoneId = ZoneId.of("UTC"),
            maskIpAddresses = true
        )
        val jMasked = (maskedReport.sections.first { it.code == "J" }.content as ReportSectionContent.KeyValueTable)
            .rows.associate { it.label to it.value }
        assertEquals("192.168.*.*", jMasked["IPv4 Address"])
        assertEquals("2409:40d5:****", jMasked["IPv6 Address"])

        val unmaskedReport = DeviceReportBuilder.build(
            snapshot = snapshot,
            appVersion = "1.1.1",
            generatedAtMillis = 1_700_000_000_000L,
            zoneId = ZoneId.of("UTC"),
            maskIpAddresses = false
        )
        val jUnmasked = (unmaskedReport.sections.first { it.code == "J" }.content as ReportSectionContent.KeyValueTable)
            .rows.associate { it.label to it.value }
        assertEquals("192.168.1.42", jUnmasked["IPv4 Address"])
        assertEquals("2409:40d5:1234::1", jUnmasked["IPv6 Address"])

        val eSensors = (maskedReport.sections.first { it.code == "E" }.content as ReportSectionContent.SensorTable).rows
        // Accelerometer: stringType only (no duplicate typeName line), m/s² unit, 0.00 mA -> N/A
        assertEquals("android.sensor.accelerometer", eSensors[0].typeSummary)
        assertTrue(eSensors[0].resolutionAndRange.contains("m/s²"))
        assertEquals("N/A", eSensors[0].power)
        // Custom sensor with no stringType + large integer maxRange
        assertEquals("Custom Sensor (Type 33171005)", eSensors[1].typeSummary)
        assertTrue(eSensors[1].resolutionAndRange.contains("2,147,483,648"))
        assertEquals("Unavailable", eSensors[1].power)

        // Section G: ADB status uses clean em-dash instead of nested parentheses
        val gRows = (maskedReport.sections.first { it.code == "G" }.content as ReportSectionContent.KeyValueTable)
            .rows.associate { it.label to it.value }
        assertFalse(gRows["ADB Authorization Status"]!!.contains("(Enabled;"))
        assertTrue(gRows["ADB Authorization Status"]!!.startsWith("Auth Unverified — "))

        // Section H: Voltage, Discharging Current, and 0 Cycle Count -> Unavailable
        val hRows = (maskedReport.sections.first { it.code == "H" }.content as ReportSectionContent.KeyValueTable)
            .rows.associate { it.label to it.value }
        assertEquals("3.82 V (3820 mV)", hRows["Voltage"])
        assertEquals("-600 mA (Discharging)", hRows["Instantaneous Current"])
        assertEquals("Unavailable", hRows["Charge Cycle Count"])

        // Section I: GiB label rather than double GB
        val iRows = (maskedReport.sections.first { it.code == "I" }.content as ReportSectionContent.KeyValueTable)
            .rows.associate { it.label to it.value }
        assertTrue(iRows["Total Internal Storage"]!!.contains("GiB"))
    }

    private fun createSnapshot(): DeviceDiagnosticsSnapshot {
        return DeviceDiagnosticsSnapshot(
            overview = OverviewInfo(
                manufacturer = "realme",
                model = "RMX3870",
                deviceName = "Realme P1 5G",
                marketCodename = "RMX3870L1",
                androidVersion = "16",
                apiLevel = 36,
                securityPatchLevel = "2026-03-05",
                cpuArchitecture = "aarch64",
                totalRamBytes = 8L * 1024 * 1024 * 1024,
                usedRamBytes = 5L * 1024 * 1024 * 1024,
                ramUsagePercent = 67,
                internalStorageTotalBytes = 111_060_000_000L,
                internalStorageUsedBytes = 94_180_000_000L,
                internalStoragePercent = 85,
                batteryPercent = 42,
                isCharging = false,
                screenResolution = "1080 × 2400",
                refreshRateHz = 60f,
                maxRefreshRateHz = 120f,
                batteryTempCelsius = 31.1f,
                rootSummary = "Not Available",
                rootTone = StatusTone.CRITICAL,
                shizukuSummary = "Not Running",
                shizukuTone = StatusTone.CRITICAL
            ),
            hardware = HardwareInfo(
                cpu = CpuInfo(
                    architecture = "aarch64",
                    supportedAbis = listOf("arm64-v8a"),
                    coreCount = 8,
                    hardware = "mt6877",
                    processorModel = "MediaTek Dimensity 7050",
                    socManufacturer = "MediaTek",
                    socModel = "MT6877TT",
                    coreFrequencies = emptyList(),
                    frequencyAccessRestricted = true,
                    governor = null
                ),
                gpu = GpuInfo(
                    renderer = "Mali-G68 MC4",
                    vendor = "ARM",
                    openGlEsVersion = "OpenGL ES 3.2",
                    glslVersion = null,
                    maxTextureSize = 8192,
                    vulkanSupported = true,
                    vulkanLevel = "Vulkan 1.3",
                    capabilities = emptyList()
                ),
                ram = RamInfo(
                    totalBytes = 8L * 1024 * 1024 * 1024,
                    availableBytes = 3L * 1024 * 1024 * 1024,
                    usedBytes = 5L * 1024 * 1024 * 1024,
                    usagePercent = 67,
                    lowMemory = false,
                    thresholdBytes = 256L * 1024 * 1024
                ),
                display = DisplayInfo(
                    resolutionPx = "1080 × 2400",
                    widthPx = 1080,
                    heightPx = 2400,
                    densityDpi = 480,
                    densityBucket = "xxhdpi",
                    refreshRateHz = 60f,
                    supportedRefreshRates = listOf(60f, 120f),
                    xdpi = 400f,
                    ydpi = 400f,
                    diagonalInches = 6.67,
                    hdrCapabilities = emptyList(),
                    hdrSupported = false,
                    wideColorGamut = true,
                    cutoutPresent = true,
                    arrSupported = false
                ),
                sensors = listOf(
                    SensorDetail(
                        displayName = "Accelerometer",
                        rawName = "oplus_acc",
                        typeName = "Accelerometer",
                        stringType = "android.sensor.accelerometer",
                        rawType = 1,
                        vendor = "QST",
                        version = 1,
                        powerMa = 0f,
                        resolution = 0.0023956299f,
                        maxRange = 78.4532f,
                        isWakeUp = false
                    ),
                    SensorDetail(
                        displayName = "OPLUS Custom Sensor",
                        rawName = "oplus_custom",
                        typeName = "Custom Sensor",
                        stringType = null,
                        rawType = 33171005,
                        vendor = "OPLUS",
                        version = 1,
                        powerMa = -1f,
                        resolution = 1f,
                        maxRange = 2_147_483_647f,
                        isWakeUp = false
                    )
                )
            ),
            system = SystemInfo(
                androidVersion = "16",
                apiLevel = 36,
                buildId = "BP2A.250605.031",
                buildFingerprint = "realme/RMX3870/RMX3870L1:16/BP2A.250605.031:user/release-keys",
                kernelVersion = "Linux version 5.10.209",
                securityPatchLevel = "2026-03-05",
                bootloader = "unknown",
                architecture = "aarch64",
                manufacturer = "realme",
                model = "RMX3870",
                hardwareName = "mt6877",
                supportedAbis = listOf("arm64-v8a"),
                playServicesVersion = "26.50.31",
                categories = emptyList()
            ),
            access = AccessInfo(
                root = RootStatusInfo(
                    state = RootDetectionState.NOT_DETECTED,
                    headline = "Not Available",
                    explanation = "No root detected.",
                    suBinaryFound = false,
                    suBinaryPaths = emptyList(),
                    magiskInstalled = false,
                    kernelSuInstalled = false,
                    aPatchInstalled = false,
                    detectedRootManager = "Not Detected",
                    installedManagers = emptyList(),
                    rootAccessVerified = null,
                    testKeysDetected = false,
                    busyBoxFound = false,
                    checkNotes = emptyList()
                ),
                shizuku = ShizukuStatusInfo(
                    state = ShizukuConnectionState.NOT_RUNNING,
                    headline = "Not Running",
                    explanation = "Stopped",
                    isInstalled = false,
                    installedVersion = null,
                    implementationName = null,
                    managerPackageName = null,
                    isServiceRunning = false,
                    apiVersion = null,
                    serverUid = null,
                    permissionGranted = null,
                    binderAccessible = false,
                    isPreV11 = false,
                    shouldShowRationale = false,
                    lastPermissionDenied = false
                ),
                adb = AdbInfo(
                    usbDebuggingEnabled = true,
                    developerOptionsEnabled = true,
                    authorizationState = AdbAuthorizationState.ENABLED_AUTHORIZATION_RESTRICTED,
                    statusHeadline = "Auth Unverified",
                    statusTone = StatusTone.WARNING,
                    statusExplanation = "Enabled",
                    usbConnectionSummary = "Enabled; authorization unverified (permission restricted)",
                    adbProperties = emptyList(),
                    restrictionNotes = emptyList()
                )
            ),
            battery = BatteryInfo(
                percentage = 42,
                chargingStatus = "Discharging",
                isCharging = false,
                chargingSource = "Battery",
                temperatureCelsius = 31.1f,
                voltageMv = 3820,
                technology = "Li-poly",
                health = "Good",
                capacityMah = 5000.0,
                capacityNote = null,
                currentNowMicroAmps = 600L,
                chargeCounterMicroAh = 2_100_000L,
                cycleCount = 0
            ),
            storage = StorageInfo(
                internalTotalBytes = 111_060_000_000L,
                internalUsedBytes = 94_180_000_000L,
                internalAvailableBytes = 16_880_000_000L,
                internalUsagePercent = 85,
                externalVolumes = emptyList(),
                restrictionNote = null
            ),
            connectivity = ConnectivityInfo(
                isConnected = true,
                connectionStatus = "Connected (Validated)",
                activeTransport = "Mobile Data",
                wifiEnabled = false,
                wifiConnected = false,
                wifiLinkSpeedMbps = null,
                wifiFrequencyMhz = null,
                wifiRssiDbm = null,
                wifiStandard = null,
                ipv4Address = "192.168.1.42",
                ipv6Address = "2409:40d5:1234::1",
                isMetered = true,
                isVpnActive = false,
                downstreamBandwidthKbps = 50_000,
                upstreamBandwidthKbps = 10_000,
                mobileNetworkOperator = "Jio",
                mobileNetworkType = "5G",
                simState = "Ready",
                privacyNotes = emptyList()
            ),
            lastUpdatedMillis = 1_700_000_000_000L
        )
    }
}
