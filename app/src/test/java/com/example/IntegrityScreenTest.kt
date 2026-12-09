package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import com.example.model.IntegrityCheckItem
import com.example.model.IntegrityCheckOutcome
import com.example.model.IntegrityReport
import com.example.model.PlayIntegrityReport
import com.example.model.PlayIntegrityVerdict
import com.example.model.StatusTone
import com.example.model.ThemeMode
import com.example.ui.screens.IntegrityScreen
import com.example.ui.screens.IntegrityUiMapper
import com.example.ui.theme.DeviceInfoTheme
import com.example.viewmodel.IntegrityUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class IntegrityScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun sampleReport(
        deviceChecks: List<IntegrityCheckItem> = defaultDeviceChecks(),
        playIntegrity: PlayIntegrityReport = defaultPlayIntegrity(
            apiAvailable = true,
            serverConfigured = false,
            outcome = IntegrityCheckOutcome.NOT_CONFIGURED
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

    private fun defaultDeviceChecks(): List<IntegrityCheckItem> = listOf(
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
            id = "build_indicators",
            title = "Firmware Build Indicators",
            value = "user / release-keys",
            detail = "Production user build signed with release-keys.",
            outcome = IntegrityCheckOutcome.PASSED
        ),
        IntegrityCheckItem(
            id = "security_patch",
            title = "Android Security Patch",
            value = "2026-04-05",
            detail = "Security patch level is recent.",
            outcome = IntegrityCheckOutcome.PASSED
        ),
        IntegrityCheckItem(
            id = "play_system_update",
            title = "Google Play System Update",
            value = "2026-03-01",
            detail = "Reported by Mainline module metadata.",
            outcome = IntegrityCheckOutcome.PASSED
        ),
        IntegrityCheckItem(
            id = "play_protect",
            title = "Google Play Protect Certification",
            value = "Requires Play Store / Integrity Verification",
            detail = "Android does not expose a direct local API for Play Protect certification.",
            outcome = IntegrityCheckOutcome.UNAVAILABLE
        )
    )

    private fun defaultPlayIntegrity(
        apiAvailable: Boolean,
        serverConfigured: Boolean,
        outcome: IntegrityCheckOutcome,
        detail: String = "Requires Play Console Cloud Project & backend verification server"
    ) = PlayIntegrityReport(
        apiAvailable = apiAvailable,
        cloudProjectConfigured = serverConfigured,
        serverVerificationConfigured = serverConfigured,
        tokenAcquired = false,
        statusHeadline = if (apiAvailable) "Server Verification Not Configured" else "Play Integrity API Unavailable",
        statusExplanation = if (apiAvailable) "Play Integrity SDK is ready, backend not configured." else "Google Play Services not present.",
        verdicts = listOf(
            PlayIntegrityVerdict("MEETS_BASIC_INTEGRITY", outcome, detail),
            PlayIntegrityVerdict("MEETS_DEVICE_INTEGRITY", outcome, detail),
            PlayIntegrityVerdict("MEETS_STRONG_INTEGRITY", outcome, detail)
        )
    )

    @Test
    fun `mapper never marks unavailable-only report as Passed and handles all verdict states`() {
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
                outcome = IntegrityCheckOutcome.UNAVAILABLE
            )
        )
        val unavailableVerdict = IntegrityUiMapper.resolveReportVerdict(allUnavailable)
        assertEquals("Not Available", unavailableVerdict.label)
        assertEquals(StatusTone.NEUTRAL, unavailableVerdict.tone)

        val allPassed = sampleReport(
            deviceChecks = defaultDeviceChecks().filter { it.outcome == IntegrityCheckOutcome.PASSED },
            playIntegrity = defaultPlayIntegrity(
                apiAvailable = true,
                serverConfigured = true,
                outcome = IntegrityCheckOutcome.PASSED,
                detail = "Verified"
            )
        )
        val passedVerdict = IntegrityUiMapper.resolveReportVerdict(allPassed)
        assertEquals("Passed", passedVerdict.label)
        assertEquals(StatusTone.POSITIVE, passedVerdict.tone)
        assertFalse(passedVerdict.isPartialCoverage)

        val partial = sampleReport()
        val partialVerdict = IntegrityUiMapper.resolveReportVerdict(partial)
        assertEquals("Passed", partialVerdict.label)
        assertTrue(partialVerdict.isPartialCoverage)

        val restrictedPresentation = IntegrityUiMapper.mapOutcome(
            IntegrityCheckOutcome.UNAVAILABLE,
            "Restricted / Unavailable"
        )
        assertEquals("Restricted", restrictedPresentation.label)
        assertEquals(StatusTone.WARNING, restrictedPresentation.tone)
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
    fun `ready state groups checks, expands collapsed technical details, and shows refreshing bar`() {
        val restrictedAndWarning = listOf(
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
            ),
            IntegrityCheckItem(
                id = "play_protect",
                title = "Google Play Protect Certification",
                value = "Google Play Services Not Present",
                detail = "No Play Services package found.",
                outcome = IntegrityCheckOutcome.UNAVAILABLE
            )
        )
        val report = sampleReport(
            deviceChecks = restrictedAndWarning,
            playIntegrity = defaultPlayIntegrity(
                apiAvailable = false,
                serverConfigured = false,
                outcome = IntegrityCheckOutcome.UNAVAILABLE,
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
            .performScrollToNode(hasTestTag("device_integrity_card"))
        composeTestRule.onNodeWithTag("device_integrity_card").assertIsDisplayed()
        composeTestRule.onNodeWithText("Restricted").assertIsDisplayed()

        // Technical details should be collapsed by default, then expand on tap
        composeTestRule.onNodeWithTag("integrity_details_body_verified_boot").assertDoesNotExist()
        composeTestRule.onNodeWithTag("integrity_details_toggle_verified_boot").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("integrity_report_list")
            .performScrollToNode(hasTestTag("integrity_details_body_verified_boot"))
        composeTestRule.onNodeWithTag("integrity_details_body_verified_boot").assertIsDisplayed()

        // Scroll to System Integrity and Google Play Integrity sections
        composeTestRule.onNodeWithTag("integrity_report_list")
            .performScrollToNode(hasTestTag("system_integrity_card"))
        composeTestRule.onNodeWithTag("system_integrity_card").assertIsDisplayed()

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
