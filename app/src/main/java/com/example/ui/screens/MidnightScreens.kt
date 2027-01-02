package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.DeviceDiagnosticsSnapshot
import com.example.model.SpecRow
import com.example.model.TelemetrySample
import com.example.model.computeCpuUsageFromClocks
import com.example.model.formatRateFull
import com.example.ui.components.BatteryHorizontalGraphic
import com.example.ui.components.ChipsetHeroCard
import com.example.ui.components.MidnightAmber
import com.example.ui.components.MidnightBlue
import com.example.ui.components.MidnightCardColor
import com.example.ui.components.MidnightCardShape
import com.example.ui.components.MidnightGreen
import com.example.ui.components.MidnightLavender
import com.example.ui.components.MidnightPillShape
import com.example.ui.components.MidnightPink
import com.example.ui.components.MidnightSparkline
import com.example.ui.components.RamStickGraphic
import com.example.ui.components.SpeedometerGaugeGraphic
import com.example.ui.components.StorageCylinderGraphic
import com.example.ui.theme.AppIcons
import com.example.util.FormatUtils
import java.util.Locale

private enum class ActivityChartMode(val label: String) {
    CLOCK("Clock"),
    DOWN("Down"),
    UP("Up")
}

@Composable
private fun MidnightTopHeader(
    model: String,
    subtitle: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(top = 8.dp, bottom = 4.dp)
    ) {
        Text(
            text = model,
            style = MaterialTheme.typography.headlineMedium.copy(
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold
            ),
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun MidnightSectionHeader(
    title: String,
    icon: ImageVector,
    iconTint: Color = MidnightLavender,
    trailing: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = iconTint.copy(alpha = 0.16f),
                modifier = Modifier.size(32.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onBackground
            )
        }
        if (trailing != null) {
            Text(
                text = trailing,
                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun MidnightCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier
                        .clip(MidnightCardShape)
                        .clickable(onClick = onClick)
                } else {
                    Modifier
                }
            ),
        shape = MidnightCardShape,
        color = MidnightCardColor
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            content = content
        )
    }
}

@Composable
private fun MidnightHeroFromSnapshot(snapshot: DeviceDiagnosticsSnapshot) {
    val soc = snapshot.hardware.cpu.socModel?.takeIf { it.isNotBlank() }
        ?: snapshot.hardware.cpu.processorModel
    val memGb = String.format(
        Locale.US,
        "%.2f",
        snapshot.hardware.ram.totalBytes / (1024.0 * 1024.0 * 1024.0)
    )
    val storageGb = String.format(
        Locale.US,
        "%.0f",
        snapshot.storage.internalTotalBytes / (1000.0 * 1000.0 * 1000.0)
    )
    ChipsetHeroCard(
        socName = soc,
        memGbText = memGb,
        storageGbText = storageGb,
        coresText = snapshot.hardware.cpu.coreCount.toString()
    )
}

/**
 * Screenshot 2: Live Tab
 */
