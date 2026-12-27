package com.example

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.data.repository.SettingsRepository
import com.example.model.AppSettings
import com.example.model.RootDetectionState
import com.example.model.RootStatusInfo
import com.example.model.ShizukuConnectionState
import com.example.model.ShizukuStatusInfo
import com.example.model.ThemeMode
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.WelcomePermissionsState
import com.example.ui.screens.WelcomeScreen
import com.example.ui.theme.DeviceInfoTheme
import com.example.viewmodel.SettingsViewModel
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
class WelcomeScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun appContext(): Application = ApplicationProvider.getApplicationContext()

    private fun sampleShizuku(
        state: ShizukuConnectionState,
        implementationName: String = "Shizuku"
    ) = ShizukuStatusInfo(
        state = state,
        headline = state.name,
        explanation = "Test explanation",
        isInstalled = state != ShizukuConnectionState.NOT_INSTALLED,
        installedVersion = "13.5",
        implementationName = implementationName,
        managerPackageName = if (state != ShizukuConnectionState.NOT_INSTALLED) "moe.shizuku.privileged.api" else null,
        isServiceRunning = state == ShizukuConnectionState.CONNECTED || state == ShizukuConnectionState.PERMISSION_REQUIRED,
        apiVersion = 13,
        serverUid = 2000,
        permissionGranted = state == ShizukuConnectionState.CONNECTED,
        binderAccessible = state == ShizukuConnectionState.CONNECTED || state == ShizukuConnectionState.PERMISSION_REQUIRED,
        isPreV11 = false,
        shouldShowRationale = false,
        lastPermissionDenied = false
    )

    private fun sampleRoot(
        verified: Boolean? = null,
        manager: String = "Magisk"
    ) = RootStatusInfo(
        state = when {
            verified == true -> RootDetectionState.ROOT_ACCESS_AVAILABLE
            manager != "Not Detected" -> RootDetectionState.ROOT_DETECTED_NO_ACCESS
            else -> RootDetectionState.NOT_DETECTED
        },
        headline = if (verified == true) "Root Granted" else "Detected",
        explanation = "Test root explanation",
        suBinaryFound = manager != "Not Detected",
        suBinaryPaths = if (manager != "Not Detected") listOf("/system/bin/su") else emptyList(),
        magiskInstalled = manager == "Magisk",
        kernelSuInstalled = manager == "KernelSU",
        aPatchInstalled = manager == "APatch",
        detectedRootManager = manager,
        installedManagers = emptyList(),
        rootAccessVerified = verified,
        testKeysDetected = false,
        busyBoxFound = false,
        checkNotes = emptyList()
    )

    @Test
    fun `welcome screen navigates across all 4 pages supports permissions and theme selection`() {
        var selectedTheme by mutableStateOf(ThemeMode.SYSTEM)
        var dynamicColor by mutableStateOf(true)
        var finishedCount = 0
        var shizukuRequested = 0
        var rootVerified = 0
        var notificationsRequested = 0
        var installRequested = 0

        val permissionsState = WelcomePermissionsState(
            shizuku = sampleShizuku(ShizukuConnectionState.PERMISSION_REQUIRED),
            root = sampleRoot(verified = null, manager = "Magisk"),
            isVerifyingRoot = false,
            hasNotificationPermission = false,
            canInstallPackages = false
        )

        composeTestRule.setContent {
            DeviceInfoTheme(themeMode = selectedTheme, dynamicColor = dynamicColor) {
                WelcomeScreen(
                    themeMode = selectedTheme,
                    dynamicColor = dynamicColor,
                    onSelectTheme = { selectedTheme = it },
                    onToggleDynamicColor = { dynamicColor = it },
                    onFinish = { finishedCount++ },
                    versionName = "1.2.1",
                    permissionsState = permissionsState,
                    onRequestShizukuPermission = { shizukuRequested++ },
                    onVerifyRootAccess = { rootVerified++ },
                    onRequestNotificationPermission = { notificationsRequested++ },
                    onRequestInstallPermission = { installRequested++ }
                )
            }
        }
        composeTestRule.waitForIdle()

        // Page 0: Diagnostics
        composeTestRule.onNodeWithTag("welcome_screen").assertIsDisplayed()
        composeTestRule.onNodeWithText("v1.2.1").assertIsDisplayed()
        composeTestRule.onNodeWithText("Every detail under the hood").assertIsDisplayed()
        composeTestRule.onNodeWithTag("welcome_skip_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("welcome_next_button").performClick()
        composeTestRule.waitForIdle()

        // Page 1: Power Tools
        composeTestRule.onNodeWithText("Built for deeper inspection").assertIsDisplayed()
        composeTestRule.onNodeWithTag("welcome_back_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("welcome_next_button").performClick()
        composeTestRule.waitForIdle()

        // Page 2: ATLAS AI Highlight
        composeTestRule.onNodeWithText("Meet ATLAS AI").assertIsDisplayed()
        composeTestRule.onNodeWithTag("welcome_next_button").performClick()
        composeTestRule.waitForIdle()

        // Page 3: Permissions & Elevated Access
        composeTestRule.onNodeWithTag("welcome_permissions_page").assertIsDisplayed()
        composeTestRule.onNodeWithText("Optional access, explained").assertIsDisplayed()
        composeTestRule.onNodeWithText("Shizuku / Sui").assertIsDisplayed()
        composeTestRule.onNodeWithText("Root Access (su)").assertIsDisplayed()

        composeTestRule.onNodeWithTag("welcome_perm_shizuku_button").performScrollTo().performClick()
        assertEquals(1, shizukuRequested)

        composeTestRule.onNodeWithTag("welcome_perm_root_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("welcome_confirm_verify_root_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, rootVerified)

        composeTestRule.onNodeWithTag("welcome_perm_notifications_button").performScrollTo().performClick()
        assertEquals(1, notificationsRequested)

        composeTestRule.onNodeWithTag("welcome_perm_install_button").performScrollTo().performClick()
        assertEquals(1, installRequested)

        composeTestRule.onNodeWithTag("welcome_next_button").performClick()
        composeTestRule.waitForIdle()

        // Page 4: Privacy & Theme setup
        composeTestRule.onNodeWithText("Zero trackers. Purely local.").assertIsDisplayed()
        composeTestRule.onNodeWithTag("welcome_theme_option_amoled").performClick()
        composeTestRule.waitForIdle()
        assertEquals(ThemeMode.AMOLED, selectedTheme)

        composeTestRule.onNodeWithTag("welcome_dynamic_color_switch").performClick()
        composeTestRule.waitForIdle()
        assertFalse(dynamicColor)

        composeTestRule.onNodeWithTag("welcome_get_started_button").performClick()
        assertEquals(1, finishedCount)
    }

    @Test
    fun `welcome permissions page displays Sui connected and granted states accurately`() {
        val grantedPermissions = WelcomePermissionsState(
            shizuku = sampleShizuku(ShizukuConnectionState.CONNECTED, implementationName = "Sui"),
            root = sampleRoot(verified = true, manager = "KernelSU"),
            isVerifyingRoot = false,
            hasNotificationPermission = true,
            canInstallPackages = true
        )

        composeTestRule.setContent {
            DeviceInfoTheme(themeMode = ThemeMode.AMOLED, dynamicColor = false) {
                WelcomeScreen(
                    themeMode = ThemeMode.AMOLED,
                    dynamicColor = false,
                    onSelectTheme = {},
                    onToggleDynamicColor = {},
                    onFinish = {},
                    permissionsState = grantedPermissions
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("welcome_page_indicator_3").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Sui Connected").assertIsDisplayed()
        composeTestRule.onNodeWithText("Verified").assertIsDisplayed()
    }

    @Test
    fun `welcome screen skip and replay mode actions work cleanly`() {
        var finishedCount = 0

        composeTestRule.setContent {
            DeviceInfoTheme(themeMode = ThemeMode.DARK, dynamicColor = false) {
                WelcomeScreen(
                    themeMode = ThemeMode.DARK,
                    dynamicColor = false,
                    onSelectTheme = {},
                    onToggleDynamicColor = {},
                    onFinish = { finishedCount++ },
                    isReplay = true,
                    versionName = "1.2.1"
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("welcome_skip_button").performClick()
        assertEquals(1, finishedCount)

        // Jump directly to final page (index 4) via indicator
        composeTestRule.onNodeWithTag("welcome_page_indicator_4").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Done").assertIsDisplayed()
        composeTestRule.onNodeWithTag("welcome_get_started_button").performClick()
        assertEquals(2, finishedCount)
    }

    @Test
    fun `settings repository and viewmodel persist hasCompletedWelcome flag`() {
        val app = appContext()
        val repo = SettingsRepository(app)
        runBlocking { repo.setHasCompletedWelcome(false) }

        val vm = SettingsViewModel(repo)
        composeTestRule.setContent {
            DeviceInfoTheme(themeMode = ThemeMode.DARK, dynamicColor = false) {
                WelcomeScreen(
                    themeMode = ThemeMode.DARK,
                    dynamicColor = false,
                    onSelectTheme = {},
                    onToggleDynamicColor = {},
                    onFinish = { vm.setHasCompletedWelcome(true) }
                )
            }
        }
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            vm.hasLoadedSettings.value
        }
        assertFalse(vm.settings.value.hasCompletedWelcome)

        composeTestRule.onNodeWithTag("welcome_skip_button").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule.waitForIdle()
            vm.settings.value.hasCompletedWelcome
        }
        assertTrue(vm.settings.value.hasCompletedWelcome)
        assertTrue(runBlocking { repo.settingsFlow.first().hasCompletedWelcome })
    }

    @Test
    fun `settings screen exposes welcome guide replay row`() {
        var welcomeClicks = 0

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
                    onOpenWelcome = { welcomeClicks++ }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("settings_screen_list")
            .performScrollToNode(hasTestTag("settings_welcome_row"))
        composeTestRule.onNodeWithTag("settings_welcome_row").performClick()
        assertEquals(1, welcomeClicks)
    }

    @Test
    fun `completeWelcome atomically records fresh version and preserves prior version on upgrade`() =
        runBlocking {
            val app = appContext()
            val repo = SettingsRepository(app)
            repo.setHasCompletedWelcome(false)
            repo.markVersionSeen(0L, "")

            val vm = SettingsViewModel(repo)
            vm.completeWelcome(121L, "1.2.1")

            composeTestRule.waitUntil(timeoutMillis = 5_000) {
                composeTestRule.waitForIdle()
                vm.settings.value.hasCompletedWelcome &&
                    vm.settings.value.lastSeenVersionCode == 121L
            }
            val freshPersisted = repo.settingsFlow.first()
            assertTrue(freshPersisted.hasCompletedWelcome)
            assertEquals(121L, freshPersisted.lastSeenVersionCode)
            assertEquals("1.2.1", freshPersisted.lastSeenVersionName)

            // Upgrade scenario: user previously saw 1.2.0 before Welcome existed
            repo.setHasCompletedWelcome(false)
            repo.markVersionSeen(120L, "1.2.0")
            repo.completeWelcome(121L, "1.2.1")

            val upgradedPersisted = repo.settingsFlow.first()
            assertTrue(upgradedPersisted.hasCompletedWelcome)
            assertEquals(120L, upgradedPersisted.lastSeenVersionCode)
            assertEquals("1.2.0", upgradedPersisted.lastSeenVersionName)
        }
}
