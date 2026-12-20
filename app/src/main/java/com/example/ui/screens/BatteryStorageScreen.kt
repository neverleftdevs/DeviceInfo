package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.BatteryStd
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.SdStorage
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.BatteryInfo
import com.example.model.ConnectivityInfo
import com.example.model.OverviewCustomizationConfig
import com.example.model.SpecRow
import com.example.model.StatusTone
import com.example.model.StorageInfo
import com.example.ui.components.CircularMetricGauge
import com.example.ui.components.DiagnosticCard
import com.example.ui.components.DraggableHorizontalItemBox
import com.example.ui.components.ExpressiveLinearMeter
import com.example.ui.components.NoticeBanner
import com.example.ui.components.SectionHeader
import com.example.ui.components.SpecRowItem
import com.example.ui.components.StatusPill
import com.example.ui.theme.DeviceInfoMotion
import com.example.ui.theme.rememberReducedMotionEnabled
import com.example.util.FormatUtils
import java.util.Locale

private enum class PowerIoTab(val label: String) {
    BATTERY("Battery"),
    STORAGE("Storage"),
    CONNECTIVITY("Network")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BatteryStorageScreen(
    battery: BatteryInfo,
    storage: StorageInfo,
    connectivity: ConnectivityInfo,
    onCopy: (String, String) -> Unit,
    onOpenSpeedTest: () -> Unit = {},
    isEditMode: Boolean = false,
    onEnterEditMode: () -> Unit = {},
    powerTabOrder: List<String> = OverviewCustomizationConfig.DEFAULT_POWER_TAB_ORDER,
    onReorderPowerTab: (from: Int, to: Int) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberReducedMotionEnabled()
    val haptics = LocalHapticFeedback.current
    var selectedTab by rememberSaveable { mutableStateOf(PowerIoTab.BATTERY) }

    val orderedTabs = remember(powerTabOrder) {
        val byName = PowerIoTab.entries.associateBy { it.name }
        val merged = powerTabOrder.mapNotNull { byName[it] }.toMutableList()
        PowerIoTab.entries.forEach { if (it !in merged) merged.add(it) }
        merged
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("battery_storage_screen_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "segmented_switcher", contentType = "segmented_switcher") {
            if (isEditMode) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    orderedTabs.forEachIndexed { index, tab ->
                        val isSelected = selectedTab == tab
                        DraggableHorizontalItemBox(
                            itemKey = "power_tab_${tab.name}",
                            index = index,
                            itemCount = orderedTabs.size,
                            isEditMode = true,
                            onEnterEditMode = onEnterEditMode,
                            onMove = onReorderPowerTab,
                            spacingDp = 8.dp,
                            wobbleDegrees = 1.2f,
                            cornerRadius = 18.dp,
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.secondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLow
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable { selectedTab = tab }
                                    .minimumInteractiveComponentSize()
                                    .testTag("power_tab_${tab.name.lowercase()}")
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.onSecondaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(Unit) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onEnterEditMode()
                                },
                                onDrag = { _, _ -> }
                            )
                        }
                ) {
                    orderedTabs.forEachIndexed { index, tab ->
                        SegmentedButton(
                            selected = selectedTab == tab,
                            onClick = { selectedTab = tab },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = orderedTabs.size
                            ),
                            modifier = Modifier.testTag("power_tab_${tab.name.lowercase()}")
                        ) {
                            Text(tab.label)
                        }
                    }
                }
            }
        }

        item(key = "tab_content", contentType = "tab_content") {
            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    val targetPos = orderedTabs.indexOf(targetState).coerceAtLeast(0)
                    val initialPos = orderedTabs.indexOf(initialState).coerceAtLeast(0)
                    DeviceInfoMotion.directionalTabTransform(
                        forward = targetPos >= initialPos,
                        reducedMotion = reducedMotion
                    )
                },
                label = "power_io_tab_content"
            ) { tab ->
                when (tab) {
                    PowerIoTab.BATTERY -> BatterySectionCard(battery = battery, onCopy = onCopy)
                    PowerIoTab.STORAGE -> StorageSectionCard(storage = storage, onCopy = onCopy)
                    PowerIoTab.CONNECTIVITY -> ConnectivitySectionCard(
                        connectivity = connectivity,
                        onCopy = onCopy,
                        onOpenSpeedTest = onOpenSpeedTest
                    )
                }
            }
        }

        item(key = "bottom_spacer", contentType = "spacer") { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun BatterySectionCard(
    battery: BatteryInfo,
    onCopy: (String, String) -> Unit
) {
    val pct = battery.percentage
    val tone = when {
        battery.isCharging -> StatusTone.POSITIVE
        pct != null && pct <= 20 -> StatusTone.WARNING
        else -> StatusTone.INFO
    }

    DiagnosticCard(modifier = Modifier.testTag("battery_card")) {
        SectionHeader(
            title = "Battery Diagnostics",
            subtitle = "${battery.chargingStatus} · ${battery.chargingSource}",
            icon = if (battery.isCharging) Icons.Outlined.BatteryChargingFull else Icons.Outlined.BatteryStd,
            trailing = { StatusPill(text = battery.chargingStatus, tone = tone) }
        )
        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            CircularMetricGauge(
                progress = (pct ?: 0) / 100f,
                centerLabel = pct?.let { "$it%" } ?: "N/A",
                centerSubLabel = battery.health,
                accentColor = MaterialTheme.colorScheme.tertiary,
                size = 96.dp
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = battery.chargingSource,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Temp: ${FormatUtils.formatTemperature(battery.temperatureCelsius)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Voltage: ${FormatUtils.formatVoltage(battery.voltageMv)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        val rows = remember(battery, pct) {
            buildList {
                add(SpecRow("Battery Percentage", pct?.let { "$it%" } ?: "Unavailable", isMonospace = true))
                add(SpecRow("Charging Status", battery.chargingStatus))
                add(SpecRow("Charging Source", battery.chargingSource))
                add(SpecRow("Temperature", FormatUtils.formatTemperature(battery.temperatureCelsius), isMonospace = true))
                add(SpecRow("Voltage", FormatUtils.formatVoltage(battery.voltageMv), isMonospace = true))
                add(SpecRow("Technology", battery.technology ?: "Unavailable"))
                add(SpecRow("Battery Health", battery.health))
                add(
                    SpecRow(
                        label = "Battery Capacity",
                        value = battery.capacityMah?.let {
                            String.format(Locale.US, "%.0f mAh (Estimated)", it)
                        } ?: "Unavailable",
                        note = battery.capacityNote,
                        isMonospace = battery.capacityMah != null
                    )
                )
                battery.currentNowMicroAmps?.let { ua ->
                    add(
                        SpecRow(
                            label = "Instantaneous Current",
                            value = String.format(Locale.US, "%.1f mA", ua / 1000.0),
                            isMonospace = true
                        )
                    )
                }
                battery.chargeCounterMicroAh?.let { uah ->
                    add(
                        SpecRow(
                            label = "Charge Counter",
                            value = String.format(Locale.US, "%.0f mAh", uah / 1000.0),
                            isMonospace = true
                        )
                    )
                }
                battery.cycleCount?.let { cycles ->
                    add(SpecRow("Charge Cycle Count", cycles.toString(), isMonospace = true))
                }
            }
        }

        rows.forEachIndexed { idx, row ->
            SpecRowItem(row = row, onCopy = onCopy, showDivider = idx < rows.lastIndex)
        }
    }
}

@Composable
private fun StorageSectionCard(
    storage: StorageInfo,
    onCopy: (String, String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        DiagnosticCard(modifier = Modifier.testTag("storage_internal_card")) {
            SectionHeader(
                title = "Internal Storage",
                subtitle = "${storage.internalUsagePercent}% used",
                icon = Icons.Outlined.Storage,
                trailing = {
                    StatusPill(
                        text = "${storage.internalUsagePercent}% Used",
                        tone = if (storage.internalUsagePercent >= 90) StatusTone.WARNING else StatusTone.INFO
                    )
                }
            )
            Spacer(modifier = Modifier.height(14.dp))
            ExpressiveLinearMeter(
                progress = storage.internalUsagePercent / 100f,
                accentColor = MaterialTheme.colorScheme.secondary,
                height = 12.dp
            )
            Spacer(modifier = Modifier.height(14.dp))

            val rows = remember(storage) {
                listOf(
                    SpecRow(
                        "Total Internal Storage",
                        FormatUtils.formatStorageDecimal(storage.internalTotalBytes),
                        note = "${FormatUtils.formatBytesBinary(storage.internalTotalBytes)} (GiB)",
                        isMonospace = true
                    ),
                    SpecRow(
                        "Used Storage",
                        FormatUtils.formatStorageDecimal(storage.internalUsedBytes),
                        isMonospace = true
                    ),
                    SpecRow(
                        "Available Storage",
                        FormatUtils.formatStorageDecimal(storage.internalAvailableBytes),
                        isMonospace = true
                    ),
                    SpecRow(
                        "Usage Percentage",
                        "${storage.internalUsagePercent}%",
                        isMonospace = true
                    )
                )
            }
            rows.forEachIndexed { idx, row ->
                SpecRowItem(row = row, onCopy = onCopy, showDivider = idx < rows.lastIndex)
            }
        }

        DiagnosticCard(modifier = Modifier.testTag("storage_external_card")) {
            SectionHeader(
                title = "External & Removable Storage",
                subtitle = if (storage.externalVolumes.isEmpty()) "No external volumes mounted"
                else "${storage.externalVolumes.size} volume(s) detected",
                icon = Icons.Outlined.SdStorage
            )
            Spacer(modifier = Modifier.height(10.dp))

            if (storage.externalVolumes.isEmpty()) {
                Text(
                    text = "No removable SD card or USB OTG storage volumes are currently mounted.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                storage.externalVolumes.forEach { vol ->
                    Column(modifier = Modifier.padding(vertical = 8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = vol.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            StatusPill(text = vol.state, tone = StatusTone.INFO)
                        }
                        if (vol.totalBytes > 0L) {
                            Spacer(modifier = Modifier.height(8.dp))
                            ExpressiveLinearMeter(
                                progress = vol.usagePercent / 100f,
                                accentColor = MaterialTheme.colorScheme.primary,
                                height = 8.dp
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "${FormatUtils.formatStorageDecimal(vol.usedBytes)} / ${FormatUtils.formatStorageDecimal(vol.totalBytes)} (${vol.usagePercent}%)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            storage.restrictionNote?.let { note ->
                Spacer(modifier = Modifier.height(10.dp))
                NoticeBanner(text = note, tone = StatusTone.NEUTRAL, icon = Icons.Outlined.Info)
            }
        }
    }
}

@Composable
private fun ConnectivitySectionCard(
    connectivity: ConnectivityInfo,
    onCopy: (String, String) -> Unit,
    onOpenSpeedTest: () -> Unit
) {
    val tone = if (connectivity.isConnected) StatusTone.POSITIVE else StatusTone.NEUTRAL

    DiagnosticCard(modifier = Modifier.testTag("connectivity_card")) {
        SectionHeader(
            title = "Connectivity",
            subtitle = "${connectivity.activeTransport} · ${connectivity.connectionStatus}",
            icon = Icons.Outlined.Wifi,
            trailing = { StatusPill(text = connectivity.activeTransport, tone = tone) }
        )
        Spacer(modifier = Modifier.height(12.dp))
        FilledTonalButton(
            onClick = onOpenSpeedTest,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("network_speed_test_button")
        ) {
            Icon(Icons.Outlined.Speed, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Run Internet Speed Test")
        }
        Spacer(modifier = Modifier.height(10.dp))

        val rows = remember(connectivity, tone) {
            buildList {
                add(SpecRow("Connection Status", connectivity.connectionStatus, tone = tone))
                add(SpecRow("Active Network Type", connectivity.activeTransport))
                add(
                    SpecRow(
                        "Wi-Fi Radio",
                        when (connectivity.wifiEnabled) {
                            true -> if (connectivity.wifiConnected) "Enabled (Connected)" else "Enabled (Idle)"
                            false -> "Disabled"
                            null -> "Unavailable"
                        }
                    )
                )
                connectivity.wifiStandard?.let { add(SpecRow("Wi-Fi Standard", it)) }
                connectivity.wifiLinkSpeedMbps?.let { add(SpecRow("Wi-Fi Link Speed", "$it Mbps", isMonospace = true)) }
                connectivity.wifiFrequencyMhz?.let { freq ->
                    val band = when {
                        freq >= 5900 -> "6 GHz"
                        freq >= 4900 -> "5 GHz"
                        else -> "2.4 GHz"
                    }
                    add(SpecRow("Wi-Fi Frequency", "$freq MHz ($band)", isMonospace = true))
                }
                connectivity.wifiRssiDbm?.let { add(SpecRow("Wi-Fi Signal Strength", "$it dBm", isMonospace = true)) }
                add(SpecRow("IPv4 Address", connectivity.ipv4Address ?: "Unavailable", isMonospace = true))
                add(SpecRow("IPv6 Address", connectivity.ipv6Address ?: "Unavailable", isMonospace = true))
                connectivity.isMetered?.let {
                    add(SpecRow("Metered Connection", if (it) "Yes" else "No (Unmetered)"))
                }
                add(SpecRow("VPN Active", if (connectivity.isVpnActive) "Yes" else "No"))
                if (connectivity.downstreamBandwidthKbps != null || connectivity.upstreamBandwidthKbps != null) {
                    val down = connectivity.downstreamBandwidthKbps?.let { "${it / 1000} Mbps" } ?: "—"
                    val up = connectivity.upstreamBandwidthKbps?.let { "${it / 1000} Mbps" } ?: "—"
                    add(SpecRow("Estimated Link Bandwidth", "↓ $down  ↑ $up", isMonospace = true))
                }
                add(SpecRow("Mobile Carrier", connectivity.mobileNetworkOperator ?: "Unavailable"))
                add(SpecRow("SIM State", connectivity.simState ?: "Unavailable"))
                connectivity.mobileNetworkType?.let { add(SpecRow("Mobile Network Type", it)) }
            }
        }

        rows.forEachIndexed { idx, row ->
            SpecRowItem(row = row, onCopy = onCopy, showDivider = idx < rows.lastIndex)
        }

        Spacer(modifier = Modifier.height(12.dp))
        connectivity.privacyNotes.forEach { note ->
            NoticeBanner(text = note, tone = StatusTone.NEUTRAL, icon = Icons.Outlined.Info)
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
