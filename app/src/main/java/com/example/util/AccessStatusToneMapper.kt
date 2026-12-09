package com.example.util

import com.example.model.AdbAuthorizationState
import com.example.model.AdbInfo
import com.example.model.RootDetectionState
import com.example.model.RootStatusInfo
import com.example.model.ShizukuConnectionState
import com.example.model.ShizukuStatusInfo
import com.example.model.StatusTone

/**
 * Centralized status-to-colour tone mapping across DeviceInfo.
 *
 * Colour contract:
 * - POSITIVE (GREEN): Access/permission granted, service connected, or verified usable.
 * - CRITICAL (RED): Access denied, permission missing, disabled, not detected, or unavailable.
 * - WARNING (AMBER): Limited, partially available, restricted, pending, or requires attention.
 * - NEUTRAL (GREY): Genuinely indeterminate or not applicable (never used for a failed check).
 */
object AccessStatusToneMapper {

    fun mapRootTone(
        state: RootDetectionState,
        rootAccessVerified: Boolean? = null
    ): StatusTone = when (state) {
        RootDetectionState.ROOT_ACCESS_AVAILABLE -> StatusTone.POSITIVE
        RootDetectionState.ROOT_DETECTED_NO_ACCESS ->
            if (rootAccessVerified == false) StatusTone.CRITICAL else StatusTone.WARNING
        RootDetectionState.ROOT_MANAGER_ONLY ->
            if (rootAccessVerified == false) StatusTone.CRITICAL else StatusTone.WARNING
        RootDetectionState.NOT_DETECTED -> StatusTone.CRITICAL
        RootDetectionState.UNKNOWN -> StatusTone.NEUTRAL
    }

    fun mapRootTone(root: RootStatusInfo): StatusTone =
        mapRootTone(root.state, root.rootAccessVerified)

    fun mapRootVerificationTone(rootAccessVerified: Boolean?): StatusTone = when (rootAccessVerified) {
        true -> StatusTone.POSITIVE
        false -> StatusTone.CRITICAL
        null -> StatusTone.WARNING
    }

    fun mapRootAccessCardLabel(rootAccessVerified: Boolean?): String =
        if (rootAccessVerified == true) "Available" else "Not Available"

    fun mapRootAccessCardTone(rootAccessVerified: Boolean?): StatusTone =
        if (rootAccessVerified == true) StatusTone.POSITIVE else StatusTone.CRITICAL

    fun mapRootManagerTone(
        detectedManager: String,
        rootAccessVerified: Boolean?
    ): StatusTone = when {
        detectedManager == "Not Detected" -> StatusTone.CRITICAL
        rootAccessVerified == true -> StatusTone.POSITIVE
        else -> StatusTone.WARNING
    }

    fun mapShizukuTone(state: ShizukuConnectionState): StatusTone = when (state) {
        ShizukuConnectionState.CONNECTED -> StatusTone.POSITIVE
        ShizukuConnectionState.CONNECTING -> StatusTone.WARNING
        ShizukuConnectionState.PERMISSION_REQUIRED,
        ShizukuConnectionState.NOT_RUNNING,
        ShizukuConnectionState.NOT_INSTALLED,
        ShizukuConnectionState.CONNECTION_FAILED -> StatusTone.CRITICAL
    }

    fun mapShizukuInstalledTone(status: ShizukuStatusInfo): StatusTone = when {
        !status.isInstalled -> StatusTone.CRITICAL
        status.state == ShizukuConnectionState.CONNECTED -> StatusTone.POSITIVE
        else -> StatusTone.WARNING
    }

    fun mapShizukuServiceTone(status: ShizukuStatusInfo): StatusTone = when {
        !status.isServiceRunning -> StatusTone.CRITICAL
        status.state == ShizukuConnectionState.CONNECTED -> StatusTone.POSITIVE
        else -> StatusTone.WARNING
    }

    fun mapShizukuPermissionTone(status: ShizukuStatusInfo): StatusTone = when {
        status.permissionGranted == true && status.binderAccessible && !status.isPreV11 -> StatusTone.POSITIVE
        status.permissionGranted == true -> StatusTone.WARNING
        status.permissionGranted == false -> StatusTone.CRITICAL
        status.permissionGranted == null && status.isServiceRunning -> StatusTone.WARNING
        else -> StatusTone.CRITICAL
    }

    fun mapShizukuBinderTone(status: ShizukuStatusInfo): StatusTone = when {
        !status.binderAccessible -> StatusTone.CRITICAL
        status.state == ShizukuConnectionState.CONNECTED -> StatusTone.POSITIVE
        else -> StatusTone.WARNING
    }

    fun mapAdbTone(state: AdbAuthorizationState): StatusTone = when (state) {
        AdbAuthorizationState.AUTHORIZED -> StatusTone.POSITIVE
        AdbAuthorizationState.DISABLED,
        AdbAuthorizationState.ENABLED_NOT_AUTHORIZED -> StatusTone.CRITICAL
        AdbAuthorizationState.ENABLED_AUTHORIZATION_RESTRICTED,
        AdbAuthorizationState.RESTRICTED -> StatusTone.WARNING
        AdbAuthorizationState.UNKNOWN -> StatusTone.NEUTRAL
    }

    fun mapUsbDebuggingToggleTone(enabled: Boolean?): StatusTone = when (enabled) {
        true -> StatusTone.WARNING
        false -> StatusTone.CRITICAL
        null -> StatusTone.WARNING
    }

    fun mapDeveloperOptionsTone(enabled: Boolean?): StatusTone = when (enabled) {
        true -> StatusTone.WARNING
        false -> StatusTone.CRITICAL
        null -> StatusTone.WARNING
    }

    fun mapUsbGuideBadge(adb: AdbInfo): Pair<String, StatusTone> = when {
        adb.usbDebuggingEnabled == false -> "Disabled" to StatusTone.CRITICAL
        adb.developerOptionsEnabled == false -> "Dev Options Off" to StatusTone.CRITICAL
        adb.usbDebuggingEnabled == true -> when (adb.authorizationState) {
            AdbAuthorizationState.AUTHORIZED -> "Authorized" to StatusTone.POSITIVE
            AdbAuthorizationState.ENABLED_NOT_AUTHORIZED -> "Not Authorized" to StatusTone.CRITICAL
            AdbAuthorizationState.ENABLED_AUTHORIZATION_RESTRICTED -> "Auth Unverified" to StatusTone.WARNING
            AdbAuthorizationState.RESTRICTED -> "Restricted" to StatusTone.WARNING
            AdbAuthorizationState.DISABLED -> "Disabled" to StatusTone.CRITICAL
            AdbAuthorizationState.UNKNOWN -> "Unknown" to StatusTone.NEUTRAL
        }
        else -> "Restricted" to StatusTone.WARNING
    }
}
