package com.example.ui.screens

import android.text.format.DateFormat
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.DeviceDiagnosticsSnapshot
import com.example.model.ShizukuConnectionState
import com.example.model.SpecRow
import com.example.model.StatusTone
import com.example.model.TelemetrySample
import com.example.model.computeCpuUsageFromClocks
import com.example.model.formatRateFull
import com.example.ui.components.AnalogClockGraphic
import com.example.ui.components.BatteryHorizontalGraphic
import com.example.ui.components.BonnetMaterialShapes
import com.example.ui.components.ChipsetDieGraphic
import com.example.ui.components.ChipsetHeroCard
import com.example.ui.components.CpuClusterGraphic
import com.example.ui.components.GpuLayersGraphic
import com.example.ui.components.MidnightCard
import com.example.ui.components.MidnightIconTile
import com.example.ui.components.MidnightPillShape
import com.example.ui.components.MidnightScallopBadge
import com.example.ui.components.MidnightSectionHeader
import com.example.ui.components.MidnightSparkline
import com.example.ui.components.MidnightStatusBadge
import com.example.ui.components.NetworkDualBars
import com.example.ui.components.PhoneDisplayMockupGraphic
import com.example.ui.components.RamStickGraphic
import com.example.ui.components.SpeedometerGaugeGraphic
import com.example.ui.components.StorageCylinderGraphic
import com.example.ui.theme.AppIcons
import com.example.ui.theme.LocalMidnightPalette
import com.example.util.FormatUtils
import java.util.Currency
import java.util.Locale
import java.util.TimeZone

internal enum class ActivityChartMode(val label: String) {
    CLOCK("Clock"),
    DOWN("Down"),
    UP("Up")
}

