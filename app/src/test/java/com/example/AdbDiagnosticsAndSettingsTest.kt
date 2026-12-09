package com.example

import android.content.Context
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.provider.Settings
import androidx.test.core.app.ApplicationProvider
import com.example.data.adb.AdbInfoCollector
import com.example.model.AdbAuthorizationState
import com.example.model.StatusTone
import com.example.util.SettingsNavigator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AdbDiagnosticsAndSettingsTest {

    private class FakeSettingsReader(
        private val devOptions: Boolean?,
        private val usbDebugging: Boolean?
    ) : AdbInfoCollector.GlobalSettingsReader {
        override fun getDevelopmentSettingsEnabled(): Boolean? = devOptions
        override fun getUsbDebuggingEnabled(): Boolean? = usbDebugging
    }

    private fun context(): Context = ApplicationProvider.getApplicationContext()

    @Test
    fun `collector reports CRITICAL RED when USB debugging is disabled`() {
        val collector = AdbInfoCollector(
            context = context(),
            settingsReader = FakeSettingsReader(
                devOptions = false,
                usbDebugging = false
            ),
            propertyReader = { null }
        )

        val info = collector.collect()

        assertEquals(false, info.developerOptionsEnabled)
        assertEquals(false, info.usbDebuggingEnabled)
        assertEquals(AdbAuthorizationState.DISABLED, info.authorizationState)
        assertEquals("Debugging Off", info.statusHeadline)
        assertEquals(StatusTone.CRITICAL, info.statusTone)
        assertTrue(info.usbConnectionSummary.contains("Inactive"))
        assertEquals(5, info.adbProperties.size)
        assertTrue(info.adbProperties.all { it.value == "Restricted / Unavailable" })
    }

    @Test
    fun `collector reports WARNING AMBER when USB debugging enabled and RSA authorization is restricted`() {
        val props = mapOf(
            "persist.sys.usb.config" to "mtp,adb",
            "sys.usb.state" to "mtp,adb",
            "ro.adb.secure" to "1",
            "ro.debuggable" to "0",
            "init.svc.adbd" to "running"
        )
        val collector = AdbInfoCollector(
            context = context(),
            settingsReader = FakeSettingsReader(
                devOptions = true,
                usbDebugging = true
            ),
            propertyReader = { key -> props[key] }
        )

        val info = collector.collect()

        assertEquals(AdbAuthorizationState.ENABLED_AUTHORIZATION_RESTRICTED, info.authorizationState)
        assertEquals("Auth Unverified", info.statusHeadline)
        assertEquals(StatusTone.WARNING, info.statusTone)
        assertTrue(info.usbConnectionSummary.contains("Restricted"))

        val labels = info.adbProperties.map { it.label }
        assertEquals(
            listOf(
                "USB Configuration",
                "Active USB State",
                "ADB Authentication Required",
                "Build Debuggable Flag",
                "adbd Daemon State"
            ),
            labels
        )

        val secureRow = info.adbProperties.first { it.label == "ADB Authentication Required" }
        assertEquals("Required (1)", secureRow.value)
        assertTrue(secureRow.note!!.contains("RSA fingerprint"))
    }

    @Test
    fun `collector reports CRITICAL RED when USB debugging enabled but no ADB USB interface is active`() {
        val props = mapOf(
            "persist.sys.usb.config" to "mtp,adb",
            "sys.usb.state" to "mtp",
            "ro.adb.secure" to "1",
            "ro.debuggable" to "0",
            "init.svc.adbd" to "stopped"
        )
        val collector = AdbInfoCollector(
            context = context(),
            settingsReader = FakeSettingsReader(
                devOptions = true,
                usbDebugging = true
            ),
            propertyReader = { key -> props[key] }
        )

        val info = collector.collect()

        assertEquals(AdbAuthorizationState.ENABLED_NOT_AUTHORIZED, info.authorizationState)
        assertEquals("Not Authorized", info.statusHeadline)
        assertEquals(StatusTone.CRITICAL, info.statusTone)
        assertTrue(info.usbConnectionSummary.contains("Not Authorized"))
    }

    @Test
    fun `collector reports WARNING AMBER when settings are restricted`() {
        val collector = AdbInfoCollector(
            context = context(),
            settingsReader = FakeSettingsReader(
                devOptions = null,
                usbDebugging = null
            ),
            propertyReader = { null }
        )

        val info = collector.collect()

        assertEquals(AdbAuthorizationState.RESTRICTED, info.authorizationState)
        assertEquals("Restricted", info.statusHeadline)
        assertEquals(StatusTone.WARNING, info.statusTone)
        assertTrue(info.usbConnectionSummary.contains("Restricted"))
    }

    @Test
    fun `settings navigator orders USB candidates by developer options state`() {
        val usbDevOff = SettingsNavigator.buildUsbDebuggingCandidates(developerOptionsEnabled = false)
        assertEquals(
            listOf(
                SettingsNavigator.TargetScreen.ABOUT_PHONE,
                SettingsNavigator.TargetScreen.DEVELOPER_OPTIONS,
                SettingsNavigator.TargetScreen.MAIN_SETTINGS
            ),
            usbDevOff.map { it.target }
        )

        val usbDevOn = SettingsNavigator.buildUsbDebuggingCandidates(developerOptionsEnabled = true)
        assertEquals(
            listOf(
                SettingsNavigator.TargetScreen.DEVELOPER_OPTIONS,
                SettingsNavigator.TargetScreen.ABOUT_PHONE,
                SettingsNavigator.TargetScreen.MAIN_SETTINGS
            ),
            usbDevOn.map { it.target }
        )
    }

    @Test
    fun `settings navigator falls back safely when primary settings activity is unavailable`() {
        val ctx = context()
        val shadowPm = shadowOf(ctx.packageManager)

        val settingsActivity = ActivityInfo().apply {
            packageName = "com.android.settings"
            name = "com.android.settings.Settings"
            exported = true
        }
        val component = android.content.ComponentName(settingsActivity.packageName, settingsActivity.name)
        shadowPm.addOrUpdateActivity(settingsActivity)
        shadowPm.addIntentFilterForActivity(
            component,
            IntentFilter(Settings.ACTION_SETTINGS).apply {
                addCategory(android.content.Intent.CATEGORY_DEFAULT)
            }
        )

        val fallbackResult = SettingsNavigator.openUsbDebuggingSettings(
            context = ctx,
            developerOptionsEnabled = true
        )

        assertTrue(fallbackResult.launched)
        assertTrue(fallbackResult.usedFallback)
        assertEquals(SettingsNavigator.TargetScreen.MAIN_SETTINGS, fallbackResult.openedScreen)
        assertEquals("Opened Android Settings as fallback.", fallbackResult.feedbackMessage)
    }

    @Test
    fun `settings navigator handles missing handlers gracefully without crashing`() {
        val ctx = context()
        val result = SettingsNavigator.launchFirstSupported(
            context = ctx,
            candidates = listOf(
                SettingsNavigator.CandidateIntent(
                    SettingsNavigator.TargetScreen.DEVELOPER_OPTIONS,
                    android.content.Intent("com.example.NON_EXISTENT_ACTION")
                )
            )
        )

        assertFalse(result.launched)
        assertNull(result.openedScreen)
        assertEquals("Unable to open Android Settings on this device.", result.feedbackMessage)
    }
}
