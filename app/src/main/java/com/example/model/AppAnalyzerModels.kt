package com.example.model

import androidx.compose.runtime.Immutable

enum class PermissionProtectionCategory(val label: String) {
    RUNTIME("Runtime"),
    NORMAL("Normal"),
    SIGNATURE_OR_SPECIAL("Special")
}

@Immutable
data class AppSigningCertificateInfo(
    val sha256Fingerprint: String,
    val sha1Fingerprint: String,
    val subjectDn: String,
    val issuerDn: String,
    val serialNumberHex: String,
    val signatureAlgorithm: String,
    val publicKeyAlgorithm: String,
    val publicKeyBits: Int?,
    val validFromMillis: Long,
    val validUntilMillis: Long
)

@Immutable
data class AppPermissionEntry(
    val name: String,
    val shortName: String,
    val label: String,
    val category: PermissionProtectionCategory,
    val isGranted: Boolean,
    val isRevocable: Boolean
)

@Immutable
data class InstalledAppSummary(
    val packageName: String,
    val appName: String,
    val versionName: String,
    val versionCode: Long,
    val isSystemApp: Boolean,
    val sourceApkPath: String?,
    val apkSizeBytes: Long,
    val targetSdk: Int,
    val minSdk: Int,
    val grantedPermissionsCount: Int,
    val totalPermissionsCount: Int,
    val runtimePermissionsCount: Int,
    val primaryAbi: String? = null,
    val supportedAbis: List<String> = emptyList(),
    val splitApkCount: Int = 0,
    val highRiskPermissions: List<String> = emptyList()
) {
    val isSplitApk: Boolean get() = splitApkCount > 0
    val highRiskPermissionsCount: Int get() = highRiskPermissions.size
}

@Immutable
data class AppDetailedInspection(
    val summary: InstalledAppSummary,
    val isExternalApk: Boolean,
    val installerPackage: String?,
    val firstInstallTimeMillis: Long,
    val lastUpdateTimeMillis: Long,
    val apkSha256: String?,
    val splitApkCount: Int,
    val hasMultipleSigners: Boolean,
    val hasSigningHistory: Boolean,
    val certificates: List<AppSigningCertificateInfo>,
    val permissions: List<AppPermissionEntry>
)

enum class AppFilterMode(val label: String) {
    ALL("All"),
    USER("User"),
    SYSTEM("System")
}

enum class AppTargetSdkFilter(val label: String) {
    ALL("All SDKs"),
    SDK_35_PLUS("SDK 35+"),
    SDK_33_34("SDK 33–34"),
    LEGACY_UNDER_31("Legacy <31")
}

enum class AppAbiFilter(val label: String) {
    ALL("All ABIs"),
    ARM64("arm64-v8a"),
    ARM32("armeabi-v7a"),
    X86_64("x86_64"),
    NO_NATIVE("Pure DEX / No Native")
}

enum class AppSortMode(val label: String) {
    NAME("Name"),
    SIZE("APK Size"),
    TARGET_SDK("Target SDK"),
    PERMISSIONS("Permissions")
}

object HighRiskPermissions {
    val SENSITIVE_PERMISSIONS: Set<String> = setOf(
        "android.permission.CAMERA",
        "android.permission.RECORD_AUDIO",
        "android.permission.ACCESS_FINE_LOCATION",
        "android.permission.ACCESS_COARSE_LOCATION",
        "android.permission.ACCESS_BACKGROUND_LOCATION",
        "android.permission.READ_CONTACTS",
        "android.permission.WRITE_CONTACTS",
        "android.permission.READ_SMS",
        "android.permission.RECEIVE_SMS",
        "android.permission.SEND_SMS",
        "android.permission.READ_CALL_LOG",
        "android.permission.READ_PHONE_STATE",
        "android.permission.SYSTEM_ALERT_WINDOW",
        "android.permission.REQUEST_INSTALL_PACKAGES",
        "android.permission.PACKAGE_USAGE_STATS",
        "android.permission.QUERY_ALL_PACKAGES",
        "android.permission.MANAGE_EXTERNAL_STORAGE"
    )

    fun extractHighRiskShortNames(permissions: Iterable<String>): List<String> =
        permissions
            .filter { it in SENSITIVE_PERMISSIONS }
            .map { it.substringAfterLast('.') }
            .distinct()
            .sorted()
}

