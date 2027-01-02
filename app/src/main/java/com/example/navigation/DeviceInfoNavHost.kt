package com.example.navigation

import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.core.net.toUri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.BuildConfig
import com.example.R
import com.example.data.apps.AppAnalyzerRepository
import com.example.data.battery.ThermalBatteryAlertManager
import com.example.data.battery.ThermalBatteryAlertScheduler
import com.example.data.shizuku.LiveShizukuPrivilegeBridge
import com.example.data.shizuku.ShizukuMonitor
import com.example.data.update.ApkInstaller
import com.example.data.update.UpdateCheckScheduler
import com.example.data.update.UpdateNotificationManager
import com.example.model.BatteryInfo
import com.example.model.ConnectivityInfo
import com.example.model.CopyMode
import com.example.model.DeviceDiagnosticsSnapshot
import com.example.model.DiagnosticsUiState
import com.example.model.OverviewCustomizationConfig
import com.example.model.ShizukuConnectionState
import com.example.model.StorageInfo
import com.example.model.UpdateChannel
import com.example.model.UpdateUiState
import com.example.report.DeviceReportNaming
import com.example.report.DeviceSummaryExporter
import com.example.report.PdfExportUiState
import com.example.ui.components.BeszelCommandPalette
import com.example.ui.components.BeszelNavbar
import com.example.ui.components.CommandPaletteEntry
import com.example.ui.components.DraggableVerticalItemBox
import com.example.ui.components.ExpressiveMorphRefreshButton
import com.example.ui.components.LocalCopyMode
import com.example.ui.components.PdfExportDialogStage
import com.example.ui.components.PdfReportExportDialog
import com.example.ui.components.ProvideEditModeWobble
import com.example.ui.components.ProvideVerticalReorderState
import com.example.ui.components.SummaryCardShareDialog
import com.example.ui.components.SwipeableBottomNavBar
import com.example.ui.components.UpdateAvailableWhatsNewDialog
import com.example.ui.components.UpiSupportDialog
import com.example.ui.components.WhatsNewChangelogDialog
import com.example.ui.components.verticalReorderContainer
import com.example.data.atlas.AtlasKeyStore
import com.example.model.ThemeMode
import com.example.ui.components.MidnightFloatingBottomBar
import com.example.ui.components.MidnightTab
import com.example.ui.screens.HardwareTestsScreen
import com.example.ui.screens.MidnightHardwareScreen
import com.example.ui.screens.MidnightLiveScreen
import com.example.ui.screens.MidnightNetworkDetailScreen
import com.example.ui.screens.MidnightSystemDetailScreen
import com.example.ui.screens.MidnightSystemScreen
import com.example.ui.screens.MidnightToolEntry
import com.example.ui.screens.MidnightToolsSheet
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.AccessScreen
import com.example.ui.screens.AppAnalyzerScreen
import com.example.ui.screens.AtlasScreen
import com.example.ui.screens.BatteryStorageScreen
import com.example.ui.screens.BeszelHomeScreen
import com.example.ui.screens.BeszelSystemScreen
import com.example.ui.screens.HardwareScreen
import com.example.ui.screens.OverviewScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SpeedTestScreen
import com.example.ui.screens.SystemScreen
import com.example.ui.screens.UpdateScreen
import com.example.ui.screens.WelcomePermissionsState
import com.example.ui.screens.WelcomeScreen
import com.example.ui.theme.DeviceInfoMotion
import com.example.ui.theme.LocalIsAmoledTheme
import com.example.ui.theme.rememberReducedMotionEnabled
import com.example.util.ClipboardUtils
import com.example.util.InstalledAppVersionReader
import com.example.util.SettingsNavigator
import com.example.viewmodel.AppAnalyzerViewModel
import com.example.viewmodel.AtlasViewModel
import com.example.viewmodel.DeviceInfoViewModel
import com.example.viewmodel.SettingsViewModel
import com.example.viewmodel.SpeedTestViewModel
import com.example.viewmodel.UpdateViewModel
import com.example.widget.BonnetWidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.example.ui.theme.AppIcons

object DeviceInfoRoutes {
    const val OVERVIEW = "overview"
    const val SYSTEM_DETAIL = "system_detail"
    const val NETWORK_DETAIL = "network_detail"
    const val HARDWARE = "hardware"
    const val HARDWARE_TESTS = "hardware_tests"
    const val SYSTEM = "system"
    const val ACCESS = "access"
    const val BATTERY_STORAGE = "battery_storage"

    const val SETTINGS = "settings"
    const val UPDATES = "updates"
    const val ABOUT = "about"
    const val APPS = "apps"
    const val SPEED_TEST = "speed_test"
    const val WELCOME = "welcome"
    const val ATLAS_AI = "atlas_ai"
}

