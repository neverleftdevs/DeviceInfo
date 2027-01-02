package com.example

import android.app.Application
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.repository.SettingsRepository
import com.example.data.repository.UpdateRepository
import com.example.data.update.GitHubReleaseDto
import com.example.model.AppSettings
import com.example.model.ChangelogEntry
import com.example.model.ChangelogUiState
import com.example.model.ReleaseInfo
import com.example.model.ThemeMode
import com.example.navigation.DeviceInfoApp
import com.example.ui.components.UpdateAvailableWhatsNewDialog
import com.example.ui.components.UpiSupportDialog
import com.example.ui.components.WhatsNewChangelogDialog
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.DeviceInfoTheme
import com.example.util.UpiSupportHelper
import com.example.viewmodel.DeviceInfoViewModel
import com.example.viewmodel.SettingsViewModel
import com.example.viewmodel.UpdateViewModel
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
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
class UpiAndChangelogFeatureTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun appContext(): Application = ApplicationProvider.getApplicationContext()

    private fun registerUpiHandler(context: Context, packageName: String, activityName: String) {
        val shadowPm = shadowOf(context.packageManager)
        val info = ActivityInfo().apply {
            this.packageName = packageName
            this.name = activityName
            exported = true
        }
        val component = ComponentName(packageName, activityName)
        shadowPm.addOrUpdateActivity(info)
        shadowPm.addIntentFilterForActivity(
            component,
            IntentFilter(Intent.ACTION_VIEW).apply {
                addCategory(Intent.CATEGORY_DEFAULT)
                addDataScheme("upi")
                addDataAuthority("pay", null)
            }
        )
    }

    @Test
    fun `upi uri builder encodes exact payee id name currency and optional amount`() {
        val defaultUri = UpiSupportHelper.buildUpiUri()
        assertEquals("upi", defaultUri.scheme)
        assertEquals("pay", defaultUri.authority)
        assertEquals("6006029540@fam", defaultUri.getQueryParameter("pa"))
        assertEquals("Jahanzeb | neverleftdevs", defaultUri.getQueryParameter("pn"))
        assertEquals("INR", defaultUri.getQueryParameter("cu"))
        assertNull(defaultUri.getQueryParameter("am"))

        val withAmount = UpiSupportHelper.buildUpiUri(amountInr = 99)
        assertEquals("99.00", withAmount.getQueryParameter("am"))

        assertEquals(150, UpiSupportHelper.parseCustomAmount("150"))
        assertEquals(250, UpiSupportHelper.parseCustomAmount("₹250"))
        assertNull(UpiSupportHelper.parseCustomAmount("0"))
        assertNull(UpiSupportHelper.parseCustomAmount(""))
    }

    @Test
    fun `upi launcher handles installed app and missing app gracefully`() {
        val app = appContext()

        val unavailable = UpiSupportHelper.launchUpiApp(app, amountInr = 49)
        assertFalse(unavailable.launched)
        assertTrue(unavailable.feedbackMessage?.contains("6006029540@fam") == true)

        registerUpiHandler(app, "com.google.android.apps.nbu.paisa.user", "com.google.nbu.paisa.Main")
        val launched = UpiSupportHelper.launchUpiApp(app, amountInr = 199)
        assertTrue(launched.launched)
        assertEquals("199.00", launched.launchedIntent?.data?.getQueryParameter("am"))
        assertEquals("6006029540@fam", launched.launchedIntent?.data?.getQueryParameter("pa"))
    }

    @Test
    fun `filterReleasesForChangelog returns only stable releases in version range newest first`() {
        val releases = listOf(
            GitHubReleaseDto(
                tagName = "v1.0.0",
                name = "Initial Release",
                body = "- Initial release",
                htmlUrl = "https://github.com/neverleftdevs/DeviceInfo/releases/tag/v1.0.0",
                publishedAt = "2026-01-01T00:00:00Z"
            ),
            GitHubReleaseDto(
                tagName = "v1.1.0",
                name = "Updates Release",
                body = "- Added updates",
                htmlUrl = "https://github.com/neverleftdevs/DeviceInfo/releases/tag/v1.1.0",
                publishedAt = "2026-02-01T00:00:00Z"
            ),
            GitHubReleaseDto(
                tagName = "v1.1.1-rc1",
                name = "RC",
                body = "- Prerelease",
                htmlUrl = "https://github.com/neverleftdevs/DeviceInfo/releases/tag/v1.1.1-rc1",
                publishedAt = "2026-02-15T00:00:00Z",
                prerelease = true
            ),
            GitHubReleaseDto(
                tagName = "v1.1.1",
                name = "Polish & Speed Test",
                body = "### Highlights\n- Speed test\n- UPI support",
                htmlUrl = "https://github.com/neverleftdevs/DeviceInfo/releases/tag/v1.1.1",
                publishedAt = "2026-03-01T00:00:00Z"
            ),
            GitHubReleaseDto(
                tagName = "v1.2.0",
                name = "Future Release",
                body = "- Future",
                htmlUrl = "https://github.com/neverleftdevs/DeviceInfo/releases/tag/v1.2.0",
                publishedAt = "2026-04-01T00:00:00Z"
            )
        )

        val range = UpdateRepository.filterReleasesForChangelog(
            releases = releases,
            previousVersionName = "1.0.0",
            currentVersionName = "1.1.1"
        )
        assertEquals(listOf("1.1.1", "1.1.0"), range.map { it.versionName })

        val fallback = UpdateRepository.fallbackChangelogForVersion("1.1.1")
        assertEquals(1, fallback.size)
        assertEquals("v1.1.1", fallback.first().tagName)
    }

    @Test
    fun `whats new changelog dialog displays version range and triggers continue`() {
        var continued = false
        val state = ChangelogUiState.Loaded(
            entries = listOf(
                ChangelogEntry(
                    versionName = "1.1.1",
                    tagName = "v1.1.1",
                    releaseName = "DeviceInfo v1.1.1",
                    publishedAt = "2026-12-20T00:00:00Z",
                    body = "### Highlights\n- **Material 3** refresh button\n- UPI support section",
                    htmlUrl = UpdateRepository.GITHUB_RELEASES_URL
                )
            )
        )

        composeTestRule.setContent {
            DeviceInfoTheme(themeMode = ThemeMode.DARK, dynamicColor = false) {
                WhatsNewChangelogDialog(
                    state = state,
                    currentVersionName = "1.1.1",
                    previousVersionName = "1.1.0",
                    isReleaseFlow = true,
                    onRetry = {},
                    onPrimaryAction = { continued = true },
                    onDismiss = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("whats_new_changelog_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithText("v1.1.0 → v1.1.1").assertIsDisplayed()
        composeTestRule.onNodeWithText("Material 3 refresh button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("changelog_primary_button").performClick()
        assertTrue(continued)
    }

    @Test
    fun `upi support dialog copies id selects amount and falls back cleanly`() {
        val app = appContext()
        var copiedCount = 0
        var feedback: String? = null

        composeTestRule.setContent {
            DeviceInfoTheme(themeMode = ThemeMode.AMOLED, dynamicColor = false) {
                UpiSupportDialog(
                    isReleaseFlow = true,
                    onDismiss = {},
                    onCopiedUpiId = { copiedCount++ },
                    onFeedback = { feedback = it }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("upi_qr_image").assertIsDisplayed()
        composeTestRule.onNodeWithText("6006029540@fam").assertIsDisplayed()
        composeTestRule.onNodeWithTag("upi_copy_button").performClick()
        assertEquals(1, copiedCount)

        val clipboard = app.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        assertEquals("6006029540@fam", clipboard.primaryClip?.getItemAt(0)?.text?.toString())

        composeTestRule.onNodeWithTag("upi_amount_chip_99").performClick()
        composeTestRule.onNodeWithText("Open UPI App · ₹99").assertIsDisplayed()

        composeTestRule.onNodeWithTag("upi_amount_chip_custom").performClick()
        composeTestRule.onNodeWithTag("upi_custom_amount_input").performTextInput("250")
        composeTestRule.onNodeWithText("Open UPI App · ₹250").assertIsDisplayed()

        composeTestRule.onNodeWithTag("upi_open_app_button").performClick()
        assertNotNull(feedback)
        assertTrue(feedback!!.contains("6006029540@fam"))
    }

    @Test
    fun `settings and about screens expose changelog and upi support sections`() {
        var settingsChangelogClicks = 0
        var settingsSupportClicks = 0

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
                    onOpenChangelog = { settingsChangelogClicks++ },
                    onOpenSupport = { settingsSupportClicks++ }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("settings_screen_list")
            .performScrollToNode(hasTestTag("settings_changelog_row"))
        composeTestRule.onNodeWithTag("settings_changelog_row").performClick()
        assertEquals(1, settingsChangelogClicks)

        assertTrue(
            composeTestRule.onAllNodes(hasTestTag("settings_support_row"))
                .fetchSemanticsNodes().isEmpty()
        )
        assertEquals(0, settingsSupportClicks)
    }

    @Test
    fun `about screen displays support card and changelog row`() {
        val app = appContext()
        var changelogClicks = 0
        var qrClicks = 0

        composeTestRule.setContent {
            DeviceInfoTheme(themeMode = ThemeMode.DARK, dynamicColor = false) {
                AboutScreen(
                    onCopy = { _, _ -> },
                    onBack = {},
                    onOpenChangelog = { changelogClicks++ },
                    onOpenSupport = { qrClicks++ }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("about_screen_list")
            .performScrollToNode(hasTestTag("about_support_card"))
        composeTestRule.onNodeWithText("6006029540@fam").assertIsDisplayed()
        composeTestRule.onNodeWithTag("about_copy_upi_button").performClick()
        val clipboard = app.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        assertEquals("6006029540@fam", clipboard.primaryClip?.getItemAt(0)?.text?.toString())

        composeTestRule.onNodeWithTag("about_show_qr_button").performClick()
        assertEquals(1, qrClicks)

        composeTestRule.onNodeWithTag("about_screen_list")
            .performScrollToNode(hasTestTag("about_changelog_row"))
        composeTestRule.onNodeWithTag("about_changelog_row").performClick()
        assertEquals(1, changelogClicks)
    }

    @Test
    fun `first install chains changelog popup into upi support popup and marks version seen`() {
        val app = appContext()
        val settingsRepo = SettingsRepository(app)
        runBlocking { settingsRepo.markVersionSeen(0L, "") }
        val settingsVm = SettingsViewModel(settingsRepo)
        val deviceVm = DeviceInfoViewModel((app as DeviceInfoApplication).container.deviceInfoRepository)

        val mockInterceptor = Interceptor { chain ->
            val body = """
                [
                  {
                    "tag_name": "v${BuildConfig.VERSION_NAME}",
                    "name": "DeviceInfo v${BuildConfig.VERSION_NAME}",
                    "body": "### Highlights\n- Changelog test item",
                    "html_url": "https://github.com/neverleftdevs/DeviceInfo/releases",
                    "published_at": "2026-12-20T00:00:00Z",
                    "draft": false,
                    "prerelease": false,
                    "assets": []
                  }
                ]
            """.trimIndent()
            Response.Builder()
                .request(chain.request())
                .protocol(Protocol.HTTP_1_1)
                .code(200)
                .message("OK")
                .body(body.toResponseBody("application/json".toMediaType()))
                .build()
        }
        val updateRepo = UpdateRepository(
            context = app,
            baseApiUrl = "https://api.github.com/",
            extraInterceptor = mockInterceptor
        )
        val updateVm = UpdateViewModel(updateRepo)

        composeTestRule.setContent {
            DeviceInfoTheme(themeMode = ThemeMode.DARK, dynamicColor = false) {
                DeviceInfoApp(
                    widthSizeClass = WindowWidthSizeClass.Compact,
                    deviceInfoViewModel = deviceVm,
                    settingsViewModel = settingsVm,
                    updateViewModel = updateVm,
                    enableAutoReleasePopup = true
                )
            }
        }

        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule.onAllNodes(hasTestTag("whats_new_changelog_dialog"))
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("whats_new_changelog_dialog").assertIsDisplayed()

        // Tapping Continue advances directly to UPI Support popup
        composeTestRule.onNodeWithTag("changelog_primary_button").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule.onAllNodes(hasTestTag("upi_support_dialog"))
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("upi_support_dialog").assertIsDisplayed()

        composeTestRule.onNodeWithTag("upi_dismiss_button").performClick()
        composeTestRule.waitUntil(timeoutMillis = 10_000) {
            composeTestRule.waitForIdle()
            settingsVm.settings.value.lastSeenVersionCode >= BuildConfig.VERSION_CODE.toLong()
        }
        assertTrue(settingsVm.settings.value.lastSeenVersionCode >= BuildConfig.VERSION_CODE.toLong())
    }

    @Test
    fun `normal subsequent launch does not show changelog or upi popup`() {
        val app = appContext()
        val settingsRepo = SettingsRepository(app)
        runBlocking {
            settingsRepo.markVersionSeen(BuildConfig.VERSION_CODE.toLong(), BuildConfig.VERSION_NAME)
        }
        val settingsVm = SettingsViewModel(settingsRepo)
        val deviceVm = DeviceInfoViewModel((app as DeviceInfoApplication).container.deviceInfoRepository)
        val updateVm = UpdateViewModel(UpdateRepository(app))

        composeTestRule.setContent {
            DeviceInfoTheme(themeMode = ThemeMode.DARK, dynamicColor = false) {
                DeviceInfoApp(
                    widthSizeClass = WindowWidthSizeClass.Compact,
                    deviceInfoViewModel = deviceVm,
                    settingsViewModel = settingsVm,
                    updateViewModel = updateVm,
                    enableAutoReleasePopup = true
                )
            }
        }
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            settingsVm.hasLoadedSettings.value
        }
        composeTestRule.waitForIdle()

        assertTrue(
            composeTestRule.onAllNodes(hasTestTag("whats_new_changelog_dialog"))
                .fetchSemanticsNodes().isEmpty()
        )
        assertTrue(
            composeTestRule.onAllNodes(hasTestTag("upi_support_dialog"))
                .fetchSemanticsNodes().isEmpty()
        )
        assertTrue(
            composeTestRule.onAllNodes(hasTestTag("update_available_whats_new_dialog"))
                .fetchSemanticsNodes().isEmpty()
        )
    }

    @Test
    fun `update available whats new dialog displays version range release notes and triggers actions`() {
        var updateClicks = 0
        var dismissClicks = 0
        val release = ReleaseInfo(
            tagName = "v9.9.0",
            versionName = "9.9.0",
            releaseName = "Bonnet v9.9.0",
            publishedAt = "2027-01-02T12:00:00Z",
            body = "### Highlights\n- Live GPU telemetry upgrade\n- Faster thermal alerts",
            htmlUrl = "https://github.com/neverleftdevs/DeviceInfo/releases/tag/v9.9.0",
            apkDownloadUrl = "https://github.com/neverleftdevs/DeviceInfo/releases/download/v9.9.0/app-release.apk",
            apkFileName = "app-release.apk",
            apkSizeBytes = 12L * 1024L * 1024L,
            isPrerelease = false
        )

        composeTestRule.setContent {
            DeviceInfoTheme(themeMode = ThemeMode.DARK, dynamicColor = false) {
                UpdateAvailableWhatsNewDialog(
                    currentVersionName = "1.2.5",
                    release = release,
                    onUpdateNow = { updateClicks++ },
                    onDismiss = { dismissClicks++ }
                )
            }
        }

        composeTestRule.onNodeWithTag("update_available_whats_new_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithText("v1.2.5 → v9.9.0").assertIsDisplayed()
        composeTestRule.onNodeWithText("Live GPU telemetry upgrade").assertIsDisplayed()

        composeTestRule.onNodeWithTag("update_popup_confirm_button").performClick()
        composeTestRule.onNodeWithTag("update_popup_later_button").performClick()

        assertEquals(1, updateClicks)
        assertEquals(1, dismissClicks)
    }

    @Test
    fun `entering app automatically checks github release and shows whats new popup then navigates on update`() {
        val app = appContext()
        val settingsRepo = SettingsRepository(app)
        try {
            runBlocking {
                settingsRepo.setAutoCheckUpdates(false)
                settingsRepo.setUpdateNotificationsEnabled(false)
                settingsRepo.completeWelcome(BuildConfig.VERSION_CODE.toLong(), BuildConfig.VERSION_NAME)
                settingsRepo.markVersionSeen(BuildConfig.VERSION_CODE.toLong(), BuildConfig.VERSION_NAME)
            }
            val settingsVm = SettingsViewModel(settingsRepo)
            val deviceVm = DeviceInfoViewModel((app as DeviceInfoApplication).container.deviceInfoRepository)

            val mockInterceptor = Interceptor { chain ->
                val body = """
                    [
                      {
                        "tag_name": "v99.0.0",
                        "name": "Bonnet v99.0.0",
                        "body": "### What's New\n- Remote update popup on app entry",
                        "html_url": "https://github.com/neverleftdevs/DeviceInfo/releases/tag/v99.0.0",
                        "published_at": "2027-01-02T12:00:00Z",
                        "draft": false,
                        "prerelease": false,
                        "assets": [
                          {
                            "name": "Bonnet-v99.0.0.apk",
                            "browser_download_url": "https://github.com/neverleftdevs/DeviceInfo/releases/download/v99.0.0/Bonnet-v99.0.0.apk",
                            "size": 10485760
                          }
                        ]
                      }
                    ]
                """.trimIndent()
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body(body.toResponseBody("application/json".toMediaType()))
                    .build()
            }
            val updateRepo = UpdateRepository(
                context = app,
                baseApiUrl = "https://api.github.com/",
                extraInterceptor = mockInterceptor
            )
            val updateVm = UpdateViewModel(updateRepo)

            composeTestRule.setContent {
                DeviceInfoTheme(themeMode = ThemeMode.DARK, dynamicColor = false) {
                    DeviceInfoApp(
                        widthSizeClass = WindowWidthSizeClass.Compact,
                        deviceInfoViewModel = deviceVm,
                        settingsViewModel = settingsVm,
                        updateViewModel = updateVm,
                        enableAutoReleasePopup = true
                    )
                }
            }

            composeTestRule.waitUntil(timeoutMillis = 5_000) {
                composeTestRule.onAllNodes(hasTestTag("update_available_whats_new_dialog"))
                    .fetchSemanticsNodes().isNotEmpty()
            }
            composeTestRule.onNodeWithTag("update_available_whats_new_dialog").assertIsDisplayed()
            composeTestRule.onNodeWithText("Remote update popup on app entry").assertIsDisplayed()

            composeTestRule.onNodeWithTag("update_popup_confirm_button").performClick()
            composeTestRule.waitUntil(timeoutMillis = 5_000) {
                composeTestRule.onAllNodes(hasTestTag("updates_screen_list"))
                    .fetchSemanticsNodes().isNotEmpty()
            }
            composeTestRule.onNodeWithTag("updates_screen_list").assertIsDisplayed()
            composeTestRule.onNodeWithText("In-App Updates").assertIsDisplayed()
        } finally {
            runBlocking {
                settingsRepo.setUpdateNotificationsEnabled(true)
            }
        }
    }

    @Test
    fun `update popup later button dismisses dialog for the current session`() {
        val app = appContext()
        val settingsRepo = SettingsRepository(app)
        try {
            runBlocking {
                settingsRepo.setAutoCheckUpdates(false)
                settingsRepo.setUpdateNotificationsEnabled(false)
                settingsRepo.completeWelcome(BuildConfig.VERSION_CODE.toLong(), BuildConfig.VERSION_NAME)
                settingsRepo.markVersionSeen(BuildConfig.VERSION_CODE.toLong(), BuildConfig.VERSION_NAME)
            }
            val settingsVm = SettingsViewModel(settingsRepo)
            val deviceVm = DeviceInfoViewModel((app as DeviceInfoApplication).container.deviceInfoRepository)

            val mockInterceptor = Interceptor { chain ->
                val body = """
                    [
                      {
                        "tag_name": "v99.1.0",
                        "name": "Bonnet v99.1.0",
                        "body": "### What's New\n- Dismissible update release popup",
                        "html_url": "https://github.com/neverleftdevs/DeviceInfo/releases/tag/v99.1.0",
                        "published_at": "2027-01-02T12:00:00Z",
                        "draft": false,
                        "prerelease": false,
                        "assets": []
                      }
                    ]
                """.trimIndent()
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body(body.toResponseBody("application/json".toMediaType()))
                    .build()
            }
            val updateRepo = UpdateRepository(
                context = app,
                baseApiUrl = "https://api.github.com/",
                extraInterceptor = mockInterceptor
            )
            val updateVm = UpdateViewModel(updateRepo)

            composeTestRule.setContent {
                DeviceInfoTheme(themeMode = ThemeMode.DARK, dynamicColor = false) {
                    DeviceInfoApp(
                        widthSizeClass = WindowWidthSizeClass.Compact,
                        deviceInfoViewModel = deviceVm,
                        settingsViewModel = settingsVm,
                        updateViewModel = updateVm,
                        enableAutoReleasePopup = true
                    )
                }
            }

            composeTestRule.waitUntil(timeoutMillis = 5_000) {
                composeTestRule.onAllNodes(hasTestTag("update_available_whats_new_dialog"))
                    .fetchSemanticsNodes().isNotEmpty()
            }
            composeTestRule.onNodeWithTag("update_popup_later_button").performClick()
            composeTestRule.waitUntil(timeoutMillis = 5_000) {
                composeTestRule.onAllNodes(hasTestTag("update_available_whats_new_dialog"))
                    .fetchSemanticsNodes().isEmpty()
            }
            assertTrue(
                composeTestRule.onAllNodes(hasTestTag("update_available_whats_new_dialog"))
                    .fetchSemanticsNodes().isEmpty()
            )
        } finally {
            runBlocking {
                settingsRepo.setUpdateNotificationsEnabled(true)
            }
        }
    }
}
