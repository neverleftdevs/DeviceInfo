package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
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
import com.example.ui.theme.LocalBeszelChartColors
import com.example.ui.theme.LocalIsAmoledTheme
import com.example.ui.theme.LocalStatusColors
import com.example.ui.theme.MonoCaptionStyle
import com.example.ui.theme.MonoValueStyle
import com.example.ui.theme.rememberReducedMotionEnabled
import java.util.Locale

private val IconContainerShape8 = RoundedCornerShape(8.dp)
private val SpecRowClipShape = RoundedCornerShape(6.dp)
private val StatusPillShape = RoundedCornerShape(999.dp)
private val BeszelCardShape = RoundedCornerShape(12.dp)

@Composable
fun beszelCardBorder(alpha: Float = 0.72f): BorderStroke =
    BorderStroke(
        width = if (LocalIsAmoledTheme.current) 0.75.dp else 1.dp,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = alpha)
    )

@Composable
fun amoledCardBorder(alpha: Float = 0.72f): BorderStroke =
    beszelCardBorder(alpha)

@Composable
fun StatusColorsFor(tone: StatusTone): Triple<Color, Color, Color> {
    val colors = LocalStatusColors.current
    return when (tone) {
        StatusTone.POSITIVE -> Triple(colors.positive, colors.positiveContainer, colors.onPositiveContainer)
        StatusTone.INFO -> Triple(colors.info, colors.infoContainer, colors.onInfoContainer)
        StatusTone.WARNING -> Triple(colors.warning, colors.warningContainer, colors.onWarningContainer)
        StatusTone.CRITICAL -> Triple(colors.critical, colors.criticalContainer, colors.onCriticalContainer)
        StatusTone.NEUTRAL -> Triple(colors.neutral, colors.neutralContainer, colors.onNeutralContainer)
    }
}

@Composable
fun beszelMeterColor(progress: Float): Color {
    val chart = LocalBeszelChartColors.current
    val pct = progress.coerceIn(0f, 1f) * 100f
    return when {
        pct >= 90f -> chart.meterCrit
        pct >= 65f -> chart.meterWarn
        else -> chart.meterGood
    }
}