data class MainNavDestination(
    val route: String,
    val title: String,
    val navLabel: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

val mainDestinations = listOf(
    MainNavDestination(
        route = DeviceInfoRoutes.OVERVIEW,
        title = "Bonnet",
        navLabel = "Overview",
        selectedIcon = AppIcons.Filled.Dashboard,
        unselectedIcon = AppIcons.Outlined.Dashboard
    ),
    MainNavDestination(
        route = DeviceInfoRoutes.HARDWARE,
        title = "Hardware",
        navLabel = "Hardware",
        selectedIcon = AppIcons.Filled.DeveloperBoard,
        unselectedIcon = AppIcons.Outlined.DeveloperBoard
    ),
    MainNavDestination(
        route = DeviceInfoRoutes.SYSTEM,
        title = "System",
        navLabel = "System",
        selectedIcon = AppIcons.Filled.PhoneAndroid,
        unselectedIcon = AppIcons.Outlined.PhoneAndroid
    ),
    MainNavDestination(
        route = DeviceInfoRoutes.ACCESS,
        title = "Access",
        navLabel = "Access",
        selectedIcon = AppIcons.Outlined.AdminPanelSettings,
        unselectedIcon = AppIcons.Outlined.AdminPanelSettings
    ),
    MainNavDestination(
        route = DeviceInfoRoutes.BATTERY_STORAGE,
        title = "Battery & Storage",
        navLabel = "Power",
        selectedIcon = AppIcons.Filled.BatteryChargingFull,
        unselectedIcon = AppIcons.Outlined.BatteryChargingFull
    )
)

private enum class ReleaseFlowStage {
    NONE,
    CHANGELOG,
    SUPPORT
}

@Immutable
private data class BatteryStorageUiSlice(
    val battery: BatteryInfo,
    val storage: StorageInfo,
    val connectivity: ConnectivityInfo
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeviceInfoApp(
    widthSizeClass: WindowWidthSizeClass,
    deviceInfoViewModel: DeviceInfoViewModel,
    settingsViewModel: SettingsViewModel,
    updateViewModel: UpdateViewModel,
    appAnalyzerViewModel: AppAnalyzerViewModel? = null,
    speedTestViewModel: SpeedTestViewModel? = null,
    atlasViewModel: AtlasViewModel? = null,
    enableAutoReleasePopup: Boolean = false,
    openUpdatesRequestCount: Int = 0,
    openPowerRequestCount: Int = 0
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: DeviceInfoRoutes.OVERVIEW

    val isRefreshing by deviceInfoViewModel.isRefreshing.collectAsStateWithLifecycle()
    val allSettings by settingsViewModel.settings.collectAsStateWithLifecycle()
    val autoCheckUpdates by remember(settingsViewModel) {
        settingsViewModel.settings.map { it.autoCheckUpdates }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = false)
    val autoInstallWithShizuku by remember(settingsViewModel) {
        settingsViewModel.settings.map { it.autoInstallUpdatesWithShizuku }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = false)
    val overviewCustomization by remember(settingsViewModel) {
        settingsViewModel.settings.map { it.overviewCustomization }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = OverviewCustomizationConfig())
    val copyMode by remember(settingsViewModel) {
        settingsViewModel.settings.map { it.copyMode }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = CopyMode.ALL)
    val updateChannel by remember(settingsViewModel) {
        settingsViewModel.settings.map { it.updateChannel }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = UpdateChannel.STABLE)
    val updateNotificationsEnabled by remember(settingsViewModel) {
        settingsViewModel.settings.map { it.updateNotificationsEnabled }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = true)
    val lastNotifiedUpdateTag by remember(settingsViewModel) {
        settingsViewModel.settings.map { it.lastNotifiedUpdateTag }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = null)
    val hasRequestedNotificationPermission by remember(settingsViewModel) {
        settingsViewModel.settings.map { it.hasRequestedNotificationPermission }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = false)
    val floatingNavBar by remember(settingsViewModel) {
        settingsViewModel.settings.map { it.floatingNavBar }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = true)
    val shizukuConnected by remember(deviceInfoViewModel) {
        deviceInfoViewModel.uiState
            .map { state ->
                (state as? DiagnosticsUiState.Ready)?.snapshot?.access?.shizuku?.state ==
                    ShizukuConnectionState.CONNECTED
            }
            .distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = false)
    val themeMode by remember(settingsViewModel) {
        settingsViewModel.settings.map { it.themeMode }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = ThemeMode.SYSTEM)
    val hasUpdateBadge by updateViewModel.hasUpdateBadge.collectAsStateWithLifecycle()
    val updateUiState by updateViewModel.uiState.collectAsStateWithLifecycle()
    val hasLoadedSettings by settingsViewModel.hasLoadedSettings.collectAsStateWithLifecycle()
    val lastSeenVersion by remember(settingsViewModel) {
        settingsViewModel.settings
            .map<_, Pair<Long, String?>?> { it.lastSeenVersionCode to it.lastSeenVersionName }
            .distinctUntilChanged()
    }.collectAsStateWithLifecycle(
        initialValue = null
    )

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val resources = LocalResources.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val installedVersion = remember(context) { InstalledAppVersionReader.read(context) }
    val currentVersionCode = remember(installedVersion) {
        installedVersion.versionCode.takeIf { it > 0L } ?: BuildConfig.VERSION_CODE.toLong()
    }
    val currentVersionName = remember(installedVersion) {
        installedVersion.versionName.takeIf { it != "Unknown" && it.isNotBlank() } ?: BuildConfig.VERSION_NAME
    }

    var releaseFlowStage by rememberSaveable { mutableStateOf(ReleaseFlowStage.NONE) }
    var releaseFlowPreviousVersion by rememberSaveable { mutableStateOf<String?>(null) }
    var hasEvaluatedReleasePopup by rememberSaveable { mutableStateOf(false) }
    var dismissedUpdatePopupTag by rememberSaveable { mutableStateOf<String?>(null) }
    var showManualChangelogDialog by rememberSaveable { mutableStateOf(false) }
    var showManualSupportDialog by rememberSaveable { mutableStateOf(false) }
    var showPdfExportOptionsDialog by rememberSaveable { mutableStateOf(false) }
    var includeFullIpAddressInPdf by rememberSaveable { mutableStateOf(false) }
    var savedPdfFileName by rememberSaveable { mutableStateOf<String?>(null) }
    var savedPdfUriString by rememberSaveable { mutableStateOf<String?>(null) }
    var pdfExportErrorMessage by rememberSaveable { mutableStateOf<String?>(null) }
    var showSummaryCardDialog by rememberSaveable { mutableStateOf(false) }
    var maskIpInSummaryCard by rememberSaveable { mutableStateOf(true) }
    val activePdfExportState by deviceInfoViewModel.pdfExportState.collectAsStateWithLifecycle()
    val diagnosticsStateForExtras by deviceInfoViewModel.uiState.collectAsStateWithLifecycle()

    val saveSummaryPngLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/png")
    ) { destUri ->
        val snap = (diagnosticsStateForExtras as? DiagnosticsUiState.Ready)?.snapshot
        if (destUri != null && snap != null) {
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    runCatching {
                        val bytes = DeviceSummaryExporter.renderPngBytes(
                            snapshot = snap,
                            appVersion = currentVersionName,
                            maskIpAddresses = maskIpInSummaryCard
                        )
                        context.contentResolver.openOutputStream(destUri)?.use { out ->
                            out.write(bytes)
                        } ?: error("Unable to write PNG output")
                    }
                }
                snackbarHostState.currentSnackbarData?.dismiss()
                res.onSuccess {
                    snackbarHostState.showSnackbar("Saved summary card PNG")
                }.onFailure { err ->
                    snackbarHostState.showSnackbar(err.message ?: "Failed to save summary card PNG")
                }
            }
        }
    }

    LaunchedEffect(
        enableAutoReleasePopup,
        hasLoadedSettings,
        lastSeenVersion,
        currentVersionCode,
        currentVersionName
    ) {
        val loadedVersion = lastSeenVersion ?: return@LaunchedEffect
        if (enableAutoReleasePopup && hasLoadedSettings && !hasEvaluatedReleasePopup) {
            hasEvaluatedReleasePopup = true
            val (lastSeenCode, prevName) = loadedVersion
            if (lastSeenCode < currentVersionCode) {
                releaseFlowPreviousVersion = prevName
                releaseFlowStage = ReleaseFlowStage.CHANGELOG
                updateViewModel.loadChangelog(
                    previousVersionName = prevName,
                    currentVersionName = currentVersionName,
                    showAllWhenEmptyPrevious = false,
                    channel = updateChannel
                )
            }
        }
    }

    val createPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(DeviceReportNaming.REPORT_MIME_TYPE)
    ) { uri ->
        if (uri == null) {
            deviceInfoViewModel.clearPendingPdfExport()
            showPdfExportOptionsDialog = false
            scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(resources.getString(R.string.export_report_cancelled))
            }
        } else {
            scope.launch {
                val writeResult = deviceInfoViewModel.savePreparedPdfToUri(context, uri)
                snackbarHostState.currentSnackbarData?.dismiss()
                writeResult
                    .onSuccess { fileName ->
                        savedPdfFileName = fileName
                        savedPdfUriString = uri.toString()
                        pdfExportErrorMessage = null
                        showPdfExportOptionsDialog = true
                        snackbarHostState.showSnackbar(
                            resources.getString(R.string.export_report_success, fileName)
                        )
                    }
                    .onFailure { err ->
                        val msg = err.message ?: "Unable to write file"
                        pdfExportErrorMessage = msg
                        savedPdfFileName = null
                        showPdfExportOptionsDialog = true
                        snackbarHostState.showSnackbar(
                            resources.getString(
                                R.string.export_report_failed,
                                msg
                            )
                        )
                    }
            }
        }
    }

    val launchPdfExport: (Boolean) -> Unit = remember(
        deviceInfoViewModel,
        createPdfLauncher,
        snackbarHostState,
        context
    ) {
        { includeFullIp ->
            if (deviceInfoViewModel.pdfExportState.value == PdfExportUiState.Idle) {
                savedPdfFileName = null
                savedPdfUriString = null
                pdfExportErrorMessage = null
                showPdfExportOptionsDialog = true
                scope.launch {
                    val prepResult = deviceInfoViewModel.preparePdfExport(
                        includeFullIpAddress = includeFullIp
                    )
                    prepResult
                        .onSuccess { defaultFileName ->
                            try {
                                createPdfLauncher.launch(defaultFileName)
                            } catch (t: Throwable) {
                                deviceInfoViewModel.clearPendingPdfExport()
                                val msg = t.message ?: "No document picker available"
                                pdfExportErrorMessage = msg
                                snackbarHostState.currentSnackbarData?.dismiss()
                                snackbarHostState.showSnackbar(
                                    resources.getString(
                                        R.string.export_report_failed,
                                        msg
                                    )
                                )
                            }
                        }
                        .onFailure { err ->
                            val msg = err.message ?: "Unable to generate PDF"
                            pdfExportErrorMessage = msg
                            snackbarHostState.currentSnackbarData?.dismiss()
                            snackbarHostState.showSnackbar(
                                resources.getString(
                                    R.string.export_report_failed,
                                    msg
                                )
                            )
                        }
                }
            }
        }
    }

    val onExportReportPdf: () -> Unit = remember(deviceInfoViewModel) {
        {
            if (deviceInfoViewModel.pdfExportState.value == PdfExportUiState.Idle) {
                includeFullIpAddressInPdf = false
                savedPdfFileName = null
                savedPdfUriString = null
                pdfExportErrorMessage = null
                showPdfExportOptionsDialog = true
            }
        }
    }

    var hasNotificationPermission by remember {
        mutableStateOf(UpdateNotificationManager.hasNotificationPermission(context))
    }
    var canInstallPackages by remember {
        mutableStateOf(ApkInstaller.canRequestPackageInstalls(context))
    }
    var pendingNotificationEnableFromSettings by rememberSaveable { mutableStateOf(false) }
    var pendingBatteryAlertKindFromSettings by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingNotificationFromWelcomeReplay by rememberSaveable { mutableStateOf(false) }
    var replayPermissionFeedback by rememberSaveable { mutableStateOf<String?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted || UpdateNotificationManager.hasNotificationPermission(context)
        when {
            pendingNotificationEnableFromSettings -> {
                pendingNotificationEnableFromSettings = false
                if (hasNotificationPermission) {
                    settingsViewModel.setUpdateNotificationsEnabled(true)
                    UpdateCheckScheduler.syncSchedule(context, true)
                    updateViewModel.checkForUpdates(
                        silent = true,
                        autoInstallWithShizuku = autoInstallWithShizuku,
                        shizukuConnected = shizukuConnected,
                        channel = updateChannel
                    )
                } else {
                    settingsViewModel.setUpdateNotificationsEnabled(false)
                    UpdateCheckScheduler.syncSchedule(context, false)
                    scope.launch {
                        snackbarHostState.currentSnackbarData?.dismiss()
                        snackbarHostState.showSnackbar(
                            resources.getString(R.string.settings_update_notifications_perm_denied)
                        )
                    }
                }
            }
            pendingBatteryAlertKindFromSettings != null -> {
                val kind = pendingBatteryAlertKindFromSettings
                pendingBatteryAlertKindFromSettings = null
                if (hasNotificationPermission) {
                    when (kind) {
                        "thermal" -> settingsViewModel.setThermalAlertsEnabled(true)
                        "low" -> settingsViewModel.setBatteryLowAlertEnabled(true)
                        "slow" -> settingsViewModel.setSlowChargingAlertEnabled(true)
                    }
                } else {
                    scope.launch {
                        snackbarHostState.currentSnackbarData?.dismiss()
                        snackbarHostState.showSnackbar("Allow notifications in Android settings to receive thermal & battery alerts.")
                    }
                }
            }
            pendingNotificationFromWelcomeReplay -> {
                pendingNotificationFromWelcomeReplay = false
                if (hasNotificationPermission) {
                    replayPermissionFeedback = null
                    settingsViewModel.setUpdateNotificationsEnabled(true)
                    UpdateCheckScheduler.syncSchedule(context, true)
                    updateViewModel.checkForUpdates(
                        silent = true,
                        autoInstallWithShizuku = autoInstallWithShizuku,
                        shizukuConnected = shizukuConnected,
                        channel = updateChannel
                    )
                } else {
                    settingsViewModel.setUpdateNotificationsEnabled(false)
                    UpdateCheckScheduler.syncSchedule(context, false)
                    replayPermissionFeedback =
                        resources.getString(R.string.settings_update_notifications_perm_denied)
                }
            }
            else -> {
                UpdateCheckScheduler.syncSchedule(
                    context = context,
                    enabled = updateNotificationsEnabled && hasNotificationPermission
                )
            }
        }
    }

    // Track foreground state for periodic polling and re-check Shizuku & notification permission on resume.
    DisposableEffect(lifecycleOwner, deviceInfoViewModel) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> deviceInfoViewModel.setForegroundActive(true)
                Lifecycle.Event.ON_STOP -> deviceInfoViewModel.setForegroundActive(false)
                Lifecycle.Event.ON_RESUME -> {
                    deviceInfoViewModel.onAppResumed()
                    hasNotificationPermission = UpdateNotificationManager.hasNotificationPermission(context)
                    canInstallPackages = ApkInstaller.canRequestPackageInstalls(context)
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(currentRoute) {
        val isTelemetryRoute = currentRoute == DeviceInfoRoutes.OVERVIEW ||
            currentRoute == DeviceInfoRoutes.SYSTEM_DETAIL ||
            currentRoute == DeviceInfoRoutes.HARDWARE ||
            currentRoute == DeviceInfoRoutes.SYSTEM ||
            currentRoute == DeviceInfoRoutes.ACCESS ||
            currentRoute == DeviceInfoRoutes.BATTERY_STORAGE
        deviceInfoViewModel.setTelemetryScreenActive(isTelemetryRoute)
    }

    // One-time post-splash runtime POST_NOTIFICATIONS request on Android 13+ when update alerts are enabled.
    LaunchedEffect(
        enableAutoReleasePopup,
        hasLoadedSettings,
        updateNotificationsEnabled,
        hasRequestedNotificationPermission,
        hasNotificationPermission
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            enableAutoReleasePopup &&
            hasLoadedSettings &&
            updateNotificationsEnabled &&
            !hasRequestedNotificationPermission &&
            !hasNotificationPermission
        ) {
            settingsViewModel.markNotificationPermissionRequested()
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // Keep periodic background update check JobScheduler synced with user preference & permission.
    LaunchedEffect(hasLoadedSettings, updateNotificationsEnabled, hasNotificationPermission) {
        if (hasLoadedSettings) {
            UpdateCheckScheduler.syncSchedule(
                context = context,
                enabled = updateNotificationsEnabled && hasNotificationPermission
            )
        }
    }

    // Non-intrusive startup update check (and optional Shizuku auto-install) if enabled in Settings
    LaunchedEffect(hasLoadedSettings, autoCheckUpdates, autoInstallWithShizuku, shizukuConnected, updateChannel) {
        if (hasLoadedSettings) {
            updateViewModel.checkOnStartupIfEnabled(
                autoCheckEnabled = autoCheckUpdates,
                autoInstallWithShizuku = autoInstallWithShizuku,
                shizukuConnected = shizukuConnected,
                channel = updateChannel
            )
        }
    }

    // Check once on launch for update notifications when enabled & permitted, even if autoCheckUpdates is off.
    LaunchedEffect(hasLoadedSettings, updateNotificationsEnabled, hasNotificationPermission, updateChannel) {
        if (hasLoadedSettings && updateNotificationsEnabled && hasNotificationPermission) {
            updateViewModel.checkForNotificationUpdateOnce(
                channel = updateChannel,
                notificationsEnabled = true
            )
        }
    }

    // Silently check GitHub Releases when entering the app so a What's New popup can surface any available update.
    LaunchedEffect(
        enableAutoReleasePopup,
        hasLoadedSettings,
        updateChannel,
        autoInstallWithShizuku,
        shizukuConnected
    ) {
        if (enableAutoReleasePopup && hasLoadedSettings) {
            updateViewModel.checkForUpdatePopupOnLaunch(
                channel = updateChannel,
                autoInstallWithShizuku = autoInstallWithShizuku,
                shizukuConnected = shizukuConnected
            )
        }
    }

    DisposableEffect(
        lifecycleOwner,
        enableAutoReleasePopup,
        hasLoadedSettings,
        updateChannel,
        autoInstallWithShizuku,
        shizukuConnected
    ) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_START && enableAutoReleasePopup && hasLoadedSettings) {
                updateViewModel.checkForUpdatePopupOnForeground(
                    channel = updateChannel,
                    autoInstallWithShizuku = autoInstallWithShizuku,
                    shizukuConnected = shizukuConnected
                )
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Emit an Android notification whenever an update matching the selected channel is found.
    LaunchedEffect(
        enableAutoReleasePopup,
        hasLoadedSettings,
        updateUiState,
        updateChannel,
        updateNotificationsEnabled,
        lastNotifiedUpdateTag,
        hasNotificationPermission,
        currentRoute
    ) {
        val available = updateUiState as? UpdateUiState.UpdateAvailable ?: return@LaunchedEffect
        if (!enableAutoReleasePopup || !hasLoadedSettings || !hasNotificationPermission || currentRoute == DeviceInfoRoutes.UPDATES) {
            return@LaunchedEffect
        }
        if (UpdateNotificationManager.shouldNotifyForRelease(
                release = available.release,
                currentVersionName = currentVersionName,
                channel = updateChannel,
                notificationsEnabled = updateNotificationsEnabled,
                lastNotifiedTag = lastNotifiedUpdateTag
            )
        ) {
            if (UpdateNotificationManager.notifyUpdateAvailable(context, available.release)) {
                settingsViewModel.markUpdateNotified(available.release.tagName)
            }
        }
    }

    var isEditMode by rememberSaveable { mutableStateOf(false) }
    var showCommandPalette by rememberSaveable { mutableStateOf(false) }

    var handledOpenUpdatesCount by rememberSaveable { mutableIntStateOf(0) }
    LaunchedEffect(openUpdatesRequestCount) {
        if (openUpdatesRequestCount < handledOpenUpdatesCount) {
            handledOpenUpdatesCount = openUpdatesRequestCount
        }
        if (openUpdatesRequestCount > handledOpenUpdatesCount) {
            handledOpenUpdatesCount = openUpdatesRequestCount
            isEditMode = false
            if (navController.currentDestination?.route != DeviceInfoRoutes.UPDATES) {
                navController.navigate(DeviceInfoRoutes.UPDATES) {
                    launchSingleTop = true
                }
            }
        }
    }

    var handledOpenPowerCount by rememberSaveable { mutableIntStateOf(0) }
    LaunchedEffect(openPowerRequestCount) {
        if (openPowerRequestCount < handledOpenPowerCount) {
            handledOpenPowerCount = openPowerRequestCount
        }
        if (openPowerRequestCount > handledOpenPowerCount) {
            handledOpenPowerCount = openPowerRequestCount
            isEditMode = false
            if (navController.currentDestination?.route != DeviceInfoRoutes.BATTERY_STORAGE) {
                navController.navigate(DeviceInfoRoutes.BATTERY_STORAGE) {
                    launchSingleTop = true
                }
            }
        }
    }

    LaunchedEffect(
        hasLoadedSettings,
        allSettings.thermalAlertsEnabled,
        allSettings.batteryLowAlertEnabled,
        allSettings.slowChargingAlertEnabled,
        hasNotificationPermission
    ) {
        if (hasLoadedSettings) {
            val anyEnabled = allSettings.thermalAlertsEnabled ||
                allSettings.batteryLowAlertEnabled ||
                allSettings.slowChargingAlertEnabled
            ThermalBatteryAlertScheduler.syncSchedule(
                context = context,
                enabled = anyEnabled && hasNotificationPermission
            )
        }
    }

    LaunchedEffect(diagnosticsStateForExtras, hasLoadedSettings, allSettings, hasNotificationPermission) {
        val snapshot = (diagnosticsStateForExtras as? DiagnosticsUiState.Ready)?.snapshot ?: return@LaunchedEffect
        withContext(Dispatchers.IO) {
            runCatching { BonnetWidgetUpdater.updateAllWidgets(context, snapshot) }
            if (hasLoadedSettings && hasNotificationPermission) {
                runCatching {
                    ThermalBatteryAlertManager.evaluateAndNotify(
                        context = context,
                        battery = snapshot.battery,
                        settings = allSettings
                    )
                }
            }
        }
    }

    // If an update is already available when Shizuku connects or auto-install is toggled on, trigger auto-install
    LaunchedEffect(autoInstallWithShizuku, shizukuConnected) {
        updateViewModel.tryAutoInstallIfAvailable(
            autoInstallWithShizuku = autoInstallWithShizuku,
            shizukuConnected = shizukuConnected
        )
    }

    val onCopy: (String, String) -> Unit = remember(context, snackbarHostState, copyMode) {
        { label, value ->
            if (copyMode != CopyMode.NONE) {
                ClipboardUtils.copyText(context, label, value)
                scope.launch {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar("Copied $label")
                }
            }
        }
    }

    val reducedMotion = rememberReducedMotionEnabled()
    val normalizedCustomization = remember(overviewCustomization) { overviewCustomization.normalized() }
    val destinationByRoute = remember { mainDestinations.associateBy { it.route } }
    val orderedDestinations = remember(normalizedCustomization.bottomNavOrder) {
        normalizedCustomization.bottomNavOrder.mapNotNull { destinationByRoute[it] }
    }
    val mainTabOrder = remember(orderedDestinations) {
        orderedDestinations.mapIndexed { index, destination -> destination.route to index }.toMap()
    }

    val activeMainDestination = orderedDestinations.firstOrNull { it.route == currentRoute }
    val showPrimaryChrome = activeMainDestination != null
    val useNavigationRail = widthSizeClass != WindowWidthSizeClass.Compact

    BackHandler(enabled = showPrimaryChrome && isEditMode) {
        isEditMode = false
    }

    val navigateToMainTab: (String) -> Unit = remember(navController) {
        { route ->
            if (navController.currentDestination?.route != route) {
                navController.navigate(route) {
                    popUpTo(navController.graph.findStartDestination().id) {
                        saveState = true
                    }
                    launchSingleTop = true
                    restoreState = true
                }
            }
        }
    }
    val onNavigateToAccess: () -> Unit = remember(navigateToMainTab) {
        { navigateToMainTab(DeviceInfoRoutes.ACCESS) }
    }
    val onNavigateToHardware: () -> Unit = remember(navigateToMainTab) {
        { navigateToMainTab(DeviceInfoRoutes.HARDWARE) }
    }
    val onNavigateToBatteryStorage: () -> Unit = remember(navigateToMainTab) {
        { navigateToMainTab(DeviceInfoRoutes.BATTERY_STORAGE) }
    }
    val onRefresh: () -> Unit = remember(deviceInfoViewModel) {
        { deviceInfoViewModel.refresh(forceRefreshStatic = false) }
    }
    val onRetryDiagnostics: () -> Unit = remember(deviceInfoViewModel) {
        { deviceInfoViewModel.refresh(forceRefreshStatic = true) }
    }
    val onOpenSettings: () -> Unit = remember(navController) {
        {
            isEditMode = false
            navController.navigate(DeviceInfoRoutes.SETTINGS)
        }
    }
    val onOpenAppsAnalyzer: () -> Unit = remember(navController) {
        {
            isEditMode = false
            navController.navigate(DeviceInfoRoutes.APPS)
        }
    }
    val onOpenSpeedTest: () -> Unit = remember(navController) {
        {
            isEditMode = false
            navController.navigate(DeviceInfoRoutes.SPEED_TEST)
        }
    }
    val onOpenAtlas: () -> Unit = remember(navController) {
        {
            isEditMode = false
            navController.navigate(DeviceInfoRoutes.ATLAS_AI)
        }
    }
    val onOpenHardwareTests: () -> Unit = remember(navController) {
        {
            isEditMode = false
            navController.navigate(DeviceInfoRoutes.HARDWARE_TESTS) {
                launchSingleTop = true
            }
        }
    }
    val onShareSummaryCard: () -> Unit = remember {
        {
            maskIpInSummaryCard = true
            showSummaryCardDialog = true
        }
    }
    val onPinVitalsWidget: () -> Unit = remember(context, snackbarHostState) {
        {
            val pinned = BonnetWidgetUpdater.requestPinVitalsWidget(context)
            scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(
                    if (pinned) {
                        "Widget pin request sent to your launcher"
                    } else {
                        "Add Bonnet Live Vitals or Compact Telemetry from your home screen widgets picker"
                    }
                )
            }
        }
    }
    val onOpenSystemDetail: () -> Unit = remember(navController) {
        {
            isEditMode = false
            if (navController.currentDestination?.route != DeviceInfoRoutes.SYSTEM_DETAIL) {
                navController.navigate(DeviceInfoRoutes.SYSTEM_DETAIL) {
                    launchSingleTop = true
                }
            }
        }
    }
    val onOpenHome: () -> Unit = remember(navController) {
        {
            isEditMode = false
            if (navController.currentDestination?.route != DeviceInfoRoutes.OVERVIEW) {
                navController.navigate(DeviceInfoRoutes.OVERVIEW) {
                    popUpTo(navController.graph.findStartDestination().id) {
                        inclusive = false
                    }
                    launchSingleTop = true
                }
            }
        }
    }
    val onCycleTheme: () -> Unit = remember(settingsViewModel, themeMode) {
        {
            val next = when (themeMode) {
                ThemeMode.LIGHT -> ThemeMode.DARK
                ThemeMode.DARK, ThemeMode.AMOLED -> ThemeMode.SYSTEM
                ThemeMode.SYSTEM -> ThemeMode.LIGHT
            }
            settingsViewModel.setThemeMode(next)
        }
    }
    val onOpenGitHub: () -> Unit = remember(context) {
        {
            runCatching {
                context.startActivity(
                    Intent(Intent.ACTION_VIEW, "https://github.com/neverleftdevs/DeviceInfo".toUri())
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        }
    }
    val showMidnightBottomBar = currentRoute == DeviceInfoRoutes.OVERVIEW ||
        currentRoute == DeviceInfoRoutes.HARDWARE ||
        currentRoute == DeviceInfoRoutes.SYSTEM
    val selectedMidnightTab = when (currentRoute) {
        DeviceInfoRoutes.HARDWARE -> MidnightTab.HARDWARE
        DeviceInfoRoutes.SYSTEM -> MidnightTab.SYSTEM
        else -> MidnightTab.LIVE
    }
    var showToolsSheet by rememberSaveable { mutableStateOf(false) }
    val onNavigateBack: () -> Unit = remember(navController) {
        { navController.popBackStack() }
    }
    val onLinkOpenFailed: (String) -> Unit = remember(snackbarHostState) {
        { message ->
            scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(message)
            }
        }
    }
    val onToggleEditMode: () -> Unit = remember {
        { isEditMode = !isEditMode }
    }
    val onEnterEditMode: () -> Unit = remember {
        { isEditMode = true }
    }
    val onResetLayout: () -> Unit = remember(settingsViewModel, snackbarHostState) {
        {
            settingsViewModel.resetOverviewCustomization()
            scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar("Restored default layout")
            }
        }
    }
    val resolvedAppAnalyzerViewModel = appAnalyzerViewModel ?: remember(context) {
        AppAnalyzerViewModel(
            AppAnalyzerRepository(
                context.applicationContext,
                LiveShizukuPrivilegeBridge(context.applicationContext)
            )
        )
    }
    val resolvedSpeedTestViewModel = speedTestViewModel ?: remember {
        SpeedTestViewModel()
    }
    val resolvedAtlasViewModel = atlasViewModel ?: remember(context) {
        AtlasViewModel(keyStore = AtlasKeyStore(context.applicationContext))
    }
    val atlasConfig by resolvedAtlasViewModel.config.collectAsStateWithLifecycle()

    Box(modifier = Modifier.fillMaxSize()) {
        CompositionLocalProvider(LocalCopyMode provides copyMode) {
            ProvideEditModeWobble(isEditMode = isEditMode) {
                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    snackbarHost = {
                        SnackbarHost(
                            hostState = snackbarHostState,
                            modifier = if (showPrimaryChrome && useNavigationRail) {
                                Modifier.navigationBarsPadding()
                            } else {
                                Modifier
                            }
                        )
                    },
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    topBar = {
            // Reference UI uses clean in-screen headers without a top bar on main tabs.
        },
        bottomBar = {
            if (showMidnightBottomBar) {
                MidnightFloatingBottomBar(
                    selectedTab = selectedMidnightTab,
                    onSelectTab = { tab ->
                        val target = when (tab) {
                            MidnightTab.LIVE -> DeviceInfoRoutes.OVERVIEW
                            MidnightTab.HARDWARE -> DeviceInfoRoutes.HARDWARE
                            MidnightTab.SYSTEM -> DeviceInfoRoutes.SYSTEM
                        }
                        navigateToMainTab(target)
                    },
                    onActionClick = { showToolsSheet = true }
                )
            }
        }
    ) { innerPadding ->
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag("main_content_pane"),
                contentAlignment = Alignment.TopCenter
            ) {
                NavHost(
                    navController = navController,
                    startDestination = DeviceInfoRoutes.OVERVIEW,
                    enterTransition = {
                        DeviceInfoMotion.hierarchicalEnter(reducedMotion)
                    },
                    exitTransition = {
                        DeviceInfoMotion.hierarchicalExit(reducedMotion)
                    },
                    popEnterTransition = {
                        DeviceInfoMotion.hierarchicalPopEnter(reducedMotion)
                    },
                    popExitTransition = {
                        DeviceInfoMotion.hierarchicalPopExit(reducedMotion)
                    },
                    modifier = Modifier
                        .widthIn(max = 1200.dp)
                        .fillMaxSize()
                        .clipToBounds()
                ) {
                    composable(DeviceInfoRoutes.OVERVIEW) {
                        val diagnosticsState by deviceInfoViewModel.uiState.collectAsStateWithLifecycle()
                        val telemetryHistory by deviceInfoViewModel.telemetryHistory.collectAsStateWithLifecycle()
                        DiagnosticsStateHost(
                            state = diagnosticsState,
                            onRetry = onRetryDiagnostics
                        ) { snapshot ->
                            MidnightLiveScreen(
                                snapshot = snapshot,
                                telemetryHistory = telemetryHistory,
                                onOpenNetworkDetail = {
                                    navController.navigate(DeviceInfoRoutes.NETWORK_DETAIL) {
                                        launchSingleTop = true
                                    }
                                },
                                onOpenHardware = onNavigateToHardware,
                                onOpenBatteryStorage = onNavigateToBatteryStorage,
                                onOpenApps = onOpenAppsAnalyzer,
                                onOpenSpeedTest = onOpenSpeedTest,
                                onOpenAtlas = onOpenAtlas,
                                onOpenAccess = onNavigateToAccess,
                                onOpenHardwareTests = onOpenHardwareTests,
                                onShareSummaryCard = onShareSummaryCard,
                                onRefresh = onRefresh
                            )
                        }
                    }

                    composable(DeviceInfoRoutes.NETWORK_DETAIL) {
                        val diagnosticsState by deviceInfoViewModel.uiState.collectAsStateWithLifecycle()
                        val telemetryHistory by deviceInfoViewModel.telemetryHistory.collectAsStateWithLifecycle()
                        DiagnosticsStateHost(
                            state = diagnosticsState,
                            onRetry = onRetryDiagnostics
                        ) { snapshot ->
                            MidnightNetworkDetailScreen(
                                snapshot = snapshot,
                                telemetryHistory = telemetryHistory,
                                onBack = onNavigateBack,
                                onShare = onExportReportPdf,
                                onOpenSpeedTest = onOpenSpeedTest,
                                onCopy = onCopy
                            )
                        }
                    }

                    composable(DeviceInfoRoutes.SYSTEM_DETAIL) {
                        val diagnosticsState by deviceInfoViewModel.uiState.collectAsStateWithLifecycle()
                        DiagnosticsStateHost(
                            state = diagnosticsState,
                            onRetry = onRetryDiagnostics
                        ) { snapshot ->
                            MidnightSystemDetailScreen(
                                snapshot = snapshot,
                                onBack = onNavigateBack,
                                onShare = onExportReportPdf,
                                onCopy = onCopy
                            )
                        }
                    }

                    composable(DeviceInfoRoutes.HARDWARE) {
                        val diagnosticsState by deviceInfoViewModel.uiState.collectAsStateWithLifecycle()
                        DiagnosticsStateHost(
                            state = diagnosticsState,
                            onRetry = onRetryDiagnostics
                        ) { snapshot ->
                            MidnightHardwareScreen(
                                snapshot = snapshot,
                                onCopy = onCopy,
                                onOpenHardwareTests = onOpenHardwareTests
                            )
                        }
                    }

                    composable(DeviceInfoRoutes.HARDWARE_TESTS) {
                        val diagnosticsState by deviceInfoViewModel.uiState.collectAsStateWithLifecycle()
                        val modelName = (diagnosticsState as? DiagnosticsUiState.Ready)?.snapshot?.overview?.model
                            ?: android.os.Build.MODEL
                        HardwareTestsScreen(
                            deviceModel = modelName,
                            onBack = onNavigateBack,
                            onShowMessage = onLinkOpenFailed
                        )
                    }

                    composable(DeviceInfoRoutes.SYSTEM) {
                        val diagnosticsState by deviceInfoViewModel.uiState.collectAsStateWithLifecycle()
                        DiagnosticsStateHost(
                            state = diagnosticsState,
                            onRetry = onRetryDiagnostics
                        ) { snapshot ->
                            MidnightSystemScreen(
                                snapshot = snapshot,
                                onOpenSystemDetail = onOpenSystemDetail,
                                onOpenNetworkDetail = {
                                    navController.navigate(DeviceInfoRoutes.NETWORK_DETAIL) {
                                        launchSingleTop = true
                                    }
                                },
                                onOpenAccess = onNavigateToAccess,
                                onOpenApps = onOpenAppsAnalyzer,
                                onCopy = onCopy
                            )
                        }
                    }

                    composable(DeviceInfoRoutes.ACCESS) {
                        val accessState by collectScopedDiagnostics(deviceInfoViewModel) { it.access }
                        val isVerifyingRoot by deviceInfoViewModel.isVerifyingRoot.collectAsStateWithLifecycle()
                        ScopedStateHost(
                            state = accessState,
                            onRetry = onRetryDiagnostics
                        ) { access ->
                            AccessScreen(
                                access = access,
                                isVerifyingRoot = isVerifyingRoot,
                                onVerifyRootAccess = { deviceInfoViewModel.verifyRootAccessExplicitly() },
                                onRequestShizukuPermission = {
                                    when (deviceInfoViewModel.requestShizukuPermission()) {
                                        ShizukuMonitor.PermissionRequestDispatchResult.DISPATCHED,
                                        ShizukuMonitor.PermissionRequestDispatchResult.ALREADY_GRANTED -> Unit
                                        ShizukuMonitor.PermissionRequestDispatchResult.RATIONALE_REQUIRED_DISPATCHED -> {
                                            scope.launch {
                                                snackbarHostState.showSnackbar("If no prompt appears, authorize Bonnet in the Shizuku app.")
                                            }
                                        }
                                        ShizukuMonitor.PermissionRequestDispatchResult.NOT_RUNNING -> {
                                            scope.launch {
                                                snackbarHostState.showSnackbar("Shizuku service is not running.")
                                            }
                                        }
                                        ShizukuMonitor.PermissionRequestDispatchResult.UNSUPPORTED_PRE_V11 -> {
                                            scope.launch {
                                                snackbarHostState.showSnackbar("Installed Shizuku version is older than API v11.")
                                            }
                                        }
                                        ShizukuMonitor.PermissionRequestDispatchResult.FAILED -> {
                                            scope.launch {
                                                snackbarHostState.showSnackbar("Failed to request Shizuku permission.")
                                            }
                                        }
                                    }
                                },
                                onReconnectShizuku = { deviceInfoViewModel.reconnectShizuku() },
                                onOpenShizukuApp = { pkg ->
                                    val launchIntent = context.packageManager.getLaunchIntentForPackage(pkg)
                                    if (launchIntent != null) {
                                        runCatching {
                                            context.startActivity(launchIntent)
                                        }.onFailure {
                                            scope.launch {
                                                snackbarHostState.showSnackbar("Unable to launch Shizuku app.")
                                            }
                                        }
                                    } else {
                                        scope.launch {
                                            snackbarHostState.showSnackbar("Unable to launch Shizuku app.")
                                        }
                                    }
                                },
                                onOpenUsbDebuggingSettings = {
                                    val result = SettingsNavigator.openUsbDebuggingSettings(
                                        context = context,
                                        developerOptionsEnabled = access.adb.developerOptionsEnabled
                                    )
                                    result.feedbackMessage?.let { msg ->
                                        scope.launch {
                                            snackbarHostState.currentSnackbarData?.dismiss()
                                            snackbarHostState.showSnackbar(msg)
                                        }
                                    }
                                },
                                onCopy = onCopy,
                                isEditMode = isEditMode,
                                onEnterEditMode = onEnterEditMode,
                                accessCardOrder = normalizedCustomization.accessCardOrder,
                                onReorderAccessCard = { from, to ->
                                    settingsViewModel.updateOverviewCustomization {
                                        it.moveAccessCard(from, to)
                                    }
                                }
                            )
                        }
                    }

                    composable(DeviceInfoRoutes.BATTERY_STORAGE) {
                        val batteryStorageState by collectScopedDiagnostics(deviceInfoViewModel) { snapshot ->
                            BatteryStorageUiSlice(
                                battery = snapshot.battery,
                                storage = snapshot.storage,
                                connectivity = snapshot.connectivity
                            )
                        }
                        ScopedStateHost(
                            state = batteryStorageState,
                            onRetry = onRetryDiagnostics
                        ) { slice ->
                            BatteryStorageScreen(
                                battery = slice.battery,
                                storage = slice.storage,
                                connectivity = slice.connectivity,
                                onCopy = onCopy,
                                onOpenSpeedTest = onOpenSpeedTest,
                                isEditMode = isEditMode,
                                onEnterEditMode = onEnterEditMode,
                                powerTabOrder = normalizedCustomization.powerTabOrder,
                                onReorderPowerTab = { from, to ->
                                    settingsViewModel.updateOverviewCustomization {
                                        it.movePowerTab(from, to)
                                    }
                                }
                            )
                        }
                    }

                    composable(DeviceInfoRoutes.SETTINGS) {
                        val settings by settingsViewModel.settings.collectAsStateWithLifecycle()
                        val pdfExportState by deviceInfoViewModel.pdfExportState.collectAsStateWithLifecycle()
                        SettingsScreen(
                            settings = settings,
                            hasUpdateBadge = hasUpdateBadge,
                            onSelectTheme = { settingsViewModel.setThemeMode(it) },
                            onToggleDynamicColor = { settingsViewModel.setDynamicColor(it) },
                            onToggleFloatingNavBar = { settingsViewModel.setFloatingNavBar(it) },
                            onToggleAutoCheckUpdates = { settingsViewModel.setAutoCheckUpdates(it) },
                            onRefreshAll = {
                                deviceInfoViewModel.refresh(forceRefreshStatic = true)
                                scope.launch {
                                    snackbarHostState.showSnackbar("Refreshed all device diagnostics")
                                }
                            },
                            onOpenUpdates = { navController.navigate(DeviceInfoRoutes.UPDATES) },
                            onOpenAbout = { navController.navigate(DeviceInfoRoutes.ABOUT) },
                            onBack = onNavigateBack,
                            isExportingReport = pdfExportState != PdfExportUiState.Idle,
                            onExportReportPdf = onExportReportPdf,
                            onLinkOpenFailed = onLinkOpenFailed,
                            isShizukuConnected = shizukuConnected,
                            onToggleAutoInstallShizuku = { enabled ->
                                if (enabled && !shizukuConnected) {
                                    scope.launch {
                                        snackbarHostState.currentSnackbarData?.dismiss()
                                        snackbarHostState.showSnackbar("Enable Shizuku permission first before enabling auto-install updates.")
                                    }
                                } else {
                                    settingsViewModel.setAutoInstallUpdatesWithShizuku(enabled)
                                }
                            },
                            onSelectCopyMode = { settingsViewModel.setCopyMode(it) },
                            onSelectUpdateChannel = { newChannel ->
                                settingsViewModel.setUpdateChannel(newChannel)
                                updateViewModel.onUpdateChannelChanged(newChannel)
                                if (autoCheckUpdates ||
                                    updateNotificationsEnabled ||
                                    updateUiState is UpdateUiState.UpdateAvailable
                                ) {
                                    updateViewModel.checkForUpdates(
                                        silent = true,
                                        autoInstallWithShizuku = autoInstallWithShizuku,
                                        shizukuConnected = shizukuConnected,
                                        channel = newChannel
                                    )
                                }
                            },
                            hasNotificationPermission = hasNotificationPermission,
                            onToggleUpdateNotifications = { enabled ->
                                if (!enabled) {
                                    pendingNotificationEnableFromSettings = false
                                    settingsViewModel.setUpdateNotificationsEnabled(false)
                                    UpdateCheckScheduler.syncSchedule(context, false)
                                } else if (UpdateNotificationManager.hasNotificationPermission(context)) {
                                    hasNotificationPermission = true
                                    settingsViewModel.setUpdateNotificationsEnabled(true)
                                    UpdateCheckScheduler.syncSchedule(context, true)
                                    updateViewModel.checkForUpdates(
                                        silent = true,
                                        autoInstallWithShizuku = autoInstallWithShizuku,
                                        shizukuConnected = shizukuConnected,
                                        channel = updateChannel
                                    )
                                } else {
                                    pendingNotificationFromWelcomeReplay = false
                                    pendingNotificationEnableFromSettings = true
                                    settingsViewModel.markNotificationPermissionRequested()
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            },
                            onToggleThermalAlerts = { enabled ->
                                if (!enabled) {
                                    settingsViewModel.setThermalAlertsEnabled(false)
                                } else if (UpdateNotificationManager.hasNotificationPermission(context)) {
                                    hasNotificationPermission = true
                                    settingsViewModel.setThermalAlertsEnabled(true)
                                } else {
                                    pendingBatteryAlertKindFromSettings = "thermal"
                                    settingsViewModel.markNotificationPermissionRequested()
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            },
                            onSelectThermalThreshold = { settingsViewModel.setThermalAlertThresholdCelsius(it) },
                            onToggleBatteryLowAlert = { enabled ->
                                if (!enabled) {
                                    settingsViewModel.setBatteryLowAlertEnabled(false)
                                } else if (UpdateNotificationManager.hasNotificationPermission(context)) {
                                    hasNotificationPermission = true
                                    settingsViewModel.setBatteryLowAlertEnabled(true)
                                } else {
                                    pendingBatteryAlertKindFromSettings = "low"
                                    settingsViewModel.markNotificationPermissionRequested()
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            },
                            onSelectBatteryLowThreshold = { settingsViewModel.setBatteryLowThresholdPercent(it) },
                            onToggleSlowChargingAlert = { enabled ->
                                if (!enabled) {
                                    settingsViewModel.setSlowChargingAlertEnabled(false)
                                } else if (UpdateNotificationManager.hasNotificationPermission(context)) {
                                    hasNotificationPermission = true
                                    settingsViewModel.setSlowChargingAlertEnabled(true)
                                } else {
                                    pendingBatteryAlertKindFromSettings = "slow"
                                    settingsViewModel.markNotificationPermissionRequested()
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            },
                            onOpenSummaryCard = onShareSummaryCard,
                            onOpenHardwareTests = onOpenHardwareTests,
                            onPinVitalsWidget = onPinVitalsWidget,
                            onOpenChangelog = {
                                showManualChangelogDialog = true
                                updateViewModel.loadChangelog(
                                    previousVersionName = null,
                                    currentVersionName = currentVersionName,
                                    showAllWhenEmptyPrevious = true,
                                    channel = updateChannel
                                )
                            },
                            onOpenSupport = { showManualSupportDialog = true },
                            onOpenWelcome = {
                                replayPermissionFeedback = null
                                navController.navigate(DeviceInfoRoutes.WELCOME)
                            },
                        )
                    }

                    composable(DeviceInfoRoutes.UPDATES) {
                        val updateState by updateViewModel.uiState.collectAsStateWithLifecycle()
                        UpdateScreen(
                            uiState = updateState,
                            onCheckForUpdates = {
                                updateViewModel.checkForUpdates(
                                    silent = false,
                                    autoInstallWithShizuku = autoInstallWithShizuku,
                                    shizukuConnected = shizukuConnected,
                                    channel = updateChannel
                                )
                            },
                            onDownloadAndVerify = { release ->
                                updateViewModel.downloadAndVerify(
                                    release = release,
                                    installWithShizukuWhenVerified = autoInstallWithShizuku && shizukuConnected
                                )
                            },
                            onRefreshInstallPermission = { updateViewModel.refreshInstallPermission(context) },
                            onBack = onNavigateBack,
                            shizukuConnected = shizukuConnected,
                            onInstallViaShizuku = { release, apkPath ->
                                updateViewModel.installVerifiedApkViaShizuku(release, apkPath)
                            },
                            updateChannel = updateChannel,
                            onSelectUpdateChannel = { newChannel ->
                                settingsViewModel.setUpdateChannel(newChannel)
                                updateViewModel.onUpdateChannelChanged(newChannel)
                                updateViewModel.checkForUpdates(
                                    silent = false,
                                    autoInstallWithShizuku = autoInstallWithShizuku,
                                    shizukuConnected = shizukuConnected,
                                    channel = newChannel
                                )
                            }
                        )
                    }

                    composable(DeviceInfoRoutes.ABOUT) {
                        AboutScreen(
                            onCopy = onCopy,
                            onBack = onNavigateBack,
                            onLinkOpenFailed = onLinkOpenFailed,
                            onOpenChangelog = {
                                showManualChangelogDialog = true
                                updateViewModel.loadChangelog(
                                    previousVersionName = null,
                                    currentVersionName = currentVersionName,
                                    showAllWhenEmptyPrevious = true,
                                    channel = updateChannel
                                )
                            },
                            onOpenSupport = { showManualSupportDialog = true }
                        )
                    }

                    composable(DeviceInfoRoutes.APPS) {
                        AppAnalyzerScreen(
                            viewModel = resolvedAppAnalyzerViewModel,
                            onCopy = onCopy,
                            onShowMessage = onLinkOpenFailed,
                            onBack = onNavigateBack
                        )
                    }

                    composable(DeviceInfoRoutes.SPEED_TEST) {
                        val connectivityState by collectScopedDiagnostics(deviceInfoViewModel) { it.connectivity }
                        ScopedStateHost(
                            state = connectivityState,
                            onRetry = onRetryDiagnostics
                        ) { connectivity ->
                            SpeedTestScreen(
                                viewModel = resolvedSpeedTestViewModel,
                                connectivity = connectivity,
                                onCopy = onCopy,
                                onBack = onNavigateBack
                            )
                        }
                    }

                    composable(DeviceInfoRoutes.ATLAS_AI) {
                        val diagnosticsState by deviceInfoViewModel.uiState.collectAsStateWithLifecycle()
                        val snapshot = (diagnosticsState as? DiagnosticsUiState.Ready)?.snapshot
                        AtlasScreen(
                            viewModel = resolvedAtlasViewModel,
                            snapshot = snapshot,
                            appVersion = currentVersionName,
                            onCopy = onCopy,
                            onLinkOpenFailed = onLinkOpenFailed,
                            onBack = onNavigateBack
                        )
                    }

                    composable(DeviceInfoRoutes.WELCOME) {
                        val settings by settingsViewModel.settings.collectAsStateWithLifecycle()
                        val diagnosticsState by deviceInfoViewModel.uiState.collectAsStateWithLifecycle()
                        val isVerifyingRoot by deviceInfoViewModel.isVerifyingRoot.collectAsStateWithLifecycle()

                        val accessSnapshot = (diagnosticsState as? DiagnosticsUiState.Ready)?.snapshot?.access
                        val permissionsState = remember(
                            accessSnapshot,
                            isVerifyingRoot,
                            hasNotificationPermission,
                            canInstallPackages
                        ) {
                            WelcomePermissionsState(
                                shizuku = accessSnapshot?.shizuku,
                                root = accessSnapshot?.root,
                                isVerifyingRoot = isVerifyingRoot,
                                hasNotificationPermission = hasNotificationPermission,
                                canInstallPackages = canInstallPackages
                            )
                        }

                        WelcomeScreen(
                            themeMode = settings.themeMode,
                            dynamicColor = settings.dynamicColor,
                            onSelectTheme = { settingsViewModel.setThemeMode(it) },
                            onToggleDynamicColor = { settingsViewModel.setDynamicColor(it) },
                            onFinish = {
                                replayPermissionFeedback = null
                                onNavigateBack()
                            },
                            isReplay = true,
                            versionName = currentVersionName,
                            permissionsState = permissionsState,
                            onRequestShizukuPermission = {
                                when (deviceInfoViewModel.requestShizukuPermission()) {
                                    ShizukuMonitor.PermissionRequestDispatchResult.DISPATCHED,
                                    ShizukuMonitor.PermissionRequestDispatchResult.ALREADY_GRANTED -> {
                                        replayPermissionFeedback = null
                                    }
                                    ShizukuMonitor.PermissionRequestDispatchResult.RATIONALE_REQUIRED_DISPATCHED -> {
                                        replayPermissionFeedback = "If no prompt appears, authorize Bonnet in the Shizuku app."
                                    }
                                    ShizukuMonitor.PermissionRequestDispatchResult.NOT_RUNNING -> {
                                        replayPermissionFeedback = "Shizuku service is not running."
                                    }
                                    ShizukuMonitor.PermissionRequestDispatchResult.UNSUPPORTED_PRE_V11 -> {
                                        replayPermissionFeedback = "Installed Shizuku version is older than API v11."
                                    }
                                    ShizukuMonitor.PermissionRequestDispatchResult.FAILED -> {
                                        replayPermissionFeedback = "Failed to request Shizuku permission."
                                    }
                                }
                            },
                            onReconnectShizuku = {
                                replayPermissionFeedback = null
                                deviceInfoViewModel.reconnectShizuku()
                            },
                            onOpenShizukuApp = { pkg ->
                                val launchIntent = context.packageManager.getLaunchIntentForPackage(pkg)
                                if (launchIntent != null) {
                                    runCatching {
                                        context.startActivity(launchIntent)
                                    }.onFailure {
                                        replayPermissionFeedback = "Unable to launch Shizuku app."
                                    }
                                } else {
                                    replayPermissionFeedback = "Unable to launch Shizuku app."
                                }
                            },
                            onVerifyRootAccess = {
                                replayPermissionFeedback = null
                                deviceInfoViewModel.verifyRootAccessExplicitly()
                            },
                            onRequestNotificationPermission = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    pendingNotificationEnableFromSettings = false
                                    pendingNotificationFromWelcomeReplay = true
                                    settingsViewModel.markNotificationPermissionRequested()
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            },
                            onRequestInstallPermission = {
                                runCatching {
                                    context.startActivity(ApkInstaller.buildInstallPermissionIntent(context))
                                }.onFailure {
                                    replayPermissionFeedback = resources.getString(R.string.update_install_permission_needed)
                                }
                            },
                            permissionFeedbackMessage = replayPermissionFeedback,
                            onDismissPermissionFeedback = { replayPermissionFeedback = null }
                        )
                    }
                }
            }
        }
    }
    }
    }

    when (releaseFlowStage) {
        ReleaseFlowStage.CHANGELOG -> {
            val changelogState by updateViewModel.changelogState.collectAsStateWithLifecycle()
            WhatsNewChangelogDialog(
                state = changelogState,
                currentVersionName = currentVersionName,
                previousVersionName = releaseFlowPreviousVersion,
                isReleaseFlow = true,
                onRetry = {
                    updateViewModel.loadChangelog(
                        previousVersionName = releaseFlowPreviousVersion,
                        currentVersionName = currentVersionName,
                        showAllWhenEmptyPrevious = false,
                        channel = updateChannel
                    )
                },
                onPrimaryAction = {
                    settingsViewModel.markVersionSeen(currentVersionCode, currentVersionName)
                    releaseFlowStage = ReleaseFlowStage.SUPPORT
                },
                onDismiss = {
                    settingsViewModel.markVersionSeen(currentVersionCode, currentVersionName)
                    releaseFlowStage = ReleaseFlowStage.NONE
                },
                onLinkOpenFailed = onLinkOpenFailed
            )
        }
        ReleaseFlowStage.SUPPORT -> {
            UpiSupportDialog(
                isReleaseFlow = true,
                onDismiss = {
                    settingsViewModel.markVersionSeen(currentVersionCode, currentVersionName)
                    releaseFlowStage = ReleaseFlowStage.NONE
                },
                onCopiedUpiId = {
                    scope.launch {
                        snackbarHostState.currentSnackbarData?.dismiss()
                        snackbarHostState.showSnackbar(resources.getString(R.string.support_copied_upi))
                    }
                },
                onFeedback = onLinkOpenFailed
            )
        }
        ReleaseFlowStage.NONE -> Unit
    }

    if (showManualChangelogDialog) {
        val changelogState by updateViewModel.changelogState.collectAsStateWithLifecycle()
        WhatsNewChangelogDialog(
            state = changelogState,
            currentVersionName = currentVersionName,
            previousVersionName = null,
            isReleaseFlow = false,
            onRetry = {
                updateViewModel.loadChangelog(
                    previousVersionName = null,
                    currentVersionName = currentVersionName,
                    showAllWhenEmptyPrevious = true,
                    channel = updateChannel
                )
            },
            onPrimaryAction = { showManualChangelogDialog = false },
            onDismiss = { showManualChangelogDialog = false },
            onLinkOpenFailed = onLinkOpenFailed
        )
    }

    if (showManualSupportDialog) {
        UpiSupportDialog(
            isReleaseFlow = false,
            onDismiss = { showManualSupportDialog = false },
            onCopiedUpiId = {
                scope.launch {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(resources.getString(R.string.support_copied_upi))
                }
            },
            onFeedback = onLinkOpenFailed
        )
    }

    val availableUpdateForPopup = updateUiState as? UpdateUiState.UpdateAvailable
    if (
        availableUpdateForPopup != null &&
        enableAutoReleasePopup &&
        hasLoadedSettings &&
        releaseFlowStage == ReleaseFlowStage.NONE &&
        !showManualChangelogDialog &&
        !showManualSupportDialog &&
        !showPdfExportOptionsDialog &&
        !showSummaryCardDialog &&
        currentRoute != DeviceInfoRoutes.UPDATES &&
        currentRoute != DeviceInfoRoutes.WELCOME &&
        availableUpdateForPopup.release.tagName != dismissedUpdatePopupTag
    ) {
        UpdateAvailableWhatsNewDialog(
            currentVersionName = currentVersionName,
            release = availableUpdateForPopup.release,
            onUpdateNow = {
                dismissedUpdatePopupTag = availableUpdateForPopup.release.tagName
                navController.navigate(DeviceInfoRoutes.UPDATES) {
                    launchSingleTop = true
                }
            },
            onDismiss = {
                dismissedUpdatePopupTag = availableUpdateForPopup.release.tagName
            },
            onLinkOpenFailed = onLinkOpenFailed
        )
    }

    if (showPdfExportOptionsDialog) {
        val dialogStage = when {
            activePdfExportState != PdfExportUiState.Idle -> PdfExportDialogStage.InProgress(activePdfExportState)
            savedPdfFileName != null -> PdfExportDialogStage.Success(
                fileName = savedPdfFileName.orEmpty(),
                canShare = savedPdfUriString != null
            )
            pdfExportErrorMessage != null -> PdfExportDialogStage.Error(pdfExportErrorMessage.orEmpty())
            else -> PdfExportDialogStage.Options
        }
        PdfReportExportDialog(
            stage = dialogStage,
            includeFullIpAddress = includeFullIpAddressInPdf,
            onToggleIncludeFullIp = { includeFullIpAddressInPdf = it },
            onGeneratePdf = { launchPdfExport(includeFullIpAddressInPdf) },
            onShareSavedPdf = {
                val uriStr = savedPdfUriString ?: return@PdfReportExportDialog
                runCatching {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = DeviceReportNaming.REPORT_MIME_TYPE
                        putExtra(Intent.EXTRA_STREAM, uriStr.toUri())
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "Share PDF Report"))
                }.onFailure { err ->
                    scope.launch {
                        snackbarHostState.currentSnackbarData?.dismiss()
                        snackbarHostState.showSnackbar(
                            err.message ?: "Unable to share PDF report."
                        )
                    }
                }
            },
            onSaveAnotherCopy = {
                savedPdfFileName = null
                savedPdfUriString = null
                pdfExportErrorMessage = null
                launchPdfExport(includeFullIpAddressInPdf)
            },
            onDismiss = {
                showPdfExportOptionsDialog = false
                savedPdfFileName = null
                savedPdfUriString = null
                pdfExportErrorMessage = null
            },
            onOpenSummaryCard = {
                showPdfExportOptionsDialog = false
                savedPdfFileName = null
                savedPdfUriString = null
                pdfExportErrorMessage = null
                onShareSummaryCard()
            }
        )
    }

    if (showSummaryCardDialog) {
        val snap = (diagnosticsStateForExtras as? DiagnosticsUiState.Ready)?.snapshot
        if (snap != null) {
            SummaryCardShareDialog(
                snapshot = snap,
                appVersion = currentVersionName,
                maskIpAddresses = maskIpInSummaryCard,
                onToggleMaskIp = { maskIpInSummaryCard = it },
                onSharePng = {
                    scope.launch {
                        val uriRes = withContext(Dispatchers.IO) {
                            runCatching {
                                DeviceSummaryExporter.writeCachePngForShare(
                                    context = context,
                                    snapshot = snap,
                                    appVersion = currentVersionName,
                                    maskIpAddresses = maskIpInSummaryCard
                                )
                            }
                        }
                        uriRes.onSuccess { uri ->
                            runCatching {
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "image/png"
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(Intent.createChooser(intent, "Share Summary Card"))
                            }.onFailure { err ->
                                snackbarHostState.showSnackbar(err.message ?: "Unable to share image")
                            }
                        }.onFailure { err ->
                            snackbarHostState.showSnackbar(err.message ?: "Unable to render summary card")
                        }
                    }
                },
                onSavePng = {
                    runCatching {
                        val safeModel = snap.overview.model.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "Device" }
                        saveSummaryPngLauncher.launch("Bonnet_${safeModel}_Summary.png")
                    }.onFailure {
                        scope.launch { snackbarHostState.showSnackbar("No file saver available.") }
                    }
                },
                onCopyMarkdown = { md ->
                    ClipboardUtils.copyText(context, "Bonnet Summary (Markdown)", md)
                    scope.launch {
                        snackbarHostState.currentSnackbarData?.dismiss()
                        snackbarHostState.showSnackbar("Copied Markdown summary")
                    }
                },
                onShareMarkdown = { md ->
                    runCatching {
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/markdown"
                            putExtra(Intent.EXTRA_TEXT, md)
                        }
                        context.startActivity(Intent.createChooser(intent, "Share Markdown Summary"))
                    }.onFailure {
                        scope.launch { snackbarHostState.showSnackbar("Unable to share Markdown") }
                    }
                },
                onCopyJson = { json ->
                    ClipboardUtils.copyText(context, "Bonnet Summary (JSON)", json)
                    scope.launch {
                        snackbarHostState.currentSnackbarData?.dismiss()
                        snackbarHostState.showSnackbar("Copied JSON snapshot")
                    }
                },
                onShareJson = { json ->
                    runCatching {
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "application/json"
                            putExtra(Intent.EXTRA_TEXT, json)
                        }
                        context.startActivity(Intent.createChooser(intent, "Share JSON Snapshot"))
                    }.onFailure {
                        scope.launch { snackbarHostState.showSnackbar("Unable to share JSON") }
                    }
                },
                onDismiss = { showSummaryCardDialog = false }
            )
        }
    }
        if (showToolsSheet) {
            val toolEntries = remember(themeMode) {
                listOf(
                    MidnightToolEntry("palette_item_hardware_tests", "Hardware Tests", "Dead pixel, multi-touch, mic & live sensor graphs", AppIcons.Lucide.Wrench, onOpenHardwareTests),
                    MidnightToolEntry("palette_item_summary_card", "Share Summary Card", "Export redacted PNG, Markdown & JSON snapshot", AppIcons.Lucide.Share2, onShareSummaryCard),
                    MidnightToolEntry("palette_item_network_activity", "Network Activity", "Live download & upload sparklines", AppIcons.Lucide.Network) {
                        navController.navigate(DeviceInfoRoutes.NETWORK_DETAIL) { launchSingleTop = true }
                    },
                    MidnightToolEntry("palette_item_battery_&_storage", "Battery & Storage", "Battery telemetry & storage volumes", AppIcons.Lucide.HardDrive, onNavigateToBatteryStorage),
                    MidnightToolEntry("palette_item_system_access", "System Access", "Root, Shizuku & ADB status", AppIcons.Lucide.Shield, onNavigateToAccess),
                    MidnightToolEntry("palette_item_app_analyzer", "App Analyzer", "Installed apps, permissions & APK certificates", AppIcons.Lucide.Package, onOpenAppsAnalyzer),
                    MidnightToolEntry("palette_item_speed_test", "Speed Test", "Live download, upload & ping benchmark", AppIcons.Lucide.Gauge, onOpenSpeedTest),
                    MidnightToolEntry("palette_item_atlas_ai", "Atlas AI", "AI diagnostics assistant", AppIcons.Lucide.Sparkles, onOpenAtlas),
                    MidnightToolEntry("palette_item_export_pdf", "Export PDF Report", "Generate full hardware & system PDF", AppIcons.Lucide.FileText, onExportReportPdf),
                    MidnightToolEntry("palette_item_pin_widget", "Add Home Widget", "Pin live Midnight Vitals widget", AppIcons.Lucide.LayoutGrid, onPinVitalsWidget),
                    MidnightToolEntry("palette_item_refresh", "Refresh Telemetry", "Re-read sensors & system state", AppIcons.Lucide.RefreshCw, onRefresh),
                    MidnightToolEntry("palette_item_settings", "Settings", "Theme, copy mode, notifications & updates", AppIcons.Lucide.Settings, onOpenSettings),
                    MidnightToolEntry("palette_item_updates", "Updates", "Check GitHub releases & changelog", AppIcons.Lucide.Download) {
                        navController.navigate(DeviceInfoRoutes.UPDATES)
                    },
                    MidnightToolEntry("palette_item_about", "About Bonnet", "Version, credits & links", AppIcons.Lucide.Info) {
                        navController.navigate(DeviceInfoRoutes.ABOUT)
                    }
                )
            }
            MidnightToolsSheet(
                themeMode = themeMode,
                entries = toolEntries,
                onSelectTheme = { settingsViewModel.setThemeMode(it) },
                onDismiss = { showToolsSheet = false }
            )
        }
        if (showCommandPalette) {
            val paletteEntries = remember(themeMode) {
                listOf(
                    CommandPaletteEntry("All Systems", "Local Android device overview table & grid", "Pages", AppIcons.Lucide.Server, onOpenHome),
                    CommandPaletteEntry("System Detail", "Live CPU, memory, disk, network, thermal & battery charts", "Pages", AppIcons.Lucide.Activity, onOpenSystemDetail),
                    CommandPaletteEntry("Hardware Specs", "CPU, GPU, RAM, display & sensors", "Pages", AppIcons.Lucide.Cpu, onNavigateToHardware),
                    CommandPaletteEntry("System & Build", "OS, kernel, build fingerprint & properties", "Pages", AppIcons.Lucide.SquareTerminal) { navigateToMainTab(DeviceInfoRoutes.SYSTEM) },
                    CommandPaletteEntry("Battery & Storage", "Battery telemetry, volumes & connectivity", "Pages", AppIcons.Lucide.HardDrive, onNavigateToBatteryStorage),
                    CommandPaletteEntry("System Access", "Root, Shizuku & ADB status", "Pages", AppIcons.Lucide.Shield, onNavigateToAccess),
                    CommandPaletteEntry("Hardware Tests", "Dead pixel, multi-touch, mic & live sensor graphs", "Tools", AppIcons.Lucide.Wrench, onOpenHardwareTests),
                    CommandPaletteEntry("App Analyzer", "Installed apps, permissions & APK certificates", "Tools", AppIcons.Lucide.Package, onOpenAppsAnalyzer),
                    CommandPaletteEntry("Speed Test", "Live download, upload & ping benchmark", "Tools", AppIcons.Lucide.Gauge, onOpenSpeedTest),
                    CommandPaletteEntry("Atlas AI", "AI diagnostics assistant", "Tools", AppIcons.Lucide.Sparkles, onOpenAtlas),
                    CommandPaletteEntry("Share Summary Card", "Export redacted PNG, Markdown & JSON snapshot", "Actions", AppIcons.Lucide.Share2, onShareSummaryCard),
                    CommandPaletteEntry("Export PDF Report", "Generate full hardware & system PDF", "Actions", AppIcons.Lucide.FileText, onExportReportPdf),
                    CommandPaletteEntry("Add Home Widget", "Pin live Midnight Vitals widget", "Actions", AppIcons.Lucide.LayoutGrid, onPinVitalsWidget),
                    CommandPaletteEntry("Refresh Telemetry", "Re-read sensors & system state", "Actions", AppIcons.Lucide.RefreshCw, onRefresh),
                    CommandPaletteEntry("Switch Theme", "Cycle Light / Dark / System (${themeMode.name})", "Actions", AppIcons.Lucide.SunMoon, onCycleTheme),
                    CommandPaletteEntry("Updates", "Check GitHub releases & changelog", "System", AppIcons.Lucide.Download) { navController.navigate(DeviceInfoRoutes.UPDATES) },
                    CommandPaletteEntry("Settings", "Theme, copy mode, notifications & updates", "System", AppIcons.Lucide.Settings, onOpenSettings),
                    CommandPaletteEntry("About Bonnet", "Version, credits & links", "System", AppIcons.Lucide.Info) { navController.navigate(DeviceInfoRoutes.ABOUT) }
                )
            }
            BeszelCommandPalette(
                entries = paletteEntries,
                onDismiss = { showCommandPalette = false }
            )
        }
  }
}



