package com.example.data.system

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.example.model.IntegrityCheckItem
import com.example.model.IntegrityCheckOutcome
import com.example.model.IntegrityReport
import com.example.util.SystemPropertyReader
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

class IntegrityCollector(
    private val context: Context,
    private val playIntegrityDataSource: PlayIntegrityDataSource
) {

    suspend fun runFullCheck(): IntegrityReport {
        val checks = mutableListOf<IntegrityCheckItem>()

        // 1. Google Play Protect certification indicator
        checks.add(checkPlayProtectIndicator())

        // 2. Google Play System Update (Mainline)
        checks.add(checkPlaySystemUpdate())

        // 3. Android Security Patch level
        checks.add(checkSecurityPatch())

        // 4. Verified Boot status
        checks.add(checkVerifiedBoot())

        // 5. Bootloader lock status
        checks.add(checkBootloaderLock())

        // 6. Build signing keys & debuggable indicators
        checks.add(checkBuildIntegrityIndicators())

        val playIntegrity = playIntegrityDataSource.evaluate()

        val allOutcomes = checks.map { it.outcome } + playIntegrity.verdicts.map { it.outcome }
        return IntegrityReport(
            checkedAtMillis = System.currentTimeMillis(),
            deviceChecks = checks,
            playIntegrity = playIntegrity,
            passedCount = allOutcomes.count { it == IntegrityCheckOutcome.PASSED },
            warningCount = allOutcomes.count { it == IntegrityCheckOutcome.WARNING },
            failedCount = allOutcomes.count { it == IntegrityCheckOutcome.FAILED },
            unavailableCount = allOutcomes.count {
                it == IntegrityCheckOutcome.UNAVAILABLE || it == IntegrityCheckOutcome.NOT_CONFIGURED
            }
        )
    }

    @Suppress("DEPRECATION")
    private fun checkPlayProtectIndicator(): IntegrityCheckItem {
        val hasGms = isPackageInstalled("com.google.android.gms")
        val hasPlayStore = isPackageInstalled("com.android.vending")
        val gmsVersionProp = SystemPropertyReader.get("ro.com.google.gmsversion")

        return when {
            !hasGms && !hasPlayStore -> IntegrityCheckItem(
                id = "play_protect",
                title = "Google Play Protect Certification",
                value = "Google Play Services Not Present",
                detail = "Play Protect certification applies to GMS-certified devices. No Play Services or Play Store package was found.",
                outcome = IntegrityCheckOutcome.UNAVAILABLE
            )
            else -> {
                val detail = buildString {
                    append("Android does not expose a direct local API for Play Protect certification status. ")
                    if (gmsVersionProp != null) {
                        append("GMS build property detected ($gmsVersionProp). ")
                    }
                    append("Verify official status in Google Play Store → Settings → About → Play Protect certification, or via server-verified Play Integrity.")
                }
                IntegrityCheckItem(
                    id = "play_protect",
                    title = "Google Play Protect Certification",
                    value = if (gmsVersionProp != null) "GMS Present ($gmsVersionProp)" else "Requires Play Store / Integrity Verification",
                    detail = detail,
                    outcome = IntegrityCheckOutcome.UNAVAILABLE
                )
            }
        }
    }

    private fun checkPlaySystemUpdate(): IntegrityCheckItem {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            return IntegrityCheckItem(
                id = "play_system_update",
                title = "Google Play System Update",
                value = "Not Supported (API < 29)",
                detail = "Project Mainline / Google Play System Updates were introduced in Android 10 (API 29).",
                outcome = IntegrityCheckOutcome.UNAVAILABLE
            )
        }
        return try {
            val moduleInfo = context.packageManager.getModuleInfo(
                "com.google.android.modulemetadata",
                0
            )
            val pkgName = moduleInfo.packageName
            val versionName = if (!pkgName.isNullOrBlank()) {
                getPackageVersionName(pkgName)
            } else null

            if (!versionName.isNullOrBlank()) {
                IntegrityCheckItem(
                    id = "play_system_update",
                    title = "Google Play System Update",
                    value = versionName,
                    detail = "Reported by Mainline module metadata ($pkgName).",
                    outcome = IntegrityCheckOutcome.PASSED
                )
            } else {
                IntegrityCheckItem(
                    id = "play_system_update",
                    title = "Google Play System Update",
                    value = "Module Present (Version Unavailable)",
                    detail = "Mainline module metadata package was found, but version string could not be read.",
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

    private fun checkSecurityPatch(): IntegrityCheckItem {
        val patch = Build.VERSION.SECURITY_PATCH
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
            val monthsAgo = ChronoUnit.MONTHS.between(patchDate, LocalDate.now())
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
                outcome = IntegrityCheckOutcome.PASSED
            )
        }
    }

    private fun checkVerifiedBoot(): IntegrityCheckItem {
        val state = SystemPropertyReader.get("ro.boot.verifiedbootstate")?.lowercase(Locale.US)
        return when (state) {
            "green" -> IntegrityCheckItem(
                id = "verified_boot",
                title = "Verified Boot Status",
                value = "Green (Verified)",
                detail = "Boot image passed cryptographic verification against OEM root of trust.",
                outcome = IntegrityCheckOutcome.PASSED
            )
            "yellow" -> IntegrityCheckItem(
                id = "verified_boot",
                title = "Verified Boot Status",
                value = "Yellow (Custom Key)",
                detail = "Boot image verified using a user-enrolled custom signing key.",
                outcome = IntegrityCheckOutcome.WARNING
            )
            "orange" -> IntegrityCheckItem(
                id = "verified_boot",
                title = "Verified Boot Status",
                value = "Orange (Unlocked)",
                detail = "Bootloader is unlocked; Verified Boot integrity enforcement is bypassed.",
                outcome = IntegrityCheckOutcome.FAILED
            )
            "red" -> IntegrityCheckItem(
                id = "verified_boot",
                title = "Verified Boot Status",
                value = "Red (Verification Failed)",
                detail = "Verified Boot reported a firmware verification failure.",
                outcome = IntegrityCheckOutcome.FAILED
            )
            else -> IntegrityCheckItem(
                id = "verified_boot",
                title = "Verified Boot Status",
                value = "Restricted / Unavailable",
                detail = "ro.boot.verifiedbootstate is restricted by Android SELinux policy for standard apps on this device.",
                outcome = IntegrityCheckOutcome.UNAVAILABLE
            )
        }
    }

    private fun checkBootloaderLock(): IntegrityCheckItem {
        val flashLocked = SystemPropertyReader.get("ro.boot.flash.locked")
        val vbmetaState = SystemPropertyReader.get("ro.boot.vbmeta.device_state")?.lowercase(Locale.US)
        return when {
            flashLocked == "1" || vbmetaState == "locked" -> IntegrityCheckItem(
                id = "bootloader_lock",
                title = "Bootloader Lock Status",
                value = "Locked",
                detail = "System boot property reports the bootloader is locked.",
                outcome = IntegrityCheckOutcome.PASSED
            )
            flashLocked == "0" || vbmetaState == "unlocked" -> IntegrityCheckItem(
                id = "bootloader_lock",
                title = "Bootloader Lock Status",
                value = "Unlocked",
                detail = "System boot property indicates the bootloader is unlocked.",
                outcome = IntegrityCheckOutcome.FAILED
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

    private fun checkBuildIntegrityIndicators(): IntegrityCheckItem {
        val tags = Build.TAGS.orEmpty()
        val isReleaseKeys = tags.contains("release-keys", ignoreCase = true)
        val isTestKeys = tags.contains("test-keys", ignoreCase = true)
        val isUserBuild = Build.TYPE.equals("user", ignoreCase = true)
        val debuggable = SystemPropertyReader.get("ro.debuggable") == "1"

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
                value = "${Build.TYPE} / ${tags.ifBlank { "unknown" }}",
                detail = "Non-production build tags or debuggable build type detected (common on emulators, AOSP builds, or custom ROMs).",
                outcome = IntegrityCheckOutcome.WARNING
            )
            else -> IntegrityCheckItem(
                id = "build_indicators",
                title = "Firmware Build Indicators",
                value = "${Build.TYPE} / ${tags.ifBlank { "unknown" }}",
                detail = "Build properties inspected cleanly.",
                outcome = IntegrityCheckOutcome.PASSED
            )
        }
    }

    @Suppress("DEPRECATION")
    private fun isPackageInstalled(pkg: String): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0))
            } else {
                context.packageManager.getPackageInfo(pkg, 0)
            }
            true
        } catch (_: Throwable) {
            false
        }
    }

    @Suppress("DEPRECATION")
    private fun getPackageVersionName(pkg: String): String? {
        return try {
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0))
            } else {
                context.packageManager.getPackageInfo(pkg, 0)
            }
            info.versionName
        } catch (_: Throwable) {
            null
        }
    }
}
