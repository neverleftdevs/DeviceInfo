package com.example

import android.content.Context
import android.content.res.Configuration
import android.provider.Settings
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.test.core.app.ApplicationProvider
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
import com.example.model.StatusTone
import com.example.model.StorageInfo
import com.example.model.SystemInfo
import com.example.model.ThemeMode
import com.example.ui.components.DeviceInfoSplitSplashOverlay
import com.example.ui.screens.OverviewScreen
import com.example.ui.theme.DeviceInfoTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class SplitSplashOverlayTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `starting splash resources support light and night themes while preserving launcher icon`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertNotNull(ContextCompat.getDrawable(context, R.drawable.ic_splash_empty))
        assertNotNull(ContextCompat.getDrawable(context, R.drawable.ic_launcher_background))
        assertNotNull(ContextCompat.getDrawable(context, R.drawable.ic_launcher_foreground))

        val lightColor = ContextCompat.getColor(context, R.color.splash_background_light)
        val darkColor = ContextCompat.getColor(context, R.color.splash_background_dark)
        assertTrue(lightColor != darkColor)

        val nightConfig = Configuration(context.resources.configuration).apply {
            uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or Configuration.UI_MODE_NIGHT_YES
        }
        val nightContext = context.createConfigurationContext(nightConfig)
        val nightThemeId = nightContext.resources.getIdentifier("Theme.DeviceInfo.Starting", "style", context.packageName)
        assertTrue("Theme.DeviceInfo.Starting should resolve in night configuration", nightThemeId != 0)
    }

    @Test
    fun `splash waits until app is ready then animates centered mark, horizontal split, and overview reveal`() {
        var isReady by mutableStateOf(false)
        var showSplash by mutableStateOf(true)
        var finishedCalls = 0
        val snapshot = sampleOverviewSnapshot()

        composeTestRule.mainClock.autoAdvance = false

        composeTestRule.setContent {
            DeviceInfoTheme(themeMode = ThemeMode.LIGHT, dynamicColor = false) {
                Box(modifier = Modifier.fillMaxSize()) {
                    OverviewScreen(
                        snapshot = snapshot,
                        onCopy = { _, _ -> },
                        onNavigateToAccess = {},
                        onNavigateToHardware = {},
                        onNavigateToBatteryStorage = {}
                    )
                    if (showSplash) {
                        DeviceInfoSplitSplashOverlay(
                            isAppReady = isReady,
                            onSplashFinished = {
                                finishedCalls++
                                showSplash = false
                            }
                        )
                    }
                }
            }
        }

        // Before readiness, animation must not finish or split
        composeTestRule.mainClock.advanceTimeBy(300L)
        assertEquals(0, finishedCalls)
        assertTrue(showSplash)
        composeTestRule.onNodeWithTag("splash_overlay").assertExists()
        composeTestRule.onNodeWithTag("splash_icon_top_half").assertDoesNotExist()

        // Mark app ready -> Phase 1 initial appearance
        Snapshot.withMutableSnapshot { isReady = true }
        composeTestRule.waitForIdle()
        composeTestRule.mainClock.advanceTimeBy(320L)

        composeTestRule.onNodeWithTag("splash_icon_whole").assertIsDisplayed()
        composeTestRule.onNodeWithTag("splash_brand_label").assertIsDisplayed()
        composeTestRule.onNodeWithText("neverleftdevs").assertIsDisplayed()

        val rootBounds = composeTestRule.onNodeWithTag("splash_overlay").getUnclippedBoundsInRoot()
        val wholeBounds = composeTestRule.onNodeWithTag("splash_icon_whole").getUnclippedBoundsInRoot()
        val labelBounds = composeTestRule.onNodeWithTag("splash_brand_label").getUnclippedBoundsInRoot()

        val rootCenterX = (rootBounds.left.value + rootBounds.right.value) / 2f
        val rootCenterY = (rootBounds.top.value + rootBounds.bottom.value) / 2f
        val iconCenterX = (wholeBounds.left.value + wholeBounds.right.value) / 2f
        val iconCenterY = (wholeBounds.top.value + wholeBounds.bottom.value) / 2f

        assertEquals(rootCenterX, iconCenterX, 2f)
        assertEquals(rootCenterY, iconCenterY, 2f)
        assertTrue(
            "neverleftdevs should sit directly below the centered icon",
            labelBounds.top.value > wholeBounds.bottom.value
        )

        // Advance into Phase 2 (horizontal split in progress)
        composeTestRule.mainClock.advanceTimeBy(260L)

        composeTestRule.onNodeWithTag("splash_icon_whole").assertDoesNotExist()
        val topHalfBounds = composeTestRule.onNodeWithTag("splash_icon_top_half").getUnclippedBoundsInRoot()
        val bottomHalfBounds = composeTestRule.onNodeWithTag("splash_icon_bottom_half").getUnclippedBoundsInRoot()

        assertEquals(wholeBounds.left.value, topHalfBounds.left.value, 1f)
        assertEquals(wholeBounds.right.value, topHalfBounds.right.value, 1f)
        assertEquals(wholeBounds.left.value, bottomHalfBounds.left.value, 1f)
        assertEquals(wholeBounds.right.value, bottomHalfBounds.right.value, 1f)

        assertTrue(
            "Upper half should move upward from initial top (${topHalfBounds.top} < ${wholeBounds.top})",
            topHalfBounds.top.value < wholeBounds.top.value - 8f
        )
        assertTrue(
            "Lower half should move downward from initial bottom (${bottomHalfBounds.bottom} > ${wholeBounds.bottom})",
            bottomHalfBounds.bottom.value > wholeBounds.bottom.value + 8f
        )

        // Advance past Phase 3 completion -> Overview screen is revealed and overlay unmounts
        composeTestRule.mainClock.advanceTimeBy(600L)
        composeTestRule.waitForIdle()

        assertEquals(1, finishedCalls)
        assertFalse(showSplash)
        composeTestRule.onNodeWithTag("splash_overlay").assertDoesNotExist()
        composeTestRule.onNodeWithTag("overview_screen_list").assertIsDisplayed()
        composeTestRule.onNodeWithTag("overview_hero_card").assertIsDisplayed()
        composeTestRule.onAllNodesWithText("Pixel 9 Pro").onFirst().assertIsDisplayed()
    }

    @Test
    fun `dark theme compact and tablet sizes keep icon centered and complete cleanly`() {
        var tabletFinished = false
        composeTestRule.mainClock.autoAdvance = false

        composeTestRule.setContent {
            DeviceInfoTheme(themeMode = ThemeMode.DARK, dynamicColor = false) {
                Box(modifier = Modifier.size(width = 900.dp, height = 650.dp)) {
                    Text("Overview Ready")
                    DeviceInfoSplitSplashOverlay(
                        isAppReady = true,
                        onSplashFinished = { tabletFinished = true }
                    )
                }
            }
        }

        composeTestRule.mainClock.advanceTimeBy(280L)
        val rootBounds = composeTestRule.onNodeWithTag("splash_overlay").getUnclippedBoundsInRoot()
        val iconBounds = composeTestRule.onNodeWithTag("splash_icon_whole").getUnclippedBoundsInRoot()
        assertEquals(
            (rootBounds.left.value + rootBounds.right.value) / 2f,
            (iconBounds.left.value + iconBounds.right.value) / 2f,
            2f
        )
        assertEquals(
            (rootBounds.top.value + rootBounds.bottom.value) / 2f,
            (iconBounds.top.value + iconBounds.bottom.value) / 2f,
            2f
        )

        composeTestRule.mainClock.advanceTimeBy(800L)
        assertTrue(tabletFinished)
    }

    @Test
    fun `reduced motion skips spatial split and finishes rapidly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val originalScale = Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1.0f
        )
        var finished = false

        try {
            Settings.Global.putFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
            composeTestRule.mainClock.autoAdvance = false

            composeTestRule.setContent {
                DeviceInfoTheme(themeMode = ThemeMode.DARK, dynamicColor = false) {
                    DeviceInfoSplitSplashOverlay(
                        isAppReady = true,
                        onSplashFinished = { finished = true }
                    )
                }
            }

            composeTestRule.mainClock.advanceTimeBy(260L)
            composeTestRule.onNodeWithTag("splash_icon_top_half").assertDoesNotExist()
            assertTrue(finished)
        } finally {
            Settings.Global.putFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, originalScale)
        }
    }

    private fun sampleOverviewSnapshot(): DeviceDiagnosticsSnapshot {
        val root = RootStatusInfo(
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
            rootAccessVerified = false,
            testKeysDetected = false,
            busyBoxFound = false,
            checkNotes = emptyList()
        )
        val shizuku = ShizukuStatusInfo(
            state = ShizukuConnectionState.NOT_RUNNING,
            headline = "Not Running",
            explanation = "Stopped.",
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
        )
        val adb = AdbInfo(
            usbDebuggingEnabled = false,
            developerOptionsEnabled = false,
            authorizationState = AdbAuthorizationState.DISABLED,
            statusHeadline = "Disabled",
            statusTone = StatusTone.NEUTRAL,
            statusExplanation = "Disabled.",
            usbConnectionSummary = "Not connected",
            adbProperties = emptyList(),
            restrictionNotes = emptyList()
        )
        return DeviceDiagnosticsSnapshot(
            overview = OverviewInfo(
                manufacturer = "Google",
                model = "Pixel 9 Pro",
                deviceName = "Pixel 9 Pro",
                marketCodename = "caiman",
                androidVersion = "16",
                apiLevel = 36,
                securityPatchLevel = "2026-04-05",
                cpuArchitecture = "arm64-v8a",
                totalRamBytes = 16_000_000_000L,
                usedRamBytes = 6_400_000_000L,
                ramUsagePercent = 40,
                internalStorageTotalBytes = 256_000_000_000L,
                internalStorageUsedBytes = 64_000_000_000L,
                internalStoragePercent = 25,
                batteryPercent = 85,
                isCharging = false,
                screenResolution = "1280 × 2856",
                refreshRateHz = 120f,
                rootSummary = "Not Available",
                rootTone = StatusTone.CRITICAL,
                shizukuSummary = "Not Running",
                shizukuTone = StatusTone.NEUTRAL
            ),
            hardware = HardwareInfo(
                cpu = CpuInfo("arm64-v8a", listOf("arm64-v8a"), 8, "tensor", "Tensor G4", "Google", "G4", emptyList(), false, null),
                gpu = GpuInfo("Mali-G715", "ARM", "3.2", "3.20", 16384, true, "1.3", emptyList()),
                ram = RamInfo(16_000_000_000L, 9_600_000_000L, 6_400_000_000L, 40, false, 500_000_000L),
                display = DisplayInfo("1280 × 2856", 1280, 2856, 480, "xxhdpi", 120f, listOf(60f, 120f), 480f, 480f, 6.3, emptyList(), true, true, true),
                sensors = emptyList()
            ),
            system = SystemInfo("16", 36, "BP2A", "fingerprint", "6.1.0", "2026-04-05", "locked", "arm64-v8a", "Google", "Pixel 9 Pro", "caiman", listOf("arm64-v8a"), null, emptyList()),
            access = AccessInfo(root, shizuku, adb),
            battery = BatteryInfo(85, "Discharging", false, "Battery", 30.0f, 4100, "Li-ion", "Good", 4700.0, null, null, null, null),
            storage = StorageInfo(256_000_000_000L, 64_000_000_000L, 192_000_000_000L, 25, emptyList(), null),
            connectivity = ConnectivityInfo(true, "Connected", "Wi-Fi", true, true, 866, 5180, -52, "Wi-Fi 6", "192.168.1.20", null, false, false, null, null, null, null, null, emptyList()),
            lastUpdatedMillis = 1_700_000_000_000L
        )
    }
}
