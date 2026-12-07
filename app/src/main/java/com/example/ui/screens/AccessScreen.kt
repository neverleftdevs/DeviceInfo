package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Adb
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.AccessInfo
import com.example.model.AdbInfo
import com.example.model.RootDetectionState
import com.example.model.RootStatusInfo
import com.example.model.ShizukuConnectionState
import com.example.model.ShizukuStatusInfo
import com.example.model.SpecRow
import com.example.model.StatusTone
import com.example.ui.components.DiagnosticCard
import com.example.ui.components.NoticeBanner
import com.example.ui.components.SectionHeader
import com.example.ui.components.SpecRowItem
import com.example.ui.components.StatusPill

@Composable
fun AccessScreen(
    access: AccessInfo,
    isVerifyingRoot: Boolean,
    onVerifyRootAccess: () -> Unit,
    onRequestShizukuPermission: () -> Unit,
    onCopy: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showRootConfirmDialog by rememberSaveable { mutableStateOf(false) }

    if (showRootConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showRootConfirmDialog = false },
            icon = { Icon(Icons.Outlined.AdminPanelSettings, contentDescription = null) },
            title = { Text("Verify Root Access?") },
            text = {
                Text(
                    "DeviceInfo will run a single read-only command (`su -c id`) to confirm whether superuser (uid=0) access is actively granted. Your root manager may display an authorization prompt. No system files are modified."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showRootConfirmDialog = false
                        onVerifyRootAccess()
                    },
                    modifier = Modifier.testTag("confirm_verify_root_button")
                ) {
                    Text("Run Check")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRootConfirmDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("access_screen_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "root_card") {
            RootStatusCard(
                root = access.root,
                isVerifying = isVerifyingRoot,
                onRequestVerify = { showRootConfirmDialog = true },
                onCopy = onCopy
            )
        }

        item(key = "shizuku_card") {
            ShizukuStatusCard(
                shizuku = access.shizuku,
                onRequestPermission = onRequestShizukuPermission,
                onCopy = onCopy
            )
        }

        item(key = "adb_card") {
            AdbStatusCard(
                adb = access.adb,
                onCopy = onCopy
            )
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun RootStatusCard(
    root: RootStatusInfo,
    isVerifying: Boolean,
    onRequestVerify: () -> Unit,
    onCopy: (String, String) -> Unit
) {
    val tone = when (root.state) {
        RootDetectionState.ROOT_ACCESS_AVAILABLE -> StatusTone.INFO
        RootDetectionState.ROOT_DETECTED_NO_ACCESS -> StatusTone.WARNING
        RootDetectionState.ROOT_MANAGER_ONLY -> StatusTone.WARNING
        RootDetectionState.NOT_DETECTED -> StatusTone.POSITIVE
        RootDetectionState.UNKNOWN -> StatusTone.NEUTRAL
    }

    DiagnosticCard(modifier = Modifier.testTag("access_root_card")) {
        SectionHeader(
            title = "Root Status",
            subtitle = "Passive detection & explicit verification",
            icon = Icons.Outlined.AdminPanelSettings,
            trailing = { StatusPill(text = root.headline, tone = tone) }
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = root.explanation,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(12.dp))

        val rows = buildList {
            add(
                SpecRow(
                    label = "Root Access Availability",
                    value = when (root.rootAccessVerified) {
                        true -> "Granted & Verified (uid=0)"
                        false -> "Not Granted / Unavailable"
                        null -> "Not Tested (Requires User Action)"
                    },
                    tone = when (root.rootAccessVerified) {
                        true -> StatusTone.INFO
                        false -> StatusTone.NEUTRAL
                        null -> StatusTone.NEUTRAL
                    }
                )
            )
            add(
                SpecRow(
                    label = "su Binary",
                    value = if (root.suBinaryFound) "Detected (${root.suBinaryPaths.size} path)" else "Not Found",
                    note = root.suBinaryPaths.takeIf { it.isNotEmpty() }?.joinToString(", "),
                    isMonospace = root.suBinaryFound
                )
            )
            add(SpecRow("Magisk", if (root.magiskInstalled) "Manager Installed" else "Not Detected"))
            add(SpecRow("KernelSU", if (root.kernelSuInstalled) "Manager Installed" else "Not Detected"))
            add(SpecRow("APatch", if (root.aPatchInstalled) "Manager Installed" else "Not Detected"))
            if (root.installedManagers.isNotEmpty()) {
                add(
                    SpecRow(
                        label = "Detected Root Manager Packages",
                        value = root.installedManagers.joinToString("\n") { mgr ->
                            val ver = mgr.versionName?.let { " v$it" }.orEmpty()
                            "${mgr.name} (${mgr.packageName})$ver"
                        },
                        isMonospace = true
                    )
                )
            }
            add(
                SpecRow(
                    label = "BusyBox Binary",
                    value = if (root.busyBoxFound) "Detected" else "Not Found"
                )
            )
        }

        rows.forEachIndexed { idx, row ->
            SpecRowItem(row = row, onCopy = onCopy, showDivider = idx < rows.lastIndex)
        }

        Spacer(modifier = Modifier.height(12.dp))
        root.checkNotes.forEach { note ->
            NoticeBanner(
                text = note,
                tone = StatusTone.NEUTRAL,
                icon = Icons.Outlined.Info
            )
            Spacer(modifier = Modifier.height(8.dp))
        }

        Spacer(modifier = Modifier.height(4.dp))
        FilledTonalButton(
            onClick = onRequestVerify,
            enabled = !isVerifying,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("verify_root_access_button")
        ) {
            if (isVerifying) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Checking Root Access...")
            } else {
                Icon(Icons.Outlined.Security, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Verify Root Access (Explicit)")
            }
        }
    }
}

@Composable
private fun ShizukuStatusCard(
    shizuku: ShizukuStatusInfo,
    onRequestPermission: () -> Unit,
    onCopy: (String, String) -> Unit
) {
    val tone = when (shizuku.state) {
        ShizukuConnectionState.AUTHORIZED_AND_ACCESSIBLE -> StatusTone.POSITIVE
        ShizukuConnectionState.RUNNING_UNAUTHORIZED -> StatusTone.WARNING
        ShizukuConnectionState.INSTALLED_NOT_RUNNING -> StatusTone.INFO
        ShizukuConnectionState.NOT_INSTALLED -> StatusTone.NEUTRAL
        ShizukuConnectionState.UNAVAILABLE -> StatusTone.CRITICAL
    }

    DiagnosticCard(modifier = Modifier.testTag("access_shizuku_card")) {
        SectionHeader(
            title = "Shizuku Integration",
            subtitle = "Official dev.rikka.shizuku API",
            icon = Icons.Outlined.Terminal,
            trailing = { StatusPill(text = shizuku.headline, tone = tone) }
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = shizuku.explanation,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(12.dp))

        val rows = listOf(
            SpecRow(
                "Connection Status",
                shizuku.headline,
                tone = tone
            ),
            SpecRow(
                "Shizuku Installed",
                if (shizuku.isInstalled) "Yes (${shizuku.installedVersion ?: "Installed"})" else "No",
                isMonospace = shizuku.isInstalled
            ),
            SpecRow(
                "Service Running",
                if (shizuku.isServiceRunning) "Running" else "Stopped / Unavailable"
            ),
            SpecRow(
                "API Version",
                shizuku.apiVersion?.let { "v$it" } ?: "Unavailable",
                isMonospace = shizuku.apiVersion != null
            ),
            SpecRow(
                "App Permission",
                when (shizuku.permissionGranted) {
                    true -> "Authorized"
                    false -> "Not Authorized"
                    null -> "Unavailable"
                }
            ),
            SpecRow(
                "Binder Accessibility",
                if (shizuku.binderAccessible) "Accessible (Ping OK)" else "Not Reachable"
            )
        )
        rows.forEachIndexed { idx, row ->
            SpecRowItem(row = row, onCopy = onCopy, showDivider = idx < rows.lastIndex)
        }

        if (shizuku.state == ShizukuConnectionState.RUNNING_UNAUTHORIZED) {
            Spacer(modifier = Modifier.height(14.dp))
            Button(
                onClick = onRequestPermission,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("request_shizuku_permission_button")
            ) {
                Icon(Icons.Outlined.Key, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Request Shizuku Permission")
            }
        }
    }
}

@Composable
private fun AdbStatusCard(
    adb: AdbInfo,
    onCopy: (String, String) -> Unit
) {
    DiagnosticCard(modifier = Modifier.testTag("access_adb_card")) {
        SectionHeader(
            title = "ADB & Debugging",
            subtitle = "USB & wireless debugging state",
            icon = Icons.Outlined.Adb,
            trailing = {
                val enabled = adb.usbDebuggingEnabled == true || adb.wirelessDebuggingEnabled == true
                StatusPill(
                    text = if (enabled) "Active" else "Off",
                    tone = if (enabled) StatusTone.WARNING else StatusTone.NEUTRAL
                )
            }
        )
        Spacer(modifier = Modifier.height(10.dp))

        val baseRows = listOf(
            SpecRow(
                "USB Debugging",
                when (adb.usbDebuggingEnabled) {
                    true -> "Enabled"
                    false -> "Disabled"
                    null -> "Restricted / Unavailable"
                }
            ),
            SpecRow(
                "Wireless Debugging",
                when (adb.wirelessDebuggingEnabled) {
                    true -> "Enabled"
                    false -> "Disabled"
                    null -> "Restricted / Unavailable"
                }
            ),
            SpecRow(
                "Developer Options",
                when (adb.developerOptionsEnabled) {
                    true -> "Enabled"
                    false -> "Disabled"
                    null -> "Restricted / Unavailable"
                }
            )
        ) + adb.adbProperties

        baseRows.forEachIndexed { idx, row ->
            SpecRowItem(row = row, onCopy = onCopy, showDivider = idx < baseRows.lastIndex)
        }

        if (adb.restrictionNotes.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            adb.restrictionNotes.forEach { note ->
                NoticeBanner(
                    text = note,
                    tone = StatusTone.NEUTRAL,
                    icon = Icons.Outlined.Info
                )
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}
