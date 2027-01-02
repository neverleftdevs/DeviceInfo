package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.adb.AdbInfoCollector
import com.example.data.battery.BatteryInfoCollector
import com.example.data.connectivity.ConnectivityInfoCollector
import com.example.data.connectivity.InternetSpeedTester
import com.example.data.connectivity.SpeedTestDownloadEndpoint
import com.example.data.connectivity.SpeedTestEndpoints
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
import com.example.data.system.SystemInfoCollector
import com.example.model.ConnectivityInfo
import com.example.model.SpeedTestPhase
import com.example.navigation.DeviceInfoApp
import com.example.ui.screens.SpeedTestScreen
import com.example.ui.theme.DeviceInfoTheme
import com.example.viewmodel.DeviceInfoViewModel
import com.example.viewmodel.SettingsViewModel
import com.example.viewmodel.SpeedTestViewModel
import com.example.viewmodel.UpdateViewModel
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.IOException

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class InternetSpeedTestFeatureTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun fakeSpeedTestClient(): OkHttpClient {
        val downloadChunk = ByteArray(128 * 1024) { 0x5A }
        val interceptor = Interceptor { chain ->
            val request = chain.request()
            val url = request.url.toString()
            when {
                url.contains("ping") -> {
                    Thread.sleep(5)
                    Response.Builder()
                        .request(request)
                        .protocol(Protocol.HTTP_1_1)
                        .code(200)
                        .message("OK")
                        .body(ByteArray(0).toResponseBody("application/octet-stream".toMediaType()))
                        .build()
                }
                url.contains("download") -> {
                    Thread.sleep(8)
                    Response.Builder()
                        .request(request)
                        .protocol(Protocol.HTTP_1_1)
                        .code(200)
                        .message("OK")
                        .body(downloadChunk.toResponseBody("application/octet-stream".toMediaType()))
                        .build()
                }
                url.contains("upload") -> {
                    val sink = Buffer()
                    request.body?.writeTo(sink)
                    sink.clear()
                    Thread.sleep(6)
                    Response.Builder()
                        .request(request)
                        .protocol(Protocol.HTTP_1_1)
                        .code(200)
                        .message("OK")
                        .body("ok".toResponseBody("text/plain".toMediaType()))
                        .build()
                }
                else -> throw IOException("Unexpected URL: $url")
            }
        }
        return OkHttpClient.Builder().addInterceptor(interceptor).build()
    }

    private fun failingClient(): OkHttpClient {
        val interceptor = Interceptor {
            throw IOException("Unable to resolve host \"speed.cloudflare.com\"")
        }
        return OkHttpClient.Builder().addInterceptor(interceptor).build()
    }

    private fun sampleOnlineConnectivity(): ConnectivityInfo = ConnectivityInfo(
        isConnected = true,
        connectionStatus = "Connected (Validated)",
        activeTransport = "Wi-Fi",
        wifiEnabled = true,
        wifiConnected = true,
        wifiLinkSpeedMbps = 866,
        wifiFrequencyMhz = 5180,
        wifiRssiDbm = -52,
        wifiStandard = "Wi-Fi 6 (802.11ax)",
        ipv4Address = "192.168.1.42",
        ipv6Address = null,
        isMetered = false,
        isVpnActive = false,
        downstreamBandwidthKbps = 250_000,
        upstreamBandwidthKbps = 120_000,
        mobileNetworkOperator = null,
        mobileNetworkType = null,
        simState = null,
        privacyNotes = emptyList()
    )

    @Test
    fun speedTesterMeasuresPingDownloadAndUploadThroughOkHttp() = runBlocking {
        val tester = InternetSpeedTester(
            okHttpClient = fakeSpeedTestClient(),
            endpoints = SpeedTestEndpoints(
                serverLabel = "Local Test Edge",
                pingUrl = "https://local.test/ping",
                fallbackPingUrl = "",
                downloadUrl = "https://local.test/download",
                uploadUrl = "https://local.test/upload"
            ),
            pingCount = 3,
            downloadDurationMs = 300L,
            uploadDurationMs = 300L,
            parallelDownloadStreams = 2,
            parallelUploadStreams = 1
        )

        val states = tester.runSpeedTest("Wi-Fi · Wi-Fi 6").toList()
        val phases = states.map { it.phase }
        assertTrue(SpeedTestPhase.PING in phases)
        assertTrue(SpeedTestPhase.DOWNLOAD in phases)
        assertTrue(SpeedTestPhase.UPLOAD in phases)

        val finalState = states.last()
        assertEquals(SpeedTestPhase.COMPLETED, finalState.phase)
        assertNotNull(finalState.pingMs)
        assertNotNull(finalState.jitterMs)
        assertTrue((finalState.downloadMbps ?: 0.0) > 0.0)
        assertTrue((finalState.uploadMbps ?: 0.0) > 0.0)
        assertTrue(finalState.bytesTransferred > 0L)
        assertTrue(finalState.downloadSamples.isNotEmpty())
        assertTrue(finalState.uploadSamples.isNotEmpty())
    }

    @Test
    fun speedTesterEmitsErrorStateWhenNetworkUnreachable() = runBlocking {
        val tester = InternetSpeedTester(
            okHttpClient = failingClient(),
            endpoints = SpeedTestEndpoints(
                serverLabel = "Offline Edge",
                pingUrl = "https://local.test/ping",
                fallbackPingUrl = "",
                downloadUrl = "https://local.test/download",
                uploadUrl = "https://local.test/upload"
            ),
            pingCount = 2
        )

        val states = tester.runSpeedTest("Offline").toList()
        val finalState = states.last()
        assertEquals(SpeedTestPhase.ERROR, finalState.phase)
        assertTrue(finalState.errorMessage?.isNotBlank() == true)
    }

    @Test
    fun speedTesterFallsBackWhenPrimaryDownloadAndUploadReturn404() = runBlocking {
        val downloadChunk = ByteArray(128 * 1024) { 0x42 }
        val interceptor = Interceptor { chain ->
            val request = chain.request()
            val url = request.url.toString()
            when {
                url == "https://primary.test/ping" -> {
                    Response.Builder()
                        .request(request)
                        .protocol(Protocol.HTTP_1_1)
                        .code(404)
                        .message("Not Found")
                        .body(ByteArray(0).toResponseBody("text/plain".toMediaType()))
                        .build()
                }
                url == "https://fallback.test/ping" -> {
                    Thread.sleep(4)
                    Response.Builder()
                        .request(request)
                        .protocol(Protocol.HTTP_1_1)
                        .code(204)
                        .message("No Content")
                        .body(ByteArray(0).toResponseBody("text/plain".toMediaType()))
                        .build()
                }
                url == "https://primary.test/download" -> {
                    Response.Builder()
                        .request(request)
                        .protocol(Protocol.HTTP_1_1)
                        .code(404)
                        .message("Not Found")
                        .body(ByteArray(0).toResponseBody("text/plain".toMediaType()))
                        .build()
                }
                url == "https://fallback.test/download" -> {
                    Thread.sleep(6)
                    Response.Builder()
                        .request(request)
                        .protocol(Protocol.HTTP_1_1)
                        .code(200)
                        .message("OK")
                        .body(downloadChunk.toResponseBody("application/octet-stream".toMediaType()))
                        .build()
                }
                url == "https://primary.test/upload" -> {
                    val sink = Buffer()
                    request.body?.writeTo(sink)
                    sink.clear()
                    Response.Builder()
                        .request(request)
                        .protocol(Protocol.HTTP_1_1)
                        .code(404)
                        .message("Not Found")
                        .body(ByteArray(0).toResponseBody("text/plain".toMediaType()))
                        .build()
                }
                url == "https://fallback.test/upload" -> {
                    val sink = Buffer()
                    request.body?.writeTo(sink)
                    sink.clear()
                    Thread.sleep(6)
                    Response.Builder()
                        .request(request)
                        .protocol(Protocol.HTTP_1_1)
                        .code(200)
                        .message("OK")
                        .body("ok".toResponseBody("text/plain".toMediaType()))
                        .build()
                }
                else -> throw IOException("Unexpected URL: $url")
            }
        }
        val tester = InternetSpeedTester(
            okHttpClient = OkHttpClient.Builder().addInterceptor(interceptor).build(),
            endpoints = SpeedTestEndpoints(
                serverLabel = "Primary Edge",
                pingUrl = "https://primary.test/ping",
                fallbackPingUrl = "https://fallback.test/ping",
                downloadUrl = "https://primary.test/download",
                uploadUrl = "https://primary.test/upload",
                fallbackDownloadEndpoints = listOf(
                    SpeedTestDownloadEndpoint("Fallback Edge (HTTPS)", "https://fallback.test/download")
                ),
                fallbackUploadUrls = listOf("https://fallback.test/upload")
            ),
            pingCount = 3,
            downloadDurationMs = 260L,
            uploadDurationMs = 260L,
            parallelDownloadStreams = 2,
            parallelUploadStreams = 1
        )

        val finalState = tester.runSpeedTest("Wi-Fi").toList().last()
        assertEquals(SpeedTestPhase.COMPLETED, finalState.phase)
        assertEquals("Fallback Edge (HTTPS)", finalState.serverLabel)
        assertTrue((finalState.downloadMbps ?: 0.0) > 0.0)
        assertTrue((finalState.uploadMbps ?: 0.0) > 0.0)
    }

    @Test
    fun speedTesterReportsFriendlyMessageWhenAllDownloadServersReturn404() = runBlocking {
        val interceptor = Interceptor { chain ->
            val request = chain.request()
            val url = request.url.toString()
            if (url.contains("ping")) {
                Response.Builder()
                    .request(request)
                    .protocol(Protocol.HTTP_1_1)
                    .code(204)
                    .message("No Content")
                    .body(ByteArray(0).toResponseBody("text/plain".toMediaType()))
                    .build()
            } else {
                Response.Builder()
                    .request(request)
                    .protocol(Protocol.HTTP_1_1)
                    .code(404)
                    .message("Not Found")
                    .body(ByteArray(0).toResponseBody("text/plain".toMediaType()))
                    .build()
            }
        }
        val tester = InternetSpeedTester(
            okHttpClient = OkHttpClient.Builder().addInterceptor(interceptor).build(),
            endpoints = SpeedTestEndpoints(
                serverLabel = "Primary Edge",
                pingUrl = "https://primary.test/ping",
                fallbackPingUrl = "",
                downloadUrl = "https://primary.test/download",
                uploadUrl = "https://primary.test/upload",
                fallbackDownloadEndpoints = listOf(
                    SpeedTestDownloadEndpoint("Fallback Edge", "https://fallback.test/download")
                )
            ),
            pingCount = 2
        )

        val finalState = tester.runSpeedTest("Wi-Fi").toList().last()
        assertEquals(SpeedTestPhase.ERROR, finalState.phase)
        assertTrue(finalState.errorMessage?.contains("404") == true)
        assertTrue(finalState.errorMessage?.contains("fallback", ignoreCase = true) == true)
    }

    @Test
    fun viewModelReportsOfflineErrorWhenDisconnected() {
        val vm = SpeedTestViewModel()
        val offline = sampleOnlineConnectivity().copy(
            isConnected = false,
            connectionStatus = "Disconnected",
            activeTransport = "Offline"
        )
        vm.startTest(offline)
        assertEquals(SpeedTestPhase.ERROR, vm.state.value.phase)
        assertTrue(vm.state.value.errorMessage?.contains("offline", ignoreCase = true) == true)
    }

    @Test
    fun speedTestScreenRendersAndRunsEndToEnd() {
        val tester = InternetSpeedTester(
            okHttpClient = fakeSpeedTestClient(),
            endpoints = SpeedTestEndpoints(
                serverLabel = "Test Edge",
                pingUrl = "https://local.test/ping",
                fallbackPingUrl = "",
                downloadUrl = "https://local.test/download",
                uploadUrl = "https://local.test/upload"
            ),
            pingCount = 3,
            downloadDurationMs = 260L,
            uploadDurationMs = 260L,
            parallelDownloadStreams = 2,
            parallelUploadStreams = 1
        )
        val vm = SpeedTestViewModel(tester)

        composeTestRule.setContent {
            DeviceInfoTheme {
                SpeedTestScreen(
                    viewModel = vm,
                    connectivity = sampleOnlineConnectivity(),
                    onCopy = { _, _ -> },
                    onBack = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("speed_test_gauge_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("speed_test_action_button").assertIsDisplayed().performClick()

        composeTestRule.waitUntil(timeoutMillis = 6_000L) {
            vm.state.value.phase == SpeedTestPhase.COMPLETED
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("speed_metric_ping").assertIsDisplayed()
        composeTestRule.onNodeWithTag("speed_metric_download").assertIsDisplayed()
        composeTestRule.onNodeWithTag("speed_metric_upload").assertIsDisplayed()
        composeTestRule.onNodeWithTag("speed_test_action_button")
            .assertTextContains("Run Speed Test Again")
    }

    @Test
    fun navigationFromOverviewAndNetworkTabOpensSpeedTestScreen() {
        val context = ApplicationProvider.getApplicationContext<android.app.Application>()
        val deviceInfoRepo = DeviceInfoRepository(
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
            connectivityCollector = ConnectivityInfoCollector(context)
        )
        val deviceInfoVm = DeviceInfoViewModel(deviceInfoRepo)
        val settingsVm = SettingsViewModel(SettingsRepository(context))
        val updateVm = UpdateViewModel(UpdateRepository(context))
        val speedTestVm = SpeedTestViewModel()

        composeTestRule.setContent {
            DeviceInfoTheme {
                DeviceInfoApp(
                    widthSizeClass = WindowWidthSizeClass.Compact,
                    deviceInfoViewModel = deviceInfoVm,
                    settingsViewModel = settingsVm,
                    updateViewModel = updateVm,
                    speedTestViewModel = speedTestVm
                )
            }
        }

        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            deviceInfoVm.isInitialLoadComplete.value
        }
        composeTestRule.waitForIdle()

        // 1. Open Speed Test via Beszel Command Palette
        composeTestRule.onNodeWithTag("beszel_navbar_search").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("beszel_command_palette_input").performTextInput("Speed Test")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("palette_item_speed_test").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("speed_test_gauge_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("speed_test_back_button").performClick()
        composeTestRule.waitForIdle()

        // 2. Open Speed Test from Battery & Storage via Command Palette -> Network tab
        composeTestRule.onNodeWithTag("beszel_navbar_search").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("beszel_command_palette_input").performTextInput("Battery")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("palette_item_battery_&_storage").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("power_tab_connectivity").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("connectivity_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("network_speed_test_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("speed_test_gauge_card").assertIsDisplayed()
    }
}
