package com.example.data.system

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import com.example.model.SpecRow
import com.example.model.SystemCategory
import com.example.model.SystemInfo
import com.example.util.SystemPropertyReader
import java.io.File
import java.util.Locale
import java.util.TimeZone

class SystemInfoCollector(private val context: Context) {

    @Volatile
    private var cachedSystemInfo: SystemInfo? = null

    @Volatile
    private var cachedDeviceName: String? = null

    internal fun peekCachedSystemInfo(): SystemInfo? = cachedSystemInfo

    internal fun peekCachedDeviceName(): String? = cachedDeviceName

    fun invalidateDeviceNameCache() {
        cachedDeviceName = null
    }

    fun collect(forceRefresh: Boolean = false): SystemInfo {
        if (!forceRefresh) {
            cachedSystemInfo?.let { return it }
        } else {
            cachedDeviceName = null
        }
        return readSystemInfo().also { cachedSystemInfo = it }
    }

    fun readDeviceName(forceRefresh: Boolean = false): String {
        if (!forceRefresh) {
            cachedDeviceName?.let { return it }
        }
        val globalName = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N_MR1) {
            try {
                Settings.Global.getString(context.contentResolver, Settings.Global.DEVICE_NAME)
            } catch (_: Throwable) {
                null
            }
        } else {
            null
        }
        return (globalName?.takeIf { it.isNotBlank() }
            ?: Build.MODEL.takeIf { it.isNotBlank() }
            ?: Build.DEVICE).also { cachedDeviceName = it }
    }

    private fun readSystemInfo(): SystemInfo {
        val androidVersion = Build.VERSION.RELEASE
        val apiLevel = Build.VERSION.SDK_INT
        val codename = androidVersionCodename(apiLevel)
        val buildId = Build.ID
        val buildDisplay = Build.DISPLAY
        val buildFingerprint = Build.FINGERPRINT
        val securityPatch = Build.VERSION.SECURITY_PATCH.ifBlank { "Unavailable" }
        val kernelVersion = readKernelVersion()
        val bootloader = Build.BOOTLOADER.takeIf { it.isNotBlank() && it != Build.UNKNOWN } ?: "Unavailable"
        val architecture = System.getProperty("os.arch")
            ?: Build.SUPPORTED_ABIS.firstOrNull()
            ?: "Unavailable"
        val manufacturer = normalizeVendorCasing(Build.MANUFACTURER.replaceFirstChar { it.uppercase() })
        val brand = normalizeVendorCasing(Build.BRAND.replaceFirstChar { it.uppercase() })
        val model = Build.MODEL
        val device = Build.DEVICE
        val product = Build.PRODUCT
        val hardware = normalizeVendorCasing(Build.HARDWARE)
        val board = Build.BOARD
        val abis = Build.SUPPORTED_ABIS?.toList().orEmpty()
        val playServicesVersion = getPackageVersion("com.google.android.gms")
        val playStoreVersion = getPackageVersion("com.android.vending")
        val baseband = Build.getRadioVersion()
            ?.takeIf { it.isNotBlank() }
            ?.split(',')
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            ?.distinct()
            ?.joinToString(", ")
            ?.takeIf { it.isNotBlank() }
            ?: "Unavailable"
        val vmName = System.getProperty("java.vm.name") ?: "ART"
        val vmVersion = System.getProperty("java.vm.version")
        val javaVm = buildString {
            append(vmName)
            if (vmVersion != null) append(" $vmVersion")
            if (vmName.equals("Dalvik", ignoreCase = true)) {
                append(" (ART)")
            }
        }
        val trebleEnabled = SystemPropertyReader.get("ro.treble.enabled")
        val seamlessAb = SystemPropertyReader.get("ro.build.ab_update")
        val selinuxStatus = readSeLinuxStatus()
        val verifiedBootState = SystemPropertyReader.get("ro.boot.verifiedbootstate")
        val flashLocked = SystemPropertyReader.get("ro.boot.flash.locked")

        val categories = listOf(
            SystemCategory(
                id = "os_build",
                title = "Operating System & Build",
                subtitle = "Android $androidVersion (API $apiLevel)",
                items = listOf(
                    SpecRow("Android Version", "$androidVersion ($codename)"),
                    SpecRow("API Level", apiLevel.toString(), isMonospace = true),
                    SpecRow("Security Patch Level", securityPatch, isMonospace = true),
                    SpecRow("Build ID", buildId, isMonospace = true),
                    SpecRow("Build Display", buildDisplay, isMonospace = true),
                    SpecRow("Build Type & Tags", "${Build.TYPE} / ${Build.TAGS}", isMonospace = true),
                    SpecRow("Build Fingerprint", buildFingerprint, isMonospace = true),
                    SpecRow("Java / ART Runtime", javaVm, isMonospace = true)
                )
            ),
            SystemCategory(
                id = "device_identity",
                title = "Device Identity & Architecture",
                subtitle = "$manufacturer $model",
                items = listOf(
                    SpecRow("Device Name", readDeviceName()),
                    SpecRow("Manufacturer", manufacturer),
                    SpecRow("Brand", brand),
                    SpecRow("Model", model),
                    SpecRow("Device Codename", device, isMonospace = true),
                    SpecRow("Product", product, isMonospace = true),
                    SpecRow("Hardware Name", hardware, isMonospace = true),
                    SpecRow("Board", board, isMonospace = true),
                    SpecRow("System Architecture", architecture, isMonospace = true),
                    SpecRow(
                        "Supported CPU ABIs",
                        abis.joinToString(", ").ifBlank { "Unavailable" },
                        isMonospace = true
                    )
                )
            ),
            SystemCategory(
                id = "kernel_boot",
                title = "Kernel, Bootloader & Platform",
                subtitle = if (bootloader == "Unavailable") {
                    val lockLabel = when (flashLocked) {
                        "1" -> "Locked"
                        "0" -> "Unlocked"
                        else -> "Bootloader"
                    }
                    val vbLabel = verifiedBootState?.uppercase(Locale.US) ?: "Restricted"
                    "$lockLabel · Verified Boot: $vbLabel"
                } else {
                    "Bootloader $bootloader"
                },
                items = listOf(
                    SpecRow("Kernel Version", kernelVersion, isMonospace = true),
                    SpecRow("Bootloader", bootloader, isMonospace = true),
                    SpecRow("Baseband / Radio", baseband, isMonospace = true),
                    SpecRow(
                        "Verified Boot State",
                        verifiedBootState?.uppercase(Locale.US) ?: "Restricted / Unavailable",
                        isMonospace = true,
                        note = if (verifiedBootState == null) "System property restricted by Android SELinux" else null
                    ),
                    SpecRow(
                        "Bootloader Lock Property",
                        when (flashLocked) {
                            "1" -> "Locked (1)"
                            "0" -> "Unlocked (0)"
                            else -> "Restricted / Unavailable"
                        },
                        isMonospace = true
                    ),
                    SpecRow("SELinux Status", selinuxStatus),
                    SpecRow(
                        "Project Treble",
                        when (trebleEnabled) {
                            "true" -> "Supported"
                            "false" -> "Not Supported"
                            else -> "Unavailable"
                        }
                    ),
                    SpecRow(
                        "Seamless A/B Updates",
                        when (seamlessAb) {
                            "true" -> "Supported"
                            "false" -> "Not Supported"
                            else -> "Unavailable"
                        }
                    )
                )
            ),
            SystemCategory(
                id = "google_services",
                title = "Google Services & Environment",
                subtitle = playServicesVersion?.substringBefore(" (")?.let { "Play Services $it" }
                    ?: "Play Services not detected",
                items = listOf(
                    SpecRow(
                        "Google Play Services",
                        playServicesVersion ?: "Not Installed / Unavailable",
                        isMonospace = playServicesVersion != null
                    ),
                    SpecRow(
                        "Google Play Store",
                        playStoreVersion ?: "Not Installed / Unavailable",
                        isMonospace = playStoreVersion != null
                    ),
                    SpecRow("System Locale", Locale.getDefault().toLanguageTag(), isMonospace = true),
                    SpecRow("Time Zone", TimeZone.getDefault().id, isMonospace = true)
                )
            )
        )

        return SystemInfo(
            androidVersion = androidVersion,
            apiLevel = apiLevel,
            buildId = buildId,
            buildFingerprint = buildFingerprint,
            kernelVersion = kernelVersion,
            securityPatchLevel = securityPatch,
            bootloader = bootloader,
            architecture = architecture,
            manufacturer = manufacturer,
            model = model,
            hardwareName = hardware,
            supportedAbis = abis,
            playServicesVersion = playServicesVersion,
            categories = categories
        )
    }

    private fun readKernelVersion(): String {
        val osVersion = System.getProperty("os.version")?.trim()
        val procVersion = try {
            File("/proc/version").readText().trim().takeIf { it.isNotEmpty() }
        } catch (_: Throwable) {
            null
        }
        return when {
            !procVersion.isNullOrBlank() -> procVersion
            !osVersion.isNullOrBlank() -> osVersion
            else -> "Unavailable"
        }
    }

    private fun readSeLinuxStatus(): String {
        try {
            return when (File("/sys/fs/selinux/enforce").readText().trim()) {
                "1" -> "Enforcing"
                "0" -> "Permissive"
                else -> "Unknown"
            }
        } catch (_: Throwable) {
            // Expected on Android 8+ where SELinux restricts direct sysfs reads for untrusted apps
        }
        val prop = SystemPropertyReader.get("ro.boot.selinux")
        return when (prop?.lowercase(Locale.US)) {
            "enforcing" -> "Enforcing"
            "permissive" -> "Permissive"
            "disabled" -> "Disabled"
            else -> "Restricted by Android (Enforcing by default)"
        }
    }

    @Suppress("DEPRECATION")
    private fun getPackageVersion(packageName: String): String? {
        return try {
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    packageName,
                    PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                context.packageManager.getPackageInfo(packageName, 0)
            }
            val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                info.longVersionCode
            } else {
                info.versionCode.toLong()
            }
            val vName = info.versionName ?: "Unknown"
            "$vName ($code)"
        } catch (_: Throwable) {
            null
        }
    }

    private fun androidVersionCodename(api: Int): String = when (api) {
        26 -> "Oreo"
        27 -> "Oreo 8.1"
        28 -> "Pie"
        29 -> "Android 10"
        30 -> "Android 11"
        31 -> "Android 12"
        32 -> "Android 12L"
        33 -> "Tiramisu"
        34 -> "Upside Down Cake"
        35 -> "Vanilla Ice Cream"
        36 -> "Baklava"
        else -> "API $api"
    }

    private fun normalizeVendorCasing(raw: String): String {
        return raw
            .replace(Regex("(?i)\\bmediatek\\b"), "MediaTek")
            .replace(Regex("(?i)\\boplus\\b"), "OPLUS")
    }
}
