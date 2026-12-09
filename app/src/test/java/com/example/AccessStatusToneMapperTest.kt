package com.example

import com.example.model.AdbAuthorizationState
import com.example.model.AdbInfo
import com.example.model.RootDetectionState
import com.example.model.ShizukuConnectionState
import com.example.model.ShizukuStatusInfo
import com.example.model.StatusTone
import com.example.util.AccessStatusToneMapper
import org.junit.Assert.assertEquals
import org.junit.Test

class AccessStatusToneMapperTest {

    private fun shizukuStatus(
        state: ShizukuConnectionState,
        isInstalled: Boolean = true,
        isServiceRunning: Boolean = true,
        permissionGranted: Boolean? = false,
        binderAccessible: Boolean = true,
        isPreV11: Boolean = false
    ) = ShizukuStatusInfo(
        state = state,
        headline = state.name,
        explanation = "",
        isInstalled = isInstalled,
        installedVersion = if (isInstalled) "13.5" else null,
        implementationName = if (isInstalled) "Shizuku" else null,
        managerPackageName = if (isInstalled) "moe.shizuku.privileged.api" else null,
        isServiceRunning = isServiceRunning,
        apiVersion = if (binderAccessible) 13 else null,
        serverUid = if (state == ShizukuConnectionState.CONNECTED) 2000 else null,
        permissionGranted = permissionGranted,
        binderAccessible = binderAccessible,
        isPreV11 = isPreV11,
        shouldShowRationale = false,
        lastPermissionDenied = false
    )

    private fun adbInfo(
        usbEnabled: Boolean?,
        devOptionsEnabled: Boolean?,
        authState: AdbAuthorizationState
    ) = AdbInfo(
        usbDebuggingEnabled = usbEnabled,
        developerOptionsEnabled = devOptionsEnabled,
        authorizationState = authState,
        statusHeadline = authState.name,
        statusTone = AccessStatusToneMapper.mapAdbTone(authState),
        statusExplanation = "",
        usbConnectionSummary = "",
        adbProperties = emptyList(),
        restrictionNotes = emptyList()
    )

    @Test
    fun `root status mapping distinguishes verified access from binary or manager detection`() {
        // Verified usable root -> GREEN
        assertEquals(
            StatusTone.POSITIVE,
            AccessStatusToneMapper.mapRootTone(RootDetectionState.ROOT_ACCESS_AVAILABLE, true)
        )
        // Binary or manager detected, awaiting explicit user verification -> AMBER
        assertEquals(
            StatusTone.WARNING,
            AccessStatusToneMapper.mapRootTone(RootDetectionState.ROOT_DETECTED_NO_ACCESS, null)
        )
        assertEquals(
            StatusTone.WARNING,
            AccessStatusToneMapper.mapRootTone(RootDetectionState.ROOT_MANAGER_ONLY, null)
        )
        // Binary or manager detected, but explicit check denied -> RED
        assertEquals(
            StatusTone.CRITICAL,
            AccessStatusToneMapper.mapRootTone(RootDetectionState.ROOT_DETECTED_NO_ACCESS, false)
        )
        assertEquals(
            StatusTone.CRITICAL,
            AccessStatusToneMapper.mapRootTone(RootDetectionState.ROOT_MANAGER_ONLY, false)
        )
        // Root not detected -> RED
        assertEquals(
            StatusTone.CRITICAL,
            AccessStatusToneMapper.mapRootTone(RootDetectionState.NOT_DETECTED, null)
        )
        // Truly indeterminate -> GREY
        assertEquals(
            StatusTone.NEUTRAL,
            AccessStatusToneMapper.mapRootTone(RootDetectionState.UNKNOWN, null)
        )

        // Verification row tone
        assertEquals(StatusTone.POSITIVE, AccessStatusToneMapper.mapRootVerificationTone(true))
        assertEquals(StatusTone.CRITICAL, AccessStatusToneMapper.mapRootVerificationTone(false))
        assertEquals(StatusTone.WARNING, AccessStatusToneMapper.mapRootVerificationTone(null))

        // Root Status card Root Access pill & row: only GREEN Available or RED Not Available
        assertEquals("Available", AccessStatusToneMapper.mapRootAccessCardLabel(true))
        assertEquals("Not Available", AccessStatusToneMapper.mapRootAccessCardLabel(false))
        assertEquals("Not Available", AccessStatusToneMapper.mapRootAccessCardLabel(null))
        assertEquals(StatusTone.POSITIVE, AccessStatusToneMapper.mapRootAccessCardTone(true))
        assertEquals(StatusTone.CRITICAL, AccessStatusToneMapper.mapRootAccessCardTone(false))
        assertEquals(StatusTone.CRITICAL, AccessStatusToneMapper.mapRootAccessCardTone(null))

        // Root Manager row tone keeps manager detection separate from root access
        assertEquals(StatusTone.CRITICAL, AccessStatusToneMapper.mapRootManagerTone("Not Detected", null))
        assertEquals(StatusTone.CRITICAL, AccessStatusToneMapper.mapRootManagerTone("Not Detected", false))
        assertEquals(StatusTone.WARNING, AccessStatusToneMapper.mapRootManagerTone("Magisk", null))
        assertEquals(StatusTone.WARNING, AccessStatusToneMapper.mapRootManagerTone("KernelSU", false))
        assertEquals(StatusTone.POSITIVE, AccessStatusToneMapper.mapRootManagerTone("APatch", true))
    }

