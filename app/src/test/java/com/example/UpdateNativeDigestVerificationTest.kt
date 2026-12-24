package com.example

import android.app.Application
import android.content.Context
import android.content.Intent
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import com.example.data.repository.UpdateRepository
import com.example.data.update.GitHubAssetDto
import com.example.data.update.GitHubReleaseDto
import com.example.model.ReleaseInfo
import com.example.model.Sha256Source
import com.example.model.UpdateUiState
import com.example.ui.screens.UpdateScreen
import com.example.ui.theme.DeviceInfoTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class UpdateNativeDigestVerificationTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        Dispatchers.setMain(testDispatcher)
        File(context.cacheDir, "updates").deleteRecursively()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        File(context.cacheDir, "updates").deleteRecursively()
    }

    private fun createInterceptorRepository(
        extraInterceptor: Interceptor,
        signatureVerifier: (Context, File) -> Boolean = { _, _ -> false },
        installPermissionChecker: (Context) -> Boolean = { true }
    ): UpdateRepository {
        return UpdateRepository(
            context = context,
            baseApiUrl = "https://api.github.com/",
            extraInterceptor = extraInterceptor,
            signatureVerifier = signatureVerifier,
            installPermissionChecker = installPermissionChecker,
            ioDispatcher = testDispatcher
        )
    }

    private fun jsonResponse(request: okhttp3.Request, body: String, code: Int = 200): Response {
        return Response.Builder()
            .request(request)
            .protocol(Protocol.HTTP_1_1)
            .code(code)
            .message(if (code == 200) "OK" else "Error")
            .body(body.toResponseBody("application/json".toMediaType()))
            .build()
    }

    private fun binaryResponse(request: okhttp3.Request, bytes: ByteArray): Response {
        return Response.Builder()
            .request(request)
            .protocol(Protocol.HTTP_1_1)
            .code(200)
            .message("OK")
            .body(bytes.toResponseBody("application/vnd.android.package-archive".toMediaType()))
            .build()
    }

    @Test
    fun `mapRelease skips sha256 resolution and makes no sidecar network calls`() = runTest(testDispatcher) {
        val requestedUrls = mutableListOf<String>()
        val releaseJson = """
            [
              {
                "tag_name": "v1.2.0",
                "name": "Bonnet v1.2.0",
                "body": "Release without SHA-256 verification.",
                "html_url": "https://github.com/neverleftdevs/DeviceInfo/releases/tag/v1.2.0",
                "published_at": "2026-06-01T10:00:00Z",
                "draft": false,
                "prerelease": false,
                "assets": [
                  {
                    "name": "Bonnet-v1.2.0.apk",
                    "size": 1024,
                    "content_type": "application/vnd.android.package-archive",
                    "browser_download_url": "https://github.com/neverleftdevs/DeviceInfo/releases/download/v1.2.0/Bonnet-v1.2.0.apk",
                    "digest": null
                  },
                  {
                    "name": "Bonnet-v1.2.0.apk.sha256",
                    "size": 90,
                    "browser_download_url": "https://github.com/neverleftdevs/DeviceInfo/releases/download/v1.2.0/Bonnet-v1.2.0.apk.sha256"
                  }
                ]
              }
            ]
        """.trimIndent()

        val repo = createInterceptorRepository(
            extraInterceptor = Interceptor { chain ->
                val url = chain.request().url.toString()
                requestedUrls += url
                when {
                    url.endsWith("/releases") -> jsonResponse(chain.request(), releaseJson)
                    else -> error("Sidecar checksum must not be fetched: $url")
                }
            }
        )

        val release = repo.fetchLatestStableRelease().getOrThrow()
        assertNotNull(release)
        assertNull(release!!.expectedSha256)
        assertEquals(Sha256Source.NONE, release.sha256Source)
        assertNull(release.checksumResolutionError)
        assertEquals(1, requestedUrls.size)
    }

    @Test
    fun `downloadAndVerifyApk skips sha256 and signature checks and prepares apk directly`() = runTest(testDispatcher) {
        val apkBytes = "direct-install-apk-bytes".toByteArray()
        var signingVerifierInvoked = false
        val stages = mutableListOf<String>()

        val dto = GitHubReleaseDto(
            tagName = "v9.9.0",
            name = "Bonnet v9.9.0",
            body = "Direct install release",
            htmlUrl = "https://github.com/neverleftdevs/DeviceInfo/releases/tag/v9.9.0",
            publishedAt = "2026-07-01T12:00:00Z",
            draft = false,
            prerelease = false,
            assets = listOf(
                GitHubAssetDto(
                    name = "Bonnet-v9.9.0.apk",
                    size = apkBytes.size.toLong(),
                    browserDownloadUrl = "https://github.com/neverleftdevs/DeviceInfo/releases/download/v9.9.0/Bonnet-v9.9.0.apk",
                    digest = "sha256:${"0".repeat(64)}"
                )
            )
        )

        val repo = createInterceptorRepository(
            extraInterceptor = Interceptor { chain ->
                val url = chain.request().url.toString()
                if (url.endsWith(".apk")) {
                    binaryResponse(chain.request(), apkBytes)
                } else {
                    error("Unexpected URL: $url")
                }
            },
            signatureVerifier = { _, _ ->
                signingVerifierInvoked = true
                false
            }
        )

        val release = repo.mapRelease(dto)
        val result = repo.downloadAndVerifyApk(
            release = release,
            onProgress = { _, _, _ -> },
            onStage = { stages += it }
        )

        assertTrue("Expected direct download success without SHA-256 or signature gate", result.isSuccess)
        val downloaded = result.getOrThrow()
        assertFalse("Signature verifier must not be invoked", signingVerifierInvoked)
        assertTrue("Verification stages must not run", stages.isEmpty())
        assertTrue(downloaded.apkFile.exists())
        assertEquals(apkBytes.size.toLong(), downloaded.apkFile.length())
        assertFalse(downloaded.checksumMatched)
        assertFalse(downloaded.signatureMatched)
        assertEquals("", downloaded.computedSha256)
    }

    @Test
    fun `viewmodel transitions directly from Downloading to ReadyToInstall without Verifying`() = runTest(testDispatcher) {
        val apkBytes = "bonnet-v9.9.0-direct-apk".toByteArray()
        val releaseJson = """
            [
              {
                "tag_name": "v9.9.0",
                "name": "Bonnet v9.9.0",
                "body": "Direct install",
                "html_url": "https://github.com/neverleftdevs/DeviceInfo/releases/tag/v9.9.0",
                "published_at": "2026-07-01T12:00:00Z",
                "draft": false,
                "prerelease": false,
                "assets": [
                  {
                    "name": "Bonnet-v9.9.0.apk",
                    "size": ${apkBytes.size},
                    "browser_download_url": "https://github.com/neverleftdevs/DeviceInfo/releases/download/v9.9.0/Bonnet-v9.9.0.apk",
                    "digest": null
                  }
                ]
              }
            ]
        """.trimIndent()

        val repo = createInterceptorRepository(
            extraInterceptor = Interceptor { chain ->
                val url = chain.request().url.toString()
                when {
                    url.endsWith("/releases") -> jsonResponse(chain.request(), releaseJson)
                    url.endsWith("/Bonnet-v9.9.0.apk") -> binaryResponse(chain.request(), apkBytes)
                    else -> error("Unexpected request: $url")
                }
            }
        )

        val vm = com.example.viewmodel.UpdateViewModel(repo)
        vm.checkForUpdates(silent = false)
        repeat(300) {
            advanceUntilIdle()
            if (vm.uiState.value !is UpdateUiState.Checking) return@repeat
            Thread.sleep(10)
        }
        advanceUntilIdle()

        val available = vm.uiState.value as? UpdateUiState.UpdateAvailable
            ?: error("Expected UpdateAvailable, got ${vm.uiState.value}")

        vm.downloadAndVerify(available.release)
        repeat(300) {
            advanceUntilIdle()
            if (vm.uiState.value !is UpdateUiState.Downloading) return@repeat
            Thread.sleep(10)
        }
        advanceUntilIdle()

        val ready = vm.uiState.value as? UpdateUiState.ReadyToInstall
            ?: error("Expected ReadyToInstall, got ${vm.uiState.value}")
        assertTrue(File(ready.apkPath).exists())
        assertTrue(ready.canRequestInstall)
    }

    @Test
    fun `UpdateScreen launches Android package installer directly when ReadyToInstall`() {
        val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
        val apkFile = File(updatesDir, "Bonnet-v9.9.0.apk").apply {
            writeBytes("apk-payload".toByteArray())
        }
        val release = ReleaseInfo(
            tagName = "v9.9.0",
            versionName = "9.9.0",
            releaseName = "Bonnet v9.9.0",
            publishedAt = "2026-07-01T12:00:00Z",
            body = "Direct install release",
            htmlUrl = "https://github.com/neverleftdevs/DeviceInfo/releases/tag/v9.9.0",
            apkDownloadUrl = "https://github.com/neverleftdevs/DeviceInfo/releases/download/v9.9.0/Bonnet-v9.9.0.apk",
            apkFileName = "Bonnet-v9.9.0.apk",
            apkSizeBytes = apkFile.length(),
            isPrerelease = false
        )

        val shadowApp = Shadows.shadowOf(context as Application)
        shadowApp.clearNextStartedActivities()

        composeRule.setContent {
            DeviceInfoTheme {
                UpdateScreen(
                    uiState = UpdateUiState.ReadyToInstall(
                        release = release,
                        apkPath = apkFile.absolutePath,
                        canRequestInstall = true
                    ),
                    onCheckForUpdates = {},
                    onDownloadAndVerify = {},
                    onRefreshInstallPermission = {},
                    onBack = {}
                )
            }
        }
        composeRule.waitForIdle()

        val launchedIntent = shadowApp.nextStartedActivity
        assertNotNull("Expected direct package installer Intent launch", launchedIntent)
        assertEquals(Intent.ACTION_VIEW, launchedIntent!!.action)
        assertEquals("application/vnd.android.package-archive", launchedIntent.type)
    }
}
