package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.navigation.DeviceInfoPrimaryTopBar
import com.example.navigation.DeviceInfoRoutes
import com.example.ui.theme.DeviceInfoTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class OverviewTopBarTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `primary top bar displays title with refresh and settings actions across tabs`() {
        var refreshClicks = 0
        var settingsClicks = 0

        composeTestRule.setContent {
            DeviceInfoTheme {
                DeviceInfoPrimaryTopBar(
                    title = "DeviceInfo",
                    isRefreshing = false,
                    hasUpdateBadge = false,
                    onRefresh = { refreshClicks++ },
                    onOpenSettings = { settingsClicks++ }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("DeviceInfo").assertIsDisplayed()
        composeTestRule.onNodeWithTag("topbar_refresh_button").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("topbar_settings_button").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("topbar_integrity_button").assertDoesNotExist()

        assertEquals(1, refreshClicks)
        assertEquals(1, settingsClicks)
    }

    @Test
    fun `secondary tab top bar keeps refresh and settings actions without integrity button`() {
        var refreshClicks = 0
        var settingsClicks = 0

        composeTestRule.setContent {
            DeviceInfoTheme {
                DeviceInfoPrimaryTopBar(
                    title = "System",
                    isRefreshing = false,
                    hasUpdateBadge = false,
                    onRefresh = { refreshClicks++ },
                    onOpenSettings = { settingsClicks++ }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("System").assertIsDisplayed()
        composeTestRule.onNodeWithTag("topbar_refresh_button").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("topbar_settings_button").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("topbar_integrity_button").assertDoesNotExist()

        assertEquals(1, refreshClicks)
        assertEquals(1, settingsClicks)
        assertEquals("system", DeviceInfoRoutes.SYSTEM)
    }
}
