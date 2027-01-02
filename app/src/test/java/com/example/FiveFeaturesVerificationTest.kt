package com.example

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.data.battery.BatteryAlertKind
import com.example.data.battery.ThermalBatteryAlertEvaluator
import com.example.model.AccessInfo
import com.example.model.AdbAuthorizationState
import com.example.model.AdbInfo
import com.example.model.AppAbiFilter
import com.example.model.AppAnalyzerFilterState
import com.example.model.AppFilterMode
import com.example.model.AppSettings
import com.example.model.AppSortMode
import com.example.model.AppTargetSdkFilter
import com.example.model.BatteryInfo
import com.example.model.ConnectivityInfo
import com.example.model.CpuInfo
import com.example.model.DeviceDiagnosticsSnapshot
import com.example.model.DisplayInfo
import com.example.model.GpuInfo
import com.example.model.HardwareInfo
import com.example.model.HighRiskPermissions
import com.example.model.InstalledAppSummary
import com.example.model.OverviewInfo
import com.example.model.RamInfo
import com.example.model.RootDetectionState
import com.example.model.RootStatusInfo
import com.example.model.ShizukuConnectionState
import com.example.model.ShizukuStatusInfo
import com.example.model.StatusTone
import com.example.model.StorageInfo
import com.example.model.SystemInfo
import com.example.report.DeviceSummaryExporter
import com.example.ui.screens.HardwareTestsScreen
import com.example.ui.theme.DeviceInfoTheme
import com.example.widget.BonnetWidgetUpdater
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class FiveFeaturesVerificationTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun sampleSnapshot(
        ipv4: String? = "192.168.1.42",
        tempC: Float? = 34.5f,
        batteryPct: Int? = 78
    ): DeviceDiagnosticsSnapshot {
        val overview = OverviewInfo(
            manufacturer = "Google",
            model = "Pixel 9",
            deviceName = "tokay",
            marketCodename = "tokay",
            androidVersion = "16",
            apiLevel = 36,
            securityPatchLevel = "2026-12-05",
            cpuArchitecture = "aarch64",
            totalRamBytes = 12L * 1024 * 1024 * 1024,
            usedRamBytes = 6L * 1024 * 1024 * 1024,
            ramUsagePercent = 50,
            internalStorageTotalBytes = 256_000_000_000L,
            internalStorageUsedBytes = 128_000_000_000L,
            internalStoragePercent = 50,
            batteryPercent = batteryPct,
            isCharging = false,
            screenResolution = "1080 × 2424",
            refreshRateHz = 120f,
            rootSummary = "Not Detected",
            rootTone = StatusTone.NEUTRAL,
            shizukuSummary = "Connected",
            shizukuTone = StatusTone.POSITIVE
        )
        return DeviceDiagnosticsSnapshot(
            overview = overview,
            hardware = HardwareInfo(
                cpu = CpuInfo("aarch64", listOf("arm64-v8a"), 8, "tensor", "Tensor G4", "Google", "G4", emptyList(), false, "schedutil"),
                gpu = GpuInfo("Mali-G715", "ARM", "OpenGL ES 3.2", null, 16384, true, "Vulkan 1.3", emptyList()),
                ram = RamInfo(overview.totalRamBytes, 6L * 1024 * 1024 * 1024, overview.usedRamBytes, 50, false, 256_000_000L),
                display = DisplayInfo("1080 × 2424", 1080, 2424, 420, "xxhdpi", 120f, listOf(60f, 120f), 420f, 420f, 6.3, listOf("HDR10"), true, true, true),
                sensors = emptyList()
            ),
            system = SystemInfo("16", 36, "BP1A", "google/tokay", "6.1.99", "2026-12-05", "slider", "aarch64", "Google", "Pixel 9", "tokay", listOf("arm64-v8a"), "25.0", emptyList()),
            access = AccessInfo(
                root = RootStatusInfo(RootDetectionState.NOT_DETECTED, "Not Detected", "No su", false, emptyList(), false, false, false, "None", emptyList(), false, false, false, emptyList()),
                shizuku = ShizukuStatusInfo(ShizukuConnectionState.CONNECTED, "Connected", "Ready", true, "13.5", "Shizuku", "moe.shizuku.privileged.api", true, 13, 2000, true, true, false, false, false),
                adb = AdbInfo(true, true, AdbAuthorizationState.AUTHORIZED, "Authorized", StatusTone.POSITIVE, "OK", "Connected", emptyList(), emptyList())
            ),
            battery = BatteryInfo(batteryPct, "Discharging", false, "Battery (Unplugged)", tempC, 4100, "Li-ion", "Good", 4700.0, null, -350_000L, null, 24),
            storage = StorageInfo(overview.internalStorageTotalBytes, overview.internalStorageUsedBytes, 128_000_000_000L, 50, emptyList(), null),
            connectivity = ConnectivityInfo(true, "Connected", "Wi-Fi", true, true, 866, 5180, -55, "Wi-Fi 6", ipv4, "fe80::1234", false, false, 100_000, 50_000, null, null, null, emptyList()),
            lastUpdatedMillis = 1_767_360_000_000L
        )
    }

    @Test
    fun appAnalyzerAdvancedFilters_filterBySdkAbiSplitRiskAndSort() {
        val modernArm64Split = InstalledAppSummary(
            packageName = "com.modern.app",
            appName = "Modern Split App",
            versionName = "2.0",
            versionCode = 20,
            isSystemApp = false,
            sourceApkPath = "/data/app/modern.apk",
            apkSizeBytes = 20_000_000L,
            targetSdk = 36,
            minSdk = 26,
            grantedPermissionsCount = 2,
            totalPermissionsCount = 4,
            runtimePermissionsCount = 2,
            primaryAbi = "arm64-v8a",
            supportedAbis = listOf("arm64-v8a"),
            splitApkCount = 3,
            highRiskPermissions = listOf("CAMERA", "RECORD_AUDIO")
        )
        val legacyArm32 = InstalledAppSummary(
            packageName = "com.legacy.tool",
            appName = "Legacy Arm32",
            versionName = "1.0",
            versionCode = 1,
            isSystemApp = true,
            sourceApkPath = "/system/app/legacy.apk",
            apkSizeBytes = 5_000_000L,
            targetSdk = 29,
            minSdk = 21,
            grantedPermissionsCount = 1,
            totalPermissionsCount = 1,
            runtimePermissionsCount = 0,
            primaryAbi = "armeabi-v7a",
            supportedAbis = listOf("armeabi-v7a"),
            splitApkCount = 0,
            highRiskPermissions = emptyList()
        )
        val pureDex = InstalledAppSummary(
            packageName = "com.dex.only",
            appName = "Pure Dex Utility",
            versionName = "1.5",
            versionCode = 15,
            isSystemApp = false,
            sourceApkPath = "/data/app/dex.apk",
            apkSizeBytes = 2_000_000L,
            targetSdk = 34,
            minSdk = 24,
            grantedPermissionsCount = 0,
            totalPermissionsCount = 1,
            runtimePermissionsCount = 0,
            primaryAbi = null,
            supportedAbis = emptyList(),
            splitApkCount = 0,
            highRiskPermissions = emptyList()
        )
        val apps = listOf(modernArm64Split, legacyArm32, pureDex)

        assertEquals(
            listOf("com.modern.app"),
            AppAnalyzerFilterState(targetSdk = AppTargetSdkFilter.SDK_35_PLUS).apply(apps, "").map { it.packageName }
        )
        assertEquals(
            listOf("com.legacy.tool"),
            AppAnalyzerFilterState(abi = AppAbiFilter.ARM32).apply(apps, "").map { it.packageName }
        )
        assertEquals(
            listOf("com.dex.only"),
            AppAnalyzerFilterState(abi = AppAbiFilter.NO_NATIVE).apply(apps, "").map { it.packageName }
        )
        assertEquals(
            listOf("com.modern.app"),
            AppAnalyzerFilterState(splitApksOnly = true, highRiskOnly = true).apply(apps, "").map { it.packageName }
        )
        assertEquals(
            listOf("com.modern.app", "com.legacy.tool", "com.dex.only"),
            AppAnalyzerFilterState(ownership = AppFilterMode.ALL, sortMode = AppSortMode.SIZE).apply(apps, "").map { it.packageName }
        )
        assertEquals(
            listOf("CAMERA", "READ_SMS"),
            HighRiskPermissions.extractHighRiskShortNames(
                listOf("android.permission.INTERNET", "android.permission.READ_SMS", "android.permission.CAMERA")
            )
        )
    }

    @Test
    fun deviceSummaryExporter_masksIpInMarkdownJsonAndRendersValidPng() {
        val snap = sampleSnapshot(ipv4 = "192.168.1.42")
        val mdRedacted = DeviceSummaryExporter.toMarkdown(snap, "1.2.5", maskIpAddresses = true)
        assertTrue(mdRedacted.contains("192.168.*.*"))
        assertFalse(mdRedacted.contains("192.168.1.42"))

        val mdFull = DeviceSummaryExporter.toMarkdown(snap, "1.2.5", maskIpAddresses = false)
        assertTrue(mdFull.contains("192.168.1.42"))

        val jsonStr = DeviceSummaryExporter.toJson(snap, "1.2.5", maskIpAddresses = true)
        val parsed = JSONObject(jsonStr)
        assertEquals("Bonnet", parsed.getString("generator"))
        assertTrue(parsed.getBoolean("redacted"))
        assertEquals("192.168.*.*", parsed.getJSONObject("network").getString("ipv4"))

        val png = DeviceSummaryExporter.renderPngBytes(snap, "1.2.5", maskIpAddresses = true)
        assertTrue(png.size > 1000)
        // PNG magic bytes: 89 50 4E 47
        assertEquals(0x89.toByte(), png[0])
        assertEquals(0x50.toByte(), png[1])
        assertEquals(0x4E.toByte(), png[2])
        assertEquals(0x47.toByte(), png[3])
    }

    @Test
    fun thermalBatteryAlertEvaluator_triggersExpectedAlertsAndRespectsCooldown() {
        val settings = AppSettings(
            thermalAlertsEnabled = true,
            thermalAlertThresholdCelsius = 42f,
            batteryLowAlertEnabled = true,
            batteryLowThresholdPercent = 20,
            slowChargingAlertEnabled = true
        )
        val hotLowBattery = BatteryInfo(
            percentage = 15,
            chargingStatus = "Discharging",
            isCharging = false,
            chargingSource = "Battery (Unplugged)",
            temperatureCelsius = 43.5f,
            voltageMv = 3700,
            technology = "Li-ion",
            health = "Good",
            capacityMah = 4500.0,
            capacityNote = null,
            currentNowMicroAmps = -500_000L,
            chargeCounterMicroAh = null,
            cycleCount = null
        )
        val now = 1_000_000_000L
        val firstRun = ThermalBatteryAlertEvaluator.evaluate(hotLowBattery, settings, now, emptyMap())
        assertEquals(setOf(BatteryAlertKind.THERMAL_HIGH, BatteryAlertKind.BATTERY_LOW), firstRun.map { it.kind }.toSet())

        val cooldownRun = ThermalBatteryAlertEvaluator.evaluate(
            hotLowBattery,
            settings,
            now + 60_000L,
            mapOf(BatteryAlertKind.THERMAL_HIGH to now, BatteryAlertKind.BATTERY_LOW to now)
        )
        assertTrue(cooldownRun.isEmpty())

        val slowChargingBattery = BatteryInfo(
            percentage = 40,
            chargingStatus = "Charging",
            isCharging = true,
            chargingSource = "USB Port",
            temperatureCelsius = 30f,
            voltageMv = 4000,
            technology = "Li-ion",
            health = "Good",
            capacityMah = 4500.0,
            capacityNote = null,
            currentNowMicroAmps = 250_000L, // 250 mA * 4V = 1.0W (< 2.2W)
            chargeCounterMicroAh = null,
            cycleCount = null
        )
        val slowSignals = ThermalBatteryAlertEvaluator.evaluate(slowChargingBattery, settings, now, emptyMap())
        assertEquals(listOf(BatteryAlertKind.SLOW_CHARGING), slowSignals.map { it.kind })

        // Near full (>= 85%) should not false-trigger slow charging during trickle phase
        val trickleSignals = ThermalBatteryAlertEvaluator.evaluate(
            slowChargingBattery.copy(percentage = 92),
            settings,
            now,
            emptyMap()
        )
        assertTrue(trickleSignals.isEmpty())
    }

    @Test
    fun hardwareTestsScreen_rendersAndTracksPassFailVerdicts() {
        composeTestRule.setContent {
            DeviceInfoTheme {
                HardwareTestsScreen(
                    deviceModel = "Pixel 9",
                    onBack = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("hardware_tests_screen").assertIsDisplayed()
        composeTestRule.onNodeWithText("0/6").assertIsDisplayed()

        composeTestRule.onNodeWithTag("test_sensors_pass").performClick()
        composeTestRule.onNodeWithText("1/6").assertIsDisplayed()

        composeTestRule.onNodeWithTag("hardware_tests_reset_button").performClick()
        composeTestRule.onNodeWithText("0/6").assertIsDisplayed()
    }

    @Test
    fun homeWidgets_buildVitalsAndCompactRemoteViewsCleanly() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val snap = sampleSnapshot()
        val data = BonnetWidgetUpdater.buildData(context, snap)
        assertEquals("Pixel 9", data.deviceModel)
        assertEquals(50, data.ramPercent)
        assertEquals(78, data.batteryPercent)
        assertEquals(50, data.storagePercent)

        val vitalsViews = BonnetWidgetUpdater.buildVitalsViews(context, data)
        val compactViews = BonnetWidgetUpdater.buildCompactViews(context, data)
        assertEquals(context.packageName, vitalsViews.`package`)
        assertEquals(context.packageName, compactViews.`package`)
    }
}
