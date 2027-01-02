package com.example.ui.screens

import android.os.SystemClock
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ChartTimeRange
import com.example.model.CpuInfo
import com.example.model.DeviceDiagnosticsSnapshot
import com.example.model.SpecRow
import com.example.model.TelemetrySample
import com.example.model.formatRateFull
import com.example.model.formatUptimeString
import com.example.ui.components.BeszelBadge
import com.example.ui.components.BeszelCard
import com.example.ui.components.BeszelChartCard
import com.example.ui.components.BeszelChartSeries
import com.example.ui.components.BeszelFooterRepoLink
import com.example.ui.components.BeszelIndicatorDot
import com.example.ui.components.BeszelMeterBar
import com.example.ui.components.BeszelOutlineButton
import com.example.ui.components.BeszelSeparatorVertical
import com.example.ui.components.BeszelTabTrigger
import com.example.ui.components.BeszelTabsList
import com.example.ui.components.BeszelTimeSeriesChart
import com.example.ui.components.ExpressiveSpecGroup
import com.example.ui.components.StatusPill
import com.example.ui.theme.AppIcons
import com.example.ui.theme.BeszelRadius
import com.example.ui.theme.LocalBeszelChartColors
import com.example.util.FormatUtils
import java.util.Locale

enum class BeszelSystemTab(val label: String) {
    CORE("Core"),
    NETWORK("Network"),
    DISK("Disk"),
    GPU("GPU"),
    SYSTEM("System"),
    ACCESS("Access")
}

private enum class BeszelDisplayMode { DEFAULT, TABS }

