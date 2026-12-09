package com.example

import com.example.model.AccessInfo
import com.example.model.AdbAuthorizationState
import com.example.model.AdbInfo
import com.example.model.BatteryInfo
import com.example.model.ConnectivityInfo
import com.example.model.CpuCoreFrequency
import com.example.model.CpuInfo
import com.example.model.DeviceDiagnosticsSnapshot
import com.example.model.DisplayInfo
import com.example.model.GpuInfo
import com.example.model.HardwareInfo
import com.example.model.IntegrityCheckItem
import com.example.model.IntegrityCheckOutcome
import com.example.model.IntegrityReport
import com.example.model.OverviewInfo
import com.example.model.PlayIntegrityReport
import com.example.model.RamInfo
import com.example.model.RootDetectionState
import com.example.model.RootManagerMatch
import com.example.model.RootStatusInfo
import com.example.model.SensorDetail
import com.example.model.ShizukuConnectionState
import com.example.model.ShizukuStatusInfo
import com.example.model.SpecRow
import com.example.model.StatusTone
import com.example.model.StorageInfo
import com.example.model.StorageVolumeDetail
import com.example.model.SystemCategory
import com.example.model.SystemInfo
import com.example.report.DeviceReportBuilder
import com.example.report.DeviceReportNaming
import com.example.report.ReportSectionContent
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceReportBuilderTest {

    private fun sampleSnapshot(
        sensors: List<SensorDetail> = defaultSensors(),
        externalVolumes: List<StorageVolumeDetail> = emptyList(),
        apiLevel: Int = 33,
        rootVerified: Boolean? = null,
        frequencyRestricted: Boolean = true,
        cycleCount: Int? = null
    ): DeviceDiagnosticsSnapshot {
        val overview = OverviewInfo(
            manufacturer = "Google",
            model = "Pixel 7",
            deviceName = "Pixel 7",
            marketCodename = "panther",
            androidVersion = "13",
            apiLevel = apiLevel,
            securityPatchLevel = "2026-03-05",
            cpuArchitecture = "aarch64",
            totalRamBytes = 8L * 1024 * 1024 * 1024,
            usedRamBytes = 5L * 1024 * 1024 * 1024,
            ramUsagePercent = 62,
            internalStorageTotalBytes = 128_000_000_000L,
            internalStorageUsedBytes = 64_000_000_000L,
            internalStoragePercent = 50,
            batteryPercent = 82,
            isCharging = true,
            screenResolution = "1080 × 2400",
            refreshRateHz = 90f,
            rootSummary = "Not Available",
            rootTone = StatusTone.CRITICAL,
            shizukuSummary = "Connected",
            shizukuTone = StatusTone.POSITIVE
        )
        val hardware = HardwareInfo(
            cpu = CpuInfo(
                architecture = "aarch64",
                supportedAbis = listOf("arm64-v8a", "armeabi-v7a"),
                coreCount = 8,
                hardware = "gs201",
                processorModel = "Google Tensor G2",
                socManufacturer = "Google",
                socModel = "GS201",
                coreFrequencies = if (frequencyRestricted) emptyList() else listOf(
                    CpuCoreFrequency(0, 1_800_000L, 300_000L, 1_803_000L)
                ),
                frequencyAccessRestricted = frequencyRestricted,
                governor = if (frequencyRestricted) null else "schedutil"
            ),
            gpu = GpuInfo(
                renderer = "Mali-G710 MP7",
                vendor = "ARM",
                openGlEsVersion = "OpenGL ES 3.2 v1.r38p1",
                glslVersion = "OpenGL ES GLSL ES 3.20",
                maxTextureSize = 16384,
                vulkanSupported = true,
                vulkanLevel = "Vulkan 1.3 (Hardware Level)",
                capabilities = listOf("ETC2", "ASTC LDR")
            ),
            ram = RamInfo(
                totalBytes = 8L * 1024 * 1024 * 1024,
                availableBytes = 3L * 1024 * 1024 * 1024,
                usedBytes = 5L * 1024 * 1024 * 1024,
                usagePercent = 62,
                lowMemory = false,
                thresholdBytes = 256L * 1024 * 1024
            ),
            display = DisplayInfo(
                resolutionPx = "1080 × 2400",
                widthPx = 1080,
                heightPx = 2400,
                densityDpi = 420,
                densityBucket = "xxhdpi",
                refreshRateHz = 90f,
                supportedRefreshRates = listOf(60f, 90f),
                xdpi = 416.3f,
                ydpi = 416.8f,
                diagonalInches = 6.32,
                hdrCapabilities = listOf("HDR10", "HLG"),
                hdrSupported = true,
                wideColorGamut = true,
                cutoutPresent = true
            ),
            sensors = sensors
        )
        val system = SystemInfo(
            androidVersion = "13",
            apiLevel = apiLevel,
            buildId = "TQ3A.230901.001",
            buildFingerprint = "google/panther/panther:13/TQ3A.230901.001/10750268:user/release-keys",
            kernelVersion = "Linux version 5.10.149-android13-4-00001-g123456789abc (build-user@build-host) #1 SMP PREEMPT",
            securityPatchLevel = "2026-03-05",
            bootloader = "cloudripper-1.0-10542123",
            architecture = "aarch64",
            manufacturer = "Google",
            model = "Pixel 7",
            hardwareName = "panther",
            supportedAbis = listOf("arm64-v8a", "armeabi-v7a"),
            playServicesVersion = "24.10.17 (241017000)",
            categories = listOf(
                SystemCategory(
                    id = "os_build",
                    title = "Operating System & Build",
                    subtitle = "Android 13 (API $apiLevel)",
                    items = listOf(
                        SpecRow("Android Version", "13 (Tiramisu)"),
                        SpecRow("Build Display", "TQ3A.230901.001"),
                        SpecRow("Build Type & Tags", "user / release-keys"),
                        SpecRow("Java / ART Runtime", "Dalvik 2.1.0")
                    )
                ),
                SystemCategory(
                    id = "device_identity",
                    title = "Device Identity & Architecture",
                    subtitle = "Google Pixel 7",
                    items = listOf(
                        SpecRow("Brand", "Google"),
                        SpecRow("Product", "panther"),
                        SpecRow("Board", "gs201"),
                        SpecRow("System Architecture", "aarch64")
                    )
                ),
                SystemCategory(
                    id = "kernel_boot",
                    title = "Kernel, Bootloader & Platform",
                    subtitle = "Bootloader cloudripper",
                    items = listOf(
                        SpecRow("Baseband / Radio", "g5300q-230626-230811-B-10644156"),
                        SpecRow("Verified Boot State", "GREEN"),
                        SpecRow("Bootloader Lock Property", "Locked (1)"),
                        SpecRow("SELinux Status", "Enforcing"),
                        SpecRow("Project Treble", "Supported"),
                        SpecRow("Seamless A/B Updates", "Supported")
                    )
                ),
                SystemCategory(
                    id = "google_services",
                    title = "Google Services & Environment",
                    subtitle = "Play Services",
                    items = listOf(
                        SpecRow("Google Play Store", "40.1.19-31 (84011900)"),
                        SpecRow("System Locale", "en-US"),
                        SpecRow("Time Zone", "America/Los_Angeles")
                    )
                )
            )
        )
        val access = AccessInfo(
            root = RootStatusInfo(
                state = RootDetectionState.NOT_DETECTED,
                headline = "Not Available",
                explanation = "No root binary detected.",
                suBinaryFound = false,
                suBinaryPaths = emptyList(),
                magiskInstalled = false,
                kernelSuInstalled = false,
                aPatchInstalled = false,
                detectedRootManager = "Not Detected",
                installedManagers = emptyList(),
                rootAccessVerified = rootVerified,
                testKeysDetected = false,
                busyBoxFound = false,
                checkNotes = listOf("Passive binary check only.")
            ),
            shizuku = ShizukuStatusInfo(
                state = ShizukuConnectionState.CONNECTED,
                headline = "Connected",
                explanation = "Shizuku service authorized.",
                isInstalled = true,
                installedVersion = "13.5.4",
                implementationName = "Shizuku",
                managerPackageName = "moe.shizuku.privileged.api",
                isServiceRunning = true,
                apiVersion = 13,
                serverUid = 2000,
                permissionGranted = true,
                binderAccessible = true,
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
                statusExplanation = "USB debugging is enabled.",
                usbConnectionSummary = "Enabled; RSA trust cannot be verified without root/ADB.",
                adbProperties = listOf(SpecRow("ADB Transport", "usb")),
                restrictionNotes = listOf("RSA authorization keys are private to /data/misc/adb.")
            )
        )
        val battery = BatteryInfo(
            percentage = 82,
            chargingStatus = "Charging",
            isCharging = true,
            chargingSource = "USB-C PD",
            temperatureCelsius = 31.5f,
            voltageMv = 4210,
            technology = "Li-ion",
            health = "Good",
            capacityMah = 4355.0,
            capacityNote = "Estimated via PowerProfile",
            currentNowMicroAmps = 1_450_000L,
            chargeCounterMicroAh = 3_570_000L,
            cycleCount = cycleCount
        )
        val storage = StorageInfo(
            internalTotalBytes = 128_000_000_000L,
            internalUsedBytes = 64_000_000_000L,
            internalAvailableBytes = 64_000_000_000L,
            internalUsagePercent = 50,
            externalVolumes = externalVolumes,
            restrictionNote = "Android scoped storage isolates app-private directories."
        )
        val connectivity = ConnectivityInfo(
            isConnected = true,
            connectionStatus = "Connected (Validated)",
            activeTransport = "Wi-Fi",
            wifiEnabled = true,
            wifiConnected = true,
            wifiLinkSpeedMbps = 866,
            wifiFrequencyMhz = 5180,
            wifiRssiDbm = -54,
            wifiStandard = "Wi-Fi 6 (802.11ax)",
            ipv4Address = "192.168.1.42",
            ipv6Address = "fe80::1",
            isMetered = false,
            isVpnActive = false,
            downstreamBandwidthKbps = 450_000,
            upstreamBandwidthKbps = 120_000,
            mobileNetworkOperator = "T-Mobile",
            mobileNetworkType = "5G NR",
            simState = "Ready",
            privacyNotes = listOf("SSID, BSSID, and MAC addresses are omitted for privacy.")
        )

        return DeviceDiagnosticsSnapshot(
            overview = overview,
            hardware = hardware,
            system = system,
            access = access,
            battery = battery,
            storage = storage,
            connectivity = connectivity,
            lastUpdatedMillis = 1_700_000_000_000L
        )
    }

    private fun defaultSensors(): List<SensorDetail> = listOf(
        SensorDetail(
            displayName = "Accelerometer",
            rawName = "BMI260 Accelerometer",
            typeName = "Accelerometer",
            stringType = "android.sensor.accelerometer",
            rawType = 1,
            vendor = "Bosch",
            version = 1,
            powerMa = 0.25f,
            resolution = 0.0023956299f,
            maxRange = 78.4532f,
            isWakeUp = false
        ),
        SensorDetail(
            displayName = "Step Detector",
            rawName = "STEP_DETECTOR_WAKEUP",
            typeName = "Step Detector",
            stringType = "android.sensor.step_detector",
            rawType = 18,
            vendor = "Google",
            version = 2,
            powerMa = -1f,
            resolution = 1.0f,
            maxRange = 1.0f,
            isWakeUp = true
        )
    )

    @Test
    fun `default filename uses DeviceInfo_Report_YYYY-MM-DD pdf convention`() {
        val zone = ZoneId.of("UTC")
        val millis = LocalDateTime.of(2026, 4, 9, 14, 30, 0).atZone(zone).toInstant().toEpochMilli()
        assertEquals(
            "DeviceInfo_Report_2026-04-09.pdf",
            DeviceReportNaming.defaultFileName(millis, zone)
        )
    }

    @Test
    fun `report includes all sections A through J matching source snapshot`() {
        val snapshot = sampleSnapshot()
        val report = DeviceReportBuilder.build(
            snapshot = snapshot,
            appVersion = "1.0.0",
            generatedAtMillis = snapshot.lastUpdatedMillis,
            integrityReport = null,
            zoneId = ZoneId.of("UTC")
        )

        assertEquals(listOf("A", "B", "C", "D", "E", "F", "G", "H", "I", "J"), report.sections.map { it.code })
        assertEquals("Google Pixel 7", report.deviceSummary)
        assertEquals("1.0", report.schemaVersion)

        val sectionRows = report.sections.associate { section ->
            section.code to when (val c = section.content) {
                is ReportSectionContent.KeyValueTable -> c.rows.associate { it.label to it.value }
                is ReportSectionContent.SensorTable -> emptyMap()
            }
        }

        // Section A
        assertEquals("Google", sectionRows["A"]!!["Manufacturer"])
        assertEquals("panther", sectionRows["A"]!!["Device Codename"])

        // Section B: frequency restriction reported honestly
        assertTrue(sectionRows["B"]!!["CPU Frequency Access"]!!.contains("Permission denied", ignoreCase = true))
        assertEquals("Mali-G710 MP7", sectionRows["B"]!!["GPU Renderer"])

        // Section E: sensors table with wake-up formatting and negative power guard
        val sensorContent = report.sections.first { it.code == "E" }.content as ReportSectionContent.SensorTable
        assertEquals(2, sensorContent.totalCount)
        assertEquals("Accelerometer", sensorContent.rows[0].displayName)
        assertEquals("0.25 mA", sensorContent.rows[0].power)
        assertEquals("Step Detector (Wake-up)", sensorContent.rows[1].displayName)
        assertEquals("Unavailable", sensorContent.rows[1].power)

        // Section F: unrun integrity check explicitly marked Not checked
        assertTrue(sectionRows["F"]!!["Android Integrity Check"]!!.startsWith("Not checked"))

        // Section G: root passive-only shows Not Available + Not checked verification + single Root Manager
        assertEquals("Not Available", sectionRows["G"]!!["Root Access"])
        assertTrue(sectionRows["G"]!!["Root Verification Check"]!!.startsWith("Not checked"))
        assertEquals("Not Detected", sectionRows["G"]!!["Root Manager"])
        assertEquals("Connected", sectionRows["G"]!!["Shizuku Connection Status"])

        // Section H: cycle count on API 33 marked Not supported
        assertTrue(sectionRows["H"]!!["Charge Cycle Count"]!!.startsWith("Not supported"))

        // Section I: no external volumes marked Not detected
        assertTrue(sectionRows["I"]!!["External / Removable Volumes"]!!.startsWith("Not detected"))

        // Section J: Bluetooth explicitly marked Unavailable without inventing permissions
        assertTrue(sectionRows["J"]!!["Bluetooth Status"]!!.contains("Bluetooth permission not requested"))
    }

    @Test
    fun `report includes verified integrity summary and empty sensor handling`() {
        val snapshot = sampleSnapshot(
            sensors = emptyList(),
            apiLevel = 35,
            rootVerified = true,
            frequencyRestricted = false,
            cycleCount = null
        )
        val integrity = IntegrityReport(
            checkedAtMillis = 1_700_000_000_000L,
            deviceChecks = listOf(
                IntegrityCheckItem("boot", "Verified Boot", "GREEN", "Boot verified", IntegrityCheckOutcome.PASSED)
            ),
            playIntegrity = PlayIntegrityReport(
                apiAvailable = true,
                cloudProjectConfigured = false,
                serverVerificationConfigured = false,
                tokenAcquired = false,
                statusHeadline = "Not Configured",
                statusExplanation = "No cloud project",
                verdicts = emptyList()
            ),
            passedCount = 1,
            warningCount = 0,
            failedCount = 0,
            unavailableCount = 0
        )

        val report = DeviceReportBuilder.build(
            snapshot = snapshot,
            appVersion = "1.0.0",
            generatedAtMillis = snapshot.lastUpdatedMillis,
            integrityReport = integrity,
            zoneId = ZoneId.of("UTC")
        )

        val sensorSection = report.sections.first { it.code == "E" }.content as ReportSectionContent.SensorTable
        assertEquals(0, sensorSection.totalCount)
        assertTrue(sensorSection.rows.isEmpty())
        assertTrue(sensorSection.emptyMessage.contains("Not detected"))

        val fRows = (report.sections.first { it.code == "F" }.content as ReportSectionContent.KeyValueTable)
            .rows.associate { it.label to it.value }
        assertTrue(fRows["Android Integrity Check"]!!.startsWith("Checked (1 passed"))
        assertEquals("GREEN", fRows["Integrity · Verified Boot"])

        val gRows = (report.sections.first { it.code == "G" }.content as ReportSectionContent.KeyValueTable)
            .rows.associate { it.label to it.value }
        assertEquals("Available", gRows["Root Access"])
        assertTrue(gRows["Root Verification Check"]!!.startsWith("Available"))

        val hRows = (report.sections.first { it.code == "H" }.content as ReportSectionContent.KeyValueTable)
            .rows.associate { it.label to it.value }
        assertEquals("Unavailable", hRows["Charge Cycle Count"])

        // Ensure no SSID or MAC address labels appear in Connectivity rows
        val jLabels = (report.sections.first { it.code == "J" }.content as ReportSectionContent.KeyValueTable)
            .rows.map { it.label }
        assertFalse(jLabels.any { it.contains("SSID", ignoreCase = true) || it.contains("MAC", ignoreCase = true) })
    }
}