@Composable
private fun statusAccentColor(tone: StatusTone): Color {
    val colors = LocalStatusColors.current
    return when (tone) {
        StatusTone.POSITIVE -> colors.positive
        StatusTone.INFO -> colors.info
        StatusTone.WARNING -> colors.warning
        StatusTone.CRITICAL -> colors.critical
        StatusTone.NEUTRAL -> colors.neutral
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier,
    iconShape: Shape = IconContainerShape8,
    iconContainerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    iconTint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                    shape = IconContainerShape8,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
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
 * Clean Beszel section label aligned above card groups.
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
            .padding(start = 2.dp, end = 2.dp, top = 4.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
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
    icon: ImageVector? = null
) {
    val (accent, container, onContainer) = StatusColorsFor(tone)

    Surface(
        modifier = modifier,
        shape = StatusPillShape,
        color = container.copy(alpha = 0.72f),
        border = BorderStroke(0.75.dp, accent.copy(alpha = 0.28f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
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
        shape = BeszelCardShape,
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = beszelCardBorder(),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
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
 * Renders a list of [SpecRow] entries inside a crisp Beszel-styled bordered table card
 * with subtle hairline row dividers and tabular values.
 */
@Composable
fun ExpressiveSpecGroup(
    rows: List<SpecRow>,
    onCopy: ((String, String) -> Unit)? = null,
    modifier: Modifier = Modifier,
    tileColor: Color = MaterialTheme.colorScheme.surfaceContainerLow
) {
    Surface(
        shape = BeszelCardShape,
        color = tileColor,
        border = beszelCardBorder(),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            rows.forEachIndexed { index, row ->
                key(row.label, index) {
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

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (clickHandler != null) {
                                    Modifier
                                        .minimumInteractiveComponentSize()
                                        .clickable(onClick = clickHandler)
                                } else {
                                    Modifier
                                }
                            )
                            .padding(horizontal = 14.dp, vertical = 10.dp),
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

                    if (index < rows.lastIndex) {
                        HorizontalDivider(
                            thickness = 0.5.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                        )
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
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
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
    iconShape: Shape = IconContainerShape8,
    iconContainerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    iconTint: Color = MaterialTheme.colorScheme.onSurface,
    testTag: String,
    content: @Composable ColumnScope.() -> Unit
) {
    val reducedMotion = rememberReducedMotionEnabled()
    var expanded by rememberSaveable(title) { mutableStateOf(initiallyExpanded) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
        shape = BeszelCardShape,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        border = beszelCardBorder(),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clickable(onClick = { expanded = !expanded })
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = IconContainerShape8,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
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
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.size(28.dp)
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
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        content = content
                    )
                }
            }
        }
    }
}

@Composable
fun CircularMetricGauge(
    progress: Float,
    centerLabel: String,
    centerSubLabel: String? = null,
    accentColor: Color = LocalBeszelChartColors.current.chart1,
    trackColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    size: Dp = 84.dp,
    strokeWidth: Dp = 6.5.dp,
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
                    val trackStroke = Stroke(width = strokePx, cap = StrokeCap.Round)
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
            fontWeight = FontWeight.SemiBold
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
    accentColor: Color = LocalBeszelChartColors.current.chart1,
    trackColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    height: Dp = 7.dp,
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
                val corner = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                onDrawBehind {
                    drawRoundRect(
                        color = trackColor,
                        cornerRadius = corner
                    )
                    val fillWidth = (this.size.width * animatedProgressState.value).coerceIn(0f, this.size.width)
                    if (fillWidth > 0f) {
                        drawRoundRect(
                            color = accentColor,
                            size = Size(fillWidth, this.size.height),
                            cornerRadius = corner
                        )
                    }
                }
            }
    )
}

/**
 * Beszel-inspired clean area sparkline chart with horizontal dashed gridlines,
 * subtle vertical gradient fill, and smooth monotonic line stroke.
 */
@Composable
fun BeszelAreaChart(
    values: List<Float>,
    accentColor: Color = LocalBeszelChartColors.current.chart1,
    minVal: Float = 0f,
    maxVal: Float? = null,
    height: Dp = 96.dp,
    modifier: Modifier = Modifier
) {
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    val surfaceBg = MaterialTheme.colorScheme.surfaceContainerLow

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
    ) {
        if (size.width <= 4f || size.height <= 4f) return@Canvas

        val dashEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
        val gridLines = 3
        for (i in 0..gridLines) {
            val y = (size.height - 8f) * (i.toFloat() / gridLines) + 4f
            drawLine(
                color = gridColor,
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1f,
                pathEffect = if (i == gridLines) null else dashEffect
            )
        }

        if (values.isEmpty()) return@Canvas
        val effectiveMax = (maxVal ?: (values.maxOrNull() ?: 100f)).coerceAtLeast(minVal + 0.001f)
        val range = effectiveMax - minVal
        val pts = if (values.size == 1) listOf(values[0], values[0]) else values
        val stepX = size.width / (pts.size - 1).coerceAtLeast(1)
        val usableH = (size.height - 12f).coerceAtLeast(1f)

        val linePath = Path()
        val fillPath = Path()

        pts.forEachIndexed { idx, v ->
            val norm = ((v - minVal) / range).coerceIn(0f, 1f)
            val x = idx * stepX
            val y = 6f + usableH * (1f - norm)
            if (idx == 0) {
                linePath.moveTo(x, y)
                fillPath.moveTo(x, size.height - 4f)
                fillPath.lineTo(x, y)
            } else {
                val prevNorm = ((pts[idx - 1] - minVal) / range).coerceIn(0f, 1f)
                val prevX = (idx - 1) * stepX
                val prevY = 6f + usableH * (1f - prevNorm)
                val ctrlX = (prevX + x) / 2f
                linePath.cubicTo(ctrlX, prevY, ctrlX, y, x, y)
                fillPath.cubicTo(ctrlX, prevY, ctrlX, y, x, y)
            }
            if (idx == pts.lastIndex) {
                fillPath.lineTo(x, size.height - 4f)
                fillPath.close()
            }
        }

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    accentColor.copy(alpha = 0.34f),
                    accentColor.copy(alpha = 0.02f)
                ),
                startY = 0f,
                endY = size.height
            )
        )
        drawPath(
            path = linePath,
            color = accentColor,
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        val lastNorm = ((pts.last() - minVal) / range).coerceIn(0f, 1f)
        val lastX = (pts.size - 1) * stepX
        val lastY = 6f + usableH * (1f - lastNorm)
        drawCircle(color = surfaceBg, radius = 4.dp.toPx(), center = Offset(lastX, lastY))
        drawCircle(color = accentColor, radius = 2.5.dp.toPx(), center = Offset(lastX, lastY))
    }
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
    iconShape: Shape = IconContainerShape8,
    iconContainerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    iconTint: Color = MaterialTheme.colorScheme.onSurface,
    trailing: (@Composable () -> Unit)? = null
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(BeszelCardShape)
            .minimumInteractiveComponentSize()
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(testTag),
        shape = BeszelCardShape,
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = beszelCardBorder(),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    shape = IconContainerShape8,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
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
        shape = RoundedCornerShape(8.dp),
        color = container.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier
                    .padding(top = 1.dp)
                    .size(17.dp)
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