/**
 * Exact 1:1 replica of Beszel's `routes/system.tsx` + `info-bar.tsx` + `chart-card.tsx` + `cpu-sheet.tsx`.
 * Uses real live-polled [TelemetrySample] time-series charts with Y/X axes, dashed gridlines,
 * centered swatch legends, isolated dots, and touch crosshair tooltips.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BeszelSystemScreen(
    snapshot: DeviceDiagnosticsSnapshot,
    telemetryHistory: List<TelemetrySample>,
    isWideLayout: Boolean = false,
    initialTab: BeszelSystemTab = BeszelSystemTab.CORE,
    startTabbed: Boolean = false,
    onCopy: (String, String) -> Unit,
    onRefresh: () -> Unit,
    onNavigateApps: () -> Unit,
    onNavigateSpeedTest: () -> Unit,
    onNavigateAtlas: () -> Unit,
    onNavigateAccess: () -> Unit,
    onNavigateHardware: () -> Unit,
    onNavigateSystem: () -> Unit,
    onExportPdf: () -> Unit,
    onOpenGitHub: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val chartColors = LocalBeszelChartColors.current
    var selectedRange by rememberSaveable { mutableStateOf(ChartTimeRange.FIVE_MIN) }
    var displayMode by rememberSaveable {
        mutableStateOf(if (startTabbed) BeszelDisplayMode.TABS else BeszelDisplayMode.DEFAULT)
    }
    var activeTab by rememberSaveable { mutableStateOf(initialTab) }
    var memoryAsPercent by rememberSaveable { mutableStateOf(false) }
    var showCpuCoresSheet by rememberSaveable { mutableStateOf(false) }

    val filteredHistory = remember(telemetryHistory, selectedRange) {
        if (selectedRange == ChartTimeRange.ALL || telemetryHistory.isEmpty()) {
            telemetryHistory
        } else {
            val cutoff = telemetryHistory.last().timestampMillis - selectedRange.durationMillis
            telemetryHistory.filter { it.timestampMillis >= cutoff }.ifEmpty { telemetryHistory.takeLast(1) }
        }
    }
    val timestamps = remember(filteredHistory) { filteredHistory.map { it.timestampMillis } }
    val uptimeMs = telemetryHistory.lastOrNull()?.uptimeMillis?.takeIf { it > 0L }
        ?: runCatching { SystemClock.elapsedRealtime() }.getOrElse { 0L }

    if (showCpuCoresSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showCpuCoresSheet = false },
            sheetState = sheetState,
            containerColor = scheme.surfaceContainerLow,
            shape = RoundedCornerShape(topStart = BeszelRadius.Card, topEnd = BeszelRadius.Card)
        ) {
            BeszelCpuCoresSheetContent(
                cpu = snapshot.hardware.cpu,
                history = filteredHistory
            )
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .testTag("beszel_system_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Exact Beszel InfoBar Card
        item(key = "info_bar") {
            BeszelInfoBarCard(
                snapshot = snapshot,
                uptimeMs = uptimeMs,
                selectedRange = selectedRange,
                onSelectRange = { selectedRange = it },
                displayMode = displayMode,
                onToggleDisplayMode = {
                    displayMode = if (displayMode == BeszelDisplayMode.DEFAULT) {
                        BeszelDisplayMode.TABS
                    } else {
                        BeszelDisplayMode.DEFAULT
                    }
                },
                onRefresh = onRefresh,
                onNavigateApps = onNavigateApps,
                onNavigateSpeedTest = onNavigateSpeedTest,
                onNavigateAtlas = onNavigateAtlas,
                onExportPdf = onExportPdf,
                onCopySummary = {
                    val summary = "${snapshot.overview.manufacturer} ${snapshot.overview.model} · Android ${snapshot.overview.androidVersion} · RAM ${snapshot.overview.ramUsagePercent}% · Disk ${snapshot.overview.internalStoragePercent}%"
                    onCopy("Device Summary", summary)
                }
            )
        }

        // Exact Beszel TabsList when in Tabbed mode
        if (displayMode == BeszelDisplayMode.TABS) {
            item(key = "tabs_bar") {
                BeszelTabsList {
                    BeszelSystemTab.entries.forEach { tab ->
                        val icon = when (tab) {
                            BeszelSystemTab.CORE -> AppIcons.Lucide.Cpu
                            BeszelSystemTab.NETWORK -> AppIcons.Lucide.Network
                            BeszelSystemTab.DISK -> AppIcons.Lucide.HardDrive
                            BeszelSystemTab.GPU -> AppIcons.Lucide.Layers
                            BeszelSystemTab.SYSTEM -> AppIcons.Lucide.SquareTerminal
                            BeszelSystemTab.ACCESS -> AppIcons.Lucide.Shield
                        }
                        BeszelTabTrigger(
                            label = tab.label,
                            icon = icon,
                            selected = activeTab == tab,
                            onClick = { activeTab = tab },
                            modifier = Modifier.testTag("beszel_tab_${tab.name.lowercase()}")
                        )
                    }
                }
            }
        }

        // Chart Cards (stacked in Default mode or filtered in Tabs mode)
        val showCore = displayMode == BeszelDisplayMode.DEFAULT || activeTab == BeszelSystemTab.CORE
        val showNet = displayMode == BeszelDisplayMode.DEFAULT || activeTab == BeszelSystemTab.NETWORK
        val showDisk = displayMode == BeszelDisplayMode.DEFAULT || activeTab == BeszelSystemTab.DISK
        val showGpu = displayMode == BeszelDisplayMode.DEFAULT || activeTab == BeszelSystemTab.GPU
        val showSys = displayMode == BeszelDisplayMode.DEFAULT || activeTab == BeszelSystemTab.SYSTEM
        val showAccess = displayMode == BeszelDisplayMode.DEFAULT || activeTab == BeszelSystemTab.ACCESS

        if (showCore) {
            item(key = "chart_cpu") {
                CpuChartCard(
                    timestamps = timestamps,
                    history = filteredHistory,
                    coreCount = snapshot.hardware.cpu.coreCount,
                    onOpenCoresSheet = { showCpuCoresSheet = true }
                )
            }
            item(key = "chart_memory") {
                MemoryChartCard(
                    timestamps = timestamps,
                    history = filteredHistory,
                    totalBytes = snapshot.hardware.ram.totalBytes,
                    asPercent = memoryAsPercent,
                    onToggleUnit = { memoryAsPercent = !memoryAsPercent }
                )
            }
            item(key = "chart_temp") {
                TemperatureChartCard(
                    timestamps = timestamps,
                    history = filteredHistory,
                    currentTemp = snapshot.battery.temperatureCelsius
                )
            }
            item(key = "chart_battery") {
                BatteryChartCard(
                    timestamps = timestamps,
                    history = filteredHistory,
                    chargingStatus = snapshot.battery.chargingStatus
                )
            }
        }

        if (showDisk) {
            item(key = "chart_disk") {
                DiskChartCard(
                    timestamps = timestamps,
                    history = filteredHistory,
                    snapshot = snapshot
                )
            }
            item(key = "disk_volumes_table") {
                StorageVolumesTableCard(snapshot = snapshot, onCopy = onCopy)
            }
        }

        if (showNet) {
            item(key = "chart_bandwidth") {
                BandwidthChartCard(
                    timestamps = timestamps,
                    history = filteredHistory,
                    onOpenSpeedTest = onNavigateSpeedTest
                )
            }
            if (snapshot.connectivity.wifiConnected || filteredHistory.any { it.wifiRssiDbm != null }) {
                item(key = "chart_wifi") {
                    WifiSignalChartCard(
                        timestamps = timestamps,
                        history = filteredHistory,
                        currentRssi = snapshot.connectivity.wifiRssiDbm
                    )
                }
            }
            item(key = "network_specs") {
                val c = snapshot.connectivity
                BeszelCard(contentPadding = PaddingValues(16.dp)) {
                    Text(
                        text = "Network Interfaces",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = scheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${c.activeTransport} · ${c.connectionStatus}",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    ExpressiveSpecGroup(
                        rows = buildList {
                            add(SpecRow("Transport", c.activeTransport))
                            c.wifiStandard?.let { add(SpecRow("Wi-Fi Standard", it)) }
                            c.wifiLinkSpeedMbps?.let { add(SpecRow("Link Speed", "$it Mbps", isMonospace = true)) }
                            c.wifiFrequencyMhz?.let { add(SpecRow("Frequency", "$it MHz", isMonospace = true)) }
                            c.wifiRssiDbm?.let { add(SpecRow("Signal Strength", "$it dBm", isMonospace = true)) }
                            c.ipv4Address?.let { add(SpecRow("IPv4 Address", it, isMonospace = true)) }
                            c.ipv6Address?.let { add(SpecRow("IPv6 Address", it, isMonospace = true)) }
                            add(SpecRow("VPN Active", if (c.isVpnActive) "Yes" else "No"))
                        },
                        onCopy = onCopy
                    )
                }
            }
        }

        if (showGpu) {
            item(key = "gpu_display_card") {
                val gpu = snapshot.hardware.gpu
                val display = snapshot.hardware.display
                BeszelCard(contentPadding = PaddingValues(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "GPU & Display",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = scheme.onSurface
                            )
                            Text(
                                text = gpu.renderer,
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BeszelOutlineButton(
                            onClick = onNavigateHardware,
                            label = "Full Specs",
                            trailingIcon = AppIcons.Lucide.ChevronRight
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    ExpressiveSpecGroup(
                        rows = listOf(
                            SpecRow("GPU Vendor", gpu.vendor),
                            SpecRow("OpenGL ES", gpu.openGlEsVersion, isMonospace = true),
                            SpecRow("Vulkan", if (gpu.vulkanSupported) gpu.vulkanLevel ?: "Supported" else "Not Supported"),
                            SpecRow("Resolution", display.resolutionPx, isMonospace = true),
                            SpecRow("Refresh Rate", FormatUtils.formatRefreshRate(display.refreshRateHz), isMonospace = true),
                            SpecRow("Density", "${display.densityDpi} dpi (${display.densityBucket})", isMonospace = true)
                        ),
                        onCopy = onCopy
                    )
                }
            }
        }

        if (showSys) {
            item(key = "system_details_card") {
                BeszelCard(contentPadding = PaddingValues(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "System & Services",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = scheme.onSurface
                            )
                            Text(
                                text = "Android ${snapshot.system.androidVersion} · API ${snapshot.system.apiLevel}",
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            BeszelOutlineButton(
                                onClick = onNavigateApps,
                                leadingIcon = AppIcons.Lucide.Package,
                                label = "Apps"
                            )
                            BeszelOutlineButton(
                                onClick = onNavigateSystem,
                                label = "All"
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    ExpressiveSpecGroup(
                        rows = listOf(
                            SpecRow("Manufacturer", snapshot.system.manufacturer),
                            SpecRow("Model", snapshot.overview.model),
                            SpecRow("Build ID", snapshot.system.buildId, isMonospace = true),
                            SpecRow("Security Patch", snapshot.system.securityPatchLevel, isMonospace = true),
                            SpecRow("Kernel Version", snapshot.system.kernelVersion, isMonospace = true),
                            SpecRow("Bootloader", snapshot.system.bootloader, isMonospace = true),
                            SpecRow("Architecture", snapshot.system.architecture, isMonospace = true)
                        ),
                        onCopy = onCopy
                    )
                }
            }
        }

        if (showAccess) {
            item(key = "access_summary_card") {
                BeszelCard(contentPadding = PaddingValues(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "System Access",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = scheme.onSurface
                            )
                            Text(
                                text = "Root, Shizuku, and ADB authorization status",
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant
                            )
                        }
                        BeszelOutlineButton(
                            onClick = onNavigateAccess,
                            label = "Manage",
                            trailingIcon = AppIcons.Lucide.ChevronRight
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(BeszelRadius.Inner))
                                .clickable(onClick = onNavigateAccess),
                            shape = RoundedCornerShape(BeszelRadius.Inner),
                            color = scheme.surfaceContainerHigh.copy(alpha = 0.4f),
                            border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.72f))
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = AppIcons.Lucide.Shield,
                                        contentDescription = null,
                                        tint = scheme.onSurfaceVariant,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text("Root", style = MaterialTheme.typography.labelLarge)
                                }
                                StatusPill(text = snapshot.overview.rootSummary, tone = snapshot.overview.rootTone)
                            }
                        }
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(BeszelRadius.Inner))
                                .clickable(onClick = onNavigateAccess),
                            shape = RoundedCornerShape(BeszelRadius.Inner),
                            color = scheme.surfaceContainerHigh.copy(alpha = 0.4f),
                            border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.72f))
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = AppIcons.Lucide.Terminal,
                                        contentDescription = null,
                                        tint = scheme.onSurfaceVariant,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text("Shizuku", style = MaterialTheme.typography.labelLarge)
                                }
                                StatusPill(text = snapshot.overview.shizukuSummary, tone = snapshot.overview.shizukuTone)
                            }
                        }
                    }
                }
            }
        }

        item(key = "footer") {
            BeszelFooterRepoLink(onOpenGitHub = onOpenGitHub)
        }
    }
}

/**
 * Exact 1:1 replica of `components/routes/system/info-bar.tsx`.
 */