@Immutable
private sealed interface ScopedUiState<out T> {
    data object Loading : ScopedUiState<Nothing>
    data class Error(val message: String) : ScopedUiState<Nothing>
    data class Ready<T>(val data: T) : ScopedUiState<T>
}

@Composable
private fun <T> collectScopedDiagnostics(
    viewModel: DeviceInfoViewModel,
    selector: (DeviceDiagnosticsSnapshot) -> T
): androidx.compose.runtime.State<ScopedUiState<T>> {
    fun mapState(uiState: DiagnosticsUiState): ScopedUiState<T> = when (uiState) {
        DiagnosticsUiState.Loading -> ScopedUiState.Loading
        is DiagnosticsUiState.Error -> ScopedUiState.Error(uiState.message)
        is DiagnosticsUiState.Ready -> ScopedUiState.Ready(selector(uiState.snapshot))
    }

    val initial = remember(viewModel) { mapState(viewModel.uiState.value) }
    val flow = remember(viewModel) {
        viewModel.uiState
            .map { mapState(it) }
            .distinctUntilChanged()
    }
    return flow.collectAsStateWithLifecycle(initialValue = initial)
}

@Composable
private fun DiagnosticsStateHost(
    state: DiagnosticsUiState,
    onRetry: () -> Unit,
    content: @Composable (DeviceDiagnosticsSnapshot) -> Unit
) {
    when (state) {
        DiagnosticsUiState.Loading -> DiagnosticsLoadingBox()
        is DiagnosticsUiState.Error -> DiagnosticsErrorBox(message = state.message, onRetry = onRetry)
        is DiagnosticsUiState.Ready -> content(state.snapshot)
    }
}

