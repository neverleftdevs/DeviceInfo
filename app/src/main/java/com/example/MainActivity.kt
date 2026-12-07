package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.navigation.DeviceInfoApp
import com.example.ui.theme.DeviceInfoTheme
import com.example.viewmodel.DeviceInfoViewModel
import com.example.viewmodel.IntegrityViewModel
import com.example.viewmodel.SettingsViewModel
import com.example.viewmodel.UpdateViewModel

class MainActivity : ComponentActivity() {

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val container = (application as DeviceInfoApplication).container

        setContent {
            val windowSizeClass = calculateWindowSizeClass(this)

            val settingsViewModel: SettingsViewModel = viewModel(
                factory = SettingsViewModel.factory(container.settingsRepository)
            )
            val deviceInfoViewModel: DeviceInfoViewModel = viewModel(
                factory = DeviceInfoViewModel.factory(container.deviceInfoRepository)
            )
            val integrityViewModel: IntegrityViewModel = viewModel(
                factory = IntegrityViewModel.factory(container.deviceInfoRepository)
            )
            val updateViewModel: UpdateViewModel = viewModel(
                factory = UpdateViewModel.factory(container.updateRepository)
            )

            val settings by settingsViewModel.settings.collectAsStateWithLifecycle()

            DeviceInfoTheme(
                themeMode = settings.themeMode,
                dynamicColor = settings.dynamicColor
            ) {
                DeviceInfoApp(
                    widthSizeClass = windowSizeClass.widthSizeClass,
                    deviceInfoViewModel = deviceInfoViewModel,
                    integrityViewModel = integrityViewModel,
                    settingsViewModel = settingsViewModel,
                    updateViewModel = updateViewModel
                )
            }
        }
    }
}
