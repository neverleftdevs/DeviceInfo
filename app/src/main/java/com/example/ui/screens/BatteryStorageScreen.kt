package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import android.os.Build
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.BatteryInfo
import com.example.model.ConnectivityInfo
import com.example.model.OverviewCustomizationConfig
import com.example.model.SpecRow
import com.example.model.StatusTone
import com.example.model.StorageInfo
import com.example.ui.components.BonnetMaterialShapes
import com.example.ui.components.CircularMetricGauge
import com.example.ui.components.DiagnosticCard
import com.example.ui.components.DraggableHorizontalItemBox
import com.example.ui.components.ExpressiveHeroBloomBackdrop
import com.example.ui.components.ExpressiveSpecGroup
import com.example.ui.components.ExpressiveWavyLinearProgress
import com.example.ui.components.MaterialShapeBadge
import com.example.ui.components.NoticeBanner
import com.example.ui.components.ProvideHorizontalReorderState
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.amoledCardBorder
import com.example.ui.components.horizontalReorderContainer
import com.example.ui.theme.AppIcons
import com.example.ui.theme.DeviceInfoMotion
import com.example.ui.theme.LocalIsAmoledTheme
import com.example.ui.theme.rememberReducedMotionEnabled
import com.example.util.FormatUtils
import java.util.Locale

private enum class PowerIoTab(val label: String) {
    BATTERY("Battery"),
    STORAGE("Storage"),
    CONNECTIVITY("Network")
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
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
    var selectedTab by rememberSaveable { mutableStateOf(PowerIoTab.BATTERY) }

