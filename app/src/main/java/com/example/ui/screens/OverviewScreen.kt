package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Android
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.BatteryStd
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.DeviceDiagnosticsSnapshot
import com.example.model.SpecRow
import com.example.model.StatusTone
import com.example.ui.components.CircularMetricGauge
import com.example.ui.components.DiagnosticCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.SpecRowItem
import com.example.ui.components.StatusPill
import com.example.ui.components.amoledCardBorder
import com.example.ui.theme.DeviceInfoMotion
import com.example.ui.theme.MonoCaptionStyle
import com.example.ui.theme.pressableScale
import com.example.ui.theme.rememberReducedMotionEnabled
import com.example.util.FormatUtils

@Composable
fun OverviewScreen(
    snapshot: DeviceDiagnosticsSnapshot,
    onCopy: (String, String) -> Unit,
    onNavigateToAccess: () -> Unit,
    onNavigateToIntegrity: () -> Unit,
    onNavigateToHardware: () -> Unit,
    onNavigateToBatteryStorage: () -> Unit,
    isExportingReport: Boolean = false,
    onExportReportPdf: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val overview = snapshot.overview
    val reducedMotion = rememberReducedMotionEnabled()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("overview_screen_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Expressive Device Hero Card
        item(key = "hero", contentType = "hero") {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateItem()
                    .testTag("overview_hero_card"),
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(22.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = overview.manufacturer.uppercase(),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f),
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = overview.model,
                                style = MaterialTheme.typography.headlineLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${overview.deviceName} · ${overview.marketCodename}",
                                style = MonoCaptionStyle,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.PhoneAndroid,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HeroTagChip(
                            icon = Icons.Outlined.Android,
                            label = "Android ${overview.androidVersion}",
                            subLabel = "API ${overview.apiLevel}",
                            modifier = Modifier.weight(1f)
                        )
                        HeroTagChip(
                            icon = Icons.Outlined.Security,
                            label = "Security Patch",
                            subLabel = overview.securityPatchLevel,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Live Resource Gauges
        item(key = "gauges", contentType = "gauges") {
            DiagnosticCard(modifier = Modifier.animateItem()) {
                SectionHeader(
                    title = "Live Telemetry",
                    subtitle = "Updated ${FormatUtils.formatTimestamp(snapshot.lastUpdatedMillis)}"
                )
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    GaugeTile(
                        title = "RAM",
                        progress = overview.ramUsagePercent / 100f,
                        centerLabel = "${overview.ramUsagePercent}%",
                        centerSubLabel = FormatUtils.formatBytesBinary(overview.totalRamBytes),
                        accentColor = MaterialTheme.colorScheme.primary,
                        onClick = onNavigateToHardware,
                        testTag = "overview_ram_gauge"
                    )
                    GaugeTile(
                        title = "Storage",
                        progress = overview.internalStoragePercent / 100f,
                        centerLabel = "${overview.internalStoragePercent}%",
                        centerSubLabel = FormatUtils.formatStorageDecimal(overview.internalStorageTotalBytes),
                        accentColor = MaterialTheme.colorScheme.secondary,
                        onClick = onNavigateToBatteryStorage,
                        testTag = "overview_storage_gauge"
                    )
                    GaugeTile(
                        title = "Battery",
                        progress = (overview.batteryPercent ?: 0) / 100f,
                        centerLabel = overview.batteryPercent?.let { "$it%" } ?: "N/A",
                        centerSubLabel = if (overview.isCharging) "Charging" else "Battery",
                        accentColor = MaterialTheme.colorScheme.tertiary,
                        onClick = onNavigateToBatteryStorage,
                        testTag = "overview_battery_gauge"
                    )
                }
            }
        }

        // Access & Integrity Quick Status
        item(key = "access_status", contentType = "access_status") {
            SectionHeader(
                title = "System Access & Integrity",
                subtitle = "Passive security & privilege status"
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                QuickStatusCard(
                    title = "Root Status",
                    statusText = overview.rootSummary,
                    tone = overview.rootTone,
                    icon = Icons.Outlined.AdminPanelSettings,
                    onClick = onNavigateToAccess,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("overview_root_card")
                )
                QuickStatusCard(
                    title = "Shizuku",
                    statusText = overview.shizukuSummary,
                    tone = overview.shizukuTone,
                    icon = Icons.Outlined.Terminal,
                    onClick = onNavigateToAccess,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("overview_shizuku_card")
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            val integrityInteraction = remember { MutableInteractionSource() }
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .pressableScale(interactionSource = integrityInteraction)
                    .clip(MaterialTheme.shapes.large)
                    .clickable(
                        interactionSource = integrityInteraction,
                        indication = ripple(),
                        onClick = onNavigateToIntegrity
                    )
                    .minimumInteractiveComponentSize()
                    .testTag("overview_integrity_banner"),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 15.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.VerifiedUser,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Text(
                                text = "Android Integrity Check",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                text = "Verified Boot, Play System Update & Play Integrity API",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = "Open Android Integrity Check",
                        tint = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            val exportInteraction = remember { MutableInteractionSource() }
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .pressableScale(
                        interactionSource = exportInteraction,
                        enabled = !isExportingReport
                    )
                    .clip(MaterialTheme.shapes.large)
                    .clickable(
                        interactionSource = exportInteraction,
                        indication = ripple(),
                        enabled = !isExportingReport,
                        onClick = onExportReportPdf
                    )
                    .minimumInteractiveComponentSize()
                    .testTag("overview_export_pdf_card"),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                border = amoledCardBorder()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 15.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PictureAsPdf,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.export_report_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            AnimatedContent(
                                targetState = isExportingReport,
                                transitionSpec = { DeviceInfoMotion.stateCrossFade(reducedMotion) },
                                label = "overview_export_subtitle"
                            ) { exporting ->
                                Text(
                                    text = if (exporting) {
                                        stringResource(R.string.export_report_preparing)
                                    } else {
                                        stringResource(R.string.export_report_desc)
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    AnimatedContent(
                        targetState = isExportingReport,
                        transitionSpec = { DeviceInfoMotion.iconSwapTransform(reducedMotion) },
                        label = "overview_export_trailing"
                    ) { exporting ->
                        if (exporting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = stringResource(R.string.export_report_title),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Complete Overview Specification List
        item(key = "overview_specs", contentType = "overview_specs") {
            val rows = remember(overview, snapshot.battery.chargingStatus) {
                listOf(
                    SpecRow("Manufacturer", overview.manufacturer),
                    SpecRow("Model", overview.model),
                    SpecRow("Device Name", overview.deviceName),
                    SpecRow("Android Version", overview.androidVersion),
                    SpecRow("API Level", overview.apiLevel.toString(), isMonospace = true),
                    SpecRow("Security Patch Level", overview.securityPatchLevel, isMonospace = true),
                    SpecRow("CPU Architecture", overview.cpuArchitecture, isMonospace = true),
                    SpecRow(
                        "Total RAM",
                        "${FormatUtils.formatBytesBinary(overview.totalRamBytes)} (${overview.ramUsagePercent}% used)",
                        isMonospace = true
                    ),
                    SpecRow(
                        "Internal Storage Usage",
                        "${FormatUtils.formatStorageDecimal(overview.internalStorageUsedBytes)} / ${FormatUtils.formatStorageDecimal(overview.internalStorageTotalBytes)} (${overview.internalStoragePercent}%)",
                        isMonospace = true
                    ),
                    SpecRow(
                        "Battery Percentage",
                        overview.batteryPercent?.let {
                            "$it% · ${snapshot.battery.chargingStatus}"
                        } ?: "Unavailable"
                    ),
                    SpecRow(
                        "Screen Resolution",
                        "${overview.screenResolution} @ ${FormatUtils.formatRefreshRate(overview.refreshRateHz)}",
                        isMonospace = true
                    ),
                    SpecRow("Root Status", overview.rootSummary, tone = overview.rootTone),
                    SpecRow("Shizuku Status", overview.shizukuSummary, tone = overview.shizukuTone)
                )
            }
            DiagnosticCard(modifier = Modifier.animateItem()) {
                SectionHeader(
                    title = "Device Summary",
                    subtitle = "Tap any value to copy",
                    icon = Icons.Outlined.Memory
                )
                Spacer(modifier = Modifier.height(8.dp))
                rows.forEachIndexed { index, row ->
                    SpecRowItem(
                        row = row,
                        onCopy = onCopy,
                        showDivider = index < rows.lastIndex
                    )
                }
            }
        }

        item(key = "bottom_spacer", contentType = "spacer") { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun HeroTagChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    subLabel: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subLabel,
                    style = MonoCaptionStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun GaugeTile(
    title: String,
    progress: Float,
    centerLabel: String,
    centerSubLabel: String,
    accentColor: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
    testTag: String
) {
    val interactionSource = remember { MutableInteractionSource() }
    Column(
        modifier = Modifier
            .pressableScale(interactionSource = interactionSource, pressedScale = 0.96f)
            .clip(RoundedCornerShape(16.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(),
                onClick = onClick
            )
            .padding(horizontal = 6.dp, vertical = 4.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CircularMetricGauge(
            progress = progress,
            centerLabel = centerLabel,
            centerSubLabel = centerSubLabel,
            accentColor = accentColor,
            size = 86.dp,
            strokeWidth = 8.dp
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun QuickStatusCard(
    title: String,
    statusText: String,
    tone: StatusTone,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    Card(
        modifier = modifier
            .pressableScale(interactionSource = interactionSource)
            .clip(MaterialTheme.shapes.large)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(),
                onClick = onClick
            )
            .minimumInteractiveComponentSize(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        border = amoledCardBorder()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            StatusPill(text = statusText, tone = tone)
        }
    }
}
