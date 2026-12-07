package com.example.data.repository

import com.example.data.adb.AdbInfoCollector
import com.example.data.battery.BatteryInfoCollector
import com.example.data.connectivity.ConnectivityInfoCollector
import com.example.data.hardware.CpuInfoCollector
import com.example.data.hardware.DisplayInfoCollector
import com.example.data.hardware.GpuInfoCollector
import com.example.data.hardware.RamInfoCollector
import com.example.data.hardware.SensorInfoCollector
import com.example.data.root.RootDetector
import com.example.data.shizuku.ShizukuMonitor
import com.example.data.storage.StorageInfoCollector
import com.example.data.system.IntegrityCollector
import com.example.data.system.SystemInfoCollector
import com.example.model.AccessInfo
import com.example.model.DeviceDiagnosticsSnapshot
import com.example.model.HardwareInfo
import com.example.model.IntegrityReport
import com.example.model.OverviewInfo
import com.example.model.RootDetectionState
import com.example.model.RootStatusInfo
import com.example.model.ShizukuConnectionState
import com.example.model.ShizukuStatusInfo
import com.example.model.StatusTone
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext

class DeviceInfoRepository(
    private val cpuCollector: CpuInfoCollector,
    private val gpuCollector: GpuInfoCollector,
    private val ramCollector: RamInfoCollector,
    private val displayCollector: DisplayInfoCollector,
    private val sensorCollector: SensorInfoCollector,
    private val systemCollector: SystemInfoCollector,
    private val rootDetector: RootDetector,
    private val shizukuMonitor: ShizukuMonitor,
    private val adbCollector: AdbInfoCollector,
    private val batteryCollector: BatteryInfoCollector,
    private val storageCollector: StorageInfoCollector,
    private val connectivityCollector: ConnectivityInfoCollector,
    private val integrityCollector: IntegrityCollector
) {

    val shizukuStatusFlow: StateFlow<ShizukuStatusInfo> = shizukuMonitor.statusFlow

    fun startShizukuMonitoring() = shizukuMonitor.startListening()

    fun stopShizukuMonitoring() = shizukuMonitor.stopListening()

    fun requestShizukuPermission(): Boolean = shizukuMonitor.requestPermission()

    suspend fun collectSnapshot(forceRefreshStatic: Boolean = false): DeviceDiagnosticsSnapshot =
        withContext(Dispatchers.IO) {
            val cpu = cpuCollector.collect()
            val gpu = gpuCollector.collect(forceRefresh = forceRefreshStatic)
            val ram = ramCollector.collect()
            val display = displayCollector.collect()
            val sensors = sensorCollector.collect(forceRefresh = forceRefreshStatic)
            val system = systemCollector.collect(forceRefresh = forceRefreshStatic)
            val root = rootDetector.detectPassive()
            val shizuku = shizukuMonitor.refresh()
            val adb = adbCollector.collect()
            val battery = batteryCollector.collect()
            val storage = storageCollector.collect()
            val connectivity = connectivityCollector.collect()

            val hardware = HardwareInfo(
                cpu = cpu,
                gpu = gpu,
                ram = ram,
                display = display,
                sensors = sensors
            )
            val access = AccessInfo(
                root = root,
                shizuku = shizuku,
                adb = adb
            )

            val overview = OverviewInfo(
                manufacturer = system.manufacturer,
                model = system.model,
                deviceName = systemCollector.readDeviceName(),
                marketCodename = android.os.Build.DEVICE,
                androidVersion = system.androidVersion,
                apiLevel = system.apiLevel,
                securityPatchLevel = system.securityPatchLevel,
                cpuArchitecture = cpu.architecture,
                totalRamBytes = ram.totalBytes,
                usedRamBytes = ram.usedBytes,
                ramUsagePercent = ram.usagePercent,
                internalStorageTotalBytes = storage.internalTotalBytes,
                internalStorageUsedBytes = storage.internalUsedBytes,
                internalStoragePercent = storage.internalUsagePercent,
                batteryPercent = battery.percentage,
                isCharging = battery.isCharging,
                screenResolution = display.resolutionPx,
                refreshRateHz = display.refreshRateHz,
                rootSummary = root.headline,
                rootTone = mapRootTone(root.state),
                shizukuSummary = shizuku.headline,
                shizukuTone = mapShizukuTone(shizuku.state)
            )

            DeviceDiagnosticsSnapshot(
                overview = overview,
                hardware = hardware,
                system = system,
                access = access,
                battery = battery,
                storage = storage,
                connectivity = connectivity,
                lastUpdatedMillis = System.currentTimeMillis()
            )
        }

    suspend fun verifyRootAccessExplicitly(): RootStatusInfo {
        return rootDetector.verifyRootAccessExplicitly()
    }

    suspend fun runIntegrityCheck(): IntegrityReport = withContext(Dispatchers.IO) {
        integrityCollector.runFullCheck()
    }

    fun mapRootTone(state: RootDetectionState): StatusTone = when (state) {
        RootDetectionState.ROOT_ACCESS_AVAILABLE -> StatusTone.INFO
        RootDetectionState.ROOT_DETECTED_NO_ACCESS -> StatusTone.WARNING
        RootDetectionState.ROOT_MANAGER_ONLY -> StatusTone.WARNING
        RootDetectionState.NOT_DETECTED -> StatusTone.POSITIVE
        RootDetectionState.UNKNOWN -> StatusTone.NEUTRAL
    }

    fun mapShizukuTone(state: ShizukuConnectionState): StatusTone = when (state) {
        ShizukuConnectionState.AUTHORIZED_AND_ACCESSIBLE -> StatusTone.POSITIVE
        ShizukuConnectionState.RUNNING_UNAUTHORIZED -> StatusTone.WARNING
        ShizukuConnectionState.INSTALLED_NOT_RUNNING -> StatusTone.INFO
        ShizukuConnectionState.NOT_INSTALLED -> StatusTone.NEUTRAL
        ShizukuConnectionState.UNAVAILABLE -> StatusTone.CRITICAL
    }
}
