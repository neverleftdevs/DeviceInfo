package com.example

import android.content.Context
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.data.adb.AdbInfoCollector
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
import com.example.data.storage.StorageInfoCollector
import com.example.data.system.SystemInfoCollector
import com.example.model.AppSettings
import com.example.model.DiagnosticsUiState
import com.example.navigation.DeviceInfoApp
import com.example.navigation.DeviceInfoRoutes
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.DeviceInfoTheme
import com.example.viewmodel.DeviceInfoViewModel
import com.example.viewmodel.SettingsViewModel
import com.example.viewmodel.UpdateViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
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
class FloatingNavBarSettingTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun createSettingsViewModel(context: Context): Pair<SettingsRepository, SettingsViewModel> {
        val repo = SettingsRepository(context)
        runBlocking(Dispatchers.IO) { repo.setFloatingNavBar(true) }
        return repo to SettingsViewModel(repo)
    }

    @Test
    fun `floatingNavBar defaults to true and SettingsScreen switch toggles and persists it`() {
        assertTrue(AppSettings().floatingNavBar)

        val context = ApplicationProvider.getApplicationContext<Context>()
        val (repo, settingsViewModel) = createSettingsViewModel(context)

        try {
            composeTestRule.setContent {
                val settings by settingsViewModel.settings.collectAsState()
                DeviceInfoTheme {
                    SettingsScreen(
                        settings = settings,
                        hasUpdateBadge = false,
                        onSelectTheme = { settingsViewModel.setThemeMode(it) },
                        onToggleDynamicColor = { settingsViewModel.setDynamicColor(it) },
                        onToggleFloatingNavBar = { settingsViewModel.setFloatingNavBar(it) },
                        onToggleAutoCheckUpdates = { settingsViewModel.setAutoCheckUpdates(it) },
                        onRefreshAll = {},
                        onOpenUpdates = {},
                        onOpenAbout = {},
                        onBack = {}
                    )
                }
            }

            composeTestRule.waitUntil(timeoutMillis = 5_000) {
                composeTestRule.waitForIdle()
                settingsViewModel.hasLoadedSettings.value
            }

            composeTestRule.onNodeWithTag("settings_screen_list")
                .performScrollToNode(hasTestTag("floating_nav_bar_switch"))
            composeTestRule.onNodeWithTag("floating_nav_bar_switch")
                .assertIsDisplayed()
                .assertIsOn()
                .performClick()

            composeTestRule.waitUntil(timeoutMillis = 5_000) {
                composeTestRule.waitForIdle()
                !settingsViewModel.settings.value.floatingNavBar &&
                    runBlocking(Dispatchers.IO) { !repo.settingsFlow.first().floatingNavBar }
            }
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("floating_nav_bar_switch").assertIsOff()

            val persisted = runBlocking(Dispatchers.IO) { repo.settingsFlow.first() }
            assertFalse(persisted.floatingNavBar)
        } finally {
            runBlocking(Dispatchers.IO) { repo.setFloatingNavBar(true) }
        }
    }

    @Test
    fun `bottom navigation bar is floating by default and full-width docked when disabled`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val (repo, settingsViewModel) = createSettingsViewModel(context)
        val deviceInfoRepo = DeviceInfoRepository(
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
        val deviceInfoViewModel = DeviceInfoViewModel(deviceInfoRepo)
        val updateViewModel = UpdateViewModel(UpdateRepository(context))

        try {
            composeTestRule.setContent {
                DeviceInfoTheme {
                    DeviceInfoApp(
                        widthSizeClass = WindowWidthSizeClass.Compact,
                        deviceInfoViewModel = deviceInfoViewModel,
                        settingsViewModel = settingsViewModel,
                        updateViewModel = updateViewModel
                    )
                }
            }

            composeTestRule.waitUntil(timeoutMillis = 5_000) {
                composeTestRule.waitForIdle()
                deviceInfoViewModel.uiState.value is DiagnosticsUiState.Ready &&
                    settingsViewModel.hasLoadedSettings.value
            }
            composeTestRule.waitForIdle()

            val rootWidth = composeTestRule.onRoot().getUnclippedBoundsInRoot().right
            val floatingBounds = composeTestRule.onNodeWithTag("main_bottom_navigation_bar")
                .assertIsDisplayed()
                .getUnclippedBoundsInRoot()

            assertTrue(
                "Expected floating bottom nav bar to have horizontal margins, got left=${floatingBounds.left}",
                floatingBounds.left > 8.dp
            )
            assertTrue(
                "Expected floating bottom nav bar right (${floatingBounds.right}) < rootWidth ($rootWidth)",
                floatingBounds.right < rootWidth - 8.dp
            )

            settingsViewModel.setFloatingNavBar(false)
            composeTestRule.waitUntil(timeoutMillis = 5_000) {
                composeTestRule.waitForIdle()
                !settingsViewModel.settings.value.floatingNavBar
            }
            composeTestRule.waitForIdle()

            val dockedBounds = composeTestRule.onNodeWithTag("main_bottom_navigation_bar")
                .assertIsDisplayed()
                .getUnclippedBoundsInRoot()

            assertEquals(0f, dockedBounds.left.value, 0.5f)
            assertEquals(rootWidth.value, dockedBounds.right.value, 0.5f)
        } finally {
            runBlocking(Dispatchers.IO) { repo.setFloatingNavBar(true) }
        }
    }

    @Test
    fun `horizontal swipe across bottom navigation bar switches tabs in floating and docked modes`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val (repo, settingsViewModel) = createSettingsViewModel(context)
        val deviceInfoRepo = DeviceInfoRepository(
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
        val deviceInfoViewModel = DeviceInfoViewModel(deviceInfoRepo)
        val updateViewModel = UpdateViewModel(UpdateRepository(context))

        try {
            composeTestRule.setContent {
                DeviceInfoTheme {
                    DeviceInfoApp(
                        widthSizeClass = WindowWidthSizeClass.Compact,
                        deviceInfoViewModel = deviceInfoViewModel,
                        settingsViewModel = settingsViewModel,
                        updateViewModel = updateViewModel
                    )
                }
            }

            composeTestRule.waitUntil(timeoutMillis = 5_000) {
                composeTestRule.waitForIdle()
                deviceInfoViewModel.uiState.value is DiagnosticsUiState.Ready &&
                    settingsViewModel.hasLoadedSettings.value
            }
            composeTestRule.waitForIdle()

            // Floating mode: swipe from Overview (slot 0) to System (slot 2)
            composeTestRule.onNodeWithTag("nav_tab_${DeviceInfoRoutes.OVERVIEW}").assertIsSelected()
            composeTestRule.onNodeWithTag("main_bottom_navigation_bar").performTouchInput {
                val startX = width * 0.1f
                val endX = width * 0.5f
                swipeRight(startX = startX, endX = endX, durationMillis = 220)
            }
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("nav_tab_${DeviceInfoRoutes.SYSTEM}").assertIsSelected()
            composeTestRule.onNodeWithTag("system_screen_list").assertIsDisplayed()

            // Switch to docked ("as it is") mode and swipe from System (slot 2) back to Hardware (slot 1)
            settingsViewModel.setFloatingNavBar(false)
            composeTestRule.waitUntil(timeoutMillis = 5_000) {
                composeTestRule.waitForIdle()
                !settingsViewModel.settings.value.floatingNavBar
            }
            composeTestRule.waitForIdle()

            composeTestRule.onNodeWithTag("main_bottom_navigation_bar").performTouchInput {
                val startX = width * 0.5f
                val endX = width * 0.3f
                swipeLeft(startX = startX, endX = endX, durationMillis = 220)
            }
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("nav_tab_${DeviceInfoRoutes.HARDWARE}").assertIsSelected()
            composeTestRule.onNodeWithTag("hardware_screen_list").assertIsDisplayed()
        } finally {
            runBlocking(Dispatchers.IO) { repo.setFloatingNavBar(true) }
        }
    }
}
