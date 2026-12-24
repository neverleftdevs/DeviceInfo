package com.example.ui.screens

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AppSettings
import com.example.model.CopyMode
import com.example.model.StatusTone
import com.example.model.ThemeMode
import com.example.model.UpdateChannel
import com.example.ui.components.DiagnosticCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.amoledCardBorder
import com.example.ui.theme.BackgroundAmoled
import com.example.ui.theme.BackgroundDark
import com.example.ui.theme.BackgroundLight
import com.example.ui.theme.DeviceInfoMotion
import com.example.ui.theme.MonoCaptionStyle
import com.example.util.ExternalLinkOpener
import com.example.util.InstalledAppVersionReader
import com.example.ui.theme.AppIcons

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    hasUpdateBadge: Boolean,
    onSelectTheme: (ThemeMode) -> Unit,
    onToggleDynamicColor: (Boolean) -> Unit,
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
    onOpenChangelog: () -> Unit = {},
    onOpenSupport: () -> Unit = {},
    onOpenWelcome: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val installedVersion = remember(context) { InstalledAppVersionReader.read(context) }
    var showPrivacyDialog by rememberSaveable { mutableStateOf(false) }
    var showLicensesDialog by rememberSaveable { mutableStateOf(false) }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            icon = { Icon(AppIcons.Outlined.PrivacyTip, contentDescription = null) },
            title = { Text(stringResource(R.string.settings_privacy)) },
            text = { Text(stringResource(R.string.privacy_statement_full)) },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) {
                    Text("Close")
                }
            }
        )
    }

    if (showLicensesDialog) {
        AlertDialog(
            onDismissRequest = { showLicensesDialog = false },
            icon = { Icon(AppIcons.Outlined.Description, contentDescription = null) },
            title = { Text(stringResource(R.string.settings_licenses)) },
            text = {
                Text(
                    "Bonnet is licensed under the Apache License, Version 2.0.\n\n" +
                        "Key Open-Source Libraries:\n" +
                        "• Jetpack Compose & Material 3 (Apache 2.0)\n" +
                        "• AndroidX Core, Lifecycle, Navigation, DataStore (Apache 2.0)\n" +
                        "• Kotlin Coroutines (Apache 2.0)\n" +
                        "• Shizuku API & Provider (MIT / Apache 2.0)\n" +
                        "• Retrofit, OkHttp, Moshi (Apache 2.0)\n" +
                        "• Android System Typography (Follows active device font)"
                )
            },
            confirmButton = {
                TextButton(onClick = { showLicensesDialog = false }) {
                    Text("Close")
                }
            }
        )
    }

    val dynamicColorSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.screen_settings),
                        style = MaterialTheme.typography.headlineSmall,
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
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("settings_screen_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Appearance
            item(key = "appearance", contentType = "settings_card") {
                DiagnosticCard {
                    SectionHeader(
                        title = stringResource(R.string.settings_appearance),
                        subtitle = "Material You & theme preference",
                        icon = AppIcons.Outlined.Palette
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = stringResource(R.string.settings_theme),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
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
                    ThemeModeSelector(
                        options = themeOptions,
                        selectedMode = settings.themeMode,
                        onSelectTheme = onSelectTheme
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    ThemeModeSummaryRow(themeMode = settings.themeMode)

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.settings_dynamic_color),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = when {
                                    !dynamicColorSupported -> stringResource(R.string.settings_dynamic_color_unsupported)
                                    settings.themeMode == ThemeMode.AMOLED -> stringResource(R.string.settings_dynamic_color_amoled_desc)
                                    else -> stringResource(R.string.settings_dynamic_color_desc)
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.dynamicColor && dynamicColorSupported,
                            onCheckedChange = onToggleDynamicColor,
                            enabled = dynamicColorSupported,
                            modifier = Modifier.testTag("dynamic_color_switch")
                        )
                    }
                }
            }

            // Tap to Copy Controls
            item(key = "copy_controls", contentType = "settings_card") {
                DiagnosticCard(modifier = Modifier.testTag("settings_copy_mode_card")) {
                    SectionHeader(
                        title = stringResource(R.string.settings_copy_section),
                        subtitle = stringResource(R.string.settings_copy_subtitle),
                        icon = AppIcons.Outlined.ContentCopy
                    )
                    Spacer(modifier = Modifier.height(12.dp))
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
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    ) {
                        Text(
                            text = when (settings.copyMode) {
                                CopyMode.ALL -> stringResource(R.string.settings_copy_all_desc)
                                CopyMode.IMPORTANT -> stringResource(R.string.settings_copy_important_desc)
                                CopyMode.NONE -> stringResource(R.string.settings_copy_none_desc)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }
            }

            // Diagnostics & Updates
            item(key = "updates_diagnostics", contentType = "settings_card") {
                DiagnosticCard {
                    SectionHeader(
                        title = "Diagnostics & Updates",
                        subtitle = "Data refresh and official GitHub releases",
                        icon = AppIcons.Outlined.SystemUpdate
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    SettingsActionRow(
                        icon = Icons.Outlined.Refresh,
                        title = stringResource(R.string.settings_refresh_all),
                        subtitle = stringResource(R.string.settings_refresh_all_desc),
                        onClick = onRefreshAll,
                        testTag = "settings_refresh_all_row"
                    )
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                    )
                    SettingsActionRow(
                        icon = AppIcons.Outlined.PictureAsPdf,
                        title = stringResource(R.string.export_report_title),
                        subtitle = if (isExportingReport) {
                            stringResource(R.string.export_report_preparing)
                        } else {
                            stringResource(R.string.export_report_desc)
                        },
                        onClick = { if (!isExportingReport) onExportReportPdf() },
                        testTag = "settings_export_pdf_row"
                    )
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                    )
                    SettingsActionRow(
                        icon = AppIcons.Outlined.SystemUpdate,
                        title = stringResource(R.string.settings_check_updates),
                        subtitle = stringResource(R.string.settings_check_updates_desc),
                        badgeText = if (hasUpdateBadge) "Update" else null,
                        onClick = onOpenUpdates,
                        testTag = "settings_check_updates_row"
                    )
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.settings_update_channel),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(8.dp))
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
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                        ) {
                            Text(
                                text = when (settings.updateChannel) {
                                    UpdateChannel.STABLE -> stringResource(R.string.settings_update_channel_stable_desc)
                                    UpdateChannel.PRERELEASE -> stringResource(R.string.settings_update_channel_prerelease_desc)
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                    }
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.settings_auto_check_updates),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.settings_auto_check_updates_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.autoCheckUpdates,
                            onCheckedChange = onToggleAutoCheckUpdates,
                            modifier = Modifier.testTag("auto_check_updates_switch")
                        )
                    }
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.settings_update_notifications),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = when {
                                    !hasNotificationPermission -> stringResource(R.string.settings_update_notifications_perm_needed)
                                    !settings.updateNotificationsEnabled -> stringResource(R.string.settings_update_notifications_desc_off)
                                    settings.updateChannel == UpdateChannel.PRERELEASE -> stringResource(R.string.settings_update_notifications_desc_prerelease)
                                    else -> stringResource(R.string.settings_update_notifications_desc_stable)
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.updateNotificationsEnabled && hasNotificationPermission,
                            onCheckedChange = onToggleUpdateNotifications,
                            modifier = Modifier.testTag("update_notifications_switch")
                        )
                    }
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.settings_auto_install_shizuku),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (isShizukuConnected) {
                                    stringResource(R.string.settings_auto_install_shizuku_desc)
                                } else {
                                    stringResource(R.string.settings_auto_install_shizuku_inactive)
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.autoInstallUpdatesWithShizuku,
                            onCheckedChange = onToggleAutoInstallShizuku,
                            modifier = Modifier.testTag("auto_install_shizuku_switch")
                        )
                    }
                }
            }

            // About, Licenses & Privacy
            item(key = "about_info", contentType = "settings_card") {
                DiagnosticCard {
                    SectionHeader(
                        title = stringResource(R.string.settings_info_section),
                        subtitle = "neverleftdevs · Apache License 2.0",
                        icon = Icons.Outlined.Info
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    SettingsActionRow(
                        icon = AppIcons.Outlined.WavingHand,
                        title = stringResource(R.string.settings_welcome_row_title),
                        subtitle = stringResource(R.string.settings_welcome_row_desc),
                        onClick = onOpenWelcome,
                        testTag = "settings_welcome_row"
                    )
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                    )
                    SettingsActionRow(
                        icon = AppIcons.Outlined.AutoAwesome,
                        title = stringResource(R.string.changelog_row_title),
                        subtitle = stringResource(R.string.changelog_row_desc),
                        onClick = onOpenChangelog,
                        testTag = "settings_changelog_row"
                    )
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                    )
                    SettingsActionRow(
                        icon = Icons.Outlined.FavoriteBorder,
                        title = stringResource(R.string.support_row_title),
                        subtitle = stringResource(R.string.support_row_desc),
                        onClick = onOpenSupport,
                        testTag = "settings_support_row"
                    )
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                    )
                    SettingsActionRow(
                        icon = Icons.Outlined.Info,
                        title = stringResource(R.string.settings_about),
                        subtitle = stringResource(R.string.settings_about_desc),
                        onClick = onOpenAbout,
                        testTag = "settings_about_row"
                    )
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                    )
                    SettingsActionRow(
                        icon = AppIcons.Outlined.Description,
                        title = stringResource(R.string.settings_licenses),
                        subtitle = stringResource(R.string.settings_licenses_desc),
                        onClick = { showLicensesDialog = true },
                        testTag = "settings_licenses_row"
                    )
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                    )
                    SettingsActionRow(
                        icon = AppIcons.Outlined.PrivacyTip,
                        title = stringResource(R.string.settings_privacy),
                        subtitle = stringResource(R.string.settings_privacy_desc),
                        onClick = { showPrivacyDialog = true },
                        testTag = "settings_privacy_row"
                    )
                }
            }

            // Version Footer
            item(key = "version_footer", contentType = "version_footer") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Bonnet v${installedVersion.versionName} (${installedVersion.versionCode})",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${context.packageName} · ${stringResource(R.string.developer_name)}",
                        style = MonoCaptionStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                    )
                }
            }

            // Minimal Social Links Section (very bottom below all settings & About)
            item(key = "social_links", contentType = "social_links") {
                SettingsSocialLinksSection(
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
        }
    }
}

