package com.example.navigation

import android.Manifest
import android.os.Build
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
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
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
import com.example.report.PdfExportUiState
import com.example.ui.components.DraggableHorizontalItemBox
import com.example.ui.components.DraggableVerticalItemBox
import com.example.ui.components.ExpressiveMorphRefreshButton
import com.example.ui.components.LocalCopyMode
import com.example.ui.components.ProvideEditModeWobble
import com.example.ui.components.ProvideHorizontalReorderState
import com.example.ui.components.ProvideVerticalReorderState
import com.example.ui.components.UpiSupportDialog
import com.example.ui.components.WhatsNewChangelogDialog
import com.example.ui.components.horizontalReorderContainer
import com.example.ui.components.verticalReorderContainer
import com.example.data.atlas.AtlasKeyStore
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.AccessScreen
import com.example.ui.screens.AppAnalyzerScreen
import com.example.ui.screens.AtlasConfigBottomSheet
import com.example.ui.screens.AtlasOrbBadge
import com.example.ui.screens.AtlasScreen
import com.example.ui.screens.BatteryStorageScreen
import com.example.ui.screens.GOOGLE_AI_STUDIO_KEY_URL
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
import com.example.util.ExternalLinkOpener
import com.example.util.InstalledAppVersionReader
import com.example.util.SettingsNavigator
import com.example.viewmodel.AppAnalyzerViewModel
import com.example.viewmodel.AtlasViewModel
import com.example.viewmodel.DeviceInfoViewModel
import com.example.viewmodel.SettingsViewModel
import com.example.viewmodel.SpeedTestViewModel
import com.example.viewmodel.UpdateViewModel
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import com.example.ui.theme.AppIcons

object DeviceInfoRoutes {
    const val OVERVIEW = "overview"
    const val HARDWARE = "hardware"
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
        navLabel = "Power & Net",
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
    openUpdatesRequestCount: Int = 0
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: DeviceInfoRoutes.OVERVIEW

