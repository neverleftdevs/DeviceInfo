package com.example.model

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
    AMOLED
}

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = true,
    val autoCheckUpdates: Boolean = false
)

enum class StatusTone {
    POSITIVE,
    INFO,
    WARNING,
    CRITICAL,
    NEUTRAL
}

data class SpecRow(
    val label: String,
    val value: String,
    val isMonospace: Boolean = false,
    val note: String? = null,
    val tone: StatusTone? = null
)

// --- Overview ---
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
    val rootSummary: String,
    val rootTone: StatusTone,
    val shizukuSummary: String,
    val shizukuTone: StatusTone
)

// --- Hardware ---
data class CpuCoreFrequency(
    val coreIndex: Int,
    val currentKHz: Long?,
    val minKHz: Long?,
    val maxKHz: Long?
)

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

data class RamInfo(
    val totalBytes: Long,
    val availableBytes: Long,
    val usedBytes: Long,
    val usagePercent: Int,
    val lowMemory: Boolean,
    val thresholdBytes: Long
)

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
    val cutoutPresent: Boolean
)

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

data class HardwareInfo(
    val cpu: CpuInfo,
    val gpu: GpuInfo,
    val ram: RamInfo,
    val display: DisplayInfo,
    val sensors: List<SensorDetail>
)

// --- System ---
data class SystemCategory(
    val id: String,
    val title: String,
    val subtitle: String,
    val items: List<SpecRow>
)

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

data class RootManagerMatch(
    val name: String,
    val packageName: String,
    val versionName: String?
)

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

data class AccessInfo(
    val root: RootStatusInfo,
    val shizuku: ShizukuStatusInfo,
    val adb: AdbInfo
)

// --- Battery, Storage, Connectivity ---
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

data class StorageInfo(
    val internalTotalBytes: Long,
    val internalUsedBytes: Long,
    val internalAvailableBytes: Long,
    val internalUsagePercent: Int,
    val externalVolumes: List<StorageVolumeDetail>,
    val restrictionNote: String?
)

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

// --- Android Integrity ---
enum class IntegrityCheckOutcome {
    PASSED,
    WARNING,
    FAILED,
    UNAVAILABLE,
    NOT_CONFIGURED
}

enum class PlayIntegrityRequestStatus {
    NOT_CONFIGURED,
    UNAVAILABLE,
    NETWORK_UNAVAILABLE,
    API_ERROR,
    TOKEN_PENDING_SERVER,
    VERIFIED
}

data class IntegrityCheckItem(
    val id: String,
    val title: String,
    val value: String,
    val detail: String,
    val outcome: IntegrityCheckOutcome
)

data class PlayIntegrityVerdict(
    val name: String,
    val outcome: IntegrityCheckOutcome,
    val detail: String
)

data class PlayIntegrityReport(
    val apiAvailable: Boolean,
    val cloudProjectConfigured: Boolean,
    val serverVerificationConfigured: Boolean,
    val tokenAcquired: Boolean,
    val statusHeadline: String,
    val statusExplanation: String,
    val verdicts: List<PlayIntegrityVerdict>,
    val requestStatus: PlayIntegrityRequestStatus? = null,
    val errorDetail: String? = null
)

data class IntegrityReport(
    val checkedAtMillis: Long,
    val deviceChecks: List<IntegrityCheckItem>,
    val playIntegrity: PlayIntegrityReport,
    val passedCount: Int,
    val warningCount: Int,
    val failedCount: Int,
    val unavailableCount: Int
) {
    val localPassedCount: Int
        get() = deviceChecks.count { it.outcome == IntegrityCheckOutcome.PASSED }

    val localWarningCount: Int
        get() = deviceChecks.count { it.outcome == IntegrityCheckOutcome.WARNING }

    val localFailedCount: Int
        get() = deviceChecks.count { it.outcome == IntegrityCheckOutcome.FAILED }

    val localUnavailableCount: Int
        get() = deviceChecks.count {
            it.outcome == IntegrityCheckOutcome.UNAVAILABLE ||
                it.outcome == IntegrityCheckOutcome.NOT_CONFIGURED
        }

    val playPassedCount: Int
        get() = playIntegrity.verdicts.count { it.outcome == IntegrityCheckOutcome.PASSED }

    val playWarningCount: Int
        get() = playIntegrity.verdicts.count { it.outcome == IntegrityCheckOutcome.WARNING }

    val playFailedCount: Int
        get() = playIntegrity.verdicts.count { it.outcome == IntegrityCheckOutcome.FAILED }

    val playUnavailableCount: Int
        get() = playIntegrity.verdicts.count {
            it.outcome == IntegrityCheckOutcome.UNAVAILABLE ||
                it.outcome == IntegrityCheckOutcome.NOT_CONFIGURED
        }
}

// --- In-App Updates ---
enum class Sha256Source {
    GITHUB_NATIVE_DIGEST,
    SIDECAR_CHECKSUM_ASSET,
    RELEASE_NOTES_BODY,
    NONE
}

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
    val expectedSha256: String?,
    val isPrerelease: Boolean,
    val sha256Source: Sha256Source = Sha256Source.NONE,
    val checksumResolutionError: String? = null
)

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
        val verifiedSha256: String,
        val checksumMatched: Boolean,
        val signatureMatched: Boolean,
        val canRequestInstall: Boolean
    ) : UpdateUiState
    data class Error(
        val title: String,
        val message: String,
        val releaseUrl: String? = null
    ) : UpdateUiState
}

// --- Aggregate Dashboard State ---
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

sealed interface DiagnosticsUiState {
    data object Loading : DiagnosticsUiState
    data class Ready(val snapshot: DeviceDiagnosticsSnapshot) : DiagnosticsUiState
    data class Error(val message: String) : DiagnosticsUiState
}
