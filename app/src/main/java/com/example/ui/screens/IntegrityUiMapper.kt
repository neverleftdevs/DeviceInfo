package com.example.ui.screens

import com.example.data.system.PlayIntegrityDataSource
import com.example.model.IntegrityCheckItem
import com.example.model.IntegrityCheckOutcome
import com.example.model.IntegrityReport
import com.example.model.PlayIntegrityReport
import com.example.model.PlayIntegrityRequestStatus
import com.example.model.StatusTone
import com.example.viewmodel.IntegrityUiState

data class OverallIntegrityVerdict(
    val label: String,
    val tone: StatusTone,
    val summary: String,
    val isPartialCoverage: Boolean = false,
    val coverageBadge: String? = null
)

data class IntegrityOutcomePresentation(
    val label: String,
    val tone: StatusTone
)

data class IntegrityCheckGroups(
    val bootChecks: List<IntegrityCheckItem>,
    val systemChecks: List<IntegrityCheckItem>
)

/**
 * Pure presentation mapper for the Android Integrity dashboard and PDF report summary.
 * Keeps Local Security Diagnostics and Google Play Integrity verdicts strictly separated,
 * never counts Unavailable / Not Configured checks as Passed, and never lets passing
 * local checks override a failed or unverified Google Play Integrity verdict.
 */
object IntegrityUiMapper {

    private val bootIntegrityIds = setOf("verified_boot", "bootloader_lock", "boot_state")

    fun resolveOverallVerdict(uiState: IntegrityUiState): OverallIntegrityVerdict = when (uiState) {
        is IntegrityUiState.Initial -> OverallIntegrityVerdict(
            label = "Not Checked",
            tone = StatusTone.NEUTRAL,
            summary = "Integrity diagnostics have not been run in this session. Run a check to inspect local security diagnostics and Google Play Integrity status."
        )
        is IntegrityUiState.Loading -> OverallIntegrityVerdict(
            label = "Checking",
            tone = StatusTone.INFO,
            summary = "Evaluating local device security properties and Google Play Integrity status…"
        )
        is IntegrityUiState.Error -> OverallIntegrityVerdict(
            label = "Not Available",
            tone = StatusTone.NEUTRAL,
            summary = "Diagnostic execution could not complete. An execution or API error is not a failed device integrity verdict."
        )
        is IntegrityUiState.Ready -> resolveReportVerdict(uiState.report)
    }

    fun resolveReportVerdict(report: IntegrityReport): OverallIntegrityVerdict {
        val localPassed = report.localPassedCount
        val localWarnings = report.localWarningCount
        val localFailed = report.localFailedCount
        val playPassed = report.playPassedCount
        val playFailed = report.playFailedCount
        val passed = report.passedCount
        val warnings = report.warningCount
        val failed = report.failedCount
        val unavailable = report.unavailableCount
        val playStatus = resolvePlayRequestStatus(report.playIntegrity)
        val playVerified = playStatus == PlayIntegrityRequestStatus.VERIFIED

        return when {
            failed > 0 -> {
                val summary = buildString {
                    when {
                        playFailed > 0 && localFailed > 0 -> {
                            append("$playFailed Google Play Integrity verdict")
                            if (playFailed != 1) append("s")
                            append(" and $localFailed local diagnostic")
                            if (localFailed != 1) append("s")
                            append(" failed.")
                        }
                        playFailed > 0 -> {
                            append("$playFailed Google Play Integrity verdict")
                            if (playFailed != 1) append("s")
                            append(" failed")
                            if (playPassed > 0) append(" ($playPassed passed)")
                            if (localPassed > 0) {
                                append(". Passing local diagnostics ($localPassed) do not override a failed Google verdict")
                            }
                            append(".")
                        }
                        else -> {
                            append("$localFailed local security diagnostic")
                            if (localFailed != 1) append("s")
                            append(" reported a failed result.")
                            if (playStatus != PlayIntegrityRequestStatus.VERIFIED) {
                                append(" ${playUnverifiedNote(playStatus)}")
                            }
                        }
                    }
                }
                OverallIntegrityVerdict(
                    label = "Failed",
                    tone = StatusTone.CRITICAL,
                    summary = summary,
                    isPartialCoverage = unavailable > 0 || !playVerified,
                    coverageBadge = if (!playVerified) playShortBadge(playStatus) else if (unavailable > 0) "Partial" else null
                )
            }

            warnings > 0 -> {
                val summary = buildString {
                    append("$warnings check")
                    if (warnings != 1) append("s")
                    append(" flagged for attention")
                    if (passed > 0) append(" ($passed passed)")
                    if (unavailable > 0) append(", $unavailable unavailable or not configured")
                    append(".")
                    if (!playVerified) {
                        append(" ${playUnverifiedNote(playStatus)}")
                    }
                }
                OverallIntegrityVerdict(
                    label = "Warning",
                    tone = StatusTone.WARNING,
                    summary = summary,
                    isPartialCoverage = unavailable > 0 || !playVerified,
                    coverageBadge = if (!playVerified) playShortBadge(playStatus) else if (unavailable > 0) "Partial" else null
                )
            }

            passed == 0 -> {
                val note = if (playStatus == PlayIntegrityRequestStatus.API_ERROR ||
                    playStatus == PlayIntegrityRequestStatus.NETWORK_UNAVAILABLE
                ) {
                    " ${playUnverifiedNote(playStatus)}"
                } else {
                    ""
                }
                OverallIntegrityVerdict(
                    label = "Not Available",
                    tone = StatusTone.NEUTRAL,
                    summary = "No checks returned a verified passing result ($unavailable unavailable or not configured). Unavailable and unconfigured checks are never counted as passed.$note",
                    isPartialCoverage = unavailable > 0,
                    coverageBadge = if (playStatus == PlayIntegrityRequestStatus.NOT_CONFIGURED) "Not Configured" else null
                )
            }

            playPassed == 0 -> {
                // Local diagnostics passed, but Google Play Integrity has NO verified passing verdict
                // (not configured, unavailable, offline, or API error). Never label overall screen "Passed" (Green).
                OverallIntegrityVerdict(
                    label = "Local Only",
                    tone = StatusTone.WARNING,
                    summary = "$localPassed local security diagnostic${if (localPassed == 1) "" else "s"} passed. ${playUnverifiedNote(playStatus)} Local checks never prove Google Play Integrity.",
                    isPartialCoverage = true,
                    coverageBadge = playShortBadge(playStatus)
                )
            }

            unavailable > 0 -> {
                OverallIntegrityVerdict(
                    label = "Passed",
                    tone = StatusTone.POSITIVE,
                    summary = "$localPassed local and $playPassed Google Play Integrity check${if (playPassed == 1) "" else "s"} passed; $unavailable additional check${if (unavailable == 1) " is" else "s are"} unavailable or restricted.",
                    isPartialCoverage = true,
                    coverageBadge = "Partial"
                )
            }

            else -> OverallIntegrityVerdict(
                label = "Passed",
                tone = StatusTone.POSITIVE,
                summary = "All $localPassed local security diagnostics and all $playPassed Google Play Integrity verdicts passed.",
                isPartialCoverage = false,
                coverageBadge = null
            )
        }
    }

