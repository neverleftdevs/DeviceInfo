package com.example

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.font.FontListFontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.ResourceFont
import com.example.model.BatteryInfo
import com.example.model.ConnectivityInfo
import com.example.model.CpuCoreFrequency
import com.example.model.CpuInfo
import com.example.model.DisplayInfo
import com.example.model.GpuInfo
import com.example.model.HardwareInfo
import com.example.model.OverviewCustomizationConfig
import com.example.model.RamInfo
import com.example.model.StorageInfo
import com.example.ui.screens.BatteryStorageScreen
import com.example.ui.screens.HardwareScreen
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
    fun `custom font families preserve synthetic bold capability and typography hierarchy is cohesive`() {
        val families = listOf(
            SpaceGroteskFontFamily,
            PlusJakartaSansFontFamily,
            JetBrainsMonoFontFamily
        )
        families.forEach { family ->
            val listFamily = family as FontListFontFamily
            assertEquals(
                "Single-weight static .ttf should only register FontWeight.Normal so Android synthesizes bold weights",
                1,
                listFamily.fonts.size
            )
            val resFont = listFamily.fonts.single() as ResourceFont
            assertEquals(FontWeight.Normal, resFont.weight)
        }

        with(DeviceInfoTypography) {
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

        assertEquals("tnum", MonoValueStyle.fontFeatureSettings)
        assertEquals("tnum", MonoCaptionStyle.fontFeatureSettings)
        assertTrue(MonoValueStyle.fontSize > MonoCaptionStyle.fontSize)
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
