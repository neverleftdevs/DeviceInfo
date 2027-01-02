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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.model.DeviceDiagnosticsSnapshot
import com.example.model.TelemetrySample
import com.example.model.computeCpuUsageFromClocks
import com.example.model.formatRateCompact
import com.example.model.formatUptimeString
import com.example.ui.components.BeszelBadge
import com.example.ui.components.BeszelCard
import com.example.ui.components.BeszelFilterInput
import com.example.ui.components.BeszelFooterRepoLink
import com.example.ui.components.BeszelIndicatorDot
import com.example.ui.components.BeszelMeterBar
import com.example.ui.components.BeszelOutlineButton
import com.example.ui.theme.AppIcons
import com.example.ui.theme.BeszelRadius
import com.example.ui.theme.LocalBeszelChartColors
import java.util.Locale

private enum class SystemsViewMode { GRID, TABLE }
private enum class SystemsStatusFilter(val label: String) {
    ALL("All Systems"),
    UP("Up (1)"),
    DOWN("Down (0)"),
    PAUSED("Paused (0)")
}

/**
 * Exact 1:1 replica of Beszel's `home.tsx` + `systems-table.tsx` ("All Systems").
 * Defaults to Grid view on compact phones (matching Beszel's `window.innerWidth < 1024 ? "grid" : "table"`),
 * and supports instant switching to the full horizontally scrollable Beszel Table view.
 */
