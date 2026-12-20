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
    val runtimePermissionsCount: Int
)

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

@Immutable
sealed interface AppAnalyzerListUiState {
    data object Loading : AppAnalyzerListUiState
    data class Ready(
        val apps: List<InstalledAppSummary>,
        val shizukuConnected: Boolean
    ) : AppAnalyzerListUiState
    data class Error(val message: String) : AppAnalyzerListUiState
}