@Composable
fun MidnightLiveScreen(
    snapshot: DeviceDiagnosticsSnapshot,
    telemetryHistory: List<TelemetrySample>,
    onOpenNetworkDetail: () -> Unit,
    onOpenHardware: () -> Unit,
    onOpenBatteryStorage: () -> Unit,
    modifier: Modifier = Modifier
) {
    var chartMode by rememberSaveable { mutableStateOf(ActivityChartMode.CLOCK) }
    val latest = telemetryHistory.lastOrNull()
    val cpuPct = latest?.cpuUsagePercent ?: computeCpuUsageFromClocks(snapshot.hardware.cpu).first
    val peakFreqKHz = remember(snapshot.hardware.cpu.coreFrequencies) {
        snapshot.hardware.cpu.coreFrequencies.mapNotNull { it.currentKHz }.maxOrNull()
    }
    val memPct = snapshot.hardware.ram.usagePercent
    val diskPct = snapshot.storage.internalUsagePercent
    val batPct = snapshot.battery.percentage ?: 0
    val txRate = latest?.txBytesPerSec ?: 0f
    val rxRate = latest?.rxBytesPerSec ?: 0f

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("midnight_live_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "header") {
            MidnightTopHeader(
                model = snapshot.overview.model,
                subtitle = "${snapshot.overview.manufacturer} · Android ${snapshot.overview.androidVersion}"
            )
        }

        item(key = "hero") {
            MidnightHeroFromSnapshot(snapshot)
        }

        item(key = "vitals_header") {
            MidnightSectionHeader(title = "Vitals", icon = AppIcons.Lucide.Activity)
        }

        item(key = "vitals_grid") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Process card
                    MidnightCard(
                        modifier = Modifier.weight(1f),
                        onClick = onOpenHardware
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IconBadgeSmall(AppIcons.Lucide.Gauge, MidnightLavender)
                            Text(
                                text = "Process",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.White
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            SpeedometerGaugeGraphic(progress = cpuPct / 100f)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "${cpuPct.toInt()}%",
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = Color.White,
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        )
                        Text(
                            text = "Clock · ${FormatUtils.formatFrequencyKHz(peakFreqKHz)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        )
                    }

                    // Memory card
                    MidnightCard(
                        modifier = Modifier.weight(1f),
                        onClick = onOpenHardware
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IconBadgeSmall(AppIcons.Lucide.MemoryStick, MidnightPink)
                            Text(
                                text = "Memory",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.White
                            )
                        }
                        Spacer(modifier = Modifier.height(18.dp))
                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            RamStickGraphic(progress = memPct / 100f)
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "$memPct%",
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = Color.White,
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        )
                        Text(
                            text = "${FormatUtils.formatBytesBinary(snapshot.hardware.ram.usedBytes)} / ${FormatUtils.formatBytesBinary(snapshot.hardware.ram.totalBytes)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Storage card
                    MidnightCard(
                        modifier = Modifier.weight(1f),
                        onClick = onOpenBatteryStorage
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IconBadgeSmall(AppIcons.Lucide.HardDrive, MidnightBlue)
                            Text(
                                text = "Storage",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.White
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            StorageCylinderGraphic(progress = diskPct / 100f)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "$diskPct%",
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = Color.White,
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        )
                        Text(
                            text = "${FormatUtils.formatStorageDecimal(snapshot.storage.internalUsedBytes)} / ${FormatUtils.formatStorageDecimal(snapshot.storage.internalTotalBytes)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        )
                    }

                    // Battery card
                    MidnightCard(
                        modifier = Modifier.weight(1f),
                        onClick = onOpenBatteryStorage
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IconBadgeSmall(AppIcons.Lucide.Battery, MidnightGreen)
                            Text(
                                text = "Battery",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.White
                            )
                        }
                        Spacer(modifier = Modifier.height(22.dp))
                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            BatteryHorizontalGraphic(
                                progress = batPct / 100f,
                                fillColor = if (batPct <= 25) MidnightAmber else MidnightGreen
                            )
                        }
                        Spacer(modifier = Modifier.height(18.dp))
                        Text(
                            text = "$batPct%",
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = Color.White,
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        )
                        val tempStr = FormatUtils.formatTemperatureCelsiusShort(snapshot.battery.temperatureCelsius)
                        Text(
                            text = "$tempStr · ${snapshot.battery.health}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        )
                    }
                }
            }
        }

        item(key = "activity_header") {
            MidnightSectionHeader(title = "Activity", icon = AppIcons.Lucide.Activity, iconTint = MidnightPink)
        }

        item(key = "activity_chart_card") {
            val chartValues = remember(telemetryHistory, chartMode) {
                when (chartMode) {
                    ActivityChartMode.CLOCK -> telemetryHistory.map { it.cpuUsagePercent }
                    ActivityChartMode.DOWN -> telemetryHistory.map { it.rxBytesPerSec }
                    ActivityChartMode.UP -> telemetryHistory.map { it.txBytesPerSec }
                }
            }
            val chartColor = when (chartMode) {
                ActivityChartMode.CLOCK -> MidnightLavender
                ActivityChartMode.DOWN -> MidnightBlue
                ActivityChartMode.UP -> MidnightPink
            }
            val chartTitle = when (chartMode) {
                ActivityChartMode.CLOCK -> "Processor clock"
                ActivityChartMode.DOWN -> "Download"
                ActivityChartMode.UP -> "Upload"
            }
            val chartValueLabel = when (chartMode) {
                ActivityChartMode.CLOCK -> "${cpuPct.toInt()}%"
                ActivityChartMode.DOWN -> formatRateFull(rxRate)
                ActivityChartMode.UP -> formatRateFull(txRate)
            }

            MidnightCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconBadgeSmall(AppIcons.Lucide.Activity, chartColor)
                        Text(
                            text = chartTitle,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White
                        )
                    }
                    Text(
                        text = chartValueLabel,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = chartColor
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                MidnightSparkline(
                    values = chartValues,
                    color = chartColor,
                    height = 96.dp,
                    maxY = if (chartMode == ActivityChartMode.CLOCK) 100f else null
                )
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    ActivityChartMode.entries.forEach { mode ->
                        val selected = mode == chartMode
                        Surface(
                            modifier = Modifier
                                .clip(MidnightPillShape)
                                .clickable { chartMode = mode },
                            shape = MidnightPillShape,
                            color = if (selected) MidnightLavender else Color.Transparent
                        ) {
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = if (selected) Color(0xFF0D0B21) else Color(0xFFC8C9E6),
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }

        item(key = "network_dual_sparkline") {
            val downVals = remember(telemetryHistory) { telemetryHistory.map { it.rxBytesPerSec } }
            val upVals = remember(telemetryHistory) { telemetryHistory.map { it.txBytesPerSec } }
            MidnightCard(onClick = onOpenNetworkDetail) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IconBadgeSmall(AppIcons.Outlined.ArrowDownward, MidnightBlue)
                            Column {
                                Text("Download", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = formatRateFull(rxRate),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
                                    color = Color.White
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        MidnightSparkline(values = downVals, color = MidnightBlue, height = 46.dp, showEndDot = false)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IconBadgeSmall(AppIcons.Outlined.ArrowUpward, MidnightPink)
                            Column {
                                Text("Upload", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = formatRateFull(txRate),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
                                    color = Color.White
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        MidnightSparkline(values = upVals, color = MidnightPink, height = 46.dp, showEndDot = false)
                    }
                }
            }
        }
    }
}

/**
 * Screenshot 6: Hardware Tab
 */
@Composable
fun MidnightHardwareScreen(
    snapshot: DeviceDiagnosticsSnapshot,
    onCopy: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val hw = snapshot.hardware
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("midnight_hardware_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "header") {
            MidnightTopHeader(
                model = snapshot.overview.model,
                subtitle = "${snapshot.overview.manufacturer} · Android ${snapshot.overview.androidVersion}"
            )
        }
        item(key = "hero") { MidnightHeroFromSnapshot(snapshot) }

        item(key = "processor") {
            MidnightSectionHeader(title = "Processor", icon = AppIcons.Lucide.Cpu, iconTint = MidnightPink)
            Spacer(modifier = Modifier.height(8.dp))
            MidnightSpecCard(
                rows = listOf(
                    SpecRow("Cores", hw.cpu.coreCount.toString(), isMonospace = true),
                    SpecRow("Architecture", hw.cpu.architecture, isMonospace = true),
                    SpecRow("Governor", hw.cpu.governor ?: "Unavailable"),
                    SpecRow("ABIs", hw.cpu.supportedAbis.joinToString(", "), isMonospace = true)
                ),
                onCopy = onCopy
            )
        }

        item(key = "display") {
            MidnightSectionHeader(title = "Display", icon = AppIcons.Lucide.Monitor, iconTint = MidnightAmber)
            Spacer(modifier = Modifier.height(8.dp))
            MidnightSpecCard(
                rows = listOf(
                    SpecRow("Resolution", hw.display.resolutionPx, isMonospace = true),
                    SpecRow("Density", "${hw.display.densityDpi} dpi (${hw.display.densityBucket})", isMonospace = true),
                    SpecRow("Refresh rate", FormatUtils.formatRefreshRate(hw.display.refreshRateHz), isMonospace = true),
                    SpecRow("HDR", if (hw.display.hdrSupported) "Supported" else "No")
                ),
                onCopy = onCopy
            )
        }

        item(key = "graphics") {
            MidnightSectionHeader(title = "Graphics", icon = AppIcons.Lucide.Layers, iconTint = MidnightBlue)
            Spacer(modifier = Modifier.height(8.dp))
            MidnightSpecCard(
                rows = listOf(
                    SpecRow("Renderer", hw.gpu.renderer),
                    SpecRow("Vendor", hw.gpu.vendor),
                    SpecRow("OpenGL ES", hw.gpu.openGlEsVersion, isMonospace = true),
                    SpecRow("Vulkan", if (hw.gpu.vulkanSupported) hw.gpu.vulkanLevel ?: "Supported" else "No")
                ),
                onCopy = onCopy
            )
        }

        item(key = "sensors") {
            MidnightSectionHeader(
                title = "Sensors",
                icon = AppIcons.Outlined.Sensors,
                iconTint = MidnightLavender,
                trailing = hw.sensors.size.toString()
            )
            Spacer(modifier = Modifier.height(8.dp))
            MidnightSpecCard(
                rows = hw.sensors.take(25).map { s ->
                    SpecRow(s.displayName, "${String.format(Locale.US, "%.2f", s.powerMa)} mA", isMonospace = true)
                },
                onCopy = onCopy
            )
        }
    }
}

