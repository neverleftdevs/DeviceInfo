package com.example

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.shizuku.ShizukuMonitor
import com.example.data.update.ApkInstaller
import com.example.data.update.UpdateCheckScheduler
import com.example.data.update.UpdateNotificationManager
import com.example.model.DiagnosticsUiState
import com.example.navigation.DeviceInfoApp
import com.example.ui.components.DeviceInfoSplitSplashOverlay
import com.example.ui.screens.WelcomePermissionsState
import com.example.ui.screens.WelcomeScreen
import com.example.ui.theme.DeviceInfoMotion
import com.example.ui.theme.DeviceInfoTheme
import com.example.util.InstalledAppVersionReader
import com.example.viewmodel.AppAnalyzerViewModel
import com.example.viewmodel.AtlasViewModel
import com.example.viewmodel.DeviceInfoViewModel
import com.example.viewmodel.SettingsViewModel
import com.example.viewmodel.SpeedTestViewModel
import com.example.viewmodel.UpdateViewModel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

class MainActivity : ComponentActivity() {

    private var openUpdatesRequestCount by mutableIntStateOf(0)
    private var openPowerRequestCount by mutableIntStateOf(0)

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleLaunchIntent(intent)

        val container = (application as DeviceInfoApplication).container
        val settingsViewModel = ViewModelProvider(
            this,
            SettingsViewModel.factory(container.settingsRepository)
        )[SettingsViewModel::class.java]
        val deviceInfoViewModel = ViewModelProvider(
            this,
            DeviceInfoViewModel.factory(container.deviceInfoRepository)
        )[DeviceInfoViewModel::class.java]
        val updateViewModel = ViewModelProvider(
            this,
            UpdateViewModel.factory(
                repository = container.updateRepository,
                shizukuBridge = container.shizukuPrivilegeBridge
            )
        )[UpdateViewModel::class.java]
        val appAnalyzerViewModel = ViewModelProvider(
            this,
            AppAnalyzerViewModel.factory(container.appAnalyzerRepository)
        )[AppAnalyzerViewModel::class.java]
        val speedTestViewModel = ViewModelProvider(
            this,
            SpeedTestViewModel.factory(container.internetSpeedTester)
        )[SpeedTestViewModel::class.java]
        val atlasViewModel = ViewModelProvider(
            this,
            AtlasViewModel.factory(
                keyStore = container.atlasKeyStore,
                apiClient = container.geminiApiClient
            )
        )[AtlasViewModel::class.java]

        val isColdLaunch = savedInstanceState == null
        splashScreen.setKeepOnScreenCondition {
            isColdLaunch && (
                !settingsViewModel.hasLoadedSettings.value ||
                    deviceInfoViewModel.uiState.value is DiagnosticsUiState.Loading
                )
        }
        splashScreen.setOnExitAnimationListener { splashScreenProvider ->
            splashScreenProvider.remove()
        }

        val initialThemeConfig = settingsViewModel.settings.value.let { it.themeMode to it.dynamicColor }

