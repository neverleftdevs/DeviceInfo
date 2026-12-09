package com.example.ui.screens

import com.example.model.IntegrityCheckItem
import com.example.model.IntegrityCheckOutcome
import com.example.model.IntegrityReport
import com.example.model.PlayIntegrityReport
import com.example.model.StatusTone
import com.example.viewmodel.IntegrityUiState

data class OverallIntegrityVerdict(
    val label: String,
    val tone: StatusTone,
    val summary: String,
    val isPartialCoverage: Boolean = false
)

data class IntegrityOutcomePresentation(
    val label: String,
    val tone: StatusTone,
    val isRestricted: Boolean = false
)

data class IntegrityCheckGroups(
    val deviceChecks: List<IntegrityCheckItem>,
    val systemChecks: List<IntegrityCheckItem>,
    val playProtectCheck: IntegrityCheckItem?
)

/**
 * Pure presentation mapper for the Android Integrity dashboard.
 * Uses the existing [IntegrityReport] and [IntegrityUiState] as the sole source of truth,
 * and maps every result to DeviceInfo's centralized [StatusTone] system.
 */
object IntegrityUiMapper {

    private val deviceIntegrityIds = setOf("verified_boot", "bootloader_lock")
    private const val PLAY_PROTECT_ID = "play_protect"

    fun resolveOverallVerdict(uiState: IntegrityUiState): OverallIntegrityVerdict = when (uiState) {
        is IntegrityUiState.Initial -> OverallIntegrityVerdict(
            label = "Not Checked",
            tone = StatusTone.NEUTRAL,
            summary = "Integrity diagnostics have not been run in this session. Run a check to inspect local firmware, boot, and Play Integrity indicators."
        )
        is IntegrityUiState.Loading -> OverallIntegrityVerdict(
            label = "Checking",
            tone = StatusTone.INFO,
            summary = "Evaluating local firmware indicators and Google Play Integrity availability…"
        )
        is IntegrityUiState.Error -> OverallIntegrityVerdict(
            label = "Not Available",
            tone = StatusTone.NEUTRAL,
            summary = "Diagnostic execution could not complete. An execution or API error is not a failed device integrity verdict."
        )
        is IntegrityUiState.Ready -> resolveReportVerdict(uiState.report)
    }

    fun resolveReportVerdict(report: IntegrityReport): OverallIntegrityVerdict {
        val passed = report.passedCount
        val warnings = report.warningCount
        val failed = report.failedCount
        val unavailable = report.unavailableCount

        return when {
            failed > 0 -> OverallIntegrityVerdict(
                label = "Failed",
                tone = StatusTone.CRITICAL,
                summary = buildString {
                    append("$failed check")
                    if (failed != 1) append("s")
                    append(" reported a negative integrity result")
                    if (warnings > 0) append(", with $warnings warning")
                    if (unavailable > 0) append(" and $unavailable unavailable or unconfigured")
                    append(".")
                },
                isPartialCoverage = unavailable > 0
            )
            warnings > 0 -> OverallIntegrityVerdict(
                label = "Warning",
                tone = StatusTone.WARNING,
                summary = buildString {
                    append("$warnings check")
                    if (warnings != 1) append("s")
                    append(" flagged for attention")
                    if (passed > 0) append(" alongside $passed passed")
                    if (unavailable > 0) append(" and $unavailable unavailable or unconfigured")
                    append(".")
                },
                isPartialCoverage = unavailable > 0
            )
            passed == 0 -> OverallIntegrityVerdict(
                label = "Not Available",
                tone = StatusTone.NEUTRAL,
                summary = "No evaluated checks returned a confirmed integrity result ($unavailable unavailable or unconfigured). Unavailable checks are never counted as passed.",
                isPartialCoverage = unavailable > 0
            )
            unavailable > 0 -> OverallIntegrityVerdict(
                label = "Passed",
                tone = StatusTone.POSITIVE,
                summary = "$passed evaluated check${if (passed == 1) "" else "s"} passed. $unavailable additional check${if (unavailable == 1) " is" else "s are"} restricted or unconfigured (partial verification).",
                isPartialCoverage = true
            )
            else -> OverallIntegrityVerdict(
                label = "Passed",
                tone = StatusTone.POSITIVE,
                summary = "All $passed evaluated checks passed with no warnings, failures, or unavailable indicators.",
                isPartialCoverage = false
            )
        }
    }

    fun mapOutcome(
        outcome: IntegrityCheckOutcome,
        reportedValue: String = ""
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
        IntegrityCheckOutcome.UNAVAILABLE -> {
            val isRestricted = reportedValue.contains("Restricted", ignoreCase = true)
            if (isRestricted) {
                IntegrityOutcomePresentation(
                    label = "Restricted",
                    tone = StatusTone.WARNING,
                    isRestricted = true
                )
            } else {
                IntegrityOutcomePresentation(
                    label = "Unavailable",
                    tone = StatusTone.NEUTRAL
                )
            }
        }
        IntegrityCheckOutcome.NOT_CONFIGURED -> IntegrityOutcomePresentation(
            label = "Not Configured",
            tone = StatusTone.NEUTRAL
        )
    }

    fun mapPlayIntegrityHeader(pi: PlayIntegrityReport): Pair<String, StatusTone> = when {
        !pi.apiAvailable -> "Unavailable" to StatusTone.NEUTRAL
        !pi.serverVerificationConfigured -> "Not Configured" to StatusTone.NEUTRAL
        pi.tokenAcquired -> "Pending Server" to StatusTone.WARNING
        pi.verdicts.any { it.outcome == IntegrityCheckOutcome.FAILED } -> "Request Failed" to StatusTone.CRITICAL
        else -> "Evaluated" to StatusTone.POSITIVE
    }

    fun groupDeviceChecks(checks: List<IntegrityCheckItem>): IntegrityCheckGroups {
        val device = checks.filter { it.id in deviceIntegrityIds }
        val playProtect = checks.firstOrNull { it.id == PLAY_PROTECT_ID }
        val system = checks.filter { it.id !in deviceIntegrityIds && it.id != PLAY_PROTECT_ID }
        return IntegrityCheckGroups(
            deviceChecks = device,
            systemChecks = system,
            playProtectCheck = playProtect
        )
    }
}
