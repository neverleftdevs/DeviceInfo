package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.repository.UpdateRepository
import com.example.data.shizuku.ShizukuPrivilegeBridge
import com.example.model.UpdateUiState
import com.example.viewmodel.UpdateViewModel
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.security.MessageDigest

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ShizukuAutoUpdateTest {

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

    private class RecordingShizukuBridge(
        var ready: Boolean = true,
        var installResult: Result<String> = Result.success("Installed cleanly via Shizuku")
    ) : ShizukuPrivilegeBridge {
        val installedFiles = mutableListOf<File>()
        override fun isReady(): Boolean = ready
        override suspend fun installApk(apkFile: File): Result<String> {
            installedFiles += apkFile
            return installResult
        }
        override suspend fun grantPermission(packageName: String, permission: String) = Result.success(Unit)
        override suspend fun revokePermission(packageName: String, permission: String) = Result.success(Unit)
        override suspend fun uninstallPackage(packageName: String) = Result.success(Unit)
        override suspend fun listPackagesWithPaths() = Result.success(emptyList<Pair<String, String>>())
    }

    @Test
    fun `checkOnStartupIfEnabled downloads verifies and auto-installs release via Shizuku`() = runTest(testDispatcher) {
        val apkBytes = "fake-apk-payload-bytes-for-test".toByteArray()
        val expectedSha = MessageDigest.getInstance("SHA-256")
            .digest(apkBytes)
            .joinToString("") { "%02x".format(it) }

        val interceptor = Interceptor { chain ->
            val url = chain.request().url.toString()
            when {
                url.endsWith("/releases") -> Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body(
                        """
                        [
                          {
                            "tag_name": "v9.9.9",
                            "name": "v9.9.9",
                            "body": "Notes",
                            "html_url": "https://github.com/neverleftdevs/DeviceInfo/releases/tag/v9.9.9",
                            "draft": false,
                            "prerelease": false,
                            "published_at": "2026-12-20T00:00:00Z",
                            "assets": [
                              {
                                "name": "DeviceInfo-v9.9.9.apk",
                                "browser_download_url": "https://github.com/neverleftdevs/DeviceInfo/releases/download/v9.9.9/DeviceInfo-v9.9.9.apk",
                                "size": ${apkBytes.size},
                                "digest": "sha256:$expectedSha",
                                "content_type": "application/vnd.android.package-archive"
                              }
                            ]
                          }
                        ]
                        """.trimIndent().toResponseBody("application/json".toMediaType())
                    )
                    .build()

                url.endsWith(".apk") -> Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body(apkBytes.toResponseBody("application/vnd.android.package-archive".toMediaType()))
                    .build()

                else -> Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(404)
                    .message("Not Found")
                    .body("".toResponseBody("text/plain".toMediaType()))
                    .build()
            }
        }

        val repo = UpdateRepository(
            context = context,
            baseApiUrl = "https://api.github.com/",
            extraInterceptor = interceptor,
            signatureVerifier = { _, _ -> true },
            installPermissionChecker = { true },
            ioDispatcher = testDispatcher
        )
        val fakeShizuku = RecordingShizukuBridge(ready = true)
        val viewModel = UpdateViewModel(repo, fakeShizuku)

        viewModel.checkOnStartupIfEnabled(
            autoCheckEnabled = true,
            autoInstallWithShizuku = true,
            shizukuConnected = true
        )

        val deadline = System.currentTimeMillis() + 5_000L
        while (viewModel.uiState.value !is UpdateUiState.InstalledViaShizuku &&
            System.currentTimeMillis() < deadline
        ) {
            advanceUntilIdle()
            if (viewModel.uiState.value is UpdateUiState.Error) break
            Thread.sleep(15)
        }

        val state = viewModel.uiState.value
        assertTrue("Expected InstalledViaShizuku but got $state", state is UpdateUiState.InstalledViaShizuku)
        assertEquals(1, fakeShizuku.installedFiles.size)
        assertFalse(viewModel.hasUpdateBadge.value)
    }

    @Test
    fun `auto-install aborts with Error when Shizuku installation fails`() = runTest(testDispatcher) {
        val apkBytes = "fake-apk-payload-bytes-for-test".toByteArray()
        val expectedSha = MessageDigest.getInstance("SHA-256")
            .digest(apkBytes)
            .joinToString("") { "%02x".format(it) }

        val interceptor = Interceptor { chain ->
            val url = chain.request().url.toString()
            when {
                url.endsWith("/releases") -> Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body(
                        """
                        [
                          {
                            "tag_name": "v9.9.9",
                            "name": "v9.9.9",
                            "body": "Notes",
                            "html_url": "https://github.com/neverleftdevs/DeviceInfo/releases/tag/v9.9.9",
                            "draft": false,
                            "prerelease": false,
                            "published_at": "2026-12-20T00:00:00Z",
                            "assets": [
                              {
                                "name": "DeviceInfo-v9.9.9.apk",
                                "browser_download_url": "https://github.com/neverleftdevs/DeviceInfo/releases/download/v9.9.9/DeviceInfo-v9.9.9.apk",
                                "size": ${apkBytes.size},
                                "digest": "sha256:$expectedSha",
                                "content_type": "application/vnd.android.package-archive"
                              }
                            ]
                          }
                        ]
                        """.trimIndent().toResponseBody("application/json".toMediaType())
                    )
                    .build()

                else -> Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body(apkBytes.toResponseBody("application/vnd.android.package-archive".toMediaType()))
                    .build()
            }
        }

        val repo = UpdateRepository(
            context = context,
            baseApiUrl = "https://api.github.com/",
            extraInterceptor = interceptor,
            signatureVerifier = { _, _ -> true },
            installPermissionChecker = { true },
            ioDispatcher = testDispatcher
        )
        val fakeShizuku = RecordingShizukuBridge(
            ready = true,
            installResult = Result.failure(IllegalStateException("INSTALL_FAILED_VERSION_DOWNGRADE"))
        )
        val viewModel = UpdateViewModel(repo, fakeShizuku)

        viewModel.checkForUpdates(
            silent = false,
            autoInstallWithShizuku = true,
            shizukuConnected = true
        )

        val deadline = System.currentTimeMillis() + 5_000L
        while (viewModel.uiState.value !is UpdateUiState.Error &&
            System.currentTimeMillis() < deadline
        ) {
            advanceUntilIdle()
            Thread.sleep(15)
        }

        val state = viewModel.uiState.value
        assertTrue("Expected Error but got $state", state is UpdateUiState.Error)
        assertTrue((state as UpdateUiState.Error).message.contains("INSTALL_FAILED_VERSION_DOWNGRADE"))
    }
}