@Composable
private fun <T> ScopedStateHost(
    state: ScopedUiState<T>,
    onRetry: () -> Unit,
    content: @Composable (T) -> Unit
) {
    when (state) {
        ScopedUiState.Loading -> DiagnosticsLoadingBox()
        is ScopedUiState.Error -> DiagnosticsErrorBox(message = state.message, onRetry = onRetry)
        is ScopedUiState.Ready -> content(state.data)
    }
}

@Composable
private fun DiagnosticsLoadingBox() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CircularProgressIndicator()
            Text(
                text = "Reading device hardware & system telemetry...",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun DiagnosticsErrorBox(
    message: String,
    onRetry: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center
            )
            Button(onClick = onRetry) {
                Text("Retry")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DeviceInfoPrimaryTopBar(
    title: String,
    isRefreshing: Boolean,
    hasUpdateBadge: Boolean,
    onRefresh: () -> Unit,
    onOpenSettings: () -> Unit,
    isCustomizeMode: Boolean = false,
    onToggleCustomize: () -> Unit = {}
) {
    val reducedMotion = rememberReducedMotionEnabled()

    Column {
        TopAppBar(
            title = {
                Crossfade(
                    targetState = title,
                    animationSpec = tween(if (reducedMotion) 60 else DeviceInfoMotion.DURATION_FAST_MS),
                    label = "topbar_title"
                ) { currentTitle ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = currentTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            },
            actions = {
                if (isCustomizeMode) {
                    FilledTonalIconButton(
                        onClick = onToggleCustomize,
                        shape = RoundedCornerShape(8.dp),
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.testTag("topbar_customize_toggle")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = stringResource(R.string.action_customize_done)
                        )
                    }
                } else {
                    IconButton(
                        onClick = onToggleCustomize,
                        modifier = Modifier.testTag("topbar_customize_toggle")
                    ) {
                        Icon(
                            imageVector = AppIcons.Outlined.Tune,
                            contentDescription = stringResource(R.string.action_customize)
                        )
                    }
                }
                ExpressiveMorphRefreshButton(
                    isRefreshing = isRefreshing,
                    onRefresh = onRefresh,
                    contentDescription = stringResource(R.string.action_refresh),
                    modifier = Modifier.testTag("topbar_refresh_button")
                )
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("topbar_settings_button")
                ) {
                    BadgedBox(
                        badge = {
                            if (hasUpdateBadge) {
                                Badge()
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = stringResource(R.string.action_settings)
                        )
                    }
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
            )
        )
        HorizontalDivider(
            thickness = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.72f)
        )
    }
}

@Composable
private fun EditModeBanner(
    onReset: () -> Unit,
    onDone: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(8.dp),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.78f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .testTag("edit_mode_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = AppIcons.Outlined.Tune,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.edit_mode_hint),
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(
                    onClick = onReset,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("edit_mode_reset_button")
                ) {
                    Icon(
                        imageVector = AppIcons.Outlined.RestartAlt,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.action_reset_layout),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                TextButton(
                    onClick = onDone,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("edit_mode_done_button")
                ) {
                    Text(
                        text = "Done",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}



