package com.example.data.adb

import android.content.Context
import android.os.Build
import android.provider.Settings
import com.example.model.AdbInfo
import com.example.model.SpecRow
import com.example.util.SystemPropertyReader

class AdbInfoCollector(private val context: Context) {

    fun collect(): AdbInfo {
        val resolver = context.contentResolver
        val restrictionNotes = mutableListOf<String>()

        val devOptionsEnabled = try {
            Settings.Global.getInt(resolver, Settings.Global.DEVELOPMENT_SETTINGS_ENABLED, 0) == 1
        } catch (_: Throwable) {
            restrictionNotes.add("Developer Options setting could not be read.")
            null
        }

        val usbDebuggingEnabled = try {
            Settings.Global.getInt(resolver, Settings.Global.ADB_ENABLED, 0) == 1
        } catch (_: Throwable) {
            restrictionNotes.add("USB Debugging setting could not be read.")
            null
        }

        val wirelessDebuggingEnabled = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                // "adb_wifi_enabled" is stored in Settings.Global on Android 11+, though OEMs may restrict it
                val raw = Settings.Global.getInt(resolver, "adb_wifi_enabled")
                raw == 1
            } catch (_: Settings.SettingNotFoundException) {
                false
            } catch (_: SecurityException) {
                restrictionNotes.add("Wireless Debugging state is restricted by Android security policy on this device.")
                null
            } catch (_: Throwable) {
                null
            }
        } else {
            restrictionNotes.add("Native Wireless Debugging requires Android 11 (API 30) or higher.")
            null
        }

        val propertyDefs = listOf(
            "persist.sys.usb.config" to "USB Configuration",
            "sys.usb.state" to "Active USB State",
            "service.adb.tcp.port" to "ADB TCP Port",
            "ro.adb.secure" to "ADB Authentication Required",
            "ro.debuggable" to "Build Debuggable Flag",
            "init.svc.adbd" to "adbd Daemon State"
        )

        var restrictedPropsCount = 0
        val properties = propertyDefs.map { (key, label) ->
            val raw = SystemPropertyReader.get(key)
            if (raw == null) {
                restrictedPropsCount++
                SpecRow(
                    label = label,
                    value = "Restricted / Unavailable",
                    isMonospace = true,
                    note = key
                )
            } else {
                val formatted = when (key) {
                    "ro.adb.secure" -> if (raw == "1") "Enabled (1)" else "Disabled ($raw)"
                    "ro.debuggable" -> if (raw == "1") "Debuggable (1)" else "User Build (0)"
                    else -> raw
                }
                SpecRow(
                    label = label,
                    value = formatted,
                    isMonospace = true,
                    note = key
                )
            }
        }

        if (restrictedPropsCount > 0) {
            restrictionNotes.add(
                "Android SELinux policies restrict untrusted apps from reading $restrictedPropsCount of ${propertyDefs.size} ADB system properties."
            )
        }

        return AdbInfo(
            usbDebuggingEnabled = usbDebuggingEnabled,
            wirelessDebuggingEnabled = wirelessDebuggingEnabled,
            developerOptionsEnabled = devOptionsEnabled,
            adbProperties = properties,
            restrictionNotes = restrictionNotes
        )
    }
}
