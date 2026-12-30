package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AdbInfo
import com.example.model.SpecRow
import com.example.model.StatusTone
import com.example.ui.components.BonnetMaterialShapes
import com.example.ui.components.DiagnosticCard
import com.example.ui.components.ExpressiveSpecGroup
import com.example.ui.components.NoticeBanner
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AppIcons
import com.example.ui.theme.DeviceInfoMotion
import com.example.ui.theme.ExpressiveGroupShapes
import com.example.ui.theme.rememberReducedMotionEnabled
import com.example.util.AccessStatusToneMapper

private data class GuideStep(
    val number: Int,
    val title: String,
    val detail: String
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AdbStatusCard(
    adb: AdbInfo,
    onCopy: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberReducedMotionEnabled()

    val scheme = MaterialTheme.colorScheme
    DiagnosticCard(
        modifier = modifier.testTag("access_adb_card")
    ) {
        SectionHeader(
            title = "ADB & Debugging",
            subtitle = "USB debugging state, authorization & properties",
            icon = AppIcons.Outlined.Adb,
            iconShape = BonnetMaterialShapes.Clover4.toShape(),
            iconContainerColor = scheme.secondaryContainer,
            iconTint = scheme.onSecondaryContainer,
            trailing = {
                StatusPill(
                    text = adb.statusHeadline,
                    tone = adb.statusTone
                )
            }
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = adb.statusExplanation,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        AnimatedVisibility(
            visible = adb.usbDebuggingEnabled == false,
            enter = DeviceInfoMotion.bannerEnter(reducedMotion),
            exit = DeviceInfoMotion.bannerExit(reducedMotion)
        ) {
            Column {
                Spacer(modifier = Modifier.height(12.dp))
                NoticeBanner(
                    text = "USB debugging is currently disabled. Follow the USB Debugging Guide below if you need to configure wired ADB access.",
                    tone = StatusTone.CRITICAL,
                    icon = Icons.Outlined.Info,
                    modifier = Modifier.testTag("adb_disabled_empty_state")
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        val baseRows = remember(adb) {
            listOf(
                SpecRow(
                    label = "USB Debugging Toggle",
                    value = when (adb.usbDebuggingEnabled) {
                        true -> "Enabled"
                        false -> "Disabled"
                        null -> "Restricted / Unavailable"
                    },
                    note = "System setting toggle only; does not prove a computer is connected",
                    tone = AccessStatusToneMapper.mapUsbDebuggingToggleTone(adb.usbDebuggingEnabled)
                ),
                SpecRow(
                    label = "Authorized USB Connection",
                    value = adb.usbConnectionSummary,
                    tone = AccessStatusToneMapper.mapAdbTone(adb.authorizationState)
                ),
                SpecRow(
                    label = "Developer Options",
                    value = when (adb.developerOptionsEnabled) {
                        true -> "Enabled"
                        false -> "Disabled"
                        null -> "Restricted / Unavailable"
                    },
                    tone = AccessStatusToneMapper.mapDeveloperOptionsTone(adb.developerOptionsEnabled)
                )
            ) + adb.adbProperties
        }

        ExpressiveSpecGroup(rows = baseRows, onCopy = onCopy)

        val combinedRestrictionNote = remember(adb.restrictionNotes) {
            val cleaned = adb.restrictionNotes.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
            when {
                cleaned.isEmpty() -> null
                cleaned.size == 1 -> cleaned.first()
                else -> cleaned.joinToString("\n") { "• $it" }
            }
        }
        if (combinedRestrictionNote != null) {
            Spacer(modifier = Modifier.height(12.dp))
            NoticeBanner(
                text = combinedRestrictionNote,
                tone = StatusTone.NEUTRAL,
                icon = Icons.Outlined.Info
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun UsbDebuggingGuideCard(
    adb: AdbInfo,
    onOpenUsbDebuggingSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberReducedMotionEnabled()
    val (pillText, pillTone) = AccessStatusToneMapper.mapUsbGuideBadge(adb)

    val scheme = MaterialTheme.colorScheme
    DiagnosticCard(
        modifier = modifier.testTag("access_usb_debugging_guide_card")
    ) {
        SectionHeader(
            title = "USB Debugging Guide",
            subtitle = "Wired ADB setup & RSA trust",
            icon = AppIcons.Outlined.Usb,
            iconShape = BonnetMaterialShapes.Diamond.toShape(),
            iconContainerColor = scheme.primaryContainer,
            iconTint = scheme.onPrimaryContainer,
            trailing = { StatusPill(text = pillText, tone = pillTone) }
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "USB debugging exposes ADB over a wired USB cable, but commands are blocked until you explicitly approve the computer's RSA authorization prompt.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        AnimatedVisibility(
            visible = adb.developerOptionsEnabled == false || adb.usbDebuggingEnabled == false,
            enter = DeviceInfoMotion.bannerEnter(reducedMotion),
            exit = DeviceInfoMotion.bannerExit(reducedMotion)
        ) {
            Column {
                Spacer(modifier = Modifier.height(12.dp))
                val emptyMessage = if (adb.developerOptionsEnabled == false) {
                    "Developer options are currently disabled. Unlock Build number in About phone first before enabling USB debugging."
                } else {
                    "USB debugging is currently turned off. Follow the steps below to enable wired debugging when needed."
                }
                NoticeBanner(
                    text = emptyMessage,
                    tone = StatusTone.CRITICAL,
                    icon = Icons.Outlined.Info,
                    modifier = Modifier.testTag("usb_guide_empty_state")
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        GuideStepList(steps = UsbGuideSteps)

        Spacer(modifier = Modifier.height(14.dp))

        Column(modifier = Modifier.fillMaxWidth()) {
            if (adb.developerOptionsEnabled == false) {
                FilledTonalButton(
                    onClick = onOpenUsbDebuggingSettings,
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("open_usb_debugging_settings_button")
                ) {
                    Icon(Icons.Outlined.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Open About Phone Settings")
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Opens About phone so you can tap Build number 7 times.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Button(
                    onClick = onOpenUsbDebuggingSettings,
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("open_usb_debugging_settings_button")
                ) {
                    Icon(Icons.Outlined.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Open Developer Options")
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Opens Android Developer options to toggle USB debugging or revoke authorizations.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private val UsbGuideSteps = listOf(
    GuideStep(
        number = 1,
        title = "Enable Developer Options",
        detail = "Open Settings → About phone and tap Build number 7 times until \"You are now a developer!\" appears (confirm your lock screen PIN if prompted)."
    ),
    GuideStep(
        number = 2,
        title = "Enable USB Debugging",
        detail = "Open Settings → System → Developer options, locate USB debugging, and turn it on."
    ),
    GuideStep(
        number = 3,
        title = "Connect to Your Computer",
        detail = "Use a data-capable USB cable (not a charge-only cable), choose File Transfer (MTP) if needed, and run \"adb devices\" on your computer."
    ),
    GuideStep(
        number = 4,
        title = "Understand the RSA Authorization Prompt",
        detail = "On first connection, Android shows \"Allow USB debugging?\" with the computer's RSA key fingerprint. Only tap Allow if you trust that computer—Bonnet cannot bypass or auto-approve this check."
    ),
    GuideStep(
        number = 5,
        title = "Revoke Authorized Computers",
        detail = "To remove trust from previously authorized computers at any time, open Developer options → Revoke USB debugging authorizations."
    )
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun GuideStepList(steps: List<GuideStep>) {
    val scheme = MaterialTheme.colorScheme
    val cookieShape = BonnetMaterialShapes.Cookie9.toShape()
    val cloverShape = BonnetMaterialShapes.Cookie7.toShape()
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.5.dp)
    ) {
        steps.forEachIndexed { index, step ->
            val shape = ExpressiveGroupShapes.forIndex(index, steps.size)
            val stepShape = if (index % 2 == 0) cookieShape else cloverShape
            val (badgeBg, badgeFg) = when (index % 3) {
                0 -> scheme.primaryContainer to scheme.onPrimaryContainer
                1 -> scheme.secondaryContainer to scheme.onSecondaryContainer
                else -> scheme.tertiaryContainer to scheme.onTertiaryContainer
            }
            Surface(
                shape = shape,
                color = scheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Surface(
                        shape = stepShape,
                        color = badgeBg,
                        modifier = Modifier
                            .padding(top = 1.dp)
                            .size(30.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = step.number.toString(),
                                style = MaterialTheme.typography.labelMedium,
                                color = badgeFg,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = step.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = step.detail,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
