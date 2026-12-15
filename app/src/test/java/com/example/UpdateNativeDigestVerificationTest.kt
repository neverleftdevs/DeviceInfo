package com.example

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.Signature
import android.content.pm.SigningInfo
import androidx.test.core.app.ApplicationProvider
import com.example.data.repository.UpdateRepository
import com.example.data.update.ApkSecurityVerifier
import com.example.data.update.GitHubAssetDto
import com.example.data.update.GitHubReleaseDto
import com.example.model.Sha256Source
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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.io.File
import java.security.MessageDigest

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class UpdateNativeDigestVerificationTest {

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

    private fun sha256Hex(bytes: ByteArray): String {
        return MessageDigest.getInstance("SHA-256")
            .digest(bytes)
            .joinToString("") { "%02x".format(it) }
    }

    private fun createInterceptorRepository(
        extraInterceptor: Interceptor,
        signatureVerifier: (Context, File) -> Boolean = { _, _ -> true },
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

    private fun textResponse(request: okhttp3.Request, body: String, code: Int = 200): Response {
        return Response.Builder()
            .request(request)
            .protocol(Protocol.HTTP_1_1)
            .code(code)
            .message(if (code == 200) "OK" else "Error")
            .body(body.toResponseBody("text/plain".toMediaType()))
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

    // 1. Valid GitHub native SHA-256 digest parsing and release mapping
    @Test
    fun `parses valid GitHub native sha256 digest and avoids requiring sidecar file`() = runTest(testDispatcher) {
        val apkBytes = "valid-deviceinfo-v1.2.0-apk-payload".toByteArray()
        val expectedHash = sha256Hex(apkBytes)
        val requestedUrls = mutableListOf<String>()

        val releaseJson = """
            [
              {
                "tag_name": "v1.2.0",
                "name": "DeviceInfo v1.2.0",
                "body": "Automated GitHub release without sidecar file.",
                "html_url": "https://github.com/neverleftdevs/DeviceInfo/releases/tag/v1.2.0",
                "published_at": "2026-06-01T10:00:00Z",
                "draft": false,
                "prerelease": false,
                "assets": [
                  {
                    "name": "README-notes.txt",
                    "size": 128,
                    "content_type": "text/plain",
                    "browser_download_url": "https://github.com/neverleftdevs/DeviceInfo/releases/download/v1.2.0/README-notes.txt",
                    "digest": "sha256:${"0".repeat(64)}"
                  },
                  {
                    "name": "DeviceInfo-v1.2.0.apk",
                    "size": ${apkBytes.size},
                    "content_type": "application/vnd.android.package-archive",
                    "browser_download_url": "https://github.com/neverleftdevs/DeviceInfo/releases/download/v1.2.0/DeviceInfo-v1.2.0.apk",
                    "digest": "  SHA256:${expectedHash.uppercase()}  "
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
                    url.endsWith("/repos/neverleftdevs/DeviceInfo/releases") ->
                        jsonResponse(chain.request(), releaseJson)
                    url.endsWith("/DeviceInfo-v1.2.0.apk") ->
                        binaryResponse(chain.request(), apkBytes)
                    else -> error("Unexpected HTTP request: $url")
                }
            }
        )

        val parseResult = ApkSecurityVerifier.parseGitHubAssetDigest("  SHA256:${expectedHash.uppercase()} ")
        assertEquals(ApkSecurityVerifier.DigestParseResult.Valid(expectedHash), parseResult)

        val releaseResult = repo.fetchLatestStableRelease()
        assertTrue(releaseResult.isSuccess)
        val release = releaseResult.getOrThrow()
        assertNotNull(release)
        assertEquals(expectedHash, release!!.expectedSha256)
        assertEquals(Sha256Source.GITHUB_NATIVE_DIGEST, release.sha256Source)
        assertNull(release.checksumResolutionError)
        assertEquals(1, requestedUrls.size)

        val downloadResult = repo.downloadAndVerifyApk(
            release = release,
            onProgress = { _, _, _ -> },
            onStage = {}
        )
        assertTrue(downloadResult.isSuccess)
        val verified = downloadResult.getOrThrow()
        assertTrue(verified.checksumMatched)
        assertTrue(verified.signatureMatched)
        assertEquals(expectedHash, verified.computedSha256)
        assertTrue(verified.apkFile.exists())
    }

    // 2. Missing native digest handling
    @Test
    fun `missing native digest without fallback blocks installation`() = runTest(testDispatcher) {
        assertEquals(ApkSecurityVerifier.DigestParseResult.Missing, ApkSecurityVerifier.parseGitHubAssetDigest(null))
        assertEquals(ApkSecurityVerifier.DigestParseResult.Missing, ApkSecurityVerifier.parseGitHubAssetDigest("   "))

        val releaseJson = """
            [
              {
                "tag_name": "v1.2.0",
                "name": "DeviceInfo v1.2.0",
                "body": "No checksum anywhere.",
                "html_url": "https://github.com/neverleftdevs/DeviceInfo/releases/tag/v1.2.0",
                "published_at": "2026-06-01T10:00:00Z",
                "draft": false,
                "prerelease": false,
                "assets": [
                  {
                    "name": "DeviceInfo-v1.2.0.apk",
                    "size": 1024,
                    "browser_download_url": "https://github.com/neverleftdevs/DeviceInfo/releases/download/v1.2.0/DeviceInfo-v1.2.0.apk",
                    "digest": null
                  }
                ]
              }
            ]
        """.trimIndent()

        var apkDownloadAttempted = false
        val repo = createInterceptorRepository(
            extraInterceptor = Interceptor { chain ->
                val url = chain.request().url.toString()
                if (url.endsWith("/releases")) {
                    jsonResponse(chain.request(), releaseJson)
                } else {
                    apkDownloadAttempted = true
                    error("APK download must not start when digest and sidecar are both missing")
                }
            }
        )

        val release = repo.fetchLatestStableRelease().getOrThrow()!!
        assertNull(release.expectedSha256)
        assertEquals(Sha256Source.NONE, release.sha256Source)
        assertNotNull(release.checksumResolutionError)

        val downloadResult = repo.downloadAndVerifyApk(release, { _, _, _ -> }, {})
        assertTrue(downloadResult.isFailure)
        assertTrue(downloadResult.exceptionOrNull() is SecurityException)
        assertFalse(apkDownloadAttempted)
    }

    // 3. Invalid digest format handling
    @Test
    fun `invalid native digest format is rejected and never falls back`() = runTest(testDispatcher) {
        val malformedDigests = listOf(
            "sha256:abc123",
            "sha256:${"z".repeat(64)}",
            "sha256:${"a".repeat(63)}",
            "sha256:${"a".repeat(65)}",
            "no-colon-separator",
            "sha256:",
            ":${"a".repeat(64)}"
        )
        malformedDigests.forEach { raw ->
            assertEquals(
                "Expected InvalidFormat for '$raw'",
                ApkSecurityVerifier.DigestParseResult.InvalidFormat,
                ApkSecurityVerifier.parseGitHubAssetDigest(raw)
            )
        }

        val apkBytes = "apk-content".toByteArray()
        val validSidecarHash = sha256Hex(apkBytes)
        val releaseJson = """
            [
              {
                "tag_name": "v1.2.0",
                "name": "DeviceInfo v1.2.0",
                "body": "SHA-256: $validSidecarHash",
                "html_url": "https://github.com/neverleftdevs/DeviceInfo/releases/tag/v1.2.0",
                "published_at": "2026-06-01T10:00:00Z",
                "draft": false,
                "prerelease": false,
                "assets": [
                  {
                    "name": "DeviceInfo-v1.2.0.apk",
                    "size": ${apkBytes.size},
                    "browser_download_url": "https://github.com/neverleftdevs/DeviceInfo/releases/download/v1.2.0/DeviceInfo-v1.2.0.apk",
                    "digest": "sha256:not-a-valid-64-char-hex"
                  }
                ]
              }
            ]
        """.trimIndent()

        val repo = createInterceptorRepository(
            extraInterceptor = Interceptor { chain ->
                jsonResponse(chain.request(), releaseJson)
            }
        )

        val release = repo.fetchLatestStableRelease().getOrThrow()!!
        assertNull(release.expectedSha256)
        assertEquals(Sha256Source.NONE, release.sha256Source)
        assertTrue(release.checksumResolutionError!!.contains("Invalid GitHub SHA-256 digest format"))

        val downloadResult = repo.downloadAndVerifyApk(release, { _, _, _ -> }, {})
        assertTrue(downloadResult.isFailure)
        assertTrue(downloadResult.exceptionOrNull() is SecurityException)
    }

    // 4. Unsupported digest algorithm handling
    @Test
    fun `unsupported native digest algorithm fails without sidecar and succeeds with valid sha256 sidecar`() = runTest(testDispatcher) {
        assertEquals(
            ApkSecurityVerifier.DigestParseResult.UnsupportedAlgorithm("sha512"),
            ApkSecurityVerifier.parseGitHubAssetDigest("sha512:${"a".repeat(128)}")
        )
        assertEquals(
            ApkSecurityVerifier.DigestParseResult.UnsupportedAlgorithm("md5"),
            ApkSecurityVerifier.parseGitHubAssetDigest("md5:${"a".repeat(32)}")
        )

        val noSidecarJson = """
            [
              {
                "tag_name": "v1.2.0",
                "name": "DeviceInfo v1.2.0",
                "body": "Release without SHA-256",
                "html_url": "https://github.com/neverleftdevs/DeviceInfo/releases/tag/v1.2.0",
                "published_at": "2026-06-01T10:00:00Z",
                "draft": false,
                "prerelease": false,
                "assets": [
                  {
                    "name": "DeviceInfo-v1.2.0.apk",
                    "size": 500,
                    "browser_download_url": "https://github.com/neverleftdevs/DeviceInfo/releases/download/v1.2.0/DeviceInfo-v1.2.0.apk",
                    "digest": "sha512:${"b".repeat(128)}"
                  }
                ]
              }
            ]
        """.trimIndent()

        val repoNoSidecar = createInterceptorRepository(
            extraInterceptor = Interceptor { chain -> jsonResponse(chain.request(), noSidecarJson) }
        )
        val blockedRelease = repoNoSidecar.fetchLatestStableRelease().getOrThrow()!!
        assertNull(blockedRelease.expectedSha256)
        assertEquals(Sha256Source.NONE, blockedRelease.sha256Source)
        assertTrue(blockedRelease.checksumResolutionError!!.contains("Unsupported GitHub asset digest algorithm 'sha512'"))
        assertTrue(repoNoSidecar.downloadAndVerifyApk(blockedRelease, { _, _, _ -> }, {}).isFailure)

        val apkBytes = "apk-with-sha512-native-plus-sha256-sidecar".toByteArray()
        val expectedSha256 = sha256Hex(apkBytes)
        val withSidecarJson = """
            [
              {
                "tag_name": "v1.2.0",
                "name": "DeviceInfo v1.2.0",
                "body": "Fallback check",
                "html_url": "https://github.com/neverleftdevs/DeviceInfo/releases/tag/v1.2.0",
                "published_at": "2026-06-01T10:00:00Z",
                "draft": false,
                "prerelease": false,
                "assets": [
                  {
                    "name": "DeviceInfo-v1.2.0.apk",
                    "size": ${apkBytes.size},
                    "browser_download_url": "https://github.com/neverleftdevs/DeviceInfo/releases/download/v1.2.0/DeviceInfo-v1.2.0.apk",
                    "digest": "sha512:${"c".repeat(128)}"
                  },
                  {
                    "name": "DeviceInfo-v1.2.0.apk.sha256",
                    "size": 90,
                    "browser_download_url": "https://github.com/neverleftdevs/DeviceInfo/releases/download/v1.2.0/DeviceInfo-v1.2.0.apk.sha256"
                  }
                ]
              }
            ]
        """.trimIndent()

        val repoWithSidecar = createInterceptorRepository(
            extraInterceptor = Interceptor { chain ->
                val url = chain.request().url.toString()
                when {
                    url.endsWith("/releases") -> jsonResponse(chain.request(), withSidecarJson)
                    url.endsWith(".sha256") -> textResponse(chain.request(), "$expectedSha256  DeviceInfo-v1.2.0.apk\n")
                    else -> error("Unexpected request: $url")
                }
            }
        )
        val fallbackRelease = repoWithSidecar.fetchLatestStableRelease().getOrThrow()!!
        assertEquals(expectedSha256, fallbackRelease.expectedSha256)
        assertEquals(Sha256Source.SIDECAR_CHECKSUM_ASSET, fallbackRelease.sha256Source)
    }

    // 5. Successful APK verification + 6. SHA-256 mismatch rejection
    @Test
    fun `sha256 mismatch deletes downloaded apk and rejects verification`() = runTest(testDispatcher) {
        val originalBytes = "authentic-apk-bytes".toByteArray()
        val tamperedBytes = "tampered-apk-bytes".toByteArray()
        val publishedDigest = sha256Hex(originalBytes)

        val releaseJson = """
            [
              {
                "tag_name": "v1.2.0",
                "name": "DeviceInfo v1.2.0",
                "body": "Release notes",
                "html_url": "https://github.com/neverleftdevs/DeviceInfo/releases/tag/v1.2.0",
                "published_at": "2026-06-01T10:00:00Z",
                "draft": false,
                "prerelease": false,
                "assets": [
                  {
                    "name": "DeviceInfo-v1.2.0.apk",
                    "size": ${originalBytes.size},
                    "browser_download_url": "https://objects.githubusercontent.com/deviceinfo/DeviceInfo-v1.2.0.apk",
                    "digest": "sha256:$publishedDigest"
                  }
                ]
              }
            ]
        """.trimIndent()

        var signingWasChecked = false
        val repo = createInterceptorRepository(
            extraInterceptor = Interceptor { chain ->
                val url = chain.request().url.toString()
                when {
                    url.endsWith("/releases") -> jsonResponse(chain.request(), releaseJson)
                    url.endsWith("/DeviceInfo-v1.2.0.apk") -> binaryResponse(chain.request(), tamperedBytes)
                    else -> error("Unexpected request: $url")
                }
            },
            signatureVerifier = { _, _ ->
                signingWasChecked = true
                true
            }
        )

        val release = repo.fetchLatestStableRelease().getOrThrow()!!
        val result = repo.downloadAndVerifyApk(release, { _, _, _ -> }, {})

        assertTrue(result.isFailure)
        val ex = result.exceptionOrNull()
        assertTrue(ex is SecurityException)
        assertTrue(ex!!.message!!.contains("SHA-256 checksum mismatch"))
        assertFalse(signingWasChecked)
        val cachedFiles = File(context.cacheDir, "updates").listFiles().orEmpty()
        assertTrue("Tampered APK must be deleted", cachedFiles.isEmpty())
    }

    // 7. Sidecar fallback compatibility + 10. Existing v1.1.0 compatibility
    @Test
    fun `v1_1_0 style release with sidecar sha256 asset and no native digest verifies cleanly`() = runTest(testDispatcher) {
        val v110ApkBytes = "deviceinfo-v1.1.0-release-binary".toByteArray()
        val v110Sha256 = sha256Hex(v110ApkBytes)

        val v110ReleaseJson = """
            [
              {
                "tag_name": "v1.2.0-rc1",
                "name": "Pre-release",
                "body": "Skipped prerelease",
                "html_url": "https://github.com/neverleftdevs/DeviceInfo/releases/tag/v1.2.0-rc1",
                "published_at": "2026-06-05T10:00:00Z",
                "draft": false,
                "prerelease": true,
                "assets": []
              },
              {
                "tag_name": "v1.1.0",
                "name": "DeviceInfo v1.1.0",
                "body": "Legacy sidecar release.",
                "html_url": "https://github.com/neverleftdevs/DeviceInfo/releases/tag/v1.1.0",
                "published_at": "2026-04-10T10:00:00Z",
                "draft": false,
                "prerelease": false,
                "assets": [
                  {
                    "name": "DeviceInfo-v1.1.0.apk",
                    "size": ${v110ApkBytes.size},
                    "content_type": "application/vnd.android.package-archive",
                    "browser_download_url": "https://github.com/neverleftdevs/DeviceInfo/releases/download/v1.1.0/DeviceInfo-v1.1.0.apk"
                  },
                  {
                    "name": "DeviceInfo-v1.1.0.apk.sha256",
                    "size": 92,
                    "content_type": "text/plain",
                    "browser_download_url": "https://github.com/neverleftdevs/DeviceInfo/releases/download/v1.1.0/DeviceInfo-v1.1.0.apk.sha256"
                  }
                ]
              }
            ]
        """.trimIndent()

        val repo = createInterceptorRepository(
            extraInterceptor = Interceptor { chain ->
                val url = chain.request().url.toString()
                when {
                    url.endsWith("/releases") -> jsonResponse(chain.request(), v110ReleaseJson)
                    url.endsWith("/DeviceInfo-v1.1.0.apk.sha256") ->
                        textResponse(chain.request(), "$v110Sha256  DeviceInfo-v1.1.0.apk\n")
                    url.endsWith("/DeviceInfo-v1.1.0.apk") ->
                        binaryResponse(chain.request(), v110ApkBytes)
                    else -> error("Unexpected request: $url")
                }
            }
        )

        val release = repo.fetchLatestStableRelease().getOrThrow()!!
        assertEquals("1.1.0", release.versionName)
        assertEquals(v110Sha256, release.expectedSha256)
        assertEquals(Sha256Source.SIDECAR_CHECKSUM_ASSET, release.sha256Source)

        val verified = repo.downloadAndVerifyApk(release, { _, _, _ -> }, {}).getOrThrow()
        assertEquals(v110Sha256, verified.computedSha256)
        assertTrue(verified.checksumMatched)
    }

    // 8. Missing native digest and missing sidecar fails cleanly in ViewModel + Repository
    @Test
    fun `missing native digest and missing sidecar blocks update in ViewModel`() = runTest(testDispatcher) {
        val dto = GitHubReleaseDto(
            tagName = "v1.2.0",
            name = "DeviceInfo v1.2.0",
            body = "Release notes without any hash",
            htmlUrl = "https://github.com/neverleftdevs/DeviceInfo/releases/tag/v1.2.0",
            publishedAt = "2026-06-01T12:00:00Z",
            draft = false,
            prerelease = false,
            assets = listOf(
                GitHubAssetDto(
                    name = "DeviceInfo-v1.2.0.apk",
                    size = 1024L,
                    browserDownloadUrl = "https://github.com/neverleftdevs/DeviceInfo/releases/download/v1.2.0/DeviceInfo-v1.2.0.apk",
                    digest = null
                )
            )
        )

        val repo = createInterceptorRepository(
            extraInterceptor = Interceptor { error("Network should not be invoked when checksum is missing") }
        )
        val release = repo.mapRelease(dto)
        val vm = UpdateViewModel(repo)

        vm.downloadAndVerify(release)
        advanceUntilIdle()

        val state = vm.uiState.value
        assertTrue(state is UpdateUiState.Error)
        val errorState = state as UpdateUiState.Error
        assertEquals("Download or Verification Failed", errorState.title)
        assertTrue(errorState.message.contains("SHA-256", ignoreCase = true))
    }

    // 9. APK signing certificate mismatch check (real ApkSecurityVerifier + repository gating)
    @Suppress("DEPRECATION")
    @Test
    fun `apk signing certificate mismatch blocks installation even when native sha256 matches`() = runTest(testDispatcher) {
        val shadowPm = Shadows.shadowOf(context.packageManager)
        val legitSig = Signature(byteArrayOf(0x10, 0x20, 0x30, 0x40))
        val attackerSig = Signature(byteArrayOf(0x55, 0x66, 0x77, 0x11))

        val installedPkg = PackageInfo().apply {
            packageName = context.packageName
            signingInfo = SigningInfo().also { info ->
                Shadows.shadowOf(info).setSignatures(arrayOf(legitSig))
            }
        }
        shadowPm.installPackage(installedPkg)

        val apkBytes = "valid-hash-but-wrong-signing-key".toByteArray()
        val matchingDigest = sha256Hex(apkBytes)
        val expectedCacheFile = File(File(context.cacheDir, "updates"), "DeviceInfo-v1.2.0.apk")

        val mismatchedArchivePkg = PackageInfo().apply {
            packageName = context.packageName
            signingInfo = SigningInfo().also { info ->
                Shadows.shadowOf(info).setSignatures(arrayOf(attackerSig))
            }
        }
        shadowPm.setPackageArchiveInfo(expectedCacheFile.absolutePath, mismatchedArchivePkg)

        val releaseJson = """
            [
              {
                "tag_name": "v1.2.0",
                "name": "DeviceInfo v1.2.0",
                "body": "Valid digest, mismatched signer test",
                "html_url": "https://github.com/neverleftdevs/DeviceInfo/releases/tag/v1.2.0",
                "published_at": "2026-06-01T12:00:00Z",
                "draft": false,
                "prerelease": false,
                "assets": [
                  {
                    "name": "DeviceInfo-v1.2.0.apk",
                    "size": ${apkBytes.size},
                    "browser_download_url": "https://github.com/neverleftdevs/DeviceInfo/releases/download/v1.2.0/DeviceInfo-v1.2.0.apk",
                    "digest": "sha256:$matchingDigest"
                  }
                ]
              }
            ]
        """.trimIndent()

        // Use REAL default signatureVerifier here
        val repoWithRealSignerCheck = createInterceptorRepository(
            extraInterceptor = Interceptor { chain ->
                val url = chain.request().url.toString()
                when {
                    url.endsWith("/releases") -> jsonResponse(chain.request(), releaseJson)
                    url.endsWith("/DeviceInfo-v1.2.0.apk") -> binaryResponse(chain.request(), apkBytes)
                    else -> error("Unexpected request: $url")
                }
            },
            signatureVerifier = { ctx, file ->
                ApkSecurityVerifier.verifySigningIdentityMatchesInstalled(ctx, file)
            }
        )

        val release = repoWithRealSignerCheck.fetchLatestStableRelease().getOrThrow()!!
        val failedResult = repoWithRealSignerCheck.downloadAndVerifyApk(release, { _, _, _ -> }, {})
        assertTrue(failedResult.isFailure)
        val err = failedResult.exceptionOrNull()
        assertTrue(err is SecurityException)
        assertTrue(err!!.message!!.contains("signing identity"))
        assertFalse("APK with mismatched signing cert must be deleted", expectedCacheFile.exists())

        // Also confirm real verifier returns true when archive matches installed certificate & package name
        val matchingArchiveFile = File(context.cacheDir, "matching.apk").apply {
            writeBytes(apkBytes)
        }
        shadowPm.setPackageArchiveInfo(
            matchingArchiveFile.absolutePath,
            PackageInfo().apply {
                packageName = context.packageName
                signingInfo = SigningInfo().also { info ->
                    Shadows.shadowOf(info).setSignatures(arrayOf(legitSig))
                }
            }
        )
        val installedCheck = context.packageManager.getPackageInfo(
            context.packageName,
            android.content.pm.PackageManager.PackageInfoFlags.of(android.content.pm.PackageManager.GET_SIGNING_CERTIFICATES.toLong())
        )
        assertNotNull("Installed PackageInfo must have signingInfo", installedCheck.signingInfo)
        assertTrue(
            "Installed SigningInfo must expose signingCertificateHistory",
            !installedCheck.signingInfo?.signingCertificateHistory.isNullOrEmpty()
        )
        val archiveCheck = context.packageManager.getPackageArchiveInfo(
            matchingArchiveFile.absolutePath,
            android.content.pm.PackageManager.GET_SIGNING_CERTIFICATES
        )
        assertNotNull("Archive PackageInfo must resolve", archiveCheck)
        assertNotNull("Archive PackageInfo must have signingInfo", archiveCheck?.signingInfo)
        assertTrue(ApkSecurityVerifier.verifySigningIdentityMatchesInstalled(context, matchingArchiveFile))
    }

    // Bonus security check: native digest prioritizes over spoofed body / sidecar, and ViewModel emits ReadyToInstall
    @Test
    fun `viewmodel transitions to ReadyToInstall when native digest and signature both pass`() = runTest(testDispatcher) {
        val apkBytes = "authentic-v1.3.0-apk".toByteArray()
        val digestHex = sha256Hex(apkBytes)
        val releaseJson = """
            [
              {
                "tag_name": "v9.9.0",
                "name": "DeviceInfo v9.9.0",
                "body": "SHA-256: ${"f".repeat(64)}",
                "html_url": "https://github.com/neverleftdevs/DeviceInfo/releases/tag/v9.9.0",
                "published_at": "2026-07-01T12:00:00Z",
                "draft": false,
                "prerelease": false,
                "assets": [
                  {
                    "name": "DeviceInfo-v9.9.0.apk",
                    "size": ${apkBytes.size},
                    "browser_download_url": "https://github.com/neverleftdevs/DeviceInfo/releases/download/v9.9.0/DeviceInfo-v9.9.0.apk",
                    "digest": "sha256:$digestHex"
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
                    url.endsWith("/DeviceInfo-v9.9.0.apk") -> binaryResponse(chain.request(), apkBytes)
                    else -> error("Unexpected request: $url")
                }
            }
        )

        val vm = UpdateViewModel(repo)
        vm.checkForUpdates(silent = false)
        repeat(300) {
            testDispatcher.scheduler.advanceUntilIdle()
            if (vm.uiState.value !is UpdateUiState.Checking) return@repeat
            Thread.sleep(10)
        }
        testDispatcher.scheduler.advanceUntilIdle()

        val availableState = vm.uiState.value as? UpdateUiState.UpdateAvailable
            ?: error("Expected UpdateAvailable after checkForUpdates, got ${vm.uiState.value}")
        assertEquals(digestHex, availableState.release.expectedSha256)
        assertEquals(Sha256Source.GITHUB_NATIVE_DIGEST, availableState.release.sha256Source)

        vm.downloadAndVerify(availableState.release)
        repeat(300) {
            testDispatcher.scheduler.advanceUntilIdle()
            val state = vm.uiState.value
            if (state !is UpdateUiState.Downloading && state !is UpdateUiState.Verifying) return@repeat
            Thread.sleep(10)
        }
        testDispatcher.scheduler.advanceUntilIdle()

        val ready = vm.uiState.value as? UpdateUiState.ReadyToInstall
            ?: error("Expected ReadyToInstall after downloadAndVerify, got ${vm.uiState.value}")
        assertEquals(digestHex, ready.verifiedSha256)
        assertTrue(ready.checksumMatched)
        assertTrue(ready.signatureMatched)
    }
}
