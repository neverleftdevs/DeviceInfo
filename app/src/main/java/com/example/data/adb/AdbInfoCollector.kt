package com.example.data.adb

import android.content.Context
import android.provider.Settings
import com.example.model.AdbAuthorizationState
import com.example.model.AdbInfo
import com.example.model.SpecRow
import com.example.util.AccessStatusToneMapper
import com.example.util.SystemPropertyReader

class AdbInfoCollector(
    private val context: Context,
    private val settingsReader: GlobalSettingsReader = SystemGlobalSettingsReader(context),
    private val propertyReader: (String) -> String? = { key -> SystemPropertyReader.get(key) }
) {

    interface GlobalSettingsReader {
        fun getDevelopmentSettingsEnabled(): Boolean?
        fun getUsbDebuggingEnabled(): Boolean?
    }

    class SystemGlobalSettingsReader(private val context: Context) : GlobalSettingsReader {
        override fun getDevelopmentSettingsEnabled(): Boolean? = try {
            Settings.Global.getInt(
                context.contentResolver,
                Settings.Global.DEVELOPMENT_SETTINGS_ENABLED,
                0
            ) == 1
        } catch (_: Throwable) {
            null
        }

        override fun getUsbDebuggingEnabled(): Boolean? = try {
            Settings.Global.getInt(
                context.contentResolver,
                Settings.Global.ADB_ENABLED,
                0
            ) == 1
        } catch (_: Throwable) {
            null
        }
    }

    fun collect(): AdbInfo {
        val restrictionNotes = mutableListOf<String>()

        val devOptionsEnabled = settingsReader.getDevelopmentSettingsEnabled().also {
            if (it == null) {
                restrictionNotes.add("Developer Options setting could not be read.")
            }
        }

        val usbDebuggingEnabled = settingsReader.getUsbDebuggingEnabled().also {
            if (it == null) {
                restrictionNotes.add("USB Debugging setting could not be read.")
            }
        }

        val propertyDefs = listOf(
            "persist.sys.usb.config" to "USB Configuration",
            "sys.usb.state" to "Active USB State",
            "ro.adb.secure" to "ADB Authentication Required",
            "ro.debuggable" to "Build Debuggable Flag",
            "init.svc.adbd" to "adbd Daemon State"
        )

        val rawValues = mutableMapOf<String, String?>()
        var restrictedPropsCount = 0
        val properties = propertyDefs.map { (key, label) ->
            val raw = propertyReader(key)
            rawValues[key] = raw
            if (raw == null) {
                restrictedPropsCount++
                val restrictedNote = when (key) {
                    "ro.adb.secure" -> "$key (Restricted; standard Android builds require user RSA approval)"
                    else -> key
                }
                SpecRow(
                    label = label,
                    value = "Restricted / Unavailable",
                    isMonospace = true,
                    note = restrictedNote
                )
            } else {
                formatPropertyRow(key = key, label = label, raw = raw)
            }
        }

        if (restrictedPropsCount > 0) {
            restrictionNotes.add(
                "Android SELinux policies restrict standard apps from reading $restrictedPropsCount of ${propertyDefs.size} ADB system properties."
            )
        }

        restrictionNotes.add(
            "Standard Android apps cannot inspect active USB ADB client sessions or RSA keys (/data/misc/adb/adb_keys). The USB debugging toggle does not prove a computer is connected or authorized."
        )

        val authorizationState = resolveAuthorizationState(
            usbDebuggingEnabled = usbDebuggingEnabled,
            sysUsbState = rawValues["sys.usb.state"],
            adbdState = rawValues["init.svc.adbd"]
        )

        val (statusHeadline, statusExplanation, usbConnectionSummary) = when (authorizationState) {
            AdbAuthorizationState.AUTHORIZED -> Triple(
                "Authorized",
                "USB debugging is enabled and an authorized ADB connection is active.",
                "Authorized & Connected"
            )
            AdbAuthorizationState.DISABLED -> Triple(
                "Debugging Off",
                "USB debugging is turned off. No wired ADB computer connection can be established until USB debugging is enabled in Developer options.",
                "Inactive (USB Debugging Off)"
            )
            AdbAuthorizationState.ENABLED_NOT_AUTHORIZED -> Triple(
                "Not Authorized",
                "USB debugging is enabled, but no authorized ADB USB session is active (no active ADB USB interface or adbd is stopped).",
                "Not Connected / Not Authorized"
            )
            AdbAuthorizationState.ENABLED_AUTHORIZATION_RESTRICTED -> Triple(
                "Auth Unverified",
                "USB debugging is enabled, so the device can accept a wired ADB connection once you approve the host RSA prompt. Android restricts standard apps from verifying whether a computer is authorized.",
                "Restricted (RSA Approval Managed by Android)"
            )
            AdbAuthorizationState.RESTRICTED -> Triple(
                "Restricted",
                "USB debugging settings are restricted on this device. Connection and authorization states cannot be verified.",
                "Restricted (Setting Unreadable)"
            )
            AdbAuthorizationState.UNKNOWN -> Triple(
                "Unknown",
                "USB debugging state could not be determined.",
                "Unknown"
            )
        }

        return AdbInfo(
            usbDebuggingEnabled = usbDebuggingEnabled,
            developerOptionsEnabled = devOptionsEnabled,
            authorizationState = authorizationState,
            statusHeadline = statusHeadline,
            statusTone = AccessStatusToneMapper.mapAdbTone(authorizationState),
            statusExplanation = statusExplanation,
            usbConnectionSummary = usbConnectionSummary,
            adbProperties = properties,
            restrictionNotes = restrictionNotes
        )
    }

    private fun resolveAuthorizationState(
        usbDebuggingEnabled: Boolean?,
        sysUsbState: String?,
        adbdState: String?
    ): AdbAuthorizationState = when (usbDebuggingEnabled) {
        false -> AdbAuthorizationState.DISABLED
        null -> AdbAuthorizationState.RESTRICTED
        true -> {
            val adbdStopped = adbdState?.trim()?.equals("stopped", ignoreCase = true) == true
            val usbHasNoAdb = sysUsbState != null &&
                sysUsbState.split(',').none { it.trim().equals("adb", ignoreCase = true) }
            if (adbdStopped || usbHasNoAdb) {
                AdbAuthorizationState.ENABLED_NOT_AUTHORIZED
            } else {
                AdbAuthorizationState.ENABLED_AUTHORIZATION_RESTRICTED
            }
        }
    }

    private fun formatPropertyRow(key: String, label: String, raw: String): SpecRow {
        return when (key) {
            "ro.adb.secure" -> {
                val (value, note) = when (raw.trim()) {
                    "1" -> "Required (1)" to "$key — User must confirm host RSA fingerprint prompt before ADB access"
                    "0" -> "Disabled (0)" to "$key — Unsecured debug property (RSA prompt bypassed)"
                    else -> raw to key
                }
                SpecRow(
                    label = label,
                    value = value,
                    isMonospace = true,
                    note = note
                )
            }
            "ro.debuggable" -> SpecRow(
                label = label,
                value = if (raw.trim() == "1") "Debuggable (1)" else "User Build (0)",
                isMonospace = true,
                note = key
            )
            "sys.usb.state" -> SpecRow(
                label = label,
                value = raw,
                isMonospace = true,
                note = "$key — USB gadget mode only; does not confirm RSA authorization"
            )
            "init.svc.adbd" -> SpecRow(
                label = label,
                value = raw,
                isMonospace = true,
                note = "$key — Daemon process state only; does not indicate connected host"
            )
            else -> SpecRow(
                label = label,
                value = raw,
                isMonospace = true,
                note = key
            )
        }
    }
}
