package com.example

import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.model.AppSettings
import com.example.model.ThemeMode
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.BackgroundDark
import com.example.ui.theme.BackgroundLight
import com.example.ui.theme.DeviceInfoTheme
import com.example.util.ExternalLinkOpener
import com.example.util.InstalledAppVersionReader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class SettingsSocialAndAboutTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun appContext(): Application = ApplicationProvider.getApplicationContext()

    private fun registerHttpsHandler(
        context: Context,
        packageName: String,
        activityName: String
    ) {
        val shadowPm = shadowOf(context.packageManager)
        val activityInfo = ActivityInfo().apply {
            this.packageName = packageName
            this.name = activityName
            exported = true
        }
        val component = ComponentName(packageName, activityName)
        shadowPm.addOrUpdateActivity(activityInfo)
        shadowPm.addIntentFilterForActivity(
            component,
            IntentFilter(Intent.ACTION_VIEW).apply {
                addCategory(Intent.CATEGORY_DEFAULT)
                addCategory(Intent.CATEGORY_BROWSABLE)
                addDataScheme("https")
            }
        )
    }

    @Test
    fun `openGitHub prefers GitHub app when installed`() {
        val app = appContext()
        registerHttpsHandler(app, "com.android.chrome", "com.google.android.apps.chrome.Main")
        registerHttpsHandler(app, ExternalLinkOpener.GITHUB_PACKAGE, "com.github.android.HomeActivity")

        val appResult = ExternalLinkOpener.openGitHub(app)
        assertTrue(appResult.launched)
        assertEquals(ExternalLinkOpener.Target.DEDICATED_APP, appResult.target)
        assertEquals(ExternalLinkOpener.GITHUB_PACKAGE, appResult.launchedIntent?.`package`)
        assertEquals(ExternalLinkOpener.GITHUB_URL, appResult.launchedIntent?.dataString)

        val launchedAppIntent = shadowOf(app).nextStartedActivity
        assertNotNull(launchedAppIntent)
        assertEquals(Intent.ACTION_VIEW, launchedAppIntent.action)
        assertEquals(ExternalLinkOpener.GITHUB_URL, launchedAppIntent.dataString)
        assertEquals(ExternalLinkOpener.GITHUB_PACKAGE, launchedAppIntent.`package`)
    }

    @Test
    fun `openGitHub falls back to browser when GitHub app is unavailable`() {
        val app = appContext()
        registerHttpsHandler(app, "com.android.chrome", "com.google.android.apps.chrome.Main")

        val browserResult = ExternalLinkOpener.openGitHub(app)
        assertTrue(browserResult.launched)
        assertEquals(ExternalLinkOpener.Target.BROWSER_FALLBACK, browserResult.target)
        assertNull(browserResult.launchedIntent?.`package`)
        assertEquals(ExternalLinkOpener.GITHUB_URL, browserResult.launchedIntent?.dataString)
        assertTrue(browserResult.launchedIntent?.categories?.contains(Intent.CATEGORY_BROWSABLE) == true)

        val launchedBrowserIntent = shadowOf(app).nextStartedActivity
        assertNotNull(launchedBrowserIntent)
        assertEquals(Intent.ACTION_VIEW, launchedBrowserIntent.action)
        assertEquals(ExternalLinkOpener.GITHUB_URL, launchedBrowserIntent.dataString)
    }

    @Test
    fun `openInstagram prefers Instagram app when installed`() {
        val app = appContext()
        registerHttpsHandler(app, "com.android.chrome", "com.google.android.apps.chrome.Main")
        registerHttpsHandler(app, ExternalLinkOpener.INSTAGRAM_PACKAGE, "com.instagram.android.MainActivity")

        val appResult = ExternalLinkOpener.openInstagram(app)
        assertTrue(appResult.launched)
        assertEquals(ExternalLinkOpener.Target.DEDICATED_APP, appResult.target)
        assertEquals(ExternalLinkOpener.INSTAGRAM_PACKAGE, appResult.launchedIntent?.`package`)
        assertEquals(ExternalLinkOpener.INSTAGRAM_URL, appResult.launchedIntent?.dataString)

        val launchedAppIntent = shadowOf(app).nextStartedActivity
        assertNotNull(launchedAppIntent)
        assertEquals(Intent.ACTION_VIEW, launchedAppIntent.action)
        assertEquals(ExternalLinkOpener.INSTAGRAM_URL, launchedAppIntent.dataString)
        assertEquals(ExternalLinkOpener.INSTAGRAM_PACKAGE, launchedAppIntent.`package`)
    }

    @Test
    fun `openInstagram falls back to browser when Instagram app is unavailable`() {
        val app = appContext()
        registerHttpsHandler(app, "com.android.chrome", "com.google.android.apps.chrome.Main")

        val browserResult = ExternalLinkOpener.openInstagram(app)
        assertTrue(browserResult.launched)
        assertEquals(ExternalLinkOpener.Target.BROWSER_FALLBACK, browserResult.target)
        assertNull(browserResult.launchedIntent?.`package`)
        assertEquals(ExternalLinkOpener.INSTAGRAM_URL, browserResult.launchedIntent?.dataString)
        assertTrue(browserResult.launchedIntent?.categories?.contains(Intent.CATEGORY_BROWSABLE) == true)

        val launchedBrowserIntent = shadowOf(app).nextStartedActivity
        assertNotNull(launchedBrowserIntent)
        assertEquals(Intent.ACTION_VIEW, launchedBrowserIntent.action)
        assertEquals(ExternalLinkOpener.INSTAGRAM_URL, launchedBrowserIntent.dataString)
    }

    @Test
    fun `external link opener handles unavailable handlers gracefully without crashing`() {
        val app = appContext()

        val githubResult = ExternalLinkOpener.openGitHub(app)
        assertFalse(githubResult.launched)
        assertEquals(ExternalLinkOpener.Target.UNAVAILABLE, githubResult.target)
        assertNotNull(githubResult.feedbackMessage)

        val instagramResult = ExternalLinkOpener.openInstagram(app)
        assertFalse(instagramResult.launched)
        assertEquals(ExternalLinkOpener.Target.UNAVAILABLE, instagramResult.target)
        assertNotNull(instagramResult.feedbackMessage)
    }

    @Test
    fun `settings social links render at bottom across themes and trigger links safely`() {
        val app = appContext()
        registerHttpsHandler(app, "com.android.chrome", "com.google.android.apps.chrome.Main")

        var activeMode by mutableStateOf(ThemeMode.LIGHT)
        var capturedBg: Color? = null
        var aboutOpenedCount = 0
        var refreshClickCount = 0

        composeTestRule.setContent {
            DeviceInfoTheme(themeMode = activeMode, dynamicColor = false) {
                capturedBg = MaterialTheme.colorScheme.background
                SettingsScreen(
                    settings = AppSettings(themeMode = activeMode, dynamicColor = false),
                    hasUpdateBadge = false,
                    onSelectTheme = { activeMode = it },
                    onToggleDynamicColor = {},
                    onToggleAutoCheckUpdates = {},
                    onRefreshAll = { refreshClickCount++ },
                    onOpenUpdates = {},
                    onOpenAbout = { aboutOpenedCount++ },
                    onBack = {}
                )
            }
        }

        val modes = listOf(
            ThemeMode.LIGHT to BackgroundLight,
            ThemeMode.DARK to BackgroundDark,
            ThemeMode.AMOLED to Color.Black
        )

        modes.forEachIndexed { index, (mode, expectedBg) ->
            activeMode = mode
            composeTestRule.waitForIdle()
            assertEquals(expectedBg, capturedBg)

            // Verify existing settings remain intact and reachable
            composeTestRule.onNodeWithTag("settings_screen_list")
                .performScrollToNode(hasTestTag("settings_refresh_all_row"))
            composeTestRule.onNodeWithTag("settings_refresh_all_row").performClick()
            assertEquals(index + 1, refreshClickCount)

            composeTestRule.onNodeWithTag("settings_screen_list")
                .performScrollToNode(hasTestTag("settings_about_row"))
            composeTestRule.onNodeWithTag("settings_about_row").performClick()
            assertEquals(index + 1, aboutOpenedCount)

            // Scroll to very bottom for social links
            composeTestRule.onNodeWithTag("settings_screen_list")
                .performScrollToNode(hasTestTag("settings_social_links"))
            composeTestRule.onNodeWithTag("settings_social_github").assertIsDisplayed()
            composeTestRule.onNodeWithTag("settings_social_instagram").assertIsDisplayed()
            composeTestRule.onNodeWithText("GitHub").assertIsDisplayed()
            composeTestRule.onNodeWithText("Instagram").assertIsDisplayed()

            // Click GitHub & Instagram in SettingsScreen
            composeTestRule.onNodeWithTag("settings_social_github").performClick()
            val ghIntent = shadowOf(app).nextStartedActivity
            assertEquals(ExternalLinkOpener.GITHUB_URL, ghIntent?.dataString)

            composeTestRule.onNodeWithTag("settings_social_instagram").performClick()
            val igIntent = shadowOf(app).nextStartedActivity
            assertEquals(ExternalLinkOpener.INSTAGRAM_URL, igIntent?.dataString)
        }
    }

    @Test
    fun `settings social links report feedback without crashing when no browser is installed`() {
        val errors = mutableListOf<String>()

        composeTestRule.setContent {
            DeviceInfoTheme(themeMode = ThemeMode.AMOLED, dynamicColor = false) {
                SettingsScreen(
                    settings = AppSettings(themeMode = ThemeMode.AMOLED, dynamicColor = false),
                    hasUpdateBadge = false,
                    onSelectTheme = {},
                    onToggleDynamicColor = {},
                    onToggleAutoCheckUpdates = {},
                    onRefreshAll = {},
                    onOpenUpdates = {},
                    onOpenAbout = {},
                    onBack = {},
                    onLinkOpenFailed = { errors.add(it) }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("settings_screen_list")
            .performScrollToNode(hasTestTag("settings_social_links"))
        composeTestRule.onNodeWithTag("settings_social_github").performClick()
        composeTestRule.onNodeWithTag("settings_social_instagram").performClick()

        assertEquals(2, errors.size)
        assertTrue(errors.all { it.contains("No compatible app or browser") })
    }

    @Test
    fun `about screen displays dynamic PackageManager version developer Never Left and social links`() {
        val app = appContext()
        registerHttpsHandler(app, "com.android.chrome", "com.google.android.apps.chrome.Main")

        // Override PackageManager version info to prove AboutScreen does not hardcode version strings
        @Suppress("DEPRECATION")
        val pkgInfo = shadowOf(app.packageManager).getInternalMutablePackageInfo(app.packageName)
        pkgInfo.versionName = "9.8.7-test"
        pkgInfo.longVersionCode = 987L

        val readVersion = InstalledAppVersionReader.read(app)
        assertEquals("9.8.7-test", readVersion.versionName)
        assertEquals(987L, readVersion.versionCode)

        composeTestRule.setContent {
            DeviceInfoTheme(themeMode = ThemeMode.DARK, dynamicColor = false) {
                AboutScreen(
                    onCopy = { _, _ -> },
                    onBack = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        // Hero identity checks
        composeTestRule.onAllNodesWithText("DeviceInfo").onFirst().assertIsDisplayed()
        composeTestRule.onNodeWithText("by Never Left").assertIsDisplayed()
        composeTestRule.onNodeWithText("v9.8.7-test (Code 987)", substring = true).assertIsDisplayed()

        // Application identity card checks
        composeTestRule.onNodeWithTag("about_screen_list")
            .performScrollToNode(hasText("9.8.7-test"))
        composeTestRule.onNodeWithText("Never Left").assertIsDisplayed()
        composeTestRule.onNodeWithText("9.8.7-test").assertIsDisplayed()
        composeTestRule.onNodeWithText("987").assertIsDisplayed()

        composeTestRule.onNodeWithTag("about_screen_list")
            .performScrollToNode(hasText("DeviceInfo is a native", substring = true))
        composeTestRule.onNodeWithText("DeviceInfo is a native", substring = true).assertIsDisplayed()

        // Project & Social Links card checks
        composeTestRule.onNodeWithTag("about_screen_list")
            .performScrollToNode(hasTestTag("about_link_github"))
        composeTestRule.onNodeWithTag("about_link_github").assertIsDisplayed().performClick()
        val ghIntent = shadowOf(app).nextStartedActivity
        assertEquals(ExternalLinkOpener.GITHUB_URL, ghIntent?.dataString)

        composeTestRule.onNodeWithTag("about_screen_list")
            .performScrollToNode(hasTestTag("about_link_instagram"))
        composeTestRule.onNodeWithTag("about_link_instagram").assertIsDisplayed().performClick()
        val igIntent = shadowOf(app).nextStartedActivity
        assertEquals(ExternalLinkOpener.INSTAGRAM_URL, igIntent?.dataString)
    }
}