@Composable
fun BeszelHomeScreen(
    snapshot: DeviceDiagnosticsSnapshot,
    telemetryHistory: List<TelemetrySample>,
    isWideLayout: Boolean = false,
    onOpenSystemDetail: () -> Unit,
    onOpenApps: () -> Unit,
    onOpenSpeedTest: () -> Unit,
    onOpenAtlas: () -> Unit,
    onOpenAccess: () -> Unit,
    onExportPdf: () -> Unit,
    onRefresh: () -> Unit,
    onOpenGitHub: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val chartColors = LocalBeszelChartColors.current
    var filterQuery by rememberSaveable { mutableStateOf("") }
    var viewMode by rememberSaveable {
        mutableStateOf(if (isWideLayout) SystemsViewMode.TABLE else SystemsViewMode.GRID)
    }
    var statusFilter by rememberSaveable { mutableStateOf(SystemsStatusFilter.ALL) }
    var settingsMenuOpen by remember { mutableStateOf(false) }

    val latestSample = telemetryHistory.lastOrNull()
    val cpuPct = remember(snapshot.hardware.cpu, latestSample) {
        latestSample?.cpuUsagePercent ?: computeCpuUsageFromClocks(snapshot.hardware.cpu).first
    }
    val memPct = snapshot.hardware.ram.usagePercent.toFloat()
    val diskPct = snapshot.storage.internalUsagePercent.toFloat()
    val txRate = latestSample?.txBytesPerSec ?: 0f
    val rxRate = latestSample?.rxBytesPerSec ?: 0f
    val tempC = snapshot.battery.temperatureCelsius
    val batPct = snapshot.battery.percentage
    val uptimeMs = latestSample?.uptimeMillis?.takeIf { it > 0L }
        ?: runCatching { SystemClock.elapsedRealtime() }.getOrElse { 0L }

    val systemMatchesFilter = remember(filterQuery, statusFilter, snapshot) {
        val statusOk = statusFilter == SystemsStatusFilter.ALL || statusFilter == SystemsStatusFilter.UP
        if (!statusOk) return@remember false
        val q = filterQuery.trim().lowercase(Locale.US)
        if (q.isEmpty()) true else {
            listOf(
                snapshot.overview.model,
                snapshot.overview.manufacturer,
                snapshot.overview.deviceName,
                "android ${snapshot.overview.androidVersion}",
                snapshot.overview.cpuArchitecture,
                "up"
            ).any { it.lowercase(Locale.US).contains(q) }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .testTag("beszel_home_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
    ) {
        item(key = "all_systems_card") {
            BeszelCard(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 20.dp)
            ) {
                // CardHeader matching systems-table.tsx
                Text(
                    text = "All Systems",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontSize = 23.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.4).sp
                    ),
                    color = scheme.onSurface
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Click on a system to view more information.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Filter + View settings toolbar row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BeszelFilterInput(
                        value = filterQuery,
                        onValueChange = { filterQuery = it },
                        placeholder = "Filter...",
                        modifier = Modifier
                            .weight(1f)
                            .testTag("beszel_home_filter")
                    )

                    Box {
                        BeszelOutlineButton(
                            onClick = { settingsMenuOpen = true },
                            leadingIcon = AppIcons.Lucide.SlidersHorizontal,
                            contentDescription = "Table view settings",
                            modifier = Modifier.testTag("beszel_home_view_menu")
                        )

                        DropdownMenu(
                            expanded = settingsMenuOpen,
                            onDismissRequest = { settingsMenuOpen = false },
                            modifier = Modifier
                                .widthIn(min = 190.dp)
                                .background(scheme.surfaceContainerLow)
                                .border(
                                    1.dp,
                                    scheme.outlineVariant.copy(alpha = 0.8f),
                                    RoundedCornerShape(BeszelRadius.Inner)
                                )
                        ) {
                            Text(
                                text = "Layout",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = scheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                            DropdownMenuItem(
                                text = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = AppIcons.Lucide.LayoutGrid,
                                            contentDescription = null,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text("Grid", style = MaterialTheme.typography.bodyMedium)
                                        if (viewMode == SystemsViewMode.GRID) {
                                            Spacer(modifier = Modifier.weight(1f))
                                            Icon(
                                                imageVector = AppIcons.Lucide.Check,
                                                contentDescription = null,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                    }
                                },
                                onClick = {
                                    viewMode = SystemsViewMode.GRID
                                    settingsMenuOpen = false
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = AppIcons.Lucide.LayoutList,
                                            contentDescription = null,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text("Table", style = MaterialTheme.typography.bodyMedium)
                                        if (viewMode == SystemsViewMode.TABLE) {
                                            Spacer(modifier = Modifier.weight(1f))
                                            Icon(
                                                imageVector = AppIcons.Lucide.Check,
                                                contentDescription = null,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                    }
                                },
                                onClick = {
                                    viewMode = SystemsViewMode.TABLE
                                    settingsMenuOpen = false
                                }
                            )
                            HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.6f))
                            Text(
                                text = "Status",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = scheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                            SystemsStatusFilter.entries.forEach { entry ->
                                DropdownMenuItem(
                                    text = {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(entry.label, style = MaterialTheme.typography.bodyMedium)
                                            if (statusFilter == entry) {
                                                Spacer(modifier = Modifier.weight(1f))
                                                Icon(
                                                    imageVector = AppIcons.Lucide.Check,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                            }
                                        }
                                    },
                                    onClick = {
                                        statusFilter = entry
                                        settingsMenuOpen = false
                                    }
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                if (!systemMatchesFilter) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 42.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No systems found.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = scheme.onSurfaceVariant
                        )
                    }
                } else if (viewMode == SystemsViewMode.GRID) {
                    BeszelSystemGridCard(
                        snapshot = snapshot,
                        cpuPct = cpuPct,
                        memPct = memPct,
                        diskPct = diskPct,
                        txRate = txRate,
                        rxRate = rxRate,
                        tempC = tempC,
                        batPct = batPct,
                        uptimeMs = uptimeMs,
                        onOpenSystemDetail = onOpenSystemDetail,
                        onOpenApps = onOpenApps,
                        onOpenSpeedTest = onOpenSpeedTest,
                        onOpenAtlas = onOpenAtlas,
                        onOpenAccess = onOpenAccess,
                        onExportPdf = onExportPdf,
                        onRefresh = onRefresh
                    )
                } else {
                    BeszelAllSystemsTable(
                        snapshot = snapshot,
                        cpuPct = cpuPct,
                        memPct = memPct,
                        diskPct = diskPct,
                        txRate = txRate,
                        rxRate = rxRate,
                        tempC = tempC,
                        batPct = batPct,
                        uptimeMs = uptimeMs,
                        onOpenSystemDetail = onOpenSystemDetail,
                        onOpenApps = onOpenApps,
                        onOpenSpeedTest = onOpenSpeedTest,
                        onOpenAtlas = onOpenAtlas,
                        onOpenAccess = onOpenAccess,
                        onExportPdf = onExportPdf,
                        onRefresh = onRefresh
                    )
                }

                // DataTablePagination matching Beszel
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (systemMatchesFilter) "Showing 1 of 1 system" else "Showing 0 of 1 system",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = scheme.onSurfaceVariant
                    )
                    Text(
                        text = if (viewMode == SystemsViewMode.GRID) "Grid view" else "Table view",
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant.copy(alpha = 0.8f)
                    )
                }
            }
        }

        item(key = "footer_repo_link") {
            BeszelFooterRepoLink(onOpenGitHub = onOpenGitHub)
        }
    }
}

