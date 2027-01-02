package com.example.ui.screens

import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AppSettings
import com.example.model.CopyMode
import com.example.model.ThemeMode
import com.example.model.UpdateChannel
import com.example.ui.components.BonnetMaterialShapes
import com.example.ui.components.amoledCardBorder
import com.example.ui.theme.AppIcons
import com.example.ui.theme.DeviceInfoMotion
import com.example.ui.theme.LocalIsAmoledTheme
import com.example.ui.theme.LocalStatusColors
import com.example.ui.theme.MonoCaptionStyle
import com.example.util.ExternalLinkOpener
import com.example.util.InstalledAppVersionReader

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    hasUpdateBadge: Boolean,
    onSelectTheme: (ThemeMode) -> Unit,
    onToggleDynamicColor: (Boolean) -> Unit,
    onToggleFloatingNavBar: (Boolean) -> Unit = {},
    onToggleAutoCheckUpdates: (Boolean) -> Unit,
    onRefreshAll: () -> Unit,
    onOpenUpdates: () -> Unit,
    onOpenAbout: () -> Unit,
    onBack: () -> Unit,
    isExportingReport: Boolean = false,
    onExportReportPdf: () -> Unit = {},
    onLinkOpenFailed: (String) -> Unit = {},
    isShizukuConnected: Boolean = false,
    onToggleAutoInstallShizuku: (Boolean) -> Unit = {},
    onSelectCopyMode: (CopyMode) -> Unit = {},
    onSelectUpdateChannel: (UpdateChannel) -> Unit = {},
    hasNotificationPermission: Boolean = true,
    onToggleUpdateNotifications: (Boolean) -> Unit = {},
    onToggleThermalAlerts: (Boolean) -> Unit = {},
    onSelectThermalThreshold: (Float) -> Unit = {},
    onToggleBatteryLowAlert: (Boolean) -> Unit = {},
    onSelectBatteryLowThreshold: (Int) -> Unit = {},
    onToggleSlowChargingAlert: (Boolean) -> Unit = {},
    onOpenSummaryCard: (() -> Unit)? = null,
    onOpenHardwareTests: (() -> Unit)? = null,
    onPinVitalsWidget: (() -> Unit)? = null,
    onOpenChangelog: () -> Unit = {},
    onOpenSupport: () -> Unit = {},
    onOpenWelcome: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val installedVersion = remember(context) { InstalledAppVersionReader.read(context) }

    val dynamicColorSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    val statusColors = LocalStatusColors.current

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.screen_settings),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("settings_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                },
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxSize()
                    .testTag("settings_screen_list"),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 4.dp,
                    bottom = 28.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Identity & Live Status Banner
                item(key = "identity_banner", contentType = "banner") {
                    SettingsIdentityBanner(
                        versionName = installedVersion.versionName,
                        versionCode = installedVersion.versionCode,
                        updateChannel = settings.updateChannel,
                        hasUpdateBadge = hasUpdateBadge,
                        isShizukuConnected = isShizukuConnected,
                        onOpenUpdates = onOpenUpdates
                    )
                }

                // Section: Appearance
                item(key = "appearance", contentType = "settings_group") {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        SettingsSectionLabel(text = stringResource(R.string.settings_appearance))

                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = SettingsGroupShapes.Top,
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = amoledCardBorder(0.65f)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.settings_theme),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    val systemLabel = stringResource(R.string.settings_theme_system)
                                    val lightLabel = stringResource(R.string.settings_theme_light)
                                    val darkLabel = stringResource(R.string.settings_theme_dark)
                                    val amoledLabel = stringResource(R.string.settings_theme_amoled)
                                    val themeOptions = remember(systemLabel, lightLabel, darkLabel, amoledLabel) {
                                        listOf(
                                            ThemeMode.SYSTEM to systemLabel,
                                            ThemeMode.LIGHT to lightLabel,
                                            ThemeMode.DARK to darkLabel,
                                            ThemeMode.AMOLED to amoledLabel
                                        )
                                    }
                                    ThemePreviewGrid(
                                        options = themeOptions,
                                        selectedMode = settings.themeMode,
                                        onSelectTheme = onSelectTheme
                                    )
                                    ThemeModeSummaryStrip(themeMode = settings.themeMode)
                                }
                            }

                            SettingsGroupedSwitchRow(
                                icon = AppIcons.Outlined.Palette,
                                title = stringResource(R.string.settings_dynamic_color),
                                subtitle = when {
                                    !dynamicColorSupported -> stringResource(R.string.settings_dynamic_color_unsupported)
                                    settings.themeMode == ThemeMode.AMOLED -> stringResource(R.string.settings_dynamic_color_amoled_desc)
                                    else -> stringResource(R.string.settings_dynamic_color_desc)
                                },
                                checked = settings.dynamicColor && dynamicColorSupported,
                                onCheckedChange = onToggleDynamicColor,
                                enabled = dynamicColorSupported,
                                shape = SettingsGroupShapes.Middle,
                                switchTestTag = "dynamic_color_switch",
                                iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                                iconBadgeShape = BonnetMaterialShapes.Clover4.toShape()
                            )

                            SettingsGroupedSwitchRow(
                                icon = AppIcons.Outlined.Dashboard,
                                title = stringResource(R.string.settings_floating_nav_bar),
                                subtitle = if (settings.floatingNavBar) {
                                    stringResource(R.string.settings_floating_nav_bar_desc_on)
                                } else {
                                    stringResource(R.string.settings_floating_nav_bar_desc_off)
                                },
                                checked = settings.floatingNavBar,
                                onCheckedChange = onToggleFloatingNavBar,
                                shape = SettingsGroupShapes.Bottom,
                                switchTestTag = "floating_nav_bar_switch",
                                iconContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                iconTint = MaterialTheme.colorScheme.onTertiaryContainer,
                                iconBadgeShape = BonnetMaterialShapes.Cookie9.toShape()
                            )
                        }
                    }
                }

                // Section: Data & Interaction (Tap to Copy)
                item(key = "copy_controls", contentType = "settings_group") {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        SettingsSectionLabel(text = stringResource(R.string.settings_group_interaction))

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_copy_mode_card"),
                            shape = SettingsGroupShapes.Single,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = amoledCardBorder(0.65f)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    SettingsIconBadge(
                                        icon = AppIcons.Outlined.ContentCopy,
                                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                                        shape = BonnetMaterialShapes.Diamond.toShape()
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.settings_copy_section),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = stringResource(R.string.settings_copy_subtitle),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                val allLabel = stringResource(R.string.settings_copy_all)
                                val importantLabel = stringResource(R.string.settings_copy_important)
                                val noneLabel = stringResource(R.string.settings_copy_none)
                                val copyOptions = remember(allLabel, importantLabel, noneLabel) {
                                    listOf(
                                        CopyMode.ALL to allLabel,
                                        CopyMode.IMPORTANT to importantLabel,
                                        CopyMode.NONE to noneLabel
                                    )
                                }
                                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                    copyOptions.forEachIndexed { idx, (mode, label) ->
                                        SegmentedButton(
                                            selected = settings.copyMode == mode,
                                            onClick = { onSelectCopyMode(mode) },
                                            shape = SegmentedButtonDefaults.itemShape(idx, copyOptions.size),
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("copy_mode_option_${mode.name.lowercase()}")
                                        ) {
                                            Text(
                                                text = label,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }

                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
                                ) {
                                    val copyDesc = when (settings.copyMode) {
                                        CopyMode.ALL -> stringResource(R.string.settings_copy_all_desc)
                                        CopyMode.IMPORTANT -> stringResource(R.string.settings_copy_important_desc)
                                        CopyMode.NONE -> stringResource(R.string.settings_copy_none_desc)
                                    }
                                    AnimatedContent(
                                        targetState = copyDesc,
                                        transitionSpec = {
                                            fadeIn(tween(DeviceInfoMotion.DURATION_FAST_MS)) togetherWith
                                                fadeOut(tween(DeviceInfoMotion.DURATION_FAST_MS))
                                        },
                                        label = "copyModeSummary"
                                    ) { text ->
                                        Text(
                                            text = text,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 10.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }



                // Section: Diagnostics & Tools (Quick Action Tiles)
                item(key = "diagnostics_tools", contentType = "settings_group") {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        SettingsSectionLabel(text = stringResource(R.string.settings_group_diagnostics))

                        val fontScale = LocalDensity.current.fontScale
                        val refreshCardBg = MaterialTheme.colorScheme.surfaceContainerLow
                        val pdfCardBg = MaterialTheme.colorScheme.surfaceContainerLow
                        val cloverShape = BonnetMaterialShapes.Clover4.toShape()
                        val burstShape = BonnetMaterialShapes.SoftBurst.toShape()
                        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                            val stackVertically = maxWidth < 340.dp || fontScale > 1.35f
                            if (stackVertically) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    SettingsQuickActionTile(
                                        icon = Icons.Outlined.Refresh,
                                        title = stringResource(R.string.settings_refresh_all),
                                        subtitle = stringResource(R.string.settings_refresh_all_desc),
                                        onClick = onRefreshAll,
                                        testTag = "settings_refresh_all_row",
                                        containerColor = refreshCardBg,
                                        contentColor = MaterialTheme.colorScheme.primary,
                                        iconBadgeShape = cloverShape,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    SettingsQuickActionTile(
                                        icon = AppIcons.Outlined.PictureAsPdf,
                                        title = stringResource(R.string.export_report_title),
                                        subtitle = if (isExportingReport) {
                                            stringResource(R.string.export_report_preparing)
                                        } else {
                                            stringResource(R.string.export_report_desc)
                                        },
                                        onClick = { if (!isExportingReport) onExportReportPdf() },
                                        testTag = "settings_export_pdf_row",
                                        containerColor = pdfCardBg,
                                        contentColor = MaterialTheme.colorScheme.tertiary,
                                        iconBadgeShape = burstShape,
                                        isBusy = isExportingReport,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    SettingsQuickActionTile(
                                        icon = Icons.Outlined.Refresh,
                                        title = stringResource(R.string.settings_refresh_all),
                                        subtitle = stringResource(R.string.settings_refresh_all_desc),
                                        onClick = onRefreshAll,
                                        testTag = "settings_refresh_all_row",
                                        containerColor = refreshCardBg,
                                        contentColor = MaterialTheme.colorScheme.primary,
                                        iconBadgeShape = cloverShape,
                                        modifier = Modifier.weight(1f)
                                    )
                                    SettingsQuickActionTile(
                                        icon = AppIcons.Outlined.PictureAsPdf,
                                        title = stringResource(R.string.export_report_title),
                                        subtitle = if (isExportingReport) {
                                            stringResource(R.string.export_report_preparing)
                                        } else {
                                            stringResource(R.string.export_report_desc)
                                        },
                                        onClick = { if (!isExportingReport) onExportReportPdf() },
                                        testTag = "settings_export_pdf_row",
                                        containerColor = pdfCardBg,
                                        contentColor = MaterialTheme.colorScheme.tertiary,
                                        iconBadgeShape = burstShape,
                                        isBusy = isExportingReport,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        if (onOpenSummaryCard != null || onOpenHardwareTests != null || onPinVitalsWidget != null) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                val extraActions = buildList {
                                    if (onOpenSummaryCard != null) {
                                        add(
                                            Triple(
                                                "Share Summary Card",
                                                "Export redacted PNG, Markdown, or JSON snapshot",
                                                onOpenSummaryCard
                                            )
                                        )
                                    }
                                    if (onOpenHardwareTests != null) {
                                        add(
                                            Triple(
                                                "Hardware Self-Tests",
                                                "Dead pixel, multi-touch, speaker/mic, haptics & live sensors",
                                                onOpenHardwareTests
                                            )
                                        )
                                    }
                                    if (onPinVitalsWidget != null) {
                                        add(
                                            Triple(
                                                "Add Home Screen Widget",
                                                "Pin live Midnight Vitals or Compact Telemetry widget",
                                                onPinVitalsWidget
                                            )
                                        )
                                    }
                                }
                                extraActions.forEachIndexed { idx, (title, subtitle, action) ->
                                    val shape = when {
                                        extraActions.size == 1 -> SettingsGroupShapes.Single
                                        idx == 0 -> SettingsGroupShapes.Top
                                        idx == extraActions.lastIndex -> SettingsGroupShapes.Bottom
                                        else -> SettingsGroupShapes.Middle
                                    }
                                    val icon = when (title) {
                                        "Share Summary Card" -> AppIcons.Lucide.Share2
                                        "Hardware Self-Tests" -> AppIcons.Lucide.Wrench
                                        else -> AppIcons.Lucide.LayoutGrid
                                    }
                                    val testTag = when (title) {
                                        "Share Summary Card" -> "settings_summary_card_row"
                                        "Hardware Self-Tests" -> "settings_hardware_tests_row"
                                        else -> "settings_pin_widget_row"
                                    }
                                    SettingsGroupedActionRow(
                                        icon = icon,
                                        title = title,
                                        subtitle = subtitle,
                                        shape = shape,
                                        onClick = action,
                                        testTag = testTag,
                                        iconContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                                        iconBadgeShape = BonnetMaterialShapes.Cookie7.toShape()
                                    )
                                }
                            }
                        }
                    }
                }

                // Section: Updates & Automation
                item(key = "updates_automation", contentType = "settings_group") {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        SettingsSectionLabel(text = stringResource(R.string.settings_group_updates))

                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            SettingsGroupedActionRow(
                                icon = AppIcons.Outlined.SystemUpdate,
                                title = stringResource(R.string.settings_check_updates),
                                subtitle = stringResource(R.string.settings_check_updates_desc),
                                badgeText = if (hasUpdateBadge) "Update" else null,
                                shape = SettingsGroupShapes.Top,
                                onClick = onOpenUpdates,
                                testTag = "settings_check_updates_row",
                                iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                                iconBadgeShape = BonnetMaterialShapes.Cookie9.toShape()
                            )

                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = SettingsGroupShapes.Middle,
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = amoledCardBorder(0.65f)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.settings_update_channel),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    val stableChannelLabel = stringResource(R.string.settings_update_channel_stable)
                                    val prereleaseChannelLabel = stringResource(R.string.settings_update_channel_prerelease)
                                    val channelOptions = remember(stableChannelLabel, prereleaseChannelLabel) {
                                        listOf(
                                            UpdateChannel.STABLE to stableChannelLabel,
                                            UpdateChannel.PRERELEASE to prereleaseChannelLabel
                                        )
                                    }
                                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                        channelOptions.forEachIndexed { idx, (channel, label) ->
                                            SegmentedButton(
                                                selected = settings.updateChannel == channel,
                                                onClick = { onSelectUpdateChannel(channel) },
                                                shape = SegmentedButtonDefaults.itemShape(idx, channelOptions.size),
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .testTag("update_channel_option_${channel.name.lowercase()}")
                                            ) {
                                                Text(
                                                    text = label,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainer,
                                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
                                    ) {
                                        Text(
                                            text = when (settings.updateChannel) {
                                                UpdateChannel.STABLE -> stringResource(R.string.settings_update_channel_stable_desc)
                                                UpdateChannel.PRERELEASE -> stringResource(R.string.settings_update_channel_prerelease_desc)
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                        )
                                    }
                                }
                            }

                            SettingsGroupedSwitchRow(
                                icon = AppIcons.Outlined.Timer,
                                title = stringResource(R.string.settings_auto_check_updates),
                                subtitle = stringResource(R.string.settings_auto_check_updates_desc),
                                checked = settings.autoCheckUpdates,
                                onCheckedChange = onToggleAutoCheckUpdates,
                                shape = SettingsGroupShapes.Middle,
                                switchTestTag = "auto_check_updates_switch",
                                iconContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                                iconBadgeShape = BonnetMaterialShapes.Diamond.toShape()
                            )

                            SettingsGroupedSwitchRow(
                                icon = AppIcons.Outlined.NotificationsActive,
                                title = stringResource(R.string.settings_update_notifications),
                                subtitle = when {
                                    !hasNotificationPermission -> stringResource(R.string.settings_update_notifications_perm_needed)
                                    !settings.updateNotificationsEnabled -> stringResource(R.string.settings_update_notifications_desc_off)
                                    settings.updateChannel == UpdateChannel.PRERELEASE -> stringResource(R.string.settings_update_notifications_desc_prerelease)
                                    else -> stringResource(R.string.settings_update_notifications_desc_stable)
                                },
                                checked = settings.updateNotificationsEnabled && hasNotificationPermission,
                                onCheckedChange = onToggleUpdateNotifications,
                                shape = SettingsGroupShapes.Middle,
                                switchTestTag = "update_notifications_switch",
                                iconContainerColor = if (hasNotificationPermission) {
                                    MaterialTheme.colorScheme.secondaryContainer
                                } else {
                                    statusColors.warningContainer
                                },
                                iconTint = if (hasNotificationPermission) {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                } else {
                                    statusColors.onWarningContainer
                                },
                                iconBadgeShape = BonnetMaterialShapes.SoftBurst.toShape(),
                                subtitleColor = if (hasNotificationPermission) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    statusColors.warning
                                }
                            )

                            SettingsGroupedSwitchRow(
                                icon = AppIcons.Outlined.InstallMobile,
                                title = stringResource(R.string.settings_auto_install_shizuku),
                                subtitle = if (isShizukuConnected) {
                                    stringResource(R.string.settings_auto_install_shizuku_desc)
                                } else {
                                    stringResource(R.string.settings_auto_install_shizuku_inactive)
                                },
                                checked = settings.autoInstallUpdatesWithShizuku,
                                onCheckedChange = onToggleAutoInstallShizuku,
                                shape = SettingsGroupShapes.Bottom,
                                switchTestTag = "auto_install_shizuku_switch",
                                iconContainerColor = if (isShizukuConnected) {
                                    statusColors.positiveContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                                iconBadgeShape = BonnetMaterialShapes.Arch.toShape(),
                                iconTint = if (isShizukuConnected) {
                                    statusColors.onPositiveContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }

                // Section: Thermal & Battery Alerts
                item(key = "thermal_battery_alerts", contentType = "settings_group") {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        SettingsSectionLabel(text = "Thermal & Battery Alerts")

                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            SettingsGroupedSwitchRow(
                                icon = AppIcons.Lucide.Thermometer,
                                title = "High battery temperature alert",
                                subtitle = if (!hasNotificationPermission) {
                                    "Notification permission required to send thermal alerts"
                                } else {
                                    "Notify when battery reaches ${settings.thermalAlertThresholdCelsius.toInt()}°C or overheats"
                                },
                                checked = settings.thermalAlertsEnabled && hasNotificationPermission,
                                onCheckedChange = onToggleThermalAlerts,
                                shape = SettingsGroupShapes.Top,
                                switchTestTag = "thermal_alerts_switch",
                                iconContainerColor = statusColors.warningContainer,
                                iconTint = statusColors.onWarningContainer,
                                iconBadgeShape = BonnetMaterialShapes.SoftBurst.toShape()
                            )

                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = SettingsGroupShapes.Middle,
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = amoledCardBorder(0.65f)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Thermal alert threshold",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    val tempOptions = remember { listOf(40f, 42f, 45f, 48f) }
                                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                        tempOptions.forEachIndexed { idx, temp ->
                                            SegmentedButton(
                                                selected = settings.thermalAlertThresholdCelsius.toInt() == temp.toInt(),
                                                onClick = { onSelectThermalThreshold(temp) },
                                                shape = SegmentedButtonDefaults.itemShape(idx, tempOptions.size),
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .testTag("thermal_threshold_${temp.toInt()}")
                                            ) {
                                                Text("${temp.toInt()}°C", maxLines = 1)
                                            }
                                        }
                                    }
                                }
                            }

                            SettingsGroupedSwitchRow(
                                icon = AppIcons.Lucide.Battery,
                                title = "Low battery alert",
                                subtitle = if (!hasNotificationPermission) {
                                    "Notification permission required to send battery alerts"
                                } else {
                                    "Notify when battery discharges to ${settings.batteryLowThresholdPercent}% or lower"
                                },
                                checked = settings.batteryLowAlertEnabled && hasNotificationPermission,
                                onCheckedChange = onToggleBatteryLowAlert,
                                shape = SettingsGroupShapes.Middle,
                                switchTestTag = "battery_low_alert_switch",
                                iconContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                                iconBadgeShape = BonnetMaterialShapes.Cookie7.toShape()
                            )

                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = SettingsGroupShapes.Middle,
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = amoledCardBorder(0.65f)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Low battery threshold",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    val lowOptions = remember { listOf(15, 20, 25) }
                                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                        lowOptions.forEachIndexed { idx, pct ->
                                            SegmentedButton(
                                                selected = settings.batteryLowThresholdPercent == pct,
                                                onClick = { onSelectBatteryLowThreshold(pct) },
                                                shape = SegmentedButtonDefaults.itemShape(idx, lowOptions.size),
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .testTag("battery_low_threshold_$pct")
                                            ) {
                                                Text("$pct%", maxLines = 1)
                                            }
                                        }
                                    }
                                }
                            }

                            SettingsGroupedSwitchRow(
                                icon = AppIcons.Lucide.Zap,
                                title = "Slow charging alert",
                                subtitle = if (!hasNotificationPermission) {
                                    "Notification permission required to send charging alerts"
                                } else {
                                    "Notify if charge rate drops below 2.2 W while below 85%"
                                },
                                checked = settings.slowChargingAlertEnabled && hasNotificationPermission,
                                onCheckedChange = onToggleSlowChargingAlert,
                                shape = SettingsGroupShapes.Bottom,
                                switchTestTag = "slow_charging_alert_switch",
                                iconContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                iconTint = MaterialTheme.colorScheme.onTertiaryContainer,
                                iconBadgeShape = BonnetMaterialShapes.Clover4.toShape()
                            )
                        }
                    }
                }

                // Section: About & Support
                item(key = "about_info", contentType = "settings_group") {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        SettingsSectionLabel(text = stringResource(R.string.settings_group_about))

                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            SettingsGroupedActionRow(
                                icon = AppIcons.Outlined.WavingHand,
                                title = stringResource(R.string.settings_welcome_row_title),
                                subtitle = stringResource(R.string.settings_welcome_row_desc),
                                shape = SettingsGroupShapes.Top,
                                onClick = onOpenWelcome,
                                testTag = "settings_welcome_row",
                                iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                                iconBadgeShape = BonnetMaterialShapes.Cookie9.toShape()
                            )
                            SettingsGroupedActionRow(
                                icon = AppIcons.Outlined.AutoAwesome,
                                title = stringResource(R.string.changelog_row_title),
                                subtitle = stringResource(R.string.changelog_row_desc),
                                shape = SettingsGroupShapes.Middle,
                                onClick = onOpenChangelog,
                                testTag = "settings_changelog_row",
                                iconContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                                iconBadgeShape = BonnetMaterialShapes.SoftBurst.toShape()
                            )
                            SettingsGroupedActionRow(
                                icon = Icons.Outlined.Info,
                                title = stringResource(R.string.settings_about),
                                subtitle = stringResource(R.string.settings_about_desc),
                                shape = SettingsGroupShapes.Bottom,
                                onClick = onOpenAbout,
                                testTag = "settings_about_row",
                                iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                                iconBadgeShape = BonnetMaterialShapes.Diamond.toShape()
                            )
                        }
                    }
                }

                // Social Links Pill Bar
                item(key = "social_links", contentType = "social_links") {
                    Spacer(modifier = Modifier.height(2.dp))
                    SettingsSocialLinksBar(
                        onOpenGitHub = {
                            val result = ExternalLinkOpener.openGitHub(context)
                            if (!result.launched) {
                                onLinkOpenFailed(result.feedbackMessage ?: "Unable to open GitHub link.")
                            }
                        },
                        onOpenInstagram = {
                            val result = ExternalLinkOpener.openInstagram(context)
                            if (!result.launched) {
                                onLinkOpenFailed(result.feedbackMessage ?: "Unable to open Instagram link.")
                            }
                        }
                    )
                }

                // Version Footer
                item(key = "version_footer", contentType = "version_footer") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp, bottom = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Bonnet v${installedVersion.versionName} (${installedVersion.versionCode})",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${context.packageName} · ${stringResource(R.string.developer_name)}",
                            style = MonoCaptionStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                    }
                }
            }
        }
    }
}
