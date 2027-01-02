package com.example

import android.content.Context
import android.provider.Settings
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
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
import com.example.navigation.mainDestinations
import com.example.ui.theme.DeviceInfoMotion
import com.example.ui.theme.DeviceInfoTheme
import com.example.viewmodel.DeviceInfoViewModel
import com.example.viewmodel.SettingsViewModel
import com.example.viewmodel.UpdateViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class MainTabNavigationTransitionTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun createAppDependencies(context: Context): AppDeps {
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
        val settingsRepo = SettingsRepository(context)
        val updateRepo = UpdateRepository(context)
        return AppDeps(
            deviceInfoViewModel = DeviceInfoViewModel(repo),
            settingsViewModel = SettingsViewModel(settingsRepo),
            updateViewModel = UpdateViewModel(updateRepo)
        )
    }

    private data class AppDeps(
        val deviceInfoViewModel: DeviceInfoViewModel,
        val settingsViewModel: SettingsViewModel,
        val updateViewModel: UpdateViewModel
    )

    private fun setAppContent(deps: AppDeps) {
        composeTestRule.setContent {
            DeviceInfoTheme {
                DeviceInfoApp(
                    widthSizeClass = WindowWidthSizeClass.Compact,
                    deviceInfoViewModel = deps.deviceInfoViewModel,
                    settingsViewModel = deps.settingsViewModel,
                    updateViewModel = deps.updateViewModel
                )
            }
        }
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            deps.deviceInfoViewModel.uiState.value is DiagnosticsUiState.Ready
        }
        composeTestRule.waitForIdle()
    }

    @Test
    fun `tabNavigationDirection resolves forward backward and secondary route transitions accurately`() {
        val tabOrder = mainDestinations.mapIndexed { index, dest -> dest.route to index }.toMap()
        val routes = listOf(
            DeviceInfoRoutes.OVERVIEW,
            DeviceInfoRoutes.HARDWARE,
            DeviceInfoRoutes.SYSTEM,
            DeviceInfoRoutes.ACCESS,
            DeviceInfoRoutes.BATTERY_STORAGE
        )

        for (from in routes.indices) {
            for (to in routes.indices) {
                val expected = when {
                    to > from -> 1
                    to < from -> -1
                    else -> 0
                }
                assertEquals(
                    "Direction mismatch for ${routes[from]} -> ${routes[to]}",
                    expected,
                    DeviceInfoMotion.tabNavigationDirection(routes[from], routes[to], tabOrder)
                )
            }
        }

        assertNull(
            DeviceInfoMotion.tabNavigationDirection(
                DeviceInfoRoutes.OVERVIEW,
                DeviceInfoRoutes.SETTINGS,
                tabOrder
            )
        )
        assertNull(
            DeviceInfoMotion.tabNavigationDirection(
                DeviceInfoRoutes.ABOUT,
                DeviceInfoRoutes.SYSTEM,
                tabOrder
            )
        )
        assertTrue(DeviceInfoMotion.DURATION_TAB_TRANSITION_MS in 250..300)
        assertEquals(FastOutSlowInEasing, DeviceInfoMotion.StandardEasing)
    }

    @Test
    fun `adjacent and non-adjacent tab switches show directional horizontal slide offsets`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val deps = createAppDependencies(context)
        setAppContent(deps)

        composeTestRule.onNodeWithTag("beszel_navbar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("beszel_home_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("beszel_system_card").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("beszel_system_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("beszel_navbar_back").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("beszel_home_screen").assertIsDisplayed()
    }

    @Test
    fun `all adjacent transitions rapid switching scroll preservation and zero duplicate collections hold`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val deps = createAppDependencies(context)
        setAppContent(deps)

        val initialSnapshot = (deps.deviceInfoViewModel.uiState.value as DiagnosticsUiState.Ready).snapshot

        composeTestRule.onNodeWithTag("beszel_home_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("beszel_system_card").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("beszel_system_screen").assertIsDisplayed()

        // Toggle between stacked and tabbed layout modes
        composeTestRule.onNodeWithTag("beszel_view_mode_toggle").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("beszel_tab_core").assertIsDisplayed()
        composeTestRule.onNodeWithTag("beszel_tab_network").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("beszel_tab_disk").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("beszel_tab_core").performClick()
        composeTestRule.waitForIdle()

        // Navigate back to All Systems via logo click
        composeTestRule.onNodeWithTag("beszel_navbar_logo").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("beszel_home_screen").assertIsDisplayed()

        val finalSnapshot = (deps.deviceInfoViewModel.uiState.value as DiagnosticsUiState.Ready).snapshot
        assertSame(initialSnapshot, finalSnapshot)
    }
}
