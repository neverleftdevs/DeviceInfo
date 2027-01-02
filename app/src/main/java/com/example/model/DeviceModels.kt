package com.example.model

import androidx.compose.runtime.Immutable

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
    AMOLED
}

enum class CopyMode {
    ALL,
    IMPORTANT,
    NONE
}

enum class UpdateChannel {
    STABLE,
    PRERELEASE
}

enum class OverviewSectionId(val label: String, val description: String) {
    HERO("Device Identity", "Model banner, Android version & security patch"),
    TELEMETRY("Live Telemetry", "Circular live usage gauges"),
    ACCESS_AND_TOOLS("System Access & Tools", "Root, Shizuku, Apps Analyzer & PDF Export"),
    SUMMARY("Device Summary", "Key hardware & OS specification rows")
}

enum class OverviewGaugeId(val label: String) {
    RAM("RAM"),
    STORAGE("Storage"),
    BATTERY("Battery"),
    CPU("CPU Clock")
}

@Immutable
data class OverviewCustomizationConfig(
    val sectionOrder: List<OverviewSectionId> = OverviewSectionId.entries,
    val hiddenSections: Set<OverviewSectionId> = emptySet(),
    val gaugeOrder: List<OverviewGaugeId> = OverviewGaugeId.entries,
    val visibleGauges: Set<OverviewGaugeId> = setOf(
        OverviewGaugeId.RAM,
        OverviewGaugeId.STORAGE,
        OverviewGaugeId.BATTERY
    ),
    val bottomNavOrder: List<String> = DEFAULT_BOTTOM_NAV_ORDER,
    val hardwareTabOrder: List<String> = DEFAULT_HARDWARE_TAB_ORDER,
    val powerTabOrder: List<String> = DEFAULT_POWER_TAB_ORDER,
    val accessCardOrder: List<String> = DEFAULT_ACCESS_CARD_ORDER,
    val systemCategoryOrder: List<String> = DEFAULT_SYSTEM_CATEGORY_ORDER
) {
    fun normalized(): OverviewCustomizationConfig {
        val validOrdered = mergeOrder(sectionOrder, OverviewSectionId.entries)
        val validGaugeOrder = mergeOrder(gaugeOrder, OverviewGaugeId.entries)
        val safeGauges = visibleGauges.ifEmpty { setOf(OverviewGaugeId.RAM) }
        val safeHidden = if (OverviewSectionId.entries.size - hiddenSections.size <= 0) {
            emptySet()
        } else {
            hiddenSections
        }
        return copy(
            sectionOrder = validOrdered,
            hiddenSections = safeHidden,
            gaugeOrder = validGaugeOrder,
            visibleGauges = safeGauges,
            bottomNavOrder = mergeOrder(bottomNavOrder, DEFAULT_BOTTOM_NAV_ORDER),
            hardwareTabOrder = mergeOrder(hardwareTabOrder, DEFAULT_HARDWARE_TAB_ORDER),
            powerTabOrder = mergeOrder(powerTabOrder, DEFAULT_POWER_TAB_ORDER),
            accessCardOrder = mergeOrder(accessCardOrder, DEFAULT_ACCESS_CARD_ORDER),
            systemCategoryOrder = mergeOrder(systemCategoryOrder, DEFAULT_SYSTEM_CATEGORY_ORDER)
        )
    }

    fun moveSectionUp(section: OverviewSectionId): OverviewCustomizationConfig {
        val list = normalized().sectionOrder.toMutableList()
        val index = list.indexOf(section)
        if (index > 0) {
            list[index] = list[index - 1]
            list[index - 1] = section
        }
        return copy(sectionOrder = list)
    }

    fun moveSectionDown(section: OverviewSectionId): OverviewCustomizationConfig {
        val list = normalized().sectionOrder.toMutableList()
        val index = list.indexOf(section)
        if (index in 0 until list.lastIndex) {
            list[index] = list[index + 1]
            list[index + 1] = section
        }
        return copy(sectionOrder = list)
    }

    fun moveSection(fromIndex: Int, toIndex: Int): OverviewCustomizationConfig {
        return copy(sectionOrder = moveItem(normalized().sectionOrder, fromIndex, toIndex))
    }

    fun moveGauge(fromIndex: Int, toIndex: Int): OverviewCustomizationConfig {
        return copy(gaugeOrder = moveItem(normalized().gaugeOrder, fromIndex, toIndex))
    }

    fun moveBottomNav(fromIndex: Int, toIndex: Int): OverviewCustomizationConfig {
        return copy(bottomNavOrder = moveItem(normalized().bottomNavOrder, fromIndex, toIndex))
    }

    fun moveHardwareTab(fromIndex: Int, toIndex: Int): OverviewCustomizationConfig {
        return copy(hardwareTabOrder = moveItem(normalized().hardwareTabOrder, fromIndex, toIndex))
    }

    fun movePowerTab(fromIndex: Int, toIndex: Int): OverviewCustomizationConfig {
        return copy(powerTabOrder = moveItem(normalized().powerTabOrder, fromIndex, toIndex))
    }

    fun moveAccessCard(fromIndex: Int, toIndex: Int): OverviewCustomizationConfig {
        return copy(accessCardOrder = moveItem(normalized().accessCardOrder, fromIndex, toIndex))
    }

    fun moveSystemCategory(fromIndex: Int, toIndex: Int): OverviewCustomizationConfig {
        return copy(systemCategoryOrder = moveItem(normalized().systemCategoryOrder, fromIndex, toIndex))
    }

    fun toggleSectionVisible(section: OverviewSectionId): OverviewCustomizationConfig {
        val nextHidden = hiddenSections.toMutableSet()
        if (section in nextHidden) {
            nextHidden.remove(section)
        } else {
            if (OverviewSectionId.entries.size - nextHidden.size > 1) {
                nextHidden.add(section)
            }
        }
        return copy(hiddenSections = nextHidden)
    }

    fun toggleGaugeVisible(gauge: OverviewGaugeId): OverviewCustomizationConfig {
        val next = visibleGauges.toMutableSet()
        if (gauge in next) {
            if (next.size > 1) {
                next.remove(gauge)
            }
        } else {
            next.add(gauge)
        }
        return copy(visibleGauges = next)
    }

    companion object {
        val DEFAULT_BOTTOM_NAV_ORDER = listOf(
            "overview",
            "hardware",
            "system",
            "access",
            "battery_storage"
        )
        val DEFAULT_HARDWARE_TAB_ORDER = listOf(
            "ALL",
            "CPU",
            "GPU",
            "RAM",
            "DISPLAY",
            "SENSORS"
        )
        val DEFAULT_POWER_TAB_ORDER = listOf(
            "BATTERY",
            "STORAGE",
            "CONNECTIVITY"
        )
        val DEFAULT_ACCESS_CARD_ORDER = listOf(
            "root_card",
            "shizuku_card",
            "adb_card",
            "usb_debugging_guide_card"
        )
        val DEFAULT_SYSTEM_CATEGORY_ORDER = listOf(
            "apps_analyzer_entry",
            "os_build",
            "device_identity",
            "kernel_boot",
            "google_services"
        )

        private fun <T> mergeOrder(current: List<T>, defaults: List<T>): List<T> {
            val allowed = defaults.toSet()
            val merged = current.filter { it in allowed }.distinct().toMutableList()
            for (item in defaults) {
                if (item !in merged) merged.add(item)
            }
            return merged
        }

        private fun <T> moveItem(list: List<T>, fromIndex: Int, toIndex: Int): List<T> {
            if (fromIndex == toIndex || fromIndex !in list.indices || toIndex !in list.indices) {
                return list
            }
            val mutable = list.toMutableList()
            val item = mutable.removeAt(fromIndex)
            mutable.add(toIndex, item)
            return mutable
        }
    }
}

