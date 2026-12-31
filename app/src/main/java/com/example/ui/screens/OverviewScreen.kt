package com.example.ui.screens

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.graphics.shapes.RoundedPolygon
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
import com.example.ui.components.BonnetMaterialShapes
import com.example.ui.components.CircularMetricGauge
import com.example.ui.components.DiagnosticCard
import com.example.ui.components.DraggableHorizontalItemBox
import com.example.ui.components.DraggableVerticalCardSlot
import com.example.ui.components.ExpressiveHeroBloomBackdrop
import com.example.ui.components.ExpressiveMorphSurface
import com.example.ui.components.ExpressiveSectionLabel
import com.example.ui.components.ExpressiveSpecGroup
import com.example.ui.components.LocalCopyMode
import com.example.ui.components.MaterialShapeBadge
import com.example.ui.components.MorphingMaterialShapeBadge
import com.example.ui.components.ProvideHorizontalReorderState
import com.example.ui.components.ProvideVerticalReorderState
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.amoledCardBorder
import com.example.ui.components.horizontalReorderContainer
import com.example.ui.components.verticalReorderContainer
import com.example.ui.theme.AppIcons
import com.example.ui.theme.ExpressiveCornerTokens
import com.example.ui.theme.LocalIsAmoledTheme
import com.example.ui.theme.MonoCaptionStyle
import com.example.ui.theme.rememberReducedMotionEnabled
import com.example.util.FormatUtils
import java.util.Locale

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
            contentPadding = PaddingValues(start = 16.dp, top = 10.dp, end = 16.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            itemsIndexed(
                items = displayedSections,
                key = { _, section -> section.name },
                contentType = { _, section -> section.name }
            ) { _, section ->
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

            item(key = "bottom_spacer", contentType = "spacer") { Spacer(modifier = Modifier.height(10.dp)) }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun OverviewHeroCard(overview: OverviewInfo) {
    val scheme = MaterialTheme.colorScheme
    val isAmoled = LocalIsAmoledTheme.current
    val reducedMotion = rememberReducedMotionEnabled()
    val heroInteraction = remember { MutableInteractionSource() }
    val heroPressed by heroInteraction.collectIsPressedAsState()

    val heroCorner by animateDpAsState(
        targetValue = if (heroPressed) 22.dp else ExpressiveCornerTokens.Hero,
        animationSpec = if (reducedMotion) snap() else MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "hero_corner_morph"
    )
    val heroScale by animateFloatAsState(
        targetValue = if (heroPressed && !reducedMotion) 0.985f else 1f,
        animationSpec = if (reducedMotion) snap() else MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "hero_press_scale"
    )

    val heroContainer = if (isAmoled) scheme.surfaceContainerLow else scheme.primaryContainer
    val heroOnContainer = if (isAmoled) scheme.onSurface else scheme.onPrimaryContainer

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = heroScale
                scaleY = heroScale
            }
            .clip(RoundedCornerShape(heroCorner))
            .clickable(
                interactionSource = heroInteraction,
                indication = null,
                onClick = {}
            )
            .testTag("overview_hero_card"),
        shape = RoundedCornerShape(heroCorner),
        colors = CardDefaults.cardColors(containerColor = heroContainer),
        border = if (isAmoled) {
            BorderStroke(0.75.dp, scheme.outlineVariant.copy(alpha = 0.72f))
        } else {
            null
        },
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            ExpressiveHeroBloomBackdrop(
                primaryBloomColor = scheme.primary,
                secondaryBloomColor = scheme.tertiary,
                dotColor = heroOnContainer.copy(alpha = if (isAmoled) 0.10f else 0.12f),
                modifier = Modifier.matchParentSize()
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 22.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 14.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = heroOnContainer.copy(alpha = if (isAmoled) 0.12f else 0.10f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(scheme.primary)
                                )
                                Text(
                                    text = overview.manufacturer.uppercase(Locale.US),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.15.sp
                                    ),
                                    color = heroOnContainer
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = overview.model,
                            style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = heroOnContainer,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${overview.deviceName} · ${overview.marketCodename}",
                            style = MonoCaptionStyle,
                            color = heroOnContainer.copy(alpha = 0.78f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Official MaterialShapes halo + press-morphing device mark
                    Box(contentAlignment = Alignment.Center) {
                        MaterialShapeBadge(
                            polygon = BonnetMaterialShapes.Sunny,
                            containerColor = scheme.primary.copy(alpha = if (isAmoled) 0.18f else 0.16f),
                            size = 78.dp,
                            rotationDegrees = if (heroPressed) 24f else 8f
                        ) {}
                        MorphingMaterialShapeBadge(
                            startPolygon = BonnetMaterialShapes.Cookie9,
                            endPolygon = BonnetMaterialShapes.SoftBurst,
                            morphed = heroPressed,
                            containerColor = scheme.primary,
                            size = 58.dp,
                            rotationDegrees = 10f
                        ) {
                            Icon(
                                imageVector = AppIcons.Outlined.PhoneAndroid,
                                contentDescription = "Device identity badge",
                                tint = scheme.onPrimary,
                                modifier = Modifier.size(27.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HeroTagChip(
                        icon = AppIcons.Outlined.Android,
                        label = "Android ${overview.androidVersion}",
                        subLabel = "API ${overview.apiLevel}",
                        badgePolygon = BonnetMaterialShapes.Cookie4,
                        badgeContainer = scheme.secondaryContainer,
                        badgeTint = scheme.onSecondaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                    HeroTagChip(
                        icon = AppIcons.Outlined.Security,
                        label = "Security Patch",
                        subLabel = overview.securityPatchLevel,
                        badgePolygon = BonnetMaterialShapes.Clover4,
                        badgeContainer = scheme.tertiaryContainer,
                        badgeTint = scheme.onTertiaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                }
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
    val scheme = MaterialTheme.colorScheme
    val isAmoled = LocalIsAmoledTheme.current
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
                "Drag to reorder · tap to toggle"
            } else {
                FormatUtils.formatTimestamp(lastUpdatedMillis)
            },
            trailing = if (!isEditMode) {
                {
                    Surface(
                        shape = CircleShape,
                        color = scheme.primaryContainer.copy(alpha = if (isAmoled) 0.55f else 0.72f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(scheme.primary)
                            )
                            Text(
                                text = "LIVE",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.85.sp
                                ),
                                color = scheme.onPrimaryContainer
                            )
                        }
                    }
                }
            } else {
                null
            }
        )
        Spacer(modifier = Modifier.height(14.dp))
        val fontScale = LocalDensity.current.fontScale
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val useTwoColumnGrid = !isEditMode && displayedGauges.size > 2 &&
                (maxWidth < 270.dp || fontScale >= 1.35f)

            val renderTile: @Composable (OverviewGaugeId, Dp, () -> Unit) -> Unit =
                { gauge, ringSize, onGaugeClick ->
                    val ringStroke = if (ringSize < 68.dp) 6.5.dp else 8.5.dp
                    when (gauge) {
                        OverviewGaugeId.RAM -> GaugeTile(
                            title = "RAM",
                            progress = overview.ramUsagePercent / 100f,
                            centerLabel = "${overview.ramUsagePercent}%",
                            detailLabel = "${FormatUtils.formatBytesBinary(overview.usedRamBytes)} / ${FormatUtils.formatBytesBinary(overview.totalRamBytes)}",
                            accentColor = scheme.primary,
                            tileContainer = if (isAmoled) scheme.surfaceContainer else scheme.primaryContainer.copy(alpha = 0.36f),
                            badgeStart = BonnetMaterialShapes.Cookie7,
                            badgeEnd = BonnetMaterialShapes.SoftBurst,
                            badgeColor = scheme.primaryContainer,
                            badgeTint = scheme.onPrimaryContainer,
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
                            accentColor = scheme.secondary,
                            tileContainer = if (isAmoled) scheme.surfaceContainer else scheme.secondaryContainer.copy(alpha = 0.40f),
                            badgeStart = BonnetMaterialShapes.Clover4,
                            badgeEnd = BonnetMaterialShapes.Cookie4,
                            badgeColor = scheme.secondaryContainer,
                            badgeTint = scheme.onSecondaryContainer,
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
                                accentColor = scheme.tertiary,
                                tileContainer = if (isAmoled) scheme.surfaceContainer else scheme.tertiaryContainer.copy(alpha = 0.40f),
                                badgeStart = BonnetMaterialShapes.Sunny,
                                badgeEnd = BonnetMaterialShapes.VerySunny,
                                badgeColor = scheme.tertiaryContainer,
                                badgeTint = scheme.onTertiaryContainer,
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
                                accentColor = scheme.primary,
                                tileContainer = if (isAmoled) scheme.surfaceContainer else scheme.surfaceContainerHigh,
                                badgeStart = BonnetMaterialShapes.Pill,
                                badgeEnd = BonnetMaterialShapes.Diamond,
                                badgeColor = scheme.primaryContainer,
                                badgeTint = scheme.onPrimaryContainer,
                                gaugeSize = ringSize,
                                strokeWidth = ringStroke,
                                onClick = onGaugeClick,
                                testTag = "overview_cpu_gauge"
                            )
                        }
                    }
                }

            if (useTwoColumnGrid) {
                val ringSize = ((maxWidth / 2f) - 24.dp).coerceIn(66.dp, 82.dp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    displayedGauges.chunked(2).forEach { rowGauges ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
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
                val tileWidth = (maxWidth - 18.dp) / displayedGauges.size.coerceAtLeast(1)
                val ringSize = (tileWidth - 14.dp).coerceIn(58.dp, 76.dp)
                ProvideHorizontalReorderState { reorderState ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalReorderContainer(reorderState)
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                                    spacingDp = 8.dp,
                                    wobbleDegrees = 1.2f,
                                    cornerRadius = 22.dp,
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
                                                tint = if (isVisible) scheme.primary else scheme.onSurfaceVariant,
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(6.dp)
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
    val scheme = MaterialTheme.colorScheme
    val isAmoled = LocalIsAmoledTheme.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ExpressiveSectionLabel(text = "System Access")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuickStatusCard(
                title = "Root",
                statusText = if (rootSummary == "Root Not Detected") "Not Detected" else rootSummary,
                tone = rootTone,
                icon = AppIcons.Outlined.AdminPanelSettings,
                startPolygon = BonnetMaterialShapes.Arch,
                endPolygon = BonnetMaterialShapes.Cookie4,
                badgeContainerColor = scheme.primaryContainer.copy(alpha = if (isAmoled) 0.85f else 0.92f),
                badgeIconTint = scheme.onPrimaryContainer,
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
                startPolygon = BonnetMaterialShapes.Sunny,
                endPolygon = BonnetMaterialShapes.SoftBurst,
                badgeContainerColor = scheme.tertiaryContainer.copy(alpha = if (isAmoled) 0.85f else 0.92f),
                badgeIconTint = scheme.onTertiaryContainer,
                onClick = onNavigateToAccess,
                modifier = Modifier
                    .weight(1f)
                    .testTag("overview_shizuku_card")
            )
        }

        Spacer(modifier = Modifier.height(2.dp))
        ExpressiveSectionLabel(text = "Tools")

        // 2x2 Material 3 Expressive Color-Triad Bento Grid with press shape morphing
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ExpressiveBentoToolTile(
                title = stringResource(R.string.screen_atlas_ai),
                badgeText = if (atlasConfigured) {
                    stringResource(R.string.atlas_status_ready)
                } else {
                    stringResource(R.string.atlas_status_setup)
                },
                icon = AppIcons.Outlined.AutoAwesome,
                cardContainer = if (isAmoled) scheme.surfaceContainerLow else scheme.primaryContainer.copy(alpha = 0.45f),
                accentContainer = scheme.primaryContainer,
                accentContent = scheme.onPrimaryContainer,
                startPolygon = BonnetMaterialShapes.Cookie9,
                endPolygon = BonnetMaterialShapes.SoftBurst,
                onClick = onNavigateToAtlas,
                testTag = "overview_atlas_ai_card",
                modifier = Modifier.weight(1f)
            )
            ExpressiveBentoToolTile(
                title = "App Analyzer",
                badgeText = "APK & Perms",
                icon = AppIcons.Outlined.Apps,
                cardContainer = if (isAmoled) scheme.surfaceContainerLow else scheme.secondaryContainer.copy(alpha = 0.48f),
                accentContainer = scheme.secondaryContainer,
                accentContent = scheme.onSecondaryContainer,
                startPolygon = BonnetMaterialShapes.Clover4,
                endPolygon = BonnetMaterialShapes.Cookie4,
                onClick = onNavigateToApps,
                testTag = "overview_apps_analyzer_card",
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ExpressiveBentoToolTile(
                title = "Speed Test",
                badgeText = "Live Mbps",
                icon = AppIcons.Outlined.Speed,
                cardContainer = if (isAmoled) scheme.surfaceContainerLow else scheme.tertiaryContainer.copy(alpha = 0.46f),
                accentContainer = scheme.tertiaryContainer,
                accentContent = scheme.onTertiaryContainer,
                startPolygon = BonnetMaterialShapes.VerySunny,
                endPolygon = BonnetMaterialShapes.Sunny,
                onClick = onNavigateToSpeedTest,
                testTag = "overview_speed_test_card",
                modifier = Modifier.weight(1f)
            )
            ExpressiveBentoToolTile(
                title = "Export PDF",
                badgeText = if (isExportingReport) "Preparing…" else "IP Masked",
                icon = AppIcons.Outlined.PictureAsPdf,
                cardContainer = scheme.surfaceContainerLow,
                accentContainer = scheme.surfaceContainerHighest,
                accentContent = scheme.onSurface,
                startPolygon = BonnetMaterialShapes.Pill,
                endPolygon = BonnetMaterialShapes.Diamond,
                isBusy = isExportingReport,
                enabled = !isExportingReport,
                onClick = onExportReportPdf,
                testTag = "overview_export_pdf_card",
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun ExpressiveBentoToolTile(
    title: String,
    badgeText: String,
    icon: ImageVector,
    cardContainer: Color,
    accentContainer: Color,
    accentContent: Color,
    startPolygon: RoundedPolygon,
    endPolygon: RoundedPolygon,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    isBusy: Boolean = false,
    enabled: Boolean = true
) {
    ExpressiveMorphSurface(
        onClick = onClick,
        color = cardContainer,
        enabled = enabled,
        restCorner = ExpressiveCornerTokens.Card,
        pressedCorner = ExpressiveCornerTokens.TilePressed,
        modifier = modifier.testTag(testTag)
    ) { isPressed ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MorphingMaterialShapeBadge(
                    startPolygon = startPolygon,
                    endPolygon = endPolygon,
                    morphed = isPressed || isBusy,
                    containerColor = accentContainer,
                    size = 46.dp
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = accentContent
                        )
                    } else {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = accentContent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.62f),
                    modifier = Modifier.size(28.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = AppIcons.Rounded.ChevronRight,
                            contentDescription = title,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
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
        val displayNote = buildList {
            if (overview.isResolutionOverridden && !overview.nativeScreenResolution.isNullOrBlank()) {
                add("Original res: ${overview.nativeScreenResolution}")
            }
            if (overview.isDensityOverridden && overview.nativeDensityDpi != null && overview.densityDpi > 0) {
                add("DPI: ${overview.densityDpi} override (orig ${overview.nativeDensityDpi})")
            }
        }.takeIf { it.isNotEmpty() }?.joinToString(" · ")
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
                label = "Screen Resolution",
                value = displaySummary,
                isMonospace = true,
                note = displayNote
            ),
            SpecRow("Root Status", overview.rootSummary, tone = overview.rootTone),
            SpecRow("Shizuku Status", overview.shizukuSummary, tone = overview.shizukuTone)
        ).distinctBy { it.label }
    }
    val copyMode = LocalCopyMode.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("overview_summary_card"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ExpressiveSectionLabel(
            text = "Device Summary",
            trailing = {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Text(
                        text = when (copyMode) {
                            CopyMode.ALL -> "Tap to copy"
                            CopyMode.IMPORTANT -> "Key specs"
                            CopyMode.NONE -> "Read-only"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
            }
        )
        ExpressiveSpecGroup(
            rows = rows,
            onCopy = onCopy,
            tileColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun HeroTagChip(
    icon: ImageVector,
    label: String,
    subLabel: String,
    badgePolygon: RoundedPolygon,
    badgeContainer: Color,
    badgeTint: Color,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val isAmoled = LocalIsAmoledTheme.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(ExpressiveCornerTokens.Chip),
        color = if (isAmoled) {
            scheme.surfaceContainerHigh
        } else {
            scheme.surfaceContainerLowest.copy(alpha = 0.78f)
        },
        border = if (isAmoled) {
            BorderStroke(0.5.dp, scheme.outlineVariant.copy(alpha = 0.5f))
        } else {
            null
        }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MaterialShapeBadge(
                polygon = badgePolygon,
                containerColor = badgeContainer,
                size = 30.dp
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = badgeTint,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subLabel,
                    style = MonoCaptionStyle,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun GaugeTile(
    title: String,
    progress: Float,
    centerLabel: String,
    detailLabel: String,
    accentColor: Color,
    tileContainer: Color,
    badgeStart: RoundedPolygon,
    badgeEnd: RoundedPolygon,
    badgeColor: Color,
    badgeTint: Color,
    gaugeSize: Dp = 70.dp,
    strokeWidth: Dp = 8.dp,
    onClick: () -> Unit,
    testTag: String
) {
    val reducedMotion = rememberReducedMotionEnabled()
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val corner by animateDpAsState(
        targetValue = if (isPressed) 14.dp else 22.dp,
        animationSpec = if (reducedMotion) snap() else MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "gauge_corner_morph"
    )
    val scale by animateFloatAsState(
        targetValue = if (isPressed && !reducedMotion) 0.96f else 1f,
        animationSpec = if (reducedMotion) snap() else MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "gauge_press_scale"
    )
    val shape = RoundedCornerShape(corner)

    Surface(
        shape = shape,
        color = tileContainer,
        border = amoledCardBorder(0.55f),
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .minimumInteractiveComponentSize()
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(),
                onClick = onClick
            )
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(contentAlignment = Alignment.Center) {
                CircularMetricGauge(
                    progress = progress,
                    centerLabel = centerLabel,
                    centerSubLabel = null,
                    accentColor = accentColor,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.65f),
                    size = gaugeSize,
                    strokeWidth = strokeWidth
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                MorphingMaterialShapeBadge(
                    startPolygon = badgeStart,
                    endPolygon = badgeEnd,
                    morphed = isPressed,
                    containerColor = badgeColor,
                    size = 10.dp
                ) {}
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = detailLabel,
                style = MonoCaptionStyle.copy(
                    fontSize = 10.5.sp,
                    lineHeight = 13.5.sp
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun QuickStatusCard(
    title: String,
    statusText: String,
    tone: StatusTone,
    icon: ImageVector,
    startPolygon: RoundedPolygon,
    endPolygon: RoundedPolygon,
    badgeContainerColor: Color,
    badgeIconTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    ExpressiveMorphSurface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        restCorner = ExpressiveCornerTokens.Tile,
        pressedCorner = ExpressiveCornerTokens.TilePressed,
        modifier = modifier
    ) { isPressed ->
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MorphingMaterialShapeBadge(
                    startPolygon = startPolygon,
                    endPolygon = endPolygon,
                    morphed = isPressed,
                    containerColor = badgeContainerColor,
                    size = 40.dp
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = badgeIconTint,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            StatusPill(text = statusText, tone = tone)
        }
    }
}