/**
 * Exact 1:1 replica of `SystemCard` inside `systems-table.tsx`.
 */
@Composable
private fun BeszelSystemGridCard(
    snapshot: DeviceDiagnosticsSnapshot,
    cpuPct: Float,
    memPct: Float,
    diskPct: Float,
    txRate: Float,
    rxRate: Float,
    tempC: Float?,
    batPct: Int?,
    uptimeMs: Long,
    onOpenSystemDetail: () -> Unit,
    onOpenApps: () -> Unit,
    onOpenSpeedTest: () -> Unit,
    onOpenAtlas: () -> Unit,
    onOpenAccess: () -> Unit,
    onExportPdf: () -> Unit,
    onRefresh: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val chartColors = LocalBeszelChartColors.current
    var actionsExpanded by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(BeszelRadius.Card))
            .clickable(onClick = onOpenSystemDetail)
            .testTag("beszel_system_card"),
        shape = RoundedCornerShape(BeszelRadius.Card),
        color = scheme.surfaceContainerLow,
        border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.82f))
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // CardHeader strip matching `py-1 ps-4 pe-2 bg-muted/30 border-b border-border/60`
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(scheme.surfaceContainerHigh.copy(alpha = 0.45f))
                    .padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BeszelIndicatorDot(
                    color = chartColors.meterGood,
                    size = 9.dp,
                    pulse = false
                )
                Text(
                    text = snapshot.overview.model,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                BeszelBadge(text = "Android ${snapshot.overview.androidVersion}")
                Spacer(modifier = Modifier.weight(1f))

                Box {
                    IconButton(
                        onClick = { actionsExpanded = true },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = AppIcons.Lucide.MoreHorizontal,
                            contentDescription = "System actions",
                            tint = scheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    SystemQuickActionsMenu(
                        expanded = actionsExpanded,
                        onDismiss = { actionsExpanded = false },
                        onOpenDetail = onOpenSystemDetail,
                        onRefresh = onRefresh,
                        onOpenApps = onOpenApps,
                        onOpenSpeedTest = onOpenSpeedTest,
                        onOpenAtlas = onOpenAtlas,
                        onOpenAccess = onOpenAccess,
                        onExportPdf = onExportPdf
                    )
                }
            }
            HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.72f))

            // 3-column grid body matching `grid-template-columns: 24px minmax(80px, max-content) minmax(0, 1fr)`
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                GridMetricRow(AppIcons.Lucide.Cpu, "CPU:") {
                    BeszelMeterBar(percent = cpuPct)
                }
                GridMetricRow(AppIcons.Lucide.MemoryStick, "Memory:") {
                    BeszelMeterBar(percent = memPct)
                }
                GridMetricRow(AppIcons.Lucide.HardDrive, "Disk:") {
                    BeszelMeterBar(percent = diskPct)
                }
                GridMetricRow(AppIcons.Lucide.Network, "Net:") {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "↑ ${formatRateCompact(txRate)}",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 13.sp,
                                fontFeatureSettings = "tnum"
                            ),
                            color = scheme.onSurface
                        )
                        Text(
                            text = "↓ ${formatRateCompact(rxRate)}",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 13.sp,
                                fontFeatureSettings = "tnum"
                            ),
                            color = scheme.onSurface
                        )
                    }
                }
                if (tempC != null) {
                    GridMetricRow(AppIcons.Lucide.Thermometer, "Temp:") {
                        Text(
                            text = String.format(Locale.US, "%.1f °C", tempC),
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 13.sp,
                                fontFeatureSettings = "tnum"
                            ),
                            color = scheme.onSurface
                        )
                    }
                }
                if (batPct != null) {
                    GridMetricRow(
                        if (snapshot.battery.isCharging) AppIcons.Lucide.BatteryCharging else AppIcons.Lucide.Battery,
                        "Bat:"
                    ) {
                        Text(
                            text = "$batPct%" + if (snapshot.battery.isCharging) " · Charging" else "",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 13.sp,
                                fontFeatureSettings = "tnum"
                            ),
                            color = scheme.onSurface
                        )
                    }
                }
                GridMetricRow(AppIcons.Lucide.Clock, "Uptime:") {
                    Text(
                        text = formatUptimeString(uptimeMs),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 13.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = scheme.onSurface
                    )
                }
                GridMetricRow(AppIcons.Lucide.Server, "Agent:") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        BeszelIndicatorDot(color = chartColors.meterGood, size = 7.dp)
                        Text(
                            text = BuildConfig.VERSION_NAME,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 13.sp,
                                fontFeatureSettings = "tnum"
                            ),
                            color = scheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GridMetricRow(
    icon: ImageVector,
    label: String,
    valueContent: @Composable () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = scheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.5.sp),
            color = scheme.onSurfaceVariant,
            modifier = Modifier.width(74.dp)
        )
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            valueContent()
        }
    }
}

