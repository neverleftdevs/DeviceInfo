package com.example.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Android
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import java.util.Locale
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.CopyMode
import com.example.model.CpuInfo
import com.example.model.DeviceDiagnosticsSnapshot
import com.example.model.OverviewCustomizationConfig
import com.example.model.OverviewGaugeId
import com.example.model.OverviewInfo
import com.example.model.OverviewSectionId
import com.example.model.SpecRow
import com.example.model.StatusTone
import com.example.ui.components.CircularMetricGauge
import com.example.ui.components.DiagnosticCard
import com.example.ui.components.DraggableHorizontalItemBox
import com.example.ui.components.DraggableVerticalCardSlot
import com.example.ui.components.LocalCopyMode
import com.example.ui.components.SectionHeader
import com.example.ui.components.SpecRowItem
import com.example.ui.components.StatusPill
import com.example.ui.components.amoledCardBorder
import com.example.ui.theme.MonoCaptionStyle
import com.example.util.FormatUtils

@Composable
fun OverviewScreen(
    snapshot: DeviceDiagnosticsSnapshot,
    onCopy: (String, String) -> Unit,
    onNavigateToAccess: () -> Unit,
    onNavigateToHardware: () -> Unit,
    onNavigateToBatteryStorage: () -> Unit,
    isExportingReport: Boolean = false,
    onExportReportPdf: () -> Unit = {},
    onNavigateToApps: () -> Unit = {},
    onNavigateToSpeedTest: () -> Unit = {},
    customization: OverviewCustomizationConfig = OverviewCustomizationConfig(),
    isEditMode: Boolean = false,
    onEnterEditMode: () -> Unit = {},
    onUpdateCustomization: (OverviewCustomizationConfig) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val overview = snapshot.overview
    val lastUpdatedMillis = snapshot.lastUpdatedMillis
    val chargingStatus = snapshot.battery.chargingStatus
    val normalizedConfig = remember(customization) { customization.normalized() }
    val displayedSections = remember(normalizedConfig, isEditMode) {
        if (isEditMode) {
            normalizedConfig.sectionOrder
        } else {
            normalizedConfig.sectionOrder.filter { it !in normalizedConfig.hiddenSections }
        }
    }
    val visibleSectionCount = remember(normalizedConfig.hiddenSections) {
        OverviewSectionId.entries.size - normalizedConfig.hiddenSections.size
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("overview_screen_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        itemsIndexed(
            items = displayedSections,
            key = { _, section -> section.name },
            contentType = { _, section -> section.name }
        ) { index, section ->
            val isVisible = section !in normalizedConfig.hiddenSections
            DraggableVerticalCardSlot(
                itemKey = "overview_${section.name.lowercase()}",
                label = section.label,
                index = normalizedConfig.sectionOrder.indexOf(section).coerceAtLeast(0),
                itemCount = normalizedConfig.sectionOrder.size,
                isEditMode = isEditMode,
                isVisible = isVisible,
                canHide = visibleSectionCount > 1,
                onToggleVisibility = {
                    onUpdateCustomization(normalizedConfig.toggleSectionVisible(section))
                },
                onEnterEditMode = onEnterEditMode,
                onMove = { from, to ->
                    onUpdateCustomization(normalizedConfig.moveSection(from, to))
                },
                spacingDp = 16.dp
            ) {
                when (section) {
                    OverviewSectionId.HERO -> OverviewHeroCard(overview = overview)
                    OverviewSectionId.TELEMETRY -> OverviewTelemetryCard(
                        overview = overview,
                        cpu = snapshot.hardware.cpu,
                        config = normalizedConfig,
                        lastUpdatedMillis = lastUpdatedMillis,
                        isEditMode = isEditMode,
                        onEnterEditMode = onEnterEditMode,
                        onMoveGauge = { from, to ->
                            onUpdateCustomization(normalizedConfig.moveGauge(from, to))
                        },
                        onToggleGauge = { gauge ->
                            onUpdateCustomization(normalizedConfig.toggleGaugeVisible(gauge))
                        },
                        onNavigateToHardware = onNavigateToHardware,
                        onNavigateToBatteryStorage = onNavigateToBatteryStorage
                    )
                    OverviewSectionId.ACCESS_AND_TOOLS -> OverviewAccessAndExportSection(
                        rootSummary = overview.rootSummary,
                        rootTone = overview.rootTone,
                        shizukuSummary = overview.shizukuSummary,
                        shizukuTone = overview.shizukuTone,
                        onNavigateToAccess = onNavigateToAccess,
                        onNavigateToApps = onNavigateToApps,
                        onNavigateToSpeedTest = onNavigateToSpeedTest,
                        isExportingReport = isExportingReport,
                        onExportReportPdf = onExportReportPdf
                    )
                    OverviewSectionId.SUMMARY -> OverviewSummaryCard(
                        overview = overview,
                        chargingStatus = chargingStatus,
                        onCopy = onCopy
                    )
                }
            }
        }

        item(key = "bottom_spacer", contentType = "spacer") { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun OverviewHeroCard(overview: OverviewInfo) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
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

@Composable
private fun OverviewTelemetryCard(
    overview: OverviewInfo,
    cpu: CpuInfo,
    config: OverviewCustomizationConfig,
    lastUpdatedMillis: Long,
    isEditMode: Boolean,
    onEnterEditMode: () -> Unit,
    onMoveGauge: (from: Int, to: Int) -> Unit,
    onToggleGauge: (OverviewGaugeId) -> Unit,
    onNavigateToHardware: () -> Unit,
    onNavigateToBatteryStorage: () -> Unit
) {
    val displayedGauges = remember(config, isEditMode) {
        if (isEditMode) {
            config.gaugeOrder
        } else {
            config.gaugeOrder.filter { it in config.visibleGauges }.ifEmpty { listOf(OverviewGaugeId.RAM) }
        }
    }
    DiagnosticCard(modifier = Modifier.testTag("overview_telemetry_card")) {
        SectionHeader(
            title = "Live Telemetry",
            subtitle = if (isEditMode) {
                "Drag gauges left/right or tap to show/hide"
            } else {
                "Updated ${FormatUtils.formatTimestamp(lastUpdatedMillis)}"
            }
        )
        Spacer(modifier = Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            displayedGauges.forEachIndexed { index, gauge ->
                key(gauge.name) {
                    val isVisible = gauge in config.visibleGauges
                    val onGaugeClick: () -> Unit = if (isEditMode) {
                        { onToggleGauge(gauge) }
                    } else {
                        when (gauge) {
                            OverviewGaugeId.RAM, OverviewGaugeId.CPU -> onNavigateToHardware
                            OverviewGaugeId.STORAGE, OverviewGaugeId.BATTERY -> onNavigateToBatteryStorage
                        }
                    }
                    DraggableHorizontalItemBox(
                        itemKey = "gauge_${gauge.name}",
                        index = index,
                        itemCount = displayedGauges.size,
                        isEditMode = isEditMode,
                        onEnterEditMode = onEnterEditMode,
                        onMove = onMoveGauge,
                        spacingDp = 4.dp,
                        wobbleDegrees = 1.2f,
                        cornerRadius = 16.dp,
                        modifier = Modifier
                            .weight(1f)
                            .alpha(if (isEditMode && !isVisible) 0.45f else 1f)
                    ) {
                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                            when (gauge) {
                            OverviewGaugeId.RAM -> GaugeTile(
                                title = "RAM",
                                progress = overview.ramUsagePercent / 100f,
                                centerLabel = "${overview.ramUsagePercent}%",
                                centerSubLabel = FormatUtils.formatBytesBinary(overview.totalRamBytes),
                                accentColor = MaterialTheme.colorScheme.primary,
                                onClick = onGaugeClick,
                                testTag = "overview_ram_gauge"
                            )
                            OverviewGaugeId.STORAGE -> GaugeTile(
                                title = "Storage",
                                progress = overview.internalStoragePercent / 100f,
                                centerLabel = "${overview.internalStoragePercent}%",
                                centerSubLabel = FormatUtils.formatStorageDecimal(overview.internalStorageTotalBytes),
                                accentColor = MaterialTheme.colorScheme.secondary,
                                onClick = onGaugeClick,
                                testTag = "overview_storage_gauge"
                            )
                            OverviewGaugeId.BATTERY -> {
                                val batterySubLabel = when {
                                    overview.batteryTempCelsius != null ->
                                        FormatUtils.formatTemperatureCelsiusShort(overview.batteryTempCelsius)
                                    overview.batteryCapacityMah != null ->
                                        String.format(Locale.US, "%.0f mAh", overview.batteryCapacityMah)
                                    overview.isCharging -> "Charging"
                                    else -> "Health"
                                }
                                GaugeTile(
                                    title = "Battery",
                                    progress = (overview.batteryPercent ?: 0) / 100f,
                                    centerLabel = overview.batteryPercent?.let { "$it%" } ?: "N/A",
                                    centerSubLabel = batterySubLabel,
                                    accentColor = MaterialTheme.colorScheme.tertiary,
                                    onClick = onGaugeClick,
                                    testTag = "overview_battery_gauge"
                                )
                            }
                            OverviewGaugeId.CPU -> {
                                val peakCurrent = cpu.coreFrequencies.mapNotNull { it.currentKHz }.maxOrNull()
                                val peakMax = cpu.coreFrequencies.mapNotNull { it.maxKHz }.maxOrNull()
                                val ratio = if (peakCurrent != null && peakMax != null && peakMax > 0L) {
                                    (peakCurrent.toFloat() / peakMax.toFloat()).coerceIn(0f, 1f)
                                } else {
                                    0f
                                }
                                GaugeTile(
                                    title = "CPU",
                                    progress = ratio,
                                    centerLabel = peakCurrent?.let { FormatUtils.formatFrequencyKHz(it) } ?: "N/A",
                                    centerSubLabel = "${cpu.coreCount} Cores",
                                    accentColor = MaterialTheme.colorScheme.primary,
                                    onClick = onGaugeClick,
                                    testTag = "overview_cpu_gauge"
                                )
                            }
                        }
                        if (isEditMode) {
                            Icon(
                                imageVector = if (isVisible) Icons.Filled.CheckCircle else Icons.Filled.AddCircleOutline,
                                contentDescription = if (isVisible) "Hide ${gauge.label}" else "Show ${gauge.label}",
                                tint = if (isVisible) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(4.dp)
                                    .size(18.dp)
                                    .testTag("customize_gauge_${gauge.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        }
    }
}
}

@Composable
private fun OverviewAccessAndExportSection(
    rootSummary: String,
    rootTone: StatusTone,
    shizukuSummary: String,
    shizukuTone: StatusTone,
    onNavigateToAccess: () -> Unit,
    onNavigateToApps: () -> Unit,
    onNavigateToSpeedTest: () -> Unit,
    isExportingReport: Boolean,
    onExportReportPdf: () -> Unit
) {
    Column {
        SectionHeader(
            title = "System Access",
            subtitle = "Passive security & privilege status"
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            QuickStatusCard(
                title = "Root Status",
                statusText = if (rootSummary == "Root Not Detected") "Not Detected" else rootSummary,
                tone = rootTone,
                icon = Icons.Outlined.AdminPanelSettings,
                onClick = onNavigateToAccess,
                modifier = Modifier
                    .weight(1f)
                    .testTag("overview_root_card")
            )
            QuickStatusCard(
                title = "Shizuku",
                statusText = shizukuSummary,
                tone = shizukuTone,
                icon = Icons.Outlined.Terminal,
                onClick = onNavigateToAccess,
                modifier = Modifier
                    .weight(1f)
                    .testTag("overview_shizuku_card")
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.large)
                .clickable(onClick = onNavigateToApps)
                .minimumInteractiveComponentSize()
                .testTag("overview_apps_analyzer_card"),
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
                        imageVector = Icons.Outlined.Apps,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.screen_apps_analyzer),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Inspect APK certificates, permissions, extract APKs & manage apps",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = stringResource(R.string.screen_apps_analyzer),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.large)
                .clickable(onClick = onNavigateToSpeedTest)
                .minimumInteractiveComponentSize()
                .testTag("overview_speed_test_card"),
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
                        imageVector = Icons.Outlined.Speed,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.screen_speed_test),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Measure live download, upload, ping & jitter throughput",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = stringResource(R.string.screen_speed_test),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.large)
                .clickable(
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
                        Text(
                            text = if (isExportingReport) {
                                stringResource(R.string.export_report_preparing)
                            } else {
                                stringResource(R.string.export_report_desc)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (isExportingReport) {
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

@Composable
private fun OverviewSummaryCard(
    overview: OverviewInfo,
    chargingStatus: String,
    onCopy: (String, String) -> Unit
) {
    val rows = remember(overview, chargingStatus) {
        val activeHz = FormatUtils.formatRefreshRate(overview.refreshRateHz)
        val maxHz = overview.maxRefreshRateHz
        val displaySummary = if (maxHz != null && maxHz > overview.refreshRateHz + 0.5f) {
            "${overview.screenResolution} @ $activeHz (${FormatUtils.formatRefreshRate(maxHz)} max)"
        } else {
            "${overview.screenResolution} @ $activeHz"
        }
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
                    "$it% · $chargingStatus"
                } ?: "Unavailable"
            ),
            SpecRow(
                "Screen Resolution",
                displaySummary,
                isMonospace = true
            ),
            SpecRow("Root Status", overview.rootSummary, tone = overview.rootTone),
            SpecRow("Shizuku Status", overview.shizukuSummary, tone = overview.shizukuTone)
        ).distinctBy { it.label }
    }
    val copyMode = LocalCopyMode.current
    DiagnosticCard(modifier = Modifier.testTag("overview_summary_card")) {
        SectionHeader(
            title = "Device Summary",
            subtitle = when (copyMode) {
                CopyMode.ALL -> "Tap any value to copy"
                CopyMode.IMPORTANT -> "Key specs only are copyable"
                CopyMode.NONE -> "Read-only (copying disabled)"
            },
            icon = Icons.Outlined.Memory
        )
        Spacer(modifier = Modifier.height(8.dp))
        rows.forEachIndexed { index, row ->
            key(row.label) {
                SpecRowItem(
                    row = row,
                    onCopy = onCopy,
                    showDivider = index < rows.lastIndex
                )
            }
        }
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
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 4.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CircularMetricGauge(
            progress = progress,
            centerLabel = centerLabel,
            centerSubLabel = centerSubLabel,
            accentColor = accentColor,
            size = 78.dp,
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
    Card(
        modifier = modifier
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onClick)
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
