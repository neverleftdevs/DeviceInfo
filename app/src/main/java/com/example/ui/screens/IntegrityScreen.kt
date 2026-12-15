package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.GppMaybe
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Policy
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.IntegrityReport
import com.example.model.StatusTone
import com.example.ui.components.NoticeBanner
import com.example.ui.components.amoledCardBorder
import com.example.ui.theme.DeviceInfoMotion
import com.example.ui.theme.rememberReducedMotionEnabled
import com.example.viewmodel.IntegrityUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IntegrityScreen(
    uiState: IntegrityUiState,
    onRefresh: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberReducedMotionEnabled()
    val isChecking = uiState is IntegrityUiState.Loading ||
        (uiState is IntegrityUiState.Ready && uiState.isRefreshing)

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
                        enabled = !isChecking,
                        modifier = Modifier.testTag("integrity_refresh_button")
                    ) {
                        AnimatedContent(
                            targetState = isChecking,
                            transitionSpec = { DeviceInfoMotion.iconSwapTransform(reducedMotion) },
                            label = "integrity_topbar_refresh"
                        ) { checking ->
                            if (checking) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.Refresh,
                                    contentDescription = stringResource(R.string.action_refresh)
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            AnimatedVisibility(
                visible = uiState is IntegrityUiState.Ready && uiState.isRefreshing,
                enter = DeviceInfoMotion.bannerEnter(reducedMotion),
                exit = DeviceInfoMotion.bannerExit(reducedMotion)
            ) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("integrity_refreshing_indicator")
                )
            }

            AnimatedContent(
                targetState = uiState::class,
                transitionSpec = { DeviceInfoMotion.stateCrossFade(reducedMotion) },
                label = "integrity_ui_state_transition"
            ) { stateClass ->
                when (stateClass) {
                    IntegrityUiState.Initial::class -> {
                        val initialVerdict = IntegrityUiMapper.resolveOverallVerdict(IntegrityUiState.Initial)
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("integrity_initial_state"),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            item(key = "overview", contentType = "overview") {
                                IntegrityOverviewPanel(
                                    verdict = initialVerdict,
                                    report = null,
                                    isChecking = false,
                                    onRunCheck = onRefresh
                                )
                            }
                            item(key = "initial_hint", contentType = "initial_hint") {
                                Surface(
                                    shape = MaterialTheme.shapes.large,
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = amoledCardBorder(),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(20.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Security,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(28.dp)
                                        )
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Text(
                                            text = "Ready to Evaluate Integrity",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            textAlign = TextAlign.Center
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "Checks inspect local Verified Boot, Bootloader Lock, Boot State, SELinux, build tags, security patch, Mainline updates, and Google Play Integrity status.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center
                                        )
                                        Spacer(modifier = Modifier.height(14.dp))
                                        Button(
                                            onClick = onRefresh,
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("integrity_initial_run_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.PlayArrow,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(stringResource(R.string.integrity_run_check))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    IntegrityUiState.Loading::class -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp)
                                .testTag("integrity_loading_state"),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator()
                                Text(
                                    text = "Running integrity diagnostics…",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Inspecting Verified Boot, firmware build indicators, security patches, and Play Integrity.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    IntegrityUiState.Error::class -> {
                        val errorState = uiState as? IntegrityUiState.Error
                        val errorVerdict = IntegrityUiMapper.resolveOverallVerdict(
                            errorState ?: IntegrityUiState.Error("Unable to complete integrity check.")
                        )
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("integrity_error_state"),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            item(key = "overview", contentType = "overview") {
                                IntegrityOverviewPanel(
                                    verdict = errorVerdict,
                                    report = null,
                                    isChecking = false,
                                    onRunCheck = onRefresh
                                )
                            }
                            item(key = "error_panel", contentType = "error_panel") {
                                Surface(
                                    shape = MaterialTheme.shapes.large,
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = amoledCardBorder(),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(18.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        NoticeBanner(
                                            text = errorState?.message ?: "Unable to complete integrity check.",
                                            tone = StatusTone.CRITICAL,
                                            icon = Icons.Outlined.GppMaybe
                                        )
                                        Text(
                                            text = stringResource(R.string.integrity_error_note),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Button(
                                            onClick = onRefresh,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .minimumInteractiveComponentSize()
                                                .testTag("integrity_retry_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Refresh,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(stringResource(R.string.integrity_retry_check))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        val readyState = uiState as? IntegrityUiState.Ready
                        if (readyState != null) {
                            IntegrityReportDashboard(
                                report = readyState.report,
                                isChecking = readyState.isRefreshing,
                                onRunCheck = onRefresh
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IntegrityReportDashboard(
    report: IntegrityReport,
    isChecking: Boolean,
    onRunCheck: () -> Unit
) {
    val verdict = remember(report) { IntegrityUiMapper.resolveReportVerdict(report) }
    val groups = remember(report.deviceChecks) {
        IntegrityUiMapper.groupDeviceChecks(report.deviceChecks)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("integrity_report_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "overview", contentType = "overview") {
            IntegrityOverviewPanel(
                verdict = verdict,
                report = report,
                isChecking = isChecking,
                onRunCheck = onRunCheck,
                modifier = Modifier.animateItem()
            )
        }

        if (groups.bootChecks.isNotEmpty() || groups.systemChecks.isNotEmpty()) {
            item(key = "local_section_label", contentType = "section_header") {
                IntegrityCategoryDividerHeader(
                    title = "Local Security Diagnostics",
                    subtitle = "On-device firmware and boot properties only (independent of Google Play Integrity)",
                    testTag = "local_diagnostics_section_header",
                    modifier = Modifier.animateItem()
                )
            }
        }

        if (groups.bootChecks.isNotEmpty()) {
            item(key = "device_integrity", contentType = "integrity_group") {
                IntegrityGroupCard(
                    title = "Boot & Lock State",
                    subtitle = "Verified Boot, Bootloader Lock, and Boot State",
                    icon = Icons.Outlined.Policy,
                    checks = groups.bootChecks,
                    testTag = "device_integrity_card",
                    modifier = Modifier.animateItem()
                )
            }
        }

        if (groups.systemChecks.isNotEmpty()) {
            item(key = "system_integrity", contentType = "integrity_group") {
                IntegrityGroupCard(
                    title = "Other Local Security Checks",
                    subtitle = "SELinux, firmware build tags, security patch & Mainline",
                    icon = Icons.Outlined.Build,
                    checks = groups.systemChecks,
                    testTag = "system_integrity_card",
                    modifier = Modifier.animateItem()
                )
            }
        }

        item(key = "play_section_label", contentType = "section_header") {
            IntegrityCategoryDividerHeader(
                title = "Google Play Integrity",
                subtitle = "Server-verified Google Play Integrity API verdicts",
                testTag = "play_integrity_section_header",
                modifier = Modifier.animateItem()
            )
        }

        item(key = "play_integrity", contentType = "play_integrity") {
            GooglePlayIntegrityCard(
                playIntegrity = report.playIntegrity,
                modifier = Modifier.animateItem()
            )
        }

        item(key = "bottom_spacer", contentType = "spacer") { Spacer(modifier = Modifier.height(12.dp)) }
    }
}
