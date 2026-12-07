package com.example.data.root

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.example.model.RootDetectionState
import com.example.model.RootManagerMatch
import com.example.model.RootStatusInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Passive and user-authorized root capability detector.
 *
 * Design principles:
 * 1. Never claims a device is rooted solely because a root manager APK is installed.
 * 2. Never executes `su` or privileged commands automatically during passive scans.
 * 3. Clearly separates: root access actually available, `su` binary detected without verified
 *    access, root manager installed only, not detected, and unknown.
 */
class RootDetector(private val context: Context) {

    @Volatile
    private var lastVerifiedRootAccess: Boolean? = null

    private val knownRootManagers = listOf(
        "Magisk" to "com.topjohnwu.magisk",
        "Magisk Alpha" to "io.github.vvb2060.magisk",
        "Kitsune Mask (Magisk)" to "io.github.huskydg.magisk",
        "KernelSU" to "me.weishu.kernelsu",
        "KernelSU Next" to "com.rifsxd.ksunext",
        "APatch" to "me.bmax.apatch",
        "SuperSU" to "eu.chainfire.supersu",
        "Superuser" to "com.koushikdutta.superuser",
        "Superuser (ChainsDD)" to "com.noshufou.android.su"
    )

    private val standardSuLocations = listOf(
        "/system/bin/su",
        "/system/xbin/su",
        "/sbin/su",
        "/su/bin/su",
        "/data/local/su",
        "/data/local/bin/su",
        "/data/local/xbin/su",
        "/system/sd/xbin/su",
        "/vendor/bin/su",
        "/product/bin/su",
        "/apex/com.android.runtime/bin/su"
    )

    private val busyBoxLocations = listOf(
        "/system/bin/busybox",
        "/system/xbin/busybox",
        "/sbin/busybox",
        "/data/local/bin/busybox",
        "/data/local/xbin/busybox"
    )

    fun detectPassive(): RootStatusInfo {
        return evaluateStatus(verifiedRootAccess = lastVerifiedRootAccess)
    }

    /**
     * Must ONLY be called after explicit user action (e.g. tapping "Verify Root Access").
     * Invokes `su -c id` with a strict timeout to check if uid=0 access is actually granted.
     */
    suspend fun verifyRootAccessExplicitly(): RootStatusInfo = withContext(Dispatchers.IO) {
        val granted = try {
            val process = ProcessBuilder("su", "-c", "id")
                .redirectErrorStream(true)
                .start()
            val finished = process.waitFor(4, TimeUnit.SECONDS)
            if (!finished) {
                process.destroyForcibly()
                false
            } else {
                val output = process.inputStream.bufferedReader().use { it.readText() }
                process.exitValue() == 0 && output.contains("uid=0")
            }
        } catch (_: Throwable) {
            false
        }
        lastVerifiedRootAccess = granted
        evaluateStatus(verifiedRootAccess = granted)
    }

    private fun evaluateStatus(verifiedRootAccess: Boolean?): RootStatusInfo {
        return try {
            val suPaths = findSuBinaries()
            val suFound = suPaths.isNotEmpty()
            val busyBoxFound = busyBoxLocations.any { path ->
                runCatching { File(path).exists() }.getOrDefault(false)
            }
            val managers = findInstalledManagers()
            val magiskInstalled = managers.any { it.name.contains("Magisk", ignoreCase = true) }
            val kernelSuInstalled = managers.any { it.name.contains("KernelSU", ignoreCase = true) }
            val aPatchInstalled = managers.any { it.name.contains("APatch", ignoreCase = true) }
            val testKeys = Build.TAGS?.contains("test-keys", ignoreCase = true) == true

            val notes = mutableListOf<String>()
            if (verifiedRootAccess == null) {
                notes.add("Passive scan only: no privileged commands were executed automatically.")
            } else if (verifiedRootAccess) {
                notes.add("User-authorized check confirmed uid=0 root shell access.")
            } else {
                notes.add("User-authorized root check was denied, timed out, or failed.")
            }
            if (testKeys) {
                notes.add("Build signed with test-keys (common on custom ROMs or AOSP builds; not proof of root).")
            }
            if (managers.isNotEmpty() && !suFound && verifiedRootAccess != true) {
                notes.add("Root manager app detected, but no su binary is visible to unprivileged apps (e.g., DenyList, unpatched boot image, or KernelSU default hide).")
            }

            val (state, headline, explanation) = when {
                verifiedRootAccess == true -> Triple(
                    RootDetectionState.ROOT_ACCESS_AVAILABLE,
                    "Root Access Available",
                    "Superuser (uid=0) access was explicitly verified and granted to DeviceInfo."
                )
                suFound -> Triple(
                    RootDetectionState.ROOT_DETECTED_NO_ACCESS,
                    "Root Binary Detected",
                    "An su binary is present on the filesystem, but root access for this app has not been verified or granted."
                )
                managers.isNotEmpty() -> Triple(
                    RootDetectionState.ROOT_MANAGER_ONLY,
                    "Root Manager Installed",
                    "A root manager package is installed, which alone does not confirm active root access on this device."
                )
                else -> Triple(
                    RootDetectionState.NOT_DETECTED,
                    "Root Not Detected",
                    "No su binary, root manager package, or active root access was detected during passive inspection."
                )
            }

            RootStatusInfo(
                state = state,
                headline = headline,
                explanation = explanation,
                suBinaryFound = suFound,
                suBinaryPaths = suPaths,
                magiskInstalled = magiskInstalled,
                kernelSuInstalled = kernelSuInstalled,
                aPatchInstalled = aPatchInstalled,
                installedManagers = managers,
                rootAccessVerified = verifiedRootAccess,
                testKeysDetected = testKeys,
                busyBoxFound = busyBoxFound,
                checkNotes = notes
            )
        } catch (t: Throwable) {
            RootStatusInfo(
                state = RootDetectionState.UNKNOWN,
                headline = "Root Status Unknown",
                explanation = "Could not complete root environment inspection: ${t.message ?: "restricted access"}.",
                suBinaryFound = false,
                suBinaryPaths = emptyList(),
                magiskInstalled = false,
                kernelSuInstalled = false,
                aPatchInstalled = false,
                installedManagers = emptyList(),
                rootAccessVerified = null,
                testKeysDetected = false,
                busyBoxFound = false,
                checkNotes = listOf("Inspection interrupted by platform restriction.")
            )
        }
    }

    private fun findSuBinaries(): List<String> {
        val candidates = LinkedHashSet<String>()
        candidates.addAll(standardSuLocations)
        System.getenv("PATH")?.split(':')?.forEach { dir ->
            if (dir.isNotBlank()) {
                candidates.add("${dir.trimEnd('/')}/su")
            }
        }
        return candidates.filter { path ->
            runCatching {
                val file = File(path)
                file.exists() && file.isFile
            }.getOrDefault(false)
        }
    }

    @Suppress("DEPRECATION")
    private fun findInstalledManagers(): List<RootManagerMatch> {
        val pm = context.packageManager
        val found = mutableListOf<RootManagerMatch>()
        for ((label, pkg) in knownRootManagers) {
            try {
                val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0))
                } else {
                    pm.getPackageInfo(pkg, 0)
                }
                found.add(
                    RootManagerMatch(
                        name = label,
                        packageName = pkg,
                        versionName = info.versionName
                    )
                )
            } catch (_: PackageManager.NameNotFoundException) {
                // Not installed
            } catch (_: Throwable) {
                // Package query restricted
            }
        }
        return found
    }
}
