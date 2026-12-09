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
    fun `overview top bar displays DeviceInfo title with only refresh and settings actions`() {
        var refreshClicks = 0
        var settingsClicks = 0

        composeTestRule.setContent {
            DeviceInfoTheme {
                DeviceInfoPrimaryTopBar(
                    title = "DeviceInfo",
                    showIntegrityAction = false,
                    isRefreshing = false,
                    hasUpdateBadge = false,
                    onRefresh = { refreshClicks++ },
                    onOpenIntegrity = {},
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
    fun `integrity route and secondary top bar integrity action remain intact`() {
        var integrityClicks = 0

        composeTestRule.setContent {
            DeviceInfoTheme {
                DeviceInfoPrimaryTopBar(
                    title = "System",
                    showIntegrityAction = true,
                    isRefreshing = false,
                    hasUpdateBadge = false,
                    onRefresh = {},
                    onOpenIntegrity = { integrityClicks++ },
                    onOpenSettings = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("topbar_integrity_button").assertIsDisplayed().performClick()
        assertEquals(1, integrityClicks)
        assertEquals("integrity", DeviceInfoRoutes.INTEGRITY)
    }
}
