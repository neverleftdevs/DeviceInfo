package com.example

import android.app.Application
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PermissionInfo
import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.data.adb.AdbInfoCollector
import com.example.data.apps.AppAnalyzerRepository
import com.example.data.battery.BatteryInfoCollector
import com.example.data.connectivity.ConnectivityInfoCollector
import com.example.data.hardware.CpuInfoCollector
import com.example.data.hardware.DisplayInfoCollector
import com.example.data.hardware.GpuInfoCollector
import com.example.data.hardware.RamInfoCollector
import com.example.data.hardware.SensorInfoCollector
import com.example.data.repository.DeviceInfoRepository
import com.example.data.repository.SettingsRepository
import com.example.data.repository.UpdateRepository
import com.example.data.root.RootDetector
import com.example.data.shizuku.ShizukuMonitor
import com.example.data.shizuku.ShizukuPrivilegeBridge
import com.example.data.storage.StorageInfoCollector
import com.example.data.system.SystemInfoCollector
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import com.example.model.AccessInfo
import com.example.model.AdbAuthorizationState
import com.example.model.AdbInfo
import com.example.model.AppSettings
import com.example.model.BatteryInfo
import com.example.model.ConnectivityInfo
import com.example.model.CpuInfo
import com.example.model.DeviceDiagnosticsSnapshot
import com.example.model.DiagnosticsUiState
import com.example.model.DisplayInfo
import com.example.model.GpuInfo
import com.example.model.HardwareInfo
import com.example.model.OverviewCustomizationConfig
import com.example.model.OverviewGaugeId
import com.example.model.OverviewInfo
import com.example.model.OverviewSectionId
import com.example.model.RamInfo
import com.example.model.ReleaseInfo
import com.example.model.RootDetectionState
import com.example.model.RootStatusInfo
import com.example.model.Sha256Source
import com.example.model.ShizukuConnectionState
import com.example.model.ShizukuStatusInfo
import com.example.model.StatusTone
import com.example.model.StorageInfo
import com.example.model.SystemInfo
import com.example.model.ThemeMode
import com.example.model.UpdateUiState
import com.example.navigation.DeviceInfoApp
import com.example.ui.screens.AppAnalyzerScreen
import com.example.ui.screens.HardwareScreen
import com.example.ui.screens.OverviewScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.UpdateScreen
import com.example.ui.theme.DeviceInfoTheme
import com.example.viewmodel.AppAnalyzerViewModel
import com.example.viewmodel.DeviceInfoViewModel
import com.example.viewmodel.SettingsViewModel
import com.example.viewmodel.UpdateViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File
import java.security.MessageDigest

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class NewFeaturesVerificationTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private class FakeShizukuBridge(
        var ready: Boolean = true,
        var installResult: Result<String> = Result.success("Installed cleanly via Shizuku (v9.9.9)"),
        var grantResult: Result<Unit> = Result.success(Unit),
        var revokeResult: Result<Unit> = Result.success(Unit),
        var uninstallResult: Result<Unit> = Result.success(Unit),
        var packages: List<Pair<String, String>> = emptyList()
    ) : ShizukuPrivilegeBridge {
        val installedFiles = mutableListOf<File>()
        val grantedPermissions = mutableListOf<Pair<String, String>>()
        val revokedPermissions = mutableListOf<Pair<String, String>>()
        val uninstalledPackages = mutableListOf<String>()

        override fun isReady(): Boolean = ready

        override suspend fun installApk(apkFile: File): Result<String> {
            installedFiles += apkFile
            return installResult
        }

        override suspend fun grantPermission(packageName: String, permission: String): Result<Unit> {
            grantedPermissions += packageName to permission
            return grantResult
        }

        override suspend fun revokePermission(packageName: String, permission: String): Result<Unit> {
            revokedPermissions += packageName to permission
            return revokeResult
        }

        override suspend fun uninstallPackage(packageName: String): Result<Unit> {
            uninstalledPackages += packageName
            return uninstallResult
        }

        override suspend fun listPackagesWithPaths(): Result<List<Pair<String, String>>> = Result.success(packages)
    }

    private fun appContext(): Application = ApplicationProvider.getApplicationContext()

    private fun sampleSnapshot(): DeviceDiagnosticsSnapshot {
        val overview = OverviewInfo(
            manufacturer = "Google",
            model = "Pixel 9 Pro",
            deviceName = "Pixel 9 Pro",
            marketCodename = "caiman",
            androidVersion = "16",
            apiLevel = 36,
            securityPatchLevel = "2026-01-05",
            cpuArchitecture = "aarch64",
            totalRamBytes = 16L * 1024L * 1024L * 1024L,
            usedRamBytes = 8L * 1024L * 1024L * 1024L,
            ramUsagePercent = 50,
            internalStorageTotalBytes = 256_000_000_000L,
            internalStorageUsedBytes = 128_000_000_000L,
            internalStoragePercent = 50,
            batteryPercent = 82,
            isCharging = false,
            screenResolution = "1280 × 2856",
            refreshRateHz = 120f,
            rootSummary = "Not Available",
            rootTone = StatusTone.NEUTRAL,
            shizukuSummary = "Connected",
            shizukuTone = StatusTone.POSITIVE
        )
        val hardware = HardwareInfo(
            cpu = CpuInfo(
                architecture = "aarch64",
                supportedAbis = listOf("arm64-v8a"),
                coreCount = 8,
                hardware = "caiman",
                processorModel = "Tensor G4",
                socManufacturer = "Google",
                socModel = "Tensor G4",
                coreFrequencies = emptyList(),
                frequencyAccessRestricted = true,
                governor = null
            ),
            gpu = GpuInfo(
                renderer = "Mali-G715",
                vendor = "ARM",
                openGlEsVersion = "OpenGL ES 3.2",
                glslVersion = "OpenGL ES GLSL ES 3.20",
                maxTextureSize = 16384,
                vulkanSupported = true,
                vulkanLevel = "Vulkan 1.3",
                capabilities = listOf("ETC2")
            ),
            ram = RamInfo(
                totalBytes = 16L * 1024L * 1024L * 1024L,
                availableBytes = 8L * 1024L * 1024L * 1024L,
                usedBytes = 8L * 1024L * 1024L * 1024L,
                usagePercent = 50,
                lowMemory = false,
                thresholdBytes = 512L * 1024L * 1024L
            ),
            display = DisplayInfo(
                resolutionPx = "1280 × 2856",
                widthPx = 1280,
                heightPx = 2856,
                densityDpi = 480,
                densityBucket = "xxhdpi",
                refreshRateHz = 120f,
                supportedRefreshRates = listOf(60f, 120f),
                xdpi = 480f,
                ydpi = 480f,
                diagonalInches = 6.3,
                hdrCapabilities = listOf("HDR10"),
                hdrSupported = true,
                wideColorGamut = true,
                cutoutPresent = true
            ),
            sensors = emptyList()
        )
        val system = SystemInfo(
            androidVersion = "16",
            apiLevel = 36,
            buildId = "BP2A.260105",
            buildFingerprint = "google/caiman/caiman:16",
            kernelVersion = "Linux 6.1.99",
            securityPatchLevel = "2026-01-05",
            bootloader = "caiman-1.0",
            architecture = "aarch64",
            manufacturer = "Google",
            model = "Pixel 9 Pro",
            hardwareName = "caiman",
            supportedAbis = listOf("arm64-v8a"),
            playServicesVersion = "25.0.0",
            categories = emptyList()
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
                statusHeadline = "Enabled",
                statusTone = StatusTone.INFO,
                statusExplanation = "USB debugging is enabled.",
                usbConnectionSummary = "Enabled",
                adbProperties = emptyList(),
                restrictionNotes = emptyList()
            )
        )
        val battery = BatteryInfo(
            percentage = 82,
            chargingStatus = "Discharging",
            isCharging = false,
            chargingSource = "Unplugged",
            temperatureCelsius = 30.0f,
            voltageMv = 4150,
            technology = "Li-ion",
            health = "Good",
            capacityMah = 4700.0,
            capacityNote = null,
            currentNowMicroAmps = null,
            chargeCounterMicroAh = null,
            cycleCount = null
        )
        val storage = StorageInfo(
            internalTotalBytes = 256_000_000_000L,
            internalUsedBytes = 128_000_000_000L,
            internalAvailableBytes = 128_000_000_000L,
            internalUsagePercent = 50,
            externalVolumes = emptyList(),
            restrictionNote = null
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
            wifiStandard = "Wi-Fi 6",
            ipv4Address = "192.168.1.50",
            ipv6Address = null,
            isMetered = false,
            isVpnActive = false,
            downstreamBandwidthKbps = 200_000,
            upstreamBandwidthKbps = 100_000,
            mobileNetworkOperator = null,
            mobileNetworkType = null,
            simState = null,
            privacyNotes = emptyList()
        )
        return DeviceDiagnosticsSnapshot(
            overview = overview,
            hardware = hardware,
            system = system,
            access = access,
            battery = battery,
            storage = storage,
            connectivity = connectivity,
            lastUpdatedMillis = 10_000L
        )
    }

    @Test
    fun `OverviewCustomizationConfig normalizes reorders all zones and guards minimum visible items`() {
        val initial = OverviewCustomizationConfig()
        assertEquals(OverviewSectionId.entries, initial.sectionOrder)
        assertEquals(OverviewGaugeId.entries, initial.gaugeOrder)
        assertEquals(
            setOf(OverviewGaugeId.RAM, OverviewGaugeId.STORAGE, OverviewGaugeId.BATTERY),
            initial.visibleGauges
        )

        val moved = initial.moveSectionUp(OverviewSectionId.TELEMETRY)
        assertEquals(OverviewSectionId.TELEMETRY, moved.sectionOrder[0])
        assertEquals(OverviewSectionId.HERO, moved.sectionOrder[1])

        val movedBack = moved.moveSection(0, 1)
        assertEquals(OverviewSectionId.HERO, movedBack.sectionOrder[0])

        val movedGauge = initial.moveGauge(3, 0)
        assertEquals(OverviewGaugeId.CPU, movedGauge.gaugeOrder.first())

        val movedNav = initial.moveBottomNav(0, 2)
        assertEquals("overview", movedNav.bottomNavOrder[2])

        val movedHw = initial.moveHardwareTab(1, 3)
        assertEquals("CPU", movedHw.hardwareTabOrder[3])

        val movedPower = initial.movePowerTab(2, 0)
        assertEquals("CONNECTIVITY", movedPower.powerTabOrder[0])

        val movedAccess = initial.moveAccessCard(0, 2)
        assertEquals("root_card", movedAccess.accessCardOrder[2])

        val movedSys = initial.moveSystemCategory(1, 0)
        assertEquals("os_build", movedSys.systemCategoryOrder[0])

        var oneLeft = initial
            .toggleSectionVisible(OverviewSectionId.HERO)
            .toggleSectionVisible(OverviewSectionId.TELEMETRY)
            .toggleSectionVisible(OverviewSectionId.ACCESS_AND_TOOLS)
        assertEquals(3, oneLeft.hiddenSections.size)
        oneLeft = oneLeft.toggleSectionVisible(OverviewSectionId.SUMMARY)
        assertEquals(3, oneLeft.hiddenSections.size)
        assertFalse(OverviewSectionId.SUMMARY in oneLeft.hiddenSections)

        val withCpu = initial.toggleGaugeVisible(OverviewGaugeId.CPU)
        assertTrue(OverviewGaugeId.CPU in withCpu.visibleGauges)
        val singleGauge = OverviewCustomizationConfig(visibleGauges = setOf(OverviewGaugeId.RAM))
        assertEquals(setOf(OverviewGaugeId.RAM), singleGauge.toggleGaugeVisible(OverviewGaugeId.RAM).visibleGauges)
    }

    @Test
    fun `SettingsRepository persists Shizuku auto-install and full layout customization`() = runBlocking {
        val repo = SettingsRepository(appContext())
        val custom = OverviewCustomizationConfig(
            sectionOrder = listOf(
                OverviewSectionId.TELEMETRY,
                OverviewSectionId.HERO,
                OverviewSectionId.SUMMARY,
                OverviewSectionId.ACCESS_AND_TOOLS
            ),
            hiddenSections = setOf(OverviewSectionId.SUMMARY),
            gaugeOrder = listOf(
                OverviewGaugeId.CPU,
                OverviewGaugeId.RAM,
                OverviewGaugeId.BATTERY,
                OverviewGaugeId.STORAGE
            ),
            visibleGauges = setOf(OverviewGaugeId.RAM, OverviewGaugeId.CPU),
            bottomNavOrder = listOf("hardware", "overview", "system", "access", "battery_storage"),
            hardwareTabOrder = listOf("ALL", "GPU", "CPU", "RAM", "DISPLAY", "SENSORS"),
            powerTabOrder = listOf("STORAGE", "BATTERY", "CONNECTIVITY"),
            accessCardOrder = listOf("shizuku_card", "root_card", "adb_card", "usb_debugging_guide_card"),
            systemCategoryOrder = listOf("os_build", "apps_analyzer_entry", "device_identity", "kernel_boot", "google_services")
        )

        repo.setAutoInstallUpdatesWithShizuku(true)
        repo.setOverviewCustomization(custom)

        val loaded = repo.settingsFlow.first()
        assertTrue(loaded.autoInstallUpdatesWithShizuku)
        assertEquals(custom.sectionOrder, loaded.overviewCustomization.sectionOrder)
        assertEquals(custom.hiddenSections, loaded.overviewCustomization.hiddenSections)
        assertEquals(custom.gaugeOrder, loaded.overviewCustomization.gaugeOrder)
        assertEquals(custom.visibleGauges, loaded.overviewCustomization.visibleGauges)
        assertEquals(custom.bottomNavOrder, loaded.overviewCustomization.bottomNavOrder)
        assertEquals(custom.hardwareTabOrder, loaded.overviewCustomization.hardwareTabOrder)
        assertEquals(custom.powerTabOrder, loaded.overviewCustomization.powerTabOrder)
        assertEquals(custom.accessCardOrder, loaded.overviewCustomization.accessCardOrder)
        assertEquals(custom.systemCategoryOrder, loaded.overviewCustomization.systemCategoryOrder)

        repo.resetOverviewCustomization()
        val reset = repo.settingsFlow.first()
        assertEquals(OverviewCustomizationConfig(), reset.overviewCustomization)
    }

    @Test
    fun `OverviewScreen edit mode toggles gauge visibility hides cards and drags card order`() {
        var currentConfig by mutableStateOf(OverviewCustomizationConfig())
        var editMode by mutableStateOf(false)
        var appsOpened = false

        composeTestRule.setContent {
            DeviceInfoTheme(themeMode = ThemeMode.DARK, dynamicColor = false) {
                OverviewScreen(
                    snapshot = sampleSnapshot(),
                    onCopy = { _, _ -> },
                    onNavigateToAccess = {},
                    onNavigateToHardware = {},
                    onNavigateToBatteryStorage = {},
                    onNavigateToApps = { appsOpened = true },
                    customization = currentConfig,
                    isEditMode = editMode,
                    onEnterEditMode = { editMode = true },
                    onUpdateCustomization = { currentConfig = it }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("overview_screen_list")
            .performScrollToNode(hasTestTag("overview_apps_analyzer_card"))
        composeTestRule.onNodeWithTag("overview_apps_analyzer_card").assertIsDisplayed().performClick()
        assertTrue(appsOpened)

        composeTestRule.runOnIdle { editMode = true }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("overview_screen_list")
            .performScrollToNode(hasTestTag("drag_handle_overview_telemetry"))
        composeTestRule.onNodeWithTag("drag_handle_overview_telemetry").assertIsDisplayed()

        composeTestRule.onNodeWithTag("customize_gauge_cpu").performClick()
        composeTestRule.waitForIdle()
        assertTrue(OverviewGaugeId.CPU in currentConfig.visibleGauges)

        composeTestRule.onNodeWithTag("drag_handle_overview_telemetry").performTouchInput {
            swipeUp(startY = centerY, endY = centerY - 650f, durationMillis = 300)
        }
        composeTestRule.waitForIdle()
        assertEquals(OverviewSectionId.TELEMETRY, currentConfig.sectionOrder.first())

        composeTestRule.onNodeWithTag("overview_screen_list")
            .performScrollToNode(hasTestTag("toggle_visibility_overview_summary"))
        composeTestRule.onNodeWithTag("toggle_visibility_overview_summary").performClick()
        composeTestRule.waitForIdle()
        assertTrue(OverviewSectionId.SUMMARY in currentConfig.hiddenSections)
    }

    @Test
    fun `DeviceInfoApp customize toggle enables banner nav drag reorder and layout reset`() {
        val context = appContext()
        val deviceRepo = DeviceInfoRepository(
            cpuCollector = CpuInfoCollector(),
            gpuCollector = GpuInfoCollector(context),
            ramCollector = RamInfoCollector(context),
            displayCollector = DisplayInfoCollector(context),
            sensorCollector = SensorInfoCollector(context),
            systemCollector = SystemInfoCollector(context),
            rootDetector = RootDetector(context),
            shizukuMonitor = ShizukuMonitor(context),
            adbCollector = AdbInfoCollector(context),
            batteryCollector = BatteryInfoCollector(context),
            storageCollector = StorageInfoCollector(context),
            connectivityCollector = ConnectivityInfoCollector(context)
        )
        val settingsRepo = SettingsRepository(context)
        val updateRepo = UpdateRepository(context)
        val deviceVm = DeviceInfoViewModel(deviceRepo)
        val settingsVm = SettingsViewModel(settingsRepo)
        val updateVm = UpdateViewModel(updateRepo)

        composeTestRule.setContent {
            DeviceInfoTheme(themeMode = ThemeMode.DARK, dynamicColor = false) {
                DeviceInfoApp(
                    widthSizeClass = WindowWidthSizeClass.Compact,
                    deviceInfoViewModel = deviceVm,
                    settingsViewModel = settingsVm,
                    updateViewModel = updateVm
                )
            }
        }
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            deviceVm.uiState.value is DiagnosticsUiState.Ready
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("topbar_customize_toggle").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("edit_mode_banner").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_drag_slot_overview").performTouchInput {
            swipeRight(startX = left + 4f, endX = right + 140f, durationMillis = 300)
        }
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule.waitForIdle()
            val vmOrder = settingsVm.settings.value.overviewCustomization.bottomNavOrder
            vmOrder.indexOf("overview") > 0 && runBlocking {
                settingsRepo.settingsFlow.first().overviewCustomization.bottomNavOrder == vmOrder
            }
        }
        composeTestRule.waitForIdle()

        val reorderedOrder = runBlocking { settingsRepo.settingsFlow.first().overviewCustomization.bottomNavOrder }
        assertTrue(reorderedOrder.indexOf("overview") > 0)

        reorderedOrder.zipWithNext().forEach { (leftRoute, rightRoute) ->
            val leftBounds = composeTestRule.onNodeWithTag("nav_drag_slot_$leftRoute").getUnclippedBoundsInRoot()
            val rightBounds = composeTestRule.onNodeWithTag("nav_drag_slot_$rightRoute").getUnclippedBoundsInRoot()
            assertTrue(
                "Expected $leftRoute (${leftBounds.right}) not to overlap $rightRoute (${rightBounds.left})",
                leftBounds.right <= rightBounds.left + 2.dp
            )
        }

        composeTestRule.onNodeWithTag("edit_mode_reset_button").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule.waitForIdle()
            runBlocking {
                settingsRepo.settingsFlow.first().overviewCustomization.bottomNavOrder ==
                    OverviewCustomizationConfig.DEFAULT_BOTTOM_NAV_ORDER
            }
        }
        val resetOrder = runBlocking { settingsRepo.settingsFlow.first().overviewCustomization.bottomNavOrder }
        assertEquals(OverviewCustomizationConfig.DEFAULT_BOTTOM_NAV_ORDER, resetOrder)

        composeTestRule.onNodeWithTag("edit_mode_done_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("edit_mode_banner").assertDoesNotExist()
    }

    @Test
    fun `HardwareScreen edit mode chip drag reorders cleanly without leaving overlapping tabs`() {
        val sample = sampleSnapshot()
        var currentOrder by mutableStateOf(OverviewCustomizationConfig.DEFAULT_HARDWARE_TAB_ORDER)

        composeTestRule.setContent {
            DeviceInfoTheme(themeMode = ThemeMode.DARK, dynamicColor = false) {
                HardwareScreen(
                    hardware = sample.hardware,
                    onCopy = { _, _ -> },
                    isEditMode = true,
                    onEnterEditMode = {},
                    hardwareTabOrder = currentOrder,
                    onReorderHardwareTab = { from, to ->
                        currentOrder = OverviewCustomizationConfig(hardwareTabOrder = currentOrder)
                            .moveHardwareTab(from, to)
                            .hardwareTabOrder
                    }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("hardware_filter_all").performTouchInput {
            swipeRight(startX = centerX, endX = centerX + 260f, durationMillis = 320)
        }
        composeTestRule.waitForIdle()

        assertTrue("Expected ALL tab to move right: $currentOrder", currentOrder.indexOf("ALL") > 0)

        currentOrder.zipWithNext().forEach { (leftTab, rightTab) ->
            val leftBounds = composeTestRule
                .onNodeWithTag("hardware_filter_${leftTab.lowercase()}")
                .getUnclippedBoundsInRoot()
            val rightBounds = composeTestRule
                .onNodeWithTag("hardware_filter_${rightTab.lowercase()}")
                .getUnclippedBoundsInRoot()
            assertTrue(
                "Expected $leftTab (${leftBounds.right}) not to overlap $rightTab (${rightBounds.left})",
                leftBounds.right <= rightBounds.left + 1.dp
            )
        }
    }

    @Test
    fun `UpdateScreen displays Shizuku install button when ReadyToInstall and connected`() {
        val sampleRelease = ReleaseInfo(
            tagName = "v9.9.9",
            versionName = "9.9.9",
            releaseName = "DeviceInfo v9.9.9",
            publishedAt = "2026-12-20T00:00:00Z",
            body = "Changelog",
            htmlUrl = "https://github.com/NeverLeft-Dev/DeviceInfo/releases/tag/v9.9.9",
            apkDownloadUrl = "https://github.com/NeverLeft-Dev/DeviceInfo/releases/download/v9.9.9/DeviceInfo-v9.9.9.apk",
            apkFileName = "DeviceInfo-v9.9.9.apk",
            apkSizeBytes = 10_000_000L,
            expectedSha256 = "abc123",
            isPrerelease = false,
            sha256Source = Sha256Source.GITHUB_NATIVE_DIGEST
        )
        var shizukuInstallClicked = false

        composeTestRule.setContent {
            DeviceInfoTheme(themeMode = ThemeMode.LIGHT, dynamicColor = false) {
                UpdateScreen(
                    uiState = UpdateUiState.ReadyToInstall(
                        release = sampleRelease,
                        apkPath = "/tmp/test.apk",
                        verifiedSha256 = "abc123",
                        checksumMatched = true,
                        signatureMatched = true,
                        canRequestInstall = true
                    ),
                    onCheckForUpdates = {},
                    onDownloadAndVerify = {},
                    onRefreshInstallPermission = {},
                    onBack = {},
                    shizukuConnected = true,
                    onInstallViaShizuku = { _, _ -> shizukuInstallClicked = true }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("updates_screen_list")
            .performScrollToNode(hasTestTag("updates_install_shizuku_button"))
        composeTestRule.onNodeWithTag("updates_install_shizuku_button").assertIsDisplayed().performClick()
        assertTrue(shizukuInstallClicked)
    }

    @Test
    fun `SettingsScreen exposes Shizuku auto-install toggle`() {
        var toggleState = false

        composeTestRule.setContent {
            DeviceInfoTheme(themeMode = ThemeMode.LIGHT, dynamicColor = false) {
                SettingsScreen(
                    settings = AppSettings(),
                    hasUpdateBadge = false,
                    onSelectTheme = {},
                    onToggleDynamicColor = {},
                    onToggleAutoCheckUpdates = {},
                    onRefreshAll = {},
                    onOpenUpdates = {},
                    onOpenAbout = {},
                    onBack = {},
                    isShizukuConnected = true,
                    onToggleAutoInstallShizuku = { toggleState = it }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_screen_list")
            .performScrollToNode(hasTestTag("auto_install_shizuku_switch"))
        composeTestRule.onNodeWithTag("auto_install_shizuku_switch").assertIsEnabled().performClick()
        assertTrue(toggleState)
    }

    @Test
    fun `AppAnalyzerViewModel and Screen inspect app revoke permissions via Shizuku and trigger AppInfo Delete`() {
        val context = appContext()
        val samplePkg = "com.sample.inspector"
        val permName = "android.permission.CAMERA"

        val fakeApk = File(context.cacheDir, "sample_inspector.apk").apply {
            writeBytes("fake-apk-binary".toByteArray())
        }
        val appInfo = ApplicationInfo().apply {
            packageName = samplePkg
            name = "Sample Inspector"
            nonLocalizedLabel = "Sample Inspector"
            sourceDir = fakeApk.absolutePath
            publicSourceDir = fakeApk.absolutePath
        }
        val pkgInfo = PackageInfo().apply {
            packageName = samplePkg
            versionName = "2.4.1"
            longVersionCode = 241L
            applicationInfo = appInfo
            requestedPermissions = arrayOf(permName)
            requestedPermissionsFlags = intArrayOf(PackageInfo.REQUESTED_PERMISSION_GRANTED)
        }
        val camPermInfo = PermissionInfo().apply {
            name = permName
            packageName = "android"
            protectionLevel = PermissionInfo.PROTECTION_DANGEROUS
        }
        val shadowPm = shadowOf(context.packageManager)
        shadowPm.installPackage(pkgInfo)
        shadowPm.addPermissionInfo(camPermInfo)

        val fakeShizuku = FakeShizukuBridge(
            ready = true,
            packages = listOf(samplePkg to fakeApk.absolutePath)
        )
        val repository = AppAnalyzerRepository(context, fakeShizuku)
        val viewModel = AppAnalyzerViewModel(repository)

        composeTestRule.setContent {
            DeviceInfoTheme(themeMode = ThemeMode.DARK, dynamicColor = false) {
                AppAnalyzerScreen(
                    viewModel = viewModel,
                    onCopy = { _, _ -> },
                    onShowMessage = {},
                    onBack = {}
                )
            }
        }

        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule.onAllNodesWithTag("app_item_$samplePkg").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("app_item_$samplePkg").assertIsDisplayed().performClick()

        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule.onAllNodesWithTag("app_detail_summary_card").fetchSemanticsNodes().isNotEmpty()
        }

        composeTestRule.onNodeWithTag("app_detail_list")
            .performScrollToNode(hasTestTag("perm_toggle_CAMERA"))
        composeTestRule.onNodeWithTag("perm_toggle_CAMERA").performClick()
        composeTestRule.waitForIdle()
        assertEquals(listOf(samplePkg to permName), fakeShizuku.revokedPermissions)

        composeTestRule.onNodeWithTag("app_detail_list")
            .performScrollToNode(hasTestTag("app_detail_certificates_card"))
        composeTestRule.onNodeWithTag("app_detail_certificates_card").assertIsDisplayed()

        composeTestRule.onNodeWithTag("app_detail_list")
            .performScrollToNode(hasTestTag("app_detail_open_info_button"))
        composeTestRule.onNodeWithTag("app_detail_open_info_button").performClick()
        val infoIntent = shadowOf(context).nextStartedActivity
        assertNotNull(infoIntent)
        assertEquals(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, infoIntent.action)
        assertEquals("package:$samplePkg", infoIntent.dataString)

        composeTestRule.onNodeWithTag("app_detail_delete_button").performClick()
        composeTestRule.onNodeWithTag("confirm_shizuku_delete_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertEquals(listOf(samplePkg), fakeShizuku.uninstalledPackages)

        val suggestedName = viewModel.prepareApkExtraction(fakeApk.absolutePath, samplePkg, "2.4.1")
        assertEquals("com.sample.inspector_v2.4.1.apk", suggestedName)
        fakeApk.delete()
    }
}