@Composable
private fun BeszelInfoBarCard(
    snapshot: DeviceDiagnosticsSnapshot,
    uptimeMs: Long,
    selectedRange: ChartTimeRange,
    onSelectRange: (ChartTimeRange) -> Unit,
    displayMode: BeszelDisplayMode,
    onToggleDisplayMode: () -> Unit,
    onRefresh: () -> Unit,
    onNavigateApps: () -> Unit,
    onNavigateSpeedTest: () -> Unit,
    onNavigateAtlas: () -> Unit,
    onExportPdf: () -> Unit,
    onCopySummary: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val chartColors = LocalBeszelChartColors.current
    var rangeMenuOpen by remember { mutableStateOf(false) }
    var actionsMenuOpen by remember { mutableStateOf(false) }
    val cpuLabel = snapshot.hardware.cpu.socModel?.takeIf { it.isNotBlank() }
        ?: snapshot.hardware.cpu.processorModel

    BeszelCard(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp)) {
        // Name + tags row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = snapshot.overview.model,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontSize = 24.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.4).sp
                ),
                color = scheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            BeszelBadge(text = snapshot.overview.cpuArchitecture)
        }

        // Scrollable single-row metadata strip with pulsing green dot + vertical pipe separators
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                BeszelIndicatorDot(color = chartColors.meterGood, size = 10.dp, pulse = true)
                Text(
                    text = "Up",
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurface
                )
            }
            InfoBarItem(AppIcons.Lucide.Globe, snapshot.overview.manufacturer)
            if (snapshot.overview.deviceName != snapshot.overview.model) {
                InfoBarItem(AppIcons.Lucide.Monitor, snapshot.overview.deviceName)
            }
            InfoBarItem(AppIcons.Lucide.Clock, formatUptimeString(uptimeMs))
            InfoBarItem(AppIcons.Outlined.Android, "Android ${snapshot.overview.androidVersion}")
            InfoBarItem(AppIcons.Lucide.Cpu, "$cpuLabel (${snapshot.hardware.cpu.coreCount}C)")
            InfoBarItem(
                AppIcons.Lucide.MemoryStick,
                FormatUtils.formatBytesBinary(snapshot.hardware.ram.totalBytes)
            )
        }

        // Controls row matching `ChartTimeSelect` + `ViewMenu` + `ActionsButton`
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(modifier = Modifier.weight(1f)) {
                BeszelOutlineButton(
                    onClick = { rangeMenuOpen = true },
                    leadingIcon = AppIcons.Lucide.Clock,
                    trailingIcon = AppIcons.Lucide.ChevronDown,
                    label = selectedRange.label,
                    modifier = Modifier.fillMaxWidth()
                )
                DropdownMenu(
                    expanded = rangeMenuOpen,
                    onDismissRequest = { rangeMenuOpen = false },
                    modifier = Modifier
                        .background(scheme.surfaceContainerLow)
                        .border(1.dp, scheme.outlineVariant.copy(alpha = 0.8f), RoundedCornerShape(BeszelRadius.Inner))
                ) {
                    ChartTimeRange.entries.forEach { range ->
                        DropdownMenuItem(
                            text = { Text(range.label) },
                            onClick = {
                                onSelectRange(range)
                                rangeMenuOpen = false
                            }
                        )
                    }
                }
            }

            BeszelOutlineButton(
                onClick = onToggleDisplayMode,
                leadingIcon = if (displayMode == BeszelDisplayMode.DEFAULT) {
                    AppIcons.Lucide.LayoutGrid
                } else {
                    AppIcons.Lucide.LayoutList
                },
                label = if (displayMode == BeszelDisplayMode.DEFAULT) "Tabs" else "Stack",
                modifier = Modifier.testTag("beszel_view_mode_toggle")
            )

            Box {
                BeszelOutlineButton(
                    onClick = { actionsMenuOpen = true },
                    leadingIcon = AppIcons.Lucide.MoreHorizontal,
                    contentDescription = "System actions"
                )
                DropdownMenu(
                    expanded = actionsMenuOpen,
                    onDismissRequest = { actionsMenuOpen = false },
                    modifier = Modifier
                        .widthIn(min = 185.dp)
                        .background(scheme.surfaceContainerLow)
                        .border(1.dp, scheme.outlineVariant.copy(alpha = 0.8f), RoundedCornerShape(BeszelRadius.Inner))
                ) {
                    DropdownMenuItem(text = { Text("Refresh Telemetry") }, onClick = { actionsMenuOpen = false; onRefresh() })
                    DropdownMenuItem(text = { Text("Copy Summary") }, onClick = { actionsMenuOpen = false; onCopySummary() })
                    HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.6f))
                    DropdownMenuItem(text = { Text("App Analyzer") }, onClick = { actionsMenuOpen = false; onNavigateApps() })
                    DropdownMenuItem(text = { Text("Speed Test") }, onClick = { actionsMenuOpen = false; onNavigateSpeedTest() })
                    DropdownMenuItem(text = { Text("Atlas AI") }, onClick = { actionsMenuOpen = false; onNavigateAtlas() })
                    DropdownMenuItem(text = { Text("Export PDF") }, onClick = { actionsMenuOpen = false; onExportPdf() })
                }
            }
        }
    }
}

