package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.AccessInfo
import com.example.model.OverviewCustomizationConfig
import com.example.model.RootStatusInfo
import com.example.model.ShizukuConnectionState
import com.example.model.ShizukuStatusInfo
import com.example.model.SpecRow
import com.example.model.StatusTone
import com.example.ui.components.BonnetMaterialShapes
import com.example.ui.components.DiagnosticCard
import com.example.ui.components.DraggableVerticalCardSlot
import com.example.ui.components.ExpressiveSpecGroup
import com.example.ui.components.NoticeBanner
import com.example.ui.components.ProvideVerticalReorderState
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.verticalReorderContainer
import com.example.ui.theme.AppIcons
import com.example.ui.theme.DeviceInfoMotion
import com.example.ui.theme.rememberReducedMotionEnabled
import com.example.util.AccessStatusToneMapper

@Composable
fun AccessScreen(
    access: AccessInfo,
    isVerifyingRoot: Boolean,
    onVerifyRootAccess: () -> Unit,
    onRequestShizukuPermission: () -> Unit,
    onReconnectShizuku: () -> Unit,
    onOpenShizukuApp: (String) -> Unit,
    onOpenUsbDebuggingSettings: () -> Unit,
    onCopy: (String, String) -> Unit,
    isEditMode: Boolean = false,
    onEnterEditMode: () -> Unit = {},
    accessCardOrder: List<String> = OverviewCustomizationConfig.DEFAULT_ACCESS_CARD_ORDER,
    onReorderAccessCard: (from: Int, to: Int) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    var showRootConfirmDialog by rememberSaveable { mutableStateOf(false) }

    val orderedCards = remember(accessCardOrder) {
        val merged = accessCardOrder.filter { it in OverviewCustomizationConfig.DEFAULT_ACCESS_CARD_ORDER }.toMutableList()
        OverviewCustomizationConfig.DEFAULT_ACCESS_CARD_ORDER.forEach { if (it !in merged) merged.add(it) }
        merged
    }

    if (showRootConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showRootConfirmDialog = false },
            icon = { Icon(AppIcons.Outlined.AdminPanelSettings, contentDescription = null) },
            title = { Text("Verify Root Access?") },
            text = {
                Text(
                    "Bonnet will run a single read-only command ('su -c id') to confirm whether superuser (uid=0) access is actively granted. Your root manager may display an authorization prompt. No system files are modified."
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

    val listState = rememberLazyListState()
    ProvideVerticalReorderState(listState = listState) { verticalReorderState ->
        LazyColumn(
            state = listState,
            userScrollEnabled = !verticalReorderState.isDragging,
            modifier = modifier
                .fillMaxSize()
                .verticalReorderContainer(verticalReorderState)
                .testTag("access_screen_list"),
            contentPadding = PaddingValues(start = 16.dp, top = 14.dp, end = 16.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
        itemsIndexed(
            items = orderedCards,
            key = { _, id -> id },
            contentType = { _, id -> id }
        ) { index, cardId ->
            val label = when (cardId) {
                "root_card" -> "Root Status"
                "shizuku_card" -> "Shizuku Status"
                "adb_card" -> "ADB Status"
                else -> "USB Debugging Guide"
            }
            DraggableVerticalCardSlot(
                itemKey = "access_$cardId",
                label = label,
                index = index,
                itemCount = orderedCards.size,
                isEditMode = isEditMode,
                onEnterEditMode = onEnterEditMode,
                onMove = onReorderAccessCard,
                spacingDp = 16.dp
            ) {
                when (cardId) {
                    "root_card" -> RootStatusCard(
                        root = access.root,
                        isVerifying = isVerifyingRoot,
                        onRequestVerify = { showRootConfirmDialog = true },
                        onCopy = onCopy
                    )
                    "shizuku_card" -> ShizukuStatusCard(
                        shizuku = access.shizuku,
                        onRequestPermission = onRequestShizukuPermission,
                        onReconnect = onReconnectShizuku,
                        onOpenShizukuApp = onOpenShizukuApp,
                        onCopy = onCopy
                    )
                    "adb_card" -> AdbStatusCard(
                        adb = access.adb,
                        onCopy = onCopy
                    )
                    else -> UsbDebuggingGuideCard(
                        adb = access.adb,
                        onOpenUsbDebuggingSettings = onOpenUsbDebuggingSettings
                    )
                }
            }
        }

            item(key = "bottom_spacer", contentType = "spacer") { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun RootStatusCard(
    root: RootStatusInfo,
    isVerifying: Boolean,
    onRequestVerify: () -> Unit,
    onCopy: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val rootAccessLabel = AccessStatusToneMapper.mapRootAccessCardLabel(root.rootAccessVerified)
    val rootAccessTone = AccessStatusToneMapper.mapRootAccessCardTone(root.rootAccessVerified)
    val rootManagerTone = AccessStatusToneMapper.mapRootManagerTone(
        detectedManager = root.detectedRootManager,
        rootAccessVerified = root.rootAccessVerified
    )

    val scheme = MaterialTheme.colorScheme
    DiagnosticCard(
        modifier = modifier.testTag("access_root_card")
    ) {
        SectionHeader(
            title = "Root Status",
            subtitle = "Passive detection & explicit verification",
            icon = AppIcons.Outlined.AdminPanelSettings,
            iconShape = if (root.rootAccessVerified == true) {
                BonnetMaterialShapes.Cookie9.toShape()
            } else {
                BonnetMaterialShapes.Arch.toShape()
            },
            iconContainerColor = scheme.primaryContainer,
            iconTint = scheme.onPrimaryContainer,
            trailing = { StatusPill(text = rootAccessLabel, tone = rootAccessTone) }
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = root.explanation,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(12.dp))

        val rows = remember(root, rootAccessLabel, rootAccessTone, rootManagerTone) {
            buildList {
                add(
                    SpecRow(
                        label = "Root Access",
                        value = rootAccessLabel,
                        tone = rootAccessTone
                    )
                )
                add(
                    SpecRow(
                        label = "Root Manager",
                        value = root.detectedRootManager,
                        tone = rootManagerTone
                    )
                )
                add(
                    SpecRow(
                        label = "su Binary",
                        value = if (root.suBinaryFound) "Detected (${root.suBinaryPaths.size} path)" else "Not Found",
                        note = root.suBinaryPaths.takeIf { it.isNotEmpty() }?.joinToString(", "),
                        isMonospace = root.suBinaryFound,
                        tone = when {
                            !root.suBinaryFound -> StatusTone.CRITICAL
                            root.rootAccessVerified == true -> StatusTone.POSITIVE
                            else -> StatusTone.WARNING
                        }
                    )
                )
                add(
                    SpecRow(
                        label = "BusyBox Binary",
                        value = if (root.busyBoxFound) "Detected" else "Not Found"
                    )
                )
            }
        }

        ExpressiveSpecGroup(rows = rows, onCopy = onCopy)

        val combinedCheckNote = remember(root.checkNotes) {
            val cleaned = root.checkNotes.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
            when {
                cleaned.isEmpty() -> null
                cleaned.size == 1 -> cleaned.first()
                else -> cleaned.joinToString("\n") { "• $it" }
            }
        }
        if (combinedCheckNote != null) {
            Spacer(modifier = Modifier.height(12.dp))
            NoticeBanner(
                text = combinedCheckNote,
                tone = StatusTone.NEUTRAL,
                icon = Icons.Outlined.Info
            )
            Spacer(modifier = Modifier.height(12.dp))
        } else {
            Spacer(modifier = Modifier.height(12.dp))
        }
        FilledTonalButton(
            onClick = onRequestVerify,
            enabled = !isVerifying,
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 46.dp)
                .testTag("verify_root_access_button")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (isVerifying) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Checking Root Access...")
                } else {
                    Icon(AppIcons.Outlined.Security, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Verify Root Access (Explicit)")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ShizukuStatusCard(
    shizuku: ShizukuStatusInfo,
    onRequestPermission: () -> Unit,
    onReconnect: () -> Unit,
    onOpenShizukuApp: (String) -> Unit,
    onCopy: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberReducedMotionEnabled()
    val tone = AccessStatusToneMapper.mapShizukuTone(shizuku.state)

    val scheme = MaterialTheme.colorScheme
    DiagnosticCard(
        modifier = modifier.testTag("access_shizuku_card")
    ) {
        SectionHeader(
            title = "Shizuku Integration",
            subtitle = "Official dev.rikka.shizuku API",
            icon = AppIcons.Outlined.Terminal,
            iconShape = if (shizuku.state == ShizukuConnectionState.CONNECTED) {
                BonnetMaterialShapes.Sunny.toShape()
            } else {
                BonnetMaterialShapes.SoftBurst.toShape()
            },
            iconContainerColor = scheme.tertiaryContainer,
            iconTint = scheme.onTertiaryContainer,
            trailing = { StatusPill(text = shizuku.headline, tone = tone) }
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = shizuku.explanation,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(12.dp))

        val rows = remember(shizuku, tone) {
            buildList {
                add(
                    SpecRow(
                        "Connection Status",
                        shizuku.headline,
                        tone = tone
                    )
                )
                add(
                    SpecRow(
                        "Shizuku Installed",
                        if (shizuku.isInstalled) {
                            val impl = shizuku.implementationName ?: "Shizuku"
                            val ver = shizuku.installedVersion?.let { " ($it)" }.orEmpty()
                            "Yes — $impl$ver"
                        } else {
                            "No"
                        },
                        isMonospace = shizuku.isInstalled,
                        tone = AccessStatusToneMapper.mapShizukuInstalledTone(shizuku)
                    )
                )
                add(
                    SpecRow(
                        "Service Running",
                        if (shizuku.isServiceRunning) "Running" else "Stopped",
                        tone = AccessStatusToneMapper.mapShizukuServiceTone(shizuku)
                    )
                )
                add(
                    SpecRow(
                        "API Version",
                        shizuku.apiVersion?.let { "v$it" } ?: "Unavailable",
                        isMonospace = shizuku.apiVersion != null
                    )
                )
                shizuku.serverUid?.let { uid ->
                    add(
                        SpecRow(
                            "Server Privilege",
                            if (uid == 0) "Root (uid=0)" else "ADB Shell (uid=$uid)",
                            isMonospace = true,
                            tone = if (shizuku.state == ShizukuConnectionState.CONNECTED) StatusTone.POSITIVE else null
                        )
                    )
                }
                add(
                    SpecRow(
                        "App Permission",
                        when (shizuku.permissionGranted) {
                            true -> "Authorized"
                            false -> "Permission Required"
                            null -> if (shizuku.isServiceRunning) "Checking..." else "Unavailable (Service Stopped)"
                        },
                        tone = AccessStatusToneMapper.mapShizukuPermissionTone(shizuku)
                    )
                )
                add(
                    SpecRow(
                        "Binder Accessibility",
                        if (shizuku.binderAccessible) "Accessible (Ping OK)" else "Not Reachable",
                        tone = AccessStatusToneMapper.mapShizukuBinderTone(shizuku)
                    )
                )
            }
        }
        ExpressiveSpecGroup(rows = rows, onCopy = onCopy)

        AnimatedContent(
            targetState = shizuku.state,
            transitionSpec = { DeviceInfoMotion.stateCrossFade(reducedMotion) },
            label = "shizuku_action_state"
        ) { currentState ->
            when (currentState) {
                ShizukuConnectionState.PERMISSION_REQUIRED -> {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        if (shizuku.shouldShowRationale || shizuku.lastPermissionDenied) {
                            Spacer(modifier = Modifier.height(12.dp))
                            NoticeBanner(
                                text = "Authorization was denied or suppressed. You can tap Request Shizuku Permission again or grant Bonnet access directly in the Shizuku app.",
                                tone = StatusTone.CRITICAL,
                                icon = Icons.Outlined.Info
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = onRequestPermission,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 46.dp)
                                .testTag("request_shizuku_permission_button")
                        ) {
                            Icon(AppIcons.Outlined.Key, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Request Shizuku Permission")
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(
                                onClick = onReconnect,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 46.dp)
                                    .testTag("reconnect_shizuku_button")
                            ) {
                                Text("Refresh Status")
                            }
                            shizuku.managerPackageName?.let { pkg ->
                                androidx.compose.material3.OutlinedButton(
                                    onClick = { onOpenShizukuApp(pkg) },
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 46.dp)
                                        .testTag("open_shizuku_app_button")
                                ) {
                                    Text("Open Shizuku")
                                }
                            }
                        }
                    }
                }
                ShizukuConnectionState.CONNECTING -> {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Spacer(modifier = Modifier.height(14.dp))
                        FilledTonalButton(
                            onClick = {},
                            enabled = false,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 46.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Connecting to Shizuku...")
                        }
                    }
                }
                ShizukuConnectionState.NOT_RUNNING,
                ShizukuConnectionState.CONNECTION_FAILED -> {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(
                                onClick = onReconnect,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 46.dp)
                                    .testTag("reconnect_shizuku_button")
                            ) {
                                Text("Reconnect")
                            }
                            shizuku.managerPackageName?.let { pkg ->
                                androidx.compose.material3.OutlinedButton(
                                    onClick = { onOpenShizukuApp(pkg) },
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 46.dp)
                                        .testTag("open_shizuku_app_button")
                                ) {
                                    Text("Open Shizuku")
                                }
                            }
                        }
                    }
                }
                ShizukuConnectionState.CONNECTED,
                ShizukuConnectionState.NOT_INSTALLED -> Unit
            }
        }
    }
}