    val orderedTabs = remember(powerTabOrder) {
        val byName = PowerIoTab.entries.associateBy { it.name }
        val merged = powerTabOrder.mapNotNull { byName[it] }.toMutableList()
        PowerIoTab.entries.forEach { if (it !in merged) merged.add(it) }
        merged
    }
    val tabIndexByTab = remember(orderedTabs) {
        orderedTabs.withIndex().associate { it.value to it.index }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("battery_storage_screen_list"),
        contentPadding = PaddingValues(start = 16.dp, top = 14.dp, end = 16.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "segmented_switcher", contentType = "segmented_switcher") {
            ProvideHorizontalReorderState { reorderState ->
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = amoledCardBorder(0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalReorderContainer(reorderState)
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val selectedBg = MaterialTheme.colorScheme.primaryContainer
                        val selectedFg = MaterialTheme.colorScheme.onPrimaryContainer
                        val unselectedFg = MaterialTheme.colorScheme.onSurfaceVariant
                        orderedTabs.forEachIndexed { index, tab ->
                            key(tab.name) {
                                val isSelected = selectedTab == tab
                                val tabCorner by animateDpAsState(
                                    targetValue = if (isSelected) 24.dp else 12.dp,
                                    animationSpec = if (reducedMotion) snap() else MaterialTheme.motionScheme.fastSpatialSpec(),
                                    label = "power_tab_corner"
                                )
                                val tabShape = RoundedCornerShape(tabCorner)
                                DraggableHorizontalItemBox(
                                    itemKey = "power_tab_${tab.name}",
                                    index = index,
                                    itemCount = orderedTabs.size,
                                    isEditMode = isEditMode,
                                    onEnterEditMode = onEnterEditMode,
                                    onMove = onReorderPowerTab,
                                    spacingDp = 4.dp,
                                    wobbleDegrees = 1.2f,
                                    cornerRadius = 24.dp,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Surface(
                                        shape = tabShape,
                                        color = if (isSelected) selectedBg else Color.Transparent,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .clip(tabShape)
                                            .minimumInteractiveComponentSize()
                                            .clickable(role = Role.Tab) { selectedTab = tab }
                                            .semantics {
                                                selected = isSelected
                                                role = Role.Tab
                                            }
                                            .testTag("power_tab_${tab.name.lowercase()}")
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 10.dp, horizontal = 8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = tab.label,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                color = if (isSelected) selectedFg else unselectedFg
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

        item(key = "tab_content", contentType = "tab_content") {
            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    val targetPos = tabIndexByTab[targetState] ?: 0
                    val initialPos = tabIndexByTab[initialState] ?: 0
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

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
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

    val scheme = MaterialTheme.colorScheme
    val isAmoled = LocalIsAmoledTheme.current
    DiagnosticCard(modifier = Modifier.testTag("battery_card")) {
        SectionHeader(
            title = "Battery Diagnostics",
            subtitle = battery.chargingSource,
            icon = if (battery.isCharging) AppIcons.Outlined.BatteryChargingFull else AppIcons.Outlined.BatteryStd,
            iconShape = BonnetMaterialShapes.Cookie9.toShape(),
            iconContainerColor = scheme.tertiaryContainer,
            iconTint = scheme.onTertiaryContainer,
            trailing = { StatusPill(text = battery.chargingStatus, tone = tone) }
        )
        Spacer(modifier = Modifier.height(16.dp))

        Surface(
            shape = RoundedCornerShape(26.dp),
            color = if (isAmoled) scheme.surfaceContainer else scheme.tertiaryContainer.copy(alpha = 0.42f),
            border = amoledCardBorder(0.55f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                ExpressiveHeroBloomBackdrop(
                    primaryBloomColor = scheme.tertiary,
                    secondaryBloomColor = scheme.primary,
                    dotColor = scheme.onSurface.copy(alpha = if (isAmoled) 0.08f else 0.09f),
                    modifier = Modifier.matchParentSize()
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        MaterialShapeBadge(
                            polygon = if (battery.isCharging) BonnetMaterialShapes.VerySunny else BonnetMaterialShapes.Sunny,
                            containerColor = scheme.surfaceContainerLowest.copy(alpha = if (isAmoled) 0.6f else 0.76f),
                            size = 104.dp
                        ) {}
                        CircularMetricGauge(
                            progress = (pct ?: 0) / 100f,
                            centerLabel = pct?.let { "$it%" } ?: "N/A",
                            centerSubLabel = battery.health,
                            accentColor = scheme.tertiary,
                            size = 90.dp
                        )
                    }
                    val tempText = remember(battery.temperatureCelsius) {
                        "Temp: ${FormatUtils.formatTemperature(battery.temperatureCelsius)}"
                    }
                    val voltageText = remember(battery.voltageMv) {
                        "Voltage: ${FormatUtils.formatVoltage(battery.voltageMv)}"
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = pct?.let { "$it%" } ?: "—",
                            style = MaterialTheme.typography.displaySmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = scheme.onSurface
                        )
                        Text(
                            text = "Power & Thermal",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = scheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = tempText,
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant
                        )
                        Text(
                            text = voltageText,
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant
                        )
                    }
                }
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
                add(
                    SpecRow(
                        label = "Instantaneous Current",
                        value = FormatUtils.formatBatteryCurrent(
                            rawLong = battery.currentNowMicroAmps,
                            isCharging = battery.isCharging,
                            chargingStatus = battery.chargingStatus
                        ),
                        isMonospace = battery.currentNowMicroAmps != null
                    )
                )
                add(
                    SpecRow(
                        label = "Power Consumption",
                        value = FormatUtils.formatBatteryPower(
                            voltageMv = battery.voltageMv,
                            currentNowMicroAmps = battery.currentNowMicroAmps,
                            isCharging = battery.isCharging,
                            chargingStatus = battery.chargingStatus
                        ),
                        isMonospace = battery.voltageMv != null && battery.currentNowMicroAmps != null
                    )
                )
                battery.chargeCounterMicroAh?.let { uah ->
                    add(
                        SpecRow(
                            label = "Charge Counter",
                            value = String.format(Locale.US, "%.0f mAh", uah / 1000.0),
                            isMonospace = true
                        )
                    )
                }
                val validCycleCount = battery.cycleCount?.takeIf { it > 0 }
                add(
                    SpecRow(
                        label = "Charge Cycle Count",
                        value = validCycleCount?.toString()
                            ?: if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                                "Unavailable"
                            } else {
                                "Not supported (Requires Android 14+)"
                            },
                        isMonospace = validCycleCount != null
                    )
                )
            }
        }

        ExpressiveSpecGroup(rows = rows, onCopy = onCopy)
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun StorageSectionCard(
    storage: StorageInfo,
    onCopy: (String, String) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        DiagnosticCard(modifier = Modifier.testTag("storage_internal_card")) {
            SectionHeader(
                title = "Internal Storage",
                subtitle = "${FormatUtils.formatStorageDecimal(storage.internalUsedBytes)} / ${FormatUtils.formatStorageDecimal(storage.internalTotalBytes)}",
                icon = AppIcons.Outlined.Storage,
                iconShape = BonnetMaterialShapes.Diamond.toShape(),
                iconContainerColor = scheme.secondaryContainer,
                iconTint = scheme.onSecondaryContainer,
                trailing = {
                    StatusPill(
                        text = "${storage.internalUsagePercent}% Used",
                        tone = if (storage.internalUsagePercent >= 90) StatusTone.WARNING else StatusTone.INFO
                    )
                }
            )
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    text = "${storage.internalUsagePercent}%",
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = scheme.onSurface
                )
                Text(
                    text = "${FormatUtils.formatStorageDecimal(storage.internalAvailableBytes)} free",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = scheme.secondary
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            ExpressiveWavyLinearProgress(
                progress = storage.internalUsagePercent / 100f,
                accentColor = scheme.secondary,
                trackColor = scheme.surfaceContainerHighest,
                strokeWidth = 6.dp,
                amplitude = 3.5.dp,
                wavelength = 28.dp
            )
            Spacer(modifier = Modifier.height(16.dp))

            val rows = remember(storage) {
                listOf(
                    SpecRow(
                        "Total Internal Storage",
                        FormatUtils.formatStorageDecimal(storage.internalTotalBytes),
                        note = FormatUtils.formatBytesIec(storage.internalTotalBytes),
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
            ExpressiveSpecGroup(rows = rows, onCopy = onCopy)
        }

        DiagnosticCard(modifier = Modifier.testTag("storage_external_card")) {
            SectionHeader(
                title = "External & Removable Storage",
                subtitle = if (storage.externalVolumes.isEmpty()) "No external volumes mounted"
                else "${storage.externalVolumes.size} volume(s) detected",
                icon = AppIcons.Outlined.SdStorage,
                iconShape = BonnetMaterialShapes.Clover4.toShape(),
                iconContainerColor = scheme.primaryContainer,
                iconTint = scheme.onPrimaryContainer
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
                    key(vol.name) {
                        Column(modifier = Modifier.padding(vertical = 8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = vol.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 8.dp)
                                )
                                StatusPill(text = vol.state, tone = StatusTone.INFO)
                            }
                            if (vol.totalBytes > 0L) {
                                Spacer(modifier = Modifier.height(8.dp))
                                ExpressiveWavyLinearProgress(
                                    progress = vol.usagePercent / 100f,
                                    accentColor = scheme.primary,
                                    trackColor = scheme.surfaceContainerHighest,
                                    strokeWidth = 5.dp,
                                    amplitude = 2.5.dp,
                                    wavelength = 24.dp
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
            }

            storage.restrictionNote?.let { note ->
                Spacer(modifier = Modifier.height(10.dp))
                NoticeBanner(text = note, tone = StatusTone.NEUTRAL, icon = Icons.Outlined.Info)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ConnectivitySectionCard(
    connectivity: ConnectivityInfo,
    onCopy: (String, String) -> Unit,
    onOpenSpeedTest: () -> Unit
) {
    val tone = if (connectivity.isConnected) StatusTone.POSITIVE else StatusTone.NEUTRAL
    var maskIpEnabled by rememberSaveable { mutableStateOf(false) }

    val transportIcon = remember(connectivity.activeTransport, connectivity.isConnected) {
        when {
            !connectivity.isConnected || connectivity.activeTransport.equals("Offline", ignoreCase = true) ->
                AppIcons.Outlined.CloudOff
            connectivity.activeTransport.equals("Wi-Fi", ignoreCase = true) ->
                AppIcons.Outlined.Wifi
            connectivity.activeTransport.equals("Mobile Data", ignoreCase = true) ->
                AppIcons.Outlined.SignalCellularAlt
            connectivity.activeTransport.equals("Ethernet", ignoreCase = true) ->
                AppIcons.Outlined.SettingsEthernet
            connectivity.activeTransport.equals("VPN", ignoreCase = true) ->
                AppIcons.Outlined.VpnLock
            else -> AppIcons.Outlined.Wifi
        }
    }

    val scheme = MaterialTheme.colorScheme
    DiagnosticCard(modifier = Modifier.testTag("connectivity_card")) {
        SectionHeader(
            title = "Connectivity",
            subtitle = connectivity.connectionStatus,
            icon = transportIcon,
            iconShape = BonnetMaterialShapes.Clover4.toShape(),
            iconContainerColor = scheme.primaryContainer,
            iconTint = scheme.onPrimaryContainer,
            trailing = { StatusPill(text = connectivity.activeTransport, tone = tone) }
        )
        Spacer(modifier = Modifier.height(14.dp))
        FilledTonalButton(
            onClick = onOpenSpeedTest,
            shape = CircleShape,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 50.dp)
                .testTag("network_speed_test_button")
        ) {
            Icon(AppIcons.Outlined.Speed, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Run Internet Speed Test")
        }
        Spacer(modifier = Modifier.height(12.dp))

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = amoledCardBorder(0.55f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp)
                ) {
                    Text(
                        text = "Mask IP Addresses",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Redact host octets/hextets before sharing screenshots",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = maskIpEnabled,
                    onCheckedChange = { maskIpEnabled = it },
                    modifier = Modifier.testTag("network_mask_ip_switch")
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))

        val rows = remember(connectivity, tone, maskIpEnabled) {
            val ipv4Display = connectivity.ipv4Address?.let {
                if (maskIpEnabled) FormatUtils.maskIpAddress(it) else it
            } ?: "Unavailable"
            val ipv6Display = connectivity.ipv6Address?.let {
                if (maskIpEnabled) FormatUtils.maskIpAddress(it) else it
            } ?: "Unavailable"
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
                add(SpecRow("IPv4 Address", ipv4Display, isMonospace = true))
                add(SpecRow("IPv6 Address", ipv6Display, isMonospace = true))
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

        ExpressiveSpecGroup(rows = rows, onCopy = onCopy)

        val combinedPrivacyNote = remember(connectivity.privacyNotes) {
            val cleaned = connectivity.privacyNotes.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
            when {
                cleaned.isEmpty() -> null
                cleaned.size == 1 -> cleaned.first()
                else -> cleaned.joinToString("\n") { "• $it" }
            }
        }
        if (combinedPrivacyNote != null) {
            Spacer(modifier = Modifier.height(12.dp))
            NoticeBanner(text = combinedPrivacyNote, tone = StatusTone.NEUTRAL, icon = Icons.Outlined.Info)
        }
    }
}
