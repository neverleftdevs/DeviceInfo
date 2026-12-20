package com.example

import android.app.Application
import com.example.data.adb.AdbInfoCollector
import com.example.data.apps.AppAnalyzerRepository
import com.example.data.battery.BatteryInfoCollector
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

class DeviceInfoContainer(application: Application) {
    val settingsRepository: SettingsRepository by lazy { SettingsRepository(application) }
    val updateRepository: UpdateRepository by lazy { UpdateRepository(application) }
    val shizukuPrivilegeBridge: LiveShizukuPrivilegeBridge by lazy { LiveShizukuPrivilegeBridge(application) }
    val appAnalyzerRepository: AppAnalyzerRepository by lazy {
        AppAnalyzerRepository(application, shizukuPrivilegeBridge)
    }
    val internetSpeedTester: InternetSpeedTester by lazy { InternetSpeedTester() }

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

    override fun onCreate() {
        super.onCreate()
        container = DeviceInfoContainer(this)
    }
}