    val isRefreshing by deviceInfoViewModel.isRefreshing.collectAsStateWithLifecycle()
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
    val shizukuConnected by remember(deviceInfoViewModel) {
        deviceInfoViewModel.uiState
            .map { state ->
                (state as? DiagnosticsUiState.Ready)?.snapshot?.access?.shizuku?.state ==
                    ShizukuConnectionState.CONNECTED
            }
            .distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = false)
    val hasUpdateBadge by updateViewModel.hasUpdateBadge.collectAsStateWithLifecycle()
    val updateUiState by updateViewModel.uiState.collectAsStateWithLifecycle()
    val hasLoadedSettings by settingsViewModel.hasLoadedSettings.collectAsStateWithLifecycle()
    val lastSeenVersion by remember(settingsViewModel) {
        settingsViewModel.settings
            .map { it.lastSeenVersionCode to it.lastSeenVersionName }
            .distinctUntilChanged()
    }.collectAsStateWithLifecycle(
        initialValue = settingsViewModel.settings.value.let {
            it.lastSeenVersionCode to it.lastSeenVersionName
        }
    )

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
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
    var showManualChangelogDialog by rememberSaveable { mutableStateOf(false) }
    var showManualSupportDialog by rememberSaveable { mutableStateOf(false) }
    var showPdfExportOptionsDialog by rememberSaveable { mutableStateOf(false) }
    var includeFullIpAddressInPdf by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(enableAutoReleasePopup, hasLoadedSettings, currentVersionCode, currentVersionName) {
        if (enableAutoReleasePopup && hasLoadedSettings && !hasEvaluatedReleasePopup) {
            hasEvaluatedReleasePopup = true
            val (lastSeenCode, prevName) = lastSeenVersion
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
            scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(context.getString(R.string.export_report_cancelled))
            }
        } else {
            scope.launch {
                val writeResult = deviceInfoViewModel.savePreparedPdfToUri(context, uri)
                snackbarHostState.currentSnackbarData?.dismiss()
                writeResult
                    .onSuccess { fileName ->
                        snackbarHostState.showSnackbar(
                            context.getString(R.string.export_report_success, fileName)
                        )
                    }
                    .onFailure { err ->
                        snackbarHostState.showSnackbar(
                            context.getString(
                                R.string.export_report_failed,
                                err.message ?: "Unable to write file"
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
                                snackbarHostState.currentSnackbarData?.dismiss()
                                snackbarHostState.showSnackbar(
                                    context.getString(
                                        R.string.export_report_failed,
                                        t.message ?: "No document picker available"
                                    )
                                )
                            }
                        }
                        .onFailure { err ->
                            snackbarHostState.currentSnackbarData?.dismiss()
                            snackbarHostState.showSnackbar(
                                context.getString(
                                    R.string.export_report_failed,
                                    err.message ?: "Unable to generate PDF"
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
                            context.getString(R.string.settings_update_notifications_perm_denied)
                        )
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
                        context.getString(R.string.settings_update_notifications_perm_denied)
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
    var showAtlasSheetFromSettings by rememberSaveable { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        CompositionLocalProvider(LocalCopyMode provides copyMode) {
            ProvideEditModeWobble(isEditMode = isEditMode) {
                Scaffold(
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
            if (activeMainDestination != null) {
                Column {
                    DeviceInfoPrimaryTopBar(
                        title = activeMainDestination.title,
                        isRefreshing = isRefreshing,
                        hasUpdateBadge = hasUpdateBadge,
                        onRefresh = onRefresh,
                        onOpenSettings = onOpenSettings,
                        isCustomizeMode = isEditMode,
                        onToggleCustomize = onToggleEditMode
                    )
                    AnimatedVisibility(
                        visible = isEditMode,
                        enter = expandVertically(),
                        exit = shrinkVertically()
                    ) {
                        EditModeBanner(
                            onReset = onResetLayout,
                            onDone = { isEditMode = false }
                        )
                    }
                }
            }
        },
        bottomBar = {
            if (showPrimaryChrome && !useNavigationRail) {
                Column {
                    if (LocalIsAmoledTheme.current) {
                        HorizontalDivider(
                            thickness = 0.5.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                        )
                    }
                    ProvideHorizontalReorderState { reorderState ->
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .horizontalReorderContainer(reorderState)
                                .testTag("main_bottom_navigation_bar")
                        ) {
                            orderedDestinations.forEachIndexed { index, dest ->
                                val selected = currentRoute == dest.route
                                key(dest.route) {
                                    DraggableHorizontalItemBox(
                                        itemKey = "nav_${dest.route}",
                                        index = index,
                                        itemCount = orderedDestinations.size,
                                        isEditMode = isEditMode,
                                        onEnterEditMode = onEnterEditMode,
                                        onMove = { from, to ->
                                            settingsViewModel.updateOverviewCustomization {
                                                it.moveBottomNav(from, to)
                                            }
                                        },
                                        spacingDp = 0.dp,
                                        wobbleDegrees = 1.4f,
                                        cornerRadius = 18.dp,
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(horizontal = 2.dp, vertical = 2.dp)
                                            .testTag("nav_drag_slot_${dest.route}")
                                    ) {
                                        Row(modifier = Modifier.fillMaxWidth()) {
                                            NavigationBarItem(
                                                selected = selected,
                                                onClick = { navigateToMainTab(dest.route) },
                                                icon = {
                                                    Icon(
                                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                        contentDescription = dest.title
                                                    )
                                                },
                                                label = {
                                                    Text(
                                                        text = dest.navLabel,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        textAlign = TextAlign.Center,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                },
                                                modifier = Modifier.testTag("nav_tab_${dest.route}")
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
    ) { innerPadding ->
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (showPrimaryChrome && useNavigationRail) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    windowInsets = WindowInsets.navigationBars.only(
                        WindowInsetsSides.Start + WindowInsetsSides.Bottom
                    ),
                    modifier = Modifier
                        .fillMaxHeight()
                        .testTag("main_navigation_rail")
                ) {
                    Spacer(modifier = Modifier.height(12.dp))
                    ProvideVerticalReorderState { railReorderState ->
                        Column(
                            modifier = Modifier
                                .widthIn(min = 80.dp, max = 96.dp)
                                .verticalReorderContainer(railReorderState),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            orderedDestinations.forEachIndexed { index, dest ->
                                key(dest.route) {
                                    val selected = currentRoute == dest.route
                                    DraggableVerticalItemBox(
                                        itemKey = "rail_${dest.route}",
                                        index = index,
                                        itemCount = orderedDestinations.size,
                                        isEditMode = isEditMode,
                                        onEnterEditMode = onEnterEditMode,
                                        onMove = { from, to ->
                                            settingsViewModel.updateOverviewCustomization {
                                                it.moveBottomNav(from, to)
                                            }
                                        },
                                        spacingDp = 4.dp,
                                        wobbleDegrees = 1.2f,
                                        cornerRadius = 18.dp,
                                        modifier = Modifier.testTag("rail_drag_slot_${dest.route}")
                                    ) {
                                        NavigationRailItem(
                                            selected = selected,
                                            onClick = { navigateToMainTab(dest.route) },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                    contentDescription = dest.title
                                                )
                                            },
                                            label = {
                                                Text(
                                                    text = dest.navLabel.replace("\n", " "),
                                                    maxLines = 2,
                                                    textAlign = TextAlign.Center
                                                )
                                            },
                                            modifier = Modifier.testTag("rail_tab_${dest.route}")
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                if (LocalIsAmoledTheme.current) {
                    VerticalDivider(
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .then(
                        if (showPrimaryChrome && useNavigationRail) {
                            Modifier.windowInsetsPadding(
                                WindowInsets.navigationBars.only(
                                    WindowInsetsSides.Bottom + WindowInsetsSides.End
                                )
                            )
                        } else {
                            Modifier
                        }
                    )
                    .testTag("main_content_pane"),
                contentAlignment = Alignment.TopCenter
            ) {
                NavHost(
                    navController = navController,
                    startDestination = DeviceInfoRoutes.OVERVIEW,
                    enterTransition = {
                        val dir = DeviceInfoMotion.tabNavigationDirection(
                            fromRoute = initialState.destination.route,
                            toRoute = targetState.destination.route,
                            tabOrder = mainTabOrder
                        )
                        if (dir != null) {
                            DeviceInfoMotion.topLevelTabEnter(dir, reducedMotion)
                        } else {
                            DeviceInfoMotion.hierarchicalEnter(reducedMotion)
                        }
                    },
                    exitTransition = {
                        val dir = DeviceInfoMotion.tabNavigationDirection(
                            fromRoute = initialState.destination.route,
                            toRoute = targetState.destination.route,
                            tabOrder = mainTabOrder
                        )
                        if (dir != null) {
                            DeviceInfoMotion.topLevelTabExit(dir, reducedMotion)
                        } else {
                            DeviceInfoMotion.hierarchicalExit(reducedMotion)
                        }
                    },
                    popEnterTransition = {
                        val dir = DeviceInfoMotion.tabNavigationDirection(
                            fromRoute = initialState.destination.route,
                            toRoute = targetState.destination.route,
                            tabOrder = mainTabOrder
                        )
                        if (dir != null) {
                            DeviceInfoMotion.topLevelTabEnter(dir, reducedMotion)
                        } else {
                            DeviceInfoMotion.hierarchicalPopEnter(reducedMotion)
                        }
                    },
                    popExitTransition = {
                        val dir = DeviceInfoMotion.tabNavigationDirection(
                            fromRoute = initialState.destination.route,
                            toRoute = targetState.destination.route,
                            tabOrder = mainTabOrder
                        )
                        if (dir != null) {
                            DeviceInfoMotion.topLevelTabExit(dir, reducedMotion)
                        } else {
                            DeviceInfoMotion.hierarchicalPopExit(reducedMotion)
                        }
                    },
                    modifier = Modifier
                        .widthIn(max = 860.dp)
                        .fillMaxSize()
                        .clipToBounds()
                ) {
                    composable(DeviceInfoRoutes.OVERVIEW) {
                        val diagnosticsState by deviceInfoViewModel.uiState.collectAsStateWithLifecycle()
                        val pdfExportState by deviceInfoViewModel.pdfExportState.collectAsStateWithLifecycle()
                        DiagnosticsStateHost(
                            state = diagnosticsState,
                            onRetry = onRetryDiagnostics
                        ) { snapshot ->
                            OverviewScreen(
                                snapshot = snapshot,
                                onCopy = onCopy,
                                onNavigateToAccess = onNavigateToAccess,
                                onNavigateToHardware = onNavigateToHardware,
                                onNavigateToBatteryStorage = onNavigateToBatteryStorage,
                                isExportingReport = pdfExportState != PdfExportUiState.Idle,
                                onExportReportPdf = onExportReportPdf,
                                onNavigateToApps = onOpenAppsAnalyzer,
                                onNavigateToSpeedTest = onOpenSpeedTest,
                                onNavigateToAtlas = onOpenAtlas,
                                atlasConfigured = atlasConfig.hasApiKey,
                                customization = normalizedCustomization,
                                isEditMode = isEditMode,
                                onEnterEditMode = onEnterEditMode,
                                onUpdateCustomization = { settingsViewModel.setOverviewCustomization(it) }
                            )
                        }
                    }

                    composable(DeviceInfoRoutes.HARDWARE) {
                        val hardwareState by collectScopedDiagnostics(deviceInfoViewModel) { it.hardware }
                        ScopedStateHost(
                            state = hardwareState,
                            onRetry = onRetryDiagnostics
                        ) { hardware ->
                            HardwareScreen(
                                hardware = hardware,
                                onCopy = onCopy,
                                isEditMode = isEditMode,
                                onEnterEditMode = onEnterEditMode,
                                hardwareTabOrder = normalizedCustomization.hardwareTabOrder,
                                onReorderHardwareTab = { from, to ->
                                    settingsViewModel.updateOverviewCustomization {
                                        it.moveHardwareTab(from, to)
                                    }
                                }
                            )
                        }
                    }

                    composable(DeviceInfoRoutes.SYSTEM) {
                        val systemState by collectScopedDiagnostics(deviceInfoViewModel) { it.system }
                        ScopedStateHost(
                            state = systemState,
                            onRetry = onRetryDiagnostics
                        ) { system ->
                            SystemScreen(
                                system = system,
                                onCopy = onCopy,
                                onOpenAppsAnalyzer = onOpenAppsAnalyzer,
                                isEditMode = isEditMode,
                                onEnterEditMode = onEnterEditMode,
                                systemCategoryOrder = normalizedCustomization.systemCategoryOrder,
                                onReorderSystemCategory = { from, to ->
                                    settingsViewModel.updateOverviewCustomization {
                                        it.moveSystemCategory(from, to)
                                    }
                                }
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
                            onToggleAutoInstallShizuku = { settingsViewModel.setAutoInstallUpdatesWithShizuku(it) },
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
                        if (showAtlasSheetFromSettings) {
                            val isValidating by resolvedAtlasViewModel.isValidatingKey.collectAsStateWithLifecycle()
                            val feedback by resolvedAtlasViewModel.validationFeedback.collectAsStateWithLifecycle()
                            val succeeded by resolvedAtlasViewModel.validationSucceeded.collectAsStateWithLifecycle()
                            AtlasConfigBottomSheet(
                                config = atlasConfig,
                                isValidating = isValidating,
                                validationFeedback = feedback,
                                validationSucceeded = succeeded,
                                onSaveKey = { resolvedAtlasViewModel.saveApiKey(it, verifyImmediately = true) },
                                onTestSavedKey = { resolvedAtlasViewModel.testSavedKey() },
                                onClearKey = { resolvedAtlasViewModel.clearApiKey() },
                                onSelectModel = { resolvedAtlasViewModel.selectModel(it) },
                                onToggleDeviceContext = { resolvedAtlasViewModel.setIncludeDeviceContext(it) },
                                onToggleAccessStatus = { resolvedAtlasViewModel.setIncludeAccessStatus(it) },
                                onOpenAiStudio = {
                                    val result = ExternalLinkOpener.openUrl(context, GOOGLE_AI_STUDIO_KEY_URL)
                                    if (!result.launched) {
                                        onLinkOpenFailed(result.feedbackMessage ?: "Unable to open Google AI Studio.")
                                    }
                                },
                                onDismiss = {
                                    resolvedAtlasViewModel.clearValidationFeedback()
                                    showAtlasSheetFromSettings = false
                                }
                            )
                        }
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
                                    replayPermissionFeedback = context.getString(R.string.update_install_permission_needed)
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

    DraggableAtlasFab(
        onClick = onOpenAtlas,
        isVisible = showPrimaryChrome && !isEditMode
    )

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
                        snackbarHostState.showSnackbar(context.getString(R.string.support_copied_upi))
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
                    snackbarHostState.showSnackbar(context.getString(R.string.support_copied_upi))
                }
            },
            onFeedback = onLinkOpenFailed
        )
    }

    if (showPdfExportOptionsDialog) {
        AlertDialog(
            onDismissRequest = { showPdfExportOptionsDialog = false },
            title = { Text(stringResource(R.string.export_report_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "IP addresses are masked by default (e.g., 192.168.*.*) so you can share your report safely.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pdf_include_full_ip_row"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = includeFullIpAddressInPdf,
                            onCheckedChange = { includeFullIpAddressInPdf = it },
                            modifier = Modifier.testTag("pdf_include_full_ip_checkbox")
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Include full IP address",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val includeFullIp = includeFullIpAddressInPdf
                        showPdfExportOptionsDialog = false
                        launchPdfExport(includeFullIp)
                    },
                    modifier = Modifier.testTag("pdf_export_confirm_button")
                ) {
                    Text("Export PDF")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPdfExportOptionsDialog = false }) {
                    Text("Cancel")
                }
            }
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

    TopAppBar(
        title = {
            Crossfade(
                targetState = title,
                animationSpec = tween(if (reducedMotion) 60 else DeviceInfoMotion.DURATION_FAST_MS),
                label = "topbar_title"
            ) { currentTitle ->
                Text(
                    text = currentTitle,
                    style = MaterialTheme.typography.headlineSmall
                )
            }
        },
        actions = {
            if (isCustomizeMode) {
                FilledTonalIconButton(
                    onClick = onToggleCustomize,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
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
            containerColor = MaterialTheme.colorScheme.surface
        )
    )
}

@Composable
private fun EditModeBanner(
    onReset: () -> Unit,
    onDone: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        shape = RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp),
        modifier = Modifier
            .fillMaxWidth()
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

@Composable
private fun DraggableAtlasFab(
    onClick: () -> Unit,
    isVisible: Boolean
) {
    if (!isVisible) return

    val density = LocalDensity.current
    val configuration = LocalConfiguration.current

    var offsetX by rememberSaveable { mutableStateOf((-1f).dp) }
    var offsetY by rememberSaveable { mutableStateOf((-1f).dp) }

    val defaultOffsetX = (configuration.screenWidthDp - 76).dp
    val defaultOffsetY = (configuration.screenHeightDp - 220).dp

    val currentX = if (offsetX < 0.dp) defaultOffsetX else offsetX
    val currentY = if (offsetY < 0.dp) defaultOffsetY else offsetY

    val atlasCd = stringResource(R.string.screen_atlas_ai)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {}
    ) {
        Box(
            modifier = Modifier
                .offset(x = currentX, y = currentY)
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDrag = { change, dragAmount ->
                            change.consume()
                            val baseX = if (offsetX < 0.dp) defaultOffsetX else offsetX
                            val baseY = if (offsetY < 0.dp) defaultOffsetY else offsetY
                            with(density) {
                                offsetX = baseX + dragAmount.x.toDp()
                                offsetY = baseY + dragAmount.y.toDp()
                            }
                        }
                    )
                }
        ) {
            FloatingActionButton(
                onClick = onClick,
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.primary,
                elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 6.dp),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier
                    .size(56.dp)
                    .testTag("atlas_fab_button")
            ) {
                AtlasOrbBadge(
                    size = 36.dp,
                    animated = false,
                    modifier = Modifier.semantics { contentDescription = atlasCd }
                )
            }
        }
    }
}
