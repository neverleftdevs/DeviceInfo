package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.DeviceDiagnosticsSnapshot
import com.example.model.SpecRow
import com.example.model.StatusTone
import com.example.model.TelemetrySample
import com.example.model.ThemeMode
import com.example.model.formatRateFull
import com.example.ui.components.BonnetMaterialShapes
import com.example.ui.components.MidnightCard
import com.example.ui.components.MidnightIconTile
import com.example.ui.components.MidnightPillShape
import com.example.ui.components.MidnightSectionHeader
import com.example.ui.components.MidnightSparkline
import com.example.ui.components.NetworkDualBars
import com.example.ui.theme.AppIcons
import com.example.ui.theme.LocalMidnightPalette
import java.util.Locale

@Composable
private fun MidnightDetailTopBar(
    onBack: () -> Unit,
    onShare: () -> Unit
) {
    val palette = LocalMidnightPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(top = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = CircleShape,
            color = palette.card,
            border = BorderStroke(0.75.dp, palette.cardBorder),
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .clickable(onClick = onBack)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(AppIcons.Lucide.ChevronLeft, contentDescription = "Back", tint = palette.ink, modifier = Modifier.size(20.dp))
            }
        }
        Surface(
            shape = CircleShape,
            color = palette.card,
            border = BorderStroke(0.75.dp, palette.cardBorder),
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .clickable(onClick = onShare)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(AppIcons.Lucide.ExternalLink, contentDescription = "Share", tint = palette.ink, modifier = Modifier.size(18.dp))
            }
        }
    }
}

