package com.example

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import com.example.data.shizuku.ShizukuMonitor
import com.example.model.ShizukuConnectionState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import rikka.shizuku.Shizuku
import rikka.shizuku.ShizukuProvider

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ShizukuMonitorTest {

    private class FakeShizukuBackend : ShizukuMonitor.ShizukuBackend {
        var binderAlive: Boolean = false
        var preV11: Boolean = false
        var version: Int = 13
        var uid: Int = 2000
        var permission: Int = PackageManager.PERMISSION_DENIED
        var rationale: Boolean = false
        var suiActive: Boolean = false
        var suiInitReturns: Boolean = false
        var installedManager: ShizukuMonitor.InstalledManager? = null
        var throwOnCheckPermission: Throwable? = null
        var throwOnRequestPermission: Throwable? = null

        val binderReceivedListeners = mutableListOf<Shizuku.OnBinderReceivedListener>()
        val binderDeadListeners = mutableListOf<Shizuku.OnBinderDeadListener>()
        val permissionListeners = mutableListOf<Shizuku.OnRequestPermissionResultListener>()
        val requestedCodes = mutableListOf<Int>()
        var suiInitCalls: Int = 0

        override fun pingBinder(): Boolean = binderAlive
        override fun isPreV11(): Boolean = preV11
        override fun getVersion(): Int = version
        override fun getUid(): Int = uid
        override fun checkSelfPermission(): Int {
            throwOnCheckPermission?.let { throw it }
            return permission
        }

        override fun shouldShowRequestPermissionRationale(): Boolean = rationale

        override fun requestPermission(requestCode: Int) {
            throwOnRequestPermission?.let { throw it }
            requestedCodes.add(requestCode)
        }

        override fun addBinderReceivedListenerSticky(listener: Shizuku.OnBinderReceivedListener) {
            binderReceivedListeners.add(listener)
            if (binderAlive) {
                listener.onBinderReceived()
            }
        }

        override fun removeBinderReceivedListener(listener: Shizuku.OnBinderReceivedListener) {
            binderReceivedListeners.remove(listener)
        }

        override fun addBinderDeadListener(listener: Shizuku.OnBinderDeadListener) {
            binderDeadListeners.add(listener)
        }

        override fun removeBinderDeadListener(listener: Shizuku.OnBinderDeadListener) {
            binderDeadListeners.remove(listener)
        }

        override fun addRequestPermissionResultListener(listener: Shizuku.OnRequestPermissionResultListener) {
            permissionListeners.add(listener)
        }

        override fun removeRequestPermissionResultListener(listener: Shizuku.OnRequestPermissionResultListener) {
            permissionListeners.remove(listener)
        }

        override fun isSui(): Boolean = suiActive

        override fun tryInitSui(): Boolean {
            suiInitCalls++
            if (suiInitReturns) {
                suiActive = true
                binderAlive = true
            }
            return suiInitReturns
        }

        override fun findInstalledManager(): ShizukuMonitor.InstalledManager? = installedManager

        fun dispatchBinderReceived() {
            binderReceivedListeners.toList().forEach { it.onBinderReceived() }
        }

        fun dispatchBinderDead() {
            binderAlive = false
            binderDeadListeners.toList().forEach { it.onBinderDead() }
        }

        fun dispatchPermissionResult(requestCode: Int, grantResult: Int) {
            permission = grantResult
            permissionListeners.toList().forEach {
                it.onRequestPermissionResult(requestCode, grantResult)
            }
        }
    }

    private fun createContext(): Context = ApplicationProvider.getApplicationContext()

    @Test
    fun `manifest registers ShizukuProvider with expected authority permission and exported flag`() {
        val context = createContext()
        val providerInfo = context.packageManager.getProviderInfo(
            ComponentName(context, ShizukuProvider::class.java),
            PackageManager.GET_META_DATA
        )
        assertNotNull(providerInfo)
        assertEquals("${context.packageName}.shizuku", providerInfo.authority)
        assertTrue(providerInfo.exported)
        assertEquals("android.permission.INTERACT_ACROSS_USERS_FULL", providerInfo.readPermission)
        assertEquals("android.permission.INTERACT_ACROSS_USERS_FULL", providerInfo.writePermission)
    }

    @Test
    fun `reports NOT_INSTALLED when no manager Sui or binder is present`() {
        val backend = FakeShizukuBackend()
        val monitor = ShizukuMonitor(createContext(), backend)

        monitor.startListening()
        val status = monitor.statusFlow.value

        assertEquals(ShizukuConnectionState.NOT_INSTALLED, status.state)
        assertFalse(status.isInstalled)
        assertFalse(status.isServiceRunning)
    }

    @Test
    fun `reports NOT_RUNNING when Shizuku is installed but service is stopped`() {
        val backend = FakeShizukuBackend().apply {
            installedManager = ShizukuMonitor.InstalledManager(
                displayName = "Shizuku",
                packageName = ShizukuMonitor.OFFICIAL_SHIZUKU_PACKAGE,
                versionName = "13.5.4"
            )
            binderAlive = false
        }
        val monitor = ShizukuMonitor(createContext(), backend)

        monitor.startListening()
        val status = monitor.statusFlow.value

        assertEquals(ShizukuConnectionState.NOT_RUNNING, status.state)
        assertTrue(status.isInstalled)
        assertFalse(status.isServiceRunning)
        assertEquals("13.5.4", status.installedVersion)
    }

    @Test
    fun `reports PERMISSION_REQUIRED instead of unavailable when service runs without permission`() {
        val backend = FakeShizukuBackend().apply {
            installedManager = ShizukuMonitor.InstalledManager(
                displayName = "Shizuku",
                packageName = ShizukuMonitor.OFFICIAL_SHIZUKU_PACKAGE,
                versionName = "13.5.4"
            )
            binderAlive = true
            permission = PackageManager.PERMISSION_DENIED
        }
        val monitor = ShizukuMonitor(createContext(), backend)

        monitor.startListening()
        val status = monitor.statusFlow.value

        assertEquals(ShizukuConnectionState.PERMISSION_REQUIRED, status.state)
        assertTrue(status.isServiceRunning)
        assertTrue(status.binderAccessible)
        assertEquals(false, status.permissionGranted)
        assertEquals(13, status.apiVersion)
    }

    @Test
    fun `requestPermission dispatches request and transitions to CONNECTED when granted`() {
        val backend = FakeShizukuBackend().apply {
            installedManager = ShizukuMonitor.InstalledManager(
                displayName = "Shizuku",
                packageName = ShizukuMonitor.OFFICIAL_SHIZUKU_PACKAGE,
                versionName = "13.5.4"
            )
            binderAlive = true
            uid = 2000
        }
        val monitor = ShizukuMonitor(createContext(), backend)
        monitor.startListening()

        val result = monitor.requestPermission()
        assertEquals(ShizukuMonitor.PermissionRequestDispatchResult.DISPATCHED, result)
        assertEquals(1, backend.requestedCodes.size)
        assertEquals(ShizukuConnectionState.CONNECTING, monitor.statusFlow.value.state)

        backend.dispatchPermissionResult(backend.requestedCodes.single(), PackageManager.PERMISSION_GRANTED)

        val connected = monitor.statusFlow.value
        assertEquals(ShizukuConnectionState.CONNECTED, connected.state)
        assertEquals(true, connected.permissionGranted)
        assertEquals(2000, connected.serverUid)
        assertFalse(connected.lastPermissionDenied)
    }

    @Test
    fun `denied permission updates state to PERMISSION_REQUIRED with denied flag and rationale`() {
        val backend = FakeShizukuBackend().apply {
            installedManager = ShizukuMonitor.InstalledManager(
                displayName = "Shizuku",
                packageName = ShizukuMonitor.OFFICIAL_SHIZUKU_PACKAGE,
                versionName = "13.5.4"
            )
            binderAlive = true
        }
        val monitor = ShizukuMonitor(createContext(), backend)
        monitor.startListening()

        val dispatchResult = monitor.requestPermission()
        assertEquals(ShizukuMonitor.PermissionRequestDispatchResult.DISPATCHED, dispatchResult)

        backend.rationale = true
        backend.dispatchPermissionResult(backend.requestedCodes.single(), PackageManager.PERMISSION_DENIED)

        val status = monitor.statusFlow.value
        assertEquals(ShizukuConnectionState.PERMISSION_REQUIRED, status.state)
        assertEquals(false, status.permissionGranted)
        assertTrue(status.lastPermissionDenied)
        assertTrue(status.shouldShowRationale)
    }

    @Test
    fun `manual authorization in Shizuku app is detected immediately on resume refresh`() {
        val backend = FakeShizukuBackend().apply {
            installedManager = ShizukuMonitor.InstalledManager(
                displayName = "Shizuku",
                packageName = ShizukuMonitor.OFFICIAL_SHIZUKU_PACKAGE,
                versionName = "13.5.4"
            )
            binderAlive = true
            permission = PackageManager.PERMISSION_DENIED
        }
        val monitor = ShizukuMonitor(createContext(), backend)
        monitor.startListening()
        assertEquals(ShizukuConnectionState.PERMISSION_REQUIRED, monitor.statusFlow.value.state)

        // Simulate user manually granting DeviceInfo in Shizuku Manager, then returning to DeviceInfo
        backend.permission = PackageManager.PERMISSION_GRANTED
        backend.uid = 0
        val refreshed = monitor.refresh(clearConnecting = true)

        assertEquals(ShizukuConnectionState.CONNECTED, refreshed.state)
        assertEquals(0, refreshed.serverUid)
        assertEquals(true, refreshed.permissionGranted)
    }

    @Test
    fun `binder dead and binder received listeners track service restart`() {
        val backend = FakeShizukuBackend().apply {
            installedManager = ShizukuMonitor.InstalledManager(
                displayName = "Shizuku+",
                packageName = ShizukuMonitor.SHIZUKU_PLUS_PACKAGE,
                versionName = "1.0.0"
            )
            binderAlive = true
            permission = PackageManager.PERMISSION_GRANTED
        }
        val monitor = ShizukuMonitor(createContext(), backend)
        monitor.startListening()
        assertEquals(ShizukuConnectionState.CONNECTED, monitor.statusFlow.value.state)

        backend.dispatchBinderDead()
        assertEquals(ShizukuConnectionState.NOT_RUNNING, monitor.statusFlow.value.state)

        backend.binderAlive = true
        backend.dispatchBinderReceived()
        assertEquals(ShizukuConnectionState.CONNECTED, monitor.statusFlow.value.state)
        assertEquals("Shizuku+", monitor.statusFlow.value.implementationName)
    }

    @Test
    fun `pre v11 binder or checkSelfPermission failure reports CONNECTION_FAILED`() {
        val backend = FakeShizukuBackend().apply {
            installedManager = ShizukuMonitor.InstalledManager(
                displayName = "Shizuku",
                packageName = ShizukuMonitor.OFFICIAL_SHIZUKU_PACKAGE,
                versionName = "10.0"
            )
            binderAlive = true
            preV11 = true
        }
        val monitor = ShizukuMonitor(createContext(), backend)
        monitor.startListening()
        assertEquals(ShizukuConnectionState.CONNECTION_FAILED, monitor.statusFlow.value.state)
        assertEquals(
            ShizukuMonitor.PermissionRequestDispatchResult.UNSUPPORTED_PRE_V11,
            monitor.requestPermission()
        )

        backend.preV11 = false
        backend.throwOnCheckPermission = IllegalStateException("RemoteException")
        monitor.refresh()
        assertEquals(ShizukuConnectionState.CONNECTION_FAILED, monitor.statusFlow.value.state)
    }

    @Test
    fun `supports Sui initialization and unknown compatible Shizuku forks`() {
        val suiBackend = FakeShizukuBackend().apply {
            suiInitReturns = true
            permission = PackageManager.PERMISSION_GRANTED
        }
        val suiMonitor = ShizukuMonitor(createContext(), suiBackend)
        suiMonitor.startListening()
        assertEquals(1, suiBackend.suiInitCalls)
        assertEquals(ShizukuConnectionState.CONNECTED, suiMonitor.statusFlow.value.state)
        assertEquals("Sui", suiMonitor.statusFlow.value.implementationName)

        val forkBackend = FakeShizukuBackend().apply {
            installedManager = null
            suiActive = false
            binderAlive = true
            permission = PackageManager.PERMISSION_GRANTED
        }
        val forkMonitor = ShizukuMonitor(createContext(), forkBackend)
        forkMonitor.startListening()
        assertEquals(ShizukuConnectionState.CONNECTED, forkMonitor.statusFlow.value.state)
        assertEquals("Compatible Shizuku API", forkMonitor.statusFlow.value.implementationName)
    }

    @Test
    fun `startListening and stopListening prevent duplicate registrations and clean up`() {
        val backend = FakeShizukuBackend()
        val monitor = ShizukuMonitor(createContext(), backend)

        monitor.startListening()
        monitor.startListening()

        assertEquals(1, backend.binderReceivedListeners.size)
        assertEquals(1, backend.binderDeadListeners.size)
        assertEquals(1, backend.permissionListeners.size)

        monitor.stopListening()
        monitor.stopListening()

        assertEquals(0, backend.binderReceivedListeners.size)
        assertEquals(0, backend.binderDeadListeners.size)
        assertEquals(0, backend.permissionListeners.size)
    }

    @Test
    fun `refresh with clearConnecting recovers from cancelled permission dialog`() {
        val backend = FakeShizukuBackend().apply {
            installedManager = ShizukuMonitor.InstalledManager(
                displayName = "Shizuku",
                packageName = ShizukuMonitor.OFFICIAL_SHIZUKU_PACKAGE,
                versionName = "13.5.4"
            )
            binderAlive = true
            permission = PackageManager.PERMISSION_DENIED
        }
        val monitor = ShizukuMonitor(createContext(), backend)
        monitor.startListening()

        monitor.requestPermission()
        assertEquals(ShizukuConnectionState.CONNECTING, monitor.statusFlow.value.state)

        // User dismissed dialog without triggering permission result callback, then resumed app
        monitor.refresh(clearConnecting = true)
        assertEquals(ShizukuConnectionState.PERMISSION_REQUIRED, monitor.statusFlow.value.state)
    }
}
