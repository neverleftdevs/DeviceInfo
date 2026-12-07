package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeveloperBoard
import androidx.compose.material.icons.outlined.DisplaySettings
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Sensors
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.CpuInfo
import com.example.model.DisplayInfo
import com.example.model.GpuInfo
import com.example.model.HardwareInfo
import com.example.model.RamInfo
import com.example.model.SensorDetail
import com.example.model.SpecRow
import com.example.model.StatusTone
import com.example.ui.components.CircularMetricGauge
import com.example.ui.components.DiagnosticCard
import com.example.ui.components.ExpressiveLinearMeter
import com.example.ui.components.NoticeBanner
import com.example.ui.components.SectionHeader
import com.example.ui.components.SpecRowItem
import com.example.ui.components.StatusPill
import com.example.ui.theme.MonoCaptionStyle
import com.example.ui.theme.MonoValueStyle
import com.example.util.FormatUtils
import java.util.Locale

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
    modifier: Modifier = Modifier
) {
    var selectedFilter by rememberSaveable { mutableStateOf(HardwareFilter.ALL) }
    var sensorQuery by rememberSaveable { mutableStateOf("") }

    val filteredSensors = remember(hardware.sensors, sensorQuery) {
        if (sensorQuery.isBlank()) hardware.sensors
        else hardware.sensors.filter {
            it.name.contains(sensorQuery, ignoreCase = true) ||
                it.typeName.contains(sensorQuery, ignoreCase = true) ||
                it.vendor.contains(sensorQuery, ignoreCase = true)
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("hardware_screen_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "filter_bar") {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(HardwareFilter.entries) { filter ->
                    FilterChip(
                        selected = selectedFilter == filter,
                        onClick = { selectedFilter = filter },
                        label = { Text(filter.label) },
                        modifier = Modifier.testTag("hardware_filter_${filter.name.lowercase()}")
                    )
                }
            }
        }

        if (selectedFilter == HardwareFilter.ALL || selectedFilter == HardwareFilter.CPU) {
            item(key = "cpu_card") {
                CpuSectionCard(cpu = hardware.cpu, onCopy = onCopy)
            }
        }

        if (selectedFilter == HardwareFilter.ALL || selectedFilter == HardwareFilter.GPU) {
            item(key = "gpu_card") {
                GpuSectionCard(gpu = hardware.gpu, onCopy = onCopy)
            }
        }

        if (selectedFilter == HardwareFilter.ALL || selectedFilter == HardwareFilter.RAM) {
            item(key = "ram_card") {
                RamSectionCard(ram = hardware.ram, onCopy = onCopy)
            }
        }

        if (selectedFilter == HardwareFilter.ALL || selectedFilter == HardwareFilter.DISPLAY) {
            item(key = "display_card") {
                DisplaySectionCard(display = hardware.display, onCopy = onCopy)
            }
        }

        if (selectedFilter == HardwareFilter.ALL || selectedFilter == HardwareFilter.SENSORS) {
            item(key = "sensors_header") {
                DiagnosticCard {
                    SectionHeader(
                        title = "Sensors",
                        subtitle = "${hardware.sensors.size} hardware & composite sensors detected",
                        icon = Icons.Outlined.Sensors,
                        trailing = {
                            StatusPill(
                                text = "${hardware.sensors.size} total",
                                tone = StatusTone.INFO
                            )
                        }
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = sensorQuery,
                        onValueChange = { sensorQuery = it },
                        placeholder = { Text("Filter by sensor name, type, or vendor") },
                        leadingIcon = {
                            Icon(imageVector = Icons.Outlined.Search, contentDescription = null)
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sensor_search_input")
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    if (filteredSensors.isEmpty()) {
                        Text(
                            text = "No sensors match \"$sensorQuery\".",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    } else {
                        filteredSensors.forEachIndexed { index, sensor ->
                            SensorRowItem(sensor = sensor)
                            if (index < filteredSensors.lastIndex) {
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
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun CpuSectionCard(cpu: CpuInfo, onCopy: (String, String) -> Unit) {
    DiagnosticCard(modifier = Modifier.testTag("hardware_cpu_card")) {
        SectionHeader(
            title = "CPU",
            subtitle = cpu.processorModel,
            icon = Icons.Outlined.DeveloperBoard,
            trailing = {
                StatusPill(text = "${cpu.coreCount} Cores", tone = StatusTone.INFO)
            }
        )
        Spacer(modifier = Modifier.height(10.dp))

        val rows = buildList {
            add(SpecRow("Processor Model", cpu.processorModel))
            cpu.socManufacturer?.let { add(SpecRow("SoC Manufacturer", it)) }
            cpu.socModel?.let { add(SpecRow("SoC Model", it, isMonospace = true)) }
            add(SpecRow("Architecture", cpu.architecture, isMonospace = true))
            add(
                SpecRow(
                    "Supported ABIs",
                    cpu.supportedAbis.joinToString(", ").ifBlank { "Unavailable" },
                    isMonospace = true
                )
            )
            add(SpecRow("CPU Cores", cpu.coreCount.toString(), isMonospace = true))
            add(SpecRow("Hardware", cpu.hardware, isMonospace = true))
            cpu.governor?.let { add(SpecRow("Scaling Governor", it, isMonospace = true)) }
        }
        rows.forEachIndexed { idx, row ->
            SpecRowItem(row = row, onCopy = onCopy, showDivider = idx < rows.lastIndex)
        }

        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "Core Clock Frequencies",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(8.dp))

        if (cpu.frequencyAccessRestricted) {
            NoticeBanner(
                text = "Per-core CPU frequency nodes under /sys/devices/system/cpu/ are restricted by Android SELinux policy on this build.",
                tone = StatusTone.NEUTRAL,
                icon = Icons.Outlined.Info
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                cpu.coreFrequencies.forEach { core ->
                    val maxKHz = core.maxKHz ?: 0L
                    val curKHz = core.currentKHz ?: 0L
                    val progress = if (maxKHz > 0L && curKHz > 0L) {
                        (curKHz.toFloat() / maxKHz.toFloat()).coerceIn(0.08f, 1f)
                    } else 0f

                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Core ${core.coreIndex}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = buildString {
                                    append(FormatUtils.formatFrequencyKHz(core.currentKHz))
                                    if (core.minKHz != null && core.maxKHz != null) {
                                        append("  (${FormatUtils.formatFrequencyKHz(core.minKHz)}–${FormatUtils.formatFrequencyKHz(core.maxKHz)})")
                                    }
                                },
                                style = MonoCaptionStyle,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        ExpressiveLinearMeter(
                            progress = progress,
                            accentColor = MaterialTheme.colorScheme.primary,
                            height = 6.dp
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GpuSectionCard(gpu: GpuInfo, onCopy: (String, String) -> Unit) {
    DiagnosticCard(modifier = Modifier.testTag("hardware_gpu_card")) {
        SectionHeader(
            title = "GPU & Graphics",
            subtitle = gpu.renderer,
            icon = Icons.Outlined.Speed,
            trailing = {
                StatusPill(
                    text = if (gpu.vulkanSupported) "Vulkan" else "OpenGL ES",
                    tone = if (gpu.vulkanSupported) StatusTone.POSITIVE else StatusTone.INFO
                )
            }
        )
        Spacer(modifier = Modifier.height(10.dp))

        val rows = buildList {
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
        rows.forEachIndexed { idx, row ->
            SpecRowItem(row = row, onCopy = onCopy, showDivider = idx < rows.lastIndex)
        }

        if (gpu.capabilities.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Graphics Capabilities",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                gpu.capabilities.forEach { capability ->
                    AssistChip(
                        onClick = { onCopy("GPU Capability", capability) },
                        label = { Text(capability, style = MaterialTheme.typography.labelMedium) }
                    )
                }
            }
        }
    }
}

@Composable
private fun RamSectionCard(ram: RamInfo, onCopy: (String, String) -> Unit) {
    DiagnosticCard(modifier = Modifier.testTag("hardware_ram_card")) {
        SectionHeader(
            title = "Memory (RAM)",
            subtitle = "${FormatUtils.formatBytesBinary(ram.usedBytes)} used of ${FormatUtils.formatBytesBinary(ram.totalBytes)}",
            icon = Icons.Outlined.Memory,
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
            horizontalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            CircularMetricGauge(
                progress = ram.usagePercent / 100f,
                centerLabel = "${ram.usagePercent}%",
                centerSubLabel = "In Use",
                accentColor = MaterialTheme.colorScheme.primary,
                size = 92.dp
            )
            Column(modifier = Modifier.weight(1f)) {
                val rows = listOf(
                    SpecRow("Total RAM", FormatUtils.formatBytesBinary(ram.totalBytes), isMonospace = true),
                    SpecRow("Used RAM", FormatUtils.formatBytesBinary(ram.usedBytes), isMonospace = true),
                    SpecRow("Available RAM", FormatUtils.formatBytesBinary(ram.availableBytes), isMonospace = true),
                    SpecRow("Low-Mem Threshold", FormatUtils.formatBytesBinary(ram.thresholdBytes), isMonospace = true)
                )
                rows.forEachIndexed { idx, row ->
                    SpecRowItem(row = row, onCopy = onCopy, showDivider = idx < rows.lastIndex)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DisplaySectionCard(display: DisplayInfo, onCopy: (String, String) -> Unit) {
    DiagnosticCard(modifier = Modifier.testTag("hardware_display_card")) {
        SectionHeader(
            title = "Display",
            subtitle = "${display.resolutionPx} · ${FormatUtils.formatRefreshRate(display.refreshRateHz)}",
            icon = Icons.Outlined.DisplaySettings,
            trailing = {
                StatusPill(
                    text = if (display.hdrSupported) "HDR" else "SDR",
                    tone = if (display.hdrSupported) StatusTone.POSITIVE else StatusTone.NEUTRAL
                )
            }
        )
        Spacer(modifier = Modifier.height(10.dp))

        val rows = buildList {
            add(SpecRow("Screen Resolution", "${display.resolutionPx} px", isMonospace = true))
            add(
                SpecRow(
                    "Pixel Density",
                    "${display.densityDpi} dpi (${display.densityBucket})",
                    isMonospace = true
                )
            )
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
            add(
                SpecRow(
                    "HDR Capabilities",
                    if (display.hdrCapabilities.isNotEmpty()) display.hdrCapabilities.joinToString(", ")
                    else if (display.hdrSupported) "HDR Supported"
                    else "Not Supported"
                )
            )
        }
        rows.forEachIndexed { idx, row ->
            SpecRowItem(row = row, onCopy = onCopy, showDivider = idx < rows.lastIndex)
        }
    }
}

@Composable
private fun SensorRowItem(sensor: SensorDetail) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                    text = sensor.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = sensor.vendor,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            StatusPill(text = sensor.typeName, tone = StatusTone.INFO)
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SensorMetaChip("v${sensor.version}")
            SensorMetaChip(String.format(Locale.US, "%.2f mA", sensor.powerMa))
            if (sensor.isWakeUp) {
                SensorMetaChip("Wake-up")
            }
        }
    }
}

@Composable
private fun SensorMetaChip(text: String) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Text(
            text = text,
            style = MonoCaptionStyle,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}