@Immutable
data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = false,
    val autoCheckUpdates: Boolean = false,
    val autoInstallUpdatesWithShizuku: Boolean = false,
    val copyMode: CopyMode = CopyMode.ALL,
    val updateChannel: UpdateChannel = UpdateChannel.STABLE,
    val updateNotificationsEnabled: Boolean = true,
    val lastNotifiedUpdateTag: String? = null,
    val hasRequestedNotificationPermission: Boolean = false,
    val lastSeenVersionCode: Long = 0L,
    val lastSeenVersionName: String? = null,
    val hasCompletedWelcome: Boolean = false,
    val floatingNavBar: Boolean = true,
    val thermalAlertsEnabled: Boolean = false,
    val thermalAlertThresholdCelsius: Float = 42f,
    val batteryLowAlertEnabled: Boolean = false,
    val batteryLowThresholdPercent: Int = 20,
    val slowChargingAlertEnabled: Boolean = false,
    val overviewCustomization: OverviewCustomizationConfig = OverviewCustomizationConfig()
)

enum class StatusTone {
    POSITIVE,
    INFO,
    WARNING,
    CRITICAL,
    NEUTRAL
}

@Immutable
data class SpecRow(
    val label: String,
    val value: String,
    val isMonospace: Boolean = false,
    val note: String? = null,
    val tone: StatusTone? = null
)