    @Test
    fun `shizuku status mapping covers connected, pending, denied, stopped, missing, and failed`() {
        assertEquals(StatusTone.POSITIVE, AccessStatusToneMapper.mapShizukuTone(ShizukuConnectionState.CONNECTED))
        assertEquals(StatusTone.WARNING, AccessStatusToneMapper.mapShizukuTone(ShizukuConnectionState.CONNECTING))
        assertEquals(StatusTone.CRITICAL, AccessStatusToneMapper.mapShizukuTone(ShizukuConnectionState.PERMISSION_REQUIRED))
        assertEquals(StatusTone.CRITICAL, AccessStatusToneMapper.mapShizukuTone(ShizukuConnectionState.NOT_RUNNING))
        assertEquals(StatusTone.CRITICAL, AccessStatusToneMapper.mapShizukuTone(ShizukuConnectionState.NOT_INSTALLED))
        assertEquals(StatusTone.CRITICAL, AccessStatusToneMapper.mapShizukuTone(ShizukuConnectionState.CONNECTION_FAILED))
    }

    @Test
    fun `shizuku sub-indicators never show GREEN unless fully connected`() {
        val runningWithoutPermission = shizukuStatus(
            state = ShizukuConnectionState.PERMISSION_REQUIRED,
            isInstalled = true,
            isServiceRunning = true,
            permissionGranted = false,
            binderAccessible = true
        )
        assertEquals(StatusTone.WARNING, AccessStatusToneMapper.mapShizukuInstalledTone(runningWithoutPermission))
        assertEquals(StatusTone.WARNING, AccessStatusToneMapper.mapShizukuServiceTone(runningWithoutPermission))
        assertEquals(StatusTone.CRITICAL, AccessStatusToneMapper.mapShizukuPermissionTone(runningWithoutPermission))
        assertEquals(StatusTone.WARNING, AccessStatusToneMapper.mapShizukuBinderTone(runningWithoutPermission))

        val stopped = shizukuStatus(
            state = ShizukuConnectionState.NOT_RUNNING,
            isInstalled = true,
            isServiceRunning = false,
            permissionGranted = null,
            binderAccessible = false
        )
        assertEquals(StatusTone.WARNING, AccessStatusToneMapper.mapShizukuInstalledTone(stopped))
        assertEquals(StatusTone.CRITICAL, AccessStatusToneMapper.mapShizukuServiceTone(stopped))
        assertEquals(StatusTone.CRITICAL, AccessStatusToneMapper.mapShizukuPermissionTone(stopped))
        assertEquals(StatusTone.CRITICAL, AccessStatusToneMapper.mapShizukuBinderTone(stopped))

        val connected = shizukuStatus(
            state = ShizukuConnectionState.CONNECTED,
            isInstalled = true,
            isServiceRunning = true,
            permissionGranted = true,
            binderAccessible = true
        )
        assertEquals(StatusTone.POSITIVE, AccessStatusToneMapper.mapShizukuInstalledTone(connected))
        assertEquals(StatusTone.POSITIVE, AccessStatusToneMapper.mapShizukuServiceTone(connected))
        assertEquals(StatusTone.POSITIVE, AccessStatusToneMapper.mapShizukuPermissionTone(connected))
        assertEquals(StatusTone.POSITIVE, AccessStatusToneMapper.mapShizukuBinderTone(connected))
    }