@Composable
private fun InfoBarItem(icon: ImageVector, value: String) {
    BeszelSeparatorVertical(height = 15.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(15.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = 13.5.sp,
                fontFeatureSettings = "tnum"
            ),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
    }
}

@Composable
private fun CpuChartCard(
    timestamps: List<Long>,
    history: List<TelemetrySample>,
    coreCount: Int,
    onOpenCoresSheet: () -> Unit
) {
    val chartColors = LocalBeszelChartColors.current
    val values = remember(history) { history.map { it.cpuUsagePercent } }
    BeszelChartCard(
        title = "CPU Usage",
        description = "Average clock-scaled CPU utilization ($coreCount cores)",
        cornerEl = {
            BeszelOutlineButton(
                onClick = onOpenCoresSheet,
                leadingIcon = AppIcons.Lucide.Cpu,
                label = "Cores",
                modifier = Modifier.testTag("beszel_cpu_cores_button")
            )
        }
    ) {
        BeszelTimeSeriesChart(
            timestamps = timestamps,
            series = listOf(
                BeszelChartSeries(
                    label = "CPU Usage",
                    color = chartColors.chart1,
                    values = values,
                    fillOpacity = 0.36f
                )
            ),
            minY = 0f,
            maxY = 100f,
            yTickFormatter = { "${it.toInt()}%" },
            tooltipFormatter = { String.format(Locale.US, "%.1f%%", it) }
        )
    }
}