    fun resolvePlayRequestStatus(pi: PlayIntegrityReport): PlayIntegrityRequestStatus {
        pi.requestStatus?.let { return it }
        return when {
            !pi.apiAvailable -> PlayIntegrityRequestStatus.UNAVAILABLE
            !pi.cloudProjectConfigured || !pi.serverVerificationConfigured -> PlayIntegrityRequestStatus.NOT_CONFIGURED
            pi.statusHeadline.contains("Network", ignoreCase = true) -> PlayIntegrityRequestStatus.NETWORK_UNAVAILABLE
            pi.statusHeadline.contains("Error", ignoreCase = true) ||
                pi.statusHeadline.contains("Request Failed", ignoreCase = true) -> PlayIntegrityRequestStatus.API_ERROR
            pi.tokenAcquired && pi.verdicts.all {
                it.outcome == IntegrityCheckOutcome.NOT_CONFIGURED
            } -> PlayIntegrityRequestStatus.TOKEN_PENDING_SERVER
            pi.tokenAcquired && pi.verdicts.any {
                it.outcome == IntegrityCheckOutcome.PASSED ||
                    it.outcome == IntegrityCheckOutcome.FAILED ||
                    it.outcome == IntegrityCheckOutcome.WARNING
            } -> PlayIntegrityRequestStatus.VERIFIED
            else -> PlayIntegrityRequestStatus.UNAVAILABLE
        }
    }

    fun mapOutcome(
        outcome: IntegrityCheckOutcome,
        @Suppress("UNUSED_PARAMETER") reportedValue: String = ""
    ): IntegrityOutcomePresentation = when (outcome) {
        IntegrityCheckOutcome.PASSED -> IntegrityOutcomePresentation(
            label = "Passed",
            tone = StatusTone.POSITIVE
        )
        IntegrityCheckOutcome.WARNING -> IntegrityOutcomePresentation(
            label = "Warning",
            tone = StatusTone.WARNING
        )
        IntegrityCheckOutcome.FAILED -> IntegrityOutcomePresentation(
            label = "Failed",
            tone = StatusTone.CRITICAL
        )
        IntegrityCheckOutcome.UNAVAILABLE -> IntegrityOutcomePresentation(
            label = "Unavailable",
            tone = StatusTone.NEUTRAL
        )
        IntegrityCheckOutcome.NOT_CONFIGURED -> IntegrityOutcomePresentation(
            label = "Not Configured",
            tone = StatusTone.NEUTRAL
        )
    }