/**
 * Screenshot 1: Network Detail Screen with dynamic animated bars, dual sparklines,
 * interactive waveform chart with touch scrub, Speed Test CTA, and full Readings card.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MidnightNetworkDetailScreen(
    snapshot: DeviceDiagnosticsSnapshot,
    telemetryHistory: List<TelemetrySample>,
    onBack: () -> Unit,
    onShare: () -> Unit,
    onOpenSpeedTest: () -> Unit = {},
    onCopy: (String, String) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val palette = LocalMidnightPalette.current
    var chartMode by rememberSaveable { mutableStateOf(ActivityChartMode.DOWN) }
    val latest = telemetryHistory.lastOrNull()
    val rxRate = latest?.rxBytesPerSec ?: 0f
    val txRate = latest?.txBytesPerSec ?: 0f
    val downVals = remember(telemetryHistory) { telemetryHistory.map { it.rxBytesPerSec } }
    val upVals = remember(telemetryHistory) { telemetryHistory.map { it.txBytesPerSec } }
    val clockVals = remember(telemetryHistory) { telemetryHistory.map { it.cpuUsagePercent } }
    val peakNet = remember(downVals, upVals) {
        maxOf(downVals.maxOrNull() ?: 0f, upVals.maxOrNull() ?: 0f, 1024f)
    }

    val c = snapshot.connectivity
    val netRows = remember(c) {
        buildList {
            add(SpecRow("Connection", c.activeTransport))
            add(SpecRow("Status", c.connectionStatus, tone = if (c.isConnected) StatusTone.POSITIVE else StatusTone.WARNING))
            c.wifiStandard?.let { add(SpecRow("Wi-Fi standard", it)) }
            c.wifiLinkSpeedMbps?.let { add(SpecRow("Link speed", "$it Mbps", isMonospace = true)) }
            c.wifiFrequencyMhz?.let { add(SpecRow("Frequency", "$it MHz", isMonospace = true)) }
            c.wifiRssiDbm?.let { add(SpecRow("Signal", "$it dBm", isMonospace = true)) }
            c.isMetered?.let { add(SpecRow("Metered", if (it) "Yes" else "No", tone = if (it) StatusTone.WARNING else StatusTone.POSITIVE)) }
            add(SpecRow("VPN", if (c.isVpnActive) "On" else "Off", tone = if (c.isVpnActive) StatusTone.POSITIVE else StatusTone.NEUTRAL))
            c.ipv4Address?.let { add(SpecRow("IPv4", it, isMonospace = true)) }
            c.ipv6Address?.let { add(SpecRow("IPv6", it, isMonospace = true)) }
            c.mobileNetworkOperator?.let { add(SpecRow("Operator", it)) }
            c.mobileNetworkType?.let { add(SpecRow("Network type", it)) }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .testTag("midnight_network_detail"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "topbar") { MidnightDetailTopBar(onBack = onBack, onShare = onShare) }
        item(key = "title") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column {
                    Text(
                        text = "Network",
                        style = MaterialTheme.typography.headlineLarge.copy(fontSize = 30.sp, fontWeight = FontWeight.ExtraBold),
                        color = palette.ink
                    )
                    Text(
                        text = snapshot.overview.model,
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.inkMuted
                    )
                }
                Surface(
                    shape = MidnightPillShape,
                    color = palette.navPillActive,
                    modifier = Modifier
                        .clip(MidnightPillShape)
                        .clickable(onClick = onOpenSpeedTest)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(AppIcons.Lucide.Gauge, contentDescription = null, tint = palette.navPillOnActive, modifier = Modifier.size(15.dp))
                        Text("Speed Test", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = palette.navPillOnActive)
                    }
                }
            }
        }
        item(key = "bars") {
            MidnightCard {
                NetworkDualBars(
                    downFraction = (rxRate / peakNet).coerceIn(0.10f, 1f),
                    upFraction = (txRate / peakNet).coerceIn(0.10f, 1f)
                )
            }
        }
        item(key = "activity_hdr") {
            MidnightSectionHeader("Activity", AppIcons.Lucide.Activity, palette.lavender, BonnetMaterialShapes.Cookie7)
        }
        item(key = "dual") {
            MidnightCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MidnightIconTile(AppIcons.Outlined.ArrowDownward, palette.blue)
                            Column {
                                Text("Download", style = MaterialTheme.typography.labelSmall, color = palette.inkMuted)
                                Text(formatRateFull(rxRate), style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"), color = palette.ink, maxLines = 1)
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        MidnightSparkline(values = downVals, color = palette.blue, height = 48.dp, showEndDot = false)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MidnightIconTile(AppIcons.Outlined.ArrowUpward, palette.pink)
                            Column {
                                Text("Upload", style = MaterialTheme.typography.labelSmall, color = palette.inkMuted)
                                Text(formatRateFull(txRate), style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"), color = palette.ink, maxLines = 1)
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        MidnightSparkline(values = upVals, color = palette.pink, height = 48.dp, showEndDot = false)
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
                ActivityChartMode.CLOCK -> palette.lavender
                ActivityChartMode.DOWN -> palette.blue
                ActivityChartMode.UP -> palette.pink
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
                        MidnightIconTile(AppIcons.Lucide.Activity, color)
                        Text(label, style = MaterialTheme.typography.titleSmall, color = palette.ink)
                    }
                    Text(valText, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"), color = color)
                }
                Spacer(modifier = Modifier.height(14.dp))
                MidnightSparkline(
                    values = vals,
                    color = color,
                    height = 148.dp,
                    maxY = if (chartMode == ActivityChartMode.CLOCK) 100f else null,
                    interactive = true,
                    valueFormatter = { v -> if (chartMode == ActivityChartMode.CLOCK) "${v.toInt()}%" else formatRateFull(v) }
                )
                Spacer(modifier = Modifier.height(14.dp))
                ActivityModePillRow(selectedMode = chartMode, onSelectMode = { chartMode = it })
            }
        }
        item(key = "readings_hdr") {
            MidnightSectionHeader("Readings", AppIcons.Lucide.SlidersHorizontal, palette.blue, BonnetMaterialShapes.Cookie9, trailingCount = netRows.size.toString())
        }
        item(key = "readings") {
            MidnightCard { MidnightSpecRows(rows = netRows, onCopy = onCopy) }
        }
    }
}

/**
 * Screenshot 4: System Detail Screen — Emerald Android squircle banner + ALL categorized
 * system readings from SystemInfoCollector.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MidnightSystemDetailScreen(
    snapshot: DeviceDiagnosticsSnapshot,
    onBack: () -> Unit,
    onShare: () -> Unit,
    onCopy: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalMidnightPalette.current
    val sys = snapshot.system
    val totalReadings = remember(sys) { sys.categories.sumOf { it.items.size } }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .testTag("midnight_system_detail"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "topbar") { MidnightDetailTopBar(onBack = onBack, onShare = onShare) }
        item(key = "title") {
            Column {
                Text(
                    text = "System",
                    style = MaterialTheme.typography.headlineLarge.copy(fontSize = 30.sp, fontWeight = FontWeight.ExtraBold),
                    color = palette.ink
                )
                Text(
                    text = snapshot.overview.model,
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.inkMuted
                )
            }
        }
        item(key = "banner") {
            MidnightCard {
                AndroidBannerRow(
                    androidVersion = sys.androidVersion,
                    apiLevel = sys.apiLevel,
                    securityPatch = sys.securityPatchLevel
                )
            }
        }
        item(key = "readings_hdr") {
            MidnightSectionHeader(
                title = "Readings",
                icon = AppIcons.Lucide.SlidersHorizontal,
                iconTint = palette.pink,
                polygon = BonnetMaterialShapes.Cookie9,
                trailingCount = totalReadings.toString()
            )
        }
        sys.categories.forEach { category ->
            item(key = "cat_${category.id}") {
                MidnightCard {
                    Text(
                        text = category.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.lavender
                    )
                    if (category.subtitle.isNotBlank()) {
                        Text(
                            text = category.subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.inkMuted
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    MidnightSpecRows(rows = category.items, onCopy = onCopy)
                }
            }
        }
    }
}

data class MidnightToolEntry(
    val tag: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val onSelect: () -> Unit
)

/**
 * Polished rounded-top Midnight Tools & Quick Actions sheet opened by the floating right square button.
 * Includes search filter, inline theme selector pills, and every Bonnet utility.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MidnightToolsSheet(
    themeMode: ThemeMode,
    entries: List<MidnightToolEntry>,
    onSelectTheme: (ThemeMode) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalMidnightPalette.current
    var query by rememberSaveable { mutableStateOf("") }
    val filtered = remember(entries, query) {
        val q = query.trim().lowercase(Locale.US)
        if (q.isEmpty()) entries else entries.filter {
            it.title.lowercase(Locale.US).contains(q) || it.subtitle.lowercase(Locale.US).contains(q)
        }
    }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.canvas,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Tools & Actions",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = palette.ink
            )

            // Search input (keeps beszel_command_palette_input tag for existing test compatibility)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.card)
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(AppIcons.Lucide.Search, contentDescription = null, tint = palette.inkMuted, modifier = Modifier.size(17.dp))
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) {
                        Text("Search tools, screens, or settings...", style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted)
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = palette.ink),
                        cursorBrush = SolidColor(palette.lavender),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("beszel_command_palette_input")
                    )
                }
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }, modifier = Modifier.size(24.dp)) {
                        Icon(AppIcons.Lucide.X, contentDescription = "Clear", tint = palette.inkMuted, modifier = Modifier.size(15.dp))
                    }
                }
            }

            // Inline Theme Selector Pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    ThemeMode.SYSTEM to "System",
                    ThemeMode.LIGHT to "Light",
                    ThemeMode.DARK to "Dark",
                    ThemeMode.AMOLED to "AMOLED"
                ).forEach { (mode, label) ->
                    val active = mode == themeMode
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(MidnightPillShape)
                            .clickable { onSelectTheme(mode) },
                        shape = MidnightPillShape,
                        color = if (active) palette.navPillActive else palette.card
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (active) palette.navPillOnActive else palette.inkMuted,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = palette.divider)

            LazyColumn(
                modifier = Modifier.height(340.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filtered.size, key = { filtered[it].tag }) { idx ->
                    val entry = filtered[idx]
                    val tint = when (idx % 4) {
                        0 -> palette.lavender
                        1 -> palette.blue
                        2 -> palette.pink
                        else -> palette.green
                    }
                    MidnightCard(
                        padding = 12.dp,
                        onClick = {
                            onDismiss()
                            entry.onSelect()
                        },
                        modifier = Modifier.testTag(entry.tag)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            MidnightIconTile(entry.icon, tint, size = 38.dp, iconSize = 18.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(entry.title, style = MaterialTheme.typography.titleSmall, color = palette.ink, maxLines = 1)
                                Text(entry.subtitle, style = MaterialTheme.typography.labelSmall, color = palette.inkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Icon(AppIcons.Lucide.ChevronRight, contentDescription = null, tint = palette.inkMuted, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}
