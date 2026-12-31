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
import com.example.data.system.SystemInfoCollector
import com.example.model.AccessInfo
import com.example.model.DeviceDiagnosticsSnapshot
import com.example.model.HardwareInfo
import com.example.model.OverviewInfo
import com.example.model.RootStatusInfo
import com.example.model.ShizukuConnectionState
import com.example.model.ShizukuStatusInfo
import com.example.model.StatusTone
import com.example.model.SystemInfo
import com.example.util.AccessStatusToneMapper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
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
    private val connectivityCollector: ConnectivityInfoCollector
) {

    val shizukuStatusFlow: StateFlow<ShizukuStatusInfo> = shizukuMonitor.statusFlow

    fun startShizukuMonitoring() = shizukuMonitor.startListening()

    fun stopShizukuMonitoring() = shizukuMonitor.stopListening()

    fun refreshShizuku(): ShizukuStatusInfo =
        shizukuMonitor.refresh(clearConnecting = true, forceManagerRescan = true)

    fun reconnectShizuku(): ShizukuStatusInfo = shizukuMonitor.reconnect()

    fun requestShizukuPermission(): ShizukuMonitor.PermissionRequestDispatchResult =
        shizukuMonitor.requestPermission()

    fun invalidateResumeCaches() {
        rootDetector.invalidateCache()
        systemCollector.invalidateDeviceNameCache()
        shizukuMonitor.invalidateInstalledManagerCache()
    }

    suspend fun collectSnapshot(forceRefreshStatic: Boolean = false): DeviceDiagnosticsSnapshot =
        withContext(Dispatchers.IO) {
            coroutineScope {
                val cachedGpu = if (!forceRefreshStatic) gpuCollector.peekCached() else null
                val cachedSensors = if (!forceRefreshStatic) sensorCollector.peekCached() else null
                val cachedSystem = if (!forceRefreshStatic) systemCollector.peekCachedSystemInfo() else null
                val cachedDeviceName = if (!forceRefreshStatic) systemCollector.peekCachedDeviceName() else null

                val cpuDeferred = async { cpuCollector.collect() }
                val gpuDeferred = if (cachedGpu == null) async { gpuCollector.collect(forceRefresh = forceRefreshStatic) } else null
                val ramDeferred = async { ramCollector.collect() }
                val displayDeferred = async { displayCollector.collect(forceRefresh = forceRefreshStatic) }
                val sensorsDeferred = if (cachedSensors == null) async { sensorCollector.collect(forceRefresh = forceRefreshStatic) } else null
                val systemDeferred = if (cachedSystem == null) async { systemCollector.collect(forceRefresh = forceRefreshStatic) } else null
                val deviceNameDeferred = if (cachedDeviceName == null) async { systemCollector.readDeviceName(forceRefresh = forceRefreshStatic) } else null
                val rootDeferred = async { rootDetector.detectPassive(forceRefresh = forceRefreshStatic) }
                val shizukuDeferred = async { shizukuMonitor.refresh(forceManagerRescan = forceRefreshStatic) }
                val adbDeferred = async { adbCollector.collect() }
                val batteryDeferred = async { batteryCollector.collect() }
                val storageDeferred = async { storageCollector.collect() }
                val connectivityDeferred = async { connectivityCollector.collect() }

                val cpu = cpuDeferred.await()
                val gpu = cachedGpu ?: gpuDeferred?.await() ?: gpuCollector.collect(forceRefresh = forceRefreshStatic)
                val ram = ramDeferred.await()
                val display = displayDeferred.await()
                val sensors = cachedSensors ?: sensorsDeferred?.await() ?: sensorCollector.collect(forceRefresh = forceRefreshStatic)
                val rawSystem = cachedSystem ?: systemDeferred?.await() ?: systemCollector.collect(forceRefresh = forceRefreshStatic)
                val deviceName = cachedDeviceName ?: deviceNameDeferred?.await() ?: systemCollector.readDeviceName(forceRefresh = forceRefreshStatic)
                val system = syncSystemDeviceName(rawSystem, deviceName)
                val root = rootDeferred.await()
                val shizuku = shizukuDeferred.await()
                val adb = adbDeferred.await()
                val battery = batteryDeferred.await()
                val storage = storageDeferred.await()
                val connectivity = connectivityDeferred.await()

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
                    deviceName = deviceName,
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
                    maxRefreshRateHz = display.supportedRefreshRates.maxOrNull(),
                    batteryTempCelsius = battery.temperatureCelsius,
                    batteryCapacityMah = battery.capacityMah,
                    rootSummary = root.headline,
                    rootTone = mapRootTone(root),
                    shizukuSummary = shizuku.headline,
                    shizukuTone = mapShizukuTone(shizuku.state),
                    nativeScreenResolution = display.nativeResolutionPx,
                    isResolutionOverridden = display.isResolutionOverridden,
                    densityDpi = display.densityDpi,
                    nativeDensityDpi = display.nativeDensityDpi,
                    isDensityOverridden = display.isDensityOverridden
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
        }

    suspend fun collectLiveTelemetry(current: DeviceDiagnosticsSnapshot): DeviceDiagnosticsSnapshot =
        withContext(Dispatchers.IO) {
            coroutineScope {
                val cpuDeferred = async { cpuCollector.collect() }
                val ramDeferred = async { ramCollector.collect() }
                val displayDeferred = async { displayCollector.collect(forceRefresh = false) }
                val storageDeferred = async { storageCollector.collect(refreshExternal = false) }
                val batteryDeferred = async { batteryCollector.collect() }

                val cpu = cpuDeferred.await()
                val ram = ramDeferred.await()
                val display = displayDeferred.await()
                val storage = storageDeferred.await()
                val battery = batteryDeferred.await()

                val updatedOverview = current.overview.copy(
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
                    maxRefreshRateHz = display.supportedRefreshRates.maxOrNull(),
                    batteryTempCelsius = battery.temperatureCelsius,
                    batteryCapacityMah = battery.capacityMah,
                    nativeScreenResolution = display.nativeResolutionPx,
                    isResolutionOverridden = display.isResolutionOverridden,
                    densityDpi = display.densityDpi,
                    nativeDensityDpi = display.nativeDensityDpi,
                    isDensityOverridden = display.isDensityOverridden
                )

                current.copy(
                    overview = updatedOverview,
                    hardware = current.hardware.copy(cpu = cpu, ram = ram, display = display),
                    battery = battery,
                    storage = storage,
                    lastUpdatedMillis = System.currentTimeMillis()
                )
            }
        }

    suspend fun verifyRootAccessExplicitly(): RootStatusInfo {
        return rootDetector.verifyRootAccessExplicitly()
    }

    fun mapRootTone(root: RootStatusInfo): StatusTone =
        AccessStatusToneMapper.mapRootTone(root)

    fun mapShizukuTone(state: ShizukuConnectionState): StatusTone =
        AccessStatusToneMapper.mapShizukuTone(state)

    private fun syncSystemDeviceName(system: SystemInfo, deviceName: String): SystemInfo {
        val categoryIndex = system.categories.indexOfFirst { it.id == "device_identity" }
        if (categoryIndex < 0) return system
        val category = system.categories[categoryIndex]
        val rowIndex = category.items.indexOfFirst { it.label == "Device Name" }
        if (rowIndex < 0 || category.items[rowIndex].value == deviceName) return system
        val updatedItems = category.items.toMutableList().apply {
            set(rowIndex, category.items[rowIndex].copy(value = deviceName))
        }
        val updatedCategories = system.categories.toMutableList().apply {
            set(categoryIndex, category.copy(items = updatedItems))
        }
        return system.copy(categories = updatedCategories)
    }
}