@Composable
private fun SettingsSocialLinksSection(
    onOpenGitHub: () -> Unit,
    onOpenInstagram: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 2.dp, bottom = 14.dp)
            .testTag("settings_social_links"),
        horizontalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SettingsSocialLinkItem(
            iconRes = R.drawable.ic_brand_github,
            label = stringResource(R.string.social_github),
            contentDescription = stringResource(R.string.cd_social_github),
            onClick = onOpenGitHub,
            testTag = "settings_social_github"
        )
        SettingsSocialLinkItem(
            iconRes = R.drawable.ic_brand_instagram,
            label = stringResource(R.string.social_instagram),
            contentDescription = stringResource(R.string.cd_social_instagram),
            onClick = onOpenInstagram,
            testTag = "settings_social_instagram"
        )
    }
}

@Composable
private fun SettingsSocialLinkItem(
    iconRes: Int,
    label: String,
    contentDescription: String,
    onClick: () -> Unit,
    testTag: String
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = amoledCardBorder(0.6f),
            modifier = Modifier.size(44.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    painter = painterResource(id = iconRes),
                    contentDescription = contentDescription,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String,
    badgeText: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 4.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        AnimatedVisibility(
            visible = badgeText != null,
            enter = fadeIn(tween(DeviceInfoMotion.DURATION_FAST_MS)),
            exit = fadeOut(tween(DeviceInfoMotion.DURATION_FAST_MS))
        ) {
            badgeText?.let { badge ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Spacer(modifier = Modifier.width(8.dp))
                    StatusPill(text = badge, tone = StatusTone.POSITIVE)
                }
            }
        }
        Spacer(modifier = Modifier.width(4.dp))
        Icon(
            imageVector = AppIcons.Rounded.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ThemeModeSelector(
    options: List<Pair<ThemeMode, String>>,
    selectedMode: ThemeMode,
    onSelectTheme: (ThemeMode) -> Unit
) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        if (maxWidth >= 520.dp) {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                options.forEachIndexed { idx, (mode, label) ->
                    SegmentedButton(
                        selected = selectedMode == mode,
                        onClick = { onSelectTheme(mode) },
                        shape = SegmentedButtonDefaults.itemShape(idx, options.size),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("theme_option_${mode.name.lowercase()}")
                    ) {
                        Text(
                            text = label,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        } else {
            val rows = options.chunked(2)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rows.forEach { rowOptions ->
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        rowOptions.forEachIndexed { idx, (mode, label) ->
                            SegmentedButton(
                                selected = selectedMode == mode,
                                onClick = { onSelectTheme(mode) },
                                shape = SegmentedButtonDefaults.itemShape(idx, rowOptions.size),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("theme_option_${mode.name.lowercase()}")
                            ) {
                                Text(
                                    text = label,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemeModeSummaryRow(themeMode: ThemeMode) {
    val description = when (themeMode) {
        ThemeMode.SYSTEM -> "Follows Android system Light or Dark appearance automatically"
        ThemeMode.LIGHT -> "Bright canvas with crisp cobalt accents and soft tinted cards"
        ThemeMode.DARK -> "Elevated slate-charcoal dark surfaces for comfortable low-light viewing"
        ThemeMode.AMOLED -> "Pure black (#000000) background with deep outlined surfaces for OLED displays"
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ThemeModeSwatch(mode = themeMode)
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ThemeModeSwatch(mode: ThemeMode) {
    val borderColor = MaterialTheme.colorScheme.outline
    Surface(
        shape = CircleShape,
        border = BorderStroke(1.dp, borderColor),
        color = BackgroundLight,
        modifier = Modifier.size(16.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            when (mode) {
                ThemeMode.SYSTEM -> {
                    drawArc(
                        color = BackgroundLight,
                        startAngle = 90f,
                        sweepAngle = 180f,
                        useCenter = true
                    )
                    drawArc(
                        color = BackgroundDark,
                        startAngle = 270f,
                        sweepAngle = 180f,
                        useCenter = true
                    )
                }
                ThemeMode.LIGHT -> drawCircle(color = BackgroundLight)
                ThemeMode.DARK -> drawCircle(color = BackgroundDark)
                ThemeMode.AMOLED -> drawCircle(color = BackgroundAmoled)
            }
        }
    }
}