    fun mapPlayIntegrityHeader(pi: PlayIntegrityReport): Pair<String, StatusTone> {
        return when (resolvePlayRequestStatus(pi)) {
            PlayIntegrityRequestStatus.NOT_CONFIGURED -> "Not Configured" to StatusTone.NEUTRAL
            PlayIntegrityRequestStatus.UNAVAILABLE -> "Unavailable" to StatusTone.NEUTRAL
            PlayIntegrityRequestStatus.NETWORK_UNAVAILABLE -> "Offline" to StatusTone.WARNING
            PlayIntegrityRequestStatus.API_ERROR -> "API Error" to StatusTone.CRITICAL
            PlayIntegrityRequestStatus.TOKEN_PENDING_SERVER -> "Pending Server" to StatusTone.WARNING
            PlayIntegrityRequestStatus.VERIFIED -> when {
                pi.verdicts.any { it.outcome == IntegrityCheckOutcome.FAILED } ->
                    "Failed" to StatusTone.CRITICAL
                pi.verdicts.any { it.outcome == IntegrityCheckOutcome.WARNING } ->
                    "Warning" to StatusTone.WARNING
                pi.verdicts.any { it.outcome == IntegrityCheckOutcome.PASSED } ->
                    "Passed" to StatusTone.POSITIVE
                else -> "Unavailable" to StatusTone.NEUTRAL
            }
        }
    }

    fun friendlyPlayVerdictTitle(verdictName: String): String = when (verdictName) {
        PlayIntegrityDataSource.VERDICT_BASIC -> "Basic Integrity"
        PlayIntegrityDataSource.VERDICT_DEVICE -> "Device Integrity"
        PlayIntegrityDataSource.VERDICT_STRONG -> "Strong Integrity"
        else -> verdictName
    }

    fun formatLocalSummary(report: IntegrityReport): String {
        val parts = buildList {
            add("${report.localPassedCount} Passed")
            if (report.localWarningCount > 0) add("${report.localWarningCount} Warning")
            if (report.localFailedCount > 0) add("${report.localFailedCount} Failed")
            if (report.localUnavailableCount > 0) add("${report.localUnavailableCount} Unavailable")
        }
        return parts.joinToString(" · ")
    }

    fun formatPlaySummary(report: IntegrityReport): String {
        return when (resolvePlayRequestStatus(report.playIntegrity)) {
            PlayIntegrityRequestStatus.NOT_CONFIGURED -> "Not Configured (No verification backend)"
            PlayIntegrityRequestStatus.UNAVAILABLE -> "Unavailable (Play Services / Store missing)"
            PlayIntegrityRequestStatus.NETWORK_UNAVAILABLE -> "Unavailable (No network connection)"
            PlayIntegrityRequestStatus.API_ERROR -> "Unavailable (Google API request failed)"
            PlayIntegrityRequestStatus.TOKEN_PENDING_SERVER -> "Pending Server Verification"
            PlayIntegrityRequestStatus.VERIFIED -> buildList {
                add("${report.playPassedCount} Passed")
                if (report.playFailedCount > 0) add("${report.playFailedCount} Failed")
                if (report.playUnavailableCount > 0) add("${report.playUnavailableCount} Unavailable")
            }.joinToString(" · ")
        }
    }

    fun groupDeviceChecks(checks: List<IntegrityCheckItem>): IntegrityCheckGroups {
        val bootChecks = checks.filter { it.id in bootIntegrityIds }
        val systemChecks = checks.filter { it.id !in bootIntegrityIds }
        return IntegrityCheckGroups(
            bootChecks = bootChecks,
            systemChecks = systemChecks
        )
    }

    private fun playUnverifiedNote(status: PlayIntegrityRequestStatus): String = when (status) {
        PlayIntegrityRequestStatus.NOT_CONFIGURED ->
            "Google Play Integrity is not configured."
        PlayIntegrityRequestStatus.UNAVAILABLE ->
            "Google Play Integrity is unavailable on this device."
        PlayIntegrityRequestStatus.NETWORK_UNAVAILABLE ->
            "Google Play Integrity could not run because network connectivity is unavailable."
        PlayIntegrityRequestStatus.API_ERROR ->
            "Google Play Integrity API request failed."
        PlayIntegrityRequestStatus.TOKEN_PENDING_SERVER ->
            "Google Play Integrity token awaits backend verification."
        PlayIntegrityRequestStatus.VERIFIED ->
            "Google Play Integrity was evaluated."
    }

    private fun playShortBadge(status: PlayIntegrityRequestStatus): String = when (status) {
        PlayIntegrityRequestStatus.NOT_CONFIGURED -> "Play Not Configured"
        PlayIntegrityRequestStatus.UNAVAILABLE -> "Play Unavailable"
        PlayIntegrityRequestStatus.NETWORK_UNAVAILABLE -> "Play Offline"
        PlayIntegrityRequestStatus.API_ERROR -> "Play API Error"
        PlayIntegrityRequestStatus.TOKEN_PENDING_SERVER -> "Play Pending"
        PlayIntegrityRequestStatus.VERIFIED -> "Partial"
    }
}
