package com.example.ui.screens

import android.content.Intent
import androidx.core.net.toUri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.InstallMobile
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.BuildConfig
import com.example.R
import com.example.data.repository.UpdateRepository
import com.example.data.update.ApkInstaller
import com.example.model.ReleaseInfo
import com.example.model.SpecRow
import com.example.model.StatusTone
import com.example.model.UpdateChannel
import com.example.model.UpdateUiState
import com.example.ui.components.DiagnosticCard
import com.example.ui.components.NoticeBanner
import com.example.ui.components.SectionHeader
import com.example.ui.components.SpecRowItem
import com.example.ui.components.StatusPill
import com.example.ui.components.amoledCardBorder
import com.example.ui.theme.DeviceInfoMotion
import com.example.ui.theme.MonoCaptionStyle
import com.example.ui.theme.rememberReducedMotionEnabled
import com.example.util.FormatUtils
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpdateScreen(
    uiState: UpdateUiState,
    onCheckForUpdates: () -> Unit,
    onDownloadAndVerify: (ReleaseInfo) -> Unit,
    onRefreshInstallPermission: () -> Unit,
    onBack: () -> Unit,
    shizukuConnected: Boolean = false,
    onInstallViaShizuku: (ReleaseInfo, String) -> Unit = { _, _ -> },
    updateChannel: UpdateChannel = UpdateChannel.STABLE,
    onSelectUpdateChannel: ((UpdateChannel) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    // Trigger an automatic check when opening the Update screen if idle
    val isIdle = uiState is UpdateUiState.Idle
    LaunchedEffect(isIdle) {
        if (isIdle) {
            onCheckForUpdates()
        }
    }

    // Re-check install permission when returning from Android's Install Unknown Apps screen
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                onRefreshInstallPermission()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun openUrl(url: String) {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
        }
    }

    val reducedMotion = rememberReducedMotionEnabled()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.screen_updates),
                        style = MaterialTheme.typography.headlineSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("updates_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                },
                actions = {
                    val isBusy = uiState is UpdateUiState.Checking ||
                        uiState is UpdateUiState.Downloading ||
                        uiState is UpdateUiState.Verifying ||
                        uiState is UpdateUiState.InstallingViaShizuku
                    IconButton(
                        onClick = onCheckForUpdates,
                        enabled = !isBusy,
                        modifier = Modifier.testTag("updates_recheck_button")
                    ) {
                        if (uiState is UpdateUiState.Checking) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = "Check for updates"
                            )
                        }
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
                .testTag("updates_screen_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Current Installed Version Card
            item(key = "installed_version", contentType = "update_card") {
                DiagnosticCard {
                    SectionHeader(
                        title = "Installed Version",
                        subtitle = stringResource(R.string.update_source_label),
                        icon = Icons.Outlined.SystemUpdate
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    SpecRowItem(
                        row = SpecRow("Version Name", "v${BuildConfig.VERSION_NAME}", isMonospace = true),
                        showDivider = true
                    )
                    SpecRowItem(
                        row = SpecRow("Version Code", BuildConfig.VERSION_CODE.toString(), isMonospace = true),
                        showDivider = true
                    )
                    SpecRowItem(
                        row = SpecRow(
                            label = "Release Channel",
                            value = if (updateChannel == UpdateChannel.PRERELEASE) {
                                "Pre-release & Stable"
                            } else {
                                "Stable releases only"
                            }
                        ),
                        showDivider = onSelectUpdateChannel != null
                    )
                    if (onSelectUpdateChannel != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        val stableLabel = stringResource(R.string.settings_update_channel_stable)
                        val prereleaseLabel = stringResource(R.string.settings_update_channel_prerelease)
                        val channelOptions = remember(stableLabel, prereleaseLabel) {
                            listOf(
                                UpdateChannel.STABLE to stableLabel,
                                UpdateChannel.PRERELEASE to prereleaseLabel
                            )
                        }
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            channelOptions.forEachIndexed { idx, (channel, label) ->
                                SegmentedButton(
                                    selected = updateChannel == channel,
                                    onClick = { onSelectUpdateChannel(channel) },
                                    shape = SegmentedButtonDefaults.itemShape(idx, channelOptions.size),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("updates_channel_option_${channel.name.lowercase()}")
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

            // Dynamic Update State Card
            item(key = "update_state", contentType = "update_state") {
                Box {
                    AnimatedContent(
                        targetState = uiState,
                        contentKey = { state ->
                            when (state) {
                                is UpdateUiState.Idle, is UpdateUiState.Checking -> "checking"
                                is UpdateUiState.UpToDate -> "up_to_date"
                                is UpdateUiState.UpdateAvailable -> "available"
                                is UpdateUiState.Downloading -> "downloading"
                                is UpdateUiState.Verifying -> "verifying"
                                is UpdateUiState.ReadyToInstall -> "ready_to_install"
                                is UpdateUiState.InstallingViaShizuku -> "installing_shizuku"
                                is UpdateUiState.InstalledViaShizuku -> "installed_shizuku"
                                is UpdateUiState.Error -> "error"
                            }
                        },
                        transitionSpec = { DeviceInfoMotion.stateCrossFade(reducedMotion) },
                        label = "update_state_card_transition"
                    ) { currentState ->
                        when (currentState) {
                            is UpdateUiState.Idle, is UpdateUiState.Checking -> {
                        DiagnosticCard {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                modifier = Modifier.padding(vertical = 8.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 3.dp)
                                Column {
                                    Text(
                                        text = "Checking GitHub Releases...",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = if (updateChannel == UpdateChannel.PRERELEASE) {
                                            "Querying neverleftdevs/DeviceInfo for the latest pre-release or stable build"
                                        } else {
                                            "Querying neverleftdevs/DeviceInfo for the latest stable release"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    is UpdateUiState.UpToDate -> {
                        DiagnosticCard {
                            SectionHeader(
                                title = "Up to Date",
                                subtitle = "Installed v${currentState.currentVersion}",
                                icon = Icons.Outlined.CheckCircle,
                                trailing = { StatusPill("Latest", StatusTone.POSITIVE) }
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = if (currentState.latestRelease != null) {
                                    val kind = if (currentState.latestRelease.isPrerelease) "pre-release" else "stable release"
                                    "You are running the latest $kind (v${currentState.latestRelease.versionName}, published ${FormatUtils.formatIsoDate(currentState.latestRelease.publishedAt)})."
                                } else {
                                    val kind = if (updateChannel == UpdateChannel.PRERELEASE) "pre-release or stable" else "stable"
                                    "No newer $kind GitHub release is available for neverleftdevs/DeviceInfo."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                FilledTonalButton(
                                    onClick = onCheckForUpdates,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("updates_check_again_button")
                                ) {
                                    Text("Check Again")
                                }
                                OutlinedButton(
                                    onClick = {
                                        openUrl(currentState.latestRelease?.htmlUrl ?: UpdateRepository.GITHUB_RELEASES_URL)
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("updates_view_github_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("GitHub")
                                }
                            }
                        }
                    }

                    is UpdateUiState.UpdateAvailable -> {
                        val release = currentState.release
                        ReleaseDetailsCard(
                            release = release,
                            badgeText = "Update Available",
                            badgeTone = StatusTone.POSITIVE
                        ) {
                            if (release.apkDownloadUrl == null) {
                                NoticeBanner(
                                    text = "This GitHub release does not attach an APK asset. View the release on GitHub for details.",
                                    tone = StatusTone.WARNING,
                                    icon = Icons.Outlined.ErrorOutline
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                            } else {
                                Button(
                                    onClick = { onDownloadAndVerify(release) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("updates_download_button")
                                ) {
                                    Icon(Icons.Outlined.Download, null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        buildString {
                                            append("Download & Verify APK")
                                            release.apkSizeBytes?.let {
                                                append(" (${FormatUtils.formatBytesBinary(it)})")
                                            }
                                        }
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                            }

                            OutlinedButton(
                                onClick = { openUrl(release.htmlUrl) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("updates_view_release_button")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("View Release on GitHub")
                            }
                        }
                    }

                    is UpdateUiState.Downloading -> {
                        val animatedProgress by animateFloatAsState(
                            targetValue = currentState.progress.coerceIn(0f, 1f),
                            animationSpec = if (reducedMotion) {
                                tween(0)
                            } else {
                                DeviceInfoMotion.meterSpring()
                            },
                            label = "update_download_progress"
                        )
                        DiagnosticCard {
                            SectionHeader(
                                title = "Downloading v${currentState.release.versionName}",
                                subtitle = currentState.release.apkFileName ?: "Release APK",
                                icon = Icons.Outlined.Download
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            if (currentState.totalBytes > 0L) {
                                LinearProgressIndicator(
                                    progress = { animatedProgress },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "${FormatUtils.formatBytesBinary(currentState.downloadedBytes)} / ${FormatUtils.formatBytesBinary(currentState.totalBytes)} (${(currentState.progress * 100).toInt()}%)",
                                    style = MonoCaptionStyle,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "${FormatUtils.formatBytesBinary(currentState.downloadedBytes)} downloaded...",
                                    style = MonoCaptionStyle,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    is UpdateUiState.Verifying -> {
                        DiagnosticCard {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                modifier = Modifier.padding(vertical = 8.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 3.dp)
                                Column {
                                    Text(
                                        text = "Verifying APK Security",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = currentState.stage,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    is UpdateUiState.ReadyToInstall -> {
                        ReleaseDetailsCard(
                            release = currentState.release,
                            badgeText = "Verified",
                            badgeTone = StatusTone.POSITIVE
                        ) {
                            NoticeBanner(
                                text = "SHA-256 checksum and APK signing certificate both match the installed Bonnet release.",
                                tone = StatusTone.POSITIVE,
                                icon = Icons.Outlined.Security
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "SHA-256: ${currentState.verifiedSha256}",
                                style = MonoCaptionStyle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(14.dp))

                            if (shizukuConnected) {
                                FilledTonalButton(
                                    onClick = { onInstallViaShizuku(currentState.release, currentState.apkPath) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("updates_install_shizuku_button")
                                ) {
                                    Icon(Icons.Outlined.InstallMobile, null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Install Silently via Shizuku")
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                            }

                            if (!currentState.canRequestInstall) {
                                NoticeBanner(
                                    text = stringResource(R.string.update_install_permission_needed),
                                    tone = StatusTone.WARNING,
                                    icon = Icons.Outlined.InstallMobile
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Button(
                                    onClick = {
                                        runCatching {
                                            context.startActivity(ApkInstaller.buildInstallPermissionIntent(context))
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("updates_grant_install_perm_button")
                                ) {
                                    Text("Allow Install From Bonnet")
                                }
                            } else {
                                Button(
                                    onClick = {
                                        runCatching {
                                            val file = File(currentState.apkPath)
                                            context.startActivity(ApkInstaller.buildInstallApkIntent(context, file))
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("updates_install_apk_button")
                                ) {
                                    Icon(Icons.Outlined.InstallMobile, null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Install Update (Android Installer)")
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = { openUrl(currentState.release.htmlUrl) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("View Release on GitHub")
                            }
                        }
                    }

                    is UpdateUiState.InstallingViaShizuku -> {
                        DiagnosticCard {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                modifier = Modifier.padding(vertical = 8.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 3.dp)
                                Column {
                                    Text(
                                        text = "Installing via Shizuku",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = currentState.stage,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    is UpdateUiState.InstalledViaShizuku -> {
                        DiagnosticCard {
                            SectionHeader(
                                title = "Update Installed via Shizuku",
                                subtitle = "v${currentState.release.versionName}",
                                icon = Icons.Outlined.CheckCircle,
                                trailing = { StatusPill("Installed", StatusTone.POSITIVE) }
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = currentState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    is UpdateUiState.Error -> {
                        DiagnosticCard {
                            SectionHeader(
                                title = currentState.title,
                                subtitle = "Official GitHub Releases",
                                icon = Icons.Outlined.ErrorOutline,
                                trailing = { StatusPill("Error", StatusTone.WARNING) }
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = currentState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                FilledTonalButton(
                                    onClick = onCheckForUpdates,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("updates_retry_button")
                                ) {
                                    Text("Retry")
                                }
                                OutlinedButton(
                                    onClick = {
                                        openUrl(currentState.releaseUrl ?: UpdateRepository.GITHUB_RELEASES_URL)
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("updates_error_github_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("GitHub")
                                }
                            }
                        }
                    }
                }
                    }
                }
            }

            // Security Guarantee Card
            item(key = "security_notes", contentType = "update_card") {
                DiagnosticCard {
                    SectionHeader(
                        title = "Update Security Guarantees",
                        subtitle = "Verified before Android installer launches",
                        icon = Icons.Outlined.Security
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = buildString {
                            if (updateChannel == UpdateChannel.PRERELEASE) {
                                append("• Fetches latest pre-release and stable builds from github.com/neverleftdevs/DeviceInfo.\n")
                            } else {
                                append("• Fetches only stable, non-prerelease builds from github.com/neverleftdevs/DeviceInfo.\n")
                            }
                            append("• Downloads exclusively over HTTPS from official GitHub release hosts.\n")
                            append("• Validates published SHA-256 checksum before offering installation.\n")
                            append("• Verifies APK signing certificate matches the installed Bonnet signature.\n")
                            append("• Never installs updates silently; always requires explicit Android user confirmation.")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun ReleaseDetailsCard(
    release: ReleaseInfo,
    badgeText: String,
    badgeTone: StatusTone,
    actions: @Composable () -> Unit
) {
    DiagnosticCard {
        SectionHeader(
            title = release.releaseName,
            subtitle = "v${release.versionName} · Published ${FormatUtils.formatIsoDate(release.publishedAt)}",
            icon = Icons.Outlined.SystemUpdate,
            trailing = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (release.isPrerelease) {
                        StatusPill(
                            text = "Pre-release",
                            tone = StatusTone.WARNING,
                            modifier = Modifier.testTag("updates_prerelease_badge")
                        )
                    }
                    StatusPill(badgeText, badgeTone)
                }
            }
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "Release Notes",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(6.dp))
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = amoledCardBorder(0.55f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = release.body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(14.dp)
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        actions()
    }
}
