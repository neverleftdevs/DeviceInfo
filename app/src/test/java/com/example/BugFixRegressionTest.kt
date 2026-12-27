package com.example

import android.content.Context
import android.content.pm.PackageInfo
import android.net.Uri
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.data.apps.ApkDecompilerEngine
import com.example.data.apps.AppAnalyzerRepository
import com.example.data.apps.BinaryXmlDecoder
import com.example.data.apps.ParsedDexArchive
import com.example.data.repository.UpdateRepository
import com.example.data.shizuku.LiveShizukuPrivilegeBridge
import com.example.data.shizuku.ShizukuPrivilegeBridge
import com.example.model.ApkEntryCategory
import com.example.model.DecompiledApkEntry
import com.example.model.DecompiledApkResult
import com.example.model.DecompiledDexClassSummary
import com.example.model.DecompiledManifestHighlights
import com.example.model.DexSummaryInfo
import com.example.model.ReleaseInfo
import com.example.model.Sha256Source
import com.example.ui.screens.DecompiledApkWorkspaceView
import com.example.ui.theme.DeviceInfoTheme
import com.example.viewmodel.DeviceInfoViewModel
import com.example.viewmodel.UpdateViewModel
import com.example.model.DiagnosticsUiState
import com.example.model.UpdateUiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.CRC32
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class BugFixRegressionTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `LiveShizukuPrivilegeBridge allows package names containing failure when listing packages`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val bridge = LiveShizukuPrivilegeBridge(context)

        val stdout = """
            package:/data/app/~~abc/com.example.failure-123/base.apk=com.example.failure
            package:/data/app/~~def/dev.neverleft.deviceinfo/base.apk=dev.neverleft.deviceinfo
        """.trimIndent()

        val listResult = bridge.evaluateCommandResult(
            exitCode = 0,
            stdout = stdout,
            stderr = "",
            failOnStdoutFailure = false
        )
        assertTrue(listResult.isSuccess)
        val parsed = bridge.parsePackagesWithPaths(listResult.getOrThrow())
        assertEquals(
            listOf(
                "com.example.failure" to "/data/app/~~abc/com.example.failure-123/base.apk",
                "dev.neverleft.deviceinfo" to "/data/app/~~def/dev.neverleft.deviceinfo/base.apk"
            ),
            parsed
        )

        val grantFailure = bridge.evaluateCommandResult(
            exitCode = 0,
            stdout = "Failure [INSTALL_FAILED_PERMISSION]",
            stderr = "",
            failOnStdoutFailure = true
        )
        assertTrue(grantFailure.isFailure)
    }

    @Test
    fun `AppAnalyzerRepository deduplicates repeated requested permissions preserving granted state`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dummyBridge = object : ShizukuPrivilegeBridge {
            override fun isReady() = false
            override suspend fun installApk(apkFile: File) = Result.failure<String>(UnsupportedOperationException())
            override suspend fun grantPermission(packageName: String, permission: String) = Result.success(Unit)
            override suspend fun revokePermission(packageName: String, permission: String) = Result.success(Unit)
            override suspend fun uninstallPackage(packageName: String) = Result.success(Unit)
            override suspend fun listPackagesWithPaths() = Result.success(emptyList<Pair<String, String>>())
        }
        val repo = AppAnalyzerRepository(context, dummyBridge)

        val mergedInstalled = repo.deduplicateRequestedPermissions(
            requestedPermissions = arrayOf(
                "android.permission.CAMERA",
                "android.permission.CAMERA",
                "android.permission.INTERNET"
            ),
            requestedPermissionsFlags = intArrayOf(
                0,
                PackageInfo.REQUESTED_PERMISSION_GRANTED,
                PackageInfo.REQUESTED_PERMISSION_GRANTED
            ),
            isExternalApk = false
        )
        assertEquals(2, mergedInstalled.size)
        assertEquals(true, mergedInstalled["android.permission.CAMERA"])
        assertEquals(true, mergedInstalled["android.permission.INTERNET"])

        val mergedExternal = repo.deduplicateRequestedPermissions(
            requestedPermissions = arrayOf("android.permission.CAMERA", "android.permission.CAMERA"),
            requestedPermissionsFlags = intArrayOf(PackageInfo.REQUESTED_PERMISSION_GRANTED, 0),
            isExternalApk = true
        )
        assertEquals(1, mergedExternal.size)
        assertEquals(false, mergedExternal["android.permission.CAMERA"])
    }

    @Test
    fun `ApkDecompilerEngine readBoundedPreviewBytes reads beyond 1KB when size is unknown and sets truncated accurately`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val engine = ApkDecompilerEngine(context)

        val payload4Kb = ByteArray(4096) { (it % 26 + 'a'.code).toByte() }
        val (fullRead, fullTruncated) = engine.readBoundedPreviewBytes(
            input = ByteArrayInputStream(payload4Kb),
            maxBytes = 256 * 1024
        )
        assertEquals(4096, fullRead.size)
        assertFalse(fullTruncated)

        val payload300Kb = ByteArray(300 * 1024) { 'x'.code.toByte() }
        val (cappedRead, cappedTruncated) = engine.readBoundedPreviewBytes(
            input = ByteArrayInputStream(payload300Kb),
            maxBytes = 256 * 1024
        )
        assertEquals(256 * 1024, cappedRead.size)
        assertTrue(cappedTruncated)
    }

    @Test
    fun `ApkDecompilerEngine exportDecompiledZip tolerates pre-existing report and duplicate archive entries`() =
        runTest {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val tempApk = File(context.cacheDir, "dup_entries_test.apk")
            val outZip = File(context.cacheDir, "dup_entries_export.zip")
            try {
                // Build a ZIP whose central directory contains duplicate entries ("assets/dup.txt")
                // and a pre-existing "decompile-report.txt", plus minimal AndroidManifest.xml text.
                writeRawZipWithDuplicateEntries(
                    target = tempApk,
                    entries = listOf(
                        "AndroidManifest.xml" to "<manifest package=\"com.example.dup\"/>".toByteArray(),
                        "decompile-report.txt" to "existing report".toByteArray(),
                        "assets/dup.txt" to "first".toByteArray(),
                        "assets/dup.txt" to "second".toByteArray()
                    )
                )

                val engine = ApkDecompilerEngine(context)
                val result = engine.decompileUri(Uri.fromFile(tempApk)).getOrThrow()
                assertTrue(result.manifestXml.contains("com.example.dup"))

                val exportedCount = engine.exportDecompiledZip(Uri.fromFile(outZip)).getOrThrow()
                assertTrue(exportedCount >= 3L)
                ZipFile(outZip).use { zf ->
                    assertTrue(zf.getEntry("AndroidManifest.xml") != null)
                    assertTrue(zf.getEntry("decompile-report.txt") != null)
                    assertTrue(zf.getEntry("assets/dup.txt") != null)
                }
                engine.closeCurrentSession()
            } finally {
                tempApk.delete()
                outZip.delete()
            }
        }

    @Test
    fun `DecompiledApkWorkspaceView handles duplicate DEX class descriptors and ZIP entry paths without crashing`() {
        val dupClass = DecompiledDexClassSummary(
            dexFileName = "classes.dex",
            descriptor = "Lcom/example/dup/Dup;",
            className = "com.example.dup.Dup",
            packageName = "com.example.dup",
            simpleName = "Dup",
            superclassName = "java.lang.Object",
            interfaces = emptyList(),
            accessFlags = 1,
            sourceFile = null,
            classDataOffset = 0
        )
        val dupEntry = DecompiledApkEntry(
            path = "assets/dup.txt",
            compressedSize = 5L,
            uncompressedSize = 5L,
            crc32 = 1L,
            category = ApkEntryCategory.ASSETS,
            isBinaryXml = false
        )
        val result = DecompiledApkResult(
            sessionId = "dup-ui-session",
            sourceLabel = "dup.apk",
            packageName = "com.example.dup",
            versionName = "1.0",
            apkSizeBytes = 512L,
            elapsedMillis = 3L,
            manifestXml = "<manifest/>",
            manifestHighlights = DecompiledManifestHighlights(
                packageName = "com.example.dup",
                versionName = "1.0",
                versionCode = "1",
                minSdk = "26",
                targetSdk = "36",
                permissions = emptyList(),
                activities = emptyList(),
                services = emptyList(),
                receivers = emptyList(),
                providers = emptyList()
            ),
            dexSummaries = listOf(DexSummaryInfo("classes.dex", "035", 200, 1, 1, 0, 0, 0, 2)),
            classes = listOf(dupClass, dupClass),
            entries = listOf(dupEntry, dupEntry),
            nativeAbis = emptyList(),
            sampleStrings = emptyList(),
            totalStringCount = 0,
            totalMethodCount = 0,
            totalUncompressedBytes = 10L
        )

        composeRule.setContent {
            DeviceInfoTheme {
                DecompiledApkWorkspaceView(
                    result = result,
                    selectedClassSource = null,
                    isDecompilingClass = false,
                    selectedEntryPreview = null,
                    isLoadingEntryPreview = false,
                    searchedStrings = emptyList(),
                    isExportingZip = false,
                    onOpenClass = {},
                    onCloseClass = {},
                    onOpenEntry = {},
                    onCloseEntry = {},
                    onSearchStrings = {},
                    onExportZip = {},
                    onCopy = { _, _ -> }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("decompiler_tab_classes").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("decompiler_classes_list").assertIsDisplayed()

        composeRule.onNodeWithTag("decompiler_tab_files").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("decompiler_files_list").assertIsDisplayed()
    }

    @Test
    fun `BinaryXmlDecoder and FastDexParser reject integer-overflowing chunk sizes and negative offsets cleanly`() {
        // 1. BinaryXmlDecoder with overflowing chunkSize = Int.MAX_VALUE
        val axml = ByteBuffer.allocate(32).order(ByteOrder.LITTLE_ENDIAN)
        axml.putShort(0x0003) // RES_XML_TYPE
        axml.putShort(8) // headerSize
        axml.putInt(32) // rootTotalSize
        axml.putShort(0x0102) // START_ELEMENT
        axml.putShort(16)
        axml.putInt(Int.MAX_VALUE) // overflowing chunkSize
        val (xml, _) = BinaryXmlDecoder.decodeManifest(axml.array())
        assertTrue(xml.startsWith("<?xml"))

        // 2. FastDexParser with negative table offsets
        val dex = ByteBuffer.allocate(128).order(ByteOrder.LITTLE_ENDIAN)
        dex.put("dex\n035\u0000".toByteArray(Charsets.US_ASCII))
        dex.position(40)
        dex.putInt(0x12345678)
        dex.position(56)
        dex.putInt(1); dex.putInt(-100) // stringCount = 1, negative off
        dex.putInt(1); dex.putInt(-100) // typeCount = 1, negative off
        dex.putInt(1); dex.putInt(-100) // protoCount = 1, negative off
        dex.putInt(1); dex.putInt(-100) // fieldCount = 1, negative off
        dex.putInt(1); dex.putInt(-100) // methodCount = 1, negative off
        dex.putInt(1); dex.putInt(-100) // classDefCount = 1, negative off
        val archive = ParsedDexArchive("bad.dex", dex.array())
        assertTrue(archive.readAllClassSummaries().isEmpty())
    }

    @Test
    fun `UpdateRepository rethrows CancellationException and blocks redirects to unofficial hosts`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()

        var targetJob: kotlinx.coroutines.Job? = null
        var returnedResult: Result<ReleaseInfo?>? = null
        val cancellingRepo = UpdateRepository(
            context = context,
            baseApiUrl = "https://api.github.com/",
            extraInterceptor = Interceptor {
                targetJob?.cancel()
                throw java.io.IOException("simulated socket close on cancel")
            }
        )
        targetJob = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Unconfined).launch {
            returnedResult = cancellingRepo.fetchLatestRelease()
        }
        targetJob.join()
        assertTrue(targetJob.isCancelled)
        assertTrue(returnedResult == null)

        val redirectInterceptor = Interceptor { chain ->
            val req = chain.request()
            if (req.url.host == "github.com") {
                val redirectedReq = req.newBuilder()
                    .url("https://untrusted.example.org/payload.apk")
                    .build()
                val prior = Response.Builder()
                    .request(req)
                    .protocol(Protocol.HTTP_1_1)
                    .code(302)
                    .message("Found")
                    .header("Location", "https://untrusted.example.org/payload.apk")
                    .build()
                Response.Builder()
                    .request(redirectedReq)
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .priorResponse(prior)
                    .body("fake-apk".toByteArray().toResponseBody("application/octet-stream".toMediaType()))
                    .build()
            } else {
                Response.Builder()
                    .request(req)
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body("fake-apk".toByteArray().toResponseBody("application/octet-stream".toMediaType()))
                    .build()
            }
        }
        val redirectRepo = UpdateRepository(
            context = context,
            baseApiUrl = "https://api.github.com/",
            extraInterceptor = redirectInterceptor
        )
        val release = ReleaseInfo(
            tagName = "v9.9.9",
            versionName = "9.9.9",
            releaseName = "Bonnet 9.9.9",
            publishedAt = "",
            body = "",
            htmlUrl = "https://github.com/neverleftdevs/DeviceInfo/releases/tag/v9.9.9",
            apkDownloadUrl = "https://github.com/neverleftdevs/DeviceInfo/releases/download/v9.9.9/Bonnet.apk",
            apkFileName = "Bonnet.apk",
            apkSizeBytes = 8L,
            expectedSha256 = "a".repeat(64),
            isPrerelease = false,
            sha256Source = Sha256Source.GITHUB_NATIVE_DIGEST
        )
        val dlResult = redirectRepo.downloadAndVerifyApk(
            release = release,
            onProgress = { _, _, _ -> },
            onStage = {}
        )
        assertTrue(dlResult.isFailure)
        assertTrue(dlResult.exceptionOrNull() is SecurityException)
    }

    @Test
    fun `ParsedDexArchive bounds malformed huge header counts without OutOfMemoryError`() {
        val dex = ByteBuffer.allocate(128).order(ByteOrder.LITTLE_ENDIAN)
        dex.put("dex\n035\u0000".toByteArray(Charsets.US_ASCII))
        dex.position(40)
        dex.putInt(0x12345678)
        dex.position(56)
        dex.putInt(Int.MAX_VALUE); dex.putInt(112) // huge stringCount at offset 112
        dex.putInt(Int.MAX_VALUE); dex.putInt(112) // huge typeCount
        dex.putInt(Int.MAX_VALUE); dex.putInt(112) // huge protoCount
        dex.putInt(Int.MAX_VALUE); dex.putInt(112) // huge fieldCount
        dex.putInt(Int.MAX_VALUE); dex.putInt(112) // huge methodCount
        dex.putInt(Int.MAX_VALUE); dex.putInt(112) // huge classDefCount

        val archive = ParsedDexArchive("huge.dex", dex.array())
        assertTrue(archive.stringCount <= 4)
        assertTrue(archive.typeCount <= 4)
        assertEquals(0, archive.classDefCount)
        assertTrue(archive.readAllClassSummaries().isEmpty())
    }

    @Test
    fun `UpdateViewModel tryAutoInstallIfAvailable waits until Shizuku bridge is ready`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val apkBytes = "fake-apk-payload-bytes-for-test".toByteArray()
        val expectedSha = java.security.MessageDigest.getInstance("SHA-256")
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
            installPermissionChecker = { true }
        )
        var bridgeReady = false
        val bridge = object : ShizukuPrivilegeBridge {
            override fun isReady(): Boolean = bridgeReady
            override suspend fun installApk(apkFile: File): Result<String> = Result.success("Installed")
            override suspend fun grantPermission(packageName: String, permission: String) = Result.success(Unit)
            override suspend fun revokePermission(packageName: String, permission: String) = Result.success(Unit)
            override suspend fun uninstallPackage(packageName: String) = Result.success(Unit)
            override suspend fun listPackagesWithPaths() = Result.success(emptyList<Pair<String, String>>())
        }
        val vm = UpdateViewModel(repo, bridge)
        vm.checkForUpdates(silent = false)

        waitForCondition(timeoutMillis = 5_000) {
            vm.uiState.value is UpdateUiState.UpdateAvailable
        }

        // Calling tryAutoInstallIfAvailable while bridge is not ready must NOT consume auto-install tag
        vm.tryAutoInstallIfAvailable(autoInstallWithShizuku = true, shizukuConnected = true)
        assertTrue(vm.uiState.value is UpdateUiState.UpdateAvailable)

        // Once bridge reports ready, auto-install proceeds cleanly
        bridgeReady = true
        vm.tryAutoInstallIfAvailable(autoInstallWithShizuku = true, shizukuConnected = true)
        waitForCondition(timeoutMillis = 5_000) {
            vm.uiState.value is UpdateUiState.InstalledViaShizuku || vm.uiState.value is UpdateUiState.Error
        }
        assertTrue(vm.uiState.value is UpdateUiState.InstalledViaShizuku)
    }

    @Test
    fun `DeviceInfoViewModel preserves verified root status across subsequent refreshes`() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val container = DeviceInfoContainer(app)
        val vm = DeviceInfoViewModel(container.deviceInfoRepository)

        waitForCondition(timeoutMillis = 10_000) {
            vm.isInitialLoadComplete.value && vm.uiState.value is DiagnosticsUiState.Ready
        }

        vm.verifyRootAccessExplicitly()
        waitForCondition(timeoutMillis = 10_000) {
            val state = vm.uiState.value as? DiagnosticsUiState.Ready
            state?.snapshot?.access?.root?.rootAccessVerified != null && !vm.isVerifyingRoot.value
        }
        val verifiedAfterCheck = (vm.uiState.value as DiagnosticsUiState.Ready).snapshot.access.root.rootAccessVerified

        vm.refresh(forceRefreshStatic = true)
        waitForCondition(timeoutMillis = 10_000) {
            !vm.isRefreshing.value
        }
        val verifiedAfterRefresh = (vm.uiState.value as DiagnosticsUiState.Ready).snapshot.access.root.rootAccessVerified
        assertEquals(verifiedAfterCheck, verifiedAfterRefresh)
    }

    @Test
    fun `ShizukuUserService buildInstallCommand omits -i installer flag for ADB shell compatibility`() {
        val service = com.example.data.shizuku.ShizukuUserService()
        val cmd = service.buildInstallCommand(123456L)
        assertEquals(listOf("pm", "install", "-r", "-S", "123456"), cmd)
        assertFalse(cmd.contains("-i"))
    }

    @Test
    fun `UpdateScreen does not auto-launch system installer when Shizuku is connected`() {
        val context = ApplicationProvider.getApplicationContext<android.app.Application>()
        val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
        val apkFile = File(updatesDir, "Bonnet-v9.9.1.apk").apply {
            writeBytes("apk-payload".toByteArray())
        }
        val release = ReleaseInfo(
            tagName = "v9.9.1",
            versionName = "9.9.1",
            releaseName = "Bonnet v9.9.1",
            publishedAt = "2026-12-24T00:00:00Z",
            body = "Test release",
            htmlUrl = "https://github.com/neverleftdevs/DeviceInfo/releases/tag/v9.9.1",
            apkDownloadUrl = "https://github.com/neverleftdevs/DeviceInfo/releases/download/v9.9.1/Bonnet-v9.9.1.apk",
            apkFileName = "Bonnet-v9.9.1.apk",
            apkSizeBytes = apkFile.length(),
            isPrerelease = false
        )

        val shadowApp = org.robolectric.Shadows.shadowOf(context)
        shadowApp.clearNextStartedActivities()

        composeRule.setContent {
            DeviceInfoTheme {
                com.example.ui.screens.UpdateScreen(
                    uiState = UpdateUiState.ReadyToInstall(
                        release = release,
                        apkPath = apkFile.absolutePath,
                        canRequestInstall = true
                    ),
                    onCheckForUpdates = {},
                    onDownloadAndVerify = {},
                    onRefreshInstallPermission = {},
                    onBack = {},
                    shizukuConnected = true
                )
            }
        }
        composeRule.waitForIdle()
        assertEquals(null, shadowApp.nextStartedActivity)
        composeRule.onNodeWithTag("updates_install_shizuku_button").assertIsDisplayed()
    }

    @Test
    fun `AppIcons builds all inline Material vectors cleanly`() {
        val groups = listOf(
            com.example.ui.theme.AppIcons.Filled,
            com.example.ui.theme.AppIcons.Outlined,
            com.example.ui.theme.AppIcons.Rounded,
            com.example.ui.theme.AppIcons.AutoMirrored.Rounded
        )
        var count = 0
        for (group in groups) {
            for (method in group::class.java.declaredMethods) {
                if (java.lang.reflect.Modifier.isPublic(method.modifiers) &&
                    method.name.startsWith("get") &&
                    method.parameterCount == 0 &&
                    method.returnType == androidx.compose.ui.graphics.vector.ImageVector::class.java
                ) {
                    val vector = method.invoke(group) as androidx.compose.ui.graphics.vector.ImageVector
                    assertTrue("${method.name} should have positive viewport", vector.viewportWidth > 0f)
                    assertTrue("${method.name} should have vector nodes", vector.root.size > 0)
                    count++
                }
            }
        }
        assertEquals(77, count)
    }

    @Test
    fun `FormatUtils maskIpAddress masks embedded IPv4 addresses in IPv6 notation`() {
        assertEquals("ffff:192.168.*.*", com.example.util.FormatUtils.maskIpAddress("::ffff:192.168.1.42"))
        assertEquals("192.0.*.*", com.example.util.FormatUtils.maskIpAddress("::192.0.2.128"))
        assertEquals("2001:db8:192.168.*.*", com.example.util.FormatUtils.maskIpAddress("2001:db8::192.168.1.42"))
        assertEquals("fe80:1ff:****", com.example.util.FormatUtils.maskIpAddress("fe80::1ff:fe23:4567:890a%wlan0"))
        assertEquals("192.168.*.*", com.example.util.FormatUtils.maskIpAddress("192.168.1.42"))
        assertEquals("ffff:***", com.example.util.FormatUtils.maskIpAddress("::ffff:999.999.999.999"))
    }

    @Test
    fun `UpdateViewModel downloadAndVerify ignores requests while Shizuku install is active`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
        val apkFile = File(updatesDir, "Bonnet-v9.9.2.apk").apply {
            writeBytes("apk-payload".toByteArray())
        }
        val installStarted = java.util.concurrent.CountDownLatch(1)
        val allowInstallFinish = java.util.concurrent.CountDownLatch(1)
        val downloadRequested = java.util.concurrent.atomic.AtomicBoolean(false)

        val repo = UpdateRepository(
            context = context,
            baseApiUrl = "https://api.github.com/",
            extraInterceptor = Interceptor { chain ->
                downloadRequested.set(true)
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(500)
                    .message("Error")
                    .body("".toResponseBody("text/plain".toMediaType()))
                    .build()
            }
        )
        val bridge = object : ShizukuPrivilegeBridge {
            override fun isReady(): Boolean = true
            override suspend fun installApk(apkFile: File): Result<String> {
                installStarted.countDown()
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    allowInstallFinish.await(5, java.util.concurrent.TimeUnit.SECONDS)
                }
                return Result.success("Installed")
            }
            override suspend fun grantPermission(packageName: String, permission: String) = Result.success(Unit)
            override suspend fun revokePermission(packageName: String, permission: String) = Result.success(Unit)
            override suspend fun uninstallPackage(packageName: String) = Result.success(Unit)
            override suspend fun listPackagesWithPaths() = Result.success(emptyList<Pair<String, String>>())
        }
        val release = ReleaseInfo(
            tagName = "v9.9.2",
            versionName = "9.9.2",
            releaseName = "Bonnet 9.9.2",
            publishedAt = "",
            body = "",
            htmlUrl = "https://github.com/neverleftdevs/DeviceInfo/releases/tag/v9.9.2",
            apkDownloadUrl = "https://github.com/neverleftdevs/DeviceInfo/releases/download/v9.9.2/Bonnet.apk",
            apkFileName = "Bonnet.apk",
            apkSizeBytes = apkFile.length(),
            isPrerelease = false
        )
        val vm = UpdateViewModel(repo, bridge)
        vm.installVerifiedApkViaShizuku(release, apkFile.absolutePath)
        waitForCondition(timeoutMillis = 5_000) {
            installStarted.count == 0L
        }

        // Must be ignored while installJob is active
        vm.downloadAndVerify(release)
        assertFalse(downloadRequested.get())
        assertTrue(apkFile.exists())
        assertTrue(vm.uiState.value is UpdateUiState.InstallingViaShizuku)

        allowInstallFinish.countDown()
        waitForCondition(timeoutMillis = 5_000) {
            vm.uiState.value is UpdateUiState.InstalledViaShizuku
        }
    }

    @Test
    fun `DeviceInfoViewModel automatically refreshes live RAM storage and CPU cores without manual refresh`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager
        val shadowAm = org.robolectric.Shadows.shadowOf(activityManager)
        val initialMemInfo = android.app.ActivityManager.MemoryInfo().apply {
            totalMem = 8L * 1024 * 1024 * 1024
            availMem = 4L * 1024 * 1024 * 1024
            lowMemory = false
            threshold = 256L * 1024 * 1024
        }
        shadowAm.setMemoryInfo(initialMemInfo)

        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val container = DeviceInfoContainer(app)
        val vm = DeviceInfoViewModel(container.deviceInfoRepository)

        waitForCondition(timeoutMillis = 10_000) {
            vm.isInitialLoadComplete.value && vm.uiState.value is DiagnosticsUiState.Ready
        }
        val firstReady = (vm.uiState.value as DiagnosticsUiState.Ready).snapshot
        assertEquals(50, firstReady.overview.ramUsagePercent)

        // Simulate live memory change while the user watches the screen without tapping Refresh
        val updatedMemInfo = android.app.ActivityManager.MemoryInfo().apply {
            totalMem = 8L * 1024 * 1024 * 1024
            availMem = 2L * 1024 * 1024 * 1024
            lowMemory = false
            threshold = 256L * 1024 * 1024
        }
        shadowAm.setMemoryInfo(updatedMemInfo)
        vm.setForegroundActive(false)
        vm.setForegroundActive(true)

        waitForCondition(timeoutMillis = 5_000) {
            val state = vm.uiState.value as? DiagnosticsUiState.Ready
            state?.snapshot?.overview?.ramUsagePercent == 75 &&
                state.snapshot.hardware.ram.usagePercent == 75
        }

        // Also verify periodic live tick updates automatically without foreground toggle
        val periodicMemInfo = android.app.ActivityManager.MemoryInfo().apply {
            totalMem = 8L * 1024 * 1024 * 1024
            availMem = 1L * 1024 * 1024 * 1024
            lowMemory = true
            threshold = 256L * 1024 * 1024
        }
        shadowAm.setMemoryInfo(periodicMemInfo)

        waitForCondition(timeoutMillis = 5_000) {
            val state = vm.uiState.value as? DiagnosticsUiState.Ready
            state?.snapshot?.overview?.ramUsagePercent == 88 &&
                state.snapshot.hardware.ram.lowMemory
        }
    }

    private fun waitForCondition(timeoutMillis: Long = 10_000L, condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMillis
        while (System.currentTimeMillis() < deadline) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper(100, java.util.concurrent.TimeUnit.MILLISECONDS)
            if (condition()) return
            Thread.sleep(20)
        }
        org.robolectric.shadows.ShadowLooper.idleMainLooper(100, java.util.concurrent.TimeUnit.MILLISECONDS)
        assertTrue("Timed out after ${timeoutMillis}ms waiting for condition", condition())
    }

    /**
     * Minimal raw ZIP writer supporting duplicate entry names (unlike ZipOutputStream, which rejects them)
     * so we can test handling of malformed/repacked APKs with duplicate entries.
     */
    private fun writeRawZipWithDuplicateEntries(
        target: File,
        entries: List<Pair<String, ByteArray>>
    ) {
        val out = ByteArrayOutputStream()
        val cdRecords = mutableListOf<ByteArray>()
        entries.forEach { (name, data) ->
            val nameBytes = name.toByteArray(Charsets.UTF_8)
            val crc = CRC32().apply { update(data) }.value.toInt()
            val localOffset = out.size()

            val lfh = ByteBuffer.allocate(30 + nameBytes.size).order(ByteOrder.LITTLE_ENDIAN)
            lfh.putInt(0x04034b50)
            lfh.putShort(20)
            lfh.putShort(0)
            lfh.putShort(0) // stored
            lfh.putShort(0)
            lfh.putShort(0)
            lfh.putInt(crc)
            lfh.putInt(data.size)
            lfh.putInt(data.size)
            lfh.putShort(nameBytes.size.toShort())
            lfh.putShort(0)
            lfh.put(nameBytes)
            out.write(lfh.array())
            out.write(data)

            val cdh = ByteBuffer.allocate(46 + nameBytes.size).order(ByteOrder.LITTLE_ENDIAN)
            cdh.putInt(0x02014b50)
            cdh.putShort(20)
            cdh.putShort(20)
            cdh.putShort(0)
            cdh.putShort(0)
            cdh.putShort(0)
            cdh.putShort(0)
            cdh.putInt(crc)
            cdh.putInt(data.size)
            cdh.putInt(data.size)
            cdh.putShort(nameBytes.size.toShort())
            cdh.putShort(0)
            cdh.putShort(0)
            cdh.putShort(0)
            cdh.putShort(0)
            cdh.putInt(0)
            cdh.putInt(localOffset)
            cdh.put(nameBytes)
            cdRecords.add(cdh.array())
        }

        val cdStart = out.size()
        cdRecords.forEach { out.write(it) }
        val cdSize = out.size() - cdStart

        val eocd = ByteBuffer.allocate(22).order(ByteOrder.LITTLE_ENDIAN)
        eocd.putInt(0x06054b50)
        eocd.putShort(0)
        eocd.putShort(0)
        eocd.putShort(entries.size.toShort())
        eocd.putShort(entries.size.toShort())
        eocd.putInt(cdSize)
        eocd.putInt(cdStart)
        eocd.putShort(0)
        out.write(eocd.array())

        target.writeBytes(out.toByteArray())
    }
}
