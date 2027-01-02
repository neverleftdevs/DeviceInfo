package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.model.StatusTone
import com.example.report.PdfExportUiState
import com.example.ui.theme.AppIcons
import com.example.ui.theme.DeviceInfoMotion
import com.example.ui.theme.MonoCaptionStyle
import com.example.ui.theme.rememberReducedMotionEnabled

sealed interface PdfExportDialogStage {
    data object Options : PdfExportDialogStage
    data class InProgress(val state: PdfExportUiState) : PdfExportDialogStage
    data class Success(val fileName: String, val canShare: Boolean) : PdfExportDialogStage
    data class Error(val message: String) : PdfExportDialogStage
}

/**
 * Material 3 Expressive modal for configuring, generating, and sharing the diagnostic PDF report.
 * Delegates all snapshot creation, PDF rendering, and SAF persistence to the existing ViewModel flow.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PdfReportExportDialog(
    stage: PdfExportDialogStage,
    includeFullIpAddress: Boolean,
    onToggleIncludeFullIp: (Boolean) -> Unit,
    onGeneratePdf: () -> Unit,
    onShareSavedPdf: () -> Unit,
    onSaveAnotherCopy: () -> Unit,
    onDismiss: () -> Unit,
    onOpenSummaryCard: (() -> Unit)? = null
) {
    val reducedMotion = rememberReducedMotionEnabled()
    val scheme = MaterialTheme.colorScheme
    val isDismissable = stage !is PdfExportDialogStage.InProgress

    Dialog(
        onDismissRequest = { if (isDismissable) onDismiss() },
        properties = DialogProperties(
            dismissOnBackPress = isDismissable,
            dismissOnClickOutside = isDismissable,
            usePlatformDefaultWidth = false
        )
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = scheme.surfaceContainerLow,
            tonalElevation = 0.dp,
            border = beszelCardBorder(0.9f),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .testTag("pdf_export_dialog")
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                ExpressiveHeroBloomBackdrop(
                    primaryBloomColor = when (stage) {
                        is PdfExportDialogStage.Success -> scheme.secondary
                        is PdfExportDialogStage.Error -> scheme.error
                        else -> scheme.tertiary
                    },
                    secondaryBloomColor = scheme.primary,
                    dotColor = scheme.onSurface.copy(alpha = 0.065f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                )

                AnimatedContent(
                    targetState = stage,
                    contentKey = { s ->
                        when (s) {
                            PdfExportDialogStage.Options -> "options"
                            is PdfExportDialogStage.InProgress -> "progress"
                            is PdfExportDialogStage.Success -> "success"
                            is PdfExportDialogStage.Error -> "error"
                        }
                    },
                    transitionSpec = { DeviceInfoMotion.stateCrossFade(reducedMotion) },
                    label = "pdf_export_stage"
                ) { current ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        when (current) {
                            PdfExportDialogStage.Options -> {
                                MaterialShapeBadge(
                                    polygon = BonnetMaterialShapes.Cookie9,
                                    containerColor = scheme.tertiaryContainer,
                                    size = 64.dp,
                                    rotationDegrees = 10f
                                ) {
                                    Icon(
                                        imageVector = AppIcons.Outlined.PictureAsPdf,
                                        contentDescription = null,
                                        tint = scheme.onTertiaryContainer,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = stringResource(R.string.export_report_title),
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                    color = scheme.onSurface,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Creates a complete hardware, OS, battery, storage, access, and sensor report PDF on-device.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = scheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(16.dp))

                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = scheme.surfaceContainer,
                                    border = BorderStroke(0.75.dp, scheme.outlineVariant.copy(alpha = 0.65f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .minimumInteractiveComponentSize()
                                        .clickable { onToggleIncludeFullIp(!includeFullIpAddress) }
                                        .testTag("pdf_include_full_ip_row")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = includeFullIpAddress,
                                            onCheckedChange = onToggleIncludeFullIp,
                                            modifier = Modifier.testTag("pdf_include_full_ip_checkbox")
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Include full IP address",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = scheme.onSurface
                                            )
                                            Text(
                                                text = "Masked by default (e.g., 192.168.*.*) for safer sharing",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = scheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(18.dp))

                                val ctaInteraction = remember { MutableInteractionSource() }
                                Button(
                                    onClick = onGeneratePdf,
                                    interactionSource = ctaInteraction,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("pdf_export_confirm_button")
                                ) {
                                    Icon(
                                        imageVector = AppIcons.Outlined.PictureAsPdf,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Generate PDF Report",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                    )
                                }
                                if (onOpenSummaryCard != null) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    OutlinedButton(
                                        onClick = onOpenSummaryCard,
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 46.dp)
                                            .testTag("pdf_export_summary_card_button")
                                    ) {
                                        Icon(
                                            imageVector = AppIcons.Lucide.Share2,
                                            contentDescription = null,
                                            modifier = Modifier.size(17.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Share Summary Card (PNG / MD / JSON)")
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                TextButton(
                                    onClick = onDismiss,
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Text("Cancel")
                                }
                            }

                            is PdfExportDialogStage.InProgress -> {
                                val isWriting = current.state == PdfExportUiState.WritingPdf
                                MorphingMaterialShapeBadge(
                                    startPolygon = BonnetMaterialShapes.Cookie9,
                                    endPolygon = BonnetMaterialShapes.SoftBurst,
                                    morphed = isWriting,
                                    containerColor = scheme.primaryContainer,
                                    size = 72.dp
                                ) {
                                    Icon(
                                        imageVector = AppIcons.Outlined.PictureAsPdf,
                                        contentDescription = null,
                                        tint = scheme.onPrimaryContainer,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = if (isWriting) "Writing PDF file..." else "Preparing device snapshot...",
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = scheme.onSurface,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = if (isWriting) {
                                        "Formatting diagnostic sections, tables & sensors"
                                    } else {
                                        "Capturing live telemetry safely on-device"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = scheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(18.dp))
                                ExpressiveWavyLinearProgress(
                                    progress = if (isWriting) 0.78f else 0.36f,
                                    accentColor = scheme.primary,
                                    trackColor = scheme.surfaceContainerHighest,
                                    strokeWidth = 6.dp,
                                    amplitude = 3.5.dp,
                                    wavelength = 24.dp,
                                    animateWave = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("pdf_export_progress_bar")
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                            }

                            is PdfExportDialogStage.Success -> {
                                MaterialShapeBadge(
                                    polygon = BonnetMaterialShapes.Sunny,
                                    containerColor = scheme.secondaryContainer,
                                    size = 74.dp
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.CheckCircle,
                                        contentDescription = null,
                                        tint = scheme.onSecondaryContainer,
                                        modifier = Modifier.size(34.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                StatusPill(text = "Saved", tone = StatusTone.POSITIVE)
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "PDF Report Ready",
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                    color = scheme.onSurface,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = scheme.surfaceContainer,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = current.fileName,
                                        style = MonoCaptionStyle,
                                        color = scheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(16.dp))
                                if (current.canShare) {
                                    Button(
                                        onClick = onShareSavedPdf,
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("pdf_export_share_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Share,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            "Share PDF Report",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FilledTonalButton(
                                        onClick = onSaveAnotherCopy,
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 46.dp)
                                            .testTag("pdf_export_save_again_button")
                                    ) {
                                        Text("Save Again", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    OutlinedButton(
                                        onClick = onDismiss,
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 46.dp)
                                            .testTag("pdf_export_done_button")
                                    ) {
                                        Text("Done", maxLines = 1)
                                    }
                                }
                            }

                            is PdfExportDialogStage.Error -> {
                                MaterialShapeBadge(
                                    polygon = BonnetMaterialShapes.SoftBurst,
                                    containerColor = scheme.errorContainer,
                                    size = 68.dp
                                ) {
                                    Icon(
                                        imageVector = AppIcons.Outlined.ErrorOutline,
                                        contentDescription = null,
                                        tint = scheme.onErrorContainer,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "Export failed",
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = scheme.onSurface,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = current.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = scheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Button(
                                    onClick = onGeneratePdf,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 46.dp)
                                ) {
                                    Text("Try Again")
                                }
                                TextButton(
                                    onClick = onDismiss,
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Text("Close")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