@Composable
private fun MidnightTopHeader(
    model: String,
    subtitle: String,
    onRefresh: (() -> Unit)? = null
) {
    val palette = LocalMidnightPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(top = 10.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = model,
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontSize = 27.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.5).sp
                ),
                color = palette.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(1.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.inkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (onRefresh != null) {
            Surface(
                shape = CircleShape,
                color = palette.card,
                border = BorderStroke(0.75.dp, palette.cardBorder),
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onRefresh)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = AppIcons.Lucide.RefreshCw,
                        contentDescription = "Refresh telemetry",
                        tint = palette.inkMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MidnightHeroFromSnapshot(
    snapshot: DeviceDiagnosticsSnapshot,
    chipIcon: ImageVector
) {
    val soc = snapshot.hardware.cpu.socModel?.takeIf { it.isNotBlank() }
        ?: snapshot.hardware.cpu.processorModel
    val memGb = String.format(
        Locale.US,
        "%.2f GB",
        snapshot.hardware.ram.totalBytes / (1024.0 * 1024.0 * 1024.0)
    )
    val storageGb = String.format(
        Locale.US,
        "%.0f GB",
        snapshot.storage.internalTotalBytes / (1000.0 * 1000.0 * 1000.0)
    )
    ChipsetHeroCard(
        socName = soc,
        memGbText = memGb,
        storageGbText = storageGb,
        coresText = snapshot.hardware.cpu.coreCount.toString(),
        chipIcon = chipIcon
    )
}

/**
 * Flagship Live Tab — Hero Chipset Card, 2x2 animated Vitals cards, interactive Activity waveform,
 * dual Download/Upload sparklines, live CPU Core Cluster card, and Quick Tools grid.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MidnightLiveScreen(
    snapshot: DeviceDiagnosticsSnapshot,
    telemetryHistory: List<TelemetrySample>,
    onOpenNetworkDetail: () -> Unit,
    onOpenHardware: () -> Unit,
    onOpenBatteryStorage: () -> Unit,
    onOpenApps: () -> Unit = {},
    onOpenSpeedTest: () -> Unit = {},
    onOpenAtlas: () -> Unit = {},
    onOpenAccess: () -> Unit = {},
    onOpenHardwareTests: () -> Unit = {},
    onShareSummaryCard: () -> Unit = {},
    onRefresh: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val palette = LocalMidnightPalette.current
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
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "header") {
            MidnightTopHeader(
                model = snapshot.overview.model,
                subtitle = "${snapshot.overview.manufacturer} · Android ${snapshot.overview.androidVersion}",
                onRefresh = onRefresh
            )
        }

        item(key = "hero") {
            MidnightHeroFromSnapshot(snapshot, chipIcon = AppIcons.Lucide.Activity)
        }

        item(key = "vitals_header") {
            MidnightSectionHeader(
                title = "Vitals",
                icon = AppIcons.Lucide.Activity,
                iconTint = palette.lavender,
                polygon = BonnetMaterialShapes.Cookie7
            )
        }

        item(key = "vitals_grid") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Process card
                    MidnightCard(modifier = Modifier.weight(1f), onClick = onOpenHardware) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MidnightIconTile(AppIcons.Lucide.Gauge, palette.lavender)
                            Text(
                                text = "Process",
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.ink
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            SpeedometerGaugeGraphic(progress = cpuPct / 100f)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "${cpuPct.toInt()}%",
                            style = MaterialTheme.typography.displaySmall.copy(fontSize = 25.sp),
                            color = palette.ink,
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        )
                        Text(
                            text = "Clock · ${FormatUtils.formatFrequencyKHz(peakFreqKHz)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.inkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        )
                    }

                    // Memory card
                    MidnightCard(modifier = Modifier.weight(1f), onClick = onOpenHardware) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MidnightIconTile(AppIcons.Lucide.MemoryStick, palette.pink)
                            Text(
                                text = "Memory",
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.ink
                            )
                        }
                        Spacer(modifier = Modifier.height(18.dp))
                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            RamStickGraphic(progress = memPct / 100f)
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "$memPct%",
                            style = MaterialTheme.typography.displaySmall.copy(fontSize = 25.sp),
                            color = palette.ink,
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        )
                        Text(
                            text = "${FormatUtils.formatBytesBinary(snapshot.hardware.ram.usedBytes)} / ${FormatUtils.formatBytesBinary(snapshot.hardware.ram.totalBytes)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.inkMuted,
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
                    MidnightCard(modifier = Modifier.weight(1f), onClick = onOpenBatteryStorage) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MidnightIconTile(AppIcons.Lucide.HardDrive, palette.blue)
                            Text(
                                text = "Storage",
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.ink
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            StorageCylinderGraphic(progress = diskPct / 100f)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "$diskPct%",
                            style = MaterialTheme.typography.displaySmall.copy(fontSize = 25.sp),
                            color = palette.ink,
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        )
                        Text(
                            text = "${FormatUtils.formatStorageDecimal(snapshot.storage.internalUsedBytes)} / ${FormatUtils.formatStorageDecimal(snapshot.storage.internalTotalBytes)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.inkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        )
                    }

                    // Battery card
                    MidnightCard(modifier = Modifier.weight(1f), onClick = onOpenBatteryStorage) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MidnightIconTile(
                                if (snapshot.battery.isCharging) AppIcons.Lucide.BatteryCharging else AppIcons.Lucide.Battery,
                                palette.green
                            )
                            Text(
                                text = "Battery",
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.ink
                            )
                        }
                        Spacer(modifier = Modifier.height(22.dp))
                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            BatteryHorizontalGraphic(
                                progress = batPct / 100f,
                                isCharging = snapshot.battery.isCharging
                            )
                        }
                        Spacer(modifier = Modifier.height(20.dp))
                        Text(
                            text = "$batPct%",
                            style = MaterialTheme.typography.displaySmall.copy(fontSize = 25.sp),
                            color = palette.ink,
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        )
                        val tempStr = FormatUtils.formatTemperatureCelsiusShort(snapshot.battery.temperatureCelsius)
                        Text(
                            text = "$tempStr · ${snapshot.battery.health}",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.inkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        )
                    }
                }
            }
        }

        item(key = "activity_header") {
            MidnightSectionHeader(
                title = "Activity",
                icon = AppIcons.Lucide.Activity,
                iconTint = palette.pink,
                polygon = BonnetMaterialShapes.Cookie9,
                onActionClick = onOpenNetworkDetail
            )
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
                ActivityChartMode.CLOCK -> palette.lavender
                ActivityChartMode.DOWN -> palette.blue
                ActivityChartMode.UP -> palette.pink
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
                        MidnightIconTile(AppIcons.Lucide.Activity, chartColor)
                        Text(
                            text = chartTitle,
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.ink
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
                    height = 104.dp,
                    maxY = if (chartMode == ActivityChartMode.CLOCK) 100f else null,
                    interactive = true,
                    valueFormatter = { v ->
                        if (chartMode == ActivityChartMode.CLOCK) "${v.toInt()}%" else formatRateFull(v)
                    }
                )
                Spacer(modifier = Modifier.height(14.dp))
                ActivityModePillRow(selectedMode = chartMode, onSelectMode = { chartMode = it })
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
                            MidnightIconTile(AppIcons.Outlined.ArrowDownward, palette.blue)
                            Column {
                                Text("Download", style = MaterialTheme.typography.labelSmall, color = palette.inkMuted)
                                Text(
                                    text = formatRateFull(rxRate),
                                    style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                    color = palette.ink,
                                    maxLines = 1
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        MidnightSparkline(values = downVals, color = palette.blue, height = 46.dp, showEndDot = false)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MidnightIconTile(AppIcons.Outlined.ArrowUpward, palette.pink)
                            Column {
                                Text("Upload", style = MaterialTheme.typography.labelSmall, color = palette.inkMuted)
                                Text(
                                    text = formatRateFull(txRate),
                                    style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                    color = palette.ink,
                                    maxLines = 1
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        MidnightSparkline(values = upVals, color = palette.pink, height = 46.dp, showEndDot = false)
                    }
                }
            }
        }

        if (snapshot.hardware.cpu.coreFrequencies.isNotEmpty()) {
            item(key = "cores_header") {
                MidnightSectionHeader(
                    title = "Cores",
                    icon = AppIcons.Lucide.Cpu,
                    iconTint = palette.amber,
                    polygon = BonnetMaterialShapes.Clover4,
                    trailingCount = snapshot.hardware.cpu.coreCount.toString()
                )
            }
            item(key = "cores_card") {
                MidnightCard(onClick = onOpenHardware) {
                    CpuClusterGraphic(cores = snapshot.hardware.cpu.coreFrequencies)
                    snapshot.hardware.cpu.governor?.takeIf { it.isNotBlank() }?.let { gov ->
                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider(color = palette.divider)
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Governor", style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
                            Surface(shape = MidnightPillShape, color = palette.cardElevated) {
                                Text(
                                    text = gov,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.ink,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        item(key = "tools_header") {
            MidnightSectionHeader(
                title = "Tools",
                icon = AppIcons.Lucide.Sparkles,
                iconTint = palette.blue,
                polygon = BonnetMaterialShapes.Sunny
            )
        }

        item(key = "tools_grid") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickToolTile(
                        title = "App Analyzer",
                        subtitle = "APKs & perms",
                        icon = AppIcons.Lucide.Package,
                        tint = palette.lavender,
                        onClick = onOpenApps,
                        modifier = Modifier.weight(1f)
                    )
                    QuickToolTile(
                        title = "Speed Test",
                        subtitle = "Live Mbps",
                        icon = AppIcons.Lucide.Gauge,
                        tint = palette.blue,
                        onClick = onOpenSpeedTest,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickToolTile(
                        title = "Atlas AI",
                        subtitle = "Diagnostics",
                        icon = AppIcons.Lucide.Sparkles,
                        tint = palette.pink,
                        onClick = onOpenAtlas,
                        modifier = Modifier.weight(1f)
                    )
                    QuickToolTile(
                        title = "Access",
                        subtitle = snapshot.overview.shizukuSummary,
                        icon = AppIcons.Lucide.Shield,
                        tint = palette.green,
                        onClick = onOpenAccess,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickToolTile(
                        title = "Hardware Tests",
                        subtitle = "Display, mic & sensors",
                        icon = AppIcons.Lucide.Wrench,
                        tint = palette.amber,
                        onClick = onOpenHardwareTests,
                        modifier = Modifier.weight(1f)
                    )
                    QuickToolTile(
                        title = "Summary Card",
                        subtitle = "PNG, MD & JSON",
                        icon = AppIcons.Lucide.Share2,
                        tint = palette.lavender,
                        onClick = onShareSummaryCard,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

/**
 * Flagship Hardware Tab — Full visual replica of Screenshot 6 with Display phone mockup,
 * Chipset die graphic, CPU core cluster, 3D GPU layers, RAM stick, Storage cylinder,
 * Battery horizontal pill, hardware feature chips, and searchable Sensors list.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
@Composable
fun MidnightHardwareScreen(
    snapshot: DeviceDiagnosticsSnapshot,
    onCopy: (String, String) -> Unit,
    onOpenHardwareTests: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val palette = LocalMidnightPalette.current
    val hw = snapshot.hardware
    var sensorQuery by rememberSaveable { mutableStateOf("") }
    val filteredSensors = remember(hw.sensors, sensorQuery) {
        val q = sensorQuery.trim().lowercase(Locale.US)
        if (q.isEmpty()) hw.sensors else hw.sensors.filter {
            it.displayName.lowercase(Locale.US).contains(q) ||
                it.vendor.lowercase(Locale.US).contains(q) ||
                it.typeName.lowercase(Locale.US).contains(q)
        }
    }

    val realFeatures = remember(hw) {
        buildList {
            if (hw.display.hdrSupported) add("HDR Display")
            if (hw.display.wideColorGamut) add("Wide Color Gamut")
            if (hw.display.cutoutPresent) add("Display Cutout")
            if (hw.display.supportedRefreshRates.size > 1) add("Adaptive Refresh")
            if (hw.gpu.vulkanSupported) add(hw.gpu.vulkanLevel ?: "Vulkan")
            add("OpenGL ES ${hw.gpu.openGlEsVersion.substringBefore(' ')}")
            add("${hw.cpu.coreCount}-Core CPU")
            add(hw.cpu.architecture)
        }.distinct()
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("midnight_hardware_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "header") {
            MidnightTopHeader(
                model = snapshot.overview.model,
                subtitle = "${snapshot.overview.manufacturer} · Android ${snapshot.overview.androidVersion}"
            )
        }
        item(key = "hero") {
            MidnightHeroFromSnapshot(snapshot, chipIcon = AppIcons.Lucide.Cpu)
        }

        item(key = "quick_hw_grid") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    QuickInfoTile(AppIcons.Lucide.Cpu, palette.lavender, "${hw.cpu.coreCount} Cores", hw.cpu.architecture, modifier = Modifier.weight(1f))
                    QuickInfoTile(AppIcons.Lucide.Monitor, palette.amber, FormatUtils.formatRefreshRate(hw.display.refreshRateHz), "Refresh rate", modifier = Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    QuickInfoTile(AppIcons.Lucide.Layers, palette.blue, hw.display.resolutionPx, "Resolution", modifier = Modifier.weight(1f))
                    QuickInfoTile(AppIcons.Lucide.MemoryStick, palette.pink, FormatUtils.formatBytesBinary(hw.ram.totalBytes), "Total memory", modifier = Modifier.weight(1f))
                }
            }
        }

        // Phone Display preview card (matches top of Screenshot 6!)
        item(key = "display_preview") {
            MidnightCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PhoneDisplayMockupGraphic()
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        MiniIconStat(AppIcons.Lucide.Monitor, palette.blue, hw.display.resolutionPx, "Resolution")
                        MiniIconStat(AppIcons.Lucide.LayoutGrid, palette.lavender, "${hw.display.densityDpi} dpi (${hw.display.densityBucket})", "Density")
                        MiniIconStat(AppIcons.Lucide.Activity, palette.amber, FormatUtils.formatRefreshRate(hw.display.refreshRateHz), "Refresh rate")
                        hw.display.diagonalInches?.let { inches ->
                            MiniIconStat(AppIcons.Lucide.Gauge, palette.green, String.format(Locale.US, "%.2f in", inches), "Diagonal size")
                        }
                    }
                }
            }
        }

        item(key = "chipset_section") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                MidnightSectionHeader("Chipset", AppIcons.Lucide.Cpu, palette.blue, BonnetMaterialShapes.Cookie7)
                MidnightCard {
                    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp), contentAlignment = Alignment.Center) {
                        ChipsetDieGraphic(label = hw.cpu.socModel?.takeIf { it.isNotBlank() } ?: hw.cpu.hardware)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    MidnightSpecRows(
                        rows = buildList {
                            hw.cpu.socModel?.let { add(SpecRow("SoC", it, isMonospace = true)) }
                            hw.cpu.socManufacturer?.let { add(SpecRow("Vendor", it)) }
                            add(SpecRow("Hardware", hw.cpu.hardware, isMonospace = true))
                            add(SpecRow("Architecture", hw.cpu.architecture, isMonospace = true))
                            add(SpecRow("ABIs", hw.cpu.supportedAbis.joinToString(", "), isMonospace = true))
                        },
                        onCopy = onCopy
                    )
                }
            }
        }

        item(key = "processor_section") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                MidnightSectionHeader("Processor", AppIcons.Lucide.Activity, palette.pink, BonnetMaterialShapes.Clover4, trailingCount = "${hw.cpu.coreCount}")
                MidnightCard {
                    if (hw.cpu.coreFrequencies.isNotEmpty()) {
                        CpuClusterGraphic(cores = hw.cpu.coreFrequencies)
                        Spacer(modifier = Modifier.height(12.dp))
                        HorizontalDivider(color = palette.divider)
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    MidnightSpecRows(
                        rows = buildList {
                            add(SpecRow("Model", hw.cpu.processorModel))
                            add(SpecRow("Cores", hw.cpu.coreCount.toString(), isMonospace = true))
                            hw.cpu.governor?.let { add(SpecRow("Governor", it, isMonospace = true)) }
                            hw.cpu.coreFrequencies.forEach { core ->
                                add(
                                    SpecRow(
                                        "Core ${core.coreIndex}",
                                        "${FormatUtils.formatFrequencyKHz(core.currentKHz)} / ${FormatUtils.formatFrequencyKHz(core.maxKHz)}",
                                        isMonospace = true
                                    )
                                )
                            }
                        },
                        onCopy = onCopy
                    )
                }
            }
        }

        item(key = "graphics_section") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                MidnightSectionHeader("Graphics", AppIcons.Lucide.Layers, palette.lavender, BonnetMaterialShapes.Cookie9)
                MidnightCard {
                    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                        GpuLayersGraphic()
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    MidnightSpecRows(
                        rows = buildList {
                            add(SpecRow("Renderer", hw.gpu.renderer))
                            add(SpecRow("Vendor", hw.gpu.vendor))
                            add(SpecRow("OpenGL ES", hw.gpu.openGlEsVersion, isMonospace = true))
                            hw.gpu.glslVersion?.let { add(SpecRow("GLSL", it, isMonospace = true)) }
                            hw.gpu.maxTextureSize?.let { add(SpecRow("Max texture", "${it}px", isMonospace = true)) }
                            add(SpecRow("Vulkan", if (hw.gpu.vulkanSupported) hw.gpu.vulkanLevel ?: "Yes" else "No", tone = if (hw.gpu.vulkanSupported) StatusTone.POSITIVE else StatusTone.NEUTRAL))
                        },
                        onCopy = onCopy
                    )
                }
            }
        }

        item(key = "memory_section") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                MidnightSectionHeader("Memory", AppIcons.Lucide.MemoryStick, palette.pink, BonnetMaterialShapes.Cookie7)
                MidnightCard {
                    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                        RamStickGraphic(progress = hw.ram.usagePercent / 100f, width = 180.dp, height = 78.dp)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    MidnightSpecRows(
                        rows = listOf(
                            SpecRow("Total", FormatUtils.formatBytesBinary(hw.ram.totalBytes), isMonospace = true),
                            SpecRow("Used", "${FormatUtils.formatBytesBinary(hw.ram.usedBytes)} (${hw.ram.usagePercent}%)", isMonospace = true),
                            SpecRow("Available", FormatUtils.formatBytesBinary(hw.ram.availableBytes), isMonospace = true),
                            SpecRow("Threshold", FormatUtils.formatBytesBinary(hw.ram.thresholdBytes), isMonospace = true),
                            SpecRow("Low memory", if (hw.ram.lowMemory) "Yes" else "No", tone = if (hw.ram.lowMemory) StatusTone.WARNING else StatusTone.POSITIVE)
                        ),
                        onCopy = onCopy
                    )
                }
            }
        }

        item(key = "storage_section") {
            val st = snapshot.storage
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                MidnightSectionHeader("Storage", AppIcons.Lucide.HardDrive, palette.blue, BonnetMaterialShapes.Sunny)
                MidnightCard {
                    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp), contentAlignment = Alignment.Center) {
                        StorageCylinderGraphic(progress = st.internalUsagePercent / 100f, width = 92.dp, height = 86.dp)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    MidnightSpecRows(
                        rows = buildList {
                            add(SpecRow("Internal total", FormatUtils.formatStorageDecimal(st.internalTotalBytes), isMonospace = true))
                            add(SpecRow("Internal used", "${FormatUtils.formatStorageDecimal(st.internalUsedBytes)} (${st.internalUsagePercent}%)", isMonospace = true))
                            add(SpecRow("Available", FormatUtils.formatStorageDecimal(st.internalAvailableBytes), isMonospace = true))
                            st.externalVolumes.forEach { vol ->
                                add(SpecRow(vol.name, "${FormatUtils.formatStorageDecimal(vol.usedBytes)} / ${FormatUtils.formatStorageDecimal(vol.totalBytes)}", isMonospace = true))
                            }
                        },
                        onCopy = onCopy
                    )
                }
            }
        }

        item(key = "battery_section") {
            val b = snapshot.battery
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                MidnightSectionHeader("Battery", AppIcons.Lucide.Battery, palette.amber, BonnetMaterialShapes.Cookie4)
                MidnightCard {
                    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                        BatteryHorizontalGraphic(progress = (b.percentage ?: 0) / 100f, isCharging = b.isCharging, width = 148.dp, height = 66.dp)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    MidnightSpecRows(
                        rows = buildList {
                            add(SpecRow("Level", b.percentage?.let { "$it%" } ?: "Unavailable", isMonospace = true))
                            add(SpecRow("Status", b.chargingStatus))
                            add(SpecRow("Source", b.chargingSource))
                            b.technology?.let { add(SpecRow("Technology", it)) }
                            b.temperatureCelsius?.let { add(SpecRow("Temperature", FormatUtils.formatTemperature(it), isMonospace = true)) }
                            b.voltageMv?.let { add(SpecRow("Voltage", FormatUtils.formatVoltage(it), isMonospace = true)) }
                            add(SpecRow("Health", b.health))
                            b.capacityMah?.let { add(SpecRow("Capacity", String.format(Locale.US, "%.0f mAh", it), isMonospace = true)) }
                            b.cycleCount?.let { add(SpecRow("Cycle count", it.toString(), isMonospace = true)) }
                        },
                        onCopy = onCopy
                    )
                }
            }
        }

        item(key = "features_section") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                MidnightSectionHeader("Hardware features", AppIcons.Lucide.Sparkles, palette.amber, BonnetMaterialShapes.Clover4)
                MidnightCard {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        realFeatures.forEach { feat ->
                            Surface(
                                shape = MidnightPillShape,
                                color = palette.cardElevated,
                                border = BorderStroke(0.5.dp, palette.divider)
                            ) {
                                Text(
                                    text = feat,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.ink,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        item(key = "sensors_section") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                MidnightSectionHeader(
                    title = "Sensors",
                    icon = AppIcons.Outlined.Sensors,
                    iconTint = palette.lavender,
                    polygon = BonnetMaterialShapes.Cookie9,
                    trailingCount = filteredSensors.size.toString()
                )
                MidnightCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.cardElevated)
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(AppIcons.Lucide.Search, contentDescription = null, tint = palette.inkMuted, modifier = Modifier.size(16.dp))
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                            if (sensorQuery.isEmpty()) {
                                Text("Filter sensors...", style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
                            }
                            BasicTextField(
                                value = sensorQuery,
                                onValueChange = { sensorQuery = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodySmall.copy(color = palette.ink),
                                cursorBrush = SolidColor(palette.lavender),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (sensorQuery.isNotEmpty()) {
                            IconButton(onClick = { sensorQuery = "" }, modifier = Modifier.size(22.dp)) {
                                Icon(AppIcons.Lucide.X, contentDescription = "Clear", tint = palette.inkMuted, modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    filteredSensors.forEachIndexed { idx, s ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onCopy(s.displayName, "${s.vendor} · ${s.typeName}") }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MidnightIconTile(AppIcons.Outlined.Sensors, palette.lavender, size = 32.dp, iconSize = 15.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = s.displayName,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = s.vendor.ifBlank { s.typeName },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.inkMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = String.format(Locale.US, "%.2f mA", s.powerMa),
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = palette.inkMuted
                            )
                        }
                        if (idx < filteredSensors.lastIndex) {
                            HorizontalDivider(color = palette.divider)
                        }
                    }
                }
            }
        }

        item(key = "hardware_tests_shortcut") {
            MidnightCard(onClick = onOpenHardwareTests) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    MidnightIconTile(AppIcons.Lucide.Wrench, palette.amber, size = 44.dp, iconSize = 20.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Hardware Self-Tests & Live Graphs", style = MaterialTheme.typography.titleSmall, color = palette.ink)
                        Text("Dead pixel, multi-touch, mic/speaker, haptics & sensor plots", style = MaterialTheme.typography.labelSmall, color = palette.inkMuted)
                    }
                    Icon(AppIcons.Lucide.ChevronRight, contentDescription = null, tint = palette.inkMuted)
                }
            }
        }
    }
}

/**
 * Flagship System Tab — Full visual replica of Screenshots 3 & 5:
 * Hero Card, 2x2 quick info grid, Device, System (green Android banner),
 * Security & Access (4 squircle badges), Network (dual bars), Locale & Time (real analog clock!),
 * and App Analyzer shortcut.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MidnightSystemScreen(
    snapshot: DeviceDiagnosticsSnapshot,
    onOpenSystemDetail: () -> Unit,
    onOpenNetworkDetail: () -> Unit,
    onOpenAccess: () -> Unit = {},
    onOpenApps: () -> Unit = {},
    onCopy: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalMidnightPalette.current
    val context = LocalContext.current
    val fontScale = LocalDensity.current.fontScale
    val locale = remember { Locale.getDefault() }
    val timeZone = remember { TimeZone.getDefault() }
    val is24Hour = remember(context) { runCatching { DateFormat.is24HourFormat(context) }.getOrElse { true } }
    val currency = remember(locale) { runCatching { Currency.getInstance(locale).currencyCode }.getOrElse { "—" } }

    val rootGood = snapshot.access.root.rootAccessVerified == true
    val shizukuGood = snapshot.access.shizuku.state == ShizukuConnectionState.CONNECTED
    val adbEnabled = snapshot.access.adb.usbDebuggingEnabled == true

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("midnight_system_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "header") {
            MidnightTopHeader(
                model = snapshot.overview.model,
                subtitle = "${snapshot.overview.manufacturer} · Android ${snapshot.overview.androidVersion}"
            )
        }
        item(key = "hero") {
            MidnightHeroFromSnapshot(snapshot, chipIcon = AppIcons.Outlined.Android)
        }

        item(key = "quick_grid") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    QuickInfoTile(AppIcons.Outlined.Android, palette.lavender, "${snapshot.system.androidVersion} (API ${snapshot.system.apiLevel})", "Android", onClick = onOpenSystemDetail, modifier = Modifier.weight(1f))
                    QuickInfoTile(AppIcons.Lucide.Shield, palette.pink, snapshot.system.securityPatchLevel, "Security patch", onClick = onOpenSystemDetail, modifier = Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    QuickInfoTile(AppIcons.Lucide.Wifi, palette.amber, snapshot.connectivity.activeTransport, "Connection", onClick = onOpenNetworkDetail, modifier = Modifier.weight(1f))
                    QuickInfoTile(AppIcons.Lucide.FileText, palette.blue, snapshot.overview.cpuArchitecture, "Architecture", onClick = onOpenSystemDetail, modifier = Modifier.weight(1f))
                }
            }
        }

        item(key = "device_section") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                MidnightSectionHeader("Device", AppIcons.Outlined.PhoneAndroid, palette.blue, BonnetMaterialShapes.Cookie7)
                MidnightCard {
                    MidnightSpecRows(
                        rows = listOf(
                            SpecRow("Model", snapshot.overview.model),
                            SpecRow("Manufacturer", snapshot.system.manufacturer),
                            SpecRow("Codename", snapshot.overview.deviceName),
                            SpecRow("Hardware", snapshot.system.hardwareName, isMonospace = true),
                            SpecRow("Build ID", snapshot.system.buildId, isMonospace = true),
                            SpecRow("Bootloader", snapshot.system.bootloader, isMonospace = true)
                        ),
                        onCopy = onCopy
                    )
                }
            }
        }

        item(key = "system_section") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                MidnightSectionHeader("System", AppIcons.Outlined.Android, palette.green, BonnetMaterialShapes.Cookie9, onActionClick = onOpenSystemDetail)
                MidnightCard(onClick = onOpenSystemDetail) {
                    AndroidBannerRow(
                        androidVersion = snapshot.system.androidVersion,
                        apiLevel = snapshot.system.apiLevel,
                        securityPatch = snapshot.system.securityPatchLevel
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = palette.divider)
                    Spacer(modifier = Modifier.height(8.dp))
                    MidnightSpecRows(
                        rows = buildList {
                            add(SpecRow("Kernel", snapshot.system.kernelVersion, isMonospace = true))
                            add(SpecRow("Architecture", snapshot.system.architecture, isMonospace = true))
                            snapshot.system.playServicesVersion?.let { add(SpecRow("Play services", it, isMonospace = true)) }
                        },
                        onCopy = onCopy
                    )
                }
            }
        }

        item(key = "security_section") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                MidnightSectionHeader("Security & Access", AppIcons.Lucide.Shield, palette.amber, BonnetMaterialShapes.Clover4, onActionClick = onOpenAccess)
                MidnightCard(onClick = onOpenAccess) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        SecuritySquircleBadge("Root", AppIcons.Lucide.Shield, rootGood)
                        SecuritySquircleBadge("Shizuku", AppIcons.Lucide.Terminal, shizukuGood)
                        SecuritySquircleBadge("ADB", AppIcons.Outlined.Adb, adbEnabled)
                        SecuritySquircleBadge("Patch", AppIcons.Outlined.VerifiedUser, snapshot.system.securityPatchLevel.isNotBlank())
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = palette.divider)
                    Spacer(modifier = Modifier.height(8.dp))
                    MidnightSpecRows(
                        rows = listOf(
                            SpecRow("Root", snapshot.overview.rootSummary, tone = snapshot.overview.rootTone),
                            SpecRow("Shizuku", snapshot.overview.shizukuSummary, tone = snapshot.overview.shizukuTone),
                            SpecRow("ADB", snapshot.access.adb.statusHeadline, tone = snapshot.access.adb.statusTone)
                        ),
                        onCopy = onCopy
                    )
                }
            }
        }

        item(key = "network_section") {
            val c = snapshot.connectivity
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                MidnightSectionHeader("Network", AppIcons.Lucide.Wifi, palette.blue, BonnetMaterialShapes.Sunny, onActionClick = onOpenNetworkDetail)
                MidnightCard(onClick = onOpenNetworkDetail) {
                    NetworkDualBars(downFraction = 0.85f, upFraction = 0.55f)
                    Spacer(modifier = Modifier.height(14.dp))
                    MidnightSpecRows(
                        rows = buildList {
                            add(SpecRow("Connection", c.activeTransport))
                            c.wifiLinkSpeedMbps?.let { add(SpecRow("Link speed", "$it Mbps", isMonospace = true)) }
                            c.isMetered?.let { add(SpecRow("Metered", if (it) "Yes" else "No", tone = if (it) StatusTone.WARNING else StatusTone.POSITIVE)) }
                            add(SpecRow("VPN", if (c.isVpnActive) "On" else "Off", tone = if (c.isVpnActive) StatusTone.POSITIVE else StatusTone.NEUTRAL))
                            c.ipv4Address?.let { add(SpecRow("IPv4", it, isMonospace = true)) }
                        },
                        onCopy = onCopy
                    )
                }
            }
        }

        item(key = "locale_section") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                MidnightSectionHeader("Locale & time", AppIcons.Lucide.Clock, palette.amber, BonnetMaterialShapes.Cookie7)
                MidnightCard {
                    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp), contentAlignment = Alignment.Center) {
                        AnalogClockGraphic()
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    MidnightSpecRows(
                        rows = listOf(
                            SpecRow("Language", locale.displayName),
                            SpecRow("Timezone", timeZone.id),
                            SpecRow("Clock format", if (is24Hour) "24-hour" else "12-hour"),
                            SpecRow("Font scale", String.format(Locale.US, "%.2fx", fontScale), isMonospace = true),
                            SpecRow("Region", locale.displayCountry.ifBlank { "—" }),
                            SpecRow("Currency", currency, isMonospace = true)
                        ),
                        onCopy = onCopy
                    )
                }
            }
        }

        item(key = "apps_shortcut") {
            MidnightCard(onClick = onOpenApps) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    MidnightIconTile(AppIcons.Lucide.Package, palette.lavender, size = 44.dp, iconSize = 20.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Installed Apps & APK Analyzer", style = MaterialTheme.typography.titleSmall, color = palette.ink)
                        Text("Permissions, certificates & decompiler", style = MaterialTheme.typography.labelSmall, color = palette.inkMuted)
                    }
                    Icon(AppIcons.Lucide.ChevronRight, contentDescription = null, tint = palette.inkMuted)
                }
            }
        }
    }
}

@Composable
internal fun AndroidBannerRow(
    androidVersion: String,
    apiLevel: Int,
    securityPatch: String
) {
    val palette = LocalMidnightPalette.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = palette.green,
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
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Android $androidVersion (API $apiLevel)",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = palette.ink
            )
            Text(
                text = "Patched $securityPatch",
                style = MaterialTheme.typography.bodySmall,
                color = palette.inkMuted
            )
        }
    }
}

@Composable
internal fun ActivityModePillRow(
    selectedMode: ActivityChartMode,
    onSelectMode: (ActivityChartMode) -> Unit
) {
    val palette = LocalMidnightPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        ActivityChartMode.entries.forEach { mode ->
            val selected = mode == selectedMode
            val bg by animateColorAsState(
                targetValue = if (selected) palette.navPillActive else Color.Transparent,
                label = "activity_pill_bg"
            )
            val fg by animateColorAsState(
                targetValue = if (selected) palette.navPillOnActive else palette.navIconIdle,
                label = "activity_pill_fg"
            )
            Surface(
                modifier = Modifier
                    .clip(MidnightPillShape)
                    .clickable { onSelectMode(mode) },
                shape = MidnightPillShape,
                color = bg
            ) {
                Text(
                    text = mode.label,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = fg,
                    modifier = Modifier.padding(horizontal = 22.dp, vertical = 9.dp)
                )
            }
        }
    }
}

@Composable
private fun SecuritySquircleBadge(label: String, icon: ImageVector, active: Boolean) {
    val palette = LocalMidnightPalette.current
    val tint = if (active) palette.green else palette.inkMuted
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = tint.copy(alpha = if (active) 0.20f else 0.12f),
            modifier = Modifier.size(44.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(20.dp))
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (active) palette.ink else palette.inkMuted
        )
    }
}

@Composable
private fun QuickInfoTile(
    icon: ImageVector,
    iconTint: Color,
    value: String,
    label: String,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val palette = LocalMidnightPalette.current
    MidnightCard(modifier = modifier, onClick = onClick) {
        MidnightIconTile(icon, iconTint, size = 32.dp, iconSize = 16.dp)
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
            ),
            color = palette.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = palette.inkMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun QuickToolTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalMidnightPalette.current
    MidnightCard(modifier = modifier, padding = 14.dp, onClick = onClick) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MidnightIconTile(icon, tint, size = 36.dp, iconSize = 18.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = palette.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = palette.inkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun MiniIconStat(
    icon: ImageVector,
    tint: Color,
    value: String,
    label: String
) {
    val palette = LocalMidnightPalette.current
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        MidnightIconTile(icon, tint, size = 28.dp, iconSize = 14.dp)
        Column {
            Text(value, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"), color = palette.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp), color = palette.inkMuted, maxLines = 1)
        }
    }
}

@Composable
internal fun MidnightSpecRows(
    rows: List<SpecRow>,
    onCopy: (String, String) -> Unit
) {
    val palette = LocalMidnightPalette.current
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
                color = palette.inkMuted,
                modifier = Modifier.padding(end = 12.dp)
            )
            when (row.tone) {
                StatusTone.POSITIVE -> MidnightStatusBadge(text = row.value, positive = true)
                else -> Text(
                    text = row.value,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = palette.ink,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (idx < rows.lastIndex) {
            HorizontalDivider(color = palette.divider)
        }
    }
}
