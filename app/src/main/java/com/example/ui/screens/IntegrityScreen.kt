package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.GppMaybe
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Policy
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.IntegrityCheckItem
import com.example.model.IntegrityCheckOutcome
import com.example.model.IntegrityReport
import com.example.model.StatusTone
import com.example.ui.components.DiagnosticCard
import com.example.ui.components.NoticeBanner
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusColorsFor
import com.example.ui.components.StatusPill
import com.example.ui.theme.MonoCaptionStyle
import com.example.ui.theme.MonoValueStyle
import com.example.util.FormatUtils
import com.example.viewmodel.IntegrityUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IntegrityScreen(
    uiState: IntegrityUiState,
    onRefresh: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.screen_integrity)) },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("integrity_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = onRefresh,
                        modifier = Modifier.testTag("integrity_refresh_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = stringResource(R.string.action_refresh)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        when (uiState) {
            is IntegrityUiState.Loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator()
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Running integrity diagnostics...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            is IntegrityUiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    NoticeBanner(
                        text = uiState.message,
                        tone = StatusTone.CRITICAL,
                        icon = Icons.Outlined.GppMaybe
                    )
                }
            }
            is IntegrityUiState.Ready -> {
                IntegrityReportContent(
                    report = uiState.report,
                    modifier = Modifier.padding(innerPadding)
                )
            }
        }
    }
}

@Composable
private fun IntegrityReportContent(
    report: IntegrityReport,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("integrity_report_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Diagnostic Summary Strip
        item(key = "summary") {
            DiagnosticCard(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                SectionHeader(
                    title = "Diagnostic Summary",
                    subtitle = "Checked ${FormatUtils.formatTimestamp(report.checkedAtMillis)}",
                    icon = Icons.Outlined.VerifiedUser
                )
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SummaryMetricTile("Passed", report.passedCount, StatusTone.POSITIVE, Modifier.weight(1f))
                    SummaryMetricTile("Caution", report.warningCount, StatusTone.WARNING, Modifier.weight(1f))
                    SummaryMetricTile("Failed", report.failedCount, StatusTone.CRITICAL, Modifier.weight(1f))
                    SummaryMetricTile("N/A", report.unavailableCount, StatusTone.NEUTRAL, Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(12.dp))
                NoticeBanner(
                    text = stringResource(R.string.integrity_disclaimer),
                    tone = StatusTone.INFO,
                    icon = Icons.Outlined.Info
                )
            }
        }

        // Device Integrity Checks
        item(key = "device_integrity") {
            DiagnosticCard(modifier = Modifier.testTag("device_integrity_card")) {
                SectionHeader(
                    title = "Device Integrity",
                    subtitle = "Local firmware, patch & boot state indicators",
                    icon = Icons.Outlined.Policy
                )
                Spacer(modifier = Modifier.height(12.dp))
                report.deviceChecks.forEachIndexed { index, item ->
                    IntegrityCheckRow(item = item)
                    if (index < report.deviceChecks.lastIndex) {
                        HorizontalDivider(
                            thickness = 0.5.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    }
                }
            }
        }

        // Google Play Integrity API Section
        item(key = "play_integrity") {
            val pi = report.playIntegrity
            val headerTone = when {
                !pi.apiAvailable -> StatusTone.NEUTRAL
                !pi.serverVerificationConfigured -> StatusTone.INFO
                pi.tokenAcquired -> StatusTone.INFO
                else -> StatusTone.WARNING
            }

            DiagnosticCard(modifier = Modifier.testTag("play_integrity_card")) {
                SectionHeader(
                    title = "Google Play Integrity API",
                    subtitle = "Official Play Integrity verdict status",
                    icon = Icons.Outlined.VerifiedUser,
                    trailing = {
                        StatusPill(
                            text = if (pi.serverVerificationConfigured) "Configured" else "Not Configured",
                            tone = headerTone
                        )
                    }
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = pi.statusHeadline,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = pi.statusExplanation,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(14.dp))

                pi.verdicts.forEachIndexed { idx, verdict ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 10.dp)
                        ) {
                            Text(
                                text = verdict.name,
                                style = MonoValueStyle,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = verdict.detail,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutcomeBadge(verdict.outcome)
                    }
                    if (idx < pi.verdicts.lastIndex) {
                        HorizontalDivider(
                            thickness = 0.5.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                NoticeBanner(
                    text = stringResource(R.string.play_integrity_not_configured_hint),
                    tone = StatusTone.NEUTRAL,
                    icon = Icons.Outlined.Info
                )
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun SummaryMetricTile(
    label: String,
    count: Int,
    tone: StatusTone,
    modifier: Modifier = Modifier
) {
    val (accent, container, onContainer) = StatusColorsFor(tone)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = container
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.headlineSmall,
                color = accent,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = onContainer
            )
        }
    }
}

@Composable
private fun IntegrityCheckRow(item: IntegrityCheckItem) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 10.dp)
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = item.value,
                    style = MonoCaptionStyle,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            OutcomeBadge(item.outcome)
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = item.detail,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun OutcomeBadge(outcome: IntegrityCheckOutcome) {
    val (label, tone) = when (outcome) {
        IntegrityCheckOutcome.PASSED -> "Passed" to StatusTone.POSITIVE
        IntegrityCheckOutcome.WARNING -> "Caution" to StatusTone.WARNING
        IntegrityCheckOutcome.FAILED -> "Failed" to StatusTone.CRITICAL
        IntegrityCheckOutcome.UNAVAILABLE -> "Unavailable" to StatusTone.NEUTRAL
        IntegrityCheckOutcome.NOT_CONFIGURED -> "Not Configured" to StatusTone.INFO
    }
    StatusPill(text = label, tone = tone)
}
