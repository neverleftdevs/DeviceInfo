package com.example.navigation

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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.model.DiagnosticsUiState
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.AccessScreen
import com.example.ui.screens.BatteryStorageScreen
import com.example.ui.screens.HardwareScreen
import com.example.ui.screens.IntegrityScreen
import com.example.ui.screens.OverviewScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SystemScreen
import com.example.ui.screens.UpdateScreen
import com.example.util.ClipboardUtils
import com.example.viewmodel.DeviceInfoViewModel
import com.example.viewmodel.IntegrityViewModel
import com.example.viewmodel.SettingsViewModel
import com.example.viewmodel.UpdateViewModel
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

    val diagnosticsState by deviceInfoViewModel.uiState.collectAsStateWithLifecycle()
    val isRefreshing by deviceInfoViewModel.isRefreshing.collectAsStateWithLifecycle()
    val isVerifyingRoot by deviceInfoViewModel.isVerifyingRoot.collectAsStateWithLifecycle()
    val integrityState by integrityViewModel.uiState.collectAsStateWithLifecycle()
    val settings by settingsViewModel.settings.collectAsStateWithLifecycle()
    val updateState by updateViewModel.uiState.collectAsStateWithLifecycle()
    val hasUpdateBadge by updateViewModel.hasUpdateBadge.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    // Non-intrusive startup update check if enabled in Settings
    LaunchedEffect(settings.autoCheckUpdates) {
        updateViewModel.checkOnStartupIfEnabled(settings.autoCheckUpdates)
    }

    val onCopy: (String, String) -> Unit = remember(context) {
        { label, value ->
            ClipboardUtils.copyText(context, label, value)
            scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar("Copied $label")
            }
        }
    }

    val activeMainDestination = mainDestinations.firstOrNull { it.route == currentRoute }
    val showPrimaryChrome = activeMainDestination != null
    val useNavigationRail = widthSizeClass != WindowWidthSizeClass.Compact

    fun navigateToMainTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            if (showPrimaryChrome && activeMainDestination != null) {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = activeMainDestination.title,
                                style = MaterialTheme.typography.headlineSmall
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { deviceInfoViewModel.refresh(forceRefreshStatic = false) },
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
                            onClick = { navController.navigate(DeviceInfoRoutes.INTEGRITY) },
                            modifier = Modifier.testTag("topbar_integrity_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.VerifiedUser,
                                contentDescription = stringResource(R.string.action_integrity)
                            )
                        }
                        IconButton(
                            onClick = { navController.navigate(DeviceInfoRoutes.SETTINGS) },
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
        },
        bottomBar = {
            if (showPrimaryChrome && !useNavigationRail) {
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
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 860.dp)
                ) {
                    composable(DeviceInfoRoutes.OVERVIEW) {
                        DiagnosticsStateHost(
                            state = diagnosticsState,
                            onRetry = { deviceInfoViewModel.refresh(forceRefreshStatic = true) }
                        ) { snapshot ->
                            OverviewScreen(
                                snapshot = snapshot,
                                onCopy = onCopy,
                                onNavigateToAccess = { navigateToMainTab(DeviceInfoRoutes.ACCESS) },
                                onNavigateToIntegrity = { navController.navigate(DeviceInfoRoutes.INTEGRITY) },
                                onNavigateToHardware = { navigateToMainTab(DeviceInfoRoutes.HARDWARE) },
                                onNavigateToBatteryStorage = { navigateToMainTab(DeviceInfoRoutes.BATTERY_STORAGE) }
                            )
                        }
                    }

                    composable(DeviceInfoRoutes.HARDWARE) {
                        DiagnosticsStateHost(
                            state = diagnosticsState,
                            onRetry = { deviceInfoViewModel.refresh(forceRefreshStatic = true) }
                        ) { snapshot ->
                            HardwareScreen(
                                hardware = snapshot.hardware,
                                onCopy = onCopy
                            )
                        }
                    }

                    composable(DeviceInfoRoutes.SYSTEM) {
                        DiagnosticsStateHost(
                            state = diagnosticsState,
                            onRetry = { deviceInfoViewModel.refresh(forceRefreshStatic = true) }
                        ) { snapshot ->
                            SystemScreen(
                                system = snapshot.system,
                                onCopy = onCopy,
                                onNavigateToIntegrity = { navController.navigate(DeviceInfoRoutes.INTEGRITY) }
                            )
                        }
                    }

                    composable(DeviceInfoRoutes.ACCESS) {
                        DiagnosticsStateHost(
                            state = diagnosticsState,
                            onRetry = { deviceInfoViewModel.refresh(forceRefreshStatic = true) }
                        ) { snapshot ->
                            AccessScreen(
                                access = snapshot.access,
                                isVerifyingRoot = isVerifyingRoot,
                                onVerifyRootAccess = { deviceInfoViewModel.verifyRootAccessExplicitly() },
                                onRequestShizukuPermission = {
                                    val dispatched = deviceInfoViewModel.requestShizukuPermission()
                                    if (!dispatched) {
                                        scope.launch {
                                            snackbarHostState.showSnackbar("Shizuku binder is not ready to request permission.")
                                        }
                                    }
                                },
                                onCopy = onCopy
                            )
                        }
                    }

                    composable(DeviceInfoRoutes.BATTERY_STORAGE) {
                        DiagnosticsStateHost(
                            state = diagnosticsState,
                            onRetry = { deviceInfoViewModel.refresh(forceRefreshStatic = true) }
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
                        IntegrityScreen(
                            uiState = integrityState,
                            onRefresh = { integrityViewModel.runCheck() },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(DeviceInfoRoutes.SETTINGS) {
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
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(DeviceInfoRoutes.UPDATES) {
                        UpdateScreen(
                            uiState = updateState,
                            onCheckForUpdates = { updateViewModel.checkForUpdates(silent = false) },
                            onDownloadAndVerify = { updateViewModel.downloadAndVerify(it) },
                            onRefreshInstallPermission = { updateViewModel.refreshInstallPermission(context) },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(DeviceInfoRoutes.ABOUT) {
                        AboutScreen(
                            onCopy = onCopy,
                            onBack = { navController.popBackStack() }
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
    when (state) {
        is DiagnosticsUiState.Loading -> {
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
        is DiagnosticsUiState.Error -> {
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
                        text = state.message,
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
        is DiagnosticsUiState.Ready -> content(state.snapshot)
    }
}
