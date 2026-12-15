package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.data.system.HttpPlayIntegrityBackendVerifier
import com.example.data.system.IntegrityCollector
import com.example.data.system.PlayIntegrityBackendVerdicts
import com.example.data.system.PlayIntegrityBackendVerifier
import com.example.data.system.PlayIntegrityConfig
import com.example.data.system.PlayIntegrityDataSource
import com.example.model.IntegrityCheckItem
import com.example.model.IntegrityCheckOutcome
import com.example.model.IntegrityReport
import com.example.model.PlayIntegrityReport
import com.example.model.PlayIntegrityRequestStatus
import com.example.model.PlayIntegrityVerdict
import com.example.model.StatusTone
import com.example.model.ThemeMode
import com.example.ui.screens.IntegrityScreen
import com.example.ui.screens.IntegrityUiMapper
import com.example.ui.theme.DeviceInfoTheme
import com.example.viewmodel.IntegrityUiState
import com.google.android.gms.tasks.Task
import com.google.android.play.core.integrity.IntegrityDialogRequest
import com.google.android.play.core.integrity.IntegrityManager
import com.google.android.play.core.integrity.IntegrityTokenRequest
import com.google.android.play.core.integrity.IntegrityTokenResponse
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class IntegrityScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    private val dummyManager = object : IntegrityManager {
        override fun requestIntegrityToken(request: IntegrityTokenRequest): Task<IntegrityTokenResponse> {
            throw UnsupportedOperationException("Use injected tokenRequester in unit tests")
        }

        override fun showDialog(request: IntegrityDialogRequest): Task<Int> {
            throw UnsupportedOperationException("Not used in unit tests")
        }
    }

    private fun passingLocalCollector(
        playDataSource: PlayIntegrityDataSource,
        props: Map<String, String> = mapOf(
            "ro.boot.verifiedbootstate" to "green",
            "ro.boot.flash.locked" to "1",
            "ro.boot.vbmeta.device_state" to "locked",
            "ro.boot.veritymode" to "enforcing",
            "ro.debuggable" to "0"
        ),
        seLinuxSysfs: String? = "1",
        patchDate: String = "2026-10-05",
        moduleVersion: String? = "2026-10-01"
    ): IntegrityCollector = IntegrityCollector(
        context = context,
        playIntegrityDataSource = playDataSource,
        propertyReader = { key -> props[key] },
        seLinuxEnforceReader = { seLinuxSysfs },
        securityPatchProvider = { patchDate },
        buildTypeProvider = { "user" },
        buildTagsProvider = { "release-keys" },
        sdkIntProvider = { 36 },
        currentDateProvider = { LocalDate.of(2026, 12, 15) },
        playSystemModuleVersionProvider = { moduleVersion }
    )

    private fun sampleReport(
        deviceChecks: List<IntegrityCheckItem> = defaultLocalChecks(),
        playIntegrity: PlayIntegrityReport = defaultPlayIntegrity(
            apiAvailable = true,
            serverConfigured = false,
            outcome = IntegrityCheckOutcome.NOT_CONFIGURED,
            requestStatus = PlayIntegrityRequestStatus.NOT_CONFIGURED
        )
    ): IntegrityReport {
        val allOutcomes = deviceChecks.map { it.outcome } + playIntegrity.verdicts.map { it.outcome }
        return IntegrityReport(
            checkedAtMillis = 1_700_000_000_000L,
            deviceChecks = deviceChecks,
            playIntegrity = playIntegrity,
            passedCount = allOutcomes.count { it == IntegrityCheckOutcome.PASSED },
            warningCount = allOutcomes.count { it == IntegrityCheckOutcome.WARNING },
            failedCount = allOutcomes.count { it == IntegrityCheckOutcome.FAILED },
            unavailableCount = allOutcomes.count {
                it == IntegrityCheckOutcome.UNAVAILABLE || it == IntegrityCheckOutcome.NOT_CONFIGURED
            }
        )
    }

    private fun defaultLocalChecks(): List<IntegrityCheckItem> = listOf(
        IntegrityCheckItem(
            id = "verified_boot",
            title = "Verified Boot Status",
            value = "Green (Verified)",
            detail = "Boot image passed cryptographic verification.",
            outcome = IntegrityCheckOutcome.PASSED
        ),
        IntegrityCheckItem(
            id = "bootloader_lock",
            title = "Bootloader Lock Status",
            value = "Locked",
            detail = "System boot property reports the bootloader is locked.",
            outcome = IntegrityCheckOutcome.PASSED
        ),
        IntegrityCheckItem(
            id = "boot_state",
            title = "Boot State & dm-verity",
            value = "vbmeta=locked · verity=enforcing",
            detail = "Boot state locked and dm-verity enforcing.",
            outcome = IntegrityCheckOutcome.PASSED
        ),
        IntegrityCheckItem(
            id = "selinux_status",
            title = "SELinux Enforcement",
            value = "Enforcing",
            detail = "SELinux is enforcing.",
            outcome = IntegrityCheckOutcome.PASSED
        ),
        IntegrityCheckItem(
            id = "build_indicators",
            title = "Firmware Build Indicators",
            value = "user / release-keys",
            detail = "Production user build signed with release-keys.",
            outcome = IntegrityCheckOutcome.PASSED
        ),
        IntegrityCheckItem(
            id = "security_patch",
            title = "Android Security Patch",
            value = "2026-10-05",
            detail = "Security patch level is recent.",
            outcome = IntegrityCheckOutcome.PASSED
        ),
        IntegrityCheckItem(
            id = "play_system_update",
            title = "Google Play System Update",
            value = "2026-10-01",
            detail = "Reported by Mainline module metadata.",
            outcome = IntegrityCheckOutcome.PASSED
        )
    )

    private fun defaultPlayIntegrity(
        apiAvailable: Boolean,
        serverConfigured: Boolean,
        outcome: IntegrityCheckOutcome,
        requestStatus: PlayIntegrityRequestStatus,
        detail: String = "Requires Play Console Cloud Project & backend verification server"
    ) = PlayIntegrityReport(
        apiAvailable = apiAvailable,
        cloudProjectConfigured = serverConfigured,
        serverVerificationConfigured = serverConfigured,
        tokenAcquired = requestStatus == PlayIntegrityRequestStatus.VERIFIED,
        statusHeadline = if (apiAvailable) "Server Verification Not Configured" else "Play Integrity API Unavailable",
        statusExplanation = if (apiAvailable) "Play Integrity SDK is ready, backend not configured." else "Google Play Services not present.",
        verdicts = listOf(
            PlayIntegrityVerdict("MEETS_BASIC_INTEGRITY", outcome, detail),
            PlayIntegrityVerdict("MEETS_DEVICE_INTEGRITY", outcome, detail),
            PlayIntegrityVerdict("MEETS_STRONG_INTEGRITY", outcome, detail)
        ),
        requestStatus = requestStatus
    )

    // --- Scenario 1: Local checks pass, Google integrity checks fail ---
    @Test
    fun `scenario 1 - local checks pass and Google integrity checks fail reports Failed overall`() = runTest {
        val dataSource = PlayIntegrityDataSource(
            context = context,
            config = PlayIntegrityConfig(cloudProjectNumber = 123456L, verificationEndpointUrl = "https://example.invalid/verify"),
            packageChecker = { true },
            networkChecker = { true },
            managerFactory = { dummyManager },
            tokenRequester = { _, _, _ -> Result.success("encrypted-token") },
            backendVerifier = object : PlayIntegrityBackendVerifier {
                override suspend fun verifyToken(token: String, nonce: String, packageName: String) =
                    Result.success(PlayIntegrityBackendVerdicts(false, false, false))
            }
        )

        val report = passingLocalCollector(dataSource).runFullCheck()
        assertEquals(7, report.localPassedCount)
        assertEquals(0, report.localFailedCount)
        assertEquals(0, report.playPassedCount)
        assertEquals(3, report.playFailedCount)
        assertEquals(7, report.passedCount)
        assertEquals(3, report.failedCount)

        val verdict = IntegrityUiMapper.resolveReportVerdict(report)
        assertEquals("Failed", verdict.label)
        assertEquals(StatusTone.CRITICAL, verdict.tone)
        assertTrue(verdict.summary.contains("do not override", ignoreCase = true))

        val (header, headerTone) = IntegrityUiMapper.mapPlayIntegrityHeader(report.playIntegrity)
        assertEquals("Failed", header)
        assertEquals(StatusTone.CRITICAL, headerTone)

        composeTestRule.setContent {
            DeviceInfoTheme(themeMode = ThemeMode.LIGHT, dynamicColor = false) {
                IntegrityScreen(uiState = IntegrityUiState.Ready(report), onRefresh = {}, onBack = {})
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("integrity_overall_status_label")
            .assertIsDisplayed()
            .assertTextEquals("Failed")
        composeTestRule.onNodeWithTag("integrity_local_summary").assertIsDisplayed()
        composeTestRule.onNodeWithTag("integrity_play_summary").assertIsDisplayed()
    }

    // --- Scenario 2: Local checks pass, Google integrity checks are unavailable ---
    @Test
    fun `scenario 2 - local checks pass and Google integrity unavailable never shows green Passed`() = runTest {
        val dataSource = PlayIntegrityDataSource(
            context = context,
            config = PlayIntegrityConfig(cloudProjectNumber = 123456L, verificationEndpointUrl = "https://example.invalid/verify"),
            packageChecker = { false },
            networkChecker = { true }
        )

        val report = passingLocalCollector(dataSource).runFullCheck()
        assertEquals(7, report.localPassedCount)
        assertEquals(0, report.playPassedCount)
        assertEquals(3, report.playUnavailableCount)
        assertEquals(7, report.passedCount)
        assertEquals(3, report.unavailableCount)
        assertEquals(PlayIntegrityRequestStatus.UNAVAILABLE, report.playIntegrity.requestStatus)

        val verdict = IntegrityUiMapper.resolveReportVerdict(report)
        assertEquals("Local Only", verdict.label)
        assertEquals(StatusTone.WARNING, verdict.tone)
        assertTrue(verdict.isPartialCoverage)

        val (header, headerTone) = IntegrityUiMapper.mapPlayIntegrityHeader(report.playIntegrity)
        assertEquals("Unavailable", header)
        assertEquals(StatusTone.NEUTRAL, headerTone)
    }

    // --- Scenario 3: Google Basic Integrity passes, Device Integrity fails ---
    @Test
    fun `scenario 3 - Google Basic passes and Device Integrity fails marks Device Failed and overall Failed`() = runTest {
        val dataSource = PlayIntegrityDataSource(
            context = context,
            config = PlayIntegrityConfig(cloudProjectNumber = 123456L, verificationEndpointUrl = "https://example.invalid/verify"),
            packageChecker = { true },
            networkChecker = { true },
            managerFactory = { dummyManager },
            tokenRequester = { _, _, _ -> Result.success("encrypted-token") },
            backendVerifier = object : PlayIntegrityBackendVerifier {
                override suspend fun verifyToken(token: String, nonce: String, packageName: String) =
                    Result.success(
                        PlayIntegrityBackendVerdicts(
                            meetsBasicIntegrity = true,
                            meetsDeviceIntegrity = false,
                            meetsStrongIntegrity = false
                        )
                    )
            }
        )

        val report = passingLocalCollector(dataSource).runFullCheck()
        val verdictsByName = report.playIntegrity.verdicts.associateBy { it.name }
        assertEquals(IntegrityCheckOutcome.PASSED, verdictsByName["MEETS_BASIC_INTEGRITY"]?.outcome)
        assertEquals(IntegrityCheckOutcome.FAILED, verdictsByName["MEETS_DEVICE_INTEGRITY"]?.outcome)
        assertEquals(IntegrityCheckOutcome.FAILED, verdictsByName["MEETS_STRONG_INTEGRITY"]?.outcome)
        assertEquals(1, report.playPassedCount)
        assertEquals(2, report.playFailedCount)

        val verdict = IntegrityUiMapper.resolveReportVerdict(report)
        assertEquals("Failed", verdict.label)
        assertEquals(StatusTone.CRITICAL, verdict.tone)

        composeTestRule.setContent {
            DeviceInfoTheme(themeMode = ThemeMode.AMOLED, dynamicColor = false) {
                IntegrityScreen(uiState = IntegrityUiState.Ready(report), onRefresh = {}, onBack = {})
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("integrity_report_list")
            .performScrollToNode(hasTestTag("play_verdict_MEETS_DEVICE_INTEGRITY"))
        composeTestRule.onNodeWithTag("play_verdict_MEETS_BASIC_INTEGRITY").assertIsDisplayed()
        composeTestRule.onNodeWithTag("play_verdict_MEETS_DEVICE_INTEGRITY").assertIsDisplayed()
        composeTestRule.onNodeWithText("Basic Integrity").assertIsDisplayed()
        composeTestRule.onNodeWithText("Device Integrity").assertIsDisplayed()
    }

    // --- Scenario 4: Strong Integrity is unavailable ---
    @Test
    fun `scenario 4 - Strong Integrity unavailable stays Unavailable while Basic and Device pass`() = runTest {
        val dataSource = PlayIntegrityDataSource(
            context = context,
            config = PlayIntegrityConfig(cloudProjectNumber = 123456L, verificationEndpointUrl = "https://example.invalid/verify"),
            packageChecker = { true },
            networkChecker = { true },
            managerFactory = { dummyManager },
            tokenRequester = { _, _, _ -> Result.success("encrypted-token") },
            backendVerifier = object : PlayIntegrityBackendVerifier {
                override suspend fun verifyToken(token: String, nonce: String, packageName: String) =
                    Result.success(
                        PlayIntegrityBackendVerdicts(
                            meetsBasicIntegrity = true,
                            meetsDeviceIntegrity = true,
                            meetsStrongIntegrity = null
                        )
                    )
            }
        )

        val report = passingLocalCollector(dataSource).runFullCheck()
        val strong = report.playIntegrity.verdicts.first { it.name == "MEETS_STRONG_INTEGRITY" }
        assertEquals(IntegrityCheckOutcome.UNAVAILABLE, strong.outcome)
        assertEquals(StatusTone.NEUTRAL, IntegrityUiMapper.mapOutcome(strong.outcome).tone)
        assertEquals(2, report.playPassedCount)
        assertEquals(0, report.playFailedCount)
        assertEquals(1, report.playUnavailableCount)

        val verdict = IntegrityUiMapper.resolveReportVerdict(report)
        assertEquals("Passed", verdict.label)
        assertEquals(StatusTone.POSITIVE, verdict.tone)
        assertTrue(verdict.isPartialCoverage)
    }

    // --- Scenario 5: Google API request fails ---
    @Test
    fun `scenario 5 - Google API request failure does not report Passed or false Failed verdicts`() = runTest {
        val dataSource = PlayIntegrityDataSource(
            context = context,
            config = PlayIntegrityConfig(cloudProjectNumber = 123456L, verificationEndpointUrl = "https://example.invalid/verify"),
            packageChecker = { true },
            networkChecker = { true },
            managerFactory = { dummyManager },
            tokenRequester = { _, _, _ -> Result.failure(IllegalStateException("GOOGLE_SERVER_UNAVAILABLE")) },
            backendVerifier = object : PlayIntegrityBackendVerifier {
                override suspend fun verifyToken(token: String, nonce: String, packageName: String) =
                    Result.failure<PlayIntegrityBackendVerdicts>(AssertionError("Should not verify when token fails"))
            }
        )

        val report = passingLocalCollector(dataSource).runFullCheck()
        assertEquals(PlayIntegrityRequestStatus.API_ERROR, report.playIntegrity.requestStatus)
        assertEquals(0, report.playPassedCount)
        assertEquals(0, report.playFailedCount)
        assertEquals(3, report.playUnavailableCount)
        assertTrue(report.playIntegrity.verdicts.all { it.outcome == IntegrityCheckOutcome.UNAVAILABLE })

        val (header, headerTone) = IntegrityUiMapper.mapPlayIntegrityHeader(report.playIntegrity)
        assertEquals("API Error", header)
        assertEquals(StatusTone.CRITICAL, headerTone)

        val verdict = IntegrityUiMapper.resolveReportVerdict(report)
        assertEquals("Local Only", verdict.label)
        assertEquals(StatusTone.WARNING, verdict.tone)
    }

    // --- Scenario 6: Network connection is unavailable ---
    @Test
    fun `scenario 6 - network connection unavailable reports Offline and keeps verdicts Unavailable`() = runTest {
        var tokenCalled = false
        val dataSource = PlayIntegrityDataSource(
            context = context,
            config = PlayIntegrityConfig(cloudProjectNumber = 123456L, verificationEndpointUrl = "https://example.invalid/verify"),
            packageChecker = { true },
            networkChecker = { false },
            managerFactory = { dummyManager },
            tokenRequester = { _, _, _ ->
                tokenCalled = true
                Result.success("should-not-run")
            },
            backendVerifier = object : PlayIntegrityBackendVerifier {
                override suspend fun verifyToken(token: String, nonce: String, packageName: String) =
                    Result.failure<PlayIntegrityBackendVerdicts>(AssertionError("Should not run offline"))
            }
        )

        val report = passingLocalCollector(dataSource).runFullCheck()
        assertFalse(tokenCalled)
        assertEquals(PlayIntegrityRequestStatus.NETWORK_UNAVAILABLE, report.playIntegrity.requestStatus)
        assertEquals(0, report.playPassedCount)
        assertEquals(0, report.playFailedCount)
        assertEquals(3, report.playUnavailableCount)

        val (header, headerTone) = IntegrityUiMapper.mapPlayIntegrityHeader(report.playIntegrity)
        assertEquals("Offline", header)
        assertEquals(StatusTone.WARNING, headerTone)

        val verdict = IntegrityUiMapper.resolveReportVerdict(report)
        assertEquals("Local Only", verdict.label)
        assertEquals(StatusTone.WARNING, verdict.tone)
    }

    // --- Scenario 7: Google Play Integrity integration is not configured ---
    @Test
    fun `scenario 7 - unconfigured Play Integrity marks verdicts Not Configured and never overall Passed`() = runTest {
        val dataSource = PlayIntegrityDataSource(
            context = context,
            config = PlayIntegrityConfig(cloudProjectNumber = null, verificationEndpointUrl = null),
            packageChecker = { true },
            networkChecker = { true },
            managerFactory = { dummyManager }
        )

        val report = passingLocalCollector(dataSource).runFullCheck()
        assertEquals(PlayIntegrityRequestStatus.NOT_CONFIGURED, report.playIntegrity.requestStatus)
        assertEquals(7, report.localPassedCount)
        assertEquals(0, report.playPassedCount)
        assertEquals(3, report.playUnavailableCount)
        assertTrue(report.playIntegrity.verdicts.all { it.outcome == IntegrityCheckOutcome.NOT_CONFIGURED })

        val (header, headerTone) = IntegrityUiMapper.mapPlayIntegrityHeader(report.playIntegrity)
        assertEquals("Not Configured", header)
        assertEquals(StatusTone.NEUTRAL, headerTone)

        val verdict = IntegrityUiMapper.resolveReportVerdict(report)
        assertEquals("Local Only", verdict.label)
        assertEquals(StatusTone.WARNING, verdict.tone)
        assertTrue(verdict.summary.contains("not configured", ignoreCase = true))
    }

    @Test
    fun `restricted local properties and unparseable patch never report Passed`() = runTest {
        val dataSource = PlayIntegrityDataSource(
            context = context,
            config = PlayIntegrityConfig(),
            packageChecker = { true },
            managerFactory = { dummyManager }
        )
        val collector = passingLocalCollector(
            playDataSource = dataSource,
            props = emptyMap(),
            seLinuxSysfs = null,
            patchDate = "invalid-date",
            moduleVersion = null
        )
        val report = collector.runFullCheck()
        val byId = report.deviceChecks.associateBy { it.id }

        assertEquals(IntegrityCheckOutcome.UNAVAILABLE, byId["verified_boot"]?.outcome)
        assertEquals(IntegrityCheckOutcome.UNAVAILABLE, byId["bootloader_lock"]?.outcome)
        assertEquals(IntegrityCheckOutcome.UNAVAILABLE, byId["boot_state"]?.outcome)
        assertEquals(IntegrityCheckOutcome.UNAVAILABLE, byId["selinux_status"]?.outcome)
        assertEquals(IntegrityCheckOutcome.WARNING, byId["security_patch"]?.outcome)
        assertEquals(IntegrityCheckOutcome.UNAVAILABLE, byId["play_system_update"]?.outcome)
    }

    @Test
    fun `backend json parser handles Basic pass, Device fail, and Strong unavailable`() {
        val verifier = HttpPlayIntegrityBackendVerifier("https://example.invalid/verify")
        val parsed = verifier.parseBackendResponse(
            """
            {
              "nonceMatched": true,
              "deviceRecognitionVerdict": ["MEETS_BASIC_INTEGRITY"],
              "unavailableVerdicts": ["MEETS_STRONG_INTEGRITY"]
            }
            """.trimIndent()
        )
        assertEquals(true, parsed.meetsBasicIntegrity)
        assertEquals(false, parsed.meetsDeviceIntegrity)
        assertNull(parsed.meetsStrongIntegrity)
    }

    @Test
    fun `backend verifier rejects insecure http URLs, malformed, unauthenticated, and expired responses`() = runTest {
        val insecureVerifier = HttpPlayIntegrityBackendVerifier("http://example.invalid/verify")
        val insecureResult = insecureVerifier.verifyToken("tok", "nonce123", "dev.neverleft.deviceinfo")
        assertTrue(insecureResult.isFailure)
        assertTrue(insecureResult.exceptionOrNull() is SecurityException)

        val fixedNow = 1_700_000_000_000L
        val verifier = HttpPlayIntegrityBackendVerifier(
            endpointUrl = "https://example.invalid/verify",
            currentTimeMillisProvider = { fixedNow }
        )

        val invalidPayloads = listOf(
            "",
            "{not-json",
            """{"deviceRecognitionVerdict":["MEETS_DEVICE_INTEGRITY"]}""", // missing nonce proof
            """{"nonceMatched":false,"deviceRecognitionVerdict":["MEETS_DEVICE_INTEGRITY"]}""",
            """{"requestDetails":{"nonce":"wrong-nonce"},"deviceRecognitionVerdict":["MEETS_DEVICE_INTEGRITY"]}""",
            """{"nonceMatched":true,"requestDetails":{"requestPackageName":"com.other.app"},"deviceRecognitionVerdict":["MEETS_DEVICE_INTEGRITY"]}""",
            """{"nonceMatched":true,"expired":true,"deviceRecognitionVerdict":["MEETS_DEVICE_INTEGRITY"]}""",
            """{"nonceMatched":true,"valid":false,"deviceRecognitionVerdict":["MEETS_DEVICE_INTEGRITY"]}""",
            """{"nonceMatched":true,"error":"token_expired","deviceRecognitionVerdict":["MEETS_DEVICE_INTEGRITY"]}""",
            """{"nonceMatched":true,"timestampMillis":${fixedNow - 10 * 60 * 1000L},"deviceRecognitionVerdict":["MEETS_DEVICE_INTEGRITY"]}""",
            """{"nonceMatched":true}"""
        )

        invalidPayloads.forEach { body ->
            val result = runCatching {
                verifier.parseBackendResponse(
                    jsonBody = body,
                    expectedNonce = "expected-nonce",
                    expectedPackageName = "dev.neverleft.deviceinfo"
                )
            }
            assertTrue("Expected failure for payload: $body", result.isFailure)
        }

        // Valid bound and fresh response succeeds
        val valid = verifier.parseBackendResponse(
            jsonBody = """
                {
                  "requestDetails": {
                    "nonce": "expected-nonce",
                    "requestPackageName": "dev.neverleft.deviceinfo",
                    "timestampMillis": ${fixedNow - 30_000L}
                  },
                  "deviceIntegrity": {
                    "deviceRecognitionVerdict": ["MEETS_BASIC_INTEGRITY", "MEETS_DEVICE_INTEGRITY"]
                  }
                }
            """.trimIndent(),
            expectedNonce = "expected-nonce",
            expectedPackageName = "dev.neverleft.deviceinfo"
        )
        assertEquals(true, valid.meetsBasicIntegrity)
        assertEquals(true, valid.meetsDeviceIntegrity)
        assertEquals(false, valid.meetsStrongIntegrity)
    }

    @Test
    fun `resolvePlayRequestStatus fallback never treats unverified UNAVAILABLE report as VERIFIED`() {
        val unverifiedReport = PlayIntegrityReport(
            apiAvailable = true,
            cloudProjectConfigured = true,
            serverVerificationConfigured = true,
            tokenAcquired = false,
            statusHeadline = "Play Integrity Unavailable",
            statusExplanation = "Unavailable",
            verdicts = listOf(
                PlayIntegrityVerdict("MEETS_BASIC_INTEGRITY", IntegrityCheckOutcome.UNAVAILABLE, "Unavailable"),
                PlayIntegrityVerdict("MEETS_DEVICE_INTEGRITY", IntegrityCheckOutcome.UNAVAILABLE, "Unavailable"),
                PlayIntegrityVerdict("MEETS_STRONG_INTEGRITY", IntegrityCheckOutcome.UNAVAILABLE, "Unavailable")
            ),
            requestStatus = null
        )
        assertEquals(
            PlayIntegrityRequestStatus.UNAVAILABLE,
            IntegrityUiMapper.resolvePlayRequestStatus(unverifiedReport)
        )
    }

    @Test
    fun `mapper enforces 4-colour status contract and handles unavailable-only reports`() {
        assertEquals("Not Checked", IntegrityUiMapper.resolveOverallVerdict(IntegrityUiState.Initial).label)
        assertEquals(StatusTone.NEUTRAL, IntegrityUiMapper.resolveOverallVerdict(IntegrityUiState.Initial).tone)

        val allUnavailable = sampleReport(
            deviceChecks = listOf(
                IntegrityCheckItem(
                    id = "verified_boot",
                    title = "Verified Boot Status",
                    value = "Restricted / Unavailable",
                    detail = "SELinux restricted",
                    outcome = IntegrityCheckOutcome.UNAVAILABLE
                )
            ),
            playIntegrity = defaultPlayIntegrity(
                apiAvailable = false,
                serverConfigured = false,
                outcome = IntegrityCheckOutcome.UNAVAILABLE,
                requestStatus = PlayIntegrityRequestStatus.UNAVAILABLE
            )
        )
        val unavailableVerdict = IntegrityUiMapper.resolveReportVerdict(allUnavailable)
        assertEquals("Not Available", unavailableVerdict.label)
        assertEquals(StatusTone.NEUTRAL, unavailableVerdict.tone)

        val allPassed = sampleReport(
            deviceChecks = defaultLocalChecks(),
            playIntegrity = defaultPlayIntegrity(
                apiAvailable = true,
                serverConfigured = true,
                outcome = IntegrityCheckOutcome.PASSED,
                requestStatus = PlayIntegrityRequestStatus.VERIFIED,
                detail = "Verified"
            )
        )
        val passedVerdict = IntegrityUiMapper.resolveReportVerdict(allPassed)
        assertEquals("Passed", passedVerdict.label)
        assertEquals(StatusTone.POSITIVE, passedVerdict.tone)
        assertFalse(passedVerdict.isPartialCoverage)

        assertEquals(StatusTone.POSITIVE, IntegrityUiMapper.mapOutcome(IntegrityCheckOutcome.PASSED).tone)
        assertEquals(StatusTone.WARNING, IntegrityUiMapper.mapOutcome(IntegrityCheckOutcome.WARNING).tone)
        assertEquals(StatusTone.CRITICAL, IntegrityUiMapper.mapOutcome(IntegrityCheckOutcome.FAILED).tone)
        assertEquals(
            StatusTone.NEUTRAL,
            IntegrityUiMapper.mapOutcome(IntegrityCheckOutcome.UNAVAILABLE, "Restricted / Unavailable").tone
        )
        assertEquals(StatusTone.NEUTRAL, IntegrityUiMapper.mapOutcome(IntegrityCheckOutcome.NOT_CONFIGURED).tone)
    }

    @Test
    fun `initial state shows Not Checked and triggers check on tap`() {
        var clicks = 0
        composeTestRule.setContent {
            DeviceInfoTheme(themeMode = ThemeMode.LIGHT, dynamicColor = false) {
                IntegrityScreen(
                    uiState = IntegrityUiState.Initial,
                    onRefresh = { clicks++ },
                    onBack = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("integrity_overall_status_label").assertIsDisplayed()
        composeTestRule.onNodeWithText("Not Checked").assertIsDisplayed()
        composeTestRule.onNodeWithTag("integrity_initial_state")
            .performScrollToNode(hasTestTag("integrity_initial_run_button"))
        composeTestRule.onNodeWithTag("integrity_initial_run_button").assertIsDisplayed().performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun `loading state disables duplicate check requests`() {
        composeTestRule.setContent {
            DeviceInfoTheme(themeMode = ThemeMode.DARK, dynamicColor = false) {
                IntegrityScreen(
                    uiState = IntegrityUiState.Loading,
                    onRefresh = {},
                    onBack = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("integrity_loading_state").assertIsDisplayed()
        composeTestRule.onNodeWithTag("integrity_refresh_button").assertIsNotEnabled()
    }

    @Test
    fun `error state does not show Failed device verdict and allows retry`() {
        var retries = 0
        composeTestRule.setContent {
            DeviceInfoTheme(themeMode = ThemeMode.LIGHT, dynamicColor = false) {
                IntegrityScreen(
                    uiState = IntegrityUiState.Error("Network timeout communicating with Play Services."),
                    onRefresh = { retries++ },
                    onBack = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("integrity_overall_status_label").assertIsDisplayed()
        composeTestRule.onNodeWithText("Not Available").assertIsDisplayed()
        composeTestRule.onAllNodesWithText("Failed").assertCountEqualsCompat(0)
        composeTestRule.onNodeWithTag("integrity_error_state")
            .performScrollToNode(hasTestTag("integrity_retry_button"))
        composeTestRule.onNodeWithText("Network timeout communicating with Play Services.").assertIsDisplayed()
        composeTestRule.onNodeWithTag("integrity_retry_button").assertIsDisplayed().performClick()
        assertEquals(1, retries)
    }

    @Test
    fun `ready state separates Local Security Diagnostics and Google Play Integrity and expands details`() {
        val mixedLocal = listOf(
            IntegrityCheckItem(
                id = "verified_boot",
                title = "Verified Boot Status",
                value = "Restricted / Unavailable",
                detail = "ro.boot.verifiedbootstate is restricted by Android SELinux.",
                outcome = IntegrityCheckOutcome.UNAVAILABLE
            ),
            IntegrityCheckItem(
                id = "bootloader_lock",
                title = "Bootloader Lock Status",
                value = "Unlocked",
                detail = "Bootloader is unlocked.",
                outcome = IntegrityCheckOutcome.FAILED
            ),
            IntegrityCheckItem(
                id = "build_indicators",
                title = "Firmware Build Indicators",
                value = "userdebug / test-keys",
                detail = "Non-production build tags detected.",
                outcome = IntegrityCheckOutcome.WARNING
            )
        )
        val report = sampleReport(
            deviceChecks = mixedLocal,
            playIntegrity = defaultPlayIntegrity(
                apiAvailable = false,
                serverConfigured = false,
                outcome = IntegrityCheckOutcome.UNAVAILABLE,
                requestStatus = PlayIntegrityRequestStatus.UNAVAILABLE,
                detail = "Requires Google Play Services and Google Play Store."
            )
        )

        composeTestRule.setContent {
            DeviceInfoTheme(themeMode = ThemeMode.DARK, dynamicColor = false) {
                IntegrityScreen(
                    uiState = IntegrityUiState.Ready(report = report, isRefreshing = true),
                    onRefresh = {},
                    onBack = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("integrity_refreshing_indicator").assertIsDisplayed()
        composeTestRule.onNodeWithTag("integrity_action_run_button").assertIsNotEnabled()

        composeTestRule.onNodeWithTag("integrity_report_list")
            .performScrollToNode(hasTestTag("local_diagnostics_section_header"))
        composeTestRule.onNodeWithTag("local_diagnostics_section_header").assertIsDisplayed()

        composeTestRule.onNodeWithTag("integrity_report_list")
            .performScrollToNode(hasTestTag("device_integrity_card"))
        composeTestRule.onNodeWithTag("device_integrity_card").assertIsDisplayed()

        // Technical details should be collapsed by default, then expand on tap
        composeTestRule.onNodeWithTag("integrity_details_body_verified_boot").assertDoesNotExist()
        composeTestRule.onNodeWithTag("integrity_details_toggle_verified_boot").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("integrity_report_list")
            .performScrollToNode(hasTestTag("integrity_details_body_verified_boot"))
        composeTestRule.onNodeWithTag("integrity_details_body_verified_boot").assertIsDisplayed()

        composeTestRule.onNodeWithTag("integrity_report_list")
            .performScrollToNode(hasTestTag("system_integrity_card"))
        composeTestRule.onNodeWithTag("system_integrity_card").assertIsDisplayed()

        composeTestRule.onNodeWithTag("integrity_report_list")
            .performScrollToNode(hasTestTag("play_integrity_section_header"))
        composeTestRule.onNodeWithTag("play_integrity_section_header").assertIsDisplayed()

        composeTestRule.onNodeWithTag("integrity_report_list")
            .performScrollToNode(hasTestTag("play_integrity_card"))
        composeTestRule.onNodeWithTag("play_integrity_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("integrity_details_body_play_api").assertDoesNotExist()
        composeTestRule.onNodeWithTag("integrity_report_list")
            .performScrollToNode(hasTestTag("integrity_details_toggle_play_api"))
        composeTestRule.onNodeWithTag("integrity_details_toggle_play_api")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("integrity_report_list")
            .performScrollToNode(hasTestTag("integrity_details_body_play_api"))
        composeTestRule.onNodeWithTag("integrity_details_body_play_api")
            .performScrollTo()
            .assertIsDisplayed()
    }
}

private fun androidx.compose.ui.test.SemanticsNodeInteractionCollection.assertCountEqualsCompat(expected: Int) {
    assertEquals(expected, fetchSemanticsNodes().size)
}