// --- Overview ---
@Immutable
data class OverviewInfo(
    val manufacturer: String,
    val model: String,
    val deviceName: String,
    val marketCodename: String,
    val androidVersion: String,
    val apiLevel: Int,
    val securityPatchLevel: String,
    val cpuArchitecture: String,
    val totalRamBytes: Long,
    val usedRamBytes: Long,
    val ramUsagePercent: Int,
    val internalStorageTotalBytes: Long,
    val internalStorageUsedBytes: Long,
    val internalStoragePercent: Int,
    val batteryPercent: Int?,
    val isCharging: Boolean,
    val screenResolution: String,
    val refreshRateHz: Float,
    val maxRefreshRateHz: Float? = null,
    val batteryTempCelsius: Float? = null,
    val batteryCapacityMah: Double? = null,
    val rootSummary: String,
    val rootTone: StatusTone,
    val shizukuSummary: String,
    val shizukuTone: StatusTone,
    val nativeScreenResolution: String? = null,
    val isResolutionOverridden: Boolean = false,
    val densityDpi: Int = 0,
    val nativeDensityDpi: Int? = null,
    val isDensityOverridden: Boolean = false
)

// --- Hardware ---
@Immutable
data class CpuCoreFrequency(
    val coreIndex: Int,
    val currentKHz: Long?,
    val minKHz: Long?,
    val maxKHz: Long?
)

@Immutable
data class CpuInfo(
    val architecture: String,
    val supportedAbis: List<String>,
    val coreCount: Int,
    val hardware: String,
    val processorModel: String,
    val socManufacturer: String?,
    val socModel: String?,
    val coreFrequencies: List<CpuCoreFrequency>,
    val frequencyAccessRestricted: Boolean,
    val governor: String?
)

@Immutable
data class GpuInfo(
    val renderer: String,
    val vendor: String,
    val openGlEsVersion: String,
    val glslVersion: String?,
    val maxTextureSize: Int?,
    val vulkanSupported: Boolean,
    val vulkanLevel: String?,
    val capabilities: List<String>
)

@Immutable
data class RamInfo(
    val totalBytes: Long,
    val availableBytes: Long,
    val usedBytes: Long,
    val usagePercent: Int,
    val lowMemory: Boolean,
    val thresholdBytes: Long
)

@Immutable
data class DisplayInfo(
    val resolutionPx: String,
    val widthPx: Int,
    val heightPx: Int,
    val densityDpi: Int,
    val densityBucket: String,
    val refreshRateHz: Float,
    val supportedRefreshRates: List<Float>,
    val xdpi: Float,
    val ydpi: Float,
    val diagonalInches: Double?,
    val hdrCapabilities: List<String>,
    val hdrSupported: Boolean,
    val wideColorGamut: Boolean,
    val cutoutPresent: Boolean,
    val arrSupported: Boolean? = null,
    val nativeResolutionPx: String? = null,
    val nativeWidthPx: Int = widthPx,
    val nativeHeightPx: Int = heightPx,
    val isResolutionOverridden: Boolean = false,
    val nativeDensityDpi: Int? = null,
    val nativeDensityBucket: String? = null,
    val isDensityOverridden: Boolean = false
)

@Immutable
data class SensorDetail(
    val displayName: String,
    val rawName: String,
    val typeName: String,
    val stringType: String?,
    val rawType: Int,
    val vendor: String,
    val version: Int,
    val powerMa: Float,
    val resolution: Float,
    val maxRange: Float,
    val isWakeUp: Boolean
)

@Immutable
data class HardwareInfo(
    val cpu: CpuInfo,
    val gpu: GpuInfo,
    val ram: RamInfo,
    val display: DisplayInfo,
    val sensors: List<SensorDetail>
)

// --- System ---
@Immutable
data class SystemCategory(
    val id: String,
    val title: String,
    val subtitle: String,
    val items: List<SpecRow>
)

@Immutable
data class SystemInfo(
    val androidVersion: String,
    val apiLevel: Int,
    val buildId: String,
    val buildFingerprint: String,
    val kernelVersion: String,
    val securityPatchLevel: String,
    val bootloader: String,
    val architecture: String,
    val manufacturer: String,
    val model: String,
    val hardwareName: String,
    val supportedAbis: List<String>,
    val playServicesVersion: String?,
    val categories: List<SystemCategory>
)

