package com.example

import android.content.Context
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
import com.example.data.repository.UpdateRepository
import com.example.data.update.GitHubReleaseDto
import com.example.model.AppSettings
import com.example.model.ReleaseInfo
import com.example.model.Sha256Source
import com.example.model.ThemeMode
import com.example.model.UpdateChannel
import com.example.model.UpdateUiState
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.UpdateScreen
import com.example.ui.theme.DeviceInfoTheme
import com.example.util.VersionComparator
import com.example.viewmodel.UpdateViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.security.MessageDigest

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class UpdateChannelFeatureTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        Dispatchers.setMain(testDispatcher)
        File(context.filesDir, "datastore").deleteRecursively()
        File(context.cacheDir, "updates").deleteRecursively()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        File(context.filesDir, "datastore").deleteRecursively()
        File(context.cacheDir, "updates").deleteRecursively()
    }

    private fun sha256Hex(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256")
            .digest(bytes)
            .joinToString("") { "%02x".format(it) }

    @Test
    fun `SettingsRepository defaults to STABLE update channel and persists PRERELEASE`() = runBlocking {
        val repo = SettingsRepository(context)
        assertEquals(UpdateChannel.STABLE, repo.settingsFlow.first().updateChannel)

        repo.setUpdateChannel(UpdateChannel.PRERELEASE)
        assertEquals(UpdateChannel.PRERELEASE, repo.settingsFlow.first().updateChannel)

        repo.setUpdateChannel(UpdateChannel.STABLE)
        assertEquals(UpdateChannel.STABLE, repo.settingsFlow.first().updateChannel)
    }

    @Test
    fun `VersionComparator compares SemVer prerelease and stable versions accurately`() {
        assertTrue(VersionComparator.compare("v1.2.2-beta.1", "1.2.1") > 0)
        assertTrue(VersionComparator.compare("v1.2.2-beta.2", "1.2.2-beta.1") > 0)
        assertTrue(VersionComparator.compare("v1.2.2-rc.1", "1.2.2-beta.9") > 0)
        assertTrue(VersionComparator.compare("v1.2.2", "1.2.2-rc.1") > 0)
        assertTrue(VersionComparator.compare("v1.2.2-rc.1", "1.2.2") < 0)
        assertEquals(0, VersionComparator.compare("v1.2.2-beta.1", "1.2.2-beta.1"))
    }

    @Test
    fun `UpdateRepository and UpdateViewModel fetch prerelease APK only when PRERELEASE channel selected`() =
        runTest(testDispatcher) {
            val prereleaseApk = "bonnet-v9.9.0-beta.1".toByteArray()
            val prereleaseSha = sha256Hex(prereleaseApk)
            val stableApk = "bonnet-v1.2.1".toByteArray()
            val stableSha = sha256Hex(stableApk)

            val releasesJson = """
                [
                  {
                    "tag_name": "v9.9.0-beta.1",
                    "name": "Bonnet v9.9.0 Beta 1",
                    "body": "Pre-release notes",
                    "html_url": "https://github.com/neverleftdevs/DeviceInfo/releases/tag/v9.9.0-beta.1",
                    "published_at": "2026-12-23T01:00:00Z",
                    "draft": false,
                    "prerelease": true,
                    "assets": [
                      {
                        "name": "Bonnet-v9.9.0-beta.1.apk",
                        "size": ${prereleaseApk.size},
                        "content_type": "application/vnd.android.package-archive",
                        "digest": "sha256:$prereleaseSha",
                        "browser_download_url": "https://github.com/neverleftdevs/DeviceInfo/releases/download/v9.9.0-beta.1/Bonnet-v9.9.0-beta.1.apk"
                      }
                    ]
                  },
                  {
                    "tag_name": "v1.2.1",
                    "name": "Bonnet v1.2.1",
                    "body": "Stable notes",
                    "html_url": "https://github.com/neverleftdevs/DeviceInfo/releases/tag/v1.2.1",
                    "published_at": "2026-12-20T01:00:00Z",
                    "draft": false,
                    "prerelease": false,
                    "assets": [
                      {
                        "name": "Bonnet-v1.2.1.apk",
                        "size": ${stableApk.size},
                        "content_type": "application/vnd.android.package-archive",
                        "digest": "sha256:$stableSha",
                        "browser_download_url": "https://github.com/neverleftdevs/DeviceInfo/releases/download/v1.2.1/Bonnet-v1.2.1.apk"
                      }
                    ]
                  }
                ]
            """.trimIndent()

            val repo = UpdateRepository(
                context = context,
                baseApiUrl = "https://api.github.com/",
                extraInterceptor = Interceptor { chain ->
                    val req = chain.request()
                    val url = req.url.toString()
                    when {
                        url.endsWith("/releases") -> Response.Builder()
                            .request(req)
                            .protocol(Protocol.HTTP_1_1)
                            .code(200)
                            .message("OK")
                            .body(releasesJson.toResponseBody("application/json".toMediaType()))
                            .build()
                        else -> error("Unexpected request: $url")
                    }
                },
                signatureVerifier = { _, _ -> true },
                installPermissionChecker = { true },
                ioDispatcher = testDispatcher
            )

            val stableRelease = repo.fetchLatestRelease(UpdateChannel.STABLE).getOrThrow()
            assertNotNull(stableRelease)
            assertEquals("1.2.1", stableRelease!!.versionName)
            assertFalse(stableRelease.isPrerelease)

            val preRelease = repo.fetchLatestRelease(UpdateChannel.PRERELEASE).getOrThrow()
            assertNotNull(preRelease)
            assertEquals("9.9.0-beta.1", preRelease!!.versionName)
            assertTrue(preRelease.isPrerelease)
            org.junit.Assert.assertNull(preRelease.expectedSha256)

            val vm = UpdateViewModel(repo)
            vm.checkForUpdates(channel = UpdateChannel.STABLE)
            val stableDeadline = System.currentTimeMillis() + 5_000L
            while (vm.uiState.value !is UpdateUiState.UpToDate &&
                System.currentTimeMillis() < stableDeadline
            ) {
                advanceUntilIdle()
                if (vm.uiState.value is UpdateUiState.Error) break
                Thread.sleep(15)
            }
            assertTrue("Expected UpToDate but got ${vm.uiState.value}", vm.uiState.value is UpdateUiState.UpToDate)

            vm.checkForUpdates(channel = UpdateChannel.PRERELEASE)
            val preDeadline = System.currentTimeMillis() + 5_000L
            while (vm.uiState.value !is UpdateUiState.UpdateAvailable &&
                System.currentTimeMillis() < preDeadline
            ) {
                advanceUntilIdle()
                if (vm.uiState.value is UpdateUiState.Error) break
                Thread.sleep(15)
            }
            val available = vm.uiState.value as UpdateUiState.UpdateAvailable
            assertEquals("9.9.0-beta.1", available.release.versionName)
            assertTrue(available.release.isPrerelease)
        }

    @Test
    fun `filterReleasesForChangelog respects PRERELEASE channel`() {
        val releases = listOf(
            GitHubReleaseDto(
                tagName = "v1.3.0-beta.1",
                name = "Beta",
                body = "Beta changelog",
                htmlUrl = "https://example.com/beta",
                publishedAt = "2026-12-23T00:00:00Z",
                draft = false,
                prerelease = true
            ),
            GitHubReleaseDto(
                tagName = "v1.2.1",
                name = "Stable",
                body = "Stable changelog",
                htmlUrl = "https://example.com/stable",
                publishedAt = "2026-12-20T00:00:00Z",
                draft = false,
                prerelease = false
            )
        )

        val stableEntries = UpdateRepository.filterReleasesForChangelog(
            releases = releases,
            previousVersionName = null,
            currentVersionName = "1.2.1",
            showAllWhenEmptyPrevious = true,
            channel = UpdateChannel.STABLE
        )
        assertEquals(listOf("1.2.1"), stableEntries.map { it.versionName })

        val prereleaseEntries = UpdateRepository.filterReleasesForChangelog(
            releases = releases,
            previousVersionName = null,
            currentVersionName = "1.2.1",
            showAllWhenEmptyPrevious = true,
            channel = UpdateChannel.PRERELEASE
        )
        assertEquals(listOf("1.3.0-beta.1", "1.2.1"), prereleaseEntries.map { it.versionName })
    }

    @Test
    fun `SettingsScreen renders update channel selector and switches channel`() {
        var selectedChannel = UpdateChannel.STABLE

        composeTestRule.setContent {
            DeviceInfoTheme(themeMode = ThemeMode.DARK, dynamicColor = false) {
                SettingsScreen(
                    settings = AppSettings(updateChannel = selectedChannel),
                    hasUpdateBadge = false,
                    onSelectTheme = {},
                    onToggleDynamicColor = {},
                    onToggleAutoCheckUpdates = {},
                    onRefreshAll = {},
                    onOpenUpdates = {},
                    onOpenAbout = {},
                    onBack = {},
                    onSelectUpdateChannel = { selectedChannel = it }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("settings_screen_list")
            .performScrollToNode(hasTestTag("update_channel_option_stable"))
        composeTestRule.onNodeWithTag("update_channel_option_stable")
            .assertIsDisplayed()
            .assertIsSelected()
        composeTestRule.onNodeWithTag("settings_screen_list")
            .performScrollToNode(hasTestTag("update_channel_option_prerelease"))
        composeTestRule.onNodeWithTag("update_channel_option_prerelease")
            .assertIsDisplayed()
            .performClick()
        composeTestRule.waitForIdle()

        assertEquals(UpdateChannel.PRERELEASE, selectedChannel)
    }

    @Test
    fun `UpdateScreen displays channel selector and Pre-release badge for prerelease build`() {
        var channel = UpdateChannel.PRERELEASE
        val prerelease = ReleaseInfo(
            tagName = "v1.3.0-beta.1",
            versionName = "1.3.0-beta.1",
            releaseName = "Bonnet v1.3.0 Beta 1",
            publishedAt = "2026-12-23T01:00:00Z",
            body = "Beta features",
            htmlUrl = "https://github.com/neverleftdevs/DeviceInfo/releases/tag/v1.3.0-beta.1",
            apkDownloadUrl = "https://github.com/neverleftdevs/DeviceInfo/releases/download/v1.3.0-beta.1/Bonnet.apk",
            apkFileName = "Bonnet-v1.3.0-beta.1.apk",
            apkSizeBytes = 8_000_000L,
            expectedSha256 = "abc123",
            isPrerelease = true,
            sha256Source = Sha256Source.GITHUB_NATIVE_DIGEST
        )

        composeTestRule.setContent {
            DeviceInfoTheme(themeMode = ThemeMode.LIGHT, dynamicColor = false) {
                UpdateScreen(
                    uiState = UpdateUiState.UpdateAvailable(
                        currentVersion = "1.2.1",
                        release = prerelease
                    ),
                    onCheckForUpdates = {},
                    onDownloadAndVerify = {},
                    onRefreshInstallPermission = {},
                    onBack = {},
                    updateChannel = channel,
                    onSelectUpdateChannel = { channel = it }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("updates_screen_list")
            .performScrollToNode(hasTestTag("updates_channel_option_prerelease"))
        composeTestRule.onNodeWithTag("updates_channel_option_prerelease")
            .assertIsDisplayed()
            .assertIsSelected()
        composeTestRule.onNodeWithTag("updates_screen_list")
            .performScrollToNode(hasTestTag("updates_prerelease_badge"))
        composeTestRule.onNodeWithTag("updates_prerelease_badge").assertIsDisplayed()
        composeTestRule.onNodeWithTag("updates_screen_list")
            .performScrollToNode(hasTestTag("updates_channel_option_stable"))
        composeTestRule.onNodeWithTag("updates_channel_option_stable").performClick()
        composeTestRule.waitForIdle()

        assertEquals(UpdateChannel.STABLE, channel)
    }
}
