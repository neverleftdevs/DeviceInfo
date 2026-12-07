package com.example.data.shizuku

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.example.model.ShizukuConnectionState
import com.example.model.ShizukuStatusInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import rikka.shizuku.Shizuku

/**
 * Integrates the official Shizuku Android API (dev.rikka.shizuku:api).
 * Observes binder lifecycle and permission results without starting or modifying Shizuku automatically.
 */
class ShizukuMonitor(private val context: Context) {

    companion object {
        const val SHIZUKU_PACKAGE_NAME = "moe.shizuku.privileged.api"
        private const val REQUEST_CODE_SHIZUKU = 4102
    }

    private val _statusFlow = MutableStateFlow(collectSnapshot())
    val statusFlow: StateFlow<ShizukuStatusInfo> = _statusFlow.asStateFlow()

    private val binderReceivedListener = Shizuku.OnBinderReceivedListener {
        refresh()
    }

    private val binderDeadListener = Shizuku.OnBinderDeadListener {
        refresh()
    }

    private val permissionResultListener =
        Shizuku.OnRequestPermissionResultListener { requestCode, _ ->
            if (requestCode == REQUEST_CODE_SHIZUKU) {
                refresh()
            }
        }

    private var registered = false

    fun startListening() {
        if (registered) return
        try {
            Shizuku.addBinderReceivedListenerSticky(binderReceivedListener)
            Shizuku.addBinderDeadListener(binderDeadListener)
            Shizuku.addRequestPermissionResultListener(permissionResultListener)
            registered = true
        } catch (_: Throwable) {
            // Shizuku provider unavailable; keep graceful status
        }
        refresh()
    }

    fun stopListening() {
        if (!registered) return
        try {
            Shizuku.removeBinderReceivedListener(binderReceivedListener)
            Shizuku.removeBinderDeadListener(binderDeadListener)
            Shizuku.removeRequestPermissionResultListener(permissionResultListener)
        } catch (_: Throwable) {
            // Ignore cleanup issues
        }
        registered = false
    }

    fun refresh(): ShizukuStatusInfo {
        return collectSnapshot().also { _statusFlow.value = it }
    }

    /**
     * Explicit user-initiated Shizuku permission request.
     * Returns true if the request prompt was dispatched.
     */
    fun requestPermission(): Boolean {
        return try {
            if (!Shizuku.pingBinder()) return false
            if (Shizuku.isPreV11()) return false
            if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
                refresh()
                return true
            }
            Shizuku.requestPermission(REQUEST_CODE_SHIZUKU)
            true
        } catch (_: Throwable) {
            refresh()
            false
        }
    }

    @Suppress("DEPRECATION")
    private fun collectSnapshot(): ShizukuStatusInfo {
        return try {
            val installedVersion = try {
                val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    context.packageManager.getPackageInfo(
                        SHIZUKU_PACKAGE_NAME,
                        PackageManager.PackageInfoFlags.of(0)
                    )
                } else {
                    context.packageManager.getPackageInfo(SHIZUKU_PACKAGE_NAME, 0)
                }
                info.versionName ?: "Installed"
            } catch (_: Throwable) {
                null
            }
            val isInstalled = installedVersion != null

            val binderAlive = runCatching { Shizuku.pingBinder() }.getOrDefault(false)
            val apiVersion = if (binderAlive) runCatching { Shizuku.getVersion() }.getOrNull() else null
            val isPreV11 = if (binderAlive) runCatching { Shizuku.isPreV11() }.getOrDefault(false) else false
            val permissionGranted = if (binderAlive && !isPreV11) {
                runCatching {
                    Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
                }.getOrNull()
            } else null

            val (state, headline, explanation) = when {
                binderAlive && permissionGranted == true -> Triple(
                    ShizukuConnectionState.AUTHORIZED_AND_ACCESSIBLE,
                    "Authorized & Accessible",
                    "Shizuku service is running, binder is reachable, and DeviceInfo has been granted permission."
                )
                binderAlive && isPreV11 -> Triple(
                    ShizukuConnectionState.UNAVAILABLE,
                    "Unsupported Shizuku Version",
                    "Shizuku binder responded, but this version is older than API v11 and requires updating."
                )
                binderAlive -> Triple(
                    ShizukuConnectionState.RUNNING_UNAUTHORIZED,
                    "Running (Not Authorized)",
                    "Shizuku service is active and binder is reachable, but DeviceInfo has not been authorized yet."
                )
                isInstalled -> Triple(
                    ShizukuConnectionState.INSTALLED_NOT_RUNNING,
                    "Installed (Not Running)",
                    "Shizuku is installed on this device, but its privileged service is currently stopped. DeviceInfo does not start it automatically."
                )
                else -> Triple(
                    ShizukuConnectionState.NOT_INSTALLED,
                    "Not Installed",
                    "Shizuku is not installed and no active Shizuku/Sui binder service was found."
                )
            }

            ShizukuStatusInfo(
                state = state,
                headline = headline,
                explanation = explanation,
                isInstalled = isInstalled,
                installedVersion = installedVersion,
                isServiceRunning = binderAlive,
                apiVersion = apiVersion,
                permissionGranted = permissionGranted,
                binderAccessible = binderAlive,
                isPreV11 = isPreV11
            )
        } catch (t: Throwable) {
            ShizukuStatusInfo(
                state = ShizukuConnectionState.UNAVAILABLE,
                headline = "Shizuku Unavailable",
                explanation = "Shizuku API inspection could not complete: ${t.message ?: "service unavailable"}.",
                isInstalled = false,
                installedVersion = null,
                isServiceRunning = false,
                apiVersion = null,
                permissionGranted = null,
                binderAccessible = false,
                isPreV11 = false
            )
        }
    }
}
