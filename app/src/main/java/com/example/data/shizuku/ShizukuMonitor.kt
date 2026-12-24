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
import rikka.sui.Sui

/**
 * Integrates the official Shizuku Android API (dev.rikka.shizuku:api & provider).
 *
 * Works with official Shizuku (RikkaApps), compatible Shizuku API forks, and Sui.
 * Observes binder lifecycle and permission results without starting or modifying Shizuku
 * automatically, and never falls back to root.
 */
class ShizukuMonitor(
    private val context: Context,
    private val backend: ShizukuBackend = LiveShizukuBackend(context)
) {

    interface ShizukuBackend {
        fun pingBinder(): Boolean
        fun isPreV11(): Boolean
        fun getVersion(): Int?
        fun getUid(): Int?
        fun checkSelfPermission(): Int
        fun shouldShowRequestPermissionRationale(): Boolean
        fun requestPermission(requestCode: Int)
        fun addBinderReceivedListenerSticky(listener: Shizuku.OnBinderReceivedListener)
        fun removeBinderReceivedListener(listener: Shizuku.OnBinderReceivedListener)
        fun addBinderDeadListener(listener: Shizuku.OnBinderDeadListener)
        fun removeBinderDeadListener(listener: Shizuku.OnBinderDeadListener)
        fun addRequestPermissionResultListener(listener: Shizuku.OnRequestPermissionResultListener)
        fun removeRequestPermissionResultListener(listener: Shizuku.OnRequestPermissionResultListener)
        fun isSui(): Boolean
        fun tryInitSui(): Boolean
        fun findInstalledManager(): InstalledManager?
    }

    data class InstalledManager(
        val displayName: String,
        val packageName: String,
        val versionName: String?
    )

    enum class PermissionRequestDispatchResult {
        DISPATCHED,
        ALREADY_GRANTED,
        RATIONALE_REQUIRED_DISPATCHED,
        NOT_RUNNING,
        UNSUPPORTED_PRE_V11,
        FAILED
    }

    companion object {
        const val OFFICIAL_SHIZUKU_PACKAGE = "moe.shizuku.privileged.api"
        const val SHIZUKU_PLUS_PACKAGE = "af.shizuku.plus.api"
        private const val REQUEST_CODE_SHIZUKU = 4102

        private val KNOWN_MANAGERS = listOf(
            "Shizuku" to OFFICIAL_SHIZUKU_PACKAGE,
            "Shizuku+" to SHIZUKU_PLUS_PACKAGE
        )
    }

    private val lock = Any()

    @Volatile
    private var registered = false

    @Volatile
    private var isConnecting = false

    @Volatile
    private var connectionError: String? = null

    @Volatile
    private var lastPermissionDenied = false

    @Volatile
    private var cachedInstalledManager: InstalledManager? = null

    @Volatile
    private var installedManagerQueried = false

    private val _statusFlow = MutableStateFlow(
        ShizukuStatusInfo(
            state = ShizukuConnectionState.NOT_INSTALLED,
            headline = "Checking...",
            explanation = "Inspecting Shizuku availability...",
            isInstalled = false,
            installedVersion = null,
            implementationName = null,
            managerPackageName = null,
            isServiceRunning = false,
            apiVersion = null,
            serverUid = null,
            permissionGranted = null,
            binderAccessible = false,
            isPreV11 = false,
            shouldShowRationale = false,
            lastPermissionDenied = false
        )
    )
    val statusFlow: StateFlow<ShizukuStatusInfo> = _statusFlow.asStateFlow()

    private val binderReceivedListener = Shizuku.OnBinderReceivedListener {
        synchronized(lock) {
            isConnecting = false
            connectionError = null
            refresh()
        }
    }

    private val binderDeadListener = Shizuku.OnBinderDeadListener {
        synchronized(lock) {
            isConnecting = false
            refresh()
        }
    }

    private val permissionResultListener =
        Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
            if (requestCode == REQUEST_CODE_SHIZUKU) {
                synchronized(lock) {
                    isConnecting = false
                    lastPermissionDenied = grantResult != PackageManager.PERMISSION_GRANTED
                    connectionError = null
                    refresh()
                }
            }
        }

    fun invalidateInstalledManagerCache() {
        synchronized(lock) {
            installedManagerQueried = false
        }
    }

    fun startListening() {
        synchronized(lock) {
            if (registered) return
            try {
                // Ensure Sui is initialized if ShizukuProvider hasn't already done so
                if (!backend.pingBinder() && !backend.isSui()) {
                    backend.tryInitSui()
                }
                backend.addBinderReceivedListenerSticky(binderReceivedListener)
                backend.addBinderDeadListener(binderDeadListener)
                backend.addRequestPermissionResultListener(permissionResultListener)
                registered = true
            } catch (t: Throwable) {
                connectionError = t.message
            }
            refresh(forceManagerRescan = true)
        }
    }

    fun stopListening() {
        synchronized(lock) {
            if (!registered) return
            try {
                backend.removeBinderReceivedListener(binderReceivedListener)
                backend.removeBinderDeadListener(binderDeadListener)
                backend.removeRequestPermissionResultListener(permissionResultListener)
            } catch (_: Throwable) {
                // Ignore cleanup failure
            } finally {
                registered = false
            }
        }
    }

    fun refresh(
        clearConnecting: Boolean = false,
        forceManagerRescan: Boolean = false
    ): ShizukuStatusInfo = synchronized(lock) {
        if (clearConnecting) {
            isConnecting = false
        }
        val next = collectSnapshot(forceManagerRescan = forceManagerRescan)
        if (_statusFlow.value != next) {
            _statusFlow.value = next
        }
        next
    }

    /**
     * Re-checks Sui/Shizuku binder connectivity and permission state cleanly on user action
     * without launching or modifying Shizuku automatically.
     */
    fun reconnect(): ShizukuStatusInfo = synchronized(lock) {
        isConnecting = true
        connectionError = null
        _statusFlow.value = collectSnapshot(forceManagerRescan = true)

        try {
            if (!backend.pingBinder()) {
                backend.tryInitSui()
            }
        } catch (t: Throwable) {
            connectionError = t.message ?: "Failed to probe Shizuku binder."
        } finally {
            isConnecting = false
        }
        refresh(forceManagerRescan = true)
    }

    /**
     * Explicit user-initiated Shizuku permission request using official Shizuku API.
     */
    fun requestPermission(): PermissionRequestDispatchResult = synchronized(lock) {
        try {
            if (!backend.pingBinder()) {
                isConnecting = false
                refresh()
                return@synchronized PermissionRequestDispatchResult.NOT_RUNNING
            }
            if (backend.isPreV11()) {
                isConnecting = false
                refresh()
                return@synchronized PermissionRequestDispatchResult.UNSUPPORTED_PRE_V11
            }
            if (backend.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
                isConnecting = false
                lastPermissionDenied = false
                connectionError = null
                refresh()
                return@synchronized PermissionRequestDispatchResult.ALREADY_GRANTED
            }

            val rationale = runCatching {
                backend.shouldShowRequestPermissionRationale()
            }.getOrDefault(false)

            isConnecting = true
            connectionError = null
            _statusFlow.value = collectSnapshot()

            backend.requestPermission(REQUEST_CODE_SHIZUKU)
            if (rationale) {
                PermissionRequestDispatchResult.RATIONALE_REQUIRED_DISPATCHED
            } else {
                PermissionRequestDispatchResult.DISPATCHED
            }
        } catch (t: Throwable) {
            isConnecting = false
            connectionError = t.message ?: "Failed to dispatch Shizuku permission request."
            refresh()
            PermissionRequestDispatchResult.FAILED
        }
    }

    private fun collectSnapshot(forceManagerRescan: Boolean = false): ShizukuStatusInfo {
        return try {
            val installedManager = if (!installedManagerQueried || forceManagerRescan) {
                backend.findInstalledManager().also {
                    cachedInstalledManager = it
                    installedManagerQueried = true
                }
            } else {
                cachedInstalledManager
            }
            val suiActive = runCatching { backend.isSui() }.getOrDefault(false)
            val binderAlive = runCatching { backend.pingBinder() }.getOrDefault(false)

            val isPreV11 = if (binderAlive) {
                runCatching { backend.isPreV11() }.getOrDefault(false)
            } else {
                false
            }
            val apiVersion = if (binderAlive) {
                runCatching { backend.getVersion() }.getOrNull()
            } else {
                null
            }

            val permissionCheckResult = if (binderAlive && !isPreV11) {
                runCatching { backend.checkSelfPermission() }
            } else {
                null
            }

            val permissionCheckFailed = permissionCheckResult?.isFailure == true
            val permissionGranted = permissionCheckResult?.getOrNull()?.let {
                it == PackageManager.PERMISSION_GRANTED
            }

            if (permissionGranted == true) {
                lastPermissionDenied = false
                isConnecting = false
            }

            val shouldShowRationale = if (binderAlive && !isPreV11 && permissionGranted == false) {
                runCatching { backend.shouldShowRequestPermissionRationale() }.getOrDefault(false)
            } else {
                false
            }

            val serverUid = if (binderAlive && !isPreV11 && permissionGranted == true) {
                runCatching { backend.getUid() }.getOrNull()
            } else {
                null
            }

            val implementationName = when {
                suiActive -> "Sui"
                installedManager != null -> installedManager.displayName
                binderAlive -> "Compatible Shizuku API"
                else -> null
            }

            val isInstalled = installedManager != null || suiActive || binderAlive

            val (state, headline, explanation) = when {
                isConnecting -> Triple(
                    ShizukuConnectionState.CONNECTING,
                    "Connecting",
                    "Communicating with the Shizuku service and waiting for authorization state..."
                )
                binderAlive && isPreV11 -> Triple(
                    ShizukuConnectionState.CONNECTION_FAILED,
                    "Connection Failed",
                    "Shizuku binder responded, but server API version is older than v11 and unsupported. Please update Shizuku."
                )
                binderAlive && permissionCheckFailed -> Triple(
                    ShizukuConnectionState.CONNECTION_FAILED,
                    "Connection Failed",
                    "Shizuku binder responded, but permission check failed: ${permissionCheckResult.exceptionOrNull()?.message ?: "IPC error"}."
                )
                binderAlive && permissionGranted == true -> Triple(
                    ShizukuConnectionState.CONNECTED,
                    "Connected",
                    buildString {
                        append("${implementationName ?: "Shizuku"} service is running, binder is reachable, and Bonnet is authorized.")
                        serverUid?.let { uid ->
                            val role = if (uid == 0) "Root (uid=0)" else "ADB Shell (uid=$uid)"
                            append(" Active privilege: $role.")
                        }
                    }
                )
                binderAlive -> Triple(
                    ShizukuConnectionState.PERMISSION_REQUIRED,
                    "Permission Required",
                    if (shouldShowRationale || lastPermissionDenied) {
                        "${implementationName ?: "Shizuku"} is running and reachable, but permission was denied. Tap Request Permission or authorize Bonnet inside the Shizuku app."
                    } else {
                        "${implementationName ?: "Shizuku"} service is running and reachable. Grant Shizuku permission to complete authorization."
                    }
                )
                connectionError != null -> Triple(
                    ShizukuConnectionState.CONNECTION_FAILED,
                    "Connection Failed",
                    connectionError ?: "Unable to connect to Shizuku binder service."
                )
                isInstalled -> Triple(
                    ShizukuConnectionState.NOT_RUNNING,
                    "Shizuku Not Running",
                    "${implementationName ?: "Shizuku"} is installed on this device, but its privileged service is currently stopped. Start the service in Shizuku to connect."
                )
                else -> Triple(
                    ShizukuConnectionState.NOT_INSTALLED,
                    "Shizuku Not Installed",
                    "No Shizuku app, compatible Shizuku fork, or Sui module was detected on this device."
                )
            }

            ShizukuStatusInfo(
                state = state,
                headline = headline,
                explanation = explanation,
                isInstalled = isInstalled,
                installedVersion = installedManager?.versionName ?: if (suiActive) "Sui Module" else null,
                implementationName = implementationName,
                managerPackageName = installedManager?.packageName,
                isServiceRunning = binderAlive,
                apiVersion = apiVersion,
                serverUid = serverUid,
                permissionGranted = permissionGranted,
                binderAccessible = binderAlive,
                isPreV11 = isPreV11,
                shouldShowRationale = shouldShowRationale,
                lastPermissionDenied = lastPermissionDenied
            )
        } catch (t: Throwable) {
            ShizukuStatusInfo(
                state = ShizukuConnectionState.CONNECTION_FAILED,
                headline = "Connection Failed",
                explanation = "Shizuku inspection failed: ${t.message ?: "unexpected error"}.",
                isInstalled = false,
                installedVersion = null,
                implementationName = null,
                managerPackageName = null,
                isServiceRunning = false,
                apiVersion = null,
                serverUid = null,
                permissionGranted = null,
                binderAccessible = false,
                isPreV11 = false,
                shouldShowRationale = false,
                lastPermissionDenied = lastPermissionDenied
            )
        }
    }

    private class LiveShizukuBackend(private val context: Context) : ShizukuBackend {
        override fun pingBinder(): Boolean = Shizuku.pingBinder()

        override fun isPreV11(): Boolean = Shizuku.isPreV11()

        override fun getVersion(): Int? = Shizuku.getVersion()

        override fun getUid(): Int? = Shizuku.getUid()

        override fun checkSelfPermission(): Int = Shizuku.checkSelfPermission()

        override fun shouldShowRequestPermissionRationale(): Boolean =
            Shizuku.shouldShowRequestPermissionRationale()

        override fun requestPermission(requestCode: Int) {
            Shizuku.requestPermission(requestCode)
        }

        override fun addBinderReceivedListenerSticky(listener: Shizuku.OnBinderReceivedListener) {
            Shizuku.addBinderReceivedListenerSticky(listener)
        }

        override fun removeBinderReceivedListener(listener: Shizuku.OnBinderReceivedListener) {
            Shizuku.removeBinderReceivedListener(listener)
        }

        override fun addBinderDeadListener(listener: Shizuku.OnBinderDeadListener) {
            Shizuku.addBinderDeadListener(listener)
        }

        override fun removeBinderDeadListener(listener: Shizuku.OnBinderDeadListener) {
            Shizuku.removeBinderDeadListener(listener)
        }

        override fun addRequestPermissionResultListener(listener: Shizuku.OnRequestPermissionResultListener) {
            Shizuku.addRequestPermissionResultListener(listener)
        }

        override fun removeRequestPermissionResultListener(listener: Shizuku.OnRequestPermissionResultListener) {
            Shizuku.removeRequestPermissionResultListener(listener)
        }

        override fun isSui(): Boolean = runCatching { Sui.isSui() }.getOrDefault(false)

        override fun tryInitSui(): Boolean =
            runCatching { Sui.init(context.packageName) }.getOrDefault(false)

        @Suppress("DEPRECATION")
        override fun findInstalledManager(): InstalledManager? {
            val pm = context.packageManager
            for ((label, pkg) in KNOWN_MANAGERS) {
                try {
                    val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0))
                    } else {
                        pm.getPackageInfo(pkg, 0)
                    }
                    return InstalledManager(
                        displayName = label,
                        packageName = pkg,
                        versionName = info.versionName ?: "Installed"
                    )
                } catch (_: Throwable) {
                    // Not installed or not visible; continue checking compatible packages
                }
            }
            return null
        }
    }
}