/**
 * Screenshots 3 & 5: System Tab
 */
@Composable
fun MidnightSystemScreen(
    snapshot: DeviceDiagnosticsSnapshot,
    onOpenSystemDetail: () -> Unit,
    onOpenNetworkDetail: () -> Unit,
    onCopy: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("midnight_system_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "header") {
            MidnightTopHeader(
                model = snapshot.overview.model,
                subtitle = "${snapshot.overview.manufacturer} · Android ${snapshot.overview.androidVersion}"
            )
        }
        item(key = "hero") { MidnightHeroFromSnapshot(snapshot) }

        item(key = "quick_grid") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    QuickInfoTile(
                        icon = AppIcons.Outlined.Android,
                        iconTint = MidnightLavender,
                        value = "${snapshot.system.androidVersion} (API ${snapshot.system.apiLevel})",
                        label = "Android",
                        onClick = onOpenSystemDetail,
                        modifier = Modifier.weight(1f)
                    )
                    QuickInfoTile(
                        icon = AppIcons.Lucide.Shield,
                        iconTint = MidnightPink,
                        value = snapshot.system.securityPatchLevel,
                        label = "Security patch",
                        onClick = onOpenSystemDetail,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    QuickInfoTile(
                        icon = AppIcons.Lucide.Wifi,
                        iconTint = MidnightAmber,
                        value = snapshot.connectivity.activeTransport,
                        label = "Connection",
                        onClick = onOpenNetworkDetail,
                        modifier = Modifier.weight(1f)
                    )
                    QuickInfoTile(
                        icon = AppIcons.Lucide.FileText,
                        iconTint = MidnightBlue,
                        value = snapshot.overview.cpuArchitecture,
                        label = "Architecture",
                        onClick = onOpenSystemDetail,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        item(key = "system_card") {
            MidnightSectionHeader(title = "System", icon = AppIcons.Outlined.Android, iconTint = MidnightGreen)
            Spacer(modifier = Modifier.height(8.dp))
            MidnightCard(onClick = onOpenSystemDetail) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MidnightGreen,
                        modifier = Modifier.size(54.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = AppIcons.Outlined.Android,
                                contentDescription = null,
                                tint = Color(0xFF0D0B21),
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Android ${snapshot.system.androidVersion} (API ${snapshot.system.apiLevel})",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        Text(
                            text = "Patched ${snapshot.system.securityPatchLevel}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = AppIcons.Lucide.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item(key = "device_specs") {
            MidnightSectionHeader(title = "Device", icon = AppIcons.Outlined.PhoneAndroid, iconTint = MidnightBlue)
            Spacer(modifier = Modifier.height(8.dp))
            MidnightSpecCard(
                rows = listOf(
                    SpecRow("Model", snapshot.overview.model),
                    SpecRow("Manufacturer", snapshot.system.manufacturer),
                    SpecRow("Codename", snapshot.overview.deviceName),
                    SpecRow("Build", snapshot.system.buildId, isMonospace = true),
                    SpecRow("Kernel", snapshot.system.kernelVersion, isMonospace = true)
                ),
                onCopy = onCopy
            )
        }
    }
}

/**
 * Screenshot 1: Network Detail Screen
 */
@Composable
fun MidnightNetworkDetailScreen(
    snapshot: DeviceDiagnosticsSnapshot,
    telemetryHistory: List<TelemetrySample>,
    onBack: () -> Unit,
    onShare: () -> Unit,
    modifier: Modifier = Modifier
) {
    var chartMode by rememberSaveable { mutableStateOf(ActivityChartMode.DOWN) }
    val latest = telemetryHistory.lastOrNull()
    val rxRate = latest?.rxBytesPerSec ?: 0f
    val txRate = latest?.txBytesPerSec ?: 0f
    val downVals = remember(telemetryHistory) { telemetryHistory.map { it.rxBytesPerSec } }
    val upVals = remember(telemetryHistory) { telemetryHistory.map { it.txBytesPerSec } }
    val clockVals = remember(telemetryHistory) { telemetryHistory.map { it.cpuUsagePercent } }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .testTag("midnight_network_detail"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "topbar") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(AppIcons.Lucide.ChevronLeft, contentDescription = "Back", tint = Color.White)
                }
                IconButton(onClick = onShare) {
                    Icon(AppIcons.Lucide.ExternalLink, contentDescription = "Share", tint = Color.White)
                }
            }
        }
        item(key = "title") {
            Column {
                Text(
                    text = "Network",
                    style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
                Text(
                    text = snapshot.overview.model,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        item(key = "bars") {
            MidnightCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(AppIcons.Outlined.ArrowDownward, contentDescription = null, tint = MidnightBlue, modifier = Modifier.size(16.dp))
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(10.dp)
                            .clip(MidnightPillShape)
                            .background(MidnightBlue)
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(AppIcons.Outlined.ArrowUpward, contentDescription = null, tint = MidnightPink, modifier = Modifier.size(16.dp))
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(10.dp)
                            .clip(MidnightPillShape)
                            .background(MidnightPink)
                    )
                }
            }
        }
        item(key = "activity_hdr") {
            MidnightSectionHeader(title = "Activity", icon = AppIcons.Lucide.Activity)
        }
        item(key = "dual") {
            MidnightCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            IconBadgeSmall(AppIcons.Outlined.ArrowDownward, MidnightBlue)
                            Column {
                                Text("Download", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(formatRateFull(rxRate), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = Color.White)
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        MidnightSparkline(values = downVals, color = MidnightBlue, height = 48.dp, showEndDot = false)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            IconBadgeSmall(AppIcons.Outlined.ArrowUpward, MidnightPink)
                            Column {
                                Text("Upload", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(formatRateFull(txRate), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = Color.White)
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        MidnightSparkline(values = upVals, color = MidnightPink, height = 48.dp, showEndDot = false)
                    }
                }
            }
        }
        item(key = "large_chart") {
            val vals = when (chartMode) {
                ActivityChartMode.CLOCK -> clockVals
                ActivityChartMode.DOWN -> downVals
                ActivityChartMode.UP -> upVals
            }
            val color = when (chartMode) {
                ActivityChartMode.CLOCK -> MidnightLavender
                ActivityChartMode.DOWN -> MidnightBlue
                ActivityChartMode.UP -> MidnightPink
            }
            val label = when (chartMode) {
                ActivityChartMode.CLOCK -> "Processor clock"
                ActivityChartMode.DOWN -> "Download"
                ActivityChartMode.UP -> "Upload"
            }
            val valText = when (chartMode) {
                ActivityChartMode.CLOCK -> "${(clockVals.lastOrNull() ?: 0f).toInt()}%"
                ActivityChartMode.DOWN -> formatRateFull(rxRate)
                ActivityChartMode.UP -> formatRateFull(txRate)
            }
            MidnightCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        IconBadgeSmall(AppIcons.Lucide.Activity, color)
                        Text(label, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = Color.White)
                    }
                    Text(valText, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = color)
                }
                Spacer(modifier = Modifier.height(14.dp))
                MidnightSparkline(values = vals, color = color, height = 130.dp)
                Spacer(modifier = Modifier.height(14.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    ActivityChartMode.entries.forEach { mode ->
                        val selected = mode == chartMode
                        Surface(
                            modifier = Modifier.clip(MidnightPillShape).clickable { chartMode = mode },
                            shape = MidnightPillShape,
                            color = if (selected) MidnightLavender else Color.Transparent
                        ) {
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = if (selected) Color(0xFF0D0B21) else Color(0xFFC8C9E6),
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Screenshot 4: System Detail Screen
 */
@Composable
fun MidnightSystemDetailScreen(
    snapshot: DeviceDiagnosticsSnapshot,
    onBack: () -> Unit,
    onShare: () -> Unit,
    onCopy: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val sys = snapshot.system
    val rows = remember(sys) {
        listOf(
            SpecRow("Android", "${sys.androidVersion} (API ${sys.apiLevel})"),
            SpecRow("Security patch", sys.securityPatchLevel, isMonospace = true),
            SpecRow("Build", sys.buildId, isMonospace = true),
            SpecRow("Kernel", sys.kernelVersion, isMonospace = true),
            SpecRow("Bootloader", sys.bootloader, isMonospace = true),
            SpecRow("Architecture", sys.architecture, isMonospace = true),
            SpecRow("Fingerprint", sys.buildFingerprint, isMonospace = true)
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .testTag("midnight_system_detail"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "topbar") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(AppIcons.Lucide.ChevronLeft, contentDescription = "Back", tint = Color.White)
                }
                IconButton(onClick = onShare) {
                    Icon(AppIcons.Lucide.ExternalLink, contentDescription = "Share", tint = Color.White)
                }
            }
        }
        item(key = "title") {
            Column {
                Text(
                    text = "System",
                    style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
                Text(
                    text = snapshot.overview.model,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        item(key = "banner") {
            MidnightCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MidnightGreen,
                        modifier = Modifier.size(56.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = AppIcons.Outlined.Android,
                                contentDescription = null,
                                tint = Color(0xFF0D0B21),
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "Android ${sys.androidVersion} (API ${sys.apiLevel})",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        Text(
                            text = "Patched ${sys.securityPatchLevel}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
        item(key = "readings_hdr") {
            MidnightSectionHeader(
                title = "Readings",
                icon = AppIcons.Lucide.SlidersHorizontal,
                iconTint = MidnightPink,
                trailing = rows.size.toString()
            )
        }
        item(key = "readings") {
            MidnightSpecCard(rows = rows, onCopy = onCopy)
        }
    }
}

@Composable
private fun IconBadgeSmall(icon: ImageVector, tint: Color) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = tint.copy(alpha = 0.16f),
        modifier = Modifier.size(30.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun QuickInfoTile(
    icon: ImageVector,
    iconTint: Color,
    value: String,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    MidnightCard(modifier = modifier, onClick = onClick) {
        IconBadgeSmall(icon, iconTint)
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
            ),
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun MidnightSpecCard(
    rows: List<SpecRow>,
    onCopy: (String, String) -> Unit
) {
    MidnightCard {
        rows.forEachIndexed { idx, row ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onCopy(row.label, row.value) }
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = row.label,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(end = 12.dp)
                )
                Text(
                    text = row.value,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (idx < rows.lastIndex) {
                HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
            }
        }
    }
}
