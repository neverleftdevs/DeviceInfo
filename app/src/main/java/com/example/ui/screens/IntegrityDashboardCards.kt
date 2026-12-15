package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.IntegrityCheckItem
import com.example.model.IntegrityReport
import com.example.model.PlayIntegrityReport
import com.example.model.PlayIntegrityRequestStatus
import com.example.model.PlayIntegrityVerdict
import com.example.model.StatusTone
import com.example.ui.components.NoticeBanner
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusColorsFor
import com.example.ui.components.StatusPill
import com.example.ui.components.amoledCardBorder
import com.example.ui.components.semanticIconForTone
import com.example.ui.theme.AnimatedExpandChevron
import com.example.ui.theme.AnimatedIntCounter
import com.example.ui.theme.DeviceInfoMotion
import com.example.ui.theme.MonoCaptionStyle
import com.example.ui.theme.MonoValueStyle
import com.example.ui.theme.pressableScale
import com.example.ui.theme.rememberReducedMotionEnabled
import com.example.util.FormatUtils

@Composable
internal fun IntegrityOverviewPanel(
    verdict: OverallIntegrityVerdict,
    report: IntegrityReport?,
    isChecking: Boolean,
    onRunCheck: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberReducedMotionEnabled()
    val (targetAccent, targetContainer, _) = StatusColorsFor(verdict.tone)
    val accent by animateColorAsState(
        targetValue = targetAccent,
        animationSpec = if (reducedMotion) tween(0) else tween(DeviceInfoMotion.DURATION_STANDARD_MS),
        label = "overview_verdict_accent"
    )
    val container by animateColorAsState(
        targetValue = targetContainer,
        animationSpec = if (reducedMotion) tween(0) else tween(DeviceInfoMotion.DURATION_STANDARD_MS),
        label = "overview_verdict_container"
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("integrity_overview_panel"),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = container,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = semanticIconForTone(verdict.tone),
                                contentDescription = verdict.label,
                                tint = accent,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Overall Integrity",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = verdict.label,
                                style = MaterialTheme.typography.headlineMedium,
                                color = accent,
                                modifier = Modifier.testTag("integrity_overall_status_label")
                            )
                            val badgeLabel = verdict.coverageBadge ?: if (verdict.isPartialCoverage) "Partial" else null
                            if (badgeLabel != null) {
                                StatusPill(
                                    text = badgeLabel,
                                    tone = StatusTone.NEUTRAL,
                                    icon = null
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                FilledTonalButton(
                    onClick = onRunCheck,
                    enabled = !isChecking,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("integrity_action_run_button")
                ) {
                    AnimatedContent(
                        targetState = isChecking to (report == null),
                        transitionSpec = { DeviceInfoMotion.stateCrossFade(reducedMotion) },
                        label = "integrity_overview_run_btn"
                    ) { (checking, noReport) ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (checking) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.integrity_running))
                            } else {
                                Icon(
                                    imageVector = if (noReport) Icons.Outlined.PlayArrow else Icons.Outlined.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (noReport) {
                                        stringResource(R.string.integrity_run_check)
                                    } else {
                                        stringResource(R.string.integrity_rerun_check)
                                    }
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = verdict.summary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("integrity_overall_explanation")
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = if (report != null) {
                    "Last checked: ${FormatUtils.formatTimestamp(report.checkedAtMillis)}"
                } else {
                    "Last checked: Not checked in this session"
                },
                style = MonoCaptionStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("integrity_last_checked")
            )

            if (report != null) {
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CompactCountChip(
                        label = "Passed",
                        count = report.passedCount,
                        tone = StatusTone.POSITIVE,
                        modifier = Modifier.weight(1f)
                    )
                    CompactCountChip(
                        label = "Warning",
                        count = report.warningCount,
                        tone = StatusTone.WARNING,
                        modifier = Modifier.weight(1f)
                    )
                    CompactCountChip(
                        label = "Failed",
                        count = report.failedCount,
                        tone = StatusTone.CRITICAL,
                        modifier = Modifier.weight(1f)
                    )
                    CompactCountChip(
                        label = "N/A",
                        count = report.unavailableCount,
                        tone = StatusTone.NEUTRAL,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = amoledCardBorder(0.45f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        BreakdownLine(
                            label = "Local Security Diagnostics",
                            value = IntegrityUiMapper.formatLocalSummary(report),
                            testTag = "integrity_local_summary"
                        )
                        BreakdownLine(
                            label = "Google Play Integrity",
                            value = IntegrityUiMapper.formatPlaySummary(report),
                            testTag = "integrity_play_summary"
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
            )
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .padding(top = 1.dp)
                        .size(16.dp)
                )
                Text(
                    text = stringResource(R.string.integrity_disclaimer),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun CompactCountChip(
    label: String,
    count: Int,
    tone: StatusTone,
    modifier: Modifier = Modifier
) {
    val (accent, container, onContainer) = StatusColorsFor(tone)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = container
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AnimatedIntCounter(
                count = count,
                style = MaterialTheme.typography.titleLarge,
                color = accent,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = onContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun BreakdownLine(
    label: String,
    value: String,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(end = 8.dp)
        )
        Text(
            text = value,
            style = MonoCaptionStyle,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
internal fun IntegrityCategoryDividerHeader(
    title: String,
    subtitle: String,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp)
            .semantics { heading() }
            .testTag(testTag),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
internal fun IntegrityGroupCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    checks: List<IntegrityCheckItem>,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag(testTag),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = amoledCardBorder()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            SectionHeader(
                title = title,
                subtitle = subtitle,
                icon = icon,
                modifier = Modifier.semantics { heading() }
            )
            Spacer(modifier = Modifier.height(10.dp))
            checks.forEachIndexed { index, item ->
                IntegrityCheckItemRow(item = item)
                if (index < checks.lastIndex) {
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                        modifier = Modifier.padding(vertical = 10.dp)
                    )
                }
            }
        }
    }
}

@Composable
internal fun IntegrityCheckItemRow(
    item: IntegrityCheckItem,
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberReducedMotionEnabled()
    var detailsExpanded by rememberSaveable(item.id) { mutableStateOf(false) }
    val toggleInteraction = remember { MutableInteractionSource() }
    val presentation = IntegrityUiMapper.mapOutcome(item.outcome, item.value)
    val (accent, container, _) = StatusColorsFor(presentation.tone)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("integrity_check_${item.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = container,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(32.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = semanticIconForTone(presentation.tone),
                        contentDescription = presentation.label,
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp)
                    )
                    StatusPill(
                        text = presentation.label,
                        tone = presentation.tone,
                        icon = null
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = item.value,
                    style = MonoCaptionStyle,
                    color = accent
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = item.detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .pressableScale(interactionSource = toggleInteraction, pressedScale = 0.99f)
                .clip(RoundedCornerShape(8.dp))
                .clickable(
                    interactionSource = toggleInteraction,
                    indication = ripple(),
                    onClick = { detailsExpanded = !detailsExpanded }
                )
                .minimumInteractiveComponentSize()
                .padding(horizontal = 4.dp, vertical = 6.dp)
                .testTag("integrity_details_toggle_${item.id}"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Technical details",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
            AnimatedExpandChevron(
                expanded = detailsExpanded,
                contentDescription = if (detailsExpanded) {
                    "Hide technical details for ${item.title}"
                } else {
                    "Show technical details for ${item.title}"
                },
                tint = MaterialTheme.colorScheme.primary
            )
        }

        AnimatedVisibility(
            visible = detailsExpanded,
            enter = DeviceInfoMotion.expandEnter(reducedMotion),
            exit = DeviceInfoMotion.expandExit(reducedMotion)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
                    .testTag("integrity_details_body_${item.id}"),
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = amoledCardBorder(0.55f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TechnicalKvLine("Check Identifier", item.id)
                    TechnicalKvLine("Reported Value", item.value)
                    TechnicalKvLine("Evaluation Outcome", "${item.outcome.name} (${presentation.label})")
                    TechnicalKvLine("Diagnostic Note", item.detail)
                }
            }
        }
    }
}

@Composable
internal fun GooglePlayIntegrityCard(
    playIntegrity: PlayIntegrityReport,
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberReducedMotionEnabled()
    val requestStatus = IntegrityUiMapper.resolvePlayRequestStatus(playIntegrity)
    val (headerBadge, headerTone) = IntegrityUiMapper.mapPlayIntegrityHeader(playIntegrity)
    var apiDetailsExpanded by rememberSaveable("play_integrity_api_details") { mutableStateOf(false) }
    val apiToggleInteraction = remember { MutableInteractionSource() }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("play_integrity_card"),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = amoledCardBorder()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            SectionHeader(
                title = "Play Integrity API",
                subtitle = "Google-verified Basic, Device, and Strong Integrity verdicts",
                icon = Icons.Outlined.VerifiedUser,
                modifier = Modifier.semantics { heading() },
                trailing = {
                    StatusPill(
                        text = headerBadge,
                        tone = headerTone
                    )
                }
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = playIntegrity.statusHeadline,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = playIntegrity.statusExplanation,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(12.dp))

            playIntegrity.verdicts.forEachIndexed { idx, verdict ->
                PlayVerdictRow(verdict = verdict)
                if (idx < playIntegrity.verdicts.lastIndex) {
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .pressableScale(interactionSource = apiToggleInteraction, pressedScale = 0.99f)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(
                        interactionSource = apiToggleInteraction,
                        indication = ripple(),
                        onClick = { apiDetailsExpanded = !apiDetailsExpanded }
                    )
                    .minimumInteractiveComponentSize()
                    .padding(horizontal = 4.dp, vertical = 6.dp)
                    .testTag("integrity_details_toggle_play_api"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Play Integrity technical details",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                AnimatedExpandChevron(
                    expanded = apiDetailsExpanded,
                    contentDescription = if (apiDetailsExpanded) {
                        "Hide Play Integrity technical details"
                    } else {
                        "Show Play Integrity technical details"
                    },
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            AnimatedVisibility(
                visible = apiDetailsExpanded,
                enter = DeviceInfoMotion.expandEnter(reducedMotion),
                exit = DeviceInfoMotion.expandExit(reducedMotion)
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                        .testTag("integrity_details_body_play_api"),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = amoledCardBorder(0.55f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        TechnicalKvLine("Request Status", requestStatus.name)
                        TechnicalKvLine("Play Integrity API Ready", if (playIntegrity.apiAvailable) "Yes" else "No")
                        TechnicalKvLine("Cloud Project Configured", if (playIntegrity.cloudProjectConfigured) "Yes" else "No")
                        TechnicalKvLine("Backend Verification", if (playIntegrity.serverVerificationConfigured) "Configured" else "Not Configured")
                        TechnicalKvLine("Encrypted Token Issued", if (playIntegrity.tokenAcquired) "Yes" else "No")
                        if (!playIntegrity.errorDetail.isNullOrBlank()) {
                            TechnicalKvLine("Error Detail", playIntegrity.errorDetail)
                        }
                    }
                }
            }

            when (requestStatus) {
                PlayIntegrityRequestStatus.NOT_CONFIGURED -> {
                    Spacer(modifier = Modifier.height(10.dp))
                    NoticeBanner(
                        text = stringResource(R.string.play_integrity_not_configured_hint),
                        tone = StatusTone.NEUTRAL,
                        icon = Icons.Outlined.Info
                    )
                }
                PlayIntegrityRequestStatus.NETWORK_UNAVAILABLE -> {
                    Spacer(modifier = Modifier.height(10.dp))
                    NoticeBanner(
                        text = stringResource(R.string.play_integrity_network_unavailable_hint),
                        tone = StatusTone.WARNING,
                        icon = Icons.Outlined.Info
                    )
                }
                PlayIntegrityRequestStatus.API_ERROR -> {
                    Spacer(modifier = Modifier.height(10.dp))
                    NoticeBanner(
                        text = stringResource(R.string.play_integrity_api_error_hint),
                        tone = StatusTone.CRITICAL,
                        icon = Icons.Outlined.Info
                    )
                }
                else -> Unit
            }
        }
    }
}

@Composable
private fun PlayVerdictRow(verdict: PlayIntegrityVerdict) {
    val presentation = IntegrityUiMapper.mapOutcome(verdict.outcome, verdict.detail)
    val (accent, container, _) = StatusColorsFor(presentation.tone)
    val friendlyTitle = IntegrityUiMapper.friendlyPlayVerdictTitle(verdict.name)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp)
            .testTag("play_verdict_${verdict.name}"),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(end = 10.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = container,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(26.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = semanticIconForTone(presentation.tone),
                        contentDescription = presentation.label,
                        tint = accent,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
            Column {
                Text(
                    text = friendlyTitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = verdict.name,
                    style = MonoCaptionStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = verdict.detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        StatusPill(
            text = presentation.label,
            tone = presentation.tone,
            icon = null
        )
    }
}

@Composable
private fun TechnicalKvLine(label: String, value: String) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MonoCaptionStyle,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
