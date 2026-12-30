package com.example.data.root

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.example.model.RootDetectionState
import com.example.model.RootManagerMatch
import com.example.model.RootStatusInfo
import com.example.util.ProcessUtils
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
 * 3. Clearly separates root access availability from root manager detection.
 * 4. When multiple root managers are installed, identifies only the active root management
 *    solution when reliable evidence exists and never lists or arbitrarily picks a manager.
 */
class RootDetector(private val context: Context) {

    private data class VerifiedRootState(
        val granted: Boolean,
        val suVersionOutput: String?
    )

    @Volatile
    private var verifiedRootState: VerifiedRootState? = null

    @Volatile
    private var cachedPassiveEnv: PassiveRootEnvironment? = null

    private data class PassiveRootEnvironment(
        val suPaths: List<String>,
        val busyBoxFound: Boolean,
        val managers: List<RootManagerMatch>,
        val magiskMarkerPresent: Boolean,
        val kernelSuMarkerPresent: Boolean,
        val aPatchMarkerPresent: Boolean
    )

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

    fun invalidateCache() {
        cachedPassiveEnv = null
    }

    fun detectPassive(forceRefresh: Boolean = false): RootStatusInfo {
        val state = verifiedRootState
        return evaluateStatus(
            verifiedRootAccess = state?.granted,
            suVersionOutput = state?.suVersionOutput,
            forceRefresh = forceRefresh
        )
    }

    /**
     * Must ONLY be called after explicit user action (e.g. tapping "Verify Root Access").
     * Invokes `su -c id` with a strict timeout to check if uid=0 access is actually granted,
     * and if granted queries `su -v` to help identify the active root implementation.
     */
    suspend fun verifyRootAccessExplicitly(): RootStatusInfo = withContext(Dispatchers.IO) {
        val granted = try {
            val process = ProcessBuilder("su", "-c", "id")
                .redirectErrorStream(true)
                .start()
            val finished = ProcessUtils.waitForCompat(process, 4, TimeUnit.SECONDS)
            if (!finished) {
                runCatching { process.inputStream.close() }
                ProcessUtils.destroyForciblyCompat(process)
                false
            } else {
                val output = process.inputStream.bufferedReader().use { it.readText() }
                process.exitValue() == 0 && output.contains("uid=0")
            }
        } catch (_: Throwable) {
            false
        }
        val suVersion = if (granted) querySuVersion() else null
        verifiedRootState = VerifiedRootState(granted = granted, suVersionOutput = suVersion)
        evaluateStatus(
            verifiedRootAccess = granted,
            suVersionOutput = suVersion,
            forceRefresh = true
        )
    }

    private fun querySuVersion(): String? = runCatching {
        val process = ProcessBuilder("su", "-v")
            .redirectErrorStream(true)
            .start()
        val finished = ProcessUtils.waitForCompat(process, 2, TimeUnit.SECONDS)
        if (!finished) {
            runCatching { process.inputStream.close() }
            ProcessUtils.destroyForciblyCompat(process)
            null
        } else {
            val output = process.inputStream.bufferedReader().use { it.readText().trim() }
            if (process.exitValue() == 0 && output.isNotEmpty()) output else null
        }
    }.getOrNull()

    private fun readPassiveEnvironment(forceRefresh: Boolean): PassiveRootEnvironment {
        if (!forceRefresh) {
            cachedPassiveEnv?.let { return it }
        }
        val suPaths = findSuBinaries()
        val busyBoxFound = busyBoxLocations.any { path ->
            runCatching { File(path).exists() }.getOrDefault(false)
        }
        val managers = findInstalledManagers()
        return PassiveRootEnvironment(
            suPaths = suPaths,
            busyBoxFound = busyBoxFound,
            managers = managers,
            magiskMarkerPresent = hasAnyExistingPath(MAGISK_MARKER_PATHS),
            kernelSuMarkerPresent = hasAnyExistingPath(KERNELSU_MARKER_PATHS),
            aPatchMarkerPresent = hasAnyExistingPath(APATCH_MARKER_PATHS)
        ).also { cachedPassiveEnv = it }
    }

