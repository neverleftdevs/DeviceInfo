package com.example

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.model.AppSettings
import com.example.model.CopyMode
import com.example.model.SpecRow
import com.example.ui.components.LocalCopyMode
import com.example.ui.components.SpecRowItem
import com.example.ui.components.isCopyAllowed
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.DeviceInfoTheme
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
class CopyModeSettingsTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `isCopyAllowed classifies all important and none modes accurately`() {
        // ALL allows everything
        assertTrue(isCopyAllowed(CopyMode.ALL, "Model"))
        assertTrue(isCopyAllowed(CopyMode.ALL, "Manufacturer"))
        assertTrue(isCopyAllowed(CopyMode.ALL, "API Level"))
        assertTrue(isCopyAllowed(CopyMode.ALL, "Low-Mem Threshold"))

        // IMPORTANT allows ONLY curated key identifiers & specs, NOT secondary rows
        assertTrue(isCopyAllowed(CopyMode.IMPORTANT, "Model"))
        assertTrue(isCopyAllowed(CopyMode.IMPORTANT, "Android Version"))
        assertTrue(isCopyAllowed(CopyMode.IMPORTANT, "Security Patch Level"))
        assertTrue(isCopyAllowed(CopyMode.IMPORTANT, "Build ID"))
        assertTrue(isCopyAllowed(CopyMode.IMPORTANT, "Processor Model"))
        assertTrue(isCopyAllowed(CopyMode.IMPORTANT, "GPU Renderer"))
        assertTrue(isCopyAllowed(CopyMode.IMPORTANT, "Total RAM"))
        assertTrue(isCopyAllowed(CopyMode.IMPORTANT, "IPv4 Address"))
        assertTrue(isCopyAllowed(CopyMode.IMPORTANT, "APK SHA-256"))

        assertFalse(isCopyAllowed(CopyMode.IMPORTANT, "Manufacturer"))
        assertFalse(isCopyAllowed(CopyMode.IMPORTANT, "Device Name"))
        assertFalse(isCopyAllowed(CopyMode.IMPORTANT, "API Level"))
        assertFalse(isCopyAllowed(CopyMode.IMPORTANT, "Battery Percentage"))
        assertFalse(isCopyAllowed(CopyMode.IMPORTANT, "Charging Status"))
        assertFalse(isCopyAllowed(CopyMode.IMPORTANT, "Root Status"))
        assertFalse(isCopyAllowed(CopyMode.IMPORTANT, "Low-Mem Threshold"))
        assertFalse(isCopyAllowed(CopyMode.IMPORTANT, "Metered Connection"))
        assertFalse(isCopyAllowed(CopyMode.IMPORTANT, "Completed At"))

        // NONE disables everything
        assertFalse(isCopyAllowed(CopyMode.NONE, "Model"))
        assertFalse(isCopyAllowed(CopyMode.NONE, "Build ID"))
        assertFalse(isCopyAllowed(CopyMode.NONE, "Low-Mem Threshold"))
    }

    @Test
    fun `spec row honors LocalCopyMode for copy icons and tap actions`() {
        var mode by mutableStateOf(CopyMode.ALL)
        val copied = mutableListOf<String>()

        composeTestRule.setContent {
            DeviceInfoTheme {
                CompositionLocalProvider(LocalCopyMode provides mode) {
                    Column {
                        SpecRowItem(
                            row = SpecRow("Model", "Pixel 9 Pro"),
                            onCopy = { label, _ -> copied.add(label) }
                        )
                        SpecRowItem(
                            row = SpecRow("Low-Mem Threshold", "432 MB"),
                            onCopy = { label, _ -> copied.add(label) }
                        )
                    }
                }
            }
        }
        composeTestRule.waitForIdle()

        // ALL: both copyable
        composeTestRule.onNodeWithContentDescription("Copy Model").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Copy Low-Mem Threshold").assertIsDisplayed()
        composeTestRule.onNodeWithText("Model").performClick()
        composeTestRule.onNodeWithText("Low-Mem Threshold").performClick()
        assertEquals(listOf("Model", "Low-Mem Threshold"), copied)

        // IMPORTANT: only Model copyable
        copied.clear()
        mode = CopyMode.IMPORTANT
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithContentDescription("Copy Model").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Copy Low-Mem Threshold").assertDoesNotExist()
        composeTestRule.onNodeWithText("Model").performClick()
        composeTestRule.onNodeWithText("Low-Mem Threshold").performClick()
        assertEquals(listOf("Model"), copied)

        // NONE: neither copyable
        copied.clear()
        mode = CopyMode.NONE
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithContentDescription("Copy Model").assertDoesNotExist()
        composeTestRule.onNodeWithContentDescription("Copy Low-Mem Threshold").assertDoesNotExist()
        composeTestRule.onNodeWithText("Model").performClick()
        composeTestRule.onNodeWithText("Low-Mem Threshold").performClick()
        assertTrue(copied.isEmpty())
    }

    @Test
    fun `settings screen copy mode selector updates mode and summary text`() {
        var selectedMode by mutableStateOf(CopyMode.ALL)

        composeTestRule.setContent {
            DeviceInfoTheme {
                SettingsScreen(
                    settings = AppSettings(copyMode = selectedMode),
                    hasUpdateBadge = false,
                    onSelectTheme = {},
                    onToggleDynamicColor = {},
                    onToggleAutoCheckUpdates = {},
                    onRefreshAll = {},
                    onOpenUpdates = {},
                    onOpenAbout = {},
                    onBack = {},
                    onSelectCopyMode = { selectedMode = it }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("settings_screen_list")
            .performScrollToNode(hasTestTag("settings_copy_mode_card"))
        composeTestRule.onNodeWithTag("settings_copy_mode_card").assertIsDisplayed()

        composeTestRule.onNodeWithTag("settings_screen_list")
            .performScrollToNode(hasTestTag("copy_mode_option_important"))
        composeTestRule.onNodeWithTag("copy_mode_option_important").performClick()
        composeTestRule.mainClock.advanceTimeBy(300L)
        composeTestRule.waitForIdle()
        assertEquals(CopyMode.IMPORTANT, selectedMode)
        composeTestRule.onNodeWithText("Only key info", substring = true).assertIsDisplayed()

        composeTestRule.onNodeWithTag("settings_screen_list")
            .performScrollToNode(hasTestTag("copy_mode_option_none"))
        composeTestRule.onNodeWithTag("copy_mode_option_none").performClick()
        composeTestRule.mainClock.advanceTimeBy(300L)
        composeTestRule.waitForIdle()
        assertEquals(CopyMode.NONE, selectedMode)
        composeTestRule.onNodeWithText("Hides all copy icons", substring = true).assertIsDisplayed()

        composeTestRule.onNodeWithTag("settings_screen_list")
            .performScrollToNode(hasTestTag("copy_mode_option_all"))
        composeTestRule.onNodeWithTag("copy_mode_option_all").performClick()
        composeTestRule.mainClock.advanceTimeBy(300L)
        composeTestRule.waitForIdle()
        assertEquals(CopyMode.ALL, selectedMode)
        composeTestRule.onNodeWithText("Every specification row", substring = true).assertIsDisplayed()
    }
}
