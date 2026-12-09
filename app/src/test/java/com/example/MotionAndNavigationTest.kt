package com.example

import android.content.Context
import android.hardware.Sensor
import android.provider.Settings
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.model.AccessInfo
import com.example.model.AdbAuthorizationState
import com.example.model.AdbInfo
import com.example.model.BatteryInfo
import com.example.model.ConnectivityInfo
import com.example.model.CpuInfo
import com.example.model.DisplayInfo
import com.example.model.GpuInfo
import com.example.model.HardwareInfo
import com.example.model.IntegrityCheckItem
import com.example.model.IntegrityCheckOutcome
import com.example.model.IntegrityReport
import com.example.model.PlayIntegrityReport
import com.example.model.PlayIntegrityVerdict
import com.example.model.RamInfo
import com.example.model.ReleaseInfo
import com.example.model.RootDetectionState
import com.example.model.RootStatusInfo
import com.example.model.SensorDetail
import com.example.model.ShizukuConnectionState
import com.example.model.ShizukuStatusInfo
import com.example.model.StatusTone
import com.example.model.StorageInfo
import com.example.model.ThemeMode
import com.example.model.UpdateUiState
import com.example.ui.components.ExpandableDiagnosticCard
import com.example.ui.screens.AccessScreen
import com.example.ui.screens.BatteryStorageScreen
import com.example.ui.screens.HardwareScreen
import com.example.ui.screens.IntegrityOverviewPanel
import com.example.ui.screens.IntegrityUiMapper
import com.example.ui.screens.UpdateScreen
import com.example.ui.theme.DeviceInfoTheme
import com.example.ui.theme.rememberReducedMotionEnabled
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class MotionAndNavigationTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `expandable diagnostic card animates expand and collapse with accessible chevron descriptions`() {
        composeTestRule.setContent {
            DeviceInfoTheme(themeMode = ThemeMode.LIGHT, dynamicColor = false) {
                ExpandableDiagnosticCard(
                    title = "Runtime Details",
                    subtitle = "ABI & VM diagnostics",
                    icon = Icons.Outlined.Memory,
                    initiallyExpanded = false,
                    testTag = "test_expandable_card"
                ) {
                    Text("Expanded Runtime Content")
                }
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithContentDescription("Expand Runtime Details").assertIsDisplayed()
        composeTestRule.onNodeWithText("Expanded Runtime Content").assertDoesNotExist()

        composeTestRule.onNodeWithTag("test_expandable_card").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithContentDescription("Collapse Runtime Details").assertIsDisplayed()
        composeTestRule.onNodeWithText("Expanded Runtime Content").assertIsDisplayed()

        composeTestRule.onNodeWithTag("test_expandable_card").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithContentDescription("Expand Runtime Details").assertIsDisplayed()
        composeTestRule.onNodeWithText("Expanded Runtime Content").assertDoesNotExist()
    }

    @Test
    fun `battery storage screen transitions directionally across tabs`() {
        val battery = BatteryInfo(
            percentage = 82,
            chargingStatus = "Discharging",
            isCharging = false,
            chargingSource = "Battery",
            temperatureCelsius = 31.5f,
            voltageMv = 4120,
            technology = "Li-poly",
            health = "Good",
            capacityMah = 5000.0,
            capacityNote = null,
            currentNowMicroAmps = -350_000L,
            chargeCounterMicroAh = 4_100_000L,
            cycleCount = 42
        )
        val storage = StorageInfo(
            internalTotalBytes = 128_000_000_000L,
            internalUsedBytes = 64_000_000_000L,
            internalAvailableBytes = 64_000_000_000L,
            internalUsagePercent = 50,
            externalVolumes = emptyList(),
            restrictionNote = null
        )
        val connectivity = ConnectivityInfo(
            isConnected = true,
            connectionStatus = "Connected",
            activeTransport = "Wi-Fi",
            wifiEnabled = true,
            wifiConnected = true,
            wifiLinkSpeedMbps = 866,
            wifiFrequencyMhz = 5180,
            wifiRssiDbm = -54,
            wifiStandard = "Wi-Fi 6",
            ipv4Address = "192.168.1.42",
            ipv6Address = null,
            isMetered = false,
            isVpnActive = false,
            downstreamBandwidthKbps = 150_000,
            upstreamBandwidthKbps = 50_000,
            mobileNetworkOperator = "Carrier",
            mobileNetworkType = "5G",
            simState = "Ready",
            privacyNotes = emptyList()
        )

        composeTestRule.setContent {
            DeviceInfoTheme(themeMode = ThemeMode.DARK, dynamicColor = false) {
                BatteryStorageScreen(
                    battery = battery,
                    storage = storage,
                    connectivity = connectivity,
                    onCopy = { _, _ -> }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("battery_card").assertIsDisplayed()

        composeTestRule.onNodeWithTag("power_tab_storage").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("storage_internal_card").assertIsDisplayed()

        composeTestRule.onNodeWithTag("power_tab_connectivity").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("connectivity_card").assertIsDisplayed()

        composeTestRule.onNodeWithTag("power_tab_battery").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("battery_card").assertIsDisplayed()
    }

    @Test
    fun `hardware screen filters sections and animates sensor search clear icon`() {
        val hardware = HardwareInfo(
            cpu = CpuInfo(
                architecture = "arm64-v8a",
                supportedAbis = listOf("arm64-v8a"),
                coreCount = 8,
                hardware = "qcom",
                processorModel = "Snapdragon",
                socManufacturer = "Qualcomm",
                socModel = "SM8650",
                coreFrequencies = emptyList(),
                frequencyAccessRestricted = false,
                governor = "schedutil"
            ),
            gpu = GpuInfo(
                renderer = "Adreno 750",
                vendor = "Qualcomm",
                openGlEsVersion = "3.2",
                glslVersion = "3.20",
                maxTextureSize = 16384,
                vulkanSupported = true,
                vulkanLevel = "1.3",
                capabilities = listOf("Vulkan 1.3")
            ),
            ram = RamInfo(
                totalBytes = 12_000_000_000L,
                availableBytes = 6_000_000_000L,
                usedBytes = 6_000_000_000L,
                usagePercent = 50,
                lowMemory = false,
                thresholdBytes = 500_000_000L
            ),
            display = DisplayInfo(
                resolutionPx = "1080 × 2400",
                widthPx = 1080,
                heightPx = 2400,
                densityDpi = 420,
                densityBucket = "xxhdpi",
                refreshRateHz = 120f,
                supportedRefreshRates = listOf(60f, 120f),
                xdpi = 420f,
                ydpi = 420f,
                diagonalInches = 6.7,
                hdrCapabilities = listOf("HDR10"),
                hdrSupported = true,
                wideColorGamut = true,
                cutoutPresent = true
            ),
            sensors = listOf(
                SensorDetail(
                    displayName = "Ambient Light Sensor",
                    rawName = "stk33c0 LIGHT",
                    typeName = "Ambient Light Sensor",
                    stringType = "android.sensor.light",
                    rawType = Sensor.TYPE_LIGHT,
                    vendor = "Sensortek",
                    version = 1,
                    powerMa = 0.15f,
                    resolution = 1f,
                    maxRange = 65535f,
                    isWakeUp = false
                )
            )
        )

        composeTestRule.setContent {
            DeviceInfoTheme(themeMode = ThemeMode.LIGHT, dynamicColor = false) {
                HardwareScreen(
                    hardware = hardware,
                    onCopy = { _, _ -> }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("hardware_filter_sensors").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("hardware_sensors_card").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Clear sensor search").assertDoesNotExist()

        composeTestRule.onNodeWithTag("sensor_search_input").performTextInput("nomatch")
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithContentDescription("Clear sensor search").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Ambient Light Sensor").assertIsDisplayed()
    }

    @Test
    fun `update screen smoothly transitions through checking available and downloading phases`() {
        val release = ReleaseInfo(
            tagName = "v2.1.0",
            versionName = "2.1.0",
            releaseName = "DeviceInfo v2.1.0",
            publishedAt = "2026-04-01T12:00:00Z",
            body = "Motion polish and stability improvements.",
            htmlUrl = "https://github.com/neverleftdevs/DeviceInfo/releases/tag/v2.1.0",
            apkDownloadUrl = "https://github.com/neverleftdevs/DeviceInfo/releases/download/v2.1.0/DeviceInfo.apk",
            apkFileName = "DeviceInfo.apk",
            apkSizeBytes = 8_500_000L,
            expectedSha256 = "abc123",
            isPrerelease = false
        )
        var currentState by mutableStateOf<UpdateUiState>(UpdateUiState.Checking)

        composeTestRule.setContent {
            DeviceInfoTheme(themeMode = ThemeMode.LIGHT, dynamicColor = false) {
                UpdateScreen(
                    uiState = currentState,
                    onCheckForUpdates = {},
                    onDownloadAndVerify = {},
                    onRefreshInstallPermission = {},
                    onBack = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("updates_screen_list")
            .performScrollToNode(hasText("Checking GitHub Releases..."))
        composeTestRule.onNodeWithText("Checking GitHub Releases...").assertIsDisplayed()
        composeTestRule.onNodeWithTag("updates_recheck_button").assertIsNotEnabled()

        currentState = UpdateUiState.UpdateAvailable(currentVersion = "2.0.0", release = release)
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("updates_recheck_button").assertIsEnabled()
        composeTestRule.onNodeWithTag("updates_screen_list")
            .performScrollToNode(hasTestTag("updates_download_button"))
        composeTestRule.onNodeWithTag("updates_download_button").assertIsDisplayed()

        currentState = UpdateUiState.Downloading(
            release = release,
            downloadedBytes = 4_250_000L,
            totalBytes = 8_500_000L,
            progress = 0.5f
        )
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Downloading v2.1.0").assertIsDisplayed()
    }

    @Test
    fun `access screen transitions shizuku action controls smoothly across states`() {
        var shizukuState by mutableStateOf(ShizukuConnectionState.PERMISSION_REQUIRED)

        composeTestRule.setContent {
            val access = AccessInfo(
                root = RootStatusInfo(
                    state = RootDetectionState.NOT_DETECTED,
                    headline = "Not Available",
                    explanation = "No root binary or manager detected.",
                    suBinaryFound = false,
                    suBinaryPaths = emptyList(),
                    magiskInstalled = false,
                    kernelSuInstalled = false,
                    aPatchInstalled = false,
                    detectedRootManager = "Not Detected",
                    installedManagers = emptyList(),
                    rootAccessVerified = false,
                    testKeysDetected = false,
                    busyBoxFound = false,
                    checkNotes = emptyList()
                ),
                shizuku = ShizukuStatusInfo(
                    state = shizukuState,
                    headline = if (shizukuState == ShizukuConnectionState.CONNECTED) "Connected" else "Permission Required",
                    explanation = "Shizuku service status.",
                    isInstalled = true,
                    installedVersion = "13.5.4",
                    implementationName = "Shizuku",
                    managerPackageName = "moe.shizuku.privileged.api",
                    isServiceRunning = true,
                    apiVersion = 13,
                    serverUid = if (shizukuState == ShizukuConnectionState.CONNECTED) 2000 else null,
                    permissionGranted = shizukuState == ShizukuConnectionState.CONNECTED,
                    binderAccessible = shizukuState == ShizukuConnectionState.CONNECTED,
                    isPreV11 = false,
                    shouldShowRationale = false,
                    lastPermissionDenied = false
                ),
                adb = AdbInfo(
                    usbDebuggingEnabled = false,
                    developerOptionsEnabled = false,
                    authorizationState = AdbAuthorizationState.DISABLED,
                    statusHeadline = "Disabled",
                    statusTone = StatusTone.NEUTRAL,
                    statusExplanation = "USB debugging disabled.",
                    usbConnectionSummary = "Not connected",
                    adbProperties = emptyList(),
                    restrictionNotes = emptyList()
                )
            )
            DeviceInfoTheme(themeMode = ThemeMode.LIGHT, dynamicColor = false) {
                AccessScreen(
                    access = access,
                    isVerifyingRoot = false,
                    onVerifyRootAccess = {},
                    onRequestShizukuPermission = {},
                    onReconnectShizuku = {},
                    onOpenShizukuApp = {},
                    onOpenUsbDebuggingSettings = {},
                    onCopy = { _, _ -> }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("access_screen_list")
            .performScrollToNode(hasTestTag("request_shizuku_permission_button"))
        composeTestRule.onNodeWithTag("request_shizuku_permission_button").assertIsDisplayed()

        shizukuState = ShizukuConnectionState.CONNECTED
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("request_shizuku_permission_button").assertDoesNotExist()
    }

    @Test
    fun `integrity overview counters update cleanly and reduced motion preference is respected`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val originalScale = Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1.0f
        )

        try {
            Settings.Global.putFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)

            val report = IntegrityReport(
                checkedAtMillis = 1_700_000_000_000L,
                deviceChecks = listOf(
                    IntegrityCheckItem("a", "Verified Boot", "Green", "OK", IntegrityCheckOutcome.PASSED),
                    IntegrityCheckItem("b", "Bootloader", "Locked", "OK", IntegrityCheckOutcome.PASSED)
                ),
                playIntegrity = PlayIntegrityReport(
                    apiAvailable = true,
                    cloudProjectConfigured = false,
                    serverVerificationConfigured = false,
                    tokenAcquired = false,
                    statusHeadline = "Not Configured",
                    statusExplanation = "Server required",
                    verdicts = listOf(
                        PlayIntegrityVerdict("MEETS_DEVICE_INTEGRITY", IntegrityCheckOutcome.NOT_CONFIGURED, "Pending")
                    )
                ),
                passedCount = 2,
                warningCount = 0,
                failedCount = 0,
                unavailableCount = 1
            )
            val verdict = IntegrityUiMapper.resolveReportVerdict(report)
            var reducedMotionResult = false

            composeTestRule.setContent {
                reducedMotionResult = rememberReducedMotionEnabled()
                DeviceInfoTheme(themeMode = ThemeMode.LIGHT, dynamicColor = false) {
                    IntegrityOverviewPanel(
                        verdict = verdict,
                        report = report,
                        isChecking = false,
                        onRunCheck = {}
                    )
                }
            }
            composeTestRule.waitForIdle()

            assertTrue(reducedMotionResult)
            composeTestRule.onNodeWithTag("integrity_overview_panel").assertIsDisplayed()
            composeTestRule.onNodeWithText("2").assertIsDisplayed()
        } finally {
            Settings.Global.putFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, originalScale)
        }
    }

    @Test
    fun `normal motion is active when animator duration scale is non-zero`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val originalScale = Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1.0f
        )

        try {
            Settings.Global.putFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1.0f)
            var normalMotionResult = true
            composeTestRule.setContent {
                normalMotionResult = rememberReducedMotionEnabled()
                Text("Motion Normal")
            }
            composeTestRule.waitForIdle()
            assertFalse(normalMotionResult)
            composeTestRule.onNodeWithText("Motion Normal").assertIsDisplayed()
        } finally {
            Settings.Global.putFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, originalScale)
        }
    }
}
