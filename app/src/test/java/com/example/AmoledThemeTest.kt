package com.example

import android.content.Context
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.data.repository.SettingsRepository
import com.example.model.AppSettings
import com.example.model.StatusTone
import com.example.model.ThemeMode
import com.example.ui.components.DiagnosticCard
import com.example.ui.components.NoticeBanner
import com.example.ui.components.StatusPill
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.AmoledStatusColors
import com.example.ui.theme.BackgroundAmoled
import com.example.ui.theme.BackgroundDark
import com.example.ui.theme.BackgroundLight
import com.example.ui.theme.DarkStatusColors
import com.example.ui.theme.DeviceInfoTheme
import com.example.ui.theme.LightStatusColors
import com.example.ui.theme.LocalIsAmoledTheme
import com.example.ui.theme.LocalStatusColors
import com.example.ui.theme.resolveDeviceInfoColorScheme
import com.example.ui.theme.toAmoledColorScheme
import com.example.viewmodel.SettingsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.max
import kotlin.math.min

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class AmoledThemeTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun context(): Context = ApplicationProvider.getApplicationContext()

    private fun contrastRatio(fg: Color, bg: Color): Double {
        val l1 = fg.luminance().toDouble()
        val l2 = bg.luminance().toDouble()
        val lighter = max(l1, l2)
        val darker = min(l1, l2)
        return (lighter + 0.05) / (darker + 0.05)
    }

    @Test
    fun `theme mode enum and color resolver cover system light dark and amoled independently`() {
        val ctx = context()

        val systemLight = resolveDeviceInfoColorScheme(
            context = ctx,
            themeMode = ThemeMode.SYSTEM,
            systemDark = false,
            dynamicColor = false
        )
        val systemDark = resolveDeviceInfoColorScheme(
            context = ctx,
            themeMode = ThemeMode.SYSTEM,
            systemDark = true,
            dynamicColor = false
        )
        val light = resolveDeviceInfoColorScheme(
            context = ctx,
            themeMode = ThemeMode.LIGHT,
            systemDark = true,
            dynamicColor = false
        )
        val dark = resolveDeviceInfoColorScheme(
            context = ctx,
            themeMode = ThemeMode.DARK,
            systemDark = false,
            dynamicColor = false
        )
        val amoled = resolveDeviceInfoColorScheme(
            context = ctx,
            themeMode = ThemeMode.AMOLED,
            systemDark = false,
            dynamicColor = false
        )

        assertEquals(BackgroundLight, systemLight.background)
        assertEquals(BackgroundDark, systemDark.background)
        assertEquals(BackgroundLight, light.background)
        assertEquals(BackgroundDark, dark.background)
        assertEquals(Color.Black, amoled.background)
        assertEquals(Color.Black, amoled.surface)
        assertEquals(Color.Black, amoled.surfaceContainerLowest)
        assertNotEquals(dark.background, amoled.background)
        assertNotEquals(dark.surfaceContainerLow, amoled.surfaceContainerLow)
    }

    @Test
    fun `amoled dynamic color retains pure black background while adopting dynamic accents`() {
        val ctx = context()

        val dynamicAmoled = resolveDeviceInfoColorScheme(
            context = ctx,
            themeMode = ThemeMode.AMOLED,
            systemDark = false,
            dynamicColor = true
        )
        val dynamicDark = resolveDeviceInfoColorScheme(
            context = ctx,
            themeMode = ThemeMode.DARK,
            systemDark = false,
            dynamicColor = true
        )
        val dynamicLight = resolveDeviceInfoColorScheme(
            context = ctx,
            themeMode = ThemeMode.LIGHT,
            systemDark = false,
            dynamicColor = true
        )

        assertEquals(Color.Black, dynamicAmoled.background)
        assertEquals(Color.Black, dynamicAmoled.surface)
        assertEquals(Color.Black, dynamicAmoled.surfaceContainerLowest)
        assertTrue(dynamicAmoled.surfaceContainerLow.luminance() < 0.01f)
        assertNotEquals(Color.Black, dynamicLight.background)
        assertEquals(dynamicDark.primary, dynamicAmoled.primary)

        // Verify explicit non-grey surface override on arbitrary dynamic dark palette
        val syntheticDynamic = darkColorScheme(
            primary = Color(0xFFD0BCFF),
            secondary = Color(0xFFCCC2DC),
            background = Color(0xFF1C1B1F),
            surface = Color(0xFF1C1B1F),
            surfaceContainerLow = Color(0xFF25232A)
        )
        val converted = syntheticDynamic.toAmoledColorScheme()
        assertEquals(Color.Black, converted.background)
        assertEquals(Color.Black, converted.surface)
        assertEquals(Color(0xFFD0BCFF), converted.primary)
        assertEquals(Color(0xFFCCC2DC), converted.secondary)
        assertEquals(BackgroundAmoled, converted.surfaceContainerLowest)
    }

    @Test
    fun `amoled palette maintains accessible contrast for text cards borders and status colors`() {
        val amoled = resolveDeviceInfoColorScheme(
            context = context(),
            themeMode = ThemeMode.AMOLED,
            systemDark = false,
            dynamicColor = false
        )

        assertTrue(contrastRatio(amoled.onBackground, amoled.background) >= 15.0)
        assertTrue(contrastRatio(amoled.onSurface, amoled.surfaceContainerLow) >= 14.0)
        assertTrue(contrastRatio(amoled.onSurfaceVariant, amoled.surfaceContainerLow) >= 7.0)
        assertTrue(contrastRatio(amoled.onPrimaryContainer, amoled.primaryContainer) >= 7.0)
        assertTrue(contrastRatio(amoled.onSecondaryContainer, amoled.secondaryContainer) >= 7.0)
        assertTrue(contrastRatio(amoled.primary, amoled.background) >= 7.0)
        assertTrue(contrastRatio(amoled.outline, amoled.surfaceContainerHighest) >= 3.0)

        // Status colors remain clearly legible on their containers and pure black
        assertTrue(contrastRatio(AmoledStatusColors.positive, Color.Black) >= 7.0)
        assertTrue(contrastRatio(AmoledStatusColors.warning, Color.Black) >= 7.0)
        assertTrue(contrastRatio(AmoledStatusColors.critical, Color.Black) >= 7.0)
        assertTrue(contrastRatio(AmoledStatusColors.onPositiveContainer, AmoledStatusColors.positiveContainer) >= 7.0)
        assertTrue(contrastRatio(AmoledStatusColors.onWarningContainer, AmoledStatusColors.warningContainer) >= 7.0)
        assertTrue(contrastRatio(AmoledStatusColors.onCriticalContainer, AmoledStatusColors.criticalContainer) >= 7.0)
    }

    @Test
    fun `deviceInfoTheme switches immediately between light dark and amoled and provides status colors`() {
        var mode by mutableStateOf(ThemeMode.LIGHT)
        var dynamicColor by mutableStateOf(false)
        lateinit var activeScheme: ColorScheme
        var activeAmoled = false
        var activeStatus = LightStatusColors

        composeTestRule.setContent {
            DeviceInfoTheme(themeMode = mode, dynamicColor = dynamicColor) {
                activeScheme = MaterialTheme.colorScheme
                activeAmoled = LocalIsAmoledTheme.current
                activeStatus = LocalStatusColors.current
                DiagnosticCard {
                    StatusPill(text = "Verified", tone = StatusTone.POSITIVE)
                    NoticeBanner(
                        text = "Status check",
                        tone = StatusTone.INFO,
                        icon = Icons.Outlined.Info
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        assertEquals(BackgroundLight, activeScheme.background)
        assertFalse(activeAmoled)
        assertEquals(LightStatusColors, activeStatus)

        mode = ThemeMode.DARK
        composeTestRule.waitForIdle()
        assertEquals(BackgroundDark, activeScheme.background)
        assertFalse(activeAmoled)
        assertEquals(DarkStatusColors, activeStatus)

        mode = ThemeMode.AMOLED
        composeTestRule.waitForIdle()
        assertEquals(Color.Black, activeScheme.background)
        assertEquals(Color.Black, activeScheme.surface)
        assertTrue(activeAmoled)
        assertEquals(AmoledStatusColors, activeStatus)

        dynamicColor = true
        composeTestRule.waitForIdle()
        assertEquals(Color.Black, activeScheme.background)
        assertEquals(Color.Black, activeScheme.surface)
        assertTrue(activeAmoled)
    }

    @Test
    fun `settings screen shows four theme options selects amoled and renders dialogs in amoled theme`() {
        var currentSettings by mutableStateOf(
            AppSettings(themeMode = ThemeMode.DARK, dynamicColor = false)
        )
        var capturedScheme: ColorScheme? = null

        composeTestRule.setContent {
            DeviceInfoTheme(
                themeMode = currentSettings.themeMode,
                dynamicColor = currentSettings.dynamicColor
            ) {
                capturedScheme = MaterialTheme.colorScheme
                SettingsScreen(
                    settings = currentSettings,
                    hasUpdateBadge = false,
                    onSelectTheme = { selected ->
                        currentSettings = currentSettings.copy(themeMode = selected)
                    },
                    onToggleDynamicColor = { enabled ->
                        currentSettings = currentSettings.copy(dynamicColor = enabled)
                    },
                    onToggleAutoCheckUpdates = {},
                    onRefreshAll = {},
                    onOpenUpdates = {},
                    onOpenAbout = {},
                    onBack = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        // All four options are displayed
        composeTestRule.onNodeWithText("System Default").assertIsDisplayed()
        composeTestRule.onNodeWithText("Light").assertIsDisplayed()
        composeTestRule.onNodeWithText("Dark").assertIsDisplayed()
        composeTestRule.onNodeWithText("AMOLED Black").assertIsDisplayed()

        composeTestRule.onNodeWithTag("theme_option_dark").assertIsSelected()
        assertEquals(BackgroundDark, capturedScheme?.background)

        // Select AMOLED Black
        composeTestRule.onNodeWithTag("theme_option_amoled").performClick()
        composeTestRule.waitForIdle()

        assertEquals(ThemeMode.AMOLED, currentSettings.themeMode)
        composeTestRule.onNodeWithTag("theme_option_amoled").assertIsSelected()
        assertEquals(Color.Black, capturedScheme?.background)
        assertEquals(Color.Black, capturedScheme?.surface)
        composeTestRule.onNodeWithText(
            "Pure black (#000000) background with deep outlined surfaces for OLED displays"
        ).assertIsDisplayed()

        // Enable Dynamic Colour while in AMOLED Black: background stays pure black
        composeTestRule.onNodeWithTag("dynamic_color_switch").performClick()
        composeTestRule.waitForIdle()
        assertTrue(currentSettings.dynamicColor)
        assertEquals(Color.Black, capturedScheme?.background)
        assertEquals(Color.Black, capturedScheme?.surface)

        // Open Privacy dialog under AMOLED Black theme and verify dialog renders
        composeTestRule.onNodeWithTag("settings_screen_list")
            .performScrollToNode(hasTestTag("settings_privacy_row"))
        composeTestRule.onNodeWithTag("settings_privacy_row").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Close").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
    }

    @Test
    fun `amoled theme selection persists across repository and viewmodel restart`() {
        val ctx = context()
        val repo1 = SettingsRepository(ctx)
        try {
            val saved = runBlocking(Dispatchers.IO) {
                repo1.setThemeMode(ThemeMode.AMOLED)
                repo1.setDynamicColor(true)
                repo1.settingsFlow.first()
            }
            assertEquals(ThemeMode.AMOLED, saved.themeMode)
            assertTrue(saved.dynamicColor)

            // Simulate fresh app restart reading persisted DataStore settings via ViewModel + Theme
            val repoAfterRestart = SettingsRepository(ctx)
            val restoredFromDisk = runBlocking(Dispatchers.IO) {
                repoAfterRestart.settingsFlow.first()
            }
            assertEquals(ThemeMode.AMOLED, restoredFromDisk.themeMode)
            assertTrue(restoredFromDisk.dynamicColor)

            val viewModelAfterRestart = SettingsViewModel(repoAfterRestart)
            var restoredBackground = Color.Transparent
            var restoredIsAmoled = false

            composeTestRule.setContent {
                val restoredSettings by viewModelAfterRestart.settings.collectAsStateWithLifecycle()
                DeviceInfoTheme(
                    themeMode = restoredSettings.themeMode,
                    dynamicColor = restoredSettings.dynamicColor
                ) {
                    restoredBackground = MaterialTheme.colorScheme.background
                    restoredIsAmoled = LocalIsAmoledTheme.current
                }
            }
            composeTestRule.waitUntil(timeoutMillis = 5_000) {
                viewModelAfterRestart.hasLoadedSettings.value &&
                    viewModelAfterRestart.settings.value.themeMode == ThemeMode.AMOLED
            }
            composeTestRule.waitForIdle()

            assertEquals(ThemeMode.AMOLED, viewModelAfterRestart.settings.value.themeMode)
            assertTrue(viewModelAfterRestart.settings.value.dynamicColor)
            assertEquals(Color.Black, restoredBackground)
            assertTrue(restoredIsAmoled)
        } finally {
            runBlocking(Dispatchers.IO) {
                repo1.setThemeMode(ThemeMode.SYSTEM)
            }
        }
    }
}
