package com.example.data.system

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.example.model.IntegrityCheckItem
import com.example.model.IntegrityCheckOutcome
import com.example.model.IntegrityReport
import com.example.util.SystemPropertyReader
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

class IntegrityCollector(
    private val context: Context,
    private val playIntegrityDataSource: PlayIntegrityDataSource,
    private val propertyReader: (String) -> String? = { key -> SystemPropertyReader.get(key) },
    private val seLinuxEnforceReader: () -> String? = { readSeLinuxEnforceSysfs() },
    private val securityPatchProvider: () -> String = { Build.VERSION.SECURITY_PATCH },
    private val buildTypeProvider: () -> String = { Build.TYPE },
    private val buildTagsProvider: () -> String = { Build.TAGS.orEmpty() },
    private val sdkIntProvider: () -> Int = { Build.VERSION.SDK_INT },
    private val currentDateProvider: () -> LocalDate = { LocalDate.now() },
    private val playSystemModuleVersionProvider: (() -> String?)? = null
) {

    suspend fun runFullCheck(): IntegrityReport {
        val localChecks = collectLocalDiagnostics()
        val playIntegrity = playIntegrityDataSource.evaluate()

        val allOutcomes = localChecks.map { it.outcome } + playIntegrity.verdicts.map { it.outcome }
        return IntegrityReport(
            checkedAtMillis = System.currentTimeMillis(),
            deviceChecks = localChecks,
            playIntegrity = playIntegrity,
            passedCount = allOutcomes.count { it == IntegrityCheckOutcome.PASSED },
            warningCount = allOutcomes.count { it == IntegrityCheckOutcome.WARNING },
            failedCount = allOutcomes.count { it == IntegrityCheckOutcome.FAILED },
            unavailableCount = allOutcomes.count {
                it == IntegrityCheckOutcome.UNAVAILABLE || it == IntegrityCheckOutcome.NOT_CONFIGURED
            }
        )
    }

    internal fun collectLocalDiagnostics(): List<IntegrityCheckItem> = listOf(
        checkVerifiedBoot(),
        checkBootloaderLock(),
        checkBootState(),
        checkSeLinuxStatus(),
        checkBuildIntegrityIndicators(),
        checkSecurityPatch(),
        checkPlaySystemUpdate()
    )

    private fun checkVerifiedBoot(): IntegrityCheckItem {
        val rawState = propertyReader("ro.boot.verifiedbootstate")
        val state = rawState?.lowercase(Locale.US)
        return when (state) {
            "green" -> IntegrityCheckItem(
                id = "verified_boot",
                title = "Verified Boot Status",
                value = "Green (Verified)",
                detail = "ro.boot.verifiedbootstate=green. Boot image passed cryptographic verification against OEM root of trust.",
                outcome = IntegrityCheckOutcome.PASSED
            )
            "yellow" -> IntegrityCheckItem(
                id = "verified_boot",
                title = "Verified Boot Status",
                value = "Yellow (Custom Key)",
                detail = "ro.boot.verifiedbootstate=yellow. Boot image verified using a user-enrolled custom signing key.",
                outcome = IntegrityCheckOutcome.WARNING
            )
            "orange" -> IntegrityCheckItem(
                id = "verified_boot",
                title = "Verified Boot Status",
                value = "Orange (Unlocked)",
                detail = "ro.boot.verifiedbootstate=orange. Bootloader is unlocked; Verified Boot integrity enforcement is bypassed.",
                outcome = IntegrityCheckOutcome.FAILED
            )
            "red" -> IntegrityCheckItem(
                id = "verified_boot",
                title = "Verified Boot Status",
                value = "Red (Verification Failed)",
                detail = "ro.boot.verifiedbootstate=red. Verified Boot reported a firmware verification failure.",
                outcome = IntegrityCheckOutcome.FAILED
            )
            else -> IntegrityCheckItem(
                id = "verified_boot",
                title = "Verified Boot Status",
                value = if (rawState.isNullOrBlank()) "Restricted / Unavailable" else "Unknown ($rawState)",
                detail = "ro.boot.verifiedbootstate is restricted by Android SELinux policy or not exposed for standard apps on this device.",
                outcome = IntegrityCheckOutcome.UNAVAILABLE
            )
        }
    }

    private fun checkBootloaderLock(): IntegrityCheckItem {
        val flashLocked = propertyReader("ro.boot.flash.locked")
        val vbmetaState = propertyReader("ro.boot.vbmeta.device_state")?.lowercase(Locale.US)
        return when {
            flashLocked == "0" || vbmetaState == "unlocked" -> IntegrityCheckItem(
                id = "bootloader_lock",
                title = "Bootloader Lock Status",
                value = "Unlocked",
                detail = "Bootloader lock properties report an unlocked bootloader (ro.boot.flash.locked=${flashLocked ?: "n/a"}, vbmeta=${vbmetaState ?: "n/a"}).",
                outcome = IntegrityCheckOutcome.FAILED
            )
            flashLocked == "1" || vbmetaState == "locked" -> IntegrityCheckItem(
                id = "bootloader_lock",
                title = "Bootloader Lock Status",
                value = "Locked",
                detail = "System boot property reports the bootloader is locked (ro.boot.flash.locked=${flashLocked ?: "n/a"}, vbmeta=${vbmetaState ?: "n/a"}).",
                outcome = IntegrityCheckOutcome.PASSED
            )
            else -> IntegrityCheckItem(
                id = "bootloader_lock",
                title = "Bootloader Lock Status",
                value = "Restricted / Unavailable",
                detail = "Bootloader lock properties (ro.boot.flash.locked / ro.boot.vbmeta.device_state) are restricted by Android on this device.",
                outcome = IntegrityCheckOutcome.UNAVAILABLE
            )
        }
    }

    private fun checkBootState(): IntegrityCheckItem {
        val vbmetaState = propertyReader("ro.boot.vbmeta.device_state")?.lowercase(Locale.US)
        val verityMode = propertyReader("ro.boot.veritymode")?.lowercase(Locale.US)
        val flashLocked = propertyReader("ro.boot.flash.locked")

        return when {
            vbmetaState == "unlocked" || verityMode == "disabled" -> IntegrityCheckItem(
                id = "boot_state",
                title = "Boot State & dm-verity",
                value = buildBootStateValue(vbmetaState, verityMode, fallback = "Modified / Disabled"),
                detail = "Boot verification properties indicate unlocked vbmeta state or disabled dm-verity enforcement.",
                outcome = IntegrityCheckOutcome.FAILED
            )
            verityMode == "logging" || verityMode == "eio" || verityMode == "restart" -> IntegrityCheckItem(
                id = "boot_state",
                title = "Boot State & dm-verity",
                value = buildBootStateValue(vbmetaState, verityMode, fallback = "Non-Enforcing ($verityMode)"),
                detail = "dm-verity is running in '$verityMode' mode rather than strict enforcing mode.",
                outcome = IntegrityCheckOutcome.WARNING
            )
            vbmetaState == "locked" || verityMode == "enforcing" -> IntegrityCheckItem(
                id = "boot_state",
                title = "Boot State & dm-verity",
                value = buildBootStateValue(vbmetaState, verityMode, fallback = "Locked / Enforcing"),
                detail = "Locally exposed boot state properties report locked vbmeta or enforcing dm-verity.",
                outcome = IntegrityCheckOutcome.PASSED
            )
            flashLocked == "1" -> IntegrityCheckItem(
                id = "boot_state",
                title = "Boot State & dm-verity",
                value = "Locked (flash.locked=1)",
                detail = "vbmeta/veritymode properties are restricted; ro.boot.flash.locked reports 1.",
                outcome = IntegrityCheckOutcome.PASSED
            )
            flashLocked == "0" -> IntegrityCheckItem(
                id = "boot_state",
                title = "Boot State & dm-verity",
                value = "Unlocked (flash.locked=0)",
                detail = "ro.boot.flash.locked reports 0 (unlocked boot state).",
                outcome = IntegrityCheckOutcome.FAILED
            )
            else -> IntegrityCheckItem(
                id = "boot_state",
                title = "Boot State & dm-verity",
                value = "Restricted / Unavailable",
                detail = "Boot state properties (ro.boot.vbmeta.device_state / ro.boot.veritymode) are restricted by Android SELinux on this device.",
                outcome = IntegrityCheckOutcome.UNAVAILABLE
            )
        }
    }

    private fun buildBootStateValue(
        vbmetaState: String?,
        verityMode: String?,
        fallback: String
    ): String {
        val parts = buildList {
            if (!vbmetaState.isNullOrBlank()) add("vbmeta=$vbmetaState")
            if (!verityMode.isNullOrBlank()) add("verity=$verityMode")
        }
        return if (parts.isEmpty()) fallback else parts.joinToString(" · ")
    }

    private fun checkSeLinuxStatus(): IntegrityCheckItem {
        val sysfsValue = seLinuxEnforceReader()?.trim()
        if (sysfsValue == "1") {
            return IntegrityCheckItem(
                id = "selinux_status",
                title = "SELinux Enforcement",
                value = "Enforcing",
                detail = "/sys/fs/selinux/enforce reports 1 (Enforcing).",
                outcome = IntegrityCheckOutcome.PASSED
            )
        }
        if (sysfsValue == "0") {
            return IntegrityCheckItem(
                id = "selinux_status",
                title = "SELinux Enforcement",
                value = "Permissive",
                detail = "/sys/fs/selinux/enforce reports 0 (Permissive). Mandatory access control is not enforced.",
                outcome = IntegrityCheckOutcome.FAILED
            )
        }
        val bootSeLinux = propertyReader("ro.boot.selinux")?.lowercase(Locale.US)
        return when (bootSeLinux) {
            "enforcing" -> IntegrityCheckItem(
                id = "selinux_status",
                title = "SELinux Enforcement",
                value = "Enforcing",
                detail = "ro.boot.selinux reports enforcing.",
                outcome = IntegrityCheckOutcome.PASSED
            )
            "permissive" -> IntegrityCheckItem(
                id = "selinux_status",
                title = "SELinux Enforcement",
                value = "Permissive",
                detail = "ro.boot.selinux reports permissive.",
                outcome = IntegrityCheckOutcome.FAILED
            )
            "disabled" -> IntegrityCheckItem(
                id = "selinux_status",
                title = "SELinux Enforcement",
                value = "Disabled",
                detail = "ro.boot.selinux reports disabled.",
                outcome = IntegrityCheckOutcome.FAILED
            )
            else -> IntegrityCheckItem(
                id = "selinux_status",
                title = "SELinux Enforcement",
                value = "Restricted / Unavailable",
                detail = "Direct SELinux sysfs/property inspection is restricted for untrusted apps on Android 8+.",
                outcome = IntegrityCheckOutcome.UNAVAILABLE
            )
        }
    }

    private fun checkBuildIntegrityIndicators(): IntegrityCheckItem {
        val tags = buildTagsProvider()
        val buildType = buildTypeProvider()
        if (tags.isBlank() && buildType.isBlank()) {
            return IntegrityCheckItem(
                id = "build_indicators",
                title = "Firmware Build Indicators",
                value = "Unavailable",
                detail = "Build.TYPE and Build.TAGS are empty or unavailable.",
                outcome = IntegrityCheckOutcome.UNAVAILABLE
            )
        }
        val isReleaseKeys = tags.contains("release-keys", ignoreCase = true)
        val isTestKeys = tags.contains("test-keys", ignoreCase = true)
        val isUserBuild = buildType.equals("user", ignoreCase = true)
        val debuggable = propertyReader("ro.debuggable") == "1"

        return when {
            isReleaseKeys && isUserBuild && !debuggable -> IntegrityCheckItem(
                id = "build_indicators",
                title = "Firmware Build Indicators",
                value = "user / release-keys",
                detail = "Production user build signed with release-keys and non-debuggable system flag.",
                outcome = IntegrityCheckOutcome.PASSED
            )
            isTestKeys || !isUserBuild || debuggable -> IntegrityCheckItem(
                id = "build_indicators",
                title = "Firmware Build Indicators",
                value = "${buildType.ifBlank { "unknown" }} / ${tags.ifBlank { "unknown" }}",
                detail = "Non-production build tags or debuggable build type detected (common on emulators, AOSP builds, or custom ROMs).",
                outcome = IntegrityCheckOutcome.WARNING
            )
            else -> IntegrityCheckItem(
                id = "build_indicators",
                title = "Firmware Build Indicators",
                value = "${buildType.ifBlank { "unknown" }} / ${tags.ifBlank { "unknown" }}",
                detail = "Firmware build properties report non-standard key tags without debuggable flags.",
                outcome = IntegrityCheckOutcome.WARNING
            )
        }
    }

    private fun checkSecurityPatch(): IntegrityCheckItem {
        val patch = securityPatchProvider()
        if (patch.isBlank()) {
            return IntegrityCheckItem(
                id = "security_patch",
                title = "Android Security Patch",
                value = "Unavailable",
                detail = "Build.VERSION.SECURITY_PATCH is empty on this firmware.",
                outcome = IntegrityCheckOutcome.UNAVAILABLE
            )
        }
        return try {
            val patchDate = LocalDate.parse(patch, DateTimeFormatter.ISO_LOCAL_DATE)
            val monthsAgo = ChronoUnit.MONTHS.between(patchDate, currentDateProvider())
            when {
                monthsAgo <= 6 -> IntegrityCheckItem(
                    id = "security_patch",
                    title = "Android Security Patch",
                    value = patch,
                    detail = "Security patch level is recent (within the last 6 months).",
                    outcome = IntegrityCheckOutcome.PASSED
                )
                monthsAgo <= 18 -> IntegrityCheckItem(
                    id = "security_patch",
                    title = "Android Security Patch",
                    value = patch,
                    detail = "Security patch level is approximately $monthsAgo months old.",
                    outcome = IntegrityCheckOutcome.WARNING
                )
                else -> IntegrityCheckItem(
                    id = "security_patch",
                    title = "Android Security Patch",
                    value = patch,
                    detail = "Security patch level is more than 18 months old ($monthsAgo months).",
                    outcome = IntegrityCheckOutcome.WARNING
                )
            }
        } catch (_: Throwable) {
            IntegrityCheckItem(
                id = "security_patch",
                title = "Android Security Patch",
                value = patch,
                detail = "Reported security patch date could not be parsed as ISO-8601.",
                outcome = IntegrityCheckOutcome.WARNING
            )
        }
    }

    private fun checkPlaySystemUpdate(): IntegrityCheckItem {
        if (sdkIntProvider() < Build.VERSION_CODES.Q) {
            return IntegrityCheckItem(
                id = "play_system_update",
                title = "Google Play System Update",
                value = "Not Supported (API < 29)",
                detail = "Project Mainline / Google Play System Updates were introduced in Android 10 (API 29).",
                outcome = IntegrityCheckOutcome.UNAVAILABLE
            )
        }
        return try {
            val versionName = playSystemModuleVersionProvider?.invoke() ?: readModuleMetadataVersion()
            if (!versionName.isNullOrBlank()) {
                IntegrityCheckItem(
                    id = "play_system_update",
                    title = "Google Play System Update",
                    value = versionName,
                    detail = "Reported by Mainline module metadata (com.google.android.modulemetadata).",
                    outcome = IntegrityCheckOutcome.PASSED
                )
            } else {
                IntegrityCheckItem(
                    id = "play_system_update",
                    title = "Google Play System Update",
                    value = "Unavailable",
                    detail = "Mainline module metadata package is not accessible or version string could not be read.",
                    outcome = IntegrityCheckOutcome.UNAVAILABLE
                )
            }
        } catch (_: Throwable) {
            IntegrityCheckItem(
                id = "play_system_update",
                title = "Google Play System Update",
                value = "Unavailable",
                detail = "Mainline module metadata package is not accessible or not present on this build.",
                outcome = IntegrityCheckOutcome.UNAVAILABLE
            )
        }
    }

    @Suppress("DEPRECATION")
    private fun readModuleMetadataVersion(): String? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        val moduleInfo = context.packageManager.getModuleInfo(
            "com.google.android.modulemetadata",
            0
        )
        val pkgName = moduleInfo.packageName ?: return null
        val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getPackageInfo(pkgName, PackageManager.PackageInfoFlags.of(0))
        } else {
            context.packageManager.getPackageInfo(pkgName, 0)
        }
        return info.versionName
    }

    companion object {
        private fun readSeLinuxEnforceSysfs(): String? = try {
            val enforceFile = File("/sys/fs/selinux/enforce")
            if (enforceFile.exists() && enforceFile.canRead()) {
                enforceFile.readText().trim()
            } else {
                null
            }
        } catch (_: Throwable) {
            null
        }
    }
}