/**
 * Exact 1:1 replica of `AllSystemsTable` inside `systems-table.tsx` (horizontally scrollable on phones).
 */
@Composable
private fun BeszelAllSystemsTable(
    snapshot: DeviceDiagnosticsSnapshot,
    cpuPct: Float,
    memPct: Float,
    diskPct: Float,
    txRate: Float,
    rxRate: Float,
    tempC: Float?,
    batPct: Int?,
    uptimeMs: Long,
    onOpenSystemDetail: () -> Unit,
    onOpenApps: () -> Unit,
    onOpenSpeedTest: () -> Unit,
    onOpenAtlas: () -> Unit,
    onOpenAccess: () -> Unit,
    onExportPdf: () -> Unit,
    onRefresh: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val chartColors = LocalBeszelChartColors.current
    var actionsExpanded by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(BeszelRadius.Inner))
            .border(1.dp, scheme.outlineVariant.copy(alpha = 0.85f), RoundedCornerShape(BeszelRadius.Inner))
            .horizontalScroll(rememberScrollState())
    ) {
        Column {
            // Sticky table header matching `bg-table-header border-b-2`
            Row(
                modifier = Modifier
                    .background(chartColors.tableHeader)
                    .height(44.dp)
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TableHeaderCell("System", AppIcons.Lucide.Server, 160.dp)
                TableHeaderCell("CPU", AppIcons.Lucide.Cpu, 130.dp)
                TableHeaderCell("Memory", AppIcons.Lucide.MemoryStick, 130.dp)
                TableHeaderCell("Disk", AppIcons.Lucide.HardDrive, 130.dp)
                TableHeaderCell("Net", AppIcons.Lucide.Network, 128.dp)
                TableHeaderCell("Temp", AppIcons.Lucide.Thermometer, 76.dp)
                TableHeaderCell("Bat", AppIcons.Lucide.Battery, 72.dp)
                TableHeaderCell("Agent", AppIcons.Lucide.Clock, 78.dp)
                Box(modifier = Modifier.width(42.dp))
            }
            HorizontalDivider(thickness = 1.5.dp, color = scheme.outlineVariant.copy(alpha = 0.85f))

            // Single real system row
            Row(
                modifier = Modifier
                    .height(58.dp)
                    .clickable(onClick = onOpenSystemDetail)
                    .padding(horizontal = 14.dp)
                    .testTag("beszel_system_table_row"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.width(160.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BeszelIndicatorDot(color = chartColors.meterGood, size = 8.dp)
                    Text(
                        text = snapshot.overview.model,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = scheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box(modifier = Modifier.width(130.dp).padding(end = 14.dp)) {
                    BeszelMeterBar(percent = cpuPct, barHeight = 12.dp)
                }
                Box(modifier = Modifier.width(130.dp).padding(end = 14.dp)) {
                    BeszelMeterBar(percent = memPct, barHeight = 12.dp)
                }
                Box(modifier = Modifier.width(130.dp).padding(end = 14.dp)) {
                    BeszelMeterBar(percent = diskPct, barHeight = 12.dp)
                }
                Text(
                    text = "↑${formatRateCompact(txRate)}  ↓${formatRateCompact(rxRate)}",
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = scheme.onSurface,
                    modifier = Modifier.width(128.dp)
                )
                Text(
                    text = tempC?.let { String.format(Locale.US, "%.1f°C", it) } ?: "—",
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = scheme.onSurface,
                    modifier = Modifier.width(76.dp)
                )
                Text(
                    text = batPct?.let { "$it%" } ?: "—",
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = scheme.onSurface,
                    modifier = Modifier.width(72.dp)
                )
                Text(
                    text = formatUptimeString(uptimeMs),
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.width(78.dp)
                )
                Box(modifier = Modifier.width(42.dp), contentAlignment = Alignment.CenterEnd) {
                    IconButton(onClick = { actionsExpanded = true }, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = AppIcons.Lucide.MoreHorizontal,
                            contentDescription = "System actions",
                            tint = scheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    SystemQuickActionsMenu(
                        expanded = actionsExpanded,
                        onDismiss = { actionsExpanded = false },
                        onOpenDetail = onOpenSystemDetail,
                        onRefresh = onRefresh,
                        onOpenApps = onOpenApps,
                        onOpenSpeedTest = onOpenSpeedTest,
                        onOpenAtlas = onOpenAtlas,
                        onOpenAccess = onOpenAccess,
                        onExportPdf = onExportPdf
                    )
                }
            }
        }
    }
}

@Composable
private fun TableHeaderCell(label: String, icon: ImageVector, width: androidx.compose.ui.unit.Dp) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.width(width),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = scheme.onSurfaceVariant,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
            color = scheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
private fun SystemQuickActionsMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    onOpenDetail: () -> Unit,
    onRefresh: () -> Unit,
    onOpenApps: () -> Unit,
    onOpenSpeedTest: () -> Unit,
    onOpenAtlas: () -> Unit,
    onOpenAccess: () -> Unit,
    onExportPdf: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        modifier = Modifier
            .widthIn(min = 190.dp)
            .background(scheme.surfaceContainerLow)
            .border(1.dp, scheme.outlineVariant.copy(alpha = 0.8f), RoundedCornerShape(BeszelRadius.Inner))
    ) {
        DropdownMenuItem(text = { Text("Open System Detail") }, onClick = { onDismiss(); onOpenDetail() })
        DropdownMenuItem(text = { Text("Refresh Now") }, onClick = { onDismiss(); onRefresh() })
        HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.6f))
        DropdownMenuItem(text = { Text("App Analyzer") }, onClick = { onDismiss(); onOpenApps() })
        DropdownMenuItem(text = { Text("Speed Test") }, onClick = { onDismiss(); onOpenSpeedTest() })
        DropdownMenuItem(text = { Text("Atlas AI") }, onClick = { onDismiss(); onOpenAtlas() })
        DropdownMenuItem(text = { Text("System Access") }, onClick = { onDismiss(); onOpenAccess() })
        HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.6f))
        DropdownMenuItem(text = { Text("Export PDF Report") }, onClick = { onDismiss(); onExportPdf() })
    }
}
