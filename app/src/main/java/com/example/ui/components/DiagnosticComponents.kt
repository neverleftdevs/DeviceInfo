package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CopyMode
import com.example.model.SpecRow
import com.example.model.StatusTone
import com.example.ui.theme.AnimatedExpandChevron
import com.example.ui.theme.AppIcons
import com.example.ui.theme.DeviceInfoMotion
import com.example.ui.theme.ExpressiveGroupShapes
import com.example.ui.theme.LocalIsAmoledTheme
import com.example.ui.theme.LocalStatusColors
import com.example.ui.theme.MonoCaptionStyle
import com.example.ui.theme.MonoValueStyle
import com.example.ui.theme.rememberReducedMotionEnabled
import java.util.Locale

private val IconContainerShape14 = RoundedCornerShape(14.dp)
private val SpecRowClipShape = RoundedCornerShape(10.dp)
private val StatusPillShape = CircleShape

@Composable
fun amoledCardBorder(alpha: Float = 0.72f): BorderStroke? =
    if (LocalIsAmoledTheme.current) {
        BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = alpha))
    } else {
        null
    }

@Composable
fun StatusColorsFor(tone: StatusTone): Triple<Color, Color, Color> {
    val colors = LocalStatusColors.current
    val scheme = MaterialTheme.colorScheme
    return when (tone) {
        StatusTone.POSITIVE -> Triple(colors.positive, colors.positiveContainer, colors.onPositiveContainer)
        StatusTone.INFO -> Triple(scheme.primary, scheme.primaryContainer, scheme.onPrimaryContainer)
        StatusTone.WARNING -> Triple(colors.warning, colors.warningContainer, colors.onWarningContainer)
        StatusTone.CRITICAL -> Triple(colors.critical, colors.criticalContainer, colors.onCriticalContainer)
        StatusTone.NEUTRAL -> Triple(scheme.onSurfaceVariant, scheme.surfaceContainerHigh, scheme.onSurfaceVariant)
    }
}

@Composable
private fun statusAccentColor(tone: StatusTone): Color {
    val colors = LocalStatusColors.current
    return when (tone) {
        StatusTone.POSITIVE -> colors.positive
        StatusTone.INFO -> MaterialTheme.colorScheme.primary
        StatusTone.WARNING -> colors.warning
        StatusTone.CRITICAL -> colors.critical
        StatusTone.NEUTRAL -> MaterialTheme.colorScheme.onSurfaceVariant
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier,
    iconShape: Shape = IconContainerShape14,
    iconContainerColor: Color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f),
    iconTint: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            if (icon != null) {
                Surface(
                    shape = iconShape,
                    color = iconContainerColor,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = iconTint,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        if (trailing != null) {
            Spacer(modifier = Modifier.width(8.dp))
            trailing()
        }
    }
}

/**
 * Clean uppercase section kicker inspired by Material 3 Expressive & Android 16 layouts.
 */
@Composable
fun ExpressiveSectionLabel(
    text: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 6.dp, end = 4.dp, top = 4.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = text.uppercase(Locale.US),
            style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.1.sp),
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (trailing != null) {
            trailing()
        }
    }
}

fun semanticIconForTone(tone: StatusTone): ImageVector = when (tone) {
    StatusTone.POSITIVE -> Icons.Rounded.CheckCircle
    StatusTone.WARNING -> Icons.Rounded.Warning
    StatusTone.CRITICAL -> AppIcons.Rounded.Cancel
    StatusTone.INFO -> Icons.Rounded.Info
    StatusTone.NEUTRAL -> AppIcons.AutoMirrored.Rounded.HelpOutline
}

@Composable
fun StatusPill(
    text: String,
    tone: StatusTone,
    modifier: Modifier = Modifier,
    icon: ImageVector? = semanticIconForTone(tone)
) {
    val (accent, container, onContainer) = StatusColorsFor(tone)

    Surface(
        modifier = modifier,
        shape = StatusPillShape,
        color = container
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(13.dp)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(accent)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = onContainer,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun DiagnosticCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = amoledCardBorder(),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            content = content
        )
    }
}

val LocalCopyMode = compositionLocalOf { CopyMode.ALL }

private val importantSpecLabels: Set<String> = setOf(
    "model",
    "device codename",
    "android version",
    "security patch level",
    "build id",
    "build fingerprint",
    "kernel version",
    "processor model",
    "soc model",
    "gpu renderer",
    "total ram",
    "total internal storage",
    "screen resolution",
    "original resolution",
    "override resolution",
    "pixel density",
    "original density",
    "override density",
    "ipv4 address",
    "ipv6 address",
    "ping",
    "download",
    "upload",
    "su binary",
    "package name",
    "apk sha-256",
    "sha-256 fingerprint",
    "sha-1 fingerprint",
    "version name"
)

fun isImportantSpecLabel(label: String): Boolean {
    val normalized = label.trim().lowercase(Locale.US)
    return normalized in importantSpecLabels
}

fun isCopyAllowed(mode: CopyMode, label: String): Boolean = when (mode) {
    CopyMode.ALL -> true
    CopyMode.IMPORTANT -> isImportantSpecLabel(label)
    CopyMode.NONE -> false
}

