package com.example

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.model.AccessInfo
import com.example.model.AdbAuthorizationState
import com.example.model.AdbInfo
import com.example.model.AppSettings
import com.example.model.BatteryInfo
import com.example.model.ConnectivityInfo
import com.example.model.CpuInfo
import com.example.model.DeviceDiagnosticsSnapshot
import com.example.model.DisplayInfo
import com.example.model.GpuInfo
import com.example.model.HardwareInfo
import com.example.model.OverviewInfo
import com.example.model.RamInfo
import com.example.model.RootDetectionState
import com.example.model.RootStatusInfo
import com.example.model.SensorDetail
import com.example.model.ShizukuConnectionState
import com.example.model.ShizukuStatusInfo
import com.example.model.SpecRow
import com.example.model.StatusTone
import com.example.model.StorageInfo
import com.example.model.SystemCategory
import com.example.model.SystemInfo
import com.example.report.DeviceReportBuilder
import com.example.report.DeviceReportPdfGenerator
import com.example.ui.screens.OverviewScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.DeviceInfoTheme
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.OutputStream
import java.time.ZoneId
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DeviceReportPdfGeneratorTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun buildRichSnapshot(sensorCount: Int): DeviceDiagnosticsSnapshot {
        val sensors = (1..sensorCount).map { idx ->
            SensorDetail(
                displayName = "Precision Motion Sensor #$idx (Composite Hardware Unit)",
                rawName = "vendor.sensor.motion.precision_unit_$idx",
                typeName = "Accelerometer",
                stringType = "android.sensor.accelerometer",
                rawType = 1,
                vendor = "Bosch Sensortec GmbH",
                version = idx % 4 + 1,
                powerMa = 0.35f,
                resolution = 0.0024f,
                maxRange = 78.45f,
                isWakeUp = idx % 5 == 0
            )
        }
        val longFingerprint = "google/panther_beta/panther:15/AP31.240617.015/123456789012345:user/release-keys/" +
            "verylongunbrokendiagnostictokenwithoutspaces0123456789abcdef0123456789abcdef"

        return DeviceDiagnosticsSnapshot(
            overview = OverviewInfo(
                manufacturer = "Google",
                model = "Pixel 8 Pro",
                deviceName = "Pixel 8 Pro",
                marketCodename = "husky",
                androidVersion = "15",
                apiLevel = 35,
                securityPatchLevel = "2026-04-05",
                cpuArchitecture = "aarch64",
                totalRamBytes = 12L * 1024 * 1024 * 1024,
                usedRamBytes = 6L * 1024 * 1024 * 1024,
                ramUsagePercent = 50,
                internalStorageTotalBytes = 256_000_000_000L,
                internalStorageUsedBytes = 90_000_000_000L,
                internalStoragePercent = 35,
                batteryPercent = 91,
                isCharging = false,
                screenResolution = "1344 × 2992",
                refreshRateHz = 120f,
                rootSummary = "Not Available",
                rootTone = StatusTone.CRITICAL,
                shizukuSummary = "Not Running",
                shizukuTone = StatusTone.CRITICAL
            ),
            hardware = HardwareInfo(
                cpu = CpuInfo(
                    architecture = "aarch64",
                    supportedAbis = listOf("arm64-v8a"),
                    coreCount = 9,
                    hardware = "zuma",
                    processorModel = "Google Tensor G3",
                    socManufacturer = "Google",
                    socModel = "Zuma",
                    coreFrequencies = emptyList(),
                    frequencyAccessRestricted = true,
                    governor = null
                ),
                gpu = GpuInfo(
                    renderer = "Immortalis-G715s MC10",
                    vendor = "ARM",
                    openGlEsVersion = "OpenGL ES 3.2",
                    glslVersion = "OpenGL ES GLSL ES 3.20",
                    maxTextureSize = 16384,
                    vulkanSupported = true,
                    vulkanLevel = "Vulkan 1.3",
                    capabilities = listOf("ASTC", "ETC2", "FP16")
                ),
                ram = RamInfo(
                    totalBytes = 12L * 1024 * 1024 * 1024,
                    availableBytes = 6L * 1024 * 1024 * 1024,
                    usedBytes = 6L * 1024 * 1024 * 1024,
                    usagePercent = 50,
                    lowMemory = false,
                    thresholdBytes = 256L * 1024 * 1024
                ),
                display = DisplayInfo(
                    resolutionPx = "1344 × 2992",
                    widthPx = 1344,
                    heightPx = 2992,
                    densityDpi = 480,
                    densityBucket = "xxhdpi",
                    refreshRateHz = 120f,
                    supportedRefreshRates = listOf(1f, 60f, 120f),
                    xdpi = 489f,
                    ydpi = 489f,
                    diagonalInches = 6.7,
                    hdrCapabilities = listOf("HDR10", "HDR10+"),
                    hdrSupported = true,
                    wideColorGamut = true,
                    cutoutPresent = true
                ),
                sensors = sensors
            ),
            system = SystemInfo(
                androidVersion = "15",
                apiLevel = 35,
                buildId = "AP31.240617.015",
                buildFingerprint = longFingerprint,
                kernelVersion = "Linux version 5.15.148-android14-11-00001-ga1b2c3d4e5f6 (android-build@abfarm) #1 SMP PREEMPT Thu Mar 27 10:15:20 UTC 2026",
                securityPatchLevel = "2026-04-05",
                bootloader = "ripcurrent-15.0-11223344",
                architecture = "aarch64",
                manufacturer = "Google",
                model = "Pixel 8 Pro",
                hardwareName = "husky",
                supportedAbis = listOf("arm64-v8a"),
                playServicesVersion = "25.08.14",
                categories = listOf(
                    SystemCategory("os_build", "OS", "", listOf(SpecRow("Android Version", "15"))),
                    SystemCategory("device_identity", "Identity", "", listOf(SpecRow("Brand", "Google"), SpecRow("Product", "husky"), SpecRow("Board", "zuma"))),
                    SystemCategory("kernel_boot", "Kernel", "", listOf(SpecRow("SELinux Status", "Enforcing"))),
                    SystemCategory("google_services", "Google", "", listOf(SpecRow("Time Zone", "UTC")))
                )
            ),
            access = AccessInfo(
                root = RootStatusInfo(
                    state = RootDetectionState.NOT_DETECTED,
                    headline = "Not Available",
                    explanation = "Not rooted",
                    suBinaryFound = false,
                    suBinaryPaths = emptyList(),
                    magiskInstalled = false,
                    kernelSuInstalled = false,
                    aPatchInstalled = false,
                    detectedRootManager = "Not Detected",
                    installedManagers = emptyList(),
                    rootAccessVerified = null,
                    testKeysDetected = false,
                    busyBoxFound = false,
                    checkNotes = emptyList()
                ),
                shizuku = ShizukuStatusInfo(
                    state = ShizukuConnectionState.NOT_RUNNING,
                    headline = "Not Running",
                    explanation = "Service stopped",
                    isInstalled = true,
                    installedVersion = "13.5",
                    implementationName = "Shizuku",
                    managerPackageName = "moe.shizuku.privileged.api",
                    isServiceRunning = false,
                    apiVersion = null,
                    serverUid = null,
                    permissionGranted = null,
                    binderAccessible = false,
                    isPreV11 = false,
                    shouldShowRationale = false,
                    lastPermissionDenied = false
                ),
                adb = AdbInfo(
                    usbDebuggingEnabled = false,
                    developerOptionsEnabled = false,
                    authorizationState = AdbAuthorizationState.DISABLED,
                    statusHeadline = "Disabled",
                    statusTone = StatusTone.CRITICAL,
                    statusExplanation = "Disabled",
                    usbConnectionSummary = "Disabled",
                    adbProperties = emptyList(),
                    restrictionNotes = emptyList()
                )
            ),
            battery = BatteryInfo(
                percentage = 91,
                chargingStatus = "Discharging",
                isCharging = false,
                chargingSource = "Battery",
                temperatureCelsius = 29.0f,
                voltageMv = 4150,
                technology = "Li-ion",
                health = "Good",
                capacityMah = 5050.0,
                capacityNote = "PowerProfile",
                currentNowMicroAmps = -320_000L,
                chargeCounterMicroAh = 4_550_000L,
                cycleCount = 42
            ),
            storage = StorageInfo(
                internalTotalBytes = 256_000_000_000L,
                internalUsedBytes = 90_000_000_000L,
                internalAvailableBytes = 166_000_000_000L,
                internalUsagePercent = 35,
                externalVolumes = emptyList(),
                restrictionNote = null
            ),
            connectivity = ConnectivityInfo(
                isConnected = true,
                connectionStatus = "Connected",
                activeTransport = "Wi-Fi",
                wifiEnabled = true,
                wifiConnected = true,
                wifiLinkSpeedMbps = 1200,
                wifiFrequencyMhz = 5985,
                wifiRssiDbm = -48,
                wifiStandard = "Wi-Fi 6E",
                ipv4Address = "10.0.0.15",
                ipv6Address = null,
                isMetered = false,
                isVpnActive = false,
                downstreamBandwidthKbps = 500_000,
                upstreamBandwidthKbps = 100_000,
                mobileNetworkOperator = null,
                mobileNetworkType = null,
                simState = "Absent",
                privacyNotes = emptyList()
            ),
            lastUpdatedMillis = 1_700_000_000_000L
        )
    }

    @Test
    fun `paginate enforces non-overlapping bounds, repeats table headers, and avoids orphaned headings`() {
        val report = DeviceReportBuilder.build(
            snapshot = buildRichSnapshot(sensorCount = 65),
            appVersion = "1.0.0",
            generatedAtMillis = 1_700_000_000_000L,
            zoneId = ZoneId.of("UTC")
        )

        val pages = DeviceReportPdfGenerator.paginate(report)
        assertTrue("Expected multi-page report (>= 3 pages), got ${pages.size}", pages.size >= 3)

        var continuationSensorHeaders = 0
        pages.forEachIndexed { idx, page ->
            assertEquals(idx + 1, page.pageNumber)
            assertEquals(idx > 0, page.hasRunningHeader)
            assertTrue("Page ${page.pageNumber} should not be empty", page.elements.isNotEmpty())

            // Never orphan a SectionHeaderBanner as the last element on a page
            assertTrue(
                "Page ${page.pageNumber} ends with an orphaned SectionHeaderBanner",
                page.elements.last() !is DeviceReportPdfGenerator.PageElement.SectionHeaderBanner
            )

            page.elements.forEachIndexed { elemIdx, elem ->
                assertTrue(
                    "Element $elemIdx on page ${page.pageNumber} overflows top margin: ${elem.top}",
                    elem.top >= DeviceReportPdfGenerator.MARGIN_TOP
                )
                assertTrue(
                    "Element $elemIdx on page ${page.pageNumber} overflows bottom margin: ${elem.bottom}",
                    elem.bottom <= DeviceReportPdfGenerator.CONTENT_BOTTOM
                )
                if (elemIdx > 0) {
                    val prev = page.elements[elemIdx - 1]
                    assertTrue(
                        "Vertical overlap on page ${page.pageNumber}: prev.bottom=${prev.bottom}, cur.top=${elem.top}",
                        elem.top >= prev.bottom - 0.01f
                    )
                }
                if (elem is DeviceReportPdfGenerator.PageElement.SensorTableHeader && elem.isContinuation) {
                    continuationSensorHeaders++
                }
            }

            // If page starts with SensorTableRow, it must not happen without a SensorTableHeader first
            val firstTableElement = page.elements.firstOrNull {
                it is DeviceReportPdfGenerator.PageElement.SensorTableHeader ||
                    it is DeviceReportPdfGenerator.PageElement.SensorTableRow
            }
            if (firstTableElement is DeviceReportPdfGenerator.PageElement.SensorTableRow) {
                throw AssertionError("Page ${page.pageNumber} rendered a SensorTableRow before repeating SensorTableHeader")
            }

            // Never start a multi-row KeyValueTable section at page bottom with only 1 orphaned row
            val pageElements = page.elements
            pageElements.forEachIndexed { elemIdx, elem ->
                if (elem is DeviceReportPdfGenerator.PageElement.SectionHeaderBanner) {
                    val sectionCode = elem.code
                    val totalSectionRows = report.sections.first { it.code == sectionCode }.let { sec ->
                        when (val c = sec.content) {
                            is com.example.report.ReportSectionContent.KeyValueTable -> c.rows.size
                            is com.example.report.ReportSectionContent.SensorTable -> c.rows.size
                        }
                    }
                    if (totalSectionRows >= 2) {
                        val rowsOnThisPage = pageElements.drop(elemIdx + 1).count {
                            (it is DeviceReportPdfGenerator.PageElement.KeyValueTableRow && it.sectionCode == sectionCode) ||
                                (it is DeviceReportPdfGenerator.PageElement.SensorTableRow && it.sectionCode == sectionCode)
                        }
                        assertTrue(
                            "Section $sectionCode on page ${page.pageNumber} started with only $rowsOnThisPage row(s)",
                            rowsOnThisPage >= 2
                        )
                    }
                }
            }
        }

        assertTrue("Expected repeated SensorTableHeader across continuation pages", continuationSensorHeaders >= 1)
    }

    @Test
    fun `render pipeline draws every page on Android Canvas and writes output cleanly`() {
        val emptySensorsReport = DeviceReportBuilder.build(
            snapshot = buildRichSnapshot(sensorCount = 0),
            appVersion = "1.0.0",
            generatedAtMillis = 1_700_000_000_000L,
            zoneId = ZoneId.of("UTC")
        )

        val startedPages = mutableListOf<Triple<Int, Int, Int>>()
        var finishedPages = 0
        var closed = false

        val testSessionFactory = {
            object : DeviceReportPdfGenerator.PdfDocumentSession {
                override fun startPage(width: Int, height: Int, pageNumber: Int): DeviceReportPdfGenerator.PdfPageHandle {
                    startedPages.add(Triple(width, height, pageNumber))
                    val bitmap = android.graphics.Bitmap.createBitmap(
                        width,
                        height,
                        android.graphics.Bitmap.Config.ARGB_8888
                    )
                    val canvas = android.graphics.Canvas(bitmap)
                    return object : DeviceReportPdfGenerator.PdfPageHandle {
                        override val canvas: android.graphics.Canvas = canvas
                    }
                }

                override fun finishPage(page: DeviceReportPdfGenerator.PdfPageHandle) {
                    finishedPages++
                }

                override fun writeTo(outputStream: OutputStream) {
                    outputStream.write("%PDF-1.4\n%test-stream\n".toByteArray(Charsets.US_ASCII))
                }

                override fun close() {
                    closed = true
                }
            }
        }

        val out = ByteArrayOutputStream()
        DeviceReportPdfGenerator.generateToStream(emptySensorsReport, out, testSessionFactory)
        val bytes = out.toByteArray()

        assertTrue("Expected at least 2 pages for full device report", startedPages.size >= 2)
        assertEquals(startedPages.size, finishedPages)
        assertTrue("Session must always be closed", closed)
        assertTrue(startedPages.all { (w, h, _) -> w == 595 && h == 842 })
        assertEquals((1..startedPages.size).toList(), startedPages.map { it.third })
        assertEquals("%PDF-", String(bytes.copyOfRange(0, 5), Charsets.US_ASCII))
    }

    @Test
    fun `failing output stream surfaces IOException cleanly, closes session, and writeBytesToUri returns failure`() = runTest {
        val report = DeviceReportBuilder.build(
            snapshot = buildRichSnapshot(sensorCount = 3),
            appVersion = "1.0.0",
            generatedAtMillis = 1_700_000_000_000L,
            zoneId = ZoneId.of("UTC")
        )

        val failingStream = object : OutputStream() {
            override fun write(b: Int) {
                throw IOException("Disk full")
            }

            override fun write(b: ByteArray, off: Int, len: Int) {
                throw IOException("Disk full")
            }
        }

        var sessionClosed = false
        val sessionFactory = {
            object : DeviceReportPdfGenerator.PdfDocumentSession {
                override fun startPage(width: Int, height: Int, pageNumber: Int): DeviceReportPdfGenerator.PdfPageHandle {
                    val canvas = android.graphics.Canvas(
                        android.graphics.Bitmap.createBitmap(width, height, android.graphics.Bitmap.Config.ARGB_8888)
                    )
                    return object : DeviceReportPdfGenerator.PdfPageHandle {
                        override val canvas: android.graphics.Canvas = canvas
                    }
                }

                override fun finishPage(page: DeviceReportPdfGenerator.PdfPageHandle) = Unit

                override fun writeTo(outputStream: OutputStream) {
                    outputStream.write("%PDF-1.4".toByteArray())
                }

                override fun close() {
                    sessionClosed = true
                }
            }
        }

        var caught: IOException? = null
        try {
            DeviceReportPdfGenerator.generateToStream(report, failingStream, sessionFactory)
        } catch (e: IOException) {
            caught = e
        }
        assertTrue("Expected IOException when stream fails", caught != null)
        assertTrue("Expected session to be closed even after write failure", sessionClosed)

        val context: Context = ApplicationProvider.getApplicationContext()
        val missingUri = Uri.Builder()
            .scheme(ContentResolver.SCHEME_CONTENT)
            .authority("dev.neverleft.deviceinfo.nonexistent")
            .path("missing.pdf")
            .build()

        val writeResult = DeviceReportPdfGenerator.writeBytesToUri(
            context = context,
            uri = missingUri,
            pdfBytes = "%PDF-1.4".toByteArray()
        )
        assertTrue("Expected Result.failure for unwritable URI", writeResult.isFailure)
    }

    @Test
    fun `overview export card triggers callback`() {
        val snapshot = buildRichSnapshot(sensorCount = 2)
        var overviewClicks = 0

        composeTestRule.setContent {
            DeviceInfoTheme {
                OverviewScreen(
                    snapshot = snapshot,
                    onCopy = { _, _ -> },
                    onNavigateToAccess = {},
                    onNavigateToHardware = {},
                    onNavigateToBatteryStorage = {},
                    isExportingReport = false,
                    onExportReportPdf = { overviewClicks++ }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("overview_screen_list")
            .performScrollToNode(hasTestTag("overview_export_pdf_card"))
        composeTestRule.onNodeWithTag("overview_export_pdf_card")
            .assertIsDisplayed()
            .performClick()
        assertEquals(1, overviewClicks)
    }

    @Test
    fun `settings export row triggers callback`() {
        var settingsClicks = 0

        composeTestRule.setContent {
            DeviceInfoTheme {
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
                    isExportingReport = false,
                    onExportReportPdf = { settingsClicks++ }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_screen_list")
            .performScrollToNode(hasTestTag("settings_export_pdf_row"))
        composeTestRule.onNodeWithTag("settings_export_pdf_row")
            .assertIsDisplayed()
            .performClick()
        assertEquals(1, settingsClicks)
    }
}
