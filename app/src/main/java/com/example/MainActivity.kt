package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.update.UpdateNotificationManager
import com.example.model.DiagnosticsUiState
import com.example.navigation.DeviceInfoApp
import com.example.ui.components.DeviceInfoSplitSplashOverlay
import com.example.ui.theme.DeviceInfoTheme
import com.example.viewmodel.AppAnalyzerViewModel
import com.example.viewmodel.DeviceInfoViewModel
import com.example.viewmodel.SettingsViewModel
import com.example.viewmodel.SpeedTestViewModel
import com.example.viewmodel.UpdateViewModel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

class MainActivity : ComponentActivity() {

    private var openUpdatesRequestCount by mutableIntStateOf(0)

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

        setContent {
            val windowSizeClass = calculateWindowSizeClass(this)
            val themeConfig by remember(settingsViewModel) {
                settingsViewModel.settings
                    .map { it.themeMode to it.dynamicColor }
                    .distinctUntilChanged()
            }.collectAsStateWithLifecycle(
                initialValue = settingsViewModel.settings.value.let { it.themeMode to it.dynamicColor }
            )
            val hasLoadedSettings by settingsViewModel.hasLoadedSettings.collectAsStateWithLifecycle()
            val isInitialDiagnosticsReady by deviceInfoViewModel.isInitialLoadComplete.collectAsStateWithLifecycle()

            var showSplashOverlay by rememberSaveable { mutableStateOf(isColdLaunch) }
            val isAppReady = hasLoadedSettings && isInitialDiagnosticsReady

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
                        enableAutoReleasePopup = !showSplashOverlay,
                        openUpdatesRequestCount = openUpdatesRequestCount
                    )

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
    }
}
