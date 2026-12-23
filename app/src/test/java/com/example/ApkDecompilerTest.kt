package com.example

import android.content.Context
import android.net.Uri
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.data.apps.ApkDecompilerEngine
import com.example.data.apps.AppAnalyzerRepository
import com.example.data.apps.BinaryXmlDecoder
import com.example.data.apps.ParsedDexArchive
import com.example.data.shizuku.ShizukuPrivilegeBridge
import com.example.model.ApkEntryCategory
import com.example.model.DecompiledApkEntry
import com.example.model.DecompiledApkResult
import com.example.model.DecompiledManifestHighlights
import com.example.model.DexSummaryInfo
import com.example.ui.screens.AppAnalyzerScreen
import com.example.ui.screens.DecompiledApkWorkspaceView
import com.example.ui.theme.DeviceInfoTheme
import com.example.viewmodel.AppAnalyzerViewModel
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ApkDecompilerTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `binary xml decoder decodes manifest and highlights`() {
        val axml = buildSyntheticManifestAxml(
            packageName = "com.example.fasttest",
            versionName = "1.2.1",
            permissionName = "android.permission.INTERNET",
            activityName = "com.example.fasttest.MainActivity"
        )

        assertTrue(BinaryXmlDecoder.isBinaryXml(axml))
        val (xml, highlights) = BinaryXmlDecoder.decodeManifest(axml)

        assertTrue(xml.contains("<manifest"))
        assertTrue(xml.contains("package=\"com.example.fasttest\""))
        assertTrue(xml.contains("versionName=\"1.2.1\""))
        assertTrue(xml.contains("android.permission.INTERNET"))
        assertTrue(xml.contains("com.example.fasttest.MainActivity"))
        assertEquals("com.example.fasttest", highlights.packageName)
        assertEquals("1.2.1", highlights.versionName)
        assertEquals(listOf("android.permission.INTERNET"), highlights.permissions)
        assertEquals(listOf("com.example.fasttest.MainActivity"), highlights.activities)
    }

    @Test
    fun `fast dex parser indexes classes and decompiles method bytecode`() {
        val dexBytes = buildSyntheticDex()
        val archive = ParsedDexArchive("classes.dex", dexBytes)

        val summary = archive.summaryInfo()
        assertEquals("035", summary.dexVersion)
        assertEquals(1, summary.classDefCount)

        val classes = archive.readAllClassSummaries()
        assertEquals(1, classes.size)
        val cls = classes.first()
        assertEquals("com.example.fasttest.SampleClass", cls.className)
        assertEquals("com.example.fasttest", cls.packageName)
        assertEquals("SampleClass", cls.simpleName)

        val source = archive.decompileClass(cls)
        assertTrue(source.javaPseudocode.contains("package com.example.fasttest;"))
        assertTrue(source.javaPseudocode.contains("class SampleClass"))
        assertTrue(source.javaPseudocode.contains("void hello()"))
        assertTrue(source.javaPseudocode.contains("\"Hello Bonnet\""))
        assertTrue(source.smaliCode.contains(".class public Lcom/example/fasttest/SampleClass;"))
        assertTrue(source.smaliCode.contains("const-string v0, \"Hello Bonnet\""))
        assertTrue(source.smaliCode.contains("return-void"))
    }

    @Test
    fun `apk decompiler engine unpacks apk uri, previews binary xml, searches strings, and exports zip`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val tempApk = File(context.cacheDir, "unit_test_sample.apk")
        val outZip = File(context.cacheDir, "unit_test_exported.zip")
        try {
            val manifestBytes = buildSyntheticManifestAxml(
                packageName = "com.example.fasttest",
                versionName = "1.2.1",
                permissionName = "android.permission.INTERNET",
                activityName = "com.example.fasttest.MainActivity"
            )
            val layoutBytes = buildSyntheticManifestAxml(
                packageName = "layout.root",
                versionName = "1.0",
                permissionName = "android.permission.VIBRATE",
                activityName = "com.example.fasttest.Dummy"
            )
            val dexBytes = buildSyntheticDex()

            ZipOutputStream(tempApk.outputStream()).use { zos ->
                zos.putNextEntry(ZipEntry("AndroidManifest.xml"))
                zos.write(manifestBytes)
                zos.closeEntry()

                zos.putNextEntry(ZipEntry("classes.dex"))
                zos.write(dexBytes)
                zos.closeEntry()

                zos.putNextEntry(ZipEntry("res/layout/activity_main.xml"))
                zos.write(layoutBytes)
                zos.closeEntry()

                zos.putNextEntry(ZipEntry("lib/arm64-v8a/libsample.so"))
                zos.write(byteArrayOf(0x7F, 0x45, 0x4C, 0x46))
                zos.closeEntry()
            }

            val engine = ApkDecompilerEngine(context)
            val result = engine.decompileUri(Uri.fromFile(tempApk)).getOrThrow()

            assertEquals("com.example.fasttest", result.packageName)
            assertEquals("1.2.1", result.versionName)
            assertEquals(1, result.dexSummaries.size)
            assertEquals(1, result.classes.size)
            assertEquals(listOf("arm64-v8a"), result.nativeAbis)
            assertTrue(result.elapsedMillis >= 1L)

            val clsSource = engine.decompileClass(result.classes.first()).getOrThrow()
            assertTrue(clsSource.javaPseudocode.contains("SampleClass"))

            val xmlPreview = engine.readEntryPreview("res/layout/activity_main.xml").getOrThrow()
            assertTrue(xmlPreview.isDecodedXml)
            assertTrue(xmlPreview.content.contains("<manifest"))

            val soPreview = engine.readEntryPreview("lib/arm64-v8a/libsample.so").getOrThrow()
            assertFalse(soPreview.isDecodedXml)
            assertTrue(soPreview.content.contains("7F 45 4C 46"))

            val hits = engine.searchStrings("Bonnet")
            assertTrue(hits.any { it.contains("Bonnet") })

            val exportedCount = engine.exportDecompiledZip(Uri.fromFile(outZip)).getOrThrow()
            assertTrue(exportedCount > 0L)
            ZipFile(outZip).use { zf ->
                assertTrue(zf.getEntry("AndroidManifest.xml") != null)
                assertTrue(zf.getEntry("decompile-report.txt") != null)
                assertTrue(zf.getEntry("sources/java/com/example/fasttest/SampleClass.java") != null)
                assertTrue(zf.getEntry("sources/smali/com/example/fasttest/SampleClass.smali") != null)
            }
            engine.closeCurrentSession()
        } finally {
            tempApk.delete()
            outZip.delete()
        }
    }

    @Test
    fun `apps analyzer screen displays Decompile APKs section card`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val fakeBridge = object : ShizukuPrivilegeBridge {
            override fun isReady(): Boolean = false
            override suspend fun installApk(apkFile: File): Result<String> = Result.failure(UnsupportedOperationException())
            override suspend fun grantPermission(packageName: String, permission: String): Result<Unit> = Result.success(Unit)
            override suspend fun revokePermission(packageName: String, permission: String): Result<Unit> = Result.success(Unit)
            override suspend fun uninstallPackage(packageName: String): Result<Unit> = Result.success(Unit)
            override suspend fun listPackagesWithPaths(): Result<List<Pair<String, String>>> = Result.success(emptyList())
        }
        val repo = AppAnalyzerRepository(context, fakeBridge)
        val vm = AppAnalyzerViewModel(repo)

        composeRule.setContent {
            DeviceInfoTheme {
                AppAnalyzerScreen(
                    viewModel = vm,
                    onCopy = { _, _ -> },
                    onShowMessage = {},
                    onBack = {}
                )
            }
        }
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("decompile_apks_section_card").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("decompile_apks_section_card").assertIsDisplayed()
        composeRule.onNodeWithTag("decompile_pick_apk_button").assertIsDisplayed()
        composeRule.onNodeWithTag("decompile_pick_installed_button").assertIsDisplayed()
        composeRule.onNodeWithText("Decompile APKs").assertIsDisplayed()
    }

    @Test
    fun `decompiled workspace switches tabs across manifest, classes, files, and strings`() {
        val result = DecompiledApkResult(
            sessionId = "session-1",
            sourceLabel = "sample.apk",
            packageName = "com.example.sample",
            versionName = "1.2.1",
            apkSizeBytes = 1024L,
            elapsedMillis = 12L,
            manifestXml = "<manifest package=\"com.example.sample\"/>",
            manifestHighlights = DecompiledManifestHighlights(
                packageName = "com.example.sample",
                versionName = "1.2.1",
                versionCode = "5",
                minSdk = "26",
                targetSdk = "36",
                permissions = listOf("android.permission.INTERNET"),
                activities = listOf("com.example.sample.MainActivity"),
                services = emptyList(),
                receivers = emptyList(),
                providers = emptyList()
            ),
            dexSummaries = listOf(
                DexSummaryInfo("classes.dex", "035", 512, 5, 2, 1, 0, 1, 1)
            ),
            classes = listOf(
                com.example.model.DecompiledDexClassSummary(
                    dexFileName = "classes.dex",
                    descriptor = "Lcom/example/sample/MainActivity;",
                    className = "com.example.sample.MainActivity",
                    packageName = "com.example.sample",
                    simpleName = "MainActivity",
                    superclassName = "java.lang.Object",
                    interfaces = emptyList(),
                    accessFlags = 0x1,
                    sourceFile = "MainActivity.kt",
                    classDataOffset = 0
                )
            ),
            entries = listOf(
                DecompiledApkEntry("AndroidManifest.xml", 120L, 420L, 1L, ApkEntryCategory.MANIFEST, true)
            ),
            nativeAbis = listOf("arm64-v8a"),
            sampleStrings = listOf("Hello Bonnet Decompiler"),
            totalStringCount = 1,
            totalMethodCount = 1,
            totalUncompressedBytes = 420L
        )

        composeRule.setContent {
            DeviceInfoTheme {
                DecompiledApkWorkspaceView(
                    result = result,
                    selectedClassSource = null,
                    isDecompilingClass = false,
                    selectedEntryPreview = null,
                    isLoadingEntryPreview = false,
                    searchedStrings = result.sampleStrings,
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

        composeRule.onNodeWithTag("decompiler_workspace").assertIsDisplayed()
        composeRule.onNodeWithText("12 ms").assertIsDisplayed()
        composeRule.onNodeWithTag("decompiler_manifest_tab").assertIsDisplayed()

        composeRule.onNodeWithTag("decompiler_tab_classes").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("decompiler_classes_list").assertIsDisplayed()
        composeRule.onNodeWithText("MainActivity").assertIsDisplayed()

        composeRule.onNodeWithTag("decompiler_tab_files").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("decompiler_files_list").assertIsDisplayed()

        composeRule.onNodeWithTag("decompiler_tab_strings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("decompiler_strings_list").assertIsDisplayed()
        composeRule.onNodeWithText("Hello Bonnet Decompiler").assertIsDisplayed()
    }

    @Test
    fun `binary xml decoder resolves blank attribute names from resource map`() {
        val strings = listOf(
            "http://schemas.android.com/apk/res/android", // 0
            "", // 1 -> versionName (0x0101021c)
            "", // 2 -> name (0x01010003)
            "manifest", // 3
            "package", // 4
            "com.example.stripped", // 5
            "2.0.1", // 6
            "uses-permission", // 7
            "android.permission.CAMERA" // 8
        )
        val strPool = buildUtf8StringPoolChunk(strings)
        // Resource map covers indices 0..2: index 1 -> versionName, index 2 -> name
        val resMap = chunk(0x0180, 8, leInt(0), leInt(0x0101021c), leInt(0x01010003))
        val body = ByteArrayOutputStream()
        body.write(chunk(0x0100, 16, leInt(1), leInt(0)))
        body.write(
            startElementChunk(
                nsIdx = -1,
                nameIdx = 3,
                attrs = listOf(
                    AttrSpec(-1, 4, 5, 0x03, 5),
                    AttrSpec(-1, 1, 6, 0x03, 6)
                )
            )
        )
        body.write(startElementChunk(-1, 7, listOf(AttrSpec(-1, 2, 8, 0x03, 8))))
        body.write(endElementChunk(-1, 7))
        body.write(endElementChunk(-1, 3))

        val bodyBytes = body.toByteArray()
        val totalSize = 8 + strPool.size + resMap.size + bodyBytes.size
        val out = ByteBuffer.allocate(totalSize).order(ByteOrder.LITTLE_ENDIAN)
        out.putShort(0x0003)
        out.putShort(8)
        out.putInt(totalSize)
        out.put(strPool)
        out.put(resMap)
        out.put(bodyBytes)

        val (xml, highlights) = BinaryXmlDecoder.decodeManifest(out.array())
        assertTrue(xml.contains("versionName=\"2.0.1\""))
        assertTrue(xml.contains("name=\"android.permission.CAMERA\""))
        assertEquals("com.example.stripped", highlights.packageName)
        assertEquals("2.0.1", highlights.versionName)
        assertEquals(listOf("android.permission.CAMERA"), highlights.permissions)
    }

    @Test
    fun `fast dex parser safely skips malformed negative array-data payload and searches uncached strings`() {
        val baseDex = buildSyntheticDex()
        // Corrupt code item's first instruction to 0x0300 (fill-array-data ident) with negative count to verify overflow guard
        val mutated = baseDex.copyOf()
        val buf = ByteBuffer.wrap(mutated).order(ByteOrder.LITTLE_ENDIAN)
        // Locate code_item: strings/types/proto/method/classDef end at dataOff
        val dataOff = buf.getInt(108)
        // Align after string data: find insns unit 0x001a
        var codeInsnOff = -1
        for (i in dataOff until mutated.size - 8 step 2) {
            if ((buf.getShort(i).toInt() and 0xFFFF) == 0x001a && (buf.getShort(i + 4).toInt() and 0xFFFF) == 0x000e) {
                codeInsnOff = i - 16
                break
            }
        }
        assertTrue(codeInsnOff > 0)
        // Set insns_size = 4, and write fill-array-data header with count = -1 (0xFFFFFFFF)
        buf.putInt(codeInsnOff + 12, 4)
        buf.putShort(codeInsnOff + 16, 0x0300.toShort())
        buf.putShort(codeInsnOff + 18, 4.toShort())
        buf.putInt(codeInsnOff + 20, -1)

        val archive = ParsedDexArchive("classes.dex", mutated)
        val cls = archive.readAllClassSummaries().first()
        val decompiled = archive.decompileClass(cls)
        assertTrue(decompiled.smaliCode.contains(".array-data (-1 x 4B)"))

        val matches = archive.searchStrings("Bonnet")
        assertEquals(listOf("Hello Bonnet"), matches)
    }

    @Test
    fun `app analyzer viewmodel cooldown prevents duplicate resume scans`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        var shizukuCalls = 0
        val fakeBridge = object : ShizukuPrivilegeBridge {
            override fun isReady(): Boolean {
                shizukuCalls++
                return false
            }
            override suspend fun installApk(apkFile: File) = Result.failure<String>(UnsupportedOperationException())
            override suspend fun grantPermission(packageName: String, permission: String) = Result.success(Unit)
            override suspend fun revokePermission(packageName: String, permission: String) = Result.success(Unit)
            override suspend fun uninstallPackage(packageName: String) = Result.success(Unit)
            override suspend fun listPackagesWithPaths() = Result.success(emptyList<Pair<String, String>>())
        }
        val repo = AppAnalyzerRepository(context, fakeBridge)
        val vm = AppAnalyzerViewModel(repo)
        val deadline = System.currentTimeMillis() + 3_000L
        while (vm.listState.value !is com.example.model.AppAnalyzerListUiState.Ready && System.currentTimeMillis() < deadline) {
            Thread.sleep(20)
        }
        val baselineCalls = shizukuCalls
        vm.syncOnResume(force = false)
        assertTrue(shizukuCalls <= baselineCalls + 1)
    }

    private fun buildSyntheticManifestAxml(
        packageName: String,
        versionName: String,
        permissionName: String,
        activityName: String
    ): ByteArray {
        val strings = listOf(
            "http://schemas.android.com/apk/res/android", // 0
            "android", // 1
            "manifest", // 2
            "package", // 3
            packageName, // 4
            "versionName", // 5
            versionName, // 6
            "uses-permission", // 7
            "name", // 8
            permissionName, // 9
            "application", // 10
            "activity", // 11
            activityName // 12
        )

        val strPoolChunk = buildUtf8StringPoolChunk(strings)
        val body = ByteArrayOutputStream()

        // StartNamespace(android -> http://...)
        body.write(chunk(0x0100, 16, leInt(1), leInt(0)))
        // <manifest package="..." android:versionName="...">
        body.write(
            startElementChunk(
                nsIdx = -1,
                nameIdx = 2,
                attrs = listOf(
                    AttrSpec(-1, 3, 4, 0x03, 4),
                    AttrSpec(0, 5, 6, 0x03, 6)
                )
            )
        )
        // <uses-permission android:name="..."/>
        body.write(startElementChunk(-1, 7, listOf(AttrSpec(0, 8, 9, 0x03, 9))))
        body.write(endElementChunk(-1, 7))
        // <application><activity android:name="..."/></application>
        body.write(startElementChunk(-1, 10, emptyList()))
        body.write(startElementChunk(-1, 11, listOf(AttrSpec(0, 8, 12, 0x03, 12))))
        body.write(endElementChunk(-1, 11))
        body.write(endElementChunk(-1, 10))
        // </manifest>
        body.write(endElementChunk(-1, 2))
        // EndNamespace
        body.write(chunk(0x0101, 16, leInt(1), leInt(0)))

        val bodyBytes = body.toByteArray()
        val totalSize = 8 + strPoolChunk.size + bodyBytes.size
        val out = ByteBuffer.allocate(totalSize).order(ByteOrder.LITTLE_ENDIAN)
        out.putShort(0x0003)
        out.putShort(8)
        out.putInt(totalSize)
        out.put(strPoolChunk)
        out.put(bodyBytes)
        return out.array()
    }

    private data class AttrSpec(
        val nsIdx: Int,
        val nameIdx: Int,
        val rawValueIdx: Int,
        val valueType: Int,
        val valueData: Int
    )

    private fun startElementChunk(nsIdx: Int, nameIdx: Int, attrs: List<AttrSpec>): ByteArray {
        val size = 16 + 20 + attrs.size * 20
        val buf = ByteBuffer.allocate(size).order(ByteOrder.LITTLE_ENDIAN)
        buf.putShort(0x0102)
        buf.putShort(16)
        buf.putInt(size)
        buf.putInt(0) // line
        buf.putInt(-1) // comment
        buf.putInt(nsIdx)
        buf.putInt(nameIdx)
        buf.putShort(20) // attrStart
        buf.putShort(20) // attrSize
        buf.putShort(attrs.size.toShort())
        buf.putShort(0) // idIndex
        buf.putShort(0) // classIndex
        buf.putShort(0) // styleIndex
        attrs.forEach { a ->
            buf.putInt(a.nsIdx)
            buf.putInt(a.nameIdx)
            buf.putInt(a.rawValueIdx)
            buf.putShort(8)
            buf.put(0)
            buf.put(a.valueType.toByte())
            buf.putInt(a.valueData)
        }
        return buf.array()
    }

    private fun endElementChunk(nsIdx: Int, nameIdx: Int): ByteArray {
        return chunk(0x0103, 16, leInt(nsIdx), leInt(nameIdx))
    }

    private fun chunk(type: Int, headerSize: Int, vararg payload: ByteArray): ByteArray {
        val payloadSize = payload.sumOf { it.size }
        val total = headerSize + payloadSize
        val buf = ByteBuffer.allocate(total).order(ByteOrder.LITTLE_ENDIAN)
        buf.putShort(type.toShort())
        buf.putShort(headerSize.toShort())
        buf.putInt(total)
        if (headerSize == 16) {
            buf.putInt(0) // line
            buf.putInt(-1) // comment
        }
        payload.forEach { buf.put(it) }
        return buf.array()
    }

    private fun leInt(v: Int): ByteArray =
        ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(v).array()

    private fun buildUtf8StringPoolChunk(strings: List<String>): ByteArray {
        val data = ByteArrayOutputStream()
        val offsets = IntArray(strings.size)
        strings.forEachIndexed { idx, s ->
            offsets[idx] = data.size()
            val utf8 = s.toByteArray(Charsets.UTF_8)
            data.write(s.length)
            data.write(utf8.size)
            data.write(utf8)
            data.write(0)
        }
        while (data.size() % 4 != 0) data.write(0)
        val headerSize = 28
        val stringsStart = headerSize + strings.size * 4
        val totalSize = stringsStart + data.size()
        val buf = ByteBuffer.allocate(totalSize).order(ByteOrder.LITTLE_ENDIAN)
        buf.putShort(0x0001)
        buf.putShort(headerSize.toShort())
        buf.putInt(totalSize)
        buf.putInt(strings.size)
        buf.putInt(0) // styleCount
        buf.putInt(0x00000100) // UTF8_FLAG
        buf.putInt(stringsStart)
        buf.putInt(0)
        offsets.forEach { buf.putInt(it) }
        buf.put(data.toByteArray())
        return buf.array()
    }

    private fun buildSyntheticDex(): ByteArray {
        // Minimal valid DEX 035 with 1 class, 1 method ("hello") containing const-string + return-void
        val strings = listOf(
            "Hello Bonnet", // 0
            "Lcom/example/fasttest/SampleClass;", // 1
            "Ljava/lang/Object;", // 2
            "V", // 3
            "hello" // 4
        )
        // types: 0 -> str[1] (SampleClass), 1 -> str[2] (Object), 2 -> str[3] (V)
        val typeToStr = intArrayOf(1, 2, 3)

        val headerSize = 0x70
        val stringIdsOff = headerSize
        val typeIdsOff = stringIdsOff + strings.size * 4
        val protoIdsOff = typeIdsOff + typeToStr.size * 4
        val fieldIdsOff = protoIdsOff + 12 // 1 proto
        val methodIdsOff = fieldIdsOff // 0 fields
        val classDefsOff = methodIdsOff + 8 // 1 method
        val dataOff = classDefsOff + 32 // 1 class_def

        val dataBuf = ByteArrayOutputStream()
        val stringDataOffs = IntArray(strings.size)
        strings.forEachIndexed { i, s ->
            stringDataOffs[i] = dataOff + dataBuf.size()
            val utf8 = s.toByteArray(Charsets.UTF_8)
            dataBuf.write(s.length)
            dataBuf.write(utf8)
            dataBuf.write(0)
        }
        while ((dataOff + dataBuf.size()) % 4 != 0) dataBuf.write(0)

        // code_item (16-byte header + 3 code units = 6 bytes, padded to 4)
        val codeItemOff = dataOff + dataBuf.size()
        val codeItem = ByteBuffer.allocate(24).order(ByteOrder.LITTLE_ENDIAN)
        codeItem.putShort(1) // registers_size = 1
        codeItem.putShort(1) // ins_size = 1
        codeItem.putShort(0) // outs_size = 0
        codeItem.putShort(0) // tries_size = 0
        codeItem.putInt(0) // debug_info_off
        codeItem.putInt(3) // insns_size = 3 units
        // const-string v0, string@0 (0x001a, 0x0000)
        codeItem.putShort(0x001a.toShort())
        codeItem.putShort(0x0000.toShort())
        // return-void (0x000e)
        codeItem.putShort(0x000e.toShort())
        codeItem.putShort(0x0000.toShort()) // pad
        dataBuf.write(codeItem.array())

        // class_data_item: 0 static fields, 0 instance fields, 0 direct methods, 1 virtual method
        val classDataOff = dataOff + dataBuf.size()
        dataBuf.write(0) // static_fields_size
        dataBuf.write(0) // instance_fields_size
        dataBuf.write(0) // direct_methods_size
        dataBuf.write(1) // virtual_methods_size
        dataBuf.write(0) // method_idx_diff = 0
        dataBuf.write(1) // access_flags = public (1)
        writeUleb128(dataBuf, codeItemOff)

        val totalSize = dataOff + dataBuf.size()
        val out = ByteBuffer.allocate(totalSize).order(ByteOrder.LITTLE_ENDIAN)
        out.put("dex\n035\u0000".toByteArray(Charsets.US_ASCII))
        out.position(32)
        out.putInt(totalSize)
        out.putInt(headerSize)
        out.putInt(0x12345678)
        out.position(56)
        out.putInt(strings.size)
        out.putInt(stringIdsOff)
        out.putInt(typeToStr.size)
        out.putInt(typeIdsOff)
        out.putInt(1) // protoCount
        out.putInt(protoIdsOff)
        out.putInt(0) // fieldCount
        out.putInt(fieldIdsOff)
        out.putInt(1) // methodCount
        out.putInt(methodIdsOff)
        out.putInt(1) // classDefCount
        out.putInt(classDefsOff)
        out.putInt(dataBuf.size())
        out.putInt(dataOff)

        out.position(stringIdsOff)
        stringDataOffs.forEach { out.putInt(it) }

        out.position(typeIdsOff)
        typeToStr.forEach { out.putInt(it) }

        // proto_id[0]: shorty=3 ("V"), return_type=2 ("V"), params_off=0
        out.position(protoIdsOff)
        out.putInt(3)
        out.putInt(2)
        out.putInt(0)

        // method_id[0]: class_idx=0, proto_idx=0, name_idx=4 ("hello")
        out.position(methodIdsOff)
        out.putShort(0)
        out.putShort(0)
        out.putInt(4)

        // class_def[0]
        out.position(classDefsOff)
        out.putInt(0) // class_idx
        out.putInt(1) // public
        out.putInt(1) // superclass_idx = Object
        out.putInt(0) // interfaces_off
        out.putInt(-1) // source_file_idx
        out.putInt(0) // annotations_off
        out.putInt(classDataOff)
        out.putInt(0) // static_values_off

        out.position(dataOff)
        out.put(dataBuf.toByteArray())
        return out.array()
    }

    private fun writeUleb128(out: ByteArrayOutputStream, value: Int) {
        var v = value
        do {
            var b = v and 0x7F
            v = v ushr 7
            if (v != 0) b = b or 0x80
            out.write(b)
        } while (v != 0)
    }
}
