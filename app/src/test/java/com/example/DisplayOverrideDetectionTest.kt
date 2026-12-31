package com.example

import android.content.Context
import android.hardware.display.DisplayManager
import android.view.Display
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.data.hardware.DisplayInfoCollector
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
import com.example.model.ShizukuConnectionState
import com.example.model.ShizukuStatusInfo
import com.example.model.SpecRow
import com.example.model.StatusTone
import com.example.model.StorageInfo
import com.example.model.SystemInfo
import com.example.model.ThemeMode
import com.example.report.DeviceReportBuilder
import com.example.report.ReportSectionContent
import com.example.ui.screens.HardwareScreen
import com.example.ui.theme.DeviceInfoTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowDisplayManager

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class DisplayOverrideDetectionTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun hardwareWithDisplay(display: DisplayInfo): HardwareInfo = HardwareInfo(
        cpu = CpuInfo(
            architecture = "aarch64",
            supportedAbis = listOf("arm64-v8a"),
            coreCount = 8,
            hardware = "qcom",
            processorModel = "Snapdragon 8 Gen 3",
            socManufacturer = "Qualcomm",
            socModel = "SM8650",
            coreFrequencies = emptyList(),
            frequencyAccessRestricted = false,
            governor = null
        ),
        gpu = GpuInfo(
            renderer = "Adreno 750",
            vendor = "Qualcomm",
            openGlEsVersion = "OpenGL ES 3.2",
            glslVersion = "3.20",
            maxTextureSize = 16384,
            vulkanSupported = true,
            vulkanLevel = "1.3",
            capabilities = emptyList()
        ),
        ram = RamInfo(
            totalBytes = 12L * 1024 * 1024 * 1024,
            availableBytes = 6L * 1024 * 1024 * 1024,
            usedBytes = 6L * 1024 * 1024 * 1024,
            usagePercent = 50,
            lowMemory = false,
            thresholdBytes = 256L * 1024 * 1024
        ),
        display = display,
        sensors = emptyList()
    )

    private fun snapshotWithDisplay(display: DisplayInfo): DeviceDiagnosticsSnapshot {
        val hw = hardwareWithDisplay(display)
        return DeviceDiagnosticsSnapshot(
            overview = OverviewInfo(
                manufacturer = "Google",
                model = "Pixel 7",
                deviceName = "Pixel 7",
                marketCodename = "panther",
                androidVersion = "14",
                apiLevel = 34,
                securityPatchLevel = "2026-03-05",
                cpuArchitecture = "aarch64",
                totalRamBytes = hw.ram.totalBytes,
                usedRamBytes = hw.ram.usedBytes,
                ramUsagePercent = hw.ram.usagePercent,
                internalStorageTotalBytes = 128_000_000_000L,
                internalStorageUsedBytes = 64_000_000_000L,
                internalStoragePercent = 50,
                batteryPercent = 80,
                isCharging = false,
                screenResolution = display.resolutionPx,
                refreshRateHz = display.refreshRateHz,
                rootSummary = "Not Available",
                rootTone = StatusTone.CRITICAL,
                shizukuSummary = "Connected",
                shizukuTone = StatusTone.POSITIVE,
                nativeScreenResolution = display.nativeResolutionPx,
                isResolutionOverridden = display.isResolutionOverridden,
                densityDpi = display.densityDpi,
                nativeDensityDpi = display.nativeDensityDpi,
                isDensityOverridden = display.isDensityOverridden
            ),
            hardware = hw,
            system = SystemInfo(
                androidVersion = "14",
                apiLevel = 34,
                buildId = "UP1A",
                buildFingerprint = "google/panther/panther:14/UP1A:user/release-keys",
                kernelVersion = "5.10",
                securityPatchLevel = "2026-03-05",
                bootloader = "1.0",
                architecture = "aarch64",
                manufacturer = "Google",
                model = "Pixel 7",
                hardwareName = "panther",
                supportedAbis = listOf("arm64-v8a", "armeabi-v7a"),
                playServicesVersion = "24.10.17 (241017000)",
                categories = emptyList()
            ),
            access = AccessInfo(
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
                    rootAccessVerified = null,
                    testKeysDetected = false,
                    busyBoxFound = false,
                    checkNotes = emptyList()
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
                    usbConnectionSummary = "Enabled",
                    adbProperties = listOf(SpecRow("ADB Transport", "usb")),
                    restrictionNotes = emptyList()
                )
            ),
            battery = BatteryInfo(
                percentage = 80,
                chargingStatus = "Discharging",
                isCharging = false,
                chargingSource = "None",
                temperatureCelsius = 30f,
                voltageMv = 3900,
                technology = "Li-ion",
                health = "Good",
                capacityMah = 4355.0,
                capacityNote = "Estimated",
                currentNowMicroAmps = null,
                chargeCounterMicroAh = null,
                cycleCount = null
            ),
            storage = StorageInfo(
                internalTotalBytes = 128_000_000_000L,
                internalUsedBytes = 64_000_000_000L,
                internalAvailableBytes = 64_000_000_000L,
                internalUsagePercent = 50,
                externalVolumes = emptyList(),
                restrictionNote = "Scoped storage"
            ),
            connectivity = ConnectivityInfo(
                isConnected = true,
                connectionStatus = "Connected",
                activeTransport = "Wi-Fi",
                wifiEnabled = true,
                wifiConnected = true,
                wifiLinkSpeedMbps = 400,
                wifiFrequencyMhz = 5180,
                wifiRssiDbm = -55,
                wifiStandard = "Wi-Fi 6",
                ipv4Address = "192.168.1.2",
                ipv6Address = null,
                isMetered = false,
                isVpnActive = false,
                downstreamBandwidthKbps = 400_000,
                upstreamBandwidthKbps = 100_000,
                mobileNetworkOperator = null,
                mobileNetworkType = null,
                simState = "Absent",
                privacyNotes = emptyList()
            ),
            lastUpdatedMillis = 1_700_000_000_000L
        )
    }

    @Test
    @Config(qualifiers = "w1080dp-h2400dp-mdpi")
    fun `collector detects wm size resolution override and wm density override live`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dm = context.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
        val display = dm.getDisplay(Display.DEFAULT_DISPLAY)!!
        val shadowDisplay = shadowOf(display)

        // Ensure physical active mode is 1080 x 2400 @ 120 Hz
        val activeModeId = display.mode?.modeId ?: 0
        val nativeMode = ShadowDisplayManager.ModeBuilder.modeBuilder(activeModeId)
            .setWidth(1080)
            .setHeight(2400)
            .setRefreshRate(120f)
            .build()
        ShadowDisplayManager.setSupportedModes(Display.DEFAULT_DISPLAY, nativeMode)

        // Baseline: unchanged (1080x2400, 420 dpi)
        shadowDisplay.setRealWidth(1080)
        shadowDisplay.setRealHeight(2400)
        shadowDisplay.setWidth(1080)
        shadowDisplay.setHeight(2400)
        shadowDisplay.setDensityDpi(420)
        val collector = DisplayInfoCollector(context, stableDensityDpiProvider = { 420 })
        val baseline = collector.collect(forceRefresh = false)
        assertFalse(baseline.isResolutionOverridden)
        assertFalse(baseline.isDensityOverridden)
        assertEquals("1080 × 2400", baseline.resolutionPx)
        assertEquals("1080 × 2400", baseline.nativeResolutionPx)
        assertEquals(420, baseline.densityDpi)
        assertEquals(420, baseline.nativeDensityDpi)

        // Simulate landscape rotation ONLY (no override) -> should NOT trigger false override
        shadowDisplay.setRealWidth(2400)
        shadowDisplay.setRealHeight(1080)
        shadowDisplay.setWidth(2400)
        shadowDisplay.setHeight(1080)
        val rotated = collector.collect(forceRefresh = false)
        assertFalse(rotated.isResolutionOverridden)
        assertFalse(rotated.isDensityOverridden)

        // Simulate ADB overrides: `adb shell wm size 720x1600` & `adb shell wm density 320`
        // Even with forceRefresh = false, collector invalidates cache and detects both overrides!
        shadowDisplay.setRealWidth(720)
        shadowDisplay.setRealHeight(1600)
        shadowDisplay.setWidth(720)
        shadowDisplay.setHeight(1600)
        shadowDisplay.setDensityDpi(320)
        val overridden = collector.collect(forceRefresh = false)
        assertTrue(overridden.isResolutionOverridden)
        assertTrue(overridden.isDensityOverridden)
        assertEquals("720 × 1600", overridden.resolutionPx)
        assertEquals("1080 × 2400", overridden.nativeResolutionPx)
        assertEquals(320, overridden.densityDpi)
        assertEquals("xhdpi", overridden.densityBucket)
        assertEquals(420, overridden.nativeDensityDpi)
        assertEquals("xxhdpi", overridden.nativeDensityBucket)
    }

    @Test
    fun `HardwareScreen displays Original and Override resolution and DPI sets when overridden`() {
        val overriddenDisplay = DisplayInfo(
            resolutionPx = "720 × 1600",
            widthPx = 720,
            heightPx = 1600,
            densityDpi = 320,
            densityBucket = "xhdpi",
            refreshRateHz = 120f,
            supportedRefreshRates = listOf(60f, 120f),
            xdpi = 400f,
            ydpi = 400f,
            diagonalInches = 6.5,
            hdrCapabilities = listOf("HDR10"),
            hdrSupported = true,
            wideColorGamut = true,
            cutoutPresent = true,
            nativeResolutionPx = "1080 × 2400",
            nativeWidthPx = 1080,
            nativeHeightPx = 2400,
            isResolutionOverridden = true,
            nativeDensityDpi = 420,
            nativeDensityBucket = "xxhdpi",
            isDensityOverridden = true
        )

        composeTestRule.setContent {
            DeviceInfoTheme(themeMode = ThemeMode.DARK, dynamicColor = false) {
                HardwareScreen(
                    hardware = hardwareWithDisplay(overriddenDisplay),
                    onCopy = { _, _ -> }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("hardware_screen_list")
            .performScrollToNode(hasText("Original Resolution"))
        composeTestRule.onNodeWithText("Original Resolution").assertIsDisplayed()
        composeTestRule.onNodeWithText("1080 × 2400 px").assertIsDisplayed()
        composeTestRule.onNodeWithText("Override Resolution").assertIsDisplayed()
        composeTestRule.onNodeWithText("720 × 1600 px").assertIsDisplayed()

        composeTestRule.onNodeWithTag("hardware_screen_list")
            .performScrollToNode(hasText("Override Density"))
        composeTestRule.onNodeWithText("Original Density").assertIsDisplayed()
        composeTestRule.onNodeWithText("420 dpi (xxhdpi)").assertIsDisplayed()
        composeTestRule.onNodeWithText("Override Density").assertIsDisplayed()
        composeTestRule.onNodeWithText("320 dpi (xhdpi)").assertIsDisplayed()
    }

    @Test
    fun `DeviceReportBuilder includes Original and Override rows when display is overridden`() {
        val overriddenDisplay = DisplayInfo(
            resolutionPx = "720 × 1600",
            widthPx = 720,
            heightPx = 1600,
            densityDpi = 320,
            densityBucket = "xhdpi",
            refreshRateHz = 120f,
            supportedRefreshRates = listOf(60f, 120f),
            xdpi = 400f,
            ydpi = 400f,
            diagonalInches = 6.5,
            hdrCapabilities = listOf("HDR10"),
            hdrSupported = true,
            wideColorGamut = true,
            cutoutPresent = true,
            nativeResolutionPx = "1080 × 2400",
            nativeWidthPx = 1080,
            nativeHeightPx = 2400,
            isResolutionOverridden = true,
            nativeDensityDpi = 420,
            nativeDensityBucket = "xxhdpi",
            isDensityOverridden = true
        )
        val report = DeviceReportBuilder.build(
            snapshot = snapshotWithDisplay(overriddenDisplay),
            appVersion = "1.2.5"
        )
        val dRows = (report.sections.first { it.code == "D" }.content as ReportSectionContent.KeyValueTable)
            .rows.associate { it.label to it.value }

        assertEquals("1080 × 2400 px", dRows["Original Resolution"])
        assertEquals("720 × 1600 px", dRows["Override Resolution"])
        assertEquals("420 dpi (xxhdpi)", dRows["Original Density"])
        assertEquals("320 dpi (xhdpi)", dRows["Override Density"])
    }
}
