package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.example.ui.components.DiagnosticActionCard
import com.example.ui.components.DiagnosticCard
import com.example.ui.components.DraggableHorizontalItemBox
import com.example.ui.components.DraggableVerticalCardSlot
import com.example.ui.components.LocalCopyMode
import com.example.ui.components.ProvideHorizontalReorderState
import com.example.ui.components.ProvideVerticalReorderState
import com.example.ui.components.SectionHeader
import com.example.ui.components.SpecRowItem
import com.example.ui.components.StatusPill
import com.example.ui.components.amoledCardBorder
import com.example.ui.components.horizontalReorderContainer
import com.example.ui.components.verticalReorderContainer
import com.example.ui.theme.MonoCaptionStyle
import com.example.util.FormatUtils
import com.example.ui.theme.AppIcons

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
    onNavigateToAtlas: () -> Unit = {},
    atlasConfigured: Boolean = false,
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

    val listState = rememberLazyListState()
    ProvideVerticalReorderState(listState = listState) { verticalReorderState ->
        LazyColumn(
            state = listState,
            userScrollEnabled = !verticalReorderState.isDragging,
            modifier = modifier
                .fillMaxSize()
                .verticalReorderContainer(verticalReorderState)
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
                        onNavigateToAtlas = onNavigateToAtlas,
                        atlasConfigured = atlasConfigured,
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
                            imageVector = AppIcons.Outlined.PhoneAndroid,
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
                    icon = AppIcons.Outlined.Android,
                    label = "Android ${overview.androidVersion}",
                    subLabel = "API ${overview.apiLevel}",
                    modifier = Modifier.weight(1f)
                )
                HeroTagChip(
                    icon = AppIcons.Outlined.Security,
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
        val fontScale = LocalDensity.current.fontScale
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val useTwoColumnGrid = !isEditMode && displayedGauges.size > 2 &&
                (maxWidth < 270.dp || fontScale >= 1.35f)

            val renderTile: @Composable (OverviewGaugeId, Dp, () -> Unit) -> Unit =
                { gauge, ringSize, onGaugeClick ->
                    val ringStroke = if (ringSize < 68.dp) 6.5.dp else 7.5.dp
                    when (gauge) {
                        OverviewGaugeId.RAM -> GaugeTile(
                            title = "RAM",
                            progress = overview.ramUsagePercent / 100f,
                            centerLabel = "${overview.ramUsagePercent}%",
                            detailLabel = "${FormatUtils.formatBytesBinary(overview.usedRamBytes)} / ${FormatUtils.formatBytesBinary(overview.totalRamBytes)}",
                            accentColor = MaterialTheme.colorScheme.primary,
                            gaugeSize = ringSize,
                            strokeWidth = ringStroke,
                            onClick = onGaugeClick,
                            testTag = "overview_ram_gauge"
                        )
                        OverviewGaugeId.STORAGE -> GaugeTile(
                            title = "Storage",
                            progress = overview.internalStoragePercent / 100f,
                            centerLabel = "${overview.internalStoragePercent}%",
                            detailLabel = "${FormatUtils.formatStorageDecimal(overview.internalStorageUsedBytes)} / ${FormatUtils.formatStorageDecimal(overview.internalStorageTotalBytes)}",
                            accentColor = MaterialTheme.colorScheme.secondary,
                            gaugeSize = ringSize,
                            strokeWidth = ringStroke,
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
                                detailLabel = batterySubLabel,
                                accentColor = MaterialTheme.colorScheme.tertiary,
                                gaugeSize = ringSize,
                                strokeWidth = ringStroke,
                                onClick = onGaugeClick,
                                testTag = "overview_battery_gauge"
                            )
                        }
                        OverviewGaugeId.CPU -> {
                            val (peakCurrent, peakMax) = remember(cpu.coreFrequencies) {
                                var maxCur: Long? = null
                                var maxCap: Long? = null
                                for (core in cpu.coreFrequencies) {
                                    val cur = core.currentKHz
                                    if (cur != null && (maxCur == null || cur > maxCur)) maxCur = cur
                                    val cap = core.maxKHz
                                    if (cap != null && (maxCap == null || cap > maxCap)) maxCap = cap
                                }
                                maxCur to maxCap
                            }
                            val ratio = if (peakCurrent != null && peakMax != null && peakMax > 0L) {
                                (peakCurrent.toFloat() / peakMax.toFloat()).coerceIn(0f, 1f)
                            } else {
                                0f
                            }
                            val freqText = peakCurrent?.let { FormatUtils.formatFrequencyKHz(it) }
                            val ringCenterText = if (peakCurrent != null && peakMax != null && peakMax > 0L) {
                                "${(ratio * 100f).toInt()}%"
                            } else {
                                "${cpu.coreCount}C"
                            }
                            val cpuDetailText = if (freqText != null) {
                                "$freqText · ${cpu.coreCount}C"
                            } else {
                                "${cpu.coreCount} Cores"
                            }
                            GaugeTile(
                                title = "CPU",
                                progress = ratio,
                                centerLabel = ringCenterText,
                                detailLabel = cpuDetailText,
                                accentColor = MaterialTheme.colorScheme.primary,
                                gaugeSize = ringSize,
                                strokeWidth = ringStroke,
                                onClick = onGaugeClick,
                                testTag = "overview_cpu_gauge"
                            )
                        }
                    }
                }

            if (useTwoColumnGrid) {
                val ringSize = ((maxWidth / 2f) - 24.dp).coerceIn(66.dp, 80.dp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    displayedGauges.chunked(2).forEach { rowGauges ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowGauges.forEach { gauge ->
                                val onGaugeClick = when (gauge) {
                                    OverviewGaugeId.RAM, OverviewGaugeId.CPU -> onNavigateToHardware
                                    OverviewGaugeId.STORAGE, OverviewGaugeId.BATTERY -> onNavigateToBatteryStorage
                                }
                                Box(
                                    modifier = Modifier.weight(1f),
                                    contentAlignment = Alignment.TopCenter
                                ) {
                                    renderTile(gauge, ringSize, onGaugeClick)
                                }
                            }
                            if (rowGauges.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            } else {
                val tileWidth = (maxWidth - 12.dp) / displayedGauges.size.coerceAtLeast(1)
                val ringSize = (tileWidth - 8.dp).coerceIn(60.dp, 76.dp)
                ProvideHorizontalReorderState { reorderState ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalReorderContainer(reorderState)
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        displayedGauges.forEachIndexed { index, gauge ->
                            key(gauge.name) {
                                val isVisible = gauge in config.visibleGauges
                                val onGaugeClick: () -> Unit = remember(
                                    isEditMode,
                                    gauge,
                                    onToggleGauge,
                                    onNavigateToHardware,
                                    onNavigateToBatteryStorage
                                ) {
                                    if (isEditMode) {
                                        { onToggleGauge(gauge) }
                                    } else {
                                        when (gauge) {
                                            OverviewGaugeId.RAM, OverviewGaugeId.CPU -> onNavigateToHardware
                                            OverviewGaugeId.STORAGE, OverviewGaugeId.BATTERY -> onNavigateToBatteryStorage
                                        }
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
                                        renderTile(gauge, ringSize, onGaugeClick)
                                        if (isEditMode) {
                                            Icon(
                                                imageVector = if (isVisible) Icons.Filled.CheckCircle else AppIcons.Filled.AddCircleOutline,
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
    onNavigateToAtlas: () -> Unit,
    atlasConfigured: Boolean,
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
                icon = AppIcons.Outlined.AdminPanelSettings,
                onClick = onNavigateToAccess,
                modifier = Modifier
                    .weight(1f)
                    .testTag("overview_root_card")
            )
            QuickStatusCard(
                title = "Shizuku",
                statusText = shizukuSummary,
                tone = shizukuTone,
                icon = AppIcons.Outlined.Terminal,
                onClick = onNavigateToAccess,
                modifier = Modifier
                    .weight(1f)
                    .testTag("overview_shizuku_card")
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        DiagnosticActionCard(
            title = stringResource(R.string.screen_atlas_ai),
            subtitle = stringResource(R.string.atlas_overview_desc),
            icon = AppIcons.Outlined.AutoAwesome,
            onClick = onNavigateToAtlas,
            testTag = "overview_atlas_ai_card",
            trailing = {
                StatusPill(
                    text = if (atlasConfigured) {
                        stringResource(R.string.atlas_status_ready)
                    } else {
                        stringResource(R.string.atlas_status_setup)
                    },
                    tone = if (atlasConfigured) StatusTone.POSITIVE else StatusTone.INFO,
                    icon = null
                )
            }
        )
        Spacer(modifier = Modifier.height(12.dp))
        val appsTitle = stringResource(R.string.screen_apps_analyzer)
        DiagnosticActionCard(
            title = appsTitle,
            subtitle = "Inspect APK certificates, permissions, extract & decompile APKs",
            icon = AppIcons.Outlined.Apps,
            onClick = onNavigateToApps,
            testTag = "overview_apps_analyzer_card",
            trailing = {
                Icon(
                    imageVector = AppIcons.Rounded.ChevronRight,
                    contentDescription = appsTitle,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        )
        Spacer(modifier = Modifier.height(12.dp))
        val speedTestTitle = stringResource(R.string.screen_speed_test)
        DiagnosticActionCard(
            title = speedTestTitle,
            subtitle = "Measure live download, upload, ping & jitter throughput",
            icon = AppIcons.Outlined.Speed,
            onClick = onNavigateToSpeedTest,
            testTag = "overview_speed_test_card",
            trailing = {
                Icon(
                    imageVector = AppIcons.Rounded.ChevronRight,
                    contentDescription = speedTestTitle,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        )
        Spacer(modifier = Modifier.height(12.dp))
        val exportTitle = stringResource(R.string.export_report_title)
        DiagnosticActionCard(
            title = exportTitle,
            subtitle = if (isExportingReport) {
                stringResource(R.string.export_report_preparing)
            } else {
                stringResource(R.string.export_report_desc)
            },
            icon = AppIcons.Outlined.PictureAsPdf,
            onClick = onExportReportPdf,
            enabled = !isExportingReport,
            testTag = "overview_export_pdf_card",
            trailing = {
                if (isExportingReport) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(
                        imageVector = AppIcons.Rounded.ChevronRight,
                        contentDescription = exportTitle,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        )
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
                "${FormatUtils.formatBytesBinary(overview.usedRamBytes)} / ${FormatUtils.formatBytesBinary(overview.totalRamBytes)} (${overview.ramUsagePercent}% used)",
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
            icon = AppIcons.Outlined.Memory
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
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subLabel,
                    style = MonoCaptionStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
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
    detailLabel: String,
    accentColor: androidx.compose.ui.graphics.Color,
    gaugeSize: Dp = 70.dp,
    strokeWidth: Dp = 7.dp,
    onClick: () -> Unit,
    testTag: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .padding(horizontal = 2.dp, vertical = 4.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CircularMetricGauge(
            progress = progress,
            centerLabel = centerLabel,
            centerSubLabel = null,
            accentColor = accentColor,
            size = gaugeSize,
            strokeWidth = strokeWidth
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = detailLabel,
            style = MonoCaptionStyle.copy(
                fontSize = 11.sp,
                lineHeight = 14.sp
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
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
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick),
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
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            StatusPill(text = statusText, tone = tone)
        }
    }
}