    @Test
    fun `adb status mapping distinguishes authorized, not authorized, disabled, restricted, and unknown`() {
        assertEquals(StatusTone.POSITIVE, AccessStatusToneMapper.mapAdbTone(AdbAuthorizationState.AUTHORIZED))
        assertEquals(StatusTone.CRITICAL, AccessStatusToneMapper.mapAdbTone(AdbAuthorizationState.DISABLED))
        assertEquals(StatusTone.CRITICAL, AccessStatusToneMapper.mapAdbTone(AdbAuthorizationState.ENABLED_NOT_AUTHORIZED))
        assertEquals(StatusTone.WARNING, AccessStatusToneMapper.mapAdbTone(AdbAuthorizationState.ENABLED_AUTHORIZATION_RESTRICTED))
        assertEquals(StatusTone.WARNING, AccessStatusToneMapper.mapAdbTone(AdbAuthorizationState.RESTRICTED))
        assertEquals(StatusTone.NEUTRAL, AccessStatusToneMapper.mapAdbTone(AdbAuthorizationState.UNKNOWN))

        // Toggle enabled != authorized -> AMBER; disabled -> RED
        assertEquals(StatusTone.WARNING, AccessStatusToneMapper.mapUsbDebuggingToggleTone(true))
        assertEquals(StatusTone.CRITICAL, AccessStatusToneMapper.mapUsbDebuggingToggleTone(false))
        assertEquals(StatusTone.WARNING, AccessStatusToneMapper.mapUsbDebuggingToggleTone(null))

        assertEquals(StatusTone.WARNING, AccessStatusToneMapper.mapDeveloperOptionsTone(true))
        assertEquals(StatusTone.CRITICAL, AccessStatusToneMapper.mapDeveloperOptionsTone(false))
        assertEquals(StatusTone.WARNING, AccessStatusToneMapper.mapDeveloperOptionsTone(null))

        // Guide card badge checks
        assertEquals("Disabled" to StatusTone.CRITICAL, AccessStatusToneMapper.mapUsbGuideBadge(adbInfo(false, true, AdbAuthorizationState.DISABLED)))
        assertEquals("Dev Options Off" to StatusTone.CRITICAL, AccessStatusToneMapper.mapUsbGuideBadge(adbInfo(null, false, AdbAuthorizationState.RESTRICTED)))
        assertEquals("Not Authorized" to StatusTone.CRITICAL, AccessStatusToneMapper.mapUsbGuideBadge(adbInfo(true, true, AdbAuthorizationState.ENABLED_NOT_AUTHORIZED)))
        assertEquals("Auth Unverified" to StatusTone.WARNING, AccessStatusToneMapper.mapUsbGuideBadge(adbInfo(true, true, AdbAuthorizationState.ENABLED_AUTHORIZATION_RESTRICTED)))
        assertEquals("Authorized" to StatusTone.POSITIVE, AccessStatusToneMapper.mapUsbGuideBadge(adbInfo(true, true, AdbAuthorizationState.AUTHORIZED)))
    }
}
