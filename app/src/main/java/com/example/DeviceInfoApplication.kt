package com.example

import android.app.Application
import com.example.data.adb.AdbInfoCollector
import com.example.data.apps.AppAnalyzerRepository
import com.example.data.atlas.AtlasKeyStore
import com.example.data.atlas.GeminiApiClient
import com.example.data.battery.BatteryInfoCollector
import com.example.data.battery.ThermalBatteryAlertScheduler
import com.example.data.connectivity.ConnectivityInfoCollector
import com.example.data.connectivity.InternetSpeedTester
import com.example.data.hardware.CpuInfoCollector
import com.example.data.hardware.DisplayInfoCollector
import com.example.data.hardware.GpuInfoCollector
import com.example.data.hardware.RamInfoCollector
import com.example.data.hardware.SensorInfoCollector
import com.example.data.repository.DeviceInfoRepository
import com.example.data.repository.SettingsRepository
import com.example.data.repository.UpdateRepository
import com.example.data.root.RootDetector
import com.example.data.shizuku.LiveShizukuPrivilegeBridge
import com.example.data.shizuku.ShizukuMonitor
import com.example.data.storage.StorageInfoCollector
import com.example.data.system.SystemInfoCollector
import com.example.data.update.UpdateCheckScheduler
import com.example.data.update.UpdateNotificationManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class DeviceInfoContainer(application: Application) {
    val settingsRepository: SettingsRepository by lazy { SettingsRepository(application) }
    val updateRepository: UpdateRepository by lazy { UpdateRepository(application) }
    val shizukuPrivilegeBridge: LiveShizukuPrivilegeBridge by lazy { LiveShizukuPrivilegeBridge(application) }
    val appAnalyzerRepository: AppAnalyzerRepository by lazy {
        AppAnalyzerRepository(application, shizukuPrivilegeBridge)
    }
    val internetSpeedTester: InternetSpeedTester by lazy { InternetSpeedTester() }
    val atlasKeyStore: AtlasKeyStore by lazy { AtlasKeyStore(application) }
    val geminiApiClient: GeminiApiClient by lazy { GeminiApiClient() }

    val deviceInfoRepository: DeviceInfoRepository by lazy {
        DeviceInfoRepository(
            cpuCollector = CpuInfoCollector(),
            gpuCollector = GpuInfoCollector(application),
            ramCollector = RamInfoCollector(application),
            displayCollector = DisplayInfoCollector(application),
            sensorCollector = SensorInfoCollector(application),
            systemCollector = SystemInfoCollector(application),
            rootDetector = RootDetector(application),
            shizukuMonitor = ShizukuMonitor(application),
            adbCollector = AdbInfoCollector(application),
            batteryCollector = BatteryInfoCollector(application),
            storageCollector = StorageInfoCollector(application),
            connectivityCollector = ConnectivityInfoCollector(application)
        )
    }
}

class DeviceInfoApplication : Application() {
    lateinit var container: DeviceInfoContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = DeviceInfoContainer(this)
        appScope.launch {
            runCatching {
                val settings = container.settingsRepository.settingsFlow.first()
                val permitted = UpdateNotificationManager.hasNotificationPermission(this@DeviceInfoApplication)
                UpdateCheckScheduler.syncSchedule(
                    this@DeviceInfoApplication,
                    settings.updateNotificationsEnabled && permitted
                )
                val anyBatteryAlert = settings.thermalAlertsEnabled ||
                    settings.batteryLowAlertEnabled ||
                    settings.slowChargingAlertEnabled
                ThermalBatteryAlertScheduler.syncSchedule(
                    this@DeviceInfoApplication,
                    anyBatteryAlert && permitted
                )
            }
        }
    }
}
