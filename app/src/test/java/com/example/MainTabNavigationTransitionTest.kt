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
import com.example.data.system.IntegrityCollector
import com.example.data.system.PlayIntegrityDataSource
import com.example.data.system.SystemInfoCollector
import com.example.model.DiagnosticsUiState
import com.example.navigation.DeviceInfoApp
import com.example.navigation.DeviceInfoRoutes
import com.example.navigation.mainDestinations
import com.example.ui.theme.DeviceInfoMotion
import com.example.ui.theme.DeviceInfoTheme
import com.example.viewmodel.DeviceInfoViewModel
import com.example.viewmodel.IntegrityViewModel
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
            connectivityCollector = ConnectivityInfoCollector(context),
            integrityCollector = IntegrityCollector(
                context = context,
                playIntegrityDataSource = PlayIntegrityDataSource(context)
            )
        )
        val settingsRepo = SettingsRepository(context)
        val updateRepo = UpdateRepository(context)
        return AppDeps(
            deviceInfoViewModel = DeviceInfoViewModel(repo),
            integrityViewModel = IntegrityViewModel(repo, autoRunOnInit = false),
            settingsViewModel = SettingsViewModel(settingsRepo),
            updateViewModel = UpdateViewModel(updateRepo)
        )
    }

    private data class AppDeps(
        val deviceInfoViewModel: DeviceInfoViewModel,
        val integrityViewModel: IntegrityViewModel,
        val settingsViewModel: SettingsViewModel,
        val updateViewModel: UpdateViewModel
    )

    private fun setAppContent(deps: AppDeps) {
        composeTestRule.setContent {
            DeviceInfoTheme {
                DeviceInfoApp(
                    widthSizeClass = WindowWidthSizeClass.Compact,
                    deviceInfoViewModel = deps.deviceInfoViewModel,
                    integrityViewModel = deps.integrityViewModel,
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
                DeviceInfoRoutes.INTEGRITY,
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
        val originalScale = Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1.0f
        )
        Settings.Global.putFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1.0f)

        try {
            val deps = createAppDependencies(context)
            setAppContent(deps)

            composeTestRule.mainClock.autoAdvance = false

            // Forward adjacent: Overview (0) -> Hardware (1)
            composeTestRule.onNodeWithTag("nav_tab_${DeviceInfoRoutes.HARDWARE}").performClick()
            composeTestRule.mainClock.advanceTimeByFrame()
            composeTestRule.mainClock.advanceTimeBy(120L)

            val overviewExitX = composeTestRule.onNodeWithTag("overview_screen_list")
                .fetchSemanticsNode().positionInRoot.x
            val hardwareEnterX = composeTestRule.onNodeWithTag("hardware_screen_list")
                .fetchSemanticsNode().positionInRoot.x

            assertTrue("Expected outgoing Overview to slide left, was $overviewExitX", overviewExitX < -10f)
            assertTrue("Expected incoming Hardware to slide in from right, was $hardwareEnterX", hardwareEnterX > 10f)

            composeTestRule.mainClock.advanceTimeBy(300L)
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("hardware_screen_list").assertIsDisplayed()

            // Forward non-adjacent: Hardware (1) -> Battery & Storage (4)
            composeTestRule.onNodeWithTag("nav_tab_${DeviceInfoRoutes.BATTERY_STORAGE}").performClick()
            composeTestRule.mainClock.advanceTimeByFrame()
            composeTestRule.mainClock.advanceTimeBy(120L)

            val hardwareExitX = composeTestRule.onNodeWithTag("hardware_screen_list")
                .fetchSemanticsNode().positionInRoot.x
            val batteryEnterX = composeTestRule.onNodeWithTag("battery_storage_screen_list")
                .fetchSemanticsNode().positionInRoot.x

            assertTrue("Expected outgoing Hardware to slide left, was $hardwareExitX", hardwareExitX < -10f)
            assertTrue("Expected incoming Battery & Storage to slide in from right, was $batteryEnterX", batteryEnterX > 10f)

            composeTestRule.mainClock.advanceTimeBy(300L)
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("battery_storage_screen_list").assertIsDisplayed()

            // Backward non-adjacent: Battery & Storage (4) -> Overview (0)
            composeTestRule.onNodeWithTag("nav_tab_${DeviceInfoRoutes.OVERVIEW}").performClick()
            composeTestRule.mainClock.advanceTimeByFrame()
            composeTestRule.mainClock.advanceTimeBy(120L)

            val batteryExitX = composeTestRule.onNodeWithTag("battery_storage_screen_list")
                .fetchSemanticsNode().positionInRoot.x
            val overviewEnterX = composeTestRule.onNodeWithTag("overview_screen_list")
                .fetchSemanticsNode().positionInRoot.x

            assertTrue("Expected outgoing Battery & Storage to slide right, was $batteryExitX", batteryExitX > 10f)
            assertTrue("Expected incoming Overview to slide in from left, was $overviewEnterX", overviewEnterX < -10f)

            composeTestRule.mainClock.advanceTimeBy(300L)
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("overview_screen_list").assertIsDisplayed()
        } finally {
            Settings.Global.putFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, originalScale)
        }
    }

    @Test
    fun `all adjacent transitions rapid switching scroll preservation and zero duplicate collections hold`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val deps = createAppDependencies(context)
        setAppContent(deps)

        val initialSnapshot = (deps.deviceInfoViewModel.uiState.value as DiagnosticsUiState.Ready).snapshot

        // Scroll Overview down before leaving it
        composeTestRule.onNodeWithTag("overview_screen_list")
            .performScrollToNode(hasTestTag("overview_export_pdf_card"))
        composeTestRule.onNodeWithTag("overview_export_pdf_card").assertIsDisplayed()

        // Walk forward across every adjacent tab: 0 -> 1 -> 2 -> 3 -> 4
        composeTestRule.onNodeWithTag("nav_tab_${DeviceInfoRoutes.HARDWARE}").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("nav_tab_${DeviceInfoRoutes.HARDWARE}").assertIsSelected()
        composeTestRule.onNodeWithTag("hardware_screen_list").assertIsDisplayed()

        // Scroll Hardware down to Display card before moving on
        composeTestRule.onNodeWithTag("hardware_screen_list")
            .performScrollToNode(hasTestTag("hardware_display_card"))
        composeTestRule.onNodeWithTag("hardware_display_card").assertIsDisplayed()

        composeTestRule.onNodeWithTag("nav_tab_${DeviceInfoRoutes.SYSTEM}").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("nav_tab_${DeviceInfoRoutes.SYSTEM}").assertIsSelected()
        composeTestRule.onNodeWithTag("system_screen_list").assertIsDisplayed()

        composeTestRule.onNodeWithTag("nav_tab_${DeviceInfoRoutes.ACCESS}").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("nav_tab_${DeviceInfoRoutes.ACCESS}").assertIsSelected()
        composeTestRule.onNodeWithTag("access_screen_list").assertIsDisplayed()

        composeTestRule.onNodeWithTag("nav_tab_${DeviceInfoRoutes.BATTERY_STORAGE}").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("nav_tab_${DeviceInfoRoutes.BATTERY_STORAGE}").assertIsSelected()
        composeTestRule.onNodeWithTag("battery_storage_screen_list").assertIsDisplayed()

        // Walk backward across adjacent tabs & verify preserved scroll positions on Hardware and Overview
        composeTestRule.onNodeWithTag("nav_tab_${DeviceInfoRoutes.ACCESS}").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("access_screen_list").assertIsDisplayed()

        composeTestRule.onNodeWithTag("nav_tab_${DeviceInfoRoutes.SYSTEM}").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("system_screen_list").assertIsDisplayed()

        composeTestRule.onNodeWithTag("nav_tab_${DeviceInfoRoutes.HARDWARE}").performClick()
        composeTestRule.waitForIdle()
        // Scroll position on Hardware should still reveal hardware_display_card without scrolling again
        composeTestRule.onNodeWithTag("hardware_display_card").assertIsDisplayed()

        composeTestRule.onNodeWithTag("nav_tab_${DeviceInfoRoutes.OVERVIEW}").performClick()
        composeTestRule.waitForIdle()
        // Scroll position on Overview should still reveal overview_export_pdf_card without scrolling again
        composeTestRule.onNodeWithTag("overview_export_pdf_card").assertIsDisplayed()

        // Rapid repeated tab switching without waiting between animations
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.onNodeWithTag("nav_tab_${DeviceInfoRoutes.HARDWARE}").performClick()
        composeTestRule.mainClock.advanceTimeBy(50L)
        composeTestRule.onNodeWithTag("nav_tab_${DeviceInfoRoutes.BATTERY_STORAGE}").performClick()
        composeTestRule.mainClock.advanceTimeBy(50L)
        composeTestRule.onNodeWithTag("nav_tab_${DeviceInfoRoutes.SYSTEM}").performClick()
        composeTestRule.mainClock.advanceTimeBy(50L)
        composeTestRule.onNodeWithTag("nav_tab_${DeviceInfoRoutes.ACCESS}").performClick()
        composeTestRule.mainClock.advanceTimeBy(50L)
        composeTestRule.onNodeWithTag("nav_tab_${DeviceInfoRoutes.OVERVIEW}").performClick()
        composeTestRule.mainClock.advanceTimeBy(400L)
        composeTestRule.mainClock.autoAdvance = true
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("nav_tab_${DeviceInfoRoutes.OVERVIEW}").assertIsSelected()
        composeTestRule.onNodeWithTag("overview_screen_list").assertIsDisplayed()

        // Tapping the already-active tab is a safe no-op
        composeTestRule.onNodeWithTag("nav_tab_${DeviceInfoRoutes.OVERVIEW}").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("nav_tab_${DeviceInfoRoutes.OVERVIEW}").assertIsSelected()

        // Verify zero redundant collections / ViewModel state replacements happened across all switches
        val finalSnapshot = (deps.deviceInfoViewModel.uiState.value as DiagnosticsUiState.Ready).snapshot
        assertSame(initialSnapshot, finalSnapshot)
    }
}