@Composable
private fun MemoryChartCard(
    timestamps: List<Long>,
    history: List<TelemetrySample>,
    totalBytes: Long,
    asPercent: Boolean,
    onToggleUnit: () -> Unit
) {
    val chartColors = LocalBeszelChartColors.current
    val usedValues = remember(history, asPercent) {
        history.map { s ->
            if (asPercent) s.ramPercent else s.ramUsedBytes / (1024f * 1024f * 1024f)
        }
    }
    val totalGb = (totalBytes / (1024f * 1024f * 1024f)).coerceAtLeast(1f)
    BeszelChartCard(
        title = "Memory Usage",
        description = "Precise utilization at the recorded time",
        cornerEl = {
            BeszelOutlineButton(
                onClick = onToggleUnit,
                label = if (asPercent) "%" else "GB"
            )
        }
    ) {
        BeszelTimeSeriesChart(
            timestamps = timestamps,
            series = listOf(
                BeszelChartSeries(
                    label = "Used",
                    color = chartColors.chart2,
                    values = usedValues,
                    fillOpacity = 0.38f
                )
            ),
            minY = 0f,
            maxY = if (asPercent) 100f else totalGb,
            yTickFormatter = { v ->
                if (asPercent) "${v.toInt()}%"
                else String.format(Locale.US, "%.1f GB", v)
            },
            tooltipFormatter = { v ->
                if (asPercent) String.format(Locale.US, "%.1f%%", v)
                else String.format(Locale.US, "%.2f GB", v)
            }
        )
    }
}

