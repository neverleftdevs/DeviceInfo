package com.example

import android.content.Context
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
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
import com.example.model.DiagnosticsUiState
import com.example.navigation.DeviceInfoApp
import com.example.navigation.DeviceInfoRoutes
import com.example.ui.theme.DeviceInfoTheme
import com.example.viewmodel.DeviceInfoViewModel
import com.example.viewmodel.SettingsViewModel
import com.example.viewmodel.UpdateViewModel
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w1280dp-h800dp")
class TabletLayoutTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun renderApp(widthSizeClass: WindowWidthSizeClass) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = DeviceInfoRepository(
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
        val deviceInfoViewModel = DeviceInfoViewModel(repo)
        val settingsViewModel = SettingsViewModel(SettingsRepository(context))
        val updateViewModel = UpdateViewModel(UpdateRepository(context))

        composeTestRule.setContent {
            DeviceInfoTheme {
                DeviceInfoApp(
                    widthSizeClass = widthSizeClass,
                    deviceInfoViewModel = deviceInfoViewModel,
                    settingsViewModel = settingsViewModel,
                    updateViewModel = updateViewModel
                )
            }
        }
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            deviceInfoViewModel.uiState.value is DiagnosticsUiState.Ready
        }
        composeTestRule.waitForIdle()
    }

    @Test
    fun `expanded tablet shows compact left navigation rail beside full content pane`() {
        renderApp(WindowWidthSizeClass.Expanded)

        val railBounds = composeTestRule.onNodeWithTag("main_navigation_rail")
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()
        val contentBounds = composeTestRule.onNodeWithTag("main_content_pane")
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()

        val railWidth = railBounds.right - railBounds.left
        val contentWidth = contentBounds.right - contentBounds.left

        assertTrue("Rail should stay on the left edge, was left=${railBounds.left}", railBounds.left <= 8.dp)
        assertTrue("Rail should stay compact, was $railWidth", railWidth <= 120.dp)
        assertTrue("Content pane should sit to the right of the rail", contentBounds.left >= railBounds.right - 2.dp)
        assertTrue("Content pane should occupy remaining width, was $contentWidth", contentWidth >= 900.dp)

        composeTestRule.onNodeWithTag("rail_tab_${DeviceInfoRoutes.BATTERY_STORAGE}").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("main_content_pane").assertIsDisplayed()
        composeTestRule.onNodeWithTag("battery_storage_screen_list").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w800dp-h1280dp")
    fun `medium portrait tablet shows compact left navigation rail beside visible content pane`() {
        renderApp(WindowWidthSizeClass.Medium)

        val railBounds = composeTestRule.onNodeWithTag("main_navigation_rail")
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()
        val contentBounds = composeTestRule.onNodeWithTag("main_content_pane")
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()

        val railWidth = railBounds.right - railBounds.left
        val contentWidth = contentBounds.right - contentBounds.left

        assertTrue("Rail should stay compact on portrait tablet, was $railWidth", railWidth <= 120.dp)
        assertTrue("Content pane should sit to the right of the rail", contentBounds.left >= railBounds.right - 2.dp)
        assertTrue("Content pane should occupy remaining width on portrait tablet, was $contentWidth", contentWidth >= 600.dp)

        composeTestRule.onNodeWithTag("rail_tab_${DeviceInfoRoutes.BATTERY_STORAGE}").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("battery_storage_screen_list").assertIsDisplayed()
    }
}
