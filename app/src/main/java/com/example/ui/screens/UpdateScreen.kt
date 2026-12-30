package com.example.ui.screens

import android.content.Intent
import androidx.core.net.toUri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.clickable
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
import com.example.ui.components.BonnetMaterialShapes
import com.example.ui.components.DiagnosticCard
import com.example.ui.components.ExpressiveHeroBloomBackdrop
import com.example.ui.components.ExpressiveSpecGroup
import com.example.ui.components.ExpressiveWavyLinearProgress
import com.example.ui.components.NoticeBanner
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.amoledCardBorder
import com.example.ui.theme.AppIcons
import com.example.ui.theme.DeviceInfoMotion
import com.example.ui.theme.LocalIsAmoledTheme
import com.example.ui.theme.MonoCaptionStyle
import com.example.ui.theme.rememberReducedMotionEnabled
import com.example.util.FormatUtils
import java.io.File

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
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

    // Automatically launch Android's package installer once download completes (unless Shizuku is connected so user can choose silent install)
    var autoLaunchedApkPath by rememberSaveable { mutableStateOf<String?>(null) }
    val readyState = uiState as? UpdateUiState.ReadyToInstall
    LaunchedEffect(readyState?.apkPath, readyState?.canRequestInstall, shizukuConnected) {
        if (!shizukuConnected &&
            readyState != null &&
            readyState.canRequestInstall &&
            autoLaunchedApkPath != readyState.apkPath
        ) {
            autoLaunchedApkPath = readyState.apkPath
            runCatching {
                val file = File(readyState.apkPath)
                if (file.exists()) {
                    context.startActivity(ApkInstaller.buildInstallApkIntent(context, file))
                }
            }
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
        containerColor = MaterialTheme.colorScheme.background,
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
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("updates_screen_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Current Installed Version Card
            item(key = "installed_version", contentType = "update_card") {
                val scheme = MaterialTheme.colorScheme
                val isAmoled = LocalIsAmoledTheme.current
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = scheme.surfaceContainerLow,
                    border = amoledCardBorder(0.72f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        ExpressiveHeroBloomBackdrop(
                            primaryBloomColor = scheme.primary,
                            secondaryBloomColor = scheme.tertiary,
                            dotColor = scheme.onSurface.copy(alpha = if (isAmoled) 0.08f else 0.09f),
                            modifier = Modifier.matchParentSize()
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                        ) {
                            SectionHeader(
                                title = "Installed Version",
                                subtitle = stringResource(R.string.update_source_label),
                                icon = AppIcons.Outlined.SystemUpdate,
                                iconShape = BonnetMaterialShapes.Cookie9.toShape(),
                                iconContainerColor = scheme.primaryContainer,
                                iconTint = scheme.onPrimaryContainer
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            val versionRows = remember(updateChannel) {
                                listOf(
                                    SpecRow("Version Name", "v${BuildConfig.VERSION_NAME}", isMonospace = true),
                                    SpecRow("Version Code", BuildConfig.VERSION_CODE.toString(), isMonospace = true),
                                    SpecRow(
                                        label = "Release Channel",
                                        value = if (updateChannel == UpdateChannel.PRERELEASE) {
                                            "Pre-release & Stable"
                                        } else {
                                            "Stable releases only"
                                        }
                                    )
                                )
                            }
                            ExpressiveSpecGroup(
                                rows = versionRows,
                                tileColor = scheme.surfaceContainerLowest.copy(alpha = if (isAmoled) 0.85f else 0.72f)
                            )
                            if (onSelectUpdateChannel != null) {
                                Spacer(modifier = Modifier.height(12.dp))
                                val stableLabel = stringResource(R.string.settings_update_channel_stable)
                                val prereleaseLabel = stringResource(R.string.settings_update_channel_prerelease)
                                val channelOptions = remember(stableLabel, prereleaseLabel) {
                                    listOf(
                                        UpdateChannel.STABLE to stableLabel,
                                        UpdateChannel.PRERELEASE to prereleaseLabel
                                    )
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = scheme.surfaceContainerHigh,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(4.dp),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        channelOptions.forEach { (channel, label) ->
                                            val isSelected = updateChannel == channel
                                            val channelCorner by animateDpAsState(
                                                targetValue = if (isSelected) 24.dp else 12.dp,
                                                animationSpec = if (reducedMotion) snap() else MaterialTheme.motionScheme.fastSpatialSpec(),
                                                label = "update_channel_corner"
                                            )
                                            val channelShape = RoundedCornerShape(channelCorner)
                                            Surface(
                                                shape = channelShape,
                                                color = if (isSelected) scheme.primaryContainer else Color.Transparent,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp)
                                                    .clip(channelShape)
                                                    .minimumInteractiveComponentSize()
                                                    .clickable(role = Role.Tab) { onSelectUpdateChannel(channel) }
                                                    .semantics {
                                                        selected = isSelected
                                                        role = Role.Tab
                                                    }
                                                    .testTag("updates_channel_option_${channel.name.lowercase()}")
                                            ) {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                                ) {
                                                    Text(
                                                        text = label,
                                                        style = MaterialTheme.typography.labelLarge,
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                        color = if (isSelected) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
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
                        val scheme = MaterialTheme.colorScheme
                        val isAmoled = LocalIsAmoledTheme.current
                        Surface(
                            shape = RoundedCornerShape(28.dp),
                            color = scheme.surfaceContainerLow,
                            border = amoledCardBorder(0.72f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                ExpressiveHeroBloomBackdrop(
                                    primaryBloomColor = scheme.secondary,
                                    secondaryBloomColor = scheme.primary,
                                    dotColor = scheme.onSurface.copy(alpha = if (isAmoled) 0.07f else 0.08f),
                                    modifier = Modifier.matchParentSize()
                                )
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(18.dp)
                                ) {
                                    SectionHeader(
                                        title = "Up to Date",
                                        subtitle = "Installed v${currentState.currentVersion}",
                                        icon = Icons.Outlined.CheckCircle,
                                        iconShape = BonnetMaterialShapes.Clover4.toShape(),
                                        iconContainerColor = scheme.secondaryContainer,
                                        iconTint = scheme.onSecondaryContainer,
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
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("updates_check_again_button")
                                ) {
                                    Text("Check Again")
                                }
                                OutlinedButton(
                                    onClick = {
                                        openUrl(currentState.latestRelease?.htmlUrl ?: UpdateRepository.GITHUB_RELEASES_URL)
                                    },
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("updates_view_github_button")
                                ) {
                                    Icon(AppIcons.AutoMirrored.Rounded.OpenInNew, null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("GitHub")
                                }
                            }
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
                                    icon = AppIcons.Outlined.ErrorOutline
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                            } else {
                                Button(
                                    onClick = { onDownloadAndVerify(release) },
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("updates_download_button")
                                ) {
                                    Icon(AppIcons.Outlined.Download, null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        buildString {
                                            append("Download & Install APK")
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
                                shape = CircleShape,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("updates_view_release_button")
                            ) {
                                Icon(AppIcons.AutoMirrored.Rounded.OpenInNew, null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("View Release on GitHub")
                            }
                        }
                    }

                    is UpdateUiState.Downloading -> {
                        val scheme = MaterialTheme.colorScheme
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
                                icon = AppIcons.Outlined.Download,
                                iconShape = BonnetMaterialShapes.SoftBurst.toShape(),
                                iconContainerColor = scheme.primaryContainer,
                                iconTint = scheme.onPrimaryContainer
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            if (currentState.totalBytes > 0L) {
                                ExpressiveWavyLinearProgress(
                                    progress = animatedProgress,
                                    accentColor = scheme.primary,
                                    trackColor = scheme.surfaceContainerHighest,
                                    strokeWidth = 6.dp,
                                    amplitude = 3.5.dp,
                                    wavelength = 26.dp,
                                    animateWave = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "${FormatUtils.formatBytesBinary(currentState.downloadedBytes)} / ${FormatUtils.formatBytesBinary(currentState.totalBytes)} (${(currentState.progress * 100).toInt()}%)",
                                    style = MonoCaptionStyle,
                                    color = scheme.onSurfaceVariant
                                )
                            } else {
                                ExpressiveWavyLinearProgress(
                                    progress = 0.52f,
                                    accentColor = scheme.primary,
                                    trackColor = scheme.surfaceContainerHighest,
                                    strokeWidth = 6.dp,
                                    amplitude = 3.5.dp,
                                    wavelength = 26.dp,
                                    animateWave = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "${FormatUtils.formatBytesBinary(currentState.downloadedBytes)} downloaded...",
                                    style = MonoCaptionStyle,
                                    color = scheme.onSurfaceVariant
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
                            badgeText = "Ready",
                            badgeTone = StatusTone.POSITIVE
                        ) {
                            if (currentState.canRequestInstall) {
                                NoticeBanner(
                                    text = if (shizukuConnected) {
                                        "APK downloaded. Choose silent installation via Shizuku or use Android's package installer below."
                                    } else {
                                        "APK downloaded. Launching Android package installer directly — tap Install below if the prompt does not appear."
                                    },
                                    tone = StatusTone.POSITIVE,
                                    icon = AppIcons.Outlined.InstallMobile
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                            }

                            if (shizukuConnected) {
                                FilledTonalButton(
                                    onClick = { onInstallViaShizuku(currentState.release, currentState.apkPath) },
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("updates_install_shizuku_button")
                                ) {
                                    Icon(AppIcons.Outlined.InstallMobile, null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Install Silently via Shizuku")
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                            }

                            if (!currentState.canRequestInstall) {
                                NoticeBanner(
                                    text = stringResource(R.string.update_install_permission_needed),
                                    tone = StatusTone.WARNING,
                                    icon = AppIcons.Outlined.InstallMobile
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Button(
                                    onClick = {
                                        runCatching {
                                            context.startActivity(ApkInstaller.buildInstallPermissionIntent(context))
                                        }
                                    },
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("updates_grant_install_perm_button")
                                ) {
                                    Text("Allow Install From Bonnet")
                                }
                            } else {
                                Button(
                                    onClick = {
                                        val file = File(currentState.apkPath)
                                        if (file.exists()) {
                                            runCatching {
                                                context.startActivity(ApkInstaller.buildInstallApkIntent(context, file))
                                            }
                                        } else {
                                            onDownloadAndVerify(currentState.release)
                                        }
                                    },
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("updates_install_apk_button")
                                ) {
                                    Icon(AppIcons.Outlined.InstallMobile, null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Install Update (Android Installer)")
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = { openUrl(currentState.release.htmlUrl) },
                                shape = CircleShape,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                            ) {
                                Icon(AppIcons.AutoMirrored.Rounded.OpenInNew, null, modifier = Modifier.size(16.dp))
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
                        val scheme = MaterialTheme.colorScheme
                        DiagnosticCard {
                            SectionHeader(
                                title = "Update Installed via Shizuku",
                                subtitle = "v${currentState.release.versionName}",
                                icon = Icons.Outlined.CheckCircle,
                                iconShape = BonnetMaterialShapes.Clover4.toShape(),
                                iconContainerColor = scheme.secondaryContainer,
                                iconTint = scheme.onSecondaryContainer,
                                trailing = { StatusPill("Installed", StatusTone.POSITIVE) }
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = currentState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = scheme.onSurfaceVariant
                            )
                        }
                    }

                    is UpdateUiState.Error -> {
                        DiagnosticCard {
                            SectionHeader(
                                title = currentState.title,
                                subtitle = "Official GitHub Releases",
                                icon = AppIcons.Outlined.ErrorOutline,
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
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("updates_retry_button")
                                ) {
                                    Text("Retry")
                                }
                                OutlinedButton(
                                    onClick = {
                                        openUrl(currentState.releaseUrl ?: UpdateRepository.GITHUB_RELEASES_URL)
                                    },
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("updates_error_github_button")
                                ) {
                                    Icon(AppIcons.AutoMirrored.Rounded.OpenInNew, null, modifier = Modifier.size(16.dp))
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

            // Delivery Notes Card
            item(key = "security_notes", contentType = "update_card") {
                DiagnosticCard {
                    SectionHeader(
                        title = "Update Delivery & Install",
                        subtitle = "Direct APK installation from GitHub Releases",
                        icon = AppIcons.Outlined.InstallMobile
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = buildString {
                            if (updateChannel == UpdateChannel.PRERELEASE) {
                                append("• Fetches latest pre-release and stable builds from github.com/neverleftdevs/DeviceInfo.\n")
                            } else {
                                append("• Fetches only stable, non-prerelease builds from github.com/neverleftdevs/DeviceInfo.\n")
                            }
                            append("• Downloads over HTTPS from official GitHub release hosts.\n")
                            append("• Installs directly via Android's package installer after download without SHA-256 or signature verification (or silently via Shizuku if enabled).")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ReleaseDetailsCard(
    release: ReleaseInfo,
    badgeText: String,
    badgeTone: StatusTone,
    actions: @Composable () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val isAmoled = LocalIsAmoledTheme.current
    Surface(
        shape = RoundedCornerShape(30.dp),
        color = scheme.surfaceContainerLow,
        border = amoledCardBorder(0.72f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            ExpressiveHeroBloomBackdrop(
                primaryBloomColor = scheme.primary,
                secondaryBloomColor = scheme.tertiary,
                dotColor = scheme.onSurface.copy(alpha = if (isAmoled) 0.07f else 0.09f),
                modifier = Modifier.matchParentSize()
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                SectionHeader(
                    title = release.releaseName,
                    subtitle = "v${release.versionName} · Published ${FormatUtils.formatIsoDate(release.publishedAt)}",
                    icon = AppIcons.Outlined.SystemUpdate,
                    iconShape = BonnetMaterialShapes.Arch.toShape(),
                    iconContainerColor = scheme.tertiaryContainer,
                    iconTint = scheme.onTertiaryContainer
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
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
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Release Notes",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = scheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = scheme.surfaceContainerLowest.copy(alpha = if (isAmoled) 0.85f else 0.72f),
                    border = amoledCardBorder(0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = release.body,
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                actions()
            }
        }
    }
}