@Composable
private fun DiskChartCard(
    timestamps: List<Long>,
    history: List<TelemetrySample>,
    snapshot: DeviceDiagnosticsSnapshot
) {
    val chartColors = LocalBeszelChartColors.current
    val diskValues = remember(history) { history.map { it.diskPercent } }
    BeszelChartCard(
        title = "Disk Usage",
        description = "${FormatUtils.formatStorageDecimal(snapshot.storage.internalUsedBytes)} / ${FormatUtils.formatStorageDecimal(snapshot.storage.internalTotalBytes)} internal storage"
    ) {
        BeszelTimeSeriesChart(
            timestamps = timestamps,
            series = listOf(
                BeszelChartSeries(
                    label = "Used",
                    color = chartColors.chart1,
                    values = diskValues,
                    fillOpacity = 0.36f
                )
            ),
            minY = 0f,
            maxY = 100f,
            yTickFormatter = { "${it.toInt()}%" },
            tooltipFormatter = { String.format(Locale.US, "%.1f%%", it) }
        )
    }
}

@Composable
private fun StorageVolumesTableCard(
    snapshot: DeviceDiagnosticsSnapshot,
    onCopy: (String, String) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val chartColors = LocalBeszelChartColors.current
    BeszelCard(contentPadding = PaddingValues(16.dp)) {
        Text(
            text = "Storage Volumes",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = scheme.onSurface
        )
        Spacer(modifier = Modifier.height(10.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(BeszelRadius.Inner))
                .border(1.dp, scheme.outlineVariant.copy(alpha = 0.8f), RoundedCornerShape(BeszelRadius.Inner))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(chartColors.tableHeader)
                    .padding(horizontal = 12.dp, vertical = 9.dp)
            ) {
                Text("Volume", style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                Text("Usage", style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant, modifier = Modifier.weight(1.2f))
            }
            HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.7f))
            VolumeRow("Internal", snapshot.storage.internalUsagePercent.toFloat())
            snapshot.storage.externalVolumes.forEach { vol ->
                HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.55f))
                VolumeRow(vol.name, vol.usagePercent.toFloat())
            }
        }
    }
}

