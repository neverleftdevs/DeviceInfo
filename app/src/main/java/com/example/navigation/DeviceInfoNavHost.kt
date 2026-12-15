package com.example.navigation

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.material.icons.outlined.VerifiedUser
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
import com.example.model.DiagnosticsUiState
import com.example.report.DeviceReportNaming
import com.example.report.PdfExportUiState
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.AccessScreen
import com.example.ui.screens.BatteryStorageScreen
import com.example.ui.screens.HardwareScreen
import com.example.ui.screens.IntegrityScreen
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
import com.example.viewmodel.IntegrityViewModel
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

    const val INTEGRITY = "integrity"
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
    integrityViewModel: IntegrityViewModel,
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
        integrityViewModel,
        createPdfLauncher,
        snackbarHostState,
        context
    ) {
        {
            if (deviceInfoViewModel.pdfExportState.value == PdfExportUiState.Idle) {
                scope.launch {
                    val readyIntegrity = integrityViewModel.awaitReportForExport()
                    val prepResult = deviceInfoViewModel.preparePdfExport(readyIntegrity)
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
    val onOpenIntegrity: () -> Unit = remember(navController) {
        { navController.navigate(DeviceInfoRoutes.INTEGRITY) }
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
                    showIntegrityAction = activeMainDestination.route != DeviceInfoRoutes.OVERVIEW,
                    isRefreshing = isRefreshing,
                    hasUpdateBadge = hasUpdateBadge,
                    onRefresh = onRefresh,
                    onOpenIntegrity = onOpenIntegrity,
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
                                AnimatedContent(
                                    targetState = selected,
                                    transitionSpec = { DeviceInfoMotion.iconSwapTransform(reducedMotion) },
                                    label = "nav_bar_icon_${dest.route}"
                                ) { isSelected ->
                                    Icon(
                                        imageVector = if (isSelected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.title
                                    )
                                }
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
                                AnimatedContent(
                                    targetState = selected,
                                    transitionSpec = { DeviceInfoMotion.iconSwapTransform(reducedMotion) },
                                    label = "nav_rail_icon_${dest.route}"
                                ) { isSelected ->
                                    Icon(
                                        imageVector = if (isSelected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.title
                                    )
                                }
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
                                onNavigateToIntegrity = onOpenIntegrity,
                                onNavigateToHardware = onNavigateToHardware,
                                onNavigateToBatteryStorage = onNavigateToBatteryStorage,
                                isExportingReport = pdfExportState != PdfExportUiState.Idle,
                                onExportReportPdf = onExportReportPdf
                            )
                        }
                    }

                    composable(DeviceInfoRoutes.HARDWARE) {
                        val diagnosticsState by deviceInfoViewModel.uiState.collectAsStateWithLifecycle()
                        DiagnosticsStateHost(
                            state = diagnosticsState,
                            onRetry = onRetryDiagnostics
                        ) { snapshot ->
                            HardwareScreen(
                                hardware = snapshot.hardware,
                                onCopy = onCopy
                            )
                        }
                    }

                    composable(DeviceInfoRoutes.SYSTEM) {
                        val diagnosticsState by deviceInfoViewModel.uiState.collectAsStateWithLifecycle()
                        DiagnosticsStateHost(
                            state = diagnosticsState,
                            onRetry = onRetryDiagnostics
                        ) { snapshot ->
                            SystemScreen(
                                system = snapshot.system,
                                onCopy = onCopy,
                                onNavigateToIntegrity = onOpenIntegrity
                            )
                        }
                    }

                    composable(DeviceInfoRoutes.ACCESS) {
                        val diagnosticsState by deviceInfoViewModel.uiState.collectAsStateWithLifecycle()
                        val isVerifyingRoot by deviceInfoViewModel.isVerifyingRoot.collectAsStateWithLifecycle()
                        DiagnosticsStateHost(
                            state = diagnosticsState,
                            onRetry = onRetryDiagnostics
                        ) { snapshot ->
                            AccessScreen(
                                access = snapshot.access,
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
                                        developerOptionsEnabled = snapshot.access.adb.developerOptionsEnabled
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
                        val diagnosticsState by deviceInfoViewModel.uiState.collectAsStateWithLifecycle()
                        DiagnosticsStateHost(
                            state = diagnosticsState,
                            onRetry = onRetryDiagnostics
                        ) { snapshot ->
                            BatteryStorageScreen(
                                battery = snapshot.battery,
                                storage = snapshot.storage,
                                connectivity = snapshot.connectivity,
                                onCopy = onCopy
                            )
                        }
                    }

                    composable(DeviceInfoRoutes.INTEGRITY) {
                        val integrityState by integrityViewModel.uiState.collectAsStateWithLifecycle()
                        LaunchedEffect(integrityViewModel) {
                            integrityViewModel.ensureLoaded()
                        }
                        IntegrityScreen(
                            uiState = integrityState,
                            onRefresh = { integrityViewModel.runCheck() },
                            onBack = onNavigateBack
                        )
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

@Composable
private fun DiagnosticsStateHost(
    state: DiagnosticsUiState,
    onRetry: () -> Unit,
    content: @Composable (com.example.model.DeviceDiagnosticsSnapshot) -> Unit
) {
    val reducedMotion = rememberReducedMotionEnabled()

    // Key transition only on state type so periodic snapshot updates in Ready do not flicker
    AnimatedContent(
        targetState = state::class,
        transitionSpec = { DeviceInfoMotion.stateCrossFade(reducedMotion) },
        label = "diagnostics_state_transition"
    ) { stateClass ->
        when (stateClass) {
            DiagnosticsUiState.Loading::class -> {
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
            DiagnosticsUiState.Error::class -> {
                val errorMessage = (state as? DiagnosticsUiState.Error)?.message
                    ?: "Unable to collect device diagnostics."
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
                            text = errorMessage,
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
            else -> {
                val readyState = state as? DiagnosticsUiState.Ready
                if (readyState != null) {
                    content(readyState.snapshot)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DeviceInfoPrimaryTopBar(
    title: String,
    showIntegrityAction: Boolean,
    isRefreshing: Boolean,
    hasUpdateBadge: Boolean,
    onRefresh: () -> Unit,
    onOpenIntegrity: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val reducedMotion = rememberReducedMotionEnabled()

    TopAppBar(
        title = {
            AnimatedContent(
                targetState = title,
                transitionSpec = {
                    if (reducedMotion) {
                        fadeIn(tween(DeviceInfoMotion.DURATION_FAST_MS))
                            .togetherWith(fadeOut(tween(DeviceInfoMotion.DURATION_FAST_MS)))
                    } else {
                        (fadeIn(tween(DeviceInfoMotion.DURATION_STANDARD_MS)) +
                            slideInVertically(
                                animationSpec = tween(
                                    DeviceInfoMotion.DURATION_STANDARD_MS,
                                    easing = DeviceInfoMotion.EmphasizedDecelerate
                                ),
                                initialOffsetY = { it / 5 }
                            ))
                            .togetherWith(
                                fadeOut(tween(DeviceInfoMotion.DURATION_FAST_MS)) +
                                    slideOutVertically(
                                        animationSpec = tween(DeviceInfoMotion.DURATION_FAST_MS),
                                        targetOffsetY = { -it / 5 }
                                    )
                            )
                            .using(SizeTransform(clip = false))
                    }
                },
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
                AnimatedContent(
                    targetState = isRefreshing,
                    transitionSpec = { DeviceInfoMotion.iconSwapTransform(reducedMotion) },
                    label = "topbar_refresh_icon"
                ) { refreshing ->
                    if (refreshing) {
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
            }
            AnimatedVisibility(
                visible = showIntegrityAction,
                enter = if (reducedMotion) {
                    fadeIn(tween(DeviceInfoMotion.DURATION_FAST_MS))
                } else {
                    fadeIn(tween(DeviceInfoMotion.DURATION_STANDARD_MS)) +
                        scaleIn(initialScale = 0.85f, animationSpec = tween(DeviceInfoMotion.DURATION_STANDARD_MS))
                },
                exit = if (reducedMotion) {
                    fadeOut(tween(DeviceInfoMotion.DURATION_FAST_MS))
                } else {
                    fadeOut(tween(DeviceInfoMotion.DURATION_FAST_MS)) +
                        scaleOut(targetScale = 0.85f, animationSpec = tween(DeviceInfoMotion.DURATION_FAST_MS))
                }
            ) {
                IconButton(
                    onClick = onOpenIntegrity,
                    modifier = Modifier.testTag("topbar_integrity_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.VerifiedUser,
                        contentDescription = stringResource(R.string.action_integrity)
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