// --- Root, Shizuku, ADB ---
enum class RootDetectionState {
    ROOT_ACCESS_AVAILABLE,
    ROOT_DETECTED_NO_ACCESS,
    ROOT_MANAGER_ONLY,
    NOT_DETECTED,
    UNKNOWN
}

@Immutable
data class RootManagerMatch(
    val name: String,
    val packageName: String,
    val versionName: String?
)

@Immutable
data class RootStatusInfo(
    val state: RootDetectionState,
    val headline: String,
    val explanation: String,
    val suBinaryFound: Boolean,
    val suBinaryPaths: List<String>,
    val magiskInstalled: Boolean,
    val kernelSuInstalled: Boolean,
    val aPatchInstalled: Boolean,
    val detectedRootManager: String = "Not Detected",
    val installedManagers: List<RootManagerMatch>,
    val rootAccessVerified: Boolean?,
    val testKeysDetected: Boolean,
    val busyBoxFound: Boolean,
    val checkNotes: List<String>
)

enum class ShizukuConnectionState {
    CONNECTED,
    PERMISSION_REQUIRED,
    CONNECTING,
    NOT_RUNNING,
    NOT_INSTALLED,
    CONNECTION_FAILED
}

@Immutable
data class ShizukuStatusInfo(
    val state: ShizukuConnectionState,
    val headline: String,
    val explanation: String,
    val isInstalled: Boolean,
    val installedVersion: String?,
    val implementationName: String?,
    val managerPackageName: String?,
    val isServiceRunning: Boolean,
    val apiVersion: Int?,
    val serverUid: Int?,
    val permissionGranted: Boolean?,
    val binderAccessible: Boolean,
    val isPreV11: Boolean,
    val shouldShowRationale: Boolean,
    val lastPermissionDenied: Boolean
)

enum class AdbAuthorizationState {
    AUTHORIZED,
    DISABLED,
    ENABLED_NOT_AUTHORIZED,
    ENABLED_AUTHORIZATION_RESTRICTED,
    RESTRICTED,
    UNKNOWN
}

@Immutable
data class AdbInfo(
    val usbDebuggingEnabled: Boolean?,
    val developerOptionsEnabled: Boolean?,
    val authorizationState: AdbAuthorizationState,
    val statusHeadline: String,
    val statusTone: StatusTone,
    val statusExplanation: String,
    val usbConnectionSummary: String,
    val adbProperties: List<SpecRow>,
    val restrictionNotes: List<String>
)

@Immutable
data class AccessInfo(
    val root: RootStatusInfo,
    val shizuku: ShizukuStatusInfo,
    val adb: AdbInfo
)

// --- Battery, Storage, Connectivity ---
@Immutable
data class BatteryInfo(
    val percentage: Int?,
    val chargingStatus: String,
    val isCharging: Boolean,
    val chargingSource: String,
    val temperatureCelsius: Float?,
    val voltageMv: Int?,
    val technology: String?,
    val health: String,
    val capacityMah: Double?,
    val capacityNote: String?,
    val currentNowMicroAmps: Long?,
    val chargeCounterMicroAh: Long?,
    val cycleCount: Int?
)

@Immutable
data class StorageVolumeDetail(
    val name: String,
    val path: String?,
    val totalBytes: Long,
    val usedBytes: Long,
    val availableBytes: Long,
    val usagePercent: Int,
    val isRemovable: Boolean,
    val isEmulated: Boolean,
    val state: String
)

@Immutable
data class StorageInfo(
    val internalTotalBytes: Long,
    val internalUsedBytes: Long,
    val internalAvailableBytes: Long,
    val internalUsagePercent: Int,
    val externalVolumes: List<StorageVolumeDetail>,
    val restrictionNote: String?
)

@Immutable
data class ConnectivityInfo(
    val isConnected: Boolean,
    val connectionStatus: String,
    val activeTransport: String,
    val wifiEnabled: Boolean?,
    val wifiConnected: Boolean,
    val wifiLinkSpeedMbps: Int?,
    val wifiFrequencyMhz: Int?,
    val wifiRssiDbm: Int?,
    val wifiStandard: String?,
    val ipv4Address: String?,
    val ipv6Address: String?,
    val isMetered: Boolean?,
    val isVpnActive: Boolean,
    val downstreamBandwidthKbps: Int?,
    val upstreamBandwidthKbps: Int?,
    val mobileNetworkOperator: String?,
    val mobileNetworkType: String?,
    val simState: String?,
    val privacyNotes: List<String>
)

