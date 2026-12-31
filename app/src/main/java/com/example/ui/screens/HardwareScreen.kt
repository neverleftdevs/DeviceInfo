package com.example.ui.screens

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.CopyMode
import com.example.model.CpuInfo
import com.example.model.DisplayInfo
import com.example.model.GpuInfo
import com.example.model.HardwareInfo
import com.example.model.OverviewCustomizationConfig
import com.example.model.RamInfo
import com.example.model.SpecRow
import com.example.model.StatusTone
import com.example.ui.components.BonnetMaterialShapes
import com.example.ui.components.CircularMetricGauge
import com.example.ui.components.DiagnosticCard
import com.example.ui.components.DraggableHorizontalItemBox
import com.example.ui.components.DraggableVerticalCardSlot
import com.example.ui.components.ExpressiveHeroBloomBackdrop
import com.example.ui.components.ExpressiveLinearMeter
import com.example.ui.components.ExpressiveSectionLabel
import com.example.ui.components.ExpressiveSpecGroup
import com.example.ui.components.LocalCopyMode
import com.example.ui.components.MaterialShapeBadge
import com.example.ui.components.NoticeBanner
import com.example.ui.components.ProvideHorizontalReorderState
import com.example.ui.components.ProvideVerticalReorderState
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.amoledCardBorder
import com.example.ui.components.horizontalReorderContainer
import com.example.ui.components.verticalReorderContainer
import com.example.ui.theme.AppIcons
import com.example.ui.theme.LocalIsAmoledTheme
import com.example.ui.theme.MonoCaptionStyle
import com.example.ui.theme.rememberReducedMotionEnabled
import com.example.util.FormatUtils
import com.example.util.SensorNameFormatter
import java.util.Locale

private val HardwareFilterBarShape = CircleShape
private val HardwareFilterPillShape = CircleShape
private val CoreClockPodShape = RoundedCornerShape(16.dp)

