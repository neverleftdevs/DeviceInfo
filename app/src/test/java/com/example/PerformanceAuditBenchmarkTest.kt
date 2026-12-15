package com.example

import android.content.Context
import android.hardware.Sensor
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import com.example.data.adb.AdbInfoCollector
import com.example.data.battery.BatteryInfoCollector
import com.example.data.connectivity.ConnectivityInfoCollector
import com.example.data.hardware.CpuInfoCollector
import com.example.data.hardware.DisplayInfoCollector
import com.example.data.hardware.GpuInfoCollector
import com.example.data.hardware.RamInfoCollector
import com.example.data.hardware.SensorInfoCollector
import com.example.data.repository.DeviceInfoRepository
import com.example.data.repository.SettingsRepository
import com.example.data.repository.UpdateRepository
import com.example.data.root.RootDetector
import com.example.data.shizuku.ShizukuMonitor
import com.example.data.storage.StorageInfoCollector
import com.example.data.system.IntegrityCollector
import com.example.data.system.PlayIntegrityDataSource
import com.example.data.system.SystemInfoCollector
import com.example.model.AccessInfo
import com.example.model.AdbAuthorizationState
import com.example.model.AdbInfo
import com.example.model.BatteryInfo
import com.example.model.ConnectivityInfo
import com.example.model.CpuInfo
import com.example.model.DeviceDiagnosticsSnapshot
import com.example.model.DiagnosticsUiState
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
import com.example.model.StatusTone
import com.example.model.StorageInfo
import com.example.model.SystemInfo
import com.example.model.ThemeMode
import com.example.report.DeviceReportBuilder
import com.example.report.DeviceReportPdfGenerator
import com.example.ui.components.DeviceInfoSplitSplashOverlay
import com.example.ui.components.SpecRowItem
import com.example.ui.screens.HardwareScreen
import com.example.ui.screens.OverviewScreen
import com.example.ui.theme.DeviceInfoTheme
import com.example.util.FormatUtils
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.system.measureNanoTime

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class PerformanceAuditBenchmarkTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun buildLiveRepository(context: Context): DeviceInfoRepository = DeviceInfoRepository(
        cpuCollector = CpuInfoCollector(),
        gpuCollector = GpuInfoCollector(context),
        ramCollector = RamInfoCollector(context),
        displayCollector = DisplayInfoCollector(context),
        sensorCollector = SensorInfoCollector(context),
        systemCollector = SystemInfoCollector(context),
        rootDetector = RootDetector(context),
        shizukuMonitor = ShizukuMonitor(context),
        adbCollector = AdbInfoCollector(context),
        batteryCollector = BatteryInfoCollector(context),
        storageCollector = StorageInfoCollector(context),
        connectivityCollector = ConnectivityInfoCollector(context),
        integrityCollector = IntegrityCollector(
            context = context,
            playIntegrityDataSource = PlayIntegrityDataSource(context)
        )
    )

    @Test
    fun `benchmark repository collectSnapshot cold and warm timings`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = buildLiveRepository(context)

        val coldNs = measureNanoTime {
            repo.collectSnapshot(forceRefreshStatic = true)
        }

        val warmSamplesMs = (1..10).map {
            measureNanoTime {
                repo.collectSnapshot(forceRefreshStatic = false)
            } / 1_000_000.0
        }
        val warmAvgMs = warmSamplesMs.average()
        val warmP95Ms = warmSamplesMs.sorted()[((warmSamplesMs.size * 0.95).toInt()).coerceAtMost(warmSamplesMs.lastIndex)]

        println(
            "PERF_BENCH repo_collectSnapshot: cold=${"%.2f".format(coldNs / 1_000_000.0)}ms " +
                "warmAvg=${"%.2f".format(warmAvgMs)}ms warmP95=${"%.2f".format(warmP95Ms)}ms"
        )
        assertTrue(coldNs > 0L)
    }

    @Test
    fun `benchmark splash overlay recompositions per animation progression`() {
        var recompositions = 0
        composeTestRule.mainClock.autoAdvance = false

        composeTestRule.setContent {
            DeviceInfoTheme(themeMode = ThemeMode.LIGHT, dynamicColor = false) {
                DeviceInfoSplitSplashOverlay(
                    isAppReady = true,
                    onSplashFinished = {}
                )
                SideEffect {
                    recompositions++
                }
            }
        }

        // Advance frame by frame through phase 1 + phase 2 + phase 3
        repeat(20) {
            composeTestRule.mainClock.advanceTimeBy(32L)
            composeTestRule.waitForIdle()
        }

        println("PERF_BENCH splash_root_recompositions=$recompositions")
        assertTrue(recompositions >= 1)
    }

    @Test
    fun `benchmark hardware screen with 60 sensors initial composition time`() {
        val sensors = (1..60).map { idx ->
            SensorDetail(
                displayName = "Precision Sensor #$idx",
                rawName = "vendor.sensor.raw_$idx",
                typeName = "Sensor Type $idx",
                stringType = "android.sensor.type_$idx",
                rawType = Sensor.TYPE_ACCELEROMETER + idx,
                vendor = "VendorCorp",
                version = 1,
                powerMa = 0.25f,
                resolution = 0.01f,
                maxRange = 100f,
                isWakeUp = idx % 5 == 0
            )
        }
        val snapshot = sampleSnapshot(sensors = sensors)

        val composeNs = measureNanoTime {
            composeTestRule.setContent {
                DeviceInfoTheme(themeMode = ThemeMode.DARK, dynamicColor = false) {
                    HardwareScreen(
                        hardware = snapshot.hardware,
                        onCopy = { _, _ -> }
                    )
                }
            }
            composeTestRule.waitForIdle()
        }

        println("PERF_BENCH hardware_60_sensors_compose=${"%.2f".format(composeNs / 1_000_000.0)}ms")
        assertTrue(composeNs > 0L)
    }

    @Composable
    private fun ScopedOverviewHost(
        readSnapshot: () -> DeviceDiagnosticsSnapshot,
        onRecomposed: () -> Unit
    ) {
        val current = readSnapshot()
        OverviewScreen(
            snapshot = current,
            onCopy = { _, _ -> },
            onNavigateToAccess = {},
            onNavigateToIntegrity = {},
            onNavigateToHardware = {},
            onNavigateToBatteryStorage = {}
        )
        SideEffect { onRecomposed() }
    }

    @Test
    fun `benchmark theme and overview recomposition count on snapshot updates`() {
        val isInitialReady by mutableStateOf(true)
        var snapshot by mutableStateOf(sampleSnapshot())
        var themeBlockRecompositions = 0
        var overviewBodyRecompositions = 0

        composeTestRule.setContent {
            // Post-optimization MainActivity only observes isInitialReady above DeviceInfoTheme;
            // Overview destination collects snapshot inside its own NavHost composable scope.
            if (isInitialReady) {
                DeviceInfoTheme(themeMode = ThemeMode.DARK, dynamicColor = false) {
                    SideEffect { themeBlockRecompositions++ }
                    ScopedOverviewHost(
                        readSnapshot = { snapshot },
                        onRecomposed = { overviewBodyRecompositions++ }
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        val initialTheme = themeBlockRecompositions
        val initialOverview = overviewBodyRecompositions

        // 5 periodic polling ticks where payload is identical except lastUpdatedMillis -> filtered by hasSamePayloadAs
        repeat(5) { tick ->
            val candidate = snapshot.copy(lastUpdatedMillis = snapshot.lastUpdatedMillis + 5_000L * (tick + 1))
            if (!snapshot.hasSamePayloadAs(candidate)) {
                snapshot = candidate
            }
            composeTestRule.waitForIdle()
        }
        val unchangedTheme = themeBlockRecompositions - initialTheme
        val unchangedOverview = overviewBodyRecompositions - initialOverview

        val afterUnchangedTheme = themeBlockRecompositions
        val afterUnchangedOverview = overviewBodyRecompositions

        // 5 ticks where real telemetry changes (battery% ticks down) -> Overview updates, Theme does NOT recompose
        repeat(5) { tick ->
            val candidate = snapshot.copy(
                overview = snapshot.overview.copy(batteryPercent = 84 - tick),
                lastUpdatedMillis = snapshot.lastUpdatedMillis + 5_000L * (tick + 10)
            )
            if (!snapshot.hasSamePayloadAs(candidate)) {
                snapshot = candidate
            }
            composeTestRule.waitForIdle()
        }

        println(
            "PERF_BENCH overview_polling_5_ticks: unchanged(theme=$unchangedTheme, overview=$unchangedOverview) " +
                "changed(theme=${themeBlockRecompositions - afterUnchangedTheme}, " +
                "overview=${overviewBodyRecompositions - afterUnchangedOverview})"
        )
        assertTrue(themeBlockRecompositions == initialTheme)
    }

    @Test
    fun `benchmark pdf report build and generation timings`() {
        val sensors = (1..40).map { idx ->
            SensorDetail(
                displayName = "Sensor $idx",
                rawName = "raw_$idx",
                typeName = "Accelerometer",
                stringType = "android.sensor.accelerometer",
                rawType = Sensor.TYPE_ACCELEROMETER,
                vendor = "Bosch",
                version = 2,
                powerMa = 0.18f,
                resolution = 0.001f,
                maxRange = 78.4f,
                isWakeUp = false
            )
        }
        val snapshot = sampleSnapshot(sensors = sensors)
        val buildNs = measureNanoTime {
            DeviceReportBuilder.build(
                snapshot = snapshot,
                appVersion = "1.1.0",
                generatedAtMillis = 1_700_000_000_000L,
                integrityReport = null
            )
        }
        val doc = DeviceReportBuilder.build(
            snapshot = snapshot,
            appVersion = "1.1.0",
            generatedAtMillis = 1_700_000_000_000L,
            integrityReport = null
        )
        val sessionFactory = {
            object : DeviceReportPdfGenerator.PdfDocumentSession {
                override fun startPage(width: Int, height: Int, pageNumber: Int): DeviceReportPdfGenerator.PdfPageHandle {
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

                override fun finishPage(page: DeviceReportPdfGenerator.PdfPageHandle) = Unit

                override fun writeTo(outputStream: java.io.OutputStream) {
                    outputStream.write("%PDF-1.4\n".toByteArray())
                }

                override fun close() = Unit
            }
        }
        val pdfNs = measureNanoTime {
            val out = java.io.ByteArrayOutputStream(32 * 1024)
            DeviceReportPdfGenerator.generateToStream(doc, out, sessionFactory)
        }
        println(
            "PERF_BENCH pdf_report_40_sensors: build=${"%.2f".format(buildNs / 1_000_000.0)}ms " +
                "pdfGen=${"%.2f".format(pdfNs / 1_000_000.0)}ms"
        )
        assertTrue(pdfNs > 0L)
    }

    @Test
    fun `benchmark linear meter and spec row composition with reduced motion reads`() {
        var progress by mutableStateOf(0.25f)
        val rows = (1..30).map { idx ->
            com.example.model.SpecRow(
                label = "Property $idx",
                value = "Value $idx",
                isMonospace = idx % 2 == 0,
                tone = if (idx % 5 == 0) StatusTone.POSITIVE else null
            )
        }
        composeTestRule.mainClock.autoAdvance = false
        val composeNs = measureNanoTime {
            composeTestRule.setContent {
                DeviceInfoTheme(themeMode = ThemeMode.DARK, dynamicColor = false) {
                    androidx.compose.foundation.layout.Column {
                        repeat(8) { idx ->
                            com.example.ui.components.ExpressiveLinearMeter(
                                progress = (progress + idx * 0.05f).coerceIn(0f, 1f)
                            )
                        }
                        rows.forEach { row ->
                            SpecRowItem(row = row, onCopy = { _, _ -> })
                        }
                    }
                }
            }
            composeTestRule.waitForIdle()
        }

        val frameNs = measureNanoTime {
            progress = 0.85f
            composeTestRule.waitForIdle()
            repeat(15) {
                composeTestRule.mainClock.advanceTimeBy(16L)
                composeTestRule.waitForIdle()
            }
        }
        println(
            "PERF_BENCH meters_and_30_rows: initialCompose=${"%.2f".format(composeNs / 1_000_000.0)}ms " +
                "anim15Frames=${"%.2f".format(frameNs / 1_000_000.0)}ms"
        )
        assertTrue(composeNs > 0L)
    }

    private fun sampleSnapshot(sensors: List<SensorDetail> = emptyList()): DeviceDiagnosticsSnapshot {
        val root = RootStatusInfo(
            state = RootDetectionState.NOT_DETECTED,
            headline = "Not Available",
            explanation = "No root detected.",
            suBinaryFound = false,
            suBinaryPaths = emptyList(),
            magiskInstalled = false,
            kernelSuInstalled = false,
            aPatchInstalled = false,
            detectedRootManager = "Not Detected",
            installedManagers = emptyList(),
            rootAccessVerified = false,
            testKeysDetected = false,
            busyBoxFound = false,
            checkNotes = emptyList()
        )
        val shizuku = ShizukuStatusInfo(
            state = ShizukuConnectionState.NOT_RUNNING,
            headline = "Not Running",
            explanation = "Stopped.",
            isInstalled = false,
            installedVersion = null,
            implementationName = null,
            managerPackageName = null,
            isServiceRunning = false,
            apiVersion = null,
            serverUid = null,
            permissionGranted = null,
            binderAccessible = false,
            isPreV11 = false,
            shouldShowRationale = false,
            lastPermissionDenied = false
        )
        val adb = AdbInfo(
            usbDebuggingEnabled = false,
            developerOptionsEnabled = false,
            authorizationState = AdbAuthorizationState.DISABLED,
            statusHeadline = "Disabled",
            statusTone = StatusTone.NEUTRAL,
            statusExplanation = "Disabled.",
            usbConnectionSummary = "Not connected",
            adbProperties = emptyList(),
            restrictionNotes = emptyList()
        )
        return DeviceDiagnosticsSnapshot(
            overview = OverviewInfo(
                manufacturer = "Google",
                model = "Pixel 9 Pro",
                deviceName = "Pixel 9 Pro",
                marketCodename = "caiman",
                androidVersion = "16",
                apiLevel = 36,
                securityPatchLevel = "2026-04-05",
                cpuArchitecture = "arm64-v8a",
                totalRamBytes = 16_000_000_000L,
                usedRamBytes = 6_400_000_000L,
                ramUsagePercent = 40,
                internalStorageTotalBytes = 256_000_000_000L,
                internalStorageUsedBytes = 64_000_000_000L,
                internalStoragePercent = 25,
                batteryPercent = 85,
                isCharging = false,
                screenResolution = "1280 × 2856",
                refreshRateHz = 120f,
                rootSummary = "Not Available",
                rootTone = StatusTone.CRITICAL,
                shizukuSummary = "Not Running",
                shizukuTone = StatusTone.NEUTRAL
            ),
            hardware = HardwareInfo(
                cpu = CpuInfo("arm64-v8a", listOf("arm64-v8a"), 8, "tensor", "Tensor G4", "Google", "G4", emptyList(), false, null),
                gpu = GpuInfo("Mali-G715", "ARM", "3.2", "3.20", 16384, true, "1.3", emptyList()),
                ram = RamInfo(16_000_000_000L, 9_600_000_000L, 6_400_000_000L, 40, false, 500_000_000L),
                display = DisplayInfo("1280 × 2856", 1280, 2856, 480, "xxhdpi", 120f, listOf(60f, 120f), 480f, 480f, 6.3, emptyList(), true, true, true),
                sensors = sensors
            ),
            system = SystemInfo("16", 36, "BP2A", "fingerprint", "6.1.0", "2026-04-05", "locked", "arm64-v8a", "Google", "Pixel 9 Pro", "caiman", listOf("arm64-v8a"), null, emptyList()),
            access = AccessInfo(root, shizuku, adb),
            battery = BatteryInfo(85, "Discharging", false, "Battery", 30.0f, 4100, "Li-ion", "Good", 4700.0, null, null, null, null),
            storage = StorageInfo(256_000_000_000L, 64_000_000_000L, 192_000_000_000L, 25, emptyList(), null),
            connectivity = ConnectivityInfo(true, "Connected", "Wi-Fi", true, true, 866, 5180, -52, "Wi-Fi 6", "192.168.1.20", null, false, false, null, null, null, null, null, emptyList()),
            lastUpdatedMillis = 1_700_000_000_000L
        )
    }
}
