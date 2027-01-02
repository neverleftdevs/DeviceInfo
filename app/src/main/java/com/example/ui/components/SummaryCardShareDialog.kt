package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.DeviceDiagnosticsSnapshot
import com.example.report.DeviceSummaryExporter
import com.example.ui.theme.AppIcons

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SummaryCardShareDialog(
    snapshot: DeviceDiagnosticsSnapshot,
    appVersion: String,
    maskIpAddresses: Boolean,
    onToggleMaskIp: (Boolean) -> Unit,
    onSharePng: () -> Unit,
    onSavePng: () -> Unit,
    onCopyMarkdown: (String) -> Unit,
    onShareMarkdown: (String) -> Unit,
    onCopyJson: (String) -> Unit,
    onShareJson: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val model = remember(snapshot, appVersion, maskIpAddresses) {
        DeviceSummaryExporter.buildModel(
            snapshot = snapshot,
            appVersion = appVersion,
            maskIpAddresses = maskIpAddresses
        )
    }
    val markdownText = remember(snapshot, appVersion, maskIpAddresses) {
        DeviceSummaryExporter.toMarkdown(
            snapshot = snapshot,
            appVersion = appVersion,
            maskIpAddresses = maskIpAddresses
        )
    }
    val jsonText = remember(snapshot, appVersion, maskIpAddresses) {
        DeviceSummaryExporter.toJson(
            snapshot = snapshot,
            appVersion = appVersion,
            maskIpAddresses = maskIpAddresses
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = scheme.surfaceContainerLow,
            border = beszelCardBorder(0.9f),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .testTag("summary_card_share_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MaterialShapeBadge(
                        polygon = BonnetMaterialShapes.Cookie7,
                        containerColor = scheme.primaryContainer,
                        size = 44.dp
                    ) {
                        Icon(
                            imageVector = AppIcons.Lucide.Share2,
                            contentDescription = null,
                            tint = scheme.onPrimaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Shareable Summary Card",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = scheme.onSurface
                        )
                        Text(
                            text = "Quick PNG, Markdown, or JSON snapshot for support threads",
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant
                        )
                    }
                }

                // Live Midnight Preview Card
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF0D0B21),
                    border = BorderStroke(0.75.dp, Color(0x28FFFFFF)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("summary_card_preview")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            Color(0xFF5965FF),
                                            Color(0xFF424CE0),
                                            Color(0xFF3438B0)
                                        )
                                    )
                                )
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "BONNET · DEVICE SNAPSHOT",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.8.sp
                                    ),
                                    color = Color(0xFFD6E4FF)
                                )
                                Text(
                                    text = model.deviceTitle,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = model.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFE0E2FF),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            model.metrics.chunked(2).forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    pair.forEach { metric ->
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = Color(0xFF19183A),
                                            border = BorderStroke(0.5.dp, Color(0x18FFFFFF)),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(10.dp),
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Text(
                                                    text = metric.label,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color(0xFFA3A5C9),
                                                    maxLines = 1
                                                )
                                                Text(
                                                    text = metric.value,
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = Color.White,
                                                    maxLines = 1
                                                )
                                                Text(
                                                    text = metric.detail,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color(metric.accentHex),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFF19183A),
                            border = BorderStroke(0.5.dp, Color(0x18FFFFFF)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                model.specRows.take(5).forEachIndexed { idx, (k, v) ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = k,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFFA3A5C9),
                                            modifier = Modifier.padding(end = 8.dp)
                                        )
                                        Text(
                                            text = v,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (idx < 4) {
                                        HorizontalDivider(color = Color(0x14FFFFFF))
                                    }
                                }
                            }
                        }
                    }
                }

                // Privacy toggle
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = scheme.surfaceContainer,
                    border = BorderStroke(0.75.dp, scheme.outlineVariant.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .minimumInteractiveComponentSize()
                        .clickable { onToggleMaskIp(!maskIpAddresses) }
                        .testTag("summary_card_redact_ip_row")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = maskIpAddresses,
                            onCheckedChange = onToggleMaskIp,
                            modifier = Modifier.testTag("summary_card_redact_ip_checkbox")
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Redact IP addresses",
                                style = MaterialTheme.typography.titleSmall,
                                color = scheme.onSurface
                            )
                            Text(
                                text = "Masks IPv4/IPv6 octets (recommended for public forums)",
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Image actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onSharePng,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 46.dp)
                            .testTag("summary_share_png_button")
                    ) {
                        Icon(AppIcons.Lucide.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Share Image", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    FilledTonalButton(
                        onClick = onSavePng,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 46.dp)
                            .testTag("summary_save_png_button")
                    ) {
                        Icon(AppIcons.Lucide.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save PNG", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                // Markdown & JSON actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onCopyMarkdown(markdownText) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp)
                            .testTag("summary_copy_md_button")
                    ) {
                        Icon(AppIcons.Lucide.Copy, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Copy MD", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = { onCopyJson(jsonText) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp)
                            .testTag("summary_copy_json_button")
                    ) {
                        Icon(AppIcons.Lucide.Code, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Copy JSON", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextButton(
                        onClick = { onShareMarkdown(markdownText) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("summary_share_md_button")
                    ) {
                        Text("Share MD", maxLines = 1)
                    }
                    TextButton(
                        onClick = { onShareJson(jsonText) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("summary_share_json_button")
                    ) {
                        Text("Share JSON", maxLines = 1)
                    }
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("summary_card_close_button")
                    ) {
                        Text("Close", maxLines = 1)
                    }
                }
            }
        }
    }
}