private enum class HardwareFilter(val label: String) {
    ALL("All"),
    CPU("CPU"),
    GPU("GPU"),
    RAM("RAM"),
    DISPLAY("Display"),
    SENSORS("Sensors")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HardwareScreen(
    hardware: HardwareInfo,
    onCopy: (String, String) -> Unit,
    isEditMode: Boolean = false,
    onEnterEditMode: () -> Unit = {},
    hardwareTabOrder: List<String> = OverviewCustomizationConfig.DEFAULT_HARDWARE_TAB_ORDER,
    onReorderHardwareTab: (from: Int, to: Int) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    var selectedFilter by rememberSaveable { mutableStateOf(HardwareFilter.ALL) }
    var sensorQuery by rememberSaveable { mutableStateOf("") }

    val orderedFilters = remember(hardwareTabOrder) {
        val byName = HardwareFilter.entries.associateBy { it.name }
        val merged = hardwareTabOrder.mapNotNull { byName[it] }.toMutableList()
        for (entry in HardwareFilter.entries) {
            if (entry !in merged) merged.add(entry)
        }
        merged
    }

    val sectionFilters = remember(orderedFilters, selectedFilter) {
        val sections = orderedFilters.filter { it != HardwareFilter.ALL }
        if (selectedFilter == HardwareFilter.ALL) sections else sections.filter { it == selectedFilter }
    }

    val onMoveSectionCard: (Int, Int) -> Unit = remember(sectionFilters, orderedFilters, onReorderHardwareTab) {
        { fromCardIndex, toCardIndex ->
            val fromSection = sectionFilters.getOrNull(fromCardIndex)
            val toSection = sectionFilters.getOrNull(toCardIndex)
            if (fromSection != null && toSection != null && fromSection != toSection) {
                val realFrom = orderedFilters.indexOf(fromSection)
                val realTo = orderedFilters.indexOf(toSection)
                if (realFrom >= 0 && realTo >= 0) {
                    onReorderHardwareTab(realFrom, realTo)
                }
            }
        }
    }

    val deduplicatedSensors = remember(hardware.sensors) {
        SensorNameFormatter.deduplicate(hardware.sensors)
    }
    val showSensorPowerChip = remember(deduplicatedSensors) {
        deduplicatedSensors.any { it.powerMa > 0f }
    }

    val filteredSensors = remember(deduplicatedSensors, sensorQuery) {
        if (sensorQuery.isBlank()) deduplicatedSensors
        else deduplicatedSensors.filter {
            it.displayName.contains(sensorQuery, ignoreCase = true) ||
                it.typeName.contains(sensorQuery, ignoreCase = true) ||
                it.rawName.contains(sensorQuery, ignoreCase = true) ||
                (it.stringType?.contains(sensorQuery, ignoreCase = true) == true) ||
                it.vendor.contains(sensorQuery, ignoreCase = true)
        }
    }

    val listState = rememberLazyListState()
    ProvideVerticalReorderState(listState = listState) { verticalReorderState ->
        LazyColumn(
            state = listState,
            userScrollEnabled = !verticalReorderState.isDragging,
            modifier = modifier
                .fillMaxSize()
                .verticalReorderContainer(verticalReorderState)
                .testTag("hardware_screen_list"),
            contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "filter_bar", contentType = "filter_bar") {
                val filterScrollState = rememberScrollState()
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val trackMaxWidth = maxWidth
                    ProvideHorizontalReorderState { reorderState ->
                        Surface(
                            shape = HardwareFilterBarShape,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = amoledCardBorder(0.6f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clipToBounds()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(
                                        state = filterScrollState,
                                        enabled = !reorderState.isDragging
                                    )
                                    .widthIn(min = trackMaxWidth)
                                    .horizontalReorderContainer(reorderState)
                                .padding(horizontal = 4.dp, vertical = 3.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                            val selectedBg = MaterialTheme.colorScheme.primaryContainer
                            val selectedFg = MaterialTheme.colorScheme.onPrimaryContainer
                            val unselectedFg = MaterialTheme.colorScheme.onSurfaceVariant
                            orderedFilters.forEachIndexed { index, filter ->
                                key(filter.name) {
                                    val isSelected = selectedFilter == filter
                                    DraggableHorizontalItemBox(
                                        itemKey = "hw_tab_${filter.name}",
                                        index = index,
                                        itemCount = orderedFilters.size,
                                        isEditMode = isEditMode,
                                        onEnterEditMode = onEnterEditMode,
                                        onMove = onReorderHardwareTab,
                                        spacingDp = 4.dp,
                                        wobbleDegrees = 1.2f,
                                        cornerRadius = 24.dp
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .heightIn(min = 48.dp)
                                                .clip(HardwareFilterPillShape)
                                                .clickable(role = Role.Tab) { selectedFilter = filter }
                                                .semantics {
                                                    selected = isSelected
                                                    role = Role.Tab
                                                }
                                                .testTag("hardware_filter_${filter.name.lowercase()}"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            val reducedMotion = rememberReducedMotionEnabled()
                                            @OptIn(ExperimentalMaterial3ExpressiveApi::class)
                                            val pillCorner by animateDpAsState(
                                                targetValue = if (isSelected) 22.dp else 10.dp,
                                                animationSpec = if (reducedMotion) snap() else MaterialTheme.motionScheme.fastSpatialSpec(),
                                                label = "hw_filter_corner"
                                            )
                                            val pillShape = RoundedCornerShape(pillCorner)
                                            Surface(
                                                shape = pillShape,
                                                color = if (isSelected) selectedBg else Color.Transparent
                                            ) {
                                                Text(
                                                    text = filter.label,
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                                    ),
                                                    color = if (isSelected) selectedFg else unselectedFg,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp)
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

        sectionFilters.forEachIndexed { sectionIndex, section ->
            when (section) {
                HardwareFilter.CPU -> item(key = "cpu_card", contentType = "cpu_card") {
                    DraggableVerticalCardSlot(
                        itemKey = "hw_cpu",
                        label = "CPU",
                        index = sectionIndex,
                        itemCount = sectionFilters.size,
                        isEditMode = isEditMode,
                        onEnterEditMode = onEnterEditMode,
                        onMove = onMoveSectionCard,
                        spacingDp = 16.dp
                    ) {
                        CpuSectionCard(
                            cpu = hardware.cpu,
                            onCopy = onCopy
                        )
                    }
                }
                HardwareFilter.GPU -> item(key = "gpu_card", contentType = "gpu_card") {
                    DraggableVerticalCardSlot(
                        itemKey = "hw_gpu",
                        label = "GPU",
                        index = sectionIndex,
                        itemCount = sectionFilters.size,
                        isEditMode = isEditMode,
                        onEnterEditMode = onEnterEditMode,
                        onMove = onMoveSectionCard,
                        spacingDp = 16.dp
                    ) {
                        GpuSectionCard(
                            gpu = hardware.gpu,
                            onCopy = onCopy
                        )
                    }
                }
                HardwareFilter.RAM -> item(key = "ram_card", contentType = "ram_card") {
                    DraggableVerticalCardSlot(
                        itemKey = "hw_ram",
                        label = "RAM",
                        index = sectionIndex,
                        itemCount = sectionFilters.size,
                        isEditMode = isEditMode,
                        onEnterEditMode = onEnterEditMode,
                        onMove = onMoveSectionCard,
                        spacingDp = 16.dp
                    ) {
                        RamSectionCard(
                            ram = hardware.ram,
                            onCopy = onCopy
                        )
                    }
                }
                HardwareFilter.DISPLAY -> item(key = "display_card", contentType = "display_card") {
                    DraggableVerticalCardSlot(
                        itemKey = "hw_display",
                        label = "Display",
                        index = sectionIndex,
                        itemCount = sectionFilters.size,
                        isEditMode = isEditMode,
                        onEnterEditMode = onEnterEditMode,
                        onMove = onMoveSectionCard,
                        spacingDp = 16.dp
                    ) {
                        DisplaySectionCard(
                            display = hardware.display,
                            onCopy = onCopy
                        )
                    }
                }
                HardwareFilter.SENSORS -> {
                    item(key = "sensors_header", contentType = "sensors_header") {
                        DraggableVerticalCardSlot(
                            itemKey = "hw_sensors",
                            label = "Sensors",
                            index = sectionIndex,
                            itemCount = sectionFilters.size,
                            isEditMode = isEditMode,
                            onEnterEditMode = onEnterEditMode,
                            onMove = onMoveSectionCard,
                            spacingDp = 16.dp
                        ) {
                            SensorsHeaderCard(
                                totalCount = deduplicatedSensors.size,
                                filteredCount = filteredSensors.size,
                                sensorQuery = sensorQuery,
                                onSensorQueryChange = { sensorQuery = it }
                            )
                        }
                    }

                    if (filteredSensors.isNotEmpty()) {
                        itemsIndexed(
                            items = filteredSensors,
                            key = { index, sensor ->
                                "sensor_${sensor.rawType}_${sensor.rawName}_${sensor.isWakeUp}_$index"
                            },
                            contentType = { _, _ -> "sensor_entry" }
                        ) { index, sensor ->
                            val stableKey = "${sensor.rawType}_${sensor.rawName}_${sensor.isWakeUp}_$index"
                            SensorEntryCard(
                                sensor = sensor,
                                onCopy = onCopy,
                                showPowerChip = showSensorPowerChip,
                                itemKey = stableKey
                            )
                        }
                    }
                }
                HardwareFilter.ALL -> Unit
            }
        }

        item(key = "bottom_spacer", contentType = "spacer") {
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CpuSectionCard(
    cpu: CpuInfo,
    onCopy: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val isAmoled = LocalIsAmoledTheme.current
    val peakFreqKHz = remember(cpu.coreFrequencies) {
        cpu.coreFrequencies.mapNotNull { it.currentKHz }.maxOrNull()
    }
    val maxCapKHz = remember(cpu.coreFrequencies) {
        cpu.coreFrequencies.mapNotNull { it.maxKHz }.maxOrNull()
    }
    DiagnosticCard(modifier = modifier.testTag("hardware_cpu_card")) {
        SectionHeader(
            title = "CPU",
            subtitle = cpu.processorModel,
            icon = AppIcons.Outlined.DeveloperBoard,
            iconShape = BonnetMaterialShapes.Cookie9.toShape(),
            iconContainerColor = scheme.primaryContainer,
            iconTint = scheme.onPrimaryContainer,
            trailing = {
                StatusPill(text = "${cpu.coreCount} Cores", tone = StatusTone.INFO)
            }
        )
        Spacer(modifier = Modifier.height(12.dp))
        // Emphasized live CPU KPI banner
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = if (isAmoled) scheme.surfaceContainer else scheme.primaryContainer.copy(alpha = 0.42f),
            border = amoledCardBorder(0.55f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (peakFreqKHz != null) FormatUtils.formatFrequencyKHz(peakFreqKHz) else "${cpu.coreCount} Cores",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = scheme.onSurface
                    )
                    Text(
                        text = buildString {
                            append(if (peakFreqKHz != null) "Peak live clock" else cpu.architecture)
                            if (maxCapKHz != null) append(" · max ${FormatUtils.formatFrequencyKHz(maxCapKHz)}")
                        },
                        style = MonoCaptionStyle,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                MaterialShapeBadge(
                    polygon = BonnetMaterialShapes.SoftBurst,
                    containerColor = scheme.primary,
                    size = 40.dp
                ) {
                    Text(
                        text = "${cpu.coreCount}C",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = scheme.onPrimary
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))

        val rows = remember(cpu) {
            buildList {
                add(SpecRow("Processor Model", cpu.processorModel))
                cpu.socManufacturer?.let { add(SpecRow("SoC Manufacturer", it)) }
                cpu.socModel?.let { add(SpecRow("SoC Model", it, isMonospace = true)) }
                add(SpecRow("Architecture", cpu.architecture, isMonospace = true))
                add(
                    SpecRow(
                        "Supported CPU ABIs",
                        cpu.supportedAbis.joinToString(", ").ifBlank { "Unavailable" },
                        isMonospace = true
                    )
                )
                add(SpecRow("CPU Cores", cpu.coreCount.toString(), isMonospace = true))
                add(SpecRow("Hardware", cpu.hardware, isMonospace = true))
                cpu.governor?.let { add(SpecRow("Scaling Governor", it, isMonospace = true)) }
            }
        }
        ExpressiveSpecGroup(rows = rows, onCopy = onCopy)

        Spacer(modifier = Modifier.height(14.dp))
        ExpressiveSectionLabel(text = "Core Clock Frequencies")
        Spacer(modifier = Modifier.height(8.dp))

        if (cpu.frequencyAccessRestricted) {
            NoticeBanner(
                text = "Per-core CPU frequency nodes under /sys/devices/system/cpu/ are restricted by Android SELinux policy on this build.",
                tone = StatusTone.NEUTRAL,
                icon = Icons.Outlined.Info
            )
        } else {
            Surface(
                shape = CoreClockPodShape,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = amoledCardBorder(0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    cpu.coreFrequencies.forEach { core ->
                        key(core.coreIndex) {
                            val (progress, freqSummary) = remember(core.currentKHz, core.minKHz, core.maxKHz) {
                                val maxKHz = core.maxKHz ?: 0L
                                val curKHz = core.currentKHz ?: 0L
                                val p = if (maxKHz > 0L && curKHz > 0L) {
                                    (curKHz.toFloat() / maxKHz.toFloat()).coerceIn(0.08f, 1f)
                                } else 0f
                                val label = buildString {
                                    append(FormatUtils.formatFrequencyKHz(core.currentKHz))
                                    if (core.minKHz != null && core.maxKHz != null) {
                                        append("  (${FormatUtils.formatFrequencyKHz(core.minKHz)}–${FormatUtils.formatFrequencyKHz(core.maxKHz)})")
                                    }
                                }
                                p to label
                            }

                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Core ${core.coreIndex}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = freqSummary,
                                        style = MonoCaptionStyle,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.End,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(start = 8.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(5.dp))
                                ExpressiveLinearMeter(
                                    progress = progress,
                                    accentColor = MaterialTheme.colorScheme.primary,
                                    height = 8.dp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun GpuSectionCard(
    gpu: GpuInfo,
    onCopy: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    DiagnosticCard(modifier = modifier.testTag("hardware_gpu_card")) {
        SectionHeader(
            title = "GPU & Graphics",
            subtitle = gpu.renderer,
            icon = AppIcons.Outlined.Speed,
            iconShape = BonnetMaterialShapes.Sunny.toShape(),
            iconContainerColor = scheme.tertiaryContainer,
            iconTint = scheme.onTertiaryContainer,
            trailing = {
                StatusPill(
                    text = if (gpu.vulkanSupported) "Vulkan" else "OpenGL ES",
                    tone = if (gpu.vulkanSupported) StatusTone.POSITIVE else StatusTone.INFO
                )
            }
        )
        Spacer(modifier = Modifier.height(10.dp))

        val rows = remember(gpu) {
            buildList {
                add(SpecRow("GPU Renderer", gpu.renderer))
                add(SpecRow("GPU Vendor", gpu.vendor))
                add(SpecRow("OpenGL ES Version", gpu.openGlEsVersion, isMonospace = true))
                gpu.glslVersion?.let { add(SpecRow("GLSL Version", it, isMonospace = true)) }
                gpu.maxTextureSize?.let { add(SpecRow("Max Texture Size", "${it} × ${it} px", isMonospace = true)) }
                add(
                    SpecRow(
                        "Vulkan Support",
                        gpu.vulkanLevel ?: if (gpu.vulkanSupported) "Supported" else "Not Supported"
                    )
                )
            }
        }
        ExpressiveSpecGroup(rows = rows, onCopy = onCopy)

        if (gpu.capabilities.isNotEmpty()) {
            Spacer(modifier = Modifier.height(14.dp))
            ExpressiveSectionLabel(text = "Graphics Capabilities")
            Spacer(modifier = Modifier.height(6.dp))
            val allowChipCopy = LocalCopyMode.current == CopyMode.ALL
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                gpu.capabilities.forEach { capability ->
                    AssistChip(
                        onClick = { if (allowChipCopy) onCopy("GPU Capability", capability) },
                        enabled = allowChipCopy,
                        shape = CircleShape,
                        label = { Text(capability, style = MaterialTheme.typography.labelMedium) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun RamSectionCard(
    ram: RamInfo,
    onCopy: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val isAmoled = LocalIsAmoledTheme.current
    DiagnosticCard(modifier = modifier.testTag("hardware_ram_card")) {
        val ramSubtitle = remember(ram.usedBytes, ram.totalBytes) {
            val used = FormatUtils.formatBytesBinary(ram.usedBytes).replace(" ", "\u00A0")
            val total = FormatUtils.formatBytesBinary(ram.totalBytes).replace(" ", "\u00A0")
            "$used / $total used"
        }
        SectionHeader(
            title = "Memory (RAM)",
            subtitle = ramSubtitle,
            icon = AppIcons.Outlined.Memory,
            iconShape = BonnetMaterialShapes.Clover4.toShape(),
            iconContainerColor = scheme.secondaryContainer,
            iconTint = scheme.onSecondaryContainer,
            trailing = {
                StatusPill(
                    text = if (ram.lowMemory) "Low Memory" else "${ram.usagePercent}% Used",
                    tone = if (ram.lowMemory) StatusTone.WARNING else StatusTone.INFO
                )
            }
        )
        Spacer(modifier = Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = if (isAmoled) scheme.surfaceContainer else scheme.secondaryContainer.copy(alpha = 0.44f),
                border = amoledCardBorder(0.55f)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    ExpressiveHeroBloomBackdrop(
                        primaryBloomColor = scheme.secondary,
                        secondaryBloomColor = scheme.primary,
                        dotColor = scheme.onSurface.copy(alpha = if (isAmoled) 0.08f else 0.09f),
                        modifier = Modifier.matchParentSize()
                    )
                    Box(modifier = Modifier.padding(14.dp), contentAlignment = Alignment.Center) {
                        CircularMetricGauge(
                            progress = ram.usagePercent / 100f,
                            centerLabel = "${ram.usagePercent}%",
                            centerSubLabel = "In Use",
                            accentColor = scheme.secondary,
                            size = 86.dp
                        )
                    }
                }
            }
            val rows = remember(ram) {
                listOf(
                    SpecRow("Total RAM", FormatUtils.formatBytesBinary(ram.totalBytes), isMonospace = true),
                    SpecRow("Used RAM", FormatUtils.formatBytesBinary(ram.usedBytes), isMonospace = true),
                    SpecRow("Available RAM", FormatUtils.formatBytesBinary(ram.availableBytes), isMonospace = true),
                    SpecRow("Low-Memory Threshold", FormatUtils.formatBytesBinary(ram.thresholdBytes), isMonospace = true)
                )
            }
            ExpressiveSpecGroup(
                rows = rows,
                onCopy = onCopy,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DisplaySectionCard(
    display: DisplayInfo,
    onCopy: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val isAmoled = LocalIsAmoledTheme.current
    val hasAnyOverride = display.isResolutionOverridden || display.isDensityOverridden
    DiagnosticCard(modifier = modifier.testTag("hardware_display_card")) {
        SectionHeader(
            title = "Display",
            subtitle = if (hasAnyOverride) {
                "${display.resolutionPx} (Override) · ${FormatUtils.formatRefreshRate(display.refreshRateHz)}"
            } else {
                "${display.resolutionPx} · ${FormatUtils.formatRefreshRate(display.refreshRateHz)}"
            },
            icon = AppIcons.Outlined.DisplaySettings,
            iconShape = BonnetMaterialShapes.Arch.toShape(),
            iconContainerColor = scheme.primaryContainer,
            iconTint = scheme.onPrimaryContainer,
            trailing = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (hasAnyOverride) {
                        StatusPill(
                            text = "Override",
                            tone = StatusTone.INFO
                        )
                    }
                    StatusPill(
                        text = if (display.hdrSupported) "HDR" else "SDR",
                        tone = if (display.hdrSupported) StatusTone.POSITIVE else StatusTone.NEUTRAL
                    )
                }
            }
        )
        Spacer(modifier = Modifier.height(12.dp))
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = if (isAmoled) scheme.surfaceContainer else scheme.tertiaryContainer.copy(alpha = 0.36f),
            border = amoledCardBorder(0.55f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = FormatUtils.formatRefreshRate(display.refreshRateHz),
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = scheme.onSurface
                    )
                    Text(
                        text = if (hasAnyOverride) {
                            "Override: ${display.resolutionPx} · ${display.densityDpi} dpi"
                        } else {
                            "${display.resolutionPx} · ${display.densityDpi} dpi"
                        },
                        style = MonoCaptionStyle,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (hasAnyOverride) {
                        val origRes = display.nativeResolutionPx ?: display.resolutionPx
                        val origDpi = display.nativeDensityDpi ?: display.densityDpi
                        Text(
                            text = "Original: $origRes · $origDpi dpi",
                            style = MonoCaptionStyle,
                            color = scheme.onSurfaceVariant.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                MaterialShapeBadge(
                    polygon = BonnetMaterialShapes.Pill,
                    containerColor = scheme.tertiaryContainer,
                    size = 40.dp
                ) {
                    Text(
                        text = if (display.hdrSupported) "HDR" else "SDR",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = scheme.onTertiaryContainer
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))

        val rows = remember(display) {
            buildList {
                if (display.isResolutionOverridden && display.nativeResolutionPx != null) {
                    add(
                        SpecRow(
                            label = "Original Resolution",
                            value = "${display.nativeResolutionPx} px",
                            isMonospace = true
                        )
                    )
                    add(
                        SpecRow(
                            label = "Override Resolution",
                            value = "${display.resolutionPx} px",
                            isMonospace = true,
                            tone = StatusTone.INFO,
                            note = "Modified display resolution (ADB wm size / system override)"
                        )
                    )
                } else {
                    add(SpecRow("Screen Resolution", "${display.resolutionPx} px", isMonospace = true))
                }
                if (display.isDensityOverridden && display.nativeDensityDpi != null) {
                    val origBucket = display.nativeDensityBucket?.let { " ($it)" }.orEmpty()
                    add(
                        SpecRow(
                            label = "Original Density",
                            value = "${display.nativeDensityDpi} dpi$origBucket",
                            isMonospace = true
                        )
                    )
                    add(
                        SpecRow(
                            label = "Override Density",
                            value = "${display.densityDpi} dpi (${display.densityBucket})",
                            isMonospace = true,
                            tone = StatusTone.INFO,
                            note = "Modified pixel density (ADB wm density / display size override)"
                        )
                    )
                } else {
                    add(
                        SpecRow(
                            "Pixel Density",
                            "${display.densityDpi} dpi (${display.densityBucket})",
                            isMonospace = true
                        )
                    )
                }
                add(SpecRow("Active Refresh Rate", FormatUtils.formatRefreshRate(display.refreshRateHz), isMonospace = true))
                if (display.supportedRefreshRates.size > 1) {
                    add(
                        SpecRow(
                            "Supported Refresh Rates",
                            display.supportedRefreshRates.joinToString(", ") { FormatUtils.formatRefreshRate(it) },
                            isMonospace = true
                        )
                    )
                }
                add(
                    SpecRow(
                        "Physical Density (X × Y)",
                        String.format(Locale.US, "%.1f × %.1f dpi", display.xdpi, display.ydpi),
                        isMonospace = true
                    )
                )
                add(
                    SpecRow(
                        "Estimated Display Size",
                        display.diagonalInches?.let {
                            String.format(Locale.US, "%.2f inches diagonal", it)
                        } ?: "Unavailable"
                    )
                )
                add(
                    SpecRow(
                        "Wide Color Gamut",
                        if (display.wideColorGamut) "Supported" else "Standard sRGB"
                    )
                )
                if (display.arrSupported != null) {
                    add(
                        SpecRow(
                            "Adaptive Refresh Rate (ARR)",
                            if (display.arrSupported) "Supported" else "Not Supported"
                        )
                    )
                }
                add(
                    SpecRow(
                        "HDR Capabilities",
                        if (display.hdrCapabilities.isNotEmpty()) display.hdrCapabilities.joinToString(", ")
                        else if (display.hdrSupported) "HDR Supported"
                        else "Not Supported"
                    )
                )
            }
        }
        ExpressiveSpecGroup(rows = rows, onCopy = onCopy)
    }
}