@Composable
private fun VolumeRow(name: String, percent: Float) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = name,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Box(modifier = Modifier.weight(1.2f)) {
            BeszelMeterBar(percent = percent, barHeight = 12.dp)
        }
    }
}

@Composable
private fun BandwidthChartCard(
    timestamps: List<Long>,
    history: List<TelemetrySample>,
    onOpenSpeedTest: () -> Unit
) {
    val chartColors = LocalBeszelChartColors.current
    val sent = remember(history) { history.map { it.txBytesPerSec } }
    val recv = remember(history) { history.map { it.rxBytesPerSec } }
    BeszelChartCard(
        title = "Bandwidth",
        description = "Live network throughput across active interfaces",
        cornerEl = {
            BeszelOutlineButton(
                onClick = onOpenSpeedTest,
                leadingIcon = AppIcons.Lucide.Gauge,
                label = "Speed Test"
            )
        }
    ) {
        BeszelTimeSeriesChart(
            timestamps = timestamps,
            series = listOf(
                BeszelChartSeries(label = "Sent", color = chartColors.chart5, values = sent, fillOpacity = 0.2f),
                BeszelChartSeries(label = "Received", color = chartColors.chart2, values = recv, fillOpacity = 0.2f)
            ),
            minY = 0f,
            maxY = null,
            showTotal = true,
            yTickFormatter = { v -> formatRateFull(v).replace("/s", "") },
            tooltipFormatter = { v -> formatRateFull(v) }
        )
    }
}

