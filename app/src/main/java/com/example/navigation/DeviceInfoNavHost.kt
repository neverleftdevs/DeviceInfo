package com.example.navigation

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.DeveloperBoard
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.DeveloperBoard
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.data.shizuku.ShizukuMonitor
import com.example.model.BatteryInfo
import com.example.model.ConnectivityInfo
import com.example.model.DeviceDiagnosticsSnapshot
import com.example.model.DiagnosticsUiState
import com.example.model.StorageInfo
import com.example.report.DeviceReportNaming
import com.example.report.PdfExportUiState
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.AccessScreen
import com.example.ui.screens.BatteryStorageScreen
import com.example.ui.screens.HardwareScreen
import com.example.ui.screens.OverviewScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SystemScreen
import com.example.ui.screens.UpdateScreen
import com.example.ui.theme.DeviceInfoMotion
import com.example.ui.theme.LocalIsAmoledTheme
import com.example.ui.theme.rememberReducedMotionEnabled
import com.example.util.ClipboardUtils
import com.example.util.SettingsNavigator
import com.example.viewmodel.DeviceInfoViewModel
import com.example.viewmodel.SettingsViewModel
import com.example.viewmodel.UpdateViewModel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

object DeviceInfoRoutes {
    const val OVERVIEW = "overview"
    const val HARDWARE = "hardware"
    const val SYSTEM = "system"
    const val ACCESS = "access"
    const val BATTERY_STORAGE = "battery_storage"

