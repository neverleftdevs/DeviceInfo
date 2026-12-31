package com.example

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.Density
import com.example.model.ThemeMode
import com.example.navigation.DeviceInfoRoutes
import com.example.navigation.mainDestinations
import com.example.ui.components.SwipeableBottomNavBar
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.WelcomeScreen
import com.example.ui.theme.DeviceInfoTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h740dp")
class PhysicalDeviceLayoutRegressionTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `welcome screen next and get started buttons stay visible inside narrow large-font viewport`() {
        var finished = 0
        composeTestRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density, fontScale = 1.5f)
            ) {
                DeviceInfoTheme(themeMode = ThemeMode.DARK, dynamicColor = false) {
                    WelcomeScreen(
                        themeMode = ThemeMode.DARK,
                        dynamicColor = false,
                        onSelectTheme = {},
                        onToggleDynamicColor = {},
                        onFinish = { finished++ },
                        versionName = "1.2.5"
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        val rootBounds = composeTestRule.onRoot().getUnclippedBoundsInRoot()

        val skipBounds = composeTestRule.onNodeWithTag("welcome_skip_button")
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()
        assertTrue(
            "Skip button right (${skipBounds.right}) exceeds viewport (${rootBounds.right})",
            skipBounds.right <= rootBounds.right
        )

        val nextBounds = composeTestRule.onNodeWithTag("welcome_next_button")
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()
        assertTrue(
            "Next button right (${nextBounds.right}) exceeds viewport (${rootBounds.right})",
            nextBounds.right <= rootBounds.right
        )
        assertTrue(
            "Next button bottom (${nextBounds.bottom}) exceeds viewport (${rootBounds.bottom})",
            nextBounds.bottom <= rootBounds.bottom
        )

        // Advance to page 1 where Back button appears alongside Next
        composeTestRule.onNodeWithTag("welcome_next_button").performClick()
        composeTestRule.waitForIdle()
        val backBounds = composeTestRule.onNodeWithTag("welcome_back_button")
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()
        val page1NextBounds = composeTestRule.onNodeWithTag("welcome_next_button")
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()
        assertTrue(
            "Back (${backBounds.right}) overlaps Next (${page1NextBounds.left})",
            backBounds.right <= page1NextBounds.left
        )
        assertTrue(
            "Page 1 Next right (${page1NextBounds.right}) exceeds viewport (${rootBounds.right})",
            page1NextBounds.right <= rootBounds.right
        )

        // Jump to last page and verify Get Started fits completely
        composeTestRule.onNodeWithTag("welcome_page_indicator_4").performClick()
        composeTestRule.waitForIdle()
        val getStartedBounds = composeTestRule.onNodeWithTag("welcome_get_started_button")
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()
        assertTrue(
            "Get Started right (${getStartedBounds.right}) exceeds viewport (${rootBounds.right})",
            getStartedBounds.right <= rootBounds.right
        )
        assertTrue(
            "Get Started bottom (${getStartedBounds.bottom}) exceeds viewport (${rootBounds.bottom})",
            getStartedBounds.bottom <= rootBounds.bottom
        )
        composeTestRule.onNodeWithTag("welcome_get_started_button").performClick()
        assertEquals(1, finished)
    }

    @Test
    fun `bottom navigation bar tabs stay within bounds and never overlap at narrow large font`() {
        composeTestRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density, fontScale = 1.4f)
            ) {
                DeviceInfoTheme(themeMode = ThemeMode.DARK, dynamicColor = false) {
                    SwipeableBottomNavBar(
                        orderedDestinations = mainDestinations,
                        currentRoute = DeviceInfoRoutes.OVERVIEW,
                        floating = true,
                        isEditMode = false,
                        onSelectTab = {},
                        onEnterEditMode = {},
                        onReorderTab = { _, _ -> }
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        val rootBounds = composeTestRule.onRoot().getUnclippedBoundsInRoot()
        val tabBounds = mainDestinations.map { dest ->
            composeTestRule.onNodeWithTag("nav_tab_${dest.route}")
                .assertIsDisplayed()
                .getUnclippedBoundsInRoot()
        }
        for (i in 0 until tabBounds.lastIndex) {
            assertTrue(
                "Tab $i (${tabBounds[i].right}) overlaps tab ${i + 1} (${tabBounds[i + 1].left})",
                tabBounds[i].right <= tabBounds[i + 1].left
            )
        }
        assertTrue(
            "Last tab right (${tabBounds.last().right}) exceeds viewport (${rootBounds.right})",
            tabBounds.last().right <= rootBounds.right
        )
    }

    @Test
    fun `about screen hides debug build tags and keeps UPI buttons inside narrow large-font viewport`() {
        composeTestRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density, fontScale = 1.5f)
            ) {
                DeviceInfoTheme(themeMode = ThemeMode.DARK, dynamicColor = false) {
                    AboutScreen(
                        onCopy = { _, _ -> },
                        onBack = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        assertTrue(
            "About screen must not show debug build tag",
            composeTestRule.onAllNodes(
                androidx.compose.ui.test.hasText("debug", substring = true, ignoreCase = true)
            ).fetchSemanticsNodes().isEmpty()
        )

        val rootBounds = composeTestRule.onRoot().getUnclippedBoundsInRoot()
        composeTestRule.onNodeWithTag("about_screen_list")
            .performScrollToNode(hasTestTag("about_open_upi_button"))

        val openUpiBounds = composeTestRule.onNodeWithTag("about_open_upi_button")
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()
        val showQrBounds = composeTestRule.onNodeWithTag("about_show_qr_button")
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()

        assertTrue(
            "Open UPI App button right (${openUpiBounds.right}) exceeds viewport (${rootBounds.right})",
            openUpiBounds.right <= rootBounds.right
        )
        assertTrue(
            "Show QR button right (${showQrBounds.right}) exceeds viewport (${rootBounds.right})",
            showQrBounds.right <= rootBounds.right
        )
        composeTestRule.onNodeWithText("Open UPI App").assertIsDisplayed()
        composeTestRule.onNodeWithText("Show QR").assertIsDisplayed()
    }
}
