package com.example

import android.Manifest
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.app.job.JobScheduler
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.data.repository.SettingsRepository
import com.example.data.update.UpdateCheckScheduler
import com.example.data.update.UpdateNotificationManager
import com.example.model.AppSettings
import com.example.model.ReleaseInfo
import com.example.model.Sha256Source
import com.example.model.ThemeMode
import com.example.model.UpdateChannel
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.DeviceInfoTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class UpdateNotificationFeatureTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var app: Application

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        File(app.filesDir, "datastore").deleteRecursively()
        app.getSystemService(NotificationManager::class.java)?.cancelAll()
        app.getSystemService(JobScheduler::class.java)?.cancelAll()
    }

    @After
    fun tearDown() {
        File(app.filesDir, "datastore").deleteRecursively()
        app.getSystemService(NotificationManager::class.java)?.cancelAll()
        app.getSystemService(JobScheduler::class.java)?.cancelAll()
    }

    private fun sampleRelease(
        tag: String = "v1.3.0",
        version: String = "1.3.0",
        isPrerelease: Boolean = false
    ): ReleaseInfo = ReleaseInfo(
        tagName = tag,
        versionName = version,
        releaseName = "Bonnet $tag",
        publishedAt = "2026-12-23T03:00:00Z",
        body = "Seamless performance improvements",
        htmlUrl = "https://github.com/neverleftdevs/DeviceInfo/releases/tag/$tag",
        apkDownloadUrl = "https://github.com/neverleftdevs/DeviceInfo/releases/download/$tag/Bonnet-$tag.apk",
        apkFileName = "Bonnet-$tag.apk",
        apkSizeBytes = 7_500_000L,
        expectedSha256 = "abc123",
        isPrerelease = isPrerelease,
        sha256Source = Sha256Source.GITHUB_NATIVE_DIGEST
    )

    @Test
    fun `SettingsRepository defaults updateNotificationsEnabled true and persists notification metadata`() =
        runBlocking {
            val repo = SettingsRepository(app)
            val initial = repo.settingsFlow.first()
            assertTrue(initial.updateNotificationsEnabled)
            assertNull(initial.lastNotifiedUpdateTag)
            assertFalse(initial.hasRequestedNotificationPermission)

            repo.markNotificationPermissionRequested()
            repo.markUpdateNotified("v1.3.0")
            repo.setUpdateNotificationsEnabled(false)

            val updated = repo.settingsFlow.first()
            assertFalse(updated.updateNotificationsEnabled)
            assertEquals("v1.3.0", updated.lastNotifiedUpdateTag)
            assertTrue(updated.hasRequestedNotificationPermission)
        }

    @Test
    fun `shouldNotifyForRelease enforces strict stable channel isolation and deduplicates tags`() {
        val stableNewer = sampleRelease(tag = "v1.3.0", version = "1.3.0", isPrerelease = false)
        val prereleaseNewer = sampleRelease(tag = "v1.4.0-beta.1", version = "1.4.0-beta.1", isPrerelease = true)
        val stableSame = sampleRelease(tag = "v1.2.1", version = "1.2.1", isPrerelease = false)

        // Stable channel must NEVER notify on pre-releases.
        assertFalse(
            UpdateNotificationManager.shouldNotifyForRelease(
                release = prereleaseNewer,
                currentVersionName = "1.2.1",
                channel = UpdateChannel.STABLE,
                notificationsEnabled = true,
                lastNotifiedTag = null
            )
        )

        // Stable channel notifies on newer stable releases.
        assertTrue(
            UpdateNotificationManager.shouldNotifyForRelease(
                release = stableNewer,
                currentVersionName = "1.2.1",
                channel = UpdateChannel.STABLE,
                notificationsEnabled = true,
                lastNotifiedTag = null
            )
        )

        // Pre-release channel notifies on newer pre-releases and stable releases.
        assertTrue(
            UpdateNotificationManager.shouldNotifyForRelease(
                release = prereleaseNewer,
                currentVersionName = "1.2.1",
                channel = UpdateChannel.PRERELEASE,
                notificationsEnabled = true,
                lastNotifiedTag = null
            )
        )
        assertTrue(
            UpdateNotificationManager.shouldNotifyForRelease(
                release = stableNewer,
                currentVersionName = "1.2.1",
                channel = UpdateChannel.PRERELEASE,
                notificationsEnabled = true,
                lastNotifiedTag = null
            )
        )

        // Same or older version is never notified.
        assertFalse(
            UpdateNotificationManager.shouldNotifyForRelease(
                release = stableSame,
                currentVersionName = "1.2.1",
                channel = UpdateChannel.STABLE,
                notificationsEnabled = true,
                lastNotifiedTag = null
            )
        )

        // Disabled notifications are suppressed.
        assertFalse(
            UpdateNotificationManager.shouldNotifyForRelease(
                release = stableNewer,
                currentVersionName = "1.2.1",
                channel = UpdateChannel.STABLE,
                notificationsEnabled = false,
                lastNotifiedTag = null
            )
        )

        // Already notified tag is deduplicated.
        assertFalse(
            UpdateNotificationManager.shouldNotifyForRelease(
                release = stableNewer,
                currentVersionName = "1.2.1",
                channel = UpdateChannel.STABLE,
                notificationsEnabled = true,
                lastNotifiedTag = "v1.3.0"
            )
        )
    }

    @Test
    fun `notifyUpdateAvailable creates channel, posts notification with Updates intent, and respects permission`() {
        val stableRelease = sampleRelease(tag = "v1.3.0", version = "1.3.0", isPrerelease = false)
        val notificationManager = app.getSystemService(NotificationManager::class.java)!!
        val shadowNotificationManager = Shadows.shadowOf(notificationManager)

        // Without POST_NOTIFICATIONS on Android 13+ (SDK 36), posting returns false.
        assertFalse(UpdateNotificationManager.hasNotificationPermission(app))
        assertFalse(UpdateNotificationManager.notifyUpdateAvailable(app, stableRelease))
        assertTrue(shadowNotificationManager.allNotifications.isEmpty())

        // Grant POST_NOTIFICATIONS and verify channel + posted notification.
        Shadows.shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        assertTrue(UpdateNotificationManager.hasNotificationPermission(app))
        assertTrue(UpdateNotificationManager.notifyUpdateAvailable(app, stableRelease))

        assertNotNull(notificationManager.getNotificationChannel(UpdateNotificationManager.CHANNEL_ID))
        val posted = shadowNotificationManager.getNotification(UpdateNotificationManager.NOTIFICATION_ID)
        assertNotNull(posted)
        val title = posted.extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = posted.extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        assertTrue(title.contains("1.3.0"))
        assertTrue(text.contains("Update Bonnet", ignoreCase = true))
        assertNotNull(posted.contentIntent)
        val savedIntent = Shadows.shadowOf(posted.contentIntent).savedIntent
        assertTrue(savedIntent.getBooleanExtra(UpdateNotificationManager.EXTRA_OPEN_UPDATES, false))
    }

    @Test
    fun `UpdateCheckScheduler schedules and cancels periodic update job`() {
        val scheduler = app.getSystemService(JobScheduler::class.java)!!
        assertNull(scheduler.getPendingJob(UpdateCheckScheduler.JOB_ID))

        UpdateCheckScheduler.syncSchedule(app, enabled = true)
        val scheduled = scheduler.getPendingJob(UpdateCheckScheduler.JOB_ID)
        assertNotNull(scheduled)

        UpdateCheckScheduler.syncSchedule(app, enabled = false)
        assertNull(scheduler.getPendingJob(UpdateCheckScheduler.JOB_ID))
    }

    @Test
    fun `SettingsScreen displays update notifications switch and toggles callback`() {
        var notificationsEnabled = true

        composeTestRule.setContent {
            DeviceInfoTheme(themeMode = ThemeMode.DARK, dynamicColor = false) {
                SettingsScreen(
                    settings = AppSettings(
                        updateChannel = UpdateChannel.STABLE,
                        updateNotificationsEnabled = notificationsEnabled
                    ),
                    hasUpdateBadge = false,
                    onSelectTheme = {},
                    onToggleDynamicColor = {},
                    onToggleAutoCheckUpdates = {},
                    onRefreshAll = {},
                    onOpenUpdates = {},
                    onOpenAbout = {},
                    onBack = {},
                    hasNotificationPermission = true,
                    onToggleUpdateNotifications = { notificationsEnabled = it }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("settings_screen_list")
            .performScrollToNode(hasTestTag("update_notifications_switch"))
        composeTestRule.onNodeWithTag("update_notifications_switch")
            .assertIsDisplayed()
            .assertIsOn()
        composeTestRule.onNodeWithText("Notify when a new stable release is available")
            .assertIsDisplayed()

        composeTestRule.onNodeWithTag("update_notifications_switch").performClick()
        composeTestRule.waitForIdle()
        assertFalse(notificationsEnabled)
    }

    @Test
    fun `SettingsScreen shows off state when permission denied`() {
        composeTestRule.setContent {
            DeviceInfoTheme(themeMode = ThemeMode.DARK, dynamicColor = false) {
                SettingsScreen(
                    settings = AppSettings(
                        updateChannel = UpdateChannel.PRERELEASE,
                        updateNotificationsEnabled = true
                    ),
                    hasUpdateBadge = false,
                    onSelectTheme = {},
                    onToggleDynamicColor = {},
                    onToggleAutoCheckUpdates = {},
                    onRefreshAll = {},
                    onOpenUpdates = {},
                    onOpenAbout = {},
                    onBack = {},
                    hasNotificationPermission = false,
                    onToggleUpdateNotifications = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("settings_screen_list")
            .performScrollToNode(hasTestTag("update_notifications_switch"))
        composeTestRule.onNodeWithTag("update_notifications_switch")
            .assertIsDisplayed()
            .assertIsOff()
        composeTestRule.onNodeWithText("Notification permission required to alert you when an update is released")
            .assertIsDisplayed()
    }
}