    const val SETTINGS = "settings"
    const val UPDATES = "updates"
    const val ABOUT = "about"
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
        title = "DeviceInfo",
        navLabel = "Overview",
        selectedIcon = Icons.Filled.Dashboard,
        unselectedIcon = Icons.Outlined.Dashboard
    ),
    MainNavDestination(
        route = DeviceInfoRoutes.HARDWARE,
        title = "Hardware",
        navLabel = "Hardware",
        selectedIcon = Icons.Filled.DeveloperBoard,
        unselectedIcon = Icons.Outlined.DeveloperBoard
    ),
    MainNavDestination(
        route = DeviceInfoRoutes.SYSTEM,
        title = "System",
        navLabel = "System",
        selectedIcon = Icons.Filled.PhoneAndroid,
        unselectedIcon = Icons.Outlined.PhoneAndroid
    ),
    MainNavDestination(
        route = DeviceInfoRoutes.ACCESS,
        title = "Access",
        navLabel = "Access",
        selectedIcon = Icons.Filled.AdminPanelSettings,
        unselectedIcon = Icons.Outlined.AdminPanelSettings
    ),
    MainNavDestination(
        route = DeviceInfoRoutes.BATTERY_STORAGE,
        title = "Battery & Storage",
        navLabel = "Battery &\nStorage",
        selectedIcon = Icons.Filled.BatteryChargingFull,
        unselectedIcon = Icons.Outlined.BatteryChargingFull
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeviceInfoApp(
    widthSizeClass: WindowWidthSizeClass,
    deviceInfoViewModel: DeviceInfoViewModel,
    settingsViewModel: SettingsViewModel,
    updateViewModel: UpdateViewModel
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: DeviceInfoRoutes.OVERVIEW

    val isRefreshing by deviceInfoViewModel.isRefreshing.collectAsStateWithLifecycle()
    val autoCheckUpdates by remember(settingsViewModel) {
        settingsViewModel.settings.map { it.autoCheckUpdates }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = false)
    val hasUpdateBadge by updateViewModel.hasUpdateBadge.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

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

    val onExportReportPdf: () -> Unit = remember(
        deviceInfoViewModel,
        createPdfLauncher,
        snackbarHostState,
        context
    ) {
        {
            if (deviceInfoViewModel.pdfExportState.value == PdfExportUiState.Idle) {
                scope.launch {
                    val prepResult = deviceInfoViewModel.preparePdfExport()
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

    // Track foreground state for periodic polling and re-check Shizuku on resume.
    DisposableEffect(lifecycleOwner, deviceInfoViewModel) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> deviceInfoViewModel.setForegroundActive(true)
                Lifecycle.Event.ON_STOP -> deviceInfoViewModel.setForegroundActive(false)
                Lifecycle.Event.ON_RESUME -> deviceInfoViewModel.onAppResumed()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Non-intrusive startup update check if enabled in Settings
    LaunchedEffect(autoCheckUpdates) {
        updateViewModel.checkOnStartupIfEnabled(autoCheckUpdates)
    }

    val onCopy: (String, String) -> Unit = remember(context, snackbarHostState) {
        { label, value ->
            ClipboardUtils.copyText(context, label, value)
            scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar("Copied $label")
            }
        }
    }

    val reducedMotion = rememberReducedMotionEnabled()
    val mainTabOrder = remember {
        mainDestinations.mapIndexed { index, destination -> destination.route to index }.toMap()
    }

    val activeMainDestination = mainDestinations.firstOrNull { it.route == currentRoute }
    val showPrimaryChrome = activeMainDestination != null
    val useNavigationRail = widthSizeClass != WindowWidthSizeClass.Compact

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
        { navController.navigate(DeviceInfoRoutes.SETTINGS) }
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

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            if (activeMainDestination != null) {
                DeviceInfoPrimaryTopBar(
                    title = activeMainDestination.title,
                    isRefreshing = isRefreshing,
                    hasUpdateBadge = hasUpdateBadge,
                    onRefresh = onRefresh,
                    onOpenSettings = onOpenSettings
                )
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
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                    mainDestinations.forEach { dest ->
                        val selected = currentRoute == dest.route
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
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        lineHeight = 11.5.sp
                                    ),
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
    ) { innerPadding ->
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (showPrimaryChrome && useNavigationRail) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxHeight()
                ) {
                    Spacer(modifier = Modifier.height(12.dp))
                    mainDestinations.forEach { dest ->
                        val selected = currentRoute == dest.route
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

            Box(
                modifier = Modifier.fillMaxSize(),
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
                        .fillMaxSize()
                        .widthIn(max = 860.dp)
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
                                onExportReportPdf = onExportReportPdf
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
                                onCopy = onCopy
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
                                                snackbarHostState.showSnackbar("If no prompt appears, authorize DeviceInfo in the Shizuku app.")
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
                                        context.startActivity(launchIntent)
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
                                onCopy = onCopy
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
                                onCopy = onCopy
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
                            onLinkOpenFailed = onLinkOpenFailed
                        )
                    }

                    composable(DeviceInfoRoutes.UPDATES) {
                        val updateState by updateViewModel.uiState.collectAsStateWithLifecycle()
                        UpdateScreen(
                            uiState = updateState,
                            onCheckForUpdates = { updateViewModel.checkForUpdates(silent = false) },
                            onDownloadAndVerify = { updateViewModel.downloadAndVerify(it) },
                            onRefreshInstallPermission = { updateViewModel.refreshInstallPermission(context) },
                            onBack = onNavigateBack
                        )
                    }

                    composable(DeviceInfoRoutes.ABOUT) {
                        AboutScreen(
                            onCopy = onCopy,
                            onBack = onNavigateBack,
                            onLinkOpenFailed = onLinkOpenFailed
                        )
                    }
                }
            }
        }
    }
}

@Immutable
private data class BatteryStorageUiSlice(
    val battery: BatteryInfo,
    val storage: StorageInfo,
    val connectivity: ConnectivityInfo
)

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
    onOpenSettings: () -> Unit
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
            IconButton(
                onClick = onRefresh,
                enabled = !isRefreshing,
                modifier = Modifier.testTag("topbar_refresh_button")
            ) {
                if (isRefreshing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = stringResource(R.string.action_refresh)
                    )
                }
            }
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