@Composable
private fun TemperatureChartCard(
    timestamps: List<Long>,
    history: List<TelemetrySample>,
    currentTemp: Float?
) {
    val chartColors = LocalBeszelChartColors.current
    val temps = remember(history) { history.map { it.batteryTempCelsius } }
    BeszelChartCard(
        title = "Temperature",
        description = if (currentTemp != null) {
            "Thermal sensor reading · Current ${String.format(Locale.US, "%.1f °C", currentTemp)}"
        } else {
            "Thermal sensor readings"
        }
    ) {
        BeszelTimeSeriesChart(
            timestamps = timestamps,
            series = listOf(
                BeszelChartSeries(
                    label = "Battery",
                    color = chartColors.chart5,
                    values = temps,
                    isLineOnly = true
                )
            ),
            minY = 15f,
            maxY = 60f,
            yTickFormatter = { "${it.toInt()}°C" },
            tooltipFormatter = { String.format(Locale.US, "%.1f °C", it) },
            emptyMessage = "Temperature sensor unavailable"
        )
    }
}

@Composable
private fun BatteryChartCard(
    timestamps: List<Long>,
    history: List<TelemetrySample>,
    chargingStatus: String
) {
    val chartColors = LocalBeszelChartColors.current
    val vals = remember(history) { history.map { it.batteryPercent } }
    BeszelChartCard(
        title = "Battery",
        description = "Current state: $chargingStatus"
    ) {
        BeszelTimeSeriesChart(
            timestamps = timestamps,
            series = listOf(
                BeszelChartSeries(
                    label = "Charge",
                    color = chartColors.chart1,
                    values = vals,
                    fillOpacity = 0.35f
                )
            ),
            minY = 0f,
            maxY = 100f,
            yTickFormatter = { "${it.toInt()}%" },
            tooltipFormatter = { "${it.toInt()}%" }
        )
    }
}

@Composable
private fun WifiSignalChartCard(
    timestamps: List<Long>,
    history: List<TelemetrySample>,
    currentRssi: Int?
) {
    val chartColors = LocalBeszelChartColors.current
    val vals = remember(history) { history.map { it.wifiRssiDbm?.toFloat() } }
    BeszelChartCard(
        title = "Wi-Fi Signal",
        description = currentRssi?.let { "Current RSSI: $it dBm" } ?: "Wi-Fi RSSI signal strength"
    ) {
        BeszelTimeSeriesChart(
            timestamps = timestamps,
            series = listOf(
                BeszelChartSeries(
                    label = "RSSI",
                    color = chartColors.chart4,
                    values = vals,
                    isLineOnly = true
                )
            ),
            minY = -100f,
            maxY = -20f,
            yTickFormatter = { "${it.toInt()} dBm" },
            tooltipFormatter = { "${it.toInt()} dBm" }
        )
    }
}

/**
 * Replica of Beszel's `CpuCoresSheet` modal drawer (`system/cpu-sheet.tsx`).
 */
@Composable
private fun BeszelCpuCoresSheetContent(
    cpu: CpuInfo,
    history: List<TelemetrySample>
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "CPU Cores",
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
            color = scheme.onSurface
        )
        Text(
            text = "${cpu.socModel ?: cpu.processorModel} · ${cpu.coreCount} cores · ${cpu.architecture}",
            style = MaterialTheme.typography.bodySmall,
            color = scheme.onSurfaceVariant
        )
        HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.7f))

        if (cpu.coreFrequencies.isEmpty()) {
            Text(
                text = "Per-core frequency scaling is restricted on this device.",
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant
            )
        } else {
            cpu.coreFrequencies.forEachIndexed { idx, core ->
                val cur = core.currentKHz
                val max = core.maxKHz
                val pct = if (cur != null && max != null && max > 0L) {
                    ((cur.toFloat() / max.toFloat()) * 100f).coerceIn(0f, 100f)
                } else {
                    history.lastOrNull()?.corePercents?.getOrNull(idx) ?: 0f
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Core ${core.coreIndex}",
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        color = scheme.onSurfaceVariant,
                        modifier = Modifier.width(56.dp)
                    )
                    Box(modifier = Modifier.weight(1f)) {
                        BeszelMeterBar(percent = pct, barHeight = 12.dp)
                    }
                    Text(
                        text = FormatUtils.formatFrequencyKHz(cur),
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = scheme.onSurfaceVariant,
                        modifier = Modifier.width(70.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
    }
}