        setContent {
            val windowSizeClass = calculateWindowSizeClass(this)
            val themeConfig by remember(settingsViewModel) {
                settingsViewModel.settings
                    .map { it.themeMode to it.dynamicColor }
                    .distinctUntilChanged()
            }.collectAsStateWithLifecycle(
                initialValue = initialThemeConfig
            )
            val settingsSnapshot by settingsViewModel.settings.collectAsStateWithLifecycle()
            val hasLoadedSettings by settingsViewModel.hasLoadedSettings.collectAsStateWithLifecycle()
            val isInitialDiagnosticsReady by deviceInfoViewModel.isInitialLoadComplete.collectAsStateWithLifecycle()
            val installedVersion = remember(this) { InstalledAppVersionReader.read(this) }
            val currentVersionCode = remember(installedVersion) {
                installedVersion.versionCode.takeIf { it > 0L } ?: BuildConfig.VERSION_CODE.toLong()
            }
            val currentVersionName = remember(installedVersion) {
                installedVersion.versionName.takeIf { it != "Unknown" && it.isNotBlank() } ?: BuildConfig.VERSION_NAME
            }

            val diagnosticsUiState by deviceInfoViewModel.uiState.collectAsStateWithLifecycle()
            val isVerifyingRoot by deviceInfoViewModel.isVerifyingRoot.collectAsStateWithLifecycle()
            val lifecycleOwner = LocalLifecycleOwner.current

            var hasNotificationPermission by remember {
                mutableStateOf(UpdateNotificationManager.hasNotificationPermission(this))
            }
            var canInstallPackages by remember {
                mutableStateOf(ApkInstaller.canRequestPackageInstalls(this))
            }
            var welcomeFeedbackMessage by rememberSaveable { mutableStateOf<String?>(null) }

            val welcomeNotificationLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { granted ->
                val allowed = granted || UpdateNotificationManager.hasNotificationPermission(this)
                hasNotificationPermission = allowed
                settingsViewModel.setUpdateNotificationsEnabled(allowed)
                UpdateCheckScheduler.syncSchedule(this, allowed)
                if (!allowed) {
                    welcomeFeedbackMessage = getString(R.string.settings_update_notifications_perm_denied)
                }
            }

            var showSplashOverlay by rememberSaveable { mutableStateOf(isColdLaunch) }
            val isAppReady = hasLoadedSettings && isInitialDiagnosticsReady
            val showWelcomeScreen = hasLoadedSettings && !settingsSnapshot.hasCompletedWelcome

            DisposableEffect(lifecycleOwner, showWelcomeScreen) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME && showWelcomeScreen) {
                        hasNotificationPermission = UpdateNotificationManager.hasNotificationPermission(this@MainActivity)
                        canInstallPackages = ApkInstaller.canRequestPackageInstalls(this@MainActivity)
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            val accessSnapshot = (diagnosticsUiState as? DiagnosticsUiState.Ready)?.snapshot?.access
            val welcomePermissionsState = remember(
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

            DeviceInfoTheme(
                themeMode = themeConfig.first,
                dynamicColor = themeConfig.second
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    DeviceInfoApp(
                        widthSizeClass = windowSizeClass.widthSizeClass,
                        deviceInfoViewModel = deviceInfoViewModel,
                        settingsViewModel = settingsViewModel,
                        updateViewModel = updateViewModel,
                        appAnalyzerViewModel = appAnalyzerViewModel,
                        speedTestViewModel = speedTestViewModel,
                        atlasViewModel = atlasViewModel,
                        enableAutoReleasePopup = !showSplashOverlay && !showWelcomeScreen,
                        openUpdatesRequestCount = openUpdatesRequestCount,
                        openPowerRequestCount = openPowerRequestCount
                    )

                    AnimatedVisibility(
                        visible = showWelcomeScreen && !showSplashOverlay,
                        enter = fadeIn(tween(DeviceInfoMotion.DURATION_MEDIUM_MS)),
                        exit = fadeOut(tween(DeviceInfoMotion.DURATION_FAST_MS))
                    ) {
                        WelcomeScreen(
                            themeMode = settingsSnapshot.themeMode,
                            dynamicColor = settingsSnapshot.dynamicColor,
                            onSelectTheme = { settingsViewModel.setThemeMode(it) },
                            onToggleDynamicColor = { settingsViewModel.setDynamicColor(it) },
                            onFinish = {
                                settingsViewModel.completeWelcome(currentVersionCode, currentVersionName)
                            },
                            versionName = currentVersionName,
                            permissionsState = welcomePermissionsState,
                            onRequestShizukuPermission = {
                                when (deviceInfoViewModel.requestShizukuPermission()) {
                                    ShizukuMonitor.PermissionRequestDispatchResult.DISPATCHED,
                                    ShizukuMonitor.PermissionRequestDispatchResult.ALREADY_GRANTED -> {
                                        welcomeFeedbackMessage = null
                                    }
                                    ShizukuMonitor.PermissionRequestDispatchResult.RATIONALE_REQUIRED_DISPATCHED -> {
                                        welcomeFeedbackMessage = "If no prompt appears, authorize Bonnet in the Shizuku app."
                                    }
                                    ShizukuMonitor.PermissionRequestDispatchResult.NOT_RUNNING -> {
                                        welcomeFeedbackMessage = "Shizuku service is not running."
                                    }
                                    ShizukuMonitor.PermissionRequestDispatchResult.UNSUPPORTED_PRE_V11 -> {
                                        welcomeFeedbackMessage = "Installed Shizuku version is older than API v11."
                                    }
                                    ShizukuMonitor.PermissionRequestDispatchResult.FAILED -> {
                                        welcomeFeedbackMessage = "Failed to request Shizuku permission."
                                    }
                                }
                            },
                            onReconnectShizuku = {
                                welcomeFeedbackMessage = null
                                deviceInfoViewModel.reconnectShizuku()
                            },
                            onOpenShizukuApp = { pkg ->
                                val launchIntent = packageManager.getLaunchIntentForPackage(pkg)
                                if (launchIntent != null) {
                                    runCatching {
                                        startActivity(launchIntent)
                                    }.onFailure {
                                        welcomeFeedbackMessage = "Unable to launch Shizuku app."
                                    }
                                } else {
                                    welcomeFeedbackMessage = "Unable to launch Shizuku app."
                                }
                            },
                            onVerifyRootAccess = {
                                welcomeFeedbackMessage = null
                                deviceInfoViewModel.verifyRootAccessExplicitly()
                            },
                            onRequestNotificationPermission = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    settingsViewModel.markNotificationPermissionRequested()
                                    welcomeNotificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            },
                            onRequestInstallPermission = {
                                runCatching {
                                    startActivity(ApkInstaller.buildInstallPermissionIntent(this@MainActivity))
                                }.onFailure {
                                    welcomeFeedbackMessage = getString(R.string.update_install_permission_needed)
                                }
                            },
                            permissionFeedbackMessage = welcomeFeedbackMessage,
                            onDismissPermissionFeedback = { welcomeFeedbackMessage = null }
                        )
                    }

                    if (showSplashOverlay) {
                        DeviceInfoSplitSplashOverlay(
                            isAppReady = isAppReady,
                            onSplashFinished = { showSplashOverlay = false }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleLaunchIntent(intent)
    }

    private fun handleLaunchIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(UpdateNotificationManager.EXTRA_OPEN_UPDATES, false) == true) {
            intent.removeExtra(UpdateNotificationManager.EXTRA_OPEN_UPDATES)
            openUpdatesRequestCount += 1
        }
        if (intent?.getBooleanExtra(com.example.data.battery.ThermalBatteryAlertManager.EXTRA_OPEN_POWER, false) == true) {
            intent.removeExtra(com.example.data.battery.ThermalBatteryAlertManager.EXTRA_OPEN_POWER)
            openPowerRequestCount += 1
        }
    }
}