    private fun evaluateStatus(
        verifiedRootAccess: Boolean?,
        suVersionOutput: String?,
        forceRefresh: Boolean = false
    ): RootStatusInfo {
        return try {
            val env = readPassiveEnvironment(forceRefresh)
            val suPaths = env.suPaths
            val suFound = suPaths.isNotEmpty()
            val busyBoxFound = env.busyBoxFound
            val managers = env.managers
            val magiskInstalled = managers.any { canonicalManagerName(it) == MANAGER_MAGISK }
            val kernelSuInstalled = managers.any { canonicalManagerName(it) == MANAGER_KERNELSU }
            val aPatchInstalled = managers.any { canonicalManagerName(it) == MANAGER_APATCH }

            val evidence = ActiveRootEvidence(
                suVersionOutput = suVersionOutput,
                suBinaryPaths = suPaths,
                magiskMarkerPresent = env.magiskMarkerPresent,
                kernelSuMarkerPresent = env.kernelSuMarkerPresent,
                aPatchMarkerPresent = env.aPatchMarkerPresent
            )
            val resolvedManager = resolveRootManager(managers, evidence)
            val installedSupportedFamilies = managers.mapNotNull(::canonicalManagerName).toSet()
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
            if (installedSupportedFamilies.size > 1 && resolvedManager == MANAGER_NOT_DETECTED) {
                notes.add("Multiple root manager packages were found, and the active root management solution could not be reliably determined.")
            } else if (resolvedManager != MANAGER_NOT_DETECTED && !suFound && verifiedRootAccess != true) {
                notes.add("Root manager detected, but no su binary is visible to unprivileged apps (e.g., DenyList, unpatched boot image, or KernelSU default hide).")
            }

            val (state, headline, explanation) = when {
                verifiedRootAccess == true -> Triple(
                    RootDetectionState.ROOT_ACCESS_AVAILABLE,
                    "Root Access Available",
                    "Superuser (uid=0) access was explicitly verified and granted to Bonnet."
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
                detectedRootManager = resolvedManager,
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
                detectedRootManager = MANAGER_NOT_DETECTED,
                installedManagers = emptyList(),
                rootAccessVerified = null,
                testKeysDetected = false,
                busyBoxFound = false,
                checkNotes = listOf("Inspection interrupted by platform restriction.")
            )
        }
    }

    private fun hasAnyExistingPath(paths: List<String>): Boolean = paths.any { path ->
        runCatching { File(path).exists() }.getOrDefault(false)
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

    data class ActiveRootEvidence(
        val suVersionOutput: String? = null,
        val suBinaryPaths: List<String> = emptyList(),
        val magiskMarkerPresent: Boolean = false,
        val kernelSuMarkerPresent: Boolean = false,
        val aPatchMarkerPresent: Boolean = false
    )

    companion object {
        const val MANAGER_MAGISK = "Magisk"
        const val MANAGER_KERNELSU = "KernelSU"
        const val MANAGER_APATCH = "APatch"
        const val MANAGER_NOT_DETECTED = "Not Detected"

        private val MAGISK_MARKER_PATHS = listOf(
            "/sbin/.magisk",
            "/debug_ramdisk/.magisk",
            "/dev/.magisk",
            "/data/adb/magisk",
            "/data/adb/magisk.db"
        )

        private val KERNELSU_MARKER_PATHS = listOf(
            "/sys/kernel/ksu",
            "/sys/module/kernelsu",
            "/data/adb/ksu",
            "/data/adb/ksud"
        )

        private val APATCH_MARKER_PATHS = listOf(
            "/data/adb/ap",
            "/data/adb/apd",
            "/data/adb/apatch"
        )

        fun canonicalManagerName(match: RootManagerMatch): String? = when {
            match.packageName in setOf(
                "com.topjohnwu.magisk",
                "io.github.vvb2060.magisk",
                "io.github.huskydg.magisk"
            ) || match.name.contains("Magisk", ignoreCase = true) -> MANAGER_MAGISK

            match.packageName in setOf(
                "me.weishu.kernelsu",
                "com.rifsxd.ksunext"
            ) || match.name.contains("KernelSU", ignoreCase = true) -> MANAGER_KERNELSU

            match.packageName == "me.bmax.apatch" ||
                match.name.contains("APatch", ignoreCase = true) -> MANAGER_APATCH

            else -> null
        }

        fun identifyActiveManagerFromSuVersion(suVersionOutput: String?): String? {
            val normalized = suVersionOutput?.trim()?.uppercase().orEmpty()
            if (normalized.isEmpty()) return null
            return when {
                normalized.contains("MAGISK") -> MANAGER_MAGISK
                normalized.contains("KERNELSU") || normalized.contains("KSU") -> MANAGER_KERNELSU
                normalized.contains("APATCH") || normalized.contains("KERNELPATCH") -> MANAGER_APATCH
                else -> null
            }
        }

        fun resolveRootManager(
            installedManagers: List<RootManagerMatch>,
            evidence: ActiveRootEvidence
        ): String {
            identifyActiveManagerFromSuVersion(evidence.suVersionOutput)?.let { activeFromSu ->
                return activeFromSu
            }

            val installedFamilies = installedManagers.mapNotNull(::canonicalManagerName).toSet()
            if (installedFamilies.isEmpty()) {
                return MANAGER_NOT_DETECTED
            }
            if (installedFamilies.size == 1) {
                return installedFamilies.first()
            }

            // Multiple supported managers detected: only report one if passive evidence
            // uniquely identifies it as the active root management solution.
            val magiskActive = evidence.magiskMarkerPresent ||
                evidence.suBinaryPaths.any { it.contains("magisk", ignoreCase = true) }
            val kernelSuActive = evidence.kernelSuMarkerPresent ||
                evidence.suBinaryPaths.any {
                    it.contains("kernelsu", ignoreCase = true) || it.contains("ksu", ignoreCase = true)
                }
            val aPatchActive = evidence.aPatchMarkerPresent ||
                evidence.suBinaryPaths.any {
                    it.contains("apatch", ignoreCase = true) || it.contains("/adb/ap", ignoreCase = true)
                }

            val activeInstalledMatches = buildSet {
                if (MANAGER_MAGISK in installedFamilies && magiskActive) add(MANAGER_MAGISK)
                if (MANAGER_KERNELSU in installedFamilies && kernelSuActive) add(MANAGER_KERNELSU)
                if (MANAGER_APATCH in installedFamilies && aPatchActive) add(MANAGER_APATCH)
            }

            return if (activeInstalledMatches.size == 1) {
                activeInstalledMatches.first()
            } else {
                MANAGER_NOT_DETECTED
            }
        }
    }
}
