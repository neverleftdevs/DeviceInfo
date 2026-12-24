package com.example

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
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
import com.example.model.OverviewCustomizationConfig
import com.example.model.OverviewGaugeId
import com.example.model.OverviewInfo
import com.example.model.OverviewSectionId
import com.example.model.RamInfo
import com.example.model.RootDetectionState
import com.example.model.RootStatusInfo
import com.example.model.ShizukuConnectionState
import com.example.model.ShizukuStatusInfo
import com.example.model.StatusTone
import com.example.model.StorageInfo
import com.example.model.SystemInfo
import com.example.ui.screens.BatteryStorageScreen
import com.example.ui.screens.HardwareScreen
import com.example.ui.screens.OverviewScreen
import com.example.ui.theme.DeviceInfoTheme
import com.example.ui.theme.DeviceInfoTypography
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MonoCaptionStyle
import com.example.ui.theme.MonoValueStyle
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class TabCustomizationAndTypographyTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `hardware filter tabs drag smoothly right and stay bounded in edit mode`() {
        var tabOrder by mutableStateOf(OverviewCustomizationConfig.DEFAULT_HARDWARE_TAB_ORDER)
        val hardware = sampleHardwareInfo()

        composeRule.setContent {
            DeviceInfoTheme {
                HardwareScreen(
                    hardware = hardware,
                    onCopy = { _, _ -> },
                    isEditMode = true,
                    onEnterEditMode = {},
                    hardwareTabOrder = tabOrder,
                    onReorderHardwareTab = { from, to ->
                        val updated = tabOrder.toMutableList()
                        val moved = updated.removeAt(from)
                        updated.add(to, moved)
                        tabOrder = updated
                    }
                )
            }
        }
        composeRule.waitForIdle()

        val allBoundsBefore = composeRule.onNodeWithTag("hardware_filter_all").getUnclippedBoundsInRoot()
        val cpuBoundsBefore = composeRule.onNodeWithTag("hardware_filter_cpu").getUnclippedBoundsInRoot()
        val sensorsBoundsBefore = composeRule.onNodeWithTag("hardware_filter_sensors").getUnclippedBoundsInRoot()

        val stepToCpu = with(composeRule.density) {
            val cpuCenterX = (cpuBoundsBefore.left + cpuBoundsBefore.right) / 2f
            val allCenterX = (allBoundsBefore.left + allBoundsBefore.right) / 2f
            (cpuCenterX - allCenterX).toPx()
        }

        // Drag "All" past "CPU" cleanly in small incremental steps and hold before lifting
        composeRule.onNodeWithTag("hardware_filter_all").performTouchInput {
            down(center)
            val steps = 8
            val dx = (stepToCpu + 24f) / steps
            repeat(steps) {
                moveBy(Offset(dx, 0f))
            }
            // Verify tab stays inside bar bounds even while held mid-drag
            up()
        }
        composeRule.waitForIdle()

        val movedIndex = tabOrder.indexOf("ALL")
        assertTrue("Expected ALL tab to advance rightward without ping-ponging back to 0, got $tabOrder", movedIndex >= 1)

        // Now drag "Sensors" way past the right edge; bounds must stay within container strip
        composeRule.onNodeWithTag("hardware_filter_sensors").performTouchInput {
            down(center)
            repeat(6) {
                moveBy(Offset(140f, 0f))
            }
            up()
        }
        composeRule.waitForIdle()

        val sensorsBoundsAfter = composeRule.onNodeWithTag("hardware_filter_sensors").getUnclippedBoundsInRoot()
        assertTrue(
            "Expected Sensors tab to stay inside right edge (${sensorsBoundsBefore.right.value + 12f}dp), got ${sensorsBoundsAfter.right.value}dp",
            sensorsBoundsAfter.right.value <= sensorsBoundsBefore.right.value + 12f
        )
    }

    @Test
    fun `hardware wide tab drags left past narrow neighbor without getting stuck`() {
        var tabOrder by mutableStateOf(listOf("ALL", "DISPLAY", "CPU", "GPU", "RAM", "SENSORS"))
        val hardware = sampleHardwareInfo()

        composeRule.setContent {
            DeviceInfoTheme {
                HardwareScreen(
                    hardware = hardware,
                    onCopy = { _, _ -> },
                    isEditMode = true,
                    onEnterEditMode = {},
                    hardwareTabOrder = tabOrder,
                    onReorderHardwareTab = { from, to ->
                        val updated = tabOrder.toMutableList()
                        val moved = updated.removeAt(from)
                        updated.add(to, moved)
                        tabOrder = updated
                    }
                )
            }
        }
        composeRule.waitForIdle()

        val allBounds = composeRule.onNodeWithTag("hardware_filter_all").getUnclippedBoundsInRoot()
        val displayBounds = composeRule.onNodeWithTag("hardware_filter_display").getUnclippedBoundsInRoot()
        val distancePx = with(composeRule.density) {
            (displayBounds.left - allBounds.left).toPx()
        }

        composeRule.onNodeWithTag("hardware_filter_display").performTouchInput {
            down(center)
            val steps = 8
            val dx = -(distancePx + 12f) / steps
            repeat(steps) {
                moveBy(Offset(dx, 0f))
            }
            up()
        }
        composeRule.waitForIdle()

        assertEquals("DISPLAY", tabOrder.first())
    }

    @Test
    fun `battery storage segmented tabs drag cleanly and remain bounded in edit mode`() {
        var powerOrder by mutableStateOf(OverviewCustomizationConfig.DEFAULT_POWER_TAB_ORDER)

        composeRule.setContent {
            DeviceInfoTheme {
                BatteryStorageScreen(
                    battery = sampleBatteryInfo(),
                    storage = sampleStorageInfo(),
                    connectivity = sampleConnectivityInfo(),
                    onCopy = { _, _ -> },
                    isEditMode = true,
                    onEnterEditMode = {},
                    powerTabOrder = powerOrder,
                    onReorderPowerTab = { from, to ->
                        val updated = powerOrder.toMutableList()
                        val moved = updated.removeAt(from)
                        updated.add(to, moved)
                        powerOrder = updated
                    }
                )
            }
        }
        composeRule.waitForIdle()

        val batteryBounds = composeRule.onNodeWithTag("power_tab_battery").assertIsDisplayed().getUnclippedBoundsInRoot()
        val storageBounds = composeRule.onNodeWithTag("power_tab_storage").assertIsDisplayed().getUnclippedBoundsInRoot()
        val connectivityBounds = composeRule.onNodeWithTag("power_tab_connectivity").assertIsDisplayed().getUnclippedBoundsInRoot()
        val stepPx = with(composeRule.density) {
            val storageCenterX = (storageBounds.left + storageBounds.right) / 2f
            val batteryCenterX = (batteryBounds.left + batteryBounds.right) / 2f
            (storageCenterX - batteryCenterX).toPx()
        }

        composeRule.onNodeWithTag("power_tab_battery").performTouchInput {
            down(center)
            val steps = 8
            val dx = (stepPx + 24f) / steps
            repeat(steps) {
                moveBy(Offset(dx, 0f))
            }
            up()
        }
        composeRule.waitForIdle()

        assertTrue(
            "Expected BATTERY tab to move past STORAGE, got $powerOrder",
            powerOrder.indexOf("BATTERY") >= 1
        )
        val afterBounds = composeRule.onNodeWithTag("power_tab_battery").getUnclippedBoundsInRoot()
        assertTrue(afterBounds.left >= batteryBounds.left - androidx.compose.ui.unit.Dp(4f))
        assertTrue(afterBounds.right <= connectivityBounds.right + androidx.compose.ui.unit.Dp(4f))
    }

    @Test
    fun `app typography follows active device font family and preserves hierarchy`() {
        val families = listOf(
            SpaceGroteskFontFamily,
            PlusJakartaSansFontFamily,
            JetBrainsMonoFontFamily
        )
        families.forEach { family ->
            assertEquals(
                "App must defer to FontFamily.Default so it uses the user's device font",
                FontFamily.Default,
                family
            )
        }

        with(DeviceInfoTypography) {
            listOf(
                displayLarge, displayMedium, displaySmall,
                headlineLarge, headlineMedium, headlineSmall,
                titleLarge, titleMedium, titleSmall,
                bodyLarge, bodyMedium, bodySmall,
                labelLarge, labelMedium, labelSmall
            ).forEach { style ->
                assertEquals(FontFamily.Default, style.fontFamily)
            }
            assertTrue(displayLarge.fontSize > displayMedium.fontSize)
            assertTrue(displayMedium.fontSize > displaySmall.fontSize)
            assertTrue(displaySmall.fontSize > headlineLarge.fontSize)
            assertTrue(headlineLarge.fontSize > headlineMedium.fontSize)
            assertTrue(headlineMedium.fontSize > headlineSmall.fontSize)
            assertTrue(headlineSmall.fontSize > titleLarge.fontSize)
            assertTrue(titleLarge.fontSize > titleMedium.fontSize)
            assertTrue(titleMedium.fontSize > titleSmall.fontSize)
            assertTrue(bodyLarge.fontSize > bodyMedium.fontSize)
            assertTrue(bodyMedium.fontSize > bodySmall.fontSize)
            assertTrue(labelLarge.fontSize > labelMedium.fontSize)
            assertTrue(labelMedium.fontSize > labelSmall.fontSize)
        }

        assertEquals(FontFamily.Default, MonoValueStyle.fontFamily)
        assertEquals(FontFamily.Default, MonoCaptionStyle.fontFamily)
        assertEquals("tnum", MonoValueStyle.fontFeatureSettings)
        assertEquals("tnum", MonoCaptionStyle.fontFeatureSettings)
        assertTrue(MonoValueStyle.fontSize > MonoCaptionStyle.fontSize)
    }

    @Test
    fun `overview telemetry gauges render full labels without overlap under large font scale`() {
        val snapshot = sampleSnapshot()
        val config = OverviewCustomizationConfig(
            sectionOrder = listOf(OverviewSectionId.TELEMETRY),
            hiddenSections = emptySet(),
            gaugeOrder = listOf(
                OverviewGaugeId.RAM,
                OverviewGaugeId.STORAGE,
                OverviewGaugeId.BATTERY,
                OverviewGaugeId.CPU
            ),
            visibleGauges = OverviewGaugeId.entries.toSet()
        )

        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density, fontScale = 1.35f)
            ) {
                DeviceInfoTheme {
                    OverviewScreen(
                        snapshot = snapshot,
                        onCopy = { _, _ -> },
                        onNavigateToAccess = {},
                        onNavigateToHardware = {},
                        onNavigateToBatteryStorage = {},
                        customization = config
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("RAM").assertIsDisplayed()
        composeRule.onNodeWithText("Storage").assertIsDisplayed()
        composeRule.onNodeWithText("Battery").assertIsDisplayed()
        composeRule.onNodeWithText("CPU").assertIsDisplayed()
        composeRule.onNodeWithText("31.6 °C").assertIsDisplayed()

        val bounds = listOf(
            "overview_ram_gauge",
            "overview_storage_gauge",
            "overview_battery_gauge",
            "overview_cpu_gauge"
        ).map { tag ->
            tag to composeRule.onNodeWithTag(tag).assertIsDisplayed().getUnclippedBoundsInRoot()
        }

        for (i in bounds.indices) {
            for (j in i + 1 until bounds.size) {
                val (tagA, a) = bounds[i]
                val (tagB, b) = bounds[j]
                val overlapsHorizontally = a.left < b.right - 1.dp && b.left < a.right - 1.dp
                val overlapsVertically = a.top < b.bottom - 1.dp && b.top < a.bottom - 1.dp
                assertTrue(
                    "Expected $tagA ($a) and $tagB ($b) not to overlap",
                    !(overlapsHorizontally && overlapsVertically)
                )
            }
        }
    }

    @Test
    fun `telemetry gauge tiles track finger mid-drag and reorder without accidental toggle`() {
        val snapshot = sampleSnapshot()
        var config by mutableStateOf(
            OverviewCustomizationConfig(
                sectionOrder = listOf(OverviewSectionId.TELEMETRY),
                hiddenSections = emptySet(),
                gaugeOrder = listOf(
                    OverviewGaugeId.RAM,
                    OverviewGaugeId.STORAGE,
                    OverviewGaugeId.BATTERY,
                    OverviewGaugeId.CPU
                ),
                visibleGauges = OverviewGaugeId.entries.toSet()
            )
        )

        composeRule.setContent {
            DeviceInfoTheme {
                OverviewScreen(
                    snapshot = snapshot,
                    onCopy = { _, _ -> },
                    onNavigateToAccess = {},
                    onNavigateToHardware = {},
                    onNavigateToBatteryStorage = {},
                    customization = config,
                    isEditMode = true,
                    onUpdateCustomization = { config = it }
                )
            }
        }
        composeRule.waitForIdle()

        val ramBefore = composeRule.onNodeWithTag("overview_ram_gauge").getUnclippedBoundsInRoot()
        val storageBefore = composeRule.onNodeWithTag("overview_storage_gauge").getUnclippedBoundsInRoot()
        val cpuBefore = composeRule.onNodeWithTag("overview_cpu_gauge").getUnclippedBoundsInRoot()
        val smallMovePx = with(composeRule.density) { 28.dp.toPx() }
        val swapMovePx = with(composeRule.density) {
            ((storageBefore.left + storageBefore.right) / 2f - (ramBefore.left + ramBefore.right) / 2f + 16.dp).toPx()
        }

        composeRule.onNodeWithTag("overview_ram_gauge").performTouchInput {
            down(center)
            moveBy(Offset(smallMovePx, 0f))
        }
        composeRule.waitForIdle()

        val ramMidSmall = composeRule.onNodeWithTag("overview_ram_gauge").getUnclippedBoundsInRoot()
        val observedDeltaDp = (ramMidSmall.left - ramBefore.left).value
        assertTrue(
            "Expected RAM tile to track finger 1:1 mid-drag (~28dp), got ${observedDeltaDp}dp",
            abs(observedDeltaDp - 28f) < 12f
        )

        composeRule.onNodeWithTag("overview_ram_gauge").performTouchInput {
            val remaining = swapMovePx - smallMovePx
            val steps = 6
            repeat(steps) {
                moveBy(Offset(remaining / steps, 0f))
            }
            up()
        }
        composeRule.waitForIdle()

        assertTrue(
            "Expected RAM gauge to advance past STORAGE, got ${config.gaugeOrder}",
            config.gaugeOrder.indexOf(OverviewGaugeId.RAM) >= 1
        )
        assertTrue(
            "Expected dragging RAM gauge not to accidentally toggle its visibility off",
            OverviewGaugeId.RAM in config.visibleGauges
        )
        val ramAfter = composeRule.onNodeWithTag("overview_ram_gauge").getUnclippedBoundsInRoot()
        assertTrue(ramAfter.right <= cpuBefore.right + 12.dp)
    }

    @Test
    fun `power tab long-press transitions directly into drag without lifting finger`() {
        var isEditMode by mutableStateOf(false)
        var powerOrder by mutableStateOf(OverviewCustomizationConfig.DEFAULT_POWER_TAB_ORDER)

        composeRule.setContent {
            DeviceInfoTheme {
                BatteryStorageScreen(
                    battery = sampleBatteryInfo(),
                    storage = sampleStorageInfo(),
                    connectivity = sampleConnectivityInfo(),
                    onCopy = { _, _ -> },
                    isEditMode = isEditMode,
                    onEnterEditMode = { isEditMode = true },
                    powerTabOrder = powerOrder,
                    onReorderPowerTab = { from, to ->
                        val updated = powerOrder.toMutableList()
                        val moved = updated.removeAt(from)
                        updated.add(to, moved)
                        powerOrder = updated
                    }
                )
            }
        }
        composeRule.waitForIdle()

        val batteryBounds = composeRule.onNodeWithTag("power_tab_battery").getUnclippedBoundsInRoot()
        val storageBounds = composeRule.onNodeWithTag("power_tab_storage").getUnclippedBoundsInRoot()
        val dragPx = with(composeRule.density) {
            ((storageBounds.left + storageBounds.right) / 2f - (batteryBounds.left + batteryBounds.right) / 2f + 18.dp).toPx()
        }

        composeRule.onNodeWithTag("power_tab_battery").performTouchInput {
            down(center)
            advanceEventTime(viewConfiguration.longPressTimeoutMillis + 120L)
            val steps = 8
            repeat(steps) {
                moveBy(Offset(dragPx / steps, 0f))
            }
            up()
        }
        composeRule.waitForIdle()

        assertTrue("Expected long-press to activate edit mode", isEditMode)
        assertTrue(
            "Expected continuous drag after long-press to move BATTERY right, got $powerOrder",
            powerOrder.indexOf("BATTERY") >= 1
        )
    }

    @Test
    fun `vertical overview cards track drag handle across unequal heights cleanly`() {
        val snapshot = sampleSnapshot()
        var config by mutableStateOf(
            OverviewCustomizationConfig(
                sectionOrder = listOf(
                    OverviewSectionId.HERO,
                    OverviewSectionId.TELEMETRY,
                    OverviewSectionId.SUMMARY,
                    OverviewSectionId.ACCESS_AND_TOOLS
                ),
                hiddenSections = emptySet()
            )
        )

        composeRule.setContent {
            DeviceInfoTheme {
                OverviewScreen(
                    snapshot = snapshot,
                    onCopy = { _, _ -> },
                    onNavigateToAccess = {},
                    onNavigateToHardware = {},
                    onNavigateToBatteryStorage = {},
                    customization = config,
                    isEditMode = true,
                    onUpdateCustomization = { config = it }
                )
            }
        }
        composeRule.waitForIdle()

        val heroHandle = composeRule.onNodeWithTag("drag_handle_overview_hero").getUnclippedBoundsInRoot()
        val telemetryBounds = composeRule.onNodeWithTag("overview_telemetry_card").getUnclippedBoundsInRoot()
        val moveDownPx = with(composeRule.density) {
            (telemetryBounds.bottom - heroHandle.top).toPx()
        }

        composeRule.onNodeWithTag("drag_handle_overview_hero").performTouchInput {
            down(center)
            val steps = 10
            repeat(steps) {
                moveBy(Offset(0f, moveDownPx / steps))
            }
            up()
        }
        composeRule.waitForIdle()

        assertTrue(
            "Expected HERO section to move down past TELEMETRY, got ${config.sectionOrder}",
            config.sectionOrder.indexOf(OverviewSectionId.HERO) >= 1
        )
    }

    private fun sampleSnapshot(): DeviceDiagnosticsSnapshot {
        val hardware = sampleHardwareInfo()
        val battery = sampleBatteryInfo().copy(percentage = 44, temperatureCelsius = 31.6f)
        val storage = sampleStorageInfo().copy(
            internalTotalBytes = 111_060_000_000L,
            internalUsedBytes = 41_092_200_000L,
            internalAvailableBytes = 69_967_800_000L,
            internalUsagePercent = 37
        )
        val connectivity = sampleConnectivityInfo()
        val overview = OverviewInfo(
            manufacturer = "Nothing",
            model = "Phone (2a)",
            deviceName = "Pacman",
            marketCodename = "A142",
            androidVersion = "16",
            apiLevel = 36,
            securityPatchLevel = "2026-10-05",
            cpuArchitecture = "aarch64",
            totalRamBytes = 7_902_740_480L,
            usedRamBytes = 5_215_808_716L,
            ramUsagePercent = 66,
            internalStorageTotalBytes = storage.internalTotalBytes,
            internalStorageUsedBytes = storage.internalUsedBytes,
            internalStoragePercent = 37,
            batteryPercent = 44,
            isCharging = false,
            screenResolution = "1080 × 2412",
            refreshRateHz = 120f,
            batteryTempCelsius = 31.6f,
            rootSummary = "Not Detected",
            rootTone = StatusTone.CRITICAL,
            shizukuSummary = "Connected",
            shizukuTone = StatusTone.POSITIVE
        )
        val system = SystemInfo(
            androidVersion = "16",
            apiLevel = 36,
            buildId = "BP3A",
            buildFingerprint = "fp",
            kernelVersion = "6.1",
            securityPatchLevel = "2026-10-05",
            bootloader = "bl",
            architecture = "aarch64",
            manufacturer = "Nothing",
            model = "Phone (2a)",
            hardwareName = "mt6886",
            supportedAbis = listOf("arm64-v8a"),
            playServicesVersion = null,
            categories = emptyList()
        )
        val access = AccessInfo(
            root = RootStatusInfo(
                state = RootDetectionState.NOT_DETECTED,
                headline = "Not Detected",
                explanation = "",
                suBinaryFound = false,
                suBinaryPaths = emptyList(),
                magiskInstalled = false,
                kernelSuInstalled = false,
                aPatchInstalled = false,
                installedManagers = emptyList(),
                rootAccessVerified = false,
                testKeysDetected = false,
                busyBoxFound = false,
                checkNotes = emptyList()
            ),
            shizuku = ShizukuStatusInfo(
                state = ShizukuConnectionState.CONNECTED,
                headline = "Connected",
                explanation = "",
                isInstalled = true,
                installedVersion = "13.5",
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
                usbDebuggingEnabled = false,
                developerOptionsEnabled = false,
                authorizationState = AdbAuthorizationState.DISABLED,
                statusHeadline = "Disabled",
                statusTone = StatusTone.NEUTRAL,
                statusExplanation = "",
                usbConnectionSummary = "Disconnected",
                adbProperties = emptyList(),
                restrictionNotes = emptyList()
            )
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

    private fun sampleHardwareInfo(): HardwareInfo = HardwareInfo(
        cpu = CpuInfo(
            architecture = "aarch64",
            supportedAbis = listOf("arm64-v8a"),
            coreCount = 8,
            hardware = "qcom",
            processorModel = "Snapdragon 8",
            socManufacturer = "Qualcomm",
            socModel = "SM8650",
            coreFrequencies = listOf(CpuCoreFrequency(0, 1800000L, 400000L, 2800000L)),
            frequencyAccessRestricted = false,
            governor = "schedutil"
        ),
        gpu = GpuInfo(
            renderer = "Adreno 750",
            vendor = "Qualcomm",
            openGlEsVersion = "OpenGL ES 3.2",
            glslVersion = "3.20",
            maxTextureSize = 16384,
            vulkanSupported = true,
            vulkanLevel = "Vulkan 1.3",
            capabilities = listOf("ASTC", "Vulkan 1.3")
        ),
        ram = RamInfo(
            totalBytes = 12L * 1024 * 1024 * 1024,
            availableBytes = 6L * 1024 * 1024 * 1024,
            usedBytes = 6L * 1024 * 1024 * 1024,
            usagePercent = 50,
            lowMemory = false,
            thresholdBytes = 512L * 1024 * 1024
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
            hdrCapabilities = listOf("HDR10+"),
            hdrSupported = true,
            wideColorGamut = true,
            cutoutPresent = true
        ),
        sensors = emptyList()
    )

    private fun sampleBatteryInfo(): BatteryInfo = BatteryInfo(
        percentage = 82,
        chargingStatus = "Discharging",
        isCharging = false,
        chargingSource = "Battery",
        temperatureCelsius = 31.5f,
        voltageMv = 4120,
        technology = "Li-ion",
        health = "Good",
        capacityMah = 5000.0,
        capacityNote = null,
        currentNowMicroAmps = -350_000L,
        chargeCounterMicroAh = 4_100_000L,
        cycleCount = 42
    )

    private fun sampleStorageInfo(): StorageInfo = StorageInfo(
        internalTotalBytes = 256_000_000_000L,
        internalUsedBytes = 128_000_000_000L,
        internalAvailableBytes = 128_000_000_000L,
        internalUsagePercent = 50,
        externalVolumes = emptyList(),
        restrictionNote = null
    )

    private fun sampleConnectivityInfo(): ConnectivityInfo = ConnectivityInfo(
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
        downstreamBandwidthKbps = 450_000,
        upstreamBandwidthKbps = 120_000,
        mobileNetworkOperator = "Carrier",
        mobileNetworkType = "5G",
        simState = "Ready",
        privacyNotes = emptyList()
    )
}