@Immutable
data class AppAnalyzerFilterState(
    val ownership: AppFilterMode = AppFilterMode.ALL,
    val targetSdk: AppTargetSdkFilter = AppTargetSdkFilter.ALL,
    val abi: AppAbiFilter = AppAbiFilter.ALL,
    val splitApksOnly: Boolean = false,
    val highRiskOnly: Boolean = false,
    val sortMode: AppSortMode = AppSortMode.NAME
) {
    val activeAdvancedFilterCount: Int
        get() = listOf(
            targetSdk != AppTargetSdkFilter.ALL,
            abi != AppAbiFilter.ALL,
            splitApksOnly,
            highRiskOnly,
            sortMode != AppSortMode.NAME
        ).count { it }

    fun matches(app: InstalledAppSummary, query: String): Boolean {
        val matchesOwnership = when (ownership) {
            AppFilterMode.ALL -> true
            AppFilterMode.USER -> !app.isSystemApp
            AppFilterMode.SYSTEM -> app.isSystemApp
        }
        if (!matchesOwnership) return false

        val matchesTargetSdk = when (targetSdk) {
            AppTargetSdkFilter.ALL -> true
            AppTargetSdkFilter.SDK_35_PLUS -> app.targetSdk >= 35
            AppTargetSdkFilter.SDK_33_34 -> app.targetSdk in 33..34
            AppTargetSdkFilter.LEGACY_UNDER_31 -> app.targetSdk in 1..30
        }
        if (!matchesTargetSdk) return false

        val matchesAbi = when (abi) {
            AppAbiFilter.ALL -> true
            AppAbiFilter.ARM64 -> app.supportedAbis.any { it.equals("arm64-v8a", ignoreCase = true) } ||
                app.primaryAbi.equals("arm64-v8a", ignoreCase = true)
            AppAbiFilter.ARM32 -> app.supportedAbis.any {
                it.equals("armeabi-v7a", ignoreCase = true) || it.equals("armeabi", ignoreCase = true)
            } || app.primaryAbi.equals("armeabi-v7a", ignoreCase = true)
            AppAbiFilter.X86_64 -> app.supportedAbis.any { it.equals("x86_64", ignoreCase = true) } ||
                app.primaryAbi.equals("x86_64", ignoreCase = true)
            AppAbiFilter.NO_NATIVE -> app.supportedAbis.isEmpty() && app.primaryAbi.isNullOrBlank()
        }
        if (!matchesAbi) return false

        if (splitApksOnly && !app.isSplitApk) return false
        if (highRiskOnly && app.highRiskPermissionsCount == 0) return false

        if (query.isBlank()) return true
        return app.appName.contains(query, ignoreCase = true) ||
            app.packageName.contains(query, ignoreCase = true) ||
            app.supportedAbis.any { it.contains(query, ignoreCase = true) } ||
            app.highRiskPermissions.any { it.contains(query, ignoreCase = true) }
    }

    fun apply(apps: List<InstalledAppSummary>, query: String): List<InstalledAppSummary> {
        val filtered = apps.filter { matches(it, query) }
        return when (sortMode) {
            AppSortMode.NAME -> filtered.sortedWith(
                compareBy<InstalledAppSummary>({ it.appName.lowercase() }, { it.packageName })
            )
            AppSortMode.SIZE -> filtered.sortedWith(
                compareByDescending<InstalledAppSummary> { it.apkSizeBytes }
                    .thenBy { it.appName.lowercase() }
            )
            AppSortMode.TARGET_SDK -> filtered.sortedWith(
                compareByDescending<InstalledAppSummary> { it.targetSdk }
                    .thenBy { it.appName.lowercase() }
            )
            AppSortMode.PERMISSIONS -> filtered.sortedWith(
                compareByDescending<InstalledAppSummary> { it.highRiskPermissionsCount }
                    .thenByDescending { it.totalPermissionsCount }
                    .thenBy { it.appName.lowercase() }
            )
        }
    }
}

@Immutable
sealed interface AppAnalyzerListUiState {
    data object Loading : AppAnalyzerListUiState
    data class Ready(
        val apps: List<InstalledAppSummary>,
        val shizukuConnected: Boolean
    ) : AppAnalyzerListUiState
    data class Error(val message: String) : AppAnalyzerListUiState
}