/**
 * Renders a list of [SpecRow] entries using Material 3 Expressive grouped inset tiles
 * (generous outer corners, crisp tight inner seams, 2.5dp breathing gaps, zero hairline clutter).
 */
@Composable
fun ExpressiveSpecGroup(
    rows: List<SpecRow>,
    onCopy: ((String, String) -> Unit)? = null,
    modifier: Modifier = Modifier,
    tileColor: Color = MaterialTheme.colorScheme.surfaceContainer
) {
    val isAmoled = LocalIsAmoledTheme.current
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.5.dp)
    ) {
        rows.forEachIndexed { index, row ->
            key(row.label, index) {
                val shape = ExpressiveGroupShapes.forIndex(index, rows.size)
                val copyMode = LocalCopyMode.current
                val effectiveOnCopy = if (onCopy != null && isCopyAllowed(copyMode, row.label)) onCopy else null
                val valueColor = if (row.tone != null) {
                    statusAccentColor(row.tone)
                } else {
                    MaterialTheme.colorScheme.onSurface
                }
                val clickHandler = remember(effectiveOnCopy, row.label, row.value) {
                    effectiveOnCopy?.let { callback -> { callback(row.label, row.value) } }
                }

                Surface(
                    shape = shape,
                    color = tileColor,
                    border = if (isAmoled) {
                        BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                    } else {
                        null
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .then(
                            if (clickHandler != null) {
                                Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable(onClick = clickHandler)
                            } else {
                                Modifier
                            }
                        )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = if (effectiveOnCopy != null) 10.dp else 0.dp)
                        ) {
                            Text(
                                text = row.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = row.value,
                                style = if (row.isMonospace) MonoValueStyle else MaterialTheme.typography.titleSmall,
                                color = valueColor
                            )
                            if (row.note != null) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = row.note,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
                                )
                            }
                        }
                        if (effectiveOnCopy != null) {
                            Icon(
                                imageVector = AppIcons.Outlined.ContentCopy,
                                contentDescription = "Copy ${row.label}",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SpecRowItem(
    row: SpecRow,
    onCopy: ((String, String) -> Unit)? = null,
    showDivider: Boolean = true
) {
    val copyMode = LocalCopyMode.current
    val effectiveOnCopy = if (onCopy != null && isCopyAllowed(copyMode, row.label)) onCopy else null

    val valueColor = if (row.tone != null) {
        statusAccentColor(row.tone)
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val clickHandler = remember(effectiveOnCopy, row.label, row.value) {
        effectiveOnCopy?.let { callback -> { callback(row.label, row.value) } }
    }
    val clickableModifier = if (clickHandler != null) {
        Modifier
            .fillMaxWidth()
            .clip(SpecRowClipShape)
            .minimumInteractiveComponentSize()
            .clickable(onClick = clickHandler)
            .padding(vertical = 8.dp, horizontal = 4.dp)
    } else {
        Modifier
            .fillMaxWidth()
            .padding(vertical = 9.dp, horizontal = 4.dp)
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = clickableModifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp)
            ) {
                Text(
                    text = row.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = row.value,
                    style = if (row.isMonospace) MonoValueStyle else MaterialTheme.typography.titleSmall,
                    color = valueColor
                )
                if (row.note != null) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = row.note,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (effectiveOnCopy != null) {
                Icon(
                    imageVector = AppIcons.Outlined.ContentCopy,
                    contentDescription = "Copy ${row.label}",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        if (showDivider) {
            HorizontalDivider(
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
            )
        }
    }
}

@Composable
fun ExpandableDiagnosticCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    initiallyExpanded: Boolean = true,
    badgeText: String? = null,
    badgeTone: StatusTone = StatusTone.INFO,
    iconShape: Shape = IconContainerShape14,
    iconContainerColor: Color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.82f),
    iconTint: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    testTag: String,
    content: @Composable ColumnScope.() -> Unit
) {
    val reducedMotion = rememberReducedMotionEnabled()
    var expanded by rememberSaveable(title) { mutableStateOf(initiallyExpanded) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        border = amoledCardBorder(),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clickable(onClick = { expanded = !expanded })
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = iconShape,
                        color = iconContainerColor,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = iconTint,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (subtitle.isNotBlank()) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                if (badgeText != null) {
                    Spacer(modifier = Modifier.width(8.dp))
                    StatusPill(text = badgeText, tone = badgeTone)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.size(30.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        AnimatedExpandChevron(
                            expanded = expanded,
                            contentDescription = if (expanded) "Collapse $title" else "Expand $title",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = expanded,
                enter = DeviceInfoMotion.expandEnter(reducedMotion),
                exit = DeviceInfoMotion.expandExit(reducedMotion)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    content = content
                )
            }
        }
    }
}

@Composable
fun CircularMetricGauge(
    progress: Float,
    centerLabel: String,
    centerSubLabel: String? = null,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    size: Dp = 88.dp,
    strokeWidth: Dp = 9.5.dp,
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberReducedMotionEnabled()
    val animatedProgressState = animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = if (reducedMotion) tween(0) else DeviceInfoMotion.meterSpring(),
        label = "metric_gauge"
    )
    val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Spacer(
            modifier = Modifier
                .size(size)
                .drawWithCache {
                    val strokePx = strokeWidth.toPx()
                    val inset = strokePx / 2f
                    val topLeft = Offset(inset, inset)
                    val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
                    val stroke = Stroke(width = strokePx, cap = StrokeCap.Round)
                    val trackStroke = Stroke(width = strokePx * 0.85f, cap = StrokeCap.Round)
                    val haloColor = accentColor.copy(alpha = 0.14f)
                    val haloStroke = Stroke(width = strokePx * 1.45f, cap = StrokeCap.Round)
                    onDrawBehind {
                        drawArc(
                            color = trackColor,
                            startAngle = 135f,
                            sweepAngle = 270f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = trackStroke
                        )
                        val sweep = 270f * animatedProgressState.value
                        if (sweep > 1f) {
                            drawArc(
                                color = haloColor,
                                startAngle = 135f,
                                sweepAngle = sweep,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = haloStroke
                            )
                            drawArc(
                                color = accentColor,
                                startAngle = 135f,
                                sweepAngle = sweep,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = stroke
                            )
                        }
                    }
                }
        )
        val hasSubLabel = !centerSubLabel.isNullOrBlank()
        val innerOpeningWidth = (size - (strokeWidth * 2) - 10.dp).coerceAtLeast(32.dp)
        val compactGauge = size <= 84.dp
        val baseValueSp = when {
            compactGauge && hasSubLabel -> 13f
            compactGauge -> 14.5f
            else -> 16.5f
        }
        val lengthFactor = if (centerLabel.length >= 6) 0.86f else 1f
        val scaleCompensation = (1.12f / fontScale).coerceIn(0.74f, 1f)
        val effectiveValueSp = (baseValueSp * lengthFactor * scaleCompensation).coerceIn(10.5f, 16.5f)

        val centerValueStyle = MaterialTheme.typography.titleMedium.copy(
            fontSize = effectiveValueSp.sp,
            lineHeight = (effectiveValueSp + 3f).sp,
            fontFeatureSettings = "tnum",
            fontWeight = FontWeight.ExtraBold
        )
        val subBaseSp = if (compactGauge) 10.5f else 11.5f
        val effectiveSubSp = (subBaseSp * scaleCompensation).coerceIn(9.5f, 12f)
        val centerSubStyle = MonoCaptionStyle.copy(
            fontSize = effectiveSubSp.sp,
            lineHeight = (effectiveSubSp + 2.5f).sp
        )
        Column(
            modifier = Modifier
                .widthIn(max = innerOpeningWidth)
                .padding(horizontal = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = centerLabel,
                style = centerValueStyle,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (hasSubLabel) {
                Text(
                    text = centerSubLabel.orEmpty(),
                    style = centerSubStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun ExpressiveLinearMeter(
    progress: Float,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    height: Dp = 10.dp,
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberReducedMotionEnabled()
    val animatedProgressState = animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = if (reducedMotion) tween(0) else DeviceInfoMotion.meterSpring(),
        label = "linear_meter"
    )
    Spacer(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .drawWithCache {
                val corner = CornerRadius(this.size.height / 2f, this.size.height / 2f)
                onDrawBehind {
                    drawRoundRect(
                        color = trackColor,
                        cornerRadius = corner
                    )
                    val gap = (this.size.height * 0.45f).coerceAtLeast(3f)
                    val fillWidth = (this.size.width * animatedProgressState.value).coerceIn(0f, this.size.width)
                    if (fillWidth > 0f) {
                        drawRoundRect(
                            color = accentColor,
                            size = Size(fillWidth, this.size.height),
                            cornerRadius = corner
                        )
                    }
                    // M3 Expressive end-stop indicator dot when partially filled
                    if (animatedProgressState.value in 0.02f..0.96f && this.size.width - fillWidth > gap + this.size.height) {
                        val dotRadius = (this.size.height * 0.24f).coerceAtLeast(2f)
                        drawCircle(
                            color = accentColor.copy(alpha = 0.72f),
                            radius = dotRadius,
                            center = Offset(this.size.width - this.size.height * 0.55f, this.size.height / 2f)
                        )
                    }
                }
            }
    )
}

@Composable
fun DiagnosticActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    iconShape: Shape = IconContainerShape14,
    iconContainerColor: Color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.82f),
    iconTint: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    trailing: (@Composable () -> Unit)? = null
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .minimumInteractiveComponentSize()
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(testTag),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = amoledCardBorder()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    shape = iconShape,
                    color = iconContainerColor,
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = iconTint,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (trailing != null) {
                trailing()
            }
        }
    }
}

@Composable
fun NoticeBanner(
    text: String,
    tone: StatusTone,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    val (accent, container, onContainer) = StatusColorsFor(tone)
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = container
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier
                    .padding(top = 1.dp)
                    .size(18.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = onContainer,
                modifier = Modifier.weight(1f)
            )
        }
    }
}