enum class SpeedTestPhase {
    IDLE,
    PING,
    DOWNLOAD,
    UPLOAD,
    COMPLETED,
    ERROR
}

@Immutable
data class SpeedTestState(
    val phase: SpeedTestPhase = SpeedTestPhase.IDLE,
    val liveMbps: Double = 0.0,
    val progress: Float = 0f,
    val pingMs: Double? = null,
    val jitterMs: Double? = null,
    val downloadMbps: Double? = null,
    val uploadMbps: Double? = null,
    val peakDownloadMbps: Double? = null,
    val peakUploadMbps: Double? = null,
    val bytesTransferred: Long = 0L,
    val downloadSamples: List<Float> = emptyList(),
    val uploadSamples: List<Float> = emptyList(),
    val serverLabel: String = "Cloudflare Edge (HTTPS)",
    val transportLabel: String = "Unknown",
    val completedAtMillis: Long? = null,
    val errorMessage: String? = null
)

// --- In-App Updates ---
enum class Sha256Source {
    GITHUB_NATIVE_DIGEST,
    SIDECAR_CHECKSUM_ASSET,
    RELEASE_NOTES_BODY,
    NONE
}

@Immutable
data class ReleaseInfo(
    val tagName: String,
    val versionName: String,
    val releaseName: String,
    val publishedAt: String,
    val body: String,
    val htmlUrl: String,
    val apkDownloadUrl: String?,
    val apkFileName: String?,
    val apkSizeBytes: Long?,
    val expectedSha256: String? = null,
    val isPrerelease: Boolean,
    val sha256Source: Sha256Source = Sha256Source.NONE,
    val checksumResolutionError: String? = null
)

@Immutable
sealed interface UpdateUiState {
    data object Idle : UpdateUiState
    data object Checking : UpdateUiState
    data class UpToDate(
        val currentVersion: String,
        val latestRelease: ReleaseInfo?
    ) : UpdateUiState
    data class UpdateAvailable(
        val currentVersion: String,
        val release: ReleaseInfo
    ) : UpdateUiState
    data class Downloading(
        val release: ReleaseInfo,
        val downloadedBytes: Long,
        val totalBytes: Long,
        val progress: Float
    ) : UpdateUiState
    data class Verifying(
        val release: ReleaseInfo,
        val stage: String
    ) : UpdateUiState
    data class ReadyToInstall(
        val release: ReleaseInfo,
        val apkPath: String,
        val verifiedSha256: String = "",
        val checksumMatched: Boolean = false,
        val signatureMatched: Boolean = false,
        val canRequestInstall: Boolean
    ) : UpdateUiState
    data class InstallingViaShizuku(
        val release: ReleaseInfo,
        val stage: String
    ) : UpdateUiState
    data class InstalledViaShizuku(
        val release: ReleaseInfo,
        val message: String
    ) : UpdateUiState
    data class Error(
        val title: String,
        val message: String,
        val releaseUrl: String? = null
    ) : UpdateUiState
}

// --- Release Changelog ---
@Immutable
data class ChangelogEntry(
    val versionName: String,
    val tagName: String,
    val releaseName: String,
    val publishedAt: String,
    val body: String,
    val htmlUrl: String
)

@Immutable
sealed interface ChangelogUiState {
    data object Idle : ChangelogUiState
    data object Loading : ChangelogUiState
    data class Loaded(
        val entries: List<ChangelogEntry>,
        val isFallback: Boolean = false,
        val noticeMessage: String? = null
    ) : ChangelogUiState
}

// --- Aggregate Dashboard State ---
@Immutable
data class DeviceDiagnosticsSnapshot(
    val overview: OverviewInfo,
    val hardware: HardwareInfo,
    val system: SystemInfo,
    val access: AccessInfo,
    val battery: BatteryInfo,
    val storage: StorageInfo,
    val connectivity: ConnectivityInfo,
    val lastUpdatedMillis: Long
) {
    fun hasSamePayloadAs(other: DeviceDiagnosticsSnapshot): Boolean =
        overview == other.overview &&
            hardware == other.hardware &&
            system == other.system &&
            access == other.access &&
            battery == other.battery &&
            storage == other.storage &&
            connectivity == other.connectivity
}

@Immutable
sealed interface DiagnosticsUiState {
    data object Loading : DiagnosticsUiState
    data class Ready(val snapshot: DeviceDiagnosticsSnapshot) : DiagnosticsUiState
    data class Error(val message: String) : DiagnosticsUiState
}
