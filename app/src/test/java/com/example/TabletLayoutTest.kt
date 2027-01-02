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

        val navbarBounds = composeTestRule.onNodeWithTag("beszel_navbar")
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()
        val contentBounds = composeTestRule.onNodeWithTag("main_content_pane")
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()

        val contentWidth = contentBounds.right - contentBounds.left
        assertTrue("Beszel navbar should span content width, was ${navbarBounds.right - navbarBounds.left}", navbarBounds.right - navbarBounds.left >= 900.dp)
        assertTrue("Content pane should occupy full width, was $contentWidth", contentWidth >= 900.dp)
        composeTestRule.onNodeWithTag("beszel_home_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("beszel_system_table_row").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("beszel_system_screen").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w800dp-h1280dp")
    fun `medium portrait tablet shows compact left navigation rail beside visible content pane`() {
        renderApp(WindowWidthSizeClass.Medium)

        composeTestRule.onNodeWithTag("beszel_navbar").assertIsDisplayed()
        val contentBounds = composeTestRule.onNodeWithTag("main_content_pane")
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()
        val contentWidth = contentBounds.right - contentBounds.left
        assertTrue("Content pane should occupy full width on portrait tablet, was $contentWidth", contentWidth >= 600.dp)
        composeTestRule.onNodeWithTag("beszel_home_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("beszel_system_table_row").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("beszel_system_screen").assertIsDisplayed()
    }
}
